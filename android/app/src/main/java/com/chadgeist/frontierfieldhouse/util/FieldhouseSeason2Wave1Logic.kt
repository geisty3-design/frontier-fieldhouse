package com.chadgeist.frontierfieldhouse.util

import com.chadgeist.frontierfieldhouse.data.FieldhouseSeedAndCodec
import com.chadgeist.frontierfieldhouse.model.*
import java.time.Instant
import java.util.Locale

data class LiveVisitContextSummaryKt(
    val unitId: String,
    val unitName: String,
    val badgeLabel: String,
    val knownLeadersSummary: String,
    val lastOpenFollowUpText: String,
    val hasDraftContent: Boolean
)

data class MeetingObservationLabelsKt(
    val check1: String,
    val check2: String,
    val check3: String,
    val check4: String
)

data class UnitMeetingObservationRowKt(
    val unitId: String,
    val badgeLabel: String,
    val programType: String,
    val labels: MeetingObservationLabelsKt,
    val observation: UnitMeetingNightObservationKt,
    val checksPassedCount: Int,
    val isObserved: Boolean
)

data class PortfolioMeetingObservationSummaryKt(
    val rows: List<UnitMeetingObservationRowKt>,
    val observedUnitsCount: Int,
    val compactBadge: String
)

data class OutreachDraftTemplateMetaKt(
    val id: String,
    val shortLabel: String,
    val audienceType: String
)

data class GeneratedOutreachDraftKt(
    val recipientLabel: String,
    val recipientEmails: List<String>,
    val recipientPhones: List<String>,
    val subject: String,
    val body: String
)

data class MySixRtStreakItemKt(
    val unitId: String,
    val unitCode: String,
    val badgeLabel: String,
    val consecutiveMonthsPresent: Int,
    val missedThreePlusConsecutive: Boolean
)

data class RtAttendanceStreakSummaryKt(
    val loggedMonthsCount: Int,
    val latestMonthIso: String,
    val latestPresentCount: Int,
    val mySixStreaks: List<MySixRtStreakItemKt>,
    val districtUnitsMissedThreePlusCodes: List<String>,
    val topStreakUnitCodes: List<Pair<String, Int>>,
    val compactBadge: String
)

data class Troop377ParentSheetEvaluationKt(
    val isParentSheetComplete: Boolean,
    val compactBadge: String
)

data class AgeAppropriate2027ActivityRowKt(
    val id: String,
    val shortTitle: String,
    val categoryLabel: String,
    val lionsTigersRule: String,
    val wolvesBearsRule: String,
    val webelosAolRule: String,
    val scoutsBsaRule: String,
    val citation: String
)

object FieldhouseSeason2Wave1Logic {

    val MY_SIX_RT_CODE_BY_UNIT_ID: Map<String, String> = mapOf(
        "pack-307" to "P-307F",
        "pack-333" to "P-333F",
        "pack-358" to "P-358B",
        "troop-358" to "T-358B",
        "pack-585" to "P-585F",
        "troop-585" to "T-585F"
    )

    val VALID_CONTACT_FORMATS: List<String> = listOf(
        "In-Person Visit",
        "Phone/Text",
        "Email Outreach",
        "Committee Meeting",
        "District Event"
    )

    // =========================================================================
    // 1. 1-TAP LIVE UNIT VISIT MODE ("IN THE BASEMENT NOW") -> CONTACT LOG
    //    (Strictly zero confidentialCoachingNote leakage!)
    // =========================================================================

