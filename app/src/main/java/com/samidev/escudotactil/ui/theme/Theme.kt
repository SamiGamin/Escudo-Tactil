package com.samidev.escudotactil.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val CianNeon = Color(0xFF00E5FF)
val RosaAlerta = Color(0xFFFF2A6D)
val VerdeOk = Color(0xFF00E676)
val FondoOscuro = Color(0xFF0B0F17)
val SuperficieTarjeta = Color(0xFF141B29)
val TextoSecundario = Color(0xFF94A3B8)

private val EsquemaOscuroEscudo = darkColorScheme(
    primary = CianNeon,
    onPrimary = Color(0xFF001F24),
    secondary = RosaAlerta,
    background = FondoOscuro,
    surface = SuperficieTarjeta,
    onBackground = Color(0xFFF1F5F9),
    onSurface = Color(0xFFF1F5F9)
)

@Composable
fun EscudoTactilTheme(contenido: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EsquemaOscuroEscudo,
        content = contenido
    )
}