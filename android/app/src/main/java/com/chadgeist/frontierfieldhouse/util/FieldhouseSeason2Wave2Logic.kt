package com.chadgeist.frontierfieldhouse.util

import com.chadgeist.frontierfieldhouse.model.*
import java.time.Instant
import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

data class MetricColumnDeltaKt(
    val key: String,
    val shortLabel: String,
    val currentValue: String,
    val previousValue: String,
    val numericCurrent: Double?,
    val numericDelta: Double?,
    val direction: String, // "up" | "down" | "flat" | "new" | "empty"
    val deltaBadge: String,
    val barHeightPct: Int
)

data class UnitMetricsTrendRowKt(
    val unitId: String,
    val badgeLabel: String,
    val programType: String,
    val enteredCount: Int,
    val snapshotCount: Int,
    val latestSnapshotDate: String,
    val columns: List<MetricColumnDeltaKt>,
    val positiveDeltaColumnsCount: Int,
    val decliningColumnsCount: Int,
    val canStampSnapshot: Boolean
)

data class PortfolioMetricsTrendSummaryKt(
    val rows: List<UnitMetricsTrendRowKt>,
    val unitsWithMetricsCount: Int,
    val unitsWithSnapshotsCount: Int,
    val totalPositiveDeltasCount: Int,
    val compactBadge: String
)

data class UnitCadenceForecastRowKt(
    val unitId: String,
    val badgeLabel: String,
    val loggedContactsInWindow: Int,
    val annualTargetContacts: Int,
    val plannedAdditional90d: Int,
    val projectedWindowContacts: Int,
    val onTrackForFivePlus: Boolean,
    val daysSinceLastContact: Int?,
    val seasonalPriorityFocus: String,
    val targetNextVisitMonth: String,
    val charterExpiresOn: String,
    val feb2028CommonCycleAligned: Boolean
)

data class PortfolioSeasonalCadenceSummaryKt(
    val windowLabel: String,
    val rows: List<UnitCadenceForecastRowKt>,
    val unitsOnFivePlusPaceCount: Int,
    val feb2028AlignedUnitsCount: Int,
    val totalProjectedContacts: Int,
    val compactBadge: String
)

data class FrontierDistrictMomentumEvaluationKt(
    val tonightPresentTotal: Int,
    val tonightPacksPresent: Int,
    val tonightTroopsPresent: Int,
    val latestArchivedMonthIso: String,
    val monthOverMonthDelta: Int?,
    val targetTurnoutGap: Int,
    val targets: FrontierDistrictMomentumTargetsKt,
    val compactBadge: String
)

data class DistrictEventCapacityEvaluationKt(
    val plan: DistrictEventCapacityForecastPlanKt,
    val projectedYouthCount: Int,
    val projectedPatrolsOrDensCount: Int,
    val recommendedStationsCount: Int,
    val recommendedAdultStaffMin: Int,
    val isConfigured: Boolean,
    val compactBadge: String
)

data class Troop377SeasonalRunwayEvaluationKt(
    val plan: Troop377SeasonalRunwayPlanKt,
    val projectedScoutsPerCampout: Int,
    val sixMonthCampoutSubsidyNeedDollars: Double,
    val totalSixMonthBudgetNeedDollars: Double,
    val netFundraiserProceedsDollars: Double,
    val totalAvailableRunwayDollars: Double,
    val surplusOrGapDollars: Double,
    val isRunwayFunded: Boolean,
    val isConfigured: Boolean,
    val compactBadge: String
)

data class Transition2027TimelineMilestoneKt(
    val id: String,
    val shortTitle: String,
    val effectiveWindow: String,
    val verdictBadge: String,
    val ruleSummary: String,
    val myScoutingAndScoutbookAction: String,
    val citation: String
)

object FieldhouseSeason2Wave2Logic {

    val SEASONAL_UNIT_FOCUS_PRESETS: List<String> = listOf(
        "Spring Crossover",
        "Summer Camp Prep",
        "Fall Join Night",
        "Renewal & YPT Alignment",
        "Steady Monthly Check-In"
    )

