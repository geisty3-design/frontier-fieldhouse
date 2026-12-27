package com.chadgeist.frontierfieldhouse.util

import com.chadgeist.frontierfieldhouse.model.*
import java.time.LocalDate
import kotlin.math.roundToInt

data class PairedCharterFamilyModelKt(
    val familyKey: String, // "358" | "585"
    val familyBadge: String,
    val pack: FrontierUnit?,
    val troop: FrontierUnit?,
    val packContactsInWindow: Int,
    val troopContactsInWindow: Int,
    val packMetricsEntered: Int,
    val troopMetricsEntered: Int,
    val sharedCharterPartner: String,
    val sharedCorName: String,
    val charterExpiresOn: String,
    val expectedBridgingAols: Int,
    val denChiefCount: Int,
    val jointEventDate: String
)

data class KlondikeStationScoreBreakdownKt(
    val stationName: String,
    val score: Int
)

data class KlondikeLeaderboardRowKt(
    val rank: Int,
    val unitAndPatrolName: String, // Strictly Unit # & Patrol Name only — zero youth PII
    val stationsCompleted: Int,
    val totalPoints: Int,
    val averageScore: Double,
    val patrolMethodAndSpiritTiebreak: Int,
    val safetyGearTiebreak: Int,
    val ribbonTier: String, // "Gold Rush" | "Silver Sled" | "Frontier Trailblazer"
    val stationBreakdown: List<KlondikeStationScoreBreakdownKt>
)

data class AbsentMySixUnitKt(
    val unitId: String,
    val rtCode: String,
    val badgeLabel: String
)

data class PostRtOutreachModelKt(
    val meetingDate: String,
    val venue: String,
    val presentMySixBadges: List<String>,
    val missingMySix: List<AbsentMySixUnitKt>,
    val missingThreePlusMonthCodes: List<String>
)

data class HmsrDayCoverageStatusKt(
    val day: String,
    val registered21PlusCount: Int,
    val female21PlusCount: Int,
    val twoDeepMet: Boolean,
    val femaleOvernightMet: Boolean,
    val dayCompliant: Boolean
)

data class HmsrCampReadinessModelKt(
    val youthAttending: Int,
    val adultsAttending: Int,
    val paidDepositsTotal: Int,
    val unpaidYouthGap: Int,
    val youthPartsABGap: Int,
    val youthPartCGap: Int,
    val adultsPartsABCGap: Int,
    val dailyCoverage: List<HmsrDayCoverageStatusKt>,
    val compliantDaysCount: Int,
    val gapDays: List<String>,
    val compactCoverageBadge: String
)

data class Policy2027RefereeRulingKt(
    val id: String,
    val shortTitle: String,
    val verdictBadge: String,
    val citation: String,
    val rulingSummary: String,
    val actionBullets: List<String>,
    val shareableExplanation: String
)

object FieldhouseWave4Logic {

    private const val DEFAULT_RT_LOCATION =
        "Christ Lutheran Church, 325 Covered Bridge Rd, Oley, PA 19547"

    val HMSR_CAMP_DAYS = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

    // =========================================================================
    // 1. WAVE 4 (V5.0.0) ITEM 1: PAIRED-UNIT (358B & 585F) & CHARTER-PARTNER SYNERGY
    // =========================================================================

