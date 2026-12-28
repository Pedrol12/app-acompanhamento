// O DAO de verdade (Room em memória): ordem da fila e o que pode ou não ser descartado.
package br.com.acompanhamento

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import br.com.acompanhamento.dados.*
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Test

class BancoTest {
    private val room = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, Banco::class.java).build()
    private val dao = room.consultas()

    @After fun fim() = room.close()

    private fun item(nome: String) = ItemFila(
        data = "2027-01-05", caminho = "/api/registros", corpo = "{}", tipo = "bebida", refeicao = null,
        nome = nome, detalhe = "", kcal = 0.0, proteina = null, livre = false,
    )

    @Test fun filaSaiNaOrdemDeEntrada() = runBlocking {
        val ids = listOf("um", "dois", "três").map { dao.inserir(item(it)) }
        assertEquals("um", dao.proximoPendente()!!.nome)
        dao.marcarEnviado(ids[0])
        assertEquals("dois", dao.proximoPendente()!!.nome)
        dao.marcarRecusado(ids[1], "não")
        assertEquals("três", dao.proximoPendente()!!.nome)
    }

    @Test fun itemQueTalvezChegouNaoPodeSerDescartado() = runBlocking {
        val id = dao.inserir(item("um"))
        assertEquals(1, dao.marcarSaindo(id))
        assertTrue(dao.proximoPendente()!!.talvezChegou)
        assertEquals(0, dao.descartar(id))
        dao.marcarTalvezChegou(id, false) // com certeza não saiu
        assertEquals(1, dao.descartar(id))
        assertEquals("desfeito não sai mais", 0, dao.marcarSaindo(id))
        assertNull(dao.proximoPendente())
    }
}
