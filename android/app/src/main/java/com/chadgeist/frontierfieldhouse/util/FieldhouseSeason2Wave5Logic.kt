package com.chadgeist.frontierfieldhouse.util

import com.chadgeist.frontierfieldhouse.data.FieldhouseSeedAndCodec
import com.chadgeist.frontierfieldhouse.model.*
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class MissionModeSpecKt(
    val id: String,
    val label: String,
    val shortLabel: String,
    val targetTabKey: String, // "units" | "roundtable" | "troop377" | "policy2027"
    val description: String
)

data class CrossRolePriorityInboxItemKt(
    val id: String,
    val sourceKind: String, // "pinned" | "unit-visit" | "follow-up" | "my-scouting" | "milestone" | "troop-377"
    val roleScope: String, // "units" | "roundtable" | "troop377" | "policy2027"
    val roleBadge: String,
    val title: String,
    val subtitle: String,
    val urgencyRank: Int, // 0 = overdue/pinned, 1 = <=3d / 35+d, 2 = 14d / 25+d
    val dueBadge: String,
    val targetTabKey: String,
    val targetUnitId: String? = null,
    val isPinnedCustom: Boolean = false
)

data class CrossRolePriorityInboxEvaluationKt(
    val activeMissionMode: String,
    val effectiveMissionMode: String,
    val effectiveMissionHeadline: String,
    val items: List<CrossRolePriorityInboxItemKt>,
    val urgentCount: Int,
    val unsyncedContactsCount: Int,
    val overdueUnitsCount: Int
)

data class GlobalFieldhouseSearchResultKt(
    val id: String,
    val category: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val targetTabKey: String,
    val targetUnitId: String? = null,
    val score: Int
)

data class SmartUnitCoachingSuggestionKt(
    val unitId: String,
    val badgeLabel: String,
    val programType: String,
    val signalBadge: String,
    val urgencyLevel: String, // "high" | "medium" | "steady"
    val observedFact: String,
    val collaborativeQuestion: String,
    val suggestedFollowUp: String
)

data class PortfolioSmartCoachingSummaryKt(
    val suggestions: List<SmartUnitCoachingSuggestionKt>,
    val highPriorityCount: Int,
    val configuredUnitsCount: Int,
    val topHeadline: String
)

object FieldhouseSeason2Wave5Logic {

    val MISSION_MODES: List<MissionModeSpecKt> = listOf(
        MissionModeSpecKt(
            id = "auto",
            label = "Auto Smart Focus",
            shortLabel = "Auto Focus",
            targetTabKey = "units",
            description = "Surfaces your highest-priority 14-day Scouting action automatically."
        ),
        MissionModeSpecKt(
            id = "unit-visit",
            label = "Unit Visit Night",
            shortLabel = "Unit Visit",
            targetTabKey = "units",
            description = "Quick-jumps to unit contact logging, live visit scratchpad & coaching prompts."
        ),
        MissionModeSpecKt(
            id = "oley-rt",
            label = "Oley Roundtable Night",
            shortLabel = "Oley RT",
            targetTabKey = "roundtable",
            description = "6:15 PM DC Huddle, 7:00 PM Frontier Roundtable roll call & breakout clinics."
        ),
        MissionModeSpecKt(
            id = "district-field",
            label = "Klondike / District Event",
            shortLabel = "District Field",
            targetTabKey = "roundtable",
            description = "Sled 10-essentials, NWS windchill, FRS/GMRS radio relay & 100-pt station judge."
        ),
        MissionModeSpecKt(
            id = "troop-377",
            label = "Troop 377F Outing / Event",
            shortLabel = "Troop 377F",
            targetTabKey = "troop377",
            description = "GTSS seatbelt/2-deep gate, campsite duty roster, HMSR camp & fundraisers."
        )
    )

    private val PORTFOLIO_CODE_TO_UNIT_ID: Map<String, String> = mapOf(
        "P-307F" to "pack-307",
        "P-333F" to "pack-333",
        "P-358B" to "pack-358",
        "T-358B" to "troop-358",
        "P-585F" to "pack-585",
        "T-585F" to "troop-585"
    )

    private fun parseIsoLocalDate(raw: String?): LocalDate? {
        if (raw.isNullOrBlank()) return null
        val slice = raw.trim().take(10)
        return try {
            LocalDate.parse(slice)
        } catch (_: Exception) {
            null
        }
    }

    fun diffDaysBetween(from: LocalDate, toIso: String?): Long? {
        val target = parseIsoLocalDate(toIso) ?: return null
        return ChronoUnit.DAYS.between(from, target)
    }

    private fun getLatestUnitContactDate(
        state: FieldhouseState,
        unitId: String,
        pairedGroup: String?
    ): String? {
        var latest: String? = null
        for (c in state.contacts) {
            val matches = c.unitId == unitId ||
                (pairedGroup == "358" && c.unitId == "paired-358") ||
                (pairedGroup == "585" && c.unitId == "paired-585")
            if (!matches) continue
            val parsed = parseIsoLocalDate(c.contactDate) ?: continue
            val iso = parsed.toString()
            if (latest == null || iso > latest) latest = iso
        }
        return latest
    }

