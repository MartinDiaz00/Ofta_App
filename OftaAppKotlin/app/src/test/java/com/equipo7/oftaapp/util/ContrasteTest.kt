package com.equipo7.oftaapp.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContrasteTest {

    @Test
    fun `luminancia de negro y blanco cubre los extremos`() {
        assertEquals(0.0, Contraste.luminancia(0x000000), 0.0)
        assertEquals(1.0, Contraste.luminancia(0xFFFFFF), 0.0)
        assertEquals(1.0, Contraste.luminancia(255, 255, 255), 0.0)
    }

    @Test
    fun `rgb empaquetado y canales producen el mismo resultado`() {
        assertEquals(
            Contraste.luminancia(11, 122, 99),
            Contraste.luminancia(0x0B7A63),
            0.0
        )
        assertEquals(
            Contraste.ratio(11, 122, 99, 255, 255, 255),
            Contraste.ratio(0x0B7A63, 0xFFFFFF),
            0.0
        )
    }

    @Test
    fun `ratio es simetrico y tiene valores de referencia exactos`() {
        assertEquals(21.0, Contraste.ratio(0x000000, 0xFFFFFF), 0.000000000001)
        assertEquals(21.0, Contraste.ratio(0xFFFFFF, 0x000000), 0.000000000001)
        assertEquals(1.0, Contraste.ratio(0x0F766E, 0x0F766E), 0.0)
        assertEquals(
            Contraste.ratio(0x0B7A63, 0xF4FAF8),
            Contraste.ratio(0xF4FAF8, 0x0B7A63),
            0.0
        )
    }

    @Test
    fun `secundario historico falla sobre blanco y el corregido cumple texto normal`() {
        // Comprobación documentada: el valor histórico no llega a 3:1 sobre blanco.
        val historico = Contraste.ratio(0x4DB6AC, 0xFFFFFF)
        assertEquals(2.4411658551561115, historico, 0.000000001)
        assertTrue("El #4DB6AC no debe usarse como texto sobre blanco", historico < 3.0)

        val corregido = Contraste.ratio(0x0F766E, 0xFFFFFF)
        assertEquals(5.473250081210842, corregido, 0.000000001)
        assertTrue("El secundario corregido debe superar 4.5:1", corregido >= 4.5)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rechaza rgb empaquetado negativo`() {
        Contraste.luminancia(-1)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rechaza rgb empaquetado mayor de 24 bits`() {
        Contraste.luminancia(16_777_216)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rechaza canal menor que cero`() {
        Contraste.luminancia(-1, 0, 0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rechaza canal mayor que 255`() {
        Contraste.luminancia(0, 256, 0)
    }
}
