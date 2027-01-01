package com.chadgeist.frontierfieldhouse.util

import com.chadgeist.frontierfieldhouse.data.FieldhouseSeedAndCodec
import com.chadgeist.frontierfieldhouse.model.*
import kotlin.math.roundToInt

data class CubPackSpecKt(
    val unitId: String,
    val badgeLabel: String,
    val pairedTroopCode: String
)

data class ProgramCoachingLabelsKt(
    val groupCountLabel: String,
    val outdoorCertLabel: String,
    val milestone1Label: String,
    val milestone2Label: String,
    val milestone3Label: String
)

data class UnitProgramCoachingRowKt(
    val unitId: String,
    val badgeLabel: String,
    val programType: String,
    val labels: ProgramCoachingLabelsKt,
    val plan: CubPackProgramAndCrossoverPlanKt,
    val outdoorCertReady: Boolean,
    val outdoorBenchStrong: Boolean,
    val milestonesReadyCount: Int
)

data class PortfolioProgramCoachingSummaryKt(
    val rows: List<UnitProgramCoachingRowKt>,
    val balooReadyPacksCount: Int,
    val allSignatureEventsReadyUnitsCount: Int,
    val compactBadge: String
)

data class PackAolRetentionRowKt(
    val unitId: String,
    val badgeLabel: String,
    val defaultPairedTroopHint: String,
    val plan: PackAolRetentionMatchPlanKt,
    val retentionPct: Int?,
    val needsSecondTroopVisit: Boolean
)

data class PortfolioAolRetentionSummaryKt(
    val rows: List<PackAolRetentionRowKt>,
    val totalGraduatingAolCount: Int,
    val totalCommittedToTroopCount: Int,
    val totalUndecidedFamiliesCount: Int,
    val portfolioRetentionPct: Int?,
    val packsVisitedTroopCount: Int,
    val compactBadge: String
)

data class RtCubBreakoutEvaluationKt(
    val plan: RtCubBreakoutClinicPlanKt,
    val checksPassedCount: Int,
    val isClinicReady: Boolean,
    val compactBadge: String
)

data class DistrictCubFamilyEventEvaluationKt(
    val plan: DistrictCubFamilyEventPlanKt,
    val checksPassedCount: Int,
    val packParticipationPct: Int,
    val isEventReady: Boolean,
    val compactBadge: String
)

data class Troop377AolOpenHouseEvaluationKt(
    val plan: Troop377AolOpenHousePlanKt,
    val checksPassedCount: Int,
    val isHostingReady: Boolean,
    val compactBadge: String
)

data class CubAndAol2027PolicyRulingKt(
    val id: String,
    val shortTitle: String,
    val verdictBadge: String,
    val ruleSummary: String,
    val fieldCoachingTip: String,
    val citation: String
)

object FieldhouseSeason2Wave3Logic {

    val MY_FOUR_CUB_PACK_SPECS: List<CubPackSpecKt> = listOf(
        CubPackSpecKt("pack-307", "Pack 307F", "T-307F"),
        CubPackSpecKt("pack-333", "Pack 333F", "T-377F / Nearby"),
        CubPackSpecKt("pack-358", "Pack 358B", "T-358B"),
        CubPackSpecKt("pack-585", "Pack 585F", "T-585F")
    )

    // =========================================================================
    // 1. CUB PACK DEN STRUCTURE, BALOO & SIGNATURE EVENTS COACHING MATRIX
    //    (Strictly excludes confidentialCoachingNote!)
    // =========================================================================

    fun getUnitProgramCoachingLabels(programType: String): ProgramCoachingLabelsKt {
        return if (programType == "Pack") {
            ProgramCoachingLabelsKt(
                groupCountLabel = "Active Dens",
                outdoorCertLabel = "BALOO Adults",
                milestone1Label = "Pinewood Derby Planned",
                milestone2Label = "Blue & Gold / Crossover Set",
                milestone3Label = "Summer Pack / Day Camp Track"
            )
        } else {
            ProgramCoachingLabelsKt(
                groupCountLabel = "Active Patrols",
                outdoorCertLabel = "IOLS Adults",
                milestone1Label = "Spring Shakedown Planned",
                milestone2Label = "AOL Crossover Welcome Set",
                milestone3Label = "Summer Camp / High-Adv Track"
            )
        }
    }

