package com.chadgeist.frontierfieldhouse.wear.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.ScalingLazyListScope
import androidx.wear.compose.foundation.lazy.ScalingLazyListState
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.*
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import com.chadgeist.frontierfieldhouse.wear.BuildConfig
import com.chadgeist.frontierfieldhouse.wear.data.*
import com.chadgeist.frontierfieldhouse.wear.sync.WearSyncClient
import com.chadgeist.frontierfieldhouse.wear.update.WearAppUpdater
import com.chadgeist.frontierfieldhouse.wear.util.WearCommandLogic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val PineBlack = Color(0xFF0A120E)
private val PineSurface = Color(0xFF16241D)
private val PineSurfaceHigh = Color(0xFF203329)
private val AmberGold = Color(0xFFF59E0B)
private val AmberDark = Color(0xFFD97706)
private val SageMint = Color(0xFF52C48C)
private val AlertRed = Color(0xFFF87171)
private val TextCream = Color(0xFFF4F7F4)
private val TextMuted = Color(0xFFA7BCB0)

private val WearFieldhouseColors = Colors(
    primary = AmberGold,
    primaryVariant = AmberDark,
    secondary = SageMint,
    secondaryVariant = SageMint,
    background = PineBlack,
    surface = PineSurface,
    error = AlertRed,
    onPrimary = PineBlack,
    onSecondary = PineBlack,
    onBackground = TextCream,
    onSurface = TextCream,
    onSurfaceVariant = TextMuted,
    onError = PineBlack
)

private fun pulseWristHaptic(context: Context, strongAlert: Boolean = false) {
    runCatching {
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (strongAlert) {
            vibrator?.vibrate(
                VibrationEffect.createWaveform(longArrayOf(0, 180, 110, 240), -1)
            )
        } else {
            vibrator?.vibrate(
                VibrationEffect.createOneShot(28L, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        }
    }
}

/**
 * Wave 15 (v9.0.0): Gentle double-pulse haptic cue at 5:00 remaining in a Roundtable Breakout.
 */
private fun pulseFiveMinWarningHaptic(context: Context) {
    runCatching {
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        vibrator?.vibrate(
            VibrationEffect.createWaveform(longArrayOf(0, 95, 90, 95), -1)
        )
    }
}

/**
 * Fieldhouse 9.0 Milestone Celebration Haptic:
 * Crisp triple-pulse wrist confirmation when hitting a 5th annual unit contact,
 * completing an open follow-up, beaming a 90+ Blue-Ribbon patrol score, or cycling Seasonal Modes.
 */
private fun pulseMilestoneCelebrationHaptic(context: Context) {
    runCatching {
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        vibrator?.vibrate(
            VibrationEffect.createWaveform(longArrayOf(0, 40, 50, 55, 50, 120), -1)
        )
    }
}

private fun formatMmSs(totalSec: Int): String {
    val clamped = totalSec.coerceAtLeast(0)
    val mm = (clamped / 60).toString().padStart(2, '0')
    val ss = (clamped % 60).toString().padStart(2, '0')
    return "$mm:$ss"
}

@Composable
private fun CrownAwareWatchPage(
    listState: ScalingLazyListState = rememberScalingLazyListState(),
    customRotaryDeltaHandler: ((Float) -> Boolean)? = null,
    content: ScalingLazyListScope.() -> Unit
) {
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    Scaffold(
        timeText = { TimeText() },
        vignette = { Vignette(vignettePosition = VignettePosition.TopAndBottom) },
        positionIndicator = { PositionIndicator(scalingLazyListState = listState) }
    ) {
        ScalingLazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                top = 28.dp,
                bottom = 36.dp,
                start = 10.dp,
                end = 10.dp
            ),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(PineBlack)
                .onRotaryScrollEvent { event ->
                    val handledByCustom = customRotaryDeltaHandler?.invoke(event.verticalScrollPixels) == true
                    if (!handledByCustom) {
                        scope.launch {
                            listState.scrollBy(event.verticalScrollPixels)
                        }
                    }
                    true
                }
                .focusRequester(focusRequester)
                .focusable(),
            content = content
        )
    }
}

