package com.example.features.sessions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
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
import com.example.core.database.CustomerEntity
import com.example.core.database.DeviceEntity
import com.example.core.database.ProductEntity
import com.example.core.database.SessionEntity
import com.example.core.database.SessionOrderEntity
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
    onEndAndPay: (Long, Double, PaymentMethod, Boolean, Long?) -> Unit,
    onAddOrder: (Long, Long, Int) -> Unit,
    onRemoveOrder: (Long) -> Unit,
    onTransferDevice: (Long, Long) -> Unit
) {
    var tab by remember { mutableStateOf(0) }
    var showStartDialog by remember { mutableStateOf(false) }
    var extendTarget by remember { mutableStateOf<SessionEntity?>(null) }
    var checkoutTarget by remember { mutableStateOf<SessionEntity?>(null) }
    var ordersTarget by remember { mutableStateOf<SessionEntity?>(null) }
    var transferTarget by remember { mutableStateOf<SessionEntity?>(null) }

    LaunchedEffect(preselectedDeviceId) {
        if (preselectedDeviceId != null) {
            showStartDialog = true
        }
    }

    val devicesById = remember(data.devices) { data.devices.associateBy { it.id } }
    val ordersBySession = remember(data.sessionOrders) { data.sessionOrders.groupBy { it.sessionId } }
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
                            val orders = ordersBySession[session.id].orEmpty()
                            val ordersTotal = orders.sumOf { it.totalDzd }
                            val ordersCount = orders.sumOf { it.quantity }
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
                            val playCost = session.carriedCostDzd + snap.currentCostDzd
                            val liveTotalDue = (if (session.isPaid) 0.0 else playCost) + ordersTotal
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

                                // Badges for moved station and attached cafeteria orders
                                if (session.transferCount > 0 || orders.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (session.transferCount > 0) {
                                            item {
                                                StatusPill(
                                                    text = "${strings.transferredBadge} ×${session.transferCount}",
                                                    color = AccentCyanBright,
                                                    dot = false
                                                )
                                            }
                                        }
                                        if (orders.isNotEmpty()) {
                                            item {
                                                StatusPill(
                                                    text = "${strings.ordersLabel} ($ordersCount): ${ArenaFormatters.formatDzd(ordersTotal, currency)}",
                                                    color = AccentVioletBright,
                                                    dot = false
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(Modifier.height(10.dp))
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
                                                SessionBillingEngine.formatDurationHms(snap.elapsedMillis + session.carriedMinutes * 60_000L),
                                                style = MonoTextStyle.copy(fontSize = 17.sp, color = TextPrimary)
                                            )
                                        }
                                        if (snap.remainingMillis != null) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(strings.remaining, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                                Text(
                                                    SessionBillingEngine.formatDurationHms(snap.remainingMillis),
                                                    style = MonoTextStyle.copy(
                                                        fontSize = 17.sp,
                                                        color = if (snap.isExpired) StatusDanger else if (snap.isExpiringSoon) StatusWarning else AccentCyanBright
                                                    )
                                                )
                                            }
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(strings.currentCost, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                            Text(
                                                if (rounding == BillingRounding.EXACT_SECOND)
                                                    ArenaFormatters.formatExactDzd(liveTotalDue, currency)
                                                else
                                                    ArenaFormatters.formatDzd(liveTotalDue, currency),
                                                style = MonoTextStyle.copy(fontSize = 15.sp, color = StatusSuccess)
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(6.dp))
                                val rateMeta = "${strings.startTime}: ${ArenaFormatters.formatTime24(session.startedAtMs)} · ${ArenaFormatters.formatDzd(session.hourlyRateDzd, currency)}/h"
                                val carriedMeta = if (session.carriedCostDzd > 0.0) {
                                    " · ${strings.previousPlayCost}: ${ArenaFormatters.formatExactDzd(session.carriedCostDzd, currency)}"
                                } else ""
                                Text(
                                    text = rateMeta + carriedMeta + if (session.isPaid) " · PAID" else "",
                                    style = MonoTextStyle.copy(fontSize = 10.sp, color = TextMuted)
                                )

                                Spacer(Modifier.height(10.dp))
                                // Secondary action row: + Order & Transfer Device
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { ordersTarget = session },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("add_order_btn_${session.id}"),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, AccentViolet.copy(alpha = 0.65f))
                                    ) {
                                        Icon(
                                            Icons.Default.LocalCafe,
                                            contentDescription = strings.addOrder,
                                            tint = AccentVioletBright,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            if (ordersCount > 0) "${strings.addOrder} ($ordersCount)" else strings.addOrder,
                                            fontSize = 12.sp,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { transferTarget = session },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("transfer_btn_${session.id}"),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.65f))
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.CompareArrows,
                                            contentDescription = strings.transferDevice,
                                            tint = AccentCyanBright,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            strings.transferDevice,
                                            fontSize = 12.sp,
                                            color = AccentCyanBright,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(Modifier.height(8.dp))
                                // Primary action row: Pause/Resume, Extend, End & Pay
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val isPaused = session.status == SessionStatus.PAUSED.name
                                    OutlinedButton(
                                        onClick = { onTogglePause(session.id) },
                                        modifier = Modifier.weight(1f).height(48.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, BorderSubtle)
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
                                            border = BorderStroke(1.dp, AccentCyan)
                                        ) {
                                            Text(strings.extend, fontSize = 12.sp, color = AccentCyanBright, maxLines = 1)
                                        }
                                    }
                                    Button(
                                        onClick = { checkoutTarget = session },
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("end_session_btn_${session.id}"),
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
                            val totalMinutes = s.carriedMinutes + snap.billableMinutes
                            ArenaCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                "${dev?.code ?: "#${s.deviceId}"} · ${s.customerNameSnapshot}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = TextPrimary
                                            )
                                            if (s.transferCount > 0) {
                                                StatusPill(
                                                    text = "${strings.transferredBadge} ×${s.transferCount}",
                                                    color = AccentCyanBright,
                                                    dot = false
                                                )
                                            }
                                        }
                                        Text(
                                            "${ArenaFormatters.formatDateTime24(s.startedAtMs, strings.language)} · $totalMinutes min",
                                            style = MonoTextStyle.copy(fontSize = 11.sp, color = TextSecondary)
                                        )
                                    }
                                    Text(
                                        if (s.billedAmountDzd % 1.0 != 0.0)
                                            ArenaFormatters.formatExactDzd(s.billedAmountDzd, currency)
                                        else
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

    ordersTarget?.let { target ->
        val freshOrders = ordersBySession[target.id].orEmpty()
        SessionOrdersDialog(
            strings = strings,
            currency = currency,
            session = target,
            deviceCode = devicesById[target.deviceId]?.code ?: "#${target.deviceId}",
            orders = freshOrders,
            products = data.products,
            onDismiss = { ordersTarget = null },
            onAddOrder = { productId, qty -> onAddOrder(target.id, productId, qty) },
            onRemoveOrder = { orderId -> onRemoveOrder(orderId) }
        )
    }

    transferTarget?.let { target ->
        val currentDev = devicesById[target.deviceId]
        val candidates = availableDevices.filter { it.id != target.deviceId }
        TransferDeviceDialog(
            strings = strings,
            currency = currency,
            session = target,
            currentDevice = currentDev,
            availableTargets = candidates,
            onDismiss = { transferTarget = null },
            onConfirmTransfer = { targetDevId ->
                onTransferDevice(target.id, targetDevId)
                transferTarget = null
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
        val orders = ordersBySession[target.id].orEmpty()
        val ordersTotal = orders.sumOf { it.totalDzd }
        val totalDurationMs = (target.carriedMinutes * 60L + snap.billableSeconds) * 1000L
        EndSessionCheckoutDialog(
            strings = strings,
            currency = currency,
            session = target,
            customers = data.customers,
            currentSegmentPlayCost = snap.currentCostDzd,
            previousPlayCost = target.carriedCostDzd,
            orders = orders,
            ordersTotal = ordersTotal,
            durationHms = SessionBillingEngine.formatDurationHms(totalDurationMs),
            canApplyDiscount = canApplyDiscount,
            onDismiss = { checkoutTarget = null },
            onConfirm = { discount, method, printThermal, debtCustomerId ->
                onEndAndPay(target.id, discount, method, printThermal, debtCustomerId)
                checkoutTarget = null
            }
        )
    }
}

@Composable
private fun SessionOrdersDialog(
    strings: AppStrings,
    currency: String,
    session: SessionEntity,
    deviceCode: String,
    orders: List<SessionOrderEntity>,
    products: List<ProductEntity>,
    onDismiss: () -> Unit,
    onAddOrder: (Long, Int) -> Unit,
    onRemoveOrder: (Long) -> Unit
) {
    var search by remember { mutableStateOf("") }
    val activeProducts = remember(products, search) {
        products.filter { p ->
            p.active && (search.isBlank() || p.name.contains(search, true) || p.barcode.contains(search, true))
        }
    }
    val ordersTotal = orders.sumOf { it.totalDzd }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = {
            Column {
                Text("${strings.ordersLabel} · $deviceCode", color = TextPrimary, fontWeight = FontWeight.Bold)
                Text(
                    "${session.customerNameSnapshot} · ${ArenaFormatters.formatDzd(ordersTotal, currency)}",
                    style = MonoTextStyle.copy(fontSize = 12.sp, color = AccentCyanBright)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (orders.isNotEmpty()) {
                    Text(strings.ordersLabel, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 135.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(orders, key = { it.id }) { order ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = BgSecondary,
                                border = BorderStroke(1.dp, AccentViolet.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "${order.quantity}× ${order.itemName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            ArenaFormatters.formatDzd(order.totalDzd, currency),
                                            style = MonoTextStyle.copy(fontSize = 11.sp, color = StatusSuccess)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onRemoveOrder(order.id) },
                                        modifier = Modifier.testTag("remove_order_btn_${order.id}")
                                    ) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = strings.delete,
                                            tint = StatusDanger,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = BorderSubtle)
                }

                ArenaTextField(search, { search = it }, strings.search, leadingIcon = Icons.Default.Search)
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = 220.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(activeProducts, key = { it.id }) { p ->
                        val outOfStock = p.quantity <= 0
                        Surface(
                            onClick = { if (!outOfStock) onAddOrder(p.id, 1) },
                            enabled = !outOfStock,
                            shape = RoundedCornerShape(10.dp),
                            color = if (outOfStock) BgSecondary.copy(alpha = 0.5f) else BgSecondary,
                            border = BorderStroke(1.dp, if (outOfStock) BorderSubtle else AccentCyan.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        p.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (outOfStock) TextMuted else TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${strings.quantity}: ${ArenaFormatters.formatNumber(p.quantity)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (outOfStock) StatusDanger else TextSecondary
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        ArenaFormatters.formatDzd(p.sellingPriceDzd, currency),
                                        style = MonoTextStyle.copy(fontSize = 12.sp, color = if (outOfStock) TextMuted else AccentCyanBright)
                                    )
                                    Icon(
                                        Icons.Default.AddCircle,
                                        contentDescription = strings.addOrder,
                                        tint = if (outOfStock) TextMuted else StatusSuccess,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = AccentViolet)
            ) { Text(strings.close, color = TextPrimary) }
        }
    )
}

@Composable
private fun TransferDeviceDialog(
    strings: AppStrings,
    currency: String,
    session: SessionEntity,
    currentDevice: DeviceEntity?,
    availableTargets: List<DeviceEntity>,
    onDismiss: () -> Unit,
    onConfirmTransfer: (Long) -> Unit
) {
    var selectedTargetId by remember { mutableStateOf(availableTargets.firstOrNull()?.id) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text(strings.transferDevice, color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "${session.customerNameSnapshot} · ${currentDevice?.code ?: "#${session.deviceId}"} (${ArenaFormatters.formatDzd(session.hourlyRateDzd, currency)}/h)",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                if (availableTargets.isEmpty()) {
                    Text(strings.noAvailableDevices, style = MaterialTheme.typography.bodyMedium, color = StatusWarning)
                } else {
                    Text(strings.selectTargetDevice, style = MaterialTheme.typography.labelMedium, color = AccentCyanBright)
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(availableTargets, key = { it.id }) { dev ->
                            val selected = selectedTargetId == dev.id
                            Surface(
                                onClick = { selectedTargetId = dev.id },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) AccentVioletSoft else BgSecondary,
                                border = BorderStroke(
                                    if (selected) 1.5.dp else 1.dp,
                                    if (selected) AccentCyanBright else BorderSubtle
                                ),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "${dev.code} · ${dev.name}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            strings.deviceTypeLabel(dev.type),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                    Text(
                                        "${ArenaFormatters.formatDzd(dev.hourlyRateDzd, currency)}/h",
                                        style = MonoTextStyle.copy(
                                            fontSize = 12.sp,
                                            color = if (selected) AccentCyanBright else StatusSuccess
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = selectedTargetId != null,
                onClick = { selectedTargetId?.let(onConfirmTransfer) },
                colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
                modifier = Modifier.testTag("confirm_transfer_btn")
            ) { Text(strings.confirm, color = BgPrimary, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel, color = TextSecondary) }
        }
    )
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
                                FilterChip(selected = paymentMethod == PaymentMethod.DEBT, onClick = { paymentMethod = PaymentMethod.DEBT }, label = { Text(strings.paymentDebt) })
                            }
                            if (paymentMethod == PaymentMethod.DEBT && selectedCustomerId == null) {
                                Text(strings.selectCustomerForDebt, style = MaterialTheme.typography.bodySmall, color = StatusWarning)
                            }
                        }
                        Text(
                            text = "${strings.total}: ${ArenaFormatters.formatExactDzd(previewPrice, currency)}",
                            style = MonoTextStyle.copy(fontSize = 14.sp, color = if (paymentMethod == PaymentMethod.DEBT) StatusWarning else StatusSuccess)
                        )
                    }
                }
            }
        },
        confirmButton = {
            val needsCustomer = sessionType == SessionType.PREPAID && paymentMethod == PaymentMethod.DEBT && selectedCustomerId == null
            Button(
                enabled = selectedDeviceId != null && !needsCustomer,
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
    customers: List<CustomerEntity>,
    currentSegmentPlayCost: Double,
    previousPlayCost: Double,
    orders: List<SessionOrderEntity>,
    ordersTotal: Double,
    durationHms: String,
    canApplyDiscount: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Double, PaymentMethod, Boolean, Long?) -> Unit
) {
    var discountText by remember { mutableStateOf("0") }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var debtCustomerId by remember { mutableStateOf(session.customerId) }
    val totalPlay = SessionBillingEngine.roundTo2Decimals(previousPlayCost + currentSegmentPlayCost)
    val unpaidPlay = if (session.isPaid) 0.0 else totalPlay
    val grossDue = SessionBillingEngine.roundTo2Decimals(unpaidPlay + ordersTotal)
    val discount = if (canApplyDiscount) SessionBillingEngine.roundTo2Decimals((discountText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, grossDue)) else 0.0
    val due = SessionBillingEngine.roundTo2Decimals((grossDue - discount).coerceAtLeast(0.0))
    val needsCustomerForDebt = grossDue > 0.0 && method == PaymentMethod.DEBT && debtCustomerId == null

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text(strings.endSession, color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${session.customerNameSnapshot} · $durationHms", style = MonoTextStyle.copy(fontSize = 13.sp, color = TextSecondary))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = BgSecondary,
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (previousPlayCost > 0.0) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(strings.previousPlayCost, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Text(ArenaFormatters.formatExactDzd(previousPlayCost, currency), style = MonoTextStyle.copy(fontSize = 12.sp, color = TextPrimary))
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(strings.playCostLabel, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text(
                                if (session.isPaid) "PAID" else ArenaFormatters.formatExactDzd(currentSegmentPlayCost, currency),
                                style = MonoTextStyle.copy(fontSize = 12.sp, color = if (session.isPaid) AccentCyanBright else TextPrimary)
                            )
                        }
                        if (orders.isNotEmpty()) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${strings.ordersLabel} (${orders.sumOf { it.quantity }})", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Text(ArenaFormatters.formatExactDzd(ordersTotal, currency), style = MonoTextStyle.copy(fontSize = 12.sp, color = AccentVioletBright))
                            }
                        }
                        if (discount > 0.0) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(strings.discount, style = MaterialTheme.typography.bodySmall, color = StatusWarning)
                                Text("-${ArenaFormatters.formatExactDzd(discount, currency)}", style = MonoTextStyle.copy(fontSize = 12.sp, color = StatusWarning))
                            }
                        }
                    }
                }
                if (canApplyDiscount && grossDue > 0.0) {
                    ArenaTextField(discountText, { discountText = it.filter(Char::isDigit) }, "${strings.discount} ($currency)")
                }
                if (grossDue > 0.0) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = method == PaymentMethod.CASH,
                            onClick = { method = PaymentMethod.CASH },
                            label = { Text(strings.paymentCash) },
                            modifier = Modifier.testTag("session_pay_cash_chip")
                        )
                        FilterChip(
                            selected = method == PaymentMethod.DEBT,
                            onClick = { method = PaymentMethod.DEBT },
                            label = { Text(strings.paymentDebt) },
                            modifier = Modifier.testTag("session_pay_debt_chip")
                        )
                    }
                    if (method == PaymentMethod.DEBT && session.customerId == null) {
                        Text(
                            strings.selectCustomerForDebt,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (debtCustomerId == null) StatusWarning else AccentCyanBright
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(customers, key = { it.id }) { c ->
                                FilterChip(
                                    selected = debtCustomerId == c.id,
                                    onClick = { debtCustomerId = c.id },
                                    label = { Text(c.fullName, maxLines = 1) }
                                )
                            }
                        }
                    }
                }
                Text(
                    text = if (due <= 0.0 && session.isPaid && orders.isEmpty())
                        "PAID (${ArenaFormatters.formatExactDzd(session.prepaidAmountDzd, currency)})"
                    else "${strings.total}: ${ArenaFormatters.formatExactDzd(due, currency)}",
                    style = MonoTextStyle.copy(
                        fontSize = 18.sp,
                        color = if (method == PaymentMethod.DEBT && grossDue > 0.0) StatusWarning else StatusSuccess
                    )
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (grossDue > 0.0) {
                    OutlinedButton(
                        enabled = !needsCustomerForDebt,
                        onClick = { onConfirm(discount, method, true, debtCustomerId) },
                        border = BorderStroke(1.dp, if (needsCustomerForDebt) BorderSubtle else AccentCyanBright),
                        modifier = Modifier.height(48.dp).testTag("pay_and_print_btn")
                    ) {
                        Icon(Icons.Default.Print, null, tint = if (needsCustomerForDebt) TextMuted else AccentCyanBright, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.payAndPrint, color = if (needsCustomerForDebt) TextMuted else AccentCyanBright, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
                Button(
                    enabled = !needsCustomerForDebt,
                    onClick = { onConfirm(discount, method, false, debtCustomerId) },
                    colors = ButtonDefaults.buttonColors(containerColor = if (method == PaymentMethod.DEBT && grossDue > 0.0) StatusWarning else StatusSuccess),
                    modifier = Modifier.height(48.dp).testTag("confirm_end_session_btn")
                ) { Text(strings.confirm, color = BgPrimary, fontWeight = FontWeight.Bold) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel, color = TextSecondary) } }
    )
}
