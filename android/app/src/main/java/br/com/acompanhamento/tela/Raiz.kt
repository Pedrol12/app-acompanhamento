// Entrada com senha e, depois dela, as quatro abas. Só Hoje tem conteúdo nesta parte.
package br.com.acompanhamento.tela

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import br.com.acompanhamento.dados.Repositorio
import kotlinx.coroutines.launch

private val ABAS = listOf("Hoje", "Cardápio", "Treino", "Evolução")

@Composable
fun Raiz(repositorio: Repositorio) {
    val logado by repositorio.logado.collectAsStateWithLifecycle()
    if (!logado) return Entrada(repositorio)
    var aba by rememberSaveable { mutableStateOf(0) }
    val modelo = viewModel { HojeModelo(repositorio, createSavedStateHandle()) }
    Scaffold(
        containerColor = Cores.Fundo,
        bottomBar = {
            Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(6.dp)) {
                ABAS.forEachIndexed { i, nome ->
                    Botao(nome, Modifier.weight(if (i == 0) .8f else 1f).heightIn(min = 52.dp).padding(horizontal = 1.dp), claro = aba != i) { aba = i }
                }
            }
        },
    ) { espaco ->
        Box(Modifier.fillMaxSize().padding(espaco).imePadding()) {
            if (aba == 0) Hoje(modelo)
            else Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
                Titulo(ABAS[aba])
                Suave("Em breve")
            }
        }
    }
}

@Composable
private fun Entrada(repositorio: Repositorio) {
    var senha by remember { mutableStateOf("") }
    var erro by remember { mutableStateOf<String?>(null) }
    var enviando by remember { mutableStateOf(false) }
    val escopo = rememberCoroutineScope()
    Column(
        Modifier.fillMaxSize().imePadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Titulo("Acompanhamento")
        OutlinedTextField(
            value = senha, onValueChange = { senha = it }, label = { Text("Senha") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(), shape = Raio, modifier = Modifier.fillMaxWidth(),
        )
        erro?.let { Aviso(it) }
        Botao("Entrar", Modifier.fillMaxWidth(), ativo = !enviando && senha.isNotEmpty()) {
            enviando = true
            escopo.launch {
                erro = repositorio.entrar(senha)
                enviando = false
            }
        }
    }
}
