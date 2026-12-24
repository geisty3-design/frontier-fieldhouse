package com.chadgeist.frontierfieldhouse.util

import com.chadgeist.frontierfieldhouse.data.FieldhouseSeedAndCodec
import com.chadgeist.frontierfieldhouse.model.*
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Frontier Fieldhouse v4.0.0 Major Platform Suite (Native Android / Kotlin):
 *  1. Role-Aware "Mission Mode" Switcher & Unified Today Cockpit
 *  2. Biometric / PIN "Commissioner Vault" (cross-platform FNV-1a hash) & Time-Machine Checkpoints + Diff
 *  3. Interactive Scouting America "Unit Service Plan" (USP) Co-Builder
 *  4. Klondike & First-Aid Meet "Mayor HQ Race Control" + 3-Tier Tie-Breaker + HTML Patrol Award Certificates
 *  5. Troop 377 End-to-End "Outing Lifecycle Autopilot" (0..100% Go/No-Go + Repair Carry-Forward)
 *  6. Interactive 2027 GTSS 2-Year Tenting/Truddy Matrix & GTA 7.0.4.3 Grandfathering Referee
 */
object FieldhouseV400PlatformLogic {

    // ========================================================================
    // 1. ROLE-AWARE "MISSION MODE" SWITCHER & UNIFIED TODAY COCKPIT
    // ========================================================================

    data class MissionModeDescriptorKt(
        val id: String,
        val shortLabel: String,
        val title: String,
        val primaryTab: FieldhouseTab,
        val badge: String,
        val subtitle: String
    )

    val MISSION_MODES: List<MissionModeDescriptorKt> = listOf(
        MissionModeDescriptorKt(
            id = "standard",
            shortLabel = "All Roles",
            title = "Unified Frontier & Troop 377 Command",
            primaryTab = FieldhouseTab.UNITS,
            badge = "V4.0 COMMAND",
            subtitle = "6 Frontier Units · Oley Roundtable · Troop 377 · 2027 Policy"
        ),
        MissionModeDescriptorKt(
            id = "unit-visit-night",
            shortLabel = "Unit Visit",
            title = "Unit Visit & Voice Coaching Mode",
            primaryTab = FieldhouseTab.UNITS,
            badge = "COMMISSIONER",
            subtitle = "Priority unit dossier, Voice Debrief mic, Unit Service Plan & 2027 cutover"
        ),
        MissionModeDescriptorKt(
            id = "oley-rt-night",
            shortLabel = "Oley RT",
            title = "2nd Wednesday Oley Roundtable Night",
            primaryTab = FieldhouseTab.ROUNDTABLE,
            badge = "6:15 DC / 7:00 RT",
            subtitle = "Christ Lutheran Church, Oley · Andy & Abby Huddle · 6-Unit Roll Call"
        ),
        MissionModeDescriptorKt(
            id = "hmsr-klondike-command",
            shortLabel = "HMSR Klondike",
            title = "HMSR Klondike & Mayor HQ Race Control",
            primaryTab = FieldhouseTab.ROUNDTABLE,
            badge = "JAN 16 TRAIL HQ",
            subtitle = "NWS Wind-Chill timer, Offline HMSR Map, Mayor QR Scoreboard & Certificates"
        ),
        MissionModeDescriptorKt(
            id = "feb8-fundraiser-dock",
            shortLabel = "Feb 8 Dock",
            title = "Feb 8 Krispy Kreme & Giving Bean Dock",
            primaryTab = FieldhouseTab.TROOP_377,
            badge = "TROOP 377 POS",
            subtitle = "Master case counts, 4-shift floor board, family pickups & cash box deposit"
        )
    )

    data class MissionActionTileKt(
        val id: String,
        val eyebrow: String,
        val headline: String,
        val detail: String,
        val targetTab: FieldhouseTab
    )

    fun getMissionModeMeta(modeId: String): MissionModeDescriptorKt {
        return MISSION_MODES.firstOrNull { it.id == modeId } ?: MISSION_MODES.first()
    }

