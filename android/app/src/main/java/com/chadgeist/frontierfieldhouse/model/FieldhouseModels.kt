package com.chadgeist.frontierfieldhouse.model

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class FieldhouseTab(val label: String) {
    UNITS("My 6 Units"),
    ROUNDTABLE("Frontier RT"),
    TROOP_377("Troop 377"),
    POLICY_2027("2027 Policy")
}

data class UnitLeader(
    val id: String,
    val role: String,
    val name: String,
    val contactNote: String,
    val yptCurrent: Boolean = true,
    val positionTrained: Boolean = true,
    val hazardousWeatherTrained: Boolean = false
)

data class HealthPulse(
    val membership: Int,
    val leadership: Int,
    val program: Int,
    val advancement: Int,
    val renewalReadiness: Int
) {
    val average: Double
        get() = (membership + leadership + program + advancement + renewalReadiness) / 5.0
}

data class UnitHealthSnapshot(
    val date: String,
    val average: Double,
    val health: HealthPulse
)

data class UnitContactEntry(
    val id: String,
    val unitId: String,
    val unitName: String,
    val contactDate: String,
    val contactFormat: String,
    val leadersSpokenWith: String,
    val strengthsObserved: String,
    val collaborativeGoals: String,
    val followUpAction: String,
    val followUpDueDate: String,
    val syncedToMyScouting: Boolean,
    val createdAt: String,
    val updatedAt: String
)

data class FrontierUnit(
    val id: String,
    val name: String,
    val unitType: String, // "Pack" | "Troop"
    val number: String,
    val pairedGroup: String?, // "358" | "585" | null
    val charteredOrg: String,
    val meetingNight: String,
    val meetingLocation: String,
    val annualTargetContacts: Int,
    val health: HealthPulse,
    val confidentialCoachingNote: String,
    val leaders: List<UnitLeader>,
    val meetingAddress: String = "",
    val corName: String = "",
    val lastCorCheckIn: String = "",
    val facilityStatus: String = "Strong",
    val calendarShared: Boolean = true,
    val budgetPlanReady: Boolean = true,
    val updatedAt: String = "",
    val healthHistory: List<UnitHealthSnapshot> = emptyList()
)

data class DroppedYouthOutreachState(
    val activePaidRenewalNeedsSync: Int,
    val confirmedSteppingBackOrMoved: Int,
    val bouncedEmailsForPhoneText: Int,
    val awaitingReply: Int,
    val lastUpdated: String,
    val initialsAndUnitNotes: String
) {
    val totalContacted: Int
        get() = activePaidRenewalNeedsSync + confirmedSteppingBackOrMoved + bouncedEmailsForPhoneText + awaitingReply
}

data class AolPackBridgeCard(
    val unitId: String,
    val packName: String,
    val aolDenCount: Int,
    val troopVisitCompleted: Boolean,
    val crossoverDateLabel: String,
    val bridgedCount: Int,
    val targetTroopsNote: String
)

data class FrontierTroopDirectoryEntry(
    val id: String,
    val troopName: String,
    val meetingNight: String,
    val location: String,
    val unitModel: String,
    val outdoorHighlight: String
)