    private val METRIC_COLUMNS: List<Pair<String, String>> = listOf(
        "training" to "Training",
        "size" to "Size",
        "growth" to "Growth",
        "advancementsLeadership" to "Adv / Ldr",
        "outdoorSuperActivity" to "Outdoor",
        "retention" to "Retention"
    )

    private fun readMetricField(m: OfficialUnitMetricsKt, key: String): String {
        return when (key) {
            "training" -> m.training.trim()
            "size" -> m.size.trim()
            "growth" -> m.growth.trim()
            "advancementsLeadership" -> m.advancementsLeadership.trim()
            "outdoorSuperActivity" -> m.outdoorSuperActivity.trim()
            "retention" -> m.retention.trim()
            else -> ""
        }
    }

    fun parseNumericMetricToken(raw: String): Double? {
        val clean = raw.trim()
        if (clean.isEmpty()) return null
        val match = Regex("[-+]?\\d+(?:\\.\\d+)?").find(clean) ?: return null
        return match.value.toDoubleOrNull()
    }

    // =========================================================================
    // 1. 6-METRIC TREND SPARKLINE & SNAPSHOT DELTA ANALYZER
    //    (Strictly excludes confidentialCoachingNote!)
    // =========================================================================

    private fun findComparisonBaselineMetrics(
        current: OfficialUnitMetricsKt,
        history: List<OfficialUnitMetricsSnapshotKt>
    ): Pair<OfficialUnitMetricsKt?, String> {
        if (history.isEmpty()) return null to ""
        val sorted = history.sortedByDescending { it.recordedDate }
        val latest = sorted.first()
        val sameAsCurrent = METRIC_COLUMNS.all { (k, _) ->
            readMetricField(latest.metrics, k) == readMetricField(current, k)
        }
        return if (sameAsCurrent && sorted.size >= 2) {
            sorted[1].metrics to latest.recordedDate
        } else {
            latest.metrics to latest.recordedDate
        }
    }

    fun evaluatePortfolioMetricsTrends(state: FieldhouseState): PortfolioMetricsTrendSummaryKt {
        val rows = FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.map { spec ->
            val unit = state.units.firstOrNull { it.id == spec.unitId }
            val current = unit?.unitMetrics ?: OfficialUnitMetricsKt()
            val history = unit?.unitMetricsHistory ?: emptyList()
            val (baseline, latestDate) = findComparisonBaselineMetrics(current, history)

            val cols = METRIC_COLUMNS.map { (key, shortLabel) ->
                val curVal = readMetricField(current, key)
                val prevVal = if (baseline != null) readMetricField(baseline, key) else ""
                val curNum = parseNumericMetricToken(curVal)
                val prevNum = parseNumericMetricToken(prevVal)

                var direction = "empty"
                var numericDelta: Double? = null
                var deltaBadge = "—"

                if (curVal.isNotEmpty()) {
                    if (prevVal.isEmpty()) {
                        direction = "new"
                        deltaBadge = "New"
                    } else if (curNum != null && prevNum != null) {
                        val diff = ((curNum - prevNum) * 10.0).roundToInt() / 10.0
                        numericDelta = diff
                        val fmt = if (diff % 1.0 == 0.0) diff.toInt().toString() else diff.toString()
                        when {
                            diff > 0.0 -> {
                                direction = "up"
                                deltaBadge = "▲ +$fmt"
                            }
                            diff < 0.0 -> {
                                direction = "down"
                                deltaBadge = "▼ $fmt"
                            }
                            else -> {
                                direction = "flat"
                                deltaBadge = "= 0"
                            }
                        }
                    } else {
                        direction = if (curVal == prevVal) "flat" else "new"
                        deltaBadge = if (curVal == prevVal) "=" else "Updated"
                    }
                }

                val barPct = when {
                    curNum != null -> abs(curNum).roundToInt().coerceIn(18, 100)
                    curVal.isNotEmpty() -> 65
                    else -> 12
                }

                MetricColumnDeltaKt(
                    key = key,
                    shortLabel = shortLabel,
                    currentValue = curVal.ifEmpty { "—" },
                    previousValue = prevVal.ifEmpty { "—" },
                    numericCurrent = curNum,
                    numericDelta = numericDelta,
                    direction = direction,
                    deltaBadge = deltaBadge,
                    barHeightPct = barPct
                )
            }

            UnitMetricsTrendRowKt(
                unitId = spec.unitId,
                badgeLabel = spec.badgeLabel,
                programType = spec.program,
                enteredCount = current.enteredCount,
                snapshotCount = history.size,
                latestSnapshotDate = latestDate,
                columns = cols,
                positiveDeltaColumnsCount = cols.count { it.direction == "up" },
                decliningColumnsCount = cols.count { it.direction == "down" },
                canStampSnapshot = current.enteredCount > 0
            )
        }

        val withMetrics = rows.count { it.enteredCount > 0 }
        val withSnapshots = rows.count { it.snapshotCount > 0 }
        val totalGains = rows.sumOf { it.positiveDeltaColumnsCount }

        return PortfolioMetricsTrendSummaryKt(
            rows = rows,
            unitsWithMetricsCount = withMetrics,
            unitsWithSnapshotsCount = withSnapshots,
            totalPositiveDeltasCount = totalGains,
            compactBadge = "Snapshots $withSnapshots/6 • $totalGains Gains"
        )
    }

