package com.chadgeist.frontierfieldhouse.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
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
import com.chadgeist.frontierfieldhouse.util.FieldhouseWave6Logic

private val EmeraldReady = Color(0xFF34D399)

private fun copyFieldClip(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

// ============================================================================
// 1. JOIN-SCOUTING NIGHT & BEASCOUT DIGITAL FRONT-DOOR READINESS
// ============================================================================

@Composable
fun UnitRecruitmentAndBeAScoutBentoCard(
    state: FieldhouseState,
    scopedUnitId: String? = null,
    onUpdateWave6: (Wave6OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val summary = remember(state.units, state.wave6Operations) {
        FieldhouseWave6Logic.evaluatePortfolioRecruitmentReadiness(state)
    }
    val w6 = state.wave6Operations
    val visibleRows = remember(summary.rows, scopedUnitId) {
        if (scopedUnitId != null) summary.rows.filter { it.unitId == scopedUnitId } else summary.rows
    }

    fun patchPlan(
        unitId: String,
        transform: (Wave6UnitRecruitmentAndOutdoorPlanKt) -> Wave6UnitRecruitmentAndOutdoorPlanKt
    ) {
        val existing = w6.unitRecruitmentAndOutdoorByUnit[unitId]
            ?: Wave6UnitRecruitmentAndOutdoorPlanKt(unitId = unitId)
        onUpdateWave6(
            w6.copy(
                unitRecruitmentAndOutdoorByUnit = w6.unitRecruitmentAndOutdoorByUnit + (unitId to transform(existing))
            )
        )
    }

    BentoCard {
        Text(
            text = "MEMBERSHIP GROWTH & DIGITAL FRONT DOOR",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Join-Scouting Night & BeAScout Pin Readiness",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${summary.compactBadge} • +${summary.totalTargetNewYouthGoal} Youth Goal (confidential notes never exported)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        visibleRows.forEach { row ->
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
                        color = if (row.isDigitalFrontDoorReady) EmeraldReady else Gold400
                    )
                    Text(
                        text = "Size ${row.sizeMetricLabel} · Growth ${row.growthMetricLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = row.plan.beAScoutPinVerified,
                        onClick = {
                            patchPlan(row.unitId) { it.copy(beAScoutPinVerified = !it.beAScoutPinVerified) }
                        },
                        label = {
                            Text(
                                if (row.plan.beAScoutPinVerified) "✓ BeAScout Pin" else "Verify BeAScout",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                    FilterChip(
                        selected = row.plan.onlineAppsReviewedCurrent,
                        onClick = {
                            patchPlan(row.unitId) {
                                it.copy(onlineAppsReviewedCurrent = !it.onlineAppsReviewedCurrent)
                            }
                        },
                        label = {
                            Text(
                                if (row.plan.onlineAppsReviewedCurrent) "✓ Online Apps Current" else "Check Online Apps",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Welcome Goal: +${row.plan.targetNewYouthGoal} Scouts",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SmallActionPill(
                            text = "-1",
                            icon = Icons.Rounded.Remove,
                            onClick = {
                                patchPlan(row.unitId) {
                                    it.copy(targetNewYouthGoal = maxOf(0, it.targetNewYouthGoal - 1))
                                }
                            }
                        )
                        SmallActionPill(
                            text = "+1",
                            icon = Icons.Rounded.Add,
                            onClick = {
                                patchPlan(row.unitId) {
                                    it.copy(targetNewYouthGoal = it.targetNewYouthGoal + 1)
                                }
                            }
                        )
                    }
                }

                OutlinedTextField(
                    value = row.plan.joinNightDate,
                    onValueChange = { next -> patchPlan(row.unitId) { it.copy(joinNightDate = next) } },
                    label = { Text("Join-Scouting Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = row.plan.newFamilyWelcomeChairNote,
                    onValueChange = { next ->
                        patchPlan(row.unitId) { it.copy(newFamilyWelcomeChairNote = next) }
                    },
                    label = { Text("Adult New-Family Welcome Chair") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        SmallActionPill(
            text = "Copy Recruitment & BeAScout Brief",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val brief = FieldhouseWave6Logic.buildUnitRecruitmentCoachingBrief(state, scopedUnitId)
                copyFieldClip(context, "Recruitment Brief", brief)
                onToast("Copied Recruitment & BeAScout coaching brief")
            }
        )
    }
}

// ============================================================================
// 2. 12-MONTH UNIT OUTDOOR & SUPER-ACTIVITY CALENDAR READINESS
// ============================================================================

@Composable
fun UnitOutdoorCalendarReadinessBentoCard(
    state: FieldhouseState,
    onUpdateWave6: (Wave6OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val summary = remember(state.units, state.wave6Operations) {
        FieldhouseWave6Logic.evaluatePortfolioOutdoorCalendarReadiness(state)
    }
    val w6 = state.wave6Operations

    fun patchPlan(
        unitId: String,
        transform: (Wave6UnitRecruitmentAndOutdoorPlanKt) -> Wave6UnitRecruitmentAndOutdoorPlanKt
    ) {
        val existing = w6.unitRecruitmentAndOutdoorByUnit[unitId]
            ?: Wave6UnitRecruitmentAndOutdoorPlanKt(unitId = unitId)
        onUpdateWave6(
            w6.copy(
                unitRecruitmentAndOutdoorByUnit = w6.unitRecruitmentAndOutdoorByUnit + (unitId to transform(existing))
            )
        )
    }

    BentoCard {
        Text(
            text = "PROGRAM RETENTION & SUMMER CAMP READINESS",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "12-Month Outdoor & Super-Activity Calendar Readiness",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${summary.compactBadge} • ${summary.monthlyOrYearRoundCount}/6 Monthly/Year-Round",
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
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Outdoor Metric: ${row.outdoorMetricLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FieldhouseWave6Logic.OUTDOOR_RHYTHM_OPTIONS.forEach { opt ->
                        FilterChip(
                            selected = row.plan.outdoorRhythmStatus == opt,
                            onClick = { patchPlan(row.unitId) { it.copy(outdoorRhythmStatus = opt) } },
                            label = { Text(opt, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = row.plan.summerOrDayCampBooked,
                        onClick = {
                            patchPlan(row.unitId) { it.copy(summerOrDayCampBooked = !it.summerOrDayCampBooked) }
                        },
                        label = {
                            Text(
                                if (row.plan.summerOrDayCampBooked) "✓ Camp Booked" else "Camp Pending",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                    FilterChip(
                        selected = row.plan.annualCalendarShared,
                        onClick = {
                            patchPlan(row.unitId) { it.copy(annualCalendarShared = !it.annualCalendarShared) }
                        },
                        label = {
                            Text(
                                if (row.plan.annualCalendarShared) "✓ 12-Mo Calendar Shared" else "Calendar Draft",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                }

                OutlinedTextField(
                    value = row.plan.superActivityDestinationNote,
                    onValueChange = { next ->
                        patchPlan(row.unitId) { it.copy(superActivityDestinationNote = next) }
                    },
                    label = { Text("HMSR Week / Day Camp / Super-Activity Note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        SmallActionPill(
            text = "Copy 6-Unit Outdoor & Summer Camp Brief",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val brief = FieldhouseWave6Logic.buildPortfolioOutdoorProgramBriefText(state)
                copyFieldClip(context, "Outdoor Calendar Brief", brief)
                onToast("Copied 6-Unit Outdoor & Summer Camp Readiness Brief")
            }
        )
    }
}

// ============================================================================
// 3. OLEY ROUNDTABLE BREAKOUT FACILITATOR RUN-OF-SHOW & DEMO PREP KIT
// ============================================================================

@Composable
fun RoundtableBreakoutRunOfShowBentoCard(
    state: FieldhouseState,
    onUpdateWave6: (Wave6OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val w6 = state.wave6Operations
    val ros = w6.rtBreakoutRunOfShow
    val evalRes = remember(ros) {
        FieldhouseWave6Logic.evaluateRtBreakoutReadiness(state)
    }

    fun patchRos(transform: (RtBreakoutRunOfShowPlanKt) -> RtBreakoutRunOfShowPlanKt) {
        onUpdateWave6(w6.copy(rtBreakoutRunOfShow = transform(ros)))
    }

    BentoCard {
        Text(
            text = "OLEY ROUNDTABLE BREAKOUT CONTRIBUTOR • 20-MIN SESSION",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Breakout Facilitator Run-of-Show & Table Exercise Kit",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${evalRes.compactBadge} (private commissioner staff notes never included)",
            style = MaterialTheme.typography.bodySmall,
            color = if (evalRes.isFacilitatorReady) EmeraldReady else MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = ros.openingHook3Min,
            onValueChange = { next -> patchRos { it.copy(openingHook3Min = next) } },
            label = { Text("1. Opening Hook & Icebreaker (3 Min)") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = ros.coreDemo12Min,
            onValueChange = { next -> patchRos { it.copy(coreDemo12Min = next) } },
            label = { Text("2. Core Hands-On Demo / Table Swap (12 Min)") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = ros.unitTakeaway5Min,
            onValueChange = { next -> patchRos { it.copy(unitTakeaway5Min = next) } },
            label = { Text("3. Monday-Night Unit Action Takeaway (5 Min)") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = ros.cubFacilitatorAdult,
                onValueChange = { next -> patchRos { it.copy(cubFacilitatorAdult = next) } },
                label = { Text("Cub Facilitator") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = ros.troopFacilitatorAdult,
                onValueChange = { next -> patchRos { it.copy(troopFacilitatorAdult = next) } },
                label = { Text("Scouts BSA Facilitator") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        FilterChip(
            selected = ros.avAndHandoutsReady,
            onClick = { patchRos { it.copy(avAndHandoutsReady = !it.avAndHandoutsReady) } },
            label = {
                Text(if (ros.avAndHandoutsReady) "✓ Projector & Printed Copies Ready" else "Verify AV & Copies")
            }
        )

        SmallActionPill(
            text = "Copy 20-Min Facilitator Run-Sheet",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val text = FieldhouseWave6Logic.buildRtBreakoutFacilitatorRunSheetText(state)
                copyFieldClip(context, "Roundtable Run-Sheet", text)
                onToast("Copied 20-minute Roundtable Facilitator Run-Sheet")
            }
        )
    }
}

// ============================================================================
// 4. DISTRICT EVENT SITE, EMS & WEATHER CONTINGENCY PLAN
// ============================================================================

@Composable
fun DistrictEventSiteAndWeatherContingencyBentoCard(
    state: FieldhouseState,
    onUpdateWave6: (Wave6OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val w6 = state.wave6Operations
    val ec = w6.districtEventContingency
    val evalRes = remember(ec) {
        FieldhouseWave6Logic.evaluateDistrictEventContingency(state)
    }

    fun patchEc(transform: (DistrictEventContingencyPlanKt) -> DistrictEventContingencyPlanKt) {
        onUpdateWave6(w6.copy(districtEventContingency = transform(ec)))
    }

    BentoCard {
        Text(
            text = "FRONTIER DISTRICT ACTIVITIES • SITE & WEATHER GO / NO-GO",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "District Event Facilities, EMS & Weather Contingency",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = evalRes.compactBadge,
            style = MaterialTheme.typography.bodySmall,
            color = if (evalRes.isSiteCleared) EmeraldReady else MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FieldhouseWave6Logic.EVENT_WEATHER_POSTURES.forEach { posture ->
                FilterChip(
                    selected = ec.weatherPosture == posture,
                    onClick = { patchEc { it.copy(weatherPosture = posture) } },
                    label = { Text(posture, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = ec.hostPermitConfirmed,
                onClick = { patchEc { it.copy(hostPermitConfirmed = !it.hostPermitConfirmed) } },
                label = { Text(if (ec.hostPermitConfirmed) "✓ Host Permit Confirmed" else "Confirm Host Permit") }
            )
            FilterChip(
                selected = ec.firstAidAndWarmingStocked,
                onClick = { patchEc { it.copy(firstAidAndWarmingStocked = !it.firstAidAndWarmingStocked) } },
                label = { Text(if (ec.firstAidAndWarmingStocked) "✓ First-Aid & Warming Tent" else "Verify First-Aid Tent") }
            )
        }

        OutlinedTextField(
            value = ec.campmasterOrFacilityContact,
            onValueChange = { next -> patchEc { it.copy(campmasterOrFacilityContact = next) } },
            label = { Text("Campmaster / Host Facility Contact") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = ec.nearestUrgentCareNote,
            onValueChange = { next -> patchEc { it.copy(nearestUrgentCareNote = next) } },
            label = { Text("Nearest Urgent Care / Hospital Route") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = ec.parkingAndTrailerNote,
            onValueChange = { next -> patchEc { it.copy(parkingAndTrailerNote = next) } },
            label = { Text("Unit Trailer & Carpool Staging Plan") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        SmallActionPill(
            text = "Copy Site & Weather Contingency Brief",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val brief = FieldhouseWave6Logic.buildDistrictEventContingencyBriefText(state)
                copyFieldClip(context, "Event Contingency Plan", brief)
                onToast("Copied District Event Site, EMS & Weather Contingency Plan")
            }
        )
    }
}

// ============================================================================
// 5. TROOP 377F SPECIAL EVENT & COURT OF HONOR HOSPITALITY PLANNER
// ============================================================================

@Composable
fun Troop377SpecialEventHospitalityBentoCard(
    state: FieldhouseState,
    onUpdateWave6: (Wave6OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val w6 = state.wave6Operations
    val th = w6.troop377Hospitality
    val evalRes = remember(th) {
        FieldhouseWave6Logic.evaluateTroop377SpecialEventHospitality(state)
    }

    fun patchTh(transform: (Troop377SpecialEventHospitalityKt) -> Troop377SpecialEventHospitalityKt) {
        onUpdateWave6(w6.copy(troop377Hospitality = transform(th)))
    }

    BentoCard {
        Text(
            text = "TROOP 377F SPECIAL EVENTS CHAIR • COURTS OF HONOR & FAMILY NIGHTS",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Special Event, Banquet & Court of Honor Hospitality",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = evalRes.compactBadge,
            style = MaterialTheme.typography.bodySmall,
            color = if (evalRes.isEventReady) EmeraldReady else MaterialTheme.colorScheme.onSurfaceVariant
        )

        TonalListTile {
            OutlinedTextField(
                value = th.eventTitle,
                onValueChange = { next -> patchTh { it.copy(eventTitle = next) } },
                label = { Text("Event Title (e.g. Spring Court of Honor)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = th.eventDate,
                onValueChange = { next -> patchTh { it.copy(eventDate = next) } },
                label = { Text("Event Date (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Expected Guests (Aggregate): ${th.expectedGuestsCount}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallActionPill(
                        text = "-5",
                        icon = Icons.Rounded.Remove,
                        onClick = {
                            patchTh { it.copy(expectedGuestsCount = maxOf(0, it.expectedGuestsCount - 5)) }
                        }
                    )
                    SmallActionPill(
                        text = "+5",
                        icon = Icons.Rounded.Add,
                        onClick = {
                            patchTh { it.copy(expectedGuestsCount = it.expectedGuestsCount + 5) }
                        }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FieldhouseWave6Logic.TROOP_377_HOSPITALITY_LEADS.forEach { lead ->
                    FilterChip(
                        selected = th.hospitalityLead == lead,
                        onClick = { patchTh { it.copy(hospitalityLead = lead) } },
                        label = { Text(lead, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = th.ceremonyScriptReady,
                    onClick = { patchTh { it.copy(ceremonyScriptReady = !it.ceremonyScriptReady) } },
                    label = { Text(if (th.ceremonyScriptReady) "✓ Ceremony Script Ready" else "Mark Script Ready") }
                )
                FilterChip(
                    selected = th.hallSetupVerified,
                    onClick = { patchTh { it.copy(hallSetupVerified = !it.hallSetupVerified) } },
                    label = { Text(if (th.hallSetupVerified) "✓ Hall & Refreshments Ready" else "Verify Hall Setup") }
                )
            }

            OutlinedTextField(
                value = th.venueSetupNote,
                onValueChange = { next -> patchTh { it.copy(venueSetupNote = next) } },
                label = { Text("Venue, Refreshments & Table Setup Notes") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        SmallActionPill(
            text = "Copy Special Event Plan",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val plan = FieldhouseWave6Logic.buildTroop377SpecialEventPlanText(state)
                copyFieldClip(context, "Troop 377F Event Plan", plan)
                onToast("Copied Troop 377F Special Event & Hospitality Plan")
            }
        )
    }
}

// ============================================================================
// 6. TROOP 377F NEW-SCOUT & CROSSOVER FAMILY ONBOARDING TRACKER
// ============================================================================

@Composable
fun Troop377NewScoutOnboardingBentoCard(
    state: FieldhouseState,
    onUpdateWave6: (Wave6OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val w6 = state.wave6Operations
    val nso = w6.troop377NewScoutOnboarding
    val evalRes = remember(nso) {
        FieldhouseWave6Logic.evaluateTroop377NewScoutOnboarding(state)
    }

    fun patchNso(transform: (Troop377NewScoutOnboardingKt) -> Troop377NewScoutOnboardingKt) {
        onUpdateWave6(w6.copy(troop377NewScoutOnboarding = transform(nso)))
    }

    BentoCard {
        Text(
            text = "TROOP 377F ASSISTANT SCOUTMASTER • FIRST-YEAR & HMSR WELCOME",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "New-Scout & Crossover Family Onboarding Tracker",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${evalRes.compactBadge} (aggregate counts only — zero youth PII)",
            style = MaterialTheme.typography.bodySmall,
            color = if (evalRes.isFullyOnboarded) EmeraldReady else MaterialTheme.colorScheme.onSurfaceVariant
        )

        TonalListTile {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Incoming First-Year Scouts: ${nso.incomingFirstYearCount}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallActionPill(
                        text = "-1",
                        icon = Icons.Rounded.Remove,
                        onClick = {
                            patchNso { it.copy(incomingFirstYearCount = maxOf(0, it.incomingFirstYearCount - 1)) }
                        }
                    )
                    SmallActionPill(
                        text = "+1",
                        icon = Icons.Rounded.Add,
                        onClick = {
                            patchNso { it.copy(incomingFirstYearCount = it.incomingFirstYearCount + 1) }
                        }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Patrol & Handbook Assigned: ${nso.patrolAndHandbookAssignedCount}/${nso.incomingFirstYearCount}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallActionPill(
                        text = "-1",
                        icon = Icons.Rounded.Remove,
                        onClick = {
                            patchNso {
                                it.copy(patrolAndHandbookAssignedCount = maxOf(0, it.patrolAndHandbookAssignedCount - 1))
                            }
                        }
                    )
                    SmallActionPill(
                        text = "+1",
                        icon = Icons.Rounded.Add,
                        onClick = {
                            patchNso {
                                it.copy(patrolAndHandbookAssignedCount = it.patrolAndHandbookAssignedCount + 1)
                            }
                        }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Spring Shakeout Campout Done: ${nso.shakeoutCampoutCompletedCount}/${nso.incomingFirstYearCount}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallActionPill(
                        text = "-1",
                        icon = Icons.Rounded.Remove,
                        onClick = {
                            patchNso {
                                it.copy(shakeoutCampoutCompletedCount = maxOf(0, it.shakeoutCampoutCompletedCount - 1))
                            }
                        }
                    )
                    SmallActionPill(
                        text = "+1",
                        icon = Icons.Rounded.Add,
                        onClick = {
                            patchNso {
                                it.copy(shakeoutCampoutCompletedCount = it.shakeoutCampoutCompletedCount + 1)
                            }
                        }
                    )
                }
            }

            FilterChip(
                selected = nso.parentOrientationHeld,
                onClick = { patchNso { it.copy(parentOrientationHeld = !it.parentOrientationHeld) } },
                label = {
                    Text(
                        if (nso.parentOrientationHeld) "✓ Parent & HMSR Orientation Held" else "Mark Parent Orientation Held"
                    )
                }
            )

            OutlinedTextField(
                value = nso.troopGuideAsmMentor,
                onValueChange = { next -> patchNso { it.copy(troopGuideAsmMentor = next) } },
                label = { Text("Adult ASM / First-Year Mentor") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = nso.hmsrFirstYearProgramNote,
                onValueChange = { next -> patchNso { it.copy(hmsrFirstYearProgramNote = next) } },
                label = { Text("HMSR First-Year Camper Program / Gear Note") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        SmallActionPill(
            text = "Copy New-Family Welcome Summary",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val text = FieldhouseWave6Logic.buildTroop377NewFamilyOnboardingText(state)
                copyFieldClip(context, "Troop 377F Welcome Summary", text)
                onToast("Copied Troop 377F New-Family Welcome Summary")
            }
        )
    }
}

// ============================================================================
// 7. 2027 DIGITAL SAFEGUARDING, UNIT FUNDRAISING & FISCAL COMPLIANCE REFEREE
// ============================================================================

@Composable
fun FiscalAndSafeguarding2027RefereeBentoCard(
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedId by remember { mutableStateOf("unit-money-earning-and-accounts") }
    val ruling = remember(selectedId) {
        FieldhouseWave6Logic.getFiscalSafeguarding2027Ruling(selectedId)
    }

    BentoCard {
        Text(
            text = "COMMITTEE & SAFEGUARDING QUICK RULINGS • 2027 STANDARDS",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Digital Two-Deep, Turning-18, Medical Forms & Fiscal Referee",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FieldhouseWave6Logic.FISCAL_SAFEGUARDING_2027_RULINGS.forEach { item ->
                FilterChip(
                    selected = selectedId == item.id,
                    onClick = { selectedId = item.id },
                    label = { Text(item.shortTitle, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        TonalListTile {
            Text(
                text = "${ruling.categoryLabel} • ${ruling.verdictBadge}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = EmeraldReady
            )
            Text(
                text = ruling.rulingSummary,
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "Reference: ${ruling.citation}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SmallActionPill(
            text = "Copy Committee Guidance",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                copyFieldClip(context, ruling.shortTitle, ruling.leaderShareText)
                onToast("Copied policy guidance: ${ruling.shortTitle}")
            }
        )
    }
}