    fun buildMissionCockpitTiles(
        state: FieldhouseState,
        todayIso: String = LocalDate.now().toString()
    ): List<MissionActionTileKt> {
        val v400 = state.platformV400
        val v360 = state.fieldCommandV360
        val v370 = state.fieldOpsV370
        val v390 = state.flagshipV390
        val forecasts = FieldhouseV390FlagshipLogic.computeUnitMomentumForecasts(state, todayIso)
        val priorityUnit = forecasts.firstOrNull()
        val unsyncedCount = state.contacts.count { !it.syncedToMyScouting }
        val activeUspCount = v400.unitServicePlanGoals.count { it.status != "Celebrated" }
        val cold = FieldhouseV370Logic.evaluateColdExposureProtocol(v370.klondikeTempF, v370.klondikeWindMph)
        val standings = FieldhouseSeedAndCodec.computeOverallDistrictStandings(state.stationJudge)
        val boxCalc = state.fundraiserCalculator
        val totalDozens = boxCalc.originalGlazedDozens + boxCalc.specialtyAssortedDozens
        val cashSummary = FieldhouseV360Logic.computeFundraiserCashBoxSummary(v360.cashBox)
        val lifecycle = evaluateTroop377OutingLifecycle(state)

        return when (v400.missionMode) {
            "unit-visit-night" -> listOf(
                MissionActionTileKt(
                    id = "mm-priority-unit",
                    eyebrow = "Priority Unit Touchpoint",
                    headline = if (priorityUnit != null) "${priorityUnit.unitName} (${priorityUnit.score100}/100)" else "6-Unit Portfolio Ready",
                    detail = priorityUnit?.recommendedServiceMove ?: "Open unit dossier & Key-3 roster",
                    targetTab = FieldhouseTab.UNITS
                ),
                MissionActionTileKt(
                    id = "mm-voice-log",
                    eyebrow = "Drive-Home Voice Debrief",
                    headline = if (unsyncedCount > 0) "$unsyncedCount Unsynced my.scouting Log(s)" else "Speak Once → my.scouting Draft",
                    detail = "Auto-parses paired 358/585 visits, Key-3 names & follow-up date",
                    targetTab = FieldhouseTab.UNITS
                ),
                MissionActionTileKt(
                    id = "mm-usp",
                    eyebrow = "Unit Service Plan Builder",
                    headline = "$activeUspCount Active Collaborative Goal(s)",
                    detail = "Co-build Key-3 goals & copy my.scouting Detailed Assessment",
                    targetTab = FieldhouseTab.UNITS
                )
            )

            "oley-rt-night" -> {
                val openDe = v360.deActionQueue.count { !it.resolved }
                listOf(
                    MissionActionTileKt(
                        id = "mm-dc-huddle",
                        eyebrow = "6:15 PM DC Huddle (Andy & Abby)",
                        headline = "${state.roundtable.nextMeetingDate} · Christ Lutheran, Oley",
                        detail = "${state.droppedYouthOutreach.totalContacted}-family outreach + $openDe open registrar item(s)",
                        targetTab = FieldhouseTab.ROUNDTABLE
                    ),
                    MissionActionTileKt(
                        id = "mm-rt-rollcall",
                        eyebrow = "6-Unit Roundtable Roll Call",
                        headline = "${v360.rtAttendingUnitIds.size}/6 Frontier Units Marked Present",
                        detail = "1-tap batch logs District Event contacts across attending units",
                        targetTab = FieldhouseTab.ROUNDTABLE
                    ),
                    MissionActionTileKt(
                        id = "mm-rt-breakout",
                        eyebrow = "7:00 PM Breakout Workshop",
                        headline = state.roundtable.workshopBreakoutTopic,
                        detail = state.roundtable.workshopMonthTheme,
                        targetTab = FieldhouseTab.ROUNDTABLE
                    )
                )
            }

            "hmsr-klondike-command" -> listOf(
                MissionActionTileKt(
                    id = "mm-klondike-chill",
                    eyebrow = "NWS Wind-Chill & Warming Clock",
                    headline = "${cold.windChillF}°F Feels-Like · Rotate Every ${cold.recommendedRotationMinutes}m",
                    detail = "${v390.hmsrStationPins.count { it.hasWarmingTent }} warming tent(s) pinned on Offline HMSR Map",
                    targetTab = FieldhouseTab.ROUNDTABLE
                ),
                MissionActionTileKt(
                    id = "mm-mayor-hq",
                    eyebrow = "Mayor HQ Race Control",
                    headline = "${standings.size} Patrol Sled(s) on District Leaderboard",
                    detail = "Multi-station QR aggregator, trail check-ins & HTML award certificates",
                    targetTab = FieldhouseTab.ROUNDTABLE
                ),
                MissionActionTileKt(
                    id = "mm-radio-net",
                    eyebrow = "FRS / GMRS District Radio Net",
                    headline = "${v360.radioChannels.count { it.checkedIn }}/${v360.radioChannels.size} Channels Checked In",
                    detail = "Ch 1 HQ · Ch 3 First-Aid Triage · Ch 5 Trail Stations · Ch 7 Gate",
                    targetTab = FieldhouseTab.ROUNDTABLE
                )
            )

            "feb8-fundraiser-dock" -> {
                val donutCases = (totalDozens + 11) / 12
                val coffeeCases = (boxCalc.givingBeanBags + 15) / 16
                val assignedShifts = v370.fundraiserShifts.count { it.status != "Open" }
                listOf(
                    MissionActionTileKt(
                        id = "mm-feb8-cases",
                        eyebrow = "Feb 8 Master Unload Count",
                        headline = "$totalDozens Doz ($donutCases Cases) · ${boxCalc.givingBeanBags} Bags ($coffeeCases Cases)",
                        detail = "Pickups completed: ${boxCalc.familyPickupSlotsCompleted}/${boxCalc.familyPickupSlotsTotal}",
                        targetTab = FieldhouseTab.TROOP_377
                    ),
                    MissionActionTileKt(
                        id = "mm-feb8-shifts",
                        eyebrow = "Two-Deep Floor Crew Shifts",
                        headline = "$assignedShifts/${v370.fundraiserShifts.size} Stations Assigned",
                        detail = "Jenna Savitsky · Caryn · Lauren Brensinger · Ryan Parsons · Chad Geist",
                        targetTab = FieldhouseTab.TROOP_377
                    ),
                    MissionActionTileKt(
                        id = "mm-feb8-cashbox",
                        eyebrow = "Walk-Up POS & Treasurer Audit",
                        headline = "$${cashSummary.netTreasurerDeposit} Net Deposit Ready",
                        detail = "Expected cash in box: $${cashSummary.expectedCashInBox}",
                        targetTab = FieldhouseTab.TROOP_377
                    )
                )
            }

            else -> listOf(
                MissionActionTileKt(
                    id = "mm-std-units",
                    eyebrow = "1 · 6-Unit Commissioner Pulse",
                    headline = if (priorityUnit != null) "Next Focus: ${priorityUnit.unitName} (${priorityUnit.score100}/100)" else "All 6 Frontier Units Active",
                    detail = "$activeUspCount active USP goal(s) · $unsyncedCount unsynced my.scouting log(s)",
                    targetTab = FieldhouseTab.UNITS
                ),
                MissionActionTileKt(
                    id = "mm-std-rt",
                    eyebrow = "2 · Frontier RT & Activities",
                    headline = "Next RT: ${state.roundtable.nextMeetingDate} (Oley, PA)",
                    detail = "Klondike wind-chill ${cold.windChillF}°F · ${standings.size} scored patrol(s)",
                    targetTab = FieldhouseTab.ROUNDTABLE
                ),
                MissionActionTileKt(
                    id = "mm-std-t377",
                    eyebrow = "3 · Troop 377 Lifecycle Autopilot",
                    headline = "${lifecycle.readinessPct}% Outing Pre-Flight (${lifecycle.verdictLabel})",
                    detail = if (lifecycle.carryForwardRepairs.isNotEmpty()) {
                        "${lifecycle.carryForwardRepairs.size} gear item(s) flagged Needs Repair / Wet"
                    } else {
                        "Feb 8 Fundraiser: $totalDozens doz / ${boxCalc.givingBeanBags} coffee bags"
                    },
                    targetTab = FieldhouseTab.TROOP_377
                )
            )
        }
    }

