package com.chadgeist.frontierfieldhouse.util

import com.chadgeist.frontierfieldhouse.data.FieldhouseSeedAndCodec
import com.chadgeist.frontierfieldhouse.model.*
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import kotlin.math.roundToInt

data class HmsrWeekDaySpecKt(
    val key: String,
    val shortLabel: String,
    val fullLabel: String
)

data class UnitCharterVisibilityRowEvaluationKt(
    val unitId: String,
    val badgeLabel: String,
    val charteredOrgName: String,
    val plan: UnitCharterAndVisibilityPlanKt,
    val charterAgreementSigned: Boolean,
    val facilityStewardshipScore: Int, // 0..4
    val visibilityScore: Int, // 0..4
    val isFullyPartnerReady: Boolean
)

data class PortfolioCharterVisibilitySummaryKt(
    val rows: List<UnitCharterVisibilityRowEvaluationKt>,
    val charterAgreementsSignedCount: Int,
    val facilityReadyUnitsCount: Int,
    val visibilityReadyUnitsCount: Int
)

data class DistrictFlyerDistributionEvalKt(
    val channels: List<DistrictFlyerChannelItemKt>,
    val approvedCount: Int,
    val distributedCount: Int,
    val civicPostedCount: Int
)

data class UnitSummerCampRowEvalKt(
    val unitId: String,
    val badgeLabel: String,
    val program: String,
    val plan: UnitSummerAndDayCampPlanKt,
    val isCampBooked: Boolean
)

data class SixUnitSummerCampSummaryKt(
    val rows: List<UnitSummerCampRowEvalKt>,
    val bookedUnitsCount: Int,
    val totalEstimatedYouthCount: Int
)

data class HmsrWeeklongDayShiftCoverageKt(
    val dayKey: String,
    val shortLabel: String,
    val twoDeep21PlusCount: Int,
    val female21PlusCount: Int,
    val dayPass: Boolean
)

data class Troop377HmsrWeeklongEvaluationKt(
    val checkedInDaysCount: Int,
    val dayCoverage: List<HmsrWeeklongDayShiftCoverageKt>,
    val unbrokenTwoDeepAll7Days: Boolean,
    val unbrokenFemaleOvernightAll7Days: Boolean,
    val rotationFullyCompliant: Boolean,
    val medicalAndHeatReady: Boolean,
    val programSplitConfigured: Boolean
)

data class Frontier44CoverageEvaluationKt(
    val chadAssignedCodes: List<String>,
    val peerAssignedCodes: List<String>,
    val openUnassignedCodes: List<String>,
    val coveredTotalCount: Int,
    val coveragePct: Int
)

data class CommissionerDegreeEvaluationKt(
    val unitsAtFivePlusContacts: Int,
    val basicTrained: Boolean,
    val yptCurrent: Boolean,
    val arrowheadPct: Int,
    val excellenceAwardPct: Int,
    val doctoratePct: Int
)

data class Troop377AdultRecognitionEvalKt(
    val roster: List<Troop377AdultTrainingRecordKt>,
    val safeguardingCurrentCount: Int,
    val fullyTrainedOutdoorCount: Int,
    val knotEligibleCount: Int
)

data class MultiFrameQrRelayBundleKt(
    val mode: String,
    val checksum: String,
    val rawPayloadJson: String,
    val frames: List<String>
)

data class ReassembledQrRelayResultKt(
    val complete: Boolean,
    val receivedFrames: Int,
    val totalFrames: Int,
    val checksumVerified: Boolean,
    val payloadJson: String,
    val errorNote: String
)

data class WorkspaceStorageHealthReportKt(
    val serializedBytes: Int,
    val firestoreHeadroomPct: Int,
    val schemaValid: Boolean,
    val allSixPortfolioUnitsPresent: Boolean,
    val anomalyNotes: List<String>,
    val isHealthy: Boolean
)

data class ConfidentialityFirewallAuditResultKt(
    val passed: Boolean,
    val surfacesCheckedCount: Int,
    val leaksDetected: List<String>,
    val checkedSurfaceLabels: List<String>
)

data class Policy2027Waves6To9RulingKt(
    val id: String,
    val domainBadge: String,
    val topicTitle: String,
    val verdictBadge: String,
    val ruleSummary: String,
    val fieldChecklist: List<String>,
    val citation: String
)

object FieldhouseSeason2Waves6To9Logic {

    val MY_SIX_PORTFOLIO_CODES: List<String> = listOf(
        "P-307F", "P-333F", "P-358B", "T-358B", "P-585F", "T-585F"
    )

    val HMSR_WEEK_DAYS: List<HmsrWeekDaySpecKt> = listOf(
        HmsrWeekDaySpecKt("sun", "Sun", "Sun — Check-In, Med Re-Check & Swim Tests"),
        HmsrWeekDaySpecKt("mon", "Mon", "Mon — Merit Badge & Trailblazer Kickoff"),
        HmsrWeekDaySpecKt("tue", "Tue", "Tue — Ranges, Aquatics & Patrol Inspection"),
        HmsrWeekDaySpecKt("wed", "Wed", "Wed — Campwide Games & OA Call-Out Night"),
        HmsrWeekDaySpecKt("thu", "Thu", "Thu — Mile Swim, Outpost & Leaders Dinner"),
        HmsrWeekDaySpecKt("fri", "Fri", "Fri — Family Night, Awards & Closing Campfire"),
        HmsrWeekDaySpecKt("sat", "Sat", "Sat — Site Sweep, Med Box Return & Checkout")
    )

    // =========================================================================
    // WAVE 6 (v6.1.0): CHARTERED PARTNER RELATIONS & COMMUNITY VISIBILITY
    // =========================================================================

    fun evaluatePortfolioCharterAndVisibility(
        state: FieldhouseState
    ): PortfolioCharterVisibilitySummaryKt {
        val s2w6 = state.season2Wave6Operations
        val rows = FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.map { spec ->
            val unit = state.units.firstOrNull { it.id == spec.unitId }
            val plan = s2w6.charterAndVisibilityByUnit[spec.unitId]
                ?: UnitCharterAndVisibilityPlanKt(unitId = spec.unitId)
            val signed = plan.charterAgreementSignedDate.isNotBlank()
            val facScore =
                (if (plan.primaryKeyholderAdult.isNotBlank()) 1 else 0) +
                (if (plan.backupKeyholderAdult.isNotBlank()) 1 else 0) +
                (if (plan.postMeetingRoomResetStandard) 1 else 0) +
                (if (plan.annualFacilityWalkthroughDone) 1 else 0)
            val visScore =
                (if (plan.beAScoutPinCoordinatesVerified) 1 else 0) +
                (if (plan.leadResponseOwnerAdult.isNotBlank()) 1 else 0) +
                (if (plan.googleMapsAndBulletinListed) 1 else 0) +
                (if (plan.localSocialVisibilityActive) 1 else 0)
            UnitCharterVisibilityRowEvaluationKt(
                unitId = spec.unitId,
                badgeLabel = spec.badgeLabel,
                charteredOrgName = unit?.charteredOrg?.trim()?.ifBlank { "Chartered Partner Unset" }
                    ?: "Chartered Partner Unset",
                plan = plan,
                charterAgreementSigned = signed,
                facilityStewardshipScore = facScore,
                visibilityScore = visScore,
                isFullyPartnerReady = signed && plan.corContactVerified && facScore >= 3 && visScore >= 3
            )
        }
        return PortfolioCharterVisibilitySummaryKt(
            rows = rows,
            charterAgreementsSignedCount = rows.count { it.charterAgreementSigned },
            facilityReadyUnitsCount = rows.count { it.facilityStewardshipScore >= 3 },
            visibilityReadyUnitsCount = rows.count { it.visibilityScore >= 3 }
        )
    }

