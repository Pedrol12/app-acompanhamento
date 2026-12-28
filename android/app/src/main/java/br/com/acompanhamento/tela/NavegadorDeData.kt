// Seletor de dia: anterior, próximo, calendário e voltar para hoje. Nunca no futuro.
package br.com.acompanhamento.tela

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.com.acompanhamento.calculo.NOMES_DIAS
import br.com.acompanhamento.calculo.diaDaSemana
import br.com.acompanhamento.calculo.diaMes
import br.com.acompanhamento.calculo.somarDias
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private fun emMilis(data: String) = LocalDate.parse(data).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NavegadorDeData(data: String, hoje: String, escolher: (String) -> Unit) {
    var calendario by remember { mutableStateOf(false) }
    val semana = NOMES_DIAS[diaDaSemana(data)]
    val nome = when (data) {
        hoje -> "Hoje"
        somarDias(hoje, -1) -> "Ontem"
        else -> semana
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Botao("‹", Modifier.width(56.dp).semantics { contentDescription = "Dia anterior" }, claro = true) { escolher(somarDias(data, -1)) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(nome, style = MaterialTheme.typography.headlineLarge)
                Suave("$semana, ${diaMes(data)}")
            }
            Botao("›", Modifier.width(56.dp).semantics { contentDescription = "Próximo dia" }, claro = true, ativo = data < hoje) {
                escolher(somarDias(data, 1))
            }
        }
        Botao("Escolher data", Modifier.fillMaxWidth(), claro = true) { calendario = true }
        if (data != hoje) Botao("Voltar para hoje", Modifier.fillMaxWidth()) { escolher(hoje) }
    }
    if (calendario) {
        val limite = emMilis(hoje)
        val estado = rememberDatePickerState(
            initialSelectedDateMillis = emMilis(data),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= limite
                override fun isSelectableYear(year: Int) = year in 2000..hoje.take(4).toInt()
            },
        )
        DatePickerDialog(
            onDismissRequest = { calendario = false },
            confirmButton = {
                Botao("Ver o dia") {
                    estado.selectedDateMillis?.let { escolher(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString()) }
                    calendario = false
                }
            },
            dismissButton = { Botao("Voltar", claro = true) { calendario = false } },
        ) { DatePicker(estado) }
    }
}
