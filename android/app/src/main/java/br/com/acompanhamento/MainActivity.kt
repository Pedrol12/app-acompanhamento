// Única tela do Android: desenha o app em Compose.
package br.com.acompanhamento

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import br.com.acompanhamento.tela.Raiz
import br.com.acompanhamento.tela.Tema

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val escuro = SystemBarStyle.dark(android.graphics.Color.BLACK)
        enableEdgeToEdge(statusBarStyle = escuro, navigationBarStyle = escuro)
        setContent { Tema { Raiz((application as App).repositorio) } }
    }
}