    fun buildCharterPartnerAndVisibilityBriefText(
        state: FieldhouseState,
        scopedUnitId: String? = null
    ): String {
        val profile = state.profileOverride
        val summary = evaluatePortfolioCharterAndVisibility(state)
        val rows = if (scopedUnitId != null) {
            summary.rows.filter { it.unitId == scopedUnitId }
        } else {
            summary.rows
        }
        return buildString {
            appendLine("FRONTIER DISTRICT (05) — CHARTERED PARTNER, FACILITY STEWARDSHIP & VISIBILITY BRIEF")
            appendLine("Unit Commissioner: ${profile.name} (${profile.district}, ${profile.council})")
            appendLine("Charter Agreements Signed: ${summary.charterAgreementsSignedCount}/6 | Facility Stewardship Ready: ${summary.facilityReadyUnitsCount}/6 | BeAScout/Map Ready: ${summary.visibilityReadyUnitsCount}/6")
            appendLine()
            rows.forEach { r ->
                appendLine("• ${r.badgeLabel} (${r.charteredOrgName}) — ${if (r.isFullyPartnerReady) "Partner & Visibility Ready ✓" else "In Progress"}")
                appendLine("  - IH: ${r.plan.institutionalHeadName.ifBlank { "TBD" }} | COR Verified: ${if (r.plan.corContactVerified) "Yes" else "No"} | Agreement Signed: ${r.plan.charterAgreementSignedDate.ifBlank { "Pending" }}")
                appendLine("  - Facility & Keys (${r.facilityStewardshipScore}/4): Keyholders ${r.plan.primaryKeyholderAdult.ifBlank { "TBD" }} / ${r.plan.backupKeyholderAdult.ifBlank { "TBD" }} | Room Care: ${if (r.plan.postMeetingRoomResetStandard) "Verified" else "Pending"}")
                appendLine("  - Visibility (${r.visibilityScore}/4): BeAScout ${if (r.plan.beAScoutPinCoordinatesVerified) "✓" else "○"} | Lead Owner: ${r.plan.leadResponseOwnerAdult.ifBlank { "TBD" }} | Map/Bulletin ${if (r.plan.googleMapsAndBulletinListed) "✓" else "○"}")
            }
            appendLine()
            appendLine("(Sanitized partner stewardship summary — zero Youth PII & zero confidential coaching notes.)")
        }.trim()
    }

    fun evaluateDistrictFlyerDistribution(state: FieldhouseState): DistrictFlyerDistributionEvalKt {
        val channels = state.season2Wave6Operations.districtFlyerChannels
        return DistrictFlyerDistributionEvalKt(
            channels = channels,
            approvedCount = channels.count { it.eflyerApproved },
            distributedCount = channels.count { it.flyersDistributed },
            civicPostedCount = channels.count { it.civicBoardPosted }
        )
    }

    fun buildDistrictFlyerDistributionBriefText(state: FieldhouseState): String {
        val ev = evaluateDistrictFlyerDistribution(state)
        return buildString {
            appendLine("FRONTIER DISTRICT (05) — SCHOOL DISTRICT & COMMUNITY FLYER DISTRIBUTION MATRIX")
            appendLine("E-Flyers Approved: ${ev.approvedCount}/${ev.channels.size} | Distributed: ${ev.distributedCount}/${ev.channels.size} | Civic Boards Posted: ${ev.civicPostedCount}/${ev.channels.size}")
            appendLine()
            ev.channels.forEach { ch ->
                val lead = if (ch.leadVolunteer.isNotBlank()) " (Lead: ${ch.leadVolunteer})" else ""
                appendLine("• ${ch.schoolOrCommunityName}: Approved ${if (ch.eflyerApproved) "✓" else "○"} | Sent ${if (ch.flyersDistributed) "✓" else "○"} | Civic Board ${if (ch.civicBoardPosted) "✓" else "○"}$lead")
            }
        }.trim()
    }

    fun evaluateTroop377ScoutSundayPlan(state: FieldhouseState): Pair<Troop377ScoutSundayAndCharterPlanKt, Boolean> {
        val plan = state.season2Wave6Operations.troop377ScoutSundayPlan
        val ready = plan.eventDate.isNotBlank() &&
            plan.youthColorGuardAndGreetersCount >= 2 &&
            plan.youthImpactReportReady &&
            plan.pastorOrIhRecognitionReady
        return plan to ready
    }

    fun buildTroop377ScoutSundayBriefText(state: FieldhouseState): String {
        val (plan, ready) = evaluateTroop377ScoutSundayPlan(state)
        return buildString {
            appendLine("TROOP 377F — ${plan.eventMode.uppercase()} COORDINATOR BRIEF")
            appendLine("Status: ${if (ready) "PROGRAM READY ✓" else "PLANNING IN PROGRESS"} | Date: ${plan.eventDate.ifBlank { "TBD" }} | Adult Coordinator: ${plan.coordinatorAdult}")
            appendLine("• Youth Color Guard & Ushers/Greeters: ${plan.youthColorGuardAndGreetersCount}")
            appendLine("• Youth Annual Service & Impact Report Ready: ${if (plan.youthImpactReportReady) "Yes ✓" else "Pending"}")
            appendLine("• Chartered Partner / IH Recognition Certificate Ready: ${if (plan.pastorOrIhRecognitionReady) "Yes ✓" else "Pending"}")
            if (plan.programNotes.isNotBlank()) {
                appendLine("• Run-of-Service Notes: ${plan.programNotes}")
            }
        }.trim()
    }

    // =========================================================================
    // WAVE 7 (v6.2.0): HMSR SUMMER CAMP WEEKLONG OPERATIONS & HIGH-ADVENTURE
    // =========================================================================

