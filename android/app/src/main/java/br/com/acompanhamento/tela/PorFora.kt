// "Lançar por fora": alimento da lista, salvo por ele ou novo.
package br.com.acompanhamento.tela

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import br.com.acompanhamento.calculo.inteiroBr
import br.com.acompanhamento.calculo.lerNumero
import br.com.acompanhamento.calculo.proteinaTexto
import br.com.acompanhamento.dados.Escolhido
import br.com.acompanhamento.dados.Pedidos
import br.com.acompanhamento.dados.Visao
import br.com.acompanhamento.dados.acharSalvo
import java.text.Normalizer

private fun semAcento(t: String) = Normalizer.normalize(t, Normalizer.Form.NFD).replace(Regex("\\p{M}"), "").lowercase()

@Composable
fun FormularioPorFora(v: Visao, modelo: HojeModelo, fechar: () -> Unit) {
    val todos = v.meus.map { Escolhido(null, it.id, it.nome, "porção", it.kcal, it.proteina) } +
        modelo.plano.alimentos.map { Escolhido(it.id, null, it.nome, it.porcao, it.kcal, it.proteina) }
    var novo by rememberSaveable { mutableStateOf(false) }
    var busca by rememberSaveable { mutableStateOf("") }
    var escolhido by rememberSaveable { mutableStateOf<String?>(null) }
    var nome by rememberSaveable { mutableStateOf("") }
    var kcal by rememberSaveable { mutableStateOf("") }
    var proteina by rememberSaveable { mutableStateOf("") }
    var quantidade by rememberSaveable { mutableStateOf("1") }
    var livre by rememberSaveable { mutableStateOf(false) }
    var existe by rememberSaveable { mutableStateOf(false) }
    fun enviar(a: Escolhido, usarSalvo: Boolean = false, atualizar: Boolean = false) = modelo.lancar({ dia ->
        Pedidos.porFora(
            dia, a, lerNumero(quantidade), livre && (v.livre == null || v.livre.data == v.data),
            usarSalvo = usarSalvo, atualizar = atualizar,
        )
    }, fechar)
    fun digitado() = Escolhido(null, null, nome, "porção", lerNumero(kcal) ?: -1.0, lerOpcional(proteina))
    fun chave(a: Escolhido) = a.alimento ?: ("meu:" + a.meu)
    val atual = todos.find { chave(it) == escolhido }

    Botao(if (novo) "Voltar para a busca" else "Alimento novo", Modifier.fillMaxWidth(), claro = true) { novo = !novo }
    if (novo) {
        Campo("Nome do alimento", nome, { nome = it; existe = false })
        Campo("kcal (por porção)", kcal, { kcal = it }, numero = true)
        Campo("Proteína em g (opcional)", proteina, { proteina = it }, numero = true)
    } else {
        Campo("Buscar alimento", busca, { busca = it; escolhido = null })
        if (atual != null) {
            Aviso("${atual.nome}: ${atual.porcao} = ${inteiroBr(atual.kcal)} kcal, ${proteinaTexto(atual.proteina)}")
        } else {
            val termo = semAcento(busca.trim())
            val achados = if (termo.isEmpty()) todos.take(v.meus.size) else todos.filter { semAcento(it.nome).contains(termo) }
            achados.take(8).forEach { a -> Botao(a.nome, Modifier.fillMaxWidth(), claro = true) { escolhido = chave(a) } }
            if (termo.isNotEmpty() && achados.isEmpty()) Suave("Não achei. Use Alimento novo.")
        }
    }
    Campo("Quantidade (porções)", quantidade, { quantidade = it }, numero = true)
    MarcaLivre(v, livre) { livre = it }
    val salvo = if (novo && existe) acharSalvo(v, nome) else null
    if (salvo != null) {
        Aviso("Já existe ${salvo.nome} salvo: ${inteiroBr(salvo.kcal)} kcal, ${proteinaTexto(salvo.proteina)}.")
        // Sem id o salvo ainda está na fila: vai como novo e o envio troca pelo salvo.
        Botao("Usar o salvo", Modifier.fillMaxWidth()) { enviar(salvo, usarSalvo = salvo.meu == null) }
        Botao("Atualizar o salvo", Modifier.fillMaxWidth(), claro = true) { enviar(digitado(), atualizar = true) }
    } else Botao("Salvar", Modifier.fillMaxWidth()) {
        val a = if (novo) digitado() else atual
        when {
            a == null -> modelo.dizer("Escolha o alimento.")
            novo && acharSalvo(v, nome) != null -> existe = true
            else -> enviar(a)
        }
    }
}
