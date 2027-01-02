package com.chadgeist.frontierfieldhouse.util

import android.content.Context
import com.chadgeist.frontierfieldhouse.data.FieldhouseSeedAndCodec
import com.chadgeist.frontierfieldhouse.model.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.Instant
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

data class OutingBudgetBreakdownKt(
    val totalHeadcount: Int,
    val campsiteFee: Int,
    val grubTotal: Int,
    val perPatrolGrubEnvelope: Int,
    val gasAndPropane: Int,
    val programSupplies: Int,
    val grandTotal: Int,
    val exactPerPerson: Double,
    val recommendedPerScoutFee: Int,
    val perVehicleGasShare: Int
)

data class WizardInputsKt(
    val scenario: String = "leadership", // "leadership" | "transport" | "tenting" | "advancement"
    val isOvernight: Boolean = false,
    val hasFemaleYouth: Boolean = true,
    val reg21LeadersNonMbc: Int = 2,
    val regFemale21Leaders: Int = 0,
    val countingMbcOnlyCode42: Boolean = false,
    val isParentOnlyOwnChild: Boolean = false,
    val adultsInVehicle: Int = 1,
    val youthInVehicle: Int = 2,
    val allSeatbeltsWorking: Boolean = true,
    val programLevel: String = "Scouts BSA", // "Scouts BSA" | "Cub Scouts"
    val adultSharingWithOwnChild: Boolean = false,
    val youthSameGender: Boolean = true,
    val youthAgeGapYears: Int = 1,
    val mixedGenderBuddySize: Int = 3,
    val startedBeforeJan1_2027: Boolean = true,
    val startingNextRankOrNewBadge: Boolean = false,
    val registrationInGraceWindow2027: Boolean = false
)

data class WizardEvaluationKt(
    val compliant: Boolean,
    val headline: String,
    val explanation: String,
    val citation: String
)

data class OfflineVaultSnapshotKt(
    val id: String,
    val label: String,
    val savedAt: String,
    val unitsCount: Int,
    val contactsCount: Int,
    val payloadJson: String
)

object FieldhouseV310Logic {

    private val baselineOffsets = mapOf(
        "pack-307" to (0.0 to 0.0),
        "pack-333" to (0.0 to 0.0),
        "pack-358" to (0.0 to 0.0),
        "troop-358" to (0.0 to 0.0),
        "pack-585" to (0.0 to 0.0),
        "troop-585" to (0.0 to 0.0)
    )

    fun getEffectiveHealthHistory(unit: FrontierUnit): List<UnitHealthSnapshot> {
        val currentAvg = unit.health.average
        if (unit.healthHistory.size >= 2) {
            val last = unit.healthHistory.last()
            if (abs(last.average - currentAvg) < 0.01) {
                return unit.healthHistory
            }
            return unit.healthHistory.takeLast(11) + UnitHealthSnapshot(
                date = LocalDate.now().toString(),
                average = currentAvg,
                health = unit.health
            )
        }
        val (octDelta, novDelta) = baselineOffsets[unit.id] ?: (0.0 to 0.0)
        fun clamp(v: Double): Double = ((v.coerceIn(1.0, 5.0) * 100.0).roundToInt()) / 100.0
        return listOf(
            UnitHealthSnapshot("2026-10", clamp(currentAvg + octDelta), unit.health),
            UnitHealthSnapshot("2026-11", clamp(currentAvg + novDelta), unit.health),
            UnitHealthSnapshot("2026-12", clamp(currentAvg), unit.health)
        )
    }

    fun recordHealthSnapshot(unit: FrontierUnit, nextHealth: HealthPulse): List<UnitHealthSnapshot> {
        val hist = getEffectiveHealthHistory(unit)
        val today = LocalDate.now().toString()
        val withoutToday = hist.filterNot { it.date == today }
        return withoutToday.takeLast(11) + UnitHealthSnapshot(
            date = today,
            average = nextHealth.average,
            health = nextHealth
        )
    }

    fun computeHealthTrendDelta(unit: FrontierUnit): Double {
        val hist = getEffectiveHealthHistory(unit)
        if (hist.size < 2) return 0.0
        return (((hist.last().average - hist.first().average) * 100.0).roundToInt()) / 100.0
    }

