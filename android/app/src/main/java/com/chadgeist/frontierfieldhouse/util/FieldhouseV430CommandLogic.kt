package com.chadgeist.frontierfieldhouse.util

import com.chadgeist.frontierfieldhouse.data.FieldhouseSeedAndCodec
import com.chadgeist.frontierfieldhouse.model.*
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

data class DeliveryDayTotalsKt(
    val totalBays: Int,
    val sortedCount: Int,
    val pickedUpCount: Int,
    val totalGlazedDozens: Int,
    val totalAssortedDozens: Int,
    val totalCoffeeBags: Int
)

data class QrBeamCardSpecKt(
    val id: String,
    val title: String,
    val subtitle: String,
    val payload: String
)

data class PolicyScenarioVerdictKt(
    val level: String, // "PASS" | "CAUTION" | "STOP"
    val headline: String,
    val explanation: String,
    val citation: String,
    val copyableReply: String
)

data class FieldVenueCoordSpecKt(
    val id: String,
    val name: String,
    val address: String,
    val lat: Double,
    val lon: Double,
    val medicalRoutingNote: String
)

data class DaylightAlmanacResultKt(
    val venue: FieldVenueCoordSpecKt,
    val dateIso: String,
    val isDst: Boolean,
    val civilDawnHHMM: String,
    val sunriseHHMM: String,
    val goldenHourStartHHMM: String,
    val sunsetHHMM: String,
    val civilDuskHHMM: String,
    val totalDaylightMinutes: Int,
    val daylightDurationLabel: String
)

object FieldhouseV430CommandLogic {

    val SIX_PORTFOLIO_UNITS = listOf(
        "pack-307" to "Pack 307F",
        "pack-333" to "Pack 333F",
        "pack-358" to "Pack 358B",
        "troop-358" to "Troop 358B",
        "pack-585" to "Pack 585F",
        "troop-585" to "Troop 585F"
    )

    val EAP_INCIDENT_ITEMS = listOf(
        "eap-scene" to "Scene safe & two-deep adult supervision maintained for rest of group",
        "eap-911" to "911 / Camp Ranger / Camp Health Officer notified if urgent care needed",
        "eap-ab" to "AHMR Parts A/B emergency contact & allergy sheet pulled (offline binder)",
        "eap-parent" to "Unit Leader / Parent or Guardian contacted directly by registered adult",
        "eap-incident" to "Scouting America Incident Report filed within required council window"
    )

    val FRONTIER_VENUES = listOf(
        FieldVenueCoordSpecKt(
            id = "hmsr",
            name = "Hawk Mountain Scout Reservation (HMSR)",
            address = "402 Blue Mountain Rd, Schuylkill Haven, PA 17972",
            lat = 40.6360,
            lon = -76.0265,
            medicalRoutingNote = "Camp Health Lodge / Ranger Gate → Schuylkill Haven / Pottsville hospital corridor (dial 911 for EMS gate escort)"
        ),
        FieldVenueCoordSpecKt(
            id = "oley-rt",
            name = "Christ Lutheran Church (Frontier RT)",
            address = "325 Covered Bridge Rd, Oley, PA 19547",
            lat = 40.3887,
            lon = -75.7921,
            medicalRoutingNote = "PA-73 / Covered Bridge Rd → Oley Valley EMS / Reading Hospital corridor (AED & Fellowship Hall main exit)"
        ),
        FieldVenueCoordSpecKt(
            id = "fleetwood-park",
            name = "Fleetwood Community Park (Scout Quest)",
            address = "333 N Main St, Fleetwood, PA 19522",
            lat = 40.4534,
            lon = -75.8174,
            medicalRoutingNote = "Main Pavilion First Aid Tent → Fleetwood EMS / Reading Hospital corridor via PA-662"
        )
    )

    // 1. JAN 1, 2027 CUTOVER & COR TRIAGE (Strictly excludes confidentialCoachingNote)
    fun computeDaysUntilJan1Cutover(today: LocalDate = LocalDate.now()): Int {
        val jan1 = LocalDate.of(2027, 1, 1)
        return maxOf(0, ChronoUnit.DAYS.between(today, jan1).toInt())
    }

