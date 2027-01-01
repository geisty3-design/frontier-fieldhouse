package com.chadgeist.frontierfieldhouse.util

import com.chadgeist.frontierfieldhouse.model.*
import kotlin.math.pow
import kotlin.math.roundToInt

data class OfflineVenueRadioPresetKt(
    val id: String,
    val label: String,
    val primaryChannelSuggestion: String,
    val medicalChannelSuggestion: String,
    val parkingChannelSuggestion: String,
    val deadZoneGuidance: String,
    val radioCheckCadenceSuggestion: String
)

data class UnitOutdoorReadinessRowKt(
    val unitId: String,
    val badgeLabel: String,
    val programType: String,
    val plan: UnitOutdoorCamporeeReadinessPlanKt,
    val checksCompletedCount: Int,
    val isFieldReady: Boolean
)

data class PortfolioOutdoorReadinessSummaryKt(
    val rows: List<UnitOutdoorReadinessRowKt>,
    val registeredUnitsCount: Int,
    val fieldReadyUnitsCount: Int,
    val totalSledsOrPatrolsCount: Int,
    val compactBadge: String
)

data class KlondikeInspectionEvaluationKt(
    val plan: KlondikeSledInspectionPlanKt,
    val passPct: Int,
    val safetyPillarsCount: Int,
    val isInspectionStationReady: Boolean,
    val compactBadge: String
)

data class ColdWeatherSafetyEvaluationKt(
    val plan: ColdWeatherSafetyAndWarmingPlanKt,
    val windChillF: Int,
    val postureCode: String, // "UNSET" | "GREEN" | "AMBER" | "ORANGE" | "RED"
    val postureLabel: String,
    val recommendedAction: String,
    val isWarmingReady: Boolean
)

data class OfflineRadioRelayEvaluationKt(
    val plan: OfflineRadioAndDeadZoneRelayPlanKt,
    val preset: OfflineVenueRadioPresetKt,
    val effectivePrimaryChannel: String,
    val effectiveMedicalChannel: String,
    val effectiveParkingChannel: String,
    val effectiveDeadZones: String,
    val effectiveCheckCadence: String,
    val isCommsPlanComplete: Boolean
)

data class RtOutdoorPromoEvaluationKt(
    val plan: RtOutdoorPromoAndCamporeePlanKt,
    val totalRegisteredUnitsCount: Int,
    val districtParticipationPct: Int,
    val isPromoTableReady: Boolean,
    val compactBadge: String
)

data class Troop377CampsiteDutyEvaluationKt(
    val plan: Troop377CampsiteAndDutyPlanKt,
    val gtssTentingCompliant: Boolean,
    val dutyRosterComplete: Boolean,
    val isCampsiteReady: Boolean,
    val compactBadge: String
)

data class WinterCamping2027PolicyRulingKt(
    val id: String,
    val topicLabel: String,
    val verdictBadge: String,
    val gtssCitation: String,
    val coreRuleSummary: String,
    val fieldChecklist: List<String>
)

object FieldhouseSeason2Wave4Logic {

    val TROOP_377_ADULT_COLLABORATORS: List<String> = listOf(
        "Jenna Savitsky",
        "Caryn",
        "Lauren Brensinger",
        "Ryan Parsons",
        "Chad Geist"
    )

