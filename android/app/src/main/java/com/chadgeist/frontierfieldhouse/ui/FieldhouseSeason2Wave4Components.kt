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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chadgeist.frontierfieldhouse.model.*
import com.chadgeist.frontierfieldhouse.ui.components.BentoCard
import com.chadgeist.frontierfieldhouse.ui.components.SmallActionPill
import com.chadgeist.frontierfieldhouse.ui.components.TonalListTile
import com.chadgeist.frontierfieldhouse.ui.theme.Gold400
import com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave4Logic

private val EmeraldWinterOk = Color(0xFF34D399)
private val SkyWinterTone = Color(0xFF38BDF8)
private val OrangeWinterTone = Color(0xFFFB923C)
private val RoseWinterAlert = Color(0xFFFB7185)

private fun copyFieldClipS2W4(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

// ============================================================================
// 1. 6-UNIT CAMPOREE / KLONDIKE OUTDOOR READINESS BENTO CARD
// ============================================================================

@Composable
fun UnitOutdoorCamporeeReadinessBentoCard(
    state: FieldhouseState,
    scopedUnitId: String? = null,
    onUpdateSeason2Wave4: (Season2Wave4OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val s2w4 = state.season2Wave4Operations
    val summary = remember(s2w4.unitOutdoorReadinessByUnit) {
        FieldhouseSeason2Wave4Logic.evaluatePortfolioOutdoorReadiness(state)
    }
    val visibleRows = remember(summary.rows, scopedUnitId) {
        if (scopedUnitId != null) summary.rows.filter { it.unitId == scopedUnitId } else summary.rows
    }

    fun patchUnit(
        unitId: String,
        transform: (UnitOutdoorCamporeeReadinessPlanKt) -> UnitOutdoorCamporeeReadinessPlanKt
    ) {
        val existing = s2w4.unitOutdoorReadinessByUnit[unitId]
            ?: UnitOutdoorCamporeeReadinessPlanKt(unitId = unitId)
        onUpdateSeason2Wave4(
            s2w4.copy(
                unitOutdoorReadinessByUnit = s2w4.unitOutdoorReadinessByUnit + (unitId to transform(existing))
            )
        )
    }

    BentoCard {
        Text(
            text = "CAMPOREE, KLONDIKE & OUTDOOR SHAKEDOWN COACHING",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "District Outdoor Registration, Shakedowns & Two-Deep Bench",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${summary.compactBadge} • ${summary.totalSledsOrPatrolsCount} patrols/dens entered",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        visibleRows.forEach { row ->
            val p = row.plan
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
                        text = if (row.isFieldReady) "Field-Ready ✓" else "${row.checksCompletedCount}/3 Checks",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (row.isFieldReady) EmeraldWinterOk else Gold400,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedTextField(
                    value = if (p.sledsOrPatrolsEnteredCount == 0) "" else p.sledsOrPatrolsEnteredCount.toString(),
                    onValueChange = { raw ->
                        patchUnit(row.unitId) {
                            it.copy(sledsOrPatrolsEnteredCount = (raw.toIntOrNull() ?: 0).coerceIn(0, 20))
                        }
                    },
                    label = {
                        Text(
                            if (row.programType == "Troop") "Patrols / Sleds Entered"
                            else "Dens / Cub Teams Participating"
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = p.registeredForNextDistrictEvent,
                        onClick = {
                            patchUnit(row.unitId) {
                                it.copy(registeredForNextDistrictEvent = !p.registeredForNextDistrictEvent)
                            }
                        },
                        label = { Text("Registered for Event") }
                    )
                    FilterChip(
                        selected = p.coldOrWetWeatherShakedownDone,
                        onClick = {
                            patchUnit(row.unitId) {
                                it.copy(coldOrWetWeatherShakedownDone = !p.coldOrWetWeatherShakedownDone)
                            }
                        },
                        label = { Text("Gear Shakedown Done") }
                    )
                    FilterChip(
                        selected = p.twoDeepOutdoorAdultsConfirmed,
                        onClick = {
                            patchUnit(row.unitId) {
                                it.copy(twoDeepOutdoorAdultsConfirmed = !p.twoDeepOutdoorAdultsConfirmed)
                            }
                        },
                        label = { Text("21+ Two-Deep Confirmed") }
                    )
                }

                OutlinedTextField(
                    value = p.outdoorCoachingNote,
                    onValueChange = { raw ->
                        patchUnit(row.unitId) { it.copy(outdoorCoachingNote = raw) }
                    },
                    label = { Text("Outdoor Coaching Focus") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        SmallActionPill(
            text = "Copy Outdoor Brief",
            icon = Icons.Rounded.ContentCopy,
            onClick = {
                val txt = FieldhouseSeason2Wave4Logic.buildPortfolioOutdoorReadinessBriefText(state, scopedUnitId)
                copyFieldClipS2W4(context, "Outdoor Readiness Brief", txt)
                onToast("Copied Outdoor & Camporee Readiness Brief")
            }
        )
    }
}

// ============================================================================
// 2. KLONDIKE SLED 10-ESSENTIALS & COLD-WEATHER WINDCHILL BENTO CARD
// ============================================================================

@Composable
fun KlondikeSledAndColdWeatherBentoCard(
    state: FieldhouseState,
    onUpdateSeason2Wave4: (Season2Wave4OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val s2w4 = state.season2Wave4Operations
    val ksiEval = remember(s2w4.klondikeSledInspection) {
        FieldhouseSeason2Wave4Logic.evaluateKlondikeSledInspection(state)
    }
    val cwEval = remember(s2w4.coldWeatherSafety) {
        FieldhouseSeason2Wave4Logic.evaluateColdWeatherSafety(state)
    }
    val ksi = ksiEval.plan
    val cw = cwEval.plan

    val postureColor = when (cwEval.postureCode) {
        "RED" -> RoseWinterAlert
        "ORANGE" -> OrangeWinterTone
        "AMBER" -> Gold400
        "GREEN" -> EmeraldWinterOk
        else -> SkyWinterTone
    }

    BentoCard {
        Text(
            text = "KLONDIKE SLED INSPECTION & COLD-WEATHER COMMAND",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Patrol Sled 10-Essentials Check, NWS Windchill & Warming Rotations",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${ksiEval.compactBadge} • ${if (cw.hasWeatherReading) "Windchill ${cwEval.windChillF}°F" else "Live Windchill Calculator"}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        TonalListTile {
            Text(
                text = "1. Klondike Sled & Patrol 10-Essentials (${ksiEval.safetyPillarsCount}/4 Gates)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Gold400
            )
            OutlinedTextField(
                value = ksi.eventTitle,
                onValueChange = { raw ->
                    onUpdateSeason2Wave4(s2w4.copy(klondikeSledInspection = ksi.copy(eventTitle = raw)))
                },
                label = { Text("Event Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = if (ksi.sledsInspectedCount == 0) "" else ksi.sledsInspectedCount.toString(),
                    onValueChange = { raw ->
                        val nextInspected = maxOf(0, raw.toIntOrNull() ?: 0)
                        onUpdateSeason2Wave4(
                            s2w4.copy(
                                klondikeSledInspection = ksi.copy(
                                    sledsInspectedCount = nextInspected,
                                    sledsPassedFullGearCount = minOf(ksi.sledsPassedFullGearCount, nextInspected)
                                )
                            )
                        )
                    },
                    label = { Text("Sleds Inspected") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = if (ksi.sledsPassedFullGearCount == 0) "" else ksi.sledsPassedFullGearCount.toString(),
                    onValueChange = { raw ->
                        val nextPassed = (raw.toIntOrNull() ?: 0).coerceIn(0, ksi.sledsInspectedCount)
                        onUpdateSeason2Wave4(
                            s2w4.copy(klondikeSledInspection = ksi.copy(sledsPassedFullGearCount = nextPassed))
                        )
                    },
                    label = { Text("Passed Full Gear") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = ksi.tenEssentialsVerified,
                    onClick = {
                        onUpdateSeason2Wave4(
                            s2w4.copy(klondikeSledInspection = ksi.copy(tenEssentialsVerified = !ksi.tenEssentialsVerified))
                        )
                    },
                    label = { Text("10 Essentials") }
                )
                FilterChip(
                    selected = ksi.sledBrakeAndTowRopeSafe,
                    onClick = {
                        onUpdateSeason2Wave4(
                            s2w4.copy(klondikeSledInspection = ksi.copy(sledBrakeAndTowRopeSafe = !ksi.sledBrakeAndTowRopeSafe))
                        )
                    },
                    label = { Text("Sled Brake & Harness") }
                )
                FilterChip(
                    selected = ksi.patrolFirstAidAndBlanketVerified,
                    onClick = {
                        onUpdateSeason2Wave4(
                            s2w4.copy(
                                klondikeSledInspection = ksi.copy(
                                    patrolFirstAidAndBlanketVerified = !ksi.patrolFirstAidAndBlanketVerified
                                )
                            )
                        )
                    },
                    label = { Text("First Aid & Blanket") }
                )
                FilterChip(
                    selected = ksi.drySocksAndSpareGlovesVerified,
                    onClick = {
                        onUpdateSeason2Wave4(
                            s2w4.copy(
                                klondikeSledInspection = ksi.copy(
                                    drySocksAndSpareGlovesVerified = !ksi.drySocksAndSpareGlovesVerified
                                )
                            )
                        )
                    },
                    label = { Text("Dry Socks & Gloves") }
                )
            }

            OutlinedTextField(
                value = ksi.chiefInspectorAdult,
                onValueChange = { raw ->
                    onUpdateSeason2Wave4(s2w4.copy(klondikeSledInspection = ksi.copy(chiefInspectorAdult = raw)))
                },
                label = { Text("Chief Sled Inspector / Trail Mayor Adult") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        TonalListTile {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "2. Windchill & Warming Rotations",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = SkyWinterTone
                )
                FilterChip(
                    selected = cw.hasWeatherReading,
                    onClick = {
                        onUpdateSeason2Wave4(
                            s2w4.copy(coldWeatherSafety = cw.copy(hasWeatherReading = !cw.hasWeatherReading))
                        )
                    },
                    label = { Text(if (cw.hasWeatherReading) "Live Reading ✓" else "Log Thermometer") }
                )
            }

            Text(
                text = if (cw.hasWeatherReading) {
                    "${cwEval.postureLabel} • Windchill ${cwEval.windChillF}°F"
                } else {
                    cwEval.postureLabel
                },
                style = MaterialTheme.typography.labelMedium,
                color = postureColor,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = cwEval.recommendedAction,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = cw.ambientTempF.toString(),
                    onValueChange = { raw ->
                        val temp = (raw.toIntOrNull() ?: 32).coerceIn(-40, 110)
                        onUpdateSeason2Wave4(
                            s2w4.copy(coldWeatherSafety = cw.copy(hasWeatherReading = true, ambientTempF = temp))
                        )
                    },
                    label = { Text("Temp °F") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = cw.windMph.toString(),
                    onValueChange = { raw ->
                        val wind = (raw.toIntOrNull() ?: 0).coerceIn(0, 80)
                        onUpdateSeason2Wave4(
                            s2w4.copy(coldWeatherSafety = cw.copy(hasWeatherReading = true, windMph = wind))
                        )
                    },
                    label = { Text("Wind mph") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = if (cw.warmingStationsActiveCount == 0) "" else cw.warmingStationsActiveCount.toString(),
                    onValueChange = { raw ->
                        val st = (raw.toIntOrNull() ?: 0).coerceIn(0, 20)
                        onUpdateSeason2Wave4(
                            s2w4.copy(coldWeatherSafety = cw.copy(warmingStationsActiveCount = st))
                        )
                    },
                    label = { Text("Warm Tents") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = cw.hotBrothHydrationReady,
                    onClick = {
                        onUpdateSeason2Wave4(
                            s2w4.copy(coldWeatherSafety = cw.copy(hotBrothHydrationReady = !cw.hotBrothHydrationReady))
                        )
                    },
                    label = { Text("Hot Broth Ready") }
                )
                listOf(15, 30, 45, 60).forEach { mins ->
                    FilterChip(
                        selected = cw.buddyCheckIntervalMinutes == mins,
                        onClick = {
                            onUpdateSeason2Wave4(
                                s2w4.copy(coldWeatherSafety = cw.copy(buddyCheckIntervalMinutes = mins))
                            )
                        },
                        label = { Text("Buddy ${mins}m") }
                    )
                }
            }
        }

        SmallActionPill(
            text = "Copy Mayor Safety Brief",
            icon = Icons.Rounded.ContentCopy,
            onClick = {
                val txt = FieldhouseSeason2Wave4Logic.buildKlondikeAndColdWeatherBriefText(state)
                copyFieldClipS2W4(context, "Klondike Safety Brief", txt)
                onToast("Copied Klondike Sled & Cold-Weather Safety Brief")
            }
        )
    }
}

// ============================================================================
// 3. OFFLINE FRS/GMRS RADIO CHANNEL & DEAD-ZONE RELAY BENTO CARD
// ============================================================================

@Composable
fun OfflineRadioAndDeadZoneRelayBentoCard(
    state: FieldhouseState,
    onUpdateSeason2Wave4: (Season2Wave4OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val s2w4 = state.season2Wave4Operations
    val ev = remember(s2w4.offlineRadioRelay) {
        FieldhouseSeason2Wave4Logic.evaluateOfflineRadioRelay(state)
    }
    val rad = ev.plan

    BentoCard {
        Text(
            text = "ZERO-SIGNAL FIELD COMMS & DEAD-ZONE RELAY",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Offline FRS/GMRS Radio Channels & Trailhead Relay Plan",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = ev.preset.label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FieldhouseSeason2Wave4Logic.OFFLINE_RADIO_VENUE_PRESETS.forEach { preset ->
                FilterChip(
                    selected = rad.venuePresetId == preset.id,
                    onClick = {
                        onUpdateSeason2Wave4(
                            s2w4.copy(offlineRadioRelay = rad.copy(venuePresetId = preset.id))
                        )
                    },
                    label = { Text(preset.label) }
                )
            }
        }

        OutlinedTextField(
            value = rad.primaryCommandChannelNote,
            onValueChange = { raw ->
                onUpdateSeason2Wave4(s2w4.copy(offlineRadioRelay = rad.copy(primaryCommandChannelNote = raw)))
            },
            label = { Text("Primary Command Channel (${ev.preset.primaryChannelSuggestion})") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = rad.medicalSafetyChannelNote,
            onValueChange = { raw ->
                onUpdateSeason2Wave4(s2w4.copy(offlineRadioRelay = rad.copy(medicalSafetyChannelNote = raw)))
            },
            label = { Text("Medical / Safety Channel") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = rad.knownCellDeadZonesNote,
            onValueChange = { raw ->
                onUpdateSeason2Wave4(s2w4.copy(offlineRadioRelay = rad.copy(knownCellDeadZonesNote = raw)))
            },
            label = { Text("Dead-Zone Relay Note") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = rad.netControlAdult,
            onValueChange = { raw ->
                onUpdateSeason2Wave4(s2w4.copy(offlineRadioRelay = rad.copy(netControlAdult = raw)))
            },
            label = { Text("Net Control / HQ Lead Adult") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        SmallActionPill(
            text = "Copy Radio Comms Card",
            icon = Icons.Rounded.ContentCopy,
            onClick = {
                val txt = FieldhouseSeason2Wave4Logic.buildOfflineRadioCommsCardText(state)
                copyFieldClipS2W4(context, "Offline Radio Comms Card", txt)
                onToast("Copied Offline Radio & Dead-Zone Comms Card")
            }
        )
    }
}

// ============================================================================
// 4. ROUNDTABLE OUTDOOR PROMOTION TABLE & 44-UNIT CAMPOREE TRACKER BENTO CARD
// ============================================================================

@Composable
fun RtOutdoorPromoAndCamporeeBentoCard(
    state: FieldhouseState,
    onUpdateSeason2Wave4: (Season2Wave4OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val s2w4 = state.season2Wave4Operations
    val ev = remember(s2w4.rtOutdoorPromoTracker) {
        FieldhouseSeason2Wave4Logic.evaluateRtOutdoorPromoTracker(state)
    }
    val p = ev.plan

    BentoCard {
        Text(
            text = "OLEY ROUNDTABLE OUTDOOR PROMOTION TABLE",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Upcoming Camporee / Klondike 44-Unit Registration Tracker",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "${ev.compactBadge} • Tracks 18 Frontier Packs & 26 Troops/0022",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = p.featuredOutdoorEventTitle,
            onValueChange = { raw ->
                onUpdateSeason2Wave4(s2w4.copy(rtOutdoorPromoTracker = p.copy(featuredOutdoorEventTitle = raw)))
            },
            label = { Text("Featured Frontier Outdoor Event") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = if (p.registeredFrontierPacksCount == 0) "" else p.registeredFrontierPacksCount.toString(),
                onValueChange = { raw ->
                    val v = (raw.toIntOrNull() ?: 0).coerceIn(0, 18)
                    onUpdateSeason2Wave4(s2w4.copy(rtOutdoorPromoTracker = p.copy(registeredFrontierPacksCount = v)))
                },
                label = { Text("Packs (0–18)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = if (p.registeredFrontierTroopsCount == 0) "" else p.registeredFrontierTroopsCount.toString(),
                onValueChange = { raw ->
                    val v = (raw.toIntOrNull() ?: 0).coerceIn(0, 26)
                    onUpdateSeason2Wave4(s2w4.copy(rtOutdoorPromoTracker = p.copy(registeredFrontierTroopsCount = v)))
                },
                label = { Text("Troops (0–26)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = p.earlyBirdCutoffDate,
                onValueChange = { raw ->
                    onUpdateSeason2Wave4(s2w4.copy(rtOutdoorPromoTracker = p.copy(earlyBirdCutoffDate = raw)))
                },
                label = { Text("Early-Bird Cutoff (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = p.outdoorPromoLeadAdult,
                onValueChange = { raw ->
                    onUpdateSeason2Wave4(s2w4.copy(rtOutdoorPromoTracker = p.copy(outdoorPromoLeadAdult = raw)))
                },
                label = { Text("Outdoor Table Host") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        FilterChip(
            selected = p.promoDisplayAndLeaderGuideAtRt,
            onClick = {
                onUpdateSeason2Wave4(
                    s2w4.copy(
                        rtOutdoorPromoTracker = p.copy(
                            promoDisplayAndLeaderGuideAtRt = !p.promoDisplayAndLeaderGuideAtRt
                        )
                    )
                )
            },
            label = { Text("Leader Guide & Sled Packet at Roundtable") }
        )

        SmallActionPill(
            text = "Copy Outdoor Promo",
            icon = Icons.Rounded.ContentCopy,
            onClick = {
                val txt = FieldhouseSeason2Wave4Logic.buildRtOutdoorPromoAnnouncementText(state)
                copyFieldClipS2W4(context, "Outdoor Promo Blurb", txt)
                onToast("Copied Roundtable Outdoor Promo Blurb")
            }
        )
    }
}

// ============================================================================
// 5. TROOP 377F CAMPSITE LAYOUT, PATROL DUTY ROSTER & SEPARATE TENTING CARD
// ============================================================================

@Composable
fun Troop377CampsiteDutyAndTentingBentoCard(
    state: FieldhouseState,
    onUpdateSeason2Wave4: (Season2Wave4OperationsStateKt) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val s2w4 = state.season2Wave4Operations
    val ev = remember(s2w4.troop377CampsiteDuty) {
        FieldhouseSeason2Wave4Logic.evaluateTroop377CampsiteDuty(state)
    }
    val p = ev.plan

    BentoCard {
        Text(
            text = "TROOP 377F CAMPSITE & PATROL DUTY PLANNER",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Patrol Duty Roster (Water/Wood/Cook/KP) & Separate-Tenting Audit",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = ev.compactBadge,
            style = MaterialTheme.typography.bodySmall,
            color = if (ev.isCampsiteReady) EmeraldWinterOk else MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = p.campsiteOrCabinName,
            onValueChange = { raw ->
                onUpdateSeason2Wave4(s2w4.copy(troop377CampsiteDuty = p.copy(campsiteOrCabinName = raw)))
            },
            label = { Text("Campsite / Cabin Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = if (p.activePatrolsCount == 0) "" else p.activePatrolsCount.toString(),
                onValueChange = { raw ->
                    onUpdateSeason2Wave4(
                        s2w4.copy(troop377CampsiteDuty = p.copy(activePatrolsCount = (raw.toIntOrNull() ?: 0).coerceIn(0, 15)))
                    )
                },
                label = { Text("Patrols") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = if (p.youthTentsCount == 0) "" else p.youthTentsCount.toString(),
                onValueChange = { raw ->
                    onUpdateSeason2Wave4(
                        s2w4.copy(troop377CampsiteDuty = p.copy(youthTentsCount = (raw.toIntOrNull() ?: 0).coerceIn(0, 50)))
                    )
                },
                label = { Text("Youth Tents") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = if (p.adultSoloTentsCount == 0) "" else p.adultSoloTentsCount.toString(),
                onValueChange = { raw ->
                    onUpdateSeason2Wave4(
                        s2w4.copy(troop377CampsiteDuty = p.copy(adultSoloTentsCount = (raw.toIntOrNull() ?: 0).coerceIn(0, 30)))
                    )
                },
                label = { Text("Adult Tents") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        OutlinedTextField(
            value = p.waterAndWoodPatrolNote,
            onValueChange = { raw ->
                onUpdateSeason2Wave4(s2w4.copy(troop377CampsiteDuty = p.copy(waterAndWoodPatrolNote = raw)))
            },
            label = { Text("Water & Wood Patrol Rotation") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = p.cookAndCleanKpPatrolNote,
            onValueChange = { raw ->
                onUpdateSeason2Wave4(s2w4.copy(troop377CampsiteDuty = p.copy(cookAndCleanKpPatrolNote = raw)))
            },
            label = { Text("Cook & 3-Pot KP Clean-Up Rotation") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = p.separateAdultYouthTentingVerified,
                onClick = {
                    onUpdateSeason2Wave4(
                        s2w4.copy(
                            troop377CampsiteDuty = p.copy(
                                separateAdultYouthTentingVerified = !p.separateAdultYouthTentingVerified
                            )
                        )
                    )
                },
                label = { Text("Adults Tent Separately") }
            )
            FilterChip(
                selected = p.twoYearAgeGapYouthTentingVerified,
                onClick = {
                    onUpdateSeason2Wave4(
                        s2w4.copy(
                            troop377CampsiteDuty = p.copy(
                                twoYearAgeGapYouthTentingVerified = !p.twoYearAgeGapYouthTentingVerified
                            )
                        )
                    )
                },
                label = { Text("Youth ≤2-Yr Age Span") }
            )
            FilterChip(
                selected = p.bearBagAndSumpVerified,
                onClick = {
                    onUpdateSeason2Wave4(
                        s2w4.copy(
                            troop377CampsiteDuty = p.copy(bearBagAndSumpVerified = !p.bearBagAndSumpVerified)
                        )
                    )
                },
                label = { Text("Bear-Bag & Sump") }
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FieldhouseSeason2Wave4Logic.TROOP_377_ADULT_COLLABORATORS.forEach { adult ->
                FilterChip(
                    selected = p.campsiteLeadAdult == adult,
                    onClick = {
                        onUpdateSeason2Wave4(
                            s2w4.copy(troop377CampsiteDuty = p.copy(campsiteLeadAdult = adult))
                        )
                    },
                    label = { Text(adult) }
                )
            }
        }

        SmallActionPill(
            text = "Copy Campsite Plan",
            icon = Icons.Rounded.ContentCopy,
            onClick = {
                val txt = FieldhouseSeason2Wave4Logic.buildTroop377CampsiteDutyBriefText(state)
                copyFieldClipS2W4(context, "Troop 377F Campsite Plan", txt)
                onToast("Copied Troop 377F Campsite & Duty Roster Brief")
            }
        )
    }
}

// ============================================================================
// 6. 2027 WINTER CAMPING, TENT HEATER BAN & COLD-WEATHER GTSS REFEREE CARD
// ============================================================================

@Composable
fun WinterCampingAndHeaterBan2027RefereeBentoCard(
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedId by remember {
        mutableStateOf(FieldhouseSeason2Wave4Logic.WINTER_CAMPING_2027_POLICY_RULINGS.first().id)
    }
    val ruling = remember(selectedId) {
        FieldhouseSeason2Wave4Logic.getWinterCamping2027PolicyRuling(selectedId)
    }

    BentoCard {
        Text(
            text = "2027 WINTER CAMPING & COLD-WEATHER GTSS REFEREE",
            style = MaterialTheme.typography.labelSmall,
            color = Gold400,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Tent Heater/Flame Ban, Cabin CO Alarms, Winter Tenting & Sled Rules",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FieldhouseSeason2Wave4Logic.WINTER_CAMPING_2027_POLICY_RULINGS.forEach { item ->
                FilterChip(
                    selected = ruling.id == item.id,
                    onClick = { selectedId = item.id },
                    label = { Text(item.topicLabel) }
                )
            }
        }

        TonalListTile {
            Text(
                text = ruling.verdictBadge,
                style = MaterialTheme.typography.labelMedium,
                color = Gold400,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = ruling.gtssCitation,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = ruling.coreRuleSummary,
                style = MaterialTheme.typography.bodySmall
            )
            ruling.fieldChecklist.forEach { step ->
                Text(
                    text = "• $step",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        SmallActionPill(
            text = "Copy 2027 Winter Ruling",
            icon = Icons.Rounded.ContentCopy,
            onClick = {
                val txt = FieldhouseSeason2Wave4Logic.formatWinterCamping2027ShareText(ruling)
                copyFieldClipS2W4(context, ruling.topicLabel, txt)
                onToast("Copied 2027 Ruling: ${ruling.topicLabel}")
            }
        )
    }
}
