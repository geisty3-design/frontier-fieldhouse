package com.chadgeist.frontierfieldhouse.util

import com.chadgeist.frontierfieldhouse.data.FieldhouseSeedAndCodec
import com.chadgeist.frontierfieldhouse.model.*

data class UnitRecruitmentReadinessRowKt(
    val unitId: String,
    val badgeLabel: String,
    val program: String,
    val sizeMetricLabel: String,
    val growthMetricLabel: String,
    val plan: Wave6UnitRecruitmentAndOutdoorPlanKt,
    val isDigitalFrontDoorReady: Boolean
)

data class PortfolioRecruitmentSummaryKt(
    val rows: List<UnitRecruitmentReadinessRowKt>,
    val beAScoutVerifiedCount: Int,
    val joinNightsScheduledCount: Int,
    val digitalFrontDoorReadyCount: Int,
    val totalTargetNewYouthGoal: Int,
    val compactBadge: String
)

data class UnitOutdoorCalendarRowKt(
    val unitId: String,
    val badgeLabel: String,
    val program: String,
    val outdoorMetricLabel: String,
    val plan: Wave6UnitRecruitmentAndOutdoorPlanKt
)

data class PortfolioOutdoorCalendarSummaryKt(
    val rows: List<UnitOutdoorCalendarRowKt>,
    val summerCampBookedCount: Int,
    val calendarsSharedCount: Int,
    val monthlyOrYearRoundCount: Int,
    val compactBadge: String
)

data class RtBreakoutReadinessKt(
    val blocksDraftedCount: Int,
    val isFacilitatorReady: Boolean,
    val compactBadge: String
)

data class DistrictEventContingencyEvalKt(
    val isSiteCleared: Boolean,
    val weatherPosture: String,
    val compactBadge: String
)

data class Troop377HospitalityEvalKt(
    val isEventReady: Boolean,
    val compactBadge: String
)

data class Troop377OnboardingEvaluationKt(
    val incomingCount: Int,
    val handbookGap: Int,
    val shakeoutGap: Int,
    val parentOrientationHeld: Boolean,
    val isFullyOnboarded: Boolean,
    val compactBadge: String
)

data class FiscalSafeguarding2027RulingKt(
    val id: String,
    val shortTitle: String,
    val categoryLabel: String,
    val verdictBadge: String,
    val rulingSummary: String,
    val citation: String,
    val leaderShareText: String
)

object FieldhouseWave6Logic {

    val OUTDOOR_RHYTHM_OPTIONS: List<String> = listOf(
        "Unset",
        "Building",
        "Monthly Active",
        "Year-Round"
    )

    val EVENT_WEATHER_POSTURES: List<String> = listOf(
        "Green — Full Outdoor",
        "Amber — Modified / Warming Holds",
        "Red — Indoor Backup / Postpone"
    )

    val TROOP_377_HOSPITALITY_LEADS: List<String> = listOf(
        "Jenna Savitsky",
        "Caryn",
        "Lauren Brensinger",
        "Ryan Parsons",
        "Chad Geist"
    )

    // =========================================================================
    // 1. JOIN-SCOUTING NIGHT & BEASCOUT DIGITAL FRONT-DOOR READINESS
    //    (Strictly zero confidentialCoachingNote leakage!)
    // =========================================================================

    fun evaluatePortfolioRecruitmentReadiness(state: FieldhouseState): PortfolioRecruitmentSummaryKt {
        val w6 = state.wave6Operations
        val rows = FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.map { spec ->
            val unit = state.units.firstOrNull { it.id == spec.unitId }
            val metrics = unit?.unitMetrics ?: OfficialUnitMetricsKt()
            val plan = w6.unitRecruitmentAndOutdoorByUnit[spec.unitId]
                ?: Wave6UnitRecruitmentAndOutdoorPlanKt(unitId = spec.unitId)
            val ready = plan.beAScoutPinVerified && plan.onlineAppsReviewedCurrent

            UnitRecruitmentReadinessRowKt(
                unitId = spec.unitId,
                badgeLabel = spec.badgeLabel,
                program = spec.program,
                sizeMetricLabel = metrics.cellOrDash(metrics.size),
                growthMetricLabel = metrics.cellOrDash(metrics.growth),
                plan = plan,
                isDigitalFrontDoorReady = ready
            )
        }

        val beAScoutCount = rows.count { it.plan.beAScoutPinVerified }
        val joinNightCount = rows.count { it.plan.joinNightDate.isNotBlank() }
        val readyCount = rows.count { it.isDigitalFrontDoorReady }
        val totalGoal = rows.sumOf { maxOf(0, it.plan.targetNewYouthGoal) }

        return PortfolioRecruitmentSummaryKt(
            rows = rows,
            beAScoutVerifiedCount = beAScoutCount,
            joinNightsScheduledCount = joinNightCount,
            digitalFrontDoorReadyCount = readyCount,
            totalTargetNewYouthGoal = totalGoal,
            compactBadge = "BeAScout $beAScoutCount/6 • Join Nights $joinNightCount/6"
        )
    }

