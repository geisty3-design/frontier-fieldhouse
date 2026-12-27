package com.chadgeist.frontierfieldhouse.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.chadgeist.frontierfieldhouse.model.*
import com.chadgeist.frontierfieldhouse.ui.components.BentoCard
import com.chadgeist.frontierfieldhouse.ui.components.SmallActionPill
import com.chadgeist.frontierfieldhouse.ui.components.TonalListTile
import com.chadgeist.frontierfieldhouse.ui.theme.Gold400
import com.chadgeist.frontierfieldhouse.ui.theme.Pine950
import com.chadgeist.frontierfieldhouse.util.FieldhouseWave4Logic
import java.io.File

private fun wave4Copy(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun wave4ShareHtml(
    context: Context,
    filename: String,
    title: String,
    plainSummary: String,
    html: String,
    onToast: (String) -> Unit
) {
    runCatching {
        val dir = File(context.cacheDir, "shared_html").apply { mkdirs() }
        val file = File(dir, filename)
        file.writeText(html, Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/html"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, plainSummary)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }.onFailure {
        wave4Copy(context, title, plainSummary)
        onToast("Copied Official District Standings to clipboard")
    }
}

// ============================================================================
// 1. WAVE 4 (V5.0.0) ITEM 1: PAIRED-UNIT (358B & 585F) & CHARTER-PARTNER SYNERGY
// ============================================================================

@Composable
fun Wave4PairedCharterSynergyBentoCard(
    state: FieldhouseState,
    onUpdateWave4: (Wave4OperationsStateKt) -> Unit,
    onOpenPairedVisitLog: ((String) -> Unit)? = null,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val families = remember(
        state.units,
        state.contacts,
        state.commissionerRecognition,
        state.wave3Operations,
        state.wave4Operations
    ) {
        FieldhouseWave4Logic.evaluatePairedCharterFamilies(state)
    }
    val w4 = state.wave4Operations

    BentoCard {
        Text(
            text = "V5.0 WAVE 4 • PAIRED PACK + TROOP & CHARTER-PARTNER SYNERGY",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "358B & 585F Paired Scouting Families — COR Impact Briefs",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )

        families.forEach { fam ->
            val is358 = fam.familyKey == "358"
            val packM = fam.pack?.unitMetrics ?: OfficialUnitMetricsKt()
            val troopM = fam.troop?.unitMetrics ?: OfficialUnitMetricsKt()

            TonalListTile {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = fam.familyBadge,
                            style = MaterialTheme.typography.labelLarge,
                            color = Gold400,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = fam.sharedCharterPartner +
                                if (fam.sharedCorName.isNotBlank()) " • COR: ${fam.sharedCorName}" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (onOpenPairedVisitLog != null) {
                            SmallActionPill(
                                text = "+ Paired Log",
                                onClick = {
                                    onOpenPairedVisitLog(if (is358) "paired-358" else "paired-585")
                                }
                            )
                        }
                        SmallActionPill(
                            text = "COR Brief",
                            icon = Icons.Rounded.ContentCopy,
                            containerColor = Gold400,
                            contentColor = Pine950,
                            onClick = {
                                wave4Copy(
                                    context,
                                    "${fam.familyBadge} COR Impact Brief",
                                    FieldhouseWave4Logic.buildCharterPartnerImpactBrief(state, fam.familyKey)
                                )
                                onToast("Copied ${fam.familyBadge} COR Impact Brief")
                            }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = if (is358) "Pack 358B" else "Pack 585F",
                                style = MaterialTheme.typography.labelMedium,
                                color = Gold400,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Visits ${fam.packContactsInWindow}/5+ · Metrics ${fam.packMetricsEntered}/6",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "Size ${packM.cellOrDash(packM.size)} · Ret ${packM.cellOrDash(packM.retention)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = if (is358) "Troop 358B" else "Troop 585F",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF34D399),
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Visits ${fam.troopContactsInWindow}/5+ · Metrics ${fam.troopMetricsEntered}/6",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "Size ${troopM.cellOrDash(troopM.size)} · Ret ${troopM.cellOrDash(troopM.retention)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Den Chiefs:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                        SmallActionPill(
                            text = "−",
                            onClick = {
                                onUpdateWave4(
                                    if (is358) w4.copy(pairedDenChiefCount358 = maxOf(0, w4.pairedDenChiefCount358 - 1))
                                    else w4.copy(pairedDenChiefCount585 = maxOf(0, w4.pairedDenChiefCount585 - 1))
                                )
                            }
                        )
                        Text(
                            text = "${fam.denChiefCount}",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold
                        )
                        SmallActionPill(
                            text = "+",
                            containerColor = Gold400,
                            contentColor = Pine950,
                            onClick = {
                                onUpdateWave4(
                                    if (is358) w4.copy(pairedDenChiefCount358 = w4.pairedDenChiefCount358 + 1)
                                    else w4.copy(pairedDenChiefCount585 = w4.pairedDenChiefCount585 + 1)
                                )
                            }
                        )
                    }

                    OutlinedTextField(
                        value = fam.jointEventDate,
                        onValueChange = { next ->
                            onUpdateWave4(
                                if (is358) w4.copy(pairedJointEventDate358 = next)
                                else w4.copy(pairedJointEventDate585 = next)
                            )
                        },
                        label = { Text("Joint Date YYYY-MM-DD") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

// ============================================================================
// 2. WAVE 4 (V5.0.0) ITEM 2: MULTI-STATION KLONDIKE LEADERBOARD & CERTIFICATES
// ============================================================================

@Composable
fun Wave4KlondikeLeaderboardAndCertsBentoCard(
    state: FieldhouseState,
    onUpdateWave4: (Wave4OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val rows = remember(state.stationJudge, state.wave4Operations.klondikeEventTitleOverride) {
        FieldhouseWave4Logic.evaluateKlondikeMultiStationLeaderboard(state)
    }
    val w4 = state.wave4Operations

    BentoCard {
        Text(
            text = "V5.0 WAVE 4 • MULTI-STATION KLONDIKE & FIRST AID PODIUM + CERTS",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "District Patrol Standings & Tie-Breaker (${rows.size} Patrols)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )

        OutlinedTextField(
            value = w4.klondikeEventTitleOverride,
            onValueChange = { onUpdateWave4(w4.copy(klondikeEventTitleOverride = it)) },
            label = { Text("Certificate Event Header (Optional Override)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        if (rows.isEmpty()) {
            Text(
                text = "No patrol station scores entered yet. Score patrols in Station Judge or on Pixel Watch 4 to populate standings and printable certificates.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            rows.forEach { r ->
                TonalListTile {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(if (r.rank == 1) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "#${r.rank}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (r.rank == 1) Pine950 else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Column {
                                Text(r.unitAndPatrolName, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
                                Text(
                                    text = "${r.stationsCompleted} stn · Avg ${r.averageScore}/100 · ${r.ribbonTier}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = "${r.totalPoints} pts",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            color = Gold400
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = {
                    wave4Copy(
                        context,
                        "District Patrol Standings",
                        FieldhouseWave4Logic.formatKlondikeOfficialResultsText(state)
                    )
                    onToast("Copied Official District Patrol Standings")
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Copy Standings", fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = {
                    val html = FieldhouseWave4Logic.buildKlondikeAwardCertificatesHtml(state)
                    val plain = FieldhouseWave4Logic.formatKlondikeOfficialResultsText(state)
                    wave4ShareHtml(
                        context = context,
                        filename = "Frontier-District-Patrol-Award-Certificates.html",
                        title = "Frontier District Patrol Award Certificates",
                        plainSummary = plain,
                        html = html,
                        onToast = onToast
                    )
                },
                enabled = rows.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = Gold400, contentColor = Pine950),
                modifier = Modifier.weight(1f)
            ) {
                Text("Share Certs (.HTML)", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

// ============================================================================
// 3. WAVE 4 (V5.0.0) ITEM 3: POST-RT RECAP & 3-MONTH ABSENCE OUTREACH
// ============================================================================

@Composable
fun Wave4PostRtRecapAndMissingOutreachBentoCard(
    state: FieldhouseState,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val outreach = remember(state.districtOpsV410, state.roundtable) {
        FieldhouseWave4Logic.evaluatePostRtOutreach(state)
    }

    BentoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "V5.0 WAVE 4 • POST-RT RECAP & 3-MONTH ABSENCE TRIAGE",
                    style = MaterialTheme.typography.labelSmall,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Absent-Unit Handout Follow-Up (${outreach.missingMySix.size}/6 Absent)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            SmallActionPill(
                text = "3-Mo Triage (${outreach.missingThreePlusMonthCodes.size})",
                icon = Icons.Rounded.ContentCopy,
                onClick = {
                    wave4Copy(
                        context,
                        "Frontier 3-Month RT Absence Triage",
                        FieldhouseWave4Logic.buildThreeMonthMissingStaffTriageText(state)
                    )
                    onToast("Copied 3+ Month Absence Triage for Andy & Abby")
                }
            )
        }

        if (outreach.missingMySix.isEmpty()) {
            Text(
                text = "✓ All 6 of your assigned Frontier units are marked present at Roundtable!",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF34D399),
                fontWeight = FontWeight.Bold
            )
        } else {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                outreach.missingMySix.forEach { u ->
                    SmallActionPill(
                        text = "Recap: ${u.badgeLabel}",
                        icon = Icons.Rounded.Send,
                        containerColor = Gold400,
                        contentColor = Pine950,
                        onClick = {
                            wave4Copy(
                                context,
                                "${u.badgeLabel} Post-RT Recap",
                                FieldhouseWave4Logic.buildPostRtAbsentUnitRecapText(state, u.badgeLabel)
                            )
                            onToast("Copied Post-Roundtable Recap for ${u.badgeLabel}")
                        }
                    )
                }
            }
        }
    }
}

// ============================================================================
// 4. WAVE 4 (V5.0.0) ITEM 4: 14-DAY HEADER MILESTONE RADAR FULL CRUD MANAGER
// ============================================================================

@Composable
fun Wave4MilestoneRadarCrudBentoCard(
    milestones: List<DistrictMilestone>,
    frontierOnly: Boolean,
    onReplaceMilestones: (List<DistrictMilestone>) -> Unit,
    onToast: (String) -> Unit
) {
    var titleDraft by remember { mutableStateOf("") }
    var dateDraft by remember { mutableStateOf("") }
    var categoryDraft by remember { mutableStateOf("Roundtable") }
    var editingId by remember { mutableStateOf<String?>(null) }
    var confirmDeleteId by remember { mutableStateOf<String?>(null) }

    val visible = remember(milestones, frontierOnly) {
        if (frontierOnly) milestones.filter { it.isFrontier } else milestones
    }

    BentoCard {
        Text(
            text = "V5.0 WAVE 4 • 14-DAY HEADER MILESTONE RADAR MANAGER (ZERO GOOGLE WRITES)",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Add, Edit, or Remove Upcoming Milestones (${visible.size} Shown)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )

        OutlinedTextField(
            value = titleDraft,
            onValueChange = { titleDraft = it },
            label = { Text("Milestone Title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = dateDraft,
                onValueChange = { dateDraft = it },
                label = { Text("Date YYYY-MM-DD") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    if (titleDraft.isBlank() || dateDraft.isBlank()) {
                        onToast("Enter a title and YYYY-MM-DD date")
                        return@Button
                    }
                    val created = DistrictMilestone(
                        id = "ms-manual-${System.currentTimeMillis()}",
                        title = titleDraft.trim(),
                        date = dateDraft.trim(),
                        category = categoryDraft,
                        isFrontier = categoryDraft != "Council"
                    )
                    onReplaceMilestones(FieldhouseWave4Logic.upsertDistrictMilestoneInList(milestones, created))
                    titleDraft = ""
                    dateDraft = ""
                    onToast("Added \"${created.title}\" (${created.date})")
                },
                colors = ButtonDefaults.buttonColors(containerColor = Gold400, contentColor = Pine950)
            ) {
                Text("+ Add", fontWeight = FontWeight.ExtraBold)
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("Roundtable", "Commissioner", "Troop 377", "2027 Policy", "Council").forEach { cat ->
                FilterChip(
                    selected = categoryDraft == cat,
                    onClick = { categoryDraft = cat },
                    label = { Text(cat, fontWeight = FontWeight.Bold) }
                )
            }
        }

        visible.take(12).forEach { ms ->
            val isEdit = editingId == ms.id
            val isDel = confirmDeleteId == ms.id
            TonalListTile {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${ms.date} • ${ms.title} [${if (ms.isFrontier) "Frontier" else "Council"}]",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SmallActionPill(
                            text = if (isEdit) "Done" else "Edit",
                            onClick = { editingId = if (isEdit) null else ms.id }
                        )
                        if (isDel) {
                            SmallActionPill(
                                text = "Confirm",
                                containerColor = Color(0xFFDC2626),
                                contentColor = Color.White,
                                onClick = {
                                    onReplaceMilestones(FieldhouseWave4Logic.deleteDistrictMilestoneFromList(milestones, ms.id))
                                    confirmDeleteId = null
                                    onToast("Removed \"${ms.title}\"")
                                }
                            )
                        } else {
                            SmallActionPill(
                                text = "✕",
                                contentColor = Color(0xFFFCA5A5),
                                onClick = { confirmDeleteId = ms.id }
                            )
                        }
                    }
                }
                if (isEdit) {
                    OutlinedTextField(
                        value = ms.title,
                        onValueChange = {
                            onReplaceMilestones(FieldhouseWave4Logic.upsertDistrictMilestoneInList(milestones, ms.copy(title = it)))
                        },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = ms.date,
                        onValueChange = {
                            onReplaceMilestones(FieldhouseWave4Logic.upsertDistrictMilestoneInList(milestones, ms.copy(date = it)))
                        },
                        label = { Text("YYYY-MM-DD") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

// ============================================================================
// 5. WAVE 4 (V5.0.0) ITEM 5: TROOP 377F 2027 HMSR SUMMER CAMP READINESS COMMAND
// ============================================================================

@Composable
fun Wave4HmsrSummerCampReadinessBentoCard(
    state: FieldhouseState,
    onUpdateHmsrCamp: (HmsrSummerCampState) -> Unit,
    onUpdateWave4: (Wave4OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val model = remember(state.hmsrCamp, state.wave4Operations) {
        FieldhouseWave4Logic.evaluateHmsrSummerCampReadiness(state)
    }
    val w4 = state.wave4Operations
    val hmsr = state.hmsrCamp

    fun updateDay(day: String, regDelta: Int, femDelta: Int) {
        val cur = w4.hmsrDailyAdultCoverage[day] ?: HmsrDailyAdultCoverageKt(day)
        val updated = cur.copy(
            registered21PlusCount = maxOf(0, cur.registered21PlusCount + regDelta),
            female21PlusCount = maxOf(0, cur.female21PlusCount + femDelta)
        )
        val nextMap = w4.hmsrDailyAdultCoverage.toMutableMap().apply { put(day, updated) }
        onUpdateWave4(w4.copy(hmsrDailyAdultCoverage = nextMap))
    }

    BentoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "V5.0 WAVE 4 • 2027 HMSR SUMMER CAMP SPLIT-SHIFT & PART C COMMAND",
                    style = MaterialTheme.typography.labelSmall,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = model.compactCoverageBadge,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            SmallActionPill(
                text = "Copy Update",
                icon = Icons.Rounded.ContentCopy,
                containerColor = Gold400,
                contentColor = Pine950,
                onClick = {
                    wave4Copy(
                        context,
                        "Troop 377F HMSR Readiness Update",
                        FieldhouseWave4Logic.buildHmsrParentReadinessUpdateText(state)
                    )
                    onToast("Copied Troop 377F HMSR Parent Readiness Update")
                }
            )
        }

        TonalListTile {
            listOf(
                Triple("Early-Bird Deposits", w4.hmsrPaidEarlyBirdCount) { d: Int ->
                    onUpdateWave4(w4.copy(hmsrPaidEarlyBirdCount = maxOf(0, w4.hmsrPaidEarlyBirdCount + d)))
                },
                Triple("Regular Deposits", w4.hmsrPaidRegularCount) { d: Int ->
                    onUpdateWave4(w4.copy(hmsrPaidRegularCount = maxOf(0, w4.hmsrPaidRegularCount + d)))
                },
                Triple("Campership Requests", w4.hmsrCampershipRequestedCount) { d: Int ->
                    onUpdateWave4(w4.copy(hmsrCampershipRequestedCount = maxOf(0, w4.hmsrCampershipRequestedCount + d)))
                },
                Triple("Part C Physicals (${model.youthPartCGap} due)", hmsr.youthPartCPhysicalCount) { d: Int ->
                    onUpdateHmsrCamp(hmsr.copy(youthPartCPhysicalCount = maxOf(0, hmsr.youthPartCPhysicalCount + d)))
                }
            ).forEach { (lbl, count, fn) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(lbl, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SmallActionPill(text = "−", onClick = { fn(-1) })
                        Text("$count", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold)
                        SmallActionPill(text = "+", containerColor = Gold400, contentColor = Pine950, onClick = { fn(1) })
                    }
                }
            }
        }

        FilterChip(
            selected = w4.hmsrFemaleYouthAttending,
            onClick = { onUpdateWave4(w4.copy(hmsrFemaleYouthAttending = !w4.hmsrFemaleYouthAttending)) },
            label = {
                Text(
                    if (w4.hmsrFemaleYouthAttending) "✓ Female Scouts Attending (1+ Female 21+ Req Overnight)"
                    else "Female Scouts Attending: Off",
                    fontWeight = FontWeight.Bold
                )
            }
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            model.dailyCoverage.forEach { d ->
                val bg = if (d.dayCompliant) Color(0xFF064E3B) else MaterialTheme.colorScheme.surfaceContainerHigh
                val bCol = if (d.dayCompliant) Color(0xFF34D399) else Color.Transparent
                Column(
                    modifier = Modifier
                        .width(104.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(bg)
                        .border(1.dp, bCol, RoundedCornerShape(14.dp))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${d.day} ${if (d.dayCompliant) "✓" else "⚠"}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text("21+ Ldrs: ${d.registered21PlusCount}", style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        SmallActionPill(text = "−", onClick = { updateDay(d.day, -1, 0) })
                        SmallActionPill(text = "+", containerColor = Gold400, contentColor = Pine950, onClick = { updateDay(d.day, 1, 0) })
                    }
                    if (w4.hmsrFemaleYouthAttending) {
                        Text("Fem 21+: ${d.female21PlusCount}", style = MaterialTheme.typography.labelSmall, color = Gold400)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            SmallActionPill(text = "−", onClick = { updateDay(d.day, 0, -1) })
                            SmallActionPill(text = "+", onClick = { updateDay(d.day, 0, 1) })
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 6. WAVE 4 (V5.0.0) ITEM 6: JAN 1, 2027 ADVANCEMENT GRANDFATHERING REFEREE
// ============================================================================

@Composable
fun Wave4Jan2027AdvancementRefereeBentoCard(
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var scenarioId by remember { mutableStateOf("rank-underway-before-jan1") }
    val ruling = remember(scenarioId) {
        FieldhouseWave4Logic.getPolicy2027RefereeRuling(scenarioId)
    }

    BentoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "V5.0 WAVE 4 • JAN 1, 2027 ADVANCEMENT & GTSS REFEREE",
                    style = MaterialTheme.typography.labelSmall,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Grandfathering & Early-2027 Policy Rulings",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            SmallActionPill(
                text = "Copy Ruling",
                icon = Icons.Rounded.Gavel,
                containerColor = Gold400,
                contentColor = Pine950,
                onClick = {
                    wave4Copy(
                        context,
                        ruling.shortTitle,
                        "${ruling.shareableExplanation}\nCitation: ${ruling.citation}"
                    )
                    onToast("Copied \"${ruling.shortTitle}\" ruling & citation")
                }
            )
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FieldhouseWave4Logic.POLICY_2027_REFEREE_RULINGS.forEach { item ->
                FilterChip(
                    selected = scenarioId == item.id,
                    onClick = { scenarioId = item.id },
                    label = { Text(item.shortTitle, fontWeight = FontWeight.Bold) }
                )
            }
        }

        TonalListTile {
            Text(
                text = "${ruling.verdictBadge} • ${ruling.citation}",
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFF34D399),
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = ruling.rulingSummary,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold
            )
            ruling.actionBullets.forEach { b ->
                Text(
                    text = "• $b",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