    fun evaluateSixUnitSummerCampReadiness(state: FieldhouseState): SixUnitSummerCampSummaryKt {
        val s2w7 = state.season2Wave7Operations
        val rows = FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.map { spec ->
            val plan = s2w7.unitSummerCampByUnit[spec.unitId]
                ?: UnitSummerAndDayCampPlanKt(unitId = spec.unitId)
            val booked = plan.campDestination.isNotBlank() &&
                plan.depositSubmitted &&
                plan.campLeaderAdult.isNotBlank()
            UnitSummerCampRowEvalKt(
                unitId = spec.unitId,
                badgeLabel = spec.badgeLabel,
                program = spec.program,
                plan = plan,
                isCampBooked = booked
            )
        }
        return SixUnitSummerCampSummaryKt(
            rows = rows,
            bookedUnitsCount = rows.count { it.isCampBooked },
            totalEstimatedYouthCount = rows.sumOf { it.plan.estimatedYouthCount }
        )
    }

    fun buildSixUnitSummerCampBriefText(state: FieldhouseState): String {
        val ev = evaluateSixUnitSummerCampReadiness(state)
        return buildString {
            appendLine("FRONTIER DISTRICT (05) — 6-UNIT SUMMER RESIDENT & CUB DAY CAMP VERIFICATION")
            appendLine("Units Booked w/ Deposit & Camp Leader: ${ev.bookedUnitsCount}/6 | Aggregate Estimated Youth: ${ev.totalEstimatedYouthCount}")
            appendLine()
            ev.rows.forEach { r ->
                appendLine("• ${r.badgeLabel}: ${r.plan.campDestination.ifBlank { "Destination TBD" }} (${r.plan.campWeekDates.ifBlank { "Dates TBD" }}) | Youth: ${r.plan.estimatedYouthCount} | Deposit: ${if (r.plan.depositSubmitted) "Paid ✓" else "Pending"} | Lead: ${r.plan.campLeaderAdult.ifBlank { "TBD" }}")
            }
            appendLine()
            appendLine("(Aggregate counts only — zero Youth PII & zero confidential unit struggle notes.)")
        }.trim()
    }

    fun evaluateTroop377HmsrWeeklongOps(state: FieldhouseState): Troop377HmsrWeeklongEvaluationKt {
        val s2w7 = state.season2Wave7Operations
        val checkedDays = HMSR_WEEK_DAYS.count { d ->
            s2w7.hmsrDailyCheckIns[d.key]?.checkedIn == true
        }
        val needFemale = s2w7.hmsrMedicalAndHeatAudit.femaleYouthOvernightAttending

        val dayCov = HMSR_WEEK_DAYS.map { d ->
            val active = s2w7.hmsrAdultRotationShifts.filter {
                it.isRegistered21PlusYpt && it.coveredDays.contains(d.key)
            }
            val twoDeep = active.size
            val femCount = active.count { it.isFemale21Plus }
            HmsrWeeklongDayShiftCoverageKt(
                dayKey = d.key,
                shortLabel = d.shortLabel,
                twoDeep21PlusCount = twoDeep,
                female21PlusCount = femCount,
                dayPass = twoDeep >= 2 && (!needFemale || femCount >= 1)
            )
        }

        val unbroken2Deep = dayCov.all { it.twoDeep21PlusCount >= 2 }
        val unbrokenFem = !needFemale || dayCov.all { it.female21PlusCount >= 1 }
        val med = s2w7.hmsrMedicalAndHeatAudit
        val medReady = med.doubleLockedMedBoxVerified &&
            med.dailyHydrationAndHeatIndexChecked &&
            med.buddyBoardAndSiteFirstAidVerified

        return Troop377HmsrWeeklongEvaluationKt(
            checkedInDaysCount = checkedDays,
            dayCoverage = dayCov,
            unbrokenTwoDeepAll7Days = unbroken2Deep,
            unbrokenFemaleOvernightAll7Days = unbrokenFem,
            rotationFullyCompliant = unbroken2Deep && unbrokenFem,
            medicalAndHeatReady = medReady,
            programSplitConfigured = (med.trailblazerFirstYearCount + med.olderHighAdventureCount) > 0
        )
    }

    fun buildTroop377HmsrWeeklongBriefText(state: FieldhouseState): String {
        val s2w7 = state.season2Wave7Operations
        val ev = evaluateTroop377HmsrWeeklongOps(state)
        val med = s2w7.hmsrMedicalAndHeatAudit
        return buildString {
            appendLine("TROOP 377F — HAWK MOUNTAIN SCOUT RESERVATION (HMSR) WEEKLONG LEADER BRIEF")
            appendLine("Daily Leader Check-Ins: ${ev.checkedInDaysCount}/7 | Unbroken 7-Day GTSS Two-Deep Rotation: ${if (ev.rotationFullyCompliant) "VERIFIED ✓" else "GAP DETECTED — CHECK SHIFTS"}")
            appendLine("• Health Lodge Re-Check Count: ${med.sundayMedicalRecheckCount} | Double-Locked Med Box: ${if (med.doubleLockedMedBoxVerified) "Verified ✓" else "Pending"} | Hydration & Heat-Safety Station: ${if (med.dailyHydrationAndHeatIndexChecked) "Verified ✓" else "Pending"}")
            appendLine("• Program Cohorts: Trailblazer / First-Year (${med.trailblazerFirstYearCount}, Mentor: ${med.trailblazerMentorAdult.ifBlank { "TBD" }}) | Older High-Adventure (${med.olderHighAdventureCount}, Mentor: ${med.highAdventureMentorAdult.ifBlank { "TBD" }})")
            appendLine("• Day-by-Day 21+ Coverage (Sun–Sat): " + ev.dayCoverage.joinToString(" | ") { d ->
                "${d.shortLabel}: ${d.twoDeep21PlusCount} (F:${d.female21PlusCount}) ${if (d.dayPass) "✓" else "⚠"}"
            })
            if (med.afternoonPatrolProjectNote.isNotBlank()) {
                appendLine("• Afternoon Patrol Project: ${med.afternoonPatrolProjectNote}")
            }
            appendLine("(Aggregate counts only — zero Youth PII.)")
        }.trim()
    }

    // =========================================================================
    // WAVE 8 (v6.3.0): COMMISSIONER COVERAGE HEATMAP & RECOGNITION PIPELINE
    // =========================================================================