    fun buildUnitRecruitmentCoachingBrief(
        state: FieldhouseState,
        unitId: String? = null
    ): String {
        val profile = state.profileOverride
        val summary = evaluatePortfolioRecruitmentReadiness(state)
        val targets = if (unitId != null) {
            summary.rows.filter { it.unitId == unitId }
        } else {
            summary.rows
        }

        return buildString {
            if (unitId != null && targets.isNotEmpty()) {
                appendLine("JOIN-SCOUTING & BEASCOUT DIGITAL FRONT-DOOR CHECK-IN — ${targets.first().badgeLabel.uppercase()}")
            } else {
                appendLine("FRONTIER 6-UNIT RECRUITMENT & BEASCOUT PIN READINESS BRIEF")
            }
            appendLine("Prepared by: ${profile.name}, Unit Commissioner (${profile.district}, ${profile.council})")
            appendLine()

            for (r in targets) {
                val pinStatus = if (r.plan.beAScoutPinVerified) "Verified ✓" else "Needs Review"
                val appStatus = if (r.plan.onlineAppsReviewedCurrent) "Current ✓" else "Check my.scouting"
                appendLine("• ${r.badgeLabel}: Size ${r.sizeMetricLabel} | Growth ${r.growthMetricLabel} | BeAScout Pin $pinStatus | Online Apps $appStatus")
                if (r.plan.joinNightDate.isNotBlank() || r.plan.targetNewYouthGoal > 0) {
                    appendLine("  Join Event: ${r.plan.joinNightDate.ifBlank { "Date TBD" }} • Welcome Goal: +${r.plan.targetNewYouthGoal} New Scouts")
                }
                if (r.plan.newFamilyWelcomeChairNote.isNotBlank()) {
                    appendLine("  New-Family Welcome Lead: ${r.plan.newFamilyWelcomeChairNote}")
                }
            }
            appendLine()
            append("Collaborative Tip: Verifying meeting time, contact email, and online application settings on BeAScout.scouting.org ensures inquiring Frontier families get a warm same-week welcome.")
        }
    }

    // =========================================================================
    // 2. 12-MONTH UNIT OUTDOOR & SUPER-ACTIVITY CALENDAR READINESS
    // =========================================================================

    fun evaluatePortfolioOutdoorCalendarReadiness(
        state: FieldhouseState
    ): PortfolioOutdoorCalendarSummaryKt {
        val w6 = state.wave6Operations
        val rows = FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.map { spec ->
            val unit = state.units.firstOrNull { it.id == spec.unitId }
            val metrics = unit?.unitMetrics ?: OfficialUnitMetricsKt()
            val plan = w6.unitRecruitmentAndOutdoorByUnit[spec.unitId]
                ?: Wave6UnitRecruitmentAndOutdoorPlanKt(unitId = spec.unitId)

            UnitOutdoorCalendarRowKt(
                unitId = spec.unitId,
                badgeLabel = spec.badgeLabel,
                program = spec.program,
                outdoorMetricLabel = metrics.cellOrDash(metrics.outdoorSuperActivity),
                plan = plan
            )
        }

        val booked = rows.count { it.plan.summerOrDayCampBooked }
        val shared = rows.count { it.plan.annualCalendarShared }
        val monthlyOrYearRound = rows.count {
            it.plan.outdoorRhythmStatus == "Monthly Active" || it.plan.outdoorRhythmStatus == "Year-Round"
        }

        return PortfolioOutdoorCalendarSummaryKt(
            rows = rows,
            summerCampBookedCount = booked,
            calendarsSharedCount = shared,
            monthlyOrYearRoundCount = monthlyOrYearRound,
            compactBadge = "Camp Booked $booked/6 • Calendars $shared/6"
        )
    }