    fun evaluatePortfolioProgramCoaching(state: FieldhouseState): PortfolioProgramCoachingSummaryKt {
        val byUnit = state.season2Wave3Operations.unitProgramCoachingByUnit
        val rows = FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.map { spec ->
            val plan = byUnit[spec.unitId] ?: CubPackProgramAndCrossoverPlanKt(unitId = spec.unitId)
            val certReady = plan.balooOrIolsTrainedAdultsCount >= 1
            val benchStrong = plan.balooOrIolsTrainedAdultsCount >= 2
            val msCount = (if (plan.pinewoodOrShakedownPlanned) 1 else 0) +
                (if (plan.blueAndGoldOrCrossoverPlanned) 1 else 0) +
                (if (plan.summertimeOutdoorTrackReady) 1 else 0)

            UnitProgramCoachingRowKt(
                unitId = spec.unitId,
                badgeLabel = spec.badgeLabel,
                programType = spec.program,
                labels = getUnitProgramCoachingLabels(spec.program),
                plan = plan,
                outdoorCertReady = certReady,
                outdoorBenchStrong = benchStrong,
                milestonesReadyCount = msCount
            )
        }

        val balooPacks = rows.count { it.programType == "Pack" && it.outdoorCertReady }
        val allThree = rows.count { it.milestonesReadyCount == 3 }

        return PortfolioProgramCoachingSummaryKt(
            rows = rows,
            balooReadyPacksCount = balooPacks,
            allSignatureEventsReadyUnitsCount = allThree,
            compactBadge = "BALOO Packs $balooPacks/4 • Program 3/3 $allThree/6"
        )
    }

    fun buildUnitProgramCoachingBriefText(state: FieldhouseState, scopedUnitId: String? = null): String {
        val profile = state.profileOverride
        val summary = evaluatePortfolioProgramCoaching(state)
        val targets = if (scopedUnitId != null) summary.rows.filter { it.unitId == scopedUnitId } else summary.rows
        return buildString {
            if (scopedUnitId != null && targets.isNotEmpty()) {
                appendLine("UNIT PROGRAM & OUTDOOR COACHING BRIEF — ${targets.first().badgeLabel.uppercase()}")
            } else {
                appendLine("FRONTIER CUB PACK & TROOP PROGRAM COACHING SUMMARY")
            }
            appendLine("Prepared by: ${profile.name}, Unit Commissioner (${profile.district})")
            appendLine()
            targets.forEach { r ->
                val p = r.plan
                val certTag = when {
                    r.outdoorBenchStrong -> "2+ Bench ✓"
                    r.outdoorCertReady -> "1 Trained (Recruit Backup)"
                    else -> "Needs Course"
                }
                appendLine("• ${r.badgeLabel}: ${p.activeDensOrPatrolsCount} ${r.labels.groupCountLabel} • ${p.balooOrIolsTrainedAdultsCount} ${r.labels.outdoorCertLabel} ($certTag) • ${r.milestonesReadyCount}/3 Signature Events")
                appendLine("  [${if (p.pinewoodOrShakedownPlanned) "✓" else "·"}] ${r.labels.milestone1Label} | [${if (p.blueAndGoldOrCrossoverPlanned) "✓" else "·"}] ${r.labels.milestone2Label} | [${if (p.summertimeOutdoorTrackReady) "✓" else "·"}] ${r.labels.milestone3Label}")
                if (p.programCoachingHighlightNote.isNotBlank()) {
                    appendLine("  Program Goal / Highlight: ${p.programCoachingHighlightNote}")
                }
            }
        }.trim()
    }

    // =========================================================================
    // 2. AOL-TO-TROOP RETENTION & MULTI-TROOP FIT MATCHMAKER (4 CUB PACKS)
    //    (Aggregate counts only — zero youth PII, zero confidentialCoachingNote!)
    // =========================================================================

