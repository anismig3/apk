package com.example.features.more

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.localization.AppStrings
import com.example.core.repository.AuthSession
import com.example.ui.components.ArenaCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.*
import com.example.viewmodel.AppRoute

private data class MenuModuleItem(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val color: Color,
    val badge: String? = null,
    val onClick: () -> Unit
)

@Composable
fun MoreMenuScreen(
    strings: AppStrings,
    auth: AuthSession,
    unreadAlerts: Int,
    lowStockCount: Int,
    debtorsCount: Int = 0,
    onNavigate: (AppRoute) -> Unit,
    onOpenDebts: () -> Unit,
    onLogout: () -> Unit
) {
    val modules = listOf(
        MenuModuleItem("customers", strings.customers, Icons.Default.People, AccentCyanBright) { onNavigate(AppRoute.CUSTOMERS) },
        MenuModuleItem("debts", strings.debts, Icons.Default.AccountBalanceWallet, StatusDanger, badge = if (debtorsCount > 0) "$debtorsCount" else null) { onOpenDebts() },
        MenuModuleItem("inventory", strings.inventory, Icons.Default.Inventory2, StatusWarning, badge = if (lowStockCount > 0) "$lowStockCount" else null) { onNavigate(AppRoute.INVENTORY) },
        MenuModuleItem("finance", strings.finance, Icons.Default.Payments, StatusSuccess) { onNavigate(AppRoute.FINANCE) },
        MenuModuleItem("reservations", strings.reservations, Icons.Default.EventAvailable, AccentVioletBright) { onNavigate(AppRoute.RESERVATIONS) },
        MenuModuleItem("employees", strings.employees, Icons.Default.Badge, AccentCyan) { onNavigate(AppRoute.EMPLOYEES) },
        MenuModuleItem("maintenance", strings.maintenance, Icons.Default.Build, StatusWarning) { onNavigate(AppRoute.MAINTENANCE) },
        MenuModuleItem("reports", strings.reports, Icons.Default.Assessment, AccentVioletBright) { onNavigate(AppRoute.REPORTS) },
        MenuModuleItem("notifications", strings.notifications, Icons.Default.Notifications, StatusDanger, badge = if (unreadAlerts > 0) "$unreadAlerts" else null) { onNavigate(AppRoute.NOTIFICATIONS) },
        MenuModuleItem("audit_logs", strings.auditLogs, Icons.Default.Security, TextSecondary) { onNavigate(AppRoute.AUDIT_LOGS) },
        MenuModuleItem("settings", strings.settings, Icons.Default.Settings, AccentCyanBright) { onNavigate(AppRoute.SETTINGS) }
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(BgPrimary),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(strings.moreTitle, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            Spacer(Modifier.height(6.dp))
            ArenaCard(borderColor = AccentViolet.copy(alpha = 0.4f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(auth.user.fullName, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                        Text("@${auth.user.username} · ${strings.roleDisplay(auth.role.code)}", style = MaterialTheme.typography.bodySmall, color = AccentCyanBright)
                    }
                    StatusPill(strings.standaloneBadge, AccentVioletBright)
                }
            }
        }

        items(modules.chunked(2)) { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { mod ->
                    ArenaCard(
                        modifier = Modifier.weight(1f).testTag("more_tile_${mod.key}"),
                        onClick = mod.onClick,
                        borderColor = mod.color.copy(alpha = 0.25f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(mod.color.copy(alpha = 0.14f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(mod.icon, contentDescription = mod.label, tint = mod.color, modifier = Modifier.size(22.dp))
                            }
                            if (mod.badge != null) {
                                StatusPill(mod.badge, StatusDanger, dot = false)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(mod.label, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1)
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = onLogout,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("logout_button"),
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, StatusDanger.copy(alpha = 0.6f))
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, null, tint = StatusDanger)
                Spacer(Modifier.width(8.dp))
                Text(strings.logout, color = StatusDanger, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
