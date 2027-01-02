package com.chadgeist.frontierfieldhouse.ui

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.CalendarContract
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.chadgeist.frontierfieldhouse.BuildConfig
import com.chadgeist.frontierfieldhouse.MainActivity
import com.chadgeist.frontierfieldhouse.R
import com.chadgeist.frontierfieldhouse.data.FieldhouseSeedAndCodec
import com.chadgeist.frontierfieldhouse.model.*
import com.chadgeist.frontierfieldhouse.network.AppUpdater
import com.chadgeist.frontierfieldhouse.network.CloudSyncAccount
import com.chadgeist.frontierfieldhouse.network.ReleaseUpdateInfo
import com.chadgeist.frontierfieldhouse.ui.components.*
import com.chadgeist.frontierfieldhouse.ui.theme.*
import com.chadgeist.frontierfieldhouse.util.AutopilotUpdateScheduler
import com.chadgeist.frontierfieldhouse.util.FieldhouseCoachingAndReport
import com.chadgeist.frontierfieldhouse.util.FieldhouseReminderScheduler
import com.chadgeist.frontierfieldhouse.util.QrCodeGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

data class AndroidQrSheetPayload(
    val isReport: Boolean,
    val title: String,
    val subtitle: String,
    val qrText: String,
    val fullText: String
)

data class ContactPrefillKt(
    val strengths: String,
    val goals: String,
    val followUp: String
)

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun sharePlainText(context: Context, subject: String, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(send, subject))
}

private fun openPixelCalendarEvent(
    context: Context,
    title: String,
    dateIso: String,
    description: String,
    location: String = "Frontier District"
) {
    runCatching {
        val date = LocalDate.parse(dateIso.trim())
        val startMs = date.atTime(18, 30).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val endMs = date.atTime(19, 30).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val calIntent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title)
            putExtra(CalendarContract.Events.DESCRIPTION, description)
            putExtra(CalendarContract.Events.EVENT_LOCATION, location)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMs)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMs)
        }
        context.startActivity(calIntent)
    }
}

private fun computeNextMonthSecondWednesday(currentIso: String): String {
    val base = runCatching { LocalDate.parse(currentIso.trim()) }.getOrElse { LocalDate.now() }
    val nextMonth = base.plusMonths(1).withDayOfMonth(1)
    return nextMonth.with(TemporalAdjusters.dayOfWeekInMonth(2, DayOfWeek.WEDNESDAY)).toString()
}

private data class NavMeta(
    val tab: FieldhouseTab,
    val label: String,
    val icon: ImageVector,
)

private val NAV_ITEMS = listOf(
    NavMeta(FieldhouseTab.UNITS, "My 6 Units", Icons.Rounded.Explore),
    NavMeta(FieldhouseTab.ROUNDTABLE, "Frontier RT", Icons.Rounded.Groups),
    NavMeta(FieldhouseTab.TROOP_377, "Troop 377", Icons.Rounded.LocalFireDepartment),
    NavMeta(FieldhouseTab.POLICY_2027, "2027 Policy", Icons.Rounded.MenuBook),
)

private data class QuickVerdictItem(
    val id: String,
    val question: String,
    val verdict: String,
    val answer: String,
)

