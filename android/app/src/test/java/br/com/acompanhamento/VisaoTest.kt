// O dia mostrado sem internet (servidor guardado + fila) e os pedidos montados.
package br.com.acompanhamento

import br.com.acompanhamento.dados.*
import org.junit.Assert.*
import org.junit.Test

class VisaoTest {
    private val data = "2027-01-05"
    private val almoco = plano.refeicoes.first { it.id == "almoco" }
    private val dia = DiaServidor(
        data = data, fechado = true, resumo = ResumoServidor(gasto = 2000.0),
        registros = listOf(RegistroServidor(7, "refeicao", "almoco", "Antigo", "Almoço", 600.0, 40.0)),
    )

    @Test fun itemNaFilaApareceNaHoraSubstituiARefeicaoEReabreODia() {
        val novo = Pedidos.prato(data, almoco, plano.pratos["almoco"]!![0]).copy(id = 1)
        val v = montarVisao(data, dia, listOf(novo), null, 1.2)
        assertEquals(listOf(novo.nome), v.registros.map { it.nome })
        assertTrue(v.registros[0].aEnviar)
        assertEquals(novo.kcal, v.resumo.comidas, 0.0)
        assertEquals(2000.0 - novo.kcal, v.resumo.deficit!!, 1e-9)
        assertFalse(v.fechado)
        assertFalse(v.resumo.completo)
    }

    @Test fun recusadoNaoConta() {
        val recusado = Pedidos.prato(data, almoco, plano.pratos["almoco"]!![0]).copy(id = 1, estado = RECUSADO)
        val v = montarVisao(data, dia, listOf(recusado), null, 1.2)
        assertEquals(listOf("Antigo"), v.registros.map { it.nome })
        assertTrue(v.fechado)
    }

    @Test fun diaNuncaVistoCalculaNoAparelho() {
        val perfil = PerfilServidor(PerfilBanco(175, "2000-06-15", "homem", 1.2), 80000)
        val cafe = Pedidos.bebida(data, plano.bebidas.first { it.id == "leite" }, 200.0, "", null, false).copy(id = 1)
        val v = montarVisao(data, null, listOf(cafe), perfil, 1.2)
        assertEquals(1768.75 * 1.2, v.resumo.gasto!!, 1e-9)
        assertEquals(120.0, v.resumo.comidas, 1e-9)
        assertEquals(6.4, v.resumo.proteina, 1e-9)
    }

    @Test fun pedidosNoFormatoDoServidor() {
        val chave = "00000000-0000-4000-8000-000000000001"
        assertEquals(
            """{"data":"2027-01-05","chave_envio":"$chave","refeicao":"almoco","origem":"manual","livre":false,"itens":[{"nome":"Sopa da casa","kcal":300.0,"proteina":null}]}""",
            Pedidos.outro(data, almoco, "  Sopa   da casa ", 300.0, null, false, chave).corpo,
        )
        val arroz = plano.alimentos.first()
        val fora = Pedidos.porFora(data, Escolhido(arroz.id, null, arroz.nome, arroz.porcao, arroz.kcal, arroz.proteina), 2.0, false, chave)
        assertTrue(fora.corpo.contains(""""tipo":"alimento","quantidade":2.0,"livre":false,"alimento":"arroz-branco""""))
        assertEquals(116.0, fora.kcal, 1e-9)
        assertTrue(Pedidos.prato(data, almoco, plano.pratos["almoco"]!![0]).corpo.matches(Regex(""".*"chave_envio":"[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}".*""")))
    }

    @Test(expected = EntradaInvalida::class) fun mlQuebradoERecusadoNoAparelho() {
        Pedidos.bebida(data, plano.bebidas[0], 1.5, "", null, false)
    }
}
