// "Fechei o dia", com confirmação se faltarem refeições do plano. Precisa de internet.
package br.com.acompanhamento.tela

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import br.com.acompanhamento.calculo.diaDaSemana
import br.com.acompanhamento.dados.Visao
import br.com.acompanhamento.dados.refeicaoBase

@Composable
fun Fechamento(v: Visao, modelo: HojeModelo) {
    var confirmar by rememberSaveable { mutableStateOf(false) }
    if (v.fechado) {
        Botao("Dia fechado (tocar para reabrir)", Modifier.fillMaxWidth(), claro = true) { modelo.fechar(false) }
        return
    }
    val faltam = modelo.plano.dias[diaDaSemana(v.data)].cobradas.filter { c -> v.registros.none { refeicaoBase(it.refeicao) == c.id } }
    // Sem comida nenhuma o servidor recusa: não precisa perguntar.
    val perguntar = faltam.isNotEmpty() && v.registros.any { !v.ehSoBebida(it, modelo.plano.marcaBebida) }
    if (perguntar && confirmar) {
        Cartao {
            Text("Faltam refeições do plano: " + faltam.joinToString { it.rotulo } + ".")
            Botao("Fechar mesmo assim", Modifier.fillMaxWidth()) { confirmar = false; modelo.fechar(true) }
            Botao("Voltar", Modifier.fillMaxWidth(), claro = true) { confirmar = false }
        }
    } else {
        Botao("Fechei o dia", Modifier.fillMaxWidth()) { if (perguntar) confirmar = true else modelo.fechar(true) }
    }
}
