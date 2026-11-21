package com.equipo7.oftaapp.network

import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SincronizacionMonitorTest {
    @After
    fun tearDown() {
        SincronizacionMonitor.exito()
    }

    @Test
    fun exitoRestableceEstadoSincronizado() = runTest {
        SincronizacionMonitor.pendiente("sin conexión")
        assertEquals(SincronizacionMonitor.Estado.PENDIENTE, SincronizacionMonitor.estado.value)

        SincronizacionMonitor.exito()

        assertEquals(SincronizacionMonitor.Estado.SINCRONIZADO, SincronizacionMonitor.estado.value)
    }

    @Test
    fun pendientePublicaMensajeYEstado() = runTest {
        val mensajes = mutableListOf<String>()
        val recolector = launch { SincronizacionMonitor.mensajes.collect { mensajes.add(it) } }
        runCurrent()

        SincronizacionMonitor.pendiente("FHIR no disponible")
        runCurrent()

        assertEquals(SincronizacionMonitor.Estado.PENDIENTE, SincronizacionMonitor.estado.value)
        assertTrue(mensajes.contains("FHIR no disponible"))
        recolector.cancel()
    }
}
