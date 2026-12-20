package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import kotlin.math.max

data class BarDatum(
    val label: String,
    val value: Double
)

@Composable
fun BarMetricChart(
    data: List<BarDatum>,
    modifier: Modifier = Modifier,
    barStartColor: Color = AccentViolet,
    barEndColor: Color = AccentCyan
) {
    val maxVal = max(1.0, data.maxOfOrNull { it.value } ?: 1.0)
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
        ) {
            val count = data.size.coerceAtLeast(1)
            val gap = 10.dp.toPx()
            val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(6f)
            val topPad = 12f
            val chartH = size.height - topPad - 4f

            // Subtle horizontal guide lines
            for (i in 0..3) {
                val y = topPad + (chartH / 3f) * i
                drawLine(
                    color = BorderSubtle.copy(alpha = 0.5f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f
                )
            }

            data.forEachIndexed { idx, item ->
                val ratio = (item.value / maxVal).toFloat().coerceIn(0f, 1f)
                val h = (ratio * chartH).coerceAtLeast(if (item.value > 0) 6f else 2f)
                val x = idx * (barWidth + gap)
                val y = topPad + (chartH - h)
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(barEndColor, barStartColor),
                        startY = y,
                        endY = y + h
                    ),
                    topLeft = Offset(x, y),
                    size = Size(barWidth, h),
                    cornerRadius = CornerRadius(8f, 8f)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            data.forEach { item ->
                Text(
                    text = item.label,
                    style = MonoTextStyle.copy(fontSize = 10.sp, color = TextSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }
        }
    }
}

@Composable
fun HourlyLineChart(
    hourlyCounts: List<Int>,
    modifier: Modifier = Modifier
) {
    val maxVal = max(1, hourlyCounts.maxOrNull() ?: 1).toFloat()
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
        ) {
            if (hourlyCounts.isEmpty()) return@Canvas
            val n = hourlyCounts.size
            val stepX = if (n > 1) size.width / (n - 1) else size.width
            val topPad = 12f
            val h = size.height - topPad - 8f

            val linePath = Path()
            val fillPath = Path()
            hourlyCounts.forEachIndexed { i, count ->
                val x = i * stepX
                val y = topPad + h - (count / maxVal) * h
                if (i == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, size.height)
                    fillPath.lineTo(x, y)
                } else {
                    linePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }
            fillPath.lineTo((n - 1) * stepX, size.height)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(AccentCyan.copy(alpha = 0.28f), Color.Transparent)
                )
            )
            drawPath(
                path = linePath,
                color = AccentCyanBright,
                style = Stroke(width = 3.5f)
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf("00h", "06h", "12h", "18h", "23h").forEach { lbl ->
                Text(lbl, style = MonoTextStyle.copy(fontSize = 10.sp, color = TextMuted))
            }
        }
    }
}

@Composable
fun HorizontalUtilizationBar(
    label: String,
    valueText: String,
    fraction: Float,
    accent: Color = AccentVioletBright
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = valueText,
                style = MonoTextStyle.copy(fontSize = 12.sp, color = accent)
            )
        }
        Canvas(modifier = Modifier.fillMaxWidth().height(8.dp)) {
            drawRoundRect(
                color = BgSecondary,
                size = size,
                cornerRadius = CornerRadius(6f, 6f)
            )
            val fillW = (size.width * fraction.coerceIn(0f, 1f)).coerceAtLeast(if (fraction > 0f) 6f else 0f)
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(AccentViolet, accent)),
                size = Size(fillW, size.height),
                cornerRadius = CornerRadius(6f, 6f)
            )
        }
    }
}