    fun buildPortfolioOutdoorProgramBriefText(state: FieldhouseState): String {
        val profile = state.profileOverride
        val summary = evaluatePortfolioOutdoorCalendarReadiness(state)
        return buildString {
            appendLine("FRONTIER 6-UNIT ANNUAL OUTDOOR & SUMMER CAMP READINESS BRIEF")
            appendLine("Unit Commissioner: ${profile.name} (${profile.district}, ${profile.council})")
            appendLine("Summary: ${summary.summerCampBookedCount}/6 Summer/Day Camps Booked • ${summary.calendarsSharedCount}/6 Family Calendars Shared • ${summary.monthlyOrYearRoundCount}/6 Monthly/Year-Round Outdoor Rhythm")
            appendLine()
            for (r in summary.rows) {
                val campLabel = if (r.plan.summerOrDayCampBooked) "Booked ✓" else "Planning"
                val calLabel = if (r.plan.annualCalendarShared) "Shared ✓" else "Draft"
                val destSuffix = if (r.plan.superActivityDestinationNote.isNotBlank()) {
                    " (${r.plan.superActivityDestinationNote})"
                } else ""
                appendLine("• ${r.badgeLabel}: my.scouting Outdoor/Super-Activity ${r.outdoorMetricLabel} | Rhythm: ${r.plan.outdoorRhythmStatus} | Camp: $campLabel | 12-Mo Calendar: $calLabel$destSuffix")
            }
        }.trimEnd()
    }

    // =========================================================================
    // 3. OLEY ROUNDTABLE BREAKOUT FACILITATOR RUN-OF-SHOW & DEMO PREP KIT
    //    (Strictly excludes commissionerPrivateNotes!)
    // =========================================================================

    fun evaluateRtBreakoutReadiness(state: FieldhouseState): RtBreakoutReadinessKt {
        val ros = state.wave6Operations.rtBreakoutRunOfShow
        val drafted = (if (ros.openingHook3Min.isNotBlank()) 1 else 0) +
            (if (ros.coreDemo12Min.isNotBlank()) 1 else 0) +
            (if (ros.unitTakeaway5Min.isNotBlank()) 1 else 0)
        val ready = drafted == 3 && ros.avAndHandoutsReady
        return RtBreakoutReadinessKt(
            blocksDraftedCount = drafted,
            isFacilitatorReady = ready,
            compactBadge = if (ready) "20-Min Run-of-Show Ready ✓" else "$drafted/3 Blocks Drafted"
        )
    }

    fun buildRtBreakoutFacilitatorRunSheetText(state: FieldhouseState): String {
        val profile = state.profileOverride
        val rt = state.roundtable
        val ros = state.wave6Operations.rtBreakoutRunOfShow
        val venue = rt.location.ifBlank { FieldhouseSeedAndCodec.DEFAULT_FRONTIER_RT_VENUE }
        return buildString {
            appendLine("FRONTIER DISTRICT ROUNDTABLE — 20-MINUTE BREAKOUT FACILITATOR RUN-SHEET")
            appendLine("Session Date: ${rt.nextMeetingDate.ifBlank { "2nd Wednesday" }} • 7:00 PM Roundtable ($venue)")
            appendLine("Breakout Topic: ${rt.workshopBreakoutTopic.ifBlank { "Monthly Unit Program Breakout" }} (${rt.workshopAudience.ifBlank { "All Frontier Leaders" }})")
            appendLine("Roundtable Team: Andy Rimby (DC/RTC) • Abby Wertman (Frontier DE) • ${profile.name}")
            appendLine("Facilitators: Cub Leaders — ${ros.cubFacilitatorAdult.ifBlank { "TBD" }} | Scouts BSA — ${ros.troopFacilitatorAdult.ifBlank { "TBD" }}")
            appendLine("AV / Printed Copies Status: ${if (ros.avAndHandoutsReady) "Verified Ready ✓" else "In Prep"}")
            appendLine()
            appendLine("1. OPENING HOOK & QUESTION (3 MIN):\n${ros.openingHook3Min.ifBlank { "Invite leaders to share one win from this month." }}")
            appendLine()
            appendLine("2. HANDS-ON DEMO / TABLE DISCUSSION (12 MIN):\n${ros.coreDemo12Min.ifBlank { "Walk through practical unit-level template and peer examples." }}")
            appendLine()
            append("3. MONDAY-NIGHT UNIT TAKEAWAY (5 MIN):\n${ros.unitTakeaway5Min.ifBlank { "Give every unit 1 concrete action they can use at their next committee or PLC meeting." }}")
        }
    }

