package com.chadgeist.frontierfieldhouse.util

import com.chadgeist.frontierfieldhouse.model.*
import java.time.Instant
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt

data class MySixRtRollCallItemKt(
    val unitId: String,
    val rtCode: String,
    val badgeLabel: String,
    val unitName: String
)

data class MyFourPackBridgeSpecKt(
    val unitId: String,
    val badgeLabel: String,
    val pairedTroopCode: String?,
    val suggestedTroopCodes: List<String>
)

data class RtMySixPresentStatusRowKt(
    val unitId: String,
    val rtCode: String,
    val badgeLabel: String,
    val alreadyLoggedForDate: Boolean
)

data class RtMySixRollCallStatusKt(
    val meetingDateIso: String,
    val venue: String,
    val presentMySix: List<RtMySixPresentStatusRowKt>,
    val unloggedPresentUnitIds: List<String>,
    val alreadyLoggedUnitIds: List<String>
)

data class ParsedDistrictEventDraftKt(
    val title: String,
    val dateIso: String,
    val dateLabel: String,
    val venue: String,
    val isFrontier: Boolean,
    val volunteerLeads: String,
    val gearBins: String,
    val patrolCount: Int,
    val checklistLabels: List<String>
)

data class CommissionerAwardRequirementRowKt(
    val id: String,
    val label: String,
    val detail: String,
    val met: Boolean
)

data class CommissionerAwardAuditModelKt(
    val windowLabel: String,
    val unitsMeetingFivePlus: Int,
    val totalAssignedUnits: Int,
    val unitsWithActiveGoals: Int,
    val totalActiveWindowContacts: Int,
    val syncedContactsCount: Int,
    val syncRatePct: Int,
    val roundtablesAttended: Int,
    val excellenceRequirementsMet: Int,
    val excellenceRequirementsTotal: Int,
    val excellenceReady: Boolean,
    val arrowheadReady: Boolean,
    val rows: List<CommissionerAwardRequirementRowKt>
)

data class FundraiserBayReconciliationModelKt(
    val masterGlazedDoz: Int,
    val assignedGlazedDoz: Int,
    val deltaGlazedDoz: Int,
    val masterAssortedDoz: Int,
    val assignedAssortedDoz: Int,
    val deltaAssortedDoz: Int,
    val masterCoffeeBags: Int,
    val assignedCoffeeBags: Int,
    val deltaCoffeeBags: Int,
    val bayCount: Int,
    val sortedBayCount: Int,
    val loadedBayCount: Int,
    val hasAnyOrderData: Boolean,
    val isFullyBalanced: Boolean,
    val compactStatusBadge: String
)

data class GtssDepartureGateCheckKt(
    val id: String,
    val label: String,
    val detail: String,
    val passed: Boolean
)

data class GtssDepartureVerdictModelKt(
    val outingName: String,
    val isOvernight: Boolean,
    val readyToDepart: Boolean,
    val passedCount: Int,
    val totalChecks: Int,
    val openBlockersCount: Int,
    val statusHeadline: String,
    val checks: List<GtssDepartureGateCheckKt>
)

object FieldhouseWave3Logic {

    private const val DEFAULT_RT_LOCATION =
        "Christ Lutheran Church, 325 Covered Bridge Rd, Oley, PA 19547"

    val MY_SIX_RT_ROLLCALL_MAP = listOf(
        MySixRtRollCallItemKt("pack-307", "P-307F", "Pack 307F", "Pack 307"),
        MySixRtRollCallItemKt("pack-333", "P-333F", "Pack 333F", "Pack 333"),
        MySixRtRollCallItemKt("pack-358", "P-358B", "Pack 358B", "Pack 358"),
        MySixRtRollCallItemKt("troop-358", "T-358B", "Troop 358B", "Troop 358"),
        MySixRtRollCallItemKt("pack-585", "P-585F", "Pack 585F", "Pack 585"),
        MySixRtRollCallItemKt("troop-585", "T-585F", "Troop 585F", "Troop 585")
    )

    val MY_FOUR_PACK_BRIDGE_SPECS = listOf(
        MyFourPackBridgeSpecKt(
            unitId = "pack-307",
            badgeLabel = "Pack 307F",
            pairedTroopCode = "T-307F",
            suggestedTroopCodes = listOf("T-307F", "T-377F", "T-358B", "T-585F")
        ),
        MyFourPackBridgeSpecKt(
            unitId = "pack-333",
            badgeLabel = "Pack 333F",
            pairedTroopCode = null,
            suggestedTroopCodes = listOf("T-377F", "T-358B", "T-585F", "T-307F")
        ),
        MyFourPackBridgeSpecKt(
            unitId = "pack-358",
            badgeLabel = "Pack 358B",
            pairedTroopCode = "T-358B",
            suggestedTroopCodes = listOf("T-358B", "T-377F", "T-585F")
        ),
        MyFourPackBridgeSpecKt(
            unitId = "pack-585",
            badgeLabel = "Pack 585F",
            pairedTroopCode = "T-585F",
            suggestedTroopCodes = listOf("T-585F", "T-377F", "T-358B")
        )
    )

