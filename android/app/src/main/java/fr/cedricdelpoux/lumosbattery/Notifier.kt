package fr.cedricdelpoux.lumosbattery

import android.Manifest
import android.util.Log
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

object Notifier {
    private const val CHANNEL_ID = "low_battery"
    private const val REPORT_CHANNEL_ID = "battery_report"
    private const val REPORT_ID = 1
    private const val OFF_ALPHA = 90
    const val AGE_WORK = "report-age-refresh"

    fun notifyLow(context: Context, light: Light) {
        if (context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val manager = NotificationManagerCompat.from(context)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Low battery", NotificationManager.IMPORTANCE_HIGH),
        )
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_battery_warning)
            .setColor(batteryColor(light.level))
            .setContentTitle("Low battery")
            .setContentText("${light.name}: ${light.level}%")
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        manager.notify(light.address.hashCode(), notification)
    }

    fun isReportShown(context: Context): Boolean =
        context.getSystemService(NotificationManager::class.java).activeNotifications.any { it.id == REPORT_ID }

    fun isReportOngoing(context: Context): Boolean =
        context.getSystemService(NotificationManager::class.java).activeNotifications
            .any { it.id == REPORT_ID && it.notification.flags and Notification.FLAG_ONGOING_EVENT != 0 }

    fun reportTitle(context: Context): String? =
        context.getSystemService(NotificationManager::class.java).activeNotifications
            .firstOrNull { it.id == REPORT_ID }?.notification?.extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()

    fun title(lights: List<Light>): String =
        "Lumos: ${lights.count { Presence.isPresent(it, System.currentTimeMillis()) }} on"

    /** Posts or updates the single silent report listing every light of the current session; dismissible when not ongoing. */
    fun showReport(context: Context, lights: List<Light>, ongoing: Boolean) {
        if (lights.isEmpty()) return
        if (context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val manager = NotificationManagerCompat.from(context)
        manager.createNotificationChannel(
            NotificationChannel(REPORT_CHANNEL_ID, "Battery report", NotificationManager.IMPORTANCE_LOW).apply {
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
            },
        )
        val dismissed = PendingIntent.getBroadcast(
            context, 2, Intent(context, ReportDismissReceiver::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val open = PendingIntent.getActivity(
            context, 1,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val now = System.currentTimeMillis()
        val read = lights.filter { it.level != null }
        val (on, off) = read.partition { Presence.isPresent(it, now) }
        val title = title(lights)
        val lastRead = lights.maxOf { it.readAt }
        val notification = NotificationCompat.Builder(context, REPORT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_battery)
            .setContentTitle(title)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(collapsedView(context, on.sortedByBattery(), off.sortedByBattery()))
            .setCustomBigContentView(expandedView(context, on.sortedByBattery(), off.sortedByBattery(), lastRead, now))
            .setContentIntent(open)
            .setDeleteIntent(dismissed)
            .setOngoing(ongoing)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(true)
            .setWhen(lastRead.takeIf { it > 0 } ?: now)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .build()
        Log.d(LOG_TAG, "report posted: ongoing=$ongoing lights=${lights.size} on=${on.size} off=${off.size}")
        manager.notify(REPORT_ID, notification)
        scheduleAgeRefresh(context, now - lastRead)
    }

    /** Re-posts the report so its age text stays right: every minute under 1 h, 15 min under 24 h, then hourly. */
    fun scheduleAgeRefresh(context: Context, ageMs: Long) {
        val delayMin = when {
            ageMs < 60 * 60_000L -> 1L
            ageMs < 24 * 60 * 60_000L -> 15L
            else -> 60L
        }
        val request = OneTimeWorkRequestBuilder<ReportAgeWorker>()
            .setInitialDelay(delayMin, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(AGE_WORK, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancelAgeRefresh(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(AGE_WORK)
    }

    private fun batteryIconView(context: Context, level: Int, isOn: Boolean): RemoteViews =
        RemoteViews(context.packageName, R.layout.notification_icon).apply {
            setImageViewIcon(R.id.icon, Icon.createWithResource(context, batteryIcon(level)).setTint(batteryColor(level)))
            if (!isOn) setInt(R.id.icon, "setImageAlpha", OFF_ALPHA)
        }

    private fun collapsedView(context: Context, on: List<Light>, off: List<Light>): RemoteViews =
        RemoteViews(context.packageName, R.layout.notification_collapsed).apply {
            on.forEach { addView(R.id.icons, batteryIconView(context, it.level!!, true)) }
            off.forEach { addView(R.id.icons, batteryIconView(context, it.level!!, false)) }
        }

    private fun cellView(context: Context, light: Light, isOn: Boolean): RemoteViews =
        RemoteViews(context.packageName, R.layout.notification_cell).apply {
            val level = light.level!!
            setImageViewIcon(R.id.icon, Icon.createWithResource(context, batteryIcon(level)).setTint(batteryColor(level)))
            setTextViewText(R.id.name, light.name)
            setTextViewText(R.id.level, if (isOn) "$level%" else "$level% · Off")
            if (!isOn) setFloat(R.id.cell, "setAlpha", OFF_ALPHA / 255f)
        }

    private fun expandedView(
        context: Context, on: List<Light>, off: List<Light>, lastRead: Long, now: Long,
    ): RemoteViews =
        RemoteViews(context.packageName, R.layout.notification_expanded).apply {
            val cells = on.map { cellView(context, it, true) } + off.map { cellView(context, it, false) }
            cells.chunked(2).forEach { pair ->
                val row = RemoteViews(context.packageName, R.layout.notification_row)
                pair.forEach { row.addView(R.id.row, it) }
                if (pair.size == 1) row.addView(R.id.row, RemoteViews(context.packageName, R.layout.notification_cell_empty))
                addView(R.id.grid, row)
            }
            setTextViewText(R.id.age, if (lastRead > 0) agoText(now - lastRead) else "never")
        }

    private fun agoText(ms: Long): String {
        val minutes = ms / 60_000
        return when {
            minutes < 1 -> "just now"
            minutes < 60 -> "$minutes min ago"
            minutes < 60 * 24 -> "${minutes / 60} h ago"
            else -> "${minutes / (60 * 24)} d ago"
        }
    }
}

class ReportAgeWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (!Notifier.isReportShown(applicationContext)) return Result.success()
        Log.d(LOG_TAG, "report age refresh")
        val lights = LightStore.sessionSnapshot(applicationContext)
        if (lights.isNotEmpty()) {
            Notifier.showReport(applicationContext, lights, ongoing = Notifier.isReportOngoing(applicationContext))
        }
        return Result.success()
    }
}