    fun stampUnitMetricsHistorySnapshot(
        unit: FrontierUnit,
        todayIso: String,
        note: String = "",
        nowIso: String = Instant.now().toString()
    ): FrontierUnit {
        if (unit.unitMetrics.enteredCount == 0) return unit
        val snap = OfficialUnitMetricsSnapshotKt(
            id = "msnap-${unit.id}-$todayIso-${System.currentTimeMillis()}",
            recordedDate = todayIso,
            metrics = unit.unitMetrics,
            note = note.trim()
        )
        val filtered = unit.unitMetricsHistory.filterNot { it.recordedDate == todayIso }
        return unit.copy(
            unitMetricsHistory = (listOf(snap) + filtered).sortedByDescending { it.recordedDate },
            updatedAt = nowIso
        )
    }

    fun buildMetricsTrendBriefText(state: FieldhouseState, scopedUnitId: String? = null): String {
        val profile = state.profileOverride
        val summary = evaluatePortfolioMetricsTrends(state)
        val targets = if (scopedUnitId != null) summary.rows.filter { it.unitId == scopedUnitId } else summary.rows
        return buildString {
            if (scopedUnitId != null && targets.isNotEmpty()) {
                appendLine("UNIT METRICS TREND & SNAPSHOT BRIEF — ${targets.first().badgeLabel.uppercase()}")
            } else {
                appendLine("FRONTIER 6-UNIT METRICS TREND & SNAPSHOT SUMMARY")
            }
            appendLine("Prepared by: ${profile.name}, Unit Commissioner (${profile.district})")
            appendLine()
            targets.forEach { r ->
                val snapTag = if (r.snapshotCount > 0) {
                    "${r.snapshotCount} snapshot(s), latest ${r.latestSnapshotDate}"
                } else {
                    "No historical snapshot stamped yet"
                }
                appendLine("• ${r.badgeLabel} (${r.enteredCount}/6 Metrics • $snapTag):")
                val parts = r.columns.joinToString(" | ") { c ->
                    val suffix = if (c.direction != "empty") " [${c.deltaBadge}]" else ""
                    "${c.shortLabel}: ${c.currentValue}$suffix"
                }
                appendLine("  $parts")
            }
        }.trim()
    }

    // =========================================================================
    // 2. 90-DAY SEASONAL VISIT CADENCE & FEB 2028 COMMON RENEWAL FORECAST
    //    (Strictly excludes confidentialCoachingNote!)
    // =========================================================================