    val OFFLINE_RADIO_VENUE_PRESETS: List<OfflineVenueRadioPresetKt> = listOf(
        OfflineVenueRadioPresetKt(
            id = "hmsr",
            label = "HMSR — Hawk Mountain Scout Reservation",
            primaryChannelSuggestion = "FRS/GMRS Ch 5 (462.6625 MHz) — Event Mayor HQ",
            medicalChannelSuggestion = "FRS/GMRS Ch 9 (462.6375 MHz) — Health Lodge / First Aid",
            parkingChannelSuggestion = "FRS/GMRS Ch 3 (462.6125 MHz) — Main Gate & Trailer Lot",
            deadZoneGuidance = "Lower creek valley & ridge north bowls drop cell service; post midpoint relay radio at Dining Hall / Parade Field.",
            radioCheckCadenceSuggestion = "Top of every hour (:00) from Station Mayors to Mayor HQ"
        ),
        OfflineVenueRadioPresetKt(
            id = "oley-rt",
            label = "Christ Lutheran Church (Oley Roundtable HQ)",
            primaryChannelSuggestion = "FRS/GMRS Ch 1 — Fellowship Hall & Breakout Rooms",
            medicalChannelSuggestion = "FRS/GMRS Ch 9 — Entrance Desk & First Aid Kit",
            parkingChannelSuggestion = "FRS/GMRS Ch 2 — Covered Bridge Rd Parking Lot",
            deadZoneGuidance = "Lower fellowship basement walls attenuate weak carrier signal; step to upstairs narthex or use Church Wi-Fi / SMS fallback.",
            radioCheckCadenceSuggestion = "6:10 PM DC Huddle check & 6:55 PM Roundtable opening bell"
        ),
        OfflineVenueRadioPresetKt(
            id = "blue-mtn-at",
            label = "Blue Mountain / Appalachian Trailhead",
            primaryChannelSuggestion = "FRS/GMRS Ch 7 — Trail Lead & Sweep ASM",
            medicalChannelSuggestion = "FRS/GMRS Ch 9 / 20 — Emergency & Trailhead Extraction",
            parkingChannelSuggestion = "FRS/GMRS Ch 3 — PA-61 / PA-183 Trailhead Staging Lot",
            deadZoneGuidance = "Gap hollows have zero cell bars; ridge rocky overlooks carry strongest LTE + line-of-sight GMRS.",
            radioCheckCadenceSuggestion = "Every 30 min on trail & at every water/junction regroup"
        ),
        OfflineVenueRadioPresetKt(
            id = "custom-field",
            label = "Custom Camporee / Local Park Field",
            primaryChannelSuggestion = "FRS/GMRS Ch 5 — Event HQ & Station Mayors",
            medicalChannelSuggestion = "FRS/GMRS Ch 9 — First Aid & Warming Tent",
            parkingChannelSuggestion = "FRS/GMRS Ch 3 — Check-In & Trailer Staging",
            deadZoneGuidance = "Verify carrier dead zones during Friday setup walk and mark high-ground cell spot.",
            radioCheckCadenceSuggestion = "Every 60 min (:00) plus weather-shift all-call"
        )
    )

    // =========================================================================
    // 1. 6-UNIT CAMPOREE / KLONDIKE / DAY-CAMP OUTDOOR READINESS
    //    (Strictly excludes confidentialCoachingNote!)
    // =========================================================================

    fun evaluatePortfolioOutdoorReadiness(state: FieldhouseState): PortfolioOutdoorReadinessSummaryKt {
        val byUnit = state.season2Wave4Operations.unitOutdoorReadinessByUnit
        val rows = FieldhouseWave5Logic.MY_SIX_PORTFOLIO_SPECS.map { spec ->
            val plan = byUnit[spec.unitId] ?: UnitOutdoorCamporeeReadinessPlanKt(unitId = spec.unitId)
            val checks = (if (plan.registeredForNextDistrictEvent) 1 else 0) +
                (if (plan.coldOrWetWeatherShakedownDone) 1 else 0) +
                (if (plan.twoDeepOutdoorAdultsConfirmed) 1 else 0)
            val ready = plan.registeredForNextDistrictEvent &&
                plan.coldOrWetWeatherShakedownDone &&
                plan.twoDeepOutdoorAdultsConfirmed
            UnitOutdoorReadinessRowKt(
                unitId = spec.unitId,
                badgeLabel = spec.badgeLabel,
                programType = spec.program,
                plan = plan,
                checksCompletedCount = checks,
                isFieldReady = ready
            )
        }

        val regCount = rows.count { it.plan.registeredForNextDistrictEvent }
        val readyCount = rows.count { it.isFieldReady }
        val totalGroups = rows.sumOf { it.plan.sledsOrPatrolsEnteredCount }

        return PortfolioOutdoorReadinessSummaryKt(
            rows = rows,
            registeredUnitsCount = regCount,
            fieldReadyUnitsCount = readyCount,
            totalSledsOrPatrolsCount = totalGroups,
            compactBadge = "$regCount/6 Reg • $readyCount/6 Shakedown Ready"
        )
    }