    fun formatFrontierTroopDirectoryText(
        pipeline: AolCrossoverPipelineState,
        profile: ScouterProfileOverride
    ): String = buildString {
        appendLine("FRONTIER DISTRICT — SCOUTS BSA TROOP OPEN-HOUSE & AOL BRIDGING OPTIONS")
        appendLine("Every Arrow of Light Scout deserves the right meeting-night and troop fit! Families are encouraged to visit 2+ troops before crossover:")
        appendLine()
        pipeline.troopDirectory.forEach { t ->
            appendLine("• ${t.troopName} (${t.unitModel})")
            appendLine("  Meets: ${t.meetingNight} @ ${t.location}")
            appendLine("  Program: ${t.outdoorHighlight}")
        }
        appendLine()
        appendLine("Need an introduction to a Scoutmaster before visiting? Reach out anytime!")
        append("— ${profile.name}, Unit Commissioner (${profile.district}, ${profile.council})")
    }

    fun nextDispatchStatus(current: String): String = when (current) {
        "En Route" -> "On Clock"
        "On Clock" -> "Scored"
        else -> "En Route"
    }

    fun computeSledScore25(items: List<SledInspectionItem>): Int {
        val earned = items.sumOf { if (it.checked) it.points else 0 }
        val maxPts = items.sumOf { it.points }.coerceAtLeast(1)
        return ((earned.toDouble() / maxPts.toDouble()) * 25.0).roundToInt().coerceIn(0, 25)
    }

    fun computeOutingBudget(calc: OutingCalculatorState): OutingBudgetBreakdownKt {
        val totalAdults = calc.registered21PlusLeaders + calc.additionalAdultDrivers
        val totalHeadcount = (calc.youthCount + totalAdults).coerceAtLeast(1)
        val grubTotal = calc.grubmasterPerPersonBudget * totalHeadcount
        val patrolCount = calc.patrolCountForGrub.coerceAtLeast(1)
        val perPatrolGrub = ceil(grubTotal.toDouble() / patrolCount.toDouble()).toInt()
        val grandTotal = calc.campsiteFeeTotal + grubTotal + calc.gasAndPropaneTotal + calc.programSuppliesTotal
        val exactPerPerson = ((grandTotal.toDouble() / totalHeadcount.toDouble()) * 100.0).roundToInt() / 100.0
        val recommendedFee = ceil(grandTotal.toDouble() / totalHeadcount.toDouble()).toInt()
        val perVehicleGas = (calc.gasAndPropaneTotal.toDouble() / calc.vehicles.size.coerceAtLeast(1)).roundToInt()
        return OutingBudgetBreakdownKt(
            totalHeadcount = totalHeadcount,
            campsiteFee = calc.campsiteFeeTotal,
            grubTotal = grubTotal,
            perPatrolGrubEnvelope = perPatrolGrub,
            gasAndPropane = calc.gasAndPropaneTotal,
            programSupplies = calc.programSuppliesTotal,
            grandTotal = grandTotal,
            exactPerPerson = exactPerPerson,
            recommendedPerScoutFee = recommendedFee,
            perVehicleGasShare = perVehicleGas
        )
    }

    fun buildParentOutingPermissionNote(
        calc: OutingCalculatorState,
        budget: OutingBudgetBreakdownKt
    ): String = buildString {
        val totalAdults = calc.registered21PlusLeaders + calc.additionalAdultDrivers
        appendLine("TROOP 377 OUTING & SIGN-UP BRIEF — ${calc.outingName.uppercase()}")
        appendLine("Format: ${if (calc.isOvernight) "Overnight Campout" else "Daytime Outing"} | Planned Roster: ${calc.youthCount} Youth + $totalAdults Adult Leaders/Drivers")
        appendLine("• Trip Fee: $${budget.recommendedPerScoutFee} per participant (covers $${calc.grubmasterPerPersonBudget}/person Patrol Grubmaster meals, site/cabin fee & fuel/propane)")
        appendLine("• Patrol Grubmaster Envelope: ~$${budget.perPatrolGrubEnvelope} per patrol (${calc.patrolCountForGrub} patrols)")
        appendLine("• Transport & Safety: ${calc.vehicles.size} vehicles (${calc.vehicles.sumOf { it.seatbelts }} working seatbelts) · 2027 GTSS Two-Deep & No-1-on-1 verified")
        append("• Reminders: Pack Scout Basic Essentials, weather-layered sleeping/rain gear, filled water bottle, and confirm current AHMR Parts A & B on file.")
    }

