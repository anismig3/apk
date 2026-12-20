package com.example.features.customers

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.database.CustomerEntity
import com.example.core.localization.AppStrings
import com.example.core.localization.ArenaFormatters
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.CyberArenaDataState

@Composable
fun CustomersScreen(
    strings: AppStrings,
    currency: String,
    data: CyberArenaDataState,
    onBack: () -> Unit,
    onSaveCustomer: (Long?, String, String, String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<CustomerEntity?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    val filtered = remember(data.customers, search) {
        data.customers.filter {
            search.isBlank() ||
                it.fullName.contains(search, true) ||
                it.phone.contains(search, true) ||
                it.customerCode.contains(search, true)
        }
    }

    Scaffold(
        containerColor = BgPrimary,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editing = null; showDialog = true },
                containerColor = AccentViolet,
                contentColor = TextPrimary
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = strings.addCustomer)
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding).background(BgPrimary)) {
            SubScreenHeader(strings.customers, onBack, subtitle = "${data.customers.size} ${strings.customers}")
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                ArenaTextField(search, { search = it }, strings.search, leadingIcon = Icons.Default.Search)
                Spacer(Modifier.height(10.dp))
                if (filtered.isEmpty()) {
                    EmptyStateView(Icons.Default.People, strings.noData)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 88.dp)) {
                        items(filtered, key = { it.id }) { c ->
                            ArenaCard(onClick = { editing = c; showDialog = true }) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(c.fullName, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                                        Text("${c.customerCode} · ${c.phone.ifBlank { "-" }}", style = MonoTextStyle.copy(fontSize = 11.sp, color = TextSecondary))
                                    }
                                    StatusPill("${c.loyaltyPoints} pts", AccentCyanBright, dot = false)
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${strings.totalSpent}: ${ArenaFormatters.formatDzd(c.totalSpendingDzd, currency)}", style = MonoTextStyle.copy(fontSize = 12.sp, color = StatusSuccess))
                                    Text("${strings.totalSessionsLabel}: ${c.totalSessions}", style = MonoTextStyle.copy(fontSize = 12.sp, color = TextSecondary))
                                }
                                if (c.notes.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(c.notes, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var name by remember { mutableStateOf(editing?.fullName ?: "") }
        var phone by remember { mutableStateOf(editing?.phone ?: "") }
        var notes by remember { mutableStateOf(editing?.notes ?: "") }
        AlertDialog(
            onDismissRequest = { showDialog = false },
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
                    onClick = { if (name.isNotBlank()) { onSaveCustomer(editing?.id, name, phone, notes); showDialog = false } },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentViolet)
                ) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text(strings.cancel, color = TextSecondary) } }
        )
    }
}
