package com.chadgeist.frontierfieldhouse.util

import com.chadgeist.frontierfieldhouse.model.ChecklistItem
import com.chadgeist.frontierfieldhouse.model.DistrictActivityCard
import com.chadgeist.frontierfieldhouse.model.DistrictOpsV410StateKt
import com.chadgeist.frontierfieldhouse.model.FieldhouseState
import com.chadgeist.frontierfieldhouse.model.VolunteerRecognitionSpotEntryKt
import kotlin.math.roundToInt

data class FrontierMasterUnitEntryKt(
    val unitCode: String, // e.g. "P-307F", "T-377F", "T-0022"
    val program: String, // "Pack" | "Troop"
    val designation: String, // "307F", "377F", "0022"
    val displayLabel: String, // "Pack 307F", "Troop 377F", "Troop / Crew 0022"
    val modelTag: String, // "Family (F)" | "Boys (B)" | "Girls (G)" | "Crew / 0022"
    val isChadsAssignedSix: Boolean,
    val isTroop377Home: Boolean,
    val linkedPortfolioUnitId: String?,
    val defaultAssignedUc: String,
    val defaultCorridor: String
)

data class ResolvedFrontierMasterUnitKt(
    val entry: FrontierMasterUnitEntryKt,
    val assignedUc: String,
    val corridorNote: String,
    val meetingNightNote: String
)

data class FrontierRollCallMetricsKt(
    val totalUnits: Int, // 44
    val totalPacks: Int, // 18
    val totalTroops: Int, // 26
    val presentCount: Int,
    val presentPacksCount: Int,
    val presentTroopsCount: Int,
    val representationPct: Int,
    val packsPct: Int,
    val troopsPct: Int,
    val recordedMonthsSorted: List<String>,
    val missingThreePlusMonthsCodes: List<String>
)

data class CommissionerCoverageGroupKt(
    val commissionerName: String,
    val units: List<ResolvedFrontierMasterUnitKt>
)

object FieldhouseV410DistrictLogic {

    val PACK_DESIGNATIONS = listOf(
        "101F", "103F", "180F", "307F", "333F", "358B",
        "503F", "508F", "510F", "523F", "529B", "543F",
        "569F", "575F", "585F", "586F", "595F", "597F"
    )

    val TROOP_DESIGNATIONS = listOf(
        "101B", "101G", "103B", "104B", "183B", "307F",
        "315F", "319B", "358B", "377F", "503F", "503G",
        "505B", "508F", "510B", "523F", "529B", "543B",
        "543G", "569B", "575B", "585F", "586B", "595B",
        "597F", "0022"
    )

    val FRONTIER_COMMISSIONER_ROSTER = listOf(
        "Chad Geist",
        "Andy Rimby",
        "Alyssa Barnette-Geist",
        "Bob Witmyer",
        "Dave Krauss",
        "Liz Witters",
        "Unassigned / Open"
    )

    val HYBRID_RT_STREAM_ITEMS = listOf(
        "hyb-wifi" to "Christ Lutheran Oley Wi-Fi & upload speed verified",
        "hyb-mic" to "Council wireless / lapel microphone audio levels checked",
        "hyb-frame" to "Tripod framed on podium, US/Scout flags & Unit Spotlight mark",
        "hyb-chat" to "Facebook Live remote comment/question spotter assigned",
        "hyb-nametags" to "Temporary paper nametags & QR sign-in tent card staged at door"
    )

    val TROOP_377_ORIENTATION_ITEMS = listOf(
        "ori-welcome" to "Share \"Welcome to Troop 377F\" Family Pocket Guide (zero-login HTML)",
        "ori-handbook" to "Scouts BSA Handbook, neckerchief & patrol buddy welcome assigned",
        "ori-hmsr-jan31" to "Brief Jan 31 HMSR Early-Bird Deposit ($550 early-bird / $20 hold) & Campership info",
        "ori-ahmr" to "Explain AHMR Parts A & B (all outings) + Part C physical (HMSR Summer Camp)",
        "ori-shakedown" to "Invite crossover Scouts & parents to first spring shakedown campout & YPT overview"
    )

