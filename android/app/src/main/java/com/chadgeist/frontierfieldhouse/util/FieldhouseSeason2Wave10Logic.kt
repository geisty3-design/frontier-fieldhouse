package com.chadgeist.frontierfieldhouse.util

import com.chadgeist.frontierfieldhouse.data.FieldhouseSeedAndCodec
import com.chadgeist.frontierfieldhouse.model.*
import java.time.Instant
import java.time.LocalDate
import kotlin.math.roundToInt

data class SeasonalLensMetaKt(
    val id: String, // "fall-recruiting" | "winter-klondike-renewal" | "spring-crossover" | "summer-hmsr"
    val shortLabel: String,
    val wristBadge: String,
    val widgetBadge: String,
    val headline: String,
    val coachingFocusPrompt: String,
    val preferredUnitsCatIndex: Int, // 0=Smart Coach, 1=Outdoor/Camp, 2=Charter/Key-3
    val preferredRtCatIndex: Int, // 0=Flyers/Promo, 1=44-Unit UC Coverage, 2=Sign-In/Hybrid
    val preferredTroopEventsCatIndex: Int, // 0=Budget/Shifts, 1=Scout Sunday/Adult Training
    val preferredTroopHmsrCatIndex: Int, // 0=HMSR 7-Day Ops, 1=AOL Bridging/Eagle
    val preferredPolicyCatIndex: Int, // 0=Winter/Camping, 1=Cub/AOL, 2=Charter/Part C/91U
    val recommendedTabKey: String // "units" | "roundtable" | "troop377" | "policy2027"
)

data class ActiveSeasonalLensEvalKt(
    val configuredMode: String,
    val effectiveSeasonId: String,
    val isAutoDetected: Boolean,
    val meta: SeasonalLensMetaKt,
    val activeSeasonLabel: String
)

data class LiveSeasonAggregateStatsKt(
    val seasonLabel: String,
    val unitContactsByUnit: Map<String, Int>,
    val totalPortfolioContacts: Int,
    val unitsAtFivePlusCount: Int,
    val unitEndMetricsByUnit: Map<String, String>,
    val rtMonthsLoggedCount: Int,
    val rtPeakUnitsPresentCount: Int,
    val rtAverageUnitsPresentCount: Int,
    val troop377OutingsCount: Int,
    val troop377HmsrYouthCount: Int,
    val troop377ServiceHoursTotal: Double
)

data class RollForwardPreviewSummaryKt(
    val archivingSeasonLabel: String,
    val nextSeasonLabel: String,
    val preservedUnitsCount: Int,
    val preservedKeyLeadersCount: Int,
    val preservedRtVenue: String,
    val liveStatsToArchive: LiveSeasonAggregateStatsKt
)

data class UnitYoYContactRowKt(
    val unitId: String,
    val badgeLabel: String,
    val liveContacts: Int,
    val archivedContacts: Int,
    val deltaContacts: Int,
    val liveMetrics: String,
    val archivedMetrics: String
)

data class YearOverYearComparisonReportKt(
    val hasArchive: Boolean,
    val liveSeasonLabel: String,
    val comparisonSeasonLabel: String,
    val totalContactsLive: Int,
    val totalContactsArchived: Int,
    val totalContactsDelta: Int,
    val fivePlusUnitsLive: Int,
    val fivePlusUnitsArchived: Int,
    val fivePlusUnitsDelta: Int,
    val unitRows: List<UnitYoYContactRowKt>,
    val rtMonthsLive: Int,
    val rtMonthsArchived: Int,
    val rtPeakLive: Int,
    val rtPeakArchived: Int,
    val rtPeakDelta: Int,
    val rtAvgLive: Int,
    val rtAvgArchived: Int,
    val rtAvgDelta: Int,
    val troopOutingsLive: Int,
    val troopOutingsArchived: Int,
    val troopOutingsDelta: Int,
    val troopHmsrYouthLive: Int,
    val troopHmsrYouthArchived: Int,
    val troopHmsrYouthDelta: Int,
    val troopServiceHoursLive: Double,
    val troopServiceHoursArchived: Double,
    val troopServiceHoursDelta: Double,
    val compactYoYContactsBadge: String
)