    fun evaluatePairedCharterFamilies(state: FieldhouseState): List<PairedCharterFamilyModelKt> {
        val rec = state.commissionerRecognition
        val win = FieldhouseV340Logic.getActiveYearWindow(state.contacts, rec.useScoutingYear)
        val activeContacts = state.contacts.filter {
            FieldhouseV340Logic.isContactInActiveWindow(it.contactDate, win)
        }
        val w3 = state.wave3Operations
        val w4 = state.wave4Operations

        fun buildFamily(
            familyKey: String,
            familyBadge: String,
            packId: String,
            troopId: String
        ): PairedCharterFamilyModelKt {
            val pack = state.units.firstOrNull { it.id == packId }
            val troop = state.units.firstOrNull { it.id == troopId }
            val packContacts = activeContacts.count { it.unitId == packId }
            val troopContacts = activeContacts.count { it.unitId == troopId }
            val packEntered = pack?.unitMetrics?.enteredCount ?: 0
            val troopEntered = troop?.unitMetrics?.enteredCount ?: 0
            val partner = pack?.charteredOrg?.trim()?.takeIf { it.isNotEmpty() }
                ?: troop?.charteredOrg?.trim()?.takeIf { it.isNotEmpty() }
                ?: "Charter Partner Not Entered"
            val cor = pack?.corName?.trim()?.takeIf { it.isNotEmpty() }
                ?: troop?.corName?.trim().orEmpty()
            val exp = pack?.charterExpiresOn?.trim()?.takeIf { it.isNotEmpty() }
                ?: troop?.charterExpiresOn?.trim().orEmpty()
            val aols = FieldhouseWave3Logic.resolvePackPlan(w3, packId).expectedAolCount
            val denChiefs = if (familyKey == "358") w4.pairedDenChiefCount358 else w4.pairedDenChiefCount585
            val jointDate = if (familyKey == "358") w4.pairedJointEventDate358 else w4.pairedJointEventDate585

            return PairedCharterFamilyModelKt(
                familyKey = familyKey,
                familyBadge = familyBadge,
                pack = pack,
                troop = troop,
                packContactsInWindow = packContacts,
                troopContactsInWindow = troopContacts,
                packMetricsEntered = packEntered,
                troopMetricsEntered = troopEntered,
                sharedCharterPartner = partner,
                sharedCorName = cor,
                charterExpiresOn = exp,
                expectedBridgingAols = aols,
                denChiefCount = denChiefs,
                jointEventDate = jointDate
            )
        }

        return listOf(
            buildFamily("358", "358B Pack & Troop Family", "pack-358", "troop-358"),
            buildFamily("585", "585F Pack & Troop Family", "pack-585", "troop-585")
        )
    }

    fun buildCharterPartnerImpactBrief(
        state: FieldhouseState,
        familyKey: String // "358" | "585"
    ): String {
        val families = evaluatePairedCharterFamilies(state)
        val fam = families.firstOrNull { it.familyKey == familyKey } ?: families.first()
        val name = state.profileOverride.name.ifBlank { "Chad D. Geist" }
        val bsaId = state.profileOverride.bsaId.ifBlank { "14690091" }
        val packM = fam.pack?.unitMetrics ?: OfficialUnitMetricsKt()
        val troopM = fam.troop?.unitMetrics ?: OfficialUnitMetricsKt()

        val packBadge = if (familyKey == "358") "Pack 358B" else "Pack 585F"
        val troopBadge = if (familyKey == "358") "Troop 358B" else "Troop 585F"
        val greeting = if (fam.sharedCorName.isNotBlank()) {
            "${fam.sharedCorName} & ${fam.sharedCharterPartner} Leadership"
        } else {
            "${fam.sharedCharterPartner} Leadership & COR"
        }

        return buildString {
            appendLine("ANNUAL CHARTER-PARTNER SCOUTING IMPACT & SYNERGY BRIEF — ${fam.familyBadge.uppercase()}")
            appendLine("To: $greeting")
            appendLine("From: $name (BSA ID: $bsaId) — Unit Commissioner, Frontier District, Hawk Mountain Council")
            appendLine()
            appendLine("Thank you for partnering with Scouting America to host and mentor local families through $packBadge and $troopBadge! Here is a quick snapshot of your paired Scouting family (aggregate metrics only — zero youth PII):")
            appendLine()
            appendLine("1. ${packBadge.uppercase()} SNAPSHOT (${fam.packContactsInWindow}/${fam.pack?.annualTargetContacts ?: 5}+ Commissioner Visits Logged)")
            appendLine("   • Size: ${packM.cellOrDash(packM.size)} | Retention: ${packM.cellOrDash(packM.retention)} | Training: ${packM.cellOrDash(packM.training)} | Outdoor: ${packM.cellOrDash(packM.outdoorSuperActivity)}")
            appendLine()
            appendLine("2. ${troopBadge.uppercase()} SNAPSHOT (${fam.troopContactsInWindow}/${fam.troop?.annualTargetContacts ?: 5}+ Commissioner Visits Logged)")
            appendLine("   • Size: ${troopM.cellOrDash(troopM.size)} | Retention: ${troopM.cellOrDash(troopM.retention)} | Training: ${troopM.cellOrDash(troopM.training)} | Outdoor: ${troopM.cellOrDash(troopM.outdoorSuperActivity)}")
            appendLine()
            appendLine("3. PACK-TO-TROOP CONTINUITY & 2027 CHARTER READINESS")
            appendLine("   • Arrow of Light Bridging Pipeline: ${fam.expectedBridgingAols} AOL Scout(s) tracked")
            appendLine("   • Active Den Chiefs Supporting $packBadge: ${fam.denChiefCount}")
            appendLine("   • Next Joint Pack/Troop Activity or Crossover: ${fam.jointEventDate.ifBlank { "TBD with Key 3" }}")
            appendLine("   • Charter Renewal Target: ${fam.charterExpiresOn.ifBlank { "Confirm in my.scouting" }} (active paid registration required Jan 1, 2027; transitioning toward unit-managed common Feb 2028 cycle)")
            appendLine()
            append("Please reach out anytime if Frontier District or Hawk Mountain Council can support your facility calendar, Scouting Sunday / Charter Partner recognition, or COR my.scouting approvals!")
        }
    }

