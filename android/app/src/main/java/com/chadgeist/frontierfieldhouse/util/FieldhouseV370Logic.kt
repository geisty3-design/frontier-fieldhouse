package com.chadgeist.frontierfieldhouse.util

import com.chadgeist.frontierfieldhouse.model.*
import java.time.LocalDate
import kotlin.math.pow
import kotlin.math.roundToInt

data class PinnableToolMetaKt(
    val id: String,
    val title: String,
    val tab: FieldhouseTab,
    val badge: String
)

data class VerifiedFrontierVenueKt(
    val id: String,
    val title: String,
    val nextDateIso: String,
    val scheduleSummary: String,
    val venueName: String,
    val fullAddress: String,
    val category: String,
    val liveOn528: Boolean,
    val notes: String
)

data class ColdExposureAssessmentKt(
    val windChillF: Int,
    val tier: String, // "safe" | "caution" | "warning" | "extreme"
    val badgeLabel: String,
    val recommendedRotationMinutes: Int,
    val guidance: String
)

data class UnitAnnualPacingRowKt(
    val unitId: String,
    val unitName: String,
    val pairedGroup: String,
    val loggedByMonth: Map<Int, Int>,
    val plannedMonths: List<Int>,
    val totalLogged2027: Int,
    val totalPlannedRemaining: Int,
    val targetContacts: Int
)

data class AnnualServiceGridSummaryKt(
    val rows: List<UnitAnnualPacingRowKt>,
    val totalLogged2027: Int,
    val unitsOnTrackFor5Plus: Int,
    val pairedVisitsLogged2027: Int
)

data class OkpikCheckDefKt(
    val id: String,
    val code: String,
    val label: String,
    val detail: String
)

data class DriverManifestSafetyKt(
    val totalYouthSeats: Int,
    val totalAdults: Int,
    val hasOneOnOneConflict: Boolean,
    val allVerified: Boolean
)

object FieldhouseV370Logic {

    val MONTH_SHORT = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    val PINNABLE_TOOLS = listOf(
        PinnableToolMetaKt("v400-usp-builder", "Unit Service Plan", FieldhouseTab.UNITS, "v4.0 USP"),
        PinnableToolMetaKt("v400-mayor-race-control", "Mayor HQ & Awards", FieldhouseTab.ROUNDTABLE, "v4.0 HQ"),
        PinnableToolMetaKt("v400-outing-autopilot", "Outing Autopilot", FieldhouseTab.TROOP_377, "0–100%"),
        PinnableToolMetaKt("v400-policy-referee", "2027 Field Referee", FieldhouseTab.POLICY_2027, "Cite"),
        PinnableToolMetaKt("v370-cutover", "Jan 1 Cutover Triage", FieldhouseTab.UNITS, "6 Units"),
        PinnableToolMetaKt("v370-pacing-2027", "2027 Service Plan", FieldhouseTab.UNITS, "Jan–Dec"),
        PinnableToolMetaKt("v390-voice-debrief", "Voice Visit Debrief", FieldhouseTab.UNITS, "Mic"),
        PinnableToolMetaKt("v370-frontier-venues", "Frontier 2027 Venues", FieldhouseTab.ROUNDTABLE, "HMC 528"),
        PinnableToolMetaKt("v370-klondike-ops", "Klondike Wind-Chill", FieldhouseTab.ROUNDTABLE, "Jan 16"),
        PinnableToolMetaKt("v390-hmsr-map", "Offline HMSR Map", FieldhouseTab.ROUNDTABLE, "Topo"),
        PinnableToolMetaKt("v390-ecosystem-bridge", "Pixel App Bridge", FieldhouseTab.ROUNDTABLE, "Sync"),
        PinnableToolMetaKt("v370-feb8-shifts", "Feb 8 Delivery Crew", FieldhouseTab.TROOP_377, "Troop 377"),
        PinnableToolMetaKt("v370-okpik-manifest", "OKPIK & Drivers", FieldhouseTab.TROOP_377, "Winter")
    )

