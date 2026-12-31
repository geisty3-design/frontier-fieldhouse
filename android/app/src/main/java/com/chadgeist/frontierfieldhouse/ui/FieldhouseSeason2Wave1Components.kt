package com.chadgeist.frontierfieldhouse.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Sms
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
import com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave1Logic
import com.chadgeist.frontierfieldhouse.util.FieldhouseWave5Logic
import java.time.LocalDate

private val EmeraldReadyS2W1 = Color(0xFF34D399)

private fun copyFieldClipS2W1(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

// ============================================================================
// 1. 1-TAP LIVE UNIT VISIT MODE ("IN THE BASEMENT NOW") -> CONTACT LOG
// ============================================================================

@Composable
fun LiveUnitVisitScratchpadBentoCard(
    state: FieldhouseState,
    scopedUnitId: String? = null,
    onUpdateSeason2Wave1: (Season2Wave1OperationsStateKt) -> Unit,
    onSaveLoggedContact: (UnitContactEntry) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val s2w1 = state.season2Wave1Operations
    val pad = s2w1.visitScratchpad
    val activeUnitId = scopedUnitId ?: pad.activeUnitId
    val ctx = remember(state.units, state.contacts, pad, activeUnitId) {
        FieldhouseSeason2Wave1Logic.evaluateLiveVisitScratchpad(state, activeUnitId)
    }
    val todayIso = remember { LocalDate.now().toString() }

    fun patchPad(transform: (LiveUnitVisitScratchpadKt) -> LiveUnitVisitScratchpadKt) {
        onUpdateSeason2Wave1(
            s2w1.copy(visitScratchpad = transform(pad.copy(activeUnitId = activeUnitId)))
        )
    }

    BentoCard {
        Text(
            text = "IN-MEETING FIELD CAPTURE",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Live Unit Visit Scratchpad (\"In the Basement Now\")",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Pre-loads Key-3 names & open follow-up; 1-tap converts into a logged my.scouting contact.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (scopedUnitId == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.forEach { spec ->
                    FilterChip(
                        selected = spec.unitId == activeUnitId,
                        onClick = { patchPad { it.copy(activeUnitId = spec.unitId) } },
                        label = { Text(spec.badgeLabel, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        TonalListTile {
            Text(
                text = "${ctx.badgeLabel} Key Leaders: ${ctx.knownLeadersSummary}",
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldReadyS2W1,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Previous Open Follow-Up: ${ctx.lastOpenFollowUpText}",
                style = MaterialTheme.typography.labelSmall,
                color = Gold400
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FieldhouseSeason2Wave1Logic.VALID_CONTACT_FORMATS.forEach { fmt ->
                FilterChip(
                    selected = pad.contactFormat == fmt,
                    onClick = { patchPad { it.copy(contactFormat = fmt) } },
                    label = { Text(fmt, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        OutlinedTextField(
            value = pad.visitDate.ifBlank { todayIso },
            onValueChange = { next -> patchPad { it.copy(visitDate = next) } },
            label = { Text("Visit Date (YYYY-MM-DD)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = pad.leadersPresentNote,
            onValueChange = { next -> patchPad { it.copy(leadersPresentNote = next) } },
            label = { Text("Leaders Spoken With Tonight") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = pad.quickStrengthsJot,
            onValueChange = { next -> patchPad { it.copy(quickStrengthsJot = next) } },
            label = { Text("Strengths Observed (youth energy, flags, teamwork)") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = pad.quickGoalsJot,
            onValueChange = { next -> patchPad { it.copy(quickGoalsJot = next) } },
            label = { Text("Collaborative Unit Goals / Support Requested") },
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = pad.nextFollowUpJot,
                onValueChange = { next -> patchPad { it.copy(nextFollowUpJot = next) } },
                label = { Text("Next Follow-Up Action") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = pad.nextFollowUpDueDate,
                onValueChange = { next -> patchPad { it.copy(nextFollowUpDueDate = next) } },
                label = { Text("Due Date") },
                singleLine = true,
                modifier = Modifier.weight(0.65f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SmallActionPill(
                text = "Copy for my.scouting",
                icon = Icons.Rounded.ContentCopy,
                onClick = {
                    val txt = FieldhouseSeason2Wave1Logic.formatScratchpadForCommissionerTools(
                        state,
                        todayIso,
                        activeUnitId
                    )
                    copyFieldClipS2W1(context, "Visit Scratchpad", txt)
                    onToast("Copied scratchpad for my.scouting Commissioner Tools")
                }
            )
            SmallActionPill(
                text = "Save as Contact Log",
                icon = Icons.Rounded.Send,
                containerColor = Gold400,
                contentColor = Pine950,
                onClick = {
                    val entry = FieldhouseSeason2Wave1Logic.convertScratchpadToContactEntry(
                        state,
                        todayIso,
                        activeUnitId
                    )
                    onSaveLoggedContact(entry)
                    onUpdateSeason2Wave1(
                        s2w1.copy(visitScratchpad = LiveUnitVisitScratchpadKt(activeUnitId = activeUnitId))
                    )
                    onToast("Logged ${ctx.badgeLabel} visit & cleared scratchpad")
                }
            )
        }
    }
}

// ============================================================================
// 2. PACK VS. TROOP MEETING-NIGHT OBSERVATION CHECKLIST
// ============================================================================

@Composable
fun MeetingNightObservationBentoCard(
    state: FieldhouseState,
    scopedUnitId: String? = null,
    onUpdateSeason2Wave1: (Season2Wave1OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val s2w1 = state.season2Wave1Operations
    val summary = remember(s2w1.meetingObservationsByUnit) {
        FieldhouseSeason2Wave1Logic.evaluatePortfolioMeetingObservations(state)
    }
    val visibleRows = remember(summary.rows, scopedUnitId) {
        if (scopedUnitId != null) summary.rows.filter { it.unitId == scopedUnitId } else summary.rows
    }

    fun patchObs(
        unitId: String,
        transform: (UnitMeetingNightObservationKt) -> UnitMeetingNightObservationKt
    ) {
        val existing = s2w1.meetingObservationsByUnit[unitId]
            ?: UnitMeetingNightObservationKt(unitId = unitId)
        onUpdateSeason2Wave1(
            s2w1.copy(
                meetingObservationsByUnit = s2w1.meetingObservationsByUnit + (unitId to transform(existing))
            )
        )
    }

    BentoCard {
        Text(
            text = "PACK VS. TROOP MEETING PACING",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Meeting-Night Observation & Pacing Checklist",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${summary.compactBadge} • Tailored for Cub Packs vs. Scouts BSA Troops",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        visibleRows.forEach { row ->
            val obs = row.observation
            TonalListTile {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${row.badgeLabel} (${row.programType})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (row.checksPassedCount == 4) EmeraldReadyS2W1 else Gold400
                    )
                    Text(
                        text = "${row.checksPassedCount}/4 Markers",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                FilterChip(
                    selected = obs.youthLedOpeningAndFlags,
                    onClick = { patchObs(row.unitId) { it.copy(youthLedOpeningAndFlags = !it.youthLedOpeningAndFlags) } },
                    label = { Text(row.labels.check1, style = MaterialTheme.typography.labelSmall) }
                )
                FilterChip(
                    selected = obs.denOrPatrolBreakoutActive,
                    onClick = { patchObs(row.unitId) { it.copy(denOrPatrolBreakoutActive = !it.denOrPatrolBreakoutActive) } },
                    label = { Text(row.labels.check2, style = MaterialTheme.typography.labelSmall) }
                )
                FilterChip(
                    selected = obs.handsOnGameOrSkillChallenge,
                    onClick = { patchObs(row.unitId) { it.copy(handsOnGameOrSkillChallenge = !it.handsOnGameOrSkillChallenge) } },
                    label = { Text(row.labels.check3, style = MaterialTheme.typography.labelSmall) }
                )
                FilterChip(
                    selected = obs.pacingAndClosingMinuteOnTime,
                    onClick = { patchObs(row.unitId) { it.copy(pacingAndClosingMinuteOnTime = !it.pacingAndClosingMinuteOnTime) } },
                    label = { Text(row.labels.check4, style = MaterialTheme.typography.labelSmall) }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = obs.lastObservedDate,
                        onValueChange = { next -> patchObs(row.unitId) { it.copy(lastObservedDate = next) } },
                        label = { Text("Date") },
                        singleLine = true,
                        modifier = Modifier.weight(0.55f)
                    )
                    OutlinedTextField(
                        value = obs.positiveHighlightNote,
                        onValueChange = { next -> patchObs(row.unitId) { it.copy(positiveHighlightNote = next) } },
                        label = { Text("Highlight to Celebrate") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        SmallActionPill(
            text = "Copy Meeting-Night Observation Reflection",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseSeason2Wave1Logic.buildMeetingObservationBriefText(state, scopedUnitId)
                copyFieldClipS2W1(context, "Meeting Reflection", txt)
                onToast("Copied Meeting-Night Observation Reflection")
            }
        )
    }
}

// ============================================================================
// 3. 1-TAP TEXT/EMAIL DRAFT TEMPLATES FOR KEY-3 & ANDY/ABBY
// ============================================================================

@Composable
fun Key3AndDistrictOutreachDraftsBentoCard(
    state: FieldhouseState,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedTemplate by remember { mutableStateOf("pre-visit-checkin") }
    var selectedUnitId by remember { mutableStateOf("pack-358") }

    val draft = remember(
        state.units,
        state.contacts,
        state.roundtable,
        state.droppedYouthOutreach,
        selectedTemplate,
        selectedUnitId
    ) {
        FieldhouseSeason2Wave1Logic.buildOutreachDraft(state, selectedTemplate, selectedUnitId)
    }

    BentoCard {
        Text(
            text = "QUICK COMMISSIONER COMMUNICATIONS",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "1-Tap Key-3 & District Staff Text / Email Drafts",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FieldhouseSeason2Wave1Logic.OUTREACH_DRAFT_TEMPLATES.forEach { tpl ->
                FilterChip(
                    selected = selectedTemplate == tpl.id,
                    onClick = { selectedTemplate = tpl.id },
                    label = { Text(tpl.shortLabel, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        if (selectedTemplate != "andy-abby-monthly-pulse") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.forEach { spec ->
                    FilterChip(
                        selected = selectedUnitId == spec.unitId,
                        onClick = { selectedUnitId = spec.unitId },
                        label = { Text(spec.badgeLabel, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        TonalListTile {
            Text(
                text = "To: ${draft.recipientLabel} • ${draft.subject}",
                style = MaterialTheme.typography.labelSmall,
                color = Gold400,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = draft.body,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SmallActionPill(
                text = "Copy Message",
                icon = Icons.Rounded.ContentCopy,
                containerColor = Gold400,
                contentColor = Pine950,
                onClick = {
                    copyFieldClipS2W1(context, draft.subject, "${draft.subject}\n\n${draft.body}")
                    onToast("Copied \"${draft.subject}\" draft")
                }
            )
            SmallActionPill(
                text = "Email App",
                icon = Icons.Rounded.Email,
                onClick = {
                    runCatching {
                        val toJoin = draft.recipientEmails.joinToString(",")
                        val uri = Uri.parse(
                            "mailto:${Uri.encode(toJoin)}?subject=${Uri.encode(draft.subject)}&body=${Uri.encode(draft.body)}"
                        )
                        context.startActivity(Intent(Intent.ACTION_SENDTO, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }.onFailure {
                        copyFieldClipS2W1(context, draft.subject, "${draft.subject}\n\n${draft.body}")
                        onToast("Copied email draft to clipboard")
                    }
                }
            )
            SmallActionPill(
                text = "SMS / Text",
                icon = Icons.Rounded.Sms,
                onClick = {
                    runCatching {
                        val phone = draft.recipientPhones.firstOrNull().orEmpty()
                        val uri = Uri.parse("smsto:${Uri.encode(phone)}")
                        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
                            putExtra("sms_body", draft.body)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    }.onFailure {
                        copyFieldClipS2W1(context, draft.subject, draft.body)
                        onToast("Copied SMS text to clipboard")
                    }
                }
            )
        }
    }
}

// ============================================================================
// 4. OLEY ROUNDTABLE SIGN-IN QR POSTER & 44-UNIT ATTENDANCE STREAK TRACKER
// ============================================================================

@Composable
fun RtSignInPosterAndStreakTrackerBentoCard(
    state: FieldhouseState,
    onUpdateSeason2Wave1: (Season2Wave1OperationsStateKt) -> Unit,
    onOpenQrSheet: (AndroidQrSheetPayload) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val s2w1 = state.season2Wave1Operations
    val ev = remember(s2w1.rtMonthlyAttendanceHistory) {
        FieldhouseSeason2Wave1Logic.evaluateRtAttendanceStreaks(state)
    }
    var monthIso by remember {
        mutableStateOf(
            state.roundtable.nextMeetingDate.take(7).ifBlank { LocalDate.now().toString().take(7) }
        )
    }
    val presentCodesTonight = state.districtOpsV410.rtPresentUnitCodes

    BentoCard {
        Text(
            text = "OLEY WELCOME TABLE & MULTI-MONTH ATTENDANCE",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Roundtable Sign-In QR Poster & 44-Unit Attendance Streaks",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${ev.compactBadge} • Tonight's Roll-Call: ${presentCodesTonight.size}/44 units",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = monthIso,
                onValueChange = { monthIso = it },
                label = { Text("Month (YYYY-MM)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            SmallActionPill(
                text = "Stamp Month",
                containerColor = Gold400,
                contentColor = Pine950,
                onClick = {
                    val clean = monthIso.trim().take(7)
                    if (clean.isNotBlank()) {
                        val nextHist = FieldhouseSeason2Wave1Logic.stampTonightRtAttendanceSnapshot(
                            s2w1.rtMonthlyAttendanceHistory,
                            presentCodesTonight,
                            clean
                        )
                        onUpdateSeason2Wave1(s2w1.copy(rtMonthlyAttendanceHistory = nextHist))
                        onToast("Archived $clean Roundtable roll-call (${presentCodesTonight.size}/44 units)")
                    }
                }
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ev.mySixStreaks.forEach { item ->
                TonalListTile {
                    Text(
                        text = "${item.badgeLabel}: ${item.consecutiveMonthsPresent}m",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (item.missedThreePlusConsecutive) MaterialTheme.colorScheme.error else Gold400
                    )
                }
            }
        }

        if (ev.districtUnitsMissedThreePlusCodes.isNotEmpty()) {
            TonalListTile {
                Text(
                    text = "Absent 3+ Logged Months (${ev.districtUnitsMissedThreePlusCodes.size}): ${ev.districtUnitsMissedThreePlusCodes.joinToString(", ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Gold400
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallActionPill(
                text = "Table-Tent QR",
                icon = Icons.Rounded.QrCode2,
                onClick = {
                    val (qrText, fullText) = FieldhouseSeason2Wave1Logic.buildRtSignInPosterAndStreakText(state)
                    onOpenQrSheet(
                        AndroidQrSheetPayload(
                            isReport = false,
                            title = "Frontier Roundtable Table-Tent Sign-In QR",
                            subtitle = state.roundtable.location.ifBlank { "Christ Lutheran Church, Oley, PA" },
                            qrText = qrText,
                            fullText = fullText
                        )
                    )
                }
            )
            SmallActionPill(
                text = "Copy Streak Report",
                icon = Icons.Rounded.ContentCopy,
                containerColor = Gold400,
                contentColor = Pine950,
                onClick = {
                    val (_, fullText) = FieldhouseSeason2Wave1Logic.buildRtSignInPosterAndStreakText(state)
                    copyFieldClipS2W1(context, "RT Streak Report", fullText)
                    onToast("Copied Roundtable Sign-In & Streak Summary")
                }
            )
        }
    }
}

// ============================================================================
// 5. TROOP 377F PERMISSION-SLIP & OUTING PARENT INFO SHEET GENERATOR
// ============================================================================

@Composable
fun Troop377ParentInfoSheetBentoCard(
    state: FieldhouseState,
    onUpdateSeason2Wave1: (Season2Wave1OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val s2w1 = state.season2Wave1Operations
    val sheet = s2w1.troop377ParentInfoSheet
    val ev = remember(sheet, state.outingCalculator) {
        FieldhouseSeason2Wave1Logic.evaluateTroop377ParentInfoSheet(state)
    }

    fun patchSheet(transform: (Troop377ParentInfoSheetPlanKt) -> Troop377ParentInfoSheetPlanKt) {
        onUpdateSeason2Wave1(s2w1.copy(troop377ParentInfoSheet = transform(sheet)))
    }

    BentoCard {
        Text(
            text = "TROOP 377F FAMILY COMMUNICATIONS",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Permission-Slip & Outing Parent Info Sheet Generator",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = ev.compactBadge,
            style = MaterialTheme.typography.bodySmall,
            color = if (ev.isParentSheetComplete) EmeraldReadyS2W1 else MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = sheet.departureMeetTimeAndSpot,
            onValueChange = { next -> patchSheet { it.copy(departureMeetTimeAndSpot = next) } },
            label = { Text("Meet / Departure Time & Spot") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = sheet.returnEstimateTimeAndSpot,
            onValueChange = { next -> patchSheet { it.copy(returnEstimateTimeAndSpot = next) } },
            label = { Text("Estimated Return / Pickup Time & Spot") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = sheet.venueAddressAnd911Note,
            onValueChange = { next -> patchSheet { it.copy(venueAddressAnd911Note = next) } },
            label = { Text("Camp / Trailhead 911 Street Address") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = sheet.emergencyAdultContactNote,
            onValueChange = { next -> patchSheet { it.copy(emergencyAdultContactNote = next) } },
            label = { Text("Adult Outing Leader & Cell Contact") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = if (sheet.perScoutFeeDollars == 0.0) "" else sheet.perScoutFeeDollars.toString(),
                onValueChange = { next ->
                    patchSheet { it.copy(perScoutFeeDollars = maxOf(0.0, next.toDoubleOrNull() ?: 0.0)) }
                },
                label = { Text("Fee ($)") },
                singleLine = true,
                modifier = Modifier.weight(0.55f)
            )
            OutlinedTextField(
                value = sheet.feeDueDate,
                onValueChange = { next -> patchSheet { it.copy(feeDueDate = next) } },
                label = { Text("Fee Due Date") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        OutlinedTextField(
            value = sheet.gearHighlightNote,
            onValueChange = { next -> patchSheet { it.copy(gearHighlightNote = next) } },
            label = { Text("Key Packing & Weather Gear Highlight") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        FilterChip(
            selected = sheet.ahmrAndPermissionReminderIncluded,
            onClick = {
                patchSheet {
                    it.copy(ahmrAndPermissionReminderIncluded = !it.ahmrAndPermissionReminderIncluded)
                }
            },
            label = {
                Text(
                    "Include Permission Slip + AHMR Parts A/B & Labeled Meds Reminder",
                    style = MaterialTheme.typography.labelSmall
                )
            }
        )

        SmallActionPill(
            text = "Copy Parent Outing Info Sheet",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseSeason2Wave1Logic.buildTroop377ParentInfoSheetText(state)
                copyFieldClipS2W1(context, "Parent Outing Sheet", txt)
                onToast("Copied Troop 377F Parent Outing Info Sheet")
            }
        )
    }
}

// ============================================================================
// 6. 2027 AGE- & RANK-APPROPRIATE ACTIVITY MATRIX (CUB VS. SCOUTS BSA)
// ============================================================================

@Composable
fun AgeAppropriate2027ActivityMatrixBentoCard(
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedId by remember {
        mutableStateOf(FieldhouseSeason2Wave1Logic.AGE_APPROPRIATE_2027_ACTIVITY_MATRIX.first().id)
    }
    val row = remember(selectedId) {
        FieldhouseSeason2Wave1Logic.getAgeAppropriate2027ActivityRow(selectedId)
    }

    BentoCard {
        Text(
            text = "2027 GTSS AGE-APPROPRIATE GUIDELINES",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Age- & Rank-Appropriate Activity Matrix (Cub vs. Scouts BSA)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FieldhouseSeason2Wave1Logic.AGE_APPROPRIATE_2027_ACTIVITY_MATRIX.forEach { item ->
                FilterChip(
                    selected = item.id == row.id,
                    onClick = { selectedId = item.id },
                    label = { Text(item.shortTitle, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        TonalListTile {
            Text("LIONS & TIGERS (K–1)", style = MaterialTheme.typography.labelSmall, color = Gold400, fontWeight = FontWeight.ExtraBold)
            Text(row.lionsTigersRule, style = MaterialTheme.typography.bodySmall)
        }
        TonalListTile {
            Text("WOLVES & BEARS (2–3)", style = MaterialTheme.typography.labelSmall, color = Gold400, fontWeight = FontWeight.ExtraBold)
            Text(row.wolvesBearsRule, style = MaterialTheme.typography.bodySmall)
        }
        TonalListTile {
            Text("WEBELOS & ARROW OF LIGHT (4–5)", style = MaterialTheme.typography.labelSmall, color = EmeraldReadyS2W1, fontWeight = FontWeight.ExtraBold)
            Text(row.webelosAolRule, style = MaterialTheme.typography.bodySmall)
        }
        TonalListTile {
            Text("SCOUTS BSA (11–17)", style = MaterialTheme.typography.labelSmall, color = EmeraldReadyS2W1, fontWeight = FontWeight.ExtraBold)
            Text(row.scoutsBsaRule, style = MaterialTheme.typography.bodySmall)
            Text("Citation: ${row.citation}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        SmallActionPill(
            text = "Copy ${row.shortTitle} Age Matrix",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseSeason2Wave1Logic.formatAgeAppropriate2027ShareText(row)
                copyFieldClipS2W1(context, row.shortTitle, txt)
                onToast("Copied ${row.shortTitle} age matrix")
            }
        )
    }
}
