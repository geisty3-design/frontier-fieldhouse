package com.chadgeist.frontierfieldhouse.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chadgeist.frontierfieldhouse.model.*
import com.chadgeist.frontierfieldhouse.ui.components.BentoCard
import com.chadgeist.frontierfieldhouse.ui.components.SmallActionPill
import com.chadgeist.frontierfieldhouse.ui.components.TonalListTile
import com.chadgeist.frontierfieldhouse.ui.theme.Gold400
import com.chadgeist.frontierfieldhouse.ui.theme.Pine950
import com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves11To14Logic
import com.chadgeist.frontierfieldhouse.util.FieldhouseWave9Logic
import java.time.Instant

private val EmeraldOkW1114 = Color(0xFF34D399)

private fun copyFieldClipW1114(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

@Composable
private fun CounterRow(
    label: String,
    count: Int,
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
            modifier = Modifier.weight(1f)
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SmallActionPill(text = "−", onClick = { onDelta(-1) })
            Text(
                text = "$count",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.ExtraBold
            )
            SmallActionPill(text = "+", onClick = { onDelta(1) })
        }
    }
}

// ============================================================================
// 1. TROOP PATROL METHOD COACHING, YOUTH PLC & ASM ROLE-CLARITY BENTO (WAVE 11)
// ============================================================================

