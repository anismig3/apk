package com.example.features.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import com.example.core.localization.AppStrings
import com.example.core.localization.ArenaFormatters
import com.example.core.model.AppLanguage
import com.example.core.model.BillingRounding
import com.example.core.preferences.ArenaUserPrefs
import com.example.ui.components.*
import com.example.ui.theme.*
import java.io.File

@Composable
fun SettingsScreen(
    strings: AppStrings,
    prefs: ArenaUserPrefs,
    canManageData: Boolean,
    backupFiles: List<File>,
    onBack: () -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onSaveSettings: (String, String, BillingRounding, Double, Boolean) -> Unit,
    onBackup: () -> Unit,
    onRestoreBackup: (File?) -> Unit,
    onWipeAllData: () -> Unit
) {
    var businessName by remember(prefs.businessName) { mutableStateOf(prefs.businessName) }
    var currency by remember(prefs.currency) { mutableStateOf(prefs.currency) }
    var rounding by remember(prefs.rounding) { mutableStateOf(prefs.rounding) }
    var minCharge by remember(prefs.minimumChargeDzd) { mutableStateOf(prefs.minimumChargeDzd.toInt().toString()) }
    var notifsEnabled by remember(prefs.notificationsEnabled) { mutableStateOf(prefs.notificationsEnabled) }

    var pendingRestoreFile by remember { mutableStateOf<File?>(null) }
    var showRestoreDialog by remember { mutableStateOf(false) }
    var showWipeDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(BgPrimary)) {
        SubScreenHeader(strings.settings, onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 36.dp)
        ) {
            // Language selector
            item {
                ArenaCard {
                    Text(strings.languageLabel, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = prefs.language == lang,
                                onClick = { onLanguageChange(lang) },
                                label = { Text(lang.label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Business Profile & Billing Rules
            item {
                ArenaCard {
                    Text(strings.businessName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(10.dp))
                    ArenaTextField(businessName, { businessName = it }, strings.businessName)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ArenaTextField(currency, { currency = it.uppercase().take(5) }, "Currency", modifier = Modifier.weight(1f))
                        ArenaTextField(minCharge, { minCharge = it.filter(Char::isDigit) }, strings.minCharge, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(strings.billingRounding, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(BillingRounding.entries) { r ->
                            FilterChip(selected = rounding == r, onClick = { rounding = r }, label = { Text(r.label) })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(strings.notifications, color = TextPrimary)
                        Switch(checked = notifsEnabled, onCheckedChange = { notifsEnabled = it })
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            onSaveSettings(
                                businessName,
                                currency,
                                rounding,
                                minCharge.toDoubleOrNull() ?: 50.0,
                                notifsEnabled
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_settings_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentViolet)
                    ) { Text(strings.save) }
                }
            }

            // Backup & Restore (Real JSON snapshot + atomic restore)
            item {
                ArenaCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${strings.backupJson} / ${strings.restoreJson}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        StatusPill("${backupFiles.size}", AccentCyanBright)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onBackup,
                            enabled = canManageData,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("create_backup_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentCyan)
                        ) {
                            Icon(Icons.Default.Backup, null, tint = BgPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.backupJson, color = BgPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                pendingRestoreFile = backupFiles.firstOrNull()
                                showRestoreDialog = true
                            },
                            enabled = canManageData && backupFiles.isNotEmpty(),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("restore_latest_backup_button"),
                            border = BorderStroke(1.dp, if (canManageData && backupFiles.isNotEmpty()) AccentCyanBright else BorderSubtle)
                        ) {
                            Icon(Icons.Default.Restore, null, tint = if (backupFiles.isNotEmpty()) AccentCyanBright else TextMuted, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.restoreJson, color = if (backupFiles.isNotEmpty()) AccentCyanBright else TextMuted, fontSize = 12.sp)
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(strings.backupListTitle, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Spacer(Modifier.height(6.dp))
                    if (backupFiles.isEmpty()) {
                        Text(strings.noBackupsFound, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            backupFiles.take(5).forEach { file ->
                                val sizeKb = (file.length() / 1024L).coerceAtLeast(1L)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = BgSecondary,
                                    border = BorderStroke(1.dp, BorderSubtle),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = canManageData) {
                                            pendingRestoreFile = file
                                            showRestoreDialog = true
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                file.name,
                                                style = MonoTextStyle.copy(fontSize = 11.sp, color = TextPrimary),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                "${ArenaFormatters.formatDateTime24(file.lastModified(), strings.language)} · $sizeKb KB",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextMuted
                                            )
                                        }
                                        if (canManageData) {
                                            Icon(Icons.Default.Restore, contentDescription = strings.restoreJson, tint = AccentCyanBright)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Danger Zone: Wipe All Data (Owner-only)
            if (canManageData) {
                item {
                    ArenaCard(borderColor = StatusDanger.copy(alpha = 0.6f), containerColor = StatusDanger.copy(alpha = 0.08f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.DeleteForever, contentDescription = null, tint = StatusDanger)
                            Text(strings.deleteAllData, style = MaterialTheme.typography.titleMedium, color = StatusDanger)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(strings.deleteAllConfirmDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { showWipeDialog = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("wipe_all_data_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = StatusDanger)
                        ) {
                            Icon(Icons.Default.Warning, null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.deleteAllData, color = TextPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Future Windows Edition Sync Notice
            item {
                ArenaCard(borderColor = AccentCyan.copy(alpha = 0.4f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Default.Lan, null, tint = AccentCyanBright)
                        Text(strings.desktopSyncTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Spacer(Modifier.height(6.dp))
                    StatusPill(strings.standaloneBadge, AccentCyanBright)
                    Spacer(Modifier.height(6.dp))
                    Text(strings.desktopSyncDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }
    }

    if (showRestoreDialog) {
        val target = pendingRestoreFile
        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            containerColor = CardSurface,
            title = { Text(strings.restoreJson, color = TextPrimary) },
            text = {
                Text(
                    target?.name ?: strings.noBackupsFound,
                    style = MonoTextStyle.copy(fontSize = 12.sp, color = TextSecondary)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRestoreDialog = false
                        onRestoreBackup(target)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentCyan)
                ) { Text(strings.confirm, color = BgPrimary, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreDialog = false }) { Text(strings.cancel, color = TextSecondary) }
            }
        )
    }

    if (showWipeDialog) {
        AlertDialog(
            onDismissRequest = { showWipeDialog = false },
            containerColor = CardSurface,
            icon = { Icon(Icons.Default.DeleteForever, contentDescription = null, tint = StatusDanger) },
            title = { Text(strings.deleteAllConfirmTitle, color = StatusDanger) },
            text = { Text(strings.deleteAllConfirmDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        showWipeDialog = false
                        onWipeAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusDanger),
                    modifier = Modifier.testTag("confirm_wipe_all_button")
                ) { Text(strings.deleteAllData, color = TextPrimary, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showWipeDialog = false }) { Text(strings.cancel, color = TextSecondary) }
            }
        )
    }
}

