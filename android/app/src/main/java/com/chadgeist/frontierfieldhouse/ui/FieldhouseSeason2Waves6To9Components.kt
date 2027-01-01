package com.chadgeist.frontierfieldhouse.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chadgeist.frontierfieldhouse.model.*
import com.chadgeist.frontierfieldhouse.ui.components.BentoCard
import com.chadgeist.frontierfieldhouse.ui.components.SmallActionPill
import com.chadgeist.frontierfieldhouse.ui.components.TonalListTile
import com.chadgeist.frontierfieldhouse.ui.theme.Gold400
import com.chadgeist.frontierfieldhouse.ui.theme.Pine950
import com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves6To9Logic
import com.chadgeist.frontierfieldhouse.util.FieldhouseWave5Logic
import com.chadgeist.frontierfieldhouse.util.FieldhouseWave9Logic
import kotlinx.coroutines.delay
import java.time.Instant

private val EmeraldOkW69 = Color(0xFF34D399)
private val RoseAlertW69 = Color(0xFFFB7185)

private fun copyFieldClipW69(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

// ============================================================================
// 1. CHARTERED PARTNER, FACILITY STEWARDSHIP & COMMUNITY VISIBILITY BENTO CARD
// ============================================================================

@Composable
fun CharterPartnerAndVisibilityBentoCard(
    state: FieldhouseState,
    onUpdateSeason2Wave6: (Season2Wave6OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val s2w6 = state.season2Wave6Operations
    val summary = remember(state.units, s2w6) {
        FieldhouseSeason2Waves6To9Logic.evaluatePortfolioCharterAndVisibility(state)
    }
    var selectedUnitId by remember { mutableStateOf("pack-307") }
    var subTab by remember { mutableStateOf("charter") }

    val activeRow = summary.rows.firstOrNull { it.unitId == selectedUnitId } ?: summary.rows.first()
    val plan = activeRow.plan

    fun updatePlan(updated: UnitCharterAndVisibilityPlanKt) {
        onUpdateSeason2Wave6(
            s2w6.copy(
                charterAndVisibilityByUnit = s2w6.charterAndVisibilityByUnit + (activeRow.unitId to updated)
            )
        )
    }

    BentoCard {
        Text(
            text = "CHARTERED PARTNER, FACILITY STEWARDSHIP & VISIBILITY",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "IH/COR Annual Agreements, Hall Key Custody & BeAScout Audit",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Agreements: ${summary.charterAgreementsSignedCount}/6 • Facility Ready: ${summary.facilityReadyUnitsCount}/6 • Visibility Ready: ${summary.visibilityReadyUnitsCount}/6",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            summary.rows.forEach { r ->
                val active = r.unitId == activeRow.unitId
                SmallActionPill(
                    text = if (r.isFullyPartnerReady) "${r.badgeLabel} ✓" else r.badgeLabel,
                    containerColor = if (active) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (active) Pine950 else MaterialTheme.colorScheme.onSurface,
                    onClick = { selectedUnitId = r.unitId }
                )
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "charter" to "IH & COR Agreement",
                "facility" to "Facility & Keys (${activeRow.facilityStewardshipScore}/4)",
                "visibility" to "BeAScout & Map (${activeRow.visibilityScore}/4)"
            ).forEach { (id, lbl) ->
                val active = subTab == id
                SmallActionPill(
                    text = lbl,
                    containerColor = if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = if (active) Gold400 else MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = { subTab = id }
                )
            }
        }

        when (subTab) {
            "charter" -> {
                OutlinedTextField(
                    value = plan.institutionalHeadName,
                    onValueChange = { updatePlan(plan.copy(institutionalHeadName = it)) },
                    label = { Text("Institutional Head (IH / Pastor / Executive)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = plan.charterAgreementSignedDate,
                    onValueChange = { updatePlan(plan.copy(charterAgreementSignedDate = it)) },
                    label = { Text("Annual Charter Agreement Signed Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                TonalListTile {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { updatePlan(plan.copy(corContactVerified = !plan.corContactVerified)) }
                    ) {
                        Checkbox(
                            checked = plan.corContactVerified,
                            onCheckedChange = { updatePlan(plan.copy(corContactVerified = it)) }
                        )
                        Text("COR Active & Adult Approval Workflow Verified", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { updatePlan(plan.copy(executiveVisitCompleted = !plan.executiveVisitCompleted)) }
                    ) {
                        Checkbox(
                            checked = plan.executiveVisitCompleted,
                            onCheckedChange = { updatePlan(plan.copy(executiveVisitCompleted = it)) }
                        )
                        Text("Annual IH / Chartered Partner Relationship Visit Completed", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            "facility" -> {
                OutlinedTextField(
                    value = plan.primaryKeyholderAdult,
                    onValueChange = { updatePlan(plan.copy(primaryKeyholderAdult = it)) },
                    label = { Text("Primary Hall/Church Keyholder Adult") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = plan.backupKeyholderAdult,
                    onValueChange = { updatePlan(plan.copy(backupKeyholderAdult = it)) },
                    label = { Text("Backup Keyholder Adult") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                TonalListTile {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { updatePlan(plan.copy(postMeetingRoomResetStandard = !plan.postMeetingRoomResetStandard)) }
                    ) {
                        Checkbox(
                            checked = plan.postMeetingRoomResetStandard,
                            onCheckedChange = { updatePlan(plan.copy(postMeetingRoomResetStandard = it)) }
                        )
                        Text("Post-Meeting Room Care Checklist Active (Chairs, Trash, Locks)", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { updatePlan(plan.copy(annualFacilityWalkthroughDone = !plan.annualFacilityWalkthroughDone)) }
                    ) {
                        Checkbox(
                            checked = plan.annualFacilityWalkthroughDone,
                            onCheckedChange = { updatePlan(plan.copy(annualFacilityWalkthroughDone = it)) }
                        )
                        Text("Annual Facility Stewardship & Storage Walk-Through Verified", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            else -> {
                OutlinedTextField(
                    value = plan.leadResponseOwnerAdult,
                    onValueChange = { updatePlan(plan.copy(leadResponseOwnerAdult = it)) },
                    label = { Text("48-Hour Online Inquiry / New-Family Welcome Owner") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                TonalListTile {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { updatePlan(plan.copy(beAScoutPinCoordinatesVerified = !plan.beAScoutPinCoordinatesVerified)) }
                    ) {
                        Checkbox(
                            checked = plan.beAScoutPinCoordinatesVerified,
                            onCheckedChange = { updatePlan(plan.copy(beAScoutPinCoordinatesVerified = it)) }
                        )
                        Text("BeAScout.org Pin Address, Meeting Night & Apply-Online Active", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { updatePlan(plan.copy(googleMapsAndBulletinListed = !plan.googleMapsAndBulletinListed)) }
                    ) {
                        Checkbox(
                            checked = plan.googleMapsAndBulletinListed,
                            onCheckedChange = { updatePlan(plan.copy(googleMapsAndBulletinListed = it)) }
                        )
                        Text("Chartered Partner Website / Bulletin & Google Map Venue Accurate", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { updatePlan(plan.copy(localSocialVisibilityActive = !plan.localSocialVisibilityActive)) }
                    ) {
                        Checkbox(
                            checked = plan.localSocialVisibilityActive,
                            onCheckedChange = { updatePlan(plan.copy(localSocialVisibilityActive = it)) }
                        )
                        Text("Local Community Visibility Current (Zero Youth Full-Name Tags)", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        SmallActionPill(
            text = "Copy Partner & Visibility Brief",
            icon = Icons.Rounded.ContentCopy,
            onClick = {
                val txt = FieldhouseSeason2Waves6To9Logic.buildCharterPartnerAndVisibilityBriefText(state)
                copyFieldClipW69(context, "Charter Partner Brief", txt)
                onToast("Copied Chartered Partner & Visibility Brief")
            }
        )
    }
}

// ============================================================================
// 2. FRONTIER DISTRICT SCHOOL & CIVIC FLYER DISTRIBUTION MATRIX BENTO CARD
// ============================================================================

@Composable
fun DistrictCommunityFlyerMatrixBentoCard(
    state: FieldhouseState,
    onUpdateSeason2Wave6: (Season2Wave6OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val s2w6 = state.season2Wave6Operations
    val ev = remember(s2w6.districtFlyerChannels) {
        FieldhouseSeason2Waves6To9Logic.evaluateDistrictFlyerDistribution(state)
    }

    fun updateChannel(id: String, transform: (DistrictFlyerChannelItemKt) -> DistrictFlyerChannelItemKt) {
        val now = Instant.now().toString()
        onUpdateSeason2Wave6(
            s2w6.copy(
                districtFlyerChannels = s2w6.districtFlyerChannels.map {
                    if (it.id == id) transform(it).copy(updatedAt = now) else it
                }
            )
        )
    }

    BentoCard {
        Text(
            text = "FRONTIER DISTRICT SCHOOL & CIVIC FLYER MATRIX",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "School-District E-Flyer Approvals & Community Board Coverage",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Approved: ${ev.approvedCount}/${ev.channels.size} • Sent: ${ev.distributedCount}/${ev.channels.size} • Civic Boards: ${ev.civicPostedCount}/${ev.channels.size}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        ev.channels.forEach { ch ->
            TonalListTile {
                Text(ch.schoolOrCommunityName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SmallActionPill(
                        text = if (ch.eflyerApproved) "✓ Approved" else "Approved",
                        containerColor = if (ch.eflyerApproved) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (ch.eflyerApproved) Pine950 else MaterialTheme.colorScheme.onSurface,
                        onClick = { updateChannel(ch.id) { it.copy(eflyerApproved = !it.eflyerApproved) } }
                    )
                    SmallActionPill(
                        text = if (ch.flyersDistributed) "✓ Sent" else "Sent",
                        containerColor = if (ch.flyersDistributed) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (ch.flyersDistributed) Pine950 else MaterialTheme.colorScheme.onSurface,
                        onClick = { updateChannel(ch.id) { it.copy(flyersDistributed = !it.flyersDistributed) } }
                    )
                    SmallActionPill(
                        text = if (ch.civicBoardPosted) "✓ Civic Board" else "Civic Board",
                        containerColor = if (ch.civicBoardPosted) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (ch.civicBoardPosted) Pine950 else MaterialTheme.colorScheme.onSurface,
                        onClick = { updateChannel(ch.id) { it.copy(civicBoardPosted = !it.civicBoardPosted) } }
                    )
                }
            }
        }

        SmallActionPill(
            text = "Copy Flyer Matrix for Abby & Andy",
            icon = Icons.Rounded.ContentCopy,
            onClick = {
                val txt = FieldhouseSeason2Waves6To9Logic.buildDistrictFlyerDistributionBriefText(state)
                copyFieldClipW69(context, "Frontier Flyer Matrix", txt)
                onToast("Copied Frontier Flyer Distribution Matrix")
            }
        )
    }
}

// ============================================================================
// 3. TROOP 377F SCOUT SUNDAY & CHARTERED ORG APPRECIATION BENTO CARD
// ============================================================================

@Composable
fun Troop377CharterAppreciationAndScoutSundayBentoCard(
    state: FieldhouseState,
    onUpdateSeason2Wave6: (Season2Wave6OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val s2w6 = state.season2Wave6Operations
    val (plan, ready) = remember(s2w6.troop377ScoutSundayPlan) {
        FieldhouseSeason2Waves6To9Logic.evaluateTroop377ScoutSundayPlan(state)
    }

    fun update(next: Troop377ScoutSundayAndCharterPlanKt) {
        onUpdateSeason2Wave6(s2w6.copy(troop377ScoutSundayPlan = next))
    }

    BentoCard {
        Text(
            text = "TROOP 377F CHARTERED PARTNER GRATITUDE",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Scout Sunday Service & Chartered Org Appreciation Coordinator",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = if (ready) "Status: Program Ready ✓" else "Status: Planning in Progress",
            style = MaterialTheme.typography.labelSmall,
            color = if (ready) EmeraldOkW69 else Gold400,
            fontWeight = FontWeight.Bold
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("Scout Sunday / Sabbath", "Chartered Org Appreciation Dinner").forEach { m ->
                val active = plan.eventMode == m
                SmallActionPill(
                    text = m,
                    containerColor = if (active) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (active) Pine950 else MaterialTheme.colorScheme.onSurface,
                    onClick = { update(plan.copy(eventMode = m)) }
                )
            }
        }

        OutlinedTextField(
            value = plan.eventDate,
            onValueChange = { update(plan.copy(eventDate = it)) },
            label = { Text("Service / Dinner Date (YYYY-MM-DD)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Youth Color Guard & Greeters: ${plan.youthColorGuardAndGreetersCount}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SmallActionPill(
                    text = "-1",
                    onClick = { update(plan.copy(youthColorGuardAndGreetersCount = maxOf(0, plan.youthColorGuardAndGreetersCount - 1))) }
                )
                SmallActionPill(
                    text = "+1",
                    containerColor = Gold400,
                    contentColor = Pine950,
                    onClick = { update(plan.copy(youthColorGuardAndGreetersCount = plan.youthColorGuardAndGreetersCount + 1)) }
                )
            }
        }

        TonalListTile {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { update(plan.copy(youthImpactReportReady = !plan.youthImpactReportReady)) }
            ) {
                Checkbox(
                    checked = plan.youthImpactReportReady,
                    onCheckedChange = { update(plan.copy(youthImpactReportReady = it)) }
                )
                Text("SPL / Youth Service Hours & Impact Highlight Prepared", style = MaterialTheme.typography.bodySmall)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { update(plan.copy(pastorOrIhRecognitionReady = !plan.pastorOrIhRecognitionReady)) }
            ) {
                Checkbox(
                    checked = plan.pastorOrIhRecognitionReady,
                    onCheckedChange = { update(plan.copy(pastorOrIhRecognitionReady = it)) }
                )
                Text("IH / Pastor Thank-You Certificate or Appreciation Gift Ready", style = MaterialTheme.typography.bodySmall)
            }
        }

        SmallActionPill(
            text = "Copy Scout Sunday / Appreciation Program",
            icon = Icons.Rounded.ContentCopy,
            onClick = {
                val txt = FieldhouseSeason2Waves6To9Logic.buildTroop377ScoutSundayBriefText(state)
                copyFieldClipW69(context, "Troop 377F Scout Sunday", txt)
                onToast("Copied Troop 377F Scout Sunday / Appreciation Brief")
            }
        )
    }
}

// ============================================================================
// 4. 6-UNIT SUMMER RESIDENT & CUB DAY CAMP VERIFICATION BENTO CARD
// ============================================================================

@Composable
fun SixUnitSummerAndDayCampTrackerBentoCard(
    state: FieldhouseState,
    onUpdateSeason2Wave7: (Season2Wave7OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val s2w7 = state.season2Wave7Operations
    val ev = remember(s2w7.unitSummerCampByUnit) {
        FieldhouseSeason2Waves6To9Logic.evaluateSixUnitSummerCampReadiness(state)
    }
    var selectedUnitId by remember { mutableStateOf("pack-307") }
    val activeRow = ev.rows.firstOrNull { it.unitId == selectedUnitId } ?: ev.rows.first()
    val plan = activeRow.plan

    fun updatePlan(next: UnitSummerAndDayCampPlanKt) {
        onUpdateSeason2Wave7(
            s2w7.copy(
                unitSummerCampByUnit = s2w7.unitSummerCampByUnit + (activeRow.unitId to next)
            )
        )
    }

    BentoCard {
        Text(
            text = "6-UNIT SUMMER RESIDENT & CUB DAY CAMP TRACKER",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "HMSR Summer Camp & Frontier Cub Day Camp Verification",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Booked w/ Deposit & Lead: ${ev.bookedUnitsCount}/6 • Aggregate Planned Youth: ${ev.totalEstimatedYouthCount}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ev.rows.forEach { r ->
                val active = r.unitId == activeRow.unitId
                SmallActionPill(
                    text = if (r.isCampBooked) "${r.badgeLabel} ✓" else r.badgeLabel,
                    containerColor = if (active) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (active) Pine950 else MaterialTheme.colorScheme.onSurface,
                    onClick = { selectedUnitId = r.unitId }
                )
            }
        }

        OutlinedTextField(
            value = plan.campDestination,
            onValueChange = { updatePlan(plan.copy(campDestination = it)) },
            label = { Text("Camp Venue (HMSR Resident / Cub Day Camp)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = plan.campWeekDates,
            onValueChange = { updatePlan(plan.copy(campWeekDates = it)) },
            label = { Text("Camp Week / Dates") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = plan.campLeaderAdult,
            onValueChange = { updatePlan(plan.copy(campLeaderAdult = it)) },
            label = { Text("Unit Camp Coordinator Adult") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Aggregate Planned Youth: ${plan.estimatedYouthCount}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SmallActionPill(
                    text = "-1",
                    onClick = { updatePlan(plan.copy(estimatedYouthCount = maxOf(0, plan.estimatedYouthCount - 1))) }
                )
                SmallActionPill(
                    text = "+1",
                    containerColor = Gold400,
                    contentColor = Pine950,
                    onClick = { updatePlan(plan.copy(estimatedYouthCount = plan.estimatedYouthCount + 1)) }
                )
            }
        }

        TonalListTile {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { updatePlan(plan.copy(depositSubmitted = !plan.depositSubmitted)) }
            ) {
                Checkbox(
                    checked = plan.depositSubmitted,
                    onCheckedChange = { updatePlan(plan.copy(depositSubmitted = it)) }
                )
                Text("Council Camp Deposit Submitted", style = MaterialTheme.typography.bodySmall)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { updatePlan(plan.copy(campershipsReviewed = !plan.campershipsReviewed)) }
            ) {
                Checkbox(
                    checked = plan.campershipsReviewed,
                    onCheckedChange = { updatePlan(plan.copy(campershipsReviewed = it)) }
                )
                Text("Council Campership Deadlines Shared w/ Families", style = MaterialTheme.typography.bodySmall)
            }
        }

        SmallActionPill(
            text = "Copy 6-Unit Summer Camp Summary",
            icon = Icons.Rounded.ContentCopy,
            onClick = {
                val txt = FieldhouseSeason2Waves6To9Logic.buildSixUnitSummerCampBriefText(state)
                copyFieldClipW69(context, "6-Unit Summer Camp", txt)
                onToast("Copied 6-Unit Summer & Day Camp Summary")
            }
        )
    }
}

// ============================================================================
// 5. TROOP 377F HMSR WEEKLONG OPERATIONS & PARTIAL-WEEK ROTATION BENTO CARD
// ============================================================================

@Composable
fun Troop377HmsrWeeklongOpsBentoCard(
    state: FieldhouseState,
    onUpdateSeason2Wave7: (Season2Wave7OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val s2w7 = state.season2Wave7Operations
    val ev = remember(s2w7) {
        FieldhouseSeason2Waves6To9Logic.evaluateTroop377HmsrWeeklongOps(state)
    }
    var subTab by remember { mutableStateOf("daily") }
    var newShiftAdult by remember { mutableStateOf("") }
    var newShiftFemale by remember { mutableStateOf(false) }

    val med = s2w7.hmsrMedicalAndHeatAudit

    BentoCard {
        Text(
            text = "TROOP 377F HMSR WEEKLONG CAMP COMMAND",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Sun–Sat Check-In Log, Partial-Week Adult Rotation, Med Lockbox & Cohorts",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Check-Ins: ${ev.checkedInDaysCount}/7 • 7-Day Two-Deep: ${if (ev.rotationFullyCompliant) "Unbroken ✓" else "Needs Shifts"} • Med/Heat: ${if (ev.medicalAndHeatReady) "Verified ✓" else "Pending"}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "daily" to "Daily Log (${ev.checkedInDaysCount}/7)",
                "rotation" to "2-Deep Rotation (${if (ev.rotationFullyCompliant) "OK" else "Gap"})",
                "medical" to "Med Lockbox & Heat",
                "cohorts" to "Trailblazer & High-Adv"
            ).forEach { (id, lbl) ->
                val active = subTab == id
                SmallActionPill(
                    text = lbl,
                    containerColor = if (active) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (active) Pine950 else MaterialTheme.colorScheme.onSurface,
                    onClick = { subTab = id }
                )
            }
        }

        when (subTab) {
            "daily" -> {
                TonalListTile {
                    FieldhouseSeason2Waves6To9Logic.HMSR_WEEK_DAYS.forEach { d ->
                        val item = s2w7.hmsrDailyCheckIns[d.key] ?: HmsrDailyLeaderCheckInItemKt(d.key)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onUpdateSeason2Wave7(
                                        s2w7.copy(
                                            hmsrDailyCheckIns = s2w7.hmsrDailyCheckIns +
                                                (d.key to item.copy(checkedIn = !item.checkedIn))
                                        )
                                    )
                                }
                        ) {
                            Checkbox(
                                checked = item.checkedIn,
                                onCheckedChange = { chk ->
                                    onUpdateSeason2Wave7(
                                        s2w7.copy(
                                            hmsrDailyCheckIns = s2w7.hmsrDailyCheckIns +
                                                (d.key to item.copy(checkedIn = chk))
                                        )
                                    )
                                }
                            )
                            Text(d.fullLabel, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            "rotation" -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onUpdateSeason2Wave7(
                                s2w7.copy(
                                    hmsrMedicalAndHeatAudit = med.copy(
                                        femaleYouthOvernightAttending = !med.femaleYouthOvernightAttending
                                    )
                                )
                            )
                        }
                ) {
                    Checkbox(
                        checked = med.femaleYouthOvernightAttending,
                        onCheckedChange = {
                            onUpdateSeason2Wave7(
                                s2w7.copy(hmsrMedicalAndHeatAudit = med.copy(femaleYouthOvernightAttending = it))
                            )
                        }
                    )
                    Text("Female Youth Overnight (≥1 Female 21+ Every Night)", style = MaterialTheme.typography.bodySmall)
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ev.dayCoverage.forEach { d ->
                        SmallActionPill(
                            text = "${d.shortLabel}: ${d.twoDeep21PlusCount}",
                            containerColor = if (d.dayPass) Color(0xFF14532D) else Color(0xFF7F1D1D),
                            contentColor = Color.White,
                            onClick = {}
                        )
                    }
                }

                OutlinedTextField(
                    value = newShiftAdult,
                    onValueChange = { newShiftAdult = it },
                    label = { Text("Add Registered 21+ Adult Leader") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = newShiftFemale, onCheckedChange = { newShiftFemale = it })
                        Text("Female 21+", style = MaterialTheme.typography.bodySmall)
                    }
                    SmallActionPill(
                        text = "+ Add Full-Week Shift",
                        containerColor = Gold400,
                        contentColor = Pine950,
                        onClick = {
                            val clean = newShiftAdult.trim()
                            if (clean.isNotEmpty()) {
                                val created = HmsrPartialWeekAdultShiftKt(
                                    id = "hmsr-rot-${System.currentTimeMillis()}",
                                    adultName = clean,
                                    isRegistered21PlusYpt = true,
                                    isFemale21Plus = newShiftFemale,
                                    coveredDays = FieldhouseSeason2Waves6To9Logic.HMSR_WEEK_DAYS.map { it.key },
                                    updatedAt = Instant.now().toString()
                                )
                                onUpdateSeason2Wave7(
                                    s2w7.copy(hmsrAdultRotationShifts = s2w7.hmsrAdultRotationShifts + created)
                                )
                                newShiftAdult = ""
                                newShiftFemale = false
                            }
                        }
                    )
                }

                s2w7.hmsrAdultRotationShifts.forEach { sh ->
                    TonalListTile {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (sh.isFemale21Plus) "${sh.adultName} (Female 21+)" else sh.adultName,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                            SmallActionPill(
                                text = "Remove",
                                onClick = {
                                    onUpdateSeason2Wave7(
                                        s2w7.copy(
                                            hmsrAdultRotationShifts = s2w7.hmsrAdultRotationShifts.filterNot { it.id == sh.id }
                                        )
                                    )
                                }
                            )
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FieldhouseSeason2Waves6To9Logic.HMSR_WEEK_DAYS.forEach { d ->
                                val on = sh.coveredDays.contains(d.key)
                                SmallActionPill(
                                    text = d.shortLabel,
                                    containerColor = if (on) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = if (on) Pine950 else MaterialTheme.colorScheme.onSurfaceVariant,
                                    onClick = {
                                        val nextDays = if (on) sh.coveredDays - d.key else sh.coveredDays + d.key
                                        onUpdateSeason2Wave7(
                                            s2w7.copy(
                                                hmsrAdultRotationShifts = s2w7.hmsrAdultRotationShifts.map {
                                                    if (it.id == sh.id) it.copy(coveredDays = nextDays, updatedAt = Instant.now().toString()) else it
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
            "medical" -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Sunday Health Lodge Re-Check Count: ${med.sundayMedicalRecheckCount}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SmallActionPill(
                            text = "-1",
                            onClick = {
                                onUpdateSeason2Wave7(
                                    s2w7.copy(hmsrMedicalAndHeatAudit = med.copy(sundayMedicalRecheckCount = maxOf(0, med.sundayMedicalRecheckCount - 1)))
                                )
                            }
                        )
                        SmallActionPill(
                            text = "+1",
                            containerColor = Gold400,
                            contentColor = Pine950,
                            onClick = {
                                onUpdateSeason2Wave7(
                                    s2w7.copy(hmsrMedicalAndHeatAudit = med.copy(sundayMedicalRecheckCount = med.sundayMedicalRecheckCount + 1))
                                )
                            }
                        )
                    }
                }
                TonalListTile {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = med.doubleLockedMedBoxVerified,
                            onCheckedChange = {
                                onUpdateSeason2Wave7(s2w7.copy(hmsrMedicalAndHeatAudit = med.copy(doubleLockedMedBoxVerified = it)))
                            }
                        )
                        Text("Medication Lockbox Verified (Rescue Meds Accessible)", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = med.dailyHydrationAndHeatIndexChecked,
                            onCheckedChange = {
                                onUpdateSeason2Wave7(s2w7.copy(hmsrMedicalAndHeatAudit = med.copy(dailyHydrationAndHeatIndexChecked = it)))
                            }
                        )
                        Text("Campsite Water Igloos & Afternoon Heat-Index Checks Active", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = med.buddyBoardAndSiteFirstAidVerified,
                            onCheckedChange = {
                                onUpdateSeason2Wave7(s2w7.copy(hmsrMedicalAndHeatAudit = med.copy(buddyBoardAndSiteFirstAidVerified = it)))
                            }
                        )
                        Text("Sign-Out Buddy Board & Troop First-Aid Kit Posted", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            else -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("First-Year (Trailblazer): ${med.trailblazerFirstYearCount}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SmallActionPill(
                            text = "-1",
                            onClick = { onUpdateSeason2Wave7(s2w7.copy(hmsrMedicalAndHeatAudit = med.copy(trailblazerFirstYearCount = maxOf(0, med.trailblazerFirstYearCount - 1)))) }
                        )
                        SmallActionPill(
                            text = "+1",
                            containerColor = Gold400,
                            contentColor = Pine950,
                            onClick = { onUpdateSeason2Wave7(s2w7.copy(hmsrMedicalAndHeatAudit = med.copy(trailblazerFirstYearCount = med.trailblazerFirstYearCount + 1))) }
                        )
                    }
                }
                OutlinedTextField(
                    value = med.trailblazerMentorAdult,
                    onValueChange = { onUpdateSeason2Wave7(s2w7.copy(hmsrMedicalAndHeatAudit = med.copy(trailblazerMentorAdult = it))) },
                    label = { Text("Trailblazer ASM Mentor") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Older High-Adventure / COPE: ${med.olderHighAdventureCount}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SmallActionPill(
                            text = "-1",
                            onClick = { onUpdateSeason2Wave7(s2w7.copy(hmsrMedicalAndHeatAudit = med.copy(olderHighAdventureCount = maxOf(0, med.olderHighAdventureCount - 1)))) }
                        )
                        SmallActionPill(
                            text = "+1",
                            containerColor = Gold400,
                            contentColor = Pine950,
                            onClick = { onUpdateSeason2Wave7(s2w7.copy(hmsrMedicalAndHeatAudit = med.copy(olderHighAdventureCount = med.olderHighAdventureCount + 1))) }
                        )
                    }
                }
                OutlinedTextField(
                    value = med.highAdventureMentorAdult,
                    onValueChange = { onUpdateSeason2Wave7(s2w7.copy(hmsrMedicalAndHeatAudit = med.copy(highAdventureMentorAdult = it))) },
                    label = { Text("Older-Cohort ASM Mentor") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        SmallActionPill(
            text = "Copy HMSR Weeklong Leader Brief",
            icon = Icons.Rounded.ContentCopy,
            onClick = {
                val txt = FieldhouseSeason2Waves6To9Logic.buildTroop377HmsrWeeklongBriefText(state)
                copyFieldClipW69(context, "Troop 377F HMSR Brief", txt)
                onToast("Copied Troop 377F HMSR Weeklong Leader Brief")
            }
        )
    }
}

// ============================================================================
// 6. FRONTIER 44-UNIT COMMISSIONER COVERAGE HEATMAP & MERIT NOMINATION BENTO
// ============================================================================

@Composable
fun DistrictCommissionerCoverageAndAwardsBentoCard(
    state: FieldhouseState,
    onUpdateSeason2Wave8: (Season2Wave8OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val s2w8 = state.season2Wave8Operations
    val cov = remember(s2w8.peerUcAssignedUnitCodes) {
        FieldhouseSeason2Waves6To9Logic.evaluateFrontier44CommissionerCoverage(state)
    }
    var subTab by remember { mutableStateOf("heatmap") }
    val mySixSet = remember { FieldhouseSeason2Waves6To9Logic.MY_SIX_PORTFOLIO_CODES.toSet() }
    val peerSet = remember(s2w8.peerUcAssignedUnitCodes) { s2w8.peerUcAssignedUnitCodes.toSet() }

    val nom = s2w8.districtMeritNomination

    BentoCard {
        Text(
            text = "COMMISSIONER STAFF COVERAGE & DISTRICT RECOGNITION",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "44-Unit Commissioner Coverage Heatmap & District Award of Merit Prep",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Covered: ${cov.coveredTotalCount}/44 (${cov.coveragePct}%) • Chad: 6 • Peer UCs: ${cov.peerAssignedCodes.size} • Open: ${cov.openUnassignedCodes.size}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SmallActionPill(
                text = "44-Unit Heatmap",
                containerColor = if (subTab == "heatmap") Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = if (subTab == "heatmap") Pine950 else MaterialTheme.colorScheme.onSurface,
                onClick = { subTab = "heatmap" }
            )
            SmallActionPill(
                text = "Award of Merit",
                containerColor = if (subTab == "nomination") Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = if (subTab == "nomination") Pine950 else MaterialTheme.colorScheme.onSurface,
                onClick = { subTab = "nomination" }
            )
        }

        if (subTab == "heatmap") {
            Text(
                text = "Gold = Your 6 Units • Green = Peer-UC Assigned (tap to toggle) • Gray = Open Unit",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FieldhouseWave9Logic.FRONTIER_44_UNIT_CODES.chunked(5).forEach { rowCodes ->
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowCodes.forEach { code ->
                        val isMine = mySixSet.contains(code)
                        val isPeer = peerSet.contains(code)
                        SmallActionPill(
                            text = code,
                            containerColor = when {
                                isMine -> Gold400
                                isPeer -> Color(0xFF14532D)
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            contentColor = when {
                                isMine -> Pine950
                                isPeer -> Color(0xFF86EFAC)
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            onClick = {
                                if (!isMine) {
                                    val next = if (isPeer) s2w8.peerUcAssignedUnitCodes - code else s2w8.peerUcAssignedUnitCodes + code
                                    onUpdateSeason2Wave8(s2w8.copy(peerUcAssignedUnitCodes = next))
                                }
                            }
                        )
                    }
                }
            }
            SmallActionPill(
                text = "Copy 44-Unit Coverage Report for Andy Rimby",
                icon = Icons.Rounded.ContentCopy,
                onClick = {
                    val txt = FieldhouseSeason2Waves6To9Logic.buildFrontier44CoverageHeatmapText(state)
                    copyFieldClipW69(context, "Frontier 44-Unit Coverage", txt)
                    onToast("Copied 44-Unit Commissioner Coverage Heatmap")
                }
            )
        } else {
            OutlinedTextField(
                value = nom.nomineeAdultName,
                onValueChange = { onUpdateSeason2Wave8(s2w8.copy(districtMeritNomination = nom.copy(nomineeAdultName = it))) },
                label = { Text("Adult Scouter Nominee (Zero Youth PII)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = nom.nomineeRoleAndUnitCode,
                onValueChange = { onUpdateSeason2Wave8(s2w8.copy(districtMeritNomination = nom.copy(nomineeRoleAndUnitCode = it))) },
                label = { Text("Role & Unit Code") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = nom.noteworthyDistrictServiceNote,
                onValueChange = { onUpdateSeason2Wave8(s2w8.copy(districtMeritNomination = nom.copy(noteworthyDistrictServiceNote = it))) },
                label = { Text("Noteworthy Frontier District Service") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = nom.secondingEndorsementsReady,
                    onCheckedChange = {
                        onUpdateSeason2Wave8(s2w8.copy(districtMeritNomination = nom.copy(secondingEndorsementsReady = it)))
                    }
                )
                Text("Seconding Endorsements Ready", style = MaterialTheme.typography.bodySmall)
            }
            SmallActionPill(
                text = "Copy Award of Merit Draft",
                icon = Icons.Rounded.ContentCopy,
                onClick = {
                    val txt = FieldhouseSeason2Waves6To9Logic.buildDistrictAwardOfMeritWorksheetText(state)
                    copyFieldClipW69(context, "Award of Merit Draft", txt)
                    onToast("Copied District Award of Merit Prep Worksheet")
                }
            )
        }
    }
}

// ============================================================================
// 7. SANITIZED PEER-UC HANDOFF & COMMISSIONER DOCTORATE BENTO CARD
// ============================================================================

@Composable
fun PeerUcHandoffAndDoctorateCalculatorBentoCard(
    state: FieldhouseState,
    onUpdateSeason2Wave8: (Season2Wave8OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val s2w8 = state.season2Wave8Operations
    val degEval = remember(state.contacts, state.commissionerRecognition, s2w8.commissionerDegreePlan) {
        FieldhouseSeason2Waves6To9Logic.evaluateCommissionerDegreeAndExcellence(state)
    }
    val deg = s2w8.commissionerDegreePlan

    BentoCard {
        Text(
            text = "SANITIZED PEER-UC CO-VISIT HANDOFF & DOCTORATE TRACK",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Confidentiality-Safe Peer Briefing & Arrowhead / Excellence / Doctorate Audit",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )

        TonalListTile {
            Text("1. Sanitized Peer-UC Co-Visit / Handoff Brief (Strips Private Notes)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = Gold400)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.forEach { spec ->
                    val active = s2w8.peerHandoffSelectedUnitId == spec.unitId
                    SmallActionPill(
                        text = spec.badgeLabel,
                        containerColor = if (active) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (active) Pine950 else MaterialTheme.colorScheme.onSurface,
                        onClick = { onUpdateSeason2Wave8(s2w8.copy(peerHandoffSelectedUnitId = spec.unitId)) }
                    )
                }
            }
            OutlinedTextField(
                value = s2w8.peerCoVisitCommissionerName,
                onValueChange = { onUpdateSeason2Wave8(s2w8.copy(peerCoVisitCommissionerName = it)) },
                label = { Text("Co-Visiting UC Colleague Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            SmallActionPill(
                text = "Copy Sanitized Co-Visit Brief",
                icon = Icons.Rounded.ContentCopy,
                containerColor = Gold400,
                contentColor = Pine950,
                onClick = {
                    val txt = FieldhouseSeason2Waves6To9Logic.buildSanitizedPeerUcHandoffBriefText(state, s2w8.peerHandoffSelectedUnitId)
                    copyFieldClipW69(context, "Peer-UC Co-Visit Brief", txt)
                    onToast("Copied Sanitized Peer-UC Co-Visit Brief")
                }
            )
        }

        TonalListTile {
            Text(
                "2. Arrowhead (${degEval.arrowheadPct}%) • Excellence (${degEval.excellenceAwardPct}%) • Doctorate (${degEval.doctoratePct}%)",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = deg.serviceStartDate,
                onValueChange = { onUpdateSeason2Wave8(s2w8.copy(commissionerDegreePlan = deg.copy(serviceStartDate = it))) },
                label = { Text("Commissioner Tenure Start Date (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = deg.doctorateProjectOrThesisTopic,
                onValueChange = { onUpdateSeason2Wave8(s2w8.copy(commissionerDegreePlan = deg.copy(doctorateProjectOrThesisTopic = it))) },
                label = { Text("Doctorate Project / Thesis Focus") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = deg.mastersTrackCompleted,
                    onCheckedChange = {
                        onUpdateSeason2Wave8(s2w8.copy(commissionerDegreePlan = deg.copy(mastersTrackCompleted = it)))
                    }
                )
                Text("Bachelors & Masters Coursework Completed", style = MaterialTheme.typography.bodySmall)
            }
            SmallActionPill(
                text = "Copy Milestone Audit",
                icon = Icons.Rounded.ContentCopy,
                onClick = {
                    val txt = FieldhouseSeason2Waves6To9Logic.buildCommissionerDegreeSummaryText(state)
                    copyFieldClipW69(context, "Commissioner Milestone Audit", txt)
                    onToast("Copied Commissioner Recognition & Doctorate Summary")
                }
            )
        }
    }
}

// ============================================================================
// 8. TROOP 377F ADULT ASM / COMMITTEE TRAINING & RECOGNITION BENTO CARD
// ============================================================================

@Composable
fun Troop377AdultTrainingAndRecognitionBentoCard(
    state: FieldhouseState,
    onUpdateSeason2Wave8: (Season2Wave8OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val s2w8 = state.season2Wave8Operations
    val ev = remember(s2w8.troop377AdultRecognitionRoster) {
        FieldhouseSeason2Waves6To9Logic.evaluateTroop377AdultRecognition(state)
    }

    fun updateMember(id: String, transform: (Troop377AdultTrainingRecordKt) -> Troop377AdultTrainingRecordKt) {
        val now = Instant.now().toString()
        onUpdateSeason2Wave8(
            s2w8.copy(
                troop377AdultRecognitionRoster = s2w8.troop377AdultRecognitionRoster.map {
                    if (it.id == id) transform(it).copy(updatedAt = now) else it
                }
            )
        )
    }

    BentoCard {
        Text(
            text = "TROOP 377F ADULT LEADERSHIP BENCH",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "ASM & Committee Training, IOLS & Scouter Training Knot Tracker",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "SAFEguarding: ${ev.safeguardingCurrentCount}/${ev.roster.size} • Full Position + IOLS: ${ev.fullyTrainedOutdoorCount}/${ev.roster.size} • Knot/WB: ${ev.knotEligibleCount}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        ev.roster.forEach { r ->
            TonalListTile {
                Text("${r.adultName} (${r.roleLabel})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SmallActionPill(
                        text = if (r.safeguardingCurrent) "✓ SAFEguarding" else "SAFEguarding",
                        containerColor = if (r.safeguardingCurrent) Color(0xFF14532D) else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (r.safeguardingCurrent) Color(0xFF86EFAC) else MaterialTheme.colorScheme.onSurface,
                        onClick = { updateMember(r.id) { it.copy(safeguardingCurrent = !it.safeguardingCurrent) } }
                    )
                    SmallActionPill(
                        text = if (r.positionSpecificTrained) "✓ Position" else "Position",
                        containerColor = if (r.positionSpecificTrained) Color(0xFF14532D) else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (r.positionSpecificTrained) Color(0xFF86EFAC) else MaterialTheme.colorScheme.onSurface,
                        onClick = { updateMember(r.id) { it.copy(positionSpecificTrained = !it.positionSpecificTrained) } }
                    )
                    SmallActionPill(
                        text = if (r.iolsOutdoorTrained) "✓ IOLS" else "IOLS",
                        containerColor = if (r.iolsOutdoorTrained) Color(0xFF14532D) else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (r.iolsOutdoorTrained) Color(0xFF86EFAC) else MaterialTheme.colorScheme.onSurface,
                        onClick = { updateMember(r.id) { it.copy(iolsOutdoorTrained = !it.iolsOutdoorTrained) } }
                    )
                    SmallActionPill(
                        text = if (r.woodBadgeOrKnotEligible) "★ Knot/WB" else "Knot/WB",
                        containerColor = if (r.woodBadgeOrKnotEligible) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (r.woodBadgeOrKnotEligible) Pine950 else MaterialTheme.colorScheme.onSurface,
                        onClick = { updateMember(r.id) { it.copy(woodBadgeOrKnotEligible = !it.woodBadgeOrKnotEligible) } }
                    )
                }
            }
        }

        SmallActionPill(
            text = "Copy Troop 377F Adult Training Roster",
            icon = Icons.Rounded.ContentCopy,
            onClick = {
                val txt = FieldhouseSeason2Waves6To9Logic.buildTroop377AdultRecognitionBriefText(state)
                copyFieldClipW69(context, "Troop 377F Adult Training", txt)
                onToast("Copied Troop 377F Adult Training & Recognition Roster")
            }
        )
    }
}

// ============================================================================
// 9. OFFLINE QR MULTI-FRAME RELAY, SELF-HEALER, FIREWALL AUDITOR & ROLE EXPORT
// ============================================================================

@Composable
fun OfflineResilienceAndFirewallSuiteBentoCard(
    state: FieldhouseState,
    undoDepthCount: Int = 0,
    onUndoSteps: ((Int) -> Unit)? = null,
    onApplyHealedState: (FieldhouseState, Int) -> Unit,
    onUpdateSeason2Wave9: (Season2Wave9OperationsStateKt) -> Unit,
    onOpenQrSheet: ((AndroidQrSheetPayload) -> Unit)? = null,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val s2w9 = state.season2Wave9Operations
    var subTab by remember { mutableStateOf("qr-relay") }
    var frameIndex by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    var reassembleInput by remember { mutableStateOf("") }

    val relayBundle = remember(state.roundtable, state.districtOpsV410, state.stationJudge, state.units, s2w9.qrRelayPacketMode) {
        FieldhouseSeason2Waves6To9Logic.buildMultiFrameOfflineQrRelay(state, s2w9.qrRelayPacketMode)
    }
    val health = remember(state.updatedAt, state.units.size) {
        FieldhouseSeason2Waves6To9Logic.evaluateStorageHealthAndIntegrity(state)
    }
    val firewall = remember(state.updatedAt) {
        FieldhouseSeason2Waves6To9Logic.runConfidentialityFirewallLiveAudit(state)
    }
    val reassembled = remember(reassembleInput) {
        FieldhouseSeason2Waves6To9Logic.reassembleMultiFrameOfflineQrRelay(reassembleInput)
    }

    LaunchedEffect(s2w9.qrRelayPacketMode, relayBundle.frames.size) {
        frameIndex = 0
    }
    LaunchedEffect(playing, relayBundle.frames.size) {
        if (!playing || relayBundle.frames.size <= 1) return@LaunchedEffect
        while (playing) {
            delay(950L)
            frameIndex = (frameIndex + 1) % relayBundle.frames.size
        }
    }

    val currentFrame = relayBundle.frames.getOrElse(frameIndex) { relayBundle.frames.firstOrNull().orEmpty() }

    BentoCard {
        Text(
            text = "ZERO-SIGNAL OFFLINE RELAY, SELF-HEALER & CONFIDENTIALITY FIREWALL",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Multi-Frame QR Stream, Integrity Audit, Last-5 Rollback & Selective Role Backup",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Storage: ${health.serializedBytes / 1024} KB (${health.firestoreHeadroomPct}% headroom) • Firewall: ${if (firewall.passed) "PASS (0 leaks across ${firewall.surfacesCheckedCount} exports)" else "ALERT"}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "qr-relay" to "Animated QR Relay (${relayBundle.frames.size}f)",
                "health" to "Self-Healer & Firewall",
                "export" to "Last-5 Undo & Role Backup"
            ).forEach { (id, lbl) ->
                val active = subTab == id
                SmallActionPill(
                    text = lbl,
                    containerColor = if (active) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (active) Pine950 else MaterialTheme.colorScheme.onSurface,
                    onClick = { subTab = id }
                )
            }
        }

        when (subTab) {
            "qr-relay" -> {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "rt-rollcall" to "Oley RT Roll-Call",
                        "klondike-scores" to "Klondike Scores",
                        "six-unit-matrix" to "Sanitized 6-Unit Matrix"
                    ).forEach { (m, lbl) ->
                        val active = s2w9.qrRelayPacketMode == m
                        SmallActionPill(
                            text = lbl,
                            containerColor = if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = if (active) Gold400 else MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = { onUpdateSeason2Wave9(s2w9.copy(qrRelayPacketMode = m)) }
                        )
                    }
                }

                TonalListTile {
                    Text(
                        text = "Frame ${frameIndex + 1}/${relayBundle.frames.size} • Hash ${relayBundle.checksum}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Gold400,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = currentFrame,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SmallActionPill(
                            text = "Prev",
                            onClick = {
                                frameIndex = (frameIndex - 1 + relayBundle.frames.size) % relayBundle.frames.size
                            }
                        )
                        SmallActionPill(
                            text = if (playing) "Pause" else "Cycle",
                            containerColor = Gold400,
                            contentColor = Pine950,
                            onClick = { playing = !playing }
                        )
                        SmallActionPill(
                            text = "Next",
                            onClick = {
                                frameIndex = (frameIndex + 1) % relayBundle.frames.size
                            }
                        )
                        if (onOpenQrSheet != null) {
                            SmallActionPill(
                                text = "Show QR",
                                icon = Icons.Rounded.QrCode2,
                                onClick = {
                                    onOpenQrSheet(
                                        AndroidQrSheetPayload(
                                            isReport = false,
                                            title = "Offline QR Frame ${frameIndex + 1}/${relayBundle.frames.size}",
                                            subtitle = "Packet ${s2w9.qrRelayPacketMode} • Hash ${relayBundle.checksum}",
                                            qrText = currentFrame,
                                            fullText = relayBundle.frames.joinToString("\n")
                                        )
                                    )
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = reassembleInput,
                    onValueChange = { reassembleInput = it },
                    label = { Text("Paste Scanned FFH2| Frames to Reassemble") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (reassembleInput.isNotBlank()) {
                    Text(
                        text = if (reassembled.complete) {
                            "✓ Verified ${reassembled.receivedFrames}/${reassembled.totalFrames} frames (${reassembled.payloadJson.length} chars reconstructed)"
                        } else reassembled.errorNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (reassembled.complete) EmeraldOkW69 else Gold400,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            "health" -> {
                TonalListTile {
                    Text(
                        text = if (health.isHealthy) "Storage & Schema Integrity: HEALTHY ✓" else "Storage Issues: ${health.anomalyNotes.size}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = if (health.isHealthy) EmeraldOkW69 else Gold400
                    )
                    health.anomalyNotes.forEach { n ->
                        Text("• $n", style = MaterialTheme.typography.labelSmall, color = RoseAlertW69)
                    }
                    SmallActionPill(
                        text = "Run Automatic Self-Healer",
                        containerColor = Gold400,
                        contentColor = Pine950,
                        onClick = {
                            val (healed, repairs) = FieldhouseSeason2Waves6To9Logic.runAutomaticWorkspaceSelfHealer(state)
                            onApplyHealedState(healed, repairs)
                        }
                    )
                }
                TonalListTile {
                    Text(
                        text = if (firewall.passed) "Confidentiality Firewall: 0 LEAKS ✓ (${firewall.surfacesCheckedCount} surfaces)" else "Confidentiality Alert!",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = if (firewall.passed) EmeraldOkW69 else RoseAlertW69
                    )
                    SmallActionPill(
                        text = "Verify Firewall Now",
                        onClick = {
                            onUpdateSeason2Wave9(s2w9.copy(lastFirewallAuditIso = Instant.now().toString()))
                            onToast(
                                if (firewall.passed) "Firewall Audit PASSED: 0 confidential leaks across ${firewall.surfacesCheckedCount} exports"
                                else "Firewall Alert: ${firewall.leaksDetected.joinToString()}"
                            )
                        }
                    )
                }
            }
            else -> {
                TonalListTile {
                    Text(
                        text = "Last-5-Edits Rollback Buffer ($undoDepthCount step(s) buffered)",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (onUndoSteps != null && undoDepthCount > 0) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(1, 2, 3, 5).filter { it <= undoDepthCount }.forEach { st ->
                                SmallActionPill(
                                    text = "Undo ${st}x",
                                    containerColor = Gold400,
                                    contentColor = Pine950,
                                    onClick = { onUndoSteps(st) }
                                )
                            }
                        }
                    }
                }
                TonalListTile {
                    Text("Selective Role Archival JSON Slice", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "units" to "6 Units Only",
                            "roundtable" to "Frontier RT Only",
                            "troop377" to "Troop 377F Only"
                        ).forEach { (sc, lbl) ->
                            val active = s2w9.selectedRoleExportScope == sc
                            SmallActionPill(
                                text = lbl,
                                containerColor = if (active) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = if (active) Pine950 else MaterialTheme.colorScheme.onSurface,
                                onClick = { onUpdateSeason2Wave9(s2w9.copy(selectedRoleExportScope = sc)) }
                            )
                        }
                    }
                    SmallActionPill(
                        text = "Copy Sanitized Role JSON Slice",
                        icon = Icons.Rounded.ContentCopy,
                        onClick = {
                            val json = FieldhouseSeason2Waves6To9Logic.buildSelectiveRoleExportJson(
                                state,
                                s2w9.selectedRoleExportScope,
                                includeConfidentialNotes = false
                            )
                            copyFieldClipW69(context, "Fieldhouse Role Backup", json)
                            onToast("Copied sanitized ${s2w9.selectedRoleExportScope} JSON slice")
                        }
                    )
                }
            }
        }
    }
}

// ============================================================================
// 10. 2027 CHARTER, RESIDENT CAMP PART C, ADULT 91U & DIGITAL REFEREE BENTO
// ============================================================================

@Composable
fun CharterCampAdultDigital2027RefereeBentoCard(
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedDomain by remember { mutableStateOf("All") }
    val domains = listOf(
        "All",
        "Charter & Facility",
        "Resident Camp & Part C",
        "Adult Reg & 91U",
        "Digital Two-Deep"
    )
    val visible = remember(selectedDomain) {
        FieldhouseSeason2Waves6To9Logic.GOVERNANCE_CAMP_ADULT_DIGITAL_2027_RULINGS.filter {
            selectedDomain == "All" || it.domainBadge == selectedDomain
        }
    }

    BentoCard {
        Text(
            text = "2027 CHARTER, RESIDENT CAMP, ADULT 91U & DIGITAL PRIVACY REFEREE",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "COI Contracts, >72-Hr Part C Medicals, Multiple Registration & No 1-on-1 Texting",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            domains.forEach { d ->
                val active = selectedDomain == d
                SmallActionPill(
                    text = d,
                    containerColor = if (active) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (active) Pine950 else MaterialTheme.colorScheme.onSurface,
                    onClick = { selectedDomain = d }
                )
            }
        }

        visible.forEach { rule ->
            TonalListTile {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${rule.domainBadge} • ${rule.verdictBadge}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Gold400,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f)
                    )
                    SmallActionPill(
                        text = "Cite",
                        icon = Icons.Rounded.ContentCopy,
                        onClick = {
                            val txt = FieldhouseSeason2Waves6To9Logic.formatPolicy2027Waves6To9ShareText(rule)
                            copyFieldClipW69(context, rule.topicTitle, txt)
                            onToast("Copied 2027 ruling: ${rule.topicTitle}")
                        }
                    )
                }
                Text(rule.topicTitle, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                Text(rule.ruleSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                rule.fieldChecklist.forEach { b ->
                    Text("• $b", style = MaterialTheme.typography.labelSmall)
                }
                Text("Ref: ${rule.citation}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = EmeraldOkW69)
            }
        }
    }
}
