package com.example.features.dashboard

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.localization.AppStrings
import com.example.core.localization.ArenaFormatters
import com.example.core.model.DeviceStatus
import com.example.core.repository.AuthSession
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.AppRoute
import com.example.viewmodel.CyberArenaDataState
import java.util.Calendar

@Composable
fun DashboardScreen(
    strings: AppStrings,
    businessName: String,
    currency: String,
    auth: AuthSession,
    data: CyberArenaDataState,
    nowMs: Long,
    onNavigate: (AppRoute) -> Unit,
    onLogout: () -> Unit
) {
    var profileMenuOpen by remember { mutableStateOf(false) }

    val startOfToday = remember(nowMs / 60_000L) {
        Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val todayRevenue = remember(data.transactions, startOfToday) {
        data.transactions.filter { it.createdAt >= startOfToday }.sumOf { it.totalDzd }
    }
    val todayExpenses = remember(data.expenses, startOfToday) {
        data.expenses.filter { it.createdAt >= startOfToday }.sumOf { it.amountDzd }
    }
    val netProfit = todayRevenue - todayExpenses
    val availableCount = data.devices.count { it.status == DeviceStatus.AVAILABLE.name }
    val occupiedCount = data.devices.count { it.status == DeviceStatus.OCCUPIED.name }

    val sevenDayBars = remember(data.transactions, startOfToday) {
        val dayMs = 24 * 3_600_000L
        val cal = Calendar.getInstance()
        (6 downTo 0).map { offset ->
            val dayStart = startOfToday - offset * dayMs
            val dayEnd = dayStart + dayMs
            cal.timeInMillis = dayStart
            val label = "%02d/%02d".format(cal.get(Calendar.DAY_OF_MONTH), cal.get(Calendar.MONTH) + 1)
            val total = data.transactions.filter { it.createdAt in dayStart until dayEnd }.sumOf { it.totalDzd }
            BarDatum(label = label, value = total)
        }
    }

    val hourlyActivity = remember(data.sessions) {
        val buckets = IntArray(24)
        val cal = Calendar.getInstance()
        data.sessions.forEach { s ->
            cal.timeInMillis = s.startedAtMs
            buckets[cal.get(Calendar.HOUR_OF_DAY)]++
        }
        buckets.toList()
    }

    val topDevices = remember(data.sessions, data.devices) {
        val devMap = data.devices.associateBy { it.id }
        data.sessions.groupingBy { it.deviceId }.eachCount()
            .entries.sortedByDescending { it.value }.take(4)
            .mapNotNull { (id, count) -> devMap[id]?.let { it.code to count } }
    }
    val maxDeviceSessions = (topDevices.maxOfOrNull { it.second } ?: 1).toFloat()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BgPrimary),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Header Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(CardSurface)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_arena_hero),
                    contentDescription = businessName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(152.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(BgPrimary.copy(alpha = 0.92f), BgPrimary.copy(alpha = 0.55f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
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
                            Image(
                                painter = painterResource(id = R.drawable.cyber_arena_icon),
                                contentDescription = strings.appTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp))
                            )
                            Column {
                                Text(
                                    text = businessName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = ArenaFormatters.formatDateTime24(nowMs, strings.language),
                                    style = MonoTextStyle.copy(fontSize = 11.sp, color = TextSecondary)
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box {
                                IconButton(
                                    onClick = { onNavigate(AppRoute.NOTIFICATIONS) },
                                    modifier = Modifier.testTag("dashboard_notifications_btn")
                                ) {
                                    Icon(Icons.Default.Notifications, contentDescription = strings.notifications, tint = TextPrimary)
                                }
                                if (data.unreadNotifications > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(top = 8.dp, end = 8.dp)
                                            .size(16.dp)
                                            .background(StatusDanger, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = data.unreadNotifications.coerceAtMost(9).toString(),
                                            color = TextPrimary,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            Box {
                                IconButton(
                                    onClick = { profileMenuOpen = true },
                                    modifier = Modifier.testTag("dashboard_profile_btn")
                                ) {
                                    Icon(Icons.Default.AccountCircle, contentDescription = auth.user.fullName, tint = AccentCyanBright)
                                }
                                DropdownMenu(
                                    expanded = profileMenuOpen,
                                    onDismissRequest = { profileMenuOpen = false },
                                    containerColor = CardSurfaceElevated
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(auth.user.fullName, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                                                Text(strings.roleDisplay(auth.role.code), color = AccentCyanBright, style = MaterialTheme.typography.bodySmall)
                                            }
                                        },
                                        onClick = { profileMenuOpen = false }
                                    )
                                    HorizontalDivider(color = BorderSubtle)
                                    DropdownMenuItem(
                                        text = { Text(strings.settings, color = TextPrimary) },
                                        leadingIcon = { Icon(Icons.Default.Settings, null, tint = TextSecondary) },
                                        onClick = {
                                            profileMenuOpen = false
                                            onNavigate(AppRoute.SETTINGS)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(strings.logout, color = StatusDanger) },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.Logout, null, tint = StatusDanger) },
                                        onClick = {
                                            profileMenuOpen = false
                                            onLogout()
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(text = strings.standaloneBadge, color = AccentCyanBright)
                        StatusPill(
                            text = "${auth.user.username.uppercase()} · ${strings.roleDisplay(auth.role.code)}",
                            color = AccentVioletBright,
                            dot = false
                        )
                    }
                }
            }
        }

        // Quick Actions Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.quickActions, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    item { QuickActionChip(strings.startSession, Icons.Default.PlayArrow, AccentViolet) { onNavigate(AppRoute.SESSIONS) } }
                    item { QuickActionChip(strings.newSale, Icons.Default.PointOfSale, AccentCyan) { onNavigate(AppRoute.CASHIER) } }
                    item { QuickActionChip(strings.addCustomer, Icons.Default.PersonAdd, StatusSuccess) { onNavigate(AppRoute.CUSTOMERS) } }
                    item { QuickActionChip(strings.addExpense, Icons.Default.ReceiptLong, StatusWarning) { onNavigate(AppRoute.FINANCE) } }
                    item { QuickActionChip(strings.viewDevices, Icons.Default.Computer, AccentVioletBright) { onNavigate(AppRoute.DEVICES) } }
                }
            }
        }

        // 6 KPI Grid (2 columns x 3 rows)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiTile(
                        label = strings.todayRevenue,
                        value = ArenaFormatters.formatDzd(todayRevenue, currency),
                        icon = Icons.Default.TrendingUp,
                        accent = StatusSuccess,
                        modifier = Modifier.weight(1f)
                    )
                    KpiTile(
                        label = strings.netProfit,
                        value = ArenaFormatters.formatDzd(netProfit, currency),
                        icon = Icons.Default.AccountBalanceWallet,
                        accent = if (netProfit >= 0) AccentCyanBright else StatusDanger,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiTile(
                        label = strings.activeSessions,
                        value = data.openSessions.size.toString(),
                        icon = Icons.Default.Timer,
                        accent = AccentVioletBright,
                        modifier = Modifier.weight(1f)
                    )
                    KpiTile(
                        label = strings.todayExpenses,
                        value = ArenaFormatters.formatDzd(todayExpenses, currency),
                        icon = Icons.Default.MoneyOff,
                        accent = StatusWarning,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiTile(
                        label = strings.availableDevices,
                        value = "$availableCount / ${data.devices.size}",
                        icon = Icons.Default.CheckCircle,
                        accent = StatusSuccess,
                        modifier = Modifier.weight(1f)
                    )
                    KpiTile(
                        label = strings.occupiedDevices,
                        value = "$occupiedCount / ${data.devices.size}",
                        icon = Icons.Default.DesktopWindows,
                        accent = AccentVioletBright,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Revenue Last 7 Days Chart
        item {
            ArenaCard {
                SectionHeader(strings.revenueLast7Days, strings.reports) { onNavigate(AppRoute.REPORTS) }
                Spacer(Modifier.height(6.dp))
                BarMetricChart(data = sevenDayBars)
            }
        }

        // Hourly Activity & Top Devices
        item {
            ArenaCard {
                Text(strings.hourlyActivity, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(10.dp))
                HourlyLineChart(hourlyCounts = hourlyActivity)
            }
        }

        if (topDevices.isNotEmpty()) {
            item {
                ArenaCard {
                    Text(strings.topDevices, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        topDevices.forEach { (code, count) ->
                            HorizontalUtilizationBar(
                                label = code,
                                valueText = "$count sessions",
                                fraction = count / maxDeviceSessions
                            )
                        }
                    }
                }
            }
        }

        // Recent Activity
        item {
            SectionHeader(strings.recentActivity, strings.finance) { onNavigate(AppRoute.FINANCE) }
        }
        val recentTxs = data.transactions.take(5)
        if (recentTxs.isEmpty()) {
            item { EmptyStateView(Icons.Default.History, strings.noData) }
        } else {
            items(recentTxs, key = { it.id }) { tx ->
                ArenaCard {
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
                                    .size(38.dp)
                                    .background(
                                        if (tx.transactionType == "POS_SALE") AccentCyanSoft else AccentVioletSoft,
                                        RoundedCornerShape(10.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (tx.transactionType == "POS_SALE") Icons.Default.ShoppingBag else Icons.Default.SportsEsports,
                                    contentDescription = tx.transactionType,
                                    tint = if (tx.transactionType == "POS_SALE") AccentCyanBright else AccentVioletBright,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Column {
                                Text(tx.receiptNumber, style = MonoTextStyle.copy(fontSize = 13.sp, color = TextPrimary))
                                Text(
                                    text = "${tx.paymentMethod} · ${ArenaFormatters.formatTime24(tx.createdAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        Text(
                            text = "+${ArenaFormatters.formatDzd(tx.totalDzd, currency)}",
                            style = MonoTextStyle.copy(fontSize = 13.sp, color = StatusSuccess)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionChip(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = CardSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = TextPrimary, maxLines = 1)
        }
    }
}