    private val DEFAULT_UC_BY_CODE = mapOf(
        "P-101F" to "Alyssa Barnette-Geist",
        "P-180F" to "Liz Witters",
        "P-307F" to "Chad Geist",
        "P-333F" to "Chad Geist",
        "P-358B" to "Chad Geist",
        "T-358B" to "Chad Geist",
        "P-503F" to "Alyssa Barnette-Geist",
        "P-508F" to "Bob Witmyer",
        "P-529B" to "Andy Rimby",
        "T-529B" to "Andy Rimby",
        "T-569B" to "Bob Witmyer",
        "P-575F" to "Andy Rimby",
        "P-585F" to "Chad Geist",
        "T-585F" to "Chad Geist",
        "P-595F" to "Dave Krauss",
        "P-597F" to "Bob Witmyer"
    )

    private val PORTFOLIO_LINK_BY_CODE = mapOf(
        "P-307F" to "pack-307",
        "P-333F" to "pack-333",
        "P-358B" to "pack-358",
        "T-358B" to "troop-358",
        "P-585F" to "pack-585",
        "T-585F" to "troop-585"
    )

    private fun inferModelTag(designation: String): String {
        if (designation == "0022") return "Crew / 0022"
        return when {
            designation.uppercase().endsWith("G") -> "Girls (G)"
            designation.uppercase().endsWith("B") -> "Boys (B)"
            else -> "Family (F)"
        }
    }

    private fun resolveDefaultCorridor(designation: String): String {
        return when (designation.take(3)) {
            "529" -> "Gibraltar / Birdsboro Corridor"
            "377" -> "Frontier District • Troop 377F Home"
            "307" -> "Frontier District • 307 Charter Pair"
            "333" -> "Frontier District • Pack 333F Corridor"
            "358" -> "Frontier District • 358 Charter Pair"
            "585" -> "Frontier District • 585 Charter Pair"
            "002" -> "Frontier District • Older-Youth / Crew 0022"
            else -> "Frontier District (District 05)"
        }
    }

    val FRONTIER_DISTRICT_44_UNITS: List<FrontierMasterUnitEntryKt> = buildList {
        PACK_DESIGNATIONS.forEach { d ->
            val code = "P-$d"
            add(
                FrontierMasterUnitEntryKt(
                    unitCode = code,
                    program = "Pack",
                    designation = d,
                    displayLabel = "Pack $d",
                    modelTag = inferModelTag(d),
                    isChadsAssignedSix = PORTFOLIO_LINK_BY_CODE.containsKey(code),
                    isTroop377Home = false,
                    linkedPortfolioUnitId = PORTFOLIO_LINK_BY_CODE[code],
                    defaultAssignedUc = DEFAULT_UC_BY_CODE[code] ?: "Unassigned / Open",
                    defaultCorridor = resolveDefaultCorridor(d)
                )
            )
        }
        TROOP_DESIGNATIONS.forEach { d ->
            val code = "T-$d"
            add(
                FrontierMasterUnitEntryKt(
                    unitCode = code,
                    program = "Troop",
                    designation = d,
                    displayLabel = if (d == "0022") "Troop / Crew 0022" else "Troop $d",
                    modelTag = inferModelTag(d),
                    isChadsAssignedSix = PORTFOLIO_LINK_BY_CODE.containsKey(code),
                    isTroop377Home = d == "377F",
                    linkedPortfolioUnitId = PORTFOLIO_LINK_BY_CODE[code],
                    defaultAssignedUc = DEFAULT_UC_BY_CODE[code] ?: "Unassigned / Open",
                    defaultCorridor = resolveDefaultCorridor(d)
                )
            )
        }
    }

