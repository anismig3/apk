package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.localization.ArenaFormatters
import com.example.ui.theme.*
import kotlin.math.max

data class BarDatum(
    val label: String,
    val value: Double
)

data class InteractiveDayMetric(
    val dayKey: Long,
    val shortLabel: String,
    val fullDateLabel: String,
    val revenue: Double,
    val expenses: Double,
    val sessionsCount: Int,
    val salesCount: Int
) {
    val profit: Double get() = revenue - expenses
}

data class DonutSlice(
    val label: String,
    val value: Double,
    val color: Color
)

@Composable
fun BarMetricChart(
    data: List<BarDatum>,
    modifier: Modifier = Modifier,
    barStartColor: Color = AccentViolet,
    barEndColor: Color = AccentCyan
) {
    val maxVal = max(1.0, data.maxOfOrNull { it.value } ?: 1.0)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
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
}

/**
 * Interactive animated daily bar chart for Reports:
 * - Tapping any day column highlights it with a luminous halo and dims unselected bars.
 * - Chronological axis is always LTR so numbers/dates never mirror in Arabic RTL.
 * - Shows grouped Revenue (Crimson -> Gold) and Expense (Amber/Slate) bars with floating peak dot.
 */
@Composable
fun InteractiveDailyBarChart(
    days: List<InteractiveDayMetric>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val maxVal = max(1.0, days.maxOfOrNull { max(it.revenue, it.expenses) } ?: 1.0)
    val needsScroll = days.size > 8
    val scrollState = rememberScrollState()

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(modifier = modifier.fillMaxWidth()) {
            val rowModifier = if (needsScroll) {
                Modifier.horizontalScroll(scrollState).padding(bottom = 4.dp)
            } else {
                Modifier.fillMaxWidth()
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = rowModifier.height(210.dp),
                    horizontalArrangement = if (needsScroll) Arrangement.spacedBy(8.dp) else Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    days.forEachIndexed { idx, day ->
                        val isSelected = idx == selectedIndex
                        val revTarget = (day.revenue / maxVal).toFloat().coerceIn(0f, 1f)
                        val expTarget = (day.expenses / maxVal).toFloat().coerceIn(0f, 1f)
                        val animRev by animateFloatAsState(
                            targetValue = revTarget,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
                            label = "rev_bar_$idx"
                        )
                        val animExp by animateFloatAsState(
                            targetValue = expTarget,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
                            label = "exp_bar_$idx"
                        )
                        val alpha = if (isSelected) 1f else 0.42f
                        val itemWidthModifier = if (needsScroll) Modifier.width(44.dp) else Modifier.weight(1f)

                        Column(
                            modifier = itemWidthModifier
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) AccentViolet.copy(alpha = 0.14f) else Color.Transparent
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { onSelectIndex(idx) }
                                .padding(horizontal = 3.dp, vertical = 6.dp)
                                .testTag("report_bar_$idx"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            // Top mini value label only on selected bar or compact peaks
                            Text(
                                text = if (isSelected || (day.revenue > 0 && !needsScroll)) ArenaFormatters.formatCompact(day.revenue) else "",
                                style = MonoTextStyle.copy(
                                    fontSize = if (isSelected) 10.sp else 9.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) AccentCyanBright else TextMuted
                                ),
                                maxLines = 1
                            )
                            Spacer(Modifier.height(4.dp))

                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            ) {
                                val chartH = size.height
                                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                                drawLine(
                                    color = BorderSubtle.copy(alpha = 0.35f),
                                    start = Offset(0f, chartH * 0.5f),
                                    end = Offset(size.width, chartH * 0.5f),
                                    strokeWidth = 1f,
                                    pathEffect = dashEffect
                                )
                                drawLine(
                                    color = BorderSubtle.copy(alpha = 0.55f),
                                    start = Offset(0f, chartH - 1f),
                                    end = Offset(size.width, chartH - 1f),
                                    strokeWidth = 1.5f
                                )

                                val gap = 3.dp.toPx()
                                val barW = ((size.width - gap * 3f) / 2f).coerceIn(5.dp.toPx(), 16.dp.toPx())
                                val groupW = barW * 2f + gap
                                val startX = (size.width - groupW) / 2f

                                val revH = (animRev * (chartH - 12f)).coerceAtLeast(if (day.revenue > 0) 6f else 2f)
                                val revY = chartH - revH
                                val expH = (animExp * (chartH - 12f)).coerceAtLeast(if (day.expenses > 0) 6f else 2f)
                                val expY = chartH - expH

                                // Selection glow halo behind active revenue bar
                                if (isSelected) {
                                    drawRoundRect(
                                        color = AccentViolet.copy(alpha = 0.28f),
                                        topLeft = Offset(startX - 3f, revY - 3f),
                                        size = Size(barW + 6f, revH + 3f),
                                        cornerRadius = CornerRadius(10f, 10f)
                                    )
                                }

                                // Revenue bar
                                drawRoundRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            AccentCyanBright.copy(alpha = alpha),
                                            AccentViolet.copy(alpha = alpha)
                                        ),
                                        startY = revY,
                                        endY = chartH
                                    ),
                                    topLeft = Offset(startX, revY),
                                    size = Size(barW, revH),
                                    cornerRadius = CornerRadius(7f, 7f)
                                )

                                // Expense bar
                                drawRoundRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            StatusDanger.copy(alpha = alpha * 0.9f),
                                            StatusWarning.copy(alpha = alpha * 0.7f)
                                        ),
                                        startY = expY,
                                        endY = chartH
                                    ),
                                    topLeft = Offset(startX + barW + gap, expY),
                                    size = Size(barW, expH),
                                    cornerRadius = CornerRadius(7f, 7f)
                                )

                                // Crisp dot above selected column
                                if (isSelected) {
                                    drawCircle(
                                        color = AccentCyanBright,
                                        radius = 4f,
                                        center = Offset(startX + barW / 2f, (revY - 7f).coerceAtLeast(4f))
                                    )
                                }
                            }

                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSelected) AccentViolet else Color.Transparent)
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = day.shortLabel,
                                    style = MonoTextStyle.copy(
                                        fontSize = 10.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) TextPrimary else TextSecondary
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DonutMixChart(
    slices: List<DonutSlice>,
    centerTop: String,
    centerBottom: String,
    modifier: Modifier = Modifier
) {
    val total = max(0.0, slices.sumOf { it.value })
    Box(
        modifier = modifier.size(148.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            val strokeW = 16.dp.toPx()
            val stroke = Stroke(width = strokeW, cap = StrokeCap.Round)
            if (total <= 0.0) {
                drawArc(
                    color = BgSecondary,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = stroke
                )
            } else {
                var startAngle = -90f
                val activeSlices = slices.filter { it.value > 0.0 }
                val gapDeg = if (activeSlices.size > 1) 6f else 0f
                activeSlices.forEach { s ->
                    val sweep = ((s.value / total) * 360.0).toFloat()
                    val adjustedSweep = (sweep - gapDeg).coerceAtLeast(2f)
                    drawArc(
                        color = s.color,
                        startAngle = startAngle + gapDeg / 2f,
                        sweepAngle = adjustedSweep,
                        useCenter = false,
                        style = stroke
                    )
                    startAngle += sweep
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerTop,
                style = MonoTextStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary),
                maxLines = 1
            )
            Text(
                text = centerBottom,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
fun HourlyLineChart(
    hourlyCounts: List<Int>,
    modifier: Modifier = Modifier
) {
    val maxVal = max(1, hourlyCounts.maxOrNull() ?: 1).toFloat()
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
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
}

@Composable
fun HorizontalUtilizationBar(
    label: String,
    valueText: String,
    fraction: Float,
    accent: Color = AccentVioletBright,
    subLabel: String? = null
) {
    val animatedFraction by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow),
        label = "util_bar"
    )
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subLabel.isNullOrBlank()) {
                    Text(
                        text = subLabel,
                        style = MonoTextStyle.copy(fontSize = 10.sp, color = TextMuted),
                        maxLines = 1
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = valueText,
                style = MonoTextStyle.copy(fontSize = 12.sp, color = accent)
            )
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Canvas(modifier = Modifier.fillMaxWidth().height(8.dp)) {
                drawRoundRect(
                    color = BgSecondary,
                    size = size,
                    cornerRadius = CornerRadius(6f, 6f)
                )
                val fillW = (size.width * animatedFraction).coerceAtLeast(if (fraction > 0f) 6f else 0f)
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(AccentViolet, accent)),
                    size = Size(fillW, size.height),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
        }
    }
}

