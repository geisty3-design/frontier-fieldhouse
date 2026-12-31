package com.chadgeist.frontierfieldhouse.util

import com.chadgeist.frontierfieldhouse.data.FieldhouseSeedAndCodec
import com.chadgeist.frontierfieldhouse.model.*

data class UnitAdultTrainingRowKt(
    val unitId: String,
    val badgeLabel: String,
    val trainingMetricLabel: String,
    val plan: Wave9UnitAdultTrainingAndCadencePlanKt,
    val untrainedDirectContactGap: Int,
    val isFullyTrainedAndSafeguarded: Boolean
)

data class PortfolioAdultTrainingSummaryKt(
    val rows: List<UnitAdultTrainingRowKt>,
    val fullyTrainedUnitsCount: Int,
    val safeguardingVerifiedUnitsCount: Int,
    val totalUntrainedGap: Int,
    val compactBadge: String
)

data class QuarterlyCadenceSummaryKt(
    val completedCheckpointsCount: Int,
    val totalCheckpoints: Int,
    val completionPct: Int,
    val unitsAllFourQuartersCount: Int,
    val compactBadge: String
)

data class Frontier44TriageEvaluationKt(
    val priorityUnitsCount: Int,
    val openRecruitsCount: Int,
    val compactBadge: String
)

data class DistrictEventGateEvaluationKt(
    val unitsStillOnCourse: Int,
    val isGateAndCommsCleared: Boolean,
    val compactBadge: String
)

data class Troop377TrailerEvaluationKt(
    val checksPassedCount: Int,
    val isRoadReady: Boolean,
    val compactBadge: String
)

data class Troop377EagleSupportEvaluationKt(
    val isWorkdaySafetyReady: Boolean,
    val compactBadge: String
)

data class TravelAndTrek2027RulingKt(
    val id: String,
    val shortTitle: String,
    val categoryLabel: String,
    val verdictBadge: String,
    val rulingSummary: String,
    val citation: String,
    val leaderShareText: String
)

object FieldhouseWave9Logic {

    val FRONTIER_44_UNIT_CODES: List<String> = listOf(
        "P-101F", "P-103F", "P-180F", "P-307F", "P-333F", "P-358B",
        "P-503F", "P-508F", "P-510F", "P-523F", "P-529B", "P-543F",
        "P-569F", "P-575F", "P-585F", "P-586F", "P-595F", "P-597F",
        "T-101B", "T-101G", "T-103B", "T-104B", "T-183B", "T-307F",
        "T-315F", "T-319B", "T-358B", "T-377F", "T-503F", "T-503G",
        "T-505B", "T-508F", "T-510B", "T-523F", "T-529B", "T-543B",
        "T-543G", "T-569B", "T-575B", "T-585F", "T-586B", "T-595B",
        "T-597F", "T-0022"
    )

    val TROOP_377_EAGLE_SUPPORT_LEADS: List<String> = listOf(
        "Chad Geist",
        "Ryan Parsons",
        "Jenna Savitsky",
        "Caryn",
        "Lauren Brensinger"
    )

    // =========================================================================
    // 1. UNIT ADULT POSITION-TRAINED & SAFEGUARDING CURRENCY TRACKER
    //    (Strictly zero confidentialCoachingNote leakage!)
    // =========================================================================

