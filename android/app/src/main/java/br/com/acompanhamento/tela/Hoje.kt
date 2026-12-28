// Tela Hoje: topo, dia, avisos, resumo, refeições, por fora, bebidas e "Fechei o dia".
package br.com.acompanhamento.tela

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.acompanhamento.dados.avisoDoDia
import br.com.acompanhamento.dados.textoDaRecusa

@Composable
fun Hoje(modelo: HojeModelo) {
    val visao by modelo.visao.collectAsStateWithLifecycle()
    val data by modelo.data.collectAsStateWithLifecycle()
    val hoje by modelo.hojeAtual.collectAsStateWithLifecycle()
    val recusas by modelo.recusas.collectAsStateWithLifecycle()
    val semConexao by modelo.semConexao.collectAsStateWithLifecycle()
    val recado by modelo.recado.collectAsStateWithLifecycle()
    val trabalhando by modelo.trabalhando.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { modelo.atualizar() }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Suave("Acompanhamento")
                Botao("Sair", claro = true) { modelo.sair() }
            }
            NavegadorDeData(data, hoje, modelo::escolher)
            if (semConexao) Aviso("Sem conexão com o servidor. O que você lançar é enviado quando voltar.")
            recusas.forEach { r ->
                Cartao {
                    Aviso(textoDaRecusa(r))
                    Botao("Entendi", claro = true) { modelo.dispensar(r.id) }
                }
            }
            visao?.takeIf { it.data == data }?.let { v ->
                avisoDoDia(v)?.let { Aviso(it) }
                // key: o que estava digitado ou aberto não passa de um dia para o outro.
                key(data) {
                    CartaoResumo(v)
                    CartaoRefeicoes(v, modelo)
                    CartaoLancados(v, hoje, modelo)
                    Fechamento(v, modelo)
                }
            }
        }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(14.dp), Arrangement.spacedBy(8.dp)) {
            listOfNotNull(trabalhando?.let { "Aguarde: $it…" }, recado).forEach {
                Text(
                    it,
                    Modifier.fillMaxWidth().background(Cores.Texto, Raio).padding(14.dp),
                    color = Cores.Fundo, fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
