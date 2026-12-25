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
    val hazardousWeatherTrained: Boolean = false,
    val phone: String = "",
    val email: String = "",
    val yptExpiresOn: String = ""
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
    val updatedAt: String,
    val followUpCompleted: Boolean = false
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
    val healthHistory: List<UnitHealthSnapshot> = emptyList(),
    val charterExpiresOn: String = "",
    val youthMemberCount: Int = 0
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
        AolPackBridgeCard("pack-307", "Pack 307", 0, false, "Spring 2027 Crossover", 0, ""),
        AolPackBridgeCard("pack-333", "Pack 333", 0, false, "Spring 2027 Crossover", 0, ""),
        AolPackBridgeCard("pack-358", "Pack 358", 0, false, "Spring 2027 Crossover", 0, ""),
        AolPackBridgeCard("pack-585", "Pack 585", 0, false, "Spring 2027 Crossover", 0, "")
    ),
    val troopDirectory: List<FrontierTroopDirectoryEntry> = listOf(
        FrontierTroopDirectoryEntry("dir-358", "Troop 358", "Set meeting night", "Frontier District", "Scouts BSA Troop", "Monthly campouts, Klondike sled team & HMSR summer camp"),
        FrontierTroopDirectoryEntry("dir-585", "Troop 585", "Set meeting night", "Frontier District", "Scouts BSA Troop", "Trailcraft, weekend cabin/tent outings & patrol cooking"),
        FrontierTroopDirectoryEntry("dir-377", "Troop 377", "Set meeting night", "Frontier District", "Scouts BSA Troop", "HMSR Summer Camp, high-adventure prep & youth-led patrols")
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
    val campsiteFeeTotal: Int = 0,
    val grubmasterPerPersonBudget: Int = 0,
    val gasAndPropaneTotal: Int = 0,
    val programSuppliesTotal: Int = 0,
    val patrolCountForGrub: Int = 1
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
    val yptExpirationDate: String = "",
    val basicTrainingCompletedDate: String = "",
    val continuingEdDate: String = "",
    val roundtablesAttendedThisYear: Int = 0,
    val unitServicePlanCheckins: Map<String, Int> = mapOf(
        "pack-307" to 0,
        "pack-333" to 0,
        "pack-358" to 0,
        "troop-358" to 0,
        "pack-585" to 0,
        "troop-585" to 0
    ),
    val useScoutingYear: Boolean = false
)

data class FundraiserBoxCalculatorState(
    val originalGlazedDozens: Int = 0,
    val specialtyAssortedDozens: Int = 0,
    val givingBeanBags: Int = 0,
    val familyPickupSlotsTotal: Int = 0,
    val familyPickupSlotsCompleted: Int = 0,
    val sortingTableNotes: String = "Sort tables by Scout family pickup slot; verify Staging Hall access Feb 8, 2027."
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
    val checked: Boolean = false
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
    val entries: List<StationJudgeEntry> = emptyList(),
    val multiStationScores: Map<String, List<StationJudgeEntry>> = emptyMap(),
    val expectedPatrols: List<StationPatrolDispatchItem> = emptyList(),
    val sledInspectionItems: List<SledInspectionItem> = listOf(
        SledInspectionItem("sled-1", "Patrol First-Aid Kit, Gloves & Cravats/SAM Splint", 5, false),
        SledInspectionItem("sled-2", "Emergency Tarp, Ground Cloth & Hypothermia Blanket", 4, false),
        SledInspectionItem("sled-3", "Scout Basic Essentials (Compass, Flashlight, Trail Food, Fire)", 4, false),
        SledInspectionItem("sled-4", "Filled Water Bottles & Hot Drink Pot / Safe Stove", 4, false),
        SledInspectionItem("sled-5", "Cold-Weather Footwear, Dry Gloves & Knit Hats Checked", 3, false),
        SledInspectionItem("sled-6", "Patrol Flag, Totem & Sled Lashing Integrity", 3, false),
        SledInspectionItem("sled-7", "Patrol Headcount Tag & Notepad/Pencil (No Youth PII)", 2, false)
    )
)

