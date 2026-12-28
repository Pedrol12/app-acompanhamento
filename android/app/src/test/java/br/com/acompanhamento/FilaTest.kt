// Fila offline: ordem, sem duplicar, recusa que não trava, sem rede e sessão vencida. Servidor falso local.
package br.com.acompanhamento

import br.com.acompanhamento.dados.*
import java.io.IOException
import java.net.ServerSocket
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.*
import org.junit.Test

class FilaTest {
    private val servidor = ServidorFalso()
    private val banco = FilaFalsa()
    private val cofre = CofreFalso()
    private var perderResposta = false
    private val cliente = OkHttpClient.Builder().retryOnConnectionFailure(false).addInterceptor { c ->
        val r = c.proceed(c.request())
        if (perderResposta) { r.close(); throw IOException("resposta perdida") }
        r
    }.build()
    private val fila = Fila(banco, Api(servidor.url, cofre, cliente = cliente))

    @After fun fim() = servidor.close()

    private fun item(n: Int) = Pedidos.bebida("2027-01-05", plano.bebidas[1], 200.0, "", null, false, "0000000$n-0000-4000-8000-000000000000")
    private suspend fun tres() = (1..3).forEach { banco.inserir(item(it)) }
    private val chaves get() = (1..3).map { "0000000$it-0000-4000-8000-000000000000" }

    @Test fun enviaEmOrdem() = runTest {
        tres()
        assertEquals(Envio.CONCLUIDO, fila.enviarTudo().envio)
        assertEquals(chaves, servidor.chegaram)
        assertTrue(banco.itens.all { it.estado == ENVIADO })
        fila.enviarTudo()
        assertEquals("nada é reenviado", 3, servidor.chegaram.size)
    }

    @Test fun respostaPerdidaReenviaComAMesmaChaveSemDuplicar() = runTest {
        tres()
        perderResposta = true
        assertEquals(Envio.TENTAR_DEPOIS, fila.enviarTudo().envio)
        assertEquals("parou no primeiro", listOf(chaves[0]), servidor.chegaram)
        assertEquals("pode ter chegado: não dá para descartar", 0, banco.descartar(1))
        perderResposta = false
        assertEquals(Envio.CONCLUIDO, fila.enviarTudo().envio)
        assertEquals(listOf(chaves[0]) + chaves, servidor.chegaram)
        assertEquals(chaves, servidor.gravados.toList())
    }

    @Test fun semRedeNadaSePerdeEDepoisVaiTudoEmOrdem() = runTest {
        val porta = ServerSocket(0).use { it.localPort } // porta sem ninguém ouvindo
        tres()
        assertEquals(Envio.TENTAR_DEPOIS, Fila(banco, Api("http://127.0.0.1:$porta", cofre)).enviarTudo().envio)
        assertTrue(banco.itens.all { it.estado == PENDENTE })
        assertFalse("com certeza não saiu", banco.itens[0].talvezChegou)
        assertEquals(Envio.CONCLUIDO, fila.enviarTudo().envio)
        assertEquals(chaves, servidor.gravados.toList())
    }

    @Test fun recusaApareceENaoTravaAFila() = runTest {
        tres()
        servidor.resposta = { if (it == chaves[1]) servidor.json(409, """{"error":"livre_usada","dia":"2027-01-04"}""") else null }
        assertEquals(Envio.CONCLUIDO, fila.enviarTudo().envio)
        assertEquals(listOf(ENVIADO, RECUSADO, ENVIADO), banco.itens.map { it.estado })
        assertEquals("A refeição livre desta semana já foi usada em 04/01.", banco.itens[1].erro)
        assertEquals(listOf(chaves[0], chaves[2]), servidor.gravados.toList())
    }

    @Test fun erroDoServidorNaoViraRecusa() = runTest {
        tres()
        servidor.resposta = { servidor.json(500, """{"error":"interno"}""") }
        assertEquals(Envio.TENTAR_DEPOIS, fila.enviarTudo().envio)
        assertTrue(banco.itens.all { it.estado == PENDENTE })
    }

    @Test fun paginaQueNaoEDoServidorNaoContaComoEnviado() = runTest {
        tres()
        servidor.resposta = { servidor.json(200, "<html>wifi do hotel</html>") }
        assertEquals(Envio.TENTAR_DEPOIS, fila.enviarTudo().envio)
        assertTrue(banco.itens.all { it.estado == PENDENTE })
    }

    @Test fun sessaoVencidaGuardaAFilaEApagaASessao() = runTest {
        tres()
        servidor.resposta = { servidor.json(401, """{"error":"nao_autorizado"}""") }
        assertEquals(Envio.SEM_SESSAO, fila.enviarTudo().envio)
        assertNull(cofre.sessao)
        assertTrue(banco.itens.all { it.estado == PENDENTE && !it.talvezChegou })
    }
}
