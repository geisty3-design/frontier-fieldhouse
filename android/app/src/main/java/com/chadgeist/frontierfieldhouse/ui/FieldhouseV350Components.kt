package com.chadgeist.frontierfieldhouse.ui

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.chadgeist.frontierfieldhouse.R
import com.chadgeist.frontierfieldhouse.model.*
import com.chadgeist.frontierfieldhouse.ui.components.*
import com.chadgeist.frontierfieldhouse.ui.theme.Gold400
import com.chadgeist.frontierfieldhouse.ui.theme.Pine950
import com.chadgeist.frontierfieldhouse.util.FieldhouseCoachingAndReport
import com.chadgeist.frontierfieldhouse.util.FieldhouseV340Logic
import com.chadgeist.frontierfieldhouse.util.FieldhouseV350Logic
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private fun v350Copy(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

// ============================================================================
// 1. 6-UNIT EXECUTIVE MATRIX & DISTRICT HUDDLE HEATMAP (6:15 PM HUDDLE)
// ============================================================================
@Composable
fun SixUnitExecutiveMatrixBentoCard(
    units: List<FrontierUnit>,
    contacts: List<UnitContactEntry>,
    yearWindow: FieldhouseV340Logic.ActiveYearWindowKt,
    commissionerName: String,
    onSelectUnit: (String) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val tap = rememberHapticTap()
    val rows = remember(units, contacts, yearWindow) {
        FieldhouseV350Logic.buildSixUnitMatrixRows(units, contacts, yearWindow)
    }

    fun scoreBgAndFg(score: Int): Pair<Color, Color> = when {
        score >= 4 -> Color(0xFF14532D) to Color(0xFF86EFAC)
        score == 3 -> Color(0xFF78350F) to Color(0xFFFDE68A)
        else -> Color(0xFF7F1D1D) to Color(0xFFFECACA)
    }

    BentoCard {
        PhotographicCardBanner(
            photoResId = R.drawable.photo_frontier_ridge,
            badge = "6:15 PM STAFF HUDDLE · ${yearWindow.pillLabel.uppercase()}",
            title = "6-Unit my.scouting Metrics Matrix",
            subtitle = "Training · Size · Growth · Advancements / Leadership · Outdoor / Super Activity · Retention",
            trailing = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallActionPill(
                        text = "CSV",
                        icon = Icons.Rounded.TableChart,
                        onClick = {
                            tap()
                            val ok = FieldhouseV350Logic.shareSixUnitMatrixCsv(context, rows, yearWindow.pillLabel)
                            if (!ok) onToast("Could not share CSV")
                        }
                    )
                    SmallActionPill(
                        text = "1-Page PDF",
                        icon = Icons.Rounded.PictureAsPdf,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        onClick = {
                            tap()
                            val txt = FieldhouseV350Logic.buildSixUnitMatrixHandoutText(
                                rows,
                                yearWindow.pillLabel,
                                commissionerName
                            )
                            FieldhouseV340Logic.exportAndShareOnePagePdf(
                                context = context,
                                title = "Frontier 6-Unit my.scouting Matrix",
                                subtitle = "6:15 PM District Commissioner Huddle · ${yearWindow.pillLabel}",
                                qrText = "Frontier 6-Unit Matrix (${yearWindow.pillLabel})",
                                fullText = txt
                            )
                        }
                    )
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("UNIT", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, modifier = Modifier.width(116.dp))
                listOf(
                    "TRAINING" to 68.dp,
                    "SIZE" to 52.dp,
                    "GROWTH" to 64.dp,
                    "ADV/LDR" to 72.dp,
                    "OUT/SUP" to 72.dp
                ).forEach { (col, w) ->
                    Text(col, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.width(w))
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFF003F87),
                    modifier = Modifier.width(80.dp)
                ) {
                    Text(
                        "RETENTION",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 3.dp)
                    )
                }
                Text("LAST", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.width(48.dp))
                Text("GOAL", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.width(48.dp))
                Text("STATUS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.End, modifier = Modifier.width(74.dp))
            }

            rows.forEach { r ->
                val u = r.unit
                val m = u.unitMetrics
                TonalListTile(
                    onClick = {
                        tap()
                        onSelectUnit(u.id)
                    }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.width(116.dp)) {
                            Text(u.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.ExtraBold)
                            Text(
                                u.charteredOrg.ifBlank { "Partner TBD" },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        listOf(
                            m.cellOrDash(m.training) to 68.dp,
                            m.cellOrDash(m.size) to 52.dp,
                            m.cellOrDash(m.growth) to 64.dp,
                            m.cellOrDash(m.advancementsLeadership) to 72.dp,
                            m.cellOrDash(m.outdoorSuperActivity) to 72.dp
                        ).forEach { (cellVal, w) ->
                            Text(
                                text = cellVal,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = if (cellVal == "—") MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(w)
                            )
                        }
                        Box(modifier = Modifier.width(80.dp), contentAlignment = Alignment.Center) {
                            val retVal = m.cellOrDash(m.retention)
                            Surface(
                                shape = RoundedCornerShape(7.dp),
                                color = Color(0xFF003F87).copy(alpha = if (retVal == "—") 0.35f else 0.9f)
                            ) {
                                Text(
                                    text = retVal,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Monospace,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        val visitColor = when {
                            r.daysSince == null || r.daysSince >= 35L -> Color(0xFFFCA5A5)
                            r.daysSince >= 25L -> Gold400
                            else -> Color(0xFF6EE7B7)
                        }
                        Text(
                            r.daysSince?.let { "${it}d" } ?: "—",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            color = visitColor,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(48.dp)
                        )
                        Text(
                            "${r.annualCount}/${r.targetContacts}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(48.dp)
                        )
                        Box(modifier = Modifier.width(74.dp), contentAlignment = Alignment.CenterEnd) {
                            StatusCapsule(
                                text = r.statusLabel.uppercase(),
                                containerColor = if (r.statusLabel == "Priority") Color(0xFF7F1D1D) else Color(0xFF14532D),
                                contentColor = if (r.statusLabel == "Priority") Color(0xFFFECACA) else Color(0xFF86EFAC)
                            )
                        }
                    }
                }
            }
        }
        Text(
            "Tap any unit row to open its Official my.scouting Unit Metrics & Key-3 dossier · Blank cells show — until you enter real numbers.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ============================================================================
// 2. PIXEL HARDWARE NFC TAP-TO-CHECKOUT & STICKER WRITER DIALOG
// ============================================================================
@Composable
fun NfcCrateTapAndWriteDialog(
    isOpen: Boolean,
    writeTitle: String? = null,
    writePayload: String? = null,
    onDismiss: () -> Unit,
    onTagRead: (String) -> Unit,
    onToast: (String) -> Unit
) {
    if (!isOpen) return
    val context = LocalContext.current
    val activity = context as? Activity
    var statusLine by remember(writePayload) {
        mutableStateOf(
            if (writePayload != null) "Hold blank NTAG213/215 NFC sticker against back of Pixel to encode \"$writeTitle\"..."
            else "Hold Pixel against chuckbox lid or Klondike station NFC sticker..."
        )
    }

    DisposableEffect(activity, writePayload) {
        if (activity != null) {
            val started = FieldhouseV350Logic.enableForegroundNfcSession(
                activity = activity,
                writePayloadOrNull = writePayload,
                onSuccess = { payload ->
                    if (writePayload != null) {
                        onToast("Encoded NFC sticker for ${writeTitle ?: "Crate"}!")
                        onDismiss()
                    } else {
                        onTagRead(payload)
                        onDismiss()
                    }
                },
                onError = { err ->
                    statusLine = err
                }
            )
            if (!started) {
                statusLine = "NFC is turned off or unavailable on this device — enable NFC in Android Settings."
            }
        }
        onDispose {
            if (activity != null) {
                FieldhouseV350Logic.disableForegroundNfcSession(activity)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Nfc, contentDescription = null, tint = Gold400)
                Text(
                    if (writePayload != null) "Write NFC Crate Sticker" else "Tap NFC Sticker",
                    fontWeight = FontWeight.ExtraBold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    statusLine,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (writePayload != null) {
                    TonalListTile {
                        Text(
                            writePayload,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

// ============================================================================
// 3. TRAIL & CAMPFIRE PRO SUITE (GPS/UTM + CAMPFIRE + SHAKEDOWN + LNT PASS)
// ============================================================================
@Composable
fun TrailFieldOpsProColumn(
    ops: TrailFieldOpsStateKt,
    safety: FieldSafetyState,
    outingName: String,
    onUpdateOps: (TrailFieldOpsStateKt) -> Unit,
    onUpdateSafety: (FieldSafetyState) -> Unit,
    onOpenQrSheet: (AndroidQrSheetPayload) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val tap = rememberHapticTap()

    var addingWp by remember { mutableStateOf(false) }
    var newWpLabel by remember { mutableStateOf("") }
    var gpsLocking by remember { mutableStateOf(false) }

    var addingSlot by remember { mutableStateOf(false) }
    var slotKindDraft by remember { mutableStateOf("Skit") }
    var slotTitleDraft by remember { mutableStateOf("") }
    var slotLeadDraft by remember { mutableStateOf("Raven Patrol") }
    var showRedStageDialog by remember { mutableStateOf(false) }

    val activeWp = ops.waypoints.firstOrNull { it.id == ops.activeWaypointId } ?: ops.waypoints.first()
    val utmGrid = remember(activeWp.lat, activeWp.lon) {
        FieldhouseV350Logic.latLonToUtmGrid(activeWp.lat, activeWp.lon)
    }

    fun runGpsCapture() {
        gpsLocking = true
        FieldhouseV350Logic.captureHardwareGpsFix(context, newWpLabel.trim()) { wp ->
            gpsLocking = false
            if (wp != null) {
                onUpdateOps(
                    ops.copy(
                        activeWaypointId = wp.id,
                        waypoints = listOf(wp) + ops.waypoints
                    )
                )
                newWpLabel = ""
                addingWp = false
                onToast("Locked GPS: ${FieldhouseV350Logic.latLonToUtmGrid(wp.lat, wp.lon)}")
            } else {
                onToast("GPS fix unavailable indoors — using pinned HMSR/Frontier grid")
            }
        }
    }

    val locPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val ok = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (ok) runGpsCapture() else onToast("Location permission declined — using saved trail waypoints")
    }

    val selectedMinute = FieldhouseV350Logic.SCOUTMASTER_MINUTES.firstOrNull {
        it.id == ops.selectedMinuteId
    } ?: FieldhouseV350Logic.SCOUTMASTER_MINUTES.first()
    val totalCampfireMin = ops.campfireSlots.sumOf { it.minutes }

    val activeDeck = FieldhouseV350Logic.SHAKEDOWN_DECKS[ops.activeShakedownSeason]
        ?: FieldhouseV350Logic.SHAKEDOWN_DECKS.getValue("klondike")
    val checkedDeckCount = activeDeck.count { ops.checkedShakedownIds[it.id] == true }
    val lntCheckedCount = FieldhouseV350Logic.LNT_WALKOUT_ITEMS.count { ops.checkedLntIds[it.id] == true }

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        // CARD 1: OFFLINE GPS WAYPOINT, UTM TOPO GRID & 911/CAMPMASTER DISPATCH
        BentoCard {
            PhotographicCardBanner(
                photoResId = R.drawable.photo_compass_topo,
                badge = "OFFLINE WGS84 & UTM TOPO GRID",
                title = "GPS Waypoints & 911 Dispatch",
                subtitle = utmGrid,
                trailing = {
                    SmallActionPill(
                        text = if (gpsLocking) "Locking..." else "Lock GPS",
                        icon = Icons.Rounded.MyLocation,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        onClick = {
                            tap()
                            if (FieldhouseV350Logic.hasLocationPermission(context)) {
                                runGpsCapture()
                            } else {
                                locPermLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        }
                    )
                }
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ops.waypoints.forEach { wp ->
                    val active = wp.id == activeWp.id
                    SmallActionPill(
                        text = wp.label.take(24),
                        containerColor = if (active) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (active) Pine950 else MaterialTheme.colorScheme.onSurface,
                        onClick = { onUpdateOps(ops.copy(activeWaypointId = wp.id)) }
                    )
                }
                SmallActionPill(
                    text = if (addingWp) "Close" else "+ Pin",
                    onClick = { addingWp = !addingWp }
                )
            }

            if (addingWp) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ModernTextField(
                        value = newWpLabel,
                        onValueChange = { newWpLabel = it },
                        label = "Label for live GPS pin...",
                        modifier = Modifier.weight(1f)
                    )
                    SmallActionPill(
                        text = "Pin GPS",
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        onClick = {
                            if (FieldhouseV350Logic.hasLocationPermission(context)) {
                                runGpsCapture()
                            } else {
                                locPermLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        }
                    )
                }
            }

            TonalListTile {
                Text(activeWp.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.ExtraBold)
                Text(
                    "WGS84: ${"%.5f".format(activeWp.lat)}, ${"%.5f".format(activeWp.lon)}" +
                        if (activeWp.elevationFt > 0) " · ${activeWp.elevationFt} ft ASL" else "",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    "UTM Grid: $utmGrid",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    color = Gold400
                )
                if (activeWp.note.isNotBlank()) {
                    Text(
                        activeWp.note,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SmallActionPill(
                    text = "Copy 911 Brief",
                    icon = Icons.Rounded.ContentCopy,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    onClick = {
                        val brief = FieldhouseV350Logic.build911DispatchBrief(
                            activeWp,
                            safety.nearestMedicalFacility,
                            safety.councilEmergencyContact
                        )
                        v350Copy(context, "911 / Campmaster Dispatch", brief)
                        onToast("Copied 911 / Campmaster UTM & Lat-Lon Brief")
                    }
                )
                SmallActionPill(
                    text = "Geo QR Pin",
                    icon = Icons.Rounded.QrCode2,
                    onClick = {
                        val geo = FieldhouseV350Logic.buildGeoQrUri(activeWp)
                        val brief = FieldhouseV350Logic.build911DispatchBrief(
                            activeWp,
                            safety.nearestMedicalFacility,
                            safety.councilEmergencyContact
                        )
                        onOpenQrSheet(
                            AndroidQrSheetPayload(
                                isReport = false,
                                title = activeWp.label,
                                subtitle = "$utmGrid · Scan to open pin in Maps / OnX",
                                qrText = geo,
                                fullText = brief
                            )
                        )
                    }
                )
                SmallActionPill(
                    text = "Maps",
                    icon = Icons.Rounded.NearMe,
                    onClick = {
                        FieldhouseCoachingAndReport.openGoogleMapsNavigation(
                            context,
                            "${activeWp.lat},${activeWp.lon}"
                        )
                    }
                )
            }
        }

        // CARD 2: CAMPFIRE RUN-OF-SHOW & RED-LANTERN NIGHT-VISION STAGE MODE
        BentoCard {
            PhotographicCardBanner(
                photoResId = R.drawable.photo_hmsr_camp,
                badge = "~$totalCampfireMin MIN ARC · SCOUT-LAW VETTED",
                title = "Campfire & Scoutmaster Minute",
                subtitle = ops.campfireTitle,
                trailing = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SmallActionPill(
                            text = "Red Stage",
                            icon = Icons.Rounded.WbTwilight,
                            containerColor = Color(0xFF450A0A),
                            contentColor = Color(0xFFFECACA),
                            onClick = { showRedStageDialog = true }
                        )
                        SmallActionPill(
                            text = "PDF",
                            icon = Icons.Rounded.PictureAsPdf,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            onClick = {
                                val txt = FieldhouseV350Logic.buildCampfireHandoutText(ops)
                                FieldhouseV340Logic.exportAndShareOnePagePdf(
                                    context = context,
                                    title = ops.campfireTitle,
                                    subtitle = "~$totalCampfireMin-Minute Campfire Run-of-Show · Zero Youth PII",
                                    qrText = ops.campfireTitle,
                                    fullText = txt
                                )
                            }
                        )
                    }
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "PROGRAM ARC (${ops.campfireSlots.size} SLOTS)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.ExtraBold
                )
                SmallActionPill(
                    text = if (addingSlot) "Close" else "+ Slot",
                    onClick = { addingSlot = !addingSlot }
                )
            }

            if (addingSlot) {
                TonalListTile {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Song", "Skit", "Run-On", "Minute").forEach { k ->
                            SmallActionPill(
                                text = k,
                                containerColor = if (slotKindDraft == k) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = if (slotKindDraft == k) Pine950 else MaterialTheme.colorScheme.onSurface,
                                onClick = { slotKindDraft = k }
                            )
                        }
                    }
                    ModernTextField(
                        value = slotTitleDraft,
                        onValueChange = { slotTitleDraft = it },
                        label = "Song or skit title",
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ModernTextField(
                            value = slotLeadDraft,
                            onValueChange = { slotLeadDraft = it },
                            label = "Patrol or Adult Role",
                            modifier = Modifier.weight(1f)
                        )
                        SmallActionPill(
                            text = "Add",
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            onClick = {
                                if (slotTitleDraft.isNotBlank()) {
                                    val slot = CampfireProgramSlotKt(
                                        id = "cf-${System.currentTimeMillis()}",
                                        kind = slotKindDraft,
                                        title = slotTitleDraft.trim(),
                                        leadPatrolOrRole = slotLeadDraft.trim().ifBlank { "Patrol" },
                                        minutes = 5,
                                        scoutLawVetted = true
                                    )
                                    onUpdateOps(ops.copy(campfireSlots = ops.campfireSlots + slot))
                                    slotTitleDraft = ""
                                    addingSlot = false
                                }
                            }
                        )
                    }
                }
            }

            TonalListTile {
                ops.campfireSlots.forEachIndexed { idx, slot ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                "#${idx + 1} · ${slot.kind} (${slot.minutes}m) · ${slot.leadPatrolOrRole}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Gold400,
                                fontWeight = FontWeight.Bold
                            )
                            Text(slot.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        }
                        SmallActionPill(
                            text = if (slot.scoutLawVetted) "Vetted ✓" else "Check",
                            containerColor = if (slot.scoutLawVetted) Color(0xFF14532D) else Color(0xFF78350F),
                            contentColor = if (slot.scoutLawVetted) Color(0xFF86EFAC) else Color(0xFFFDE68A),
                            onClick = {
                                onUpdateOps(
                                    ops.copy(
                                        campfireSlots = ops.campfireSlots.map {
                                            if (it.id == slot.id) it.copy(scoutLawVetted = !it.scoutLawVetted) else it
                                        }
                                    )
                                )
                            }
                        )
                    }
                }
            }

            TonalListTile {
                Text(
                    "SCOUTMASTER MINUTE LIBRARY",
                    style = MaterialTheme.typography.labelSmall,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FieldhouseV350Logic.SCOUTMASTER_MINUTES.forEachIndexed { i, m ->
                        val active = m.id == selectedMinute.id
                        SmallActionPill(
                            text = "#${i + 1} ${m.themeBadge}",
                            containerColor = if (active) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = if (active) Pine950 else MaterialTheme.colorScheme.onSurface,
                            onClick = { onUpdateOps(ops.copy(selectedMinuteId = m.id)) }
                        )
                    }
                }
                Text(selectedMinute.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.ExtraBold)
                Text(
                    selectedMinute.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // CARD 3: SEASON-AWARE PATROL GEAR SHAKEDOWN DECK
        BentoCard {
            PhotographicCardBanner(
                photoResId = R.drawable.photo_klondike_sled,
                badge = "$checkedDeckCount/${activeDeck.size} SHAKEDOWN VERIFIED",
                title = "Seasonal Patrol Gear Shakedown",
                subtitle = FieldhouseV350Logic.SHAKEDOWN_LABELS[ops.activeShakedownSeason] ?: "Gear Shakedown",
                trailing = {
                    SmallActionPill(
                        text = "Parent PDF",
                        icon = Icons.Rounded.PictureAsPdf,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        onClick = {
                            val title = FieldhouseV350Logic.SHAKEDOWN_LABELS[ops.activeShakedownSeason] ?: "Gear Shakedown"
                            val txt = FieldhouseV350Logic.buildShakedownHandoutText(ops.activeShakedownSeason)
                            FieldhouseV340Logic.exportAndShareOnePagePdf(
                                context = context,
                                title = title,
                                subtitle = "Troop 377 & Frontier Pre-Trip Parent Packing Guide",
                                qrText = title,
                                fullText = txt
                            )
                        }
                    )
                }
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FieldhouseV350Logic.SHAKEDOWN_LABELS.forEach { (sid, lbl) ->
                    val active = ops.activeShakedownSeason == sid
                    SmallActionPill(
                        text = lbl.substringBefore(" ("),
                        containerColor = if (active) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (active) Pine950 else MaterialTheme.colorScheme.onSurface,
                        onClick = { onUpdateOps(ops.copy(activeShakedownSeason = sid)) }
                    )
                }
            }

            TonalListTile {
                activeDeck.forEach { item ->
                    val checked = ops.checkedShakedownIds[item.id] == true
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                tap()
                                val nextMap = ops.checkedShakedownIds.toMutableMap().apply {
                                    put(item.id, !checked)
                                }
                                onUpdateOps(ops.copy(checkedShakedownIds = nextMap))
                            }
                            .padding(vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                item.label,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = if (checked) Color(0xFF86EFAC) else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                item.detail,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (checked) Color(0xFF6EE7B7) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // CARD 4: SUNDAY MORNING LEAVE NO TRACE WALK-OUT & RANGER CLEARANCE PASS
        BentoCard {
            PhotographicCardBanner(
                photoResId = R.drawable.photo_trail_bridge,
                badge = "$lntCheckedCount/${FieldhouseV350Logic.LNT_WALKOUT_ITEMS.size} LNT SWEEP",
                title = "Sunday Leave No Trace Walk-Out",
                subtitle = "Pre-departure fire, micro-trash & trailer pin clearance"
            )

            TonalListTile {
                FieldhouseV350Logic.LNT_WALKOUT_ITEMS.forEach { item ->
                    val checked = ops.checkedLntIds[item.id] == true
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                tap()
                                val nextMap = ops.checkedLntIds.toMutableMap().apply {
                                    put(item.id, !checked)
                                }
                                onUpdateOps(ops.copy(checkedLntIds = nextMap))
                            }
                            .padding(vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                item.label,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = if (checked) Color(0xFF86EFAC) else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                item.detail,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (checked) Color(0xFF6EE7B7) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SmallActionPill(
                    text = "Check All 6",
                    onClick = {
                        val allTrue = FieldhouseV350Logic.LNT_WALKOUT_ITEMS.associate { it.id to true }
                        onUpdateOps(ops.copy(checkedLntIds = allTrue))
                    }
                )
                SmallActionPill(
                    text = "Log Weekend & Campmaster Pass",
                    icon = Icons.Rounded.Verified,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    onClick = {
                        tap()
                        val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a"))
                        val allTrue = FieldhouseV350Logic.LNT_WALKOUT_ITEMS.associate { it.id to true }
                        onUpdateOps(ops.copy(checkedLntIds = allTrue, lastLntClearanceStamp = stamp))
                        onUpdateSafety(
                            safety.copy(
                                annualCampoutNights = safety.annualCampoutNights + 2,
                                annualServiceHours = safety.annualServiceHours + 4,
                                lastGoodTurnProject = "LNT Campsite Sweep — $outingName"
                            )
                        )
                        val passTxt = FieldhouseV350Logic.buildLntClearancePassText(outingName, stamp)
                        onOpenQrSheet(
                            AndroidQrSheetPayload(
                                isReport = false,
                                title = "Campmaster LNT Clearance Pass",
                                subtitle = "Troop 377 · $outingName · Cleared $stamp",
                                qrText = "FFH1|LNT|Troop 377|$outingName|Cleared $stamp",
                                fullText = passTxt
                            )
                        )
                        onToast("Logged +2 Nights & +4 Conservation Hrs — Clearance Pass Ready!")
                    }
                )
            }
        }
    }

    // FULL-SCREEN ZERO-BLUE-LIGHT RED-LANTERN MC STAGE TELEPROMPTER DIALOG
    if (showRedStageDialog) {
        Dialog(
            onDismissRequest = { showRedStageDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "ZERO-BLUE-LIGHT MC STAGE TELEPROMPTER",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFEF4444),
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "${ops.campfireTitle} (~${totalCampfireMin}m)",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color(0xFFFCA5A5),
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    SmallActionPill(
                        text = "Exit",
                        icon = Icons.Rounded.Close,
                        containerColor = Color(0xFF450A0A),
                        contentColor = Color(0xFFFECACA),
                        onClick = { showRedStageDialog = false }
                    )
                }

                ops.campfireSlots.forEachIndexed { idx, slot ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFF1E0505),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                "#${idx + 1} · ${slot.kind.uppercase()} (${slot.minutes} MIN) · ${slot.leadPatrolOrRole}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = Color(0xFFF87171),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                slot.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFFFECACA),
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF260606),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "SCOUTMASTER MINUTE — ${selectedMinute.title.uppercase()}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFEF4444),
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            selectedMinute.body,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color(0xFFFECACA),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
