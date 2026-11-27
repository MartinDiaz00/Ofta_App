package com.equipo7.oftaapp.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.equipo7.oftaapp.ui.theme.AzulIris
import com.equipo7.oftaapp.ui.theme.CelesteOfta
import com.equipo7.oftaapp.ui.theme.DegradadoIris
import com.equipo7.oftaapp.ui.theme.DegradadoPrincipal
import com.equipo7.oftaapp.ui.theme.TextoSecundario
import com.equipo7.oftaapp.ui.theme.TextoSobreVerde
import com.equipo7.oftaapp.ui.theme.VerdeOfta
import com.equipo7.oftaapp.ui.theme.VioletaOfta

/**
 * Fondo ambiental de toda la app: degradado clínico muy suave con halos de color
 * (aqua, iris y violeta) que evocan la luz de una lámpara de oftalmoscopio.
 */
@Composable
fun FondoApp(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawRect(
            brush = Brush.verticalGradient(
                listOf(
                    Color(0xFFEAF5FB),
                    Color(0xFFF4F8FC),
                    Color(0xFFF8F4FE)
                )
            )
        )
        val lado = size.minDimension
        drawCircle(
            color = CelesteOfta.copy(alpha = 0.10f),
            radius = lado * 0.60f,
            center = Offset(size.width * 0.98f, size.height * 0.02f)
        )
        drawCircle(
            color = AzulIris.copy(alpha = 0.07f),
            radius = lado * 0.50f,
            center = Offset(size.width * 0.05f, size.height * 0.32f)
        )
        drawCircle(
            color = VioletaOfta.copy(alpha = 0.06f),
            radius = lado * 0.45f,
            center = Offset(size.width * 0.85f, size.height * 0.78f)
        )
    }
}

/** Pequeño encabezado de sección con icono en color, usado en todas las pantallas. */
@Composable
fun EncabezadoSeccion(
    icono: ImageVector,
    titulo: String,
    modifier: Modifier = Modifier,
    color: Color = VerdeOfta,
    subtitulo: String? = null
) {
    Row(
        modifier = modifier.fillMaxWidth().semantics { heading() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(
                    Brush.linearGradient(
                        listOf(color.copy(alpha = 0.20f), color.copy(alpha = 0.08f))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icono,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (subtitulo != null) {
                Text(
                    text = subtitulo,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario
                )
            }
        }
    }
}

/** Avatar circular con iniciales y degradado. */
@Composable
fun AvatarIniciales(
    nombre: String,
    modifier: Modifier = Modifier,
    tamano: Dp = 58.dp,
    colores: List<Color> = DegradadoIris
) {
    Box(
        modifier = modifier
            .size(tamano)
            .clip(CircleShape)
            .background(Brush.linearGradient(colores)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = inicialesDe(nombre),
            fontWeight = FontWeight.Bold,
            color = Color.White,
            fontSize = (tamano.value * 0.33f).sp
        )
    }
}

/** Píldora de texto con color suave. */
@Composable
fun Pildora(
    texto: String,
    modifier: Modifier = Modifier,
    color: Color = VerdeOfta,
    icono: ImageVector? = null
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.13f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (icono != null) {
            Icon(
                imageVector = icono,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(13.dp)
            )
        }
        Text(
            text = texto,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    }
}

/**
 * Botón principal con degradado. Mantiene el comportamiento de un [Button]
 * normal (enabled, click, accesibilidad) y solo cambia la pintura.
 */
@Composable
fun BotonGradiente(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null,
    habilitado: Boolean = true,
    cargando: Boolean = false,
    textoCargando: String = "Guardando…",
    colores: List<Color> = DegradadoPrincipal
) {
    val brush = if (habilitado) {
        Brush.horizontalGradient(colores)
    } else {
        Brush.horizontalGradient(listOf(Color(0xFFB9C7D4), Color(0xFFCBD7E1)))
    }
    Button(
        onClick = onClick,
        enabled = habilitado && !cargando,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(brush),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = TextoSobreVerde,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = Color.White
        ),
        contentPadding = PaddingValues(horizontal = 20.dp)
    ) {
        if (cargando) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = Color.White
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(text = textoCargando, fontWeight = FontWeight.Bold)
        } else {
            if (icono != null) {
                Icon(
                    imageVector = icono,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = texto,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/** Tarjeta de vidrio usada en el login. */
@Composable
fun TarjetaVidrio(
    modifier: Modifier = Modifier,
    contenido: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .background(Color.White.copy(alpha = 0.93f))
            .padding(1.dp)
            .clip(RoundedCornerShape(27.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.98f),
                        Color(0xFFF4FAFF).copy(alpha = 0.97f)
                    )
                )
            )
    ) {
        contenido()
    }
}

/** Encabezado decorativo tipo "hero" con degradado y ojo abstracto. */
@Composable
fun HeroDegradado(
    modifier: Modifier = Modifier,
    colores: List<Color> = DegradadoPrincipal,
    contenido: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(colores))
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.10f),
                radius = size.minDimension * 0.55f,
                center = Offset(size.width * 0.95f, size.height * 0.05f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.07f),
                radius = size.minDimension * 0.32f,
                center = Offset(size.width * 0.10f, size.height * 1.05f)
            )
        }
        contenido()
    }
}

/** Cabecera grande de bienvenida para pantallas principales. */
@Composable
fun CabeceraBienvenida(
    saludo: String,
    nombre: String,
    detalle: String,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null
) {
    HeroDegradado(modifier = modifier, colores = DegradadoPrincipal) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = saludo,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.82f)
                )
                Text(
                    text = nombre,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = detalle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.82f),
                    textAlign = TextAlign.Start
                )
            }
            if (icono != null) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icono,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }
    }
}

internal fun inicialesDe(nombre: String): String {
    val partes = nombre.trim().split(" ").filter { it.isNotBlank() }
    if (partes.isEmpty()) return "OA"
    val primera = partes.first().firstOrNull()?.uppercaseChar() ?: 'O'
    val segunda = partes.getOrNull(1)?.firstOrNull()?.uppercaseChar()
    return if (segunda != null) "$primera$segunda" else primera.toString()
}
