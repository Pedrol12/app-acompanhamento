// Apoio dos testes: fila e cofre em memória, servidor falso local e o plano dos assets.
package br.com.acompanhamento

import br.com.acompanhamento.dados.*
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest

val plano by lazy { Plano.ler(File("src/main/assets/plano.json").readText()) }

class CofreFalso(var sessao: String? = "acompanhamento_sessao=abc") : Cofre {
    override fun ler() = sessao
    override fun gravar(sessao: String) { this.sessao = sessao }
    override fun apagar() { sessao = null }
}

open class FilaFalsa : ArmazemFila {
    val itens = java.util.Collections.synchronizedList(mutableListOf<ItemFila>())
    val fluxo = MutableStateFlow<List<ItemFila>>(emptyList())
    var demoraParaGravar = 0L
    val inseridos = java.util.Collections.synchronizedList(mutableListOf<ItemFila>()) // tudo o que já entrou, mesmo que tenha saído
    private fun avisar() { fluxo.value = itens.toList() }
    private var proximo = 1L
    private fun mudar(id: Long, como: (ItemFila) -> ItemFila): Int {
        val i = itens.indexOfFirst { it.id == id }
        if (i >= 0) itens[i] = como(itens[i])
        avisar()
        return if (i >= 0) 1 else 0
    }
    override suspend fun inserir(item: ItemFila): Long {
        delay(demoraParaGravar) // o Room grava fora da thread da tela
        val id = proximo++
        itens += item.copy(id = id)
        inseridos += item
        avisar()
        return id
    }
    override suspend fun proximoPendente() = itens.firstOrNull { it.estado == PENDENTE }
    override suspend fun marcarSaindo(id: Long) = mudar(id) { it.copy(talvezChegou = true) }
    override suspend fun marcarTalvezChegou(id: Long, valor: Boolean) { mudar(id) { it.copy(talvezChegou = valor) } }
    override suspend fun marcarEnviado(id: Long) { mudar(id) { it.copy(estado = ENVIADO) } }
    override suspend fun marcarRecusado(id: Long, erro: String) { mudar(id) { it.copy(estado = RECUSADO, erro = erro) } }
    override suspend fun descartar(id: Long) = (if (itens.removeAll { it.id == id && it.estado == PENDENTE && !it.talvezChegou }) 1 else 0).also { avisar() }
    override suspend fun apagarEnviados(data: String) { itens.removeAll { it.estado == ENVIADO && it.data == data }; avisar() }
}

/** O banco inteiro em memória, para montar o repositório de verdade. */
class BancoFalso : FilaFalsa(), Consultas {
    private val guardados = MutableStateFlow(emptyMap<String, String>())
    override fun observarGuardado(chave: String) = guardados.map { it[chave] }
    override suspend fun guardar(item: Guardado) { guardados.value = guardados.value + (item.chave to item.json) }
    override suspend fun apagarGuardados() { guardados.value = emptyMap() }
    override fun observarFila() = fluxo
    override suspend fun apagarRecusa(id: Long) { itens.removeAll { it.id == id && it.estado == RECUSADO }; fluxo.value = itens.toList() }
}

/** Grava por chave de envio, como o servidor de verdade: a mesma chave não grava duas vezes. */
class ServidorFalso : AutoCloseable {
    val chegaram = java.util.Collections.synchronizedList(mutableListOf<String>()) // chaves, na ordem em que os pedidos chegaram
    val gravados = linkedSetOf<String>()
    val pedidos = java.util.Collections.synchronizedList(mutableListOf<Pair<String, String>>()) // caminho e corpo
    val cookies = java.util.Collections.synchronizedList(mutableListOf<String?>())
    var resposta: (String) -> MockResponse? = { null } // para recusar ou quebrar um pedido
    var porCorpo: (String) -> MockResponse? = { null }
    var demora = 0L
    var dia: (String) -> String = { """{"data":"$it"}""" }
    private val web = MockWebServer()

    init {
        web.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val caminho = request.url.encodedPath
                val corpo = request.body?.utf8().orEmpty()
                pedidos += caminho to corpo
                cookies += request.headers["Cookie"]
                Thread.sleep(demora)
                if (caminho == "/api/dia" && corpo.isEmpty()) return json(200, dia(request.url.queryParameter("data")!!))
                if (caminho == "/api/perfil") return json(200, """{"perfil":null,"peso_g":null}""")
                if (caminho == "/api/conta/entrar") return MockResponse.Builder().code(200).body("""{"ok":true}""")
                    .addHeader("Set-Cookie", "acompanhamento_sessao=nova; Path=/").build()
                porCorpo(corpo)?.let { return it }
                val chave = corpo.takeIf { it.isNotEmpty() }?.let { JSON.parseToJsonElement(it).jsonObject["chave_envio"]?.jsonPrimitive?.content }
                if (chave != null) chegaram += chave
                resposta(chave.orEmpty())?.let { return it }
                if (chave != null) synchronized(gravados) { gravados += chave }
                return json(200, """{"ok":true}""")
            }
        }
        web.start()
    }
    val url get() = web.url("/").toString()
    fun json(codigo: Int, corpo: String) = MockResponse.Builder().code(codigo).body(corpo).build()
    override fun close() = web.close()
}
