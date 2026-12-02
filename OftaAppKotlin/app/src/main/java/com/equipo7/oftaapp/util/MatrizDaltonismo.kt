package com.equipo7.oftaapp.util

import com.equipo7.oftaapp.model.ModoDaltonismo

/**
 * Matrices 4x5 para accesibilidad visual.
 *
 * Protanopia, deuteranopia, tritanopia y sus formas parciales usan matrices
 * estándar aproximadas de simulación CVD (Machado et al., 2009; las variantes
 * ausentes usan severidad 1.0 y las parciales severidad 0.5). La app aplica
 * además una corrección moderada que redistribuye el error hacia otros canales.
 * No se usa para diagnosticar a una persona ni para modificar el PDF clínico.
 */
object MatrizDaltonismo {
    private const val FACTOR_REDISTRIBUCION = 0.7f

    private val PROTANOPIA = floatArrayOf(
        0.152286f, 1.052583f, -0.204868f,
        0.114503f, 0.786281f, 0.099216f,
        -0.003882f, -0.048116f, 1.051998f
    )
    private val PROTANOMALIA = floatArrayOf(
        0.458064f, 0.679578f, -0.137642f,
        0.092785f, 0.846313f, 0.060902f,
        -0.007494f, -0.016807f, 1.024301f
    )
    private val DEUTERANOPIA = floatArrayOf(
        0.367322f, 0.860646f, -0.227968f,
        0.280085f, 0.672501f, 0.047413f,
        -0.011820f, 0.042940f, 0.968881f
    )
    private val DEUTERANOMALIA = floatArrayOf(
        0.547494f, 0.607765f, -0.155259f,
        0.181692f, 0.781742f, 0.036566f,
        -0.010410f, 0.027275f, 0.983136f
    )
    private val TRITANOPIA = floatArrayOf(
        1.255528f, -0.076749f, -0.178779f,
        -0.078411f, 0.930809f, 0.147602f,
        0.004733f, 0.691367f, 0.303900f
    )
    private val TRITANOMALIA = floatArrayOf(
        1.017277f, 0.027029f, -0.044306f,
        -0.006113f, 0.958479f, 0.047634f,
        0.006379f, 0.248708f, 0.744913f
    )
    private val GRIS_REC709 = floatArrayOf(
        0.2126f, 0.7152f, 0.0722f,
        0.2126f, 0.7152f, 0.0722f,
        0.2126f, 0.7152f, 0.0722f
    )
    private val IDENTIDAD = floatArrayOf(
        1f, 0f, 0f,
        0f, 1f, 0f,
        0f, 0f, 1f
    )

    /** Devuelve 20 valores ordenados por filas o null para colores originales. */
    fun para(modo: ModoDaltonismo): FloatArray? = when (modo) {
        ModoDaltonismo.NINGUNO -> null
        ModoDaltonismo.DEUTERANOPIA -> correccion(DEUTERANOPIA, canalDeficiente = 1)
        ModoDaltonismo.PROTANOPIA -> correccion(PROTANOPIA, canalDeficiente = 0)
        ModoDaltonismo.TRITANOPIA -> correccion(TRITANOPIA, canalDeficiente = 2)
        ModoDaltonismo.DEUTERANOMALIA -> correccion(DEUTERANOMALIA, canalDeficiente = 1)
        ModoDaltonismo.PROTANOMALIA -> correccion(PROTANOMALIA, canalDeficiente = 0)
        ModoDaltonismo.TRITANOMALIA -> correccion(TRITANOMALIA, canalDeficiente = 2)
        ModoDaltonismo.ACROMATOPSIA -> aMatrizColor(GRIS_REC709)
        ModoDaltonismo.ACROMATOMALIA -> aMatrizColor(
            FloatArray(9) { GRIS_REC709[it] * 0.5f + IDENTIDAD[it] * 0.5f }
        )
    }

    /** Conserva el canal ausente en la simulación y redistribuye su error. */
    private fun correccion(simulacion: FloatArray, canalDeficiente: Int): FloatArray {
        val error = restar(IDENTIDAD, simulacion)
        val redistribucion = FloatArray(9)
        for (canal in 0 until 3) {
            if (canal == canalDeficiente) continue
            redistribucion[canal * 3 + canalDeficiente] = FACTOR_REDISTRIBUCION
        }
        val ajuste = multiplicar(redistribucion, error)
        return aMatrizColor(sumar(IDENTIDAD, ajuste))
    }

    private fun aMatrizColor(matriz: FloatArray): FloatArray = floatArrayOf(
        matriz[0], matriz[1], matriz[2], 0f, 0f,
        matriz[3], matriz[4], matriz[5], 0f, 0f,
        matriz[6], matriz[7], matriz[8], 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    )

    private fun restar(a: FloatArray, b: FloatArray): FloatArray =
        FloatArray(9) { a[it] - b[it] }

    private fun sumar(a: FloatArray, b: FloatArray): FloatArray =
        FloatArray(9) { a[it] + b[it] }

    private fun multiplicar(a: FloatArray, b: FloatArray): FloatArray {
        val resultado = FloatArray(9)
        for (fila in 0 until 3) {
            for (columna in 0 until 3) {
                var acumulado = 0f
                for (k in 0 until 3) acumulado += a[fila * 3 + k] * b[k * 3 + columna]
                resultado[fila * 3 + columna] = acumulado
            }
        }
        return resultado
    }
}
