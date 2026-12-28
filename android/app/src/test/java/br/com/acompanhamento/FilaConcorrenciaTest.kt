// Envios ao mesmo tempo, 429, novo login com fila pendente e Sair com pendentes.
package br.com.acompanhamento

import br.com.acompanhamento.dados.*
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Test

class FilaConcorrenciaTest {
    private val servidor = ServidorFalso()
    private val banco = BancoFalso()
    private val cofre = CofreFalso()
    private val repositorio = Repositorio(servidor.url, cofre, banco, plano) {}

    @After fun fim() = servidor.close()

    private suspend fun tres() = (1..3).forEach {
        banco.inserir(Pedidos.bebida("2027-01-05", plano.bebidas[1], 200.0, "", null, false, "0000000$it-0000-4000-8000-000000000000"))
    }
    private val chaves get() = (1..3).map { "0000000$it-0000-4000-8000-000000000000" }

    @Test fun `dois envios ao mesmo tempo mandam o mesmo item duas vezes`() = runBlocking {
        tres()
        servidor.demora = 100
        listOf(async { repositorio.enviarPendentes() }, async { repositorio.enviarPendentes() }).awaitAll()
        assertEquals(chaves, servidor.chegaram.toList())
    }

    @Test fun `429 tratado como recusa perde o lancamento`() = runBlocking {
        tres()
        servidor.resposta = { servidor.json(429, """{"error":"muitas_tentativas"}""") }
        assertEquals(Envio.TENTAR_DEPOIS, repositorio.enviarPendentes().envio)
        assertTrue(banco.itens.all { it.estado == PENDENTE })
    }

    @Test fun `novo login nao envia a fila pendente`() = runBlocking {
        cofre.sessao = null
        tres()
        assertEquals(Envio.SEM_SESSAO, repositorio.enviarPendentes().envio)
        assertNull(repositorio.entrar("senha"))
        assertEquals(Envio.CONCLUIDO, repositorio.enviarPendentes().envio)
        assertEquals(chaves, servidor.chegaram.toList())
        assertEquals("acompanhamento_sessao=nova", servidor.cookies.last())
    }

    @Test fun `sair com pendentes apaga a fila`() = runBlocking {
        tres()
        repositorio.sair()
        assertNull(cofre.sessao)
        assertFalse(repositorio.logado.value)
        assertEquals(Envio.SEM_SESSAO, repositorio.enviarPendentes().envio)
        assertEquals(3, banco.itens.count { it.estado == PENDENTE })
        assertTrue(servidor.chegaram.isEmpty())
    }
}