    // ========================================================================
    // 2. COMMISSIONER VAULT (CROSS-PLATFORM FNV-1A PIN) & TIME-MACHINE CHECKPOINTS
    // ========================================================================

    fun hashVaultPin(pin: String): String {
        val clean = pin.trim()
        if (clean.isEmpty()) return ""
        var h: Int = 0x811c9dc5.toInt()
        val salted = "ffh-v4-vault:$clean:14690091"
        for (ch in salted) {
            h = h xor ch.code
            h *= 0x01000193
        }
        val unsignedHex = (h.toLong() and 0xffffffffL).toString(16).padStart(8, '0')
        return "fnv1a:$unsignedHex"
    }

    fun verifyVaultPin(inputPin: String, storedHash: String): Boolean {
        if (storedHash.isBlank()) return true
        return hashVaultPin(inputPin) == storedHash
    }

    fun countUnitsUnder25Days(
        state: FieldhouseState,
        todayIso: String = LocalDate.now().toString()
    ): Int {
        val today = runCatching { LocalDate.parse(todayIso) }.getOrElse { LocalDate.now() }
        return state.units.count { u ->
            val latest = state.contacts
                .filter { it.unitId == u.id }
                .maxByOrNull { it.contactDate }
                ?.contactDate
            val days = FieldhouseDomainLogic.daysSinceContact(latest, today)
            days != null && days < 25L
        }
    }

    fun createFieldCheckpoint(
        state: FieldhouseState,
        label: String,
        nowIso: String = Instant.now().toString()
    ): FieldCheckpointEntryKt {
        val standings = FieldhouseSeedAndCodec.computeOverallDistrictStandings(state.stationJudge)
        val lifecycle = evaluateTroop377OutingLifecycle(state)
        val leanCopy = state.copy(
            platformV400 = state.platformV400.copy(checkpoints = emptyList())
        )
        return FieldCheckpointEntryKt(
            id = "cp-${System.currentTimeMillis()}",
            label = label.trim().ifBlank { "Checkpoint ${nowIso.take(10)}" },
            createdAt = nowIso,
            contactsCount = state.contacts.size,
            unitsUnder25Count = countUnitsUnder25Days(state, nowIso.take(10)),
            uspGoalsCount = state.platformV400.unitServicePlanGoals.size,
            patrolsScoredCount = standings.size,
            outingReadinessPct = lifecycle.readinessPct,
            snapshotJson = FieldhouseSeedAndCodec.encodeToJson(leanCopy)
        )
    }

    data class CheckpointDiffSummaryKt(
        val checkpointLabel: String,
        val createdAtDate: String,
        val contactsDelta: Int,
        val unitsUnder25Delta: Int,
        val uspGoalsDelta: Int,
        val patrolsScoredDelta: Int,
        val outingReadinessDelta: Int,
        val narrativeLines: List<String>
    )

    fun computeCheckpointDiff(
        currentState: FieldhouseState,
        checkpoint: FieldCheckpointEntryKt,
        todayIso: String = LocalDate.now().toString()
    ): CheckpointDiffSummaryKt {
        val standings = FieldhouseSeedAndCodec.computeOverallDistrictStandings(currentState.stationJudge)
        val lifecycle = evaluateTroop377OutingLifecycle(currentState)
        val curUnder25 = countUnitsUnder25Days(currentState, todayIso)

        val contactsDelta = currentState.contacts.size - checkpoint.contactsCount
        val unitsUnder25Delta = curUnder25 - checkpoint.unitsUnder25Count
        val uspGoalsDelta = currentState.platformV400.unitServicePlanGoals.size - checkpoint.uspGoalsCount
        val patrolsScoredDelta = standings.size - checkpoint.patrolsScoredCount
        val outingReadinessDelta = lifecycle.readinessPct - checkpoint.outingReadinessPct

        fun fmt(n: Int, noun: String): String =
            if (n == 0) "No change in $noun" else "${if (n > 0) "+$n" else "$n"} $noun"

        return CheckpointDiffSummaryKt(
            checkpointLabel = checkpoint.label,
            createdAtDate = checkpoint.createdAt.take(10),
            contactsDelta = contactsDelta,
            unitsUnder25Delta = unitsUnder25Delta,
            uspGoalsDelta = uspGoalsDelta,
            patrolsScoredDelta = patrolsScoredDelta,
            outingReadinessDelta = outingReadinessDelta,
            narrativeLines = listOf(
                "${fmt(contactsDelta, "logged unit contacts")} (now ${currentState.contacts.size})",
                "${fmt(unitsUnder25Delta, "units under 25-day visit window")} (now $curUnder25/6)",
                "${fmt(uspGoalsDelta, "Unit Service Plan goals")} (now ${currentState.platformV400.unitServicePlanGoals.size})",
                "${fmt(patrolsScoredDelta, "scored district patrols")} (now ${standings.size})",
                "Troop 377 Outing Pre-Flight: ${if (outingReadinessDelta >= 0) "+$outingReadinessDelta" else "$outingReadinessDelta"}% (now ${lifecycle.readinessPct}%)"
            )
        )
    }

    // ========================================================================
    // 3. INTERACTIVE SCOUTING AMERICA "UNIT SERVICE PLAN" (USP) CO-BUILDER
    // ========================================================================

    data class UspTemplatePresetKt(
        val id: String,
        val forType: String, // "Pack" | "Troop" | "Both"
        val title: String,
        val category: String,
        val unitOwnerRole: String,
        val collaborativeSupportNote: String,
        val defaultMilestones: List<String>
    )

