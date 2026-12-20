package com.example.features.sessions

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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.billing.SessionBillingEngine
import com.example.core.database.CustomerEntity
import com.example.core.database.DeviceEntity
import com.example.core.database.SessionEntity
import com.example.core.localization.AppStrings
import com.example.core.localization.ArenaFormatters
import com.example.core.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.CyberArenaDataState

@Composable
fun SessionsScreen(
    strings: AppStrings,
    currency: String,
    rounding: BillingRounding,
    minChargeDzd: Double,
    data: CyberArenaDataState,
    nowMs: Long,
    preselectedDeviceId: Long?,
    canApplyDiscount: Boolean,
    onClearPreselected: () -> Unit,
    onStartSession: (Long, Long?, SessionType, Int?, Double, PaymentMethod) -> Unit,
    onTogglePause: (Long) -> Unit,
    onExtendSession: (Long, Int, PaymentMethod) -> Unit,
    onEndAndPay: (Long, Double, PaymentMethod) -> Unit
) {
    var tab by remember { mutableStateOf(0) }
    var showStartDialog by remember { mutableStateOf(false) }
    var extendTarget by remember { mutableStateOf<SessionEntity?>(null) }
    var checkoutTarget by remember { mutableStateOf<SessionEntity?>(null) }

    LaunchedEffect(preselectedDeviceId) {
        if (preselectedDeviceId != null) {
            showStartDialog = true
        }
    }

    val devicesById = remember(data.devices) { data.devices.associateBy { it.id } }
    val availableDevices = remember(data.devices) {
        data.devices.filter { it.status == DeviceStatus.AVAILABLE.name || it.status == DeviceStatus.RESERVED.name }
    }
    val historySessions = remember(data.sessions) {
        data.sessions.filter { it.status == SessionStatus.COMPLETED.name || it.status == SessionStatus.CANCELLED.name }
    }

    Scaffold(
        containerColor = BgPrimary,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showStartDialog = true },
                containerColor = AccentViolet,
                contentColor = TextPrimary,
                icon = { Icon(Icons.Default.PlayArrow, null) },
                text = { Text(strings.startSession) },
                modifier = Modifier.testTag("start_session_fab")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(10.dp))
            Text(strings.sessionsTitle, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            Spacer(Modifier.height(10.dp))

            TabRow(
                selectedTabIndex = tab,
                containerColor = BgSecondary,
                contentColor = AccentCyanBright
            ) {
                Tab(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    text = { Text("${strings.liveTab} (${data.openSessions.size})") }
                )
                Tab(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    text = { Text("${strings.historyTab} (${historySessions.size})") }
                )
            }
            Spacer(Modifier.height(12.dp))

            if (tab == 0) {
                if (data.openSessions.isEmpty()) {
                    EmptyStateView(Icons.Default.Timer, strings.noData)
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 96.dp)
                    ) {
                        items(data.openSessions, key = { it.id }) { session ->
                            val dev = devicesById[session.deviceId]
                            val snap = SessionBillingEngine.calculateSnapshot(
                                sessionType = SessionType.valueOf(session.sessionType),
                                status = SessionStatus.valueOf(session.status),
                                startedAtMs = session.startedAtMs,
                                endedAtMs = null,
                                pausedAtMs = session.pausedAtMs,
                                totalPausedMs = session.totalPausedMs,
                                plannedDurationMinutes = session.plannedDurationMinutes,
                                prepaidAmountDzd = session.prepaidAmountDzd,
                                hourlyRateDzd = session.hourlyRateDzd,
                                rounding = rounding,
                                minimumChargeDzd = minChargeDzd,
                                nowMs = nowMs
                            )
                            val borderColor = when {
                                snap.isExpired -> StatusDanger
                                snap.isExpiringSoon -> StatusWarning
                                session.status == SessionStatus.PAUSED.name -> StatusWarning
                                else -> AccentViolet.copy(alpha = 0.4f)
                            }

                            ArenaCard(borderColor = borderColor) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${dev?.code ?: "#${session.deviceId}"} · ${dev?.name ?: ""}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${session.customerNameSnapshot} · ${strings.sessionTypeLabel(session.sessionType)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                    StatusPill(
                                        text = when {
                                            snap.isExpired -> strings.expiredAlert
                                            snap.isExpiringSoon -> strings.expiringSoon
                                            else -> strings.sessionStatusLabel(session.status)
                                        },
                                        color = when {
                                            snap.isExpired -> StatusDanger
                                            snap.isExpiringSoon -> StatusWarning
                                            session.status == SessionStatus.PAUSED.name -> StatusWarning
                                            else -> StatusSuccess
                                        }
                                    )
                                }

                                Spacer(Modifier.height(12.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = BgSecondary,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(strings.elapsed, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                            Text(
                                                SessionBillingEngine.formatDurationHms(snap.elapsedMillis),
                                                style = MonoTextStyle.copy(fontSize = 18.sp, color = TextPrimary)
                                            )
                                        }
                                        if (snap.remainingMillis != null) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(strings.remaining, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                                Text(
                                                    SessionBillingEngine.formatDurationHms(snap.remainingMillis),
                                                    style = MonoTextStyle.copy(
                                                        fontSize = 18.sp,
                                                        color = if (snap.isExpired) StatusDanger else if (snap.isExpiringSoon) StatusWarning else AccentCyanBright
                                                    )
                                                )
                                            }
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(strings.currentCost, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                            Text(
                                                ArenaFormatters.formatDzd(snap.currentCostDzd, currency),
                                                style = MonoTextStyle.copy(fontSize = 15.sp, color = StatusSuccess)
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "${strings.startTime}: ${ArenaFormatters.formatTime24(session.startedAtMs)} · ${ArenaFormatters.formatDzd(session.hourlyRateDzd, currency)}/h" +
                                        if (session.isPaid) " · PAID" else "",
                                    style = MonoTextStyle.copy(fontSize = 10.sp, color = TextMuted)
                                )

                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val isPaused = session.status == SessionStatus.PAUSED.name
                                    OutlinedButton(
                                        onClick = { onTogglePause(session.id) },
                                        modifier = Modifier.weight(1f).height(48.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, BorderSubtle)
                                    ) {
                                        Icon(
                                            if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                            contentDescription = null,
                                            tint = if (isPaused) StatusSuccess else StatusWarning,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            if (isPaused) strings.resume else strings.pause,
                                            fontSize = 12.sp,
                                            color = TextPrimary,
                                            maxLines = 1
                                        )
                                    }
                                    if (session.sessionType != SessionType.OPEN.name) {
                                        OutlinedButton(
                                            onClick = { extendTarget = session },
                                            modifier = Modifier.weight(1f).height(48.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, AccentCyan)
                                        ) {
                                            Text(strings.extend, fontSize = 12.sp, color = AccentCyanBright, maxLines = 1)
                                        }
                                    }
                                    Button(
                                        onClick = { checkoutTarget = session },
                                        modifier = Modifier.weight(1f).height(48.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess)
                                    ) {
                                        Text(strings.endSession, fontSize = 12.sp, color = BgPrimary, fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (historySessions.isEmpty()) {
                    EmptyStateView(Icons.Default.History, strings.noData)
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 96.dp)
                    ) {
                        items(historySessions, key = { it.id }) { s ->
                            val dev = devicesById[s.deviceId]
                            val snap = SessionBillingEngine.calculateSnapshot(
                                sessionType = SessionType.valueOf(s.sessionType),
                                status = SessionStatus.valueOf(s.status),
                                startedAtMs = s.startedAtMs,
                                endedAtMs = s.endedAtMs,
                                pausedAtMs = null,
                                totalPausedMs = s.totalPausedMs,
                                plannedDurationMinutes = s.plannedDurationMinutes,
                                prepaidAmountDzd = s.prepaidAmountDzd,
                                hourlyRateDzd = s.hourlyRateDzd,
                                rounding = rounding,
                                minimumChargeDzd = minChargeDzd
                            )
                            ArenaCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "${dev?.code ?: "#${s.deviceId}"} · ${s.customerNameSnapshot}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary
                                        )
                                        Text(
                                            "${ArenaFormatters.formatDateTime24(s.startedAtMs, strings.language)} · ${snap.billableMinutes} min",
                                            style = MonoTextStyle.copy(fontSize = 11.sp, color = TextSecondary)
                                        )
                                    }
                                    Text(
                                        ArenaFormatters.formatDzd(s.billedAmountDzd, currency),
                                        style = MonoTextStyle.copy(fontSize = 14.sp, color = StatusSuccess)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showStartDialog) {
        StartSessionDialog(
            strings = strings,
            currency = currency,
            availableDevices = availableDevices,
            customers = data.customers,
            initialDeviceId = preselectedDeviceId,
            onDismiss = {
                showStartDialog = false
                onClearPreselected()
            },
            onStart = { devId, custId, type, mins, amt, method ->
                onStartSession(devId, custId, type, mins, amt, method)
                showStartDialog = false
            }
        )
    }

    extendTarget?.let { target ->
        ExtendSessionDialog(
            strings = strings,
            currency = currency,
            hourlyRate = target.hourlyRateDzd,
            onDismiss = { extendTarget = null },
            onExtend = { mins, method ->
                onExtendSession(target.id, mins, method)
                extendTarget = null
            }
        )
    }

    checkoutTarget?.let { target ->
        val snap = SessionBillingEngine.calculateSnapshot(
            sessionType = SessionType.valueOf(target.sessionType),
            status = SessionStatus.valueOf(target.status),
            startedAtMs = target.startedAtMs,
            endedAtMs = nowMs,
            pausedAtMs = target.pausedAtMs,
            totalPausedMs = target.totalPausedMs,
            plannedDurationMinutes = target.plannedDurationMinutes,
            prepaidAmountDzd = target.prepaidAmountDzd,
            hourlyRateDzd = target.hourlyRateDzd,
            rounding = rounding,
            minimumChargeDzd = minChargeDzd,
            nowMs = nowMs
        )
        EndSessionCheckoutDialog(
            strings = strings,
            currency = currency,
            session = target,
            computedCost = snap.currentCostDzd,
            billableMinutes = snap.billableMinutes,
            canApplyDiscount = canApplyDiscount,
            onDismiss = { checkoutTarget = null },
            onConfirm = { discount, method ->
                onEndAndPay(target.id, discount, method)
                checkoutTarget = null
            }
        )
    }
}

@Composable
private fun StartSessionDialog(
    strings: AppStrings,
    currency: String,
    availableDevices: List<DeviceEntity>,
    customers: List<CustomerEntity>,
    initialDeviceId: Long?,
    onDismiss: () -> Unit,
    onStart: (Long, Long?, SessionType, Int?, Double, PaymentMethod) -> Unit
) {
    var selectedDeviceId by remember {
        mutableStateOf(initialDeviceId?.takeIf { id -> availableDevices.any { it.id == id } } ?: availableDevices.firstOrNull()?.id)
    }
    var selectedCustomerId by remember { mutableStateOf<Long?>(null) }
    var sessionType by remember { mutableStateOf(SessionType.OPEN) }
    var durationMinText by remember { mutableStateOf("60") }
    var prepaidAmtText by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }

    val device = availableDevices.firstOrNull { it.id == selectedDeviceId }
    val previewPrice = remember(sessionType, durationMinText, prepaidAmtText, device) {
        val rate = device?.hourlyRateDzd ?: 0.0
        when (sessionType) {
            SessionType.OPEN -> 0.0
            SessionType.PREPAID -> prepaidAmtText.toDoubleOrNull()
                ?: SessionBillingEngine.calculatePriceForDuration(durationMinText.toIntOrNull() ?: 60, rate)
            SessionType.FIXED -> SessionBillingEngine.calculatePriceForDuration(durationMinText.toIntOrNull() ?: 60, rate)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text(strings.startSession, color = TextPrimary) },
        text = {
            if (availableDevices.isEmpty()) {
                Text(strings.noData, color = TextSecondary)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.devicesTitle, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(availableDevices) { d ->
                            FilterChip(
                                selected = selectedDeviceId == d.id,
                                onClick = { selectedDeviceId = d.id },
                                label = { Text(d.code) }
                            )
                        }
                    }

                    Text(strings.customers, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCustomerId == null,
                                onClick = { selectedCustomerId = null },
                                label = { Text(strings.guest) }
                            )
                        }
                        items(customers) { c ->
                            FilterChip(
                                selected = selectedCustomerId == c.id,
                                onClick = { selectedCustomerId = c.id },
                                label = { Text(c.fullName, maxLines = 1) }
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SessionType.entries) { st ->
                            FilterChip(
                                selected = sessionType == st,
                                onClick = { sessionType = st },
                                label = { Text(strings.sessionTypeLabel(st.name)) }
                            )
                        }
                    }

                    if (sessionType != SessionType.OPEN) {
                        ArenaTextField(durationMinText, { durationMinText = it.filter(Char::isDigit) }, strings.durationMinutes)
                        if (sessionType == SessionType.PREPAID) {
                            ArenaTextField(prepaidAmtText, { prepaidAmtText = it.filter(Char::isDigit) }, strings.prepaidAmount)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(selected = paymentMethod == PaymentMethod.CASH, onClick = { paymentMethod = PaymentMethod.CASH }, label = { Text(strings.paymentCash) })
                                FilterChip(selected = paymentMethod == PaymentMethod.CARD_ELECTRONIC, onClick = { paymentMethod = PaymentMethod.CARD_ELECTRONIC }, label = { Text(strings.paymentCard) })
                            }
                        }
                        Text(
                            text = "${strings.total}: ${ArenaFormatters.formatDzd(previewPrice, currency)}",
                            style = MonoTextStyle.copy(fontSize = 14.sp, color = StatusSuccess)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = selectedDeviceId != null,
                onClick = {
                    val devId = selectedDeviceId ?: return@Button
                    val mins = durationMinText.toIntOrNull()
                    val amt = prepaidAmtText.toDoubleOrNull() ?: previewPrice
                    onStart(devId, selectedCustomerId, sessionType, mins, amt, paymentMethod)
                },
                colors = ButtonDefaults.buttonColors(containerColor = AccentViolet)
            ) { Text(strings.confirm) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel, color = TextSecondary) } }
    )
}

@Composable
private fun ExtendSessionDialog(
    strings: AppStrings,
    currency: String,
    hourlyRate: Double,
    onDismiss: () -> Unit,
    onExtend: (Int, PaymentMethod) -> Unit
) {
    var minutes by remember { mutableStateOf(30) }
    val price = SessionBillingEngine.calculatePriceForDuration(minutes, hourlyRate)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text(strings.extend, color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30, 60, 120).forEach { m ->
                        FilterChip(
                            selected = minutes == m,
                            onClick = { minutes = m },
                            label = { Text("+${m}m") }
                        )
                    }
                }
                Text(
                    "+${ArenaFormatters.formatDzd(price, currency)}",
                    style = MonoTextStyle.copy(fontSize = 16.sp, color = AccentCyanBright)
                )
            }
        },
        confirmButton = {
            Button(onClick = { onExtend(minutes, PaymentMethod.CASH) }, colors = ButtonDefaults.buttonColors(containerColor = AccentCyan)) {
                Text(strings.confirm, color = BgPrimary)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel, color = TextSecondary) } }
    )
}

