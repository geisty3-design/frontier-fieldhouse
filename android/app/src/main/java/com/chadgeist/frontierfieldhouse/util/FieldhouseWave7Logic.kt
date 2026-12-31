package com.chadgeist.frontierfieldhouse.util

import com.chadgeist.frontierfieldhouse.data.FieldhouseSeedAndCodec
import com.chadgeist.frontierfieldhouse.model.*
import java.util.Locale

data class UnitAdvancementRhythmRowKt(
    val unitId: String,
    val badgeLabel: String,
    val program: String,
    val advancementMetricLabel: String,
    val plan: Wave7UnitAdvancementAndCharterPlanKt,
    val isAdvancementRhythmHealthy: Boolean
)

data class PortfolioAdvancementSummaryKt(
    val rows: List<UnitAdvancementRhythmRowKt>,
    val scoutbookSyncedCount: Int,
    val youthLeadershipActiveCount: Int,
    val healthyRhythmCount: Int,
    val compactBadge: String
)

data class UnitCharterStewardshipRowKt(
    val unitId: String,
    val badgeLabel: String,
    val charteredOrgLabel: String,
    val corNameLabel: String,
    val plan: Wave7UnitAdvancementAndCharterPlanKt,
    val isCharterPartnerReady: Boolean
)

data class PortfolioCharterStewardshipSummaryKt(
    val rows: List<UnitCharterStewardshipRowKt>,
    val annualReportsSharedCount: Int,
    val facilitiesVerifiedCount: Int,
    val charterPartnerReadyCount: Int,
    val compactBadge: String
)

data class DcHuddleEvaluationKt(
    val totalActions: Int,
    val openActionsCount: Int,
    val resolvedActionsCount: Int,
    val compactBadge: String
)

data class DistrictEventAfterActionEvaluationKt(
    val isPlaybookComplete: Boolean,
    val compactBadge: String
)

data class Troop377ServiceHoursSummaryKt(
    val projectsCount: Int,
    val totalServiceHours: Double,
    val conservationHours: Double,
    val unloggedScoutbookCount: Int,
    val compactBadge: String
)

data class Troop377CommissaryEvaluationKt(
    val unverifiedMenusGap: Int,
    val allSafetyControlsMet: Boolean,
    val compactBadge: String
)

data class OutdoorHazards2027RulingKt(
    val id: String,
    val shortTitle: String,
    val categoryLabel: String,
    val verdictBadge: String,
    val rulingSummary: String,
    val citation: String,
    val leaderShareText: String
)

object FieldhouseWave7Logic {

    val RECOGNITION_CADENCE_OPTIONS: List<String> = listOf(
        "Unset",
        "Ad-Hoc",
        "Monthly Pack / Quarterly CoH",
        "Immediate + Ceremonial"
    )

    val DC_HUDDLE_OWNERS: List<String> = listOf(
        "Chad Geist",
        "Andy Rimby",
        "Abby Wertman",
        "UC Staff"
    )

    val DC_HUDDLE_UNIT_TARGETS: List<String> = listOf(
        "All Frontier",
        "P-307F",
        "P-333F",
        "P-358B",
        "T-358B",
        "P-585F",
        "T-585F"
    )

    val TROOP_377_SERVICE_LEADS: List<String> = listOf(
        "Chad Geist",
        "Jenna Savitsky",
        "Caryn",
        "Lauren Brensinger",
        "Ryan Parsons"
    )

    // =========================================================================
    // 1. UNIT ADVANCEMENT, SCOUTBOOK PLUS & RECOGNITION RHYTHM
    //    (Strictly zero confidentialCoachingNote leakage & zero youth PII!)
    // =========================================================================