    // =========================================================================
    // 1. CROSS-ROLE 14-DAY PRIORITY INBOX & TONIGHT'S MISSION RESOLVER
    // =========================================================================

    fun evaluateCrossRolePriorityInbox(
        state: FieldhouseState,
        today: LocalDate = LocalDate.now()
    ): CrossRolePriorityInboxEvaluationKt {
        val s2w5 = state.season2Wave5Operations
        val dismissedSet = s2w5.dismissedAutoPriorityIds.toSet()
        val items = mutableListOf<CrossRolePriorityInboxItemKt>()

        // A. Custom Pinned Priorities
        for (pin in s2w5.pinnedPriorities) {
            if (pin.completed || pin.title.isBlank()) continue
            val daysUntil = diffDaysBetween(today, pin.dueDate)
            val dueBadge = when {
                daysUntil == null -> "Pinned"
                daysUntil < 0L -> "${-daysUntil}d overdue"
                daysUntil == 0L -> "Today"
                else -> "In ${daysUntil}d"
            }
            val roleBadge = when (pin.roleScope) {
                "roundtable" -> "Frontier RT"
                "troop377" -> "Troop 377F"
                else -> "My 6 Units"
            }
            items.add(
                CrossRolePriorityInboxItemKt(
                    id = pin.id,
                    sourceKind = "pinned",
                    roleScope = pin.roleScope,
                    roleBadge = roleBadge,
                    title = pin.title.trim(),
                    subtitle = if (pin.dueDate.isNotBlank()) "Pinned mission target (${pin.dueDate})" else "Pinned mission priority",
                    urgencyRank = 0,
                    dueBadge = dueBadge,
                    targetTabKey = pin.roleScope,
                    isPinnedCustom = true
                )
            )
        }

        // B. Unsynced my.scouting Contact Logs
        val unsyncedCount = state.contacts.count { !it.syncedToMyScouting }
        if (unsyncedCount > 0 && !dismissedSet.contains("auto-unsynced-myscouting")) {
            val plural = if (unsyncedCount == 1) "" else "s"
            items.add(
                CrossRolePriorityInboxItemKt(
                    id = "auto-unsynced-myscouting",
                    sourceKind = "my-scouting",
                    roleScope = "units",
                    roleBadge = "my.scouting",
                    title = "$unsyncedCount contact log$plural ready to paste into Commissioner Tools",
                    subtitle = "Open 1-Tap Commissioner Tools Queue to copy & mark synced",
                    urgencyRank = 1,
                    dueBadge = "Queue Ready",
                    targetTabKey = "units"
                )
            )
        }

        // C. Unit Commissioner 25+ / 35+ Day Visit Gaps (zero noise on clean-slate!)
        var overdueUnitsCount = 0
        for (spec in FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS) {
            val unit = state.units.firstOrNull { it.id == spec.unitId } ?: continue
            val latestIso = getLatestUnitContactDate(state, unit.id, unit.pairedGroup)
            val hasConfiguredData = latestIso != null ||
                unit.unitMetrics.enteredCount > 0 ||
                unit.leaders.any { it.name.isNotBlank() } ||
                unit.meetingNight.isNotBlank()
            if (!hasConfiguredData) continue

            val latestDate = parseIsoLocalDate(latestIso)
            val daysSince = if (latestDate != null) ChronoUnit.DAYS.between(latestDate, today) else null
            if (daysSince == null || daysSince >= 25L) {
                overdueUnitsCount += 1
                val autoId = "auto-visit-${unit.id}"
                if (!dismissedSet.contains(autoId)) {
                    val isRed = daysSince == null || daysSince >= 35L
                    items.add(
                        CrossRolePriorityInboxItemKt(
                            id = autoId,
                            sourceKind = "unit-visit",
                            roleScope = "units",
                            roleBadge = spec.badgeLabel,
                            title = if (daysSince == null) {
                                "${spec.badgeLabel}: First Commissioner contact log due"
                            } else {
                                "${spec.badgeLabel}: $daysSince days since last logged contact"
                            },
                            subtitle = if (unit.meetingNight.isNotBlank()) {
                                "Meets ${unit.meetingNight}${if (unit.meetingLocation.isNotBlank()) " • ${unit.meetingLocation}" else ""}"
                            } else {
                                "Friendly unit check-in or meeting visit recommended"
                            },
                            urgencyRank = if (isRed) 1 else 2,
                            dueBadge = if (daysSince == null) "First Log" else "${daysSince}d gap",
                            targetTabKey = "units",
                            targetUnitId = unit.id
                        )
                    )
                }
            }
        }

        // D. Open Contact Follow-Ups due within 14 days
        for (c in state.contacts) {
            if (c.followUpCompleted || c.followUpAction.isBlank()) continue
            val daysUntil = diffDaysBetween(today, c.followUpDueDate)
            if (daysUntil != null && daysUntil > 14L) continue
            val autoId = "auto-followup-${c.id}"
            if (dismissedSet.contains(autoId)) continue
            val targetUid = when {
                c.unitId.startsWith("paired-358") -> "pack-358"
                c.unitId.startsWith("paired-585") -> "pack-585"
                else -> c.unitId
            }
            items.add(
                CrossRolePriorityInboxItemKt(
                    id = autoId,
                    sourceKind = "follow-up",
                    roleScope = "units",
                    roleBadge = c.unitName.ifBlank { "Unit Follow-Up" },
                    title = c.followUpAction.trim(),
                    subtitle = "From ${c.contactDate} ${c.contactFormat}",
                    urgencyRank = if (daysUntil != null && daysUntil <= 0L) 0 else 1,
                    dueBadge = when {
                        daysUntil == null -> "Open"
                        daysUntil < 0L -> "${-daysUntil}d overdue"
                        daysUntil == 0L -> "Due Today"
                        else -> "Due in ${daysUntil}d"
                    },
                    targetTabKey = "units",
                    targetUnitId = targetUid
                )
            )
        }

        // E. Upcoming 14-Day Scouting Milestones (respects frontierOnlyFilter!)
        for (ms in state.milestones) {
            if (state.frontierOnlyFilter && !ms.isFrontier) continue
            val daysUntil = diffDaysBetween(today, ms.date) ?: continue
            if (daysUntil < -1L || daysUntil > 14L) continue
            val autoId = "auto-ms-${ms.id}"
            if (dismissedSet.contains(autoId)) continue
            val tabKey = when (ms.category) {
                "Troop 377" -> "troop377"
                "2027 Policy" -> "policy2027"
                "Commissioner" -> "units"
                else -> "roundtable"
            }
            items.add(
                CrossRolePriorityInboxItemKt(
                    id = autoId,
                    sourceKind = "milestone",
                    roleScope = tabKey,
                    roleBadge = ms.category,
                    title = ms.title,
                    subtitle = if (ms.location.isNotBlank()) "${ms.date} • ${ms.location}" else ms.date,
                    urgencyRank = if (daysUntil <= 2L) 0 else 2,
                    dueBadge = when {
                        daysUntil < 0L -> "Yesterday"
                        daysUntil == 0L -> "Today"
                        daysUntil == 1L -> "Tomorrow"
                        else -> "In ${daysUntil}d"
                    },
                    targetTabKey = tabKey
                )
            )
        }

        // F. Troop 377F Open HMSR Deposit Milestones within 14 days
        for (dep in state.hmsrCamp.depositMilestones) {
            if (dep.completed || dep.dueDate.isBlank()) continue
            val daysUntil = diffDaysBetween(today, dep.dueDate) ?: continue
            if (daysUntil > 14L) continue
            val autoId = "auto-hmsr-${dep.id}"
            if (dismissedSet.contains(autoId)) continue
            items.add(
                CrossRolePriorityInboxItemKt(
                    id = autoId,
                    sourceKind = "troop-377",
                    roleScope = "troop377",
                    roleBadge = "Troop 377F HMSR",
                    title = dep.label,
                    subtitle = "HMSR Summer Camp milestone (${dep.dueDate})",
                    urgencyRank = if (daysUntil <= 0L) 0 else 1,
                    dueBadge = when {
                        daysUntil < 0L -> "${-daysUntil}d overdue"
                        daysUntil == 0L -> "Due Today"
                        else -> "In ${daysUntil}d"
                    },
                    targetTabKey = "troop377"
                )
            )
        }

        val sorted = items.sortedWith(
            compareBy<CrossRolePriorityInboxItemKt> { it.urgencyRank }.thenBy { it.title }
        )

        val effectiveMode = if (s2w5.activeMissionMode != "auto" &&
            MISSION_MODES.any { it.id == s2w5.activeMissionMode }
        ) {
            s2w5.activeMissionMode
        } else {
            val rtDays = diffDaysBetween(today, state.roundtable.nextMeetingDate)
            when {
                rtDays != null && rtDays in 0L..2L -> "oley-rt"
                state.season2Wave4Operations.coldWeatherSafety.hasWeatherReading -> "district-field"
                sorted.firstOrNull()?.roleScope == "troop377" -> "troop-377"
                sorted.firstOrNull()?.roleScope == "roundtable" -> "oley-rt"
                else -> "unit-visit"
            }
        }

        val urgentCount = sorted.count { it.urgencyRank <= 1 }
        val headline = sorted.firstOrNull()?.title
            ?: "Clean 14-day slate — log a unit visit, sync calendar, or pin tonight’s goal"

        return CrossRolePriorityInboxEvaluationKt(
            activeMissionMode = s2w5.activeMissionMode,
            effectiveMissionMode = effectiveMode,
            effectiveMissionHeadline = headline,
            items = sorted,
            urgentCount = urgentCount,
            unsyncedContactsCount = unsyncedCount,
            overdueUnitsCount = overdueUnitsCount
        )
    }