    fun buildPortfolioOutdoorReadinessBriefText(
        state: FieldhouseState,
        scopedUnitId: String? = null
    ): String {
        val profile = state.profileOverride
        val summary = evaluatePortfolioOutdoorReadiness(state)
        val targets = if (scopedUnitId != null) {
            summary.rows.filter { it.unitId == scopedUnitId }
        } else {
            summary.rows
        }

        return buildString {
            appendLine("FRONTIER DISTRICT (05) — 6-UNIT CAMPOREE / KLONDIKE OUTDOOR READINESS")
            appendLine("Prepared by: ${profile.name} (Unit Commissioner, ${profile.district})")
            appendLine("Summary: ${summary.registeredUnitsCount}/6 units registered • ${summary.fieldReadyUnitsCount}/6 field-ready • ${summary.totalSledsOrPatrolsCount} patrols/dens entered")
            appendLine()
            targets.forEach { r ->
                val p = r.plan
                val status = when {
                    r.isFieldReady -> "Field-Ready ✓"
                    p.registeredForNextDistrictEvent -> "Registered (${r.checksCompletedCount}/3 checks)"
                    else -> "Not Yet Registered"
                }
                val groupLbl = if (r.programType == "Troop") "Patrols/Sleds" else "Dens/Teams"
                appendLine("• ${r.badgeLabel}: $status | $groupLbl: ${p.sledsOrPatrolsEnteredCount} | Shakedown: ${if (p.coldOrWetWeatherShakedownDone) "✓" else "Open"} | 21+ 2-Deep: ${if (p.twoDeepOutdoorAdultsConfirmed) "✓" else "Open"}")
                if (p.outdoorCoachingNote.isNotBlank()) {
                    appendLine("  - Outdoor Focus: ${p.outdoorCoachingNote}")
                }
            }
            appendLine()
            appendLine("(Sanitized collaborative outdoor readiness brief — zero Youth PII and zero confidential unit notes.)")
        }.trim()
    }

    // =========================================================================
    // 2. KLONDIKE SLED 10-ESSENTIALS INSPECTION & NWS WINDCHILL BOARD
    // =========================================================================

    fun evaluateKlondikeSledInspection(state: FieldhouseState): KlondikeInspectionEvaluationKt {
        val plan = state.season2Wave4Operations.klondikeSledInspection
        val inspected = maxOf(0, plan.sledsInspectedCount)
        val passed = plan.sledsPassedFullGearCount.coerceIn(0, inspected)
        val passPct = if (inspected > 0) ((passed.toDouble() / inspected.toDouble()) * 100.0).roundToInt() else 0
        val pillars = (if (plan.tenEssentialsVerified) 1 else 0) +
            (if (plan.sledBrakeAndTowRopeSafe) 1 else 0) +
            (if (plan.patrolFirstAidAndBlanketVerified) 1 else 0) +
            (if (plan.drySocksAndSpareGlovesVerified) 1 else 0)

        val ready = plan.eventTitle.isNotBlank() && pillars == 4 && plan.chiefInspectorAdult.isNotBlank()
        val badge = if (inspected > 0) {
            "$passed/$inspected Sleds Passed ($passPct%)"
        } else {
            "$pillars/4 Sled Check Gates"
        }

        return KlondikeInspectionEvaluationKt(
            plan = plan.copy(sledsInspectedCount = inspected, sledsPassedFullGearCount = passed),
            passPct = passPct,
            safetyPillarsCount = pillars,
            isInspectionStationReady = ready,
            compactBadge = badge
        )
    }

