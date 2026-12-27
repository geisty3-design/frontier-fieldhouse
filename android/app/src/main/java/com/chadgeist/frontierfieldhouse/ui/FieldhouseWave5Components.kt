package com.chadgeist.frontierfieldhouse.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.core.content.FileProvider
import com.chadgeist.frontierfieldhouse.model.*
import com.chadgeist.frontierfieldhouse.ui.components.BentoCard
import com.chadgeist.frontierfieldhouse.ui.components.SmallActionPill
import com.chadgeist.frontierfieldhouse.ui.components.TonalListTile
import com.chadgeist.frontierfieldhouse.ui.theme.Gold400
import com.chadgeist.frontierfieldhouse.ui.theme.Pine950
import com.chadgeist.frontierfieldhouse.util.FieldhouseWave5Logic
import java.io.File
import java.time.Instant
import java.util.Locale

private val SageSuccess = Color(0xFF34D399)

private fun copyFieldhouseText(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun sharePacketHtml(
    context: Context,
    filename: String,
    title: String,
    plainSummary: String,
    html: String,
    onToast: (String) -> Unit
) {
    runCatching {
        val dir = File(context.cacheDir, "shared_html").apply { mkdirs() }
        val file = File(dir, filename)
        file.writeText(html, Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/html"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, plainSummary)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }.onFailure {
        copyFieldhouseText(context, title, plainSummary)
        onToast("Copied Oley Roundtable Take-Home Packet to clipboard")
    }
}

// ============================================================================
// 1. KEY-3 LEADERSHIP SUCCESSION & SPRING BALOO / IOLS TRAINING PLANNER
// ============================================================================

@Composable
fun Key3SuccessionAndTrainingBentoCard(
    state: FieldhouseState,
    scopedUnitId: String? = null,
    onUpdateWave5: (Wave5OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val summary = remember(state.units, state.wave5Operations) {
        FieldhouseWave5Logic.evaluatePortfolioKey3Succession(state)
    }
    val w5 = state.wave5Operations
    val visibleRows = remember(summary.rows, scopedUnitId) {
        if (scopedUnitId != null) summary.rows.filter { it.unitId == scopedUnitId } else summary.rows
    }

    fun patchPlan(unitId: String, transform: (Wave5UnitSuccessionAndBudgetPlanKt) -> Wave5UnitSuccessionAndBudgetPlanKt) {
        val existing = w5.unitPlansByUnit[unitId] ?: Wave5UnitSuccessionAndBudgetPlanKt(unitId = unitId)
        onUpdateWave5(
            w5.copy(
                unitPlansByUnit = w5.unitPlansByUnit + (unitId to transform(existing))
            )
        )
    }

    BentoCard {
        Text(
            text = "UNIT LEADERSHIP CONTINUITY & OUTDOOR TRAINING",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Key-3 Succession & Spring BALOO / IOLS Planner",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${summary.compactBadge} • ${summary.totalSpringOutdoorCourseCandidates} Spring Trainees (confidential notes never exported)",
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
                        text = "${row.badgeLabel} • Key-3 ${row.filledKey3Count}/3",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (row.filledKey3Count == 3) SageSuccess else Gold400
                    )
                    Text(
                        text = "Trained: ${row.officialTrainingPctLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = "${if (row.program == "Pack") "CM" else "SM"} ${if (row.hasTopUnitLeader) "✓" else "Open"} · CC ${if (row.hasCommitteeChair) "✓" else "Open"} · COR ${if (row.hasCor) "✓" else "Open"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FieldhouseWave5Logic.SUCCESSION_OPTIONS.forEach { opt ->
                        FilterChip(
                            selected = row.plan.successionStatus == opt,
                            onClick = { patchPlan(row.unitId) { it.copy(successionStatus = opt) } },
                            label = { Text(opt, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Spring ${row.outdoorTrainingCourse} Candidates: ${row.plan.iolsOrBalooTargetCount}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SmallActionPill(
                            text = "-1",
                            icon = Icons.Rounded.Remove,
                            onClick = {
                                patchPlan(row.unitId) {
                                    it.copy(iolsOrBalooTargetCount = maxOf(0, it.iolsOrBalooTargetCount - 1))
                                }
                            }
                        )
                        SmallActionPill(
                            text = "+1",
                            icon = Icons.Rounded.Add,
                            onClick = {
                                patchPlan(row.unitId) {
                                    it.copy(iolsOrBalooTargetCount = it.iolsOrBalooTargetCount + 1)
                                }
                            }
                        )
                    }
                }

                OutlinedTextField(
                    value = row.plan.apprenticeRoleNote,
                    onValueChange = { next -> patchPlan(row.unitId) { it.copy(apprenticeRoleNote = next) } },
                    label = { Text("Adult Apprentice / Succession Focus") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        SmallActionPill(
            text = "Copy Key-3 & Training Coaching Brief",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val brief = FieldhouseWave5Logic.buildKey3SuccessionCoachingBrief(state, scopedUnitId)
                copyFieldhouseText(context, "Key-3 Training Brief", brief)
                onToast("Copied Key-3 succession & training coaching brief")
            }
        )
    }
}

// ============================================================================
// 2. ANNUAL UNIT BUDGET, DUES & FEB 2028 COMMON RENEWAL CYCLE READINESS
// ============================================================================

@Composable
fun UnitBudgetAndFeb2028RenewalBentoCard(
    state: FieldhouseState,
    onUpdateWave5: (Wave5OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val summary = remember(state.units, state.wave5Operations) {
        FieldhouseWave5Logic.evaluatePortfolioBudgetAndRenewalReadiness(state)
    }
    val w5 = state.wave5Operations

    fun patchPlan(unitId: String, transform: (Wave5UnitSuccessionAndBudgetPlanKt) -> Wave5UnitSuccessionAndBudgetPlanKt) {
        val existing = w5.unitPlansByUnit[unitId] ?: Wave5UnitSuccessionAndBudgetPlanKt(unitId = unitId)
        onUpdateWave5(
            w5.copy(
                unitPlansByUnit = w5.unitPlansByUnit + (unitId to transform(existing))
            )
        )
    }

    BentoCard {
        Text(
            text = "UNIT FISCAL HEALTH & COMMON CYCLE TRANSITION",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Annual Program Budget & Feb 2028 Common Renewal",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${summary.budgetsAdoptedCount}/6 Annual Budgets Adopted • ${summary.feb2028ReadyCount}/6 Feb 2028 Cycle Ready",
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
                        text = "Retention: ${row.retentionMetricLabel}",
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
                    FieldhouseWave5Logic.BILLING_MODE_OPTIONS.forEach { mode ->
                        FilterChip(
                            selected = row.plan.renewalBillingMode == mode,
                            onClick = { patchPlan(row.unitId) { it.copy(renewalBillingMode = mode) } },
                            label = { Text(mode, style = MaterialTheme.typography.labelSmall) }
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
                        selected = row.plan.annualBudgetAdopted,
                        onClick = {
                            patchPlan(row.unitId) { it.copy(annualBudgetAdopted = !it.annualBudgetAdopted) }
                        },
                        label = {
                            Text(
                                if (row.plan.annualBudgetAdopted) "✓ Budget Adopted" else "Budget Draft",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                    FilterChip(
                        selected = row.plan.feb2028CommonCycleReady,
                        onClick = {
                            patchPlan(row.unitId) { it.copy(feb2028CommonCycleReady = !it.feb2028CommonCycleReady) }
                        },
                        label = {
                            Text(
                                if (row.plan.feb2028CommonCycleReady) "✓ Feb 2028 Aligned" else "Feb 2028 Planning",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                }

                OutlinedTextField(
                    value = row.plan.annualDuesNote,
                    onValueChange = { next -> patchPlan(row.unitId) { it.copy(annualDuesNote = next) } },
                    label = { Text("Program Dues / Fundraiser Offset Note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        SmallActionPill(
            text = "Copy Committee Coaching Sheet",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val sheet = FieldhouseWave5Logic.buildFeb2028BudgetCoachingSheetText(state)
                copyFieldhouseText(context, "Feb 2028 Budget Sheet", sheet)
                onToast("Copied Feb 2028 common renewal & budget coaching sheet")
            }
        )
    }
}

// ============================================================================
// 3. OLEY ROUNDTABLE TAKE-HOME PACKET & BREAKOUT HANDOUT BUILDER
// ============================================================================

@Composable
fun RoundtableTakeHomePacketBentoCard(
    state: FieldhouseState,
    onUpdateWave5: (Wave5OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val w5 = state.wave5Operations

    BentoCard {
        Text(
            text = "CHRIST LUTHERAN CHURCH, OLEY • 2ND WEDNESDAY HANDOUT",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Oley Roundtable Leader Take-Home Packet",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Combines breakout takeaways, announcements, Frontier District events, and 2027 GTSS reminders (private commissioner staff notes are excluded).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = w5.rtDistrictAnnouncementsNote,
            onValueChange = { next -> onUpdateWave5(w5.copy(rtDistrictAnnouncementsNote = next)) },
            label = { Text("District Announcements (Andy Rimby & Abby Wertman)") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = w5.rtHandoutResourceLinksNote,
            onValueChange = { next -> onUpdateWave5(w5.copy(rtHandoutResourceLinksNote = next)) },
            label = { Text("Breakout Resource Links & Reference Notes") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SmallActionPill(
                text = "Copy Packet Text",
                icon = Icons.Rounded.ContentCopy,
                onClick = {
                    val text = FieldhouseWave5Logic.buildRoundtableTakeHomePacketText(state)
                    copyFieldhouseText(context, "Roundtable Take-Home Packet", text)
                    onToast("Copied Oley Roundtable Take-Home Packet")
                }
            )
            SmallActionPill(
                text = "Share Printable Handout (.HTML)",
                icon = Icons.Rounded.Share,
                containerColor = Gold400,
            contentColor = Pine950,
                onClick = {
                    val plain = FieldhouseWave5Logic.buildRoundtableTakeHomePacketText(state)
                    val html = FieldhouseWave5Logic.buildRoundtableTakeHomePacketHtml(state)
                    sharePacketHtml(
                        context = context,
                        filename = "frontier-rt-take-home-packet.html",
                        title = "Frontier District Roundtable Take-Home Packet",
                        plainSummary = plain,
                        html = html,
                        onToast = onToast
                    )
                }
            )
        }
    }
}

// ============================================================================
// 4. DISTRICT EVENT ADULT STAFF & SAFETY COVERAGE ROSTER
// ============================================================================

@Composable
fun DistrictEventStaffSafetyBentoCard(
    state: FieldhouseState,
    onUpdateWave5: (Wave5OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val w5 = state.wave5Operations
    val safety = remember(w5.districtEventStaffRoster) {
        FieldhouseWave5Logic.evaluateDistrictEventStaffSafety(state)
    }

    val defaultEventTitle = remember(state.districtActivities, state.frontierOnlyFilter) {
        state.districtActivities
            .firstOrNull { !state.frontierOnlyFilter || it.isFrontier }
            ?.title
            ?.ifBlank { null }
            ?: "Frontier District Event"
    }

    var adultName by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf("Station Mayor") }
    var eventTitleInput by remember { mutableStateOf("") }

    BentoCard {
        Text(
            text = "DISTRICT ACTIVITIES SAFETY & COMMAND ROSTER",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "District Event Adult Staff & Safety Coverage",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${safety.compactSafetyBadge} • Chair ${if (safety.hasEventChair) "✓" else "Needed"} · Medic ${if (safety.hasHealthOfficer) "✓" else "Needed"} · STCA 5-Yr ${if (safety.hasShortTermCampAdmin5Yr) "✓" else "Overnight"}",
            style = MaterialTheme.typography.bodySmall,
            color = if (safety.allSafetyGatesMet) SageSuccess else MaterialTheme.colorScheme.onSurfaceVariant
        )

        TonalListTile {
            OutlinedTextField(
                value = adultName,
                onValueChange = { adultName = it },
                label = { Text("Adult Volunteer Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FieldhouseWave5Logic.DISTRICT_EVENT_DUTY_ROLES.forEach { role ->
                    FilterChip(
                        selected = selectedRole == role,
                        onClick = { selectedRole = role },
                        label = { Text(role, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
            OutlinedTextField(
                value = eventTitleInput,
                onValueChange = { eventTitleInput = it },
                label = { Text("Event ($defaultEventTitle)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            SmallActionPill(
                text = "Assign Adult Staff",
                icon = Icons.Rounded.PersonAdd,
                containerColor = Gold400,
            contentColor = Pine950,
                onClick = {
                    val clean = adultName.trim()
                    if (clean.isNotEmpty()) {
                        val added = DistrictEventStaffAssignmentKt(
                            id = "dstaff-${System.currentTimeMillis()}",
                            adultName = clean,
                            dutyRole = selectedRole,
                            eventTitle = eventTitleInput.trim().ifBlank { defaultEventTitle },
                            yptVerified = true,
                            cert5YrVerified = selectedRole == "Short-Term Camp Admin",
                            updatedAt = Instant.now().toString()
                        )
                        onUpdateWave5(
                            w5.copy(districtEventStaffRoster = w5.districtEventStaffRoster + added)
                        )
                        adultName = ""
                        onToast("Assigned $clean ($selectedRole)")
                    }
                }
            )
        }

        w5.districtEventStaffRoster.forEach { staff ->
            TonalListTile {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${staff.adultName} • ${staff.dutyRole}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = staff.eventTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = {
                            onUpdateWave5(
                                w5.copy(
                                    districtEventStaffRoster = w5.districtEventStaffRoster.filterNot { it.id == staff.id }
                                )
                            )
                        }
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove staff")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = staff.yptVerified,
                        onClick = {
                            val now = Instant.now().toString()
                            onUpdateWave5(
                                w5.copy(
                                    districtEventStaffRoster = w5.districtEventStaffRoster.map {
                                        if (it.id == staff.id) it.copy(yptVerified = !it.yptVerified, updatedAt = now) else it
                                    }
                                )
                            )
                        },
                        label = { Text(if (staff.yptVerified) "YPT ✓" else "Verify YPT", style = MaterialTheme.typography.labelSmall) }
                    )
                    FilterChip(
                        selected = staff.cert5YrVerified,
                        onClick = {
                            val now = Instant.now().toString()
                            onUpdateWave5(
                                w5.copy(
                                    districtEventStaffRoster = w5.districtEventStaffRoster.map {
                                        if (it.id == staff.id) it.copy(cert5YrVerified = !it.cert5YrVerified, updatedAt = now) else it
                                    }
                                )
                            )
                        },
                        label = { Text(if (staff.cert5YrVerified) "5-Yr / Med Cert ✓" else "5-Yr / Med Cert", style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        SmallActionPill(
            text = "Copy Adult Duty Roster",
            icon = Icons.Rounded.ContentCopy,
            onClick = {
                val rosterText = FieldhouseWave5Logic.formatDistrictEventStaffRosterText(state)
                copyFieldhouseText(context, "District Event Duty Roster", rosterText)
                onToast("Copied District Event Adult Staff & Safety Roster")
            }
        )
    }
}

// ============================================================================
// 5. TROOP 377F FUNDRAISER FINANCIAL SETTLEMENT & TREASURER NET PROCEEDS
// ============================================================================

@Composable
fun Troop377FundraiserSettlementBentoCard(
    state: FieldhouseState,
    onUpdateWave5: (Wave5OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val w5 = state.wave5Operations
    val fs = w5.fundraiserSettlement
    val ev = remember(state.fundraiserCalculator, fs) {
        FieldhouseWave5Logic.evaluateTroop377FundraiserSettlement(state)
    }

    fun fmt(v: Double): String = if (v == 0.0) "" else String.format(Locale.US, "%.2f", v)

    var glazedSellText by remember(fs.glazedSellPrice) { mutableStateOf(fmt(fs.glazedSellPrice)) }
    var glazedCostText by remember(fs.glazedWholesaleCost) { mutableStateOf(fmt(fs.glazedWholesaleCost)) }
    var assortedSellText by remember(fs.assortedSellPrice) { mutableStateOf(fmt(fs.assortedSellPrice)) }
    var assortedCostText by remember(fs.assortedWholesaleCost) { mutableStateOf(fmt(fs.assortedWholesaleCost)) }
    var coffeeSellText by remember(fs.coffeeSellPrice) { mutableStateOf(fmt(fs.coffeeSellPrice)) }
    var coffeeCostText by remember(fs.coffeeWholesaleCost) { mutableStateOf(fmt(fs.coffeeWholesaleCost)) }
    var expenseText by remember(fs.supplyAndDeliveryExpense) { mutableStateOf(fmt(fs.supplyAndDeliveryExpense)) }

    fun patchFs(transform: (FundraiserFinancialSettlementKt) -> FundraiserFinancialSettlementKt) {
        onUpdateWave5(w5.copy(fundraiserSettlement = transform(fs)))
    }

    BentoCard {
        Text(
            text = "TROOP 377F COMMITTEE TREASURER CLOSEOUT",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Fundraiser Financial Settlement & Net Proceeds",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${ev.compactProceedsBadge} • Orders: ${ev.glazedDozens} Glazed doz · ${ev.assortedDozens} Assorted doz · ${ev.coffeeBags} Coffee bags",
            style = MaterialTheme.typography.bodySmall,
            color = if (ev.isSettledComplete) SageSuccess else MaterialTheme.colorScheme.onSurfaceVariant
        )

        TonalListTile {
            Text(
                text = "Original Glazed (${ev.glazedDozens} doz) — Sell $ / Wholesale Cost $",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = glazedSellText,
                    onValueChange = {
                        glazedSellText = it
                        patchFs { cur -> cur.copy(glazedSellPrice = maxOf(0.0, it.toDoubleOrNull() ?: 0.0)) }
                    },
                    label = { Text("Sell $") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = glazedCostText,
                    onValueChange = {
                        glazedCostText = it
                        patchFs { cur -> cur.copy(glazedWholesaleCost = maxOf(0.0, it.toDoubleOrNull() ?: 0.0)) }
                    },
                    label = { Text("Cost $") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = "Specialty Assorted (${ev.assortedDozens} doz) — Sell $ / Wholesale Cost $",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = assortedSellText,
                    onValueChange = {
                        assortedSellText = it
                        patchFs { cur -> cur.copy(assortedSellPrice = maxOf(0.0, it.toDoubleOrNull() ?: 0.0)) }
                    },
                    label = { Text("Sell $") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = assortedCostText,
                    onValueChange = {
                        assortedCostText = it
                        patchFs { cur -> cur.copy(assortedWholesaleCost = maxOf(0.0, it.toDoubleOrNull() ?: 0.0)) }
                    },
                    label = { Text("Cost $") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = "Giving Bean Coffee (${ev.coffeeBags} bags) — Sell $ / Wholesale Cost $",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = coffeeSellText,
                    onValueChange = {
                        coffeeSellText = it
                        patchFs { cur -> cur.copy(coffeeSellPrice = maxOf(0.0, it.toDoubleOrNull() ?: 0.0)) }
                    },
                    label = { Text("Sell $") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = coffeeCostText,
                    onValueChange = {
                        coffeeCostText = it
                        patchFs { cur -> cur.copy(coffeeWholesaleCost = maxOf(0.0, it.toDoubleOrNull() ?: 0.0)) }
                    },
                    label = { Text("Cost $") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = expenseText,
                onValueChange = {
                    expenseText = it
                    patchFs { cur -> cur.copy(supplyAndDeliveryExpense = maxOf(0.0, it.toDoubleOrNull() ?: 0.0)) }
                },
                label = { Text("Delivery & Sorting Supplies Expense ($)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        TonalListTile {
            Text(
                text = String.format(
                    Locale.US,
                    "Gross: $%.2f • Invoice: $%.2f • Net Proceeds: $%.2f (%d%%)",
                    ev.grossRevenue,
                    ev.wholesaleInvoiceTotal,
                    ev.netTroopProceeds,
                    ev.marginPct
                ),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = SageSuccess
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = fs.vendorInvoicePaid,
                    onClick = { patchFs { it.copy(vendorInvoicePaid = !it.vendorInvoicePaid) } },
                    label = { Text(if (fs.vendorInvoicePaid) "✓ Vendor Invoice Paid" else "Mark Invoice Paid") }
                )
                FilterChip(
                    selected = fs.treasurerDepositVerified,
                    onClick = { patchFs { it.copy(treasurerDepositVerified = !it.treasurerDepositVerified) } },
                    label = { Text(if (fs.treasurerDepositVerified) "✓ Deposit Verified" else "Verify Treasurer Deposit") }
                )
            }
            OutlinedTextField(
                value = fs.settlementNote,
                onValueChange = { next -> patchFs { it.copy(settlementNote = next) } },
                label = { Text("Check # / Deposit Memo / Treasurer Note") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        SmallActionPill(
            text = "Copy Treasurer Settlement Summary",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val summary = FieldhouseWave5Logic.buildTroop377TreasurerSettlementText(state)
                copyFieldhouseText(context, "Troop 377F Settlement", summary)
                onToast("Copied Troop 377F Treasurer Settlement Summary")
            }
        )
    }
}

// ============================================================================
// 6. TROOP 377F POST-OUTING GEAR RETURN, TENT DRYING & REPAIR TRIAGE
// ============================================================================

@Composable
fun Troop377PostOutingGearTriageBentoCard(
    state: FieldhouseState,
    onUpdateWave5: (Wave5OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val w5 = state.wave5Operations
    val gt = w5.postOutingGearTriage
    val audit = remember(state.quartermasterDuty, gt) {
        FieldhouseWave5Logic.evaluateTroop377PostOutingGearAudit(state)
    }

    fun patchGt(transform: (PostOutingGearTriageKt) -> PostOutingGearTriageKt) {
        onUpdateWave5(w5.copy(postOutingGearTriage = transform(gt)))
    }

    BentoCard {
        Text(
            text = "TROOP 377F SUNDAY RETURN & QUARTERMASTER CLOSEOUT",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Post-Outing Gear Return, Tent Drying & Repair Triage",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${audit.compactGearBadge} • Checked-Out Bins: ${audit.checkedOutItemsCount} · Needs Repair: ${audit.needsRepairBinsCount}",
            style = MaterialTheme.typography.bodySmall,
            color = if (audit.allCampReady) SageSuccess else MaterialTheme.colorScheme.onSurfaceVariant
        )

        TonalListTile {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Wet Tents Hang-Drying: ${gt.wetTentsDryingCount}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallActionPill(
                        text = "-1",
                        icon = Icons.Rounded.Remove,
                        onClick = { patchGt { it.copy(wetTentsDryingCount = maxOf(0, it.wetTentsDryingCount - 1)) } }
                    )
                    SmallActionPill(
                        text = "+1",
                        icon = Icons.Rounded.Add,
                        onClick = { patchGt { it.copy(wetTentsDryingCount = it.wetTentsDryingCount + 1) } }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Stove / Lantern Repairs: ${gt.stoveOrLanternRepairCount}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallActionPill(
                        text = "-1",
                        icon = Icons.Rounded.Remove,
                        onClick = {
                            patchGt { it.copy(stoveOrLanternRepairCount = maxOf(0, it.stoveOrLanternRepairCount - 1)) }
                        }
                    )
                    SmallActionPill(
                        text = "+1",
                        icon = Icons.Rounded.Add,
                        onClick = {
                            patchGt { it.copy(stoveOrLanternRepairCount = it.stoveOrLanternRepairCount + 1) }
                        }
                    )
                }
            }

            OutlinedTextField(
                value = gt.assignedQmPatrolNote,
                onValueChange = { next -> patchGt { it.copy(assignedQmPatrolNote = next) } },
                label = { Text("Duty Patrol / Quartermaster Crew (Patrol Name Only)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = gt.consumablesRestockNote,
                onValueChange = { next -> patchGt { it.copy(consumablesRestockNote = next) } },
                label = { Text("Propane, Mantles, Soap & First-Aid Restock List") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            FilterChip(
                selected = gt.allBinsReturnedVerified,
                onClick = { patchGt { it.copy(allBinsReturnedVerified = !it.allBinsReturnedVerified) } },
                label = {
                    Text(
                        if (gt.allBinsReturnedVerified) "✓ All Gear Stored Dry in Trailer" else "Verify Trailer Stored Dry"
                    )
                }
            )
        }

        SmallActionPill(
            text = "Copy Quartermaster Triage Report",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                val report = FieldhouseWave5Logic.buildTroop377PostOutingQmReportText(state)
                copyFieldhouseText(context, "Troop 377F QM Triage", report)
                onToast("Copied Post-Outing Quartermaster & Tent-Drying Report")
            }
        )
    }
}

// ============================================================================
// 7. 2027 CUB SCOUT & SCOUTS BSA OVERNIGHT CAMPING & ACTIVITY MATRIX
// ============================================================================

@Composable
fun Camping2027OvernightMatrixBentoCard(
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedTopicId by remember { mutableStateOf("cub-pack-overnight-baloo") }
    val ruling = remember(selectedTopicId) {
        FieldhouseWave5Logic.getCamping2027MatrixRuling(selectedTopicId)
    }

    BentoCard {
        Text(
            text = "EARLY 2027 GUIDE TO SAFE SCOUTING • PROGRAM COMPARISON",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "2027 Cub Scout, AOL Bridging & Scouts BSA Overnight Matrix",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FieldhouseWave5Logic.CAMPING_2027_MATRIX_RULINGS.forEach { item ->
                FilterChip(
                    selected = selectedTopicId == item.id,
                    onClick = { selectedTopicId = item.id },
                    label = { Text(item.shortTitle, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        TonalListTile {
            Text(
                text = "${ruling.programScope} • ${ruling.verdictBadge}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = SageSuccess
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
            text = "Copy 2027 Leader Guidance",
            icon = Icons.Rounded.ContentCopy,
            containerColor = Gold400,
            contentColor = Pine950,
            onClick = {
                copyFieldhouseText(context, ruling.shortTitle, ruling.leaderShareText)
                onToast("Copied 2027 GTSS ruling: ${ruling.shortTitle}")
            }
        )
    }
}