data class AolCrossoverPipelineState(
    val packs: List<AolPackBridgeCard> = listOf(
        AolPackBridgeCard("pack-307", "Pack 307", 5, false, "Feb 2027 Blue & Gold", 0, "Visiting Frontier Troops on Mon/Tue nights"),
        AolPackBridgeCard("pack-333", "Pack 333", 6, true, "Feb 21, 2027 Crossover", 0, "Campout guest invite & open-house options shared"),
        AolPackBridgeCard("pack-358", "Pack 358", 8, true, "Feb 22, 2027 Crossover", 2, "Primary bridge with Troop 358 + alternate night options"),
        AolPackBridgeCard("pack-585", "Pack 585", 5, false, "Mar 2027 Crossover", 0, "Coordinating joint Troop 585 outdoor skills night")
    ),
    val troopDirectory: List<FrontierTroopDirectoryEntry> = listOf(
        FrontierTroopDirectoryEntry("dir-358", "Troop 358", "Mondays · 7:00 PM", "Birdsboro / Daniel Boone Area", "Scouts BSA Troop", "Monthly campouts, Klondike sled team & HMSR summer camp"),
        FrontierTroopDirectoryEntry("dir-585", "Troop 585", "Tuesdays · 7:00 PM", "Frontier South / Exeter Area", "Scouts BSA Troop", "Trailcraft, weekend cabin/tent outings & patrol cooking"),
        FrontierTroopDirectoryEntry("dir-377", "Troop 377", "Weeknights · 7:00 PM", "Frontier District (Birdsboro / Exeter)", "Scouts BSA Troop", "HMSR Summer Camp, high-adventure prep & youth-led patrols"),
        FrontierTroopDirectoryEntry("dir-frontier-linked", "Frontier Linked Girl & Boy Troop Option", "Wednesdays / Thursdays · 7:00 PM", "Frontier District Partner Charter", "Linked Boy & Girl Troops", "Welcoming open-house visits for families needing mid-week nights")
    )
)

data class ChecklistItem(
    val id: String,
    val label: String,
    val detail: String = "",
    val completed: Boolean = false,
    val dueDate: String = "",
    val assignee: String = ""
)

data class DistrictMilestone(
    val id: String,
    val title: String,
    val date: String,
    val category: String,
    val isFrontier: Boolean,
    val location: String = ""
)

data class RoundtableCadenceState(
    val nextMeetingDate: String,
    val location: String,
    val commissionerStaffAgenda: List<ChecklistItem>,
    val commissionerPrivateNotes: String,
    val roundtableOpeningAgenda: List<ChecklistItem>,
    val workshopMonthTheme: String,
    val workshopAudience: String,
    val workshopBreakoutTopic: String,
    val workshopTakeaways: String,
    val workshopChecklist: List<ChecklistItem>
)

data class DistrictActivityCard(
    val id: String,
    val title: String,
    val dateLabel: String,
    val stage: String, // "Planning" | "Ready / Active" | "Retrospective"
    val isFrontier: Boolean,
    val volunteerLeads: String,
    val gearBins: String,
    val facilityNotes: String,
    val patrolCount: Int,
    val retrospectiveNotes: String,
    val checklist: List<ChecklistItem>
)

data class TroopEventCampaign(
    val id: String,
    val title: String,
    val status: String, // "Active" | "Archived"
    val keyDateLabel: String,
    val cutoffNote: String,
    val sortingAndDeliveryPlan: String,
    val summaryNotes: String,
    val collaborators: List<String>,
    val targetUnitsOrGoal: String,
    val currentProgressLabel: String,
    val checklist: List<ChecklistItem>
)

data class AdultCoverageSlot(
    val id: String,
    val leaderName: String,
    val coverageWindow: String,
    val is21PlusRegistered: Boolean,
    val yptCurrent: Boolean,
    val isFemaleLeader: Boolean
)

data class HmsrSummerCampState(
    val campDatesLabel: String,
    val campsiteName: String,
    val meritBadgePrepNotes: String,
    val depositMilestones: List<ChecklistItem>,
    val adultCoverageRoster: List<AdultCoverageSlot>,
    val youthAttendingCount: Int,
    val youthPartsABCount: Int,
    val youthPartCPhysicalCount: Int,
    val adultsAttendingCount: Int,
    val adultsPartsABCCount: Int
)

data class OutingVehicle(
    val id: String,
    val label: String,
    val seatbelts: Int,
    val parentOnlyOwnChild: Boolean,
    val leg: String = "both" // "both" | "outbound" | "return"
)

data class OutingCalculatorState(
    val outingName: String,
    val isOvernight: Boolean,
    val youthCount: Int,
    val femaleYouthAttending: Boolean,
    val registered21PlusLeaders: Int,
    val registeredFemale21PlusLeaders: Int,
    val additionalAdultDrivers: Int,
    val vehicles: List<OutingVehicle>,
    val campsiteFeeTotal: Int = 120,
    val grubmasterPerPersonBudget: Int = 18,
    val gasAndPropaneTotal: Int = 65,
    val programSuppliesTotal: Int = 25,
    val patrolCountForGrub: Int = 3
)

