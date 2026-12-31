package com.chadgeist.frontierfieldhouse.util

import com.chadgeist.frontierfieldhouse.data.FieldhouseSeedAndCodec
import com.chadgeist.frontierfieldhouse.model.*

data class UnitAnnualCapstoneRowKt(
    val unitId: String,
    val badgeLabel: String,
    val enteredMetricsCount: Int,
    val metricsSummaryLabel: String,
    val plan: Wave10UnitAnnualCapstonePlanKt,
    val checksCompletedCount: Int,
    val isAnnualCapstoneComplete: Boolean
)

data class PortfolioAnnualCapstoneSummaryKt(
    val rows: List<UnitAnnualCapstoneRowKt>,
    val annualPlannedUnitsCount: Int,
    val calendarsPublishedCount: Int,
    val compactBadge: String
)

data class CommissionerCapstoneEvaluationKt(
    val unitsAtFivePlusContactsCount: Int,
    val totalActiveWindowContacts: Int,
    val quarterlyCadencePct: Int,
    val isYearEndCapstoneReady: Boolean,
    val compactBadge: String
)

data class RtAnnualThemeEvaluationKt(
    val totalPlannedMonthsCount: Int,
    val confirmedMonthsCount: Int,
    val publishedToUnits: Boolean,
    val compactBadge: String
)

data class DistrictGearLockerEvaluationKt(
    val checksPassedCount: Int,
    val isLockerVerified: Boolean,
    val compactBadge: String
)

data class Troop377CourtOfHonorEvaluationKt(
    val checksPassedCount: Int,
    val isCeremonyReady: Boolean,
    val compactBadge: String
)

data class Troop377HealthBinderEvaluationKt(
    val totalCurrentFormsCount: Int,
    val isBinderCompliant: Boolean,
    val compactBadge: String
)

data class InclusionAndRenewal2027RulingKt(
    val id: String,
    val shortTitle: String,
    val categoryLabel: String,
    val verdictBadge: String,
    val rulingSummary: String,
    val citation: String,
    val leaderShareText: String
)

object FieldhouseWave10Logic {

    val TROOP_377_SPECIAL_EVENT_CHAIRS: List<String> = listOf(
        "Chad Geist",
        "Jenna Savitsky",
        "Caryn",
        "Lauren Brensinger",
        "Ryan Parsons"
    )

    // =========================================================================
    // 1. UNIT ANNUAL PROGRAM & THRIVING-UNIT CAPSTONE REVIEW
    //    (Strictly zero confidentialCoachingNote leakage!)
    // =========================================================================

    fun evaluatePortfolioAnnualCapstone(state: FieldhouseState): PortfolioAnnualCapstoneSummaryKt {
        val w10 = state.wave10Operations
        val rows = FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.map { spec ->
            val unit = state.units.firstOrNull { it.id == spec.unitId }
            val metrics = unit?.unitMetrics ?: OfficialUnitMetricsKt()
            val plan = w10.unitAnnualCapstoneByUnit[spec.unitId]
                ?: Wave10UnitAnnualCapstonePlanKt(unitId = spec.unitId)
            val checks = (if (plan.annualPlanningConferenceHeld) 1 else 0) +
                (if (plan.twelveMonthCalendarPublished) 1 else 0) +
                (if (plan.unitSelfAssessmentReviewed) 1 else 0)
            UnitAnnualCapstoneRowKt(
                unitId = spec.unitId,
                badgeLabel = spec.badgeLabel,
                enteredMetricsCount = metrics.enteredCount,
                metricsSummaryLabel = metrics.compactSummary(),
                plan = plan,
                checksCompletedCount = checks,
                isAnnualCapstoneComplete = checks == 3
            )
        }
        val annualPlanned = rows.count { it.isAnnualCapstoneComplete }
        val calPublished = rows.count { it.plan.twelveMonthCalendarPublished }
        return PortfolioAnnualCapstoneSummaryKt(
            rows = rows,
            annualPlannedUnitsCount = annualPlanned,
            calendarsPublishedCount = calPublished,
            compactBadge = "Annual Capstone $annualPlanned/6 • 12-Mo Calendars $calPublished/6"
        )
    }

