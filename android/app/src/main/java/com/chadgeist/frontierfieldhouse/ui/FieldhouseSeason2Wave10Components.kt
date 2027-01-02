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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chadgeist.frontierfieldhouse.model.*
import com.chadgeist.frontierfieldhouse.ui.components.BentoCard
import com.chadgeist.frontierfieldhouse.ui.components.SmallActionPill
import com.chadgeist.frontierfieldhouse.ui.components.TonalListTile
import com.chadgeist.frontierfieldhouse.ui.theme.Gold400
import com.chadgeist.frontierfieldhouse.ui.theme.Pine950
import com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave10Logic
import com.chadgeist.frontierfieldhouse.util.FieldhouseWave5Logic
import java.time.Instant
import java.time.LocalDate

private val EmeraldOkW10 = Color(0xFF34D399)

private fun copyFieldClipW10(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

@Composable
fun SeasonalModesAndMultiYearArchiveBentoCard(
    state: FieldhouseState,
    onUpdateSeason2Wave10: (Season2Wave10OperationsStateKt) -> Unit,
    onApplyRolledForwardState: (FieldhouseState, String) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val s2w10 = state.season2Wave10Operations
    val activeLens = remember(state) {
        FieldhouseSeason2Wave10Logic.evaluateActiveSeasonalLens(state)
    }
    val yoy = remember(state) {
        FieldhouseSeason2Wave10Logic.evaluateYearOverYearComparison(state)
    }

    var subTab by remember { mutableStateOf("seasonal") }
    val initialNext = remember(s2w10.activeSeasonLabel) {
        FieldhouseSeason2Wave10Logic.suggestNextScoutingSeasonLabel(s2w10.activeSeasonLabel)
    }
    var nextSeasonInput by remember(initialNext) { mutableStateOf(initialNext) }
    var rollHighlightsInput by remember { mutableStateOf("") }
    var confirmRollStep by remember { mutableStateOf(false) }

    // Manual Prior-Year Baseline builder (clean-slate friendly!)
    var showBaselineForm by remember { mutableStateOf(false) }
    var baseLabel by remember { mutableStateOf("2025-2026 Scouting Year") }
    var baseContactsText by remember { mutableStateOf("0") }
    var baseFivePlusText by remember { mutableStateOf("0") }
    var baseRtPeakText by remember { mutableStateOf("0") }
    var baseRtAvgText by remember { mutableStateOf("0") }
    var baseOutingsText by remember { mutableStateOf("0") }
    var baseHmsrText by remember { mutableStateOf("0") }

    val preview = remember(state, nextSeasonInput) {
        FieldhouseSeason2Wave10Logic.previewSeasonRollForward(state, nextSeasonInput)
    }

    BentoCard {
        Text(
            text = "SEASONAL LENS, MULTI-YEAR ARCHIVE & YoY COMPARISON",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${activeLens.meta.wristBadge} • ${activeLens.activeSeasonLabel}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = activeLens.meta.headline,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "seasonal" to "Seasonal Lens",
                "yoy" to "YoY Comparison (${s2w10.archivedSeasons.size})",
                "roll" to "Roll-Forward Wizard"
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

        if (subTab == "seasonal") {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val isAuto = s2w10.seasonalLensMode == "auto"
                SmallActionPill(
                    text = "Auto (${activeLens.meta.wristBadge})",
                    containerColor = if (isAuto) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = if (isAuto) EmeraldOkW10 else MaterialTheme.colorScheme.onSurface,
                    onClick = {
                        onUpdateSeason2Wave10(s2w10.copy(seasonalLensMode = "auto"))
                        onToast("Auto Seasonal Lens (${activeLens.meta.shortLabel})")
                    }
                )
                FieldhouseSeason2Wave10Logic.SEASONAL_LENS_CATALOG.forEach { lens ->
                    val sel = s2w10.seasonalLensMode == lens.id
                    SmallActionPill(
                        text = "${lens.wristBadge} ${lens.shortLabel}",
                        containerColor = if (sel) Gold400 else MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = if (sel) Pine950 else MaterialTheme.colorScheme.onSurface,
                        onClick = {
                            onUpdateSeason2Wave10(s2w10.copy(seasonalLensMode = lens.id))
                            onToast("Seasonal Lens: ${lens.shortLabel}")
                        }
                    )
                }
            }

            TonalListTile {
                Text(
                    text = "Seasonal Coaching Focus (${activeLens.meta.shortLabel})",
                    style = MaterialTheme.typography.labelMedium,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = activeLens.meta.coachingFocusPrompt,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            OutlinedTextField(
                value = s2w10.activeSeasonLabel,
                onValueChange = { onUpdateSeason2Wave10(s2w10.copy(activeSeasonLabel = it)) },
                label = { Text("Active Scouting Year Label") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (subTab == "yoy") {
            if (s2w10.archivedSeasons.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    s2w10.archivedSeasons.forEach { arch ->
                        val active = (s2w10.selectedComparisonArchiveId == arch.id) ||
                            (s2w10.selectedComparisonArchiveId.isBlank() && s2w10.archivedSeasons.first().id == arch.id)
                        SmallActionPill(
                            text = arch.seasonLabel,
                            containerColor = if (active) Gold400 else MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = if (active) Pine950 else MaterialTheme.colorScheme.onSurface,
                            onClick = {
                                onUpdateSeason2Wave10(s2w10.copy(selectedComparisonArchiveId = arch.id))
                            }
                        )
                    }
                }
            }

            TonalListTile {
                Text(
                    text = "6-Unit Contacts: ${yoy.totalContactsLive} vs. ${yoy.totalContactsArchived} (${if (yoy.totalContactsDelta > 0) "+${yoy.totalContactsDelta}" else "${yoy.totalContactsDelta}"})",
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "5+ Goal Units: ${yoy.fivePlusUnitsLive}/6 vs. ${yoy.fivePlusUnitsArchived}/6",
                    style = MaterialTheme.typography.bodySmall,
                    color = EmeraldOkW10
                )
                yoy.unitRows.forEach { row ->
                    val dStr = if (row.deltaContacts > 0) "+${row.deltaContacts}" else "${row.deltaContacts}"
                    Text(
                        text = "• ${row.badgeLabel}: ${row.liveContacts} vs. ${row.archivedContacts} ($dStr) • ${row.liveMetrics}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            TonalListTile {
                Text(
                    text = "Oley RT Peak: ${yoy.rtPeakLive}/44 vs. ${yoy.rtPeakArchived}/44 • Avg ${yoy.rtAvgLive}/44 vs. ${yoy.rtAvgArchived}/44",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Troop 377F: ${yoy.troopOutingsLive} vs. ${yoy.troopOutingsArchived} Outings • HMSR Scouts ${yoy.troopHmsrYouthLive} vs. ${yoy.troopHmsrYouthArchived} • ${yoy.troopServiceHoursLive}h Service",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallActionPill(
                    text = "Copy Sanitized YoY Brief",
                    icon = Icons.Rounded.ContentCopy,
                    containerColor = Gold400,
                    contentColor = Pine950,
                    onClick = {
                        val txt = FieldhouseSeason2Wave10Logic.buildYearOverYearExecutiveBriefText(state)
                        copyFieldClipW10(context, "Fieldhouse YoY Brief", txt)
                        onToast("Copied sanitized YoY Executive Summary")
                    }
                )
                SmallActionPill(
                    text = if (showBaselineForm) "Hide Baseline Form" else "+ Prior-Year Baseline",
                    onClick = { showBaselineForm = !showBaselineForm }
                )
            }

            if (showBaselineForm) {
                TonalListTile {
                    Text(
                        text = "Record Authentic Prior-Season Baseline (Zero Fake Pre-Seeds)",
                        style = MaterialTheme.typography.labelMedium,
                        color = Gold400,
                        fontWeight = FontWeight.ExtraBold
                    )
                    OutlinedTextField(
                        value = baseLabel,
                        onValueChange = { baseLabel = it },
                        label = { Text("Prior Season Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = baseContactsText,
                            onValueChange = { baseContactsText = it },
                            label = { Text("6-Unit Visits") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = baseFivePlusText,
                            onValueChange = { baseFivePlusText = it },
                            label = { Text("5+ Units (0-6)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = baseRtPeakText,
                            onValueChange = { baseRtPeakText = it },
                            label = { Text("RT Peak (/44)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = baseRtAvgText,
                            onValueChange = { baseRtAvgText = it },
                            label = { Text("RT Avg (/44)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = baseOutingsText,
                            onValueChange = { baseOutingsText = it },
                            label = { Text("T377 Outings") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = baseHmsrText,
                            onValueChange = { baseHmsrText = it },
                            label = { Text("HMSR Scouts") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    SmallActionPill(
                        text = "Save Prior-Year Baseline",
                        containerColor = Gold400,
                        contentColor = Pine950,
                        onClick = {
                            val clean = baseLabel.trim()
                            if (clean.isNotBlank()) {
                                val totC = maxOf(0, baseContactsText.toIntOrNull() ?: 0)
                                val perU = totC / 6
                                val rem = totC % 6
                                val uMap = FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.mapIndexed { idx, sp ->
                                    sp.unitId to (perU + if (idx < rem) 1 else 0)
                                }.toMap()
                                val rec = ArchivedScoutingSeasonRecordKt(
                                    id = "season-base-${System.currentTimeMillis()}",
                                    seasonLabel = clean,
                                    archivedDateIso = LocalDate.now().toString(),
                                    unitContactsByUnit = uMap,
                                    totalPortfolioContacts = totC,
                                    unitsAtFivePlusCount = (baseFivePlusText.toIntOrNull() ?: 0).coerceIn(0, 6),
                                    rtPeakUnitsPresentCount = (baseRtPeakText.toIntOrNull() ?: 0).coerceIn(0, 44),
                                    rtAverageUnitsPresentCount = (baseRtAvgText.toIntOrNull() ?: 0).coerceIn(0, 44),
                                    troop377OutingsCount = maxOf(0, baseOutingsText.toIntOrNull() ?: 0),
                                    troop377HmsrYouthCount = maxOf(0, baseHmsrText.toIntOrNull() ?: 0),
                                    seasonHighlightsNote = "Recorded prior-season baseline",
                                    updatedAt = Instant.now().toString()
                                )
                                val nextList = listOf(rec) + s2w10.archivedSeasons.filterNot {
                                    it.seasonLabel.equals(clean, ignoreCase = true)
                                }
                                onUpdateSeason2Wave10(
                                    s2w10.copy(
                                        archivedSeasons = nextList,
                                        selectedComparisonArchiveId = rec.id
                                    )
                                )
                                showBaselineForm = false
                                onToast("Saved $clean baseline")
                            }
                        }
                    )
                }
            }
        }

        if (subTab == "roll") {
            TonalListTile {
                Text(
                    text = "Archive \"${preview.archivingSeasonLabel}\" → Start \"${preview.nextSeasonLabel}\"",
                    style = MaterialTheme.typography.labelLarge,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Preserves all ${preview.preservedUnitsCount} units, ${preview.preservedKeyLeadersCount} Key-3 leaders, meeting nights, chartered partners, Troop 377F adult leaders, and ${preview.preservedRtVenue}.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "To Archive: ${preview.liveStatsToArchive.totalPortfolioContacts} Visits (${preview.liveStatsToArchive.unitsAtFivePlusCount}/6 at 5+) • RT Peak ${preview.liveStatsToArchive.rtPeakUnitsPresentCount}/44 • T377 ${preview.liveStatsToArchive.troop377OutingsCount} Outings",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = EmeraldOkW10
                )
            }

            OutlinedTextField(
                value = nextSeasonInput,
                onValueChange = {
                    nextSeasonInput = it
                    confirmRollStep = false
                },
                label = { Text("Incoming Scouting Year Label") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = rollHighlightsInput,
                onValueChange = { rollHighlightsInput = it },
                label = { Text("Season Highlights Note (Sanitized, No PII)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Checkbox(
                    checked = s2w10.resetAnnualCheckboxesOnRollForward,
                    onCheckedChange = {
                        onUpdateSeason2Wave10(s2w10.copy(resetAnnualCheckboxesOnRollForward = it))
                    }
                )
                Text(
                    text = "Reset annual transient checkmarks (renewal checklist, tonight's RT roll-call & HMSR daily check-ins)",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            if (!confirmRollStep) {
                SmallActionPill(
                    text = "Preview & Confirm Season Roll-Forward",
                    containerColor = Gold400,
                    contentColor = Pine950,
                    onClick = { confirmRollStep = true }
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallActionPill(
                        text = "Confirm Archive & Roll Forward Now ✓",
                        containerColor = EmeraldOkW10,
                        contentColor = Pine950,
                        onClick = {
                            val (rolled, archived) = FieldhouseSeason2Wave10Logic.executeSeasonRollForward(
                                state = state,
                                nextSeasonLabelOverride = nextSeasonInput,
                                seasonHighlightsNote = rollHighlightsInput,
                                resetAnnualCheckboxesOverride = s2w10.resetAnnualCheckboxesOnRollForward
                            )
                            onApplyRolledForwardState(rolled, archived.seasonLabel)
                            confirmRollStep = false
                            rollHighlightsInput = ""
                            subTab = "yoy"
                        }
                    )
                    SmallActionPill(
                        text = "Cancel",
                        onClick = { confirmRollStep = false }
                    )
                }
            }
        }
    }
}