data class OutingComplianceReport(
    val totalPassengers: Int,
    val totalSeatbelts: Int,
    val seatbeltDelta: Int,
    val enoughDriversAndBelts: Boolean,
    val hasTwoDeep21Plus: Boolean,
    val femaleLeaderRequired: Boolean,
    val femaleLeaderSatisfied: Boolean,
    val noOneOnOnePass: Boolean,
    val noOneOnOneDetail: String,
    val outboundSeatbelts: Int = totalSeatbelts,
    val returnSeatbelts: Int = totalSeatbelts,
    val outboundCompliant: Boolean = enoughDriversAndBelts && noOneOnOnePass,
    val returnCompliant: Boolean = enoughDriversAndBelts && noOneOnOnePass
) {
    val allCompliant: Boolean
        get() = hasTwoDeep21Plus && femaleLeaderSatisfied && outboundCompliant && returnCompliant
}

data class PolicyReferenceCard(
    val id: String,
    val category: String,
    val effectiveBadge: String,
    val title: String,
    val summary: String,
    val bullets: List<String>,
    val citation: String,
    val pinned: Boolean
)

data class CommissionerRecognitionState(
    val yptExpirationDate: String = "2027-09-15",
    val basicTrainingCompletedDate: String = "2025-04-12",
    val continuingEdDate: String = "2026-10-17",
    val roundtablesAttendedThisYear: Int = 9,
    val unitServicePlanCheckins: Map<String, Int> = mapOf(
        "pack-307" to 1,
        "pack-333" to 1,
        "pack-358" to 2,
        "troop-358" to 2,
        "pack-585" to 1,
        "troop-585" to 1
    ),
    val useScoutingYear: Boolean = false
)

data class FundraiserBoxCalculatorState(
    val originalGlazedDozens: Int = 108,
    val specialtyAssortedDozens: Int = 36,
    val givingBeanBags: Int = 64,
    val familyPickupSlotsTotal: Int = 16,
    val familyPickupSlotsCompleted: Int = 0,
    val sortingTableNotes: String = "Sort tables by Scout family pickup slot; verify cold-weather Staging Hall access 7:00 AM Feb 8, 2027."
)

data class ScouterProfileOverride(
    val name: String = "Chad D. Geist",
    val bsaId: String = "14690091",
    val district: String = "Frontier District",
    val council: String = "Hawk Mountain Council"
)

data class StationPatrolDispatchItem(
    val id: String,
    val unitAndPatrolName: String,
    val status: String = "En Route" // "En Route" | "On Clock" | "Scored"
)

data class SledInspectionItem(
    val id: String,
    val label: String,
    val points: Int,
    val checked: Boolean = true
)

data class StationJudgeEntry(
    val id: String,
    val unitAndPatrolName: String,
    val patrolMethodScore: Int,
    val technicalSkillScore: Int,
    val scoutSpiritScore: Int,
    val safetyGearScore: Int,
    val judgeNote: String = ""
) {
    val totalScore: Int
        get() = patrolMethodScore + technicalSkillScore + scoutSpiritScore + safetyGearScore
}