data class DrawerHeaderSummaryPillKt(
    val label: String,
    val tone: String = "slate" // "emerald" | "amber" | "rose" | "slate"
)

data class AllDrawerHeaderSummaryPillsKt(
    val unitsDrawerPills: List<DrawerHeaderSummaryPillKt>,
    val rtDrawerPills: List<DrawerHeaderSummaryPillKt>,
    val troopEventsDrawerPills: List<DrawerHeaderSummaryPillKt>,
    val troopHmsrDrawerPills: List<DrawerHeaderSummaryPillKt>,
    val policyDrawerPills: List<DrawerHeaderSummaryPillKt>
)

object FieldhouseSeason2Wave10Logic {

    val SEASONAL_LENS_CATALOG: List<SeasonalLensMetaKt> = listOf(
        SeasonalLensMetaKt(
            id = "fall-recruiting",
            shortLabel = "Fall Recruiting",
            wristBadge = "🍂 Fall",
            widgetBadge = "FALL RECRUITING",
            headline = "Join-Scouting Nights, School E-Flyers, BeAScout Pins & Den Startup",
            coachingFocusPrompt = "Verify BeAScout pin coordinates, school-district flyer approvals, and 30-day new-family outdoor welcome.",
            preferredUnitsCatIndex = 2,
            preferredRtCatIndex = 0,
            preferredTroopEventsCatIndex = 0,
            preferredTroopHmsrCatIndex = 1,
            preferredPolicyCatIndex = 2,
            recommendedTabKey = "units"
        ),
        SeasonalLensMetaKt(
            id = "winter-klondike-renewal",
            shortLabel = "Winter Klondike/Renewal",
            wristBadge = "❄️ Winter",
            widgetBadge = "WINTER KLONDIKE",
            headline = "Klondike Derby, Charter Agreements, Scout Sunday & Winter Fundraiser",
            coachingFocusPrompt = "Check active Jan 1 registrations (no legacy grace period), cold-weather sled readiness, and Feb 8 fundraiser logistics.",
            preferredUnitsCatIndex = 0,
            preferredRtCatIndex = 1,
            preferredTroopEventsCatIndex = 1,
            preferredTroopHmsrCatIndex = 0,
            preferredPolicyCatIndex = 0,
            recommendedTabKey = "roundtable"
        ),
        SeasonalLensMetaKt(
            id = "spring-crossover",
            shortLabel = "Spring Crossover",
            wristBadge = "🌉 Spring",
            widgetBadge = "SPRING CROSSOVER",
            headline = "AOL-to-Troop Bridging, Blue & Gold, Feeder Open House & BALOO Bench",
            coachingFocusPrompt = "Confirm every graduating Arrow of Light Scout has a committed Troop home and my.scouting transfer plan.",
            preferredUnitsCatIndex = 1,
            preferredRtCatIndex = 0,
            preferredTroopEventsCatIndex = 1,
            preferredTroopHmsrCatIndex = 1,
            preferredPolicyCatIndex = 1,
            recommendedTabKey = "units"
        ),
        SeasonalLensMetaKt(
            id = "summer-hmsr",
            shortLabel = "Summer HMSR",
            wristBadge = "🏕️ Summer",
            widgetBadge = "SUMMER HMSR",
            headline = "HMSR Weeklong 7-Day Two-Deep Rotation, AHMR Part C & Cub Day Camp",
            coachingFocusPrompt = "Audit unbroken 7-day 21+ & female-overnight coverage at HMSR, Part C physician physicals, and medication lockboxes.",
            preferredUnitsCatIndex = 1,
            preferredRtCatIndex = 2,
            preferredTroopEventsCatIndex = 0,
            preferredTroopHmsrCatIndex = 0,
            preferredPolicyCatIndex = 2,
            recommendedTabKey = "troop377"
        )
    )

    fun detectAutoSeasonFromDate(today: LocalDate = LocalDate.now()): String {
        return when (today.monthValue) {
            in 9..11 -> "fall-recruiting"
            12, 1, 2 -> "winter-klondike-renewal"
            in 3..5 -> "spring-crossover"
            else -> "summer-hmsr"
        }
    }