    fun buildPriorityInboxGameplanText(
        state: FieldhouseState,
        today: LocalDate = LocalDate.now()
    ): String {
        val profile = state.profileOverride
        val ev = evaluateCrossRolePriorityInbox(state, today)
        return buildString {
            appendLine("FRONTIER FIELDHOUSE — 14-DAY CROSS-ROLE SCOUTING GAMEPLAN ($today)")
            appendLine("Scouter: ${profile.name} (${profile.district}, ${profile.council})")
            appendLine("Urgent Priorities: ${ev.urgentCount} | Total 14-Day Items: ${ev.items.size} | Unsynced my.scouting Logs: ${ev.unsyncedContactsCount}")
            appendLine()
            if (ev.items.isEmpty()) {
                appendLine("• All 14-day unit, Frontier Roundtable, and Troop 377F queues are clear.")
            } else {
                ev.items.take(15).forEach { item ->
                    appendLine("• [${item.roleBadge} • ${item.dueBadge}] ${item.title}")
                    if (item.subtitle.isNotBlank()) {
                        appendLine("  - ${item.subtitle}")
                    }
                }
            }
        }.trim()
    }

    // =========================================================================
    // 2. GLOBAL SUB-10MS OFFLINE SEARCH ACROSS ALL 4 ROLES & 44 FRONTIER UNITS
    //    (Strictly excludes confidentialCoachingNote & commissionerPrivateNotes!)
    // =========================================================================