    fun getResolvedFrontier44Units(state: FieldhouseState): List<ResolvedFrontierMasterUnitKt> {
        val v410 = state.districtOpsV410
        val portfolioById = state.units.associateBy { it.id }
        return FRONTIER_DISTRICT_44_UNITS.map { entry ->
            val ov = v410.unitMetaOverrides[entry.unitCode]
            val linked = entry.linkedPortfolioUnitId?.let { portfolioById[it] }
            ResolvedFrontierMasterUnitKt(
                entry = entry,
                assignedUc = ov?.assignedUc?.takeIf { it.isNotBlank() } ?: entry.defaultAssignedUc,
                corridorNote = ov?.corridorNote?.takeIf { it.isNotBlank() }
                    ?: linked?.meetingLocation?.takeIf { it.isNotBlank() }
                    ?: entry.defaultCorridor,
                meetingNightNote = ov?.meetingNightNote?.takeIf { it.isNotBlank() }
                    ?: linked?.meetingNight?.takeIf { it.isNotBlank() }
                    ?: "Set meeting night"
            )
        }
    }

    fun computeFrontierRollCallMetrics(v410: DistrictOpsV410StateKt): FrontierRollCallMetricsKt {
        val presentSet = v410.rtPresentUnitCodes.toSet()
        val packs = FRONTIER_DISTRICT_44_UNITS.filter { it.program == "Pack" }
        val troops = FRONTIER_DISTRICT_44_UNITS.filter { it.program == "Troop" }

        val presentPacks = packs.count { presentSet.contains(it.unitCode) }
        val presentTroops = troops.count { presentSet.contains(it.unitCode) }
        val presentTotal = presentPacks + presentTroops
        val total = FRONTIER_DISTRICT_44_UNITS.size

        val monthsSorted = v410.rtAttendanceHistoryByMonth.keys.sortedDescending()
        val recentThree = monthsSorted.take(3)
        val missing3 = mutableListOf<String>()
        if (recentThree.size >= 3) {
            val unionSet = recentThree.flatMap { v410.rtAttendanceHistoryByMonth[it].orEmpty() }.toSet()
            FRONTIER_DISTRICT_44_UNITS.forEach { u ->
                if (!unionSet.contains(u.unitCode) && !presentSet.contains(u.unitCode)) {
                    missing3.add(u.unitCode)
                }
            }
        }

        return FrontierRollCallMetricsKt(
            totalUnits = total,
            totalPacks = packs.size,
            totalTroops = troops.size,
            presentCount = presentTotal,
            presentPacksCount = presentPacks,
            presentTroopsCount = presentTroops,
            representationPct = ((presentTotal.toDouble() / total) * 100.0).roundToInt(),
            packsPct = ((presentPacks.toDouble() / packs.size) * 100.0).roundToInt(),
            troopsPct = ((presentTroops.toDouble() / troops.size) * 100.0).roundToInt(),
            recordedMonthsSorted = monthsSorted,
            missingThreePlusMonthsCodes = missing3
        )
    }

    fun formatFrontierRollCallForAndy(state: FieldhouseState, monthStamp: String): String {
        val v410 = state.districtOpsV410
        val metrics = computeFrontierRollCallMetrics(v410)
        val presentSet = v410.rtPresentUnitCodes.toSet()
        val packsIn = FRONTIER_DISTRICT_44_UNITS
            .filter { it.program == "Pack" && presentSet.contains(it.unitCode) }
            .map { it.designation }
        val troopsIn = FRONTIER_DISTRICT_44_UNITS
            .filter { it.program == "Troop" && presentSet.contains(it.unitCode) }
            .map { it.designation }

        return buildString {
            appendLine("FRONTIER DISTRICT (05) ROUNDTABLE ROLL-CALL — $monthStamp")
            appendLine("Venue: ${state.roundtable.location}")
            appendLine("Overall Representation: ${metrics.presentCount}/${metrics.totalUnits} units (${metrics.representationPct}%)")
            appendLine("• Packs Present (${metrics.presentPacksCount}/${metrics.totalPacks} • ${metrics.packsPct}%): ${if (packsIn.isEmpty()) "None checked in yet" else packsIn.joinToString(", ")}")
            append("• Troops & 0022 Present (${metrics.presentTroopsCount}/${metrics.totalTroops} • ${metrics.troopsPct}%): ${if (troopsIn.isEmpty()) "None checked in yet" else troopsIn.joinToString(", ")}")
            if (metrics.missingThreePlusMonthsCodes.isNotEmpty()) {
                appendLine()
                append("• 3+ Month Absence Outreach Queue (${metrics.missingThreePlusMonthsCodes.size}): ${metrics.missingThreePlusMonthsCodes.joinToString(", ")}")
            }
        }
    }