data class MultiStationStandingKt(
    val unitAndPatrolName: String,
    val stationsCompleted: Int,
    val totalPoints: Int,
    val averagePerStation: Double,
    val spiritPoints: Int,
    val patrolMethodPoints: Int = 0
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
    val annualCampoutNights: Int = 0,
    val annualServiceHours: Int = 0,
    val lastGoodTurnProject: String = ""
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
            label = "Frontier District Roundtable — Christ Lutheran Church",
            lat = 40.3621,
            lon = -75.7457,
            elevationFt = 380,
            note = "325 Covered Bridge Rd, Oley, PA 19547 — 6:15 PM Commissioners / 7:00 PM RT"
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
    val checkedShakedownIds: Map<String, Boolean> = emptyMap(),
    val checkedLntIds: Map<String, Boolean> = emptyMap(),
    val lastLntClearanceStamp: String = ""
)

data class DistrictDeActionItemKt(
    val id: String,
    val unitLabel: String,
    val question: String,
    val resolved: Boolean = false,
    val createdAt: String = ""
)

data class EventRadioChannelSlotKt(
    val id: String,
    val channelLabel: String,
    val assignment: String,
    val leadAdult: String = "",
    val checkedIn: Boolean = false
)

data class FundraiserCashBoxStateKt(
    val startingFloatDollars: Int = 0,
    val donutPricePerDozen: Int = 14,
    val coffeePricePerBag: Int = 15,
    val extraDozensLoaded: Int = 0,
    val extraDozensSold: Int = 0,
    val extraBagsLoaded: Int = 0,
    val extraBagsSold: Int = 0,
    val cashCollectedDollars: Int = 0,
    val digitalVenmoChecksDollars: Int = 0,
    val supplyReceiptsDollars: Int = 0,
    val treasurerNote: String = ""
)

data class CampMealSlotKt(
    val id: String,
    val mealLabel: String,
    val menuPlan: String = "",
    val leadPatrol: String = "All Patrols"
)

data class CommissaryGroceryItemKt(
    val id: String,
    val aisle: String, // "Produce" | "Cooler & Protein" | "Dry Goods" | "Camp Fuel & Paper"
    val itemLabel: String,
    val quantityNote: String = "",
    val checked: Boolean = false
)

data class PatrolCommissaryStateKt(
    val meals: List<CampMealSlotKt> = listOf(
        CampMealSlotKt("meal-fri", "Fri Cracker Barrel", "", "Raven Patrol"),
        CampMealSlotKt("meal-sat-b", "Sat Breakfast", "", "Timberwolf Patrol"),
        CampMealSlotKt("meal-sat-l", "Sat Trail Lunch", "", "Hawk Patrol"),
        CampMealSlotKt("meal-sat-d", "Sat Camp Dinner", "", "Cobra Patrol"),
        CampMealSlotKt("meal-sun-b", "Sun Quick Trail Breakfast", "", "All Patrols")
    ),
    val patrolDietaryFlags: Map<String, List<String>> = emptyMap(),
    val threeTubSanitizeReady: Boolean = false,
    val coldChainUnder40Ready: Boolean = false,
    val groceryItems: List<CommissaryGroceryItemKt> = emptyList()
)

data class HmsrBellSlotKt(
    val id: String,
    val time24: String,
    val label: String,
    val locationNote: String
)

data class CeremonySlotKt(
    val id: String,
    val title: String,
    val presenterRole: String,
    val minutes: Int = 6
)

data class CeremonyProgramStateKt(
    val ceremonyTitle: String = "Troop 377 Seasonal Court of Honor",
    val ceremonyType: String = "Court of Honor", // "Court of Honor" | "Blue & Gold / Crossover"
    val slots: List<CeremonySlotKt> = listOf(
        CeremonySlotKt("cer-1", "Color Guard Opening, Scout Oath & Law Candle Lighting", "SPL & Color Guard Patrol", 6),
        CeremonySlotKt("cer-2", "Scout, Tenderfoot, Second Class & First Class Recognitions", "SPL & ASMs", 12),
        CeremonySlotKt("cer-3", "Star, Life & Special Outdoor Award Presentations", "Scoutmaster & Committee", 10),
        CeremonySlotKt("cer-4", "Upcoming Campouts, Fundraiser & 2027 HMSR Preview", "Special Events Chair & PLC", 7),
        CeremonySlotKt("cer-5", "Scoutmaster Minute, Retiring Colors & Fellowship", "Scoutmaster / ASM & Color Guard", 6)
    ),
    val checkedGearIds: Map<String, Boolean> = emptyMap()
)

