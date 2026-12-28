// Mesmos casos de tests/calculo.rapido.test.mjs (os do desafio ficam para quando o desafio entrar no app).
package br.com.acompanhamento

import br.com.acompanhamento.calculo.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalculoTest {
    private val perfil = Perfil(175, "2000-06-15", "homem", 1.2)
    private val pesos = listOf(Peso("2027-01-04", 80000), Peso("2027-01-11", 79000))
    private val comidos = listOf(Comido(500.0, 30.0))
    private fun resumo(treinos: List<Treino> = emptyList(), cardios: List<Cardio> = emptyList()) =
        resumoDoDia("2027-01-05", perfil, pesos, comidos, cardios, treinos)

    @Test fun repousoDeHomemEMulher() {
        assertEquals(1768.75, repouso(80.0, 175, 26, "homem"), 0.0)
        assertEquals(1320.25, repouso(60.0, 165, 30, "mulher"), 0.0)
        assertEquals(26, idade("2000-06-15", "2027-06-14"))
        assertEquals(27, idade("2000-06-15", "2027-06-15"))
    }

    @Test fun pesoOUltimoAteODiaAntesDoPrimeiroOPrimeiro() {
        assertEquals(80.0, pesoDoDia(pesos, "2027-01-10")!!, 0.0)
        assertEquals(79.0, pesoDoDia(pesos, "2027-02-01")!!, 0.0)
        assertEquals(80.0, pesoDoDia(pesos, "2026-12-01")!!, 0.0)
    }

    @Test fun gastoComTreino() {
        val sem = resumo()
        assertEquals(1768.75 * 1.2, sem.gasto!!, 1e-9)
        assertEquals(1768.75 * 1.2 - 500, sem.deficit!!, 1e-9)
        val com = resumo(listOf(Treino(60)), listOf(Cardio(9.0, 30)))
        assertEquals(2.5 * 80 + 8 * 80 * 0.5, com.gasto!! - sem.gasto!!, 1e-9)
    }

    @Test fun semPerfilNaoInventaNumeroEDizOQueFalta() {
        val r = resumoDoDia("2027-01-05", null, emptyList(), comidos)
        assertNull(r.gasto)
        assertNull(r.deficit)
        assertEquals(listOf("altura", "data de nascimento", "sexo", "peso"), r.falta)
    }

    @Test fun semanaComecaNaSegunda() {
        assertEquals("2026-12-28", inicioSemana("2027-01-03"))
        assertEquals("2027-01-04", inicioSemana("2027-01-04"))
    }
}