    fun buildAolAndFamilyMatchSheetText(
        resolvedUnits: List<ResolvedFrontierMasterUnitKt>,
        selectedCodes: List<String>,
        familyNeedLabel: String
    ): String {
        val picks = resolvedUnits.filter { selectedCodes.contains(it.entry.unitCode) }
        return buildString {
            appendLine("FRONTIER DISTRICT (HAWK MOUNTAIN COUNCIL) — NEARBY UNIT VISIT OPTIONS")
            appendLine("Focus: ${familyNeedLabel.ifBlank { "AOL Bridging / Family Schedule Fit" }}")
            appendLine("Prepared by: Frontier District Commissioner Corps (Zero Youth PII)")
            appendLine()
            if (picks.isEmpty()) {
                appendLine("• Select up to 3 Frontier Packs or Troops to build a family visit card.")
            } else {
                picks.forEachIndexed { idx, u ->
                    appendLine("${idx + 1}. ${u.entry.displayLabel} [${u.entry.modelTag}]")
                    appendLine("   Area / Corridor: ${u.corridorNote}")
                    appendLine("   Meeting Night: ${u.meetingNightNote}")
                    appendLine()
                }
            }
            appendLine("Tip for Families: Visit 2–3 units on a regular meeting night so your Scout can experience each unit's culture, outdoor rhythm, and patrol/den energy firsthand!")
            append("More Frontier District info: https://hmcscouting.org")
        }
    }

    fun buildHybridFacebookLiveStreamPost(state: FieldhouseState): String {
        val v410 = state.districtOpsV410
        val spotlightLabel = FRONTIER_DISTRICT_44_UNITS
            .firstOrNull { it.unitCode == v410.spotlightUnitCode }
            ?.displayLabel ?: v410.spotlightUnitCode

        return buildString {
            appendLine("🌲 LIVE TONIGHT (7:00 PM) — FRONTIER DISTRICT ROUNDTABLE")
            appendLine("📍 In-Person: ${state.roundtable.location}")
            appendLine("🎥 Hybrid Stream: Frontier District Facebook Live (drop your unit number in the comments to check in!)")
            appendLine()
            appendLine("Tonight's Theme: ${state.roundtable.workshopMonthTheme}")
            appendLine("Featured Breakout: ${state.roundtable.workshopBreakoutTopic}")
            val winSuffix = if (v410.spotlightWinNote.isNotBlank()) " — ${v410.spotlightWinNote}" else ""
            appendLine("3-Minute Unit Spotlight: $spotlightLabel$winSuffix")
            appendLine()
            append("All 18 Frontier Packs & 26 Frontier Troops/Crew 0022 are welcome — drop questions in chat and our Roundtable team will answer them live!")
        }
    }

    fun buildUnitSpotlightPromptText(unitDisplayLabel: String, nextRtDate: String): String {
        return buildString {
            appendLine("Hi $unitDisplayLabel Key 3! We'd love to feature $unitDisplayLabel for a quick, zero-pressure 3-Minute Unit Highlight at Frontier District Roundtable ($nextRtDate, 7:00 PM at Christ Lutheran Church in Oley — or we can read it on your behalf!).")
            appendLine()
            appendLine("Reply with 3 quick bullets whenever you have a minute:")
            appendLine("1. A recent outing, service project, or den/patrol win your Scouts loved")
            appendLine("2. One upcoming event on your unit calendar")
            appendLine("3. One practical tip or traditions idea other Frontier units might enjoy")
            appendLine()
            appendLine("Yours in Scouting,")
            append("Chad Geist • Frontier District Roundtable & Commissioner Team")
        }
    }

