package com.equipo7.oftaapp.util

import com.equipo7.oftaapp.model.ModoDaltonismo
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Prueba pura (sin Compose ni Android) de la matriz 4x5 de accesibilidad.
 * Cubre los modos Normal, Protanopia, Deuteranopia, Tritanopia y Acromatopsia.
 */
class MatrizDaltonismoTest {

    @Test
    fun normalDevuelveNullParaConservarColoresOriginales() {
        // Normal == ModoDaltonismo.NINGUNO
        assertNull(MatrizDaltonismo.para(ModoDaltonismo.NINGUNO))
    }

    @Test
    fun protanopiaDevuelveMatriz20ValoresSinNaNYAlfaIntacta() {
        verificarMatriz(ModoDaltonismo.PROTANOPIA)
    }

    @Test
    fun deuteranopiaDevuelveMatriz20ValoresSinNaNYAlfaIntacta() {
        verificarMatriz(ModoDaltonismo.DEUTERANOPIA)
    }

    @Test
    fun tritanopiaDevuelveMatriz20ValoresSinNaNYAlfaIntacta() {
        verificarMatriz(ModoDaltonismo.TRITANOPIA)
    }

    @Test
    fun acromatopsiaDevuelveMatriz20ValoresSinNaNYAlfaIntacta() {
        verificarMatriz(ModoDaltonismo.ACROMATOPSIA)
    }

    @Test
    fun acromatopsiaPreservaLuminosidadRec709EnEscalaDeGrises() {
        val m = MatrizDaltonismo.para(ModoDaltonismo.ACROMATOPSIA)
        assertNotNull(m)
        m!!
        // Matriz 4x5: cada fila RGB usa pesos Rec.709 y sin offsets; canal alfa intacto.
        val esperado = floatArrayOf(
            0.2126f, 0.7152f, 0.0722f, 0f, 0f,
            0.2126f, 0.7152f, 0.0722f, 0f, 0f,
            0.2126f, 0.7152f, 0.0722f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
        assertArrayEquals(esperado, m, 1e-5f)
    }

    private fun verificarMatriz(modo: ModoDaltonismo) {
        val m = MatrizDaltonismo.para(modo)
        assertNotNull("$modo debe producir matriz", m)
        m!!
        assertEquals("$modo debe tener 20 valores (4x5)", 20, m.size)
        // Sin NaN ni infinitos.
        m.forEach { v ->
            assertFalse("$modo contiene NaN", v.isNaN())
            assertFalse("$modo contiene infinito", v.isInfinite())
        }
        // Offsets de color (4ta columna de las 3 primeras filas) en cero.
        assertEquals(0f, m[4], 0f)
        assertEquals(0f, m[9], 0f)
        assertEquals(0f, m[14], 0f)
        // Canal alfa intacto: fila 4 = (0,0,0,1,0).
        assertEquals(0f, m[15], 0f)
        assertEquals(0f, m[16], 0f)
        assertEquals(0f, m[17], 0f)
        assertEquals(1f, m[18], 0f)
        assertEquals(0f, m[19], 0f)
    }
}
