package com.despiertaya.app.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

data class AppSettings(
    val onboardingDone: Boolean = false,
    val flashingEnabled: Boolean = true,
    val flashWarningShown: Boolean = false,
    /** Set when the awake check failed: the next real alarm is one level harder. */
    val punishmentPending: Boolean = false,
    /** Epoch day of the last low-battery notification, to avoid repeating it. */
    val lastBatteryWarningDay: Long = -1,
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val FLASHING_ENABLED = booleanPreferencesKey("flashing_enabled")
        val FLASH_WARNING_SHOWN = booleanPreferencesKey("flash_warning_shown")
        val PUNISHMENT_PENDING = booleanPreferencesKey("punishment_pending")
        val LAST_BATTERY_WARNING_DAY = longPreferencesKey("last_battery_warning_day")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { it.toSettings() }

    suspend fun current(): AppSettings = settings.first()

    private fun Preferences.toSettings() = AppSettings(
        onboardingDone = this[Keys.ONBOARDING_DONE] ?: false,
        flashingEnabled = this[Keys.FLASHING_ENABLED] ?: true,
        flashWarningShown = this[Keys.FLASH_WARNING_SHOWN] ?: false,
        punishmentPending = this[Keys.PUNISHMENT_PENDING] ?: false,
        lastBatteryWarningDay = this[Keys.LAST_BATTERY_WARNING_DAY] ?: -1,
    )

    suspend fun setOnboardingDone(done: Boolean) = context.dataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    suspend fun setFlashingEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.FLASHING_ENABLED] = enabled }
    suspend fun setFlashWarningShown() = context.dataStore.edit { it[Keys.FLASH_WARNING_SHOWN] = true }
    suspend fun setPunishmentPending(pending: Boolean) = context.dataStore.edit { it[Keys.PUNISHMENT_PENDING] = pending }
    suspend fun setLastBatteryWarningDay(day: Long) = context.dataStore.edit { it[Keys.LAST_BATTERY_WARNING_DAY] = day }

    /** Consumes a pending punishment atomically. Returns true if there was one. */
    suspend fun consumePunishment(): Boolean {
        var had = false
        context.dataStore.edit {
            had = it[Keys.PUNISHMENT_PENDING] ?: false
            it[Keys.PUNISHMENT_PENDING] = false
        }
        return had
    }

    suspend fun clear() = context.dataStore.edit { it.clear() }
}