    fun buildJan1CorCutoverBriefForDistrict(
        state: FieldhouseState,
        today: LocalDate = LocalDate.now()
    ): String {
        val v430 = state.fieldOpsV430
        val daysLeft = computeDaysUntilJan1Cutover(today)
        var corReady = 0
        var key3Ready = 0
        var totalSyncExceptions = 0

        val rows = SIX_PORTFOLIO_UNITS.map { (uid, badge) ->
            val r = v430.corTriageByUnit[uid] ?: UnitJan1CorTriageItemKt(uid)
            if (r.corSignoffReady) corReady++
            if (r.key3ActiveAndSafeguardingCurrent) key3Ready++
            totalSyncExceptions += r.councilSyncExceptionsCount

            val parts = mutableListOf(
                if (r.corSignoffReady) "COR ✓" else "COR Pending",
                if (r.key3ActiveAndSafeguardingCurrent) "Key-3/SAFEguarding ✓" else "Key-3 Check Needed",
                if (r.feb2028CycleBriefed) "Feb 2028 Cycle Briefed ✓" else "Feb 2028 Brief Pending"
            )
            if (r.councilSyncExceptionsCount > 0) {
                parts.add("${r.councilSyncExceptionsCount} Roster Sync Exception(s)")
            }
            if (r.charterAgreementDate.isNotBlank()) {
                parts.add("Charter Agreement: ${r.charterAgreementDate}")
            }
            "• $badge: ${parts.joinToString(" | ")}"
        }

        return buildString {
            appendLine("FRONTIER DISTRICT (05) — JAN 1, 2027 CUTOVER & COR READINESS BRIEF")
            appendLine("Unit Commissioner: Chad D. Geist (BSA ID: 14690091) | For: Andy Rimby & Abby Wertman")
            appendLine(
                if (daysLeft > 0) {
                    "Countdown: $daysLeft day(s) until Dec 31, 2026 grace-period expiration (Active registration required Jan 1, 2027)"
                } else {
                    "Status: Post-Jan 1, 2027 Active Registration & 2027 GTSS Cutover Active"
                }
            )
            appendLine("Portfolio Paid Renewal Sync Queue: ${state.droppedYouthOutreach.activePaidRenewalNeedsSync}")
            appendLine()
            rows.forEach { appendLine(it) }
            appendLine()
            append("Portfolio Totals: COR Sign-Off $corReady/6 | Key-3 & SAFEguarding $key3Ready/6 | Roster Sync Exceptions: $totalSyncExceptions")
        }
    }

    fun buildGentleUnitJan1CheckInMessage(unitBadge: String): String =
        """
        Hi $unitBadge Key 3 Team — quick supportive check-in ahead of the January 1, 2027 Scouting America cutover!
        1) With membership grace periods ending Dec 31, 2026, let me know if any paid youth/adult renewals are still waiting on council my.scouting roster sync so I can flag them with Abby Wertman.
        2) Happy to verify Key-3 / COR sign-off or walk through the transition toward the common February 2028 unit-managed renewal cycle whenever convenient.
        — Chad Geist, Frontier District Unit Commissioner
        """.trimIndent()

    // 2. FEB 8, 2027 FUNDRAISER DELIVERY-DAY TAILGATE DISPATCH
    fun computeDeliveryDayTotals(bays: List<DeliveryPickupBayLotKt>): DeliveryDayTotalsKt {
        return DeliveryDayTotalsKt(
            totalBays = bays.size,
            sortedCount = bays.count { it.sortedReady },
            pickedUpCount = bays.count { it.pickedUpComplete },
            totalGlazedDozens = bays.sumOf { maxOf(0, it.glazedDozensOrdered) },
            totalAssortedDozens = bays.sumOf { maxOf(0, it.assortedDozensOrdered) },
            totalCoffeeBags = bays.sumOf { maxOf(0, it.coffeeBagsOrdered) }
        )
    }