    fun evaluatePortfolioAdultTraining(state: FieldhouseState): PortfolioAdultTrainingSummaryKt {
        val w9 = state.wave9Operations
        val rows = FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.map { spec ->
            val unit = state.units.firstOrNull { it.id == spec.unitId }
            val metrics = unit?.unitMetrics ?: OfficialUnitMetricsKt()
            val plan = w9.unitTrainingAndCadenceByUnit[spec.unitId]
                ?: Wave9UnitAdultTrainingAndCadencePlanKt(unitId = spec.unitId)
            val gap = maxOf(0, plan.directContactLeadersCount - plan.positionTrainedLeadersCount)
            val full = plan.directContactLeadersCount > 0 &&
                gap == 0 &&
                plan.allAdultsSafeguardingCurrent

            UnitAdultTrainingRowKt(
                unitId = spec.unitId,
                badgeLabel = spec.badgeLabel,
                trainingMetricLabel = metrics.cellOrDash(metrics.training),
                plan = plan,
                untrainedDirectContactGap = gap,
                isFullyTrainedAndSafeguarded = full
            )
        }

        val fullyTrained = rows.count { it.isFullyTrainedAndSafeguarded }
        val sgVerified = rows.count { it.plan.allAdultsSafeguardingCurrent }
        val totalGap = rows.sumOf { it.untrainedDirectContactGap }

        return PortfolioAdultTrainingSummaryKt(
            rows = rows,
            fullyTrainedUnitsCount = fullyTrained,
            safeguardingVerifiedUnitsCount = sgVerified,
            totalUntrainedGap = totalGap,
            compactBadge = "100% Trained $fullyTrained/6 • SAFEguarding $sgVerified/6"
        )
    }

    fun buildUnitAdultTrainingBrief(state: FieldhouseState, unitId: String? = null): String {
        val profile = FieldhouseSeedAndCodec.resolveProfile(state.profileOverride)
        val summary = evaluatePortfolioAdultTraining(state)
        val targets = if (unitId != null) summary.rows.filter { it.unitId == unitId } else summary.rows

        return buildString {
            if (unitId != null && targets.isNotEmpty()) {
                appendLine("ADULT POSITION-TRAINED & SAFEGUARDING CHECK-IN — ${targets.first().badgeLabel.uppercase()}")
            } else {
                appendLine("FRONTIER 6-UNIT ADULT POSITION-TRAINED & SAFEGUARDING BRIEF")
            }
            appendLine("Prepared by: ${profile.name}, Unit Commissioner (${profile.district}, ${profile.council})")
            appendLine()
            targets.forEach { r ->
                val sg = if (r.plan.allAdultsSafeguardingCurrent) "Current ✓" else "Verify YPT/SAFEguarding"
                appendLine(
                    "• ${r.badgeLabel}: my.scouting Training ${r.trainingMetricLabel} | Direct-Contact Trained: ${r.plan.positionTrainedLeadersCount}/${r.plan.directContactLeadersCount} (${r.untrainedDirectContactGap} gap) | SAFEguarding: $sg"
                )
                if (r.plan.unitTrainingChairAdult.isNotBlank() || r.plan.nextTrainingTargetNote.isNotBlank()) {
                    appendLine(
                        "  Unit Training Chair: ${r.plan.unitTrainingChairAdult.ifBlank { "TBD" }} • Next Course Target: ${r.plan.nextTrainingTargetNote.ifBlank { "my.scouting online modules / BALOO / IOLS" }}"
                    )
                }
            }
        }.trim()
    }

    // =========================================================================
    // 2. COMMISSIONER QUARTERLY SERVICE CADENCE (Q1–Q4 CHECKPOINTS)
    // =========================================================================

    fun evaluateQuarterlyCommissionerCadence(state: FieldhouseState): QuarterlyCadenceSummaryKt {
        val w9 = state.wave9Operations
        var completed = 0
        var allFour = 0
        FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.forEach { spec ->
            val p = w9.unitTrainingAndCadenceByUnit[spec.unitId]
                ?: Wave9UnitAdultTrainingAndCadencePlanKt(unitId = spec.unitId)
            val c = (if (p.q1AssessmentLogged) 1 else 0) +
                (if (p.q2SummerProgramCheck) 1 else 0) +
                (if (p.q3FallJoinBudgetCheck) 1 else 0) +
                (if (p.q4RenewalKey3Check) 1 else 0)
            completed += c
            if (c == 4) allFour += 1
        }
        val total = FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.size * 4
        val pct = Math.round((completed.toDouble() / total.toDouble()) * 100.0).toInt()
        return QuarterlyCadenceSummaryKt(
            completedCheckpointsCount = completed,
            totalCheckpoints = total,
            completionPct = pct,
            unitsAllFourQuartersCount = allFour,
            compactBadge = "$completed/$total Qtr Checkpoints ($pct%)"
        )
    }

