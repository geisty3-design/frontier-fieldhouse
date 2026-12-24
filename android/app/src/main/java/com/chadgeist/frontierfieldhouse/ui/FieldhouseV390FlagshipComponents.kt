package com.chadgeist.frontierfieldhouse.ui

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.chadgeist.frontierfieldhouse.R
import com.chadgeist.frontierfieldhouse.model.*
import com.chadgeist.frontierfieldhouse.ui.components.*
import com.chadgeist.frontierfieldhouse.ui.theme.Gold400
import com.chadgeist.frontierfieldhouse.ui.theme.Pine950
import com.chadgeist.frontierfieldhouse.util.FieldhouseV350Logic
import com.chadgeist.frontierfieldhouse.util.FieldhouseV360Logic
import com.chadgeist.frontierfieldhouse.util.FieldhouseV390FlagshipLogic
import java.io.File
import java.time.Instant
import java.time.LocalDate
import kotlin.math.hypot

private fun v390Copy(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun v390ReadClipboard(context: Context): String {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = cm.primaryClip ?: return ""
    if (clip.itemCount <= 0) return ""
    return clip.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
}

private fun v390SharePlainText(context: Context, subject: String, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(send, subject))
}

private fun v390ShareHtmlBrief(
    context: Context,
    brief: FieldhouseV390FlagshipLogic.ShareableVisualBriefKt,
    onToast: (String) -> Unit
) {
    runCatching {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val htmlFile = File(exportDir, brief.filename)
        htmlFile.writeText(brief.html)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            htmlFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/html"
            putExtra(Intent.EXTRA_SUBJECT, brief.title)
            putExtra(Intent.EXTRA_TEXT, brief.plainSummary)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, brief.title))
    }.onFailure {
        v390SharePlainText(context, brief.title, brief.plainSummary)
        onToast("Shared plain brief fallback")
    }
}

@Composable
private fun V390CounterRow(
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
            SmallActionPill(
                text = "+",
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                onClick = { onDelta(1) }
            )
        }
    }
}

// ============================================================================
// 1. HANDS-FREE "DRIVE-HOME VOICE DEBRIEF" -> STRUCTURED MY.SCOUTING LOG
// ============================================================================