    fun buildDeliveryDayDispatchText(state: FieldhouseState): String {
        val v430 = state.fieldOpsV430
        val totals = computeDeliveryDayTotals(v430.deliveryDayBays)
        return buildString {
            appendLine("TROOP 377F — FEB 8, 2027 KRISPY KREME & GIVING BEAN DELIVERY-DAY DISPATCH")
            appendLine("Master Truck Count Verified: ${if (v430.masterTruckVerified) "YES ✓" else "Pending Arrival"}")
            appendLine("Pickup Bays Sorted: ${totals.sortedCount}/${totals.totalBays} | Loaded Out: ${totals.pickedUpCount}/${totals.totalBays}")
            appendLine("Totals Across Bays: ${totals.totalGlazedDozens} Glazed Doz • ${totals.totalAssortedDozens} Assorted Doz • ${totals.totalCoffeeBags} Giving Bean Bags")
            appendLine()
            v430.deliveryDayBays.forEach { b ->
                val badge = when {
                    b.pickedUpComplete -> "[LOADED ✓]"
                    b.sortedReady -> "[SORTED]"
                    else -> "[STAGING]"
                }
                val note = if (b.varianceNote.isNotBlank()) " (${b.varianceNote})" else ""
                appendLine("$badge ${b.bayLabel} — Lead: ${b.leadAdult} — ${b.glazedDozensOrdered}G / ${b.assortedDozensOrdered}A doz • ${b.coffeeBagsOrdered} bags$note")
            }
            if (v430.deliveryVarianceSummary.isNotBlank()) {
                appendLine()
                append("Variance / Extra Box Note: ${v430.deliveryVarianceSummary.trim()}")
            }
        }
    }

    fun buildDeliveryDayDispatchHtml(state: FieldhouseState): String {
        val v430 = state.fieldOpsV430
        val totals = computeDeliveryDayTotals(v430.deliveryDayBays)
        fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        val rows = v430.deliveryDayBays.joinToString("\n") { b ->
            val st = when {
                b.pickedUpComplete -> "LOADED ✓"
                b.sortedReady -> "SORTED"
                else -> "STAGING"
            }
            "<tr><td><strong>${esc(b.bayLabel)}</strong></td><td>${esc(b.leadAdult)}</td><td>${b.glazedDozensOrdered} doz</td><td>${b.assortedDozensOrdered} doz</td><td>${b.coffeeBagsOrdered} bags</td><td>$st</td><td>${esc(b.varianceNote.ifBlank { "—" })}</td></tr>"
        }
        return """
            <!DOCTYPE html>
            <html lang="en"><head><meta charset="utf-8"/><title>Troop 377F Feb 8 Delivery-Day Sheet</title>
            <style>body{font-family:sans-serif;margin:24px;color:#0f1f18}table{width:100%;border-collapse:collapse;font-size:13px}th,td{border:1px solid #cbd5e1;padding:8px}th{background:#162921;color:#fef3c7}</style>
            </head><body>
            <h1>Troop 377F — Feb 8, 2027 Delivery-Day Tailgate Dispatch</h1>
            <p>Master Truck Verified: ${if (v430.masterTruckVerified) "YES" else "Pending"} | Glazed: ${totals.totalGlazedDozens} doz • Assorted: ${totals.totalAssortedDozens} doz • Giving Bean: ${totals.totalCoffeeBags} bags</p>
            <table><thead><tr><th>Pickup Bay</th><th>Lead</th><th>Glazed</th><th>Assorted</th><th>Coffee</th><th>Status</th><th>Variance</th></tr></thead><tbody>$rows</tbody></table>
            </body></html>
        """.trimIndent()
    }

    // 3. 100% OFFLINE QR "FIELDHOUSE BEAM" PRESET PAYLOADS
    fun buildQrBeamPresets(state: FieldhouseState): List<QrBeamCardSpecKt> {
        val rt = state.roundtable
        val sj = state.stationJudge
        val stationPayload = if (sj.entries.isNotEmpty()) {
            FieldhouseSeedAndCodec.encodeStationQrPayload(sj.activeStationName, sj.entries)
        } else {
            "FFH1|STATION|${sj.activeStationName.replace("|", " ")}|"
        }
        return listOf(
            QrBeamCardSpecKt(
                id = "oley-rt",
                title = "Oley Roundtable Agenda & Check-In",
                subtitle = "Christ Lutheran Church • 6:15 PM DC / 7:00 PM RT",
                payload = """
                    FRONTIER DISTRICT (05) ROUNDTABLE
                    Date: ${rt.nextMeetingDate} | Venue: ${rt.location}
                    Theme: ${rt.workshopMonthTheme}
                    Breakout: ${rt.workshopBreakoutTopic}
                    6:15 PM Commissioner Staff | 7:00 PM General & Breakouts
                """.trimIndent().take(420)
            ),
            QrBeamCardSpecKt(
                id = "gtss-2027",
                title = "2027 GTSS & GTA Redline Pocket Card",
                subtitle = "Two-Deep • Overnight Female Rule • E-Scooters • GTA 7.0.4.3",
                payload = """
                    2027 SCOUTING AMERICA REDLINES
                    • Two-Deep: 2 reg leaders 21+ w/ YPT (MBC-only does NOT count)
                    • Female 21+ Leader: Required for OVERNIGHT female youth activities
                    • Prohibited: E-bikes & E-scooters banned
                    • Tenting: Adults separate in Scouts BSA; youth <=2 yr gap & same gender
                    • GTA 7.0.4.3: Underway pre-Jan 1, 2027 may finish prior requirements
                """.trimIndent().take(420)
            ),
            QrBeamCardSpecKt(
                id = "troop377-welcome",
                title = "Troop 377F Crossover & Welcome Card",
                subtitle = "Hawk Mountain Council • Frontier District",
                payload = """
                    WELCOME TO TROOP 377F (FRONTIER DISTRICT, HMC)
                    Scout-led outdoor adventure, campouts & 2027 HMSR Summer Camp!
                    Ask ASM / Special Events Chair Chad Geist about AOL visit night,
                    Feb 8 Winter Fundraiser & Jan 31 HMSR Early-Bird Camp Readiness.
                """.trimIndent().take(420)
            ),
            QrBeamCardSpecKt(
                id = "station-scores",
                title = "Station-to-Mayor Offline Score Packet",
                subtitle = "${sj.entries.size} Patrol(s) encoded in FFH1|STATION format",
                payload = stationPayload.take(430)
            )
        )
    }

