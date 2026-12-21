package com.chadgeist.frontierfieldhouse.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.unit.sp
import com.chadgeist.frontierfieldhouse.R
import com.chadgeist.frontierfieldhouse.model.*
import com.chadgeist.frontierfieldhouse.ui.components.*
import com.chadgeist.frontierfieldhouse.ui.theme.Gold400
import com.chadgeist.frontierfieldhouse.util.FieldhouseV340Logic
import com.chadgeist.frontierfieldhouse.util.FieldhouseV360Logic
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

private fun v360Copy(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun launchDial(context: Context, phone: String) {
    val clean = phone.replace(Regex("[^\\d+]"), "")
    if (clean.isBlank()) return
    runCatching {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")))
    }
}

private fun launchSms(context: Context, phone: String, body: String) {
    val clean = phone.replace(Regex("[^\\d+]"), "")
    if (clean.isBlank()) return
    runCatching {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$clean")).apply {
            putExtra("sms_body", body)
        }
        context.startActivity(intent)
    }
}

private fun launchEmail(context: Context, email: String, subject: String, body: String) {
    val clean = email.trim()
    if (clean.isBlank()) return
    runCatching {
        val uri = Uri.parse(
            "mailto:$clean?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}"
        )
        context.startActivity(Intent(Intent.ACTION_SENDTO, uri))
    }
}