    fun evaluatePortfolioAolRetention(state: FieldhouseState): PortfolioAolRetentionSummaryKt {
        val byPack = state.season2Wave3Operations.packAolRetentionByPack
        val rows = MY_FOUR_CUB_PACK_SPECS.map { spec ->
            val plan = byPack[spec.unitId] ?: PackAolRetentionMatchPlanKt(unitId = spec.unitId)
            val grad = maxOf(0, plan.graduatingAolCount)
            val comm = maxOf(0, plan.committedToTroopCount)
            val undec = maxOf(0, plan.undecidedFamiliesCount)
            val pct = if (grad > 0) {
                minOf(100, ((comm.toDouble() / grad.toDouble()) * 100.0).roundToInt())
            } else null
            val needsVisit = undec > 0 || (grad > 0 && !plan.troopCampoutOrMeetingVisited)

            PackAolRetentionRowKt(
                unitId = spec.unitId,
                badgeLabel = spec.badgeLabel,
                defaultPairedTroopHint = spec.pairedTroopCode,
                plan = plan.copy(
                    graduatingAolCount = grad,
                    committedToTroopCount = comm,
                    undecidedFamiliesCount = undec
                ),
                retentionPct = pct,
                needsSecondTroopVisit = needsVisit
            )
        }

        val totalGrad = rows.sumOf { it.plan.graduatingAolCount }
        val totalComm = rows.sumOf { it.plan.committedToTroopCount }
        val totalUndec = rows.sumOf { it.plan.undecidedFamiliesCount }
        val portPct = if (totalGrad > 0) {
            minOf(100, ((totalComm.toDouble() / totalGrad.toDouble()) * 100.0).roundToInt())
        } else null
        val visitedCount = rows.count { it.plan.troopCampoutOrMeetingVisited }

        val badge = if (totalGrad == 0) {
            "Enter AOL Den Counts (0/4 Packs)"
        } else {
            "AOL Bridging $totalComm/$totalGrad (${portPct}%) • $totalUndec Undecided"
        }

        return PortfolioAolRetentionSummaryKt(
            rows = rows,
            totalGraduatingAolCount = totalGrad,
            totalCommittedToTroopCount = totalComm,
            totalUndecidedFamiliesCount = totalUndec,
            portfolioRetentionPct = portPct,
            packsVisitedTroopCount = visitedCount,
            compactBadge = badge
        )
    }

    fun buildAolRetentionMatchmakerBriefText(state: FieldhouseState): String {
        val profile = state.profileOverride
        val ev = evaluatePortfolioAolRetention(state)
        val pctStr = ev.portfolioRetentionPct?.let { "$it%" } ?: "—"
        return buildString {
            appendLine("FRONTIER 4-PACK ARROW OF LIGHT (AOL) TO TROOP RETENTION BRIEF")
            appendLine("Unit Commissioner: ${profile.name} (#${profile.bsaId}) — ${profile.district}")
            appendLine("Portfolio Summary: ${ev.totalCommittedToTroopCount}/${ev.totalGraduatingAolCount} AOL youth committed ($pctStr) • ${ev.totalUndecidedFamiliesCount} undecided needing Troop visit/night match • ${ev.packsVisitedTroopCount}/4 Packs visited a Troop")
            appendLine()
            ev.rows.forEach { r ->
                val p = r.plan
                val rowPct = r.retentionPct?.let { "$it%" } ?: "—"
                val dest = p.targetTroopCodesNote.ifBlank { r.defaultPairedTroopHint }
                appendLine("• ${r.badgeLabel}: ${p.committedToTroopCount}/${p.graduatingAolCount} committed ($rowPct), ${p.undecidedFamiliesCount} undecided • Target Troops: $dest • Troop Visit ${if (p.troopCampoutOrMeetingVisited) "✓" else "Pending"} | my.scouting Transfer ${if (p.myScoutingTransferWalkthroughDone) "✓" else "Pending"}")
            }
        }.trim()
    }

    // =========================================================================
    // 3. OLEY ROUNDTABLE CUB LEADER BREAKOUT & DEN RESOURCE CLINIC PLANNER
    //    (Strictly excludes commissionerPrivateNotes!)
    // =========================================================================