    fun computeWindChillF(ambientTempF: Int, windMph: Int): Int {
        if (ambientTempF > 50 || windMph < 3) return ambientTempF
        val vPow = windMph.toDouble().pow(0.16)
        val wc = 35.74 + 0.6215 * ambientTempF - 35.75 * vPow + 0.4275 * ambientTempF * vPow
        return wc.roundToInt()
    }

    fun evaluateColdWeatherSafety(state: FieldhouseState): ColdWeatherSafetyEvaluationKt {
        val plan = state.season2Wave4Operations.coldWeatherSafety
        val windChillF = computeWindChillF(plan.ambientTempF, plan.windMph)

        if (!plan.hasWeatherReading) {
            return ColdWeatherSafetyEvaluationKt(
                plan = plan,
                windChillF = windChillF,
                postureCode = "UNSET",
                postureLabel = "Awaiting Field Weather Reading",
                recommendedAction = "Toggle live field weather reading at Friday check-in or Saturday trail start to compute windchill posture.",
                isWarmingReady = false
            )
        }

        val (code, label, action) = when {
            windChillF < 0 -> Triple(
                "RED",
                "Red — Suspend Exposed Trail Travel / Move Indoors",
                "High frostbite/hypothermia risk (<0°F windchill): move stations into heated hall/cabins and account for all patrols immediately."
            )
            windChillF < 15 -> Triple(
                "ORANGE",
                "Orange — Mandatory 30-Min Warming-Station Rotations",
                "Require 20–30 min buddy ear/nose/finger checks, mandatory hot broth stops, and dry sock swaps."
            )
            windChillF < 32 -> Triple(
                "AMBER",
                "Amber — Active Freeze Watch & Hot Hydration",
                "Run 30-min patrol buddy checks, verify dry boots/mittens, and stage hot broth/water at HQ."
            )
            else -> Triple(
                "GREEN",
                "Green — Standard Cold-Weather Buddy Checks",
                "Maintain 45–60 min hydration & dry-glove checks; keep warming tent staffed."
            )
        }

        val warmingReady = plan.hasWeatherReading &&
            plan.warmingStationsActiveCount >= 1 &&
            plan.hotBrothHydrationReady &&
            plan.buddyCheckIntervalMinutes > 0

        return ColdWeatherSafetyEvaluationKt(
            plan = plan,
            windChillF = windChillF,
            postureCode = code,
            postureLabel = label,
            recommendedAction = action,
            isWarmingReady = warmingReady
        )
    }

