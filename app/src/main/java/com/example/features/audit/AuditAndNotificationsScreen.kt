package com.example.features.audit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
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
fun NotificationsScreen(
    strings: AppStrings,
    data: CyberArenaDataState,
    onBack: () -> Unit,
    onMarkRead: (Long) -> Unit,
    onMarkAllRead: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(BgPrimary)) {
        SubScreenHeader(
            title = strings.notifications,
            onBack = onBack,
            trailing = {
                TextButton(onClick = onMarkAllRead) {
                    Text(strings.markAllRead, color = AccentCyanBright, fontSize = 12.sp)
                }
            }
        )
        if (data.notifications.isEmpty()) {
            EmptyStateView(Icons.Default.Notifications, strings.noData)
        } else {
            LazyColumn(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 32.dp)
            ) {
                items(data.notifications, key = { it.id }) { n ->
                    val color = when {
                        n.kind.contains("EXPIRED") -> StatusDanger
                        n.kind.contains("EXPIRING") || n.kind.contains("LOW_STOCK") -> StatusWarning
                        else -> AccentCyanBright
                    }
                    ArenaCard(
                        onClick = { onMarkRead(n.id) },
                        borderColor = if (n.isRead) BorderSubtle else color.copy(alpha = 0.6f)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(n.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, modifier = Modifier.weight(1f))
                            if (!n.isRead) StatusPill("NEW", color, dot = true)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(n.message, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text(ArenaFormatters.formatDateTime24(n.createdAt, strings.language), style = MonoTextStyle.copy(fontSize = 10.sp, color = TextMuted))
                    }
                }
            }
        }
    }
}

@Composable
fun AuditLogsScreen(
    strings: AppStrings,
    data: CyberArenaDataState,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(BgPrimary)) {
        SubScreenHeader(strings.auditLogs, onBack, subtitle = "${data.auditLogs.size} events")
        if (data.auditLogs.isEmpty()) {
            EmptyStateView(Icons.Default.Security, strings.noData)
        } else {
            LazyColumn(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 32.dp)
            ) {
                items(data.auditLogs, key = { it.id }) { log ->
                    ArenaCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(log.action, style = MonoTextStyle.copy(fontSize = 12.sp, color = AccentCyanBright))
                            Text(log.usernameSnapshot, style = MonoTextStyle.copy(fontSize = 11.sp, color = AccentVioletBright))
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(log.details, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        Text("${log.entityType} · ${ArenaFormatters.formatDateTime24(log.createdAt, strings.language)}", style = MonoTextStyle.copy(fontSize = 10.sp, color = TextMuted))
                    }
                }
            }
        }
    }
}