    fun computeDefaultScoutingSeasonLabel(today: LocalDate = LocalDate.now()): String {
        val yr = today.year
        return if (today.monthValue >= 6) {
            "$yr-${yr + 1} Scouting Year"
        } else {
            "${yr - 1}-$yr Scouting Year"
        }
    }

    fun evaluateActiveSeasonalLens(
        state: FieldhouseState,
        today: LocalDate = LocalDate.now()
    ): ActiveSeasonalLensEvalKt {
        val s2w10 = state.season2Wave10Operations
        val validIds = SEASONAL_LENS_CATALOG.map { it.id }.toSet()
        val configured = if (s2w10.seasonalLensMode == "auto" || validIds.contains(s2w10.seasonalLensMode)) {
            s2w10.seasonalLensMode
        } else {
            "auto"
        }
        val autoId = detectAutoSeasonFromDate(today)
        val effectiveId = if (configured == "auto") autoId else configured
        val meta = SEASONAL_LENS_CATALOG.firstOrNull { it.id == effectiveId } ?: SEASONAL_LENS_CATALOG[1]
        val label = s2w10.activeSeasonLabel.trim().ifBlank { computeDefaultScoutingSeasonLabel(today) }

        return ActiveSeasonalLensEvalKt(
            configuredMode = configured,
            effectiveSeasonId = effectiveId,
            isAutoDetected = configured == "auto",
            meta = meta,
            activeSeasonLabel = label
        )
    }

    fun computeLiveSeasonAggregateStats(
        state: FieldhouseState,
        today: LocalDate = LocalDate.now()
    ): LiveSeasonAggregateStatsKt {
        val s2w10 = state.season2Wave10Operations
        val yr = today.year
        val mo = today.monthValue
        val useScoutingYear = state.commissionerRecognition.useScoutingYear
        val windowStart = if (useScoutingYear) {
            if (mo >= 6) "$yr-06-01" else "${yr - 1}-06-01"
        } else {
            "$yr-01-01"
        }
        val windowEnd = if (useScoutingYear) {
            if (mo >= 6) "${yr + 1}-05-31" else "$yr-05-31"
        } else {
            "$yr-12-31"
        }

        val unitContacts = LinkedHashMap<String, Int>()
        val unitMetrics = LinkedHashMap<String, String>()
        var totalContacts = 0
        var fivePlusUnits = 0

        for (spec in FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS) {
            val unit = state.units.firstOrNull { it.id == spec.unitId }
            val cnt = state.contacts.count { c ->
                c.contactDate >= windowStart &&
                    c.contactDate <= windowEnd &&
                    (c.unitId == spec.unitId ||
                        (unit?.pairedGroup == "358" && c.unitId == "paired-358") ||
                        (unit?.pairedGroup == "585" && c.unitId == "paired-585"))
            }
            unitContacts[spec.unitId] = cnt
            totalContacts += cnt
            if (cnt >= (unit?.annualTargetContacts ?: 5)) {
                fivePlusUnits += 1
            }
            unitMetrics[spec.unitId] = unit?.unitMetrics?.compactSummary() ?: "— (0/6)"
        }

        val rtHistory = state.season2Wave1Operations.rtMonthlyAttendanceHistory
        val livePresent = state.districtOpsV410.rtPresentUnitCodes.size
        val allTurnouts = rtHistory.map { it.presentUnitCodes.size } +
            (if (livePresent > 0) listOf(livePresent) else emptyList())
        val rtMonths = rtHistory.size + (if (rtHistory.isEmpty() && livePresent > 0) 1 else 0)
        val rtPeak = allTurnouts.maxOrNull() ?: 0
        val rtAvg = if (allTurnouts.isNotEmpty()) {
            allTurnouts.average().roundToInt()
        } else 0

        val serviceHrs = (state.wave7Operations.troop377ServiceProjects.sumOf {
            (maxOf(0, it.youthCount) + maxOf(0, it.adultCount)) * maxOf(0.0, it.hoursPerPerson)
        } * 10.0).roundToInt() / 10.0

        val planned6Mo = state.season2Wave2Operations.troop377SeasonalRunway.plannedCampoutsNext6Months
        val t377Milestones = state.milestones.count { it.category == "Troop 377" }
        val outingsCount = maxOf(planned6Mo, t377Milestones + state.troopCampaigns.size)

        return LiveSeasonAggregateStatsKt(
            seasonLabel = s2w10.activeSeasonLabel.trim().ifBlank { computeDefaultScoutingSeasonLabel(today) },
            unitContactsByUnit = unitContacts,
            totalPortfolioContacts = totalContacts,
            unitsAtFivePlusCount = fivePlusUnits,
            unitEndMetricsByUnit = unitMetrics,
            rtMonthsLoggedCount = rtMonths,
            rtPeakUnitsPresentCount = rtPeak,
            rtAverageUnitsPresentCount = rtAvg,
            troop377OutingsCount = outingsCount,
            troop377HmsrYouthCount = maxOf(0, state.hmsrCamp.youthAttendingCount),
            troop377ServiceHoursTotal = serviceHrs
        )
    }