    fun evaluatePortfolioSeasonalCadenceForecast(
        state: FieldhouseState,
        today: LocalDate = LocalDate.now()
    ): PortfolioSeasonalCadenceSummaryKt {
        val s2w2 = state.season2Wave2Operations
        val window = FieldhouseV340Logic.getActiveYearWindow(
            state.contacts,
            state.commissionerRecognition.useScoutingYear,
            today
        )

        val rows = FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.map { spec ->
            val unit = state.units.firstOrNull { it.id == spec.unitId }
            val plan = s2w2.unitSeasonalForecastByUnit[spec.unitId]
                ?: UnitSeasonalCadenceForecastPlanKt(unitId = spec.unitId)
            val unitContacts = state.contacts
                .filter { it.unitId == spec.unitId }
                .sortedByDescending { it.contactDate }
            val loggedInWindow = unitContacts.count {
                FieldhouseV340Logic.isContactInActiveWindow(it.contactDate, window)
            }
            val targetContacts = unit?.annualTargetContacts ?: 5
            val planned90d = plan.plannedAdditionalContacts90d.coerceIn(0, 12)
            val projected = loggedInWindow + planned90d
            val daysSince = FieldhouseDomainLogic.daysSinceContact(
                unitContacts.firstOrNull()?.contactDate,
                today
            )?.toInt()

            UnitCadenceForecastRowKt(
                unitId = spec.unitId,
                badgeLabel = spec.badgeLabel,
                loggedContactsInWindow = loggedInWindow,
                annualTargetContacts = targetContacts,
                plannedAdditional90d = planned90d,
                projectedWindowContacts = projected,
                onTrackForFivePlus = projected >= targetContacts,
                daysSinceLastContact = daysSince,
                seasonalPriorityFocus = plan.seasonalPriorityFocus,
                targetNextVisitMonth = plan.targetNextVisitMonth,
                charterExpiresOn = unit?.charterExpiresOn.orEmpty().trim(),
                feb2028CommonCycleAligned = plan.feb2028CommonCycleAligned
            )
        }

        val onPace = rows.count { it.onTrackForFivePlus }
        val feb28 = rows.count { it.feb2028CommonCycleAligned }
        val totalProj = rows.sumOf { it.projectedWindowContacts }

        return PortfolioSeasonalCadenceSummaryKt(
            windowLabel = window.pillLabel,
            rows = rows,
            unitsOnFivePlusPaceCount = onPace,
            feb2028AlignedUnitsCount = feb28,
            totalProjectedContacts = totalProj,
            compactBadge = "5+ Pace $onPace/6 • Feb '28 $feb28/6"
        )
    }

    fun buildSeasonalCadenceForecastText(
        state: FieldhouseState,
        today: LocalDate = LocalDate.now()
    ): String {
        val profile = state.profileOverride
        val summary = evaluatePortfolioSeasonalCadenceForecast(state, today)
        return buildString {
            appendLine("FRONTIER 6-UNIT 90-DAY VISIT CADENCE & FEB 2028 RENEWAL FORECAST (${summary.windowLabel})")
            appendLine("Unit Commissioner: ${profile.name} (#${profile.bsaId}) — ${profile.district}")
            appendLine("Portfolio Pace: ${summary.unitsOnFivePlusPaceCount}/6 units on 5+ contact pace (${summary.totalProjectedContacts} projected contacts) • ${summary.feb2028AlignedUnitsCount}/6 Feb 2028 cycle aligned")
            appendLine()
            summary.rows.forEach { r ->
                val focus = r.seasonalPriorityFocus.ifBlank { "Seasonal check-in" }
                val nextMo = if (r.targetNextVisitMonth.isNotBlank()) " • Next target: ${r.targetNextVisitMonth}" else ""
                val feb28 = when {
                    r.feb2028CommonCycleAligned -> "Feb 2028 Aligned ✓"
                    r.charterExpiresOn.isNotBlank() -> "Charter ${r.charterExpiresOn}"
                    else -> "Feb 2028 cycle pending"
                }
                appendLine("• ${r.badgeLabel}: ${r.loggedContactsInWindow} logged + ${r.plannedAdditional90d} planned (90d) = ${r.projectedWindowContacts}/${r.annualTargetContacts} • $focus$nextMo • $feb28")
            }
        }.trim()
    }

    // =========================================================================
    // 3. FRONTIER DISTRICT (05) SEASONAL ENROLLMENT & RT MOMENTUM FORECAST
    //    (Strictly excludes commissionerPrivateNotes!)
    // =========================================================================

