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
    onOpenGmailCalendarSync: () -> Unit = {},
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

                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    SmallActionPill(
                        text = "📅 Sync",
                        containerColor = Gold400.copy(alpha = 0.22f),
                        contentColor = Gold400,
                        onClick = {
                            tap()
                            onOpenGmailCalendarSync()
                        }
                    )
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
                        text = if (capturedBeansCount > 0) "☕ ($capturedBeansCount)" else "☕",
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
    onToast: (String) -> Unit,
    onOpenQuickSetup: ((String) -> Unit)? = null,
    onOpenSelectiveClear: ((String) -> Unit)? = null,
    onOpenParkingLotPrep: ((String) -> Unit)? = null,
    onEditContact: ((UnitContactEntry) -> Unit)? = null,
    onDeleteContact: ((String) -> Unit)? = null,
    onOpenCoverPicker: ((CoverPhotoPickerTargetKt) -> Unit)? = null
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

    val cleanNight = FieldhouseSeedAndCodec.cleanMeetingNight(unit.meetingNight)
        .takeUnless { it.equals("Meeting night TBD", ignoreCase = true) || it.equals("TBD", ignoreCase = true) }
        .orEmpty()
    val cleanVenue = unit.meetingLocation.trim()
        .takeUnless { it.equals("TBD", ignoreCase = true) || it.equals("Location TBD", ignoreCase = true) }
        .orEmpty()
    val detailSubtitle = listOf(cleanNight, cleanVenue).filter { it.isNotBlank() }.joinToString(" · ")
        .ifBlank { "Frontier District · $annualCount of ${unit.annualTargetContacts} annual visits" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PhotographicCardBanner(
                    photoResId = unitOutdoorPhotoRes(unit.id, unit.unitType),
                    customPhotoValue = state.customCoverPhotos["unit:${unit.id}"],
                    badge = "",
                    title = unit.name,
                    subtitle = detailSubtitle,
                    height = 188.dp,
                    trailing = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SmallActionPill(
                                text = "← All Units",
                                containerColor = Color(0xB80B1712),
                                contentColor = Color.White,
                                onClick = onBackToPortfolio
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (siblingUnit != null) {
                                    SmallActionPill(
                                        text = "⇄ ${siblingUnit.name}",
                                        containerColor = Color(0xB80B1712),
                                        contentColor = Color.White,
                                        onClick = { onSwitchSiblingUnit(siblingUnit.id) }
                                    )
                                }
                                if (onOpenCoverPicker != null) {
                                    ChangeCoverGlassButton(
                                        onClick = {
                                            onOpenCoverPicker(
                                                CoverPhotoPickerTargetKt(
                                                    coverKey = "unit:${unit.id}",
                                                    title = unit.name,
                                                    fallbackPresetId = FieldhouseOutdoorPhotoStudio.defaultUnitPresetId(
                                                        unit.id,
                                                        unit.unitType
                                                    )
                                                )
                                            )
                                        }
                                    )
                                }
                                ActionOverflowMenuButton(
                                    options = buildList {
                                        if (onOpenQuickSetup != null) {
                                            add(
                                                OverflowMenuOption("60-Second Unit Setup & Metrics", Icons.Rounded.Tune) {
                                                    onOpenQuickSetup(unit.id)
                                                }
                                            )
                                        }
                                        if (onOpenParkingLotPrep != null) {
                                            add(
                                                OverflowMenuOption("Parking-Lot Visit Prep", Icons.Rounded.AutoAwesome) {
                                                    onOpenParkingLotPrep(unit.id)
                                                }
                                            )
                                        }
                                        if (!unit.pairedGroup.isNullOrBlank()) {
                                            add(
                                                OverflowMenuOption("Log Paired ${unit.pairedGroup} Visit", Icons.Rounded.Layers) {
                                                    onOpenContactLogger("paired-${unit.pairedGroup}", null)
                                                }
                                            )
                                        }
                                        add(
                                            OverflowMenuOption("Schedule Visit on Calendar", Icons.Rounded.Event) {
                                                onScheduleVisit(unit)
                                            }
                                        )
                                        if (onOpenSelectiveClear != null) {
                                            add(
                                                OverflowMenuOption("Clear ${unit.name} Data...", Icons.Rounded.DeleteOutline) {
                                                    onOpenSelectiveClear("unit:${unit.id}")
                                                }
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ExpressivePrimaryButton(
                        text = "+ Log Visit",
                        icon = Icons.Rounded.EditNote,
                        onClick = { onOpenContactLogger(unit.id, null) },
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(
                        onClick = {
                            if (cleanVenue.isNotBlank() || unit.meetingAddress.isNotBlank()) {
                                FieldhouseCoachingAndReport.openGoogleMapsNavigation(
                                    context,
                                    unit.meetingAddress.ifBlank { unit.meetingLocation }
                                )
                            } else {
                                onOpenQuickSetup?.invoke(unit.id)
                            }
                        },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        Icon(
                            if (cleanVenue.isNotBlank() || unit.meetingAddress.isNotBlank()) Icons.Rounded.NearMe else Icons.Rounded.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (cleanVenue.isNotBlank() || unit.meetingAddress.isNotBlank()) "Directions" else "Set Up",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        item {
            SegmentedSubViewBar(
                items = listOf(
                    "overview" to "Unit Overview",
                    "service_plan" to "Goals & Renewal",
                    "voice_logs" to "Visits (${logs.size})"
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
                            onToast = onToast,
                            onOpenQuickSetup = onOpenQuickSetup?.let { cb -> { cb(unit.id) } },
                            onOpenParkingLotPrep = onOpenParkingLotPrep?.let { cb -> { cb(unit.id) } },
                            onEditContact = onEditContact,
                            onDeleteContact = onDeleteContact,
                            hideBanner = true
                        )
                    }
                }
            }

            "service_plan" -> {
                item {
                    SmartCoachingSuggestionEngineBentoCard(
                        state = state,
                        scopedUnitId = unit.id,
                        onStartCoachingContact = { uid, goal, followUp ->
                            onOpenContactLogger(
                                uid,
                                ContactPrefillKt(
                                    strengths = "",
                                    goals = goal,
                                    followUp = followUp
                                )
                            )
                        },
                        onToast = onToast
                    )
                }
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

@Composable
fun GmailCalendarSyncAndroidDialog(
    state: FieldhouseState,
    initialGmailText: String? = null,
    onUpdateState: (FieldhouseState) -> Unit,
    onOpenIcsImporter: () -> Unit,
    onDismiss: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var activeTab by remember(initialGmailText) {
        mutableStateOf(if (!initialGmailText.isNullOrBlank()) "gmail" else "calendar")
    }

    // Calendar tab state
    var hasCalPerm by remember {
        mutableStateOf(com.chadgeist.frontierfieldhouse.util.FieldhouseGmailCalendarSync.hasReadCalendarPermission(context))
    }
    var scoutingOnly by remember { mutableStateOf(true) }
    var calendarItems by remember {
        mutableStateOf<List<com.chadgeist.frontierfieldhouse.util.SyncedAndroidCalendarCandidate>>(emptyList())
    }
    var checkedCalIds by remember { mutableStateOf<Map<String, Boolean>>(emptyMap()) }
    var targetByCalId by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var unitByCalId by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    fun loadPixelCalendar() {
        val loaded = com.chadgeist.frontierfieldhouse.util.FieldhouseGmailCalendarSync
            .queryPixelGoogleCalendarEvents(context)
        calendarItems = loaded
        checkedCalIds = loaded.associate { cand ->
            val alreadySynced = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic
                .isCalendarCandidateAlreadySynced(cand, state)
            cand.id to (cand.looksScouting && !alreadySynced)
        }
        targetByCalId = loaded.associate { it.id to it.suggestedTarget }
        unitByCalId = loaded.mapNotNull { c -> c.matchedUnitId?.let { c.id to it } }.toMap()
    }

    val permLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCalPerm = granted
        if (granted) {
            loadPixelCalendar()
        } else {
            onToast("Calendar read permission declined — you can still use .ICS or Gmail Share/Paste")
        }
    }

    LaunchedEffect(hasCalPerm, activeTab) {
        if (activeTab == "calendar" && hasCalPerm && calendarItems.isEmpty()) {
            loadPixelCalendar()
        }
    }

    // Gmail Share / Paste state
    var rawGmailText by remember(initialGmailText) { mutableStateOf(initialGmailText.orEmpty()) }
    var rememberTrustedSender by remember { mutableStateOf(true) }
    val parsedGmail = remember(rawGmailText) {
        com.chadgeist.frontierfieldhouse.util.FieldhouseGmailCalendarSync.parseGmailMessageText(rawGmailText)
    }
    val matchedTrustedLeader = remember(parsedGmail?.senderEmail, state.wave1Onboarding.trustedLeaderSenders, state.units) {
        com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic
            .findTrustedLeaderForEmail(parsedGmail?.senderEmail, state)
    }
    val gmailAlreadySynced = remember(parsedGmail, state.wave1Onboarding.importedSyncKeys, state.contacts) {
        parsedGmail != null && com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic
            .isGmailCandidateAlreadySynced(parsedGmail, state)
    }

    val autoTarget = remember(parsedGmail?.suggestedTarget, matchedTrustedLeader) {
        matchedTrustedLeader?.defaultTarget?.ifBlank { null }
            ?: parsedGmail?.suggestedTarget
            ?: "unit-contact"
    }
    val autoUnitId = remember(parsedGmail?.matchedUnitId, matchedTrustedLeader, state.units) {
        val trustedOrg = matchedTrustedLeader?.targetOrgId.orEmpty()
        when {
            state.units.any { it.id == trustedOrg } -> trustedOrg
            parsedGmail?.matchedUnitId != null -> parsedGmail.matchedUnitId
            else -> "pack-307"
        }
    }

    var selectedGmailTarget by remember(autoTarget) { mutableStateOf(autoTarget) }
    var selectedGmailUnitId by remember(autoUnitId) { mutableStateOf(autoUnitId) }

    val visibleCal = remember(calendarItems, scoutingOnly) {
        if (scoutingOnly) calendarItems.filter { it.looksScouting } else calendarItems
    }

    val savedTrustedSenders = state.wave1Onboarding.trustedLeaderSenders

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(30.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "READ-ONLY • SMART DEDUP & TRUSTED LEADERS",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF34D399),
                    fontWeight = FontWeight.ExtraBold
                )
                Text("Sync Gmail & Google Calendar", fontWeight = FontWeight.ExtraBold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = activeTab == "calendar",
                        onClick = { activeTab = "calendar" },
                        label = { Text("Google Calendar", fontWeight = FontWeight.Bold) }
                    )
                    FilterChip(
                        selected = activeTab == "gmail",
                        onClick = { activeTab = "gmail" },
                        label = { Text("Gmail Share / Paste", fontWeight = FontWeight.Bold) }
                    )
                }

                if (activeTab == "calendar") {
                    if (!hasCalPerm) {
                        TonalListTile {
                            Text(
                                "Read events directly from your Pixel Google Calendar (strictly read-only — Frontier Fieldhouse never writes events back into your Google Calendar).",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Button(
                                onClick = { permLauncher.launch(android.Manifest.permission.READ_CALENDAR) },
                                colors = ButtonDefaults.buttonColors(containerColor = Gold400, contentColor = Pine950),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Connect Pixel Google Calendar (Read-Only)", fontWeight = FontWeight.ExtraBold)
                            }
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onOpenIcsImporter()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Or Import .ICS Calendar File")
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = scoutingOnly,
                                onClick = { scoutingOnly = !scoutingOnly },
                                label = { Text(if (scoutingOnly) "✓ Scouting Only (${visibleCal.size})" else "All (${visibleCal.size})") }
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TextButton(onClick = { loadPixelCalendar() }) {
                                    Text("Refresh", fontWeight = FontWeight.Bold)
                                }
                                TextButton(
                                    onClick = {
                                        onDismiss()
                                        onOpenIcsImporter()
                                    }
                                ) {
                                    Text(".ICS")
                                }
                            }
                        }

                        if (visibleCal.isEmpty()) {
                            TonalListTile {
                                Text(
                                    if (scoutingOnly) "No upcoming Scouting-keyword events found on Pixel Google Calendar. Toggle 'All' above to browse all events."
                                    else "No upcoming calendar events found in the next 180 days.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f, fill = false),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(visibleCal, key = { it.id }) { ev ->
                                    val alreadySynced = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic
                                        .isCalendarCandidateAlreadySynced(ev, state)
                                    val isChecked = checkedCalIds[ev.id] == true
                                    val curTarget = targetByCalId[ev.id] ?: ev.suggestedTarget
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Checkbox(
                                                    checked = isChecked,
                                                    onCheckedChange = { next ->
                                                        checkedCalIds = checkedCalIds + (ev.id to next)
                                                    }
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Text(
                                                            ev.title,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            modifier = Modifier.weight(1f, fill = false)
                                                        )
                                                        if (alreadySynced) {
                                                            StatusCapsule(
                                                                text = "Already Synced ✓",
                                                                containerColor = Color(0xFF14532D),
                                                                contentColor = Color(0xFF86EFAC)
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        buildString {
                                                            append("${ev.dateIso} · ${ev.timeLabel}")
                                                            if (ev.location.isNotBlank()) append(" · ${ev.location}")
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                listOf(
                                                    "milestone" to "Schedule",
                                                    "unit-meeting" to "Unit Night",
                                                    "district-activity" to "Frontier Event",
                                                    "troop377-event" to "Troop 377"
                                                ).forEach { (tid, lbl) ->
                                                    FilterChip(
                                                        selected = curTarget == tid,
                                                        onClick = { targetByCalId = targetByCalId + (ev.id to tid) },
                                                        label = { Text(lbl, style = MaterialTheme.typography.labelSmall) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    val chosen = visibleCal.filter { checkedCalIds[it.id] == true }
                                    if (chosen.isNotEmpty()) {
                                        val nextState = com.chadgeist.frontierfieldhouse.util.FieldhouseGmailCalendarSync
                                            .applySelectedCalendarCandidates(state, chosen, targetByCalId, unitByCalId)
                                        onUpdateState(nextState)
                                        onToast("Synced ${chosen.size} event(s) from Pixel Google Calendar")
                                        onDismiss()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Gold400, contentColor = Pine950),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Import Checked Events", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Tip: In Gmail on your Pixel, tap Share → Frontier Fieldhouse on any unit email, or paste an email below (zero youth PII stored).",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (savedTrustedSenders.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "TRUSTED ADULT SENDERS (${savedTrustedSenders.size})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Gold400,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    savedTrustedSenders.forEach { sender ->
                                        val orgLabel = state.units.firstOrNull { it.id == sender.targetOrgId }?.name
                                            ?: sender.targetOrgId
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    "${sender.name} → $orgLabel",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    "✕",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFFFCA5A5),
                                                    fontWeight = FontWeight.ExtraBold,
                                                    modifier = Modifier.clickable {
                                                        val nextList = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic
                                                            .removeTrustedLeaderSender(savedTrustedSenders, sender.email)
                                                        onUpdateState(
                                                            state.copy(
                                                                wave1Onboarding = state.wave1Onboarding.copy(
                                                                    trustedLeaderSenders = nextList
                                                                )
                                                            )
                                                        )
                                                        onToast("Removed trusted sender ${sender.email}")
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = rawGmailText,
                            onValueChange = { rawGmailText = it },
                            label = { Text("Paste Gmail Scouting Email (From / Subject / Body)") },
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (parsedGmail != null) {
                            TonalListTile {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Detected: ${parsedGmail.subject}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (gmailAlreadySynced) {
                                        StatusCapsule(
                                            text = "Already Synced ✓",
                                            containerColor = Color(0xFF14532D),
                                            contentColor = Color(0xFF86EFAC)
                                        )
                                    } else if (matchedTrustedLeader != null) {
                                        StatusCapsule(
                                            text = "Trusted ✓",
                                            containerColor = Color(0xFF14532D),
                                            contentColor = Color(0xFF86EFAC)
                                        )
                                    }
                                }
                                if (parsedGmail.senderName.isNotBlank() || parsedGmail.senderEmail.isNotBlank()) {
                                    Text(
                                        "Adult Sender: ${parsedGmail.senderName.ifBlank { matchedTrustedLeader?.name.orEmpty() }} (${matchedTrustedLeader?.role ?: parsedGmail.inferredRole}) ${parsedGmail.senderEmail}",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        "unit-contact" to "Unit Contact + Leader",
                                        "unit-leader" to "Key-3 Leader Only",
                                        "milestone" to "Schedule",
                                        "district-activity" to "Frontier Event",
                                        "troop377-event" to "Troop 377"
                                    ).forEach { (tid, lbl) ->
                                        FilterChip(
                                            selected = selectedGmailTarget == tid,
                                            onClick = { selectedGmailTarget = tid },
                                            label = { Text(lbl, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                                if (selectedGmailTarget == "unit-contact" || selectedGmailTarget == "unit-leader") {
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        state.units.forEach { u ->
                                            FilterChip(
                                                selected = selectedGmailUnitId == u.id,
                                                onClick = { selectedGmailUnitId = u.id },
                                                label = { Text(u.name, style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }
                                }
                                if (parsedGmail.senderEmail.contains('@')) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Checkbox(
                                            checked = rememberTrustedSender,
                                            onCheckedChange = { rememberTrustedSender = it }
                                        )
                                        Text(
                                            "Remember adult sender for auto-routing",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    val nextState = com.chadgeist.frontierfieldhouse.util.FieldhouseGmailCalendarSync
                                        .applyGmailCandidateToState(
                                            state = state,
                                            candidate = parsedGmail,
                                            target = selectedGmailTarget,
                                            targetUnitId = selectedGmailUnitId,
                                            rememberTrustedSender = rememberTrustedSender
                                        )
                                    onUpdateState(nextState)
                                    onToast("Imported Gmail Scouting item (${parsedGmail.subject.take(28)})")
                                    onDismiss()
                                },
                                enabled = !gmailAlreadySynced,
                                colors = ButtonDefaults.buttonColors(containerColor = Gold400, contentColor = Pine950),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    if (gmailAlreadySynced) "Already Imported from Gmail" else "Import from Gmail",
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", fontWeight = FontWeight.Bold)
            }
        }
    )
}