@Composable
fun WearFieldhouseApp(
    initialRoute: String?,
    onConsumeInitialRoute: () -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val navController = rememberSwipeDismissableNavController()

    var snapshot by remember { mutableStateOf(WearFieldhouseStore.loadSnapshot(context)) }
    var outboxCount by remember { mutableIntStateOf(WearFieldhouseStore.loadOutbox(context).size) }
    var pendingUpdateTag by remember { mutableStateOf(WearAppUpdater.getPendingUpdateTag(context)) }
    var beamedApkTag by remember { mutableStateOf(WearAppUpdater.getBeamedApkTag(context)) }
    var hasStagedApk by remember { mutableStateOf(WearAppUpdater.hasValidStagedApk(context)) }
    var otaStatusText by remember { mutableStateOf(WearAppUpdater.getLastInstallStatus(context)) }
    var bannerText by remember { mutableStateOf<String?>(null) }
    var nowEpochMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    DisposableEffect(context) {
        val listener: () -> Unit = {
            snapshot = WearFieldhouseStore.loadSnapshot(context)
            outboxCount = WearFieldhouseStore.loadOutbox(context).size
            pendingUpdateTag = WearAppUpdater.getPendingUpdateTag(context)
            beamedApkTag = WearAppUpdater.getBeamedApkTag(context)
            hasStagedApk = WearAppUpdater.hasValidStagedApk(context)
            otaStatusText = WearAppUpdater.getLastInstallStatus(context)
        }
        WearFieldhouseStore.addChangeListener(listener)
        onDispose { WearFieldhouseStore.removeChangeListener(listener) }
    }

    // Automatic background OTA check on launch (throttled to every 6 hours)
    LaunchedEffect(Unit) {
        if (WearAppUpdater.shouldRunAutoCheckNow(context)) {
            withContext(Dispatchers.IO) {
                WearAppUpdater.checkLatestWatchRelease().onSuccess { info ->
                    WearAppUpdater.markAutoCheckedNow(context)
                    if (info.isNewer) {
                        WearAppUpdater.setPendingUpdateTag(context, info.tagName)
                        bannerText = "⬆ Watch Update ${info.tagName} Ready"
                    } else {
                        WearAppUpdater.setPendingUpdateTag(context, null)
                    }
                }
            }
        }
    }

    // 1-second live tick for active wrist timers + dual haptic cues for Roundtable Breakouts
    LaunchedEffect(
        snapshot.lastThunderEpochMs,
        snapshot.klondikeRotationStartedEpochMs,
        snapshot.localStationClockEndEpochMs,
        snapshot.localSpotlightClockEndEpochMs,
        snapshot.localBreakoutClockEndEpochMs
    ) {
        var prevThunder = WearFieldhouseStore.computeThunderHoldRemainingSec(snapshot.lastThunderEpochMs)
        var prevWarm = WearFieldhouseStore.computeWarmingRemainingSec(
            snapshot.klondikeRotationStartedEpochMs,
            snapshot.klondikeWarmupMinutes
        )
        var prevStation = ((snapshot.localStationClockEndEpochMs ?: 0L) - System.currentTimeMillis()) / 1000L
        var prevSpot = ((snapshot.localSpotlightClockEndEpochMs ?: 0L) - System.currentTimeMillis()) / 1000L
        var prevBreakout = ((snapshot.localBreakoutClockEndEpochMs ?: 0L) - System.currentTimeMillis()) / 1000L

        while (true) {
            delay(1000L)
            nowEpochMs = System.currentTimeMillis()
            val curThunder = WearFieldhouseStore.computeThunderHoldRemainingSec(snapshot.lastThunderEpochMs, nowEpochMs)
            val curWarm = WearFieldhouseStore.computeWarmingRemainingSec(
                snapshot.klondikeRotationStartedEpochMs,
                snapshot.klondikeWarmupMinutes,
                nowEpochMs
            )
            val curStation = ((snapshot.localStationClockEndEpochMs ?: 0L) - nowEpochMs) / 1000L
            val curSpot = ((snapshot.localSpotlightClockEndEpochMs ?: 0L) - nowEpochMs) / 1000L
            val curBreakout = ((snapshot.localBreakoutClockEndEpochMs ?: 0L) - nowEpochMs) / 1000L

            if (prevThunder > 0 && curThunder == 0) {
                pulseWristHaptic(context, strongAlert = true)
                bannerText = "⚡ 30:00 Thunder Hold Clear!"
            }
            if (prevWarm > 0 && curWarm == 0) {
                pulseWristHaptic(context, strongAlert = true)
                bannerText = "🔥 Klondike Warming Rotation Due!"
            }
            if (prevStation > 0 && curStation <= 0L) {
                pulseWristHaptic(context, strongAlert = true)
                bannerText = "⏱ Station Clock Complete!"
            }
            if (prevSpot > 0 && curSpot <= 0L) {
                pulseWristHaptic(context, strongAlert = true)
                bannerText = "🎤 3:00 Unit Spotlight Done!"
            }
            if (prevBreakout > 300L && curBreakout in 1L..300L) {
                pulseFiveMinWarningHaptic(context)
                bannerText = "🔔 5:00 left in RT Breakout"
            } else if (prevBreakout > 0L && curBreakout <= 0L) {
                pulseWristHaptic(context, strongAlert = true)
                bannerText = "⏱ Wrap up RT Breakout!"
            }

            prevThunder = curThunder
            prevWarm = curWarm
            prevStation = curStation
            prevSpot = curSpot
            prevBreakout = curBreakout
        }
    }

    LaunchedEffect(bannerText) {
        if (bannerText != null) {
            delay(2800L)
            bannerText = null
        }
    }

    LaunchedEffect(initialRoute) {
        val target = initialRoute ?: return@LaunchedEffect
        onConsumeInitialRoute()
        navController.navigate(target)
    }

    MaterialTheme(colors = WearFieldhouseColors) {
        Box(modifier = Modifier.fillMaxSize()) {
            SwipeDismissableNavHost(
                navController = navController,
                startDestination = "home"
            ) {
                composable("home") {
                    LaunchedEffect(Unit) { onSetKeepScreenOn(false) }
                    WearHomeHubScreen(
                        snapshot = snapshot,
                        outboxCount = outboxCount,
                        nowEpochMs = nowEpochMs,
                        pendingUpdateTag = pendingUpdateTag,
                        beamedApkTag = beamedApkTag,
                        hasStagedApk = hasStagedApk,
                        onNavigate = { route ->
                            pulseWristHaptic(context)
                            navController.navigate(route)
                        },
                        onSyncNow = {
                            pulseWristHaptic(context)
                            WearSyncClient.requestFullSyncFromPhone(context) { _, msg ->
                                bannerText = msg
                            }
                        },
                        onCycleSeason = {
                            val order = listOf(
                                "fall-recruiting" to "🍂 Fall",
                                "winter-klondike-renewal" to "❄️ Winter",
                                "spring-crossover" to "🌉 Spring",
                                "summer-hmsr" to "🏕️ Summer"
                            )
                            val curIdx = order.indexOfFirst { it.first == snapshot.activeSeasonId }
                            val (nextId, nextBadge) = order[(curIdx + 1) % order.size]
                            WearFieldhouseStore.saveSnapshot(
                                context,
                                snapshot.copy(
                                    activeSeasonId = nextId,
                                    activeSeasonWristBadge = nextBadge
                                )
                            )
                            WearSyncClient.dispatchActionToPhone(
                                context,
                                WearFieldhouseStore.createSetSeasonalLensAction(nextId)
                            )
                            pulseMilestoneCelebrationHaptic(context)
                            bannerText = "Season: $nextBadge"
                        }
                    )
                }

                composable("timers") {
                    LaunchedEffect(Unit) { onSetKeepScreenOn(false) }
                    WearFieldTimersScreen(
                        snapshot = snapshot,
                        nowEpochMs = nowEpochMs,
                        onUpdateSnapshot = { WearFieldhouseStore.saveSnapshot(context, it) },
                        onBanner = { bannerText = it }
                    )
                }

                composable("units") {
                    LaunchedEffect(Unit) { onSetKeepScreenOn(false) }
                    WearSixUnitsAndVoiceScreen(
                        snapshot = snapshot,
                        onUpdateSnapshot = { WearFieldhouseStore.saveSnapshot(context, it) },
                        onBanner = { bannerText = it }
                    )
                }

                composable("scorer") {
                    LaunchedEffect(Unit) { onSetKeepScreenOn(false) }
                    WearStationScorerAndTrailScreen(
                        snapshot = snapshot,
                        onUpdateSnapshot = { WearFieldhouseStore.saveSnapshot(context, it) },
                        onBanner = { bannerText = it }
                    )
                }

                composable("rollcall") {
                    LaunchedEffect(Unit) { onSetKeepScreenOn(false) }
                    WearFrontier44RollCallScreen(
                        snapshot = snapshot,
                        onUpdateSnapshot = { WearFieldhouseStore.saveSnapshot(context, it) },
                        onBanner = { bannerText = it }
                    )
                }

                composable("bells") {
                    LaunchedEffect(Unit) { onSetKeepScreenOn(false) }
                    WearHmsrBellsAndT377Screen(snapshot = snapshot)
                }

                composable("lantern") {
                    DisposableEffect(Unit) {
                        onSetKeepScreenOn(true)
                        onDispose { onSetKeepScreenOn(false) }
                    }
                    WearRedTentLanternScreen(
                        onExit = { navController.popBackStack() }
                    )
                }

                composable("update") {
                    LaunchedEffect(Unit) { onSetKeepScreenOn(false) }
                    WearOtaUpdateScreen(
                        pendingUpdateTag = pendingUpdateTag,
                        beamedApkTag = beamedApkTag,
                        hasStagedApk = hasStagedApk,
                        otaStatusText = otaStatusText,
                        onBanner = { bannerText = it }
                    )
                }

                composable("tailgate") {
                    LaunchedEffect(Unit) { onSetKeepScreenOn(false) }
                    WearDeliveryTailgateScreen(
                        snapshot = snapshot,
                        onUpdateSnapshot = { WearFieldhouseStore.saveSnapshot(context, it) },
                        onBanner = { bannerText = it }
                    )
                }

                composable("qr") {
                    DisposableEffect(Unit) {
                        onSetKeepScreenOn(true)
                        onDispose { onSetKeepScreenOn(false) }
                    }
                    WearOfflineQrBeamScreen(snapshot = snapshot)
                }

                composable("verdict") {
                    LaunchedEffect(Unit) { onSetKeepScreenOn(false) }
                    Wear2027VerdictScreen()
                }

                composable("eap") {
                    LaunchedEffect(Unit) { onSetKeepScreenOn(false) }
                    WearDaylightAndEapScreen(
                        snapshot = snapshot,
                        onUpdateSnapshot = { WearFieldhouseStore.saveSnapshot(context, it) }
                    )
                }
            }

            if (bannerText != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp, start = 18.dp, end = 18.dp)
                        .clip(CircleShape)
                        .background(AmberGold)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = bannerText!!,
                        color = PineBlack,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// ============================================================================
// HOME HUB SCREEN (PIXEL WATCH 4 COMMAND DECK)
// ============================================================================

@Composable
private fun WearHomeHubScreen(
    snapshot: WearFieldhouseSnapshot,
    outboxCount: Int,
    nowEpochMs: Long,
    pendingUpdateTag: String?,
    beamedApkTag: String?,
    hasStagedApk: Boolean,
    onNavigate: (String) -> Unit,
    onSyncNow: () -> Unit,
    onCycleSeason: () -> Unit = {}
) {
    val thunderRem = WearFieldhouseStore.computeThunderHoldRemainingSec(snapshot.lastThunderEpochMs, nowEpochMs)
    val warmRem = WearFieldhouseStore.computeWarmingRemainingSec(
        snapshot.klondikeRotationStartedEpochMs,
        snapshot.klondikeWarmupMinutes,
        nowEpochMs
    )
    val breakoutRem = (((snapshot.localBreakoutClockEndEpochMs ?: 0L) - nowEpochMs) / 1000L).toInt().coerceAtLeast(0)
    val under25 = WearFieldhouseStore.countUnitsUnder25Days(snapshot.units)
    val urgentUnit = WearFieldhouseStore.findMostUrgentUnit(snapshot.units)
    val nextBell = WearFieldhouseStore.computeNextHmsrBell(snapshot.hmsrBells)
    val updateBadgeTag = beamedApkTag ?: pendingUpdateTag

    CrownAwareWatchPage {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Fieldhouse 9.0 · ${snapshot.activeSeasonWristBadge}",
                    color = AmberGold,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onCycleSeason() }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
                Text(
                    text = when {
                        outboxCount > 0 -> "Queued ($outboxCount) · Tap Sync"
                        snapshot.connectedPhoneName.isNotBlank() -> "✓ ${snapshot.connectedPhoneName}"
                        else -> "Pixel Watch 4 · v${BuildConfig.VERSION_NAME}"
                    },
                    color = if (outboxCount > 0) AmberGold else SageMint,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (updateBadgeTag != null || hasStagedApk) {
            item {
                Chip(
                    onClick = { onNavigate("update") },
                    icon = { Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = PineBlack) },
                    label = {
                        Text(
                            text = if (hasStagedApk) "⬆ Install ${updateBadgeTag ?: "Update"}" else "⬆ Update $updateBadgeTag",
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    },
                    secondaryLabel = {
                        Text(
                            if (hasStagedApk) "Ready in watch cache · 1-tap" else "Tap for wrist OTA install",
                            maxLines = 1
                        )
                    },
                    colors = ChipDefaults.chipColors(
                        backgroundColor = AmberGold,
                        contentColor = PineBlack
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (thunderRem > 0 || breakoutRem > 0 || warmRem > 0) {
            item {
                Chip(
                    onClick = { onNavigate("timers") },
                    label = {
                        Text(
                            text = when {
                                thunderRem > 0 -> "⚡ Hold ${formatMmSs(thunderRem)}"
                                breakoutRem > 0 -> "🔔 Breakout ${formatMmSs(breakoutRem)}"
                                else -> "🔥 Warm ${formatMmSs(warmRem)}"
                            },
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    },
                    secondaryLabel = { Text("Tap to manage active timer", maxLines = 1) },
                    colors = ChipDefaults.chipColors(
                        backgroundColor = Color(0xFF78350F),
                        contentColor = TextCream
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            val unitSubtitle = when {
                urgentUnit != null && urgentUnit.daysSinceContact >= 25 ->
                    "Due: ${urgentUnit.label} (${urgentUnit.daysSinceContact}d) · $under25/6"
                else ->
                    "$under25/6 under 25d · 1-tap & voice log"
            }
            Chip(
                onClick = { onNavigate("units") },
                icon = { Icon(Icons.Rounded.Mic, contentDescription = null, tint = SageMint) },
                label = { Text("My 6 Units", fontWeight = FontWeight.Bold) },
                secondaryLabel = { Text(unitSubtitle, maxLines = 1) },
                colors = ChipDefaults.chipColors(backgroundColor = PineSurface),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Chip(
                onClick = { onNavigate("timers") },
                icon = { Icon(Icons.Rounded.Timer, contentDescription = null, tint = AmberGold) },
                label = { Text("Field Timers", fontWeight = FontWeight.Bold) },
                secondaryLabel = { Text("Thunder · RT Breakout · Klondike", maxLines = 1) },
                colors = ChipDefaults.chipColors(backgroundColor = PineSurface),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Chip(
                onClick = { onNavigate("scorer") },
                icon = { Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = AmberGold) },
                label = { Text("Crown Station Scorer", fontWeight = FontWeight.Bold) },
                secondaryLabel = {
                    Text("Rotary dial · ${snapshot.patrolNames.size} Patrols", maxLines = 1)
                },
                colors = ChipDefaults.chipColors(backgroundColor = PineSurface),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Chip(
                onClick = { onNavigate("rollcall") },
                icon = { Icon(Icons.Rounded.HowToReg, contentDescription = null, tint = SageMint) },
                label = { Text("Oley RT Roll-Call", fontWeight = FontWeight.Bold) },
                secondaryLabel = {
                    Text("${snapshot.rtPresentUnitCodes.size}/44 Frontier Units", maxLines = 1)
                },
                colors = ChipDefaults.chipColors(backgroundColor = PineSurface),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Chip(
                onClick = { onNavigate("bells") },
                icon = { Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = AmberGold) },
                label = { Text("HMSR & Troop 377F", fontWeight = FontWeight.Bold) },
                secondaryLabel = {
                    Text("${nextBell.time24} ${nextBell.label} · ${snapshot.troop377ReadinessPct}%", maxLines = 1)
                },
                colors = ChipDefaults.chipColors(backgroundColor = PineSurface),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            val loadedCount = snapshot.deliveryBays.count { it.pickedUpComplete }
            Chip(
                onClick = { onNavigate("tailgate") },
                icon = { Icon(Icons.Rounded.LocalShipping, contentDescription = null, tint = SageMint) },
                label = { Text("Feb 8 Tailgate Tally", fontWeight = FontWeight.Bold) },
                secondaryLabel = {
                    Text("$loadedCount/${snapshot.deliveryBays.size} Bays Loaded · Krispy/Bean", maxLines = 1)
                },
                colors = ChipDefaults.chipColors(backgroundColor = PineSurface),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Chip(
                onClick = { onNavigate("verdict") },
                icon = { Icon(Icons.Rounded.Gavel, contentDescription = null, tint = SageMint) },
                label = { Text("2027 Rule Verdict", fontWeight = FontWeight.Bold) },
                secondaryLabel = { Text("Tenting · 2-Deep · GTA 7.0.4.3", maxLines = 1) },
                colors = ChipDefaults.chipColors(backgroundColor = PineSurface),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            val daylight = WearCommandLogic.computeOfflineDaylight(snapshot.eapVenueId)
            Chip(
                onClick = { onNavigate("eap") },
                icon = { Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = AmberGold) },
                label = { Text("Daylight & EAP", fontWeight = FontWeight.Bold) },
                secondaryLabel = {
                    Text("Sunset ${daylight.sunsetHHMM} · Dusk ${daylight.duskHHMM}", maxLines = 1)
                },
                colors = ChipDefaults.chipColors(backgroundColor = PineSurface),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Chip(
                onClick = { onNavigate("qr") },
                icon = { Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = AmberGold) },
                label = { Text("Wrist QR Beam", fontWeight = FontWeight.Bold) },
                secondaryLabel = { Text("Offline Oley RT · 2027 GTSS · T377", maxLines = 1) },
                colors = ChipDefaults.chipColors(backgroundColor = PineSurface),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                modifier = Modifier.fillMaxWidth()
            ) {
                CompactChip(
                    onClick = { onNavigate("lantern") },
                    label = { Text("🔴 Torch", fontWeight = FontWeight.ExtraBold) },
                    colors = ChipDefaults.chipColors(
                        backgroundColor = Color(0xFF7F1D1D),
                        contentColor = TextCream
                    )
                )
                CompactChip(
                    onClick = onCycleSeason,
                    label = { Text(snapshot.activeSeasonWristBadge, fontWeight = FontWeight.ExtraBold) },
                    colors = ChipDefaults.chipColors(
                        backgroundColor = PineSurfaceHigh,
                        contentColor = SageMint
                    )
                )
                CompactChip(
                    onClick = onSyncNow,
                    label = { Text("↻ Sync", fontWeight = FontWeight.ExtraBold) },
                    colors = ChipDefaults.chipColors(
                        backgroundColor = PineSurfaceHigh,
                        contentColor = AmberGold
                    )
                )
            }
        }

        item {
            Chip(
                onClick = { onNavigate("update") },
                icon = { Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = SageMint) },
                label = {
                    Text("OTA Auto-Update", fontWeight = FontWeight.Bold)
                },
                secondaryLabel = {
                    Text("v${BuildConfig.VERSION_NAME} · Wi-Fi or Phone Beam", maxLines = 1)
                },
                colors = ChipDefaults.chipColors(backgroundColor = PineSurface),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// ============================================================================
// SCREEN 1: WRIST FIELD TIMERS (THUNDER, RT BREAKOUT DUAL-HAPTIC, WARMING, STATION, SPOTLIGHT)
// ============================================================================

@Composable
private fun WearFieldTimersScreen(
    snapshot: WearFieldhouseSnapshot,
    nowEpochMs: Long,
    onUpdateSnapshot: (WearFieldhouseSnapshot) -> Unit,
    onBanner: (String) -> Unit
) {
    val context = LocalContext.current
    val thunderSec = WearFieldhouseStore.computeThunderHoldRemainingSec(snapshot.lastThunderEpochMs, nowEpochMs)
    val warmSec = WearFieldhouseStore.computeWarmingRemainingSec(
        snapshot.klondikeRotationStartedEpochMs,
        snapshot.klondikeWarmupMinutes,
        nowEpochMs
    )
    val stationSec = (((snapshot.localStationClockEndEpochMs ?: 0L) - nowEpochMs) / 1000L).toInt().coerceAtLeast(0)
    val spotSec = (((snapshot.localSpotlightClockEndEpochMs ?: 0L) - nowEpochMs) / 1000L).toInt().coerceAtLeast(0)
    val breakoutSec = (((snapshot.localBreakoutClockEndEpochMs ?: 0L) - nowEpochMs) / 1000L).toInt().coerceAtLeast(0)

    CrownAwareWatchPage {
        item {
            ListHeader {
                Text("Wrist Field Timers", color = AmberGold, fontWeight = FontWeight.ExtraBold)
            }
        }

        // 1. 30:00 GTSS Thunder / Lightning Hold
        item {
            Chip(
                onClick = {
                    val now = System.currentTimeMillis()
                    pulseWristHaptic(context)
                    onUpdateSnapshot(snapshot.copy(lastThunderEpochMs = now))
                    WearSyncClient.dispatchActionToPhone(
                        context,
                        WearOutboxAction(
                            id = "wact-th-$now",
                            type = "THUNDER_HOLD_RESET",
                            createdEpochMs = now,
                            payload = JSONObject().put("epochMs", now)
                        )
                    )
                    onBanner("⚡ Reset 30:00 Thunder Hold")
                },
                label = {
                    Text(
                        text = if (thunderSec > 0) "⚡ ${formatMmSs(thunderSec)}" else "⚡ 30:00 Thunder Hold",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                secondaryLabel = {
                    Text(
                        if (thunderSec > 0) "Tap on new thunder to reset 30m" else "Tap on thunder/lightning",
                        maxLines = 1
                    )
                },
                colors = ChipDefaults.chipColors(
                    backgroundColor = if (thunderSec > 0) Color(0xFF92400E) else PineSurface,
                    contentColor = TextCream
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (thunderSec > 0) {
            item {
                CompactChip(
                    onClick = {
                        val now = System.currentTimeMillis()
                        pulseWristHaptic(context)
                        onUpdateSnapshot(snapshot.copy(lastThunderEpochMs = null))
                        WearSyncClient.dispatchActionToPhone(
                            context,
                            WearOutboxAction(
                                id = "wact-thclr-$now",
                                type = "THUNDER_HOLD_CLEAR",
                                createdEpochMs = now,
                                payload = JSONObject()
                            )
                        )
                        onBanner("Cleared Thunder Hold")
                    },
                    label = { Text("Clear Thunder Hold") },
                    colors = ChipDefaults.secondaryChipColors()
                )
            }
        }

        // 2. Wave 15 (v9.0.0): Roundtable Breakout Dual-Haptic Cadence Timer (5m warning + 0m wrap-up)
        item {
            Chip(
                onClick = {
                    pulseWristHaptic(context)
                    val nextEnd = if (breakoutSec > 0) null else System.currentTimeMillis() + 20L * 60_000L
                    onUpdateSnapshot(snapshot.copy(localBreakoutClockEndEpochMs = nextEnd))
                    onBanner(if (nextEnd != null) "🔔 Started 20:00 RT Breakout" else "Stopped RT Breakout")
                },
                label = {
                    Text(
                        text = if (breakoutSec > 0) "🔔 ${formatMmSs(breakoutSec)}" else "🔔 20:00 RT Breakout",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                secondaryLabel = {
                    Text(
                        if (breakoutSec > 0) "5m warning + 0m wrap-up haptics" else "Dual haptic cues (5m & 0m)",
                        maxLines = 1
                    )
                },
                colors = ChipDefaults.chipColors(
                    backgroundColor = if (breakoutSec > 0) Color(0xFF14532D) else PineSurface,
                    contentColor = TextCream
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                modifier = Modifier.fillMaxWidth()
            ) {
                CompactChip(
                    onClick = {
                        pulseWristHaptic(context)
                        onUpdateSnapshot(snapshot.copy(localBreakoutClockEndEpochMs = System.currentTimeMillis() + 15L * 60_000L))
                        onBanner("🔔 15:00 RT Breakout")
                    },
                    label = { Text("15m RT", fontWeight = FontWeight.Bold) },
                    colors = ChipDefaults.chipColors(backgroundColor = PineSurfaceHigh)
                )
                CompactChip(
                    onClick = {
                        pulseWristHaptic(context)
                        onUpdateSnapshot(snapshot.copy(localBreakoutClockEndEpochMs = System.currentTimeMillis() + 25L * 60_000L))
                        onBanner("🔔 25:00 RT Breakout")
                    },
                    label = { Text("25m RT", fontWeight = FontWeight.Bold) },
                    colors = ChipDefaults.chipColors(backgroundColor = PineSurfaceHigh)
                )
            }
        }

        // 3. Klondike Warming Tent Rotation
        item {
            Chip(
                onClick = {
                    val now = System.currentTimeMillis()
                    pulseWristHaptic(context)
                    onUpdateSnapshot(snapshot.copy(klondikeRotationStartedEpochMs = now))
                    WearSyncClient.dispatchActionToPhone(
                        context,
                        WearOutboxAction(
                            id = "wact-warm-$now",
                            type = "WARMING_ROTATION_START",
                            createdEpochMs = now,
                            payload = JSONObject()
                                .put("epochMs", now)
                                .put("minutes", snapshot.klondikeWarmupMinutes)
                        )
                    )
                    onBanner("🔥 Started ${snapshot.klondikeWarmupMinutes}m Warming Rotation")
                },
                label = {
                    Text(
                        text = if (warmSec > 0) {
                            "🔥 ${formatMmSs(warmSec)}"
                        } else {
                            "🔥 ${snapshot.klondikeWarmupMinutes}:00 Warming Rot."
                        },
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                secondaryLabel = { Text("Klondike crew cold-weather rotation", maxLines = 1) },
                colors = ChipDefaults.chipColors(
                    backgroundColor = if (warmSec > 0) Color(0xFF065F46) else PineSurface,
                    contentColor = TextCream
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // 4. 12:00 Station Judge Clock
        item {
            val mins = snapshot.stationDefaultMinutes
            Chip(
                onClick = {
                    pulseWristHaptic(context)
                    val nextEnd = if (stationSec > 0) {
                        null
                    } else {
                        System.currentTimeMillis() + mins * 60_000L
                    }
                    onUpdateSnapshot(snapshot.copy(localStationClockEndEpochMs = nextEnd))
                    onBanner(if (nextEnd != null) "⏱ Started ${mins}:00 Station Clock" else "Stopped Station Clock")
                },
                label = {
                    Text(
                        text = if (stationSec > 0) "⏱ ${formatMmSs(stationSec)}" else "⏱ ${mins}:00 Station Clock",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                secondaryLabel = {
                    Text(if (stationSec > 0) "Tap to stop clock" else "Tap when patrol starts", maxLines = 1)
                },
                colors = ChipDefaults.chipColors(backgroundColor = PineSurface),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // 5. 3:00 Oley Roundtable Unit Spotlight Timer
        item {
            Chip(
                onClick = {
                    pulseWristHaptic(context)
                    val nextEnd = if (spotSec > 0) null else System.currentTimeMillis() + 180_000L
                    onUpdateSnapshot(snapshot.copy(localSpotlightClockEndEpochMs = nextEnd))
                    onBanner(if (nextEnd != null) "🎤 Started 3:00 Unit Spotlight" else "Stopped Spotlight Timer")
                },
                label = {
                    Text(
                        text = if (spotSec > 0) "🎤 ${formatMmSs(spotSec)}" else "🎤 03:00 RT Spotlight",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                secondaryLabel = { Text("Oley Roundtable 3-min unit highlight", maxLines = 1) },
                colors = ChipDefaults.chipColors(backgroundColor = PineSurface),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// ============================================================================
// SCREEN 2: MY 6 UNITS PULSE & 15-SECOND WRIST VOICE DEBRIEF
// ============================================================================

@Composable
private fun WearSixUnitsAndVoiceScreen(
    snapshot: WearFieldhouseSnapshot,
    onUpdateSnapshot: (WearFieldhouseSnapshot) -> Unit,
    onBanner: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedUnitId by remember {
        mutableStateOf(
            snapshot.units.firstOrNull()?.id ?: WearFieldhouseStore.DEFAULT_SIX_UNITS.first().id
        )
    }
    val selectedUnit = snapshot.units.firstOrNull { it.id == selectedUnitId }
        ?: snapshot.units.firstOrNull()
        ?: WearFieldhouseStore.DEFAULT_SIX_UNITS.first()

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotEmpty()) {
                val act = WearFieldhouseStore.createVoiceContactAction(
                    unitId = selectedUnit.id,
                    unitLabel = selectedUnit.label,
                    transcript = spoken
                )
                WearSyncClient.dispatchActionToPhone(context, act)
                val newYearContacts = selectedUnit.yearContacts + 1
                val hitFivePlusGoal = newYearContacts >= selectedUnit.targetContacts
                val nextUnits = snapshot.units.map { u ->
                    if (u.id == selectedUnit.id) {
                        u.copy(daysSinceContact = 0, yearContacts = newYearContacts)
                    } else u
                }
                onUpdateSnapshot(snapshot.copy(units = nextUnits))
                if (hitFivePlusGoal) {
                    pulseMilestoneCelebrationHaptic(context)
                    onBanner("🏅 $newYearContacts/${selectedUnit.targetContacts} Goal Met (${selectedUnit.label})!")
                } else {
                    pulseWristHaptic(context)
                    onBanner("🎙 Queued log for ${selectedUnit.label}")
                }
            }
        }
    }

    fun logTouchpoint(unit: WearUnitPulse, note: String) {
        val act = WearFieldhouseStore.createVoiceContactAction(
            unitId = unit.id,
            unitLabel = unit.label,
            transcript = note
        )
        WearSyncClient.dispatchActionToPhone(context, act)
        val newYearContacts = unit.yearContacts + 1
        val hitFivePlusGoal = newYearContacts >= unit.targetContacts
        val nextUnits = snapshot.units.map { u ->
            if (u.id == unit.id) u.copy(daysSinceContact = 0, yearContacts = newYearContacts) else u
        }
        onUpdateSnapshot(snapshot.copy(units = nextUnits))
        if (hitFivePlusGoal) {
            pulseMilestoneCelebrationHaptic(context)
            onBanner("🏅 $newYearContacts/${unit.targetContacts} Goal Met (${unit.label})!")
        } else {
            pulseWristHaptic(context)
            onBanner("✓ Logged ${unit.label}")
        }
    }

    fun logQuickVisitFormat(unit: WearUnitPulse, contactFormat: String, shortTag: String, note: String) {
        val act = WearFieldhouseStore.createQuickVisitLogAction(
            unitId = unit.id,
            unitLabel = unit.label,
            contactFormat = contactFormat,
            note = note
        )
        WearSyncClient.dispatchActionToPhone(context, act)
        val newYearContacts = unit.yearContacts + 1
        val hitFivePlusGoal = newYearContacts >= unit.targetContacts
        val nextUnits = snapshot.units.map { u ->
            if (u.id == unit.id) u.copy(daysSinceContact = 0, yearContacts = newYearContacts) else u
        }
        onUpdateSnapshot(snapshot.copy(units = nextUnits))
        if (hitFivePlusGoal) {
            pulseMilestoneCelebrationHaptic(context)
            onBanner("🏅 $newYearContacts/${unit.targetContacts} Goal Met (${unit.label})!")
        } else {
            pulseWristHaptic(context)
            onBanner("✓ $shortTag logged (${unit.label})")
        }
    }

    fun completeOpenFollowUp(unit: WearUnitPulse) {
        if (unit.openFollowUpText.isBlank()) return
        val act = WearFieldhouseStore.createCompleteFollowUpAction(
            contactId = unit.openFollowUpId,
            unitId = unit.id,
            unitLabel = unit.label
        )
        WearSyncClient.dispatchActionToPhone(context, act)
        val nextUnits = snapshot.units.map { u ->
            if (u.id == unit.id) {
                u.copy(openFollowUpId = "", openFollowUpText = "", openFollowUpDue = "")
            } else u
        }
        onUpdateSnapshot(snapshot.copy(units = nextUnits))
        pulseMilestoneCelebrationHaptic(context)
        onBanner("🏅 Follow-up done (${unit.label})")
    }

    CrownAwareWatchPage {
        item {
            ListHeader {
                Text("My 6 Units", color = AmberGold, fontWeight = FontWeight.ExtraBold)
            }
        }

        items(snapshot.units, key = { it.id }) { u ->
            val isSelected = selectedUnit.id == u.id
            val followTag = if (u.openFollowUpText.isNotBlank()) " · 📌1" else ""
            val metricsTag = if (u.metricsSummary.isNotBlank() && !u.metricsSummary.startsWith("—")) {
                " · ${u.metricsSummary}"
            } else ""
            val badgeText = when {
                u.daysSinceContact < 0 -> "No visit · ${u.yearContacts}/${u.targetContacts}$followTag$metricsTag"
                else -> "${u.daysSinceContact}d ago · ${u.yearContacts}/${u.targetContacts}$followTag$metricsTag"
            }
            val statusTint = when {
                u.daysSinceContact in 0..24 -> SageMint
                u.daysSinceContact in 25..34 -> AmberGold
                else -> AlertRed
            }

            Chip(
                onClick = {
                    pulseWristHaptic(context)
                    selectedUnitId = u.id
                },
                label = {
                    Text(
                        text = "${if (isSelected) "● " else ""}${u.label}",
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isSelected) AmberGold else TextCream
                    )
                },
                secondaryLabel = {
                    Text(badgeText, color = statusTint, maxLines = 1)
                },
                colors = ChipDefaults.chipColors(
                    backgroundColor = if (isSelected) PineSurfaceHigh else PineSurface
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Wave 15 (v9.0.0): Offline Watch-Only Unit Visit Quick-Log (In-Person, Phone/Text, RT Chat)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(PineSurface)
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = "Quick-Log · ${selectedUnit.label}",
                    color = SageMint,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        Triple(
                            "In-Person",
                            "In-Person Visit",
                            "In-person unit visit with ${selectedUnit.label} leadership; steady program progress."
                        ),
                        Triple(
                            "Phone/Text",
                            "Phone/Text",
                            "Phone/text check-in with ${selectedUnit.label} Key 3 on upcoming unit calendar and needs."
                        ),
                        Triple(
                            "RT Chat",
                            "District Event",
                            "Roundtable check-in with ${selectedUnit.label} leaders at Oley."
                        )
                    ).forEach { (shortLbl, fmt, note) ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(PineSurfaceHigh)
                                .clickable {
                                    logQuickVisitFormat(selectedUnit, fmt, shortLbl, note)
                                }
                                .padding(horizontal = 4.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = shortLbl,
                                color = TextCream,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Selected Unit 6-Column my.scouting Metrics Strip
        item {
            val metricPairs = listOf(
                "Trn" to selectedUnit.training,
                "Size" to selectedUnit.size,
                "Grw" to selectedUnit.growth,
                "Adv" to selectedUnit.advancementsLeadership,
                "Out" to selectedUnit.outdoorSuperActivity,
                "Ret" to selectedUnit.retention
            )
            val hasAnyMetrics = metricPairs.any { it.second.isNotBlank() }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(PineSurface)
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${selectedUnit.label} · my.scouting 6-col",
                    color = AmberGold,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!hasAnyMetrics) {
                    Text(
                        text = "No my.scouting metrics entered on phone yet.",
                        color = TextMuted,
                        fontSize = 10.sp
                    )
                } else {
                    for (rowIdx in 0..1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (colIdx in 0..2) {
                                val (lbl, rawVal) = metricPairs[rowIdx * 3 + colIdx]
                                val isRet = lbl == "Ret"
                                val bg = if (isRet && rawVal.isNotBlank()) Color(0xFF003F87) else PineSurfaceHigh
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(bg)
                                        .padding(horizontal = 4.dp, vertical = 3.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = lbl,
                                        color = if (isRet && rawVal.isNotBlank()) Color(0xFFBFDBFE) else TextMuted,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = rawVal.ifBlank { "—" },
                                        color = TextCream,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Open Follow-Up Action + 1-Tap Wrist "✓ Follow-Up Done"
        if (selectedUnit.openFollowUpText.isNotBlank()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF2B210B))
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val dueSuffix = if (selectedUnit.openFollowUpDue.isNotBlank()) {
                        " · Due ${selectedUnit.openFollowUpDue}"
                    } else ""
                    Text(
                        text = "Open follow-up$dueSuffix",
                        color = AmberGold,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = selectedUnit.openFollowUpText,
                        color = TextCream,
                        fontSize = 11.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    CompactChip(
                        onClick = { completeOpenFollowUp(selectedUnit) },
                        label = {
                            Text(
                                "✓ Follow-Up Done",
                                fontWeight = FontWeight.ExtraBold,
                                color = PineBlack
                            )
                        },
                        colors = ChipDefaults.chipColors(
                            backgroundColor = SageMint,
                            contentColor = PineBlack
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            Chip(
                onClick = {
                    pulseWristHaptic(context)
                    runCatching {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(
                                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                            )
                            putExtra(
                                RecognizerIntent.EXTRA_PROMPT,
                                "Debrief ${selectedUnit.label} (no youth PII)"
                            )
                        }
                        voiceLauncher.launch(intent)
                    }.onFailure {
                        logTouchpoint(
                            selectedUnit,
                            "Visited ${selectedUnit.label} leadership; steady program progress."
                        )
                    }
                },
                icon = { Icon(Icons.Rounded.Mic, contentDescription = null, tint = PineBlack) },
                label = {
                    Text(
                        "Voice Note: ${selectedUnit.label}",
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                },
                secondaryLabel = { Text("Syncs to phone my.scouting log", maxLines = 1) },
                colors = ChipDefaults.chipColors(
                    backgroundColor = AmberGold,
                    contentColor = PineBlack
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// ============================================================================
// SCREEN 3: PIXEL WATCH 4 ROTARY-CROWN STATION SCORER & TRAIL CHECK
// ============================================================================

@Composable
private fun WearStationScorerAndTrailScreen(
    snapshot: WearFieldhouseSnapshot,
    onUpdateSnapshot: (WearFieldhouseSnapshot) -> Unit,
    onBanner: (String) -> Unit
) {
    val context = LocalContext.current
    val patrols = snapshot.patrolNames.ifEmpty { listOf("Troop 377F • Patrol") }
    var patrolIdx by remember { mutableIntStateOf(0) }
    val activePatrol = patrols[patrolIdx % patrols.size]

    var pmScore by remember(activePatrol) { mutableIntStateOf(22) }
    var techScore by remember(activePatrol) { mutableIntStateOf(22) }
    var spiritScore by remember(activePatrol) { mutableIntStateOf(23) }
    var gearScore by remember(activePatrol) { mutableIntStateOf(22) }
    val totalScore = pmScore + techScore + spiritScore + gearScore

    // -1 = Crown scrolls page; 0..3 = Crown dials the selected 0..25 rubric score (wet-glove mode)
    var crownTargetIdx by remember { mutableIntStateOf(-1) }
    var crownPixelAccumulator by remember { mutableFloatStateOf(0f) }
    val rubricLabels = listOf("Patrol Method", "Tech Skill", "Scout Spirit", "Safety & Gear")

    fun adjustRubricByIndex(index: Int, delta: Int) {
        when (index) {
            0 -> pmScore = (pmScore + delta).coerceIn(0, 25)
            1 -> techScore = (techScore + delta).coerceIn(0, 25)
            2 -> spiritScore = (spiritScore + delta).coerceIn(0, 25)
            3 -> gearScore = (gearScore + delta).coerceIn(0, 25)
        }
        pulseWristHaptic(context)
    }

    val clearedSet = snapshot.clearedStationsByPatrol[activePatrol].orEmpty().toSet()

    CrownAwareWatchPage(
        customRotaryDeltaHandler = { scrollPx ->
            if (crownTargetIdx in 0..3) {
                crownPixelAccumulator += scrollPx
                val stepThreshold = 38f
                while (crownPixelAccumulator >= stepThreshold) {
                    crownPixelAccumulator -= stepThreshold
                    adjustRubricByIndex(crownTargetIdx, 1)
                }
                while (crownPixelAccumulator <= -stepThreshold) {
                    crownPixelAccumulator += stepThreshold
                    adjustRubricByIndex(crownTargetIdx, -1)
                }
                true
            } else {
                false
            }
        }
    ) {
        item {
            ListHeader {
                Text("Crown Station Scorer", color = AmberGold, fontWeight = FontWeight.ExtraBold)
            }
        }

        // Patrol cycler
        item {
            Chip(
                onClick = {
                    pulseWristHaptic(context)
                    patrolIdx = (patrolIdx + 1) % patrols.size
                },
                label = {
                    Text(activePatrol, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                },
                secondaryLabel = {
                    Text("Tap to switch (${(patrolIdx % patrols.size) + 1}/${patrols.size}) · $totalScore/100", maxLines = 1)
                },
                colors = ChipDefaults.chipColors(backgroundColor = PineSurfaceHigh),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Rotary-Crown Wet-Glove Mode Selector Pill
        item {
            val activeCrownName = if (crownTargetIdx in 0..3) rubricLabels[crownTargetIdx] else "Scroll Page"
            CompactChip(
                onClick = {
                    pulseWristHaptic(context)
                    crownPixelAccumulator = 0f
                    crownTargetIdx = if (crownTargetIdx >= 3) -1 else crownTargetIdx + 1
                },
                label = {
                    Text(
                        text = "◎ Crown: $activeCrownName",
                        fontWeight = FontWeight.ExtraBold,
                        color = if (crownTargetIdx in 0..3) PineBlack else AmberGold,
                        maxLines = 1
                    )
                },
                colors = ChipDefaults.chipColors(
                    backgroundColor = if (crownTargetIdx in 0..3) SageMint else PineSurfaceHigh
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // ST-1..ST-5 Trail Check-In Row
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf("ST-1", "ST-2", "ST-3", "ST-4", "ST-5").forEach { code ->
                    val cleared = clearedSet.contains(code)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (cleared) SageMint else PineSurface)
                            .clickable {
                                pulseWristHaptic(context)
                                val now = System.currentTimeMillis()
                                val hhmm = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
                                val nextCodes = if (cleared) clearedSet - code else clearedSet + code
                                val nextMap = snapshot.clearedStationsByPatrol.toMutableMap().apply {
                                    put(activePatrol, nextCodes.sorted())
                                }
                                onUpdateSnapshot(snapshot.copy(clearedStationsByPatrol = nextMap))
                                WearSyncClient.dispatchActionToPhone(
                                    context,
                                    WearOutboxAction(
                                        id = "wact-trail-$now",
                                        type = "PATROL_TRAIL_CHECKIN",
                                        createdEpochMs = now,
                                        payload = JSONObject()
                                            .put("patrolName", activePatrol)
                                            .put("stationCode", code)
                                            .put("cleared", !cleared)
                                            .put("hhmm", hhmm)
                                    )
                                )
                                onBanner("$activePatrol · $code")
                            }
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = code.removePrefix("ST-").let { "S$it" },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (cleared) PineBlack else TextCream
                        )
                    }
                }
            }
        }

        // 4 Glove-Friendly Rubric Steppers (0..25) — tap label to lock Rotary Crown!
        item {
            WearScoreStepperRow(
                label = "Patrol Method",
                value = pmScore,
                crownFocused = crownTargetIdx == 0,
                onToggleCrownFocus = {
                    pulseWristHaptic(context)
                    crownPixelAccumulator = 0f
                    crownTargetIdx = if (crownTargetIdx == 0) -1 else 0
                },
                onDelta = { adjustRubricByIndex(0, it) }
            )
        }
        item {
            WearScoreStepperRow(
                label = "Tech Skill",
                value = techScore,
                crownFocused = crownTargetIdx == 1,
                onToggleCrownFocus = {
                    pulseWristHaptic(context)
                    crownPixelAccumulator = 0f
                    crownTargetIdx = if (crownTargetIdx == 1) -1 else 1
                },
                onDelta = { adjustRubricByIndex(1, it) }
            )
        }
        item {
            WearScoreStepperRow(
                label = "Scout Spirit",
                value = spiritScore,
                crownFocused = crownTargetIdx == 2,
                onToggleCrownFocus = {
                    pulseWristHaptic(context)
                    crownPixelAccumulator = 0f
                    crownTargetIdx = if (crownTargetIdx == 2) -1 else 2
                },
                onDelta = { adjustRubricByIndex(2, it) }
            )
        }
        item {
            WearScoreStepperRow(
                label = "Safety & Gear",
                value = gearScore,
                crownFocused = crownTargetIdx == 3,
                onToggleCrownFocus = {
                    pulseWristHaptic(context)
                    crownPixelAccumulator = 0f
                    crownTargetIdx = if (crownTargetIdx == 3) -1 else 3
                },
                onDelta = { adjustRubricByIndex(3, it) }
            )
        }

        item {
            Chip(
                onClick = {
                    val now = System.currentTimeMillis()
                    if (totalScore >= 90) {
                        pulseMilestoneCelebrationHaptic(context)
                    } else {
                        pulseWristHaptic(context)
                    }
                    val nextScores = snapshot.scoredTotalsByPatrol.toMutableMap().apply {
                        put(activePatrol, totalScore)
                    }
                    onUpdateSnapshot(snapshot.copy(scoredTotalsByPatrol = nextScores))
                    WearSyncClient.dispatchActionToPhone(
                        context,
                        WearOutboxAction(
                            id = "wact-score-$now",
                            type = "STATION_JUDGE_SCORE",
                            createdEpochMs = now,
                            payload = JSONObject()
                                .put("stationName", snapshot.activeStationName)
                                .put("patrolName", activePatrol)
                                .put("patrolMethod", pmScore)
                                .put("techSkill", techScore)
                                .put("spirit", spiritScore)
                                .put("safetyGear", gearScore)
                        )
                    )
                    onBanner("✓ Beamed $totalScore/100 to Phone")
                },
                label = {
                    Text("Beam $totalScore/100 to Phone", fontWeight = FontWeight.ExtraBold)
                },
                secondaryLabel = { Text(snapshot.activeStationName.ifBlank { "Station Score" }, maxLines = 1) },
                colors = ChipDefaults.chipColors(
                    backgroundColor = AmberGold,
                    contentColor = PineBlack
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (snapshot.leaderboardTop5.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(PineSurfaceHigh)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Live Klondike podium",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = AmberGold
                    )
                    snapshot.leaderboardTop5.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "#${row.rank} ${row.patrolName}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (row.rank == 1) AmberGold else Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${row.totalPoints}p",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = SageMint
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WearScoreStepperRow(
    label: String,
    value: Int,
    crownFocused: Boolean = false,
    onToggleCrownFocus: () -> Unit = {},
    onDelta: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (crownFocused) PineSurfaceHigh else PineSurface)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (crownFocused) "◎ $label" else label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (crownFocused) SageMint else TextCream,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .clickable { onToggleCrownFocus() }
                .padding(vertical = 4.dp)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Button(
                onClick = { onDelta(-1) },
                modifier = Modifier.size(28.dp),
                colors = ButtonDefaults.buttonColors(
                    backgroundColor = PineSurfaceHigh,
                    contentColor = TextCream
                )
            ) {
                Text("−", fontWeight = FontWeight.ExtraBold)
            }
            Text(
                text = "$value",
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (crownFocused) SageMint else AmberGold,
                modifier = Modifier.width(22.dp),
                textAlign = TextAlign.Center
            )
            Button(
                onClick = { onDelta(1) },
                modifier = Modifier.size(28.dp),
                colors = ButtonDefaults.buttonColors(
                    backgroundColor = AmberGold,
                    contentColor = PineBlack
                )
            ) {
                Text("+", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

// ============================================================================
// SCREEN 4: OLEY ROUNDTABLE 44-UNIT WRIST ROLL-CALL (18 PACKS + 26 TROOPS/0022)
// ============================================================================

@Composable
private fun WearFrontier44RollCallScreen(
    snapshot: WearFieldhouseSnapshot,
    onUpdateSnapshot: (WearFieldhouseSnapshot) -> Unit,
    onBanner: (String) -> Unit
) {
    val context = LocalContext.current
    var filterMode by remember { mutableStateOf("All") } // "All" | "My6" | "Pack" | "Troop" | "In"
    val presentSet = remember(snapshot.rtPresentUnitCodes) { snapshot.rtPresentUnitCodes.toSet() }
    val pct = ((presentSet.size * 100.0) / WearFieldhouseStore.FRONTIER_44_UNITS.size).toInt()
    val mySixSet = remember { WearFieldhouseStore.MY_SIX_RT_UNIT_CODES.toSet() }
    val mySixPresentCount = remember(presentSet) {
        WearFieldhouseStore.MY_SIX_RT_UNIT_CODES.count { presentSet.contains(it) }
    }

    val shown = remember(filterMode, presentSet) {
        WearFieldhouseStore.FRONTIER_44_UNITS.filter { u ->
            when (filterMode) {
                "My6" -> mySixSet.contains(u.unitCode)
                "Pack" -> u.program == "Pack"
                "Troop" -> u.program == "Troop"
                "In" -> presentSet.contains(u.unitCode)
                else -> true
            }
        }
    }

    CrownAwareWatchPage {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Oley RT Roll-Call",
                    color = AmberGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "${presentSet.size}/44 ($pct%) • My6: $mySixPresentCount/6",
                    color = SageMint,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf("All" to "44", "My6" to "My6", "Pack" to "P18", "Troop" to "T26", "In" to "✓").forEach { (mode, lbl) ->
                    val active = filterMode == mode
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (active) AmberGold else PineSurface)
                            .clickable {
                                pulseWristHaptic(context)
                                filterMode = mode
                            }
                            .padding(horizontal = 6.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = lbl,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (active) PineBlack else TextCream
                        )
                    }
                }
            }
        }

        if (mySixPresentCount > 0) {
            item {
                CompactChip(
                    onClick = {
                        pulseWristHaptic(context)
                        val act = WearFieldhouseStore.createLogRtMySixAction()
                        WearSyncClient.dispatchActionToPhone(context, act)
                        onUpdateSnapshot(snapshot.copy(rtMySixLoggedCount = mySixPresentCount))
                        onBanner("✓ Queued $mySixPresentCount RT logs to phone")
                    },
                    label = {
                        Text(
                            text = "✓ Log My $mySixPresentCount Present to my.scouting",
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = ChipDefaults.chipColors(
                        backgroundColor = AmberGold,
                        contentColor = PineBlack
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        items(shown, key = { it.unitCode }) { u ->
            val checked = presentSet.contains(u.unitCode)
            val isMySix = mySixSet.contains(u.unitCode)
            Chip(
                onClick = {
                    val now = System.currentTimeMillis()
                    pulseWristHaptic(context)
                    val nextPresent = !checked
                    val nextList = if (nextPresent) {
                        snapshot.rtPresentUnitCodes + u.unitCode
                    } else {
                        snapshot.rtPresentUnitCodes - u.unitCode
                    }
                    onUpdateSnapshot(snapshot.copy(rtPresentUnitCodes = nextList))
                    WearSyncClient.dispatchActionToPhone(
                        context,
                        WearOutboxAction(
                            id = "wact-rt-${u.unitCode}-$now",
                            type = "TOGGLE_RT_ROLLCALL",
                            createdEpochMs = now,
                            payload = JSONObject()
                                .put("unitCode", u.unitCode)
                                .put("present", nextPresent)
                        )
                    )
                    onBanner("${if (nextPresent) "✓" else "−"} ${u.displayLabel}")
                },
                label = {
                    Text(
                        text = "${if (checked) "✓ " else ""}${u.displayLabel}${if (isMySix) " ★" else ""}",
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                colors = ChipDefaults.chipColors(
                    backgroundColor = if (checked) Color(0xFF065F46) else PineSurface,
                    contentColor = TextCream
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// ============================================================================
// SCREEN 5: HMSR CAMP BELLS & TROOP 377F GO/NO-GO GLANCE
// ============================================================================

@Composable
private fun WearHmsrBellsAndT377Screen(
    snapshot: WearFieldhouseSnapshot
) {
    val nextBell = WearFieldhouseStore.computeNextHmsrBell(snapshot.hmsrBells)
    val gtssText = snapshot.troop377DepartureHeadline.ifBlank {
        "Go/No-Go: ${snapshot.troop377ReadinessPct}%"
    }
    val gtssGo = gtssText.startsWith("GO", ignoreCase = true) ||
        (snapshot.troop377DepartureHeadline.isBlank() && snapshot.troop377ReadinessPct >= 85)

    CrownAwareWatchPage {
        item {
            ListHeader {
                Text("Troop 377F & HMSR", color = AmberGold, fontWeight = FontWeight.ExtraBold)
            }
        }

        item {
            Chip(
                onClick = {},
                label = {
                    Text(
                        gtssText,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (gtssGo) SageMint else AmberGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                secondaryLabel = {
                    Text(
                        buildString {
                            append(snapshot.troop377OutingName.ifBlank { "2027 GTSS Gate" })
                            if (snapshot.troop377BayReconBadge.isNotBlank()) {
                                append(" · ${snapshot.troop377BayReconBadge}")
                            }
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = ChipDefaults.chipColors(backgroundColor = PineSurfaceHigh),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (snapshot.hmsrCoverageBadge.isNotBlank()) {
            val hmsrAllSet = snapshot.hmsrCoverageBadge.contains("7/7")
            item {
                Chip(
                    onClick = {},
                    label = {
                        Text(
                            snapshot.hmsrCoverageBadge,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (hmsrAllSet) SageMint else AmberGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    secondaryLabel = {
                        Text("2027 HMSR Split-Shift & Part C", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    colors = ChipDefaults.chipColors(backgroundColor = PineSurface),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        items(snapshot.hmsrBells, key = { it.time24 }) { bell ->
            val isNext = bell.time24 == nextBell.time24
            Chip(
                onClick = {},
                label = {
                    Text(
                        text = "${if (isNext) "▶ " else ""}${bell.time24} · ${bell.label}",
                        fontWeight = if (isNext) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (isNext) AmberGold else TextCream,
                        maxLines = 1
                    )
                },
                secondaryLabel = { Text(bell.location, maxLines = 1) },
                colors = ChipDefaults.chipColors(
                    backgroundColor = if (isNext) PineSurfaceHigh else PineSurface
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// ============================================================================
// SCREEN 6: RED NIGHT-VISION TENT LANTERN (PRESERVES RHODOPSIN NIGHT VISION)
// ============================================================================

@Composable
private fun WearRedTentLanternScreen(
    onExit: () -> Unit
) {
    var level by remember { mutableIntStateOf(1) } // 0 = Low, 1 = Med, 2 = High
    val redBg = when (level) {
        0 -> Color(0xFF450A0A)
        1 -> Color(0xFF991B1B)
        else -> Color(0xFFDC2626)
    }
    val levelName = when (level) {
        0 -> "LOW RED"
        1 -> "MED RED"
        else -> "HIGH RED"
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(redBg)
            .clickable { level = (level + 1) % 3 }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "TENT LANTERN · $levelName",
                color = Color(0xFFFCA5A5),
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Tap screen to cycle brightness",
                color = Color(0xFFFECACA),
                fontSize = 10.sp
            )
            CompactChip(
                onClick = onExit,
                label = { Text("Close", color = Color(0xFFFECACA), fontWeight = FontWeight.Bold) },
                colors = ChipDefaults.chipColors(backgroundColor = Color(0xFF280505))
            )
        }
    }
}

// ============================================================================
// SCREEN 7: ON-WATCH OTA AUTO-UPDATER & PHONE BLUETOOTH APK BEAM
// ============================================================================

@Composable
private fun WearOtaUpdateScreen(
    pendingUpdateTag: String?,
    beamedApkTag: String?,
    hasStagedApk: Boolean,
    otaStatusText: String,
    onBanner: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var autoCheck by remember { mutableStateOf(WearAppUpdater.isAutoCheckEnabled(context)) }
    var busy by remember { mutableStateOf(false) }
    var progressPct by remember { mutableIntStateOf(0) }
    val unlocked = remember(otaStatusText) { WearAppUpdater.canInstallPackagesOnWatch(context) }

    CrownAwareWatchPage {
        item {
            ListHeader {
                Text("Watch Auto-Update", color = AmberGold, fontWeight = FontWeight.ExtraBold)
            }
        }

        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Installed: v${BuildConfig.VERSION_NAME}",
                    color = TextCream,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (unlocked) "✓ Wrist Self-Update Unlocked" else "1-Time ADB Unlock Needed",
                    color = if (unlocked) SageMint else AmberGold,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (hasStagedApk) {
            item {
                Chip(
                    onClick = {
                        pulseWristHaptic(context)
                        WearAppUpdater.installApkViaSession(context)
                            .onSuccess { msg -> onBanner(msg) }
                            .onFailure { err -> onBanner(err.message ?: "Unlock needed") }
                    },
                    icon = { Icon(Icons.Rounded.InstallMobile, contentDescription = null, tint = PineBlack) },
                    label = {
                        Text(
                            "Install ${beamedApkTag ?: pendingUpdateTag ?: "Staged APK"}",
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    },
                    secondaryLabel = { Text("APK ready in watch cache", maxLines = 1) },
                    colors = ChipDefaults.chipColors(
                        backgroundColor = SageMint,
                        contentColor = PineBlack
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            Chip(
                onClick = {
                    if (busy) return@Chip
                    pulseWristHaptic(context)
                    busy = true
                    progressPct = 0
                    scope.launch {
                        val checkRes = withContext(Dispatchers.IO) {
                            WearAppUpdater.checkLatestWatchRelease()
                        }
                        checkRes.onSuccess { info ->
                            WearAppUpdater.markAutoCheckedNow(context)
                            if (!info.isNewer) {
                                WearAppUpdater.setPendingUpdateTag(context, null)
                                WearAppUpdater.setLastInstallStatus(
                                    context,
                                    "✓ Up to date (${info.tagName})"
                                )
                                onBanner("✓ Watch is up to date (${info.tagName})")
                                busy = false
                            } else {
                                WearAppUpdater.setPendingUpdateTag(context, info.tagName)
                                WearAppUpdater.setLastInstallStatus(
                                    context,
                                    "Downloading ${info.tagName}..."
                                )
                                val dlRes = withContext(Dispatchers.IO) {
                                    WearAppUpdater.downloadWatchApkToCache(
                                        context = context,
                                        downloadUrl = info.watchApkDownloadUrl,
                                        onProgress = { pct -> progressPct = pct }
                                    )
                                }
                                dlRes.onSuccess { file ->
                                    busy = false
                                    WearAppUpdater.installApkViaSession(context, file)
                                        .onSuccess { onBanner("Installing ${info.tagName}...") }
                                        .onFailure { e -> onBanner(e.message ?: "Unlock needed") }
                                }.onFailure { e ->
                                    busy = false
                                    WearAppUpdater.setLastInstallStatus(
                                        context,
                                        "Wi-Fi download failed — use Phone Beam"
                                    )
                                    onBanner(e.message ?: "Try Phone Beam")
                                }
                            }
                        }.onFailure {
                            busy = false
                            WearAppUpdater.setLastInstallStatus(
                                context,
                                "Watch offline — tap Beam from Pixel 10"
                            )
                            onBanner("Offline · Tap Beam from Pixel 10")
                        }
                    }
                },
                icon = { Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = PineBlack) },
                label = {
                    Text(
                        if (busy) "Downloading $progressPct%..." else "Check & Install (Wi-Fi)",
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                },
                secondaryLabel = {
                    Text(
                        pendingUpdateTag?.let { "Available: $it" } ?: "Direct from GitHub Releases",
                        maxLines = 1
                    )
                },
                colors = ChipDefaults.chipColors(
                    backgroundColor = AmberGold,
                    contentColor = PineBlack
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Chip(
                onClick = {
                    pulseWristHaptic(context)
                    WearSyncClient.requestPhoneApkBeam(context) { _, msg ->
                        onBanner(msg)
                    }
                },
                icon = { Icon(Icons.Rounded.PhonelinkSetup, contentDescription = null, tint = SageMint) },
                label = {
                    Text("Beam from Pixel 10", fontWeight = FontWeight.Bold, maxLines = 1)
                },
                secondaryLabel = {
                    Text("Streams APK over Bluetooth", maxLines = 1)
                },
                colors = ChipDefaults.chipColors(backgroundColor = PineSurfaceHigh),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Chip(
                onClick = {
                    pulseWristHaptic(context)
                    val next = !autoCheck
                    autoCheck = next
                    WearAppUpdater.setAutoCheckEnabled(context, next)
                    onBanner(if (next) "Auto-Check ON" else "Auto-Check OFF")
                },
                label = {
                    Text(
                        "Auto-Check: ${if (autoCheck) "ON" else "OFF"}",
                        fontWeight = FontWeight.Bold
                    )
                },
                secondaryLabel = { Text("Checks GitHub every 6 hours", maxLines = 1) },
                colors = ChipDefaults.chipColors(backgroundColor = PineSurface),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Text(
                text = otaStatusText,
                color = TextMuted,
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

// ============================================================================
// SCREEN 8: FEB 8, 2027 DELIVERY-DAY TAILGATE TALLY (SYNCED WITH PHONE)
// ============================================================================

@Composable
private fun WearDeliveryTailgateScreen(
    snapshot: WearFieldhouseSnapshot,
    onUpdateSnapshot: (WearFieldhouseSnapshot) -> Unit,
    onBanner: (String) -> Unit
) {
    val context = LocalContext.current
    val sortedCount = snapshot.deliveryBays.count { it.sortedReady }
    val loadedCount = snapshot.deliveryBays.count { it.pickedUpComplete }

    CrownAwareWatchPage {
        item {
            ListHeader {
                Text("Feb 8 Tailgate", color = AmberGold, fontWeight = FontWeight.ExtraBold)
            }
        }

        item {
            Text(
                text = "Sorted $sortedCount/${snapshot.deliveryBays.size} · Loaded $loadedCount/${snapshot.deliveryBays.size}",
                color = SageMint,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        items(snapshot.deliveryBays) { bay ->
            val (nextSorted, nextLoaded, statusText) = when {
                bay.pickedUpComplete -> Triple(false, false, "LOADED ✓")
                bay.sortedReady -> Triple(true, true, "SORTED")
                else -> Triple(true, false, "STAGING")
            }
            val bgColor = when {
                bay.pickedUpComplete -> SageMint
                bay.sortedReady -> AmberGold
                else -> PineSurface
            }
            val fgColor = if (bay.pickedUpComplete || bay.sortedReady) PineBlack else TextCream

            Chip(
                onClick = {
                    pulseWristHaptic(context)
                    val now = System.currentTimeMillis()
                    val updated = snapshot.deliveryBays.map {
                        if (it.id == bay.id) it.copy(sortedReady = nextSorted, pickedUpComplete = nextLoaded) else it
                    }
                    onUpdateSnapshot(snapshot.copy(deliveryBays = updated))
                    WearSyncClient.dispatchActionToPhone(
                        context,
                        WearOutboxAction(
                            id = "wact-bay-${bay.id}-$now",
                            type = "TOGGLE_DELIVERY_BAY_STATUS",
                            createdEpochMs = now,
                            payload = JSONObject()
                                .put("bayId", bay.id)
                                .put("sortedReady", nextSorted)
                                .put("pickedUpComplete", nextLoaded)
                        )
                    )
                    val nextLabel = when {
                        nextLoaded -> "LOADED ✓"
                        nextSorted -> "SORTED"
                        else -> "STAGING"
                    }
                    onBanner("${bay.leadAdult} → $nextLabel")
                },
                label = {
                    Text(
                        "${bay.leadAdult} · $statusText",
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                },
                secondaryLabel = {
                    Text(
                        "${bay.glazedDoz}G/${bay.assortedDoz}A doz · ${bay.coffeeBags} bags",
                        maxLines = 1
                    )
                },
                colors = ChipDefaults.chipColors(
                    backgroundColor = bgColor,
                    contentColor = fgColor
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// ============================================================================
// SCREEN 9: 100% OFFLINE WRIST QR BEAM (CHURCH BASEMENTS & CAMPSITES)
// ============================================================================

@Composable
private fun WearOfflineQrBeamScreen(
    snapshot: WearFieldhouseSnapshot
) {
    val context = LocalContext.current
    val cards = remember(snapshot.nextRtDate, snapshot.rtVenue) {
        listOf(
            "Oley RT" to "FRONTIER RT (${snapshot.nextRtDate})\n${snapshot.rtVenue}\n6:15 PM DC | 7:00 PM RT",
            "2027 GTSS" to "2027 GTSS REDLINES\n2-Deep 21+ (no MBC-only)\nFemale 21+ OVERNIGHT\nNo E-Scooters/E-Bikes\nGTA 7.0.4.3 pre-Jan 1 OK",
            "Troop 377F" to "WELCOME TO TROOP 377F\nFrontier District, HMC\nCampouts, Feb 8 Fundraiser & 2027 HMSR Summer Camp"
        )
    }
    var idx by remember { mutableIntStateOf(0) }
    val active = cards[idx % cards.size]
    val matrix = remember(active.second) { WearCommandLogic.encodeQrMatrix(active.second) }

    CrownAwareWatchPage {
        item {
            CompactChip(
                onClick = {
                    pulseWristHaptic(context)
                    idx = (idx + 1) % cards.size
                },
                label = {
                    Text(
                        "QR: ${active.first} (${idx + 1}/${cards.size})",
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                colors = ChipDefaults.chipColors(
                    backgroundColor = AmberGold,
                    contentColor = PineBlack
                )
            )
        }

        item {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(126.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White)
                        .padding(7.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val n = matrix.size
                        if (n == 0) return@Canvas
                        val cell = size.minDimension / n.toFloat()
                        for (r in 0 until n) {
                            for (c in 0 until n) {
                                if (matrix[r][c]) {
                                    drawRect(
                                        color = Color(0xFF060E0B),
                                        topLeft = Offset(c * cell, r * cell),
                                        size = Size(cell + 0.35f, cell + 0.35f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Tap gold pill to switch card",
                color = TextMuted,
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// ============================================================================
// SCREEN 10: 3-TAP 2027 GTSS & GTA 7.0.4.3 WRIST VERDICT REFEREE
// ============================================================================

@Composable
private fun Wear2027VerdictScreen() {
    val context = LocalContext.current
    val topics = listOf("tenting" to "Tenting", "leadership" to "2-Deep / Female", "gta" to "Jan 1 GTA")
    var topicIdx by remember { mutableIntStateOf(0) }
    val topic = topics[topicIdx % topics.size]

    var optA by remember { mutableStateOf(true) }
    var optB by remember { mutableStateOf(false) }
    var ageGap by remember { mutableIntStateOf(1) }

    val verdict = remember(topic.first, optA, optB, ageGap) {
        WearCommandLogic.evaluateWrist2027Verdict(topic.first, optA, optB, ageGap)
    }
    val verdictBg = when (verdict.level) {
        "PASS" -> Color(0xFF064E3B)
        "CAUTION" -> Color(0xFF78350F)
        else -> Color(0xFF7F1D1D)
    }

    CrownAwareWatchPage {
        item {
            Chip(
                onClick = {
                    pulseWristHaptic(context)
                    topicIdx = (topicIdx + 1) % topics.size
                },
                label = { Text("Topic: ${topic.second}", fontWeight = FontWeight.ExtraBold) },
                secondaryLabel = { Text("Tap to switch rule", maxLines = 1) },
                colors = ChipDefaults.chipColors(backgroundColor = PineSurfaceHigh),
                modifier = Modifier.fillMaxWidth()
            )
        }

        when (topic.first) {
            "tenting" -> {
                item {
                    Chip(
                        onClick = {
                            pulseWristHaptic(context)
                            optA = !optA
                        },
                        label = { Text(if (optA) "Adult in Tent: YES" else "Youth-Only Tent") },
                        colors = ChipDefaults.chipColors(backgroundColor = PineSurface),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (optA) {
                    item {
                        Chip(
                            onClick = {
                                pulseWristHaptic(context)
                                optB = !optB
                            },
                            label = { Text(if (optB) "Cub Parent/Own Child" else "Scouts BSA / Other") },
                            colors = ChipDefaults.chipColors(backgroundColor = PineSurface),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    item {
                        Chip(
                            onClick = {
                                pulseWristHaptic(context)
                                ageGap = (ageGap + 1) % 5
                            },
                            label = { Text("Same Gender · Gap: ${ageGap}y") },
                            colors = ChipDefaults.chipColors(backgroundColor = PineSurface),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            "leadership" -> {
                item {
                    Chip(
                        onClick = {
                            pulseWristHaptic(context)
                            optA = !optA
                        },
                        label = { Text(if (optA) "2+ Unit 21+ (Non-MBC)" else "<2 Unit Leaders 21+") },
                        colors = ChipDefaults.chipColors(backgroundColor = PineSurface),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Chip(
                        onClick = {
                            pulseWristHaptic(context)
                            optB = !optB
                        },
                        label = { Text(if (optB) "Overnight Female (No F21+)" else "Daytime or Female 21+ OK") },
                        colors = ChipDefaults.chipColors(backgroundColor = PineSurface),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            else -> {
                item {
                    Chip(
                        onClick = {
                            pulseWristHaptic(context)
                            optA = !optA
                        },
                        label = { Text(if (optA) "Underway Pre-Jan 1, 2027" else "Started On/After Jan 1") },
                        colors = ChipDefaults.chipColors(backgroundColor = PineSurface),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(verdictBg)
                    .padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = verdict.headline,
                    color = TextCream,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = verdict.detail,
                    color = TextCream,
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

// ============================================================================
// SCREEN 11: OFFLINE DAYLIGHT ALMANAC & POCKET EAP (HMSR / OLEY / FLEETWOOD)
// ============================================================================

@Composable
private fun WearDaylightAndEapScreen(
    snapshot: WearFieldhouseSnapshot,
    onUpdateSnapshot: (WearFieldhouseSnapshot) -> Unit
) {
    val context = LocalContext.current
    val venues = listOf("hmsr", "oley-rt", "fleetwood-park")
    val curIdx = venues.indexOf(snapshot.eapVenueId).takeIf { it >= 0 } ?: 0
    val daylight = remember(snapshot.eapVenueId) {
        WearCommandLogic.computeOfflineDaylight(snapshot.eapVenueId)
    }

    CrownAwareWatchPage {
        item {
            Chip(
                onClick = {
                    pulseWristHaptic(context)
                    val nextId = venues[(curIdx + 1) % venues.size]
                    onUpdateSnapshot(snapshot.copy(eapVenueId = nextId))
                },
                label = { Text(daylight.shortName, fontWeight = FontWeight.ExtraBold, maxLines = 1) },
                secondaryLabel = { Text("Tap to cycle venue", maxLines = 1) },
                colors = ChipDefaults.chipColors(backgroundColor = PineSurfaceHigh),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(PineSurface)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Dawn ${daylight.dawnHHMM} · Rise ${daylight.sunriseHHMM}",
                    color = AmberGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Sunset ${daylight.sunsetHHMM} · Dusk ${daylight.duskHHMM}",
                    color = SageMint,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF3F1515))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "EAP & EMS CORRIDOR",
                    color = AmberGold,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = daylight.emsCorridor,
                    color = TextCream,
                    fontSize = 10.sp
                )
                Text(
                    text = "Rally: ${snapshot.eapRallyPointNote}",
                    color = TextMuted,
                    fontSize = 10.sp
                )
            }
        }
    }
}
