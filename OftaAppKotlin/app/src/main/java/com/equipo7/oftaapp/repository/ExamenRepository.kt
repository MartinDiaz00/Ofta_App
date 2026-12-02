package com.equipo7.oftaapp.repository

import android.content.Context
import androidx.room.withTransaction
import com.equipo7.oftaapp.data.local.AppDatabase
import com.equipo7.oftaapp.data.local.aDominio
import com.equipo7.oftaapp.data.local.entity.DocumentoExamenEntity
import com.equipo7.oftaapp.data.local.entity.ExamenEntity
import com.equipo7.oftaapp.model.DocumentoAdjunto
import com.equipo7.oftaapp.model.EstadoExamen
import com.equipo7.oftaapp.model.EstadoSincronizacion
import com.equipo7.oftaapp.model.ExamenOftalmologico
import com.equipo7.oftaapp.model.ReglasExamen
import com.equipo7.oftaapp.model.Rol
import com.equipo7.oftaapp.model.Usuario
import com.equipo7.oftaapp.network.FhirRemoteService
import com.equipo7.oftaapp.network.googledrive.DriveSyncScheduler
import com.equipo7.oftaapp.network.googledrive.GoogleDriveMonitor
import com.equipo7.oftaapp.notifications.NotificationHelper
import com.equipo7.oftaapp.util.CampoClinico
import com.equipo7.oftaapp.util.Fechas
import com.equipo7.oftaapp.util.ValidacionClinica
import com.equipo7.oftaapp.util.Validadores
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.util.UUID

data class EntradaExamen(
    val id: String = "",
    val pacienteId: String,
    val tipoExamen: String,
    val fecha: String,
    val hora: String,
    val sucursal: String,
    val profesional: String,
    val ojoEvaluado: String,
    val estado: EstadoExamen,
    val observaciones: String,
    val conclusion: String = "",
    val agudezaVisualDerecha: String = "",
    val agudezaVisualIzquierda: String = "",
    val presionIntraocularDerecha: String = "",
    val presionIntraocularIzquierda: String = "",
    val refraccionEsferica: String = "",
    val longitudAxial: String = ""
)