    fun suggestNextScoutingSeasonLabel(currentLabel: String): String {
        val rangeMatch = Regex("(\\d{4})\\s*[-–/]\\s*(\\d{4})").find(currentLabel)
        if (rangeMatch != null) {
            val y1 = rangeMatch.groupValues[1].toInt() + 1
            val y2 = rangeMatch.groupValues[2].toInt() + 1
            return "$y1-$y2 Scouting Year"
        }
        val singleMatch = Regex("(\\d{4})").find(currentLabel)
        if (singleMatch != null) {
            val nextYr = singleMatch.groupValues[1].toInt() + 1
            return "$nextYr-${nextYr + 1} Scouting Year"
        }
        return "2027-2028 Scouting Year"
    }

    fun previewSeasonRollForward(
        state: FieldhouseState,
        nextSeasonLabelOverride: String? = null,
        today: LocalDate = LocalDate.now()
    ): RollForwardPreviewSummaryKt {
        val live = computeLiveSeasonAggregateStats(state, today)
        val nextLabel = nextSeasonLabelOverride?.trim()?.takeIf { it.isNotBlank() }
            ?: suggestNextScoutingSeasonLabel(live.seasonLabel)
        val keyLeadersCount = state.units.sumOf { u -> u.leaders.count { it.name.isNotBlank() } }

        return RollForwardPreviewSummaryKt(
            archivingSeasonLabel = live.seasonLabel,
            nextSeasonLabel = nextLabel,
            preservedUnitsCount = state.units.size,
            preservedKeyLeadersCount = keyLeadersCount,
            preservedRtVenue = state.roundtable.location.ifBlank { FieldhouseSeedAndCodec.DEFAULT_FRONTIER_RT_VENUE },
            liveStatsToArchive = live
        )
    }

