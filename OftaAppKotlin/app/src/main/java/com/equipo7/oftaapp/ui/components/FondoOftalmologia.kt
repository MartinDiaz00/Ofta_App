package com.equipo7.oftaapp.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.cos
import kotlin.math.sin

/**
 * Fondo decorativo del login: degradado clínico sobre el [MaterialTheme.colorScheme]
 * activo (claro / oscuro / alto contraste) con un ojo abstracto, anillos de lente
 * y puntos de luz. Dibujado por código, sin marcas de agua ni imágenes de stock.
 *
 * Los colores se capturan antes de entrar al DrawScope de [Canvas]; no se invocan
 * composables dentro del Canvas.
 */
@Composable
fun FondoOftalmologia(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme

    // Captura antes de dibujar en Canvas.
    val fondo = scheme.background
    val acentoAqua = scheme.primary
    val acentoMagenta = scheme.tertiary
    val acentoIris = scheme.secondary
    val tinta = scheme.onBackground
    val gradienteOjo = listOf(scheme.primaryContainer, scheme.primary, scheme.secondary)
    val pupila = scheme.inverseSurface
    val brillo = scheme.surface
    val degradadoFondo = listOf(fondo, scheme.surfaceContainer, fondo)

    Canvas(modifier) {
        val ancho = size.width
        val alto = size.height

        drawRect(brush = Brush.verticalGradient(degradadoFondo))

        // Halos de luz ambiental
        drawCircle(
            color = acentoAqua.copy(alpha = 0.10f),
            radius = ancho * 0.75f,
            center = Offset(ancho * 0.88f, alto * 0.10f)
        )
        drawCircle(
            color = acentoMagenta.copy(alpha = 0.08f),
            radius = ancho * 0.55f,
            center = Offset(ancho * 0.05f, alto * 0.82f)
        )

        val centro = Offset(ancho / 2f, alto * 0.33f)

        // Anillos concéntricos tipo iris / lente
        for (i in 0 until 5) {
            drawCircle(
                color = tinta.copy(alpha = 0.05f + i * 0.012f),
                radius = ancho * (0.42f - i * 0.055f),
                center = centro,
                style = Stroke(width = 2.5f)
            )
        }

        // Ojo abstracto
        drawOval(
            color = tinta.copy(alpha = 0.14f),
            topLeft = Offset(ancho * 0.10f, alto * 0.24f),
            size = Size(ancho * 0.80f, alto * 0.18f)
        )
        drawOval(
            color = tinta.copy(alpha = 0.10f),
            topLeft = Offset(ancho * 0.13f, alto * 0.255f),
            size = Size(ancho * 0.74f, alto * 0.15f),
            style = Stroke(width = 2f)
        )

        // Iris
        drawCircle(
            brush = Brush.radialGradient(
                gradienteOjo,
                center = centro,
                radius = ancho * 0.15f
            ),
            radius = ancho * 0.145f,
            center = centro
        )
        drawCircle(
            color = pupila,
            radius = ancho * 0.068f,
            center = centro
        )
        // Brillo corneal
        drawCircle(
            color = brillo.copy(alpha = 0.85f),
            radius = ancho * 0.026f,
            center = Offset(centro.x - ancho * 0.040f, centro.y - ancho * 0.040f)
        )
        drawCircle(
            color = brillo.copy(alpha = 0.35f),
            radius = ancho * 0.010f,
            center = Offset(centro.x + ancho * 0.035f, centro.y + ancho * 0.028f)
        )

        // Destellos alrededor del iris
        for (i in 0 until 32) {
            val angulo = (i / 32f) * 2f * kotlin.math.PI
            val radio = ancho * 0.22f
            drawCircle(
                color = tinta.copy(alpha = 0.22f),
                radius = ancho * 0.006f,
                center = Offset(
                    centro.x + cos(angulo).toFloat() * radio,
                    centro.y + sin(angulo).toFloat() * radio * 0.58f
                )
            )
        }

        // Puntos de luz tipo bokeh en la parte baja
        listOf(
            Triple(0.12f, 0.72f, 0.020f),
            Triple(0.78f, 0.66f, 0.014f),
            Triple(0.55f, 0.80f, 0.010f),
            Triple(0.28f, 0.86f, 0.016f),
            Triple(0.88f, 0.84f, 0.009f)
        ).forEach { (x, y, r) ->
            drawCircle(
                color = tinta.copy(alpha = 0.16f),
                radius = ancho * r,
                center = Offset(ancho * x, alto * y)
            )
        }
    }
}