    val VERIFIED_FRONTIER_2027_DIRECTORY = listOf(
        VerifiedFrontierVenueKt(
            id = "fr-2027-committee-jan",
            title = "Frontier District Committee Meeting",
            nextDateIso = "2027-01-06",
            scheduleSummary = "1st Wednesday · 7:00 PM – 8:30 PM",
            venueName = "Pennside Presbyterian Church",
            fullAddress = "253 N 25th St, Reading, PA 19606",
            category = "Commissioner",
            liveOn528 = false,
            notes = "Hosted by Frontier District (FR) on HMC Black Pug (calendarID 602247). Feb–Jun recurring dates need DE sync."
        ),
        VerifiedFrontierVenueKt(
            id = "fr-2027-membership-series",
            title = "Frontier District Membership Meeting",
            nextDateIso = "2027-01-07",
            scheduleSummary = "1st Thursday (Jan 7, Feb 4, Mar 4, Apr 1, May 6, Jun 3) · 7:00 PM",
            venueName = "Zoom Remote Session (Brennan Malenovitch)",
            fullAddress = "Hawk Mountain Council Zoom Link",
            category = "Commissioner",
            liveOn528 = true,
            notes = "All Jan–Jun 2027 1st Thursday sessions live on scoutingevent.com/528."
        ),
        VerifiedFrontierVenueKt(
            id = "fr-2027-activities-jan",
            title = "Frontier Activities Committee Meeting",
            nextDateIso = "2027-01-12",
            scheduleSummary = "2nd Tuesday · 7:00 PM – 8:30 PM",
            venueName = "Grand Central Taproom",
            fullAddress = "204 E Main St, Fleetwood, PA 19522",
            category = "Roundtable",
            liveOn528 = true,
            notes = "Final station, sled inspection, and volunteer check before Jan 16 HMSR Klondike Derby."
        ),
        VerifiedFrontierVenueKt(
            id = "fr-2027-rt-jan",
            title = "Frontier Commissioners (6:15 PM) & Roundtable (7:00 PM)",
            nextDateIso = "2027-01-13",
            scheduleSummary = "2nd Wednesday · 6:15 PM Commissioners / 7:00 PM Roundtable",
            venueName = "Christ Lutheran Church",
            fullAddress = "325 Covered Bridge Rd, Oley, PA 19547",
            category = "Roundtable",
            liveOn528 = false,
            notes = "Default Fieldhouse RT venue (40.3621, -75.7457). Ask Andy & Abby to extend Feb 10 – Jun 9 Black Pug series."
        ),
        VerifiedFrontierVenueKt(
            id = "fr-2027-klondike-hmsr",
            title = "2027 HMSR Scouts BSA Klondike Derby",
            nextDateIso = "2027-01-16",
            scheduleSummary = "Saturday, Jan 16, 2027 · All-Day Winter Trail Derby",
            venueName = "Hawk Mountain Scout Reservation (HMSR)",
            fullAddress = "402 Blue Mountain Rd, Schuylkill Haven, PA 17972",
            category = "Roundtable",
            liveOn528 = true,
            notes = "Official HMC event 528-123486 at HMSR North & Parade Trail stations."
        )
    )

    val OKPIK_WINTER_ITEMS = listOf(
        OkpikCheckDefKt("okpik-clean-dry", "C.O.L.D.", "Zero-Cotton Base & Sleep Clothes Verified", "Dedicated dry synthetic/merino sleep base layer & wool socks sealed in dry bag."),
        OkpikCheckDefKt("okpik-pad", "SLEEP R-3.5+", "Insulated Closed-Cell + Air Pad (Combined R >= 3.5)", "Prevents ground conduction heat loss in sub-freezing PA conditions."),
        OkpikCheckDefKt("okpik-stoves", "FUEL & CO", "Cold-Rated Stoves Outdoors Only (Zero Tent Flames)", "Liquid white-gas or inverted-canister stoves tested; zero flames inside tents."),
        OkpikCheckDefKt("okpik-hydration", "HYDRATION", "Insulated Wide-Mouth Water Bottles & Hot Broth Plan", "Store bottles upside-down so threads do not freeze; warm drink check before Taps."),
        OkpikCheckDefKt("okpik-tenting", "2027 GTSS", "Separate Adult Tenting & <2-Year Youth Tent Pairs", "Adults tent separately from youth; female 21+ leader required for female overnight camping."),
        OkpikCheckDefKt("okpik-buddy", "BUDDY / TRUDDY", "30-Min Frostnip & Extremity Buddy Checks Briefed", "Same-gender buddy pairs (or mixed-gender truddy of 3) watch nose, ears, fingers, toes.")
    )

    fun toggleId(list: List<String>, id: String): List<String> =
        if (list.contains(id)) list.filterNot { it == id } else list + id