    fun evaluateFrontier44CommissionerCoverage(state: FieldhouseState): Frontier44CoverageEvaluationKt {
        val mySixSet = MY_SIX_PORTFOLIO_CODES.toSet()
        val peerSet = state.season2Wave8Operations.peerUcAssignedUnitCodes
            .map { it.trim().uppercase() }
            .filter { !mySixSet.contains(it) }
            .toSet()
        val chadCodes = FieldhouseWave9Logic.FRONTIER_44_UNIT_CODES.filter { mySixSet.contains(it) }
        val peerCodes = FieldhouseWave9Logic.FRONTIER_44_UNIT_CODES.filter { peerSet.contains(it) }
        val openCodes = FieldhouseWave9Logic.FRONTIER_44_UNIT_CODES.filter {
            !mySixSet.contains(it) && !peerSet.contains(it)
        }
        val covered = chadCodes.size + peerCodes.size
        val pct = ((covered.toDouble() / FieldhouseWave9Logic.FRONTIER_44_UNIT_CODES.size) * 100.0).roundToInt()
        return Frontier44CoverageEvaluationKt(
            chadAssignedCodes = chadCodes,
            peerAssignedCodes = peerCodes,
            openUnassignedCodes = openCodes,
            coveredTotalCount = covered,
            coveragePct = pct
        )
    }

    fun buildFrontier44CoverageHeatmapText(state: FieldhouseState): String {
        val ev = evaluateFrontier44CommissionerCoverage(state)
        return buildString {
            appendLine("FRONTIER DISTRICT (05) — 44-UNIT COMMISSIONER COVERAGE HEATMAP (FOR DC ANDY RIMBY)")
            appendLine("Total Covered Units: ${ev.coveredTotalCount}/44 (${ev.coveragePct}%) | Chad Geist Portfolio: ${ev.chadAssignedCodes.size} | Peer UCs: ${ev.peerAssignedCodes.size} | Open Units Needing UC: ${ev.openUnassignedCodes.size}")
            appendLine()
            appendLine("• Chad Geist (6 Units): ${ev.chadAssignedCodes.joinToString(", ")}")
            appendLine("• Peer UCs (${ev.peerAssignedCodes.size}): ${if (ev.peerAssignedCodes.isNotEmpty()) ev.peerAssignedCodes.joinToString(", ") else "None marked yet"}")
            appendLine("• Open / Unassigned Frontier Units (${ev.openUnassignedCodes.size}): ${if (ev.openUnassignedCodes.isNotEmpty()) ev.openUnassignedCodes.joinToString(", ") else "100% District Coverage!"}")
        }.trim()
    }

    fun buildSanitizedPeerUcHandoffBriefText(
        state: FieldhouseState,
        unitId: String? = null
    ): String {
        val s2w8 = state.season2Wave8Operations
        val targetId = unitId ?: s2w8.peerHandoffSelectedUnitId
        val spec = FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.firstOrNull { it.unitId == targetId }
            ?: FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.first()
        val unit = state.units.firstOrNull { it.id == spec.unitId }
        val profile = state.profileOverride

        val latest = state.contacts
            .filter { c ->
                c.unitId == spec.unitId ||
                    (unit?.pairedGroup == "358" && c.unitId == "paired-358") ||
                    (unit?.pairedGroup == "585" && c.unitId == "paired-585")
            }
            .maxByOrNull { it.contactDate }

        val leadersSummary = unit?.leaders
            ?.filter { it.name.isNotBlank() }
            ?.joinToString(" | ") { "${it.role}: ${it.name}" }
            ?.ifBlank { "Key-3 contacts not entered yet" }
            ?: "Key-3 contacts not entered yet"

        return buildString {
            appendLine("FRONTIER DISTRICT (05) — SANITIZED PEER-UC CO-VISIT / HANDOFF BRIEF (${spec.badgeLabel})")
            appendLine("From UC: ${profile.name} -> Co-Visit / Coverage UC: ${s2w8.peerCoVisitCommissionerName.ifBlank { "Frontier Commissioner Colleague" }}")
            appendLine("• Unit: ${spec.badgeLabel} (${unit?.charteredOrg?.ifBlank { "Chartered Partner TBD" } ?: "Chartered Partner TBD"})")
            appendLine("• Meeting Cadence & Venue: ${unit?.meetingNight?.ifBlank { "Night TBD" } ?: "Night TBD"} • ${unit?.meetingLocation?.ifBlank { "Location TBD" } ?: "Location TBD"}")
            appendLine("• Key-3 Roster: $leadersSummary")
            appendLine("• Official my.scouting Metrics: ${unit?.unitMetrics?.compactSummary() ?: "— (0/6)"}")
            appendLine("• Latest Logged Contact: ${if (latest != null) "${latest.contactDate} (${latest.contactFormat}) — Goal: ${latest.collaborativeGoals.ifBlank { "Seasonal check-in" }}" else "No visits logged yet"}")
            appendLine()
            appendLine("(Sanitized Peer-UC Handoff — private unit struggle notes & Youth PII strictly excluded.)")
        }.trim()
    }

    fun evaluateCommissionerDegreeAndExcellence(
        state: FieldhouseState,
        todayIso: String = LocalDate.now().toString()
    ): CommissionerDegreeEvaluationKt {
        val s2w8 = state.season2Wave8Operations
        val rec = state.commissionerRecognition
        val refYear = todayIso.take(4)

        var unitsAt5 = 0
        for (spec in FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS) {
            val unit = state.units.firstOrNull { it.id == spec.unitId }
            val cnt = state.contacts.count { c ->
                c.contactDate.startsWith(refYear) &&
                    (c.unitId == spec.unitId ||
                        (unit?.pairedGroup == "358" && c.unitId == "paired-358") ||
                        (unit?.pairedGroup == "585" && c.unitId == "paired-585"))
            }
            if (cnt >= (unit?.annualTargetContacts ?: 5)) unitsAt5 += 1
        }

        val basic = rec.basicTrainingCompletedDate.isNotBlank()
        val ypt = rec.yptExpirationDate.isNotBlank()
        val rt = rec.roundtablesAttendedThisYear
        val ce = rec.continuingEdDate.isNotBlank()

        val arrowChecks =
            (if (ypt) 1 else 0) +
            (if (basic) 1 else 0) +
            (if (unitsAt5 >= 3) 1 else 0) +
            (if (rt >= 6) 1 else 0)
        val excChecks =
            (if (ypt) 1 else 0) +
            (if (basic) 1 else 0) +
            (if (ce) 1 else 0) +
            (if (unitsAt5 == 6) 1 else 0) +
            (if (rt >= 8) 1 else 0)
        val docChecks =
            (if (basic) 1 else 0) +
            (if (ce) 1 else 0) +
            (if (s2w8.commissionerDegreePlan.mastersTrackCompleted) 1 else 0) +
            (if (s2w8.commissionerDegreePlan.doctorateProjectOrThesisTopic.isNotBlank()) 1 else 0) +
            (if (s2w8.commissionerDegreePlan.serviceStartDate.isNotBlank()) 1 else 0)

        return CommissionerDegreeEvaluationKt(
            unitsAtFivePlusContacts = unitsAt5,
            basicTrained = basic,
            yptCurrent = ypt,
            arrowheadPct = ((arrowChecks / 4.0) * 100.0).roundToInt(),
            excellenceAwardPct = ((excChecks / 5.0) * 100.0).roundToInt(),
            doctoratePct = ((docChecks / 5.0) * 100.0).roundToInt()
        )
    }