    fun buildUnitAnnualCapstoneBrief(state: FieldhouseState, unitId: String? = null): String {
        val profile = state.profileOverride
        val summary = evaluatePortfolioAnnualCapstone(state)
        val targets = if (unitId != null) summary.rows.filter { it.unitId == unitId } else summary.rows
        return buildString {
            if (unitId != null && targets.isNotEmpty()) {
                appendLine("ANNUAL PROGRAM & THRIVING-UNIT REVIEW — ${targets.first().badgeLabel.uppercase()}")
            } else {
                appendLine("FRONTIER 6-UNIT ANNUAL PROGRAM & THRIVING-UNIT CAPSTONE BRIEF")
            }
            appendLine("Prepared by: ${profile.name}, Unit Commissioner (${profile.district}, ${profile.council})")
            appendLine()
            targets.forEach { r ->
                val conf = if (r.plan.annualPlanningConferenceHeld) "Held ✓" else "Pending"
                val cal = if (r.plan.twelveMonthCalendarPublished) "Published ✓" else "Pending"
                val selfRev = if (r.plan.unitSelfAssessmentReviewed) "Complete ✓" else "Pending"
                appendLine("• ${r.badgeLabel}: Planning Conference $conf | 12-Mo Calendar $cal | Unit Self-Review $selfRev")
                appendLine("  my.scouting Snapshot: ${r.metricsSummaryLabel}")
                if (r.plan.topCapstoneStrengthNote.isNotBlank() || r.plan.nextYearPriorityFocusNote.isNotBlank()) {
                    appendLine(
                        "  Celebrated Strength: ${r.plan.topCapstoneStrengthNote.ifBlank { "Steady Scouting program" }} • Next-Year Unit Goal: ${r.plan.nextYearPriorityFocusNote.ifBlank { "Leader-selected annual focus" }}"
                    )
                }
            }
        }.trim()
    }

    // =========================================================================
    // 2. COMMISSIONER YEAR-END SERVICE PORTFOLIO & CONTINUING-ED CAPSTONE
    // =========================================================================

    fun evaluateCommissionerAnnualCapstone(state: FieldhouseState): CommissionerCapstoneEvaluationKt {
        val c = state.wave10Operations.commissionerAnnualCapstone
        val qtr = FieldhouseWave9Logic.evaluateQuarterlyCommissionerCadence(state)
        val window = FieldhouseV340Logic.getActiveYearWindow(
            state.contacts,
            state.commissionerRecognition.useScoutingYear
        )

        var unitsAtFivePlus = 0
        var totalContacts = 0
        FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.forEach { spec ->
            val cnt = state.contacts.count { entry ->
                entry.unitId == spec.unitId &&
                    FieldhouseV340Logic.isContactInActiveWindow(entry.contactDate, window)
            }
            totalContacts += cnt
            if (cnt >= 5) unitsAtFivePlus += 1
        }

        val ready = c.continuingEdCompleted &&
            c.myScoutingAnnualSyncVerified &&
            c.arrowheadOrExcellenceSubmitted

        return CommissionerCapstoneEvaluationKt(
            unitsAtFivePlusContactsCount = unitsAtFivePlus,
            totalActiveWindowContacts = totalContacts,
            quarterlyCadencePct = qtr.completionPct,
            isYearEndCapstoneReady = ready,
            compactBadge = if (ready) {
                "Year-End Capstone Ready ✓ ($unitsAtFivePlus/6 @ 5+ Contacts)"
            } else {
                "$unitsAtFivePlus/6 Units @ 5+ • $totalContacts Contacts"
            }
        )
    }

