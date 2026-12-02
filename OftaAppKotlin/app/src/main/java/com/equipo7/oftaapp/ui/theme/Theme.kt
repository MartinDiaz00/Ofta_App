package com.equipo7.oftaapp.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

internal val EsquemaClaro = lightColorScheme(
    primary = Color(0xFF0B7A63),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE0F7EF),
    onPrimaryContainer = Color(0xFF063F34),
    inversePrimary = Color(0xFF8ADCC6),
    secondary = Color(0xFF0F766E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDFF5F1),
    onSecondaryContainer = Color(0xFF073F3B),
    tertiary = Color(0xFF9A3412),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFFFFF),
    onTertiaryContainer = Color(0xFF7C2D12),
    background = Color(0xFFF4FAF8),
    onBackground = Color(0xFF14201D),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF14201D),
    surfaceVariant = Color(0xFFEAF3EE),
    onSurfaceVariant = Color(0xFF43524C),
    surfaceTint = Color(0xFF0B7A63),
    inverseSurface = Color(0xFF26332E),
    inverseOnSurface = Color(0xFFEAF3EE),
    error = Color(0xFFB91C1C),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFFFFF),
    onErrorContainer = Color(0xFF991B1B),
    outline = Color(0xFF64766E),
    outlineVariant = Color(0xFF71827A),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFEAF3EE),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFDFB),
    surfaceContainer = Color(0xFFF5FAF7),
    surfaceContainerHigh = Color(0xFFF0F7F3),
    surfaceContainerHighest = Color(0xFFEAF3EE)
)

internal val EsquemaOscuro = darkColorScheme(
    primary = Color(0xFF76D7BE),
    onPrimary = Color(0xFF00382D),
    primaryContainer = Color(0xFF075443),
    onPrimaryContainer = Color(0xFFB8F1DF),
    inversePrimary = Color(0xFF00614E),
    secondary = Color(0xFF80D0C8),
    onSecondary = Color(0xFF003733),
    secondaryContainer = Color(0xFF0D504A),
    onSecondaryContainer = Color(0xFFB9EAE3),
    tertiary = Color(0xFFF2B85C),
    onTertiary = Color(0xFF452A00),
    tertiaryContainer = Color(0xFF684100),
    onTertiaryContainer = Color(0xFFFFE0A6),
    background = Color(0xFF0E1613),
    onBackground = Color(0xFFDDE7E2),
    surface = Color(0xFF111A17),
    onSurface = Color(0xFFDDE7E2),
    surfaceVariant = Color(0xFF3D4944),
    onSurfaceVariant = Color(0xFFC0CCC5),
    surfaceTint = Color(0xFF76D7BE),
    inverseSurface = Color(0xFFDDE7E2),
    inverseOnSurface = Color(0xFF2B332F),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFFA0AFA6),
    outlineVariant = Color(0xFF899A90),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF37413B),
    surfaceDim = Color(0xFF0E1613),
    surfaceContainerLowest = Color(0xFF080D0B),
    surfaceContainerLow = Color(0xFF101815),
    surfaceContainer = Color(0xFF141D19),
    surfaceContainerHigh = Color(0xFF1E2823),
    surfaceContainerHighest = Color(0xFF29332E)
)

internal val EsquemaAltoContrasteClaro = lightColorScheme(
    primary = Color(0xFF005443),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD8FFF1),
    onPrimaryContainer = Color(0xFF00291F),
    inversePrimary = Color(0xFF9CFFE0),
    secondary = Color(0xFF005C56),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD7FFF8),
    onSecondaryContainer = Color(0xFF002F2B),
    tertiary = Color(0xFF603000),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFE3B5),
    onTertiaryContainer = Color(0xFF321800),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF000000),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF000000),
    surfaceVariant = Color(0xFFEDF1EE),
    onSurfaceVariant = Color(0xFF101512),
    surfaceTint = Color(0xFF005443),
    inverseSurface = Color(0xFF000000),
    inverseOnSurface = Color(0xFFFFFFFF),
    error = Color(0xFF8C0009),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410003),
    outline = Color(0xFF34443C),
    outlineVariant = Color(0xFF526158),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE1E6E3),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFCFB),
    surfaceContainer = Color(0xFFF5F7F6),
    surfaceContainerHigh = Color(0xFFEFF2F0),
    surfaceContainerHighest = Color(0xFFE7ECE9)
)

internal val EsquemaAltoContrasteOscuro = darkColorScheme(
    primary = Color(0xFFA8F4D9),
    onPrimary = Color(0xFF00281E),
    primaryContainer = Color(0xFF003F30),
    onPrimaryContainer = Color(0xFFD4FFEE),
    inversePrimary = Color(0xFF005443),
    secondary = Color(0xFFA9F2E7),
    onSecondary = Color(0xFF002E2A),
    secondaryContainer = Color(0xFF00413B),
    onSecondaryContainer = Color(0xFFE0FFF8),
    tertiary = Color(0xFFFFD28A),
    onTertiary = Color(0xFF382000),
    tertiaryContainer = Color(0xFF573500),
    onTertiaryContainer = Color(0xFFFFF0D5),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF171C19),
    onSurfaceVariant = Color(0xFFFFFFFF),
    surfaceTint = Color(0xFFA8F4D9),
    inverseSurface = Color(0xFFFFFFFF),
    inverseOnSurface = Color(0xFF000000),
    error = Color(0xFFFFD2CD),
    onError = Color(0xFF4D0003),
    errorContainer = Color(0xFF7E0010),
    onErrorContainer = Color(0xFFFFF0EF),
    outline = Color(0xFFFFFFFF),
    outlineVariant = Color(0xFFD8E2DC),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF292E2B),
    surfaceDim = Color(0xFF000000),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF050705),
    surfaceContainer = Color(0xFF0A0D0B),
    surfaceContainerHigh = Color(0xFF111512),
    surfaceContainerHighest = Color(0xFF171C19)
)

internal fun esquemaOfta(darkTheme: Boolean, altoContraste: Boolean): ColorScheme = when {
    altoContraste && darkTheme -> EsquemaAltoContrasteOscuro
    altoContraste -> EsquemaAltoContrasteClaro
    darkTheme -> EsquemaOscuro
    else -> EsquemaClaro
}

@Composable
fun OftaAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    altoContraste: Boolean = false,
    textoGrande: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = esquemaOfta(darkTheme, altoContraste),
        typography = tipografiaOfta(textoGrande),
        content = content
    )
}
