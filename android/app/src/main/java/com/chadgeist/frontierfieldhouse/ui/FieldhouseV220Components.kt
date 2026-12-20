package com.chadgeist.frontierfieldhouse.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.chadgeist.frontierfieldhouse.R
import com.chadgeist.frontierfieldhouse.model.*
import com.chadgeist.frontierfieldhouse.ui.components.*
import com.chadgeist.frontierfieldhouse.ui.theme.Gold400
import com.chadgeist.frontierfieldhouse.ui.theme.Pine950
import com.chadgeist.frontierfieldhouse.util.FieldhouseCoachingAndReport
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private fun v220Copy(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun v220ShareText(context: Context, subject: String, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(send, subject))
}

// ============================================================================
// 1. LIVE KLONDIKE DERBY & FIRST AID MEET STATION JUDGE & STOPWATCH
// ============================================================================
@Composable
fun StationJudgeBentoCard(
    stationJudge: StationJudgeState,
    onUpdateStationJudge: (StationJudgeState) -> Unit,
    onOpenQrSheet: (AndroidQrSheetPayload) -> Unit,
    onOpenQrScanner: (() -> Unit)? = null,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val tap = rememberHapticTap()
    var remainingSec by remember(stationJudge.timerMinutesDefault) {
        mutableIntStateOf(stationJudge.timerMinutesDefault * 60)
    }
    var timerRunning by remember { mutableStateOf(false) }

    var patrolNameDraft by remember { mutableStateOf("") }
    var pmScore by remember { mutableIntStateOf(23) }
    var techScore by remember { mutableIntStateOf(22) }
    var spiritScore by remember { mutableIntStateOf(24) }
    var gearScore by remember { mutableIntStateOf(23) }
    var noteDraft by remember { mutableStateOf("") }

    LaunchedEffect(timerRunning) {
        while (timerRunning && remainingSec > 0) {
            delay(1000L)
            remainingSec = (remainingSec - 1).coerceAtLeast(0)
            if (remainingSec == 120 || remainingSec == 0) {
                tap()
            }
            if (remainingSec == 0) {
                timerRunning = false
            }
        }
    }

    val mm = "%02d".format(remainingSec / 60)
    val ss = "%02d".format(remainingSec % 60)
    val ranked = remember(stationJudge.entries) {
        stationJudge.entries.sortedByDescending { it.totalScore }
    }
    val overallStandings = remember(stationJudge) {
        com.chadgeist.frontierfieldhouse.data.FieldhouseSeedAndCodec
            .computeOverallDistrictStandings(stationJudge)
    }

    fun buildLeaderboardText(): String = buildString {
        appendLine("FRONTIER STATION JUDGE LEADERBOARD — ${stationJudge.activeStationName}")
        appendLine("----------------------------------------------------------")
        ranked.forEachIndexed { idx, e ->
            appendLine(
                "#${idx + 1} ${e.unitAndPatrolName}: ${e.totalScore}/100 " +
                    "(Patrol Method ${e.patrolMethodScore} | Tech ${e.technicalSkillScore} | Spirit ${e.scoutSpiritScore} | Safety/Gear ${e.safetyGearScore})"
            )
            if (e.judgeNote.isNotBlank()) appendLine("   Note: ${e.judgeNote}")
        }
    }

    fun buildCsvText(): String = buildString {
        appendLine("Rank,UnitAndPatrol,Total100,PatrolMethod25,Technical25,ScoutSpirit25,SafetyGear25,JudgeNote")
        ranked.forEachIndexed { idx, e ->
            val safeName = e.unitAndPatrolName.replace("\"", "'")
            val safeNote = e.judgeNote.replace("\"", "'")
            appendLine("${idx + 1},\"$safeName\",${e.totalScore},${e.patrolMethodScore},${e.technicalSkillScore},${e.scoutSpiritScore},${e.safetyGearScore},\"$safeNote\"")
        }
    }

    fun openStationQr() {
        val txt = buildLeaderboardText()
        val structured = com.chadgeist.frontierfieldhouse.data.FieldhouseSeedAndCodec
            .encodeStationQrPayload(stationJudge.activeStationName, ranked)
        onOpenQrSheet(
            AndroidQrSheetPayload(
                isReport = false,
                title = stationJudge.activeStationName,
                subtitle = "${ranked.size} Patrols Scored • Ready for Mayor QR Scan",
                qrText = structured,
                fullText = "$txt\n\nQR Sync Payload:\n$structured"
            )
        )
    }

    BentoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Station Judge & Stopwatch",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (onOpenQrScanner != null) {
                    SmallActionPill(
                        text = "Scan QR",
                        icon = Icons.Rounded.QrCodeScanner,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        onClick = onOpenQrScanner
                    )
                } else {
                    SmallActionPill(
                        text = "Station QR",
                        icon = Icons.Rounded.QrCode2,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        onClick = ::openStationQr
                    )
                }
                ActionOverflowMenuButton(
                    options = buildList {
                        add(OverflowMenuOption("Show Station QR & Print Sheet", Icons.Rounded.QrCode2) { openStationQr() })
                        add(OverflowMenuOption("Copy CSV Scorecard", Icons.Rounded.ContentCopy) {
                            v220Copy(context, "Station Scores CSV", buildCsvText())
                            onToast("Copied Station CSV")
                        })
                        if (stationJudge.multiStationScores.isNotEmpty()) {
                            add(
                                OverflowMenuOption(
                                    "Clear ${stationJudge.multiStationScores.size} Scanned Station(s)",
                                    Icons.Rounded.DeleteOutline,
                                    isDestructive = true
                                ) {
                                    onUpdateStationJudge(stationJudge.copy(multiStationScores = emptyMap()))
                                }
                            )
                        }
                    }
                )
            }
        }

        if (stationJudge.multiStationScores.isNotEmpty()) {
            ExpressiveHeroCard {
                Text(
                    "DISTRICT OVERALL STANDINGS (${stationJudge.multiStationScores.size + 1} STATIONS)",
                    style = MaterialTheme.typography.labelSmall,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                overallStandings.take(5).forEachIndexed { idx, row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "#${idx + 1} ${row.unitAndPatrolName} (${row.stationsCompleted} stn)",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${row.totalPoints} pts",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = Gold400,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        ModernTextField(
            value = stationJudge.activeStationName,
            onValueChange = { onUpdateStationJudge(stationJudge.copy(activeStationName = it)) },
            label = "Active Station Name",
            modifier = Modifier.fillMaxWidth()
        )

        SledInspectionAndDispatchCard(
            stationJudge = stationJudge,
            onUpdateStationJudge = onUpdateStationJudge,
            onStartClockForPatrol = { patrolName ->
                patrolNameDraft = patrolName
                remainingSec = stationJudge.timerMinutesDefault * 60
                timerRunning = true
            },
            onApplyGearScore = { sled25 ->
                gearScore = sled25
            },
            onToast = onToast
        )

        // Problem Stopwatch Strip
        TonalListTile(
            containerColor = when {
                remainingSec == 0 -> Color(0xFF450A0A)
                remainingSec <= 120 -> Color(0xFF78350F)
                else -> MaterialTheme.colorScheme.surfaceContainerHigh
            }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (remainingSec <= 120 && remainingSec > 0) "2-MIN WARNING!" else "PROBLEM CLOCK",
                        style = MaterialTheme.typography.labelSmall,
                        color = Gold400,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "$mm:$ss",
                        fontSize = 30.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallActionPill(
                        text = if (timerRunning) "Pause" else "Start",
                        icon = if (timerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        onClick = {
                            if (remainingSec == 0) remainingSec = stationJudge.timerMinutesDefault * 60
                            timerRunning = !timerRunning
                        }
                    )
                    SmallActionPill(
                        text = "Reset",
                        onClick = {
                            timerRunning = false
                            remainingSec = stationJudge.timerMinutesDefault * 60
                        }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(10, 12, 15, 20).forEach { mins ->
                    SmallActionPill(
                        text = "${mins}m",
                        containerColor = if (stationJudge.timerMinutesDefault == mins) Gold400 else MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = if (stationJudge.timerMinutesDefault == mins) Pine950 else MaterialTheme.colorScheme.onSurface,
                        onClick = {
                            timerRunning = false
                            remainingSec = mins * 60
                            onUpdateStationJudge(stationJudge.copy(timerMinutesDefault = mins))
                        }
                    )
                }
            }
        }

        // Patrol 100-Pt Rubric Scoring Pad (Strictly Unit # & Patrol Name only)
        TonalListTile {
            Text(
                "Score Patrol (Unit # & Patrol Name Only — No Youth Names)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            ModernTextField(
                value = patrolNameDraft,
                onValueChange = { patrolNameDraft = it },
                label = "e.g., Troop 358 • Eagle Patrol",
                modifier = Modifier.fillMaxWidth()
            )

            listOf(
                Triple("Patrol Method & Leadership (0–25)", pmScore) { v: Int -> pmScore = v },
                Triple("Technical First Aid / Campcraft (0–25)", techScore) { v: Int -> techScore = v },
                Triple("Scout Spirit & Teamwork (0–25)", spiritScore) { v: Int -> spiritScore = v },
                Triple("Safety & Sled / Kit Gear (0–25)", gearScore) { v: Int -> gearScore = v }
            ).forEach { (label, value, setter) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SmallActionPill(text = "−", onClick = { setter((value - 1).coerceIn(0, 25)) })
                        Text(
                            "$value",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        SmallActionPill(text = "+", onClick = { setter((value + 1).coerceIn(0, 25)) })
                    }
                }
            }

            ModernTextField(
                value = noteDraft,
                onValueChange = { noteDraft = it },
                label = "Constructive Judge Praise / Note",
                modifier = Modifier.fillMaxWidth()
            )

            val previewTotal = pmScore + techScore + spiritScore + gearScore
            ExpressivePrimaryButton(
                text = "+ Record Patrol Score ($previewTotal/100)",
                onClick = {
                    val clean = patrolNameDraft.trim()
                    if (clean.isBlank()) {
                        onToast("Enter Unit # & Patrol Name first")
                    } else {
                        val entry = StationJudgeEntry(
                            id = "st-${System.currentTimeMillis()}",
                            unitAndPatrolName = clean,
                            patrolMethodScore = pmScore,
                            technicalSkillScore = techScore,
                            scoutSpiritScore = spiritScore,
                            safetyGearScore = gearScore,
                            judgeNote = noteDraft.trim()
                        )
                        val updatedExpected = stationJudge.expectedPatrols.map {
                            if (it.unitAndPatrolName.equals(clean, ignoreCase = true)) it.copy(status = "Scored") else it
                        }
                        onUpdateStationJudge(
                            stationJudge.copy(
                                entries = listOf(entry) + stationJudge.entries,
                                expectedPatrols = updatedExpected
                            )
                        )
                        patrolNameDraft = ""
                        noteDraft = ""
                        onToast("Logged $clean ($previewTotal/100)")
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Ranked Leaderboard
        ranked.forEachIndexed { idx, entry ->
            TonalListTile {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "#${idx + 1} ${entry.unitAndPatrolName}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f)
                    )
                    StatusCapsule(
                        text = "${entry.totalScore} / 100",
                        containerColor = if (idx == 0) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (idx == 0) Pine950 else MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    "Patrol ${entry.patrolMethodScore} · Tech ${entry.technicalSkillScore} · Spirit ${entry.scoutSpiritScore} · Gear ${entry.safetyGearScore}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (entry.judgeNote.isNotBlank()) {
                    Text(entry.judgeNote, style = MaterialTheme.typography.bodySmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallActionPill(
                        text = "Remove",
                        onClick = {
                            onUpdateStationJudge(
                                stationJudge.copy(entries = stationJudge.entries.filterNot { it.id == entry.id })
                            )
                        }
                    )
                }
            }
        }
    }
}

// ============================================================================
// 2. SAFE PRE-FLIGHT + 30-MIN GTSS LIGHTNING CLOCK + CAMPING/SERVICE LOG
// ============================================================================
@Composable
fun FieldSafetyAndLightningBentoCard(
    safety: FieldSafetyState,
    onUpdateSafety: (FieldSafetyState) -> Unit,
    onOpenRedLantern: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val thirtyMinMs = 30L * 60L * 1000L
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(safety.lastThunderEpochMs) {
        while (safety.lastThunderEpochMs != null) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val remainingMs = safety.lastThunderEpochMs?.let { (thirtyMinMs - (nowMs - it)).coerceAtLeast(0L) } ?: 0L
    val shelterActive = safety.lastThunderEpochMs != null && remainingMs > 0L
    val remMin = "%02d".format(remainingMs / 60000L)
    val remSec = "%02d".format((remainingMs % 60000L) / 1000L)
    val allClearLabel = remember(safety.lastThunderEpochMs) {
        safety.lastThunderEpochMs?.let {
            Instant.ofEpochMilli(it + thirtyMinMs)
                .atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("h:mm a"))
        }
    }

    var editingEmergency by remember { mutableStateOf(false) }

    BentoCard {
        PhotographicCardBanner(
            photoResId = R.drawable.photo_compass_topo,
            badge = if (shelterActive) "⚡ SHELTER HOLD ACTIVE" else "SAFE & WEATHER COMMAND",
            title = "Weather & Trail Safety",
            subtitle = "${safety.annualCampoutNights} camp nights · ${safety.annualServiceHours}h Good Turn",
            trailing = {
                SmallActionPill(
                    text = "Red Lantern",
                    icon = Icons.Rounded.WbTwilight,
                    containerColor = Color(0xCC450A0A),
                    contentColor = Color(0xFFFCA5A5),
                    onClick = onOpenRedLantern
                )
            }
        )

        // 30-Minute GTSS Lightning / Thunder Reset Clock
        TonalListTile(
            containerColor = if (shelterActive) Color(0xFF78350F) else MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (shelterActive) "⚡ SHELTER HOLD" else "30-MIN THUNDER CLOCK",
                        style = MaterialTheme.typography.labelSmall,
                        color = Gold400,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        if (safety.lastThunderEpochMs == null) "30:00 Ready"
                        else if (shelterActive) "$remMin:$remSec · Clear $allClearLabel"
                        else "All-Clear ($allClearLabel)",
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (safety.lastThunderEpochMs != null) {
                        SmallActionPill(
                            text = "Clear",
                            onClick = { onUpdateSafety(safety.copy(lastThunderEpochMs = null)) }
                        )
                    }
                    SmallActionPill(
                        text = "⚡ Reset 30:00",
                        containerColor = Gold400,
                        contentColor = Pine950,
                        onClick = {
                            val now = System.currentTimeMillis()
                            nowMs = now
                            onUpdateSafety(safety.copy(lastThunderEpochMs = now))
                            onToast("Reset GTSS 30-minute lightning hold timer!")
                        }
                    )
                }
            }
        }

        // Visual 2x2 SAFE Tile Grid (Replaces verbose medical-assistant checkbox list)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "S · A · F · E PRE-FLIGHT",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.ExtraBold
                )
                SmallActionPill(
                    text = if (safety.hazardousWeatherCurrent) "✓ Weather SCO_800" else "SCO_800 Check",
                    containerColor = if (safety.hazardousWeatherCurrent) Color(0xFF14532D) else MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (safety.hazardousWeatherCurrent) Color(0xFF86EFAC) else MaterialTheme.colorScheme.onSurface,
                    onClick = { onUpdateSafety(safety.copy(hazardousWeatherCurrent = !safety.hazardousWeatherCurrent)) }
                )
            }

            val safeTiles = listOf(
                Triple("S · Supervision", "Two-Deep 21+", safety.safeSupervision) to {
                    onUpdateSafety(safety.copy(safeSupervision = !safety.safeSupervision))
                },
                Triple("A · Assessment", "GTSS & Trail", safety.safeAssessment) to {
                    onUpdateSafety(safety.copy(safeAssessment = !safety.safeAssessment))
                },
                Triple("F · Fitness", "Camp Readiness", safety.safeFitnessSkill) to {
                    onUpdateSafety(safety.copy(safeFitnessSkill = !safety.safeFitnessSkill))
                },
                Triple("E · Equipment", "Gear & Shelter", safety.safeEquipmentEnv) to {
                    onUpdateSafety(safety.copy(safeEquipmentEnv = !safety.safeEquipmentEnv))
                }
            )
            safeTiles.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { (meta, onTap) ->
                        val (title, sub, active) = meta
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (active) Color(0xFF0F2E1E) else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onTap() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (active) Color(0xFF6EE7B7) else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        sub,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = if (active) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = title,
                                    tint = if (active) Color(0xFF34D399) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Compact 1-Line Emergency Venue Chip + Hideable Edit Drawer
        TonalListTile {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        "NEAREST EMERGENCY FACILITY",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        safety.nearestMedicalFacility,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        safety.councilEmergencyContact,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallActionPill(
                        text = "Maps",
                        icon = Icons.Rounded.NearMe,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        onClick = {
                            FieldhouseCoachingAndReport.openGoogleMapsNavigation(context, safety.nearestMedicalFacility)
                        }
                    )
                    SmallActionPill(
                        text = if (editingEmergency) "Done" else "Edit",
                        onClick = { editingEmergency = !editingEmergency }
                    )
                }
            }
            if (editingEmergency) {
                ModernTextField(
                    value = safety.nearestMedicalFacility,
                    onValueChange = { onUpdateSafety(safety.copy(nearestMedicalFacility = it)) },
                    label = "Nearest Emergency Facility",
                    modifier = Modifier.fillMaxWidth()
                )
                ModernTextField(
                    value = safety.councilEmergencyContact,
                    onValueChange = { onUpdateSafety(safety.copy(councilEmergencyContact = it)) },
                    label = "Hawk Mountain Council Contact",
                    modifier = Modifier.fillMaxWidth()
                )
                ModernTextField(
                    value = safety.lastGoodTurnProject,
                    onValueChange = { onUpdateSafety(safety.copy(lastGoodTurnProject = it)) },
                    label = "Latest Good Turn Service Project",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Compact Camping Nights & Good Turn Counters
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            VisualRingGaugeStat(
                label = "Camp Nights",
                value = safety.annualCampoutNights,
                target = 20,
                onDelta = { d ->
                    onUpdateSafety(safety.copy(annualCampoutNights = (safety.annualCampoutNights + d).coerceAtLeast(0)))
                },
                modifier = Modifier.weight(1f)
            )
            VisualRingGaugeStat(
                label = "Service Hrs",
                value = safety.annualServiceHours,
                target = 120,
                onDelta = { d ->
                    onUpdateSafety(safety.copy(annualServiceHours = (safety.annualServiceHours + d * 5).coerceAtLeast(0)))
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

// ============================================================================
// 3. TENT-SAFE ZERO-BLUE-LIGHT FULL-SCREEN RED MAP LANTERN DIALOG
// ============================================================================
@Composable
fun RedMapLanternFullScreenDialog(
    isOpen: Boolean,
    onDismiss: () -> Unit
) {
    if (!isOpen) return
    var intensity by remember { mutableFloatStateOf(0.65f) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .systemBarsPadding()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(36.dp),
                color = Color(0xFFD20C0C).copy(alpha = intensity.coerceIn(0.15f, 1f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(28.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = Color.Black.copy(alpha = 0.78f),
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "ZERO-BLUE-LIGHT RED MAP LANTERN",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.Black.copy(alpha = 0.86f),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Preserves night vision inside tents, Klondike check-in tables & star hikes.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color(0xFF1A0505),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Dimmer ${(intensity * 100).toInt()}%",
                            color = Color(0xFFF87171),
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.labelLarge
                        )
                        SmallActionPill(
                            text = "Exit Lantern",
                            icon = Icons.Rounded.Close,
                            containerColor = Color(0xFF7F1D1D),
                            contentColor = Color(0xFFFECACA),
                            onClick = onDismiss
                        )
                    }
                    Slider(
                        value = intensity,
                        onValueChange = { intensity = it.coerceIn(0.15f, 1f) },
                        valueRange = 0.15f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFFEF4444),
                            activeTrackColor = Color(0xFFDC2626),
                            inactiveTrackColor = Color(0xFF450A0A)
                        )
                    )
                }
            }
        }
    }
}

// ============================================================================
// 4. TROOP 377 QUARTERMASTER GEAR CHECK-OUT & PATROL DUTY MATRIX
// ============================================================================
private val QM_STATUS_CYCLE = listOf(
    "Packed Ready",
    "Checked Out",
    "Returned Dry",
    "Needs Repair / Wet"
)

private val DUTY_SHIFTS = listOf(
    "Fri Cracker Barrel / Setup",
    "Saturday Breakfast",
    "Saturday Dinner",
    "Sunday Breakfast & Strike"
)

private val DUTY_ROLES = listOf(
    "Cooks",
    "Water & Fuel",
    "3-Tub Clean-Up",
    "Campcraft & Fire"
)

@Composable
fun QuartermasterAndDutyBentoCard(
    qm: QuartermasterDutyState,
    onUpdateQm: (QuartermasterDutyState) -> Unit,
    onOpenQrSheet: (AndroidQrSheetPayload) -> Unit,
    onOpenQrScanner: (() -> Unit)? = null,
    onOpenNfcScan: (() -> Unit)? = null,
    onWriteNfcTag: ((String, String) -> Unit)? = null,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var addingGear by remember { mutableStateOf(false) }
    var newGearDraft by remember { mutableStateOf("") }
    var editingPatrols by remember { mutableStateOf(false) }
    val patrols = qm.patrolNames.ifEmpty { listOf("Patrol A", "Patrol B", "Patrol C", "Patrol D") }
    val patrolPool = listOf("") + patrols
    val needsRepairCount = qm.gearItems.count { it.status == "Needs Repair / Wet" }

    fun patrolFor(shiftIdx: Int, roleIdx: Int): String {
        val idx = (shiftIdx + roleIdx + qm.rotationOffset) % patrols.size
        return patrols[idx]
    }

    fun buildDutyAndGearSheet(): String = buildString {
        appendLine("TROOP 377 QUARTERMASTER & PATROL DUTY ROSTER (ZERO YOUTH PII)")
        appendLine("--------------------------------------------------------------")
        appendLine("PATROL DUTY ROTATION MATRIX:")
        DUTY_SHIFTS.forEachIndexed { sIdx, shift ->
            val assignments = DUTY_ROLES.mapIndexed { rIdx, role -> "$role: ${patrolFor(sIdx, rIdx)}" }
            appendLine("• $shift -> ${assignments.joinToString(" | ")}")
        }
        appendLine()
        appendLine("QUARTERMASTER TRAILER & CHUCKBOX LOADOUT:")
        qm.gearItems.forEach { item ->
            val who = if (item.assignedPatrol.isNotBlank()) " · ${item.assignedPatrol}" else ""
            appendLine("• [${item.status}] ${item.label} (${item.category}$who)")
        }
    }

    BentoCard {
        PhotographicCardBanner(
            photoResId = R.drawable.photo_camp_coffee,
            badge = if (needsRepairCount > 0) "$needsRepairCount GEAR ALERT(S)" else "QUARTERMASTER & DINING FLY",
            title = "Trailer Loadout & Patrol Duty",
            subtitle = "${qm.gearItems.size} chuckbox/tent items · ${patrols.size} patrols",
            trailing = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (onOpenNfcScan != null) {
                        SmallActionPill(
                            text = "Tap NFC",
                            icon = Icons.Rounded.Nfc,
                            onClick = onOpenNfcScan
                        )
                    }
                    if (onOpenQrScanner != null) {
                        SmallActionPill(
                            text = "Scan",
                            icon = Icons.Rounded.QrCodeScanner,
                            onClick = onOpenQrScanner
                        )
                    }
                    SmallActionPill(
                        text = "Duty PDF",
                        icon = Icons.Rounded.QrCode2,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        onClick = {
                            val txt = buildDutyAndGearSheet()
                            onOpenQrSheet(
                                AndroidQrSheetPayload(
                                    isReport = false,
                                    title = "Troop 377 Patrol Duty & Quartermaster Sheet",
                                    subtitle = "Dining-Fly 1-Page Roster • Patrol Names Only (Zero Youth PII)",
                                    qrText = txt.take(430),
                                    fullText = txt
                                )
                            )
                        }
                    )
                }
            }
        )

        // Quartermaster Gear List (Tap to cycle status + Patrol Assignment + NFC/QR Tag)
        TonalListTile {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "CHUCKBOXES & TENTS (${qm.gearItems.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.ExtraBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallActionPill(
                        text = "Print QR Tags",
                        icon = Icons.Rounded.Print,
                        onClick = {
                            com.chadgeist.frontierfieldhouse.util.FieldhouseV340Logic
                                .printAllGearQrLabels(context, qm.gearItems)
                        }
                    )
                    SmallActionPill(
                        text = if (addingGear) "Close" else "+ Gear",
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        onClick = { addingGear = !addingGear }
                    )
                }
            }

            if (addingGear) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ModernTextField(
                        value = newGearDraft,
                        onValueChange = { newGearDraft = it },
                        label = "Add tent, stove, or chuckbox item",
                        modifier = Modifier.weight(1f)
                    )
                    SmallActionPill(
                        text = "Save",
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        onClick = {
                            if (newGearDraft.isNotBlank()) {
                                val item = QuartermasterGearItem(
                                    id = "qm-${System.currentTimeMillis()}",
                                    label = newGearDraft.trim(),
                                    category = "Gear"
                                )
                                onUpdateQm(qm.copy(gearItems = qm.gearItems + item))
                                newGearDraft = ""
                                addingGear = false
                            }
                        }
                    )
                }
            }

            qm.gearItems.forEach { item ->
                val badgeColors = when (item.status) {
                    "Packed Ready" -> Color(0xFF14532D) to Color(0xFF86EFAC)
                    "Checked Out" -> Color(0xFF1E3A8A) to Color(0xFFBFDBFE)
                    "Returned Dry" -> Color(0xFF065F46) to Color(0xFFA7F3D0)
                    else -> Color(0xFF7F1D1D) to Color(0xFFFECACA)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                val nextIdx = (QM_STATUS_CYCLE.indexOf(item.status) + 1) % QM_STATUS_CYCLE.size
                                val nextStatus = QM_STATUS_CYCLE[nextIdx]
                                onUpdateQm(
                                    qm.copy(
                                        gearItems = qm.gearItems.map {
                                            if (it.id == item.id) it.copy(status = nextStatus) else it
                                        }
                                    )
                                )
                            }
                            .padding(end = 6.dp)
                    ) {
                        Text(
                            item.label,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        StatusCapsule(
                            text = item.status.uppercase(),
                            containerColor = badgeColors.first,
                            contentColor = badgeColors.second
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SmallActionPill(
                            text = item.assignedPatrol.ifBlank { "Pool" }.replace(" Patrol", ""),
                            onClick = {
                                val idx = patrolPool.indexOf(item.assignedPatrol)
                                val nextPatrol = patrolPool[(idx + 1 + patrolPool.size) % patrolPool.size]
                                onUpdateQm(
                                    qm.copy(
                                        gearItems = qm.gearItems.map {
                                            if (it.id == item.id) it.copy(assignedPatrol = nextPatrol) else it
                                        }
                                    )
                                )
                            }
                        )
                        if (onWriteNfcTag != null) {
                            IconButton(
                                onClick = {
                                    val payload = com.chadgeist.frontierfieldhouse.util.FieldhouseV340Logic
                                        .encodeGearQrPayload(item)
                                    onWriteNfcTag(item.label, payload)
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Nfc,
                                    contentDescription = "Write NFC Crate Sticker",
                                    tint = Gold400,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                val payload = com.chadgeist.frontierfieldhouse.util.FieldhouseV340Logic
                                    .encodeGearQrPayload(item)
                                onOpenQrSheet(
                                    AndroidQrSheetPayload(
                                        isReport = false,
                                        title = item.label,
                                        subtitle = "Troop 377 ${item.category} · ${item.assignedPatrol.ifBlank { "Trailer Pool" }}",
                                        qrText = payload,
                                        fullText = "TROOP 377 QUARTERMASTER CRATE TAG\nItem: ${item.label}\nCategory: ${item.category}\nStatus: ${item.status}\nPatrol: ${item.assignedPatrol.ifBlank { "Trailer Pool" }}\nQR: $payload"
                                    )
                                )
                            },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = "QR Crate Tag", modifier = Modifier.size(17.dp))
                        }
                    }
                }
            }
        }

        // Patrol Duty Rotation Matrix (Patrol Names Only)
        TonalListTile {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Weekend Patrol Duty Matrix",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        patrols.joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallActionPill(
                        text = "Rotate ↻",
                        onClick = {
                            onUpdateQm(qm.copy(rotationOffset = (qm.rotationOffset + 1) % patrols.size))
                            onToast("Rotated weekend patrol duty shifts!")
                        }
                    )
                    SmallActionPill(
                        text = if (editingPatrols) "Done" else "Edit",
                        onClick = { editingPatrols = !editingPatrols }
                    )
                }
            }
            if (editingPatrols) {
                ModernTextField(
                    value = patrols.joinToString(", "),
                    onValueChange = { csv ->
                        val parsed = csv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                        if (parsed.isNotEmpty()) {
                            onUpdateQm(qm.copy(patrolNames = parsed))
                        }
                    },
                    label = "Patrol Names (comma-separated — zero youth PII)",
                    modifier = Modifier.fillMaxWidth()
                )
            }
            DUTY_SHIFTS.forEachIndexed { sIdx, shift ->
                Column(modifier = Modifier.padding(top = 6.dp)) {
                    Text(shift, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold)
                    Text(
                        DUTY_ROLES.mapIndexed { rIdx, role -> "$role: ${patrolFor(sIdx, rIdx)}" }.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// ============================================================================
// 5. CHARTER PARTNER (COR) STRIP & DETAILED UNIT ASSESSMENT WIZARD
// ============================================================================
@Composable
fun UnitCorAndAssessmentSection(
    unit: FrontierUnit,
    annualContactsCount: Int,
    profile: ScouterProfileOverride,
    isEditing: Boolean,
    onUpdateUnit: (FrontierUnit) -> Unit,
    onOpenQrSheet: (AndroidQrSheetPayload) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (isEditing) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModernTextField(
                    value = unit.corName,
                    onValueChange = { onUpdateUnit(unit.copy(corName = it)) },
                    label = "COR Name",
                    modifier = Modifier.weight(0.55f)
                )
                ModernTextField(
                    value = unit.lastCorCheckIn,
                    onValueChange = { onUpdateUnit(unit.copy(lastCorCheckIn = it)) },
                    label = "COR Check-In Date",
                    modifier = Modifier.weight(0.45f)
                )
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SmallActionPill(
                text = if (unit.calendarShared) "Calendar ✓" else "Calendar Draft",
                containerColor = if (unit.calendarShared) Color(0xFF14532D) else MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = if (unit.calendarShared) Color(0xFF86EFAC) else MaterialTheme.colorScheme.onSurface,
                onClick = { onUpdateUnit(unit.copy(calendarShared = !unit.calendarShared)) }
            )
            SmallActionPill(
                text = if (unit.budgetPlanReady) "Budget ✓" else "Budget Review",
                containerColor = if (unit.budgetPlanReady) Color(0xFF14532D) else MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = if (unit.budgetPlanReady) Color(0xFF86EFAC) else MaterialTheme.colorScheme.onSurface,
                onClick = { onUpdateUnit(unit.copy(budgetPlanReady = !unit.budgetPlanReady)) }
            )
            SmallActionPill(
                text = "Facility: ${unit.facilityStatus}",
                onClick = {
                    val next = if (unit.facilityStatus == "Strong") "Needs Check-In" else "Strong"
                    onUpdateUnit(unit.copy(facilityStatus = next))
                }
            )
            SmallActionPill(
                text = "Detailed Assessment & 30/60/90",
                icon = Icons.Rounded.AssignmentTurnedIn,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                onClick = {
                    val txt = FieldhouseCoachingAndReport.buildDetailedUnitAssessmentText(
                        unit = unit,
                        annualContacts = annualContactsCount,
                        profile = profile
                    )
                    v220Copy(context, "${unit.name} Detailed Assessment", txt)
                    onOpenQrSheet(
                        AndroidQrSheetPayload(
                            isReport = true,
                            title = "${unit.name} — Detailed Assessment & 30/60/90 Plan",
                            subtitle = "Ready for my.scouting Detailed Assessment & Key 3 Huddle",
                            qrText = "${unit.name} Detailed Assessment (${unit.health.average}/5)",
                            fullText = txt
                        )
                    )
                    onToast("Copied ${unit.name} Detailed Assessment!")
                }
            )
        }
    }
}

// ============================================================================
// 6. 2026 -> 2027 RUMOR-BUSTER REDLINE COMPARISON & PNG CARD SHARE
// ============================================================================
@Composable
fun PolicyRedlineAndPngStrip(
    card: PolicyReferenceCard,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val cmp = remember(card.id, card.title) {
        FieldhouseCoachingAndReport.getPolicyRedlineComparison(card)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TonalListTile(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Text(
                "PRIOR RULE / COMMON RUMOR:",
                style = MaterialTheme.typography.labelSmall,
                color = Gold400,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                cmp.before2027,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "OFFICIAL 2027 SCOUTING AMERICA REDLINE:",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF34D399),
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                cmp.starting2027,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallActionPill(
                text = "Share PNG Rumor-Buster Card",
                icon = Icons.Rounded.Image,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                onClick = {
                    val ok = FieldhouseCoachingAndReport.shareRumorBusterPngCard(context, card)
                    if (!ok) onToast("Could not generate PNG card")
                }
            )
            SmallActionPill(
                text = "Share Text",
                icon = Icons.Rounded.Share,
                onClick = {
                    val body = "${card.title} [${card.effectiveBadge}]\n\nPrior/Rumor: ${cmp.before2027}\n\n2027 Official Rule: ${cmp.starting2027}\n\nCitation: ${card.citation}"
                    v220ShareText(context, card.title, body)
                }
            )
        }
    }
}

// ============================================================================
// 7. EDITABLE SCOUTER PROFILE & SANITIZED STARTER TEMPLATE EXPORT
// ============================================================================
@Composable
fun ProfileAndTemplateSettingsSection(
    profile: ScouterProfileOverride,
    onUpdateProfile: (ScouterProfileOverride) -> Unit,
    onExportSanitizedTemplate: () -> Unit,
    onToast: (String) -> Unit
) {
    var editing by remember { mutableStateOf(false) }
    var nameDraft by remember(profile.name) { mutableStateOf(profile.name) }
    var bsaDraft by remember(profile.bsaId) { mutableStateOf(profile.bsaId) }
    var districtDraft by remember(profile.district) { mutableStateOf(profile.district) }
    var councilDraft by remember(profile.council) { mutableStateOf(profile.council) }

    TonalListTile {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Scouter Profile & Adoptable Template",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "${profile.name} · #${profile.bsaId} · ${profile.district}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold
                )
            }
            SmallActionPill(
                text = if (editing) "Save" else "Edit",
                containerColor = if (editing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = if (editing) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                onClick = {
                    if (editing) {
                        onUpdateProfile(
                            ScouterProfileOverride(
                                name = nameDraft.trim().ifBlank { "Chad D. Geist" },
                                bsaId = bsaDraft.trim().ifBlank { "14690091" },
                                district = districtDraft.trim().ifBlank { "Frontier District" },
                                council = councilDraft.trim().ifBlank { "Hawk Mountain Council" }
                            )
                        )
                        onToast("Saved Scouter Profile!")
                    }
                    editing = !editing
                }
            )
        }

        if (editing) {
            ModernTextField(
                value = nameDraft,
                onValueChange = { nameDraft = it },
                label = "Scouter Name",
                modifier = Modifier.fillMaxWidth()
            )
            ModernTextField(
                value = bsaDraft,
                onValueChange = { bsaDraft = it },
                label = "BSA Member ID",
                modifier = Modifier.fillMaxWidth()
            )
            ModernTextField(
                value = districtDraft,
                onValueChange = { districtDraft = it },
                label = "District",
                modifier = Modifier.fillMaxWidth()
            )
            ModernTextField(
                value = councilDraft,
                onValueChange = { councilDraft = it },
                label = "Council",
                modifier = Modifier.fillMaxWidth()
            )
        }

        SmallActionPill(
            text = "Export Sanitized Starter Template (.json)",
            icon = Icons.Rounded.FileUpload,
            onClick = onExportSanitizedTemplate
        )
    }
}