    fun buildCommissionerAnnualCapstoneText(state: FieldhouseState): String {
        val profile = state.profileOverride
        val c = state.wave10Operations.commissionerAnnualCapstone
        val ev = evaluateCommissionerAnnualCapstone(state)
        return buildString {
            appendLine("FRONTIER DISTRICT — UNIT COMMISSIONER YEAR-END SERVICE PORTFOLIO SUMMARY")
            appendLine("Commissioner: ${profile.name} (BSA ID: ${profile.bsaId}) • ${profile.district}, ${profile.council}")
            appendLine("Portfolio Coverage: ${ev.unitsAtFivePlusContactsCount}/6 Frontier Units at 5+ Logged Contacts (${ev.totalActiveWindowContacts} total contacts) • Quarterly Cadence: ${ev.quarterlyCadencePct}%")
            appendLine("• Continuing Education (${c.annualContinuingEdEventNote.ifBlank { "CCS / Commissioner Training" }}): ${if (c.continuingEdCompleted) "Completed ✓" else "In Progress"}")
            appendLine("• All Contacts Synced to my.scouting Commissioner Tools: ${if (c.myScoutingAnnualSyncVerified) "Verified ✓" else "Pending"}")
            appendLine("• Commissioner Award of Excellence / Arrowhead Application Submitted: ${if (c.arrowheadOrExcellenceSubmitted) "Submitted ✓" else "Pending"}")
            if (c.nextScoutingYearFocusNote.isNotBlank()) {
                appendLine("Next Scouting Year Priority: ${c.nextScoutingYearFocusNote.trim()}")
            }
        }.trim()
    }

    // =========================================================================
    // 3. FRONTIER ROUNDTABLE ANNUAL PROGRAM CALENDAR & THEME ARC PLANNER
    //    (Strictly zero commissionerPrivateNotes leakage!)
    // =========================================================================

    fun evaluateRtAnnualThemeCalendar(state: FieldhouseState): RtAnnualThemeEvaluationKt {
        val w10 = state.wave10Operations
        val confirmed = w10.rtAnnualThemes.count { it.confirmed }
        val badge = if (w10.rtAnnualThemes.isEmpty()) {
            "0 Months Planned"
        } else {
            val pub = if (w10.rtAnnualCalendarPublishedToUnits) " • Published ✓" else ""
            "$confirmed/${w10.rtAnnualThemes.size} Themes Confirmed$pub"
        }
        return RtAnnualThemeEvaluationKt(
            totalPlannedMonthsCount = w10.rtAnnualThemes.size,
            confirmedMonthsCount = confirmed,
            publishedToUnits = w10.rtAnnualCalendarPublishedToUnits,
            compactBadge = badge
        )
    }

    fun buildRtAnnualThemeScheduleText(state: FieldhouseState): String {
        val w10 = state.wave10Operations
        val venue = state.roundtable.location.ifBlank { FieldhouseSeedAndCodec.DEFAULT_FRONTIER_RT_VENUE }
        return buildString {
            appendLine("FRONTIER DISTRICT ROUNDTABLE — ANNUAL MONTHLY THEME & BREAKOUT SCHEDULE")
            appendLine("2nd Wednesdays (7:00 PM RT) • Venue: $venue")
            appendLine("Roundtable Staff: Andy Rimby (District/RT Commissioner) • Abby Wertman (Frontier DE) • Chad Geist")
            appendLine("Published to Frontier Unit Leaders: ${if (w10.rtAnnualCalendarPublishedToUnits) "Published ✓" else "Draft"}")
            appendLine()
            if (w10.rtAnnualThemes.isEmpty()) {
                append("• Add monthly themes below to build the annual Oley Roundtable program arc.")
            } else {
                w10.rtAnnualThemes.forEach { slot ->
                    val status = if (slot.confirmed) "Confirmed ✓" else "Draft"
                    appendLine(
                        "• ${slot.monthLabel.ifBlank { "Month TBD" }} — ${slot.coreTheme.ifBlank { "Theme TBD" }} [$status] (Cub Lead: ${slot.cubBreakoutLead.ifBlank { "TBD" }} | Scouts BSA Lead: ${slot.troopBreakoutLead.ifBlank { "TBD" }})"
                    )
                }
            }
        }.trim()
    }

    // =========================================================================
    // 4. FRONTIER DISTRICT EVENT GEAR, TRACK & PERPETUAL TROPHY LOCKER
    // =========================================================================