data class StationJudgeState(
    val activeStationName: String = "Frontier Klondike Station #3 — Hypothermia & Splint Rescue",
    val timerMinutesDefault: Int = 12,
    val entries: List<StationJudgeEntry> = listOf(
        StationJudgeEntry(
            id = "st-358-wolf",
            unitAndPatrolName = "Troop 358 • Timberwolf Patrol",
            patrolMethodScore = 23,
            technicalSkillScore = 22,
            scoutSpiritScore = 25,
            safetyGearScore = 24,
            judgeNote = "Patrol Leader delegated scene safety & tarp shelter cleanly."
        ),
        StationJudgeEntry(
            id = "st-377-raven",
            unitAndPatrolName = "Troop 377 • Raven Patrol",
            patrolMethodScore = 24,
            technicalSkillScore = 23,
            scoutSpiritScore = 24,
            safetyGearScore = 24,
            judgeNote = "Strong buddy checks, SAM splint padding, and warm drink prep."
        ),
        StationJudgeEntry(
            id = "st-585-hawk",
            unitAndPatrolName = "Troop 585 • Pine Hawk Patrol",
            patrolMethodScore = 21,
            technicalSkillScore = 22,
            scoutSpiritScore = 24,
            safetyGearScore = 22,
            judgeNote = "Great Scout Spirit and clear communication under clock pressure."
        )
    ),
    val multiStationScores: Map<String, List<StationJudgeEntry>> = emptyMap(),
    val expectedPatrols: List<StationPatrolDispatchItem> = listOf(
        StationPatrolDispatchItem("disp-358-wolf", "Troop 358 • Timberwolf Patrol", "Scored"),
        StationPatrolDispatchItem("disp-377-raven", "Troop 377 • Raven Patrol", "Scored"),
        StationPatrolDispatchItem("disp-585-hawk", "Troop 585 • Pine Hawk Patrol", "Scored"),
        StationPatrolDispatchItem("disp-358-eagle", "Troop 358 • Eagle Patrol", "En Route"),
        StationPatrolDispatchItem("disp-377-cobra", "Troop 377 • Cobra Patrol", "En Route")
    ),
    val sledInspectionItems: List<SledInspectionItem> = listOf(
        SledInspectionItem("sled-1", "Patrol First-Aid Kit, Gloves & Cravats/SAM Splint", 5, true),
        SledInspectionItem("sled-2", "Emergency Tarp, Ground Cloth & Hypothermia Blanket", 4, true),
        SledInspectionItem("sled-3", "Scout Basic Essentials (Compass, Flashlight, Trail Food, Fire)", 4, true),
        SledInspectionItem("sled-4", "Filled Water Bottles & Hot Drink Pot / Safe Stove", 4, true),
        SledInspectionItem("sled-5", "Cold-Weather Footwear, Dry Gloves & Knit Hats Checked", 3, true),
        SledInspectionItem("sled-6", "Patrol Flag, Totem & Sled Lashing Integrity", 3, true),
        SledInspectionItem("sled-7", "Patrol Headcount Tag & Notepad/Pencil (No Youth PII)", 2, true)
    )
)

data class MultiStationStandingKt(
    val unitAndPatrolName: String,
    val stationsCompleted: Int,
    val totalPoints: Int,
    val averagePerStation: Double,
    val spiritPoints: Int
)

data class FieldSafetyState(
    val lastThunderEpochMs: Long? = null,
    val safeSupervision: Boolean = true,
    val safeAssessment: Boolean = true,
    val safeFitnessSkill: Boolean = true,
    val safeEquipmentEnv: Boolean = true,
    val hazardousWeatherCurrent: Boolean = true,
    val nearestMedicalFacility: String = "Lehigh Valley Hospital–Schuylkill (Pottsville, PA — near HMSR)",
    val councilEmergencyContact: String = "Hawk Mountain Council Campmaster / Council Service Center (610-926-3406)",
    val annualCampoutNights: Int = 18,
    val annualServiceHours: Int = 142,
    val lastGoodTurnProject: String = "Frontier Community Food Pantry & Trail Conservation Day"
)

data class QuartermasterGearItem(
    val id: String,
    val label: String,
    val category: String,
    val status: String = "Packed Ready",
    val assignedPatrol: String = ""
)

data class QuartermasterDutyState(
    val patrolNames: List<String> = listOf("Raven Patrol", "Timberwolf Patrol", "Hawk Patrol", "Cobra Patrol"),
    val rotationOffset: Int = 0,
    val gearItems: List<QuartermasterGearItem> = listOf(
        QuartermasterGearItem("qm-tents", "Troop Tents #1–#8 (Canvas, Rainflies, Stakes & Poles)", "Shelter", "Packed Ready"),
        QuartermasterGearItem("qm-chuck", "Patrol Chuckboxes & 3-Tub Hot Wash Station", "Commissary", "Packed Ready"),
        QuartermasterGearItem("qm-stoves", "2-Burner Propane Stoves, Hoses & Fuel Cylinders", "Cooking", "Packed Ready"),
        QuartermasterGearItem("qm-med", "Troop First-Aid Kit, SAM Splint & AHMR Binder Lockbox", "Safety", "Packed Ready"),
        QuartermasterGearItem("qm-water", "5-Gal Igloo Water Coolers, Dining Flies & Bear Ropes", "Campcraft", "Packed Ready")
    )
)

