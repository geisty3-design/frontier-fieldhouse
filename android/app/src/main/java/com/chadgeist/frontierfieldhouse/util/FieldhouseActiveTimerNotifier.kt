package com.chadgeist.frontierfieldhouse.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.chadgeist.frontierfieldhouse.MainActivity
import com.chadgeist.frontierfieldhouse.R
import java.util.concurrent.TimeUnit

/**
 * Frontier Fieldhouse v4.0.0 Active Field Timer Status-Bar Chronometer & Pocket-Expiry Notifier:
 *  - Posts an immediate live countdown chronometer notification on the Pixel lock screen / shade
 *    for 30-Minute GTSS Lightning Holds and Klondike Warming Rotation Clocks.
 *  - Schedules a WorkManager OneTimeWorkRequest so a high-priority expiry alert fires when the
 *    timer completes while the phone is tucked in a parka pocket.
 */
class ActiveFieldTimerExpiryWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val kind = inputData.getString("timer_kind") ?: "thunder"
        val minutes = inputData.getInt("duration_min", 30)
        FieldhouseActiveTimerNotifier.postTimerExpiredAlert(
            context = applicationContext,
            kind = kind,
            durationMinutes = minutes
        )
        return Result.success()
    }
}

object FieldhouseActiveTimerNotifier {
    private const val TIMER_CHANNEL_ID = "frontier_fieldhouse_active_timers"
    private const val NOTIF_ID_THUNDER = 8401
    private const val NOTIF_ID_KLONDIKE = 8402
    private const val WORK_THUNDER = "ffh_v4_thunder_expiry"
    private const val WORK_KLONDIKE = "ffh_v4_klondike_expiry"

    private fun ensureChannel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(TIMER_CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                TIMER_CHANNEL_ID,
                "Active GTSS Thunder & Klondike Timers",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Live lock-screen countdowns and expiry alerts for GTSS 30m Thunder Holds and Klondike Warming Rotations."
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildOpenAppPendingIntent(context: Context, reqCode: Int): PendingIntent {
        return PendingIntent.getActivity(
            context,
            reqCode,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun startThunderHoldNotification(context: Context, startedEpochMs: Long) {
        runCatching {
            ensureChannel(context)
            val expiresAt = startedEpochMs + 30L * 60_000L
            val delayMs = (expiresAt - System.currentTimeMillis()).coerceAtLeast(1_000L)

            if (FieldhouseReminderScheduler.hasNotificationPermission(context)) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val notif = NotificationCompat.Builder(context, TIMER_CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_qs_thunder)
                    .setContentTitle("⚡ 30-Min GTSS Lightning Hold Active")
                    .setContentText("Hold outdoor program under shelter — tap any new thunder clap to reset 30:00.")
                    .setWhen(expiresAt)
                    .setUsesChronometer(true)
                    .setChronometerCountDown(true)
                    .setOngoing(false)
                    .setTimeoutAfter(delayMs)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setContentIntent(buildOpenAppPendingIntent(context, 8411))
                    .build()
                nm.notify(NOTIF_ID_THUNDER, notif)
            }

            val data = Data.Builder()
                .putString("timer_kind", "thunder")
                .putInt("duration_min", 30)
                .build()
            val req = OneTimeWorkRequestBuilder<ActiveFieldTimerExpiryWorker>()
                .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                .setInputData(data)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_THUNDER,
                ExistingWorkPolicy.REPLACE,
                req
            )
        }
    }

    fun startKlondikeRotationNotification(
        context: Context,
        startedEpochMs: Long,
        durationMinutes: Int
    ) {
        runCatching {
            ensureChannel(context)
            val safeMin = durationMinutes.coerceIn(5, 120)
            val expiresAt = startedEpochMs + safeMin * 60_000L
            val delayMs = (expiresAt - System.currentTimeMillis()).coerceAtLeast(1_000L)

            if (FieldhouseReminderScheduler.hasNotificationPermission(context)) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val notif = NotificationCompat.Builder(context, TIMER_CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_qs_fieldhouse)
                    .setContentTitle("🔥 ${safeMin}m Klondike Cold-Weather Rotation")
                    .setContentText("HMSR cold-exposure timer active — alert fires when warming rotation is due.")
                    .setWhen(expiresAt)
                    .setUsesChronometer(true)
                    .setChronometerCountDown(true)
                    .setTimeoutAfter(delayMs)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setContentIntent(buildOpenAppPendingIntent(context, 8412))
                    .build()
                nm.notify(NOTIF_ID_KLONDIKE, notif)
            }

            val data = Data.Builder()
                .putString("timer_kind", "klondike")
                .putInt("duration_min", safeMin)
                .build()
            val req = OneTimeWorkRequestBuilder<ActiveFieldTimerExpiryWorker>()
                .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                .setInputData(data)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_KLONDIKE,
                ExistingWorkPolicy.REPLACE,
                req
            )
        }
    }

    fun postTimerExpiredAlert(context: Context, kind: String, durationMinutes: Int) {
        if (!FieldhouseReminderScheduler.hasNotificationPermission(context)) return
        runCatching {
            ensureChannel(context)
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val isKlondike = kind == "klondike"
            val title = if (isKlondike) {
                "🔥 Klondike ${durationMinutes}m Warming Rotation DUE"
            } else {
                "✓ 30-Minute GTSS Thunder Hold Complete"
            }
            val body = if (isKlondike) {
                "Rotate station judges and queued patrol sleds through the nearest HMSR warming tent & hot broth station."
            } else {
                "30 minutes elapsed since last thunder/lightning — verify clear sky before resuming outdoor program."
            }
            val notif = NotificationCompat.Builder(context, TIMER_CHANNEL_ID)
                .setSmallIcon(if (isKlondike) R.drawable.ic_qs_fieldhouse else R.drawable.ic_qs_thunder)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setAutoCancel(true)
                .setContentIntent(buildOpenAppPendingIntent(context, if (isKlondike) 8414 else 8413))
                .build()
            nm.notify(if (isKlondike) NOTIF_ID_KLONDIKE else NOTIF_ID_THUNDER, notif)
        }
    }
}