data class FieldCommandV360StateKt(
    val rtAttendingUnitIds: List<String> = emptyList(),
    val deActionQueue: List<DistrictDeActionItemKt> = emptyList(),
    val radioChannels: List<EventRadioChannelSlotKt> = listOf(
        EventRadioChannelSlotKt("rad-ch1", "FRS/GMRS Ch 1", "Event HQ, Mayor Tent & Campmaster Net"),
        EventRadioChannelSlotKt("rad-ch3", "FRS/GMRS Ch 3", "First-Aid Triage, Health Officer & Warming Tent"),
        EventRadioChannelSlotKt("rad-ch5", "FRS/GMRS Ch 5", "Trail Stations & Sled Inspection Dispatch"),
        EventRadioChannelSlotKt("rad-ch7", "FRS/GMRS Ch 7", "Parking, Trailer Staging & Check-In Gate")
    ),
    val shortTermCampChecks: Map<String, Boolean> = emptyMap(),
    val cashBox: FundraiserCashBoxStateKt = FundraiserCashBoxStateKt(),
    val commissary: PatrolCommissaryStateKt = PatrolCommissaryStateKt(),
    val hmsrBells: List<HmsrBellSlotKt> = listOf(
        HmsrBellSlotKt("bell-0700", "07:00", "Reveille & Morning Wash", "Campsites"),
        HmsrBellSlotKt("bell-0740", "07:40", "Waiters Call", "Main Dining Hall"),
        HmsrBellSlotKt("bell-0750", "07:50", "Morning Colors & Assembly", "Parade Field"),
        HmsrBellSlotKt("bell-0800", "08:00", "Breakfast", "Main Dining Hall"),
        HmsrBellSlotKt("bell-0900", "09:00", "Morning Program Block 1", "Program Areas"),
        HmsrBellSlotKt("bell-1000", "10:00", "Morning Program Block 2", "Program Areas"),
        HmsrBellSlotKt("bell-1100", "11:00", "Morning Program Block 3", "Program Areas"),
        HmsrBellSlotKt("bell-1215", "12:15", "Lunch", "Main Dining Hall"),
        HmsrBellSlotKt("bell-1300", "13:00", "Siesta & Leaders Roundtable", "Campsite / Admin"),
        HmsrBellSlotKt("bell-1400", "14:00", "Afternoon Program Block 4", "Program Areas"),
        HmsrBellSlotKt("bell-1500", "15:00", "Afternoon Program Block 5", "Program Areas"),
        HmsrBellSlotKt("bell-1600", "16:00", "Troop Open Swim, Shoot & Patrol Time", "Pool / Ranges"),
        HmsrBellSlotKt("bell-1745", "17:45", "Evening Retreat & Colors", "Parade Field"),
        HmsrBellSlotKt("bell-1800", "18:00", "Dinner", "Main Dining Hall"),
        HmsrBellSlotKt("bell-1930", "19:30", "Evening Campwide Game / OA Campfire", "Parade / OA Ring"),
        HmsrBellSlotKt("bell-2200", "22:00", "Taps & Quiet Hours", "All Campsites")
    ),
    val ceremony: CeremonyProgramStateKt = CeremonyProgramStateKt()
)

data class UnitCutoverChecksKt(
    val graceRosterCleared: Boolean = false,
    val key3YptVerified: Boolean = false,
    val gtss2027Shared: Boolean = false,
    val gtaGrandfatheringBriefed: Boolean = false
) {
    val completedCount: Int
        get() = listOf(graceRosterCleared, key3YptVerified, gtss2027Shared, gtaGrandfatheringBriefed).count { it }
}

data class FundraiserShiftSlotKt(
    val id: String,
    val windowLabel: String,
    val stationTitle: String,
    val leadCollaborator: String,
    val status: String = "Assigned", // "Open" | "Assigned" | "Checked In"
    val notes: String = ""
)