    fun evaluateRtCubBreakoutClinic(state: FieldhouseState): RtCubBreakoutEvaluationKt {
        val plan = state.season2Wave3Operations.rtCubBreakoutClinic
        val checks = (if (plan.handsOnPropOrCraftReady) 1 else 0) +
            (if (plan.balooAndDayCampDatesAnnounced) 1 else 0) +
            (if (plan.aolTroopOpenHouseFlyerShared) 1 else 0)
        val ready = plan.featuredRankOrAdventureFocus.isNotBlank() &&
            plan.cubBreakoutFacilitatorAdult.isNotBlank() &&
            checks == 3

        return RtCubBreakoutEvaluationKt(
            plan = plan,
            checksPassedCount = checks,
            isClinicReady = ready,
            compactBadge = if (ready) "Cub Breakout Clinic Ready ✓ (3/3)" else "Cub Clinic Prep $checks/3"
        )
    }

    fun buildRtCubBreakoutPromoText(state: FieldhouseState): String {
        val ev = evaluateRtCubBreakoutClinic(state)
        val p = ev.plan
        val rtDate = state.roundtable.nextMeetingDate.ifBlank { "2nd Wednesday • 7:00 PM" }
        val venue = state.roundtable.location.ifBlank { FieldhouseSeedAndCodec.DEFAULT_FRONTIER_RT_VENUE }
        return buildString {
            appendLine("FRONTIER DISTRICT CUB SCOUT ROUNDTABLE BREAKOUT — ${rtDate.uppercase()}")
            appendLine("Venue: $venue")
            appendLine("• Featured Cub Adventure / Clinic: ${p.featuredRankOrAdventureFocus.ifBlank { "Hands-On Den Meeting & Seasonal Pack Program Ideas" }}")
            appendLine("• Breakout Facilitator: ${p.cubBreakoutFacilitatorAdult.ifBlank { "Frontier Roundtable Cub Staff" }}")
            appendLine("• Tonight's Cub Packet Includes: [${if (p.handsOnPropOrCraftReady) "✓" else "·"}] Take-Home Den Activity Prop | [${if (p.balooAndDayCampDatesAnnounced) "✓" else "·"}] HMC BALOO & Cub Day Camp Dates | [${if (p.aolTroopOpenHouseFlyerShared) "✓" else "·"}] Frontier Troop AOL Open-House Schedule")
            if (p.takeHomeLeaderTipNote.isNotBlank()) {
                append("• Quick Den Leader Tip: ${p.takeHomeLeaderTipNote}")
            }
        }.trim()
    }

    // =========================================================================
    // 4. FRONTIER DISTRICT CUB FAMILY DAY / PINEWOOD / FISHING DERBY PLANNER
    // =========================================================================

    fun evaluateDistrictCubFamilyEvent(state: FieldhouseState): DistrictCubFamilyEventEvaluationKt {
        val plan = state.season2Wave3Operations.districtCubFamilyEvent
        val packs = plan.registeredCubPacksCount.coerceIn(0, 18)
        val checks = (if (plan.balooOrRangeCertVerified) 1 else 0) +
            (if (plan.scaleTrackOrGearTested) 1 else 0) +
            (if (plan.familyWelcomeAndJoinTableReady) 1 else 0)
        val pct = ((packs / 18.0) * 100.0).roundToInt()
        val ready = plan.cubEventTitle.isNotBlank() && packs > 0 && checks == 3
        val badge = when {
            plan.cubEventTitle.isBlank() -> "Set District Cub Event"
            ready -> "Cub Event Ready ✓ ($packs/18 Packs)"
            else -> "$packs/18 Packs • $checks/3 Gates"
        }

        return DistrictCubFamilyEventEvaluationKt(
            plan = plan.copy(registeredCubPacksCount = packs),
            checksPassedCount = checks,
            packParticipationPct = pct,
            isEventReady = ready,
            compactBadge = badge
        )
    }

    fun buildDistrictCubFamilyEventText(state: FieldhouseState): String {
        val ev = evaluateDistrictCubFamilyEvent(state)
        val p = ev.plan
        val title = p.cubEventTitle.ifBlank { "DISTRICT CUB EVENT" }.uppercase()
        return buildString {
            appendLine("FRONTIER DISTRICT (05) CUB FAMILY ACTIVITY READINESS — $title")
            appendLine("• Event Date: ${p.eventDate.ifBlank { "TBD" }} • Pack Turnout: ${p.registeredCubPacksCount}/18 Frontier Packs (${ev.packParticipationPct}%) • Est. Cub Youth: ${p.estimatedCubYouthCount}")
            append("• Safety & Equipment Gates (${ev.checksPassedCount}/3): [${if (p.balooOrRangeCertVerified) "✓" else "·"}] BALOO / Council Range Supervision Verified | [${if (p.scaleTrackOrGearTested) "✓" else "·"}] Track / Scales / Activity Gear Tested | [${if (p.familyWelcomeAndJoinTableReady) "✓" else "·"}] New-Family Welcome & BeAScout Table Ready")
        }.trim()
    }

