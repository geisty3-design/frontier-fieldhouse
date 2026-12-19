package com.chadgeist.frontierfieldhouse.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.content.FileProvider
import com.chadgeist.frontierfieldhouse.model.DroppedYouthOutreachState
import com.chadgeist.frontierfieldhouse.model.FieldhouseDomainLogic
import com.chadgeist.frontierfieldhouse.model.FieldhouseState
import com.chadgeist.frontierfieldhouse.model.FrontierUnit
import com.chadgeist.frontierfieldhouse.model.PolicyReferenceCard
import com.chadgeist.frontierfieldhouse.model.ScouterProfileOverride
import com.chadgeist.frontierfieldhouse.model.UnitContactEntry
import com.chadgeist.frontierfieldhouse.model.UnitLeader
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.LocalDate

/**
 * Pure Kotlin zero-dependency ISO/IEC 18004 QR Code Matrix Generator (Byte Mode, ECC Level L).
 * Supports Versions 1..14 (up to 450 UTF-8 bytes) 100% offline.
 */
object QrCodeGenerator {

    private data class VersionSpec(
        val version: Int,
        val totalCodewords: Int,
        val ecCodewordsPerBlock: Int,
        val group1Blocks: Int,
        val group1DataCodewords: Int,
        val group2Blocks: Int,
        val group2DataCodewords: Int,
        val alignmentCenters: IntArray
    )

    private val SPECS_L = listOf(
        VersionSpec(1, 26, 7, 1, 19, 0, 0, intArrayOf()),
        VersionSpec(2, 44, 10, 1, 34, 0, 0, intArrayOf(6, 18)),
        VersionSpec(3, 70, 15, 1, 55, 0, 0, intArrayOf(6, 22)),
        VersionSpec(4, 100, 20, 1, 80, 0, 0, intArrayOf(6, 26)),
        VersionSpec(5, 134, 26, 1, 108, 0, 0, intArrayOf(6, 30)),
        VersionSpec(6, 172, 18, 2, 68, 0, 0, intArrayOf(6, 34)),
        VersionSpec(7, 196, 20, 2, 78, 0, 0, intArrayOf(6, 22, 38)),
        VersionSpec(8, 242, 24, 2, 97, 0, 0, intArrayOf(6, 24, 42)),
        VersionSpec(9, 292, 30, 2, 116, 0, 0, intArrayOf(6, 26, 46)),
        VersionSpec(10, 346, 18, 2, 68, 2, 69, intArrayOf(6, 28, 50)),
        VersionSpec(11, 404, 20, 4, 81, 0, 0, intArrayOf(6, 30, 54)),
        VersionSpec(12, 466, 24, 2, 92, 2, 93, intArrayOf(6, 32, 58)),
        VersionSpec(13, 532, 26, 4, 107, 0, 0, intArrayOf(6, 34, 62)),
        VersionSpec(14, 581, 30, 3, 115, 1, 116, intArrayOf(6, 26, 46, 66))
    )

    private fun gfMul(x: Int, y: Int): Int {
        var z = 0
        for (i in 7 downTo 0) {
            z = (z shl 1) xor ((z ushr 7) * 0x11d)
            z = z xor (((y ushr i) and 1) * x)
        }
        return z
    }

    private fun rsDivisor(degree: Int): IntArray {
        val res = IntArray(degree)
        res[degree - 1] = 1
        var root = 1
        for (i in 0 until degree) {
            for (j in 0 until degree) {
                res[j] = gfMul(res[j], root)
                if (j + 1 < degree) res[j] = res[j] xor res[j + 1]
            }
            root = gfMul(root, 0x02)
        }
        return res
    }

    private fun rsRemainder(data: IntArray, divisor: IntArray): IntArray {
        val res = IntArray(divisor.size)
        for (b in data) {
            val factor = b xor res[0]
            for (k in 0 until res.size - 1) res[k] = res[k + 1]
            res[res.size - 1] = 0
            for (i in divisor.indices) {
                res[i] = res[i] xor gfMul(divisor[i], factor)
            }
        }
        return res
    }

    private fun getBit(x: Int, i: Int): Boolean = ((x ushr i) and 1) != 0