    fun buildVolunteerNominationPacketText(entries: List<VolunteerRecognitionSpotEntryKt>): String {
        return buildString {
            appendLine("FRONTIER DISTRICT VOLUNTEER RECOGNITION & NOMINATION CITATIONS")
            appendLine("Prepared for: Andy Rimby (District Commissioner), Randy Harders (District Chair) & Eric Parks")
            appendLine("Annual District Award Deadline Reminder: November 15 (Frontiersman Award / District Award of Merit / Silver Beaver)")
            appendLine()
            if (entries.isEmpty()) {
                append("No adult volunteer citations logged yet.")
            } else {
                listOf("Frontiersman Award", "District Award of Merit", "Silver Beaver", "Thank-You Note").forEach { track ->
                    val bucket = entries.filter { it.awardTrack == track }
                    if (bucket.isNotEmpty()) {
                        appendLine("=== ${track.uppercase()} (${bucket.size}) ===")
                        bucket.forEach { item ->
                            appendLine("• [${item.date}] ${item.adultVolunteerName} (${item.unitCode}) — ${item.citationNote}")
                        }
                        appendLine()
                    }
                }
            }
        }.trim()
    }

    fun computeCommissionerCoverageGroups(
        resolvedUnits: List<ResolvedFrontierMasterUnitKt>
    ): List<CommissionerCoverageGroupKt> {
        val map = LinkedHashMap<String, MutableList<ResolvedFrontierMasterUnitKt>>()
        FRONTIER_COMMISSIONER_ROSTER.forEach { map[it] = mutableListOf() }
        resolvedUnits.forEach { u ->
            val key = u.assignedUc.ifBlank { "Unassigned / Open" }
            map.getOrPut(key) { mutableListOf() }.add(u)
        }
        return map.entries
            .filter { it.value.isNotEmpty() }
            .map { CommissionerCoverageGroupKt(it.key, it.value) }
    }

    fun buildQuickUcRelayText(
        unit: ResolvedFrontierMasterUnitKt,
        observationNote: String,
        senderName: String
    ): String {
        val recipient = if (unit.assignedUc.isNotBlank() && unit.assignedUc != "Unassigned / Open") {
            unit.assignedUc
        } else {
            "Andy Rimby (DC — Unit Unassigned)"
        }
        val cleanNote = observationNote.trim().ifBlank {
            "Connected briefly at District Roundtable / event — unit doing well and asked for a quick follow-up."
        }
        return buildString {
            appendLine("QUICK FRONTIER UC RELAY → $recipient")
            appendLine("Unit: ${unit.entry.displayLabel} (${unit.entry.modelTag})")
            appendLine("From: $senderName")
            append("Field Touchpoint / Note: $cleanNote")
        }
    }

    fun createScoutQuestActivityCard(): DistrictActivityCard {
        return DistrictActivityCard(
            id = "act-frontier-scout-quest-2027",
            title = "Frontier District Scout Quest Camporee (\"Merit Badges to Careers\")",
            dateLabel = "Spring Weekend Camporee • Fleetwood Park",
            stage = "Planning",
            isFrontier = true,
            volunteerLeads = "Al Tomaselli (Program VC), Chad Geist, Andy Rimby, Abby Wertman",
            gearBins = "Station signage totes, patrol scorecards, canopy weights, FRS Ch 1/3/5 radios, water jugs",
            facilityNotes = "Fleetwood Park — Friday 6:00 PM check-in through Sunday 12:00 PM closing; Troops encouraged to invite feeder Pack Arrow of Light dens.",
            patrolCount = 0,
            retrospectiveNotes = "Career & trade skill hands-on stations hosted by Frontier Troops & Crew 0022; keep scoring rubric simple and defined upfront.",
            checklist = listOf(
                ChecklistItem("sq-1", "Confirm Fleetwood Park borough permit, campsite zones & fire-ring rules", assignee = "Al Tomaselli & Abby Wertman"),
                ChecklistItem("sq-2", "Recruit 8–10 career/skill station hosts across Frontier Troops & Crew 0022", assignee = "Chad Geist"),
                ChecklistItem("sq-3", "Send AOL Den daytime/overnight invitation flyer to all 18 Frontier Packs", assignee = "Commissioner Corps"),
                ChecklistItem("sq-4", "Verify onsite Health Officer, AHMR Parts A/B check-in workflow & GTSS two-deep coverage", assignee = "Activities Team")
            )
        )
    }