    val TROOP_377_COLLABORATORS_LIST = listOf(
        "Jenna Savitsky",
        "Caryn",
        "Lauren Brensinger",
        "Ryan Parsons",
        "Chad Geist"
    )

    fun resolvePackPlan(
        w3: Wave3OperationsStateKt,
        unitId: String
    ): Wave3AolPackBridgePlanKt {
        w3.aolBridgeByPack[unitId]?.let { return it }
        val paired = MY_FOUR_PACK_BRIDGE_SPECS.firstOrNull { it.unitId == unitId }?.pairedTroopCode
        return Wave3AolPackBridgePlanKt(
            unitId = unitId,
            targetTroopCodes = if (paired != null) listOf(paired) else emptyList()
        )
    }

    // =========================================================================
    // 1. WAVE 3 ITEM 1: ROUNDTABLE ROLL-CALL -> 1-TAP MY.SCOUTING CREDIT
    // =========================================================================

    fun normalizeIsoDateOrToday(raw: String?, fallbackToday: String = LocalDate.now().toString()): String {
        val trimmed = raw?.trim().orEmpty()
        return if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(trimmed)) trimmed else fallbackToday
    }

    fun evaluateRtMySixRollCallStatus(
        state: FieldhouseState,
        todayIso: String = LocalDate.now().toString()
    ): RtMySixRollCallStatusKt {
        val presentCodes = state.districtOpsV410.rtPresentUnitCodes.toSet()
        val meetingDateIso = normalizeIsoDateOrToday(state.roundtable.nextMeetingDate, todayIso)
        val venue = state.roundtable.location.trim().ifBlank { DEFAULT_RT_LOCATION }

        val alreadyLoggedIds = mutableListOf<String>()
        val presentRows = mutableListOf<RtMySixPresentStatusRowKt>()

        for (item in MY_SIX_RT_ROLLCALL_MAP) {
            val alreadyLogged = state.contacts.any { c ->
                c.unitId == item.unitId &&
                    c.contactDate == meetingDateIso &&
                    (c.contactFormat.equals("District Event", ignoreCase = true) ||
                        c.strengthsObserved.contains("roundtable", ignoreCase = true) ||
                        c.collaborativeGoals.contains("roundtable", ignoreCase = true))
            }
            if (alreadyLogged) alreadyLoggedIds.add(item.unitId)
            if (presentCodes.contains(item.rtCode)) {
                presentRows.add(
                    RtMySixPresentStatusRowKt(
                        unitId = item.unitId,
                        rtCode = item.rtCode,
                        badgeLabel = item.badgeLabel,
                        alreadyLoggedForDate = alreadyLogged
                    )
                )
            }
        }

        return RtMySixRollCallStatusKt(
            meetingDateIso = meetingDateIso,
            venue = venue,
            presentMySix = presentRows,
            unloggedPresentUnitIds = presentRows.filter { !it.alreadyLoggedForDate }.map { it.unitId },
            alreadyLoggedUnitIds = alreadyLoggedIds
        )
    }

    fun buildRtDistrictEventContactsFromRollCall(
        state: FieldhouseState,
        todayIso: String = LocalDate.now().toString()
    ): Pair<List<UnitContactEntry>, Int> {
        val status = evaluateRtMySixRollCallStatus(state, todayIso)
        val nowIso = Instant.now().toString()
        val breakout = state.roundtable.workshopBreakoutTopic.trim()
        val theme = state.roundtable.workshopMonthTheme.trim()

        val newEntries = mutableListOf<UnitContactEntry>()
        var skipped = 0

        status.presentMySix.forEachIndexed { idx, p ->
            if (p.alreadyLoggedForDate) {
                skipped += 1
                return@forEachIndexed
            }
            val unit = state.units.firstOrNull { it.id == p.unitId }
            val namedLeaders = unit?.leaders.orEmpty()
                .map { it.name.trim() }
                .filter { it.isNotEmpty() && !Regex("placeholder|tap edit|unassigned", RegexOption.IGNORE_CASE).containsMatchIn(it) }
            val leadersSpokenWith = namedLeaders.take(2).joinToString(", ")
                .ifBlank { "${p.badgeLabel} Roundtable Representative" }

            val topicTail = if (breakout.isNotEmpty()) {
                " Discussed \"$breakout\"${if (theme.isNotEmpty()) " ($theme)" else ""} takeaways."
            } else ""

            newEntries.add(
                UnitContactEntry(
                    id = "cnt-rt-${status.meetingDateIso}-${p.unitId}-${System.currentTimeMillis()}-$idx",
                    unitId = p.unitId,
                    unitName = unit?.name ?: p.badgeLabel,
                    contactDate = status.meetingDateIso,
                    contactFormat = "District Event",
                    leadersSpokenWith = leadersSpokenWith,
                    strengthsObserved = "Represented at Frontier District Roundtable (${status.venue}).$topicTail",
                    collaborativeGoals = "Share Frontier District calendar updates and upcoming unit program priorities with Key 3.",
                    followUpAction = "",
                    followUpDueDate = "",
                    syncedToMyScouting = false,
                    createdAt = nowIso,
                    updatedAt = nowIso,
                    followUpCompleted = false
                )
            )
        }

        return newEntries to skipped
    }

    // =========================================================================
    // 2. WAVE 3 ITEM 2: SPRING AOL CROSSOVER & PAIRED-UNIT BRIDGING
    // =========================================================================

    fun buildAolBridgingCoordinationNote(state: FieldhouseState): String {
        val w3 = state.wave3Operations
        val name = state.profileOverride.name.ifBlank { "Chad D. Geist" }
        val bsaId = state.profileOverride.bsaId.ifBlank { "14690091" }

        val rows = MY_FOUR_PACK_BRIDGE_SPECS.map { spec ->
            val plan = resolvePackPlan(w3, spec.unitId)
            val targets = plan.targetTroopCodes.takeIf { it.isNotEmpty() }?.joinToString(", ")
                ?: "Receiving Troop TBD"
            val visitTxt = if (plan.troopVisitDate.isNotBlank()) "Troop Visit ${plan.troopVisitDate}" else "Troop Visit TBD"
            val crossTxt = if (plan.crossoverCeremonyDate.isNotBlank()) "Crossover ${plan.crossoverCeremonyDate}" else "Crossover Date TBD"
            val regTxt = if (plan.jan1ActiveTransferVerified) {
                "Active Registration Transfer Ready ✓"
            } else {
                "Verify Active Paid Registration before Transfer (Jan 1 zero-grace rule)"
            }
            val extra = if (plan.notes.isNotBlank()) " — Note: ${plan.notes.trim()}" else ""
            "• ${spec.badgeLabel}: ${plan.expectedAolCount} AOL Scout(s) -> $targets | $visitTxt | $crossTxt | $regTxt$extra"
        }

        val totalAols = MY_FOUR_PACK_BRIDGE_SPECS.sumOf {
            maxOf(0, resolvePackPlan(w3, it.unitId).expectedAolCount)
        }

        return buildString {
            appendLine("FRONTIER DISTRICT AOL-TO-TROOP BRIDGING COORDINATION (AGGREGATE ONLY — ZERO YOUTH PII)")
            appendLine("From: $name (BSA ID: $bsaId) — Unit Commissioner")
            appendLine("Total Expected Bridging AOLs Across Assigned Packs: $totalAols")
            appendLine()
            rows.forEach { appendLine(it) }
            appendLine()
            append("2027 Reminder: With legacy 60-day registration grace periods ended Dec 31, 2026, please confirm active paid youth registration in my.scouting prior to online Troop transfer so every bridging Scout stays seamlessly covered.")
        }
    }

    // =========================================================================
    // 3. WAVE 3 ITEM 3: 1-PASTE HMC / FRONTIER EVENT & KLONDIKE STATION PARSER
    // =========================================================================

    private val MONTH_MAP = mapOf(
        "jan" to "01", "january" to "01",
        "feb" to "02", "february" to "02",
        "mar" to "03", "march" to "03",
        "apr" to "04", "april" to "04",
        "may" to "05",
        "jun" to "06", "june" to "06",
        "jul" to "07", "july" to "07",
        "aug" to "08", "august" to "08",
        "sep" to "09", "sept" to "09", "september" to "09",
        "oct" to "10", "october" to "10",
        "nov" to "11", "november" to "11",
        "dec" to "12", "december" to "12"
    )

    fun extractDateFromEventText(raw: String): Pair<String, String> {
        Regex("\\b(202[6-9])-(\\d{2})-(\\d{2})\\b").find(raw)?.let { m ->
            return m.value to m.value
        }
        Regex("\\b(0?[1-9]|1[0-2])/(0?[1-9]|[12]\\d|3[01])/(202[6-9])\\b").find(raw)?.let { m ->
            val mm = m.groupValues[1].padStart(2, '0')
            val dd = m.groupValues[2].padStart(2, '0')
            val yyyy = m.groupValues[3]
            val iso = "$yyyy-$mm-$dd"
            return iso to iso
        }
        Regex(
            "\\b(Jan(?:uary)?|Feb(?:ruary)?|Mar(?:ch)?|Apr(?:il)?|May|Jun(?:e)?|Jul(?:y)?|Aug(?:ust)?|Sep(?:t(?:ember)?)?|Oct(?:ober)?|Nov(?:ember)?|Dec(?:ember)?)\\.?\\s+(\\d{1,2})(?:\\s*[-–]\\s*\\d{1,2})?,?\\s*(202[6-9])?\\b",
            RegexOption.IGNORE_CASE
        ).find(raw)?.let { m ->
            val mKey = m.groupValues[1].lowercase().removeSuffix(".")
            val mm = MONTH_MAP[mKey] ?: "01"
            val dd = m.groupValues[2].padStart(2, '0')
            val yyyy = m.groupValues[3].ifBlank { "2027" }
            return "$yyyy-$mm-$dd" to m.value.trim()
        }
        return "" to "Date TBD"
    }

    fun parsePastedFrontierEventAnnouncement(rawText: String): ParsedDistrictEventDraftKt? {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return null

        var title = ""
        var venue = ""
        var volunteerLeads = ""
        var gearBins = ""
        var patrolCount = 0
        val checklistLabels = mutableListOf<String>()

        for (line in lines) {
            val titleMatch = Regex("^(?:event|title|subject|activity)\\s*:\\s*(.+)$", RegexOption.IGNORE_CASE).find(line)
            if (titleMatch != null) {
                if (title.isEmpty()) title = titleMatch.groupValues[1].trim()
                continue
            }
            val locMatch = Regex("^(?:location|venue|where|place|camp)\\s*:\\s*(.+)$", RegexOption.IGNORE_CASE).find(line)
            if (locMatch != null) {
                if (venue.isEmpty()) venue = locMatch.groupValues[1].trim()
                continue
            }
            val leadMatch = Regex("^(?:leads?|chair|staff|coordinator|contact)\\s*:\\s*(.+)$", RegexOption.IGNORE_CASE).find(line)
            if (leadMatch != null) {
                if (volunteerLeads.isEmpty()) volunteerLeads = leadMatch.groupValues[1].trim()
                continue
            }
            val gearMatch = Regex("^(?:gear|supplies|equipment|bins?)\\s*:\\s*(.+)$", RegexOption.IGNORE_CASE).find(line)
            if (gearMatch != null) {
                if (gearBins.isEmpty()) gearBins = gearMatch.groupValues[1].trim()
                continue
            }
            Regex("(\\d{1,3})\\s+patrols?\\b", RegexOption.IGNORE_CASE).find(line)?.let {
                if (patrolCount == 0) patrolCount = it.groupValues[1].toIntOrNull()?.coerceAtLeast(0) ?: 0
            }
            val bullet = Regex("^(?:[-*•✓☐]|\\d+[.)]|station\\s*#?\\d+\\s*[:\\-])\\s*(.+)$", RegexOption.IGNORE_CASE)
                .find(line)
            if (bullet != null) {
                val cleaned = bullet.groupValues[1].trim()
                if (cleaned.length >= 3) checklistLabels.add(cleaned)
                continue
            }
            if (title.isEmpty() && !Regex("^(?:date|when|time)\\s*:", RegexOption.IGNORE_CASE).containsMatchIn(line)) {
                title = line.replace(Regex("^\\[.*?]\\s*"), "").take(96)
            }
        }

        val lower = rawText.lowercase()
        if (venue.isEmpty()) {
            venue = when {
                lower.contains("hmsr") || lower.contains("hawk mountain scout reservation") ->
                    "Hawk Mountain Scout Reservation (HMSR)"
                lower.contains("christ lutheran") || lower.contains("oley") ->
                    DEFAULT_RT_LOCATION
                lower.contains("fleetwood") ->
                    "Fleetwood Park, Fleetwood, PA"
                else -> ""
            }
        }

        val isCouncilOnly = Regex("\\bcouncil[-\\s]*wide\\b", RegexOption.IGNORE_CASE).containsMatchIn(rawText) &&
            !Regex("\\bfrontier\\b", RegexOption.IGNORE_CASE).containsMatchIn(rawText)
        val (dateIso, dateLabel) = extractDateFromEventText(rawText)

        return ParsedDistrictEventDraftKt(
            title = title.ifBlank { "Frontier District Event" },
            dateIso = dateIso,
            dateLabel = dateLabel,
            venue = venue,
            isFrontier = !isCouncilOnly,
            volunteerLeads = volunteerLeads,
            gearBins = gearBins,
            patrolCount = patrolCount,
            checklistLabels = checklistLabels.take(20)
        )
    }

    fun buildDistrictActivityCardFromParsedDraft(draft: ParsedDistrictEventDraftKt): DistrictActivityCard {
        val now = System.currentTimeMillis()
        val checklist = draft.checklistLabels.mapIndexed { idx, lbl ->
            ChecklistItem(
                id = "act-chk-$now-$idx",
                label = lbl,
                completed = false
            )
        }
        return DistrictActivityCard(
            id = "act-w3-$now",
            title = draft.title.trim().ifBlank { "Frontier District Activity" },
            dateLabel = draft.dateLabel.ifBlank { draft.dateIso.ifBlank { "Date TBD" } },
            stage = "Planning",
            isFrontier = draft.isFrontier,
            volunteerLeads = draft.volunteerLeads.trim(),
            gearBins = draft.gearBins.trim(),
            facilityNotes = draft.venue.trim(),
            patrolCount = maxOf(0, draft.patrolCount),
            retrospectiveNotes = "",
            checklist = checklist
        )
    }

    // =========================================================================
    // 4. WAVE 3 ITEM 4: COMMISSIONER AWARD OF EXCELLENCE & ARROWHEAD HONOR AUDIT
    // =========================================================================

    fun evaluateCommissionerAwardAudit(
        state: FieldhouseState,
        todayIso: String = LocalDate.now().toString()
    ): CommissionerAwardAuditModelKt {
        val rec = state.commissionerRecognition
        val w3 = state.wave3Operations
        val win = FieldhouseV340Logic.getActiveYearWindow(state.contacts, rec.useScoutingYear)
        val refDate = normalizeIsoDateOrToday(todayIso)

        val totalUnits = state.units.size.takeIf { it > 0 } ?: 6
        var unitsMeetingFivePlus = 0
        var unitsWithActiveGoals = 0

        val activeContacts = state.contacts.filter {
            FieldhouseV340Logic.isContactInActiveWindow(it.contactDate, win)
        }

        for (u in state.units) {
            val unitActiveCount = activeContacts.count { it.unitId == u.id }
            if (unitActiveCount >= maxOf(1, u.annualTargetContacts)) {
                unitsMeetingFivePlus += 1
            }
            val hasRecentGoalLog = activeContacts.any {
                it.unitId == u.id && it.collaborativeGoals.trim().isNotEmpty()
            }
            val hasUspPlan = state.platformV400.unitServicePlanGoals.any {
                it.unitId == u.id && it.title.trim().isNotEmpty()
            }
            val hasCheckinCount = (rec.unitServicePlanCheckins[u.id] ?: 0) > 0
            if (hasRecentGoalLog || hasUspPlan || hasCheckinCount) {
                unitsWithActiveGoals += 1
            }
        }

        val syncedCount = activeContacts.count { it.syncedToMyScouting }
        val syncRatePct = if (activeContacts.isNotEmpty()) {
            ((syncedCount.toDouble() / activeContacts.size.toDouble()) * 100.0).roundToInt()
        } else 0

        val yptValid = rec.yptExpirationDate.trim().isNotEmpty() && rec.yptExpirationDate.trim() >= refDate
        val basicTrained = rec.basicTrainingCompletedDate.trim().isNotEmpty()
        val cedCurrent = rec.continuingEdDate.trim().isNotEmpty()
        val roundtablesAttended = maxOf(0, rec.roundtablesAttendedThisYear)

        val rows = listOf(
            CommissionerAwardRequirementRowKt(
                id = "ypt-basic",
                label = "Current SAFEguarding / YPT & Unit Commissioner Basic Training",
                detail = "SAFEguarding exp: ${rec.yptExpirationDate.ifBlank { "Not entered" }} · Basic trained: ${rec.basicTrainingCompletedDate.ifBlank { "Not entered" }}",
                met = yptValid && basicTrained
            ),
            CommissionerAwardRequirementRowKt(
                id = "ced",
                label = "Annual Commissioner Continuing Education (CED / College of Commissioner Science)",
                detail = if (rec.continuingEdDate.isNotBlank()) "Completed ${rec.continuingEdDate}" else "Enter CED / CCS date in Recognition settings",
                met = cedCurrent
            ),
            CommissionerAwardRequirementRowKt(
                id = "five-plus",
                label = "5+ Logged Contacts Across Assigned Units (${win.pillLabel})",
                detail = "$unitsMeetingFivePlus/$totalUnits units at 5+ contacts (${activeContacts.size} total window logs)",
                met = totalUnits > 0 && unitsMeetingFivePlus >= totalUnits
            ),
            CommissionerAwardRequirementRowKt(
                id = "usp-goals",
                label = "Collaborative Unit Service Plan / Unit Goals Captured per Unit",
                detail = "$unitsWithActiveGoals/$totalUnits units with active collaborative goals",
                met = totalUnits > 0 && unitsWithActiveGoals >= totalUnits
            ),
            CommissionerAwardRequirementRowKt(
                id = "myscouting-sync",
                label = "Contacts Logged & Synced into my.scouting Commissioner Tools",
                detail = if (activeContacts.isEmpty()) "No contacts logged in active window yet" else "$syncedCount/${activeContacts.size} synced ($syncRatePct%)",
                met = activeContacts.size >= totalUnits && syncRatePct >= 80
            ),
            CommissionerAwardRequirementRowKt(
                id = "roundtable-9",
                label = "Regular District Roundtable / Commissioner Staff Attendance (Target 9+/yr)",
                detail = "$roundtablesAttended/9 monthly sessions recorded",
                met = roundtablesAttended >= 9
            )
        )

        val metCount = rows.count { it.met }
        val excellenceReady = metCount == rows.size
        val arrowheadReady = yptValid && basicTrained && w3.awardArrowheadTenureMet &&
            unitsWithActiveGoals >= minOf(3, totalUnits)

        return CommissionerAwardAuditModelKt(
            windowLabel = win.pillLabel,
            unitsMeetingFivePlus = unitsMeetingFivePlus,
            totalAssignedUnits = totalUnits,
            unitsWithActiveGoals = unitsWithActiveGoals,
            totalActiveWindowContacts = activeContacts.size,
            syncedContactsCount = syncedCount,
            syncRatePct = syncRatePct,
            roundtablesAttended = roundtablesAttended,
            excellenceRequirementsMet = metCount,
            excellenceRequirementsTotal = rows.size,
            excellenceReady = excellenceReady,
            arrowheadReady = arrowheadReady,
            rows = rows
        )
    }

    fun formatCommissionerAwardAuditSummary(
        state: FieldhouseState,
        todayIso: String = LocalDate.now().toString()
    ): String {
        val audit = evaluateCommissionerAwardAudit(state, todayIso)
        val name = state.profileOverride.name.ifBlank { "Chad D. Geist" }
        val bsaId = state.profileOverride.bsaId.ifBlank { "14690091" }
        val w3 = state.wave3Operations

        return buildString {
            appendLine("COMMISSIONER AWARD OF EXCELLENCE & ARROWHEAD HONOR PROGRESS (${audit.windowLabel})")
            appendLine("Commissioner: $name (BSA ID: $bsaId) — Frontier District, Hawk Mountain Council")
            appendLine("District Commissioner: Andy Rimby | Frontier DE: Abby Wertman")
            appendLine()
            appendLine("Overall Award of Excellence Readiness: ${audit.excellenceRequirementsMet}/${audit.excellenceRequirementsTotal} Milestones Met (${if (audit.excellenceReady) "ELIGIBLE ✓" else "IN PROGRESS"})")
            appendLine("Arrowhead Honor Readiness: ${if (audit.arrowheadReady) "ELIGIBLE ✓" else "IN PROGRESS"} (1-Yr Tenure Met: ${if (w3.awardArrowheadTenureMet) "Yes" else "Pending"})")
            appendLine()
            audit.rows.forEach { r ->
                appendLine("${if (r.met) "✓" else "☐"} ${r.label}")
                appendLine("   ${r.detail}")
            }
            if (w3.awardCommissionerKeyProjectNote.isNotBlank()) {
                appendLine()
                append("Key Project / Service Note: ${w3.awardCommissionerKeyProjectNote.trim()}")
            }
        }.trim()
    }

    // =========================================================================
    // 5. WAVE 3 ITEM 5: TROOP 377F FEB 8 TRUCK-TO-BAY RECONCILIATION & DISPATCH
    // =========================================================================

    fun evaluateFundraiserBayReconciliation(state: FieldhouseState): FundraiserBayReconciliationModelKt {
        val calc = state.fundraiserCalculator
        val bays = state.fieldOpsV430.deliveryDayBays

        val masterGlazed = maxOf(0, calc.originalGlazedDozens)
        val masterAssorted = maxOf(0, calc.specialtyAssortedDozens)
        val masterCoffee = maxOf(0, calc.givingBeanBags)

        val assignedGlazed = bays.sumOf { maxOf(0, it.glazedDozensOrdered) }
        val assignedAssorted = bays.sumOf { maxOf(0, it.assortedDozensOrdered) }
        val assignedCoffee = bays.sumOf { maxOf(0, it.coffeeBagsOrdered) }

        val deltaGlazed = masterGlazed - assignedGlazed
        val deltaAssorted = masterAssorted - assignedAssorted
        val deltaCoffee = masterCoffee - assignedCoffee

        val hasAny = (masterGlazed + masterAssorted + masterCoffee > 0) || bays.isNotEmpty()
        val balanced = hasAny && deltaGlazed == 0 && deltaAssorted == 0 && deltaCoffee == 0
        val totalAbs = abs(deltaGlazed) + abs(deltaAssorted) + abs(deltaCoffee)

        val badge = when {
            !hasAny -> "Awaiting Feb 8 Counts"
            balanced -> "Truck = Bays Balanced ✓"
            else -> "Variance: $totalAbs item(s)"
        }

        return FundraiserBayReconciliationModelKt(
            masterGlazedDoz = masterGlazed,
            assignedGlazedDoz = assignedGlazed,
            deltaGlazedDoz = deltaGlazed,
            masterAssortedDoz = masterAssorted,
            assignedAssortedDoz = assignedAssorted,
            deltaAssortedDoz = deltaAssorted,
            masterCoffeeBags = masterCoffee,
            assignedCoffeeBags = assignedCoffee,
            deltaCoffeeBags = deltaCoffee,
            bayCount = bays.size,
            sortedBayCount = bays.count { it.sortedReady },
            loadedBayCount = bays.count { it.pickedUpComplete },
            hasAnyOrderData = hasAny,
            isFullyBalanced = balanced,
            compactStatusBadge = badge
        )
    }

    fun buildTroop377CollaboratorDispatchText(
        state: FieldhouseState,
        collaborator: String // "All" or collaborator name
    ): String {
        val recon = evaluateFundraiserBayReconciliation(state)
        val firstToken = collaborator.substringBefore(" ").lowercase()

        val activeCampaigns = state.troopCampaigns.filter { c ->
            c.status.equals("Active", ignoreCase = true) &&
                (collaborator == "All" || c.collaborators.any { it.equals(collaborator, ignoreCase = true) })
        }

        val matchingBays = state.fieldOpsV430.deliveryDayBays.filter { b ->
            collaborator == "All" || b.leadAdult.lowercase().contains(firstToken)
        }

        return buildString {
            appendLine("TROOP 377F SPECIAL EVENTS & FEB 8 DISPATCH — ${if (collaborator == "All") "ALL LEADS" else collaborator.uppercase()}")
            appendLine("Truck-to-Bay Reconciliation: ${recon.compactStatusBadge} (Glazed ${recon.assignedGlazedDoz}/${recon.masterGlazedDoz} doz · Assorted ${recon.assignedAssortedDoz}/${recon.masterAssortedDoz} doz · Coffee ${recon.assignedCoffeeBags}/${recon.masterCoffeeBags} bags)")

            if (activeCampaigns.isNotEmpty()) {
                appendLine()
                appendLine("ACTIVE CAMPAIGN CHECKLISTS:")
                activeCampaigns.forEach { camp ->
                    appendLine("• ${camp.title} (${camp.keyDateLabel.ifBlank { "Active" }})")
                    val openTasks = camp.checklist.filter { t ->
                        !t.completed && (collaborator == "All" || t.assignee.isBlank() || t.assignee.lowercase().contains(firstToken))
                    }
                    if (openTasks.isEmpty()) {
                        appendLine("  ✓ All checklist items marked complete")
                    } else {
                        openTasks.take(8).forEach { t ->
                            appendLine("  ☐ ${t.label}${if (t.dueDate.isNotBlank()) " (Due ${t.dueDate})" else ""}")
                        }
                    }
                }
            }

            if (matchingBays.isNotEmpty()) {
                appendLine()
                appendLine("ASSIGNED FEB 8 PICKUP BAYS (ADULT / PATROL LABELS ONLY — ZERO YOUTH PII):")
                matchingBays.forEach { b ->
                    val st = when {
                        b.pickedUpComplete -> "LOADED ✓"
                        b.sortedReady -> "SORTED"
                        else -> "STAGING"
                    }
                    appendLine("• ${b.bayLabel} (Lead: ${b.leadAdult.ifBlank { "TBD" }}) [$st] — ${b.glazedDozensOrdered} Glazed / ${b.assortedDozensOrdered} Assorted / ${b.coffeeBagsOrdered} Coffee")
                }
            }

            if (activeCampaigns.isEmpty() && matchingBays.isEmpty()) {
                appendLine()
                append("No open tasks or pickup bays currently assigned.")
            }
        }.trim()
    }

    // =========================================================================
    // 6. WAVE 3 ITEM 6: TROOP 377F EARLY-2027 GTSS PRE-DEPARTURE VERDICT GATE
    // =========================================================================

    fun evaluateTroop377GtssDepartureVerdict(state: FieldhouseState): GtssDepartureVerdictModelKt {
        val calc = state.outingCalculator
        val hmsr = state.hmsrCamp
        val w3 = state.wave3Operations
        val report = FieldhouseDomainLogic.evaluateOutingCompliance(calc)

        val carpoolPassed = report.totalPassengers > 0 && report.outboundCompliant && report.returnCompliant
        val youthTarget = maxOf(calc.youthCount, hmsr.youthAttendingCount)
        val partsABOk = youthTarget == 0 || hmsr.youthPartsABCount >= youthTarget
        val partCOk = !w3.gtssRequirePartC72Hr || (youthTarget == 0 || hmsr.youthPartCPhysicalCount >= youthTarget)

        val checks = listOf(
            GtssDepartureGateCheckKt(
                id = "two-deep-21",
                label = "Two-Deep Registered Unit Leadership (21+ w/ Current SAFEguarding)",
                detail = "${calc.registered21PlusLeaders} registered 21+ leader(s) assigned (MBC-only excluded per Early-2027 GTSS)",
                passed = report.hasTwoDeep21Plus
            ),
            GtssDepartureGateCheckKt(
                id = "female-overnight",
                label = "Early-2027 Female Adult 21+ Overnight Rule",
                detail = when {
                    !calc.femaleYouthAttending -> "No female youth registered on this roster"
                    !calc.isOvernight -> "Daytime-only activity — female 21+ leader not required under Early-2027 GTSS update"
                    else -> "${calc.registeredFemale21PlusLeaders} registered female 21+ leader(s) on overnight roster"
                },
                passed = report.femaleLeaderSatisfied
            ),
            GtssDepartureGateCheckKt(
                id = "carpool-both-legs",
                label = "Outbound & Return Seatbelts + Zero 1-on-1 Vehicle Conflicts",
                detail = "Outbound ${report.outboundSeatbelts}/${report.totalPassengers} belts · Return ${report.returnSeatbelts}/${report.totalPassengers} belts",
                passed = carpoolPassed
            ),
            GtssDepartureGateCheckKt(
                id = "tenting-2yr",
                label = "Separate Adult/Youth Tenting & <=2-Year Youth Age-Gap Tenting",
                detail = if (calc.isOvernight) {
                    if (w3.gtssTentingSeparateAnd2YrVerified) {
                        "Verified: Adults tent separately (incl. parents) & youth paired same-gender within 2-yr span"
                    } else {
                        "Tap to confirm separate adult tenting & <=2-yr youth tenting plan"
                    }
                } else "Daytime-only trip (no overnight tenting)",
                passed = !calc.isOvernight || w3.gtssTentingSeparateAnd2YrVerified
            ),
            GtssDepartureGateCheckKt(
                id = "escooter-buddy",
                label = "2027 E-Bike / E-Scooter Prohibition & Buddy / Truddy Safety Brief",
                detail = if (w3.gtssEscooterAndBuddyBriefed) {
                    "Verified: No e-bikes/e-scooters & same-gender buddy (or mixed-gender truddy of 3) briefed"
                } else {
                    "Tap to confirm 2027 prohibited e-scooter/e-bike & buddy/truddy briefing"
                },
                passed = w3.gtssEscooterAndBuddyBriefed
            ),
            GtssDepartureGateCheckKt(
                id = "ahmr-medical",
                label = if (w3.gtssRequirePartC72Hr) {
                    "AHMR Medical Forms Parts A, B & Part C (>72-Hr Camp Physical)"
                } else {
                    "AHMR Medical Forms Parts A & B Verified (Counts Only — Zero PII)"
                },
                detail = if (youthTarget == 0) {
                    "Enter youth count in Outing / HMSR tracker to verify medical form coverage"
                } else {
                    "Parts A&B: ${hmsr.youthPartsABCount}/$youthTarget Scouts" +
                        if (w3.gtssRequirePartC72Hr) " · Part C: ${hmsr.youthPartCPhysicalCount}/$youthTarget" else ""
                },
                passed = youthTarget > 0 && partsABOk && partCOk
            )
        )

        val passedCount = checks.count { it.passed }
        val openBlockers = checks.size - passedCount
        val ready = openBlockers == 0

        return GtssDepartureVerdictModelKt(
            outingName = calc.outingName.trim().ifBlank { "Troop 377F Outing" },
            isOvernight = calc.isOvernight,
            readyToDepart = ready,
            passedCount = passedCount,
            totalChecks = checks.size,
            openBlockersCount = openBlockers,
            statusHeadline = if (ready) "GO FOR DEPARTURE ✓" else "HOLD — $openBlockers Gate Check(s) Open",
            checks = checks
        )
    }

    fun buildTroop377DepartureBriefText(state: FieldhouseState): String {
        val verdict = evaluateTroop377GtssDepartureVerdict(state)
        val med = state.fieldSafety.nearestMedicalFacility.trim()

        return buildString {
            appendLine("TROOP 377F EARLY-2027 GTSS PRE-DEPARTURE BRIEF — ${verdict.outingName.uppercase()}")
            appendLine("Mode: ${if (verdict.isOvernight) "Overnight Expedition" else "Daytime Activity"} | Status: ${verdict.statusHeadline} (${verdict.passedCount}/${verdict.totalChecks})")
            appendLine()
            verdict.checks.forEach { c ->
                appendLine("${if (c.passed) "✓" else "☐"} ${c.label}")
                appendLine("   ${c.detail}")
            }
            if (med.isNotEmpty()) {
                appendLine()
                append("Emergency / Nearest Medical: $med")
            }
        }.trim()
    }
}
