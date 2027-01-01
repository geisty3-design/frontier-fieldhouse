package com.chadgeist.frontierfieldhouse.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave3Logic

private val EmeraldCubReady = Color(0xFF34D399)
private val RoseCubAlert = Color(0xFFFB7185)

private fun copyFieldClipS2W3(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

// ============================================================================
// 1. CUB PACK DEN STRUCTURE, BALOO & SIGNATURE EVENTS COACHING MATRIX
// ============================================================================

@Composable
fun CubPackProgramAndBalooCoachingBentoCard(
    state: FieldhouseState,
    scopedUnitId: String? = null,
    onUpdateSeason2Wave3: (Season2Wave3OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val s2w3 = state.season2Wave3Operations
    val summary = remember(s2w3.unitProgramCoachingByUnit) {
        FieldhouseSeason2Wave3Logic.evaluatePortfolioProgramCoaching(state)
    }
    val visibleRows = remember(summary.rows, scopedUnitId) {
        if (scopedUnitId != null) summary.rows.filter { it.unitId == scopedUnitId } else summary.rows
    }

    fun patchUnit(
        unitId: String,
        transform: (CubPackProgramAndCrossoverPlanKt) -> CubPackProgramAndCrossoverPlanKt
    ) {
        val existing = s2w3.unitProgramCoachingByUnit[unitId]
            ?: CubPackProgramAndCrossoverPlanKt(unitId = unitId)
        onUpdateSeason2Wave3(
            s2w3.copy(
                unitProgramCoachingByUnit = s2w3.unitProgramCoachingByUnit + (unitId to transform(existing))
            )
        )
    }

    BentoCard {
        Text(
            text = "CUB PACK BALOO & SIGNATURE PROGRAM COACHING",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Den/Patrol Structure, BALOO Bench & Signature Milestones",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${summary.compactBadge} • Tracks active dens/patrols, outdoor certs & annual program hooks",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        visibleRows.forEach { row ->
            val p = row.plan
            TonalListTile {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${row.badgeLabel} (${row.programType})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Gold400
                    )
                    Text(
                        text = when {
                            row.outdoorBenchStrong -> "2+ Outdoor Bench ✓"
                            row.outdoorCertReady -> "1 Trained (Add Backup)"
                            else -> "Needs BALOO/IOLS"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            row.outdoorBenchStrong -> EmeraldCubReady
                            row.outdoorCertReady -> Gold400
                            else -> RoseCubAlert
                        },
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = if (p.activeDensOrPatrolsCount == 0) "" else p.activeDensOrPatrolsCount.toString(),
                        onValueChange = { next ->
                            patchUnit(row.unitId) {
                                it.copy(activeDensOrPatrolsCount = (next.toIntOrNull() ?: 0).coerceIn(0, 20))
                            }
                        },
                        label = { Text(row.labels.groupCountLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = if (p.balooOrIolsTrainedAdultsCount == 0) "" else p.balooOrIolsTrainedAdultsCount.toString(),
                        onValueChange = { next ->
                            patchUnit(row.unitId) {
                                it.copy(balooOrIolsTrainedAdultsCount = (next.toIntOrNull() ?: 0).coerceIn(0, 30))
                            }
                        },
                        label = { Text(row.labels.outdoorCertLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                FilterChip(
                    selected = p.pinewoodOrShakedownPlanned,
                    onClick = {
                        patchUnit(row.unitId) { it.copy(pinewoodOrShakedownPlanned = !it.pinewoodOrShakedownPlanned) }
                    },
                    label = { Text(row.labels.milestone1Label, style = MaterialTheme.typography.labelSmall) }
                )
                FilterChip(
                    selected = p.blueAndGoldOrCrossoverPlanned,
                    onClick = {
                        patchUnit(row.unitId) { it.copy(blueAndGoldOrCrossoverPlanned = !it.blueAndGoldOrCrossoverPlanned) }
                    },
                    label = { Text(row.labels.milestone2Label, style = MaterialTheme.typography.labelSmall) }
                )
                FilterChip(
                    selected = p.summertimeOutdoorTrackReady,
                    onClick = {
                        patchUnit(row.unitId) { it.copy(summertimeOutdoorTrackReady = !it.summertimeOutdoorTrackReady) }
                    },
                    label = { Text(row.labels.milestone3Label, style = MaterialTheme.typography.labelSmall) }
                )

                OutlinedTextField(
                    value = p.programCoachingHighlightNote,
                    onValueChange = { next ->
                        patchUnit(row.unitId) { it.copy(programCoachingHighlightNote = next) }
                    },
                    label = { Text("Program Highlight / BALOO Signup Goal") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        SmallActionPill(
            text = "Copy Program Coaching Brief",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseSeason2Wave3Logic.buildUnitProgramCoachingBriefText(state, scopedUnitId)
                copyFieldClipS2W3(context, "Program Coaching Brief", txt)
                onToast("Copied Cub Pack & Troop Program Coaching Brief")
            }
        )
    }
}

// ============================================================================
// 2. AOL-TO-TROOP RETENTION & MULTI-TROOP FIT MATCHMAKER (4 CUB PACKS)
// ============================================================================

@Composable
fun PackAolRetentionMatchmakerBentoCard(
    state: FieldhouseState,
    onUpdateSeason2Wave3: (Season2Wave3OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val s2w3 = state.season2Wave3Operations
    val summary = remember(s2w3.packAolRetentionByPack) {
        FieldhouseSeason2Wave3Logic.evaluatePortfolioAolRetention(state)
    }

    fun patchPack(
        unitId: String,
        transform: (PackAolRetentionMatchPlanKt) -> PackAolRetentionMatchPlanKt
    ) {
        val existing = s2w3.packAolRetentionByPack[unitId]
            ?: PackAolRetentionMatchPlanKt(unitId = unitId)
        onUpdateSeason2Wave3(
            s2w3.copy(
                packAolRetentionByPack = s2w3.packAolRetentionByPack + (unitId to transform(existing))
            )
        )
    }

    BentoCard {
        Text(
            text = "5TH-GRADE ARROW OF LIGHT BRIDGING & MULTI-TROOP FIT",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "4-Pack AOL-to-Troop Retention & Matchmaker Tracker",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${summary.compactBadge} • Aggregate counts only (zero youth PII)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        summary.rows.forEach { row ->
            val p = row.plan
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
                        color = Gold400
                    )
                    Text(
                        text = row.retentionPct?.let { "${p.committedToTroopCount}/${p.graduatingAolCount} Bridging ($it%)" }
                            ?: "No AOL count set",
                        style = MaterialTheme.typography.labelSmall,
                        color = if ((row.retentionPct ?: 0) >= 80) EmeraldCubReady else Gold400,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = if (p.graduatingAolCount == 0) "" else p.graduatingAolCount.toString(),
                        onValueChange = { next ->
                            patchPack(row.unitId) { it.copy(graduatingAolCount = maxOf(0, next.toIntOrNull() ?: 0)) }
                        },
                        label = { Text("AOL Total") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = if (p.committedToTroopCount == 0) "" else p.committedToTroopCount.toString(),
                        onValueChange = { next ->
                            patchPack(row.unitId) { it.copy(committedToTroopCount = maxOf(0, next.toIntOrNull() ?: 0)) }
                        },
                        label = { Text("Committed") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = if (p.undecidedFamiliesCount == 0) "" else p.undecidedFamiliesCount.toString(),
                        onValueChange = { next ->
                            patchPack(row.unitId) { it.copy(undecidedFamiliesCount = maxOf(0, next.toIntOrNull() ?: 0)) }
                        },
                        label = { Text("Undecided") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = p.targetTroopCodesNote,
                    onValueChange = { next -> patchPack(row.unitId) { it.copy(targetTroopCodesNote = next) } },
                    label = { Text("Destination Troops (${row.defaultPairedTroopHint})") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                FilterChip(
                    selected = p.troopCampoutOrMeetingVisited,
                    onClick = {
                        patchPack(row.unitId) { it.copy(troopCampoutOrMeetingVisited = !it.troopCampoutOrMeetingVisited) }
                    },
                    label = { Text("Troop Meeting / Campout Visited", style = MaterialTheme.typography.labelSmall) }
                )
                FilterChip(
                    selected = p.myScoutingTransferWalkthroughDone,
                    onClick = {
                        patchPack(row.unitId) { it.copy(myScoutingTransferWalkthroughDone = !it.myScoutingTransferWalkthroughDone) }
                    },
                    label = { Text("my.scouting Online Transfer Briefed", style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        SmallActionPill(
            text = "Copy 4-Pack AOL Retention Brief",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseSeason2Wave3Logic.buildAolRetentionMatchmakerBriefText(state)
                copyFieldClipS2W3(context, "AOL Retention Brief", txt)
                onToast("Copied 4-Pack AOL Bridging & Retention Brief")
            }
        )
    }
}

// ============================================================================
// 3. OLEY ROUNDTABLE CUB LEADER BREAKOUT & DEN RESOURCE CLINIC PLANNER
// ============================================================================

@Composable
fun RtCubBreakoutClinicPlannerBentoCard(
    state: FieldhouseState,
    onUpdateSeason2Wave3: (Season2Wave3OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val s2w3 = state.season2Wave3Operations
    val p = s2w3.rtCubBreakoutClinic
    val ev = remember(p) {
        FieldhouseSeason2Wave3Logic.evaluateRtCubBreakoutClinic(state)
    }

    fun patchClinic(transform: (RtCubBreakoutClinicPlanKt) -> RtCubBreakoutClinicPlanKt) {
        onUpdateSeason2Wave3(s2w3.copy(rtCubBreakoutClinic = transform(p)))
    }

    BentoCard {
        Text(
            text = "OLEY ROUNDTABLE CUB SCOUT BREAKOUT CLINIC",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Cub Leader Den Resource & BALOO/Crossover Breakout",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = ev.compactBadge,
            style = MaterialTheme.typography.bodySmall,
            color = if (ev.isClinicReady) EmeraldCubReady else MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = p.featuredRankOrAdventureFocus,
            onValueChange = { next -> patchClinic { it.copy(featuredRankOrAdventureFocus = next) } },
            label = { Text("Featured Cub Adventure / Program Clinic") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = p.cubBreakoutFacilitatorAdult,
            onValueChange = { next -> patchClinic { it.copy(cubBreakoutFacilitatorAdult = next) } },
            label = { Text("Cub Breakout Facilitator") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        FilterChip(
            selected = p.handsOnPropOrCraftReady,
            onClick = { patchClinic { it.copy(handsOnPropOrCraftReady = !it.handsOnPropOrCraftReady) } },
            label = { Text("Take-Home Den Activity Prop Ready", style = MaterialTheme.typography.labelSmall) }
        )
        FilterChip(
            selected = p.balooAndDayCampDatesAnnounced,
            onClick = { patchClinic { it.copy(balooAndDayCampDatesAnnounced = !it.balooAndDayCampDatesAnnounced) } },
            label = { Text("HMC BALOO & Cub Day Camp Dates Shared", style = MaterialTheme.typography.labelSmall) }
        )
        FilterChip(
            selected = p.aolTroopOpenHouseFlyerShared,
            onClick = { patchClinic { it.copy(aolTroopOpenHouseFlyerShared = !it.aolTroopOpenHouseFlyerShared) } },
            label = { Text("Frontier Troop AOL Open-House List Shared", style = MaterialTheme.typography.labelSmall) }
        )

        OutlinedTextField(
            value = p.takeHomeLeaderTipNote,
            onValueChange = { next -> patchClinic { it.copy(takeHomeLeaderTipNote = next) } },
            label = { Text("60-Second Take-Home Den Leader Tip") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        SmallActionPill(
            text = "Copy Cub Breakout Promo",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseSeason2Wave3Logic.buildRtCubBreakoutPromoText(state)
                copyFieldClipS2W3(context, "Cub Breakout Promo", txt)
                onToast("Copied Cub Roundtable Breakout Promo")
            }
        )
    }
}

// ============================================================================
// 4. FRONTIER DISTRICT CUB FAMILY DAY / PINEWOOD / FISHING DERBY PLANNER
// ============================================================================

@Composable
fun DistrictCubFamilyEventPlannerBentoCard(
    state: FieldhouseState,
    onUpdateSeason2Wave3: (Season2Wave3OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val s2w3 = state.season2Wave3Operations
    val p = s2w3.districtCubFamilyEvent
    val ev = remember(p) {
        FieldhouseSeason2Wave3Logic.evaluateDistrictCubFamilyEvent(state)
    }

    fun patchEvent(transform: (DistrictCubFamilyEventPlanKt) -> DistrictCubFamilyEventPlanKt) {
        onUpdateSeason2Wave3(s2w3.copy(districtCubFamilyEvent = transform(p)))
    }

    BentoCard {
        Text(
            text = "FRONTIER 18-PACK DISTRICT CUB ACTIVITY",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "District Cub Family Day / Pinewood / Derby Planner",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = ev.compactBadge,
            style = MaterialTheme.typography.bodySmall,
            color = if (ev.isEventReady) EmeraldCubReady else MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = p.cubEventTitle,
            onValueChange = { next -> patchEvent { it.copy(cubEventTitle = next) } },
            label = { Text("Cub District Event Title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = p.eventDate,
                onValueChange = { next -> patchEvent { it.copy(eventDate = next) } },
                label = { Text("Date") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = if (p.registeredCubPacksCount == 0) "" else p.registeredCubPacksCount.toString(),
                onValueChange = { next ->
                    patchEvent { it.copy(registeredCubPacksCount = (next.toIntOrNull() ?: 0).coerceIn(0, 18)) }
                },
                label = { Text("Packs (/18)") },
                singleLine = true,
                modifier = Modifier.weight(0.8f)
            )
            OutlinedTextField(
                value = if (p.estimatedCubYouthCount == 0) "" else p.estimatedCubYouthCount.toString(),
                onValueChange = { next ->
                    patchEvent { it.copy(estimatedCubYouthCount = maxOf(0, next.toIntOrNull() ?: 0)) }
                },
                label = { Text("Est. Cubs") },
                singleLine = true,
                modifier = Modifier.weight(0.8f)
            )
        }

        FilterChip(
            selected = p.balooOrRangeCertVerified,
            onClick = { patchEvent { it.copy(balooOrRangeCertVerified = !it.balooOrRangeCertVerified) } },
            label = { Text("BALOO / Council Range Safety Verified", style = MaterialTheme.typography.labelSmall) }
        )
        FilterChip(
            selected = p.scaleTrackOrGearTested,
            onClick = { patchEvent { it.copy(scaleTrackOrGearTested = !it.scaleTrackOrGearTested) } },
            label = { Text("Track / Scales / Activity Gear Tested", style = MaterialTheme.typography.labelSmall) }
        )
        FilterChip(
            selected = p.familyWelcomeAndJoinTableReady,
            onClick = { patchEvent { it.copy(familyWelcomeAndJoinTableReady = !it.familyWelcomeAndJoinTableReady) } },
            label = { Text("New-Family Welcome & BeAScout Table Ready", style = MaterialTheme.typography.labelSmall) }
        )

        SmallActionPill(
            text = "Copy District Cub Event Brief",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseSeason2Wave3Logic.buildDistrictCubFamilyEventText(state)
                copyFieldClipS2W3(context, "District Cub Event", txt)
                onToast("Copied District Cub Family Event Readiness")
            }
        )
    }
}

// ============================================================================
// 5. TROOP 377F FEEDER-PACK AOL OPEN HOUSE & WEBELOS WOODS HOSTING PLANNER
// ============================================================================

@Composable
fun Troop377AolOpenHousePlannerBentoCard(
    state: FieldhouseState,
    onUpdateSeason2Wave3: (Season2Wave3OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val s2w3 = state.season2Wave3Operations
    val p = s2w3.troop377AolOpenHouse
    val ev = remember(p) {
        FieldhouseSeason2Wave3Logic.evaluateTroop377AolOpenHouse(state)
    }

    fun patchHost(transform: (Troop377AolOpenHousePlanKt) -> Troop377AolOpenHousePlanKt) {
        onUpdateSeason2Wave3(s2w3.copy(troop377AolOpenHouse = transform(p)))
    }

    BentoCard {
        Text(
            text = "TROOP 377F FEEDER-PACK RECRUITING & AOL HOSTING",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Troop 377F AOL Open House & Patrol Skill Night Planner",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = ev.compactBadge,
            style = MaterialTheme.typography.bodySmall,
            color = if (ev.isHostingReady) EmeraldCubReady else MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = p.openHouseDate,
                onValueChange = { next -> patchHost { it.copy(openHouseDate = next) } },
                label = { Text("Date (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = if (p.expectedVisitingAolCount == 0) "" else p.expectedVisitingAolCount.toString(),
                onValueChange = { next ->
                    patchHost { it.copy(expectedVisitingAolCount = maxOf(0, next.toIntOrNull() ?: 0)) }
                },
                label = { Text("Est. AOLs") },
                singleLine = true,
                modifier = Modifier.weight(0.8f)
            )
        }

        OutlinedTextField(
            value = p.invitedPackCodesNote,
            onValueChange = { next -> patchHost { it.copy(invitedPackCodesNote = next) } },
            label = { Text("Invited Frontier Packs") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        FilterChip(
            selected = p.youthTroopGuidesAndSplAssigned,
            onClick = { patchHost { it.copy(youthTroopGuidesAndSplAssigned = !it.youthTroopGuidesAndSplAssigned) } },
            label = { Text("SPL & Youth Troop Guides Assigned", style = MaterialTheme.typography.labelSmall) }
        )
        FilterChip(
            selected = p.handsOnSkillStationReady,
            onClick = { patchHost { it.copy(handsOnSkillStationReady = !it.handsOnSkillStationReady) } },
            label = { Text("Hands-On Outdoor Skill / Cobbler Station", style = MaterialTheme.typography.labelSmall) }
        )
        FilterChip(
            selected = p.parentQaAndGearDisplayReady,
            onClick = { patchHost { it.copy(parentQaAndGearDisplayReady = !it.parentQaAndGearDisplayReady) } },
            label = { Text("Parent Q&A, HMSR Preview & Transfer Sheet", style = MaterialTheme.typography.labelSmall) }
        )

        SmallActionPill(
            text = "Copy Troop 377F Open House Invite",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseSeason2Wave3Logic.buildTroop377AolOpenHouseInviteText(state)
                copyFieldClipS2W3(context, "Troop 377F Open House", txt)
                onToast("Copied Troop 377F AOL Open House Invite")
            }
        )
    }
}

// ============================================================================
// 6. 2027 CUB SCOUT CAMPING, BALOO & AOL CROSSOVER GTSS REFEREE
// ============================================================================

@Composable
fun CubAndAol2027PolicyRefereeBentoCard(
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedId by remember {
        mutableStateOf(FieldhouseSeason2Wave3Logic.CUB_AND_AOL_2027_POLICY_RULINGS.first().id)
    }
    val ruling = remember(selectedId) {
        FieldhouseSeason2Wave3Logic.getCubAndAol2027PolicyRuling(selectedId)
    }

    BentoCard {
        Text(
            text = "2027 CUB SCOUT OUTDOOR & BRIDGING GUARDRAILS",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Cub Camping, BALOO, Tenting & AOL Crossover Referee",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FieldhouseSeason2Wave3Logic.CUB_AND_AOL_2027_POLICY_RULINGS.forEach { item ->
                FilterChip(
                    selected = item.id == ruling.id,
                    onClick = { selectedId = item.id },
                    label = { Text(item.shortTitle, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        TonalListTile {
            Text(
                text = "${ruling.shortTitle} • ${ruling.verdictBadge}",
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldCubReady,
                fontWeight = FontWeight.ExtraBold
            )
            Text(ruling.ruleSummary, style = MaterialTheme.typography.bodySmall)
        }

        TonalListTile {
            Text(
                text = "COLLABORATIVE COACHING TIP",
                style = MaterialTheme.typography.labelSmall,
                color = Gold400,
                fontWeight = FontWeight.ExtraBold
            )
            Text(ruling.fieldCoachingTip, style = MaterialTheme.typography.bodySmall)
            Text(
                text = "Citation: ${ruling.citation}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SmallActionPill(
            text = "Copy ${ruling.shortTitle} Ruling",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val txt = FieldhouseSeason2Wave3Logic.formatCubAndAol2027ShareText(ruling)
                copyFieldClipS2W3(context, ruling.shortTitle, txt)
                onToast("Copied \"${ruling.shortTitle}\" ruling")
            }
        )
    }
}