    // 4. INTERACTIVE 2027 "CAN WE DO THIS?" SIMULATOR
    fun evaluateTentingScenario2027(
        program: String, // "Scouts BSA" | "Cub Scouts"
        adultInTentWithYouth: Boolean,
        adultIsParentOrGuardian: Boolean,
        sameGenderYouth: Boolean,
        olderYouthAge: Int,
        youngerYouthAge: Int,
        soloTent: Boolean
    ): PolicyScenarioVerdictKt {
        val citation = "Early 2027 Guide to Safe Scouting — Youth Protection & Barriers to Abuse (Accommodations)"
        fun verdict(level: String, head: String, exp: String) =
            PolicyScenarioVerdictKt(level, head, exp, citation, "$head: $exp ($citation)")

        if (soloTent && !adultInTentWithYouth) {
            return verdict("PASS", "PASS — Solo Youth Tent Permitted", "A single youth tenting alone satisfies all age-gap and gender separation rules.")
        }
        if (adultInTentWithYouth) {
            if (program == "Scouts BSA") {
                return verdict("STOP", "STOP — Adults Tent Separately in Scouts BSA (Including Parents)", "In Scouts BSA, no adult may share a tent with a youth — even if the adult is the Scout's parent or guardian.")
            }
            return if (adultIsParentOrGuardian) {
                verdict("PASS", "PASS — Cub Scout Parent/Guardian Tenting Exception", "In Cub Scouting ONLY, a parent or legal guardian may share a tent with their own child.")
            } else {
                verdict("STOP", "STOP — Non-Parent Adult Cannot Tent With Youth", "Adults may never tent with unrelated youth in any Scouting America program.")
            }
        }
        if (!sameGenderYouth) {
            return verdict("STOP", "STOP — Separate Tents Required by Gender", "Male and female youth participants may not share the same tent.")
        }
        val gap = abs(olderYouthAge - youngerYouthAge)
        if (gap > 2) {
            return verdict("STOP", "STOP — $gap-Year Age Gap Exceeds 2-Year Youth Tenting Rule", "Youth sharing a tent must be the same gender and within a 2-year age gap; use solo tents or pair closer-age buddies.")
        }
        if (gap == 2) {
            return verdict("CAUTION", "CAUTION — 2-Year Age Difference (Verify Exact Birthdates)", "Confirm exact birthdates satisfy Scouting America's 2-year tenting window or assign a solo tent.")
        }
        return verdict("PASS", "PASS — Same-Gender Youth Within 2-Year Window ($gap yr diff)", "Same-gender youth within the 2-year age window satisfy 2027 Scouting America tenting rules.")
    }

