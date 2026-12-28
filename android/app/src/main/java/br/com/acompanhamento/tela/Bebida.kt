// "Bebida": escolhe a bebida e os ml, ou outra com as calorias digitadas.
package br.com.acompanhamento.tela

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.acompanhamento.calculo.lerNumero
import br.com.acompanhamento.dados.Pedidos
import br.com.acompanhamento.dados.Visao

@Composable
fun FormularioBebida(v: Visao, modelo: HojeModelo, fechar: () -> Unit) {
    val bebidas = modelo.plano.bebidas
    var id by rememberSaveable { mutableStateOf("agua") }
    var menu by remember { mutableStateOf(false) }
    var ml by rememberSaveable { mutableStateOf("") }
    var nome by rememberSaveable { mutableStateOf("") }
    var kcal by rememberSaveable { mutableStateOf("") }
    var livre by rememberSaveable { mutableStateOf(false) }
    val atual = bebidas.find { it.id == id }

    Box {
        Botao("Bebida: " + (atual?.nome ?: "Outra bebida"), Modifier.fillMaxWidth(), claro = true) { menu = true }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            (bebidas.map { it.id to it.nome } + ("outra" to "Outra bebida")).forEach { (valor, texto) ->
                DropdownMenuItem(text = { Text(texto) }, onClick = { id = valor; menu = false })
            }
        }
    }
    if (atual == null) {
        Campo("Nome", nome, { nome = it })
        Campo("kcal (do que bebeu)", kcal, { kcal = it }, numero = true)
    }
    Campo("Quantidade em ml", ml, { ml = it }, numero = true)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        modelo.plano.tamanhos.forEach { t -> Botao("${t.nome}\n${t.ml}", Modifier.weight(1f), claro = true) { ml = t.ml.toString() } }
    }
    MarcaLivre(v, livre) { livre = it }
    Botao("Salvar bebida", Modifier.fillMaxWidth()) {
        modelo.lancar({ dia ->
            Pedidos.bebida(dia, atual, lerNumero(ml), nome, lerNumero(kcal), livre && (v.livre == null || v.livre.data == v.data))
        }, fechar)
    }
}
