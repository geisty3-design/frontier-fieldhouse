package com.chadgeist.frontierfieldhouse.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.chadgeist.frontierfieldhouse.data.FieldhouseSeedAndCodec
import com.chadgeist.frontierfieldhouse.model.*
import com.chadgeist.frontierfieldhouse.ui.theme.Gold400
import com.chadgeist.frontierfieldhouse.ui.theme.Pine950
import com.chadgeist.frontierfieldhouse.util.FieldhouseV430CommandLogic
import com.chadgeist.frontierfieldhouse.util.QrCodeGenerator
import java.io.File

private fun v430CopyText(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun v430ShareFile(
    context: Context,
    filename: String,
    mimeType: String,
    title: String,
    content: String,
    onToast: (String) -> Unit
) {
    runCatching {
        val dir = File(context.cacheDir, "shared_qr").apply { mkdirs() }
        val target = File(dir, filename)
        target.writeText(content, Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            target
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }.onFailure {
        v430CopyText(context, title, content)
        onToast("Copied $filename content to clipboard")
    }
}

@Composable
private fun OfflineQrMatrixCanvas(
    payload: String,
    boxSize: Dp = 176.dp
) {
    val matrix = remember(payload) {
        QrCodeGenerator.encodeMatrix(payload.ifBlank { "FRONTIER FIELDHOUSE" })
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(boxSize)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .padding(10.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val n = matrix.size
            if (n == 0) return@Canvas
            val cell = size.minDimension / n.toFloat()
            for (r in 0 until n) {
                for (c in 0 until n) {
                    if (matrix[r][c]) {
                        drawRect(
                            color = Color(0xFF09130F),
                            topLeft = Offset(c * cell, r * cell),
                            size = Size(cell + 0.4f, cell + 0.4f)
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// 1. JAN 1, 2027 CUTOVER & CHARTER-PARTNER (COR) TRIAGE MATRIX (MY 6 UNITS)
// ============================================================================

@Composable
fun Jan1CorCutoverTriageBentoCard(
    state: FieldhouseState,
    onUpdateV430: (FieldOpsV430StateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val v430 = state.fieldOpsV430
    val daysLeft = remember { FieldhouseV430CommandLogic.computeDaysUntilJan1Cutover() }

    val corReady = FieldhouseV430CommandLogic.SIX_PORTFOLIO_UNITS.count { (uid, _) ->
        v430.corTriageByUnit[uid]?.corSignoffReady == true
    }
    val key3Ready = FieldhouseV430CommandLogic.SIX_PORTFOLIO_UNITS.count { (uid, _) ->
        v430.corTriageByUnit[uid]?.key3ActiveAndSafeguardingCurrent == true
    }

    fun updateUnitRow(uid: String, transform: (UnitJan1CorTriageItemKt) -> UnitJan1CorTriageItemKt) {
        val current = v430.corTriageByUnit[uid] ?: UnitJan1CorTriageItemKt(uid)
        val nextMap = v430.corTriageByUnit.toMutableMap().apply {
            put(uid, transform(current))
        }
        onUpdateV430(v430.copy(corTriageByUnit = nextMap))
    }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "V4.3 • JAN 1, 2027 CUTOVER & COR TRIAGE MATRIX",
                style = MaterialTheme.typography.labelSmall,
                color = Gold400,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "6-Unit Charter Partner (COR) & Active-Registration Matrix",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = if (daysLeft > 0) {
                    "$daysLeft day(s) until Dec 31, 2026 grace periods expire • COR $corReady/6 • Key-3/SAFEguarding $key3Ready/6"
                } else {
                    "Jan 1, 2027 active-registration cutover active • COR $corReady/6 • Key-3/SAFEguarding $key3Ready/6"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FieldhouseV430CommandLogic.SIX_PORTFOLIO_UNITS.forEach { (uid, badge) ->
                val row = v430.corTriageByUnit[uid] ?: UnitJan1CorTriageItemKt(uid)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(badge, fontWeight = FontWeight.ExtraBold)
                            TextButton(
                                onClick = {
                                    val msg = FieldhouseV430CommandLogic.buildGentleUnitJan1CheckInMessage(badge)
                                    v430CopyText(context, "$badge Check-In", msg)
                                    onToast("Copied $badge check-in note")
                                }
                            ) {
                                Text("Copy Check-In", fontWeight = FontWeight.Bold)
                            }
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = row.corSignoffReady,
                                onClick = {
                                    updateUnitRow(uid) { it.copy(corSignoffReady = !it.corSignoffReady) }
                                },
                                label = { Text(if (row.corSignoffReady) "✓ COR" else "COR Pending") }
                            )
                            FilterChip(
                                selected = row.key3ActiveAndSafeguardingCurrent,
                                onClick = {
                                    updateUnitRow(uid) {
                                        it.copy(key3ActiveAndSafeguardingCurrent = !it.key3ActiveAndSafeguardingCurrent)
                                    }
                                },
                                label = { Text(if (row.key3ActiveAndSafeguardingCurrent) "✓ Key-3/YPT" else "Key-3/YPT") }
                            )
                            FilterChip(
                                selected = row.feb2028CycleBriefed,
                                onClick = {
                                    updateUnitRow(uid) { it.copy(feb2028CycleBriefed = !it.feb2028CycleBriefed) }
                                },
                                label = { Text(if (row.feb2028CycleBriefed) "✓ Feb ’28" else "Feb ’28 Cycle") }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Roster Sync Exceptions: ${row.councilSyncExceptionsCount}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        updateUnitRow(uid) {
                                            it.copy(councilSyncExceptionsCount = maxOf(0, it.councilSyncExceptionsCount - 1))
                                        }
                                    }
                                ) { Text("−") }
                                OutlinedButton(
                                    onClick = {
                                        updateUnitRow(uid) {
                                            it.copy(councilSyncExceptionsCount = it.councilSyncExceptionsCount + 1)
                                        }
                                    }
                                ) { Text("+") }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val brief = FieldhouseV430CommandLogic.buildJan1CorCutoverBriefForDistrict(state)
                    v430CopyText(context, "Jan 1 Cutover Brief", brief)
                    onToast("Copied Jan 1 Cutover Brief for Andy & Abby")
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Gold400,
                    contentColor = Pine950
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Copy Jan 1 Cutover Brief for Andy & Abby", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

// ============================================================================
// 2. FEB 8, 2027 FUNDRAISER DELIVERY-DAY TAILGATE DISPATCH (TROOP 377F)
// ============================================================================

@Composable
fun DeliveryDayTailgateDispatchBentoCard(
    state: FieldhouseState,
    onUpdateV430: (FieldOpsV430StateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val v430 = state.fieldOpsV430
    val totals = remember(v430.deliveryDayBays) {
        FieldhouseV430CommandLogic.computeDeliveryDayTotals(v430.deliveryDayBays)
    }

    fun updateBay(id: String, transform: (DeliveryPickupBayLotKt) -> DeliveryPickupBayLotKt) {
        onUpdateV430(
            v430.copy(
                deliveryDayBays = v430.deliveryDayBays.map { if (it.id == id) transform(it) else it }
            )
        )
    }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "V4.3 • FEB 8, 2027 TAILGATE DISPATCH (WATCH-SYNCED)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Gold400,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Krispy Kreme & Giving Bean Pickup Bays",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                FilterChip(
                    selected = v430.masterTruckVerified,
                    onClick = {
                        onUpdateV430(v430.copy(masterTruckVerified = !v430.masterTruckVerified))
                    },
                    label = { Text(if (v430.masterTruckVerified) "✓ Truck OK" else "Verify Truck") }
                )
            }

            Text(
                text = "Sorted ${totals.sortedCount}/${totals.totalBays} • Loaded ${totals.pickedUpCount}/${totals.totalBays} • ${totals.totalGlazedDozens}G / ${totals.totalAssortedDozens}A doz • ${totals.totalCoffeeBags} bags",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF34D399),
                fontWeight = FontWeight.Bold
            )

            v430.deliveryDayBays.forEach { bay ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(bay.bayLabel, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "Lead: ${bay.leadAdult} • ${bay.glazedDozensOrdered}G / ${bay.assortedDozensOrdered}A doz • ${bay.coffeeBagsOrdered} bags",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = bay.sortedReady,
                                onClick = { updateBay(bay.id) { it.copy(sortedReady = !it.sortedReady) } },
                                label = { Text(if (bay.sortedReady) "✓ Sorted" else "Sort") }
                            )
                            FilterChip(
                                selected = bay.pickedUpComplete,
                                onClick = {
                                    updateBay(bay.id) {
                                        val nextLoaded = !it.pickedUpComplete
                                        it.copy(
                                            sortedReady = if (nextLoaded) true else it.sortedReady,
                                            pickedUpComplete = nextLoaded
                                        )
                                    }
                                },
                                label = { Text(if (bay.pickedUpComplete) "✓ Loaded" else "Load Out") }
                            )
                            AssistChip(
                                onClick = {
                                    updateBay(bay.id) { it.copy(glazedDozensOrdered = it.glazedDozensOrdered + 1) }
                                },
                                label = { Text("+1G (${bay.glazedDozensOrdered})") }
                            )
                            AssistChip(
                                onClick = {
                                    updateBay(bay.id) { it.copy(assortedDozensOrdered = it.assortedDozensOrdered + 1) }
                                },
                                label = { Text("+1A (${bay.assortedDozensOrdered})") }
                            )
                            AssistChip(
                                onClick = {
                                    updateBay(bay.id) { it.copy(coffeeBagsOrdered = it.coffeeBagsOrdered + 1) }
                                },
                                label = { Text("+1 Bag (${bay.coffeeBagsOrdered})") }
                            )
                        }
                    }
                }
            }

            var newBayLabel by remember { mutableStateOf("") }
            var newBayLead by remember { mutableStateOf("") }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newBayLabel,
                    onValueChange = { newBayLabel = it },
                    label = { Text("Add Pickup Bay / Patrol") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = newBayLead,
                    onValueChange = { newBayLead = it },
                    label = { Text("Adult Lead") },
                    singleLine = true,
                    modifier = Modifier.weight(0.75f)
                )
                Button(
                    onClick = {
                        val cleanLabel = newBayLabel.trim()
                        if (cleanLabel.isNotEmpty()) {
                            val created = DeliveryPickupBayLotKt(
                                id = "bay-${System.currentTimeMillis()}",
                                bayLabel = cleanLabel,
                                leadAdult = newBayLead.trim().ifBlank { "Chad Geist" }
                            )
                            onUpdateV430(v430.copy(deliveryDayBays = v430.deliveryDayBays + created))
                            newBayLabel = ""
                            newBayLead = ""
                            onToast("Added pickup bay: $cleanLabel")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Gold400, contentColor = Pine950)
                ) {
                    Text("+ Bay", fontWeight = FontWeight.ExtraBold)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val txt = FieldhouseV430CommandLogic.buildDeliveryDayDispatchText(state)
                        v430CopyText(context, "Feb 8 Tailgate Dispatch", txt)
                        onToast("Copied Feb 8 Tailgate Dispatch")
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Gold400,
                        contentColor = Pine950
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Copy Tailgate Sheet", fontWeight = FontWeight.ExtraBold)
                }

                FilledTonalButton(
                    onClick = {
                        v430ShareFile(
                            context = context,
                            filename = "Troop-377F-Feb-8-2027-Delivery-Dispatch.html",
                            mimeType = "text/html",
                            title = "Troop 377F Feb 8 Delivery-Day Sheet",
                            content = FieldhouseV430CommandLogic.buildDeliveryDayDispatchHtml(state),
                            onToast = onToast
                        )
                    }
                ) {
                    Text("Share .HTML", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ============================================================================
// 3. 100% OFFLINE QR "FIELDHOUSE BEAM" & MAYOR SCORE IMPORTER
// ============================================================================

@Composable
fun OfflineQrFieldhouseBeamBentoCard(
    state: FieldhouseState,
    onImportStationPacket: (String, List<StationJudgeEntry>) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val presets = remember(state.roundtable, state.stationJudge) {
        FieldhouseV430CommandLogic.buildQrBeamPresets(state)
    }
    var selectedId by remember { mutableStateOf("oley-rt") }
    var pasteRaw by remember { mutableStateOf("") }
    val active = presets.firstOrNull { it.id == selectedId } ?: presets.first()

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "V4.3 • 100% OFFLINE QR \"FIELDHOUSE BEAM\"",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF34D399),
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Zero-Signal Church Basement & Campsite QR Handouts",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                presets.forEach { p ->
                    FilterChip(
                        selected = p.id == active.id,
                        onClick = { selectedId = p.id },
                        label = { Text(p.title, fontWeight = FontWeight.Bold) }
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OfflineQrMatrixCanvas(payload = active.payload, boxSize = 180.dp)
                Text(active.title, fontWeight = FontWeight.ExtraBold)
                Text(
                    active.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Gold400,
                    fontWeight = FontWeight.SemiBold
                )
                FilledTonalButton(
                    onClick = {
                        v430CopyText(context, active.title, active.payload)
                        onToast("Copied ${active.title} payload")
                    }
                ) {
                    Text("Copy QR Text Payload", fontWeight = FontWeight.Bold)
                }
            }

            OutlinedTextField(
                value = pasteRaw,
                onValueChange = { pasteRaw = it },
                label = { Text("Paste FFH1|STATION|... judge packet") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (pasteRaw.isNotBlank()) {
                Button(
                    onClick = {
                        val parsed = FieldhouseSeedAndCodec.parseScannedStationQr(pasteRaw)
                        if (parsed != null) {
                            onImportStationPacket(parsed.first, parsed.second)
                            pasteRaw = ""
                        } else {
                            onToast("Invalid FFH1|STATION|... score packet")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Gold400, contentColor = Pine950),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Merge Offline Station Scores into Mayor HQ", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

// ============================================================================
// 4. INTERACTIVE 2027 "CAN WE DO THIS?" POLICY & GRANDFATHERING SIMULATOR
// ============================================================================

@Composable
fun Policy2027CanWeDoThisSimulatorBentoCard(
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf("tenting") }

    var program by remember { mutableStateOf("Scouts BSA") }
    var soloTent by remember { mutableStateOf(false) }
    var adultInTent by remember { mutableStateOf(false) }
    var adultIsParent by remember { mutableStateOf(true) }
    var sameGender by remember { mutableStateOf(true) }
    var olderAge by remember { mutableIntStateOf(14) }
    var youngerAge by remember { mutableIntStateOf(13) }

    var reg21Total by remember { mutableIntStateOf(2) }
    var mbcOnlyCount by remember { mutableIntStateOf(0) }
    var isOvernight by remember { mutableStateOf(true) }
    var femaleYouth by remember { mutableStateOf(true) }
    var femaleAdultPresent by remember { mutableStateOf(true) }
    var eScooterPlanned by remember { mutableStateOf(false) }

    var advType by remember { mutableStateOf("Rank") }
    var underwayPre2027 by remember { mutableStateOf(true) }

    val verdict = remember(
        mode, program, soloTent, adultInTent, adultIsParent, sameGender, olderAge, youngerAge,
        reg21Total, mbcOnlyCount, isOvernight, femaleYouth, femaleAdultPresent, eScooterPlanned,
        advType, underwayPre2027
    ) {
        when (mode) {
            "tenting" -> FieldhouseV430CommandLogic.evaluateTentingScenario2027(
                program, adultInTent, adultIsParent, sameGender, olderAge, youngerAge, soloTent
            )
            "leadership" -> FieldhouseV430CommandLogic.evaluateLeadershipAndActivityScenario2027(
                reg21Total, mbcOnlyCount, isOvernight, femaleYouth, femaleAdultPresent, eScooterPlanned
            )
            else -> FieldhouseV430CommandLogic.evaluateGrandfathering2027(advType, underwayPre2027)
        }
    }

    val verdictColor = when (verdict.level) {
        "PASS" -> Color(0xFF34D399)
        "CAUTION" -> Gold400
        else -> Color(0xFFF87171)
    }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "V4.3 • INTERACTIVE 2027 \"CAN WE DO THIS?\" SIMULATOR",
                style = MaterialTheme.typography.labelSmall,
                color = Gold400,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Early 2027 GTSS & GTA 7.0.4.3 Decision-Tree Wizard",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "tenting" to "Tenting & Age Gap",
                    "leadership" to "Two-Deep / Overnight / E-Scooter",
                    "grandfathering" to "Jan 1 GTA 7.0.4.3"
                ).forEach { (id, label) ->
                    FilterChip(
                        selected = mode == id,
                        onClick = { mode = id },
                        label = { Text(label, fontWeight = FontWeight.Bold) }
                    )
                }
            }

            if (mode == "tenting") {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = program == "Scouts BSA",
                        onClick = { program = if (program == "Scouts BSA") "Cub Scouts" else "Scouts BSA" },
                        label = { Text(program) }
                    )
                    FilterChip(
                        selected = soloTent,
                        onClick = { soloTent = !soloTent },
                        label = { Text(if (soloTent) "✓ Solo Tent" else "Shared Tent") }
                    )
                    FilterChip(
                        selected = adultInTent,
                        onClick = { adultInTent = !adultInTent },
                        label = { Text(if (adultInTent) "Adult in Tent: YES" else "Adult in Tent: NO") }
                    )
                    if (adultInTent) {
                        FilterChip(
                            selected = adultIsParent,
                            onClick = { adultIsParent = !adultIsParent },
                            label = { Text(if (adultIsParent) "Parent/Guardian" else "Non-Parent") }
                        )
                    } else if (!soloTent) {
                        FilterChip(
                            selected = sameGender,
                            onClick = { sameGender = !sameGender },
                            label = { Text(if (sameGender) "Same Gender" else "Mixed Gender") }
                        )
                        AssistChip(
                            onClick = { olderAge = if (olderAge >= 17) 11 else olderAge + 1 },
                            label = { Text("Older: $olderAge yr") }
                        )
                        AssistChip(
                            onClick = { youngerAge = if (youngerAge >= 17) 11 else youngerAge + 1 },
                            label = { Text("Younger: $youngerAge yr") }
                        )
                    }
                }
            } else if (mode == "leadership") {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AssistChip(
                        onClick = { reg21Total = (reg21Total + 1) % 6 },
                        label = { Text("Reg 21+: $reg21Total") }
                    )
                    AssistChip(
                        onClick = { mbcOnlyCount = (mbcOnlyCount + 1) % (reg21Total + 1).coerceAtLeast(1) },
                        label = { Text("MBC-Only: $mbcOnlyCount") }
                    )
                    FilterChip(
                        selected = isOvernight,
                        onClick = { isOvernight = !isOvernight },
                        label = { Text(if (isOvernight) "Overnight" else "Daytime Only") }
                    )
                    FilterChip(
                        selected = femaleYouth,
                        onClick = { femaleYouth = !femaleYouth },
                        label = { Text(if (femaleYouth) "Female Youth: YES" else "Female Youth: NO") }
                    )
                    if (femaleYouth) {
                        FilterChip(
                            selected = femaleAdultPresent,
                            onClick = { femaleAdultPresent = !femaleAdultPresent },
                            label = { Text(if (femaleAdultPresent) "Female 21+: Present" else "Female 21+: None") }
                        )
                    }
                    FilterChip(
                        selected = eScooterPlanned,
                        onClick = { eScooterPlanned = !eScooterPlanned },
                        label = { Text(if (eScooterPlanned) "⚠ E-Scooter/E-Bike" else "No E-Scooters") }
                    )
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = advType == "Rank",
                        onClick = { advType = if (advType == "Rank") "Merit Badge" else "Rank" },
                        label = { Text(advType) }
                    )
                    FilterChip(
                        selected = underwayPre2027,
                        onClick = { underwayPre2027 = !underwayPre2027 },
                        label = { Text(if (underwayPre2027) "Underway Pre-Jan 1, 2027" else "Started On/After Jan 1") }
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = verdict.headline,
                        color = verdictColor,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = verdict.explanation,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Citation: ${verdict.citation}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FilledTonalButton(
                        onClick = {
                            v430CopyText(context, "2027 Cited Verdict", verdict.copyableReply)
                            onToast("Copied cited 2027 verdict")
                        }
                    ) {
                        Text("Copy Cited Answer for Unit Leader", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ============================================================================
// 5. HMSR / OLEY OFFLINE DAYLIGHT ALMANAC & POCKET EAP CARD
// ============================================================================

@Composable
fun OfflineDaylightAlmanacAndEapBentoCard(
    state: FieldhouseState,
    onUpdateV430: (FieldOpsV430StateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val v430 = state.fieldOpsV430
    val almanac = remember(v430.selectedAlmanacVenueId, v430.almanacDateIso) {
        FieldhouseV430CommandLogic.computeOfflineDaylightAlmanac(
            v430.selectedAlmanacVenueId,
            v430.almanacDateIso
        )
    }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "V4.3 • OFFLINE ASTRONOMICAL DAYLIGHT ALMANAC & POCKET EAP",
                style = MaterialTheme.typography.labelSmall,
                color = Gold400,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "HMSR, Oley & Fleetwood Solar Clock + Emergency Action Plan",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FieldhouseV430CommandLogic.FRONTIER_VENUES.forEach { v ->
                    FilterChip(
                        selected = v430.selectedAlmanacVenueId == v.id,
                        onClick = { onUpdateV430(v430.copy(selectedAlmanacVenueId = v.id)) },
                        label = { Text(v.name, fontWeight = FontWeight.Bold) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Dawn", style = MaterialTheme.typography.labelSmall)
                    Text(almanac.civilDawnHHMM, fontWeight = FontWeight.ExtraBold, color = Color(0xFF7DD3FC))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Sunrise", style = MaterialTheme.typography.labelSmall)
                    Text(almanac.sunriseHHMM, fontWeight = FontWeight.ExtraBold, color = Gold400)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Retreat", style = MaterialTheme.typography.labelSmall)
                    Text(almanac.goldenHourStartHHMM, fontWeight = FontWeight.ExtraBold, color = Gold400)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Sunset", style = MaterialTheme.typography.labelSmall)
                    Text(almanac.sunsetHHMM, fontWeight = FontWeight.ExtraBold, color = Color(0xFFFB923C))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Dusk", style = MaterialTheme.typography.labelSmall)
                    Text(almanac.civilDuskHHMM, fontWeight = FontWeight.ExtraBold, color = Color(0xFFFDA4AF))
                }
            }

            Text(
                text = "EMS / Hospital Routing: ${almanac.venue.medicalRoutingNote}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FieldhouseV430CommandLogic.EAP_INCIDENT_ITEMS.forEach { (id, label) ->
                val done = v430.eapIncidentChecks[id] == true
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            val next = v430.eapIncidentChecks.toMutableMap().apply { put(id, !done) }
                            onUpdateV430(v430.copy(eapIncidentChecks = next))
                        }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Checkbox(checked = done, onCheckedChange = null)
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                    )
                }
            }

            FilledTonalButton(
                onClick = {
                    val summary = """
                        FRONTIER FIELDHOUSE EAP & SOLAR BRIEF — ${almanac.venue.name}
                        Date: ${almanac.dateIso} (${almanac.daylightDurationLabel} daylight)
                        Dawn ${almanac.civilDawnHHMM} • Sunrise ${almanac.sunriseHHMM} • Sunset ${almanac.sunsetHHMM} • Dusk ${almanac.civilDuskHHMM}
                        Address: ${almanac.venue.address}
                        EMS Routing: ${almanac.venue.medicalRoutingNote}
                        Rally Points: ${v430.eapRallyPointNote}
                    """.trimIndent()
                    v430CopyText(context, "EAP & Sunset Brief", summary)
                    onToast("Copied EAP & Sunset Brief")
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Copy EAP & Sunset Brief for Adult Leaders", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ============================================================================
// 6. ROUNDTABLE LIVE TOPIC VOTE & MANUAL .ICS CALENDAR EXPORTER
// ============================================================================

@Composable
fun RtLiveTopicPollAndIcsBentoCard(
    state: FieldhouseState,
    onUpdateV430: (FieldOpsV430StateKt) -> Unit,
    onUpdateV410: (DistrictOpsV410StateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val v430 = state.fieldOpsV430
    val v410 = state.districtOpsV410
    val topOption = remember(v430.rtTopicPollOptions) {
        v430.rtTopicPollOptions.maxByOrNull { it.votes }
    }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "V4.3 • OLEY ROUNDTABLE LIVE POLL & MANUAL .ICS EXPORTER",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF34D399),
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "60-Second Show-of-Hands Vote & Clean .ICS Downloads",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Manual .ICS files share only on tap — Frontier Fieldhouse never writes automatically to Google Calendar.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            v430.rtTopicPollOptions.forEach { opt ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = opt.topicTitle,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onUpdateV430(
                                    v430.copy(
                                        rtTopicPollOptions = v430.rtTopicPollOptions.map {
                                            if (it.id == opt.id) it.copy(votes = maxOf(0, it.votes - 1)) else it
                                        }
                                    )
                                )
                            }
                        ) { Text("−") }
                        Text("${opt.votes}", fontWeight = FontWeight.ExtraBold, color = Gold400)
                        OutlinedButton(
                            onClick = {
                                onUpdateV430(
                                    v430.copy(
                                        rtTopicPollOptions = v430.rtTopicPollOptions.map {
                                            if (it.id == opt.id) it.copy(votes = it.votes + 1) else it
                                        }
                                    )
                                )
                            }
                        ) { Text("+") }
                    }
                }
            }

            if (topOption != null && topOption.votes > 0) {
                Button(
                    onClick = {
                        val slots = v410.rtPresenterPipeline.toMutableList()
                        val idx = slots.indexOfFirst { it.status == "Needs Lead" }.takeIf { it >= 0 }
                            ?: slots.lastIndex
                        if (idx >= 0) {
                            slots[idx] = slots[idx].copy(topicTitle = topOption.topicTitle)
                            onUpdateV410(v410.copy(rtPresenterPipeline = slots))
                            onToast("Promoted \"${topOption.topicTitle}\" to ${slots[idx].monthLabel}")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Gold400, contentColor = Pine950),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Promote Top Vote to RT Pipeline", fontWeight = FontWeight.ExtraBold)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = {
                        val ics = FieldhouseV430CommandLogic.buildManualSingleEventIcs(
                            uidSuffix = "oley-rt",
                            title = "Frontier District Commissioner Staff & Roundtable",
                            dateIso = state.roundtable.nextMeetingDate.ifBlank { "2027-01-13" },
                            startHHMM = "18:15",
                            endHHMM = "20:30",
                            location = state.roundtable.location,
                            description = "6:15 PM DC Meeting (Andy Rimby & Abby Wertman) • 7:00 PM Frontier RT (${state.roundtable.workshopBreakoutTopic})"
                        )
                        v430ShareFile(
                            context = context,
                            filename = "Frontier-District-Roundtable.ics",
                            mimeType = "text/calendar",
                            title = "Frontier District Roundtable (.ICS)",
                            content = ics,
                            onToast = onToast
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Next Oley RT .ICS", fontWeight = FontWeight.Bold)
                }

                FilledTonalButton(
                    onClick = {
                        val ics = FieldhouseV430CommandLogic.buildManualSingleEventIcs(
                            uidSuffix = "t377-feb8-delivery",
                            title = "Troop 377F Krispy Kreme & Giving Bean Delivery Day",
                            dateIso = "2027-02-08",
                            startHHMM = "06:30",
                            endHHMM = "11:30",
                            location = "Troop 377F Pickup Staging Area",
                            description = "Unload truck, verify master case count, and load out Pickup Bays A–E."
                        )
                        v430ShareFile(
                            context = context,
                            filename = "Troop377F-Feb8-Delivery-Day.ics",
                            mimeType = "text/calendar",
                            title = "Troop 377F Feb 8 Delivery Day (.ICS)",
                            content = ics,
                            onToast = onToast
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Feb 8 Delivery .ICS", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
