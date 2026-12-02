package com.equipo7.oftaapp

import com.equipo7.oftaapp.util.CampoClinico
import com.equipo7.oftaapp.util.ValidacionClinica
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidacionClinicaTest {
    @Test fun normalizaDecimalesConComaOPunto() {
        assertEquals("-12.50", ValidacionClinica.normalizarDecimal("  -12,50  "))
        assertEquals("0.75", ValidacionClinica.normalizarDecimal("0.75"))
        assertTrue(ValidacionClinica.valido(CampoClinico.AGUDEZA_VISUAL, "0,50"))
        assertTrue(ValidacionClinica.valido(CampoClinico.AGUDEZA_VISUAL, "0.50"))
        assertFalse(ValidacionClinica.valido(CampoClinico.AGUDEZA_VISUAL, "1,2,3"))
        assertFalse(ValidacionClinica.valido(CampoClinico.AGUDEZA_VISUAL, "1.2.3"))
        assertFalse(ValidacionClinica.valido(CampoClinico.AGUDEZA_VISUAL, "1e0"))
        assertFalse(ValidacionClinica.valido(CampoClinico.AGUDEZA_VISUAL, ""))
    }

    @Test fun validaLimitesDeAgudezaVisual() {
        assertTrue(ValidacionClinica.valido(CampoClinico.AGUDEZA_VISUAL, "0.01"))
        assertTrue(ValidacionClinica.valido(CampoClinico.AGUDEZA_VISUAL, "2,00"))
        assertFalse(ValidacionClinica.valido(CampoClinico.AGUDEZA_VISUAL, "0.00"))
        assertFalse(ValidacionClinica.valido(CampoClinico.AGUDEZA_VISUAL, "2.01"))
    }

    @Test fun validaLimitesDePresionIntraocular() {
        assertTrue(ValidacionClinica.valido(CampoClinico.PRESION_INTRAOCULAR, "5,0"))
        assertTrue(ValidacionClinica.valido(CampoClinico.PRESION_INTRAOCULAR, "60.0"))
        assertFalse(ValidacionClinica.valido(CampoClinico.PRESION_INTRAOCULAR, "4.9"))
        assertFalse(ValidacionClinica.valido(CampoClinico.PRESION_INTRAOCULAR, "60,1"))
    }

    @Test fun validaLimitesDeRefraccionEsferica() {
        assertTrue(ValidacionClinica.valido(CampoClinico.REFRACCION_ESFERICA, "-30,00"))
        assertTrue(ValidacionClinica.valido(CampoClinico.REFRACCION_ESFERICA, "30.00"))
        assertFalse(ValidacionClinica.valido(CampoClinico.REFRACCION_ESFERICA, "-30.01"))
        assertFalse(ValidacionClinica.valido(CampoClinico.REFRACCION_ESFERICA, "30,01"))
    }

    @Test fun validaLimitesDeLongitudAxial() {
        assertTrue(ValidacionClinica.valido(CampoClinico.LONGITUD_AXIAL, "15,0"))
        assertTrue(ValidacionClinica.valido(CampoClinico.LONGITUD_AXIAL, "40.0"))
        assertFalse(ValidacionClinica.valido(CampoClinico.LONGITUD_AXIAL, "14.9"))
        assertFalse(ValidacionClinica.valido(CampoClinico.LONGITUD_AXIAL, "40,1"))
    }

    @Test fun devuelveErrorSoloParaValoresFueraDeFormatoORango() {
        assertNull(ValidacionClinica.error(CampoClinico.PRESION_INTRAOCULAR, "12,5"))
        assertNotNull(ValidacionClinica.error(CampoClinico.PRESION_INTRAOCULAR, "61"))
        assertNotNull(ValidacionClinica.error(CampoClinico.PRESION_INTRAOCULAR, "abc"))
    }
}
