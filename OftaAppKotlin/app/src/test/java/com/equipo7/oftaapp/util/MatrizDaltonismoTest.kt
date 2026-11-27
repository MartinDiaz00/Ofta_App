package com.equipo7.oftaapp.util

import com.equipo7.oftaapp.model.ModoDaltonismo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class MatrizDaltonismoTest {

    @Test
    fun `modo ninguno no aplica matriz`() {
        assertNull(MatrizDaltonismo.para(ModoDaltonismo.NINGUNO))
    }

    @Test
    fun `los modos de daltonismo generan una matriz 4x5 valida`() {
        ModoDaltonismo.entries.filter { it != ModoDaltonismo.NINGUNO }.forEach { modo ->
            val matriz = MatrizDaltonismo.para(modo)
            assertNotNull("$modo debe generar matriz", matriz)
            assertEquals(20, matriz!!.size)
            assertEquals(0f, matriz[3], 0.0001f)
            assertEquals(0f, matriz[4], 0.0001f)
            assertEquals(1f, matriz[18], 0.0001f)
            assertEquals(0f, matriz[19], 0.0001f)
        }
    }

    @Test
    fun `la correccion conserva el brillo de los colores neutros`() {
        ModoDaltonismo.entries.filter { it != ModoDaltonismo.NINGUNO }.forEach { modo ->
            val matriz = MatrizDaltonismo.para(modo)!!
            for (fila in 0 until 3) {
                val inicio = fila * 5
                val suma = matriz[inicio] + matriz[inicio + 1] + matriz[inicio + 2]
                assertEquals("Fila $fila de $modo debe sumar 1", 1f, suma, 0.0001f)
            }
        }
    }

    @Test
    fun `normal y modos se restauran desde sus valores guardados`() {
        assertEquals("Normal", ModoDaltonismo.NINGUNO.etiqueta)
        assertEquals(ModoDaltonismo.NINGUNO, ModoDaltonismo.desde("Normal"))
        assertEquals(ModoDaltonismo.NINGUNO, ModoDaltonismo.desde(null))
        assertEquals(ModoDaltonismo.NINGUNO, ModoDaltonismo.desde("desconocido"))
        assertEquals(ModoDaltonismo.DEUTERANOPIA, ModoDaltonismo.desde("deuteranopia"))
        assertEquals(ModoDaltonismo.PROTANOPIA, ModoDaltonismo.desde("PROTANOPIA"))
    }

    @Test
    fun `deuteranopia y protanopia producen matrices distintas`() {
        val deutan = MatrizDaltonismo.para(ModoDaltonismo.DEUTERANOPIA)!!
        val protan = MatrizDaltonismo.para(ModoDaltonismo.PROTANOPIA)!!
        assertFalse(
            "Los modos deben ajustar canales distintos",
            deutan.contentEquals(protan)
        )
    }
}
