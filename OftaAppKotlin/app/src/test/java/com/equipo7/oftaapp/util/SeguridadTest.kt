package com.equipo7.oftaapp.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SeguridadTest {
    @Test
    fun hashEsDeterministaYDependeDelSalt() {
        val salt = "abc123"
        val esperado = Seguridad.hash("1234", salt)

        assertEquals(esperado, Seguridad.hash("1234", salt))
        assertNotEquals(esperado, Seguridad.hash("1234", "otro-salt"))
        assertNotEquals(esperado, Seguridad.hash("12345", salt))
        assertEquals(64, esperado.length)
    }

    @Test
    fun verificarAceptaSoloLaClaveCorrecta() {
        val salt = Seguridad.nuevoSalt()
        val hash = Seguridad.hash("1234", salt)

        assertTrue(Seguridad.verificar("1234", salt, hash))
        assertFalse(Seguridad.verificar("12345", salt, hash))
        assertFalse(Seguridad.verificar("1234", salt, "malo"))
    }

    @Test
    fun saltGeneradoEsUnico() {
        val primero = Seguridad.nuevoSalt()
        val segundo = Seguridad.nuevoSalt()

        assertEquals(32, primero.length)
        assertTrue(primero.matches(Regex("[0-9a-f]{32}")))
        assertNotEquals(primero, segundo)
    }
}
