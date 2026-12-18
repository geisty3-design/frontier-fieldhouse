package com.chadgeist.frontierfieldhouse.util

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.chadgeist.frontierfieldhouse.BuildConfig
import com.chadgeist.frontierfieldhouse.network.AppUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * Periodic 12-hour Wi-Fi background worker that silently checks GitHub Releases
 * for new signed Frontier Fieldhouse APK updates so updates are ready immediately on launch.
 */
class AutopilotUpdateWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        if (!AppUpdater.isAutoCheckEnabled(applicationContext)) {
            return@withContext Result.success()
        }
        val repo = AppUpdater.getSavedRepo(applicationContext)
        AppUpdater.checkLatestRelease(repo, BuildConfig.VERSION_NAME).onSuccess { info ->
            if (info.isNewer) {
                AppUpdater.setPendingBackgroundTag(applicationContext, info.tagName)
                if (AppUpdater.isAutoDownloadEnabled(applicationContext) && info.apkDownloadUrl.isNotBlank()) {
                    // Pre-stage the APK in cache over Wi-Fi so installation is instant on next launch
                    AppUpdater.downloadApkToCache(applicationContext, info.apkDownloadUrl) {}
                }
            } else {
                AppUpdater.setPendingBackgroundTag(applicationContext, null)
            }
        }
        Result.success()
    }
}

object AutopilotUpdateScheduler {

    private const val WORK_NAME = "frontier_fieldhouse_autopilot_wifi_ota"

    fun syncSchedule(context: Context, enabled: Boolean) {
        val wm = WorkManager.getInstance(context.applicationContext)
        if (!enabled) {
            wm.cancelUniqueWork(WORK_NAME)
            return
        }
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.UNMETERED)
            .setRequiresBatteryNotLow(true)
            .build()

        val req = PeriodicWorkRequestBuilder<AutopilotUpdateWorker>(12, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()

        wm.enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            req,
        )
    }
}
