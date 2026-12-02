package com.equipo7.oftaapp

import com.equipo7.oftaapp.util.Fechas
import com.equipo7.oftaapp.util.RutChileno
import com.equipo7.oftaapp.util.Validadores
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidadoresTest {
    @Test fun aceptaFechaRealConFormatoCorrecto() {
        assertTrue(Validadores.fechaValida("28/09/2026"))
    }

    @Test fun rechazaFechaImposible() {
        assertFalse(Validadores.fechaValida("31/02/2026"))
    }

    @Test fun rechazaFechaConFormatoIncorrecto() {
        assertFalse(Validadores.fechaValida("2026-09-28"))
    }

    @Test fun validaCorreoBasicoYOpcional() {
        assertTrue(Validadores.correoValido("persona@ejemplo.cl"))
        assertTrue(Validadores.correoValido("nombre.apellido+tag@dominio.com"))
        assertFalse(Validadores.correoValido("persona-ejemplo.cl"))
        assertFalse(Validadores.correoValido("@ejemplo.cl"))
        assertFalse(Validadores.correoValido("persona@.cl"))
        assertFalse(Validadores.correoValido(""))
        assertTrue(Validadores.correoOpcionalValido("  "))
        assertFalse(Validadores.correoOpcionalValido("correo-invalido"))
    }

    @Test fun delegaValidacionYFormatoDeRut() {
        assertTrue(Validadores.rutValido("11.111.111-1"))
        assertTrue(Validadores.rutValido("12.345.678-5"))
        assertTrue(Validadores.rutValido("7.654.321-6"))
        assertTrue(Validadores.rutValido("11.111.112-k"))
        assertFalse(Validadores.rutValido("12.345.678-9"))
        assertFalse(Validadores.rutValido("15.790.867-2"))
        assertEquals(RutChileno.MENSAJE_RUT_INVALIDO, Validadores.errorRut("12.345.678-9"))
        assertNull(Validadores.errorRut("12.345.678-5"))

        assertEquals("12345678K", Validadores.rutLimpio(" 12.345.678-k "))
        assertEquals("12.345.678-5", Validadores.rutFormateado("12345678-5"))
        assertEquals("12.345.678-5", Validadores.rutNormalizado("12.345.678-5"))
    }

    @Test fun formateaRutMientrasSeEscribe() {
        assertEquals("12.345.678-9", Validadores.formatearRutMientrasEscribe("123456789"))
        assertEquals("12.345.678-9", Validadores.formatearRutMientrasEscribe("12.345.678-9"))
        assertEquals("12.345.678-K", Validadores.formatearRutMientrasEscribe("12345678k"))
        assertEquals("1", Validadores.formatearRutMientrasEscribe("1"))
        assertEquals("", Validadores.formatearRutMientrasEscribe("abc"))
    }

    @Test fun validaYNormalizaTelefonosChilenos() {
        assertTrue(Validadores.telefonoValido("912345678"))
        assertTrue(Validadores.telefonoValido("+56912345678"))
        assertTrue(Validadores.telefonoValido("56912345678"))
        assertTrue(Validadores.telefonoValido("+56 9 1234 5678"))
        assertTrue(Validadores.telefonoValido("+56-9-1234-5678"))
        assertEquals("+56912345678", Validadores.telefonoNormalizado("+56 9 1234-5678"))
        assertEquals("+56912345678", Validadores.telefonoNormalizado("9 1234-5678"))

        assertFalse(Validadores.telefonoValido("81234567"))
        assertFalse(Validadores.telefonoValido("12345"))
        assertFalse(Validadores.telefonoValido("+56812345678"))
        assertFalse(Validadores.telefonoValido("+5691234567"))
        assertFalse(Validadores.telefonoValido("+569123456789"))
        assertFalse(Validadores.telefonoValido(""))
        assertTrue(Validadores.telefonoOpcionalValido("  "))
        assertTrue(Validadores.telefonoOpcionalValido("+56 9 1234-5678"))
        assertFalse(Validadores.telefonoOpcionalValido("123"))
    }

    @Test fun validaNombresIndividualesYCompletos() {
        assertTrue(Validadores.nombrePropioValido("  María José  "))
        assertTrue(Validadores.nombrePropioValido("Álvaro Ñuñez"))
        assertTrue(Validadores.nombrePropioValido("O'Brien"))
        assertTrue(Validadores.nombrePropioValido("O’Brien"))
        assertTrue(Validadores.nombrePropioValido("María-José"))
        assertTrue(Validadores.apellidoValido("Pérez-Soto"))
        assertTrue(Validadores.nombrePropioValido("a".repeat(60)))
        assertFalse(Validadores.nombrePropioValido("A"))
        assertFalse(Validadores.nombrePropioValido("a".repeat(61)))
        assertFalse(Validadores.nombrePropioValido("Nombre123"))
        assertFalse(Validadores.nombrePropioValido("María  José"))
        assertFalse(Validadores.nombrePropioValido("María\tJosé"))
        assertFalse(Validadores.nombrePropioValido("   "))

        assertTrue(Validadores.nombreValido("Juan O'Brien"))
        assertTrue(Validadores.nombreValido("a".repeat(120)))
        assertFalse(Validadores.nombreValido("a".repeat(121)))
        assertTrue(Validadores.textoValido("hola"))
        assertFalse(Validadores.textoValido("  "))
        assertTrue(Validadores.previsionValida("Fonasa"))
        assertFalse(Validadores.previsionValida(" "))
    }

    @Test fun validaUsuarioYClave() {
        assertTrue(Validadores.usuarioValido("admin.ofta"))
        assertTrue(Validadores.usuarioValido("tens_01"))
        assertFalse(Validadores.usuarioValido("ab"))
        assertFalse(Validadores.usuarioValido("usuario con espacio"))
        assertTrue(Validadores.claveValida("1234"))
        assertFalse(Validadores.claveValida("123"))
    }

    @Test fun observacionMaximoQuinientosCaracteres() {
        assertTrue(Validadores.observacionValida("a".repeat(500)))
        assertFalse(Validadores.observacionValida("a".repeat(501)))
    }

    @Test fun fechaVisibleSeConvierteUnaSolaVez() {
        assertEquals("2026-11-16", Fechas.aIso("16/11/2026"))
        assertNull(Fechas.aIso("2026-11-16"))
    }
}
