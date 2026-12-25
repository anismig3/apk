package com.example.features.devices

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.billing.SessionBillingEngine
import com.example.core.database.DeviceEntity
import com.example.core.database.ZoneEntity
import com.example.core.localization.AppStrings
import com.example.core.localization.ArenaFormatters
import com.example.core.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.CyberArenaDataState

@Composable
fun DevicesScreen(
    strings: AppStrings,
    currency: String,
    rounding: BillingRounding,
    minChargeDzd: Double,
    data: CyberArenaDataState,
    nowMs: Long,
    canManageDevices: Boolean,
    canStartSession: Boolean,
    onSaveDevice: (Long?, String, String, DeviceType, Long, Double, String, DeviceStatus) -> Unit,
    onChangeStatus: (Long, DeviceStatus) -> Unit,
    onOpenSessionForDevice: (Long) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var filterStatus by remember { mutableStateOf<String?>(null) }
    var editingDevice by remember { mutableStateOf<DeviceEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val zonesById = remember(data.zones) { data.zones.associateBy { it.id } }
    val activeSessionsByDevice = remember(data.openSessions) { data.openSessions.associateBy { it.deviceId } }

    val filtered = remember(data.devices, search, filterStatus) {
        data.devices.filter { d ->
            val matchesFilter = filterStatus == null || d.status == filterStatus
            val q = search.trim()
            val matchesSearch = q.isEmpty() ||
                d.name.contains(q, ignoreCase = true) ||
                d.code.contains(q, ignoreCase = true)
            matchesFilter && matchesSearch
        }
    }

    Scaffold(
        containerColor = BgPrimary,
        floatingActionButton = {
            if (canManageDevices) {
                FloatingActionButton(
                    onClick = { editingDevice = null; showAddDialog = true },
                    containerColor = AccentViolet,
                    contentColor = TextPrimary,
                    modifier = Modifier.testTag("add_device_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = strings.addDevice)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(10.dp))
            Text(strings.devicesTitle, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            Spacer(Modifier.height(10.dp))

            ArenaTextField(
                value = search,
                onValueChange = { search = it },
                label = strings.search,
                leadingIcon = Icons.Default.Search,
                modifier = Modifier.testTag("device_search_input")
            )
            Spacer(Modifier.height(10.dp))

            val filterItems = listOf(
                null to strings.all,
                DeviceStatus.AVAILABLE.name to strings.statusAvailable,
                DeviceStatus.OCCUPIED.name to strings.statusOccupied,
                DeviceStatus.RESERVED.name to strings.statusReserved,
                DeviceStatus.MAINTENANCE.name to strings.statusMaintenance
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filterItems) { (code, label) ->
                    val selected = filterStatus == code
                    FilterChip(
                        selected = selected,
                        onClick = { filterStatus = code },
                        label = { Text(label, maxLines = 1) },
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
                            selectedBorderColor = AccentViolet
                        )
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            if (filtered.isEmpty()) {
                EmptyStateView(Icons.Default.Computer, strings.noData)
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(filtered, key = { it.id }) { device ->
                        val activeSession = activeSessionsByDevice[device.id]
                        val statusColor = deviceStatusColor(device.status)
                        val zoneName = zonesById[device.zoneId]?.name ?: "-"
                        val snap = activeSession?.let { s ->
                            SessionBillingEngine.calculateSnapshot(
                                sessionType = SessionType.valueOf(s.sessionType),
                                status = SessionStatus.valueOf(s.status),
                                startedAtMs = s.startedAtMs,
                                endedAtMs = s.endedAtMs,
                                pausedAtMs = s.pausedAtMs,
                                totalPausedMs = s.totalPausedMs,
                                plannedDurationMinutes = s.plannedDurationMinutes,
                                prepaidAmountDzd = s.prepaidAmountDzd,
                                hourlyRateDzd = s.hourlyRateDzd,
                                rounding = rounding,
                                minimumChargeDzd = minChargeDzd,
                                nowMs = nowMs
                            )
                        }

                        ArenaCard(
                            borderColor = if (snap?.isExpired == true) StatusDanger else statusColor.copy(alpha = 0.35f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .background(statusColor.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = when (device.type) {
                                                DeviceType.PC.name -> Icons.Default.Computer
                                                DeviceType.BILLIARD.name -> Icons.Default.Adjust
                                                else -> Icons.Default.SportsEsports
                                            },
                                            contentDescription = strings.deviceTypeLabel(device.type),
                                            tint = statusColor
                                        )
                                    }
                                    Column {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(device.code, style = MonoTextStyle.copy(fontSize = 14.sp, color = TextPrimary))
                                            Text("· ${strings.deviceTypeLabel(device.type)}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                        }
                                        Text(
                                            text = device.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                StatusPill(strings.deviceStatusLabel(device.status), statusColor)
                            }

                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(zoneName, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                Text(
                                    text = "${ArenaFormatters.formatDzd(device.hourlyRateDzd, currency)}/h",
                                    style = MonoTextStyle.copy(fontSize = 12.sp, color = AccentCyanBright)
                                )
                            }

                            if (activeSession != null && snap != null) {
                                Spacer(Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = BgSecondary,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(activeSession.customerNameSnapshot, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                text = if (snap.remainingMillis != null) {
                                                    "${strings.remaining}: ${SessionBillingEngine.formatDurationHms(snap.remainingMillis)}"
                                                } else {
                                                    "${strings.elapsed}: ${SessionBillingEngine.formatDurationHms(snap.elapsedMillis)}"
                                                },
                                                style = MonoTextStyle.copy(
                                                    fontSize = 12.sp,
                                                    color = if (snap.isExpired) StatusDanger else if (snap.isExpiringSoon) StatusWarning else AccentCyanBright
                                                )
                                            )
                                        }
                                        Text(
                                            text = if (rounding == BillingRounding.EXACT_SECOND)
                                                ArenaFormatters.formatExactDzd(snap.currentCostDzd, currency)
                                            else
                                                ArenaFormatters.formatDzd(snap.currentCostDzd, currency),
                                            style = MonoTextStyle.copy(fontSize = 13.sp, color = StatusSuccess)
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (device.status == DeviceStatus.AVAILABLE.name || device.status == DeviceStatus.RESERVED.name) {
                                    if (canStartSession) {
                                        Button(
                                            onClick = { onOpenSessionForDevice(device.id) },
                                            modifier = Modifier.weight(1f).height(48.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = AccentViolet)
                                        ) {
                                            Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(strings.startSession, maxLines = 1, fontSize = 12.sp)
                                        }
                                    }
                                }
                                if (canManageDevices && activeSession == null) {
                                    val isMaint = device.status == DeviceStatus.MAINTENANCE.name
                                    OutlinedButton(
                                        onClick = {
                                            onChangeStatus(
                                                device.id,
                                                if (isMaint) DeviceStatus.AVAILABLE else DeviceStatus.MAINTENANCE
                                            )
                                        },
                                        modifier = Modifier.weight(1f).height(48.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, if (isMaint) StatusSuccess else StatusWarning)
                                    ) {
                                        Text(
                                            text = if (isMaint) strings.setAvailable else strings.setMaintenance,
                                            color = if (isMaint) StatusSuccess else StatusWarning,
                                            maxLines = 1,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                                if (canManageDevices) {
                                    IconButton(onClick = { editingDevice = device; showAddDialog = true }) {
                                        Icon(Icons.Default.Edit, contentDescription = strings.edit, tint = TextSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        DeviceEditorDialog(
            strings = strings,
            existing = editingDevice,
            zones = data.zones,
            onDismiss = { showAddDialog = false },
            onSave = { code, name, type, zoneId, rate, specs, status ->
                onSaveDevice(editingDevice?.id, code, name, type, zoneId, rate, specs, status)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun DeviceEditorDialog(
    strings: AppStrings,
    existing: DeviceEntity?,
    zones: List<ZoneEntity>,
    onDismiss: () -> Unit,
    onSave: (String, String, DeviceType, Long, Double, String, DeviceStatus) -> Unit
) {
    var code by remember { mutableStateOf(existing?.code ?: "") }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var rate by remember { mutableStateOf(existing?.hourlyRateDzd?.toInt()?.toString() ?: "200") }
    var specs by remember { mutableStateOf(existing?.specs ?: "") }
    var type by remember { mutableStateOf(existing?.let { DeviceType.valueOf(it.type) } ?: DeviceType.PC) }
    var zoneId by remember { mutableStateOf(existing?.zoneId ?: zones.firstOrNull()?.id ?: 0L) }
    val status = existing?.let { DeviceStatus.valueOf(it.status) } ?: DeviceStatus.AVAILABLE

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text(if (existing == null) strings.addDevice else strings.editDevice, color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ArenaTextField(code, { code = it }, strings.deviceCode)
                ArenaTextField(name, { name = it }, strings.deviceName)
                ArenaTextField(rate, { rate = it.filter { c -> c.isDigit() || c == '.' } }, strings.hourlyRate)
                ArenaTextField(specs, { specs = it }, strings.specs)
                Text(strings.deviceType, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(DeviceType.entries) { dt ->
                        FilterChip(
                            selected = type == dt,
                            onClick = { type = dt },
                            label = { Text(strings.deviceTypeLabel(dt.name)) }
                        )
                    }
                }
                if (zones.isNotEmpty()) {
                    Text(strings.zone, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(zones) { z ->
                            FilterChip(
                                selected = zoneId == z.id,
                                onClick = { zoneId = z.id },
                                label = { Text(z.name, maxLines = 1) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val r = rate.toDoubleOrNull() ?: 200.0
                    if (code.isNotBlank() && name.isNotBlank()) {
                        onSave(code, name, type, zoneId, r, specs, status)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AccentViolet)
            ) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel, color = TextSecondary) }
        }
    )
}