    fun getUnitCutoverChecks(v370: FieldOpsV370StateKt, unitId: String): UnitCutoverChecksKt =
        v370.cutoverChecksByUnit[unitId] ?: UnitCutoverChecksKt()

    fun computePortfolioCutoverProgress(
        units: List<FrontierUnit>,
        v370: FieldOpsV370StateKt
    ): Triple<Int, Int, Int> {
        var done = 0
        var readyUnits = 0
        units.forEach { u ->
            val c = getUnitCutoverChecks(v370, u.id).completedCount
            done += c
            if (c == 4) readyUnits += 1
        }
        return Triple(done, maxOf(1, units.size * 4), readyUnits)
    }

    fun buildKey3CutoverCheckInText(unit: FrontierUnit, commissionerName: String = "Chad Geist"): String {
        val leadNames = unit.leaders.map { it.name.trim() }.filter { it.isNotBlank() }.take(3)
        val greeting = if (leadNames.isNotEmpty()) {
            "Hi ${leadNames.joinToString(", ")} —"
        } else {
            "Hi ${unit.name} Key 3 Team —"
        }
        val programLine = if (unit.unitType.equals("Troop", ignoreCase = true)) {
            "• Jan 1 Advancement (GTA 7.0.4.3): Scouts already underway on a rank or badge before Jan 1 may finish under current requirements; new starts on/after Jan 1 use the 2027 requirements."
        } else {
            "• AOL & Spring Bridging: Let me know if your Arrow of Light families need any Frontier troop visit connections or winter renewal sync support."
        }
        return buildString {
            appendLine(greeting)
            appendLine("Quick friendly year-end check-in for ${unit.name} ahead of the January 1, 2027 Scouting America updates:")
            appendLine("• Dec 31 Grace Sunset: Legacy 60-day registration grace periods end Dec 31, 2026 — everyone attending January meetings/outings needs active paid registration & current SAFEguarding/YPT on my.scouting.")
            appendLine("• Early 2027 GTSS: Two-deep 21+ leadership applies activity-wide (MBC-only Code 42 doesn't count), registered female 21+ leadership is required specifically for overnight female youth activities, and e-scooters join e-bikes on the prohibited list.")
            appendLine(programLine)
            appendLine()
            appendLine("How is ${unit.name}'s roster looking for January? Happy to help flag any council sync items with Andy Rimby or Abby Wertman!")
            append("— $commissionerName, Frontier District Unit Commissioner")
        }
    }

    fun buildAndyAbbyCalendarSyncNote(): String = buildString {
        appendLine("Hi Andy & Abby —")
        appendLine("Quick note from checking the Hawk Mountain Council calendar (scoutingevent.com/528) for Frontier District:")
        appendLine("• Jan 6 District Committee (Pennside Presbyterian), Jan 12 Activities (Grand Central Taproom, Fleetwood), Jan 13 Commissioners 6:15 PM + Roundtable 7:00 PM (Christ Lutheran Church, Oley), and Jan 16 HMSR Klondike Derby are all live.")
        appendLine("• Heads-up: The recurring Black Pug calendar series for Frontier Roundtable, Commissioners Meeting, and District Committee currently stop after Jan 13, 2027 (only Membership Meetings are posted Feb–Jun).")
        appendLine("Can council extend the 2nd Wednesday Roundtable/Commissioners series (Feb 10, Mar 10, Apr 14, May 12, Jun 9) at Christ Lutheran Church in Oley so unit calendars pick them up?")
        append("— Chad")
    }

    fun computeNwsWindChill(tempF: Int, windMph: Int): Int {
        if (tempF > 50 || windMph < 3) return tempF
        val vPow = windMph.toDouble().pow(0.16)
        val wc = 35.74 + 0.6215 * tempF - 35.75 * vPow + 0.4275 * tempF * vPow
        return wc.roundToInt()
    }

