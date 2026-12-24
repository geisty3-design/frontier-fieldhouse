package com.chadgeist.frontierfieldhouse.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.chadgeist.frontierfieldhouse.data.FieldhouseSeedAndCodec
import com.chadgeist.frontierfieldhouse.model.FieldhouseDomainLogic
import com.chadgeist.frontierfieldhouse.model.FieldhouseState
import com.chadgeist.frontierfieldhouse.model.FrontierUnit
import com.chadgeist.frontierfieldhouse.model.HmsrTacticalStationPinKt
import com.chadgeist.frontierfieldhouse.model.UnitCutoverChecksKt
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

/**
 * Frontier Fieldhouse v3.9.0 Flagship Architectural Suite (Native Android / Kotlin):
 *  1. Hands-Free "Drive-Home Voice Debrief" -> Auto-Parsed my.scouting Contact Draft
 *  2. Commissioner Early-Warning & Unit Momentum Forecasting Engine (0..100)
 *  3. Offline HMSR Campus & Klondike Station Tactical Vector Map + QR Pin Sync
 *  4. Cross-App Pixel Ecosystem Bridge (Frontier Activities Hub & Geist Command Center)
 *  5. 1-Tap Zero-Login Mobile HTML "Crew & Key-3 Visual Briefs" (Zero Private Notes / Zero Youth PII)
 *  6. Role-Separated Committee-Night Packet Builder (6:15 PM DC Huddle vs Troop 377 Committee Night)
 */
object FieldhouseV390FlagshipLogic {

    // ========================================================================
    // SIBLING APP ECOSYSTEM CONSTANTS (VERIFIED FROM GEISTY3-DESIGN REPOS)
    // ========================================================================

    const val FRONTIER_ACTIVITIES_PACKAGE = "com.chadgeist.frontieractivities"
    const val FRONTIER_ACTIVITIES_WEB_URL = "https://geisty3-design.github.io/frontier-activities-hub/"

    const val GEIST_COMMAND_CENTER_PACKAGE = "com.geist.commandcenter"
    const val GEIST_COMMAND_CENTER_WEB_URL = "https://geisty3-design.github.io/geist-command-center/"

    fun isSiblingAppInstalled(context: Context, packageName: String): Boolean {
        return runCatching {
            context.packageManager.getLaunchIntentForPackage(packageName) != null
        }.getOrDefault(false)
    }

    fun launchSiblingAppOrWeb(
        context: Context,
        packageName: String,
        fallbackWebUrl: String,
        handoffPacket: String? = null
    ) {
        val launchIntent = runCatching {
            context.packageManager.getLaunchIntentForPackage(packageName)
        }.getOrNull()

        if (launchIntent != null) {
            if (!handoffPacket.isNullOrBlank()) {
                launchIntent.putExtra(Intent.EXTRA_TEXT, handoffPacket)
                launchIntent.putExtra("ffh_ecosystem_packet", handoffPacket)
            }
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching {
                context.startActivity(launchIntent)
                return
            }
        }

        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(fallbackWebUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }

    // ========================================================================
    // 1. OFFLINE HMSR CAMPUS & KLONDIKE TACTICAL VECTOR MAP
    // ========================================================================

    const val HMSR_MIN_LAT = 40.6318
    const val HMSR_MAX_LAT = 40.6406
    const val HMSR_MIN_LON = -76.0326
    const val HMSR_MAX_LON = -76.0218

    data class HmsrFixedLandmarkKt(
        val id: String,
        val code: String,
        val label: String,
        val lat: Double,
        val lon: Double,
        val kind: String // "hq" | "medical" | "dining" | "water" | "trail"
    )

    data class HmsrProjectedPointKt(
        val xPct: Float, // 6f..94f
        val yPct: Float, // 8f..92f
        val insideBounds: Boolean
    )

    val HMSR_FIXED_LANDMARKS: List<HmsrFixedLandmarkKt> = listOf(
        HmsrFixedLandmarkKt("lm-parade", "HQ", "Campmaster HQ & Parade Field", 40.6350, -76.0280, "hq"),
        HmsrFixedLandmarkKt("lm-health", "MED", "Health Lodge & Triage Warming Station", 40.6356, -76.0268, "medical"),
        HmsrFixedLandmarkKt("lm-dining", "DH", "Main Dining Hall & Hot Broth Commissary", 40.6363, -76.0274, "dining"),
        HmsrFixedLandmarkKt("lm-lake", "LAKE", "HMSR Waterfront & Ice Rescue Overlook", 40.6338, -76.0258, "water"),
        HmsrFixedLandmarkKt("lm-parking", "GATE", "Main Gate & Sled Trailer Staging", 40.6331, -76.0302, "trail")
    )

    fun projectHmsrLatLonToCanvas(lat: Double, lon: Double): HmsrProjectedPointKt {
        val rawX = ((lon - HMSR_MIN_LON) / (HMSR_MAX_LON - HMSR_MIN_LON)) * 100.0
        val rawY = ((HMSR_MAX_LAT - lat) / (HMSR_MAX_LAT - HMSR_MIN_LAT)) * 100.0
        val inside = rawX in -5.0..105.0 && rawY in -5.0..105.0
        val xClamped = (((rawX * 10.0).roundToInt()) / 10.0f).coerceIn(6f, 94f)
        val yClamped = (((rawY * 10.0).roundToInt()) / 10.0f).coerceIn(8f, 92f)
        return HmsrProjectedPointKt(xPct = xClamped, yPct = yClamped, insideBounds = inside)
    }

    fun cycleHmsrStationStatus(status: String): String {
        return when (status) {
            "Open" -> "Active Patrol"
            "Active Patrol" -> "Warming Tent"
            "Warming Tent" -> "Hold"
            else -> "Open"
        }
    }

    fun encodeHmsrMapPinsQr(pins: List<HmsrTacticalStationPinKt>): String {
        val rows = pins.take(8).joinToString(";") { p ->
            val cleanTitle = p.title.replace(Regex("[|;,\\n]"), " ").trim().take(28)
            "%s,%s,%.4f,%.4f,%s,%d,%d".format(
                java.util.Locale.US,
                p.code,
                cleanTitle,
                p.lat,
                p.lon,
                p.status,
                if (p.hasWarmingTent) 1 else 0,
                p.patrolQueueCount
            )
        }
        return "FFH1|HMSRMAP|$rows"
    }

    fun parseScannedHmsrMapPinsQr(raw: String): List<HmsrTacticalStationPinKt>? {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("FFH1|HMSRMAP|")) return null
        val rowsPart = trimmed.removePrefix("FFH1|HMSRMAP|")
        val pins = rowsPart.split(";").mapIndexedNotNull { idx, row ->
            val cols = row.split(",")
            if (cols.size < 7) return@mapIndexedNotNull null
            val code = cols[0].trim().ifBlank { "ST-${idx + 1}" }
            val title = cols[1].trim().ifBlank { "Klondike Station ${idx + 1}" }
            val lat = cols[2].trim().toDoubleOrNull() ?: return@mapIndexedNotNull null
            val lon = cols[3].trim().toDoubleOrNull() ?: return@mapIndexedNotNull null
            val status = cols[4].trim().ifBlank { "Open" }
            val warm = cols[5].trim() == "1"
            val queue = maxOf(0, cols[6].trim().toIntOrNull() ?: 0)
            HmsrTacticalStationPinKt(
                id = "pin-${code.lowercase().replace(Regex("[^a-z0-9]"), "")}",
                code = code,
                title = title,
                lat = lat,
                lon = lon,
                status = status,
                hasWarmingTent = warm,
                patrolQueueCount = queue
            )
        }
        return pins.takeIf { it.isNotEmpty() }
    }

