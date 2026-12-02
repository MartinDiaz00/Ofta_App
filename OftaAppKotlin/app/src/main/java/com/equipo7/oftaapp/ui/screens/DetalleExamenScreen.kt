package com.equipo7.oftaapp.ui.screens

import android.app.TimePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.equipo7.oftaapp.model.DocumentoAdjunto
import com.equipo7.oftaapp.model.EstadoExamen
import com.equipo7.oftaapp.model.Usuario
import com.equipo7.oftaapp.ui.components.EstadoVacio
import com.equipo7.oftaapp.ui.components.EtiquetaEstado
import com.equipo7.oftaapp.ui.components.EtiquetaSincronizacion
import com.equipo7.oftaapp.ui.components.TextoError
import com.equipo7.oftaapp.util.Archivos
import com.equipo7.oftaapp.util.Fechas
import com.equipo7.oftaapp.util.Validadores
import com.equipo7.oftaapp.viewmodel.DetalleExamenUiState
import java.time.LocalTime

@Composable
fun DetalleExamenScreen(
    uiState: DetalleExamenUiState,
    usuario: Usuario,
    onEditar: (String) -> Unit,
    onCambiarEstado: (EstadoExamen, String) -> Unit,
    onGuardarHora: (String) -> Unit,
    onVerPdf: () -> Unit,
    onCompartirPdf: () -> Unit,
    onAbrirDocumento: (DocumentoAdjunto) -> Unit,
    onCompartirDocumento: (DocumentoAdjunto) -> Unit,
    onEliminarDocumento: (DocumentoAdjunto) -> Unit,
    onMensaje: (String) -> Unit,
    onMensajeAtendido: () -> Unit,
    onErrorAtendido: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contexto = LocalContext.current
    var dialogoObservacion by remember { mutableStateOf(false) }
    var observacion by remember { mutableStateOf("") }
    var documentoParaEliminar by remember { mutableStateOf<DocumentoAdjunto?>(null) }
    var editandoHora by remember { mutableStateOf(false) }
    var nuevaHora by remember { mutableStateOf("") }
    var errorHora by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(uiState.mensaje) {
        uiState.mensaje?.let {
            onMensaje(it)
            onMensajeAtendido()
        }
    }
    LaunchedEffect(uiState.error) {
        uiState.error?.let {
            onMensaje(it)
            onErrorAtendido()
        }
    }

    if (uiState.cargando) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    val examen = uiState.examen
    if (examen == null) {
        EstadoVacio(
            titulo = "Examen no disponible",
            detalle = uiState.error ?: "No se encontró el examen solicitado.",
            modifier = modifier.fillMaxSize()
        )
        return
    }

    val puedeEditar = usuario.rol.puedeEditarExamen(examen.estado)
    val puedeValidar = usuario.rol.puedeValidarExamen() &&
        examen.estado != EstadoExamen.VALIDADO && examen.estado != EstadoExamen.ENTREGADO
    val puedeEntregar = usuario.rol.puedeEntregarExamen() && examen.estado == EstadoExamen.VALIDADO
    val puedeObservar = usuario.rol.puedeValidarExamen() && examen.estado != EstadoExamen.ENTREGADO

    if (dialogoObservacion) {
        AlertDialog(
            onDismissRequest = { dialogoObservacion = false },
            title = { Text("Marcar como observado", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = observacion,
                    onValueChange = { observacion = it.take(500) },
                    label = { Text("Observación clínica") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCambiarEstado(EstadoExamen.OBSERVADO, observacion)
                        dialogoObservacion = false
                    },
                    enabled = observacion.isNotBlank(),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Guardar observación") }
            },
            dismissButton = {
                TextButton(onClick = { dialogoObservacion = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Cancelar")
                }
            }
        )
    }

    documentoParaEliminar?.let { documento ->
        AlertDialog(
            onDismissRequest = { documentoParaEliminar = null },
            title = { Text("Eliminar documento") },
            text = { Text("Se eliminará ${documento.nombreOriginal}. Esta acción no se puede deshacer.") },
            confirmButton = {
                Button(
                    onClick = {
                        onEliminarDocumento(documento)
                        documentoParaEliminar = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { documentoParaEliminar = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Cancelar")
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (uiState.procesando || uiState.generandoPdf) {
            item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        }
        item {
            Seccion(titulo = "Datos del examen") {
                Text(examen.tipoExamen, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                EtiquetaEstado(examen.estado)
                Spacer(Modifier.height(10.dp))
                FilaDato(Icons.Filled.Person, "Paciente", examen.pacienteNombre)
                FilaDato(Icons.Filled.Person, "RUT", examen.pacienteRut)
                FilaDato(Icons.Filled.CalendarMonth, "Fecha", examen.fechaVisible)
                FilaDato(Icons.Filled.Schedule, "Hora", examen.hora)
                FilaDato(Icons.Filled.LocationOn, "Sucursal", examen.sucursal)
                FilaDato(Icons.Filled.Person, "Profesional responsable", examen.profesional)
                FilaDato(Icons.Filled.RemoveRedEye, "Ojo evaluado", examen.ojoEvaluado)
                FilaDato(Icons.Filled.Description, "Número de documento", examen.numeroDocumento)

                if (puedeEditar) {
                    OutlinedButton(
                        onClick = {
                            editandoHora = !editandoHora
                            nuevaHora = examen.hora
                            errorHora = null
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null)
                        Text("Editar hora", modifier = Modifier.padding(start = 8.dp))
                    }
                }
                if (editandoHora) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = nuevaHora,
                            onValueChange = { nuevaHora = it; errorHora = null },
                            label = { Text("Hora (HH:mm)") },
                            isError = errorHora != null || Validadores.errorHora(nuevaHora) != null,
                            supportingText = (errorHora ?: Validadores.errorHora(nuevaHora))?.let { { Text(it) } },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                val inicial = runCatching { LocalTime.parse(nuevaHora) }.getOrDefault(LocalTime.now())
                                TimePickerDialog(
                                    contexto,
                                    { _, hora, minuto -> nuevaHora = "%02d:%02d".format(hora, minuto) },
                                    inicial.hour,
                                    inicial.minute,
                                    true
                                ).show()
                            },
                            modifier = Modifier.size(48.dp)
                        ) { Icon(Icons.Filled.Schedule, contentDescription = "Abrir selector de hora") }
                    }
                    Button(
                        onClick = {
                            val error = Validadores.errorHora(nuevaHora)
                            errorHora = error
                            if (error == null) onGuardarHora(nuevaHora.trim())
                        },
                        enabled = Validadores.errorHora(nuevaHora) == null && !uiState.procesando,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null)
                        Text("Guardar hora", modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        }

        item {
            Seccion(titulo = "Resultados clínicos") {
                Text("Tabla accesible; los resultados no usan solo color para distinguir valores.", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                examen.resultados.forEach { resultado ->
                    Column(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
                        Text(resultado.parametro, fontWeight = FontWeight.SemiBold)
                        Text("Valor: ${resultado.valor}")
                        Text("Unidad: ${resultado.unidad}")
                        Text("Referencia: ${resultado.referencia}")
                    }
                    HorizontalDivider()
                }
            }
        }

        item {
            Seccion(titulo = "Observaciones y conclusión") {
                Text("Observaciones", fontWeight = FontWeight.SemiBold)
                Text(examen.observaciones.ifBlank { "Sin observaciones registradas." })
                Spacer(Modifier.height(8.dp))
                Text("Conclusión", fontWeight = FontWeight.SemiBold)
                Text(examen.conclusion.ifBlank { "Sin conclusión registrada." })
            }
        }

        item {
            Seccion(titulo = "Documentos adjuntos") {
                if (uiState.documentos.isEmpty()) Text("Sin documentos adjuntos.")
                uiState.documentos.forEach { documento ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AttachFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                            Text(documento.nombreOriginal, fontWeight = FontWeight.SemiBold)
                            Text(Archivos.formatearTamano(documento.tamanoBytes), style = MaterialTheme.typography.labelMedium)
                        }
                        IconButton(onClick = { onAbrirDocumento(documento) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Abrir ${documento.nombreOriginal}")
                        }
                        IconButton(onClick = { onCompartirDocumento(documento) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Filled.Share, contentDescription = "Compartir ${documento.nombreOriginal}")
                        }
                        if (usuario.rol.puedeEliminarDocumentos() && examen.estado != EstadoExamen.ENTREGADO) {
                            IconButton(onClick = { documentoParaEliminar = documento }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Filled.Delete, contentDescription = "Eliminar ${documento.nombreOriginal}")
                            }
                        }
                    }
                    HorizontalDivider()
                }
            }
        }

        item {
            Seccion(titulo = "Sincronización con Google Drive") {
                EtiquetaSincronizacion(examen.sincronizacion)
                if (examen.detalleSincronizacion.isNotBlank()) {
                    Text(examen.detalleSincronizacion, modifier = Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodySmall)
                }
                Icon(Icons.Filled.Cloud, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp))
            }
        }

        item {
            Seccion(titulo = "Informe PDF profesional") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onVerPdf,
                        enabled = !uiState.generandoPdf,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Ver PDF") }
                    OutlinedButton(
                        onClick = onCompartirPdf,
                        enabled = !uiState.generandoPdf,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Compartir PDF") }
                }
            }
        }

        if (puedeEditar || puedeValidar || puedeObservar || puedeEntregar) {
            item {
                Seccion(titulo = "Acciones clínicas") {
                    if (puedeEditar) {
                        OutlinedButton(onClick = { onEditar(examen.id) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Icon(Icons.Filled.Edit, contentDescription = null)
                            Text("Editar examen", modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                    if (puedeValidar) {
                        Button(
                            onClick = {
                                if (uiState.documentos.isEmpty()) onMensaje("Adjunta un documento antes de validar.")
                                else onCambiarEstado(EstadoExamen.VALIDADO, "")
                            },
                            enabled = !uiState.procesando,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text("Validar examen") }
                    }
                    if (puedeEntregar) {
                        Button(
                            onClick = {
                                if (uiState.documentos.isEmpty()) onMensaje("El examen necesita un documento antes de entregarse.")
                                else onCambiarEstado(EstadoExamen.ENTREGADO, "")
                            },
                            enabled = !uiState.procesando,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text("Marcar como entregado") }
                    }
                    if (puedeObservar) {
                        OutlinedButton(
                            onClick = { observacion = examen.observaciones; dialogoObservacion = true },
                            enabled = !uiState.procesando,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text("Marcar como observado") }
                    }
                }
            }
        }

        item { TextoError("Datos ficticios, solo para demostración. No se emite diagnóstico ni se reemplaza el criterio profesional.") }
    }
}

@Composable
private fun Seccion(titulo: String, contenido: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().semantics { heading() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(16.dp).fillMaxWidth()) {
            Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
            contenido()
        }
    }
}

@Composable
private fun FilaDato(icono: androidx.compose.ui.graphics.vector.ImageVector, etiqueta: String, valor: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
        Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Text(etiqueta, Modifier.width(150.dp).padding(start = 8.dp), style = MaterialTheme.typography.bodyMedium)
        Text(valor, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}