@Composable
fun DriveHomeVoiceDebriefBentoCard(
    state: FieldhouseState,
    defaultUnitId: String = "pack-358",
    onUpdateV390: (FlagshipV390StateKt) -> Unit,
    onSaveVoiceEntries: (List<UnitContactEntry>) -> Unit,
    onOpenInContactLogger: (String, ContactPrefillKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val todayIso = remember { LocalDate.now().toString() }
    val v390 = state.flagshipV390
    var transcript by remember(v390.lastVoiceTranscript) {
        mutableStateOf(v390.lastVoiceTranscript)
    }
    var expanded by remember { mutableStateOf(v390.lastVoiceTranscript.isNotBlank()) }

    val parsed = remember(transcript, state.units, defaultUnitId, todayIso) {
        if (transcript.isBlank()) null
        else FieldhouseV390FlagshipLogic.parseVoiceDebriefToContactDraft(
            transcript = transcript,
            units = state.units,
            defaultUnitId = defaultUnitId,
            todayIso = todayIso
        )
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotBlank()) {
                val combined = if (transcript.isBlank()) spoken else "$transcript. $spoken"
                transcript = combined
                expanded = true
                onUpdateV390(v390.copy(lastVoiceTranscript = combined))
                onToast("Parsed drive-home voice debrief")
            }
        }
    }

    fun startVoiceDictation() {
        expanded = true
        runCatching {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(
                    RecognizerIntent.EXTRA_PROMPT,
                    "Speak unit visit debrief (e.g. Visited Pack & Troop 358, spoke with Terence & William...)"
                )
            }
            speechLauncher.launch(intent)
        }.onFailure {
            onToast("Pixel speech service unavailable — type or use Gboard mic below")
        }
    }

    BentoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "HANDS-FREE DRIVE-HOME VOICE DEBRIEF",
                    style = MaterialTheme.typography.labelSmall,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "Speak Once → Auto-Parsed my.scouting Log",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SmallActionPill(
                    text = "Dictate",
                    icon = Icons.Rounded.Mic,
                    containerColor = Gold400,
                    contentColor = Pine950,
                    onClick = ::startVoiceDictation
                )
                SmallActionPill(
                    text = if (expanded) "Hide" else "Type",
                    onClick = { expanded = !expanded }
                )
            }
        }

        if (expanded) {
            ModernTextField(
                value = transcript,
                onValueChange = { next ->
                    transcript = next
                    onUpdateV390(v390.copy(lastVoiceTranscript = next))
                },
                label = "Voice or Typed Visit Debrief (No Youth PII)",
                placeholder = "Visited Pack and Troop 358 tonight, spoke with Terence and William. Den energy strong; planning Blue & Gold crossover; follow up Friday with GTSS sheet.",
                singleLine = false,
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            if (parsed != null) {
                TonalListTile {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusCapsule(
                            text = "${parsed.unitDisplayLabel} · ${parsed.contactFormat}",
                            containerColor = Gold400,
                            contentColor = Pine950
                        )
                        Text(
                            text = "Due ${parsed.followUpDueDate}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = Gold400
                        )
                    }
                    Text(
                        text = "Leaders: ${parsed.leadersSpokenWith}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Strengths: ${parsed.strengthsObserved}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Goals: ${parsed.collaborativeGoals}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Follow-Up: ${parsed.followUpAction}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Gold400
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SmallActionPill(
                            text = "Save Log Now",
                            icon = Icons.Rounded.CheckCircle,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            onClick = {
                                val targetUnits = if (parsed.unitTarget.startsWith("paired-")) {
                                    val grp = parsed.unitTarget.removePrefix("paired-")
                                    state.units.filter { it.pairedGroup == grp }
                                } else {
                                    state.units.filter { it.id == parsed.unitTarget }
                                }.ifEmpty { listOf(state.units.first()) }

                                val nowIso = Instant.now().toString()
                                val entries = targetUnits.mapIndexed { idx, u ->
                                    UnitContactEntry(
                                        id = "cnt-voice-${System.currentTimeMillis()}-$idx",
                                        unitId = u.id,
                                        unitName = u.name,
                                        contactDate = todayIso,
                                        contactFormat = parsed.contactFormat,
                                        leadersSpokenWith = parsed.leadersSpokenWith,
                                        strengthsObserved = parsed.strengthsObserved,
                                        collaborativeGoals = parsed.collaborativeGoals,
                                        followUpAction = parsed.followUpAction,
                                        followUpDueDate = parsed.followUpDueDate,
                                        syncedToMyScouting = false,
                                        createdAt = nowIso,
                                        updatedAt = nowIso
                                    )
                                }
                                onSaveVoiceEntries(entries)
                                transcript = ""
                                onUpdateV390(v390.copy(lastVoiceTranscript = ""))
                            }
                        )
                        SmallActionPill(
                            text = "Edit in Logger",
                            onClick = {
                                onOpenInContactLogger(
                                    parsed.unitTarget,
                                    ContactPrefillKt(
                                        strengths = parsed.strengthsObserved,
                                        goals = parsed.collaborativeGoals,
                                        followUp = parsed.followUpAction
                                    )
                                )
                            }
                        )
                        SmallActionPill(
                            text = "Copy my.scouting",
                            icon = Icons.Rounded.ContentCopy,
                            onClick = {
                                val formatted = FieldhouseDomainLogic.formatForCommissionerTools(
                                    unitName = parsed.unitDisplayLabel,
                                    contactDate = todayIso,
                                    contactFormat = parsed.contactFormat,
                                    leadersSpokenWith = parsed.leadersSpokenWith,
                                    strengthsObserved = parsed.strengthsObserved,
                                    collaborativeGoals = parsed.collaborativeGoals,
                                    followUpAction = parsed.followUpAction,
                                    followUpDueDate = parsed.followUpDueDate
                                )
                                v390Copy(context, "Voice Commissioner Log", formatted)
                                onToast("Copied formatted my.scouting text")
                            }
                        )
                        SmallActionPill(
                            text = "Clear",
                            onClick = {
                                transcript = ""
                                onUpdateV390(v390.copy(lastVoiceTranscript = ""))
                            }
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// 2. COMMISSIONER EARLY-WARNING & UNIT MOMENTUM FORECASTING ENGINE
// ============================================================================

@Composable
fun UnitMomentumForecastBentoCard(
    state: FieldhouseState,
    onSelectUnit: (String) -> Unit,
    onLogUnit: (String) -> Unit
) {
    val todayIso = remember { LocalDate.now().toString() }
    val forecasts = remember(state.units, state.contacts, state.fieldOpsV370, todayIso) {
        FieldhouseV390FlagshipLogic.computeUnitMomentumForecasts(state, todayIso)
    }
    var showAllSix by remember { mutableStateOf(false) }
    val visible = if (showAllSix) forecasts else forecasts.take(3)

    BentoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "60-DAY EARLY-WARNING & MOMENTUM ENGINE",
                    style = MaterialTheme.typography.labelSmall,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "6-Unit Service Plan Forecast",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            SmallActionPill(
                text = if (showAllSix) "Top 3" else "All 6 Units",
                onClick = { showAllSix = !showAllSix }
            )
        }

        visible.forEach { item ->
            val (badgeBg, badgeFg) = when (item.band) {
                "priority-coaching" -> Color(0xFF7F1D1D) to Color(0xFFFECACA)
                "watch-60d" -> Color(0xFF78350F) to Color(0xFFFDE68A)
                "steady" -> Color(0xFF1E3A2F) to Color(0xFFA7F3D0)
                else -> Color(0xFF14532D) to Color(0xFF86EFAC)
            }

            TonalListTile(onClick = { onSelectUnit(item.unitId) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.unitName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    StatusCapsule(
                        text = "${item.score100}/100 · ${item.bandLabel}",
                        containerColor = badgeBg,
                        contentColor = badgeFg
                    )
                }
                Text(
                    text = item.signals.joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Next Move: ${item.recommendedServiceMove}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallActionPill(
                        text = "Open Dossier",
                        onClick = { onSelectUnit(item.unitId) }
                    )
                    SmallActionPill(
                        text = "+ Log Visit",
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        onClick = { onLogUnit(item.unitId) }
                    )
                }
            }
        }
    }
}

// ============================================================================
// 3. OFFLINE HMSR CAMPUS & KLONDIKE TACTICAL VECTOR MAP
// ============================================================================

@Composable
fun OfflineHmsrTacticalMapBentoCard(
    v390: FlagshipV390StateKt,
    onUpdateV390: (FlagshipV390StateKt) -> Unit,
    onOpenQrSheet: (AndroidQrSheetPayload) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val pins = v390.hmsrStationPins
    val activePin = pins.firstOrNull { it.id == v390.selectedMapPinId } ?: pins.firstOrNull()

    var liveGpsFix by remember { mutableStateOf<FieldWaypointKt?>(null) }
    var gpsBusy by remember { mutableStateOf(false) }
    var addingPin by remember { mutableStateOf(false) }
    var newPinTitle by remember { mutableStateOf("") }

    fun captureLivePosition() {
        gpsBusy = true
        FieldhouseV350Logic.captureHardwareGpsFix(context, "HMSR Live Position") { wp ->
            gpsBusy = false
            if (wp != null) {
                liveGpsFix = wp
                onToast("GPS locked on HMSR tactical grid (±${wp.accuracyMeters}m)")
            } else {
                onToast("Indoor / zero-signal fallback: using HMSR Parade Field reference")
            }
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val ok = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (ok) captureLivePosition() else onToast("Location declined — offline HMSR map still 100% active")
    }

    val bearingToActive = remember(liveGpsFix, activePin) {
        if (activePin == null) null
        else {
            val fromLat = liveGpsFix?.lat ?: 40.6350
            val fromLon = liveGpsFix?.lon ?: -76.0280
            FieldhouseV360Logic.computeCompassBearingAndDistance(
                fromLat = fromLat,
                fromLon = fromLon,
                toLat = activePin.lat,
                toLon = activePin.lon
            )
        }
    }

    BentoCard {
        PhotographicCardBanner(
            photoResId = R.drawable.photo_compass_topo,
            badge = "100% OFFLINE HMSR TOPO VECTOR MAP",
            title = "HMSR Campus & Klondike Stations",
            subtitle = "Zero-cell trail grid · Tap any station pin · Beam map via QR",
            height = 142.dp,
            trailing = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallActionPill(
                        text = if (gpsBusy) "GPS..." else "My GPS",
                        icon = Icons.Rounded.MyLocation,
                        onClick = {
                            permLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    )
                    SmallActionPill(
                        text = "Map QR",
                        icon = Icons.Rounded.QrCode2,
                        containerColor = Gold400,
                        contentColor = Pine950,
                        onClick = {
                            val qr = FieldhouseV390FlagshipLogic.encodeHmsrMapPinsQr(pins)
                            val full = pins.joinToString("\n") { p ->
                                "${p.code} · ${p.title} [${p.status}] (${
                                    "%.4f, %.4f".format(java.util.Locale.US, p.lat, p.lon)
                                }) Queue=${p.patrolQueueCount}"
                            }
                            onOpenQrSheet(
                                AndroidQrSheetPayload(
                                    isReport = false,
                                    title = "HMSR Klondike Tactical Map Pins",
                                    subtitle = "${pins.size} Stations • Scan to sync Judge / Mayor tablets",
                                    qrText = qr,
                                    fullText = full
                                )
                            )
                        }
                    )
                }
            }
        )

        // Interactive Offline Topographic Vector Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(235.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF0B1913))
                .border(1.dp, Gold400.copy(alpha = 0.28f), RoundedCornerShape(22.dp))
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(pins) {
                        detectTapGestures { tapOffset ->
                            val nearest = pins.minByOrNull { pin ->
                                val proj = FieldhouseV390FlagshipLogic.projectHmsrLatLonToCanvas(pin.lat, pin.lon)
                                val px = (proj.xPct / 100f) * size.width
                                val py = (proj.yPct / 100f) * size.height
                                hypot((tapOffset.x - px).toDouble(), (tapOffset.y - py).toDouble())
                            }
                            if (nearest != null) {
                                onUpdateV390(v390.copy(selectedMapPinId = nearest.id))
                            }
                        }
                    }
            ) {
                val w = size.width
                val h = size.height

                // Subtle UTM grid lines
                val gridColor = Color(0xFF1E3B2E)
                for (i in 1..4) {
                    val gx = w * (i / 5f)
                    val gy = h * (i / 5f)
                    drawLine(gridColor, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
                    drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
                }

                // Topographic ridge contour ovals (Blue Mountain / North Woods ridge)
                val contourColor = Color(0xFF284D3C)
                drawOval(
                    color = contourColor,
                    topLeft = Offset(w * 0.42f, h * 0.06f),
                    size = Size(w * 0.52f, h * 0.42f),
                    style = Stroke(width = 1.6f)
                )
                drawOval(
                    color = contourColor,
                    topLeft = Offset(w * 0.52f, h * 0.12f),
                    size = Size(w * 0.34f, h * 0.26f),
                    style = Stroke(width = 1.4f)
                )

                // HMSR Waterfront / Lake polygon in SE sector
                drawOval(
                    color = Color(0xFF12384F),
                    topLeft = Offset(w * 0.54f, h * 0.62f),
                    size = Size(w * 0.28f, h * 0.22f)
                )

                // Main Camp Road & Sled Trail loop
                val trailPath = Path().apply {
                    moveTo(w * 0.18f, h * 0.84f)
                    cubicTo(w * 0.32f, h * 0.62f, w * 0.38f, h * 0.44f, w * 0.56f, h * 0.36f)
                    cubicTo(w * 0.70f, h * 0.30f, w * 0.78f, h * 0.24f, w * 0.76f, h * 0.54f)
                }
                drawPath(
                    path = trailPath,
                    color = Gold400.copy(alpha = 0.34f),
                    style = Stroke(width = 3.5f, cap = StrokeCap.Round)
                )

                // Fixed HMSR Campus Landmarks (HQ, MED, DH, LAKE, GATE)
                FieldhouseV390FlagshipLogic.HMSR_FIXED_LANDMARKS.forEach { lm ->
                    val proj = FieldhouseV390FlagshipLogic.projectHmsrLatLonToCanvas(lm.lat, lm.lon)
                    val cx = (proj.xPct / 100f) * w
                    val cy = (proj.yPct / 100f) * h
                    val dotColor = when (lm.kind) {
                        "medical" -> Color(0xFFF87171)
                        "hq" -> Color(0xFF93C5FD)
                        "water" -> Color(0xFF38BDF8)
                        else -> Color(0xFFA7F3D0)
                    }
                    drawCircle(color = dotColor.copy(alpha = 0.85f), radius = 5.dp.toPx(), center = Offset(cx, cy))
                }

                // Live GPS Position Dot (if locked inside or near HMSR)
                liveGpsFix?.let { fix ->
                    val proj = FieldhouseV390FlagshipLogic.projectHmsrLatLonToCanvas(fix.lat, fix.lon)
                    if (proj.insideBounds) {
                        val gx = (proj.xPct / 100f) * w
                        val gy = (proj.yPct / 100f) * h
                        drawCircle(Color(0xFF38BDF8).copy(alpha = 0.28f), radius = 14.dp.toPx(), center = Offset(gx, gy))
                        drawCircle(Color(0xFF38BDF8), radius = 6.dp.toPx(), center = Offset(gx, gy))
                    }
                }

                // Klondike Tactical Station Pins (ST-1..ST-N)
                pins.forEach { pin ->
                    val proj = FieldhouseV390FlagshipLogic.projectHmsrLatLonToCanvas(pin.lat, pin.lon)
                    val px = (proj.xPct / 100f) * w
                    val py = (proj.yPct / 100f) * h
                    val isSelected = pin.id == activePin?.id
                    val pinColor = when (pin.status) {
                        "Hold" -> Color(0xFFF87171)
                        "Warming Tent" -> Color(0xFFFB923C)
                        "Active Patrol" -> Color(0xFF34D399)
                        else -> Gold400
                    }
                    if (isSelected) {
                        drawCircle(
                            color = pinColor.copy(alpha = 0.30f),
                            radius = 18.dp.toPx(),
                            center = Offset(px, py)
                        )
                    }
                    drawCircle(
                        color = pinColor,
                        radius = if (isSelected) 10.dp.toPx() else 7.5.dp.toPx(),
                        center = Offset(px, py)
                    )
                    drawCircle(
                        color = Pine950,
                        radius = 3.2.dp.toPx(),
                        center = Offset(px, py)
                    )
                }
            }

            // Overlay Legend Pill
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(CircleShape)
                    .background(Color(0xCC07120D))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "N ↑ · 18T UTM · Tap Pin",
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = Gold400
                )
                if (bearingToActive != null && activePin != null) {
                    Text(
                        text = "${activePin.code}: ${bearingToActive.distanceLabel} ${bearingToActive.cardinal} (${bearingToActive.bearingDeg}°)",
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        color = Color.White
                    )
                }
            }
        }

        // Station Selector Chip Strip + "+ Drop Pin"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            pins.forEach { pin ->
                val selected = pin.id == activePin?.id
                SmallActionPill(
                    text = "${pin.code}${if (pin.hasWarmingTent) " 🔥" else ""} (${pin.patrolQueueCount})",
                    containerColor = if (selected) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (selected) Pine950 else MaterialTheme.colorScheme.onSurface,
                    onClick = { onUpdateV390(v390.copy(selectedMapPinId = pin.id)) }
                )
            }
            SmallActionPill(
                text = "+ Station Pin",
                icon = Icons.Rounded.AddLocationAlt,
                onClick = { addingPin = !addingPin }
            )
        }

        if (addingPin) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ModernTextField(
                    value = newPinTitle,
                    onValueChange = { newPinTitle = it },
                    label = "New Klondike Station Title",
                    modifier = Modifier.weight(1f)
                )
                SmallActionPill(
                    text = "Drop",
                    containerColor = Gold400,
                    contentColor = Pine950,
                    onClick = {
                        if (newPinTitle.isNotBlank()) {
                            val nextNum = pins.size + 1
                            val lat = liveGpsFix?.lat ?: (40.6352 + (nextNum % 4) * 0.0007)
                            val lon = liveGpsFix?.lon ?: (-76.0276 + (nextNum % 3) * 0.0008)
                            val created = HmsrTacticalStationPinKt(
                                id = "pin-st$nextNum-${System.currentTimeMillis()}",
                                code = "ST-$nextNum",
                                title = newPinTitle.trim(),
                                lat = lat,
                                lon = lon,
                                status = "Open",
                                hasWarmingTent = false,
                                patrolQueueCount = 0,
                                leadNote = "Dropped on HMSR tactical grid"
                            )
                            onUpdateV390(
                                v390.copy(
                                    selectedMapPinId = created.id,
                                    hmsrStationPins = pins + created
                                )
                            )
                            newPinTitle = ""
                            addingPin = false
                            onToast("Dropped ${created.code} on HMSR map")
                        }
                    }
                )
            }
        }

        if (activePin != null) {
            TonalListTile {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${activePin.code} · ${activePin.title}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "%.4f, %.4f · %s".format(
                                java.util.Locale.US,
                                activePin.lat,
                                activePin.lon,
                                FieldhouseV350Logic.latLonToUtmGrid(activePin.lat, activePin.lon)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    SmallActionPill(
                        text = activePin.status,
                        containerColor = Gold400,
                        contentColor = Pine950,
                        onClick = {
                            val nextStatus = FieldhouseV390FlagshipLogic.cycleHmsrStationStatus(activePin.status)
                            onUpdateV390(
                                v390.copy(
                                    hmsrStationPins = pins.map {
                                        if (it.id == activePin.id) it.copy(status = nextStatus) else it
                                    }
                                )
                            )
                        }
                    )
                }

                if (activePin.leadNote.isNotBlank()) {
                    Text(
                        text = activePin.leadNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                V390CounterRow(
                    label = "Patrol Sleds Queued at ${activePin.code}",
                    count = activePin.patrolQueueCount,
                    onDelta = { delta ->
                        onUpdateV390(
                            v390.copy(
                                hmsrStationPins = pins.map {
                                    if (it.id == activePin.id) {
                                        it.copy(patrolQueueCount = maxOf(0, it.patrolQueueCount + delta))
                                    } else it
                                }
                            )
                        )
                    }
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallActionPill(
                        text = if (activePin.hasWarmingTent) "🔥 Warming Tent Active" else "Mark Warming Tent",
                        onClick = {
                            onUpdateV390(
                                v390.copy(
                                    hmsrStationPins = pins.map {
                                        if (it.id == activePin.id) it.copy(hasWarmingTent = !it.hasWarmingTent) else it
                                    }
                                )
                            )
                        }
                    )
                    SmallActionPill(
                        text = "Copy Coords",
                        icon = Icons.Rounded.ContentCopy,
                        onClick = {
                            val txt = "${activePin.code} ${activePin.title}: ${
                                "%.5f, %.5f".format(java.util.Locale.US, activePin.lat, activePin.lon)
                            } (${FieldhouseV350Logic.latLonToUtmGrid(activePin.lat, activePin.lon)})"
                            v390Copy(context, activePin.code, txt)
                            onToast("Copied ${activePin.code} coordinates")
                        }
                    )
                }
            }
        }
    }
}