    fun evaluateDistrictEventGearLocker(state: FieldhouseState): DistrictGearLockerEvaluationKt {
        val g = state.wave10Operations.districtEventGearLocker
        val checks = (if (g.klondikeSignsAndPolesStoredClean) 1 else 0) +
            (if (g.firstAidManikinsAndKitsRestocked) 1 else 0) +
            (if (g.perpetualTrophiesEngravedAndReady) 1 else 0)
        val verified = checks == 3 && g.storageCustodianAdult.isNotBlank()
        return DistrictGearLockerEvaluationKt(
            checksPassedCount = checks,
            isLockerVerified = verified,
            compactBadge = if (verified) "District Gear & Trophies Verified ✓" else "District Gear $checks/3 Verified"
        )
    }

    fun buildDistrictEventGearLockerText(state: FieldhouseState): String {
        val g = state.wave10Operations.districtEventGearLocker
        return buildString {
            appendLine("FRONTIER DISTRICT ACTIVITIES — EVENT GEAR, TRACK & PERPETUAL TROPHY INVENTORY")
            appendLine("Custodian: ${g.storageCustodianAdult.ifBlank { "TBD" }} • Storage Location: ${g.storageLocationNote.ifBlank { "Verify District Storage / Trailer" }}")
            appendLine("Pinewood / Race Timer & Track Note: ${g.pinewoodTrackAndTimerStatusNote.ifBlank { "Verify timer & track case" }}")
            appendLine("• Klondike Station Signs, Boundary Poles & Sled Flags Stored Dry: ${if (g.klondikeSignsAndPolesStoredClean) "Verified ✓" else "Check"}")
            appendLine("• First Aid Meet Moulage Kits, Splints & Training Supplies Restocked: ${if (g.firstAidManikinsAndKitsRestocked) "Verified ✓" else "Check"}")
            append("• Frontier Perpetual Trophies & Plaques Accounted For / Engraved: ${if (g.perpetualTrophiesEngravedAndReady) "Verified ✓" else "Check"}")
        }.trim()
    }

    // =========================================================================
    // 5. TROOP 377F COURT OF HONOR & FAMILY RECOGNITION NIGHT PLANNER
    //    (Aggregate award counts only — strictly zero youth names/PII!)
    // =========================================================================

    fun evaluateTroop377CourtOfHonor(state: FieldhouseState): Troop377CourtOfHonorEvaluationKt {
        val c = state.wave10Operations.troop377CourtOfHonor
        val checks = (if (c.advancementReportAndCardsPurchased) 1 else 0) +
            (if (c.youthEmceeAndFlagTeamRehearsed) 1 else 0) +
            (if (c.refreshmentsAndProgramPrinted) 1 else 0)
        val ready = checks == 3 && c.courtOfHonorDate.isNotBlank()
        val badge = when {
            ready -> "CoH Ready ✓ (${c.rankAndAwardPresentationsCount} Awards)"
            c.courtOfHonorDate.isNotBlank() -> "CoH ${c.courtOfHonorDate} ($checks/3)"
            else -> "CoH $checks/3 Prep"
        }
        return Troop377CourtOfHonorEvaluationKt(
            checksPassedCount = checks,
            isCeremonyReady = ready,
            compactBadge = badge
        )
    }

    fun buildTroop377CourtOfHonorText(state: FieldhouseState): String {
        val c = state.wave10Operations.troop377CourtOfHonor
        return buildString {
            appendLine("TROOP 377F COURT OF HONOR & FAMILY RECOGNITION NIGHT LOGISTICS")
            appendLine("Date: ${c.courtOfHonorDate.ifBlank { "TBD" }} • Special Events Lead: ${c.eventChairAdult} (Aggregate counts only — zero youth PII)")
            appendLine("• Aggregate Rank, Merit Badge & Special Award Presentations Packaged: ${c.rankAndAwardPresentationsCount}")
            appendLine("• Scoutbook+ Advancement Report Filed & Pocket Certificates/Patches Purchased: ${if (c.advancementReportAndCardsPurchased) "Ready ✓" else "Pending"}")
            appendLine("• SPL / Youth Emcee Script, Candlelight & Color Guard Rehearsed: ${if (c.youthEmceeAndFlagTeamRehearsed) "Ready ✓" else "Pending"}")
            append("• Printed Family Programs, Tables & Fellowship Refreshments Set: ${if (c.refreshmentsAndProgramPrinted) "Ready ✓" else "Pending"}")
        }.trim()
    }

