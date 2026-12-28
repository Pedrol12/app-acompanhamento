// Cartão do resumo: calorias, proteína, gasto e déficit, com números grandes.
package br.com.acompanhamento.tela

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.acompanhamento.calculo.inteiroBr
import br.com.acompanhamento.dados.Visao
import kotlin.math.abs

@Composable
private fun Numero(rotulo: String, valor: String, modifier: Modifier, textual: Boolean = false) = Column(modifier) {
    Text(valor, fontSize = if (textual) 21.sp else 33.sp, lineHeight = 38.sp, fontWeight = FontWeight.ExtraBold)
    Suave(rotulo)
}

@Composable
fun CartaoResumo(v: Visao) = Cartao {
    val r = v.resumo
    val semPerfil = r.gasto == null
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Numero("kcal comidas" + (v.metas.kcal?.let { " de " + inteiroBr(it.toDouble()) } ?: ""), inteiroBr(r.comidas), Modifier.weight(1f).testTag("comidas"))
        Numero("g de proteína" + (v.metas.proteina?.let { " de $it" } ?: ""), inteiroBr(r.proteina), Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Numero("gasto (estimativa)", r.gasto?.let { inteiroBr(it) + " kcal" } ?: "Sem cálculo", Modifier.weight(1f), semPerfil)
        val deficit = r.deficit
        when {
            deficit == null -> Numero("déficit", "Sem cálculo", Modifier.weight(1f), true)
            !r.completo -> Numero("déficit", "Dia incompleto", Modifier.weight(1f), true)
            else -> Numero((if (deficit >= 0) "déficit" else "superávit") + " (estimativa)", inteiroBr(abs(deficit)) + " kcal", Modifier.weight(1f))
        }
    }
    if (r.semProteina > 0) Suave("Itens sem proteína informada: ${r.semProteina}. O total pode ser maior.")
    if (semPerfil && r.falta.isNotEmpty()) Aviso("Falta no perfil: ${r.falta.joinToString()}. Preencha pelo app web.")
    else if (semPerfil) Suave("O perfil ainda não foi carregado. O gasto aparece depois que o app falar com o servidor.")
    else if (!r.completo) Suave("Toque em Fechei o dia quando tiver lançado tudo.")
}
