package com.equipo7.oftaapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.equipo7.oftaapp.model.DocumentoAdjunto
import com.equipo7.oftaapp.model.EstadoExamen
import com.equipo7.oftaapp.model.ExamenOftalmologico
import com.equipo7.oftaapp.model.Usuario
import com.equipo7.oftaapp.repository.DocumentoRepository
import com.equipo7.oftaapp.repository.EntradaExamen
import com.equipo7.oftaapp.repository.ExamenRepository
import com.equipo7.oftaapp.util.Fechas
import com.equipo7.oftaapp.util.Validadores
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DetalleExamenUiState(
    val cargando: Boolean = true,
    val examen: ExamenOftalmologico? = null,
    val documentos: List<DocumentoAdjunto> = emptyList(),
    val procesando: Boolean = false,
    val generandoPdf: Boolean = false,
    val error: String? = null,
    val mensaje: String? = null
)

class DetalleExamenViewModel(
    private val examenRepository: ExamenRepository,
    private val documentoRepository: DocumentoRepository,
    private val usuario: Usuario,
    private val examenId: String
) : ViewModel() {
    private val _uiState = MutableStateFlow(DetalleExamenUiState())
    val uiState: StateFlow<DetalleExamenUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            examenRepository.observarPorId(examenId, usuario)
                .catch { _uiState.update { it.copy(cargando = false, error = "No se pudo cargar el examen.") } }
                .collect { examen ->
                    _uiState.update {
                        it.copy(
                            cargando = false,
                            examen = examen,
                            error = if (examen == null) "Examen no encontrado." else it.error
                        )
                    }
                }
        }
        viewModelScope.launch {
            examenRepository.observarDocumentos(examenId)
                .catch { _uiState.update { it.copy(error = "No se pudieron cargar los documentos adjuntos.") } }
                .collect { documentos -> _uiState.update { it.copy(documentos = documentos) } }
        }
    }

    fun cambiarEstado(nuevoEstado: EstadoExamen, observaciones: String = "") {
        if (_uiState.value.procesando) return
        _uiState.update { it.copy(procesando = true, error = null) }
        viewModelScope.launch {
            examenRepository.cambiarEstado(examenId, nuevoEstado, observaciones, usuario)
                .onSuccess {
                    _uiState.update {
                        it.copy(procesando = false, mensaje = "Estado actualizado a ${nuevoEstado.etiqueta}.")
                    }
                }
                .onFailure { fallo -> manejarFallo(fallo) }
        }
    }

    fun actualizarHora(hora: String) {
        val examen = _uiState.value.examen ?: return
        if (_uiState.value.procesando) return
        val errorHora = Validadores.errorHora(hora)
        if (errorHora != null) {
            _uiState.update { it.copy(error = errorHora) }
            return
        }
        _uiState.update { it.copy(procesando = true, error = null) }
        viewModelScope.launch {
            examenRepository.guardar(
                datos = examen.aEntrada(hora = hora.trim()),
                documento = null,
                usuario = usuario
            ).onSuccess {
                _uiState.update { it.copy(procesando = false, mensaje = "Hora actualizada.") }
            }.onFailure { fallo -> manejarFallo(fallo) }
        }
    }

    fun verPdf(compartir: Boolean) {
        val examen = _uiState.value.examen ?: return
        if (_uiState.value.generandoPdf) return
        _uiState.update { it.copy(generandoPdf = true, error = null) }
        viewModelScope.launch {
            documentoRepository.generarInforme(examen, _uiState.value.documentos.firstOrNull { !it.esPdf })
                .onSuccess { ruta ->
                    val accion = if (compartir) {
                        documentoRepository.compartir(ruta, "application/pdf", examen.nombreArchivoPdf)
                    } else {
                        documentoRepository.abrir(ruta, "application/pdf")
                    }
                    accion.onFailure { fallo ->
                        _uiState.update { it.copy(error = fallo.message ?: "No se pudo abrir el informe.") }
                    }
                }
                .onFailure { fallo ->
                    _uiState.update { it.copy(error = fallo.message ?: "No se pudo generar el informe.") }
                }
            _uiState.update { it.copy(generandoPdf = false) }
        }
    }

    fun abrirDocumento(documento: DocumentoAdjunto) {
        documentoRepository.abrir(documento.rutaInterna, documento.mimeType)
            .onFailure { fallo -> _uiState.update { it.copy(error = fallo.message ?: "No se pudo abrir el archivo.") } }
    }

    fun compartirDocumento(documento: DocumentoAdjunto) {
        documentoRepository.compartir(documento.rutaInterna, documento.mimeType, documento.nombreOriginal)
            .onFailure { fallo -> _uiState.update { it.copy(error = fallo.message ?: "No se pudo compartir el archivo.") } }
    }

    fun eliminarDocumento(documento: DocumentoAdjunto) {
        if (_uiState.value.procesando) return
        _uiState.update { it.copy(procesando = true, error = null) }
        viewModelScope.launch {
            examenRepository.eliminarDocumento(documento.id, usuario)
                .onSuccess { _uiState.update { it.copy(procesando = false, mensaje = "Documento eliminado.") } }
                .onFailure { fallo -> manejarFallo(fallo) }
        }
    }

    fun mensajeAtendido() = _uiState.update { it.copy(mensaje = null) }
    fun errorAtendido() = _uiState.update { it.copy(error = null) }

    private fun manejarFallo(fallo: Throwable) {
        _uiState.update { estado ->
            estado.copy(procesando = false, error = fallo.message ?: "No se pudo completar la operación.")
        }
    }

    private fun ExamenOftalmologico.aEntrada(hora: String): EntradaExamen = EntradaExamen(
        id = id,
        pacienteId = pacienteId,
        tipoExamen = tipoExamen,
        fecha = Fechas.aVisible(fecha),
        hora = hora,
        sucursal = sucursal,
        profesional = profesional,
        ojoEvaluado = ojoEvaluado,
        estado = estado,
        observaciones = observaciones,
        conclusion = conclusion,
        agudezaVisualDerecha = agudezaVisualDerecha,
        agudezaVisualIzquierda = agudezaVisualIzquierda,
        presionIntraocularDerecha = presionIntraocularDerecha,
        presionIntraocularIzquierda = presionIntraocularIzquierda,
        refraccionEsferica = refraccionEsferica,
        longitudAxial = longitudAxial
    )
}