    fun evaluateColdExposureProtocol(tempF: Int, windMph: Int): ColdExposureAssessmentKt {
        val wc = computeNwsWindChill(tempF, windMph)
        return when {
            wc >= 25 -> ColdExposureAssessmentKt(
                windChillF = wc,
                tier = "safe",
                badgeLabel = "Green · Normal Winter Trail Ops",
                recommendedRotationMinutes = 45,
                guidance = "Standard winter layers, dry gloves, and regular hydration stops between Klondike stations."
            )
            wc >= 10 -> ColdExposureAssessmentKt(
                windChillF = wc,
                tier = "caution",
                badgeLabel = "Amber · Layer & Wet-Glove Check",
                recommendedRotationMinutes = 30,
                guidance = "Enforce hat/balaclava + dry spare mittens check at every station; rotate station judges every 30 min."
            )
            wc >= -5 -> ColdExposureAssessmentKt(
                windChillF = wc,
                tier = "warning",
                badgeLabel = "Orange · Mandatory 20-Min Warming Rotation",
                recommendedRotationMinutes = 20,
                guidance = "Active hypothermia/frostnip watch: 20-min max static exposure, mandatory hot broth/warming tent check."
            )
            else -> ColdExposureAssessmentKt(
                windChillF = wc,
                tier = "extreme",
                badgeLabel = "Red · Frostbite Hold / Move Indoors",
                recommendedRotationMinutes = 10,
                guidance = "High frostbite risk on exposed skin: suspend exposed ridge travel and relocate patrol scenarios indoors."
            )
        }
    }

    fun computeOverallMayorStandingsText(stationJudge: StationJudgeState): String {
        val allMap = LinkedHashMap<String, List<StationJudgeEntry>>()
        allMap.putAll(stationJudge.multiStationScores)
        allMap[stationJudge.activeStationName.ifBlank { "Active Station" }] = stationJudge.entries

        data class Agg(var stations: Int, var pts: Int, var spirit: Int, var pm: Int, val label: String)
        val byKey = LinkedHashMap<String, Agg>()
        allMap.values.forEach { list ->
            list.forEach { e ->
                val k = e.unitAndPatrolName.trim().lowercase()
                if (k.isNotBlank()) {
                    val cur = byKey[k]
                    if (cur == null) {
                        byKey[k] = Agg(1, e.totalScore, e.scoutSpiritScore, e.patrolMethodScore, e.unitAndPatrolName.trim())
                    } else {
                        cur.stations += 1
                        cur.pts += e.totalScore
                        cur.spirit += e.scoutSpiritScore
                        cur.pm += e.patrolMethodScore
                    }
                }
            }
        }
        val sorted = byKey.values.sortedWith(compareByDescending<Agg> { it.pts }.thenByDescending { it.spirit })
        val sledMax = stationJudge.sledInspectionItems.sumOf { it.points }
        val sledEarned = stationJudge.sledInspectionItems.filter { it.checked }.sumOf { it.points }

        return buildString {
            appendLine("FRONTIER DISTRICT KLONDIKE DERBY — MAYOR OVERALL STANDINGS")
            appendLine("Generated: ${LocalDate.now()} | Stations Aggregated: ${allMap.size}")
            appendLine("Active Sled Gear Checklist: $sledEarned/$sledMax pts")
            appendLine("------------------------------------------------------------")
            if (sorted.isEmpty()) {
                append("No patrol station scores logged yet.")
            } else {
                sorted.forEachIndexed { idx, a ->
                    val avg = ((a.pts.toDouble() / a.stations) * 10.0).roundToInt() / 10.0
                    appendLine("#${idx + 1} ${a.label} — ${a.pts} pts across ${a.stations} st (Avg $avg/100 | Spirit ${a.spirit} | PM ${a.pm})")
                }
            }
        }.trimEnd()
    }

    fun compute2027AnnualServiceGrid(
        units: List<FrontierUnit>,
        contacts: List<UnitContactEntry>,
        plannedMonthsByUnit: Map<String, List<Int>>
    ): AnnualServiceGridSummaryKt {
        val pairedGroupsSeen = HashMap<String, MutableSet<String>>()
        contacts.filter { it.contactDate.startsWith("2027-") }.forEach { c ->
            val u = units.firstOrNull { it.id == c.unitId }
            if (u != null && !u.pairedGroup.isNullOrBlank()) {
                val k = "${u.pairedGroup}:${c.contactDate}"
                pairedGroupsSeen.getOrPut(k) { HashSet() }.add(u.id)
            }
        }
        val pairedCount = pairedGroupsSeen.values.count { it.size >= 2 }

        var totalLogged = 0
        var onTrack = 0
        val rows = units.map { u ->
            val byMonth = (1..12).associateWith { 0 }.toMutableMap()
            var uLogged = 0
            contacts.filter { it.unitId == u.id && it.contactDate.startsWith("2027-") }.forEach { c ->
                val m = c.contactDate.drop(5).take(2).toIntOrNull() ?: 0
                if (m in 1..12) {
                    byMonth[m] = (byMonth[m] ?: 0) + 1
                    uLogged += 1
                }
            }
            val planned = (plannedMonthsByUnit[u.id] ?: emptyList()).filter { it in 1..12 }.sorted()
            val rem = planned.count { (byMonth[it] ?: 0) == 0 }
            val target = maxOf(1, u.annualTargetContacts)
            if (uLogged + rem >= target) onTrack += 1
            totalLogged += uLogged
            UnitAnnualPacingRowKt(
                unitId = u.id,
                unitName = u.name,
                pairedGroup = u.pairedGroup ?: "",
                loggedByMonth = byMonth,
                plannedMonths = planned,
                totalLogged2027 = uLogged,
                totalPlannedRemaining = rem,
                targetContacts = target
            )
        }
        return AnnualServiceGridSummaryKt(rows, totalLogged, onTrack, pairedCount)
    }

