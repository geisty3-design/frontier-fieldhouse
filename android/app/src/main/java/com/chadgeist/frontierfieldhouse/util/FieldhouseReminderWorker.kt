package com.chadgeist.frontierfieldhouse.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.chadgeist.frontierfieldhouse.MainActivity
import com.chadgeist.frontierfieldhouse.R
import com.chadgeist.frontierfieldhouse.data.FieldhouseRepository
import com.chadgeist.frontierfieldhouse.model.FieldhouseDomainLogic
import com.chadgeist.frontierfieldhouse.model.FieldhouseState
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters
import java.util.concurrent.TimeUnit

class FieldhouseReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        if (!FieldhouseReminderScheduler.isRemindersEnabled(applicationContext)) {
            return Result.success()
        }

        val state = FieldhouseRepository(applicationContext).loadState()
        val prefs = applicationContext.getSharedPreferences(
            FieldhouseReminderScheduler.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        val today = LocalDate.now()
        val secondWed = today.withDayOfMonth(1)
            .with(TemporalAdjusters.dayOfWeekInMonth(2, DayOfWeek.WEDNESDAY))

        // 1. 2nd Wednesday Afternoon Pre-Roundtable Digest (ahead of 6:15 PM DC Huddle)
        if (today == secondWed && LocalTime.now().hour >= 13) {
            val monthKey = "${today.year}-${today.monthValue}"
            if (prefs.getString("last_rt_digest_month", "") != monthKey) {
                FieldhouseReminderScheduler.postPreRoundtableDigestNotification(
                    applicationContext,
                    state
                )
                prefs.edit().putString("last_rt_digest_month", monthKey).apply()
            }
        }

        // 2. Day-28 Unit Visit Nudge (throttled to at most once every 7 days)
        val lastNudgeEpochDay = prefs.getLong("last_day28_nudge_day", 0L)
        if (today.toEpochDay() - lastNudgeEpochDay >= 7L) {
            val overdueUnits = state.units.filter { u ->
                val latest = state.contacts
                    .filter { it.unitId == u.id }
                    .maxByOrNull { it.contactDate }
                    ?.contactDate
                val days = FieldhouseDomainLogic.daysSinceContact(latest, today)
                days == null || days >= 28L
            }
            if (overdueUnits.isNotEmpty()) {
                FieldhouseReminderScheduler.postOverdueUnitsNotification(
                    applicationContext,
                    overdueUnits.map { it.name }
                )
                prefs.edit().putLong("last_day28_nudge_day", today.toEpochDay()).apply()
            }
        }

        return Result.success()
    }
}

object FieldhouseReminderScheduler {
    const val PREFS_NAME = "frontier_fieldhouse_reminders"
    private const val WORK_NAME = "frontier_fieldhouse_offline_reminders"
    private const val CHANNEL_ID = "frontier_fieldhouse_reminders_channel"

    fun isRemindersEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean("reminders_enabled", true)
    }

    fun setRemindersEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean("reminders_enabled", enabled)
            .apply()
        syncSchedule(context, enabled)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun syncSchedule(context: Context, enabled: Boolean) {
        val wm = WorkManager.getInstance(context)
        if (!enabled) {
            wm.cancelUniqueWork(WORK_NAME)
            return
        }
        ensureChannel(context)
        val request = PeriodicWorkRequestBuilder<FieldhouseReminderWorker>(12, TimeUnit.HOURS)
            .build()
        wm.enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    private fun ensureChannel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Frontier Roundtable & Unit Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Offline reminders before 2nd Wednesday Roundtable and 28-day unit visit nudges"
        }
        nm.createNotificationChannel(channel)
    }

    fun postPreRoundtableDigestNotification(context: Context, state: FieldhouseState): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val currentCount = state.units.count { u ->
            val latest = state.contacts
                .filter { it.unitId == u.id }
                .maxByOrNull { it.contactDate }
                ?.contactDate
            val days = FieldhouseDomainLogic.daysSinceContact(latest)
            days != null && days < 25L
        }
        val unsynced = state.contacts.count { !it.syncedToMyScouting }
        val out = state.droppedYouthOutreach
        val body =
            "6:15 PM DC Huddle w/ Andy & Abby → 7:00 PM Frontier RT • " +
                "$currentCount/${state.units.size} units current (<25d) • " +
                "$unsynced unsynced my.scouting log(s) • " +
                "Dropped-youth outreach: ${out.totalContacted} families (${out.activePaidRenewalNeedsSync} paid sync, ${out.bouncedEmailsForPhoneText} bounced)."

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            615,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val logIntent = Intent(context, MainActivity::class.java).apply {
            action = MainActivity.ACTION_LOG_CONTACT
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val logPending = PendingIntent.getActivity(
            context,
            616,
            logIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_qs_fieldhouse)
            .setContentTitle("Tonight: Frontier Commissioner Huddle & Roundtable")
            .setContentText("$currentCount/6 Units Current • Tap for Andy & Abby rollup")
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openPending)
            .setAutoCancel(true)
            .addAction(0, "Log Visit", logPending)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(202701, notif)
        return true
    }

    fun postOverdueUnitsNotification(context: Context, unitNames: List<String>): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val joined = unitNames.joinToString(", ")
        val logIntent = Intent(context, MainActivity::class.java).apply {
            action = MainActivity.ACTION_LOG_CONTACT
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val logPending = PendingIntent.getActivity(
            context,
            617,
            logIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_qs_fieldhouse)
            .setContentTitle("Frontier Unit Touchpoint Nudge (28+ Days)")
            .setContentText("Due for check-in: $joined")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "Friendly Unit Commissioner reminder: $joined crossed 28+ days since last logged touchpoint. Tap to log a quick text, phone call, or visit."
                )
            )
            .setContentIntent(logPending)
            .setAutoCancel(true)
            .addAction(0, "+ Log Visit", logPending)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(202702, notif)
        return true
    }
}
