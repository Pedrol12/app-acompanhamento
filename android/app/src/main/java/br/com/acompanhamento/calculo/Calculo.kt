// Cálculo de calorias (Mifflin-St Jeor + METs), portado de public/comum/calculo.js. Sem arredondar: quem arredonda é a tela.
package br.com.acompanhamento.calculo

const val MET_MUSCULACAO_PADRAO = 3.5

data class Perfil(val alturaCm: Int?, val nascimento: String?, val sexo: String?, val fator: Double?)
data class Peso(val data: String, val pesoG: Int)
data class Comido(val kcal: Double, val proteina: Double?)
data class Cardio(val met: Double, val minutos: Int)
data class Treino(val musculacaoMin: Int, val series: Int = 0)
data class Resumo(
    val comidas: Double,
    val proteina: Double,
    val semProteina: Int,
    val falta: List<String>,
    val gasto: Double?,
    val deficit: Double?,
    val completo: Boolean,
)

const val MIN_POR_SERIE = 3

fun idade(nascimento: String, data: String): Int {
    val anos = data.substring(0, 4).toInt() - nascimento.substring(0, 4).toInt()
    return if (data.substring(5) < nascimento.substring(5)) anos - 1 else anos
}

fun repouso(kg: Double, alturaCm: Int, anos: Int, sexo: String): Double =
    10 * kg + 6.25 * alturaCm - 5 * anos + if (sexo == "homem") 5 else -161

fun gastoAtividade(met: Double, kg: Double, minutos: Int): Double = (met - 1) * kg * (minutos / 60.0)

// pesos em ordem de data. Último até o dia; se não houver, o primeiro.
fun pesoDoDia(pesos: List<Peso>, data: String): Double? =
    (pesos.lastOrNull { it.data <= data } ?: pesos.firstOrNull())?.let { it.pesoG / 1000.0 }

fun oQueFalta(perfil: Perfil?, pesos: List<Peso>): List<String> = buildList {
    if ((perfil?.alturaCm ?: 0) == 0) add("altura")
    if (perfil?.nascimento.isNullOrEmpty()) add("data de nascimento")
    if (perfil?.sexo.isNullOrEmpty()) add("sexo")
    if (pesos.isEmpty()) add("peso")
}

fun resumoDoDia(
    data: String,
    perfil: Perfil?,
    pesos: List<Peso>,
    registros: List<Comido>,
    cardios: List<Cardio> = emptyList(),
    treinos: List<Treino> = emptyList(),
    fechado: Boolean = false,
    fatorPadrao: Double = 1.2,
): Resumo {
    val base = somaDosRegistros(registros).copy(falta = oQueFalta(perfil, pesos), completo = fechado)
    if (base.falta.isNotEmpty()) return base
    val kg = pesoDoDia(pesos, data)!!
    val p = perfil!!
    val parado = repouso(kg, p.alturaCm!!, idade(p.nascimento!!, data), p.sexo!!)
    val treino = treinos.sumOf {
        val minutos = if (it.musculacaoMin > 0) it.musculacaoMin else it.series * MIN_POR_SERIE
        gastoAtividade(MET_MUSCULACAO_PADRAO, kg, minutos)
    } + cardios.sumOf { gastoAtividade(it.met, kg, it.minutos) }
    val gasto = parado * (p.fator?.takeIf { it > 0 } ?: fatorPadrao) + treino
    return base.copy(gasto = gasto, deficit = gasto - base.comidas)
}

fun somaDosRegistros(registros: List<Comido>) = Resumo(
    comidas = registros.sumOf { it.kcal },
    proteina = registros.sumOf { it.proteina ?: 0.0 },
    semProteina = registros.count { it.proteina == null },
    falta = emptyList(),
    gasto = null,
    deficit = null,
    completo = false,
)
