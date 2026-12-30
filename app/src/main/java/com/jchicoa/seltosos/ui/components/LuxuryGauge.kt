package com.jchicoa.seltosos.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jchicoa.seltosos.ui.theme.CarbonBorder
import com.jchicoa.seltosos.ui.theme.CarbonElevated
import com.jchicoa.seltosos.ui.theme.JetBrainsMonoFontFamily
import com.jchicoa.seltosos.ui.theme.SlateLabel
import com.jchicoa.seltosos.ui.theme.TelemetryWhite
import kotlin.math.cos
import kotlin.math.sin

/**
 * Manómetro de lujo SeltosOs Pro: bisel metálico, fondo radial oscuro,
 * marcas de precisión, aguja luminosa y lectura digital central.
 */
@Composable
fun LuxuryGauge(
    value: Float,
    maxValue: Float,
    label: String,
    unit: String,
    accent: Color,
    modifier: Modifier = Modifier,
    valueText: String = value.toInt().toString()
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(150.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension / 2f - 6f

            // Fondo radial oscuro
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF1A212C), Color(0xFF05070A)),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )
            // Bisel metálico
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFE8EDF4), Color(0xFF5B6472), Color(0xFFC7CEDA)
                    )
                ),
                radius = radius,
                center = center,
                style = Stroke(width = 5f)
            )
            // Arco de valor con degradado acento
            val fraction = (value / maxValue).coerceIn(0f, 1f)
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(accent, Color(0xFFB537F2), accent),
                    center = center
                ),
                startAngle = 135f,
                sweepAngle = 270f * fraction,
                useCenter = false,
                topLeft = Offset(center.x - radius + 12f, center.y - radius + 12f),
                size = Size((radius - 12f) * 2, (radius - 12f) * 2),
                style = Stroke(width = 7f, cap = StrokeCap.Round)
            )
            // Marcas de precisión
            for (i in 0..20) {
                val angle = Math.toRadians(135.0 + i * 13.5)
                val major = i % 5 == 0
                val outer = radius - 16f
                val inner = outer - if (major) 14f else 8f
                drawLine(
                    color = if (major) TelemetryWhite else SlateLabel,
                    start = Offset(
                        center.x + (inner * cos(angle)).toFloat(),
                        center.y + (inner * sin(angle)).toFloat()
                    ),
                    end = Offset(
                        center.x + (outer * cos(angle)).toFloat(),
                        center.y + (outer * sin(angle)).toFloat()
                    ),
                    strokeWidth = if (major) 3f else 1.6f,
                    cap = StrokeCap.Round
                )
            }
            // Aguja luminosa
            val needleAngle = Math.toRadians(135.0 + 270.0 * fraction)
            drawLine(
                color = Color(0xFFFF3355),
                start = center,
                end = Offset(
                    center.x + ((radius - 26f) * cos(needleAngle)).toFloat(),
                    center.y + ((radius - 26f) * sin(needleAngle)).toFloat()
                ),
                strokeWidth = 4f,
                cap = StrokeCap.Round
            )
            drawCircle(Color(0xFFE8EDF4), radius = 7f, center = center)
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 44.dp)
        ) {
            Text(
                text = valueText,
                color = TelemetryWhite,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = JetBrainsMonoFontFamily
            )
            Text(text = unit, color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text(text = label, color = SlateLabel, fontSize = 9.sp)
        }
    }
}

/**
 * Overlay de estado del vehículo: marcha automática P/D, neumáticos
 * 35 PSI y estado de cierre (CERRADO/ABIERTO).
 */
@Composable
fun VehicleStatusOverlay(
    speedKmh: Int,
    doorsLocked: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val gear = if (speedKmh > 0) "D" else "P"
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        OverlayPill("Marcha", gear, accent, Modifier.weight(1f))
        OverlayPill("Neumáticos", "35 PSI", accent, Modifier.weight(1.4f))
        OverlayPill(
            "Seguros",
            if (doorsLocked) "CERRADO" else "ABIERTO",
            if (doorsLocked) accent else Color(0xFFFF3355),
            Modifier.weight(1.4f)
        )
    }
}

@Composable
private fun OverlayPill(label: String, value: String, accent: Color, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(CarbonElevated)
            .border(1.dp, CarbonBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = value, color = accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text(text = label, color = SlateLabel, fontSize = 9.sp)
    }
}