class ExamenRepository(
    private val database: AppDatabase,
    private val documentoRepository: DocumentoRepository,
    private val context: Context,
    private val driveSyncScheduler: DriveSyncScheduler? = null,
    private val fhirRemoteService: FhirRemoteService? = null
) {
    fun observarTodos(usuario: Usuario): Flow<List<ExamenOftalmologico>> {
        val flujo = if (usuario.rol == Rol.PACIENTE) {
            val pacienteId = usuario.pacienteId
            if (pacienteId.isNullOrBlank()) flowOf(emptyList()) else {
                database.examenDao().observarPorPaciente(pacienteId)
            }
        } else {
            database.examenDao().observarTodos()
        }
        return flujo.map { filas -> filas.map { it.aDominio() } }
    }

    fun observarPorId(id: String, usuario: Usuario): Flow<ExamenOftalmologico?> =
        database.examenDao().observarPorId(id).map { fila ->
            val visible = if (usuario.rol == Rol.PACIENTE) {
                fila?.takeIf { it.pacienteId == usuario.pacienteId }
            } else {
                fila
            }
            visible?.aDominio()
        }

    fun observarDocumentos(examenId: String): Flow<List<DocumentoAdjunto>> =
        database.documentoDao().observarPorExamen(examenId).map { documentos ->
            documentos.map { it.aDominio() }
        }

    suspend fun obtenerPorId(id: String): ExamenOftalmologico? =
        database.examenDao().obtenerDetallePorId(id)?.aDominio()

    suspend fun obtenerDocumentos(examenId: String): List<DocumentoAdjunto> =
        database.documentoDao().listarPorExamen(examenId).map { it.aDominio() }

    suspend fun contarDocumentos(examenId: String): Int =
        database.documentoDao().contarPorExamen(examenId)

    suspend fun guardar(
        datos: EntradaExamen,
        documento: DocumentoSeleccionado?,
        usuario: Usuario
    ): Result<String> = runCatching {
        val paciente = database.pacienteDao().obtenerPorId(datos.pacienteId)
            ?: error("Selecciona un paciente válido.")
        val fechaIso = Fechas.aIso(datos.fecha)
            ?: error("La fecha del examen debe tener el formato dd/MM/aaaa.")
        val errorFecha = Validadores.errorFechaExamen(
            datos.fecha,
            Fechas.aVisible(paciente.fechaNacimiento)
        )
        require(errorFecha == null) { errorFecha.orEmpty() }
        val errorHora = Validadores.errorHora(datos.hora)
        require(errorHora == null) { errorHora.orEmpty() }
        val datosNormalizados = datos.copy(
            agudezaVisualDerecha = ValidacionClinica.normalizarDecimal(datos.agudezaVisualDerecha),
            agudezaVisualIzquierda = ValidacionClinica.normalizarDecimal(datos.agudezaVisualIzquierda),
            presionIntraocularDerecha = ValidacionClinica.normalizarDecimal(datos.presionIntraocularDerecha),
            presionIntraocularIzquierda = ValidacionClinica.normalizarDecimal(datos.presionIntraocularIzquierda),
            refraccionEsferica = ValidacionClinica.normalizarDecimal(datos.refraccionEsferica),
            longitudAxial = ValidacionClinica.normalizarDecimal(datos.longitudAxial)
        )
        listOf(
            CampoClinico.AGUDEZA_VISUAL to datosNormalizados.agudezaVisualDerecha,
            CampoClinico.AGUDEZA_VISUAL to datosNormalizados.agudezaVisualIzquierda,
            CampoClinico.PRESION_INTRAOCULAR to datosNormalizados.presionIntraocularDerecha,
            CampoClinico.PRESION_INTRAOCULAR to datosNormalizados.presionIntraocularIzquierda,
            CampoClinico.REFRACCION_ESFERICA to datosNormalizados.refraccionEsferica,
            CampoClinico.LONGITUD_AXIAL to datosNormalizados.longitudAxial
        ).forEach { (campo, valor) ->
            if (valor.isNotBlank()) {
                val error = ValidacionClinica.error(campo, valor)
                require(error == null) { error.orEmpty() }
            }
        }
        require(Validadores.textoValido(datos.tipoExamen)) { "Selecciona el tipo de examen." }
        require(Validadores.textoValido(datos.sucursal)) { "Selecciona la sucursal." }
        require(Validadores.textoValido(datos.profesional)) { "Selecciona el profesional." }
        require(Validadores.textoValido(datos.ojoEvaluado)) { "Selecciona el ojo evaluado." }
        require(Validadores.observacionValida(datos.observaciones)) {
            "Las observaciones no pueden superar 500 caracteres."
        }
        require(Validadores.observacionValida(datosNormalizados.conclusion)) {
            "La conclusión no puede superar 500 caracteres."
        }

        val id = datos.id.ifBlank { "exa-${UUID.randomUUID()}" }
        val anterior = if (datos.id.isBlank()) {
            null
        } else {
            database.examenDao().obtenerPorId(datos.id)
                ?: error("El examen que intentas editar ya no existe.")
        }
        val estadoAnterior = anterior?.let { EstadoExamen.desde(it.estado) }
        if (anterior == null) {
            require(usuario.rol.puedeRegistrarExamen()) { "Tu rol no puede registrar exámenes." }
        } else {
            val estadoActual = estadoAnterior ?: EstadoExamen.PENDIENTE
            require(usuario.rol.puedeEditarExamen(estadoActual)) {
                "Tu rol no puede editar un examen en estado ${estadoActual.etiqueta}."
            }
            val errorTransicion = ReglasExamen.validarTransicion(
                rol = usuario.rol,
                estadoActual = estadoActual,
                estadoNuevo = datos.estado
            )
            require(errorTransicion == null) { errorTransicion.orEmpty() }
        }

        val documentosExistentes = database.documentoDao().contarPorExamen(id)
        val tieneDocumento = documento != null || documentosExistentes > 0
        val errorEstado = ReglasExamen.validarEstado(
            estado = datos.estado,
            rol = usuario.rol,
            observaciones = datos.observaciones,
            tieneDocumento = tieneDocumento
        )
        require(errorEstado == null) { errorEstado.orEmpty() }

        val copia = documento?.let { seleccionado ->
            documentoRepository.copiarDocumento(seleccionado).getOrElse { fallo ->
                throw IllegalArgumentException(fallo.message ?: "No se pudo guardar el documento.")
            }
        }
        val ahora = System.currentTimeMillis()
        val examenEntity = ExamenEntity(
            id = id,
            pacienteId = paciente.id,
            tipoExamen = datos.tipoExamen.trim(),
            fecha = fechaIso,
            hora = datos.hora.trim(),
            sucursal = datos.sucursal.trim(),
            profesional = datos.profesional.trim(),
            ojoEvaluado = datos.ojoEvaluado.trim(),
            estado = datos.estado.name,
            observaciones = datos.observaciones.trim(),
            creadoPorId = anterior?.creadoPorId ?: usuario.id,
            createdAt = anterior?.createdAt ?: ahora,
            updatedAt = ahora,
            conclusion = datosNormalizados.conclusion.trim(),
            agudezaVisualDerecha = datosNormalizados.agudezaVisualDerecha,
            agudezaVisualIzquierda = datosNormalizados.agudezaVisualIzquierda,
            presionIntraocularDerecha = datosNormalizados.presionIntraocularDerecha,
            presionIntraocularIzquierda = datosNormalizados.presionIntraocularIzquierda,
            refraccionEsferica = datosNormalizados.refraccionEsferica,
            longitudAxial = datosNormalizados.longitudAxial,
            sincronizacion = EstadoSincronizacion.PENDIENTE.name,
            detalleSincronizacion = "Informe pendiente de sincronización con Google Drive.",
            driveFileId = anterior?.driveFileId
        )

        try {
            database.withTransaction {
                if (anterior == null) database.examenDao().insertar(examenEntity)
                else database.examenDao().actualizar(examenEntity)
                copia?.let { documentoCopiado ->
                    database.documentoDao().insertar(
                        DocumentoExamenEntity(
                            id = "doc-${UUID.randomUUID()}",
                            examenId = id,
                            nombreOriginal = documentoCopiado.nombreOriginal,
                            rutaInterna = documentoCopiado.rutaInterna,
                            mimeType = documentoCopiado.mimeType,
                            tamanoBytes = documentoCopiado.tamanoBytes,
                            createdAt = ahora
                        )
                    )
                }
            }
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            copia?.let { documentoRepository.eliminarArchivo(it.rutaInterna) }
            throw error
        }

        programarSincronizacion(id)
        val examenGuardado = com.equipo7.oftaapp.model.ExamenOftalmologico(
            id = id,
            pacienteId = paciente.id,
            pacienteNombre = paciente.nombreCompleto,
            pacienteRut = paciente.rut,
            tipoExamen = datos.tipoExamen.trim(),
            fecha = fechaIso,
            hora = datos.hora.trim(),
            sucursal = datos.sucursal.trim(),
            profesional = datos.profesional.trim(),
            ojoEvaluado = datos.ojoEvaluado.trim(),
            estado = datos.estado,
            observaciones = datos.observaciones.trim(),
            creadoPorId = anterior?.creadoPorId ?: usuario.id,
            createdAt = anterior?.createdAt ?: ahora,
            updatedAt = ahora,
            conclusion = datosNormalizados.conclusion.trim(),
            agudezaVisualDerecha = datosNormalizados.agudezaVisualDerecha,
            agudezaVisualIzquierda = datosNormalizados.agudezaVisualIzquierda,
            presionIntraocularDerecha = datosNormalizados.presionIntraocularDerecha,
            presionIntraocularIzquierda = datosNormalizados.presionIntraocularIzquierda,
            refraccionEsferica = datosNormalizados.refraccionEsferica,
            longitudAxial = datosNormalizados.longitudAxial,
            pacienteFechaNacimiento = paciente.fechaNacimiento
        )
        fhirRemoteService?.sincronizarExamen(examenGuardado)
        if (anterior == null) {
            NotificationHelper.notificarExamenAgendado(
                contexto = context,
                examenId = id,
                paciente = paciente.nombreCompleto,
                tipoExamen = datos.tipoExamen,
                fechaHora = "${Fechas.aVisible(fechaIso)} ${datos.hora}",
                sucursal = datos.sucursal,
                profesional = datos.profesional
            )
        }
        if (estadoAnterior != datos.estado) {
            notificarResultadoDisponible(
                paciente = paciente.nombreCompleto,
                tipoExamen = datos.tipoExamen,
                estado = datos.estado
            )
        }
        id
    }

    suspend fun cambiarEstado(
        examenId: String,
        nuevoEstado: EstadoExamen,
        observaciones: String,
        usuario: Usuario
    ): Result<Unit> = runCatching {
        val examen = database.examenDao().obtenerPorId(examenId)
            ?: error("El examen ya no existe.")
        val actual = EstadoExamen.desde(examen.estado)
        val transicion = ReglasExamen.validarTransicion(usuario.rol, actual, nuevoEstado)
        require(transicion == null) { transicion.orEmpty() }
        val tieneDocumento = database.documentoDao().contarPorExamen(examenId) > 0
        val errorEstado = ReglasExamen.validarEstado(
            nuevoEstado,
            usuario.rol,
            observaciones,
            tieneDocumento
        )
        require(errorEstado == null) { errorEstado.orEmpty() }
        val observacionFinal = observaciones.trim().ifBlank { examen.observaciones }
        database.examenDao().actualizarEstado(
            id = examenId,
            estado = nuevoEstado.name,
            observaciones = observacionFinal,
            updatedAt = System.currentTimeMillis()
        )
        programarSincronizacion(examenId)
        val paciente = database.pacienteDao().obtenerPorId(examen.pacienteId)
        fhirRemoteService?.sincronizarExamen(
            com.equipo7.oftaapp.model.ExamenOftalmologico(
                id = examen.id,
                pacienteId = examen.pacienteId,
                pacienteNombre = paciente?.nombreCompleto.orEmpty(),
                pacienteRut = paciente?.rut.orEmpty(),
                tipoExamen = examen.tipoExamen,
                fecha = examen.fecha,
                hora = examen.hora,
                sucursal = examen.sucursal,
                profesional = examen.profesional,
                ojoEvaluado = examen.ojoEvaluado,
                estado = nuevoEstado,
                observaciones = observacionFinal,
                creadoPorId = examen.creadoPorId,
                createdAt = examen.createdAt,
                updatedAt = System.currentTimeMillis(),
                conclusion = examen.conclusion,
                agudezaVisualDerecha = examen.agudezaVisualDerecha,
                agudezaVisualIzquierda = examen.agudezaVisualIzquierda,
                presionIntraocularDerecha = examen.presionIntraocularDerecha,
                presionIntraocularIzquierda = examen.presionIntraocularIzquierda,
                refraccionEsferica = examen.refraccionEsferica,
                longitudAxial = examen.longitudAxial,
                pacienteFechaNacimiento = paciente?.fechaNacimiento.orEmpty()
            )
        )
        if (actual != nuevoEstado) {
            val paciente = database.pacienteDao().obtenerPorId(examen.pacienteId)
            notificarResultadoDisponible(
                paciente = paciente?.nombreCompleto ?: "Paciente",
                tipoExamen = examen.tipoExamen,
                estado = nuevoEstado
            )
        }
    }

    suspend fun sincronizarPendentes(): Result<Int> = runCatching {
        val filas = database.examenDao().observarTodos()
            .first()
            .filter { it.sincronizacion != EstadoSincronizacion.SINCRONIZADO.name }
        filas.forEach { programarSincronizacion(it.id) }
        filas.size
    }

    suspend fun eliminarDocumento(documentoId: String, usuario: Usuario): Result<Unit> = runCatching {
        require(usuario.rol.puedeEliminarDocumentos()) {
            "Solo TENS o administrador pueden eliminar documentos."
        }
        val documento = database.documentoDao().obtenerPorId(documentoId)
            ?: error("El documento ya no existe.")
        val examen = database.examenDao().obtenerPorId(documento.examenId)
            ?: error("El examen asociado ya no existe.")
        require(EstadoExamen.desde(examen.estado) != EstadoExamen.ENTREGADO) {
            "No se pueden eliminar documentos de un examen entregado."
        }
        database.documentoDao().eliminar(documentoId)
        documentoRepository.eliminarArchivo(documento.rutaInterna)
        programarSincronizacion(examen.id)
    }

    fun cancelarRespaldos() {
        driveSyncScheduler?.cancelarTodos()
    }

    private suspend fun programarSincronizacion(examenId: String) {
        runCatching { driveSyncScheduler?.programar(examenId) }
            .onFailure { fallo ->
                if (fallo is CancellationException) throw fallo
                database.examenDao().actualizarSincronizacion(
                    id = examenId,
                    estado = EstadoSincronizacion.ERROR.name,
                    detalle = "No se pudo programar la sincronización con Google Drive.",
                    driveFileId = database.examenDao().obtenerPorId(examenId)?.driveFileId
                )
                GoogleDriveMonitor.error()
            }
    }

    private fun notificarResultadoDisponible(
        paciente: String,
        tipoExamen: String,
        estado: EstadoExamen
    ) {
        if (estado != EstadoExamen.VALIDADO && estado != EstadoExamen.ENTREGADO) return
        NotificationHelper.mostrar(
            contexto = context,
            titulo = "Resultado disponible",
            mensaje = "$paciente · $tipoExamen está ${estado.etiqueta.lowercase()}."
        )
    }
}
