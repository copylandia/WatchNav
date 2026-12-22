package com.watchnav.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme

private val mint = Color(0xFF65F0CE)

@Composable
fun NavigationPreview(nav: NavigationData?) {
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
        .background(Brush.horizontalGradient(listOf(Color(0xFF102B3A), Color(0xFF174A50))))) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            fun point(x: Float, y: Float) = Offset(w * x, h * y)
            val road = Color(0xFF75A6A5).copy(alpha = .22f)
            val roads = listOf(
                .58f to .77f, .70f to .86f, .83f to .97f, .96f to 1.10f
            )
            roads.forEach { (start, end) ->
                drawLine(road, point(start, 0f), point(end, 1f), strokeWidth = 2.dp.toPx())
            }
            listOf(.18f, .45f, .72f).forEach { y ->
                drawLine(road, point(.55f, y + .20f), point(1f, y), strokeWidth = 3.dp.toPx())
            }
            val route = Path().apply {
                moveTo(w * .98f, h * 1.04f)
                lineTo(w * .84f, h * .63f)
                quadraticTo(w * .81f, h * .52f, w * .77f, h * .56f)
                lineTo(w * .72f, h * .58f)
                lineTo(w * .65f, h * .22f)
                lineTo(w * .69f, -h * .05f)
            }
            drawPath(route, mint.copy(alpha = .18f), style = Stroke(width = 13.dp.toPx(), cap = StrokeCap.Round))
            drawPath(route, mint, style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round))
            val center = point(.84f, .63f)
            drawCircle(Color(0xFF123D43), 17.dp.toPx(), center)
            drawCircle(mint, 12.dp.toPx(), center)
            val arrow = Path().apply {
                moveTo(center.x, center.y - 8.dp.toPx())
                lineTo(center.x + 6.dp.toPx(), center.y + 6.dp.toPx())
                lineTo(center.x, center.y + 3.dp.toPx())
                lineTo(center.x - 6.dp.toPx(), center.y + 6.dp.toPx())
                close()
            }
            drawPath(arrow, Color(0xFF10323B))
            drawRect(Brush.horizontalGradient(listOf(Color(0xFF102B3A), Color(0xFF102B3A).copy(alpha = .88f),
                Color.Transparent), endX = w * .78f))
        }
        Column(Modifier.fillMaxWidth().heightIn(min = 205.dp).padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween) {
            Row(Modifier.clip(RoundedCornerShape(50)).background(Color(0xFF24514F))
                .padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).background(mint, RoundedCornerShape(50)))
                Spacer(Modifier.width(7.dp))
                Text(if (nav == null) "NAVIGATION READY" else "LIVE NAVIGATION",
                    color = mint, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
            Column(Modifier.fillMaxWidth(.70f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(nav?.instruction ?: "Ready for your route", color = Color.White,
                    style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(nav?.detail?.ifBlank { "Google Maps navigation is active" }
                    ?: "Start navigation in Google Maps to see your next turn.",
                    color = Color(0xFFBBD5D5), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
fun WatchGlyph(kind: String, description: String? = null, color: Color = MaterialTheme.colorScheme.onSurface) {
    val semantics = if (description == null) Modifier else Modifier.semantics { contentDescription = description }
    Canvas(semantics.size(24.dp)) {
        val scale = size.width / 24f
        withTransform({ scale(scale, scale, Offset.Zero) }) {
            val stroke = Stroke(width = 1.8f, cap = StrokeCap.Round)
            fun line(x: Float, y: Float, a: Float, b: Float) = drawLine(color, Offset(x,y), Offset(a,b), 1.8f, cap = StrokeCap.Round)
            when (kind) {
                "maps" -> {
                    drawCircle(color, 7f, Offset(12f,10f), style = stroke)
                    drawCircle(color, 2f, Offset(12f,10f), style = stroke)
                    line(7f,15f,12f,21f); line(12f,21f,17f,15f)
                }
                "watch" -> {
                    val p = Path().apply {
                        moveTo(8f,6f); lineTo(9f,3f); lineTo(15f,3f); lineTo(16f,6f)
                        moveTo(8f,18f); lineTo(9f,21f); lineTo(15f,21f); lineTo(16f,18f)
                    }
                    drawPath(p, color, style = stroke)
                    drawRoundRect(color, Offset(6f,6f), androidx.compose.ui.geometry.Size(12f,12f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f), style = stroke)
                    line(12f,9f,12f,12f); line(12f,12f,15f,13f)
                }
                "updates" -> {
                    line(12f,3f,12f,15f); line(7f,10f,12f,15f); line(12f,15f,17f,10f)
                    line(5f,18f,5f,21f); line(5f,21f,19f,21f); line(19f,21f,19f,18f)
                }
                "settings" -> {
                    drawCircle(color, 6f, Offset(12f, 12f), style = stroke)
                    drawCircle(color, 2.2f, Offset(12f, 12f), style = stroke)
                    line(12f, 3f, 12f, 5f); line(12f, 19f, 12f, 21f)
                    line(3f, 12f, 5f, 12f); line(19f, 12f, 21f, 12f)
                    line(5.5f, 5.5f, 7.5f, 7.5f); line(16.5f, 16.5f, 18.5f, 18.5f)
                    line(18.5f, 5.5f, 16.5f, 7.5f); line(7.5f, 16.5f, 5.5f, 18.5f)
                }
                "appearance" -> {
                    drawCircle(color, 6.5f, Offset(12f,12f), style = stroke)
                    val half = Path().apply {
                        moveTo(12f,5.5f); cubicTo(3.3f,5.5f,3.3f,18.5f,12f,18.5f); close()
                    }
                    drawPath(half, color)
                }
                "bell" -> {
                    val p = Path().apply {
                        moveTo(5f,17f); lineTo(7f,14f); lineTo(7f,10f)
                        cubicTo(7f,3f,17f,3f,17f,10f); lineTo(17f,14f); lineTo(19f,17f); close()
                    }
                    drawPath(p, color, style = stroke)
                    line(10f,20f,14f,20f)
                }
                "bluetooth" -> {
                    line(7f,7f,17f,16f); line(17f,16f,12f,21f)
                    line(12f,21f,12f,3f); line(12f,3f,17f,8f); line(17f,8f,7f,17f)
                }
            }
        }
    }
}