    fun buildCommissionerDegreeSummaryText(
        state: FieldhouseState,
        todayIso: String = LocalDate.now().toString()
    ): String {
        val profile = state.profileOverride
        val deg = state.season2Wave8Operations.commissionerDegreePlan
        val ev = evaluateCommissionerDegreeAndExcellence(state, todayIso)
        return buildString {
            appendLine("FRONTIER DISTRICT (05) — COMMISSIONER RECOGNITION & DOCTORATE MILESTONE AUDIT")
            appendLine("Commissioner: ${profile.name} (BSA ID: ${profile.bsaId}) | Advisor: ${deg.doctorateAdvisorAdult}")
            appendLine("• Arrowhead Honor Readiness: ${ev.arrowheadPct}%")
            appendLine("• Award of Excellence in Unit Service: ${ev.excellenceAwardPct}% (${ev.unitsAtFivePlusContacts}/6 units at 5+ logged contacts)")
            appendLine("• Doctorate of Commissioner Science Track: ${ev.doctoratePct}% (Thesis/Project: ${deg.doctorateProjectOrThesisTopic.ifBlank { "TBD" }})")
        }.trim()
    }

    fun buildDistrictAwardOfMeritWorksheetText(state: FieldhouseState): String {
        val nom = state.season2Wave8Operations.districtMeritNomination
        return buildString {
            appendLine("FRONTIER DISTRICT (05) — VOLUNTEER APPRECIATION & DISTRICT AWARD OF MERIT WORKSHEET")
            appendLine("Adult Nominee: ${nom.nomineeAdultName.ifBlank { "TBD" }} (${nom.nomineeRoleAndUnitCode.ifBlank { "Role/Unit TBD" }})")
            appendLine("Scouting Tenure: ${nom.scoutingTenureYears} yr(s) | Seconding Endorsements Ready: ${if (nom.secondingEndorsementsReady) "Yes ✓" else "In Progress"}")
            appendLine("• Noteworthy Frontier District Service: ${nom.noteworthyDistrictServiceNote.ifBlank { "Pending notes" }}")
            appendLine("• Community & Civic Service Outside Scouting: ${nom.communityServiceNote.ifBlank { "Pending notes" }}")
        }.trim()
    }

    fun evaluateTroop377AdultRecognition(state: FieldhouseState): Troop377AdultRecognitionEvalKt {
        val roster = state.season2Wave8Operations.troop377AdultRecognitionRoster
        return Troop377AdultRecognitionEvalKt(
            roster = roster,
            safeguardingCurrentCount = roster.count { it.safeguardingCurrent },
            fullyTrainedOutdoorCount = roster.count {
                it.safeguardingCurrent && it.positionSpecificTrained && it.iolsOutdoorTrained
            },
            knotEligibleCount = roster.count { it.woodBadgeOrKnotEligible }
        )
    }

    fun buildTroop377AdultRecognitionBriefText(state: FieldhouseState): String {
        val ev = evaluateTroop377AdultRecognition(state)
        return buildString {
            appendLine("TROOP 377F — ADULT ASM & COMMITTEE TRAINING & RECOGNITION ROSTER")
            appendLine("SAFEguarding Current: ${ev.safeguardingCurrentCount}/${ev.roster.size} | Full Position + IOLS Trained: ${ev.fullyTrainedOutdoorCount}/${ev.roster.size} | Training Knot / WB Eligible: ${ev.knotEligibleCount}")
            appendLine()
            ev.roster.forEach { r ->
                val knot = if (r.woodBadgeOrKnotEligible) " ★ Knot/WB Ready" else ""
                appendLine("• ${r.adultName} (${r.roleLabel}): SAFEguarding ${if (r.safeguardingCurrent) "✓" else "○"} | Position ${if (r.positionSpecificTrained) "✓" else "○"} | IOLS ${if (r.iolsOutdoorTrained) "✓" else "○"}$knot")
            }
        }.trim()
    }

    // =========================================================================
    // WAVE 9 (v6.4.0): OFFLINE QR MULTI-FRAME RELAY, SELF-HEALER & FIREWALL
    // =========================================================================

    fun appendRecentFieldEditLog(
        prev: Season2Wave9OperationsStateKt,
        summaryLabel: String,
        nowIso: String = Instant.now().toString()
    ): Season2Wave9OperationsStateKt {
        val entry = RecentFieldEditLogEntryKt(
            id = "edit-${System.currentTimeMillis()}",
            timestampIso = nowIso,
            summaryLabel = summaryLabel.trim().ifBlank { "Workspace updated" }
        )
        return prev.copy(
            recentEditHistory = (listOf(entry) + prev.recentEditHistory).take(5)
        )
    }

    private fun computeSimpleHexChecksum(text: String): String {
        var h = 2166136261L
        for (ch in text) {
            h = h xor ch.code.toLong()
            h = (h * 16777619L) and 0xFFFFFFFFL
        }
        return h.toString(16).uppercase().padStart(8, '0')
    }

    fun buildMultiFrameOfflineQrRelay(
        state: FieldhouseState,
        mode: String = state.season2Wave9Operations.qrRelayPacketMode,
        maxChunkChars: Int = 220
    ): MultiFrameQrRelayBundleKt {
        val safeMode = when (mode) {
            "klondike-scores", "six-unit-matrix" -> mode
            else -> "rt-rollcall"
        }
        val payloadObj = JSONObject()
        when (safeMode) {
            "rt-rollcall" -> {
                payloadObj.put("kind", "rt-rollcall")
                payloadObj.put("date", state.roundtable.nextMeetingDate)
                payloadObj.put("venue", state.roundtable.location.ifBlank { FieldhouseSeedAndCodec.DEFAULT_FRONTIER_RT_VENUE })
                payloadObj.put("theme", state.roundtable.workshopMonthTheme)
                payloadObj.put("presentCodes", JSONArray(state.districtOpsV410.rtPresentUnitCodes))
            }
            "klondike-scores" -> {
                payloadObj.put("kind", "klondike-scores")
                payloadObj.put("activeStation", state.stationJudge.activeStationName)
                payloadObj.put("entries", JSONArray().apply {
                    state.stationJudge.entries.forEach { e ->
                        put(JSONObject().apply {
                            put("p", e.unitAndPatrolName)
                            put("pm", e.patrolMethodScore)
                            put("ts", e.technicalSkillScore)
                            put("sp", e.scoutSpiritScore)
                            put("sg", e.safetyGearScore)
                        })
                    }
                })
            }
            else -> {
                payloadObj.put("kind", "six-unit-matrix")
                payloadObj.put("units", JSONArray().apply {
                    FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.forEach { spec ->
                        val u = state.units.firstOrNull { it.id == spec.unitId }
                        put(JSONObject().apply {
                            put("code", spec.badgeLabel)
                            put("night", u?.meetingNight ?: "")
                            put("metrics", u?.unitMetrics?.compactSummary() ?: "— (0/6)")
                        })
                    }
                })
            }
        }

        val rawJson = payloadObj.toString()
        val checksum = computeSimpleHexChecksum(rawJson)
        val step = maxOf(80, maxChunkChars)
        val chunks = rawJson.chunked(step).ifEmpty { listOf("{}") }
        val total = chunks.size
        val frames = chunks.mapIndexed { idx, chunk ->
            "FFH2|${idx + 1}/$total|$checksum|$chunk"
        }
        return MultiFrameQrRelayBundleKt(
            mode = safeMode,
            checksum = checksum,
            rawPayloadJson = rawJson,
            frames = frames
        )
    }

