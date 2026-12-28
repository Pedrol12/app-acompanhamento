// Refeições do dia: tocar abre os pratos (de qualquer dia) e "Outro". Uma escolha por refeição.
package br.com.acompanhamento.tela

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.acompanhamento.calculo.diaDaSemana
import br.com.acompanhamento.calculo.diaMes
import br.com.acompanhamento.calculo.inteiroBr
import br.com.acompanhamento.calculo.lerNumero
import br.com.acompanhamento.calculo.proteinaTexto
import br.com.acompanhamento.dados.Pedidos
import br.com.acompanhamento.dados.Prato
import br.com.acompanhamento.dados.Refeicao
import br.com.acompanhamento.dados.Visao
import br.com.acompanhamento.dados.refeicaoBase

private fun valores(kcal: Double, proteina: Double?) = inteiroBr(kcal) + " kcal · " + proteinaTexto(proteina)

@Composable
fun CartaoRefeicoes(v: Visao, modelo: HojeModelo) = Cartao {
    var aberta by rememberSaveable { mutableStateOf<String?>(null) }
    var outro by rememberSaveable { mutableStateOf(false) }
    val plano = modelo.plano
    val dia = diaDaSemana(v.data)
    val fimDeSemana = dia == 0 || dia == 6
    val cobradas = plano.dias[dia].cobradas.map { it.id }
    Titulo("Refeições")
    plano.refeicoes.filter { r ->
        (if (fimDeSemana) r.id in plano.fimDeSemana else r.id in cobradas) || v.registros.any { refeicaoBase(it.refeicao) == r.id }
    }.forEach { r ->
        val abrir = { comoOutro: Boolean ->
            if (aberta == r.id && outro == comoOutro) aberta = null else { aberta = r.id; outro = comoOutro }
        }
        val itens = v.registros.filter { refeicaoBase(it.refeicao) == r.id }
        val pratos = plano.pratos[r.id].orEmpty()
        val doDia = plano.dias[dia].doDia[r.id]
        Linha()
        if (itens.isNotEmpty()) {
            Text(r.rotulo + " · feito", style = MaterialTheme.typography.titleMedium)
            itens.forEach { i ->
                Suave(i.nome + " · " + valores(i.kcal, i.proteina) + (if (i.livre) " (livre)" else "") + (if (i.aEnviar) " · a enviar" else ""))
            }
            if (itens.size > 1) Text("Total: " + valores(itens.sumOf { it.kcal }, itens.sumOf { it.proteina ?: 0.0 }))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Botao("Trocar", Modifier.weight(1f), claro = true) { abrir(false) }
                val primeiro = itens.first()
                if (primeiro.id != null || primeiro.aEnviar) Botao("Desfazer", Modifier.weight(1f), claro = true) { modelo.desfazer(primeiro) }
            }
        } else {
            Botao(r.rotulo, Modifier.fillMaxWidth(), claro = true) { abrir(false) }
            if (dia == 6 && r.id == "almoco") {
                Suave(plano.sabado)
                Botao("Comi fora", Modifier.fillMaxWidth()) { abrir(true) }
            } else {
                pratos.find { it.prato == doDia }?.let { Suave("Do dia: " + it.nome) }
            }
        }
        if (aberta == r.id) {
            if (outro) FormularioOutro(v, r, modelo) { aberta = null }
            else {
                Pratos(r, pratos, doDia, dia == 0) { p -> modelo.lancar({ dia -> Pedidos.prato(dia, r, p) }) { aberta = null } }
                Botao("Outro", Modifier.fillMaxWidth(), claro = true) { outro = true }
            }
        }
    }
}

@Composable
private fun Pratos(r: Refeicao, pratos: List<Prato>, doDia: String?, domingoPrimeiro: Boolean, comer: (Prato) -> Unit) {
    val (domingo, semana) = pratos.sortedByDescending { it.prato == doDia }.partition { it.domingo }
    val grupos = listOf("Segunda a sexta" to semana, "Domingo" to domingo)
    (if (domingoPrimeiro) grupos.reversed() else grupos).filter { it.second.isNotEmpty() }.forEach { (nome, lista) ->
        if (domingo.isNotEmpty()) Text(nome, style = MaterialTheme.typography.titleMedium)
        lista.forEach { p ->
            OutlinedButton(
                onClick = { comer(p) }, shape = Raio, border = BorderStroke(2.dp, Cores.Borda),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Column(Modifier.fillMaxWidth()) {
                    Text((if (r.id == "depois") "Opção ${p.prato}: " else "") + p.nome, style = MaterialTheme.typography.titleMedium, color = Cores.Texto)
                    Suave((if (p.prato == doDia) "Do dia · " else "") + valores(p.kcal, p.proteina))
                }
            }
        }
    }
}

/** Marca de refeição livre: uma por semana, os itens todos do mesmo dia. */
@Composable
fun MarcaLivre(v: Visao, marcada: Boolean, mudou: (Boolean) -> Unit) {
    val outroDia = v.livre != null && v.livre.data != v.data
    val texto = when {
        outroDia -> "Refeição livre já usada em " + diaMes(v.livre!!.data)
        v.livre != null -> "Faz parte da refeição livre"
        else -> "É a refeição livre da semana"
    }
    Marca(texto, marcada && !outroDia, !outroDia, mudou)
}

@Composable
private fun FormularioOutro(v: Visao, r: Refeicao, modelo: HojeModelo, fechar: () -> Unit) {
    var nome by rememberSaveable { mutableStateOf("") }
    var kcal by rememberSaveable { mutableStateOf("") }
    var proteina by rememberSaveable { mutableStateOf("") }
    var livre by rememberSaveable { mutableStateOf(false) }
    Campo("O que comeu", nome, { nome = it })
    Campo("kcal", kcal, { kcal = it }, numero = true)
    Campo("Proteína em g (opcional)", proteina, { proteina = it }, numero = true)
    MarcaLivre(v, livre) { livre = it }
    Botao("Salvar", Modifier.fillMaxWidth()) {
        modelo.lancar({ dia ->
            Pedidos.outro(dia, r, nome, lerNumero(kcal), lerOpcional(proteina), livre && (v.livre == null || v.livre.data == v.data))
        }, fechar)
    }
}

// Vazio = não informado; texto que não é número vira -1 para ser recusado.
fun lerOpcional(texto: String): Double? = if (texto.isBlank()) null else lerNumero(texto) ?: -1.0