data class WinterDriverManifestRowKt(
    val id: String,
    val driverName: String, // Adult driver only — zero youth PII
    val vehicleLabel: String,
    val leg: String = "both", // "both" | "outbound" | "return"
    val youthSeatsAssigned: Int = 0, // Aggregate seat count only — zero youth PII
    val adultCountInVehicle: Int = 1,
    val yptAndInsuranceVerified: Boolean = true
)

data class FieldOpsV370StateKt(
    val viewDensity: String = "full", // "full" | "compact"
    val pinnedCardIds: List<String> = listOf("v370-cutover", "v370-klondike-ops"),
    val collapsedCardIds: List<String> = emptyList(),
    val cutoverChecksByUnit: Map<String, UnitCutoverChecksKt> = emptyMap(),
    val plannedVisitMonths2027: Map<String, List<Int>> = mapOf(
        "pack-307" to listOf(1, 3, 5, 9, 11),
        "pack-333" to listOf(1, 3, 5, 9, 11),
        "pack-358" to listOf(1, 2, 4, 9, 11),
        "troop-358" to listOf(1, 2, 4, 9, 11),
        "pack-585" to listOf(1, 2, 5, 10, 12),
        "troop-585" to listOf(1, 2, 5, 10, 12)
    ),
    val klondikeTempF: Int = 26,
    val klondikeWindMph: Int = 14,
    val klondikeWarmupMinutes: Int = 30,
    val fundraiserShifts: List<FundraiserShiftSlotKt> = listOf(
        FundraiserShiftSlotKt(
            id = "sh-unload",
            windowLabel = "06:30 – 07:15 AM",
            stationTitle = "Truck Unload & Master Case Count",
            leadCollaborator = "Chad Geist",
            status = "Assigned",
            notes = "Verify Krispy Kreme master dozens & Giving Bean case count"
        ),
        FundraiserShiftSlotKt(
            id = "sh-sort",
            windowLabel = "07:15 – 08:15 AM",
            stationTitle = "Patrol Table Pairing (Donuts + Coffee)",
            leadCollaborator = "Lauren Brensinger",
            status = "Assigned",
            notes = "Stage labeled family stacks alphabetically with two-deep floor coverage"
        ),
        FundraiserShiftSlotKt(
            id = "sh-curb",
            windowLabel = "08:15 – 10:30 AM",
            stationTitle = "Family Curbside Check-Out & Sign-Off",
            leadCollaborator = "Ryan Parsons",
            status = "Assigned",
            notes = "Scout-in-uniform runners in buddy pairs; initial master pickup sheet"
        ),
        FundraiserShiftSlotKt(
            id = "sh-pos",
            windowLabel = "08:15 – 11:00 AM",
            stationTitle = "Walk-Up Extra-Box POS & Treasurer Audit",
            leadCollaborator = "Caryn",
            status = "Assigned",
            notes = "Track extra dozens/bags & dual-adult cash box sign-off with Jenna Savitsky"
        )
    ),
    val okpikCheckedIds: Map<String, Boolean> = emptyMap(),
    val driverManifest: List<WinterDriverManifestRowKt> = emptyList()
)

data class CapturedBeanItemKt(
    val id: String,
    val title: String,
    val body: String,
    val sourceLabel: String = "Google Dreambeans Share",
    val routedTo: String = "inbox",
    val createdAt: String = ""
)

data class DreambeansBridgeStateKt(
    val digestRecipientEmail: String = "geisty3@gmail.com",
    val lastBrewReadDate: String = "",
    val brewShuffleSeed: Int = 0,
    val deckExpanded: Boolean = true,
    val capturedBeans: List<CapturedBeanItemKt> = emptyList()
)

data class HmsrTacticalStationPinKt(
    val id: String,
    val code: String,
    val title: String,
    val lat: Double,
    val lon: Double,
    val status: String = "Open", // "Open" | "Active Patrol" | "Warming Tent" | "Hold"
    val hasWarmingTent: Boolean = false,
    val patrolQueueCount: Int = 0, // Aggregate count only — zero youth PII
    val leadNote: String = ""
)

