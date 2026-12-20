package com.example.features.finance

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.localization.AppStrings
import com.example.core.localization.ArenaFormatters
import com.example.core.model.CashMovementType
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.CyberArenaDataState
import java.util.Calendar

@Composable
fun FinanceScreen(
    strings: AppStrings,
    currency: String,
    data: CyberArenaDataState,
    nowMs: Long,
    onBack: () -> Unit,
    onAddExpense: (String, String, Double) -> Unit,
    onOpenRegister: (Double, String) -> Unit,
    onCloseRegister: (Double, String) -> Unit,
    onCashMovement: (CashMovementType, Double, String) -> Unit
) {
    var period by remember { mutableStateOf(0) } // 0=Today,1=Week,2=Month,3=All
    var showExpenseDialog by remember { mutableStateOf(false) }
    var showRegisterDialog by remember { mutableStateOf(false) }
    var cashMoveDialog by remember { mutableStateOf<CashMovementType?>(null) }

    val openRegister = remember(data.cashRegisters) { data.cashRegisters.firstOrNull { it.status == "OPEN" } }
    val expectedCash = remember(openRegister, data.cashMovements) {
        if (openRegister == null) 0.0
        else data.cashMovements.filter { it.registerId == openRegister.id }.sumOf { it.amountDzd }
    }

    val cutoffMs = remember(period, nowMs / 60_000L) {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        when (period) {
            0 -> cal.timeInMillis
            1 -> cal.timeInMillis - 6 * 24 * 3_600_000L
            2 -> cal.timeInMillis - 29 * 24 * 3_600_000L
            else -> 0L
        }
    }

    val periodRevenue = remember(data.transactions, cutoffMs) { data.transactions.filter { it.createdAt >= cutoffMs }.sumOf { it.totalDzd } }
    val periodExpenses = remember(data.expenses, cutoffMs) { data.expenses.filter { it.createdAt >= cutoffMs }.sumOf { it.amountDzd } }

    Column(modifier = Modifier.fillMaxSize().background(BgPrimary)) {
        SubScreenHeader(strings.finance, onBack, subtitle = strings.cashRegister)
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // Cash register status card
            item {
                ArenaCard(borderColor = if (openRegister != null) StatusSuccess.copy(alpha = 0.5f) else StatusWarning.copy(alpha = 0.5f)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(strings.cashRegister, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                if (openRegister != null) "${strings.expectedBalance}: ${ArenaFormatters.formatDzd(expectedCash, currency)}"
                                else strings.registerClosed,
                                style = MonoTextStyle.copy(fontSize = 15.sp, color = AccentCyanBright)
                            )
                        }
                        StatusPill(
                            if (openRegister != null) strings.registerOpen else strings.registerClosed,
                            if (openRegister != null) StatusSuccess else StatusWarning
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { showRegisterDialog = true },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = if (openRegister != null) StatusWarning else StatusSuccess)
                        ) {
                            Text(if (openRegister != null) strings.closeRegister else strings.openRegister, color = BgPrimary, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { showExpenseDialog = true },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) { Text(strings.addExpense, color = StatusDanger) }
                    }
                    if (openRegister != null) {
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item { OutlinedButton(onClick = { cashMoveDialog = CashMovementType.DEPOSIT }, modifier = Modifier.height(48.dp)) { Text(strings.deposit, color = StatusSuccess, fontSize = 12.sp) } }
                            item { OutlinedButton(onClick = { cashMoveDialog = CashMovementType.WITHDRAWAL }, modifier = Modifier.height(48.dp)) { Text(strings.withdrawal, color = StatusWarning, fontSize = 12.sp) } }
                            item { OutlinedButton(onClick = { cashMoveDialog = CashMovementType.REFUND }, modifier = Modifier.height(48.dp)) { Text(strings.refund, color = StatusDanger, fontSize = 12.sp) } }
                        }
                    }
                }
            }

            // Period filter chips
            item {
                val labels = listOf(strings.periodToday, strings.periodWeek, strings.periodMonth, strings.periodAll)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(labels.indices.toList()) { i ->
                        FilterChip(selected = period == i, onClick = { period = i }, label = { Text(labels[i]) })
                    }
                }
            }

            // KPIs
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiTile(strings.todayRevenue, ArenaFormatters.formatDzd(periodRevenue, currency), Icons.Default.TrendingUp, StatusSuccess, Modifier.weight(1f))
                    KpiTile(strings.todayExpenses, ArenaFormatters.formatDzd(periodExpenses, currency), Icons.Default.MoneyOff, StatusWarning, Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                KpiTile(strings.netProfit, ArenaFormatters.formatDzd(periodRevenue - periodExpenses, currency), Icons.Default.AccountBalanceWallet, AccentCyanBright, Modifier.fillMaxWidth())
            }

            item { Text(strings.recentActivity, style = MaterialTheme.typography.titleMedium, color = TextPrimary) }
            items(data.cashMovements.take(25), key = { it.id }) { m ->
                val isIn = m.amountDzd >= 0
                ArenaCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${m.movementType} · ${m.description}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(ArenaFormatters.formatDateTime24(m.createdAt, strings.language), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Text(
                            "${if (isIn) "+" else ""}${ArenaFormatters.formatDzd(m.amountDzd, currency)}",
                            style = MonoTextStyle.copy(fontSize = 13.sp, color = if (isIn) StatusSuccess else StatusDanger)
                        )
                    }
                }
            }
        }
    }

    if (showExpenseDialog) {
        var category by remember { mutableStateOf("Utilities") }
        var desc by remember { mutableStateOf("") }
        var amount by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showExpenseDialog = false },
            containerColor = CardSurface,
            title = { Text(strings.addExpense, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ArenaTextField(category, { category = it }, "Category")
                    ArenaTextField(desc, { desc = it }, strings.notes)
                    ArenaTextField(amount, { amount = it.filter(Char::isDigit) }, currency)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    if (amt > 0) { onAddExpense(category, desc, amt); showExpenseDialog = false }
                }, colors = ButtonDefaults.buttonColors(containerColor = AccentViolet)) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showExpenseDialog = false }) { Text(strings.cancel, color = TextSecondary) } }
        )
    }

    if (showRegisterDialog) {
        var amt by remember { mutableStateOf(if (openRegister != null) expectedCash.toInt().toString() else "10000") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showRegisterDialog = false },
            containerColor = CardSurface,
            title = { Text(if (openRegister != null) strings.closeRegister else strings.openRegister, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (openRegister != null) {
                        Text("${strings.expectedBalance}: ${ArenaFormatters.formatDzd(expectedCash, currency)}", color = AccentCyanBright)
                    }
                    ArenaTextField(amt, { amt = it.filter(Char::isDigit) }, if (openRegister != null) strings.countedCash else strings.openingBalance)
                    ArenaTextField(notes, { notes = it }, strings.notes)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val v = amt.toDoubleOrNull() ?: 0.0
                    if (openRegister != null) onCloseRegister(v, notes) else onOpenRegister(v, notes)
                    showRegisterDialog = false
                }, colors = ButtonDefaults.buttonColors(containerColor = if (openRegister != null) StatusWarning else StatusSuccess)) {
                    Text(strings.confirm, color = BgPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { showRegisterDialog = false }) { Text(strings.cancel, color = TextSecondary) } }
        )
    }

    cashMoveDialog?.let { moveType ->
        var amt by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { cashMoveDialog = null },
            containerColor = CardSurface,
            title = { Text(moveType.name, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ArenaTextField(amt, { amt = it.filter(Char::isDigit) }, currency)
                    ArenaTextField(notes, { notes = it }, strings.notes)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val v = amt.toDoubleOrNull() ?: 0.0
                    if (v > 0) { onCashMovement(moveType, v, notes); cashMoveDialog = null }
                }, colors = ButtonDefaults.buttonColors(containerColor = AccentViolet)) { Text(strings.confirm) }
            },
            dismissButton = { TextButton(onClick = { cashMoveDialog = null }) { Text(strings.cancel, color = TextSecondary) } }
        )
    }
}