    fun buildKlondikeAndColdWeatherBriefText(state: FieldhouseState): String {
        val ksiEval = evaluateKlondikeSledInspection(state)
        val cwEval = evaluateColdWeatherSafety(state)
        val ksi = ksiEval.plan
        val cw = cwEval.plan

        return buildString {
            appendLine("FRONTIER DISTRICT (05) — KLONDIKE SLED INSPECTION & COLD-WEATHER SAFETY BRIEF")
            appendLine("Event: ${ksi.eventTitle.ifBlank { "Frontier District Klondike / Camporee" }}")
            appendLine("Chief Inspector: ${ksi.chiefInspectorAdult.ifBlank { "TBD" }} | Sleds Passed Full Gear: ${ksi.sledsPassedFullGearCount}/${ksi.sledsInspectedCount} (${ksiEval.passPct}%)")
            appendLine("Sled Safety Gates (${ksiEval.safetyPillarsCount}/4): 10-Essentials ${if (ksi.tenEssentialsVerified) "✓" else "Open"} | Brake/Tow-Rope ${if (ksi.sledBrakeAndTowRopeSafe) "✓" else "Open"} | First Aid/Blanket ${if (ksi.patrolFirstAidAndBlanketVerified) "✓" else "Open"} | Dry Socks/Gloves ${if (ksi.drySocksAndSpareGlovesVerified) "✓" else "Open"}")
            if (ksi.inspectionHighlightsNote.isNotBlank()) {
                appendLine("Inspection Note: ${ksi.inspectionHighlightsNote}")
            }
            appendLine()
            if (cw.hasWeatherReading) {
                appendLine("Weather Reading: ${cw.ambientTempF}°F @ ${cw.windMph} mph wind → Windchill ${cwEval.windChillF}°F (${cwEval.postureLabel})")
            } else {
                appendLine("Weather Reading: Not yet logged on field thermometer")
            }
            val buddyTxt = if (cw.buddyCheckIntervalMinutes > 0) "Every ${cw.buddyCheckIntervalMinutes} min" else "Unset"
            appendLine("Warming Stations Active: ${cw.warmingStationsActiveCount} | Hot Broth/Hydration: ${if (cw.hotBrothHydrationReady) "Ready ✓" else "Open"} | Buddy Frostbite Check: $buddyTxt")
            if (cw.warmingStationLeadAdult.isNotBlank()) {
                appendLine("Warming HQ Lead: ${cw.warmingStationLeadAdult}")
            }
            appendLine("Action Guidance: ${cwEval.recommendedAction}")
            if (cw.coldWeatherAdvisoryNote.isNotBlank()) {
                appendLine("Field Advisory: ${cw.coldWeatherAdvisoryNote}")
            }
        }.trim()
    }

    // =========================================================================
    // 3. OFFLINE FRS/GMRS RADIO CHANNEL & DEAD-ZONE RELAY CARD
    // =========================================================================

    fun evaluateOfflineRadioRelay(state: FieldhouseState): OfflineRadioRelayEvaluationKt {
        val plan = state.season2Wave4Operations.offlineRadioRelay
        val preset = OFFLINE_RADIO_VENUE_PRESETS.firstOrNull { it.id == plan.venuePresetId }
            ?: OFFLINE_RADIO_VENUE_PRESETS.first()

        val primary = plan.primaryCommandChannelNote.ifBlank { preset.primaryChannelSuggestion }
        val medical = plan.medicalSafetyChannelNote.ifBlank { preset.medicalChannelSuggestion }
        val parking = plan.parkingGateChannelNote.ifBlank { preset.parkingChannelSuggestion }
        val deadZones = plan.knownCellDeadZonesNote.ifBlank { preset.deadZoneGuidance }
        val cadence = plan.scheduledRadioCheckTimesNote.ifBlank { preset.radioCheckCadenceSuggestion }

        return OfflineRadioRelayEvaluationKt(
            plan = plan,
            preset = preset,
            effectivePrimaryChannel = primary,
            effectiveMedicalChannel = medical,
            effectiveParkingChannel = parking,
            effectiveDeadZones = deadZones,
            effectiveCheckCadence = cadence,
            isCommsPlanComplete = plan.netControlAdult.isNotBlank() && primary.isNotBlank()
        )
    }

    fun buildOfflineRadioCommsCardText(state: FieldhouseState): String {
        val ev = evaluateOfflineRadioRelay(state)
        return buildString {
            appendLine("FRONTIER FIELDHOUSE — OFFLINE FRS/GMRS RADIO & DEAD-ZONE RELAY CARD")
            appendLine("Venue: ${ev.preset.label}")
            appendLine("Net Control / HQ Lead: ${ev.plan.netControlAdult.ifBlank { "Assign at HQ Check-In" }}")
            appendLine("• Command / Mayor HQ: ${ev.effectivePrimaryChannel}")
            appendLine("• First Aid / Safety: ${ev.effectiveMedicalChannel}")
            appendLine("• Gate / Trailer Parking: ${ev.effectiveParkingChannel}")
            appendLine("• Radio Check Schedule: ${ev.effectiveCheckCadence}")
            appendLine("• Cell Dead-Zone Relay Plan: ${ev.effectiveDeadZones}")
        }.trim()
    }

