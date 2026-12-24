package com.chadgeist.frontierfieldhouse.ui

import android.app.Activity
import android.app.KeyguardManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.chadgeist.frontierfieldhouse.data.FieldhouseSeedAndCodec
import com.chadgeist.frontierfieldhouse.model.*
import com.chadgeist.frontierfieldhouse.ui.components.*
import com.chadgeist.frontierfieldhouse.ui.theme.Gold400
import com.chadgeist.frontierfieldhouse.ui.theme.Pine950
import com.chadgeist.frontierfieldhouse.util.FieldhouseActiveTimerNotifier
import com.chadgeist.frontierfieldhouse.util.FieldhouseV390FlagshipLogic
import com.chadgeist.frontierfieldhouse.util.FieldhouseV400PlatformLogic
import kotlinx.coroutines.delay
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private fun v400Copy(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun v400ShareHtmlFile(
    context: Context,
    brief: FieldhouseV390FlagshipLogic.ShareableVisualBriefKt,
    onToast: (String) -> Unit
) {
    runCatching {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val htmlFile = File(exportDir, brief.filename)
        htmlFile.writeText(brief.html)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            htmlFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/html"
            putExtra(Intent.EXTRA_SUBJECT, brief.title)
            putExtra(Intent.EXTRA_TEXT, brief.plainSummary)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, brief.title))
    }.onFailure {
        val fallback = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, brief.title)
            putExtra(Intent.EXTRA_TEXT, brief.plainSummary)
        }
        context.startActivity(Intent.createChooser(fallback, brief.title))
        onToast("Shared plain certificate citation")
    }
}

@Composable
private fun V400StepperRow(
    label: String,
    value: Int,
    onDelta: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SmallActionPill(text = "−", onClick = { onDelta(-1) })
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleSmall,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold
            )
            SmallActionPill(
                text = "+",
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                onClick = { onDelta(1) }
            )
        }
    }
}

// ============================================================================
// 1. ROLE-AWARE "MISSION MODE" SWITCHER & UNIFIED TODAY COCKPIT
// ============================================================================

