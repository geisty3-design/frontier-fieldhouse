package com.chadgeist.frontierfieldhouse.ui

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
import com.chadgeist.frontierfieldhouse.data.FieldhouseSeedAndCodec
import com.chadgeist.frontierfieldhouse.model.*
import com.chadgeist.frontierfieldhouse.network.AppUpdater
import com.chadgeist.frontierfieldhouse.network.ReleaseUpdateInfo
import com.chadgeist.frontierfieldhouse.ui.components.*
import com.chadgeist.frontierfieldhouse.ui.theme.*
import com.chadgeist.frontierfieldhouse.util.AutopilotUpdateScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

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
    onCycleThemeMode: () -> Unit,
    onToggleDynamicColor: () -> Unit,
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
    val tap = rememberHapticTap()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val troopListState = rememberLazyListState()

    var activeTab by remember { mutableStateOf(FieldhouseTab.UNITS) }
    var showContactLogger by remember { mutableStateOf(false) }
    var contactLoggerTarget by remember { mutableStateOf("pack-358") }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showOtaUpdateDialog by remember { mutableStateOf(false) }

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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SpatialTopHeader(
                milestones = state.milestones,
                frontierOnly = state.frontierOnlyFilter,
                themeMode = themeMode,
                dynamicColor = dynamicColor,
                latestRelease = latestRelease,
                onCycleThemeMode = onCycleThemeMode,
                onToggleDynamicColor = onToggleDynamicColor,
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

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when (activeTab) {
                    FieldhouseTab.UNITS -> UnitsHubContent(
                        state = state,
                        isCampfire = themeMode == "campfire",
                        onUpdateState = onUpdateState,
                        onOpenContactLogger = { target ->
                            contactLoggerTarget = target
                            showContactLogger = true
                        },
                        onToast = ::toast
                    )
                    FieldhouseTab.ROUNDTABLE -> RoundtableHubContent(
                        state = state,
                        isCampfire = themeMode == "campfire",
                        onUpdateState = onUpdateState,
                        onToast = ::toast
                    )
                    FieldhouseTab.TROOP_377 -> Troop377Content(
                        state = state,
                        isCampfire = themeMode == "campfire",
                        listState = troopListState,
                        onUpdateState = onUpdateState,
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
                                    activeTab = meta.tab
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
            themeMode = themeMode,
            onCycleThemeMode = onCycleThemeMode,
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
private fun SpatialTopHeader(
    milestones: List<DistrictMilestone>,
    frontierOnly: Boolean,
    themeMode: String,
    dynamicColor: Boolean,
    latestRelease: ReleaseUpdateInfo?,
    onCycleThemeMode: () -> Unit,
    onToggleDynamicColor: () -> Unit,
    onToggleFrontierOnly: () -> Unit,
    onOpenQuickLog: () -> Unit,
    onOpenOtaUpdater: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val tap = rememberHapticTap()
    var expanded by remember { mutableStateOf(false) }

    val filtered = remember(milestones, frontierOnly) {
        val base = milestones.filter { !frontierOnly || it.isFrontier }
            .map { it to FieldhouseDomainLogic.daysUntil(it.date) }
        val in14 = base.filter { it.second in -1L..14L }.sortedBy { it.second }
        if (in14.isNotEmpty()) in14 else base.filter { it.second >= 0L }.sortedBy { it.second }.take(4)
    }
    val nextUp = filtered.firstOrNull()

    val themeIcon = when (themeMode) {
        "campfire" -> Icons.Rounded.LocalFireDepartment
        "daylight" -> Icons.Rounded.LightMode
        else -> Icons.Rounded.DarkMode
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Explore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "Frontier",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Fieldhouse · v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Android 18 Spatial Circular Action Pills
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SmallActionPill(
                    text = "+ Log",
                    onClick = onOpenQuickLog,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    HeaderCircleButton(
                        icon = Icons.Rounded.Palette,
                        contentDescription = "Toggle Pixel Material You Wallpaper Palette",
                        active = dynamicColor,
                        onClick = onToggleDynamicColor
                    )
                }

                HeaderCircleButton(
                    icon = themeIcon,
                    contentDescription = "Cycle Pine / Campfire / Daylight Theme",
                    active = themeMode == "campfire",
                    onClick = onCycleThemeMode
                )

                HeaderCircleButton(
                    icon = Icons.Rounded.SystemUpdate,
                    contentDescription = "OTA Auto-Update & Sync",
                    active = latestRelease?.isNewer == true,
                    onClick = onOpenOtaUpdater
                )

                HeaderCircleButton(
                    icon = Icons.Rounded.Settings,
                    contentDescription = "Settings & JSON Backup",
                    onClick = onOpenSettings
                )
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

        // Compact Expandable 14-Day Milestone Capsule
        Surface(
            shape = RoundedCornerShape(if (expanded) 22.dp else 999.dp),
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
                                "14-Day Milestones (${filtered.size})"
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

                    Spacer(Modifier.width(8.dp))
                    SmallActionPill(
                        text = if (frontierOnly) "Frontier Only" else "All Council",
                        onClick = onToggleFrontierOnly,
                        containerColor = if (frontierOnly) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (frontierOnly) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (expanded && filtered.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        filtered.forEach { (ms, days) ->
                            val dayBadge = when {
                                days == 0L -> "Today"
                                days == 1L -> "Tomorrow"
                                days < 0L -> "Active"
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
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            ms.category.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            "$dayBadge · ${ms.date.takeLast(5)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                    Text(
                                        ms.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "+ Add to Pixel Calendar",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.clickable {
                                            openPixelCalendarEvent(
                                                context,
                                                ms.title,
                                                ms.date,
                                                "${ms.category} milestone — Frontier Fieldhouse",
                                                ms.location.ifBlank { "Frontier District" }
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
}

@Composable
private fun UnitsHubContent(
    state: FieldhouseState,
    isCampfire: Boolean,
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

    val currentUnder25 = enriched.count { it.third != null && it.third!! < 25L }
    val needsVisitCount = enriched.count { it.third == null || it.third!! >= 25L }
    val fivePlusMet = enriched.count { it.second.size >= it.first.annualTargetContacts }
    val portfolioAvgPulse = if (state.units.isNotEmpty()) {
        "%.1f".format(state.units.map { it.health.average }.average())
    } else "0.0"

    val unsyncedContacts = remember(state.contacts) {
        state.contacts.filter { !it.syncedToMyScouting }.sortedByDescending { it.contactDate }
    }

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
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Android 18 Expressive Hero Card — Commissioner Portfolio Scorecard
        item {
            ExpressiveHeroCard(isCampfire = isCampfire) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        StatusCapsule(
                            text = "UNIT COMMISSIONER · FRONTIER",
                            containerColor = Color.White.copy(alpha = 0.14f),
                            contentColor = Color(0xFFD4F7E3)
                        )
                        Text(
                            "My 6 Frontier Units",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Text(
                            "Packs 307, 333, 358, 585 & Troops 358, 585",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        SmallActionPill(
                            text = "+ 358 Pair",
                            onClick = { onOpenContactLogger("paired-358") },
                            containerColor = Color.White.copy(alpha = 0.16f),
                            contentColor = Color.White
                        )
                        SmallActionPill(
                            text = "+ 585 Pair",
                            onClick = { onOpenContactLogger("paired-585") },
                            containerColor = Color.White.copy(alpha = 0.16f),
                            contentColor = Color.White
                        )
                    }
                }

                // 3-Column Commissioner Scorecard
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf(
                        "Current (<25d)" to "$currentUnder25/6",
                        "Avg Health" to "$portfolioAvgPulse/5",
                        "5+ Goal Met" to "$fivePlusMet/6"
                    ).forEach { (k, v) ->
                        Surface(
                            color = Color.Black.copy(alpha = 0.24f),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(k, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.75f))
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    v,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontFamily = FontFamily.Monospace,
                                    color = Gold400
                                )
                            }
                        }
                    }
                }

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
        }

        // Unsynced my.scouting Batch Queue Card
        if (unsyncedContacts.isNotEmpty()) {
            item {
                BentoCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${unsyncedContacts.size} Log(s) Ready for my.scouting",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                "Batch-copy all unsynced contact notes in one tap.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SmallActionPill(
                                text = "Copy All",
                                icon = Icons.Rounded.ContentCopy,
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                onClick = {
                                    val batch = unsyncedContacts.joinToString("\n\n====================================\n\n") { log ->
                                        FieldhouseDomainLogic.formatForCommissionerTools(
                                            log.unitName,
                                            log.contactDate,
                                            log.contactFormat,
                                            log.leadersSpokenWith,
                                            log.strengthsObserved,
                                            log.collaborativeGoals,
                                            log.followUpAction,
                                            log.followUpDueDate
                                        )
                                    }
                                    copyToClipboard(context, "Batch Commissioner Contacts", batch)
                                    onToast("Copied ${unsyncedContacts.size} contact log(s) for my.scouting!")
                                }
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
                                    onToast("Marked all contacts synced!")
                                }
                            )
                        }
                    }
                }
            }
        }

        // 6 Spacious Unit Health Bento Cards
        items(visibleUnits, key = { it.first.id }) { (unit, logs, daysSince) ->
            val tier = FieldhouseDomainLogic.contactUrgencyTier(daysSince)
            val badgeBg = when (tier) {
                0 -> Color(0xFF14532D)
                1 -> Color(0xFF78350F)
                else -> Color(0xFF7F1D1D)
            }
            val badgeText = when {
                daysSince == null -> "Needs Initial Log"
                tier == 0 -> "${daysSince}d · Current"
                tier == 1 -> "${daysSince}d · Due Soon (25–34d)"
                else -> "${daysSince}d · Overdue (35+d)"
            }
            val isEditing = editingUnitId == unit.id
            val isHistoryOpen = expandedHistoryId == unit.id

            BentoCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                unit.name,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            StatusCapsule(
                                text = badgeText,
                                containerColor = badgeBg,
                                contentColor = Color.White
                            )
                        }
                        Text(
                            "${unit.meetingNight} · ${unit.meetingLocation}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SmallActionPill(
                            text = if (isEditing) "Done" else "Roster",
                            onClick = { editingUnitId = if (isEditing) null else unit.id }
                        )
                        SmallActionPill(
                            text = "+ Log",
                            onClick = { onOpenContactLogger(unit.id) },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }

                // Annual Contact Progress Tile
                TonalListTile {
                    val progress = (logs.size.toFloat() / unit.annualTargetContacts.coerceAtLeast(1)).coerceIn(0f, 1f)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Annual Contacts (5+ Excellence Target)",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            "${logs.size} / ${unit.annualTargetContacts}+",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp),
                        color = if (logs.size >= unit.annualTargetContacts) Color(0xFF22C55E) else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        strokeCap = StrokeCap.Round
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Last visit: ${logs.firstOrNull()?.contactDate ?: "None"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "+ Schedule Visit",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.clickable {
                                openPixelCalendarEvent(
                                    context,
                                    "Unit Commissioner Visit — ${unit.name}",
                                    LocalDate.now().plusDays(7).toString(),
                                    "Meeting: ${unit.meetingNight}\nCoaching Focus: ${unit.confidentialCoachingNote}",
                                    unit.meetingLocation
                                )
                            }
                        )
                    }
                }

                // Spacious 1-5 Unit Health Pulse
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Unit Health Pulse (Tap 1–5)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Avg ${"%.1f".format(unit.health.average)} / 5.0",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            fontFamily = FontFamily.Monospace
                        )
                    }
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
                            Text(dim, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(96.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                (1..5).forEach { n ->
                                    val active = n <= score
                                    Surface(
                                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .size(width = 34.dp, height = 26.dp)
                                            .clip(CircleShape)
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
                                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (!isEditing) {
                    TonalListTile {
                        unit.leaders.forEach { ldr ->
                            Text(
                                "• ${ldr.role}: ${ldr.name}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (unit.confidentialCoachingNote.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Coaching Focus: ${unit.confidentialCoachingNote}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ModernTextField(
                            value = unit.meetingNight,
                            onValueChange = { v ->
                                onUpdateState(state.copy(units = state.units.map { if (it.id == unit.id) it.copy(meetingNight = v) else it }))
                            },
                            label = "Meeting Night",
                            modifier = Modifier.fillMaxWidth()
                        )
                        ModernTextField(
                            value = unit.meetingLocation,
                            onValueChange = { v ->
                                onUpdateState(state.copy(units = state.units.map { if (it.id == unit.id) it.copy(meetingLocation = v) else it }))
                            },
                            label = "Meeting Location",
                            modifier = Modifier.fillMaxWidth()
                        )
                        ModernTextField(
                            value = unit.confidentialCoachingNote,
                            onValueChange = { v ->
                                onUpdateState(state.copy(units = state.units.map { if (it.id == unit.id) it.copy(confidentialCoachingNote = v) else it }))
                            },
                            label = "Confidential Collaborative Coaching Note",
                            singleLine = false,
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        unit.leaders.forEach { ldr ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ModernTextField(
                                    value = ldr.role,
                                    onValueChange = { r ->
                                        val updatedLeaders = unit.leaders.map { if (it.id == ldr.id) it.copy(role = r) else it }
                                        onUpdateState(state.copy(units = state.units.map { if (it.id == unit.id) it.copy(leaders = updatedLeaders) else it }))
                                    },
                                    label = "Role",
                                    modifier = Modifier.weight(0.42f)
                                )
                                ModernTextField(
                                    value = ldr.name,
                                    onValueChange = { n ->
                                        val updatedLeaders = unit.leaders.map { if (it.id == ldr.id) it.copy(name = n) else it }
                                        onUpdateState(state.copy(units = state.units.map { if (it.id == unit.id) it.copy(leaders = updatedLeaders) else it }))
                                    },
                                    label = "Leader Name",
                                    modifier = Modifier.weight(0.58f)
                                )
                            }
                        }
                    }
                }

                SmallActionPill(
                    text = if (isHistoryOpen) "Hide Logged Contacts (${logs.size})" else "View Logged Contacts (${logs.size})",
                    onClick = { expandedHistoryId = if (isHistoryOpen) null else unit.id }
                )

                if (isHistoryOpen) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        logs.forEach { log ->
                            TonalListTile {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${log.contactDate} · ${log.contactFormat}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        SmallActionPill(
                                            text = if (log.syncedToMyScouting) "Synced ✓" else "Mark Synced",
                                            onClick = {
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
                                        SmallActionPill(
                                            text = "Copy",
                                            icon = Icons.Rounded.ContentCopy,
                                            onClick = {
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
                                Text("With: ${log.leadersSpokenWith}", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "Goals: ${log.collaborativeGoals}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Dropped-Youth Outreach Bento Card (28 Families — No Youth PII)
        item {
            val out = state.droppedYouthOutreach
            val buildSummary = {
                buildString {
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
            }

            BentoCard {
                StatusCapsule(
                    text = "NO YOUTH PII · AGGREGATE ONLY",
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    "Frontier Dropped-Youth Outreach",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    "Packs 307, 333, 358 & 585 · Total Contacted: ${out.totalContacted}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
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
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExpressivePrimaryButton(
                        text = "Copy for Andy & Abby",
                        icon = Icons.Rounded.ContentCopy,
                        onClick = {
                            copyToClipboard(context, "Frontier Outreach Summary", buildSummary())
                            onToast("Copied summary for Andy Rimby & Abby Wertman!")
                        },
                        modifier = Modifier.weight(1f)
                    )
                    SmallActionPill(
                        text = "Share",
                        icon = Icons.Rounded.Share,
                        onClick = { sharePlainText(context, "Frontier Dropped-Youth Outreach", buildSummary()) }
                    )
                }
            }
        }

        // Renewal & Bridging Checklist Bento Card
        item {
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

@Composable
private fun RoundtableHubContent(
    state: FieldhouseState,
    isCampfire: Boolean,
    onUpdateState: (FieldhouseState) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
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
            append("— Chad D. Geist, Frontier District Roundtable & Activities Team")
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            ExpressiveHeroCard(isCampfire = isCampfire) {
                StatusCapsule(
                    text = "2ND WEDNESDAY CADENCE · FRONTIER",
                    containerColor = Color.White.copy(alpha = 0.14f),
                    contentColor = Color(0xFFD4F7E3)
                )
                Text(
                    "Roundtable & District Activities",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Text(
                    "With District/RT Commissioner Andy Rimby & Frontier DE Abby Wertman",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (state.frontierOnlyFilter) {
                            "Frontier Only ON ($hiddenCount Council-Wide hidden)"
                        } else {
                            "Showing Council-Wide Listings"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = Gold400
                    )
                    Switch(
                        checked = state.frontierOnlyFilter,
                        onCheckedChange = { onUpdateState(state.copy(frontierOnlyFilter = it)) }
                    )
                }
            }
        }

        // 2nd Wednesday Dual-Block Cadence Hub + Smart Auto-Rollover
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
                    SmallActionPill(
                        text = "Next 2nd Wed →",
                        onClick = {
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
                            onToast("Rolled forward to 2nd Wednesday ($nextWed)!")
                        }
                    )
                }

                TonalListTile {
                    Text(
                        "6:15 PM · District Commissioner Staff Block",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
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

        // Workshop & Breakout Planner
        item {
            BentoCard {
                Text(
                    "Roundtable Workshop & Promo Generator",
                    style = MaterialTheme.typography.titleLarge
                )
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
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExpressivePrimaryButton(
                        text = "Copy Promo Blurb",
                        icon = Icons.Rounded.ContentCopy,
                        onClick = {
                            copyToClipboard(context, "Roundtable Promo Blurb", buildPromo())
                            onToast("Copied Frontier Roundtable promo blurb!")
                        },
                        modifier = Modifier.weight(1f)
                    )
                    SmallActionPill(
                        text = "Share",
                        icon = Icons.Rounded.Share,
                        onClick = { sharePlainText(context, "Frontier District Roundtable", buildPromo()) }
                    )
                }
            }
        }

        // District Activities Board
        items(visibleActivities, key = { it.id }) { act ->
            BentoCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusCapsule(
                        text = if (act.isFrontier) "FRONTIER · ${act.stage.uppercase()}" else "COUNCIL · ${act.stage.uppercase()}",
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    SmallActionPill(
                        text = "Copy Brief",
                        icon = Icons.Rounded.ContentCopy,
                        onClick = {
                            val brief = "${act.title} (${act.dateLabel})\nPatrols: ${act.patrolCount}\nLeads: ${act.volunteerLeads}\nGear: ${act.gearBins}\nFacility: ${act.facilityNotes}"
                            copyToClipboard(context, act.title, brief)
                            onToast("Copied ${act.title} lead brief!")
                        }
                    )
                }
                Text(act.title, style = MaterialTheme.typography.titleLarge)

                TonalListTile {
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
                    Text("Leads: ${act.volunteerLeads}", style = MaterialTheme.typography.bodySmall)
                    Text("Gear Bins: ${act.gearBins}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Facility: ${act.facilityNotes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (act.retrospectiveNotes.isNotBlank()) {
                        Text("Playbook: ${act.retrospectiveNotes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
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
    }
}

@Composable
private fun Troop377Content(
    state: FieldhouseState,
    isCampfire: Boolean,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onUpdateState: (FieldhouseState) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var collaboratorFilter by remember { mutableStateOf("All") }
    val visibleCampaigns = state.troopCampaigns.filter {
        collaboratorFilter == "All" || it.collaborators.contains(collaboratorFilter)
    }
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
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            ExpressiveHeroCard(isCampfire = isCampfire) {
                StatusCapsule(
                    text = "ASM & SPECIAL EVENTS · TROOP 377",
                    containerColor = Color.White.copy(alpha = 0.14f),
                    contentColor = Gold400
                )
                Text(
                    "Fundraisers, HMSR & Outings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (listOf("All") + FieldhouseSeedAndCodec.TROOP_377_TEAM).forEach { person ->
                        val active = collaboratorFilter == person
                        SmallActionPill(
                            text = person,
                            onClick = { collaboratorFilter = person },
                            containerColor = if (active) Gold400 else Color.Black.copy(alpha = 0.25f),
                            contentColor = if (active) Pine950 else Color.White
                        )
                    }
                }
            }
        }

        items(visibleCampaigns, key = { it.id }) { camp ->
            BentoCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusCapsule(
                        text = "${camp.status.uppercase()} · ${camp.keyDateLabel}",
                        containerColor = if (camp.status == "Active") Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (camp.status == "Active") Pine950 else MaterialTheme.colorScheme.onSurface
                    )
                    SmallActionPill(
                        text = "Share",
                        icon = Icons.Rounded.Share,
                        onClick = {
                            val brief = "${camp.title}\n${camp.keyDateLabel}\nProgress: ${camp.currentProgressLabel}\nCutoff: ${camp.cutoffNote}\n${camp.sortingAndDeliveryPlan}"
                            sharePlainText(context, camp.title, brief)
                        }
                    )
                }
                Text(camp.title, style = MaterialTheme.typography.titleLarge)
                Text(
                    "Progress: ${camp.currentProgressLabel}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                TonalListTile {
                    Text("Cutoff: ${camp.cutoffNote}", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        camp.sortingAndDeliveryPlan,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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

        // 2027 HMSR Summer Camp Bento Card
        item {
            BentoCard {
                StatusCapsule(
                    text = "HMSR 2027 · COUNTS ONLY (NO YOUTH PII)",
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    "2027 Hawk Mountain Scout Reservation",
                    style = MaterialTheme.typography.titleLarge
                )
                TonalListTile {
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
                }
                TonalListTile {
                    Text(
                        "Adult Two-Deep Coverage Roster",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    hmsr.adultCoverageRoster.forEach { slot ->
                        Text(
                            "• ${slot.leaderName} — ${slot.coverageWindow} (${if (slot.yptCurrent) "YPT Current" else "Check YPT"})",
                            style = MaterialTheme.typography.bodySmall
                        )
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

        // Outing Seatbelt, Ratio & Tenting/Truddy Rule Checker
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
                        Text(
                            "Fleet (${report.totalSeatbelts} belts / ${report.totalPassengers} riders)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        SmallActionPill(
                            text = "+ Add Car",
                            onClick = {
                                val nextVeh = calc.vehicles + OutingVehicle(
                                    "veh-${System.currentTimeMillis()}",
                                    "Vehicle ${calc.vehicles.size + 1}",
                                    5,
                                    false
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
                                Text(v.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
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

                // Compliance Verdicts
                TonalListTile {
                    Text(
                        if (report.enoughDriversAndBelts) {
                            "✓ Seatbelts: ${report.totalSeatbelts} belts for ${report.totalPassengers} riders (+${report.seatbeltDelta} spare)"
                        } else {
                            "⚠ Seatbelts/Drivers: Check ${report.totalSeatbelts} belts vs ${report.totalPassengers} riders"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (report.enoughDriversAndBelts) Color(0xFF4ADE80) else Color(0xFFF87171)
                    )
                    Text(
                        if (report.hasTwoDeep21Plus) {
                            "✓ Two-Deep 21+: ${calc.registered21PlusLeaders} registered 21+ leaders (non-MBC-only)"
                        } else {
                            "⚠ STOP: Minimum 2 registered 21+ unit leaders with current YPT required"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (report.hasTwoDeep21Plus) Color(0xFF4ADE80) else Color(0xFFF87171)
                    )
                    Text(
                        if (report.femaleLeaderSatisfied) {
                            "✓ Early 2027 Female 21+ Rule: Satisfied"
                        } else {
                            "⚠ STOP: Overnight activity with female youth requires 1+ registered female leader 21+"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (report.femaleLeaderSatisfied) Color(0xFF4ADE80) else Color(0xFFF87171)
                    )
                    Text(
                        "${if (report.noOneOnOnePass) "✓" else "⚠"} ${report.noOneOnOneDetail}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (report.noOneOnOnePass) Color(0xFF4ADE80) else Gold400
                    )
                }

                // Scouts BSA Separate Tenting & Truddy Estimator
                if (calc.isOvernight) {
                    TonalListTile {
                        Text(
                            "Scouts BSA Separate Tenting & 'Truddy' Estimator",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            "~$youthTents Youth 2-Person Tents + $adultTents Separate Adult Tents",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        CounterRow("Male Youth (11–13)", maleUnder14) { maleUnder14 = maxOf(0, maleUnder14 + it) }
                        CounterRow("Male Youth (14–17)", male14Plus) { male14Plus = maxOf(0, male14Plus + it) }
                        CounterRow("Female Youth (11–13)", femaleUnder14) { femaleUnder14 = maxOf(0, femaleUnder14 + it) }
                        CounterRow("Female Youth (14–17)", female14Plus) { female14Plus = maxOf(0, female14Plus + it) }
                        Text(
                            "Adults tent separately from youth in Scouts BSA (no parent-child tent sharing). Youth tent by same gender & <2-yr age gap; use a 3-Scout 'Truddy' for mixed-gender or odd buddy counts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
    }
}

@Composable
private fun Policy2027Content(
    state: FieldhouseState,
    isCampfire: Boolean,
    onUpdateState: (FieldhouseState) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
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
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            ExpressiveHeroCard(isCampfire = isCampfire) {
                StatusCapsule(
                    text = "100% OFFLINE READY · SCOUTING AMERICA",
                    containerColor = Color.White.copy(alpha = 0.14f),
                    contentColor = Color(0xFFD4F7E3)
                )
                Text(
                    "Pocket Policy & 2027 Redlines",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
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
                            containerColor = if (active) Gold400 else Color.Black.copy(alpha = 0.25f),
                            contentColor = if (active) Pine950 else Color.White
                        )
                    }
                }
            }
        }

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
        shape = RoundedCornerShape(30.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = {
            Text("30-Second Unit Contact Logger", fontWeight = FontWeight.ExtraBold)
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
            }
        },
        confirmButton = {
            ExpressivePrimaryButton(
                text = "Save Log",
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
private fun SettingsBackupDialog(
    themeMode: String,
    onCycleThemeMode: () -> Unit,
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
                    text = "v${BuildConfig.VERSION_NAME} · ANDROID 18 EXPRESSIVE",
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    "Chad D. Geist (BSA ID: 14690091) · Frontier District, HMC\nNon-MBC Scouting roles only. Strictly no youth PII.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedButton(
                    onClick = onCycleThemeMode,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Lighting Mode: ${themeMode.uppercase()} (Tap to Cycle)", fontWeight = FontWeight.Bold)
                }

                ExpressivePrimaryButton(
                    text = "OTA Auto-Update & Sync",
                    icon = Icons.Rounded.SystemUpdate,
                    onClick = onOpenOtaDialog,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = onExportBackup,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Export JSON Backup (PWA Compatible)", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onImportBackup,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Import JSON Backup", fontWeight = FontWeight.Bold)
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

                if (!confirmReset) {
                    TextButton(onClick = { confirmReset = true }) {
                        Text("Reset Demo Data", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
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
                        Text("Confirm Reset to Pre-Seeded Demo Data", fontWeight = FontWeight.ExtraBold)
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
