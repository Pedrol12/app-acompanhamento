// Datas "AAAA-MM-DD" no fuso de São Paulo, como em public/comum/datas.js, e números em pt-BR.
package br.com.acompanhamento.calculo

import java.text.NumberFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.floor

val NOMES_DIAS = listOf("Domingo", "Segunda", "Terça", "Quarta", "Quinta", "Sexta", "Sábado")

fun hojeBrasil(): String = LocalDate.now(ZoneId.of("America/Sao_Paulo")).toString()
fun somarDias(data: String, n: Int): String = LocalDate.parse(data).plusDays(n.toLong()).toString()
// 0 = domingo ... 6 = sábado.
fun diaDaSemana(data: String): Int = LocalDate.parse(data).dayOfWeek.value % 7
// Segunda-feira da semana.
fun inicioSemana(data: String): String = somarDias(data, -((diaDaSemana(data) + 6) % 7))
fun diaMes(data: String): String = data.substring(8, 10) + "/" + data.substring(5, 7)

private val PT = Locale.forLanguageTag("pt-BR")
fun inteiroBr(n: Double): String = NumberFormat.getIntegerInstance(PT).format(floor(n + 0.5).toLong())
fun decimalBr(n: Double): String =
    NumberFormat.getNumberInstance(PT).apply { maximumFractionDigits = 1 }.format(floor(n * 10 + 0.5) / 10)
fun proteinaTexto(p: Double?): String = if (p == null) "proteína não informada" else decimalBr(p) + " g de proteína"
// "12,5" vira 12.5; vazio ou lixo vira null.
fun lerNumero(texto: String): Double? = texto.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