data class FlagshipV390StateKt(
    val selectedMapPinId: String = "pin-st3",
    val hmsrStationPins: List<HmsrTacticalStationPinKt> = listOf(
        HmsrTacticalStationPinKt(
            id = "pin-st1",
            code = "ST-1",
            title = "Sled Inspection & Check-In Gate",
            lat = 40.6344,
            lon = -76.0291,
            status = "Open",
            hasWarmingTent = true,
            patrolQueueCount = 0,
            leadNote = "Verify 7-point sled gear checklist & buddy tags"
        ),
        HmsrTacticalStationPinKt(
            id = "pin-st2",
            code = "ST-2",
            title = "Fire-Building & Boiling Water Challenge",
            lat = 40.6369,
            lon = -76.0289,
            status = "Open",
            hasWarmingTent = false,
            patrolQueueCount = 0,
            leadNote = "Natural tinder + snow base platform"
        ),
        HmsrTacticalStationPinKt(
            id = "pin-st3",
            code = "ST-3",
            title = "Hypothermia & SAM Splint Ridge Rescue",
            lat = 40.6384,
            lon = -76.0242,
            status = "Open",
            hasWarmingTent = true,
            patrolQueueCount = 0,
            leadNote = "North Woods junction — FRS Ch 3 medical link"
        ),
        HmsrTacticalStationPinKt(
            id = "pin-st4",
            code = "ST-4",
            title = "Compass Azimuth & Two-Man Crosscut Saw",
            lat = 40.6375,
            lon = -76.0261,
            status = "Open",
            hasWarmingTent = false,
            patrolQueueCount = 0,
            leadNote = "Eye/glove PPE check before saw clock starts"
        ),
        HmsrTacticalStationPinKt(
            id = "pin-st5",
            code = "ST-5",
            title = "Ice-Rescue Throw Bag & Lashing Tripod",
            lat = 40.6342,
            lon = -76.0247,
            status = "Open",
            hasWarmingTent = true,
            patrolQueueCount = 0,
            leadNote = "Shoreline throw-zone only — zero ice entry"
        )
    ),
    val lastVoiceTranscript: String = "",
    val lastEcosystemSyncStamp: String = ""
)

data class UnitServicePlanMilestoneKt(
    val id: String,
    val label: String,
    val done: Boolean = false
)

data class UnitServicePlanGoalKt(
    val id: String,
    val unitId: String,
    val title: String,
    val category: String = "Membership & Renewal",
    val targetDate: String = "2027-03-15",
    val status: String = "Active", // "Active" | "Milestone Met" | "Celebrated"
    val unitOwnerRole: String = "Key 3 Leadership Team",
    val collaborativeSupportNote: String = "",
    val milestones: List<UnitServicePlanMilestoneKt> = emptyList(),
    val updatedAt: String = ""
)

data class FieldCheckpointEntryKt(
    val id: String,
    val label: String,
    val createdAt: String,
    val contactsCount: Int = 0,
    val unitsUnder25Count: Int = 0,
    val uspGoalsCount: Int = 0,
    val patrolsScoredCount: Int = 0,
    val outingReadinessPct: Int = 0,
    val snapshotJson: String = ""
)

data class PatrolTrailCheckInKt(
    val patrolName: String, // Unit + Patrol name only — zero youth PII
    val clearedStationCodes: List<String> = emptyList(),
    val lastSeenHHMM: String = "--:--"
)

data class PlatformV400StateKt(
    val missionMode: String = "standard", // "standard" | "unit-visit-night" | "oley-rt-night" | "hmsr-klondike-command" | "feb8-fundraiser-dock"
    val vaultPinHash: String = "",
    val vaultPasskeyCredentialId: String = "",
    val vaultAutoLockConfidential: Boolean = false,
    val checkpoints: List<FieldCheckpointEntryKt> = emptyList(),
    val unitServicePlanGoals: List<UnitServicePlanGoalKt> = emptyList(),
    val patrolTrailAccountability: List<PatrolTrailCheckInKt> = emptyList(),
    val klondikeRotationStartedEpochMs: Long? = null
)