    // =========================================================================
    // 2. WAVE 4 (V5.0.0) ITEM 2: MULTI-STATION KLONDIKE LEADERBOARD & CERTS
    // =========================================================================

    fun classifyKlondikeRibbonTier(avgScore: Double): String = when {
        avgScore >= 90.0 -> "Gold Rush"
        avgScore >= 80.0 -> "Silver Sled"
        else -> "Frontier Trailblazer"
    }

    fun evaluateKlondikeMultiStationLeaderboard(state: FieldhouseState): List<KlondikeLeaderboardRowKt> {
        val sj = state.stationJudge
        val byStation = LinkedHashMap<String, List<StationJudgeEntry>>()

        sj.multiStationScores.forEach { (stName, list) ->
            if (list.isNotEmpty()) {
                byStation[stName.trim().ifBlank { "Station" }] = list
            }
        }
        val activeSt = sj.activeStationName.trim().ifBlank { "Active Station" }
        if (sj.entries.isNotEmpty()) {
            val merged = LinkedHashMap<String, StationJudgeEntry>()
            byStation[activeSt].orEmpty().forEach { e ->
                merged[e.unitAndPatrolName.trim().lowercase()] = e
            }
            sj.entries.forEach { e ->
                merged[e.unitAndPatrolName.trim().lowercase()] = e
            }
            byStation[activeSt] = merged.values.toList()
        }

        if (byStation.isEmpty()) return emptyList()

        class Acc(
            val displayName: String,
            var totalPoints: Int = 0,
            var pmSpirit: Int = 0,
            var safety: Int = 0,
            val breakdown: MutableList<KlondikeStationScoreBreakdownKt> = mutableListOf()
        )

        val patrolAcc = LinkedHashMap<String, Acc>()
        byStation.forEach { (stationName, entries) ->
            entries.forEach { entry ->
                val rawName = entry.unitAndPatrolName.trim()
                if (rawName.isNotEmpty()) {
                    val key = rawName.lowercase()
                    val score = entry.totalScore
                    val cur = patrolAcc.getOrPut(key) { Acc(rawName) }
                    cur.totalPoints += score
                    cur.pmSpirit += entry.patrolMethodScore + entry.scoutSpiritScore
                    cur.safety += entry.safetyGearScore
                    cur.breakdown.add(KlondikeStationScoreBreakdownKt(stationName, score))
                }
            }
        }

        val sorted = patrolAcc.values.sortedWith(
            compareByDescending<Acc> { it.totalPoints }
                .thenByDescending { it.pmSpirit }
                .thenByDescending { it.safety }
                .thenBy { it.displayName }
        )

        return sorted.mapIndexed { idx, acc ->
            val cnt = maxOf(1, acc.breakdown.size)
            val avg = ((acc.totalPoints.toDouble() / cnt.toDouble()) * 10.0).roundToInt() / 10.0
            KlondikeLeaderboardRowKt(
                rank = idx + 1,
                unitAndPatrolName = acc.displayName,
                stationsCompleted = acc.breakdown.size,
                totalPoints = acc.totalPoints,
                averageScore = avg,
                patrolMethodAndSpiritTiebreak = acc.pmSpirit,
                safetyGearTiebreak = acc.safety,
                ribbonTier = classifyKlondikeRibbonTier(avg),
                stationBreakdown = acc.breakdown
            )
        }
    }