    fun encodeMatrix(input: String): Array<BooleanArray> {
        val rawBytes = input.toByteArray(Charsets.UTF_8)
        val utf8 = if (rawBytes.size > 450) {
            IntArray(450) { idx -> if (idx < 447) (rawBytes[idx].toInt() and 0xFF) else 46 }
        } else {
            IntArray(rawBytes.size) { rawBytes[it].toInt() and 0xFF }
        }

        val spec = SPECS_L.firstOrNull { s ->
            val capCw = s.group1Blocks * s.group1DataCodewords + s.group2Blocks * s.group2DataCodewords
            val headerBits = 4 + if (s.version <= 9) 8 else 16
            ((capCw * 8 - headerBits) / 8) >= utf8.size
        } ?: SPECS_L.last()

        val dataCapCw = spec.group1Blocks * spec.group1DataCodewords + spec.group2Blocks * spec.group2DataCodewords
        val bits = ArrayList<Int>(dataCapCw * 8)
        fun pushBits(value: Int, len: Int) {
            for (i in len - 1 downTo 0) bits.add((value ushr i) and 1)
        }

        pushBits(0b0100, 4)
        pushBits(utf8.size, if (spec.version <= 9) 8 else 16)
        for (b in utf8) pushBits(b, 8)
        pushBits(0, minOf(4, dataCapCw * 8 - bits.size))
        while (bits.size % 8 != 0) bits.add(0)

        val dataBytes = ArrayList<Int>(dataCapCw)
        var idx = 0
        while (idx < bits.size) {
            var byteVal = 0
            for (j in 0 until 8) byteVal = (byteVal shl 1) or bits[idx + j]
            dataBytes.add(byteVal)
            idx += 8
        }
        var padToggle = true
        while (dataBytes.size < dataCapCw) {
            dataBytes.add(if (padToggle) 0xEC else 0x11)
            padToggle = !padToggle
        }

        val divisor = rsDivisor(spec.ecCodewordsPerBlock)
        val dataBlocks = ArrayList<IntArray>()
        val ecBlocks = ArrayList<IntArray>()
        var offset = 0
        repeat(spec.group1Blocks) {
            val blk = IntArray(spec.group1DataCodewords) { dataBytes[offset + it] }
            offset += spec.group1DataCodewords
            dataBlocks.add(blk)
            ecBlocks.add(rsRemainder(blk, divisor))
        }
        repeat(spec.group2Blocks) {
            val blk = IntArray(spec.group2DataCodewords) { dataBytes[offset + it] }
            offset += spec.group2DataCodewords
            dataBlocks.add(blk)
            ecBlocks.add(rsRemainder(blk, divisor))
        }

        val allCodewords = ArrayList<Int>(spec.totalCodewords)
        val maxDataLen = maxOf(spec.group1DataCodewords, spec.group2DataCodewords)
        for (i in 0 until maxDataLen) {
            for (blk in dataBlocks) if (i < blk.size) allCodewords.add(blk[i])
        }
        for (i in 0 until spec.ecCodewordsPerBlock) {
            for (blk in ecBlocks) allCodewords.add(blk[i])
        }

        val size = spec.version * 4 + 17
        val modules = Array(size) { BooleanArray(size) }
        val isFunc = Array(size) { BooleanArray(size) }

        fun setFunc(r: Int, c: Int, dark: Boolean) {
            if (r in 0 until size && c in 0 until size) {
                modules[r][c] = dark
                isFunc[r][c] = true
            }
        }

        fun drawFinder(topR: Int, leftC: Int) {
            for (dr in -1..7) {
                for (dc in -1..7) {
                    val dist = maxOf(kotlin.math.abs(dr - 3), kotlin.math.abs(dc - 3))
                    setFunc(topR + dr, leftC + dc, dist != 2 && dist != 4)
                }
            }
        }
        drawFinder(0, 0)
        drawFinder(0, size - 7)
        drawFinder(size - 7, 0)

        for (i in 8 until size - 8) {
            setFunc(6, i, i % 2 == 0)
            setFunc(i, 6, i % 2 == 0)
        }

        val centers = spec.alignmentCenters
        for (i in centers.indices) {
            for (j in centers.indices) {
                if ((i == 0 && j == 0) ||
                    (i == 0 && j == centers.lastIndex) ||
                    (i == centers.lastIndex && j == 0)
                ) continue
                for (dr in -2..2) {
                    for (dc in -2..2) {
                        setFunc(
                            centers[i] + dr,
                            centers[j] + dc,
                            maxOf(kotlin.math.abs(dr), kotlin.math.abs(dc)) != 1
                        )
                    }
                }
            }
        }

        setFunc(size - 8, 8, true)

        fun drawFormatBits(mask: Int) {
            val data = (0b01 shl 3) or mask
            var rem = data
            repeat(10) { rem = (rem shl 1) xor ((rem ushr 9) * 0x537) }
            val fmt = ((data shl 10) or rem) xor 0x5412

            for (i in 0..5) setFunc(i, 8, getBit(fmt, i))
            setFunc(7, 8, getBit(fmt, 6))
            setFunc(8, 8, getBit(fmt, 7))
            setFunc(8, 7, getBit(fmt, 8))
            for (i in 9..14) setFunc(8, 14 - i, getBit(fmt, i))

            for (i in 0..7) setFunc(8, size - 1 - i, getBit(fmt, i))
            for (i in 8..14) setFunc(size - 15 + i, 8, getBit(fmt, i))
        }
        drawFormatBits(0)

        if (spec.version >= 7) {
            var rem = spec.version
            repeat(12) { rem = (rem shl 1) xor ((rem ushr 11) * 0x1F25) }
            val verBits = (spec.version shl 12) or rem
            for (i in 0 until 18) {
                val bit = getBit(verBits, i)
                val a = size - 11 + (i % 3)
                val b = i / 3
                setFunc(a, b, bit)
                setFunc(b, a, bit)
            }
        }

        var bitIdx = 0
        val totalBits = allCodewords.size * 8
        var right = size - 1
        while (right >= 1) {
            if (right == 6) right = 5
            for (vert in 0 until size) {
                for (j in 0..1) {
                    val c = right - j
                    val upward = ((right + 1) and 2) == 0
                    val r = if (upward) size - 1 - vert else vert
                    if (!isFunc[r][c] && bitIdx < totalBits) {
                        val cw = allCodewords[bitIdx ushr 3]
                        modules[r][c] = getBit(cw, 7 - (bitIdx and 7))
                        bitIdx++
                    }
                }
            }
            right -= 2
        }

        for (r in 0 until size) {
            for (c in 0 until size) {
                if (!isFunc[r][c] && (r + c) % 2 == 0) {
                    modules[r][c] = !modules[r][c]
                }
            }
        }
        drawFormatBits(0)
        return modules
    }
}