data class FrontierMasterUnitMetaOverrideKt(
    val corridorNote: String = "",
    val meetingNightNote: String = "",
    val assignedUc: String = ""
)

data class VolunteerRecognitionSpotEntryKt(
    val id: String,
    val date: String,
    val adultVolunteerName: String, // Adult volunteer only — strictly zero youth PII
    val unitCode: String,
    val awardTrack: String = "Frontiersman Award",
    val citationNote: String,
    val updatedAt: String = ""
)

data class RtPresenterPipelineSlotKt(
    val id: String,
    val monthLabel: String,
    val topicTitle: String,
    val presenterName: String,
    val rtStaffLead: String = "Chad Geist",
    val status: String = "Confirmed" // "Confirmed" | "Invited" | "Needs Lead"
)

data class Troop377FeederPackCountKt(
    val packCode: String,
    val expectedAolCount: Int = 0, // Aggregate count only — zero youth PII
    val visitCompleted: Boolean = false
)

data class DistrictOpsV410StateKt(
    val unitMetaOverrides: Map<String, FrontierMasterUnitMetaOverrideKt> = emptyMap(),
    val rtPresentUnitCodes: List<String> = emptyList(),
    val rtAttendanceHistoryByMonth: Map<String, List<String>> = emptyMap(),
    val selectedMatchUnitCodes: List<String> = listOf("T-377F", "T-307F", "T-529B"),
    val hybridStreamChecks: Map<String, Boolean> = emptyMap(),
    val spotlightUnitCode: String = "P-333F",
    val spotlightWinNote: String = "",
    val rtPresenterPipeline: List<RtPresenterPipelineSlotKt> = listOf(
        RtPresenterPipelineSlotKt(
            id = "rtp-jan",
            monthLabel = "Jan 2027",
            topicTitle = "2027 GTSS & GTA Grandfathering + Klondike Sled Prep",
            presenterName = "Guest Speaker & Activities Staff",
            rtStaffLead = "Andy Rimby & Chad Geist",
            status = "Confirmed"
        ),
        RtPresenterPipelineSlotKt(
            id = "rtp-feb",
            monthLabel = "Feb 2027",
            topicTitle = "Blue & Gold / AOL-to-Troop Bridging & HMSR Early-Bird Push",
            presenterName = "February Guest Presenter",
            rtStaffLead = "Andy Rimby",
            status = "Confirmed"
        ),
        RtPresenterPipelineSlotKt(
            id = "rtp-mar",
            monthLabel = "Mar 2027",
            topicTitle = "Scout Quest (\"Merit Badges to Careers\") & Spring BALOO / IOLS Prep",
            presenterName = "Al Tomaselli & Andrew Heizmann",
            rtStaffLead = "Chad Geist",
            status = "Invited"
        ),
        RtPresenterPipelineSlotKt(
            id = "rtp-apr",
            monthLabel = "Apr 2027",
            topicTitle = "Daniel Boone Day Camp, HMSR Medical Part C & Spring Recruiting",
            presenterName = "Randy Harders & Abby Wertman",
            rtStaffLead = "RT Staff Quarterly Team",
            status = "Needs Lead"
        )
    ),
    val volunteerRecognitionLog: List<VolunteerRecognitionSpotEntryKt> = emptyList(),
    val scoutQuestStationHostCodes: List<String> = emptyList(),
    val scoutQuestAolPackCodes: List<String> = emptyList(),
    val troop377CrossoverFeederCounts: List<Troop377FeederPackCountKt> = listOf(
        Troop377FeederPackCountKt("P-333F", 0, false),
        Troop377FeederPackCountKt("P-307F", 0, false),
        Troop377FeederPackCountKt("P-508F", 0, false),
        Troop377FeederPackCountKt("P-358B", 0, false)
    ),
    val troop377Jan31EarlyBirdCount: Int = 0,
    val troop377OrientationChecks: Map<String, Boolean> = emptyMap()
)

data class UnitJan1CorTriageItemKt(
    val unitId: String,
    val corSignoffReady: Boolean = false,
    val key3ActiveAndSafeguardingCurrent: Boolean = false,
    val councilSyncExceptionsCount: Int = 0, // Aggregate count only — zero youth PII
    val charterAgreementDate: String = "",
    val feb2028CycleBriefed: Boolean = false
)