    fun formatKlondikeOfficialResultsText(state: FieldhouseState): String {
        val rows = evaluateKlondikeMultiStationLeaderboard(state)
        val eventTitle = state.wave4Operations.klondikeEventTitleOverride
            .ifBlank { "Frontier District Klondike Derby & First Aid Meet" }

        if (rows.isEmpty()) {
            return "${eventTitle.uppercase()}\nNo patrol station scores recorded yet."
        }

        return buildString {
            appendLine("${eventTitle.uppercase()} — OFFICIAL PATROL STANDINGS")
            appendLine("Frontier District (05), Hawk Mountain Council • Zero Youth PII (Unit & Patrol Names Only)")
            appendLine("Tie-Breaker: 1st Patrol Method + Scout Spirit · 2nd Safety & Gear")
            appendLine()
            rows.forEach { r ->
                appendLine("#${r.rank} ${r.unitAndPatrolName} — ${r.totalPoints} pts (${r.stationsCompleted} stn · Avg ${r.averageScore}/100 · ${r.ribbonTier}) [PM+Spirit: ${r.patrolMethodAndSpiritTiebreak}]")
            }
        }.trim()
    }

    fun buildKlondikeAwardCertificatesHtml(
        state: FieldhouseState,
        todayIso: String = LocalDate.now().toString()
    ): String {
        val rows = evaluateKlondikeMultiStationLeaderboard(state)
        val eventTitle = state.wave4Operations.klondikeEventTitleOverride
            .ifBlank { "Frontier District Klondike Derby & First Aid Meet" }
        val commissionerName = state.profileOverride.name.ifBlank { "Chad D. Geist" }

        fun esc(s: String): String = s
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")

        val certs = if (rows.isEmpty()) {
            "<p>No patrol scores recorded yet.</p>"
        } else {
            rows.joinToString("\n") { r ->
                """
                <section class="cert">
                  <div class="eyebrow">FRONTIER DISTRICT (05) • HAWK MOUNTAIN COUNCIL • SCOUTING AMERICA</div>
                  <h1>${esc(eventTitle)}</h1>
                  <div class="ribbon">${esc(r.ribbonTier.uppercase())} RIBBON • PLACE #${r.rank}</div>
                  <p class="awarded">Presented in recognition of Patrol Method, Scout Spirit, and Outdoor Skill to</p>
                  <div class="patrol">${esc(r.unitAndPatrolName)}</div>
                  <div class="score">Cumulative Score: <strong>${r.totalPoints} pts</strong> across <strong>${r.stationsCompleted}</strong> station(s) (Avg ${r.averageScore}/100)</div>
                  <div class="sigs">
                    <div><strong>Andy Rimby</strong><br/><span>District Commissioner</span></div>
                    <div><strong>Abby Wertman</strong><br/><span>Frontier District Executive</span></div>
                    <div><strong>${esc(commissionerName)}</strong><br/><span>District Activities Lead</span></div>
                  </div>
                  <div class="date">Issued ${esc(todayIso)}</div>
                </section>
                """.trimIndent()
            }
        }

        return """
            <!DOCTYPE html>
            <html lang="en">
            <head>
            <meta charset="utf-8"/>
            <title>${esc(eventTitle)} — Patrol Award Certificates</title>
            <style>
              body { font-family: Georgia, serif; background: #0f1f18; color: #111827; margin: 0; padding: 24px; }
              .cert { background: #fffdf7; border: 6px double #b45309; border-radius: 16px; padding: 32px; max-width: 780px; margin: 0 auto 24px auto; text-align: center; page-break-after: always; }
              .eyebrow { font-family: sans-serif; font-size: 11px; font-weight: 800; letter-spacing: 0.14em; color: #065f46; }
              h1 { font-size: 24px; margin: 10px 0; color: #0f1f18; }
              .ribbon { display: inline-block; background: #fef3c7; border: 1px solid #d97706; color: #92400e; font-family: sans-serif; font-weight: 800; font-size: 12px; padding: 6px 14px; border-radius: 999px; margin: 8px 0; }
              .patrol { font-size: 28px; font-weight: 800; color: #111827; margin: 10px 0 14px 0; }
              .score { font-family: sans-serif; font-size: 13px; margin-bottom: 20px; }
              .sigs { display: flex; justify-content: space-around; gap: 12px; border-top: 1px solid #e5e7eb; padding-top: 14px; font-family: sans-serif; font-size: 12px; }
              .sigs span { color: #6b7280; font-size: 11px; }
              .date { margin-top: 12px; font-family: sans-serif; font-size: 11px; color: #6b7280; }
            </style>
            </head>
            <body>
            $certs
            </body>
            </html>
        """.trimIndent()
    }