    val USP_COACHING_TEMPLATES: List<UspTemplatePresetKt> = listOf(
        UspTemplatePresetKt(
            id = "usp-tpl-2027-renewal",
            forType = "Both",
            title = "Zero-Grace 2027 Registration & Key-3 SAFEguarding Currency",
            category = "Membership & Renewal",
            unitOwnerRole = "Committee Chair & COR",
            collaborativeSupportNote = "Review my.scouting roster post-Dec 31 grace sunset and confirm unexpired SAFEguarding Youth training across all 21+ leaders.",
            defaultMilestones = listOf(
                "Audit active paid youth & adult registrations on my.scouting",
                "Verify 100% unexpired SAFEguarding / YPT for Key 3 and outing adults",
                "Brief committee on common February 2028 renewal cycle transition"
            )
        ),
        UspTemplatePresetKt(
            id = "usp-tpl-aol-crossover",
            forType = "Pack",
            title = "Spring Arrow of Light Troop Visit & 100% Bridging Pipeline",
            category = "Advancement & Bridging",
            unitOwnerRole = "Cubmaster & AOL Den Leader",
            collaborativeSupportNote = "Connect AOL families with Frontier Troops (358, 585, and neighboring options) for a welcoming campout/meeting visit before Blue & Gold.",
            defaultMilestones = listOf(
                "Confirm target Blue & Gold / Crossover ceremony date",
                "Schedule joint AOL den visit with welcoming Frontier Scouts BSA Troop",
                "Share Troop directory & meeting nights with every AOL family"
            )
        ),
        UspTemplatePresetKt(
            id = "usp-tpl-troop-outdoor",
            forType = "Troop",
            title = "PLC Winter Klondike, GTA 7.0.4.3 Briefing & Summer Camp Commitment",
            category = "Outdoor & Program",
            unitOwnerRole = "Scoutmaster & PLC",
            collaborativeSupportNote = "Support Patrol Leaders Council on Jan 16 HMSR Klondike sled readiness and brief advancement chair on Jan 1, 2027 GTA 7.0.4.3 grandfathering.",
            defaultMilestones = listOf(
                "Register patrol sled(s) for Jan 16 Frontier Klondike at HMSR",
                "Brief ASMs & Advancement Chair on Jan 1, 2027 rank/badge grandfathering",
                "Confirm 2027 summer camp deposit & two-deep 21+ adult coverage plan"
            )
        ),
        UspTemplatePresetKt(
            id = "usp-tpl-committee-bench",
            forType = "Both",
            title = "Two-Deep Volunteer Bench & Parent Onboarding Plan",
            category = "Key-3 & Leadership",
            unitOwnerRole = "Key 3 Leadership Team",
            collaborativeSupportNote = "Help Key 3 invite 2 new parents into bite-sized committee or den/ASM helper roles and attend Oley Roundtable.",
            defaultMilestones = listOf(
                "Identify 2 bite-sized unit volunteer roles for spring program",
                "Personal invite & position-trained onboarding checklist",
                "Bring unit representative to 2nd Wednesday Roundtable in Oley"
            )
        )
    )

    fun createUspGoalFromTemplate(
        unit: FrontierUnit,
        preset: UspTemplatePresetKt,
        targetDateIso: String = "2027-03-15",
        nowIso: String = Instant.now().toString()
    ): UnitServicePlanGoalKt {
        return UnitServicePlanGoalKt(
            id = "usp-${unit.id}-${System.currentTimeMillis()}",
            unitId = unit.id,
            title = preset.title,
            category = preset.category,
            targetDate = targetDateIso,
            status = "Active",
            unitOwnerRole = preset.unitOwnerRole,
            collaborativeSupportNote = preset.collaborativeSupportNote,
            milestones = preset.defaultMilestones.mapIndexed { idx, lbl ->
                UnitServicePlanMilestoneKt("ms-${idx + 1}", lbl, false)
            },
            updatedAt = nowIso
        )
    }

    fun cycleUspGoalStatus(status: String): String {
        return when (status) {
            "Active" -> "Milestone Met"
            "Milestone Met" -> "Celebrated"
            else -> "Active"
        }
    }

    /**
     * Formats Detailed Assessment & Collaborative USP for pasting into my.scouting.
     * STRICT PRIVACY GUARDRAIL: Excludes confidentialCoachingNote and any youth PII.
     */
    fun formatUnitServicePlanForMyScouting(
        unit: FrontierUnit,
        goals: List<UnitServicePlanGoalKt>,
        state: FieldhouseState,
        todayIso: String = LocalDate.now().toString()
    ): String {
        val profile = state.profileOverride
        val unitGoals = goals.filter { it.unitId == unit.id }
        val avg = "%.1f".format(java.util.Locale.US, unit.health.average)
        return buildString {
            appendLine("SCOUTING AMERICA DETAILED ASSESSMENT & UNIT SERVICE PLAN — ${unit.name.uppercase()}")
            appendLine("Date: $todayIso | Commissioner: ${profile.name} (BSA ID #${profile.bsaId})")
            appendLine("District/Council: ${profile.district}, ${profile.council}")
            appendLine("Chartered Partner: ${unit.charteredOrg} | Meeting: ${unit.meetingNight} @ ${unit.meetingLocation}")
            appendLine("Composite Health Pulse: $avg/5.0 (Membership ${unit.health.membership} · Leadership ${unit.health.leadership} · Program ${unit.health.program} · Advancement ${unit.health.advancement} · Renewal ${unit.health.renewalReadiness})")
            appendLine()
            appendLine("COLLABORATIVE UNIT-OWNED GOALS (${unitGoals.size}):")
            if (unitGoals.isEmpty()) {
                append("• No formal USP goals recorded yet — co-develop 2–3 goals with unit Key 3 at next visit.")
            } else {
                unitGoals.forEachIndexed { idx, g ->
                    appendLine("${idx + 1}. [${g.status.uppercase()}] ${g.title} (${g.category} · Target ${g.targetDate})")
                    appendLine("   Unit Lead: ${g.unitOwnerRole}")
                    appendLine("   Support Plan: ${g.collaborativeSupportNote}")
                    g.milestones.forEach { m ->
                        appendLine("   ${if (m.done) "[x]" else "[ ]"} ${m.label}")
                    }
                }
            }
        }.trimEnd()
    }

