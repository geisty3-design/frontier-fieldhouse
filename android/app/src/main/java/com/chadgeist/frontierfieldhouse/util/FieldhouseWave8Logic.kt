package com.chadgeist.frontierfieldhouse.util

import com.chadgeist.frontierfieldhouse.data.FieldhouseSeedAndCodec
import com.chadgeist.frontierfieldhouse.model.*
import java.util.Locale

data class UnitRetentionRowKt(
    val unitId: String,
    val badgeLabel: String,
    val retentionMetricLabel: String,
    val plan: Wave8UnitRetentionPlanKt,
    val isProactiveRetentionReady: Boolean
)

data class PortfolioRetentionSummaryKt(
    val rows: List<UnitRetentionRowKt>,
    val pulseChecksCompletedCount: Int,
    val proactiveCadenceCount: Int,
    val totalFamiliesNeedingFollowUp: Int,
    val compactBadge: String
)

data class SiblingBridgeSummaryKt(
    val rows: List<PairedSiblingBridgePlanKt>,
    val totalDenChiefsPlaced: Int,
    val jointEventsScheduledCount: Int,
    val compactBadge: String
)

data class RtSpeakerDeskEvaluationKt(
    val speakersCount: Int,
    val totalAllocatedMinutes: Int,
    val hospitalityAndSetupReady: Boolean,
    val compactBadge: String
)

data class DistrictEventBudgetEvaluationKt(
    val projectedFeeRevenue: Double,
    val projectedNetBalance: Double,
    val patchDelta: Int,
    val isBudgetAndPatchesReady: Boolean,
    val compactBadge: String
)

data class Troop377BoothEvaluationKt(
    val checksPassedCount: Int,
    val isBoothClearedToOpen: Boolean,
    val compactBadge: String
)

data class Troop377HmsrSwimEvaluationKt(
    val totalCampersExpected: Int,
    val swimChecksRemainingGap: Int,
    val isPreCampSwimReady: Boolean,
    val compactBadge: String
)

data class Governance2027RulingKt(
    val id: String,
    val shortTitle: String,
    val categoryLabel: String,
    val verdictBadge: String,
    val rulingSummary: String,
    val citation: String,
    val leaderShareText: String
)

object FieldhouseWave8Logic {

    val INACTIVE_OUTREACH_CADENCE_OPTIONS: List<String> = listOf(
        "Unset",
        "Ad-Hoc",
        "3-Absence Check-In",
        "Proactive Den/Patrol Outreach"
    )

    val SIBLING_BRIDGE_SPECS: List<Pair<String, String>> = listOf(
        "paired-358" to "Pack 358B ↔ Troop 358B",
        "paired-585" to "Pack 585F ↔ Troop 585F",
        "partner-307" to "Pack 307F ↔ Partner Troop(s)",
        "partner-333" to "Pack 333F ↔ Partner Troop(s)"
    )

    val TROOP_377_BOOTH_LEADS: List<String> = listOf(
        "Jenna Savitsky",
        "Caryn",
        "Lauren Brensinger",
        "Ryan Parsons",
        "Chad Geist"
    )

    // =========================================================================
    // 1. UNIT RETENTION, FAMILY PULSE & INACTIVE-SCOUT RE-ENGAGEMENT PLAN
    //    (Strictly zero confidentialCoachingNote leakage & zero youth PII!)
    // =========================================================================

    fun evaluatePortfolioRetentionReadiness(state: FieldhouseState): PortfolioRetentionSummaryKt {
        val w8 = state.wave8Operations
        val rows = FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.map { spec ->
            val unit = state.units.firstOrNull { it.id == spec.unitId }
            val metrics = unit?.unitMetrics ?: OfficialUnitMetricsKt()
            val plan = w8.unitRetentionByUnit[spec.unitId]
                ?: Wave8UnitRetentionPlanKt(unitId = spec.unitId)
            val proactive = plan.familyPulseCheckCompleted &&
                (plan.inactiveOutreachCadence == "3-Absence Check-In" ||
                    plan.inactiveOutreachCadence == "Proactive Den/Patrol Outreach")

            UnitRetentionRowKt(
                unitId = spec.unitId,
                badgeLabel = spec.badgeLabel,
                retentionMetricLabel = metrics.cellOrDash(metrics.retention),
                plan = plan,
                isProactiveRetentionReady = proactive
            )
        }

        val pulseCount = rows.count { it.plan.familyPulseCheckCompleted }
        val proactiveCount = rows.count { it.isProactiveRetentionReady }
        val followUps = rows.sumOf { maxOf(0, it.plan.familiesNeedingFollowUpCount) }

        return PortfolioRetentionSummaryKt(
            rows = rows,
            pulseChecksCompletedCount = pulseCount,
            proactiveCadenceCount = proactiveCount,
            totalFamiliesNeedingFollowUp = followUps,
            compactBadge = "Pulse Checks $pulseCount/6 • Follow-Ups $followUps"
        )
    }

