// Um teste para cada defeito achado na revisão da parte 1. O nome diz o defeito.
package br.com.acompanhamento

import androidx.lifecycle.SavedStateHandle
import br.com.acompanhamento.dados.*
import br.com.acompanhamento.tela.HojeModelo
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class CorrecoesTest : ComModelo() {
    private val almoco = plano.refeicoes.first { it.id == "almoco" }

    @Test fun `1 envio lento engole o proximo lancamento`() {
        banco.demoraParaGravar = 30
        val m = modelo(mudo.url)
        var fechou = 0
        lancarAgua(m) { fechou++ }
        esperar("o primeiro grava") { fechou == 1 }
        runBlocking { delay(200) } // o envio está preso no servidor mudo
        lancarAgua(m) { fechou++ }
        esperar("o segundo grava sem esperar a rede") { banco.inseridos.size == 2 && fechou == 2 }
    }

    @Test fun `1 toque duplo duplica o lancamento`() {
        banco.demoraParaGravar = 100
        val m = modelo()
        naTela {
            repeat(2) { m.lancar({ Pedidos.bebida(it, plano.bebidas[0], 200.0, "", null, false) }) {} }
        }
        runBlocking { delay(600) }
        assertEquals(1, banco.inseridos.size)
    }

    @Test fun `1 toque durante desfazer lento e ignorado em silencio`() {
        val m = modelo(mudo.url)
        val noServidor = Lancado(7, null, "bebida", null, "Água", "200 ml", 0.0, 0.0, false, false)
        naTela { m.desfazer(noServidor) }
        esperar("mostra que está trabalhando") { m.trabalhando.value != null }
        naTela { m.recado.value = null; m.fechar(true) }
        esperar("explica por que não dá") { m.recado.value != null }
    }

    @Test fun `2 dia nunca carregado aparece vazio sem aviso`() {
        val nunca = montarVisao(hoje, null, emptyList(), null, 1.2)
        assertEquals("Este dia ainda não foi carregado. Aparece só o que foi lançado neste celular.", avisoDoDia(nunca))
        assertNull(avisoDoDia(montarVisao(hoje, DiaServidor(hoje), emptyList(), null, 1.2)))
    }

    private fun novo(nome: String, kcal: Double) = Escolhido(null, null, nome, "porção", kcal, 10.0)

    @Test fun `3 nome de alimento novo ainda na fila nao e reconhecido`() {
        val fila = listOf(Pedidos.porFora(hoje, novo("Pão  da Vó", 200.0), 1.0, false).copy(id = 1))
        val achado = acharSalvo(montarVisao("2027-01-04", null, fila, null, 1.2), " pao da vo ")
        assertEquals(Triple<Long?, String?, Double?>(null, "Pão da Vó", 200.0), Triple(achado?.meu, achado?.nome, achado?.kcal))
    }

    @Test fun `3 salvo do servidor desconhecido em dia nunca carregado`() = runBlocking {
        servidor.dia = { """{"data":"$it","meus":[{"id":9,"nome":"Pão da Vó","kcal":200,"proteina":null}]}""" }
        val r = repositorio()
        assertTrue(r.atualizar("2027-01-04"))
        assertEquals(9L, acharSalvo(r.observarDia("2027-01-02").first(), "PAO DA VO")?.meu)
    }

    @Test fun `3 usar o salvo que ainda esta na fila e recusado`() = runBlocking {
        var salvo = false
        servidor.porCorpo = { corpo ->
            when {
                !corpo.contains("\"novo\"") || corpo.contains("\"atualizar\":true") -> null
                salvo -> servidor.json(409, """{"error":"alimento_existe","salvo":{"id":4,"nome":"Pão da Vó","kcal":200,"proteina":10}}""")
                else -> { salvo = true; null }
            }
        }
        banco.inserir(Pedidos.porFora(hoje, novo("Pão da Vó", 200.0), 1.0, false))
        banco.inserir(Pedidos.porFora(hoje, novo("Pão da Vó", 200.0), 2.0, false, usarSalvo = true))
        repositorio().enviarPendentes()
        assertEquals(listOf(ENVIADO, ENVIADO), banco.itens.map { it.estado })
        val ultimo = servidor.pedidos.last().second
        assertTrue(ultimo, ultimo.contains("\"meu\":4") && ultimo.contains("\"quantidade\":2.0") && !ultimo.contains("\"novo\""))
    }

    @Test fun `3 atualizar o salvo nao manda atualizar`() {
        val item = Pedidos.porFora(hoje, novo("Pão da Vó", 250.0), 1.0, false, atualizar = true)
        assertTrue(item.corpo, item.corpo.contains("\"atualizar\":true") && item.corpo.contains("\"kcal\":250.0"))
    }

    @Test fun `3 recusa some com o que foi digitado`() {
        val item = Pedidos.porFora(hoje, novo("Pão da Vó", 200.0), 2.0, false).copy(estado = RECUSADO, erro = "Já existe.")
        val texto = textoDaRecusa(item)
        listOf("Pão da Vó", "400 kcal", "2 x porção", "Já existe.").forEach { assertTrue(texto, texto.contains(it)) }
    }

    @Test fun `4 perfil nao carregado aparece como falta no perfil`() {
        val v = montarVisao(hoje, null, emptyList(), null, 1.2)
        assertEquals(emptyList<String>(), v.resumo.falta)
        val incompleto = montarVisao(hoje, null, emptyList(), PerfilServidor(null, null), 1.2)
        assertEquals(4, incompleto.resumo.falta.size)
    }

    @Test fun `5 depois da meia noite lanca no dia de ontem`() {
        val m = modelo()
        hoje = "2027-01-06"
        lancarAgua(m)
        esperar("grava") { banco.inseridos.size == 1 }
        assertEquals("2027-01-06", banco.inseridos[0].data)
        esperar("a tela passa para o dia novo") { m.data.value == "2027-01-06" }
    }

    @Test fun `5 dia passado aberto de proposito muda depois da meia noite`() {
        val m = modelo()
        naTela { m.escolher("2027-01-03") }
        hoje = "2027-01-06"
        esperar("troca") { m.data.value == "2027-01-03" }
        lancarAgua(m)
        esperar("grava") { banco.inseridos.size == 1 }
        assertEquals("2027-01-03", banco.inseridos[0].data)
    }

    @Test fun `8 data escolhida se perde ao recriar o app`() {
        val estado = SavedStateHandle()
        val m = modelo(estado = estado)
        naTela { m.escolher("2027-01-02") }
        assertEquals("2027-01-02", naTela { modelo(estado = SavedStateHandle(estado.keys().associateWith { estado.get<Any>(it) })) }.data.value)
    }

    @Test fun `sem botao so agua`() {
        val m = modelo()
        naTela { m.soAgua(true) }
        esperar("manda ao servidor") { servidor.pedidos.any { it.first == "/api/dia" && it.second.contains("\"so_agua\":true") } }
    }

    @Test fun `so agua sem internet fica mudo`() {
        val m = modelo(portaFechada())
        naTela { m.soAgua(true) }
        esperar("avisa") { m.recado.value?.contains("Sem conexão") == true }
    }
}
