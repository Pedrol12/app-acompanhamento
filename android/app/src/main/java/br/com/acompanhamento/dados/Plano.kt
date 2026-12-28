// Plano (pratos, alimentos, bebidas), lido de assets/plano.json.
package br.com.acompanhamento.dados

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable data class Refeicao(val id: String, val rotulo: String)
@Serializable data class DiaPlano(val cobradas: List<Refeicao>, val doDia: Map<String, String>)
@Serializable data class Prato(val prato: String, val domingo: Boolean, val nome: String, val kcal: Double, val proteina: Double)
@Serializable data class Alimento(val id: String, val nome: String, val porcao: String, val kcal: Double, val proteina: Double)
@Serializable data class Bebida(val id: String, val nome: String, val kcal100: Double, val proteina100: Double)
@Serializable data class Tamanho(val nome: String, val ml: Int)

@Serializable
data class Plano(
    val fatorPadrao: Double,
    val fimDeSemana: List<String>,
    val sabado: String,
    val refeicoes: List<Refeicao>,
    val dias: List<DiaPlano>,
    val pratos: Map<String, List<Prato>>,
    val alimentos: List<Alimento>,
    val bebidas: List<Bebida>,
    val tamanhos: List<Tamanho>,
    val marcaBebida: String,
) {
    companion object {
        fun ler(texto: String): Plano = Json.decodeFromString(serializer(), texto)
    }
}