    fun build2027ServicePlanSummaryText(
        units: List<FrontierUnit>,
        contacts: List<UnitContactEntry>,
        plannedMonthsByUnit: Map<String, List<Int>>
    ): String {
        val g = compute2027AnnualServiceGrid(units, contacts, plannedMonthsByUnit)
        return buildString {
            appendLine("2027 FRONTIER UNIT COMMISSIONER ANNUAL SERVICE PLAN")
            appendLine("2027 Logged: ${g.totalLogged2027} | Units Paced >=5: ${g.unitsOnTrackFor5Plus}/${units.size} | Paired 358/585 Co-Visits: ${g.pairedVisitsLogged2027}")
            appendLine("----------------------------------------------------")
            g.rows.forEach { r ->
                val months = r.plannedMonths.joinToString(", ") { MONTH_SHORT[it - 1] }.ifBlank { "None" }
                appendLine("• ${r.unitName}: ${r.totalLogged2027}/${r.targetContacts} logged | Target months: $months")
            }
        }.trimEnd()
    }

    fun cycleShiftStatus(status: String): String = when (status) {
        "Open" -> "Assigned"
        "Assigned" -> "Checked In"
        else -> "Open"
    }

    fun buildFeb8ShiftRosterText(shifts: List<FundraiserShiftSlotKt>): String = buildString {
        appendLine("TROOP 377 — FEB 8, 2027 KRISPY KREME & GIVING BEAN DELIVERY CREW")
        appendLine("----------------------------------------------------------------")
        shifts.forEach { s ->
            appendLine("• ${s.windowLabel} — ${s.stationTitle}: ${s.leadCollaborator.ifBlank { "Unassigned" }} [${s.status}]")
        }
    }.trimEnd()

    fun evaluateDriverManifestSafety(rows: List<WinterDriverManifestRowKt>): DriverManifestSafetyKt {
        var youthSeats = 0
        var adults = 0
        var conflict = false
        var verified = rows.isNotEmpty()
        rows.forEach { r ->
            youthSeats += maxOf(0, r.youthSeatsAssigned)
            adults += maxOf(1, r.adultCountInVehicle)
            if (r.adultCountInVehicle == 1 && r.youthSeatsAssigned == 1) conflict = true
            if (!r.yptAndInsuranceVerified) verified = false
        }
        return DriverManifestSafetyKt(youthSeats, adults, conflict, verified)
    }

    fun buildWinterDriverManifestText(outingName: String, rows: List<WinterDriverManifestRowKt>): String {
        val s = evaluateDriverManifestSafety(rows)
        return buildString {
            appendLine("TROOP 377 ADULT DRIVER & TRAILHEAD MANIFEST (ZERO YOUTH PII)")
            appendLine("Outing: $outingName")
            appendLine("Youth Seats: ${s.totalYouthSeats} | Adults: ${s.totalAdults} | No-1-on-1 Check: ${if (s.hasOneOnOneConflict) "ALERT — FIX 1-ON-1 CAR" else "PASS"}")
            appendLine("------------------------------------------------------------")
            if (rows.isEmpty()) {
                append("No adult drivers added yet.")
            } else {
                rows.forEachIndexed { idx, r ->
                    appendLine("${idx + 1}. ${r.driverName} — ${r.vehicleLabel} [${r.leg.uppercase()}] | Adults: ${r.adultCountInVehicle} | Youth Seats: ${r.youthSeatsAssigned} | ${if (r.yptAndInsuranceVerified) "YPT/Ins OK" else "Verify"}")
                }
            }
        }.trimEnd()
    }
}
