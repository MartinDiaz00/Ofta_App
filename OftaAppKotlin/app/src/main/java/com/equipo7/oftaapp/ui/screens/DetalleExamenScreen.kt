package com.equipo7.oftaapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.equipo7.oftaapp.model.DocumentoAdjunto
import com.equipo7.oftaapp.model.EstadoExamen
import com.equipo7.oftaapp.model.Usuario
import com.equipo7.oftaapp.repository.DocumentoRepository
import com.equipo7.oftaapp.ui.components.AvatarIniciales
import com.equipo7.oftaapp.ui.components.BotonGradiente
import com.equipo7.oftaapp.ui.components.EncabezadoSeccion
import com.equipo7.oftaapp.ui.components.EtiquetaEstado
import com.equipo7.oftaapp.ui.components.EstadoVacio
import com.equipo7.oftaapp.ui.components.HeroDegradado
import com.equipo7.oftaapp.ui.components.TextoError
import com.equipo7.oftaapp.ui.components.colorEstado
import com.equipo7.oftaapp.ui.theme.AzulIris
import com.equipo7.oftaapp.ui.theme.BordeClinico
import com.equipo7.oftaapp.ui.theme.DegradadoAmanecer
import com.equipo7.oftaapp.ui.theme.DegradadoCoral
import com.equipo7.oftaapp.ui.theme.DegradadoIris
import com.equipo7.oftaapp.ui.theme.DegradadoMenta
import com.equipo7.oftaapp.ui.theme.DivisorSuave
import com.equipo7.oftaapp.ui.theme.ErrorFormulario
import com.equipo7.oftaapp.ui.theme.TarjetaBlanca
import com.equipo7.oftaapp.ui.theme.TextoSecundario
import com.equipo7.oftaapp.ui.theme.VerdeOfta
import com.equipo7.oftaapp.util.Archivos
import com.equipo7.oftaapp.util.Fechas
import com.equipo7.oftaapp.viewmodel.DetalleExamenUiState
import kotlinx.coroutines.launch