    fun evaluatePortfolioAdvancementRhythm(state: FieldhouseState): PortfolioAdvancementSummaryKt {
        val w7 = state.wave7Operations
        val rows = FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.map { spec ->
            val unit = state.units.firstOrNull { it.id == spec.unitId }
            val metrics = unit?.unitMetrics ?: OfficialUnitMetricsKt()
            val plan = w7.unitAdvancementAndCharterByUnit[spec.unitId]
                ?: Wave7UnitAdvancementAndCharterPlanKt(unitId = spec.unitId)
            val healthy = plan.scoutbookPlusSynced &&
                (plan.recognitionCadenceStatus == "Monthly Pack / Quarterly CoH" ||
                    plan.recognitionCadenceStatus == "Immediate + Ceremonial")

            UnitAdvancementRhythmRowKt(
                unitId = spec.unitId,
                badgeLabel = spec.badgeLabel,
                program = spec.program,
                advancementMetricLabel = metrics.cellOrDash(metrics.advancementsLeadership),
                plan = plan,
                isAdvancementRhythmHealthy = healthy
            )
        }

        val sbCount = rows.count { it.plan.scoutbookPlusSynced }
        val ylCount = rows.count { it.plan.youthLeadershipOrDenChiefActive }
        val healthyCount = rows.count { it.isAdvancementRhythmHealthy }

        return PortfolioAdvancementSummaryKt(
            rows = rows,
            scoutbookSyncedCount = sbCount,
            youthLeadershipActiveCount = ylCount,
            healthyRhythmCount = healthyCount,
            compactBadge = "Scoutbook+ $sbCount/6 • Youth Led $ylCount/6"
        )
    }

    fun buildUnitAdvancementCoachingBrief(
        state: FieldhouseState,
        unitId: String? = null
    ): String {
        val profile = state.profileOverride
        val summary = evaluatePortfolioAdvancementRhythm(state)
        val targets = if (unitId != null) {
            summary.rows.filter { it.unitId == unitId }
        } else {
            summary.rows
        }

        return buildString {
            if (unitId != null && targets.isNotEmpty()) {
                appendLine("ADVANCEMENT, SCOUTBOOK PLUS & YOUTH LEADERSHIP CHECK-IN — ${targets.first().badgeLabel.uppercase()}")
            } else {
                appendLine("FRONTIER 6-UNIT ADVANCEMENT & RECOGNITION RHYTHM BRIEF")
            }
            appendLine("Prepared by: ${profile.name}, Unit Commissioner (${profile.district}, ${profile.council})")
            appendLine()

            for (r in targets) {
                val sb = if (r.plan.scoutbookPlusSynced) "Current ✓" else "Needs Sync"
                val ylLabel = if (r.program == "Pack") {
                    if (r.plan.youthLeadershipOrDenChiefActive) "Den Chiefs Active ✓" else "Den Chief Opportunity"
                } else {
                    if (r.plan.youthLeadershipOrDenChiefActive) "PLC / ILST Active ✓" else "Schedule PLC / ILST"
                }
                appendLine("• ${r.badgeLabel}: my.scouting Adv/Leadership ${r.advancementMetricLabel} | Scoutbook+ $sb | Cadence: ${r.plan.recognitionCadenceStatus} | $ylLabel")
                if (r.plan.nextCelebrationDate.isNotBlank() || r.plan.advancementChairAdult.isNotBlank()) {
                    appendLine("  Next Recognition Event: ${r.plan.nextCelebrationDate.ifBlank { "Date TBD" }} • Advancement Lead: ${r.plan.advancementChairAdult.ifBlank { "TBD" }}")
                }
            }
            appendLine()
            append("2027 Advancement Reminder: Per Guide to Advancement 7.0.4.3 & 4.0.0.1, Scouts underway on a rank before Jan 1, 2027 may finish under prior requirements, while new rank starts use the updated 2027 requirements.")
        }
    }

    // =========================================================================
    // 2. CHARTERED ORGANIZATION ANNUAL RELATIONSHIP & SCOUTING SUNDAY PLAN
    //    (Strictly zero confidentialCoachingNote leakage!)
    // =========================================================================