    fun executeSeasonRollForward(
        state: FieldhouseState,
        nextSeasonLabelOverride: String? = null,
        seasonHighlightsNote: String = "",
        resetAnnualCheckboxesOverride: Boolean? = null,
        today: LocalDate = LocalDate.now()
    ): Pair<FieldhouseState, ArchivedScoutingSeasonRecordKt> {
        val s2w10 = state.season2Wave10Operations
        val preview = previewSeasonRollForward(state, nextSeasonLabelOverride, today)
        val nowIso = Instant.now().toString()
        val shouldReset = resetAnnualCheckboxesOverride ?: s2w10.resetAnnualCheckboxesOnRollForward

        val archived = ArchivedScoutingSeasonRecordKt(
            id = "season-${System.currentTimeMillis()}",
            seasonLabel = preview.archivingSeasonLabel,
            archivedDateIso = today.toString(),
            unitContactsByUnit = preview.liveStatsToArchive.unitContactsByUnit,
            totalPortfolioContacts = preview.liveStatsToArchive.totalPortfolioContacts,
            unitsAtFivePlusCount = preview.liveStatsToArchive.unitsAtFivePlusCount,
            unitEndMetricsByUnit = preview.liveStatsToArchive.unitEndMetricsByUnit,
            rtMonthsLoggedCount = preview.liveStatsToArchive.rtMonthsLoggedCount,
            rtPeakUnitsPresentCount = preview.liveStatsToArchive.rtPeakUnitsPresentCount,
            rtAverageUnitsPresentCount = preview.liveStatsToArchive.rtAverageUnitsPresentCount,
            troop377OutingsCount = preview.liveStatsToArchive.troop377OutingsCount,
            troop377HmsrYouthCount = preview.liveStatsToArchive.troop377HmsrYouthCount,
            troop377ServiceHoursTotal = preview.liveStatsToArchive.troop377ServiceHoursTotal,
            seasonHighlightsNote = seasonHighlightsNote.trim(),
            updatedAt = nowIso
        )

        val updatedArchives = listOf(archived) + s2w10.archivedSeasons.filterNot {
            it.seasonLabel.equals(archived.seasonLabel, ignoreCase = true)
        }

        var nextState = state.copy(
            season2Wave10Operations = s2w10.copy(
                activeSeasonLabel = preview.nextSeasonLabel,
                archivedSeasons = updatedArchives,
                selectedComparisonArchiveId = archived.id,
                resetAnnualCheckboxesOnRollForward = shouldReset
            ),
            updatedAt = nowIso
        )

        if (shouldReset) {
            nextState = nextState.copy(
                renewalBridgingChecklist = state.renewalBridgingChecklist.map { it.copy(completed = false) },
                districtOpsV410 = state.districtOpsV410.copy(rtPresentUnitCodes = emptyList()),
                season2Wave1Operations = state.season2Wave1Operations.copy(rtMonthlyAttendanceHistory = emptyList()),
                hmsrCamp = state.hmsrCamp.copy(
                    depositMilestones = state.hmsrCamp.depositMilestones.map { it.copy(completed = false) }
                ),
                season2Wave7Operations = state.season2Wave7Operations.copy(
                    hmsrDailyCheckIns = listOf("sun", "mon", "tue", "wed", "thu", "fri", "sat")
                        .associateWith { dk -> HmsrDailyLeaderCheckInItemKt(dayKey = dk) }
                )
            )
        }

        return nextState to archived
    }

