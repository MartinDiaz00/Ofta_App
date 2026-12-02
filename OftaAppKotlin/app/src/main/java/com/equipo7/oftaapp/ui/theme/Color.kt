package com.equipo7.oftaapp.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

// Nombres históricos conservados para que las pantallas tomen el esquema activo.
// Los roles semánticos sustituyen a la antigua paleta fija azul/violeta.

val VerdeOfta: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.primary

val VerdeOftaOscuro: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.onPrimaryContainer

val VerdeOftaClaro: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.inversePrimary

val VerdeContenedor: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.primaryContainer

val AzulIris: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.secondary

val AzulIrisOscuro: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.onSecondaryContainer

val AzulIrisClaro: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.secondaryContainer

val CelesteOfta: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.inversePrimary

val CelesteSuave: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.surfaceVariant

val VioletaOfta: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.secondary

val VioletaSuave: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.secondaryContainer

val CoralOfta: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.error

val CoralSuave: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.errorContainer

val AmbarOfta: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.tertiary

val AmbarSuave: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.tertiaryContainer

val Esmeralda: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.primary

val EsmeraldaSuave: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.primaryContainer

val FondoClaro: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.background

val FondoDegradadoArriba: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.surfaceBright

val FondoDegradadoAbajo: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.surfaceDim

val TarjetaBlanca: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.surface

val TextoPrincipal: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.onSurface

val TextoSecundario: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.onSurfaceVariant

val TextoSobreVerde: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.onPrimary

val DivisorSuave: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.outlineVariant

// Bordes clínicos: rol outline del esquema activo (contraste >=3 sin alpha extra).
val BordeClinico: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.outline

val CampoLoginOscuro: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.inverseSurface

val TextoPlaceholder: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.onSurfaceVariant

val ErrorFormulario: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.error

val EstadoValidado: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.primary

val EstadoPendiente: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.tertiary

val EstadoObservado: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.error

val EstadoEntregado: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.secondary

// Los degradados usan únicamente roles de acento con contenido "on" accesible.
val DegradadoPrincipal: List<Color>
    @Composable
    @ReadOnlyComposable
    get() = with(MaterialTheme.colorScheme) { listOf(primary, secondary) }

val DegradadoIris: List<Color>
    @Composable
    @ReadOnlyComposable
    get() = with(MaterialTheme.colorScheme) { listOf(secondary, primary) }

val DegradadoAqua: List<Color>
    @Composable
    @ReadOnlyComposable
    get() = with(MaterialTheme.colorScheme) { listOf(primary, secondary) }

val DegradadoAmanecer: List<Color>
    @Composable
    @ReadOnlyComposable
    get() = with(MaterialTheme.colorScheme) { listOf(tertiary, error) }

val DegradadoMenta: List<Color>
    @Composable
    @ReadOnlyComposable
    get() = with(MaterialTheme.colorScheme) { listOf(primary, secondary) }

val DegradadoCoral: List<Color>
    @Composable
    @ReadOnlyComposable
    get() = with(MaterialTheme.colorScheme) { listOf(error, tertiary) }

val DegradadoVioleta: List<Color>
    @Composable
    @ReadOnlyComposable
    get() = with(MaterialTheme.colorScheme) { listOf(secondary, primary) }

/**
 * Color de contenido accesible sobre [color]. Reconoce los roles semánticos del
 * [MaterialTheme.colorScheme] activo (dark / alto contraste incluidos); para
 * colores desconocidos elige el rol de texto con mayor contraste.
 */
@Composable
@ReadOnlyComposable
fun onColorSobre(color: Color): Color = with(MaterialTheme.colorScheme) {
    when (color) {
        primary -> onPrimary
        onPrimary -> primary
        secondary -> onSecondary
        onSecondary -> secondary
        tertiary -> onTertiary
        onTertiary -> tertiary
        error -> onError
        onError -> error
        primaryContainer -> onPrimaryContainer
        onPrimaryContainer -> primaryContainer
        secondaryContainer -> onSecondaryContainer
        onSecondaryContainer -> secondaryContainer
        tertiaryContainer -> onTertiaryContainer
        onTertiaryContainer -> tertiaryContainer
        errorContainer -> onErrorContainer
        onErrorContainer -> errorContainer
        surface -> onSurface
        onSurface -> surface
        surfaceVariant -> onSurfaceVariant
        onSurfaceVariant -> surfaceVariant
        background -> onBackground
        onBackground -> background
        inverseSurface -> inverseOnSurface
        inverseOnSurface -> inverseSurface
        else -> onSurface
    }
}