    fun buildKey3WelcomeKitText(
        unit: FrontierUnit,
        roundtableDate: String,
        roundtableLocation: String,
        profile: ScouterProfileOverride
    ): String = buildString {
        appendLine("Welcome to Leadership with ${unit.name} (${unit.charteredOrg})!")
        appendLine()
        appendLine("Thank you for stepping up for the Scouts and families of ${unit.name}. Here is a quick 3-step Frontier District starter kit so your first month feels easy:")
        appendLine("1. my.scouting.org Essentials: Confirm SAFEguarding Youth (YPT) is current and check out your bite-sized Position-Specific online modules (+ Hazardous Weather for outdoor leaders).")
        appendLine("2. Frontier District Roundtable (2nd Wednesdays @ 7:00 PM — next: $roundtableDate at $roundtableLocation): Great fellowship, program ideas, and direct district Q&A.")
        appendLine("3. Your Frontier Support Team: I serve as your Unit Commissioner (a friendly sounding board — never an inspector!), working alongside District/RT Commissioner Andy Rimby and Frontier DE Abby Wertman.")
        appendLine()
        appendLine("Let's grab 10 minutes at your convenience so I can hear your goals for ${unit.name}!")
        append("— ${profile.name} (${profile.district}, ${profile.council})")
    }

