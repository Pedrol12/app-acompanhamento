// Peças usadas em todas as telas: cartão, botões (48 dp ou mais), campos, marca e textos.
package br.com.acompanhamento.tela

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

val Raio = RoundedCornerShape(14.dp)

@Composable
fun Cartao(conteudo: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxWidth().background(Cores.Cartao, Raio).padding(horizontal = 16.dp, vertical = 18.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp), content = conteudo,
)

@Composable
fun Titulo(texto: String) = Text(texto, style = MaterialTheme.typography.titleLarge)

@Composable
fun Suave(texto: String, modifier: Modifier = Modifier) =
    Text(texto, modifier, color = Cores.Suave, style = MaterialTheme.typography.bodyMedium)

@Composable
fun Aviso(texto: String) = Text(
    texto, Modifier.fillMaxWidth().border(2.dp, Cores.Texto, Raio).padding(horizontal = 14.dp, vertical = 12.dp),
    fontWeight = FontWeight.SemiBold,
)

@Composable
fun Linha() = HorizontalDivider(color = Cores.Linha)

/** claro = só contorno; o padrão é o botão branco. */
@Composable
fun Botao(texto: String, modifier: Modifier = Modifier, claro: Boolean = false, ativo: Boolean = true, aoTocar: () -> Unit) {
    Button(
        onClick = aoTocar, enabled = ativo, shape = Raio, modifier = modifier.heightIn(min = 48.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        border = if (claro) BorderStroke(2.dp, Cores.Borda) else null,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (claro) Cores.Fundo.copy(alpha = 0f) else Cores.Texto,
            contentColor = if (claro) Cores.Texto else Cores.Fundo,
            disabledContainerColor = if (claro) Cores.Fundo.copy(alpha = 0f) else Cores.Texto.copy(alpha = .5f),
            disabledContentColor = if (claro) Cores.Texto.copy(alpha = .5f) else Cores.Fundo,
        ),
    ) { Text(texto, fontWeight = FontWeight.Bold) }
}

@Composable
fun Campo(rotulo: String, valor: String, mudou: (String) -> Unit, modifier: Modifier = Modifier, numero: Boolean = false) =
    OutlinedTextField(
        value = valor, onValueChange = mudou, label = { Text(rotulo) }, singleLine = true, shape = Raio,
        modifier = modifier.fillMaxWidth(),
        keyboardOptions = if (numero) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions.Default,
    )

@Composable
fun Marca(texto: String, marcada: Boolean, ativa: Boolean, mudou: (Boolean) -> Unit) = Row(
    Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value = marcada, enabled = ativa, role = Role.Checkbox, onValueChange = mudou),
    horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
) {
    Checkbox(checked = marcada, onCheckedChange = null, enabled = ativa)
    Text(texto, fontWeight = FontWeight.SemiBold)
}