    fun evaluateLiveVisitScratchpad(
        state: FieldhouseState,
        overrideUnitId: String? = null
    ): LiveVisitContextSummaryKt {
        val pad = state.season2Wave1Operations.visitScratchpad
        val targetId = overrideUnitId ?: pad.activeUnitId
        val spec = FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.firstOrNull { it.unitId == targetId }
            ?: FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.first()
        val unit = state.units.firstOrNull { it.id == spec.unitId }
        val namedLeaders = (unit?.leaders ?: emptyList())
            .filter { it.name.isNotBlank() }
            .map { "${it.name.trim()} (${it.role.trim().ifBlank { "Key Leader" }})" }

        val openFollowUp = state.contacts
            .filter { it.unitId == spec.unitId && it.followUpAction.isNotBlank() && !it.followUpCompleted }
            .maxByOrNull { it.contactDate }

        val hasDraft = pad.leadersPresentNote.isNotBlank() ||
            pad.quickStrengthsJot.isNotBlank() ||
            pad.quickGoalsJot.isNotBlank() ||
            pad.nextFollowUpJot.isNotBlank()

        return LiveVisitContextSummaryKt(
            unitId = spec.unitId,
            unitName = unit?.name ?: spec.badgeLabel,
            badgeLabel = spec.badgeLabel,
            knownLeadersSummary = if (namedLeaders.isNotEmpty()) namedLeaders.joinToString(", ") else "No Key-3 names entered yet",
            lastOpenFollowUpText = if (openFollowUp != null) {
                val due = if (openFollowUp.followUpDueDate.isNotBlank()) " (Due ${openFollowUp.followUpDueDate})" else ""
                "${openFollowUp.followUpAction}$due"
            } else "No open follow-up queued",
            hasDraftContent = hasDraft
        )
    }

    fun convertScratchpadToContactEntry(
        state: FieldhouseState,
        todayIso: String,
        overrideUnitId: String? = null,
        nowIso: String = Instant.now().toString()
    ): UnitContactEntry {
        val pad = state.season2Wave1Operations.visitScratchpad
        val ctx = evaluateLiveVisitScratchpad(state, overrideUnitId)
        val unit = state.units.firstOrNull { it.id == ctx.unitId }
        val fallbackLeaders = (unit?.leaders ?: emptyList())
            .filter { it.name.isNotBlank() }
            .joinToString(", ") { it.name.trim() }

        return UnitContactEntry(
            id = "cnt-visit-${System.currentTimeMillis()}",
            unitId = ctx.unitId,
            unitName = unit?.name ?: ctx.badgeLabel,
            contactDate = pad.visitDate.ifBlank { todayIso },
            contactFormat = pad.contactFormat.ifBlank { "In-Person Visit" },
            leadersSpokenWith = pad.leadersPresentNote.ifBlank { fallbackLeaders.ifBlank { "Unit Key 3 / Leadership" } },
            strengthsObserved = pad.quickStrengthsJot.ifBlank { "Positive youth engagement and steady program delivery." },
            collaborativeGoals = pad.quickGoalsJot.ifBlank { "Continuing unit-selected seasonal program and membership goals." },
            followUpAction = pad.nextFollowUpJot.ifBlank { "Continue monthly commissioner check-in." },
            followUpDueDate = pad.nextFollowUpDueDate.trim(),
            followUpCompleted = false,
            syncedToMyScouting = false,
            createdAt = nowIso,
            updatedAt = nowIso
        )
    }