    // =========================================================================
    // 4. DISTRICT EVENT SITE, EMS & WEATHER CONTINGENCY PLAN
    // =========================================================================

    fun evaluateDistrictEventContingency(state: FieldhouseState): DistrictEventContingencyEvalKt {
        val ec = state.wave6Operations.districtEventContingency
        val cleared = ec.hostPermitConfirmed &&
            ec.firstAidAndWarmingStocked &&
            ec.nearestUrgentCareNote.isNotBlank()
        val colorHead = ec.weatherPosture.substringBefore("—").trim()
        return DistrictEventContingencyEvalKt(
            isSiteCleared = cleared,
            weatherPosture = ec.weatherPosture,
            compactBadge = if (cleared) "$colorHead • Site Cleared ✓" else "$colorHead • Verify Permit/EMS"
        )
    }

    fun buildDistrictEventContingencyBriefText(state: FieldhouseState): String {
        val ec = state.wave6Operations.districtEventContingency
        val activeEvent = state.districtActivities
            .firstOrNull { !state.frontierOnlyFilter || it.isFrontier }
            ?.title
            ?.ifBlank { null }
            ?: "Frontier District Event"

        return buildString {
            appendLine("FRONTIER DISTRICT EVENT SITE, EMS & WEATHER CONTINGENCY PLAN — ${activeEvent.uppercase()}")
            appendLine("Weather & Operating Posture: ${ec.weatherPosture}")
            appendLine("Host Permit / Reservation: ${if (ec.hostPermitConfirmed) "Confirmed ✓" else "Pending"} | First-Aid & Warming Station: ${if (ec.firstAidAndWarmingStocked) "Stocked ✓" else "Pending"}")
            appendLine("Facility / Campmaster Contact: ${ec.campmasterOrFacilityContact.ifBlank { "Verify on arrival" }}")
            appendLine("Nearest Urgent Care / EMS Routing: ${ec.nearestUrgentCareNote.ifBlank { "Verify local EMS / hospital route" }}")
            appendLine("Parking & Trailer Staging: ${ec.parkingAndTrailerNote.ifBlank { "Standard unit trailer & carpool lot" }}")
            appendLine()
            append("GTSS Weather Reminder: Any thunder or lightning triggers an immediate 30-minute shelter hold; e-scooters and e-bikes remain prohibited on event grounds.")
        }
    }

    // =========================================================================
    // 5. TROOP 377F SPECIAL EVENT & COURT OF HONOR HOSPITALITY PLANNER
    // =========================================================================

    fun evaluateTroop377SpecialEventHospitality(state: FieldhouseState): Troop377HospitalityEvalKt {
        val th = state.wave6Operations.troop377Hospitality
        val ready = th.eventTitle.isNotBlank() && th.ceremonyScriptReady && th.hallSetupVerified
        val badge = when {
            th.eventTitle.isBlank() -> "No Special Event Set"
            ready -> "${th.expectedGuestsCount} Guests • Ready ✓"
            else -> "${th.expectedGuestsCount} Guests • In Prep"
        }
        return Troop377HospitalityEvalKt(
            isEventReady = ready,
            compactBadge = badge
        )
    }

