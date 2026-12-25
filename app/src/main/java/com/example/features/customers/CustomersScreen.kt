package com.example.features.customers

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.database.CustomerDebtEntity
import com.example.core.database.CustomerEntity
import com.example.core.localization.AppStrings
import com.example.core.localization.ArenaFormatters
import com.example.core.model.PaymentMethod
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.CyberArenaDataState

private enum class CustomersTab { ALL, DEBTORS, LEDGER }

@Composable
fun CustomersScreen(
    strings: AppStrings,
    currency: String,
    data: CyberArenaDataState,
    initialFilterDebtors: Boolean = false,
    onBack: () -> Unit,
    onSaveCustomer: (Long?, String, String, String) -> Unit,
    onAddDebt: (Long, Double, String) -> Unit,
    onPayDebt: (Long, Double, PaymentMethod, String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var activeTab by remember(initialFilterDebtors) {
        mutableStateOf(if (initialFilterDebtors) CustomersTab.DEBTORS else CustomersTab.ALL)
    }
    var editing by remember { mutableStateOf<CustomerEntity?>(null) }
    var showCustomerDialog by remember { mutableStateOf(false) }
    var debtTarget by remember { mutableStateOf<CustomerEntity?>(null) }
    var payTarget by remember { mutableStateOf<CustomerEntity?>(null) }

    val totalOutstandingDebt = remember(data.customers) {
        data.customers.sumOf { it.debtBalanceDzd.coerceAtLeast(0.0) }
    }
    val debtorsCount = remember(data.customers) {
        data.customers.count { it.debtBalanceDzd > 0.01 }
    }

    val filteredCustomers = remember(data.customers, search, activeTab) {
        data.customers
            .filter { c ->
                val matchesTab = if (activeTab == CustomersTab.DEBTORS) c.debtBalanceDzd > 0.01 else true
                val matchesQuery = search.isBlank() ||
                    c.fullName.contains(search, true) ||
                    c.phone.contains(search, true) ||
                    c.customerCode.contains(search, true)
                matchesTab && matchesQuery
            }
            .sortedByDescending { if (activeTab == CustomersTab.DEBTORS) it.debtBalanceDzd else 0.0 }
    }

    val filteredDebts = remember(data.customerDebts, search) {
        data.customerDebts.filter { d ->
            search.isBlank() ||
                d.customerNameSnapshot.contains(search, true) ||
                d.note.contains(search, true)
        }
    }

    Scaffold(
        containerColor = BgPrimary,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editing = null; showCustomerDialog = true },
                containerColor = AccentViolet,
                contentColor = TextPrimary,
                modifier = Modifier.testTag("add_customer_fab")
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = strings.addCustomer)
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding).background(BgPrimary)) {
            SubScreenHeader(
                title = if (activeTab == CustomersTab.ALL) strings.customers else "${strings.customers} · ${strings.debts}",
                onBack = onBack,
                subtitle = "${ArenaFormatters.formatNumber(data.customers.size)} ${strings.customers}"
            )
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                // Executive Total Debts Summary Card
                ArenaCard(
                    onClick = { activeTab = if (activeTab == CustomersTab.DEBTORS) CustomersTab.ALL else CustomersTab.DEBTORS },
                    borderColor = if (totalOutstandingDebt > 0.0) StatusDanger.copy(alpha = 0.55f) else StatusSuccess.copy(alpha = 0.35f),
                    containerColor = if (totalOutstandingDebt > 0.0) StatusDanger.copy(alpha = 0.08f) else CardSurface,
                    modifier = Modifier.testTag("debt_summary_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(
                                        (if (totalOutstandingDebt > 0.0) StatusDanger else StatusSuccess).copy(alpha = 0.16f),
                                        RoundedCornerShape(12.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.AccountBalanceWallet,
                                    contentDescription = strings.totalDebts,
                                    tint = if (totalOutstandingDebt > 0.0) StatusDanger else StatusSuccess
                                )
                            }
                            Column {
                                Text(strings.totalDebts, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                Text(
                                    ArenaFormatters.formatDzd(totalOutstandingDebt, currency),
                                    style = MonoTextStyle.copy(
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (totalOutstandingDebt > 0.0) StatusDanger else StatusSuccess
                                    )
                                )
                            }
                        }
                        StatusPill(
                            text = "${ArenaFormatters.formatNumber(debtorsCount)} ${strings.debtorsCount}",
                            color = if (debtorsCount > 0) StatusWarning else StatusSuccess,
                            dot = debtorsCount > 0
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Filter Tabs: All / With Debt / Debt Ledger
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = activeTab == CustomersTab.ALL,
                        onClick = { activeTab = CustomersTab.ALL },
                        label = { Text(strings.all, maxLines = 1) },
                        modifier = Modifier.weight(1f).testTag("customers_tab_all")
                    )
                    FilterChip(
                        selected = activeTab == CustomersTab.DEBTORS,
                        onClick = { activeTab = CustomersTab.DEBTORS },
                        label = { Text("${strings.debtorsTab} (${ArenaFormatters.formatNumber(debtorsCount)})", maxLines = 1, fontSize = 12.sp) },
                        modifier = Modifier.weight(1.25f).testTag("customers_tab_debtors")
                    )
                    FilterChip(
                        selected = activeTab == CustomersTab.LEDGER,
                        onClick = { activeTab = CustomersTab.LEDGER },
                        label = { Text(strings.debtHistoryTab, maxLines = 1, fontSize = 12.sp) },
                        modifier = Modifier.weight(1.15f).testTag("customers_tab_ledger")
                    )
                }

                Spacer(Modifier.height(8.dp))
                ArenaTextField(search, { search = it }, strings.search, leadingIcon = Icons.Default.Search)
                Spacer(Modifier.height(10.dp))

                if (activeTab == CustomersTab.LEDGER) {
                    if (filteredDebts.isEmpty()) {
                        EmptyStateView(Icons.Default.ReceiptLong, strings.noData)
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 88.dp)
                        ) {
                            items(filteredDebts, key = { it.id }) { entry ->
                                DebtLedgerRow(entry = entry, strings = strings, currency = currency)
                            }
                        }
                    }
                } else {
                    if (filteredCustomers.isEmpty()) {
                        EmptyStateView(Icons.Default.People, strings.noData)
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 88.dp)
                        ) {
                            items(filteredCustomers, key = { it.id }) { c ->
                                val hasDebt = c.debtBalanceDzd > 0.01
                                ArenaCard(
                                    onClick = { editing = c; showCustomerDialog = true },
                                    borderColor = if (hasDebt) StatusDanger.copy(alpha = 0.45f) else BorderSubtle
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(c.fullName, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                                            Text(
                                                "${ArenaFormatters.ltr(c.customerCode)} · ${if (c.phone.isBlank()) "-" else ArenaFormatters.ltr(c.phone)}",
                                                style = MonoTextStyle.copy(fontSize = 11.sp, color = TextSecondary)
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            StatusPill("${ArenaFormatters.formatNumber(c.loyaltyPoints)} pts", AccentCyanBright, dot = false)
                                            if (hasDebt) {
                                                StatusPill(
                                                    ArenaFormatters.formatDzd(c.debtBalanceDzd, currency),
                                                    StatusDanger,
                                                    dot = true
                                                )
                                            } else {
                                                StatusPill(strings.noDebt, StatusSuccess, dot = false)
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(
                                            "${strings.totalSpent}: ${ArenaFormatters.formatDzd(c.totalSpendingDzd, currency)}",
                                            style = MonoTextStyle.copy(fontSize = 12.sp, color = StatusSuccess)
                                        )
                                        Text(
                                            "${strings.totalSessionsLabel}: ${ArenaFormatters.formatNumber(c.totalSessions)}",
                                            style = MonoTextStyle.copy(fontSize = 12.sp, color = TextSecondary)
                                        )
                                    }
                                    if (c.notes.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(c.notes, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { debtTarget = c },
                                            modifier = Modifier.weight(1f).height(48.dp).testTag("add_debt_btn_${c.id}"),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.7f))
                                        ) {
                                            Icon(Icons.Default.AddCircleOutline, contentDescription = null, tint = StatusWarning, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(strings.addDebt, color = StatusWarning, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                        }
                                        Button(
                                            onClick = { payTarget = c },
                                            enabled = hasDebt,
                                            modifier = Modifier.weight(1f).height(48.dp).testTag("pay_debt_btn_${c.id}"),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = StatusSuccess,
                                                disabledContainerColor = BgSecondary
                                            )
                                        ) {
                                            Icon(Icons.Default.Payments, contentDescription = null, tint = if (hasDebt) BgPrimary else TextMuted, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                strings.payDebt,
                                                color = if (hasDebt) BgPrimary else TextMuted,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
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
        }
    }

    // Add / Edit Customer Dialog
    if (showCustomerDialog) {
        var name by remember { mutableStateOf(editing?.fullName ?: "") }
        var phone by remember { mutableStateOf(editing?.phone ?: "") }
        var notes by remember { mutableStateOf(editing?.notes ?: "") }
        AlertDialog(
            onDismissRequest = { showCustomerDialog = false },
            containerColor = CardSurface,
            title = { Text(if (editing == null) strings.addCustomer else strings.edit, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ArenaTextField(name, { name = it }, strings.fullName)
                    ArenaTextField(phone, { phone = it }, strings.phone)
                    ArenaTextField(notes, { notes = it }, strings.notes)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onSaveCustomer(editing?.id, name, phone, notes)
                            showCustomerDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentViolet)
                ) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showCustomerDialog = false }) { Text(strings.cancel, color = TextSecondary) }
            }
        )
    }

    // Add Debt Dialog
    debtTarget?.let { customer ->
        var amountText by remember { mutableStateOf("") }
        var reasonText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { debtTarget = null },
            containerColor = CardSurface,
            icon = { Icon(Icons.Default.MoneyOff, contentDescription = null, tint = StatusWarning) },
            title = { Text("${strings.addDebt} · ${customer.fullName}", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "${strings.debtBalance}: ${ArenaFormatters.formatDzd(customer.debtBalanceDzd, currency)}",
                        style = MonoTextStyle.copy(fontSize = 13.sp, color = TextSecondary)
                    )
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                        label = { Text(currency) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("debt_amount_input"),
                        textStyle = MonoTextStyle.copy(color = TextPrimary, fontSize = 16.sp)
                    )
                    ArenaTextField(reasonText, { reasonText = it }, strings.debtReason, modifier = Modifier.testTag("debt_reason_input"))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: 0.0
                        if (amt > 0.0) {
                            onAddDebt(customer.id, amt, reasonText)
                            debtTarget = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusWarning),
                    modifier = Modifier.testTag("confirm_add_debt_btn")
                ) { Text(strings.confirm, color = BgPrimary, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { debtTarget = null }) { Text(strings.cancel, color = TextSecondary) }
            }
        )
    }

    // Pay Debt Dialog
    payTarget?.let { customer ->
        var amountText by remember { mutableStateOf(customer.debtBalanceDzd.toInt().toString()) }
        var noteText by remember { mutableStateOf("") }
        var method by remember { mutableStateOf(PaymentMethod.CASH) }
        AlertDialog(
            onDismissRequest = { payTarget = null },
            containerColor = CardSurface,
            icon = { Icon(Icons.Default.Payments, contentDescription = null, tint = StatusSuccess) },
            title = { Text("${strings.payDebt} · ${customer.fullName}", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${strings.debtBalance}: ${ArenaFormatters.formatDzd(customer.debtBalanceDzd, currency)}",
                            style = MonoTextStyle.copy(fontSize = 13.sp, color = StatusDanger, fontWeight = FontWeight.Bold)
                        )
                        TextButton(onClick = { amountText = customer.debtBalanceDzd.toInt().toString() }) {
                            Text(strings.payFull, color = StatusSuccess, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                        label = { Text(currency) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("pay_debt_amount_input"),
                        textStyle = MonoTextStyle.copy(color = TextPrimary, fontSize = 16.sp)
                    )
                    StatusPill(text = strings.paymentCash, color = StatusSuccess, dot = true)
                    ArenaTextField(noteText, { noteText = it }, strings.notes)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: 0.0
                        if (amt > 0.0) {
                            onPayDebt(customer.id, amt, method, noteText)
                            payTarget = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess),
                    modifier = Modifier.testTag("confirm_pay_debt_btn")
                ) { Text(strings.confirm, color = BgPrimary, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { payTarget = null }) { Text(strings.cancel, color = TextSecondary) }
            }
        )
    }
}

@Composable
private fun DebtLedgerRow(entry: CustomerDebtEntity, strings: AppStrings, currency: String) {
    val isDebt = entry.entryType == "DEBT"
    val color = if (isDebt) StatusDanger else StatusSuccess
    ArenaCard(borderColor = color.copy(alpha = 0.25f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(color.copy(alpha = 0.14f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (isDebt) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(entry.customerNameSnapshot, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                    val subtitle = buildString {
                        if (entry.note.isNotBlank()) append(entry.note)
                        if (!isDebt && entry.paymentMethod.isNotBlank()) {
                            if (isNotEmpty()) append(" · ")
                            append(strings.paymentMethodLabel(entry.paymentMethod))
                        }
                    }
                    if (subtitle.isNotBlank()) {
                        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1)
                    }
                    Text(
                        ArenaFormatters.formatDateTime24(entry.createdAt, strings.language),
                        style = MonoTextStyle.copy(fontSize = 10.sp, color = TextMuted)
                    )
                }
            }
            Text(
                ArenaFormatters.formatSignedDzd(if (isDebt) entry.amountDzd else -entry.amountDzd, currency),
                style = MonoTextStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = color)
            )
        }
    }
}