    // =========================================================================
    // 4. ROUNDTABLE OUTDOOR PROMO TABLE & 44-UNIT CAMPOREE REGISTRATION TRACKER
    //    (Strictly excludes roundtable.commissionerPrivateNotes!)
    // =========================================================================

    fun evaluateRtOutdoorPromoTracker(state: FieldhouseState): RtOutdoorPromoEvaluationKt {
        val plan = state.season2Wave4Operations.rtOutdoorPromoTracker
        val packs = plan.registeredFrontierPacksCount.coerceIn(0, 18)
        val troops = plan.registeredFrontierTroopsCount.coerceIn(0, 26)
        val total = packs + troops
        val pct = ((total.toDouble() / 44.0) * 100.0).roundToInt()
        val ready = plan.featuredOutdoorEventTitle.isNotBlank() &&
            plan.promoDisplayAndLeaderGuideAtRt &&
            plan.outdoorPromoLeadAdult.isNotBlank()

        return RtOutdoorPromoEvaluationKt(
            plan = plan.copy(
                registeredFrontierPacksCount = packs,
                registeredFrontierTroopsCount = troops
            ),
            totalRegisteredUnitsCount = total,
            districtParticipationPct = pct,
            isPromoTableReady = ready,
            compactBadge = "$total/44 Frontier Units ($pct%)"
        )
    }

    fun buildRtOutdoorPromoAnnouncementText(state: FieldhouseState): String {
        val ev = evaluateRtOutdoorPromoTracker(state)
        val p = ev.plan
        val rtVenue = state.roundtable.location.ifBlank {
            "Christ Lutheran Church, 325 Covered Bridge Rd, Oley, PA 19547"
        }
        return buildString {
            appendLine("FRONTIER DISTRICT (05) OUTDOOR PROMOTION & REGISTRATION UPDATE")
            appendLine("Featured Event: ${p.featuredOutdoorEventTitle.ifBlank { "Upcoming Frontier District Camporee / Klondike" }}")
            appendLine("Early-Bird Cutoff: ${p.earlyBirdCutoffDate.ifBlank { "Announced at Roundtable" }}")
            appendLine("Current Frontier Registration: ${ev.totalRegisteredUnitsCount}/44 units (${p.registeredFrontierPacksCount}/18 Packs • ${p.registeredFrontierTroopsCount}/26 Troops)")
            appendLine("Roundtable Outdoor Table ($rtVenue): ${if (p.promoDisplayAndLeaderGuideAtRt) "Leader Guide & Sled/Station Packet Ready ✓" else "Packet in prep"}")
            appendLine("Outdoor Promo Lead: ${p.outdoorPromoLeadAdult.ifBlank { "Frontier Activities Team" }}")
        }.trim()
    }

    // =========================================================================
    // 5. TROOP 377F CAMPSITE LAYOUT, PATROL DUTY ROSTER & SEPARATE TENTING
    // =========================================================================

    fun evaluateTroop377CampsiteDuty(state: FieldhouseState): Troop377CampsiteDutyEvaluationKt {
        val plan = state.season2Wave4Operations.troop377CampsiteDuty
        val tentingOk = plan.separateAdultYouthTentingVerified && plan.twoYearAgeGapYouthTentingVerified
        val dutyOk = plan.waterAndWoodPatrolNote.isNotBlank() &&
            plan.cookAndCleanKpPatrolNote.isNotBlank() &&
            plan.bearBagAndSumpVerified
        val ready = plan.campsiteOrCabinName.isNotBlank() && tentingOk && dutyOk

        val badge = when {
            ready -> "Campsite & GTSS Tenting Ready ✓"
            tentingOk -> "GTSS Tenting ✓ (Finish Duty Roster)"
            else -> "Verify GTSS Tenting & Patrol Duties"
        }

        return Troop377CampsiteDutyEvaluationKt(
            plan = plan,
            gtssTentingCompliant = tentingOk,
            dutyRosterComplete = dutyOk,
            isCampsiteReady = ready,
            compactBadge = badge
        )
    }

