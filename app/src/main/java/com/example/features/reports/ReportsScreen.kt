package com.example.features.reports

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.localization.AppStrings
import com.example.core.localization.ArenaFormatters
import com.example.core.model.DeviceType
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.CyberArenaDataState
import java.util.Calendar

private enum class ReportRange(val daysCount: Int) {
    WEEK(7),
    TWO_WEEKS(14),
    MONTH(30)
}

@Composable
fun ReportsScreen(
    strings: AppStrings,
    currency: String,
    data: CyberArenaDataState,
    nowMs: Long,
    onBack: () -> Unit,
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit
) {
    var selectedRange by remember { mutableStateOf(ReportRange.WEEK) }

    val startOfToday = remember(nowMs / 60_000L) {
        Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val dayMs = 24L * 3_600_000L
    val rangeStart = startOfToday - (selectedRange.daysCount - 1) * dayMs

    val validTransactions = remember(data.transactions, rangeStart) {
        data.transactions.filter { it.status != "CANCELLED" && it.createdAt >= rangeStart }
    }
    val rangeExpenses = remember(data.expenses, rangeStart) {
        data.expenses.filter { it.createdAt >= rangeStart }
    }
    val rangeSessions = remember(data.sessions, rangeStart) {
        data.sessions.filter { it.startedAtMs >= rangeStart }
    }

    val dailyMetrics = remember(validTransactions, rangeExpenses, rangeSessions, startOfToday, selectedRange, strings.language) {
        (selectedRange.daysCount - 1 downTo 0).map { offset ->
            val dStart = startOfToday - offset * dayMs
            val dEnd = dStart + dayMs
            val dayTxs = validTransactions.filter { it.createdAt in dStart until dEnd }
            val dayExp = rangeExpenses.filter { it.createdAt in dStart until dEnd }
            val daySes = rangeSessions.filter { it.startedAtMs in dStart until dEnd }
            InteractiveDayMetric(
                dayKey = dStart,
                shortLabel = ArenaFormatters.formatDayMonth(dStart),
                fullDateLabel = ArenaFormatters.formatDateLocal(dStart, strings.language),
                revenue = dayTxs.sumOf { it.totalDzd },
                expenses = dayExp.sumOf { it.amountDzd },
                sessionsCount = daySes.size,
                salesCount = dayTxs.count { it.transactionType == "POS_SALE" }
            )
        }
    }

    // Default to today (last bar) or highest revenue day in range when switching range
    var selectedDayIndex by remember(selectedRange, dailyMetrics.size) {
        val bestIdx = dailyMetrics.indices.maxByOrNull { dailyMetrics[it].revenue } ?: (dailyMetrics.size - 1)
        mutableStateOf(if (dailyMetrics.getOrNull(bestIdx)?.revenue ?: 0.0 > 0.0) bestIdx else (dailyMetrics.size - 1).coerceAtLeast(0))
    }
    val safeSelectedIdx = selectedDayIndex.coerceIn(0, (dailyMetrics.size - 1).coerceAtLeast(0))
    val selectedDay = dailyMetrics.getOrNull(safeSelectedIdx)

    val totalRev = remember(validTransactions) { validTransactions.sumOf { it.totalDzd } }
    val sessionRev = remember(validTransactions) { validTransactions.filter { it.transactionType == "SESSION_PAYMENT" }.sumOf { it.totalDzd } }
    val posRev = remember(validTransactions) { validTransactions.filter { it.transactionType == "POS_SALE" }.sumOf { it.totalDzd } }
    val totalExp = remember(rangeExpenses) { rangeExpenses.sumOf { it.amountDzd } }
    val netProfit = totalRev - totalExp
    val profitMargin = if (totalRev > 0.0) (netProfit / totalRev) * 100.0 else 0.0
    val avgTicket = if (validTransactions.isNotEmpty()) totalRev / validTransactions.size else 0.0

    val cashRev = remember(validTransactions) { validTransactions.filter { it.paymentMethod == "CASH" }.sumOf { it.totalDzd } }
    val debtRev = remember(validTransactions) { validTransactions.filter { it.paymentMethod == "DEBT" }.sumOf { it.totalDzd } }

    val deviceBreakdown = remember(rangeSessions, data.devices, validTransactions) {
        val devMap = data.devices.associateBy { it.id }
        val revBySessionId = validTransactions.filter { it.sessionId != null }.groupBy { it.sessionId!! }
            .mapValues { (_, txs) -> txs.sumOf { it.totalDzd } }
        rangeSessions.groupBy { it.deviceId }.mapNotNull { (devId, list) ->
            val dev = devMap[devId] ?: return@mapNotNull null
            val rev = list.sumOf { s -> revBySessionId[s.id] ?: s.billedAmountDzd.takeIf { it > 0 } ?: s.prepaidAmountDzd }
            Triple(dev, list.size, rev)
        }.sortedByDescending { it.third }.take(6)
    }
    val maxDevRev = (deviceBreakdown.maxOfOrNull { it.third } ?: 1.0).coerceAtLeast(1.0)

    Column(modifier = Modifier.fillMaxSize().background(BgPrimary)) {
        SubScreenHeader(
            title = strings.reports,
            onBack = onBack,
            subtitle = "${ArenaFormatters.formatNumber(validTransactions.size)} ${strings.transactionsTab}"
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 36.dp)
        ) {
            // Range selector + Export quick actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ReportRange.entries.forEach { range ->
                        val label = when (range) {
                            ReportRange.WEEK -> strings.days7
                            ReportRange.TWO_WEEKS -> strings.days14
                            ReportRange.MONTH -> strings.days30
                        }
                        val selected = selectedRange == range
                        FilterChip(
                            selected = selected,
                            onClick = { selectedRange = range },
                            label = { Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                            modifier = Modifier.weight(1f).testTag("report_range_${range.daysCount}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AccentViolet,
                                selectedLabelColor = TextPrimary,
                                containerColor = CardSurface,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = BorderSubtle,
                                selectedBorderColor = AccentVioletBright
                            )
                        )
                    }
                }
            }

            // Executive Hero Profit Summary Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CardSurface,
                    border = BorderStroke(
                        1.dp,
                        Brush.horizontalGradient(listOf(AccentViolet.copy(alpha = 0.7f), AccentCyan.copy(alpha = 0.5f)))
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(AccentViolet.copy(alpha = 0.16f), CardSurface, CardSurface)
                                )
                            )
                            .padding(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(strings.netProfit, style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = ArenaFormatters.formatSignedDzd(netProfit, currency),
                                        style = MonoTextStyle.copy(
                                            fontSize = 26.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (netProfit >= 0) StatusSuccess else StatusDanger
                                        )
                                    )
                                }
                                StatusPill(
                                    text = "${strings.profitMargin} ${ArenaFormatters.formatPercent(profitMargin)}",
                                    color = if (profitMargin >= 0) AccentCyanBright else StatusDanger
                                )
                            }

                            HorizontalDivider(color = BorderSubtle.copy(alpha = 0.6f))

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                MiniMetricColumn(strings.todayRevenue, ArenaFormatters.formatDzd(totalRev, currency), AccentCyanBright, Modifier.weight(1f))
                                MiniMetricColumn(strings.todayExpenses, ArenaFormatters.formatDzd(totalExp, currency), StatusDanger, Modifier.weight(1f))
                                MiniMetricColumn(strings.avgTicket, ArenaFormatters.formatDzd(avgTicket, currency), TextPrimary, Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Interactive Daily Revenue vs Expenses Bar Chart
            item {
                ArenaCard(borderColor = AccentViolet.copy(alpha = 0.35f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.dailyOverview, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                            Text(strings.tapBarHint, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            LegendDot(AccentCyanBright, strings.todayRevenue)
                            LegendDot(StatusDanger, strings.todayExpenses)
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    InteractiveDailyBarChart(
                        days = dailyMetrics,
                        selectedIndex = safeSelectedIdx,
                        onSelectIndex = { selectedDayIndex = it }
                    )

                    Spacer(Modifier.height(14.dp))

                    // Animated Inspector Card for the tapped day bar
                    AnimatedContent(
                        targetState = selectedDay,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "selected_day_details"
                    ) { day ->
                        if (day != null) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = BgSecondary,
                                border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth().testTag("selected_day_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Default.CalendarToday, contentDescription = null, tint = AccentCyanBright, modifier = Modifier.size(16.dp))
                                            Text(
                                                "${strings.selectedDayDetails} · ${day.fullDateLabel}",
                                                style = MonoTextStyle.copy(fontSize = 13.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
                                            )
                                        }
                                        StatusPill(
                                            text = ArenaFormatters.formatSignedDzd(day.profit, currency),
                                            color = if (day.profit >= 0) StatusSuccess else StatusDanger
                                        )
                                    }

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        DayStatPill(
                                            label = strings.todayRevenue,
                                            value = ArenaFormatters.formatDzd(day.revenue, currency),
                                            color = AccentCyanBright,
                                            modifier = Modifier.weight(1f)
                                        )
                                        DayStatPill(
                                            label = strings.todayExpenses,
                                            value = ArenaFormatters.formatDzd(day.expenses, currency),
                                            color = StatusDanger,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        DayStatPill(
                                            label = strings.sessionsCountLabel,
                                            value = ArenaFormatters.formatNumber(day.sessionsCount),
                                            color = AccentVioletBright,
                                            modifier = Modifier.weight(1f)
                                        )
                                        DayStatPill(
                                            label = strings.salesCountLabel,
                                            value = ArenaFormatters.formatNumber(day.salesCount),
                                            color = StatusSuccess,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Revenue Mix Donut Card
            item {
                ArenaCard {
                    Text(strings.revenueMix, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    val safeTotal = totalRev.coerceAtLeast(1.0)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        DonutMixChart(
                            slices = listOf(
                                DonutSlice(strings.sessionsTitle, sessionRev, AccentVioletBright),
                                DonutSlice(strings.cashierTitle, posRev, AccentCyanBright)
                            ),
                            centerTop = ArenaFormatters.formatCompact(totalRev),
                            centerBottom = currency
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MixLegendRow(
                                label = strings.sessionsTitle,
                                amount = ArenaFormatters.formatDzd(sessionRev, currency),
                                percent = ArenaFormatters.formatPercent((sessionRev / safeTotal) * 100.0),
                                color = AccentVioletBright
                            )
                            MixLegendRow(
                                label = strings.cashierTitle,
                                amount = ArenaFormatters.formatDzd(posRev, currency),
                                percent = ArenaFormatters.formatPercent((posRev / safeTotal) * 100.0),
                                color = AccentCyanBright
                            )
                        }
                    }
                }
            }

            // Payment Methods Breakdown
            item {
                ArenaCard {
                    Text(strings.paymentMethodsTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    val safeTotal = totalRev.coerceAtLeast(1.0).toFloat()
                    HorizontalUtilizationBar(
                        label = strings.paymentCash,
                        valueText = ArenaFormatters.formatDzd(cashRev, currency),
                        fraction = (cashRev / safeTotal).toFloat(),
                        accent = StatusSuccess,
                        subLabel = ArenaFormatters.formatPercent((cashRev / safeTotal) * 100.0)
                    )
                    Spacer(Modifier.height(10.dp))
                    HorizontalUtilizationBar(
                        label = strings.paymentDebt,
                        valueText = ArenaFormatters.formatDzd(debtRev, currency),
                        fraction = (debtRev / safeTotal).toFloat(),
                        accent = StatusWarning,
                        subLabel = ArenaFormatters.formatPercent((debtRev / safeTotal) * 100.0)
                    )
                }
            }

            // Device Revenue Breakdown (PC / PS / Billiard)
            item {
                ArenaCard {
                    Text(strings.deviceRevenueTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    if (deviceBreakdown.isEmpty()) {
                        Text(strings.noData, color = TextSecondary)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            deviceBreakdown.forEach { (dev, count, rev) ->
                                val barColor = when (dev.type) {
                                    DeviceType.BILLIARD.name -> StatusSuccess
                                    DeviceType.PC.name -> AccentCyanBright
                                    else -> AccentVioletBright
                                }
                                HorizontalUtilizationBar(
                                    label = "${dev.code} · ${strings.deviceTypeLabel(dev.type)}",
                                    valueText = ArenaFormatters.formatDzd(rev, currency),
                                    fraction = (rev / maxDevRev).toFloat(),
                                    accent = barColor,
                                    subLabel = "${ArenaFormatters.formatNumber(count)} ${strings.sessionsCountLabel}"
                                )
                            }
                        }
                    }
                }
            }

            // Staff Performance
            item {
                ArenaCard {
                    Text(strings.employeePerformance, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    val maxEmp = (data.users.maxOfOrNull { u -> validTransactions.filter { it.userId == u.id }.sumOf { it.totalDzd } } ?: 1.0).coerceAtLeast(1.0)
                    if (data.users.isEmpty()) {
                        Text(strings.noData, color = TextSecondary)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            data.users.forEach { u ->
                                val sum = validTransactions.filter { it.userId == u.id }.sumOf { it.totalDzd }
                                val sesCount = rangeSessions.count { it.startedByUserId == u.id }
                                HorizontalUtilizationBar(
                                    label = u.fullName,
                                    valueText = ArenaFormatters.formatDzd(sum, currency),
                                    fraction = (sum / maxEmp).toFloat(),
                                    accent = StatusSuccess,
                                    subLabel = "${ArenaFormatters.formatNumber(sesCount)} ${strings.sessionsCountLabel}"
                                )
                            }
                        }
                    }
                }
            }

            // Export Actions
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onExportPdf,
                        modifier = Modifier.weight(1f).height(50.dp).testTag("export_pdf_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentViolet)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.exportPdf)
                    }
                    OutlinedButton(
                        onClick = onExportCsv,
                        modifier = Modifier.weight(1f).height(50.dp).testTag("export_csv_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AccentCyan)
                    ) {
                        Icon(Icons.Default.TableChart, null, tint = AccentCyanBright, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.exportCsv, color = AccentCyanBright)
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniMetricColumn(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1)
        Text(value, style = MonoTextStyle.copy(fontSize = 12.sp, color = color, fontWeight = FontWeight.Bold), maxLines = 1)
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
    }
}

@Composable
private fun DayStatPill(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
            Spacer(Modifier.height(2.dp))
            Text(value, style = MonoTextStyle.copy(fontSize = 13.sp, color = color, fontWeight = FontWeight.Bold), maxLines = 1)
        }
    }
}

@Composable
private fun MixLegendRow(label: String, amount: String, percent: String, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(color))
            Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary, modifier = Modifier.weight(1f), maxLines = 1)
            Text(percent, style = MonoTextStyle.copy(fontSize = 11.sp, color = color, fontWeight = FontWeight.Bold))
        }
        Text(amount, style = MonoTextStyle.copy(fontSize = 13.sp, color = TextPrimary, fontWeight = FontWeight.Bold))
    }
}

