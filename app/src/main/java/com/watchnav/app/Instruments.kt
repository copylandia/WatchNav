package com.watchnav.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

fun cardinalDirection(degrees: Int): String {
    val directions = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    return directions[((degrees + 22) / 45) % 8]
}

@Composable
fun Instruments(heading: Int?, compassAvailable: Boolean, nav: NavigationData?) {
    Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Live instruments", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                val primary = MaterialTheme.colorScheme.primary
                val muted = MaterialTheme.colorScheme.outline
                Canvas(Modifier.size(76.dp)) {
                    val center = Offset(size.width / 2, size.height / 2)
                    val radius = size.width / 2 - 3.dp.toPx()
                    drawCircle(muted, radius, center, style = Stroke(1.dp.toPx()))
                    rotate(-(heading ?: 0).toFloat(), center) {
                        for (i in 0 until 36) {
                            val angle = Math.toRadians((i * 10 - 90).toDouble())
                            val inner = radius * if (i % 9 == 0) .72f else .85f
                            fun at(r: Float) = Offset(center.x + cos(angle).toFloat() * r, center.y + sin(angle).toFloat() * r)
                            drawLine(if (i == 0) primary else muted, at(inner), at(radius), 1.5.dp.toPx(), cap = StrokeCap.Round)
                        }
                        val north = Path().apply {
                            moveTo(center.x, center.y - radius * .62f)
                            lineTo(center.x - radius * .21f, center.y + radius * .34f)
                            lineTo(center.x, center.y + radius * .13f)
                            lineTo(center.x + radius * .21f, center.y + radius * .34f)
                            close()
                        }
                        drawPath(north, primary)
                    }
                }
                Column {
                    Text(if (heading != null) "${cardinalDirection(heading)}  ·  $heading°" else "—°",
                        style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(if (!compassAvailable) "Compass sensor unavailable" else "Magnetic heading",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val primary = MaterialTheme.colorScheme.onPrimaryContainer
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(15.dp)).background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center) {
                    ManeuverArrow(nav?.maneuver ?: "unknown", primary)
                }
                Column(Modifier.weight(1f)) {
                    Text(when (nav?.maneuver) {
                        "left" -> "Turn left"
                        "right" -> "Turn right"
                        "uturn" -> "Make a U-turn"
                        "straight" -> "Continue straight"
                        else -> "Waiting for a maneuver"
                    }, style = MaterialTheme.typography.titleSmall)
                    val details = listOfNotNull(nav?.distance?.let { "Distance $it" }, nav?.eta?.let { "Arrival $it" })
                    if (details.isNotEmpty()) Text(details.joinToString("  ·  "),
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun ManeuverArrow(maneuver: String, color: Color) {
    Canvas(Modifier.size(28.dp)) {
        val s = size.width / 24f
        withTransform({ scale(s, s, Offset.Zero) }) {
            val p = Path()
            when (maneuver) {
                "left" -> { p.moveTo(17f,21f); p.lineTo(17f,11f); p.lineTo(5f,11f); p.moveTo(10f,5f); p.lineTo(4f,11f); p.lineTo(10f,17f) }
                "right" -> { p.moveTo(7f,21f); p.lineTo(7f,11f); p.lineTo(19f,11f); p.moveTo(14f,5f); p.lineTo(20f,11f); p.lineTo(14f,17f) }
                "uturn" -> {
                    p.moveTo(5f,21f); p.lineTo(5f,9f); p.cubicTo(5f,1f,19f,1f,19f,9f)
                    p.lineTo(19f,18f); p.moveTo(14f,14f); p.lineTo(19f,19f); p.lineTo(23f,14f)
                }
                else -> { p.moveTo(12f,21f); p.lineTo(12f,4f); p.moveTo(6f,10f); p.lineTo(12f,4f); p.lineTo(18f,10f) }
            }
            drawPath(p, color, style = Stroke(2.2f, cap = StrokeCap.Round))
        }
    }
}
