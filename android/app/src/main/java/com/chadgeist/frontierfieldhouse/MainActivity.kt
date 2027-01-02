package com.chadgeist.frontierfieldhouse

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.chadgeist.frontierfieldhouse.data.FieldhouseRepository
import com.chadgeist.frontierfieldhouse.data.FieldhouseSeedAndCodec
import com.chadgeist.frontierfieldhouse.network.AppUpdater
import com.chadgeist.frontierfieldhouse.network.CloudSyncAccount
import com.chadgeist.frontierfieldhouse.network.CloudSyncManager
import com.chadgeist.frontierfieldhouse.ui.FrontierFieldhouseScreen
import com.chadgeist.frontierfieldhouse.ui.theme.FrontierFieldhouseTheme
import com.chadgeist.frontierfieldhouse.util.AutopilotUpdateScheduler
import com.chadgeist.frontierfieldhouse.util.FieldhouseReminderScheduler
import com.chadgeist.frontierfieldhouse.widget.FieldhouseWidgetProvider
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

class MainActivity : ComponentActivity() {

    companion object {
        const val ACTION_LOG_CONTACT = "com.chadgeist.frontierfieldhouse.ACTION_LOG_CONTACT"
        const val ACTION_VOICE_DEBRIEF = "com.chadgeist.frontierfieldhouse.ACTION_VOICE_DEBRIEF"
        const val ACTION_RULE_CHECKER = "com.chadgeist.frontierfieldhouse.ACTION_RULE_CHECKER"
        const val ACTION_RED_LANTERN = "com.chadgeist.frontierfieldhouse.ACTION_RED_LANTERN"
        const val ACTION_OLEY_RT_CHECKIN = "com.chadgeist.frontierfieldhouse.ACTION_OLEY_RT_CHECKIN"
        const val ACTION_GLOBAL_SEARCH = "com.chadgeist.frontierfieldhouse.ACTION_GLOBAL_SEARCH"
        private const val UI_PREFS = "frontier_fieldhouse_ui_prefs"
    }

    private var launchShortcutAction by mutableStateOf<String?>(null)
    private var incomingAuthUri by mutableStateOf<Uri?>(null)
    private var incomingNfcPayload by mutableStateOf<String?>(null)
    private var incomingSharedBean by mutableStateOf<com.chadgeist.frontierfieldhouse.model.CapturedBeanItemKt?>(null)
    private var incomingSharedGmailText by mutableStateOf<String?>(null)
    private var incomingEcosystemRaw by mutableStateOf<String?>(null)

    private fun extractEcosystemPacketFromIntent(intent: Intent?): String? {
        if (intent == null) return null
        val direct = intent.getStringExtra("ffh_ecosystem_packet")?.trim().orEmpty()
        if (direct.startsWith("FFH1|ECOSYSTEM|")) return direct
        val shared = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
        return shared.takeIf { it.startsWith("FFH1|ECOSYSTEM|") }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = FieldhouseRepository(applicationContext)
        val uiPrefs = getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE)
        launchShortcutAction = extractShortcutAction(intent)
        if (intent?.action == Intent.ACTION_VIEW && intent?.data?.scheme == "frontierfieldhouse") {
            incomingAuthUri = intent.data
        }
        com.chadgeist.frontierfieldhouse.util.FieldhouseV350Logic
            .extractPayloadFromNfcIntent(intent)?.let { incomingNfcPayload = it }
        val eco = extractEcosystemPacketFromIntent(intent)
        if (eco != null) {
            incomingEcosystemRaw = eco
        } else {
            val sharedGmail = com.chadgeist.frontierfieldhouse.util.FieldhouseGmailCalendarSync
                .extractSharedGmailTextFromIntent(intent)
            if (sharedGmail != null) {
                incomingSharedGmailText = sharedGmail
            } else {
                com.chadgeist.frontierfieldhouse.util.FieldhouseV380DreambeansLogic
                    .extractSharedBeanFromIntent(intent)?.let { incomingSharedBean = it }
            }
        }

        AutopilotUpdateScheduler.syncSchedule(
            applicationContext,
            AppUpdater.isAutoCheckEnabled(applicationContext)
        )
        FieldhouseReminderScheduler.syncSchedule(
            applicationContext,
            FieldhouseReminderScheduler.isRemindersEnabled(applicationContext)
        )
        FieldhouseWidgetProvider.refreshAllWidgets(applicationContext)

