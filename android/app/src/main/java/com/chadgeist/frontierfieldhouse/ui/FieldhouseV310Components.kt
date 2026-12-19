package com.chadgeist.frontierfieldhouse.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chadgeist.frontierfieldhouse.data.FieldhouseSeedAndCodec
import com.chadgeist.frontierfieldhouse.model.*
import com.chadgeist.frontierfieldhouse.ui.components.*
import com.chadgeist.frontierfieldhouse.ui.theme.Gold400
import com.chadgeist.frontierfieldhouse.ui.theme.Pine950
import com.chadgeist.frontierfieldhouse.util.FieldhouseV310Logic
import com.chadgeist.frontierfieldhouse.util.WizardInputsKt
import kotlin.math.abs

private fun v310Copy(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun v310Share(context: Context, subject: String, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(send, subject))
}

// ============================================================================
// 1. 90-DAY UNIT HEALTH TREND SPARKLINE & MOMENTUM DELTA BADGE
// ============================================================================
@Composable
fun UnitHealthSparklineCanvas(
    unit: FrontierUnit,
    modifier: Modifier = Modifier
) {
    val history = remember(unit.id, unit.health, unit.healthHistory) {
        FieldhouseV310Logic.getEffectiveHealthHistory(unit)
    }
    val delta = remember(unit.id, unit.health, unit.healthHistory) {
        FieldhouseV310Logic.computeHealthTrendDelta(unit)
    }
    val lineColor = when {
        delta > 0.05 -> Color(0xFF34D399)
        delta < -0.05 -> Color(0xFFFB7185)
        else -> Gold400
    }
    val badgeLabel = when {
        delta > 0.05 -> "▲ +${"%.1f".format(delta)}"
        delta < -0.05 -> "▼ ${"%.1f".format(delta)}"
        else -> "● 0.0"
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Canvas(modifier = Modifier.width(34.dp).height(16.dp)) {
            if (history.size >= 2) {
                val path = Path()
                val stepX = size.width / (history.size - 1).coerceAtLeast(1)
                history.forEachIndexed { idx, snap ->
                    val norm = ((snap.average - 1.0) / 4.0).coerceIn(0.0, 1.0).toFloat()
                    val x = idx * stepX
                    val y = size.height - (norm * (size.height - 4f) + 2f)
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = lineColor,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
                val lastNorm = ((history.last().average - 1.0) / 4.0).coerceIn(0.0, 1.0).toFloat()
                drawCircle(
                    color = lineColor,
                    radius = 2.4.dp.toPx(),
                    center = Offset(size.width, size.height - (lastNorm * (size.height - 4f) + 2f))
                )
            }
        }
        Text(
            text = badgeLabel,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.ExtraBold,
            color = lineColor
        )
    }
}

// ============================================================================
// 2. AOL-TO-TROOP CROSSOVER PIPELINE & FRONTIER TROOP OPEN-HOUSE DIRECTORY
// ============================================================================
@Composable
fun AolCrossoverAndTroopDirectoryBentoCard(
    aolCrossover: AolCrossoverPipelineState,
    profile: ScouterProfileOverride,
    onUpdateAolCrossover: (AolCrossoverPipelineState) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var showAddTroop by remember { mutableStateOf(false) }
    var editingPackId by remember { mutableStateOf<String?>(null) }
    var newName by remember { mutableStateOf("") }
    var newNight by remember { mutableStateOf("") }
    var newLoc by remember { mutableStateOf("") }
    var newHighlight by remember { mutableStateOf("") }

    val totalAol = aolCrossover.packs.sumOf { it.aolDenCount }
    val totalBridged = aolCrossover.packs.sumOf { it.bridgedCount }
    val visitsCompleted = aolCrossover.packs.count { it.troopVisitCompleted }

    BentoCard {
        PhotographicCardBanner(
            photoResId = com.chadgeist.frontierfieldhouse.R.drawable.photo_trail_bridge,
            badge = "AOL CROSSOVER PIPELINE · AGGREGATE ONLY",
            title = "AOL Bridging & Troop Directory",
            subtitle = "$totalAol AOL Scouts · $visitsCompleted/4 Troop Visits · $totalBridged Bridged",
            trailing = {
                ActionOverflowMenuButton(
                    options = listOf(
                        OverflowMenuOption("Share Frontier Troop Directory", Icons.Rounded.Share) {
                            val txt = FieldhouseV310Logic.formatFrontierTroopDirectoryText(aolCrossover, profile)
                            v310Share(context, "Frontier District Troop Open-House Options", txt)
                        },
                        OverflowMenuOption("+ Add Frontier Troop Option", Icons.Rounded.Add) {
                            showAddTroop = !showAddTroop
                        }
                    )
                )
            }
        )

        // 4 Cub Scout Packs AOL Pipeline
        aolCrossover.packs.forEach { pack ->
            val isEditingPack = editingPackId == pack.unitId
            TonalListTile {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            pack.packName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            pack.crossoverDateLabel.ifBlank { "Tap Edit to set crossover date" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        SmallActionPill(
                            text = if (pack.troopVisitCompleted) "✓ Visit Done" else "Visit",
                            containerColor = if (pack.troopVisitCompleted) Color(0xFF14532D) else MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = if (pack.troopVisitCompleted) Color(0xFF86EFAC) else MaterialTheme.colorScheme.onSurface,
                            onClick = {
                                onUpdateAolCrossover(
                                    aolCrossover.copy(
                                        packs = aolCrossover.packs.map {
                                            if (it.unitId == pack.unitId) it.copy(troopVisitCompleted = !it.troopVisitCompleted) else it
                                        }
                                    )
                                )
                            }
                        )
                        SmallActionPill(
                            text = if (isEditingPack) "Done" else "Edit",
                            onClick = { editingPackId = if (isEditingPack) null else pack.unitId }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("AOL Den", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        SmallActionPill(text = "−", onClick = {
                            onUpdateAolCrossover(
                                aolCrossover.copy(
                                    packs = aolCrossover.packs.map {
                                        if (it.unitId == pack.unitId) it.copy(aolDenCount = (it.aolDenCount - 1).coerceAtLeast(0)) else it
                                    }
                                )
                            )
                        })
                        Text("${pack.aolDenCount}", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold)
                        SmallActionPill(text = "+", onClick = {
                            onUpdateAolCrossover(
                                aolCrossover.copy(
                                    packs = aolCrossover.packs.map {
                                        if (it.unitId == pack.unitId) it.copy(aolDenCount = it.aolDenCount + 1) else it
                                    }
                                )
                            )
                        })
                    }
                    Text("Bridged", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        SmallActionPill(text = "−", onClick = {
                            onUpdateAolCrossover(
                                aolCrossover.copy(
                                    packs = aolCrossover.packs.map {
                                        if (it.unitId == pack.unitId) it.copy(bridgedCount = (it.bridgedCount - 1).coerceAtLeast(0)) else it
                                    }
                                )
                            )
                        })
                        Text("${pack.bridgedCount}", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                        SmallActionPill(text = "+", onClick = {
                            onUpdateAolCrossover(
                                aolCrossover.copy(
                                    packs = aolCrossover.packs.map {
                                        if (it.unitId == pack.unitId) it.copy(bridgedCount = it.bridgedCount + 1) else it
                                    }
                                )
                            )
                        })
                    }
                }

                if (isEditingPack) {
                    ModernTextField(
                        value = pack.crossoverDateLabel,
                        onValueChange = { next ->
                            onUpdateAolCrossover(
                                aolCrossover.copy(
                                    packs = aolCrossover.packs.map {
                                        if (it.unitId == pack.unitId) it.copy(crossoverDateLabel = next) else it
                                    }
                                )
                            )
                        },
                        label = "Target Crossover Event / Date",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Frontier Troop Open-House Directory
        TonalListTile {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Frontier Troop Open-House Directory (${aolCrossover.troopDirectory.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                SmallActionPill(
                    text = if (showAddTroop) "Close" else "+ Troop",
                    onClick = { showAddTroop = !showAddTroop }
                )
            }

            aolCrossover.troopDirectory.forEach { t ->
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Text(
                        "${t.troopName} · ${t.meetingNight}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "${t.location} — ${t.outdoorHighlight}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (showAddTroop) {
                ModernTextField(value = newName, onValueChange = { newName = it }, label = "Troop Name (e.g. Troop 545)", modifier = Modifier.fillMaxWidth())
                ModernTextField(value = newNight, onValueChange = { newNight = it }, label = "Meeting Night & Time", modifier = Modifier.fillMaxWidth())
                ModernTextField(value = newLoc, onValueChange = { newLoc = it }, label = "Town / Charter Venue", modifier = Modifier.fillMaxWidth())
                ModernTextField(value = newHighlight, onValueChange = { newHighlight = it }, label = "Program Highlight", modifier = Modifier.fillMaxWidth())
                SmallActionPill(
                    text = "Save Troop Option",
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    onClick = {
                        if (newName.isNotBlank()) {
                            val added = FrontierTroopDirectoryEntry(
                                id = "dir-${System.currentTimeMillis()}",
                                troopName = newName.trim(),
                                meetingNight = newNight.ifBlank { "Weeknights · 7:00 PM" },
                                location = newLoc.ifBlank { "Frontier District" },
                                unitModel = "Scouts BSA Troop",
                                outdoorHighlight = newHighlight.ifBlank { "Welcoming AOL open-house visits" }
                            )
                            onUpdateAolCrossover(aolCrossover.copy(troopDirectory = aolCrossover.troopDirectory + added))
                            newName = ""
                            newNight = ""
                            newLoc = ""
                            newHighlight = ""
                            showAddTroop = false
                            onToast("Added ${added.troopName} to Frontier Directory")
                        }
                    }
                )
            }
        }

        ExpressivePrimaryButton(
            text = "Copy Frontier Troop Open-House Directory",
            icon = Icons.Rounded.ContentCopy,
            onClick = {
                val txt = FieldhouseV310Logic.formatFrontierTroopDirectoryText(aolCrossover, profile)
                v310Copy(context, "Frontier Troop Directory", txt)
                onToast("Copied Frontier Troop Open-House Directory!")
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// ============================================================================
// 3. KLONDIKE / FIRST AID MEET SLED & KIT INSPECTION (25 PTS) + PATROL DISPATCH
// ============================================================================
@Composable
fun SledInspectionAndDispatchCard(
    stationJudge: StationJudgeState,
    onUpdateStationJudge: (StationJudgeState) -> Unit,
    onStartClockForPatrol: (String) -> Unit,
    onApplyGearScore: (Int) -> Unit,
    onToast: (String) -> Unit
) {
    var newPatrolDraft by remember { mutableStateOf("") }
    var showSledChecklist by remember { mutableStateOf(false) }

    val computedSled25 = remember(stationJudge.sledInspectionItems) {
        FieldhouseV310Logic.computeSledScore25(stationJudge.sledInspectionItems)
    }

    TonalListTile {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Expected Patrol Rotation (${stationJudge.expectedPatrols.count { it.status == "Scored" }}/${stationJudge.expectedPatrols.size} Scored)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            SmallActionPill(
                text = if (showSledChecklist) "Hide Sled 25pt" else "Sled & Kit ($computedSled25/25)",
                containerColor = Gold400,
                contentColor = Pine950,
                onClick = { showSledChecklist = !showSledChecklist }
            )
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            stationJudge.expectedPatrols.forEach { item ->
                val bg = when (item.status) {
                    "On Clock" -> Gold400
                    "Scored" -> Color(0xFF14532D)
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                }
                val fg = when (item.status) {
                    "On Clock" -> Pine950
                    "Scored" -> Color(0xFF86EFAC)
                    else -> MaterialTheme.colorScheme.onSurface
                }
                SmallActionPill(
                    text = "${item.unitAndPatrolName} · ${item.status}",
                    containerColor = bg,
                    contentColor = fg,
                    onClick = {
                        val next = FieldhouseV310Logic.nextDispatchStatus(item.status)
                        onUpdateStationJudge(
                            stationJudge.copy(
                                expectedPatrols = stationJudge.expectedPatrols.map {
                                    if (it.id == item.id) it.copy(status = next) else it
                                }
                            )
                        )
                        if (next == "On Clock") {
                            onStartClockForPatrol(item.unitAndPatrolName)
                            onToast("${item.unitAndPatrolName} on clock!")
                        }
                    }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ModernTextField(
                value = newPatrolDraft,
                onValueChange = { newPatrolDraft = it },
                label = "+ Expect Patrol (Unit # & Patrol)",
                modifier = Modifier.weight(1f)
            )
            SmallActionPill(
                text = "Add",
                onClick = {
                    val clean = newPatrolDraft.trim()
                    if (clean.isNotBlank()) {
                        val added = StationPatrolDispatchItem(
                            id = "disp-${System.currentTimeMillis()}",
                            unitAndPatrolName = clean,
                            status = "En Route"
                        )
                        onUpdateStationJudge(stationJudge.copy(expectedPatrols = stationJudge.expectedPatrols + added))
                        newPatrolDraft = ""
                    }
                }
            )
        }

        if (showSledChecklist) {
            Spacer(Modifier.height(4.dp))
            Text(
                "25-Point Klondike Sled & First-Aid Kit Inspection",
                style = MaterialTheme.typography.labelMedium,
                color = Gold400,
                fontWeight = FontWeight.ExtraBold
            )
            stationJudge.sledInspectionItems.forEach { si ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onUpdateStationJudge(
                                stationJudge.copy(
                                    sledInspectionItems = stationJudge.sledInspectionItems.map {
                                        if (it.id == si.id) it.copy(checked = !it.checked) else it
                                    }
                                )
                            )
                        }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = si.checked,
                        onCheckedChange = { chk ->
                            onUpdateStationJudge(
                                stationJudge.copy(
                                    sledInspectionItems = stationJudge.sledInspectionItems.map {
                                        if (it.id == si.id) it.copy(checked = chk) else it
                                    }
                                )
                            )
                        }
                    )
                    Text(
                        "${si.label} (${si.points} pts)",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            SmallActionPill(
                text = "Apply $computedSled25/25 to Patrol Gear Score",
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                onClick = {
                    onApplyGearScore(computedSled25)
                    onToast("Applied $computedSled25/25 to Safety & Sled Gear score")
                }
            )
        }
    }
}

// ============================================================================
// 4. TROOP 377 OUTING FEE, CARPOOL GAS & PATROL GRUBMASTER SPLITTER
// ============================================================================
@Composable
fun OutingCostAndGrubmasterBentoCard(
    calculator: OutingCalculatorState,
    onUpdateCalculator: (OutingCalculatorState) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val budget = remember(calculator) { FieldhouseV310Logic.computeOutingBudget(calculator) }

    BentoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                StatusCapsule(
                    text = "TROOP 377 TRIP FEE & GRUBMASTER",
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Outing Cost & Patrol Grub Splitter",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            ActionOverflowMenuButton(
                options = listOf(
                    OverflowMenuOption("Share Parent Sign-Up Brief", Icons.Rounded.Share) {
                        val note = FieldhouseV310Logic.buildParentOutingPermissionNote(calculator, budget)
                        v310Share(context, "${calculator.outingName} — Parent Brief", note)
                    }
                )
            )
        }

        // Top 3 Financial Callouts
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "Trip Fee" to "$${budget.recommendedPerScoutFee}/person",
                "Patrol Grub" to "$${budget.perPatrolGrubEnvelope}/patrol",
                "Fuel Share" to "$${budget.perVehicleGasShare}/car"
            ).forEach { (k, v) ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)) {
                        Text(k, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            v,
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        data class BudgetRowSpec(
            val label: String,
            val amount: Int,
            val step: Int,
            val setter: (Int) -> Unit
        )

        TonalListTile {
            listOf(
                BudgetRowSpec("Campsite / Cabin Total ($)", calculator.campsiteFeeTotal, 10) { next ->
                    onUpdateCalculator(calculator.copy(campsiteFeeTotal = next))
                },
                BudgetRowSpec("Grubmaster Food Per Person ($)", calculator.grubmasterPerPersonBudget, 2) { next ->
                    onUpdateCalculator(calculator.copy(grubmasterPerPersonBudget = next))
                },
                BudgetRowSpec("Carpool Fuel & Propane ($)", calculator.gasAndPropaneTotal, 5) { next ->
                    onUpdateCalculator(calculator.copy(gasAndPropaneTotal = next))
                },
                BudgetRowSpec("Program / Cracker Barrel ($)", calculator.programSuppliesTotal, 5) { next ->
                    onUpdateCalculator(calculator.copy(programSuppliesTotal = next))
                },
                BudgetRowSpec("Patrols Shopping Grub", calculator.patrolCountForGrub, 1) { next ->
                    onUpdateCalculator(calculator.copy(patrolCountForGrub = next.coerceAtLeast(1)))
                }
            ).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(row.label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        SmallActionPill(text = "−", onClick = { row.setter((row.amount - row.step).coerceAtLeast(0)) })
                        Text("${row.amount}", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold)
                        SmallActionPill(text = "+", onClick = { row.setter(row.amount + row.step) })
                    }
                }
            }
            Text(
                "Total Budget: $${budget.grandTotal} across ${budget.totalHeadcount} participants (${calculator.vehicles.size} cars)",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        ExpressivePrimaryButton(
            text = "Copy Parent Outing Sign-Up Brief",
            icon = Icons.Rounded.ContentCopy,
            onClick = {
                val note = FieldhouseV310Logic.buildParentOutingPermissionNote(calculator, budget)
                v310Copy(context, "Troop 377 Parent Outing Brief", note)
                onToast("Copied Parent Outing Sign-Up Brief!")
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// ============================================================================
// 5. INTERACTIVE "IS THIS LEGAL IN 2027?" 3-TAP SCENARIO DECISION WIZARD
// ============================================================================
@Composable
fun Interactive2027ScenarioWizardCard(
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var input by remember { mutableStateOf(WizardInputsKt()) }
    val verdict = remember(input) { FieldhouseV310Logic.evaluate2027Wizard(input) }

    BentoCard {
        StatusCapsule(
            text = "INTERACTIVE 2027 DECISION TREE",
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
        Text(
            "Is This Legal in 2027? Scenario Wizard",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold
        )

        SegmentedSubViewBar(
            items = listOf(
                "leadership" to "Two-Deep",
                "transport" to "Carpool",
                "tenting" to "Tenting",
                "advancement" to "GTA 2027"
            ),
            selectedId = input.scenario,
            onSelect = { input = input.copy(scenario = it) }
        )

        TonalListTile {
            when (input.scenario) {
                "leadership" -> {
                    WizardToggleRow("Overnight Activity?", input.isOvernight) { input = input.copy(isOvernight = it) }
                    WizardToggleRow("Female Youth Attending?", input.hasFemaleYouth) { input = input.copy(hasFemaleYouth = it) }
                    WizardToggleRow("Counting MBC-Only (Code 42) Adult?", input.countingMbcOnlyCode42) { input = input.copy(countingMbcOnlyCode42 = it) }
                    WizardCounterRow("Registered 21+ Unit/District Leaders", input.reg21LeadersNonMbc) {
                        input = input.copy(reg21LeadersNonMbc = (input.reg21LeadersNonMbc + it).coerceIn(0, 10))
                    }
                    WizardCounterRow("Registered Female 21+ Leaders", input.regFemale21Leaders) {
                        input = input.copy(regFemale21Leaders = (input.regFemale21Leaders + it).coerceIn(0, 10))
                    }
                }
                "transport" -> {
                    WizardToggleRow("All Riders Have Working Seatbelt (No E-Scooter/Bed)?", input.allSeatbeltsWorking) {
                        input = input.copy(allSeatbeltsWorking = it)
                    }
                    WizardToggleRow("Parent Driving ONLY Their Own Child?", input.isParentOnlyOwnChild) {
                        input = input.copy(isParentOnlyOwnChild = it)
                    }
                    if (!input.isParentOnlyOwnChild) {
                        WizardCounterRow("Adults in Vehicle", input.adultsInVehicle) {
                            input = input.copy(adultsInVehicle = (input.adultsInVehicle + it).coerceIn(1, 6))
                        }
                        WizardCounterRow("Youth in Vehicle", input.youthInVehicle) {
                            input = input.copy(youthInVehicle = (input.youthInVehicle + it).coerceIn(0, 12))
                        }
                    }
                }
                "tenting" -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Scouts BSA", "Cub Scouts").forEach { lvl ->
                            SmallActionPill(
                                text = lvl,
                                containerColor = if (input.programLevel == lvl) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = if (input.programLevel == lvl) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                onClick = { input = input.copy(programLevel = lvl) }
                            )
                        }
                    }
                    WizardToggleRow("Adult Sharing Tent With Own Child?", input.adultSharingWithOwnChild) {
                        input = input.copy(adultSharingWithOwnChild = it)
                    }
                    WizardToggleRow("Youth Tentmates Same Gender?", input.youthSameGender) {
                        input = input.copy(youthSameGender = it)
                    }
                    WizardCounterRow("Youth Tentmate Age Difference (Years)", input.youthAgeGapYears) {
                        input = input.copy(youthAgeGapYears = (input.youthAgeGapYears + it).coerceIn(0, 6))
                    }
                    WizardCounterRow("Mixed-Gender Buddy Group Size (3 = Truddy)", input.mixedGenderBuddySize) {
                        input = input.copy(mixedGenderBuddySize = (input.mixedGenderBuddySize + it).coerceIn(2, 4))
                    }
                }
                else -> {
                    WizardToggleRow("Member Relying on Expired Post-Dec 31 Grace Period?", input.registrationInGraceWindow2027) {
                        input = input.copy(registrationInGraceWindow2027 = it)
                    }
                    WizardToggleRow("Rank / Badge Officially Underway Before Jan 1, 2027?", input.startedBeforeJan1_2027) {
                        input = input.copy(startedBeforeJan1_2027 = it)
                    }
                    WizardToggleRow("Advancing to NEXT Rank or New Badge in 2027?", input.startingNextRankOrNewBadge) {
                        input = input.copy(startingNextRankOrNewBadge = it)
                    }
                }
            }
        }

        TonalListTile(
            containerColor = if (verdict.compliant) Color(0xFF0F3D24) else Color(0xFF450A0A)
        ) {
            Text(
                verdict.headline,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (verdict.compliant) Color(0xFF86EFAC) else Color(0xFFFCA5A5)
            )
            Text(
                verdict.explanation,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.92f)
            )
            Text(
                "Ref: ${verdict.citation}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = Gold400
            )
            SmallActionPill(
                text = "Copy 2027 Verdict",
                icon = Icons.Rounded.ContentCopy,
                onClick = {
                    val txt = "${verdict.headline}\n${verdict.explanation}\nCitation: ${verdict.citation}"
                    v310Copy(context, "2027 Policy Verdict", txt)
                    onToast("Copied 2027 Policy Verdict!")
                }
            )
        }
    }
}

@Composable
private fun WizardToggleRow(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle(!checked) },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onToggle)
    }
}

@Composable
private fun WizardCounterRow(label: String, value: Int, onDelta: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            SmallActionPill(text = "−", onClick = { onDelta(-1) })
            Text("$value", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold)
            SmallActionPill(text = "+", onClick = { onDelta(1) })
        }
    }
}

// ============================================================================
// 6. ROLLING 5-SLOT OFFLINE SNAPSHOT VAULT (SETTINGS)
// ============================================================================
@Composable
fun SnapshotVaultSettingsSection(
    state: FieldhouseState,
    onRestoreState: (FieldhouseState) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var snapshots by remember { mutableStateOf(FieldhouseV310Logic.loadSnapshotVault(context)) }

    TonalListTile {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "5-Slot Offline Snapshot Vault (${snapshots.size}/5)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "Instant local rollback points saved on-device (auto-checkpoints every 30m).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            SmallActionPill(
                text = "+ Save Slot",
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                onClick = {
                    snapshots = FieldhouseV310Logic.saveSnapshotToVault(context, state, "Manual Checkpoint")
                    onToast("Saved offline vault checkpoint!")
                }
            )
        }

        snapshots.forEach { snap ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(snap.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    Text(
                        "${snap.savedAt.take(16).replace('T', ' ')} · ${snap.contactsCount} logs",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                SmallActionPill(
                    text = "Restore",
                    onClick = {
                        runCatching {
                            val restored = FieldhouseSeedAndCodec.decodeFromJson(snap.payloadJson)
                            onRestoreState(restored)
                            onToast("Restored vault slot (${snap.label})")
                        }.onFailure {
                            onToast("Could not decode vault snapshot")
                        }
                    }
                )
            }
        }
    }
}
