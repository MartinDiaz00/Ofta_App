package com.equipo7.oftaapp.data.local

import com.equipo7.oftaapp.data.local.dao.ExamenListaRow
import com.equipo7.oftaapp.data.local.entity.DocumentoExamenEntity
import com.equipo7.oftaapp.data.local.entity.UsuarioEntity
import com.equipo7.oftaapp.model.EstadoExamen
import com.equipo7.oftaapp.model.Rol
import com.equipo7.oftaapp.TestDatos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MapeadoresTest {
    @Test
    fun pacienteEntitySeConvierteADominioConservandoDatos() {
        val dominio = TestDatos.pacienteEntity().aDominio()

        assertEquals("pac-1", dominio.id)
        assertEquals("12.345.678-5", dominio.rut)
        assertEquals("1995-03-12", dominio.fechaNacimiento)
        assertTrue(dominio.activo)
    }

    @Test
    fun usuarioEntityTraduceRolYAsociaPaciente() {
        val entity = UsuarioEntity(
            id = "usr-1",
            username = "tens",
            passwordHash = "hash",
            passwordSalt = "salt",
            nombreCompleto = "TENS Demo",
            correo = "tens@example.com",
            rol = "OFTALMÓLOGO",
            pacienteId = "pac-1"
        )

        val dominio = entity.aDominio()

        assertEquals("tens", dominio.usuario)
        assertEquals(Rol.OFTALMOLOGO, dominio.rol)
        assertEquals("pac-1", dominio.pacienteId)
    }

    @Test
    fun documentoEntitySeConvierteADominio() {
        val entity = DocumentoExamenEntity(
            id = "doc-1",
            examenId = "exa-1",
            nombreOriginal = "informe.pdf",
            rutaInterna = "documentos/informe.pdf",
            mimeType = "application/pdf",
            tamanoBytes = 100L
        )

        val dominio = entity.aDominio()

        assertEquals("exa-1", dominio.examenId)
        assertTrue(dominio.esPdf)
        assertEquals(100L, dominio.tamanoBytes)
    }

    private fun fila(documentoId: String?) = ExamenListaRow(
        id = "exa-1",
        pacienteId = "pac-1",
        pacienteRut = "12.345.678-5",
        pacienteNombre = "Camila Rojas",
        pacienteFechaNacimiento = "1995-03-12",
        tipoExamen = "Fondo de ojo",
        // Fecha no futura y no anterior al nacimiento del paciente.
        fecha = "2026-12-01",
        hora = "10:30",
        sucursal = "Puerto Montt",
        profesional = "Dra. Paz",
        ojoEvaluado = "Ambos",
        estado = "validado",
        observaciones = "Sin hallazgos.",
        creadoPorId = "usr-1",
        createdAt = 100L,
        updatedAt = 200L,
        conclusion = "",
        agudezaVisualDerecha = "",
        agudezaVisualIzquierda = "",
        presionIntraocularDerecha = "",
        presionIntraocularIzquierda = "",
        refraccionEsferica = "",
        longitudAxial = "",
        sincronizacion = "SINCRONIZADO",
        detalleSincronizacion = "",
        driveFileId = null,
        documentoId = documentoId,
        documentoNombre = if (documentoId != null) "informe.pdf" else null,
        documentoRuta = if (documentoId != null) "documentos/informe.pdf" else null,
        documentoMime = if (documentoId != null) "application/pdf" else null,
        documentoTamano = if (documentoId != null) 100L else null
    )

    @Test
    fun filaDeExamenConDocumentoReconstruyeAdjuntoYEstado() {
        val dominio = fila("doc-1").aDominio()

        assertEquals(EstadoExamen.VALIDADO, dominio.estado)
        assertNotNull(dominio.documento)
        assertEquals("doc-1", dominio.documento?.id)
        assertTrue(dominio.tieneDocumento)
        assertEquals("01/12/2026", dominio.fechaVisible)
        assertEquals("01/12/2026 10:30", dominio.fechaHoraVisible)
    }

    @Test
    fun filaDeExamenSinDocumentoNoInventaAdjunto() {
        val dominio = fila(null).aDominio()

        assertNull(dominio.documento)
        assertFalse(dominio.tieneDocumento)
        assertEquals(EstadoExamen.PENDIENTE, TestDatos.examenEntity(estado = EstadoExamen.PENDIENTE).let {
            EstadoExamen.desde(it.estado)
        })
    }
}
