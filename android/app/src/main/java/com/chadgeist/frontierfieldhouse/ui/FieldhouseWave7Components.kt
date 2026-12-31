package com.chadgeist.frontierfieldhouse.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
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
import com.chadgeist.frontierfieldhouse.util.FieldhouseWave7Logic
import java.time.Instant
import java.util.Locale

private val EmeraldReadyW7 = Color(0xFF34D399)

private fun copyFieldClipW7(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

// ============================================================================
// 1. UNIT ADVANCEMENT, SCOUTBOOK PLUS & RECOGNITION RHYTHM
// ============================================================================

@Composable
fun UnitAdvancementAndScoutbookBentoCard(
    state: FieldhouseState,
    scopedUnitId: String? = null,
    onUpdateWave7: (Wave7OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val summary = remember(state.units, state.wave7Operations) {
        FieldhouseWave7Logic.evaluatePortfolioAdvancementRhythm(state)
    }
    val w7 = state.wave7Operations
    val visibleRows = remember(summary.rows, scopedUnitId) {
        if (scopedUnitId != null) summary.rows.filter { it.unitId == scopedUnitId } else summary.rows
    }

    fun patchPlan(
        unitId: String,
        transform: (Wave7UnitAdvancementAndCharterPlanKt) -> Wave7UnitAdvancementAndCharterPlanKt
    ) {
        val existing = w7.unitAdvancementAndCharterByUnit[unitId]
            ?: Wave7UnitAdvancementAndCharterPlanKt(unitId = unitId)
        onUpdateWave7(
            w7.copy(
                unitAdvancementAndCharterByUnit = w7.unitAdvancementAndCharterByUnit + (unitId to transform(existing))
            )
        )
    }

    BentoCard {
        Text(
            text = "ADVANCEMENT & YOUTH LEADERSHIP RHYTHM",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Scoutbook Plus, Recognition Cadence & Den Chiefs / PLC",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${summary.compactBadge} • Confidential coaching notes never exported",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        visibleRows.forEach { row ->
            TonalListTile {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = row.badgeLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (row.isAdvancementRhythmHealthy) EmeraldReadyW7 else Gold400
                    )
                    Text(
                        text = "Adv/Leadership: ${row.advancementMetricLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = row.plan.scoutbookPlusSynced,
                        onClick = {
                            patchPlan(row.unitId) { it.copy(scoutbookPlusSynced = !it.scoutbookPlusSynced) }
                        },
                        label = {
                            Text(
                                if (row.plan.scoutbookPlusSynced) "✓ Scoutbook+ Current" else "Verify Scoutbook+",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                    FilterChip(
                        selected = row.plan.youthLeadershipOrDenChiefActive,
                        onClick = {
                            patchPlan(row.unitId) {
                                it.copy(youthLeadershipOrDenChiefActive = !it.youthLeadershipOrDenChiefActive)
                            }
                        },
                        label = {
                            val label = if (row.program == "Pack") {
                                if (row.plan.youthLeadershipOrDenChiefActive) "✓ Den Chiefs Active" else "Den Chief Support"
                            } else {
                                if (row.plan.youthLeadershipOrDenChiefActive) "✓ PLC / ILST Active" else "PLC / ILST Check"
                            }
                            Text(label, style = MaterialTheme.typography.labelSmall)
                        }
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FieldhouseWave7Logic.RECOGNITION_CADENCE_OPTIONS.forEach { cadence ->
                        FilterChip(
                            selected = row.plan.recognitionCadenceStatus == cadence,
                            onClick = {
                                patchPlan(row.unitId) { it.copy(recognitionCadenceStatus = cadence) }
                            },
                            label = { Text(cadence, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = row.plan.nextCelebrationDate,
                    onValueChange = { next ->
                        patchPlan(row.unitId) { it.copy(nextCelebrationDate = next) }
                    },
                    label = { Text("Next Pack Night / Court of Honor (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = row.plan.advancementChairAdult,
                    onValueChange = { next ->
                        patchPlan(row.unitId) { it.copy(advancementChairAdult = next) }
                    },
                    label = { Text("Adult Advancement Chair") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        SmallActionPill(
            text = "Copy Advancement & Recognition Brief",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val brief = FieldhouseWave7Logic.buildUnitAdvancementCoachingBrief(state, scopedUnitId)
                copyFieldClipW7(context, "Advancement Brief", brief)
                onToast("Copied unit-safe Advancement & Recognition Coaching Brief")
            }
        )
    }
}

// ============================================================================
// 2. CHARTERED ORGANIZATION ANNUAL RELATIONSHIP & SCOUTING SUNDAY PLAN
// ============================================================================

@Composable
fun CharteredOrgStewardshipBentoCard(
    state: FieldhouseState,
    onUpdateWave7: (Wave7OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val summary = remember(state.units, state.wave7Operations) {
        FieldhouseWave7Logic.evaluatePortfolioCharterStewardship(state)
    }
    val w7 = state.wave7Operations

    fun patchPlan(
        unitId: String,
        transform: (Wave7UnitAdvancementAndCharterPlanKt) -> Wave7UnitAdvancementAndCharterPlanKt
    ) {
        val existing = w7.unitAdvancementAndCharterByUnit[unitId]
            ?: Wave7UnitAdvancementAndCharterPlanKt(unitId = unitId)
        onUpdateWave7(
            w7.copy(
                unitAdvancementAndCharterByUnit = w7.unitAdvancementAndCharterByUnit + (unitId to transform(existing))
            )
        )
    }

    BentoCard {
        Text(
            text = "CHARTER PARTNER & COR RELATIONSHIP",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Chartered Organization Stewardship & Scout Sunday Plan",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = summary.compactBadge,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        summary.rows.forEach { row ->
            TonalListTile {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = row.badgeLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (row.isCharterPartnerReady) EmeraldReadyW7 else Gold400
                    )
                    Text(
                        text = "${row.charteredOrgLabel} · COR: ${row.corNameLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = row.plan.annualReportPresentedToCharter,
                        onClick = {
                            patchPlan(row.unitId) {
                                it.copy(annualReportPresentedToCharter = !it.annualReportPresentedToCharter)
                            }
                        },
                        label = {
                            Text(
                                if (row.plan.annualReportPresentedToCharter) "✓ Annual Report Shared" else "Annual Report to COR",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                    FilterChip(
                        selected = row.plan.facilityWalkthroughVerified,
                        onClick = {
                            patchPlan(row.unitId) {
                                it.copy(facilityWalkthroughVerified = !it.facilityWalkthroughVerified)
                            }
                        },
                        label = {
                            Text(
                                if (row.plan.facilityWalkthroughVerified) "✓ Space Walkthrough" else "Verify Meeting Space",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                }

                OutlinedTextField(
                    value = row.plan.serviceOrScoutSundayDate,
                    onValueChange = { next ->
                        patchPlan(row.unitId) { it.copy(serviceOrScoutSundayDate = next) }
                    },
                    label = { Text("Scout Sunday / Service Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = row.plan.charterPartnerGratitudeNote,
                    onValueChange = { next ->
                        patchPlan(row.unitId) { it.copy(charterPartnerGratitudeNote = next) }
                    },
                    label = { Text("Charter Partner Stewardship Note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        SmallActionPill(
            text = "Copy Charter Partner Stewardship Summary",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseWave7Logic.buildCharterPartnerStewardshipSummaryText(state)
                copyFieldClipW7(context, "Charter Partner Summary", txt)
                onToast("Copied 6-Unit Charter Partner Stewardship Summary")
            }
        )
    }
}

// ============================================================================
// 3. 6:15 PM DISTRICT COMMISSIONER HUDDLE ACTION & ESCALATION TRACKER
// ============================================================================

@Composable
fun DcHuddleActionTrackerBentoCard(
    state: FieldhouseState,
    onUpdateWave7: (Wave7OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val w7 = state.wave7Operations
    val ev = remember(w7.dcHuddleActions) { FieldhouseWave7Logic.evaluateDcHuddleActions(state) }

    var draftOwner by remember { mutableStateOf("Chad Geist") }
    var draftTarget by remember { mutableStateOf("All Frontier") }
    var draftTopic by remember { mutableStateOf("") }
    var draftDue by remember { mutableStateOf("") }

    BentoCard {
        Text(
            text = "6:15 PM OLEY COMMISSIONER HUDDLE",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "DC & DE Huddle Action Tracker (Andy Rimby & Abby Wertman)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${ev.compactBadge} • Roster sync follow-ups & commissioner staff actions",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = w7.dcCouncilSyncWinsNote,
            onValueChange = { onUpdateWave7(w7.copy(dcCouncilSyncWinsNote = it)) },
            label = { Text("Roster / my.scouting Sync Items for Abby & Andy") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = w7.dcCalendarHeadsUpNote,
            onValueChange = { onUpdateWave7(w7.copy(dcCalendarHeadsUpNote = it)) },
            label = { Text("Upcoming Frontier Calendar Heads-Up") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        TonalListTile {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FieldhouseWave7Logic.DC_HUDDLE_OWNERS.forEach { owner ->
                    FilterChip(
                        selected = draftOwner == owner,
                        onClick = { draftOwner = owner },
                        label = { Text(owner, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FieldhouseWave7Logic.DC_HUDDLE_UNIT_TARGETS.forEach { code ->
                    FilterChip(
                        selected = draftTarget == code,
                        onClick = { draftTarget = code },
                        label = { Text(code, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            OutlinedTextField(
                value = draftTopic,
                onValueChange = { draftTopic = it },
                label = { Text("Action Item (no youth PII)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = draftDue,
                    onValueChange = { draftDue = it },
                    label = { Text("Due (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                SmallActionPill(
                    text = "+ Add",
                    icon = Icons.Rounded.Add,
                    containerColor = Gold400,
                    contentColor = Pine950,
                    onClick = {
                        if (draftTopic.isNotBlank()) {
                            val item = DcHuddleActionItemKt(
                                id = "dch-${System.currentTimeMillis()}",
                                owner = draftOwner,
                                targetUnitCode = draftTarget,
                                topicSummary = draftTopic.trim(),
                                dueDate = draftDue.trim(),
                                resolved = false,
                                updatedAt = Instant.now().toString()
                            )
                            onUpdateWave7(w7.copy(dcHuddleActions = listOf(item) + w7.dcHuddleActions))
                            draftTopic = ""
                            draftDue = ""
                            onToast("Added 6:15 PM DC huddle action")
                        }
                    }
                )
            }
        }

        w7.dcHuddleActions.forEach { item ->
            TonalListTile {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "[${item.targetUnitCode}] ${item.owner}: ${item.topicSummary}" +
                            if (item.dueDate.isNotBlank()) " (Due ${item.dueDate})" else "",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = if (item.resolved) EmeraldReadyW7 else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SmallActionPill(
                            text = if (item.resolved) "✓ Done" else "Resolve",
                            onClick = {
                                onUpdateWave7(
                                    w7.copy(
                                        dcHuddleActions = w7.dcHuddleActions.map {
                                            if (it.id == item.id) it.copy(
                                                resolved = !it.resolved,
                                                updatedAt = Instant.now().toString()
                                            ) else it
                                        }
                                    )
                                )
                            }
                        )
                        SmallActionPill(
                            text = "✕",
                            onClick = {
                                onUpdateWave7(
                                    w7.copy(
                                        dcHuddleActions = w7.dcHuddleActions.filterNot { it.id == item.id }
                                    )
                                )
                            }
                        )
                    }
                }
            }
        }

        SmallActionPill(
            text = "Copy 6:15 PM DC Huddle Action Summary",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseWave7Logic.buildDcHuddleActionSummaryText(state)
                copyFieldClipW7(context, "DC Huddle Summary", txt)
                onToast("Copied 6:15 PM DC Huddle Action Summary")
            }
        )
    }
}

// ============================================================================
// 4. DISTRICT EVENT POST-ACTION RETROSPECTIVE & NEXT-YEAR PLAYBOOK
// ============================================================================

@Composable
fun DistrictEventAfterActionPlaybookBentoCard(
    state: FieldhouseState,
    onUpdateWave7: (Wave7OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val w7 = state.wave7Operations
    val aar = w7.districtEventAfterAction
    val ev = remember(aar) { FieldhouseWave7Logic.evaluateDistrictEventAfterAction(state) }

    fun patchAar(transform: (DistrictEventAfterActionPlaybookKt) -> DistrictEventAfterActionPlaybookKt) {
        onUpdateWave7(w7.copy(districtEventAfterAction = transform(aar)))
    }

    BentoCard {
        Text(
            text = "FRONTIER DISTRICT ACTIVITIES PLAYBOOK",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "District Event After-Action Review & Next-Year Notes",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = ev.compactBadge,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = aar.eventTitle,
            onValueChange = { next -> patchAar { it.copy(eventTitle = next) } },
            label = { Text("Event Title (e.g. Frontier Klondike Derby)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        FilterChip(
            selected = aar.thankYouNotesSent,
            onClick = { patchAar { it.copy(thankYouNotesSent = !it.thankYouNotesSent) } },
            label = {
                Text(
                    if (aar.thankYouNotesSent) "✓ Host & Station Mayor Thank-Yous Sent"
                    else "Mark Host & Volunteer Thank-Yous Sent"
                )
            }
        )

        TonalListTile {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Patrols / Dens: ${aar.participatingPatrolsOrDensCount}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallActionPill(
                        text = "-1",
                        icon = Icons.Rounded.Remove,
                        onClick = {
                            patchAar {
                                it.copy(participatingPatrolsOrDensCount = maxOf(0, it.participatingPatrolsOrDensCount - 1))
                            }
                        }
                    )
                    SmallActionPill(
                        text = "+1",
                        icon = Icons.Rounded.Add,
                        onClick = {
                            patchAar {
                                it.copy(participatingPatrolsOrDensCount = it.participatingPatrolsOrDensCount + 1)
                            }
                        }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Registered Adult Staff: ${aar.registeredAdultVolunteersCount}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallActionPill(
                        text = "-1",
                        icon = Icons.Rounded.Remove,
                        onClick = {
                            patchAar {
                                it.copy(registeredAdultVolunteersCount = maxOf(0, it.registeredAdultVolunteersCount - 1))
                            }
                        }
                    )
                    SmallActionPill(
                        text = "+1",
                        icon = Icons.Rounded.Add,
                        onClick = {
                            patchAar {
                                it.copy(registeredAdultVolunteersCount = it.registeredAdultVolunteersCount + 1)
                            }
                        }
                    )
                }
            }
        }

        OutlinedTextField(
            value = aar.whatWorkedBestNote,
            onValueChange = { next -> patchAar { it.copy(whatWorkedBestNote = next) } },
            label = { Text("What Worked Best (Stations, Timing, Venue)") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = aar.fixForNextYearNote,
            onValueChange = { next -> patchAar { it.copy(fixForNextYearNote = next) } },
            label = { Text("Fix or Adjust for Next Year") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = aar.gearAndConsumablesRestockNote,
            onValueChange = { next -> patchAar { it.copy(gearAndConsumablesRestockNote = next) } },
            label = { Text("District Gear Bins & Consumables to Restock") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        SmallActionPill(
            text = "Copy District Event AAR Playbook",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseWave7Logic.buildDistrictEventAfterActionText(state)
                copyFieldClipW7(context, "District Event AAR", txt)
                onToast("Copied District Event After-Action Playbook")
            }
        )
    }
}

// ============================================================================
// 5. TROOP 377F SERVICE PROJECT & CONSERVATION HOURS LOG
// ============================================================================

@Composable
fun Troop377ServiceAndConservationBentoCard(
    state: FieldhouseState,
    onUpdateWave7: (Wave7OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val w7 = state.wave7Operations
    val summary = remember(w7.troop377ServiceProjects) {
        FieldhouseWave7Logic.evaluateTroop377ServiceHours(state)
    }

    var title by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var beneficiary by remember { mutableStateOf("") }
    var youthCount by remember { mutableIntStateOf(0) }
    var adultCount by remember { mutableIntStateOf(2) }
    var hoursPerPerson by remember { mutableDoubleStateOf(2.0) }
    var isConservation by remember { mutableStateOf(false) }
    var adultLead by remember { mutableStateOf("Chad Geist") }

    BentoCard {
        Text(
            text = "TROOP 377F GOOD TURN & CONSERVATION",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Service Project & Conservation Hours Log",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${summary.compactBadge} • Aggregate headcounts only (zero youth PII)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        TonalListTile {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Project Title (e.g. Trail Clearing)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = beneficiary,
                    onValueChange = { beneficiary = it },
                    label = { Text("Partner Org") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Youth: $youthCount", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallActionPill(text = "-1", onClick = { youthCount = maxOf(0, youthCount - 1) })
                    SmallActionPill(text = "+1", onClick = { youthCount += 1 })
                }
                Text("Adults: $adultCount", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallActionPill(text = "-1", onClick = { adultCount = maxOf(0, adultCount - 1) })
                    SmallActionPill(text = "+1", onClick = { adultCount += 1 })
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = String.format(Locale.US, "Hrs/Person: %.1f", hoursPerPerson),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallActionPill(text = "-0.5", onClick = { hoursPerPerson = maxOf(0.5, hoursPerPerson - 0.5) })
                    SmallActionPill(text = "+0.5", onClick = { hoursPerPerson += 0.5 })
                }
                FilterChip(
                    selected = isConservation,
                    onClick = { isConservation = !isConservation },
                    label = { Text(if (isConservation) "✓ Conservation" else "Community", style = MaterialTheme.typography.labelSmall) }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FieldhouseWave7Logic.TROOP_377_SERVICE_LEADS.forEach { lead ->
                    FilterChip(
                        selected = adultLead == lead,
                        onClick = { adultLead = lead },
                        label = { Text(lead, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            SmallActionPill(
                text = "+ Log Service Project",
                icon = Icons.Rounded.Add,
                containerColor = Gold400,
                contentColor = Pine950,
                onClick = {
                    if (title.isNotBlank()) {
                        val entry = Troop377ServiceProjectEntryKt(
                            id = "svc-${System.currentTimeMillis()}",
                            projectTitle = title.trim(),
                            serviceDate = date.trim(),
                            beneficiaryOrg = beneficiary.trim(),
                            youthCount = youthCount,
                            adultCount = adultCount,
                            hoursPerPerson = hoursPerPerson,
                            isConservation = isConservation,
                            adultLead = adultLead,
                            loggedInScoutbookPlus = false,
                            updatedAt = Instant.now().toString()
                        )
                        onUpdateWave7(
                            w7.copy(troop377ServiceProjects = listOf(entry) + w7.troop377ServiceProjects)
                        )
                        title = ""
                        beneficiary = ""
                        onToast("Logged Troop 377F service project")
                    }
                }
            )
        }

        w7.troop377ServiceProjects.forEach { p ->
            TonalListTile {
                val hrs = String.format(Locale.US, "%.1f", FieldhouseWave7Logic.computeProjectTotalHours(p))
                Text(
                    text = "${p.projectTitle}${if (p.isConservation) " [Conservation]" else ""} • $hrs hrs",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Gold400
                )
                Text(
                    text = "${p.serviceDate.ifBlank { "Date TBD" }} • ${p.youthCount}Y + ${p.adultCount}A • Lead: ${p.adultLead}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallActionPill(
                        text = if (p.loggedInScoutbookPlus) "✓ Scoutbook+" else "Mark Scoutbook+",
                        onClick = {
                            onUpdateWave7(
                                w7.copy(
                                    troop377ServiceProjects = w7.troop377ServiceProjects.map {
                                        if (it.id == p.id) it.copy(
                                            loggedInScoutbookPlus = !it.loggedInScoutbookPlus,
                                            updatedAt = Instant.now().toString()
                                        ) else it
                                    }
                                )
                            )
                        }
                    )
                    SmallActionPill(
                        text = "✕",
                        onClick = {
                            onUpdateWave7(
                                w7.copy(
                                    troop377ServiceProjects = w7.troop377ServiceProjects.filterNot { it.id == p.id }
                                )
                            )
                        }
                    )
                }
            }
        }

        SmallActionPill(
            text = "Copy Troop 377F Service Log",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseWave7Logic.buildTroop377ServiceSummaryText(state)
                copyFieldClipW7(context, "Troop 377F Service Log", txt)
                onToast("Copied Troop 377F Service & Conservation Summary")
            }
        )
    }
}

// ============================================================================
// 6. TROOP 377F CAMPOUT MEAL, STOVE FUEL & ALLERGY SAFETY MATRIX
// ============================================================================

@Composable
fun Troop377CommissaryAndFuelSafetyBentoCard(
    state: FieldhouseState,
    onUpdateWave7: (Wave7OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val w7 = state.wave7Operations
    val comm = w7.troop377CommissarySafety
    val ev = remember(comm) { FieldhouseWave7Logic.evaluateTroop377CommissarySafety(state) }

    fun patchComm(transform: (Troop377CampoutCommissarySafetyKt) -> Troop377CampoutCommissarySafetyKt) {
        onUpdateWave7(w7.copy(troop377CommissarySafety = transform(comm)))
    }

    BentoCard {
        Text(
            text = "TROOP 377F PATROL COMMISSARY & GTSS FUEL SAFETY",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Campout Meal Plans, Stove Fuel & Dietary Safety Check",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${ev.compactBadge} • Aggregate dietary controls only (zero youth medical PII)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        TonalListTile {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Active Patrol Menus: ${comm.activePatrolMenusCount}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallActionPill(
                        text = "-1",
                        onClick = { patchComm { it.copy(activePatrolMenusCount = maxOf(0, it.activePatrolMenusCount - 1)) } }
                    )
                    SmallActionPill(
                        text = "+1",
                        onClick = { patchComm { it.copy(activePatrolMenusCount = it.activePatrolMenusCount + 1) } }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Menus & Duty Rosters Checked: ${comm.menusAndDutyRostersVerifiedCount}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallActionPill(
                        text = "-1",
                        onClick = {
                            patchComm {
                                it.copy(menusAndDutyRostersVerifiedCount = maxOf(0, it.menusAndDutyRostersVerifiedCount - 1))
                            }
                        }
                    )
                    SmallActionPill(
                        text = "+1",
                        onClick = {
                            patchComm {
                                it.copy(menusAndDutyRostersVerifiedCount = it.menusAndDutyRostersVerifiedCount + 1)
                            }
                        }
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = comm.allergyAndDietaryControlsConfirmed,
                onClick = {
                    patchComm { it.copy(allergyAndDietaryControlsConfirmed = !it.allergyAndDietaryControlsConfirmed) }
                },
                label = {
                    Text(
                        if (comm.allergyAndDietaryControlsConfirmed) "✓ Dietary Controls" else "Confirm Dietary",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            )
            FilterChip(
                selected = comm.adultLiquidFuelSupervisionVerified,
                onClick = {
                    patchComm { it.copy(adultLiquidFuelSupervisionVerified = !it.adultLiquidFuelSupervisionVerified) }
                },
                label = {
                    Text(
                        if (comm.adultLiquidFuelSupervisionVerified) "✓ Stove/Fuel Supervised" else "Verify Stove/Fuel",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            )
            FilterChip(
                selected = comm.bearBagOrCritterLockConfirmed,
                onClick = {
                    patchComm { it.copy(bearBagOrCritterLockConfirmed = !it.bearBagOrCritterLockConfirmed) }
                },
                label = {
                    Text(
                        if (comm.bearBagOrCritterLockConfirmed) "✓ Bear-Bag & Sump" else "Confirm Bear-Bag",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            )
        }

        OutlinedTextField(
            value = comm.grubmasterAdultAdvisor,
            onValueChange = { next -> patchComm { it.copy(grubmasterAdultAdvisor = next) } },
            label = { Text("Adult ASM Commissary Advisor") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = comm.waterAndFuelReservesNote,
            onValueChange = { next -> patchComm { it.copy(waterAndFuelReservesNote = next) } },
            label = { Text("Potable Water Jugs & Stove Fuel Count") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        SmallActionPill(
            text = "Copy Campout Commissary & Fuel Brief",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseWave7Logic.buildTroop377CommissaryBriefText(state)
                copyFieldClipW7(context, "Troop 377F Commissary Brief", txt)
                onToast("Copied Troop 377F Campout Commissary & Fuel Safety Brief")
            }
        )
    }
}

// ============================================================================
// 7. 2027 OUTDOOR HAZARDS, AQUATICS, RANGE, TOOLS & FUELS REFEREE
// ============================================================================

@Composable
fun OutdoorHazards2027RefereeBentoCard(
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedId by remember {
        mutableStateOf(FieldhouseWave7Logic.OUTDOOR_HAZARDS_2027_RULINGS.first().id)
    }
    val ruling = remember(selectedId) {
        FieldhouseWave7Logic.getOutdoorHazards2027Ruling(selectedId)
    }

    BentoCard {
        Text(
            text = "2027 GUIDE TO SAFE SCOUTING FIELD REFEREE",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Aquatics, Chemical Fuels, Range Sports, Tools & Prohibited Gear",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FieldhouseWave7Logic.OUTDOOR_HAZARDS_2027_RULINGS.forEach { item ->
                FilterChip(
                    selected = selectedId == item.id,
                    onClick = { selectedId = item.id },
                    label = { Text(item.shortTitle, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        TonalListTile {
            Text(
                text = "${ruling.categoryLabel} • ${ruling.verdictBadge}",
                style = MaterialTheme.typography.labelMedium,
                color = EmeraldReadyW7,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = ruling.rulingSummary,
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "Citation: ${ruling.citation}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SmallActionPill(
            text = "Copy GTSS Ruling",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                copyFieldClipW7(
                    context,
                    ruling.shortTitle,
                    "${ruling.leaderShareText}\n(${ruling.citation})"
                )
                onToast("Copied \"${ruling.shortTitle}\" GTSS ruling")
            }
        )
    }
}
