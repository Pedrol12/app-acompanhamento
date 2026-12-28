// O dia como a tela mostra: o que veio do servidor mais o que ainda está na fila, com o resumo recalculado.
package br.com.acompanhamento.dados

import br.com.acompanhamento.calculo.Comido
import br.com.acompanhamento.calculo.Peso
import br.com.acompanhamento.calculo.Resumo
import br.com.acompanhamento.calculo.diaMes
import br.com.acompanhamento.calculo.inicioSemana
import br.com.acompanhamento.calculo.resumoDoDia
import br.com.acompanhamento.calculo.proteinaTexto
import br.com.acompanhamento.calculo.inteiroBr
import br.com.acompanhamento.calculo.somaDosRegistros

/** id = já está no servidor; filaId = lançado neste aparelho. */
data class Lancado(
    val id: Long?, val filaId: Long?, val tipo: String, val refeicao: String?, val nome: String, val detalhe: String,
    val kcal: Double, val proteina: Double?, val livre: Boolean, val aEnviar: Boolean,
)

data class Visao(
    val data: String,
    val registros: List<Lancado>,
    val resumo: Resumo,
    val metas: Metas,
    val meus: List<AlimentoMeu>,
    val livre: Livre?,
    val fechado: Boolean,
    /** false = este dia ainda não veio do servidor. */
    val doServidor: Boolean,
    val soAgua: Boolean = false,
    /** Alimentos novos lançados neste celular que o servidor talvez ainda não liste. */
    val novos: List<Novo> = emptyList(),
) {
    val temAEnviar get() = registros.any { it.aEnviar }
    fun ehSoBebida(r: Lancado, marca: String) = r.tipo == "bebida" || r.detalhe.split(" · ").contains(marca)
}

fun refeicaoBase(valor: String?): String? = valor?.substringBefore('#')

fun montarVisao(
    data: String, dia: DiaServidor?, fila: List<ItemFila>, perfil: PerfilServidor?, fatorPadrao: Double,
    salvos: List<AlimentoMeu>? = null,
): Visao {
    val registros = dia?.registros.orEmpty().map {
        Lancado(it.id, null, it.tipo, it.refeicao, it.nome, it.detalhe.orEmpty(), it.kcal, it.proteina, it.livre == 1, false)
    }.toMutableList()
    val doDia = fila.filter { it.data == data && it.estado != RECUSADO }.sortedBy { it.id }
    for (i in doDia) {
        // Refeição: a escolha nova substitui a anterior, como no servidor.
        if (i.refeicao != null) registros.removeAll { refeicaoBase(it.refeicao) == i.refeicao }
        registros += Lancado(null, i.id, i.tipo, i.refeicao, i.nome, i.detalhe, i.kcal, i.proteina, i.livre, i.estado == PENDENTE)
    }
    // Lançar comida ou bebida reabre o dia.
    val fechado = dia?.fechado == true && doDia.isEmpty()
    val comidos = registros.map { Comido(it.kcal, it.proteina) }
    val resumo = if (dia != null) {
        // O gasto não depende do que se come: vale o do servidor, e o déficit é refeito aqui.
        val soma = somaDosRegistros(comidos)
        val gasto = dia.resumo.gasto
        soma.copy(falta = dia.resumo.falta, gasto = gasto, deficit = gasto?.let { it - soma.comidas }, completo = fechado)
    } else if (perfil == null) {
        somaDosRegistros(comidos) // perfil não carregado não é o mesmo que perfil incompleto
    } else {
        val pesos = perfil.pesoG?.let { listOf(Peso(data, it)) }.orEmpty()
        resumoDoDia(data, perfil.paraCalculo(), pesos, comidos, fatorPadrao = fatorPadrao)
    }
    val semana = inicioSemana(data)
    val livreNaFila = fila.filter { it.livre && it.estado != RECUSADO && inicioSemana(it.data) == semana }.minByOrNull { it.id }
    val livre = dia?.livre ?: livreNaFila?.let { Livre(it.data, listOf(it.nome)) }
    val metas = dia?.metas ?: Metas(perfil?.perfil?.metaKcal, perfil?.perfil?.metaProteina)
    val bebeu = doDia.any { it.tipo == "bebida" && it.nome != "Água" }
    return Visao(
        data, registros, resumo, metas, salvos ?: dia?.meus.orEmpty(), livre, fechado, dia != null,
        soAgua = dia?.soAgua == true && !bebeu, novos = novosDaFila(fila),
    )
}

/** Aviso para um dia que ainda não veio do servidor. */
fun avisoDoDia(v: Visao): String? =
    if (v.doServidor) null else "Este dia ainda não foi carregado. Aparece só o que foi lançado neste celular."

/** Cartão de recusa: o que foi digitado não se perde de vista. */
fun textoDaRecusa(r: ItemFila): String {
    val dados = listOf(r.detalhe, inteiroBr(r.kcal) + " kcal", proteinaTexto(r.proteina)).filter { it.isNotEmpty() }
    return "Não foi salvo: ${r.nome} (${diaMes(r.data)}). ${dados.joinToString(" · ")}. ${r.erro}"
}
