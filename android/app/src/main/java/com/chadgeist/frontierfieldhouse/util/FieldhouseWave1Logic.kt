package com.chadgeist.frontierfieldhouse.util

import com.chadgeist.frontierfieldhouse.data.FieldhouseSeedAndCodec
import com.chadgeist.frontierfieldhouse.model.*
import java.time.Instant
import java.time.LocalDate
import java.util.Locale

data class UnitMetricDeltaKt(
    val direction: String, // "up" | "down" | "same" | "changed"
    val deltaLabel: String,
    val previousValue: String,
    val previousDate: String
)

object FieldhouseWave1Logic {

    // =========================================================================
    // 1. WAVE 1 ITEM 1: 1-PASTE MY.SCOUTING UNIT METRICS PARSER
    // =========================================================================

    private val HEADER_REGEXES: List<Pair<String, Regex>> = listOf(
        "advancementsLeadership" to Regex("^(advancements?\\s*/?\\s*leadership|adv\\s*/\\s*ldr|advancement)$", RegexOption.IGNORE_CASE),
        "outdoorSuperActivity" to Regex("^(outdoor\\s*/?\\s*super\\s*activity|out\\s*/\\s*sup|outdoor|super\\s*activity)$", RegexOption.IGNORE_CASE),
        "training" to Regex("^(training|trn|trained\\s*%?)$", RegexOption.IGNORE_CASE),
        "size" to Regex("^(size|youth\\s*size|headcount|members)$", RegexOption.IGNORE_CASE),
        "growth" to Regex("^(growth|grw|net\\s*growth)$", RegexOption.IGNORE_CASE),
        "retention" to Regex("^(retention|ret|on-?time\\s*retention)$", RegexOption.IGNORE_CASE)
    )