    fun searchFieldhouseGlobalIndex(
        state: FieldhouseState,
        rawQuery: String,
        limit: Int = 24
    ): List<GlobalFieldhouseSearchResultKt> {
        val q = rawQuery.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        val tokens = q.split(Regex("\\s+")).filter { it.isNotBlank() }

        fun scoreHaystack(title: String, body: String): Int {
            val tLow = title.lowercase()
            val bLow = body.lowercase()
            var score = 0
            for (tok in tokens) {
                val inTitle = tLow.contains(tok)
                val inBody = bLow.contains(tok)
                if (!inTitle && !inBody) return 0
                if (tLow.startsWith(tok)) score += 12
                else if (inTitle) score += 8
                if (inBody) score += 3
            }
            return score
        }

        val results = mutableListOf<GlobalFieldhouseSearchResultKt>()

        // 1. My 6 Portfolio Units (NO confidentialCoachingNote!)
        for (spec in FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS) {
            val unit = state.units.firstOrNull { it.id == spec.unitId } ?: continue
            val leadersText = unit.leaders
                .filter { it.name.isNotBlank() }
                .joinToString(", ") { "${it.role}: ${it.name}" }
            val body = listOf(
                unit.name,
                spec.badgeLabel,
                unit.charteredOrg,
                unit.meetingNight,
                unit.meetingLocation,
                unit.meetingAddress,
                leadersText,
                unit.unitMetrics.compactSummary()
            ).joinToString(" ")
            val sc = scoreHaystack("${spec.badgeLabel} ${unit.name}", body)
            if (sc > 0) {
                val sub = listOf(unit.meetingNight, unit.meetingLocation, leadersText)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                    .ifBlank { "Tap to open dedicated Unit Commissioner workspace" }
                results.add(
                    GlobalFieldhouseSearchResultKt(
                        id = "search-unit-${unit.id}",
                        category = "My 6 Units",
                        title = "${spec.badgeLabel} — ${unit.charteredOrg.ifBlank { unit.name }}",
                        subtitle = sub,
                        badge = "Portfolio Unit",
                        targetTabKey = "units",
                        targetUnitId = unit.id,
                        score = sc + 4
                    )
                )
            }
        }

        // 2. Authoritative 44 Frontier District (05) Units
        val presentSet = state.districtOpsV410.rtPresentUnitCodes.toSet()
        for (code in FieldhouseWave9Logic.FRONTIER_44_UNIT_CODES) {
            val isPack = code.startsWith("P-")
            val numPart = code.drop(2)
            val expandedTitle = if (isPack) "Frontier Pack $numPart ($code)" else "Frontier Troop $numPart ($code)"
            val portfolioUid = PORTFOLIO_CODE_TO_UNIT_ID[code]
            val isTroop377 = code == "T-377F"
            val body = "$code $expandedTitle District 05 Hawk Mountain Council ${if (portfolioUid != null) "My 6 Units Commissioner Portfolio" else ""} ${if (isTroop377) "Chad ASM Special Events Chair" else ""}"
            val sc = scoreHaystack(expandedTitle, body)
            if (sc > 0) {
                results.add(
                    GlobalFieldhouseSearchResultKt(
                        id = "search-f44-$code",
                        category = "Frontier 44 Units",
                        title = expandedTitle,
                        subtitle = when {
                            portfolioUid != null -> "In your 6-Unit Commissioner Portfolio"
                            isTroop377 -> "Your Troop 377F ASM & Special Events Home Unit"
                            presentSet.contains(code) -> "Frontier District 05 • Marked Present at Roundtable"
                            else -> "Frontier District 05 Authoritative Unit Roster"
                        },
                        badge = code,
                        targetTabKey = when {
                            portfolioUid != null -> "units"
                            isTroop377 -> "troop377"
                            else -> "roundtable"
                        },
                        targetUnitId = portfolioUid,
                        score = sc
                    )
                )
            }
        }

        // 3. Frontier Roundtable & District Activities (NO commissionerPrivateNotes!)
        val rt = state.roundtable
        val rtVenue = rt.location.ifBlank { FieldhouseSeedAndCodec.DEFAULT_FRONTIER_RT_VENUE }
        val rtBody = "${rtVenue} ${rt.workshopMonthTheme} ${rt.workshopBreakoutTopic} ${rt.workshopTakeaways} Andy Rimby Abby Wertman Oley Christ Lutheran 2nd Wednesday Roundtable"
        val rtScore = scoreHaystack("Frontier District Roundtable ${rt.workshopMonthTheme}", rtBody)
        if (rtScore > 0) {
            results.add(
                GlobalFieldhouseSearchResultKt(
                    id = "search-rt-main",
                    category = "Frontier RT & Events",
                    title = if (rt.workshopMonthTheme.isNotBlank()) "Oley Roundtable: ${rt.workshopMonthTheme}" else "Frontier District Roundtable (2nd Wednesday)",
                    subtitle = "${rt.nextMeetingDate.ifBlank { "6:15 PM DC Huddle / 7:00 PM RT" }} • $rtVenue",
                    badge = "Roundtable",
                    targetTabKey = "roundtable",
                    score = rtScore + 2
                )
            )
        }

        for (act in state.districtActivities) {
            if (state.frontierOnlyFilter && !act.isFrontier) continue
            val sc = scoreHaystack(
                act.title,
                "${act.dateLabel} ${act.stage} ${act.volunteerLeads} ${act.gearBins} ${act.facilityNotes}"
            )
            if (sc > 0) {
                results.add(
                    GlobalFieldhouseSearchResultKt(
                        id = "search-act-${act.id}",
                        category = "Frontier RT & Events",
                        title = act.title,
                        subtitle = "${act.dateLabel.ifBlank { act.stage }} • Leads: ${act.volunteerLeads.ifBlank { "TBD" }}",
                        badge = act.stage,
                        targetTabKey = "roundtable",
                        score = sc + 2
                    )
                )
            }
        }

        for (ms in state.milestones) {
            if (state.frontierOnlyFilter && !ms.isFrontier) continue
            val sc = scoreHaystack(ms.title, "${ms.date} ${ms.category} ${ms.location}")
            if (sc > 0) {
                results.add(
                    GlobalFieldhouseSearchResultKt(
                        id = "search-ms-${ms.id}",
                        category = "Frontier RT & Events",
                        title = ms.title,
                        subtitle = if (ms.location.isNotBlank()) "${ms.date} • ${ms.location}" else ms.date,
                        badge = ms.category,
                        targetTabKey = when (ms.category) {
                            "Troop 377" -> "troop377"
                            "Commissioner" -> "units"
                            "2027 Policy" -> "policy2027"
                            else -> "roundtable"
                        },
                        score = sc
                    )
                )
            }
        }

        // 4. Troop 377F Campaigns & HMSR Camp
        for (camp in state.troopCampaigns) {
            val sc = scoreHaystack(
                camp.title,
                "${camp.keyDateLabel} ${camp.cutoffNote} ${camp.sortingAndDeliveryPlan} ${camp.collaborators.joinToString(" ")}"
            )
            if (sc > 0) {
                results.add(
                    GlobalFieldhouseSearchResultKt(
                        id = "search-t377-camp-${camp.id}",
                        category = "Troop 377F",
                        title = camp.title,
                        subtitle = "${camp.status} • ${camp.keyDateLabel.ifBlank { "Troop 377F Special Event" }}",
                        badge = "T-377F ${camp.status}",
                        targetTabKey = "troop377",
                        score = sc + 2
                    )
                )
            }
        }

        val hmsrScore = scoreHaystack(
            "2027 HMSR Hawk Mountain Summer Camp ${state.hmsrCamp.campsiteName}",
            "${state.hmsrCamp.campDatesLabel} ${state.hmsrCamp.meritBadgePrepNotes} Health Record Parts A B C Two-Deep"
        )
        if (hmsrScore > 0) {
            results.add(
                GlobalFieldhouseSearchResultKt(
                    id = "search-t377-hmsr",
                    category = "Troop 377F",
                    title = "Troop 377F — Hawk Mountain Scout Reservation (HMSR) Summer Camp",
                    subtitle = listOf(state.hmsrCamp.campDatesLabel, state.hmsrCamp.campsiteName)
                        .filter { it.isNotBlank() }
                        .joinToString(" • ")
                        .ifBlank { "Deposits, two-deep roster & AHMR Parts A/B/C counts" },
                    badge = "HMSR Camp",
                    targetTabKey = "troop377",
                    score = hmsrScore
                )
            )
        }

        // 5. 2027 Policy Cards + Cub/AOL & Winter GTSS Referee Rulings
        for (pol in state.policies) {
            val sc = scoreHaystack(
                pol.title,
                "${pol.category} ${pol.effectiveBadge} ${pol.summary} ${pol.bullets.joinToString(" ")} ${pol.citation}"
            )
            if (sc > 0) {
                results.add(
                    GlobalFieldhouseSearchResultKt(
                        id = "search-pol-${pol.id}",
                        category = "2027 Policy & GTSS",
                        title = pol.title,
                        subtitle = "${pol.effectiveBadge} • ${pol.summary}",
                        badge = pol.category,
                        targetTabKey = "policy2027",
                        score = sc + 3
                    )
                )
            }
        }

        for (cubRule in FieldhouseSeason2Wave3Logic.CUB_AND_AOL_2027_POLICY_RULINGS) {
            val sc = scoreHaystack(
                cubRule.shortTitle,
                "${cubRule.verdictBadge} ${cubRule.ruleSummary} ${cubRule.fieldCoachingTip} ${cubRule.citation}"
            )
            if (sc > 0) {
                results.add(
                    GlobalFieldhouseSearchResultKt(
                        id = "search-cub2027-${cubRule.id}",
                        category = "2027 Policy & GTSS",
                        title = "${cubRule.shortTitle} — ${cubRule.verdictBadge}",
                        subtitle = cubRule.ruleSummary,
                        badge = "2027 Cub/AOL",
                        targetTabKey = "policy2027",
                        score = sc + 2
                    )
                )
            }
        }

        for (winRule in FieldhouseSeason2Wave4Logic.WINTER_CAMPING_2027_POLICY_RULINGS) {
            val sc = scoreHaystack(
                winRule.topicLabel,
                "${winRule.verdictBadge} ${winRule.coreRuleSummary} ${winRule.fieldChecklist.joinToString(" ")} ${winRule.gtssCitation}"
            )
            if (sc > 0) {
                results.add(
                    GlobalFieldhouseSearchResultKt(
                        id = "search-win2027-${winRule.id}",
                        category = "2027 Policy & GTSS",
                        title = "${winRule.topicLabel} — ${winRule.verdictBadge}",
                        subtitle = winRule.coreRuleSummary,
                        badge = "2027 Winter GTSS",
                        targetTabKey = "policy2027",
                        score = sc + 2
                    )
                )
            }
        }

        for (w69Rule in FieldhouseSeason2Waves6To9Logic.GOVERNANCE_CAMP_ADULT_DIGITAL_2027_RULINGS) {
            val sc = scoreHaystack(
                w69Rule.topicTitle,
                "${w69Rule.domainBadge} ${w69Rule.verdictBadge} ${w69Rule.ruleSummary} ${w69Rule.fieldChecklist.joinToString(" ")} ${w69Rule.citation}"
            )
            if (sc > 0) {
                results.add(
                    GlobalFieldhouseSearchResultKt(
                        id = "search-w69-2027-${w69Rule.id}",
                        category = "2027 Policy & GTSS",
                        title = "${w69Rule.topicTitle} — ${w69Rule.verdictBadge}",
                        subtitle = w69Rule.ruleSummary,
                        badge = w69Rule.domainBadge,
                        targetTabKey = "policy2027",
                        score = sc + 2
                    )
                )
            }
        }

        for (w1114Rule in FieldhouseSeason2Waves11To14Logic.PATROL_CUB_RT_FUNDRAISING_2027_RULINGS) {
            val sc = scoreHaystack(
                w1114Rule.topicTitle,
                "${w1114Rule.waveBadge} ${w1114Rule.domainBadge} ${w1114Rule.verdictBadge} ${w1114Rule.ruleSummary} ${w1114Rule.fieldChecklist.joinToString(" ")} ${w1114Rule.citation}"
            )
            if (sc > 0) {
                results.add(
                    GlobalFieldhouseSearchResultKt(
                        id = "search-w1114-2027-${w1114Rule.id}",
                        category = "2027 Policy & GTSS",
                        title = "${w1114Rule.topicTitle} — ${w1114Rule.verdictBadge}",
                        subtitle = w1114Rule.ruleSummary,
                        badge = w1114Rule.waveBadge,
                        targetTabKey = "policy2027",
                        score = sc + 2
                    )
                )
            }
        }

        for (lesson in FieldhouseSeason2Waves11To14Logic.RT_12_MONTH_BREAKOUT_LESSON_LIBRARY) {
            for ((track, detail) in lesson.tracks) {
                val sc = scoreHaystack(
                    "${lesson.monthLabel} ${detail.title}",
                    "$track ${lesson.coreTheme} ${detail.demoHook5Min} ${detail.tableExercise10Min} ${detail.takeHomeAction}"
                )
                if (sc > 0) {
                    val monthShort = lesson.monthLabel.substringBefore("—").trim()
                    results.add(
                        GlobalFieldhouseSearchResultKt(
                            id = "search-rt-lib-${lesson.monthKey}-$track",
                            category = "Frontier RT & Events",
                            title = "${detail.title} ($monthShort)",
                            subtitle = detail.tableExercise10Min,
                            badge = "RT $track",
                            targetTabKey = "roundtable",
                            score = sc + 1
                        )
                    )
                }
            }
        }

        return results
            .sortedWith(compareByDescending<GlobalFieldhouseSearchResultKt> { it.score }.thenBy { it.title })
            .take(maxOf(1, limit))
    }

