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

data class OfficialUnitMetricsKt(
    val training: String = "",
    val size: String = "",
    val growth: String = "",
    val advancementsLeadership: String = "",
    val outdoorSuperActivity: String = "",
    val retention: String = ""
) {
    val enteredCount: Int
        get() = listOf(
            training,
            size,
            growth,
            advancementsLeadership,
            outdoorSuperActivity,
            retention
        ).count { it.trim().isNotEmpty() }

    fun cellOrDash(raw: String): String = raw.trim().ifEmpty { "—" }

    fun compactSummary(): String {
        val count = enteredCount
        if (count == 0) return "— (0/6)"
        val unitSize = this.size
        val parts = buildList {
            if (unitSize.isNotBlank()) add("Size ${unitSize.trim()}")
            if (training.isNotBlank()) add("Trn ${training.trim()}")
            if (retention.isNotBlank()) add("Ret ${retention.trim()}")
        }
        return if (parts.isNotEmpty()) "${parts.joinToString(" · ")} ($count/6)" else "$count/6 Entered"
    }

    fun oneLineSummary(): String {
        return listOf(
            "Training" to training,
            "Size" to size,
            "Growth" to growth,
            "Advancements / Leadership" to advancementsLeadership,
            "Outdoor / Super Activity" to outdoorSuperActivity,
            "Retention" to retention
        ).joinToString(" · ") { (label, v) -> "$label: ${cellOrDash(v)}" }
    }

    fun bulletLines(indent: String = "   • "): List<String> = listOf(
        "${indent}Training: ${cellOrDash(training)}",
        "${indent}Size: ${cellOrDash(size)}",
        "${indent}Growth: ${cellOrDash(growth)}",
        "${indent}Advancements / Leadership: ${cellOrDash(advancementsLeadership)}",
        "${indent}Outdoor / Super Activity: ${cellOrDash(outdoorSuperActivity)}",
        "${indent}Retention: ${cellOrDash(retention)}"
    )
}

data class OfficialUnitMetricsSnapshotKt(
    val id: String,
    val recordedDate: String,
    val metrics: OfficialUnitMetricsKt,
    val note: String = ""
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
    val youthMemberCount: Int = 0,
    val unitMetrics: OfficialUnitMetricsKt = OfficialUnitMetricsKt(),
    val unitMetricsHistory: List<OfficialUnitMetricsSnapshotKt> = emptyList()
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
        AolPackBridgeCard("pack-307", "Pack 307", 0, false, "", 0, ""),
        AolPackBridgeCard("pack-333", "Pack 333", 0, false, "", 0, ""),
        AolPackBridgeCard("pack-358", "Pack 358", 0, false, "", 0, ""),
        AolPackBridgeCard("pack-585", "Pack 585", 0, false, "", 0, "")
    ),
    val troopDirectory: List<FrontierTroopDirectoryEntry> = emptyList()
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
    val sortingTableNotes: String = ""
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
    val activeStationName: String = "",
    val timerMinutesDefault: Int = 12,
    val entries: List<StationJudgeEntry> = emptyList(),
    val multiStationScores: Map<String, List<StationJudgeEntry>> = emptyMap(),
    val expectedPatrols: List<StationPatrolDispatchItem> = emptyList(),
    val sledInspectionItems: List<SledInspectionItem> = emptyList()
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
    val safeSupervision: Boolean = false,
    val safeAssessment: Boolean = false,
    val safeFitnessSkill: Boolean = false,
    val safeEquipmentEnv: Boolean = false,
    val hazardousWeatherCurrent: Boolean = false,
    val nearestMedicalFacility: String = "",
    val councilEmergencyContact: String = "",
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
    val patrolNames: List<String> = emptyList(),
    val rotationOffset: Int = 0,
    val gearItems: List<QuartermasterGearItem> = emptyList()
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
    val activeWaypointId: String = "wp-frontier-rt",
    val waypoints: List<FieldWaypointKt> = listOf(
        FieldWaypointKt(
            id = "wp-frontier-rt",
            label = "Christ Lutheran Church (Oley Roundtable)",
            lat = 40.3621,
            lon = -75.7457,
            elevationFt = 380,
            note = "325 Covered Bridge Rd, Oley, PA 19547"
        ),
        FieldWaypointKt(
            id = "wp-hmsr-parade",
            label = "Hawk Mountain Scout Reservation (HMSR)",
            lat = 40.6350,
            lon = -76.0280,
            elevationFt = 820,
            note = "402 Blue Mountain Rd, Schuylkill Haven, PA 17972"
        )
    ),
    val campfireTitle: String = "",
    val selectedMinuteId: String = "min-ember",
    val campfireSlots: List<CampfireProgramSlotKt> = emptyList(),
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
    val meals: List<CampMealSlotKt> = emptyList(),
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
    val ceremonyTitle: String = "",
    val ceremonyType: String = "Court of Honor", // "Court of Honor" | "Blue & Gold / Crossover"
    val slots: List<CeremonySlotKt> = emptyList(),
    val checkedGearIds: Map<String, Boolean> = emptyMap()
)

