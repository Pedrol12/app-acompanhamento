// O que o app usa das respostas de GET /api/dia e GET /api/perfil (o resto é ignorado).
package br.com.acompanhamento.dados

import br.com.acompanhamento.calculo.Perfil
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

val JSON = Json { ignoreUnknownKeys = true; coerceInputValues = true }

@Serializable
data class RegistroServidor(
    val id: Long, val tipo: String, val refeicao: String? = null, val nome: String,
    val detalhe: String? = null, val kcal: Double, val proteina: Double? = null, val livre: Int = 0,
)
@Serializable data class Metas(val kcal: Int? = null, val proteina: Int? = null)
@Serializable data class Livre(val data: String, val nomes: List<String> = emptyList())
@Serializable data class AlimentoMeu(val id: Long, val nome: String, val kcal: Double, val proteina: Double? = null)
@Serializable data class ResumoServidor(val gasto: Double? = null, val falta: List<String> = emptyList())

@Serializable
data class DiaServidor(
    val data: String,
    val metas: Metas = Metas(),
    val registros: List<RegistroServidor> = emptyList(),
    val meus: List<AlimentoMeu> = emptyList(),
    val livre: Livre? = null,
    val fechado: Boolean = false,
    val soAgua: Boolean = false,
    val resumo: ResumoServidor = ResumoServidor(),
)
@Serializable
data class PerfilBanco(
    @SerialName("altura_cm") val alturaCm: Int? = null, val nascimento: String? = null, val sexo: String? = null,
    val fator: Double? = null, @SerialName("meta_kcal") val metaKcal: Int? = null, @SerialName("meta_proteina") val metaProteina: Int? = null,
)
@Serializable
data class PerfilServidor(val perfil: PerfilBanco? = null, @SerialName("peso_g") val pesoG: Int? = null) {
    fun paraCalculo() = perfil?.let { Perfil(it.alturaCm, it.nascimento, it.sexo, it.fator) }
}