    /**
     * Formats a friendly Key-3 Progress Sheet safe to text/email directly to unit leaders.
     * STRICT PRIVACY GUARDRAIL: Never reads unit.confidentialCoachingNote or youth PII.
     */
    fun formatKey3UnitGoalSheet(
        unit: FrontierUnit,
        goals: List<UnitServicePlanGoalKt>,
        state: FieldhouseState
    ): String {
        val profile = state.profileOverride
        val unitGoals = goals.filter { it.unitId == unit.id }
        return buildString {
            appendLine("${unit.name} — Collaborative 2027 Goal & Support Snapshot")
            appendLine("Shared by ${profile.name}, Frontier District Unit Commissioner")
            appendLine("Next Frontier Roundtable: ${state.roundtable.nextMeetingDate} (7:00 PM @ ${state.roundtable.location})")
            appendLine()
            if (unitGoals.isEmpty()) {
                append("• Ready to jot down 1–2 spring priorities chosen by your Key 3 at our next check-in!")
            } else {
                unitGoals.forEach { g ->
                    appendLine("★ ${g.title} (${g.status} · Target ${g.targetDate})")
                    appendLine("  ${g.collaborativeSupportNote}")
                    g.milestones.forEach { m ->
                        appendLine("  ${if (m.done) "✓" else "○"} ${m.label}")
                    }
                    appendLine()
                }
            }
        }.trimEnd()
    }

    // ========================================================================
    // 4. MAYOR HQ RACE CONTROL + 3-TIER TIE-BREAKER + AWARD CERTIFICATES
    // ========================================================================

    data class MayorRaceStandingRowKt(
        val rank: Int,
        val unitAndPatrolName: String,
        val stationsCompleted: Int,
        val totalPoints: Int,
        val averagePerStation: Double,
        val spiritPoints: Int,
        val patrolMethodPoints: Int,
        val tieBreakReason: String,
        val ribbonTitle: String
    )

    fun computeMayorHqRaceStandings(state: FieldhouseState): List<MayorRaceStandingRowKt> {
        val base = FieldhouseSeedAndCodec.computeOverallDistrictStandings(state.stationJudge)
        val sorted = base.sortedWith(
            compareByDescending<MultiStationStandingKt> { it.totalPoints }
                .thenByDescending { it.spiritPoints }
                .thenByDescending { it.patrolMethodPoints }
                .thenByDescending { it.stationsCompleted }
        )
        return sorted.mapIndexed { idx, row ->
            val prev = sorted.getOrNull(idx - 1)
            val tieReason = when {
                prev != null && prev.totalPoints == row.totalPoints ->
                    if (prev.spiritPoints != row.spiritPoints) "Tie-Break #1: Scout Spirit"
                    else "Tie-Break #2: Patrol Method"
                idx > 0 -> "${sorted.first().totalPoints - row.totalPoints} pts behind 1st"
                else -> "Outright Points Lead"
            }
            val ribbon = when {
                idx == 0 -> "1st Place Gold Sled Honor"
                idx == 1 -> "2nd Place Silver Sled Honor"
                idx == 2 -> "3rd Place Bronze Sled Honor"
                row.spiritPoints >= 23 * maxOf(1, row.stationsCompleted) -> "Scout Oath & Law Spirit Honor"
                else -> "Frontier Trail Completion Ribbon"
            }
            MayorRaceStandingRowKt(
                rank = idx + 1,
                unitAndPatrolName = row.unitAndPatrolName,
                stationsCompleted = row.stationsCompleted,
                totalPoints = row.totalPoints,
                averagePerStation = row.averagePerStation,
                spiritPoints = row.spiritPoints,
                patrolMethodPoints = row.patrolMethodPoints,
                tieBreakReason = tieReason,
                ribbonTitle = ribbon
            )
        }
    }

