package com.equipo7.oftaapp.repository

import android.content.Context
import android.content.SharedPreferences
import com.equipo7.oftaapp.model.ModoDaltonismo
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class PreferenciasRepositoryTest {
    private val editor = mockk<SharedPreferences.Editor>(relaxed = true)
    private val preferencias = mockk<SharedPreferences>(relaxed = true)
    private val contexto = mockk<Context>()

    @Before
    fun setUp() {
        every { contexto.getSharedPreferences("ofta_preferencias", Context.MODE_PRIVATE) } returns preferencias
        every { preferencias.getBoolean("texto_grande", false) } returns false
        every { preferencias.getBoolean("alto_contraste", false) } returns false
        every { preferencias.getString("modo_daltonismo", null) } returns null
        every { preferencias.getString("sesion_usuario_id", null) } returns null
        every { preferencias.edit() } returns editor
        every { editor.putBoolean(any(), any()) } returns editor
        every { editor.putString(any(), any()) } returns editor
        every { editor.remove(any()) } returns editor
    }

    @Test
    fun sesionSeGuardaSeLeeYSeCierra() {
        val repositorio = PreferenciasRepository(contexto)

        assertNull(repositorio.leerSesion())
        repositorio.guardarSesion("usr-1")
        repositorio.cerrarSesion()

        verify { editor.putString("sesion_usuario_id", "usr-1") }
        verify { editor.remove("sesion_usuario_id") }
    }

    @Test
    fun textoGrandeSeActualizaEnElStateFlow() {
        val repositorio = PreferenciasRepository(contexto)

        assertFalse(repositorio.almacenamientoCifrado)
        assertFalse(repositorio.textoGrande.value)
        repositorio.cambiarTextoGrande(true)

        assertEquals(true, repositorio.textoGrande.value)
        verify { editor.putBoolean("texto_grande", true) }
    }

    @Test
    fun altoContrasteSePersisteSinCambiarTextoGrande() {
        val repositorio = PreferenciasRepository(contexto)

        repositorio.cambiarAltoContraste(true)
        repositorio.cambiarTextoGrande(true)

        assertEquals(true, repositorio.altoContraste.value)
        assertEquals(true, repositorio.textoGrande.value)
        verify { editor.putBoolean("alto_contraste", true) }
        verify { editor.putBoolean("texto_grande", true) }
    }

    @Test
    fun modoDaltonismoSePersisteSinCambiarTextoGrande() {
        val repositorio = PreferenciasRepository(contexto)
        repositorio.cambiarTextoGrande(true)

        repositorio.cambiarModoDaltonismo(ModoDaltonismo.DEUTERANOPIA)

        assertEquals(ModoDaltonismo.DEUTERANOPIA, repositorio.modoDaltonismo.value)
        assertEquals(true, repositorio.textoGrande.value)
        verify { editor.putString("modo_daltonismo", "DEUTERANOPIA") }
    }
}