data class FieldWaypointKt(
    val id: String,
    val label: String,
    val lat: Double,
    val lon: Double,
    val elevationFt: Int = 0,
    val accuracyMeters: Int = 0,
    val note: String = ""
)

data class CampfireProgramSlotKt(
    val id: String,
    val kind: String, // "Opening" | "Song" | "Skit" | "Run-On" | "Minute" | "Closing"
    val title: String,
    val leadPatrolOrRole: String, // Patrol or adult role only — zero youth PII
    val minutes: Int = 5,
    val scoutLawVetted: Boolean = true
)

data class TrailFieldOpsStateKt(
    val activeWaypointId: String = "wp-hmsr-parade",
    val waypoints: List<FieldWaypointKt> = listOf(
        FieldWaypointKt(
            id = "wp-hmsr-parade",
            label = "HMSR Main Campmaster & Parade Field",
            lat = 40.6350,
            lon = -76.0280,
            elevationFt = 820,
            note = "402 Blue Mountain Rd, Schuylkill Haven, PA — Campmaster HQ"
        ),
        FieldWaypointKt(
            id = "wp-klondike-st3",
            label = "Frontier Klondike Station #3 — Hypothermia Ridge",
            lat = 40.6384,
            lon = -76.0242,
            elevationFt = 945,
            note = "North woods trail junction — sled staging & warming fly"
        ),
        FieldWaypointKt(
            id = "wp-frontier-rt",
            label = "Frontier District Roundtable & Activity Staging",
            lat = 40.2640,
            lon = -75.8840,
            elevationFt = 240,
            note = "Frontier District (Birdsboro / Exeter corridor)"
        )
    ),
    val campfireTitle: String = "Troop 377 & Frontier Ridge Campfire",
    val selectedMinuteId: String = "min-ember",
    val campfireSlots: List<CampfireProgramSlotKt> = listOf(
        CampfireProgramSlotKt("cf-1", "Opening", "Fire-Lighting & Scout Law Invocation", "SPL & ASPL", 4, true),
        CampfireProgramSlotKt("cf-2", "Song", "High-Energy Campfire Opener Song", "Raven Patrol", 5, true),
        CampfireProgramSlotKt("cf-3", "Skit", "The Invisible Bench / Lost Compass Skit", "Timberwolf Patrol", 7, true),
        CampfireProgramSlotKt("cf-4", "Skit", "Camp Commissary Mystery Skit", "Hawk Patrol", 7, true),
        CampfireProgramSlotKt("cf-5", "Song", "Quiet Ember Song", "Cobra Patrol", 5, true),
        CampfireProgramSlotKt("cf-6", "Minute", "Scoutmaster / Commissioner Minute", "ASM Chad Geist", 4, true),
        CampfireProgramSlotKt("cf-7", "Closing", "Scout Vespers & Silent Walk-Back", "All Hands", 4, true)
    ),
    val activeShakedownSeason: String = "klondike",
    val checkedShakedownIds: Map<String, Boolean> = mapOf(
        "kl-nocotton" to true,
        "kl-boots" to true,
        "kl-shell" to true
    ),
    val checkedLntIds: Map<String, Boolean> = mapOf(
        "lnt-fire" to true
    ),
    val lastLntClearanceStamp: String = ""
)