    fun formatScratchpadForCommissionerTools(
        state: FieldhouseState,
        todayIso: String,
        overrideUnitId: String? = null
    ): String {
        val entry = convertScratchpadToContactEntry(state, todayIso, overrideUnitId)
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

    // =========================================================================
    // 2. PACK VS. TROOP MEETING-NIGHT OBSERVATION CHECKLIST
    // =========================================================================

    fun getMeetingObservationLabels(programType: String): MeetingObservationLabelsKt {
        return if (programType == "Pack") {
            MeetingObservationLabelsKt(
                check1 = "Youth-Led Flag Opening & Scout Oath/Law",
                check2 = "Active Den Breakouts / Hands-On Adventure",
                check3 = "Parent Engagement & Brief Family Announcements",
                check4 = "Crisp 60-Minute Pacing & Positive Closing"
            )
        } else {
            MeetingObservationLabelsKt(
                check1 = "SPL / Youth-Led Opening & Uniformed Flags",
                check2 = "Patrol Corners & Older-Scout Skill Instruction",
                check3 = "Interpatrol Game or Hands-On Scouting Challenge",
                check4 = "Scoutmaster Minute & Youth PLC Wrap-Up on Time"
            )
        }
    }

    fun evaluatePortfolioMeetingObservations(state: FieldhouseState): PortfolioMeetingObservationSummaryKt {
        val obsByUnit = state.season2Wave1Operations.meetingObservationsByUnit
        val rows = FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.map { spec ->
            val obs = obsByUnit[spec.unitId] ?: UnitMeetingNightObservationKt(unitId = spec.unitId)
            val checks = (if (obs.youthLedOpeningAndFlags) 1 else 0) +
                (if (obs.denOrPatrolBreakoutActive) 1 else 0) +
                (if (obs.handsOnGameOrSkillChallenge) 1 else 0) +
                (if (obs.pacingAndClosingMinuteOnTime) 1 else 0)
            val isObserved = checks > 0 || obs.lastObservedDate.isNotBlank() || obs.positiveHighlightNote.isNotBlank()
            UnitMeetingObservationRowKt(
                unitId = spec.unitId,
                badgeLabel = spec.badgeLabel,
                programType = spec.program,
                labels = getMeetingObservationLabels(spec.program),
                observation = obs,
                checksPassedCount = checks,
                isObserved = isObserved
            )
        }
        val observedCount = rows.count { it.isObserved }
        return PortfolioMeetingObservationSummaryKt(
            rows = rows,
            observedUnitsCount = observedCount,
            compactBadge = "Meetings Observed $observedCount/6"
        )
    }

    fun buildMeetingObservationBriefText(state: FieldhouseState, unitId: String? = null): String {
        val profile = state.profileOverride
        val summary = evaluatePortfolioMeetingObservations(state)
        val targets = if (unitId != null) summary.rows.filter { it.unitId == unitId } else summary.rows
        return buildString {
            if (unitId != null && targets.isNotEmpty()) {
                appendLine("MEETING-NIGHT COLLABORATIVE REFLECTION — ${targets.first().badgeLabel.uppercase()}")
            } else {
                appendLine("FRONTIER 6-UNIT MEETING-NIGHT OBSERVATION SUMMARY")
            }
            appendLine("Prepared by: ${profile.name}, Unit Commissioner (${profile.district})")
            appendLine()
            targets.forEach { r ->
                val dt = if (r.observation.lastObservedDate.isNotBlank()) " • ${r.observation.lastObservedDate}" else ""
                appendLine("• ${r.badgeLabel} (${r.programType} Meeting$dt): ${r.checksPassedCount}/4 Pacing & Program Markers")
                appendLine("  [${if (r.observation.youthLedOpeningAndFlags) "✓" else "·"}] ${r.labels.check1} | [${if (r.observation.denOrPatrolBreakoutActive) "✓" else "·"}] ${r.labels.check2}")
                appendLine("  [${if (r.observation.handsOnGameOrSkillChallenge) "✓" else "·"}] ${r.labels.check3} | [${if (r.observation.pacingAndClosingMinuteOnTime) "✓" else "·"}] ${r.labels.check4}")
                if (r.observation.positiveHighlightNote.isNotBlank()) {
                    appendLine("  Celebrated Highlight: ${r.observation.positiveHighlightNote.trim()}")
                }
            }
        }.trim()
    }

    // =========================================================================
    // 3. 1-TAP TEXT/EMAIL DRAFT TEMPLATES FOR KEY-3 & ANDY/ABBY
    //    (Strictly excludes confidentialCoachingNote & commissionerPrivateNotes!)
    // =========================================================================

    val OUTREACH_DRAFT_TEMPLATES: List<OutreachDraftTemplateMetaKt> = listOf(
        OutreachDraftTemplateMetaKt("pre-visit-checkin", "Pre-Visit Check-In", "unit-key3"),
        OutreachDraftTemplateMetaKt("post-visit-thankyou", "Post-Visit Thank-You", "unit-key3"),
        OutreachDraftTemplateMetaKt("jan-2027-renewal-headsup", "2027 Renewal & YPT", "unit-key3"),
        OutreachDraftTemplateMetaKt("rt-personal-invite", "Oley Roundtable Invite", "unit-key3"),
        OutreachDraftTemplateMetaKt("andy-abby-monthly-pulse", "Andy & Abby Pulse", "district-key3")
    )

    fun buildOutreachDraft(
        state: FieldhouseState,
        templateId: String,
        unitId: String
    ): GeneratedOutreachDraftKt {
        val profile = state.profileOverride
        val spec = FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.firstOrNull { it.unitId == unitId }
            ?: FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.first()
        val unit = state.units.firstOrNull { it.id == spec.unitId }
        val leaders = (unit?.leaders ?: emptyList()).filter { it.name.isNotBlank() }
        val firstNames = leaders.map { it.name.trim().substringBefore(' ') }
        val greeting = if (firstNames.isNotEmpty()) {
            "Hi ${firstNames.joinToString(", ")},"
        } else {
            "Hi ${spec.badgeLabel} Key 3 Team,"
        }
        val emails = leaders.map { it.email.trim() }.filter { it.contains('@') }.distinct()
        val phones = leaders.map { it.phone.trim() }.filter { it.length >= 7 }.distinct()

        val rtVenue = state.roundtable.location.ifBlank { FieldhouseSeedAndCodec.DEFAULT_FRONTIER_RT_VENUE }
        val rtDate = state.roundtable.nextMeetingDate.ifBlank { "our upcoming 2nd Wednesday (7:00 PM)" }
        val latestContact = state.contacts.filter { it.unitId == spec.unitId }.maxByOrNull { it.contactDate }

        var recipientLabel = "${spec.badgeLabel} Key 3"
        val subject: String
        val body: String

        when (templateId) {
            "post-visit-thankyou" -> {
                subject = "Thank You — ${spec.badgeLabel} Visit Follow-Up"
                val strengthLine = if (latestContact != null && latestContact.strengthsObserved.isNotBlank()) {
                    "I really appreciated seeing: ${latestContact.strengthsObserved}"
                } else {
                    "It was great seeing the energy and Scout spirit in your unit."
                }
                val followLine = if (latestContact != null && latestContact.followUpAction.isNotBlank()) {
                    val due = if (latestContact.followUpDueDate.isNotBlank()) " (by ${latestContact.followUpDueDate})" else ""
                    "\n\nMy follow-up item for you: ${latestContact.followUpAction}$due."
                } else ""
                body = "$greeting\n\nThank you for welcoming me at ${spec.badgeLabel}! $strengthLine$followLine\n\nPlease reach out anytime I can help with council syncs, Roundtable resources, or seasonal planning.\n\nYours in Scouting,\n${profile.name}\nUnit Commissioner, ${profile.district}"
            }
            "jan-2027-renewal-headsup" -> {
                subject = "${spec.badgeLabel} — 2027 Active Registration & SAFEguarding Support"
                body = "$greeting\n\nQuick friendly check-in on ${spec.badgeLabel}'s my.scouting roster: with Scouting America's elimination of membership grace periods effective January 1, 2027, every participating youth and adult needs active current registration and up-to-date SAFEguarding/YPT.\n\nIf you spot any paid renewal stuck in council sync or need a hand reviewing expiring adult training or the February 2028 common renewal alignment, let me know and I will gladly help escalate it with Abby Wertman.\n\nYours in Scouting,\n${profile.name}\nUnit Commissioner, ${profile.district}"
            }
            "rt-personal-invite" -> {
                subject = "Frontier District Roundtable Invite — $rtDate"
                val focusLine = if (state.roundtable.workshopMonthTheme.isNotBlank()) {
                    "This month's focus: ${state.roundtable.workshopMonthTheme}."
                } else {
                    "We'll have practical Cub & Scouts BSA breakouts, upcoming district activity details, and fellowship with neighboring Frontier leaders."
                }
                body = "$greeting\n\nJust a personal invite to join us for Frontier District Roundtable on $rtDate at $rtVenue!\n$focusLine\n\nEven having one leader or parent committee rep from ${spec.badgeLabel} there is awesome. Hope to see you in Oley!\n\nYours in Scouting,\n${profile.name}\nFrontier District Roundtable & Unit Commissioner"
            }
            "andy-abby-monthly-pulse" -> {
                recipientLabel = "Andy Rimby & Abby Wertman (Frontier Key 3)"
                subject = "Frontier 6-Unit Commissioner Pulse — ${profile.name}"
                val unitLines = FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.joinToString("\n") { s ->
                    val last = state.contacts.filter { it.unitId == s.unitId }.maxByOrNull { it.contactDate }
                    val lastTxt = if (last != null) "${last.contactDate} (${last.contactFormat})" else "Pending initial log"
                    "• ${s.badgeLabel}: Last contact $lastTxt"
                }
                val out = state.droppedYouthOutreach
                body = "Hi Andy and Abby,\n\nHere is my quick Frontier 6-unit commissioner pulse ahead of our 6:15 PM District Commissioner huddle:\n$unitLines\n• Dropped-Youth Outreach Summary: ${out.totalContacted} contacted (${out.activePaidRenewalNeedsSync} paid/needs council sync, ${out.awaitingReply} awaiting reply, ${out.bouncedEmailsForPhoneText} phone follow-ups).\n\nSee you Wednesday!\n${profile.name} (#${profile.bsaId})"
            }
            else -> {
                subject = "${spec.badgeLabel} — Quick Commissioner Check-In"
                val mtg = if (!unit?.meetingNight.isNullOrBlank()) " (${unit!!.meetingNight})" else ""
                body = "$greeting\n\nHope your week is going well! I wanted to check in ahead of your upcoming ${spec.badgeLabel} meeting$mtg to see if there is anything your leaders need from Frontier District or Hawk Mountain Council right now.\n\nWould it work well for me to stop by for a quick hello and support visit? No special agenda needed—just happy to cheer on your program.\n\nYours in Scouting,\n${profile.name}\nUnit Commissioner, ${profile.district}"
            }
        }

        return GeneratedOutreachDraftKt(
            recipientLabel = recipientLabel,
            recipientEmails = if (templateId == "andy-abby-monthly-pulse") emptyList() else emails,
            recipientPhones = if (templateId == "andy-abby-monthly-pulse") emptyList() else phones,
            subject = subject,
            body = body
        )
    }

    // =========================================================================
    // 4. OLEY ROUNDTABLE SIGN-IN QR POSTER & 44-UNIT ATTENDANCE STREAKS
    //    (Strictly excludes commissionerPrivateNotes!)
    // =========================================================================

    fun stampTonightRtAttendanceSnapshot(
        existingHistory: List<RtMonthlyAttendanceSnapshotKt>,
        presentUnitCodes: List<String>,
        monthIso: String,
        nowIso: String = Instant.now().toString()
    ): List<RtMonthlyAttendanceSnapshotKt> {
        val cleanMonth = monthIso.trim().take(7)
        if (cleanMonth.isBlank()) return existingHistory
        val cleanCodes = presentUnitCodes.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        val entry = RtMonthlyAttendanceSnapshotKt(
            id = "rtm-$cleanMonth",
            monthIso = cleanMonth,
            presentUnitCodes = cleanCodes,
            updatedAt = nowIso
        )
        return (listOf(entry) + existingHistory.filterNot { it.monthIso == cleanMonth })
            .sortedByDescending { it.monthIso }
    }

    fun evaluateRtAttendanceStreaks(state: FieldhouseState): RtAttendanceStreakSummaryKt {
        val sorted = state.season2Wave1Operations.rtMonthlyAttendanceHistory
            .sortedByDescending { it.monthIso }
        val loggedCount = sorted.size
        val latest = sorted.firstOrNull()

        fun computeStreak(code: String): Int {
            var s = 0
            for (snap in sorted) {
                if (snap.presentUnitCodes.contains(code)) s += 1 else break
            }
            return s
        }

        fun computeMissedThreePlus(code: String): Boolean {
            if (sorted.size < 3) return false
            return !sorted[0].presentUnitCodes.contains(code) &&
                !sorted[1].presentUnitCodes.contains(code) &&
                !sorted[2].presentUnitCodes.contains(code)
        }

        val mySix = FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.map { spec ->
            val code = MY_SIX_RT_CODE_BY_UNIT_ID[spec.unitId] ?: "P-307F"
            MySixRtStreakItemKt(
                unitId = spec.unitId,
                unitCode = code,
                badgeLabel = spec.badgeLabel,
                consecutiveMonthsPresent = computeStreak(code),
                missedThreePlusConsecutive = computeMissedThreePlus(code)
            )
        }

        val missedAll = FieldhouseWave9Logic.FRONTIER_44_UNIT_CODES.filter { computeMissedThreePlus(it) }
        val topStreaks = FieldhouseWave9Logic.FRONTIER_44_UNIT_CODES
            .map { it to computeStreak(it) }
            .filter { it.second > 0 }
            .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })
            .take(8)

