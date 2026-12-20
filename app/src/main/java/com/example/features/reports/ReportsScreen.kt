package com.example.features.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.localization.AppStrings
import com.example.core.localization.ArenaFormatters
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.CyberArenaDataState

@Composable
fun ReportsScreen(
    strings: AppStrings,
    currency: String,
    data: CyberArenaDataState,
    onBack: () -> Unit,
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit
) {
    val totalRev = remember(data.transactions) { data.transactions.sumOf { it.totalDzd } }
    val sessionRev = remember(data.transactions) { data.transactions.filter { it.transactionType == "SESSION_PAYMENT" }.sumOf { it.totalDzd } }
    val posRev = remember(data.transactions) { data.transactions.filter { it.transactionType == "POS_SALE" }.sumOf { it.totalDzd } }
    val totalExp = remember(data.expenses) { data.expenses.sumOf { it.amountDzd } }

    val deviceUsage = remember(data.sessions, data.devices) {
        val devMap = data.devices.associateBy { it.id }
        data.sessions.groupingBy { it.deviceId }.eachCount()
            .entries.sortedByDescending { it.value }.take(6)
            .mapNotNull { (id, count) -> devMap[id]?.let { it.code to count } }
    }
    val maxUsage = (deviceUsage.maxOfOrNull { it.second } ?: 1).toFloat()

    Column(modifier = Modifier.fillMaxSize().background(BgPrimary)) {
        SubScreenHeader(strings.reports, onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onExportPdf,
                        modifier = Modifier.weight(1f).height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentViolet)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.exportPdf)
                    }
                    OutlinedButton(
                        onClick = onExportCsv,
                        modifier = Modifier.weight(1f).height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, AccentCyan)
                    ) {
                        Icon(Icons.Default.TableChart, null, tint = AccentCyanBright, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.exportCsv, color = AccentCyanBright)
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiTile(strings.todayRevenue, ArenaFormatters.formatDzd(totalRev, currency), Icons.Default.TrendingUp, StatusSuccess, Modifier.weight(1f))
                    KpiTile(strings.todayExpenses, ArenaFormatters.formatDzd(totalExp, currency), Icons.Default.MoneyOff, StatusWarning, Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                KpiTile(strings.netProfit, ArenaFormatters.formatDzd(totalRev - totalExp, currency), Icons.Default.AccountBalanceWallet, AccentCyanBright, Modifier.fillMaxWidth())
            }

            item {
                ArenaCard {
                    Text("Revenue Mix", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    val safeTotal = if (totalRev > 0) totalRev.toFloat() else 1f
                    HorizontalUtilizationBar(strings.sessionsTitle, ArenaFormatters.formatDzd(sessionRev, currency), (sessionRev / safeTotal).toFloat(), AccentVioletBright)
                    Spacer(Modifier.height(10.dp))
                    HorizontalUtilizationBar(strings.cashierTitle, ArenaFormatters.formatDzd(posRev, currency), (posRev / safeTotal).toFloat(), AccentCyanBright)
                }
            }

            item {
                ArenaCard {
                    Text(strings.topDevices, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    if (deviceUsage.isEmpty()) {
                        Text(strings.noData, color = TextSecondary)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            deviceUsage.forEach { (code, count) ->
                                HorizontalUtilizationBar(code, "$count sessions", count / maxUsage)
                            }
                        }
                    }
                }
            }

            item {
                ArenaCard {
                    Text(strings.employees, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    val maxEmp = (data.users.maxOfOrNull { u -> data.transactions.filter { it.userId == u.id }.sumOf { it.totalDzd } } ?: 1.0).coerceAtLeast(1.0)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        data.users.forEach { u ->
                            val sum = data.transactions.filter { it.userId == u.id }.sumOf { it.totalDzd }
                            HorizontalUtilizationBar(u.fullName, ArenaFormatters.formatDzd(sum, currency), (sum / maxEmp).toFloat(), StatusSuccess)
                        }
                    }
                }
            }
        }
    }
}