// ============================================================================
// 4. CROSS-APP PIXEL ECOSYSTEM BRIDGE (ACTIVITIES HUB & GEIST COMMAND CENTER)
// ============================================================================

@Composable
fun CrossAppEcosystemBridgeBentoCard(
    state: FieldhouseState,
    onUpdateState: (FieldhouseState) -> Unit,
    onOpenQrSheet: (AndroidQrSheetPayload) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val activitiesInstalled = remember {
        FieldhouseV390FlagshipLogic.isSiblingAppInstalled(
            context,
            FieldhouseV390FlagshipLogic.FRONTIER_ACTIVITIES_PACKAGE
        )
    }
    val commandInstalled = remember {
        FieldhouseV390FlagshipLogic.isSiblingAppInstalled(
            context,
            FieldhouseV390FlagshipLogic.GEIST_COMMAND_CENTER_PACKAGE
        )
    }
    var lastImportedSummary by remember { mutableStateOf<List<String>>(emptyList()) }

    fun stampEcosystemSync(nextState: FieldhouseState = state) {
        val stamp = LocalDate.now().toString()
        onUpdateState(
            nextState.copy(
                flagshipV390 = nextState.flagshipV390.copy(lastEcosystemSyncStamp = stamp)
            )
        )
    }

    BentoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "PIXEL SCOUTING ECOSYSTEM BRIDGE",
                    style = MaterialTheme.typography.labelSmall,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "Frontier Activities Hub & Command Center",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            SmallActionPill(
                text = "Catch Packet",
                icon = Icons.Rounded.Download,
                onClick = {
                    val clip = v390ReadClipboard(context)
                    val parsed = FieldhouseV390FlagshipLogic.parseIncomingEcosystemPacket(clip)
                    if (parsed == null) {
                        onToast("Clipboard has no FFH1|ECOSYSTEM packet yet")
                    } else {
                        var nextState = state
                        parsed.patrolCountUpdate?.let { upd ->
                            nextState = nextState.copy(
                                districtActivities = nextState.districtActivities.map { act ->
                                    if (act.title.contains(upd.activityTitleContains, ignoreCase = true)) {
                                        act.copy(patrolCount = upd.patrolCount)
                                    } else act
                                }
                            )
                        }
                        if (parsed.incomingMilestones.isNotEmpty()) {
                            val existingKeys = nextState.milestones.map { "${it.date}|${it.title.lowercase()}" }.toSet()
                            val additions = parsed.incomingMilestones
                                .filterNot { existingKeys.contains("${it.date}|${it.title.lowercase()}") }
                                .mapIndexed { idx, m ->
                                    DistrictMilestone(
                                        id = "ms-eco-${System.currentTimeMillis()}-$idx",
                                        title = m.title,
                                        date = m.date,
                                        category = "Roundtable",
                                        isFrontier = true,
                                        location = m.location
                                    )
                                }
                            if (additions.isNotEmpty()) {
                                nextState = nextState.copy(
                                    milestones = (nextState.milestones + additions).sortedBy { it.date }
                                )
                            }
                        }
                        lastImportedSummary = parsed.summaryLines
                        stampEcosystemSync(nextState)
                        onToast("Synced packet from ${parsed.sourceApp}")
                    }
                }
            )
        }

        // Sibling App #1: Frontier Activities Hub
        TonalListTile {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Frontier Activities Hub",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (activitiesInstalled) "Pixel APK Installed · Klondike, Radio Net & HMSR Pins"
                        else "PWA Fallback Ready · Klondike, Radio Net & HMSR Pins",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallActionPill(
                        text = if (activitiesInstalled) "Beam & Open" else "Beam to Hub",
                        icon = Icons.Rounded.Send,
                        containerColor = Gold400,
                        contentColor = Pine950,
                        onClick = {
                            val pkt = FieldhouseV390FlagshipLogic.buildFrontierActivitiesHandoffPacket(state)
                            v390Copy(context, "Frontier Activities Handoff", pkt)
                            stampEcosystemSync()
                            FieldhouseV390FlagshipLogic.launchSiblingAppOrWeb(
                                context = context,
                                packageName = FieldhouseV390FlagshipLogic.FRONTIER_ACTIVITIES_PACKAGE,
                                fallbackWebUrl = FieldhouseV390FlagshipLogic.FRONTIER_ACTIVITIES_WEB_URL,
                                handoffPacket = pkt
                            )
                            onToast("Copied Activities packet & launched Frontier Activities Hub")
                        }
                    )
                    SmallActionPill(
                        text = "QR",
                        icon = Icons.Rounded.QrCode2,
                        onClick = {
                            val pkt = FieldhouseV390FlagshipLogic.buildFrontierActivitiesHandoffPacket(state)
                            onOpenQrSheet(
                                AndroidQrSheetPayload(
                                    isReport = false,
                                    title = "Frontier Activities Hub Handoff",
                                    subtitle = "Klondike Wind-Chill, FRS Radio Net & 5 HMSR Stations",
                                    qrText = pkt.take(900),
                                    fullText = pkt
                                )
                            )
                        }
                    )
                }
            }
        }

        // Sibling App #2: Geist Command Center
        TonalListTile {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Geist Command Center",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (commandInstalled) "Pixel APK Installed · Top 3 Unit Moves & Troop 377 Focus"
                        else "PWA Fallback Ready · Top 3 Unit Moves & Troop 377 Focus",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                SmallActionPill(
                    text = if (commandInstalled) "Beam & Open" else "Beam Digest",
                    icon = Icons.Rounded.OpenInNew,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    onClick = {
                        val pkt = FieldhouseV390FlagshipLogic.buildGeistCommandCenterHandoffPacket(state)
                        v390Copy(context, "Geist Command Center Digest", pkt)
                        stampEcosystemSync()
                        FieldhouseV390FlagshipLogic.launchSiblingAppOrWeb(
                            context = context,
                            packageName = FieldhouseV390FlagshipLogic.GEIST_COMMAND_CENTER_PACKAGE,
                            fallbackWebUrl = FieldhouseV390FlagshipLogic.GEIST_COMMAND_CENTER_WEB_URL,
                            handoffPacket = pkt
                        )
                        onToast("Copied Scouting digest & launched Geist Command Center")
                    }
                )
            }
        }

        if (lastImportedSummary.isNotEmpty()) {
            TonalListTile {
                Text(
                    text = "Latest Sibling Sync:",
                    style = MaterialTheme.typography.labelMedium,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                lastImportedSummary.forEach { line ->
                    Text(text = "• $line", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

// ============================================================================
// 5. ZERO-LOGIN HTML VISUAL BRIEFS & ROLE-SEPARATED COMMITTEE PACKETS
// ============================================================================

@Composable
fun VisualBriefAndCommitteeBentoSuite(
    state: FieldhouseState,
    defaultTemplateId: String = "unit-key3-2027-sheet",
    defaultCommitteeRole: String = "dc-huddle", // "dc-huddle" | "troop-377"
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val todayIso = remember { LocalDate.now().toString() }
    var templateId by remember(defaultTemplateId) { mutableStateOf(defaultTemplateId) }
    var targetUnitId by remember { mutableStateOf(state.units.firstOrNull()?.id ?: "pack-358") }
    var committeeRole by remember(defaultCommitteeRole) { mutableStateOf(defaultCommitteeRole) }
    var showPacketPreview by remember { mutableStateOf(false) }

    val brief = remember(state, templateId, targetUnitId, todayIso) {
        FieldhouseV390FlagshipLogic.buildShareableVisualBriefHtml(
            state = state,
            templateId = templateId,
            targetUnitId = targetUnitId,
            todayIso = todayIso
        )
    }

    val committeePacket = remember(state, committeeRole, todayIso) {
        if (committeeRole == "troop-377") {
            FieldhouseV390FlagshipLogic.buildTroop377CommitteeNightPacket(state, todayIso)
        } else {
            FieldhouseV390FlagshipLogic.buildDistrictCommissionerHuddlePacket(state, todayIso)
        }
    }

    BentoCard {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "ZERO-LOGIN VISUAL BRIEFS & ROLE-SEPARATED PACKETS",
                style = MaterialTheme.typography.labelSmall,
                color = Gold400,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                "Crew HTML Cards & Committee-Night Reports",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                "Confidential coaching notes & youth PII are strictly stripped from all shared cards.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Part A: Zero-Login Shareable HTML Visual Briefs
        TonalListTile {
            Text(
                text = "1-Page Mobile HTML Visual Brief",
                style = MaterialTheme.typography.labelLarge,
                color = Gold400,
                fontWeight = FontWeight.ExtraBold
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "unit-key3-2027-sheet" to "Key-3 2027 Sheet",
                    "klondike-station-card" to "Jan 16 Klondike Card",
                    "feb8-delivery-crew" to "Feb 8 Crew Card"
                ).forEach { (id, label) ->
                    val active = templateId == id
                    SmallActionPill(
                        text = label,
                        containerColor = if (active) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (active) Pine950 else MaterialTheme.colorScheme.onSurface,
                        onClick = { templateId = id }
                    )
                }
            }

            if (templateId == "unit-key3-2027-sheet") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    state.units.forEach { u ->
                        val active = u.id == targetUnitId
                        SmallActionPill(
                            text = u.name,
                            containerColor = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            onClick = { targetUnitId = u.id }
                        )
                    }
                }
            }

            Text(
                text = brief.title,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallActionPill(
                    text = "Share .HTML Card",
                    icon = Icons.Rounded.Share,
                    containerColor = Gold400,
                    contentColor = Pine950,
                    onClick = { v390ShareHtmlBrief(context, brief, onToast) }
                )
                SmallActionPill(
                    text = "Copy Summary",
                    icon = Icons.Rounded.ContentCopy,
                    onClick = {
                        v390Copy(context, brief.title, brief.plainSummary)
                        onToast("Copied ${brief.title}")
                    }
                )
            }
        }

        // Part B: Role-Separated Committee-Night Packet Builder
        TonalListTile {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Role-Separated Committee Packet",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.ExtraBold
                )
                SmallActionPill(
                    text = if (showPacketPreview) "Hide Preview" else "Preview",
                    onClick = { showPacketPreview = !showPacketPreview }
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallActionPill(
                    text = "6:15 PM DC Huddle (Andy & Abby)",
                    containerColor = if (committeeRole == "dc-huddle") Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (committeeRole == "dc-huddle") Pine950 else MaterialTheme.colorScheme.onSurface,
                    onClick = { committeeRole = "dc-huddle" }
                )
                SmallActionPill(
                    text = "Troop 377 Committee",
                    containerColor = if (committeeRole == "troop-377") Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (committeeRole == "troop-377") Pine950 else MaterialTheme.colorScheme.onSurface,
                    onClick = { committeeRole = "troop-377" }
                )
            }

            if (showPacketPreview) {
                Text(
                    text = committeePacket,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallActionPill(
                    text = "Copy Packet",
                    icon = Icons.Rounded.ContentCopy,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    onClick = {
                        val lbl = if (committeeRole == "troop-377") "Troop 377 Committee Report" else "Frontier 6:15 DC Huddle Packet"
                        v390Copy(context, lbl, committeePacket)
                        onToast("Copied $lbl")
                    }
                )
                SmallActionPill(
                    text = "Share Packet",
                    icon = Icons.Rounded.Share,
                    onClick = {
                        val lbl = if (committeeRole == "troop-377") "Troop 377 Committee Report" else "Frontier 6:15 DC Huddle Packet"
                        v390SharePlainText(context, lbl, committeePacket)
                    }
                )
            }
        }
    }
}