    fun reassembleMultiFrameOfflineQrRelay(rawFramesInput: String): ReassembledQrRelayResultKt {
        val lines = rawFramesInput
            .lineSequence()
            .map { it.trim() }
            .filter { it.startsWith("FFH2|") }
            .toList()
        if (lines.isEmpty()) {
            return ReassembledQrRelayResultKt(
                complete = false,
                receivedFrames = 0,
                totalFrames = 0,
                checksumVerified = false,
                payloadJson = "",
                errorNote = "No FFH2| QR relay frames pasted yet."
            )
        }

        var expectedTotal = 0
        var expectedChecksum = ""
        val partMap = LinkedHashMap<Int, String>()

        for (line in lines) {
            val b1 = line.indexOf('|')
            val b2 = if (b1 >= 0) line.indexOf('|', b1 + 1) else -1
            val b3 = if (b2 >= 0) line.indexOf('|', b2 + 1) else -1
            if (b1 < 0 || b2 < 0 || b3 < 0) continue

            val frac = line.substring(b1 + 1, b2).split("/")
            if (frac.size != 2) continue
            val idx = frac[0].toIntOrNull() ?: continue
            val tot = frac[1].toIntOrNull() ?: continue
            if (idx < 1 || tot < 1) continue

            val hash = line.substring(b2 + 1, b3)
            val body = line.substring(b3 + 1)
            if (expectedTotal == 0) {
                expectedTotal = tot
                expectedChecksum = hash
            } else if (tot != expectedTotal || hash != expectedChecksum) {
                return ReassembledQrRelayResultKt(
                    complete = false,
                    receivedFrames = partMap.size,
                    totalFrames = expectedTotal,
                    checksumVerified = false,
                    payloadJson = "",
                    errorNote = "Mixed packet hashes detected — clear and scan frames from a single QR stream."
                )
            }
            partMap[idx] = body
        }

        if (partMap.size < expectedTotal) {
            return ReassembledQrRelayResultKt(
                complete = false,
                receivedFrames = partMap.size,
                totalFrames = expectedTotal,
                checksumVerified = false,
                payloadJson = "",
                errorNote = "Collected ${partMap.size}/$expectedTotal frames — scan remaining ${expectedTotal - partMap.size} frame(s)."
            )
        }

        val joined = (1..expectedTotal).joinToString("") { partMap[it] ?: "" }
        val ok = computeSimpleHexChecksum(joined) == expectedChecksum
        return ReassembledQrRelayResultKt(
            complete = ok,
            receivedFrames = partMap.size,
            totalFrames = expectedTotal,
            checksumVerified = ok,
            payloadJson = if (ok) joined else "",
            errorNote = if (ok) "" else "Checksum mismatch on reassembled payload."
        )
    }

    fun evaluateStorageHealthAndIntegrity(state: FieldhouseState): WorkspaceStorageHealthReportKt {
        val serialized = FieldhouseSeedAndCodec.encodeToJson(state)
        val bytes = serialized.length
        val headroom = maxOf(0, (((240000.0 - bytes) / 240000.0) * 100.0).roundToInt())
        val notes = mutableListOf<String>()

        val schemaOk = state.schemaVersion >= 3
        if (!schemaOk) notes.add("Legacy schemaVersion (${state.schemaVersion}) needs upgrade to 3.")

        val presentIds = state.units.map { it.id }.toSet()
        val missing = FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.filter { !presentIds.contains(it.unitId) }
        val allSixPresent = missing.isEmpty()
        if (!allSixPresent) {
            notes.add("Missing portfolio unit slot(s): ${missing.joinToString(", ") { it.badgeLabel }}")
        }

        if (state.units.any { it.youthMemberCount < 0 }) {
            notes.add("Negative youthMemberCount detected on one or more units.")
        }
        val dyo = state.droppedYouthOutreach
        if (dyo.activePaidRenewalNeedsSync < 0 ||
            dyo.confirmedSteppingBackOrMoved < 0 ||
            dyo.bouncedEmailsForPhoneText < 0 ||
            dyo.awaitingReply < 0
        ) {
            notes.add("Negative dropped-youth counter detected.")
        }
        if (state.updatedAt.isBlank()) {
            notes.add("Invalid workspace updatedAt timestamp.")
        }

        return WorkspaceStorageHealthReportKt(
            serializedBytes = bytes,
            firestoreHeadroomPct = headroom,
            schemaValid = schemaOk,
            allSixPortfolioUnitsPresent = allSixPresent,
            anomalyNotes = notes,
            isHealthy = notes.isEmpty()
        )
    }

    fun runAutomaticWorkspaceSelfHealer(state: FieldhouseState): Pair<FieldhouseState, Int> {
        var repairs = 0
        val nowIso = Instant.now().toString()
        val seedById = FieldhouseSeedAndCodec.createSeedState().units.associateBy { it.id }
        val unitById = state.units.associateBy { it.id }

        val healedUnits = FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.map { spec ->
            val existing = unitById[spec.unitId]
            if (existing == null) {
                repairs += 1
                seedById[spec.unitId]!!
            } else if (existing.youthMemberCount < 0 || existing.annualTargetContacts < 1) {
                repairs += 1
                existing.copy(
                    youthMemberCount = maxOf(0, existing.youthMemberCount),
                    annualTargetContacts = maxOf(1, existing.annualTargetContacts)
                )
            } else {
                existing
            }
        }

        val dyo = state.droppedYouthOutreach
        val healedDyo = dyo.copy(
            activePaidRenewalNeedsSync = maxOf(0, dyo.activePaidRenewalNeedsSync),
            confirmedSteppingBackOrMoved = maxOf(0, dyo.confirmedSteppingBackOrMoved),
            bouncedEmailsForPhoneText = maxOf(0, dyo.bouncedEmailsForPhoneText),
            awaitingReply = maxOf(0, dyo.awaitingReply)
        )
        if (healedDyo != dyo) repairs += 1

        val nextSchema = maxOf(3, state.schemaVersion)
        if (nextSchema != state.schemaVersion) repairs += 1
        if (state.updatedAt.isBlank()) repairs += 1

        val healed = state.copy(
            schemaVersion = nextSchema,
            units = healedUnits,
            droppedYouthOutreach = healedDyo,
            season2Wave9Operations = state.season2Wave9Operations.copy(lastSelfHealIso = nowIso),
            updatedAt = nowIso
        )
        return healed to repairs
    }

