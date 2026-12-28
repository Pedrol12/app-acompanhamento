// Fila de envios: manda em ordem, com a mesma chave de envio até o servidor responder. Recusa não trava a fila.
package br.com.acompanhamento.dados

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

const val PENDENTE = 0
const val ENVIADO = 1 // chegou ao servidor, mas o dia guardado ainda não o mostra
const val RECUSADO = 2

/** Um lançamento feito no aparelho. corpo é o JSON exato do POST, já com a chave_envio. */
@Entity(tableName = "fila")
data class ItemFila(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val data: String,
    val caminho: String,
    val corpo: String,
    val tipo: String,
    val refeicao: String?,
    val nome: String,
    val detalhe: String,
    val kcal: Double,
    val proteina: Double?,
    val livre: Boolean,
    val estado: Int = PENDENTE,
    val erro: String? = null,
    val talvezChegou: Boolean = false,
)

interface ArmazemFila {
    suspend fun inserir(item: ItemFila): Long
    suspend fun proximoPendente(): ItemFila?
    /** Marca que o pedido vai sair. 0 = o item não existe mais (foi desfeito). */
    suspend fun marcarSaindo(id: Long): Int
    suspend fun marcarTalvezChegou(id: Long, valor: Boolean)
    suspend fun marcarEnviado(id: Long)
    suspend fun marcarRecusado(id: Long, erro: String)
    /** Só apaga o que com certeza não está no servidor. 0 = não deu. */
    suspend fun descartar(id: Long): Int
    suspend fun apagarEnviados(data: String)
}

enum class Envio { CONCLUIDO, TENTAR_DEPOIS, SEM_SESSAO }
data class ResultadoEnvio(val envio: Envio, val reabriu: Boolean = false)

class Fila(private val armazem: ArmazemFila, private val api: Api) {
    private val trava = Mutex()

    /** Para buscar o dia sem um envio no meio. */
    suspend fun <T> comTrava(acao: suspend () -> T): T = trava.withLock { acao() }

    suspend fun enviarTudo(): ResultadoEnvio = trava.withLock {
        var reabriu = false
        while (true) {
            val item = armazem.proximoPendente() ?: break
            if (armazem.marcarSaindo(item.id) == 0) continue
            var r = api.enviar(item.caminho, item.corpo)
            // "Usar o salvo" de um alimento que ainda não tinha id: agora o servidor diz qual é.
            trocarPeloSalvo(item.corpo, r)?.let { r = api.enviar(item.caminho, it) }
            when (val r = r) {
                is Resposta.Ok -> {
                    armazem.marcarEnviado(item.id)
                    if (r.json["reabriu"]?.toString() == "true") reabriu = true
                }
                is Resposta.Recusa -> armazem.marcarRecusado(item.id, mensagem(r.codigo, r.dia))
                Resposta.SemSessao -> {
                    armazem.marcarTalvezChegou(item.id, item.talvezChegou)
                    return@withLock ResultadoEnvio(Envio.SEM_SESSAO, reabriu)
                }
                is Resposta.Tentar -> {
                    if (r.naoChegou) armazem.marcarTalvezChegou(item.id, item.talvezChegou)
                    return@withLock ResultadoEnvio(Envio.TENTAR_DEPOIS, reabriu)
                }
            }
        }
        ResultadoEnvio(Envio.CONCLUIDO, reabriu)
    }
}

const val USAR_SALVO = "usar_salvo"

// Mesma chave de envio: a recusa não gravou nada, e se a resposta se perder o reenvio original é reconhecido.
private fun trocarPeloSalvo(corpo: String, r: Resposta): String? {
    if (r !is Resposta.Recusa || r.codigo != "alimento_existe" || r.salvoId == null) return null
    val campos = JSON.parseToJsonElement(corpo).jsonObject
    if (USAR_SALVO !in campos) return null
    return JsonObject(campos - "novo" - USAR_SALVO + ("meu" to JsonPrimitive(r.salvoId))).toString()
}
