package com.chadgeist.frontierfieldhouse.util

import com.chadgeist.frontierfieldhouse.model.FieldhouseDomainLogic
import com.chadgeist.frontierfieldhouse.model.FieldhouseState
import com.chadgeist.frontierfieldhouse.model.FrontierUnit
import com.chadgeist.frontierfieldhouse.model.OfficialUnitMetricsKt
import com.chadgeist.frontierfieldhouse.model.UnitContactEntry
import com.chadgeist.frontierfieldhouse.model.UnitLeader
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class MultiUnitBatchRowMatchKt(
    val unitId: String,
    val unitName: String,
    val badgeLabel: String,
    val parsedMetrics: OfficialUnitMetricsKt,
    val mergedMetrics: OfficialUnitMetricsKt,
    val matchedCount: Int,
    val rawChunk: String
)

data class OpenFollowUpInboxItemKt(
    val contactId: String,
    val unitId: String,
    val unitName: String,
    val badgeLabel: String,
    val contactDate: String,
    val leadersSpokenWith: String,
    val followUpAction: String,
    val followUpDueDate: String,
    val daysUntilDue: Long?,
    val urgency: String // "overdue" | "due-soon" | "upcoming" | "undated"
)

data class ParkingLotPrepModelKt(
    val unit: FrontierUnit,
    val badgeLabel: String,
    val daysSinceLastVisit: Long?,
    val annualContactsCount: Int,
    val lastContact: UnitContactEntry?,
    val openFollowUps: List<OpenFollowUpInboxItemKt>,
    val metrics: OfficialUnitMetricsKt,
    val enteredMetricsCount: Int,
    val deltas: Map<String, UnitMetricDeltaKt>,
    val namedLeaders: List<UnitLeader>
)

data class YptAndCharterRadarAlertKt(
    val id: String,
    val unitId: String,
    val unitName: String,
    val badgeLabel: String,
    val kind: String, // "ypt" | "charter"
    val leaderId: String?,
    val subjectLabel: String,
    val expiresOn: String,
    val daysRemaining: Long?,
    val severity: String // "expired" | "critical-30" | "upcoming-60" | "watch-90" | "healthy"
)

object FieldhouseWave2Logic {

    val UNIT_MODEL_BADGE_MAP: Map<String, String> = mapOf(
        "pack-307" to "Pack 307F",
        "pack-333" to "Pack 333F",
        "pack-358" to "Pack 358B",
        "troop-358" to "Troop 358B",
        "pack-585" to "Pack 585F",
        "troop-585" to "Troop 585F"
    )

    private val ORDERED_METRIC_KEYS = listOf(
        "training",
        "size",
        "growth",
        "advancementsLeadership",
        "outdoorSuperActivity",
        "retention"
    )

    // =========================================================================
    // 1. WAVE 2 ITEM 1: MULTI-UNIT MY.SCOUTING PORTFOLIO BATCH TABLE PARSER
    // =========================================================================

    fun detectPortfolioUnitIdFromLine(rawLine: String): String? {
        val s = rawLine.trim()
        if (s.isEmpty()) return null
        return when {
            Regex("\\b(?:troop|t)[-\\s]*0*358[b]?\\b", RegexOption.IGNORE_CASE).containsMatchIn(s) -> "troop-358"
            Regex("\\b(?:pack|cub\\s*pack|p)[-\\s]*0*358[b]?\\b", RegexOption.IGNORE_CASE).containsMatchIn(s) -> "pack-358"
            Regex("\\b(?:troop|t)[-\\s]*0*585[f]?\\b", RegexOption.IGNORE_CASE).containsMatchIn(s) -> "troop-585"
            Regex("\\b(?:pack|cub\\s*pack|p)[-\\s]*0*585[f]?\\b", RegexOption.IGNORE_CASE).containsMatchIn(s) -> "pack-585"
            Regex("\\b(?:pack|cub\\s*pack|p)[-\\s]*0*307[f]?\\b|^0*307f\\b", RegexOption.IGNORE_CASE).containsMatchIn(s) -> "pack-307"
            Regex("\\b(?:pack|cub\\s*pack|p)[-\\s]*0*333[f]?\\b|^0*333f\\b", RegexOption.IGNORE_CASE).containsMatchIn(s) -> "pack-333"
            else -> null
        }
    }

