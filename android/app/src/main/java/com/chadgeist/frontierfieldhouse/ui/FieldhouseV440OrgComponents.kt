package com.chadgeist.frontierfieldhouse.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chadgeist.frontierfieldhouse.data.FieldhouseSeedAndCodec
import com.chadgeist.frontierfieldhouse.model.*
import com.chadgeist.frontierfieldhouse.ui.components.*
import com.chadgeist.frontierfieldhouse.ui.theme.Gold400
import com.chadgeist.frontierfieldhouse.ui.theme.Pine950
import com.chadgeist.frontierfieldhouse.util.FieldhouseCoachingAndReport
import com.chadgeist.frontierfieldhouse.util.FieldhouseV430CommandLogic
import java.time.Instant

data class OrgPillMetaKt(
    val orgId: String,
    val shortLabel: String,
    val groupLabel: String,
    val targetTab: FieldhouseTab,
    val unitId: String? = null,
    val rtSection: String? = null
)

val V440_ORG_WORKSPACES: List<OrgPillMetaKt> = listOf(
    OrgPillMetaKt("uc-portfolio", "All 6 Rollup", "UC Portfolio", FieldhouseTab.UNITS),
    OrgPillMetaKt("unit:pack-307", "Pack 307F", "Unit Commissioner", FieldhouseTab.UNITS, unitId = "pack-307"),
    OrgPillMetaKt("unit:pack-333", "Pack 333F", "Unit Commissioner", FieldhouseTab.UNITS, unitId = "pack-333"),
    OrgPillMetaKt("unit:pack-358", "Pack 358B", "Unit Commissioner", FieldhouseTab.UNITS, unitId = "pack-358"),
    OrgPillMetaKt("unit:troop-358", "Troop 358B", "Unit Commissioner", FieldhouseTab.UNITS, unitId = "troop-358"),
    OrgPillMetaKt("unit:pack-585", "Pack 585F", "Unit Commissioner", FieldhouseTab.UNITS, unitId = "pack-585"),
    OrgPillMetaKt("unit:troop-585", "Troop 585F", "Unit Commissioner", FieldhouseTab.UNITS, unitId = "troop-585"),
    OrgPillMetaKt("district-rt", "Oley RT", "Frontier District", FieldhouseTab.ROUNDTABLE, rtSection = "cadence"),
    OrgPillMetaKt("district-events", "Events & Mayor", "Frontier District", FieldhouseTab.ROUNDTABLE, rtSection = "activities"),
    OrgPillMetaKt("district-directory", "44-Unit Dir", "Frontier District", FieldhouseTab.ROUNDTABLE, rtSection = "directory"),
    OrgPillMetaKt("troop-377", "Troop 377F", "ASM & Events", FieldhouseTab.TROOP_377),
    OrgPillMetaKt("policy-2027", "2027 Policy", "Scouting America", FieldhouseTab.POLICY_2027)
)

fun officialUnitCodeForId(unitId: String): String = when (unitId) {
    "pack-307" -> "307F"
    "pack-333" -> "333F"
    "pack-358" -> "358B"
    "troop-358" -> "358B"
    "pack-585" -> "585F"
    "troop-585" -> "585F"
    else -> "05"
}

private fun v440Copy(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
}