data class FieldhouseState(
    val schemaVersion: Int,
    val frontierOnlyFilter: Boolean,
    val units: List<FrontierUnit>,
    val contacts: List<UnitContactEntry>,
    val droppedYouthOutreach: DroppedYouthOutreachState,
    val renewalBridgingChecklist: List<ChecklistItem>,
    val milestones: List<DistrictMilestone>,
    val roundtable: RoundtableCadenceState,
    val districtActivities: List<DistrictActivityCard>,
    val troopCampaigns: List<TroopEventCampaign>,
    val hmsrCamp: HmsrSummerCampState,
    val outingCalculator: OutingCalculatorState,
    val policies: List<PolicyReferenceCard>,
    val updatedAt: String,
    val commissionerRecognition: CommissionerRecognitionState = CommissionerRecognitionState(),
    val fundraiserCalculator: FundraiserBoxCalculatorState = FundraiserBoxCalculatorState(),
    val profileOverride: ScouterProfileOverride = ScouterProfileOverride(),
    val stationJudge: StationJudgeState = StationJudgeState(),
    val fieldSafety: FieldSafetyState = FieldSafetyState(),
    val quartermasterDuty: QuartermasterDutyState = QuartermasterDutyState(),
    val focusLens: String = "all",
    val privacyBlurMode: Boolean = false,
    val aolCrossover: AolCrossoverPipelineState = AolCrossoverPipelineState(),
    val trailFieldOps: TrailFieldOpsStateKt = TrailFieldOpsStateKt()
)

object FieldhouseDomainLogic {
    fun daysSinceContact(lastContactDate: String?, today: LocalDate = LocalDate.now()): Long? {
        if (lastContactDate.isNullOrBlank()) return null
        return try {
            val parsed = LocalDate.parse(lastContactDate.trim())
            maxOf(0L, ChronoUnit.DAYS.between(parsed, today))
        } catch (_: Exception) {
            null
        }
    }

    fun daysUntil(targetDate: String, today: LocalDate = LocalDate.now()): Long {
        return try {
            val parsed = LocalDate.parse(targetDate.trim())
            ChronoUnit.DAYS.between(today, parsed)
        } catch (_: Exception) {
            999L
        }
    }

    /**
     * Contact health tier:
     * 0 = Green (<25 days), 1 = Amber (25-34 days), 2 = Red (35+ days or null)
     */
    fun contactUrgencyTier(daysSince: Long?): Int {
        if (daysSince == null || daysSince >= 35L) return 2
        if (daysSince >= 25L) return 1
        return 0
    }

    private data class SingleLegResult(
        val seatbelts: Int,
        val enoughBeltsAndDrivers: Boolean,
        val no1on1Pass: Boolean,
        val detail: String
    ) {
        val compliant: Boolean get() = enoughBeltsAndDrivers && no1on1Pass
    }

    private fun evalSingleLeg(
        legVehicles: List<OutingVehicle>,
        youthCount: Int,
        totalAdults: Int
    ): SingleLegResult {
        val totalPassengers = youthCount + totalAdults
        val belts = legVehicles.sumOf { maxOf(0, it.seatbelts) }
        val enough = belts >= totalPassengers && legVehicles.isNotEmpty() && legVehicles.size <= totalAdults
        val standardVehicles = legVehicles.filter { !it.parentOnlyOwnChild }
        val parentOnlyVehicles = legVehicles.filter { it.parentOnlyOwnChild }
        val remainingYouth = maxOf(0, youthCount - parentOnlyVehicles.size)
        val remainingAdults = maxOf(0, totalAdults - parentOnlyVehicles.size)

        val twoSeatNonParent = standardVehicles.any { it.seatbelts <= 2 }
        val singleYouthConflict = remainingYouth == 1 && remainingAdults < 2
        val carsNeedingMultiYouth = maxOf(
            0,
            standardVehicles.size - maxOf(0, remainingAdults - standardVehicles.size)
        )
        val splitWarning =
            standardVehicles.isNotEmpty() &&
                remainingYouth > 0 &&
                remainingYouth < carsNeedingMultiYouth * 2 &&
                !(remainingYouth == 1 && remainingAdults >= 2 && standardVehicles.size == 1)
        val no1on1 = !twoSeatNonParent && !singleYouthConflict && !splitWarning
        val detail = when {
            twoSeatNonParent -> "Conflict: 2-seat non-parent vehicle risks 1-on-1 adult/youth transport."
            singleYouthConflict -> "Conflict: 1 youth in shared pool must ride with 2+ adults."
            splitWarning -> "Watch vehicle assignments: keep >=2 youth per single-adult car (or 2+ adults)."
            else -> "Fleet ratios allow every shared vehicle to avoid 1-on-1 conflicts."
        }
        return SingleLegResult(belts, enough, no1on1, detail)
    }