data class FieldCommandV360StateKt(
    val rtAttendingUnitIds: List<String> = emptyList(),
    val deActionQueue: List<DistrictDeActionItemKt> = emptyList(),
    val radioChannels: List<EventRadioChannelSlotKt> = emptyList(),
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
    val pinnedCardIds: List<String> = emptyList(),
    val collapsedCardIds: List<String> = emptyList(),
    val cutoverChecksByUnit: Map<String, UnitCutoverChecksKt> = emptyMap(),
    val plannedVisitMonths2027: Map<String, List<Int>> = emptyMap(),
    val klondikeTempF: Int = 26,
    val klondikeWindMph: Int = 14,
    val klondikeWarmupMinutes: Int = 30,
    val fundraiserShifts: List<FundraiserShiftSlotKt> = emptyList(),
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
    val deckExpanded: Boolean = false,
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
    val selectedMapPinId: String = "pin-hq",
    val hmsrStationPins: List<HmsrTacticalStationPinKt> = listOf(
        HmsrTacticalStationPinKt(
            id = "pin-hq",
            code = "HQ",
            title = "HMSR Campmaster HQ",
            lat = 40.6350,
            lon = -76.0280,
            status = "Open",
            hasWarmingTent = false,
            patrolQueueCount = 0,
            leadNote = ""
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
    val selectedMatchUnitCodes: List<String> = emptyList(),
    val hybridStreamChecks: Map<String, Boolean> = emptyMap(),
    val spotlightUnitCode: String = "",
    val spotlightWinNote: String = "",
    val rtPresenterPipeline: List<RtPresenterPipelineSlotKt> = emptyList(),
    val volunteerRecognitionLog: List<VolunteerRecognitionSpotEntryKt> = emptyList(),
    val scoutQuestStationHostCodes: List<String> = emptyList(),
    val scoutQuestAolPackCodes: List<String> = emptyList(),
    val troop377CrossoverFeederCounts: List<Troop377FeederPackCountKt> = emptyList(),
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
    val deliveryDayBays: List<DeliveryPickupBayLotKt> = emptyList(),
    val masterTruckVerified: Boolean = false,
    val glazeStagingStartedEpochMs: Long? = null,
    val deliveryVarianceSummary: String = "",
    val selectedAlmanacVenueId: String = "hmsr", // "hmsr" | "oley-rt" | "fleetwood-park"
    val almanacDateIso: String = LocalDate.now().toString(),
    val eapRangerOrVenueContact: String = "",
    val eapHealthOfficerRole: String = "",
    val eapRallyPointNote: String = "",
    val eapIncidentChecks: Map<String, Boolean> = emptyMap(),
    val rtTopicPollOptions: List<RtTopicPollOptionKt> = emptyList()
)

data class TrustedLeaderSenderKt(
    val email: String,
    val name: String,
    val role: String,
    val targetOrgId: String,
    val defaultTarget: String = "unit-contact",
    val updatedAt: String = ""
)

data class Wave1OnboardingStateKt(
    val trustedLeaderSenders: List<TrustedLeaderSenderKt> = emptyList(),
    val importedSyncKeys: List<String> = emptyList(),
    val deletedContactIds: List<String> = emptyList()
)

data class Wave3AolPackBridgePlanKt(
    val unitId: String,
    val expectedAolCount: Int = 0,
    val troopVisitDate: String = "",
    val crossoverCeremonyDate: String = "",
    val targetTroopCodes: List<String> = emptyList(),
    val jan1ActiveTransferVerified: Boolean = false,
    val notes: String = ""
)

data class Wave3OperationsStateKt(
    val aolBridgeByPack: Map<String, Wave3AolPackBridgePlanKt> = mapOf(
        "pack-307" to Wave3AolPackBridgePlanKt(unitId = "pack-307", targetTroopCodes = listOf("T-307F")),
        "pack-333" to Wave3AolPackBridgePlanKt(unitId = "pack-333"),
        "pack-358" to Wave3AolPackBridgePlanKt(unitId = "pack-358", targetTroopCodes = listOf("T-358B")),
        "pack-585" to Wave3AolPackBridgePlanKt(unitId = "pack-585", targetTroopCodes = listOf("T-585F"))
    ),
    val gtssTentingSeparateAnd2YrVerified: Boolean = false,
    val gtssEscooterAndBuddyBriefed: Boolean = false,
    val gtssRequirePartC72Hr: Boolean = false,
    val awardArrowheadTenureMet: Boolean = false,
    val awardCommissionerKeyProjectNote: String = ""
)

data class HmsrDailyAdultCoverageKt(
    val day: String, // "Sun" | "Mon" | "Tue" | "Wed" | "Thu" | "Fri" | "Sat"
    val registered21PlusCount: Int = 0,
    val female21PlusCount: Int = 0
)

data class Wave4OperationsStateKt(
    val hmsrFemaleYouthAttending: Boolean = false,
    val hmsrPaidEarlyBirdCount: Int = 0,
    val hmsrPaidRegularCount: Int = 0,
    val hmsrCampershipRequestedCount: Int = 0,
    val hmsrDailyAdultCoverage: Map<String, HmsrDailyAdultCoverageKt> = listOf(
        "Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"
    ).associateWith { d -> HmsrDailyAdultCoverageKt(day = d) },
    val pairedDenChiefCount358: Int = 0,
    val pairedDenChiefCount585: Int = 0,
    val pairedJointEventDate358: String = "",
    val pairedJointEventDate585: String = "",
    val klondikeEventTitleOverride: String = ""
)

data class Wave5UnitSuccessionAndBudgetPlanKt(
    val unitId: String,
    val successionStatus: String = "Unset", // "Unset" | "Recruiting" | "Apprentice" | "Solid"
    val apprenticeRoleNote: String = "", // Adult role/name only — strictly zero youth PII
    val iolsOrBalooTargetCount: Int = 0,
    val renewalBillingMode: String = "Unset", // "Unset" | "Family-Pay" | "Unit-Pay" | "Hybrid"
    val annualBudgetAdopted: Boolean = false,
    val feb2028CommonCycleReady: Boolean = false,
    val annualDuesNote: String = ""
)

data class DistrictEventStaffAssignmentKt(
    val id: String,
    val adultName: String, // Adult volunteer only — strictly zero youth PII
    val dutyRole: String = "Station Mayor", // "Event Chair" | "Health Officer / Medic" | "Short-Term Camp Admin" | "Station Mayor" | "HQ Radio & Check-In"
    val eventTitle: String = "Frontier District Event",
    val yptVerified: Boolean = true,
    val cert5YrVerified: Boolean = false,
    val updatedAt: String = ""
)

data class FundraiserFinancialSettlementKt(
    val glazedSellPrice: Double = 0.0,
    val glazedWholesaleCost: Double = 0.0,
    val assortedSellPrice: Double = 0.0,
    val assortedWholesaleCost: Double = 0.0,
    val coffeeSellPrice: Double = 0.0,
    val coffeeWholesaleCost: Double = 0.0,
    val supplyAndDeliveryExpense: Double = 0.0,
    val vendorInvoicePaid: Boolean = false,
    val treasurerDepositVerified: Boolean = false,
    val settlementNote: String = ""
)

data class PostOutingGearTriageKt(
    val wetTentsDryingCount: Int = 0,
    val stoveOrLanternRepairCount: Int = 0,
    val consumablesRestockNote: String = "",
    val assignedQmPatrolNote: String = "", // Patrol name only — strictly zero youth PII
    val allBinsReturnedVerified: Boolean = false
)

data class Wave5OperationsStateKt(
    val unitPlansByUnit: Map<String, Wave5UnitSuccessionAndBudgetPlanKt> = listOf(
        "pack-307", "pack-333", "pack-358", "troop-358", "pack-585", "troop-585"
    ).associateWith { uid -> Wave5UnitSuccessionAndBudgetPlanKt(unitId = uid) },
    val rtHandoutResourceLinksNote: String = "",
    val rtDistrictAnnouncementsNote: String = "",
    val districtEventStaffRoster: List<DistrictEventStaffAssignmentKt> = emptyList(),
    val fundraiserSettlement: FundraiserFinancialSettlementKt = FundraiserFinancialSettlementKt(),
    val postOutingGearTriage: PostOutingGearTriageKt = PostOutingGearTriageKt()
)

data class Wave6UnitRecruitmentAndOutdoorPlanKt(
    val unitId: String,
    val joinNightDate: String = "",
    val beAScoutPinVerified: Boolean = false,
    val onlineAppsReviewedCurrent: Boolean = false,
    val newFamilyWelcomeChairNote: String = "", // Adult volunteer only — strictly zero youth PII
    val targetNewYouthGoal: Int = 0, // Aggregate goal only — strictly zero youth PII
    val outdoorRhythmStatus: String = "Unset", // "Unset" | "Building" | "Monthly Active" | "Year-Round"
    val summerOrDayCampBooked: Boolean = false,
    val annualCalendarShared: Boolean = false,
    val superActivityDestinationNote: String = ""
)

data class RtBreakoutRunOfShowPlanKt(
    val openingHook3Min: String = "",
    val coreDemo12Min: String = "",
    val unitTakeaway5Min: String = "",
    val cubFacilitatorAdult: String = "",
    val troopFacilitatorAdult: String = "",
    val avAndHandoutsReady: Boolean = false
)

data class DistrictEventContingencyPlanKt(
    val hostPermitConfirmed: Boolean = false,
    val firstAidAndWarmingStocked: Boolean = false,
    val weatherPosture: String = "Green — Full Outdoor",
    val parkingAndTrailerNote: String = "",
    val nearestUrgentCareNote: String = "",
    val campmasterOrFacilityContact: String = ""
)

data class Troop377SpecialEventHospitalityKt(
    val eventTitle: String = "",
    val eventDate: String = "",
    val venueSetupNote: String = "",
    val hospitalityLead: String = "Chad Geist",
    val expectedGuestsCount: Int = 0, // Aggregate headcount only — strictly zero youth PII
    val ceremonyScriptReady: Boolean = false,
    val hallSetupVerified: Boolean = false
)

data class Troop377NewScoutOnboardingKt(
    val incomingFirstYearCount: Int = 0, // Aggregate count only — strictly zero youth PII
    val parentOrientationHeld: Boolean = false,
    val patrolAndHandbookAssignedCount: Int = 0,
    val shakeoutCampoutCompletedCount: Int = 0,
    val hmsrFirstYearProgramNote: String = "",
    val troopGuideAsmMentor: String = "" // Adult ASM mentor only — strictly zero youth PII
)

data class Wave6OperationsStateKt(
    val unitRecruitmentAndOutdoorByUnit: Map<String, Wave6UnitRecruitmentAndOutdoorPlanKt> = listOf(
        "pack-307", "pack-333", "pack-358", "troop-358", "pack-585", "troop-585"
    ).associateWith { uid -> Wave6UnitRecruitmentAndOutdoorPlanKt(unitId = uid) },
    val rtBreakoutRunOfShow: RtBreakoutRunOfShowPlanKt = RtBreakoutRunOfShowPlanKt(),
    val districtEventContingency: DistrictEventContingencyPlanKt = DistrictEventContingencyPlanKt(),
    val troop377Hospitality: Troop377SpecialEventHospitalityKt = Troop377SpecialEventHospitalityKt(),
    val troop377NewScoutOnboarding: Troop377NewScoutOnboardingKt = Troop377NewScoutOnboardingKt()
)

data class Wave7UnitAdvancementAndCharterPlanKt(
    val unitId: String,
    val scoutbookPlusSynced: Boolean = false,
    val recognitionCadenceStatus: String = "Unset", // "Unset" | "Ad-Hoc" | "Monthly Pack / Quarterly CoH" | "Immediate + Ceremonial"
    val nextCelebrationDate: String = "",
    val advancementChairAdult: String = "", // Adult volunteer only — strictly zero youth PII
    val youthLeadershipOrDenChiefActive: Boolean = false,
    val annualReportPresentedToCharter: Boolean = false,
    val facilityWalkthroughVerified: Boolean = false,
    val serviceOrScoutSundayDate: String = "",
    val charterPartnerGratitudeNote: String = ""
)

data class DcHuddleActionItemKt(
    val id: String,
    val owner: String = "Chad Geist",
    val targetUnitCode: String = "All Frontier",
    val topicSummary: String = "",
    val dueDate: String = "",
    val resolved: Boolean = false,
    val updatedAt: String = ""
)

data class DistrictEventAfterActionPlaybookKt(
    val eventTitle: String = "",
    val participatingPatrolsOrDensCount: Int = 0, // Aggregate count only — strictly zero youth PII
    val registeredAdultVolunteersCount: Int = 0,
    val whatWorkedBestNote: String = "",
    val fixForNextYearNote: String = "",
    val gearAndConsumablesRestockNote: String = "",
    val thankYouNotesSent: Boolean = false
)

data class Troop377ServiceProjectEntryKt(
    val id: String,
    val projectTitle: String = "",
    val serviceDate: String = "",
    val beneficiaryOrg: String = "",
    val youthCount: Int = 0, // Aggregate headcount only — strictly zero youth PII
    val adultCount: Int = 0,
    val hoursPerPerson: Double = 2.0,
    val isConservation: Boolean = false,
    val adultLead: String = "Chad Geist",
    val loggedInScoutbookPlus: Boolean = false,
    val updatedAt: String = ""
)

data class Troop377CampoutCommissarySafetyKt(
    val activePatrolMenusCount: Int = 0,
    val menusAndDutyRostersVerifiedCount: Int = 0,
    val allergyAndDietaryControlsConfirmed: Boolean = false,
    val adultLiquidFuelSupervisionVerified: Boolean = false,
    val bearBagOrCritterLockConfirmed: Boolean = false,
    val waterAndFuelReservesNote: String = "",
    val grubmasterAdultAdvisor: String = ""
)

data class Wave7OperationsStateKt(
    val unitAdvancementAndCharterByUnit: Map<String, Wave7UnitAdvancementAndCharterPlanKt> = listOf(
        "pack-307", "pack-333", "pack-358", "troop-358", "pack-585", "troop-585"
    ).associateWith { uid -> Wave7UnitAdvancementAndCharterPlanKt(unitId = uid) },
    val dcHuddleActions: List<DcHuddleActionItemKt> = emptyList(),
    val dcCouncilSyncWinsNote: String = "",
    val dcCalendarHeadsUpNote: String = "",
    val districtEventAfterAction: DistrictEventAfterActionPlaybookKt = DistrictEventAfterActionPlaybookKt(),
    val troop377ServiceProjects: List<Troop377ServiceProjectEntryKt> = emptyList(),
    val troop377CommissarySafety: Troop377CampoutCommissarySafetyKt = Troop377CampoutCommissarySafetyKt()
)

data class Wave8UnitRetentionPlanKt(
    val unitId: String,
    val familyPulseCheckCompleted: Boolean = false,
    val inactiveOutreachCadence: String = "Unset", // "Unset" | "Ad-Hoc" | "3-Absence Check-In" | "Proactive Den/Patrol Outreach"
    val familiesNeedingFollowUpCount: Int = 0, // Aggregate count only — strictly zero youth PII
    val retentionLeadAdult: String = "",
    val programHighlightHookNote: String = ""
)

data class PairedSiblingBridgePlanKt(
    val pairKey: String,
    val label: String,
    val denChiefsPlacedCount: Int = 0, // Aggregate count only — strictly zero youth PII
    val jointEventOrCrossoverDate: String = "",
    val gearAndTrailerSharingAgreed: Boolean = false,
    val jointCommitteeCheckInHeld: Boolean = false,
    val troopLiaisonAdult: String = ""
)

data class RtGuestSpeakerSlotKt(
    val id: String,
    val monthOrDateLabel: String = "",
    val speakerAdultName: String = "",
    val roleOrCommittee: String = "",
    val segmentTopic: String = "",
    val allocatedMinutes: Int = 10,
    val materialsReceived: Boolean = false,
    val updatedAt: String = ""
)

data class DistrictEventBudgetAndPatchesKt(
    val eventTitle: String = "",
    val patchesOrderedCount: Int = 0,
    val patchesOnHandCount: Int = 0,
    val ribbonsAndAwardsReady: Boolean = false,
    val estimatedParticipantsCount: Int = 0,
    val perParticipantFeeDollars: Double = 0.0,
    val estimatedSiteAndSupplyCostDollars: Double = 0.0,
    val councilAccountCodeOrNote: String = "",
    val budgetSubmittedToDe: Boolean = false
)

data class Troop377StorefrontBoothChecklistKt(
    val venueLocationLabel: String = "",
    val twoDeepAdultCashCustodiansConfirmed: Boolean = false,
    val councilMoneyEarningPermitOnHand: Boolean = false,
    val changeBankStartingDollars: Double = 0.0,
    val digitalQrPaymentTested: Boolean = false,
    val youthCourtesyAndSafetyBriefed: Boolean = false,
    val boothShiftLeadAdult: String = "Chad Geist"
)

data class Troop377HmsrSwimAndDietaryPrepKt(
    val preCampSwimChecksCompletedCount: Int = 0, // Aggregate count only — strictly zero youth PII
    val preCampSwimTestDate: String = "",
    val diningHallDietaryFormsSubmittedCount: Int = 0, // Aggregate count only — zero youth medical PII
    val campershipApplicationsSubmitted: Boolean = false,
    val tradingPostAndFeeGuidanceShared: Boolean = false,
    val swimCheckCoordinatorAdult: String = ""
)

data class Wave8OperationsStateKt(
    val unitRetentionByUnit: Map<String, Wave8UnitRetentionPlanKt> = listOf(
        "pack-307", "pack-333", "pack-358", "troop-358", "pack-585", "troop-585"
    ).associateWith { uid -> Wave8UnitRetentionPlanKt(unitId = uid) },
    val siblingBridgesByKey: Map<String, PairedSiblingBridgePlanKt> = listOf(
        "paired-358" to "Pack 358B ↔ Troop 358B",
        "paired-585" to "Pack 585F ↔ Troop 585F",
        "partner-307" to "Pack 307F ↔ Partner Troop(s)",
        "partner-333" to "Pack 333F ↔ Partner Troop(s)"
    ).associate { (k, lbl) -> k to PairedSiblingBridgePlanKt(pairKey = k, label = lbl) },
    val rtGuestSpeakers: List<RtGuestSpeakerSlotKt> = emptyList(),
    val rtChurchKeySetupLeadAdult: String = "",
    val rtCoffeeHospitalityReady: Boolean = false,
    val districtEventBudgetAndPatches: DistrictEventBudgetAndPatchesKt = DistrictEventBudgetAndPatchesKt(),
    val troop377BoothChecklist: Troop377StorefrontBoothChecklistKt = Troop377StorefrontBoothChecklistKt(),
    val troop377HmsrSwimAndDietary: Troop377HmsrSwimAndDietaryPrepKt = Troop377HmsrSwimAndDietaryPrepKt()
)

data class Wave9UnitAdultTrainingAndCadencePlanKt(
    val unitId: String,
    val directContactLeadersCount: Int = 0, // Aggregate adult count only
    val positionTrainedLeadersCount: Int = 0,
    val allAdultsSafeguardingCurrent: Boolean = false,
    val unitTrainingChairAdult: String = "",
    val nextTrainingTargetNote: String = "",
    val q1AssessmentLogged: Boolean = false,
    val q2SummerProgramCheck: Boolean = false,
    val q3FallJoinBudgetCheck: Boolean = false,
    val q4RenewalKey3Check: Boolean = false
)

data class Frontier44TriageNoteboardKt(
    val priorityUnitCodes: List<String> = emptyList(),
    val openCommissionerRecruitsCount: Int = 0,
    val districtMembershipRallyNote: String = "",
    val nextDistrictKey3BriefNote: String = ""
)

data class DistrictEventCommsAndGatePlanKt(
    val checkInTableOpenTime: String = "",
    val primaryFrsGmrsChannelNote: String = "",
    val cellDeadZoneBackupNote: String = "",
    val unitsCheckedInCount: Int = 0, // Aggregate unit count only — zero youth PII
    val unitsCheckedOutCleanCount: Int = 0,
    val lostPersonProtocolBriefedToStaff: Boolean = false,
    val gateRegistrarAdult: String = ""
)

data class Troop377TrailerSafetyReadinessKt(
    val paInspectionExpirationMonth: String = "",
    val registrationAndPlateCurrent: Boolean = false,
    val tiresBearingsAndSpareVerified: Boolean = false,
    val lightsBreakawayAndChainsChecked: Boolean = false,
    val fireExtinguisherAndFirstAidInTrailer: Boolean = false,
    val approvedTowDriversNote: String = "",
    val trailerStorageLocationNote: String = ""
)

data class Troop377EagleWorkdaySupportKt(
    val activeEagleWorkdaysCount: Int = 0, // Aggregate project count only — strictly zero youth PII
    val committeeProposalReviewsCount: Int = 0,
    val fundraisingAppRulesBriefed: Boolean = false,
    val toolSafetyAdultSupervisorAssigned: Boolean = false,
    val beneficiarySignoffReminderShared: Boolean = false,
    val eagleAdvisorAdultLead: String = "Chad Geist"
)

data class Wave9OperationsStateKt(
    val unitTrainingAndCadenceByUnit: Map<String, Wave9UnitAdultTrainingAndCadencePlanKt> = listOf(
        "pack-307", "pack-333", "pack-358", "troop-358", "pack-585", "troop-585"
    ).associateWith { uid -> Wave9UnitAdultTrainingAndCadencePlanKt(unitId = uid) },
    val frontier44Triage: Frontier44TriageNoteboardKt = Frontier44TriageNoteboardKt(),
    val districtEventCommsAndGate: DistrictEventCommsAndGatePlanKt = DistrictEventCommsAndGatePlanKt(),
    val troop377TrailerSafety: Troop377TrailerSafetyReadinessKt = Troop377TrailerSafetyReadinessKt(),
    val troop377EagleSupport: Troop377EagleWorkdaySupportKt = Troop377EagleWorkdaySupportKt()
)

data class Wave10UnitAnnualCapstonePlanKt(
    val unitId: String,
    val annualPlanningConferenceHeld: Boolean = false,
    val twelveMonthCalendarPublished: Boolean = false,
    val unitSelfAssessmentReviewed: Boolean = false,
    val topCapstoneStrengthNote: String = "",
    val nextYearPriorityFocusNote: String = ""
)

data class CommissionerAnnualServiceCapstoneKt(
    val annualContinuingEdEventNote: String = "",
    val continuingEdCompleted: Boolean = false,
    val arrowheadOrExcellenceSubmitted: Boolean = false,
    val myScoutingAnnualSyncVerified: Boolean = false,
    val nextScoutingYearFocusNote: String = ""
)

data class RtAnnualThemeSlotKt(
    val id: String,
    val monthLabel: String = "",
    val coreTheme: String = "",
    val cubBreakoutLead: String = "",
    val troopBreakoutLead: String = "",
    val confirmed: Boolean = false,
    val updatedAt: String = ""
)

data class DistrictEventGearAndTrophyLockerKt(
    val pinewoodTrackAndTimerStatusNote: String = "",
    val klondikeSignsAndPolesStoredClean: Boolean = false,
    val firstAidManikinsAndKitsRestocked: Boolean = false,
    val perpetualTrophiesEngravedAndReady: Boolean = false,
    val storageCustodianAdult: String = "",
    val storageLocationNote: String = ""
)

data class Troop377CourtOfHonorPlanKt(
    val courtOfHonorDate: String = "",
    val advancementReportAndCardsPurchased: Boolean = false,
    val youthEmceeAndFlagTeamRehearsed: Boolean = false,
    val refreshmentsAndProgramPrinted: Boolean = false,
    val rankAndAwardPresentationsCount: Int = 0, // Aggregate award count only — strictly zero youth names/PII
    val eventChairAdult: String = "Chad Geist"
)

data class Troop377HealthFormBinderAuditKt(
    val activeYouthFormsCurrentCount: Int = 0, // Aggregate count only — zero individual medical PII
    val activeAdultFormsCurrentCount: Int = 0,
    val formsExpiringWithin60DaysCount: Int = 0,
    val lockedPrivacyBinderVerified: Boolean = false,
    val campoutFirstAidKitAndEpiCheck: Boolean = false,
    val medicalRecordsCoordinatorAdult: String = ""
)

data class Wave10OperationsStateKt(
    val unitAnnualCapstoneByUnit: Map<String, Wave10UnitAnnualCapstonePlanKt> = listOf(
        "pack-307", "pack-333", "pack-358", "troop-358", "pack-585", "troop-585"
    ).associateWith { uid -> Wave10UnitAnnualCapstonePlanKt(unitId = uid) },
    val commissionerAnnualCapstone: CommissionerAnnualServiceCapstoneKt = CommissionerAnnualServiceCapstoneKt(),
    val rtAnnualThemes: List<RtAnnualThemeSlotKt> = emptyList(),
    val rtAnnualCalendarPublishedToUnits: Boolean = false,
    val districtEventGearLocker: DistrictEventGearAndTrophyLockerKt = DistrictEventGearAndTrophyLockerKt(),
    val troop377CourtOfHonor: Troop377CourtOfHonorPlanKt = Troop377CourtOfHonorPlanKt(),
    val troop377HealthBinder: Troop377HealthFormBinderAuditKt = Troop377HealthFormBinderAuditKt()
)

data class LiveUnitVisitScratchpadKt(
    val activeUnitId: String = "pack-307",
    val visitDate: String = "",
    val contactFormat: String = "In-Person Visit",
    val leadersPresentNote: String = "",
    val quickStrengthsJot: String = "",
    val quickGoalsJot: String = "",
    val nextFollowUpJot: String = "",
    val nextFollowUpDueDate: String = ""
)

data class UnitMeetingNightObservationKt(
    val unitId: String,
    val lastObservedDate: String = "",
    val youthLedOpeningAndFlags: Boolean = false,
    val denOrPatrolBreakoutActive: Boolean = false,
    val handsOnGameOrSkillChallenge: Boolean = false,
    val pacingAndClosingMinuteOnTime: Boolean = false,
    val positiveHighlightNote: String = ""
)

data class RtMonthlyAttendanceSnapshotKt(
    val id: String,
    val monthIso: String = "", // YYYY-MM
    val presentUnitCodes: List<String> = emptyList(),
    val updatedAt: String = ""
)

data class Troop377ParentInfoSheetPlanKt(
    val departureMeetTimeAndSpot: String = "",
    val returnEstimateTimeAndSpot: String = "",
    val venueAddressAnd911Note: String = "",
    val perScoutFeeDollars: Double = 0.0,
    val feeDueDate: String = "",
    val emergencyAdultContactNote: String = "",
    val gearHighlightNote: String = "",
    val ahmrAndPermissionReminderIncluded: Boolean = true
)

data class Season2Wave1OperationsStateKt(
    val visitScratchpad: LiveUnitVisitScratchpadKt = LiveUnitVisitScratchpadKt(),
    val meetingObservationsByUnit: Map<String, UnitMeetingNightObservationKt> = listOf(
        "pack-307", "pack-333", "pack-358", "troop-358", "pack-585", "troop-585"
    ).associateWith { uid -> UnitMeetingNightObservationKt(unitId = uid) },
    val rtMonthlyAttendanceHistory: List<RtMonthlyAttendanceSnapshotKt> = emptyList(),
    val troop377ParentInfoSheet: Troop377ParentInfoSheetPlanKt = Troop377ParentInfoSheetPlanKt()
)

data class UnitSeasonalCadenceForecastPlanKt(
    val unitId: String,
    val seasonalPriorityFocus: String = "",
    val targetNextVisitMonth: String = "", // YYYY-MM
    val plannedAdditionalContacts90d: Int = 0,
    val feb2028CommonCycleAligned: Boolean = false
)

data class FrontierDistrictMomentumTargetsKt(
    val springRecruitingPacksTargetCount: Int = 0,
    val summerCampTroopsTargetCount: Int = 0,
    val targetRtTurnoutUnitsCount: Int = 0,
    val seasonalDistrictFocusNote: String = ""
)

data class DistrictEventCapacityForecastPlanKt(
    val eventTitle: String = "",
    val priorYearYouthCount: Int = 0,
    val priorYearPatrolsOrDensCount: Int = 0,
    val expectedGrowthPct: Int = 0,
    val targetPatrolsPerStation: Int = 2
)

data class Troop377SeasonalRunwayPlanKt(
    val activeYouthRosterCount: Int = 0,
    val projectedOutingTurnoutPct: Int = 0,
    val plannedCampoutsNext6Months: Int = 0,
    val estimatedSubsidyPerScoutPerCampoutDollars: Double = 0.0,
    val targetSummerCampReserveDollars: Double = 0.0,
    val currentEventReserveDollars: Double = 0.0,
    val treasurerRunwayNote: String = ""
)

data class Season2Wave2OperationsStateKt(
    val unitSeasonalForecastByUnit: Map<String, UnitSeasonalCadenceForecastPlanKt> = listOf(
        "pack-307", "pack-333", "pack-358", "troop-358", "pack-585", "troop-585"
    ).associateWith { uid -> UnitSeasonalCadenceForecastPlanKt(unitId = uid) },
    val districtMomentumTargets: FrontierDistrictMomentumTargetsKt = FrontierDistrictMomentumTargetsKt(),
    val districtEventCapacityForecast: DistrictEventCapacityForecastPlanKt = DistrictEventCapacityForecastPlanKt(),
    val troop377SeasonalRunway: Troop377SeasonalRunwayPlanKt = Troop377SeasonalRunwayPlanKt()
)

data class CubPackProgramAndCrossoverPlanKt(
    val unitId: String,
    val activeDensOrPatrolsCount: Int = 0,
    val balooOrIolsTrainedAdultsCount: Int = 0,
    val pinewoodOrShakedownPlanned: Boolean = false,
    val blueAndGoldOrCrossoverPlanned: Boolean = false,
    val summertimeOutdoorTrackReady: Boolean = false,
    val programCoachingHighlightNote: String = ""
)

data class PackAolRetentionMatchPlanKt(
    val unitId: String,
    val graduatingAolCount: Int = 0,
    val committedToTroopCount: Int = 0,
    val undecidedFamiliesCount: Int = 0,
    val troopCampoutOrMeetingVisited: Boolean = false,
    val myScoutingTransferWalkthroughDone: Boolean = false,
    val targetTroopCodesNote: String = ""
)

data class RtCubBreakoutClinicPlanKt(
    val featuredRankOrAdventureFocus: String = "",
    val cubBreakoutFacilitatorAdult: String = "",
    val handsOnPropOrCraftReady: Boolean = false,
    val balooAndDayCampDatesAnnounced: Boolean = false,
    val aolTroopOpenHouseFlyerShared: Boolean = false,
    val takeHomeLeaderTipNote: String = ""
)

data class DistrictCubFamilyEventPlanKt(
    val cubEventTitle: String = "",
    val eventDate: String = "",
    val registeredCubPacksCount: Int = 0,
    val estimatedCubYouthCount: Int = 0,
    val balooOrRangeCertVerified: Boolean = false,
    val scaleTrackOrGearTested: Boolean = false,
    val familyWelcomeAndJoinTableReady: Boolean = false
)

data class Troop377AolOpenHousePlanKt(
    val openHouseDate: String = "",
    val invitedPackCodesNote: String = "",
    val expectedVisitingAolCount: Int = 0,
    val youthTroopGuidesAndSplAssigned: Boolean = false,
    val handsOnSkillStationReady: Boolean = false,
    val parentQaAndGearDisplayReady: Boolean = false,
    val hostLeadAdult: String = "Chad Geist"
)

data class Season2Wave3OperationsStateKt(
    val unitProgramCoachingByUnit: Map<String, CubPackProgramAndCrossoverPlanKt> = listOf(
        "pack-307", "pack-333", "pack-358", "troop-358", "pack-585", "troop-585"
    ).associateWith { uid -> CubPackProgramAndCrossoverPlanKt(unitId = uid) },
    val packAolRetentionByPack: Map<String, PackAolRetentionMatchPlanKt> = listOf(
        "pack-307", "pack-333", "pack-358", "pack-585"
    ).associateWith { uid -> PackAolRetentionMatchPlanKt(unitId = uid) },
    val rtCubBreakoutClinic: RtCubBreakoutClinicPlanKt = RtCubBreakoutClinicPlanKt(),
    val districtCubFamilyEvent: DistrictCubFamilyEventPlanKt = DistrictCubFamilyEventPlanKt(),
    val troop377AolOpenHouse: Troop377AolOpenHousePlanKt = Troop377AolOpenHousePlanKt()
)

data class UnitOutdoorCamporeeReadinessPlanKt(
    val unitId: String,
    val registeredForNextDistrictEvent: Boolean = false,
    val sledsOrPatrolsEnteredCount: Int = 0, // Aggregate count only — zero youth PII
    val coldOrWetWeatherShakedownDone: Boolean = false,
    val twoDeepOutdoorAdultsConfirmed: Boolean = false,
    val outdoorCoachingNote: String = ""
)

data class KlondikeSledInspectionPlanKt(
    val eventTitle: String = "",
    val sledsInspectedCount: Int = 0, // Aggregate count only — zero youth PII
    val sledsPassedFullGearCount: Int = 0,
    val tenEssentialsVerified: Boolean = false,
    val sledBrakeAndTowRopeSafe: Boolean = false,
    val patrolFirstAidAndBlanketVerified: Boolean = false,
    val drySocksAndSpareGlovesVerified: Boolean = false,
    val chiefInspectorAdult: String = "",
    val inspectionHighlightsNote: String = ""
)

data class ColdWeatherSafetyAndWarmingPlanKt(
    val hasWeatherReading: Boolean = false,
    val ambientTempF: Int = 32,
    val windMph: Int = 10,
    val warmingStationsActiveCount: Int = 0,
    val hotBrothHydrationReady: Boolean = false,
    val buddyCheckIntervalMinutes: Int = 0,
    val warmingStationLeadAdult: String = "",
    val coldWeatherAdvisoryNote: String = ""
)

data class OfflineRadioAndDeadZoneRelayPlanKt(
    val venuePresetId: String = "hmsr",
    val primaryCommandChannelNote: String = "",
    val medicalSafetyChannelNote: String = "",
    val parkingGateChannelNote: String = "",
    val knownCellDeadZonesNote: String = "",
    val scheduledRadioCheckTimesNote: String = "",
    val netControlAdult: String = ""
)

data class RtOutdoorPromoAndCamporeePlanKt(
    val featuredOutdoorEventTitle: String = "",
    val earlyBirdCutoffDate: String = "",
    val registeredFrontierPacksCount: Int = 0, // 0..18 Frontier Packs
    val registeredFrontierTroopsCount: Int = 0, // 0..26 Frontier Troops/0022
    val promoDisplayAndLeaderGuideAtRt: Boolean = false,
    val outdoorPromoLeadAdult: String = ""
)

data class Troop377CampsiteAndDutyPlanKt(
    val campsiteOrCabinName: String = "",
    val activePatrolsCount: Int = 0,
    val youthTentsCount: Int = 0,
    val adultSoloTentsCount: Int = 0,
    val waterAndWoodPatrolNote: String = "",
    val cookAndCleanKpPatrolNote: String = "",
    val bearBagAndSumpVerified: Boolean = false,
    val separateAdultYouthTentingVerified: Boolean = false,
    val twoYearAgeGapYouthTentingVerified: Boolean = false,
    val campsiteLeadAdult: String = "Chad Geist"
)

data class Season2Wave4OperationsStateKt(
    val unitOutdoorReadinessByUnit: Map<String, UnitOutdoorCamporeeReadinessPlanKt> = listOf(
        "pack-307", "pack-333", "pack-358", "troop-358", "pack-585", "troop-585"
    ).associateWith { uid -> UnitOutdoorCamporeeReadinessPlanKt(unitId = uid) },
    val klondikeSledInspection: KlondikeSledInspectionPlanKt = KlondikeSledInspectionPlanKt(),
    val coldWeatherSafety: ColdWeatherSafetyAndWarmingPlanKt = ColdWeatherSafetyAndWarmingPlanKt(),
    val offlineRadioRelay: OfflineRadioAndDeadZoneRelayPlanKt = OfflineRadioAndDeadZoneRelayPlanKt(),
    val rtOutdoorPromoTracker: RtOutdoorPromoAndCamporeePlanKt = RtOutdoorPromoAndCamporeePlanKt(),
    val troop377CampsiteDuty: Troop377CampsiteAndDutyPlanKt = Troop377CampsiteAndDutyPlanKt()
)

data class PinnedMissionPriorityItemKt(
    val id: String,
    val title: String,
    val roleScope: String = "units", // "units" | "roundtable" | "troop377"
    val dueDate: String = "",
    val completed: Boolean = false,
    val updatedAt: String = ""
)

data class Season2Wave5OperationsStateKt(
    val activeMissionMode: String = "auto", // "auto" | "unit-visit" | "oley-rt" | "district-field" | "troop-377"
    val commandCenterExpanded: Boolean = false,
    val pinnedPriorities: List<PinnedMissionPriorityItemKt> = emptyList(),
    val dismissedAutoPriorityIds: List<String> = emptyList(),
    val coachingFocusUnitId: String = "pack-307"
)

data class UnitCharterAndVisibilityPlanKt(
    val unitId: String,
    val institutionalHeadName: String = "",
    val corContactVerified: Boolean = false,
    val charterAgreementSignedDate: String = "",
    val executiveVisitCompleted: Boolean = false,
    val primaryKeyholderAdult: String = "",
    val backupKeyholderAdult: String = "",
    val postMeetingRoomResetStandard: Boolean = false,
    val annualFacilityWalkthroughDone: Boolean = false,
    val beAScoutPinCoordinatesVerified: Boolean = false,
    val leadResponseOwnerAdult: String = "",
    val googleMapsAndBulletinListed: Boolean = false,
    val localSocialVisibilityActive: Boolean = false
)

data class DistrictFlyerChannelItemKt(
    val id: String,
    val schoolOrCommunityName: String,
    val eflyerApproved: Boolean = false,
    val flyersDistributed: Boolean = false,
    val civicBoardPosted: Boolean = false,
    val leadVolunteer: String = "",
    val updatedAt: String = ""
)

data class Troop377ScoutSundayAndCharterPlanKt(
    val eventMode: String = "Scout Sunday / Sabbath",
    val eventDate: String = "",
    val youthColorGuardAndGreetersCount: Int = 0,
    val youthImpactReportReady: Boolean = false,
    val pastorOrIhRecognitionReady: Boolean = false,
    val coordinatorAdult: String = "Chad Geist",
    val programNotes: String = ""
)

data class Season2Wave6OperationsStateKt(
    val charterAndVisibilityByUnit: Map<String, UnitCharterAndVisibilityPlanKt> = listOf(
        "pack-307", "pack-333", "pack-358", "troop-358", "pack-585", "troop-585"
    ).associateWith { uid -> UnitCharterAndVisibilityPlanKt(unitId = uid) },
    val districtFlyerChannels: List<DistrictFlyerChannelItemKt> = listOf(
        DistrictFlyerChannelItemKt("fc-oley", "Oley Valley School District & Community Boards"),
        DistrictFlyerChannelItemKt("fc-daniel-boone", "Daniel Boone Area School District"),
        DistrictFlyerChannelItemKt("fc-twin-valley", "Twin Valley School District"),
        DistrictFlyerChannelItemKt("fc-boyertown", "Boyertown Area School District"),
        DistrictFlyerChannelItemKt("fc-exeter", "Exeter Township School District"),
        DistrictFlyerChannelItemKt("fc-brandywine", "Brandywine Heights Area School District"),
        DistrictFlyerChannelItemKt("fc-kutztown", "Kutztown Area School District & Libraries")
    ),
    val troop377ScoutSundayPlan: Troop377ScoutSundayAndCharterPlanKt = Troop377ScoutSundayAndCharterPlanKt()
)

data class UnitSummerAndDayCampPlanKt(
    val unitId: String,
    val campDestination: String = "",
    val campWeekDates: String = "",
    val estimatedYouthCount: Int = 0,
    val depositSubmitted: Boolean = false,
    val campLeaderAdult: String = "",
    val campershipsReviewed: Boolean = false
)

data class HmsrDailyLeaderCheckInItemKt(
    val dayKey: String,
    val checkedIn: Boolean = false,
    val highlightOrActionNote: String = ""
)

data class HmsrPartialWeekAdultShiftKt(
    val id: String,
    val adultName: String,
    val isRegistered21PlusYpt: Boolean = true,
    val isFemale21Plus: Boolean = false,
    val coveredDays: List<String> = emptyList(),
    val updatedAt: String = ""
)

data class HmsrMedicalAndHeatSafetyAuditKt(
    val femaleYouthOvernightAttending: Boolean = false,
    val sundayMedicalRecheckCount: Int = 0,
    val doubleLockedMedBoxVerified: Boolean = false,
    val dailyHydrationAndHeatIndexChecked: Boolean = false,
    val buddyBoardAndSiteFirstAidVerified: Boolean = false,
    val trailblazerFirstYearCount: Int = 0,
    val trailblazerMentorAdult: String = "",
    val olderHighAdventureCount: Int = 0,
    val highAdventureMentorAdult: String = "",
    val afternoonPatrolProjectNote: String = ""
)

data class Season2Wave7OperationsStateKt(
    val unitSummerCampByUnit: Map<String, UnitSummerAndDayCampPlanKt> = listOf(
        "pack-307", "pack-333", "pack-358", "troop-358", "pack-585", "troop-585"
    ).associateWith { uid -> UnitSummerAndDayCampPlanKt(unitId = uid) },
    val hmsrDailyCheckIns: Map<String, HmsrDailyLeaderCheckInItemKt> = listOf(
        "sun", "mon", "tue", "wed", "thu", "fri", "sat"
    ).associateWith { dk -> HmsrDailyLeaderCheckInItemKt(dayKey = dk) },
    val hmsrAdultRotationShifts: List<HmsrPartialWeekAdultShiftKt> = emptyList(),
    val hmsrMedicalAndHeatAudit: HmsrMedicalAndHeatSafetyAuditKt = HmsrMedicalAndHeatSafetyAuditKt()
)

data class CommissionerDegreeProgressPlanKt(
    val serviceStartDate: String = "",
    val mastersTrackCompleted: Boolean = false,
    val doctorateProjectOrThesisTopic: String = "",
    val doctorateAdvisorAdult: String = "Andy Rimby",
    val knotsAwardedCount: Int = 0
)

data class DistrictAwardOfMeritWorksheetKt(
    val nomineeAdultName: String = "",
    val nomineeRoleAndUnitCode: String = "",
    val scoutingTenureYears: Int = 0,
    val noteworthyDistrictServiceNote: String = "",
    val communityServiceNote: String = "",
    val secondingEndorsementsReady: Boolean = false
)

data class Troop377AdultTrainingRecordKt(
    val id: String,
    val adultName: String,
    val roleLabel: String = "Troop 377F Adult Leader",
    val safeguardingCurrent: Boolean = false,
    val positionSpecificTrained: Boolean = false,
    val iolsOutdoorTrained: Boolean = false,
    val woodBadgeOrKnotEligible: Boolean = false,
    val updatedAt: String = ""
)

data class Season2Wave8OperationsStateKt(
    val peerUcAssignedUnitCodes: List<String> = emptyList(),
    val peerHandoffSelectedUnitId: String = "pack-307",
    val peerCoVisitCommissionerName: String = "",
    val commissionerDegreePlan: CommissionerDegreeProgressPlanKt = CommissionerDegreeProgressPlanKt(),
    val districtMeritNomination: DistrictAwardOfMeritWorksheetKt = DistrictAwardOfMeritWorksheetKt(),
    val troop377AdultRecognitionRoster: List<Troop377AdultTrainingRecordKt> = listOf(
        Troop377AdultTrainingRecordKt("t377-ldr-chad", "Chad Geist", "ASM & Special Events Chair"),
        Troop377AdultTrainingRecordKt("t377-ldr-jenna", "Jenna Savitsky", "Troop 377F Adult Leader"),
        Troop377AdultTrainingRecordKt("t377-ldr-caryn", "Caryn", "Troop 377F Adult Leader"),
        Troop377AdultTrainingRecordKt("t377-ldr-lauren", "Lauren Brensinger", "Troop 377F Adult Leader"),
        Troop377AdultTrainingRecordKt("t377-ldr-ryan", "Ryan Parsons", "Troop 377F Adult Leader")
    )
)

data class RecentFieldEditLogEntryKt(
    val id: String,
    val timestampIso: String,
    val summaryLabel: String
)

data class Season2Wave9OperationsStateKt(
    val qrRelayPacketMode: String = "rt-rollcall", // "rt-rollcall" | "klondike-scores" | "six-unit-matrix"
    val lastSelfHealIso: String = "",
    val lastFirewallAuditIso: String = "",
    val recentEditHistory: List<RecentFieldEditLogEntryKt> = emptyList(),
    val selectedRoleExportScope: String = "units" // "units" | "roundtable" | "troop377"
)

data class ArchivedScoutingSeasonRecordKt(
    val id: String,
    val seasonLabel: String,
    val archivedDateIso: String = "",
    val unitContactsByUnit: Map<String, Int> = emptyMap(),
    val totalPortfolioContacts: Int = 0,
    val unitsAtFivePlusCount: Int = 0,
    val unitEndMetricsByUnit: Map<String, String> = emptyMap(),
    val rtMonthsLoggedCount: Int = 0,
    val rtPeakUnitsPresentCount: Int = 0,
    val rtAverageUnitsPresentCount: Int = 0,
    val troop377OutingsCount: Int = 0,
    val troop377HmsrYouthCount: Int = 0,
    val troop377ServiceHoursTotal: Double = 0.0,
    val seasonHighlightsNote: String = "",
    val updatedAt: String = ""
)

data class Season2Wave10OperationsStateKt(
    val seasonalLensMode: String = "auto", // "auto" | "fall-recruiting" | "winter-klondike-renewal" | "spring-crossover" | "summer-hmsr"
    val activeSeasonLabel: String = "2026-2027 Scouting Year",
    val archivedSeasons: List<ArchivedScoutingSeasonRecordKt> = emptyList(),
    val selectedComparisonArchiveId: String = "",
    val resetAnnualCheckboxesOnRollForward: Boolean = true
)

data class TroopPatrolMethodCoachingPlanKt(
    val unitId: String,
    val plcYouthLedScore: Int = 0, // 0 = unset, 1..5 youth-led balance
    val monthlyPlcHeldWithWrittenAgenda: Boolean = false,
    val annualYouthPlanningConferenceLedBySpl: Boolean = false,
    val nextYouthElectionDate: String = "",
    val ilstDeliveredWithin45Days: Boolean = false,
    val trainedYouthLeadersCount: Int = 0, // Aggregate count only — zero youth PII
    val activePatrolsCount: Int = 0,
    val patrolsWithFlagsAndYellsCount: Int = 0,
    val patrolMenuAndCampcraftAutonomyVerified: Boolean = false,
    val coachingObservationNote: String = ""
)

data class Troop377AsmCoachingAssignmentKt(
    val id: String,
    val adultName: String,
    val mentoredYouthPorOrPatrolArea: String = "", // POR/Patrol role title only — zero youth PII
    val nextScoutmasterMinuteDate: String = "",
    val minuteThemeNote: String = "",
    val updatedAt: String = ""
)

data class RtScoutsBsaPlcClinicPlanKt(
    val clinicFocusTopic: String = "",
    val facilitatorAdult: String = "",
    val plcAgendaTemplateHandoutReady: Boolean = false,
    val ilstQuickStartGuideReady: Boolean = false,
    val olderScoutHighAdventureRetentionHookReady: Boolean = false,
    val clinicTakeawayNote: String = ""
)

data class Season2Wave11OperationsStateKt(
    val troopPatrolCoachingByTroop: Map<String, TroopPatrolMethodCoachingPlanKt> = listOf(
        "troop-358", "troop-585", "troop-377"
    ).associateWith { uid -> TroopPatrolMethodCoachingPlanKt(unitId = uid) },
    val troop377AsmCoachingMatrix: List<Troop377AsmCoachingAssignmentKt> = listOf(
        Troop377AsmCoachingAssignmentKt("asm-coach-t377-ldr-chad", "Chad Geist"),
        Troop377AsmCoachingAssignmentKt("asm-coach-t377-ldr-jenna", "Jenna Savitsky"),
        Troop377AsmCoachingAssignmentKt("asm-coach-t377-ldr-caryn", "Caryn"),
        Troop377AsmCoachingAssignmentKt("asm-coach-t377-ldr-lauren", "Lauren Brensinger"),
        Troop377AsmCoachingAssignmentKt("asm-coach-t377-ldr-ryan", "Ryan Parsons")
    ),
    val rtScoutsBsaPlcClinic: RtScoutsBsaPlcClinicPlanKt = RtScoutsBsaPlcClinicPlanKt()
)

data class PackDenOnboardingAndActivationPlanKt(
    val unitId: String,
    val newDenLeadersOnboardingCount: Int = 0,
    val safeguardingAndDenLeaderTraining30dDone: Boolean = false,
    val denLeaderResourcesAndFirstTwoMeetingsReady: Boolean = false,
    val lionFamiliesCount: Int = 0, // Aggregate count only — zero youth PII
    val tigerFamiliesCount: Int = 0, // Aggregate count only — zero youth PII
    val sharedAdventureHostRotationPublished: Boolean = false,
    val pinewoodWeighInMicroLead: String = "",
    val snackCoordinatorMicroLead: String = "",
    val blueAndGoldDecorMicroLead: String = "",
    val campfireSongMicroLead: String = "",
    val denChiefsRequestedCount: Int = 0,
    val denChiefsTrainedAndPairedCount: Int = 0, // Aggregate count only — zero youth PII
    val partnerTroopCode: String = ""
)

data class RtNewCubLeaderHuddlePlanKt(
    val huddleHostAdult: String = "",
    val firstTimeCubLeadersWelcomedCount: Int = 0,
    val bobcatAndAdventureLoopDemoReady: Boolean = false,
    val twoDeepAndLionTigerPartnerBriefed: Boolean = false,
    val buddyCommissionerPaired: Boolean = false,
    val welcomeScriptCustomNote: String = ""
)

data class Season2Wave12OperationsStateKt(
    val packDenActivationByPack: Map<String, PackDenOnboardingAndActivationPlanKt> = listOf(
        "pack-307", "pack-333", "pack-358", "pack-585"
    ).associateWith { uid -> PackDenOnboardingAndActivationPlanKt(unitId = uid) },
    val rtNewCubLeaderHuddle: RtNewCubLeaderHuddlePlanKt = RtNewCubLeaderHuddlePlanKt()
)

data class Season2Wave13OperationsStateKt(
    val selectedLessonMonthKey: String = "jan",
    val selectedLessonTrack: String = "Cub", // "Cub" | "Scouts BSA" | "Committee/COR" | "Outdoor"
    val completedLessonKeys: List<String> = emptyList(),
    val customLessonAdaptationNote: String = "",
    val activeTablePromptTopic: String = "",
    val pulseQuestionText: String = "",
    val pulseResponsesLoggedCount: Int = 0,
    val pulseTopActionForAndy: String = "",
    val bullet1ActionAndDate: String = "",
    val bullet2ActionAndDate: String = "",
    val bullet3ActionAndDate: String = "",
    val targetOpeningMinutes: Int = 8,
    val firstTimeGreeterAdult: String = "",
    val firstTimeAttendeesCount: Int = 0,
    val firstTimeUnitCodes: List<String> = emptyList(),
    val nameTagsAndCoffeeReady: Boolean = false
)

data class Troop377FundraiserLedgerRowKt(
    val id: String,
    val campaignType: String = "Krispy Kreme",
    val campaignLabel: String,
    val eventDate: String = "",
    val grossReceiptsDollars: Double = 0.0,
    val directCostsDollars: Double = 0.0,
    val youthParticipatingCount: Int = 0, // Aggregate count only — zero youth PII
    val volunteerHoursTotal: Double = 0.0,
    val updatedAt: String = ""
)

data class Troop377SponsorStewardshipEntryKt(
    val id: String,
    val businessOrHostName: String,
    val contactPersonLabel: String = "",
    val hostedEventLabel: String = "",
    val thankYouLetterSent: Boolean = false,
    val certificatePresented: Boolean = false,
    val targetRebookDate: String = "",
    val stewardshipLeadAdult: String = "Chad Geist",
    val updatedAt: String = ""
)

data class Troop377PickupDayLogisticsPlanKt(
    val shiftAssignmentsByAdult: Map<String, String> = mapOf(
        "Chad Geist" to "",
        "Jenna Savitsky" to "",
        "Caryn" to "",
        "Lauren Brensinger" to "",
        "Ryan Parsons" to ""
    ),
    val foldingTablesAndSignsPacked: Boolean = false,
    val cashBoxReceiptBookAndPensPacked: Boolean = false,
    val masterOrderSheetsAndHighlightersPacked: Boolean = false,
    val handSanitizerGlovesAndBagsPacked: Boolean = false
)

data class Troop377DayOfCashReconciliationPlanKt(
    val startingCashBankDollars: Double = 0.0,
    val extraDozensOrBagsOnHandCount: Int = 0,
    val extraUnitsSoldDayOfCount: Int = 0,
    val unclaimedPreordersCount: Int = 0,
    val dayOfCashCountedDollars: Double = 0.0,
    val dayOfDigitalQrTotalDollars: Double = 0.0,
    val twoAdultDualCountInitialsNote: String = ""
)

data class Troop377UnitMoneyEarningAppChecklistKt(
    val submittedToCouncil14DaysPrior: Boolean = false,
    val charteredOrgAndCommitteeApproved: Boolean = false,
    val productValueForPriceVerified: Boolean = false,
    val noGamblingRafflesOrSolicitationVerified: Boolean = false,
    val twoDeepAndYouthSafetyPlanAttached: Boolean = false,
    val submissionTargetDate: String = ""
)

data class Season2Wave14OperationsStateKt(
    val campaignRows: List<Troop377FundraiserLedgerRowKt> = emptyList(),
    val sponsorStewardshipRows: List<Troop377SponsorStewardshipEntryKt> = emptyList(),
    val pickupDayLogistics: Troop377PickupDayLogisticsPlanKt = Troop377PickupDayLogisticsPlanKt(),
    val dayOfCashReconciliation: Troop377DayOfCashReconciliationPlanKt = Troop377DayOfCashReconciliationPlanKt(),
    val moneyEarningAppChecklist: Troop377UnitMoneyEarningAppChecklistKt = Troop377UnitMoneyEarningAppChecklistKt()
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
    val fieldOpsV430: FieldOpsV430StateKt = FieldOpsV430StateKt(),
    val wave1Onboarding: Wave1OnboardingStateKt = Wave1OnboardingStateKt(),
    val wave3Operations: Wave3OperationsStateKt = Wave3OperationsStateKt(),
    val wave4Operations: Wave4OperationsStateKt = Wave4OperationsStateKt(),
    val wave5Operations: Wave5OperationsStateKt = Wave5OperationsStateKt(),
    val wave6Operations: Wave6OperationsStateKt = Wave6OperationsStateKt(),
    val wave7Operations: Wave7OperationsStateKt = Wave7OperationsStateKt(),
    val wave8Operations: Wave8OperationsStateKt = Wave8OperationsStateKt(),
    val wave9Operations: Wave9OperationsStateKt = Wave9OperationsStateKt(),
    val wave10Operations: Wave10OperationsStateKt = Wave10OperationsStateKt(),
    val season2Wave1Operations: Season2Wave1OperationsStateKt = Season2Wave1OperationsStateKt(),
    val season2Wave2Operations: Season2Wave2OperationsStateKt = Season2Wave2OperationsStateKt(),
    val season2Wave3Operations: Season2Wave3OperationsStateKt = Season2Wave3OperationsStateKt(),
    val season2Wave4Operations: Season2Wave4OperationsStateKt = Season2Wave4OperationsStateKt(),
    val season2Wave5Operations: Season2Wave5OperationsStateKt = Season2Wave5OperationsStateKt(),
    val season2Wave6Operations: Season2Wave6OperationsStateKt = Season2Wave6OperationsStateKt(),
    val season2Wave7Operations: Season2Wave7OperationsStateKt = Season2Wave7OperationsStateKt(),
    val season2Wave8Operations: Season2Wave8OperationsStateKt = Season2Wave8OperationsStateKt(),
    val season2Wave9Operations: Season2Wave9OperationsStateKt = Season2Wave9OperationsStateKt(),
    val season2Wave10Operations: Season2Wave10OperationsStateKt = Season2Wave10OperationsStateKt(),
    val season2Wave11Operations: Season2Wave11OperationsStateKt = Season2Wave11OperationsStateKt(),
    val season2Wave12Operations: Season2Wave12OperationsStateKt = Season2Wave12OperationsStateKt(),
    val season2Wave13Operations: Season2Wave13OperationsStateKt = Season2Wave13OperationsStateKt(),
    val season2Wave14Operations: Season2Wave14OperationsStateKt = Season2Wave14OperationsStateKt(),
    val customCoverPhotos: Map<String, String> = emptyMap()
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
