package com.chadgeist.frontierfieldhouse.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chadgeist.frontierfieldhouse.data.FieldhouseSeedAndCodec
import com.chadgeist.frontierfieldhouse.model.*
import com.chadgeist.frontierfieldhouse.ui.components.*
import com.chadgeist.frontierfieldhouse.ui.theme.Gold400
import com.chadgeist.frontierfieldhouse.ui.theme.Pine950
import com.chadgeist.frontierfieldhouse.util.FieldhouseCoachingAndReport
import com.chadgeist.frontierfieldhouse.util.FieldhouseV370Logic
import kotlinx.coroutines.delay
import java.time.LocalDate

private fun v370Copy(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

@Composable
private fun V370CounterRow(
    label: String,
    count: Int,
    onDelta: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f)
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SmallActionPill(text = "−", onClick = { onDelta(-1) })
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleSmall,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold
            )
            SmallActionPill(text = "+", onClick = { onDelta(1) })
        }
    }
}

@Composable
fun FieldDensityAndPinnedBarCompose(
    v370: FieldOpsV370StateKt,
    activeTab: FieldhouseTab,
    capturedBeansCount: Int = 0,
    onOpenDreambeansSheet: () -> Unit = {},
    onUpdateV370: (FieldOpsV370StateKt) -> Unit,
    onJumpToTab: (FieldhouseTab) -> Unit
) {
    val isCompact = v370.viewDensity == "compact"
    val pinned = remember(v370.pinnedCardIds) {
        FieldhouseV370Logic.PINNABLE_TOOLS.filter { v370.pinnedCardIds.contains(it.id) }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SmallActionPill(
                text = if (capturedBeansCount > 0) "☕ Beans ($capturedBeansCount)" else "☕ Beans",
                containerColor = Gold400.copy(alpha = 0.22f),
                contentColor = Gold400,
                onClick = onOpenDreambeansSheet
            )
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = "Pinned Shortcuts",
                tint = Gold400,
                modifier = Modifier.size(15.dp)
            )
            if (pinned.isEmpty()) {
                Text(
                    "Tap ★ on any v3.7 card to pin shortcuts",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                pinned.forEach { tool ->
                    val here = activeTab == tool.tab
                    SmallActionPill(
                        text = tool.title,
                        containerColor = if (here) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (here) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        onClick = { onJumpToTab(tool.tab) }
                    )
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        SmallActionPill(
            text = if (isCompact) "Compact" else "Full View",
            icon = if (isCompact) Icons.Rounded.UnfoldMore else Icons.Rounded.UnfoldLess,
            onClick = {
                onUpdateV370(v370.copy(viewDensity = if (isCompact) "full" else "compact"))
            }
        )
    }
}

@Composable
private fun V370CardHeader(
    cardId: String,
    eyebrow: String,
    title: String,
    badge: String,
    v370: FieldOpsV370StateKt,
    onUpdateV370: (FieldOpsV370StateKt) -> Unit
) {
    val isPinned = v370.pinnedCardIds.contains(cardId)
    val isCollapsed = v370.collapsedCardIds.contains(cardId)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "$eyebrow · $badge",
                style = MaterialTheme.typography.labelSmall,
                color = Gold400,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IconButton(
                onClick = {
                    onUpdateV370(v370.copy(pinnedCardIds = FieldhouseV370Logic.toggleId(v370.pinnedCardIds, cardId)))
                },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = if (isPinned) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = "Pin tool",
                    tint = if (isPinned) Gold400 else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = {
                    onUpdateV370(v370.copy(collapsedCardIds = FieldhouseV370Logic.toggleId(v370.collapsedCardIds, cardId)))
                },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = if (isCollapsed) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                    contentDescription = "Collapse tool",
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// ============================================================================
// 1. JAN 1, 2027 CUTOVER READINESS & DEC 31 GRACE-PERIOD FINAL TRIAGE
// ============================================================================

@Composable
fun Jan2027CutoverTriageBentoCard(
    units: List<FrontierUnit>,
    commissionerName: String,
    v370: FieldOpsV370StateKt,
    onUpdateV370: (FieldOpsV370StateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val isCollapsed = v370.collapsedCardIds.contains("v370-cutover")
    val (doneSteps, totalSteps, readyUnits) = remember(units, v370.cutoverChecksByUnit) {
        FieldhouseV370Logic.computePortfolioCutoverProgress(units, v370)
    }
    val daysLeft = FieldhouseDomainLogic.daysUntil("2026-12-31")
    val countdown = when {
        daysLeft > 0 -> "${daysLeft}d to Dec 31 Grace Sunset"
        daysLeft == 0L -> "TODAY: Dec 31 Grace Sunset"
        else -> "2027 Cutover Active"
    }

    BentoCard {
        V370CardHeader(
            cardId = "v370-cutover",
            eyebrow = "JAN 1, 2027 CUTOVER",
            title = "6-Unit Grace Sunset & 2027 Readiness",
            badge = "$readyUnits/${units.size} Ready · $countdown",
            v370 = v370,
            onUpdateV370 = onUpdateV370
        )

        if (!isCollapsed) {
            LinearProgressIndicator(
                progress = { (doneSteps.toFloat() / totalSteps.toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(CircleShape),
                color = Gold400
            )

            units.forEach { u ->
                val checks = FieldhouseV370Logic.getUnitCutoverChecks(v370, u.id)
                TonalListTile {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${u.name} (${checks.completedCount}/4)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        SmallActionPill(
                            text = "Copy Check-In",
                            icon = Icons.Rounded.ContentCopy,
                            onClick = {
                                val txt = FieldhouseV370Logic.buildKey3CutoverCheckInText(u, commissionerName)
                                v370Copy(context, "${u.name} 2027 Check-In", txt)
                                onToast("Copied 2027 check-in note for ${u.name}")
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            Triple("Dec 31 Grace", checks.graceRosterCleared) {
                                checks.copy(graceRosterCleared = !checks.graceRosterCleared)
                            },
                            Triple("Key-3 YPT", checks.key3YptVerified) {
                                checks.copy(key3YptVerified = !checks.key3YptVerified)
                            }
                        ).forEach { (label, ok, updater) ->
                            SmallActionPill(
                                text = if (ok) "✓ $label" else label,
                                containerColor = if (ok) Color(0xFF14532D) else MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = if (ok) Color(0xFF86EFAC) else MaterialTheme.colorScheme.onSurface,
                                onClick = {
                                    val nextMap = v370.cutoverChecksByUnit.toMutableMap().apply {
                                        put(u.id, updater())
                                    }
                                    onUpdateV370(v370.copy(cutoverChecksByUnit = nextMap))
                                }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            Triple("2027 GTSS", checks.gtss2027Shared) {
                                checks.copy(gtss2027Shared = !checks.gtss2027Shared)
                            },
                            Triple("GTA 7.0.4.3", checks.gtaGrandfatheringBriefed) {
                                checks.copy(gtaGrandfatheringBriefed = !checks.gtaGrandfatheringBriefed)
                            }
                        ).forEach { (label, ok, updater) ->
                            SmallActionPill(
                                text = if (ok) "✓ $label" else label,
                                containerColor = if (ok) Color(0xFF14532D) else MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = if (ok) Color(0xFF86EFAC) else MaterialTheme.colorScheme.onSurface,
                                onClick = {
                                    val nextMap = v370.cutoverChecksByUnit.toMutableMap().apply {
                                        put(u.id, updater())
                                    }
                                    onUpdateV370(v370.copy(cutoverChecksByUnit = nextMap))
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 2. 2027 COMMISSIONER ANNUAL SERVICE PLAN & ARROWHEAD PACING GRID
// ============================================================================

@Composable
fun AnnualServicePlan2027BentoCard(
    units: List<FrontierUnit>,
    contacts: List<UnitContactEntry>,
    v370: FieldOpsV370StateKt,
    onUpdateV370: (FieldOpsV370StateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val isCollapsed = v370.collapsedCardIds.contains("v370-pacing-2027")
    val grid = remember(units, contacts, v370.plannedVisitMonths2027) {
        FieldhouseV370Logic.compute2027AnnualServiceGrid(units, contacts, v370.plannedVisitMonths2027)
    }

    BentoCard {
        V370CardHeader(
            cardId = "v370-pacing-2027",
            eyebrow = "2027 ANNUAL SERVICE PLAN",
            title = "Month-by-Month 6-Unit Contact Pacing",
            badge = "${grid.unitsOnTrackFor5Plus}/${units.size} Paced >=5 · ${grid.totalLogged2027} Logged",
            v370 = v370,
            onUpdateV370 = onUpdateV370
        )

        if (!isCollapsed) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Paired 358/585 Co-Visits: ${grid.pairedVisitsLogged2027}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SmallActionPill(
                    text = "Copy 2027 Plan",
                    icon = Icons.Rounded.ContentCopy,
                    onClick = {
                        val txt = FieldhouseV370Logic.build2027ServicePlanSummaryText(
                            units, contacts, v370.plannedVisitMonths2027
                        )
                        v370Copy(context, "2027 Annual Service Plan", txt)
                        onToast("Copied 2027 Annual Service Plan")
                    }
                )
            }

            grid.rows.forEach { row ->
                TonalListTile {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            row.unitName,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "${row.totalLogged2027}/${row.targetContacts} (+${row.totalPlannedRemaining}★)",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = FontFamily.Monospace,
                            color = if (row.totalLogged2027 + row.totalPlannedRemaining >= row.targetContacts) Color(0xFF86EFAC) else Gold400
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FieldhouseV370Logic.MONTH_SHORT.forEachIndexed { idx, mLabel ->
                            val mNum = idx + 1
                            val logged = row.loggedByMonth[mNum] ?: 0
                            val planned = row.plannedMonths.contains(mNum)
                            val bg = when {
                                logged > 0 -> Color(0xFF14532D)
                                planned -> Gold400.copy(alpha = 0.24f)
                                else -> MaterialTheme.colorScheme.surfaceContainerHighest
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(bg)
                                    .clickable {
                                        val cur = v370.plannedVisitMonths2027[row.unitId] ?: emptyList()
                                        val nextList = if (cur.contains(mNum)) cur.filterNot { it == mNum } else (cur + mNum).sorted()
                                        val nextMap = v370.plannedVisitMonths2027.toMutableMap().apply {
                                            put(row.unitId, nextList)
                                        }
                                        onUpdateV370(v370.copy(plannedVisitMonths2027 = nextMap))
                                    }
                                    .padding(horizontal = 7.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (logged > 0) "$mLabel:$logged" else if (planned) "$mLabel★" else mLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 3. VERIFIED JAN–JUN 2027 FRONTIER DISTRICT OFFICIAL VENUES (MANUAL OPT-IN)
// ============================================================================

@Composable
fun VerifiedFrontierVenuesBentoCard(
    existingMilestones: List<DistrictMilestone>,
    v370: FieldOpsV370StateKt,
    onUpdateV370: (FieldOpsV370StateKt) -> Unit,
    onAddMilestone: (DistrictMilestone) -> Unit,
    onAddActivity: (DistrictActivityCard) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val isCollapsed = v370.collapsedCardIds.contains("v370-frontier-venues")
    val existingIds = remember(existingMilestones) { existingMilestones.map { it.id }.toSet() }

    BentoCard {
        V370CardHeader(
            cardId = "v370-frontier-venues",
            eyebrow = "OFFICIAL HMC CALENDAR (BSA528)",
            title = "Verified 2027 Frontier District Venues",
            badge = "Manual Opt-In Only",
            v370 = v370,
            onUpdateV370 = onUpdateV370
        )

        if (!isCollapsed) {
            SmallActionPill(
                text = "Copy Feb–Jun Black Pug Series Note for Andy & Abby",
                icon = Icons.Rounded.ContentCopy,
                onClick = {
                    v370Copy(context, "Frontier Calendar Note", FieldhouseV370Logic.buildAndyAbbyCalendarSyncNote())
                    onToast("Copied calendar sync note for Andy & Abby")
                }
            )

            FieldhouseV370Logic.VERIFIED_FRONTIER_2027_DIRECTORY.forEach { item ->
                val msId = "ms-verified-${item.id}"
                val inRadar = existingIds.contains(msId)
                TonalListTile {
                    Text(
                        "${item.nextDateIso} · ${item.scheduleSummary}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Gold400,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "${item.venueName} — ${item.fullAddress}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        item.notes,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (!item.fullAddress.contains("Zoom", ignoreCase = true)) {
                            SmallActionPill(
                                text = "Maps",
                                icon = Icons.Rounded.NearMe,
                                onClick = {
                                    FieldhouseCoachingAndReport.openGoogleMapsNavigation(
                                        context,
                                        "${item.venueName}, ${item.fullAddress}"
                                    )
                                }
                            )
                        }
                        SmallActionPill(
                            text = if (inRadar) "✓ In Radar" else "+ Radar",
                            onClick = {
                                if (!inRadar) {
                                    onAddMilestone(
                                        DistrictMilestone(
                                            id = msId,
                                            title = item.title,
                                            date = item.nextDateIso,
                                            category = item.category,
                                            isFrontier = true,
                                            location = "${item.venueName}, ${item.fullAddress}"
                                        )
                                    )
                                    onToast("Added ${item.title} to 14-day radar")
                                }
                            }
                        )
                        SmallActionPill(
                            text = "+ Event Card",
                            onClick = {
                                onAddActivity(
                                    DistrictActivityCard(
                                        id = "act-verified-${item.id}-${System.currentTimeMillis()}",
                                        title = item.title,
                                        dateLabel = "${item.nextDateIso} • ${item.scheduleSummary}",
                                        stage = "Planning",
                                        isFrontier = true,
                                        volunteerLeads = "Chad Geist, Andy Rimby, Abby Wertman",
                                        gearBins = "Frontier Table & Sign-In Kit",
                                        facilityNotes = "${item.venueName} — ${item.fullAddress}",
                                        patrolCount = 0,
                                        retrospectiveNotes = item.notes,
                                        checklist = listOf(
                                            ChecklistItem("chk-${System.currentTimeMillis()}", "Confirm ${item.venueName} setup", completed = false)
                                        )
                                    )
                                )
                                onToast("Loaded ${item.title} into District Events")
                            }
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// 4. KLONDIKE DERBY WINTER FIELD-OPS PACK (NWS WIND-CHILL & MAYOR AGGREGATOR)
// ============================================================================

@Composable
fun KlondikeWinterOpsAndMayorBentoCard(
    stationJudge: StationJudgeState,
    v370: FieldOpsV370StateKt,
    onUpdateV370: (FieldOpsV370StateKt) -> Unit,
    onOpenQrSheet: (AndroidQrSheetPayload) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val isCollapsed = v370.collapsedCardIds.contains("v370-klondike-ops")
    val cold = remember(v370.klondikeTempF, v370.klondikeWindMph) {
        FieldhouseV370Logic.evaluateColdExposureProtocol(v370.klondikeTempF, v370.klondikeWindMph)
    }

    var warmupSecs by remember(v370.klondikeWarmupMinutes) {
        mutableIntStateOf(maxOf(1, v370.klondikeWarmupMinutes) * 60)
    }
    var timerRunning by remember { mutableStateOf(false) }

    LaunchedEffect(timerRunning) {
        while (timerRunning && warmupSecs > 0) {
            delay(1000L)
            warmupSecs -= 1
            if (warmupSecs == 0) {
                timerRunning = false
                onToast("Warming-tent rotation due! Check judges & Scout extremities.")
            }
        }
    }

    BentoCard {
        V370CardHeader(
            cardId = "v370-klondike-ops",
            eyebrow = "JAN 16 HMSR KLONDIKE OPS",
            title = "NWS Wind-Chill, Warming Clock & Mayor Sheet",
            badge = "Feels ${cold.windChillF}°F · ${cold.recommendedRotationMinutes}m Cycle",
            v370 = v370,
            onUpdateV370 = onUpdateV370
        )

        if (!isCollapsed) {
            TonalListTile {
                V370CounterRow(
                    label = "Ambient Temp (°F)",
                    count = v370.klondikeTempF,
                    onDelta = { d -> onUpdateV370(v370.copy(klondikeTempF = v370.klondikeTempF + d * 2)) }
                )
                V370CounterRow(
                    label = "Ridge Wind (mph)",
                    count = v370.klondikeWindMph,
                    onDelta = { d -> onUpdateV370(v370.copy(klondikeWindMph = maxOf(0, v370.klondikeWindMph + d * 2))) }
                )
                Text(
                    "${cold.badgeLabel} — ${cold.guidance}",
                    style = MaterialTheme.typography.bodySmall
                )
                val mm = (warmupSecs / 60).toString().padStart(2, '0')
                val ss = (warmupSecs % 60).toString().padStart(2, '0')
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Warming Clock: $mm:$ss",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SmallActionPill(
                            text = if (timerRunning) "Pause" else "Start",
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            onClick = { timerRunning = !timerRunning }
                        )
                        SmallActionPill(
                            text = "Sync ${cold.recommendedRotationMinutes}m",
                            onClick = {
                                timerRunning = false
                                warmupSecs = cold.recommendedRotationMinutes * 60
                                onUpdateV370(v370.copy(klondikeWarmupMinutes = cold.recommendedRotationMinutes))
                            }
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallActionPill(
                    text = "Copy Mayor Standings",
                    icon = Icons.Rounded.ContentCopy,
                    onClick = {
                        val txt = FieldhouseV370Logic.computeOverallMayorStandingsText(stationJudge)
                        v370Copy(context, "Klondike Mayor Standings", txt)
                        onToast("Copied Multi-Station Mayor Standings")
                    }
                )
                SmallActionPill(
                    text = "Trophy Sheet",
                    icon = Icons.Rounded.Description,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    onClick = {
                        val txt = FieldhouseV370Logic.computeOverallMayorStandingsText(stationJudge)
                        onOpenQrSheet(
                            AndroidQrSheetPayload(
                                isReport = true,
                                title = "HMSR Klondike Mayor Overall Standings",
                                subtitle = "Aggregated Multi-Station Rankings",
                                qrText = txt.take(400),
                                fullText = txt
                            )
                        )
                    }
                )
            }
        }
    }
}

// ============================================================================
// 5. TROOP 377 FEB 8 DELIVERY SHIFT BOARD
// ============================================================================

@Composable
fun Feb8FundraiserShiftBoardBentoCard(
    v370: FieldOpsV370StateKt,
    onUpdateV370: (FieldOpsV370StateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val isCollapsed = v370.collapsedCardIds.contains("v370-feb8-shifts")
    val checkedIn = v370.fundraiserShifts.count { it.status == "Checked In" }
    val team = FieldhouseSeedAndCodec.TROOP_377_TEAM

    BentoCard {
        V370CardHeader(
            cardId = "v370-feb8-shifts",
            eyebrow = "FEB 8, 2027 DELIVERY CREW",
            title = "Krispy Kreme & Giving Bean Shift Board",
            badge = "$checkedIn/${v370.fundraiserShifts.size} Checked In",
            v370 = v370,
            onUpdateV370 = onUpdateV370
        )

        if (!isCollapsed) {
            SmallActionPill(
                text = "Copy Feb 8 Delivery Crew Sheet",
                icon = Icons.Rounded.ContentCopy,
                onClick = {
                    v370Copy(context, "Feb 8 Delivery Crew", FieldhouseV370Logic.buildFeb8ShiftRosterText(v370.fundraiserShifts))
                    onToast("Copied Feb 8 Delivery Crew sheet")
                }
            )

            v370.fundraiserShifts.forEach { shift ->
                TonalListTile {
                    Text(
                        shift.windowLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Gold400,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        shift.stationTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SmallActionPill(
                            text = "Lead: ${shift.leadCollaborator} ↻",
                            onClick = {
                                val nextLead = team[(team.indexOf(shift.leadCollaborator) + 1) % team.size]
                                onUpdateV370(
                                    v370.copy(
                                        fundraiserShifts = v370.fundraiserShifts.map {
                                            if (it.id == shift.id) it.copy(leadCollaborator = nextLead) else it
                                        }
                                    )
                                )
                            }
                        )
                        SmallActionPill(
                            text = shift.status,
                            containerColor = if (shift.status == "Checked In") Color(0xFF14532D) else MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = if (shift.status == "Checked In") Color(0xFF86EFAC) else MaterialTheme.colorScheme.onSurface,
                            onClick = {
                                onUpdateV370(
                                    v370.copy(
                                        fundraiserShifts = v370.fundraiserShifts.map {
                                            if (it.id == shift.id) it.copy(status = FieldhouseV370Logic.cycleShiftStatus(it.status)) else it
                                        }
                                    )
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// 6. PA WINTER CAMPOUT OKPIK GEAR & ADULT DRIVER MANIFEST (ZERO YOUTH PII)
// ============================================================================

@Composable
fun WinterOkpikAndDriverManifestBentoCard(
    outingName: String,
    v370: FieldOpsV370StateKt,
    onUpdateV370: (FieldOpsV370StateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val isCollapsed = v370.collapsedCardIds.contains("v370-okpik-manifest")
    val okpikDone = FieldhouseV370Logic.OKPIK_WINTER_ITEMS.count { v370.okpikCheckedIds[it.id] == true }
    val safety = remember(v370.driverManifest) {
        FieldhouseV370Logic.evaluateDriverManifestSafety(v370.driverManifest)
    }

    var driverDraft by remember { mutableStateOf("") }
    var vehicleDraft by remember { mutableStateOf("") }
    var youthSeatsDraft by remember { mutableIntStateOf(3) }

    BentoCard {
        V370CardHeader(
            cardId = "v370-okpik-manifest",
            eyebrow = "WINTER OKPIK & TRAILHEAD FLEET",
            title = "Cold-Weather Shakedown & Adult Driver Manifest",
            badge = if (safety.hasOneOnOneConflict) "1-on-1 Conflict!" else "OKPIK $okpikDone/6 · ${safety.totalYouthSeats} Youth Seats",
            v370 = v370,
            onUpdateV370 = onUpdateV370
        )

        if (!isCollapsed) {
            FieldhouseV370Logic.OKPIK_WINTER_ITEMS.forEach { item ->
                val checked = v370.okpikCheckedIds[item.id] == true
                TonalListTile {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val nextMap = v370.okpikCheckedIds.toMutableMap().apply {
                                    put(item.id, !checked)
                                }
                                onUpdateV370(v370.copy(okpikCheckedIds = nextMap))
                            },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${item.code} · ${item.label}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                item.detail,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                val nextMap = v370.okpikCheckedIds.toMutableMap().apply {
                                    put(item.id, it)
                                }
                                onUpdateV370(v370.copy(okpikCheckedIds = nextMap))
                            }
                        )
                    }
                }
            }

            TonalListTile {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Adult Drivers (Zero Youth PII)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    SmallActionPill(
                        text = "Copy Manifest",
                        icon = Icons.Rounded.ContentCopy,
                        onClick = {
                            val txt = FieldhouseV370Logic.buildWinterDriverManifestText(outingName, v370.driverManifest)
                            v370Copy(context, "Adult Driver Manifest", txt)
                            onToast("Copied Adult Trailhead Driver Manifest")
                        }
                    )
                }

                v370.driverManifest.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${row.driverName} (${row.vehicleLabel}) · ${row.youthSeatsAssigned}y/${row.adultCountInVehicle}a",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                onUpdateV370(v370.copy(driverManifest = v370.driverManifest.filterNot { it.id == row.id }))
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Remove driver", modifier = Modifier.size(16.dp))
                        }
                    }
                }

                OutlinedTextField(
                    value = driverDraft,
                    onValueChange = { driverDraft = it },
                    label = { Text("Adult Driver Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = vehicleDraft,
                    onValueChange = { vehicleDraft = it },
                    label = { Text("Vehicle (e.g. Tacoma)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                V370CounterRow(
                    label = "Youth Seat Count (Minimum 2 if 1 Adult)",
                    count = youthSeatsDraft,
                    onDelta = { d -> youthSeatsDraft = maxOf(0, youthSeatsDraft + d) }
                )
                SmallActionPill(
                    text = "+ Add Adult Driver",
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    onClick = {
                        if (driverDraft.isNotBlank()) {
                            val added = WinterDriverManifestRowKt(
                                id = "drv-${System.currentTimeMillis()}",
                                driverName = driverDraft.trim(),
                                vehicleLabel = vehicleDraft.trim().ifBlank { "SUV / Truck" },
                                leg = "both",
                                youthSeatsAssigned = youthSeatsDraft,
                                adultCountInVehicle = 1,
                                yptAndInsuranceVerified = true
                            )
                            onUpdateV370(v370.copy(driverManifest = v370.driverManifest + added))
                            driverDraft = ""
                            vehicleDraft = ""
                        }
                    }
                )
            }
        }
    }
}