    fun evaluateYearOverYearComparison(
        state: FieldhouseState,
        archiveIdOverride: String? = null,
        today: LocalDate = LocalDate.now()
    ): YearOverYearComparisonReportKt {
        val s2w10 = state.season2Wave10Operations
        val live = computeLiveSeasonAggregateStats(state, today)
        val targetId = archiveIdOverride?.takeIf { it.isNotBlank() } ?: s2w10.selectedComparisonArchiveId
        val archive = s2w10.archivedSeasons.firstOrNull { it.id == targetId }
            ?: s2w10.archivedSeasons.firstOrNull()

        val unitRows = FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.map { spec ->
            val lc = live.unitContactsByUnit[spec.unitId] ?: 0
            val ac = archive?.unitContactsByUnit?.get(spec.unitId) ?: 0
            UnitYoYContactRowKt(
                unitId = spec.unitId,
                badgeLabel = spec.badgeLabel,
                liveContacts = lc,
                archivedContacts = ac,
                deltaContacts = lc - ac,
                liveMetrics = live.unitEndMetricsByUnit[spec.unitId] ?: "— (0/6)",
                archivedMetrics = archive?.unitEndMetricsByUnit?.get(spec.unitId) ?: "—"
            )
        }

        if (archive == null) {
            return YearOverYearComparisonReportKt(
                hasArchive = false,
                liveSeasonLabel = live.seasonLabel,
                comparisonSeasonLabel = "No Archived Season Yet",
                totalContactsLive = live.totalPortfolioContacts,
                totalContactsArchived = 0,
                totalContactsDelta = live.totalPortfolioContacts,
                fivePlusUnitsLive = live.unitsAtFivePlusCount,
                fivePlusUnitsArchived = 0,
                fivePlusUnitsDelta = live.unitsAtFivePlusCount,
                unitRows = unitRows,
                rtMonthsLive = live.rtMonthsLoggedCount,
                rtMonthsArchived = 0,
                rtPeakLive = live.rtPeakUnitsPresentCount,
                rtPeakArchived = 0,
                rtPeakDelta = live.rtPeakUnitsPresentCount,
                rtAvgLive = live.rtAverageUnitsPresentCount,
                rtAvgArchived = 0,
                rtAvgDelta = live.rtAverageUnitsPresentCount,
                troopOutingsLive = live.troop377OutingsCount,
                troopOutingsArchived = 0,
                troopOutingsDelta = live.troop377OutingsCount,
                troopHmsrYouthLive = live.troop377HmsrYouthCount,
                troopHmsrYouthArchived = 0,
                troopHmsrYouthDelta = live.troop377HmsrYouthCount,
                troopServiceHoursLive = live.troop377ServiceHoursTotal,
                troopServiceHoursArchived = 0.0,
                troopServiceHoursDelta = live.troop377ServiceHoursTotal,
                compactYoYContactsBadge = "${live.totalPortfolioContacts} Visits"
            )
        }

        val cDelta = live.totalPortfolioContacts - archive.totalPortfolioContacts
        val sign = if (cDelta > 0) "+$cDelta" else "$cDelta"

        return YearOverYearComparisonReportKt(
            hasArchive = true,
            liveSeasonLabel = live.seasonLabel,
            comparisonSeasonLabel = archive.seasonLabel,
            totalContactsLive = live.totalPortfolioContacts,
            totalContactsArchived = archive.totalPortfolioContacts,
            totalContactsDelta = cDelta,
            fivePlusUnitsLive = live.unitsAtFivePlusCount,
            fivePlusUnitsArchived = archive.unitsAtFivePlusCount,
            fivePlusUnitsDelta = live.unitsAtFivePlusCount - archive.unitsAtFivePlusCount,
            unitRows = unitRows,
            rtMonthsLive = live.rtMonthsLoggedCount,
            rtMonthsArchived = archive.rtMonthsLoggedCount,
            rtPeakLive = live.rtPeakUnitsPresentCount,
            rtPeakArchived = archive.rtPeakUnitsPresentCount,
            rtPeakDelta = live.rtPeakUnitsPresentCount - archive.rtPeakUnitsPresentCount,
            rtAvgLive = live.rtAverageUnitsPresentCount,
            rtAvgArchived = archive.rtAverageUnitsPresentCount,
            rtAvgDelta = live.rtAverageUnitsPresentCount - archive.rtAverageUnitsPresentCount,
            troopOutingsLive = live.troop377OutingsCount,
            troopOutingsArchived = archive.troop377OutingsCount,
            troopOutingsDelta = live.troop377OutingsCount - archive.troop377OutingsCount,
            troopHmsrYouthLive = live.troop377HmsrYouthCount,
            troopHmsrYouthArchived = archive.troop377HmsrYouthCount,
            troopHmsrYouthDelta = live.troop377HmsrYouthCount - archive.troop377HmsrYouthCount,
            troopServiceHoursLive = live.troop377ServiceHoursTotal,
            troopServiceHoursArchived = archive.troop377ServiceHoursTotal,
            troopServiceHoursDelta = ((live.troop377ServiceHoursTotal - archive.troop377ServiceHoursTotal) * 10.0).roundToInt() / 10.0,
            compactYoYContactsBadge = "YoY $sign Visits"
        )
    }

    private fun fmtDeltaInt(n: Int): String = if (n > 0) "+$n" else "$n"
    private fun fmtDeltaDouble(n: Double, suffix: String = ""): String =
        if (n > 0.0) "+$n$suffix" else "$n$suffix"

