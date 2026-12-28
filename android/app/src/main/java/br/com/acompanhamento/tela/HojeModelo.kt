// Estado da tela Hoje: dia escolhido, dados do dia, recados e ações. Lançar nunca espera a rede.
package br.com.acompanhamento.tela

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.acompanhamento.calculo.diaMes
import br.com.acompanhamento.calculo.hojeBrasil
import br.com.acompanhamento.dados.ENVIADO
import br.com.acompanhamento.dados.EntradaInvalida
import br.com.acompanhamento.dados.Envio
import br.com.acompanhamento.dados.ItemFila
import br.com.acompanhamento.dados.Lancado
import br.com.acompanhamento.dados.RECUSADO
import br.com.acompanhamento.dados.Repositorio
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val DATA = "data"

@OptIn(ExperimentalCoroutinesApi::class)
class HojeModelo(
    private val repositorio: Repositorio,
    private val estado: SavedStateHandle = SavedStateHandle(),
    private val relogioDoDia: () -> String = ::hojeBrasil,
) : ViewModel() {
    val plano = repositorio.plano
    private val escolhida = estado.getStateFlow<String?>(DATA, null) // null = hoje; sobrevive ao app ser recriado
    private val hoje = MutableStateFlow(relogioDoDia())
    val data = combine(escolhida, hoje) { e, h -> e ?: h }.stateIn(viewModelScope, SharingStarted.Eagerly, diaAberto())
    val hojeAtual = hoje
    val visao = data.flatMapLatest { repositorio.observarDia(it) }.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val recusas = repositorio.envios.map { l -> l.filter { it.estado == RECUSADO } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val semConexao = MutableStateFlow(false)
    val recado = MutableStateFlow<String?>(null)
    /** Ação que depende da rede em andamento ("desfazendo", "saindo"...). */
    val trabalhando = MutableStateFlow<String?>(null)
    private var gravando = false
    private val descartando = mutableSetOf<Long>()
    private var relogio: Job? = null

    init {
        // Algo do dia aberto acabou de chegar ao servidor: busca o dia de novo.
        viewModelScope.launch {
            repositorio.envios.collect { itens ->
                if (itens.any { it.estado == ENVIADO && it.data == diaAberto() }) buscar(diaAberto())
            }
        }
    }

    private fun diaAberto() = escolhida.value ?: hoje.value

    private suspend fun buscar(dia: String) {
        val certo = repositorio.atualizar(dia)
        if (dia == diaAberto()) semConexao.value = !certo
    }

    /** Ao abrir, voltar ao app ou trocar de dia. */
    fun atualizar() {
        hoje.value = relogioDoDia()
        val dia = diaAberto()
        viewModelScope.launch {
            avisarReabertura(repositorio.enviarPendentes().reabriu)
            buscar(dia)
        }
    }

    fun escolher(dia: String) {
        estado[DATA] = dia.takeIf { it < hoje.value }
        atualizar()
    }

    fun dizer(texto: String) {
        recado.value = texto
        relogio?.cancel()
        relogio = viewModelScope.launch { delay(4000); recado.value = null }
    }

    private fun avisarReabertura(reabriu: Boolean) {
        if (reabriu) dizer("O dia foi reaberto. Toque em Fechei o dia de novo.")
    }

    // A meia-noite pode ter passado com o app aberto. true = a tela estava em "Hoje" e mudou de dia.
    private fun virouODia(): Boolean {
        val agora = relogioDoDia()
        if (agora == hoje.value) return false
        hoje.value = agora
        if (escolhida.value != null) return false // um dia passado aberto de propósito continua aberto
        viewModelScope.launch { buscar(agora) }
        return true
    }

    /** montar confere o que foi digitado; depois roda assim que gravou na fila, sem esperar a rede. */
    fun lancar(montar: (String) -> ItemFila, depois: () -> Unit) {
        if (gravando) return dizer("Já estou salvando.")
        val virou = virouODia()
        val item = try {
            montar(diaAberto())
        } catch (e: EntradaInvalida) {
            return dizer(e.message.orEmpty())
        }
        gravando = true
        viewModelScope.launch {
            try {
                repositorio.lancar(item)
                depois()
                dizer(if (virou) "Virou o dia: anotado em hoje, ${diaMes(item.data)}." else "Anotado.")
            } finally {
                gravando = false
            }
            enviar()
        }
    }

    // Em outra tarefa: com internet lenta demora, e sem rede o item continua "a enviar".
    private fun enviar() = viewModelScope.launch {
        val r = repositorio.enviarPendentes()
        avisarReabertura(r.reabriu)
        if (r.envio != Envio.SEM_SESSAO) semConexao.value = r.envio == Envio.TENTAR_DEPOIS
    }

    // Uma ação de rede por vez; o toque a mais recebe a explicação.
    private fun comRede(fazendo: String, acao: suspend () -> String?) {
        trabalhando.value?.let { return dizer("Espere: ainda estou $it.") }
        trabalhando.value = fazendo
        viewModelScope.launch {
            try { acao()?.let { dizer(it) } } finally { trabalhando.value = null }
        }
    }

    fun desfazer(r: Lancado) {
        val filaId = r.filaId
        val id = r.id
        if (filaId != null && r.aEnviar) {
            if (!descartando.add(filaId)) return
            viewModelScope.launch {
                try { repositorio.descartar(filaId)?.let { dizer(it) } } finally { descartando.remove(filaId) }
            }
        } else if (id != null) {
            val dia = diaAberto()
            comRede("desfazendo") { repositorio.desfazer(dia, id) }
        }
    }

    fun fechar(fechado: Boolean) {
        val dia = diaAberto()
        comRede(if (fechado) "fechando o dia" else "reabrindo o dia") { repositorio.fecharDia(dia, fechado) }
    }

    fun soAgua(marcar: Boolean) {
        val dia = diaAberto()
        comRede("marcando só água") { repositorio.soAgua(dia, marcar) }
    }

    fun dispensar(filaId: Long) {
        viewModelScope.launch { repositorio.dispensarRecusa(filaId) }
    }

    fun sair() = comRede("saindo") { repositorio.sair(); null }
}