@Composable
fun TroopPatrolMethodAndPlcCoachingBentoCard(
    state: FieldhouseState,
    defaultTroopId: String = "troop-358",
    showTroop377AsmMatrix: Boolean = true,
    onUpdateSeason2Wave11: (Season2Wave11OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedTroopId by remember { mutableStateOf(defaultTroopId) }
    val s2w11 = state.season2Wave11Operations
    val summary = remember(state) {
        FieldhouseSeason2Waves11To14Logic.evaluateTroopPatrolMethodPortfolio(state)
    }
    val activeRow = summary.troopRows.firstOrNull { it.spec.unitId == selectedTroopId }
        ?: summary.troopRows.first()
    val plan = activeRow.plan

    fun updatePlan(updated: TroopPatrolMethodCoachingPlanKt) {
        onUpdateSeason2Wave11(
            s2w11.copy(
                troopPatrolCoachingByTroop = s2w11.troopPatrolCoachingByTroop + (activeRow.spec.unitId to updated)
            )
        )
    }

    BentoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "TROOP PATROL METHOD & YOUTH PLC",
                    style = MaterialTheme.typography.labelSmall,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "PLC Rubric, Elections/ILST & Patrol Autonomy",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            SmallActionPill(
                text = "Copy Brief",
                icon = Icons.Rounded.ContentCopy,
                onClick = {
                    val txt = FieldhouseSeason2Waves11To14Logic.buildTroopPlcCoachingBriefText(state)
                    copyFieldClipW1114(context, "Patrol Method Brief", txt)
                    onToast("Copied Patrol Method & Youth PLC coaching brief")
                }
            )
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            summary.troopRows.forEach { r ->
                val selected = r.spec.unitId == activeRow.spec.unitId
                SmallActionPill(
                    text = "${r.spec.badgeLabel} (${r.readinessChecksPassed}/5)",
                    containerColor = if (selected) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (selected) Pine950 else MaterialTheme.colorScheme.onSurface,
                    onClick = { selectedTroopId = r.spec.unitId }
                )
            }
        }

        TonalListTile {
            Text(
                "${activeRow.spec.displayName} — Youth-Led PLC Balance: ${activeRow.youthLedTierLabel}",
                style = MaterialTheme.typography.labelMedium,
                color = EmeraldOkW1114,
                fontWeight = FontWeight.ExtraBold
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                (0..5).forEach { sc ->
                    val active = plan.plcYouthLedScore == sc
                    SmallActionPill(
                        text = if (sc == 0) "Unset" else "$sc/5",
                        containerColor = if (active) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (active) Pine950 else MaterialTheme.colorScheme.onSurface,
                        onClick = { updatePlan(plan.copy(plcYouthLedScore = sc)) }
                    )
                }
            }

            listOf(
                "Monthly SPL-Led PLC w/ Written Agenda" to plan.monthlyPlcHeldWithWrittenAgenda,
                "SPL-Led Annual Planning Conference" to plan.annualYouthPlanningConferenceLedBySpl,
                "ILST Delivered Within 45 Days of Elections" to plan.ilstDeliveredWithin45Days,
                "Patrol Menu & Campcraft Autonomy Verified" to plan.patrolMenuAndCampcraftAutonomyVerified
            ).forEachIndexed { idx, (label, checked) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { v ->
                            when (idx) {
                                0 -> updatePlan(plan.copy(monthlyPlcHeldWithWrittenAgenda = v))
                                1 -> updatePlan(plan.copy(annualYouthPlanningConferenceLedBySpl = v))
                                2 -> updatePlan(plan.copy(ilstDeliveredWithin45Days = v))
                                else -> updatePlan(plan.copy(patrolMenuAndCampcraftAutonomyVerified = v))
                            }
                        }
                    )
                    Text(label, style = MaterialTheme.typography.bodySmall)
                }
            }

            CounterRow("ILST Trained Youth Leaders", plan.trainedYouthLeadersCount) { d ->
                updatePlan(plan.copy(trainedYouthLeadersCount = maxOf(0, plan.trainedYouthLeadersCount + d)))
            }
            CounterRow("Active Patrols", plan.activePatrolsCount) { d ->
                updatePlan(plan.copy(activePatrolsCount = maxOf(0, plan.activePatrolsCount + d)))
            }
            CounterRow("Patrols w/ Flags & Yells", plan.patrolsWithFlagsAndYellsCount) { d ->
                updatePlan(plan.copy(patrolsWithFlagsAndYellsCount = maxOf(0, plan.patrolsWithFlagsAndYellsCount + d)))
            }

            OutlinedTextField(
                value = plan.nextYouthElectionDate,
                onValueChange = { updatePlan(plan.copy(nextYouthElectionDate = it)) },
                label = { Text("Next Youth Election Date (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = plan.coachingObservationNote,
                onValueChange = { updatePlan(plan.copy(coachingObservationNote = it)) },
                label = { Text("Collaborative Patrol Method Focus (Shareable)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (showTroop377AsmMatrix) {
            TonalListTile {
                Text(
                    "Troop 377F ASM Role-Clarity & Scoutmaster Minute Matrix (${summary.asmAssignedRolesCount}/${s2w11.troop377AsmCoachingMatrix.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                s2w11.troop377AsmCoachingMatrix.forEach { asm ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(asm.adultName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.ExtraBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = asm.mentoredYouthPorOrPatrolArea,
                                onValueChange = { v ->
                                    val nowIso = Instant.now().toString()
                                    onUpdateSeason2Wave11(
                                        s2w11.copy(
                                            troop377AsmCoachingMatrix = s2w11.troop377AsmCoachingMatrix.map {
                                                if (it.id == asm.id) it.copy(mentoredYouthPorOrPatrolArea = v, updatedAt = nowIso) else it
                                            }
                                        )
                                    )
                                },
                                label = { Text("Mentored POR / Patrol") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = asm.minuteThemeNote,
                                onValueChange = { v ->
                                    val nowIso = Instant.now().toString()
                                    onUpdateSeason2Wave11(
                                        s2w11.copy(
                                            troop377AsmCoachingMatrix = s2w11.troop377AsmCoachingMatrix.map {
                                                if (it.id == asm.id) it.copy(minuteThemeNote = v, updatedAt = nowIso) else it
                                            }
                                        )
                                    )
                                },
                                label = { Text("SM Minute Theme") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 2. PACK DEN LEADER ONBOARDING & LION/TIGER ACTIVATION BENTO (WAVE 12)
// ============================================================================

@Composable
fun PackDenLeaderAndLionTigerActivationBentoCard(
    state: FieldhouseState,
    onUpdateSeason2Wave12: (Season2Wave12OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedPackId by remember { mutableStateOf("pack-307") }
    val s2w12 = state.season2Wave12Operations
    val summary = remember(state) {
        FieldhouseSeason2Waves11To14Logic.evaluatePackDenOnboardingPortfolio(state)
    }
    val activeRow = summary.packRows.firstOrNull { it.spec.unitId == selectedPackId }
        ?: summary.packRows.first()
    val plan = activeRow.plan

    fun updatePack(updated: PackDenOnboardingAndActivationPlanKt) {
        onUpdateSeason2Wave12(
            s2w12.copy(
                packDenActivationByPack = s2w12.packDenActivationByPack + (activeRow.spec.unitId to updated)
            )
        )
    }

    BentoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "DEN LEADER 30-DAY ONBOARDING & LION/TIGER",
                    style = MaterialTheme.typography.labelSmall,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "Shared Parent Rotation, Micro-Roles & Den Chiefs",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            SmallActionPill(
                text = "Copy Plan",
                icon = Icons.Rounded.ContentCopy,
                onClick = {
                    val txt = FieldhouseSeason2Waves11To14Logic.buildPackDenOnboardingBriefText(state)
                    copyFieldClipW1114(context, "Pack Den Onboarding", txt)
                    onToast("Copied 4-Pack Den Leader & Lion/Tiger activation plan")
                }
            )
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            summary.packRows.forEach { r ->
                val selected = r.spec.unitId == activeRow.spec.unitId
                SmallActionPill(
                    text = "${r.spec.badgeLabel} (${r.microRolesFilledCount}/4)",
                    containerColor = if (selected) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (selected) Pine950 else MaterialTheme.colorScheme.onSurface,
                    onClick = { selectedPackId = r.spec.unitId }
                )
            }
        }

        TonalListTile {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = plan.safeguardingAndDenLeaderTraining30dDone,
                    onCheckedChange = { updatePack(plan.copy(safeguardingAndDenLeaderTraining30dDone = it)) }
                )
                Text("30-Day SAFEguarding + Den Leader Training Done", style = MaterialTheme.typography.bodySmall)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = plan.denLeaderResourcesAndFirstTwoMeetingsReady,
                    onCheckedChange = { updatePack(plan.copy(denLeaderResourcesAndFirstTwoMeetingsReady = it)) }
                )
                Text("First 2 Den Meeting Plans & Resources Ready", style = MaterialTheme.typography.bodySmall)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = plan.sharedAdventureHostRotationPublished,
                    onCheckedChange = { updatePack(plan.copy(sharedAdventureHostRotationPublished = it)) }
                )
                Text("Lion & Tiger Shared Adventure Host Rotation Published", style = MaterialTheme.typography.bodySmall)
            }

            CounterRow("New Den Leaders Onboarding", plan.newDenLeadersOnboardingCount) { d ->
                updatePack(plan.copy(newDenLeadersOnboardingCount = maxOf(0, plan.newDenLeadersOnboardingCount + d)))
            }
            CounterRow("Lion Families (Aggregate)", plan.lionFamiliesCount) { d ->
                updatePack(plan.copy(lionFamiliesCount = maxOf(0, plan.lionFamiliesCount + d)))
            }
            CounterRow("Tiger Families (Aggregate)", plan.tigerFamiliesCount) { d ->
                updatePack(plan.copy(tigerFamiliesCount = maxOf(0, plan.tigerFamiliesCount + d)))
            }
            CounterRow("Den Chiefs Requested", plan.denChiefsRequestedCount) { d ->
                updatePack(plan.copy(denChiefsRequestedCount = maxOf(0, plan.denChiefsRequestedCount + d)))
            }
            CounterRow("Den Chiefs Trained & Paired", plan.denChiefsTrainedAndPairedCount) { d ->
                updatePack(plan.copy(denChiefsTrainedAndPairedCount = maxOf(0, plan.denChiefsTrainedAndPairedCount + d)))
            }
            OutlinedTextField(
                value = plan.partnerTroopCode,
                onValueChange = { updatePack(plan.copy(partnerTroopCode = it)) },
                label = { Text("Partner Troop (${activeRow.spec.defaultPartnerTroopHint})") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        TonalListTile {
            Text(
                "Pack Committee Micro-Volunteer Role Cards (${activeRow.microRolesFilledCount}/4)",
                style = MaterialTheme.typography.labelLarge,
                color = Gold400,
                fontWeight = FontWeight.ExtraBold
            )
            OutlinedTextField(
                value = plan.pinewoodWeighInMicroLead,
                onValueChange = { updatePack(plan.copy(pinewoodWeighInMicroLead = it)) },
                label = { Text("1. Pinewood Weigh-In & Pit Lead") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = plan.snackCoordinatorMicroLead,
                onValueChange = { updatePack(plan.copy(snackCoordinatorMicroLead = it)) },
                label = { Text("2. Pack Snack & Hospitality Lead") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = plan.blueAndGoldDecorMicroLead,
                onValueChange = { updatePack(plan.copy(blueAndGoldDecorMicroLead = it)) },
                label = { Text("3. Blue & Gold Decor Lead") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = plan.campfireSongMicroLead,
                onValueChange = { updatePack(plan.copy(campfireSongMicroLead = it)) },
                label = { Text("4. Campfire Song & Skit Lead") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// ============================================================================
// 3. OLEY ROUNDTABLE INTERACTIVE TABLE EXERCISES & 12-MO LIBRARY BENTO (W11-13)
// ============================================================================

@Composable
fun OleyRtInteractiveBreakoutsAndLibraryBentoCard(
    state: FieldhouseState,
    onUpdateSeason2Wave11: (Season2Wave11OperationsStateKt) -> Unit,
    onUpdateSeason2Wave12: (Season2Wave12OperationsStateKt) -> Unit,
    onUpdateSeason2Wave13: (Season2Wave13OperationsStateKt) -> Unit,
    onOpenQrSheet: ((AndroidQrSheetPayload) -> Unit)? = null,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var subMode by remember { mutableStateOf("library") }
    val s2w11 = state.season2Wave11Operations
    val s2w12 = state.season2Wave12Operations
    val s2w13 = state.season2Wave13Operations
    val summary = remember(state) {
        FieldhouseSeason2Waves11To14Logic.evaluateOleyRtInteractiveSuite(state)
    }

    BentoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "OLEY ROUNDTABLE BREAKOUT LIBRARY & PROMPTS",
                    style = MaterialTheme.typography.labelSmall,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "12-Mo Lessons, 10-Min Table Prompts & ≤10m Opening",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            SmallActionPill(
                text = "Copy Packet",
                icon = Icons.Rounded.ContentCopy,
                onClick = {
                    val txt = FieldhouseSeason2Waves11To14Logic.buildOleyRtFacilitationPacketText(state)
                    copyFieldClipW1114(context, "Oley RT Facilitation Packet", txt)
                    onToast("Copied Oley Roundtable Facilitation Packet")
                }
            )
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "library" to "12-Mo Library & Prompts",
                "opening" to "3-Bullet (<10m) & 1-Q Pulse",
                "welcome" to "First-Timers & Clinics"
            ).forEach { (id, lbl) ->
                val active = subMode == id
                SmallActionPill(
                    text = lbl,
                    containerColor = if (active) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (active) Pine950 else MaterialTheme.colorScheme.onSurface,
                    onClick = { subMode = id }
                )
            }
        }

        if (subMode == "library") {
            TonalListTile {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FieldhouseSeason2Waves11To14Logic.RT_12_MONTH_BREAKOUT_LESSON_LIBRARY.forEach { m ->
                        val active = m.monthKey == summary.activeLesson.monthKey
                        SmallActionPill(
                            text = m.monthKey.uppercase(),
                            containerColor = if (active) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = if (active) Pine950 else MaterialTheme.colorScheme.onSurface,
                            onClick = { onUpdateSeason2Wave13(s2w13.copy(selectedLessonMonthKey = m.monthKey)) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FieldhouseSeason2Waves11To14Logic.RT_BREAKOUT_TRACKS.forEach { tr ->
                        val active = s2w13.selectedLessonTrack == tr
                        SmallActionPill(
                            text = tr,
                            containerColor = if (active) Color(0xFF14532D) else MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = if (active) Color(0xFF86EFAC) else MaterialTheme.colorScheme.onSurface,
                            onClick = { onUpdateSeason2Wave13(s2w13.copy(selectedLessonTrack = tr)) }
                        )
                    }
                }

                Text(
                    summary.activeTrackLesson.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Gold400
                )
                Text("5m Demo: ${summary.activeTrackLesson.demoHook5Min}", style = MaterialTheme.typography.bodySmall)
                Text("10m Table: ${summary.activeTrackLesson.tableExercise10Min}", style = MaterialTheme.typography.bodySmall)
                Text("Take-Home: ${summary.activeTrackLesson.takeHomeAction}", style = MaterialTheme.typography.bodySmall)

                SmallActionPill(
                    text = if (summary.isActiveLessonCompleted) "Delivered ✓" else "Mark Lesson Delivered",
                    containerColor = if (summary.isActiveLessonCompleted) Color(0xFF14532D) else MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (summary.isActiveLessonCompleted) Color(0xFF86EFAC) else MaterialTheme.colorScheme.onSurface,
                    onClick = {
                        val key = summary.activeLessonCompletionKey
                        val nextKeys = if (s2w13.completedLessonKeys.contains(key)) {
                            s2w13.completedLessonKeys - key
                        } else s2w13.completedLessonKeys + key
                        onUpdateSeason2Wave13(s2w13.copy(completedLessonKeys = nextKeys))
                    }
                )

                OutlinedTextField(
                    value = s2w13.activeTablePromptTopic,
                    onValueChange = { onUpdateSeason2Wave13(s2w13.copy(activeTablePromptTopic = it)) },
                    label = { Text("Custom Fellowship Table Prompt Topic (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                summary.tableDiscussionPrompts.forEachIndexed { idx, p ->
                    Text("${idx + 1}. $p", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        if (subMode == "opening") {
            TonalListTile {
                Text(
                    "3-Bullet Opening Discipline (Est. ${summary.estimatedOpeningMinutes}m • ${if (summary.openingUnderTenMinCompliant) "≤10m ✓" else "Trim"})",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (summary.openingUnderTenMinCompliant) EmeraldOkW1114 else Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                OutlinedTextField(
                    value = s2w13.bullet1ActionAndDate,
                    onValueChange = { onUpdateSeason2Wave13(s2w13.copy(bullet1ActionAndDate = it)) },
                    label = { Text("Bullet 1 (Action + Date)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = s2w13.bullet2ActionAndDate,
                    onValueChange = { onUpdateSeason2Wave13(s2w13.copy(bullet2ActionAndDate = it)) },
                    label = { Text("Bullet 2 (Action + Date)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = s2w13.bullet3ActionAndDate,
                    onValueChange = { onUpdateSeason2Wave13(s2w13.copy(bullet3ActionAndDate = it)) },
                    label = { Text("Bullet 3 (Action + Date)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Post-RT 1-Question Pulse (Andy Rimby)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    if (onOpenQrSheet != null) {
                        SmallActionPill(
                            text = "Pulse QR",
                            icon = Icons.Rounded.QrCode2,
                            onClick = {
                                onOpenQrSheet(
                                    AndroidQrSheetPayload(
                                        isReport = false,
                                        title = "Oley RT 1-Question Pulse",
                                        subtitle = "Christ Lutheran Exit Table QR",
                                        qrText = summary.pulseQrPayloadText,
                                        fullText = summary.pulseQrPayloadText
                                    )
                                )
                            }
                        )
                    }
                }
                OutlinedTextField(
                    value = s2w13.pulseQuestionText,
                    onValueChange = { onUpdateSeason2Wave13(s2w13.copy(pulseQuestionText = it)) },
                    label = { Text("1-Question Pulse Prompt") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                CounterRow("Pulse Replies Captured", s2w13.pulseResponsesLoggedCount) { d ->
                    onUpdateSeason2Wave13(s2w13.copy(pulseResponsesLoggedCount = maxOf(0, s2w13.pulseResponsesLoggedCount + d)))
                }
                OutlinedTextField(
                    value = s2w13.pulseTopActionForAndy,
                    onValueChange = { onUpdateSeason2Wave13(s2w13.copy(pulseTopActionForAndy = it)) },
                    label = { Text("Top Action Item for Andy Rimby & Staff") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (subMode == "welcome") {
            TonalListTile {
                Text(
                    "First-Time Attendee Greeting (${summary.firstTimeUnitsCount} Unit(s)) & 15m Cub Huddle",
                    style = MaterialTheme.typography.labelLarge,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                OutlinedTextField(
                    value = s2w13.firstTimeGreeterAdult,
                    onValueChange = { onUpdateSeason2Wave13(s2w13.copy(firstTimeGreeterAdult = it)) },
                    label = { Text("Door Greeter Adult") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                CounterRow("First-Time Attendees Welcomed", s2w13.firstTimeAttendeesCount) { d ->
                    onUpdateSeason2Wave13(s2w13.copy(firstTimeAttendeesCount = maxOf(0, s2w13.firstTimeAttendeesCount + d)))
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FieldhouseWave9Logic.FRONTIER_44_UNIT_CODES.forEach { code ->
                        val checked = s2w13.firstTimeUnitCodes.contains(code)
                        SmallActionPill(
                            text = code,
                            containerColor = if (checked) Color(0xFF14532D) else MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = if (checked) Color(0xFF86EFAC) else MaterialTheme.colorScheme.onSurface,
                            onClick = {
                                val nextCodes = if (checked) s2w13.firstTimeUnitCodes - code else s2w13.firstTimeUnitCodes + code
                                onUpdateSeason2Wave13(s2w13.copy(firstTimeUnitCodes = nextCodes))
                            }
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = s2w12.rtNewCubLeaderHuddle.bobcatAndAdventureLoopDemoReady,
                        onCheckedChange = {
                            onUpdateSeason2Wave12(
                                s2w12.copy(
                                    rtNewCubLeaderHuddle = s2w12.rtNewCubLeaderHuddle.copy(bobcatAndAdventureLoopDemoReady = it)
                                )
                            )
                        }
                    )
                    Text("15m Cub Huddle: Bobcat & Den Plan Demo Ready", style = MaterialTheme.typography.bodySmall)
                }
                SmallActionPill(
                    text = "Copy 15-Min New Cub Huddle Script",
                    icon = Icons.Rounded.ContentCopy,
                    onClick = {
                        val txt = FieldhouseSeason2Waves11To14Logic.buildRtNewCubLeaderWelcomeScriptText(state)
                        copyFieldClipW1114(context, "15-Min Cub Huddle Script", txt)
                        onToast("Copied 15-Minute New Cub Leader Welcome Script")
                    }
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = s2w11.rtScoutsBsaPlcClinic.plcAgendaTemplateHandoutReady,
                        onCheckedChange = {
                            onUpdateSeason2Wave11(
                                s2w11.copy(
                                    rtScoutsBsaPlcClinic = s2w11.rtScoutsBsaPlcClinic.copy(plcAgendaTemplateHandoutReady = it)
                                )
                            )
                        }
                    )
                    Text("Scouts BSA Clinic: PLC Agenda & ILST Kit Ready", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

// ============================================================================
// 4. TROOP 377F MULTI-CAMPAIGN FUNDRAISING & SPONSOR STEWARDSHIP BENTO (WAVE 14)
// ============================================================================

@Composable
fun Troop377MultiFundraiserAndSponsorStewardshipBentoCard(
    state: FieldhouseState,
    onUpdateSeason2Wave14: (Season2Wave14OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var subTab by remember { mutableStateOf("compare") }
    var newType by remember { mutableStateOf("Krispy Kreme") }
    var newLabel by remember { mutableStateOf("") }
    var newGross by remember { mutableStateOf("") }
    var newCost by remember { mutableStateOf("") }
    var newHostName by remember { mutableStateOf("") }
    var newHostEvent by remember { mutableStateOf("") }

    val s2w14 = state.season2Wave14Operations
    val summary = remember(state) {
        FieldhouseSeason2Waves11To14Logic.evaluateTroop377MultiFundraiserAndStewardship(state)
    }

    BentoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "TROOP 377F MULTI-FUNDRAISER & STEWARDSHIP",
                    style = MaterialTheme.typography.labelSmall,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "Yield Ledger, Sponsors, Shifts, Recon & Form 34427",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            SmallActionPill(
                text = "Copy Brief",
                icon = Icons.Rounded.ContentCopy,
                onClick = {
                    val txt = FieldhouseSeason2Waves11To14Logic.buildTroop377FundraiserAndStewardshipBriefText(state)
                    copyFieldClipW1114(context, "Troop 377F Fundraising Brief", txt)
                    onToast("Copied Troop 377F Fundraising & Stewardship Brief")
                }
            )
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "compare" to "Yield & Form 34427 (${summary.form34427ChecksPassedCount}/5)",
                "sponsors" to "Sponsors (${summary.sponsorsFullyThankedCount}/${summary.sponsorsTotalCount})",
                "pickup" to "Pickup Shifts & Cash Recon"
            ).forEach { (id, lbl) ->
                val active = subTab == id
                SmallActionPill(
                    text = lbl,
                    containerColor = if (active) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (active) Pine950 else MaterialTheme.colorScheme.onSurface,
                    onClick = { subTab = id }
                )
            }
        }

        if (subTab == "compare") {
            TonalListTile {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FieldhouseSeason2Waves11To14Logic.FUNDRAISER_PRESET_TYPES.forEach { t ->
                        SmallActionPill(
                            text = t,
                            containerColor = if (newType == t) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = if (newType == t) Pine950 else MaterialTheme.colorScheme.onSurface,
                            onClick = { newType = t }
                        )
                    }
                }
                OutlinedTextField(
                    value = newLabel,
                    onValueChange = { newLabel = it },
                    label = { Text("Campaign Label (e.g., Winter Krispy Kreme)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newGross,
                        onValueChange = { newGross = it },
                        label = { Text("Gross ($)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = newCost,
                        onValueChange = { newCost = it },
                        label = { Text("Direct Cost ($)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                SmallActionPill(
                    text = "+ Add Campaign Row",
                    containerColor = Gold400,
                    contentColor = Pine950,
                    onClick = {
                        val row = Troop377FundraiserLedgerRowKt(
                            id = "t377-fr-${System.currentTimeMillis()}",
                            campaignType = newType,
                            campaignLabel = newLabel.trim().ifBlank { "$newType Fundraiser" },
                            grossReceiptsDollars = maxOf(0.0, newGross.toDoubleOrNull() ?: 0.0),
                            directCostsDollars = maxOf(0.0, newCost.toDoubleOrNull() ?: 0.0),
                            updatedAt = Instant.now().toString()
                        )
                        onUpdateSeason2Wave14(s2w14.copy(campaignRows = s2w14.campaignRows + row))
                        newLabel = ""
                        newGross = ""
                        newCost = ""
                    }
                )

                summary.evaluatedCampaigns.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${item.row.campaignLabel} (${item.row.campaignType})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            Text(
                                "Net $${"%.2f".format(item.netProfitDollars)} (${item.marginPct}% margin)",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldOkW1114
                            )
                        }
                        IconButton(
                            onClick = {
                                onUpdateSeason2Wave14(
                                    s2w14.copy(campaignRows = s2w14.campaignRows.filterNot { it.id == item.row.id })
                                )
                            }
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Remove")
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text(
                    "Council Unit Money-Earning Application (Form 34427) (${summary.form34427ChecksPassedCount}/5)",
                    style = MaterialTheme.typography.labelMedium,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                val app = s2w14.moneyEarningAppChecklist
                listOf(
                    "Chartered Org & Troop Committee Signed Off" to app.charteredOrgAndCommitteeApproved,
                    "Submitted to Hawk Mountain Council 14+ Days Prior" to app.submittedToCouncil14DaysPrior,
                    "Real Product/Service Value (No Cash Solicitation)" to app.productValueForPriceVerified,
                    "Zero Raffles, 50/50s, or Games of Chance" to app.noGamblingRafflesOrSolicitationVerified,
                    "2-Deep 21+ Adults & Dual-Adult Cash Custody" to app.twoDeepAndYouthSafetyPlanAttached
                ).forEachIndexed { idx, (lbl, chk) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = chk,
                            onCheckedChange = { v ->
                                val nextApp = when (idx) {
                                    0 -> app.copy(charteredOrgAndCommitteeApproved = v)
                                    1 -> app.copy(submittedToCouncil14DaysPrior = v)
                                    2 -> app.copy(productValueForPriceVerified = v)
                                    3 -> app.copy(noGamblingRafflesOrSolicitationVerified = v)
                                    else -> app.copy(twoDeepAndYouthSafetyPlanAttached = v)
                                }
                                onUpdateSeason2Wave14(s2w14.copy(moneyEarningAppChecklist = nextApp))
                            }
                        )
                        Text(lbl, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        if (subTab == "sponsors") {
            TonalListTile {
                OutlinedTextField(
                    value = newHostName,
                    onValueChange = { newHostName = it },
                    label = { Text("Business / Host Venue (e.g., Raymour & Flanigan)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newHostEvent,
                    onValueChange = { newHostEvent = it },
                    label = { Text("Hosted Event Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                SmallActionPill(
                    text = "+ Add Host Sponsor",
                    containerColor = Gold400,
                    contentColor = Pine950,
                    onClick = {
                        if (newHostName.isNotBlank()) {
                            val sp = Troop377SponsorStewardshipEntryKt(
                                id = "t377-sp-${System.currentTimeMillis()}",
                                businessOrHostName = newHostName.trim(),
                                hostedEventLabel = newHostEvent.trim().ifBlank { "Community Host" },
                                updatedAt = Instant.now().toString()
                            )
                            onUpdateSeason2Wave14(s2w14.copy(sponsorStewardshipRows = s2w14.sponsorStewardshipRows + sp))
                            newHostName = ""
                            newHostEvent = ""
                        }
                    }
                )

                s2w14.sponsorStewardshipRows.forEach { sp ->
                    Column {
                        Text("${sp.businessOrHostName} • ${sp.hostedEventLabel}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = sp.thankYouLetterSent,
                                onCheckedChange = { v ->
                                    val nowIso = Instant.now().toString()
                                    onUpdateSeason2Wave14(
                                        s2w14.copy(
                                            sponsorStewardshipRows = s2w14.sponsorStewardshipRows.map {
                                                if (it.id == sp.id) it.copy(thankYouLetterSent = v, updatedAt = nowIso) else it
                                            }
                                        )
                                    )
                                }
                            )
                            Text("Thank-You Sent", style = MaterialTheme.typography.labelSmall)
                            Spacer(Modifier.width(8.dp))
                            Checkbox(
                                checked = sp.certificatePresented,
                                onCheckedChange = { v ->
                                    val nowIso = Instant.now().toString()
                                    onUpdateSeason2Wave14(
                                        s2w14.copy(
                                            sponsorStewardshipRows = s2w14.sponsorStewardshipRows.map {
                                                if (it.id == sp.id) it.copy(certificatePresented = v, updatedAt = nowIso) else it
                                            }
                                        )
                                    )
                                }
                            )
                            Text("Certificate", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        if (subTab == "pickup") {
            val pk = s2w14.pickupDayLogistics
            val rc = s2w14.dayOfCashReconciliation
            TonalListTile {
                Text(
                    "Pickup Shifts (${summary.pickupAdultsAssignedCount}/5) & Table Supplies (${summary.pickupSuppliesPackedCount}/4)",
                    style = MaterialTheme.typography.labelLarge,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                pk.shiftAssignmentsByAdult.forEach { (adult, shift) ->
                    OutlinedTextField(
                        value = shift,
                        onValueChange = { v ->
                            onUpdateSeason2Wave14(
                                s2w14.copy(
                                    pickupDayLogistics = pk.copy(
                                        shiftAssignmentsByAdult = pk.shiftAssignmentsByAdult + (adult to v)
                                    )
                                )
                            )
                        },
                        label = { Text("$adult Shift / Bay") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                listOf(
                    "Folding Tables & Bay Signs Packed" to pk.foldingTablesAndSignsPacked,
                    "Locked Cash Box & Receipt Book Packed" to pk.cashBoxReceiptBookAndPensPacked,
                    "Printed Master Order Sheets & Highlighters" to pk.masterOrderSheetsAndHighlightersPacked,
                    "Gloves, Carry Bags & Sanitizer Packed" to pk.handSanitizerGlovesAndBagsPacked
                ).forEachIndexed { idx, (lbl, chk) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = chk,
                            onCheckedChange = { v ->
                                val nextPk = when (idx) {
                                    0 -> pk.copy(foldingTablesAndSignsPacked = v)
                                    1 -> pk.copy(cashBoxReceiptBookAndPensPacked = v)
                                    2 -> pk.copy(masterOrderSheetsAndHighlightersPacked = v)
                                    else -> pk.copy(handSanitizerGlovesAndBagsPacked = v)
                                }
                                onUpdateSeason2Wave14(s2w14.copy(pickupDayLogistics = nextPk))
                            }
                        )
                        Text(lbl, style = MaterialTheme.typography.bodySmall)
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text(
                    "Day-Of Extra Dozens/Bags & Unclaimed Reconciliation (${summary.remainingExtraUnitsCount} Extra Left)",
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldOkW1114,
                    fontWeight = FontWeight.ExtraBold
                )
                CounterRow("Extra Doz/Bags On Hand", rc.extraDozensOrBagsOnHandCount) { d ->
                    onUpdateSeason2Wave14(s2w14.copy(dayOfCashReconciliation = rc.copy(extraDozensOrBagsOnHandCount = maxOf(0, rc.extraDozensOrBagsOnHandCount + d))))
                }
                CounterRow("Extra Sold Day-Of", rc.extraUnitsSoldDayOfCount) { d ->
                    onUpdateSeason2Wave14(s2w14.copy(dayOfCashReconciliation = rc.copy(extraUnitsSoldDayOfCount = maxOf(0, rc.extraUnitsSoldDayOfCount + d))))
                }
                CounterRow("Unclaimed Preorders", rc.unclaimedPreordersCount) { d ->
                    onUpdateSeason2Wave14(s2w14.copy(dayOfCashReconciliation = rc.copy(unclaimedPreordersCount = maxOf(0, rc.unclaimedPreordersCount + d))))
                }
                OutlinedTextField(
                    value = rc.twoAdultDualCountInitialsNote,
                    onValueChange = { onUpdateSeason2Wave14(s2w14.copy(dayOfCashReconciliation = rc.copy(twoAdultDualCountInitialsNote = it))) },
                    label = { Text("Dual-Adult Cash Count Initials (e.g., CG + JS)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

// ============================================================================
// 5. 2027 YOUTH POR, LION/TIGER, RT STANDARDS & FORM 34427 REFEREE BENTO
// ============================================================================

@Composable
fun PatrolCubRtFundraising2027RefereeBentoCard(
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val rulings = FieldhouseSeason2Waves11To14Logic.PATROL_CUB_RT_FUNDRAISING_2027_RULINGS
    var selectedId by remember { mutableStateOf(rulings.first().id) }
    val active = rulings.firstOrNull { it.id == selectedId } ?: rulings.first()

    BentoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "2027 POR, BOR, LION/TIGER & FORM 34427 REFEREE",
                    style = MaterialTheme.typography.labelSmall,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    active.topicTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            SmallActionPill(
                text = "Copy",
                icon = Icons.Rounded.ContentCopy,
                onClick = {
                    val txt = buildString {
                        appendLine("${active.topicTitle.uppercase()} [${active.verdictBadge}]")
                        appendLine(active.ruleSummary)
                        active.fieldChecklist.forEach { appendLine("• $it") }
                        append("Source: ${active.citation}")
                    }
                    copyFieldClipW1114(context, active.waveBadge, txt)
                    onToast("Copied 2027 ruling: ${active.waveBadge}")
                }
            )
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            rulings.forEach { r ->
                val isSel = r.id == active.id
                SmallActionPill(
                    text = r.waveBadge,
                    containerColor = if (isSel) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (isSel) Pine950 else MaterialTheme.colorScheme.onSurface,
                    onClick = { selectedId = r.id }
                )
            }
        }

        TonalListTile {
            Text(
                active.verdictBadge,
                style = MaterialTheme.typography.labelMedium,
                color = EmeraldOkW1114,
                fontWeight = FontWeight.ExtraBold
            )
            Text(active.ruleSummary, style = MaterialTheme.typography.bodySmall)
            active.fieldChecklist.forEach { item ->
                Text("• $item", style = MaterialTheme.typography.labelSmall)
            }
            Text(
                active.citation,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
