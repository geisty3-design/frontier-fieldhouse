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
import com.chadgeist.frontierfieldhouse.util.FieldhouseWave8Logic
import java.time.Instant

private val EmeraldReadyW8 = Color(0xFF34D399)

private fun copyFieldClipW8(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

// ============================================================================
// 1. UNIT RETENTION, FAMILY PULSE & INACTIVE-SCOUT RE-ENGAGEMENT PLAN
// ============================================================================

@Composable
fun UnitRetentionAndPulseBentoCard(
    state: FieldhouseState,
    scopedUnitId: String? = null,
    onUpdateWave8: (Wave8OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val summary = remember(state.units, state.wave8Operations) {
        FieldhouseWave8Logic.evaluatePortfolioRetentionReadiness(state)
    }
    val w8 = state.wave8Operations
    val visibleRows = remember(summary.rows, scopedUnitId) {
        if (scopedUnitId != null) summary.rows.filter { it.unitId == scopedUnitId } else summary.rows
    }

    fun patchPlan(
        unitId: String,
        transform: (Wave8UnitRetentionPlanKt) -> Wave8UnitRetentionPlanKt
    ) {
        val existing = w8.unitRetentionByUnit[unitId] ?: Wave8UnitRetentionPlanKt(unitId = unitId)
        onUpdateWave8(
            w8.copy(unitRetentionByUnit = w8.unitRetentionByUnit + (unitId to transform(existing)))
        )
    }

    BentoCard {
        Text(
            text = "YOUTH RETENTION & FAMILY ENGAGEMENT",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Family Pulse Check & 3-Absence Re-Engagement Cadence",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${summary.compactBadge} • Aggregate counts only (confidential notes never exported)",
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
                        color = if (row.isProactiveRetentionReady) EmeraldReadyW8 else Gold400
                    )
                    Text(
                        text = "Retention: ${row.retentionMetricLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = row.plan.familyPulseCheckCompleted,
                        onClick = {
                            patchPlan(row.unitId) { it.copy(familyPulseCheckCompleted = !it.familyPulseCheckCompleted) }
                        },
                        label = {
                            Text(
                                if (row.plan.familyPulseCheckCompleted) "✓ Family Pulse Done" else "Run Family Pulse",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Follow-Ups: ${row.plan.familiesNeedingFollowUpCount}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                        SmallActionPill(
                            text = "-1",
                            onClick = {
                                patchPlan(row.unitId) {
                                    it.copy(familiesNeedingFollowUpCount = maxOf(0, it.familiesNeedingFollowUpCount - 1))
                                }
                            }
                        )
                        SmallActionPill(
                            text = "+1",
                            onClick = {
                                patchPlan(row.unitId) {
                                    it.copy(familiesNeedingFollowUpCount = it.familiesNeedingFollowUpCount + 1)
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
                    FieldhouseWave8Logic.INACTIVE_OUTREACH_CADENCE_OPTIONS.forEach { opt ->
                        FilterChip(
                            selected = row.plan.inactiveOutreachCadence == opt,
                            onClick = { patchPlan(row.unitId) { it.copy(inactiveOutreachCadence = opt) } },
                            label = { Text(opt, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = row.plan.retentionLeadAdult,
                    onValueChange = { next -> patchPlan(row.unitId) { it.copy(retentionLeadAdult = next) } },
                    label = { Text("Adult Retention / Membership Lead") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = row.plan.programHighlightHookNote,
                    onValueChange = { next -> patchPlan(row.unitId) { it.copy(programHighlightHookNote = next) } },
                    label = { Text("Upcoming Program Invite Hook") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        SmallActionPill(
            text = "Copy Retention & Engagement Brief",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseWave8Logic.buildUnitRetentionCoachingBrief(state, scopedUnitId)
                copyFieldClipW8(context, "Retention Brief", txt)
                onToast("Copied unit-safe Retention & Family Engagement Brief")
            }
        )
    }
}

// ============================================================================
// 2. PAIRED 358 & 585 DEN CHIEF, GEAR-SHARE & JOINT CALENDAR BRIDGE
// ============================================================================

@Composable
fun SiblingDenChiefAndGearBridgeBentoCard(
    state: FieldhouseState,
    onUpdateWave8: (Wave8OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val w8 = state.wave8Operations
    val summary = remember(w8.siblingBridgesByKey) {
        FieldhouseWave8Logic.evaluateSiblingUnitBridges(state)
    }

    fun patchBridge(
        pairKey: String,
        transform: (PairedSiblingBridgePlanKt) -> PairedSiblingBridgePlanKt
    ) {
        val existing = w8.siblingBridgesByKey[pairKey] ?: return
        onUpdateWave8(
            w8.copy(siblingBridgesByKey = w8.siblingBridgesByKey + (pairKey to transform(existing)))
        )
    }

    BentoCard {
        Text(
            text = "PACK-TO-TROOP CONTINUITY & DEN CHIEFS",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Paired 358 / 585 & Pack Den Chief, Gear-Share & Joint Dates",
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
                        text = row.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Gold400
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Den Chiefs: ${row.denChiefsPlacedCount}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                        SmallActionPill(
                            text = "-1",
                            onClick = {
                                patchBridge(row.pairKey) {
                                    it.copy(denChiefsPlacedCount = maxOf(0, it.denChiefsPlacedCount - 1))
                                }
                            }
                        )
                        SmallActionPill(
                            text = "+1",
                            onClick = {
                                patchBridge(row.pairKey) {
                                    it.copy(denChiefsPlacedCount = it.denChiefsPlacedCount + 1)
                                }
                            }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = row.gearAndTrailerSharingAgreed,
                        onClick = {
                            patchBridge(row.pairKey) {
                                it.copy(gearAndTrailerSharingAgreed = !it.gearAndTrailerSharingAgreed)
                            }
                        },
                        label = {
                            Text(
                                if (row.gearAndTrailerSharingAgreed) "✓ Gear-Share Active" else "Gear-Share",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                    FilterChip(
                        selected = row.jointCommitteeCheckInHeld,
                        onClick = {
                            patchBridge(row.pairKey) {
                                it.copy(jointCommitteeCheckInHeld = !it.jointCommitteeCheckInHeld)
                            }
                        },
                        label = {
                            Text(
                                if (row.jointCommitteeCheckInHeld) "✓ Joint Key-3 Sync" else "Joint Key-3 Sync",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                }

                OutlinedTextField(
                    value = row.jointEventOrCrossoverDate,
                    onValueChange = { next ->
                        patchBridge(row.pairKey) { it.copy(jointEventOrCrossoverDate = next) }
                    },
                    label = { Text("Joint Campfire / Crossover Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = row.troopLiaisonAdult,
                    onValueChange = { next ->
                        patchBridge(row.pairKey) { it.copy(troopLiaisonAdult = next) }
                    },
                    label = { Text("Adult Troop Liaison") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        SmallActionPill(
            text = "Copy Den Chief & Sibling Bridge Brief",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseWave8Logic.buildSiblingUnitBridgeBriefText(state)
                copyFieldClipW8(context, "Sibling Bridge Brief", txt)
                onToast("Copied Pack-to-Troop Den Chief & Sibling Bridge Brief")
            }
        )
    }
}

// ============================================================================
// 3. OLEY ROUNDTABLE GUEST SPEAKER, COUNCIL REP & HOSPITALITY ROSTER
// ============================================================================

@Composable
fun RtGuestSpeakerAndHospitalityBentoCard(
    state: FieldhouseState,
    onUpdateWave8: (Wave8OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val w8 = state.wave8Operations
    val ev = remember(w8.rtGuestSpeakers, w8.rtChurchKeySetupLeadAdult, w8.rtCoffeeHospitalityReady) {
        FieldhouseWave8Logic.evaluateRtSpeakerAndHospitality(state)
    }

    var monthLabel by remember { mutableStateOf("") }
    var speakerName by remember { mutableStateOf("") }
    var roleLabel by remember { mutableStateOf("") }
    var topic by remember { mutableStateOf("") }
    var minutes by remember { mutableIntStateOf(10) }

    BentoCard {
        Text(
            text = "CHRIST LUTHERAN CHURCH • 7:00 PM ROUNDTABLE",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Guest Speakers, Council Reps & Hall Hospitality Desk",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${ev.compactBadge} • Private commissioner notes never included",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = w8.rtChurchKeySetupLeadAdult,
            onValueChange = { onUpdateWave8(w8.copy(rtChurchKeySetupLeadAdult = it)) },
            label = { Text("Church Unlock & Hall Setup Adult Lead") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        FilterChip(
            selected = w8.rtCoffeeHospitalityReady,
            onClick = { onUpdateWave8(w8.copy(rtCoffeeHospitalityReady = !w8.rtCoffeeHospitalityReady)) },
            label = {
                Text(
                    if (w8.rtCoffeeHospitalityReady) "✓ Coffee, Sign-In Table & Refreshments Ready"
                    else "Confirm Coffee & Sign-In Table"
                )
            }
        )

        TonalListTile {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = monthLabel,
                    onValueChange = { monthLabel = it },
                    label = { Text("Month/Date") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = speakerName,
                    onValueChange = { speakerName = it },
                    label = { Text("Adult Speaker") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = roleLabel,
                    onValueChange = { roleLabel = it },
                    label = { Text("Role / Committee") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Segment Topic") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Allocated: $minutes min", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallActionPill(text = "-2m", onClick = { minutes = maxOf(2, minutes - 2) })
                    SmallActionPill(text = "+2m", onClick = { minutes += 2 })
                    SmallActionPill(
                        text = "+ Add",
                        icon = Icons.Rounded.Add,
                        containerColor = Gold400,
                        contentColor = Pine950,
                        onClick = {
                            if (speakerName.isNotBlank() || topic.isNotBlank()) {
                                val slot = RtGuestSpeakerSlotKt(
                                    id = "spk-${System.currentTimeMillis()}",
                                    monthOrDateLabel = monthLabel.trim().ifBlank {
                                        state.roundtable.nextMeetingDate.ifBlank { "Next RT" }
                                    },
                                    speakerAdultName = speakerName.trim().ifBlank { "Guest Presenter" },
                                    roleOrCommittee = roleLabel.trim().ifBlank { "Council / District Guest" },
                                    segmentTopic = topic.trim().ifBlank { "Program Spotlight" },
                                    allocatedMinutes = minutes,
                                    materialsReceived = false,
                                    updatedAt = Instant.now().toString()
                                )
                                onUpdateWave8(w8.copy(rtGuestSpeakers = listOf(slot) + w8.rtGuestSpeakers))
                                speakerName = ""
                                topic = ""
                                onToast("Added Oley Roundtable guest speaker slot")
                            }
                        }
                    )
                }
            }
        }

        w8.rtGuestSpeakers.forEach { s ->
            TonalListTile {
                Text(
                    text = "[${s.monthOrDateLabel}] ${s.speakerAdultName} (${s.roleOrCommittee}) — ${s.allocatedMinutes}m",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Gold400
                )
                Text(
                    text = s.segmentTopic,
                    style = MaterialTheme.typography.bodySmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallActionPill(
                        text = if (s.materialsReceived) "✓ Handouts Ready" else "Handouts Pending",
                        onClick = {
                            onUpdateWave8(
                                w8.copy(
                                    rtGuestSpeakers = w8.rtGuestSpeakers.map {
                                        if (it.id == s.id) it.copy(
                                            materialsReceived = !it.materialsReceived,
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
                            onUpdateWave8(
                                w8.copy(rtGuestSpeakers = w8.rtGuestSpeakers.filterNot { it.id == s.id })
                            )
                        }
                    )
                }
            }
        }

        SmallActionPill(
            text = "Copy Roundtable Speaker Desk",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseWave8Logic.buildRtSpeakerDeskText(state)
                copyFieldClipW8(context, "RT Speaker Desk", txt)
                onToast("Copied Roundtable Speaker & Hospitality Run-Sheet")
            }
        )
    }
}

// ============================================================================
// 4. DISTRICT EVENT BUDGET, FEE BREAK-EVEN & PATCH INVENTORY TRACKER
// ============================================================================

@Composable
fun DistrictEventBudgetAndPatchesBentoCard(
    state: FieldhouseState,
    onUpdateWave8: (Wave8OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val w8 = state.wave8Operations
    val b = w8.districtEventBudgetAndPatches
    val ev = remember(b) { FieldhouseWave8Logic.evaluateDistrictEventBudgetAndPatches(state) }

    fun patchBud(transform: (DistrictEventBudgetAndPatchesKt) -> DistrictEventBudgetAndPatchesKt) {
        onUpdateWave8(w8.copy(districtEventBudgetAndPatches = transform(b)))
    }

    BentoCard {
        Text(
            text = "DISTRICT ACTIVITIES FISCAL & RECOGNITION",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Event Fee Break-Even, DE Budget & Patch Inventory",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = ev.compactBadge,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = b.eventTitle,
            onValueChange = { next -> patchBud { it.copy(eventTitle = next) } },
            label = { Text("Event Title (e.g. Frontier Klondike Derby)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = b.councilAccountCodeOrNote,
            onValueChange = { next -> patchBud { it.copy(councilAccountCodeOrNote = next) } },
            label = { Text("Council Budget / DE Account Note") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        TonalListTile {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Est. Participants: ${b.estimatedParticipantsCount}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallActionPill(text = "-5", onClick = { patchBud { it.copy(estimatedParticipantsCount = maxOf(0, it.estimatedParticipantsCount - 5)) } })
                    SmallActionPill(text = "+5", onClick = { patchBud { it.copy(estimatedParticipantsCount = it.estimatedParticipantsCount + 5) } })
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Fee / Person: $${b.perParticipantFeeDollars}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallActionPill(text = "-$1", onClick = { patchBud { it.copy(perParticipantFeeDollars = maxOf(0.0, it.perParticipantFeeDollars - 1.0)) } })
                    SmallActionPill(text = "+$1", onClick = { patchBud { it.copy(perParticipantFeeDollars = it.perParticipantFeeDollars + 1.0) } })
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Site & Supply Cost: $${b.estimatedSiteAndSupplyCostDollars}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallActionPill(text = "-$25", onClick = { patchBud { it.copy(estimatedSiteAndSupplyCostDollars = maxOf(0.0, it.estimatedSiteAndSupplyCostDollars - 25.0)) } })
                    SmallActionPill(text = "+$25", onClick = { patchBud { it.copy(estimatedSiteAndSupplyCostDollars = it.estimatedSiteAndSupplyCostDollars + 25.0) } })
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Patches On Hand / Ordered: ${b.patchesOnHandCount} / ${b.patchesOrderedCount}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallActionPill(text = "+10 Ord", onClick = { patchBud { it.copy(patchesOrderedCount = it.patchesOrderedCount + 10) } })
                    SmallActionPill(text = "+10 Hand", onClick = { patchBud { it.copy(patchesOnHandCount = it.patchesOnHandCount + 10) } })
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
                selected = b.budgetSubmittedToDe,
                onClick = { patchBud { it.copy(budgetSubmittedToDe = !it.budgetSubmittedToDe) } },
                label = { Text(if (b.budgetSubmittedToDe) "✓ Submitted to DE" else "Submit to DE", style = MaterialTheme.typography.labelSmall) }
            )
            FilterChip(
                selected = b.ribbonsAndAwardsReady,
                onClick = { patchBud { it.copy(ribbonsAndAwardsReady = !it.ribbonsAndAwardsReady) } },
                label = { Text(if (b.ribbonsAndAwardsReady) "✓ Ribbons & Awards" else "Verify Ribbons", style = MaterialTheme.typography.labelSmall) }
            )
        }

        SmallActionPill(
            text = "Copy Event Budget & Patch Brief",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseWave8Logic.buildDistrictEventBudgetText(state)
                copyFieldClipW8(context, "District Event Budget", txt)
                onToast("Copied District Event Budget & Patch Brief")
            }
        )
    }
}

// ============================================================================
// 5. TROOP 377F STOREFRONT / BOOTH SAFETY & DUAL-ADULT CASH CUSTODY
// ============================================================================

@Composable
fun Troop377StorefrontBoothBentoCard(
    state: FieldhouseState,
    onUpdateWave8: (Wave8OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val w8 = state.wave8Operations
    val b = w8.troop377BoothChecklist
    val ev = remember(b) { FieldhouseWave8Logic.evaluateTroop377BoothChecklist(state) }

    fun patchBooth(transform: (Troop377StorefrontBoothChecklistKt) -> Troop377StorefrontBoothChecklistKt) {
        onUpdateWave8(w8.copy(troop377BoothChecklist = transform(b)))
    }

    BentoCard {
        Text(
            text = "TROOP 377F STOREFRONT & PICKUP TABLE SAFETY",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Fundraiser Booth Two-Deep & Dual-Adult Cash Custody",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = ev.compactBadge,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = b.venueLocationLabel,
            onValueChange = { next -> patchBooth { it.copy(venueLocationLabel = next) } },
            label = { Text("Booth / Pickup Location") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Starting Change Bank: $${b.changeBankStartingDollars.toInt()}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SmallActionPill(text = "-$25", onClick = { patchBooth { it.copy(changeBankStartingDollars = maxOf(0.0, it.changeBankStartingDollars - 25.0)) } })
                SmallActionPill(text = "+$25", onClick = { patchBooth { it.copy(changeBankStartingDollars = it.changeBankStartingDollars + 25.0) } })
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FieldhouseWave8Logic.TROOP_377_BOOTH_LEADS.forEach { lead ->
                FilterChip(
                    selected = b.boothShiftLeadAdult == lead,
                    onClick = { patchBooth { it.copy(boothShiftLeadAdult = lead) } },
                    label = { Text(lead, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = b.twoDeepAdultCashCustodiansConfirmed,
                onClick = { patchBooth { it.copy(twoDeepAdultCashCustodiansConfirmed = !it.twoDeepAdultCashCustodiansConfirmed) } },
                label = { Text(if (b.twoDeepAdultCashCustodiansConfirmed) "✓ 2-Deep & Cash" else "2-Deep & Cash", style = MaterialTheme.typography.labelSmall) }
            )
            FilterChip(
                selected = b.councilMoneyEarningPermitOnHand,
                onClick = { patchBooth { it.copy(councilMoneyEarningPermitOnHand = !it.councilMoneyEarningPermitOnHand) } },
                label = { Text(if (b.councilMoneyEarningPermitOnHand) "✓ Council App" else "Council App", style = MaterialTheme.typography.labelSmall) }
            )
            FilterChip(
                selected = b.digitalQrPaymentTested,
                onClick = { patchBooth { it.copy(digitalQrPaymentTested = !it.digitalQrPaymentTested) } },
                label = { Text(if (b.digitalQrPaymentTested) "✓ QR Tested" else "QR Tested", style = MaterialTheme.typography.labelSmall) }
            )
            FilterChip(
                selected = b.youthCourtesyAndSafetyBriefed,
                onClick = { patchBooth { it.copy(youthCourtesyAndSafetyBriefed = !it.youthCourtesyAndSafetyBriefed) } },
                label = { Text(if (b.youthCourtesyAndSafetyBriefed) "✓ Safety Briefed" else "Brief Youth", style = MaterialTheme.typography.labelSmall) }
            )
        }

        SmallActionPill(
            text = "Copy Storefront & Booth Checklist",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseWave8Logic.buildTroop377BoothChecklistText(state)
                copyFieldClipW8(context, "Booth Checklist", txt)
                onToast("Copied Troop 377F Storefront & Booth Checklist")
            }
        )
    }
}

// ============================================================================
// 6. TROOP 377F HMSR PRE-CAMP SWIM CHECK & DINING HALL READINESS
// ============================================================================

@Composable
fun Troop377HmsrSwimAndDietaryBentoCard(
    state: FieldhouseState,
    onUpdateWave8: (Wave8OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val w8 = state.wave8Operations
    val s = w8.troop377HmsrSwimAndDietary
    val ev = remember(s, state.hmsrCamp) {
        FieldhouseWave8Logic.evaluateTroop377HmsrSwimAndDietary(state)
    }

    fun patchSwim(transform: (Troop377HmsrSwimAndDietaryPrepKt) -> Troop377HmsrSwimAndDietaryPrepKt) {
        onUpdateWave8(w8.copy(troop377HmsrSwimAndDietary = transform(s)))
    }

    BentoCard {
        Text(
            text = "HMSR SUNDAY CHECK-IN ACCELERATOR",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Pre-Camp Swim Checks, Dietary Count & Camperships",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${ev.compactBadge} • Aggregate counts only (zero youth medical PII)",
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
                    text = "Pre-Camp Swim Checks: ${s.preCampSwimChecksCompletedCount}" +
                        if (ev.totalCampersExpected > 0) " / ${ev.totalCampersExpected}" else "",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallActionPill(
                        text = "-1",
                        onClick = { patchSwim { it.copy(preCampSwimChecksCompletedCount = maxOf(0, it.preCampSwimChecksCompletedCount - 1)) } }
                    )
                    SmallActionPill(
                        text = "+1",
                        onClick = { patchSwim { it.copy(preCampSwimChecksCompletedCount = it.preCampSwimChecksCompletedCount + 1) } }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Dining Hall Dietary Forms: ${s.diningHallDietaryFormsSubmittedCount}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallActionPill(
                        text = "-1",
                        onClick = { patchSwim { it.copy(diningHallDietaryFormsSubmittedCount = maxOf(0, it.diningHallDietaryFormsSubmittedCount - 1)) } }
                    )
                    SmallActionPill(
                        text = "+1",
                        onClick = { patchSwim { it.copy(diningHallDietaryFormsSubmittedCount = it.diningHallDietaryFormsSubmittedCount + 1) } }
                    )
                }
            }
        }

        OutlinedTextField(
            value = s.preCampSwimTestDate,
            onValueChange = { next -> patchSwim { it.copy(preCampSwimTestDate = next) } },
            label = { Text("Pre-Camp Swim Test Date (YYYY-MM-DD)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = s.swimCheckCoordinatorAdult,
            onValueChange = { next -> patchSwim { it.copy(swimCheckCoordinatorAdult = next) } },
            label = { Text("Adult Swim Check Coordinator") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = s.campershipApplicationsSubmitted,
                onClick = { patchSwim { it.copy(campershipApplicationsSubmitted = !it.campershipApplicationsSubmitted) } },
                label = { Text(if (s.campershipApplicationsSubmitted) "✓ Camperships Submitted" else "Check Camperships", style = MaterialTheme.typography.labelSmall) }
            )
            FilterChip(
                selected = s.tradingPostAndFeeGuidanceShared,
                onClick = { patchSwim { it.copy(tradingPostAndFeeGuidanceShared = !it.tradingPostAndFeeGuidanceShared) } },
                label = { Text(if (s.tradingPostAndFeeGuidanceShared) "✓ Packing Guide Shared" else "Share Packing Guide", style = MaterialTheme.typography.labelSmall) }
            )
        }

        SmallActionPill(
            text = "Copy Pre-Camp Swim & Dining Brief",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseWave8Logic.buildTroop377HmsrSwimBriefText(state)
                copyFieldClipW8(context, "HMSR Swim Brief", txt)
                onToast("Copied Troop 377F HMSR Swim Check & Dining Hall Brief")
            }
        )
    }
}

// ============================================================================
// 7. 2027 YOUTH LEADERSHIP, BOARDS OF REVIEW, CUB DO-YOUR-BEST & OA REFEREE
// ============================================================================

@Composable
fun GovernanceAndCeremonies2027RefereeBentoCard(
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedId by remember {
        mutableStateOf(FieldhouseWave8Logic.GOVERNANCE_2027_RULINGS.first().id)
    }
    val ruling = remember(selectedId) {
        FieldhouseWave8Logic.getGovernance2027Ruling(selectedId)
    }

    BentoCard {
        Text(
            text = "2027 ADVANCEMENT & YOUTH LEADERSHIP REFEREE",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "PLC Patrol Method, Rank BORs, Cub \"Do Your Best\" & OA Quorum",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FieldhouseWave8Logic.GOVERNANCE_2027_RULINGS.forEach { item ->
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
                color = EmeraldReadyW8,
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
            text = "Copy Governance Ruling",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                copyFieldClipW8(
                    context,
                    ruling.shortTitle,
                    "${ruling.leaderShareText}\n(${ruling.citation})"
                )
                onToast("Copied \"${ruling.shortTitle}\" ruling")
            }
        )
    }
}