    fun buildUnitRetentionCoachingBrief(
        state: FieldhouseState,
        unitId: String? = null
    ): String {
        val profile = state.profileOverride
        val summary = evaluatePortfolioRetentionReadiness(state)
        val targets = if (unitId != null) {
            summary.rows.filter { it.unitId == unitId }
        } else {
            summary.rows
        }

        return buildString {
            if (unitId != null && targets.isNotEmpty()) {
                appendLine("UNIT RETENTION & FAMILY ENGAGEMENT CHECK-IN — ${targets.first().badgeLabel.uppercase()}")
            } else {
                appendLine("FRONTIER 6-UNIT RETENTION & FAMILY ENGAGEMENT BRIEF")
            }
            appendLine("Prepared by: ${profile.name}, Unit Commissioner (${profile.district}, ${profile.council})")
            appendLine()
            for (r in targets) {
                val pulse = if (r.plan.familyPulseCheckCompleted) "Completed ✓" else "Recommended"
                appendLine("• ${r.badgeLabel}: my.scouting Retention ${r.retentionMetricLabel} | Family Pulse $pulse | Outreach: ${r.plan.inactiveOutreachCadence} | Aggregate Follow-Ups: ${r.plan.familiesNeedingFollowUpCount}")
                if (r.plan.retentionLeadAdult.isNotBlank() || r.plan.programHighlightHookNote.isNotBlank()) {
                    appendLine("  Retention Lead: ${r.plan.retentionLeadAdult.ifBlank { "TBD" }} • Upcoming Program Invite Hook: ${r.plan.programHighlightHookNote.ifBlank { "Invite to next campout / pack event" }}")
                }
            }
            appendLine()
            append("Collaborative Tip: A friendly personal invite to an upcoming campout, derby, or campfire before a Scout misses three meetings in a row is the strongest retention habit in Scouting.")
        }
    }

    // =========================================================================
    // 2. PAIRED 358 & 585 DEN CHIEF, GEAR-SHARE & JOINT CALENDAR BRIDGE
    // =========================================================================

    fun evaluateSiblingUnitBridges(state: FieldhouseState): SiblingBridgeSummaryKt {
        val w8 = state.wave8Operations
        val rows = SIBLING_BRIDGE_SPECS.map { (k, lbl) ->
            w8.siblingBridgesByKey[k] ?: PairedSiblingBridgePlanKt(pairKey = k, label = lbl)
        }
        val denChiefs = rows.sumOf { maxOf(0, it.denChiefsPlacedCount) }
        val jointDates = rows.count { it.jointEventOrCrossoverDate.isNotBlank() }

        return SiblingBridgeSummaryKt(
            rows = rows,
            totalDenChiefsPlaced = denChiefs,
            jointEventsScheduledCount = jointDates,
            compactBadge = "$denChiefs Den Chief(s) • $jointDates/4 Joint Dates"
        )
    }