    fun evaluatePortfolioCharterStewardship(
        state: FieldhouseState
    ): PortfolioCharterStewardshipSummaryKt {
        val w7 = state.wave7Operations
        val rows = FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.map { spec ->
            val unit = state.units.firstOrNull { it.id == spec.unitId }
            val plan = w7.unitAdvancementAndCharterByUnit[spec.unitId]
                ?: Wave7UnitAdvancementAndCharterPlanKt(unitId = spec.unitId)
            val ready = plan.annualReportPresentedToCharter && plan.facilityWalkthroughVerified

            UnitCharterStewardshipRowKt(
                unitId = spec.unitId,
                badgeLabel = spec.badgeLabel,
                charteredOrgLabel = unit?.charteredOrg?.trim()?.ifBlank { null } ?: "Charter Partner Unset",
                corNameLabel = unit?.corName?.trim()?.ifBlank { null } ?: "COR Unset",
                plan = plan,
                isCharterPartnerReady = ready
            )
        }

        val reports = rows.count { it.plan.annualReportPresentedToCharter }
        val spaces = rows.count { it.plan.facilityWalkthroughVerified }
        val readyCount = rows.count { it.isCharterPartnerReady }

        return PortfolioCharterStewardshipSummaryKt(
            rows = rows,
            annualReportsSharedCount = reports,
            facilitiesVerifiedCount = spaces,
            charterPartnerReadyCount = readyCount,
            compactBadge = "Charter Reports $reports/6 • Spaces $spaces/6"
        )
    }

    fun buildCharterPartnerStewardshipSummaryText(state: FieldhouseState): String {
        val profile = state.profileOverride
        val summary = evaluatePortfolioCharterStewardship(state)
        return buildString {
            appendLine("FRONTIER 6-UNIT CHARTERED ORGANIZATION & COR STEWARDSHIP SUMMARY")
            appendLine("Unit Commissioner: ${profile.name} (${profile.district}, ${profile.council})")
            appendLine("Progress: ${summary.annualReportsSharedCount}/6 Annual Unit Reports Shared • ${summary.facilitiesVerifiedCount}/6 Meeting Space Walkthroughs Verified")
            appendLine()
            for (r in summary.rows) {
                val rpt = if (r.plan.annualReportPresentedToCharter) "Shared ✓" else "Pending"
                val fac = if (r.plan.facilityWalkthroughVerified) "Verified ✓" else "Pending"
                val svc = if (r.plan.serviceOrScoutSundayDate.isNotBlank()) {
                    " | Service / Scout Sunday: ${r.plan.serviceOrScoutSundayDate}"
                } else ""
                appendLine("• ${r.badgeLabel} (${r.charteredOrgLabel} • COR: ${r.corNameLabel}): Annual Report $rpt | Facility Check $fac$svc")
                if (r.plan.charterPartnerGratitudeNote.isNotBlank()) {
                    appendLine("  Stewardship Note: ${r.plan.charterPartnerGratitudeNote}")
                }
            }
        }.trimEnd()
    }

    // =========================================================================
    // 3. 6:15 PM DISTRICT COMMISSIONER HUDDLE ACTION & ESCALATION TRACKER
    //    (Strictly excludes unit confidentialCoachingNote & youth PII!)
    // =========================================================================

    fun evaluateDcHuddleActions(state: FieldhouseState): DcHuddleEvaluationKt {
        val actions = state.wave7Operations.dcHuddleActions
        val total = actions.size
        val openCount = actions.count { !it.resolved }
        val resolvedCount = total - openCount
        val badge = when {
            total == 0 -> "0 Huddle Actions"
            openCount == 0 -> "All $total Resolved ✓"
            else -> "$openCount Open • $resolvedCount Done"
        }
        return DcHuddleEvaluationKt(
            totalActions = total,
            openActionsCount = openCount,
            resolvedActionsCount = resolvedCount,
            compactBadge = badge
        )
    }