    fun evaluate2027Wizard(input: WizardInputsKt): WizardEvaluationKt {
        return when (input.scenario) {
            "leadership" -> {
                if (input.countingMbcOnlyCode42 && input.reg21LeadersNonMbc < 2) {
                    WizardEvaluationKt(
                        compliant = false,
                        headline = "STOP — MBC-Only (Code 42) Does Not Count Toward Two-Deep",
                        explanation = "Merit Badge Counselor-only registration (Position Code 42) does not satisfy unit/activity two-deep leadership. You need 2+ registered unit/district adult leaders age 21+ with current YPT.",
                        citation = "Early 2027 Guide to Safe Scouting — Leadership Requirements"
                    )
                } else if (input.reg21LeadersNonMbc < 2) {
                    WizardEvaluationKt(
                        compliant = false,
                        headline = "STOP — Minimum Two Registered 21+ Leaders Required",
                        explanation = "Two registered adult leaders 21 years of age or over are required at all Scouting activities (two-deep applies to the activity as a whole).",
                        citation = "Early 2027 Guide to Safe Scouting — Two-Deep Leadership"
                    )
                } else if (input.isOvernight && input.hasFemaleYouth && input.regFemale21Leaders < 1) {
                    WizardEvaluationKt(
                        compliant = false,
                        headline = "STOP — Overnight Female Youth Requires Registered Female 21+ Leader",
                        explanation = "Under Early 2027 GTSS, overnight activities involving female youth require at least one registered female adult leader age 21+ with current YPT.",
                        citation = "Early 2027 Guide to Safe Scouting — Overnight Female Leadership Rule"
                    )
                } else {
                    val daytimeException = !input.isOvernight && input.hasFemaleYouth && input.regFemale21Leaders == 0
                    WizardEvaluationKt(
                        compliant = true,
                        headline = if (daytimeException) "PASS — Legal for Daytime-Only Activity Under Early 2027 GTSS" else "PASS — Activity Meets 2027 GTSS Two-Deep Leadership",
                        explanation = if (daytimeException) "Early 2027 GTSS narrowed the mandatory registered female 21+ leader rule specifically to overnight activities. With 2+ registered 21+ leaders and no-1-on-1 barriers, this daytime activity is compliant." else "You have 2+ eligible registered 21+ adult leaders (non-MBC-only) and satisfy all overnight leadership rules.",
                        citation = "Early 2027 Guide to Safe Scouting — Leadership & Supervision"
                    )
                }
            }

            "transport" -> {
                if (!input.allSeatbeltsWorking) {
                    WizardEvaluationKt(
                        compliant = false,
                        headline = "STOP — Every Rider Requires a Working Manufacturer Seatbelt",
                        explanation = "Truck beds, cargo areas, e-scooters, and vehicles without an individual working seatbelt per rider are prohibited.",
                        citation = "Early 2027 Guide to Safe Scouting — Transportation & Prohibited Activities"
                    )
                } else if (input.isParentOnlyOwnChild) {
                    WizardEvaluationKt(
                        compliant = true,
                        headline = "PASS — Parent Driving Only Their Own Child Is Permitted",
                        explanation = "No-1-on-1 contact includes an explicit exception for a parent or legal guardian transporting only their own child.",
                        citation = "Guide to Safe Scouting — No One-on-One Contact (Transportation)"
                    )
                } else if (input.adultsInVehicle == 1 && input.youthInVehicle == 1) {
                    WizardEvaluationKt(
                        compliant = false,
                        headline = "STOP — 1-on-1 Adult/Youth Vehicle Conflict",
                        explanation = "A non-parent adult may never drive alone with a single youth. Add a second youth (buddy pair) or a second adult to the vehicle.",
                        citation = "Guide to Safe Scouting — No One-on-One Contact in Vehicles"
                    )
                } else {
                    WizardEvaluationKt(
                        compliant = true,
                        headline = "PASS — Carpool Meets No-1-on-1 & Seatbelt Rules",
                        explanation = "Vehicle avoids 1-on-1 adult/youth isolation and provides working seatbelts for all riders.",
                        citation = "Early 2027 Guide to Safe Scouting — Transportation"
                    )
                }
            }

            "tenting" -> {
                if (input.programLevel == "Scouts BSA" && input.adultSharingWithOwnChild) {
                    WizardEvaluationKt(
                        compliant = false,
                        headline = "STOP — Adults & Youth Never Share Tents in Scouts BSA (Including Parents)",
                        explanation = "The Cub Scout parent/guardian tent-sharing exception ends at crossover. In Scouts BSA, all adults tent separately from all youth.",
                        citation = "Guide to Safe Scouting — Accommodations & Separate Tenting"
                    )
                } else if (!input.youthSameGender) {
                    WizardEvaluationKt(
                        compliant = false,
                        headline = "STOP — Youth Tentmates Must Be Same Gender",
                        explanation = "Mixed-gender youth tenting is prohibited. Youth must tent by same gender (or in solo tents).",
                        citation = "Guide to Safe Scouting — Youth Tenting"
                    )
                } else if (input.youthAgeGapYears >= 2) {
                    WizardEvaluationKt(
                        compliant = false,
                        headline = "STOP — Youth Tentmates Must Be Under a 2-Year Age Difference",
                        explanation = "Youth sharing a tent must have less than a 2-year age gap (0–1 yr difference). Place older/younger Scouts in separate tents or solo tents.",
                        citation = "Guide to Safe Scouting — Youth Tenting (<2-Year Rule)"
                    )
                } else if (input.mixedGenderBuddySize == 2) {
                    WizardEvaluationKt(
                        compliant = false,
                        headline = "STOP — Mixed-Gender Buddy Pair Must Form a 3-Scout 'Truddy'",
                        explanation = "Buddy pairs must be single-gender; when forming a mixed-gender buddy group, three Scouts ('truddy' of 3) are required.",
                        citation = "SAFEguarding Youth — Buddy System & Truddy Rule"
                    )
                } else {
                    WizardEvaluationKt(
                        compliant = true,
                        headline = "PASS — Tenting & Buddy/Truddy Grouping Compliant",
                        explanation = if (input.programLevel == "Cub Scouts" && input.adultSharingWithOwnChild) "In Cub Scouting only, a youth may share a tent with their own parent/legal guardian." else "Separate adult tenting, same-gender youth tenting within <2 years, and buddy/truddy rules are satisfied.",
                        citation = "Guide to Safe Scouting & SAFEguarding Youth — Tenting & Buddy System"
                    )
                }
            }

            else -> {
                if (input.registrationInGraceWindow2027) {
                    WizardEvaluationKt(
                        compliant = false,
                        headline = "STOP — Membership Grace Periods Ended Dec 31, 2026",
                        explanation = "Starting Jan 1, 2027, legacy 60-day grace periods are eliminated. Active, unexpired registration is required to participate and earn advancement.",
                        citation = "Scouting America Jan 1, 2027 Membership Renewal Policy"
                    )
                } else if (input.startedBeforeJan1_2027 && !input.startingNextRankOrNewBadge) {
                    WizardEvaluationKt(
                        compliant = true,
                        headline = "PASS — Grandfathered Under Prior Requirements (GTA 4.0.0.1 / 7.0.4.3)",
                        explanation = "Because the Scout officially began working on this specific rank or merit badge before Jan 1, 2027, they may finish that current rank or badge under prior requirements.",
                        citation = "Guide to Advancement 4.0.0.1 (Ranks) & 7.0.4.3 (Merit Badges)"
                    )
                } else {
                    WizardEvaluationKt(
                        compliant = true,
                        headline = "USE 2027 REQUIREMENTS — New Rank or Badge Started On/After Jan 1, 2027",
                        explanation = "Any new rank advanced to or new merit badge started on or after January 1, 2027 must use the updated January 1, 2027 requirements.",
                        citation = "Guide to Advancement 4.0.0.1 & 7.0.4.3 — Jan 1, 2027 Effective Rules"
                    )
                }
            }
        }
    }