    private fun stripLeadingUnitIdentifier(rawLine: String): String {
        return rawLine
            .replace(
                Regex(
                    "^\\s*(?:cub\\s*pack|pack|troop|p|t)[-\\s]*0*(?:307|333|358|585)[bf]?(?:\\s*[-|:,\\t]\\s*|\\s+)",
                    RegexOption.IGNORE_CASE
                ),
                ""
            )
            .trim()
    }

    private fun matchHeaderColumnKey(rawHeader: String): String? {
        val cleaned = rawHeader
            .replace("ⓘ", "")
            .replace("ℹ", "")
            .replace(Regex("\\(\\s*i\\s*\\)", RegexOption.IGNORE_CASE), "")
            .replace(Regex("[:\\-–—]+$"), "")
            .trim()
        if (cleaned.isEmpty()) return null
        return when {
            Regex("^(advancements?\\s*/?\\s*leadership|adv\\s*/\\s*ldr|advancement)$", RegexOption.IGNORE_CASE).matches(cleaned) ->
                "advancementsLeadership"
            Regex("^(outdoor\\s*/?\\s*super\\s*activity|out\\s*/\\s*sup|outdoor|super\\s*activity)$", RegexOption.IGNORE_CASE).matches(cleaned) ->
                "outdoorSuperActivity"
            Regex("^(training|trn|trained\\s*%?)$", RegexOption.IGNORE_CASE).matches(cleaned) -> "training"
            Regex("^(size|youth\\s*size|headcount|members)$", RegexOption.IGNORE_CASE).matches(cleaned) -> "size"
            Regex("^(growth|grw|net\\s*growth)$", RegexOption.IGNORE_CASE).matches(cleaned) -> "growth"
            Regex("^(retention|ret|on-?time\\s*retention)$", RegexOption.IGNORE_CASE).matches(cleaned) -> "retention"
            else -> null
        }
    }

    private fun splitTableCells(line: String): List<String> = when {
        line.contains('\t') -> line.split('\t').map { it.trim() }
        line.contains('|') -> {
            val parts = line.split('|').map { it.trim() }
            parts.filterIndexed { i, s -> !((i == 0 || i == parts.lastIndex) && s.isEmpty()) }
        }
        Regex("\\s{2,}").containsMatchIn(line) -> line.split(Regex("\\s{2,}")).map { it.trim() }
        line.contains(',') -> line.split(',').map { it.trim() }
        else -> line.split(Regex("\\s+")).map { it.trim() }
    }

    private fun cleanBatchCellVal(raw: String): String {
        val v = raw.replace("ⓘ", "").replace("ℹ", "").trim()
        if (v.isEmpty() || v == "—" || v == "-" || v.equals("n/a", true) || v.equals("na", true) || v.equals("none", true)) {
            return ""
        }
        return v.take(32)
    }

    private fun setField(m: OfficialUnitMetricsKt, key: String, value: String): OfficialUnitMetricsKt = when (key) {
        "training" -> m.copy(training = value)
        "size" -> m.copy(size = value)
        "growth" -> m.copy(growth = value)
        "advancementsLeadership" -> m.copy(advancementsLeadership = value)
        "outdoorSuperActivity" -> m.copy(outdoorSuperActivity = value)
        "retention" -> m.copy(retention = value)
        else -> m
    }