    // ========================================================================
    // 2. HANDS-FREE "DRIVE-HOME VOICE DEBRIEF" -> STRUCTURED MY.SCOUTING DRAFT
    // ========================================================================

    data class ParsedVoiceDebriefDraftKt(
        val unitTarget: String, // e.g. "pack-358", "paired-358", "troop-585"
        val unitDisplayLabel: String,
        val contactFormat: String,
        val leadersSpokenWith: String,
        val strengthsObserved: String,
        val collaborativeGoals: String,
        val followUpAction: String,
        val followUpDueDate: String
    )

    fun parseVoiceDebriefToContactDraft(
        transcript: String,
        units: List<FrontierUnit>,
        defaultUnitId: String = "pack-358",
        todayIso: String = LocalDate.now().toString()
    ): ParsedVoiceDebriefDraftKt {
        val clean = transcript.replace(Regex("\\s+"), " ").trim()
        val lower = clean.lowercase()
        val baseDate = runCatching { LocalDate.parse(todayIso) }.getOrElse { LocalDate.now() }

        // 1. Detect Unit or Paired 358 / 585 Visit
        var unitTarget = defaultUnitId
        var unitDisplayLabel = units.firstOrNull { it.id == defaultUnitId }?.name ?: "Pack 358"

        val mentionsPack = Regex("\\bpack\\b").containsMatchIn(lower)
        val mentionsTroop = Regex("\\btroop\\b").containsMatchIn(lower)
        val mentionsBoth = Regex("\\b(both|paired|pack and troop|troop and pack)\\b").containsMatchIn(lower)

        when {
            Regex("\\b358\\b").containsMatchIn(lower) -> {
                if ((mentionsPack && mentionsTroop) || mentionsBoth) {
                    unitTarget = "paired-358"
                    unitDisplayLabel = "Pack 358 + Troop 358 (Paired)"
                } else if (mentionsTroop) {
                    unitTarget = "troop-358"
                    unitDisplayLabel = "Troop 358"
                } else {
                    unitTarget = "pack-358"
                    unitDisplayLabel = "Pack 358"
                }
            }
            Regex("\\b585\\b").containsMatchIn(lower) -> {
                if ((mentionsPack && mentionsTroop) || mentionsBoth) {
                    unitTarget = "paired-585"
                    unitDisplayLabel = "Pack 585 + Troop 585 (Paired)"
                } else if (mentionsTroop) {
                    unitTarget = "troop-585"
                    unitDisplayLabel = "Troop 585"
                } else {
                    unitTarget = "pack-585"
                    unitDisplayLabel = "Pack 585"
                }
            }
            Regex("\\b307\\b").containsMatchIn(lower) -> {
                unitTarget = "pack-307"
                unitDisplayLabel = "Pack 307"
            }
            Regex("\\b333\\b").containsMatchIn(lower) -> {
                unitTarget = "pack-333"
                unitDisplayLabel = "Pack 333"
            }
        }

        // 2. Detect Contact Format
        val contactFormat = when {
            Regex("\\b(call|called|phone|text|texted|sms)\\b").containsMatchIn(lower) -> "Phone/Text"
            Regex("\\b(email|emailed|inbox)\\b").containsMatchIn(lower) -> "Email Outreach"
            Regex("\\bcommittee\\b").containsMatchIn(lower) -> "Committee Meeting"
            Regex("\\b(roundtable|klondike|derby|district event)\\b").containsMatchIn(lower) -> "District Event"
            else -> "In-Person Visit"
        }

        // 3. Match Known Adult Roster Names + Conversational "spoke with X"
        val candidateUnits = if (unitTarget.startsWith("paired-")) {
            val grp = unitTarget.removePrefix("paired-")
            units.filter { it.pairedGroup == grp }
        } else {
            units.filter { it.id == unitTarget }
        }

        val matchedLeaders = LinkedHashSet<String>()
        for (u in candidateUnits) {
            for (l in u.leaders) {
                val fullName = l.name.trim()
                if (fullName.isBlank()) continue
                val firstName = fullName.split(Regex("\\s+")).firstOrNull()?.lowercase().orEmpty()
                if (lower.contains(fullName.lowercase()) ||
                    (firstName.length >= 3 && Regex("\\b${Regex.escape(firstName)}\\b", RegexOption.IGNORE_CASE).containsMatchIn(clean))
                ) {
                    matchedLeaders.add(fullName)
                }
            }
        }

        if (matchedLeaders.isEmpty()) {
            val spokeMatch = Regex(
                "(?:talked with|spoke with|spoke to|met with|checked in with)\\s+([A-Z][a-z]+(?:\\s+[A-Z][a-z]+)?(?:\\s+and\\s+[A-Z][a-z]+(?:\\s+[A-Z][a-z]+)?)?)"
            ).find(clean)
            val captured = spokeMatch?.groupValues?.getOrNull(1)?.trim().orEmpty()
            if (captured.isNotBlank()) {
                matchedLeaders.add(captured)
            }
        }

        // 4. Split Sentences into Strengths, Collaborative Goals, and Follow-Up
        val clauses = clean
            .split(Regex("(?:[.!?;]|\\band need to\\b|\\bfollow up\\b)", RegexOption.IGNORE_CASE))
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val followMatch = Regex(
            "(?:follow[- ]?up|need to|will send|remind|action item|check back)[^.!?;]*",
            RegexOption.IGNORE_CASE
        ).find(clean)?.value?.trim()

        val goalMatch = Regex(
            "(?:goal|working on|planning|preparing|need help|sync|bridging|crossover|renewal)[^.!?;]*",
            RegexOption.IGNORE_CASE
        ).find(clean)?.value?.trim()

        val strengthsObserved = clauses.getOrNull(0)
            ?: "Positive unit check-in aligned with the Scout Oath and Scout Law."
        val collaborativeGoals = goalMatch
            ?: clauses.getOrNull(1)
            ?: "Supporting unit Key 3 seasonal program and 2027 renewal readiness goals."
        val followUpAction = followMatch
            ?: clauses.getOrNull(2)
            ?: "Check in before next Frontier Roundtable."

        // 5. Resolve Relative Follow-Up Due Date
        var followUpDueDate = baseDate.plusDays(7).toString()
        val inDaysMatch = Regex("\\bin\\s+(\\d+)\\s+days?\\b").find(lower)
        if (Regex("\\btomorrow\\b").containsMatchIn(lower)) {
            followUpDueDate = baseDate.plusDays(1).toString()
        } else if (inDaysMatch != null) {
            val d = (inDaysMatch.groupValues[1].toLongOrNull() ?: 7L).coerceIn(1L, 90L)
            followUpDueDate = baseDate.plusDays(d).toString()
        } else {
            val weekdayPairs = listOf(
                "sunday" to DayOfWeek.SUNDAY,
                "monday" to DayOfWeek.MONDAY,
                "tuesday" to DayOfWeek.TUESDAY,
                "wednesday" to DayOfWeek.WEDNESDAY,
                "thursday" to DayOfWeek.THURSDAY,
                "friday" to DayOfWeek.FRIDAY,
                "saturday" to DayOfWeek.SATURDAY
            )
            for ((word, dow) in weekdayPairs) {
                if (Regex("\\b$word\\b").containsMatchIn(lower)) {
                    followUpDueDate = baseDate.with(TemporalAdjusters.next(dow)).toString()
                    break
                }
            }
        }

        return ParsedVoiceDebriefDraftKt(
            unitTarget = unitTarget,
            unitDisplayLabel = unitDisplayLabel,
            contactFormat = contactFormat,
            leadersSpokenWith = matchedLeaders.joinToString(", ").ifBlank { "Unit Key 3 Leadership" },
            strengthsObserved = strengthsObserved,
            collaborativeGoals = collaborativeGoals,
            followUpAction = followUpAction,
            followUpDueDate = followUpDueDate
        )
    }