data class AndroidCoachingPlaybook(
    val id: String,
    val badge: String,
    val title: String,
    val strengthsPrompt: String,
    val goalPrompt: String,
    val followUpPrompt: String
) {
    fun buildLeaderNote(unit: FrontierUnit): String {
        val named = unit.leaders
            .map { it.name.trim() }
            .filter { it.isNotBlank() && !it.contains("Placeholder", true) && !it.contains("Tap Edit", true) }
        val salutation = if (named.isNotEmpty()) named.take(2).joinToString(" & ") else "${unit.name} Leadership Team"
        return "Hi $salutation — thank you for all the energy you put into ${unit.name}! Checking in on our collaborative goal ($title): $goalPrompt Let me know how Frontier District or I can help make things easy for your volunteer team. Yours in Scouting, Chad"
    }
}

data class UnitScheduleInsightKt(
    val unit: FrontierUnit,
    val daysSinceContact: Long?,
    val daysUntilMeeting: Int?, // 0 = Tonight, 1 = Tomorrow
    val priorityScore: Long
)

object FieldhouseCoachingAndReport {

    val PLAYBOOKS = listOf(
        AndroidCoachingPlaybook(
            id = "usp-renewal-2027",
            badge = "Renewal Goal",
            title = "Jan 1 Active Renewal & Feb 2028 Common Cycle",
            strengthsPrompt = "Committed volunteer follow-through keeping returning families connected ahead of the Jan 1 active-registration transition.",
            goalPrompt = "Confirm remaining youth & two-deep adult renewals in my.scouting (no post-Dec 31 grace period) and orient committee on the common February 2028 unit renewal timeline.",
            followUpPrompt = "Check with Frontier DE Abby Wertman on any pending paid-roster sync items."
        ),
        AndroidCoachingPlaybook(
            id = "usp-aol-bridging",
            badge = "Bridging Goal",
            title = "AOL-to-Troop Crossover & Friendly Visit Plan",
            strengthsPrompt = "Supportive youth-focused partnership helping Arrow of Light Scouts feel welcomed into Scouts BSA.",
            goalPrompt = "Coordinate winter Troop visit / campout invitation for AOL families (and share nearby active Frontier Troop options if any family needs a different meeting-night fit).",
            followUpPrompt = "Confirm target crossover celebration date and troop youth host patrol."
        ),
        AndroidCoachingPlaybook(
            id = "usp-spring-recruiting",
            badge = "Growth Goal",
            title = "Bring-a-Buddy Night & New Family Welcome",
            strengthsPrompt = "Warm, hands-on Scout program that makes visiting youth and parents feel immediately included.",
            goalPrompt = "Pick one low-stress Bring-a-Buddy activity night on the spring calendar and assign a parent greeter to welcome visiting families.",
            followUpPrompt = "Share Frontier District flier/yard-sign request with DE Abby Wertman two weeks prior."
        ),
        AndroidCoachingPlaybook(
            id = "usp-shared-committee",
            badge = "Leadership Goal",
            title = "Shared Committee Load & Key 3 Succession",
            strengthsPrompt = "Dedicated core leaders modeling Scout Spirit and Youth Protection / SAFEguarding vigilance.",
            goalPrompt = "Break one upcoming unit event or administrative role into bite-sized parent helper tasks so Key 3 leaders avoid burnout.",
            followUpPrompt = "Share one-task parent ask sheet and check in after next committee huddle."
        )
    )

