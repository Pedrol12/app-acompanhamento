// Alimentos salvos conhecidos no aparelho: os do servidor e os novos ainda na fila.
package br.com.acompanhamento.dados

import java.text.Normalizer
import java.util.Locale
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Último envio guardado com a lista de salvos do servidor. */
const val MEUS = "meus"

data class Novo(val nome: String, val kcal: Double, val proteina: Double?, val pendente: Boolean)

/** Igual a chaveDoNome do servidor (e ao nomeLimpo antes dela): sem acento, sem maiúscula, sem espaço sobrando. */
fun chaveDoNome(nome: String): String = Normalizer.normalize(nome.trim().replace(Regex("\\s+"), " "), Normalizer.Form.NFD)
    .replace(Regex("\\p{M}"), "").lowercase(Locale.forLanguageTag("pt-BR"))

fun novosDaFila(fila: List<ItemFila>): List<Novo> = fila.filter { it.estado != RECUSADO }.sortedBy { it.id }.mapNotNull { item ->
    val novo = runCatching { JSON.parseToJsonElement(item.corpo).jsonObject["novo"] as? JsonObject }.getOrNull() ?: return@mapNotNull null
    Novo(
        novo["nome"]!!.jsonPrimitive.content, novo["kcal"]!!.jsonPrimitive.doubleOrNull ?: 0.0,
        novo["proteina"]?.jsonPrimitive?.doubleOrNull, item.estado == PENDENTE,
    )
}

/** meu = id no servidor; nulo se o salvo só existe na fila. */
fun acharSalvo(v: Visao, nome: String): Escolhido? {
    val chave = chaveDoNome(nome)
    if (chave.isEmpty()) return null
    val doServidor = v.meus.find { chaveDoNome(it.nome) == chave }
    val daFila = v.novos.lastOrNull { chaveDoNome(it.nome) == chave }
    // O que ainda vai ser enviado vale mais que o que o servidor tinha.
    val valores = daFila?.takeIf { it.pendente || doServidor == null }
    return when {
        valores != null -> Escolhido(null, doServidor?.id, valores.nome, "porção", valores.kcal, valores.proteina)
        doServidor != null -> Escolhido(null, doServidor.id, doServidor.nome, "porção", doServidor.kcal, doServidor.proteina)
        else -> null
    }
}