@Composable
private fun EndSessionCheckoutDialog(
    strings: AppStrings,
    currency: String,
    session: SessionEntity,
    computedCost: Double,
    billableMinutes: Long,
    canApplyDiscount: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Double, PaymentMethod) -> Unit
) {
    var discountText by remember { mutableStateOf("0") }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    val discount = if (canApplyDiscount) (discountText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, computedCost) else 0.0
    val due = if (session.isPaid) 0.0 else (computedCost - discount).coerceAtLeast(0.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text(strings.endSession, color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${session.customerNameSnapshot} · $billableMinutes min", color = TextSecondary)
                if (canApplyDiscount && !session.isPaid) {
                    ArenaTextField(discountText, { discountText = it.filter(Char::isDigit) }, "${strings.discount} ($currency)")
                }
                if (!session.isPaid) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = method == PaymentMethod.CASH, onClick = { method = PaymentMethod.CASH }, label = { Text(strings.paymentCash) })
                        FilterChip(selected = method == PaymentMethod.CARD_ELECTRONIC, onClick = { method = PaymentMethod.CARD_ELECTRONIC }, label = { Text(strings.paymentCard) })
                    }
                }
                Text(
                    text = if (session.isPaid) "PAID (${ArenaFormatters.formatDzd(session.prepaidAmountDzd, currency)})"
                    else "${strings.total}: ${ArenaFormatters.formatDzd(due, currency)}",
                    style = MonoTextStyle.copy(fontSize = 18.sp, color = StatusSuccess)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(discount, method) },
                colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess)
            ) { Text(strings.confirm, color = BgPrimary, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel, color = TextSecondary) } }
    )
}