// ============================================================================
// 1. ADULT LEADER CALL / SMS / EMAIL ACTION DOCK (ROSTER ROW)
// ============================================================================
@Composable
fun AdultLeaderContactDockCompose(
    unit: FrontierUnit,
    leader: UnitLeader,
    commissionerName: String,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val tap = rememberHapticTap()
    val body = remember(unit, leader, commissionerName) {
        FieldhouseV360Logic.buildAdultLeaderCheckInText(unit, leader, commissionerName)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leader.phone.isNotBlank()) {
            SmallActionPill(
                text = "Call",
                icon = Icons.Rounded.Call,
                onClick = {
                    tap()
                    launchDial(context, leader.phone)
                }
            )
            SmallActionPill(
                text = "Text",
                icon = Icons.Rounded.Sms,
                onClick = {
                    tap()
                    launchSms(context, leader.phone, body)
                }
            )
        }
        if (leader.email.isNotBlank()) {
            SmallActionPill(
                text = "Email",
                icon = Icons.Rounded.Email,
                onClick = {
                    tap()
                    launchEmail(context, leader.email, "${unit.name} — Frontier Commissioner Check-In", body)
                }
            )
        }
        SmallActionPill(
            text = "Copy Note",
            icon = Icons.Rounded.ContentCopy,
            onClick = {
                tap()
                v360Copy(context, "Commissioner Check-In", body)
                onToast("Copied check-in note for ${leader.name}")
            }
        )
        if (leader.yptExpiresOn.isNotBlank()) {
            Text(
                text = "YPT exp ${leader.yptExpiresOn}",
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

// ============================================================================
// 2. COMMISSIONER OPS DECK: MY.SCOUTING CSV IMPORTER, FOLLOW-UPS & 60D RADAR
// ============================================================================
@Composable
fun CommissionerOpsDeckV360BentoCard(
    units: List<FrontierUnit>,
    contacts: List<UnitContactEntry>,
    commissionerName: String,
    onReplaceUnits: (List<FrontierUnit>) -> Unit,
    onToggleFollowUpCompleted: (String) -> Unit,
    onSelectUnit: (String) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val tap = rememberHapticTap()
    var showPaste by remember { mutableStateOf(false) }
    var csvDraft by remember { mutableStateOf("") }

    val openFollowUps = remember(contacts) {
        FieldhouseV360Logic.getOpenFollowUpContacts(contacts)
    }
    val radarAlerts = remember(units, commissionerName) {
        FieldhouseV360Logic.computeExpirationRadarAlerts(units, commissionerName)
    }

    fun applyCsv(rawText: String) {
        val res = FieldhouseV360Logic.parseMyScoutingCsvToUnits(rawText, units)
        if (res.adultsImportedOrUpdated == 0 && res.youthRowsCountedAndStripped == 0) {
            onToast("No matching Frontier units (307, 333, 358, 585) found in CSV")
            return
        }
        tap()
        onReplaceUnits(res.updatedUnits)
        csvDraft = ""
        showPaste = false
        val youthNote = if (res.youthRowsCountedAndStripped > 0) {
            " • ${res.youthRowsCountedAndStripped} youth rows counted & stripped (zero PII)"
        } else ""
        onToast("Synced ${res.adultsImportedOrUpdated} adult leaders across ${res.unitsTouched.size} unit(s)$youthNote")
    }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (!text.isNullOrBlank()) {
                applyCsv(text)
            }
        }
    }

    BentoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ZERO-TYPING COMMISSIONER TOOLS · ZERO YOUTH PII",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Gold400,
                    letterSpacing = 0.8.sp
                )
                Text(
                    text = "my.scouting CSV Sync, Follow-Ups & 60-Day Radar",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SmallActionPill(
                text = "Import my.scouting CSV",
                icon = Icons.Rounded.UploadFile,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                onClick = {
                    tap()
                    csvLauncher.launch("text/*")
                }
            )
            SmallActionPill(
                text = if (showPaste) "Close Paste" else "Paste CSV",
                icon = Icons.Rounded.TableChart,
                onClick = {
                    tap()
                    showPaste = !showPaste
                }
            )
        }

        if (showPaste) {
            TonalListTile {
                Text(
                    text = "Paste my.scouting Trained Leader, YPT Aging, or Unit Roster CSV rows. Adult Key-3 names, YPT dates & phone/email sync automatically; youth rows are stripped in memory.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = csvDraft,
                    onValueChange = { csvDraft = it },
                    label = { Text("Unit,Member Type,Position,Full Name,YPT Expiration...") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                SmallActionPill(
                    text = "Sync Adult Leaders",
                    icon = Icons.Rounded.Check,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    onClick = { applyCsv(csvDraft) }
                )
            }
        }

        // Follow-Ups Due Inbox
        TonalListTile {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Follow-Ups Due (${openFollowUps.size})",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp
                )
                if (openFollowUps.isEmpty()) {
                    Text(
                        text = "Inbox Clear",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF86EFAC)
                    )
                }
            }
            if (openFollowUps.isEmpty()) {
                Text(
                    text = "Open follow-up actions from your logged unit visits appear here until checked off.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                openFollowUps.take(6).forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSelectUnit(item.unitId) }
                        ) {
                            Text(
                                text = "${item.unitName}${if (item.followUpDueDate.isNotBlank()) " · Due ${item.followUpDueDate}" else ""}",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = item.followUpAction,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SmallActionPill(
                            text = "Done",
                            icon = Icons.Rounded.Check,
                            onClick = {
                                tap()
                                onToggleFollowUpCompleted(item.id)
                                onToast("Completed follow-up for ${item.unitName}")
                            }
                        )
                    }
                }
            }
        }

        // 60-Day Renewal & Key-3 YPT Expiration Radar
        TonalListTile {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "60-Day Renewal & YPT Radar (${radarAlerts.size})",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp
                )
                if (radarAlerts.isEmpty()) {
                    Text(
                        text = "No 60d Alerts",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF86EFAC)
                    )
                }
            }
            if (radarAlerts.isEmpty()) {
                Text(
                    text = "Stays quiet until a real unit renewal or adult YPT expiration date enters the 60-day window.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                radarAlerts.take(8).forEach { al ->
                    val badgeColor = when (al.severity) {
                        "expired" -> Color(0xFFFCA5A5)
                        "critical-30d" -> Gold400
                        else -> Color(0xFF7DD3FC)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = al.subjectLabel,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSelectUnit(al.unitId) }
                            )
                            Text(
                                text = if (al.daysRemaining < 0) "Expired ${-al.daysRemaining}d" else "${al.daysRemaining}d left",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = badgeColor
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${al.unitName} · ${al.expiresOn}",
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (al.smsPhone.isNotBlank()) {
                                    SmallActionPill(
                                        text = "Text",
                                        icon = Icons.Rounded.Sms,
                                        onClick = {
                                            tap()
                                            launchSms(context, al.smsPhone, al.reminderText)
                                        }
                                    )
                                }
                                SmallActionPill(
                                    text = "Copy",
                                    icon = Icons.Rounded.ContentCopy,
                                    onClick = {
                                        tap()
                                        v360Copy(context, "YPT Reminder", al.reminderText)
                                        onToast("Copied reminder for ${al.subjectLabel}")
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 3. ROUNDTABLE 6-UNIT ROLL-CALL & "ASK ANDY / ABBY" DE ACTION QUEUE
// ============================================================================
@Composable
fun RoundtableRollCallAndDeQueueBentoCard(
    units: List<FrontierUnit>,
    contacts: List<UnitContactEntry>,
    meetingDate: String,
    workshopTopic: String,
    v360: FieldCommandV360StateKt,
    onUpdateV360: (FieldCommandV360StateKt) -> Unit,
    onBatchSaveContacts: (List<UnitContactEntry>) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val tap = rememberHapticTap()
    var selectedUnitTag by remember { mutableStateOf("Frontier General") }
    var questionDraft by remember { mutableStateOf("") }

    val attendingNames = units.filter { v360.rtAttendingUnitIds.contains(it.id) }.map { it.name }
    val summaryText = remember(v360, attendingNames, meetingDate) {
        FieldhouseV360Logic.formatDeActionQueueText(v360.deActionQueue, attendingNames, meetingDate)
    }

    BentoCard {
        Text(
            text = "7:00 PM LIVE FLOOR TRACKER",
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Gold400,
            letterSpacing = 0.8.sp
        )
        Text(
            text = "6-Unit Roll-Call & Andy / Abby DE Action Queue",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            units.forEach { u ->
                val present = v360.rtAttendingUnitIds.contains(u.id)
                SmallActionPill(
                    text = "${if (present) "✓ " else ""}${u.name}",
                    containerColor = if (present) Color(0xFF14532D) else MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = if (present) Color(0xFF86EFAC) else MaterialTheme.colorScheme.onSurface,
                    onClick = {
                        tap()
                        val next = if (present) {
                            v360.rtAttendingUnitIds - u.id
                        } else {
                            v360.rtAttendingUnitIds + u.id
                        }
                        onUpdateV360(v360.copy(rtAttendingUnitIds = next))
                    }
                )
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SmallActionPill(
                text = "Log RT Contact (${v360.rtAttendingUnitIds.size})",
                icon = Icons.Rounded.Groups,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                onClick = {
                    if (v360.rtAttendingUnitIds.isEmpty()) {
                        onToast("Tap at least 1 attending unit first")
                        return@SmallActionPill
                    }
                    val entries = FieldhouseV360Logic.buildRoundtableRollCallContacts(
                        units,
                        v360.rtAttendingUnitIds,
                        contacts,
                        meetingDate,
                        workshopTopic
                    )
                    if (entries.isEmpty()) {
                        onToast("Selected units already have a District Event contact for this date")
                    } else {
                        tap()
                        onBatchSaveContacts(entries)
                        onToast("Logged ${entries.size} Roundtable touchpoint(s)")
                    }
                }
            )
            SmallActionPill(
                text = "Copy for Andy & Abby",
                icon = Icons.Rounded.ContentCopy,
                onClick = {
                    tap()
                    v360Copy(context, "Frontier RT Action Queue", summaryText)
                    onToast("Copied Roll-Call & DE Action List")
                }
            )
            SmallActionPill(
                text = "1-Page PDF",
                icon = Icons.Rounded.PictureAsPdf,
                onClick = {
                    tap()
                    FieldhouseV340Logic.exportAndShareOnePagePdf(
                        context = context,
                        title = "Frontier Roundtable Action Queue",
                        subtitle = "Prepared for Andy Rimby & Abby Wertman • $meetingDate",
                        qrText = "FFH1|RT|$meetingDate",
                        fullText = summaryText
                    )
                }
            )
        }

        TonalListTile {
            Text(
                text = "District / Council Follow-Up Queue (${v360.deActionQueue.count { !it.resolved }} open)",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                (listOf("Frontier General") + units.map { it.name } + listOf("Troop 377")).forEach { tag ->
                    SmallActionPill(
                        text = tag,
                        containerColor = if (selectedUnitTag == tag) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = if (selectedUnitTag == tag) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        onClick = { selectedUnitTag = tag }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = questionDraft,
                    onValueChange = { questionDraft = it },
                    label = { Text("Add unit question for Andy / Abby...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                SmallActionPill(
                    text = "+ Queue",
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    onClick = {
                        if (questionDraft.isNotBlank()) {
                            tap()
                            val item = DistrictDeActionItemKt(
                                id = "deq-${System.currentTimeMillis()}",
                                unitLabel = selectedUnitTag,
                                question = questionDraft.trim(),
                                resolved = false,
                                createdAt = Instant.now().toString()
                            )
                            onUpdateV360(v360.copy(deActionQueue = v360.deActionQueue + item))
                            questionDraft = ""
                        }
                    }
                )
            }

            v360.deActionQueue.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${if (item.resolved) "✓ " else ""}[${item.unitLabel}] ${item.question}",
                        fontSize = 12.sp,
                        textDecoration = if (item.resolved) TextDecoration.LineThrough else TextDecoration.None,
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                tap()
                                onUpdateV360(
                                    v360.copy(
                                        deActionQueue = v360.deActionQueue.map {
                                            if (it.id == item.id) it.copy(resolved = !it.resolved) else it
                                        }
                                    )
                                )
                            }
                    )
                    IconButton(
                        onClick = {
                            onUpdateV360(
                                v360.copy(deActionQueue = v360.deActionQueue.filterNot { it.id == item.id })
                            )
                        }
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Remove", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

// ============================================================================
// 4. EVENT RADIO NET & EARLY 2027 SHORT-TERM CAMP PRE-FLIGHT
// ============================================================================
@Composable
fun EventRadioAndShortTermPreFlightBentoCard(
    eventTitle: String,
    v360: FieldCommandV360StateKt,
    onUpdateV360: (FieldCommandV360StateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val tap = rememberHapticTap()
    var editingLeads by remember { mutableStateOf(false) }

    val checkedCount = FieldhouseV360Logic.SHORT_TERM_CAMP_PREFLIGHT_ITEMS.count {
        v360.shortTermCampChecks[it.id] == true
    }
    val briefText = remember(v360, eventTitle) {
        FieldhouseV360Logic.formatRadioAndPreFlightBrief(
            v360.radioChannels,
            v360.shortTermCampChecks,
            eventTitle
        )
    }

    BentoCard {
        PhotographicCardBanner(
            photoResId = R.drawable.photo_klondike_sled,
            badge = "DISTRICT ACTIVITIES COMMAND",
            title = "Radio Net & 2027 Short-Term Pre-Flight",
            subtitle = "$checkedCount/${FieldhouseV360Logic.SHORT_TERM_CAMP_PREFLIGHT_ITEMS.size} GTSS & 5-Yr STCA Items Verified",
            trailing = {
                SmallActionPill(
                    text = "1-Page PDF",
                    icon = Icons.Rounded.PictureAsPdf,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    onClick = {
                        tap()
                        FieldhouseV340Logic.exportAndShareOnePagePdf(
                            context = context,
                            title = "District Event Radio & GTSS Pre-Flight",
                            subtitle = eventTitle,
                            qrText = "FFH1|RADIO|$checkedCount",
                            fullText = briefText
                        )
                    }
                )
            }
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallActionPill(
                text = if (editingLeads) "Done Assigning" else "Assign Radio Leads",
                icon = Icons.Rounded.Edit,
                onClick = { editingLeads = !editingLeads }
            )
            SmallActionPill(
                text = "Copy Brief",
                icon = Icons.Rounded.ContentCopy,
                onClick = {
                    tap()
                    v360Copy(context, "Radio & Pre-Flight Brief", briefText)
                    onToast("Copied Event Radio & GTSS Brief")
                }
            )
        }

        TonalListTile {
            Text(text = "FRS / GMRS Radio Channel Plan", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
            v360.radioChannels.forEach { ch ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${ch.channelLabel} · ${ch.assignment}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            if (!editingLeads) {
                                Text(
                                    text = "Lead: ${ch.leadAdult.ifBlank { "Tap Assign Radio Leads" }}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        SmallActionPill(
                            text = if (ch.checkedIn) "✓ ON NET" else "Check In",
                            containerColor = if (ch.checkedIn) Color(0xFF14532D) else MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = if (ch.checkedIn) Color(0xFF86EFAC) else MaterialTheme.colorScheme.onSurface,
                            onClick = {
                                tap()
                                onUpdateV360(
                                    v360.copy(
                                        radioChannels = v360.radioChannels.map {
                                            if (it.id == ch.id) it.copy(checkedIn = !it.checkedIn) else it
                                        }
                                    )
                                )
                            }
                        )
                    }
                    if (editingLeads) {
                        OutlinedTextField(
                            value = ch.leadAdult,
                            onValueChange = { nextName ->
                                onUpdateV360(
                                    v360.copy(
                                        radioChannels = v360.radioChannels.map {
                                            if (it.id == ch.id) it.copy(leadAdult = nextName) else it
                                        }
                                    )
                                )
                            },
                            label = { Text("Station Lead Adult") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        TonalListTile {
            Text(
                text = "Early 2027 GTSS & 5-Yr Short-Term Camp Pre-Flight",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp
            )
            FieldhouseV360Logic.SHORT_TERM_CAMP_PREFLIGHT_ITEMS.forEach { item ->
                val done = v360.shortTermCampChecks[item.id] == true
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .clickable {
                            tap()
                            onUpdateV360(
                                v360.copy(
                                    shortTermCampChecks = v360.shortTermCampChecks + (item.id to !done)
                                )
                            )
                        }
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (done) Color(0xFF86EFAC) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(text = item.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text(text = item.citation, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

// ============================================================================
// 5. FUNDRAISER CASH BOX / WALK-UP POS & COURT OF HONOR CEREMONY BUILDER
// ============================================================================
@Composable
fun FundraiserCashBoxAndCeremonyBentoSuite(
    campaignTitle: String,
    v360: FieldCommandV360StateKt,
    onUpdateV360: (FieldCommandV360StateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val tap = rememberHapticTap()
    val box = v360.cashBox
    val ceremony = v360.ceremony
    var editingLedger by remember { mutableStateOf(false) }

    val summary = remember(box) { FieldhouseV360Logic.computeFundraiserCashBoxSummary(box) }
    val reconText = remember(box, campaignTitle) {
        FieldhouseV360Logic.formatTreasurerReconciliationText(box, campaignTitle)
    }
    val ceremonyText = remember(ceremony) {
        FieldhouseV360Logic.formatCeremonyProgramText(ceremony)
    }

    // Cash Box & Walk-Up POS Bento
    BentoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "FEB 8 DELIVERY & BOOTH TALLY",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Gold400
                )
                Text(
                    text = "Cash Box, Walk-Up POS & Treasurer Sheet",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            SmallActionPill(
                text = "Treasurer PDF",
                icon = Icons.Rounded.PictureAsPdf,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                onClick = {
                    tap()
                    FieldhouseV340Logic.exportAndShareOnePagePdf(
                        context = context,
                        title = "Troop 377 Treasurer Deposit Sheet",
                        subtitle = campaignTitle,
                        qrText = "FFH1|TREASURER|${summary.netTreasurerDeposit}",
                        fullText = reconText
                    )
                }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TonalListTile(modifier = Modifier.weight(1f)) {
                Text("Extra Left", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${summary.extraDozensRemaining}d · ${summary.extraBagsRemaining}b", fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace)
            }
            TonalListTile(modifier = Modifier.weight(1f)) {
                Text("Box Cash", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("$${summary.expectedCashInBox}", fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace, color = Gold400)
            }
            TonalListTile(modifier = Modifier.weight(1f)) {
                Text("Net Deposit", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("$${summary.netTreasurerDeposit}", fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace, color = Color(0xFF86EFAC))
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SmallActionPill(
                text = "+1 Dozen Sold ($${box.donutPricePerDozen})",
                icon = Icons.Rounded.AddShoppingCart,
                onClick = {
                    tap()
                    onUpdateV360(
                        v360.copy(
                            cashBox = box.copy(
                                extraDozensSold = box.extraDozensSold + 1,
                                cashCollectedDollars = box.cashCollectedDollars + box.donutPricePerDozen
                            )
                        )
                    )
                }
            )
            SmallActionPill(
                text = "+1 Bag Sold ($${box.coffeePricePerBag})",
                icon = Icons.Rounded.AddShoppingCart,
                onClick = {
                    tap()
                    onUpdateV360(
                        v360.copy(
                            cashBox = box.copy(
                                extraBagsSold = box.extraBagsSold + 1,
                                cashCollectedDollars = box.cashCollectedDollars + box.coffeePricePerBag
                            )
                        )
                    )
                }
            )
            SmallActionPill(
                text = if (editingLedger) "Done" else "Edit Float / Totals",
                icon = Icons.Rounded.Edit,
                onClick = { editingLedger = !editingLedger }
            )
            SmallActionPill(
                text = "Copy",
                icon = Icons.Rounded.ContentCopy,
                onClick = {
                    tap()
                    v360Copy(context, "Treasurer Reconciliation", reconText)
                    onToast("Copied Treasurer Reconciliation")
                }
            )
            SmallActionPill(
                text = "Zero Box",
                icon = Icons.Rounded.Refresh,
                onClick = {
                    tap()
                    onUpdateV360(v360.copy(cashBox = FundraiserCashBoxStateKt()))
                    onToast("Zeroed Cash Box & Walk-Up Tally")
                }
            )
        }

        if (editingLedger) {
            TonalListTile {
                OutlinedTextField(
                    value = box.startingFloatDollars.toString(),
                    onValueChange = { v -> onUpdateV360(v360.copy(cashBox = box.copy(startingFloatDollars = v.toIntOrNull()?.coerceAtLeast(0) ?: 0))) },
                    label = { Text("Starting Cash Float ($)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = box.cashCollectedDollars.toString(),
                    onValueChange = { v -> onUpdateV360(v360.copy(cashBox = box.copy(cashCollectedDollars = v.toIntOrNull()?.coerceAtLeast(0) ?: 0))) },
                    label = { Text("Cash Collected ($)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = box.digitalVenmoChecksDollars.toString(),
                    onValueChange = { v -> onUpdateV360(v360.copy(cashBox = box.copy(digitalVenmoChecksDollars = v.toIntOrNull()?.coerceAtLeast(0) ?: 0))) },
                    label = { Text("Venmo / Checks Collected ($)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = box.supplyReceiptsDollars.toString(),
                    onValueChange = { v -> onUpdateV360(v360.copy(cashBox = box.copy(supplyReceiptsDollars = v.toIntOrNull()?.coerceAtLeast(0) ?: 0))) },
                    label = { Text("Supply Receipts Paid from Cash ($)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = box.extraDozensLoaded.toString(),
                        onValueChange = { v -> onUpdateV360(v360.copy(cashBox = box.copy(extraDozensLoaded = v.toIntOrNull()?.coerceAtLeast(0) ?: 0))) },
                        label = { Text("Extra Doz Loaded") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = box.extraBagsLoaded.toString(),
                        onValueChange = { v -> onUpdateV360(v360.copy(cashBox = box.copy(extraBagsLoaded = v.toIntOrNull()?.coerceAtLeast(0) ?: 0))) },
                        label = { Text("Extra Bags Loaded") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    // Ceremony Builder Bento
    BentoCard {
        val totalMin = ceremony.slots.sumOf { it.minutes }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SPECIAL EVENTS CHAIR · ~${totalMin}M RUN-OF-SHOW",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Gold400
                )
                Text(
                    text = ceremony.ceremonyTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            SmallActionPill(
                text = "Program PDF",
                icon = Icons.Rounded.PictureAsPdf,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                onClick = {
                    tap()
                    FieldhouseV340Logic.exportAndShareOnePagePdf(
                        context = context,
                        title = ceremony.ceremonyTitle,
                        subtitle = "${ceremony.ceremonyType} • ~${totalMin} Minutes",
                        qrText = "FFH1|CEREMONY|${ceremony.ceremonyType}",
                        fullText = ceremonyText
                    )
                }
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Court of Honor", "Blue & Gold / Crossover").forEach { type ->
                val sel = ceremony.ceremonyType == type
                SmallActionPill(
                    text = type,
                    containerColor = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    onClick = {
                        tap()
                        onUpdateV360(
                            v360.copy(
                                ceremony = ceremony.copy(
                                    ceremonyType = type,
                                    ceremonyTitle = if (type == "Court of Honor") "Troop 377 Seasonal Court of Honor" else "Frontier Pack Blue & Gold / AOL Crossover",
                                    slots = FieldhouseV360Logic.defaultCeremonySlotsFor(type)
                                )
                            )
                        )
                    }
                )
            }
        }

        ceremony.slots.forEachIndexed { idx, slot ->
            TonalListTile {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${idx + 1}. ${slot.title}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(slot.presenterRole, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("${slot.minutes}m", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                }
            }
        }

        TonalListTile {
            FieldhouseV360Logic.CEREMONY_GEAR_CHECKLIST.forEach { (gid, label) ->
                val checked = ceremony.checkedGearIds[gid] == true
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            tap()
                            onUpdateV360(
                                v360.copy(
                                    ceremony = ceremony.copy(
                                        checkedGearIds = ceremony.checkedGearIds + (gid to !checked)
                                    )
                                )
                            )
                        }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (checked) Color(0xFF86EFAC) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(label, fontSize = 12.sp)
                }
            }
        }
    }
}

// ============================================================================
// 6. PATROL CAMPOUT MENU, ALLERGY MATRIX (NO PII) & GROCERY BUILDER
// ============================================================================
@Composable
fun PatrolCommissaryAndMenuBentoCard(
    patrolNames: List<String>,
    outingName: String,
    v360: FieldCommandV360StateKt,
    onUpdateV360: (FieldCommandV360StateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val tap = rememberHapticTap()
    val comm = v360.commissary
    var editingMeals by remember { mutableStateOf(false) }
    var selectedAisle by remember { mutableStateOf("Produce") }
    var itemDraft by remember { mutableStateOf("") }
    var qtyDraft by remember { mutableStateOf("") }

    val sheetText = remember(comm, outingName) {
        FieldhouseV360Logic.formatCommissaryShoppingText(comm, outingName)
    }

    BentoCard {
        PhotographicCardBanner(
            photoResId = R.drawable.photo_camp_coffee,
            badge = "GRUBMASTER & COMMISSARY · ZERO YOUTH PII",
            title = "Patrol Menu, Allergy Flags & Grocery List",
            subtitle = "${comm.groceryItems.count { it.checked }}/${comm.groceryItems.size} Grocery Items Checked",
            trailing = {
                SmallActionPill(
                    text = "1-Page PDF",
                    icon = Icons.Rounded.PictureAsPdf,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    onClick = {
                        tap()
                        FieldhouseV340Logic.exportAndShareOnePagePdf(
                            context = context,
                            title = "Troop 377 Grubmaster Shopping Sheet",
                            subtitle = outingName.ifBlank { "Weekend Campout Commissary" },
                            qrText = "FFH1|GRUB|${comm.groceryItems.size}",
                            fullText = sheetText
                        )
                    }
                )
            }
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SmallActionPill(
                text = "${if (comm.threeTubSanitizeReady) "✓ " else ""}3-Tub Hot Wash",
                containerColor = if (comm.threeTubSanitizeReady) Color(0xFF14532D) else MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = if (comm.threeTubSanitizeReady) Color(0xFF86EFAC) else MaterialTheme.colorScheme.onSurface,
                onClick = {
                    tap()
                    onUpdateV360(v360.copy(commissary = comm.copy(threeTubSanitizeReady = !comm.threeTubSanitizeReady)))
                }
            )
            SmallActionPill(
                text = "${if (comm.coldChainUnder40Ready) "✓ " else ""}<40°F Cooler Ice",
                containerColor = if (comm.coldChainUnder40Ready) Color(0xFF14532D) else MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = if (comm.coldChainUnder40Ready) Color(0xFF86EFAC) else MaterialTheme.colorScheme.onSurface,
                onClick = {
                    tap()
                    onUpdateV360(v360.copy(commissary = comm.copy(coldChainUnder40Ready = !comm.coldChainUnder40Ready)))
                }
            )
            SmallActionPill(
                text = if (editingMeals) "Done Menu" else "Edit Menu",
                icon = Icons.Rounded.Edit,
                onClick = { editingMeals = !editingMeals }
            )
            SmallActionPill(
                text = "Copy Sheet",
                icon = Icons.Rounded.ContentCopy,
                onClick = {
                    tap()
                    v360Copy(context, "Grubmaster Sheet", sheetText)
                    onToast("Copied Grubmaster Menu & Grocery Sheet")
                }
            )
        }

        TonalListTile {
            Text("Weekend Meal Plan", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
            comm.meals.forEach { meal ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${meal.mealLabel} (${meal.leadPatrol})", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    if (editingMeals) {
                        OutlinedTextField(
                            value = meal.menuPlan,
                            onValueChange = { txt ->
                                onUpdateV360(
                                    v360.copy(
                                        commissary = comm.copy(
                                            meals = comm.meals.map { if (it.id == meal.id) it.copy(menuPlan = txt) else it }
                                        )
                                    )
                                )
                            },
                            label = { Text("Planned menu") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            text = meal.menuPlan.ifBlank { "Tap Edit Menu to set meal" },
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        TonalListTile {
            Text("Patrol Dietary & Allergy Flags (Patrol-Level Only)", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
            patrolNames.forEach { patrol ->
                val active = comm.patrolDietaryFlags[patrol].orEmpty()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(patrol, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FieldhouseV360Logic.PATROL_DIETARY_FLAGS.forEach { flag ->
                            val on = active.contains(flag)
                            SmallActionPill(
                                text = "${if (on) "⚠ " else ""}$flag",
                                containerColor = if (on) Color(0xFF7F1D1D) else MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = if (on) Color(0xFFFECACA) else MaterialTheme.colorScheme.onSurface,
                                onClick = {
                                    tap()
                                    val next = if (on) active - flag else active + flag
                                    onUpdateV360(
                                        v360.copy(
                                            commissary = comm.copy(
                                                patrolDietaryFlags = comm.patrolDietaryFlags + (patrol to next)
                                            )
                                        )
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        TonalListTile {
            Text("Aisle-Sorted Grocery Checklist", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FieldhouseV360Logic.COMMISSARY_AISLES.forEach { aisle ->
                    val sel = selectedAisle == aisle
                    SmallActionPill(
                        text = aisle,
                        containerColor = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        onClick = { selectedAisle = aisle }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = itemDraft,
                    onValueChange = { itemDraft = it },
                    label = { Text("Item") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = qtyDraft,
                    onValueChange = { qtyDraft = it },
                    label = { Text("Qty") },
                    singleLine = true,
                    modifier = Modifier.width(84.dp)
                )
                SmallActionPill(
                    text = "+ Add",
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    onClick = {
                        if (itemDraft.isNotBlank()) {
                            tap()
                            val item = CommissaryGroceryItemKt(
                                id = "groc-${System.currentTimeMillis()}",
                                aisle = selectedAisle,
                                itemLabel = itemDraft.trim(),
                                quantityNote = qtyDraft.trim(),
                                checked = false
                            )
                            onUpdateV360(v360.copy(commissary = comm.copy(groceryItems = comm.groceryItems + item)))
                            itemDraft = ""
                            qtyDraft = ""
                        }
                    }
                )
            }

            FieldhouseV360Logic.COMMISSARY_AISLES.forEach { aisle ->
                val list = comm.groceryItems.filter { it.aisle == aisle }
                if (list.isNotEmpty()) {
                    Text(aisle.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Gold400)
                    list.forEach { g ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    tap()
                                    onUpdateV360(
                                        v360.copy(
                                            commissary = comm.copy(
                                                groceryItems = comm.groceryItems.map {
                                                    if (it.id == g.id) it.copy(checked = !it.checked) else it
                                                }
                                            )
                                        )
                                    )
                                }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${if (g.checked) "✓ " else "○ "}${g.itemLabel}${if (g.quantityNote.isNotBlank()) " (${g.quantityNote})" else ""}",
                                fontSize = 12.sp,
                                textDecoration = if (g.checked) TextDecoration.LineThrough else TextDecoration.None
                            )
                            IconButton(
                                onClick = {
                                    onUpdateV360(
                                        v360.copy(
                                            commissary = comm.copy(
                                                groceryItems = comm.groceryItems.filterNot { it.id == g.id }
                                            )
                                        )
                                    )
                                }
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Remove", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 7. HMSR OFFLINE CAMP BELL SCHEDULE & CAMPUS COMPASS BEARINGS
// ============================================================================
@Composable
fun HmsrBellAndCampusCompassBentoCard(
    activeLat: Double,
    activeLon: Double,
    activeLocationLabel: String,
    v360: FieldCommandV360StateKt
) {
    var nowTime by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowTime = LocalTime.now()
        }
    }

    val bellStatus = remember(v360.hmsrBells, nowTime) {
        FieldhouseV360Logic.evaluateActiveHmsrBell(v360.hmsrBells, nowTime)
    }

    BentoCard {
        Text(
            text = "ZERO-SIGNAL HMSR RIDGE REFERENCE",
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Gold400
        )
        Text(
            text = "HMSR Daily Camp Bell Clock & Campus Bearings",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        bellStatus.nextBell?.let { nxt ->
            Text(
                text = "Next Bell: ${nxt.time24} ${nxt.label} (in ${bellStatus.minutesUntilNext}m)",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Gold400
            )
        }

        TonalListTile {
            Text("HMSR Daily Bell Schedule", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
            v360.hmsrBells.forEach { b ->
                val isCur = bellStatus.currentBell?.id == b.id
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isCur) Color(0x33D97706) else Color.Transparent)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${b.time24}  ${b.label}",
                        fontSize = 12.sp,
                        fontWeight = if (isCur) FontWeight.ExtraBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (isCur) "NOW" else b.locationNote,
                        fontSize = 11.sp,
                        color = if (isCur) Gold400 else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        TonalListTile {
            Text(
                text = "Offline Bearings from $activeLocationLabel",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp
            )
            FieldhouseV360Logic.HMSR_CAMPUS_LANDMARKS.forEach { lm ->
                val nav = FieldhouseV360Logic.computeCompassBearingAndDistance(
                    activeLat,
                    activeLon,
                    lm.lat,
                    lm.lon
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(lm.name, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(lm.areaTag, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        text = "${nav.cardinal} (${nav.bearingDeg}°) · ${nav.distanceLabel}",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp,
                        color = Color(0xFF86EFAC)
                    )
                }
            }
        }
    }
}

// ============================================================================
// 8. ASM SCOUTMASTER CONFERENCE & BOR DECK (EPHEMERAL / ZERO PII SAVED)
// ============================================================================
@Composable
fun AsmConferenceAndBorDeckBentoCard(
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val tap = rememberHapticTap()
    var selectedRank by remember { mutableStateOf("Tenderfoot") }
    var running by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    // STRICT PRIVACY FIREWALL: Ephemeral RAM-only scratchpad — never persisted to JSON or Cloud Sync
    var ephemeralNotes by remember { mutableStateOf("") }

    LaunchedEffect(running) {
        while (running) {
            delay(1000L)
            elapsedSec += 1
        }
    }

    val guide = FieldhouseV360Logic.ASM_RANK_CONFERENCE_DECK.find { it.rank == selectedRank }
        ?: FieldhouseV360Logic.ASM_RANK_CONFERENCE_DECK[1]
    val mm = (elapsedSec / 60).toString().padStart(2, '0')
    val ss = (elapsedSec % 60).toString().padStart(2, '0')

    BentoCard {
        PhotographicCardBanner(
            photoResId = R.drawable.photo_compass_topo,
            badge = "TROOP 377 ASM FIELD GUIDE · GTA 8.0.1.2",
            title = "Scoutmaster Conference & BOR Deck",
            subtitle = "Zero MBC Overlap • Zero Persisted Youth PII",
            trailing = {
                SmallActionPill(
                    text = "$mm:$ss ${if (running) "Pause" else "Start"}",
                    icon = Icons.Rounded.Timer,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    onClick = {
                        tap()
                        running = !running
                    }
                )
            }
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FieldhouseV360Logic.ASM_RANK_CONFERENCE_DECK.forEach { item ->
                val sel = item.rank == selectedRank
                SmallActionPill(
                    text = item.rank,
                    containerColor = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    onClick = {
                        tap()
                        selectedRank = item.rank
                    }
                )
            }
        }

        TonalListTile {
            Text("${guide.rank} Focus: ${guide.gtaFocus}", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = Gold400)
            Text(guide.grandfathering2027Note, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        TonalListTile {
            Text("ASM / Scoutmaster Conference Prompts (Open-Ended, Never a Retest)", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
            guide.conferencePrompts.forEachIndexed { idx, prompt ->
                Text("${idx + 1}. $prompt", fontSize = 12.sp)
            }
        }

        TonalListTile {
            Text("Board of Review Prep Prompts (GTA 8.0.2.0)", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
            guide.borPrepPrompts.forEach { prompt ->
                Text("• $prompt", fontSize = 12.sp)
            }
        }

        TonalListTile {
            Text(
                text = "Ephemeral Scratchpad (Never Saved to Disk or Cloud)",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp
            )
            OutlinedTextField(
                value = ephemeralNotes,
                onValueChange = { ephemeralNotes = it },
                label = { Text("Quick conference notes — clears when copied...") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            SmallActionPill(
                text = "Copy for Scoutbook Plus & Clear",
                icon = Icons.Rounded.ContentCopy,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                onClick = {
                    if (ephemeralNotes.isNotBlank()) {
                        tap()
                        val formatted = "Scoutmaster Conference (${guide.rank} Rank — ${LocalDate.now()}, ${mm}m): ${ephemeralNotes.trim()}"
                        v360Copy(context, "Scoutmaster Conference Note", formatted)
                        ephemeralNotes = ""
                        running = false
                        elapsedSec = 0
                        onToast("Copied conference note & cleared scratchpad")
                    }
                }
            )
        }
    }
}