    // ========================================================================
    // 3. COMMISSIONER EARLY-WARNING & UNIT MOMENTUM FORECASTING ENGINE
    // ========================================================================

    data class UnitMomentumForecastKt(
        val unitId: String,
        val unitName: String,
        val score100: Int,
        val band: String, // "thriving" | "steady" | "watch-60d" | "priority-coaching"
        val bandLabel: String,
        val daysSinceContact: Long?,
        val signals: List<String>,
        val recommendedServiceMove: String
    )

    fun computeUnitMomentumForecasts(
        state: FieldhouseState,
        todayIso: String = LocalDate.now().toString()
    ): List<UnitMomentumForecastKt> {
        val today = runCatching { LocalDate.parse(todayIso) }.getOrElse { LocalDate.now() }
        val alerts = FieldhouseV360Logic.computeExpirationRadarAlerts(
            units = state.units,
            commissionerName = state.profileOverride.name,
            today = today
        )

        return state.units.map { unit ->
            var score = 84
            val signals = mutableListOf<String>()

            // Contact recency
            val latest = state.contacts
                .filter { it.unitId == unit.id }
                .maxByOrNull { it.contactDate }

            var daysSince: Long? = null
            if (latest == null) {
                score -= 18
                signals.add("No logged visit yet in current baseline")
            } else {
                daysSince = runCatching {
                    maxOf(0L, ChronoUnit.DAYS.between(LocalDate.parse(latest.contactDate.trim()), today))
                }.getOrNull()
                if (daysSince != null) {
                    when {
                        daysSince >= 35L -> {
                            score -= 22
                            signals.add("${daysSince}d since last contact (35d+ red threshold)")
                        }
                        daysSince >= 25L -> {
                            score -= 10
                            signals.add("${daysSince}d since last contact (due within 10d)")
                        }
                        else -> score += 6
                    }
                }
            }

            // Named Key-3 depth
            val namedLeaders = unit.leaders.count { it.name.trim().isNotEmpty() }
            if (namedLeaders < 2) {
                score -= 12
                signals.add("Only $namedLeaders named Key-3 contact(s) on file")
            }

            // 60-day YPT / Charter radar alerts
            val unitAlerts = alerts.filter { it.unitId == unit.id }
            if (unitAlerts.isNotEmpty()) {
                score -= minOf(24, unitAlerts.size * 10)
                signals.add("${unitAlerts.size} 60-day YPT/Charter expiration item(s)")
            }

            // Jan 1, 2027 Cutover readiness
            val cutDone = (state.fieldOpsV370.cutoverChecksByUnit[unit.id] ?: UnitCutoverChecksKt()).completedCount
            if (cutDone == 4) {
                score += 6
            } else if (cutDone == 0) {
                score -= 6
                signals.add("2027 Grace-Sunset check-in not yet marked")
            }

            // Health pulse average & historical trend
            score += ((unit.health.average - 3.0) * 8.0).roundToInt()
            val trendDelta = FieldhouseV310Logic.computeHealthTrendDelta(unit)
            if (trendDelta < -0.2) {
                score -= 10
                signals.add("Health pulse trending %.1f vs. prior snapshot".format(java.util.Locale.US, trendDelta))
            } else if (trendDelta > 0.2) {
                score += 5
            }

            val clamped = score.coerceIn(15, 100)
            val (band, bandLabel, move) = when {
                clamped < 52 -> Triple(
                    "priority-coaching",
                    "Priority Coaching Needed",
                    "Schedule a supportive 15-minute Key-3 coffee/phone check-in this week and review Dec 31 grace-sunset + leadership bench."
                )
                clamped < 70 -> Triple(
                    "watch-60d",
                    "60-Day Early-Warning Watch",
                    if (unit.unitType == "Pack") {
                        "Send friendly 2027 check-in text, verify Key-3 SAFEguarding currency, and check spring AOL troop visit date."
                    } else {
                        "Check in with SM/CC on winter Klondike patrol attendance and GTA 7.0.4.3 Jan 1 rank grandfathering."
                    }
                )
                clamped < 85 -> Triple(
                    "steady",
                    "Steady · On Pace",
                    "Confirm meeting night/venue and invite Key 3 to next 2nd Wednesday Roundtable at Christ Lutheran Church, Oley."
                )
                else -> Triple(
                    "thriving",
                    "Thriving Momentum",
                    "Celebrate unit strengths at Oley Roundtable and maintain steady monthly check-in."
                )
            }

            if (signals.isEmpty()) {
                signals.add("Current contact cadence & Key-3 roster healthy")
            }

            UnitMomentumForecastKt(
                unitId = unit.id,
                unitName = unit.name,
                score100 = clamped,
                band = band,
                bandLabel = bandLabel,
                daysSinceContact = daysSince,
                signals = signals,
                recommendedServiceMove = move
            )
        }.sortedBy { it.score100 }
    }

