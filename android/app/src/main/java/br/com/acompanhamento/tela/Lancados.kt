// Cartão "Por fora e bebidas": botões dos formulários e o que já foi lançado, com desfazer.
package br.com.acompanhamento.tela

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.acompanhamento.calculo.diaMes
import br.com.acompanhamento.calculo.inteiroBr
import br.com.acompanhamento.dados.Visao

@Composable
fun CartaoLancados(v: Visao, hoje: String, modelo: HojeModelo) = Cartao {
    var painel by rememberSaveable { mutableStateOf<String?>(null) }
    Titulo("Por fora e bebidas")
    Suave(v.livre?.let { "Refeição livre da semana: usada em ${diaMes(it.data)} (${it.nomes.joinToString()})." } ?: "Refeição livre da semana: ainda não usada.")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Botao("Lançar por fora", Modifier.weight(1f), claro = painel != "fora") { painel = if (painel == "fora") null else "fora" }
        Botao("Bebida", Modifier.weight(1f), claro = painel != "bebida") { painel = if (painel == "bebida") null else "bebida" }
    }
    if (painel == "fora") FormularioPorFora(v, modelo) { painel = null }
    if (painel == "bebida") FormularioBebida(v, modelo) { painel = null }
    val passado = v.data != hoje
    val textoAgua = when {
        v.soAgua -> if (passado) "Só água neste dia: marcado" else "Só água hoje: marcado"
        passado -> "Só água neste dia"
        else -> "Não bebi nada além de água"
    }
    Botao(textoAgua, Modifier.fillMaxWidth(), claro = !v.soAgua) { modelo.soAgua(!v.soAgua) }
    v.registros.filter { it.refeicao == null }.forEach { r ->
        Linha()
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(r.nome + if (r.livre) " (livre)" else "", style = MaterialTheme.typography.titleMedium)
                Suave(
                    r.detalhe + " · " + inteiroBr(r.kcal) + " kcal" + (if (r.proteina == null) " · proteína não informada" else "") +
                        (if (r.aEnviar) " · a enviar" else ""),
                )
            }
            if (r.id != null || r.aEnviar) Botao("Desfazer", claro = true) { modelo.desfazer(r) }
        }
    }
}