        setContent {
            val scope = rememberCoroutineScope()
            var appState by mutableStateOf(repository.loadState())
            var statusBanner by mutableStateOf<String?>(null)
            var themeMode by mutableStateOf(uiPrefs.getString("theme_mode", "pine") ?: "pine")
            var dynamicColor by mutableStateOf(uiPrefs.getBoolean("dynamic_color", false))
            var cloudAccount by mutableStateOf<CloudSyncAccount?>(
                CloudSyncManager.getConnectedAccount(applicationContext)
            )
            var cloudSyncBusy by mutableStateOf(false)
            var pendingPushJob by mutableStateOf<Job?>(null)
            val undoStack = androidx.compose.runtime.remember {
                androidx.compose.runtime.mutableStateListOf<com.chadgeist.frontierfieldhouse.model.FieldhouseState>()
            }

            // Live two-way Pixel Watch 4 Wearable Data Layer bridge
            androidx.compose.runtime.DisposableEffect(Unit) {
                com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge.pushStateToWatch(
                    applicationContext,
                    appState
                )
                val watchListener: (com.chadgeist.frontierfieldhouse.model.FieldhouseState, String) -> Unit =
                    { updatedFromWatch, watchMsg ->
                        runOnUiThread {
                            appState = updatedFromWatch
                            statusBanner = watchMsg
                        }
                    }
                com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge.registerInAppListener(watchListener)
                onDispose {
                    com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge.unregisterInAppListener(watchListener)
                }
            }

            fun runCloudSync(
                forcePushLocal: Boolean = false,
                pullCloudOnly: Boolean = false,
                announceResult: Boolean = false
            ) {
                if (CloudSyncManager.getConnectedAccount(applicationContext) == null) return
                scope.launch {
                    cloudSyncBusy = true
                    val outcome = CloudSyncManager.syncWorkspace(
                        context = applicationContext,
                        localState = appState,
                        forcePushLocal = forcePushLocal,
                        pullCloudOnly = pullCloudOnly
                    )
                    cloudSyncBusy = false
                    cloudAccount = CloudSyncManager.getConnectedAccount(applicationContext)
                    if (outcome.pulledFromCloud && outcome.updatedState != null) {
                        appState = repository.saveRemoteState(outcome.updatedState)
                        FieldhouseWidgetProvider.refreshAllWidgets(applicationContext)
                        com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge.pushStateToWatch(
                            applicationContext,
                            appState
                        )
                        statusBanner = outcome.message
                    } else if (announceResult) {
                        statusBanner = outcome.message
                    }
                }
            }

            // Handle incoming FFH1|ECOSYSTEM| packet from Frontier Activities Hub or Geist Command Center
            LaunchedEffect(incomingEcosystemRaw) {
                val raw = incomingEcosystemRaw ?: return@LaunchedEffect
                incomingEcosystemRaw = null
                val parsed = com.chadgeist.frontierfieldhouse.util.FieldhouseV390FlagshipLogic
                    .parseIncomingEcosystemPacket(raw)
                if (parsed != null) {
                    var next = appState
                    parsed.patrolCountUpdate?.let { upd ->
                        next = next.copy(
                            districtActivities = next.districtActivities.map { act ->
                                if (act.title.contains(upd.activityTitleContains, ignoreCase = true)) {
                                    act.copy(patrolCount = upd.patrolCount)
                                } else act
                            }
                        )
                    }
                    next = next.copy(
                        flagshipV390 = next.flagshipV390.copy(
                            lastEcosystemSyncStamp = LocalDate.now().toString()
                        )
                    )
                    appState = repository.saveState(next)
                    statusBanner = "Synced sibling app packet from ${parsed.sourceApp}"
                }
            }

            // Handle incoming frontierfieldhouse://auth deep link from Google Sign-In bridge
            LaunchedEffect(incomingAuthUri) {
                val uri = incomingAuthUri ?: return@LaunchedEffect
                incomingAuthUri = null
                val linked = CloudSyncManager.handleAuthDeepLink(applicationContext, uri)
                if (linked != null) {
                    cloudAccount = linked
                    statusBanner = "Linked Google Cloud Sync (${linked.email.ifBlank { linked.uid.take(8) }})"
                    runCloudSync(forcePushLocal = false, announceResult = true)
                }
            }

            val exportLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/json")
            ) { uri ->
                if (uri != null) {
                    try {
                        contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(FieldhouseSeedAndCodec.encodeToJson(appState).toByteArray())
                        }
                        statusBanner = "Exported Frontier Fieldhouse JSON backup"
                    } catch (_: Exception) {
                        statusBanner = "Could not write JSON backup file"
                    }
                }
            }

            val importLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    try {
                        val raw = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        if (!raw.isNullOrBlank()) {
                            val restored = FieldhouseSeedAndCodec.decodeFromJson(raw)
                            undoStack.add(0, appState)
                            if (undoStack.size > 8) undoStack.removeAt(undoStack.lastIndex)
                            appState = repository.saveState(restored)
                            FieldhouseWidgetProvider.refreshAllWidgets(applicationContext)
                            runCloudSync(forcePushLocal = true, announceResult = false)
                            statusBanner = "Restored JSON backup"
                        }
                    } catch (_: Exception) {
                        statusBanner = "Invalid JSON backup file"
                    }
                }
            }

            val templateExportLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/json")
            ) { uri ->
                if (uri != null) {
                    try {
                        val sanitized = com.chadgeist.frontierfieldhouse.util.FieldhouseCoachingAndReport
                            .buildSanitizedStarterTemplate(appState)
                        contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(FieldhouseSeedAndCodec.encodeToJson(sanitized).toByteArray())
                        }
                        statusBanner = "Exported sanitized starter template"
                    } catch (_: Exception) {
                        statusBanner = "Could not write starter template file"
                    }
                }
            }

            FrontierFieldhouseTheme(
                themeMode = themeMode,
                dynamicColor = dynamicColor,
            ) {
                FrontierFieldhouseScreen(
                    state = appState,
                    themeMode = themeMode,
                    dynamicColor = dynamicColor,
                    cloudAccount = cloudAccount,
                    cloudSyncBusy = cloudSyncBusy,
                    canUndo = undoStack.isNotEmpty(),
                    undoDepthCount = undoStack.size,
                    onUndo = {
                        if (undoStack.isNotEmpty()) {
                            val previous = undoStack.removeAt(0)
                            appState = repository.saveState(previous)
                            FieldhouseWidgetProvider.refreshAllWidgets(applicationContext)
                            com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge.pushStateToWatch(
                                applicationContext,
                                appState
                            )
                            statusBanner = "Undid last change"
                        }
                    },
                    onUndoSteps = { rawSteps ->
                        val count = rawSteps.coerceIn(1, undoStack.size.coerceAtLeast(1))
                        if (undoStack.isNotEmpty()) {
                            var restored = appState
                            repeat(minOf(count, undoStack.size)) {
                                restored = undoStack.removeAt(0)
                            }
                            appState = repository.saveState(restored)
                            FieldhouseWidgetProvider.refreshAllWidgets(applicationContext)
                            com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge.pushStateToWatch(
                                applicationContext,
                                appState
                            )
                            statusBanner = "Rolled back $count edit(s)"
                        }
                    },
                    onConnectCloudSync = {
                        CloudSyncManager.startSignInInBrowser(applicationContext)
                    },
                    onSyncCloudNow = {
                        runCloudSync(forcePushLocal = false, pullCloudOnly = false, announceResult = true)
                    },
                    onPullCloudToDevice = {
                        runCloudSync(forcePushLocal = false, pullCloudOnly = true, announceResult = true)
                    },
                    onPushDeviceToCloud = {
                        runCloudSync(forcePushLocal = true, pullCloudOnly = false, announceResult = true)
                    },
                    onDisconnectCloudSync = {
                        CloudSyncManager.signOut(applicationContext)
                        cloudAccount = null
                        statusBanner = "Disconnected Cloud Sync — local data preserved"
                    },
                    onResumeCloudPull = {
                        appState = repository.loadState()
                        runCloudSync(forcePushLocal = false, announceResult = false)
                    },
                    onCycleThemeMode = {
                        val order = listOf("pine", "campfire", "daylight")
                        val next = order[(order.indexOf(themeMode) + 1) % order.size]
                        themeMode = next
                        uiPrefs.edit().putString("theme_mode", next).apply()
                    },
                    onToggleDynamicColor = {
                        val next = !dynamicColor
                        dynamicColor = next
                        uiPrefs.edit().putBoolean("dynamic_color", next).apply()
                    },
                    shortcutAction = launchShortcutAction,
                    onConsumeShortcutAction = { launchShortcutAction = null },
                    incomingNfcPayload = incomingNfcPayload,
                    onConsumeNfcPayload = { incomingNfcPayload = null },
                    incomingSharedBean = incomingSharedBean,
                    onConsumeSharedBean = { incomingSharedBean = null },
                    incomingSharedGmailText = incomingSharedGmailText,
                    onConsumeSharedGmailText = { incomingSharedGmailText = null },
                    onUpdateState = { updated ->
                        undoStack.add(0, appState)
                        if (undoStack.size > 8) undoStack.removeAt(undoStack.lastIndex)
                        val logged = updated.copy(
                            season2Wave9Operations = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves6To9Logic
                                .appendRecentFieldEditLog(
                                    prev = updated.season2Wave9Operations,
                                    summaryLabel = "Field workspace saved (${java.time.LocalTime.now().withNano(0)})"
                                )
                        )
                        val saved = repository.saveState(logged)
                        appState = saved
                        com.chadgeist.frontierfieldhouse.util.FieldhouseV310Logic.saveSnapshotToVault(
                            context = applicationContext,
                            state = saved,
                            label = "Auto-Checkpoint",
                            autoThrottleMinutes = 30L
                        )
                        FieldhouseWidgetProvider.refreshAllWidgets(applicationContext)
                        com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge.pushStateToWatch(
                            applicationContext,
                            saved
                        )
                        if (cloudAccount != null) {
                            pendingPushJob?.cancel()
                            pendingPushJob = scope.launch {
                                delay(1200L)
                                CloudSyncManager.syncWorkspace(
                                    context = applicationContext,
                                    localState = saved,
                                    forcePushLocal = true
                                )
                                cloudAccount = CloudSyncManager.getConnectedAccount(applicationContext)
                            }
                        }
                    },
                    onExportBackup = {
                        exportLauncher.launch("frontier-fieldhouse-backup-${LocalDate.now()}.json")
                    },
                    onExportSanitizedTemplate = {
                        templateExportLauncher.launch("frontier-fieldhouse-starter-template.json")
                    },
                    onImportBackup = {
                        importLauncher.launch(arrayOf("application/json", "*/*"))
                    },
                    onResetDemoData = {
                        undoStack.add(0, appState)
                        if (undoStack.size > 8) undoStack.removeAt(undoStack.lastIndex)
                        val cleared = repository.resetToDemoSeed()
                        appState = cleared
                        FieldhouseWidgetProvider.refreshAllWidgets(applicationContext)
                        com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge.pushStateToWatch(
                            applicationContext,
                            cleared
                        )
                        runCloudSync(forcePushLocal = true, announceResult = false)
                        statusBanner = "Cleared all data — ready for your manual entries or Gmail/Calendar sync"
                    },
                    externalToast = statusBanner,
                    onClearExternalToast = { statusBanner = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        launchShortcutAction = extractShortcutAction(intent)
        if (intent.action == Intent.ACTION_VIEW && intent.data?.scheme == "frontierfieldhouse") {
            incomingAuthUri = intent.data
        }
        com.chadgeist.frontierfieldhouse.util.FieldhouseV350Logic
            .extractPayloadFromNfcIntent(intent)
            ?.let { incomingNfcPayload = it }
        val eco = extractEcosystemPacketFromIntent(intent)
        if (eco != null) {
            incomingEcosystemRaw = eco
        } else {
            val sharedGmail = com.chadgeist.frontierfieldhouse.util.FieldhouseGmailCalendarSync
                .extractSharedGmailTextFromIntent(intent)
            if (sharedGmail != null) {
                incomingSharedGmailText = sharedGmail
            } else {
                com.chadgeist.frontierfieldhouse.util.FieldhouseV380DreambeansLogic
                    .extractSharedBeanFromIntent(intent)
                    ?.let { incomingSharedBean = it }
            }
        }
    }

    private fun extractShortcutAction(intent: Intent?): String? {
        return when (intent?.action) {
            ACTION_LOG_CONTACT -> ACTION_LOG_CONTACT
            ACTION_VOICE_DEBRIEF -> ACTION_VOICE_DEBRIEF
            ACTION_RULE_CHECKER -> ACTION_RULE_CHECKER
            ACTION_RED_LANTERN -> ACTION_RED_LANTERN
            ACTION_OLEY_RT_CHECKIN -> ACTION_OLEY_RT_CHECKIN
            ACTION_GLOBAL_SEARCH -> ACTION_GLOBAL_SEARCH
            else -> null
        }
    }
}