    // ========================================================================
    // 4. CROSS-APP PIXEL ECOSYSTEM BRIDGE (ACTIVITIES HUB & COMMAND CENTER)
    // ========================================================================

    data class IncomingMilestoneDraftKt(
        val title: String,
        val date: String,
        val location: String
    )

    data class PatrolCountUpdateKt(
        val activityTitleContains: String,
        val patrolCount: Int
    )

    data class ParsedEcosystemPacketKt(
        val sourceApp: String,
        val targetChannel: String, // "ACTIVITIES" | "COMMAND"
        val generatedAt: String,
        val summaryLines: List<String>,
        val patrolCountUpdate: PatrolCountUpdateKt? = null,
        val incomingMilestones: List<IncomingMilestoneDraftKt> = emptyList()
    )

    fun buildFrontierActivitiesHandoffPacket(state: FieldhouseState): String {
        val v360 = state.fieldCommandV360
        val v370 = state.fieldOpsV370
        val v390 = state.flagshipV390
        val cold = FieldhouseV370Logic.evaluateColdExposureProtocol(v370.klondikeTempF, v370.klondikeWindMph)
        val standings = FieldhouseSeedAndCodec.computeOverallDistrictStandings(state.stationJudge)

        val payload = JSONObject().apply {
            put("v", 1)
            put("sourceApp", "Frontier Fieldhouse v3.9.0")
            put("targetChannel", "ACTIVITIES")
            put("generatedAt", Instant.now().toString())
            put("roundtableVenue", state.roundtable.location)
            put("nextRoundtableDate", state.roundtable.nextMeetingDate)
            put("klondikeWindChillF", cold.windChillF)
            put("recommendedWarmupMin", cold.recommendedRotationMinutes)
            put("radioNet", JSONArray().apply {
                v360.radioChannels.forEach { r ->
                    put(JSONObject().apply {
                        put("ch", r.channelLabel)
                        put("role", r.assignment)
                        put("lead", r.leadAdult)
                    })
                }
            })
            put("hmsrStations", JSONArray().apply {
                v390.hmsrStationPins.forEach { p ->
                    put(JSONObject().apply {
                        put("code", p.code)
                        put("title", p.title)
                        put("status", p.status)
                        put("warmingTent", p.hasWarmingTent)
                        put("queue", p.patrolQueueCount)
                    })
                }
            })
            put("frontierEvents", JSONArray().apply {
                state.districtActivities.filter { it.isFrontier }.forEach { a ->
                    put(JSONObject().apply {
                        put("title", a.title)
                        put("dateLabel", a.dateLabel)
                        put("stage", a.stage)
                        put("patrolCount", a.patrolCount)
                    })
                }
            })
            put("scoredPatrolsCount", standings.size)
        }
        return "FFH1|ECOSYSTEM|ACTIVITIES|$payload"
    }