    // =========================================================================
    // 6. TROOP 377F HEALTH FORM (AHMR) ANNUAL EXPIRATION & PRIVACY BINDER AUDIT
    //    (Aggregate counts & storage controls only — zero individual medical PII!)
    // =========================================================================

    fun evaluateTroop377HealthBinder(state: FieldhouseState): Troop377HealthBinderEvaluationKt {
        val b = state.wave10Operations.troop377HealthBinder
        val totalCurrent = b.activeYouthFormsCurrentCount + b.activeAdultFormsCurrentCount
        val compliant = totalCurrent > 0 &&
            b.formsExpiringWithin60DaysCount == 0 &&
            b.lockedPrivacyBinderVerified &&
            b.campoutFirstAidKitAndEpiCheck
        val badge = when {
            compliant -> "AHMR Binder Ready ✓ ($totalCurrent Current)"
            b.formsExpiringWithin60DaysCount > 0 -> "AHMR: ${b.formsExpiringWithin60DaysCount} Expiring <60d"
            else -> "AHMR $totalCurrent Current"
        }
        return Troop377HealthBinderEvaluationKt(
            totalCurrentFormsCount = totalCurrent,
            isBinderCompliant = compliant,
            compactBadge = badge
        )
    }

    fun buildTroop377HealthBinderText(state: FieldhouseState): String {
        val b = state.wave10Operations.troop377HealthBinder
        return buildString {
            appendLine("TROOP 377F ANNUAL HEALTH & MEDICAL RECORD (AHMR) BINDER & PRIVACY AUDIT")
            appendLine("Medical Records Coordinator: ${b.medicalRecordsCoordinatorAdult.ifBlank { "TBD" }} (Aggregate counts only — zero individual medical PII)")
            appendLine("• Current Active Youth AHMRs (Parts A/B, +C for >72h): ${b.activeYouthFormsCurrentCount}")
            appendLine("• Current Active Adult AHMRs on File: ${b.activeAdultFormsCurrentCount}")
            appendLine("• Forms Expiring Within Next 60 Days (Renewal Notice Needed): ${b.formsExpiringWithin60DaysCount}")
            appendLine("• Locked / Controlled-Access Privacy Binder & Paper-Only GTSS Storage Verified: ${if (b.lockedPrivacyBinderVerified) "Verified ✓" else "Check"}")
            append("• Troop First-Aid Kit & Emergency Medication Carry Protocol Checked: ${if (b.campoutFirstAidKitAndEpiCheck) "Verified ✓" else "Check"}")
        }.trim()
    }

    // =========================================================================
    // 7. 2027 DIGITAL DEVICES, GTA 10.0, INTERFAITH, CAMP PRIVACY & CHARTER
    // =========================================================================

