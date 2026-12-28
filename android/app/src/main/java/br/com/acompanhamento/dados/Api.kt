// Conversa com o servidor existente (mesmas rotas da web). Nada de corpo, senha ou cookie vai para o log.
package br.com.acompanhamento.dados

import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/** Onde a sessão fica guardada. No aparelho é cifrada pelo Android Keystore. */
interface Cofre {
    fun ler(): String?
    fun gravar(sessao: String)
    fun apagar()
}

sealed interface Resposta {
    data class Ok(val texto: String, val json: JsonObject) : Resposta
    /** O servidor entendeu e não aceitou: repetir não adianta. */
    data class Recusa(val codigo: String, val dia: String? = null, val salvoId: Long? = null) : Resposta
    data object SemSessao : Resposta
    /** Rede ou servidor com problema: tentar depois. naoChegou = o pedido com certeza não saiu. */
    data class Tentar(val naoChegou: Boolean) : Resposta
}

class Api(
    private val endereco: String,
    private val cofre: Cofre,
    private val aoPerderSessao: () -> Unit = {},
    private val cliente: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).callTimeout(30, TimeUnit.SECONDS)
        .followRedirects(false).retryOnConnectionFailure(false).build(),
) {
    suspend fun buscar(caminho: String): Resposta = pedir(caminho, null)
    suspend fun enviar(caminho: String, corpo: String): Resposta = pedir(caminho, corpo)

    suspend fun entrar(senha: String): Resposta =
        pedir("/api/conta/entrar", buildJsonObject { put("senha", senha) }.toString(), login = true)

    suspend fun sair() {
        pedir("/api/conta/sair", "{}")
        cofre.apagar()
    }

    private suspend fun pedir(caminho: String, corpo: String?, login: Boolean = false): Resposta = withContext(Dispatchers.IO) {
        try {
            val pedido = Request.Builder().url((endereco.trimEnd('/') + caminho).toHttpUrl())
            if (!login) cofre.ler()?.let { pedido.header("Cookie", it) }
            if (corpo != null) pedido.post(corpo.toByteArray().toRequestBody("application/json".toMediaType()))
            cliente.newCall(pedido.build()).execute().use { r ->
                val texto = r.body.string()
                val json = runCatching { JSON.parseToJsonElement(texto).jsonObject }.getOrNull()
                val codigo = json?.get("error")?.jsonPrimitive?.content
                when {
                    r.code == 401 && !login && json != null -> {
                        cofre.apagar()
                        aoPerderSessao()
                        Resposta.SemSessao
                    }
                    r.isSuccessful && json != null && (corpo == null || json["ok"]?.jsonPrimitive?.booleanOrNull == true) -> {
                        if (login) {
                            val sessao = r.headers("Set-Cookie").firstOrNull()?.substringBefore(';')
                                ?: return@use Resposta.Tentar(false)
                            cofre.gravar(sessao)
                        }
                        Resposta.Ok(texto, json)
                    }
                    r.code in 400..499 && r.code != 408 && r.code != 429 && codigo != null ->
                        Resposta.Recusa(
                            codigo, json["dia"]?.jsonPrimitive?.content,
                            (json["salvo"] as? JsonObject)?.get("id")?.jsonPrimitive?.longOrNull,
                        )
                    login && codigo != null -> Resposta.Recusa(codigo)
                    else -> Resposta.Tentar(false)
                }
            }
        } catch (e: IOException) {
            Resposta.Tentar(e is ConnectException || e is UnknownHostException || e is NoRouteToHostException)
        } catch (e: IllegalArgumentException) {
            Resposta.Tentar(true) // endereço do servidor inválido
        }
    }
}