    fun buildDcHuddleActionSummaryText(state: FieldhouseState): String {
        val profile = state.profileOverride
        val w7 = state.wave7Operations
        val ev = evaluateDcHuddleActions(state)
        val venue = state.roundtable.location.ifBlank { FieldhouseSeedAndCodec.DEFAULT_FRONTIER_RT_VENUE }
        return buildString {
            appendLine("FRONTIER DISTRICT — 6:15 PM COMMISSIONER HUDDLE ACTION SUMMARY")
            appendLine("Session: ${state.roundtable.nextMeetingDate.ifBlank { "2nd Wednesday" }} • 6:15 PM DC Huddle ($venue)")
            appendLine("Staff: Andy Rimby (District/RT Commissioner) • Abby Wertman (Frontier DE) • ${profile.name}")
            appendLine("Status: ${ev.openActionsCount} Open Action(s) • ${ev.resolvedActionsCount} Completed")
            appendLine()
            if (w7.dcCouncilSyncWinsNote.isNotBlank()) {
                appendLine("Roster & my.scouting Sync Notes: ${w7.dcCouncilSyncWinsNote}")
            }
            if (w7.dcCalendarHeadsUpNote.isNotBlank()) {
                appendLine("Upcoming Frontier Calendar Heads-Up: ${w7.dcCalendarHeadsUpNote}")
            }
            if (w7.dcCouncilSyncWinsNote.isNotBlank() || w7.dcCalendarHeadsUpNote.isNotBlank()) {
                appendLine()
            }
            if (w7.dcHuddleActions.isEmpty()) {
                append("• No open commissioner huddle escalations logged yet.")
            } else {
                w7.dcHuddleActions.forEachIndexed { idx, a ->
                    val box = if (a.resolved) "[x]" else "[ ]"
                    val due = if (a.dueDate.isNotBlank()) " (Due ${a.dueDate})" else ""
                    val line = "$box [${a.targetUnitCode}] ${a.owner}: ${a.topicSummary}$due"
                    if (idx == w7.dcHuddleActions.lastIndex) append(line) else appendLine(line)
                }
            }
        }
    }

    // =========================================================================
    // 4. DISTRICT EVENT POST-ACTION RETROSPECTIVE & NEXT-YEAR PLAYBOOK
    // =========================================================================

    fun evaluateDistrictEventAfterAction(state: FieldhouseState): DistrictEventAfterActionEvaluationKt {
        val aar = state.wave7Operations.districtEventAfterAction
        val complete = aar.eventTitle.isNotBlank() &&
            aar.whatWorkedBestNote.isNotBlank() &&
            aar.fixForNextYearNote.isNotBlank() &&
            aar.thankYouNotesSent
        val badge = when {
            aar.eventTitle.isBlank() -> "No Event AAR Set"
            complete -> "${aar.participatingPatrolsOrDensCount} Patrols/Dens • AAR Complete ✓"
            else -> "${aar.participatingPatrolsOrDensCount} Patrols/Dens • AAR Drafting"
        }
        return DistrictEventAfterActionEvaluationKt(
            isPlaybookComplete = complete,
            compactBadge = badge
        )
    }

    fun buildDistrictEventAfterActionText(state: FieldhouseState): String {
        val profile = state.profileOverride
        val aar = state.wave7Operations.districtEventAfterAction
        val title = aar.eventTitle.ifBlank { "Frontier District Event" }
        return buildString {
            appendLine("FRONTIER DISTRICT EVENT AFTER-ACTION PLAYBOOK — ${title.uppercase()}")
            appendLine("Activities Lead: ${profile.name} (${profile.district}, ${profile.council})")
            appendLine("Turnout (Aggregate Counts Only): ${aar.participatingPatrolsOrDensCount} Patrols/Dens • ${aar.registeredAdultVolunteersCount} Registered Adult Staff")
            appendLine("Host & Volunteer Thank-Yous Sent: ${if (aar.thankYouNotesSent) "Sent ✓" else "Pending"}")
            appendLine()
            appendLine("1. WHAT WORKED BEST:\n${aar.whatWorkedBestNote.ifBlank { "Add station & schedule highlights." }}")
            appendLine()
            appendLine("2. ADJUSTMENTS FOR NEXT YEAR:\n${aar.fixForNextYearNote.ifBlank { "Add timing, gear, or traffic improvements." }}")
            appendLine()
            append("3. DISTRICT GEAR BIN & CONSUMABLES RESTOCK:\n${aar.gearAndConsumablesRestockNote.ifBlank { "All district bins accounted for." }}")
        }
    }