    private fun escHtml(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    fun buildPatrolAwardCertificateHtml(
        eventName: String,
        standing: MayorRaceStandingRowKt,
        state: FieldhouseState,
        todayIso: String = LocalDate.now().toString()
    ): FieldhouseV390FlagshipLogic.ShareableVisualBriefKt {
        val profile = state.profileOverride
        val slug = standing.unitAndPatrolName
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .ifBlank { "patrol" }
        val filename = "frontier-award-$slug-$todayIso.html"
        val title = "${standing.ribbonTitle} — ${standing.unitAndPatrolName}"

        val plain = buildString {
            appendLine("SCOUTING AMERICA • HAWK MOUNTAIN COUNCIL • FRONTIER DISTRICT")
            appendLine("${eventName.uppercase()} — OFFICIAL PATROL CITATION")
            appendLine("Award: ${standing.ribbonTitle} (Overall Rank #${standing.rank})")
            appendLine("Presented To: ${standing.unitAndPatrolName} (Patrol Award — Zero Youth PII)")
            appendLine("Score: ${standing.totalPoints} Total Pts across ${standing.stationsCompleted} Station(s) | Scout Spirit: ${standing.spiritPoints} Pts")
            appendLine("Date: $todayIso • Hawk Mountain Scout Reservation")
            append("Signed: ${profile.name} (Frontier District Activities Lead) & Andy Rimby (District Commissioner)")
        }

        val html = """
            <!DOCTYPE html>
            <html lang="en">
            <head>
            <meta charset="utf-8" />
            <meta name="viewport" content="width=device-width,initial-scale=1" />
            <title>${escHtml(title)}</title>
            <style>
              body { margin:0; background:#0d1c15; color:#f4f7f4; font-family:Georgia,"Times New Roman",serif; padding:24px; }
              .frame { max-width:820px; margin:0 auto; background:linear-gradient(160deg,#13281f,#0d1c15); border:4px double #f3be58; border-radius:24px; padding:34px 28px; text-align:center; }
              .council { font-family:-apple-system,sans-serif; font-size:12px; font-weight:800; letter-spacing:0.14em; text-transform:uppercase; color:#f3be58; }
              h1 { font-size:26px; margin:10px 0 4px; color:#ffffff; }
              .award { display:inline-block; margin:12px 0; padding:7px 20px; border-radius:999px; background:rgba(243,190,88,0.2); border:1px solid #f3be58; color:#f3be58; font-family:-apple-system,sans-serif; font-size:13px; font-weight:800; text-transform:uppercase; }
              .patrol { font-size:30px; font-weight:700; color:#fef3c7; margin:14px 0 8px; }
              .stats { font-family:-apple-system,sans-serif; font-size:14px; color:#b7cec1; margin:12px 0 22px; }
              .sigs { display:flex; justify-content:space-around; flex-wrap:wrap; gap:18px; margin-top:26px; padding-top:16px; border-top:1px solid rgba(243,190,88,0.28); font-family:-apple-system,sans-serif; font-size:12px; color:#d2e2d9; }
              .sig-line strong { display:block; font-size:14px; color:#fff; }
              @media print { body { background:#fff; color:#111; padding:0; } .frame { background:#fff; color:#111; border-color:#8a5a00; } h1,.patrol,.sig-line strong { color:#111; } .council,.award { color:#8a5a00; border-color:#8a5a00; } .stats,.sigs { color:#333; } }
            </style>
            </head>
            <body>
              <div class="frame">
                <div class="council">Scouting America • ${escHtml(profile.council)} • ${escHtml(profile.district)}</div>
                <h1>${escHtml(eventName)}</h1>
                <div class="award">★ ${escHtml(standing.ribbonTitle)} · Rank #${standing.rank} ★</div>
                <div>Presented in recognition of Patrol Method, Outdoor Skill &amp; the Scout Oath and Law to</div>
                <div class="patrol">${escHtml(standing.unitAndPatrolName)}</div>
                <div class="stats">
                  <strong>${standing.totalPoints} Total Points</strong> across ${standing.stationsCompleted} Station(s)
                  • Avg ${standing.averagePerStation} pts/station • Scout Spirit ${standing.spiritPoints} pts
                </div>
                <div class="sigs">
                  <div class="sig-line"><strong>${escHtml(profile.name)}</strong>Frontier District Activities Lead</div>
                  <div class="sig-line"><strong>Andy Rimby</strong>Frontier District &amp; Roundtable Commissioner</div>
                  <div class="sig-line"><strong>${escHtml(todayIso)}</strong>Hawk Mountain Scout Reservation</div>
                </div>
              </div>
            </body>
            </html>
        """.trimIndent()

        return FieldhouseV390FlagshipLogic.ShareableVisualBriefKt(
            filename = filename,
            title = title,
            html = html,
            plainSummary = plain
        )
    }

    // ========================================================================
    // 5. TROOP 377 END-TO-END "OUTING LIFECYCLE AUTOPILOT"
    // ========================================================================

    data class OutingLifecycleGateKt(
        val id: String,
        val label: String,
        val passed: Boolean,
        val weightPct: Int,
        val earnedPct: Int,
        val detail: String
    )

    data class OutingLifecycleEvaluationKt(
        val readinessPct: Int,
        val verdictLabel: String,
        val gates: List<OutingLifecycleGateKt>,
        val carryForwardRepairs: List<QuartermasterGearItem>
    )

    fun evaluateTroop377OutingLifecycle(state: FieldhouseState): OutingLifecycleEvaluationKt {
        val report = FieldhouseDomainLogic.evaluateOutingCompliance(state.outingCalculator)
        val safety = state.fieldSafety
        val qm = state.quartermasterDuty
        val v360 = state.fieldCommandV360
        val v370 = state.fieldOpsV370
        val driverEval = FieldhouseV370Logic.evaluateDriverManifestSafety(v370.driverManifest)

        val gates = mutableListOf<OutingLifecycleGateKt>()

        // Gate 1 (25%): 2027 GTSS Two-Deep 21+ & Overnight Female 21+
        val g1Pass = report.hasTwoDeep21Plus && report.femaleLeaderSatisfied
        gates.add(
            OutingLifecycleGateKt(
                id = "gate-leadership",
                label = "2027 GTSS Two-Deep 21+ & Overnight Female Coverage",
                passed = g1Pass,
                weightPct = 25,
                earnedPct = if (g1Pass) 25 else if (report.hasTwoDeep21Plus) 12 else 0,
                detail = when {
                    g1Pass -> "${state.outingCalculator.registered21PlusLeaders} registered 21+ leaders (non-MBC-only)"
                    !report.hasTwoDeep21Plus -> "Requires at least 2 registered 21+ leaders (Code 42 MBC-only excluded)"
                    else -> "Overnight with female youth requires ≥1 registered female 21+ leader"
                }
            )
        )

        // Gate 2 (20%): Two-Leg Seatbelts & No-1-on-1 Driver Manifest
        val fleetConfigured = state.outingCalculator.vehicles.isNotEmpty()
        val g2Pass = fleetConfigured && report.allCompliant && !driverEval.hasOneOnOneConflict
        gates.add(
            OutingLifecycleGateKt(
                id = "gate-transport",
                label = "Two-Leg Seatbelts & No-1-on-1 Driver Manifest",
                passed = g2Pass,
                weightPct = 20,
                earnedPct = if (g2Pass) 20 else if (fleetConfigured && !driverEval.hasOneOnOneConflict) 10 else 0,
                detail = when {
                    g2Pass -> "Fri ${report.outboundSeatbelts}b / Sun ${report.returnSeatbelts}b for ${report.totalPassengers} riders"
                    driverEval.hasOneOnOneConflict -> "1-on-1 adult/youth vehicle conflict detected in driver manifest"
                    !fleetConfigured -> "Add outing vehicles to verify Friday outbound & Sunday return seatbelts"
                    else -> "Check outbound/return seatbelt capacity vs. total headcount"
                }
            )
        )

        // Gate 3 (15%): SAFE 4-Point & Hazardous Weather
        val safeCount = listOf(
            safety.safeSupervision,
            safety.safeAssessment,
            safety.safeFitnessSkill,
            safety.safeEquipmentEnv,
            safety.hazardousWeatherCurrent
        ).count { it }
        gates.add(
            OutingLifecycleGateKt(
                id = "gate-safe",
                label = "SAFE 4-Point Checklist & Hazardous Weather Currency",
                passed = safeCount == 5,
                weightPct = 15,
                earnedPct = ((safeCount / 5.0) * 15.0).roundToInt(),
                detail = "$safeCount/5 SAFE & Hazardous Weather gates verified"
            )
        )

        // Gate 4 (15%): OKPIK Cold-Weather Shakedown
        val okpikTotal = FieldhouseV370Logic.OKPIK_WINTER_CHECKLIST.size.coerceAtLeast(1)
        val okpikDone = FieldhouseV370Logic.OKPIK_WINTER_CHECKLIST.count { v370.okpikCheckedIds[it.id] == true }
        val g4Pass = okpikDone >= ceil(okpikTotal * 0.75).toInt()
        gates.add(
            OutingLifecycleGateKt(
                id = "gate-shakedown",
                label = "OKPIK Cold-Weather & Personal Gear Shakedown",
                passed = g4Pass,
                weightPct = 15,
                earnedPct = ((okpikDone.toDouble() / okpikTotal) * 15.0).roundToInt(),
                detail = "$okpikDone/$okpikTotal OKPIK cold-weather checks completed"
            )
        )

        // Gate 5 (10%): Commissary Sanitize & <40°F Cold Chain
        val commScore = (if (v360.commissary.threeTubSanitizeReady) 5 else 0) +
            (if (v360.commissary.coldChainUnder40Ready) 5 else 0)
        gates.add(
            OutingLifecycleGateKt(
                id = "gate-commissary",
                label = "Patrol Commissary 3-Tub Sanitize & <40°F Cold Chain",
                passed = commScore == 10,
                weightPct = 10,
                earnedPct = commScore,
                detail = if (commScore == 10) "3-tub hot sanitize + <40°F cooler chain verified"
                else "Confirm 3-tub dish sanitize kit and <40°F cooler thermometer check"
            )
        )

        // Gate 6 (15%): Quartermaster Readiness & Zero Wet/Repair Carry-Forward
        val carryForward = qm.gearItems.filter { it.status == "Needs Repair / Wet" }
        val g6Pass = qm.gearItems.isNotEmpty() && carryForward.isEmpty()
        gates.add(
            OutingLifecycleGateKt(
                id = "gate-quartermaster",
                label = "Quartermaster Tents/Stoves & Post-Trip Repair Clear",
                passed = g6Pass,
                weightPct = 15,
                earnedPct = if (g6Pass) 15 else maxOf(0, 15 - carryForward.size * 8),
                detail = if (g6Pass) "All ${qm.gearItems.size} troop crates Packed Ready / Checked Out"
                else "${carryForward.size} item(s) flagged \"Needs Repair / Wet\" from prior outing"
            )
        )

        val readiness = gates.sumOf { it.earnedPct }.coerceIn(0, 100)
        val verdict = when {
            readiness >= 85 -> "GO FOR LAUNCH"
            readiness >= 60 -> "ALMOST READY"
            else -> "PRE-FLIGHT ACTION NEEDED"
        }

        return OutingLifecycleEvaluationKt(
            readinessPct = readiness,
            verdictLabel = verdict,
            gates = gates,
            carryForwardRepairs = carryForward
        )
    }

    // ========================================================================
    // 6. INTERACTIVE 2027 GTSS & ADVANCEMENT "FIELD REFEREE" CALCULATORS
    // ========================================================================

    data class TentingAndBuddyMatrixInputKt(
        val maleAge10to11: Int = 0,
        val maleAge12to13: Int = 0,
        val maleAge14to15: Int = 0,
        val maleAge16to17: Int = 0,
        val femaleAge10to11: Int = 0,
        val femaleAge12to13: Int = 0,
        val femaleAge14to15: Int = 0,
        val femaleAge16to17: Int = 0,
        val adultLeadersAndParents: Int = 2,
        val tentCapacityPerYouthTent: Int = 2
    )

    data class TentingAndBuddyMatrixVerdictKt(
        val totalYouth: Int,
        val maleYouthTents: Int,
        val femaleYouthTents: Int,
        val totalYouthTents: Int,
        val separateAdultTents: Int,
        val sameGenderBuddyPairs: Int,
        val mixedGenderTruddiesOf3: Int,
        val isolatedYouthCount: Int,
        val compliant: Boolean,
        val headline: String,
        val guidanceLines: List<String>,
        val citedCardText: String
    )

    fun evaluateYouthTentingAndBuddyMatrix(
        input: TentingAndBuddyMatrixInputKt
    ): TentingAndBuddyMatrixVerdictKt {
        val cap = input.tentCapacityPerYouthTent.coerceIn(1, 4)
        fun tentsFor(n: Int): Int = (maxOf(0, n) + cap - 1) / cap

        val m10 = maxOf(0, input.maleAge10to11)
        val m12 = maxOf(0, input.maleAge12to13)
        val m14 = maxOf(0, input.maleAge14to15)
        val m16 = maxOf(0, input.maleAge16to17)
        val f10 = maxOf(0, input.femaleAge10to11)
        val f12 = maxOf(0, input.femaleAge12to13)
        val f14 = maxOf(0, input.femaleAge14to15)
        val f16 = maxOf(0, input.femaleAge16to17)
        val adults = maxOf(0, input.adultLeadersAndParents)

        val maleYouthTents = tentsFor(m10) + tentsFor(m12) + tentsFor(m14) + tentsFor(m16)
        val femaleYouthTents = tentsFor(f10) + tentsFor(f12) + tentsFor(f14) + tentsFor(f16)
        val totalYouthTents = maleYouthTents + femaleYouthTents
        val separateAdultTents = adults

        val totalMale = m10 + m12 + m14 + m16
        val totalFemale = f10 + f12 + f14 + f16
        val totalYouth = totalMale + totalFemale

        var sameGenderBuddyPairs = (totalMale / 2) + (totalFemale / 2)
        var remMale = totalMale % 2
        var remFemale = totalFemale % 2
        var mixedTruddies = 0
        var sameTriples = 0

        if (remMale == 1 && totalMale >= 3) {
            sameGenderBuddyPairs -= 1
            sameTriples += 1
            remMale = 0
        }
        if (remFemale == 1 && totalFemale >= 3) {
            sameGenderBuddyPairs -= 1
            sameTriples += 1
            remFemale = 0
        }
        if (remMale == 1 && remFemale == 0 && totalFemale >= 2 && totalMale == 1) {
            sameGenderBuddyPairs -= 1
            mixedTruddies += 1
            remMale = 0
        } else if (remFemale == 1 && remMale == 0 && totalMale >= 2 && totalFemale == 1) {
            sameGenderBuddyPairs -= 1
            mixedTruddies += 1
            remFemale = 0
        }

        val isolated = remMale + remFemale
        val compliant = isolated == 0 && (totalYouth == 0 || adults >= 2)
        val headline = when {
            totalYouth == 0 -> "Enter youth bracket counts to compute 2-year tenting & buddy matrix"
            compliant -> "GTSS Compliant: $totalYouthTents Youth Tents + $separateAdultTents Separate Adult Tents"
            isolated > 0 -> "Buddy Alert: $isolated Scout(s) lack a valid same-gender buddy or 3-Scout truddy"
            else -> "Two-Deep Alert: At least 2 registered 21+ leaders required"
        }

        val guidance = listOf(
            "Scouts BSA Separate Tenting: Adults NEVER tent with youth in Scouts BSA (including parents). Plan $separateAdultTents separate adult tent(s).",
            "Strict 2-Year Age Gap & Same Gender: $maleYouthTents male youth tent(s) + $femaleYouthTents female youth tent(s) across 10–11, 12–13, 14–15, and 16–17 brackets.",
            buildString {
                append("Buddy & Truddy Groups: $sameGenderBuddyPairs same-gender pair(s)")
                if (sameTriples > 0) append(", $sameTriples same-gender trio(s)")
                if (mixedTruddies > 0) append(", and $mixedTruddies mixed-gender 3-Scout \"truddy\" (2-year age rule applies)")
                append(". Mixed-gender pairs of 2 are prohibited.")
            }
        )

        val cited = buildString {
            appendLine("2027 GTSS TENTING & BUDDY REFEREE VERDICT")
            appendLine("Verdict: $headline")
            guidance.forEach { appendLine("• $it") }
            append("Citation: Scouting America Guide to Safe Scouting (Early 2027) — Youth Protection & Barriers to Abuse (Accommodations & Buddy System).")
        }

        return TentingAndBuddyMatrixVerdictKt(
            totalYouth = totalYouth,
            maleYouthTents = maleYouthTents,
            femaleYouthTents = femaleYouthTents,
            totalYouthTents = totalYouthTents,
            separateAdultTents = separateAdultTents,
            sameGenderBuddyPairs = sameGenderBuddyPairs,
            mixedGenderTruddiesOf3 = mixedTruddies,
            isolatedYouthCount = isolated,
            compliant = compliant,
            headline = headline,
            guidanceLines = guidance,
            citedCardText = cited
        )
    }

    data class Gta2027RefereeInputKt(
        val itemType: String = "Rank Advancement", // "Rank Advancement" | "Merit Badge"
        val workStartedBeforeJan1_2027: Boolean = true,
        val transitioningToNextRank: Boolean = false,
        val registrationCurrentlyActiveUnexpired: Boolean = true
    )

    data class Gta2027RefereeVerdictKt(
        val status: String, // "grandfathered-2026" | "use-2027-rules" | "blocked-unregistered"
        val badgeLabel: String,
        val headline: String,
        val explanation: String,
        val citedReplyText: String
    )

    fun evaluateGta2027GrandfatheringReferee(input: Gta2027RefereeInputKt): Gta2027RefereeVerdictKt {
        if (!input.registrationCurrentlyActiveUnexpired) {
            val headline = "STOP — Active Paid Registration Required Starting Jan 1, 2027 (Grace Sunset)"
            val explanation = "Legacy 60-day membership grace periods ended December 31, 2026. A youth must hold an active, unexpired registration to participate in Scouting activities or earn/approve advancement on or after Jan 1, 2027."
            return Gta2027RefereeVerdictKt(
                status = "blocked-unregistered",
                badgeLabel = "REGISTRATION REQUIRED",
                headline = headline,
                explanation = explanation,
                citedReplyText = "2027 ADVANCEMENT & MEMBERSHIP RULING\nVerdict: $headline\n• $explanation\nCitation: Scouting America Jan 1, 2027 Membership Grace-Period Sunset & Guide to Advancement 4.0.0.1."
            )
        }

        if (input.workStartedBeforeJan1_2027 &&
            !(input.itemType == "Rank Advancement" && input.transitioningToNextRank)
        ) {
            val headline = "Grandfathered — May Complete Current ${input.itemType} Under Prior Requirements"
            val explanation = if (input.itemType == "Rank Advancement") {
                "Under Guide to Advancement 4.0.0.1, because the Scout genuinely began requirement work on THIS specific rank before Jan 1, 2027, they may finish that rank under the prior requirements. Once they earn it and start the NEXT rank in 2027, the 2027 requirements apply."
            } else {
                "Under Guide to Advancement 7.0.4.3, because the Scout genuinely began actual requirement work on this Merit Badge with a counselor before Jan 1, 2027, they may finish the badge under the prior requirements."
            }
            val sec = if (input.itemType == "Rank Advancement") "4.0.0.1" else "7.0.4.3"
            return Gta2027RefereeVerdictKt(
                status = "grandfathered-2026",
                badgeLabel = "GRANDFATHERED ✓",
                headline = headline,
                explanation = explanation,
                citedReplyText = "2027 ADVANCEMENT GRANDFATHERING RULING\nVerdict: $headline\n• $explanation\nCitation: Scouting America Guide to Advancement $sec (Effective Jan 1, 2027)."
            )
        }

        val headline = "Use Official Jan 1, 2027 ${input.itemType} Requirements"
        val explanation = if (input.itemType == "Rank Advancement" && input.transitioningToNextRank) {
            "Grandfathering applies only to the single rank already underway before Jan 1, 2027. When advancing to the NEXT rank on or after Jan 1, 2027, the Scout uses the updated 2027 rank requirements."
        } else {
            "Any ${input.itemType.lowercase()} started on or after January 1, 2027 must use the updated 2027 requirements."
        }
        return Gta2027RefereeVerdictKt(
            status = "use-2027-rules",
            badgeLabel = "2027 REQUIREMENTS",
            headline = headline,
            explanation = explanation,
            citedReplyText = "2027 ADVANCEMENT REQUIREMENTS RULING\nVerdict: $headline\n• $explanation\nCitation: Scouting America Guide to Advancement 4.0.0.1 & 7.0.4.3 (Effective Jan 1, 2027)."
        )
    }
}