        val badge = if (loggedCount == 0) {
            "0 RT Months Archived"
        } else {
            "$loggedCount Mo Archived • Latest ${latest?.presentUnitCodes?.size ?: 0}/44"
        }

        return RtAttendanceStreakSummaryKt(
            loggedMonthsCount = loggedCount,
            latestMonthIso = latest?.monthIso.orEmpty(),
            latestPresentCount = latest?.presentUnitCodes?.size ?: 0,
            mySixStreaks = mySix,
            districtUnitsMissedThreePlusCodes = missedAll,
            topStreakUnitCodes = topStreaks,
            compactBadge = badge
        )
    }

    fun buildRtSignInPosterAndStreakText(state: FieldhouseState): Pair<String, String> {
        val venue = state.roundtable.location.ifBlank { FieldhouseSeedAndCodec.DEFAULT_FRONTIER_RT_VENUE }
        val nextDate = state.roundtable.nextMeetingDate.ifBlank { "2nd Wednesday • 7:00 PM" }
        val theme = state.roundtable.workshopMonthTheme.ifBlank { "Frontier District Monthly Roundtable" }
        val ev = evaluateRtAttendanceStreaks(state)

        val qrText = "FFH1|RT_SIGNIN|$nextDate|$venue|$theme"
        val fullText = buildString {
            appendLine("FRONTIER DISTRICT (05) ROUNDTABLE — TABLE-TENT SIGN-IN & ATTENDANCE SUMMARY")
            appendLine("Date: $nextDate • Venue: $venue")
            appendLine("Monthly Focus: $theme")
            appendLine("Sign-In Instructions: Check off your Pack or Troop at the Frontier welcome table so your unit receives tonight's breakout packet & announcements!")
            appendLine()
            appendLine("Archived Roundtable Months Tracked: ${ev.loggedMonthsCount}")
            if (ev.topStreakUnitCodes.isNotEmpty()) {
                appendLine("Active Attendance Streaks: ${ev.topStreakUnitCodes.joinToString(", ") { "${it.first} (${it.second}m)" }}")
            } else {
                appendLine("Active Attendance Streaks: Stamp tonight's roll-call to start tracking multi-month unit streaks.")
            }
            if (ev.districtUnitsMissedThreePlusCodes.isNotEmpty()) {
                appendLine("Units Absent 3+ Consecutive Months (Friendly UC Invite Target): ${ev.districtUnitsMissedThreePlusCodes.joinToString(", ")}")
            }
        }.trim()

        return qrText to fullText
    }

    // =========================================================================
    // 5. TROOP 377F PERMISSION-SLIP & OUTING PARENT INFO SHEET GENERATOR
    // =========================================================================

    fun evaluateTroop377ParentInfoSheet(state: FieldhouseState): Troop377ParentSheetEvaluationKt {
        val p = state.season2Wave1Operations.troop377ParentInfoSheet
        val complete = p.departureMeetTimeAndSpot.isNotBlank() &&
            p.returnEstimateTimeAndSpot.isNotBlank() &&
            p.venueAddressAnd911Note.isNotBlank() &&
            p.emergencyAdultContactNote.isNotBlank()
        return Troop377ParentSheetEvaluationKt(
            isParentSheetComplete = complete,
            compactBadge = if (complete) "Parent Info Sheet Ready ✓" else "Fill Meet Times & Emergency Contact"
        )
    }

    fun buildTroop377ParentInfoSheetText(state: FieldhouseState): String {
        val calc = state.outingCalculator
        val p = state.season2Wave1Operations.troop377ParentInfoSheet
        val title = calc.outingName.ifBlank { "Upcoming Troop 377F Outing" }
        val feeFmt = String.format(Locale.US, "%.2f", p.perScoutFeeDollars)
        val dueSuffix = if (p.feeDueDate.isNotBlank()) " (Due ${p.feeDueDate})" else ""
        return buildString {
            appendLine("TROOP 377F FAMILY OUTING & PERMISSION INFO SHEET — ${title.uppercase()}")
            appendLine("Format: ${if (calc.isOvernight) "Overnight Campout (GTSS Two-Deep & Separate Tenting)" else "Day Activity"}")
            appendLine("• Meet / Departure: ${p.departureMeetTimeAndSpot.ifBlank { "TBD at Chartered Org parking lot" }}")
            appendLine("• Estimated Return / Pickup: ${p.returnEstimateTimeAndSpot.ifBlank { "TBD (text tree update 30 min out)" }}")
            appendLine("• Destination & 911 Address: ${p.venueAddressAnd911Note.ifBlank { "TBD" }}")
            appendLine("• Per-Scout Outing/Grub Fee: \$$feeFmt$dueSuffix")
            appendLine("• Adult Outing Leader Contact: ${p.emergencyAdultContactNote.ifBlank { "Chad Geist / Troop 377F Adult Leadership" }}")
            appendLine("• Key Packing & Weather Gear: ${p.gearHighlightNote.ifBlank { "Ten Essentials, weather layers, refillable water bottle, headlamp, and Class A/B uniform per PLC plan." }}")
            if (p.ahmrAndPermissionReminderIncluded) {
                appendLine("• Required Before Departure: Signed Troop 377F Activity Permission Slip + current Annual Health & Medical Record (Parts A & B) on file + labeled personal medications handed to adult medic.")
            }
        }.trim()
    }

    // =========================================================================
    // 6. 2027 AGE- & RANK-APPROPRIATE ACTIVITY MATRIX (CUB VS. SCOUTS BSA)
    // =========================================================================

    val AGE_APPROPRIATE_2027_ACTIVITY_MATRIX: List<AgeAppropriate2027ActivityRowKt> = listOf(
        AgeAppropriate2027ActivityRowKt(
            id = "archery-bb-and-shooting-sports",
            shortTitle = "Range & Target Activities",
            categoryLabel = "2027 Range & Target Activities Manual",
            lionsTigersRule = "Council/district day-camp or council-operated ranges ONLY: Archery & slingshot allowed; Lions prohibited from BB guns (Tigers may shoot BB at council events with 1-on-1 adult partner). Prohibited at den/pack unit meetings.",
            wolvesBearsRule = "Council/district range events ONLY with certified Range Safety Officer: Archery, BB gun, and slingshot permitted. Unit-level Pack/Den shooting ranges remain strictly prohibited.",
            webelosAolRule = "Council/district range events ONLY: Archery, BB/pellet rifle, and slingshot under certified range supervision. No unit-level shooting sports.",
            scoutsBsaRule = "Archery, rifle (.22 / air), shotgun, and tomahawk permitted on approved ranges with NRA/USA Archery certified Range Masters and GTSS ratios.",
            citation = "Early 2027 GTSS & Range and Target Activities Manual"
        ),
        AgeAppropriate2027ActivityRowKt(
            id = "pocketknives-saws-and-axes",
            shortTitle = "Knives, Saws & Woods Tools",
            categoryLabel = "Whittling / Totin' Chip Progression",
            lionsTigersRule = "Pocketknives, fixed blades, saws, and axes are NOT permitted for Lions or Tigers.",
            wolvesBearsRule = "Bears (3rd grade) may earn pocketknife privileges via the Bear Claws adventure (folding pocketknife only under direct adult supervision; no saws/axes). Wolves do not use knives.",
            webelosAolRule = "Folding pocketknives permitted after earning Webelos/AOL knife safety adventure; camp saws and axes remain reserved for Scouts BSA.",
            scoutsBsaRule = "Folding pocketknives, camp saws, and hand axes/hatchets permitted inside a safe ax yard after earning Totin' Chip (sheath knives discouraged/restricted per camp policy).",
            citation = "Guide to Safe Scouting — Age-Appropriate Guidelines & Knife Safety"
        ),
        AgeAppropriate2027ActivityRowKt(
            id = "overnight-camping-and-baloo",
            shortTitle = "Overnight Camping & Trips",
            categoryLabel = "BALOO vs. Patrol Overnighters",
            lionsTigersRule = "Pack-coordinated family overnighters on council-approved sites with >=1 BALOO-trained adult + parent/guardian attending with their Lion or Tiger (no solo den campouts).",
            wolvesBearsRule = "Pack-coordinated family overnighters on council-approved sites with >=1 BALOO-trained leader; youth tent with parent/guardian or same-gender <2-yr gap.",
            webelosAolRule = "Pack BALOO overnighters OR council-approved Webelos/AOL den overnighters (max 2 consecutive nights) with BALOO-trained leadership; may visit a Troop campout as day visitors or accompanied by parents/Pack BALOO leadership.",
            scoutsBsaRule = "Multi-night patrol & troop campouts, winter camping, Klondike overnighters, and weeklong HMSR resident camp with two-deep 21+ leadership (separate adult/youth tenting, <=2-yr youth age gap).",
            citation = "Early 2027 Guide to Safe Scouting — Camping & BALOO Matrix"
        ),
        AgeAppropriate2027ActivityRowKt(
            id = "service-project-tools-and-machinery",
            shortTitle = "Service & Eagle Project Tools",
            categoryLabel = "Age-Graded Tool & Ladder Safety",
            lionsTigersRule = "Manual hand litter-pickers, rakes, trowels, and painting brushes at ground level only; zero power tools or ladders.",
            wolvesBearsRule = "Manual hand garden tools and ground-level painting/sorting only; zero power tools, lawnmowers, or ladders.",
            webelosAolRule = "Manual hand tools (rakes, shovels, hand screwdrivers, paint rollers) at ground level only; zero motorized or power tools.",
            scoutsBsaRule = "Under 14: manual tools + cordless drills/sanders under adult supervision. 14–15: select residential cordless tools & step ladders <=6 ft. 16–17: supervised circular/miter saws & trimmers per GTSS Service Project Tool Matrix (chainsaws & riding mowers prohibited for all youth <18).",
            citation = "Guide to Safe Scouting — Service Project Planning & Tool Matrix"
        ),
        AgeAppropriate2027ActivityRowKt(
            id = "climbing-bouldering-and-cope",
            shortTitle = "Climbing, Rappelling & COPE",
            categoryLabel = "Climb On Safely",
            lionsTigersRule = "Low bouldering (feet <= shoulder height with spotters) and age-rated council climbing towers only; no rappelling or COPE.",
            wolvesBearsRule = "Bouldering and council/commercial top-rope climbing walls under Climb On Safely qualified instructors; no free-fall rappelling or high COPE.",
            webelosAolRule = "Top-rope climbing walls/towers under Climb On Safely supervision; rappelling and COPE remain Scouts BSA+.",
            scoutsBsaRule = "Top-rope rock climbing, rappelling, and Low COPE (all Scouts BSA); High COPE and lead-climbing programs generally restricted to older Scouts (13+/14+) per Climb On Safely.",
            citation = "Guide to Safe Scouting — Climb On Safely & Age Guidelines"
        ),
        AgeAppropriate2027ActivityRowKt(
            id = "aquatics-canoeing-and-rafting",
            shortTitle = "Swimming, Canoes & Whitewater",
            categoryLabel = "Safe Swim Defense & Safety Afloat",
            lionsTigersRule = "Safe Swim Defense designated shallow areas; flatwater family rowboats/canoes at council camps only with adult in boat and fitted PFD (no moving water/rivers).",
            wolvesBearsRule = "Safe Swim Defense pools/lakes; calm flatwater canoes/kayaks/rowboats under Safety Afloat (zero moving river currents).",
            webelosAolRule = "Safe Swim Defense & calm flatwater canoeing/kayaking/paddleboarding under Safety Afloat (zero whitewater/rapids).",
            scoutsBsaRule = "Full Safe Swim Defense & Safety Afloat flatwater paddling, sailing, motorboating, and gentle moving water; Class II–III whitewater rafting/paddling requires Swimmer test, helmets, and qualified guides/supervision.",
            citation = "Early 2027 Guide to Safe Scouting — Aquatics (SSD & Safety Afloat)"
        )
    )

    fun getAgeAppropriate2027ActivityRow(topicId: String): AgeAppropriate2027ActivityRowKt {
        return AGE_APPROPRIATE_2027_ACTIVITY_MATRIX.firstOrNull { it.id == topicId }
            ?: AGE_APPROPRIATE_2027_ACTIVITY_MATRIX.first()
    }

    fun formatAgeAppropriate2027ShareText(row: AgeAppropriate2027ActivityRowKt): String {
        return buildString {
            appendLine("2027 SCOUTING AMERICA AGE-APPROPRIATE RULING — ${row.shortTitle.uppercase()}")
            appendLine("• Lions & Tigers (K–1): ${row.lionsTigersRule}")
            appendLine("• Wolves & Bears (2–3): ${row.wolvesBearsRule}")
            appendLine("• Webelos & Arrow of Light (4–5): ${row.webelosAolRule}")
            appendLine("• Scouts BSA (11–17): ${row.scoutsBsaRule}")
            append("Citation: ${row.citation}")
        }.trim()
    }
}