    fun buildSpringProgramPromoBlurb(kind: String, v410: DistrictOpsV410StateKt): String {
        return when (kind) {
            "scout-quest" -> {
                val hosts = v410.scoutQuestStationHostCodes.size
                val packs = v410.scoutQuestAolPackCodes.size
                buildString {
                    appendLine("🏕️ FRONTIER DISTRICT SCOUT QUEST — FLEETWOOD PARK")
                    appendLine("Theme: \"Merit Badges to Careers\"")
                    appendLine("All 26 Frontier Troops & Crew 0022 are invited for a full weekend of hands-on career/skill stations, patrol spirit, and prizes — and Troops are strongly encouraged to invite Arrow of Light dens from our 18 Frontier Packs!")
                    appendLine("Current Momentum: $hosts Troop station host(s) & $packs AOL Pack group(s) tracking.")
                    append("Want to host a station or volunteer? Connect with Al Tomaselli or Chad Geist at Roundtable!")
                }
            }
            "iols-baloo" -> buildString {
                appendLine("🧭 FRONTIER SPRING OUTDOOR LEADER TRAINING — IOLS & BALOO (APRIL / MAY)")
                appendLine("Need BALOO for your Pack's spring/fall overnighters or IOLS to complete Scoutmaster / ASM position-trained status?")
                appendLine("Frontier Training Chair Andrew Heizmann is assembling both participants and course staff for April/May!")
                appendLine("• Every Pack overnight requires at least one BALOO-trained adult onsite.")
                append("• Reach out to Andrew Heizmann at Frontier Roundtable (Christ Lutheran Church, Oley) or check hmcscouting.org/calendar to register.")
            }
            else -> buildString {
                appendLine("🏹 DANIEL BOONE CUB DAY CAMP & HMSR SUMMER CAMP PREP")
                appendLine("Frontier District's Daniel Boone Day Camp planning is underway for Cub Scouts across all 18 Frontier Packs (Archery, BB, Slingshot, Scoutcraft, STEM & outdoor games)!")
                appendLine("• Interested in helping on camp staff or serving as your Pack's Day Camp coordinator? Connect with District Chair Randy Harders or DE Abby Wertman.")
                append("• Scouts BSA Troops: Remember the Jan 31 Hawk Mountain Scout Reservation (HMSR) Summer Camp early-bird milestone ($550 early-bird / $20 hold)!")
            }
        }
    }

    private fun escapeHtml(raw: String): String {
        return raw
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
    }

    fun buildTroop377WelcomeText(state: FieldhouseState): String {
        val v410 = state.districtOpsV410
        val totalAols = v410.troop377CrossoverFeederCounts.sumOf { maxOf(0, it.expectedAolCount) }
        return buildString {
            appendLine("WELCOME TO TROOP 377F — FRONTIER DISTRICT, HAWK MOUNTAIN COUNCIL")
            appendLine("Scouting America Family Troop • Outdoor Adventure, Leadership & Service")
            appendLine()
            appendLine("Upcoming Highlights for New & Bridging Families:")
            appendLine("• HMSR Summer Camp (${state.hmsrCamp.campDatesLabel} • Campsite: ${state.hmsrCamp.campsiteName}) — Jan 31 Early-Bird Deposit Window!")
            appendLine("• Krispy Kreme & Giving Bean Winter Fundraiser Delivery: February 8, 2027")
            appendLine("• Monthly Campouts, Frontier Klondike Derby, First Aid Meet & Scout Quest at Fleetwood Park")
            appendLine("• Incoming Spring AOL Crossover Pipeline: $totalAols bridging Scout(s) tracked (aggregate count only — zero youth PII)")
            appendLine()
            appendLine("First-Month New Family Checklist:")
            TROOP_377_ORIENTATION_ITEMS.forEach { (id, label) ->
                val mark = if (v410.troop377OrientationChecks[id] == true) "x" else " "
                appendLine("[$mark] $label")
            }
            appendLine()
            append("Adult Event & ASM Contacts: Chad Geist (ASM & Special Events Chair), Jenna Savitsky, Caryn, Lauren Brensinger, Ryan Parsons")
        }
    }

