package com.equipo7.oftaapp

import com.equipo7.oftaapp.util.ValidacionDocumentos
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidacionDocumentosTest {
    @Test fun aceptaPdfJpgJpegYPngPorExtensionOMime() {
        assertTrue(ValidacionDocumentos.valido("informe.pdf", null, 1024))
        assertTrue(ValidacionDocumentos.valido("foto.JPG", "image/jpeg", 1024))
        assertTrue(ValidacionDocumentos.valido("foto.jpeg", "IMAGE/JPEG", 1024))
        assertTrue(ValidacionDocumentos.valido("imagen.png", "image/png", 1024))
        assertTrue(ValidacionDocumentos.valido(null, "application/pdf", 1024))
        assertTrue(ValidacionDocumentos.valido("informe.pdf", "application/pdf; charset=binary", 0))
    }

    @Test fun rechazaWebpOtrosFormatosYMetadatosIncompatibles() {
        assertFalse(ValidacionDocumentos.valido("imagen.webp", "image/webp", 1024))
        assertFalse(ValidacionDocumentos.valido("imagen.png", "image/webp", 1024))
        assertFalse(ValidacionDocumentos.valido("documento.gif", "image/gif", 1024))
        assertFalse(ValidacionDocumentos.valido("documento.pdf", "image/png", 1024))
        assertFalse(ValidacionDocumentos.valido("documento.txt", null, 1024))
        assertFalse(ValidacionDocumentos.valido(null, null, 1024))
    }

    @Test fun admiteElLimiteDeDiezMibYRechazaExcederlo() {
        val limite = ValidacionDocumentos.TAMANO_MAXIMO_BYTES
        assertTrue(ValidacionDocumentos.valido("informe.pdf", "application/pdf", limite))
        assertFalse(ValidacionDocumentos.valido("informe.pdf", "application/pdf", limite + 1))
        assertFalse(ValidacionDocumentos.valido("informe.pdf", "application/pdf", -1))
        assertNull(ValidacionDocumentos.error("informe.pdf", "application/pdf", limite))
        assertNotNull(ValidacionDocumentos.error("informe.pdf", "application/pdf", limite + 1))
    }
}