    fun evaluateLeadershipAndActivityScenario2027(
        totalRegistered21PlusAdults: Int,
        mbcOnlyAdultsIncludedAbove: Int,
        isOvernight: Boolean,
        femaleYouthPresent: Boolean,
        registeredFemale21PlusPresentOvernight: Boolean,
        eBikeOrEScooterPlanned: Boolean
    ): PolicyScenarioVerdictKt {
        val citation = "Early 2027 Guide to Safe Scouting — Leadership Requirements & Prohibited Activities"
        fun verdict(level: String, head: String, exp: String) =
            PolicyScenarioVerdictKt(level, head, exp, citation, "$head: $exp ($citation)")

        if (eBikeOrEScooterPlanned) {
            return verdict("STOP", "STOP — E-Scooters & E-Bikes Are Prohibited in 2027 GTSS", "Early 2027 GTSS explicitly adds e-scooters alongside the existing e-bike prohibition.")
        }
        val qualifying = maxOf(0, totalRegistered21PlusAdults - maxOf(0, mbcOnlyAdultsIncludedAbove))
        if (qualifying < 2) {
            return verdict("STOP", "STOP — Only $qualifying Qualifying Unit Leader(s) 21+ (Need 2+)", "Two registered adult leaders 21+ with current YPT/SAFEguarding are required. Merit Badge Counselor-only registration does NOT count toward unit two-deep leadership.")
        }
        if (femaleYouthPresent && isOvernight && !registeredFemale21PlusPresentOvernight) {
            return verdict("STOP", "STOP — Overnight Female Youth Activity Requires Registered Female Leader 21+", "Under the Early 2027 GTSS update, a registered female adult leader 21+ must be present for overnight activities involving female youth.")
        }
        if (femaleYouthPresent && !isOvernight && !registeredFemale21PlusPresentOvernight) {
            return verdict("PASS", "PASS — Daytime-Only Activity Satisfies 2027 Two-Deep Rule", "Early 2027 GTSS updated the mandatory registered female adult leader 21+ requirement specifically to OVERNIGHT activities involving female youth.")
        }
        return verdict("PASS", "PASS — $qualifying Qualifying Leaders 21+ & 2027 GTSS Compliant", "Activity satisfies two-deep unit leadership, overnight gender coverage, and prohibited-device checks.")
    }

    fun evaluateGrandfathering2027(
        itemType: String, // "Rank" | "Merit Badge"
        underwayBeforeJan1_2027: Boolean
    ): PolicyScenarioVerdictKt {
        val citation = "Scouts BSA Jan 1, 2027 Update — Guide to Advancement 7.0.4.3 & 4.0.0.1"
        return if (underwayBeforeJan1_2027) {
            val head = "PASS — Grandfathered on Pre-2027 $itemType Requirements"
            val exp = if (itemType == "Rank") {
                "Scouts actively working on their current rank before Jan 1, 2027 may complete that rank under pre-2027 requirements (then use 2027 requirements for the next rank)."
            } else {
                "Scouts who officially began a Merit Badge before Jan 1, 2027 may finish under the requirements in effect when they started."
            }
            PolicyScenarioVerdictKt("PASS", head, exp, citation, "$head: $exp ($citation)")
        } else {
            val head = "USE 2027 REQUIREMENTS — Started On/After Jan 1, 2027"
            val exp = "Any ${itemType.lowercase()} started on or after January 1, 2027 must use the updated 2027 Scouts BSA requirements."
            PolicyScenarioVerdictKt("CAUTION", head, exp, citation, "$head: $exp ($citation)")
        }
    }

    // 5. 100% OFFLINE NOAA ASTRONOMICAL DAYLIGHT ALMANAC
    private fun isUsEasternDst(date: LocalDate): Boolean {
        val m = date.monthValue
        if (m < 3 || m > 11) return false
        if (m in 4..10) return true
        val firstOfMonth = LocalDate.of(date.year, m, 1)
        val firstDowSundayZero = firstOfMonth.dayOfWeek.value % 7
        return if (m == 3) {
            val secondSunday = 8 + ((7 - firstDowSundayZero) % 7)
            date.dayOfMonth >= secondSunday
        } else {
            val firstSunday = 1 + ((7 - firstDowSundayZero) % 7)
            date.dayOfMonth < firstSunday
        }
    }

    private fun formatMinutesOfDay(minsFloat: Double): String {
        val wrapped = ((minsFloat.roundToInt() % 1440) + 1440) % 1440
        val hh = (wrapped / 60).toString().padStart(2, '0')
        val mm = (wrapped % 60).toString().padStart(2, '0')
        return "$hh:$mm"
    }