    /** 1 = Monday .. 7 = Sunday matching java.time.DayOfWeek.value */
    fun inferIsoDayOfWeek(meetingNight: String): Int? {
        val lower = meetingNight.lowercase()
        return when {
            lower.contains("mon") -> 1
            lower.contains("tue") -> 2
            lower.contains("wed") -> 3
            lower.contains("thu") -> 4
            lower.contains("fri") -> 5
            lower.contains("sat") -> 6
            lower.contains("sun") -> 7
            else -> null
        }
    }

    fun computeScheduleInsights(
        units: List<FrontierUnit>,
        contacts: List<UnitContactEntry>,
        today: LocalDate = LocalDate.now()
    ): List<UnitScheduleInsightKt> {
        val todayIso = today.dayOfWeek.value // 1..7
        return units.map { u ->
            val latest = contacts.filter { it.unitId == u.id }.maxByOrNull { it.contactDate }?.contactDate
            val daysSince = FieldhouseDomainLogic.daysSinceContact(latest, today)
            val meetIso = inferIsoDayOfWeek(u.meetingNight)
            val daysUntil = meetIso?.let { (it - todayIso + 7) % 7 }
            val ageScore = (daysSince ?: 45L) * 2L
            val proxBonus = when (daysUntil) {
                0 -> 18L
                1 -> 12L
                null -> 0L
                else -> maxOf(0L, (7 - daysUntil) * 2L)
            }
            UnitScheduleInsightKt(u, daysSince, daysUntil, ageScore + proxBonus)
        }
    }