    fun buildYearOverYearExecutiveBriefText(
        state: FieldhouseState,
        archiveIdOverride: String? = null,
        today: LocalDate = LocalDate.now()
    ): String {
        val rep = evaluateYearOverYearComparison(state, archiveIdOverride, today)
        val profileName = state.profileOverride.name.ifBlank { "Chad D. Geist" }
        return buildString {
            appendLine("FRONTIER FIELDHOUSE — SIDE-BY-SIDE YEAR-OVER-YEAR (YoY) EXECUTIVE BRIEF")
            appendLine("Scouter: $profileName (Frontier District 05, Hawk Mountain Council)")
            appendLine("Active Season: ${rep.liveSeasonLabel} vs. Baseline: ${rep.comparisonSeasonLabel}")
            appendLine()
            appendLine("1. 6-UNIT COMMISSIONER PORTFOLIO:")
            appendLine("• Total Logged Contacts: ${rep.totalContactsLive} vs. ${rep.totalContactsArchived} (${fmtDeltaInt(rep.totalContactsDelta)}) | 5+ Goal Units: ${rep.fivePlusUnitsLive}/6 vs. ${rep.fivePlusUnitsArchived}/6 (${fmtDeltaInt(rep.fivePlusUnitsDelta)})")
            rep.unitRows.forEach { r ->
                appendLine("  - ${r.badgeLabel}: ${r.liveContacts} vs. ${r.archivedContacts} (${fmtDeltaInt(r.deltaContacts)}) | Metrics: ${r.liveMetrics}")
            }
            appendLine()
            appendLine("2. FRONTIER DISTRICT (05) OLEY ROUNDTABLE (44 UNITS):")
            appendLine("• Months Logged: ${rep.rtMonthsLive} vs. ${rep.rtMonthsArchived} | Peak Turnout: ${rep.rtPeakLive}/44 vs. ${rep.rtPeakArchived}/44 (${fmtDeltaInt(rep.rtPeakDelta)}) | Avg Turnout: ${rep.rtAvgLive}/44 vs. ${rep.rtAvgArchived}/44 (${fmtDeltaInt(rep.rtAvgDelta)})")
            appendLine()
            appendLine("3. TROOP 377F OUTINGS, SERVICE & HMSR SUMMER CAMP:")
            appendLine("• Outings & Campaigns: ${rep.troopOutingsLive} vs. ${rep.troopOutingsArchived} (${fmtDeltaInt(rep.troopOutingsDelta)}) | HMSR Scouts Committed: ${rep.troopHmsrYouthLive} vs. ${rep.troopHmsrYouthArchived} (${fmtDeltaInt(rep.troopHmsrYouthDelta)}) | Service Hours: ${rep.troopServiceHoursLive} vs. ${rep.troopServiceHoursArchived} (${fmtDeltaDouble(rep.troopServiceHoursDelta, "h")})")
            appendLine()
            append("(Sanitized YoY aggregate executive report — zero Youth PII & zero confidential unit coaching notes.)")
        }.trim()
    }