    fun buildQuarterlyCadenceSummaryText(state: FieldhouseState): String {
        val profile = FieldhouseSeedAndCodec.resolveProfile(state.profileOverride)
        val w9 = state.wave9Operations
        val ev = evaluateQuarterlyCommissionerCadence(state)
        return buildString {
            appendLine("FRONTIER UNIT COMMISSIONER — QUARTERLY SERVICE CADENCE SUMMARY")
            appendLine("Commissioner: ${profile.name} (#${profile.bsaId}) • ${profile.district}, ${profile.council}")
            appendLine("Quarterly Progress: ${ev.completedCheckpointsCount}/${ev.totalCheckpoints} (${ev.completionPct}%) • ${ev.unitsAllFourQuartersCount}/6 Units All 4 Quarters")
            appendLine()
            FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.forEach { spec ->
                val p = w9.unitTrainingAndCadenceByUnit[spec.unitId]
                    ?: Wave9UnitAdultTrainingAndCadencePlanKt(unitId = spec.unitId)
                val q1 = if (p.q1AssessmentLogged) "Q1 ✓" else "Q1 ·"
                val q2 = if (p.q2SummerProgramCheck) "Q2 ✓" else "Q2 ·"
                val q3 = if (p.q3FallJoinBudgetCheck) "Q3 ✓" else "Q3 ·"
                val q4 = if (p.q4RenewalKey3Check) "Q4 ✓" else "Q4 ·"
                appendLine("• ${spec.badgeLabel}: $q1 | $q2 | $q3 | $q4")
            }
        }.trim()
    }

    // =========================================================================
    // 3. FRONTIER 44-UNIT DISTRICT TRIAGE & UC RECRUITING NOTEBOARD
    // =========================================================================

    fun evaluateFrontier44Triage(state: FieldhouseState): Frontier44TriageEvaluationKt {
        val t = state.wave9Operations.frontier44Triage
        val cleanCodes = t.priorityUnitCodes.filter { it.isNotBlank() }.distinct()
        return Frontier44TriageEvaluationKt(
            priorityUnitsCount = cleanCodes.size,
            openRecruitsCount = t.openCommissionerRecruitsCount,
            compactBadge = "${cleanCodes.size} Priority Unit(s) • ${t.openCommissionerRecruitsCount} UC Recruit Target(s)"
        )
    }

    fun buildFrontier44TriageText(state: FieldhouseState): String {
        val profile = FieldhouseSeedAndCodec.resolveProfile(state.profileOverride)
        val t = state.wave9Operations.frontier44Triage
        val cleanCodes = t.priorityUnitCodes.filter { it.isNotBlank() }.distinct()
        return buildString {
            appendLine("FRONTIER DISTRICT (05) — 44-UNIT COVERAGE & TRIAGE BRIEF")
            appendLine("Prepared with: Andy Rimby (District Commissioner) • Abby Wertman (Frontier DE) • ${profile.name}")
            appendLine(
                "Priority Support Units Flagged (${cleanCodes.size}): ${if (cleanCodes.isNotEmpty()) cleanCodes.joinToString(", ") else "None flagged"}"
            )
            appendLine("Unit Commissioner Recruiting Goal: ${t.openCommissionerRecruitsCount} prospective UC(s)")
            appendLine(
                "District Membership & Program Note: ${t.districtMembershipRallyNote.ifBlank { "Coordinate unit support across all 18 Packs and 26 Troops/0022." }}"
            )
            if (t.nextDistrictKey3BriefNote.isNotBlank()) {
                appendLine("Next District Key-3 Agenda Item: ${t.nextDistrictKey3BriefNote.trim()}")
            }
        }.trim()
    }

    // =========================================================================
    // 4. DISTRICT EVENT HQ GATE CHECK-IN, RADIO COMMS & LOST-PERSON PROTOCOL
    // =========================================================================