@Composable
fun MissionModeCockpitBentoCard(
    state: FieldhouseState,
    onUpdateV400: (PlatformV400StateKt) -> Unit,
    onNavigateTab: (FieldhouseTab) -> Unit,
    onOpenQuickLog: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val todayIso = remember { LocalDate.now().toString() }
    val v400 = state.platformV400
    val activeMeta = remember(v400.missionMode) {
        FieldhouseV400PlatformLogic.getMissionModeMeta(v400.missionMode)
    }
    val tiles = remember(state, todayIso) {
        FieldhouseV400PlatformLogic.buildMissionCockpitTiles(state, todayIso)
    }

    var nowEpochMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val rotationStarted = v400.klondikeRotationStartedEpochMs
    val warmupMinutes = state.fieldOpsV370.klondikeWarmupMinutes.coerceIn(5, 120)

    LaunchedEffect(rotationStarted) {
        if (rotationStarted != null) {
            while (true) {
                nowEpochMs = System.currentTimeMillis()
                delay(1_000L)
            }
        }
    }

    val remainingRotationSec = if (rotationStarted != null) {
        maxOf(0L, ((rotationStarted + warmupMinutes * 60_000L) - nowEpochMs) / 1_000L)
    } else null

    BentoCard(
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusCapsule(
                        text = "${activeMeta.badge} · V4.0",
                        containerColor = Gold400,
                        contentColor = Pine950
                    )
                    if (remainingRotationSec != null) {
                        val timerText = if (remainingRotationSec > 0L) {
                            "🔥 ${remainingRotationSec / 60}:${"%02d".format(remainingRotationSec % 60)}"
                        } else {
                            "🔥 ROTATION DUE"
                        }
                        StatusCapsule(
                            text = timerText,
                            containerColor = Color(0xFF0C4A6E),
                            contentColor = Color(0xFFBAE6FD)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = activeMeta.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (v400.missionMode == "hmsr-klondike-command") {
                    SmallActionPill(
                        text = "${warmupMinutes}m Clock",
                        icon = Icons.Rounded.Timer,
                        onClick = {
                            val started = System.currentTimeMillis()
                            nowEpochMs = started
                            onUpdateV400(v400.copy(klondikeRotationStartedEpochMs = started))
                            FieldhouseActiveTimerNotifier.startKlondikeRotationNotification(
                                context = context,
                                startedEpochMs = started,
                                durationMinutes = warmupMinutes
                            )
                            onToast("Started ${warmupMinutes}m Klondike rotation status-bar alert")
                        }
                    )
                    SmallActionPill(
                        text = "QR",
                        icon = Icons.Rounded.QrCodeScanner,
                        onClick = onOpenQrScanner
                    )
                } else {
                    SmallActionPill(
                        text = "+ Log",
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        onClick = onOpenQuickLog
                    )
                }
            }
        }

        // 5 Mission Mode Selector Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FieldhouseV400PlatformLogic.MISSION_MODES.forEach { mode ->
                val selected = mode.id == v400.missionMode
                SmallActionPill(
                    text = mode.shortLabel,
                    containerColor = if (selected) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (selected) Pine950 else MaterialTheme.colorScheme.onSurface,
                    onClick = {
                        onUpdateV400(v400.copy(missionMode = mode.id))
                        onNavigateTab(mode.primaryTab)
                        onToast("Mission Mode: ${mode.title}")
                    }
                )
            }
        }

        // Horizontal 3-Tile Today Cockpit Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            tiles.forEach { tile ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .width(248.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onNavigateTab(tile.targetTab) }
                ) {
                    Column(
                        modifier = Modifier.padding(13.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = tile.eyebrow.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Gold400,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = tile.headline,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = tile.detail,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// 2. BIOMETRIC / PIN "COMMISSIONER VAULT" & TIME-MACHINE CHECKPOINTS
// ============================================================================

private val CHECKPOINT_PRESETS_KT = listOf(
    "Jan 1 Cutover Baseline",
    "Pre-Oley Roundtable",
    "Post-Klondike 2027",
    "Pre-Feb 8 Delivery"
)

@Composable
fun CommissionerVaultAndCheckpointsBentoCard(
    state: FieldhouseState,
    onSetPrivacyBlurMode: (Boolean) -> Unit,
    onUpdateV400: (PlatformV400StateKt) -> Unit,
    onRestoreCheckpoint: (FieldhouseState, String) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val v400 = state.platformV400
    val isLocked = state.privacyBlurMode

    var pinDraft by remember { mutableStateOf("") }
    var editingPin by remember { mutableStateOf(false) }
    var checkpointNameDraft by remember { mutableStateOf("") }
    var selectedCheckpointId by remember(v400.checkpoints.size) {
        mutableStateOf(v400.checkpoints.firstOrNull()?.id.orEmpty())
    }

    val keyguardManager = remember {
        context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    }
    val deviceSecure = remember { keyguardManager?.isDeviceSecure == true }

    val biometricLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            onSetPrivacyBlurMode(false)
            onToast("Commissioner Vault unlocked via Pixel Biometrics / Screen Lock")
        } else {
            onToast("Pixel biometric unlock cancelled")
        }
    }

    @Suppress("DEPRECATION")
    fun triggerPixelBiometricUnlock() {
        val intent = keyguardManager?.createConfirmDeviceCredentialIntent(
            "Frontier Fieldhouse Commissioner Vault",
            "Authenticate to reveal confidential Unit Commissioner coaching notes"
        )
        if (intent != null) {
            runCatching { biometricLauncher.launch(intent) }
                .onFailure { onToast("Use 4-digit Vault PIN below to unlock") }
        } else {
            onToast("Set a Pixel screen lock or 4-digit Vault PIN")
        }
    }

    val activeCheckpoint = v400.checkpoints.firstOrNull { it.id == selectedCheckpointId }
        ?: v400.checkpoints.firstOrNull()

    val diffSummary = remember(state, activeCheckpoint) {
        if (activeCheckpoint != null) {
            FieldhouseV400PlatformLogic.computeCheckpointDiff(state, activeCheckpoint)
        } else null
    }

    fun saveCheckpointNow(labelOverride: String? = null) {
        val label = (labelOverride ?: checkpointNameDraft).trim().ifBlank { "Field Checkpoint" }
        val cp = FieldhouseV400PlatformLogic.createFieldCheckpoint(state, label)
        val nextList = (listOf(cp) + v400.checkpoints).take(12)
        onUpdateV400(v400.copy(checkpoints = nextList))
        selectedCheckpointId = cp.id
        checkpointNameDraft = ""
        onToast("Saved checkpoint: \"${cp.label}\"")
    }

    BentoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "PIXEL BIOMETRIC VAULT & CHECKPOINTS",
                    style = MaterialTheme.typography.labelSmall,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "Confidential Notes Lock & Monthly Diff",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            if (!isLocked) {
                SmallActionPill(
                    text = "Lock Vault",
                    icon = Icons.Rounded.Lock,
                    containerColor = Gold400,
                    contentColor = Pine950,
                    onClick = {
                        onSetPrivacyBlurMode(true)
                        onToast("Commissioner Vault LOCKED — confidential notes masked")
                    }
                )
            } else {
                StatusCapsule(
                    text = "LOCKED",
                    containerColor = Color(0xFF7F1D1D),
                    contentColor = Color(0xFFFECACA)
                )
            }
        }

        // Part A: Pixel Biometric + Cross-Platform 4-Digit PIN Controls
        TonalListTile {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        deviceSecure && v400.vaultPinHash.isNotBlank() -> "Pixel Biometric + 4-Digit PIN Armed"
                        deviceSecure -> "Pixel Fingerprint / Face Lock Ready"
                        v400.vaultPinHash.isNotBlank() -> "4-Digit Cloud-Synced PIN Armed"
                        else -> "Quick Tabletop Shield (Set PIN for extra lock)"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = Gold400,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (!isLocked) {
                    SmallActionPill(
                        text = if (v400.vaultPinHash.isNotBlank()) "Change PIN" else "Set PIN",
                        onClick = { editingPin = !editingPin }
                    )
                }
            }

            if (editingPin && !isLocked) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ModernTextField(
                        value = pinDraft,
                        onValueChange = { pinDraft = it.filter { ch -> ch.isDigit() }.take(6) },
                        label = "4–6 Digit Vault PIN",
                        modifier = Modifier.weight(1f)
                    )
                    SmallActionPill(
                        text = "Save",
                        containerColor = Gold400,
                        contentColor = Pine950,
                        onClick = {
                            if (pinDraft.length < 4) {
                                onToast("Enter at least 4 digits")
                            } else {
                                onUpdateV400(
                                    v400.copy(
                                        vaultPinHash = FieldhouseV400PlatformLogic.hashVaultPin(pinDraft),
                                        vaultAutoLockConfidential = true
                                    )
                                )
                                pinDraft = ""
                                editingPin = false
                                onToast("Saved Commissioner Vault PIN (syncs with PWA)")
                            }
                        }
                    )
                    if (v400.vaultPinHash.isNotBlank()) {
                        SmallActionPill(
                            text = "Clear",
                            onClick = {
                                onUpdateV400(v400.copy(vaultPinHash = "", vaultAutoLockConfidential = false))
                                editingPin = false
                                onToast("Cleared Vault PIN")
                            }
                        )
                    }
                }
            }

            if (isLocked) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (deviceSecure) {
                        SmallActionPill(
                            text = "Pixel Fingerprint / Face",
                            icon = Icons.Rounded.Fingerprint,
                            containerColor = Gold400,
                            contentColor = Pine950,
                            onClick = ::triggerPixelBiometricUnlock
                        )
                    }
                    if (v400.vaultPinHash.isNotBlank()) {
                        ModernTextField(
                            value = pinDraft,
                            onValueChange = { pinDraft = it.filter { ch -> ch.isDigit() }.take(6) },
                            label = "PIN",
                            modifier = Modifier.weight(1f)
                        )
                        SmallActionPill(
                            text = "Unlock",
                            icon = Icons.Rounded.LockOpen,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            onClick = {
                                if (FieldhouseV400PlatformLogic.verifyVaultPin(pinDraft, v400.vaultPinHash)) {
                                    pinDraft = ""
                                    onSetPrivacyBlurMode(false)
                                    onToast("Commissioner Vault unlocked")
                                } else {
                                    onToast("Incorrect Vault PIN")
                                }
                            }
                        )
                    } else if (!deviceSecure) {
                        SmallActionPill(
                            text = "Unlock Notes",
                            icon = Icons.Rounded.LockOpen,
                            onClick = { onSetPrivacyBlurMode(false) }
                        )
                    }
                }
            }
        }

        // Part B: Time-Machine Named Checkpoints & Diff Viewer
        TonalListTile {
            Text(
                text = "Time-Machine Checkpoints & Monthly Diff",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.ExtraBold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ModernTextField(
                    value = checkpointNameDraft,
                    onValueChange = { checkpointNameDraft = it },
                    label = "Checkpoint Label",
                    modifier = Modifier.weight(1f)
                )
                SmallActionPill(
                    text = "Save",
                    icon = Icons.Rounded.History,
                    containerColor = Gold400,
                    contentColor = Pine950,
                    onClick = { saveCheckpointNow() }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CHECKPOINT_PRESETS_KT.forEach { preset ->
                    SmallActionPill(
                        text = "+ $preset",
                        onClick = { saveCheckpointNow(preset) }
                    )
                }
            }

            if (v400.checkpoints.isNotEmpty() && activeCheckpoint != null && diffSummary != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    v400.checkpoints.forEach { cp ->
                        val active = cp.id == activeCheckpoint.id
                        SmallActionPill(
                            text = "${cp.label} (${cp.createdAt.take(10)})",
                            containerColor = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            onClick = { selectedCheckpointId = cp.id }
                        )
                    }
                }

                Text(
                    text = "Changes Since \"${diffSummary.checkpointLabel}\":",
                    style = MaterialTheme.typography.labelMedium,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                diffSummary.narrativeLines.forEach { line ->
                    Text(
                        text = "• $line",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallActionPill(
                        text = "Restore Checkpoint",
                        icon = Icons.Rounded.Restore,
                        onClick = {
                            runCatching {
                                val parsed = FieldhouseSeedAndCodec.decodeFromJson(activeCheckpoint.snapshotJson)
                                val restored = parsed.copy(
                                    platformV400 = parsed.platformV400.copy(
                                        checkpoints = v400.checkpoints,
                                        vaultPinHash = v400.vaultPinHash,
                                        vaultPasskeyCredentialId = v400.vaultPasskeyCredentialId
                                    )
                                )
                                onRestoreCheckpoint(restored, activeCheckpoint.label)
                            }.onFailure {
                                onToast("Could not decode checkpoint snapshot")
                            }
                        }
                    )
                    SmallActionPill(
                        text = "Delete",
                        onClick = {
                            val remaining = v400.checkpoints.filterNot { it.id == activeCheckpoint.id }
                            onUpdateV400(v400.copy(checkpoints = remaining))
                            selectedCheckpointId = remaining.firstOrNull()?.id.orEmpty()
                        }
                    )
                }
            }
        }
    }
}

