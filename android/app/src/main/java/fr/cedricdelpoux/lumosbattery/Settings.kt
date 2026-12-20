package fr.cedricdelpoux.lumosbattery

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

data class Settings(
    val lowBatteryAlert: Boolean = false,
    val lowBatteryThreshold: Int = DEFAULT_ALERT_THRESHOLD,
)

private val Context.settingsStore by preferencesDataStore("settings")
private val ALERT_KEY = booleanPreferencesKey("lowBatteryAlert")
private val THRESHOLD_KEY = intPreferencesKey("lowBatteryThreshold")

object SettingsStore {
    suspend fun get(context: Context): Settings {
        val prefs = context.settingsStore.data.first()
        return Settings(
            lowBatteryAlert = prefs[ALERT_KEY] ?: false,
            lowBatteryThreshold = prefs[THRESHOLD_KEY] ?: DEFAULT_ALERT_THRESHOLD,
        )
    }

    suspend fun set(context: Context, lowBatteryAlert: Boolean?, lowBatteryThreshold: Int?) {
        context.settingsStore.edit { prefs ->
            lowBatteryAlert?.let { prefs[ALERT_KEY] = it }
            lowBatteryThreshold?.let { prefs[THRESHOLD_KEY] = it.coerceIn(5, 50) }
        }
    }
}