    fun evaluateDistrictEventCommsAndGate(state: FieldhouseState): DistrictEventGateEvaluationKt {
        val g = state.wave9Operations.districtEventCommsAndGate
        val onCourse = maxOf(0, g.unitsCheckedInCount - g.unitsCheckedOutCleanCount)
        val cleared = g.primaryFrsGmrsChannelNote.isNotBlank() &&
            g.lostPersonProtocolBriefedToStaff &&
            g.gateRegistrarAdult.isNotBlank()
        val badge = when {
            g.unitsCheckedInCount > 0 -> "In ${g.unitsCheckedInCount} • Out ${g.unitsCheckedOutCleanCount} ($onCourse Active)"
            cleared -> "Gate & Radio Protocol Ready ✓"
            else -> "Set Radio Channel & Gate Lead"
        }
        return DistrictEventGateEvaluationKt(
            unitsStillOnCourse = onCourse,
            isGateAndCommsCleared = cleared,
            compactBadge = badge
        )
    }

    fun buildDistrictEventGateBriefText(state: FieldhouseState): String {
        val g = state.wave9Operations.districtEventCommsAndGate
        val ev = evaluateDistrictEventCommsAndGate(state)
        return buildString {
            appendLine("FRONTIER DISTRICT EVENT — HQ GATE CHECK-IN, RADIO COMMS & LOST-PERSON PROTOCOL")
            appendLine("HQ Check-In Open: ${g.checkInTableOpenTime.ifBlank { "7:30 AM" }} • Gate Registrar: ${g.gateRegistrarAdult.ifBlank { "TBD" }}")
            appendLine("Primary Staff Radio / Comms: ${g.primaryFrsGmrsChannelNote.ifBlank { "FRS/GMRS Ch. TBD" }}")
            appendLine("Cell Dead-Zone / Runner Backup: ${g.cellDeadZoneBackupNote.ifBlank { "Station Mayor runner to HQ cabin" }}")
            appendLine("• Units Checked In: ${g.unitsCheckedInCount} | Checked Out Clean (LNT Verified): ${g.unitsCheckedOutCleanCount} | Still On Course: ${ev.unitsStillOnCourse}")
            append("• Lost-Participant & Missing-Buddy Stop-Course Protocol Briefed to Staff: ${if (g.lostPersonProtocolBriefedToStaff) "Briefed ✓" else "REQUIRED BEFORE START"}")
        }.trim()
    }

    // =========================================================================
    // 5. TROOP 377F EQUIPMENT TRAILER, HITCH & ANNUAL INSPECTION READINESS
    // =========================================================================

    fun evaluateTroop377TrailerSafety(state: FieldhouseState): Troop377TrailerEvaluationKt {
        val t = state.wave9Operations.troop377TrailerSafety
        val passed = (if (t.registrationAndPlateCurrent) 1 else 0) +
            (if (t.tiresBearingsAndSpareVerified) 1 else 0) +
            (if (t.lightsBreakawayAndChainsChecked) 1 else 0) +
            (if (t.fireExtinguisherAndFirstAidInTrailer) 1 else 0)
        val ready = passed == 4
        return Troop377TrailerEvaluationKt(
            checksPassedCount = passed,
            isRoadReady = ready,
            compactBadge = if (ready) "Trailer Road-Ready ✓" else "Trailer $passed/4 Checks"
        )
    }

    fun buildTroop377TrailerSafetyText(state: FieldhouseState): String {
        val t = state.wave9Operations.troop377TrailerSafety
        return buildString {
            appendLine("TROOP 377F EQUIPMENT TRAILER & TOW-VEHICLE PRE-TRIP SAFETY CHECKLIST")
            appendLine("PA Inspection / Sticker Expiration: ${t.paInspectionExpirationMonth.ifBlank { "Verify Sticker" }} • Storage Spot: ${t.trailerStorageLocationNote.ifBlank { "Chartered Org Lot" }}")
            appendLine("Approved Adult Tow Drivers: ${t.approvedTowDriversNote.ifBlank { "Verify tow-vehicle insurance & hitch rating" }}")
            appendLine("• Registration Card & License Plate Current: ${if (t.registrationAndPlateCurrent) "Verified ✓" else "Check"}")
            appendLine("• Tire PSI, Wheel Bearings, Tongue Jack & Spare Tire: ${if (t.tiresBearingsAndSpareVerified) "Verified ✓" else "Check"}")
            appendLine("• Brake/Turn Lights, Crossed Safety Chains & Breakaway Pin: ${if (t.lightsBreakawayAndChainsChecked) "Verified ✓" else "Check"}")
            appendLine("• Fire Extinguisher, Wheel Chocks & First-Aid Kit Aboard: ${if (t.fireExtinguisherAndFirstAidInTrailer) "Verified ✓" else "Check"}")
            append("GTSS Tow Reminder: Never allow any passenger in a towed trailer, truck bed, or cargo bay, and distribute heavy patrol boxes low and forward of the axle.")
        }.trim()
    }