    // =========================================================================
    // 5. TROOP 377F SERVICE PROJECT & CONSERVATION HOURS LOG
    //    (Aggregate headcounts only — strictly zero youth PII!)
    // =========================================================================

    fun computeProjectTotalHours(entry: Troop377ServiceProjectEntryKt): Double {
        val participants = maxOf(0, entry.youthCount) + maxOf(0, entry.adultCount)
        return Math.round(participants * maxOf(0.0, entry.hoursPerPerson) * 10.0) / 10.0
    }

    fun evaluateTroop377ServiceHours(state: FieldhouseState): Troop377ServiceHoursSummaryKt {
        val projects = state.wave7Operations.troop377ServiceProjects
        var total = 0.0
        var conservation = 0.0
        var unlogged = 0
        for (p in projects) {
            val hrs = computeProjectTotalHours(p)
            total += hrs
            if (p.isConservation) conservation += hrs
            if (!p.loggedInScoutbookPlus) unlogged += 1
        }
        total = Math.round(total * 10.0) / 10.0
        conservation = Math.round(conservation * 10.0) / 10.0

        val badge = if (projects.isEmpty()) {
            "0.0 Service Hrs"
        } else {
            String.format(Locale.US, "%.1f Service Hrs (%.1f Conserv.)", total, conservation)
        }

        return Troop377ServiceHoursSummaryKt(
            projectsCount = projects.size,
            totalServiceHours = total,
            conservationHours = conservation,
            unloggedScoutbookCount = unlogged,
            compactBadge = badge
        )
    }

    fun buildTroop377ServiceSummaryText(state: FieldhouseState): String {
        val projects = state.wave7Operations.troop377ServiceProjects
        val summary = evaluateTroop377ServiceHours(state)
        return buildString {
            appendLine("TROOP 377F COMMUNITY SERVICE & CONSERVATION IMPACT LOG")
            appendLine(
                String.format(
                    Locale.US,
                    "Projects Logged: %d • Total Service Hours: %.1f hrs (Conservation: %.1f hrs)",
                    summary.projectsCount,
                    summary.totalServiceHours,
                    summary.conservationHours
                )
            )
            appendLine(
                "Scoutbook Plus Activity Log Status: " +
                    if (summary.unloggedScoutbookCount == 0) "All Synced ✓"
                    else "${summary.unloggedScoutbookCount} Project(s) Need Entry"
            )
            appendLine()
            if (projects.isEmpty()) {
                append("• No Troop 377F service projects logged yet (aggregate youth/adult headcounts only).")
            } else {
                projects.forEachIndexed { idx, p ->
                    val hrs = String.format(Locale.US, "%.1f", computeProjectTotalHours(p))
                    val tag = if (p.isConservation) " [Conservation]" else ""
                    val sb = if (p.loggedInScoutbookPlus) "Scoutbook+ ✓" else "Log Pending"
                    val line = "• ${p.serviceDate.ifBlank { "Date TBD" }} — ${p.projectTitle.ifBlank { "Troop Service Project" }}$tag (${p.beneficiaryOrg.ifBlank { "Community Partner" }}): ${p.youthCount} Youth + ${p.adultCount} Adults × ${p.hoursPerPerson}h = $hrs hrs | Lead: ${p.adultLead} | $sb"
                    if (idx == projects.lastIndex) append(line) else appendLine(line)
                }
            }
        }
    }

    // =========================================================================
    // 6. TROOP 377F CAMPOUT MEAL, STOVE FUEL & ALLERGY SAFETY MATRIX
    // =========================================================================

