package com.chadgeist.frontierfieldhouse.ui

import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.unit.dp
import com.chadgeist.frontierfieldhouse.model.DistrictMilestone
import com.chadgeist.frontierfieldhouse.ui.components.BentoCard
import com.chadgeist.frontierfieldhouse.ui.components.ModernTextField
import com.chadgeist.frontierfieldhouse.ui.components.SmallActionPill
import com.chadgeist.frontierfieldhouse.ui.components.StatusCapsule
import com.chadgeist.frontierfieldhouse.ui.components.TonalListTile
import com.chadgeist.frontierfieldhouse.ui.components.rememberHapticTap
import com.chadgeist.frontierfieldhouse.ui.theme.Gold400
import com.chadgeist.frontierfieldhouse.ui.theme.Pine950
import com.chadgeist.frontierfieldhouse.util.FieldhouseV340Logic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ============================================================================
// 1. SLEEK 1-ROW LIVE NWS TRAIL WEATHER, WIND-CHILL & NOAA SUNSET STRIP
// ============================================================================
@Composable
fun TrailWeatherAndSunsetStrip(
    defaultLocationId: String = "hmsr"
) {
    val context = LocalContext.current
    val tap = rememberHapticTap()
    val scope = rememberCoroutineScope()

    var selectedId by remember { mutableStateOf(defaultLocationId) }
    val activeLoc = if (selectedId == "frontier") FieldhouseV340Logic.LOC_FRONTIER else FieldhouseV340Logic.LOC_HMSR

    var snapshot by remember(selectedId) {
        mutableStateOf(FieldhouseV340Logic.loadCachedTrailWeather(context, activeLoc))
    }
    var loading by remember { mutableStateOf(false) }

    fun refreshWeather() {
        if (loading) return
        loading = true
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                FieldhouseV340Logic.fetchNwsTrailWeather(context, activeLoc)
            }
            if (res != null) snapshot = res
            loading = false
        }
    }

    LaunchedEffect(selectedId) {
        refreshWeather()
    }

    val sunsetText = snapshot?.sunsetLabel
        ?: FieldhouseV340Logic.computeLocalSunsetLabel(activeLoc.lat, activeLoc.lon)

    BentoCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Row(modifier = Modifier.padding(3.dp)) {
                        listOf(
                            FieldhouseV340Logic.LOC_HMSR,
                            FieldhouseV340Logic.LOC_FRONTIER
                        ).forEach { loc ->
                            val isActive = selectedId == loc.id
                            Surface(
                                shape = CircleShape,
                                color = if (isActive) Gold400 else Color.Transparent,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        tap()
                                        selectedId = loc.id
                                    }
                            ) {
                                Text(
                                    text = loc.shortName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isActive) Pine950 else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                val wx = snapshot
                if (wx != null) {
                    Text(
                        text = "${wx.temperatureF}°F · ${wx.shortForecast.take(22)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (wx.windChillF < wx.temperatureF) {
                        StatusCapsule(
                            text = "FEELS ${wx.windChillF}°F",
                            containerColor = Color(0xFF0C4A6E),
                            contentColor = Color(0xFFBAE6FD)
                        )
                    }
                    if (!wx.activeAlert.isNullOrBlank()) {
                        StatusCapsule(
                            text = "⚠ ${wx.activeAlert.take(24).uppercase()}",
                            containerColor = Color(0xFF7F1D1D),
                            contentColor = Color(0xFFFECACA)
                        )
                    }
                } else {
                    Text(
                        text = if (loading) "NWS Trail Forecast..." else "Offline Sunset Ready",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.width(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusCapsule(
                    text = "SUNSET $sunsetText",
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = Gold400
                )
                IconButton(
                    onClick = {
                        tap()
                        refreshWeather()
                    },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        Icons.Rounded.Refresh,
                        contentDescription = "Refresh NWS trail weather",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// ============================================================================
// 2. .ICS CALENDAR FEED IMPORTER DIALOG (SCOUTBOOK PLUS / TROOPWEBHOST / HMC)
// ============================================================================
@Composable
fun IcsCalendarImportDialog(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    onImportEvents: (List<DistrictMilestone>) -> Unit,
    onToast: (String) -> Unit
) {
    if (!isOpen) return
    val context = LocalContext.current
    var rawIcs by remember { mutableStateOf("") }
    val preview = remember(rawIcs) { FieldhouseV340Logic.parseIcsCalendarEvents(rawIcs) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!content.isNullOrBlank()) {
                    rawIcs = content
                    if (FieldhouseV340Logic.parseIcsCalendarEvents(content).isEmpty()) {
                        onToast("No VEVENT entries found in selected .ics file")
                    }
                }
            }.onFailure {
                onToast("Could not read .ics calendar file")
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                StatusCapsule(
                    text = "SCOUTBOOK PLUS · TROOPWEBHOST · HMC",
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text("Import .ics Calendar Feed", fontWeight = FontWeight.ExtraBold)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Auto-classifies Frontier District & Troop 377 events and strips personal attendee emails (strictly zero PII).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallActionPill(
                        text = "Pick .ics File",
                        icon = Icons.Rounded.UploadFile,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        onClick = {
                            filePicker.launch(arrayOf("text/calendar", "application/ics", "*/*"))
                        }
                    )
                    SmallActionPill(
                        text = "Paste Clipboard",
                        icon = Icons.Rounded.ContentPaste,
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                            if (clip.isNotBlank()) rawIcs = clip else onToast("Clipboard is empty")
                        }
                    )
                }

                ModernTextField(
                    value = rawIcs,
                    onValueChange = { rawIcs = it },
                    label = "BEGIN:VCALENDAR ... END:VCALENDAR",
                    singleLine = false,
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                if (preview.isNotEmpty()) {
                    TonalListTile {
                        Text(
                            "READY TO IMPORT (${preview.size} EVENT${if (preview.size == 1) "" else "S"})",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF6EE7B7),
                            fontWeight = FontWeight.ExtraBold
                        )
                        preview.take(6).forEach { ev ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    ev.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    maxLines = 1
                                )
                                Text(
                                    "${ev.date} · ${ev.category}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = preview.isNotEmpty(),
                onClick = {
                    onImportEvents(preview)
                    rawIcs = ""
                    onDismiss()
                },
                shape = CircleShape
            ) {
                Text(
                    if (preview.isNotEmpty()) "Import (${preview.size})" else "Import",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