    fun buildTroop377SpecialEventPlanText(state: FieldhouseState): String {
        val th = state.wave6Operations.troop377Hospitality
        return buildString {
            appendLine("TROOP 377F SPECIAL EVENTS & HOSPITALITY PLAN — ${th.eventTitle.ifBlank { "UPCOMING TROOP EVENT" }.uppercase()}")
            appendLine("Date: ${th.eventDate.ifBlank { "Date TBD" }} • Hospitality & Events Lead: ${th.hospitalityLead}")
            appendLine("Expected Attendance (Aggregate Headcount): ${th.expectedGuestsCount} Guests")
            appendLine("Program / Ceremony Script: ${if (th.ceremonyScriptReady) "Ready ✓" else "Drafting"} | Hall & Table Setup: ${if (th.hallSetupVerified) "Verified ✓" else "Pending"}")
            if (th.venueSetupNote.isNotBlank()) {
                appendLine("Venue, Refreshments & Setup Notes: ${th.venueSetupNote}")
            }
            appendLine()
            append("Troop 377F Special Events Committee: Chad Geist, Jenna Savitsky, Caryn, Lauren Brensinger, Ryan Parsons")
        }
    }

    // =========================================================================
    // 6. TROOP 377F NEW-SCOUT & CROSSOVER FAMILY ONBOARDING TRACKER
    // =========================================================================

    fun evaluateTroop377NewScoutOnboarding(state: FieldhouseState): Troop377OnboardingEvaluationKt {
        val nso = state.wave6Operations.troop377NewScoutOnboarding
        val incoming = maxOf(0, nso.incomingFirstYearCount)
        val handbookGap = maxOf(0, incoming - nso.patrolAndHandbookAssignedCount)
        val shakeoutGap = maxOf(0, incoming - nso.shakeoutCampoutCompletedCount)
        val full = incoming > 0 && nso.parentOrientationHeld && handbookGap == 0 && shakeoutGap == 0
        val badge = when {
            incoming == 0 -> "0 First-Year Scouts Set"
            full -> "$incoming First-Yr Onboarded ✓"
            else -> "$incoming First-Yr • $handbookGap Patrol/Book Due"
        }
        return Troop377OnboardingEvaluationKt(
            incomingCount = incoming,
            handbookGap = handbookGap,
            shakeoutGap = shakeoutGap,
            parentOrientationHeld = nso.parentOrientationHeld,
            isFullyOnboarded = full,
            compactBadge = badge
        )
    }

    fun buildTroop377NewFamilyOnboardingText(state: FieldhouseState): String {
        val nso = state.wave6Operations.troop377NewScoutOnboarding
        val ev = evaluateTroop377NewScoutOnboarding(state)
        return buildString {
            appendLine("TROOP 377F NEW-SCOUT & PARENT WELCOME ONBOARDING SUMMARY")
            appendLine("Incoming / First-Year Scouts (Aggregate Count): ${ev.incomingCount}")
            appendLine("Adult Troop Guide / ASM Mentor: ${nso.troopGuideAsmMentor.ifBlank { "Troop 377F ASM Team" }}")
            appendLine("• Parent Welcome & HMSR Orientation: ${if (nso.parentOrientationHeld) "Completed ✓" else "Scheduled / Pending"}")
            appendLine("• Patrol & Scoutbook/Handbook Assigned: ${nso.patrolAndHandbookAssignedCount}/${ev.incomingCount}")
            appendLine("• Spring Shakeout Campout Completed: ${nso.shakeoutCampoutCompletedCount}/${ev.incomingCount}")
            if (nso.hmsrFirstYearProgramNote.isNotBlank()) {
                appendLine("HMSR First-Year Camper Prep: ${nso.hmsrFirstYearProgramNote}")
            }
            appendLine()
            append("2027 Reminder: All bridging youth and registered adult leaders must hold active registration (zero grace period) and current AHMR Parts A & B (plus Part C for HMSR Summer Camp).")
        }
    }

    // =========================================================================
    // 7. 2027 DIGITAL SAFEGUARDING, UNIT FUNDRAISING & FISCAL COMPLIANCE REFEREE
    // =========================================================================

