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
import com.example.core.printer.PairedPrinter
import com.example.ui.components.*
import com.example.ui.theme.*
import java.io.File

@Composable
fun SettingsScreen(
    strings: AppStrings,
    prefs: ArenaUserPrefs,
    canManageData: Boolean,
    backupFiles: List<File>,
    pairedPrinters: List<PairedPrinter>,
    printerLoading: Boolean,
    onBack: () -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onSaveSettings: (String, String, BillingRounding, Double, Boolean) -> Unit,
    onBackup: () -> Unit,
    onRestoreBackup: (File?) -> Unit,
    onWipeAllData: () -> Unit,
    onOpenGuide: () -> Unit,
    onTestNotification: () -> Unit,
    onRefreshPrinters: () -> Unit,
    onSelectPrinter: (PairedPrinter) -> Unit,
    onPaperWidthChange: (Int) -> Unit,
    onTestThermalPrint: () -> Unit,
    onAutoBackupToggle: (Boolean) -> Unit,
    onAppLockChange: (Boolean, Int) -> Unit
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

            // Replay Interactive App Guide
            item {
                val guideTitle = when (strings.language) {
                    AppLanguage.AR -> "دليل التطبيق التفاعلي"
                    AppLanguage.FR -> "Guide interactif"
                    AppLanguage.EN -> "Interactive App Guide"
                }
                val guideDesc = when (strings.language) {
                    AppLanguage.AR -> "أعد مشاهدة الشرح المتحرك لكل صفحات التطبيق"
                    AppLanguage.FR -> "Revoir la présentation animée de chaque écran"
                    AppLanguage.EN -> "Replay the animated walkthrough of every page"
                }
                val guideBtn = when (strings.language) {
                    AppLanguage.AR -> "عرض الجولة"
                    AppLanguage.FR -> "Lancer"
                    AppLanguage.EN -> "Open Tour"
                }
                ArenaCard(borderColor = AccentViolet.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AccentCyanBright)
                            Column {
                                Text(guideTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(guideDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = onOpenGuide,
                            colors = ButtonDefaults.buttonColors(containerColor = AccentViolet),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp).testTag("replay_guide_button")
                        ) {
                            Text(guideBtn, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
                            FilterChip(
                                selected = rounding == r,
                                onClick = { rounding = r },
                                label = { Text(strings.billingRoundingLabel(r)) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.notifications, color = TextPrimary)
                            Text(strings.notificationsPopupDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(checked = notifsEnabled, onCheckedChange = { notifsEnabled = it })
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onTestNotification,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("test_popup_notification_button"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, AccentCyanBright.copy(alpha = 0.65f))
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = AccentCyanBright, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.testNotification, color = AccentCyanBright, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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

            // Bluetooth Thermal Printer (58mm / 80mm ESC/POS)
            item {
                ArenaCard(borderColor = AccentCyan.copy(alpha = 0.4f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null, tint = AccentCyanBright)
                            Column {
                                Text(strings.thermalPrinter, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    text = if (prefs.printerName.isNotBlank()) "${prefs.printerName} (${prefs.printerPaperWidthMm}mm)"
                                    else strings.printerNotSelected,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (prefs.printerName.isNotBlank()) StatusSuccess else TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (prefs.printerAddress.isNotBlank()) {
                            StatusPill(strings.printerConnected, StatusSuccess)
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(strings.paperWidth, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(58, 80).forEach { w ->
                            FilterChip(
                                selected = prefs.printerPaperWidthMm == w,
                                onClick = { onPaperWidthChange(w) },
                                label = { Text("${w}mm") },
                                modifier = Modifier.testTag("paper_width_${w}mm")
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onRefreshPrinters,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("refresh_printers_btn"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, AccentCyanBright.copy(alpha = 0.6f))
                        ) {
                            Icon(Icons.Default.BluetoothSearching, null, tint = AccentCyanBright, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.refreshDevices, color = AccentCyanBright, fontSize = 12.sp, maxLines = 1)
                        }
                        Button(
                            onClick = onTestThermalPrint,
                            enabled = !printerLoading && prefs.printerAddress.isNotBlank(),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("test_thermal_print_btn"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentViolet)
                        ) {
                            if (printerLoading) {
                                CircularProgressIndicator(color = TextPrimary, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            } else {
                                Icon(Icons.Default.ReceiptLong, null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.testPrint, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }

                    if (pairedPrinters.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text(strings.pairedPrinters, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        Spacer(Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            pairedPrinters.forEach { printer ->
                                val isSelected = prefs.printerAddress == printer.address
                                Surface(
                                    onClick = { onSelectPrinter(printer) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) AccentVioletSoft else BgSecondary,
                                    border = BorderStroke(1.dp, if (isSelected) AccentCyanBright else BorderSubtle),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(printer.name, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                                            Text(ArenaFormatters.ltr(printer.address), style = MonoTextStyle.copy(fontSize = 10.sp, color = TextMuted))
                                        }
                                        Icon(
                                            if (isSelected) Icons.Default.CheckCircle else Icons.Default.Bluetooth,
                                            contentDescription = null,
                                            tint = if (isSelected) StatusSuccess else AccentCyanBright,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Spacer(Modifier.height(6.dp))
                        Text(strings.noPairedPrinters, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                }
            }

            // Auto-Backup & Optional App Lock
            item {
                ArenaCard(borderColor = AccentViolet.copy(alpha = 0.45f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = AccentVioletBright)
                        Text(strings.securityAndBackup, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.autoBackupDaily, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                            Text(strings.autoBackupDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            if (prefs.lastAutoBackupDay.isNotBlank()) {
                                Text(
                                    "${strings.lastAutoBackupLabel}: ${ArenaFormatters.ltr(prefs.lastAutoBackupDay)}",
                                    style = MonoTextStyle.copy(fontSize = 10.sp, color = StatusSuccess)
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = prefs.autoBackupEnabled,
                            onCheckedChange = onAutoBackupToggle,
                            modifier = Modifier.testTag("auto_backup_switch")
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = BorderSubtle)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.appLockTitle, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                            Text(strings.appLockDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = prefs.appLockEnabled,
                            onCheckedChange = { enabled -> onAppLockChange(enabled, prefs.appLockTimeoutSec) },
                            modifier = Modifier.testTag("app_lock_switch")
                        )
                    }
                    if (prefs.appLockEnabled) {
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                0 to strings.lockImmediate,
                                60 to strings.lock1Min,
                                300 to strings.lock5Min
                            ).forEach { (sec, label) ->
                                FilterChip(
                                    selected = prefs.appLockTimeoutSec == sec,
                                    onClick = { onAppLockChange(true, sec) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("lock_timeout_${sec}")
                                )
                            }
                        }
                    }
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

