// Liga servidor, banco local e fila. A tela só fala com esta classe.
package br.com.acompanhamento.dados

import br.com.acompanhamento.calculo.hojeBrasil
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class Repositorio(
    endereco: String,
    private val cofre: Cofre,
    private val banco: Consultas,
    val plano: Plano,
    private val agendarEnvio: () -> Unit,
) {
    private val _logado = MutableStateFlow(cofre.ler() != null)
    val logado = _logado.asStateFlow()
    private val api = Api(endereco, cofre, aoPerderSessao = { _logado.value = false })
    private val fila = Fila(banco, api)

    val envios: Flow<List<ItemFila>> = banco.observarFila()

    fun observarDia(data: String): Flow<Visao> = combine(
        banco.observarGuardado(data), banco.observarFila(), banco.observarGuardado(PERFIL), banco.observarGuardado(MEUS),
    ) { dia, itens, perfil, meus ->
        montarVisao(
            data, dia?.let { runCatching { JSON.decodeFromString<DiaServidor>(it) }.getOrNull() }, itens,
            perfil?.let { runCatching { JSON.decodeFromString<PerfilServidor>(it) }.getOrNull() }, plano.fatorPadrao,
            meus?.let { runCatching { JSON.decodeFromString<List<AlimentoMeu>>(it) }.getOrNull() },
        )
    }

    /** Devolve a mensagem de erro, ou null se entrou. */
    suspend fun entrar(senha: String): String? = when (val r = api.entrar(senha)) {
        is Resposta.Ok -> { _logado.value = true; agendarEnvio(); null }
        is Resposta.Recusa -> mensagem(r.codigo)
        else -> mensagem("sem_conexao")
    }

    suspend fun sair() {
        api.sair()
        fila.comTrava { banco.apagarGuardados() } // a fila fica: o que não foi enviado não se perde
        _logado.value = false
    }

    /** Grava na fila (aparece na hora) e pede o envio. */
    suspend fun lancar(item: ItemFila) {
        banco.inserir(item)
        agendarEnvio()
    }

    suspend fun enviarPendentes(): ResultadoEnvio = if (cofre.ler() == null) {
        _logado.value = false
        ResultadoEnvio(Envio.SEM_SESSAO)
    } else fila.enviarTudo()

    /** Busca o dia e o perfil. false = sem conexão. */
    suspend fun atualizar(data: String): Boolean = fila.comTrava {
        val dia = api.buscar("/api/dia?data=$data")
        if (dia !is Resposta.Ok) return@comTrava false
        banco.guardar(Guardado(data, dia.texto))
        // A lista de salvos vale para qualquer dia, inclusive um nunca carregado.
        dia.json["meus"]?.let { banco.guardar(Guardado(MEUS, it.toString())) }
        banco.apagarEnviados(data)
        val perfil = api.buscar("/api/perfil")
        if (perfil is Resposta.Ok) banco.guardar(Guardado(PERFIL, perfil.texto))
        true
    }

    /** Apaga um item que ainda não saiu do aparelho. Devolve a mensagem se não der. */
    suspend fun descartar(filaId: Long): String? =
        if (banco.descartar(filaId) > 0) null else "Já pode ter chegado ao servidor. Espere a internet para desfazer."

    suspend fun dispensarRecusa(filaId: Long) = banco.apagarRecusa(filaId)

    /** Desfazer e fechar o dia precisam de internet. Devolve a mensagem para o usuário, ou null. */
    suspend fun desfazer(data: String, id: Long): String? =
        agora(data, "/api/registros/cancelar", buildJsonObject { put("id", id) }.toString())

    suspend fun fecharDia(data: String, fechado: Boolean): String? = marcarDia(data, "fechado", fechado)

    suspend fun soAgua(data: String, marcar: Boolean): String? = marcarDia(data, "so_agua", marcar)

    // As marcas do dia vão depois de tudo que está na fila (um lançamento posterior as desfaria).
    private suspend fun marcarDia(data: String, campo: String, valor: Boolean): String? {
        if (enviarPendentes().envio != Envio.CONCLUIDO) return "Há lançamentos a enviar. Espere a internet."
        return agora(data, "/api/dia", buildJsonObject { put("data", data); put(campo, valor) }.toString())
    }

    private suspend fun agora(data: String, caminho: String, corpo: String): String? {
        val r = api.enviar(caminho, corpo)
        val texto = when (r) {
            is Resposta.Ok -> if (r.json["reabriu"]?.toString() == "true") "O dia foi reaberto. Toque em Fechei o dia de novo." else null
            is Resposta.Recusa -> mensagem(r.codigo, r.dia)
            Resposta.SemSessao -> return "Entre com a senha de novo."
            is Resposta.Tentar -> return mensagem("sem_conexao")
        }
        atualizar(data)
        if (data != hojeBrasil()) agendarEnvio()
        return texto
    }
}
