package com.chadgeist.frontierfieldhouse.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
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
import com.chadgeist.frontierfieldhouse.model.*
import com.chadgeist.frontierfieldhouse.ui.components.SmallActionPill
import com.chadgeist.frontierfieldhouse.ui.components.StatusCapsule
import com.chadgeist.frontierfieldhouse.ui.components.TonalListTile
import com.chadgeist.frontierfieldhouse.ui.theme.Gold400
import com.chadgeist.frontierfieldhouse.ui.theme.Pine950
import com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic
import java.time.Instant

private fun wave1CopyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

// ============================================================================
// 1. WAVE 1 ITEM 3: 60-SECOND GUIDED UNIT SETUP SHEET (ANDROID DIALOG)
// ============================================================================
@Composable
fun GuidedUnitSetupAndroidDialog(
    state: FieldhouseState,
    initialUnitId: String,
    onUpdateState: (FieldhouseState) -> Unit,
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

    val unitIndex = state.units.indexOfFirst { it.id == currentUnitId }.coerceAtLeast(0)
    val unit = state.units.getOrElse(unitIndex) { return }

    var charteredOrg by remember(unit.id) { mutableStateOf(unit.charteredOrg) }
    var meetingNight by remember(unit.id) { mutableStateOf(unit.meetingNight) }
    var meetingLocation by remember(unit.id) { mutableStateOf(unit.meetingLocation) }
    var meetingAddress by remember(unit.id) { mutableStateOf(unit.meetingAddress) }
    var corName by remember(unit.id) { mutableStateOf(unit.corName) }
    var charterExpiresOn by remember(unit.id) { mutableStateOf(unit.charterExpiresOn) }
    var metricsDraft by remember(unit.id) { mutableStateOf(unit.unitMetrics) }
    var stampSnapshotOnSave by remember(unit.id) { mutableStateOf(true) }
    var rawPasteText by remember(unit.id) { mutableStateOf("") }

    var leadersDraft by remember(unit.id) {
        val defaultRoles = if (unit.unitType == "Pack") {
            listOf("Cubmaster", "Committee Chair", "Chartered Org Rep")
        } else {
            listOf("Scoutmaster", "Committee Chair", "Chartered Org Rep")
        }
        val seeded = if (unit.leaders.isNotEmpty()) {
            unit.leaders
        } else {
            defaultRoles.mapIndexed { idx, role ->
                UnitLeader(
                    id = "ldr-${unit.id}-${idx + 1}",
                    role = role,
                    name = "",
                    contactNote = "",
                    phone = "",
                    email = ""
                )
            }
        }
        mutableStateOf(seeded)
    }

    val parsedPaste = remember(rawPasteText) {
        FieldhouseWave1Logic.parsePastedMyScoutingMetrics(rawPasteText)
    }

    fun saveCurrentUnit(advanceToNext: Boolean) {
        val nowIso = Instant.now().toString()
        val cleanedLeaders = leadersDraft
            .map { l ->
                l.copy(
                    role = l.role.trim(),
                    name = l.name.trim(),
                    phone = l.phone.trim(),
                    email = l.email.trim()
                )
            }
            .filter { it.role.isNotBlank() || it.name.isNotBlank() || it.email.isNotBlank() || it.phone.isNotBlank() }

        val parsedYouthSize = metricsDraft.size.trim().toIntOrNull()
        val updatedYouthCount = when {
            metricsDraft.size.trim().isEmpty() -> 0
            parsedYouthSize != null && parsedYouthSize >= 0 -> parsedYouthSize
            else -> unit.youthMemberCount
        }

        var updatedUnit = unit.copy(
            charteredOrg = charteredOrg.trim(),
            meetingNight = meetingNight.trim(),
            meetingLocation = meetingLocation.trim(),
            meetingAddress = meetingAddress.trim(),
            corName = corName.trim(),
            charterExpiresOn = charterExpiresOn.trim(),
            youthMemberCount = updatedYouthCount,
            leaders = cleanedLeaders,
            unitMetrics = metricsDraft,
            updatedAt = nowIso
        )
        if (stampSnapshotOnSave && metricsDraft.enteredCount > 0) {
            updatedUnit = updatedUnit.copy(
                unitMetricsHistory = FieldhouseWave1Logic.stampUnitMetricsSnapshot(updatedUnit)
            )
        }

        // Auto-register any entered adult leader emails into TrustedLeaderSenders
        var trustedList = state.wave1Onboarding.trustedLeaderSenders
        for (ldr in cleanedLeaders) {
            if (ldr.email.contains('@')) {
                trustedList = FieldhouseWave1Logic.upsertTrustedLeaderSender(
                    existing = trustedList,
                    email = ldr.email,
                    name = ldr.name,
                    role = ldr.role.ifBlank { "${unit.unitType} Key Leader" },
                    targetOrgId = unit.id,
                    defaultTarget = "unit-contact",
                    nowIso = nowIso
                )
            }
        }

        val nextState = state.copy(
            units = state.units.map { if (it.id == unit.id) updatedUnit else it },
            wave1Onboarding = state.wave1Onboarding.copy(trustedLeaderSenders = trustedList),
            updatedAt = nowIso
        )
        onUpdateState(nextState)

        if (advanceToNext && state.units.size > 1) {
            val nextIdx = (unitIndex + 1) % state.units.size
            val nextUnit = state.units[nextIdx]
            currentUnitId = nextUnit.id
            onToast("Saved ${unit.name} → switched to ${nextUnit.name}")
        } else {
            onToast("Saved ${unit.name} setup (${metricsDraft.enteredCount}/6 metrics)")
            onDismiss()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(30.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "60-SECOND GUIDED UNIT SETUP · ${unitIndex + 1}/${state.units.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                Text("${unit.name} All-in-One Setup", fontWeight = FontWeight.ExtraBold)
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
                // 6-Unit quick switcher pills
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    state.units.forEach { u ->
                        FilterChip(
                            selected = u.id == unit.id,
                            onClick = { currentUnitId = u.id },
                            label = {
                                Text(
                                    "${u.name} (${u.unitMetrics.enteredCount}/6)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        )
                    }
                }

                // Section A: Meeting, Venue & Charter
                TonalListTile {
                    Text(
                        "1. Charter, Meeting Night & Venue",
                        style = MaterialTheme.typography.labelMedium,
                        color = Gold400,
                        fontWeight = FontWeight.ExtraBold
                    )
                    OutlinedTextField(
                        value = charteredOrg,
                        onValueChange = { charteredOrg = it },
                        singleLine = true,
                        label = { Text("Chartered Organization") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = meetingNight,
                            onValueChange = { meetingNight = it },
                            singleLine = true,
                            label = { Text("Meeting Night & Time") },
                            placeholder = { Text("Tuesdays 7:00 PM") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = charterExpiresOn,
                            onValueChange = { charterExpiresOn = it },
                            singleLine = true,
                            label = { Text("Charter Exp.") },
                            placeholder = { Text("2027-02-28") },
                            modifier = Modifier.weight(0.85f)
                        )
                    }
                    OutlinedTextField(
                        value = meetingLocation,
                        onValueChange = { meetingLocation = it },
                        singleLine = true,
                        label = { Text("Meeting Venue Name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = meetingAddress,
                        onValueChange = { meetingAddress = it },
                        singleLine = true,
                        label = { Text("Street Address (for 1-Tap Maps)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = corName,
                        onValueChange = { corName = it },
                        singleLine = true,
                        label = { Text("Chartered Org Rep (COR) Name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Section B: Adult Key-3 Roster (auto-adds Trusted Gmail senders)
                TonalListTile {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "2. Adult Key-3 Leaders (No Youth PII)",
                            style = MaterialTheme.typography.labelMedium,
                            color = Gold400,
                            fontWeight = FontWeight.ExtraBold
                        )
                        SmallActionPill(
                            text = "+ Leader",
                            onClick = {
                                leadersDraft = leadersDraft + UnitLeader(
                                    id = "ldr-${unit.id}-${System.currentTimeMillis()}",
                                    role = "Leader",
                                    name = "",
                                    contactNote = "",
                                    phone = "",
                                    email = ""
                                )
                            }
                        )
                    }
                    leadersDraft.forEachIndexed { idx, ldr ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OutlinedTextField(
                                        value = ldr.role,
                                        onValueChange = { v ->
                                            leadersDraft = leadersDraft.mapIndexed { i, item ->
                                                if (i == idx) item.copy(role = v) else item
                                            }
                                        },
                                        singleLine = true,
                                        label = { Text("Role") },
                                        modifier = Modifier.weight(0.85f)
                                    )
                                    OutlinedTextField(
                                        value = ldr.name,
                                        onValueChange = { v ->
                                            leadersDraft = leadersDraft.mapIndexed { i, item ->
                                                if (i == idx) item.copy(name = v) else item
                                            }
                                        },
                                        singleLine = true,
                                        label = { Text("Adult Name") },
                                        modifier = Modifier.weight(1.15f)
                                    )
                                    TextButton(
                                        onClick = {
                                            leadersDraft = leadersDraft.filterIndexed { i, _ -> i != idx }
                                        }
                                    ) {
                                        Text("✕", color = Color(0xFFFCA5A5), fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedTextField(
                                        value = ldr.email,
                                        onValueChange = { v ->
                                            leadersDraft = leadersDraft.mapIndexed { i, item ->
                                                if (i == idx) item.copy(email = v) else item
                                            }
                                        },
                                        singleLine = true,
                                        label = { Text("Email (Trusted Gmail Sync)") },
                                        modifier = Modifier.weight(1.2f)
                                    )
                                    OutlinedTextField(
                                        value = ldr.phone,
                                        onValueChange = { v ->
                                            leadersDraft = leadersDraft.mapIndexed { i, item ->
                                                if (i == idx) item.copy(phone = v) else item
                                            }
                                        },
                                        singleLine = true,
                                        label = { Text("Phone") },
                                        modifier = Modifier.weight(0.8f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Section C: 1-Paste + 6 Official my.scouting Unit Metrics
                TonalListTile {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "3. Official my.scouting Metrics (${metricsDraft.enteredCount}/6)",
                            style = MaterialTheme.typography.labelMedium,
                            color = Gold400,
                            fontWeight = FontWeight.ExtraBold
                        )
                        SmallActionPill(
                            text = "Paste Clipboard",
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clipText = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                                if (clipText.isNotBlank()) {
                                    rawPasteText = clipText
                                    val (p, cnt) = FieldhouseWave1Logic.parsePastedMyScoutingMetrics(clipText)
                                    if (cnt > 0) {
                                        metricsDraft = OfficialUnitMetricsKt(
                                            training = p.training.ifBlank { metricsDraft.training },
                                            size = p.size.ifBlank { metricsDraft.size },
                                            growth = p.growth.ifBlank { metricsDraft.growth },
                                            advancementsLeadership = p.advancementsLeadership.ifBlank { metricsDraft.advancementsLeadership },
                                            outdoorSuperActivity = p.outdoorSuperActivity.ifBlank { metricsDraft.outdoorSuperActivity },
                                            retention = p.retention.ifBlank { metricsDraft.retention }
                                        )
                                        onToast("Filled $cnt/6 my.scouting columns from clipboard")
                                    }
                                } else {
                                    onToast("Clipboard is empty")
                                }
                            }
                        )
                    }
                    OutlinedTextField(
                        value = rawPasteText,
                        onValueChange = { raw ->
                            rawPasteText = raw
                            val (p, cnt) = FieldhouseWave1Logic.parsePastedMyScoutingMetrics(raw)
                            if (cnt >= 2) {
                                metricsDraft = OfficialUnitMetricsKt(
                                    training = p.training.ifBlank { metricsDraft.training },
                                    size = p.size.ifBlank { metricsDraft.size },
                                    growth = p.growth.ifBlank { metricsDraft.growth },
                                    advancementsLeadership = p.advancementsLeadership.ifBlank { metricsDraft.advancementsLeadership },
                                    outdoorSuperActivity = p.outdoorSuperActivity.ifBlank { metricsDraft.outdoorSuperActivity },
                                    retention = p.retention.ifBlank { metricsDraft.retention }
                                )
                            }
                        },
                        minLines = 2,
                        maxLines = 3,
                        label = { Text("1-Paste my.scouting Row (auto-fills all 6 boxes)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (parsedPaste.second > 0) {
                        Text(
                            text = "Parsed ${parsedPaste.second}/6: ${parsedPaste.first.compactSummary()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF34D399),
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = metricsDraft.training,
                            onValueChange = { metricsDraft = metricsDraft.copy(training = it) },
                            singleLine = true,
                            label = { Text("Training") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = metricsDraft.size,
                            onValueChange = { metricsDraft = metricsDraft.copy(size = it) },
                            singleLine = true,
                            label = { Text("Size") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = metricsDraft.growth,
                            onValueChange = { metricsDraft = metricsDraft.copy(growth = it) },
                            singleLine = true,
                            label = { Text("Growth") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = metricsDraft.advancementsLeadership,
                            onValueChange = { metricsDraft = metricsDraft.copy(advancementsLeadership = it) },
                            singleLine = true,
                            label = { Text("Advancements / Ldr") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = metricsDraft.outdoorSuperActivity,
                            onValueChange = { metricsDraft = metricsDraft.copy(outdoorSuperActivity = it) },
                            singleLine = true,
                            label = { Text("Outdoor / Super") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = metricsDraft.retention,
                            onValueChange = { metricsDraft = metricsDraft.copy(retention = it) },
                            singleLine = true,
                            label = { Text("Retention") },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Checkbox(
                            checked = stampSnapshotOnSave,
                            onCheckedChange = { stampSnapshotOnSave = it }
                        )
                        Text(
                            "Stamp dated snapshot for delta tracking",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { saveCurrentUnit(advanceToNext = true) }) {
                    Text("Save & Next →", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { saveCurrentUnit(advanceToNext = false) },
                    colors = ButtonDefaults.buttonColors(containerColor = Gold400, contentColor = Pine950)
                ) {
                    Text("Save", fontWeight = FontWeight.ExtraBold)
                }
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
// 2. WAVE 1 ITEM 6: UNSYNCED MY.SCOUTING PASTE QUEUE ("COMPUTER NIGHT TRAY")
// ============================================================================
@Composable
fun UnsyncedMyScoutingQueueAndroidDialog(
    state: FieldhouseState,
    onUpdateState: (FieldhouseState) -> Unit,
    onDismiss: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val queue = remember(state.contacts) {
        FieldhouseWave1Logic.getUnsyncedMyScoutingContacts(state.contacts)
    }
    var lastSyncedId by remember { mutableStateOf<String?>(null) }
    var selectedContactId by remember(queue.firstOrNull()?.id) {
        mutableStateOf(queue.firstOrNull()?.id)
    }
    val activeEntry = queue.firstOrNull { it.id == selectedContactId } ?: queue.firstOrNull()

    fun formatEntry(entry: UnitContactEntry): String {
        return FieldhouseDomainLogic.formatForCommissionerTools(
            unitName = entry.unitName,
            contactDate = entry.contactDate,
            contactFormat = entry.contactFormat,
            leadersSpokenWith = entry.leadersSpokenWith,
            strengthsObserved = entry.strengthsObserved,
            collaborativeGoals = entry.collaborativeGoals,
            followUpAction = entry.followUpAction,
            followUpDueDate = entry.followUpDueDate
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(30.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "COMPUTER NIGHT PASTE TRAY · ${queue.size} QUEUED",
                    style = MaterialTheme.typography.labelSmall,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                Text("my.scouting Paste Queue", fontWeight = FontWeight.ExtraBold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (lastSyncedId != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Marked last log synced to my.scouting",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF34D399)
                        )
                        TextButton(
                            onClick = {
                                val undoId = lastSyncedId ?: return@TextButton
                                val now = Instant.now().toString()
                                onUpdateState(
                                    state.copy(
                                        contacts = state.contacts.map {
                                            if (it.id == undoId) it.copy(syncedToMyScouting = false, updatedAt = now) else it
                                        },
                                        updatedAt = now
                                    )
                                )
                                lastSyncedId = null
                                onToast("Re-queued contact log")
                            }
                        ) {
                            Text("Undo Re-Queue", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (queue.isEmpty()) {
                    TonalListTile {
                        Text(
                            "All caught up — zero unsynced unit contacts waiting for my.scouting Commissioner Tools!",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF34D399)
                        )
                    }
                } else if (activeEntry != null) {
                    // Queue selector pills
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        queue.forEachIndexed { idx, item ->
                            FilterChip(
                                selected = item.id == activeEntry.id,
                                onClick = { selectedContactId = item.id },
                                label = {
                                    Text(
                                        "#${idx + 1} ${item.unitName} (${item.contactDate.takeLast(5)})",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val formatted = formatEntry(activeEntry)
                            wave1CopyToClipboard(
                                context,
                                "${activeEntry.unitName} Commissioner Tools Entry",
                                formatted
                            )
                            val now = Instant.now().toString()
                            lastSyncedId = activeEntry.id
                            onUpdateState(
                                state.copy(
                                    contacts = state.contacts.map {
                                        if (it.id == activeEntry.id) it.copy(syncedToMyScouting = true, updatedAt = now) else it
                                    },
                                    updatedAt = now
                                )
                            )
                            onToast("Copied ${activeEntry.unitName} (${activeEntry.contactDate}) & marked synced!")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Gold400, contentColor = Pine950),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Copy Next & Mark Synced (${activeEntry.unitName})", fontWeight = FontWeight.ExtraBold)
                    }

                    TonalListTile {
                        Text(
                            text = formatEntry(activeEntry),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val batch = queue.joinToString("\n\n====================================\n\n") {
                                    formatEntry(it)
                                }
                                wave1CopyToClipboard(context, "All Unsynced Commissioner Logs", batch)
                                onToast("Copied all ${queue.size} unsynced logs")
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Copy All (${queue.size})", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                val now = Instant.now().toString()
                                onUpdateState(
                                    state.copy(
                                        contacts = state.contacts.map {
                                            if (!it.syncedToMyScouting) it.copy(syncedToMyScouting = true, updatedAt = now) else it
                                        },
                                        updatedAt = now
                                    )
                                )
                                onToast("Marked all ${queue.size} logs synced")
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Mark All Synced", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", fontWeight = FontWeight.Bold)
            }
        }
    )
}

// ============================================================================
// 3. WAVE 1 ITEM 7: SELECTIVE SINGLE-UNIT / SINGLE-ORG CLEAR DIALOG
// ============================================================================
@Composable
fun SelectiveSectionClearAndroidDialog(
    state: FieldhouseState,
    initialScopeKey: String = "unit:pack-307",
    onApplyClear: (FieldhouseState, List<String>, String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedScope by remember(initialScopeKey) { mutableStateOf(initialScopeKey) }
    var includeUnitContacts by remember { mutableStateOf(false) }
    var armedConfirm by remember(selectedScope, includeUnitContacts) { mutableStateOf(false) }

    val scopeOptions = remember(state.units, state.troopCampaigns) {
        buildList {
            state.units.forEach { u ->
                val cnt = state.contacts.count { it.unitId == u.id }
                add("unit:${u.id}" to "${u.name} (${u.unitMetrics.enteredCount}/6 metrics, $cnt logs)")
            }
            add("frontier-rt" to "Frontier Roundtable & District Activities Only")
            add("troop-377" to "All Troop 377 (Campaigns, HMSR Camp & Outings)")
            state.troopCampaigns.forEach { camp ->
                add("campaign:${camp.id}" to "Troop 377 Campaign: ${camp.title}")
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(30.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                StatusCapsule(
                    text = "SURGICAL SECTION RESET · REST OF APP UNTOUCHED",
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                )
                Text("Clear One Unit or Section", fontWeight = FontWeight.ExtraBold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Choose the single unit, organization, or Troop 377 campaign to reset to blank without touching your other workspaces:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                scopeOptions.forEach { (scopeKey, label) ->
                    val active = selectedScope == scopeKey
                    Surface(
                        onClick = { selectedScope = scopeKey },
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RadioButton(
                                selected = active,
                                onClick = { selectedScope = scopeKey }
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (selectedScope.startsWith("unit:")) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(12.dp))
                            .padding(8.dp)
                    ) {
                        Checkbox(
                            checked = includeUnitContacts,
                            onCheckedChange = { includeUnitContacts = it }
                        )
                        Text(
                            "Also delete logged unit contacts for this unit (tombstoned across Cloud Sync)",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (!armedConfirm) {
                Button(
                    onClick = { armedConfirm = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Clear Selected Section...", fontWeight = FontWeight.ExtraBold)
                }
            } else {
                Button(
                    onClick = {
                        val (nextState, purgedIds, msg) = FieldhouseWave1Logic.applySelectiveSectionClear(
                            state = state,
                            scopeKey = selectedScope,
                            includeUnitContacts = includeUnitContacts
                        )
                        onApplyClear(nextState, purgedIds, msg)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Confirm Section Reset", fontWeight = FontWeight.ExtraBold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
