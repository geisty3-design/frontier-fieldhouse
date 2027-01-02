package com.chadgeist.frontierfieldhouse.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chadgeist.frontierfieldhouse.R
import com.chadgeist.frontierfieldhouse.data.FieldhouseSeedAndCodec
import com.chadgeist.frontierfieldhouse.model.*
import com.chadgeist.frontierfieldhouse.ui.components.*
import com.chadgeist.frontierfieldhouse.ui.theme.Gold400
import com.chadgeist.frontierfieldhouse.ui.theme.Pine950
import com.chadgeist.frontierfieldhouse.util.FieldhouseCoachingAndReport
import java.time.Instant
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private fun v300Copy(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun v300Share(context: Context, subject: String, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(send, subject))
}

// ============================================================================
// 1. REUSABLE `⋯` OVERFLOW ACTION MENU (1 PRIMARY CTA + OVERFLOW DIET)
// ============================================================================
data class OverflowMenuOption(
    val label: String,
    val icon: ImageVector? = null,
    val isDestructive: Boolean = false,
    val onClick: () -> Unit
)

@Composable
fun ActionOverflowMenuButton(
    options: List<OverflowMenuOption>,
    modifier: Modifier = Modifier
) {
    if (options.isEmpty()) return
    var expanded by remember { mutableStateOf(false) }
    val tap = rememberHapticTap()

    Box(modifier = modifier) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable {
                    tap()
                    expanded = true
                }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Rounded.MoreHoriz,
                    contentDescription = "More actions",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(18.dp)
        ) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = {
                        Text(
                            opt.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (opt.isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                        )
                    },
                    leadingIcon = opt.icon?.let { ic ->
                        {
                            Icon(
                                ic,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = if (opt.isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    onClick = {
                        tap()
                        expanded = false
                        opt.onClick()
                    }
                )
            }
        }
    }
}