    // =========================================================================
    // 3. WAVE 4 (V5.0.0) ITEM 3: POST-RT RECAP & 3-MONTH ABSENCE OUTREACH
    // =========================================================================

    fun evaluatePostRtOutreach(state: FieldhouseState): PostRtOutreachModelKt {
        val v410 = state.districtOpsV410
        val presentSet = v410.rtPresentUnitCodes.toSet()
        val rollMetrics = FieldhouseV410DistrictLogic.computeFrontierRollCallMetrics(v410)

        val presentMySix = mutableListOf<String>()
        val missingMySix = mutableListOf<AbsentMySixUnitKt>()

        FieldhouseWave3Logic.MY_SIX_RT_ROLLCALL_MAP.forEach { u ->
            if (presentSet.contains(u.rtCode)) {
                presentMySix.add(u.badgeLabel)
            } else {
                missingMySix.add(AbsentMySixUnitKt(u.unitId, u.rtCode, u.badgeLabel))
            }
        }

        return PostRtOutreachModelKt(
            meetingDate = state.roundtable.nextMeetingDate.trim().ifBlank { "2nd Wednesday" },
            venue = state.roundtable.location.trim().ifBlank { DEFAULT_RT_LOCATION },
            presentMySixBadges = presentMySix,
            missingMySix = missingMySix,
            missingThreePlusMonthCodes = rollMetrics.missingThreePlusMonthsCodes
        )
    }

    fun buildPostRtAbsentUnitRecapText(
        state: FieldhouseState,
        targetBadgeLabel: String = ""
    ): String {
        val rt = state.roundtable
        val name = state.profileOverride.name.ifBlank { "Chad D. Geist" }
        val greeting = if (targetBadgeLabel.isNotBlank()) {
            "Hi $targetBadgeLabel Key 3 Team,"
        } else {
            "Hi Key 3 Team,"
        }

        return buildString {
            appendLine(greeting)
            appendLine()
            appendLine("We missed seeing you at Frontier District Roundtable (${rt.nextMeetingDate.ifBlank { "2nd Wednesday" }} at ${rt.location.ifBlank { DEFAULT_RT_LOCATION }}), so I wanted to pass along the quick 60-second highlights and handouts for your leaders:")
            appendLine()
            appendLine("• Monthly Theme: ${rt.workshopMonthTheme.ifBlank { "Frontier District Program Updates" }}")
            appendLine("• Breakout Spotlight: ${rt.workshopBreakoutTopic.ifBlank { "Unit Operations & Upcoming District Calendar" }}")
            if (rt.workshopTakeaways.isNotBlank()) {
                appendLine("• Key Takeaways: ${rt.workshopTakeaways.trim()}")
            }
            if (rt.workshopChecklist.isNotEmpty()) {
                appendLine()
                appendLine("Handouts / Action Checklist:")
                rt.workshopChecklist.take(5).forEach { c ->
                    appendLine("• ${c.label}")
                }
            }
            appendLine()
            appendLine("Let me know if I can drop off any resources or help with anything on your upcoming unit calendar!")
            appendLine()
            appendLine("Yours in Scouting,")
            appendLine(name)
            append("Unit Commissioner — Frontier District, Hawk Mountain Council")
        }
    }

    fun buildThreeMonthMissingStaffTriageText(state: FieldhouseState): String {
        val model = evaluatePostRtOutreach(state)
        val v410 = state.districtOpsV410
        val monthsRecorded = v410.rtAttendanceHistoryByMonth.size

        return buildString {
            appendLine("FRONTIER DISTRICT (05) ROUNDTABLE 3+ MONTH ABSENCE TRIAGE")
            appendLine("For: Andy Rimby (District / Roundtable Commissioner) & Abby Wertman (Frontier DE)")
            appendLine("Recorded Roundtable Months in History: $monthsRecorded | Tonight Checked-In: ${v410.rtPresentUnitCodes.size}/44")
            appendLine()
            if (model.missingThreePlusMonthCodes.isEmpty()) {
                append("No Frontier units flagged with 3+ consecutive recorded Roundtable absences yet (stamp monthly attendance after each 2nd Wednesday roll-call to track multi-month trends).")
            } else {
                appendLine("Units Absent Across Last 3 Recorded Roundtables (${model.missingThreePlusMonthCodes.size}):")
                append("• ${model.missingThreePlusMonthCodes.joinToString(", ")}")
            }
        }
    }

