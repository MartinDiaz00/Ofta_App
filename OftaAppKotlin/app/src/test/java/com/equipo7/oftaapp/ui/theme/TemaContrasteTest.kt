package com.equipo7.oftaapp.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import com.equipo7.oftaapp.util.Contraste
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class TemaContrasteTest {

    private val esquemas = listOf(
        "claro" to EsquemaClaro,
        "oscuro" to EsquemaOscuro,
        "alto contraste claro" to EsquemaAltoContrasteClaro,
        "alto contraste oscuro" to EsquemaAltoContrasteOscuro
    )

    @Test
    fun `paleta base usa los valores profesionales requeridos`() {
        assertEquals(0x0B7A63, EsquemaClaro.primary.aRgb())
        assertEquals(0x0F766E, EsquemaClaro.secondary.aRgb())
        assertEquals(0xF4FAF8, EsquemaClaro.background.aRgb())
        assertEquals(0x9A3412, EsquemaClaro.tertiary.aRgb())
        assertEquals(0x14201D, EsquemaClaro.onSurface.aRgb())
        assertEquals(0xB91C1C, EsquemaClaro.error.aRgb())
    }

    @Test
    fun `selector cubre claro oscuro y ambos altos contrastes`() {
        assertSame(EsquemaClaro, esquemaOfta(darkTheme = false, altoContraste = false))
        assertSame(EsquemaOscuro, esquemaOfta(darkTheme = true, altoContraste = false))
        assertSame(EsquemaAltoContrasteClaro, esquemaOfta(darkTheme = false, altoContraste = true))
        assertSame(EsquemaAltoContrasteOscuro, esquemaOfta(darkTheme = true, altoContraste = true))
    }

    @Test
    fun `todos los roles definidos son opacos`() {
        esquemas.forEach { (nombre, esquema) ->
            val roles = esquema.roles()
            assertEquals(36, roles.size)
            roles.forEach { (rol, color) ->
                assertEquals("$nombre/$rol debe ser opaco", 1f, color.alpha, 0f)
            }
        }
    }

    @Test
    fun `contenido principal de cada rol cumple texto normal`() {
        esquemas.forEach { (nombre, esquema) ->
            with(esquema) {
                val pares = listOf(
                    "onPrimary/primary" to (onPrimary to primary),
                    "onPrimaryContainer/primaryContainer" to
                        (onPrimaryContainer to primaryContainer),
                    "onSecondary/secondary" to (onSecondary to secondary),
                    "onSecondaryContainer/secondaryContainer" to
                        (onSecondaryContainer to secondaryContainer),
                    "onTertiary/tertiary" to (onTertiary to tertiary),
                    "onTertiaryContainer/tertiaryContainer" to
                        (onTertiaryContainer to tertiaryContainer),
                    "onError/error" to (onError to error),
                    "onErrorContainer/errorContainer" to (onErrorContainer to errorContainer),
                    "onBackground/background" to (onBackground to background),
                    "onSurface/surface" to (onSurface to surface),
                    "onSurfaceVariant/surfaceVariant" to (onSurfaceVariant to surfaceVariant),
                    "inverseOnSurface/inverseSurface" to (inverseOnSurface to inverseSurface),
                    "inversePrimary/inverseSurface" to (inversePrimary to inverseSurface)
                )
                pares.assertTextoNormal(nombre)
            }
        }
    }

    @Test
    fun `texto principal y secundario cumple en todos los fondos de componentes`() {
        esquemas.forEach { (nombre, esquema) ->
            val textos = listOf(
                "onBackground" to esquema.onBackground,
                "onSurface" to esquema.onSurface,
                "onSurfaceVariant" to esquema.onSurfaceVariant
            )
            textos.forEach { (texto, colorTexto) ->
                esquema.fondos().forEach { (fondo, colorFondo) ->
                    assertMinimo("$nombre/$texto sobre $fondo", colorTexto, colorFondo, 4.5)
                }
            }
        }
    }

    @Test
    fun `acentos y error cumplen texto normal en fondos y su contenedor`() {
        esquemas.forEach { (nombre, esquema) ->
            with(esquema) {
                val acentos = listOf(
                    Triple("primary", primary, primaryContainer),
                    Triple("secondary", secondary, secondaryContainer),
                    Triple("tertiary", tertiary, tertiaryContainer),
                    Triple("error", error, errorContainer)
                )
                acentos.forEach { (acento, color, contenedor) ->
                    fondos().forEach { (fondo, colorFondo) ->
                        assertMinimo("$nombre/$acento sobre $fondo", color, colorFondo, 4.5)
                    }
                    assertMinimo("$nombre/$acento sobre su contenedor", color, contenedor, 4.5)
                }
            }
        }
    }

    @Test
    fun `outline y outlineVariant cumplen contraste de componentes en todos los fondos`() {
        esquemas.forEach { (nombre, esquema) ->
            val bordes = listOf(
                "outline" to esquema.outline,
                "outlineVariant" to esquema.outlineVariant
            )
            bordes.forEach { (borde, color) ->
                esquema.fondos().forEach { (fondo, colorFondo) ->
                    assertMinimo("$nombre/$borde sobre $fondo", color, colorFondo, 3.0)
                }
            }
        }
    }

    @Test
    fun `bordeClinico con alpha de llamadores existentes conserva contraste de componente`() {
        esquemas.forEach { (nombre, esquema) ->
            val borde = esquema.onSurface.copy(alpha = 0.55f)
            esquema.fondos().forEach { (fondo, colorFondo) ->
                val compuesto = borde.aRgbCompuestoSobre(colorFondo)
                val ratio = Contraste.ratio(compuesto, colorFondo.aRgb())
                assertTrue("$nombre/BordeClinico sobre $fondo debe alcanzar 3:1; ratio=$ratio", ratio >= 3.0)
            }
        }
    }

    @Test
    fun `texto comun de degradados contrasta con cada acento utilizado`() {
        esquemas.forEach { (nombre, esquema) ->
            val acentos = listOf(
                "primary" to esquema.primary,
                "secondary" to esquema.secondary,
                "tertiary" to esquema.tertiary,
                "error" to esquema.error
            )
            acentos.forEach { (acento, fondo) ->
                assertMinimo("$nombre/onPrimary sobre $acento", esquema.onPrimary, fondo, 4.5)
            }
        }
    }

    @Test
    fun `alto contraste refuerza los pares textuales principales`() {
        listOf(EsquemaAltoContrasteClaro, EsquemaAltoContrasteOscuro).forEach { esquema ->
            assertMinimo("alto contraste/onBackground", esquema.onBackground, esquema.background, 7.0)
            assertMinimo("alto contraste/onSurface", esquema.onSurface, esquema.surface, 7.0)
            assertMinimo(
                "alto contraste/onSurfaceVariant",
                esquema.onSurfaceVariant,
                esquema.surfaceVariant,
                7.0
            )
        }
    }

    @Test
    fun `estados directos conservados cumplen sobre los fondos claros`() {
        // Estado* son ahora propiedades @Composable; en test no composable se usan los roles
        // equivalentes del ColorScheme: primary/tertiary/error/secondary.
        val esquema = EsquemaClaro
        val estados = listOf(
            "validado" to esquema.primary,
            "pendiente" to esquema.tertiary,
            "observado" to esquema.error,
            "entregado" to esquema.secondary
        )
        estados.forEach { (estado, color) ->
            assertMinimo("$estado/surface", color, esquema.surface, 4.5)
            assertMinimo("$estado/background", color, esquema.background, 4.5)
        }
    }

    private fun List<Pair<String, Pair<Color, Color>>>.assertTextoNormal(nombreEsquema: String) {
        forEach { (par, colores) ->
            assertMinimo("$nombreEsquema/$par", colores.first, colores.second, 4.5)
        }
    }

    private fun assertMinimo(nombre: String, primero: Color, segundo: Color, minimo: Double) {
        val ratio = Contraste.ratio(primero.aRgb(), segundo.aRgb())
        assertTrue("$nombre debe alcanzar $minimo:1; ratio=$ratio", ratio >= minimo)
    }

    private fun ColorScheme.fondos() = listOf(
        "background" to background,
        "surface" to surface,
        "surfaceVariant" to surfaceVariant,
        "surfaceBright" to surfaceBright,
        "surfaceDim" to surfaceDim,
        "surfaceContainerLowest" to surfaceContainerLowest,
        "surfaceContainerLow" to surfaceContainerLow,
        "surfaceContainer" to surfaceContainer,
        "surfaceContainerHigh" to surfaceContainerHigh,
        "surfaceContainerHighest" to surfaceContainerHighest
    )

    private fun ColorScheme.roles() = listOf(
        "primary" to primary,
        "onPrimary" to onPrimary,
        "primaryContainer" to primaryContainer,
        "onPrimaryContainer" to onPrimaryContainer,
        "inversePrimary" to inversePrimary,
        "secondary" to secondary,
        "onSecondary" to onSecondary,
        "secondaryContainer" to secondaryContainer,
        "onSecondaryContainer" to onSecondaryContainer,
        "tertiary" to tertiary,
        "onTertiary" to onTertiary,
        "tertiaryContainer" to tertiaryContainer,
        "onTertiaryContainer" to onTertiaryContainer,
        "background" to background,
        "onBackground" to onBackground,
        "surface" to surface,
        "onSurface" to onSurface,
        "surfaceVariant" to surfaceVariant,
        "onSurfaceVariant" to onSurfaceVariant,
        "surfaceTint" to surfaceTint,
        "inverseSurface" to inverseSurface,
        "inverseOnSurface" to inverseOnSurface,
        "error" to error,
        "onError" to onError,
        "errorContainer" to errorContainer,
        "onErrorContainer" to onErrorContainer,
        "outline" to outline,
        "outlineVariant" to outlineVariant,
        "scrim" to scrim,
        "surfaceBright" to surfaceBright,
        "surfaceDim" to surfaceDim,
        "surfaceContainerLowest" to surfaceContainerLowest,
        "surfaceContainerLow" to surfaceContainerLow,
        "surfaceContainer" to surfaceContainer,
        "surfaceContainerHigh" to surfaceContainerHigh,
        "surfaceContainerHighest" to surfaceContainerHighest
    )
}

private fun Color.aRgb(): Int =
    ((red * 255f).roundToInt() shl 16) or
        ((green * 255f).roundToInt() shl 8) or
        (blue * 255f).roundToInt()

private fun Color.aRgbCompuestoSobre(fondo: Color): Int {
    val rojo = (red * alpha * 255f + fondo.red * (1f - alpha) * 255f).roundToInt()
    val verde = (green * alpha * 255f + fondo.green * (1f - alpha) * 255f).roundToInt()
    val azul = (blue * alpha * 255f + fondo.blue * (1f - alpha) * 255f).roundToInt()
    return (rojo shl 16) or (verde shl 8) or azul
}