    // =========================================================================
    // 6. TROOP 377F EAGLE SERVICE WORKDAY COMMITTEE & TOOL-SAFETY SUPPORT
    //    (Aggregate project counts only — strictly zero youth names/PII!)
    // =========================================================================

    fun evaluateTroop377EagleSupport(state: FieldhouseState): Troop377EagleSupportEvaluationKt {
        val e = state.wave9Operations.troop377EagleSupport
        val ready = e.activeEagleWorkdaysCount > 0 &&
            e.fundraisingAppRulesBriefed &&
            e.toolSafetyAdultSupervisorAssigned &&
            e.beneficiarySignoffReminderShared
        val badge = when {
            e.activeEagleWorkdaysCount == 0 -> "0 Active Eagle Workdays"
            ready -> "${e.activeEagleWorkdaysCount} Workday(s) • GTSS Ready ✓"
            else -> "${e.activeEagleWorkdaysCount} Workday(s) • Verify GTSS/Forms"
        }
        return Troop377EagleSupportEvaluationKt(
            isWorkdaySafetyReady = ready,
            compactBadge = badge
        )
    }

    fun buildTroop377EagleSupportText(state: FieldhouseState): String {
        val e = state.wave9Operations.troop377EagleSupport
        return buildString {
            appendLine("TROOP 377F EAGLE SERVICE PROJECT WORKDAY & COMMITTEE SUPPORT SUMMARY")
            appendLine("Adult Eagle Project Coach / ASM Lead: ${e.eagleAdvisorAdultLead} (Aggregate project counts only — zero youth PII)")
            appendLine("• Active Eagle Service Workdays in Planning/Execution: ${e.activeEagleWorkdaysCount}")
            appendLine("• Committee Proposal Reviews Completed This Year: ${e.committeeProposalReviewsCount}")
            appendLine("• Eagle Project Fundraising Application Rules Briefed (GTA 9.0.2.10): ${if (e.fundraisingAppRulesBriefed) "Briefed ✓" else "Pending"}")
            appendLine("• Two-Deep Adult Coverage & Age-Graded Power Tool Supervisor Assigned: ${if (e.toolSafetyAdultSupervisorAssigned) "Assigned ✓" else "Pending"}")
            append("• Beneficiary & Unit Leader Final Sign-Off Sequence Reviewed: ${if (e.beneficiarySignoffReminderShared) "Reviewed ✓" else "Pending"}")
        }.trim()
    }

    // =========================================================================
    // 7. 2027 TRANSPORTATION, PARADE FLOATS, WFA, WINTER & INCIDENT REFEREE
    // =========================================================================