    fun parseMultiUnitMyScoutingBatch(
        rawText: String,
        units: List<FrontierUnit>
    ): List<MultiUnitBatchRowMatchKt> {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return emptyList()

        val lines = trimmed
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .split("\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        var headerMap: List<String?>? = null
        for (line in lines.take(3)) {
            val mapped = splitTableCells(line).map(::matchHeaderColumnKey)
            if (mapped.count { it != null } >= 3) {
                headerMap = mapped
                break
            }
        }

        val chunksByUnit = LinkedHashMap<String, MutableList<String>>()
        var currentUnitId: String? = null
        for (line in lines) {
            val detected = detectPortfolioUnitIdFromLine(line)
            if (detected != null) {
                currentUnitId = detected
                chunksByUnit.getOrPut(detected) { mutableListOf() }.add(line)
            } else if (currentUnitId != null) {
                val maybeHeaders = splitTableCells(line).map(::matchHeaderColumnKey)
                if (maybeHeaders.count { it != null } >= 3) continue
                chunksByUnit.getOrPut(currentUnitId) { mutableListOf() }.add(line)
            }
        }

        val results = mutableListOf<MultiUnitBatchRowMatchKt>()
        for (unit in units) {
            val unitLines = chunksByUnit[unit.id] ?: continue
            if (unitLines.isEmpty()) continue

            var parsed = OfficialUnitMetricsKt()
            if (unitLines.size == 1) {
                val single = unitLines[0]
                val stripped = stripLeadingUnitIdentifier(single)
                if (headerMap != null) {
                    val rawCells = splitTableCells(single)
                    val strippedCells = splitTableCells(stripped)
                    val nonNullKeys = headerMap.filterNotNull()
                    if (strippedCells.size == nonNullKeys.size) {
                        nonNullKeys.forEachIndexed { idx, key ->
                            parsed = setField(parsed, key, cleanBatchCellVal(strippedCells[idx]))
                        }
                    } else {
                        val offset = if (rawCells.size == headerMap.size + 1 && detectPortfolioUnitIdFromLine(rawCells[0]) != null) 1 else 0
                        headerMap.forEachIndexed { idx, key ->
                            if (key != null && idx + offset < rawCells.size) {
                                parsed = setField(parsed, key, cleanBatchCellVal(rawCells[idx + offset]))
                            }
                        }
                    }
                }
                if (parsed.enteredCount == 0) {
                    val (fb, cnt) = FieldhouseWave1Logic.parsePastedMyScoutingMetrics(stripped.ifBlank { single })
                    if (cnt > 0) {
                        parsed = fb
                    } else {
                        val bare = splitTableCells(stripped).filter { it.isNotEmpty() }
                        if (bare.size >= 6) {
                            ORDERED_METRIC_KEYS.forEachIndexed { idx, key ->
                                parsed = setField(parsed, key, cleanBatchCellVal(bare[idx]))
                            }
                        }
                    }
                }
            } else {
                val firstStripped = stripLeadingUnitIdentifier(unitLines[0])
                val joined = (listOf(firstStripped) + unitLines.drop(1)).filter { it.isNotBlank() }.joinToString("\n")
                val (blockParsed, blockCnt) = FieldhouseWave1Logic.parsePastedMyScoutingMetrics(joined)
                if (blockCnt > 0) {
                    parsed = blockParsed
                } else {
                    val valLines = (listOf(firstStripped) + unitLines.drop(1))
                        .map { it.trim() }
                        .filter { it.isNotEmpty() && matchHeaderColumnKey(it) == null }
                    if (valLines.size == 6) {
                        ORDERED_METRIC_KEYS.forEachIndexed { idx, key ->
                            parsed = setField(parsed, key, cleanBatchCellVal(valLines[idx]))
                        }
                    }
                }
            }

            val matchedCount = parsed.enteredCount
            if (matchedCount == 0) continue

            val cur = unit.unitMetrics
            val merged = OfficialUnitMetricsKt(
                training = parsed.training.ifBlank { cur.training },
                size = parsed.size.ifBlank { cur.size },
                growth = parsed.growth.ifBlank { cur.growth },
                advancementsLeadership = parsed.advancementsLeadership.ifBlank { cur.advancementsLeadership },
                outdoorSuperActivity = parsed.outdoorSuperActivity.ifBlank { cur.outdoorSuperActivity },
                retention = parsed.retention.ifBlank { cur.retention }
            )
            results.add(
                MultiUnitBatchRowMatchKt(
                    unitId = unit.id,
                    unitName = unit.name,
                    badgeLabel = UNIT_MODEL_BADGE_MAP[unit.id] ?: unit.name,
                    parsedMetrics = parsed,
                    mergedMetrics = merged,
                    matchedCount = matchedCount,
                    rawChunk = unitLines.joinToString(" | ")
                )
            )
        }
        return results
    }

    fun applyMultiUnitMetricsBatch(
        units: List<FrontierUnit>,
        matches: List<MultiUnitBatchRowMatchKt>,
        stampSnapshots: Boolean = true,
        recordedDate: String = LocalDate.now().toString(),
        snapshotNote: String = "Batch my.scouting Sync"
    ): List<FrontierUnit> {
        if (matches.isEmpty()) return units
        val byId = matches.associateBy { it.unitId }
        val nowIso = Instant.now().toString()

        return units.map { u ->
            val m = byId[u.id] ?: return@map u
            val rawSize = m.mergedMetrics.size.trim()
            val parsedSize = rawSize.toIntOrNull()
            var nextUnit = u.copy(
                unitMetrics = m.mergedMetrics,
                youthMemberCount = when {
                    rawSize.isEmpty() -> 0
                    parsedSize != null && parsedSize >= 0 -> parsedSize
                    else -> u.youthMemberCount
                },
                updatedAt = nowIso
            )
            if (stampSnapshots && m.mergedMetrics.enteredCount > 0) {
                nextUnit = nextUnit.copy(
                    unitMetricsHistory = FieldhouseWave1Logic.stampUnitMetricsSnapshot(
                        unit = nextUnit,
                        recordedDate = recordedDate,
                        note = snapshotNote
                    )
                )
            }
            nextUnit
        }
    }

    // =========================================================================
    // 2. WAVE 2 ITEM 2: EDIT & DELETE EXISTING CONTACTS (WITH TOMBSTONES)
    // =========================================================================

    fun updateExistingContactInState(
        state: FieldhouseState,
        updatedEntry: UnitContactEntry
    ): FieldhouseState {
        val nowIso = Instant.now().toString()
        val stamped = updatedEntry.copy(updatedAt = nowIso)
        return state.copy(
            contacts = state.contacts.map { if (it.id == stamped.id) stamped else it },
            updatedAt = nowIso
        )
    }

    fun deleteContactWithTombstoneInState(
        state: FieldhouseState,
        contactId: String
    ): FieldhouseState {
        val nowIso = Instant.now().toString()
        val nextDeleted = (state.wave1Onboarding.deletedContactIds + contactId)
            .distinct()
            .takeLast(500)
        return state.copy(
            contacts = state.contacts.filterNot { it.id == contactId },
            wave1Onboarding = state.wave1Onboarding.copy(deletedContactIds = nextDeleted),
            updatedAt = nowIso
        )
    }

    // =========================================================================
    // 3. WAVE 2 ITEM 4: UNIFIED CROSS-PORTFOLIO FOLLOW-UP ACTION INBOX
    // =========================================================================

    private fun parseIsoDateOrNull(raw: String): LocalDate? = runCatching {
        if (raw.trim().length >= 10) LocalDate.parse(raw.trim().take(10)) else null
    }.getOrNull()

    fun getOpenFollowUpInboxItems(
        contacts: List<UnitContactEntry>,
        today: LocalDate = LocalDate.now()
    ): List<OpenFollowUpInboxItemKt> {
        val rank = mapOf("overdue" to 0, "due-soon" to 1, "upcoming" to 2, "undated" to 3)
        return contacts
            .filter { !it.followUpCompleted && it.followUpAction.trim().isNotEmpty() }
            .map { c ->
                val dueStr = c.followUpDueDate.trim()
                val dueDate = parseIsoDateOrNull(dueStr)
                val daysUntil = dueDate?.let { ChronoUnit.DAYS.between(today, it) }
                val urgency = when {
                    daysUntil == null -> "undated"
                    daysUntil < 0L -> "overdue"
                    daysUntil <= 7L -> "due-soon"
                    else -> "upcoming"
                }
                OpenFollowUpInboxItemKt(
                    contactId = c.id,
                    unitId = c.unitId,
                    unitName = c.unitName,
                    badgeLabel = UNIT_MODEL_BADGE_MAP[c.unitId] ?: c.unitName,
                    contactDate = c.contactDate,
                    leadersSpokenWith = c.leadersSpokenWith,
                    followUpAction = c.followUpAction.trim(),
                    followUpDueDate = dueStr,
                    daysUntilDue = daysUntil,
                    urgency = urgency
                )
            }
            .sortedWith(
                compareBy<OpenFollowUpInboxItemKt> { rank[it.urgency] ?: 4 }
                    .thenBy { it.daysUntilDue ?: Long.MAX_VALUE }
                    .thenByDescending { it.contactDate }
            )
    }

    // =========================================================================
    // 4. WAVE 2 ITEM 3: PRE-VISIT "PARKING-LOT PREP CARD" (30-SECOND BRIEF)
    // =========================================================================

    fun buildParkingLotPrepModel(
        unit: FrontierUnit,
        allContacts: List<UnitContactEntry>,
        annualContactsCount: Int,
        today: LocalDate = LocalDate.now()
    ): ParkingLotPrepModelKt {
        val unitLogs = allContacts
            .filter { it.unitId == unit.id }
            .sortedByDescending { it.contactDate }
        val lastContact = unitLogs.firstOrNull()
        val daysSince = FieldhouseDomainLogic.daysSinceContact(lastContact?.contactDate, today)
        val openFollowUps = getOpenFollowUpInboxItems(unitLogs, today)
        val deltas = FieldhouseWave1Logic.computeUnitMetricDeltas(unit)
        val namedLeaders = unit.leaders.filter {
            it.name.trim().isNotEmpty() &&
                !Regex("placeholder|tap edit|unassigned", RegexOption.IGNORE_CASE).containsMatchIn(it.name)
        }
        return ParkingLotPrepModelKt(
            unit = unit,
            badgeLabel = UNIT_MODEL_BADGE_MAP[unit.id] ?: unit.name,
            daysSinceLastVisit = daysSince,
            annualContactsCount = annualContactsCount,
            lastContact = lastContact,
            openFollowUps = openFollowUps,
            metrics = unit.unitMetrics,
            enteredMetricsCount = unit.unitMetrics.enteredCount,
            deltas = deltas,
            namedLeaders = namedLeaders
        )
    }

    fun formatParkingLotPrepShareText(prep: ParkingLotPrepModelKt): String {
        val u = prep.unit
        val m = prep.metrics
        val metricParts = listOf(
            "Training" to ("training" to m.training),
            "Size" to ("size" to m.size),
            "Growth" to ("growth" to m.growth),
            "Adv/Ldr" to ("advancementsLeadership" to m.advancementsLeadership),
            "Outdoor" to ("outdoorSuperActivity" to m.outdoorSuperActivity),
            "Retention" to ("retention" to m.retention)
        ).joinToString(" | ") { (lbl, pair) ->
            val d = prep.deltas[pair.first]
            "$lbl: ${m.cellOrDash(pair.second)}${if (d != null) " (${d.deltaLabel})" else ""}"
        }

        return buildString {
            appendLine("PARKING-LOT VISIT PREP — ${prep.badgeLabel.uppercase()}")
            appendLine("Charter Partner: ${u.charteredOrg.ifBlank { "Not entered" }} | Meeting: ${u.meetingNight.ifBlank { "Not entered" }} @ ${u.meetingLocation.ifBlank { "Venue TBD" }}")
            appendLine("Visit Currency: ${prep.daysSinceLastVisit?.let { "${it}d since last contact" } ?: "First logged visit"} | Annual Goal: ${prep.annualContactsCount}/${u.annualTargetContacts}+")
            appendLine("my.scouting Metrics (${prep.enteredMetricsCount}/6): $metricParts")
            if (prep.namedLeaders.isNotEmpty()) {
                appendLine("Adult Key-3 / Leaders: ${prep.namedLeaders.joinToString(" · ") { "${it.role}: ${it.name}" }}")
            }
            if (prep.openFollowUps.isNotEmpty()) {
                appendLine("Open Follow-Ups (${prep.openFollowUps.size}):")
                prep.openFollowUps.forEach { f ->
                    appendLine("• ${f.followUpAction}${if (f.followUpDueDate.isNotBlank()) " (Due ${f.followUpDueDate})" else ""}")
                }
            }
            if (prep.lastContact != null) {
                append("Last Visit (${prep.lastContact.contactDate} · ${prep.lastContact.contactFormat}): ${prep.lastContact.collaborativeGoals}")
            }
        }.trim()
    }

    // =========================================================================
    // 5. WAVE 2 ITEM 5: ADULT YPT / SAFEGUARDING & CHARTER EXPIRATION RADAR
    // =========================================================================

    fun classifyExpirationDays(daysRemaining: Long): String = when {
        daysRemaining < 0L -> "expired"
        daysRemaining <= 30L -> "critical-30"
        daysRemaining <= 60L -> "upcoming-60"
        daysRemaining <= 90L -> "watch-90"
        else -> "healthy"
    }

    fun scanAdultYptAndCharterRadar(
        units: List<FrontierUnit>,
        today: LocalDate = LocalDate.now()
    ): List<YptAndCharterRadarAlertKt> {
        val rank = mapOf(
            "expired" to 0,
            "critical-30" to 1,
            "upcoming-60" to 2,
            "watch-90" to 3,
            "healthy" to 4
        )
        val alerts = mutableListOf<YptAndCharterRadarAlertKt>()
        for (u in units) {
            val badge = UNIT_MODEL_BADGE_MAP[u.id] ?: u.name
            val charterDate = parseIsoDateOrNull(u.charterExpiresOn)
            if (charterDate != null) {
                val days = ChronoUnit.DAYS.between(today, charterDate)
                alerts.add(
                    YptAndCharterRadarAlertKt(
                        id = "charter-${u.id}",
                        unitId = u.id,
                        unitName = u.name,
                        badgeLabel = badge,
                        kind = "charter",
                        leaderId = null,
                        subjectLabel = "$badge Unit Charter Renewal",
                        expiresOn = u.charterExpiresOn.trim(),
                        daysRemaining = days,
                        severity = classifyExpirationDays(days)
                    )
                )
            }
            for (ldr in u.leaders) {
                val name = ldr.name.trim()
                if (name.isEmpty() || Regex("placeholder|tap edit|unassigned", RegexOption.IGNORE_CASE).containsMatchIn(name)) {
                    continue
                }
                val yptDate = parseIsoDateOrNull(ldr.yptExpiresOn)
                if (yptDate != null) {
                    val days = ChronoUnit.DAYS.between(today, yptDate)
                    alerts.add(
                        YptAndCharterRadarAlertKt(
                            id = "ypt-${u.id}-${ldr.id}",
                            unitId = u.id,
                            unitName = u.name,
                            badgeLabel = badge,
                            kind = "ypt",
                            leaderId = ldr.id,
                            subjectLabel = "${ldr.role.ifBlank { "Leader" }} $name — SAFEguarding / YPT",
                            expiresOn = ldr.yptExpiresOn.trim(),
                            daysRemaining = days,
                            severity = classifyExpirationDays(days)
                        )
                    )
                } else if (!ldr.yptCurrent) {
                    alerts.add(
                        YptAndCharterRadarAlertKt(
                            id = "ypt-flag-${u.id}-${ldr.id}",
                            unitId = u.id,
                            unitName = u.name,
                            badgeLabel = badge,
                            kind = "ypt",
                            leaderId = ldr.id,
                            subjectLabel = "${ldr.role.ifBlank { "Leader" }} $name — SAFEguarding / YPT Flagged Due",
                            expiresOn = "",
                            daysRemaining = -1L,
                            severity = "expired"
                        )
                    )
                }
            }
        }
        return alerts.sortedWith(
            compareBy<YptAndCharterRadarAlertKt> { rank[it.severity] ?: 5 }
                .thenBy { it.daysRemaining ?: Long.MAX_VALUE }
        )
    }

    fun buildCourteousKey3RenewalNudge(
        unit: FrontierUnit,
        unitAlerts: List<YptAndCharterRadarAlertKt>,
        commissionerName: String = "Chad D. Geist"
    ): String {
        val badge = UNIT_MODEL_BADGE_MAP[unit.id] ?: unit.name
        val actionable = unitAlerts.filter { it.severity != "healthy" }
        val lines = if (actionable.isNotEmpty()) {
            actionable.map { a ->
                val timing = when {
                    a.daysRemaining == null -> "check status in my.scouting"
                    a.daysRemaining < 0L -> "expired ${kotlin.math.abs(a.daysRemaining)}d ago (${a.expiresOn.ifBlank { "needs renewal" }})"
                    else -> "due in ${a.daysRemaining}d (${a.expiresOn})"
                }
                "• ${a.subjectLabel} — $timing"
            }
        } else {
            listOf("• Quick check on $badge my.scouting SAFEguarding/YPT & renewal dates ahead of the Jan 1 zero-grace cutover")
        }

        return buildString {
            appendLine("Hi $badge Key 3 Team,")
            appendLine()
            appendLine("Thank you for everything you are doing for our Scouts! With legacy 60-day registration grace periods ending Dec 31, 2026 (active paid registration & current SAFEguarding/YPT required starting Jan 1, 2027), I wanted to share a quick heads-up on upcoming items so nothing catches anyone off guard:")
            appendLine()
            lines.forEach { appendLine(it) }
            appendLine()
            appendLine("Please let me know how I can help with my.scouting roster sync, COR approval, or anything else your unit needs!")
            appendLine()
            appendLine("Yours in Scouting,")
            appendLine(commissionerName)
            append("Unit Commissioner — Frontier District, Hawk Mountain Council")
        }
    }

    // =========================================================================
    // 6. WAVE 2 ITEM 6: 6:15 PM DISTRICT COMMISSIONER HUDDLE BRIEF GENERATOR
    // =========================================================================

    fun buildSixFifteenCommissionerHuddleBrief(
        state: FieldhouseState,
        today: LocalDate = LocalDate.now()
    ): String {
        val todayIso = today.toString()
        val yearPrefix = todayIso.take(4)
        val commissionerName = state.profileOverride.name.ifBlank { "Chad D. Geist" }
        val bsaId = state.profileOverride.bsaId.ifBlank { "14690091" }

        var greenUnder25 = 0
        var amber25To34 = 0
        var red35PlusOrNew = 0
        var fivePlusMet = 0

        val unitLines = state.units.map { u ->
            val badge = UNIT_MODEL_BADGE_MAP[u.id] ?: u.name
            val logs = state.contacts
                .filter { it.unitId == u.id }
                .sortedByDescending { it.contactDate }
            val days = FieldhouseDomainLogic.daysSinceContact(logs.firstOrNull()?.contactDate, today)
            when {
                days != null && days < 25L -> greenUnder25 += 1
                days != null && days < 35L -> amber25To34 += 1
                else -> red35PlusOrNew += 1
            }
            val yrCount = logs.count { it.contactDate.startsWith(yearPrefix) }
            if (yrCount >= u.annualTargetContacts) fivePlusMet += 1

            val m = u.unitMetrics
            val deltas = FieldhouseWave1Logic.computeUnitMetricDeltas(u)
            val metricSummary = if (m.enteredCount == 0) {
                "my.scouting Metrics: — (0/6)"
            } else {
                listOf(
                    "Training" to ("training" to m.training),
                    "Size" to ("size" to m.size),
                    "Growth" to ("growth" to m.growth),
                    "Adv/Ldr" to ("advancementsLeadership" to m.advancementsLeadership),
                    "Outdoor" to ("outdoorSuperActivity" to m.outdoorSuperActivity),
                    "Retention" to ("retention" to m.retention)
                ).joinToString(" | ") { (lbl, pair) ->
                    val d = deltas[pair.first]
                    "$lbl ${m.cellOrDash(pair.second)}${if (d != null) " (${d.deltaLabel})" else ""}"
                }
            }
            val daysLabel = days?.let { "${it}d ago" } ?: "No visit logged yet"
            "• $badge [$daysLabel · $yrCount/${u.annualTargetContacts}+ yr]\n  $metricSummary"
        }

        val openFollowUps = getOpenFollowUpInboxItems(state.contacts, today)
        val overdueFollowUps = openFollowUps.count { it.urgency == "overdue" }
        val radarAlerts = scanAdultYptAndCharterRadar(state.units, today)
            .filter { it.severity != "healthy" }
        val out = state.droppedYouthOutreach

        return buildString {
            appendLine("6:15 PM FRONTIER DISTRICT COMMISSIONER HUDDLE BRIEF ($todayIso)")
            appendLine("From: $commissionerName (BSA ID: $bsaId) — Unit Commissioner (6 Units)")
            appendLine("To: Andy Rimby (District / Roundtable Commissioner) & Abby Wertman (Frontier DE)")
            appendLine("Venue: ${state.roundtable.location.ifBlank { "Christ Lutheran Church, 325 Covered Bridge Rd, Oley, PA 19547" }}")
            appendLine()
            appendLine("1. 6-UNIT CONTACT CURRENCY & ANNUAL 5+ PROGRESS")
            appendLine("• Currency (<25d Green): $greenUnder25/6 | Amber (25–34d): $amber25To34 | Needs Visit (35+d/New): $red35PlusOrNew")
            appendLine("• Annual 5+ Contact Goal Met ($yearPrefix): $fivePlusMet/${state.units.size} units")
            appendLine("• Unsynced my.scouting Logs Queued: ${state.contacts.count { !it.syncedToMyScouting }}")
            appendLine()
            appendLine("2. OFFICIAL MY.SCOUTING UNIT METRICS & SNAPSHOT DELTAS")
            unitLines.forEach { appendLine(it) }
            appendLine()
            appendLine("3. SAFEGUARDING / YPT, CHARTER RENEWAL & OPEN FOLLOW-UPS (ZERO YOUTH PII)")
            appendLine("• Adult YPT & Unit Charter Radar (<=90d or Expired): ${radarAlerts.size} item(s)")
            radarAlerts.take(6).forEach { a ->
                val tag = if (a.daysRemaining != null && a.daysRemaining < 0L) {
                    "EXPIRED ${kotlin.math.abs(a.daysRemaining)}d ago"
                } else "${a.daysRemaining}d left · ${a.expiresOn}"
                appendLine("  - ${a.subjectLabel} ($tag)")
            }
            appendLine("• Open Commissioner Follow-Ups: ${openFollowUps.size} ($overdueFollowUps overdue)")
            openFollowUps.take(5).forEach { f ->
                appendLine("  - ${f.badgeLabel}: ${f.followUpAction}${if (f.followUpDueDate.isNotBlank()) " (Due ${f.followUpDueDate})" else ""}")
            }
            if (out.totalContacted > 0) {
                appendLine()
                appendLine("4. FRONTIER DROPPED-YOUTH OUTREACH AGGREGATE (${out.totalContacted} Families Contacted — No Youth PII)")
                appendLine("• Active Paid Renewal Needing Council Roster Sync: ${out.activePaidRenewalNeedsSync}")
                appendLine("• Bounced Emails Queued for Phone/Text: ${out.bouncedEmailsForPhoneText}")
                appendLine("• Confirmed Stepping Back / Moved: ${out.confirmedSteppingBackOrMoved}")
                append("• Awaiting Family Reply: ${out.awaitingReply}")
            }
        }.trim()
    }
}