@Composable
fun DetalleExamenScreen(
    uiState: DetalleExamenUiState,
    usuario: Usuario,
    documentoRepository: DocumentoRepository,
    onEditar: (String) -> Unit,
    onCambiarEstado: (EstadoExamen, String) -> Unit,
    onEliminarDocumento: (DocumentoAdjunto) -> Unit,
    onMensaje: (String) -> Unit,
    onMensajeAtendido: () -> Unit,
    onErrorAtendido: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contexto = LocalContext.current
    val scope = rememberCoroutineScope()
    var dialogoObservacion by remember { mutableStateOf(false) }
    var observacion by remember { mutableStateOf("") }
    var documentoParaEliminar by remember { mutableStateOf<DocumentoAdjunto?>(null) }
    var generandoPdf by remember { mutableStateOf(false) }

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
        Column(
            modifier = modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CircularProgressIndicator(color = VerdeOfta)
        }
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

    val puedeValidar = usuario.rol.puedeValidarExamen() &&
        examen.estado != EstadoExamen.VALIDADO &&
        examen.estado != EstadoExamen.ENTREGADO
    val puedeObservar = usuario.rol.puedeValidarExamen() &&
        examen.estado != EstadoExamen.ENTREGADO
    val puedeEntregar = usuario.rol.puedeEntregarExamen() &&
        examen.estado == EstadoExamen.VALIDADO
    val puedeEditar = usuario.rol.puedeEditarExamen(examen.estado)

    val coloresEstado = when (examen.estado) {
        EstadoExamen.PENDIENTE -> DegradadoAmanecer
        EstadoExamen.VALIDADO -> DegradadoMenta
        EstadoExamen.OBSERVADO -> DegradadoCoral
        EstadoExamen.ENTREGADO -> DegradadoIris
    }

    if (dialogoObservacion) {
        AlertDialog(
            onDismissRequest = { dialogoObservacion = false },
            containerColor = TarjetaBlanca,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "Marcar como observado",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Column {
                    Text(
                        text = "Describe el motivo clínico de la observación.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextoSecundario
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    com.equipo7.oftaapp.ui.components.CampoTexto(
                        etiqueta = "Observación",
                        valor = observacion,
                        onValorCambiado = { observacion = it.take(500) },
                        textoAyuda = "${observacion.length}/500 caracteres",
                        lineas = 3
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCambiarEstado(EstadoExamen.OBSERVADO, observacion)
                        dialogoObservacion = false
                    },
                    enabled = observacion.isNotBlank()
                ) {
                    Text(text = "Guardar observación", color = VerdeOfta, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { dialogoObservacion = false }) {
                    Text(text = "Cancelar", color = TextoSecundario)
                }
            }
        )
    }

    documentoParaEliminar?.let { documento ->
        AlertDialog(
            onDismissRequest = { documentoParaEliminar = null },
            containerColor = TarjetaBlanca,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "Eliminar documento",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = "Se eliminará ${documento.nombreOriginal} del examen. Esta acción no se puede deshacer.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextoSecundario
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onEliminarDocumento(documento)
                        documentoParaEliminar = null
                    }
                ) {
                    Text(text = "Eliminar", color = ErrorFormulario, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { documentoParaEliminar = null }) {
                    Text(text = "Cancelar", color = TextoSecundario)
                }
            }
        )
    }

    fun generarInforme(compartir: Boolean) {
        if (generandoPdf) return
        generandoPdf = true
        scope.launch {
            val foto = uiState.documentos.firstOrNull {
                it.nombreOriginal.startsWith("fondo_ojo_", ignoreCase = true) && !it.esPdf
            } ?: uiState.documentos.firstOrNull { !it.esPdf }
            documentoRepository.generarInforme(examen, foto)
                .onSuccess { ruta ->
                    val nombre = "informe_${examen.id}.pdf"
                    val accion = if (compartir) {
                        documentoRepository.compartir(ruta, "application/pdf", nombre)
                    } else {
                        documentoRepository.abrir(ruta, "application/pdf")
                    }
                    accion.onFailure {
                        onMensaje(it.message ?: "No se pudo abrir el informe.")
                    }
                }
                .onFailure { onMensaje(it.message ?: "No se pudo generar el informe.") }
            generandoPdf = false
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (uiState.procesando) {
            item {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = coloresEstado.last()
                )
            }
        }

        item {
            HeroDegradado(colores = coloresEstado) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .background(Color.White.copy(alpha = 0.20f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Description,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = examen.tipoExamen,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Examen oftalmológico",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.82f)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .background(Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = examen.estado.etiqueta,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AvatarIniciales(
                            nombre = examen.pacienteNombre,
                            tamano = 40.dp,
                            colores = DegradadoIris
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = examen.pacienteNombre,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "RUT ${examen.pacienteRut}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, BordeClinico.copy(alpha = 0.55f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    EncabezadoSeccion(
                        icono = Icons.Filled.RemoveRedEye,
                        titulo = "Información del examen",
                        color = VerdeOfta
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = DivisorSuave)
                    Spacer(modifier = Modifier.height(6.dp))
                    FilaDato(
                        icono = Icons.Filled.CalendarMonth,
                        etiqueta = "Fecha",
                        valor = "${Fechas.larga(examen.fecha)} · ${examen.hora}"
                    )
                    FilaDato(
                        icono = Icons.Filled.LocationOn,
                        etiqueta = "Sucursal",
                        valor = examen.sucursal
                    )
                    FilaDato(
                        icono = Icons.Filled.Person,
                        etiqueta = "Profesional",
                        valor = examen.profesional
                    )
                    FilaDato(
                        icono = Icons.Filled.RemoveRedEye,
                        etiqueta = "Ojo evaluado",
                        valor = examen.ojoEvaluado
                    )
                    FilaDato(
                        icono = Icons.Filled.AccountCircle,
                        etiqueta = "ID del examen",
                        valor = examen.id
                    )
                }
            }
        }

        if (examen.observaciones.isNotBlank()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = androidx.compose.foundation.BorderStroke(1.dp, BordeClinico.copy(alpha = 0.55f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        EncabezadoSeccion(
                            icono = Icons.Filled.Warning,
                            titulo = "Observaciones",
                            color = DegradadoAmanecer.first()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(DegradadoAmanecer.first().copy(alpha = 0.07f), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = examen.observaciones,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, BordeClinico.copy(alpha = 0.55f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    EncabezadoSeccion(
                        icono = Icons.Filled.AttachFile,
                        titulo = "Documentos adjuntos",
                        color = AzulIris,
                        subtitulo = if (uiState.documentos.isEmpty()) "Sin archivos" else "${uiState.documentos.size} archivos"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (uiState.documentos.isEmpty()) {
                        Text(
                            text = "Sin documentos adjuntos.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextoSecundario
                        )
                    } else {
                        uiState.documentos.forEach { documento ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .background(Color(0xFFF8FBFD), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .background(AzulIris.copy(alpha = 0.10f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Description,
                                        contentDescription = null,
                                        tint = AzulIris,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 8.dp)
                                ) {
                                    Text(
                                        text = documento.nombreOriginal,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = Archivos.formatearTamano(documento.tamanoBytes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextoSecundario
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        documentoRepository.abrir(
                                            documento.rutaInterna,
                                            documento.mimeType
                                        ).onFailure {
                                            onMensaje(it.message ?: "No se pudo abrir el archivo.")
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = "Abrir ${documento.nombreOriginal}",
                                        tint = VerdeOfta,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        documentoRepository.compartir(
                                            documento.rutaInterna,
                                            documento.mimeType,
                                            documento.nombreOriginal
                                        ).onFailure {
                                            onMensaje(it.message ?: "No se pudo compartir el archivo.")
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Share,
                                        contentDescription = "Compartir documento",
                                        tint = AzulIris,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                if (
                                    usuario.rol.puedeEliminarDocumentos() &&
                                    examen.estado != EstadoExamen.ENTREGADO
                                ) {
                                    IconButton(onClick = { documentoParaEliminar = documento }) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = "Eliminar documento",
                                            tint = ErrorFormulario,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, BordeClinico.copy(alpha = 0.55f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    EncabezadoSeccion(
                        icono = Icons.Filled.Description,
                        titulo = "Informe del examen",
                        color = DegradadoMenta.first()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { generarInforme(false) },
                            enabled = !generandoPdf,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Description,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = VerdeOfta
                            )
                            Text(text = "Ver PDF", modifier = Modifier.padding(start = 6.dp))
                        }
                        OutlinedButton(
                            onClick = { generarInforme(true) },
                            enabled = !generandoPdf,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = AzulIris
                            )
                            Text(text = "Compartir PDF", modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                    Text(
                        text = "El informe resume los datos del examen y se puede compartir con el paciente.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }

        if (puedeEditar || puedeValidar || puedeObservar || puedeEntregar) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = androidx.compose.foundation.BorderStroke(1.dp, BordeClinico.copy(alpha = 0.55f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        EncabezadoSeccion(
                            icono = Icons.Filled.CheckCircle,
                            titulo = "Acciones clínicas",
                            color = DegradadoIris.last()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        if (puedeEditar) {
                            OutlinedButton(
                                onClick = { onEditar(examen.id) },
                                enabled = !uiState.procesando,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = VerdeOfta
                                )
                                Text(text = "Editar examen", modifier = Modifier.padding(start = 8.dp))
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                        if (puedeValidar) {
                            BotonGradiente(
                                texto = "Validar examen",
                                onClick = {
                                    if (uiState.documentos.isEmpty()) {
                                        onMensaje("Adjunta un documento antes de validar.")
                                    } else {
                                        onCambiarEstado(EstadoExamen.VALIDADO, "")
                                    }
                                },
                                icono = Icons.Filled.CheckCircle,
                                habilitado = !uiState.procesando,
                                colores = DegradadoMenta
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                        if (puedeEntregar) {
                            BotonGradiente(
                                texto = "Marcar como entregado",
                                onClick = {
                                    if (uiState.documentos.isEmpty()) {
                                        onMensaje("El examen necesita un documento antes de entregarse.")
                                    } else {
                                        onCambiarEstado(EstadoExamen.ENTREGADO, "")
                                    }
                                },
                                icono = Icons.Filled.Send,
                                habilitado = !uiState.procesando,
                                colores = DegradadoIris
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                        if (puedeObservar) {
                            OutlinedButton(
                                onClick = {
                                    observacion = examen.observaciones
                                    dialogoObservacion = true
                                },
                                enabled = !uiState.procesando,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = DegradadoCoral.first(),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Marcar como observado",
                                    modifier = Modifier.padding(start = 8.dp),
                                    color = DegradadoCoral.first()
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Los datos son ficticios. Esta aplicación no emite diagnósticos ni reemplaza una evaluación clínica.",
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario
            )
        }
    }
}

@Composable
private fun FilaDato(
    icono: androidx.compose.ui.graphics.vector.ImageVector,
    etiqueta: String,
    valor: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(VerdeOfta.copy(alpha = 0.09f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icono,
                contentDescription = null,
                tint = VerdeOfta,
                modifier = Modifier.size(15.dp)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.bodySmall,
            color = TextoSecundario,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = valor,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1.4f)
        )
    }
}
