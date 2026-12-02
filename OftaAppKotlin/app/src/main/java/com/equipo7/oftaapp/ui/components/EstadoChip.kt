package com.equipo7.oftaapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.equipo7.oftaapp.model.EstadoExamen
import com.equipo7.oftaapp.model.EstadoSincronizacion
import com.equipo7.oftaapp.ui.theme.EstadoEntregado
import com.equipo7.oftaapp.ui.theme.EstadoObservado
import com.equipo7.oftaapp.ui.theme.EstadoPendiente
import com.equipo7.oftaapp.ui.theme.EstadoValidado

@Composable
fun EtiquetaEstado(estado: EstadoExamen, modifier: Modifier = Modifier) {
    val icono = when (estado) {
        EstadoExamen.PENDIENTE -> Icons.Filled.Schedule
        EstadoExamen.VALIDADO -> Icons.Filled.CheckCircle
        EstadoExamen.OBSERVADO -> Icons.Filled.Warning
        EstadoExamen.ENTREGADO -> Icons.AutoMirrored.Filled.Send
    }
    EtiquetaConIcono(
        texto = estado.etiqueta,
        descripcion = "Estado del examen: ${estado.etiqueta}",
        icono = icono,
        color = colorEstado(estado),
        modifier = modifier
    )
}

@Composable
fun EtiquetaSincronizacion(estado: EstadoSincronizacion, modifier: Modifier = Modifier) {
    val icono = when (estado) {
        EstadoSincronizacion.PENDIENTE -> Icons.Filled.CloudSync
        EstadoSincronizacion.SINCRONIZADO -> Icons.Filled.CloudDone
        EstadoSincronizacion.ERROR -> Icons.Filled.CloudOff
    }
    val color = when (estado) {
        EstadoSincronizacion.PENDIENTE -> MaterialTheme.colorScheme.tertiary
        EstadoSincronizacion.SINCRONIZADO -> MaterialTheme.colorScheme.primary
        EstadoSincronizacion.ERROR -> MaterialTheme.colorScheme.error
    }
    EtiquetaConIcono(
        texto = estado.etiqueta,
        descripcion = "Sincronización con Google Drive: ${estado.etiqueta}",
        icono = icono,
        color = color,
        modifier = modifier
    )
}

@Composable
private fun EtiquetaConIcono(
    texto: String,
    descripcion: String,
    icono: ImageVector,
    color: Color,
    modifier: Modifier
) {
    Row(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(50))
            .border(1.dp, color, RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 4.dp)
            .semantics(mergeDescendants = true) { contentDescription = descripcion },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icono,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = texto,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
fun colorEstado(estado: EstadoExamen): Color = when (estado) {
    EstadoExamen.PENDIENTE -> EstadoPendiente
    EstadoExamen.VALIDADO -> EstadoValidado
    EstadoExamen.OBSERVADO -> EstadoObservado
    EstadoExamen.ENTREGADO -> EstadoEntregado
}