    fun buildSiblingUnitBridgeBriefText(state: FieldhouseState): String {
        val profile = state.profileOverride
        val summary = evaluateSiblingUnitBridges(state)
        return buildString {
            appendLine("FRONTIER PACK-TO-TROOP DEN CHIEF & SIBLING UNIT COLLABORATION BRIEF")
            appendLine("Unit Commissioner: ${profile.name} (${profile.district}, ${profile.council})")
            appendLine("Active Den Chiefs Placed: ${summary.totalDenChiefsPlaced} • Joint Pack/Troop Dates Set: ${summary.jointEventsScheduledCount}/4")
            appendLine()
            for (r in summary.rows) {
                val gear = if (r.gearAndTrailerSharingAgreed) "Gear-Share ✓" else "Gear-Share TBD"
                val comm = if (r.jointCommitteeCheckInHeld) "Joint Key-3 ✓" else "Key-3 Sync Pending"
                appendLine("• ${r.label}: ${r.denChiefsPlacedCount} Den Chief(s) | Joint Date: ${r.jointEventOrCrossoverDate.ifBlank { "TBD" }} | $gear | $comm | Liaison: ${r.troopLiaisonAdult.ifBlank { "TBD" }}")
            }
        }.trimEnd()
    }

    // =========================================================================
    // 3. OLEY ROUNDTABLE GUEST SPEAKER, COUNCIL REP & HOSPITALITY ROSTER
    //    (Strictly excludes commissionerPrivateNotes!)
    // =========================================================================

    fun evaluateRtSpeakerAndHospitality(state: FieldhouseState): RtSpeakerDeskEvaluationKt {
        val w8 = state.wave8Operations
        val count = w8.rtGuestSpeakers.size
        val mins = w8.rtGuestSpeakers.sumOf { maxOf(0, it.allocatedMinutes) }
        val ready = w8.rtChurchKeySetupLeadAdult.isNotBlank() && w8.rtCoffeeHospitalityReady
        return RtSpeakerDeskEvaluationKt(
            speakersCount = count,
            totalAllocatedMinutes = mins,
            hospitalityAndSetupReady = ready,
            compactBadge = "$count Speaker(s) (${mins}m) • ${if (ready) "Hall Ready ✓" else "Setup Pending"}"
        )
    }

    fun buildRtSpeakerDeskText(state: FieldhouseState): String {
        val profile = state.profileOverride
        val w8 = state.wave8Operations
        val ev = evaluateRtSpeakerAndHospitality(state)
        val venue = state.roundtable.location.ifBlank { FieldhouseSeedAndCodec.DEFAULT_FRONTIER_RT_VENUE }
        return buildString {
            appendLine("FRONTIER DISTRICT ROUNDTABLE — GUEST SPEAKER & HOSPITALITY DESK")
            appendLine("Date: ${state.roundtable.nextMeetingDate.ifBlank { "2nd Wednesday" }} • 7:00 PM Roundtable ($venue)")
            appendLine("Roundtable Team: Andy Rimby (DC/RTC) • Abby Wertman (Frontier DE) • ${profile.name}")
            appendLine("Hall Unlock & Setup Lead: ${w8.rtChurchKeySetupLeadAdult.ifBlank { "TBD" }} | Coffee & Refreshments: ${if (w8.rtCoffeeHospitalityReady) "Ready ✓" else "Pending"}")
            appendLine("Guest Segments: ${ev.speakersCount} (${ev.totalAllocatedMinutes} min total)")
            appendLine()
            if (w8.rtGuestSpeakers.isEmpty()) {
                append("• No guest speakers scheduled yet.")
            } else {
                w8.rtGuestSpeakers.forEachIndexed { idx, s ->
                    val slides = if (s.materialsReceived) "Handout/Slides ✓" else "Materials Pending"
                    val line = "• [${s.monthOrDateLabel.ifBlank { "Session" }}] ${s.speakerAdultName.ifBlank { "Guest" }} (${s.roleOrCommittee.ifBlank { "District/Council" }}) — \"${s.segmentTopic.ifBlank { "Program Update" }}\" (${s.allocatedMinutes}m, $slides)"
                    if (idx == w8.rtGuestSpeakers.lastIndex) append(line) else appendLine(line)
                }
            }
        }
    }

    // =========================================================================
    // 4. DISTRICT EVENT BUDGET, FEE BREAK-EVEN & PATCH INVENTORY TRACKER
    // =========================================================================

