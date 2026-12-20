package com.example.features.reservations

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.localization.AppStrings
import com.example.core.localization.ArenaFormatters
import com.example.core.model.ReservationStatus
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.CyberArenaDataState
import java.util.Calendar

@Composable
fun ReservationsScreen(
    strings: AppStrings,
    data: CyberArenaDataState,
    onBack: () -> Unit,
    onCreate: (Long, Long?, String, String, Long, Int, String) -> Unit,
    onUpdateStatus: (Long, ReservationStatus) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    val devicesById = remember(data.devices) { data.devices.associateBy { it.id } }

    Scaffold(
        containerColor = BgPrimary,
        floatingActionButton = {
            if (data.devices.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { showDialog = true },
                    containerColor = AccentViolet,
                    contentColor = TextPrimary
                ) {
                    Icon(Icons.Default.Add, contentDescription = strings.newReservation)
                }
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding).background(BgPrimary)) {
            SubScreenHeader(strings.reservations, onBack, subtitle = "${data.reservations.size} total")
            if (data.reservations.isEmpty()) {
                EmptyStateView(Icons.Default.EventAvailable, strings.noData)
            } else {
                LazyColumn(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(data.reservations, key = { it.id }) { res ->
                        val color = when (res.status) {
                            ReservationStatus.CONFIRMED.name -> StatusSuccess
                            ReservationStatus.PENDING.name -> StatusWarning
                            ReservationStatus.CANCELLED.name -> StatusDanger
                            else -> TextMuted
                        }
                        ArenaCard(borderColor = color.copy(alpha = 0.35f)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${devicesById[res.deviceId]?.code ?: "#${res.deviceId}"} · ${res.customerNameSnapshot}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(
                                        "${ArenaFormatters.formatDateTime24(res.startAtMs, strings.language)} (${res.durationMinutes} min)",
                                        style = MonoTextStyle.copy(fontSize = 11.sp, color = AccentCyanBright)
                                    )
                                }
                                StatusPill(res.status, color)
                            }
                            if (res.notes.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(res.notes, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            if (res.status == ReservationStatus.CONFIRMED.name || res.status == ReservationStatus.PENDING.name) {
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onUpdateStatus(res.id, ReservationStatus.COMPLETED) },
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) { Text(strings.confirmAction, color = StatusSuccess) }
                                    OutlinedButton(
                                        onClick = { onUpdateStatus(res.id, ReservationStatus.CANCELLED) },
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) { Text(strings.cancelAction, color = StatusDanger) }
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
        var custName by remember { mutableStateOf(data.customers.firstOrNull()?.fullName ?: "") }
        var phone by remember { mutableStateOf(data.customers.firstOrNull()?.phone ?: "") }
        var hoursAhead by remember { mutableStateOf(2) }
        var duration by remember { mutableStateOf(60) }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            containerColor = CardSurface,
            title = { Text(strings.newReservation, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(data.devices) { d ->
                            FilterChip(selected = devId == d.id, onClick = { devId = d.id }, label = { Text(d.code) })
                        }
                    }
                    ArenaTextField(custName, { custName = it }, strings.fullName)
                    ArenaTextField(phone, { phone = it }, strings.phone)
                    Text("Starts in (hours)", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1, 2, 4, 24).forEach { h ->
                            FilterChip(selected = hoursAhead == h, onClick = { hoursAhead = h }, label = { Text("+${h}h") })
                        }
                    }
                    Text(strings.durationMinutes, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(60, 120, 180).forEach { m ->
                            FilterChip(selected = duration == m, onClick = { duration = m }, label = { Text("${m}m") })
                        }
                    }
                    ArenaTextField(notes, { notes = it }, strings.notes)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val startMs = Calendar.getInstance().timeInMillis + hoursAhead * 3_600_000L
                    onCreate(devId, null, custName, phone, startMs, duration, notes)
                    showDialog = false
                }, colors = ButtonDefaults.buttonColors(containerColor = AccentViolet)) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text(strings.cancel, color = TextSecondary) } }
        )
    }
}