    fun buildGeistCommandCenterHandoffPacket(state: FieldhouseState): String {
        val forecasts = computeUnitMomentumForecasts(state)
        val unsyncedCount = state.contacts.count { !it.syncedToMyScouting }
        val activeCamp = state.troopCampaigns.firstOrNull { it.status == "Active" }

        val payload = JSONObject().apply {
            put("v", 1)
            put("sourceApp", "Frontier Fieldhouse v3.9.0")
            put("targetChannel", "COMMAND")
            put("generatedAt", Instant.now().toString())
            put("scoutingSummary", JSONObject().apply {
                put("unsyncedMyScoutingLogs", unsyncedCount)
                put("nextFrontierRt", "${state.roundtable.nextMeetingDate} @ ${state.roundtable.location}")
                put("topUnitTouchpoints", JSONArray().apply {
                    forecasts.take(3).forEach { f ->
                        put(JSONObject().apply {
                            put("unit", f.unitName)
                            put("score", f.score100)
                            put("band", f.bandLabel)
                            put("nextMove", f.recommendedServiceMove)
                        })
                    }
                })
                put(
                    "troop377Focus",
                    if (activeCamp != null) "${activeCamp.title} (${activeCamp.keyDateLabel})"
                    else state.outingCalculator.outingName
                )
            })
        }
        return "FFH1|ECOSYSTEM|COMMAND|$payload"
    }

    fun parseIncomingEcosystemPacket(raw: String): ParsedEcosystemPacketKt? {
        val trimmed = raw.trim()
        val prefixMatch = Regex("^FFH1\\|ECOSYSTEM\\|(ACTIVITIES|COMMAND)\\|(.+)$", RegexOption.DOT_MATCHES_ALL)
            .find(trimmed)
        val jsonCandidate = when {
            prefixMatch != null -> prefixMatch.groupValues[2]
            trimmed.startsWith("{") -> trimmed
            else -> ""
        }
        if (jsonCandidate.isBlank()) return null

        return runCatching {
            val obj = JSONObject(jsonCandidate)
            val sourceApp = obj.optString("sourceApp", "Sibling Pixel App").ifBlank { "Sibling Pixel App" }
            val targetChannel = if (prefixMatch?.groupValues?.getOrNull(1) == "COMMAND" ||
                obj.optString("targetChannel") == "COMMAND"
            ) "COMMAND" else "ACTIVITIES"

            val summaryLines = mutableListOf<String>()
            val eventsArr = obj.optJSONArray("frontierEvents")
            var patrolUpdate: PatrolCountUpdateKt? = null
            if (eventsArr != null) {
                for (i in 0 until minOf(3, eventsArr.length())) {
                    val ev = eventsArr.optJSONObject(i) ?: continue
                    val title = ev.optString("title", "District Event")
                    val cnt = ev.optInt("patrolCount", 0)
                    val stage = ev.optString("stage", "Planning")
                    summaryLines.add("$title: $cnt patrols ($stage)")
                    if (i == 0 && ev.has("patrolCount") && title.isNotBlank()) {
                        patrolUpdate = PatrolCountUpdateKt(
                            activityTitleContains = title.take(18),
                            patrolCount = maxOf(0, cnt)
                        )
                    }
                }
            }

            val ss = obj.optJSONObject("scoutingSummary")
            if (ss != null) {
                val rt = ss.optString("nextFrontierRt")
                if (rt.isNotBlank()) summaryLines.add("RT: $rt")
                val trp = ss.optString("troop377Focus")
                if (trp.isNotBlank()) summaryLines.add("Troop 377: $trp")
            }

            val incomingMs = mutableListOf<IncomingMilestoneDraftKt>()
            val msArr = obj.optJSONArray("milestones")
            if (msArr != null) {
                for (i in 0 until msArr.length()) {
                    val m = msArr.optJSONObject(i) ?: continue
                    val t = m.optString("title")
                    val d = m.optString("date")
                    if (t.isNotBlank() && Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(d)) {
                        incomingMs.add(
                            IncomingMilestoneDraftKt(
                                title = t,
                                date = d,
                                location = m.optString("location", "Frontier District").ifBlank { "Frontier District" }
                            )
                        )
                    }
                }
            }

            ParsedEcosystemPacketKt(
                sourceApp = sourceApp,
                targetChannel = targetChannel,
                generatedAt = obj.optString("generatedAt", Instant.now().toString()),
                summaryLines = summaryLines.ifEmpty { listOf("Verified ecosystem packet from $sourceApp") },
                patrolCountUpdate = patrolUpdate,
                incomingMilestones = incomingMs
            )
        }.getOrNull()
    }

    // ========================================================================
    // 5. 1-TAP ZERO-LOGIN MOBILE HTML "CREW & KEY-3 VISUAL BRIEFS"
    //    STRICT PRIVACY GUARDRAIL: NEVER READS confidentialCoachingNote OR YOUTH PII
    // ========================================================================

    data class ShareableVisualBriefKt(
        val filename: String,
        val title: String,
        val html: String,
        val plainSummary: String
    )

    private fun escapeHtml(text: String): String {
        return text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
    }

