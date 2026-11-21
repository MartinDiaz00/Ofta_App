package com.equipo7.oftaapp.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.equipo7.oftaapp.model.ExamenOftalmologico
import com.equipo7.oftaapp.ui.theme.TarjetaBlanca
import com.equipo7.oftaapp.ui.theme.TextoSecundario
import com.equipo7.oftaapp.ui.theme.VerdeOfta

@Composable
fun ExamenCard(
    examen: ExamenOftalmologico,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val modificador = if (onClick != null) {
        modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClickLabel = "Ver detalle") { onClick() }
            .semantics(mergeDescendants = true) {
                contentDescription = "Examen ${examen.tipoExamen} de ${examen.pacienteNombre}, " +
                    "${examen.estado.name.lowercase()}, ${examen.fechaVisible}"
            }
    } else {
        modifier.fillMaxWidth()
    }

    Card(
        modifier = modificador,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = TarjetaBlanca),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = examen.tipoExamen,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${examen.pacienteNombre} · ${examen.pacienteRut}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextoSecundario
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${examen.fechaHoraVisible} · ${examen.sucursal}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EtiquetaEstado(estado = examen.estado)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = examen.profesional,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextoSecundario
                    )
                    if (examen.tieneDocumento) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Filled.AttachFile,
                            contentDescription = "Tiene documento adjunto",
                            tint = VerdeOfta,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            Icon(
                imageVector = Icons.Filled.KeyboardArrowRight,
                contentDescription = "Ver detalle",
                tint = VerdeOfta,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}
