package com.chadgeist.frontierfieldhouse.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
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
import com.chadgeist.frontierfieldhouse.data.FieldhouseSeedAndCodec
import com.chadgeist.frontierfieldhouse.model.*
import com.chadgeist.frontierfieldhouse.network.AppUpdater
import com.chadgeist.frontierfieldhouse.network.ReleaseUpdateInfo
import com.chadgeist.frontierfieldhouse.ui.theme.*
import com.chadgeist.frontierfieldhouse.util.AutopilotUpdateScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FrontierFieldhouseScreen(
    state: FieldhouseState,
    shortcutAction: String?,
    onConsumeShortcutAction: () -> Unit,
    onUpdateState: (FieldhouseState) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onResetDemoData: () -> Unit,
    externalToast: String?,
    onClearExternalToast: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val troopListState = rememberLazyListState()

    var activeTab by remember { mutableStateOf(FieldhouseTab.UNITS) }
    var showContactLogger by remember { mutableStateOf(false) }
    var contactLoggerTarget by remember { mutableStateOf("pack-358") }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showOtaUpdateDialog by remember { mutableStateOf(false) }

    // OTA Auto-Update State (matching Geist Command Center & Diamond Scorekeeper)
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

    fun triggerApkDownloadAndInstall(downloadUrl: String, tagName: String) {
        if (otaDownloading || downloadUrl.isBlank()) return
        otaDownloading = true
        otaDownloadProgress = 0
        otaStatusMessage = "Downloading $tagName APK..."
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                AppUpdater.downloadApkToCache(context, downloadUrl) { pct ->
                    scope.launch(Dispatchers.Main) {
                        otaDownloadProgress = pct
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

    // Automatic check on app launch & every ON_RESUME (throttled to 60s between resume checks)
    DisposableEffect(lifecycleOwner, autoCheckUpdates, githubRepo) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && autoCheckUpdates) {
                val now = System.currentTimeMillis()
                if (now - lastAutoCheckEpochMs >= 60_000L) {
                    runOtaCheck(repoOverride = githubRepo, silentIfUpToDate = true)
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

    // Deep-link launcher shortcuts ("Log Unit Contact" & "Outing Rule Checker")
    LaunchedEffect(shortcutAction) {
        when (shortcutAction) {
            MainActivity.ACTION_LOG_CONTACT -> {
                activeTab = FieldhouseTab.UNITS
                contactLoggerTarget = "pack-358"
                showContactLogger = true
                onConsumeShortcutAction()
            }
            MainActivity.ACTION_RULE_CHECKER -> {
                activeTab = FieldhouseTab.TROOP_377
                onConsumeShortcutAction()
                troopListState.animateScrollToItem(3)
            }
        }
    }

    Scaffold(
        containerColor = PineBackground,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            HeaderMilestonesBar(
                milestones = state.milestones,
                frontierOnly = state.frontierOnlyFilter,
                latestRelease = latestRelease,
                onToggleFrontierOnly = {
                    onUpdateState(state.copy(frontierOnlyFilter = !state.frontierOnlyFilter))
                },
                onOpenQuickLog = {
                    contactLoggerTarget = "pack-358"
                    showContactLogger = true
                },
                onOpenOtaUpdater = { showOtaUpdateDialog = true },
                onOpenSettings = { showSettingsDialog = true }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = PineSurface,
                tonalElevation = 4.dp
            ) {
                FieldhouseTab.entries.forEach { tab ->
                    val icon = when (tab) {
                        FieldhouseTab.UNITS -> Icons.Default.Explore
                        FieldhouseTab.ROUNDTABLE -> Icons.Default.Groups
                        FieldhouseTab.TROOP_377 -> Icons.Default.LocalFireDepartment
                        FieldhouseTab.POLICY_2027 -> Icons.Default.MenuBook
                    }
                    NavigationBarItem(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        icon = { Icon(icon, contentDescription = tab.label) },
                        label = {
                            Text(
                                tab.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AmberBright,
                            selectedTextColor = AmberBright,
                            indicatorColor = AmberGold.copy(alpha = 0.22f),
                            unselectedIconColor = MutedSageText,
                            unselectedTextColor = MutedSageText
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (activeTab) {
                FieldhouseTab.UNITS -> UnitsHubContent(
                    state = state,
                    onUpdateState = onUpdateState,
                    onOpenContactLogger = { target ->
                        contactLoggerTarget = target
                        showContactLogger = true
                    },
                    onToast = ::toast
                )
                FieldhouseTab.ROUNDTABLE -> RoundtableHubContent(
                    state = state,
                    onUpdateState = onUpdateState,
                    onToast = ::toast
                )
                FieldhouseTab.TROOP_377 -> Troop377Content(
                    state = state,
                    listState = troopListState,
                    onUpdateState = onUpdateState,
                    onToast = ::toast
                )
                FieldhouseTab.POLICY_2027 -> Policy2027Content(
                    state = state,
                    onUpdateState = onUpdateState,
                    onToast = ::toast
                )
            }
        }
    }

    if (showContactLogger) {
        ContactLoggerDialog(
            initialTarget = contactLoggerTarget,
            units = state.units,
            onDismiss = { showContactLogger = false },
            onSaveEntries = { newEntries ->
                onUpdateState(state.copy(contacts = newEntries + state.contacts))
                showContactLogger = false
                toast(
                    if (newEntries.size > 1) {
                        "Logged paired contact across ${newEntries.joinToString(" & ") { it.unitName }}"
                    } else {
                        "Logged contact for ${newEntries.first().unitName}"
                    }
                )
            },
            onToast = ::toast
        )
    }

    if (showSettingsDialog) {
        SettingsBackupDialog(
            onDismiss = { showSettingsDialog = false },
            onOpenOtaDialog = {
                showSettingsDialog = false
                showOtaUpdateDialog = true
            },
            onExportBackup = onExportBackup,
            onImportBackup = onImportBackup,
            onResetDemoData = {
                onResetDemoData()
                showSettingsDialog = false
            }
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
}

@Composable
private fun HeaderMilestonesBar(
    milestones: List<DistrictMilestone>,
    frontierOnly: Boolean,
    latestRelease: ReleaseUpdateInfo?,
    onToggleFrontierOnly: () -> Unit,
    onOpenQuickLog: () -> Unit,
    onOpenOtaUpdater: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var expanded by remember { mutableStateOf(true) }

    val filtered = remember(milestones, frontierOnly) {
        val base = milestones.filter { !frontierOnly || it.isFrontier }
            .map { it to FieldhouseDomainLogic.daysUntil(it.date) }
        val in14 = base.filter { it.second in -1L..14L }.sortedBy { it.second }
        if (in14.isNotEmpty()) in14 else base.filter { it.second >= 0L }.sortedBy { it.second }.take(3)
    }

    Surface(
        color = PineSurface,
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Frontier Fieldhouse",
                        color = IvoryText,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Chad D. Geist • BSA #14690091 • v${BuildConfig.VERSION_NAME}",
                        color = MutedSageText,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onOpenQuickLog,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberGold,
                            contentColor = PineBackground
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Log", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                    }

                    IconButton(onClick = onOpenOtaUpdater) {
                        Icon(
                            Icons.Default.SystemUpdate,
                            contentDescription = "OTA Auto-Update & Sync",
                            tint = if (latestRelease?.isNewer == true) AmberBright else SageAccent
                        )
                    }

                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = "Settings & JSON Backup",
                            tint = IvoryText
                        )
                    }
                }
            }

            // Floating Capsule Update Banner matching Geist Command Center & Diamond Scorekeeper
            if (latestRelease != null && latestRelease.isNewer) {
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = CircleShape,
                    color = AmberGold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .clickable { onOpenOtaUpdater() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.SystemUpdate,
                                contentDescription = null,
                                tint = PineBackground,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Update ${latestRelease.tagName} Ready!",
                                color = PineBackground,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Text(
                            text = "Install →",
                            color = PineBackground,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            Surface(
                color = PineBackground.copy(alpha = 0.7f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, PineBorder)
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { expanded = !expanded }
                        ) {
                            Icon(
                                Icons.Default.Event,
                                contentDescription = null,
                                tint = AmberBright,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "14-DAY MILESTONES (${filtered.size})",
                                color = AmberBright,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Icon(
                                if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = AmberBright,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Surface(
                            color = if (frontierOnly) Color(0xFF234235) else PineSurface,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, SageAccent.copy(alpha = 0.45f)),
                            modifier = Modifier.clickable { onToggleFrontierOnly() }
                        ) {
                            Text(
                                text = if (frontierOnly) "Frontier Only: ON" else "Council-Wide: ON",
                                color = IvoryText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    if (expanded && filtered.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            filtered.forEach { (ms, days) ->
                                val dayBadge = when {
                                    days == 0L -> "Today"
                                    days == 1L -> "Tomorrow"
                                    days < 0L -> "Active"
                                    else -> "In ${days}d"
                                }
                                Surface(
                                    color = PineSurface,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, PineBorder),
                                    modifier = Modifier.width(215.dp)
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                ms.category.uppercase(),
                                                color = SageAccent,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                "$dayBadge • ${ms.date.takeLast(5)}",
                                                color = AmberBright,
                                                fontSize = 10.sp,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            ms.title,
                                            color = IvoryText,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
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
private fun UnitsHubContent(
    state: FieldhouseState,
    onUpdateState: (FieldhouseState) -> Unit,
    onOpenContactLogger: (String) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var filter by remember { mutableStateOf("all") }
    var editingUnitId by remember { mutableStateOf<String?>(null) }
    var expandedHistoryId by remember { mutableStateOf<String?>(null) }
    var newRenewalDraft by remember { mutableStateOf("") }

    val enriched = remember(state.units, state.contacts) {
        state.units.map { u ->
            val logs = state.contacts.filter { it.unitId == u.id }.sortedByDescending { it.contactDate }
            val days = FieldhouseDomainLogic.daysSinceContact(logs.firstOrNull()?.contactDate)
            Triple(u, logs, days)
        }
    }

    val needsVisitCount = enriched.count { it.third == null || it.third!! >= 25L }
    val visibleUnits = enriched.filter { (u, _, days) ->
        when (filter) {
            "packs" -> u.unitType == "Pack"
            "troops" -> u.unitType == "Troop"
            "needs" -> days == null || days >= 25L
            else -> true
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Portfolio Filter Card
        item {
            FieldhouseCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "6-UNIT COMMISSIONER HUB",
                            color = AmberBright,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "Packs 307, 333, 358, 585 & Troops 358, 585",
                            color = MutedSageText,
                            fontSize = 11.sp
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { onOpenContactLogger("paired-358") },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("+ 358 Pair", fontSize = 11.sp, color = IvoryText)
                        }
                        OutlinedButton(
                            onClick = { onOpenContactLogger("paired-585") },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("+ 585 Pair", fontSize = 11.sp, color = IvoryText)
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "all" to "All (${state.units.size})",
                        "packs" to "Packs (${state.units.count { it.unitType == "Pack" }})",
                        "troops" to "Troops (${state.units.count { it.unitType == "Troop" }})",
                        "needs" to "Needs Visit 25+d ($needsVisitCount)"
                    ).forEach { (id, label) ->
                        FilterChip(
                            selected = filter == id,
                            onClick = { filter = id },
                            label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AmberGold,
                                selectedLabelColor = PineBackground
                            )
                        )
                    }
                }
            }
        }

        // 6 Unit Health Cards
        items(visibleUnits, key = { it.first.id }) { (unit, logs, daysSince) ->
            val tier = FieldhouseDomainLogic.contactUrgencyTier(daysSince)
            val badgeBg = when (tier) {
                0 -> Color(0xFF064E3B)
                1 -> Color(0xFF78350F)
                else -> Color(0xFF7F1D1D)
            }
            val badgeText = when {
                daysSince == null -> "Needs Initial Log"
                tier == 0 -> "${daysSince}d • Current (<25d)"
                tier == 1 -> "${daysSince}d • Due Soon (25–34d)"
                else -> "${daysSince}d • Overdue (35+d)"
            }
            val isEditing = editingUnitId == unit.id
            val isHistoryOpen = expandedHistoryId == unit.id

            FieldhouseCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                unit.name,
                                color = IvoryText,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Surface(color = badgeBg, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    badgeText,
                                    color = IvoryText,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            "${unit.meetingNight} • ${unit.meetingLocation}",
                            color = MutedSageText,
                            fontSize = 11.sp
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { editingUnitId = if (isEditing) null else unit.id },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(if (isEditing) "Done" else "Edit", fontSize = 11.sp, color = IvoryText)
                        }
                        Button(
                            onClick = { onOpenContactLogger(unit.id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberGold,
                                contentColor = PineBackground
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Log Visit", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Annual Contact Progress (5+ target)
                val progress = (logs.size.toFloat() / unit.annualTargetContacts.coerceAtLeast(1)).coerceIn(0f, 1f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Annual Contacts (5+ Excellence / Arrowhead)",
                        color = IvoryText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "${logs.size} / ${unit.annualTargetContacts}+",
                        color = AmberBright,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp),
                    color = if (logs.size >= unit.annualTargetContacts) Color(0xFF10B981) else AmberGold,
                    trackColor = PineBackground
                )

                Spacer(Modifier.height(10.dp))

                // 1-5 Health Pulse Controls
                Text(
                    "Unit Health Pulse (Avg ${"%.1f".format(unit.health.average)}/5.0 — Tap 1–5)",
                    color = SageAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(
                        "Membership" to unit.health.membership,
                        "Leadership" to unit.health.leadership,
                        "Program" to unit.health.program,
                        "Advancement" to unit.health.advancement,
                        "Renewal" to unit.health.renewalReadiness
                    ).forEach { (dim, score) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(dim, color = IvoryText, fontSize = 11.sp, modifier = Modifier.width(90.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                (1..5).forEach { n ->
                                    Surface(
                                        color = if (n <= score) AmberGold else PineBackground,
                                        shape = RoundedCornerShape(4.dp),
                                        border = BorderStroke(1.dp, PineBorder),
                                        modifier = Modifier
                                            .size(width = 30.dp, height = 22.dp)
                                            .clickable {
                                                val nextHealth = when (dim) {
                                                    "Membership" -> unit.health.copy(membership = n)
                                                    "Leadership" -> unit.health.copy(leadership = n)
                                                    "Program" -> unit.health.copy(program = n)
                                                    "Advancement" -> unit.health.copy(advancement = n)
                                                    else -> unit.health.copy(renewalReadiness = n)
                                                }
                                                onUpdateState(
                                                    state.copy(
                                                        units = state.units.map {
                                                            if (it.id == unit.id) it.copy(health = nextHealth) else it
                                                        }
                                                    )
                                                )
                                            }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                "$n",
                                                color = if (n <= score) PineBackground else MutedSageText,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                if (!isEditing) {
                    unit.leaders.forEach { ldr ->
                        Text(
                            "• ${ldr.role}: ${ldr.name}",
                            color = IvoryText,
                            fontSize = 12.sp
                        )
                    }
                    if (unit.confidentialCoachingNote.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Coaching Note: ${unit.confidentialCoachingNote}",
                            color = MutedSageText,
                            fontSize = 11.sp
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = unit.meetingNight,
                        onValueChange = { v ->
                            onUpdateState(state.copy(units = state.units.map { if (it.id == unit.id) it.copy(meetingNight = v) else it }))
                        },
                        label = { Text("Meeting Night") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = unit.meetingLocation,
                        onValueChange = { v ->
                            onUpdateState(state.copy(units = state.units.map { if (it.id == unit.id) it.copy(meetingLocation = v) else it }))
                        },
                        label = { Text("Meeting Location") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = unit.confidentialCoachingNote,
                        onValueChange = { v ->
                            onUpdateState(state.copy(units = state.units.map { if (it.id == unit.id) it.copy(confidentialCoachingNote = v) else it }))
                        },
                        label = { Text("Confidential Collaborative Coaching Note") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    unit.leaders.forEach { ldr ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = ldr.role,
                                onValueChange = { r ->
                                    val updatedLeaders = unit.leaders.map { if (it.id == ldr.id) it.copy(role = r) else it }
                                    onUpdateState(state.copy(units = state.units.map { if (it.id == unit.id) it.copy(leaders = updatedLeaders) else it }))
                                },
                                label = { Text("Role") },
                                modifier = Modifier.weight(0.42f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = ldr.name,
                                onValueChange = { n ->
                                    val updatedLeaders = unit.leaders.map { if (it.id == ldr.id) it.copy(name = n) else it }
                                    onUpdateState(state.copy(units = state.units.map { if (it.id == unit.id) it.copy(leaders = updatedLeaders) else it }))
                                },
                                label = { Text("Leader Name") },
                                modifier = Modifier.weight(0.58f),
                                singleLine = true
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                }

                // Expandable Contact History
                Spacer(Modifier.height(6.dp))
                TextButton(
                    onClick = { expandedHistoryId = if (isHistoryOpen) null else unit.id },
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(
                        if (isHistoryOpen) "Hide Logged Contacts (${logs.size})" else "View Logged Contacts (${logs.size})",
                        color = AmberBright,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (isHistoryOpen) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        logs.forEach { log ->
                            Surface(
                                color = PineBackground,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, PineBorder)
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "${log.contactDate} • ${log.contactFormat}",
                                            color = AmberBright,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = if (log.syncedToMyScouting) "Synced ✓" else "Tap to Mark Synced",
                                                color = if (log.syncedToMyScouting) Color(0xFF6EE7B7) else AmberBright,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.clickable {
                                                    onUpdateState(
                                                        state.copy(
                                                            contacts = state.contacts.map {
                                                                if (it.id == log.id) it.copy(
                                                                    syncedToMyScouting = !it.syncedToMyScouting,
                                                                    updatedAt = Instant.now().toString()
                                                                ) else it
                                                            }
                                                        )
                                                    )
                                                }
                                            )
                                            Text(
                                                text = "Copy",
                                                color = IvoryText,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.clickable {
                                                    val txt = FieldhouseDomainLogic.formatForCommissionerTools(
                                                        log.unitName,
                                                        log.contactDate,
                                                        log.contactFormat,
                                                        log.leadersSpokenWith,
                                                        log.strengthsObserved,
                                                        log.collaborativeGoals,
                                                        log.followUpAction,
                                                        log.followUpDueDate
                                                    )
                                                    copyToClipboard(context, "Commissioner Tools Contact", txt)
                                                    onToast("Copied ${log.unitName} entry for my.scouting")
                                                }
                                            )
                                        }
                                    }
                                    Text("With: ${log.leadersSpokenWith}", color = IvoryText, fontSize = 11.sp)
                                    Text("Goals: ${log.collaborativeGoals}", color = MutedSageText, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Dropped-Youth Outreach Tracker (28 Families — No Youth PII)
        item {
            val out = state.droppedYouthOutreach
            FieldhouseCard {
                Text(
                    "NO YOUTH PII • AGGREGATE COUNTS ONLY",
                    color = Color(0xFF6EE7B7),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "Frontier Dropped-Youth Outreach (Packs 307, 333, 358 & 585)",
                    color = IvoryText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "Total Families Contacted: ${out.totalContacted}",
                    color = AmberBright,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(8.dp))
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
                    label = "Confirmed Stepping Back or Moved Out of State",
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

                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val summary = buildString {
                            appendLine("FRONTIER DROPPED-YOUTH OUTREACH SUMMARY (${out.lastUpdated})")
                            appendLine("From: Chad D. Geist, Unit Commissioner (Packs 307, 333, 358, 585)")
                            appendLine("To: Andy Rimby (DC/RTC) & Abby Wertman (Frontier DE)")
                            appendLine("Total Families Contacted: ${out.totalContacted}")
                            appendLine("• Active Paid Renewal Needing Council Roster Sync: ${out.activePaidRenewalNeedsSync}")
                            appendLine("• Bounced Emails Queued for Phone/Text: ${out.bouncedEmailsForPhoneText}")
                            appendLine("• Confirmed Stepping Back / Moved: ${out.confirmedSteppingBackOrMoved}")
                            appendLine("• Awaiting Reply: ${out.awaitingReply}")
                            appendLine()
                            append(out.initialsAndUnitNotes)
                        }
                        copyToClipboard(context, "Frontier Outreach Summary", summary)
                        onToast("Copied summary for Andy Rimby & Abby Wertman!")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF234235),
                        contentColor = IvoryText
                    )
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy Summary for Andy & Abby", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Renewal & Bridging Checklist
        item {
            FieldhouseCard {
                Text(
                    "2027 Renewal, AOL Bridging & SAFEguarding Checklist",
                    color = IvoryText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(6.dp))
                state.renewalBridgingChecklist.forEach { item ->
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

                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = newRenewalDraft,
                        onValueChange = { newRenewalDraft = it },
                        placeholder = { Text("Add renewal/bridging item...", fontSize = 12.sp) },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Button(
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
                    ) {
                        Text("Add")
                    }
                }
            }
        }
    }
}

@Composable
private fun RoundtableHubContent(
    state: FieldhouseState,
    onUpdateState: (FieldhouseState) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val rt = state.roundtable
    val visibleActivities = state.districtActivities.filter { !state.frontierOnlyFilter || it.isFrontier }
    val hiddenCount = state.districtActivities.count { !it.isFrontier }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            FieldhouseCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "FRONTIER DISTRICT & ROUNDTABLE",
                            color = AmberBright,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "With Andy Rimby (DC/RTC) & Abby Wertman (Frontier DE)",
                            color = MutedSageText,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = state.frontierOnlyFilter,
                        onCheckedChange = { onUpdateState(state.copy(frontierOnlyFilter = it)) }
                    )
                }
                Text(
                    if (state.frontierOnlyFilter) {
                        "Frontier Only Filter ON ($hiddenCount council-wide non-Frontier items hidden)"
                    } else {
                        "Frontier Only Filter OFF (showing council-wide non-Frontier listings)"
                    },
                    color = SageAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // 2nd Wednesday Dual-Block Cadence Hub
        item {
            FieldhouseCard {
                Text(
                    "2ND WEDNESDAY MONTHLY CADENCE (${rt.nextMeetingDate})",
                    color = AmberBright,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "6:15 PM District Commissioner Mtg → 7:00 PM Frontier Roundtable",
                    color = IvoryText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(8.dp))
                Text("6:15 PM • District Commissioner Staff Block", color = AmberBright, fontSize = 12.sp, fontWeight = FontWeight.Bold)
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

                Spacer(Modifier.height(8.dp))
                Text("7:00 PM • Frontier District Roundtable Block", color = SageAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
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

        // Workshop & Breakout Planner
        item {
            FieldhouseCard {
                Text(
                    "Roundtable Workshop & Breakout Planner",
                    color = IvoryText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = rt.workshopMonthTheme,
                    onValueChange = { onUpdateState(state.copy(roundtable = rt.copy(workshopMonthTheme = it))) },
                    label = { Text("Month & Theme") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = rt.workshopBreakoutTopic,
                    onValueChange = { onUpdateState(state.copy(roundtable = rt.copy(workshopBreakoutTopic = it))) },
                    label = { Text("Breakout Topic") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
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
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val promo = buildString {
                            appendLine("📣 FRONTIER DISTRICT ROUNDTABLE — 2ND WEDNESDAY (${rt.nextMeetingDate})")
                            appendLine("Location: ${rt.location}")
                            appendLine("• 6:15 PM: Commissioner Staff Huddle (Andy Rimby & Abby Wertman)")
                            appendLine("• 7:00 PM: Frontier District Roundtable & Breakouts")
                            appendLine()
                            appendLine("🌲 Featured Session: ${rt.workshopBreakoutTopic}")
                            appendLine("Theme: ${rt.workshopMonthTheme}")
                            appendLine("Key Takeaways: ${rt.workshopTakeaways}")
                            append("— Chad D. Geist, Frontier District Roundtable & Activities Team")
                        }
                        copyToClipboard(context, "Roundtable Promo Blurb", promo)
                        onToast("Copied Frontier Roundtable promo blurb!")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = PineBackground)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy Promo Blurb", fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        // District Activities Board
        items(visibleActivities, key = { it.id }) { act ->
            FieldhouseCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        if (act.isFrontier) "FRONTIER EVENT • ${act.stage.uppercase()}" else "COUNCIL-WIDE • ${act.stage.uppercase()}",
                        color = if (act.isFrontier) SageAccent else AmberBright,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(act.dateLabel, color = MutedSageText, fontSize = 10.sp)
                }
                Text(act.title, color = IvoryText, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(6.dp))

                CounterRow(
                    label = "Registered Patrol Count",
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
                Text("Leads: ${act.volunteerLeads}", color = IvoryText, fontSize = 12.sp)
                Text("Gear Bins: ${act.gearBins}", color = MutedSageText, fontSize = 11.sp)
                Text("Facility: ${act.facilityNotes}", color = MutedSageText, fontSize = 11.sp)
                if (act.retrospectiveNotes.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text("Playbook / Retro: ${act.retrospectiveNotes}", color = AmberBright, fontSize = 11.sp)
                }
                Spacer(Modifier.height(6.dp))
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
}

@Composable
private fun Troop377Content(
    state: FieldhouseState,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onUpdateState: (FieldhouseState) -> Unit,
    onToast: (String) -> Unit
) {
    var collaboratorFilter by remember { mutableStateOf("All") }
    val visibleCampaigns = state.troopCampaigns.filter {
        collaboratorFilter == "All" || it.collaborators.contains(collaboratorFilter)
    }
    val hmsr = state.hmsrCamp
    val calc = state.outingCalculator
    val report = remember(calc) { FieldhouseDomainLogic.evaluateOutingCompliance(calc) }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Collaborator Filter Chips
        item {
            FieldhouseCard {
                Text(
                    "TROOP 377 SPECIAL EVENTS & OUTINGS",
                    color = AmberBright,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "Collaborators: Jenna Savitsky, Caryn, Lauren Brensinger, Ryan Parsons, Chad Geist",
                    color = MutedSageText,
                    fontSize = 11.sp
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (listOf("All") + FieldhouseSeedAndCodec.TROOP_377_TEAM).forEach { person ->
                        FilterChip(
                            selected = collaboratorFilter == person,
                            onClick = { collaboratorFilter = person },
                            label = { Text(person, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AmberGold,
                                selectedLabelColor = PineBackground
                            )
                        )
                    }
                }
            }
        }

        // Fundraiser Cards (Krispy Kreme & Giving Bean Feb 8, 2027 + Raymour & Flanigan Dec 10, 2026)
        items(visibleCampaigns, key = { it.id }) { camp ->
            FieldhouseCard {
                Text(
                    "${camp.status.uppercase()} • ${camp.keyDateLabel}",
                    color = if (camp.status == "Active") AmberBright else MutedSageText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(camp.title, color = IvoryText, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Text("Progress: ${camp.currentProgressLabel}", color = SageAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text("Cutoff: ${camp.cutoffNote}", color = IvoryText, fontSize = 11.sp)
                Spacer(Modifier.height(2.dp))
                Text(camp.sortingAndDeliveryPlan, color = MutedSageText, fontSize = 11.sp)
                Spacer(Modifier.height(6.dp))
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

        // 2027 HMSR Summer Camp Card
        item {
            FieldhouseCard {
                Text(
                    "HMSR SUMMER CAMP 2027 • COUNTS ONLY (NO YOUTH PII)",
                    color = Color(0xFF6EE7B7),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "2027 Hawk Mountain Scout Reservation (HMSR)",
                    color = IvoryText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(6.dp))
                CounterRow(
                    label = "Scouts Committed",
                    count = hmsr.youthAttendingCount,
                    onDelta = { d ->
                        onUpdateState(state.copy(hmsrCamp = hmsr.copy(youthAttendingCount = maxOf(0, hmsr.youthAttendingCount + d))))
                    }
                )
                CounterRow(
                    label = "Youth AHMR Parts A & B Complete",
                    count = hmsr.youthPartsABCount,
                    onDelta = { d ->
                        onUpdateState(state.copy(hmsrCamp = hmsr.copy(youthPartsABCount = maxOf(0, hmsr.youthPartsABCount + d))))
                    }
                )
                CounterRow(
                    label = "Youth Part C Physician Physical Complete",
                    count = hmsr.youthPartCPhysicalCount,
                    onDelta = { d ->
                        onUpdateState(state.copy(hmsrCamp = hmsr.copy(youthPartCPhysicalCount = maxOf(0, hmsr.youthPartCPhysicalCount + d))))
                    }
                )
                CounterRow(
                    label = "Adult AHMR Parts A+B+C Complete",
                    count = hmsr.adultsPartsABCCount,
                    onDelta = { d ->
                        onUpdateState(state.copy(hmsrCamp = hmsr.copy(adultsPartsABCCount = maxOf(0, hmsr.adultsPartsABCCount + d))))
                    }
                )
                Spacer(Modifier.height(6.dp))
                Text("Adult Two-Deep Coverage:", color = AmberBright, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                hmsr.adultCoverageRoster.forEach { slot ->
                    Text(
                        "• ${slot.leaderName} — ${slot.coverageWindow} (${if (slot.yptCurrent) "YPT Current" else "Check YPT"})",
                        color = IvoryText,
                        fontSize = 11.sp
                    )
                }
                Spacer(Modifier.height(6.dp))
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

        // Outing Seatbelt & Ratio Calculator (Shortcut Target)
        item {
            FieldhouseCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "OUTING RULE CHECKER • 2027 GTSS",
                            color = AmberBright,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "Seatbelt, Two-Deep & No-1-on-1 Calculator",
                            color = IvoryText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Surface(
                        color = if (report.allCompliant) Color(0xFF064E3B) else Color(0xFF7F1D1D),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            if (report.allCompliant) "GTSS SAFE ✓" else "CHECK RULES",
                            color = IvoryText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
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
                        Text("Overnight", color = IvoryText, fontSize = 12.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = calc.femaleYouthAttending,
                            onCheckedChange = { onUpdateState(state.copy(outingCalculator = calc.copy(femaleYouthAttending = it))) }
                        )
                        Text("Female Youth Attending", color = IvoryText, fontSize = 12.sp)
                    }
                }

                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Vehicles (${report.totalSeatbelts} belts / ${report.totalPassengers} riders)",
                        color = AmberBright,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(
                        onClick = {
                            val nextVeh = calc.vehicles + OutingVehicle(
                                "veh-${System.currentTimeMillis()}",
                                "Vehicle ${calc.vehicles.size + 1}",
                                5,
                                false
                            )
                            onUpdateState(state.copy(outingCalculator = calc.copy(vehicles = nextVeh)))
                        }
                    ) {
                        Text("+ Add Car", color = SageAccent, fontWeight = FontWeight.Bold)
                    }
                }

                calc.vehicles.forEach { v ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(v.label, color = IvoryText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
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
                            ) {
                                Text(
                                    if (v.parentOnlyOwnChild) "[x] Parent + own child ONLY" else "[ ] Shared carpool",
                                    color = MutedSageText,
                                    fontSize = 10.sp
                                )
                            }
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
                                Icon(Icons.Default.Remove, contentDescription = "Less belts", tint = IvoryText)
                            }
                            Text("${v.seatbelts}", color = AmberBright, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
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
                                Icon(Icons.Default.Add, contentDescription = "More belts", tint = AmberBright)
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
                                    Icon(Icons.Default.Delete, contentDescription = "Remove vehicle", tint = MutedSageText)
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Surface(
                    color = PineBackground,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, PineBorder)
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (report.enoughDriversAndBelts) {
                                "✓ Seatbelts: ${report.totalSeatbelts} belts for ${report.totalPassengers} people (+${report.seatbeltDelta} spare)"
                            } else {
                                "⚠ Seatbelts/Drivers: Check ${report.totalSeatbelts} belts vs ${report.totalPassengers} riders & adult drivers"
                            },
                            color = if (report.enoughDriversAndBelts) Color(0xFF6EE7B7) else Color(0xFFFCA5A5),
                            fontSize = 11.sp
                        )
                        Text(
                            text = if (report.hasTwoDeep21Plus) {
                                "✓ Two-Deep 21+: ${calc.registered21PlusLeaders} registered 21+ unit leaders (non-MBC-only)"
                            } else {
                                "⚠ STOP: Minimum 2 registered 21+ unit leaders with current YPT required"
                            },
                            color = if (report.hasTwoDeep21Plus) Color(0xFF6EE7B7) else Color(0xFFFCA5A5),
                            fontSize = 11.sp
                        )
                        Text(
                            text = if (report.femaleLeaderSatisfied) {
                                if (report.femaleLeaderRequired) {
                                    "✓ Overnight Female 21+ Leader: Confirmed"
                                } else {
                                    "✓ Early 2027 Female Leader Rule: Satisfied (required for overnight with female youth)"
                                }
                            } else {
                                "⚠ STOP: Overnight activity with female youth requires 1+ registered female leader 21+"
                            },
                            color = if (report.femaleLeaderSatisfied) Color(0xFF6EE7B7) else Color(0xFFFCA5A5),
                            fontSize = 11.sp
                        )
                        Text(
                            text = "${if (report.noOneOnOnePass) "✓" else "⚠"} ${report.noOneOnOneDetail}",
                            color = if (report.noOneOnOnePass) Color(0xFF6EE7B7) else AmberBright,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Policy2027Content(
    state: FieldhouseState,
    onUpdateState: (FieldhouseState) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("All") }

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
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            FieldhouseCard {
                Text(
                    "POCKET POLICY & 2027 REDLINES (100% OFFLINE)",
                    color = AmberBright,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search e-scooter, two-deep, overnight, truddy, 7.0.4.3...", fontSize = 12.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AmberGold,
                                selectedLabelColor = PineBackground
                            )
                        )
                    }
                }
            }
        }

        items(filtered, key = { it.id }) { card ->
            FieldhouseCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${card.category} • ${card.effectiveBadge}",
                        color = AmberBright,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            if (card.pinned) "Pinned ★" else "Pin ☆",
                            color = if (card.pinned) AmberBright else MutedSageText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable {
                                onUpdateState(
                                    state.copy(
                                        policies = state.policies.map {
                                            if (it.id == card.id) it.copy(pinned = !it.pinned) else it
                                        }
                                    )
                                )
                            }
                        )
                        Text(
                            "Cite",
                            color = SageAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.clickable {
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
                Spacer(Modifier.height(4.dp))
                Text(card.title, color = IvoryText, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(2.dp))
                Text(card.summary, color = IvoryText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                card.bullets.forEach { b ->
                    Text("• $b", color = MutedSageText, fontSize = 11.sp)
                    Spacer(Modifier.height(2.dp))
                }
                Spacer(Modifier.height(4.dp))
                Text(card.citation, color = SageAccent, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
            }
        }
    }
}

@Composable
private fun ContactLoggerDialog(
    initialTarget: String,
    units: List<FrontierUnit>,
    onDismiss: () -> Unit,
    onSaveEntries: (List<UnitContactEntry>) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var target by remember { mutableStateOf(initialTarget) }
    var dateStr by remember { mutableStateOf(LocalDate.now().toString()) }
    var format by remember { mutableStateOf("In-Person Visit") }
    var leaders by remember { mutableStateOf("") }
    var strengths by remember { mutableStateOf("") }
    var goals by remember { mutableStateOf("") }
    var followUp by remember { mutableStateOf("") }
    var followUpDue by remember { mutableStateOf("") }
    var synced by remember { mutableStateOf(false) }

    val targetOptions = listOf(
        "paired-358" to "Paired: Pack 358 + Troop 358",
        "paired-585" to "Paired: Pack 585 + Troop 585"
    ) + units.map { it.id to it.name }

    val formats = listOf("In-Person Visit", "Phone/Text", "Email Outreach", "Committee Meeting", "District Event")

    val resolvedUnits = when (target) {
        "paired-358" -> units.filter { it.pairedGroup == "358" }
        "paired-585" -> units.filter { it.pairedGroup == "585" }
        else -> units.filter { it.id == target }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PineSurface,
        title = {
            Text("30-Second Unit Contact Logger", color = IvoryText, fontWeight = FontWeight.ExtraBold)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Select Unit or Paired Visit:", color = AmberBright, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    targetOptions.forEach { (id, label) ->
                        FilterChip(
                            selected = target == id,
                            onClick = { target = id },
                            label = { Text(label, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AmberGold,
                                selectedLabelColor = PineBackground
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = dateStr,
                    onValueChange = { dateStr = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    formats.forEach { fmt ->
                        FilterChip(
                            selected = format == fmt,
                            onClick = { format = fmt },
                            label = { Text(fmt, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF234235),
                                selectedLabelColor = IvoryText
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = leaders,
                    onValueChange = { leaders = it },
                    label = { Text("Leaders Spoken With") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = strengths,
                    onValueChange = { strengths = it },
                    label = { Text("Strengths Observed (Oath/Law)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = goals,
                    onValueChange = { goals = it },
                    label = { Text("Collaborative Unit Goals / Needs") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = followUp,
                    onValueChange = { followUp = it },
                    label = { Text("Follow-Up Action") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = followUpDue,
                    onValueChange = { followUpDue = it },
                    label = { Text("Follow-Up Due Date (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = synced, onCheckedChange = { synced = it })
                    Text("Synced to my.scouting Commissioner Tools", color = IvoryText, fontSize = 12.sp)
                }

                OutlinedButton(
                    onClick = {
                        val label = resolvedUnits.joinToString(" + ") { it.name }.ifBlank { "Frontier Unit" }
                        val formatted = FieldhouseDomainLogic.formatForCommissionerTools(
                            label, dateStr, format, leaders, strengths, goals, followUp, followUpDue
                        )
                        copyToClipboard(context, "Commissioner Tools Entry", formatted)
                        onToast("Copied clean plain text for my.scouting Commissioner Tools!")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy for Commissioner Tools", color = AmberBright, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (resolvedUnits.isNotEmpty()) {
                        val now = Instant.now().toString()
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
                                followUpAction = followUp.ifBlank { "Check in before next Frontier Roundtable." },
                                followUpDueDate = followUpDue,
                                syncedToMyScouting = synced,
                                createdAt = now,
                                updatedAt = now
                            )
                        }
                        onSaveEntries(created)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = PineBackground)
            ) {
                Text("Save Log", fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MutedSageText)
            }
        }
    )
}

@Composable
private fun SettingsBackupDialog(
    onDismiss: () -> Unit,
    onOpenOtaDialog: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onResetDemoData: () -> Unit
) {
    val context = LocalContext.current
    var confirmReset by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PineSurface,
        title = {
            Text("Settings, Backup & OTA Updates", color = IvoryText, fontWeight = FontWeight.ExtraBold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Chad D. Geist (BSA ID: 14690091)\nFrontier District • Hawk Mountain Council\nVersion v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                    color = SageAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "Guardrail: Non-merit-badge field roles only (6-Unit Commissioner, Frontier RT & District Activities, Troop 377 ASM & Special Events). Strictly no youth PII.",
                    color = MutedSageText,
                    fontSize = 11.sp
                )

                Button(
                    onClick = onOpenOtaDialog,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF234235), contentColor = IvoryText)
                ) {
                    Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("OTA Auto-Update & Sync Settings", fontWeight = FontWeight.ExtraBold)
                }

                Button(
                    onClick = onExportBackup,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = PineBackground)
                ) {
                    Text("Export JSON Backup (PWA Compatible)", fontWeight = FontWeight.ExtraBold)
                }

                OutlinedButton(
                    onClick = onImportBackup,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Import JSON Backup", color = IvoryText, fontWeight = FontWeight.Bold)
                }

                // Cross-launch Geist Command Center (matching Diamond Scorekeeper)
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
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open Geist Command Center", color = SageAccent, fontWeight = FontWeight.Bold)
                }

                if (!confirmReset) {
                    TextButton(onClick = { confirmReset = true }) {
                        Text("Reset Demo Data", color = Color(0xFFFCA5A5), fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = onResetDemoData,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB91C1C), contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Confirm Reset to Pre-Seeded Demo Data", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = AmberBright, fontWeight = FontWeight.Bold)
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
        shape = RoundedCornerShape(24.dp),
        containerColor = PineSurface,
        title = {
            Text("OTA Auto-Update & Sync", color = IvoryText, fontWeight = FontWeight.ExtraBold)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF234235)
                ) {
                    Text(
                        text = "Installed: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = IvoryText
                    )
                }

                Text(
                    text = "Checks GitHub Releases automatically on launch, resume & 12-hour Wi-Fi Autopilot and installs signed Pixel updates in-place while preserving all unit logs, outreach tallies & Troop 377 plans.",
                    color = MutedSageText,
                    fontSize = 11.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Auto-check on launch, resume & Wi-Fi",
                        color = IvoryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = autoCheckUpdates,
                        onCheckedChange = onToggleAutoCheck
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Auto-download & prompt install when found",
                        color = IvoryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = autoDownloadInstall,
                        onCheckedChange = onToggleAutoDownload
                    )
                }

                OutlinedTextField(
                    value = repoInput,
                    onValueChange = { repoInput = it },
                    label = { Text("GitHub Repo (owner/repo)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (statusMessage.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PineBackground,
                        border = BorderStroke(1.dp, PineBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = statusMessage,
                                color = IvoryText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (latestRelease != null && latestRelease.releaseNotes.isNotBlank()) {
                                Text(
                                    text = latestRelease.releaseNotes,
                                    color = MutedSageText,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                if (downloading) {
                    LinearProgressIndicator(
                        progress = { downloadProgress / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp),
                        color = AmberGold,
                        trackColor = PineBackground,
                        strokeCap = StrokeCap.Round
                    )
                    Text(
                        text = "$downloadProgress% downloaded",
                        color = AmberBright,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                if (latestRelease != null && latestRelease.isNewer && latestRelease.apkDownloadUrl.isNotBlank()) {
                    Button(
                        onClick = {
                            onDownloadAndInstall(latestRelease.apkDownloadUrl, latestRelease.tagName)
                        },
                        enabled = !downloading,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberGold,
                            contentColor = PineBackground
                        )
                    ) {
                        Text(
                            text = "Download & Install ${latestRelease.tagName}",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCheckNow(repoInput) },
                enabled = !checking && !downloading,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = PineBackground)
            ) {
                Text(
                    if (checking) "Checking..." else "Check Updates",
                    fontWeight = FontWeight.ExtraBold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    onSaveRepo(repoInput)
                    onDismiss()
                }
            ) {
                Text("Done", color = MutedSageText)
            }
        }
    )
}

@Composable
private fun FieldhouseCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        color = PineSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, PineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), content = content)
    }
}

@Composable
private fun CounterRow(label: String, count: Int, onDelta: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = IvoryText, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(
                onClick = { onDelta(-1) },
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(30.dp)
            ) {
                Text("-", color = IvoryText, fontWeight = FontWeight.Bold)
            }
            Text(
                "$count",
                color = AmberBright,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                modifier = Modifier.padding(horizontal = 10.dp)
            )
            Button(
                onClick = { onDelta(1) },
                contentPadding = PaddingValues(0.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = PineBackground),
                modifier = Modifier.size(30.dp)
            ) {
                Text("+", fontWeight = FontWeight.ExtraBold)
            }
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
        Column(modifier = Modifier.padding(start = 4.dp, top = 8.dp)) {
            Text(
                text = buildString {
                    append(item.label)
                    if (item.assignee.isNotBlank()) append(" (${item.assignee})")
                    if (item.dueDate.isNotBlank()) append(" • ${item.dueDate}")
                },
                color = if (item.completed) MutedSageText else IvoryText,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                textDecoration = if (item.completed) TextDecoration.LineThrough else TextDecoration.None
            )
            if (item.detail.isNotBlank()) {
                Text(item.detail, color = MutedSageText, fontSize = 11.sp)
            }
        }
    }
}
