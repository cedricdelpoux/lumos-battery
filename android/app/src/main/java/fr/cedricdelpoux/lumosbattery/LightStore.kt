package fr.cedricdelpoux.lumosbattery

import android.bluetooth.le.ScanResult
import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class Light(
    val address: String,
    val name: String,
    val level: Int? = null,
    val firmware: String? = null,
    val readAt: Long = 0,
    val lastSeenAt: Long = 0,
    val lostAt: Long = 0,
    val lowNotified: Boolean = false,
    val dropTimes: List<Long> = emptyList(),
    val minutesPerPercent: Double? = null,
)

private val Context.dataStore by preferencesDataStore("lights")
private val LIGHTS_KEY = stringPreferencesKey("lights")
private val SESSION_KEY = longPreferencesKey("sessionStartedAt")
// Smallest number of lost percent that gives a stable minutes-per-percent estimate
private const val MIN_DROP_FOR_RATE = 3
private val json = Json { ignoreUnknownKeys = true }

object LightStore {
    private fun decode(raw: String?): List<Light> =
        raw?.let { runCatching { json.decodeFromString<List<Light>>(it) }.getOrNull() }
            ?: emptyList()

    fun lights(context: Context): Flow<List<Light>> =
        context.dataStore.data.map { decode(it[LIGHTS_KEY]) }

    private suspend fun update(context: Context, transform: (MutableList<Light>) -> Unit) {
        context.dataStore.edit { prefs ->
            val list = decode(prefs[LIGHTS_KEY]).toMutableList()
            transform(list)
            prefs[LIGHTS_KEY] = json.encodeToString(list)
        }
    }

    private fun MutableList<Light>.getOrCreate(address: String): Light =
        firstOrNull { it.address == address } ?: Light(address, "Light ${size + 1}").also { add(it) }

    private fun MutableList<Light>.replace(light: Light) {
        val index = indexOfFirst { it.address == light.address }
        if (index >= 0) this[index] = light else add(light)
    }

    /** Records a detection and starts a report session when needed. */
    suspend fun touch(context: Context, address: String, now: Long) {
        context.dataStore.edit { prefs ->
            val list = decode(prefs[LIGHTS_KEY]).toMutableList()
            val started = prefs[SESSION_KEY] ?: 0L
            val idle = started > 0 && isSessionIdle(list.filter { it.lastSeenAt >= started }, now)
            if (started == 0L || idle) {
                prefs[SESSION_KEY] = now
                Log.d(LOG_TAG, if (idle) "session reset: idle" else "session started")
            }
            val light = list.getOrCreate(address)
            // A new on-period restarts the drop window
            val cameOn = !Presence.isPresent(light, now)
            list.replace(light.copy(lastSeenAt = now, dropTimes = if (cameOn) emptyList() else light.dropTimes))
            prefs[LIGHTS_KEY] = json.encodeToString(list)
        }
    }

    private fun isSessionIdle(sessionLights: List<Light>, now: Long): Boolean =
        sessionLights.none { light ->
            val offSince = if (light.lostAt > light.lastSeenAt) light.lostAt else light.lastSeenAt + LIGHT_GONE_AFTER_MS
            now - offSince <= SESSION_IDLE_RESET_MS
        }

    /** Ends the report session (the user dismissed the notification). */
    suspend fun endSession(context: Context) {
        context.dataStore.edit { it[SESSION_KEY] = 0L }
        Log.d(LOG_TAG, "session ended: dismissed")
    }

    /** Lights detected since the report session started; empty when there is no session. */
    suspend fun sessionSnapshot(context: Context): List<Light> {
        val prefs = context.dataStore.data.first()
        val started = prefs[SESSION_KEY] ?: 0L
        if (started == 0L) return emptyList()
        return decode(prefs[LIGHTS_KEY]).filter { it.lastSeenAt >= started }
    }

    /** Records that the scanner lost these lights (switched off or out of range). */
    suspend fun markLost(context: Context, addresses: Collection<String>, now: Long) {
        update(context) { list ->
            for (address in addresses) {
                val light = list.firstOrNull { it.address == address } ?: continue
                list.replace(light.copy(lostAt = now, dropTimes = emptyList()))
            }
        }
    }

    /** Saves a level received in an advert and returns the light when a low-battery notification is due. */
    suspend fun saveLevel(context: Context, address: String, level: Int, now: Long, settings: Settings): Light? {
        var toNotify: Light? = null
        update(context) { list ->
            val light = list.getOrCreate(address)
            val low = settings.lowBatteryAlert && level < settings.lowBatteryThreshold
            val previous = light.level
            val recharged = previous != null && level > previous
            val lost = if (previous != null && level < previous) previous - level else 0
            val base = if (recharged) emptyList() else light.dropTimes
            // A drop since an older level (light just switched on) is not a timed step
            val continuous = now - light.readAt < LIGHT_GONE_AFTER_MS
            val added = when {
                base.isNotEmpty() -> lost
                continuous -> minOf(lost, 1)
                else -> 0
            }
            val dropTimes = (base + List(added) { now }).takeLast(RATE_WINDOW + 1)
            val updated = light.copy(
                dropTimes = dropTimes,
                minutesPerPercent = if (dropTimes.size > MIN_DROP_FOR_RATE) {
                    (dropTimes.last() - dropTimes.first()) / 60_000.0 / (dropTimes.size - 1)
                } else {
                    light.minutesPerPercent
                },
                level = level,
                readAt = now,
                lastSeenAt = maxOf(now, light.lastSeenAt),
                lowNotified = low,
            )
            if (low && !light.lowNotified) toNotify = updated
            list.replace(updated)
        }
        return toNotify
    }

    /** Saves the levels found in scan results and raises the low-battery alerts. */
    suspend fun saveLevels(context: Context, results: Collection<ScanResult>, now: Long) {
        val settings = SettingsStore.get(context)
        for (result in results) {
            val level = LumosAdvert.batteryLevel(result) ?: continue
            val address = result.device.address
            Log.d(LOG_TAG, "level $address $level")
            saveLevel(context, address, level, now, settings)?.let { Notifier.notifyLow(context, it) }
        }
    }

    /** Saves the firmware versions found in scan results, writing only when one changed. */
    suspend fun saveFirmwares(context: Context, results: Collection<ScanResult>) {
        val found = results.mapNotNull { r -> LumosAdvert.firmware(r)?.let { r.device.address to it } }.toMap()
        if (found.isEmpty()) return
        update(context) { list ->
            for ((address, firmware) in found) {
                val light = list.firstOrNull { it.address == address } ?: continue
                if (light.firmware != firmware) list.replace(light.copy(firmware = firmware))
            }
        }
    }

    suspend fun rename(context: Context, address: String, name: String) {
        update(context) { list ->
            val light = list.firstOrNull { it.address == address } ?: return@update
            list.replace(light.copy(name = name.trim().ifEmpty { light.name }))
        }
    }

    suspend fun forget(context: Context, address: String) {
        update(context) { list -> list.removeAll { it.address == address } }
    }

    suspend fun snapshot(context: Context): List<Light> = lights(context).first()
}