    fun buildTroop377WelcomePocketHtml(state: FieldhouseState): String {
        val v410 = state.districtOpsV410
        val totalAols = v410.troop377CrossoverFeederCounts.sumOf { maxOf(0, it.expectedAolCount) }
        val rows = TROOP_377_ORIENTATION_ITEMS.joinToString("") { (id, label) ->
            val done = v410.troop377OrientationChecks[id] == true
            "<li><span class=\"badge\">${if (done) "READY" else "STEP"}</span> ${escapeHtml(label)}</li>"
        }

        return """<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8" />
<meta name="viewport" content="width=device-width, initial-scale=1" />
<title>Welcome to Troop 377F — Family Pocket Guide</title>
<style>
  body { margin: 0; font-family: system-ui, -apple-system, sans-serif; background: #0f1f18; color: #f4f7f4; padding: 20px; }
  .card { max-width: 640px; margin: 0 auto; background: #162921; border: 1px solid rgba(245,158,11,0.35); border-radius: 22px; padding: 24px; }
  .eyebrow { color: #fbbf24; font-size: 11px; font-weight: 800; letter-spacing: 0.1em; text-transform: uppercase; }
  h1 { margin: 6px 0 4px; font-size: 24px; color: #ffffff; }
  .sub { color: #b8c9be; font-size: 13px; margin-bottom: 18px; }
  .grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px; margin-bottom: 18px; }
  .stat { background: #0f1f18; border-radius: 14px; padding: 12px; border: 1px solid rgba(255,255,255,0.08); }
  .stat-k { font-size: 11px; color: #9ab0a2; font-weight: 700; }
  .stat-v { font-size: 16px; font-weight: 800; color: #fbbf24; margin-top: 2px; }
  h2 { font-size: 14px; text-transform: uppercase; letter-spacing: 0.06em; color: #fbbf24; margin: 18px 0 8px; }
  ul { list-style: none; padding: 0; margin: 0; display: grid; gap: 8px; }
  li { background: #0f1f18; padding: 10px 12px; border-radius: 12px; font-size: 13px; line-height: 1.4; }
  .badge { display: inline-block; font-size: 10px; font-weight: 800; padding: 2px 7px; border-radius: 999px; background: #d97706; color: #09130f; margin-right: 6px; }
  .foot { margin-top: 18px; font-size: 11px; color: #8fa698; border-top: 1px solid rgba(255,255,255,0.1); padding-top: 12px; }
</style>
</head>
<body>
  <div class="card">
    <div class="eyebrow">Frontier District • Hawk Mountain Council</div>
    <h1>Welcome to Troop 377F!</h1>
    <div class="sub">Scouting America Family Troop • Scout-Led Patrol Method, Campouts &amp; Community Service</div>
    <div class="grid">
      <div class="stat"><div class="stat-k">2027 HMSR Summer Camp</div><div class="stat-v">${escapeHtml(state.hmsrCamp.campDatesLabel)}</div></div>
      <div class="stat"><div class="stat-k">HMSR Campsite &amp; Early-Bird</div><div class="stat-v">${escapeHtml(state.hmsrCamp.campsiteName)} • Jan 31</div></div>
      <div class="stat"><div class="stat-k">Winter Fundraiser Delivery</div><div class="stat-v">Feb 8, 2027</div></div>
      <div class="stat"><div class="stat-k">Spring AOL Crossover Class</div><div class="stat-v">$totalAols Bridging Scouts</div></div>
    </div>
    <h2>New-Scout &amp; Family Onboarding Steps</h2>
    <ul>$rows</ul>
    <div class="foot">Troop 377F Adult Support Team: Chad Geist (ASM &amp; Special Events Chair), Jenna Savitsky, Caryn, Lauren Brensinger &amp; Ryan Parsons • Privacy Guardrail: Zero Youth PII stored or shared.</div>
  </div>
</body>
</html>"""
    }
}