    // =========================================================================
    // 4. WAVE 4 (V5.0.0) ITEM 4: 14-DAY MILESTONE RADAR FULL CRUD HELPERS
    // =========================================================================

    fun upsertDistrictMilestoneInList(
        existing: List<DistrictMilestone>,
        milestone: DistrictMilestone
    ): List<DistrictMilestone> {
        return (existing.filterNot { it.id == milestone.id } + milestone).sortedBy { it.date }
    }

    fun deleteDistrictMilestoneFromList(
        existing: List<DistrictMilestone>,
        milestoneId: String
    ): List<DistrictMilestone> {
        return existing.filterNot { it.id == milestoneId }
    }

    // =========================================================================
    // 5. WAVE 4 (V5.0.0) ITEM 5: TROOP 377F 2027 HMSR SUMMER CAMP READINESS
    // =========================================================================

    fun evaluateHmsrSummerCampReadiness(state: FieldhouseState): HmsrCampReadinessModelKt {
        val hmsr = state.hmsrCamp
        val w4 = state.wave4Operations

        val youthAttending = maxOf(0, hmsr.youthAttendingCount)
        val adultsAttending = maxOf(0, hmsr.adultsAttendingCount)

        val paidTotal = maxOf(0, w4.hmsrPaidEarlyBirdCount) +
            maxOf(0, w4.hmsrPaidRegularCount) +
            maxOf(0, w4.hmsrCampershipRequestedCount)
        val unpaidGap = maxOf(0, youthAttending - paidTotal)
        val partsABGap = maxOf(0, youthAttending - maxOf(0, hmsr.youthPartsABCount))
        val partCGap = maxOf(0, youthAttending - maxOf(0, hmsr.youthPartCPhysicalCount))
        val adultsGap = maxOf(0, adultsAttending - maxOf(0, hmsr.adultsPartsABCCount))

        val daily = HMSR_CAMP_DAYS.map { day ->
            val slot = w4.hmsrDailyAdultCoverage[day] ?: HmsrDailyAdultCoverageKt(day)
            val reg = maxOf(0, slot.registered21PlusCount)
            val fem = maxOf(0, slot.female21PlusCount)
            val twoDeep = reg >= 2
            val femOk = !w4.hmsrFemaleYouthAttending || fem >= 1
            HmsrDayCoverageStatusKt(
                day = day,
                registered21PlusCount = reg,
                female21PlusCount = fem,
                twoDeepMet = twoDeep,
                femaleOvernightMet = femOk,
                dayCompliant = twoDeep && femOk
            )
        }

        val compliantDays = daily.count { it.dayCompliant }
        val gapDays = daily.filter { !it.dayCompliant }.map { it.day }
        val hasAnyInput = youthAttending > 0 || adultsAttending > 0 || daily.any { it.registered21PlusCount > 0 }

        val badge = when {
            !hasAnyInput -> "HMSR: Awaiting Roster"
            gapDays.isEmpty() && partCGap == 0 -> "HMSR: 7/7 2-Deep & Part C ✓"
            else -> "HMSR: $compliantDays/7 Days · $partCGap Part C Due"
        }

        return HmsrCampReadinessModelKt(
            youthAttending = youthAttending,
            adultsAttending = adultsAttending,
            paidDepositsTotal = paidTotal,
            unpaidYouthGap = unpaidGap,
            youthPartsABGap = partsABGap,
            youthPartCGap = partCGap,
            adultsPartsABCGap = adultsGap,
            dailyCoverage = daily,
            compliantDaysCount = compliantDays,
            gapDays = gapDays,
            compactCoverageBadge = badge
        )
    }