    fun buildShareableVisualBriefHtml(
        state: FieldhouseState,
        templateId: String, // "feb8-delivery-crew" | "klondike-station-card" | "unit-key3-2027-sheet"
        targetUnitId: String = "pack-358",
        todayIso: String = LocalDate.now().toString()
    ): ShareableVisualBriefKt {
        val profile = state.profileOverride
        val v360 = state.fieldCommandV360
        val v370 = state.fieldOpsV370
        val v390 = state.flagshipV390
        val boxCalc = state.fundraiserCalculator

        val title: String
        val subtitle: String
        val filename: String
        val sectionsHtml: String
        val plainSummary: String

        when (templateId) {
            "feb8-delivery-crew" -> {
                val totalDozens = boxCalc.originalGlazedDozens + boxCalc.specialtyAssortedDozens
                val donutCases = (totalDozens + 11) / 12
                val coffeeCases = (boxCalc.givingBeanBags + 15) / 16
                title = "Troop 377 — Feb 8, 2027 Delivery Crew & Table Station Card"
                subtitle = "Krispy Kreme & Giving Bean Winter Fundraiser • Prepared by ${profile.name}"
                filename = "troop-377-feb8-delivery-crew-$todayIso.html"

                val shiftRows = v370.fundraiserShifts.joinToString("") { s ->
                    "<div class=\"row\"><div><strong>${escapeHtml(s.windowLabel)}</strong> — ${escapeHtml(s.stationTitle)}" +
                        "<div class=\"muted\">${escapeHtml(s.notes)}</div></div>" +
                        "<span class=\"pill\">${escapeHtml(s.leadCollaborator)} · ${escapeHtml(s.status)}</span></div>"
                }

                sectionsHtml = """
                    <div class="metrics">
                      <div class="metric"><span class="k">Donut Volume</span><strong>$totalDozens doz ($donutCases cases)</strong></div>
                      <div class="metric"><span class="k">Giving Bean</span><strong>${boxCalc.givingBeanBags} bags ($coffeeCases cases)</strong></div>
                      <div class="metric"><span class="k">Family Pickups</span><strong>${boxCalc.familyPickupSlotsCompleted}/${boxCalc.familyPickupSlotsTotal}</strong></div>
                    </div>
                    <h2>Delivery-Day Volunteer Stations (Two-Deep Floor Coverage)</h2>
                    <div class="card">$shiftRows</div>
                """.trimIndent()

                plainSummary = "$title\nDonuts: $totalDozens doz ($donutCases cases) | Coffee: ${boxCalc.givingBeanBags} bags ($coffeeCases cases)\n" +
                    v370.fundraiserShifts.joinToString("\n") { s ->
                        "• ${s.windowLabel} ${s.stationTitle}: ${s.leadCollaborator} [${s.status}]"
                    }
            }

            "klondike-station-card" -> {
                val cold = FieldhouseV370Logic.evaluateColdExposureProtocol(v370.klondikeTempF, v370.klondikeWindMph)
                title = "Frontier District — Jan 16 HMSR Klondike Judge & Radio Pocket Card"
                subtitle = "Hawk Mountain Scout Reservation • ${profile.district}, ${profile.council}"
                filename = "frontier-hmsr-klondike-pocket-card-$todayIso.html"

                val stationRows = v390.hmsrStationPins.joinToString("") { p ->
                    val warmTag = if (p.hasWarmingTent) " · 🔥 Warm Tent" else ""
                    "<div class=\"row\"><div><strong>${escapeHtml(p.code)} · ${escapeHtml(p.title)}</strong>" +
                        "<div class=\"muted\">%.4f, %.4f — %s</div></div>".format(
                            java.util.Locale.US,
                            p.lat,
                            p.lon,
                            escapeHtml(p.leadNote)
                        ) +
                        "<span class=\"pill\">${escapeHtml(p.status)}$warmTag</span></div>"
                }

                val radioRows = v360.radioChannels.joinToString("") { r ->
                    "<div class=\"row\"><div><strong>${escapeHtml(r.channelLabel)}</strong> — ${escapeHtml(r.assignment)}</div>" +
                        "<span class=\"pill\">${escapeHtml(r.leadAdult.ifBlank { "Station Net" })}</span></div>"
                }

                sectionsHtml = """
                    <div class="metrics">
                      <div class="metric"><span class="k">NWS Wind-Chill</span><strong>${cold.windChillF}°F (${v370.klondikeTempF}°F / ${v370.klondikeWindMph} mph)</strong></div>
                      <div class="metric"><span class="k">Warming Rotation</span><strong>Every ${cold.recommendedRotationMinutes} min</strong></div>
                      <div class="metric"><span class="k">2027 GTSS Rule</span><strong>Two-Deep 21+ Activity-Wide</strong></div>
                    </div>
                    <h2>HMSR Tactical Station Coordinates</h2>
                    <div class="card">$stationRows</div>
                    <h2>FRS / GMRS District Event Radio Net</h2>
                    <div class="card">$radioRows</div>
                """.trimIndent()

                plainSummary = "$title\nWind-Chill: ${cold.windChillF}°F (Rotate every ${cold.recommendedRotationMinutes}m)\n" +
                    v390.hmsrStationPins.joinToString("\n") { p ->
                        "• %s %s (%.4f, %.4f)".format(java.util.Locale.US, p.code, p.title, p.lat, p.lon)
                    }
            }

            else -> {
                val unit = state.units.firstOrNull { it.id == targetUnitId } ?: state.units.first()
                val checks = v370.cutoverChecksByUnit[unit.id] ?: UnitCutoverChecksKt()
                title = "${unit.name} — 2027 Renewal, GTSS & Bridging Quick-Action Sheet"
                subtitle = "Shared by ${profile.name} • Frontier District Unit Commissioner"
                filename = "${unit.id}-2027-key3-action-sheet-$todayIso.html"

                val fourthLabel = if (unit.unitType == "Troop") {
                    "Jan 1, 2027 GTA 7.0.4.3 Rank & Badge Grandfathering Briefed"
                } else {
                    "Spring Arrow of Light Troop Visits & Bridging Timeline Confirmed"
                }
                val fourthNote = if (unit.unitType == "Troop") {
                    "Scouts underway before Jan 1 may finish current rank/badge under prior rules; new starts use 2027 rules."
                } else {
                    "Connect AOL families with Frontier troops and next 2nd Wednesday Roundtable in Oley."
                }

                val items = listOf(
                    Triple(
                        checks.graceRosterCleared,
                        "Dec 31, 2026 Grace-Period Sunset Cleared",
                        "Active paid registration required starting Jan 1, 2027 for all youth & adult participants."
                    ),
                    Triple(
                        checks.key3YptVerified,
                        "Key-3 & Outing Adult SAFEguarding / YPT Verified",
                        "Confirm all registered 21+ leaders hold unexpired SAFEguarding Youth training on my.scouting."
                    ),
                    Triple(
                        checks.gtss2027Shared,
                        "Early 2027 Guide to Safe Scouting Redlines Shared",
                        "Activity-wide 21+ two-deep (MBC-only Code 42 excluded), overnight female 21+ leader scope, and e-scooter ban."
                    ),
                    Triple(checks.gtaGrandfatheringBriefed, fourthLabel, fourthNote)
                )

                val itemRows = items.joinToString("") { (done, lbl, note) ->
                    val mark = if (done) "✅" else "⬜"
                    "<div class=\"row\"><div><strong>$mark ${escapeHtml(lbl)}</strong>" +
                        "<div class=\"muted\">${escapeHtml(note)}</div></div></div>"
                }

                sectionsHtml = """
                    <div class="metrics">
                      <div class="metric"><span class="k">Unit</span><strong>${escapeHtml(unit.name)}</strong></div>
                      <div class="metric"><span class="k">Next Frontier RT</span><strong>${escapeHtml(state.roundtable.nextMeetingDate)} (7:00 PM)</strong></div>
                      <div class="metric"><span class="k">RT Venue</span><strong>Christ Lutheran, Oley PA</strong></div>
                    </div>
                    <h2>2027 Key-3 Readiness Checklist</h2>
                    <div class="card">$itemRows</div>
                """.trimIndent()

                plainSummary = "$title\nNext Roundtable: ${state.roundtable.nextMeetingDate} @ ${state.roundtable.location}\n" +
                    items.joinToString("\n") { (done, lbl, _) -> "${if (done) "[x]" else "[ ]"} $lbl" }
            }
        }

        val html = """
            <!DOCTYPE html>
            <html lang="en">
            <head>
            <meta charset="utf-8" />
            <meta name="viewport" content="width=device-width,initial-scale=1" />
            <title>${escapeHtml(title)}</title>
            <style>
              body { margin:0; font-family:-apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,sans-serif; background:#0f1f18; color:#edf5f0; padding:20px; line-height:1.5; }
              .wrap { max-width:760px; margin:0 auto; background:#152920; border:1px solid rgba(243,190,88,0.28); border-radius:22px; padding:22px; }
              .eyebrow { color:#f3be58; font-size:11px; font-weight:800; text-transform:uppercase; letter-spacing:0.08em; }
              h1 { margin:4px 0 4px; font-size:21px; }
              h2 { margin:18px 0 8px; font-size:14px; color:#f3be58; text-transform:uppercase; letter-spacing:0.05em; }
              .sub { color:#9bb3a6; font-size:13px; margin-bottom:14px; }
              .metrics { display:grid; grid-template-columns:repeat(auto-fit,minmax(170px,1fr)); gap:10px; margin-bottom:14px; }
              .metric { background:#102019; border-radius:14px; padding:12px; border:1px solid rgba(255,255,255,0.08); }
              .metric .k { display:block; font-size:11px; color:#9bb3a6; }
              .metric strong { font-size:15px; color:#fff; }
              .card { background:#102019; border-radius:16px; padding:8px 14px; border:1px solid rgba(255,255,255,0.08); }
              .row { display:flex; flex-wrap:wrap; justify-content:space-between; align-items:center; gap:8px; padding:10px 0; border-bottom:1px solid rgba(255,255,255,0.07); font-size:13px; }
              .row:last-child { border-bottom:none; }
              .muted { color:#9bb3a6; font-size:12px; margin-top:2px; }
              .pill { background:rgba(243,190,88,0.18); color:#f3be58; border-radius:999px; padding:3px 10px; font-size:11px; font-weight:700; white-space:nowrap; }
              .foot { margin-top:16px; font-size:11px; color:#9bb3a6; display:flex; justify-content:space-between; flex-wrap:wrap; gap:8px; }
              @media print { body { background:#fff; color:#111; padding:0; } .wrap,.metric,.card { background:#fff; color:#111; border-color:#ccc; } .eyebrow,h2,.pill { color:#8a5a00; } .muted,.sub,.foot { color:#444; } }
            </style>
            </head>
            <body>
              <div class="wrap">
                <div class="eyebrow">Frontier Fieldhouse Visual Brief • Zero Youth PII</div>
                <h1>${escapeHtml(title)}</h1>
                <div class="sub">${escapeHtml(subtitle)}</div>
                $sectionsHtml
                <div class="foot">
                  <span>Generated $todayIso • Scouting America SAFEguarding Compliant (No Youth PII / No Confidential Notes)</span>
                  <span>${escapeHtml(profile.name)} (#${escapeHtml(profile.bsaId)})</span>
                </div>
              </div>
            </body>
            </html>
        """.trimIndent()

        return ShareableVisualBriefKt(
            filename = filename,
            title = title,
            html = html,
            plainSummary = plainSummary
        )
    }

