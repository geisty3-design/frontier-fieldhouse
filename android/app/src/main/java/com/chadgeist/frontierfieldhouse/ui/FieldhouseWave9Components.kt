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
import com.chadgeist.frontierfieldhouse.util.FieldhouseWave5Logic
import com.chadgeist.frontierfieldhouse.util.FieldhouseWave9Logic

private val EmeraldReadyW9 = Color(0xFF34D399)

private fun copyFieldClipW9(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

// ============================================================================
// 1. ADULT POSITION-TRAINED (100% DIRECT-CONTACT) & SAFEGUARDING CURRENCY
// ============================================================================

@Composable
fun UnitAdultTrainingAndSafeguardingBentoCard(
    state: FieldhouseState,
    scopedUnitId: String? = null,
    onUpdateWave9: (Wave9OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val w9 = state.wave9Operations
    val summary = remember(state.units, w9.unitTrainingAndCadenceByUnit) {
        FieldhouseWave9Logic.evaluatePortfolioAdultTraining(state)
    }
    val visibleRows = remember(summary.rows, scopedUnitId) {
        if (scopedUnitId != null) summary.rows.filter { it.unitId == scopedUnitId } else summary.rows
    }

    fun patchPlan(
        unitId: String,
        transform: (Wave9UnitAdultTrainingAndCadencePlanKt) -> Wave9UnitAdultTrainingAndCadencePlanKt
    ) {
        val existing = w9.unitTrainingAndCadenceByUnit[unitId]
            ?: Wave9UnitAdultTrainingAndCadencePlanKt(unitId = unitId)
        onUpdateWave9(
            w9.copy(unitTrainingAndCadenceByUnit = w9.unitTrainingAndCadenceByUnit + (unitId to transform(existing)))
        )
    }

    BentoCard {
        Text(
            text = "ADULT LEADER TRAINING & SAFEGUARDING",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Position-Trained (100% Direct-Contact) & SAFEguarding Tracker",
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
                        color = if (row.isFullyTrainedAndSafeguarded) EmeraldReadyW9 else Gold400
                    )
                    Text(
                        text = "my.scouting: ${row.trainingMetricLabel} • Gap: ${row.untrainedDirectContactGap}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Direct: ${row.plan.directContactLeadersCount}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                        SmallActionPill(
                            text = "-1",
                            onClick = {
                                patchPlan(row.unitId) {
                                    it.copy(directContactLeadersCount = maxOf(0, it.directContactLeadersCount - 1))
                                }
                            }
                        )
                        SmallActionPill(
                            text = "+1",
                            onClick = {
                                patchPlan(row.unitId) {
                                    it.copy(directContactLeadersCount = it.directContactLeadersCount + 1)
                                }
                            }
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Trained: ${row.plan.positionTrainedLeadersCount}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                        SmallActionPill(
                            text = "-1",
                            onClick = {
                                patchPlan(row.unitId) {
                                    it.copy(positionTrainedLeadersCount = maxOf(0, it.positionTrainedLeadersCount - 1))
                                }
                            }
                        )
                        SmallActionPill(
                            text = "+1",
                            onClick = {
                                patchPlan(row.unitId) {
                                    it.copy(positionTrainedLeadersCount = it.positionTrainedLeadersCount + 1)
                                }
                            }
                        )
                    }
                }

                FilterChip(
                    selected = row.plan.allAdultsSafeguardingCurrent,
                    onClick = {
                        patchPlan(row.unitId) {
                            it.copy(allAdultsSafeguardingCurrent = !it.allAdultsSafeguardingCurrent)
                        }
                    },
                    label = {
                        Text(
                            if (row.plan.allAdultsSafeguardingCurrent)
                                "✓ All Registered Adults Current on SAFEguarding / YPT"
                            else
                                "Verify All Registered Adults Current on SAFEguarding / YPT",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                )

                OutlinedTextField(
                    value = row.plan.unitTrainingChairAdult,
                    onValueChange = { next -> patchPlan(row.unitId) { it.copy(unitTrainingChairAdult = next) } },
                    label = { Text("Unit Training Chair (adult)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = row.plan.nextTrainingTargetNote,
                    onValueChange = { next -> patchPlan(row.unitId) { it.copy(nextTrainingTargetNote = next) } },
                    label = { Text("Next Course Target (BALOO / IOLS / modules)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        SmallActionPill(
            text = "Copy Adult Training & SAFEguarding Brief",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseWave9Logic.buildUnitAdultTrainingBrief(state, scopedUnitId)
                copyFieldClipW9(context, "Adult Training Brief", txt)
                onToast("Copied unit-safe Adult Training & SAFEguarding Brief")
            }
        )
    }
}

// ============================================================================
// 2. COMMISSIONER QUARTERLY SERVICE CADENCE (Q1–Q4 CHECKPOINTS)
// ============================================================================

@Composable
fun QuarterlyCommissionerCadenceBentoCard(
    state: FieldhouseState,
    onUpdateWave9: (Wave9OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val w9 = state.wave9Operations
    val summary = remember(w9.unitTrainingAndCadenceByUnit) {
        FieldhouseWave9Logic.evaluateQuarterlyCommissionerCadence(state)
    }

    fun patchPlan(
        unitId: String,
        transform: (Wave9UnitAdultTrainingAndCadencePlanKt) -> Wave9UnitAdultTrainingAndCadencePlanKt
    ) {
        val existing = w9.unitTrainingAndCadenceByUnit[unitId]
            ?: Wave9UnitAdultTrainingAndCadencePlanKt(unitId = unitId)
        onUpdateWave9(
            w9.copy(unitTrainingAndCadenceByUnit = w9.unitTrainingAndCadenceByUnit + (unitId to transform(existing)))
        )
    }

    BentoCard {
        Text(
            text = "ANNUAL SERVICE RHYTHM",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Quarterly Commissioner Cadence (Q1–Q4 Checkpoints)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${summary.compactBadge} • ${summary.unitsAllFourQuartersCount}/6 units all 4 quarters",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.forEach { spec ->
            val p = w9.unitTrainingAndCadenceByUnit[spec.unitId]
                ?: Wave9UnitAdultTrainingAndCadencePlanKt(unitId = spec.unitId)
            TonalListTile {
                Text(
                    text = spec.badgeLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Gold400
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = p.q1AssessmentLogged,
                        onClick = { patchPlan(spec.unitId) { it.copy(q1AssessmentLogged = !it.q1AssessmentLogged) } },
                        label = { Text("Q1 Assessment", style = MaterialTheme.typography.labelSmall) }
                    )
                    FilterChip(
                        selected = p.q2SummerProgramCheck,
                        onClick = { patchPlan(spec.unitId) { it.copy(q2SummerProgramCheck = !it.q2SummerProgramCheck) } },
                        label = { Text("Q2 Summer Plan", style = MaterialTheme.typography.labelSmall) }
                    )
                    FilterChip(
                        selected = p.q3FallJoinBudgetCheck,
                        onClick = { patchPlan(spec.unitId) { it.copy(q3FallJoinBudgetCheck = !it.q3FallJoinBudgetCheck) } },
                        label = { Text("Q3 Fall Join/Budget", style = MaterialTheme.typography.labelSmall) }
                    )
                    FilterChip(
                        selected = p.q4RenewalKey3Check,
                        onClick = { patchPlan(spec.unitId) { it.copy(q4RenewalKey3Check = !it.q4RenewalKey3Check) } },
                        label = { Text("Q4 Renewal/Key 3", style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        SmallActionPill(
            text = "Copy Quarterly Cadence Summary",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseWave9Logic.buildQuarterlyCadenceSummaryText(state)
                copyFieldClipW9(context, "Quarterly Cadence", txt)
                onToast("Copied Quarterly Service Cadence Summary for Andy Rimby")
            }
        )
    }
}

// ============================================================================
// 3. FRONTIER 44-UNIT DISTRICT TRIAGE & UC RECRUITING NOTEBOARD
// ============================================================================

@Composable
fun Frontier44DistrictTriageBentoCard(
    state: FieldhouseState,
    onUpdateWave9: (Wave9OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val w9 = state.wave9Operations
    val triage = w9.frontier44Triage
    val ev = remember(triage) { FieldhouseWave9Logic.evaluateFrontier44Triage(state) }

    fun patchTriage(transform: (Frontier44TriageNoteboardKt) -> Frontier44TriageNoteboardKt) {
        onUpdateWave9(w9.copy(frontier44Triage = transform(triage)))
    }

    BentoCard {
        Text(
            text = "FRONTIER DISTRICT (05) STAFF COVERAGE",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "44-Unit District Triage & Commissioner Recruiting Noteboard",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = ev.compactBadge,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Prospective UC Recruits: ${triage.openCommissionerRecruitsCount}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SmallActionPill(
                    text = "-1",
                    onClick = {
                        patchTriage {
                            it.copy(openCommissionerRecruitsCount = maxOf(0, it.openCommissionerRecruitsCount - 1))
                        }
                    }
                )
                SmallActionPill(
                    text = "+1",
                    onClick = {
                        patchTriage {
                            it.copy(openCommissionerRecruitsCount = it.openCommissionerRecruitsCount + 1)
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
            FieldhouseWave9Logic.FRONTIER_44_UNIT_CODES.forEach { code ->
                val selected = triage.priorityUnitCodes.contains(code)
                FilterChip(
                    selected = selected,
                    onClick = {
                        patchTriage { cur ->
                            val next = if (selected) cur.priorityUnitCodes.filterNot { it == code }
                            else cur.priorityUnitCodes + code
                            cur.copy(priorityUnitCodes = next)
                        }
                    },
                    label = { Text(code, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        OutlinedTextField(
            value = triage.districtMembershipRallyNote,
            onValueChange = { next -> patchTriage { it.copy(districtMembershipRallyNote = next) } },
            label = { Text("District Membership / Unit Rally Note") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = triage.nextDistrictKey3BriefNote,
            onValueChange = { next -> patchTriage { it.copy(nextDistrictKey3BriefNote = next) } },
            label = { Text("Next District Key-3 Agenda Note (Andy & Abby)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        SmallActionPill(
            text = "Copy 44-Unit Triage Brief",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseWave9Logic.buildFrontier44TriageText(state)
                copyFieldClipW9(context, "Frontier 44 Triage", txt)
                onToast("Copied Frontier 44-Unit Triage Brief")
            }
        )
    }
}

// ============================================================================
// 4. DISTRICT EVENT HQ GATE CHECK-IN, RADIO COMMS & LOST-PERSON PROTOCOL
// ============================================================================

@Composable
fun DistrictEventGateAndCommsBentoCard(
    state: FieldhouseState,
    onUpdateWave9: (Wave9OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val w9 = state.wave9Operations
    val gate = w9.districtEventCommsAndGate
    val ev = remember(gate) { FieldhouseWave9Logic.evaluateDistrictEventCommsAndGate(state) }

    fun patchGate(transform: (DistrictEventCommsAndGatePlanKt) -> DistrictEventCommsAndGatePlanKt) {
        onUpdateWave9(w9.copy(districtEventCommsAndGate = transform(gate)))
    }

    BentoCard {
        Text(
            text = "EVENT COMMAND POST & COMMS",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "HQ Gate Check-In, Radio Channel & Lost-Person Protocol",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${ev.compactBadge} • Still On Course: ${ev.unitsStillOnCourse}",
            style = MaterialTheme.typography.bodySmall,
            color = if (ev.isGateAndCommsCleared) EmeraldReadyW9 else MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Units In: ${gate.unitsCheckedInCount}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
                SmallActionPill(
                    text = "-1",
                    onClick = { patchGate { it.copy(unitsCheckedInCount = maxOf(0, it.unitsCheckedInCount - 1)) } }
                )
                SmallActionPill(
                    text = "+1",
                    onClick = { patchGate { it.copy(unitsCheckedInCount = it.unitsCheckedInCount + 1) } }
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Out Clean: ${gate.unitsCheckedOutCleanCount}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
                SmallActionPill(
                    text = "-1",
                    onClick = { patchGate { it.copy(unitsCheckedOutCleanCount = maxOf(0, it.unitsCheckedOutCleanCount - 1)) } }
                )
                SmallActionPill(
                    text = "+1",
                    onClick = { patchGate { it.copy(unitsCheckedOutCleanCount = it.unitsCheckedOutCleanCount + 1) } }
                )
            }
        }

        OutlinedTextField(
            value = gate.checkInTableOpenTime,
            onValueChange = { next -> patchGate { it.copy(checkInTableOpenTime = next) } },
            label = { Text("HQ Check-In Open Time (e.g., 7:30 AM)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = gate.gateRegistrarAdult,
            onValueChange = { next -> patchGate { it.copy(gateRegistrarAdult = next) } },
            label = { Text("HQ Gate Registrar (adult lead)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = gate.primaryFrsGmrsChannelNote,
            onValueChange = { next -> patchGate { it.copy(primaryFrsGmrsChannelNote = next) } },
            label = { Text("Primary FRS/GMRS Radio Channel") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = gate.cellDeadZoneBackupNote,
            onValueChange = { next -> patchGate { it.copy(cellDeadZoneBackupNote = next) } },
            label = { Text("Cell Dead-Zone Runner / HQ Cabin Backup") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        FilterChip(
            selected = gate.lostPersonProtocolBriefedToStaff,
            onClick = { patchGate { it.copy(lostPersonProtocolBriefedToStaff = !it.lostPersonProtocolBriefedToStaff) } },
            label = {
                Text(
                    if (gate.lostPersonProtocolBriefedToStaff)
                        "✓ Lost-Person & Missing-Buddy Stop-Course Protocol Briefed"
                    else
                        "Brief Lost-Person & Missing-Buddy Stop-Course Protocol",
                    style = MaterialTheme.typography.labelSmall
                )
            }
        )

        SmallActionPill(
            text = "Copy HQ Gate & Radio Comms Brief",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseWave9Logic.buildDistrictEventGateBriefText(state)
                copyFieldClipW9(context, "HQ Gate & Comms", txt)
                onToast("Copied Event HQ Gate & Radio Protocol Brief")
            }
        )
    }
}

// ============================================================================
// 5. TROOP 377F EQUIPMENT TRAILER, HITCH & ANNUAL INSPECTION READINESS
// ============================================================================

@Composable
fun Troop377TrailerSafetyBentoCard(
    state: FieldhouseState,
    onUpdateWave9: (Wave9OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val w9 = state.wave9Operations
    val tr = w9.troop377TrailerSafety
    val ev = remember(tr) { FieldhouseWave9Logic.evaluateTroop377TrailerSafety(state) }

    fun patchTrailer(transform: (Troop377TrailerSafetyReadinessKt) -> Troop377TrailerSafetyReadinessKt) {
        onUpdateWave9(w9.copy(troop377TrailerSafety = transform(tr)))
    }

    BentoCard {
        Text(
            text = "TROOP 377F QUARTERMASTER & TRANSPORT",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Equipment Trailer, Hitch & Inspection Readiness",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = ev.compactBadge,
            style = MaterialTheme.typography.bodySmall,
            color = if (ev.isRoadReady) EmeraldReadyW9 else MaterialTheme.colorScheme.onSurfaceVariant
        )

        FilterChip(
            selected = tr.registrationAndPlateCurrent,
            onClick = { patchTrailer { it.copy(registrationAndPlateCurrent = !it.registrationAndPlateCurrent) } },
            label = { Text("Registration Card & License Plate Current", style = MaterialTheme.typography.labelSmall) }
        )
        FilterChip(
            selected = tr.tiresBearingsAndSpareVerified,
            onClick = { patchTrailer { it.copy(tiresBearingsAndSpareVerified = !it.tiresBearingsAndSpareVerified) } },
            label = { Text("Tire PSI, Bearings, Jack & Spare Verified", style = MaterialTheme.typography.labelSmall) }
        )
        FilterChip(
            selected = tr.lightsBreakawayAndChainsChecked,
            onClick = { patchTrailer { it.copy(lightsBreakawayAndChainsChecked = !it.lightsBreakawayAndChainsChecked) } },
            label = { Text("Brake/Turn Lights & Crossed Chains Checked", style = MaterialTheme.typography.labelSmall) }
        )
        FilterChip(
            selected = tr.fireExtinguisherAndFirstAidInTrailer,
            onClick = { patchTrailer { it.copy(fireExtinguisherAndFirstAidInTrailer = !it.fireExtinguisherAndFirstAidInTrailer) } },
            label = { Text("Extinguisher, Wheel Chocks & First Aid Aboard", style = MaterialTheme.typography.labelSmall) }
        )

        OutlinedTextField(
            value = tr.paInspectionExpirationMonth,
            onValueChange = { next -> patchTrailer { it.copy(paInspectionExpirationMonth = next) } },
            label = { Text("PA Sticker / Registration Expiration") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = tr.approvedTowDriversNote,
            onValueChange = { next -> patchTrailer { it.copy(approvedTowDriversNote = next) } },
            label = { Text("Approved Adult Tow Drivers") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = tr.trailerStorageLocationNote,
            onValueChange = { next -> patchTrailer { it.copy(trailerStorageLocationNote = next) } },
            label = { Text("Storage Spot / Hitch Lock Note") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        SmallActionPill(
            text = "Copy Trailer Pre-Trip Safety Checklist",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseWave9Logic.buildTroop377TrailerSafetyText(state)
                copyFieldClipW9(context, "Trailer Safety", txt)
                onToast("Copied Troop 377F Trailer Pre-Trip Checklist")
            }
        )
    }
}

// ============================================================================
// 6. TROOP 377F EAGLE SERVICE WORKDAY COMMITTEE & TOOL-SAFETY SUPPORT
// ============================================================================

@Composable
fun Troop377EagleWorkdaySupportBentoCard(
    state: FieldhouseState,
    onUpdateWave9: (Wave9OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val w9 = state.wave9Operations
    val eg = w9.troop377EagleSupport
    val ev = remember(eg) { FieldhouseWave9Logic.evaluateTroop377EagleSupport(state) }

    fun patchEagle(transform: (Troop377EagleWorkdaySupportKt) -> Troop377EagleWorkdaySupportKt) {
        onUpdateWave9(w9.copy(troop377EagleSupport = transform(eg)))
    }

    BentoCard {
        Text(
            text = "TROOP 377F LIFE-TO-EAGLE ADULT SUPPORT",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Eagle Service Workday Committee & Tool-Safety Support",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${ev.compactBadge} • Aggregate project counts only (zero youth PII)",
            style = MaterialTheme.typography.bodySmall,
            color = if (ev.isWorkdaySafetyReady) EmeraldReadyW9 else MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Workdays: ${eg.activeEagleWorkdaysCount}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
                SmallActionPill(
                    text = "-1",
                    onClick = { patchEagle { it.copy(activeEagleWorkdaysCount = maxOf(0, it.activeEagleWorkdaysCount - 1)) } }
                )
                SmallActionPill(
                    text = "+1",
                    onClick = { patchEagle { it.copy(activeEagleWorkdaysCount = it.activeEagleWorkdaysCount + 1) } }
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Reviews: ${eg.committeeProposalReviewsCount}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
                SmallActionPill(
                    text = "-1",
                    onClick = { patchEagle { it.copy(committeeProposalReviewsCount = maxOf(0, it.committeeProposalReviewsCount - 1)) } }
                )
                SmallActionPill(
                    text = "+1",
                    onClick = { patchEagle { it.copy(committeeProposalReviewsCount = it.committeeProposalReviewsCount + 1) } }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FieldhouseWave9Logic.TROOP_377_EAGLE_SUPPORT_LEADS.forEach { lead ->
                FilterChip(
                    selected = eg.eagleAdvisorAdultLead == lead,
                    onClick = { patchEagle { it.copy(eagleAdvisorAdultLead = lead) } },
                    label = { Text(lead, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        FilterChip(
            selected = eg.fundraisingAppRulesBriefed,
            onClick = { patchEagle { it.copy(fundraisingAppRulesBriefed = !it.fundraisingAppRulesBriefed) } },
            label = { Text("Fundraising Application Rules Briefed (GTA 9.0.2.10)", style = MaterialTheme.typography.labelSmall) }
        )
        FilterChip(
            selected = eg.toolSafetyAdultSupervisorAssigned,
            onClick = { patchEagle { it.copy(toolSafetyAdultSupervisorAssigned = !it.toolSafetyAdultSupervisorAssigned) } },
            label = { Text("Two-Deep & Age-Graded Power Tool Supervisor Assigned", style = MaterialTheme.typography.labelSmall) }
        )
        FilterChip(
            selected = eg.beneficiarySignoffReminderShared,
            onClick = { patchEagle { it.copy(beneficiarySignoffReminderShared = !it.beneficiarySignoffReminderShared) } },
            label = { Text("Beneficiary & Unit Leader Final Sign-Off Sequence Reviewed", style = MaterialTheme.typography.labelSmall) }
        )

        SmallActionPill(
            text = "Copy Eagle Workday Support Summary",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseWave9Logic.buildTroop377EagleSupportText(state)
                copyFieldClipW9(context, "Eagle Support", txt)
                onToast("Copied Troop 377F Eagle Workday Support Summary")
            }
        )
    }
}

// ============================================================================
// 7. 2027 TRANSPORTATION, PARADE FLOATS, WFA, WINTER & INCIDENT REFEREE
// ============================================================================

@Composable
fun TravelAndTrek2027RefereeBentoCard(
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedId by remember {
        mutableStateOf(FieldhouseWave9Logic.TRAVEL_AND_TREK_2027_RULINGS.first().id)
    }
    val ruling = remember(selectedId) {
        FieldhouseWave9Logic.getTravelAndTrek2027Ruling(selectedId)
    }

    BentoCard {
        Text(
            text = "GTSS TRAVEL, BACKCOUNTRY & INCIDENT RULES",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "2027 Transportation, Parade Floats, WFA, Winter & Incident Referee",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FieldhouseWave9Logic.TRAVEL_AND_TREK_2027_RULINGS.forEach { item ->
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
                copyFieldClipW9(context, ruling.shortTitle, "${ruling.leaderShareText} (${ruling.citation})")
                onToast("Copied ${ruling.shortTitle} ruling")
            }
        )
    }
}