    fun buildTroop377CampsiteDutyBriefText(state: FieldhouseState): String {
        val ev = evaluateTroop377CampsiteDuty(state)
        val p = ev.plan
        return buildString {
            appendLine("TROOP 377F — CAMPSITE LAYOUT, PATROL DUTY ROSTER & GTSS TENTING PLAN")
            appendLine("Campsite / Cabin: ${p.campsiteOrCabinName.ifBlank { "TBD" }} | Adult ASM Check: ${p.campsiteLeadAdult}")
            appendLine("Layout Counts: ${p.activePatrolsCount} Patrols • ${p.youthTentsCount} Youth Tents • ${p.adultSoloTentsCount} Adult Tents (Aggregate counts only — zero Youth PII)")
            appendLine("GTSS Tenting Verification: Separate Adult/Youth Tenting ${if (p.separateAdultYouthTentingVerified) "✓" else "Open"} | Same-Gender <=2-Yr Youth Span ${if (p.twoYearAgeGapYouthTentingVerified) "✓" else "Open"}")
            appendLine("• Water & Wood Patrols: ${p.waterAndWoodPatrolNote.ifBlank { "Assign at SPL PLC huddle" }}")
            appendLine("• Cook & KP Clean-Up Patrols: ${p.cookAndCleanKpPatrolNote.ifBlank { "Assign at SPL PLC huddle" }}")
            appendLine("• Bear-Bag / Critter Lock & Wash Sump: ${if (p.bearBagAndSumpVerified) "Verified ✓" else "Pending evening check"}")
        }.trim()
    }

    // =========================================================================
    // 6. 2027 WINTER CAMPING, TENT HEATER BAN & COLD-WEATHER GTSS REFEREE
    // =========================================================================

