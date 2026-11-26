package com.equipo7.oftaapp.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val EsquemaOfta = lightColorScheme(
    primary = VerdeOfta,
    onPrimary = TextoSobreVerde,
    primaryContainer = VerdeContenedor,
    onPrimaryContainer = VerdeOftaOscuro,
    inversePrimary = VerdeOftaClaro,
    secondary = AzulIris,
    onSecondary = TextoSobreVerde,
    secondaryContainer = AzulIrisClaro,
    onSecondaryContainer = AzulIrisOscuro,
    tertiary = VioletaOfta,
    onTertiary = TextoSobreVerde,
    tertiaryContainer = VioletaSuave,
    onTertiaryContainer = Color(0xFF4C1D95),
    background = FondoClaro,
    onBackground = TextoPrincipal,
    surface = TarjetaBlanca,
    onSurface = TextoPrincipal,
    surfaceVariant = Color(0xFFEAF1F8),
    onSurfaceVariant = TextoSecundario,
    surfaceTint = VerdeOfta,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF9FCFF),
    surfaceContainer = Color(0xFFF0F6FB),
    surfaceContainerHigh = Color(0xFFEAF2F9),
    surfaceContainerHighest = Color(0xFFE2ECF5),
    outline = DivisorSuave,
    outlineVariant = Color(0xFFD3E2EE),
    error = ErrorFormulario,
    onError = TextoSobreVerde,
    errorContainer = CoralSuave,
    onErrorContainer = Color(0xFF7F1D1D),
    scrim = Color(0x66000000)
)

@Composable
fun OftaAppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EsquemaOfta,
        typography = Typography,
        content = content
    )
}
