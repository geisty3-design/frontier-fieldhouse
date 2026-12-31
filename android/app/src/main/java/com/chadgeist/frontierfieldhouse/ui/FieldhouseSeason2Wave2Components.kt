package com.chadgeist.frontierfieldhouse.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chadgeist.frontierfieldhouse.model.*
import com.chadgeist.frontierfieldhouse.ui.components.BentoCard
import com.chadgeist.frontierfieldhouse.ui.components.SmallActionPill
import com.chadgeist.frontierfieldhouse.ui.components.TonalListTile
import com.chadgeist.frontierfieldhouse.ui.theme.Gold400
import com.chadgeist.frontierfieldhouse.ui.theme.Pine950
import com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave2Logic
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt

private val EmeraldTrendReady = Color(0xFF34D399)
private val RoseTrendAlert = Color(0xFFFB7185)

private fun copyFieldClipS2W2(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

// ============================================================================
// 1. 6-METRIC TREND SPARKLINE & SNAPSHOT DELTA ANALYZER
// ============================================================================

@Composable
fun UnitMetricsTrendAndSparklineBentoCard(
    state: FieldhouseState,
    scopedUnitId: String? = null,
    onUpdateUnit: (FrontierUnit) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val summary = remember(state.units) {
        FieldhouseSeason2Wave2Logic.evaluatePortfolioMetricsTrends(state)
    }
    val visibleRows = remember(summary.rows, scopedUnitId) {
        if (scopedUnitId != null) summary.rows.filter { it.unitId == scopedUnitId } else summary.rows
    }
    val todayIso = remember { LocalDate.now().toString() }

    BentoCard {
        Text(
            text = "MY.SCOUTING UNIT METRICS TREND ANALYTICS",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "6-Metric Trend Sparkbars & Snapshot Deltas",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${summary.compactBadge} • Compares entered metrics against dated history snapshots",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        visibleRows.forEach { row ->
            val unitObj = state.units.firstOrNull { it.id == row.unitId }
            TonalListTile {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${row.badgeLabel} (${row.programType})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Gold400
                        )
                        Text(
                            text = if (row.snapshotCount > 0) {
                                "${row.enteredCount}/6 entered • ${row.snapshotCount} snap(s), latest ${row.latestSnapshotDate}"
                            } else {
                                "${row.enteredCount}/6 entered • No baseline snapshot yet"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (unitObj != null) {
                        SmallActionPill(
                            text = "Stamp",
                            icon = Icons.Rounded.CameraAlt,
                            enabled = row.canStampSnapshot,
                            onClick = {
                                val nextUnit = FieldhouseSeason2Wave2Logic.stampUnitMetricsHistorySnapshot(
                                    unit = unitObj,
                                    todayIso = todayIso
                                )
                                onUpdateUnit(nextUnit)
                                onToast("Stamped $todayIso metrics snapshot for ${row.badgeLabel}")
                            }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    row.columns.forEach { col ->
                        val barColor = when (col.direction) {
                            "up" -> EmeraldTrendReady
                            "down" -> RoseTrendAlert
                            "empty" -> MaterialTheme.colorScheme.surfaceVariant
                            else -> Gold400
                        }
                        val deltaColor = when (col.direction) {
                            "up" -> EmeraldTrendReady
                            "down" -> RoseTrendAlert
                            "new" -> Gold400
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                                .padding(vertical = 6.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .height(28.dp)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(10.dp)
                                        .fillMaxHeight(col.barHeightPct / 100f)
                                        .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                        .background(barColor)
                                )
                            }
                            Text(
                                text = col.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                            Text(
                                text = col.currentValue,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                            Text(
                                text = col.deltaBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = deltaColor,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        SmallActionPill(
            text = "Copy Unit Metrics Trend Brief",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseSeason2Wave2Logic.buildMetricsTrendBriefText(state, scopedUnitId)
                copyFieldClipS2W2(context, "Metrics Trend Brief", txt)
                onToast("Copied Unit Metrics Trend & Snapshot Brief")
            }
        )
    }
}

// ============================================================================
// 2. 90-DAY SEASONAL VISIT CADENCE & FEB 2028 COMMON RENEWAL FORECAST
// ============================================================================

@Composable
fun SeasonalVisitCadenceAndFeb2028ForecastBentoCard(
    state: FieldhouseState,
    onUpdateSeason2Wave2: (Season2Wave2OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val s2w2 = state.season2Wave2Operations
    val summary = remember(state.units, state.contacts, state.commissionerRecognition, s2w2.unitSeasonalForecastByUnit) {
        FieldhouseSeason2Wave2Logic.evaluatePortfolioSeasonalCadenceForecast(state)
    }

    fun patchUnit(
        unitId: String,
        transform: (UnitSeasonalCadenceForecastPlanKt) -> UnitSeasonalCadenceForecastPlanKt
    ) {
        val existing = s2w2.unitSeasonalForecastByUnit[unitId]
            ?: UnitSeasonalCadenceForecastPlanKt(unitId = unitId)
        onUpdateSeason2Wave2(
            s2w2.copy(
                unitSeasonalForecastByUnit = s2w2.unitSeasonalForecastByUnit + (unitId to transform(existing))
            )
        )
    }

    BentoCard {
        Text(
            text = "90-DAY COMMISSIONER PACING & CHARTER HORIZON",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Seasonal Visit Cadence & Feb 2028 Renewal Forecast",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${summary.compactBadge} • Projects ${summary.windowLabel} 5+ contact award pacing",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        summary.rows.forEach { row ->
            TonalListTile {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = row.badgeLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (row.onTrackForFivePlus) EmeraldTrendReady else Gold400
                    )
                    Text(
                        text = "${row.loggedContactsInWindow} logged + ${row.plannedAdditional90d} (90d) = ${row.projectedWindowContacts}/${row.annualTargetContacts}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (row.onTrackForFivePlus) EmeraldTrendReady else Gold400,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FieldhouseSeason2Wave2Logic.SEASONAL_UNIT_FOCUS_PRESETS.forEach { preset ->
                        FilterChip(
                            selected = row.seasonalPriorityFocus == preset,
                            onClick = {
                                patchUnit(row.unitId) {
                                    it.copy(seasonalPriorityFocus = if (it.seasonalPriorityFocus == preset) "" else preset)
                                }
                            },
                            label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = if (row.plannedAdditional90d == 0) "" else row.plannedAdditional90d.toString(),
                        onValueChange = { next ->
                            patchUnit(row.unitId) {
                                it.copy(plannedAdditionalContacts90d = (next.toIntOrNull() ?: 0).coerceIn(0, 12))
                            }
                        },
                        label = { Text("+90d Visits") },
                        singleLine = true,
                        modifier = Modifier.weight(0.5f)
                    )
                    OutlinedTextField(
                        value = row.targetNextVisitMonth,
                        onValueChange = { next ->
                            patchUnit(row.unitId) { it.copy(targetNextVisitMonth = next) }
                        },
                        label = { Text("Next Month (YYYY-MM)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                FilterChip(
                    selected = row.feb2028CommonCycleAligned,
                    onClick = {
                        patchUnit(row.unitId) {
                            it.copy(feb2028CommonCycleAligned = !it.feb2028CommonCycleAligned)
                        }
                    },
                    label = {
                        Text(
                            "February 2028 Common Charter Renewal Cycle Aligned",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                )
            }
        }

        SmallActionPill(
            text = "Copy 90-Day Visit & Renewal Forecast",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseSeason2Wave2Logic.buildSeasonalCadenceForecastText(state)
                copyFieldClipS2W2(context, "90-Day Cadence Forecast", txt)
                onToast("Copied 90-Day Visit & Feb 2028 Renewal Forecast")
            }
        )
    }
}

// ============================================================================
// 3. FRONTIER DISTRICT (05) SEASONAL ENROLLMENT & RT MOMENTUM FORECAST
// ============================================================================

@Composable
fun FrontierDistrictMomentumForecastBentoCard(
    state: FieldhouseState,
    onUpdateSeason2Wave2: (Season2Wave2OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val s2w2 = state.season2Wave2Operations
    val t = s2w2.districtMomentumTargets
    val ev = remember(state.districtOpsV410.rtPresentUnitCodes, state.season2Wave1Operations.rtMonthlyAttendanceHistory, t) {
        FieldhouseSeason2Wave2Logic.evaluateFrontierDistrictMomentum(state)
    }

    fun patchTargets(transform: (FrontierDistrictMomentumTargetsKt) -> FrontierDistrictMomentumTargetsKt) {
        onUpdateSeason2Wave2(s2w2.copy(districtMomentumTargets = transform(t)))
    }

    BentoCard {
        Text(
            text = "FRONTIER DISTRICT (05) SEASONAL FORECASTING",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "44-Unit Roundtable & Seasonal Program Momentum",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = ev.compactBadge,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = if (t.targetRtTurnoutUnitsCount == 0) "" else t.targetRtTurnoutUnitsCount.toString(),
                onValueChange = { next ->
                    patchTargets {
                        it.copy(targetRtTurnoutUnitsCount = (next.toIntOrNull() ?: 0).coerceIn(0, 44))
                    }
                },
                label = { Text("RT Goal (/44)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = if (t.springRecruitingPacksTargetCount == 0) "" else t.springRecruitingPacksTargetCount.toString(),
                onValueChange = { next ->
                    patchTargets {
                        it.copy(springRecruitingPacksTargetCount = (next.toIntOrNull() ?: 0).coerceIn(0, 18))
                    }
                },
                label = { Text("Packs (/18)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = if (t.summerCampTroopsTargetCount == 0) "" else t.summerCampTroopsTargetCount.toString(),
                onValueChange = { next ->
                    patchTargets {
                        it.copy(summerCampTroopsTargetCount = (next.toIntOrNull() ?: 0).coerceIn(0, 26))
                    }
                },
                label = { Text("Troops (/26)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        OutlinedTextField(
            value = t.seasonalDistrictFocusNote,
            onValueChange = { next -> patchTargets { it.copy(seasonalDistrictFocusNote = next) } },
            label = { Text("District Seasonal Priority Note (Andy & Abby)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        SmallActionPill(
            text = "Copy District Momentum Brief",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseSeason2Wave2Logic.buildFrontierDistrictMomentumBriefText(state)
                copyFieldClipS2W2(context, "District Momentum", txt)
                onToast("Copied Frontier District Seasonal Momentum Brief")
            }
        )
    }
}

// ============================================================================
// 4. DISTRICT EVENT MULTI-YEAR ATTENDANCE & PATROL CAPACITY FORECASTER
// ============================================================================

@Composable
fun DistrictEventCapacityForecasterBentoCard(
    state: FieldhouseState,
    onUpdateSeason2Wave2: (Season2Wave2OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val s2w2 = state.season2Wave2Operations
    val p = s2w2.districtEventCapacityForecast
    val ev = remember(p) {
        FieldhouseSeason2Wave2Logic.evaluateDistrictEventCapacityForecast(state)
    }

    fun patchPlan(transform: (DistrictEventCapacityForecastPlanKt) -> DistrictEventCapacityForecastPlanKt) {
        onUpdateSeason2Wave2(s2w2.copy(districtEventCapacityForecast = transform(p)))
    }

    BentoCard {
        Text(
            text = "KLONDIKE / FIRST AID MEET / CAMPOREE SIZING",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "District Event Turnout & Station Capacity Forecaster",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = ev.compactBadge,
            style = MaterialTheme.typography.bodySmall,
            color = if (ev.isConfigured) EmeraldTrendReady else MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = p.eventTitle,
            onValueChange = { next -> patchPlan { it.copy(eventTitle = next) } },
            label = { Text("District Event Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = if (p.priorYearYouthCount == 0) "" else p.priorYearYouthCount.toString(),
                onValueChange = { next ->
                    patchPlan { it.copy(priorYearYouthCount = maxOf(0, next.toIntOrNull() ?: 0)) }
                },
                label = { Text("Prior Youth") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = if (p.priorYearPatrolsOrDensCount == 0) "" else p.priorYearPatrolsOrDensCount.toString(),
                onValueChange = { next ->
                    patchPlan { it.copy(priorYearPatrolsOrDensCount = maxOf(0, next.toIntOrNull() ?: 0)) }
                },
                label = { Text("Prior Patrols") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = p.expectedGrowthPct.toString(),
                onValueChange = { next ->
                    patchPlan { it.copy(expectedGrowthPct = (next.toIntOrNull() ?: 0).coerceIn(-50, 100)) }
                },
                label = { Text("Growth %") },
                singleLine = true,
                modifier = Modifier.weight(0.9f)
            )
        }

        TonalListTile {
            Text(
                text = "Projected: ${ev.projectedYouthCount} Youth • ${ev.projectedPatrolsOrDensCount} Patrols • ${ev.recommendedStationsCount} Stations • ${ev.recommendedAdultStaffMin} GTSS 2-Deep Adults",
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldTrendReady,
                fontWeight = FontWeight.Bold
            )
        }

        SmallActionPill(
            text = "Copy Event Capacity Forecast",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseSeason2Wave2Logic.buildDistrictEventCapacityForecastText(state)
                copyFieldClipS2W2(context, "Event Capacity Forecast", txt)
                onToast("Copied District Event Capacity & Station Forecast")
            }
        )
    }
}

// ============================================================================
// 5. TROOP 377F SEASONAL OUTING TURNOUT & FUNDRAISING RUNWAY FORECASTER
// ============================================================================

@Composable
fun Troop377SeasonalRunwayForecasterBentoCard(
    state: FieldhouseState,
    onUpdateSeason2Wave2: (Season2Wave2OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val s2w2 = state.season2Wave2Operations
    val p = s2w2.troop377SeasonalRunway
    val ev = remember(p, state.fundraiserCalculator, state.wave5Operations.fundraiserSettlement) {
        FieldhouseSeason2Wave2Logic.evaluateTroop377SeasonalRunway(state)
    }

    fun patchRunway(transform: (Troop377SeasonalRunwayPlanKt) -> Troop377SeasonalRunwayPlanKt) {
        onUpdateSeason2Wave2(s2w2.copy(troop377SeasonalRunway = transform(p)))
    }

    BentoCard {
        Text(
            text = "TROOP 377F 6-MONTH PROGRAM & HMSR BUDGET FORECAST",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Seasonal Outing Turnout & Fundraising Runway Forecaster",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = ev.compactBadge,
            style = MaterialTheme.typography.bodySmall,
            color = when {
                !ev.isConfigured -> MaterialTheme.colorScheme.onSurfaceVariant
                ev.isRunwayFunded -> EmeraldTrendReady
                else -> RoseTrendAlert
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = if (p.activeYouthRosterCount == 0) "" else p.activeYouthRosterCount.toString(),
                onValueChange = { next ->
                    patchRunway { it.copy(activeYouthRosterCount = maxOf(0, next.toIntOrNull() ?: 0)) }
                },
                label = { Text("Youth Roster") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = if (p.projectedOutingTurnoutPct == 0) "" else p.projectedOutingTurnoutPct.toString(),
                onValueChange = { next ->
                    patchRunway { it.copy(projectedOutingTurnoutPct = (next.toIntOrNull() ?: 0).coerceIn(0, 100)) }
                },
                label = { Text("Turnout %") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = if (p.plannedCampoutsNext6Months == 0) "" else p.plannedCampoutsNext6Months.toString(),
                onValueChange = { next ->
                    patchRunway { it.copy(plannedCampoutsNext6Months = (next.toIntOrNull() ?: 0).coerceIn(0, 24)) }
                },
                label = { Text("6-Mo Trips") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = if (p.estimatedSubsidyPerScoutPerCampoutDollars == 0.0) "" else p.estimatedSubsidyPerScoutPerCampoutDollars.toString(),
                onValueChange = { next ->
                    patchRunway {
                        it.copy(estimatedSubsidyPerScoutPerCampoutDollars = maxOf(0.0, next.toDoubleOrNull() ?: 0.0))
                    }
                },
                label = { Text("Subsidy ($)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = if (p.targetSummerCampReserveDollars == 0.0) "" else p.targetSummerCampReserveDollars.toString(),
                onValueChange = { next ->
                    patchRunway {
                        it.copy(targetSummerCampReserveDollars = maxOf(0.0, next.toDoubleOrNull() ?: 0.0))
                    }
                },
                label = { Text("HMSR Goal ($)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = if (p.currentEventReserveDollars == 0.0) "" else p.currentEventReserveDollars.toString(),
                onValueChange = { next ->
                    patchRunway {
                        it.copy(currentEventReserveDollars = maxOf(0.0, next.toDoubleOrNull() ?: 0.0))
                    }
                },
                label = { Text("Reserve ($)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        TonalListTile {
            val sign = if (ev.surplusOrGapDollars >= 0.0) "+" else "-"
            Text(
                text = "~${ev.projectedScoutsPerCampout} Scouts/trip • Need \$${ev.totalSixMonthBudgetNeedDollars.roundToInt()} • Available \$${ev.totalAvailableRunwayDollars.roundToInt()} ($sign\$${abs(ev.surplusOrGapDollars).roundToInt()})",
                style = MaterialTheme.typography.labelSmall,
                color = if (ev.surplusOrGapDollars >= 0.0) EmeraldTrendReady else RoseTrendAlert,
                fontWeight = FontWeight.Bold
            )
        }

        OutlinedTextField(
            value = p.treasurerRunwayNote,
            onValueChange = { next -> patchRunway { it.copy(treasurerRunwayNote = next) } },
            label = { Text("Committee & Special Events Note") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        SmallActionPill(
            text = "Copy Troop 377F Runway Brief",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseSeason2Wave2Logic.buildTroop377SeasonalRunwayText(state)
                copyFieldClipS2W2(context, "Troop 377F Runway", txt)
                onToast("Copied Troop 377F Seasonal Fundraising Runway")
            }
        )
    }
}

// ============================================================================
// 6. 2027 RENEWAL, PRORATION & ADVANCEMENT TRANSITION TIMELINE CALCULATOR
// ============================================================================

@Composable
fun Transition2027TimelineCalculatorBentoCard(
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedId by remember {
        mutableStateOf(FieldhouseSeason2Wave2Logic.TRANSITION_2027_TIMELINE_MILESTONES.first().id)
    }
    val milestone = remember(selectedId) {
        FieldhouseSeason2Wave2Logic.getTransition2027TimelineMilestone(selectedId)
    }

    BentoCard {
        Text(
            text = "2027–2028 MEMBERSHIP, CHARTER & ADVANCEMENT HORIZONS",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "2027 Transition & Common Renewal Timeline Referee",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FieldhouseSeason2Wave2Logic.TRANSITION_2027_TIMELINE_MILESTONES.forEach { item ->
                FilterChip(
                    selected = item.id == milestone.id,
                    onClick = { selectedId = item.id },
                    label = { Text(item.shortTitle, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        TonalListTile {
            Text(
                text = "${milestone.effectiveWindow} • ${milestone.verdictBadge}",
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldTrendReady,
                fontWeight = FontWeight.ExtraBold
            )
            Text(milestone.ruleSummary, style = MaterialTheme.typography.bodySmall)
        }

        TonalListTile {
            Text(
                text = "MY.SCOUTING & SCOUTBOOK+ ACTION",
                style = MaterialTheme.typography.labelSmall,
                color = Gold400,
                fontWeight = FontWeight.ExtraBold
            )
            Text(milestone.myScoutingAndScoutbookAction, style = MaterialTheme.typography.bodySmall)
            Text(
                text = "Citation: ${milestone.citation}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SmallActionPill(
            text = "Copy ${milestone.shortTitle} Ruling",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseSeason2Wave2Logic.formatTransition2027TimelineShareText(milestone)
                copyFieldClipS2W2(context, milestone.shortTitle, txt)
                onToast("Copied \"${milestone.shortTitle}\" ruling")
            }
        )
    }
}