    fun openGoogleMapsNavigation(context: Context, locationOrAddress: String) {
        val clean = locationOrAddress.replace(Regex("\\(.*?\\)"), "").trim()
        val query = Uri.encode("$clean Hawk Mountain Council PA".trim())
        val geoIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$query")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(geoIntent)
        } catch (_: Exception) {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.google.com/maps/search/?api=1&query=$query")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(webIntent) }
        }
    }

    fun buildMonthlyFrontierReport(state: FieldhouseState): String {
        val today = LocalDate.now().toString()
        val rec = state.commissionerRecognition
        val insights = computeScheduleInsights(state.units, state.contacts)
        val currentUnder25 = insights.count { it.daysSinceContact != null && it.daysSinceContact < 25L }
        val unsyncedCount = state.contacts.count { !it.syncedToMyScouting }
        val uspDone = rec.unitServicePlanCheckins.values.sumOf { it.coerceIn(0, 2) }
        val out = state.droppedYouthOutreach

        val prof = state.profileOverride

        return buildString {
            appendLine("# FRONTIER DISTRICT MONTHLY FIELD OPERATIONS REPORT")
            appendLine("Prepared By: ${prof.name} (BSA ID: ${prof.bsaId})")
            appendLine("District / Council: ${prof.district} • ${prof.council}")
            appendLine("Report Date: $today")
            appendLine("Privacy Guardrail: Non-MBC Frontier District rollup. Zero youth PII and zero confidential unit struggles included.")
            appendLine("------------------------------------------------------------")
            appendLine()
            appendLine("## 1. 6-Unit Commissioner Portfolio Summary")
            appendLine("• Units Current (<25 Days): $currentUnder25 / ${state.units.size}")
            appendLine("• Pending my.scouting Queue: $unsyncedCount contact(s)")
            insights.forEach { ins ->
                val u = ins.unit
                val totalLogs = state.contacts.count { it.unitId == u.id }
                val usp = rec.unitServicePlanCheckins[u.id] ?: 0
                val delta = FieldhouseV310Logic.computeHealthTrendDelta(u)
                val deltaTag = when {
                    delta > 0.0 -> "+${"%.1f".format(delta)}"
                    delta < 0.0 -> "%.1f".format(delta)
                    else -> "0.0"
                }
                val status = when {
                    ins.daysSinceContact == null -> "No log"
                    ins.daysSinceContact < 25L -> "Current (${ins.daysSinceContact}d)"
                    else -> "Due (${ins.daysSinceContact}d)"
                }
                appendLine("  - ${u.name} (${u.meetingNight}): $status | Contacts: $totalLogs/${u.annualTargetContacts} | Pulse: ${"%.1f".format(u.health.average)}/5 (90d $deltaTag) | USP: $usp/2")
            }
            appendLine()
            appendLine("## 2. Commissioner Award of Excellence & Arrowhead Progress")
            appendLine("• Roundtables Contributed / Attended: ${rec.roundtablesAttendedThisYear} / 9+ target")
            appendLine("• Bi-Annual Unit Service Plan Reviews: $uspDone / ${state.units.size * 2}")
            appendLine("• SAFEguarding / YPT Valid Through: ${rec.yptExpirationDate} | Latest CED: ${rec.continuingEdDate}")
            appendLine()
            appendLine("## 3. Frontier Dropped-Youth Outreach & AOL Bridging (Packs 307, 333, 358 & 585)")
            appendLine("• Total Families Contacted: ${out.totalContacted} (Aggregate Only — No Youth PII)")
            appendLine("• Active Paid Renewal Needing Council Sync: ${out.activePaidRenewalNeedsSync}")
            appendLine("• Bounced Emails Queued for Phone/Text: ${out.bouncedEmailsForPhoneText}")
            appendLine("• Confirmed Stepping Back / Moved: ${out.confirmedSteppingBackOrMoved}")
            appendLine("• Awaiting Family Reply: ${out.awaitingReply}")
            val totalAol = state.aolCrossover.packs.sumOf { it.aolDenCount }
            val visitsDone = state.aolCrossover.packs.count { it.troopVisitCompleted }
            appendLine("• AOL Crossover Pipeline: $totalAol AOL Scouts across 4 Packs ($visitsDone/4 Troop Visits Completed)")
            appendLine()
            appendLine("## 4. Frontier Roundtable & District Activities")
            appendLine("• Next 2nd Wednesday: ${state.roundtable.nextMeetingDate} @ ${state.roundtable.location}")
            appendLine("• Featured Workshop: ${state.roundtable.workshopBreakoutTopic}")
            state.districtActivities.filter { it.isFrontier }.forEach { act ->
                val done = act.checklist.count { it.completed }
                val pct = if (act.checklist.isNotEmpty()) (done * 100) / act.checklist.size else 100
                appendLine("  - ${act.title} (${act.dateLabel}): ${act.stage} | ${act.patrolCount} Patrols | $pct% Ready")
            }
        }
    }

    data class PolicyRedlineComparisonKt(
        val before2027: String,
        val starting2027: String
    )

    fun getPolicyRedlineComparison(card: PolicyReferenceCard): PolicyRedlineComparisonKt {
        val t = "${card.id} ${card.title}".lowercase()
        return when {
            t.contains("female") || t.contains("two-deep") || t.contains("twodeep") -> PolicyRedlineComparisonKt(
                before2027 = "Female adult 21+ leader required on ALL activities with female youth (including daytime-only hikes); ambiguity around MBC Code 42 counting for two-deep.",
                starting2027 = "Registered female 21+ leader required specifically on OVERNIGHT activities with female youth. Two-deep 21+ applies to the activity as a whole; MBC-only (Code 42) never counts."
            )
            t.contains("scooter") || t.contains("prohibited") -> PolicyRedlineComparisonKt(
                before2027 = "E-bikes prohibited in Scouting activities; motorized e-scooters frequently asked about at campouts.",
                starting2027 = "Motorized e-scooters are explicitly added to the GTSS Prohibited Activities list alongside e-bikes."
            )
            t.contains("tent") || t.contains("transport") || t.contains("truddy") -> PolicyRedlineComparisonKt(
                before2027 = "Frequent parent confusion over tenting with own child in Scouts BSA vs. Cub Scouts or driving single non-family Scouts.",
                starting2027 = "In Scouts BSA, ALL adults (including parents) tent separately from youth. Youth tent same-gender within 2-yr age gap; no 1-on-1 in vehicles; mixed-gender 'truddy' of 3 permitted."
            )
            t.contains("short-term") || t.contains("stca") -> PolicyRedlineComparisonKt(
                before2027 = "Short-Term Camp Administrator (STCA) certification required more frequent renewal cycles.",
                starting2027 = "Starting Jan 2027, STCA recertification moves to a 5-year certificate validity window."
            )
            t.contains("grandfather") || t.contains("7.0.4.3") || t.contains("advancement") -> PolicyRedlineComparisonKt(
                before2027 = "Confusion at Jan 1 requirement updates over whether underway Scouts must restart badges or ranks.",
                starting2027 = "Under GTA 4.0.0.1 & 7.0.4.3, Scouts already underway before Jan 1, 2027 may finish that current rank or badge under prior rules; new starts on/after Jan 1 use 2027 rules."
            )
            else -> PolicyRedlineComparisonKt(
                before2027 = "Legacy 60-day post-expiration membership grace periods and staggered charter renewal confusion.",
                starting2027 = "Grace periods ended Dec 31, 2026 — active unexpired registration required Jan 1, 2027, transitioning toward common February 2028 unit renewal cycle."
            )
        }
    }

    fun buildDetailedUnitAssessmentText(
        unit: FrontierUnit,
        annualContacts: Int,
        profile: ScouterProfileOverride
    ): String {
        val avg = "%.1f".format(unit.health.average)
        val corLabel = unit.corName.ifBlank { "Chartered Organization Representative (Verify name)" }
        val corDate = unit.lastCorCheckIn.ifBlank { "Due this quarter" }
        val cal = if (unit.calendarShared) "Shared with families" else "Drafting with committee"
        val bud = if (unit.budgetPlanReady) "Ready" else "In committee review"
        val today = LocalDate.now().toString()

        return buildString {
            appendLine("MY.SCOUTING DETAILED UNIT ASSESSMENT & 30/60/90-DAY COLLABORATIVE PLAN")
            appendLine("Unit: ${unit.name} (${unit.charteredOrg})")
            appendLine("Unit Commissioner: ${profile.name} (BSA ID: ${profile.bsaId}) — ${profile.district}, ${profile.council}")
            appendLine("Assessment Date: $today | Annual Logged Contacts: $annualContacts/${unit.annualTargetContacts}+")
            appendLine("------------------------------------------------------------------")
            appendLine("1. COLLABORATIVE UNIT HEALTH SCORECARD (Avg $avg/5.0):")
            appendLine("   • Membership & Retention: ${unit.health.membership}/5")
            appendLine("   • Volunteer Leadership & Two-Deep Depth: ${unit.health.leadership}/5")
            appendLine("   • Hands-On Outdoor & Meeting Program: ${unit.health.program}/5")
            appendLine("   • Youth Advancement & Recognition Pace: ${unit.health.advancement}/5")
            appendLine("   • Active Registration & Renewal Readiness: ${unit.health.renewalReadiness}/5")
            appendLine()
            appendLine("2. CHARTER PARTNER & GOVERNANCE RELATIONSHIP:")
            appendLine("   • COR / Partner Contact: $corLabel (Last Check-In: $corDate)")
            appendLine("   • Meeting Facility Relationship: ${unit.facilityStatus} (${unit.meetingLocation})")
            appendLine("   • Annual Program Calendar: $cal | Unit Budget Plan: $bud")
            appendLine()
            appendLine("3. COLLABORATIVE 30 / 60 / 90-DAY UNIT SERVICE PLAN:")
            appendLine("   • 30-Day Focus: Confirm 100% active youth & adult registrations (post-Dec 31 grace sunset) and current SAFEguarding/YPT.")
            if (unit.unitType == "Pack") {
                appendLine("   • 60-Day Focus: Support Arrow of Light den troop visit / crossover coordination and spring Bring-a-Buddy night.")
            } else {
                appendLine("   • 60-Day Focus: Support youth-led PLC outing prep (Klondike / HMSR) and Jan 1, 2027 GTA 7.0.4.3 rank/MB transition clarity.")
            }
            append("   • 90-Day Focus: Touch base with Charter Partner ($corLabel) to celebrate unit service impact and recruit 1–2 parent committee helpers.")
        }
    }

    fun buildSanitizedStarterTemplate(state: FieldhouseState): FieldhouseState {
        val nowIso = Instant.now().toString()
        val today = LocalDate.now().toString()
        return state.copy(
            profileOverride = ScouterProfileOverride(
                name = "Frontier Scouter (Edit Profile in Settings)",
                bsaId = "00000000",
                district = "Frontier District",
                council = "Hawk Mountain Council"
            ),
            units = state.units.mapIndexed { idx, u ->
                u.copy(
                    name = if (u.unitType == "Pack") "Pack 10${idx + 1}" else "Troop 10${idx + 1}",
                    number = "10${idx + 1}",
                    charteredOrg = "Charter Partner Organization (Editable)",
                    meetingAddress = "",
                    corName = "",
                    lastCorCheckIn = "",
                    confidentialCoachingNote = "Add collaborative coaching goals after your next unit visit.",
                    leaders = listOf(
                        UnitLeader(
                            id = "tpl-ldr-$idx-1",
                            role = if (u.unitType == "Pack") "Cubmaster" else "Scoutmaster",
                            name = "Unit Leader (Tap Roster to edit)",
                            contactNote = ""
                        ),
                        UnitLeader(
                            id = "tpl-ldr-$idx-2",
                            role = "Committee Chair",
                            name = "Committee Chair (Tap Roster to edit)",
                            contactNote = ""
                        )
                    )
                )
            },
            contacts = emptyList(),
            droppedYouthOutreach = DroppedYouthOutreachState(
                activePaidRenewalNeedsSync = 0,
                confirmedSteppingBackOrMoved = 0,
                bouncedEmailsForPhoneText = 0,
                awaitingReply = 0,
                lastUpdated = today,
                initialsAndUnitNotes = "Aggregate outreach rollup only — strictly zero youth PII."
            ),
            roundtable = state.roundtable.copy(commissionerPrivateNotes = ""),
            updatedAt = nowIso
        )
    }

    private fun wrapPaintLines(paint: Paint, text: String, maxWidth: Float): List<String> {
        val words = text.trim().split(Regex("\\s+"))
        val lines = mutableListOf<String>()
        var current = ""
        for (w in words) {
            val test = if (current.isEmpty()) w else "$current $w"
            if (paint.measureText(test) > maxWidth && current.isNotEmpty()) {
                lines.add(current)
                current = w
            } else {
                current = test
            }
        }
        if (current.isNotEmpty()) lines.add(current)
        return lines
    }

    fun shareRumorBusterPngCard(context: Context, card: PolicyReferenceCard): Boolean {
        return try {
            val cmp = getPolicyRedlineComparison(card)
            val bmp = Bitmap.createBitmap(1080, 1080, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0B1B14") }
            canvas.drawRect(0f, 0f, 1080f, 1080f, bgPaint)

            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F3BE58")
                style = Paint.Style.STROKE
                strokeWidth = 6f
            }
            canvas.drawRoundRect(RectF(36f, 36f, 1044f, 1044f), 42f, 42f, borderPaint)

            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F3BE58")
                textSize = 26f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("SCOUTING AMERICA 2027 RUMOR-BUSTER • ${card.effectiveBadge.uppercase()}", 76f, 112f, badgePaint)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#ECFDF5")
                textSize = 42f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            var y = 178f
            wrapPaintLines(titlePaint, card.title, 920f).take(2).forEach { line ->
                canvas.drawText(line, 76f, y, titlePaint)
                y += 52f
            }

            // Prior / Common Rumor Box
            val beforeTop = y + 16f
            val beforeBoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1B2B23") }
            canvas.drawRoundRect(RectF(72f, beforeTop, 1008f, beforeTop + 215f), 28f, 28f, beforeBoxPaint)

            val labelMuted = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FBBF24")
                textSize = 23f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("PRIOR RULE / COMMON RUMOR:", 104f, beforeTop + 44f, labelMuted)

            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D1FAE5")
                textSize = 27f
            }
            var by = beforeTop + 88f
            wrapPaintLines(bodyPaint, cmp.before2027, 870f).take(3).forEach { line ->
                canvas.drawText(line, 104f, by, bodyPaint)
                by += 37f
            }

            // Official 2027 Redline Box
            val nowTop = beforeTop + 240f
            val nowBoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#133829") }
            canvas.drawRoundRect(RectF(72f, nowTop, 1008f, nowTop + 295f), 28f, 28f, nowBoxPaint)

            val labelGreen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#34D399")
                textSize = 24f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("OFFICIAL 2027 SCOUTING AMERICA REDLINE:", 104f, nowTop + 46f, labelGreen)

            val strongPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 28f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            var ny = nowTop + 92f
            wrapPaintLines(strongPaint, cmp.starting2027, 870f).take(5).forEach { line ->
                canvas.drawText(line, 104f, ny, strongPaint)
                ny += 39f
            }

            val citePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#A7F3D0")
                textSize = 23f
            }
            canvas.drawText("Citation: ${card.citation}", 76f, 945f, citePaint)
            canvas.drawText("Frontier Fieldhouse • Frontier District, Hawk Mountain Council", 76f, 988f, badgePaint)

            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val outFile = File(exportDir, "rumor-buster-${card.id}.png")
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "${card.title} — ${card.citation}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, "Share 2027 Rumor-Buster PNG Card").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun printOnePageSheet(context: Context, title: String, subtitle: String, bodyText: String) {
        val webView = WebView(context)
        val escaped = bodyText
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
        val html = """
            <!doctype html>
            <html>
            <head><meta charset="utf-8"/>
            <style>
              body { font-family: sans-serif; color: #0f1f18; margin: 20px; }
              .hdr { border-bottom: 3px solid #d97706; padding-bottom: 10px; margin-bottom: 14px; }
              h1 { font-size: 18px; margin: 0; }
              .sub { font-size: 11px; color: #475569; margin-top: 4px; }
              pre { white-space: pre-wrap; font-family: monospace; font-size: 11px; background: #f8fafc; border: 1px solid #cbd5e1; border-radius: 10px; padding: 14px; }
            </style>
            </head>
            <body>
              <div class="hdr">
                <h1>$title</h1>
                <div class="sub">$subtitle • Frontier Fieldhouse (Zero Youth PII)</div>
              </div>
              <pre>$escaped</pre>
            </body>
            </html>
        """.trimIndent()
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String?) {
                val pm = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
                val adapter = view.createPrintDocumentAdapter("Frontier_Fieldhouse_Sheet")
                pm.print(title, adapter, PrintAttributes.Builder().build())
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }

    fun copyAndOpenGoogleDoc(context: Context, label: String, reportText: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, reportText))
        val docIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://docs.new")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(docIntent) }
    }
}
