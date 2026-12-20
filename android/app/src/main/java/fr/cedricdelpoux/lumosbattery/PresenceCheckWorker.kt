package fr.cedricdelpoux.lumosbattery

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

object Presence {
    /** A light is on when it was seen after the last LOST and recently enough, off otherwise. */
    fun isPresent(light: Light, now: Long): Boolean =
        light.lastSeenAt > light.lostAt && now - light.lastSeenAt < LIGHT_GONE_AFTER_MS

    fun anyPresent(lights: List<Light>, now: Long): Boolean = lights.any { isPresent(it, now) }

    /** Called on every detection and level: refreshes the report when needed and arms the "gone" check. */
    suspend fun onDetection(context: Context) {
        val lights = LightStore.sessionSnapshot(context)
        if (lights.any { it.level != null }) {
            val needsPin = !Notifier.isReportShown(context) || !Notifier.isReportOngoing(context)
            // Always refresh right after a level; a plain detection only repins or updates the count.
            if (needsPin || lights.any { it.readAt >= it.lastSeenAt } || Notifier.reportTitle(context) != Notifier.title(lights)) {
                Notifier.showReport(context, lights, ongoing = true)
            }
        }
        scheduleNextExpiry(context, lights)
    }

    /** A light went off: refresh the report, dismissible once none is left. */
    suspend fun refreshReport(context: Context) {
        val lights = LightStore.sessionSnapshot(context)
        if (lights.none { it.level != null }) return
        Notifier.showReport(context, lights, ongoing = anyPresent(lights, System.currentTimeMillis()))
        scheduleNextExpiry(context, lights)
    }

    /** Arms a check for the moment the next light turns off. */
    fun scheduleNextExpiry(context: Context, lights: List<Light>) {
        val now = System.currentTimeMillis()
        val next = lights.filter { isPresent(it, now) }.minOfOrNull { it.lastSeenAt + LIGHT_GONE_AFTER_MS - now } ?: return
        val request = OneTimeWorkRequestBuilder<PresenceCheckWorker>()
            .setInitialDelay(next + 1000, TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork("presence-check", ExistingWorkPolicy.REPLACE, request)
    }
}

class PresenceCheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        Presence.refreshReport(applicationContext)
        return Result.success()
    }
}
