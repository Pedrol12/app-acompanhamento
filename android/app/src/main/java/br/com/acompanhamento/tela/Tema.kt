// Cores (só preto, branco e cinza) e letras, iguais às de public/css/base.css.
package br.com.acompanhamento.tela

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object Cores {
    val Fundo = Color(0xFF000000)
    val Cartao = Color(0xFF131313)
    val Campo = Color(0xFF1D1D1D)
    val Texto = Color(0xFFFFFFFF)
    val Suave = Color(0xFFB0B0B0)
    val Borda = Color(0xFF5C5C5C)
    val Linha = Color(0xFF2A2A2A)
}

@Composable
fun Tema(conteudo: @Composable () -> Unit) {
    val cores = darkColorScheme(
        primary = Cores.Texto, onPrimary = Cores.Fundo, secondary = Cores.Texto, onSecondary = Cores.Fundo,
        secondaryContainer = Cores.Campo, onSecondaryContainer = Cores.Texto, tertiary = Cores.Texto,
        background = Cores.Fundo, onBackground = Cores.Texto, surface = Cores.Cartao, onSurface = Cores.Texto,
        surfaceVariant = Cores.Campo, onSurfaceVariant = Cores.Suave, outline = Cores.Borda, error = Cores.Texto,
        surfaceContainer = Cores.Cartao, surfaceContainerHigh = Cores.Cartao, surfaceContainerHighest = Cores.Campo,
    )
    val letras = Typography(
        headlineLarge = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 35.sp),
        titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, lineHeight = 26.sp),
        titleMedium = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold, lineHeight = 23.sp),
        bodyLarge = TextStyle(fontSize = 17.sp, lineHeight = 24.sp),
        bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 21.sp),
    )
    MaterialTheme(colorScheme = cores, typography = letras, content = conteudo)
}