    fun evaluateTroop377CommissarySafety(state: FieldhouseState): Troop377CommissaryEvaluationKt {
        val c = state.wave7Operations.troop377CommissarySafety
        val active = maxOf(0, c.activePatrolMenusCount)
        val gap = maxOf(0, active - maxOf(0, c.menusAndDutyRostersVerifiedCount))
        val met = active > 0 &&
            gap == 0 &&
            c.allergyAndDietaryControlsConfirmed &&
            c.adultLiquidFuelSupervisionVerified &&
            c.bearBagOrCritterLockConfirmed

        val badge = when {
            active == 0 -> "0 Patrol Menus Set"
            met -> "$active Patrols • Commissary & Fuel Safe ✓"
            else -> "$active Patrols • Verify Fuel/Menus"
        }

        return Troop377CommissaryEvaluationKt(
            unverifiedMenusGap = gap,
            allSafetyControlsMet = met,
            compactBadge = badge
        )
    }

    fun buildTroop377CommissaryBriefText(state: FieldhouseState): String {
        val c = state.wave7Operations.troop377CommissarySafety
        val ev = evaluateTroop377CommissarySafety(state)
        val outing = state.outingCalculator.outingName.ifBlank { "Upcoming Troop 377F Campout" }
        return buildString {
            appendLine("TROOP 377F CAMPOUT COMMISSARY, STOVE FUEL & ALLERGY SAFETY BRIEF — ${outing.uppercase()}")
            appendLine("Adult Commissary Advisor: ${c.grubmasterAdultAdvisor.ifBlank { "Troop 377F ASM Team" }}")
            appendLine("• Patrol Menus & Duty Rosters Verified: ${c.menusAndDutyRostersVerifiedCount}/${c.activePatrolMenusCount} (${ev.unverifiedMenusGap} remaining)")
            appendLine("• Aggregate Dietary & Cross-Contact Controls Confirmed (No Youth Medical PII): ${if (c.allergyAndDietaryControlsConfirmed) "Confirmed ✓" else "Pending"}")
            appendLine("• GTSS Chemical Fuel & Camp Stove Adult Supervision Plan: ${if (c.adultLiquidFuelSupervisionVerified) "Confirmed ✓" else "Pending"}")
            appendLine("• Bear-Bag / Critter Lock & Dishwashing Sump Ready: ${if (c.bearBagOrCritterLockConfirmed) "Confirmed ✓" else "Pending"}")
            append(
                if (c.waterAndFuelReservesNote.isNotBlank()) {
                    "Potable Water & Stove Fuel Inventory: ${c.waterAndFuelReservesNote}"
                } else {
                    "Potable Water & Stove Fuel Inventory: Verify cylinders & water jugs at trailer load-out."
                }
            )
        }
    }

    // =========================================================================
    // 7. 2027 OUTDOOR HAZARDS, AQUATICS, RANGE, TOOLS & FUELS REFEREE
    // =========================================================================