    private fun solarEventMinutesLocal(
        latDeg: Double,
        lonDeg: Double,
        doy: Int,
        zenithDeg: Double,
        tzOffsetHours: Int,
        isSunrise: Boolean
    ): Double {
        val rad = Math.PI / 180.0
        val gamma = (2.0 * Math.PI / 365.0) * (doy - 1)
        val eqTime = 229.18 * (
            0.000075 +
                0.001868 * cos(gamma) -
                0.032077 * sin(gamma) -
                0.014615 * cos(2 * gamma) -
                0.040849 * sin(2 * gamma)
            )
        val decl = 0.006918 -
            0.399912 * cos(gamma) +
            0.070257 * sin(gamma) -
            0.006758 * cos(2 * gamma) +
            0.000907 * sin(2 * gamma) -
            0.002697 * cos(3 * gamma) +
            0.00148 * sin(3 * gamma)

        val cosHa = (cos(zenithDeg * rad) / (cos(latDeg * rad) * cos(decl))) -
            tan(latDeg * rad) * tan(decl)
        val haDeg = acos(cosHa.coerceIn(-1.0, 1.0)) / rad
        val signedHa = if (isSunrise) haDeg else -haDeg
        val utcMins = 720.0 - 4.0 * (lonDeg + signedHa) - eqTime
        return utcMins + tzOffsetHours * 60.0
    }

    fun computeOfflineDaylightAlmanac(
        venueId: String,
        dateIso: String
    ): DaylightAlmanacResultKt {
        val venue = FRONTIER_VENUES.firstOrNull { it.id == venueId } ?: FRONTIER_VENUES.first()
        val date = runCatching { LocalDate.parse(dateIso.trim()) }.getOrElse { LocalDate.of(2027, 1, 16) }
        val dst = isUsEasternDst(date)
        val tz = if (dst) -4 else -5
        val doy = date.dayOfYear

        val dawn = solarEventMinutesLocal(venue.lat, venue.lon, doy, 96.0, tz, true)
        val rise = solarEventMinutesLocal(venue.lat, venue.lon, doy, 90.833, tz, true)
        val set = solarEventMinutesLocal(venue.lat, venue.lon, doy, 90.833, tz, false)
        val dusk = solarEventMinutesLocal(venue.lat, venue.lon, doy, 96.0, tz, false)
        val golden = maxOf(rise, set - 45.0)
        val totalMins = maxOf(0, (set - rise).roundToInt())

        return DaylightAlmanacResultKt(
            venue = venue,
            dateIso = date.toString(),
            isDst = dst,
            civilDawnHHMM = formatMinutesOfDay(dawn),
            sunriseHHMM = formatMinutesOfDay(rise),
            goldenHourStartHHMM = formatMinutesOfDay(golden),
            sunsetHHMM = formatMinutesOfDay(set),
            civilDuskHHMM = formatMinutesOfDay(dusk),
            totalDaylightMinutes = totalMins,
            daylightDurationLabel = "${totalMins / 60}h ${totalMins % 60}m"
        )
    }

    // 6. MANUAL SINGLE-EVENT .ICS BUILDER (Strictly manual export — never auto-writes to Google Calendar)
    fun buildManualSingleEventIcs(
        uidSuffix: String,
        title: String,
        dateIso: String,
        startHHMM: String,
        endHHMM: String,
        location: String,
        description: String
    ): String {
        val cleanDate = dateIso.filter { it.isDigit() }.take(8).ifBlank { "20270113" }
        val cleanStart = startHHMM.replace(":", "").padEnd(4, '0').take(4)
        val cleanEnd = endHHMM.replace(":", "").padEnd(4, '0').take(4)
        val stamp = Instant.now().toString().replace(Regex("[-:]"), "").take(15) + "Z"
        fun esc(s: String) = s.replace("\\", "\\\\").replace("\n", "\\n").replace(",", "\\,").replace(";", "\\;")

        return listOf(
            "BEGIN:VCALENDAR",
            "VERSION:2.0",
            "PRODID:-//Frontier Fieldhouse//Scouting Operations//EN",
            "CALSCALE:GREGORIAN",
            "METHOD:PUBLISH",
            "BEGIN:VEVENT",
            "UID:ffh-$uidSuffix-$cleanDate@frontier-fieldhouse",
            "DTSTAMP:$stamp",
            "DTSTART:${cleanDate}T${cleanStart}00",
            "DTEND:${cleanDate}T${cleanEnd}00",
            "SUMMARY:${esc(title)}",
            "LOCATION:${esc(location)}",
            "DESCRIPTION:${esc(description)}",
            "END:VEVENT",
            "END:VCALENDAR"
        ).joinToString("\r\n")
    }
}