    fun buildHmsrParentReadinessUpdateText(state: FieldhouseState): String {
        val hmsr = state.hmsrCamp
        val w4 = state.wave4Operations
        val model = evaluateHmsrSummerCampReadiness(state)

        return buildString {
            appendLine("TROOP 377F — 2027 HAWK MOUNTAIN SCOUT RESERVATION (HMSR) READINESS UPDATE")
            appendLine("Camp Dates: ${hmsr.campDatesLabel.ifBlank { "Summer 2027" }} | Campsite: ${hmsr.campsiteName.ifBlank { "HMSR Campsite" }}")
            appendLine("Aggregate Counts Only — Strictly Zero Youth PII")
            appendLine()
            appendLine("1. SCOUT REGISTRATION & DEPOSIT TIERS")
            appendLine("   • Scouts Attending: ${model.youthAttending} | Deposits Tracked: ${model.paidDepositsTotal} (Early-Bird: ${w4.hmsrPaidEarlyBirdCount} · Regular: ${w4.hmsrPaidRegularCount} · Campership: ${w4.hmsrCampershipRequestedCount})")
            appendLine("   • Remaining Deposits Needed: ${model.unpaidYouthGap}")
            appendLine()
            appendLine("2. ANNUAL HEALTH & MEDICAL RECORD (PARTS A, B & DOCTOR PHYSICAL PART C)")
            appendLine("   • Youth Parts A & B Received: ${hmsr.youthPartsABCount}/${model.youthAttending} (${model.youthPartsABGap} remaining)")
            appendLine("   • Youth Part C Pre-Participation Physical (>72-hr camp requirement): ${hmsr.youthPartCPhysicalCount}/${model.youthAttending} (${model.youthPartCGap} remaining — schedule doctor visits early!)")
            appendLine("   • Adult Leaders Parts A, B & C: ${hmsr.adultsPartsABCCount}/${model.adultsAttending}")
            appendLine()
            appendLine("3. SUN–SAT ADULT TWO-DEEP & OVERNIGHT COVERAGE")
            appendLine("   • Days Fully Covered (2+ Registered 21+ Leaders${if (w4.hmsrFemaleYouthAttending) " incl. 1+ Female 21+ Leader" else ""}): ${model.compliantDaysCount}/7")
            if (model.gapDays.isEmpty()) {
                append("   • All 7 days Sun–Sat meet Early-2027 GTSS overnight two-deep coverage ✓")
            } else {
                append("   • Split-Shift Adult Coverage Still Needed On: ${model.gapDays.joinToString(", ")}")
            }
        }
    }

    // =========================================================================
    // 6. WAVE 4 (V5.0.0) ITEM 6: JAN 1, 2027 ADVANCEMENT GRANDFATHERING REFEREE
    // =========================================================================