    fun evaluateFrontierDistrictMomentum(state: FieldhouseState): FrontierDistrictMomentumEvaluationKt {
        val targets = state.season2Wave2Operations.districtMomentumTargets
        val validCodes = FieldhouseWave9Logic.FRONTIER_44_UNIT_CODES.toSet()
        val tonightCodes = state.districtOpsV410.rtPresentUnitCodes
            .filter { validCodes.contains(it) }
            .distinct()
        val packsPresent = tonightCodes.count { it.startsWith("P-") }
        val troopsPresent = tonightCodes.count { it.startsWith("T-") }

        val sortedHist = state.season2Wave1Operations.rtMonthlyAttendanceHistory
            .sortedByDescending { it.monthIso }
        val latest = sortedHist.getOrNull(0)
        val prev = sortedHist.getOrNull(1)
        val momDelta = if (latest != null && prev != null) {
            latest.presentUnitCodes.size - prev.presentUnitCodes.size
        } else null

        val activeTurnout = when {
            tonightCodes.isNotEmpty() -> tonightCodes.size
            latest != null -> latest.presentUnitCodes.size
            else -> 0
        }
        val gap = maxOf(0, targets.targetRtTurnoutUnitsCount - activeTurnout)
        val deltaLabel = if (momDelta != null) {
            " (${if (momDelta >= 0) "+$momDelta" else "$momDelta"} MoM)"
        } else ""

        return FrontierDistrictMomentumEvaluationKt(
            tonightPresentTotal = tonightCodes.size,
            tonightPacksPresent = packsPresent,
            tonightTroopsPresent = troopsPresent,
            latestArchivedMonthIso = latest?.monthIso.orEmpty(),
            monthOverMonthDelta = momDelta,
            targetTurnoutGap = gap,
            targets = targets,
            compactBadge = "RT $activeTurnout/44 ($packsPresent/18 P • $troopsPresent/26 T)$deltaLabel"
        )
    }

    fun buildFrontierDistrictMomentumBriefText(state: FieldhouseState): String {
        val ev = evaluateFrontierDistrictMomentum(state)
        val t = ev.targets
        val momStr = if (ev.monthOverMonthDelta != null) {
            "${if (ev.monthOverMonthDelta >= 0) "+${ev.monthOverMonthDelta}" else "${ev.monthOverMonthDelta}"} units vs. prior archived month"
        } else {
            "Stamp 2+ months to unlock month-over-month delta"
        }
        val goalStr = if (t.targetRtTurnoutUnitsCount > 0) {
            "${t.targetRtTurnoutUnitsCount}/44 units (${if (ev.targetTurnoutGap == 0) "Goal Met ✓" else "${ev.targetTurnoutGap} more units to target"})"
        } else "Not set yet"

        return buildString {
            appendLine("FRONTIER DISTRICT (05) SEASONAL MOMENTUM & ROUNDTABLE TURNOUT FORECAST")
            appendLine("• Active Oley Roundtable Turnout: ${ev.tonightPresentTotal}/44 units (${ev.tonightPacksPresent}/18 Packs • ${ev.tonightTroopsPresent}/26 Troops/0022)")
            appendLine("• Multi-Month RT Trend: $momStr")
            appendLine("• Roundtable Turnout Goal: $goalStr")
            appendLine("• Spring Recruiting Packs Target: ${t.springRecruitingPacksTargetCount}/18 Packs")
            appendLine("• Summer Camp Commitment Target: ${t.summerCampTroopsTargetCount}/26 Troops")
            if (t.seasonalDistrictFocusNote.isNotBlank()) {
                append("• District Seasonal Focus: ${t.seasonalDistrictFocusNote}")
            } else {
                append("• District Seasonal Focus: Collaborative unit growth, Roundtable fellowship & outdoor readiness.")
            }
        }.trim()
    }

    // =========================================================================
    // 4. DISTRICT EVENT MULTI-YEAR ATTENDANCE & PATROL CAPACITY FORECASTER
    // =========================================================================