    fun evaluateDistrictEventBudgetAndPatches(state: FieldhouseState): DistrictEventBudgetEvaluationKt {
        val b = state.wave8Operations.districtEventBudgetAndPatches
        val rev = Math.round(b.estimatedParticipantsCount * b.perParticipantFeeDollars * 100.0) / 100.0
        val net = Math.round((rev - b.estimatedSiteAndSupplyCostDollars) * 100.0) / 100.0
        val delta = b.patchesOnHandCount - b.estimatedParticipantsCount
        val ready = b.eventTitle.isNotBlank() &&
            b.budgetSubmittedToDe &&
            b.ribbonsAndAwardsReady &&
            net >= 0.0 &&
            b.patchesOrderedCount >= b.estimatedParticipantsCount

        val badge = if (b.eventTitle.isBlank()) {
            "No Event Budget Set"
        } else {
            String.format(Locale.US, "Patches %d/%d • Net $%.0f", b.patchesOnHandCount, b.patchesOrderedCount, net)
        }

        return DistrictEventBudgetEvaluationKt(
            projectedFeeRevenue = rev,
            projectedNetBalance = net,
            patchDelta = delta,
            isBudgetAndPatchesReady = ready,
            compactBadge = badge
        )
    }

    fun buildDistrictEventBudgetText(state: FieldhouseState): String {
        val b = state.wave8Operations.districtEventBudgetAndPatches
        val ev = evaluateDistrictEventBudgetAndPatches(state)
        return buildString {
            appendLine("FRONTIER DISTRICT EVENT BUDGET & PATCH INVENTORY — ${b.eventTitle.ifBlank { "FRONTIER EVENT" }.uppercase()}")
            appendLine("Council Budget / Account Note: ${b.councilAccountCodeOrNote.ifBlank { "Submit to Frontier DE Abby Wertman" }}")
            appendLine("DE Budget Approval Status: ${if (b.budgetSubmittedToDe) "Submitted to DE ✓" else "Drafting"}")
            appendLine(String.format(Locale.US, "• Estimated Attendance (Aggregate Count): %d × $%.2f = $%.2f Revenue", b.estimatedParticipantsCount, b.perParticipantFeeDollars, ev.projectedFeeRevenue))
            appendLine(String.format(Locale.US, "• Estimated Site, Program & Patch Cost: $%.2f → Net Balance: $%.2f", b.estimatedSiteAndSupplyCostDollars, ev.projectedNetBalance))
            val deltaStr = if (ev.patchDelta >= 0) "+${ev.patchDelta} buffer" else "${ev.patchDelta} shortfall"
            appendLine("• Event Patches: ${b.patchesOrderedCount} Ordered • ${b.patchesOnHandCount} On Hand ($deltaStr)")
            append("• Patrol Ribbons & Certificates Ready: ${if (b.ribbonsAndAwardsReady) "Ready ✓" else "Pending"}")
        }
    }

    // =========================================================================
    // 5. TROOP 377F STOREFRONT / BOOTH SAFETY & DUAL-ADULT CASH CUSTODY
    // =========================================================================

    fun evaluateTroop377BoothChecklist(state: FieldhouseState): Troop377BoothEvaluationKt {
        val b = state.wave8Operations.troop377BoothChecklist
        val passed = (if (b.twoDeepAdultCashCustodiansConfirmed) 1 else 0) +
            (if (b.councilMoneyEarningPermitOnHand) 1 else 0) +
            (if (b.digitalQrPaymentTested) 1 else 0) +
            (if (b.youthCourtesyAndSafetyBriefed) 1 else 0)
        val cleared = b.venueLocationLabel.isNotBlank() &&
            b.twoDeepAdultCashCustodiansConfirmed &&
            b.councilMoneyEarningPermitOnHand &&
            b.youthCourtesyAndSafetyBriefed

        return Troop377BoothEvaluationKt(
            checksPassedCount = passed,
            isBoothClearedToOpen = cleared,
            compactBadge = if (cleared) "Booth Cleared ✓" else "$passed/4 Booth Checks"
        )
    }