    fun buildSelectiveRoleExportJson(
        state: FieldhouseState,
        roleScope: String,
        includeConfidentialNotes: Boolean = false
    ): String {
        val root = JSONObject()
        root.put("exportKind", "frontier-fieldhouse-role-slice")
        root.put("roleScope", roleScope)
        root.put("exportedAt", Instant.now().toString())
        root.put("scouter", state.profileOverride.name)
        root.put("confidentialIncluded", includeConfidentialNotes)

        when (roleScope) {
            "roundtable" -> {
                root.put("roundtable", JSONObject().apply {
                    put("nextMeetingDate", state.roundtable.nextMeetingDate)
                    put("location", state.roundtable.location)
                    put("workshopMonthTheme", state.roundtable.workshopMonthTheme)
                    put("workshopBreakoutTopic", state.roundtable.workshopBreakoutTopic)
                    put("commissionerPrivateNotes", if (includeConfidentialNotes) state.roundtable.commissionerPrivateNotes else "")
                })
                root.put("rtPresentUnitCodes", JSONArray(state.districtOpsV410.rtPresentUnitCodes))
                root.put("peerUcAssignedUnitCodes", JSONArray(state.season2Wave8Operations.peerUcAssignedUnitCodes))
                root.put("rtCompletedLessonsCount", state.season2Wave13Operations.completedLessonKeys.size)
            }
            "troop377" -> {
                root.put("hmsrCampDates", state.hmsrCamp.campDatesLabel)
                root.put("hmsrYouthAttendingCount", state.hmsrCamp.youthAttendingCount)
                root.put("scoutSundayMode", state.season2Wave6Operations.troop377ScoutSundayPlan.eventMode)
                root.put("scoutSundayDate", state.season2Wave6Operations.troop377ScoutSundayPlan.eventDate)
                root.put("adultRecognitionCount", state.season2Wave8Operations.troop377AdultRecognitionRoster.size)
                root.put("fundraiserLedgerCount", state.season2Wave14Operations.campaignRows.size)
                root.put("sponsorsTrackedCount", state.season2Wave14Operations.sponsorStewardshipRows.size)
            }
            else -> {
                root.put("units", JSONArray().apply {
                    state.units.forEach { u ->
                        put(JSONObject().apply {
                            put("id", u.id)
                            put("name", u.name)
                            put("charteredOrg", u.charteredOrg)
                            put("meetingNight", u.meetingNight)
                            put("meetingLocation", u.meetingLocation)
                            put("metrics", u.unitMetrics.compactSummary())
                            put("confidentialCoachingNote", if (includeConfidentialNotes) u.confidentialCoachingNote else "")
                        })
                    }
                })
                root.put("contactsCount", state.contacts.size)
            }
        }
        return root.toString(2)
    }

    fun runConfidentialityFirewallLiveAudit(
        state: FieldhouseState,
        today: LocalDate = LocalDate.now()
    ): ConfidentialityFirewallAuditResultKt {
        val unitCanary = "__CANARY_UNIT_CONFIDENTIAL_DO_NOT_LEAK_991__"
        val rtCanary = "__CANARY_RT_PRIVATE_NOTE_DO_NOT_LEAK_992__"

        val liveSecrets = (
            state.units.map { it.confidentialCoachingNote.trim() } +
                listOf(state.roundtable.commissionerPrivateNotes.trim())
            ).filter { it.length >= 6 }

        val canaryState = state.copy(
            units = state.units.mapIndexed { idx, u ->
                if (idx == 0) u.copy(confidentialCoachingNote = unitCanary) else u
            },
            roundtable = state.roundtable.copy(commissionerPrivateNotes = rtCanary)
        )

        val surfaces = listOf(
            "Chartered Partner & Visibility Brief" to buildCharterPartnerAndVisibilityBriefText(canaryState),
            "6-Unit Summer & Day Camp Brief" to buildSixUnitSummerCampBriefText(canaryState),
            "Sanitized Peer-UC Co-Visit Brief" to buildSanitizedPeerUcHandoffBriefText(canaryState, "pack-307"),
            "Smart Coaching Prep Sheet" to FieldhouseSeason2Wave5Logic.buildSmartCoachingPrepBriefText(canaryState, null, today),
            "14-Day Cross-Role Gameplan" to FieldhouseSeason2Wave5Logic.buildPriorityInboxGameplanText(canaryState, today),
            "Troop Patrol Method & Pack Den Onboarding Briefs" to (
                FieldhouseSeason2Waves11To14Logic.buildTroopPlcCoachingBriefText(canaryState) + "\n" +
                    FieldhouseSeason2Waves11To14Logic.buildPackDenOnboardingBriefText(canaryState)
                ),
            "Oley RT Facilitation & Troop 377F Fundraising Briefs" to (
                FieldhouseSeason2Waves11To14Logic.buildOleyRtFacilitationPacketText(canaryState, today) + "\n" +
                    FieldhouseSeason2Waves11To14Logic.buildTroop377FundraiserAndStewardshipBriefText(canaryState)
                ),
            "Multi-Frame QR Relay & Sanitized Role Exports" to (
                buildMultiFrameOfflineQrRelay(canaryState, "six-unit-matrix").rawPayloadJson + "\n" +
                    buildSelectiveRoleExportJson(canaryState, "units", false) + "\n" +
                    buildSelectiveRoleExportJson(canaryState, "roundtable", false)
                )
        )

        val leaks = mutableListOf<String>()
        for ((label, out) in surfaces) {
            if (out.contains(unitCanary) || out.contains(rtCanary)) {
                leaks.add("$label: leaked confidential canary")
            }
            for (sec in liveSecrets) {
                if (out.contains(sec)) {
                    leaks.add("$label: leaked live confidential note")
                }
            }
        }

        return ConfidentialityFirewallAuditResultKt(
            passed = leaks.isEmpty(),
            surfacesCheckedCount = surfaces.size,
            leaksDetected = leaks,
            checkedSurfaceLabels = surfaces.map { it.first }
        )
    }