    val WINTER_CAMPING_2027_POLICY_RULINGS: List<WinterCamping2027PolicyRulingKt> = listOf(
        WinterCamping2027PolicyRulingKt(
            id = "tent-flame-and-heater-ban",
            topicLabel = "Combustion Heaters & Flames in Tents",
            verdictBadge = "NO FLAMES OR HEATERS IN TENTS — STRICT BAN",
            gtssCitation = "2027 GTSS Chemical Fuels & Equipment / Fire Safety",
            coreRuleSummary = "No open flames, candles, catalytic heaters, propane buddy heaters, kerosene heaters, charcoal, or stoves are ever permitted inside or under any tent or enclosed dining-fly wall due to lethal carbon monoxide poisoning and flash-fire hazards.",
            fieldChecklist = listOf(
                "Warm Scouts with dry base layers, insulated sleeping pads (R-value), and cold-rated sleeping bags + hot-water Nalgene bottles.",
                "Keep all liquid-fuel and propane stoves outside under knowledgeable adult supervision at least 10+ feet from sleeping tents.",
                "Use LED battery lanterns/headlamps exclusively inside tents."
            )
        ),
        WinterCamping2027PolicyRulingKt(
            id = "cabin-co-detector-and-exits",
            topicLabel = "Winter Cabins, CO Alarms & Exits",
            verdictBadge = "WORKING CO + SMOKE ALARMS & 2 UNBLOCKED EXITS REQUIRED",
            gtssCitation = "2027 GTSS Camp Standards & Winter Cabin Operations",
            coreRuleSummary = "Any heated cabin, Adirondacks enclosure, or lodge used for winter Scouting overnights must have verified working carbon monoxide and smoke detectors, unobstructed snow-cleared exits, and separate adult/youth sleeping areas.",
            fieldChecklist = listOf(
                "Pack a spare battery-powered travel CO detector in the unit Quartermaster safety bin for rented cabins.",
                "Shovel snow/ice clear of all secondary fire doors immediately upon Friday arrival.",
                "Verify separate adult vs. youth bunk rooms or privacy partitions before lights-out."
            )
        ),
        WinterCamping2027PolicyRulingKt(
            id = "scouts-bsa-separate-tenting-winter",
            topicLabel = "Scouts BSA Cold-Weather Tenting (Parents & Youth)",
            verdictBadge = "ADULTS TENT SEPARATELY IN SCOUTS BSA — NO COLD EXCEPTION",
            gtssCitation = "2027 Youth Protection & Barriers to Abuse — Accommodations",
            coreRuleSummary = "In Scouts BSA, no adult—including a youth’s own parent or guardian—may share a tent with a youth, even during sub-freezing winter campouts. Youth tent with same-gender youth within a 2-year age gap (or solo tent).",
            fieldChecklist = listOf(
                "Inspect first-year Scouts’ sleeping bags and insulated ground pads at the pre-trip shakedown rather than pairing with a parent.",
                "Pair same-gender youth buddies within 2 years of age to share body warmth safely inside a properly pitched 2–3 person tent.",
                "Confirm registered female adult 21+ overnight leadership whenever female youth camp overnight."
            )
        ),
        WinterCamping2027PolicyRulingKt(
            id = "cub-scout-winter-camping-limits",
            topicLabel = "Cub Scout Cold-Season Overnight Guardrails",
            verdictBadge = "APPROVED HEATED CABINS OR MILD WEATHER + BALOO REQUIRED",
            gtssCitation = "2027 GTSS Age-Appropriate Guidelines & Cub Overnight Rules",
            coreRuleSummary = "Cub Scouts do not conduct sub-freezing winter wilderness tent camping. Cold-month Cub overnights use council-approved heated cabins/museum lock-ins or mild-season council-approved campgrounds with BALOO-trained leadership.",
            fieldChecklist = listOf(
                "Invite Arrow of Light dens to daytime Klondike exhibition trails without sub-freezing tent overnights unless approved cabin space is used.",
                "Keep at least 1 BALOO-trained registered adult on-site for any Pack overnight event.",
                "In Cub Scouting only, a youth may share a tent/room with their own parent/legal guardian."
            )
        ),
        WinterCamping2027PolicyRulingKt(
            id = "snow-ice-and-sledding-safety",
            topicLabel = "Klondike Sleds, Tobogganing & Ice Safety",
            verdictBadge = "HELMETS FOR SLEDDING HILLS & ZERO MOTORIZED TOWING",
            gtssCitation = "2027 GTSS Winter Sports & Unauthorized Activities",
            coreRuleSummary = "Gravity hill sledding/tobogganing requires protective helmets, adult-supervised clear run-out lanes free of trees/rocks/roads, and zero towing behind vehicles/ATVs/snowmobiles. Ice activities require verified safe ice thickness and shore rescue gear.",
            fieldChecklist = listOf(
                "Inspect Klondike patrol sleds for smooth runners, secure tow harnesses, brake drag/rope control, and zero sharp protruding bolts.",
                "Never tow any sled, tube, or Scout behind a truck, tractor, ATV, or snowmobile.",
                "Keep patrols off unverified pond/creek ice along trail shortcuts."
            )
        )
    )

    fun getWinterCamping2027PolicyRuling(id: String): WinterCamping2027PolicyRulingKt {
        return WINTER_CAMPING_2027_POLICY_RULINGS.firstOrNull { it.id == id }
            ?: WINTER_CAMPING_2027_POLICY_RULINGS.first()
    }

    fun formatWinterCamping2027ShareText(ruling: WinterCamping2027PolicyRulingKt): String {
        return buildString {
            appendLine("2027 SCOUTING AMERICA WINTER & COLD-WEATHER GTSS RULING — ${ruling.topicLabel.uppercase()}")
            appendLine("Verdict: ${ruling.verdictBadge}")
            appendLine("Citation: ${ruling.gtssCitation}")
            appendLine("Rule: ${ruling.coreRuleSummary}")
            ruling.fieldChecklist.forEach { step ->
                appendLine("• $step")
            }
        }.trim()
    }
}