    fun evaluateDistrictEventCapacityForecast(state: FieldhouseState): DistrictEventCapacityEvaluationKt {
        val plan = state.season2Wave2Operations.districtEventCapacityForecast
        val growthClamped = plan.expectedGrowthPct.coerceIn(-50, 100)
        val factor = 1.0 + (growthClamped / 100.0)
        val projYouth = maxOf(0, ceil(plan.priorYearYouthCount * factor).toInt())
        val projPatrols = maxOf(0, ceil(plan.priorYearPatrolsOrDensCount * factor).toInt())
        val perSt = plan.targetPatrolsPerStation.coerceIn(1, 10)
        val stations = if (projPatrols > 0) maxOf(1, ceil(projPatrols.toDouble() / perSt.toDouble()).toInt()) else 0
        val staffMin = if (stations > 0) maxOf(4, stations * 2 + 2) else 0
        val configured = plan.eventTitle.isNotBlank() ||
            plan.priorYearYouthCount > 0 ||
            plan.priorYearPatrolsOrDensCount > 0

        return DistrictEventCapacityEvaluationKt(
            plan = plan.copy(expectedGrowthPct = growthClamped, targetPatrolsPerStation = perSt),
            projectedYouthCount = projYouth,
            projectedPatrolsOrDensCount = projPatrols,
            recommendedStationsCount = stations,
            recommendedAdultStaffMin = staffMin,
            isConfigured = configured,
            compactBadge = if (configured) {
                "$projYouth Youth • $projPatrols Patrols • $stations Stations"
            } else {
                "Enter Prior-Year Baseline to Forecast"
            }
        )
    }

    fun buildDistrictEventCapacityForecastText(state: FieldhouseState): String {
        val ev = evaluateDistrictEventCapacityForecast(state)
        val p = ev.plan
        val title = p.eventTitle.ifBlank { "Upcoming Frontier District Activity" }
        val gSign = if (p.expectedGrowthPct >= 0) "+${p.expectedGrowthPct}%" else "${p.expectedGrowthPct}%"
        return buildString {
            appendLine("FRONTIER DISTRICT EVENT CAPACITY & STATION FORECAST — ${title.uppercase()}")
            appendLine("• Prior-Year Baseline: ${p.priorYearYouthCount} youth across ${p.priorYearPatrolsOrDensCount} patrols/dens")
            appendLine("• Seasonal Growth Assumption: $gSign")
            appendLine("• Projected Turnout: ${ev.projectedYouthCount} youth • ${ev.projectedPatrolsOrDensCount} patrols/dens")
            appendLine("• Station & Lane Sizing (${p.targetPatrolsPerStation} patrols/station): ${ev.recommendedStationsCount} active stations recommended")
            append("• GTSS Two-Deep Staff Minimum: ${ev.recommendedAdultStaffMin} registered adults (2 per station + 2 HQ/First Aid)")
        }.trim()
    }

    // =========================================================================
    // 5. TROOP 377F SEASONAL OUTING TURNOUT & FUNDRAISING RUNWAY FORECASTER
    // =========================================================================

    fun evaluateTroop377SeasonalRunway(state: FieldhouseState): Troop377SeasonalRunwayEvaluationKt {
        val plan = state.season2Wave2Operations.troop377SeasonalRunway
        val settlement = FieldhouseWave5Logic.evaluateTroop377FundraiserSettlement(state)
        val netFundraiser = maxOf(0.0, settlement.netTroopProceeds)

        val turnoutClamped = plan.projectedOutingTurnoutPct.coerceIn(0, 100)
        val projScouts = ((maxOf(0, plan.activeYouthRosterCount) * turnoutClamped) / 100.0).roundToInt()
        val campouts = plan.plannedCampoutsNext6Months.coerceIn(0, 24)
        val subsidy = maxOf(0.0, plan.estimatedSubsidyPerScoutPerCampoutDollars)
        val campoutNeed = ((projScouts * campouts * subsidy) * 100.0).roundToInt() / 100.0
        val summerNeed = maxOf(0.0, plan.targetSummerCampReserveDollars)
        val totalNeed = ((campoutNeed + summerNeed) * 100.0).roundToInt() / 100.0
        val currentReserve = maxOf(0.0, plan.currentEventReserveDollars)
        val available = ((currentReserve + netFundraiser) * 100.0).roundToInt() / 100.0
        val surplusOrGap = ((available - totalNeed) * 100.0).roundToInt() / 100.0

        val configured = plan.activeYouthRosterCount > 0 ||
            campouts > 0 ||
            summerNeed > 0.0 ||
            available > 0.0
        val funded = configured && surplusOrGap >= 0.0

        val badge = when {
            !configured -> "Enter Roster & 6-Mo Outing Plan"
            funded -> "Runway Funded ✓ (+\$${surplusOrGap.roundToInt()})"
            else -> "Fundraising Gap -\$${abs(surplusOrGap).roundToInt()}"
        }

        return Troop377SeasonalRunwayEvaluationKt(
            plan = plan,
            projectedScoutsPerCampout = projScouts,
            sixMonthCampoutSubsidyNeedDollars = campoutNeed,
            totalSixMonthBudgetNeedDollars = totalNeed,
            netFundraiserProceedsDollars = netFundraiser,
            totalAvailableRunwayDollars = available,
            surplusOrGapDollars = surplusOrGap,
            isRunwayFunded = funded,
            isConfigured = configured,
            compactBadge = badge
        )
    }

