// Monta o item da fila de cada lançamento: o JSON que o servidor recebe e a cópia mostrada enquanto não chega.
package br.com.acompanhamento.dados

import br.com.acompanhamento.calculo.decimalBr
import java.util.UUID
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/** Alimento escolhido em "Lançar por fora": da lista (alimento), salvo (meu) ou novo (os dois nulos). */
data class Escolhido(val alimento: String?, val meu: Long?, val nome: String, val porcao: String, val kcal: Double, val proteina: Double?)

class EntradaInvalida(codigo: String) : Exception(mensagem(codigo))

private fun exigir(certo: Boolean, codigo: String) {
    if (!certo) throw EntradaInvalida(codigo)
}
private fun nomeLimpo(v: String): String {
    val t = v.trim().replace(Regex("\\s+"), " ")
    exigir(t.isNotEmpty() && t.length <= 80, "nome_invalido")
    return t
}
private fun kcalValida(v: Double?): Double {
    exigir(v != null && v in 0.0..5000.0, "kcal_invalida")
    return v!!
}
private fun proteinaValida(texto: Double?): Double? {
    exigir(texto == null || texto in 0.0..500.0, "proteina_invalida")
    return texto
}
private fun corpo(data: String, chave: String, campos: JsonObjectBuilder.() -> Unit) =
    buildJsonObject { put("data", data); put("chave_envio", chave); campos() }.toString()

object Pedidos {
    private const val REGISTROS = "/api/registros"
    private fun novaChave() = UUID.randomUUID().toString() // v4 minúsculo, como o servidor exige

    fun prato(data: String, refeicao: Refeicao, p: Prato, chave: String = novaChave()) = ItemFila(
        data = data, caminho = REGISTROS, tipo = "refeicao", refeicao = refeicao.id,
        corpo = corpo(data, chave) { put("tipo", "refeicao"); put("refeicao", refeicao.id); put("prato", p.prato) },
        nome = p.nome, detalhe = refeicao.rotulo, kcal = p.kcal, proteina = p.proteina, livre = false,
    )

    fun outro(data: String, refeicao: Refeicao, nome: String, kcal: Double?, proteina: Double?, livre: Boolean, chave: String = novaChave()): ItemFila {
        val n = nomeLimpo(nome)
        val k = kcalValida(kcal)
        val p = proteinaValida(proteina)
        return ItemFila(
            data = data, caminho = "/api/registros/foto", tipo = "refeicao", refeicao = refeicao.id,
            corpo = corpo(data, chave) {
                put("refeicao", refeicao.id); put("origem", "manual"); put("livre", livre)
                putJsonArray("itens") { add(buildJsonObject { put("nome", n); put("kcal", k); put("proteina", p) }) }
            },
            nome = n, detalhe = "", kcal = k, proteina = p, livre = livre,
        )
    }

    fun porFora(
        data: String, a: Escolhido, quantidade: Double?, livre: Boolean, chave: String = novaChave(),
        usarSalvo: Boolean = false, atualizar: Boolean = false,
    ): ItemFila {
        exigir(quantidade != null && quantidade in 0.1..50.0, "quantidade_invalida")
        val q = quantidade!!
        val novo = a.alimento == null && a.meu == null
        val nome = if (novo) nomeLimpo(a.nome) else a.nome
        if (novo) { kcalValida(a.kcal); proteinaValida(a.proteina) }
        return ItemFila(
            data = data, caminho = REGISTROS, tipo = "alimento", refeicao = null,
            corpo = corpo(data, chave) {
                put("tipo", "alimento"); put("quantidade", q); put("livre", livre)
                when {
                    a.alimento != null -> put("alimento", a.alimento)
                    a.meu != null -> put("meu", a.meu)
                    else -> {
                        putJsonObject("novo") { put("nome", nome); put("kcal", a.kcal); put("proteina", a.proteina) }
                        if (atualizar) put("atualizar", true)
                        if (usarSalvo) put(USAR_SALVO, true) // só o app lê; o servidor ignora
                    }
                }
            },
            nome = nome, detalhe = decimalBr(q) + " x " + a.porcao, kcal = a.kcal * q, proteina = a.proteina?.times(q), livre = livre,
        )
    }

    /** b nulo = outra bebida, com nome e kcal digitados. */
    fun bebida(data: String, b: Bebida?, ml: Double?, nome: String, kcal: Double?, livre: Boolean, chave: String = novaChave()): ItemFila {
        exigir(ml != null && ml % 1.0 == 0.0 && ml in 1.0..5000.0, "ml_invalido")
        val m = ml!!.toInt()
        val n = b?.nome ?: nomeLimpo(nome)
        val k = if (b != null) b.kcal100 * m / 100 else kcalValida(kcal)
        return ItemFila(
            data = data, caminho = REGISTROS, tipo = "bebida", refeicao = null,
            corpo = corpo(data, chave) {
                put("tipo", "bebida"); put("bebida", b?.id ?: "outra"); put("ml", m); put("livre", livre)
                if (b == null) { put("nome", n); put("kcal", k) }
            },
            nome = n, detalhe = "$m ml", kcal = k, proteina = if (b != null) b.proteina100 * m / 100 else 0.0, livre = livre,
        )
    }
}
