package com.equipo7.oftaapp.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class TipografiaTest {

    @Test
    fun `tipografia base conserva la API y define los quince estilos`() {
        assertSame(Typography, tipografiaOfta(textoGrande = false))
        assertEquals(15, Typography.estilos().size)
        Typography.estilos().forEach { (nombre, estilo) ->
            assertEquals("$nombre debe tener fuente Roboto", estilo.fontFamily, Typography.bodyLarge.fontFamily)
            assertTrueUnidadDefinida("$nombre/fontSize", estilo.fontSize)
            assertTrueUnidadDefinida("$nombre/lineHeight", estilo.lineHeight)
        }
    }

    @Test
    fun `texto grande escala tamano interlineado y tracking exactamente 1 punto 2`() {
        val base = Typography.estilos()
        val grande = tipografiaOfta(textoGrande = true).estilos()

        base.zip(grande).forEach { (parBase, parGrande) ->
            assertEquals(parBase.first, parGrande.first)
            val estiloBase = parBase.second
            val estiloGrande = parGrande.second
            assertEscala("${parBase.first}/fontSize", estiloBase.fontSize, estiloGrande.fontSize)
            assertEscala("${parBase.first}/lineHeight", estiloBase.lineHeight, estiloGrande.lineHeight)
            assertEscala(
                "${parBase.first}/letterSpacing",
                estiloBase.letterSpacing,
                estiloGrande.letterSpacing
            )
            assertEquals(estiloBase.fontFamily, estiloGrande.fontFamily)
            assertEquals(estiloBase.fontWeight, estiloGrande.fontWeight)
        }
    }

    private fun assertEscala(nombre: String, base: TextUnit, grande: TextUnit) {
        if (base == TextUnit.Unspecified) {
            assertEquals(nombre, TextUnit.Unspecified, grande)
        } else {
            assertEquals(nombre, base.value * 1.2f, grande.value, 0.0001f)
        }
    }

    private fun assertTrueUnidadDefinida(nombre: String, unidad: TextUnit) {
        assertTrue(nombre, unidad != TextUnit.Unspecified)
    }

    private fun Typography.estilos(): List<Pair<String, TextStyle>> = listOf(
        "displayLarge" to displayLarge,
        "displayMedium" to displayMedium,
        "displaySmall" to displaySmall,
        "headlineLarge" to headlineLarge,
        "headlineMedium" to headlineMedium,
        "headlineSmall" to headlineSmall,
        "titleLarge" to titleLarge,
        "titleMedium" to titleMedium,
        "titleSmall" to titleSmall,
        "bodyLarge" to bodyLarge,
        "bodyMedium" to bodyMedium,
        "bodySmall" to bodySmall,
        "labelLarge" to labelLarge,
        "labelMedium" to labelMedium,
        "labelSmall" to labelSmall
    )
}