// ============================================================================
// 3. INTERACTIVE SCOUTING AMERICA "UNIT SERVICE PLAN" (USP) CO-BUILDER
// ============================================================================

@Composable
fun UnitServicePlanBuilderBentoCard(
    state: FieldhouseState,
    selectedUnitId: String,
    onSelectUnitId: (String) -> Unit,
    onUpdateState: (FieldhouseState) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val v400 = state.platformV400
    val activeUnit = state.units.firstOrNull { it.id == selectedUnitId } ?: state.units.first()
    val unitGoals = v400.unitServicePlanGoals.filter { it.unitId == activeUnit.id }

    var addingCustom by remember { mutableStateOf(false) }
    var customTitle by remember { mutableStateOf("") }
    var customOwner by remember { mutableStateOf("Key 3 Leadership Team") }
    var customDate by remember { mutableStateOf("2027-03-15") }
    var customSupport by remember { mutableStateOf("") }

    fun syncGoals(nextGoals: List<UnitServicePlanGoalKt>) {
        val countForUnit = nextGoals.count { it.unitId == activeUnit.id }.coerceIn(0, 4)
        val nextRecMap = state.commissionerRecognition.unitServicePlanCheckins.toMutableMap().apply {
            put(activeUnit.id, maxOf(get(activeUnit.id) ?: 0, countForUnit))
        }
        onUpdateState(
            state.copy(
                platformV400 = v400.copy(unitServicePlanGoals = nextGoals),
                commissionerRecognition = state.commissionerRecognition.copy(
                    unitServicePlanCheckins = nextRecMap
                )
            )
        )
    }

    val templates = FieldhouseV400PlatformLogic.USP_COACHING_TEMPLATES.filter {
        it.forType == "Both" || it.forType == activeUnit.unitType
    }

    BentoCard {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "COMMISSIONER AWARD OF EXCELLENCE • USP CO-BUILDER",
                style = MaterialTheme.typography.labelSmall,
                color = Gold400,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                "Unit Service Plan & Detailed Assessment",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
        }

        // 6-Unit Selector Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            state.units.forEach { u ->
                val cnt = v400.unitServicePlanGoals.count { it.unitId == u.id }
                val selected = u.id == activeUnit.id
                SmallActionPill(
                    text = "${u.name} ($cnt)",
                    containerColor = if (selected) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (selected) Pine950 else MaterialTheme.colorScheme.onSurface,
                    onClick = { onSelectUnitId(u.id) }
                )
            }
        }

        // Export Buttons (my.scouting Detailed Assessment vs Key-3 Snapshot)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SmallActionPill(
                text = "Copy my.scouting USP",
                icon = Icons.Rounded.ContentCopy,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                onClick = {
                    val txt = FieldhouseV400PlatformLogic.formatUnitServicePlanForMyScouting(
                        unit = activeUnit,
                        goals = v400.unitServicePlanGoals,
                        state = state
                    )
                    v400Copy(context, "${activeUnit.name} Detailed Assessment", txt)
                    onToast("Copied ${activeUnit.name} Detailed Assessment & USP")
                }
            )
            SmallActionPill(
                text = "Copy Key-3 Goal Sheet",
                icon = Icons.Rounded.Share,
                onClick = {
                    val txt = FieldhouseV400PlatformLogic.formatKey3UnitGoalSheet(
                        unit = activeUnit,
                        goals = v400.unitServicePlanGoals,
                        state = state
                    )
                    v400Copy(context, "${activeUnit.name} Key-3 Goals", txt)
                    onToast("Copied confidentiality-safe Key-3 Goal Snapshot")
                }
            )
            SmallActionPill(
                text = if (addingCustom) "Cancel" else "+ Custom Goal",
                onClick = { addingCustom = !addingCustom }
            )
        }

        // 1-Tap Scouting America Coaching Templates
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            templates.forEach { tpl ->
                SmallActionPill(
                    text = "+ ${tpl.title.take(36)}",
                    onClick = {
                        val goal = FieldhouseV400PlatformLogic.createUspGoalFromTemplate(
                            unit = activeUnit,
                            preset = tpl,
                            targetDateIso = customDate
                        )
                        syncGoals(listOf(goal) + v400.unitServicePlanGoals)
                        onToast("Added USP goal for ${activeUnit.name}")
                    }
                )
            }
        }

        if (addingCustom) {
            TonalListTile {
                ModernTextField(
                    value = customTitle,
                    onValueChange = { customTitle = it },
                    label = "Collaborative Unit-Owned Goal (${activeUnit.name})",
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModernTextField(
                        value = customOwner,
                        onValueChange = { customOwner = it },
                        label = "Key-3 Owner Role",
                        modifier = Modifier.weight(1f)
                    )
                    ModernTextField(
                        value = customDate,
                        onValueChange = { customDate = it },
                        label = "Target Date",
                        modifier = Modifier.weight(1f)
                    )
                }
                ModernTextField(
                    value = customSupport,
                    onValueChange = { customSupport = it },
                    label = "Commissioner Support Step (Shared with Key 3)",
                    modifier = Modifier.fillMaxWidth()
                )
                SmallActionPill(
                    text = "Save Goal",
                    containerColor = Gold400,
                    contentColor = Pine950,
                    onClick = {
                        if (customTitle.isNotBlank()) {
                            val created = UnitServicePlanGoalKt(
                                id = "usp-${activeUnit.id}-${System.currentTimeMillis()}",
                                unitId = activeUnit.id,
                                title = customTitle.trim(),
                                targetDate = customDate.trim().ifBlank { "2027-03-15" },
                                unitOwnerRole = customOwner.trim().ifBlank { "Key 3 Leadership Team" },
                                collaborativeSupportNote = customSupport.trim().ifBlank {
                                    "Collaborative check-in aligned with unit-chosen priorities."
                                },
                                milestones = listOf(
                                    UnitServicePlanMilestoneKt("ms-1", "Confirm target plan with Key 3", false),
                                    UnitServicePlanMilestoneKt("ms-2", "Mid-point coaching check-in", false),
                                    UnitServicePlanMilestoneKt("ms-3", "Celebrate milestone completion", false)
                                ),
                                updatedAt = Instant.now().toString()
                            )
                            syncGoals(listOf(created) + v400.unitServicePlanGoals)
                            customTitle = ""
                            customSupport = ""
                            addingCustom = false
                            onToast("Saved USP goal for ${activeUnit.name}")
                        }
                    }
                )
            }
        }

        if (unitGoals.isEmpty()) {
            Text(
                text = "No USP goals added for ${activeUnit.name} yet — tap a template above during your next Key-3 check-in.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            unitGoals.forEach { goal ->
                TonalListTile {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${goal.category} · ${goal.unitOwnerRole} · ${goal.targetDate}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Gold400,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = goal.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        SmallActionPill(
                            text = goal.status,
                            containerColor = Color(0xFF14532D),
                            contentColor = Color(0xFF86EFAC),
                            onClick = {
                                val nextStatus = FieldhouseV400PlatformLogic.cycleUspGoalStatus(goal.status)
                                syncGoals(
                                    v400.unitServicePlanGoals.map {
                                        if (it.id == goal.id) it.copy(status = nextStatus, updatedAt = Instant.now().toString())
                                        else it
                                    }
                                )
                            }
                        )
                    }

                    if (goal.collaborativeSupportNote.isNotBlank()) {
                        Text(
                            text = goal.collaborativeSupportNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    goal.milestones.forEach { ms ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    syncGoals(
                                        v400.unitServicePlanGoals.map { g ->
                                            if (g.id != goal.id) g
                                            else g.copy(
                                                updatedAt = Instant.now().toString(),
                                                milestones = g.milestones.map { m ->
                                                    if (m.id == ms.id) m.copy(done = !m.done) else m
                                                }
                                            )
                                        }
                                    )
                                },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Checkbox(checked = ms.done, onCheckedChange = null)
                            Text(
                                text = ms.label,
                                style = MaterialTheme.typography.bodySmall,
                                textDecoration = if (ms.done) TextDecoration.LineThrough else TextDecoration.None
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        SmallActionPill(
                            text = "Remove",
                            onClick = {
                                syncGoals(v400.unitServicePlanGoals.filterNot { it.id == goal.id })
                            }
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// 4. KLONDIKE & FIRST-AID MEET "MAYOR HQ RACE CONTROL" + AWARD CERTIFICATES
// ============================================================================

@Composable
fun MayorHqRaceControlBentoCard(
    state: FieldhouseState,
    onUpdateV400: (PlatformV400StateKt) -> Unit,
    onOpenQrScanner: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val v400 = state.platformV400
    val standings = remember(state.stationJudge) {
        FieldhouseV400PlatformLogic.computeMayorHqRaceStandings(state)
    }
    val stationCodes = remember(state.flagshipV390.hmsrStationPins) {
        state.flagshipV390.hmsrStationPins.map { it.code }
    }
    var eventTitle by remember {
        mutableStateOf("2027 Frontier District Klondike Derby — HMSR")
    }
    var newPatrolDraft by remember { mutableStateOf("") }

    val trackedPatrols = remember(standings, v400.patrolTrailAccountability) {
        val map = LinkedHashMap<String, PatrolTrailCheckInKt>()
        v400.patrolTrailAccountability.forEach { map[it.patrolName.lowercase()] = it }
        standings.forEach { s ->
            val key = s.unitAndPatrolName.lowercase()
            if (!map.containsKey(key)) {
                map[key] = PatrolTrailCheckInKt(s.unitAndPatrolName, emptyList(), "--:--")
            }
        }
        map.values.toList()
    }

    fun togglePatrolStation(patrolName: String, code: String) {
        val hhmm = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
        val exists = v400.patrolTrailAccountability.any {
            it.patrolName.equals(patrolName, ignoreCase = true)
        }
        val nextList = if (exists) {
            v400.patrolTrailAccountability.map { pt ->
                if (!pt.patrolName.equals(patrolName, ignoreCase = true)) pt
                else {
                    val has = pt.clearedStationCodes.contains(code)
                    pt.copy(
                        clearedStationCodes = if (has) pt.clearedStationCodes - code else pt.clearedStationCodes + code,
                        lastSeenHHMM = hhmm
                    )
                }
            }
        } else {
            v400.patrolTrailAccountability + PatrolTrailCheckInKt(
                patrolName = patrolName,
                clearedStationCodes = listOf(code),
                lastSeenHHMM = hhmm
            )
        }
        onUpdateV400(v400.copy(patrolTrailAccountability = nextList))
    }

    BentoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "MAYOR HQ RACE CONTROL & CERTIFICATES",
                    style = MaterialTheme.typography.labelSmall,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "District Leaderboard & Sled Trail Accountability",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            SmallActionPill(
                text = "Scan Mayor QR",
                icon = Icons.Rounded.QrCodeScanner,
                containerColor = Gold400,
                contentColor = Pine950,
                onClick = onOpenQrScanner
            )
        }

        ModernTextField(
            value = eventTitle,
            onValueChange = { eventTitle = it },
            label = "Certificate Event Title",
            modifier = Modifier.fillMaxWidth()
        )

        // Official Leaderboard + 1-Tap HTML Award Certificates
        TonalListTile {
            Text(
                text = "Official Standings (${standings.size} Patrols · Tie-Break: Total → Spirit → Patrol Method)",
                style = MaterialTheme.typography.labelMedium,
                color = Gold400,
                fontWeight = FontWeight.ExtraBold
            )
            if (standings.isEmpty()) {
                Text(
                    text = "Scan Station Mayor QR codes or score patrols in Judge tab to populate district standings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                standings.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "#${row.rank} ${row.unitAndPatrolName} · ${row.ribbonTitle}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "${row.totalPoints} pts (${row.stationsCompleted} stn · Spirit ${row.spiritPoints} · ${row.tieBreakReason})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SmallActionPill(
                            text = "Award .HTML",
                            icon = Icons.Rounded.EmojiEvents,
                            containerColor = Gold400,
                            contentColor = Pine950,
                            onClick = {
                                val cert = FieldhouseV400PlatformLogic.buildPatrolAwardCertificateHtml(
                                    eventName = eventTitle,
                                    standing = row,
                                    state = state
                                )
                                v400ShareHtmlFile(context, cert, onToast)
                            }
                        )
                    }
                }
            }
        }

        // Patrol Sled Trail Accountability Matrix
        TonalListTile {
            Text(
                text = "HMSR Sled Trail Check-In Matrix (Zero Youth PII)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.ExtraBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ModernTextField(
                    value = newPatrolDraft,
                    onValueChange = { newPatrolDraft = it },
                    label = "Add Unit + Patrol (e.g. Troop 358 Wolf)",
                    modifier = Modifier.weight(1f)
                )
                SmallActionPill(
                    text = "+ Sled",
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    onClick = {
                        val cleaned = newPatrolDraft.trim()
                        if (cleaned.isNotBlank()) {
                            val hhmm = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
                            onUpdateV400(
                                v400.copy(
                                    patrolTrailAccountability = v400.patrolTrailAccountability +
                                        PatrolTrailCheckInKt(cleaned, emptyList(), hhmm)
                                )
                            )
                            newPatrolDraft = ""
                            onToast("Tracking $cleaned on HMSR trail")
                        }
                    }
                )
            }

            trackedPatrols.forEach { pt ->
                val allDone = stationCodes.isNotEmpty() &&
                    stationCodes.all { pt.clearedStationCodes.contains(it) }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${pt.patrolName} (${pt.clearedStationCodes.size}/${stationCodes.size} · ${pt.lastSeenHHMM})",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (allDone) {
                            StatusCapsule(
                                text = "FINISHER ✓",
                                containerColor = Color(0xFF14532D),
                                contentColor = Color(0xFF86EFAC)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        stationCodes.forEach { code ->
                            val cleared = pt.clearedStationCodes.contains(code)
                            SmallActionPill(
                                text = if (cleared) "✓ $code" else code,
                                containerColor = if (cleared) Color(0xFF14532D) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = if (cleared) Color(0xFF86EFAC) else MaterialTheme.colorScheme.onSurface,
                                onClick = { togglePatrolStation(pt.patrolName, code) }
                            )
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 5. TROOP 377 END-TO-END "OUTING LIFECYCLE AUTOPILOT"
// ============================================================================

@Composable
fun Troop377OutingAutopilotBentoCard(
    state: FieldhouseState,
    onUpdateQuartermaster: (QuartermasterDutyState) -> Unit,
    onToast: (String) -> Unit
) {
    val lifecycle = remember(state) {
        FieldhouseV400PlatformLogic.evaluateTroop377OutingLifecycle(state)
    }

    val badgeColors = when {
        lifecycle.readinessPct >= 85 -> Color(0xFF14532D) to Color(0xFF86EFAC)
        lifecycle.readinessPct >= 60 -> Color(0xFF78350F) to Color(0xFFFDE68A)
        else -> Color(0xFF7F1D1D) to Color(0xFFFECACA)
    }

    BentoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "TROOP 377 OUTING LIFECYCLE AUTOPILOT",
                    style = MaterialTheme.typography.labelSmall,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "${state.outingCalculator.outingName} — ${lifecycle.readinessPct}%",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            StatusCapsule(
                text = lifecycle.verdictLabel,
                containerColor = badgeColors.first,
                contentColor = badgeColors.second
            )
        }

        LinearProgressIndicator(
            progress = { lifecycle.readinessPct / 100f },
            color = if (lifecycle.readinessPct >= 85) Color(0xFF34D399) else Gold400,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier
                .fillMaxWidth()
                .height(9.dp)
                .clip(CircleShape)
        )

        // Post-Outing Gear Repair / Wet Tent Carry-Forward Alert
        if (lifecycle.carryForwardRepairs.isNotEmpty()) {
            TonalListTile(containerColor = Color(0xFF3B240C)) {
                Text(
                    text = "⚠ Post-Outing Gear Carry-Forward (${lifecycle.carryForwardRepairs.size} Needs Repair / Wet)",
                    style = MaterialTheme.typography.labelMedium,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                lifecycle.carryForwardRepairs.forEach { gear ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = gear.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        SmallActionPill(
                            text = "Mark Packed Ready",
                            containerColor = Gold400,
                            contentColor = Pine950,
                            onClick = {
                                val nextItems = state.quartermasterDuty.gearItems.map {
                                    if (it.id == gear.id) it.copy(status = "Packed Ready") else it
                                }
                                onUpdateQuartermaster(state.quartermasterDuty.copy(gearItems = nextItems))
                                onToast("Resolved & packed: ${gear.label}")
                            }
                        )
                    }
                }
            }
        }

        // 6 Readiness Gates
        TonalListTile {
            lifecycle.gates.forEach { gate ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${if (gate.passed) "✓" else "○"} ${gate.label}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (gate.passed) Color(0xFF86EFAC) else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = gate.detail,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${gate.earnedPct}/${gate.weightPct}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = Gold400,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

// ============================================================================
// 6. INTERACTIVE 2027 GTSS & ADVANCEMENT "FIELD REFEREE" CALCULATORS
// ============================================================================

@Composable
fun Policy2027FieldRefereeBentoSuite(
    onToast: (String) -> Unit
) {
    val context = LocalContext.current

    // Calculator A: 2-Year Age-Gap Youth Tenting & Buddy/Truddy Matrix
    var m10 by remember { mutableIntStateOf(2) }
    var m12 by remember { mutableIntStateOf(4) }
    var m14 by remember { mutableIntStateOf(3) }
    var m16 by remember { mutableIntStateOf(1) }
    var f10 by remember { mutableIntStateOf(0) }
    var f12 by remember { mutableIntStateOf(2) }
    var f14 by remember { mutableIntStateOf(0) }
    var f16 by remember { mutableIntStateOf(0) }
    var adults by remember { mutableIntStateOf(3) }

    val tentVerdict = remember(m10, m12, m14, m16, f10, f12, f14, f16, adults) {
        FieldhouseV400PlatformLogic.evaluateYouthTentingAndBuddyMatrix(
            FieldhouseV400PlatformLogic.TentingAndBuddyMatrixInputKt(
                maleAge10to11 = m10,
                maleAge12to13 = m12,
                maleAge14to15 = m14,
                maleAge16to17 = m16,
                femaleAge10to11 = f10,
                femaleAge12to13 = f12,
                femaleAge14to15 = f14,
                femaleAge16to17 = f16,
                adultLeadersAndParents = adults,
                tentCapacityPerYouthTent = 2
            )
        )
    }

    // Calculator B: Jan 1, 2027 GTA 7.0.4.3 / 4.0.0.1 Grandfathering Referee
    var itemType by remember { mutableStateOf("Rank Advancement") }
    var startedBefore2027 by remember { mutableStateOf(true) }
    var nextRankTransition by remember { mutableStateOf(false) }
    var activeRegistration by remember { mutableStateOf(true) }

    val gtaVerdict = remember(itemType, startedBefore2027, nextRankTransition, activeRegistration) {
        FieldhouseV400PlatformLogic.evaluateGta2027GrandfatheringReferee(
            FieldhouseV400PlatformLogic.Gta2027RefereeInputKt(
                itemType = itemType,
                workStartedBeforeJan1_2027 = startedBefore2027,
                transitioningToNextRank = nextRankTransition,
                registrationCurrentlyActiveUnexpired = activeRegistration
            )
        )
    }

    BentoCard {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "V4.0 INTERACTIVE 2027 FIELD REFEREE",
                style = MaterialTheme.typography.labelSmall,
                color = Gold400,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                "2-Year Tenting/Truddy Matrix & GTA 7.0.4.3 Referee",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
        }

        // Calculator A
        TonalListTile {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Scouts BSA 2-Year Tenting & Truddy Matrix",
                    style = MaterialTheme.typography.labelLarge,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f)
                )
                SmallActionPill(
                    text = "Copy Verdict",
                    icon = Icons.Rounded.ContentCopy,
                    containerColor = Gold400,
                    contentColor = Pine950,
                    onClick = {
                        v400Copy(context, "2027 Tenting Verdict", tentVerdict.citedCardText)
                        onToast("Copied cited 2027 Tenting & Buddy verdict")
                    }
                )
            }

            V400StepperRow("Male Youth (10–11)", m10) { m10 = maxOf(0, m10 + it) }
            V400StepperRow("Male Youth (12–13)", m12) { m12 = maxOf(0, m12 + it) }
            V400StepperRow("Male Youth (14–15)", m14) { m14 = maxOf(0, m14 + it) }
            V400StepperRow("Male Youth (16–17)", m16) { m16 = maxOf(0, m16 + it) }
            V400StepperRow("Female Youth (10–11)", f10) { f10 = maxOf(0, f10 + it) }
            V400StepperRow("Female Youth (12–13)", f12) { f12 = maxOf(0, f12 + it) }
            V400StepperRow("Female Youth (14–15)", f14) { f14 = maxOf(0, f14 + it) }
            V400StepperRow("Female Youth (16–17)", f16) { f16 = maxOf(0, f16 + it) }
            V400StepperRow("Adults (21+ Leaders & Parents)", adults) { adults = maxOf(0, adults + it) }

            Text(
                text = tentVerdict.headline,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (tentVerdict.compliant) Color(0xFF86EFAC) else Gold400
            )
            tentVerdict.guidanceLines.forEach { line ->
                Text(
                    text = "• $line",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Calculator B
        TonalListTile {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Jan 1, 2027 GTA Grandfathering & Grace Referee",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f)
                )
                SmallActionPill(
                    text = "Copy Ruling",
                    icon = Icons.Rounded.ContentCopy,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    onClick = {
                        v400Copy(context, "GTA 2027 Ruling", gtaVerdict.citedReplyText)
                        onToast("Copied cited GTA 2027 ruling")
                    }
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Rank Advancement", "Merit Badge").forEach { kind ->
                    val active = itemType == kind
                    SmallActionPill(
                        text = kind,
                        containerColor = if (active) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (active) Pine950 else MaterialTheme.colorScheme.onSurface,
                        onClick = { itemType = kind }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { startedBefore2027 = !startedBefore2027 },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = startedBefore2027, onCheckedChange = { startedBefore2027 = it })
                Text("Started requirement work BEFORE Jan 1, 2027", style = MaterialTheme.typography.bodySmall)
            }

            if (itemType == "Rank Advancement") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { nextRankTransition = !nextRankTransition },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = nextRankTransition, onCheckedChange = { nextRankTransition = it })
                    Text("Finished prior rank & starting NEXT rank in 2027", style = MaterialTheme.typography.bodySmall)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { activeRegistration = !activeRegistration },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = activeRegistration, onCheckedChange = { activeRegistration = it })
                Text("Active paid registration on my.scouting (Zero-Grace 2027)", style = MaterialTheme.typography.bodySmall)
            }

            StatusCapsule(
                text = gtaVerdict.badgeLabel,
                containerColor = when (gtaVerdict.status) {
                    "blocked-unregistered" -> Color(0xFF7F1D1D)
                    "grandfathered-2026" -> Color(0xFF14532D)
                    else -> Color(0xFF78350F)
                },
                contentColor = Color.White
            )
            Text(
                text = gtaVerdict.headline,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = gtaVerdict.explanation,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
