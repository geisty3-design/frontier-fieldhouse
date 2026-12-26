package com.chadgeist.frontierfieldhouse.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chadgeist.frontierfieldhouse.model.*
import com.chadgeist.frontierfieldhouse.ui.components.BentoCard
import com.chadgeist.frontierfieldhouse.ui.components.SmallActionPill
import com.chadgeist.frontierfieldhouse.ui.components.TonalListTile
import com.chadgeist.frontierfieldhouse.ui.theme.Gold400
import com.chadgeist.frontierfieldhouse.ui.theme.Pine950
import com.chadgeist.frontierfieldhouse.util.FieldhouseWave3Logic

private fun wave3Copy(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

// ============================================================================
// 1. WAVE 3 ITEM 1: OLEY ROUNDTABLE ROLL-CALL -> 1-TAP MY.SCOUTING CREDIT
// ============================================================================

@Composable
fun RtRollCallToMyScoutingBridgeBentoCard(
    state: FieldhouseState,
    onUpdateV410: (DistrictOpsV410StateKt) -> Unit,
    onBatchSaveContacts: (List<UnitContactEntry>) -> Unit,
    onOpenMyScoutingQueue: (() -> Unit)? = null,
    onToast: (String) -> Unit
) {
    val rtStatus = remember(
        state.districtOpsV410.rtPresentUnitCodes,
        state.roundtable.nextMeetingDate,
        state.roundtable.location,
        state.contacts
    ) {
        FieldhouseWave3Logic.evaluateRtMySixRollCallStatus(state)
    }
    val presentSet = remember(state.districtOpsV410.rtPresentUnitCodes) {
        state.districtOpsV410.rtPresentUnitCodes.toSet()
    }
    val alreadySet = remember(rtStatus.alreadyLoggedUnitIds) {
        rtStatus.alreadyLoggedUnitIds.toSet()
    }

    BentoCard {
        Text(
            text = "WAVE 3 • ROUNDTABLE -> MY.SCOUTING 1-TAP CREDIT BRIDGE",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "My 6 Units at Oley Roundtable (${rtStatus.presentMySix.size}/6 Present)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${rtStatus.meetingDateIso} • ${rtStatus.venue}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FieldhouseWave3Logic.MY_SIX_RT_ROLLCALL_MAP.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { item ->
                        val isPresent = presentSet.contains(item.rtCode)
                        val isLogged = alreadySet.contains(item.unitId)
                        val bg = if (isPresent) Color(0xFF064E3B) else MaterialTheme.colorScheme.surfaceContainerHigh
                        val borderCol = if (isPresent) Color(0xFF34D399) else Color.Transparent

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(bg)
                                .border(1.dp, borderCol, RoundedCornerShape(14.dp))
                                .clickable {
                                    val cur = state.districtOpsV410.rtPresentUnitCodes
                                    val next = if (isPresent) cur - item.rtCode else cur + item.rtCode
                                    onUpdateV410(state.districtOpsV410.copy(rtPresentUnitCodes = next))
                                }
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "${if (isPresent) "✓ " else ""}${item.badgeLabel}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = when {
                                    isLogged -> "Logged (${rtStatus.meetingDateIso})"
                                    isPresent -> "Present • Ready to log"
                                    else -> "Tap if present"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    isLogged -> Gold400
                                    isPresent -> Color(0xFF6EE7B7)
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    val (newEntries, skipped) = FieldhouseWave3Logic.buildRtDistrictEventContactsFromRollCall(state)
                    if (newEntries.isEmpty()) {
                        onToast(
                            if (skipped > 0) "All $skipped present unit(s) already logged for ${rtStatus.meetingDateIso}"
                            else "Tap any of your 6 assigned units present at Roundtable first"
                        )
                    } else {
                        onBatchSaveContacts(newEntries)
                        onToast("Logged ${newEntries.size} Roundtable District Event contact(s) into Paste Queue")
                    }
                },
                enabled = rtStatus.unloggedPresentUnitIds.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Gold400,
                    contentColor = Pine950
                ),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    "Log ${rtStatus.unloggedPresentUnitIds.size} Present to my.scouting",
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (onOpenMyScoutingQueue != null) {
                FilledTonalButton(onClick = onOpenMyScoutingQueue) {
                    Text("Paste Queue", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ============================================================================
// 2. WAVE 3 ITEM 2: SPRING AOL CROSSOVER & PAIRED-UNIT (358B & 585F) BRIDGING
// ============================================================================

@Composable
fun Wave3AolBridgingAndPairedSynergyBentoCard(
    state: FieldhouseState,
    onUpdateWave3: (Wave3OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val w3 = state.wave3Operations
    val totalAols = FieldhouseWave3Logic.MY_FOUR_PACK_BRIDGE_SPECS.sumOf {
        maxOf(0, FieldhouseWave3Logic.resolvePackPlan(w3, it.unitId).expectedAolCount)
    }

    fun updatePack(unitId: String, transform: (Wave3AolPackBridgePlanKt) -> Wave3AolPackBridgePlanKt) {
        val current = FieldhouseWave3Logic.resolvePackPlan(w3, unitId)
        val nextMap = w3.aolBridgeByPack.toMutableMap().apply {
            put(unitId, transform(current))
        }
        onUpdateWave3(w3.copy(aolBridgeByPack = nextMap))
    }

    BentoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "WAVE 3 • SPRING AOL CROSSOVER & PAIRED BRIDGING (ZERO PII)",
                    style = MaterialTheme.typography.labelSmall,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "4-Pack AOL Bridging Matrix ($totalAols AOLs)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            SmallActionPill(
                text = "Copy Note",
                icon = Icons.Rounded.ContentCopy,
                containerColor = Gold400,
                contentColor = Pine950,
                onClick = {
                    wave3Copy(context, "AOL Bridging Note", FieldhouseWave3Logic.buildAolBridgingCoordinationNote(state))
                    onToast("Copied AOL Bridging Coordination Note")
                }
            )
        }

        FieldhouseWave3Logic.MY_FOUR_PACK_BRIDGE_SPECS.forEach { spec ->
            val plan = FieldhouseWave3Logic.resolvePackPlan(w3, spec.unitId)
            TonalListTile {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = spec.badgeLabel + (spec.pairedTroopCode?.let { " • Paired w/ $it" } ?: ""),
                            style = MaterialTheme.typography.labelLarge,
                            color = Gold400,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SmallActionPill(
                            text = "−",
                            onClick = {
                                updatePack(spec.unitId) {
                                    it.copy(expectedAolCount = maxOf(0, it.expectedAolCount - 1))
                                }
                            }
                        )
                        Text(
                            text = "${plan.expectedAolCount}",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold
                        )
                        SmallActionPill(
                            text = "+",
                            containerColor = Gold400,
                            contentColor = Pine950,
                            onClick = {
                                updatePack(spec.unitId) {
                                    it.copy(expectedAolCount = it.expectedAolCount + 1)
                                }
                            }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = plan.troopVisitDate,
                        onValueChange = { v -> updatePack(spec.unitId) { it.copy(troopVisitDate = v) } },
                        label = { Text("Visit YYYY-MM-DD") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = plan.crossoverCeremonyDate,
                        onValueChange = { v -> updatePack(spec.unitId) { it.copy(crossoverCeremonyDate = v) } },
                        label = { Text("Crossover Date") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    spec.suggestedTroopCodes.forEach { code ->
                        val active = plan.targetTroopCodes.contains(code)
                        FilterChip(
                            selected = active,
                            onClick = {
                                updatePack(spec.unitId) { cur ->
                                    val nextCodes = if (active) cur.targetTroopCodes - code else cur.targetTroopCodes + code
                                    cur.copy(targetTroopCodes = nextCodes)
                                }
                            },
                            label = { Text(code, fontWeight = FontWeight.Bold) }
                        )
                    }
                }

                FilterChip(
                    selected = plan.jan1ActiveTransferVerified,
                    onClick = {
                        updatePack(spec.unitId) {
                            it.copy(jan1ActiveTransferVerified = !it.jan1ActiveTransferVerified)
                        }
                    },
                    label = {
                        Text(
                            if (plan.jan1ActiveTransferVerified) "✓ Active Registration Verified for Transfer"
                            else "Verify Active Paid Registration (Jan 1 Zero-Grace Rule)",
                            fontWeight = FontWeight.Bold
                        )
                    }
                )
            }
        }
    }
}

// ============================================================================
// 3. WAVE 3 ITEM 3: 1-PASTE HMC / FRONTIER EVENT IMPORTER + ACTIVITY EDIT/DELETE
// ============================================================================

@Composable
fun Wave3FrontierEventPasteAndCrudBentoCard(
    activities: List<DistrictActivityCard>,
    frontierOnly: Boolean,
    onAddActivity: (DistrictActivityCard) -> Unit,
    onUpdateActivity: (DistrictActivityCard) -> Unit,
    onDeleteActivity: (String) -> Unit,
    onAddMilestone: ((DistrictMilestone) -> Unit)? = null,
    onToast: (String) -> Unit
) {
    var rawPaste by remember { mutableStateOf("") }
    var alsoAddMilestone by remember { mutableStateOf(true) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var confirmDeleteId by remember { mutableStateOf<String?>(null) }

    val preview = remember(rawPaste) {
        FieldhouseWave3Logic.parsePastedFrontierEventAnnouncement(rawPaste)
    }
    val visibleActivities = remember(activities, frontierOnly) {
        if (frontierOnly) activities.filter { it.isFrontier } else activities
    }

    BentoCard {
        Text(
            text = "WAVE 3 • 1-PASTE HMC / FRONTIER EVENT IMPORTER & MANAGER",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Paste HMC Calendar Text, Flyer, or Klondike Station List",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )

        OutlinedTextField(
            value = rawPaste,
            onValueChange = { rawPaste = it },
            label = { Text("Paste event blurb or - Station 1: ... list") },
            minLines = 3,
            maxLines = 5,
            modifier = Modifier.fillMaxWidth()
        )

        if (preview != null) {
            TonalListTile {
                Text(
                    text = "${preview.title} (${preview.dateLabel})",
                    style = MaterialTheme.typography.labelLarge,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = buildString {
                        append(if (preview.isFrontier) "Frontier District 05" else "Council-Wide")
                        if (preview.venue.isNotBlank()) append(" • ${preview.venue}")
                        if (preview.checklistLabels.isNotEmpty()) {
                            append(" • ${preview.checklistLabels.size} station/checklist items")
                        }
                    },
                    style = MaterialTheme.typography.bodySmall
                )
                if (preview.dateIso.isNotBlank() && onAddMilestone != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { alsoAddMilestone = !alsoAddMilestone }
                    ) {
                        Checkbox(checked = alsoAddMilestone, onCheckedChange = { alsoAddMilestone = it })
                        Text("Pin ${preview.dateIso} to 14-Day Header Radar", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Button(
                    onClick = {
                        val card = FieldhouseWave3Logic.buildDistrictActivityCardFromParsedDraft(preview)
                        onAddActivity(card)
                        if (alsoAddMilestone && preview.dateIso.isNotBlank() && onAddMilestone != null) {
                            onAddMilestone(
                                DistrictMilestone(
                                    id = "ms-w3-${System.currentTimeMillis()}",
                                    title = card.title,
                                    date = preview.dateIso,
                                    category = if (card.isFrontier) "Roundtable" else "Council",
                                    isFrontier = card.isFrontier,
                                    location = card.facilityNotes
                                )
                            )
                        }
                        rawPaste = ""
                        onToast("Imported \"${card.title}\" (${card.checklist.size} items)")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Gold400, contentColor = Pine950),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Create District Event Card", fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        if (visibleActivities.isNotEmpty()) {
            Text(
                text = "QUICK EDIT / DELETE DISTRICT EVENT CARDS (${visibleActivities.size})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.ExtraBold
            )
            visibleActivities.forEach { act ->
                val isEditing = editingId == act.id
                val isConfirmDel = confirmDeleteId == act.id
                TonalListTile {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${act.title} (${act.dateLabel})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.weight(1f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SmallActionPill(
                                text = if (isEditing) "Done" else "Edit",
                                onClick = { editingId = if (isEditing) null else act.id }
                            )
                            if (isConfirmDel) {
                                SmallActionPill(
                                    text = "Confirm",
                                    containerColor = Color(0xFFDC2626),
                                    contentColor = Color.White,
                                    onClick = {
                                        onDeleteActivity(act.id)
                                        confirmDeleteId = null
                                        onToast("Deleted \"${act.title}\"")
                                    }
                                )
                            } else {
                                SmallActionPill(
                                    text = "✕",
                                    contentColor = Color(0xFFFCA5A5),
                                    onClick = { confirmDeleteId = act.id }
                                )
                            }
                        }
                    }
                    if (isEditing) {
                        OutlinedTextField(
                            value = act.title,
                            onValueChange = { onUpdateActivity(act.copy(title = it)) },
                            label = { Text("Event Title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = act.dateLabel,
                                onValueChange = { onUpdateActivity(act.copy(dateLabel = it)) },
                                label = { Text("Date Label") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = act.facilityNotes,
                                onValueChange = { onUpdateActivity(act.copy(facilityNotes = it)) },
                                label = { Text("Venue") },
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
// 4. WAVE 3 ITEM 4: COMMISSIONER AWARD OF EXCELLENCE & ARROWHEAD HONOR AUDIT
// ============================================================================

@Composable
fun Wave3CommissionerAwardAuditBentoCard(
    state: FieldhouseState,
    onUpdateRecognition: (CommissionerRecognitionState) -> Unit,
    onUpdateWave3: (Wave3OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val audit = remember(
        state.contacts,
        state.units,
        state.commissionerRecognition,
        state.platformV400.unitServicePlanGoals,
        state.wave3Operations
    ) {
        FieldhouseWave3Logic.evaluateCommissionerAwardAudit(state)
    }
    val rec = state.commissionerRecognition
    val w3 = state.wave3Operations

    BentoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "WAVE 3 • NATIONAL RECOGNITION AUDIT (${audit.windowLabel})",
                    style = MaterialTheme.typography.labelSmall,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Award of Excellence & Arrowhead (${audit.excellenceRequirementsMet}/${audit.excellenceRequirementsTotal})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            SmallActionPill(
                text = "Copy for Andy",
                icon = Icons.Rounded.ContentCopy,
                containerColor = Gold400,
                contentColor = Pine950,
                onClick = {
                    wave3Copy(
                        context,
                        "Commissioner Award Audit",
                        FieldhouseWave3Logic.formatCommissionerAwardAuditSummary(state)
                    )
                    onToast("Copied Award Progress Summary for Andy Rimby")
                }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("5+ Contacts", style = MaterialTheme.typography.labelSmall)
                    Text(
                        "${audit.unitsMeetingFivePlus}/${audit.totalAssignedUnits}",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        color = Gold400
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("Active Goals", style = MaterialTheme.typography.labelSmall)
                    Text(
                        "${audit.unitsWithActiveGoals}/${audit.totalAssignedUnits}",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF34D399)
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("my.scouting", style = MaterialTheme.typography.labelSmall)
                    Text(
                        "${audit.syncRatePct}%",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        audit.rows.forEach { row ->
            TonalListTile {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (row.met) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (row.met) Color(0xFF34D399) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(row.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold)
                        Text(
                            row.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = w3.awardArrowheadTenureMet,
                onClick = {
                    onUpdateWave3(w3.copy(awardArrowheadTenureMet = !w3.awardArrowheadTenureMet))
                },
                label = {
                    Text(
                        if (w3.awardArrowheadTenureMet) "✓ 1-Yr UC Tenure Met" else "1-Yr UC Tenure",
                        fontWeight = FontWeight.Bold
                    )
                }
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("RT: ${audit.roundtablesAttended}/9", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                SmallActionPill(
                    text = "−",
                    onClick = {
                        onUpdateRecognition(rec.copy(roundtablesAttendedThisYear = maxOf(0, rec.roundtablesAttendedThisYear - 1)))
                    }
                )
                SmallActionPill(
                    text = "+",
                    containerColor = Gold400,
                    contentColor = Pine950,
                    onClick = {
                        onUpdateRecognition(rec.copy(roundtablesAttendedThisYear = rec.roundtablesAttendedThisYear + 1))
                    }
                )
            }
        }
    }
}

// ============================================================================
// 5. WAVE 3 ITEM 5: TROOP 377F FEB 8 TRUCK-TO-BAY RECONCILIATION & CAMPAIGN CRUD
// ============================================================================

@Composable
fun Wave3Troop377ReconciliationAndCrudBentoCard(
    state: FieldhouseState,
    onUpdateCampaign: (TroopEventCampaign) -> Unit,
    onDeleteCampaign: (String) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val recon = remember(state.fundraiserCalculator, state.fieldOpsV430.deliveryDayBays) {
        FieldhouseWave3Logic.evaluateFundraiserBayReconciliation(state)
    }
    var selectedLead by remember { mutableStateOf("All") }
    var editingCampId by remember { mutableStateOf<String?>(null) }
    var confirmDeleteCampId by remember { mutableStateOf<String?>(null) }

    fun deltaLabel(delta: Int, unit: String): String = when {
        !recon.hasAnyOrderData -> "Enter counts"
        delta == 0 -> "Balanced ✓"
        delta > 0 -> "+$delta $unit unassigned"
        else -> "$delta $unit over master!"
    }

    BentoCard {
        Text(
            text = "WAVE 3 • FEB 8 TRUCK-TO-BAY RECONCILIATION & TEAM DISPATCH",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Master Order vs. Pickup Bays (${recon.compactStatusBadge})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                Triple("Glazed", "${recon.assignedGlazedDoz}/${recon.masterGlazedDoz} doz", deltaLabel(recon.deltaGlazedDoz, "doz")),
                Triple("Assorted", "${recon.assignedAssortedDoz}/${recon.masterAssortedDoz} doz", deltaLabel(recon.deltaAssortedDoz, "doz")),
                Triple("Coffee", "${recon.assignedCoffeeBags}/${recon.masterCoffeeBags} bags", deltaLabel(recon.deltaCoffeeBags, "bags"))
            ).forEach { (title, ratio, sub) ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(title, style = MaterialTheme.typography.labelSmall)
                        Text(ratio, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold)
                        Text(
                            sub,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (sub.contains("Balanced")) Color(0xFF34D399) else Gold400
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            (listOf("All") + FieldhouseWave3Logic.TROOP_377_COLLABORATORS_LIST).forEach { person ->
                FilterChip(
                    selected = selectedLead == person,
                    onClick = { selectedLead = person },
                    label = { Text(person, fontWeight = FontWeight.Bold) }
                )
            }
        }

        Button(
            onClick = {
                val txt = FieldhouseWave3Logic.buildTroop377CollaboratorDispatchText(state, selectedLead)
                wave3Copy(context, "Troop 377F Dispatch", txt)
                onToast("Copied Troop 377F dispatch for $selectedLead")
            },
            colors = ButtonDefaults.buttonColors(containerColor = Gold400, contentColor = Pine950),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                "Copy ${if (selectedLead == "All") "Team" else selectedLead.substringBefore(" ")} Task & Bay Dispatch",
                fontWeight = FontWeight.ExtraBold
            )
        }

        if (state.troopCampaigns.isNotEmpty()) {
            Text(
                text = "MANAGE TROOP 377F CAMPAIGNS (${state.troopCampaigns.size})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.ExtraBold
            )
            state.troopCampaigns.forEach { camp ->
                val isEditing = editingCampId == camp.id
                val isConfirmDel = confirmDeleteCampId == camp.id
                TonalListTile {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${camp.title} (${camp.status})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.weight(1f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SmallActionPill(
                                text = if (isEditing) "Done" else "Edit",
                                onClick = { editingCampId = if (isEditing) null else camp.id }
                            )
                            if (isConfirmDel) {
                                SmallActionPill(
                                    text = "Confirm",
                                    containerColor = Color(0xFFDC2626),
                                    contentColor = Color.White,
                                    onClick = {
                                        onDeleteCampaign(camp.id)
                                        confirmDeleteCampId = null
                                        onToast("Deleted \"${camp.title}\"")
                                    }
                                )
                            } else {
                                SmallActionPill(
                                    text = "✕",
                                    contentColor = Color(0xFFFCA5A5),
                                    onClick = { confirmDeleteCampId = camp.id }
                                )
                            }
                        }
                    }
                    if (isEditing) {
                        OutlinedTextField(
                            value = camp.title,
                            onValueChange = { onUpdateCampaign(camp.copy(title = it)) },
                            label = { Text("Campaign Title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = camp.keyDateLabel,
                            onValueChange = { onUpdateCampaign(camp.copy(keyDateLabel = it)) },
                            label = { Text("Key Date Label") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// 6. WAVE 3 ITEM 6: TROOP 377F EARLY-2027 GTSS PRE-DEPARTURE VERDICT GATE
// ============================================================================

@Composable
fun Wave3Troop377GtssDepartureGateBentoCard(
    state: FieldhouseState,
    onUpdateWave3: (Wave3OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val verdict = remember(state.outingCalculator, state.hmsrCamp, state.wave3Operations) {
        FieldhouseWave3Logic.evaluateTroop377GtssDepartureVerdict(state)
    }
    val w3 = state.wave3Operations

    BentoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "WAVE 3 • EARLY-2027 GTSS PRE-DEPARTURE GATE",
                    style = MaterialTheme.typography.labelSmall,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "${verdict.outingName} — ${verdict.statusHeadline}",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (verdict.readyToDepart) Color(0xFF34D399) else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            SmallActionPill(
                text = "Copy Brief",
                icon = Icons.Rounded.ContentCopy,
                containerColor = Gold400,
                contentColor = Pine950,
                onClick = {
                    wave3Copy(
                        context,
                        "Troop 377F Departure Brief",
                        FieldhouseWave3Logic.buildTroop377DepartureBriefText(state)
                    )
                    onToast("Copied SPL & Adult Driver Departure Brief")
                }
            )
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = w3.gtssTentingSeparateAnd2YrVerified,
                onClick = {
                    onUpdateWave3(w3.copy(gtssTentingSeparateAnd2YrVerified = !w3.gtssTentingSeparateAnd2YrVerified))
                },
                label = { Text("Separate Adult & <=2-Yr Youth Tenting", fontWeight = FontWeight.Bold) }
            )
            FilterChip(
                selected = w3.gtssEscooterAndBuddyBriefed,
                onClick = {
                    onUpdateWave3(w3.copy(gtssEscooterAndBuddyBriefed = !w3.gtssEscooterAndBuddyBriefed))
                },
                label = { Text("No E-Scooters/E-Bikes & Buddy Brief", fontWeight = FontWeight.Bold) }
            )
            FilterChip(
                selected = w3.gtssRequirePartC72Hr,
                onClick = {
                    onUpdateWave3(w3.copy(gtssRequirePartC72Hr = !w3.gtssRequirePartC72Hr))
                },
                label = { Text(">72-Hr Part C Mode", fontWeight = FontWeight.Bold) }
            )
        }

        verdict.checks.forEach { chk ->
            TonalListTile {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (chk.passed) Icons.Rounded.VerifiedUser else Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = if (chk.passed) Color(0xFF34D399) else Gold400,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(chk.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold)
                        Text(
                            chk.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