    // =========================================================================
    // 5. TROOP 377F FEEDER-PACK AOL OPEN HOUSE & WEBELOS WOODS HOSTING PLANNER
    // =========================================================================

    fun evaluateTroop377AolOpenHouse(state: FieldhouseState): Troop377AolOpenHouseEvaluationKt {
        val plan = state.season2Wave3Operations.troop377AolOpenHouse
        val checks = (if (plan.youthTroopGuidesAndSplAssigned) 1 else 0) +
            (if (plan.handsOnSkillStationReady) 1 else 0) +
            (if (plan.parentQaAndGearDisplayReady) 1 else 0)
        val ready = plan.openHouseDate.isNotBlank() && checks == 3

        return Troop377AolOpenHouseEvaluationKt(
            plan = plan,
            checksPassedCount = checks,
            isHostingReady = ready,
            compactBadge = if (ready) {
                "AOL Open House Ready ✓ (${plan.expectedVisitingAolCount} Visiting)"
            } else {
                "AOL Hosting Prep $checks/3"
            }
        )
    }

    fun buildTroop377AolOpenHouseInviteText(state: FieldhouseState): String {
        val ev = evaluateTroop377AolOpenHouse(state)
        val p = ev.plan
        return buildString {
            appendLine("TROOP 377F ARROW OF LIGHT (AOL) OPEN HOUSE & PATROL SKILL NIGHT INVITE")
            appendLine("• Date: ${p.openHouseDate.ifBlank { "Upcoming Troop 377F Open House Night" }} • Host Lead: ${p.hostLeadAdult.ifBlank { "Chad Geist" }}")
            appendLine("• Invited Frontier Packs: ${p.invitedPackCodesNote.ifBlank { "All Local Frontier Arrow of Light Dens" }} (Est. ${p.expectedVisitingAolCount} visiting AOL Scouts + parents)")
            appendLine("• Youth-Led Program Plan (${ev.checksPassedCount}/3 Ready):")
            appendLine("  [${if (p.youthTroopGuidesAndSplAssigned) "✓" else "·"}] SPL & Troop Guides paired with visiting AOL patrols")
            appendLine("  [${if (p.handsOnSkillStationReady) "✓" else "·"}] Hands-on outdoor skill & camp cooking demonstration")
            append("  [${if (p.parentQaAndGearDisplayReady) "✓" else "·"}] Parent welcome Q&A, 2027 HMSR Summer Camp preview & my.scouting transfer guide")
        }.trim()
    }

    // =========================================================================
    // 6. 2027 CUB SCOUT CAMPING, BALOO & AOL CROSSOVER GTSS REFEREE
    // =========================================================================

