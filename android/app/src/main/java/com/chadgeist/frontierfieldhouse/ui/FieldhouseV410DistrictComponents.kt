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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.chadgeist.frontierfieldhouse.model.*
import com.chadgeist.frontierfieldhouse.ui.theme.Gold400
import com.chadgeist.frontierfieldhouse.ui.theme.Pine950
import com.chadgeist.frontierfieldhouse.util.FieldhouseV410DistrictLogic
import kotlinx.coroutines.delay
import java.io.File
import java.time.Instant
import java.time.LocalDate

private fun v410Copy(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun v410ShareHtml(
    context: Context,
    filename: String,
    title: String,
    plainSummary: String,
    html: String,
    onToast: (String) -> Unit
) {
    runCatching {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val htmlFile = File(exportDir, filename)
        htmlFile.writeText(html)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            htmlFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/html"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, plainSummary)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, title))
    }.onFailure {
        v410Copy(context, title, plainSummary)
        onToast("Copied Troop 377F Welcome Guide to clipboard")
    }
}

// ============================================================================
// 1. FRONTIER DISTRICT (05) 44-UNIT MASTER DIRECTORY, RT ROLL-CALL & MATCHMAKER
// ============================================================================

@Composable
fun Frontier44UnitMasterDirectoryBentoCard(
    state: FieldhouseState,
    onUpdateV410: (DistrictOpsV410StateKt) -> Unit,
    onQueuePatrolForEvent: (String) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val v410 = state.districtOpsV410
    val resolvedUnits = remember(state.districtOpsV410, state.units) {
        FieldhouseV410DistrictLogic.getResolvedFrontier44Units(state)
    }
    val metrics = remember(v410) {
        FieldhouseV410DistrictLogic.computeFrontierRollCallMetrics(v410)
    }

    var subMode by remember { mutableStateOf("rollcall") } // "rollcall" | "matchmaker"
    var filterKey by remember { mutableStateOf("all") }
    var searchQuery by remember { mutableStateOf("") }
    var monthStamp by remember {
        mutableStateOf(
            state.roundtable.nextMeetingDate.take(7).ifBlank { LocalDate.now().toString().take(7) }
        )
    }
    var matchProgram by remember { mutableStateOf("Troop") } // "All" | "Pack" | "Troop"
    var matchModel by remember { mutableStateOf("All") }
    var familyNeedNote by remember { mutableStateOf("Spring AOL Bridging / Schedule Fit") }

    val presentSet = remember(v410.rtPresentUnitCodes) { v410.rtPresentUnitCodes.toSet() }
    val missingSet = remember(metrics.missingThreePlusMonthsCodes) {
        metrics.missingThreePlusMonthsCodes.toSet()
    }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "V4.1 • DISTRICT 05 (18 PACKS • 26 TROOPS & 0022)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Gold400,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Frontier 44-Unit Directory & RT Roll-Call",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = subMode == "rollcall",
                    onClick = { subMode = "rollcall" },
                    label = { Text("RT Roll-Call (44)", fontWeight = FontWeight.Bold) }
                )
                FilterChip(
                    selected = subMode == "matchmaker",
                    onClick = { subMode = "matchmaker" },
                    label = { Text("AOL Matchmaker", fontWeight = FontWeight.Bold) }
                )
            }

            // Live Representation Strip
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Tonight at Oley RT: ${metrics.presentCount}/${metrics.totalUnits} (${metrics.representationPct}%) • Packs ${metrics.presentPacksCount}/${metrics.totalPacks} • Troops/0022 ${metrics.presentTroopsCount}/${metrics.totalTroops}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    LinearProgressIndicator(
                        progress = { (metrics.representationPct / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = Color(0xFF34D399)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = monthStamp,
                            onValueChange = { monthStamp = it.take(7) },
                            label = { Text("YYYY-MM") },
                            singleLine = true,
                            modifier = Modifier.width(120.dp)
                        )
                        FilledTonalButton(
                            onClick = {
                                val key = monthStamp.trim().ifBlank { LocalDate.now().toString().take(7) }
                                val nextHist = v410.rtAttendanceHistoryByMonth.toMutableMap().apply {
                                    put(key, v410.rtPresentUnitCodes)
                                }
                                onUpdateV410(v410.copy(rtAttendanceHistoryByMonth = nextHist))
                                onToast("Saved $key Roll-Call (${v410.rtPresentUnitCodes.size}/44)")
                            }
                        ) {
                            Text("Save Month", fontWeight = FontWeight.Bold)
                        }
                        FilledTonalButton(
                            onClick = {
                                val txt = FieldhouseV410DistrictLogic.formatFrontierRollCallForAndy(
                                    state,
                                    monthStamp
                                )
                                v410Copy(context, "Frontier RT Roll-Call", txt)
                                onToast("Copied 44-unit RT Roll-Call summary for Andy Rimby")
                            }
                        ) {
                            Text("Copy", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search 44 units (307F, 377F, 529B, 0022, UC...)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (subMode == "rollcall") {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "all" to "All (${metrics.totalUnits})",
                        "packs" to "Packs (${metrics.totalPacks})",
                        "troops" to "Troops & 0022 (${metrics.totalTroops})",
                        "present" to "Checked In (${metrics.presentCount})",
                        "missing3" to "Missing 3+ Mos (${metrics.missingThreePlusMonthsCodes.size})",
                        "my6" to "My 6 Units"
                    ).forEach { (k, lbl) ->
                        FilterChip(
                            selected = filterKey == k,
                            onClick = { filterKey = k },
                            label = { Text(lbl) }
                        )
                    }
                }

                val shown = resolvedUnits.filter { u ->
                    val q = searchQuery.trim().lowercase()
                    val passFilter = when (filterKey) {
                        "packs" -> u.entry.program == "Pack"
                        "troops" -> u.entry.program == "Troop"
                        "present" -> presentSet.contains(u.entry.unitCode)
                        "missing3" -> missingSet.contains(u.entry.unitCode)
                        "my6" -> u.entry.isChadsAssignedSix
                        else -> true
                    }
                    val passQuery = q.isEmpty() ||
                        u.entry.displayLabel.lowercase().contains(q) ||
                        u.entry.designation.lowercase().contains(q) ||
                        u.assignedUc.lowercase().contains(q) ||
                        u.corridorNote.lowercase().contains(q)
                    passFilter && passQuery
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    shown.forEach { u ->
                        val checked = presentSet.contains(u.entry.unitCode)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (checked) Color(0xFF064E3B) else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    val next = if (checked) {
                                        v410.rtPresentUnitCodes - u.entry.unitCode
                                    } else {
                                        v410.rtPresentUnitCodes + u.entry.unitCode
                                    }
                                    onUpdateV410(v410.copy(rtPresentUnitCodes = next))
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${if (checked) "✓ " else ""}${u.entry.displayLabel} · ${u.entry.modelTag}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "UC: ${u.assignedUc} • ${u.corridorNote}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (u.entry.program == "Troop") {
                                    TextButton(
                                        onClick = {
                                            onQueuePatrolForEvent("${u.entry.displayLabel} • Patrol")
                                            onToast("Queued ${u.entry.displayLabel} in Event Dispatch")
                                        }
                                    ) {
                                        Text("+Patrol", color = Gold400, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("All", "Troop", "Pack").forEach { prog ->
                        FilterChip(
                            selected = matchProgram == prog,
                            onClick = { matchProgram = prog },
                            label = { Text(prog) }
                        )
                    }
                    listOf("All", "Family (F)", "Boys (B)", "Girls (G)", "Crew / 0022").forEach { m ->
                        FilterChip(
                            selected = matchModel == m,
                            onClick = { matchModel = m },
                            label = { Text(if (m == "All") "Any Model" else m) }
                        )
                    }
                }

                OutlinedTextField(
                    value = familyNeedNote,
                    onValueChange = { familyNeedNote = it },
                    label = { Text("Referral Focus (Zero Youth PII)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        val txt = FieldhouseV410DistrictLogic.buildAolAndFamilyMatchSheetText(
                            resolvedUnits,
                            v410.selectedMatchUnitCodes,
                            familyNeedNote
                        )
                        v410Copy(context, "Frontier 3-Unit Visit Sheet", txt)
                        onToast("Copied ${v410.selectedMatchUnitCodes.size}-unit family visit sheet")
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Gold400,
                        contentColor = Pine950
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Copy Parent 3-Unit Visit Sheet (${v410.selectedMatchUnitCodes.size}/3)",
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                val matchCandidates = resolvedUnits.filter { u ->
                    val passProg = matchProgram == "All" || u.entry.program == matchProgram
                    val passMod = matchModel == "All" || u.entry.modelTag == matchModel
                    val q = searchQuery.trim().lowercase()
                    val passQ = q.isEmpty() ||
                        u.entry.displayLabel.lowercase().contains(q) ||
                        u.corridorNote.lowercase().contains(q)
                    passProg && passMod && passQ
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    matchCandidates.forEach { u ->
                        val picked = v410.selectedMatchUnitCodes.contains(u.entry.unitCode)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (picked) Color(0xFF78350F) else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    val cur = v410.selectedMatchUnitCodes
                                    if (picked) {
                                        onUpdateV410(v410.copy(selectedMatchUnitCodes = cur - u.entry.unitCode))
                                    } else if (cur.size >= 3) {
                                        onToast("Up to 3 units fit on a family visit card")
                                    } else {
                                        onUpdateV410(v410.copy(selectedMatchUnitCodes = cur + u.entry.unitCode))
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${if (picked) "★ " else ""}${u.entry.displayLabel} (${u.entry.modelTag})",
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "${u.corridorNote} • ${u.meetingNightNote}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 2. HYBRID ROUNDTABLE PRODUCER & 3-MINUTE UNIT SPOTLIGHT DECK
// ============================================================================

@Composable
fun HybridRoundtableProducerBentoCard(
    state: FieldhouseState,
    onUpdateV410: (DistrictOpsV410StateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val v410 = state.districtOpsV410
    var timerSec by remember { mutableIntStateOf(180) }
    var timerRunning by remember { mutableStateOf(false) }
    var unitPickerOpen by remember { mutableStateOf(false) }

    LaunchedEffect(timerRunning) {
        while (timerRunning && timerSec > 0) {
            delay(1000L)
            timerSec -= 1
            if (timerSec <= 0) {
                timerRunning = false
                onToast("3-Minute Unit Spotlight complete!")
            }
        }
    }

    val spotlightLabel = FieldhouseV410DistrictLogic.FRONTIER_DISTRICT_44_UNITS
        .firstOrNull { it.unitCode == v410.spotlightUnitCode }
        ?.displayLabel ?: v410.spotlightUnitCode

    val mm = (timerSec / 60).toString().padStart(2, '0')
    val ss = (timerSec % 60).toString().padStart(2, '0')

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "V4.1 • OLEY HYBRID STREAM & 3-MIN SPOTLIGHT",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF34D399),
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Hybrid Facebook Live Producer & Unit Highlight",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )

            FieldhouseV410DistrictLogic.HYBRID_RT_STREAM_ITEMS.forEach { (id, label) ->
                val done = v410.hybridStreamChecks[id] == true
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            val next = v410.hybridStreamChecks.toMutableMap().apply {
                                put(id, !done)
                            }
                            onUpdateV410(v410.copy(hybridStreamChecks = next))
                        }
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Checkbox(checked = done, onCheckedChange = null)
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            FilledTonalButton(onClick = { unitPickerOpen = true }) {
                                Text("Spotlight: $spotlightLabel ▾", fontWeight = FontWeight.Bold)
                            }
                            DropdownMenu(
                                expanded = unitPickerOpen,
                                onDismissRequest = { unitPickerOpen = false }
                            ) {
                                FieldhouseV410DistrictLogic.FRONTIER_DISTRICT_44_UNITS.forEach { u ->
                                    DropdownMenuItem(
                                        text = { Text("${u.displayLabel} (${u.modelTag})") },
                                        onClick = {
                                            unitPickerOpen = false
                                            onUpdateV410(v410.copy(spotlightUnitCode = u.unitCode))
                                        }
                                    )
                                }
                            }
                        }

                        Text(
                            text = "$mm:$ss",
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF34D399)
                        )
                    }

                    OutlinedTextField(
                        value = v410.spotlightWinNote,
                        onValueChange = { onUpdateV410(v410.copy(spotlightWinNote = it)) },
                        label = { Text("Featured unit win / outing note") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { timerRunning = !timerRunning },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Gold400,
                                contentColor = Pine950
                            )
                        ) {
                            Text(
                                if (timerRunning) "Pause" else "Start 3:00",
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                timerRunning = false
                                timerSec = 180
                            }
                        ) {
                            Text("Reset")
                        }
                        FilledTonalButton(
                            onClick = {
                                val prompt = FieldhouseV410DistrictLogic.buildUnitSpotlightPromptText(
                                    spotlightLabel,
                                    state.roundtable.nextMeetingDate
                                )
                                v410Copy(context, "Unit Spotlight Prompt", prompt)
                                onToast("Copied Spotlight prompt for $spotlightLabel")
                            }
                        ) {
                            Text("Prompt", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val post = FieldhouseV410DistrictLogic.buildHybridFacebookLiveStreamPost(state)
                    v410Copy(context, "Facebook Live RT Post", post)
                    onToast("Copied Facebook Live Roundtable stream post")
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Copy Facebook Live Stream Post", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

// ============================================================================
// 3. SCOUT QUEST (FLEETWOOD PARK) & SPRING TRAINING COMMAND PACK
// ============================================================================

@Composable
fun ScoutQuestAndSpringCommandBentoCard(
    state: FieldhouseState,
    onUpdateV410: (DistrictOpsV410StateKt) -> Unit,
    onEnsureScoutQuestActivity: (DistrictActivityCard) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val v410 = state.districtOpsV410
    val troops = remember {
        FieldhouseV410DistrictLogic.FRONTIER_DISTRICT_44_UNITS.filter { it.program == "Troop" }
    }
    val packs = remember {
        FieldhouseV410DistrictLogic.FRONTIER_DISTRICT_44_UNITS.filter { it.program == "Pack" }
    }
    val hasScoutQuest = state.districtActivities.any {
        it.id == "act-frontier-scout-quest-2027" || it.title.lowercase().contains("scout quest")
    }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "V4.1 • SPRING DISTRICT OPS (FLEETWOOD PARK)",
                style = MaterialTheme.typography.labelSmall,
                color = Gold400,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Scout Quest, Spring IOLS/BALOO & Daniel Boone Camp",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )

            if (!hasScoutQuest) {
                FilledTonalButton(
                    onClick = {
                        onEnsureScoutQuestActivity(FieldhouseV410DistrictLogic.createScoutQuestActivityCard())
                        onToast("Added Frontier Scout Quest (Fleetwood Park) to Activities Board")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("+ Add Scout Quest (Fleetwood Park) to Kanban", fontWeight = FontWeight.Bold)
                }
            }

            Text(
                text = "Station Host Troops (${v410.scoutQuestStationHostCodes.size}/26):",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                troops.forEach { t ->
                    val active = v410.scoutQuestStationHostCodes.contains(t.unitCode)
                    FilterChip(
                        selected = active,
                        onClick = {
                            val next = if (active) {
                                v410.scoutQuestStationHostCodes - t.unitCode
                            } else {
                                v410.scoutQuestStationHostCodes + t.unitCode
                            }
                            onUpdateV410(v410.copy(scoutQuestStationHostCodes = next))
                        },
                        label = { Text(t.designation) }
                    )
                }
            }

            Text(
                text = "AOL Guest Packs (${v410.scoutQuestAolPackCodes.size}/18):",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                packs.forEach { p ->
                    val active = v410.scoutQuestAolPackCodes.contains(p.unitCode)
                    FilterChip(
                        selected = active,
                        onClick = {
                            val next = if (active) {
                                v410.scoutQuestAolPackCodes - p.unitCode
                            } else {
                                v410.scoutQuestAolPackCodes + p.unitCode
                            }
                            onUpdateV410(v410.copy(scoutQuestAolPackCodes = next))
                        },
                        label = { Text(p.designation) }
                    )
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        v410Copy(
                            context,
                            "Scout Quest Promo",
                            FieldhouseV410DistrictLogic.buildSpringProgramPromoBlurb("scout-quest", v410)
                        )
                        onToast("Copied Scout Quest (Fleetwood Park) promo")
                    }
                ) { Text("Copy Scout Quest") }

                FilledTonalButton(
                    onClick = {
                        v410Copy(
                            context,
                            "IOLS & BALOO Promo",
                            FieldhouseV410DistrictLogic.buildSpringProgramPromoBlurb("iols-baloo", v410)
                        )
                        onToast("Copied Spring IOLS & BALOO blurb (Andrew Heizmann)")
                    }
                ) { Text("Copy IOLS/BALOO") }

                FilledTonalButton(
                    onClick = {
                        v410Copy(
                            context,
                            "Daniel Boone Day Camp",
                            FieldhouseV410DistrictLogic.buildSpringProgramPromoBlurb("daniel-boone-camp", v410)
                        )
                        onToast("Copied Daniel Boone Cub Day Camp blurb")
                    }
                ) { Text("Copy Day Camp") }
            }
        }
    }
}

// ============================================================================
// 4. COMMISSIONER CORPS COVERAGE MAP & 1-TAP UC RELAY
// ============================================================================

@Composable
fun CommissionerCorpsCoverageAndRelayBentoCard(
    state: FieldhouseState,
    senderName: String,
    onUpdateV410: (DistrictOpsV410StateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val v410 = state.districtOpsV410
    val resolved = remember(state.districtOpsV410, state.units) {
        FieldhouseV410DistrictLogic.getResolvedFrontier44Units(state)
    }
    val groups = remember(resolved) {
        FieldhouseV410DistrictLogic.computeCommissionerCoverageGroups(resolved)
    }

    var relayUnitCode by remember { mutableStateOf("P-101F") }
    var relayNote by remember { mutableStateOf("") }
    var unitMenuOpen by remember { mutableStateOf(false) }
    var ucMenuOpen by remember { mutableStateOf(false) }

    val selectedUnit = resolved.firstOrNull { it.entry.unitCode == relayUnitCode } ?: resolved.first()

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val mappedCount = resolved.count { it.assignedUc != "Unassigned / Open" }
            Text(
                text = "V4.1 • 6:15 PM CABINET ($mappedCount/44 MAPPED)",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF34D399),
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Commissioner Coverage Map & 1-Tap UC Relay",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )

            groups.forEach { grp ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${grp.commissionerName} (${grp.units.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Gold400
                        )
                        Text(
                            text = grp.units.joinToString(", ") { it.entry.displayLabel },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                    FilledTonalButton(
                        onClick = { unitMenuOpen = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("${selectedUnit.entry.displayLabel} ▾", maxLines = 1)
                    }
                    DropdownMenu(
                        expanded = unitMenuOpen,
                        onDismissRequest = { unitMenuOpen = false }
                    ) {
                        resolved.forEach { u ->
                            DropdownMenuItem(
                                text = { Text("${u.entry.displayLabel} (${u.assignedUc})") },
                                onClick = {
                                    unitMenuOpen = false
                                    relayUnitCode = u.entry.unitCode
                                }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    FilledTonalButton(
                        onClick = { ucMenuOpen = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("UC: ${selectedUnit.assignedUc.substringBefore(" ")} ▾", maxLines = 1)
                    }
                    DropdownMenu(
                        expanded = ucMenuOpen,
                        onDismissRequest = { ucMenuOpen = false }
                    ) {
                        FieldhouseV410DistrictLogic.FRONTIER_COMMISSIONER_ROSTER.forEach { uc ->
                            DropdownMenuItem(
                                text = { Text(uc) },
                                onClick = {
                                    ucMenuOpen = false
                                    val prevOv = v410.unitMetaOverrides[selectedUnit.entry.unitCode]
                                        ?: FrontierMasterUnitMetaOverrideKt()
                                    val nextMap = v410.unitMetaOverrides.toMutableMap().apply {
                                        put(selectedUnit.entry.unitCode, prevOv.copy(assignedUc = uc))
                                    }
                                    onUpdateV410(v410.copy(unitMetaOverrides = nextMap))
                                    onToast("Assigned ${selectedUnit.entry.displayLabel} → $uc")
                                }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = relayNote,
                onValueChange = { relayNote = it },
                label = { Text("Quick RT/event note for ${selectedUnit.entry.displayLabel}") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val msg = FieldhouseV410DistrictLogic.buildQuickUcRelayText(
                        selectedUnit,
                        relayNote,
                        senderName
                    )
                    v410Copy(context, "Frontier UC Relay", msg)
                    onToast("Copied UC Relay handoff for ${selectedUnit.entry.displayLabel}")
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Gold400,
                    contentColor = Pine950
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Copy Quick UC Relay Message", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

// ============================================================================
// 5. FRONTIER VOLUNTEER RECOGNITION & AWARD SPOTTER
// ============================================================================

@Composable
fun VolunteerRecognitionSpotterBentoCard(
    state: FieldhouseState,
    onUpdateV410: (DistrictOpsV410StateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val v410 = state.districtOpsV410
    var adultName by remember { mutableStateOf("") }
    var unitLabel by remember { mutableStateOf("Pack 307F") }
    var awardTrack by remember { mutableStateOf("Frontiersman Award") }
    var citationNote by remember { mutableStateOf("") }
    var trackMenuOpen by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "V4.1 • NOV 15 FRONTIERSMAN & DISTRICT AWARD OF MERIT",
                style = MaterialTheme.typography.labelSmall,
                color = Gold400,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Volunteer Recognition & Nomination Spotter",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = adultName,
                    onValueChange = { adultName = it },
                    label = { Text("Adult Scouter (No Youth PII)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = unitLabel,
                    onValueChange = { unitLabel = it },
                    label = { Text("Unit") },
                    singleLine = true,
                    modifier = Modifier.width(120.dp)
                )
            }

            Box {
                FilledTonalButton(onClick = { trackMenuOpen = true }) {
                    Text("Award: $awardTrack ▾", fontWeight = FontWeight.Bold)
                }
                DropdownMenu(
                    expanded = trackMenuOpen,
                    onDismissRequest = { trackMenuOpen = false }
                ) {
                    listOf(
                        "Frontiersman Award",
                        "District Award of Merit",
                        "Silver Beaver",
                        "Thank-You Note"
                    ).forEach { tr ->
                        DropdownMenuItem(
                            text = { Text(tr) },
                            onClick = {
                                trackMenuOpen = false
                                awardTrack = tr
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = citationNote,
                onValueChange = { citationNote = it },
                label = { Text("Service citation bullet...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        if (adultName.isBlank() || citationNote.isBlank()) {
                            onToast("Enter adult volunteer name and citation")
                            return@Button
                        }
                        val entry = VolunteerRecognitionSpotEntryKt(
                            id = "spot-${System.currentTimeMillis()}",
                            date = LocalDate.now().toString(),
                            adultVolunteerName = adultName.trim(),
                            unitCode = unitLabel.trim().ifBlank { "Frontier District" },
                            awardTrack = awardTrack,
                            citationNote = citationNote.trim(),
                            updatedAt = Instant.now().toString()
                        )
                        onUpdateV410(
                            v410.copy(
                                volunteerRecognitionLog = listOf(entry) + v410.volunteerRecognitionLog
                            )
                        )
                        adultName = ""
                        citationNote = ""
                        onToast("Logged $awardTrack citation")
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Gold400,
                        contentColor = Pine950
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Log Citation", fontWeight = FontWeight.ExtraBold)
                }

                FilledTonalButton(
                    onClick = {
                        val pkt = FieldhouseV410DistrictLogic.buildVolunteerNominationPacketText(
                            v410.volunteerRecognitionLog
                        )
                        v410Copy(context, "Frontier Award Citations", pkt)
                        onToast("Copied ${v410.volunteerRecognitionLog.size} nomination citation(s)")
                    }
                ) {
                    Text("Copy (${v410.volunteerRecognitionLog.size})", fontWeight = FontWeight.Bold)
                }
            }

            v410.volunteerRecognitionLog.take(4).forEach { entry ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${entry.adultVolunteerName} (${entry.unitCode}) • ${entry.awardTrack}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = entry.citationNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = {
                                onUpdateV410(
                                    v410.copy(
                                        volunteerRecognitionLog = v410.volunteerRecognitionLog.filterNot { it.id == entry.id }
                                    )
                                )
                            }
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete")
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 6. TROOP 377F SPRING AOL CROSSOVER & JAN 31 HMSR EARLY-BIRD KIT
// ============================================================================

@Composable
fun Troop377CrossoverAndEarlyBirdBentoCard(
    state: FieldhouseState,
    onUpdateV410: (DistrictOpsV410StateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val v410 = state.districtOpsV410
    val totalAols = v410.troop377CrossoverFeederCounts.sumOf { maxOf(0, it.expectedAolCount) }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "V4.1 • TROOP 377F CROSSOVER & JAN 31 HMSR EARLY-BIRD",
                style = MaterialTheme.typography.labelSmall,
                color = Gold400,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Troop 377F AOL Crossover & Family Welcome Kit",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Bridging Pipeline: $totalAols AOLs",
                            fontWeight = FontWeight.ExtraBold,
                            color = Gold400
                        )
                        Text(
                            text = "Jan 31 HMSR Early-Bird Deposits: ${v410.troop377Jan31EarlyBirdCount}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilledTonalIconButton(
                            onClick = {
                                onUpdateV410(
                                    v410.copy(
                                        troop377Jan31EarlyBirdCount = maxOf(
                                            0,
                                            v410.troop377Jan31EarlyBirdCount - 1
                                        )
                                    )
                                )
                            }
                        ) { Text("−", fontWeight = FontWeight.ExtraBold) }
                        FilledTonalIconButton(
                            onClick = {
                                onUpdateV410(
                                    v410.copy(
                                        troop377Jan31EarlyBirdCount = v410.troop377Jan31EarlyBirdCount + 1
                                    )
                                )
                            }
                        ) { Text("+", fontWeight = FontWeight.ExtraBold) }
                    }
                }
            }

            v410.troop377CrossoverFeederCounts.forEach { fc ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = fc.visitCompleted,
                        onClick = {
                            onUpdateV410(
                                v410.copy(
                                    troop377CrossoverFeederCounts = v410.troop377CrossoverFeederCounts.map {
                                        if (it.packCode == fc.packCode) it.copy(visitCompleted = !it.visitCompleted) else it
                                    }
                                )
                            )
                        },
                        label = {
                            Text(
                                "${fc.packCode} (${if (fc.visitCompleted) "Visited" else "Invite"})",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onUpdateV410(
                                    v410.copy(
                                        troop377CrossoverFeederCounts = v410.troop377CrossoverFeederCounts.map {
                                            if (it.packCode == fc.packCode) {
                                                it.copy(expectedAolCount = maxOf(0, it.expectedAolCount - 1))
                                            } else it
                                        }
                                    )
                                )
                            }
                        ) { Text("−") }
                        Text("${fc.expectedAolCount}", fontWeight = FontWeight.ExtraBold)
                        OutlinedButton(
                            onClick = {
                                onUpdateV410(
                                    v410.copy(
                                        troop377CrossoverFeederCounts = v410.troop377CrossoverFeederCounts.map {
                                            if (it.packCode == fc.packCode) {
                                                it.copy(expectedAolCount = it.expectedAolCount + 1)
                                            } else it
                                        }
                                    )
                                )
                            }
                        ) { Text("+") }
                    }
                }
            }

            FieldhouseV410DistrictLogic.TROOP_377_ORIENTATION_ITEMS.forEach { (id, label) ->
                val done = v410.troop377OrientationChecks[id] == true
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            val next = v410.troop377OrientationChecks.toMutableMap().apply {
                                put(id, !done)
                            }
                            onUpdateV410(v410.copy(troop377OrientationChecks = next))
                        }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Checkbox(checked = done, onCheckedChange = null)
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val html = FieldhouseV410DistrictLogic.buildTroop377WelcomePocketHtml(state)
                        val plain = FieldhouseV410DistrictLogic.buildTroop377WelcomeText(state)
                        v410ShareHtml(
                            context = context,
                            filename = "Welcome-to-Troop-377F-Family-Guide.html",
                            title = "Welcome to Troop 377F — Family Pocket Guide",
                            plainSummary = plain,
                            html = html,
                            onToast = onToast
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Gold400,
                        contentColor = Pine950
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Share Welcome .HTML", fontWeight = FontWeight.ExtraBold)
                }

                FilledTonalButton(
                    onClick = {
                        val plain = FieldhouseV410DistrictLogic.buildTroop377WelcomeText(state)
                        v410Copy(context, "Welcome to Troop 377F", plain)
                        onToast("Copied Troop 377F Welcome Guide")
                    }
                ) {
                    Text("Copy Text", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ============================================================================
// 7. PIXEL WATCH 4 WEAR OS COMPANION & TWO-WAY BLUETOOTH SYNC CARD (V4.2.0)
// ============================================================================

@Composable
fun PixelWatch4CompanionBentoCard(
    state: FieldhouseState,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val phoneVer = com.chadgeist.frontierfieldhouse.BuildConfig.VERSION_NAME
    var watchInfo by remember {
        mutableStateOf(
            com.chadgeist.frontierfieldhouse.util.ConnectedWatchInfo(
                connected = false,
                displayNames = emptyList(),
                lastSyncLabel = com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge.getLastSyncLabel(context),
                watchVersion = com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge.getLastKnownWatchVersion(context)
            )
        )
    }
    var syncing by remember { mutableStateOf(false) }
    var beamingApk by remember { mutableStateOf(false) }
    var beamStatusLine by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(state.updatedAt) {
        watchInfo = com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge.queryConnectedWatchInfo(context)
    }

    val watchNeedsUpdate = watchInfo.watchVersion.isNotBlank() &&
        com.chadgeist.frontierfieldhouse.network.AppUpdater.isRemoteVersionNewer(phoneVer, watchInfo.watchVersion)

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "V4.7.0 • PIXEL WATCH 4 WEAR OS + WRIST OTA AUTO-UPDATER",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF34D399),
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Pixel Watch 4 Wrist Companion & OTA Beam",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.Watch,
                    contentDescription = null,
                    tint = Gold400,
                    modifier = Modifier.size(26.dp)
                )
            }

            Text(
                text = buildString {
                    if (watchInfo.connected) {
                        append("✓ Paired: ${watchInfo.displayNames.joinToString(", ")}")
                    } else {
                        append("Offline-ready Wearable Data Layer (${watchInfo.lastSyncLabel})")
                    }
                    if (watchInfo.watchVersion.isNotBlank()) {
                        append(" • Watch v${watchInfo.watchVersion}")
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (watchInfo.connected) Color(0xFF34D399) else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold
            )

            if (watchNeedsUpdate) {
                Text(
                    text = "⬆ Watch is on v${watchInfo.watchVersion} (Phone is v$phoneVer) — tap Beam Watch Update below!",
                    style = MaterialTheme.typography.bodySmall,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            if (!beamStatusLine.isNullOrBlank()) {
                Text(
                    text = beamStatusLine!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF34D399),
                    fontWeight = FontWeight.SemiBold
                )
            }

            Text(
                text = "Auto-checks GitHub Releases on your wrist every 6h over Wi-Fi, or beams FrontierFieldhouse-pixelwatch4.apk over Bluetooth from this Pixel 10 Pro XL even without watch Wi-Fi.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        syncing = true
                        com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge.pushStateToWatch(
                            context,
                            state
                        ) { updated ->
                            syncing = false
                            watchInfo = updated
                            onToast(updated.lastSyncLabel)
                        }
                    },
                    enabled = !syncing && !beamingApk,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Gold400,
                        contentColor = Pine950
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        if (syncing) "Syncing..." else "Sync to Watch",
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                FilledTonalButton(
                    onClick = {
                        beamingApk = true
                        beamStatusLine = "Fetching latest Pixel Watch 4 APK from GitHub..."
                        com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge.beamLatestWatchApkToWatch(
                            context = context,
                            onStatus = { status -> beamStatusLine = status },
                            onComplete = { _, finalMsg ->
                                beamingApk = false
                                beamStatusLine = finalMsg
                                onToast(finalMsg)
                            }
                        )
                    },
                    enabled = !beamingApk,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        if (beamingApk) "Beaming..." else "Beam Watch Update",
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