    private fun cleanHeaderToken(raw: String): String {
        return raw
            .replace("ⓘ", "")
            .replace("ℹ", "")
            .replace(Regex("\\(\\s*i\\s*\\)", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s+\\bi\\b$", RegexOption.IGNORE_CASE), "")
            .replace(Regex("[:\\-–—]+$"), "")
            .trim()
    }

    private fun matchHeaderKey(raw: String): String? {
        val cleaned = cleanHeaderToken(raw)
        if (cleaned.isEmpty()) return null
        return HEADER_REGEXES.firstOrNull { (_, rx) -> rx.matches(cleaned) }?.first
    }

    private fun cleanValueToken(raw: String): String {
        val v = raw.replace("ⓘ", "").replace("ℹ", "").trim()
        if (v.isEmpty() || v == "—" || v == "-" || v.equals("n/a", true) || v.equals("na", true) || v.equals("none", true)) {
            return ""
        }
        return v.take(32)
    }

    private fun setMetricField(m: OfficialUnitMetricsKt, key: String, value: String): OfficialUnitMetricsKt {
        return when (key) {
            "training" -> m.copy(training = value)
            "size" -> m.copy(size = value)
            "growth" -> m.copy(growth = value)
            "advancementsLeadership" -> m.copy(advancementsLeadership = value)
            "outdoorSuperActivity" -> m.copy(outdoorSuperActivity = value)
            "retention" -> m.copy(retention = value)
            else -> m
        }
    }

    fun getMetricField(m: OfficialUnitMetricsKt, key: String): String = when (key) {
        "training" -> m.training
        "size" -> m.size
        "growth" -> m.growth
        "advancementsLeadership" -> m.advancementsLeadership
        "outdoorSuperActivity" -> m.outdoorSuperActivity
        "retention" -> m.retention
        else -> ""
    }

    fun parsePastedMyScoutingMetrics(rawText: String): Pair<OfficialUnitMetricsKt, Int> {
        var out = OfficialUnitMetricsKt()
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return out to 0

        // 1. Inline "Label: Value" or "Label = Value"
        val inlinePatterns: List<Pair<String, Regex>> = listOf(
            "advancementsLeadership" to Regex("(?:advancements?\\s*/\\s*leadership|adv\\s*/\\s*ldr)\\s*[:=]\\s*([^\\n|;,·]+)", RegexOption.IGNORE_CASE),
            "outdoorSuperActivity" to Regex("(?:outdoor\\s*/\\s*super\\s*activity|out\\s*/\\s*sup)\\s*[:=]\\s*([^\\n|;,·]+)", RegexOption.IGNORE_CASE),
            "training" to Regex("\\btraining\\s*[:=]\\s*([^\\n|;,·]+)", RegexOption.IGNORE_CASE),
            "size" to Regex("\\bsize\\s*[:=]\\s*([^\\n|;,·]+)", RegexOption.IGNORE_CASE),
            "growth" to Regex("\\bgrowth\\s*[:=]\\s*([^\\n|;,·]+)", RegexOption.IGNORE_CASE),
            "retention" to Regex("\\bretention\\s*[:=]\\s*([^\\n|;,·]+)", RegexOption.IGNORE_CASE)
        )

        var inlineMatches = 0
        for ((key, rx) in inlinePatterns) {
            val m = rx.find(trimmed)
            if (m != null) {
                val cleaned = cleanValueToken(m.groupValues[1])
                if (cleaned.isNotEmpty()) {
                    out = setMetricField(out, key, cleaned)
                    inlineMatches += 1
                }
            }
        }
        if (inlineMatches >= 2) return out to out.enteredCount

        val lines = trimmed
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .split("\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        // 2. Stacked multi-line DOM copy (Header line followed by Value line)
        var stackedMatches = 0
        var idx = 0
        while (idx < lines.size - 1) {
            val key = matchHeaderKey(lines[idx])
            if (key != null && matchHeaderKey(lines[idx + 1]) == null) {
                val cleaned = cleanValueToken(lines[idx + 1])
                if (cleaned.isNotEmpty()) {
                    out = setMetricField(out, key, cleaned)
                    stackedMatches += 1
                }
                idx += 2
            } else {
                idx += 1
            }
        }
        if (stackedMatches >= 2) return out to out.enteredCount

        // 3. Tab / Pipe / Multi-Space / Comma table rows
        fun splitRow(line: String): List<String> = when {
            line.contains('\t') -> line.split('\t').map { it.trim() }
            line.contains('|') -> {
                val parts = line.split('|').map { it.trim() }
                parts.filterIndexed { i, s -> !((i == 0 || i == parts.lastIndex) && s.isEmpty()) }
            }
            Regex("\\s{2,}").containsMatchIn(line) -> line.split(Regex("\\s{2,}")).map { it.trim() }
            line.contains(',') -> line.split(',').map { it.trim() }
            else -> line.split(Regex("\\s+")).map { it.trim() }
        }

        if (lines.size >= 2) {
            val headerCells = splitRow(lines[0])
            val mappedKeys = headerCells.map(::matchHeaderKey)
            if (mappedKeys.count { it != null } >= 3) {
                val valueCells = splitRow(lines[1])
                val offset = if (valueCells.size == headerCells.size + 1 &&
                    Regex("^(pack|troop|crew|\\d)", RegexOption.IGNORE_CASE).containsMatchIn(valueCells[0])
                ) 1 else 0
                mappedKeys.forEachIndexed { colIdx, key ->
                    if (key != null && colIdx + offset < valueCells.size) {
                        out = setMetricField(out, key, cleanValueToken(valueCells[colIdx + offset]))
                    }
                }
                return out to out.enteredCount
            }
        }

        // 4. Bare 6-column value row (or 7-8 column row starting with "Pack 358" / "358B")
        val candidateLine = lines.last()
        var cells = splitRow(candidateLine).filter { it.isNotEmpty() }
        if (cells.size >= 7 &&
            Regex("^(pack|troop|crew)$", RegexOption.IGNORE_CASE).matches(cells[0]) &&
            Regex("^\\d+[a-z]?$", RegexOption.IGNORE_CASE).matches(cells[1])
        ) {
            cells = cells.drop(2)
        } else if (cells.size == 7 &&
            Regex("^(pack|troop|crew|[pt]-\\d+).*", RegexOption.IGNORE_CASE).matches(cells[0])
        ) {
            cells = cells.drop(1)
        }

        if (cells.size == 6) {
            val ordered = listOf(
                "training",
                "size",
                "growth",
                "advancementsLeadership",
                "outdoorSuperActivity",
                "retention"
            )
            ordered.forEachIndexed { colIdx, key ->
                out = setMetricField(out, key, cleanValueToken(cells[colIdx]))
            }
        }

        return out to out.enteredCount
    }

    // =========================================================================
    // 2. WAVE 1 ITEM 2: DATED MY.SCOUTING SNAPSHOTS & REAL DELTA ARROWS
    // =========================================================================

    private fun parseNumericVal(raw: String): Pair<Double, Boolean>? {
        val clean = raw.trim()
        if (clean.isEmpty()) return null
        val m = Regex("^([+-]?\\d+(?:\\.\\d+)?)\\s*(%?)$").find(clean) ?: return null
        val num = m.groupValues[1].toDoubleOrNull() ?: return null
        return num to (m.groupValues[2] == "%")
    }

    fun computeUnitMetricDeltas(unit: FrontierUnit): Map<String, UnitMetricDeltaKt> {
        val cur = unit.unitMetrics
        val history = unit.unitMetricsHistory.sortedByDescending { it.recordedDate }
        if (history.isEmpty()) return emptyMap()

        val keys = listOf(
            "training",
            "size",
            "growth",
            "advancementsLeadership",
            "outdoorSuperActivity",
            "retention"
        )
        val baseline = history.firstOrNull { snap ->
            keys.any { k -> getMetricField(snap.metrics, k).trim() != getMetricField(cur, k).trim() }
        } ?: if (history.size >= 2) history[1] else null

        if (baseline == null) return emptyMap()

        val out = LinkedHashMap<String, UnitMetricDeltaKt>()
        for (k in keys) {
            val curVal = getMetricField(cur, k).trim()
            val prevVal = getMetricField(baseline.metrics, k).trim()
            if (curVal.isEmpty() || prevVal.isEmpty()) continue

            val curNum = parseNumericVal(curVal)
            val prevNum = parseNumericVal(prevVal)
            if (curNum != null && prevNum != null) {
                val diff = Math.round((curNum.first - prevNum.first) * 10.0) / 10.0
                val diffStr = if (diff % 1.0 == 0.0) diff.toInt().toString() else String.format(Locale.US, "%.1f", diff)
                val suffix = if (curNum.second || prevNum.second) "%" else ""
                when {
                    diff > 0.0 -> out[k] = UnitMetricDeltaKt("up", "↑ +$diffStr$suffix", prevVal, baseline.recordedDate)
                    diff < 0.0 -> out[k] = UnitMetricDeltaKt("down", "↓ $diffStr$suffix", prevVal, baseline.recordedDate)
                    else -> out[k] = UnitMetricDeltaKt("same", "→ 0", prevVal, baseline.recordedDate)
                }
            } else if (!curVal.equals(prevVal, ignoreCase = true)) {
                out[k] = UnitMetricDeltaKt("changed", "$prevVal → $curVal", prevVal, baseline.recordedDate)
            }
        }
        return out
    }

    fun stampUnitMetricsSnapshot(
        unit: FrontierUnit,
        recordedDate: String = LocalDate.now().toString(),
        note: String = ""
    ): List<OfficialUnitMetricsSnapshotKt> {
        if (unit.unitMetrics.enteredCount == 0) return unit.unitMetricsHistory
        val filtered = unit.unitMetricsHistory.filterNot { it.recordedDate == recordedDate }
        val snap = OfficialUnitMetricsSnapshotKt(
            id = "ums-${unit.id}-$recordedDate",
            recordedDate = recordedDate,
            metrics = unit.unitMetrics,
            note = note.trim()
        )
        return (listOf(snap) + filtered)
            .sortedByDescending { it.recordedDate }
            .take(24)
    }

    // =========================================================================
    // 3. WAVE 1 ITEM 5: SMART GMAIL / CALENDAR DEDUPLICATION & TRUSTED LEADERS
    // =========================================================================

    fun normalizeLeaderEmail(raw: String?): String = raw.orEmpty().trim().lowercase()

    private fun normalizeSyncTitle(raw: String): String =
        raw.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim().take(64)

    fun buildCalendarSyncFingerprints(id: String, title: String, dateIso: String): List<String> {
        val norm = normalizeSyncTitle(title)
        return buildList {
            add("cal-id:$id")
            if (dateIso.isNotBlank() && norm.isNotBlank()) {
                add("cal-sig:$dateIso:$norm")
            }
        }
    }

    fun buildGmailSyncFingerprints(
        id: String,
        senderEmail: String,
        subject: String,
        dateIso: String
    ): List<String> {
        val email = normalizeLeaderEmail(senderEmail)
        val subj = normalizeSyncTitle(subject)
        return buildList {
            add("gmail-id:$id")
            if (dateIso.isNotBlank() && (email.isNotBlank() || subj.isNotBlank())) {
                add("gmail-sig:$dateIso:$email:$subj")
            }
        }
    }

    fun isCalendarCandidateAlreadySynced(
        candidate: SyncedAndroidCalendarCandidate,
        state: FieldhouseState
    ): Boolean {
        val keySet = state.wave1Onboarding.importedSyncKeys.toSet()
        val prints = buildCalendarSyncFingerprints(candidate.id, candidate.title, candidate.dateIso)
        if (prints.any { keySet.contains(it) }) return true
        val normTitle = normalizeSyncTitle(candidate.title)
        return state.milestones.any {
            it.date == candidate.dateIso && normalizeSyncTitle(it.title) == normTitle
        }
    }

    fun isGmailCandidateAlreadySynced(
        candidate: SyncedAndroidGmailCandidate,
        state: FieldhouseState
    ): Boolean {
        val keySet = state.wave1Onboarding.importedSyncKeys.toSet()
        val prints = buildGmailSyncFingerprints(
            candidate.id,
            candidate.senderEmail,
            candidate.subject,
            candidate.dateIso
        )
        if (prints.any { keySet.contains(it) }) return true
        val normSubj = normalizeSyncTitle(candidate.subject)
        return state.contacts.any {
            it.id == "cnt-${candidate.id}" ||
                (it.contactDate == candidate.dateIso &&
                    normSubj.length > 4 &&
                    normalizeSyncTitle(it.strengthsObserved).contains(normSubj))
        }
    }

    fun findTrustedLeaderForEmail(rawEmail: String?, state: FieldhouseState): TrustedLeaderSenderKt? {
        val email = normalizeLeaderEmail(rawEmail)
        if (email.isEmpty() || !email.contains('@')) return null

        state.wave1Onboarding.trustedLeaderSenders
            .firstOrNull { normalizeLeaderEmail(it.email) == email }
            ?.let { return it }

        for (u in state.units) {
            for (ldr in u.leaders) {
                if (normalizeLeaderEmail(ldr.email) == email && ldr.name.isNotBlank()) {
                    return TrustedLeaderSenderKt(
                        email = email,
                        name = ldr.name.trim(),
                        role = ldr.role.trim().ifBlank {
                            if (u.unitType == "Troop") "Troop Key Leader" else "Pack Key Leader"
                        },
                        targetOrgId = u.id,
                        defaultTarget = "unit-contact",
                        updatedAt = u.updatedAt.ifBlank { state.updatedAt }
                    )
                }
            }
        }
        return null
    }

    fun upsertTrustedLeaderSender(
        existing: List<TrustedLeaderSenderKt>,
        email: String,
        name: String,
        role: String,
        targetOrgId: String,
        defaultTarget: String = "unit-contact",
        nowIso: String = Instant.now().toString()
    ): List<TrustedLeaderSenderKt> {
        val norm = normalizeLeaderEmail(email)
        if (norm.isEmpty() || !norm.contains('@')) return existing
        val entry = TrustedLeaderSenderKt(
            email = norm,
            name = name.trim().ifBlank { norm.substringBefore('@') },
            role = role.trim().ifBlank { "Unit Leader" },
            targetOrgId = targetOrgId.ifBlank { "pack-307" },
            defaultTarget = defaultTarget.ifBlank { "unit-contact" },
            updatedAt = nowIso
        )
        return (listOf(entry) + existing.filterNot { normalizeLeaderEmail(it.email) == norm }).take(120)
    }

    fun removeTrustedLeaderSender(
        existing: List<TrustedLeaderSenderKt>,
        rawEmail: String
    ): List<TrustedLeaderSenderKt> {
        val norm = normalizeLeaderEmail(rawEmail)
        return existing.filterNot { normalizeLeaderEmail(it.email) == norm }
    }

    // =========================================================================
    // 4. WAVE 1 ITEM 6: UNSYNCED MY.SCOUTING PASTE QUEUE
    // =========================================================================

    fun getUnsyncedMyScoutingContacts(contacts: List<UnitContactEntry>): List<UnitContactEntry> {
        return contacts
            .filter { !it.syncedToMyScouting }
            .sortedWith(compareBy<UnitContactEntry> { it.contactDate }.thenBy { it.createdAt })
    }

    // =========================================================================
    // 5. WAVE 1 ITEM 7: SELECTIVE SINGLE-UNIT / SINGLE-ORG CLEAR
    // =========================================================================

    fun applySelectiveSectionClear(
        state: FieldhouseState,
        scopeKey: String,
        includeUnitContacts: Boolean = false
    ): Triple<FieldhouseState, List<String>, String> {
        val nowIso = Instant.now().toString()
        val w1 = state.wave1Onboarding

        if (scopeKey.startsWith("unit:")) {
            val unitId = scopeKey.removePrefix("unit:")
            val unit = state.units.firstOrNull { it.id == unitId }
            val unitLabel = unit?.name ?: unitId
            val purgedIds = if (includeUnitContacts) {
                state.contacts.filter { it.unitId == unitId }.map { it.id }
            } else emptyList()

            val nextUnits = state.units.map { u ->
                if (u.id == unitId) {
                    u.copy(
                        charteredOrg = "",
                        meetingNight = "",
                        meetingLocation = "",
                        meetingAddress = "",
                        corName = "",
                        lastCorCheckIn = "",
                        charterExpiresOn = "",
                        youthMemberCount = 0,
                        calendarShared = false,
                        budgetPlanReady = false,
                        confidentialCoachingNote = "",
                        leaders = emptyList(),
                        healthHistory = emptyList(),
                        unitMetrics = OfficialUnitMetricsKt(),
                        unitMetricsHistory = emptyList(),
                        updatedAt = nowIso
                    )
                } else u
            }

            val nextContacts = if (includeUnitContacts) {
                state.contacts.filterNot { it.unitId == unitId }
            } else state.contacts

            val nextAol = state.aolCrossover.copy(
                packs = state.aolCrossover.packs.map { p ->
                    if (p.unitId == unitId) {
                        p.copy(
                            aolDenCount = 0,
                            troopVisitCompleted = false,
                            crossoverDateLabel = "",
                            bridgedCount = 0,
                            targetTroopsNote = ""
                        )
                    } else p
                }
            )

            val nextV370 = state.fieldOpsV370.copy(
                cutoverChecksByUnit = state.fieldOpsV370.cutoverChecksByUnit + (unitId to UnitCutoverChecksKt())
            )
            val nextV400 = state.platformV400.copy(
                unitServicePlanGoals = state.platformV400.unitServicePlanGoals.filterNot { it.unitId == unitId }
            )
            val nextV430 = state.fieldOpsV430.copy(
                corTriageByUnit = state.fieldOpsV430.corTriageByUnit + (unitId to UnitJan1CorTriageItemKt(unitId = unitId))
            )
            val nextWave5 = state.wave5Operations.copy(
                unitPlansByUnit = state.wave5Operations.unitPlansByUnit +
                    (unitId to Wave5UnitSuccessionAndBudgetPlanKt(unitId = unitId))
            )
            val nextWave6 = state.wave6Operations.copy(
                unitRecruitmentAndOutdoorByUnit = state.wave6Operations.unitRecruitmentAndOutdoorByUnit +
                    (unitId to Wave6UnitRecruitmentAndOutdoorPlanKt(unitId = unitId))
            )
            val nextWave7 = state.wave7Operations.copy(
                unitAdvancementAndCharterByUnit = state.wave7Operations.unitAdvancementAndCharterByUnit +
                    (unitId to Wave7UnitAdvancementAndCharterPlanKt(unitId = unitId))
            )
            val nextWave8 = state.wave8Operations.copy(
                unitRetentionByUnit = state.wave8Operations.unitRetentionByUnit +
                    (unitId to Wave8UnitRetentionPlanKt(unitId = unitId))
            )
            val nextWave9 = state.wave9Operations.copy(
                unitTrainingAndCadenceByUnit = state.wave9Operations.unitTrainingAndCadenceByUnit +
                    (unitId to Wave9UnitAdultTrainingAndCadencePlanKt(unitId = unitId))
            )
            val nextWave10 = state.wave10Operations.copy(
                unitAnnualCapstoneByUnit = state.wave10Operations.unitAnnualCapstoneByUnit +
                    (unitId to Wave10UnitAnnualCapstonePlanKt(unitId = unitId))
            )
            val nextS2W1 = state.season2Wave1Operations.copy(
                visitScratchpad = if (state.season2Wave1Operations.visitScratchpad.activeUnitId == unitId) {
                    LiveUnitVisitScratchpadKt(activeUnitId = unitId)
                } else {
                    state.season2Wave1Operations.visitScratchpad
                },
                meetingObservationsByUnit = state.season2Wave1Operations.meetingObservationsByUnit +
                    (unitId to UnitMeetingNightObservationKt(unitId = unitId))
            )
            val nextS2W2 = state.season2Wave2Operations.copy(
                unitSeasonalForecastByUnit = state.season2Wave2Operations.unitSeasonalForecastByUnit +
                    (unitId to UnitSeasonalCadenceForecastPlanKt(unitId = unitId))
            )
            val nextS2W3 = state.season2Wave3Operations.copy(
                unitProgramCoachingByUnit = state.season2Wave3Operations.unitProgramCoachingByUnit +
                    (unitId to CubPackProgramAndCrossoverPlanKt(unitId = unitId)),
                packAolRetentionByPack = if (state.season2Wave3Operations.packAolRetentionByPack.containsKey(unitId)) {
                    state.season2Wave3Operations.packAolRetentionByPack +
                        (unitId to PackAolRetentionMatchPlanKt(unitId = unitId))
                } else {
                    state.season2Wave3Operations.packAolRetentionByPack
                }
            )
            val nextS2W4 = state.season2Wave4Operations.copy(
                unitOutdoorReadinessByUnit = state.season2Wave4Operations.unitOutdoorReadinessByUnit +
                    (unitId to UnitOutdoorCamporeeReadinessPlanKt(unitId = unitId))
            )
            val nextS2W6 = state.season2Wave6Operations.copy(
                charterAndVisibilityByUnit = state.season2Wave6Operations.charterAndVisibilityByUnit +
                    (unitId to UnitCharterAndVisibilityPlanKt(unitId = unitId))
            )
            val nextS2W7 = state.season2Wave7Operations.copy(
                unitSummerCampByUnit = state.season2Wave7Operations.unitSummerCampByUnit +
                    (unitId to UnitSummerAndDayCampPlanKt(unitId = unitId))
            )
            val nextS2W11 = if (unitId == "troop-358" || unitId == "troop-585") {
                state.season2Wave11Operations.copy(
                    troopPatrolCoachingByTroop = state.season2Wave11Operations.troopPatrolCoachingByTroop +
                        (unitId to TroopPatrolMethodCoachingPlanKt(unitId = unitId))
                )
            } else state.season2Wave11Operations
            val nextS2W12 = if (unitId.startsWith("pack-")) {
                state.season2Wave12Operations.copy(
                    packDenActivationByPack = state.season2Wave12Operations.packDenActivationByPack +
                        (unitId to PackDenOnboardingAndActivationPlanKt(unitId = unitId))
                )
            } else state.season2Wave12Operations

            val nextState = state.copy(
                units = nextUnits,
                contacts = nextContacts,
                aolCrossover = nextAol,
                fieldOpsV370 = nextV370,
                platformV400 = nextV400,
                fieldOpsV430 = nextV430,
                wave5Operations = nextWave5,
                wave6Operations = nextWave6,
                wave7Operations = nextWave7,
                wave8Operations = nextWave8,
                wave9Operations = nextWave9,
                wave10Operations = nextWave10,
                season2Wave1Operations = nextS2W1,
                season2Wave2Operations = nextS2W2,
                season2Wave3Operations = nextS2W3,
                season2Wave4Operations = nextS2W4,
                season2Wave6Operations = nextS2W6,
                season2Wave7Operations = nextS2W7,
                season2Wave11Operations = nextS2W11,
                season2Wave12Operations = nextS2W12,
                wave1Onboarding = w1.copy(
                    deletedContactIds = (w1.deletedContactIds + purgedIds).distinct().takeLast(500)
                ),
                updatedAt = nowIso
            )
            val msg = if (includeUnitContacts) {
                "Cleared $unitLabel (metrics, roster, notes & ${purgedIds.size} contact logs)"
            } else {
                "Cleared $unitLabel (metrics, roster & notes — kept contact logs)"
            }
            return Triple(nextState, purgedIds, msg)
        }

        if (scopeKey == "frontier-rt") {
            val nextState = state.copy(
                roundtable = RoundtableCadenceState(
                    nextMeetingDate = "",
                    location = FieldhouseSeedAndCodec.DEFAULT_FRONTIER_RT_VENUE,
                    commissionerStaffAgenda = emptyList(),
                    commissionerPrivateNotes = "",
                    roundtableOpeningAgenda = emptyList(),
                    workshopMonthTheme = "",
                    workshopAudience = "All Frontier Leaders",
                    workshopBreakoutTopic = "",
                    workshopTakeaways = "",
                    workshopChecklist = emptyList()
                ),
                districtActivities = emptyList(),
                milestones = state.milestones.filterNot { it.category == "Roundtable" },
                districtOpsV410 = state.districtOpsV410.copy(
                    rtPresentUnitCodes = emptyList(),
                    spotlightUnitCode = "",
                    spotlightWinNote = "",
                    rtPresenterPipeline = emptyList()
                ),
                fieldOpsV430 = state.fieldOpsV430.copy(
                    rtTopicPollOptions = emptyList()
                ),
                wave5Operations = state.wave5Operations.copy(
                    rtHandoutResourceLinksNote = "",
                    rtDistrictAnnouncementsNote = "",
                    districtEventStaffRoster = emptyList()
                ),
                wave6Operations = state.wave6Operations.copy(
                    rtBreakoutRunOfShow = RtBreakoutRunOfShowPlanKt(),
                    districtEventContingency = DistrictEventContingencyPlanKt()
                ),
                wave7Operations = state.wave7Operations.copy(
                    dcHuddleActions = emptyList(),
                    dcCouncilSyncWinsNote = "",
                    dcCalendarHeadsUpNote = "",
                    districtEventAfterAction = DistrictEventAfterActionPlaybookKt()
                ),
                wave8Operations = state.wave8Operations.copy(
                    rtGuestSpeakers = emptyList(),
                    rtChurchKeySetupLeadAdult = "",
                    rtCoffeeHospitalityReady = false,
                    districtEventBudgetAndPatches = DistrictEventBudgetAndPatchesKt()
                ),
                wave9Operations = state.wave9Operations.copy(
                    frontier44Triage = Frontier44TriageNoteboardKt(),
                    districtEventCommsAndGate = DistrictEventCommsAndGatePlanKt()
                ),
                wave10Operations = state.wave10Operations.copy(
                    rtAnnualThemes = emptyList(),
                    rtAnnualCalendarPublishedToUnits = false,
                    districtEventGearLocker = DistrictEventGearAndTrophyLockerKt()
                ),
                season2Wave1Operations = state.season2Wave1Operations.copy(
                    rtMonthlyAttendanceHistory = emptyList()
                ),
                season2Wave2Operations = state.season2Wave2Operations.copy(
                    districtMomentumTargets = FrontierDistrictMomentumTargetsKt(),
                    districtEventCapacityForecast = DistrictEventCapacityForecastPlanKt()
                ),
                season2Wave3Operations = state.season2Wave3Operations.copy(
                    rtCubBreakoutClinic = RtCubBreakoutClinicPlanKt(),
                    districtCubFamilyEvent = DistrictCubFamilyEventPlanKt()
                ),
                season2Wave4Operations = state.season2Wave4Operations.copy(
                    klondikeSledInspection = KlondikeSledInspectionPlanKt(),
                    coldWeatherSafety = ColdWeatherSafetyAndWarmingPlanKt(),
                    offlineRadioRelay = OfflineRadioAndDeadZoneRelayPlanKt(),
                    rtOutdoorPromoTracker = RtOutdoorPromoAndCamporeePlanKt()
                ),
                season2Wave5Operations = state.season2Wave5Operations.copy(
                    pinnedPriorities = state.season2Wave5Operations.pinnedPriorities.filterNot { it.roleScope == "roundtable" }
                ),
                season2Wave6Operations = state.season2Wave6Operations.copy(
                    districtFlyerChannels = Season2Wave6OperationsStateKt().districtFlyerChannels
                ),
                season2Wave8Operations = state.season2Wave8Operations.copy(
                    peerUcAssignedUnitCodes = emptyList(),
                    districtMeritNomination = DistrictAwardOfMeritWorksheetKt()
                ),
                season2Wave11Operations = state.season2Wave11Operations.copy(
                    rtScoutsBsaPlcClinic = RtScoutsBsaPlcClinicPlanKt()
                ),
                season2Wave12Operations = state.season2Wave12Operations.copy(
                    rtNewCubLeaderHuddle = RtNewCubLeaderHuddlePlanKt()
                ),
                season2Wave13Operations = Season2Wave13OperationsStateKt(),
                updatedAt = nowIso
            )
            return Triple(
                nextState,
                emptyList(),
                "Cleared Frontier Roundtable & District Activities (6 Units & Troop 377 untouched)"
            )
        }

        if (scopeKey == "troop-377") {
            val nextState = state.copy(
                troopCampaigns = emptyList(),
                milestones = state.milestones.filterNot { it.category == "Troop 377" },
                hmsrCamp = HmsrSummerCampState(
                    campDatesLabel = "",
                    campsiteName = "",
                    meritBadgePrepNotes = "",
                    depositMilestones = emptyList(),
                    adultCoverageRoster = emptyList(),
                    youthAttendingCount = 0,
                    youthPartsABCount = 0,
                    youthPartCPhysicalCount = 0,
                    adultsAttendingCount = 0,
                    adultsPartsABCCount = 0
                ),
                outingCalculator = OutingCalculatorState(
                    outingName = "",
                    isOvernight = true,
                    youthCount = 0,
                    femaleYouthAttending = false,
                    registered21PlusLeaders = 0,
                    registeredFemale21PlusLeaders = 0,
                    additionalAdultDrivers = 0,
                    vehicles = emptyList()
                ),
                fieldOpsV430 = state.fieldOpsV430.copy(
                    deliveryDayBays = emptyList(),
                    masterTruckVerified = false,
                    glazeStagingStartedEpochMs = null,
                    deliveryVarianceSummary = ""
                ),
                wave5Operations = state.wave5Operations.copy(
                    fundraiserSettlement = FundraiserFinancialSettlementKt(),
                    postOutingGearTriage = PostOutingGearTriageKt()
                ),
                wave6Operations = state.wave6Operations.copy(
                    troop377Hospitality = Troop377SpecialEventHospitalityKt(),
                    troop377NewScoutOnboarding = Troop377NewScoutOnboardingKt()
                ),
                wave7Operations = state.wave7Operations.copy(
                    troop377ServiceProjects = emptyList(),
                    troop377CommissarySafety = Troop377CampoutCommissarySafetyKt()
                ),
                wave8Operations = state.wave8Operations.copy(
                    troop377BoothChecklist = Troop377StorefrontBoothChecklistKt(),
                    troop377HmsrSwimAndDietary = Troop377HmsrSwimAndDietaryPrepKt()
                ),
                wave9Operations = state.wave9Operations.copy(
                    troop377TrailerSafety = Troop377TrailerSafetyReadinessKt(),
                    troop377EagleSupport = Troop377EagleWorkdaySupportKt()
                ),
                wave10Operations = state.wave10Operations.copy(
                    troop377CourtOfHonor = Troop377CourtOfHonorPlanKt(),
                    troop377HealthBinder = Troop377HealthFormBinderAuditKt()
                ),
                season2Wave1Operations = state.season2Wave1Operations.copy(
                    troop377ParentInfoSheet = Troop377ParentInfoSheetPlanKt()
                ),
                season2Wave2Operations = state.season2Wave2Operations.copy(
                    troop377SeasonalRunway = Troop377SeasonalRunwayPlanKt()
                ),
                season2Wave3Operations = state.season2Wave3Operations.copy(
                    troop377AolOpenHouse = Troop377AolOpenHousePlanKt()
                ),
                season2Wave4Operations = state.season2Wave4Operations.copy(
                    troop377CampsiteDuty = Troop377CampsiteAndDutyPlanKt()
                ),
                season2Wave5Operations = state.season2Wave5Operations.copy(
                    pinnedPriorities = state.season2Wave5Operations.pinnedPriorities.filterNot { it.roleScope == "troop377" }
                ),
                season2Wave6Operations = state.season2Wave6Operations.copy(
                    troop377ScoutSundayPlan = Troop377ScoutSundayAndCharterPlanKt()
                ),
                season2Wave7Operations = state.season2Wave7Operations.copy(
                    hmsrDailyCheckIns = Season2Wave7OperationsStateKt().hmsrDailyCheckIns,
                    hmsrAdultRotationShifts = emptyList(),
                    hmsrMedicalAndHeatAudit = HmsrMedicalAndHeatSafetyAuditKt()
                ),
                season2Wave8Operations = state.season2Wave8Operations.copy(
                    troop377AdultRecognitionRoster = Season2Wave8OperationsStateKt().troop377AdultRecognitionRoster
                ),
                season2Wave11Operations = state.season2Wave11Operations.copy(
                    troopPatrolCoachingByTroop = state.season2Wave11Operations.troopPatrolCoachingByTroop +
                        ("troop-377" to TroopPatrolMethodCoachingPlanKt(unitId = "troop-377")),
                    troop377AsmCoachingMatrix = Season2Wave11OperationsStateKt().troop377AsmCoachingMatrix
                ),
                season2Wave14Operations = Season2Wave14OperationsStateKt(),
                updatedAt = nowIso
            )
            return Triple(
                nextState,
                emptyList(),
                "Cleared Troop 377 campaigns, HMSR camp & outing data (6 Units & Frontier RT untouched)"
            )
        }

        if (scopeKey.startsWith("campaign:")) {
            val cid = scopeKey.removePrefix("campaign:")
            val removed = state.troopCampaigns.firstOrNull { it.id == cid }
            val nextState = state.copy(
                troopCampaigns = state.troopCampaigns.filterNot { it.id == cid },
                updatedAt = nowIso
            )
            return Triple(nextState, emptyList(), "Removed Troop 377 campaign \"${removed?.title ?: cid}\"")
        }

        return Triple(state, emptyList(), "No section changes applied")
    }
}