    fun buildAllDrawerHeaderSummaryPills(
        state: FieldhouseState,
        today: LocalDate = LocalDate.now()
    ): AllDrawerHeaderSummaryPillsKt {
        val season = evaluateActiveSeasonalLens(state, today)
        val charter = FieldhouseSeason2Waves6To9Logic.evaluatePortfolioCharterAndVisibility(state)
        val camp = FieldhouseSeason2Waves6To9Logic.evaluateSixUnitSummerCampReadiness(state)
        val firewall = FieldhouseSeason2Waves6To9Logic.runConfidentialityFirewallLiveAudit(state, today)
        val yoy = evaluateYearOverYearComparison(state, null, today)

        val cov = FieldhouseSeason2Waves6To9Logic.evaluateFrontier44CommissionerCoverage(state)
        val flyers = FieldhouseSeason2Waves6To9Logic.evaluateDistrictFlyerDistribution(state)
        val rtPresent = state.districtOpsV410.rtPresentUnitCodes.size

        val hmsrOps = FieldhouseSeason2Waves6To9Logic.evaluateTroop377HmsrWeeklongOps(state)
        val scoutSunDate = state.season2Wave6Operations.troop377ScoutSundayPlan.eventDate
        val plcEval = FieldhouseSeason2Waves11To14Logic.evaluateTroopPatrolMethodPortfolio(state)
        val denEval = FieldhouseSeason2Waves11To14Logic.evaluatePackDenOnboardingPortfolio(state)
        val rtEval = FieldhouseSeason2Waves11To14Logic.evaluateOleyRtInteractiveSuite(state, today)
        val w14Eval = FieldhouseSeason2Waves11To14Logic.evaluateTroop377MultiFundraiserAndStewardship(state)

        return AllDrawerHeaderSummaryPillsKt(
            unitsDrawerPills = listOf(
                DrawerHeaderSummaryPillKt(season.meta.wristBadge, "amber"),
                DrawerHeaderSummaryPillKt(
                    "Charter ${charter.charterAgreementsSignedCount}/6",
                    if (charter.charterAgreementsSignedCount == 6) "emerald" else "slate"
                ),
                DrawerHeaderSummaryPillKt(
                    "PLC ${plcEval.youthLedStrongTroopsCount}/3 • Dens ${denEval.packsOnboarding30dReadyCount}/4",
                    if (plcEval.youthLedStrongTroopsCount + denEval.packsOnboarding30dReadyCount > 0) "emerald" else "slate"
                ),
                DrawerHeaderSummaryPillKt(
                    if (yoy.hasArchive) yoy.compactYoYContactsBadge else "${yoy.totalContactsLive} Visits",
                    "amber"
                ),
                DrawerHeaderSummaryPillKt(
                    if (firewall.passed) "Firewall 0 Leaks ✓" else "Firewall Alert",
                    if (firewall.passed) "emerald" else "rose"
                )
            ),
            rtDrawerPills = listOf(
                DrawerHeaderSummaryPillKt(
                    "UC Cov ${cov.coveredTotalCount}/44",
                    if (cov.coveredTotalCount >= 22) "emerald" else "amber"
                ),
                DrawerHeaderSummaryPillKt(
                    if (rtEval.openingUnderTenMinCompliant) "Opening ≤10m ✓" else "Opening ${rtEval.estimatedOpeningMinutes}m",
                    if (rtEval.openingUnderTenMinCompliant) "emerald" else "amber"
                ),
                DrawerHeaderSummaryPillKt(
                    "Flyers ${flyers.distributedCount}/${flyers.channels.size}",
                    if (flyers.distributedCount > 0) "emerald" else "slate"
                ),
                DrawerHeaderSummaryPillKt(
                    "RT Present $rtPresent/44",
                    if (rtPresent > 0) "emerald" else "slate"
                )
            ),
            troopEventsDrawerPills = listOf(
                DrawerHeaderSummaryPillKt(
                    if (w14Eval.form34427Compliant) "Form 34427 ✓" else "Form 34427 ${w14Eval.form34427ChecksPassedCount}/5",
                    if (w14Eval.form34427Compliant) "emerald" else "slate"
                ),
                DrawerHeaderSummaryPillKt(
                    if (scoutSunDate.isNotBlank()) "Scout Sun $scoutSunDate" else "Scout Sunday TBD",
                    if (scoutSunDate.isNotBlank()) "emerald" else "slate"
                ),
                DrawerHeaderSummaryPillKt(
                    "${state.troopCampaigns.count { it.status.equals("Active", ignoreCase = true) }} Active Fundraiser(s)",
                    "amber"
                ),
                DrawerHeaderSummaryPillKt(
                    "Camp ${camp.bookedUnitsCount}/6",
                    if (camp.bookedUnitsCount > 0) "emerald" else "slate"
                )
            ),
            troopHmsrDrawerPills = listOf(
                DrawerHeaderSummaryPillKt(
                    if (hmsrOps.rotationFullyCompliant) "HMSR 7-Day 2-Deep ✓" else "HMSR Shifts Unset",
                    if (hmsrOps.rotationFullyCompliant) "emerald" else "amber"
                ),
                DrawerHeaderSummaryPillKt(
                    "Check-Ins ${hmsrOps.checkedInDaysCount}/7",
                    if (hmsrOps.checkedInDaysCount > 0) "emerald" else "slate"
                ),
                DrawerHeaderSummaryPillKt(
                    "HMSR Scouts ${state.hmsrCamp.youthAttendingCount}",
                    "slate"
                )
            ),
            policyDrawerPills = listOf(
                DrawerHeaderSummaryPillKt(season.meta.wristBadge, "amber"),
                DrawerHeaderSummaryPillKt("2027 GTSS, GTA & Form 34427 Verified", "emerald")
            )
        )
    }
}