    // =========================================================================
    // WAVES 6–9 2027 POLICY REFEREE RULINGS
    // =========================================================================

    val GOVERNANCE_CAMP_ADULT_DIGITAL_2027_RULINGS: List<Policy2027Waves6To9RulingKt> = listOf(
        Policy2027Waves6To9RulingKt(
            id = "charter-cor-ih-agreement-2027",
            domainBadge = "Charter & Facility",
            topicTitle = "Annual Charter Agreement, IH & COR Authority",
            verdictBadge = "REQUIRED ANNUALLY",
            ruleSummary = "Every Chartered Organization executes the Annual Charter Agreement through its Institutional Head (IH) and appoints a Chartered Organization Representative (COR) who approves all adult leaders.",
            fieldChecklist = listOf(
                "IH (or COR delegated in writing) signs the Annual Charter Agreement before renewal cutoff.",
                "COR & Committee Chair approve every adult registration; no adult serves before active registration & current SAFEguarding.",
                "COR may dual-register as Committee Chair or Committee Member within the same Chartered Organization."
            ),
            citation = "Scouting America Rules & Regulations — Chartered Organizations & Annual Agreement (2027)"
        ),
        Policy2027Waves6To9RulingKt(
            id = "coi-facility-insurance-2027",
            domainBadge = "Charter & Facility",
            topicTitle = "Certificates of Insurance (COI) & Hold-Harmless Contracts",
            verdictBadge = "COUNCIL SIGNS CONTRACTS",
            ruleSummary = "Unit volunteers must never sign facility leases or hold-harmless indemnity clauses personally; submit COI requests and facility contracts through Hawk Mountain Council.",
            fieldChecklist = listOf(
                "Request Certificates of Insurance (COI) via Hawk Mountain Council service center 2–3 weeks before events.",
                "Scouting general liability covers official Scouting activities; vehicle owners provide primary auto liability first.",
                "Leave borrowed halls, churches, and campsites cleaner than found after every meeting."
            ),
            citation = "2027 Guide to Safe Scouting — Insurance & Facility Contracts"
        ),
        Policy2027Waves6To9RulingKt(
            id = "resident-camp-part-c-72hr-2027",
            domainBadge = "Resident Camp & Part C",
            topicTitle = "Resident Camp >72-Hour AHMR Part C Physician Exam",
            verdictBadge = "MANDATORY >72 HOURS",
            ruleSummary = "Any campout, HMSR summer camp week, or trek exceeding 72 cumulative hours requires Annual Health & Medical Record Parts A, B, AND Part C signed by a certified licensed health-care provider within 12 months.",
            fieldChecklist = listOf(
                "School sports physicals cannot substitute for the official Scouting America AHMR Part C form.",
                "Applies equally to all attending youth AND all attending adults staying >72 cumulative hours.",
                "Store physical paper copies in a locked/private unit medical binder (never post youth medical PII publicly)."
            ),
            citation = "2027 Guide to Safe Scouting — Medical Information & First Aid (AHMR Parts A/B/C)"
        ),
        Policy2027Waves6To9RulingKt(
            id = "high-adventure-age-med-lockbox-2027",
            domainBadge = "Resident Camp & Part C",
            topicTitle = "High-Adventure Age Minimums & Camp Medication Lockbox",
            verdictBadge = "AGE 13/14+ & LOCKED MEDS",
            ruleSummary = "National/council high-adventure treks require program age minimums (typically 13+ or 14+ by departure date), and prescription medications at resident camp must be secured per council/camp lockbox policy except emergency rescue inhalers/epinephrine.",
            fieldChecklist = listOf(
                "Verify age-appropriate guidelines before signing youth up for COPE, climbing, ATV, or backcountry treks.",
                "Keep life-saving rescue meds (EpiPen, rescue inhaler) immediately accessible while locking controlled meds.",
                "Enforce hydration breaks and buddy checks during high heat-index afternoons at HMSR."
            ),
            citation = "2027 Guide to Safe Scouting — Age-Appropriate Guidelines & Medication Administration"
        ),
        Policy2027Waves6To9RulingKt(
            id = "multiple-registration-and-91u-2027",
            domainBadge = "Adult Reg & 91U",
            topicTitle = "Multiple Adult Registration (\$0 Duplicate Fee) & Unit Scouter Reserve (91U)",
            verdictBadge = "COUNTS FOR TWO-DEEP (21+)",
            ruleSummary = "An adult with an active paid primary Scouting registration may multiple-register in additional unit/district roles without paying a duplicate national fee; Unit Scouter Reserve (91U) is a registered unit role that counts toward 21+ two-deep leadership when YPT/SAFEguarding is current.",
            fieldChecklist = listOf(
                "Verify active registration on official my.scouting roster (Dec 31, 2026 grace periods ended; active registration required Jan 1, 2027).",
                "Unit Scouter Reserve (91U) requires COR approval and current SAFEguarding Youth training.",
                "Merit Badge Counselor-only (position code 42) is a district/council role and NEVER counts toward unit two-deep leadership."
            ),
            citation = "Scouting America 2027 Registration Guidebook & Early-2027 GTSS Leadership Requirements"
        ),
        Policy2027Waves6To9RulingKt(
            id = "digital-two-deep-texting-social-2027",
            domainBadge = "Digital Two-Deep",
            topicTitle = "No 1-on-1 Electronic Comms, Texting & Youth Digital Privacy",
            verdictBadge = "COPY PARENT OR 2ND ADULT",
            ruleSummary = "Private one-on-one electronic communication (SMS text, direct message, email, phone call, Discord, Band, or social app) between any adult leader and a youth is strictly prohibited.",
            fieldChecklist = listOf(
                "Always include the Scout's parent/guardian or a second registered adult leader on every text, email, or DM.",
                "Do not post youth full names alongside photos or live camp GPS coordinates on public social pages.",
                "Honor family photo/media opt-outs and moderate official unit group chats with two-deep adult visibility."
            ),
            citation = "2027 Barriers to Abuse / SAFEguarding Youth — Digital & Social Media Policy"
        )
    )

    fun formatPolicy2027Waves6To9ShareText(ruling: Policy2027Waves6To9RulingKt): String {
        return buildString {
            appendLine("2027 SCOUTING AMERICA POLICY REFEREE — ${ruling.topicTitle.uppercase()}")
            appendLine("Verdict: ${ruling.verdictBadge} (${ruling.domainBadge})")
            appendLine(ruling.ruleSummary)
            ruling.fieldChecklist.forEach { appendLine("• $it") }
            append("Citation: ${ruling.citation}")
        }.trim()
    }
}