data class DeliveryPickupBayLotKt(
    val id: String,
    val bayLabel: String, // Adult/Patrol bay label only — zero youth PII
    val leadAdult: String,
    val glazedDozensOrdered: Int = 0,
    val assortedDozensOrdered: Int = 0,
    val coffeeBagsOrdered: Int = 0,
    val sortedReady: Boolean = false,
    val pickedUpComplete: Boolean = false,
    val varianceNote: String = ""
)

data class RtTopicPollOptionKt(
    val id: String,
    val topicTitle: String,
    val votes: Int = 0
)

data class FieldOpsV430StateKt(
    val corTriageByUnit: Map<String, UnitJan1CorTriageItemKt> = listOf(
        "pack-307", "pack-333", "pack-358", "troop-358", "pack-585", "troop-585"
    ).associateWith { UnitJan1CorTriageItemKt(unitId = it) },
    val deliveryDayBays: List<DeliveryPickupBayLotKt> = listOf(
        DeliveryPickupBayLotKt("bay-a", "Bay A • Patrol / Family Pickup 1", "Jenna Savitsky"),
        DeliveryPickupBayLotKt("bay-b", "Bay B • Patrol / Family Pickup 2", "Caryn"),
        DeliveryPickupBayLotKt("bay-c", "Bay C • Patrol / Family Pickup 3", "Lauren Brensinger"),
        DeliveryPickupBayLotKt("bay-d", "Bay D • Patrol / Family Pickup 4", "Ryan Parsons"),
        DeliveryPickupBayLotKt("bay-e", "Bay E • Extra / Walk-Up Reserve", "Chad Geist")
    ),
    val masterTruckVerified: Boolean = false,
    val glazeStagingStartedEpochMs: Long? = null,
    val deliveryVarianceSummary: String = "",
    val selectedAlmanacVenueId: String = "hmsr", // "hmsr" | "oley-rt" | "fleetwood-park"
    val almanacDateIso: String = LocalDate.now().toString(),
    val eapRangerOrVenueContact: String = "HMSR Campmaster / Ranger Desk (set live duty # on arrival)",
    val eapHealthOfficerRole: String = "Unit Health Officer & Two-Deep Lead",
    val eapRallyPointNote: String = "Main Parade Field Flagpole (Primary) • Dining Hall Porch (Severe Weather)",
    val eapIncidentChecks: Map<String, Boolean> = emptyMap(),
    val rtTopicPollOptions: List<RtTopicPollOptionKt> = listOf(
        RtTopicPollOptionKt("poll-gtss2027", "2027 GTSS & Advancement Grandfathering Q&A", 0),
        RtTopicPollOptionKt("poll-aol-bridge", "AOL-to-Troop Crossover & Spring Recruiting Playbook", 0),
        RtTopicPollOptionKt("poll-hmsr-med", "HMSR Summer Camp Prep & Medical Part C Clinic Tips", 0),
        RtTopicPollOptionKt("poll-feb2028", "Preparing for Unit-Managed Feb 2028 Common Renewal Cycle", 0),
        RtTopicPollOptionKt("poll-scoutquest", "Scout Quest (\"Merit Badges to Careers\") Station Hosting", 0)
    )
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
    val trailFieldOps: TrailFieldOpsStateKt = TrailFieldOpsStateKt(),
    val fieldCommandV360: FieldCommandV360StateKt = FieldCommandV360StateKt(),
    val fieldOpsV370: FieldOpsV370StateKt = FieldOpsV370StateKt(),
    val dreambeansBridge: DreambeansBridgeStateKt = DreambeansBridgeStateKt(),
    val flagshipV390: FlagshipV390StateKt = FlagshipV390StateKt(),
    val platformV400: PlatformV400StateKt = PlatformV400StateKt(),
    val districtOpsV410: DistrictOpsV410StateKt = DistrictOpsV410StateKt(),
    val fieldOpsV430: FieldOpsV430StateKt = FieldOpsV430StateKt()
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
