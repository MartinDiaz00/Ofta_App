package com.equipo7.oftaapp

import com.equipo7.oftaapp.util.RutChileno
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RutChilenoTest {
    @Test fun aceptaRutsConDigitoVerificadorCorrecto() {
        assertTrue(RutChileno.valido("12.345.678-5"))
        assertTrue(RutChileno.valido("11.111.111-1"))
        assertTrue(RutChileno.valido("12345678-5"))
        assertTrue(RutChileno.valido("7.654.321-6"))
    }

    @Test fun rechazaDigitoVerificadorIncorrectoConMensajeExacto() {
        assertFalse(RutChileno.valido("12.345.678-9"))
        assertEquals(
            "El RUT ingresado no es válido. Revisa el dígito verificador.",
            RutChileno.error("12.345.678-9"),
        )
        assertNull(RutChileno.error("12.345.678-5"))
    }

    @Test fun aceptaKMinusculaYLaNormaliza() {
        assertEquals('K', RutChileno.calcularDv("11111112"))
        assertEquals("K", RutChileno.digitoVerificador("11111112"))
        assertTrue(RutChileno.valido("11.111.112-k"))
        assertEquals("11.111.112-K", RutChileno.canonico("11.111.112-k"))
        assertEquals("11111112K", RutChileno.limpio(" 11.111.112-k "))
        assertEquals("11.111.112-K", RutChileno.normalizado("11111112k"))
    }

    @Test fun calculaTodosLosCasosDelModuloOnce() {
        assertEquals('5', RutChileno.calcularDv("12345678"))
        assertEquals('1', RutChileno.calcularDv("11111111"))
        assertEquals('6', RutChileno.calcularDv("7654321"))
    }

    @Test fun exigeCuerpoNumericoDeSieteUOchoDigitos() {
        assertFalse(RutChileno.valido("123.456-0"))
        assertFalse(RutChileno.valido("123.456.789-0"))
        assertFalse(RutChileno.valido("12.345.67A-5"))
        assertFalse(RutChileno.valido("12.345.678-A"))
        assertFalse(RutChileno.valido("00.000.000-0"))
        assertFalse(RutChileno.valido(""))
        assertFalse(RutChileno.valido("abc"))
        assertNull(RutChileno.calcularDv("123456"))
        assertNull(RutChileno.calcularDv("123456789"))
        assertNull(RutChileno.calcularDv("1234567A"))
    }
}