    // =========================================================================
    // 3. DETERMINISTIC SMART COACHING SUGGESTION ENGINE
    //    (Zero fake numbers, zero Youth PII, zero confidentialCoachingNote!)
    // =========================================================================

    private fun parseLeadingNumber(raw: String?): Double? {
        if (raw.isNullOrBlank()) return null
        val match = Regex("-?\\d+(\\.\\d+)?").find(raw.trim()) ?: return null
        return match.value.toDoubleOrNull()
    }

    fun evaluateSmartCoachingSuggestions(
        state: FieldhouseState,
        today: LocalDate = LocalDate.now()
    ): PortfolioSmartCoachingSummaryKt {
        val s2w3 = state.season2Wave3Operations
        val s2w4 = state.season2Wave4Operations
        val suggestions = mutableListOf<SmartUnitCoachingSuggestionKt>()
        var configuredCount = 0

        for (spec in FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS) {
            val unit = state.units.firstOrNull { it.id == spec.unitId }
            val latestIso = getLatestUnitContactDate(state, spec.unitId, unit?.pairedGroup)
            val latestDate = parseIsoLocalDate(latestIso)
            val daysSince = if (latestDate != null) ChronoUnit.DAYS.between(latestDate, today) else null
            val enteredMetrics = unit?.unitMetrics?.enteredCount ?: 0
            val namedLeaders = unit?.leaders?.count { it.name.isNotBlank() } ?: 0
            val isConfigured = latestIso != null ||
                enteredMetrics > 0 ||
                namedLeaders > 0 ||
                (unit?.meetingNight?.isNotBlank() == true)

            if (isConfigured) configuredCount += 1

            val openFollowUp = state.contacts.firstOrNull { c ->
                (c.unitId == spec.unitId ||
                    (unit?.pairedGroup == "358" && c.unitId == "paired-358") ||
                    (unit?.pairedGroup == "585" && c.unitId == "paired-585")) &&
                    !c.followUpCompleted &&
                    c.followUpAction.isNotBlank()
            }

            val progPlan = s2w3.unitProgramCoachingByUnit[spec.unitId]
            val aolPlan = s2w3.packAolRetentionByPack[spec.unitId]
            val outPlan = s2w4.unitOutdoorReadinessByUnit[spec.unitId]
            val trainingPct = parseLeadingNumber(unit?.unitMetrics?.training)
            val retentionPct = parseLeadingNumber(unit?.unitMetrics?.retention)

            when {
                !isConfigured -> suggestions.add(
                    SmartUnitCoachingSuggestionKt(
                        unitId = spec.unitId,
                        badgeLabel = spec.badgeLabel,
                        programType = spec.program,
                        signalBadge = "Baseline Setup",
                        urgencyLevel = "steady",
                        observedFact = "No unit roster, metrics, or visit logs entered yet.",
                        collaborativeQuestion = "When is a good meeting night to stop by, introduce myself, and hear the Key 3’s top priority for this season?",
                        suggestedFollowUp = "Capture Key-3 names, meeting night & official my.scouting metrics"
                    )
                )
                openFollowUp != null -> suggestions.add(
                    SmartUnitCoachingSuggestionKt(
                        unitId = spec.unitId,
                        badgeLabel = spec.badgeLabel,
                        programType = spec.program,
                        signalBadge = "Open Follow-Up",
                        urgencyLevel = "high",
                        observedFact = "Open follow-up from ${openFollowUp.contactDate}: \"${openFollowUp.followUpAction.trim()}\"",
                        collaborativeQuestion = "How did that action item come together, and is there anything from Frontier District or council that would help close the loop?",
                        suggestedFollowUp = "Close out open follow-up & log progress to Commissioner Tools"
                    )
                )
                daysSince != null && daysSince >= 25L -> suggestions.add(
                    SmartUnitCoachingSuggestionKt(
                        unitId = spec.unitId,
                        badgeLabel = spec.badgeLabel,
                        programType = spec.program,
                        signalBadge = "${daysSince}d Visit Gap",
                        urgencyLevel = if (daysSince >= 35L) "high" else "medium",
                        observedFact = "$daysSince days since last logged contact ($latestIso).",
                        collaborativeQuestion = "What recent youth win is the unit proudest of this month, and what upcoming event can I help support?",
                        suggestedFollowUp = "Log monthly unit check-in and paste to my.scouting"
                    )
                )
                spec.program == "Pack" && progPlan != null && progPlan.balooOrIolsTrainedAdultsCount < 2 && enteredMetrics > 0 -> suggestions.add(
                    SmartUnitCoachingSuggestionKt(
                        unitId = spec.unitId,
                        badgeLabel = spec.badgeLabel,
                        programType = spec.program,
                        signalBadge = "BALOO Bench (${progPlan.balooOrIolsTrainedAdultsCount})",
                        urgencyLevel = "medium",
                        observedFact = "${progPlan.balooOrIolsTrainedAdultsCount} BALOO-trained adult recorded for Pack overnight backup.",
                        collaborativeQuestion = "Would one or two Den Leaders or parents like upcoming HMC BALOO training dates so Pack campouts always have two-deep BALOO backup?",
                        suggestedFollowUp = "Share next council BALOO dates with Committee Chair & Cubmaster"
                    )
                )
                spec.program == "Pack" && aolPlan != null && aolPlan.undecidedFamiliesCount > 0 -> suggestions.add(
                    SmartUnitCoachingSuggestionKt(
                        unitId = spec.unitId,
                        badgeLabel = spec.badgeLabel,
                        programType = spec.program,
                        signalBadge = "${aolPlan.undecidedFamiliesCount} AOL Undecided",
                        urgencyLevel = "high",
                        observedFact = "${aolPlan.undecidedFamiliesCount} Arrow of Light family(s) still exploring Troop fit.",
                        collaborativeQuestion = "Would it help if we shared 2 nearby Frontier Troop open-house nights so every AOL family finds a meeting night that fits?",
                        suggestedFollowUp = "Connect AOL Den Leader with nearby Frontier Troop visit dates"
                    )
                )
                trainingPct != null && trainingPct < 75.0 -> suggestions.add(
                    SmartUnitCoachingSuggestionKt(
                        unitId = spec.unitId,
                        badgeLabel = spec.badgeLabel,
                        programType = spec.program,
                        signalBadge = "Training ${unit?.unitMetrics?.training}",
                        urgencyLevel = "medium",
                        observedFact = "Entered my.scouting Training metric is ${unit?.unitMetrics?.training}.",
                        collaborativeQuestion = "Which 1 or 2 direct-contact leaders are closest to finishing position-specific modules on my.scouting so we can celebrate 100% trained?",
                        suggestedFollowUp = "Review my.scouting Trained Leader report with Committee Chair"
                    )
                )
                retentionPct != null && retentionPct < 80.0 -> suggestions.add(
                    SmartUnitCoachingSuggestionKt(
                        unitId = spec.unitId,
                        badgeLabel = spec.badgeLabel,
                        programType = spec.program,
                        signalBadge = "Retention ${unit?.unitMetrics?.retention}",
                        urgencyLevel = "medium",
                        observedFact = "Entered Retention metric is ${unit?.unitMetrics?.retention}.",
                        collaborativeQuestion = "Are there any quiet families we could invite back specifically for the next campout, Pinewood Derby, or summer camp kickoff?",
                        suggestedFollowUp = "Support friendly family re-engagement invitation before renewal"
                    )
                )
                else -> {
                    val outdoorReady = outPlan?.registeredForNextDistrictEvent == true
                    suggestions.add(
                        SmartUnitCoachingSuggestionKt(
                            unitId = spec.unitId,
                            badgeLabel = spec.badgeLabel,
                            programType = spec.program,
                            signalBadge = if (outdoorReady) "Steady & Outdoor Ready" else "Program Momentum",
                            urgencyLevel = "steady",
                            observedFact = if (latestIso != null) {
                                "Last contact logged $latestIso (${daysSince ?: 0L}d ago)."
                            } else {
                                "$enteredMetrics/6 official unit metrics recorded."
                            },
                            collaborativeQuestion = "How is youth-led patrol/den energy feeling right now, and would a Roundtable spotlight or district camporee tie-in boost momentum?",
                            suggestedFollowUp = "Celebrate unit strengths & check next seasonal outdoor milestone"
                        )
                    )
                }
            }
        }

        val highCount = suggestions.count { it.urgencyLevel == "high" }
        val top = suggestions.firstOrNull { it.urgencyLevel == "high" }
            ?: suggestions.firstOrNull { it.urgencyLevel == "medium" }
            ?: suggestions.firstOrNull()

        return PortfolioSmartCoachingSummaryKt(
            suggestions = suggestions,
            highPriorityCount = highCount,
            configuredUnitsCount = configuredCount,
            topHeadline = if (top != null) "${top.badgeLabel}: ${top.signalBadge}" else "6-Unit Coaching Ready"
        )
    }

    fun buildSmartCoachingPrepBriefText(
        state: FieldhouseState,
        scopedUnitId: String? = null,
        today: LocalDate = LocalDate.now()
    ): String {
        val profile = state.profileOverride
        val summary = evaluateSmartCoachingSuggestions(state, today)
        val rows = if (scopedUnitId != null) {
            summary.suggestions.filter { it.unitId == scopedUnitId }
        } else {
            summary.suggestions
        }

        return buildString {
            appendLine("FRONTIER DISTRICT (05) — COLLABORATIVE COMMISSIONER COACHING PREP")
            appendLine("Prepared by: ${profile.name} (Unit Commissioner, ${profile.district}) • Date: $today")
            appendLine()
            rows.forEach { r ->
                appendLine("• ${r.badgeLabel} [${r.signalBadge}]")
                appendLine("  - Context: ${r.observedFact}")
                appendLine("  - Collaborative Question: \"${r.collaborativeQuestion}\"")
                appendLine("  - Suggested Next Step: ${r.suggestedFollowUp}")
            }
            appendLine()
            appendLine("(Sanitized collaborative coaching sheet — zero Youth PII and zero confidential struggle notes.)")
        }.trim()
    }
}