    val OUTDOOR_HAZARDS_2027_RULINGS: List<OutdoorHazards2027RulingKt> = listOf(
        OutdoorHazards2027RulingKt(
            id = "aquatics-safe-swim-and-safety-afloat",
            shortTitle = "Aquatics & Boating Safety",
            categoryLabel = "Safe Swim Defense & Safety Afloat",
            verdictBadge = "21+ TRAINED SUPERVISOR + BUDDY CHECKS",
            rulingSummary = "All unit swimming or boating requires a conscientious adult (21+) currently trained in Safe Swim Defense and/or Safety Afloat, verified swimmer ability groups, buddy pairs checked in and out of the water, and properly fitted USCG-approved life jackets (PFDs) worn by everyone on the water.",
            citation = "Early 2027 Guide to Safe Scouting — Aquatics Safety",
            leaderShareText = "GTSS Aquatics Rule: Every unit swim or float requires a 21+ leader trained in Safe Swim Defense / Safety Afloat, ability groups, active buddy checks, and USCG life jackets on all watercraft."
        ),
        OutdoorHazards2027RulingKt(
            id = "chemical-fuels-and-camp-stoves",
            shortTitle = "Camp Stoves & Chemical Fuels",
            categoryLabel = "Fire & Chemical Fuels Safety",
            verdictBadge = "ADULT SUPERVISION • NO TENT HEATERS",
            rulingSummary = "Commercial camp stoves and lanterns may be used under the supervision of a knowledgeable adult. Never use liquid fuel to start an open campfire or charcoal, always let stoves/lanterns cool completely before refueling or changing cylinders away from flames, and never operate any flame-producing stove, lantern, or heater inside or near a tent.",
            citation = "Guide to Safe Scouting — Chemical Fuels and Equipment",
            leaderShareText = "GTSS Stove & Fuel Rule: Supervise camp stoves with a knowledgeable adult, never use liquid fuel on open fires, cool stoves before changing fuel, and strictly prohibit flames or heaters inside tents."
        ),
        OutdoorHazards2027RulingKt(
            id = "range-and-target-activities",
            shortTitle = "Range & Target Activities",
            categoryLabel = "Shooting Sports & Approved Ranges",
            verdictBadge = "CERTIFIED RANGE STAFF + APPROVED VENUE",
            rulingSummary = "Archery, BB, rifle, shotgun, and tomahawk/knife throwing must follow the Scouting America National Range and Target Activities Manual on council-approved or qualified commercial/public ranges with required NRA/USA Archery/Scouting-certified supervision. Cub Scouts participate in range and target activities only at district/council-managed events, never as standalone pack/den outings.",
            citation = "Early 2027 Guide to Safe Scouting — Range and Target Activities",
            leaderShareText = "GTSS Range Rule: Range & target activities require certified range supervision on approved ranges; Cub Scout shooting sports are permitted only at district/council-operated events."
        ),
        OutdoorHazards2027RulingKt(
            id = "service-project-tools-and-power-equipment",
            shortTitle = "Service Project Tools & PPE",
            categoryLabel = "Conservation & Eagle Workdays",
            verdictBadge = "AGE-GRADED TOOL CHART • CHAINSAWS 18+ ONLY",
            rulingSummary = "Service projects must follow the Scouting America Age Guidelines for Tool Use and Work at Elevations or Excavations. Chainsaws, log splitters, and heavy power tools are restricted to trained adults 18+ wearing full PPE; youth may never ride on tractors, mowers, or utility trailers, and work above 4 feet on ladders/scaffolds follows strict age limits.",
            citation = "Guide to Safe Scouting — Service Projects & Age Guidelines for Tool Use",
            leaderShareText = "GTSS Service Project Tool Rule: Follow the official Age Guidelines for Tool Use — chainsaws are 18+ trained adults only, eye/ear/glove PPE is required, and zero riders on trailers, tractors, or mowers."
        ),
        OutdoorHazards2027RulingKt(
            id = "unauthorized-and-restricted-activities",
            shortTitle = "E-Scooters, E-Bikes & Fireworks",
            categoryLabel = "Early 2027 Prohibited Activities",
            verdictBadge = "E-SCOOTERS, E-BIKES & FIREWORKS PROHIBITED",
            rulingSummary = "Early 2027 Guide to Safe Scouting updates explicitly prohibit motorized e-scooters alongside e-bikes in Scouting activities. Fireworks (possession, sale, or use by units), paintball/airsoft/laser-tag human-target games, and unauthorized motorized ATV/UTV use outside approved council programs remain strictly prohibited.",
            citation = "Early 2027 Guide to Safe Scouting — Prohibited & Unauthorized Activities List",
            leaderShareText = "Early 2027 GTSS Prohibited List: E-scooters and e-bikes, consumer fireworks, human-target projectile games, and non-council ATV outings are prohibited at Scouting activities."
        )
    )

    fun getOutdoorHazards2027Ruling(topicId: String): OutdoorHazards2027RulingKt {
        return OUTDOOR_HAZARDS_2027_RULINGS.firstOrNull { it.id == topicId }
            ?: OUTDOOR_HAZARDS_2027_RULINGS.first()
    }
}