    fun evaluateOutingCompliance(calc: OutingCalculatorState): OutingComplianceReport {
        val totalAdults = calc.registered21PlusLeaders + calc.additionalAdultDrivers
        val totalPassengers = calc.youthCount + totalAdults

        val outboundVehicles = calc.vehicles.filter { it.leg == "both" || it.leg == "outbound" || it.leg.isBlank() }
        val returnVehicles = calc.vehicles.filter { it.leg == "both" || it.leg == "return" || it.leg.isBlank() }

        val outboundRes = evalSingleLeg(outboundVehicles, calc.youthCount, totalAdults)
        val returnRes = evalSingleLeg(returnVehicles, calc.youthCount, totalAdults)

        val minSeatbelts = minOf(outboundRes.seatbelts, returnRes.seatbelts)
        val delta = minSeatbelts - totalPassengers
        val enoughDriversAndBelts = outboundRes.enoughBeltsAndDrivers && returnRes.enoughBeltsAndDrivers
        val no1on1Pass = outboundRes.no1on1Pass && returnRes.no1on1Pass

        val hasTwoDeep = calc.registered21PlusLeaders >= 2
        val femaleReq = calc.isOvernight && calc.femaleYouthAttending
        val femaleOk = !femaleReq || calc.registeredFemale21PlusLeaders >= 1

        val detail = when {
            !outboundRes.compliant -> "Fri Outbound: ${outboundRes.detail}"
            !returnRes.compliant -> "Sun Return: ${returnRes.detail}"
            else -> outboundRes.detail
        }

        return OutingComplianceReport(
            totalPassengers = totalPassengers,
            totalSeatbelts = minSeatbelts,
            seatbeltDelta = delta,
            enoughDriversAndBelts = enoughDriversAndBelts,
            hasTwoDeep21Plus = hasTwoDeep,
            femaleLeaderRequired = femaleReq,
            femaleLeaderSatisfied = femaleOk,
            noOneOnOnePass = no1on1Pass,
            noOneOnOneDetail = detail,
            outboundSeatbelts = outboundRes.seatbelts,
            returnSeatbelts = returnRes.seatbelts,
            outboundCompliant = outboundRes.compliant,
            returnCompliant = returnRes.compliant
        )
    }

    fun formatForCommissionerTools(
        unitName: String,
        contactDate: String,
        contactFormat: String,
        leadersSpokenWith: String,
        strengthsObserved: String,
        collaborativeGoals: String,
        followUpAction: String,
        followUpDueDate: String
    ): String {
        val followSuffix = if (followUpDueDate.isNotBlank()) " (Target: $followUpDueDate)" else ""
        return buildString {
            appendLine("UNIT COMMISSIONER CONTACT — ${unitName.uppercase()}")
            appendLine("Date: $contactDate | Format: $contactFormat")
            appendLine("Commissioner: Chad D. Geist (BSA ID: 14690091) — Frontier District, HMC")
            appendLine("Unit Leaders Spoken With: ${leadersSpokenWith.ifBlank { "Unit Key 3 / Leadership" }}")
            appendLine()
            appendLine("STRENGTHS OBSERVED:")
            appendLine(strengthsObserved.ifBlank { "Steady program delivery aligned with the Scout Oath and Scout Law." })
            appendLine()
            appendLine("COLLABORATIVE UNIT GOALS / SUPPORT REQUESTED:")
            appendLine(collaborativeGoals.ifBlank { "Unit leadership continuing seasonal program and membership renewal goals." })
            appendLine()
            append("COMMISSIONER FOLLOW-UP:\n${followUpAction.ifBlank { "Continue regular monthly check-in." }}$followSuffix")
        }
    }
}