    val CUB_AND_AOL_2027_POLICY_RULINGS: List<CubAndAol2027PolicyRulingKt> = listOf(
        CubAndAol2027PolicyRulingKt(
            id = "pack-overnighter-mandatory-baloo",
            shortTitle = "Pack Overnighters & BALOO",
            verdictBadge = "1+ BALOO ADULT MANDATORY",
            ruleSummary = "Every Cub Scout Pack overnight campout requires at least one registered adult leader on-site who has completed both online and practical hands-on BALOO (Basic Adult Leader Outdoor Orientation), in addition to GTSS two-deep 21+ registered leadership and council-approved Pack camping facilities.",
            fieldCoachingTip = "Coach each of your 4 Packs (307F, 333F, 358B, 585F) to train at least 2 BALOO adults so an unexpected family illness never forces a Pack campout cancellation.",
            citation = "Early 2027 Guide to Safe Scouting — Camping & BALOO Requirements"
        ),
        CubAndAol2027PolicyRulingKt(
            id = "aol-den-camping-and-troop-campouts",
            shortTitle = "AOL Den & Joint Troop Visits",
            verdictBadge = "BALOO + SEPARATE PROGRAM TENTING",
            ruleSummary = "Under the modernized Cub Scout program, Arrow of Light (5th grade) dens may hold den overnight campouts with BALOO-trained leadership and visit Scouts BSA Troops for joint outdoor activities. Cub Scouts and Scouts BSA youth never share tents across programs, and all GTSS two-deep & female-overnight-leader rules apply.",
            fieldCoachingTip = "Pair AOL dens with a Troop daytime skill rally or Saturday campfire visit first so families experience youth-led Patrol Method before crossover.",
            citation = "Early 2027 Guide to Safe Scouting — Cub Scout & AOL Overnight Rules"
        ),
        CubAndAol2027PolicyRulingKt(
            id = "cub-family-and-youth-tenting",
            shortTitle = "Cub Parent vs. Youth Tenting",
            verdictBadge = "OWN PARENT PERMITTED IN CUBS ONLY",
            ruleSummary = "In Cub Scouting ONLY, a youth may share a tent with their own parent or legal guardian. Once a youth crosses over into a Scouts BSA Troop, adults and youth ALWAYS tent separately—even parents and their own child. Whenever youth share a tent with other youth, they must be same gender and within a 2-year age gap.",
            fieldCoachingTip = "Set expectations kindly with crossing-over AOL parents ahead of their first Troop shakedown campout so parents bring their own adult tent.",
            citation = "Early 2027 Guide to Safe Scouting — Youth Protection & Accommodations"
        ),
        CubAndAol2027PolicyRulingKt(
            id = "cub-knives-pinewood-tools-and-ranges",
            shortTitle = "Knives, Tools & Cub Ranges",
            verdictBadge = "BEARS+ KNIFE SAFETY • COUNCIL RANGE ONLY",
            ruleSummary = "Pocketknives are permitted only for Bears (3rd grade), Webelos (4th grade), and Arrow of Light (5th grade) who have completed their rank Knife Safety adventure—never Lions or Tigers. Cub youth may use age-appropriate hand tools under supervision (power tools prohibited for Cub youth), and Archery/BB/Slingshot are restricted strictly to council/district-operated ranges.",
            fieldCoachingTip = "For Pack Pinewood Derby workshops, keep scroll saws/band saws operated strictly by adults behind a safety line while Cubs sand, paint, and weigh their own cars.",
            citation = "Early 2027 GTSS, Cub Scout Knife Safety & Age-Appropriate Guidelines"
        ),
        CubAndAol2027PolicyRulingKt(
            id = "aol-crossover-eligibility-and-transfer",
            shortTitle = "AOL Bridging & my.scouting Transfer",
            verdictBadge = "ONLINE TRANSFER — NO DUPLICATE FEE",
            ruleSummary = "Youth who have earned the Arrow of Light rank (or are at least 10 years old and completed 5th grade, or at least 11 years old) are eligible to join a Scouts BSA Troop. Active registered Cubs transfer online in my.scouting directly into their chosen Troop with their existing annual membership expiration date preserved.",
            fieldCoachingTip = "Remind families that AOL Scouts can visit 2–3 Frontier Troops on different meeting nights so every family finds the best schedule fit instead of dropping out of Scouting.",
            citation = "Guide to Advancement & Scouting America 2027 Registration Transfer Rules"
        )
    )

    fun getCubAndAol2027PolicyRuling(rulingId: String): CubAndAol2027PolicyRulingKt {
        return CUB_AND_AOL_2027_POLICY_RULINGS.firstOrNull { it.id == rulingId }
            ?: CUB_AND_AOL_2027_POLICY_RULINGS.first()
    }

    fun formatCubAndAol2027ShareText(r: CubAndAol2027PolicyRulingKt): String {
        return buildString {
            appendLine("2027 CUB SCOUT & AOL CROSSOVER RULING — ${r.shortTitle.uppercase()}")
            appendLine("Verdict: ${r.verdictBadge}")
            appendLine("• Official Rule: ${r.ruleSummary}")
            appendLine("• Field Coaching Tip: ${r.fieldCoachingTip}")
            append("Citation: ${r.citation}")
        }.trim()
    }
}
