package com.example.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.AppLanguage
import com.example.core.model.BillingRounding
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.cyberArenaDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "cyber_arena_prefs"
)

data class ArenaUserPrefs(
    val language: AppLanguage = AppLanguage.FR,
    val currency: String = "DZD",
    val businessName: String = "CYBER ARENA ALGIERS",
    val rememberUsername: Boolean = true,
    val rememberedUsername: String = "owner",
    val rounding: BillingRounding = BillingRounding.EXACT_SECOND,
    val minimumChargeDzd: Double = 0.0,
    val notificationsEnabled: Boolean = true,
    val sessionExpiryAlerts: Boolean = true,
    val lowStockAlerts: Boolean = true,
    val scanBeepEnabled: Boolean = true,
    val hasSeenGuide: Boolean = false,
    // Thermal Bluetooth Printer
    val printerName: String = "",
    val printerAddress: String = "",
    val printerPaperWidthMm: Int = 58,
    // Auto Backup & Security Lock
    val autoBackupEnabled: Boolean = true,
    val lastAutoBackupDay: String = "",
    val appLockEnabled: Boolean = false,
    val appLockTimeoutSec: Int = 60
)

class AppPreferences(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val CURRENCY = stringPreferencesKey("currency")
        val BUSINESS_NAME = stringPreferencesKey("business_name")
        val REMEMBER_LOGIN = booleanPreferencesKey("remember_login")
        val REMEMBERED_USERNAME = stringPreferencesKey("remembered_username")
        val ROUNDING_STEP = intPreferencesKey("rounding_step")
        val MIN_CHARGE = doublePreferencesKey("min_charge_dzd")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val SESSION_ALERTS = booleanPreferencesKey("session_alerts")
        val LOW_STOCK_ALERTS = booleanPreferencesKey("low_stock_alerts")
        val SCAN_BEEP = booleanPreferencesKey("scan_beep_enabled")
        val HAS_SEEN_GUIDE = booleanPreferencesKey("has_seen_guide")
        val PRINTER_NAME = stringPreferencesKey("printer_name")
        val PRINTER_ADDRESS = stringPreferencesKey("printer_address")
        val PRINTER_WIDTH_MM = intPreferencesKey("printer_width_mm")
        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val LAST_AUTO_BACKUP_DAY = stringPreferencesKey("last_auto_backup_day")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val APP_LOCK_TIMEOUT_SEC = intPreferencesKey("app_lock_timeout_sec")
        val EXACT_SECOND_MIGRATED = booleanPreferencesKey("exact_second_v1_migrated")
    }

    val prefsFlow: Flow<ArenaUserPrefs> = context.cyberArenaDataStore.data.map { p ->
        ArenaUserPrefs(
            language = AppLanguage.fromCode(p[Keys.LANGUAGE]),
            currency = p[Keys.CURRENCY] ?: "DZD",
            businessName = p[Keys.BUSINESS_NAME] ?: "CYBER ARENA ALGIERS",
            rememberUsername = p[Keys.REMEMBER_LOGIN] ?: true,
            rememberedUsername = p[Keys.REMEMBERED_USERNAME] ?: "owner",
            rounding = BillingRounding.fromStep(p[Keys.ROUNDING_STEP] ?: 0),
            minimumChargeDzd = p[Keys.MIN_CHARGE] ?: 0.0,
            notificationsEnabled = p[Keys.NOTIFICATIONS_ENABLED] ?: true,
            sessionExpiryAlerts = p[Keys.SESSION_ALERTS] ?: true,
            lowStockAlerts = p[Keys.LOW_STOCK_ALERTS] ?: true,
            scanBeepEnabled = p[Keys.SCAN_BEEP] ?: true,
            hasSeenGuide = p[Keys.HAS_SEEN_GUIDE] ?: false,
            printerName = p[Keys.PRINTER_NAME] ?: "",
            printerAddress = p[Keys.PRINTER_ADDRESS] ?: "",
            printerPaperWidthMm = if ((p[Keys.PRINTER_WIDTH_MM] ?: 58) >= 80) 80 else 58,
            autoBackupEnabled = p[Keys.AUTO_BACKUP_ENABLED] ?: true,
            lastAutoBackupDay = p[Keys.LAST_AUTO_BACKUP_DAY] ?: "",
            appLockEnabled = p[Keys.APP_LOCK_ENABLED] ?: false,
            appLockTimeoutSec = p[Keys.APP_LOCK_TIMEOUT_SEC] ?: 60
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.cyberArenaDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setRememberLogin(remember: Boolean, username: String) {
        context.cyberArenaDataStore.edit {
            it[Keys.REMEMBER_LOGIN] = remember
            it[Keys.REMEMBERED_USERNAME] = if (remember) username else ""
        }
    }

    suspend fun updateBusinessSettings(
        businessName: String,
        currency: String,
        rounding: BillingRounding,
        minimumChargeDzd: Double,
        notificationsEnabled: Boolean
    ) {
        context.cyberArenaDataStore.edit {
            it[Keys.BUSINESS_NAME] = businessName.trim().ifEmpty { "CYBER ARENA" }
            it[Keys.CURRENCY] = currency.trim().ifEmpty { "DZD" }
            it[Keys.ROUNDING_STEP] = rounding.minutesStep
            it[Keys.MIN_CHARGE] = minimumChargeDzd.coerceAtLeast(0.0)
            it[Keys.NOTIFICATIONS_ENABLED] = notificationsEnabled
        }
    }

    suspend fun setScanBeepEnabled(enabled: Boolean) {
        context.cyberArenaDataStore.edit { it[Keys.SCAN_BEEP] = enabled }
    }

    suspend fun setHasSeenGuide(seen: Boolean) {
        context.cyberArenaDataStore.edit { it[Keys.HAS_SEEN_GUIDE] = seen }
    }

    suspend fun savePrinter(name: String, address: String, widthMm: Int) {
        context.cyberArenaDataStore.edit {
            it[Keys.PRINTER_NAME] = name
            it[Keys.PRINTER_ADDRESS] = address
            it[Keys.PRINTER_WIDTH_MM] = if (widthMm >= 80) 80 else 58
        }
    }

    suspend fun setPrinterPaperWidth(widthMm: Int) {
        context.cyberArenaDataStore.edit {
            it[Keys.PRINTER_WIDTH_MM] = if (widthMm >= 80) 80 else 58
        }
    }

    suspend fun setAutoBackupEnabled(enabled: Boolean) {
        context.cyberArenaDataStore.edit { it[Keys.AUTO_BACKUP_ENABLED] = enabled }
    }

    suspend fun setLastAutoBackupDay(dayKey: String) {
        context.cyberArenaDataStore.edit { it[Keys.LAST_AUTO_BACKUP_DAY] = dayKey }
    }

    suspend fun setAppLockSettings(enabled: Boolean, timeoutSec: Int) {
        context.cyberArenaDataStore.edit {
            it[Keys.APP_LOCK_ENABLED] = enabled
            it[Keys.APP_LOCK_TIMEOUT_SEC] = timeoutSec
        }
    }

    suspend fun ensureExactSecondDefault() {
        context.cyberArenaDataStore.edit { p ->
            if (p[Keys.EXACT_SECOND_MIGRATED] != true) {
                p[Keys.ROUNDING_STEP] = BillingRounding.EXACT_SECOND.minutesStep
                p[Keys.MIN_CHARGE] = 0.0
                p[Keys.EXACT_SECOND_MIGRATED] = true
            }
        }
    }
}
