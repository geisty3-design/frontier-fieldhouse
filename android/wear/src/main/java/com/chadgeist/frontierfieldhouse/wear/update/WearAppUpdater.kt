package com.chadgeist.frontierfieldhouse.wear.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.chadgeist.frontierfieldhouse.wear.BuildConfig
import com.chadgeist.frontierfieldhouse.wear.data.WearFieldhouseStore
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class WearReleaseUpdateInfo(
    val tagName: String,
    val versionClean: String,
    val releaseNotes: String,
    val watchApkDownloadUrl: String,
    val htmlUrl: String,
    val isNewer: Boolean
)

object WearAppUpdater {

    const val DEFAULT_REPO = "geisty3-design/frontier-fieldhouse"
    private const val PREFS_NAME = "ffh_wear_ota_updater_v421"
    private const val KEY_AUTO_CHECK = "auto_check_enabled"
    private const val KEY_LAST_CHECK_MS = "last_auto_check_ms"
    private const val KEY_PENDING_TAG = "pending_update_tag"
    private const val KEY_BEAMED_TAG = "beamed_apk_tag"
    private const val KEY_LAST_STATUS = "last_install_status"

    fun isAutoCheckEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_AUTO_CHECK, true)

    fun setAutoCheckEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_CHECK, enabled)
            .apply()
        WearFieldhouseStore.notifyExternalChange(context)
    }

    fun getLastAutoCheckEpochMs(context: Context): Long =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_LAST_CHECK_MS, 0L)

    fun shouldRunAutoCheckNow(
        context: Context,
        nowEpochMs: Long = System.currentTimeMillis(),
        intervalMs: Long = 6L * 3600_000L
    ): Boolean = isAutoCheckEnabled(context) && (nowEpochMs - getLastAutoCheckEpochMs(context) >= intervalMs)

    fun markAutoCheckedNow(context: Context, nowEpochMs: Long = System.currentTimeMillis()) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_LAST_CHECK_MS, nowEpochMs)
            .apply()
    }

    fun getPendingUpdateTag(context: Context): String? =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PENDING_TAG, null)
            ?.takeIf { it.isNotBlank() && isRemoteVersionNewer(it, BuildConfig.VERSION_NAME) }

    fun setPendingUpdateTag(context: Context, tagName: String?) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PENDING_TAG, tagName.orEmpty())
            .apply()
        WearFieldhouseStore.notifyExternalChange(context)
    }

    fun getBeamedApkTag(context: Context): String? =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_BEAMED_TAG, null)
            ?.takeIf { it.isNotBlank() }

    fun markBeamedApkReady(context: Context, incomingTag: String?) {
        val tag = incomingTag?.takeIf { it.isNotBlank() } ?: "Latest"
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BEAMED_TAG, tag)
            .putString(KEY_LAST_STATUS, "📲 Received $tag APK from Pixel 10 — tap Install")
            .apply()
        WearFieldhouseStore.notifyExternalChange(context)
    }

    fun clearStagedUpdate(context: Context) {
        runCatching { getStagedWatchApkFile(context).delete() }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PENDING_TAG, "")
            .putString(KEY_BEAMED_TAG, "")
            .apply()
    }

    fun getLastInstallStatus(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LAST_STATUS, "Ready · Auto-checks GitHub & Phone Beam")
            .orEmpty()

    fun setLastInstallStatus(context: Context, status: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_STATUS, status)
            .apply()
        WearFieldhouseStore.notifyExternalChange(context)
    }

    fun getStagedWatchApkFile(context: Context): File {
        val dir = File(context.cacheDir, "wear_updates").apply { mkdirs() }
        return File(dir, "FrontierFieldhouse-pixelwatch4.apk")
    }

    fun hasValidStagedApk(context: Context): Boolean {
        val file = getStagedWatchApkFile(context)
        return isValidApkFile(file)
    }

    fun isValidApkFile(file: File): Boolean {
        if (!file.exists() || file.length() < 16_384L) return false
        return runCatching {
            FileInputStream(file).use { fis ->
                val b0 = fis.read()
                val b1 = fis.read()
                b0 == 0x50 && b1 == 0x4B // ZIP / APK magic header "PK"
            }
        }.getOrDefault(false)
    }

    fun canInstallPackagesOnWatch(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun selectWatchApkUrlFromAssets(assets: JSONArray?): String {
        if (assets == null) return ""
        var wearFallback = ""
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name", "")
            val lower = name.lowercase()
            if (lower.endsWith(".apk")) {
                val url = asset.optString("browser_download_url", "")
                if (lower.contains("pixelwatch")) {
                    return url
                } else if (lower.contains("wear") && wearFallback.isBlank()) {
                    wearFallback = url
                }
            }
        }
        return wearFallback
    }

    fun isRemoteVersionNewer(remote: String, current: String): Boolean {
        val rParts = remote.removePrefix("v").removePrefix("V").split(".", "-").mapNotNull { it.toIntOrNull() }
        val cParts = current.removePrefix("v").removePrefix("V").split(".", "-").mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    fun checkLatestWatchRelease(
        repoSlug: String = DEFAULT_REPO,
        currentVersion: String = BuildConfig.VERSION_NAME
    ): Result<WearReleaseUpdateInfo> = runCatching {
        val cleanedRepo = repoSlug.trim().removePrefix("https://github.com/").trim('/')
        val apiUrl = "https://api.github.com/repos/$cleanedRepo/releases/latest"
        val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "FrontierFieldhouse-WearOS/$currentVersion")
        }
        val body = try {
            if (conn.responseCode !in 200..299) {
                throw IllegalStateException("GitHub API HTTP ${conn.responseCode}")
            }
            BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
        } finally {
            conn.disconnect()
        }

        val json = JSONObject(body)
        val tagName = json.optString("tag_name", "v${BuildConfig.VERSION_NAME}")
        val remoteVer = tagName.removePrefix("v").removePrefix("V").trim()
        val notes = json.optString("body", "").take(240)
        val htmlUrl = json.optString("html_url", "https://github.com/$cleanedRepo/releases")
        val watchApkUrl = selectWatchApkUrlFromAssets(json.optJSONArray("assets"))

        WearReleaseUpdateInfo(
            tagName = tagName,
            versionClean = remoteVer,
            releaseNotes = notes,
            watchApkDownloadUrl = watchApkUrl,
            htmlUrl = htmlUrl,
            isNewer = isRemoteVersionNewer(remoteVer, currentVersion) && watchApkUrl.isNotBlank()
        )
    }

    fun downloadWatchApkToCache(
        context: Context,
        downloadUrl: String,
        onProgress: (Int) -> Unit
    ): Result<File> = runCatching {
        require(downloadUrl.isNotBlank()) { "No Pixel Watch 4 .apk found on release." }
        val targetFile = getStagedWatchApkFile(context)
        val tempFile = File(targetFile.parentFile, "FrontierFieldhouse-pixelwatch4.apk.part")

        val conn = (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 12000
            readTimeout = 25000
            setRequestProperty("User-Agent", "FrontierFieldhouse-WearUpdater")
        }
        try {
            if (conn.responseCode !in 200..299) {
                throw IllegalStateException("Download HTTP ${conn.responseCode}")
            }
            val total = conn.contentLengthLong
            var downloaded = 0L
            conn.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buf = ByteArray(8 * 1024)
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        output.write(buf, 0, read)
                        downloaded += read
                        if (total > 0) {
                            onProgress(((downloaded * 100) / total).toInt().coerceIn(0, 100))
                        }
                    }
                }
            }
            check(isValidApkFile(tempFile)) { "Downloaded file is incomplete or invalid." }
            if (targetFile.exists()) targetFile.delete()
            check(tempFile.renameTo(targetFile)) { "Unable to stage downloaded watch APK." }
            onProgress(100)
            targetFile
        } finally {
            conn.disconnect()
        }
    }

    fun installApkViaSession(context: Context, apkFile: File = getStagedWatchApkFile(context)): Result<String> = runCatching {
        require(isValidApkFile(apkFile)) { "No staged watch APK ready yet." }

        if (!canInstallPackagesOnWatch(context)) {
            // Try opening unknown-sources settings if exposed by this Wear OS build
            runCatching {
                val permIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(permIntent)
            }
            val hint = "Run 1-time ADB unlock: adb shell appops set ${context.packageName} REQUEST_INSTALL_PACKAGES allow"
            setLastInstallStatus(context, hint)
            throw IllegalStateException(hint)
        }

        val packageInstaller = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
        }
        val sessionId = packageInstaller.createSession(params)
        val session = packageInstaller.openSession(sessionId)
        var committed = false
        try {
            FileInputStream(apkFile).use { input ->
                session.openWrite("ffh_wear_ota", 0, apkFile.length()).use { output ->
                    input.copyTo(output)
                    session.fsync(output)
                }
            }

            val callbackIntent = Intent(context, WearUpdateStatusReceiver::class.java).apply {
                setPackage(context.packageName)
                putExtra("session_id", sessionId)
            }
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                sessionId,
                callbackIntent,
                flags
            )
            session.commit(pendingIntent.intentSender)
            committed = true
            setLastInstallStatus(context, "Prompting Wear OS installer...")
            "Installer launched on wrist"
        } finally {
            if (!committed) {
                runCatching { session.abandon() }
            }
            runCatching { session.close() }
        }
    }
}

class WearUpdateStatusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmIntent: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                if (confirmIntent != null) {
                    runCatching {
                        confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(confirmIntent)
                    }.onFailure { err ->
                        WearAppUpdater.setLastInstallStatus(context, "Confirm prompt failed: ${err.message}")
                    }
                }
            }

            PackageInstaller.STATUS_SUCCESS -> {
                WearAppUpdater.clearStagedUpdate(context)
                WearAppUpdater.setLastInstallStatus(context, "✓ Updated to v${BuildConfig.VERSION_NAME}")
                WearFieldhouseStore.refreshTileAndComplications(context)
            }

            else -> {
                val detail = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
                    ?.takeIf { it.isNotBlank() }
                    ?: "Status code $status"
                WearAppUpdater.setLastInstallStatus(context, "Install stopped: $detail")
            }
        }
    }
}

class WearPackageReplacedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            WearAppUpdater.clearStagedUpdate(context)
            WearAppUpdater.setLastInstallStatus(context, "✓ Watch updated to v${BuildConfig.VERSION_NAME}")
            WearFieldhouseStore.refreshTileAndComplications(context)
        }
    }
}
