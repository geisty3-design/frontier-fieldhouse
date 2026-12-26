package com.chadgeist.frontierfieldhouse.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chadgeist.frontierfieldhouse.model.*
import com.chadgeist.frontierfieldhouse.ui.components.BentoCard
import com.chadgeist.frontierfieldhouse.ui.components.SmallActionPill
import com.chadgeist.frontierfieldhouse.ui.components.StatusCapsule
import com.chadgeist.frontierfieldhouse.ui.components.TonalListTile
import com.chadgeist.frontierfieldhouse.ui.theme.Gold400
import com.chadgeist.frontierfieldhouse.ui.theme.Pine950
import com.chadgeist.frontierfieldhouse.util.FieldhouseCoachingAndReport
import com.chadgeist.frontierfieldhouse.util.FieldhouseV310Logic
import com.chadgeist.frontierfieldhouse.util.FieldhouseV340Logic
import com.chadgeist.frontierfieldhouse.util.FieldhouseWave2Logic
import java.time.Instant
import java.time.LocalDate

private fun wave2Copy(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

// ============================================================================
// 1. WAVE 2 ITEM 1: MULTI-UNIT MY.SCOUTING PORTFOLIO BATCH TABLE IMPORTER
// ============================================================================
@Composable
fun MultiUnitBatchMetricsAndroidDialog(
    units: List<FrontierUnit>,
    onApplyUnits: (List<FrontierUnit>) -> Unit,
    onDismiss: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var rawBatchText by remember { mutableStateOf("") }
    var stampSnapshots by remember { mutableStateOf(true) }
    var recordedDate by remember { mutableStateOf(LocalDate.now().toString()) }

    val matches = remember(rawBatchText, units) {
        FieldhouseWave2Logic.parseMultiUnitMyScoutingBatch(rawBatchText, units)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(30.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "WAVE 2 • MULTI-UNIT PORTFOLIO BATCH IMPORTER",
                    style = MaterialTheme.typography.labelSmall,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                Text("1-Paste All 6 Units Metrics", fontWeight = FontWeight.ExtraBold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 470.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Copy your Assigned Units table from my.scouting:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    SmallActionPill(
                        text = "Read Clipboard",
                        icon = Icons.Rounded.ContentPaste,
                        containerColor = Gold400,
                        contentColor = Pine950,
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                            if (clip.isNotBlank()) {
                                rawBatchText = clip
                            } else {
                                onToast("Clipboard is empty")
                            }
                        }
                    )
                }

                OutlinedTextField(
                    value = rawBatchText,
                    onValueChange = { rawBatchText = it },
                    minLines = 4,
                    maxLines = 6,
                    label = { Text("Paste multi-row my.scouting table") },
                    placeholder = {
                        Text("Pack 307\t82%\t21\t+10%\t75%\tYes\t89%\nPack 358\t85%\t24\t+12%\t78%\tYes\t90%")
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                TonalListTile {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Checkbox(
                            checked = stampSnapshots,
                            onCheckedChange = { stampSnapshots = it }
                        )
                        Text(
                            "Stamp dated snapshot for ↑/↓ delta arrows",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (stampSnapshots) {
                        OutlinedTextField(
                            value = recordedDate,
                            onValueChange = { recordedDate = it },
                            singleLine = true,
                            label = { Text("Snapshot Date (YYYY-MM-DD)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (matches.isNotEmpty()) {
                    Text(
                        text = "Matched ${matches.size} of ${units.size} Portfolio Units:",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF34D399),
                        fontWeight = FontWeight.ExtraBold
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(14.dp))
                    ) {
                        Column {
                            matches.forEachIndexed { rIdx, m ->
                                if (rIdx > 0) {
                                    HorizontalDivider(color = Color(0xFFE2E8F0))
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${m.badgeLabel} (${m.matchedCount}/6)",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF0F172A),
                                        modifier = Modifier
                                            .width(126.dp)
                                            .padding(horizontal = 8.dp, vertical = 8.dp)
                                    )
                                    listOf(
                                        "Trn" to (m.mergedMetrics.training to false),
                                        "Size" to (m.mergedMetrics.size to false),
                                        "Grw" to (m.mergedMetrics.growth to false),
                                        "Adv" to (m.mergedMetrics.advancementsLeadership to false),
                                        "Out" to (m.mergedMetrics.outdoorSuperActivity to false),
                                        "Ret" to (m.mergedMetrics.retention to true)
                                    ).forEach { (hdr, pair) ->
                                        val isRet = pair.second
                                        Column(
                                            modifier = Modifier
                                                .width(64.dp)
                                                .background(if (isRet) Color(0xFF003F87) else Color.White)
                                                .padding(vertical = 6.dp, horizontal = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = hdr,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isRet) Color.White else Color(0xFF475569)
                                            )
                                            Text(
                                                text = m.mergedMetrics.cellOrDash(pair.first),
                                                fontSize = 11.sp,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (isRet) Color.White else Color(0xFF0F172A),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (rawBatchText.isNotBlank()) {
                    Text(
                        text = "Include each unit name on its row or block header (Pack 307, Pack 333, Pack 358, Troop 358, Pack 585, Troop 585).",
                        style = MaterialTheme.typography.labelSmall,
                        color = Gold400
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val updated = FieldhouseWave2Logic.applyMultiUnitMetricsBatch(
                        units = units,
                        matches = matches,
                        stampSnapshots = stampSnapshots,
                        recordedDate = recordedDate.ifBlank { LocalDate.now().toString() }
                    )
                    onApplyUnits(updated)
                    onToast("Updated ${matches.size} unit(s) from my.scouting")
                    onDismiss()
                },
                enabled = matches.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = Gold400, contentColor = Pine950)
            ) {
                Text("Apply ${matches.size} Matched Unit(s)", fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

// ============================================================================
// 2. WAVE 2 ITEM 3: PRE-VISIT "PARKING-LOT PREP CARD" DIALOG
// ============================================================================
@Composable
fun ParkingLotPrepAndroidDialog(
    state: FieldhouseState,
    initialUnitId: String,
    onToggleFollowUpCompleted: (String) -> Unit,
    onStartVisitLog: (String, ContactPrefillKt) -> Unit,
    onOpenQuickSetup: (String) -> Unit,
    onDismiss: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var currentUnitId by remember(initialUnitId) {
        mutableStateOf(
            state.units.firstOrNull { it.id == initialUnitId }?.id
                ?: state.units.firstOrNull()?.id
                ?: "pack-307"
        )
    }

    val activeWindow = remember(state.contacts, state.commissionerRecognition.useScoutingYear) {
        FieldhouseV340Logic.getActiveYearWindow(
            contacts = state.contacts,
            useScoutingYear = state.commissionerRecognition.useScoutingYear
        )
    }

    val unit = state.units.firstOrNull { it.id == currentUnitId } ?: state.units.firstOrNull() ?: return
    val prep = remember(unit, state.contacts, activeWindow) {
        val annualCnt = state.contacts.count {
            it.unitId == unit.id && FieldhouseV340Logic.isContactInActiveWindow(it.contactDate, activeWindow)
        }
        FieldhouseWave2Logic.buildParkingLotPrepModel(unit, state.contacts, annualCnt)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(30.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "WAVE 2 • 30-SECOND PRE-VISIT BRIEF",
                    style = MaterialTheme.typography.labelSmall,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                Text("${prep.badgeLabel} Parking-Lot Prep", fontWeight = FontWeight.ExtraBold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 470.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    state.units.forEach { u ->
                        val lbl = FieldhouseWave2Logic.UNIT_MODEL_BADGE_MAP[u.id] ?: u.name
                        FilterChip(
                            selected = u.id == unit.id,
                            onClick = { currentUnitId = u.id },
                            label = { Text(lbl, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) }
                        )
                    }
                }

                Text(
                    text = "${unit.charteredOrg.ifBlank { "Charter Org TBD" }} · ${unit.meetingNight.ifBlank { "Night TBD" }} · ${unit.meetingLocation.ifBlank { "Venue TBD" }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TonalListTile(modifier = Modifier.weight(1f)) {
                        Text("Last Visit", style = MaterialTheme.typography.labelSmall)
                        Text(
                            prep.daysSinceLastVisit?.let { "${it}d ago" } ?: "First Visit",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    TonalListTile(modifier = Modifier.weight(1f)) {
                        Text("5+ Goal", style = MaterialTheme.typography.labelSmall)
                        Text(
                            "${prep.annualContactsCount}/${unit.annualTargetContacts}+",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF34D399)
                        )
                    }
                    TonalListTile(modifier = Modifier.weight(1f)) {
                        Text("Follow-Ups", style = MaterialTheme.typography.labelSmall)
                        Text(
                            "${prep.openFollowUps.size}",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (prep.openFollowUps.isNotEmpty()) Gold400 else Color(0xFF34D399)
                        )
                    }
                }

                // 6-Column my.scouting strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "MY.SCOUTING METRICS (${prep.enteredMetricsCount}/6)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Gold400,
                        fontWeight = FontWeight.ExtraBold
                    )
                    TextButton(
                        onClick = {
                            onDismiss()
                            onOpenQuickSetup(unit.id)
                        }
                    ) {
                        Text("Edit / 1-Paste →", style = MaterialTheme.typography.labelSmall)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(12.dp))
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        listOf(
                            "Trn" to ("training" to prep.metrics.training),
                            "Size" to ("size" to prep.metrics.size),
                            "Grw" to ("growth" to prep.metrics.growth),
                            "Adv/Ldr" to ("advancementsLeadership" to prep.metrics.advancementsLeadership),
                            "Outdoor" to ("outdoorSuperActivity" to prep.metrics.outdoorSuperActivity),
                            "Ret" to ("retention" to prep.metrics.retention)
                        ).forEach { (lbl, pair) ->
                            val isRet = pair.first == "retention"
                            val delta = prep.deltas[pair.first]
                            Column(
                                modifier = Modifier
                                    .width(74.dp)
                                    .background(if (isRet) Color(0xFF003F87) else Color.White)
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = lbl,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isRet) Color.White else Color(0xFF475569)
                                )
                                Text(
                                    text = prep.metrics.cellOrDash(pair.second),
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isRet) Color.White else Color(0xFF0F172A)
                                )
                                if (delta != null) {
                                    Text(
                                        text = delta.deltaLabel,
                                        fontSize = 9.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isRet) Color(0xFFA7F3D0) else Color(0xFF166534)
                                    )
                                }
                            }
                        }
                    }
                }

                // Open Follow-Ups
                TonalListTile {
                    Text(
                        text = "OPEN FOLLOW-UP COMMITMENTS (${prep.openFollowUps.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = Gold400,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (prep.openFollowUps.isEmpty()) {
                        Text(
                            "Zero open follow-ups pending for ${prep.badgeLabel}.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        prep.openFollowUps.forEach { f ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(f.followUpAction, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Logged ${f.contactDate}" + if (f.followUpDueDate.isNotBlank()) " · Due ${f.followUpDueDate}" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                SmallActionPill(
                                    text = "✓ Done",
                                    containerColor = Color(0xFF14532D),
                                    contentColor = Color(0xFF86EFAC),
                                    onClick = {
                                        onToggleFollowUpCompleted(f.contactId)
                                        onToast("Marked follow-up completed!")
                                    }
                                )
                            }
                        }
                    }
                }

                // Adult Key-3 Quick Call / SMS / Email
                TonalListTile {
                    Text(
                        text = "ADULT KEY-3 LEADERS (${prep.namedLeaders.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF34D399),
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (prep.namedLeaders.isEmpty()) {
                        Text(
                            "No adult Key-3 names entered yet — tap Edit / 1-Paste above.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        prep.namedLeaders.forEach { ldr ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ldr.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.ExtraBold)
                                    Text(ldr.role, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (ldr.phone.isNotBlank()) {
                                        SmallActionPill(
                                            text = "Call",
                                            onClick = {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${ldr.phone}")))
                                                }
                                            }
                                        )
                                        SmallActionPill(
                                            text = "SMS",
                                            onClick = {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${ldr.phone}")))
                                                }
                                            }
                                        )
                                    }
                                    if (ldr.email.isNotBlank()) {
                                        SmallActionPill(
                                            text = "Email",
                                            onClick = {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${ldr.email}")))
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (unit.confidentialCoachingNote.isNotBlank()) {
                    TonalListTile {
                        Text(
                            text = "PRIVATE COMMISSIONER MEMORY (NEVER EXPORTED)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Gold400,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = FieldhouseV310Logic.maskConfidentialText(
                                unit.confidentialCoachingNote,
                                state.privacyBlurMode
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val txt = FieldhouseWave2Logic.formatParkingLotPrepShareText(prep)
                            wave2Copy(context, "${prep.badgeLabel} Prep Brief", txt)
                            onToast("Copied ${prep.badgeLabel} Prep Card")
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Copy Brief", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            FieldhouseCoachingAndReport.openGoogleMapsNavigation(
                                context,
                                unit.meetingAddress.ifBlank { unit.meetingLocation }
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Maps", fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val goalSeed = if (prep.openFollowUps.isNotEmpty()) {
                        "Checked in on prior follow-up: ${prep.openFollowUps.joinToString("; ") { it.followUpAction }}"
                    } else {
                        prep.lastContact?.collaborativeGoals.orEmpty()
                    }
                    onDismiss()
                    onStartVisitLog(
                        unit.id,
                        ContactPrefillKt(strengths = "", goals = goalSeed, followUp = "")
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = Gold400, contentColor = Pine950)
            ) {
                Text("+ Start Visit Log", fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

// ============================================================================
// 3. WAVE 2 ITEMS 4, 5 & 6: FOLLOW-UP INBOX, YPT/CHARTER RADAR & 6:15 BRIEF CARD
// ============================================================================
@Composable
fun Wave2FollowUpAndYptRadarBentoCard(
    state: FieldhouseState,
    onUpdateState: (FieldhouseState) -> Unit,
    onSelectUnit: (String) -> Unit,
    onEditContact: (UnitContactEntry) -> Unit,
    onOpenBatchMetrics: () -> Unit,
    onOpenParkingLotPrep: (String) -> Unit,
    onOpenQrSheet: (AndroidQrSheetPayload) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var activeDeck by remember { mutableStateOf("followups") }
    var editingDatesUnitId by remember { mutableStateOf<String?>(null) }

    val followUps = remember(state.contacts) {
        FieldhouseWave2Logic.getOpenFollowUpInboxItems(state.contacts)
    }
    val overdueCount = remember(followUps) { followUps.count { it.urgency == "overdue" } }
    val radarAlerts = remember(state.units) {
        FieldhouseWave2Logic.scanAdultYptAndCharterRadar(state.units)
    }
    val attentionAlerts = remember(radarAlerts) {
        radarAlerts.filter { it.severity != "healthy" }
    }
    val huddleBrief = remember(state) {
        FieldhouseWave2Logic.buildSixFifteenCommissionerHuddleBrief(state)
    }

    BentoCard {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "WAVE 2 • COMMISSIONER CADENCE & JAN 1 ZERO-GRACE RADAR",
                style = MaterialTheme.typography.labelSmall,
                color = Gold400,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Follow-Up Inbox, YPT Radar & 6:15 Brief",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SmallActionPill(
                text = "Batch Paste 6 Units",
                icon = Icons.Rounded.ContentPaste,
                containerColor = Gold400,
                contentColor = Pine950,
                onClick = onOpenBatchMetrics
            )
            SmallActionPill(
                text = "Parking-Lot Prep",
                icon = Icons.Rounded.AutoAwesome,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                onClick = { onOpenParkingLotPrep(state.units.firstOrNull()?.id ?: "pack-307") }
            )
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = activeDeck == "followups",
                onClick = { activeDeck = "followups" },
                label = {
                    Text(
                        "Follow-Ups (${followUps.size}${if (overdueCount > 0) " · $overdueCount Overdue" else ""})",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
            FilterChip(
                selected = activeDeck == "ypt",
                onClick = { activeDeck = "ypt" },
                label = {
                    Text(
                        "YPT & Charter (${attentionAlerts.size} Due)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
            FilterChip(
                selected = activeDeck == "huddle",
                onClick = { activeDeck = "huddle" },
                label = {
                    Text(
                        "6:15 PM Andy & Abby Brief",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }

        when (activeDeck) {
            "followups" -> {
                if (followUps.isEmpty()) {
                    TonalListTile {
                        Text(
                            "All unit follow-up commitments are clear! Any follow-up action entered on a visit log appears here automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF34D399)
                        )
                    }
                } else {
                    followUps.forEach { item ->
                        val rawEntry = state.contacts.firstOrNull { it.id == item.contactId }
                        val dueLabel = when {
                            item.daysUntilDue == null -> "No due date"
                            item.daysUntilDue < 0L -> "Overdue ${kotlin.math.abs(item.daysUntilDue)}d (${item.followUpDueDate})"
                            item.daysUntilDue == 0L -> "Due Today (${item.followUpDueDate})"
                            else -> "Due in ${item.daysUntilDue}d (${item.followUpDueDate})"
                        }
                        TonalListTile {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { onSelectUnit(item.unitId) },
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text(item.badgeLabel, fontWeight = FontWeight.ExtraBold, color = Gold400)
                                }
                                StatusCapsule(
                                    text = dueLabel,
                                    containerColor = if (item.urgency == "overdue") Color(0xFF7F1D1D) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = if (item.urgency == "overdue") Color(0xFFFCA5A5) else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(item.followUpAction, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "From ${item.contactDate} · ${item.leadersSpokenWith}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (rawEntry != null) {
                                        SmallActionPill(
                                            text = "Edit",
                                            onClick = { onEditContact(rawEntry) }
                                        )
                                    }
                                    SmallActionPill(
                                        text = "✓ Done",
                                        containerColor = Color(0xFF14532D),
                                        contentColor = Color(0xFF86EFAC),
                                        onClick = {
                                            val now = Instant.now().toString()
                                            onUpdateState(
                                                state.copy(
                                                    contacts = state.contacts.map {
                                                        if (it.id == item.contactId) it.copy(followUpCompleted = true, updatedAt = now) else it
                                                    },
                                                    updatedAt = now
                                                )
                                            )
                                            onToast("Completed ${item.badgeLabel} follow-up!")
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            "ypt" -> {
                if (radarAlerts.isEmpty()) {
                    TonalListTile {
                        Text(
                            "No adult YPT/SAFEguarding or unit Charter expiration dates entered yet. Tap any unit pill below to enter real dates from my.scouting.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                } else {
                    radarAlerts.forEach { alert ->
                        val unitObj = state.units.firstOrNull { it.id == alert.unitId }
                        val tag = if (alert.daysRemaining != null && alert.daysRemaining < 0L) {
                            "EXPIRED ${kotlin.math.abs(alert.daysRemaining)}d ago"
                        } else "${alert.daysRemaining}d left (${alert.expiresOn})"
                        TonalListTile {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(alert.subjectLabel, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.ExtraBold)
                                    Text(
                                        tag,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = when (alert.severity) {
                                            "expired" -> Color(0xFFFCA5A5)
                                            "critical-30" -> Gold400
                                            "healthy" -> Color(0xFF34D399)
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                                if (unitObj != null && alert.severity != "healthy") {
                                    SmallActionPill(
                                        text = "Copy Nudge",
                                        containerColor = Gold400,
                                        contentColor = Pine950,
                                        onClick = {
                                            val unitAlerts = radarAlerts.filter { it.unitId == unitObj.id }
                                            val msg = FieldhouseWave2Logic.buildCourteousKey3RenewalNudge(
                                                unitObj,
                                                unitAlerts,
                                                state.profileOverride.name
                                            )
                                            wave2Copy(context, "${alert.badgeLabel} Renewal Nudge", msg)
                                            onToast("Copied courteous Key-3 nudge for ${alert.badgeLabel}")
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Inline Quick Date Editor by Unit
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    state.units.forEach { u ->
                        val lbl = FieldhouseWave2Logic.UNIT_MODEL_BADGE_MAP[u.id] ?: u.name
                        FilterChip(
                            selected = editingDatesUnitId == u.id,
                            onClick = { editingDatesUnitId = if (editingDatesUnitId == u.id) null else u.id },
                            label = { Text("$lbl ${if (u.charterExpiresOn.isNotBlank()) "✓" else "+ Dates"}", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                val targetUnit = state.units.firstOrNull { it.id == editingDatesUnitId }
                if (targetUnit != null) {
                    val nowIso = Instant.now().toString()
                    TonalListTile {
                        Text(
                            "${FieldhouseWave2Logic.UNIT_MODEL_BADGE_MAP[targetUnit.id] ?: targetUnit.name} — Charter & Adult YPT Dates",
                            style = MaterialTheme.typography.labelMedium,
                            color = Gold400,
                            fontWeight = FontWeight.ExtraBold
                        )
                        OutlinedTextField(
                            value = targetUnit.charterExpiresOn,
                            onValueChange = { v ->
                                onUpdateState(
                                    state.copy(
                                        units = state.units.map {
                                            if (it.id == targetUnit.id) it.copy(charterExpiresOn = v, updatedAt = nowIso) else it
                                        },
                                        updatedAt = nowIso
                                    )
                                )
                            },
                            singleLine = true,
                            label = { Text("Unit Charter Expiration (YYYY-MM-DD)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        targetUnit.leaders.forEach { ldr ->
                            OutlinedTextField(
                                value = ldr.yptExpiresOn,
                                onValueChange = { v ->
                                    onUpdateState(
                                        state.copy(
                                            units = state.units.map { u ->
                                                if (u.id != targetUnit.id) u
                                                else u.copy(
                                                    leaders = u.leaders.map { item ->
                                                        if (item.id == ldr.id) item.copy(yptExpiresOn = v, yptCurrent = v.isNotBlank()) else item
                                                    },
                                                    updatedAt = nowIso
                                                )
                                            },
                                            updatedAt = nowIso
                                        )
                                    )
                                },
                                singleLine = true,
                                label = { Text("${ldr.role}: ${ldr.name.ifBlank { "Leader" }} YPT (YYYY-MM-DD)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            "huddle" -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            wave2Copy(context, "6:15 PM Frontier Huddle Brief", huddleBrief)
                            onToast("Copied 6:15 PM Huddle Brief for Andy Rimby & Abby Wertman")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Gold400, contentColor = Pine950),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Copy for Andy & Abby", fontWeight = FontWeight.ExtraBold)
                    }
                    OutlinedButton(
                        onClick = {
                            val today = LocalDate.now().toString()
                            onOpenQrSheet(
                                AndroidQrSheetPayload(
                                    isReport = true,
                                    title = "6:15 PM Frontier Commissioner Huddle Brief",
                                    subtitle = "Andy Rimby & Abby Wertman • $today",
                                    qrText = "Frontier 6-Unit Huddle ($today)",
                                    fullText = huddleBrief
                                )
                            )
                        }
                    ) {
                        Text("PDF / QR", fontWeight = FontWeight.Bold)
                    }
                }

                TonalListTile {
                    Text(
                        text = huddleBrief,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}