    fun buildTroop377SeasonalRunwayText(state: FieldhouseState): String {
        val ev = evaluateTroop377SeasonalRunway(state)
        val p = ev.plan
        fun usd(v: Double) = String.format(Locale.US, "%.2f", v)
        return buildString {
            appendLine("TROOP 377F 6-MONTH OUTING TURNOUT & FUNDRAISING RUNWAY FORECAST")
            appendLine("• Active Youth Roster & Turnout Forecast: ${p.activeYouthRosterCount} youth @ ${p.projectedOutingTurnoutPct}% = ~${ev.projectedScoutsPerCampout} Scouts/outing")
            appendLine("• 6-Month Campout Program Need (${p.plannedCampoutsNext6Months} campouts @ \$${usd(p.estimatedSubsidyPerScoutPerCampoutDollars)}/Scout): \$${usd(ev.sixMonthCampoutSubsidyNeedDollars)}")
            appendLine("• 2027 HMSR Summer Camp Reserve Target: \$${usd(p.targetSummerCampReserveDollars)}")
            appendLine("• Total 6-Month Program Need: \$${usd(ev.totalSixMonthBudgetNeedDollars)}")
            appendLine("• Available Funds (Reserve \$${usd(p.currentEventReserveDollars)} + Net Fundraiser \$${usd(ev.netFundraiserProceedsDollars)}): \$${usd(ev.totalAvailableRunwayDollars)}")
            val pos = if (ev.surplusOrGapDollars >= 0.0) {
                "+\$${usd(ev.surplusOrGapDollars)} Surplus ✓"
            } else {
                "-\$${usd(abs(ev.surplusOrGapDollars))} Fundraising Target Gap"
            }
            appendLine("• Net Runway Position: $pos")
            if (p.treasurerRunwayNote.isNotBlank()) {
                append("• Committee / Treasurer Note: ${p.treasurerRunwayNote}")
            }
        }.trim()
    }

    // =========================================================================
    // 6. 2027 RENEWAL, PRORATION & ADVANCEMENT TRANSITION TIMELINE CALCULATOR
    // =========================================================================

