package com.chadgeist.frontierfieldhouse.util

import com.chadgeist.frontierfieldhouse.model.CeremonyProgramStateKt
import com.chadgeist.frontierfieldhouse.model.CeremonySlotKt
import com.chadgeist.frontierfieldhouse.model.DistrictDeActionItemKt
import com.chadgeist.frontierfieldhouse.model.EventRadioChannelSlotKt
import com.chadgeist.frontierfieldhouse.model.FrontierUnit
import com.chadgeist.frontierfieldhouse.model.FundraiserCashBoxStateKt
import com.chadgeist.frontierfieldhouse.model.HmsrBellSlotKt
import com.chadgeist.frontierfieldhouse.model.PatrolCommissaryStateKt
import com.chadgeist.frontierfieldhouse.model.UnitContactEntry
import com.chadgeist.frontierfieldhouse.model.UnitLeader
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object FieldhouseV360Logic {

    // ========================================================================
    // 1. MY.SCOUTING CSV ROSTER & TRAINING IMPORTER (STRIPS YOUTH PII IN RAM)
    // ========================================================================

    data class MyScoutingCsvImportResultKt(
        val updatedUnits: List<FrontierUnit>,
        val adultsImportedOrUpdated: Int,
        val youthRowsCountedAndStripped: Int,
        val unitsTouched: List<String>
    )

    fun splitCsvRow(line: String): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            if (ch == '"') {
                if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                    cur.append('"')
                    i++
                } else {
                    inQuotes = !inQuotes
                }
            } else if (ch == ',' && !inQuotes) {
                out.add(cur.toString().trim())
                cur.clear()
            } else {
                cur.append(ch)
            }
            i++
        }
        out.add(cur.toString().trim())
        return out
    }

    fun normalizeCsvDateToIso(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return ""
        if (Regex("^\\d{4}-\\d{2}-\\d{2}").containsMatchIn(trimmed)) {
            return trimmed.take(10)
        }
        val slash = Regex("^(\\d{1,2})[/-](\\d{1,2})[/-](\\d{2,4})").find(trimmed)
        if (slash != null) {
            val mm = slash.groupValues[1].padStart(2, '0')
            val dd = slash.groupValues[2].padStart(2, '0')
            val yrRaw = slash.groupValues[3]
            val yr = if (yrRaw.length == 2) "20$yrRaw" else yrRaw
            return "$yr-$mm-$dd"
        }
        return ""
    }

    private fun matchUnitIdFromCsvFields(unitText: String): String? {
        val norm = unitText.lowercase()
        if (norm.isBlank()) return null
        val isPack = norm.contains("pack") || Regex("\\bp[-\\s]?0?(307|333|358|585)\\b").containsMatchIn(norm)
        val isTroop = norm.contains("troop") || Regex("\\bt[-\\s]?0?(358|585)\\b").containsMatchIn(norm)
        return when {
            norm.contains("307") -> "pack-307"
            norm.contains("333") -> "pack-333"
            norm.contains("358") -> if (isTroop && !isPack) "troop-358" else if (isPack) "pack-358" else null
            norm.contains("585") -> if (isTroop && !isPack) "troop-585" else if (isPack) "pack-585" else null
            else -> null
        }
    }

    fun parseMyScoutingCsvToUnits(
        csvText: String,
        existingUnits: List<FrontierUnit>,
        todayIso: String = LocalDate.now().toString()
    ): MyScoutingCsvImportResultKt {
        val lines = csvText
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .split("\n")
            .map { it.trim() }
            .filter { it.isNotBlank() }

        if (lines.size < 2) {
            return MyScoutingCsvImportResultKt(existingUnits, 0, 0, emptyList())
        }

        var headerIdx = 0
        for (i in 0 until minOf(8, lines.size)) {
            val low = lines[i].lowercase()
            if ((low.contains("unit") || low.contains("organization") || low.contains("position")) &&
                (low.contains("name") || low.contains("member") || low.contains("ypt") || low.contains("trained"))
            ) {
                headerIdx = i
                break
            }
        }

        val headers = splitCsvRow(lines[headerIdx]).map { it.lowercase().trim() }
        fun findCol(vararg patterns: Regex): Int =
            headers.indexOfFirst { h -> patterns.any { rx -> rx.containsMatchIn(h) } }

        val colUnit = findCol(Regex("^unit"), Regex("organization"), Regex("org\\s*name"), Regex("program"))
        val colUnitType = findCol(Regex("unit\\s*type"), Regex("program\\s*type"))
        val colMemberType = findCol(Regex("member\\s*type"), Regex("youth\\s*/?\\s*adult"), Regex("participant"), Regex("^type$"))
        val colAge = findCol(Regex("^age$"))
        val colRole = findCol(Regex("position"), Regex("^role$"), Regex("registration\\s*position"))
        val colFullName = findCol(Regex("full\\s*name"), Regex("member\\s*name"), Regex("leader\\s*name"), Regex("^name$"))
        val colFirst = findCol(Regex("first\\s*name"), Regex("^first$"))
        val colLast = findCol(Regex("last\\s*name"), Regex("^last$"))
        val colYptExp = findCol(Regex("ypt.*exp"), Regex("safeguard.*exp"), Regex("youth\\s*protection.*exp"), Regex("ypt\\s*expiration"))
        val colYptStatus = findCol(Regex("ypt\\s*status"), Regex("ypt\\s*current"), Regex("safeguard.*status"))
        val colTrained = findCol(Regex("position\\s*trained"), Regex("^trained$"), Regex("is\\s*trained"))
        val colWeather = findCol(Regex("hazardous\\s*weather"), Regex("sco[_\\s-]?800"), Regex("weather\\s*trained"))
        val colEmail = findCol(Regex("email"))
        val colPhone = findCol(Regex("phone"), Regex("mobile"), Regex("cell"))
        val colCharterExp = findCol(Regex("charter.*exp"), Regex("unit.*exp"), Regex("renewal\\s*date"))

        val unitMap = LinkedHashMap<String, FrontierUnit>()
        existingUnits.forEach { unitMap[it.id] = it }
        val youthCounts = mutableMapOf<String, Int>()
        val touched = linkedSetOf<String>()
        var adultsCount = 0
        var youthStripped = 0
        val nowIso = Instant.now().toString()

        for (r in (headerIdx + 1) until lines.size) {
            val cols = splitCsvRow(lines[r])
            if (cols.size < 2) continue

            val unitText = listOfNotNull(
                cols.getOrNull(colUnitType)?.takeIf { colUnitType >= 0 && it.isNotBlank() },
                cols.getOrNull(if (colUnit >= 0) colUnit else 0)?.takeIf { it.isNotBlank() }
            ).joinToString(" ")
            val unitId = matchUnitIdFromCsvFields(unitText) ?: continue

            val memberTypeVal = cols.getOrNull(colMemberType)?.takeIf { colMemberType >= 0 }?.lowercase().orEmpty()
            val roleVal = cols.getOrNull(colRole)?.takeIf { colRole >= 0 }?.trim().orEmpty()
            val roleLow = roleVal.lowercase()
            val ageNum = cols.getOrNull(colAge)?.takeIf { colAge >= 0 }?.toIntOrNull()

            val isYouthRow = memberTypeVal.contains("youth") ||
                roleLow == "youth member" ||
                roleLow == "cub scout" ||
                roleLow == "scouts bsa youth" ||
                (ageNum != null && ageNum in 1..17)

            // STRICT ZERO-PII FIREWALL: Discard youth names/emails/phones immediately
            if (isYouthRow) {
                youthStripped += 1
                youthCounts[unitId] = (youthCounts[unitId] ?: 0) + 1
                touched.add(unitId)
                continue
            }

            val rawName = if (colFullName >= 0 && !cols.getOrNull(colFullName).isNullOrBlank()) {
                cols[colFullName].trim()
            } else {
                listOfNotNull(
                    cols.getOrNull(colFirst)?.takeIf { colFirst >= 0 && it.isNotBlank() }?.trim(),
                    cols.getOrNull(colLast)?.takeIf { colLast >= 0 && it.isNotBlank() }?.trim()
                ).joinToString(" ")
            }
            if (rawName.isBlank()) continue

            val curUnit = unitMap[unitId] ?: continue
            val yptExp = if (colYptExp >= 0) normalizeCsvDateToIso(cols.getOrNull(colYptExp).orEmpty()) else ""
            val yptStatusRaw = cols.getOrNull(colYptStatus)?.takeIf { colYptStatus >= 0 }?.lowercase().orEmpty()
            val yptCurrent = when {
                yptExp.isNotBlank() -> yptExp >= todayIso
                yptStatusRaw.isNotBlank() -> yptStatusRaw.contains("yes") || yptStatusRaw.contains("current") || yptStatusRaw.contains("valid")
                else -> true
            }

            val trainedRaw = cols.getOrNull(colTrained)?.takeIf { colTrained >= 0 }?.lowercase().orEmpty()
            val posTrained: Boolean? = if (trainedRaw.isNotBlank()) {
                trainedRaw.contains("yes") || trainedRaw == "y" || trainedRaw.contains("true") || trainedRaw.contains("trained")
            } else null

            val weatherRaw = cols.getOrNull(colWeather)?.takeIf { colWeather >= 0 }?.lowercase().orEmpty()
            val weatherTrained: Boolean? = if (weatherRaw.isNotBlank()) {
                weatherRaw.contains("yes") || weatherRaw == "y" || weatherRaw.contains("current")
            } else null

            val emailVal = cols.getOrNull(colEmail)?.takeIf { colEmail >= 0 }?.trim().orEmpty()
            val phoneVal = cols.getOrNull(colPhone)?.takeIf { colPhone >= 0 }?.trim().orEmpty()
            val charterExp = if (colCharterExp >= 0) normalizeCsvDateToIso(cols.getOrNull(colCharterExp).orEmpty()) else ""

            var nextCorName = curUnit.corName
            if (roleLow.contains("chartered organization rep") || roleLow == "cor" || roleLow.contains("charter rep")) {
                nextCorName = rawName
            }

            val leaders = curUnit.leaders.toMutableList()
            var existingIdx = leaders.indexOfFirst { it.name.trim().equals(rawName, ignoreCase = true) }
            if (existingIdx < 0 && roleVal.isNotBlank()) {
                existingIdx = leaders.indexOfFirst { l ->
                    l.name.isBlank() && (
                        (roleLow.contains("cubmaster") && l.role.lowercase().contains("cubmaster")) ||
                            (roleLow.contains("scoutmaster") && !roleLow.contains("assistant") && l.role.lowercase().contains("scoutmaster")) ||
                            (roleLow.contains("committee chair") && l.role.lowercase().contains("committee chair"))
                        )
                }
            }

            if (existingIdx >= 0) {
                val t = leaders[existingIdx]
                leaders[existingIdx] = t.copy(
                    name = rawName,
                    role = roleVal.ifBlank { t.role },
                    phone = phoneVal.ifBlank { t.phone },
                    email = emailVal.ifBlank { t.email },
                    yptExpiresOn = yptExp.ifBlank { t.yptExpiresOn },
                    yptCurrent = yptCurrent,
                    positionTrained = posTrained ?: t.positionTrained,
                    hazardousWeatherTrained = weatherTrained ?: t.hazardousWeatherTrained
                )
            } else {
                leaders.add(
                    UnitLeader(
                        id = "ldr-$unitId-${System.currentTimeMillis()}-$adultsCount",
                        role = roleVal.ifBlank { "Unit Leader" },
                        name = rawName,
                        contactNote = "Imported from my.scouting CSV",
                        yptCurrent = yptCurrent,
                        positionTrained = posTrained ?: true,
                        hazardousWeatherTrained = weatherTrained ?: false,
                        phone = phoneVal,
                        email = emailVal,
                        yptExpiresOn = yptExp
                    )
                )
            }

            unitMap[unitId] = curUnit.copy(
                leaders = leaders,
                corName = nextCorName,
                charterExpiresOn = charterExp.ifBlank { curUnit.charterExpiresOn },
                updatedAt = nowIso
            )
            touched.add(unitId)
            adultsCount += 1
        }

        youthCounts.forEach { (unitId, cnt) ->
            val cur = unitMap[unitId]
            if (cur != null && cnt > 0) {
                val nextMetrics = if (cur.unitMetrics.size.isBlank()) {
                    cur.unitMetrics.copy(size = cnt.toString())
                } else cur.unitMetrics
                unitMap[unitId] = cur.copy(
                    youthMemberCount = cnt,
                    unitMetrics = nextMetrics,
                    updatedAt = nowIso
                )
            }
        }

        touched.forEach { unitId ->
            val cur = unitMap[unitId] ?: return@forEach
            val named = cur.leaders.filter { it.name.isNotBlank() }
            if (named.isNotEmpty() && cur.unitMetrics.training.isBlank()) {
                val trainedCnt = named.count { it.positionTrained }
                val pct = Math.round((trainedCnt * 100.0) / named.size).toInt()
                unitMap[unitId] = cur.copy(
                    unitMetrics = cur.unitMetrics.copy(training = "$pct%"),
                    updatedAt = nowIso
                )
            }
        }

        return MyScoutingCsvImportResultKt(
            updatedUnits = existingUnits.map { unitMap[it.id] ?: it },
            adultsImportedOrUpdated = adultsCount,
            youthRowsCountedAndStripped = youthStripped,
            unitsTouched = touched.toList()
        )
    }

    // ========================================================================
    // 2. ADULT LEADER OUTREACH DRAFT & FOLLOW-UPS DUE INBOX
    // ========================================================================

    fun buildAdultLeaderCheckInText(
        unit: FrontierUnit,
        leader: UnitLeader,
        commissionerName: String
    ): String {
        val firstName = leader.name.trim().split(Regex("\\s+")).firstOrNull()?.ifBlank { "there" } ?: "there"
        return "Hi $firstName — checking in as your Frontier Unit Commissioner for ${unit.name}. Hope your program week is going smoothly! Let me know if you'd like me to swing by an upcoming meeting or help with anything from District Roundtable. — $commissionerName"
    }

    fun getOpenFollowUpContacts(contacts: List<UnitContactEntry>): List<UnitContactEntry> {
        return contacts
            .filter { it.followUpAction.isNotBlank() && !it.followUpCompleted }
            .sortedBy { it.followUpDueDate.ifBlank { "9999-12-31" } }
    }

    // ========================================================================
    // 3. 60-DAY UNIT RENEWAL & KEY-3 SAFEGUARDING/YPT EXPIRATION RADAR
    // ========================================================================

    data class ExpirationRadarAlertKt(
        val id: String,
        val unitId: String,
        val unitName: String,
        val kind: String,
        val subjectLabel: String,
        val expiresOn: String,
        val daysRemaining: Long,
        val severity: String, // "expired" | "critical-30d" | "warning-60d"
        val reminderText: String,
        val smsPhone: String = ""
    )

    fun computeExpirationRadarAlerts(
        units: List<FrontierUnit>,
        commissionerName: String,
        today: LocalDate = LocalDate.now()
    ): List<ExpirationRadarAlertKt> {
        val alerts = mutableListOf<ExpirationRadarAlertKt>()
        for (unit in units) {
            if (unit.charterExpiresOn.isNotBlank()) {
                val parsed = runCatching { LocalDate.parse(unit.charterExpiresOn.trim()) }.getOrNull()
                if (parsed != null) {
                    val days = ChronoUnit.DAYS.between(today, parsed)
                    if (days <= 60L) {
                        val sev = when {
                            days < 0L -> "expired"
                            days <= 30L -> "critical-30d"
                            else -> "warning-60d"
                        }
                        val statusPhrase = if (days < 0L) "${-days} days past due" else "$days days out"
                        alerts.add(
                            ExpirationRadarAlertKt(
                                id = "exp-unit-${unit.id}",
                                unitId = unit.id,
                                unitName = unit.name,
                                kind = "Unit Renewal",
                                subjectLabel = "${unit.name} Charter / Unit Renewal",
                                expiresOn = unit.charterExpiresOn.trim(),
                                daysRemaining = days,
                                severity = sev,
                                reminderText = "Hi ${unit.name} Key-3 — friendly heads-up that ${unit.name}'s unit renewal target (${unit.charterExpiresOn.trim()}) is $statusPhrase. With 2027 zero-grace-period rules in effect, let me know if I can help review your my.scouting renewal queue! — $commissionerName"
                            )
                        )
                    }
                }
            }

            for (ldr in unit.leaders) {
                if (ldr.name.isBlank() || ldr.yptExpiresOn.isBlank()) continue
                val parsed = runCatching { LocalDate.parse(ldr.yptExpiresOn.trim()) }.getOrNull() ?: continue
                val days = ChronoUnit.DAYS.between(today, parsed)
                if (days <= 60L) {
                    val sev = when {
                        days < 0L -> "expired"
                        days <= 30L -> "critical-30d"
                        else -> "warning-60d"
                    }
                    val first = ldr.name.trim().split(Regex("\\s+")).firstOrNull() ?: ldr.name.trim()
                    val statusPhrase = if (days < 0L) "expired on ${ldr.yptExpiresOn.trim()}" else "comes due on ${ldr.yptExpiresOn.trim()} ($days days)"
                    alerts.add(
                        ExpirationRadarAlertKt(
                            id = "exp-ypt-${unit.id}-${ldr.id}",
                            unitId = unit.id,
                            unitName = unit.name,
                            kind = "Adult SAFEguarding/YPT",
                            subjectLabel = "${ldr.name.trim()} (${ldr.role})",
                            expiresOn = ldr.yptExpiresOn.trim(),
                            daysRemaining = days,
                            severity = sev,
                            reminderText = "Hi $first — quick heads-up that your Scouting America SAFEguarding / YPT certification for ${unit.name} $statusPhrase. Renewing early at my.scouting.org keeps your active adult registration uninterrupted! — $commissionerName",
                            smsPhone = ldr.phone
                        )
                    )
                }
            }
        }
        return alerts.sortedBy { it.daysRemaining }
    }

    // ========================================================================
    // 4. ROUNDTABLE UNIT ROLL-CALL BATCH LOGGER & DE ACTION QUEUE
    // ========================================================================

    fun buildRoundtableRollCallContacts(
        units: List<FrontierUnit>,
        attendingUnitIds: List<String>,
        existingContacts: List<UnitContactEntry>,
        meetingDateIso: String,
        workshopTopic: String
    ): List<UnitContactEntry> {
        val dateStr = if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(meetingDateIso.trim())) {
            meetingDateIso.trim()
        } else {
            LocalDate.now().toString()
        }
        val nowIso = Instant.now().toString()
        val out = mutableListOf<UnitContactEntry>()

        for (unitId in attendingUnitIds) {
            val unit = units.find { it.id == unitId } ?: continue
            val exists = existingContacts.any {
                it.unitId == unitId && it.contactDate == dateStr && it.contactFormat == "District Event"
            }
            if (exists) continue
            val namedKey3 = unit.leaders.map { it.name.trim() }.filter { it.isNotBlank() }.take(2).joinToString(", ")
            out.add(
                UnitContactEntry(
                    id = "cnt-rt-$unitId-$dateStr",
                    unitId = unit.id,
                    unitName = unit.name,
                    contactDate = dateStr,
                    contactFormat = "District Event",
                    leadersSpokenWith = namedKey3.ifBlank { "${unit.name} Roundtable Representative" },
                    strengthsObserved = "Unit represented at Frontier District 2nd Wednesday Roundtable (${workshopTopic.ifBlank { "Monthly Program Breakout" }}).",
                    collaborativeGoals = "Shared Frontier District program announcements, seasonal activity dates, and 2027 renewal/policy updates.",
                    followUpAction = "",
                    followUpDueDate = "",
                    syncedToMyScouting = false,
                    createdAt = nowIso,
                    updatedAt = nowIso,
                    followUpCompleted = false
                )
            )
        }
        return out
    }

    fun formatDeActionQueueText(
        items: List<DistrictDeActionItemKt>,
        attendingUnitNames: List<String>,
        meetingDateLabel: String
    ): String {
        val openItems = items.filter { !it.resolved }
        val resolvedItems = items.filter { it.resolved }
        return buildString {
            appendLine("FRONTIER DISTRICT ROUNDTABLE — UNIT ROLL-CALL & DE ACTION QUEUE")
            appendLine("Meeting: ${meetingDateLabel.ifBlank { "2nd Wednesday Roundtable" }} • Prepared for Andy Rimby & Abby Wertman")
            appendLine("Assigned Units Represented (${attendingUnitNames.size}/6): ${if (attendingUnitNames.isNotEmpty()) attendingUnitNames.joinToString(", ") else "None checked in yet"}")
            appendLine()
            appendLine("OPEN COUNCIL / DISTRICT FOLLOW-UPS (${openItems.size}):")
            if (openItems.isEmpty()) {
                appendLine("• No open action items queued.")
            } else {
                openItems.forEachIndexed { idx, it ->
                    appendLine("${idx + 1}. [${it.unitLabel}] ${it.question}")
                }
            }
            if (resolvedItems.isNotEmpty()) {
                appendLine()
                appendLine("RESOLVED TONIGHT (${resolvedItems.size}):")
                resolvedItems.forEach { appendLine("✓ [${it.unitLabel}] ${it.question}") }
            }
        }.trim()
    }

    // ========================================================================
    // 5. EVENT RADIO NET & EARLY 2027 SHORT-TERM CAMP PRE-FLIGHT
    // ========================================================================

    data class ShortTermPreFlightDef(val id: String, val label: String, val citation: String)

    val SHORT_TERM_CAMP_PREFLIGHT_ITEMS = listOf(
        ShortTermPreFlightDef("stc-admin", "Certified Short-Term Camp Administrator (STCA) assigned for council/district overnight (1–3 nights)", "Early 2027 GTSS — 5-Year STCA Certificate Rule"),
        ShortTermPreFlightDef("stc-twodeep", "Activity-wide 21+ two-deep registered leadership verified (excl. MBC-only Code 42)", "Early 2027 GTSS — Leadership Requirements"),
        ShortTermPreFlightDef("stc-female", "Registered 21+ female adult leader scheduled if female youth attend overnight", "Early 2027 GTSS — Overnight Female Adult Rule"),
        ShortTermPreFlightDef("stc-medical", "Designated Event Health Officer, First-Aid Triage Tent & locked AHMR Parts A/B binder procedure", "GTSS Medical & Health Record Safeguards"),
        ShortTermPreFlightDef("stc-weather", "SCO_800 Hazardous Weather current + 30-minute lightning/warming-shelter plan briefed", "GTSS Hazardous Weather & Cold-Weather Safety"),
        ShortTermPreFlightDef("stc-prohibited", "Prohibited items check: Zero e-scooters, e-bikes, unauthorized fuels, or unsafe sleds", "Early 2027 GTSS — Prohibited Activities"),
        ShortTermPreFlightDef("stc-facility", "Reservation / Host Facility permit, parking flow & HMC emergency contacts posted at HQ", "Hawk Mountain Council District Operations")
    )

    fun formatRadioAndPreFlightBrief(
        channels: List<EventRadioChannelSlotKt>,
        shortTermChecks: Map<String, Boolean>,
        eventTitle: String
    ): String {
        val ready = SHORT_TERM_CAMP_PREFLIGHT_ITEMS.count { shortTermChecks[it.id] == true }
        return buildString {
            appendLine("FRONTIER DISTRICT EVENT — RADIO NET & 2027 GTSS PRE-FLIGHT BRIEF")
            appendLine("Event: ${eventTitle.ifBlank { "Frontier District Field Event" }}")
            appendLine("GTSS Pre-Flight Readiness: $ready/${SHORT_TERM_CAMP_PREFLIGHT_ITEMS.size} Verified")
            appendLine()
            appendLine("FRS / GMRS RADIO CHANNEL PLAN:")
            channels.forEach { c ->
                appendLine("• ${c.channelLabel}: ${c.assignment} — Lead: ${c.leadAdult.ifBlank { "TBD" }} [${if (c.checkedIn) "ON NET" else "Pending"}]")
            }
            appendLine()
            appendLine("2027 GTSS & SHORT-TERM CAMP CHECKLIST:")
            SHORT_TERM_CAMP_PREFLIGHT_ITEMS.forEach { item ->
                appendLine("${if (shortTermChecks[item.id] == true) "[✓]" else "[ ]"} ${item.label}")
            }
        }.trim()
    }

    // ========================================================================
    // 6. FUNDRAISER CASH BOX, WALK-UP POS & TREASURER RECONCILIATION
    // ========================================================================

    data class CashBoxSummaryKt(
        val extraDozensRemaining: Int,
        val extraBagsRemaining: Int,
        val walkUpComputedSales: Int,
        val expectedCashInBox: Int,
        val grossSalesCollected: Int,
        val netTreasurerDeposit: Int
    )

    fun computeFundraiserCashBoxSummary(box: FundraiserCashBoxStateKt): CashBoxSummaryKt {
        val dozLeft = maxOf(0, box.extraDozensLoaded - box.extraDozensSold)
        val bagLeft = maxOf(0, box.extraBagsLoaded - box.extraBagsSold)
        val walkUp = box.extraDozensSold * box.donutPricePerDozen + box.extraBagsSold * box.coffeePricePerBag
        val expectedCash = box.startingFloatDollars + box.cashCollectedDollars - box.supplyReceiptsDollars
        val gross = box.cashCollectedDollars + box.digitalVenmoChecksDollars
        val netDeposit = gross - box.supplyReceiptsDollars
        return CashBoxSummaryKt(dozLeft, bagLeft, walkUp, expectedCash, gross, netDeposit)
    }

    fun formatTreasurerReconciliationText(
        box: FundraiserCashBoxStateKt,
        campaignTitle: String
    ): String {
        val s = computeFundraiserCashBoxSummary(box)
        return buildString {
            appendLine("TROOP 377 SPECIAL EVENTS — TREASURER CASH BOX & POS RECONCILIATION")
            appendLine("Campaign: $campaignTitle")
            appendLine("Generated: ${LocalDate.now()}")
            appendLine()
            appendLine("EXTRA WALK-UP INVENTORY:")
            appendLine("• Extra Donut Dozens ($${box.donutPricePerDozen}/doz): ${box.extraDozensSold} sold / ${box.extraDozensLoaded} loaded (${s.extraDozensRemaining} left)")
            appendLine("• Extra Giving Bean Bags ($${box.coffeePricePerBag}/bag): ${box.extraBagsSold} sold / ${box.extraBagsLoaded} loaded (${s.extraBagsRemaining} left)")
            appendLine("• Walk-Up Unit Sales Value: $${s.walkUpComputedSales}")
            appendLine()
            appendLine("CASH BOX & DEPOSIT LEDGER:")
            appendLine("• Starting Cash Float: $${box.startingFloatDollars}")
            appendLine("• Cash Collected: $${box.cashCollectedDollars}")
            appendLine("• Checks / Venmo / Digital Collected: $${box.digitalVenmoChecksDollars}")
            appendLine("• Out-of-Pocket Supply Receipts Paid from Cash: -$${box.supplyReceiptsDollars}")
            appendLine("• Expected Physical Cash in Box (incl. Float): $${s.expectedCashInBox}")
            appendLine("• NET TROOP 377 TREASURER DEPOSIT (Excl. Starting Float): $${s.netTreasurerDeposit}")
            if (box.treasurerNote.isNotBlank()) {
                appendLine()
                appendLine("Notes: ${box.treasurerNote.trim()}")
            }
        }.trim()
    }

    // ========================================================================
    // 7. PATROL CAMPOUT MENU, ALLERGY MATRIX (NO PII) & GROCERY BUILDER
    // ========================================================================

    val PATROL_DIETARY_FLAGS = listOf(
        "Peanut-Free", "Tree-Nut-Free", "Gluten-Free", "Dairy-Free", "Vegetarian", "Pork-Free"
    )

    val COMMISSARY_AISLES = listOf(
        "Produce", "Cooler & Protein", "Dry Goods", "Camp Fuel & Paper"
    )

    fun formatCommissaryShoppingText(
        commissary: PatrolCommissaryStateKt,
        outingName: String
    ): String {
        val flagLines = commissary.patrolDietaryFlags
            .filter { it.value.isNotEmpty() }
            .map { (patrol, flags) -> "• $patrol: ${flags.joinToString(", ")}" }

        return buildString {
            appendLine("TROOP 377 GRUBMASTER MENU & AISLE-SORTED COMMISSARY SHEET")
            appendLine("Outing: ${outingName.ifBlank { "Troop 377 Campout" }} (Zero Youth PII — Patrol-Level Only)")
            appendLine("Food Safety Pre-Flight: 3-Tub Hot Sanitize [${if (commissary.threeTubSanitizeReady) "READY" else "CHECK"}] • <40°F Cooler Ice [${if (commissary.coldChainUnder40Ready) "READY" else "CHECK"}]")
            appendLine()
            appendLine("WEEKEND MEAL PLAN:")
            commissary.meals.forEach { m ->
                appendLine("• ${m.mealLabel} (${m.leadPatrol}): ${m.menuPlan.ifBlank { "Menu TBD" }}")
            }
            appendLine()
            appendLine("PATROL DIETARY & ALLERGY FLAGS:")
            if (flagLines.isEmpty()) {
                appendLine("• None flagged on current patrol roster.")
            } else {
                flagLines.forEach { appendLine(it) }
            }
            COMMISSARY_AISLES.forEach { aisle ->
                appendLine()
                appendLine("${aisle.uppercase()}:")
                val items = commissary.groceryItems.filter { it.aisle == aisle }
                if (items.isEmpty()) {
                    appendLine("  (No items added)")
                } else {
                    items.forEach { g ->
                        val qty = if (g.quantityNote.isNotBlank()) " (${g.quantityNote})" else ""
                        appendLine("  ${if (g.checked) "[✓]" else "[ ]"} ${g.itemLabel}$qty")
                    }
                }
            }
        }.trim()
    }

    // ========================================================================
    // 8. ASM SCOUTMASTER CONFERENCE & BOR PROMPT DECK (EPHEMERAL / ZERO PII)
    // ========================================================================

    data class AsmRankConferenceGuideKt(
        val rank: String,
        val gtaFocus: String,
        val grandfathering2027Note: String,
        val conferencePrompts: List<String>,
        val borPrepPrompts: List<String>
    )

    val ASM_RANK_CONFERENCE_DECK = listOf(
        AsmRankConferenceGuideKt(
            rank = "Scout",
            gtaFocus = "Welcome, patrol belonging, Scout Oath/Law meaning & youth-led troop basics.",
            grandfathering2027Note = "GTA 7.0.4.3: Verify whether rank work began before Jan 1, 2027 or under 2027 requirements.",
            conferencePrompts = listOf(
                "Which Patrol did you join, and what has been your favorite part of your first troop meetings or campout?",
                "In your own words, what does 'On my honor I will do my best' mean at home or school?",
                "Who in your Patrol (PL, Troop Guide, or buddy) can you go to when you have a question on a campout?"
            ),
            borPrepPrompts = listOf(
                "Note: Scout rank requires a Scoutmaster Conference only (no Board of Review; Eagle Palms also do not require a BOR)."
            )
        ),
        AsmRankConferenceGuideKt(
            rank = "Tenderfoot",
            gtaFocus = "First campouts, buddy system, Patrol spirit, physical fitness growth & basic trail care.",
            grandfathering2027Note = "GTA 8.0.1.2: Conference is a supportive growth conversation — never a retest of signed-off skills.",
            conferencePrompts = listOf(
                "Tell me about a campout meal or tent setup where your Patrol had to solve a surprise problem together.",
                "Which point of the Scout Law was tested the most on your recent campout?",
                "What personal fitness or outdoor goal are you excited to tackle next toward Second Class?"
            ),
            borPrepPrompts = listOf(
                "How has camping with a Patrol felt different from what you expected when you joined?",
                "Share one Good Turn you did recently without being asked."
            )
        ),
        AsmRankConferenceGuideKt(
            rank = "Second Class",
            gtaFocus = "Navigation, fire/stove safety, outdoor self-reliance & helping newer Scouts.",
            grandfathering2027Note = "If Scout began Second Class prior to Jan 1, 2027, they may finish under the requirements in effect when started.",
            conferencePrompts = listOf(
                "Now that you have several campouts under your belt, how do you help younger Scouts feel welcome in your Patrol?",
                "What was the most rewarding outdoor skill (map & compass, cooking, or first aid) you practiced on this rank?",
                "Where would you like to see our PLC take Troop 377 on an upcoming weekend trip?"
            ),
            borPrepPrompts = listOf(
                "Describe a time when the Buddy System or SAFE scouting rules kept an activity smooth and safe.",
                "If you could teach one trail skill to a brand-new Arrow of Light crossover, which would you pick?"
            )
        ),
        AsmRankConferenceGuideKt(
            rank = "First Class",
            gtaFocus = "Full trail self-sufficiency, Patrol Method ownership & transition into servant leadership.",
            grandfathering2027Note = "Confirm active registration currency (post-Dec 31, 2026 zero-grace-period rule) before BOR scheduling.",
            conferencePrompts = listOf(
                "Reaching First Class means you can take care of yourself and help others in the outdoors — when did you first feel confident on the trail?",
                "Which Troop Position of Responsibility interests you next for Star rank, and what would you like to accomplish in it?",
                "How does your Patrol handle disagreements when everyone is tired or cold on Sunday morning?"
            ),
            borPrepPrompts = listOf(
                "What does 'Be Prepared' look like in your life outside of Scouting?",
                "What is one thing Troop 377 does really well, and one thing our youth leaders could improve?"
            )
        ),
        AsmRankConferenceGuideKt(
            rank = "Star",
            gtaFocus = "First Position of Responsibility reflection, service mindset & mentoring First Class trail Scouts.",
            grandfathering2027Note = "GTA 4.2.3.4: Evaluate that the Scout held the Position of Responsibility and was coached during tenure.",
            conferencePrompts = listOf(
                "Looking back at your Position of Responsibility, what worked well and what would you do differently next term?",
                "Tell me about the service hours you completed — what impact did that project have on the community or camp?",
                "How are you helping newer Scouts in Troop 377 advance toward First Class?"
            ),
            borPrepPrompts = listOf(
                "What did you learn about leading peers versus simply doing a job yourself?",
                "Which points of the Scout Law matter most in a good Patrol Leader or SPL?"
            )
        ),
        AsmRankConferenceGuideKt(
            rank = "Life",
            gtaFocus = "EDGE teaching, deeper Troop leadership, Heart-sign resilience & framing the Eagle journey.",
            grandfathering2027Note = "Remind Scout that Eagle Project proposal approval must occur before starting project work (GTA 9.0.2.0).",
            conferencePrompts = listOf(
                "Teaching a skill using EDGE often teaches the instructor as much as the learner — how did your EDGE session go?",
                "Life rank wears the heart patch: what keeps you motivated in Scouting as school, sports, and life get busier?",
                "Have you started noticing community organizations or beneficiaries you might explore for an Eagle Scout Service Project?"
            ),
            borPrepPrompts = listOf(
                "How has your understanding of the Scout Oath changed between Tenderfoot and Life?",
                "What legacy do you want your age group of older Scouts to set for Troop 377?"
            )
        ),
        AsmRankConferenceGuideKt(
            rank = "Eagle",
            gtaFocus = "Life purpose, Eagle Service Project leadership reflection, gratitude & continuing service.",
            grandfathering2027Note = "Verify my.scouting Member ID match, exact requirement dates, and Council Eagle application verification steps.",
            conferencePrompts = listOf(
                "During your Eagle Service Project, what was the toughest leadership pivot you had to make on work day?",
                "Who are the mentors, family members, or fellow Scouts who helped you reach this milestone?",
                "How do you plan to stay connected or give back as an older youth leader or young adult Scouter?"
            ),
            borPrepPrompts = listOf(
                "How did planning and leading volunteers on your Eagle Project stretch your communication skills?",
                "What single experience in Troop 377 shaped you the most?"
            )
        )
    )

    // ========================================================================
    // 9. HMSR OFFLINE CAMP BELL SCHEDULE & CAMPUS COMPASS BEARINGS
    // ========================================================================

    data class HmsrCampusLandmarkKt(
        val id: String,
        val name: String,
        val areaTag: String,
        val lat: Double,
        val lon: Double
    )

    val HMSR_CAMPUS_LANDMARKS = listOf(
        HmsrCampusLandmarkKt("hmsr-parade", "Parade Field & Campmaster HQ", "Central Campus", 40.6350, -76.0280),
        HmsrCampusLandmarkKt("hmsr-health", "HMSR Health Lodge & First Aid", "Medical / Admin", 40.6357, -76.0271),
        HmsrCampusLandmarkKt("hmsr-dining", "Main Dining Hall & Commissary", "Central Campus", 40.6344, -76.0287),
        HmsrCampusLandmarkKt("hmsr-trading", "Trading Post & Quartermaster", "Central Campus", 40.6348, -76.0294),
        HmsrCampusLandmarkKt("hmsr-aquatics", "Pool & Aquatics Program Area", "Waterfront / Pool", 40.6336, -76.0268),
        HmsrCampusLandmarkKt("hmsr-ranges", "Shooting Sports & Archery Ranges", "East Ridge", 40.6368, -76.0249),
        HmsrCampusLandmarkKt("hmsr-oa-ring", "Order of the Arrow Council Ring", "Woods Amphitheater", 40.6376, -76.0305)
    )

    private val CARDINALS_16 = listOf(
        "N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE",
        "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW"
    )

    data class CompassBearingResultKt(
        val distanceYards: Int,
        val distanceLabel: String,
        val bearingDeg: Int,
        val cardinal: String
    )

    fun computeCompassBearingAndDistance(
        fromLat: Double,
        fromLon: Double,
        toLat: Double,
        toLon: Double
    ): CompassBearingResultKt {
        val phi1 = Math.toRadians(fromLat)
        val phi2 = Math.toRadians(toLat)
        val dPhi = Math.toRadians(toLat - fromLat)
        val dLam = Math.toRadians(toLon - fromLon)
        val rMeters = 6371000.0

        val a = sin(dPhi / 2) * sin(dPhi / 2) +
            cos(phi1) * cos(phi2) * sin(dLam / 2) * sin(dLam / 2)
        val meters = rMeters * 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
        val yards = (meters * 1.09361).roundToInt()

        val y = sin(dLam) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLam)
        val deg = ((Math.toDegrees(atan2(y, x)) + 360.0) % 360.0).roundToInt() % 360
        val cardinal = CARDINALS_16[((deg / 22.5).roundToInt()) % 16]
        val miles = meters / 1609.344
        val label = if (yards < 880) "$yards yd" else String.format("%.2f mi", miles)

        return CompassBearingResultKt(yards, label, deg, cardinal)
    }

    private fun parseTime24ToMin(t: String): Int {
        val parts = t.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return (h * 60 + m).coerceIn(0, 1439)
    }

    data class ActiveBellStatusKt(
        val currentBell: HmsrBellSlotKt?,
        val nextBell: HmsrBellSlotKt?,
        val minutesUntilNext: Int
    )

    fun evaluateActiveHmsrBell(
        bells: List<HmsrBellSlotKt>,
        nowTime: LocalTime = LocalTime.now()
    ): ActiveBellStatusKt {
        if (bells.isEmpty()) return ActiveBellStatusKt(null, null, 0)
        val sorted = bells.sortedBy { parseTime24ToMin(it.time24) }
        val nowMin = nowTime.hour * 60 + nowTime.minute

        var current: HmsrBellSlotKt? = sorted.last()
        var next: HmsrBellSlotKt = sorted.first()
        var until = 1440 - nowMin + parseTime24ToMin(sorted.first().time24)

        for (slot in sorted) {
            val sm = parseTime24ToMin(slot.time24)
            if (sm <= nowMin) {
                current = slot
            } else {
                next = slot
                until = sm - nowMin
                break
            }
        }
        return ActiveBellStatusKt(current, next, until)
    }

    // ========================================================================
    // 10. COURT OF HONOR & BLUE-AND-GOLD / CROSSOVER CEREMONY BUILDER
    // ========================================================================

    val CEREMONY_GEAR_CHECKLIST = listOf(
        "cg-flags" to "U.S. Flag, Troop/Pack Flag, Stands & Color Guard Sashes",
        "cg-candles" to "Scout Oath/Law Candle Log or LED Ceremonial Lanterns",
        "cg-packets" to "Rank Patches, Pocket Cards & Parent Pins Sorted by Patrol (Zero PII Posted)",
        "cg-bridge" to "Crossover Wooden Bridge / Troop Neckerchiefs & Slides (if Bridging)",
        "cg-programs" to "Printed 1-Page Ceremony Run-of-Show & Refreshment Table Setup"
    )

    fun defaultCeremonySlotsFor(type: String): List<CeremonySlotKt> {
        return if (type == "Blue & Gold / Crossover") {
            listOf(
                CeremonySlotKt("cer-1", "Color Guard Opening, Pledge & Scout Oath/Law", "AOL Den & Welcoming Troop", 5),
                CeremonySlotKt("cer-2", "Cubmaster Welcome & Year-in-Review Highlights", "Cubmaster & Committee Chair", 7),
                CeremonySlotKt("cer-3", "Arrow of Light Recognition & Parent Pinning", "AOL Den Leader", 10),
                CeremonySlotKt("cer-4", "Bridging Ceremony & Troop Neckerchief Welcome", "Troop SPL & Scoutmaster", 12),
                CeremonySlotKt("cer-5", "Commissioner Congratulations & Retiring Colors", "Unit Commissioner & Color Guard", 5)
            )
        } else {
            listOf(
                CeremonySlotKt("cer-1", "Color Guard Opening, Scout Oath & Law Candle Lighting", "SPL & Color Guard Patrol", 6),
                CeremonySlotKt("cer-2", "Scout, Tenderfoot, Second Class & First Class Recognitions", "SPL & ASMs", 12),
                CeremonySlotKt("cer-3", "Star, Life & Special Outdoor Award Presentations", "Scoutmaster & Committee", 10),
                CeremonySlotKt("cer-4", "Upcoming Campouts, Fundraiser & 2027 HMSR Preview", "Special Events Chair & PLC", 7),
                CeremonySlotKt("cer-5", "Scoutmaster Minute, Retiring Colors & Fellowship", "Scoutmaster / ASM & Color Guard", 6)
            )
        }
    }

    fun formatCeremonyProgramText(ceremony: CeremonyProgramStateKt): String {
        val totalMin = ceremony.slots.sumOf { it.minutes }
        val gearReady = CEREMONY_GEAR_CHECKLIST.count { ceremony.checkedGearIds[it.first] == true }
        return buildString {
            appendLine("${ceremony.ceremonyTitle.uppercase()} (${ceremony.ceremonyType.uppercase()})")
            appendLine("Estimated Runtime: ~${totalMin} Minutes • Table & Flag Prep: $gearReady/${CEREMONY_GEAR_CHECKLIST.size} Ready")
            appendLine("(Role & Patrol Run-of-Show — Zero Youth PII Stored)")
            appendLine()
            appendLine("ORDER OF CEREMONY:")
            ceremony.slots.forEachIndexed { idx, s ->
                appendLine("${idx + 1}. ${s.title} (${s.minutes}m) — Lead: ${s.presenterRole}")
            }
            appendLine()
            appendLine("CEREMONIAL EQUIPMENT & STAGING:")
            CEREMONY_GEAR_CHECKLIST.forEach { (id, label) ->
                appendLine("${if (ceremony.checkedGearIds[id] == true) "[✓]" else "[ ]"} $label")
            }
        }.trim()
    }
}