private val QUICK_VERDICTS = listOf(
    QuickVerdictItem(
        "qa-1",
        "Scout started a Rank or Merit Badge in late 2026 — which rules apply after Jan 1, 2027?",
        "GRANDFATHERED ON CURRENT RANK/BADGE",
        "Under GTA 4.0.0.1 & 7.0.4.3, if the Scout genuinely began requirement work before Jan 1, 2027, they may finish that specific rank or badge under the prior rules. Advancing to the NEXT rank on/after Jan 1 uses 2027 requirements."
    ),
    QuickVerdictItem(
        "qa-2",
        "Day hike vs. overnight cabin with female Scouts and two male 21+ ASMs — allowed in 2027?",
        "DAYTIME YES · OVERNIGHT NO",
        "Early 2027 GTSS updated the registered female 21+ leader requirement to apply specifically to OVERNIGHT activities involving female youth. Daytime-only outings are permitted with two registered 21+ leaders and strict no-1-on-1 barriers."
    ),
    QuickVerdictItem(
        "qa-3",
        "Does a Merit Badge Counselor-only (Code 42) adult count toward two-deep leadership?",
        "NO — UNIT/DISTRICT ROLE REQUIRED",
        "Merit Badge Counselor-only registration (Code 42) does NOT satisfy unit two-deep leadership. Both required 21+ leaders must hold an eligible registered unit/district leadership role with current SAFEguarding/YPT."
    ),
    QuickVerdictItem(
        "qa-4",
        "Registration expired Dec 31, 2026 — are they covered on a Jan 10 trip under a grace period?",
        "NO — GRACE SUNSET DEC 31, 2026",
        "Legacy 60-day post-expiration grace periods ended Dec 31, 2026. Active paid unexpired registration is mandatory starting Jan 1, 2027."
    ),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FrontierFieldhouseScreen(
    state: FieldhouseState,
    themeMode: String,
    dynamicColor: Boolean,
    cloudAccount: CloudSyncAccount?,
    cloudSyncBusy: Boolean,
    canUndo: Boolean = false,
    undoDepthCount: Int = 0,
    onUndo: () -> Unit = {},
    onUndoSteps: (Int) -> Unit = {},
    onConnectCloudSync: () -> Unit,
    onSyncCloudNow: () -> Unit,
    onPullCloudToDevice: () -> Unit = {},
    onPushDeviceToCloud: () -> Unit = {},
    onDisconnectCloudSync: () -> Unit,
    onResumeCloudPull: () -> Unit,
    onCycleThemeMode: () -> Unit,
    onToggleDynamicColor: () -> Unit,
    shortcutAction: String?,
    onConsumeShortcutAction: () -> Unit,
    incomingNfcPayload: String? = null,
    onConsumeNfcPayload: () -> Unit = {},
    incomingSharedBean: CapturedBeanItemKt? = null,
    onConsumeSharedBean: () -> Unit = {},
    incomingSharedGmailText: String? = null,
    onConsumeSharedGmailText: () -> Unit = {},
    onUpdateState: (FieldhouseState) -> Unit,
    onExportBackup: () -> Unit,
    onExportSanitizedTemplate: () -> Unit = {},
    onImportBackup: () -> Unit,
    onResetDemoData: () -> Unit,
    externalToast: String?,
    onClearExternalToast: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val tap = rememberHapticTap()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val troopListState = rememberLazyListState()

    var activeTab by remember { mutableStateOf(FieldhouseTab.UNITS) }
    var activeOrgId by remember { mutableStateOf("uc-portfolio") }
    var showScheduleManager by remember { mutableStateOf(false) }
    var controlledRtSection by remember { mutableStateOf("cadence") }
    var selectedUnitId by remember { mutableStateOf("pack-358") }
    var openDossierOnPhone by remember { mutableStateOf(false) }
    var showQuickJump by remember { mutableStateOf(false) }
    var showGlobalSearch by remember { mutableStateOf(false) }
    var showQrScanner by remember { mutableStateOf(false) }
    var showIcsImporter by remember { mutableStateOf(false) }
    var showGmailCalendarSyncDialog by remember { mutableStateOf(false) }
    var pendingGmailSyncText by remember { mutableStateOf<String?>(null) }
    var showNfcDialog by remember { mutableStateOf(false) }
    var nfcWriteTitle by remember { mutableStateOf<String?>(null) }
    var nfcWritePayload by remember { mutableStateOf<String?>(null) }
    var showContactLogger by remember { mutableStateOf(false) }
    var contactLoggerTarget by remember { mutableStateOf("pack-358") }
    var contactLoggerPrefill by remember { mutableStateOf<ContactPrefillKt?>(null) }
    var qrSheetPayload by remember { mutableStateOf<AndroidQrSheetPayload?>(null) }
    var showRedLantern by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showOtaUpdateDialog by remember { mutableStateOf(false) }
    var showDreambeansSheet by remember { mutableStateOf(false) }
    var forceDreambeansSyncOpen by remember { mutableStateOf(false) }
    var guidedSetupUnitId by remember { mutableStateOf<String?>(null) }
    var showMyScoutingQueueDialog by remember { mutableStateOf(false) }
    var selectiveClearScopeKey by remember { mutableStateOf<String?>(null) }
    var editingContactEntry by remember { mutableStateOf<UnitContactEntry?>(null) }
    var showBatchMetricsDialog by remember { mutableStateOf(false) }
    var parkingLotPrepUnitId by remember { mutableStateOf<String?>(null) }

    val unsyncedMyScoutingCount = remember(state.contacts) {
        com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic
            .getUnsyncedMyScoutingContacts(state.contacts)
            .size
    }

    LaunchedEffect(incomingSharedGmailText) {
        if (!incomingSharedGmailText.isNullOrBlank()) {
            pendingGmailSyncText = incomingSharedGmailText
            showGmailCalendarSyncDialog = true
            onConsumeSharedGmailText()
        }
    }

    fun syncTabAndOrg(targetTab: FieldhouseTab) {
        activeTab = targetTab
        activeOrgId = when (targetTab) {
            FieldhouseTab.UNITS -> if (activeOrgId.startsWith("unit:")) activeOrgId else "uc-portfolio"
            FieldhouseTab.ROUNDTABLE -> when (controlledRtSection) {
                "directory" -> "district-directory"
                "activities", "judge" -> "district-events"
                else -> "district-rt"
            }
            FieldhouseTab.TROOP_377 -> "troop-377"
            FieldhouseTab.POLICY_2027 -> "policy-2027"
        }
    }

    // OTA Auto-Update State
    var autoCheckUpdates by remember { mutableStateOf(AppUpdater.isAutoCheckEnabled(context)) }
    var autoDownloadInstall by remember { mutableStateOf(AppUpdater.isAutoDownloadEnabled(context)) }
    var githubRepo by remember { mutableStateOf(AppUpdater.getSavedRepo(context)) }
    var latestRelease by remember { mutableStateOf<ReleaseUpdateInfo?>(null) }
    var otaChecking by remember { mutableStateOf(false) }
    var otaDownloading by remember { mutableStateOf(false) }
    var otaDownloadProgress by remember { mutableIntStateOf(0) }
    var otaStatusMessage by remember { mutableStateOf("") }
    var lastAutoCheckEpochMs by remember { mutableLongStateOf(0L) }
    var autoPromptedTag by remember { mutableStateOf<String?>(null) }

    fun toast(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    // Automatically capture incoming Android Share Sheet text (Google Dreambeans / Gemini / Circle-to-Search)
    LaunchedEffect(incomingSharedBean) {
        val shared = incomingSharedBean ?: return@LaunchedEffect
        onConsumeSharedBean()
        val nextBridge = state.dreambeansBridge.copy(
            deckExpanded = true,
            capturedBeans = listOf(shared) + state.dreambeansBridge.capturedBeans
        )
        onUpdateState(state.copy(dreambeansBridge = nextBridge))
        forceDreambeansSyncOpen = true
        showDreambeansSheet = true
        toast("Caught shared Dreambeans spark: ${shared.title}")
    }

    fun routeCapturedBeanToRoundtable(bean: CapturedBeanItemKt) {
        val updatedTakeaways = "${state.roundtable.workshopTakeaways}\n• [Dreambeans Spark] ${bean.title}: ${bean.body}".trim()
        onUpdateState(
            state.copy(
                roundtable = state.roundtable.copy(workshopTakeaways = updatedTakeaways)
            )
        )
        activeTab = FieldhouseTab.ROUNDTABLE
        showDreambeansSheet = false
        toast("Routed Dreambeans spark to Frontier Roundtable Takeaways")
    }

    fun routeCapturedBeanToUnitLog(bean: CapturedBeanItemKt) {
        activeTab = FieldhouseTab.UNITS
        contactLoggerTarget = selectedUnitId
        contactLoggerPrefill = ContactPrefillKt(
            strengths = "",
            goals = "[Dreambeans Idea] ${bean.title}: ${bean.body}",
            followUp = "Share idea with unit Key 3 (${bean.title})"
        )
        showDreambeansSheet = false
        showContactLogger = true
    }

    fun routeCapturedBeanToTroop377(bean: CapturedBeanItemKt) {
        val newItem = ChecklistItem(
            id = "bean-tk-${System.currentTimeMillis()}",
            label = "[Bean] ${bean.title}",
            detail = bean.body,
            completed = false,
            assignee = "Chad Geist"
        )
        val updatedCampaigns = if (state.troopCampaigns.isEmpty()) {
            listOf(
                TroopEventCampaign(
                    id = "camp-${System.currentTimeMillis()}",
                    title = bean.title,
                    status = "Active",
                    keyDateLabel = "Troop 377 Planning",
                    cutoffNote = "",
                    sortingAndDeliveryPlan = bean.body,
                    summaryNotes = "",
                    collaborators = listOf("Chad Geist"),
                    targetUnitsOrGoal = "Troop 377",
                    currentProgressLabel = "Active planning",
                    checklist = listOf(newItem)
                )
            )
        } else {
            val activeIdx = state.troopCampaigns.indexOfFirst { it.status == "Active" }.let { if (it >= 0) it else 0 }
            state.troopCampaigns.mapIndexed { idx, camp ->
                if (idx != activeIdx) camp else camp.copy(checklist = camp.checklist + newItem)
            }
        }
        onUpdateState(state.copy(troopCampaigns = updatedCampaigns))
        activeTab = FieldhouseTab.TROOP_377
        showDreambeansSheet = false
        toast("Added Dreambeans spark to Troop 377 checklist")
    }

    fun handleGearTagCheckout(gearId: String, gearLabel: String, gearCat: String, viaLabel: String = "QR") {
        val statusCycle = listOf("Packed Ready", "Checked Out", "Returned Dry", "Needs Repair / Wet")
        val qm = state.quartermasterDuty
        val existing = qm.gearItems.firstOrNull {
            it.id == gearId || it.label.equals(gearLabel, ignoreCase = true)
        }
        if (existing != null) {
            val nextStatus = statusCycle[(statusCycle.indexOf(existing.status) + 1) % statusCycle.size]
            onUpdateState(
                state.copy(
                    quartermasterDuty = qm.copy(
                        gearItems = qm.gearItems.map {
                            if (it.id == existing.id) it.copy(status = nextStatus) else it
                        }
                    )
                )
            )
            activeTab = FieldhouseTab.TROOP_377
            toast("[$viaLabel] ${existing.label} → $nextStatus")
        } else {
            val added = QuartermasterGearItem(
                id = gearId.ifBlank { "qm-${System.currentTimeMillis()}" },
                label = gearLabel,
                category = gearCat,
                status = "Checked Out"
            )
            onUpdateState(
                state.copy(quartermasterDuty = qm.copy(gearItems = qm.gearItems + added))
            )
            activeTab = FieldhouseTab.TROOP_377
            toast("[$viaLabel] Added & Checked Out: $gearLabel")
        }
    }

    fun handleDecodedNfcOrQrPayload(raw: String, viaLabel: String = "NFC") {
        val trimmed = raw.trim()
        val parsedGear = com.chadgeist.frontierfieldhouse.util.FieldhouseV340Logic.parseScannedGearQr(trimmed)
        if (parsedGear != null) {
            handleGearTagCheckout(parsedGear.id, parsedGear.label, parsedGear.category, viaLabel)
            return
        }
        val parsedStation = FieldhouseSeedAndCodec.parseScannedStationQr(trimmed)
        if (parsedStation != null) {
            val (stName, entries) = parsedStation
            val nextMulti = state.stationJudge.multiStationScores.toMutableMap().apply {
                put(stName, entries)
            }
            onUpdateState(
                state.copy(stationJudge = state.stationJudge.copy(multiStationScores = nextMulti))
            )
            activeTab = FieldhouseTab.ROUNDTABLE
            toast("[$viaLabel] Imported ${entries.size} patrol(s) from $stName")
            return
        }
        toast("Unrecognized $viaLabel sticker payload")
    }

    fun openMonthlyDistrictReport() {
        val today = LocalDate.now().toString()
        val full = FieldhouseCoachingAndReport.buildMonthlyFrontierReport(state)
        qrSheetPayload = AndroidQrSheetPayload(
            isReport = true,
            title = "Frontier Monthly District Report ($today)",
            subtitle = "${state.profileOverride.name} • ${state.profileOverride.district}",
            qrText = "Frontier Fieldhouse Report ($today)\nhttps://frontier-fieldhouse.cloud.run",
            fullText = full
        )
    }

    fun triggerThunderHoldReset() {
        val nowMs = System.currentTimeMillis()
        onUpdateState(
            state.copy(
                fieldSafety = state.fieldSafety.copy(lastThunderEpochMs = nowMs)
            )
        )
        com.chadgeist.frontierfieldhouse.util.FieldhouseActiveTimerNotifier
            .startThunderHoldNotification(context, nowMs)
        toast("Started 30:00 GTSS lightning hold + status-bar timer")
    }

    val widgetVoiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotBlank()) {
                onUpdateState(
                    state.copy(
                        flagshipV390 = state.flagshipV390.copy(lastVoiceTranscript = spoken),
                        platformV400 = state.platformV400.copy(missionMode = "unit-visit-night")
                    )
                )
                activeTab = FieldhouseTab.UNITS
                toast("Parsed drive-home voice debrief — review & save below")
            }
        }
    }

    fun triggerApkDownloadAndInstall(downloadUrl: String, tagName: String) {
        if (otaDownloading || downloadUrl.isBlank()) return
        otaDownloading = true
        otaDownloadProgress = 0
        otaStatusMessage = "Downloading $tagName APK..."
        scope.launch {
            var lastUiPct = -1
            val result = withContext(Dispatchers.IO) {
                AppUpdater.downloadApkToCache(context, downloadUrl) { pct ->
                    if (pct != lastUiPct) {
                        lastUiPct = pct
                        scope.launch(Dispatchers.Main) {
                            otaDownloadProgress = pct
                        }
                    }
                }
            }
            otaDownloading = false
            result.onSuccess { apkFile ->
                otaStatusMessage = "Ready to install $tagName — opening Android Package Installer..."
                AppUpdater.promptInstallApk(context, apkFile)
            }.onFailure { err ->
                otaStatusMessage = "Download error: ${err.message}"
                toast("OTA download failed: ${err.message}")
            }
        }
    }

    fun runOtaCheck(repoOverride: String = githubRepo, silentIfUpToDate: Boolean = true) {
        if (otaChecking || otaDownloading) return
        otaChecking = true
        if (!silentIfUpToDate) {
            otaStatusMessage = "Checking GitHub Releases ($repoOverride)..."
        }
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                AppUpdater.checkLatestRelease(repoOverride, BuildConfig.VERSION_NAME)
            }
            otaChecking = false
            lastAutoCheckEpochMs = System.currentTimeMillis()
            res.onSuccess { info ->
                latestRelease = info
                if (info.isNewer) {
                    otaStatusMessage = "New release ${info.tagName} available! (Installed: v${BuildConfig.VERSION_NAME})"
                    if (autoDownloadInstall && info.apkDownloadUrl.isNotBlank() && autoPromptedTag != info.tagName) {
                        autoPromptedTag = info.tagName
                        triggerApkDownloadAndInstall(info.apkDownloadUrl, info.tagName)
                    }
                } else {
                    otaStatusMessage = "Up to date on v${BuildConfig.VERSION_NAME} (latest GitHub tag: ${info.tagName})."
                    if (!silentIfUpToDate) {
                        toast("Frontier Fieldhouse v${BuildConfig.VERSION_NAME} is up to date!")
                    }
                }
            }.onFailure { err ->
                if (!silentIfUpToDate) {
                    otaStatusMessage = err.message ?: "Offline or unable to reach GitHub Releases."
                    toast(otaStatusMessage)
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner, autoCheckUpdates, githubRepo, cloudAccount) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onResumeCloudPull()
                if (autoCheckUpdates) {
                    val now = System.currentTimeMillis()
                    if (now - lastAutoCheckEpochMs >= 60_000L) {
                        runOtaCheck(repoOverride = githubRepo, silentIfUpToDate = true)
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(externalToast) {
        if (!externalToast.isNullOrBlank()) {
            toast(externalToast)
            onClearExternalToast()
        }
    }

    LaunchedEffect(incomingNfcPayload) {
        if (!incomingNfcPayload.isNullOrBlank()) {
            handleDecodedNfcOrQrPayload(incomingNfcPayload, viaLabel = "Pixel NFC")
            onConsumeNfcPayload()
        }
    }

    LaunchedEffect(shortcutAction) {
        when (shortcutAction) {
            MainActivity.ACTION_LOG_CONTACT -> {
                activeTab = FieldhouseTab.UNITS
                contactLoggerTarget = "pack-358"
                contactLoggerPrefill = null
                showContactLogger = true
                onConsumeShortcutAction()
            }
            MainActivity.ACTION_VOICE_DEBRIEF -> {
                activeTab = FieldhouseTab.UNITS
                onConsumeShortcutAction()
                runCatching {
                    val speech = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(
                            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                        )
                        putExtra(
                            RecognizerIntent.EXTRA_PROMPT,
                            "Speak unit visit debrief (e.g. Visited Pack & Troop 358, spoke with Terence...)"
                        )
                    }
                    widgetVoiceLauncher.launch(speech)
                }.onFailure {
                    toast("Type or dictate your visit debrief in the Voice Debrief card")
                }
            }
            MainActivity.ACTION_RULE_CHECKER -> {
                activeTab = FieldhouseTab.TROOP_377
                onConsumeShortcutAction()
                troopListState.animateScrollToItem(4)
            }
            MainActivity.ACTION_RED_LANTERN -> {
                showRedLantern = true
                onConsumeShortcutAction()
            }
            MainActivity.ACTION_OLEY_RT_CHECKIN -> {
                activeTab = FieldhouseTab.ROUNDTABLE
                controlledRtSection = "cadence"
                activeOrgId = "district-rt"
                onConsumeShortcutAction()
            }
            MainActivity.ACTION_GLOBAL_SEARCH -> {
                showGlobalSearch = true
                onConsumeShortcutAction()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SpatialTopHeader(
                activeTab = activeTab,
                milestones = state.milestones,
                units = state.units,
                profile = state.profileOverride,
                focusLens = state.focusLens,
                frontierOnly = state.frontierOnlyFilter,
                privacyBlurMode = state.privacyBlurMode,
                themeMode = themeMode,
                dynamicColor = dynamicColor,
                cloudAccount = cloudAccount,
                latestRelease = latestRelease,
                unsyncedMyScoutingCount = unsyncedMyScoutingCount,
                onOpenMyScoutingQueue = { showMyScoutingQueueDialog = true },
                canUndo = canUndo,
                onUndo = onUndo,
                onSelectFocusLens = { lens ->
                    onUpdateState(state.copy(focusLens = lens))
                    when (lens) {
                        "commissioner" -> {
                            activeTab = FieldhouseTab.UNITS
                            activeOrgId = "uc-portfolio"
                        }
                        "roundtable" -> syncTabAndOrg(FieldhouseTab.ROUNDTABLE)
                        "campout" -> syncTabAndOrg(FieldhouseTab.TROOP_377)
                    }
                },
                onTogglePrivacyBlur = {
                    if (state.privacyBlurMode && state.platformV400.vaultPinHash.isNotBlank()) {
                        activeTab = FieldhouseTab.UNITS
                        toast("Commissioner Vault locked — unlock with Pixel Biometrics or PIN")
                    } else {
                        val next = !state.privacyBlurMode
                        onUpdateState(state.copy(privacyBlurMode = next))
                        toast(if (next) "Tabletop Privacy Shield ON — confidential notes masked" else "Tabletop Privacy Shield OFF")
                    }
                },
                onCycleThemeMode = onCycleThemeMode,
                onToggleDynamicColor = onToggleDynamicColor,
                onToggleFrontierOnly = {
                    onUpdateState(state.copy(frontierOnlyFilter = !state.frontierOnlyFilter))
                },
                onOpenQuickLog = { target ->
                    contactLoggerTarget = target
                    contactLoggerPrefill = null
                    showContactLogger = true
                },
                onOpenQuickJump = { showGlobalSearch = true },
                onOpenRedLantern = { showRedLantern = true },
                onOpenOtaUpdater = { showOtaUpdateDialog = true },
                onOpenSettings = { showSettingsDialog = true },
                capturedBeansCount = state.dreambeansBridge.capturedBeans.size,
                onOpenDreambeansSheet = {
                    forceDreambeansSyncOpen = true
                    showDreambeansSheet = true
                },
                onOpenGmailCalendarSync = {
                    pendingGmailSyncText = null
                    showGmailCalendarSyncDialog = true
                },
                scheduleManagerOpen = showScheduleManager,
                onToggleScheduleManager = { showScheduleManager = !showScheduleManager },
                onAddMilestone = { ms ->
                    val nextList = (state.milestones + ms).sortedBy { it.date }
                    onUpdateState(state.copy(milestones = nextList))
                    toast("Added \"${ms.title}\" (${ms.date})")
                },
                onDeleteMilestone = { msId ->
                    onUpdateState(state.copy(milestones = state.milestones.filterNot { it.id == msId }))
                    toast("Removed schedule item")
                }
            )

            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)) {
                TonightsMissionCommandBentoBar(
                    state = state,
                    onUpdateSeason2Wave5 = { nextS2W5 ->
                        onUpdateState(state.copy(season2Wave5Operations = nextS2W5))
                    },
                    onUpdateSeason2Wave10 = { nextS2W10 ->
                        onUpdateState(state.copy(season2Wave10Operations = nextS2W10))
                    },
                    onNavigateTarget = { tabKey, unitId ->
                        if (!unitId.isNullOrBlank()) {
                            selectedUnitId = unitId
                            activeTab = FieldhouseTab.UNITS
                            activeOrgId = "unit:$unitId"
                            openDossierOnPhone = false
                        } else {
                            val mappedTab = when (tabKey) {
                                "roundtable" -> FieldhouseTab.ROUNDTABLE
                                "troop377" -> FieldhouseTab.TROOP_377
                                "policy2027" -> FieldhouseTab.POLICY_2027
                                else -> FieldhouseTab.UNITS
                            }
                            syncTabAndOrg(mappedTab)
                        }
                    },
                    onOpenContactLogger = { unitTarget, prefillGoal ->
                        editingContactEntry = null
                        contactLoggerTarget = unitTarget ?: selectedUnitId
                        contactLoggerPrefill = if (!prefillGoal.isNullOrBlank()) {
                            ContactPrefillKt(
                                strengths = "",
                                goals = prefillGoal,
                                followUp = "Check progress before next Frontier Roundtable"
                            )
                        } else null
                        showContactLogger = true
                    },
                    onOpenGlobalSearch = { showGlobalSearch = true },
                    onOpenMyScoutingQueue = { showMyScoutingQueueDialog = true },
                    onToast = ::toast
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when (activeTab) {
                    FieldhouseTab.UNITS -> UnitsHubContent(
                        state = state,
                        cloudEmail = cloudAccount?.email,
                        activeOrgId = activeOrgId,
                        onSelectOrgId = { nextOrg ->
                            activeOrgId = nextOrg
                        },
                        selectedUnitId = selectedUnitId,
                        openMobileSheet = openDossierOnPhone,
                        onSelectUnit = { id, openSheet ->
                            selectedUnitId = id
                            openDossierOnPhone = openSheet
                        },
                        onNavigateTab = { targetTab -> syncTabAndOrg(targetTab) },
                        onRouteBeanToRoundtable = ::routeCapturedBeanToRoundtable,
                        onRouteBeanToUnitFollowUp = ::routeCapturedBeanToUnitLog,
                        onRouteBeanToTroop377Task = ::routeCapturedBeanToTroop377,
                        onDismissMobileSheet = { openDossierOnPhone = false },
                        onUpdateState = onUpdateState,
                        onOpenContactLogger = { target, prefill ->
                            editingContactEntry = null
                            contactLoggerTarget = target
                            contactLoggerPrefill = prefill
                            showContactLogger = true
                        },
                        onEditContact = { entry ->
                            editingContactEntry = entry
                            contactLoggerTarget = entry.unitId
                            contactLoggerPrefill = null
                            showContactLogger = true
                        },
                        onDeleteContact = { contactId ->
                            val nextState = com.chadgeist.frontierfieldhouse.util.FieldhouseWave2Logic
                                .deleteContactWithTombstoneInState(state, contactId)
                            onUpdateState(nextState)
                            toast("Deleted contact log")
                        },
                        onOpenQrSheet = { qrSheetPayload = it },
                        onOpenIcsImporter = { showIcsImporter = true },
                        onOpenMonthlyReport = ::openMonthlyDistrictReport,
                        onOpenQuickSetup = { uid -> guidedSetupUnitId = uid },
                        onOpenMyScoutingQueue = { showMyScoutingQueueDialog = true },
                        onOpenSelectiveClear = { scopeKey -> selectiveClearScopeKey = scopeKey },
                        onOpenBatchMetrics = { showBatchMetricsDialog = true },
                        onOpenParkingLotPrep = { uid -> parkingLotPrepUnitId = uid },
                        undoDepthCount = undoDepthCount,
                        onUndoSteps = onUndoSteps,
                        onToast = ::toast
                    )
                    FieldhouseTab.ROUNDTABLE -> RoundtableHubContent(
                        state = state,
                        isCampfire = themeMode == "campfire",
                        controlledSection = controlledRtSection,
                        onSectionChange = { nextSec ->
                            controlledRtSection = nextSec
                            activeOrgId = when (nextSec) {
                                "directory" -> "district-directory"
                                "activities", "judge" -> "district-events"
                                else -> "district-rt"
                            }
                        },
                        onUpdateState = onUpdateState,
                        onOpenQrSheet = { qrSheetPayload = it },
                        onOpenQrScanner = { showQrScanner = true },
                        onOpenIcsImporter = { showIcsImporter = true },
                        onOpenMonthlyReport = ::openMonthlyDistrictReport,
                        onToast = ::toast
                    )
                    FieldhouseTab.TROOP_377 -> Troop377Content(
                        state = state,
                        isCampfire = themeMode == "campfire",
                        listState = troopListState,
                        onUpdateState = onUpdateState,
                        onOpenQrSheet = { qrSheetPayload = it },
                        onOpenQrScanner = { showQrScanner = true },
                        onOpenNfcScan = {
                            nfcWriteTitle = null
                            nfcWritePayload = null
                            showNfcDialog = true
                        },
                        onWriteNfcTag = { title, payload ->
                            nfcWriteTitle = title
                            nfcWritePayload = payload
                            showNfcDialog = true
                        },
                        onOpenRedLantern = { showRedLantern = true },
                        onToast = ::toast
                    )
                    FieldhouseTab.POLICY_2027 -> Policy2027Content(
                        state = state,
                        isCampfire = themeMode == "campfire",
                        onUpdateState = onUpdateState,
                        onToast = ::toast
                    )
                }
            }
        }

        // Snackbar positioned cleanly above floating spatial dock
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 80.dp, start = 20.dp, end = 20.dp)
        )

        // =====================================================================
        // ANDROID 18 FLOATING SPATIAL CAPSULE NAVIGATION DOCK
        // =====================================================================
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(36.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.96f),
                shadowElevation = 14.dp,
                tonalElevation = 6.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NAV_ITEMS.forEach { meta ->
                        val isSelected = activeTab == meta.tab
                        val pillBg by animateColorAsState(
                            targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "navPillBg",
                        )
                        val iconTint by animateColorAsState(
                            targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "navIconTint",
                        )

                        Row(
                            modifier = Modifier
                                .height(46.dp)
                                .clip(CircleShape)
                                .background(pillBg)
                                .clickable {
                                    tap()
                                    showScheduleManager = false
                                    openDossierOnPhone = false
                                    if (meta.tab == FieldhouseTab.UNITS) {
                                        activeTab = FieldhouseTab.UNITS
                                        activeOrgId = "uc-portfolio"
                                    } else {
                                        syncTabAndOrg(meta.tab)
                                    }
                                }
                                .padding(horizontal = if (isSelected) 16.dp else 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = meta.icon,
                                contentDescription = meta.label,
                                tint = iconTint,
                                modifier = Modifier.size(21.dp),
                            )
                            AnimatedVisibility(
                                visible = isSelected,
                                enter = fadeIn() + expandHorizontally(
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium,
                                    )
                                ),
                                exit = fadeOut() + shrinkHorizontally(),
                            ) {
                                Row {
                                    Spacer(Modifier.width(7.dp))
                                    Text(
                                        text = meta.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = iconTint,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDreambeansSheet) {
        ModalBottomSheet(
            onDismissRequest = {
                showDreambeansSheet = false
                forceDreambeansSyncOpen = false
            },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 8.dp)
                    .padding(bottom = 36.dp)
            ) {
                MorningDreambeansDeckBentoCard(
                    state = state,
                    cloudEmail = cloudAccount?.email,
                    forceShowSyncDrawer = forceDreambeansSyncOpen,
                    onUpdateBridge = { updated ->
                        onUpdateState(state.copy(dreambeansBridge = updated))
                    },
                    onNavigateBeanAction = { targetTab, uid ->
                        if (uid != null) {
                            selectedUnitId = uid
                            activeTab = FieldhouseTab.UNITS
                            activeOrgId = "unit:$uid"
                        } else {
                            syncTabAndOrg(targetTab)
                        }
                        showDreambeansSheet = false
                    },
                    onRouteBeanToRoundtable = ::routeCapturedBeanToRoundtable,
                    onRouteBeanToUnitFollowUp = ::routeCapturedBeanToUnitLog,
                    onRouteBeanToTroop377Task = ::routeCapturedBeanToTroop377,
                    onToast = ::toast
                )
            }
        }
    }

    GlobalFieldhouseSearchDialog(
        isOpen = showGlobalSearch,
        state = state,
        onDismiss = { showGlobalSearch = false },
        onNavigateResult = { tabKey, unitId ->
            if (!unitId.isNullOrBlank()) {
                selectedUnitId = unitId
                activeTab = FieldhouseTab.UNITS
                activeOrgId = "unit:$unitId"
                openDossierOnPhone = false
            } else {
                val mappedTab = when (tabKey) {
                    "roundtable" -> FieldhouseTab.ROUNDTABLE
                    "troop377" -> FieldhouseTab.TROOP_377
                    "policy2027" -> FieldhouseTab.POLICY_2027
                    else -> FieldhouseTab.UNITS
                }
                syncTabAndOrg(mappedTab)
            }
        }
    )

    QuickJumpCommandDialog(
        isOpen = showQuickJump,
        state = state,
        onDismiss = { showQuickJump = false },
        onSelectUnit = { uid ->
            selectedUnitId = uid
            activeTab = FieldhouseTab.UNITS
            activeOrgId = "unit:$uid"
            openDossierOnPhone = false
        },
        onNavigateTab = { syncTabAndOrg(it) },
        onOpenContactLogger = { target ->
            contactLoggerTarget = target
            contactLoggerPrefill = null
            showContactLogger = true
        },
        onTriggerThunderReset = ::triggerThunderHoldReset,
        onOpenRedLantern = { showRedLantern = true },
        onOpenQrScanner = { showQrScanner = true },
        onOpenMonthlyReport = ::openMonthlyDistrictReport
    )

    StationQrScannerImportDialog(
        isOpen = showQrScanner,
        onDismiss = { showQrScanner = false },
        onImportStation = { stName, entries ->
            val nextMulti = state.stationJudge.multiStationScores.toMutableMap().apply {
                put(stName, entries)
            }
            onUpdateState(
                state.copy(stationJudge = state.stationJudge.copy(multiStationScores = nextMulti))
            )
            activeTab = FieldhouseTab.ROUNDTABLE
        },
        onScanGearTag = { gearId, gearLabel, gearCat ->
            handleGearTagCheckout(gearId, gearLabel, gearCat, viaLabel = "QR")
        },
        onToast = ::toast
    )

    NfcCrateTapAndWriteDialog(
        isOpen = showNfcDialog,
        writeTitle = nfcWriteTitle,
        writePayload = nfcWritePayload,
        onDismiss = {
            showNfcDialog = false
            nfcWriteTitle = null
            nfcWritePayload = null
        },
        onTagRead = { payload ->
            handleDecodedNfcOrQrPayload(payload, viaLabel = "NFC")
        },
        onToast = ::toast
    )

    IcsCalendarImportDialog(
        isOpen = showIcsImporter,
        onDismiss = { showIcsImporter = false },
        onImportEvents = { incoming ->
            val (merged, addedCount) = com.chadgeist.frontierfieldhouse.util.FieldhouseV340Logic
                .mergeImportedMilestones(state.milestones, incoming)
            onUpdateState(state.copy(milestones = merged))
            toast(
                if (addedCount > 0) "Imported $addedCount new calendar event(s) (.ics)"
                else "All .ics calendar events were already on your schedule"
            )
        },
        onToast = ::toast
    )

    RedMapLanternFullScreenDialog(
        isOpen = showRedLantern,
        onDismiss = { showRedLantern = false }
    )

    if (showContactLogger) {
        ContactLoggerDialog(
            initialTarget = contactLoggerTarget,
            prefill = contactLoggerPrefill,
            editingContact = editingContactEntry,
            units = state.units,
            onDismiss = {
                showContactLogger = false
                contactLoggerPrefill = null
                editingContactEntry = null
            },
            onSaveEntries = { newEntries ->
                onUpdateState(state.copy(contacts = newEntries + state.contacts))
                showContactLogger = false
                contactLoggerPrefill = null
                editingContactEntry = null
                toast(
                    if (newEntries.size > 1) {
                        "Logged paired contact across ${newEntries.joinToString(" & ") { it.unitName }}"
                    } else {
                        "Logged contact for ${newEntries.first().unitName}"
                    }
                )
            },
            onUpdateEntry = { updatedEntry ->
                val nextState = com.chadgeist.frontierfieldhouse.util.FieldhouseWave2Logic
                    .updateExistingContactInState(state, updatedEntry)
                onUpdateState(nextState)
                showContactLogger = false
                contactLoggerPrefill = null
                editingContactEntry = null
                toast("Updated ${updatedEntry.unitName} contact (${updatedEntry.contactDate})")
            },
            onDeleteEntry = { contactId ->
                val nextState = com.chadgeist.frontierfieldhouse.util.FieldhouseWave2Logic
                    .deleteContactWithTombstoneInState(state, contactId)
                onUpdateState(nextState)
                showContactLogger = false
                contactLoggerPrefill = null
                editingContactEntry = null
                toast("Deleted contact log")
            },
            onToast = ::toast
        )
    }

    if (showBatchMetricsDialog) {
        MultiUnitBatchMetricsAndroidDialog(
            units = state.units,
            onApplyUnits = { updatedUnits ->
                onUpdateState(state.copy(units = updatedUnits, updatedAt = Instant.now().toString()))
            },
            onDismiss = { showBatchMetricsDialog = false },
            onToast = ::toast
        )
    }

    if (parkingLotPrepUnitId != null) {
        ParkingLotPrepAndroidDialog(
            state = state,
            initialUnitId = parkingLotPrepUnitId!!,
            onToggleFollowUpCompleted = { cid ->
                val now = Instant.now().toString()
                onUpdateState(
                    state.copy(
                        contacts = state.contacts.map {
                            if (it.id == cid) it.copy(followUpCompleted = !it.followUpCompleted, updatedAt = now) else it
                        },
                        updatedAt = now
                    )
                )
            },
            onStartVisitLog = { uid, prefill ->
                editingContactEntry = null
                contactLoggerTarget = uid
                contactLoggerPrefill = prefill
                showContactLogger = true
            },
            onOpenQuickSetup = { uid -> guidedSetupUnitId = uid },
            onDismiss = { parkingLotPrepUnitId = null },
            onToast = ::toast
        )
    }

    if (qrSheetPayload != null) {
        QrAndReportDialog(
            payload = qrSheetPayload!!,
            onDismiss = { qrSheetPayload = null },
            onToast = ::toast
        )
    }

    if (showGmailCalendarSyncDialog) {
        GmailCalendarSyncAndroidDialog(
            state = state,
            initialGmailText = pendingGmailSyncText,
            onUpdateState = onUpdateState,
            onOpenIcsImporter = { showIcsImporter = true },
            onDismiss = {
                showGmailCalendarSyncDialog = false
                pendingGmailSyncText = null
            },
            onToast = ::toast
        )
    }

    if (showSettingsDialog) {
        SettingsBackupDialog(
            state = state,
            themeMode = themeMode,
            cloudAccount = cloudAccount,
            cloudSyncBusy = cloudSyncBusy,
            onConnectCloudSync = onConnectCloudSync,
            onSyncCloudNow = onSyncCloudNow,
            onPullCloudToDevice = onPullCloudToDevice,
            onPushDeviceToCloud = onPushDeviceToCloud,
            onDisconnectCloudSync = onDisconnectCloudSync,
            onOpenMonthlyReport = {
                showSettingsDialog = false
                openMonthlyDistrictReport()
            },
            onOpenGmailCalendarSync = {
                showSettingsDialog = false
                pendingGmailSyncText = null
                showGmailCalendarSyncDialog = true
            },
            onOpenSelectiveClear = {
                showSettingsDialog = false
                selectiveClearScopeKey = if (activeOrgId.startsWith("unit:")) activeOrgId else "unit:$selectedUnitId"
            },
            onCycleThemeMode = onCycleThemeMode,
            onUpdateState = onUpdateState,
            onDismiss = { showSettingsDialog = false },
            onOpenOtaDialog = {
                showSettingsDialog = false
                showOtaUpdateDialog = true
            },
            onExportBackup = onExportBackup,
            onExportSanitizedTemplate = onExportSanitizedTemplate,
            onImportBackup = onImportBackup,
            onResetDemoData = {
                onResetDemoData()
                showSettingsDialog = false
            },
            onToast = ::toast
        )
    }

    if (guidedSetupUnitId != null) {
        GuidedUnitSetupAndroidDialog(
            state = state,
            initialUnitId = guidedSetupUnitId!!,
            onUpdateState = onUpdateState,
            onDismiss = { guidedSetupUnitId = null },
            onToast = ::toast
        )
    }

    if (showMyScoutingQueueDialog) {
        UnsyncedMyScoutingQueueAndroidDialog(
            state = state,
            onUpdateState = onUpdateState,
            onDismiss = { showMyScoutingQueueDialog = false },
            onToast = ::toast
        )
    }

    if (selectiveClearScopeKey != null) {
        SelectiveSectionClearAndroidDialog(
            state = state,
            initialScopeKey = selectiveClearScopeKey!!,
            onApplyClear = { nextState, _, msg ->
                onUpdateState(nextState)
                selectiveClearScopeKey = null
                toast(msg)
            },
            onDismiss = { selectiveClearScopeKey = null }
        )
    }

    if (showOtaUpdateDialog) {
        OtaAutoUpdateDialog(
            autoCheckUpdates = autoCheckUpdates,
            autoDownloadInstall = autoDownloadInstall,
            githubRepo = githubRepo,
            latestRelease = latestRelease,
            checking = otaChecking,
            downloading = otaDownloading,
            downloadProgress = otaDownloadProgress,
            statusMessage = otaStatusMessage,
            onToggleAutoCheck = { enabled ->
                autoCheckUpdates = enabled
                AppUpdater.setAutoCheckEnabled(context, enabled)
                AutopilotUpdateScheduler.syncSchedule(context, enabled)
            },
            onToggleAutoDownload = { enabled ->
                autoDownloadInstall = enabled
                AppUpdater.setAutoDownloadEnabled(context, enabled)
            },
            onSaveRepo = { newRepo ->
                val cleaned = newRepo.trim().ifBlank { AppUpdater.DEFAULT_REPO }
                githubRepo = cleaned
                AppUpdater.setSavedRepo(context, cleaned)
            },
            onCheckNow = { repoInput ->
                val cleaned = repoInput.trim().ifBlank { AppUpdater.DEFAULT_REPO }
                githubRepo = cleaned
                AppUpdater.setSavedRepo(context, cleaned)
                runOtaCheck(repoOverride = cleaned, silentIfUpToDate = false)
            },
            onDownloadAndInstall = { url, tag ->
                triggerApkDownloadAndInstall(url, tag)
            },
            onDismiss = { showOtaUpdateDialog = false }
        )
    }

    if (showScheduleManager) {
        AlertDialog(
            onDismissRequest = { showScheduleManager = false },
            title = {
                Text(
                    text = "My Scouting Schedule",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Wave4MilestoneRadarCrudBentoCard(
                        milestones = state.milestones,
                        frontierOnly = state.frontierOnlyFilter,
                        onReplaceMilestones = { next ->
                            onUpdateState(state.copy(milestones = next))
                        },
                        onToast = ::toast
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showScheduleManager = false }) {
                    Text("Done")
                }
            }
        )
    }
}

@Composable
private fun SpatialTopHeader(
    activeTab: FieldhouseTab = FieldhouseTab.UNITS,
    milestones: List<DistrictMilestone>,
    units: List<FrontierUnit>,
    profile: ScouterProfileOverride,
    focusLens: String,
    frontierOnly: Boolean,
    privacyBlurMode: Boolean,
    themeMode: String,
    @Suppress("UNUSED_PARAMETER") dynamicColor: Boolean,
    cloudAccount: CloudSyncAccount?,
    latestRelease: ReleaseUpdateInfo?,
    unsyncedMyScoutingCount: Int = 0,
    onOpenMyScoutingQueue: () -> Unit = {},
    canUndo: Boolean,
    onUndo: () -> Unit,
    onSelectFocusLens: (String) -> Unit,
    onTogglePrivacyBlur: () -> Unit,
    onCycleThemeMode: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onToggleDynamicColor: () -> Unit,
    onToggleFrontierOnly: () -> Unit,
    onOpenQuickLog: (String) -> Unit,
    onOpenQuickJump: () -> Unit,
    onOpenRedLantern: () -> Unit,
    onOpenOtaUpdater: () -> Unit,
    onOpenSettings: () -> Unit,
    capturedBeansCount: Int = 0,
    onOpenDreambeansSheet: () -> Unit = {},
    onOpenGmailCalendarSync: () -> Unit = {},
    scheduleManagerOpen: Boolean = false,
    onToggleScheduleManager: () -> Unit = {},
    onAddMilestone: (DistrictMilestone) -> Unit = {},
    onDeleteMilestone: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val tap = rememberHapticTap()
    var expanded by remember { mutableStateOf(false) }
    var addingMilestone by remember { mutableStateOf(false) }
    var draftMsTitle by remember { mutableStateOf("") }
    var draftMsDate by remember { mutableStateOf(LocalDate.now().plusDays(7).toString()) }
    var draftMsCategory by remember { mutableStateOf("Commissioner") }
    var draftMsFrontier by remember { mutableStateOf(true) }
    var toolsMenuOpen by remember { mutableStateOf(false) }

    LaunchedEffect(activeTab) {
        expanded = false
        addingMilestone = false
    }

    val todayIsoDow = LocalDate.now().dayOfWeek.value
    val tonightUnits = remember(units, todayIsoDow) {
        units.filter { FieldhouseCoachingAndReport.inferIsoDayOfWeek(it.meetingNight) == todayIsoDow }
    }

    val filtered = remember(milestones, frontierOnly) {
        milestones.filter { !frontierOnly || it.isFrontier }
            .map { it to FieldhouseDomainLogic.daysUntil(it.date) }
            .sortedBy { it.second }
    }
    val nextUp = filtered.firstOrNull { it.second >= -1L } ?: filtered.firstOrNull()

    val themeLabel = when (themeMode) {
        "campfire" -> "Campfire Tent"
        "daylight" -> "Daylight Trail"
        else -> "Pine Slate"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(15.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Explore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Frontier Fieldhouse",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (cloudAccount != null) {
                            Icon(
                                Icons.Rounded.CloudDone,
                                contentDescription = "Cloud Synced",
                                tint = Color(0xFF34D399),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = "${profile.name} · v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Spacious Icon Cluster + Unsynced my.scouting Queue Pill
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (unsyncedMyScoutingCount > 0) {
                    SmallActionPill(
                        text = "my.scouting $unsyncedMyScoutingCount",
                        containerColor = Gold400,
                        contentColor = Pine950,
                        onClick = onOpenMyScoutingQueue
                    )
                }

                if (canUndo) {
                    HeaderCircleButton(
                        icon = Icons.Rounded.Undo,
                        contentDescription = "Undo last change",
                        onClick = onUndo
                    )
                }

                HeaderCircleButton(
                    icon = Icons.Rounded.Search,
                    contentDescription = "Quick Jump Search",
                    onClick = onOpenQuickJump
                )

                Box {
                    HeaderCircleButton(
                        icon = Icons.Rounded.Tune,
                        contentDescription = "Field Tools & Sync",
                        active = privacyBlurMode || focusLens != "all",
                        onClick = { toolsMenuOpen = true }
                    )

                    DropdownMenu(
                        expanded = toolsMenuOpen,
                        onDismissRequest = { toolsMenuOpen = false },
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(22.dp)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Sync Gmail & Google Calendar", fontWeight = FontWeight.Bold) },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.CloudDone,
                                    contentDescription = null,
                                    tint = Color(0xFF34D399)
                                )
                            },
                            onClick = {
                                tap()
                                toolsMenuOpen = false
                                onOpenGmailCalendarSync()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Field Sparks & Dreambeans ($capturedBeansCount)") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = Gold400
                                )
                            },
                            onClick = {
                                tap()
                                toolsMenuOpen = false
                                onOpenDreambeansSheet()
                            }
                        )
                        if (focusLens != "all") {
                            DropdownMenuItem(
                                text = { Text("Clear Role Filter ($focusLens)") },
                                onClick = {
                                    tap()
                                    toolsMenuOpen = false
                                    onSelectFocusLens("all")
                                }
                            )
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        DropdownMenuItem(
                            text = { Text("Privacy Shield (${if (privacyBlurMode) "ON" else "OFF"})") },
                            leadingIcon = {
                                Icon(
                                    if (privacyBlurMode) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            onClick = {
                                tap()
                                toolsMenuOpen = false
                                onTogglePrivacyBlur()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Tent Red Map Lantern") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.WbTwilight,
                                    contentDescription = null,
                                    tint = Color(0xFFF87171)
                                )
                            },
                            onClick = {
                                tap()
                                toolsMenuOpen = false
                                onOpenRedLantern()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Theme: $themeLabel") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Palette,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            onClick = {
                                tap()
                                toolsMenuOpen = false
                                onCycleThemeMode()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Scope: ${if (frontierOnly) "Frontier Only" else "All Council"}") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.FilterAlt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            onClick = {
                                tap()
                                toolsMenuOpen = false
                                onToggleFrontierOnly()
                            }
                        )
                    }
                }

                HeaderCircleButton(
                    icon = Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    active = latestRelease?.isNewer == true,
                    onClick = onOpenSettings
                )
            }
        }

        // Automatic "Who Meets Tonight?" Live Radar Capsule
        if (tonightUnits.isNotEmpty()) {
            Surface(
                shape = CircleShape,
                color = Color(0xFF14532D),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🌲 Tonight: ${tonightUnits.joinToString(" & ") { it.name }}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFD4F7E3),
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SmallActionPill(
                            text = "Maps",
                            icon = Icons.Rounded.NearMe,
                            onClick = {
                                val first = tonightUnits.first()
                                FieldhouseCoachingAndReport.openGoogleMapsNavigation(
                                    context,
                                    first.meetingAddress.ifBlank { first.meetingLocation }
                                )
                            }
                        )
                        SmallActionPill(
                            text = "+ Log",
                            containerColor = Gold400,
                            contentColor = Pine950,
                            onClick = {
                                val first = tonightUnits.first()
                                val target = if (tonightUnits.size > 1 && first.pairedGroup != null) {
                                    "paired-${first.pairedGroup}"
                                } else first.id
                                onOpenQuickLog(target)
                            }
                        )
                    }
                }
            }
        }

        // Floating Capsule Update Banner matching Geist Command Center & Diamond Scorekeeper
        if (latestRelease != null && latestRelease.isNewer) {
            Surface(
                shape = CircleShape,
                color = Gold500,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .clickable {
                        tap()
                        onOpenOtaUpdater()
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = Pine950,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "Update ${latestRelease.tagName} Ready!",
                            color = Pine950,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Text(
                        text = "Install →",
                        color = Pine950,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        // Compact Expandable Manual Schedule Capsule
        Surface(
            shape = RoundedCornerShape(if (expanded || addingMilestone) 22.dp else 999.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                tap()
                                expanded = !expanded
                            }
                    ) {
                        Icon(
                            Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (nextUp != null) {
                                val dLabel = if (nextUp.second <= 0L) "Today" else "In ${nextUp.second}d"
                                "$dLabel: ${nextUp.first.title}"
                            } else {
                                "My Schedule (${filtered.size} — Add Manually)"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(Modifier.width(6.dp))
                    SmallActionPill(
                        text = if (scheduleManagerOpen) "Close" else "Manage",
                        onClick = onToggleScheduleManager,
                        containerColor = if (scheduleManagerOpen) Gold400 else MaterialTheme.colorScheme.primary,
                        contentColor = if (scheduleManagerOpen) Pine950 else MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(6.dp))
                    SmallActionPill(
                        text = if (frontierOnly) "Frontier" else "Council",
                        onClick = onToggleFrontierOnly,
                        containerColor = if (frontierOnly) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (frontierOnly) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (addingMilestone) {
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ModernTextField(
                            value = draftMsTitle,
                            onValueChange = { draftMsTitle = it },
                            label = "Event Title (e.g. Pack 358 Visit)",
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ModernTextField(
                                value = draftMsDate,
                                onValueChange = { draftMsDate = it },
                                label = "Date (YYYY-MM-DD)",
                                modifier = Modifier.weight(1f)
                            )
                            SmallActionPill(
                                text = draftMsCategory,
                                onClick = {
                                    val cats = listOf("Commissioner", "Roundtable", "Troop 377", "2027 Policy", "Council")
                                    draftMsCategory = cats[(cats.indexOf(draftMsCategory) + 1) % cats.size]
                                }
                            )
                            SmallActionPill(
                                text = if (draftMsFrontier) "Frontier" else "Council",
                                onClick = { draftMsFrontier = !draftMsFrontier }
                            )
                            SmallActionPill(
                                text = "Save",
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                onClick = {
                                    if (draftMsTitle.isNotBlank() && draftMsDate.isNotBlank()) {
                                        onAddMilestone(
                                            DistrictMilestone(
                                                id = "ms-user-${System.currentTimeMillis()}",
                                                title = draftMsTitle.trim(),
                                                date = draftMsDate.trim(),
                                                category = draftMsCategory,
                                                isFrontier = draftMsFrontier,
                                                location = if (draftMsFrontier) "Frontier District" else "Hawk Mountain Council"
                                            )
                                        )
                                        draftMsTitle = ""
                                        addingMilestone = false
                                        expanded = true
                                    }
                                }
                            )
                        }
                    }
                }

                if (expanded) {
                    Spacer(Modifier.height(10.dp))
                    if (filtered.isEmpty()) {
                        Text(
                            "No events scheduled yet — tap Manage above to add your own dates manually.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            filtered.forEach { (ms, days) ->
                                val dayBadge = when {
                                    days == 0L -> "Today"
                                    days == 1L -> "Tomorrow"
                                    days < 0L -> "Past"
                                    else -> "In ${days}d"
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier.width(235.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(13.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                ms.category.uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    "$dayBadge · ${ms.date.takeLast(5)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontFamily = FontFamily.Monospace
                                                )
                                                Text(
                                                    "✕",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFFFCA5A5),
                                                    fontWeight = FontWeight.ExtraBold,
                                                    modifier = Modifier.clickable { onDeleteMilestone(ms.id) }
                                                )
                                            }
                                        }
                                        Text(
                                            ms.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CollapsibleToolsBentoCard(
    title: String,
    subtitle: String,
    toolCount: Int,
    defaultOpen: Boolean = false,
    preferredCategoryIndex: Int = 0,
    summaryPills: List<com.chadgeist.frontierfieldhouse.util.DrawerHeaderSummaryPillKt> = emptyList(),
    categories: List<Pair<String, @Composable ColumnScope.() -> Unit>>? = null,
    content: @Composable ColumnScope.() -> Unit = {}
) {
    val tap = rememberHapticTap()
    var open by remember { mutableStateOf(defaultOpen) }

    val orderedCategories = remember(categories, preferredCategoryIndex) {
        if (categories.isNullOrEmpty()) {
            emptyList()
        } else {
            val safePref = preferredCategoryIndex.coerceIn(0, categories.lastIndex)
            if (safePref == 0) {
                categories
            } else {
                listOf(categories[safePref]) + categories.filterIndexed { idx, _ -> idx != safePref }
            }
        }
    }

    var activeCategoryIndex by remember(preferredCategoryIndex) { mutableStateOf(0) } // 0..size-1, or -1 for All

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .clickable {
                    tap()
                    open = !open
                }
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        StatusCapsule(
                            text = if (open) "Hide" else "Show $toolCount",
                            containerColor = if (open) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = if (open) Pine950 else MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (summaryPills.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        summaryPills.forEach { pill ->
                            val bg = when (pill.tone) {
                                "emerald" -> Color(0xFF064E3B)
                                "amber" -> Color(0xFF451A03)
                                "rose" -> Color(0xFF4C0519)
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                            val fg = when (pill.tone) {
                                "emerald" -> Color(0xFF6EE7B7)
                                "amber" -> Gold400
                                "rose" -> Color(0xFFFDA4AF)
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            StatusCapsule(
                                text = pill.label,
                                containerColor = bg,
                                contentColor = fg
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = open) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (orderedCategories.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        orderedCategories.forEachIndexed { index, (catLabel, _) ->
                            FilterChip(
                                selected = activeCategoryIndex == index,
                                onClick = {
                                    tap()
                                    activeCategoryIndex = index
                                },
                                label = {
                                    Text(
                                        text = if (index == 0) "★ $catLabel" else catLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            )
                        }
                        FilterChip(
                            selected = activeCategoryIndex == -1,
                            onClick = {
                                tap()
                                activeCategoryIndex = -1
                            },
                            label = {
                                Text(
                                    text = "All ($toolCount)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        )
                    }

                    if (activeCategoryIndex == -1) {
                        orderedCategories.forEach { (_, block) -> block() }
                    } else {
                        val safeIdx = activeCategoryIndex.coerceIn(0, orderedCategories.lastIndex)
                        orderedCategories[safeIdx].second.invoke(this)
                    }
                } else {
                    content()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnitsHubContent(
    state: FieldhouseState,
    @Suppress("UNUSED_PARAMETER") cloudEmail: String? = null,
    activeOrgId: String = "uc-portfolio",
    onSelectOrgId: (String) -> Unit = {},
    selectedUnitId: String,
    openMobileSheet: Boolean,
    onSelectUnit: (String, Boolean) -> Unit,
    @Suppress("UNUSED_PARAMETER") onNavigateTab: (FieldhouseTab) -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onRouteBeanToRoundtable: (CapturedBeanItemKt) -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onRouteBeanToUnitFollowUp: (CapturedBeanItemKt) -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onRouteBeanToTroop377Task: (CapturedBeanItemKt) -> Unit = {},
    onDismissMobileSheet: () -> Unit,
    onUpdateState: (FieldhouseState) -> Unit,
    onOpenContactLogger: (String, ContactPrefillKt?) -> Unit,
    onEditContact: (UnitContactEntry) -> Unit = {},
    onDeleteContact: (String) -> Unit = {},
    onOpenQrSheet: (AndroidQrSheetPayload) -> Unit,
    onOpenIcsImporter: () -> Unit,
    onOpenMonthlyReport: () -> Unit,
    onOpenQuickSetup: (String) -> Unit = {},
    onOpenMyScoutingQueue: () -> Unit = {},
    onOpenSelectiveClear: (String) -> Unit = {},
    onOpenBatchMetrics: () -> Unit = {},
    onOpenParkingLotPrep: (String) -> Unit = {},
    undoDepthCount: Int = 0,
    onUndoSteps: (Int) -> Unit = {},
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var subView by remember { mutableStateOf("portfolio") }
    var filter by remember { mutableStateOf("all") }
    var newRenewalDraft by remember { mutableStateOf("") }

    val activeYearWindow = remember(state.contacts, state.commissionerRecognition.useScoutingYear) {
        com.chadgeist.frontierfieldhouse.util.FieldhouseV340Logic.getActiveYearWindow(
            contacts = state.contacts,
            useScoutingYear = state.commissionerRecognition.useScoutingYear
        )
    }

    val enriched = remember(state.units, state.contacts) {
        state.units.map { u ->
            val logs = state.contacts.filter { it.unitId == u.id }.sortedByDescending { it.contactDate }
            val days = FieldhouseDomainLogic.daysSinceContact(logs.firstOrNull()?.contactDate)
            Triple(u, logs, days)
        }
    }

    val annualCountsById = remember(state.units, state.contacts, activeYearWindow) {
        state.units.associate { u ->
            u.id to state.contacts.count {
                it.unitId == u.id &&
                    com.chadgeist.frontierfieldhouse.util.FieldhouseV340Logic
                        .isContactInActiveWindow(it.contactDate, activeYearWindow)
            }
        }
    }

    fun toggleYearWindowMode() {
        val next = !state.commissionerRecognition.useScoutingYear
        onUpdateState(
            state.copy(
                commissionerRecognition = state.commissionerRecognition.copy(useScoutingYear = next)
            )
        )
        onToast(
            if (next) "Switched 5+ Goal to National Scouting Year (Jun 1 – May 31)"
            else "Switched 5+ Goal to Calendar Year (Jan 1 – Dec 31)"
        )
    }

    val currentUnder25 = enriched.count { it.third != null && it.third!! < 25L }
    val needsVisitCount = enriched.count { it.third == null || it.third!! >= 25L }
    val fivePlusMet = state.units.count { (annualCountsById[it.id] ?: 0) >= it.annualTargetContacts }
    val portfolioMetricsEntered = "${state.units.sumOf { it.unitMetrics.enteredCount }}/${state.units.size * 6}"

    val unsyncedContacts = remember(state.contacts) {
        com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic.getUnsyncedMyScoutingContacts(state.contacts)
    }

    val visibleUnits = enriched.filter { (u, _, days) ->
        when (filter) {
            "packs" -> u.unitType == "Pack"
            "troops" -> u.unitType == "Troop"
            "needs" -> days == null || days >= 25L
            else -> true
        }
    }

    val activeTriple = enriched.firstOrNull { it.first.id == selectedUnitId } ?: enriched.firstOrNull()

    fun scheduleUnitCalendarVisit(unit: FrontierUnit) {
        openPixelCalendarEvent(
            context,
            "Unit Commissioner Visit — ${unit.name}",
            LocalDate.now().plusDays(7).toString(),
            "Meeting: ${FieldhouseSeedAndCodec.cleanMeetingNight(unit.meetingNight)}\nCoaching Focus: ${unit.confidentialCoachingNote}",
            unit.meetingLocation
        )
    }

    if (activeOrgId.startsWith("unit:")) {
        val focusedId = activeOrgId.removePrefix("unit:")
        val focusedTriple = enriched.firstOrNull { it.first.id == focusedId } ?: activeTriple
        if (focusedTriple != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp)
            ) {
                SingleUnitDedicatedAndroidView(
                    unit = focusedTriple.first,
                    logs = focusedTriple.second,
                    daysSince = focusedTriple.third,
                    annualCount = annualCountsById[focusedTriple.first.id] ?: 0,
                    state = state,
                    onUpdateState = onUpdateState,
                    onBackToPortfolio = { onSelectOrgId("uc-portfolio") },
                    onSwitchSiblingUnit = { nextUid ->
                        onSelectUnit(nextUid, false)
                        onSelectOrgId("unit:$nextUid")
                    },
                    onOpenContactLogger = onOpenContactLogger,
                    onOpenQrSheet = onOpenQrSheet,
                    onScheduleVisit = ::scheduleUnitCalendarVisit,
                    onToast = onToast,
                    onOpenQuickSetup = onOpenQuickSetup,
                    onOpenSelectiveClear = onOpenSelectiveClear,
                    onOpenParkingLotPrep = onOpenParkingLotPrep,
                    onEditContact = onEditContact,
                    onDeleteContact = onDeleteContact
                )
            }
            return
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideTablet = maxWidth >= 840.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Clean 4-Tab Sub-View Bar + `⋯` Overflow
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SegmentedSubViewBar(
                    items = listOf(
                        "portfolio" to "6 Units ($currentUnder25/6)",
                        "bridging" to "Bridging & Paired",
                        "recognition" to "Awards & UC Team",
                        "vault" to "Voice & Vault"
                    ),
                    selectedId = subView,
                    onSelect = { subView = it },
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                ActionOverflowMenuButton(
                    options = listOf(
                        OverflowMenuOption("1-Paste All 6 Units Metrics", Icons.Rounded.ContentPaste) {
                            onOpenBatchMetrics()
                        },
                        OverflowMenuOption("Parking-Lot Visit Prep Card", Icons.Rounded.AutoAwesome) {
                            onOpenParkingLotPrep(selectedUnitId)
                        },
                        OverflowMenuOption("60-Second Guided Unit Setup", Icons.Rounded.Tune) {
                            onOpenQuickSetup(selectedUnitId)
                        },
                        OverflowMenuOption("my.scouting Paste Queue (${unsyncedContacts.size})", Icons.Rounded.ContentCopy) {
                            onOpenMyScoutingQueue()
                        },
                        OverflowMenuOption("Log Paired 358 Visit", Icons.Rounded.Layers) {
                            onOpenContactLogger("paired-358", null)
                        },
                        OverflowMenuOption("Log Paired 585 Visit", Icons.Rounded.Layers) {
                            onOpenContactLogger("paired-585", null)
                        },
                        OverflowMenuOption(
                            if (state.commissionerRecognition.useScoutingYear) "Switch to Calendar Year (Jan–Dec)"
                            else "Switch to Scouting Year (Jun–May)",
                            Icons.Rounded.DateRange
                        ) {
                            toggleYearWindowMode()
                        },
                        OverflowMenuOption("Import .ics Calendar Feed", Icons.Rounded.EventAvailable) {
                            onOpenIcsImporter()
                        },
                        OverflowMenuOption("Monthly Frontier Report", Icons.Rounded.Description) {
                            onOpenMonthlyReport()
                        },
                        OverflowMenuOption("Clear One Unit or Section...", Icons.Rounded.DeleteOutline) {
                            onOpenSelectiveClear("unit:$selectedUnitId")
                        }
                    )
                )
            }

            when (subView) {
                "portfolio" -> {
                    if (isWideTablet) {
                        // True 2-Pane Tablet / Foldable Master-Detail Cockpit
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = 96.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            LazyColumn(
                                modifier = Modifier
                                    .weight(0.46f)
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 24.dp)
                            ) {
                                item {
                                    PhotographicStageCard(
                                        photoResId = R.drawable.photo_frontier_ridge,
                                        eyebrow = "${state.profileOverride.district} · ${state.profileOverride.council}",
                                        title = "My 6 Frontier Units",
                                        subtitle = "Packs 307 · 333 · 358 · 585 & Troops 358 · 585",
                                        stats = listOf(
                                            "Current" to "$currentUnder25/6",
                                            "Unit Metrics" to portfolioMetricsEntered,
                                            "5+ Goal" to "$fivePlusMet/6"
                                        ),
                                        trailingHeader = {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                SmallActionPill(
                                                    text = "60s Setup",
                                                    containerColor = Gold400,
                                                    contentColor = Pine950,
                                                    onClick = { onOpenQuickSetup(selectedUnitId) }
                                                )
                                                SmallActionPill(
                                                    text = "+ Log",
                                                    containerColor = MaterialTheme.colorScheme.primary,
                                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                                    onClick = { onOpenContactLogger(selectedUnitId, null) }
                                                )
                                            }
                                        }
                                    )
                                }

                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(modifier = Modifier.weight(1f)) {
                                            SegmentedPillRow(
                                                options = listOf(
                                                    "all" to "All (${state.units.size})",
                                                    "packs" to "Packs (4)",
                                                    "troops" to "Troops (2)",
                                                    "needs" to "25+d ($needsVisitCount)"
                                                ),
                                                selected = filter,
                                                onSelect = { filter = it }
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        SmallActionPill(
                                            text = activeYearWindow.pillLabel,
                                            containerColor = if (state.commissionerRecognition.useScoutingYear) Color(0xFF14532D) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = if (state.commissionerRecognition.useScoutingYear) Color(0xFF86EFAC) else MaterialTheme.colorScheme.onSurface,
                                            onClick = ::toggleYearWindowMode
                                        )
                                    }
                                }

                                if (unsyncedContacts.isNotEmpty()) {
                                    item {
                                        TonalListTile(onClick = onOpenMyScoutingQueue) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    "${unsyncedContacts.size} unsynced my.scouting log(s)",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    SmallActionPill(
                                                        text = "1-Tap Queue",
                                                        containerColor = Gold400,
                                                        contentColor = Pine950,
                                                        onClick = onOpenMyScoutingQueue
                                                    )
                                                    SmallActionPill(
                                                        text = "Mark Synced",
                                                        onClick = {
                                                            val now = Instant.now().toString()
                                                            onUpdateState(
                                                                state.copy(
                                                                    contacts = state.contacts.map {
                                                                        if (!it.syncedToMyScouting) it.copy(syncedToMyScouting = true, updatedAt = now) else it
                                                                    }
                                                                )
                                                            )
                                                            onToast("Marked all contacts synced")
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                items(visibleUnits, key = { it.first.id }) { (unit, _, daysSince) ->
                                    SwipeableCompactUnitRow(
                                        unit = unit,
                                        daysSince = daysSince,
                                        annualCount = annualCountsById[unit.id] ?: 0,
                                        selected = activeTriple?.first?.id == unit.id,
                                        onSelect = { onSelectUnit(unit.id, false) },
                                        onLogVisit = { onOpenContactLogger(unit.id, null) },
                                        onOpenMaps = {
                                            FieldhouseCoachingAndReport.openGoogleMapsNavigation(
                                                context,
                                                unit.meetingAddress.ifBlank { unit.meetingLocation }
                                            )
                                        }
                                    )
                                }

                                item {
                                    val unitsLens = remember(state.season2Wave10Operations) {
                                        com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave10Logic
                                            .evaluateActiveSeasonalLens(state)
                                    }
                                    val unitsPills = remember(state) {
                                        com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave10Logic
                                            .buildAllDrawerHeaderSummaryPills(state).unitsDrawerPills
                                    }
                                    CollapsibleToolsBentoCard(
                                        title = "Seasonal Archive & YoY, Charter Partners, Camp, Peer-UC & Smart Coach",
                                        subtitle = "Categorized tools: Smart Coach, Archive & Resilience · Outdoor, Camp & BALOO · Charter, Key-3 & Matrix",
                                        toolCount = 19,
                                        preferredCategoryIndex = unitsLens.meta.preferredUnitsCatIndex,
                                        summaryPills = unitsPills,
                                        categories = listOf(
                                            "Smart Coach, Archive & Resilience" to {
                                                SeasonalModesAndMultiYearArchiveBentoCard(
                                                    state = state,
                                                    onUpdateSeason2Wave10 = { nextS2W10 ->
                                                        onUpdateState(state.copy(season2Wave10Operations = nextS2W10))
                                                    },
                                                    onApplyRolledForwardState = { rolled, archivedLbl ->
                                                        onUpdateState(rolled)
                                                        onToast("Archived $archivedLbl & rolled workspace forward")
                                                    },
                                                    onToast = onToast
                                                )
                                                SmartCoachingSuggestionEngineBentoCard(
                                                    state = state,
                                                    onStartCoachingContact = { uid, goal, followUp ->
                                                        onOpenContactLogger(
                                                            uid,
                                                            ContactPrefillKt(
                                                                strengths = "",
                                                                goals = goal,
                                                                followUp = followUp
                                                            )
                                                        )
                                                    },
                                                    onToast = onToast
                                                )
                                                PeerUcHandoffAndDoctorateCalculatorBentoCard(
                                                    state = state,
                                                    onUpdateSeason2Wave8 = { nextS2W8 ->
                                                        onUpdateState(state.copy(season2Wave8Operations = nextS2W8))
                                                    },
                                                    onToast = onToast
                                                )
                                                OfflineResilienceAndFirewallSuiteBentoCard(
                                                    state = state,
                                                    undoDepthCount = undoDepthCount,
                                                    onUndoSteps = onUndoSteps,
                                                    onApplyHealedState = { healed, repairs ->
                                                        onUpdateState(healed)
                                                        onToast("Self-Healer verified workspace ($repairs repair(s) applied)")
                                                    },
                                                    onUpdateSeason2Wave9 = { nextS2W9 ->
                                                        onUpdateState(state.copy(season2Wave9Operations = nextS2W9))
                                                    },
                                                    onOpenQrSheet = onOpenQrSheet,
                                                    onToast = onToast
                                                )
                                                UnitMetricsTrendAndSparklineBentoCard(
                                                    state = state,
                                                    onUpdateUnit = { updatedUnit ->
                                                        onUpdateState(
                                                            state.copy(
                                                                units = state.units.map { u ->
                                                                    if (u.id == updatedUnit.id) updatedUnit else u
                                                                }
                                                            )
                                                        )
                                                    },
                                                    onToast = onToast
                                                )
                                                MeetingNightObservationBentoCard(
                                                    state = state,
                                                    onUpdateSeason2Wave1 = { nextS2W1 ->
                                                        onUpdateState(state.copy(season2Wave1Operations = nextS2W1))
                                                    },
                                                    onToast = onToast
                                                )
                                                Wave2FollowUpAndYptRadarBentoCard(
                                                    state = state,
                                                    onUpdateState = onUpdateState,
                                                    onSelectUnit = { uid -> onSelectUnit(uid, false) },
                                                    onEditContact = onEditContact,
                                                    onOpenBatchMetrics = onOpenBatchMetrics,
                                                    onOpenParkingLotPrep = onOpenParkingLotPrep,
                                                    onOpenQrSheet = onOpenQrSheet,
                                                    onToast = onToast
                                                )
                                            },
                                            "Outdoor, Camp & BALOO" to {
                                                SixUnitSummerAndDayCampTrackerBentoCard(
                                                    state = state,
                                                    onUpdateSeason2Wave7 = { nextS2W7 ->
                                                        onUpdateState(state.copy(season2Wave7Operations = nextS2W7))
                                                    },
                                                    onToast = onToast
                                                )
                                                UnitOutdoorCamporeeReadinessBentoCard(
                                                    state = state,
                                                    onUpdateSeason2Wave4 = { nextS2W4 ->
                                                        onUpdateState(state.copy(season2Wave4Operations = nextS2W4))
                                                    },
                                                    onToast = onToast
                                                )
                                                CubPackProgramAndBalooCoachingBentoCard(
                                                    state = state,
                                                    onUpdateSeason2Wave3 = { nextS2W3 ->
                                                        onUpdateState(state.copy(season2Wave3Operations = nextS2W3))
                                                    },
                                                    onToast = onToast
                                                )
                                                UnitAnnualProgramCapstoneBentoCard(
                                                    state = state,
                                                    onUpdateWave10 = { nextW10 ->
                                                        onUpdateState(state.copy(wave10Operations = nextW10))
                                                    },
                                                    onToast = onToast
                                                )
                                                UnitRecruitmentAndBeAScoutBentoCard(
                                                    state = state,
                                                    onUpdateWave6 = { nextW6 ->
                                                        onUpdateState(state.copy(wave6Operations = nextW6))
                                                    },
                                                    onToast = onToast
                                                )
                                                UnitAdvancementAndScoutbookBentoCard(
                                                    state = state,
                                                    onUpdateWave7 = { nextW7 ->
                                                        onUpdateState(state.copy(wave7Operations = nextW7))
                                                    },
                                                    onToast = onToast
                                                )
                                            },
                                            "Charter, Key-3 & Matrix" to {
                                                CharterPartnerAndVisibilityBentoCard(
                                                    state = state,
                                                    onUpdateSeason2Wave6 = { nextS2W6 ->
                                                        onUpdateState(state.copy(season2Wave6Operations = nextS2W6))
                                                    },
                                                    onToast = onToast
                                                )
                                                Key3SuccessionAndTrainingBentoCard(
                                                    state = state,
                                                    onUpdateWave5 = { nextW5 ->
                                                        onUpdateState(state.copy(wave5Operations = nextW5))
                                                    },
                                                    onToast = onToast
                                                )
                                                UnitAdultTrainingAndSafeguardingBentoCard(
                                                    state = state,
                                                    onUpdateWave9 = { nextW9 ->
                                                        onUpdateState(state.copy(wave9Operations = nextW9))
                                                    },
                                                    onToast = onToast
                                                )
                                                UnitRetentionAndPulseBentoCard(
                                                    state = state,
                                                    onUpdateWave8 = { nextW8 ->
                                                        onUpdateState(state.copy(wave8Operations = nextW8))
                                                    },
                                                    onToast = onToast
                                                )
                                                SixUnitExecutiveMatrixBentoCard(
                                                    units = state.units,
                                                    contacts = state.contacts,
                                                    yearWindow = activeYearWindow,
                                                    commissionerName = state.profileOverride.name,
                                                    onSelectUnit = { uid ->
                                                        onSelectOrgId("unit:$uid")
                                                        onSelectUnit(uid, false)
                                                    },
                                                    onToast = onToast
                                                )
                                                UnitMomentumForecastBentoCard(
                                                    state = state,
                                                    onSelectUnit = { uid ->
                                                        onSelectOrgId("unit:$uid")
                                                        onSelectUnit(uid, false)
                                                    },
                                                    onLogUnit = { uid -> onOpenContactLogger(uid, null) }
                                                )
                                            }
                                        )
                                    )
                                }
                            }

                            BentoCard(
                                modifier = Modifier
                                    .weight(0.54f)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState())
                            ) {
                                if (activeTriple != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        SmallActionPill(
                                            text = "Open Full ${activeTriple.first.name} Workspace →",
                                            containerColor = Gold400,
                                            contentColor = Pine950,
                                            onClick = { onSelectOrgId("unit:${activeTriple.first.id}") }
                                        )
                                    }
                                    UnitDossierContent(
                                        unit = activeTriple.first,
                                        logs = activeTriple.second,
                                        daysSince = activeTriple.third,
                                        state = state,
                                        onUpdateState = onUpdateState,
                                        onOpenContactLogger = onOpenContactLogger,
                                        onOpenQrSheet = onOpenQrSheet,
                                        onScheduleVisit = ::scheduleUnitCalendarVisit,
                                        onToast = onToast,
                                        onOpenQuickSetup = { onOpenQuickSetup(activeTriple.first.id) },
                                        onOpenParkingLotPrep = { onOpenParkingLotPrep(activeTriple.first.id) },
                                        onEditContact = onEditContact,
                                        onDeleteContact = onDeleteContact
                                    )
                                }
                            }
                        }
                    } else {
                        // Phone Photographic Hero + Clean Single-Screen 6-Unit Roster
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 132.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            item {
                                PhotographicStageCard(
                                    photoResId = R.drawable.photo_frontier_ridge,
                                    eyebrow = "${state.profileOverride.district} · ${state.profileOverride.council}",
                                    title = "My 6 Frontier Units",
                                    subtitle = "Packs 307F · 333F · 358B · 585F & Troops 358B · 585F",
                                    stats = listOf(
                                        "Current" to "$currentUnder25/6",
                                        "Unit Metrics" to portfolioMetricsEntered,
                                        "5+ Goal" to "$fivePlusMet/6"
                                    ),
                                    trailingHeader = {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            SmallActionPill(
                                                text = "60s Setup",
                                                containerColor = Gold400,
                                                contentColor = Pine950,
                                                onClick = { onOpenQuickSetup(selectedUnitId) }
                                            )
                                            SmallActionPill(
                                                text = "+ Log",
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                                onClick = { onOpenContactLogger(selectedUnitId, null) }
                                            )
                                        }
                                    }
                                )
                            }

                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        SegmentedPillRow(
                                            options = listOf(
                                                "all" to "All (${state.units.size})",
                                                "packs" to "Packs (4)",
                                                "troops" to "Troops (2)",
                                                "needs" to "25+d ($needsVisitCount)"
                                            ),
                                            selected = filter,
                                            onSelect = { filter = it }
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    SmallActionPill(
                                        text = activeYearWindow.pillLabel,
                                        containerColor = if (state.commissionerRecognition.useScoutingYear) Color(0xFF14532D) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = if (state.commissionerRecognition.useScoutingYear) Color(0xFF86EFAC) else MaterialTheme.colorScheme.onSurface,
                                        onClick = ::toggleYearWindowMode
                                    )
                                }
                            }

                            if (unsyncedContacts.isNotEmpty()) {
                                item {
                                    TonalListTile(onClick = onOpenMyScoutingQueue) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "${unsyncedContacts.size} unsynced my.scouting log(s)",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                SmallActionPill(
                                                    text = "1-Tap Queue",
                                                    containerColor = Gold400,
                                                    contentColor = Pine950,
                                                    onClick = onOpenMyScoutingQueue
                                                )
                                                SmallActionPill(
                                                    text = "Synced",
                                                    onClick = {
                                                        val now = Instant.now().toString()
                                                        onUpdateState(
                                                            state.copy(
                                                                contacts = state.contacts.map {
                                                                    if (!it.syncedToMyScouting) it.copy(syncedToMyScouting = true, updatedAt = now) else it
                                                                }
                                                            )
                                                        )
                                                        onToast("Marked all contacts synced")
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            items(visibleUnits, key = { it.first.id }) { (unit, _, daysSince) ->
                                SwipeableCompactUnitRow(
                                    unit = unit,
                                    daysSince = daysSince,
                                    annualCount = annualCountsById[unit.id] ?: 0,
                                    selected = openMobileSheet && activeTriple?.first?.id == unit.id,
                                    onSelect = {
                                        onSelectUnit(unit.id, false)
                                        onSelectOrgId("unit:${unit.id}")
                                    },
                                    onLogVisit = { onOpenContactLogger(unit.id, null) },
                                    onOpenMaps = {
                                        FieldhouseCoachingAndReport.openGoogleMapsNavigation(
                                            context,
                                            unit.meetingAddress.ifBlank { unit.meetingLocation }
                                        )
                                    }
                                )
                            }

                            item {
                                Text(
                                    "Tap any unit to enter its dedicated workspace · Swipe right to log · Swipe left for Maps",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                )
                            }

                            item {
                                val unitsLens = remember(state.season2Wave10Operations) {
                                    com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave10Logic
                                        .evaluateActiveSeasonalLens(state)
                                }
                                val unitsPills = remember(state) {
                                    com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave10Logic
                                        .buildAllDrawerHeaderSummaryPills(state).unitsDrawerPills
                                }
                                CollapsibleToolsBentoCard(
                                    title = "Youth PLC & Den Onboarding, Seasonal Archive, Charter Partners, Camp & Coach",
                                    subtitle = "Categorized tools: Smart Coach, Youth PLC & Archive · Den Onboarding, Camp & BALOO · Charter, Key-3 & Matrix",
                                    toolCount = 21,
                                    preferredCategoryIndex = unitsLens.meta.preferredUnitsCatIndex,
                                    summaryPills = unitsPills,
                                    categories = listOf(
                                        "Smart Coach, Youth PLC & Archive" to {
                                            TroopPatrolMethodAndPlcCoachingBentoCard(
                                                state = state,
                                                defaultTroopId = "troop-358",
                                                showTroop377AsmMatrix = false,
                                                onUpdateSeason2Wave11 = { nextS2W11 ->
                                                    onUpdateState(state.copy(season2Wave11Operations = nextS2W11))
                                                },
                                                onToast = onToast
                                            )
                                            SeasonalModesAndMultiYearArchiveBentoCard(
                                                state = state,
                                                onUpdateSeason2Wave10 = { nextS2W10 ->
                                                    onUpdateState(state.copy(season2Wave10Operations = nextS2W10))
                                                },
                                                onApplyRolledForwardState = { rolled, archivedLbl ->
                                                    onUpdateState(rolled)
                                                    onToast("Archived $archivedLbl & rolled workspace forward")
                                                },
                                                onToast = onToast
                                            )
                                            SmartCoachingSuggestionEngineBentoCard(
                                                state = state,
                                                onStartCoachingContact = { uid, goal, followUp ->
                                                    onOpenContactLogger(
                                                        uid,
                                                        ContactPrefillKt(
                                                            strengths = "",
                                                            goals = goal,
                                                            followUp = followUp
                                                        )
                                                    )
                                                },
                                                onToast = onToast
                                            )
                                            PeerUcHandoffAndDoctorateCalculatorBentoCard(
                                                state = state,
                                                onUpdateSeason2Wave8 = { nextS2W8 ->
                                                    onUpdateState(state.copy(season2Wave8Operations = nextS2W8))
                                                },
                                                onToast = onToast
                                            )
                                            OfflineResilienceAndFirewallSuiteBentoCard(
                                                state = state,
                                                undoDepthCount = undoDepthCount,
                                                onUndoSteps = onUndoSteps,
                                                onApplyHealedState = { healed, repairs ->
                                                    onUpdateState(healed)
                                                    onToast("Self-Healer verified workspace ($repairs repair(s) applied)")
                                                },
                                                onUpdateSeason2Wave9 = { nextS2W9 ->
                                                    onUpdateState(state.copy(season2Wave9Operations = nextS2W9))
                                                },
                                                onOpenQrSheet = onOpenQrSheet,
                                                onToast = onToast
                                            )
                                            UnitMetricsTrendAndSparklineBentoCard(
                                                state = state,
                                                onUpdateUnit = { updatedUnit ->
                                                    onUpdateState(
                                                        state.copy(
                                                            units = state.units.map { u ->
                                                                if (u.id == updatedUnit.id) updatedUnit else u
                                                            }
                                                        )
                                                    )
                                                },
                                                onToast = onToast
                                            )
                                            MeetingNightObservationBentoCard(
                                                state = state,
                                                onUpdateSeason2Wave1 = { nextS2W1 ->
                                                    onUpdateState(state.copy(season2Wave1Operations = nextS2W1))
                                                },
                                                onToast = onToast
                                            )
                                            Wave2FollowUpAndYptRadarBentoCard(
                                                state = state,
                                                onUpdateState = onUpdateState,
                                                onSelectUnit = { uid ->
                                                    onSelectUnit(uid, false)
                                                    onSelectOrgId("unit:$uid")
                                                },
                                                onEditContact = onEditContact,
                                                onOpenBatchMetrics = onOpenBatchMetrics,
                                                onOpenParkingLotPrep = onOpenParkingLotPrep,
                                                onOpenQrSheet = onOpenQrSheet,
                                                onToast = onToast
                                            )
                                        },
                                        "Den Onboarding, Camp & BALOO" to {
                                            PackDenLeaderAndLionTigerActivationBentoCard(
                                                state = state,
                                                onUpdateSeason2Wave12 = { nextS2W12 ->
                                                    onUpdateState(state.copy(season2Wave12Operations = nextS2W12))
                                                },
                                                onToast = onToast
                                            )
                                            SixUnitSummerAndDayCampTrackerBentoCard(
                                                state = state,
                                                onUpdateSeason2Wave7 = { nextS2W7 ->
                                                    onUpdateState(state.copy(season2Wave7Operations = nextS2W7))
                                                },
                                                onToast = onToast
                                            )
                                            UnitOutdoorCamporeeReadinessBentoCard(
                                                state = state,
                                                onUpdateSeason2Wave4 = { nextS2W4 ->
                                                    onUpdateState(state.copy(season2Wave4Operations = nextS2W4))
                                                },
                                                onToast = onToast
                                            )
                                            CubPackProgramAndBalooCoachingBentoCard(
                                                state = state,
                                                onUpdateSeason2Wave3 = { nextS2W3 ->
                                                    onUpdateState(state.copy(season2Wave3Operations = nextS2W3))
                                                },
                                                onToast = onToast
                                            )
                                            UnitAnnualProgramCapstoneBentoCard(
                                                state = state,
                                                onUpdateWave10 = { nextW10 ->
                                                    onUpdateState(state.copy(wave10Operations = nextW10))
                                                },
                                                onToast = onToast
                                            )
                                            UnitRecruitmentAndBeAScoutBentoCard(
                                                state = state,
                                                onUpdateWave6 = { nextW6 ->
                                                    onUpdateState(state.copy(wave6Operations = nextW6))
                                                },
                                                onToast = onToast
                                            )
                                            UnitAdvancementAndScoutbookBentoCard(
                                                state = state,
                                                onUpdateWave7 = { nextW7 ->
                                                    onUpdateState(state.copy(wave7Operations = nextW7))
                                                },
                                                onToast = onToast
                                            )
                                        },
                                        "Charter, Key-3 & Matrix" to {
                                            CharterPartnerAndVisibilityBentoCard(
                                                state = state,
                                                onUpdateSeason2Wave6 = { nextS2W6 ->
                                                    onUpdateState(state.copy(season2Wave6Operations = nextS2W6))
                                                },
                                                onToast = onToast
                                            )
                                            Key3SuccessionAndTrainingBentoCard(
                                                state = state,
                                                onUpdateWave5 = { nextW5 ->
                                                    onUpdateState(state.copy(wave5Operations = nextW5))
                                                },
                                                onToast = onToast
                                            )
                                            UnitAdultTrainingAndSafeguardingBentoCard(
                                                state = state,
                                                onUpdateWave9 = { nextW9 ->
                                                    onUpdateState(state.copy(wave9Operations = nextW9))
                                                },
                                                onToast = onToast
                                            )
                                            UnitRetentionAndPulseBentoCard(
                                                state = state,
                                                onUpdateWave8 = { nextW8 ->
                                                    onUpdateState(state.copy(wave8Operations = nextW8))
                                                },
                                                onToast = onToast
                                            )
                                            SixUnitExecutiveMatrixBentoCard(
                                                units = state.units,
                                                contacts = state.contacts,
                                                yearWindow = activeYearWindow,
                                                commissionerName = state.profileOverride.name,
                                                onSelectUnit = { uid ->
                                                    onSelectOrgId("unit:$uid")
                                                    onSelectUnit(uid, false)
                                                },
                                                onToast = onToast
                                            )
                                            UnitMomentumForecastBentoCard(
                                                state = state,
                                                onSelectUnit = { uid ->
                                                    onSelectOrgId("unit:$uid")
                                                    onSelectUnit(uid, false)
                                                },
                                                onLogUnit = { uid -> onOpenContactLogger(uid, null) }
                                            )
                                        }
                                    )
                                )
                            }
                        }

                        if (openMobileSheet && activeTriple != null) {
                            ModalBottomSheet(
                                onDismissRequest = onDismissMobileSheet,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .verticalScroll(rememberScrollState())
                                        .padding(horizontal = 20.dp, vertical = 8.dp)
                                        .navigationBarsPadding()
                                        .padding(bottom = 24.dp)
                                ) {
                                    UnitDossierContent(
                                        unit = activeTriple.first,
                                        logs = activeTriple.second,
                                        daysSince = activeTriple.third,
                                        state = state,
                                        onUpdateState = onUpdateState,
                                        onOpenContactLogger = onOpenContactLogger,
                                        onOpenQrSheet = onOpenQrSheet,
                                        onScheduleVisit = ::scheduleUnitCalendarVisit,
                                        onToast = onToast,
                                        onOpenQuickSetup = { onOpenQuickSetup(activeTriple.first.id) },
                                        onOpenParkingLotPrep = { onOpenParkingLotPrep(activeTriple.first.id) },
                                        onEditContact = onEditContact,
                                        onDeleteContact = onDeleteContact
                                    )
                                }
                            }
                        }
                    }
                }

                "bridging" -> {
                    val out = state.droppedYouthOutreach
                    val buildSummary = {
                        buildString {
                            appendLine("FRONTIER DROPPED-YOUTH OUTREACH SUMMARY (${out.lastUpdated})")
                            appendLine("From: ${state.profileOverride.name}, Unit Commissioner (Packs 307, 333, 358, 585)")
                            appendLine("To: Andy Rimby (DC/RTC) & Abby Wertman (Frontier DE)")
                            appendLine("Total Families Contacted: ${out.totalContacted}")
                            appendLine("• Active Paid Renewal Needing Council Roster Sync: ${out.activePaidRenewalNeedsSync}")
                            appendLine("• Bounced Emails Queued for Phone/Text: ${out.bouncedEmailsForPhoneText}")
                            appendLine("• Confirmed Stepping Back / Moved: ${out.confirmedSteppingBackOrMoved}")
                            appendLine("• Awaiting Reply: ${out.awaitingReply}")
                            appendLine()
                            append(out.initialsAndUnitNotes)
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 132.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            Wave4PairedCharterSynergyBentoCard(
                                state = state,
                                onUpdateWave4 = { nextW4 ->
                                    onUpdateState(state.copy(wave4Operations = nextW4))
                                },
                                onOpenPairedVisitLog = { pairedTarget ->
                                    onOpenContactLogger(pairedTarget, null)
                                },
                                onToast = onToast
                            )
                        }

                        item {
                            Wave3AolBridgingAndPairedSynergyBentoCard(
                                state = state,
                                onUpdateWave3 = { nextW3 ->
                                    onUpdateState(state.copy(wave3Operations = nextW3))
                                },
                                onToast = onToast
                            )
                        }

                        item {
                            CollapsibleToolsBentoCard(
                                title = "4-Pack AOL Retention Matchmaker, Budget & Feb 2028, 12-Mo Outdoor & Charter",
                                subtitle = "AOL-to-Troop retention & fit, budgets, Feb 2028 cycle, summer camp, Den Chief bridges, and charter stewardship",
                                toolCount = 9
                            ) {
                                PackAolRetentionMatchmakerBentoCard(
                                    state = state,
                                    onUpdateSeason2Wave3 = { nextS2W3 ->
                                        onUpdateState(state.copy(season2Wave3Operations = nextS2W3))
                                    },
                                    onToast = onToast
                                )
                                SiblingDenChiefAndGearBridgeBentoCard(
                                    state = state,
                                    onUpdateWave8 = { nextW8 ->
                                        onUpdateState(state.copy(wave8Operations = nextW8))
                                    },
                                    onToast = onToast
                                )
                                UnitBudgetAndFeb2028RenewalBentoCard(
                                    state = state,
                                    onUpdateWave5 = { nextW5 ->
                                        onUpdateState(state.copy(wave5Operations = nextW5))
                                    },
                                    onToast = onToast
                                )
                                UnitOutdoorCalendarReadinessBentoCard(
                                    state = state,
                                    onUpdateWave6 = { nextW6 ->
                                        onUpdateState(state.copy(wave6Operations = nextW6))
                                    },
                                    onToast = onToast
                                )
                                CharteredOrgStewardshipBentoCard(
                                    state = state,
                                    onUpdateWave7 = { nextW7 ->
                                        onUpdateState(state.copy(wave7Operations = nextW7))
                                    },
                                    onToast = onToast
                                )
                                BentoCard {
                                    PhotographicCardBanner(
                                        photoResId = R.drawable.photo_trail_bridge,
                                        badge = "DROPPED-YOUTH OUTREACH · AGGREGATE ONLY",
                                        title = "Frontier Family Outreach",
                                        subtitle = "Packs 307, 333, 358 & 585 · ${out.totalContacted} Families Contacted",
                                        trailing = {
                                            ActionOverflowMenuButton(
                                                options = listOf(
                                                    OverflowMenuOption("Share Summary", Icons.Rounded.Share) {
                                                        sharePlainText(context, "Frontier Dropped-Youth Outreach", buildSummary())
                                                    }
                                                )
                                            )
                                        }
                                    )

                                    TonalListTile {
                                        CounterRow(
                                            label = "Active Paid Renewal Needing Council Sync",
                                            count = out.activePaidRenewalNeedsSync,
                                            onDelta = { d ->
                                                onUpdateState(
                                                    state.copy(
                                                        droppedYouthOutreach = out.copy(
                                                            activePaidRenewalNeedsSync = maxOf(0, out.activePaidRenewalNeedsSync + d),
                                                            lastUpdated = LocalDate.now().toString()
                                                        )
                                                    )
                                                )
                                            }
                                        )
                                        CounterRow(
                                            label = "Bounced Emails Queued for Phone/Text",
                                            count = out.bouncedEmailsForPhoneText,
                                            onDelta = { d ->
                                                onUpdateState(
                                                    state.copy(
                                                        droppedYouthOutreach = out.copy(
                                                            bouncedEmailsForPhoneText = maxOf(0, out.bouncedEmailsForPhoneText + d),
                                                            lastUpdated = LocalDate.now().toString()
                                                        )
                                                    )
                                                )
                                            }
                                        )
                                        CounterRow(
                                            label = "Confirmed Stepping Back or Moved",
                                            count = out.confirmedSteppingBackOrMoved,
                                            onDelta = { d ->
                                                onUpdateState(
                                                    state.copy(
                                                        droppedYouthOutreach = out.copy(
                                                            confirmedSteppingBackOrMoved = maxOf(0, out.confirmedSteppingBackOrMoved + d),
                                                            lastUpdated = LocalDate.now().toString()
                                                        )
                                                    )
                                                )
                                            }
                                        )
                                        CounterRow(
                                            label = "Awaiting Family Reply",
                                            count = out.awaitingReply,
                                            onDelta = { d ->
                                                onUpdateState(
                                                    state.copy(
                                                        droppedYouthOutreach = out.copy(
                                                            awaitingReply = maxOf(0, out.awaitingReply + d),
                                                            lastUpdated = LocalDate.now().toString()
                                                        )
                                                    )
                                                )
                                            }
                                        )
                                    }

                                    ExpressivePrimaryButton(
                                        text = "Copy Summary for Andy & Abby",
                                        icon = Icons.Rounded.ContentCopy,
                                        onClick = {
                                            copyToClipboard(context, "Frontier Outreach Summary", buildSummary())
                                            onToast("Copied summary for Andy Rimby & Abby Wertman")
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                Jan1CorCutoverTriageBentoCard(
                                    state = state,
                                    onUpdateV430 = { updated ->
                                        onUpdateState(state.copy(fieldOpsV430 = updated))
                                    },
                                    onToast = onToast
                                )

                                UnitServicePlanBuilderBentoCard(
                                    state = state,
                                    selectedUnitId = selectedUnitId,
                                    onSelectUnitId = { uid -> onSelectUnit(uid, false) },
                                    onUpdateState = onUpdateState,
                                    onToast = onToast
                                )

                                BentoCard {
                                    Text(
                                        "2027 Renewal, AOL Bridging & SAFEguarding",
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    state.renewalBridgingChecklist.forEach { item ->
                                        TonalListTile(
                                            onClick = {
                                                onUpdateState(
                                                    state.copy(
                                                        renewalBridgingChecklist = state.renewalBridgingChecklist.map {
                                                            if (it.id == item.id) it.copy(completed = !it.completed) else it
                                                        }
                                                    )
                                                )
                                            }
                                        ) {
                                            ChecklistRow(
                                                item = item,
                                                onToggle = {
                                                    onUpdateState(
                                                        state.copy(
                                                            renewalBridgingChecklist = state.renewalBridgingChecklist.map {
                                                                if (it.id == item.id) it.copy(completed = !it.completed) else it
                                                            }
                                                        )
                                                    )
                                                }
                                            )
                                        }
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ModernTextField(
                                            value = newRenewalDraft,
                                            onValueChange = { newRenewalDraft = it },
                                            label = "Add renewal or AOL bridging item",
                                            modifier = Modifier.weight(1f)
                                        )
                                        ExpressivePrimaryButton(
                                            text = "Add",
                                            onClick = {
                                                if (newRenewalDraft.isNotBlank()) {
                                                    val next = state.renewalBridgingChecklist + ChecklistItem(
                                                        id = "ren-${System.currentTimeMillis()}",
                                                        label = newRenewalDraft.trim()
                                                    )
                                                    onUpdateState(state.copy(renewalBridgingChecklist = next))
                                                    newRenewalDraft = ""
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                "recognition" -> {
                    val rec = state.commissionerRecognition
                    val yptDaysLeft = FieldhouseDomainLogic.daysUntil(rec.yptExpirationDate)
                    val uspDone = state.units.sumOf { u -> (rec.unitServicePlanCheckins[u.id] ?: 0).coerceIn(0, 2) }
                    val uspMax = state.units.size * 2
                    var editingRecDates by remember { mutableStateOf(false) }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 132.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            Wave3CommissionerAwardAuditBentoCard(
                                state = state,
                                onUpdateRecognition = { nextRec ->
                                    onUpdateState(state.copy(commissionerRecognition = nextRec))
                                },
                                onUpdateWave3 = { nextW3 ->
                                    onUpdateState(state.copy(wave3Operations = nextW3))
                                },
                                onToast = onToast
                            )
                        }

                        item {
                            CollapsibleToolsBentoCard(
                                title = "90-Day Forecast, 1-Tap Drafts, Year-End Portfolio, Cadence, UC Map & USP",
                                subtitle = "90-day 5+ contact & Feb 2028 forecast, Key-3/DC drafts, annual summary, Q1–Q4 checkpoints & YPT/CED",
                                toolCount = 7
                            ) {
                                SeasonalVisitCadenceAndFeb2028ForecastBentoCard(
                                    state = state,
                                    onUpdateSeason2Wave2 = { nextS2W2 ->
                                        onUpdateState(state.copy(season2Wave2Operations = nextS2W2))
                                    },
                                    onToast = onToast
                                )

                                Key3AndDistrictOutreachDraftsBentoCard(
                                    state = state,
                                    onToast = onToast
                                )

                                CommissionerAnnualCapstoneBentoCard(
                                    state = state,
                                    onUpdateWave10 = { nextW10 ->
                                        onUpdateState(state.copy(wave10Operations = nextW10))
                                    },
                                    onToast = onToast
                                )

                                QuarterlyCommissionerCadenceBentoCard(
                                    state = state,
                                    onUpdateWave9 = { nextW9 ->
                                        onUpdateState(state.copy(wave9Operations = nextW9))
                                    },
                                    onToast = onToast
                                )

                                CommissionerCorpsCoverageAndRelayBentoCard(
                                    state = state,
                                    senderName = state.profileOverride.name,
                                    onUpdateV410 = { updated ->
                                        onUpdateState(state.copy(districtOpsV410 = updated))
                                    },
                                    onToast = onToast
                                )

                                VolunteerRecognitionSpotterBentoCard(
                                    state = state,
                                    onUpdateV410 = { updated ->
                                        onUpdateState(state.copy(districtOpsV410 = updated))
                                    },
                                    onToast = onToast
                                )

                                BentoCard {
                                    PhotographicCardBanner(
                                        photoResId = R.drawable.photo_frontier_ridge,
                                        badge = "USP $uspDone/$uspMax · RT ${rec.roundtablesAttendedThisYear}/9+ · YPT ${yptDaysLeft}D",
                                        title = "Bi-Annual USP & Credential Dates",
                                        subtitle = "SAFEguarding through ${rec.yptExpirationDate} · CED ${rec.continuingEdDate}",
                                        trailing = {
                                            SmallActionPill(
                                                text = if (editingRecDates) "Done" else "Edit",
                                                onClick = { editingRecDates = !editingRecDates }
                                            )
                                        }
                                    )

                                    if (editingRecDates) {
                                        TonalListTile {
                                            ModernTextField(
                                                value = rec.yptExpirationDate,
                                                onValueChange = { v ->
                                                    onUpdateState(state.copy(commissionerRecognition = rec.copy(yptExpirationDate = v)))
                                                },
                                                label = "SAFEguarding / YPT Expiration (YYYY-MM-DD)",
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            ModernTextField(
                                                value = rec.continuingEdDate,
                                                onValueChange = { v ->
                                                    onUpdateState(state.copy(commissionerRecognition = rec.copy(continuingEdDate = v)))
                                                },
                                                label = "Annual Continuing Ed / CED Date (YYYY-MM-DD)",
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }

                                    TonalListTile {
                                        Text(
                                            "Bi-Annual Unit Service Plan (USP) Reviews (Tap 0..2)",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            state.units.forEach { u ->
                                                val cnt = rec.unitServicePlanCheckins[u.id] ?: 0
                                                SmallActionPill(
                                                    text = "${u.name}: $cnt/2",
                                                    containerColor = if (cnt >= 2) Color(0xFF14532D) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                                    contentColor = if (cnt >= 2) Color(0xFF86EFAC) else MaterialTheme.colorScheme.onSurface,
                                                    onClick = {
                                                        val nextMap = rec.unitServicePlanCheckins.toMutableMap()
                                                        nextMap[u.id] = (cnt + 1) % 3
                                                        onUpdateState(
                                                            state.copy(
                                                                commissionerRecognition = rec.copy(unitServicePlanCheckins = nextMap)
                                                            )
                                                        )
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "vault" -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 132.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            DriveHomeVoiceDebriefBentoCard(
                                state = state,
                                defaultUnitId = selectedUnitId,
                                onUpdateV390 = { updated ->
                                    onUpdateState(state.copy(flagshipV390 = updated))
                                },
                                onSaveVoiceEntries = { entries ->
                                    onUpdateState(state.copy(contacts = entries + state.contacts))
                                },
                                onOpenInContactLogger = { target, prefill ->
                                    onOpenContactLogger(target, prefill)
                                },
                                onToast = onToast
                            )
                        }

                        item {
                            CommissionerVaultAndCheckpointsBentoCard(
                                state = state,
                                onSetPrivacyBlurMode = { locked ->
                                    onUpdateState(state.copy(privacyBlurMode = locked))
                                },
                                onUpdateV400 = { updated ->
                                    onUpdateState(state.copy(platformV400 = updated))
                                },
                                onRestoreCheckpoint = { restored, label ->
                                    onUpdateState(restored)
                                    onToast("Restored checkpoint: \"$label\"")
                                },
                                onToast = onToast
                            )
                        }

                        item {
                            CollapsibleToolsBentoCard(
                                title = "Live Unit Visit Scratchpad, Printable Handouts & Pixel Watch 4 Companion",
                                subtitle = "\"In the Basement Now\" scratchpad -> contact log, committee/Key-3 sheets, and Pixel Watch 4 sync",
                                toolCount = 3
                            ) {
                                LiveUnitVisitScratchpadBentoCard(
                                    state = state,
                                    scopedUnitId = selectedUnitId.takeIf { id -> state.units.any { it.id == id } },
                                    onUpdateSeason2Wave1 = { nextS2W1 ->
                                        onUpdateState(state.copy(season2Wave1Operations = nextS2W1))
                                    },
                                    onSaveLoggedContact = { entry ->
                                        onUpdateState(state.copy(contacts = listOf(entry) + state.contacts))
                                    },
                                    onToast = onToast
                                )

                                VisualBriefAndCommitteeBentoSuite(
                                    state = state,
                                    defaultTemplateId = "unit-key3-2027-sheet",
                                    defaultCommitteeRole = "dc-huddle",
                                    onToast = onToast
                                )

                                PixelWatch4CompanionBentoCard(
                                    state = state,
                                    onToast = onToast
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoundtableHubContent(
    state: FieldhouseState,
    @Suppress("UNUSED_PARAMETER") isCampfire: Boolean,
    controlledSection: String? = null,
    onSectionChange: ((String) -> Unit)? = null,
    onUpdateState: (FieldhouseState) -> Unit,
    onOpenQrSheet: (AndroidQrSheetPayload) -> Unit,
    onOpenQrScanner: () -> Unit,
    onOpenIcsImporter: () -> Unit,
    onOpenMonthlyReport: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var internalSubView by remember { mutableStateOf("cadence") }
    val rawSubView = controlledSection ?: internalSubView
    val subView = when (rawSubView) {
        "directory" -> "directory"
        "activities", "judge" -> "activities"
        else -> "cadence"
    }
    fun setSubView(next: String) {
        internalSubView = next
        onSectionChange?.invoke(next)
    }
    var editingStaffNotes by remember { mutableStateOf(false) }
    var editingWorkshop by remember { mutableStateOf(false) }
    val rt = state.roundtable
    val visibleActivities = state.districtActivities.filter { !state.frontierOnlyFilter || it.isFrontier }
    val hiddenCount = state.districtActivities.count { !it.isFrontier }

    val buildPromo = {
        buildString {
            appendLine("📣 FRONTIER DISTRICT ROUNDTABLE — 2ND WEDNESDAY (${rt.nextMeetingDate})")
            appendLine("Location: ${rt.location}")
            appendLine("• 6:15 PM: Commissioner Staff Huddle (Andy Rimby & Abby Wertman)")
            appendLine("• 7:00 PM: Frontier District Roundtable & Breakouts")
            appendLine()
            appendLine("🌲 Featured Session: ${rt.workshopBreakoutTopic}")
            appendLine("Theme: ${rt.workshopMonthTheme}")
            appendLine("Key Takeaways: ${rt.workshopTakeaways}")
            append("— ${state.profileOverride.name}, Frontier District Roundtable & Activities Team")
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            PhotographicStageCard(
                photoResId = R.drawable.photo_klondike_sled,
                eyebrow = "2ND WEDNESDAY · ${rt.nextMeetingDate}",
                title = when (subView) {
                    "directory" -> "Frontier 44-Unit Directory"
                    "activities" -> "Frontier District Events & Standings"
                    else -> "Frontier Oley Roundtable"
                },
                subtitle = rt.location,
                stats = listOf(
                    "Cadence" to "6:15 / 7:00",
                    "Events" to "${visibleActivities.size}",
                    "Filter" to if (state.frontierOnlyFilter) "Frontier" else "Council"
                ),
                trailingHeader = {
                    ActionOverflowMenuButton(
                        options = listOf(
                            OverflowMenuOption("Monthly Frontier Report", Icons.Rounded.Description) {
                                onOpenMonthlyReport()
                            },
                            OverflowMenuOption("Scan Station or Crate QR", Icons.Rounded.QrCodeScanner) {
                                onOpenQrScanner()
                            },
                            OverflowMenuOption("Import .ics Calendar Feed", Icons.Rounded.EventAvailable) {
                                onOpenIcsImporter()
                            },
                            OverflowMenuOption(
                                if (state.frontierOnlyFilter) "Show Council-Wide ($hiddenCount hidden)" else "Enable Frontier Only Filter",
                                Icons.Rounded.FilterAlt
                            ) {
                                onUpdateState(state.copy(frontierOnlyFilter = !state.frontierOnlyFilter))
                            }
                        )
                    )
                }
            )
        }

        item {
            SegmentedSubViewBar(
                items = listOf(
                    "cadence" to "Oley Roundtable",
                    "activities" to "Events & Judge (${visibleActivities.size})",
                    "directory" to "44-Unit Directory"
                ),
                selectedId = subView,
                onSelect = { setSubView(it) }
            )
        }

        when (subView) {
            "cadence" -> {
                item {
                    BentoCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "2ND WEDNESDAY (${rt.nextMeetingDate})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "6:15 PM Commissioner → 7:00 PM RT",
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SmallActionPill(
                                    text = "Maps",
                                    icon = Icons.Rounded.NearMe,
                                    onClick = { FieldhouseCoachingAndReport.openGoogleMapsNavigation(context, rt.location) }
                                )
                                ActionOverflowMenuButton(
                                    options = listOf(
                                        OverflowMenuOption("Roll Forward to Next 2nd Wed", Icons.Rounded.Update) {
                                            val nextWed = computeNextMonthSecondWednesday(rt.nextMeetingDate)
                                            onUpdateState(
                                                state.copy(
                                                    roundtable = rt.copy(
                                                        nextMeetingDate = nextWed,
                                                        commissionerStaffAgenda = rt.commissionerStaffAgenda.map { it.copy(completed = false) },
                                                        roundtableOpeningAgenda = rt.roundtableOpeningAgenda.map { it.copy(completed = false) }
                                                    )
                                                )
                                            )
                                            onToast("Rolled forward to 2nd Wednesday ($nextWed)")
                                        }
                                    )
                                )
                            }
                        }

                        TonalListTile {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "6:15 PM · Commissioner Staff Block",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (!state.privacyBlurMode) {
                                    SmallActionPill(
                                        text = if (editingStaffNotes) "Done" else "Edit Note",
                                        onClick = { editingStaffNotes = !editingStaffNotes }
                                    )
                                }
                            }
                            rt.commissionerStaffAgenda.forEach { item ->
                                ChecklistRow(
                                    item = item,
                                    onToggle = {
                                        onUpdateState(
                                            state.copy(
                                                roundtable = rt.copy(
                                                    commissionerStaffAgenda = rt.commissionerStaffAgenda.map {
                                                        if (it.id == item.id) it.copy(completed = !it.completed) else it
                                                    }
                                                )
                                            )
                                        )
                                    }
                                )
                            }
                            if (state.privacyBlurMode) {
                                Text(
                                    com.chadgeist.frontierfieldhouse.util.FieldhouseV310Logic.maskConfidentialText(
                                        rt.commissionerPrivateNotes,
                                        true
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else if (editingStaffNotes) {
                                ModernTextField(
                                    value = rt.commissionerPrivateNotes,
                                    onValueChange = { next ->
                                        onUpdateState(state.copy(roundtable = rt.copy(commissionerPrivateNotes = next)))
                                    },
                                    label = "6:15 PM Private Staff Notes (Andy & Abby)",
                                    singleLine = false,
                                    minLines = 2,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else if (rt.commissionerPrivateNotes.isNotBlank()) {
                                Text(
                                    rt.commissionerPrivateNotes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        TonalListTile {
                            Text(
                                "7:00 PM · Frontier District Roundtable Block",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            rt.roundtableOpeningAgenda.forEach { item ->
                                ChecklistRow(
                                    item = item,
                                    onToggle = {
                                        onUpdateState(
                                            state.copy(
                                                roundtable = rt.copy(
                                                    roundtableOpeningAgenda = rt.roundtableOpeningAgenda.map {
                                                        if (it.id == item.id) it.copy(completed = !it.completed) else it
                                                    }
                                                )
                                            )
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                item {
                    BentoCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    rt.workshopMonthTheme.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    rt.workshopBreakoutTopic,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SmallActionPill(
                                    text = if (editingWorkshop) "Done" else "Edit",
                                    onClick = { editingWorkshop = !editingWorkshop }
                                )
                                ActionOverflowMenuButton(
                                    options = listOf(
                                        OverflowMenuOption("Share Promo Blurb", Icons.Rounded.Share) {
                                            sharePlainText(context, "Frontier District Roundtable", buildPromo())
                                        }
                                    )
                                )
                            }
                        }
                        if (editingWorkshop) {
                            ModernTextField(
                                value = rt.workshopMonthTheme,
                                onValueChange = { onUpdateState(state.copy(roundtable = rt.copy(workshopMonthTheme = it))) },
                                label = "Month & Theme",
                                modifier = Modifier.fillMaxWidth()
                            )
                            ModernTextField(
                                value = rt.workshopBreakoutTopic,
                                onValueChange = { onUpdateState(state.copy(roundtable = rt.copy(workshopBreakoutTopic = it))) },
                                label = "Breakout Topic",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        TonalListTile {
                            rt.workshopChecklist.forEach { chk ->
                                ChecklistRow(
                                    item = chk,
                                    onToggle = {
                                        onUpdateState(
                                            state.copy(
                                                roundtable = rt.copy(
                                                    workshopChecklist = rt.workshopChecklist.map {
                                                        if (it.id == chk.id) it.copy(completed = !it.completed) else it
                                                    }
                                                )
                                            )
                                        )
                                    }
                                )
                            }
                        }
                        ExpressivePrimaryButton(
                            text = "Copy Promo Blurb",
                            icon = Icons.Rounded.ContentCopy,
                            onClick = {
                                copyToClipboard(context, "Roundtable Promo Blurb", buildPromo())
                                onToast("Copied Frontier Roundtable promo blurb")
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                item {
                    RtRollCallToMyScoutingBridgeBentoCard(
                        state = state,
                        onUpdateV410 = { updated ->
                            onUpdateState(state.copy(districtOpsV410 = updated))
                        },
                        onBatchSaveContacts = { newEntries ->
                            onUpdateState(state.copy(contacts = newEntries + state.contacts))
                        },
                        onToast = onToast
                    )
                }

                item {
                    val rtLens = remember(state.season2Wave10Operations) {
                        com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave10Logic
                            .evaluateActiveSeasonalLens(state)
                    }
                    val rtPills = remember(state) {
                        com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave10Logic
                            .buildAllDrawerHeaderSummaryPills(state).rtDrawerPills
                    }
                    CollapsibleToolsBentoCard(
                        title = "12-Mo Breakout Library & Table Prompts, 44-Unit UC Map, School Flyers & QR",
                        subtitle = "Categorized tools: 12-Mo Library, Flyers & Promo · 44-Unit UC Coverage & DC Huddle · Sign-In, Hybrid & QR",
                        toolCount = 16,
                        preferredCategoryIndex = rtLens.meta.preferredRtCatIndex,
                        summaryPills = rtPills,
                        categories = listOf(
                            "12-Mo Library, Flyers & Promo" to {
                                OleyRtInteractiveBreakoutsAndLibraryBentoCard(
                                    state = state,
                                    onUpdateSeason2Wave11 = { nextS2W11 ->
                                        onUpdateState(state.copy(season2Wave11Operations = nextS2W11))
                                    },
                                    onUpdateSeason2Wave12 = { nextS2W12 ->
                                        onUpdateState(state.copy(season2Wave12Operations = nextS2W12))
                                    },
                                    onUpdateSeason2Wave13 = { nextS2W13 ->
                                        onUpdateState(state.copy(season2Wave13Operations = nextS2W13))
                                    },
                                    onOpenQrSheet = onOpenQrSheet,
                                    onToast = onToast
                                )
                                DistrictCommunityFlyerMatrixBentoCard(
                                    state = state,
                                    onUpdateSeason2Wave6 = { nextS2W6 ->
                                        onUpdateState(state.copy(season2Wave6Operations = nextS2W6))
                                    },
                                    onToast = onToast
                                )
                                RtOutdoorPromoAndCamporeeBentoCard(
                                    state = state,
                                    onUpdateSeason2Wave4 = { nextS2W4 ->
                                        onUpdateState(state.copy(season2Wave4Operations = nextS2W4))
                                    },
                                    onToast = onToast
                                )
                                RtCubBreakoutClinicPlannerBentoCard(
                                    state = state,
                                    onUpdateSeason2Wave3 = { nextS2W3 ->
                                        onUpdateState(state.copy(season2Wave3Operations = nextS2W3))
                                    },
                                    onToast = onToast
                                )
                                FrontierDistrictMomentumForecastBentoCard(
                                    state = state,
                                    onUpdateSeason2Wave2 = { nextS2W2 ->
                                        onUpdateState(state.copy(season2Wave2Operations = nextS2W2))
                                    },
                                    onToast = onToast
                                )
                                RtAnnualThemeCalendarBentoCard(
                                    state = state,
                                    onUpdateWave10 = { nextW10 ->
                                        onUpdateState(state.copy(wave10Operations = nextW10))
                                    },
                                    onToast = onToast
                                )
                            },
                            "44-Unit UC Coverage & DC Huddle" to {
                                DistrictCommissionerCoverageAndAwardsBentoCard(
                                    state = state,
                                    onUpdateSeason2Wave8 = { nextS2W8 ->
                                        onUpdateState(state.copy(season2Wave8Operations = nextS2W8))
                                    },
                                    onToast = onToast
                                )
                                DcHuddleActionTrackerBentoCard(
                                    state = state,
                                    onUpdateWave7 = { nextW7 ->
                                        onUpdateState(state.copy(wave7Operations = nextW7))
                                    },
                                    onToast = onToast
                                )
                                RtGuestSpeakerAndHospitalityBentoCard(
                                    state = state,
                                    onUpdateWave8 = { nextW8 ->
                                        onUpdateState(state.copy(wave8Operations = nextW8))
                                    },
                                    onToast = onToast
                                )
                                RoundtableTakeHomePacketBentoCard(
                                    state = state,
                                    onUpdateWave5 = { nextW5 ->
                                        onUpdateState(state.copy(wave5Operations = nextW5))
                                    },
                                    onToast = onToast
                                )
                                RoundtableBreakoutRunOfShowBentoCard(
                                    state = state,
                                    onUpdateWave6 = { nextW6 ->
                                        onUpdateState(state.copy(wave6Operations = nextW6))
                                    },
                                    onToast = onToast
                                )
                                Wave4PostRtRecapAndMissingOutreachBentoCard(
                                    state = state,
                                    onToast = onToast
                                )
                            },
                            "Sign-In, Hybrid & QR" to {
                                RtSignInPosterAndStreakTrackerBentoCard(
                                    state = state,
                                    onUpdateSeason2Wave1 = { nextS2W1 ->
                                        onUpdateState(state.copy(season2Wave1Operations = nextS2W1))
                                    },
                                    onOpenQrSheet = onOpenQrSheet,
                                    onToast = onToast
                                )
                                HybridRoundtableProducerBentoCard(
                                    state = state,
                                    onUpdateV410 = { updated ->
                                        onUpdateState(state.copy(districtOpsV410 = updated))
                                    },
                                    onToast = onToast
                                )
                                RtLiveTopicPollAndIcsBentoCard(
                                    state = state,
                                    onUpdateV430 = { updated ->
                                        onUpdateState(state.copy(fieldOpsV430 = updated))
                                    },
                                    onUpdateV410 = { updated ->
                                        onUpdateState(state.copy(districtOpsV410 = updated))
                                    },
                                    onToast = onToast
                                )
                                OfflineQrFieldhouseBeamBentoCard(
                                    state = state,
                                    onImportStationPacket = { stName, importedEntries ->
                                        val sj = state.stationJudge
                                        val nextMulti = sj.multiStationScores.toMutableMap().apply {
                                            put(stName, importedEntries)
                                        }
                                        onUpdateState(
                                            state.copy(
                                                stationJudge = sj.copy(multiStationScores = nextMulti)
                                            )
                                        )
                                        onToast("Imported ${importedEntries.size} patrol score(s) from $stName")
                                    },
                                    onToast = onToast
                                )
                            }
                        )
                    )
                }
            }

            "activities" -> {
                item {
                    Wave4KlondikeLeaderboardAndCertsBentoCard(
                        state = state,
                        onUpdateWave4 = { nextW4 ->
                            onUpdateState(state.copy(wave4Operations = nextW4))
                        },
                        onToast = onToast
                    )
                }

                items(visibleActivities, key = { it.id }) { act ->
                    val actPhoto = when {
                        act.title.contains("Klondike", ignoreCase = true) -> R.drawable.photo_klondike_sled
                        act.title.contains("First Aid", ignoreCase = true) -> R.drawable.photo_compass_topo
                        else -> R.drawable.photo_frontier_ridge
                    }
                    BentoCard {
                        PhotographicCardBanner(
                            photoResId = actPhoto,
                            badge = if (act.isFrontier) "FRONTIER · ${act.stage.uppercase()}" else "COUNCIL · ${act.stage.uppercase()}",
                            title = act.title,
                            subtitle = "${act.dateLabel} · ${act.volunteerLeads}",
                            height = 146.dp,
                            trailing = {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SmallActionPill(
                                        text = "Brief",
                                        icon = Icons.Rounded.ContentCopy,
                                        onClick = {
                                            val brief = "${act.title} (${act.dateLabel})\nPatrols: ${act.patrolCount}\nLeads: ${act.volunteerLeads}\nGear: ${act.gearBins}\nFacility: ${act.facilityNotes}"
                                            copyToClipboard(context, act.title, brief)
                                            onToast("Copied ${act.title} brief")
                                        }
                                    )
                                    ActionOverflowMenuButton(
                                        options = listOf(
                                            OverflowMenuOption("QR / Print Station Sheet", Icons.Rounded.QrCode2) {
                                                val full = buildString {
                                                    appendLine("FRONTIER STATION CARD — ${act.title.uppercase()}")
                                                    appendLine("${act.dateLabel} | Stage: ${act.stage} | Patrols: ${act.patrolCount}")
                                                    appendLine("Leads: ${act.volunteerLeads}")
                                                    appendLine("Gear Bins: ${act.gearBins}")
                                                    appendLine("Facility: ${act.facilityNotes}")
                                                    appendLine()
                                                    act.checklist.forEach { c ->
                                                        appendLine("${if (c.completed) "[x]" else "[ ]"} ${c.label}")
                                                    }
                                                }
                                                onOpenQrSheet(
                                                    AndroidQrSheetPayload(
                                                        isReport = false,
                                                        title = act.title,
                                                        subtitle = "${act.dateLabel} • ${act.patrolCount} Patrols",
                                                        qrText = full,
                                                        fullText = full
                                                    )
                                                )
                                            }
                                        )
                                    )
                                }
                            }
                        )

                        TonalListTile {
                            CounterRow(
                                label = "Registered Patrols",
                                count = act.patrolCount,
                                onDelta = { d ->
                                    onUpdateState(
                                        state.copy(
                                            districtActivities = state.districtActivities.map {
                                                if (it.id == act.id) it.copy(patrolCount = maxOf(0, act.patrolCount + d)) else it
                                            }
                                        )
                                    )
                                }
                            )
                            Text(
                                "${act.gearBins} · ${act.facilityNotes}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }

                        TonalListTile {
                            act.checklist.forEach { chk ->
                                ChecklistRow(
                                    item = chk,
                                    onToggle = {
                                        onUpdateState(
                                            state.copy(
                                                districtActivities = state.districtActivities.map { card ->
                                                    if (card.id == act.id) {
                                                        card.copy(
                                                            checklist = card.checklist.map {
                                                                if (it.id == chk.id) it.copy(completed = !it.completed) else it
                                                            }
                                                        )
                                                    } else card
                                                }
                                            )
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                item {
                    CollapsibleToolsBentoCard(
                        title = "Klondike Sleds & Windchill, Radio Relay, Cub Derby, Capacity, HQ Gate & Judge",
                        subtitle = "Categorized tools: Klondike, Radio & Weather · Cub Derby, Capacity & Gear · Scoring, Gate & Event CRUD",
                        toolCount = 14,
                        categories = listOf(
                            "Klondike, Radio & Weather" to {
                                KlondikeSledAndColdWeatherBentoCard(
                                    state = state,
                                    onUpdateSeason2Wave4 = { nextS2W4 ->
                                        onUpdateState(state.copy(season2Wave4Operations = nextS2W4))
                                    },
                                    onToast = onToast
                                )
                                OfflineRadioAndDeadZoneRelayBentoCard(
                                    state = state,
                                    onUpdateSeason2Wave4 = { nextS2W4 ->
                                        onUpdateState(state.copy(season2Wave4Operations = nextS2W4))
                                    },
                                    onToast = onToast
                                )
                                DistrictEventStaffSafetyBentoCard(
                                    state = state,
                                    onUpdateWave5 = { nextW5 ->
                                        onUpdateState(state.copy(wave5Operations = nextW5))
                                    },
                                    onToast = onToast
                                )
                                DistrictEventSiteAndWeatherContingencyBentoCard(
                                    state = state,
                                    onUpdateWave6 = { nextW6 ->
                                        onUpdateState(state.copy(wave6Operations = nextW6))
                                    },
                                    onToast = onToast
                                )
                            },
                            "Cub Derby, Capacity & Gear" to {
                                DistrictCubFamilyEventPlannerBentoCard(
                                    state = state,
                                    onUpdateSeason2Wave3 = { nextS2W3 ->
                                        onUpdateState(state.copy(season2Wave3Operations = nextS2W3))
                                    },
                                    onToast = onToast
                                )
                                DistrictEventCapacityForecasterBentoCard(
                                    state = state,
                                    onUpdateSeason2Wave2 = { nextS2W2 ->
                                        onUpdateState(state.copy(season2Wave2Operations = nextS2W2))
                                    },
                                    onToast = onToast
                                )
                                DistrictEventGearLockerBentoCard(
                                    state = state,
                                    onUpdateWave10 = { nextW10 ->
                                        onUpdateState(state.copy(wave10Operations = nextW10))
                                    },
                                    onToast = onToast
                                )
                                DistrictEventBudgetAndPatchesBentoCard(
                                    state = state,
                                    onUpdateWave8 = { nextW8 ->
                                        onUpdateState(state.copy(wave8Operations = nextW8))
                                    },
                                    onToast = onToast
                                )
                                ScoutQuestAndSpringCommandBentoCard(
                                    state = state,
                                    onUpdateV410 = { updated ->
                                        onUpdateState(state.copy(districtOpsV410 = updated))
                                    },
                                    onEnsureScoutQuestActivity = { card ->
                                        if (state.districtActivities.none { it.id == card.id }) {
                                            onUpdateState(
                                                state.copy(districtActivities = listOf(card) + state.districtActivities)
                                            )
                                        }
                                    },
                                    onToast = onToast
                                )
                            },
                            "Scoring, Gate & Event CRUD" to {
                                DistrictEventGateAndCommsBentoCard(
                                    state = state,
                                    onUpdateWave9 = { nextW9 ->
                                        onUpdateState(state.copy(wave9Operations = nextW9))
                                    },
                                    onToast = onToast
                                )
                                DistrictEventAfterActionPlaybookBentoCard(
                                    state = state,
                                    onUpdateWave7 = { nextW7 ->
                                        onUpdateState(state.copy(wave7Operations = nextW7))
                                    },
                                    onToast = onToast
                                )
                                Wave3FrontierEventPasteAndCrudBentoCard(
                                    activities = state.districtActivities,
                                    frontierOnly = state.frontierOnlyFilter,
                                    onAddActivity = { created ->
                                        onUpdateState(state.copy(districtActivities = listOf(created) + state.districtActivities))
                                    },
                                    onUpdateActivity = { updated ->
                                        onUpdateState(
                                            state.copy(
                                                districtActivities = state.districtActivities.map {
                                                    if (it.id == updated.id) updated else it
                                                }
                                            )
                                        )
                                    },
                                    onDeleteActivity = { actId ->
                                        onUpdateState(
                                            state.copy(
                                                districtActivities = state.districtActivities.filterNot { it.id == actId }
                                            )
                                        )
                                    },
                                    onAddMilestone = { ms ->
                                        val merged = (state.milestones.filterNot { it.id == ms.id } + ms).sortedBy { it.date }
                                        onUpdateState(state.copy(milestones = merged))
                                    },
                                    onToast = onToast
                                )
                                StationJudgeBentoCard(
                                    stationJudge = state.stationJudge,
                                    onUpdateStationJudge = { updatedJudge ->
                                        onUpdateState(state.copy(stationJudge = updatedJudge))
                                    },
                                    onOpenQrSheet = onOpenQrSheet,
                                    onOpenQrScanner = onOpenQrScanner,
                                    onToast = onToast
                                )
                                MayorHqRaceControlBentoCard(
                                    state = state,
                                    onUpdateV400 = { updated ->
                                        onUpdateState(state.copy(platformV400 = updated))
                                    },
                                    onOpenQrScanner = onOpenQrScanner,
                                    onToast = onToast
                                )
                            }
                        )
                    )
                }
            }

            "directory" -> {
                item {
                    Frontier44UnitMasterDirectoryBentoCard(
                        state = state,
                        onUpdateV410 = { updated ->
                            onUpdateState(state.copy(districtOpsV410 = updated))
                        },
                        onQueuePatrolForEvent = { patrolLabel ->
                            val existing = state.stationJudge.expectedPatrols
                            if (existing.none { it.unitAndPatrolName.equals(patrolLabel, ignoreCase = true) }) {
                                val nextList = existing + StationPatrolDispatchItem(
                                    id = "disp-${System.currentTimeMillis()}",
                                    unitAndPatrolName = patrolLabel,
                                    status = "En Route"
                                )
                                onUpdateState(
                                    state.copy(
                                        stationJudge = state.stationJudge.copy(expectedPatrols = nextList)
                                    )
                                )
                            }
                        },
                        onToast = onToast
                    )
                }

                item {
                    CollapsibleToolsBentoCard(
                        title = "44-Unit Priority Triage, UC Recruiting, Citations & Venues",
                        subtitle = "District priority unit flags, UC recruiting targets, Frontiersman/DAM log, and Oley/HMSR/Fleetwood presets",
                        toolCount = 3
                    ) {
                        Frontier44DistrictTriageBentoCard(
                            state = state,
                            onUpdateWave9 = { nextW9 ->
                                onUpdateState(state.copy(wave9Operations = nextW9))
                            },
                            onToast = onToast
                        )

                        VolunteerRecognitionSpotterBentoCard(
                            state = state,
                            onUpdateV410 = { updated ->
                                onUpdateState(state.copy(districtOpsV410 = updated))
                            },
                            onToast = onToast
                        )

                        VerifiedFrontierVenuesBentoCard(
                            existingMilestones = state.milestones,
                            v370 = state.fieldOpsV370,
                            onUpdateV370 = { updated ->
                                onUpdateState(state.copy(fieldOpsV370 = updated))
                            },
                            onAddMilestone = { ms ->
                                val merged = (state.milestones.filterNot { it.id == ms.id } + ms).sortedBy { it.date }
                                onUpdateState(state.copy(milestones = merged))
                            },
                            onAddActivity = { act ->
                                onUpdateState(state.copy(districtActivities = listOf(act) + state.districtActivities))
                            },
                            onToast = onToast
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Troop377Content(
    state: FieldhouseState,
    @Suppress("UNUSED_PARAMETER") isCampfire: Boolean,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onUpdateState: (FieldhouseState) -> Unit,
    onOpenQrSheet: (AndroidQrSheetPayload) -> Unit,
    onOpenQrScanner: () -> Unit,
    onOpenNfcScan: () -> Unit,
    onWriteNfcTag: (String, String) -> Unit,
    onOpenRedLantern: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var subView by remember { mutableStateOf("safety") }
    var collaboratorFilter by remember { mutableStateOf("All") }
    val visibleCampaigns = state.troopCampaigns.filter {
        collaboratorFilter == "All" || it.collaborators.contains(collaboratorFilter)
    }
    val boxCalc = state.fundraiserCalculator
    val hmsr = state.hmsrCamp
    val calc = state.outingCalculator
    val report = remember(calc) { FieldhouseDomainLogic.evaluateOutingCompliance(calc) }

    // Tenting & Truddy counts (local state synced with outing youthCount)
    var maleUnder14 by remember(calc.youthCount) { mutableIntStateOf((calc.youthCount * 6) / 10) }
    var male14Plus by remember(calc.youthCount) { mutableIntStateOf(calc.youthCount - ((calc.youthCount * 6) / 10)) }
    var femaleUnder14 by remember { mutableIntStateOf(if (calc.femaleYouthAttending) 2 else 0) }
    var female14Plus by remember { mutableIntStateOf(0) }

    val youthTents = ((maleUnder14 + 1) / 2) + ((male14Plus + 1) / 2) + ((femaleUnder14 + 1) / 2) + ((female14Plus + 1) / 2)
    val adultTents = calc.registered21PlusLeaders + calc.additionalAdultDrivers

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            PhotographicStageCard(
                photoResId = R.drawable.photo_hmsr_camp,
                eyebrow = "ASM & SPECIAL EVENTS · TROOP 377",
                title = "Troop 377 Expeditions",
                subtitle = calc.outingName,
                stats = listOf(
                    "Fleet" to "${report.totalSeatbelts}b/${report.totalPassengers}",
                    "HMSR" to "${hmsr.youthAttendingCount} Scouts",
                    "Status" to if (report.allCompliant) "GTSS ✓" else "Check"
                )
            )
        }

        item {
            TrailWeatherAndSunsetStrip(defaultLocationId = "hmsr")
        }

        item {
            SegmentedSubViewBar(
                items = listOf(
                    "safety" to "Outing Safety",
                    "fundraisers" to "Fundraisers",
                    "hmsr" to "HMSR Camp",
                    "quartermaster" to "Trail & Gear"
                ),
                selectedId = subView,
                onSelect = { subView = it }
            )
        }

        if (subView == "safety") {
            item {
                Wave3Troop377GtssDepartureGateBentoCard(
                    state = state,
                    onUpdateWave3 = { nextW3 ->
                        onUpdateState(state.copy(wave3Operations = nextW3))
                    },
                    onToast = onToast
                )
            }

            // Outing Seatbelt, Ratio & Tenting/Truddy Rule Checker (Primary)
            item {
                BentoCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "OUTING RULE CHECKER · 2027 GTSS",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "Seatbelts, Two-Deep & Tenting",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                        StatusCapsule(
                            text = if (report.allCompliant) "GTSS SAFE ✓" else "CHECK RULES",
                            containerColor = if (report.allCompliant) Color(0xFF15803D) else Color(0xFFB91C1C),
                            contentColor = Color.White
                        )
                    }

                    TonalListTile {
                        CounterRow(
                            label = "Youth Attending",
                            count = calc.youthCount,
                            onDelta = { d -> onUpdateState(state.copy(outingCalculator = calc.copy(youthCount = maxOf(0, calc.youthCount + d)))) }
                        )
                        CounterRow(
                            label = "Registered 21+ Leaders (Non-MBC-Only)",
                            count = calc.registered21PlusLeaders,
                            onDelta = { d -> onUpdateState(state.copy(outingCalculator = calc.copy(registered21PlusLeaders = maxOf(0, calc.registered21PlusLeaders + d)))) }
                        )
                        CounterRow(
                            label = "Other Adult Drivers (18+)",
                            count = calc.additionalAdultDrivers,
                            onDelta = { d -> onUpdateState(state.copy(outingCalculator = calc.copy(additionalAdultDrivers = maxOf(0, calc.additionalAdultDrivers + d)))) }
                        )
                        CounterRow(
                            label = "Registered Female 21+ Leaders",
                            count = calc.registeredFemale21PlusLeaders,
                            onDelta = { d -> onUpdateState(state.copy(outingCalculator = calc.copy(registeredFemale21PlusLeaders = maxOf(0, calc.registeredFemale21PlusLeaders + d)))) }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = calc.isOvernight,
                                    onCheckedChange = { onUpdateState(state.copy(outingCalculator = calc.copy(isOvernight = it))) }
                                )
                                Text("Overnight", style = MaterialTheme.typography.bodySmall)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = calc.femaleYouthAttending,
                                    onCheckedChange = { onUpdateState(state.copy(outingCalculator = calc.copy(femaleYouthAttending = it))) }
                                )
                                Text("Female Youth", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    TonalListTile {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Two-Leg Carpool (${report.totalPassengers} riders)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "→ Fri Out: ${report.outboundSeatbelts}b · ← Sun Back: ${report.returnSeatbelts}b",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            SmallActionPill(
                                text = "+ Add Car",
                                onClick = {
                                    val nextVeh = calc.vehicles + OutingVehicle(
                                        "veh-${System.currentTimeMillis()}",
                                        "Vehicle ${calc.vehicles.size + 1}",
                                        5,
                                        false,
                                        leg = "both"
                                    )
                                    onUpdateState(state.copy(outingCalculator = calc.copy(vehicles = nextVeh)))
                                }
                            )
                        }

                        calc.vehicles.forEach { v ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(v.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                        SmallActionPill(
                                            text = com.chadgeist.frontierfieldhouse.util.FieldhouseV340Logic.formatVehicleLegLabel(v.leg),
                                            containerColor = if (v.leg != "both" && v.leg.isNotBlank()) Color(0xFF0C4A6E) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = if (v.leg != "both" && v.leg.isNotBlank()) Color(0xFFBAE6FD) else MaterialTheme.colorScheme.onSurface,
                                            onClick = {
                                                val nextLeg = com.chadgeist.frontierfieldhouse.util.FieldhouseV340Logic.cycleVehicleLeg(v.leg)
                                                onUpdateState(
                                                    state.copy(
                                                        outingCalculator = calc.copy(
                                                            vehicles = calc.vehicles.map {
                                                                if (it.id == v.id) it.copy(leg = nextLeg) else it
                                                            }
                                                        )
                                                    )
                                                )
                                            }
                                        )
                                    }
                                    Text(
                                        if (v.parentOnlyOwnChild) "[x] Parent + own child ONLY" else "[ ] Shared carpool (tap to toggle)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.clickable {
                                            onUpdateState(
                                                state.copy(
                                                    outingCalculator = calc.copy(
                                                        vehicles = calc.vehicles.map {
                                                            if (it.id == v.id) it.copy(parentOnlyOwnChild = !v.parentOnlyOwnChild) else it
                                                        }
                                                    )
                                                )
                                            )
                                        }
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            onUpdateState(
                                                state.copy(
                                                    outingCalculator = calc.copy(
                                                        vehicles = calc.vehicles.map {
                                                            if (it.id == v.id) it.copy(seatbelts = maxOf(1, v.seatbelts - 1)) else it
                                                        }
                                                    )
                                                )
                                            )
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Remove, contentDescription = "Less belts")
                                    }
                                    Text("${v.seatbelts}", fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace)
                                    IconButton(
                                        onClick = {
                                            onUpdateState(
                                                state.copy(
                                                    outingCalculator = calc.copy(
                                                        vehicles = calc.vehicles.map {
                                                            if (it.id == v.id) it.copy(seatbelts = v.seatbelts + 1) else it
                                                        }
                                                    )
                                                )
                                            )
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = "More belts")
                                    }
                                    if (calc.vehicles.size > 1) {
                                        IconButton(
                                            onClick = {
                                                onUpdateState(
                                                    state.copy(
                                                        outingCalculator = calc.copy(
                                                            vehicles = calc.vehicles.filter { it.id != v.id }
                                                        )
                                                    )
                                                )
                                            }
                                        ) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Remove vehicle")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Compact 4-Tile Visual GTSS Status Bar (Two-Deep, Female 21+, Fri Outbound, Sun Return)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "2-Deep 21+" to report.hasTwoDeep21Plus,
                            "Female 21+" to report.femaleLeaderSatisfied,
                            "Fri Out" to report.outboundCompliant,
                            "Sun Back" to report.returnCompliant
                        ).forEach { (lbl, ok) ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (ok) Color(0xFF0F2E1E) else Color(0xFF450A0A),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = if (ok) "✓" else "⚠",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (ok) Color(0xFF6EE7B7) else Color(0xFFFCA5A5)
                                    )
                                    Text(
                                        text = lbl,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Scouts BSA Separate Tenting & Truddy Estimator
                    if (calc.isOvernight) {
                        TonalListTile {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Separate Tenting & Truddy",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    "${youthTents}Y + ${adultTents}A Tents",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            CounterRow("Male Youth (11–13)", maleUnder14) { maleUnder14 = maxOf(0, maleUnder14 + it) }
                            CounterRow("Male Youth (14–17)", male14Plus) { male14Plus = maxOf(0, male14Plus + it) }
                            CounterRow("Female Youth (11–13)", femaleUnder14) { femaleUnder14 = maxOf(0, femaleUnder14 + it) }
                            CounterRow("Female Youth (14–17)", female14Plus) { female14Plus = maxOf(0, female14Plus + it) }
                        }
                    }

                    ExpressivePrimaryButton(
                        text = "Copy Outing Safety Plan",
                        icon = Icons.Rounded.ContentCopy,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            val plan = "TROOP 377 OUTING PRE-FLIGHT\nRiders: ${calc.youthCount} Youth + ${calc.registered21PlusLeaders + calc.additionalAdultDrivers} Adults\nSeatbelts: ${report.totalSeatbelts} belts (${if (report.allCompliant) "GTSS SAFE" else "CHECK RULES"})\nTenting: ~$youthTents Youth Tents + $adultTents Separate Adult Tents"
                            copyToClipboard(context, "Outing Safety Plan", plan)
                            onToast("Copied Outing Safety Pre-Flight Plan!")
                        }
                    )
                }
            }

            item {
                FieldSafetyAndLightningBentoCard(
                    safety = state.fieldSafety,
                    onUpdateSafety = { updatedSafety ->
                        val prevThunder = state.fieldSafety.lastThunderEpochMs
                        val nextThunder = updatedSafety.lastThunderEpochMs
                        onUpdateState(state.copy(fieldSafety = updatedSafety))
                        if (nextThunder != null && nextThunder != prevThunder) {
                            com.chadgeist.frontierfieldhouse.util.FieldhouseActiveTimerNotifier
                                .startThunderHoldNotification(context, nextThunder)
                        }
                    },
                    onOpenRedLantern = onOpenRedLantern,
                    onToast = onToast
                )
            }

            item {
                CollapsibleToolsBentoCard(
                    title = "Patrol Method & ASM Roles, Parent Sheet, AHMR Audit, Service, Daylight & Budget",
                    subtitle = "Youth PLC & ASM coaching matrix, parent sheet, AHMR binder check, Good Turn hours, sunrise-sunset & EMS, and budget",
                    toolCount = 7
                ) {
                    TroopPatrolMethodAndPlcCoachingBentoCard(
                        state = state,
                        defaultTroopId = "troop-377",
                        showTroop377AsmMatrix = true,
                        onUpdateSeason2Wave11 = { nextS2W11 ->
                            onUpdateState(state.copy(season2Wave11Operations = nextS2W11))
                        },
                        onToast = onToast
                    )

                    Troop377ParentInfoSheetBentoCard(
                        state = state,
                        onUpdateSeason2Wave1 = { nextS2W1 ->
                            onUpdateState(state.copy(season2Wave1Operations = nextS2W1))
                        },
                        onToast = onToast
                    )

                    Troop377HealthBinderAuditBentoCard(
                        state = state,
                        onUpdateWave10 = { nextW10 ->
                            onUpdateState(state.copy(wave10Operations = nextW10))
                        },
                        onToast = onToast
                    )

                    Troop377ServiceAndConservationBentoCard(
                        state = state,
                        onUpdateWave7 = { nextW7 ->
                            onUpdateState(state.copy(wave7Operations = nextW7))
                        },
                        onToast = onToast
                    )

                    OfflineDaylightAlmanacAndEapBentoCard(
                        state = state,
                        onUpdateV430 = { updated ->
                            onUpdateState(state.copy(fieldOpsV430 = updated))
                        },
                        onToast = onToast
                    )

                    OutingCostAndGrubmasterBentoCard(
                        calculator = calc,
                        onUpdateCalculator = { updatedCalc ->
                            onUpdateState(state.copy(outingCalculator = updatedCalc))
                        },
                        onToast = onToast
                    )

                    Troop377OutingAutopilotBentoCard(
                        state = state,
                        onUpdateQuartermaster = { updatedQm ->
                            onUpdateState(state.copy(quartermasterDuty = updatedQm))
                        },
                        onToast = onToast
                    )
                }
            }
        }

        if (subView == "fundraisers") {
            item {
                Wave3Troop377ReconciliationAndCrudBentoCard(
                    state = state,
                    onUpdateCampaign = { updatedCamp ->
                        onUpdateState(
                            state.copy(
                                troopCampaigns = state.troopCampaigns.map {
                                    if (it.id == updatedCamp.id) updatedCamp else it
                                }
                            )
                        )
                    },
                    onDeleteCampaign = { campId ->
                        onUpdateState(
                            state.copy(
                                troopCampaigns = state.troopCampaigns.filterNot { it.id == campId }
                            )
                        )
                    },
                    onToast = onToast
                )
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (listOf("All") + FieldhouseSeedAndCodec.TROOP_377_TEAM).forEach { person ->
                        val active = collaboratorFilter == person
                        SmallActionPill(
                            text = person,
                            onClick = { collaboratorFilter = person },
                            containerColor = if (active) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = if (active) Pine950 else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            item {
                var newCampTitle by remember { mutableStateOf("") }
                var newCampDate by remember { mutableStateOf("") }
                BentoCard {
                    Text(
                        text = if (visibleCampaigns.isEmpty()) "No Troop 377 Events Yet — Add Manually or Sync Gmail/Calendar"
                        else "Add Troop 377 Event or Fundraiser",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newCampTitle,
                            onValueChange = { newCampTitle = it },
                            label = { Text("Event / Fundraiser Title") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = newCampDate,
                            onValueChange = { newCampDate = it },
                            label = { Text("Date") },
                            singleLine = true,
                            modifier = Modifier.weight(0.65f)
                        )
                        Button(
                            onClick = {
                                val t = newCampTitle.trim()
                                if (t.isNotEmpty()) {
                                    val created = TroopEventCampaign(
                                        id = "camp-${System.currentTimeMillis()}",
                                        title = t,
                                        status = "Active",
                                        keyDateLabel = newCampDate.trim().ifBlank { "Upcoming · Troop 377" },
                                        cutoffNote = "",
                                        sortingAndDeliveryPlan = "",
                                        summaryNotes = "",
                                        collaborators = listOf("Chad Geist"),
                                        targetUnitsOrGoal = "Troop 377",
                                        currentProgressLabel = "Active planning",
                                        checklist = emptyList()
                                    )
                                    onUpdateState(state.copy(troopCampaigns = listOf(created) + state.troopCampaigns))
                                    newCampTitle = ""
                                    newCampDate = ""
                                    onToast("Added Troop 377 event: $t")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Gold400, contentColor = Pine950)
                        ) {
                            Text("+ Add", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }

            items(visibleCampaigns, key = { it.id }) { camp ->
                BentoCard {
                    PhotographicCardBanner(
                        photoResId = R.drawable.photo_camp_coffee,
                        badge = "${camp.status.uppercase()} · ${camp.keyDateLabel}",
                        title = camp.title,
                        subtitle = camp.currentProgressLabel,
                        trailing = {
                            SmallActionPill(
                                text = "Share",
                                icon = Icons.Rounded.Share,
                                onClick = {
                                    val brief = "${camp.title}\n${camp.keyDateLabel}\nProgress: ${camp.currentProgressLabel}\nCutoff: ${camp.cutoffNote}\n${camp.sortingAndDeliveryPlan}"
                                    sharePlainText(context, camp.title, brief)
                                }
                            )
                        }
                    )
                    TonalListTile {
                        Text("Cutoff: ${camp.cutoffNote}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        Text(
                            camp.sortingAndDeliveryPlan,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                    TonalListTile {
                        camp.checklist.forEach { item ->
                            ChecklistRow(
                                item = item,
                                onToggle = {
                                    onUpdateState(
                                        state.copy(
                                            troopCampaigns = state.troopCampaigns.map { c ->
                                                if (c.id == camp.id) {
                                                    c.copy(
                                                        checklist = c.checklist.map {
                                                            if (it.id == item.id) it.copy(completed = !it.completed) else it
                                                        }
                                                    )
                                                } else c
                                            }
                                        )
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // Master Case & Pickup Ring Calculator
            item {
                val totalDoz = boxCalc.originalGlazedDozens + boxCalc.specialtyAssortedDozens
                val donutCases = (totalDoz + 11) / 12
                val coffeeCases = (boxCalc.givingBeanBags + 15) / 16
                val pickupPct = if (boxCalc.familyPickupSlotsTotal > 0) {
                    (boxCalc.familyPickupSlotsCompleted * 100) / boxCalc.familyPickupSlotsTotal
                } else 0

                BentoCard {
                    PhotographicCardBanner(
                        photoResId = R.drawable.photo_camp_coffee,
                        badge = "FEB 8, 2027 MASTER ORDER",
                        title = "Master Cases & Pickups",
                        subtitle = "$donutCases Donut Cases ($totalDoz doz) · $coffeeCases Coffee Cases",
                        trailing = {
                            SmallActionPill(
                                text = "Order QR",
                                icon = Icons.Rounded.QrCode2,
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                onClick = {
                                    val txt = "TROOP 377 FEB 8, 2027 DELIVERY & SORTING SHEET\n" +
                                        "• Original Glazed: ${boxCalc.originalGlazedDozens} doz | Specialty: ${boxCalc.specialtyAssortedDozens} doz\n" +
                                        "• Total Donuts: $totalDoz doz (~$donutCases cases @ 12 doz/case)\n" +
                                        "• Giving Bean Bags: ${boxCalc.givingBeanBags} (~$coffeeCases cases @ 16 bags/case)\n" +
                                        "• Family Pickups Checked Off: ${boxCalc.familyPickupSlotsCompleted}/${boxCalc.familyPickupSlotsTotal} ($pickupPct%)"
                                    onOpenQrSheet(
                                        AndroidQrSheetPayload(
                                            isReport = false,
                                            title = "Feb 8 Fundraiser Sorting Sheet",
                                            subtitle = "$totalDoz Dozens ($donutCases cases) • ${boxCalc.givingBeanBags} Coffee Bags",
                                            qrText = txt,
                                            fullText = txt
                                        )
                                    )
                                }
                            )
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        VisualRingGaugeStat(
                            label = "Pickups",
                            value = boxCalc.familyPickupSlotsCompleted,
                            target = boxCalc.familyPickupSlotsTotal.coerceAtLeast(1),
                            onDelta = { d ->
                                onUpdateState(
                                    state.copy(
                                        fundraiserCalculator = boxCalc.copy(
                                            familyPickupSlotsCompleted = (boxCalc.familyPickupSlotsCompleted + d)
                                                .coerceIn(0, boxCalc.familyPickupSlotsTotal)
                                        )
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        VisualRingGaugeStat(
                            label = "Glazed Doz",
                            value = boxCalc.originalGlazedDozens,
                            target = 120,
                            onDelta = { d ->
                                onUpdateState(
                                    state.copy(
                                        fundraiserCalculator = boxCalc.copy(
                                            originalGlazedDozens = maxOf(0, boxCalc.originalGlazedDozens + d * 6)
                                        )
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        VisualRingGaugeStat(
                            label = "Coffee Bags",
                            value = boxCalc.givingBeanBags,
                            target = 96,
                            onDelta = { d ->
                                onUpdateState(
                                    state.copy(
                                        fundraiserCalculator = boxCalc.copy(
                                            givingBeanBags = maxOf(0, boxCalc.givingBeanBags + d * 4)
                                        )
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    TonalListTile {
                        CounterRow(
                            label = "Specialty Assorted Dozens",
                            count = boxCalc.specialtyAssortedDozens,
                            onDelta = { d ->
                                onUpdateState(
                                    state.copy(
                                        fundraiserCalculator = boxCalc.copy(
                                            specialtyAssortedDozens = maxOf(0, boxCalc.specialtyAssortedDozens + d * 6)
                                        )
                                    )
                                )
                            }
                        )
                    }
                }
            }

            item {
                val troopEvLens = remember(state.season2Wave10Operations) {
                    com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave10Logic
                        .evaluateActiveSeasonalLens(state)
                }
                val troopEvPills = remember(state) {
                    com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave10Logic
                        .buildAllDrawerHeaderSummaryPills(state).troopEventsDrawerPills
                }
                CollapsibleToolsBentoCard(
                    title = "Multi-Fundraiser & Sponsors, Scout Sunday, Adult Training, Budget & Shifts",
                    subtitle = "Categorized tools: Budget, Settlement & Shifts · Scout Sunday, Adult Training & CoH",
                    toolCount = 11,
                    preferredCategoryIndex = troopEvLens.meta.preferredTroopEventsCatIndex,
                    summaryPills = troopEvPills,
                    categories = listOf(
                        "Budget, Settlement & Shifts" to {
                            Troop377MultiFundraiserAndSponsorStewardshipBentoCard(
                                state = state,
                                onUpdateSeason2Wave14 = { nextS2W14 ->
                                    onUpdateState(state.copy(season2Wave14Operations = nextS2W14))
                                },
                                onToast = onToast
                            )
                            Troop377SeasonalRunwayForecasterBentoCard(
                                state = state,
                                onUpdateSeason2Wave2 = { nextS2W2 ->
                                    onUpdateState(state.copy(season2Wave2Operations = nextS2W2))
                                },
                                onToast = onToast
                            )
                            Troop377FundraiserSettlementBentoCard(
                                state = state,
                                onUpdateWave5 = { nextW5 ->
                                    onUpdateState(state.copy(wave5Operations = nextW5))
                                },
                                onToast = onToast
                            )
                            DeliveryDayTailgateDispatchBentoCard(
                                state = state,
                                onUpdateV430 = { updated ->
                                    onUpdateState(state.copy(fieldOpsV430 = updated))
                                },
                                onToast = onToast
                            )
                            Feb8FundraiserShiftBoardBentoCard(
                                v370 = state.fieldOpsV370,
                                onUpdateV370 = { updated ->
                                    onUpdateState(state.copy(fieldOpsV370 = updated))
                                },
                                onToast = onToast
                            )
                        },
                        "Scout Sunday, Adult Training & CoH" to {
                            Troop377CharterAppreciationAndScoutSundayBentoCard(
                                state = state,
                                onUpdateSeason2Wave6 = { nextS2W6 ->
                                    onUpdateState(state.copy(season2Wave6Operations = nextS2W6))
                                },
                                onToast = onToast
                            )
                            Troop377AdultTrainingAndRecognitionBentoCard(
                                state = state,
                                onUpdateSeason2Wave8 = { nextS2W8 ->
                                    onUpdateState(state.copy(season2Wave8Operations = nextS2W8))
                                },
                                onToast = onToast
                            )
                            Troop377CourtOfHonorPlannerBentoCard(
                                state = state,
                                onUpdateWave10 = { nextW10 ->
                                    onUpdateState(state.copy(wave10Operations = nextW10))
                                },
                                onToast = onToast
                            )
                            Troop377StorefrontBoothBentoCard(
                                state = state,
                                onUpdateWave8 = { nextW8 ->
                                    onUpdateState(state.copy(wave8Operations = nextW8))
                                },
                                onToast = onToast
                            )
                            Troop377SpecialEventHospitalityBentoCard(
                                state = state,
                                onUpdateWave6 = { nextW6 ->
                                    onUpdateState(state.copy(wave6Operations = nextW6))
                                },
                                onToast = onToast
                            )
                            FundraiserCashBoxAndCeremonyBentoSuite(
                                campaignTitle = visibleCampaigns.firstOrNull()?.title ?: "Krispy Kreme & Giving Bean Winter Fundraiser",
                                v360 = state.fieldCommandV360,
                                onUpdateV360 = { updated ->
                                    onUpdateState(state.copy(fieldCommandV360 = updated))
                                },
                                onToast = onToast
                            )
                        }
                    )
                )
            }
        }

        if (subView == "hmsr") {
            item {
                Wave4HmsrSummerCampReadinessBentoCard(
                    state = state,
                    onUpdateHmsrCamp = { nextHmsr ->
                        onUpdateState(state.copy(hmsrCamp = nextHmsr))
                    },
                    onUpdateWave4 = { nextW4 ->
                        onUpdateState(state.copy(wave4Operations = nextW4))
                    },
                    onToast = onToast
                )
            }

            item {
                BentoCard {
                    PhotographicCardBanner(
                        photoResId = R.drawable.photo_hmsr_camp,
                        badge = "HMSR 2027 · SUMMER CAMP",
                        title = "Hawk Mountain Scout Reservation",
                        subtitle = "${hmsr.youthAttendingCount} Scouts Committed · Schuylkill Haven, PA",
                        height = 152.dp,
                        trailing = {
                            SmallActionPill(
                                text = "Maps",
                                icon = Icons.Rounded.NearMe,
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                onClick = {
                                    FieldhouseCoachingAndReport.openGoogleMapsNavigation(
                                        context,
                                        "Hawk Mountain Scout Reservation 402 Blue Mountain Rd Schuylkill Haven PA 17972"
                                    )
                                }
                            )
                        }
                    )

                    TonalListTile {
                        CounterRow(
                            label = "Scouts Committed",
                            count = hmsr.youthAttendingCount,
                            onDelta = { d ->
                                onUpdateState(state.copy(hmsrCamp = hmsr.copy(youthAttendingCount = maxOf(0, hmsr.youthAttendingCount + d))))
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VisualRingGaugeStat(
                            label = "Youth A & B",
                            value = hmsr.youthPartsABCount,
                            target = hmsr.youthAttendingCount.coerceAtLeast(1),
                            onDelta = { d ->
                                onUpdateState(state.copy(hmsrCamp = hmsr.copy(youthPartsABCount = maxOf(0, hmsr.youthPartsABCount + d))))
                            },
                            modifier = Modifier.weight(1f)
                        )
                        VisualRingGaugeStat(
                            label = "Youth Part C",
                            value = hmsr.youthPartCPhysicalCount,
                            target = hmsr.youthAttendingCount.coerceAtLeast(1),
                            onDelta = { d ->
                                onUpdateState(state.copy(hmsrCamp = hmsr.copy(youthPartCPhysicalCount = maxOf(0, hmsr.youthPartCPhysicalCount + d))))
                            },
                            modifier = Modifier.weight(1f)
                        )
                        VisualRingGaugeStat(
                            label = "Adult A+B+C",
                            value = hmsr.adultsPartsABCCount,
                            target = hmsr.adultCoverageRoster.size.coerceAtLeast(2),
                            onDelta = { d ->
                                onUpdateState(state.copy(hmsrCamp = hmsr.copy(adultsPartsABCCount = maxOf(0, hmsr.adultsPartsABCCount + d))))
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    TonalListTile {
                        Text(
                            "Adult Two-Deep Coverage Roster",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        hmsr.adultCoverageRoster.forEach { slot ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${slot.leaderName} · ${slot.coverageWindow}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusCapsule(
                                    text = if (slot.yptCurrent) "YPT ✓" else "CHECK",
                                    containerColor = if (slot.yptCurrent) Color(0xFF14532D) else Color(0xFF7F1D1D),
                                    contentColor = Color.White
                                )
                            }
                        }
                    }
                    TonalListTile {
                        hmsr.depositMilestones.forEach { ms ->
                            ChecklistRow(
                                item = ms,
                                onToggle = {
                                    onUpdateState(
                                        state.copy(
                                            hmsrCamp = hmsr.copy(
                                                depositMilestones = hmsr.depositMilestones.map {
                                                    if (it.id == ms.id) it.copy(completed = !it.completed) else it
                                                }
                                            )
                                        )
                                    )
                                }
                            )
                        }
                    }
                }
            }

            item {
                val hmsrLens = remember(state.season2Wave10Operations) {
                    com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave10Logic
                        .evaluateActiveSeasonalLens(state)
                }
                val hmsrPills = remember(state) {
                    com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave10Logic
                        .buildAllDrawerHeaderSummaryPills(state).troopHmsrDrawerPills
                }
                CollapsibleToolsBentoCard(
                    title = "HMSR 7-Day Rotation & Meds, Campsite Duty, AOL Open House & Map",
                    subtitle = "Categorized tools: HMSR 7-Day Ops, Campsite & Map · AOL Bridging, Eagle & New Scouts",
                    toolCount = 9,
                    preferredCategoryIndex = hmsrLens.meta.preferredTroopHmsrCatIndex,
                    summaryPills = hmsrPills,
                    categories = listOf(
                        "HMSR 7-Day Ops, Campsite & Map" to {
                            Troop377HmsrWeeklongOpsBentoCard(
                                state = state,
                                onUpdateSeason2Wave7 = { nextS2W7 ->
                                    onUpdateState(state.copy(season2Wave7Operations = nextS2W7))
                                },
                                onToast = onToast
                            )
                            Troop377CampsiteDutyAndTentingBentoCard(
                                state = state,
                                onUpdateSeason2Wave4 = { nextS2W4 ->
                                    onUpdateState(state.copy(season2Wave4Operations = nextS2W4))
                                },
                                onToast = onToast
                            )
                            Troop377HmsrSwimAndDietaryBentoCard(
                                state = state,
                                onUpdateWave8 = { nextW8 ->
                                    onUpdateState(state.copy(wave8Operations = nextW8))
                                },
                                onToast = onToast
                            )
                            OfflineHmsrTacticalMapBentoCard(
                                v390 = state.flagshipV390,
                                onUpdateV390 = { updated ->
                                    onUpdateState(state.copy(flagshipV390 = updated))
                                },
                                onOpenQrSheet = onOpenQrSheet,
                                onToast = onToast
                            )
                            val activeWp = state.trailFieldOps.waypoints.find { it.id == state.trailFieldOps.activeWaypointId }
                                ?: state.trailFieldOps.waypoints.firstOrNull()
                            HmsrBellAndCampusCompassBentoCard(
                                activeLat = activeWp?.lat ?: 40.6350,
                                activeLon = activeWp?.lon ?: -76.0280,
                                activeLocationLabel = activeWp?.label ?: "HMSR Parade Field",
                                v360 = state.fieldCommandV360
                            )
                        },
                        "AOL Bridging, Eagle & New Scouts" to {
                            Troop377AolOpenHousePlannerBentoCard(
                                state = state,
                                onUpdateSeason2Wave3 = { nextS2W3 ->
                                    onUpdateState(state.copy(season2Wave3Operations = nextS2W3))
                                },
                                onToast = onToast
                            )
                            Troop377EagleWorkdaySupportBentoCard(
                                state = state,
                                onUpdateWave9 = { nextW9 ->
                                    onUpdateState(state.copy(wave9Operations = nextW9))
                                },
                                onToast = onToast
                            )
                            Troop377NewScoutOnboardingBentoCard(
                                state = state,
                                onUpdateWave6 = { nextW6 ->
                                    onUpdateState(state.copy(wave6Operations = nextW6))
                                },
                                onToast = onToast
                            )
                            Troop377CrossoverAndEarlyBirdBentoCard(
                                state = state,
                                onUpdateV410 = { updated ->
                                    onUpdateState(state.copy(districtOpsV410 = updated))
                                },
                                onToast = onToast
                            )
                        }
                    )
                )
            }
        }

        if (subView == "quartermaster") {
            item {
                QuartermasterAndDutyBentoCard(
                    qm = state.quartermasterDuty,
                    onUpdateQm = { updatedQm ->
                        onUpdateState(state.copy(quartermasterDuty = updatedQm))
                    },
                    onOpenQrSheet = onOpenQrSheet,
                    onOpenQrScanner = onOpenQrScanner,
                    onOpenNfcScan = onOpenNfcScan,
                    onWriteNfcTag = onWriteNfcTag,
                    onToast = onToast
                )
            }

            item {
                CollapsibleToolsBentoCard(
                    title = "Equipment Trailer & Hitch, Patrol Commissary, Tent Drying, GPS & Conferences",
                    subtitle = "PA trailer pre-trip safety, patrol menus & fuel check, tent drying/repair triage, waypoints, and conferences",
                    toolCount = 6
                ) {
                    Troop377TrailerSafetyBentoCard(
                        state = state,
                        onUpdateWave9 = { nextW9 ->
                            onUpdateState(state.copy(wave9Operations = nextW9))
                        },
                        onToast = onToast
                    )

                    Troop377CommissaryAndFuelSafetyBentoCard(
                        state = state,
                        onUpdateWave7 = { nextW7 ->
                            onUpdateState(state.copy(wave7Operations = nextW7))
                        },
                        onToast = onToast
                    )

                    Troop377PostOutingGearTriageBentoCard(
                        state = state,
                        onUpdateWave5 = { nextW5 ->
                            onUpdateState(state.copy(wave5Operations = nextW5))
                        },
                        onToast = onToast
                    )

                    PatrolCommissaryAndMenuBentoCard(
                        patrolNames = state.quartermasterDuty.patrolNames.ifEmpty {
                            listOf("Raven Patrol", "Timberwolf Patrol", "Hawk Patrol", "Cobra Patrol")
                        },
                        outingName = calc.outingName,
                        v360 = state.fieldCommandV360,
                        onUpdateV360 = { updated ->
                            onUpdateState(state.copy(fieldCommandV360 = updated))
                        },
                        onToast = onToast
                    )

                    TrailFieldOpsProColumn(
                        ops = state.trailFieldOps,
                        safety = state.fieldSafety,
                        outingName = calc.outingName,
                        onUpdateOps = { updatedOps ->
                            onUpdateState(state.copy(trailFieldOps = updatedOps))
                        },
                        onUpdateSafety = { updatedSafety ->
                            onUpdateState(state.copy(fieldSafety = updatedSafety))
                        },
                        onOpenQrSheet = onOpenQrSheet,
                        onToast = onToast
                    )

                    AsmConferenceAndBorDeckBentoCard(onToast = onToast)
                }
            }
        }
    }
}

@Composable
private fun Policy2027Content(
    state: FieldhouseState,
    @Suppress("UNUSED_PARAMETER") isCampfire: Boolean,
    onUpdateState: (FieldhouseState) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var subView by remember { mutableStateOf("cards") }
    var search by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("All") }
    var openVerdictId by remember { mutableStateOf<String?>(null) }

    val categories = listOf(
        "All",
        "Pinned",
        "Early 2027 GTSS",
        "Jan 1, 2027 Advancement",
        "Membership & Renewal",
        "SAFEguarding & Tenting"
    )

    val filtered = state.policies.filter { card ->
        val catMatch = when (category) {
            "All" -> true
            "Pinned" -> card.pinned
            else -> card.category == category
        }
        val q = search.trim().lowercase()
        val textMatch = q.isBlank() ||
            card.title.lowercase().contains(q) ||
            card.summary.lowercase().contains(q) ||
            card.citation.lowercase().contains(q) ||
            card.bullets.any { it.lowercase().contains(q) }
        catMatch && textMatch
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            PhotographicStageCard(
                photoResId = R.drawable.photo_compass_topo,
                eyebrow = "SCOUTING AMERICA · 2027 FIELD GUIDE",
                title = "2027 Policy & Redlines",
                subtitle = "GTSS · GTA 7.0.4.3 Grandfathering · Zero-Grace Renewals",
                stats = listOf(
                    "Redlines" to "${state.policies.size}",
                    "Effective" to "2027"
                )
            )
        }

        item {
            SegmentedSubViewBar(
                items = listOf(
                    "cards" to "2027 Policy Cards",
                    "referee" to "Policy Referee"
                ),
                selectedId = subView,
                onSelect = { subView = it }
            )
        }

        if (subView == "cards") {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModernTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = "Search e-scooter, two-deep, truddy, 7.0.4.3...",
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { cat ->
                            val active = category == cat
                            SmallActionPill(
                                text = cat,
                                onClick = { category = cat },
                                containerColor = if (active) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = if (active) Pine950 else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        if (subView == "referee") {
            item {
                Wave4Jan2027AdvancementRefereeBentoCard(onToast = onToast)
            }
            item {
                Policy2027CanWeDoThisSimulatorBentoCard(onToast = onToast)
            }
            item {
                val policyLens = remember(state.season2Wave10Operations) {
                    com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave10Logic
                        .evaluateActiveSeasonalLens(state)
                }
                val policyPills = remember(state) {
                    com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave10Logic
                        .buildAllDrawerHeaderSummaryPills(state).policyDrawerPills
                }
                CollapsibleToolsBentoCard(
                    title = "POR/BOR, Lion/Tiger, Form 34427, Charter/COI, Part C/91U & Winter/BALOO",
                    subtitle = "Categorized tools: Winter, Camping & Hazards · Cub, AOL & Age Matrix · Charter, Part C, 91U & Digital",
                    toolCount = 14,
                    preferredCategoryIndex = policyLens.meta.preferredPolicyCatIndex,
                    summaryPills = policyPills,
                    categories = listOf(
                        "Winter, Camping & Hazards" to {
                            WinterCampingAndHeaterBan2027RefereeBentoCard(onToast = onToast)
                            Camping2027OvernightMatrixBentoCard(onToast = onToast)
                            OutdoorHazards2027RefereeBentoCard(onToast = onToast)
                            TravelAndTrek2027RefereeBentoCard(onToast = onToast)
                        },
                        "Cub, AOL & Age Matrix" to {
                            CubAndAol2027PolicyRefereeBentoCard(onToast = onToast)
                            AgeAppropriate2027ActivityMatrixBentoCard(onToast = onToast)
                            InclusionAndRenewal2027RefereeBentoCard(onToast = onToast)
                            GovernanceAndCeremonies2027RefereeBentoCard(onToast = onToast)
                        },
                        "Charter, Part C, 91U & Digital" to {
                            PatrolCubRtFundraising2027RefereeBentoCard(onToast = onToast)
                            CharterCampAdultDigital2027RefereeBentoCard(onToast = onToast)
                            Transition2027TimelineCalculatorBentoCard(onToast = onToast)
                            FiscalAndSafeguarding2027RefereeBentoCard(onToast = onToast)
                            Policy2027FieldRefereeBentoSuite(onToast = onToast)
                            Interactive2027ScenarioWizardCard(onToast = onToast)
                        }
                    )
                )
            }
        } else {
            // Rapid Roundtable "Can We...?" Quick Verdicts
            if (search.isBlank() && category == "All") {
                item {
                    BentoCard {
                        Text(
                            "Rapid Roundtable 'Can We...?' Verdicts",
                            style = MaterialTheme.typography.titleLarge
                        )
                        QUICK_VERDICTS.forEach { item ->
                            val open = openVerdictId == item.id
                            TonalListTile(
                                onClick = { openVerdictId = if (open) null else item.id }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        item.question,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null
                                    )
                                }
                                if (open) {
                                    Spacer(Modifier.height(6.dp))
                                    StatusCapsule(text = item.verdict)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        item.answer,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    SmallActionPill(
                                        text = "Copy Verdict",
                                        icon = Icons.Rounded.ContentCopy,
                                        onClick = {
                                            copyToClipboard(context, item.verdict, "Q: ${item.question}\nVerdict: ${item.verdict}\n${item.answer}")
                                            onToast("Copied 2027 quick verdict!")
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            items(filtered, key = { it.id }) { card ->
                BentoCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusCapsule(
                            text = "${card.category} · ${card.effectiveBadge}",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SmallActionPill(
                                text = if (card.pinned) "Pinned ★" else "Pin ☆",
                                onClick = {
                                    onUpdateState(
                                        state.copy(
                                            policies = state.policies.map {
                                                if (it.id == card.id) it.copy(pinned = !it.pinned) else it
                                            }
                                        )
                                    )
                                }
                            )
                            SmallActionPill(
                                text = "Cite",
                                icon = Icons.Rounded.ContentCopy,
                                onClick = {
                                    val text = buildString {
                                        appendLine("${card.title} [${card.effectiveBadge}]")
                                        appendLine(card.summary)
                                        card.bullets.forEach { appendLine("• $it") }
                                        append("Ref: ${card.citation}")
                                    }
                                    copyToClipboard(context, card.title, text)
                                    onToast("Copied policy citation!")
                                }
                            )
                        }
                    }
                    Text(card.title, style = MaterialTheme.typography.titleLarge)
                    Text(card.summary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    TonalListTile {
                        card.bullets.forEach { b ->
                            Text("• $b", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    PolicyRedlineAndPngStrip(
                        card = card,
                        onToast = onToast
                    )
                    Text(
                        card.citation,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

@Composable
private fun ContactLoggerDialog(
    initialTarget: String,
    prefill: ContactPrefillKt?,
    editingContact: UnitContactEntry? = null,
    units: List<FrontierUnit>,
    onDismiss: () -> Unit,
    onSaveEntries: (List<UnitContactEntry>) -> Unit,
    onUpdateEntry: ((UnitContactEntry) -> Unit)? = null,
    onDeleteEntry: ((String) -> Unit)? = null,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var target by remember(initialTarget, editingContact?.id) {
        mutableStateOf(editingContact?.unitId ?: initialTarget)
    }
    var dateStr by remember(editingContact?.id) {
        mutableStateOf(editingContact?.contactDate ?: LocalDate.now().toString())
    }
    var format by remember(editingContact?.id) {
        mutableStateOf(editingContact?.contactFormat ?: "In-Person Visit")
    }
    var leaders by remember(editingContact?.id) {
        mutableStateOf(editingContact?.leadersSpokenWith ?: "")
    }
    var strengths by remember(prefill, editingContact?.id) {
        mutableStateOf(editingContact?.strengthsObserved ?: prefill?.strengths ?: "")
    }
    var goals by remember(prefill, editingContact?.id) {
        mutableStateOf(editingContact?.collaborativeGoals ?: prefill?.goals ?: "")
    }
    var followUp by remember(prefill, editingContact?.id) {
        mutableStateOf(editingContact?.followUpAction ?: prefill?.followUp ?: "")
    }
    var followUpDue by remember(editingContact?.id) {
        mutableStateOf(editingContact?.followUpDueDate ?: "")
    }
    var synced by remember(editingContact?.id) {
        mutableStateOf(editingContact?.syncedToMyScouting ?: false)
    }
    var confirmDelete by remember(editingContact?.id) { mutableStateOf(false) }
    var voiceTargetField by remember { mutableStateOf("strengths") }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                if (voiceTargetField == "strengths") {
                    strengths = if (strengths.isBlank()) spoken else "$strengths $spoken"
                } else {
                    goals = if (goals.isBlank()) spoken else "$goals $spoken"
                }
            }
        }
    }

    fun launchVoiceInput(field: String) {
        voiceTargetField = field
        runCatching {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak Commissioner field note...")
            }
            voiceLauncher.launch(intent)
        }.onFailure {
            onToast("Use your Pixel keyboard mic for offline voice input.")
        }
    }

    val targetOptions = if (editingContact != null) {
        units.map { it.id to it.name }
    } else {
        listOf(
            "paired-358" to "Paired: Pack 358 + Troop 358",
            "paired-585" to "Paired: Pack 585 + Troop 585"
        ) + units.map { it.id to it.name }
    }

    val formats = listOf("In-Person Visit", "Phone/Text", "Email Outreach", "Committee Meeting", "District Event")

    val resolvedUnits = when (target) {
        "paired-358" -> units.filter { it.pairedGroup == "358" }
        "paired-585" -> units.filter { it.pairedGroup == "585" }
        else -> units.filter { it.id == target }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(30.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = {
            Text(
                if (editingContact != null) "Edit ${editingContact.unitName} Contact Log"
                else "30-Second Unit Contact Logger",
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    targetOptions.forEach { (id, label) ->
                        SmallActionPill(
                            text = label,
                            onClick = { target = id },
                            containerColor = if (target == id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = if (target == id) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                ModernTextField(
                    value = dateStr,
                    onValueChange = { dateStr = it },
                    label = "Date (YYYY-MM-DD)",
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    formats.forEach { fmt ->
                        SmallActionPill(
                            text = fmt,
                            onClick = { format = fmt },
                            containerColor = if (format == fmt) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = if (format == fmt) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                ModernTextField(
                    value = leaders,
                    onValueChange = { leaders = it },
                    label = "Leaders Spoken With",
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Strengths Observed", style = MaterialTheme.typography.labelMedium)
                    SmallActionPill(
                        text = "Voice",
                        icon = Icons.Rounded.Mic,
                        onClick = { launchVoiceInput("strengths") }
                    )
                }
                ModernTextField(
                    value = strengths,
                    onValueChange = { strengths = it },
                    label = "Oath, Law & SAFEguarding Strengths",
                    singleLine = false,
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Collaborative Unit Goals", style = MaterialTheme.typography.labelMedium)
                    SmallActionPill(
                        text = "Voice",
                        icon = Icons.Rounded.Mic,
                        onClick = { launchVoiceInput("goals") }
                    )
                }
                ModernTextField(
                    value = goals,
                    onValueChange = { goals = it },
                    label = "Leader-Owned Goals & Support Needs",
                    singleLine = false,
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                ModernTextField(
                    value = followUp,
                    onValueChange = { followUp = it },
                    label = "Follow-Up Action",
                    modifier = Modifier.fillMaxWidth()
                )
                ModernTextField(
                    value = followUpDue,
                    onValueChange = { followUpDue = it },
                    label = "Follow-Up Due Date (YYYY-MM-DD)",
                    modifier = Modifier.fillMaxWidth()
                )

                if (followUpDue.length >= 10) {
                    SmallActionPill(
                        text = "+ Add Follow-Up to Pixel Calendar",
                        icon = Icons.Rounded.CalendarMonth,
                        onClick = {
                            val label = resolvedUnits.joinToString(" + ") { it.name }.ifBlank { "Frontier Unit" }
                            openPixelCalendarEvent(
                                context,
                                "$label Follow-Up: ${followUp.ifBlank { "Unit Check-In" }}",
                                followUpDue,
                                "Leaders: $leaders\nGoals: $goals"
                            )
                        }
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = synced, onCheckedChange = { synced = it })
                    Text("Synced to my.scouting Commissioner Tools", style = MaterialTheme.typography.bodySmall)
                }

                OutlinedButton(
                    onClick = {
                        val label = resolvedUnits.joinToString(" + ") { it.name }.ifBlank { "Frontier Unit" }
                        val formatted = FieldhouseDomainLogic.formatForCommissionerTools(
                            label, dateStr, format, leaders, strengths, goals, followUp, followUpDue
                        )
                        copyToClipboard(context, "Commissioner Tools Entry", formatted)
                        onToast("Copied clean plain text for my.scouting!")
                    },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy for Commissioner Tools", fontWeight = FontWeight.Bold)
                }

                if (editingContact != null && onDeleteEntry != null) {
                    OutlinedButton(
                        onClick = {
                            if (!confirmDelete) {
                                confirmDelete = true
                            } else {
                                onDeleteEntry(editingContact.id)
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (confirmDelete) "Confirm Delete Contact Log" else "Delete Contact Log",
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        },
        confirmButton = {
            ExpressivePrimaryButton(
                text = if (editingContact != null) "Save Changes" else "Save Log",
                onClick = {
                    val now = Instant.now().toString()
                    if (editingContact != null && onUpdateEntry != null) {
                        val u = resolvedUnits.firstOrNull() ?: units.firstOrNull() ?: return@ExpressivePrimaryButton
                        onUpdateEntry(
                            editingContact.copy(
                                unitId = u.id,
                                unitName = u.name,
                                contactDate = dateStr.ifBlank { LocalDate.now().toString() },
                                contactFormat = format,
                                leadersSpokenWith = leaders.ifBlank { "${u.name} Leadership" },
                                strengthsObserved = strengths.trim(),
                                collaborativeGoals = goals.trim(),
                                followUpAction = followUp.trim(),
                                followUpDueDate = followUpDue.trim(),
                                syncedToMyScouting = synced,
                                updatedAt = now
                            )
                        )
                    } else if (resolvedUnits.isNotEmpty()) {
                        val created = resolvedUnits.mapIndexed { idx, u ->
                            UnitContactEntry(
                                id = "cnt-${u.id}-${System.currentTimeMillis()}-$idx",
                                unitId = u.id,
                                unitName = u.name,
                                contactDate = dateStr.ifBlank { LocalDate.now().toString() },
                                contactFormat = format,
                                leadersSpokenWith = leaders.ifBlank { "${u.name} Leadership" },
                                strengthsObserved = strengths.ifBlank { "Positive Scout Spirit and program delivery." },
                                collaborativeGoals = goals.ifBlank { "Continuing seasonal unit goals and renewals." },
                                followUpAction = followUp.trim(),
                                followUpDueDate = followUpDue.trim(),
                                syncedToMyScouting = synced,
                                createdAt = now,
                                updatedAt = now
                            )
                        }
                        onSaveEntries(created)
                    }
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun QrAndReportDialog(
    payload: AndroidQrSheetPayload,
    onDismiss: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val matrix = remember(payload.qrText) { QrCodeGenerator.encodeMatrix(payload.qrText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(30.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                StatusCapsule(
                    text = if (payload.isReport) "MONTHLY FRONTIER REPORT" else "OFFLINE TABLETOP QR HANDOFF",
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(payload.title, fontWeight = FontWeight.ExtraBold)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    payload.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // High-contrast crisp scannable offline QR code canvas
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White,
                    modifier = Modifier.size(216.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                        val n = matrix.size
                        if (n > 0) {
                            val cell = size.minDimension / n.toFloat()
                            for (r in 0 until n) {
                                for (c in 0 until n) {
                                    if (matrix[r][c]) {
                                        drawRect(
                                            color = Color(0xFF09130F),
                                            topLeft = Offset(c * cell, r * cell),
                                            size = Size(cell + 0.4f, cell + 0.4f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Text(
                    "100% Offline QR • Scan with any Pixel or iPhone camera",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                TonalListTile {
                    Text(
                        payload.fullText,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExpressivePrimaryButton(
                        text = "Copy",
                        icon = Icons.Rounded.ContentCopy,
                        onClick = {
                            copyToClipboard(context, payload.title, payload.fullText)
                            onToast("Copied ${payload.title}!")
                        },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            val ok = com.chadgeist.frontierfieldhouse.util.FieldhouseV340Logic
                                .exportAndShareOnePagePdf(
                                    context = context,
                                    title = payload.title,
                                    subtitle = payload.subtitle,
                                    qrText = payload.qrText,
                                    fullText = payload.fullText
                                )
                            if (!ok) {
                                FieldhouseCoachingAndReport.printOnePageSheet(
                                    context,
                                    payload.title,
                                    payload.subtitle,
                                    payload.fullText
                                )
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Export 1-Page PDF", fontWeight = FontWeight.Bold)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            FieldhouseCoachingAndReport.copyAndOpenGoogleDoc(
                                context,
                                payload.title,
                                payload.fullText
                            )
                            onToast("Copied! Paste into your new Google Doc.")
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Open Google Doc", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            sharePlainText(context, payload.title, payload.fullText)
                        },
                        shape = CircleShape
                    ) {
                        Text("Share", fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun SettingsBackupDialog(
    state: FieldhouseState,
    themeMode: String,
    cloudAccount: CloudSyncAccount?,
    cloudSyncBusy: Boolean,
    onConnectCloudSync: () -> Unit,
    onSyncCloudNow: () -> Unit,
    onPullCloudToDevice: () -> Unit = {},
    onPushDeviceToCloud: () -> Unit = {},
    onDisconnectCloudSync: () -> Unit,
    onOpenMonthlyReport: () -> Unit,
    onOpenGmailCalendarSync: () -> Unit = {},
    onOpenSelectiveClear: () -> Unit = {},
    onCycleThemeMode: () -> Unit,
    onUpdateState: (FieldhouseState) -> Unit,
    onDismiss: () -> Unit,
    onOpenOtaDialog: () -> Unit,
    onExportBackup: () -> Unit,
    onExportSanitizedTemplate: () -> Unit,
    onImportBackup: () -> Unit,
    onResetDemoData: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var confirmReset by remember { mutableStateOf(false) }
    var remindersEnabled by remember {
        mutableStateOf(FieldhouseReminderScheduler.isRemindersEnabled(context))
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            FieldhouseReminderScheduler.setRemindersEnabled(context, true)
            remindersEnabled = true
            FieldhouseReminderScheduler.postPreRoundtableDigestNotification(context, state)
            onToast("Offline reminders active — sent preview Roundtable digest!")
        } else {
            onToast("Notification permission declined.")
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(30.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = {
            Text("Fieldhouse Settings & Sync", fontWeight = FontWeight.ExtraBold)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatusCapsule(
                    text = "v${BuildConfig.VERSION_NAME} · FRONTIER FIELDHOUSE",
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    "${state.profileOverride.name} (BSA ID: ${state.profileOverride.bsaId}) · ${state.profileOverride.district}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                ProfileAndTemplateSettingsSection(
                    profile = state.profileOverride,
                    onUpdateProfile = { updatedProfile ->
                        onUpdateState(state.copy(profileOverride = updatedProfile))
                    },
                    onExportSanitizedTemplate = onExportSanitizedTemplate,
                    onToast = onToast
                )

                SnapshotVaultSettingsSection(
                    state = state,
                    onRestoreState = { restored ->
                        onUpdateState(restored)
                    },
                    onToast = onToast
                )

                // 1. Live Two-Way Full-Workspace Google Cloud Sync Card
                TonalListTile {
                    Text(
                        "Full-Workspace Cross-Device Cloud Sync",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (cloudAccount == null) {
                        Text(
                            "Link Google Sign-In once to sync all 6 unit metrics, dated snapshots, Key-3 rosters, Trusted Gmail senders, Frontier RT & Troop 377 across phone, tablet & web.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        ExpressivePrimaryButton(
                            text = "Connect Google Cloud Sync",
                            icon = Icons.Rounded.CloudSync,
                            onClick = onConnectCloudSync,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            "Connected: ${cloudAccount.email.ifBlank { cloudAccount.uid.take(10) }}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SmallActionPill(
                                text = if (cloudSyncBusy) "Syncing..." else "Merge Sync Now",
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                onClick = onSyncCloudNow
                            )
                            SmallActionPill(
                                text = "Pull Cloud → Device",
                                onClick = onPullCloudToDevice
                            )
                            SmallActionPill(
                                text = "Push Device → Cloud",
                                onClick = onPushDeviceToCloud
                            )
                            SmallActionPill(
                                text = "Disconnect",
                                onClick = onDisconnectCloudSync
                            )
                        }
                    }
                }

                // 2. Offline Reminders & Android Quick Settings Tile Card
                TonalListTile {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Offline Roundtable & Day-28 Alerts",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                "2nd Wed afternoon digest + 28-day unit nudge. Tip: Pull down Android Quick Settings → Edit → add 'Log Unit Visit' tile!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = remindersEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !FieldhouseReminderScheduler.hasNotificationPermission(context)
                                ) {
                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    remindersEnabled = enabled
                                    FieldhouseReminderScheduler.setRemindersEnabled(context, enabled)
                                }
                            }
                        )
                    }
                    SmallActionPill(
                        text = "Send Test Pre-Roundtable Digest Notification",
                        icon = Icons.Rounded.NotificationsActive,
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !FieldhouseReminderScheduler.hasNotificationPermission(context)
                            ) {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val ok = FieldhouseReminderScheduler.postPreRoundtableDigestNotification(context, state)
                                onToast(if (ok) "Sent Pre-Roundtable Digest notification!" else "Enable notifications first.")
                            }
                        }
                    )
                }

                ExpressivePrimaryButton(
                    text = "Monthly Frontier District Report",
                    icon = Icons.Rounded.Description,
                    onClick = onOpenMonthlyReport,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = onCycleThemeMode,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Lighting Mode: ${themeMode.uppercase()} (Tap to Cycle)", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onOpenOtaDialog,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("OTA Auto-Update (${BuildConfig.VERSION_NAME})", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onExportBackup,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Export JSON Backup", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onImportBackup,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Import JSON Backup", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onOpenGmailCalendarSync,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Gold400,
                        contentColor = Pine950
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Sync from Gmail & Google Calendar (Read-Only)", fontWeight = FontWeight.ExtraBold)
                }

                OutlinedButton(
                    onClick = {
                        val launchIntent = context.packageManager.getLaunchIntentForPackage("com.geist.commandcenter")
                        if (launchIntent != null) {
                            context.startActivity(launchIntent)
                        } else {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://geisty3-design.github.io/geist-command-center/"))
                            )
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open Geist Command Center", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onOpenSelectiveClear,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Clear One Unit or Section...",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (!confirmReset) {
                    TextButton(onClick = { confirmReset = true }) {
                        Text("Clear All Data (Start Fresh)", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = onResetDemoData,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Confirm Clear All Data (Blank Clean Slate)", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun OtaAutoUpdateDialog(
    autoCheckUpdates: Boolean,
    autoDownloadInstall: Boolean,
    githubRepo: String,
    latestRelease: ReleaseUpdateInfo?,
    checking: Boolean,
    downloading: Boolean,
    downloadProgress: Int,
    statusMessage: String,
    onToggleAutoCheck: (Boolean) -> Unit,
    onToggleAutoDownload: (Boolean) -> Unit,
    onSaveRepo: (String) -> Unit,
    onCheckNow: (String) -> Unit,
    onDownloadAndInstall: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var repoInput by remember(githubRepo) {
        mutableStateOf(githubRepo.ifBlank { AppUpdater.DEFAULT_REPO })
    }

    AlertDialog(
        onDismissRequest = {
            onSaveRepo(repoInput)
            onDismiss()
        },
        shape = RoundedCornerShape(30.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = {
            Text("OTA Auto-Update & Sync", fontWeight = FontWeight.ExtraBold)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatusCapsule(
                    text = "Installed: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )

                Text(
                    text = "Checks GitHub Releases automatically on launch, resume & 12-hour Wi-Fi Autopilot and installs signed Pixel updates in-place while preserving all unit logs, outreach tallies & Troop 377 plans.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Auto-check on launch, resume & Wi-Fi",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = autoCheckUpdates, onCheckedChange = onToggleAutoCheck)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Auto-download & prompt install when found",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = autoDownloadInstall, onCheckedChange = onToggleAutoDownload)
                }

                ModernTextField(
                    value = repoInput,
                    onValueChange = { repoInput = it },
                    label = "GitHub Repo (owner/repo)",
                    modifier = Modifier.fillMaxWidth()
                )

                if (statusMessage.isNotBlank()) {
                    TonalListTile {
                        Text(statusMessage, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        if (latestRelease != null && latestRelease.releaseNotes.isNotBlank()) {
                            Text(
                                latestRelease.releaseNotes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (downloading) {
                    LinearProgressIndicator(
                        progress = { downloadProgress / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp),
                        strokeCap = StrokeCap.Round
                    )
                    Text(
                        text = "$downloadProgress% downloaded",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace
                    )
                }

                if (latestRelease != null && latestRelease.isNewer && latestRelease.apkDownloadUrl.isNotBlank()) {
                    ExpressivePrimaryButton(
                        text = "Download & Install ${latestRelease.tagName}",
                        enabled = !downloading,
                        onClick = { onDownloadAndInstall(latestRelease.apkDownloadUrl, latestRelease.tagName) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCheckNow(repoInput) },
                enabled = !checking && !downloading,
                shape = CircleShape
            ) {
                Text(if (checking) "Checking..." else "Check Updates", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    onSaveRepo(repoInput)
                    onDismiss()
                }
            ) {
                Text("Done")
            }
        }
    )
}

@Composable
private fun CounterRow(label: String, count: Int, onDelta: (Int) -> Unit) {
    val tap = rememberHapticTap()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SmallActionPill(
                text = "−",
                onClick = {
                    tap()
                    onDelta(-1)
                }
            )
            Text(
                "$count",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold
            )
            SmallActionPill(
                text = "+",
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                onClick = {
                    tap()
                    onDelta(1)
                }
            )
        }
    }
}

@Composable
private fun ChecklistRow(item: ChecklistItem, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Checkbox(
            checked = item.completed,
            onCheckedChange = { onToggle() }
        )
        Column(modifier = Modifier.padding(start = 6.dp, top = 10.dp)) {
            Text(
                text = buildString {
                    append(item.label)
                    if (item.assignee.isNotBlank()) append(" (${item.assignee})")
                    if (item.dueDate.isNotBlank()) append(" · ${item.dueDate}")
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (item.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                textDecoration = if (item.completed) TextDecoration.LineThrough else TextDecoration.None
            )
            if (item.detail.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    item.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