// ============================================================================
// 2. SEGMENTED SUB-VIEW SWITCHER (PROGRESSIVE DISCLOSURE WITHIN TABS)
// ============================================================================
@Composable
fun SegmentedSubViewBar(
    items: List<Pair<String, String>>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tap = rememberHapticTap()
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items.forEach { (id, label) ->
                val active = id == selectedId
                Surface(
                    shape = CircleShape,
                    color = if (active) MaterialTheme.colorScheme.primary else Color.Transparent,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            tap()
                            onSelect(id)
                        }
                ) {
                    Text(
                        text = label,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

// ============================================================================
// 3. COMPACT RADIAL HEALTH RING & 5-SPOKE INSTRUMENT RADAR CANVAS
// ============================================================================
@Composable
fun UnitHealthRingCanvas(
    health: HealthPulse,
    size: Dp = 40.dp
) {
    val avg = health.average
    val ringColor = when {
        avg >= 4.0 -> Color(0xFF34D399)
        avg >= 3.2 -> MaterialTheme.colorScheme.primary
        else -> Color(0xFFFB7185)
    }
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 3.5.dp.toPx()
            val diameter = this.size.minDimension - strokePx
            val topLeft = Offset(strokePx / 2f, strokePx / 2f)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = Size(diameter, diameter),
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = (360f * (avg.toFloat() / 5f)).coerceIn(36f, 360f),
                useCenter = false,
                topLeft = topLeft,
                size = Size(diameter, diameter),
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Text(
            text = "%.1f".format(avg),
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun UnitHealthRadarEditor(
    health: HealthPulse,
    onUpdateHealth: (HealthPulse) -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
    val values = listOf(
        health.membership,
        health.leadership,
        health.program,
        health.advancement,
        health.renewalReadiness
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(164.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(160.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val maxR = size.minDimension * 0.42f

                fun pt(axisIdx: Int, score1to5: Float): Offset {
                    val angle = (-PI / 2.0) + (axisIdx * 2.0 * PI / 5.0)
                    val r = (score1to5.coerceIn(1f, 5f) / 5f) * maxR
                    return Offset(
                        x = cx + (r * cos(angle)).toFloat(),
                        y = cy + (r * sin(angle)).toFloat()
                    )
                }

                for (lvl in 1..5) {
                    val ringPath = Path()
                    for (i in 0 until 5) {
                        val p = pt(i, lvl.toFloat())
                        if (i == 0) ringPath.moveTo(p.x, p.y) else ringPath.lineTo(p.x, p.y)
                    }
                    ringPath.close()
                    drawPath(
                        path = ringPath,
                        color = gridColor,
                        style = Stroke(width = if (lvl == 5) 3f else 1.5f)
                    )
                }

                for (i in 0 until 5) {
                    val outer = pt(i, 5f)
                    drawLine(gridColor, Offset(cx, cy), outer, strokeWidth = 1.5f)
                }

                val dataPath = Path()
                values.forEachIndexed { idx, v ->
                    val p = pt(idx, v.toFloat())
                    if (idx == 0) dataPath.moveTo(p.x, p.y) else dataPath.lineTo(p.x, p.y)
                }
                dataPath.close()
                drawPath(path = dataPath, color = primaryColor.copy(alpha = 0.28f))
                drawPath(path = dataPath, color = primaryColor, style = Stroke(width = 4.5f))
                values.forEachIndexed { idx, v ->
                    drawCircle(primaryColor, radius = 6f, center = pt(idx, v.toFloat()))
                }
            }
        }

        listOf(
            Triple("Membership", health.membership) { v: Int -> onUpdateHealth(health.copy(membership = v)) },
            Triple("Leadership", health.leadership) { v: Int -> onUpdateHealth(health.copy(leadership = v)) },
            Triple("Program", health.program) { v: Int -> onUpdateHealth(health.copy(program = v)) },
            Triple("Advancement", health.advancement) { v: Int -> onUpdateHealth(health.copy(advancement = v)) },
            Triple("Renewal", health.renewalReadiness) { v: Int -> onUpdateHealth(health.copy(renewalReadiness = v)) }
        ).forEach { (label, score, setter) ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.width(86.dp)
                )
                Slider(
                    value = score.toFloat(),
                    onValueChange = { setter(it.roundToInt().coerceIn(1, 5)) },
                    valueRange = 1f..5f,
                    steps = 3,
                    modifier = Modifier
                        .weight(1f)
                        .height(28.dp)
                )
                Text(
                    "$score",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.width(20.dp)
                )
            }
        }
    }
}

private data class OfficialMetricColumnSpecKt(
    val key: String,
    val label: String,
    val shortLabel: String,
    val placeholder: String,
    val infoTooltip: String,
    val isRetention: Boolean = false
)

private val OFFICIAL_METRIC_COLUMN_SPECS_KT = listOf(
    OfficialMetricColumnSpecKt(
        key = "training",
        label = "Training",
        shortLabel = "Trn",
        placeholder = "e.g. 85%",
        infoTooltip = "Percentage of direct-contact / Key-3 adult leaders who have completed position-specific training in my.scouting."
    ),
    OfficialMetricColumnSpecKt(
        key = "size",
        label = "Size",
        shortLabel = "Size",
        placeholder = "e.g. 24",
        infoTooltip = "Total active registered youth membership count on the official my.scouting roster (aggregate count only — zero youth PII)."
    ),
    OfficialMetricColumnSpecKt(
        key = "growth",
        label = "Growth",
        shortLabel = "Grw",
        placeholder = "e.g. +12%",
        infoTooltip = "Net youth membership growth compared to prior year or baseline in my.scouting Unit Metrics."
    ),
    OfficialMetricColumnSpecKt(
        key = "advancementsLeadership",
        label = "Advancements / Leadership",
        shortLabel = "Adv/Ldr",
        placeholder = "e.g. 74%",
        infoTooltip = "Youth rank advancement pace and leadership depth recorded in Scouting America my.scouting Unit Metrics."
    ),
    OfficialMetricColumnSpecKt(
        key = "outdoorSuperActivity",
        label = "Outdoor / Super Activity",
        shortLabel = "Out/Sup",
        placeholder = "e.g. Yes / 80%",
        infoTooltip = "Outdoor camping / activity participation and annual Super Activity or long-term camp indicator in my.scouting."
    ),
    OfficialMetricColumnSpecKt(
        key = "retention",
        label = "Retention",
        shortLabel = "Retention",
        placeholder = "e.g. 88%",
        infoTooltip = "Youth membership retention rate across renewal cycles in my.scouting Commissioner Tools.",
        isRetention = true
    )
)

@Composable
fun UnitMetricsCompletionPill(unit: FrontierUnit) {
    val m = unit.unitMetrics
    val count = m.enteredCount
    if (count == 0) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHighest
        ) {
            Text(
                text = "Metrics —",
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    } else {
        val label = if (m.retention.isNotBlank()) {
            "Ret ${m.retention.trim()} ($count/6)"
        } else {
            "Metrics $count/6"
        }
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color(0xFF003F87).copy(alpha = 0.36f),
            modifier = Modifier.border(1.dp, Color(0xFF60A5FA).copy(alpha = 0.45f), RoundedCornerShape(999.dp))
        ) {
            Text(
                text = label,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFFDBEAFE),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
fun OfficialMyScoutingUnitMetricsEditor(
    unit: FrontierUnit,
    onSaveUnit: (FrontierUnit) -> Unit,
    onToast: (String) -> Unit,
    onOpenQuickSetup: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val metrics = unit.unitMetrics
    val enteredCount = metrics.enteredCount
    val history = remember(unit.unitMetricsHistory) {
        unit.unitMetricsHistory.sortedByDescending { it.recordedDate }
    }
    val deltas = remember(unit.unitMetrics, unit.unitMetricsHistory) {
        com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic.computeUnitMetricDeltas(unit)
    }

    var activeTooltipKey by remember(unit.id) { mutableStateOf<String?>(null) }
    var showPasteBox by remember(unit.id) { mutableStateOf(false) }
    var pasteDraft by remember(unit.id) { mutableStateOf("") }
    var showHistoryList by remember(unit.id) { mutableStateOf(false) }

    val parsedPreview = remember(pasteDraft) {
        com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic.parsePastedMyScoutingMetrics(pasteDraft)
    }

    fun valueForKey(key: String): String = when (key) {
        "training" -> metrics.training
        "size" -> metrics.size
        "growth" -> metrics.growth
        "advancementsLeadership" -> metrics.advancementsLeadership
        "outdoorSuperActivity" -> metrics.outdoorSuperActivity
        "retention" -> metrics.retention
        else -> ""
    }

    fun syncYouthCountFromSize(target: FrontierUnit, rawSize: String): FrontierUnit {
        val trimmed = rawSize.trim()
        if (trimmed.isEmpty()) return target.copy(youthMemberCount = 0)
        val parsed = trimmed.toIntOrNull()
        return if (parsed != null && parsed >= 0) target.copy(youthMemberCount = parsed) else target
    }

    fun updateField(key: String, rawValue: String) {
        val nextMetrics = when (key) {
            "training" -> metrics.copy(training = rawValue)
            "size" -> metrics.copy(size = rawValue)
            "growth" -> metrics.copy(growth = rawValue)
            "advancementsLeadership" -> metrics.copy(advancementsLeadership = rawValue)
            "outdoorSuperActivity" -> metrics.copy(outdoorSuperActivity = rawValue)
            "retention" -> metrics.copy(retention = rawValue)
            else -> metrics
        }
        var nextUnit = unit.copy(unitMetrics = nextMetrics)
        if (key == "size") {
            nextUnit = syncYouthCountFromSize(nextUnit, rawValue)
        }
        onSaveUnit(nextUnit)
    }

    fun applyParsedMetrics(andStampSnapshot: Boolean) {
        val (parsed, matchedCount) = parsedPreview
        if (matchedCount == 0) {
            onToast("Paste a row or Label: Value text from my.scouting first")
            return
        }
        val mergedMetrics = OfficialUnitMetricsKt(
            training = parsed.training.ifBlank { metrics.training },
            size = parsed.size.ifBlank { metrics.size },
            growth = parsed.growth.ifBlank { metrics.growth },
            advancementsLeadership = parsed.advancementsLeadership.ifBlank { metrics.advancementsLeadership },
            outdoorSuperActivity = parsed.outdoorSuperActivity.ifBlank { metrics.outdoorSuperActivity },
            retention = parsed.retention.ifBlank { metrics.retention }
        )
        var nextUnit = syncYouthCountFromSize(unit.copy(unitMetrics = mergedMetrics), mergedMetrics.size)
        if (andStampSnapshot) {
            nextUnit = nextUnit.copy(
                unitMetricsHistory = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic
                    .stampUnitMetricsSnapshot(nextUnit)
            )
        }
        onSaveUnit(nextUnit)
        pasteDraft = ""
        showPasteBox = false
        onToast(
            if (andStampSnapshot) "Parsed $matchedCount/6 my.scouting metrics & stamped dated snapshot"
            else "Parsed $matchedCount/6 my.scouting metrics for ${unit.name}"
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Column {
                Text(
                    text = "OFFICIAL MY.SCOUTING UNIT METRICS",
                    style = MaterialTheme.typography.labelSmall,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "${unit.name} · $enteredCount/6 Entered${if (history.isNotEmpty()) " · ${history.size} Snapshot(s)" else ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onOpenQuickSetup != null) {
                    SmallActionPill(
                        text = "60s Setup",
                        icon = Icons.Rounded.Tune,
                        containerColor = Gold400,
                        contentColor = Pine950,
                        onClick = onOpenQuickSetup
                    )
                }
                SmallActionPill(
                    text = if (showPasteBox) "Close Paste" else "1-Paste",
                    icon = Icons.Rounded.ContentPaste,
                    containerColor = if (showPasteBox) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = if (showPasteBox) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = { showPasteBox = !showPasteBox }
                )
                if (enteredCount > 0) {
                    SmallActionPill(
                        text = "Stamp",
                        icon = Icons.Rounded.History,
                        onClick = {
                            val nextHistory = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic
                                .stampUnitMetricsSnapshot(unit)
                            onSaveUnit(unit.copy(unitMetricsHistory = nextHistory))
                            onToast("Stamped dated my.scouting snapshot for ${unit.name}")
                        }
                    )
                }
                if (history.isNotEmpty()) {
                    SmallActionPill(
                        text = "History (${history.size})",
                        onClick = { showHistoryList = !showHistoryList }
                    )
                }
                SmallActionPill(
                    text = "Copy",
                    icon = Icons.Rounded.ContentCopy,
                    onClick = {
                        val txt = "${unit.name} — Official my.scouting Unit Metrics\n${metrics.oneLineSummary()}"
                        v300Copy(context, "${unit.name} Unit Metrics", txt)
                        onToast("Copied ${unit.name} my.scouting Unit Metrics")
                    }
                )
                if (enteredCount > 0) {
                    SmallActionPill(
                        text = "Clear",
                        onClick = {
                            onSaveUnit(
                                unit.copy(
                                    unitMetrics = OfficialUnitMetricsKt(),
                                    youthMemberCount = 0
                                )
                            )
                            onToast("Cleared ${unit.name} Unit Metrics")
                        }
                    )
                }
            }
        }

        if (showPasteBox) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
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
                        Text(
                            text = "1-PASTE MY.SCOUTING ROW OR STACKED BLOCK",
                            style = MaterialTheme.typography.labelSmall,
                            color = Gold400,
                            fontWeight = FontWeight.ExtraBold
                        )
                        SmallActionPill(
                            text = "Read Clipboard",
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clipText = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                                if (clipText.isNotBlank()) {
                                    pasteDraft = clipText
                                } else {
                                    onToast("Clipboard is empty")
                                }
                            }
                        )
                    }
                    OutlinedTextField(
                        value = pasteDraft,
                        onValueChange = { pasteDraft = it },
                        minLines = 2,
                        maxLines = 4,
                        label = { Text("Paste copied my.scouting table row or Label: Value text") },
                        placeholder = { Text("e.g. 78%\t24\t+12%\tYes\tYes\t88%") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (parsedPreview.second > 0) {
                        Text(
                            text = "Detected (${parsedPreview.second}/6): ${parsedPreview.first.oneLineSummary()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF34D399),
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { applyParsedMetrics(andStampSnapshot = true) },
                            enabled = parsedPreview.second > 0,
                            colors = ButtonDefaults.buttonColors(containerColor = Gold400, contentColor = Pine950),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Apply & Stamp", fontWeight = FontWeight.ExtraBold)
                        }
                        OutlinedButton(
                            onClick = { applyParsedMetrics(andStampSnapshot = false) },
                            enabled = parsedPreview.second > 0
                        ) {
                            Text("Apply Only")
                        }
                    }
                }
            }
        }

        // Authentic 6-Column my.scouting Commissioner Tools Strip (5 white columns + royal-blue #003F87 Retention + real delta arrows)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(14.dp))
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OFFICIAL_METRIC_COLUMN_SPECS_KT.forEachIndexed { index, spec ->
                    val cellBg = if (spec.isRetention) Color(0xFF003F87) else Color.White
                    val titleFg = if (spec.isRetention) Color.White else Color(0xFF334155)
                    val valueFg = if (spec.isRetention) Color.White else Color(0xFF0F172A)
                    val displayVal = metrics.cellOrDash(valueForKey(spec.key))
                    val delta = deltas[spec.key]
                    if (index > 0 && !spec.isRetention) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(76.dp)
                                .background(Color(0xFFE2E8F0))
                        )
                    }
                    Column(
                        modifier = Modifier
                            .width(if (spec.label.length > 14) 144.dp else 100.dp)
                            .background(cellBg)
                            .clickable {
                                activeTooltipKey = if (activeTooltipKey == spec.key) null else spec.key
                            }
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = spec.label,
                                fontSize = 11.sp,
                                fontWeight = if (spec.isRetention) FontWeight.Bold else FontWeight.Medium,
                                color = titleFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!spec.isRetention) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .border(1.dp, Color(0xFF64748B), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "i",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF475569)
                                    )
                                }
                            }
                        }
                        Text(
                            text = displayVal,
                            fontSize = 14.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (displayVal == "—") {
                                if (spec.isRetention) Color.White.copy(alpha = 0.7f) else Color(0xFF94A3B8)
                            } else valueFg
                        )
                        if (delta != null) {
                            val pillBg = when (delta.direction) {
                                "up" -> if (spec.isRetention) Color(0xFF065F46) else Color(0xFFDCFCE7)
                                "down" -> if (spec.isRetention) Color(0xFF991B1B) else Color(0xFFFEE2E2)
                                "changed" -> if (spec.isRetention) Color(0xFF92400E) else Color(0xFFFEF3C7)
                                else -> if (spec.isRetention) Color.White.copy(alpha = 0.18f) else Color(0xFFF1F5F9)
                            }
                            val pillFg = when (delta.direction) {
                                "up" -> if (spec.isRetention) Color(0xFFA7F3D0) else Color(0xFF166534)
                                "down" -> if (spec.isRetention) Color(0xFFFECACA) else Color(0xFF991B1B)
                                "changed" -> if (spec.isRetention) Color(0xFFFDE68A) else Color(0xFF92400E)
                                else -> if (spec.isRetention) Color.White else Color(0xFF475569)
                            }
                            Surface(
                                shape = CircleShape,
                                color = pillBg
                            ) {
                                Text(
                                    text = delta.deltaLabel,
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = pillFg,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showHistoryList && history.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "DATED MY.SCOUTING SNAPSHOTS (${history.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = Gold400,
                        fontWeight = FontWeight.ExtraBold
                    )
                    history.forEach { snap ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = snap.recordedDate + if (snap.note.isNotBlank()) " · ${snap.note}" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = snap.metrics.compactSummary(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = {
                                    onSaveUnit(
                                        unit.copy(
                                            unitMetricsHistory = unit.unitMetricsHistory.filterNot { it.id == snap.id }
                                        )
                                    )
                                    onToast("Removed snapshot ${snap.recordedDate}")
                                }
                            ) {
                                Text("✕", color = Color(0xFFFCA5A5), fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }

        val activeSpec = OFFICIAL_METRIC_COLUMN_SPECS_KT.firstOrNull { it.key == activeTooltipKey }
        if (activeSpec != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${activeSpec.label}: ${activeSpec.infoTooltip}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { activeTooltipKey = null }) {
                        Text("Close")
                    }
                }
            }
        }

        // 6 Editable Inputs (2 columns × 3 rows)
        OFFICIAL_METRIC_COLUMN_SPECS_KT.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { spec ->
                    OutlinedTextField(
                        value = valueForKey(spec.key),
                        onValueChange = { updateField(spec.key, it) },
                        singleLine = true,
                        label = {
                            Text(
                                text = spec.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        placeholder = { Text(spec.placeholder) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

// ============================================================================
// 4. ALLTRAILS-STYLE PHOTOGRAPHIC UNIT TRAIL CARD
// ============================================================================
fun unitOutdoorPhotoRes(unitId: String, unitType: String): Int = when (unitId) {
    "pack-307" -> R.drawable.photo_trail_bridge
    "pack-333" -> R.drawable.photo_pinewood_track
    "pack-358" -> R.drawable.photo_frontier_ridge
    "troop-358" -> R.drawable.photo_blue_mountain_vista
    "pack-585" -> R.drawable.photo_oley_covered_bridge
    "troop-585" -> R.drawable.photo_klondike_sled
    else -> if (unitType == "Pack") R.drawable.photo_pinewood_track else R.drawable.photo_hmsr_camp
}

@Composable
fun SwipeableCompactUnitRow(
    unit: FrontierUnit,
    daysSince: Long?,
    annualCount: Int,
    selected: Boolean,
    onSelect: () -> Unit,
    onLogVisit: () -> Unit,
    onOpenMaps: () -> Unit,
    customPhotoValue: String? = null,
    onOpenCoverPicker: (() -> Unit)? = null
) {
    val tap = rememberHapticTap()
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }

    val statusText = when {
        daysSince == null -> "Ready for first visit"
        daysSince == 0L -> "Visited today"
        daysSince == 1L -> "Visited yesterday"
        else -> "Visited ${daysSince}d ago"
    }
    val statusBg = when {
        daysSince == null -> Color(0xAD0B1712)
        daysSince >= 35L -> Color(0xCC5C1F1F)
        daysSince >= 25L -> Color(0xCC5A3C0B)
        else -> Color(0xCC124A2E)
    }
    val statusFg = when {
        daysSince == null -> Color(0xFFE6F0EA)
        daysSince >= 35L -> Color(0xFFFECACA)
        daysSince >= 25L -> Color(0xFFFDE68A)
        else -> Color(0xFFA7F3D0)
    }

    val cleanNight = FieldhouseSeedAndCodec.cleanMeetingNight(unit.meetingNight)
        .takeUnless { it.equals("Meeting night TBD", ignoreCase = true) || it.equals("TBD", ignoreCase = true) }
        .orEmpty()
    val cleanVenue = unit.meetingLocation.trim()
        .takeUnless { it.equals("TBD", ignoreCase = true) || it.equals("Location TBD", ignoreCase = true) }
        .orEmpty()
    val subtitleLine = listOf(cleanNight, cleanVenue).filter { it.isNotBlank() }.joinToString(" · ")
        .ifBlank { "Tap to add meeting night & key leaders" }
    val hasVenue = cleanVenue.isNotBlank() || unit.meetingAddress.isNotBlank()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
    ) {
        if (dragOffsetPx != 0f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        if (dragOffsetPx > 0f) Color(0xFF14532D) else Color(0xFF78350F)
                    )
                    .padding(horizontal = 22.dp),
                contentAlignment = if (dragOffsetPx > 0f) Alignment.CenterStart else Alignment.CenterEnd
            ) {
                Text(
                    text = if (dragOffsetPx > 0f) "+ Log Visit" else "Directions ↗",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(dragOffsetPx.roundToInt(), 0) }
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(24.dp)
                )
                .pointerInput(unit.id) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (dragOffsetPx > 140f) {
                                tap()
                                onLogVisit()
                            } else if (dragOffsetPx < -140f) {
                                tap()
                                onOpenMaps()
                            }
                            dragOffsetPx = 0f
                        },
                        onDragCancel = { dragOffsetPx = 0f },
                        onHorizontalDrag = { _, dragAmount ->
                            dragOffsetPx = (dragOffsetPx + dragAmount).coerceIn(-210f, 210f)
                        }
                    )
                }
                .clickable {
                    tap()
                    onSelect()
                }
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Edge-to-edge AllTrails Outdoor Photo Cover
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                ) {
                    CoverPhotoBackgroundImage(
                        storedValue = customPhotoValue,
                        fallbackResId = unitOutdoorPhotoRes(unit.id, unit.unitType),
                        contentDescription = unit.name,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0x1F06100B),
                                        Color(0x1406100B),
                                        Color(0x9906100B)
                                    )
                                )
                            )
                    )
                    if (onOpenCoverPicker != null) {
                        ChangeCoverGlassButton(
                            onClick = onOpenCoverPicker,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0x9E0B1712)
                        ) {
                            Text(
                                text = if (unit.unitType == "Pack") "Cub Scout Pack" else "Scouts BSA Troop",
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = statusBg
                        ) {
                            Text(
                                text = statusText,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = statusFg,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Spacious Airy Card Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = unit.name,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Text(
                                text = "$annualCount of ${unit.annualTargetContacts} visits",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = subtitleLine,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                tap()
                                onLogVisit()
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "+ Log Visit",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        FilledTonalButton(
                            onClick = {
                                tap()
                                if (hasVenue) onOpenMaps() else onSelect()
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = if (hasVenue) "Directions" else "Open Unit",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 5. FOCUSED 4-TAB UNIT DOSSIER (BOTTOM SHEET ON PHONE, RIGHT PANE ON TABLET)
// ============================================================================
@Composable
fun UnitDossierContent(
    unit: FrontierUnit,
    logs: List<UnitContactEntry>,
    daysSince: Long?,
    state: FieldhouseState,
    onUpdateState: (FieldhouseState) -> Unit,
    onOpenContactLogger: (String, ContactPrefillKt?) -> Unit,
    onOpenQrSheet: (AndroidQrSheetPayload) -> Unit,
    onScheduleVisit: (FrontierUnit) -> Unit,
    onToast: (String) -> Unit,
    onOpenQuickSetup: (() -> Unit)? = null,
    onOpenParkingLotPrep: (() -> Unit)? = null,
    onEditContact: ((UnitContactEntry) -> Unit)? = null,
    onDeleteContact: ((String) -> Unit)? = null,
    hideBanner: Boolean = false
) {
    val context = LocalContext.current
    var dossierTab by remember(unit.id) { mutableStateOf("pulse") }
    var editingRoster by remember(unit.id) { mutableStateOf(false) }
    var editingCoaching by remember(unit.id) { mutableStateOf(false) }

    val namedLeaders = remember(unit.leaders) {
        unit.leaders.filter { !FieldhouseSeedAndCodec.isUnassignedLeaderName(it.name) }
    }
    val openSlots = remember(unit.leaders) {
        unit.leaders.filter { FieldhouseSeedAndCodec.isUnassignedLeaderName(it.name) }
    }

    fun saveUnit(updated: FrontierUnit) {
        val stamped = updated.copy(updatedAt = Instant.now().toString())
        onUpdateState(
            state.copy(units = state.units.map { if (it.id == unit.id) stamped else it })
        )
    }

    fun openDetailedAssessment() {
        val txt = FieldhouseCoachingAndReport.buildDetailedUnitAssessmentText(
            unit = unit,
            annualContacts = logs.size,
            profile = state.profileOverride
        )
        v300Copy(context, "${unit.name} Assessment", txt)
        onOpenQrSheet(
            AndroidQrSheetPayload(
                isReport = true,
                title = "${unit.name} — 30/60/90 Assessment",
                subtitle = "${unit.charteredOrg.ifBlank { "Charter Partner TBD" }} • ${state.profileOverride.name}",
                qrText = "${unit.name} Assessment (${logs.size}/${unit.annualTargetContacts})",
                fullText = txt
            )
        )
        onToast("Generated ${unit.name} Detailed Assessment")
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (!hideBanner) {
            PhotographicCardBanner(
                photoResId = unitOutdoorPhotoRes(unit.id, unit.unitType),
                badge = daysSince?.let { "Visited ${it}d ago · ${logs.size}/${unit.annualTargetContacts} visits" } ?: "First visit · ${logs.size}/${unit.annualTargetContacts} visits",
                title = unit.name,
                subtitle = "${FieldhouseSeedAndCodec.cleanMeetingNight(unit.meetingNight)} · ${unit.meetingLocation.ifBlank { "Tap Roster to add venue" }}",
                height = 168.dp,
                trailing = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        SmallActionPill(
                            text = "+ Log",
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            onClick = { onOpenContactLogger(unit.id, null) }
                        )
                        ActionOverflowMenuButton(
                            options = buildList {
                                if (onOpenParkingLotPrep != null) {
                                    add(
                                        OverflowMenuOption("Parking-Lot Visit Prep Card", Icons.Rounded.AutoAwesome) {
                                            onOpenParkingLotPrep()
                                        }
                                    )
                                }
                                if (onOpenQuickSetup != null) {
                                    add(
                                        OverflowMenuOption("60-Second Guided Unit Setup", Icons.Rounded.Tune) {
                                            onOpenQuickSetup()
                                        }
                                    )
                                }
                                add(
                                    OverflowMenuOption("Navigate in Google Maps", Icons.Rounded.NearMe) {
                                        FieldhouseCoachingAndReport.openGoogleMapsNavigation(
                                            context,
                                            unit.meetingAddress.ifBlank { unit.meetingLocation }
                                        )
                                    }
                                )
                                if (unit.pairedGroup != null) {
                                    add(
                                        OverflowMenuOption(
                                            "Log Paired ${unit.pairedGroup} Visit",
                                            Icons.Rounded.Layers
                                        ) {
                                            onOpenContactLogger("paired-${unit.pairedGroup}", null)
                                        }
                                    )
                                }
                                add(
                                    OverflowMenuOption(
                                        "Detailed Assessment & 30/60/90 Plan",
                                        Icons.Rounded.AssignmentTurnedIn
                                    ) {
                                        openDetailedAssessment()
                                    }
                                )
                                add(
                                    OverflowMenuOption("Schedule Visit on Calendar", Icons.Rounded.Event) {
                                        onScheduleVisit(unit)
                                    }
                                )
                                add(
                                    OverflowMenuOption("Edit Roster, Venue & COR", Icons.Rounded.Edit) {
                                        dossierTab = "roster"
                                        editingRoster = true
                                    }
                                )
                            }
                        )
                    }
                }
            )
        }

        SegmentedSubViewBar(
            items = listOf(
                "pulse" to "Unit Metrics (${unit.unitMetrics.enteredCount}/6)",
                "roster" to "Roster (${namedLeaders.size})",
                "coaching" to "Coaching",
                "logs" to "Logs (${logs.size})"
            ),
            selectedId = dossierTab,
            onSelect = { dossierTab = it }
        )

        when (dossierTab) {
            "pulse" -> {
                TonalListTile {
                    OfficialMyScoutingUnitMetricsEditor(
                        unit = unit,
                        onSaveUnit = ::saveUnit,
                        onToast = onToast,
                        onOpenQuickSetup = onOpenQuickSetup
                    )
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SmallActionPill(
                        text = if (unit.calendarShared) "✓ Calendar Shared" else "Calendar Pending",
                        containerColor = if (unit.calendarShared) Color(0xFF14532D) else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (unit.calendarShared) Color(0xFF86EFAC) else MaterialTheme.colorScheme.onSurface,
                        onClick = { saveUnit(unit.copy(calendarShared = !unit.calendarShared)) }
                    )
                    SmallActionPill(
                        text = if (unit.budgetPlanReady) "✓ Budget Ready" else "Budget Review",
                        containerColor = if (unit.budgetPlanReady) Color(0xFF14532D) else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (unit.budgetPlanReady) Color(0xFF86EFAC) else MaterialTheme.colorScheme.onSurface,
                        onClick = { saveUnit(unit.copy(budgetPlanReady = !unit.budgetPlanReady)) }
                    )
                    SmallActionPill(
                        text = "30/60/90 Assessment",
                        onClick = ::openDetailedAssessment
                    )
                }
            }

            "roster" -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        unit.charteredOrg,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SmallActionPill(
                            text = "Welcome Kit",
                            icon = Icons.Rounded.ContentCopy,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            onClick = {
                                val kit = com.chadgeist.frontierfieldhouse.util.FieldhouseV310Logic
                                    .buildKey3WelcomeKitText(
                                        unit = unit,
                                        roundtableDate = state.roundtable.nextMeetingDate,
                                        roundtableLocation = state.roundtable.location,
                                        profile = state.profileOverride
                                    )
                                v300Copy(context, "${unit.name} Key 3 Welcome Kit", kit)
                                onToast("Copied ${unit.name} Key 3 Welcome Kit!")
                            }
                        )
                        SmallActionPill(
                            text = if (editingRoster) "Done" else "Edit",
                            onClick = { editingRoster = !editingRoster }
                        )
                    }
                }

                if (!editingRoster) {
                    namedLeaders.forEach { ldr ->
                        TonalListTile {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    FieldhouseSeedAndCodec.cleanLeaderRole(ldr.role),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    ldr.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SmallActionPill(
                                    text = if (ldr.yptCurrent) "✓ YPT Current" else "YPT Check",
                                    containerColor = if (ldr.yptCurrent) Color(0xFF14532D) else Color(0xFF7F1D1D),
                                    contentColor = Color.White,
                                    onClick = {
                                        saveUnit(unit.copy(leaders = unit.leaders.map {
                                            if (it.id == ldr.id) it.copy(yptCurrent = !it.yptCurrent) else it
                                        }))
                                    }
                                )
                                SmallActionPill(
                                    text = if (ldr.positionTrained) "✓ Position Trained" else "Pos Modules",
                                    containerColor = if (ldr.positionTrained) Color(0xFF14532D) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = if (ldr.positionTrained) Color(0xFF86EFAC) else MaterialTheme.colorScheme.onSurface,
                                    onClick = {
                                        saveUnit(unit.copy(leaders = unit.leaders.map {
                                            if (it.id == ldr.id) it.copy(positionTrained = !it.positionTrained) else it
                                        }))
                                    }
                                )
                                SmallActionPill(
                                    text = if (ldr.hazardousWeatherTrained) "✓ Weather SCO_800" else "Weather",
                                    containerColor = if (ldr.hazardousWeatherTrained) Color(0xFF14532D) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = if (ldr.hazardousWeatherTrained) Color(0xFF86EFAC) else MaterialTheme.colorScheme.onSurface,
                                    onClick = {
                                        saveUnit(unit.copy(leaders = unit.leaders.map {
                                            if (it.id == ldr.id) it.copy(hazardousWeatherTrained = !it.hazardousWeatherTrained) else it
                                        }))
                                    }
                                )
                            }
                            AdultLeaderContactDockCompose(
                                unit = unit,
                                leader = ldr,
                                commissionerName = state.profileOverride.name,
                                onToast = onToast
                            )
                        }
                    }

                    if (openSlots.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            openSlots.forEach { slot ->
                                OutlinedButton(
                                    onClick = { editingRoster = true },
                                    shape = CircleShape
                                ) {
                                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "Assign ${FieldhouseSeedAndCodec.cleanLeaderRole(slot.role)}",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }

                    TonalListTile {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Charter Rep (COR)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = unit.corName.ifBlank { "+ Set COR" },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = if (unit.corName.isBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.clickable { editingRoster = true }
                            )
                        }
                        if (unit.youthMemberCount > 0 || unit.charterExpiresOn.isNotBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                if (unit.youthMemberCount > 0) {
                                    Text(
                                        "Registered Youth (Agg): ${unit.youthMemberCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (unit.charterExpiresOn.isNotBlank()) {
                                    Text(
                                        "Renewal: ${unit.charterExpiresOn}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ModernTextField(
                            value = unit.meetingNight,
                            onValueChange = { saveUnit(unit.copy(meetingNight = it)) },
                            label = "Meeting Night",
                            modifier = Modifier.fillMaxWidth()
                        )
                        ModernTextField(
                            value = unit.meetingLocation,
                            onValueChange = { saveUnit(unit.copy(meetingLocation = it)) },
                            label = "Meeting Venue",
                            modifier = Modifier.fillMaxWidth()
                        )
                        ModernTextField(
                            value = unit.meetingAddress,
                            onValueChange = { saveUnit(unit.copy(meetingAddress = it)) },
                            label = "Street Address",
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ModernTextField(
                                value = unit.corName,
                                onValueChange = { saveUnit(unit.copy(corName = it)) },
                                label = "COR Name",
                                modifier = Modifier.weight(0.58f)
                            )
                            ModernTextField(
                                value = unit.lastCorCheckIn,
                                onValueChange = { saveUnit(unit.copy(lastCorCheckIn = it)) },
                                label = "COR Date",
                                modifier = Modifier.weight(0.42f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ModernTextField(
                                value = unit.charterExpiresOn,
                                onValueChange = { saveUnit(unit.copy(charterExpiresOn = it)) },
                                label = "Renewal YYYY-MM-DD",
                                modifier = Modifier.weight(0.55f)
                            )
                            ModernTextField(
                                value = if (unit.youthMemberCount > 0) unit.youthMemberCount.toString() else "",
                                onValueChange = { v ->
                                    saveUnit(unit.copy(youthMemberCount = v.toIntOrNull()?.coerceAtLeast(0) ?: 0))
                                },
                                label = "Youth Count (Agg)",
                                modifier = Modifier.weight(0.45f)
                            )
                        }
                        unit.leaders.forEach { ldr ->
                            TonalListTile {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ModernTextField(
                                        value = ldr.role,
                                        onValueChange = { r ->
                                            saveUnit(unit.copy(leaders = unit.leaders.map { if (it.id == ldr.id) it.copy(role = r) else it }))
                                        },
                                        label = "Role",
                                        modifier = Modifier.weight(0.42f)
                                    )
                                    ModernTextField(
                                        value = ldr.name,
                                        onValueChange = { n ->
                                            saveUnit(unit.copy(leaders = unit.leaders.map { if (it.id == ldr.id) it.copy(name = n) else it }))
                                        },
                                        label = "Leader Name",
                                        modifier = Modifier.weight(0.58f)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ModernTextField(
                                        value = ldr.phone,
                                        onValueChange = { ph ->
                                            saveUnit(unit.copy(leaders = unit.leaders.map { if (it.id == ldr.id) it.copy(phone = ph) else it }))
                                        },
                                        label = "Mobile",
                                        modifier = Modifier.weight(0.5f)
                                    )
                                    ModernTextField(
                                        value = ldr.yptExpiresOn,
                                        onValueChange = { yp ->
                                            saveUnit(unit.copy(leaders = unit.leaders.map { if (it.id == ldr.id) it.copy(yptExpiresOn = yp) else it }))
                                        },
                                        label = "YPT YYYY-MM-DD",
                                        modifier = Modifier.weight(0.5f)
                                    )
                                }
                                ModernTextField(
                                    value = ldr.email,
                                    onValueChange = { em ->
                                        saveUnit(unit.copy(leaders = unit.leaders.map { if (it.id == ldr.id) it.copy(email = em) else it }))
                                    },
                                    label = "Adult Email",
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            "coaching" -> {
                TonalListTile {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "PRIVATE COACHING FOCUS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (!state.privacyBlurMode) {
                            SmallActionPill(
                                text = if (editingCoaching) "Done" else "Edit",
                                onClick = { editingCoaching = !editingCoaching }
                            )
                        }
                    }
                    if (state.privacyBlurMode) {
                        Text(
                            com.chadgeist.frontierfieldhouse.util.FieldhouseV310Logic.maskConfidentialText(
                                unit.confidentialCoachingNote,
                                true
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (editingCoaching) {
                        ModernTextField(
                            value = unit.confidentialCoachingNote,
                            onValueChange = { saveUnit(unit.copy(confidentialCoachingNote = it)) },
                            label = "Private Coaching Focus",
                            singleLine = false,
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            unit.confidentialCoachingNote.ifBlank { "Tap Edit to add private coaching focus" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                FieldhouseCoachingAndReport.PLAYBOOKS.forEach { pb ->
                    TonalListTile {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    pb.badge.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(pb.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.ExtraBold)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SmallActionPill(
                                    text = "Use Goal",
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    onClick = {
                                        onOpenContactLogger(
                                            unit.id,
                                            ContactPrefillKt(pb.strengthsPrompt, pb.goalPrompt, pb.followUpPrompt)
                                        )
                                    }
                                )
                                ActionOverflowMenuButton(
                                    options = listOf(
                                        OverflowMenuOption("Share Supportive Note", Icons.Rounded.Share) {
                                            v300Share(context, "${unit.name} — ${pb.title}", pb.buildLeaderNote(unit))
                                        }
                                    )
                                )
                            }
                        }
                        Text(
                            pb.goalPrompt,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            "logs" -> {
                if (logs.isEmpty()) {
                    TonalListTile {
                        Text("No logged contacts yet.", style = MaterialTheme.typography.bodySmall)
                    }
                } else {
                    logs.forEach { log ->
                        TonalListTile {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${log.contactDate} · ${log.contactFormat}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SmallActionPill(
                                        text = if (log.syncedToMyScouting) "✓ Synced" else "Queue",
                                        onClick = {
                                            onUpdateState(
                                                state.copy(
                                                    contacts = state.contacts.map {
                                                        if (it.id == log.id) it.copy(
                                                            syncedToMyScouting = !it.syncedToMyScouting,
                                                            updatedAt = Instant.now().toString()
                                                        ) else it
                                                    }
                                                )
                                            )
                                        }
                                    )
                                    if (onEditContact != null) {
                                        SmallActionPill(
                                            text = "Edit",
                                            onClick = { onEditContact(log) }
                                        )
                                    }
                                    if (onDeleteContact != null) {
                                        SmallActionPill(
                                            text = "✕",
                                            contentColor = Color(0xFFFCA5A5),
                                            onClick = { onDeleteContact(log.id) }
                                        )
                                    }
                                    SmallActionPill(
                                        text = "Copy",
                                        onClick = {
                                            val txt = FieldhouseDomainLogic.formatForCommissionerTools(
                                                log.unitName,
                                                log.contactDate,
                                                log.contactFormat,
                                                log.leadersSpokenWith,
                                                log.strengthsObserved,
                                                log.collaborativeGoals,
                                                log.followUpAction,
                                                log.followUpDueDate
                                            )
                                            v300Copy(context, "Commissioner Contact", txt)
                                            onToast("Copied ${log.unitName} log")
                                        }
                                    )
                                }
                            }
                            Text("With: ${log.leadersSpokenWith}", style = MaterialTheme.typography.bodySmall)
                            Text(
                                com.chadgeist.frontierfieldhouse.util.FieldhouseV310Logic.maskConfidentialText(
                                    log.collaborativeGoals,
                                    state.privacyBlurMode
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 6. CONTEXT-AWARE ROLE FOCUS LENS STRIP & TODAY COCKPIT
// ============================================================================
@Composable
fun FocusLensStripAndCockpit(
    focusLens: String,
    state: FieldhouseState,
    isCampfire: Boolean,
    showLensBar: Boolean = true,
    onSelectLens: (String) -> Unit,
    onNavigateTab: (FieldhouseTab) -> Unit,
    onOpenContactLogger: (String) -> Unit,
    onTriggerThunderReset: () -> Unit,
    onOpenRedLantern: () -> Unit,
    onOpenQrScanner: () -> Unit
) {
    if (!showLensBar && focusLens == "all") return

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (showLensBar) {
            SegmentedSubViewBar(
                items = listOf(
                    "all" to "All Roles",
                    "commissioner" to "Commissioner",
                    "roundtable" to "Roundtable",
                    "campout" to "Campout"
                ),
                selectedId = focusLens,
                onSelect = onSelectLens
            )
        }

        when (focusLens) {
            "campout" -> {
                val holdMs = state.fieldSafety.lastThunderEpochMs?.let {
                    (30L * 60_000L - (System.currentTimeMillis() - it)).coerceAtLeast(0L)
                } ?: 0L
                val holdMin = (holdMs + 59_999L) / 60_000L
                ExpressiveHeroCard(isCampfire = isCampfire) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "CAMPOUT / TRAIL FOCUS",
                                style = MaterialTheme.typography.labelSmall,
                                color = Gold400,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                state.outingCalculator.outingName,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SmallActionPill(
                                text = if (holdMs > 0L) "Hold ${holdMin}m" else "⚡ 30m Hold",
                                containerColor = Gold400,
                                contentColor = Pine950,
                                onClick = onTriggerThunderReset
                            )
                            SmallActionPill(
                                text = "Red Light",
                                containerColor = Color(0xFF450A0A),
                                contentColor = Color(0xFFFECACA),
                                onClick = onOpenRedLantern
                            )
                        }
                    }
                }
            }

            "commissioner" -> {
                val dueUnits = state.units.filter { u ->
                    val latest = state.contacts.filter { it.unitId == u.id }.maxByOrNull { it.contactDate }?.contactDate
                    val d = FieldhouseDomainLogic.daysSinceContact(latest)
                    d == null || d >= 25L
                }
                ExpressiveHeroCard(isCampfire = isCampfire) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "COMMISSIONER FOCUS",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF86EFAC),
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                if (dueUnits.isEmpty()) "All 6 Units Current (<25d)"
                                else "${dueUnits.size} Unit(s) Due: ${dueUnits.joinToString { it.number }}",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SmallActionPill(
                                text = "+ 358",
                                containerColor = Color.White.copy(alpha = 0.16f),
                                contentColor = Color.White,
                                onClick = { onOpenContactLogger("paired-358") }
                            )
                            SmallActionPill(
                                text = "+ 585",
                                containerColor = Color.White.copy(alpha = 0.16f),
                                contentColor = Color.White,
                                onClick = { onOpenContactLogger("paired-585") }
                            )
                        }
                    }
                }
            }

            "roundtable" -> {
                ExpressiveHeroCard(isCampfire = isCampfire) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "2ND WEDNESDAY FOCUS",
                                style = MaterialTheme.typography.labelSmall,
                                color = Gold400,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                "${state.roundtable.nextMeetingDate} · 6:15 Staff / 7:00 RT",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        SmallActionPill(
                            text = "Scan QR",
                            icon = Icons.Rounded.QrCodeScanner,
                            containerColor = Gold400,
                            contentColor = Pine950,
                            onClick = {
                                onNavigateTab(FieldhouseTab.ROUNDTABLE)
                                onOpenQrScanner()
                            }
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// 7. GLOBAL QUICK-JUMP SEARCH DIALOG & STATION QR SCANNER / TABULATOR DIALOG
// ============================================================================
@Composable
fun QuickJumpCommandDialog(
    isOpen: Boolean,
    state: FieldhouseState,
    onDismiss: () -> Unit,
    onSelectUnit: (String) -> Unit,
    onNavigateTab: (FieldhouseTab) -> Unit,
    onOpenContactLogger: (String) -> Unit,
    onTriggerThunderReset: () -> Unit,
    onOpenRedLantern: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onOpenMonthlyReport: () -> Unit
) {
    if (!isOpen) return
    var query by remember { mutableStateOf("") }

    data class JumpOption(val title: String, val sub: String, val onRun: () -> Unit)

    val allOptions = remember(state.units, state.policies) {
        buildList {
            add(JumpOption("Log Paired 358 Visit", "Pack 358 + Troop 358") { onOpenContactLogger("paired-358") })
            add(JumpOption("Log Paired 585 Visit", "Pack 585 + Troop 585") { onOpenContactLogger("paired-585") })
            add(JumpOption("Thunder Heard — Start 30:00 Hold", "GTSS 30-min shelter countdown") {
                onTriggerThunderReset()
                onNavigateTab(FieldhouseTab.TROOP_377)
            })
            add(JumpOption("Open Tent Red Map Lantern", "Zero-blue-light dimmable overlay") { onOpenRedLantern() })
            add(JumpOption("Scan Station Judge QR Code", "Import Klondike / First Aid station scores") { onOpenQrScanner() })
            add(JumpOption("Monthly Frontier District Report", "Executive summary for Andy & Abby") { onOpenMonthlyReport() })
            state.units.forEach { u ->
                add(JumpOption("${u.name} — Open Dossier", u.meetingNight) { onSelectUnit(u.id) })
            }
            state.policies.forEach { p ->
                add(JumpOption(p.title, p.effectiveBadge) { onNavigateTab(FieldhouseTab.POLICY_2027) })
            }
        }
    }

    val matches = remember(query, allOptions) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) allOptions.take(10)
        else allOptions.filter { "${it.title} ${it.sub}".lowercase().contains(q) }.take(12)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = { Text("Quick Jump", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModernTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = "Unit, 2027 rule, thunder timer, QR scan...",
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth()
                )
                matches.forEach { item ->
                    TonalListTile(
                        onClick = {
                            item.onRun()
                            onDismiss()
                        }
                    ) {
                        Text(item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        Text(item.sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun StationQrScannerImportDialog(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    onImportStation: (String, List<StationJudgeEntry>) -> Unit,
    onScanGearTag: ((String, String, String) -> Unit)? = null,
    onToast: (String) -> Unit
) {
    if (!isOpen) return
    val context = LocalContext.current
    var rawInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = { Text("Scan Station or Gear Crate QR", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Scan a Klondike Station Mayor QR (FFH1|STATION|...) or Troop 377 Chuckbox/Tent QR tag (FFH1|GEAR|...) with Pixel Camera / Google Lens, then tap Paste Clipboard.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallActionPill(
                        text = "Open Camera",
                        icon = Icons.Rounded.PhotoCamera,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        onClick = {
                            runCatching {
                                val cam = Intent("android.media.action.STILL_IMAGE_CAMERA").apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(cam)
                            }.onFailure {
                                onToast("Open Pixel Camera to scan QR, then tap Paste Clipboard")
                            }
                        }
                    )
                    SmallActionPill(
                        text = "Paste Clipboard",
                        icon = Icons.Rounded.ContentPaste,
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                            if (clip.isNotBlank()) {
                                rawInput = clip
                            } else {
                                onToast("Clipboard is empty")
                            }
                        }
                    )
                }
                ModernTextField(
                    value = rawInput,
                    onValueChange = { rawInput = it },
                    label = "FFH1|STATION|... or FFH1|GEAR|... payload",
                    singleLine = false,
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val gear = com.chadgeist.frontierfieldhouse.util.FieldhouseV340Logic
                        .parseScannedGearQr(rawInput)
                    if (gear != null && onScanGearTag != null) {
                        onScanGearTag(gear.id, gear.label, gear.category)
                        onDismiss()
                        return@Button
                    }
                    val parsed = FieldhouseSeedAndCodec.parseScannedStationQr(rawInput)
                    if (parsed != null) {
                        onImportStation(parsed.first, parsed.second)
                        onToast("Imported ${parsed.second.size} patrol(s) from ${parsed.first}")
                        onDismiss()
                    } else {
                        onToast("Paste a valid FFH1|STATION|... or FFH1|GEAR|... QR payload")
                    }
                },
                shape = CircleShape
            ) {
                Text("Process QR", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