    val TRANSITION_2027_TIMELINE_MILESTONES: List<Transition2027TimelineMilestoneKt> = listOf(
        Transition2027TimelineMilestoneKt(
            id = "jan-1-2027-zero-grace-membership",
            shortTitle = "Jan 1 Zero-Grace Cutover",
            effectiveWindow = "Effective January 1, 2027 (Grace Ended Dec 31, 2026)",
            verdictBadge = "ACTIVE REGISTRATION REQUIRED",
            ruleSummary = "Scouting America eliminated the legacy 60-day post-expiration membership grace period after December 31, 2026. Beginning January 1, 2027, youth and adult leaders must hold active current registration to participate in meetings, campouts, boards of review, or two-deep leadership.",
            myScoutingAndScoutbookAction = "Check my.scouting Organization Manager -> Member Roster for any lapsed or 'Pending Council Sync' paid renewals before weekend outings; escalate stuck paid receipts immediately to Frontier DE Abby Wertman.",
            citation = "Scouting America 2027 Membership Renewal & Registration Policy"
        ),
        Transition2027TimelineMilestoneKt(
            id = "gta-2027-advancement-grandfathering",
            shortTitle = "GTA 7.0.4.3 Rank/Badge Cutover",
            effectiveWindow = "January 1, 2027 Requirement Revision Window",
            verdictBadge = "UNDERWAY SCOUTS GRANDFATHERED",
            ruleSummary = "Scouts who began actual work on a rank or merit badge before January 1, 2027 may continue to completion under the previous requirements unless Scouting America explicitly mandates an immediate safety override. Scouts starting a new rank or badge on or after January 1, 2027 must use the 2027 requirements.",
            myScoutingAndScoutbookAction = "Verify requirement version toggle in Scoutbook+ so Scouts already underway prior to Jan 1, 2027 keep their in-progress sign-offs without re-doing completed requirements.",
            citation = "Guide to Advancement Sections 4.0.0.1 & 7.0.4.3"
        ),
        Transition2027TimelineMilestoneKt(
            id = "feb-2028-common-unit-renewal-cycle",
            shortTitle = "Feb 2028 Common Charter Cycle",
            effectiveWindow = "2027 Bridge -> Common February 2028 Unit Renewal",
            verdictBadge = "UNIT-MANAGED ALIGNMENT",
            ruleSummary = "Hawk Mountain Council and Scouting America are aligning unit charter renewals onto a common February 2028 unit-managed renewal cycle while individual youth/adult annual memberships renew on their anniversary or unit-pay election.",
            myScoutingAndScoutbookAction = "Confirm Institutional Head / COR email currency and Unit-Pay vs. Family-Pay setting in my.scouting 60 days ahead of charter anniversary so alignment to February 2028 processes smoothly.",
            citation = "Hawk Mountain Council & Scouting America 2027–2028 Charter Renewal Guidance"
        ),
        Transition2027TimelineMilestoneKt(
            id = "safeguarding-and-5yr-stca-recert",
            shortTitle = "YPT & 5-Yr Short-Term Camp Admin",
            effectiveWindow = "Effective January 2027 Ongoing",
            verdictBadge = "NO EXPIRED YPT / 5-YR STCA",
            ruleSummary = "All registered adults must maintain unbroken SAFEguarding Youth / YPT currency (zero grace period) and Merit Badge Counselor-only registration never counts toward unit two-deep leadership. National Camping School Short-Term Camp Administrator (STCA) certification moves to a 5-year certificate term starting January 2027.",
            myScoutingAndScoutbookAction = "Pull the my.scouting Training Manager YPT Aging Report 60 days ahead of expiration and verify an active 5-year STCA is assigned for any district camporee or 1–3 night council/district event.",
            citation = "Early 2027 Guide to Safe Scouting & National Camping School Standards"
        ),
        Transition2027TimelineMilestoneKt(
            id = "aol-to-troop-crossover-transfer",
            shortTitle = "AOL-to-Troop Online Transfer",
            effectiveWindow = "Spring 2027 Crossover Window (Feb–Apr)",
            verdictBadge = "IN-COUNCIL TRANSFER — NO RE-FEE",
            ruleSummary = "Arrow of Light youth holding active current registration in a Frontier Pack transfer online into a Scouts BSA Troop via my.scouting without paying a duplicate national registration fee; their existing annual membership expiration date carries forward to the Troop.",
            myScoutingAndScoutbookAction = "Have parents or the Pack Key-3 trigger the online Transfer in my.scouting / Scoutbook+ right after the crossover bridge ceremony, and confirm Troop Key-3 accepts the transfer within 7 days.",
            citation = "Scouting America Youth Transfer & Guide to Advancement AOL Bridging Rules"
        )
    )

    fun getTransition2027TimelineMilestone(milestoneId: String): Transition2027TimelineMilestoneKt {
        return TRANSITION_2027_TIMELINE_MILESTONES.firstOrNull { it.id == milestoneId }
            ?: TRANSITION_2027_TIMELINE_MILESTONES.first()
    }

    fun formatTransition2027TimelineShareText(m: Transition2027TimelineMilestoneKt): String {
        return buildString {
            appendLine("2027–2028 SCOUTING AMERICA TRANSITION RULING — ${m.shortTitle.uppercase()}")
            appendLine("Window: ${m.effectiveWindow} | Status: ${m.verdictBadge}")
            appendLine("• Policy Rule: ${m.ruleSummary}")
            appendLine("• my.scouting / Scoutbook+ Action: ${m.myScoutingAndScoutbookAction}")
            append("Citation: ${m.citation}")
        }.trim()
    }
}
