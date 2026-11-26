package com.equipo7.oftaapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.equipo7.oftaapp.model.EstadoExamen
import com.equipo7.oftaapp.ui.theme.EstadoEntregado
import com.equipo7.oftaapp.ui.theme.EstadoObservado
import com.equipo7.oftaapp.ui.theme.EstadoPendiente
import com.equipo7.oftaapp.ui.theme.EstadoValidado

@Composable
fun EtiquetaEstado(estado: EstadoExamen, modifier: Modifier = Modifier) {
    val color = colorEstado(estado)
    Row(
        modifier = modifier
            .background(color.copy(alpha = 0.12f), RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = estado.etiqueta,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

fun colorEstado(estado: EstadoExamen): Color = when (estado) {
    EstadoExamen.PENDIENTE -> EstadoPendiente
    EstadoExamen.VALIDADO -> EstadoValidado
    EstadoExamen.OBSERVADO -> EstadoObservado
    EstadoExamen.ENTREGADO -> EstadoEntregado
}