    fun buildTroop377BoothChecklistText(state: FieldhouseState): String {
        val b = state.wave8Operations.troop377BoothChecklist
        return buildString {
            appendLine("TROOP 377F STOREFRONT & FUNDRAISER BOOTH OPERATIONS CHECKLIST")
            appendLine("Venue / Table Location: ${b.venueLocationLabel.ifBlank { "Location TBD" }} • Shift Lead: ${b.boothShiftLeadAdult}")
            appendLine(String.format(Locale.US, "Starting Cash Box Change Bank: $%.2f", b.changeBankStartingDollars))
            appendLine("• Two-Deep Adult Leadership & Dual Cash Custodians: ${if (b.twoDeepAdultCashCustodiansConfirmed) "Confirmed ✓" else "REQUIRED"}")
            appendLine("• Council Unit Money-Earning Application / Venue Approval On Hand: ${if (b.councilMoneyEarningPermitOnHand) "Confirmed ✓" else "Pending"}")
            appendLine("• Digital QR / Card Reader Tested: ${if (b.digitalQrPaymentTested) "Tested ✓" else "Cash Only / Untested"}")
            append("• Youth Parking-Lot Safety & Customer Courtesy Briefed: ${if (b.youthCourtesyAndSafetyBriefed) "Briefed ✓" else "Pending"}")
        }
    }

    // =========================================================================
    // 6. TROOP 377F HMSR PRE-CAMP SWIM CHECK & DINING HALL READINESS
    // =========================================================================

    fun evaluateTroop377HmsrSwimAndDietary(state: FieldhouseState): Troop377HmsrSwimEvaluationKt {
        val s = state.wave8Operations.troop377HmsrSwimAndDietary
        val expected = maxOf(0, state.hmsrCamp.youthAttendingCount) +
            maxOf(0, state.hmsrCamp.adultsAttendingCount)
        val gap = maxOf(0, expected - s.preCampSwimChecksCompletedCount)
        val ready = expected > 0 && gap == 0 && s.tradingPostAndFeeGuidanceShared
        val badge = if (expected == 0) {
            "Swim ${s.preCampSwimChecksCompletedCount} Checked"
        } else {
            "Swim ${s.preCampSwimChecksCompletedCount}/$expected"
        }
        return Troop377HmsrSwimEvaluationKt(
            totalCampersExpected = expected,
            swimChecksRemainingGap = gap,
            isPreCampSwimReady = ready,
            compactBadge = badge
        )
    }

    fun buildTroop377HmsrSwimBriefText(state: FieldhouseState): String {
        val s = state.wave8Operations.troop377HmsrSwimAndDietary
        val ev = evaluateTroop377HmsrSwimAndDietary(state)
        return buildString {
            appendLine("TROOP 377F HMSR PRE-CAMP SWIM CLASSIFICATION & DINING HALL PREP")
            appendLine("Swim Check Coordinator: ${s.swimCheckCoordinatorAdult.ifBlank { "Troop 377F ASM Team" }} • Pre-Camp Pool Date: ${s.preCampSwimTestDate.ifBlank { "Date TBD" }}")
            appendLine("• Pre-Camp Swim Classifications Completed (Aggregate Count): ${s.preCampSwimChecksCompletedCount}/${ev.totalCampersExpected} (${ev.swimChecksRemainingGap} remaining for Sunday HMSR pool check)")
            appendLine("• HMSR Dining Hall Special-Dietary Forms Submitted (Aggregate Count Only — Zero PII): ${s.diningHallDietaryFormsSubmittedCount}")
            appendLine("• Council Campership Applications Submitted Ahead of Deadline: ${if (s.campershipApplicationsSubmitted) "Submitted ✓" else "N/A or Pending"}")
            append("• Trading Post, Handicraft Fee & Packing Guidance Shared with Families: ${if (s.tradingPostAndFeeGuidanceShared) "Shared ✓" else "Pending"}")
        }
    }

    // =========================================================================
    // 7. 2027 YOUTH LEADERSHIP, BOARDS OF REVIEW, CUB DO-YOUR-BEST & OA REFEREE
    // =========================================================================