@Composable
fun OrganizationWorkspaceSwitcherBar(
    state: FieldhouseState,
    activeOrgId: String,
    showCockpitDrawer: Boolean,
    capturedBeansCount: Int,
    onSelectOrg: (OrgPillMetaKt) -> Unit,
    onToggleCockpitDrawer: () -> Unit,
    onOpenDreambeansSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tap = rememberHapticTap()
    val daysByUnitId = remember(state.units, state.contacts) {
        state.units.associate { u ->
            val lastDate = state.contacts
                .filter { it.unitId == u.id }
                .maxByOrNull { it.contactDate }
                ?.contactDate
            u.id to FieldhouseDomainLogic.daysSinceContact(lastDate)
        }
    }

    val activeMeta = V440_ORG_WORKSPACES.firstOrNull { it.orgId == activeOrgId }
        ?: V440_ORG_WORKSPACES.first()

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Gold400.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = activeMeta.groupLabel.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Gold400,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = activeMeta.shortLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallActionPill(
                        text = if (showCockpitDrawer) "Cockpit ▲" else "⚡ Cockpit",
                        containerColor = if (showCockpitDrawer) Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (showCockpitDrawer) Pine950 else MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = {
                            tap()
                            onToggleCockpitDrawer()
                        }
                    )
                    SmallActionPill(
                        text = if (capturedBeansCount > 0) "☕ Sparks ($capturedBeansCount)" else "☕ Sparks",
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = {
                            tap()
                            onOpenDreambeansSheet()
                        }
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
                V440_ORG_WORKSPACES.forEach { org ->
                    val isSelected = org.orgId == activeOrgId
                    val days = org.unitId?.let { daysByUnitId[it] }
                    val dotColor = when {
                        org.unitId == null -> null
                        days == null || days >= 35L -> Color(0xFFF87171)
                        days >= 25L -> Color(0xFFFBBF24)
                        else -> Color(0xFF34D399)
                    }

                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            .border(
                                width = if (isSelected) 0.dp else 1.dp,
                                color = if (isSelected) Color.Transparent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                shape = CircleShape
                            )
                            .clickable {
                                tap()
                                onSelectOrg(org)
                            }
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (dotColor != null) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) Pine950 else dotColor)
                            )
                        }
                        Text(
                            text = org.shortLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SingleUnitDedicatedAndroidView(
    unit: FrontierUnit,
    logs: List<UnitContactEntry>,
    daysSince: Long?,
    annualCount: Int,
    state: FieldhouseState,
    onUpdateState: (FieldhouseState) -> Unit,
    onBackToPortfolio: () -> Unit,
    onSwitchSiblingUnit: (String) -> Unit,
    onOpenContactLogger: (String, ContactPrefillKt?) -> Unit,
    onOpenQrSheet: (AndroidQrSheetPayload) -> Unit,
    onScheduleVisit: (FrontierUnit) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var unitSubTab by remember(unit.id) { mutableStateOf("overview") }

    val siblingUnit = remember(unit.id, state.units) {
        if (!unit.pairedGroup.isNullOrBlank()) {
            state.units.firstOrNull { it.pairedGroup == unit.pairedGroup && it.id != unit.id }
        } else null
    }

    val unitCode = officialUnitCodeForId(unit.id)
    val urgencyTier = FieldhouseDomainLogic.contactUrgencyTier(daysSince)
    val badgeBg = when (urgencyTier) {
        0 -> Color(0xFF14532D)
        1 -> Color(0xFF78350F)
        else -> Color(0xFF7F1D1D)
    }
    val badgeFg = when (urgencyTier) {
        0 -> Color(0xFF86EFAC)
        1 -> Color(0xFFFDE68A)
        else -> Color(0xFFFCA5A5)
    }
    val daysLabel = if (daysSince == null) "No logs yet" else "${daysSince}d since contact"

    val corItem = state.fieldOpsV430.corTriageByUnit[unit.id] ?: UnitJan1CorTriageItemKt(unitId = unit.id)
    val daysToJan1 = remember { FieldhouseV430CommandLogic.computeDaysUntilJan1Cutover() }

    fun updateCorItem(updated: UnitJan1CorTriageItemKt) {
        val nextMap = state.fieldOpsV430.corTriageByUnit.toMutableMap().apply {
            put(unit.id, updated)
        }
        onUpdateState(
            state.copy(
                fieldOpsV430 = state.fieldOpsV430.copy(corTriageByUnit = nextMap)
            )
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BentoCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SmallActionPill(
                        text = "← All 6 Rollup",
                        onClick = onBackToPortfolio
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (siblingUnit != null) {
                            SmallActionPill(
                                text = "⇄ ${siblingUnit.unitType} ${officialUnitCodeForId(siblingUnit.id)}",
                                onClick = { onSwitchSiblingUnit(siblingUnit.id) }
                            )
                        }
                        StatusCapsule(
                            text = daysLabel,
                            containerColor = badgeBg,
                            contentColor = badgeFg
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "DEDICATED UNIT WORKSPACE · FRONTIER DISTRICT 05 ($unitCode)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Gold400,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${unit.name} ($unitCode)",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${FieldhouseSeedAndCodec.cleanMeetingNight(unit.meetingNight)} · ${unit.meetingLocation}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExpressivePrimaryButton(
                        text = "+ Log ${unit.name} Visit",
                        icon = Icons.Rounded.EditNote,
                        onClick = { onOpenContactLogger(unit.id, null) },
                        modifier = Modifier.weight(1f)
                    )
                    if (!unit.pairedGroup.isNullOrBlank()) {
                        SmallActionPill(
                            text = "+ Paired ${unit.pairedGroup}",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            onClick = { onOpenContactLogger("paired-${unit.pairedGroup}", null) }
                        )
                    }
                    SmallActionPill(
                        text = "Maps",
                        icon = Icons.Rounded.NearMe,
                        onClick = {
                            FieldhouseCoachingAndReport.openGoogleMapsNavigation(
                                context,
                                unit.meetingAddress.ifBlank { unit.meetingLocation }
                            )
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Annual Contacts: $annualCount/${unit.annualTargetContacts}+",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "Health Pulse: ${"%.1f".format(unit.health.average)}/5.0",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        item {
            SegmentedSubViewBar(
                items = listOf(
                    "overview" to "Health & Key-3",
                    "service_plan" to "Goals & Jan 1",
                    "voice_logs" to "Voice & Visits (${logs.size})"
                ),
                selectedId = unitSubTab,
                onSelect = { unitSubTab = it }
            )
        }

        when (unitSubTab) {
            "overview" -> {
                item {
                    BentoCard {
                        UnitDossierContent(
                            unit = unit,
                            logs = logs,
                            daysSince = daysSince,
                            state = state,
                            onUpdateState = onUpdateState,
                            onOpenContactLogger = onOpenContactLogger,
                            onOpenQrSheet = onOpenQrSheet,
                            onScheduleVisit = onScheduleVisit,
                            onToast = onToast
                        )
                    }
                }
            }

            "service_plan" -> {
                item {
                    BentoCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "JAN 1, 2027 ZERO-GRACE CUTOVER & COR SIGNOFF",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Gold400,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "${unit.name} Charter & Key-3 Readiness",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            StatusCapsule(
                                text = if (daysToJan1 > 0) "${daysToJan1}d to Jan 1" else "Jan 1 Active"
                            )
                        }

                        TonalListTile {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        updateCorItem(corItem.copy(corSignoffReady = !corItem.corSignoffReady))
                                    },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = corItem.corSignoffReady,
                                    onCheckedChange = {
                                        updateCorItem(corItem.copy(corSignoffReady = it))
                                    }
                                )
                                Text(
                                    text = "Chartered Organization Rep (COR) Annual Agreement Signed",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        updateCorItem(
                                            corItem.copy(
                                                key3ActiveAndSafeguardingCurrent = !corItem.key3ActiveAndSafeguardingCurrent
                                            )
                                        )
                                    },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = corItem.key3ActiveAndSafeguardingCurrent,
                                    onCheckedChange = {
                                        updateCorItem(corItem.copy(key3ActiveAndSafeguardingCurrent = it))
                                    }
                                )
                                Text(
                                    text = "Key-3 Unexpired & SAFEguarding Youth Current for Jan 1, 2027",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        updateCorItem(corItem.copy(feb2028CycleBriefed = !corItem.feb2028CycleBriefed))
                                    },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = corItem.feb2028CycleBriefed,
                                    onCheckedChange = {
                                        updateCorItem(corItem.copy(feb2028CycleBriefed = it))
                                    }
                                )
                                Text(
                                    text = "Briefed Key-3 on Common Feb 2028 Unit-Managed Renewal Cycle",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Paid Council Sync Exceptions (Counts Only — No PII)",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SmallActionPill(
                                        text = "−",
                                        onClick = {
                                            updateCorItem(
                                                corItem.copy(
                                                    councilSyncExceptionsCount = maxOf(0, corItem.councilSyncExceptionsCount - 1)
                                                )
                                            )
                                        }
                                    )
                                    Text(
                                        text = "${corItem.councilSyncExceptionsCount}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    SmallActionPill(
                                        text = "+",
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                        onClick = {
                                            updateCorItem(
                                                corItem.copy(
                                                    councilSyncExceptionsCount = corItem.councilSyncExceptionsCount + 1
                                                )
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    UnitServicePlanBuilderBentoCard(
                        state = state,
                        selectedUnitId = unit.id,
                        onSelectUnitId = { uid -> onSwitchSiblingUnit(uid) },
                        onUpdateState = onUpdateState,
                        onToast = onToast
                    )
                }
            }

            "voice_logs" -> {
                item {
                    DriveHomeVoiceDebriefBentoCard(
                        state = state,
                        defaultUnitId = unit.id,
                        onUpdateV390 = { updated ->
                            onUpdateState(state.copy(flagshipV390 = updated))
                        },
                        onSaveVoiceEntries = { newEntries ->
                            onUpdateState(state.copy(contacts = newEntries + state.contacts))
                            onToast("Saved ${newEntries.size} voice contact log(s) for ${unit.name}")
                        },
                        onOpenInContactLogger = { target, prefill ->
                            onOpenContactLogger(target, prefill)
                        },
                        onToast = onToast
                    )
                }

                if (logs.isEmpty()) {
                    item {
                        BentoCard {
                            Text(
                                text = "No logged contacts for ${unit.name} yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            ExpressivePrimaryButton(
                                text = "Log First ${unit.name} Contact",
                                icon = Icons.Rounded.Add,
                                onClick = { onOpenContactLogger(unit.id, null) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                } else {
                    items(logs, key = { it.id }) { log ->
                        BentoCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${log.contactDate} · ${log.contactFormat}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "Spoke with: ${log.leadersSpokenWith}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SmallActionPill(
                                        text = "Copy",
                                        icon = Icons.Rounded.ContentCopy,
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
                                            v440Copy(context, "Commissioner Tools Entry", txt)
                                            onToast("Copied ${log.unitName} entry for my.scouting")
                                        }
                                    )
                                    SmallActionPill(
                                        text = if (log.syncedToMyScouting) "Synced ✓" else "Unsynced",
                                        containerColor = if (log.syncedToMyScouting) Color(0xFF14532D) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = if (log.syncedToMyScouting) Color(0xFF86EFAC) else MaterialTheme.colorScheme.onSurface,
                                        onClick = {
                                            val now = Instant.now().toString()
                                            onUpdateState(
                                                state.copy(
                                                    contacts = state.contacts.map {
                                                        if (it.id == log.id) it.copy(syncedToMyScouting = !it.syncedToMyScouting, updatedAt = now) else it
                                                    }
                                                )
                                            )
                                        }
                                    )
                                }
                            }
                            TonalListTile {
                                Text(
                                    text = "Strengths: ${log.strengthsObserved}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "Goals: ${log.collaborativeGoals}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (log.followUpAction.isNotBlank()) {
                                    Text(
                                        text = "Follow-Up: ${log.followUpAction}" +
                                            if (log.followUpDueDate.isNotBlank()) " (Due ${log.followUpDueDate})" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Gold400
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
