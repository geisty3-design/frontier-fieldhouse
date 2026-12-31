package com.chadgeist.frontierfieldhouse.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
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
import com.chadgeist.frontierfieldhouse.util.FieldhouseWave10Logic
import java.time.Instant

private val EmeraldReadyW10 = Color(0xFF34D399)

private fun copyFieldClipW10(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

// ============================================================================
// 1. UNIT ANNUAL PROGRAM & THRIVING-UNIT CAPSTONE REVIEW
// ============================================================================

@Composable
fun UnitAnnualProgramCapstoneBentoCard(
    state: FieldhouseState,
    scopedUnitId: String? = null,
    onUpdateWave10: (Wave10OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val w10 = state.wave10Operations
    val summary = remember(state.units, w10.unitAnnualCapstoneByUnit) {
        FieldhouseWave10Logic.evaluatePortfolioAnnualCapstone(state)
    }
    val visibleRows = remember(summary.rows, scopedUnitId) {
        if (scopedUnitId != null) summary.rows.filter { it.unitId == scopedUnitId } else summary.rows
    }

    fun patchPlan(
        unitId: String,
        transform: (Wave10UnitAnnualCapstonePlanKt) -> Wave10UnitAnnualCapstonePlanKt
    ) {
        val existing = w10.unitAnnualCapstoneByUnit[unitId]
            ?: Wave10UnitAnnualCapstonePlanKt(unitId = unitId)
        onUpdateWave10(
            w10.copy(unitAnnualCapstoneByUnit = w10.unitAnnualCapstoneByUnit + (unitId to transform(existing)))
        )
    }

    BentoCard {
        Text(
            text = "ANNUAL PROGRAM PLANNING & UNIT HEALTH",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Annual Program Conference & Thriving-Unit Review",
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
                        color = if (row.isAnnualCapstoneComplete) EmeraldReadyW10 else Gold400
                    )
                    Text(
                        text = if (row.isAnnualCapstoneComplete) "Annual Plan Ready ✓"
                        else "${row.checksCompletedCount}/3 Annual Steps",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = "my.scouting (${row.enteredMetricsCount}/6): ${row.metricsSummaryLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FilterChip(
                    selected = row.plan.annualPlanningConferenceHeld,
                    onClick = {
                        patchPlan(row.unitId) {
                            it.copy(annualPlanningConferenceHeld = !it.annualPlanningConferenceHeld)
                        }
                    },
                    label = { Text("Annual Program Planning Conference Held", style = MaterialTheme.typography.labelSmall) }
                )
                FilterChip(
                    selected = row.plan.twelveMonthCalendarPublished,
                    onClick = {
                        patchPlan(row.unitId) {
                            it.copy(twelveMonthCalendarPublished = !it.twelveMonthCalendarPublished)
                        }
                    },
                    label = { Text("12-Month Family Calendar Published", style = MaterialTheme.typography.labelSmall) }
                )
                FilterChip(
                    selected = row.plan.unitSelfAssessmentReviewed,
                    onClick = {
                        patchPlan(row.unitId) {
                            it.copy(unitSelfAssessmentReviewed = !it.unitSelfAssessmentReviewed)
                        }
                    },
                    label = { Text("Collaborative Unit Self-Assessment Reviewed", style = MaterialTheme.typography.labelSmall) }
                )

                OutlinedTextField(
                    value = row.plan.topCapstoneStrengthNote,
                    onValueChange = { next -> patchPlan(row.unitId) { it.copy(topCapstoneStrengthNote = next) } },
                    label = { Text("Top Unit Strength to Celebrate") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = row.plan.nextYearPriorityFocusNote,
                    onValueChange = { next -> patchPlan(row.unitId) { it.copy(nextYearPriorityFocusNote = next) } },
                    label = { Text("Leader-Selected Next-Year Goal") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        SmallActionPill(
            text = "Copy Annual Program & Thriving-Unit Brief",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseWave10Logic.buildUnitAnnualCapstoneBrief(state, scopedUnitId)
                copyFieldClipW10(context, "Annual Program Brief", txt)
                onToast("Copied unit-safe Annual Program & Thriving-Unit Brief")
            }
        )
    }
}

// ============================================================================
// 2. COMMISSIONER YEAR-END SERVICE PORTFOLIO & CONTINUING-ED CAPSTONE
// ============================================================================

@Composable
fun CommissionerAnnualCapstoneBentoCard(
    state: FieldhouseState,
    onUpdateWave10: (Wave10OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val w10 = state.wave10Operations
    val cap = w10.commissionerAnnualCapstone
    val ev = remember(
        state.contacts,
        state.wave9Operations.unitTrainingAndCadenceByUnit,
        cap
    ) {
        FieldhouseWave10Logic.evaluateCommissionerAnnualCapstone(state)
    }

    fun patchCap(transform: (CommissionerAnnualServiceCapstoneKt) -> CommissionerAnnualServiceCapstoneKt) {
        onUpdateWave10(w10.copy(commissionerAnnualCapstone = transform(cap)))
    }

    BentoCard {
        Text(
            text = "COMMISSIONER SERVICE PORTFOLIO",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Year-End Service Portfolio & Continuing-Ed Review",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${ev.compactBadge} • Quarterly Cadence ${ev.quarterlyCadencePct}%",
            style = MaterialTheme.typography.bodySmall,
            color = if (ev.isYearEndCapstoneReady) EmeraldReadyW10 else MaterialTheme.colorScheme.onSurfaceVariant
        )

        FilterChip(
            selected = cap.continuingEdCompleted,
            onClick = { patchCap { it.copy(continuingEdCompleted = !it.continuingEdCompleted) } },
            label = { Text("Annual Continuing Education Completed (CCS / District Training)", style = MaterialTheme.typography.labelSmall) }
        )
        FilterChip(
            selected = cap.myScoutingAnnualSyncVerified,
            onClick = { patchCap { it.copy(myScoutingAnnualSyncVerified = !it.myScoutingAnnualSyncVerified) } },
            label = { Text("All Contacts Verified in my.scouting Commissioner Tools", style = MaterialTheme.typography.labelSmall) }
        )
        FilterChip(
            selected = cap.arrowheadOrExcellenceSubmitted,
            onClick = { patchCap { it.copy(arrowheadOrExcellenceSubmitted = !it.arrowheadOrExcellenceSubmitted) } },
            label = { Text("Award of Excellence / Arrowhead Honor Submitted to DC", style = MaterialTheme.typography.labelSmall) }
        )

        OutlinedTextField(
            value = cap.annualContinuingEdEventNote,
            onValueChange = { next -> patchCap { it.copy(annualContinuingEdEventNote = next) } },
            label = { Text("Continuing-Ed Course / Event Note") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = cap.nextScoutingYearFocusNote,
            onValueChange = { next -> patchCap { it.copy(nextScoutingYearFocusNote = next) } },
            label = { Text("Next Scouting Year Portfolio Focus") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        SmallActionPill(
            text = "Copy Year-End Portfolio Summary",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseWave10Logic.buildCommissionerAnnualCapstoneText(state)
                copyFieldClipW10(context, "Commissioner Portfolio", txt)
                onToast("Copied Commissioner Year-End Service Summary")
            }
        )
    }
}

// ============================================================================
// 3. FRONTIER ROUNDTABLE ANNUAL PROGRAM CALENDAR & THEME ARC PLANNER
// ============================================================================

@Composable
fun RtAnnualThemeCalendarBentoCard(
    state: FieldhouseState,
    onUpdateWave10: (Wave10OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val w10 = state.wave10Operations
    val ev = remember(w10.rtAnnualThemes, w10.rtAnnualCalendarPublishedToUnits) {
        FieldhouseWave10Logic.evaluateRtAnnualThemeCalendar(state)
    }

    var monthInput by remember { mutableStateOf("") }
    var themeInput by remember { mutableStateOf("") }
    var cubLeadInput by remember { mutableStateOf("") }
    var troopLeadInput by remember { mutableStateOf("") }

    BentoCard {
        Text(
            text = "2ND WEDNESDAY ANNUAL ARC • OLEY",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Roundtable Annual Program Calendar & Breakout Arc",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${ev.compactBadge} • Private commissioner huddle notes never exported",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        FilterChip(
            selected = w10.rtAnnualCalendarPublishedToUnits,
            onClick = {
                onUpdateWave10(
                    w10.copy(rtAnnualCalendarPublishedToUnits = !w10.rtAnnualCalendarPublishedToUnits)
                )
            },
            label = {
                Text(
                    if (w10.rtAnnualCalendarPublishedToUnits)
                        "✓ Annual Oley Roundtable Schedule Published to Units"
                    else
                        "Mark Annual Oley Roundtable Schedule Published to Units",
                    style = MaterialTheme.typography.labelSmall
                )
            }
        )

        OutlinedTextField(
            value = monthInput,
            onValueChange = { monthInput = it },
            label = { Text("Month (e.g., Sep 2027)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = themeInput,
            onValueChange = { themeInput = it },
            label = { Text("Core Roundtable Theme") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = cubLeadInput,
                onValueChange = { cubLeadInput = it },
                label = { Text("Cub Lead") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = troopLeadInput,
                onValueChange = { troopLeadInput = it },
                label = { Text("Troop Lead") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        SmallActionPill(
            text = "+ Add Monthly Roundtable Theme",
            onClick = {
                val m = monthInput.trim()
                val t = themeInput.trim()
                if (m.isNotEmpty() || t.isNotEmpty()) {
                    val slot = RtAnnualThemeSlotKt(
                        id = "rtt-${System.currentTimeMillis()}",
                        monthLabel = m.ifBlank { "Upcoming RT" },
                        coreTheme = t.ifBlank { "Roundtable Program Focus" },
                        cubBreakoutLead = cubLeadInput.trim(),
                        troopBreakoutLead = troopLeadInput.trim(),
                        confirmed = false,
                        updatedAt = Instant.now().toString()
                    )
                    onUpdateWave10(w10.copy(rtAnnualThemes = w10.rtAnnualThemes + slot))
                    monthInput = ""
                    themeInput = ""
                    cubLeadInput = ""
                    troopLeadInput = ""
                    onToast("Added ${slot.monthLabel} Roundtable theme")
                }
            }
        )

        w10.rtAnnualThemes.forEach { slot ->
            TonalListTile {
                Text(
                    text = "${slot.monthLabel} — ${slot.coreTheme}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Cub Lead: ${slot.cubBreakoutLead.ifBlank { "TBD" }} • Scouts BSA Lead: ${slot.troopBreakoutLead.ifBlank { "TBD" }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = slot.confirmed,
                        onClick = {
                            onUpdateWave10(
                                w10.copy(
                                    rtAnnualThemes = w10.rtAnnualThemes.map {
                                        if (it.id == slot.id) it.copy(
                                            confirmed = !it.confirmed,
                                            updatedAt = Instant.now().toString()
                                        ) else it
                                    }
                                )
                            )
                        },
                        label = { Text(if (slot.confirmed) "✓ Confirmed" else "Draft", style = MaterialTheme.typography.labelSmall) }
                    )
                    SmallActionPill(
                        text = "Remove",
                        onClick = {
                            onUpdateWave10(
                                w10.copy(rtAnnualThemes = w10.rtAnnualThemes.filterNot { it.id == slot.id })
                            )
                        }
                    )
                }
            }
        }

        SmallActionPill(
            text = "Copy Annual Roundtable Theme Schedule",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseWave10Logic.buildRtAnnualThemeScheduleText(state)
                copyFieldClipW10(context, "Annual RT Schedule", txt)
                onToast("Copied Frontier Roundtable Annual Theme Schedule")
            }
        )
    }
}

// ============================================================================
// 4. FRONTIER DISTRICT EVENT GEAR, TRACK & PERPETUAL TROPHY LOCKER
// ============================================================================

@Composable
fun DistrictEventGearLockerBentoCard(
    state: FieldhouseState,
    onUpdateWave10: (Wave10OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val w10 = state.wave10Operations
    val gl = w10.districtEventGearLocker
    val ev = remember(gl) { FieldhouseWave10Logic.evaluateDistrictEventGearLocker(state) }

    fun patchLocker(transform: (DistrictEventGearAndTrophyLockerKt) -> DistrictEventGearAndTrophyLockerKt) {
        onUpdateWave10(w10.copy(districtEventGearLocker = transform(gl)))
    }

    BentoCard {
        Text(
            text = "DISTRICT EQUIPMENT & PERPETUAL TROPHIES",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "District Event Gear, Track & Perpetual Trophy Locker",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = ev.compactBadge,
            style = MaterialTheme.typography.bodySmall,
            color = if (ev.isLockerVerified) EmeraldReadyW10 else MaterialTheme.colorScheme.onSurfaceVariant
        )

        FilterChip(
            selected = gl.klondikeSignsAndPolesStoredClean,
            onClick = { patchLocker { it.copy(klondikeSignsAndPolesStoredClean = !it.klondikeSignsAndPolesStoredClean) } },
            label = { Text("Klondike Signs, Boundary Poles & Flags Stored Dry", style = MaterialTheme.typography.labelSmall) }
        )
        FilterChip(
            selected = gl.firstAidManikinsAndKitsRestocked,
            onClick = { patchLocker { it.copy(firstAidManikinsAndKitsRestocked = !it.firstAidManikinsAndKitsRestocked) } },
            label = { Text("First Aid Meet Moulage Kits & Splints Restocked", style = MaterialTheme.typography.labelSmall) }
        )
        FilterChip(
            selected = gl.perpetualTrophiesEngravedAndReady,
            onClick = { patchLocker { it.copy(perpetualTrophiesEngravedAndReady = !it.perpetualTrophiesEngravedAndReady) } },
            label = { Text("Perpetual Trophies & Plaques Accounted For / Engraved", style = MaterialTheme.typography.labelSmall) }
        )

        OutlinedTextField(
            value = gl.storageCustodianAdult,
            onValueChange = { next -> patchLocker { it.copy(storageCustodianAdult = next) } },
            label = { Text("Adult Gear Custodian") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = gl.storageLocationNote,
            onValueChange = { next -> patchLocker { it.copy(storageLocationNote = next) } },
            label = { Text("Storage Locker / Shed Location") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = gl.pinewoodTrackAndTimerStatusNote,
            onValueChange = { next -> patchLocker { it.copy(pinewoodTrackAndTimerStatusNote = next) } },
            label = { Text("Track / Timer / PA System Note") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        SmallActionPill(
            text = "Copy District Gear & Trophy Inventory",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseWave10Logic.buildDistrictEventGearLockerText(state)
                copyFieldClipW10(context, "District Gear Locker", txt)
                onToast("Copied District Gear & Trophy Inventory Brief")
            }
        )
    }
}

// ============================================================================
// 5. TROOP 377F COURT OF HONOR & FAMILY RECOGNITION NIGHT PLANNER
// ============================================================================

@Composable
fun Troop377CourtOfHonorPlannerBentoCard(
    state: FieldhouseState,
    onUpdateWave10: (Wave10OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val w10 = state.wave10Operations
    val coh = w10.troop377CourtOfHonor
    val ev = remember(coh) { FieldhouseWave10Logic.evaluateTroop377CourtOfHonor(state) }

    fun patchCoh(transform: (Troop377CourtOfHonorPlanKt) -> Troop377CourtOfHonorPlanKt) {
        onUpdateWave10(w10.copy(troop377CourtOfHonor = transform(coh)))
    }

    BentoCard {
        Text(
            text = "TROOP 377F SPECIAL EVENTS & RECOGNITION",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Court of Honor & Family Recognition Night Planner",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${ev.compactBadge} • Aggregate award counts only (zero youth PII)",
            style = MaterialTheme.typography.bodySmall,
            color = if (ev.isCeremonyReady) EmeraldReadyW10 else MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = coh.courtOfHonorDate,
            onValueChange = { next -> patchCoh { it.copy(courtOfHonorDate = next) } },
            label = { Text("Court of Honor Date (YYYY-MM-DD)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Award Packets Packaged: ${coh.rankAndAwardPresentationsCount}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SmallActionPill(
                    text = "-1",
                    onClick = {
                        patchCoh {
                            it.copy(rankAndAwardPresentationsCount = maxOf(0, it.rankAndAwardPresentationsCount - 1))
                        }
                    }
                )
                SmallActionPill(
                    text = "+1",
                    onClick = {
                        patchCoh {
                            it.copy(rankAndAwardPresentationsCount = it.rankAndAwardPresentationsCount + 1)
                        }
                    }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FieldhouseWave10Logic.TROOP_377_SPECIAL_EVENT_CHAIRS.forEach { chair ->
                FilterChip(
                    selected = coh.eventChairAdult == chair,
                    onClick = { patchCoh { it.copy(eventChairAdult = chair) } },
                    label = { Text(chair, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        FilterChip(
            selected = coh.advancementReportAndCardsPurchased,
            onClick = { patchCoh { it.copy(advancementReportAndCardsPurchased = !it.advancementReportAndCardsPurchased) } },
            label = { Text("Scoutbook+ Advancement Report Filed & Patches Purchased", style = MaterialTheme.typography.labelSmall) }
        )
        FilterChip(
            selected = coh.youthEmceeAndFlagTeamRehearsed,
            onClick = { patchCoh { it.copy(youthEmceeAndFlagTeamRehearsed = !it.youthEmceeAndFlagTeamRehearsed) } },
            label = { Text("SPL Emcee Script, Candlelight & Color Guard Rehearsed", style = MaterialTheme.typography.labelSmall) }
        )
        FilterChip(
            selected = coh.refreshmentsAndProgramPrinted,
            onClick = { patchCoh { it.copy(refreshmentsAndProgramPrinted = !it.refreshmentsAndProgramPrinted) } },
            label = { Text("Printed Family Programs & Fellowship Refreshments Set", style = MaterialTheme.typography.labelSmall) }
        )

        SmallActionPill(
            text = "Copy Court of Honor Logistics Checklist",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseWave10Logic.buildTroop377CourtOfHonorText(state)
                copyFieldClipW10(context, "Court of Honor", txt)
                onToast("Copied Troop 377F Court of Honor Checklist")
            }
        )
    }
}

// ============================================================================
// 6. TROOP 377F HEALTH FORM (AHMR) ANNUAL EXPIRATION & PRIVACY BINDER AUDIT
// ============================================================================

@Composable
fun Troop377HealthBinderAuditBentoCard(
    state: FieldhouseState,
    onUpdateWave10: (Wave10OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val w10 = state.wave10Operations
    val hb = w10.troop377HealthBinder
    val ev = remember(hb) { FieldhouseWave10Logic.evaluateTroop377HealthBinder(state) }

    fun patchBinder(transform: (Troop377HealthFormBinderAuditKt) -> Troop377HealthFormBinderAuditKt) {
        onUpdateWave10(w10.copy(troop377HealthBinder = transform(hb)))
    }

    BentoCard {
        Text(
            text = "TROOP 377F MEDICAL READINESS & PRIVACY",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "AHMR Health-Form Binder & 60-Day Expiration Audit",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${ev.compactBadge} • Aggregate counts only (zero medical PII)",
            style = MaterialTheme.typography.bodySmall,
            color = if (ev.isBinderCompliant) EmeraldReadyW10 else MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Youth Current: ${hb.activeYouthFormsCurrentCount}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SmallActionPill(
                    text = "-1",
                    onClick = { patchBinder { it.copy(activeYouthFormsCurrentCount = maxOf(0, it.activeYouthFormsCurrentCount - 1)) } }
                )
                SmallActionPill(
                    text = "+1",
                    onClick = { patchBinder { it.copy(activeYouthFormsCurrentCount = it.activeYouthFormsCurrentCount + 1) } }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Adult Current: ${hb.activeAdultFormsCurrentCount}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SmallActionPill(
                    text = "-1",
                    onClick = { patchBinder { it.copy(activeAdultFormsCurrentCount = maxOf(0, it.activeAdultFormsCurrentCount - 1)) } }
                )
                SmallActionPill(
                    text = "+1",
                    onClick = { patchBinder { it.copy(activeAdultFormsCurrentCount = it.activeAdultFormsCurrentCount + 1) } }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Expiring <60d: ${hb.formsExpiringWithin60DaysCount}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Gold400
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SmallActionPill(
                    text = "-1",
                    onClick = { patchBinder { it.copy(formsExpiringWithin60DaysCount = maxOf(0, it.formsExpiringWithin60DaysCount - 1)) } }
                )
                SmallActionPill(
                    text = "+1",
                    onClick = { patchBinder { it.copy(formsExpiringWithin60DaysCount = it.formsExpiringWithin60DaysCount + 1) } }
                )
            }
        }

        OutlinedTextField(
            value = hb.medicalRecordsCoordinatorAdult,
            onValueChange = { next -> patchBinder { it.copy(medicalRecordsCoordinatorAdult = next) } },
            label = { Text("Adult Medical Records Coordinator") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        FilterChip(
            selected = hb.lockedPrivacyBinderVerified,
            onClick = { patchBinder { it.copy(lockedPrivacyBinderVerified = !it.lockedPrivacyBinderVerified) } },
            label = { Text("Locked / Controlled-Access Paper Binder Verified", style = MaterialTheme.typography.labelSmall) }
        )
        FilterChip(
            selected = hb.campoutFirstAidKitAndEpiCheck,
            onClick = { patchBinder { it.copy(campoutFirstAidKitAndEpiCheck = !it.campoutFirstAidKitAndEpiCheck) } },
            label = { Text("Troop First-Aid Kit & Emergency Medication Protocol Checked", style = MaterialTheme.typography.labelSmall) }
        )

        SmallActionPill(
            text = "Copy AHMR Binder & Privacy Audit",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseWave10Logic.buildTroop377HealthBinderText(state)
                copyFieldClipW10(context, "AHMR Binder Audit", txt)
                onToast("Copied Troop 377F AHMR Binder Audit")
            }
        )
    }
}

// ============================================================================
// 7. 2027 DIGITAL SAFETY, GTA 10.0, INTERFAITH, CAMP PRIVACY & CHARTER REFEREE
// ============================================================================

@Composable
fun InclusionAndRenewal2027RefereeBentoCard(
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedId by remember {
        mutableStateOf(FieldhouseWave10Logic.INCLUSION_AND_RENEWAL_2027_RULINGS.first().id)
    }
    val ruling = remember(selectedId) {
        FieldhouseWave10Logic.getInclusionAndRenewal2027Ruling(selectedId)
    }

    BentoCard {
        Text(
            text = "SAFEGUARDING, ACCOMMODATIONS & CHARTER RULES",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "2027 Digital Devices, Special Needs, Interfaith, Facilities & Charter Referee",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FieldhouseWave10Logic.INCLUSION_AND_RENEWAL_2027_RULINGS.forEach { item ->
                FilterChip(
                    selected = item.id == ruling.id,
                    onClick = { selectedId = item.id },
                    label = { Text(item.shortTitle, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        TonalListTile {
            Text(
                text = "${ruling.categoryLabel} • ${ruling.verdictBadge}",
                style = MaterialTheme.typography.labelSmall,
                color = Gold400,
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
            text = "Copy ${ruling.shortTitle} Ruling",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                copyFieldClipW10(context, ruling.shortTitle, "${ruling.leaderShareText} (${ruling.citation})")
                onToast("Copied ${ruling.shortTitle} ruling")
            }
        )
    }
}