    val FISCAL_SAFEGUARDING_2027_RULINGS: List<FiscalSafeguarding2027RulingKt> = listOf(
        FiscalSafeguarding2027RulingKt(
            id = "unit-money-earning-and-accounts",
            shortTitle = "Fundraisers & Scout Accounts",
            categoryLabel = "Unit Fiscal & Product Sales",
            verdictBadge = "COUNCIL APPROVAL + NON-PROFIT RULES",
            rulingSummary = "Non-council unit fundraisers (such as donut, coffee, or bake sales) require a Unit Money-Earning Application submitted to Hawk Mountain Council in advance. Raffles, games of chance, and direct solicitation of cash donations are prohibited. Unit funds belong to the Chartered Organization for the benefit of the whole unit under IRS private-benefit rules.",
            citation = "Scouting America Unit Money-Earning Application & Fiscal Policies",
            leaderShareText = "Scouting Fiscal Rule: Submit the Unit Money-Earning Application to Council ahead of unit fundraisers; raffles/games of chance are prohibited, and funds remain unit/chartered-org program assets."
        ),
        FiscalSafeguarding2027RulingKt(
            id = "digital-two-deep-messaging",
            shortTitle = "Digital Two-Deep Messaging",
            categoryLabel = "Youth Protection / SAFEguarding",
            verdictBadge = "NO 1-ON-1 TEXTS, EMAILS OR DMs",
            rulingSummary = "No one-on-one private electronic communication is permitted between any adult leader and a youth member across text, email, phone calls, social media DMs, or chat apps. Always copy another registered adult leader or the Scout's parent/legal guardian on every digital message.",
            citation = "Guide to Safe Scouting — Barriers to Abuse (Digital & Electronic Communication)",
            leaderShareText = "SAFEguarding Digital Rule: Zero 1-on-1 texts, emails, or DMs between adults and youth — always include a second registered adult leader or the Scout's parent/guardian."
        ),
        FiscalSafeguarding2027RulingKt(
            id = "youth-turning-18-transition",
            shortTitle = "Scouts Turning 18 Mid-Year",
            categoryLabel = "Registration, YPT & Tenting",
            verdictBadge = "ADULT REGISTRATION + SEPARATE TENTING",
            rulingSummary = "When a Scouts BSA member turns 18, they must complete Youth Protection / SAFEguarding training, submit an adult registration with criminal background check authorization, and immediately follow adult tenting rules (tenting separately from all youth under 18, with zero 2-year exception across the 18th birthday).",
            citation = "Early 2027 Guide to Safe Scouting — Youth Protection & Adult Registration",
            leaderShareText = "Turning-18 GTSS Rule: At age 18, participants transition immediately to adult SAFEguarding/YPT, adult registration/background check requirements, and separate adult tenting from youth under 18."
        ),
        FiscalSafeguarding2027RulingKt(
            id = "ahmr-parts-abc-medical-rules",
            shortTitle = "Medical Forms Parts A, B & C",
            categoryLabel = "Annual Health & Medical Record",
            verdictBadge = "PARTS A+B ALL EVENTS • PART C >72 HRS",
            rulingSummary = "Every youth and adult participant needs Annual Health & Medical Record Parts A & B updated annually for all Scouting outings. Part C (pre-participation physical signed by a certified clinician within 12 months) is mandatory for resident summer camp (such as HMSR) and any trek or campout exceeding 72 cumulative hours.",
            citation = "Guide to Safe Scouting — Medical Information & First Aid (AHMR)",
            leaderShareText = "AHMR Medical Rule: Parts A & B are required annually for all outings; Part C clinician physical is required for HMSR resident summer camp and any event over 72 hours."
        ),
        FiscalSafeguarding2027RulingKt(
            id = "facility-coi-and-contracts",
            shortTitle = "Venue Insurance & Contracts",
            categoryLabel = "Special Events & Chartered Orgs",
            verdictBadge = "COUNCIL ISSUES COI • NO VOLUNTEER CONTRACTS",
            rulingSummary = "When hosting a fundraiser, storefront sale, or district activity at a community venue, request a Certificate of Insurance (COI) through Hawk Mountain Council. Unit volunteers must never sign facility contracts containing broad hold-harmless/indemnification clauses on behalf of Scouting America — route contracts through the Chartered Organization or Council.",
            citation = "Guide to Safe Scouting — Insurance & Facility Use Agreements",
            leaderShareText = "Event Venue Insurance Rule: Request Certificates of Insurance from Hawk Mountain Council ahead of special events, and route any venue contract/indemnification forms to the Chartered Org or Council rather than signing personally."
        )
    )

    fun getFiscalSafeguarding2027Ruling(topicId: String): FiscalSafeguarding2027RulingKt {
        return FISCAL_SAFEGUARDING_2027_RULINGS.firstOrNull { it.id == topicId }
            ?: FISCAL_SAFEGUARDING_2027_RULINGS.first()
    }
}