    val TRAVEL_AND_TREK_2027_RULINGS: List<TravelAndTrek2027RulingKt> = listOf(
        TravelAndTrek2027RulingKt(
            id = "motor-vehicle-and-15-passenger-van-rules",
            shortTitle = "Vehicles, Vans & Driving Hours",
            categoryLabel = "GTSS Transportation Rules",
            verdictBadge = "SEATBELTS FOR ALL • MAX 10-HR DRIVE DAY",
            rulingSummary = "Every passenger must have a dedicated factory seatbelt (zero truck-bed or cargo-area riders), drivers must be licensed adults 18+ with statutory insurance, driving time is capped at a maximum of 10 hours in any 24-hour period with frequent rest stops, and 15-passenger vans manufactured before 2005 are prohibited.",
            citation = "Early 2027 Guide to Safe Scouting — Transportation",
            leaderShareText = "GTSS Driving Rule: Dedicated seatbelt for every person, zero 1-on-1 adult/youth in vehicles (except parent + own child), max 10 driving hours per 24-hr day, and pre-2005 15-passenger vans are prohibited."
        ),
        TravelAndTrek2027RulingKt(
            id = "parade-floats-hayrides-and-trailers",
            shortTitle = "Parade Floats & Hayrides",
            categoryLabel = "Community Parades & Special Events",
            verdictBadge = "PARADE WALKING PREFERRED • STRICT GUARDRAILS",
            rulingSummary = "Riding in truck beds or trailers on public roadways is prohibited; narrow exception applies only to official slow-speed community parade floats or off-road hayrides when equipped with secure perimeter railings/hay bales, adult spotters walking alongside, and zero passengers during transit to or from the parade staging area.",
            citation = "Guide to Safe Scouting — Parade Floats and Hayrides",
            leaderShareText = "GTSS Parade Rule: Zero passengers on floats or trailers while traveling to/from the staging lot; during the parade itself, floats must have secure perimeter barriers and adult walking spotters."
        ),
        TravelAndTrek2027RulingKt(
            id = "wilderness-first-aid-and-high-adventure",
            shortTitle = "Wilderness First Aid (WFA) & CPR",
            categoryLabel = "Backcountry & Remote Treks",
            verdictBadge = "16-HR WFA + CPR WHEN EMS > 30 MIN AWAY",
            rulingSummary = "For all high-adventure treks and backcountry campouts where emergency medical services (EMS) response exceeds 30–60 minutes, at least one (and strongly recommended two) participating leaders must hold current 16-hour Wilderness First Aid (WFA) and adult CPR/AED certification.",
            citation = "Guide to Safe Scouting — Medical Information & Wilderness First Aid",
            leaderShareText = "GTSS Backcountry Medical Rule: Carry current 16-hour Wilderness First Aid (WFA) + CPR/AED trained leadership whenever camping or hiking more than 30 minutes from definitive EMS care."
        ),
        TravelAndTrek2027RulingKt(
            id = "winter-camping-cold-weather-gtss",
            shortTitle = "Winter Camping & Cub Restrictions",
            categoryLabel = "Cold-Weather & Klondike Operations",
            verdictBadge = "NO CUB TENTING IN WINTER FREEZE • NO HEATERS",
            rulingSummary = "Scouts BSA patrols may winter-tent with cold-rated sleeping systems, insulated pads, dry change-before-bed clothing, and active warming shelters. Cub Scouts camp overnight only in fair/mild seasons on council-approved BALOO sites (or heated cabins for approved winter family events), and fuel-burning tent heaters are universally banned.",
            citation = "Guide to Safe Scouting — Winter Activities & Age-Appropriate Camping",
            leaderShareText = "GTSS Winter Rule: Zero fuel-burning heaters inside any tent; Scouts BSA winter campouts require insulated pads, dry sleep layers, and warming plans, while Cub Scouts use heated cabins in winter conditions."
        ),
        TravelAndTrek2027RulingKt(
            id = "incident-reporting-and-near-miss-rules",
            shortTitle = "Incident & Near-Miss Reporting",
            categoryLabel = "SAFEguarding & Council Escalation",
            verdictBadge = "YPT IMMEDIATELY TO SE • INJURIES VIA INCIDENT TOOL",
            rulingSummary = "Any suspected abuse or Youth Protection / SAFEguarding violation must be reported immediately to local law enforcement/child protective services (per PA mandated-reporter law) AND the Hawk Mountain Council Scout Executive. Medical injuries requiring clinician care or significant near-misses must be logged promptly via the Scouting America Incident Reporting Tool.",
            citation = "Guide to Safe Scouting — Incident Reporting & Barriers to Abuse",
            leaderShareText = "Incident Escalation Rule: Report any Youth Protection concern immediately to PA authorities + the Scout Executive; log medical injuries beyond basic first aid and near-misses to Hawk Mountain Council promptly."
        )
    )

    fun getTravelAndTrek2027Ruling(topicId: String): TravelAndTrek2027RulingKt {
        return TRAVEL_AND_TREK_2027_RULINGS.firstOrNull { it.id == topicId }
            ?: TRAVEL_AND_TREK_2027_RULINGS.first()
    }
}