    fun maskConfidentialText(text: String, privacyBlurMode: Boolean): String {
        return if (privacyBlurMode) "•••••••• (Hidden — Tabletop Privacy Shield Active)" else text
    }

    private const val VAULT_META_PREFS = "ffh_vault_meta_v1"
    private const val KEY_LAST_AUTO_VAULT_MS = "last_auto_vault_ms"
    @Volatile
    private var lastAutoVaultSavedMs: Long = 0L

    private fun vaultFile(context: Context): File =
        File(context.filesDir, "frontier_fieldhouse_vault_v1.json")

    fun loadSnapshotVault(context: Context): List<OfflineVaultSnapshotKt> {
        val f = vaultFile(context)
        if (!f.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(f.readText())
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                OfflineVaultSnapshotKt(
                    id = o.optString("id", "snap-$i"),
                    label = o.optString("label", "Checkpoint"),
                    savedAt = o.optString("savedAt", ""),
                    unitsCount = o.optInt("unitsCount", 6),
                    contactsCount = o.optInt("contactsCount", 0),
                    payloadJson = o.optString("payloadJson", "")
                )
            }.filter { it.payloadJson.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    fun saveSnapshotToVault(
        context: Context,
        state: FieldhouseState,
        label: String = "Manual Checkpoint",
        autoThrottleMinutes: Long = 0L
    ): List<OfflineVaultSnapshotKt> {
        val nowMs = System.currentTimeMillis()
        if (autoThrottleMinutes > 0L) {
            if (lastAutoVaultSavedMs == 0L) {
                lastAutoVaultSavedMs = context
                    .getSharedPreferences(VAULT_META_PREFS, Context.MODE_PRIVATE)
                    .getLong(KEY_LAST_AUTO_VAULT_MS, 0L)
            }
            if (lastAutoVaultSavedMs > 0L && nowMs - lastAutoVaultSavedMs < autoThrottleMinutes * 60_000L) {
                return emptyList()
            }
        }

        val existing = loadSnapshotVault(context)
        if (autoThrottleMinutes > 0L && existing.isNotEmpty()) {
            val lastMs = runCatching { Instant.parse(existing.first().savedAt).toEpochMilli() }.getOrDefault(0L)
            if (lastMs > 0L && nowMs - lastMs < autoThrottleMinutes * 60_000L) {
                lastAutoVaultSavedMs = lastMs
                return existing
            }
        }
        val compactState = if (state.platformV400.checkpoints.isNotEmpty()) {
            state.copy(platformV400 = state.platformV400.copy(checkpoints = emptyList()))
        } else state

        val entry = OfflineVaultSnapshotKt(
            id = "snap-$nowMs",
            label = label,
            savedAt = Instant.ofEpochMilli(nowMs).toString(),
            unitsCount = state.units.size,
            contactsCount = state.contacts.size,
            payloadJson = FieldhouseSeedAndCodec.encodeToJson(compactState)
        )
        val updated = (listOf(entry) + existing).take(5)
        lastAutoVaultSavedMs = nowMs
        runCatching {
            context.getSharedPreferences(VAULT_META_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putLong(KEY_LAST_AUTO_VAULT_MS, nowMs)
                .apply()
            val arr = JSONArray().apply {
                updated.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("label", s.label)
                        put("savedAt", s.savedAt)
                        put("unitsCount", s.unitsCount)
                        put("contactsCount", s.contactsCount)
                        put("payloadJson", s.payloadJson)
                    })
                }
            }
            vaultFile(context).writeText(arr.toString())
        }
        return updated
    }
}
