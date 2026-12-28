// Base dos testes com o modelo da tela: thread principal própria, servidores falsos e banco em memória.
package br.com.acompanhamento

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import br.com.acompanhamento.dados.*
import br.com.acompanhamento.tela.HojeModelo
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.newSingleThreadContext
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Before

/** Aceita a conexão e nunca responde. */
class ServidorMudo : AutoCloseable {
    private val porta = ServerSocket(0)
    private val abertas = CopyOnWriteArrayList<Socket>()
    init { thread(isDaemon = true) { runCatching { while (true) abertas += porta.accept() } } }
    val url get() = "http://127.0.0.1:" + porta.localPort
    override fun close() { porta.close(); abertas.forEach { it.close() } }
}

fun portaFechada() = "http://127.0.0.1:" + ServerSocket(0).use { it.localPort }

@OptIn(ExperimentalCoroutinesApi::class, kotlinx.coroutines.DelicateCoroutinesApi::class)
open class ComModelo {
    private val telaPrincipal = newSingleThreadContext("tela")
    val mudo = ServidorMudo()
    val servidor = ServidorFalso()
    val banco = BancoFalso()
    var hoje = "2027-01-05"
    val modelos = ViewModelStore()
    private var quantos = 0

    @Before fun antes() = Dispatchers.setMain(telaPrincipal)
    @After fun depois() {
        modelos.clear() // encerra o que os modelos ainda estiverem fazendo
        mudo.close(); servidor.close()
        runBlocking { delay(300) }
        Dispatchers.resetMain(); telaPrincipal.close()
    }

    fun repositorio(url: String = servidor.url, cofre: Cofre = CofreFalso()) = Repositorio(url, cofre, banco, plano) {}
    fun modelo(url: String = servidor.url, estado: SavedStateHandle = SavedStateHandle(), cofre: Cofre = CofreFalso()) =
        HojeModelo(repositorio(url, cofre), estado) { hoje }.also { modelos.put("m" + quantos++, it) }
    fun <T> naTela(acao: () -> T): T = runBlocking { withContext(Dispatchers.Main) { acao() } }
    fun esperar(oque: String, certo: () -> Boolean) = runBlocking {
        assertNotNull(oque, withTimeoutOrNull(4000) { while (!certo()) delay(20); true })
    }
    fun lancarAgua(m: HojeModelo, depois: () -> Unit = {}) =
        naTela { m.lancar({ Pedidos.bebida(it, plano.bebidas[0], 200.0, "", null, false) }, depois) }
}
