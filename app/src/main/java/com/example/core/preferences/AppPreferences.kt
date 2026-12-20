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
    val rounding: BillingRounding = BillingRounding.FIVE_MINUTES,
    val minimumChargeDzd: Double = 50.0,
    val notificationsEnabled: Boolean = true,
    val sessionExpiryAlerts: Boolean = true,
    val lowStockAlerts: Boolean = true,
    val scanBeepEnabled: Boolean = true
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
    }

    val prefsFlow: Flow<ArenaUserPrefs> = context.cyberArenaDataStore.data.map { p ->
        ArenaUserPrefs(
            language = AppLanguage.fromCode(p[Keys.LANGUAGE]),
            currency = p[Keys.CURRENCY] ?: "DZD",
            businessName = p[Keys.BUSINESS_NAME] ?: "CYBER ARENA ALGIERS",
            rememberUsername = p[Keys.REMEMBER_LOGIN] ?: true,
            rememberedUsername = p[Keys.REMEMBERED_USERNAME] ?: "owner",
            rounding = BillingRounding.fromStep(p[Keys.ROUNDING_STEP] ?: 5),
            minimumChargeDzd = p[Keys.MIN_CHARGE] ?: 50.0,
            notificationsEnabled = p[Keys.NOTIFICATIONS_ENABLED] ?: true,
            sessionExpiryAlerts = p[Keys.SESSION_ALERTS] ?: true,
            lowStockAlerts = p[Keys.LOW_STOCK_ALERTS] ?: true,
            scanBeepEnabled = p[Keys.SCAN_BEEP] ?: true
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
}