    val INCLUSION_AND_RENEWAL_2027_RULINGS: List<InclusionAndRenewal2027RulingKt> = listOf(
        InclusionAndRenewal2027RulingKt(
            id = "digital-safety-and-personal-devices",
            shortTitle = "Phones, Photos & Digital Barriers",
            categoryLabel = "SAFEguarding Digital & Photo Policy",
            verdictBadge = "ZERO 1-ON-1 TEXTS/DMs • NO TENT/SHOWER CAMERAS",
            rulingSummary = "All electronic communication between adults and youth must copy a second registered adult leader or the Scout's parent/guardian. Cameras and smartphones are strictly prohibited inside tents, showers, restrooms, or changing areas, and unit social-media photos must never pair full youth names with location metadata.",
            citation = "Early 2027 Barriers to Abuse — Digital & Social Media Safety",
            leaderShareText = "Digital SAFEguarding Rule: Always CC a parent or second registered adult on any message to a youth, prohibit cameras/phones in tents, showers, and restrooms, and omit youth full names on public unit posts."
        ),
        InclusionAndRenewal2027RulingKt(
            id = "special-needs-and-advancement-accommodations-gta-10",
            shortTitle = "Special Needs & GTA 10.0 Accommodations",
            categoryLabel = "Inclusive Scouting & Advancement",
            verdictBadge = "CUB \"DO YOUR BEST\" • COUNCIL-APPROVED TROOP ALTS",
            rulingSummary = "In Cub Scouting, Cubmasters and Den Leaders may adapt requirements locally under the \"Do Your Best\" standard. In Scouts BSA, individual requirement substitutions for documented physical, cognitive, or developmental disabilities require formal council Advancement Committee approval under Guide to Advancement Section 10.0 (registration beyond age 18 is also available when approved).",
            citation = "Guide to Advancement 2027 — Section 10.0 Advancement for Members With Special Needs",
            leaderShareText = "GTA 10.0 Accommodations Rule: Cub Scout requirements flex locally via \"Do Your Best\"; Scouts BSA rank/Eagle alternative requirements are approved through Hawk Mountain Council Advancement Committee."
        ),
        InclusionAndRenewal2027RulingKt(
            id = "religious-emblems-and-interfaith-services",
            shortTitle = "Duty to God & Interfaith Services",
            categoryLabel = "Reverence & Non-Sectarian Worship",
            verdictBadge = "RESPECT ALL FAITHS • NEVER MANDATE SECTARIAN RITES",
            rulingSummary = "Scouting is non-sectarian: weekend campout \"Scouts' Own\" interfaith services should be welcoming and respectful of every Scout's family faith tradition without pressuring any youth to participate in sectarian liturgy. Religious emblems are earned through a family's own faith leader/counselor and recognized with the Scouting America religious knot.",
            citation = "Guide to Safe Scouting & Guide to Advancement — Duty to God",
            leaderShareText = "Duty to God Rule: Keep campout Scouts' Own services inclusive and respectful of every family's faith tradition; religious emblem requirements are signed off by the Scout's own religious leader."
        ),
        InclusionAndRenewal2027RulingKt(
            id = "youth-protection-barriers-in-camp-showers-restrooms",
            shortTitle = "Camp Showers, Latrines & Privacy",
            categoryLabel = "Camp Facility Barriers to Abuse",
            verdictBadge = "SEPARATE ADULT/YOUTH TIMES OR SINGLE-LOCK STALLS",
            rulingSummary = "Separate shower and restroom facilities must be provided for male and female participants as well as separate adult and youth shower schedules (or individually lockable single-person stalls). Adults monitor safety from outside common multi-stall youth facilities unless an immediate health/safety emergency requires two-adult intervention.",
            citation = "Early 2027 Guide to Safe Scouting — Restrooms & Shower Facilities",
            leaderShareText = "GTSS Camp Facility Rule: Use individually locked single stalls or posted separate youth vs. adult shower times; adults supervise from outside multi-stall youth facilities except in a two-adult emergency."
        ),
        InclusionAndRenewal2027RulingKt(
            id = "unit-charter-renewal-and-feb-2028-common-cycle",
            shortTitle = "Charter Agreement & Common Feb 2028 Cycle",
            categoryLabel = "Unit Charter & Individual Membership",
            verdictBadge = "ZERO GRACE JAN 1, 2027 • COMMON FEB 2028 TARGET",
            rulingSummary = "With individual 12-month youth/adult renewals decoupled from unit charters and grace periods eliminated effective January 1, 2027, every youth and adult must hold active paid registration to attend meetings or campouts. Units renew their annual Chartered Organization Agreement with Key-3 + COR approval while aligning toward the February 2028 common unit cycle.",
            citation = "Scouting America 2027 Membership & Unit Renewal Operations Guide",
            leaderShareText = "2027 Charter & Renewal Rule: Every youth and adult needs active non-expired registration (zero grace period after Dec 31, 2026), while unit Key-3 + COR renew the annual charter toward the Feb 2028 common cycle."
        )
    )

    fun getInclusionAndRenewal2027Ruling(topicId: String): InclusionAndRenewal2027RulingKt {
        return INCLUSION_AND_RENEWAL_2027_RULINGS.firstOrNull { it.id == topicId }
            ?: INCLUSION_AND_RENEWAL_2027_RULINGS.first()
    }
}
