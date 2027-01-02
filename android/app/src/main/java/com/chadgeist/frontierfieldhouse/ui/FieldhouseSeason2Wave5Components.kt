package com.chadgeist.frontierfieldhouse.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chadgeist.frontierfieldhouse.model.*
import com.chadgeist.frontierfieldhouse.ui.components.BentoCard
import com.chadgeist.frontierfieldhouse.ui.components.SmallActionPill
import com.chadgeist.frontierfieldhouse.ui.components.TonalListTile
import com.chadgeist.frontierfieldhouse.ui.theme.Gold400
import com.chadgeist.frontierfieldhouse.ui.theme.Pine950
import com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave5Logic
import java.time.Instant

private val EmeraldCommandOk = Color(0xFF34D399)
private val RoseCommandAlert = Color(0xFFFB7185)

private fun copyFieldClipS2W5(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

// ============================================================================
// 1. UNIFIED "TONIGHT'S MISSION" COMMAND BAR & 14-DAY PRIORITY INBOX
// ============================================================================

@Composable
fun TonightsMissionCommandBentoBar(
    state: FieldhouseState,
    onUpdateSeason2Wave5: (Season2Wave5OperationsStateKt) -> Unit,
    onUpdateSeason2Wave10: ((Season2Wave10OperationsStateKt) -> Unit)? = null,
    onNavigateTarget: (tabKey: String, unitId: String?) -> Unit,
    onOpenContactLogger: (unitTarget: String?, prefillGoal: String?) -> Unit,
    onOpenGlobalSearch: () -> Unit,
    onOpenMyScoutingQueue: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val s2w5 = state.season2Wave5Operations
    val s2w10 = state.season2Wave10Operations
    var showInboxDialog by remember { mutableStateOf(false) }

    // Auto-heal persisted commandCenterExpanded=true so saved state or Firestore sync can never trap viewport height
    LaunchedEffect(s2w5.commandCenterExpanded) {
        if (s2w5.commandCenterExpanded) {
            onUpdateSeason2Wave5(s2w5.copy(commandCenterExpanded = false))
        }
    }

    val seasonalEval = remember(s2w10) {
        com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave10Logic.evaluateActiveSeasonalLens(state)
    }
    val inboxEval = remember(
        s2w5,
        state.units,
        state.contacts,
        state.milestones,
        state.hmsrCamp,
        state.frontierOnlyFilter
    ) {
        FieldhouseSeason2Wave5Logic.evaluateCrossRolePriorityInbox(state)
    }

    var newPinTitle by remember { mutableStateOf("") }
    var newPinScope by remember { mutableStateOf("units") }
    var newPinDate by remember { mutableStateOf("") }

    val effectiveMeta = FieldhouseSeason2Wave5Logic.MISSION_MODES
        .firstOrNull { it.id == inboxEval.effectiveMissionMode }
        ?: FieldhouseSeason2Wave5Logic.MISSION_MODES[1]

    Surface(
        shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MISSION • ${seasonalEval.meta.wristBadge}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Gold400,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallActionPill(
                        text = "Search",
                        icon = Icons.Rounded.Search,
                        onClick = onOpenGlobalSearch
                    )
                    when (inboxEval.effectiveMissionMode) {
                        "unit-visit" -> SmallActionPill(
                            text = "+ Log Visit",
                            containerColor = Gold400,
                            contentColor = Pine950,
                            onClick = { onOpenContactLogger(null, null) }
                        )
                        "oley-rt" -> SmallActionPill(
                            text = "RT Agenda",
                            containerColor = Gold400,
                            contentColor = Pine950,
                            onClick = { onNavigateTarget("roundtable", null) }
                        )
                        "district-field" -> SmallActionPill(
                            text = "Field HQ",
                            containerColor = Gold400,
                            contentColor = Pine950,
                            onClick = { onNavigateTarget("roundtable", null) }
                        )
                        "troop-377" -> SmallActionPill(
                            text = "T377 Gate",
                            containerColor = Gold400,
                            contentColor = Pine950,
                            onClick = { onNavigateTarget("troop377", null) }
                        )
                    }
                    SmallActionPill(
                        text = "Inbox (${inboxEval.items.size})",
                        containerColor = if (inboxEval.items.isNotEmpty()) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (inboxEval.items.isNotEmpty()) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                        onClick = { showInboxDialog = true }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FieldhouseSeason2Wave5Logic.MISSION_MODES.forEach { m ->
                    val isSel = s2w5.activeMissionMode == m.id
                    SmallActionPill(
                        text = m.shortLabel,
                        containerColor = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        onClick = {
                            onUpdateSeason2Wave5(s2w5.copy(activeMissionMode = m.id, commandCenterExpanded = false))
                            if (m.id != "auto") {
                                onNavigateTarget(m.targetTabKey, null)
                            }
                        }
                    )
                }

                if (onUpdateSeason2Wave10 != null) {
                    Text(
                        text = "• SEASON:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.ExtraBold
                    )
                    val isAuto = s2w10.seasonalLensMode == "auto"
                    SmallActionPill(
                        text = "Auto (${seasonalEval.meta.wristBadge})",
                        containerColor = if (isAuto) Gold400 else MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = if (isAuto) Pine950 else MaterialTheme.colorScheme.onSurface,
                        onClick = {
                            onUpdateSeason2Wave10(s2w10.copy(seasonalLensMode = "auto"))
                            onToast("Auto Seasonal Lens (${seasonalEval.meta.shortLabel})")
                        }
                    )
                    com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave10Logic.SEASONAL_LENS_CATALOG.forEach { lens ->
                        val sel = s2w10.seasonalLensMode == lens.id
                        SmallActionPill(
                            text = lens.wristBadge,
                            containerColor = if (sel) Gold400 else MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = if (sel) Pine950 else MaterialTheme.colorScheme.onSurface,
                            onClick = {
                                onUpdateSeason2Wave10(s2w10.copy(seasonalLensMode = lens.id))
                                onToast("Seasonal Lens: ${lens.shortLabel}")
                            }
                        )
                    }
                }
            }

            Text(
                text = "${effectiveMeta.shortLabel}: ${inboxEval.effectiveMissionHeadline}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    if (showInboxDialog) {
        AlertDialog(
            onDismissRequest = { showInboxDialog = false },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "14-Day Priority Inbox (${inboxEval.items.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Gold400,
                        modifier = Modifier.weight(1f)
                    )
                    SmallActionPill(
                        text = "Copy Plan",
                        icon = Icons.Rounded.ContentCopy,
                        onClick = {
                            val txt = FieldhouseSeason2Wave5Logic.buildPriorityInboxGameplanText(state)
                            copyFieldClipS2W5(context, "14-Day Scouting Gameplan", txt)
                            onToast("Copied 14-Day Cross-Role Scouting Gameplan")
                        }
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 440.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newPinTitle,
                        onValueChange = { newPinTitle = it },
                        label = { Text("Pin Tonight's Priority") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            "units" to "My 6 Units",
                            "roundtable" to "Frontier RT",
                            "troop377" to "Troop 377F"
                        ).forEach { (k, lbl) ->
                            FilterChip(
                                selected = newPinScope == k,
                                onClick = { newPinScope = k },
                                label = { Text(lbl) }
                            )
                        }
                        SmallActionPill(
                            text = "+ Pin Item",
                            containerColor = Gold400,
                            contentColor = Pine950,
                            onClick = {
                                val clean = newPinTitle.trim()
                                if (clean.isNotEmpty()) {
                                    val created = PinnedMissionPriorityItemKt(
                                        id = "pin-${System.currentTimeMillis()}",
                                        title = clean,
                                        roleScope = newPinScope,
                                        dueDate = newPinDate.trim(),
                                        completed = false,
                                        updatedAt = Instant.now().toString()
                                    )
                                    onUpdateSeason2Wave5(
                                        s2w5.copy(
                                            commandCenterExpanded = false,
                                            pinnedPriorities = listOf(created) + s2w5.pinnedPriorities
                                        )
                                    )
                                    newPinTitle = ""
                                    newPinDate = ""
                                    onToast("Pinned priority to Tonight’s Mission Inbox")
                                }
                            }
                        )
                    }

                    if (inboxEval.items.isEmpty()) {
                        Text(
                            text = "All 14-day queues across your 6 units, Oley Roundtable, and Troop 377F are clear.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        inboxEval.items.take(12).forEach { item ->
                            TonalListTile(
                                onClick = {
                                    showInboxDialog = false
                                    if (item.sourceKind == "my-scouting") {
                                        onOpenMyScoutingQueue()
                                    } else {
                                        onNavigateTarget(item.targetTabKey, item.targetUnitId)
                                    }
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${item.roleBadge} • ${item.dueBadge}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (item.urgencyRank == 0) RoseCommandAlert else Gold400,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    SmallActionPill(
                                        text = if (item.isPinnedCustom) "Done ✓" else "Hide",
                                        onClick = {
                                            if (item.isPinnedCustom) {
                                                onUpdateSeason2Wave5(
                                                    s2w5.copy(
                                                        commandCenterExpanded = false,
                                                        pinnedPriorities = s2w5.pinnedPriorities.filterNot { it.id == item.id }
                                                    )
                                                )
                                            } else {
                                                onUpdateSeason2Wave5(
                                                    s2w5.copy(
                                                        commandCenterExpanded = false,
                                                        dismissedAutoPriorityIds = (s2w5.dismissedAutoPriorityIds + item.id).distinct()
                                                    )
                                                )
                                            }
                                        }
                                    )
                                }
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showInboxDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}

// ============================================================================
// 2. GLOBAL SUB-10MS OFFLINE SEARCH DIALOG (6 UNITS + 44 FRONTIER + 2027 GTSS)
// ============================================================================

@Composable
fun GlobalFieldhouseSearchDialog(
    isOpen: Boolean,
    state: FieldhouseState,
    onDismiss: () -> Unit,
    onNavigateResult: (tabKey: String, unitId: String?) -> Unit
) {
    if (!isOpen) return
    var query by remember { mutableStateOf("") }
    val results = remember(state, query) {
        FieldhouseSeason2Wave5Logic.searchFieldhouseGlobalIndex(state, query, 24)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Instant Fieldhouse Search",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Unit #, leader, BALOO, heater ban, HMSR...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (query.isBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("358", "585", "BALOO", "Tenting", "Heater", "HMSR", "377F").forEach { chip ->
                            FilterChip(
                                selected = false,
                                onClick = { query = chip },
                                label = { Text(chip) }
                            )
                        }
                    }
                } else if (results.isEmpty()) {
                    Text(
                        text = "No offline matches for \"$query\".",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    results.forEach { res ->
                        TonalListTile(
                            onClick = {
                                onNavigateResult(res.targetTabKey, res.targetUnitId)
                                onDismiss()
                            }
                        ) {
                            Text(
                                text = "${res.category} • ${res.badge}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Gold400,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = res.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = res.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

// ============================================================================
// 3. DETERMINISTIC SMART COACHING SUGGESTION ENGINE BENTO CARD
// ============================================================================

@Composable
fun SmartCoachingSuggestionEngineBentoCard(
    state: FieldhouseState,
    scopedUnitId: String? = null,
    onStartCoachingContact: (unitId: String, collaborativeGoal: String, followUpAction: String) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val summary = remember(
        state.units,
        state.contacts,
        state.season2Wave3Operations,
        state.season2Wave4Operations
    ) {
        FieldhouseSeason2Wave5Logic.evaluateSmartCoachingSuggestions(state)
    }
    val rows = remember(summary.suggestions, scopedUnitId) {
        if (scopedUnitId != null) summary.suggestions.filter { it.unitId == scopedUnitId }
        else summary.suggestions
    }

    BentoCard {
        Text(
            text = "COLLABORATIVE UNIT COACHING ADVISOR",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Smart Next-Question Prompts from Entered Metrics & Visit Cadence",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${summary.configuredUnitsCount}/6 units with baseline data • ${summary.highPriorityCount} high-attention touchpoint(s)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        rows.forEach { row ->
            TonalListTile {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${row.badgeLabel} (${row.programType})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Gold400
                    )
                    Text(
                        text = row.signalBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = when (row.urgencyLevel) {
                            "high" -> RoseCommandAlert
                            "medium" -> Gold400
                            else -> EmeraldCommandOk
                        },
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = row.observedFact,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "Suggested Question: \"${row.collaborativeQuestion}\"",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Next: ${row.suggestedFollowUp}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(8.dp))
                    SmallActionPill(
                        text = "Prefill Log →",
                        containerColor = Gold400,
                        contentColor = Pine950,
                        onClick = {
                            onStartCoachingContact(
                                row.unitId,
                                row.collaborativeQuestion,
                                row.suggestedFollowUp
                            )
                        }
                    )
                }
            }
        }

        SmallActionPill(
            text = "Copy Coaching Prep Sheet",
            icon = Icons.Rounded.ContentCopy,
            onClick = {
                val txt = FieldhouseSeason2Wave5Logic.buildSmartCoachingPrepBriefText(state, scopedUnitId)
                copyFieldClipS2W5(context, "Collaborative Coaching Prep", txt)
                onToast("Copied Collaborative Coaching Prep Sheet")
            }
        )
    }
}