    // ========================================================================
    // 6. ROLE-SEPARATED COMMITTEE-NIGHT PACKET BUILDER
    // ========================================================================

    fun buildDistrictCommissionerHuddlePacket(
        state: FieldhouseState,
        todayIso: String = LocalDate.now().toString()
    ): String {
        val profile = state.profileOverride
        val rec = state.commissionerRecognition
        val v360 = state.fieldCommandV360
        val forecasts = computeUnitMomentumForecasts(state, todayIso)
        val outreach = state.droppedYouthOutreach
        val openDeItems = v360.deActionQueue.filter { !it.resolved }

        return buildString {
            appendLine("FRONTIER DISTRICT COMMISSIONER 6:15 PM HUDDLE PACKET ($todayIso)")
            appendLine("Prepared by: ${profile.name} (BSA ID #${profile.bsaId})")
            appendLine("For: Andy Rimby (DC/RTC) & Abby Wertman (Frontier DE)")
            appendLine("Venue: ${state.roundtable.location}")
            appendLine("Guardrail: Strictly Frontier Commissioner & District Activities scope (Troop 377 internal business & confidential coaching notes excluded; zero youth PII).")
            appendLine("====================================================================")
            appendLine()
            appendLine("1. 6-UNIT PORTFOLIO MOMENTUM & CONTACT STATUS")
            forecasts.forEach { f ->
                val lastStr = f.daysSinceContact?.let { "${it}d ago" } ?: "Pending baseline log"
                appendLine("• ${f.unitName}: ${f.bandLabel} (${f.score100}/100) | Last Contact: $lastStr | Next Move: ${f.recommendedServiceMove}")
            }
            appendLine("• Unsynced my.scouting Logs in Queue: ${state.contacts.count { !it.syncedToMyScouting }} | Roundtables Attended: ${rec.roundtablesAttendedThisYear}/9+")
            appendLine()
            appendLine("2. DROPPED-YOUTH & RENEWAL SYNC SUMMARY (AGGREGATE ONLY — ${outreach.totalContacted} FAMILIES)")
            appendLine("• Active Paid Renewal Needing Council Registrar Sync: ${outreach.activePaidRenewalNeedsSync}")
            appendLine("• Bounced Emails Queued for Phone/Text: ${outreach.bouncedEmailsForPhoneText}")
            appendLine("• Confirmed Stepping Back / Moved: ${outreach.confirmedSteppingBackOrMoved}")
            appendLine("• Awaiting Family Reply: ${outreach.awaitingReply}")
            appendLine()
            appendLine("3. OPEN \"ASK ANDY / ABBY\" COUNCIL & REGISTRAR ITEMS (${openDeItems.size})")
            if (openDeItems.isNotEmpty()) {
                openDeItems.forEach { i -> appendLine("• [${i.unitLabel}] ${i.question}") }
            } else {
                appendLine("• No open registrar escalations; confirm Feb–Jun 2027 Black Pug 2nd Wednesday RT series at Christ Lutheran Church, Oley.")
            }
            appendLine()
            appendLine("4. 7:00 PM ROUNDTABLE & FRONTIER ACTIVITIES READINESS")
            appendLine("• Breakout Topic: ${state.roundtable.workshopBreakoutTopic} (${state.roundtable.workshopAudience})")
            state.districtActivities.filter { it.isFrontier }.forEach { a ->
                append("• ${a.title} (${a.dateLabel}): Stage=${a.stage} | Patrols=${a.patrolCount}\n")
            }
        }.trimEnd()
    }