    val POLICY_2027_REFEREE_RULINGS = listOf(
        Policy2027RefereeRulingKt(
            id = "rank-underway-before-jan1",
            shortTitle = "Rank Started Before Jan 1, 2027 (Underway)",
            verdictBadge = "GRANDFATHERED ALLOWED ✓",
            citation = "Guide to Advancement 4.0.0.1 & Jan 1, 2027 Effective Cutover Rule",
            rulingSummary = "Scouts who began working on a Scouts BSA rank prior to January 1, 2027 may continue to complete that rank under the prior requirements until they finish that rank (unless a specific national safety mandate states otherwise).",
            actionBullets = listOf(
                "Confirm at least one requirement toward that specific rank was legitimately underway before Jan 1, 2027.",
                "Once that current rank is earned, the Scout uses the 2027 updated requirements when beginning the next rank.",
                "Never add extra local hurdles or re-test completed sign-offs (GTA 4.2.1.2)."
            ),
            shareableExplanation = "Quick 2027 Advancement Ruling (Guide to Advancement 4.0.0.1): Because work on this current Scouts BSA rank was already underway before January 1, 2027, the Scout is grandfathered to finish this current rank using the requirements in effect when they started. Once they complete this rank and begin the next rank, the updated 2027 requirements apply."
        ),
        Policy2027RefereeRulingKt(
            id = "rank-started-after-jan1",
            shortTitle = "New Rank Started On/After Jan 1, 2027",
            verdictBadge = "USE 2027 REQUIREMENTS",
            citation = "Guide to Advancement 4.0.0.1 & 7.0.4.3 (Effective Jan 1, 2027)",
            rulingSummary = "Any Scouts BSA rank or program award first started on or after January 1, 2027 must use the updated January 1, 2027 official requirements.",
            actionBullets = listOf(
                "Verify Scoutbook Plus / handbook print edition reflects the Jan 1, 2027 requirement text.",
                "Review updated requirement wording during Scoutmaster / ASM conferences so youth leaders teach the current standard."
            ),
            shareableExplanation = "Quick 2027 Advancement Ruling (Guide to Advancement 4.0.0.1): Any new rank or award started on or after January 1, 2027 uses the updated 2027 requirements in Scoutbook Plus. Let us know if you need a printout of the updated 2027 rank checklist!"
        ),
        Policy2027RefereeRulingKt(
            id = "membership-zero-grace-jan1",
            shortTitle = "Membership Grace Period Ended Dec 31, 2026",
            verdictBadge = "ACTIVE REG REQUIRED JAN 1",
            citation = "Scouting America 2027 Registration & Renewal Policy",
            rulingSummary = "Legacy 60-day post-expiration membership grace periods ended December 31, 2026. Active paid registration and current adult SAFEguarding / YPT are required starting January 1, 2027 for participation, advancement credit, and leadership coverage.",
            actionBullets = listOf(
                "Confirm every adult driver/leader on overnight rosters shows Active (unexpired) in my.scouting.",
                "Confirm Arrow of Light youth have active paid registration prior to online Pack-to-Troop transfer.",
                "Prepare Key 3 for the transition toward the unit-managed common February 2028 renewal cycle."
            ),
            shareableExplanation = "Quick 2027 Membership Heads-Up: Legacy 60-day post-expiration grace periods ended December 31, 2026. Starting January 1, 2027, active paid registration in my.scouting (and current adult SAFEguarding/YPT) is required for campouts, leadership coverage, and advancement sync."
        ),
        Policy2027RefereeRulingKt(
            id = "female-leader-overnight-vs-day",
            shortTitle = "Female 21+ Leader: Overnight vs. Daytime",
            verdictBadge = "OVERNIGHT SPECIFIC (2027 GTSS)",
            citation = "Early 2027 Guide to Safe Scouting — Leadership Requirements",
            rulingSummary = "Two-deep leadership (two registered unit leaders 21+ with current YPT; MBC-only registration excluded) applies to all Scouting activities. Under the Early 2027 GTSS update, the registered female 21+ leader requirement applies specifically to OVERNIGHT activities involving female youth rather than daytime-only activities.",
            actionBullets = listOf(
                "Daytime-only activity with female youth: Two registered 21+ unit leaders required (female 21+ leader optional for daytime-only).",
                "Overnight campout with female youth: At least one of the registered 21+ unit leaders on-site must be female.",
                "Merit Badge Counselor-only (position code 42) registration never counts toward unit two-deep leadership."
            ),
            shareableExplanation = "Quick Early-2027 GTSS Update: Two registered unit leaders 21+ (excluding MBC-only registration) are required for every Scouting activity. The registered female 21+ adult leader requirement now applies specifically to OVERNIGHT activities involving female youth rather than daytime-only events."
        ),
        Policy2027RefereeRulingKt(
            id = "escooter-ebike-prohibition",
            shortTitle = "E-Scooters & E-Bikes on Scouting Activities",
            verdictBadge = "PROHIBITED ACTIVITY",
            citation = "Early 2027 Guide to Safe Scouting — Unauthorized & Restricted Activities",
            rulingSummary = "Motorized e-scooters have been explicitly added alongside e-bikes on the Scouting America prohibited activities list for unit outings and camp roadways.",
            actionBullets = listOf(
                "Include \"No e-bikes or e-scooters\" on summer camp and weekend packing lists.",
                "Traditional human-powered bicycles with properly fitted helmets remain authorized."
            ),
            shareableExplanation = "Quick Early-2027 GTSS Packing Reminder: Motorized e-scooters are now prohibited alongside e-bikes at Scouting activities and summer camp. Traditional pedal bicycles with approved helmets remain great to bring!"
        ),
        Policy2027RefereeRulingKt(
            id = "short-term-camp-5yr-cert",
            shortTitle = "Short-Term Camp Administrator Certificate",
            verdictBadge = "5-YEAR CERT CYCLE (JAN 2027)",
            citation = "Early 2027 Guide to Safe Scouting & NCAP Short-Term Camp Standards",
            rulingSummary = "Starting January 2027, National Camping School Short-Term Camp Administrator (STCA) certification moves to a 5-year certificate validity cycle for district camporees, Klondike Derbies, and council short-term camps.",
            actionBullets = listOf(
                "Verify an active STCA-certified Scouter is assigned during Frontier District Klondike Derby and Scout Quest planning.",
                "Record certificate expiration year on the District Event Pre-Flight checklist."
            ),
            shareableExplanation = "Quick Jan 2027 District Camping Note: Short-Term Camp Administrator (STCA) certification moves to a 5-year certificate cycle starting January 2027 for district overnight events like Klondike and Camporees."
        )
    )

    fun getPolicy2027RefereeRuling(scenarioId: String): Policy2027RefereeRulingKt {
        return POLICY_2027_REFEREE_RULINGS.firstOrNull { it.id == scenarioId }
            ?: POLICY_2027_REFEREE_RULINGS.first()
    }
}
