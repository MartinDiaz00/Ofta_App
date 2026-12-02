package com.equipo7.oftaapp.ui.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint

/**
 * Aplica una matriz de color de daltonización sobre todo el contenido dibujado
 * por este modificador. Si [matriz] es null no se altera la interfaz.
 */
fun Modifier.filtroDaltonismo(matriz: FloatArray?): Modifier {
    if (matriz == null) return this
    val filtro = ColorFilter.colorMatrix(ColorMatrix(matriz))
    return this.drawWithContent {
        drawContext.canvas.saveLayer(
            Rect(Offset.Zero, size),
            Paint().apply { colorFilter = filtro }
        )
        drawContent()
        drawContext.canvas.restore()
    }
}