    fun buildTroop377CommitteeNightPacket(
        state: FieldhouseState,
        todayIso: String = LocalDate.now().toString()
    ): String {
        val profile = state.profileOverride
        val boxCalc = state.fundraiserCalculator
        val v360 = state.fieldCommandV360
        val v370 = state.fieldOpsV370
        val cashSummary = FieldhouseV360Logic.computeFundraiserCashBoxSummary(v360.cashBox)
        val report = FieldhouseDomainLogic.evaluateOutingCompliance(state.outingCalculator)
        val hmsr = state.hmsrCamp

        val totalDozens = boxCalc.originalGlazedDozens + boxCalc.specialtyAssortedDozens
        val donutCases = (totalDozens + 11) / 12
        val coffeeCases = (boxCalc.givingBeanBags + 15) / 16

        return buildString {
            appendLine("TROOP 377 COMMITTEE NIGHT — ASM & SPECIAL EVENTS REPORT ($todayIso)")
            appendLine("Prepared by: ${profile.name} (ASM & Special Events Chair, Troop 377)")
            appendLine("Team: Jenna Savitsky, Caryn, Lauren Brensinger, Ryan Parsons, Chad Geist")
            appendLine("Guardrail: Troop 377 operations only — aggregate counts only, zero youth PII.")
            appendLine("====================================================================")
            appendLine()
            appendLine("1. FEB 8, 2027 KRISPY KREME & GIVING BEAN WINTER FUNDRAISER")
            appendLine("• Current Order Tallies: $totalDozens Donut Dozens ($donutCases cases) | ${boxCalc.givingBeanBags} Giving Bean Bags ($coffeeCases cases)")
            appendLine("• Family Pickup Progress: ${boxCalc.familyPickupSlotsCompleted}/${boxCalc.familyPickupSlotsTotal} slots")
            appendLine("• Delivery-Day Crew Shifts Assigned: ${v370.fundraiserShifts.count { it.status != "Open" }}/${v370.fundraiserShifts.size}")
            appendLine("• Cash Box & Walk-Up POS Net Deposit Ready: $${cashSummary.netTreasurerDeposit} (Walk-Up Extra Sold: ${v360.cashBox.extraDozensSold} doz / ${v360.cashBox.extraBagsSold} bags)")
            appendLine()
            appendLine("2. UPCOMING OUTING & EARLY 2027 GTSS COMPLIANCE (${state.outingCalculator.outingName})")
            val totalAdults = state.outingCalculator.registered21PlusLeaders + state.outingCalculator.additionalAdultDrivers
            appendLine("• Headcount: ${state.outingCalculator.youthCount} Youth + $totalAdults Adults (${report.totalPassengers} total seats needed)")
            appendLine("• Two-Deep 21+ Leadership: ${if (report.hasTwoDeep21Plus) "PASS" else "NEEDS 2+ REGISTERED 21+ LEADERS"}")
            appendLine("• Overnight Female 21+ Rule: ${if (report.femaleLeaderSatisfied) "PASS" else "NEEDS FEMALE 21+ LEADER"}")
            appendLine("• Two-Leg Seatbelts (Outbound / Return): ${report.outboundSeatbelts}b / ${report.returnSeatbelts}b (${if (report.allCompliant) "GTSS COMPLIANT" else "CHECK FLEET"})")
            appendLine()
            appendLine("3. 2027 HAWK MOUNTAIN SCOUT RESERVATION (HMSR) SUMMER CAMP PREP")
            appendLine("• Committed Counts: ${hmsr.youthAttendingCount} Scouts | ${hmsr.adultsAttendingCount} Adults (${hmsr.adultCoverageRoster.size} adult windows on roster)")
            appendLine("• AHMR Medical Readiness (Counts Only): Youth Parts A+B ${hmsr.youthPartsABCount}/${hmsr.youthAttendingCount} | Youth Part C Physicals ${hmsr.youthPartCPhysicalCount}/${hmsr.youthAttendingCount} | Adult A+B+C ${hmsr.adultsPartsABCCount}/${hmsr.adultsAttendingCount}")
            append("• Deposit Milestones Completed: ${hmsr.depositMilestones.count { it.completed }}/${hmsr.depositMilestones.size}")
        }
    }
}