    val GOVERNANCE_2027_RULINGS: List<Governance2027RulingKt> = listOf(
        Governance2027RulingKt(
            id = "scout-led-plc-and-adult-role",
            shortTitle = "Patrol Method & PLC Authority",
            categoryLabel = "Youth-Led Troop Operations",
            verdictBadge = "YOUTH PLAN & LEAD • ZERO HAZING",
            rulingSummary = "In Scouts BSA, the Patrol Leaders Council (PLC) plans and runs meetings and campouts with adult leaders coaching safety and policy boundaries. Initiations, hazing, secret troop rituals, or youth-imposed physical punishments (push-ups, laps) are strictly prohibited under Youth Protection / SAFEguarding.",
            citation = "Guide to Safe Scouting — Youth Leadership & Anti-Hazing Policy",
            leaderShareText = "Patrol Method & SAFEguarding Rule: The youth PLC plans and leads troop activities with adult safety coaching; hazing, initiations, and physical discipline are strictly prohibited."
        ),
        Governance2027RulingKt(
            id = "boards-of-review-and-appeals-gta-8",
            shortTitle = "Rank Boards of Review (GTA 8.0)",
            categoryLabel = "Scouts BSA Advancement Governance",
            verdictBadge = "3–6 COMMITTEE ADULTS 21+ • NOT A RETEST",
            rulingSummary = "Troop rank Boards of Review consist of 3 to 6 registered committee members age 21+. Scoutmasters, Assistant Scoutmasters, and the Scout's parents/guardians may never sit on the board. A Board of Review is a supportive conversation—never a retest of signed-off skills—and a Scout cannot be turned away solely over missing uniform items.",
            citation = "Guide to Advancement — Section 8.0.0.1 to 8.0.1.5",
            leaderShareText = "GTA 8.0 Board of Review Rule: 3–6 committee members (21+); no SM/ASMs or parents on the board; never retest signed-off skills or block a BOR over uniform pieces."
        ),
        Governance2027RulingKt(
            id = "cub-scout-advancement-do-your-best",
            shortTitle = "Cub Scout \"Do Your Best\" (GTA 4.1)",
            categoryLabel = "Cub Scout Pack Advancement",
            verdictBadge = "DO YOUR BEST • IMMEDIATE RECOGNITION",
            rulingSummary = "In Cub Scouting, \"Do Your Best\" is the sole performance standard as judged by the Den Leader or parent/adult partner. Packs must never add extra skill tests or withhold belt loops/pins until end-of-year banquets—present adventure loops promptly at den or pack meetings to keep youth momentum high.",
            citation = "Guide to Advancement — Section 4.1.0.4 (\"Do Your Best\")",
            leaderShareText = "GTA 4.1 Cub Advancement Rule: \"Do Your Best\" is the official standard—no extra retesting, and award adventure loops promptly rather than holding recognition until spring."
        ),
        Governance2027RulingKt(
            id = "uniform-insignia-and-ceremonies",
            shortTitle = "Uniforms, Flags & Indoor Flames",
            categoryLabel = "Ceremonies & Guide to Insignia",
            verdictBadge = "CHECK HOST FIRE CODE FOR CANDLES",
            rulingSummary = "Courts of Honor and Blue & Gold ceremonies follow the Guide to Awards and Insignia and U.S. Flag Code (U.S. flag always on its own right / audience left). Indoor candle or ceremonial flame lighting requires explicit Chartered Organization / venue fire-marshal permission—keep LED candles ready for church fellowship halls.",
            citation = "Guide to Awards and Insignia & Guide to Safe Scouting (Indoor Ceremonies)",
            leaderShareText = "Ceremony & Venue Safety Rule: Place the U.S. flag on its own right (audience left), and use battery/LED ceremonial candles indoors unless the host venue explicitly permits open flames."
        ),
        Governance2027RulingKt(
            id = "order-of-the-arrow-unit-elections",
            shortTitle = "OA Unit Elections & Quorum",
            categoryLabel = "Order of the Arrow & Camping Nights",
            verdictBadge = "50% YOUTH QUORUM + FIRST CLASS + 15 NIGHTS",
            rulingSummary = "Annual OA unit elections must be conducted by a trained Lodge/Chapter election team with at least 50% of active registered youth under 21 present. Eligible youth candidates hold First Class rank (or equivalent) and at least 15 nights of Scouting camping within the prior 2 years (including one 5-night long-term resident camp).",
            citation = "Order of the Arrow Guide for Officers and Advisers",
            leaderShareText = "OA Election Rule: At least 50% of active registered youth must be present for an official election; candidates need First Class rank and 15 camping nights in 2 years (including one long-term camp)."
        )
    )

    fun getGovernance2027Ruling(topicId: String): Governance2027RulingKt {
        return GOVERNANCE_2027_RULINGS.firstOrNull { it.id == topicId }
            ?: GOVERNANCE_2027_RULINGS.first()
    }
}
