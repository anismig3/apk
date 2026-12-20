package com.example.features.maintenance

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.localization.AppStrings
import com.example.core.localization.ArenaFormatters
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.CyberArenaDataState

@Composable
fun MaintenanceScreen(
    strings: AppStrings,
    currency: String,
    data: CyberArenaDataState,
    onBack: () -> Unit,
    onLogIssue: (Long, String, String, Double) -> Unit,
    onResolve: (Long) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    val devicesById = remember(data.devices) { data.devices.associateBy { it.id } }

    Scaffold(
        containerColor = BgPrimary,
        floatingActionButton = {
            if (data.devices.isNotEmpty()) {
                FloatingActionButton(onClick = { showDialog = true }, containerColor = StatusWarning, contentColor = BgPrimary) {
                    Icon(Icons.Default.Add, contentDescription = strings.reportIssue)
                }
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding).background(BgPrimary)) {
            SubScreenHeader(strings.maintenance, onBack)
            if (data.maintenanceRecords.isEmpty()) {
                EmptyStateView(Icons.Default.Build, strings.noData)
            } else {
                LazyColumn(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(data.maintenanceRecords, key = { it.id }) { m ->
                        val resolved = m.status == "RESOLVED"
                        ArenaCard(borderColor = if (resolved) StatusSuccess.copy(alpha = 0.35f) else StatusWarning.copy(alpha = 0.5f)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${devicesById[m.deviceId]?.code ?: "#${m.deviceId}"} · ${m.title}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(ArenaFormatters.formatDateTime24(m.createdAt, strings.language), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                StatusPill(m.status, if (resolved) StatusSuccess else StatusWarning)
                            }
                            if (m.description.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(m.description, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(ArenaFormatters.formatDzd(m.costDzd, currency), style = MonoTextStyle.copy(fontSize = 13.sp, color = StatusWarning))
                                if (!resolved) {
                                    Button(
                                        onClick = { onResolve(m.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess),
                                        modifier = Modifier.height(48.dp)
                                    ) { Text(strings.resolveIssue, color = BgPrimary) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog && data.devices.isNotEmpty()) {
        var devId by remember { mutableStateOf(data.devices.first().id) }
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var cost by remember { mutableStateOf("0") }
        AlertDialog(
            onDismissRequest = { showDialog = false },
            containerColor = CardSurface,
            title = { Text(strings.reportIssue, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(data.devices) { d ->
                            FilterChip(selected = devId == d.id, onClick = { devId = d.id }, label = { Text(d.code) })
                        }
                    }
                    ArenaTextField(title, { title = it }, "Issue Title")
                    ArenaTextField(desc, { desc = it }, strings.notes)
                    ArenaTextField(cost, { cost = it.filter(Char::isDigit) }, "Cost ($currency)")
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        onLogIssue(devId, title, desc, cost.toDoubleOrNull() ?: 0.0)
                        showDialog = false
                    }
                }, colors = ButtonDefaults.buttonColors(containerColor = StatusWarning)) { Text(strings.save, color = BgPrimary) }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text(strings.cancel, color = TextSecondary) } }
        )
    }
}
