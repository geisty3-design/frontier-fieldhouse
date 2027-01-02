export type TabId = 'units' | 'roundtable' | 'troop377' | 'policy2027';

export type FocusLensId = 'all' | 'commissioner' | 'roundtable' | 'campout';

export type FieldhouseThemeMode = 'pine' | 'campfire' | 'daylight';

export type UnitType = 'Pack' | 'Troop';

export interface UnitLeader {
  id: string;
  role: string;
  name: string;
  contactNote: string;
  phone?: string;
  email?: string;
  yptExpiresOn?: string; // YYYY-MM-DD (Adult only)
  yptCurrent?: boolean;
  positionTrained?: boolean;
  hazardousWeatherTrained?: boolean;
}

export interface HealthPulse {
  membership: number; // legacy compatibility
  leadership: number;
  program: number;
  advancement: number;
  renewalReadiness: number;
}

/**
 * Official 6-column my.scouting Commissioner Tools Unit Metrics
 * All 6 fields start blank ("") so only real user-entered numbers appear.
 */
export interface OfficialUnitMetrics {
  training: string;
  size: string;
  growth: string;
  advancementsLeadership: string;
  outdoorSuperActivity: string;
  retention: string;
}

export interface OfficialUnitMetricsSnapshot {
  id: string;
  recordedDate: string; // YYYY-MM-DD
  metrics: OfficialUnitMetrics;
  note?: string;
}

export interface UnitHealthSnapshot {
  date: string; // YYYY-MM or YYYY-MM-DD
  average: number;
  health: HealthPulse;
}

export type ContactFormat =
  | 'In-Person Visit'
  | 'Phone/Text'
  | 'Email Outreach'
  | 'Committee Meeting'
  | 'District Event';

export interface UnitContactEntry {
  id: string;
  unitId: string;
  unitName: string;
  contactDate: string; // YYYY-MM-DD
  contactFormat: ContactFormat;
  leadersSpokenWith: string;
  strengthsObserved: string;
  collaborativeGoals: string;
  followUpAction: string;
  followUpDueDate: string;
  followUpCompleted?: boolean;
  syncedToMyScouting: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface FrontierUnit {
  id: string;
  name: string; // e.g. "Pack 307"
  unitType: UnitType;
  number: string; // "307"
  pairedGroup?: '358' | '585';
  charteredOrg: string;
  meetingNight: string;
  meetingLocation: string;
  meetingAddress?: string;
  corName?: string;
  lastCorCheckIn?: string;
  charterExpiresOn?: string; // YYYY-MM-DD unit renewal target date
  youthMemberCount?: number; // Aggregate count only — strictly zero youth PII
  facilityStatus?: 'Strong' | 'Needs Check-In';
  calendarShared?: boolean;
  budgetPlanReady?: boolean;
  annualTargetContacts: number; // default 5
  health: HealthPulse;
  unitMetrics?: OfficialUnitMetrics;
  unitMetricsHistory?: OfficialUnitMetricsSnapshot[];
  healthHistory?: UnitHealthSnapshot[];
  confidentialCoachingNote: string;
  leaders: UnitLeader[];
  updatedAt?: string;
}

export interface DroppedYouthOutreachState {
  activePaidRenewalNeedsSync: number;
  confirmedSteppingBackOrMoved: number;
  bouncedEmailsForPhoneText: number;
  awaitingReply: number;
  lastUpdated: string;
  initialsAndUnitNotes: string; // Strictly aggregate & initials only — no youth PII
}

export interface AolPackBridgeCard {
  unitId: string;
  packName: string;
  aolDenCount: number; // Aggregate count only — zero youth PII
  troopVisitCompleted: boolean;
  crossoverDateLabel: string;
  bridgedCount: number;
  targetTroopsNote: string;
}

export interface FrontierTroopDirectoryEntry {
  id: string;
  troopName: string;
  meetingNight: string;
  location: string;
  unitModel: string; // e.g. "Boy Troop", "Linked Boy & Girl Troops"
  outdoorHighlight: string;
}

export interface AolCrossoverPipelineState {
  packs: AolPackBridgeCard[];
  troopDirectory: FrontierTroopDirectoryEntry[];
}

export interface ChecklistItem {
  id: string;
  label: string;
  detail?: string;
  completed: boolean;
  dueDate?: string;
  assignee?: string;
}

export interface DistrictMilestone {
  id: string;
  title: string;
  date: string; // YYYY-MM-DD
  category: 'Commissioner' | 'Roundtable' | 'Troop 377' | '2027 Policy' | 'Council';
  isFrontier: boolean; // false = council-wide non-Frontier item hidden when Frontier Only is active
  location?: string;
}

export interface RoundtableCadenceState {
  nextMeetingDate: string;
  location: string;
  commissionerStaffAgenda: ChecklistItem[];
  commissionerPrivateNotes: string;
  roundtableOpeningAgenda: ChecklistItem[];
  workshopMonthTheme: string;
  workshopAudience: string;
  workshopBreakoutTopic: string;
  workshopTakeaways: string;
  workshopChecklist: ChecklistItem[];
}

export type ActivityStage = 'Planning' | 'Ready / Active' | 'Retrospective';

export interface DistrictActivityCard {
  id: string;
  title: string;
  dateLabel: string;
  stage: ActivityStage;
  isFrontier: boolean;
  volunteerLeads: string;
  gearBins: string;
  facilityNotes: string;
  patrolCount: number;
  retrospectiveNotes: string;
  checklist: ChecklistItem[];
}

export type TroopCollaborator =
  | 'Jenna Savitsky'
  | 'Caryn'
  | 'Lauren Brensinger'
  | 'Ryan Parsons'
  | 'Chad Geist';

export interface TroopEventCampaign {
  id: string;
  title: string;
  status: 'Active' | 'Archived';
  keyDateLabel: string;
  cutoffNote: string;
  sortingAndDeliveryPlan: string;
  summaryNotes: string;
  collaborators: TroopCollaborator[];
  targetUnitsOrGoal: string;
  currentProgressLabel: string;
  checklist: ChecklistItem[];
}

export interface AdultCoverageSlot {
  id: string;
  leaderName: string;
  coverageWindow: string;
  is21PlusRegistered: boolean;
  yptCurrent: boolean;
  isFemaleLeader: boolean;
}

export interface HmsrSummerCampState {
  campDatesLabel: string;
  campsiteName: string;
  meritBadgePrepNotes: string;
  depositMilestones: ChecklistItem[];
  adultCoverageRoster: AdultCoverageSlot[];
  youthAttendingCount: number;
  youthPartsABCount: number;
  youthPartCPhysicalCount: number;
  adultsAttendingCount: number;
  adultsPartsABCCount: number;
}

export type VehicleLeg = 'both' | 'outbound' | 'return';

export interface OutingVehicle {
  id: string;
  label: string;
  seatbelts: number;
  parentOnlyOwnChild: boolean;
  leg?: VehicleLeg;
}

export interface OutingCalculatorState {
  outingName: string;
  isOvernight: boolean;
  youthCount: number;
  femaleYouthAttending: boolean;
  registered21PlusLeaders: number;
  registeredFemale21PlusLeaders: number;
  additionalAdultDrivers: number;
  vehicles: OutingVehicle[];
  maleYouthUnder14?: number;
  maleYouth14Plus?: number;
  femaleYouthUnder14?: number;
  femaleYouth14Plus?: number;
  // v3.1.0 Outing Cost, Gas & Patrol Grubmaster Splitter
  campsiteFeeTotal?: number;
  grubmasterPerPersonBudget?: number;
  gasAndPropaneTotal?: number;
  programSuppliesTotal?: number;
  patrolCountForGrub?: number;
}

export type PolicyCategory =
  | 'Early 2027 GTSS'
  | 'Jan 1, 2027 Advancement'
  | 'Membership & Renewal'
  | 'SAFEguarding & Tenting';

export interface PolicyReferenceCard {
  id: string;
  category: PolicyCategory;
  effectiveBadge: string;
  title: string;
  summary: string;
  bullets: string[];
  citation: string;
  pinned: boolean;
}

export interface CommissionerRecognitionState {
  yptExpirationDate: string; // YYYY-MM-DD
  basicTrainingCompletedDate: string; // YYYY-MM-DD
  continuingEdDate: string; // YYYY-MM-DD (Annual CED / CCS)
  roundtablesAttendedThisYear: number; // Target 9+
  unitServicePlanCheckins: Record<string, number>;
  useScoutingYear?: boolean; // true = National Scouting Year (Jun 1 – May 31)
}

export interface FundraiserBoxCalculatorState {
  originalGlazedDozens: number;
  specialtyAssortedDozens: number;
  givingBeanBags: number;
  familyPickupSlotsTotal: number;
  familyPickupSlotsCompleted: number;
  sortingTableNotes: string;
}

export interface ScouterProfileOverride {
  name: string;
  bsaId: string;
  district: string;
  council: string;
}

export type PatrolDispatchStatus = 'En Route' | 'On Clock' | 'Scored';

export interface StationPatrolDispatchItem {
  id: string;
  unitAndPatrolName: string; // Strictly Unit # & Patrol Name only — zero youth PII
  status: PatrolDispatchStatus;
}

export interface SledInspectionItem {
  id: string;
  label: string;
  points: number;
  checked: boolean;
}

export interface StationJudgeEntry {
  id: string;
  unitAndPatrolName: string; // Strictly Unit # & Patrol Name only — zero youth PII
  patrolMethodScore: number; // 0-25
  technicalSkillScore: number; // 0-25
  scoutSpiritScore: number; // 0-25
  safetyGearScore: number; // 0-25
  judgeNote: string;
}

export interface StationJudgeState {
  activeStationName: string;
  timerMinutesDefault: number;
  entries: StationJudgeEntry[];
  multiStationScores?: Record<string, StationJudgeEntry[]>;
  expectedPatrols?: StationPatrolDispatchItem[];
  sledInspectionItems?: SledInspectionItem[];
}

export interface FieldSafetyState {
  lastThunderEpochMs: number | null;
  safeSupervision: boolean;
  safeAssessment: boolean;
  safeFitnessSkill: boolean;
  safeEquipmentEnv: boolean;
  hazardousWeatherCurrent: boolean;
  nearestMedicalFacility: string;
  councilEmergencyContact: string;
  annualCampoutNights: number;
  annualServiceHours: number;
  lastGoodTurnProject: string;
}

export type QuartermasterItemStatus =
  | 'Packed Ready'
  | 'Checked Out'
  | 'Returned Dry'
  | 'Needs Repair / Wet';

export interface QuartermasterGearItem {
  id: string;
  label: string;
  category: string;
  status: QuartermasterItemStatus;
  assignedPatrol?: string; // Patrol name only — zero youth PII
}

export interface QuartermasterDutyState {
  patrolNames: string[]; // Patrol names only — zero youth PII
  rotationOffset: number;
  gearItems: QuartermasterGearItem[];
}

export interface FieldWaypoint {
  id: string;
  label: string;
  lat: number;
  lon: number;
  elevationFt?: number;
  accuracyMeters?: number;
  note?: string;
}

export interface CampfireProgramSlot {
  id: string;
  kind: 'Opening' | 'Song' | 'Skit' | 'Run-On' | 'Minute' | 'Closing';
  title: string;
  leadPatrolOrRole: string; // Patrol name or adult role only — zero youth PII
  minutes: number;
  scoutLawVetted: boolean;
}

export type ShakedownSeasonId = 'klondike' | 'three-season' | 'hmsr-summer' | 'cub-overnight';

export interface TrailFieldOpsState {
  activeWaypointId: string;
  waypoints: FieldWaypoint[];
  campfireTitle: string;
  selectedMinuteId: string;
  campfireSlots: CampfireProgramSlot[];
  activeShakedownSeason: ShakedownSeasonId;
  checkedShakedownIds: Record<string, boolean>;
  checkedLntIds: Record<string, boolean>;
  lastLntClearanceStamp?: string;
}

export interface DistrictDeActionItem {
  id: string;
  unitLabel: string;
  question: string;
  resolved: boolean;
  createdAt: string;
}

export interface EventRadioChannelSlot {
  id: string;
  channelLabel: string;
  assignment: string;
  leadAdult: string;
  checkedIn: boolean;
}

export interface FundraiserCashBoxState {
  startingFloatDollars: number;
  donutPricePerDozen: number;
  coffeePricePerBag: number;
  extraDozensLoaded: number;
  extraDozensSold: number;
  extraBagsLoaded: number;
  extraBagsSold: number;
  cashCollectedDollars: number;
  digitalVenmoChecksDollars: number;
  supplyReceiptsDollars: number;
  treasurerNote: string;
}

export interface CampMealSlot {
  id: string;
  mealLabel: string;
  menuPlan: string;
  leadPatrol: string; // Patrol name only — zero youth PII
}

export type CommissaryAisle =
  | 'Produce'
  | 'Cooler & Protein'
  | 'Dry Goods'
  | 'Camp Fuel & Paper';

export interface CommissaryGroceryItem {
  id: string;
  aisle: CommissaryAisle;
  itemLabel: string;
  quantityNote: string;
  checked: boolean;
}

export interface PatrolCommissaryState {
  meals: CampMealSlot[];
  patrolDietaryFlags: Record<string, string[]>; // Keyed by Patrol name only — zero youth PII
  threeTubSanitizeReady: boolean;
  coldChainUnder40Ready: boolean;
  groceryItems: CommissaryGroceryItem[];
}

export interface HmsrBellSlot {
  id: string;
  time24: string; // "07:00"
  label: string;
  locationNote: string;
}

export type CeremonyTypeId = 'Court of Honor' | 'Blue & Gold / Crossover';

export interface CeremonySlot {
  id: string;
  title: string;
  presenterRole: string; // Role or Patrol only — zero youth PII
  minutes: number;
}

export interface CeremonyProgramState {
  ceremonyTitle: string;
  ceremonyType: CeremonyTypeId;
  slots: CeremonySlot[];
  checkedGearIds: Record<string, boolean>;
}

export interface FieldCommandV360State {
  rtAttendingUnitIds: string[];
  deActionQueue: DistrictDeActionItem[];
  radioChannels: EventRadioChannelSlot[];
  shortTermCampChecks: Record<string, boolean>;
  cashBox: FundraiserCashBoxState;
  commissary: PatrolCommissaryState;
  hmsrBells: HmsrBellSlot[];
  ceremony: CeremonyProgramState;
}

export type ViewDensityMode = 'full' | 'compact';

export interface UnitCutoverChecks {
  graceRosterCleared: boolean;
  key3YptVerified: boolean;
  gtss2027Shared: boolean;
  gtaGrandfatheringBriefed: boolean;
}

export type FundraiserShiftStatus = 'Open' | 'Assigned' | 'Checked In';

export interface FundraiserShiftSlot {
  id: string;
  windowLabel: string;
  stationTitle: string;
  leadCollaborator: string;
  status: FundraiserShiftStatus;
  notes?: string;
}

export interface WinterDriverManifestRow {
  id: string;
  driverName: string; // Adult driver only — zero youth PII
  vehicleLabel: string;
  leg: VehicleLeg;
  youthSeatsAssigned: number; // Aggregate seat count only — zero youth PII
  adultCountInVehicle: number;
  yptAndInsuranceVerified: boolean;
}

export interface FieldOpsV370State {
  viewDensity: ViewDensityMode;
  pinnedCardIds: string[];
  collapsedCardIds: string[];
  cutoverChecksByUnit: Record<string, UnitCutoverChecks>;
  plannedVisitMonths2027: Record<string, number[]>; // unitId -> 1..12 month numbers
  klondikeTempF: number;
  klondikeWindMph: number;
  klondikeWarmupMinutes: number;
  fundraiserShifts: FundraiserShiftSlot[];
  okpikCheckedIds: Record<string, boolean>;
  driverManifest: WinterDriverManifestRow[];
}

export type CapturedBeanTarget = 'inbox' | 'roundtable' | 'unit-followup' | 'troop377';

export interface CapturedBeanItem {
  id: string;
  title: string;
  body: string;
  sourceLabel: string; // e.g. "Google Dreambeans Share", "Clipboard Catch", "Quick Note"
  routedTo: CapturedBeanTarget;
  createdAt: string;
}

export interface DreambeansBridgeState {
  digestRecipientEmail: string;
  lastBrewReadDate: string; // YYYY-MM-DD when user finishes the finite 3-bean deck
  brewShuffleSeed: number;
  deckExpanded: boolean;
  capturedBeans: CapturedBeanItem[];
}

export type HmsrStationStatus = 'Open' | 'Active Patrol' | 'Warming Tent' | 'Hold';

export interface HmsrTacticalStationPin {
  id: string;
  code: string; // e.g. "ST-1"
  title: string;
  lat: number;
  lon: number;
  status: HmsrStationStatus;
  hasWarmingTent: boolean;
  patrolQueueCount: number; // Aggregate count only — zero youth PII
  leadNote?: string;
}

export interface FlagshipV390State {
  selectedMapPinId: string;
  hmsrStationPins: HmsrTacticalStationPin[];
  lastVoiceTranscript: string;
  lastEcosystemSyncStamp?: string;
}

export type MissionModeId =
  | 'standard'
  | 'unit-visit-night'
  | 'oley-rt-night'
  | 'hmsr-klondike-command'
  | 'feb8-fundraiser-dock';

export type UspGoalStatus = 'Active' | 'Milestone Met' | 'Celebrated';

export type UspGoalCategory =
  | 'Membership & Renewal'
  | 'Key-3 & Leadership'
  | 'Outdoor & Program'
  | 'Advancement & Bridging';

export interface UnitServicePlanMilestone {
  id: string;
  label: string;
  done: boolean;
}

export interface UnitServicePlanGoal {
  id: string;
  unitId: string;
  title: string;
  category: UspGoalCategory;
  targetDate: string; // YYYY-MM-DD
  status: UspGoalStatus;
  unitOwnerRole: string; // Adult Key-3 role only — zero youth PII
  collaborativeSupportNote: string; // Shared unit-facing support step (never confidential notes)
  milestones: UnitServicePlanMilestone[];
  updatedAt: string;
}

export interface FieldCheckpointEntry {
  id: string;
  label: string;
  createdAt: string;
  contactsCount: number;
  unitsUnder25Count: number;
  uspGoalsCount: number;
  patrolsScoredCount: number;
  outingReadinessPct: number;
  snapshotJson: string;
}

export interface PatrolTrailCheckIn {
  patrolName: string; // Unit + Patrol name only — zero youth PII
  clearedStationCodes: string[];
  lastSeenHHMM: string;
}

export interface PlatformV400State {
  missionMode: MissionModeId;
  vaultPinHash: string;
  vaultPasskeyCredentialId?: string;
  vaultAutoLockConfidential: boolean;
  checkpoints: FieldCheckpointEntry[];
  unitServicePlanGoals: UnitServicePlanGoal[];
  patrolTrailAccountability: PatrolTrailCheckIn[];
  klondikeRotationStartedEpochMs: number | null;
}

export type FrontierUnitProgram = 'Pack' | 'Troop';
export type FrontierUnitModelTag = 'Family (F)' | 'Boys (B)' | 'Girls (G)' | 'Crew / 0022';

export interface FrontierMasterUnitMetaOverride {
  corridorNote?: string;
  meetingNightNote?: string;
  assignedUc?: string;
}

export type AwardNominationTrack =
  | 'Frontiersman Award'
  | 'District Award of Merit'
  | 'Silver Beaver'
  | 'Thank-You Note';

export interface VolunteerRecognitionSpotEntry {
  id: string;
  date: string; // YYYY-MM-DD
  adultVolunteerName: string; // Adult volunteer only — strictly zero youth PII
  unitCode: string; // e.g. "P-307F", "T-377F", "District"
  awardTrack: AwardNominationTrack;
  citationNote: string;
  updatedAt: string;
}

export type RtPresenterStatus = 'Confirmed' | 'Invited' | 'Needs Lead';

export interface RtPresenterPipelineSlot {
  id: string;
  monthLabel: string;
  topicTitle: string;
  presenterName: string;
  rtStaffLead: string;
  status: RtPresenterStatus;
}

export interface Troop377FeederPackCount {
  packCode: string; // e.g. "P-333F"
  expectedAolCount: number; // Aggregate count only — zero youth PII
  visitCompleted: boolean;
}

export interface DistrictOpsV410State {
  unitMetaOverrides: Record<string, FrontierMasterUnitMetaOverride>; // keyed by unitCode e.g. "P-307F"
  rtPresentUnitCodes: string[]; // Tonight's checked-in unitCodes out of the 44 Frontier units
  rtAttendanceHistoryByMonth: Record<string, string[]>; // "YYYY-MM" -> unitCodes[]
  selectedMatchUnitCodes: string[]; // Up to 3 units for parent visit sheet
  hybridStreamChecks: Record<string, boolean>;
  spotlightUnitCode: string;
  spotlightWinNote: string;
  rtPresenterPipeline: RtPresenterPipelineSlot[];
  volunteerRecognitionLog: VolunteerRecognitionSpotEntry[];
  scoutQuestStationHostCodes: string[]; // Troop unitCodes hosting stations at Fleetwood Park
  scoutQuestAolPackCodes: string[]; // Pack unitCodes invited with AOL dens
  troop377CrossoverFeederCounts: Troop377FeederPackCount[];
  troop377Jan31EarlyBirdCount: number; // Aggregate count only — zero youth PII
  troop377OrientationChecks: Record<string, boolean>;
}

export interface UnitJan1CorTriageItem {
  unitId: string; // e.g. 'pack-307'
  corSignoffReady: boolean;
  key3ActiveAndSafeguardingCurrent: boolean;
  councilSyncExceptionsCount: number; // Aggregate count only — zero youth PII
  charterAgreementDate: string; // YYYY-MM-DD or ''
  feb2028CycleBriefed: boolean;
}

export interface DeliveryPickupBayLot {
  id: string;
  bayLabel: string; // Adult/Patrol bay label only — strictly zero youth PII
  leadAdult: string;
  glazedDozensOrdered: number;
  assortedDozensOrdered: number;
  coffeeBagsOrdered: number;
  sortedReady: boolean;
  pickedUpComplete: boolean;
  varianceNote: string;
}

export type FieldVenueAlmanacId = 'hmsr' | 'oley-rt' | 'fleetwood-park';

export interface RtTopicPollOption {
  id: string;
  topicTitle: string;
  votes: number; // Real live show-of-hands tally — baseline 0
}

export interface FieldOpsV430State {
  corTriageByUnit: Record<string, UnitJan1CorTriageItem>;
  deliveryDayBays: DeliveryPickupBayLot[];
  masterTruckVerified: boolean;
  glazeStagingStartedEpochMs: number | null;
  deliveryVarianceSummary: string;
  selectedAlmanacVenueId: FieldVenueAlmanacId;
  almanacDateIso: string; // YYYY-MM-DD
  eapRangerOrVenueContact: string;
  eapHealthOfficerRole: string;
  eapRallyPointNote: string;
  eapIncidentChecks: Record<string, boolean>;
  rtTopicPollOptions: RtTopicPollOption[];
}

export interface TrustedLeaderSender {
  email: string; // normalized lowercase adult email only — zero youth PII
  name: string;
  role: string;
  targetOrgId: string; // 'pack-307'..'troop-585' | 'frontier-rt' | 'troop-377'
  defaultTarget: 'unit-contact' | 'unit-leader' | 'milestone' | 'district-activity' | 'troop377-event';
  updatedAt: string;
}

export interface Wave1OnboardingState {
  trustedLeaderSenders: TrustedLeaderSender[];
  importedSyncKeys: string[]; // Deduplication fingerprints for Gmail & Calendar syncs
  deletedContactIds: string[]; // Tombstone IDs so selectively cleared/deleted contacts do not resurrect
}

export interface Wave3AolPackBridgePlan {
  unitId: string; // 'pack-307' | 'pack-333' | 'pack-358' | 'pack-585'
  expectedAolCount: number; // Aggregate count only — strictly zero youth PII
  troopVisitDate: string; // YYYY-MM-DD or ''
  crossoverCeremonyDate: string; // YYYY-MM-DD or ''
  targetTroopCodes: string[]; // e.g. ['T-358B', 'T-377F']
  jan1ActiveTransferVerified: boolean;
  notes: string;
}

export interface Wave3OperationsState {
  aolBridgeByPack: Record<string, Wave3AolPackBridgePlan>;
  gtssTentingSeparateAnd2YrVerified: boolean;
  gtssEscooterAndBuddyBriefed: boolean;
  gtssRequirePartC72Hr: boolean;
  awardArrowheadTenureMet: boolean;
  awardCommissionerKeyProjectNote: string;
}

export type HmsrCampDayId = 'Sun' | 'Mon' | 'Tue' | 'Wed' | 'Thu' | 'Fri' | 'Sat';

export interface HmsrDailyAdultCoverage {
  day: HmsrCampDayId;
  registered21PlusCount: number; // Aggregate adult count — zero youth PII
  female21PlusCount: number;
}

export interface Wave4OperationsState {
  hmsrFemaleYouthAttending: boolean;
  hmsrPaidEarlyBirdCount: number; // Aggregate count only — strictly zero youth PII
  hmsrPaidRegularCount: number;
  hmsrCampershipRequestedCount: number;
  hmsrDailyAdultCoverage: Record<HmsrCampDayId, HmsrDailyAdultCoverage>;
  pairedDenChiefCount358: number;
  pairedDenChiefCount585: number;
  pairedJointEventDate358: string; // YYYY-MM-DD or ''
  pairedJointEventDate585: string; // YYYY-MM-DD or ''
  klondikeEventTitleOverride: string;
}

export type Key3SuccessionStatus = 'Unset' | 'Recruiting' | 'Apprentice' | 'Solid';
export type UnitRenewalBillingMode = 'Unset' | 'Family-Pay' | 'Unit-Pay' | 'Hybrid';

export type DistrictEventDutyRole =
  | 'Event Chair'
  | 'Health Officer / Medic'
  | 'Short-Term Camp Admin'
  | 'Station Mayor'
  | 'HQ Radio & Check-In';

export interface Wave5UnitSuccessionAndBudgetPlan {
  unitId: string; // 'pack-307' | 'pack-333' | 'pack-358' | 'troop-358' | 'pack-585' | 'troop-585'
  successionStatus: Key3SuccessionStatus;
  apprenticeRoleNote: string; // Adult role/name only — strictly zero youth PII
  iolsOrBalooTargetCount: number; // Adult leaders needing Spring IOLS or BALOO
  renewalBillingMode: UnitRenewalBillingMode;
  annualBudgetAdopted: boolean;
  feb2028CommonCycleReady: boolean;
  annualDuesNote: string;
}

export interface DistrictEventStaffAssignment {
  id: string;
  adultName: string; // Adult volunteer only — strictly zero youth PII
  dutyRole: DistrictEventDutyRole;
  eventTitle: string;
  yptVerified: boolean;
  cert5YrVerified: boolean;
  updatedAt: string;
}

export interface FundraiserFinancialSettlement {
  glazedSellPrice: number;
  glazedWholesaleCost: number;
  assortedSellPrice: number;
  assortedWholesaleCost: number;
  coffeeSellPrice: number;
  coffeeWholesaleCost: number;
  supplyAndDeliveryExpense: number;
  vendorInvoicePaid: boolean;
  treasurerDepositVerified: boolean;
  settlementNote: string;
}

export interface PostOutingGearTriage {
  wetTentsDryingCount: number;
  stoveOrLanternRepairCount: number;
  consumablesRestockNote: string;
  assignedQmPatrolNote: string; // Patrol name only — strictly zero youth PII
  allBinsReturnedVerified: boolean;
}

export interface Wave5OperationsState {
  unitPlansByUnit: Record<string, Wave5UnitSuccessionAndBudgetPlan>;
  rtHandoutResourceLinksNote: string;
  rtDistrictAnnouncementsNote: string;
  districtEventStaffRoster: DistrictEventStaffAssignment[];
  fundraiserSettlement: FundraiserFinancialSettlement;
  postOutingGearTriage: PostOutingGearTriage;
}

export type UnitOutdoorRhythmStatus =
  | 'Unset'
  | 'Building'
  | 'Monthly Active'
  | 'Year-Round';

export type EventWeatherPosture =
  | 'Green — Full Outdoor'
  | 'Amber — Modified / Warming Holds'
  | 'Red — Indoor Backup / Postpone';

export interface Wave6UnitRecruitmentAndOutdoorPlan {
  unitId: string; // 'pack-307' | 'pack-333' | 'pack-358' | 'troop-358' | 'pack-585' | 'troop-585'
  joinNightDate: string; // YYYY-MM-DD or ''
  beAScoutPinVerified: boolean;
  onlineAppsReviewedCurrent: boolean;
  newFamilyWelcomeChairNote: string; // Adult role/name only — strictly zero youth PII
  targetNewYouthGoal: number; // Aggregate goal only — strictly zero youth PII
  outdoorRhythmStatus: UnitOutdoorRhythmStatus;
  summerOrDayCampBooked: boolean;
  annualCalendarShared: boolean;
  superActivityDestinationNote: string;
}

export interface RtBreakoutRunOfShowPlan {
  openingHook3Min: string;
  coreDemo12Min: string;
  unitTakeaway5Min: string;
  cubFacilitatorAdult: string;
  troopFacilitatorAdult: string;
  avAndHandoutsReady: boolean;
}

export interface DistrictEventContingencyPlan {
  hostPermitConfirmed: boolean;
  firstAidAndWarmingStocked: boolean;
  weatherPosture: EventWeatherPosture;
  parkingAndTrailerNote: string;
  nearestUrgentCareNote: string;
  campmasterOrFacilityContact: string; // Adult contact only
}

export interface Troop377SpecialEventHospitality {
  eventTitle: string;
  eventDate: string;
  venueSetupNote: string;
  hospitalityLead: string; // Adult lead (Jenna Savitsky, Caryn, Lauren Brensinger, Ryan Parsons, Chad Geist)
  expectedGuestsCount: number; // Aggregate headcount only — strictly zero youth PII
  ceremonyScriptReady: boolean;
  hallSetupVerified: boolean;
}

export interface Troop377NewScoutOnboarding {
  incomingFirstYearCount: number; // Aggregate count only — strictly zero youth PII
  parentOrientationHeld: boolean;
  patrolAndHandbookAssignedCount: number;
  shakeoutCampoutCompletedCount: number;
  hmsrFirstYearProgramNote: string;
  troopGuideAsmMentor: string; // Adult ASM mentor only — strictly zero youth PII
}

export interface Wave6OperationsState {
  unitRecruitmentAndOutdoorByUnit: Record<string, Wave6UnitRecruitmentAndOutdoorPlan>;
  rtBreakoutRunOfShow: RtBreakoutRunOfShowPlan;
  districtEventContingency: DistrictEventContingencyPlan;
  troop377Hospitality: Troop377SpecialEventHospitality;
  troop377NewScoutOnboarding: Troop377NewScoutOnboarding;
}

export type UnitRecognitionCadenceStatus =
  | 'Unset'
  | 'Ad-Hoc'
  | 'Monthly Pack / Quarterly CoH'
  | 'Immediate + Ceremonial';

export interface Wave7UnitAdvancementAndCharterPlan {
  unitId: string; // 'pack-307' | 'pack-333' | 'pack-358' | 'troop-358' | 'pack-585' | 'troop-585'
  scoutbookPlusSynced: boolean;
  recognitionCadenceStatus: UnitRecognitionCadenceStatus;
  nextCelebrationDate: string; // YYYY-MM-DD or ''
  advancementChairAdult: string; // Adult volunteer only — strictly zero youth PII
  youthLeadershipOrDenChiefActive: boolean;
  annualReportPresentedToCharter: boolean;
  facilityWalkthroughVerified: boolean;
  serviceOrScoutSundayDate: string; // YYYY-MM-DD or ''
  charterPartnerGratitudeNote: string;
}

export interface DcHuddleActionItem {
  id: string;
  owner: string; // Adult commissioner/DE only ('Chad Geist' | 'Andy Rimby' | 'Abby Wertman' | 'UC Staff')
  targetUnitCode: string; // e.g. 'All Frontier' | 'P-307F' | 'P-333F' | 'P-358B' | 'T-358B' | 'P-585F' | 'T-585F'
  topicSummary: string;
  dueDate: string;
  resolved: boolean;
  updatedAt: string;
}

export interface DistrictEventAfterActionPlaybook {
  eventTitle: string;
  participatingPatrolsOrDensCount: number; // Aggregate count only — strictly zero youth PII
  registeredAdultVolunteersCount: number; // Aggregate count only
  whatWorkedBestNote: string;
  fixForNextYearNote: string;
  gearAndConsumablesRestockNote: string;
  thankYouNotesSent: boolean;
}

export interface Troop377ServiceProjectEntry {
  id: string;
  projectTitle: string;
  serviceDate: string;
  beneficiaryOrg: string;
  youthCount: number; // Aggregate headcount only — strictly zero youth PII
  adultCount: number; // Aggregate headcount only
  hoursPerPerson: number;
  isConservation: boolean;
  adultLead: string; // Adult leader only
  loggedInScoutbookPlus: boolean;
  updatedAt: string;
}

export interface Troop377CampoutCommissarySafety {
  activePatrolMenusCount: number; // Aggregate patrol count only
  menusAndDutyRostersVerifiedCount: number;
  allergyAndDietaryControlsConfirmed: boolean; // Aggregate safety control only — zero youth medical PII
  adultLiquidFuelSupervisionVerified: boolean;
  bearBagOrCritterLockConfirmed: boolean;
  waterAndFuelReservesNote: string;
  grubmasterAdultAdvisor: string; // Adult ASM advisor only
}

export interface Wave7OperationsState {
  unitAdvancementAndCharterByUnit: Record<string, Wave7UnitAdvancementAndCharterPlan>;
  dcHuddleActions: DcHuddleActionItem[];
  dcCouncilSyncWinsNote: string;
  dcCalendarHeadsUpNote: string;
  districtEventAfterAction: DistrictEventAfterActionPlaybook;
  troop377ServiceProjects: Troop377ServiceProjectEntry[];
  troop377CommissarySafety: Troop377CampoutCommissarySafety;
}

export type UnitInactiveOutreachCadence =
  | 'Unset'
  | 'Ad-Hoc'
  | '3-Absence Check-In'
  | 'Proactive Den/Patrol Outreach';

export interface Wave8UnitRetentionPlan {
  unitId: string;
  familyPulseCheckCompleted: boolean;
  inactiveOutreachCadence: UnitInactiveOutreachCadence;
  familiesNeedingFollowUpCount: number; // Aggregate count only — strictly zero youth PII
  retentionLeadAdult: string; // Adult volunteer only
  programHighlightHookNote: string;
}

export interface PairedSiblingBridgePlan {
  pairKey: string; // 'paired-358' | 'paired-585' | 'partner-307' | 'partner-333'
  label: string;
  denChiefsPlacedCount: number; // Aggregate count only — strictly zero youth PII
  jointEventOrCrossoverDate: string;
  gearAndTrailerSharingAgreed: boolean;
  jointCommitteeCheckInHeld: boolean;
  troopLiaisonAdult: string; // Adult liaison only
}

export interface RtGuestSpeakerSlot {
  id: string;
  monthOrDateLabel: string;
  speakerAdultName: string; // Adult presenter only
  roleOrCommittee: string;
  segmentTopic: string;
  allocatedMinutes: number;
  materialsReceived: boolean;
  updatedAt: string;
}

export interface DistrictEventBudgetAndPatches {
  eventTitle: string;
  patchesOrderedCount: number;
  patchesOnHandCount: number;
  ribbonsAndAwardsReady: boolean;
  estimatedParticipantsCount: number; // Aggregate count only — strictly zero youth PII
  perParticipantFeeDollars: number;
  estimatedSiteAndSupplyCostDollars: number;
  councilAccountCodeOrNote: string;
  budgetSubmittedToDe: boolean;
}

export interface Troop377StorefrontBoothChecklist {
  venueLocationLabel: string;
  twoDeepAdultCashCustodiansConfirmed: boolean;
  councilMoneyEarningPermitOnHand: boolean;
  changeBankStartingDollars: number;
  digitalQrPaymentTested: boolean;
  youthCourtesyAndSafetyBriefed: boolean;
  boothShiftLeadAdult: string; // Adult collaborator only
}

export interface Troop377HmsrSwimAndDietaryPrep {
  preCampSwimChecksCompletedCount: number; // Aggregate count only — strictly zero youth PII
  preCampSwimTestDate: string;
  diningHallDietaryFormsSubmittedCount: number; // Aggregate count only — zero youth medical PII
  campershipApplicationsSubmitted: boolean;
  tradingPostAndFeeGuidanceShared: boolean;
  swimCheckCoordinatorAdult: string; // Adult leader only
}

export interface Wave8OperationsState {
  unitRetentionByUnit: Record<string, Wave8UnitRetentionPlan>;
  siblingBridgesByKey: Record<string, PairedSiblingBridgePlan>;
  rtGuestSpeakers: RtGuestSpeakerSlot[];
  rtChurchKeySetupLeadAdult: string;
  rtCoffeeHospitalityReady: boolean;
  districtEventBudgetAndPatches: DistrictEventBudgetAndPatches;
  troop377BoothChecklist: Troop377StorefrontBoothChecklist;
  troop377HmsrSwimAndDietary: Troop377HmsrSwimAndDietaryPrep;
}

export interface Wave9UnitAdultTrainingAndCadencePlan {
  unitId: string;
  directContactLeadersCount: number; // Aggregate adult count only
  positionTrainedLeadersCount: number; // Aggregate adult count only
  allAdultsSafeguardingCurrent: boolean;
  unitTrainingChairAdult: string; // Adult volunteer only
  nextTrainingTargetNote: string; // e.g. BALOO / IOLS / Wood Badge
  q1AssessmentLogged: boolean;
  q2SummerProgramCheck: boolean;
  q3FallJoinBudgetCheck: boolean;
  q4RenewalKey3Check: boolean;
}

export interface Frontier44TriageNoteboard {
  priorityUnitCodes: string[]; // Codes from the 44 Frontier District (05) units, e.g. 'P-180F', 'T-319B'
  openCommissionerRecruitsCount: number;
  districtMembershipRallyNote: string;
  nextDistrictKey3BriefNote: string;
}

export interface DistrictEventCommsAndGatePlan {
  checkInTableOpenTime: string;
  primaryFrsGmrsChannelNote: string;
  cellDeadZoneBackupNote: string;
  unitsCheckedInCount: number; // Aggregate unit count only
  unitsCheckedOutCleanCount: number; // Aggregate unit count only
  lostPersonProtocolBriefedToStaff: boolean;
  gateRegistrarAdult: string; // Adult staff lead only
}

export interface Troop377TrailerSafetyReadiness {
  paInspectionExpirationMonth: string;
  registrationAndPlateCurrent: boolean;
  tiresBearingsAndSpareVerified: boolean;
  lightsBreakawayAndChainsChecked: boolean;
  fireExtinguisherAndFirstAidInTrailer: boolean;
  approvedTowDriversNote: string; // Adult drivers only
  trailerStorageLocationNote: string;
}

export interface Troop377EagleWorkdaySupport {
  activeEagleWorkdaysCount: number; // Aggregate project count only — strictly zero youth names/PII
  committeeProposalReviewsCount: number; // Aggregate count only
  fundraisingAppRulesBriefed: boolean;
  toolSafetyAdultSupervisorAssigned: boolean;
  beneficiarySignoffReminderShared: boolean;
  eagleAdvisorAdultLead: string; // Adult Eagle Advisor / ASM only
}

export interface Wave9OperationsState {
  unitTrainingAndCadenceByUnit: Record<string, Wave9UnitAdultTrainingAndCadencePlan>;
  frontier44Triage: Frontier44TriageNoteboard;
  districtEventCommsAndGate: DistrictEventCommsAndGatePlan;
  troop377TrailerSafety: Troop377TrailerSafetyReadiness;
  troop377EagleSupport: Troop377EagleWorkdaySupport;
}

export interface Wave10UnitAnnualCapstonePlan {
  unitId: string;
  annualPlanningConferenceHeld: boolean;
  twelveMonthCalendarPublished: boolean;
  unitSelfAssessmentReviewed: boolean;
  topCapstoneStrengthNote: string;
  nextYearPriorityFocusNote: string;
}

export interface CommissionerAnnualServiceCapstone {
  annualContinuingEdEventNote: string;
  continuingEdCompleted: boolean;
  arrowheadOrExcellenceSubmitted: boolean;
  myScoutingAnnualSyncVerified: boolean;
  nextScoutingYearFocusNote: string;
}

export interface RtAnnualThemeSlot {
  id: string;
  monthLabel: string;
  coreTheme: string;
  cubBreakoutLead: string; // Adult facilitator only
  troopBreakoutLead: string; // Adult facilitator only
  confirmed: boolean;
  updatedAt: string;
}

export interface DistrictEventGearAndTrophyLocker {
  pinewoodTrackAndTimerStatusNote: string;
  klondikeSignsAndPolesStoredClean: boolean;
  firstAidManikinsAndKitsRestocked: boolean;
  perpetualTrophiesEngravedAndReady: boolean;
  storageCustodianAdult: string; // Adult custodian only
  storageLocationNote: string;
}

export interface Troop377CourtOfHonorPlan {
  courtOfHonorDate: string;
  advancementReportAndCardsPurchased: boolean;
  youthEmceeAndFlagTeamRehearsed: boolean;
  refreshmentsAndProgramPrinted: boolean;
  rankAndAwardPresentationsCount: number; // Aggregate award count only — strictly zero youth names/PII
  eventChairAdult: string; // Adult Special Events collaborator only
}

export interface Troop377HealthFormBinderAudit {
  activeYouthFormsCurrentCount: number; // Aggregate count only — strictly zero youth medical PII
  activeAdultFormsCurrentCount: number; // Aggregate count only
  formsExpiringWithin60DaysCount: number; // Aggregate count only
  lockedPrivacyBinderVerified: boolean;
  campoutFirstAidKitAndEpiCheck: boolean;
  medicalRecordsCoordinatorAdult: string; // Adult coordinator only
}

export interface Wave10OperationsState {
  unitAnnualCapstoneByUnit: Record<string, Wave10UnitAnnualCapstonePlan>;
  commissionerAnnualCapstone: CommissionerAnnualServiceCapstone;
  rtAnnualThemes: RtAnnualThemeSlot[];
  rtAnnualCalendarPublishedToUnits: boolean;
  districtEventGearLocker: DistrictEventGearAndTrophyLocker;
  troop377CourtOfHonor: Troop377CourtOfHonorPlan;
  troop377HealthBinder: Troop377HealthFormBinderAudit;
}

export interface LiveUnitVisitScratchpad {
  activeUnitId: string; // 'pack-307' | 'pack-333' | 'pack-358' | 'troop-358' | 'pack-585' | 'troop-585'
  visitDate: string; // YYYY-MM-DD or ''
  contactFormat: ContactFormat;
  leadersPresentNote: string; // Adult leaders only
  quickStrengthsJot: string;
  quickGoalsJot: string;
  nextFollowUpJot: string;
  nextFollowUpDueDate: string;
}

export interface UnitMeetingNightObservation {
  unitId: string;
  lastObservedDate: string; // YYYY-MM-DD or ''
  youthLedOpeningAndFlags: boolean;
  denOrPatrolBreakoutActive: boolean;
  handsOnGameOrSkillChallenge: boolean;
  pacingAndClosingMinuteOnTime: boolean;
  positiveHighlightNote: string;
}

export interface RtMonthlyAttendanceSnapshot {
  id: string;
  monthIso: string; // YYYY-MM (e.g., '2027-01')
  presentUnitCodes: string[]; // Codes from the 44 Frontier District (05) units
  updatedAt: string;
}

export interface Troop377ParentInfoSheetPlan {
  departureMeetTimeAndSpot: string;
  returnEstimateTimeAndSpot: string;
  venueAddressAnd911Note: string;
  perScoutFeeDollars: number;
  feeDueDate: string;
  emergencyAdultContactNote: string; // Adult leader phone/name only — zero youth PII
  gearHighlightNote: string;
  ahmrAndPermissionReminderIncluded: boolean;
}

export interface Season2Wave1OperationsState {
  visitScratchpad: LiveUnitVisitScratchpad;
  meetingObservationsByUnit: Record<string, UnitMeetingNightObservation>;
  rtMonthlyAttendanceHistory: RtMonthlyAttendanceSnapshot[];
  troop377ParentInfoSheet: Troop377ParentInfoSheetPlan;
}

export interface UnitSeasonalCadenceForecastPlan {
  unitId: string;
  seasonalPriorityFocus: string;
  targetNextVisitMonth: string; // YYYY-MM
  plannedAdditionalContacts90d: number;
  feb2028CommonCycleAligned: boolean;
}

export interface FrontierDistrictMomentumTargets {
  springRecruitingPacksTargetCount: number;
  summerCampTroopsTargetCount: number;
  targetRtTurnoutUnitsCount: number;
  seasonalDistrictFocusNote: string;
}

export interface DistrictEventCapacityForecastPlan {
  eventTitle: string;
  priorYearYouthCount: number;
  priorYearPatrolsOrDensCount: number;
  expectedGrowthPct: number; // -50..100
  targetPatrolsPerStation: number; // default 2
}

export interface Troop377SeasonalRunwayPlan {
  activeYouthRosterCount: number;
  projectedOutingTurnoutPct: number; // 0..100
  plannedCampoutsNext6Months: number;
  estimatedSubsidyPerScoutPerCampoutDollars: number;
  targetSummerCampReserveDollars: number;
  currentEventReserveDollars: number;
  treasurerRunwayNote: string;
}

export interface Season2Wave2OperationsState {
  unitSeasonalForecastByUnit: Record<string, UnitSeasonalCadenceForecastPlan>;
  districtMomentumTargets: FrontierDistrictMomentumTargets;
  districtEventCapacityForecast: DistrictEventCapacityForecastPlan;
  troop377SeasonalRunway: Troop377SeasonalRunwayPlan;
}

export interface CubPackProgramAndCrossoverPlan {
  unitId: string;
  activeDensOrPatrolsCount: number; // Aggregate count only — zero youth PII
  balooOrIolsTrainedAdultsCount: number;
  pinewoodOrShakedownPlanned: boolean;
  blueAndGoldOrCrossoverPlanned: boolean;
  summertimeOutdoorTrackReady: boolean;
  programCoachingHighlightNote: string;
}

export interface PackAolRetentionMatchPlan {
  unitId: string;
  graduatingAolCount: number; // Aggregate count only — zero youth PII
  committedToTroopCount: number;
  undecidedFamiliesCount: number;
  troopCampoutOrMeetingVisited: boolean;
  myScoutingTransferWalkthroughDone: boolean;
  targetTroopCodesNote: string;
}

export interface RtCubBreakoutClinicPlan {
  featuredRankOrAdventureFocus: string;
  cubBreakoutFacilitatorAdult: string;
  handsOnPropOrCraftReady: boolean;
  balooAndDayCampDatesAnnounced: boolean;
  aolTroopOpenHouseFlyerShared: boolean;
  takeHomeLeaderTipNote: string;
}

export interface DistrictCubFamilyEventPlan {
  cubEventTitle: string;
  eventDate: string;
  registeredCubPacksCount: number; // 0..18 Frontier Packs
  estimatedCubYouthCount: number;
  balooOrRangeCertVerified: boolean;
  scaleTrackOrGearTested: boolean;
  familyWelcomeAndJoinTableReady: boolean;
}

export interface Troop377AolOpenHousePlan {
  openHouseDate: string;
  invitedPackCodesNote: string;
  expectedVisitingAolCount: number;
  youthTroopGuidesAndSplAssigned: boolean;
  handsOnSkillStationReady: boolean;
  parentQaAndGearDisplayReady: boolean;
  hostLeadAdult: string;
}

export interface Season2Wave3OperationsState {
  unitProgramCoachingByUnit: Record<string, CubPackProgramAndCrossoverPlan>;
  packAolRetentionByPack: Record<string, PackAolRetentionMatchPlan>;
  rtCubBreakoutClinic: RtCubBreakoutClinicPlan;
  districtCubFamilyEvent: DistrictCubFamilyEventPlan;
  troop377AolOpenHouse: Troop377AolOpenHousePlan;
}

export interface UnitOutdoorCamporeeReadinessPlan {
  unitId: string;
  registeredForNextDistrictEvent: boolean;
  sledsOrPatrolsEnteredCount: number; // Aggregate count only — zero youth PII
  coldOrWetWeatherShakedownDone: boolean;
  twoDeepOutdoorAdultsConfirmed: boolean;
  outdoorCoachingNote: string;
}

export interface KlondikeSledInspectionPlan {
  eventTitle: string;
  sledsInspectedCount: number; // Aggregate count only — zero youth PII
  sledsPassedFullGearCount: number;
  tenEssentialsVerified: boolean;
  sledBrakeAndTowRopeSafe: boolean;
  patrolFirstAidAndBlanketVerified: boolean;
  drySocksAndSpareGlovesVerified: boolean;
  chiefInspectorAdult: string;
  inspectionHighlightsNote: string;
}

export interface ColdWeatherSafetyAndWarmingPlan {
  hasWeatherReading: boolean;
  ambientTempF: number;
  windMph: number;
  warmingStationsActiveCount: number;
  hotBrothHydrationReady: boolean;
  buddyCheckIntervalMinutes: number;
  warmingStationLeadAdult: string;
  coldWeatherAdvisoryNote: string;
}

export interface OfflineRadioAndDeadZoneRelayPlan {
  venuePresetId: string;
  primaryCommandChannelNote: string;
  medicalSafetyChannelNote: string;
  parkingGateChannelNote: string;
  knownCellDeadZonesNote: string;
  scheduledRadioCheckTimesNote: string;
  netControlAdult: string;
}

export interface RtOutdoorPromoAndCamporeePlan {
  featuredOutdoorEventTitle: string;
  earlyBirdCutoffDate: string;
  registeredFrontierPacksCount: number; // 0..18 Frontier Packs
  registeredFrontierTroopsCount: number; // 0..26 Frontier Troops/0022
  promoDisplayAndLeaderGuideAtRt: boolean;
  outdoorPromoLeadAdult: string;
}

export interface Troop377CampsiteAndDutyPlan {
  campsiteOrCabinName: string;
  activePatrolsCount: number;
  youthTentsCount: number;
  adultSoloTentsCount: number;
  waterAndWoodPatrolNote: string;
  cookAndCleanKpPatrolNote: string;
  bearBagAndSumpVerified: boolean;
  separateAdultYouthTentingVerified: boolean;
  twoYearAgeGapYouthTentingVerified: boolean;
  campsiteLeadAdult: string;
}

export interface Season2Wave4OperationsState {
  unitOutdoorReadinessByUnit: Record<string, UnitOutdoorCamporeeReadinessPlan>;
  klondikeSledInspection: KlondikeSledInspectionPlan;
  coldWeatherSafety: ColdWeatherSafetyAndWarmingPlan;
  offlineRadioRelay: OfflineRadioAndDeadZoneRelayPlan;
  rtOutdoorPromoTracker: RtOutdoorPromoAndCamporeePlan;
  troop377CampsiteDuty: Troop377CampsiteAndDutyPlan;
}

export type CommandMissionModeId =
  | 'auto'
  | 'unit-visit'
  | 'oley-rt'
  | 'district-field'
  | 'troop-377';

export interface PinnedMissionPriorityItem {
  id: string;
  title: string;
  roleScope: 'units' | 'roundtable' | 'troop377';
  dueDate: string;
  completed: boolean;
  updatedAt: string;
}

export interface Season2Wave5OperationsState {
  activeMissionMode: CommandMissionModeId;
  commandCenterExpanded: boolean;
  pinnedPriorities: PinnedMissionPriorityItem[];
  dismissedAutoPriorityIds: string[];
  coachingFocusUnitId: string;
}

export interface UnitCharterAndVisibilityPlan {
  unitId: string;
  institutionalHeadName: string;
  corContactVerified: boolean;
  charterAgreementSignedDate: string;
  executiveVisitCompleted: boolean;
  primaryKeyholderAdult: string;
  backupKeyholderAdult: string;
  postMeetingRoomResetStandard: boolean;
  annualFacilityWalkthroughDone: boolean;
  beAScoutPinCoordinatesVerified: boolean;
  leadResponseOwnerAdult: string;
  googleMapsAndBulletinListed: boolean;
  localSocialVisibilityActive: boolean;
}

export interface DistrictFlyerChannelItem {
  id: string;
  schoolOrCommunityName: string;
  eflyerApproved: boolean;
  flyersDistributed: boolean;
  civicBoardPosted: boolean;
  leadVolunteer: string;
  updatedAt: string;
}

export interface Troop377ScoutSundayAndCharterPlan {
  eventMode: 'Scout Sunday / Sabbath' | 'Chartered Org Appreciation Dinner';
  eventDate: string;
  youthColorGuardAndGreetersCount: number;
  youthImpactReportReady: boolean;
  pastorOrIhRecognitionReady: boolean;
  coordinatorAdult: string;
  programNotes: string;
}

export interface Season2Wave6OperationsState {
  charterAndVisibilityByUnit: Record<string, UnitCharterAndVisibilityPlan>;
  districtFlyerChannels: DistrictFlyerChannelItem[];
  troop377ScoutSundayPlan: Troop377ScoutSundayAndCharterPlan;
}

export interface UnitSummerAndDayCampPlan {
  unitId: string;
  campDestination: string;
  campWeekDates: string;
  estimatedYouthCount: number;
  depositSubmitted: boolean;
  campLeaderAdult: string;
  campershipsReviewed: boolean;
}

export interface HmsrDailyLeaderCheckInItem {
  dayKey: string;
  checkedIn: boolean;
  highlightOrActionNote: string;
}

export interface HmsrPartialWeekAdultShift {
  id: string;
  adultName: string;
  isRegistered21PlusYpt: boolean;
  isFemale21Plus: boolean;
  coveredDays: string[];
  updatedAt: string;
}

export interface HmsrMedicalAndHeatSafetyAudit {
  femaleYouthOvernightAttending: boolean;
  sundayMedicalRecheckCount: number;
  doubleLockedMedBoxVerified: boolean;
  dailyHydrationAndHeatIndexChecked: boolean;
  buddyBoardAndSiteFirstAidVerified: boolean;
  trailblazerFirstYearCount: number;
  trailblazerMentorAdult: string;
  olderHighAdventureCount: number;
  highAdventureMentorAdult: string;
  afternoonPatrolProjectNote: string;
}

export interface Season2Wave7OperationsState {
  unitSummerCampByUnit: Record<string, UnitSummerAndDayCampPlan>;
  hmsrDailyCheckIns: Record<string, HmsrDailyLeaderCheckInItem>;
  hmsrAdultRotationShifts: HmsrPartialWeekAdultShift[];
  hmsrMedicalAndHeatAudit: HmsrMedicalAndHeatSafetyAudit;
}

export interface CommissionerDegreeProgressPlan {
  serviceStartDate: string;
  mastersTrackCompleted: boolean;
  doctorateProjectOrThesisTopic: string;
  doctorateAdvisorAdult: string;
  knotsAwardedCount: number;
}

export interface DistrictAwardOfMeritWorksheet {
  nomineeAdultName: string;
  nomineeRoleAndUnitCode: string;
  scoutingTenureYears: number;
  noteworthyDistrictServiceNote: string;
  communityServiceNote: string;
  secondingEndorsementsReady: boolean;
}

export interface Troop377AdultTrainingRecord {
  id: string;
  adultName: string;
  roleLabel: string;
  safeguardingCurrent: boolean;
  positionSpecificTrained: boolean;
  iolsOutdoorTrained: boolean;
  woodBadgeOrKnotEligible: boolean;
  updatedAt: string;
}

export interface Season2Wave8OperationsState {
  peerUcAssignedUnitCodes: string[];
  peerHandoffSelectedUnitId: string;
  peerCoVisitCommissionerName: string;
  commissionerDegreePlan: CommissionerDegreeProgressPlan;
  districtMeritNomination: DistrictAwardOfMeritWorksheet;
  troop377AdultRecognitionRoster: Troop377AdultTrainingRecord[];
}

export interface RecentFieldEditLogEntry {
  id: string;
  timestampIso: string;
  summaryLabel: string;
}

export interface Season2Wave9OperationsState {
  qrRelayPacketMode: 'rt-rollcall' | 'klondike-scores' | 'six-unit-matrix';
  lastSelfHealIso: string;
  lastFirewallAuditIso: string;
  recentEditHistory: RecentFieldEditLogEntry[];
  selectedRoleExportScope: 'units' | 'roundtable' | 'troop377';
}

export type ResolvedFieldhouseSeasonId =
  | 'fall-recruiting'
  | 'winter-klondike-renewal'
  | 'spring-crossover'
  | 'summer-hmsr';

export type FieldhouseSeasonalLensId = 'auto' | ResolvedFieldhouseSeasonId;

export interface ArchivedScoutingSeasonRecord {
  id: string;
  seasonLabel: string;
  archivedDateIso: string;
  unitContactsByUnit: Record<string, number>;
  totalPortfolioContacts: number;
  unitsAtFivePlusCount: number;
  unitEndMetricsByUnit: Record<string, string>;
  rtMonthsLoggedCount: number;
  rtPeakUnitsPresentCount: number;
  rtAverageUnitsPresentCount: number;
  troop377OutingsCount: number;
  troop377HmsrYouthCount: number;
  troop377ServiceHoursTotal: number;
  seasonHighlightsNote: string;
  updatedAt: string;
}

export interface Season2Wave10OperationsState {
  seasonalLensMode: FieldhouseSeasonalLensId;
  activeSeasonLabel: string;
  archivedSeasons: ArchivedScoutingSeasonRecord[];
  selectedComparisonArchiveId: string;
  resetAnnualCheckboxesOnRollForward: boolean;
}

export interface TroopPatrolMethodCoachingPlan {
  unitId: string; // 'troop-358' | 'troop-585' | 'troop-377'
  plcYouthLedScore: number; // 0 = unset, 1..5 youth-led balance rubric
  monthlyPlcHeldWithWrittenAgenda: boolean;
  annualYouthPlanningConferenceLedBySpl: boolean;
  nextYouthElectionDate: string; // YYYY-MM-DD
  ilstDeliveredWithin45Days: boolean;
  trainedYouthLeadersCount: number; // Aggregate count only — zero youth PII
  activePatrolsCount: number;
  patrolsWithFlagsAndYellsCount: number;
  patrolMenuAndCampcraftAutonomyVerified: boolean;
  coachingObservationNote: string;
}

export interface Troop377AsmCoachingAssignment {
  id: string;
  adultName: string;
  mentoredYouthPorOrPatrolArea: string; // POR/Patrol role title only — zero youth PII
  nextScoutmasterMinuteDate: string;
  minuteThemeNote: string;
  updatedAt: string;
}

export interface RtScoutsBsaPlcClinicPlan {
  clinicFocusTopic: string;
  facilitatorAdult: string;
  plcAgendaTemplateHandoutReady: boolean;
  ilstQuickStartGuideReady: boolean;
  olderScoutHighAdventureRetentionHookReady: boolean;
  clinicTakeawayNote: string;
}

export interface Season2Wave11OperationsState {
  troopPatrolCoachingByTroop: Record<string, TroopPatrolMethodCoachingPlan>;
  troop377AsmCoachingMatrix: Troop377AsmCoachingAssignment[];
  rtScoutsBsaPlcClinic: RtScoutsBsaPlcClinicPlan;
}

export interface PackDenOnboardingAndActivationPlan {
  unitId: string; // 'pack-307' | 'pack-333' | 'pack-358' | 'pack-585'
  newDenLeadersOnboardingCount: number;
  safeguardingAndDenLeaderTraining30dDone: boolean;
  denLeaderResourcesAndFirstTwoMeetingsReady: boolean;
  lionFamiliesCount: number; // Aggregate count only — zero youth PII
  tigerFamiliesCount: number; // Aggregate count only — zero youth PII
  sharedAdventureHostRotationPublished: boolean;
  pinewoodWeighInMicroLead: string;
  snackCoordinatorMicroLead: string;
  blueAndGoldDecorMicroLead: string;
  campfireSongMicroLead: string;
  denChiefsRequestedCount: number;
  denChiefsTrainedAndPairedCount: number; // Aggregate count only — zero youth PII
  partnerTroopCode: string;
}

export interface RtNewCubLeaderHuddlePlan {
  huddleHostAdult: string;
  firstTimeCubLeadersWelcomedCount: number;
  bobcatAndAdventureLoopDemoReady: boolean;
  twoDeepAndLionTigerPartnerBriefed: boolean;
  buddyCommissionerPaired: boolean;
  welcomeScriptCustomNote: string;
}

export interface Season2Wave12OperationsState {
  packDenActivationByPack: Record<string, PackDenOnboardingAndActivationPlan>;
  rtNewCubLeaderHuddle: RtNewCubLeaderHuddlePlan;
}

export type RtBreakoutTrackId = 'Cub' | 'Scouts BSA' | 'Committee/COR' | 'Outdoor';

export interface Season2Wave13OperationsState {
  selectedLessonMonthKey: string; // 'jan' .. 'dec'
  selectedLessonTrack: RtBreakoutTrackId;
  completedLessonKeys: string[];
  customLessonAdaptationNote: string;
  activeTablePromptTopic: string;
  pulseQuestionText: string;
  pulseResponsesLoggedCount: number;
  pulseTopActionForAndy: string;
  bullet1ActionAndDate: string;
  bullet2ActionAndDate: string;
  bullet3ActionAndDate: string;
  targetOpeningMinutes: number;
  firstTimeGreeterAdult: string;
  firstTimeAttendeesCount: number;
  firstTimeUnitCodes: string[];
  nameTagsAndCoffeeReady: boolean;
}

export type Troop377FundraiserType =
  | 'Krispy Kreme'
  | 'Giving Bean'
  | 'Bake Sale'
  | 'Trivia Night'
  | 'Storefront Booth'
  | 'Other';

export interface Troop377FundraiserLedgerRow {
  id: string;
  campaignType: Troop377FundraiserType;
  campaignLabel: string;
  eventDate: string;
  grossReceiptsDollars: number;
  directCostsDollars: number;
  youthParticipatingCount: number; // Aggregate count only — zero youth PII
  volunteerHoursTotal: number;
  updatedAt: string;
}

export interface Troop377SponsorStewardshipEntry {
  id: string;
  businessOrHostName: string;
  contactPersonLabel: string;
  hostedEventLabel: string;
  thankYouLetterSent: boolean;
  certificatePresented: boolean;
  targetRebookDate: string;
  stewardshipLeadAdult: string;
  updatedAt: string;
}

export interface Troop377PickupDayLogisticsPlan {
  shiftAssignmentsByAdult: Record<string, string>;
  foldingTablesAndSignsPacked: boolean;
  cashBoxReceiptBookAndPensPacked: boolean;
  masterOrderSheetsAndHighlightersPacked: boolean;
  handSanitizerGlovesAndBagsPacked: boolean;
}

export interface Troop377DayOfCashReconciliationPlan {
  startingCashBankDollars: number;
  extraDozensOrBagsOnHandCount: number;
  extraUnitsSoldDayOfCount: number;
  unclaimedPreordersCount: number;
  dayOfCashCountedDollars: number;
  dayOfDigitalQrTotalDollars: number;
  twoAdultDualCountInitialsNote: string;
}

export interface Troop377UnitMoneyEarningAppChecklist {
  submittedToCouncil14DaysPrior: boolean;
  charteredOrgAndCommitteeApproved: boolean;
  productValueForPriceVerified: boolean;
  noGamblingRafflesOrSolicitationVerified: boolean;
  twoDeepAndYouthSafetyPlanAttached: boolean;
  submissionTargetDate: string;
}

export interface Season2Wave14OperationsState {
  campaignRows: Troop377FundraiserLedgerRow[];
  sponsorStewardshipRows: Troop377SponsorStewardshipEntry[];
  pickupDayLogistics: Troop377PickupDayLogisticsPlan;
  dayOfCashReconciliation: Troop377DayOfCashReconciliationPlan;
  moneyEarningAppChecklist: Troop377UnitMoneyEarningAppChecklist;
}

export interface FieldhouseState {
  schemaVersion: number;
  themeMode?: FieldhouseThemeMode;
  focusLens?: FocusLensId;
  privacyBlurMode?: boolean;
  profileOverride?: ScouterProfileOverride;
  frontierOnlyFilter: boolean;
  units: FrontierUnit[];
  contacts: UnitContactEntry[];
  commissionerRecognition?: CommissionerRecognitionState;
  droppedYouthOutreach: DroppedYouthOutreachState;
  aolCrossover?: AolCrossoverPipelineState;
  renewalBridgingChecklist: ChecklistItem[];
  milestones: DistrictMilestone[];
  roundtable: RoundtableCadenceState;
  districtActivities: DistrictActivityCard[];
  stationJudge?: StationJudgeState;
  troopCampaigns: TroopEventCampaign[];
  fundraiserCalculator?: FundraiserBoxCalculatorState;
  quartermasterDuty?: QuartermasterDutyState;
  fieldSafety?: FieldSafetyState;
  trailFieldOps?: TrailFieldOpsState;
  fieldCommandV360?: FieldCommandV360State;
  fieldOpsV370?: FieldOpsV370State;
  dreambeansBridge?: DreambeansBridgeState;
  flagshipV390?: FlagshipV390State;
  platformV400?: PlatformV400State;
  districtOpsV410?: DistrictOpsV410State;
  fieldOpsV430?: FieldOpsV430State;
  wave1Onboarding?: Wave1OnboardingState;
  wave3Operations?: Wave3OperationsState;
  wave4Operations?: Wave4OperationsState;
  wave5Operations?: Wave5OperationsState;
  wave6Operations?: Wave6OperationsState;
  wave7Operations?: Wave7OperationsState;
  wave8Operations?: Wave8OperationsState;
  wave9Operations?: Wave9OperationsState;
  wave10Operations?: Wave10OperationsState;
  season2Wave1Operations?: Season2Wave1OperationsState;
  season2Wave2Operations?: Season2Wave2OperationsState;
  season2Wave3Operations?: Season2Wave3OperationsState;
  season2Wave4Operations?: Season2Wave4OperationsState;
  season2Wave5Operations?: Season2Wave5OperationsState;
  season2Wave6Operations?: Season2Wave6OperationsState;
  season2Wave7Operations?: Season2Wave7OperationsState;
  season2Wave8Operations?: Season2Wave8OperationsState;
  season2Wave9Operations?: Season2Wave9OperationsState;
  season2Wave10Operations?: Season2Wave10OperationsState;
  season2Wave11Operations?: Season2Wave11OperationsState;
  season2Wave12Operations?: Season2Wave12OperationsState;
  season2Wave13Operations?: Season2Wave13OperationsState;
  season2Wave14Operations?: Season2Wave14OperationsState;
  customCoverPhotos?: Record<string, string>;
  hmsrCamp: HmsrSummerCampState;
  outingCalculator: OutingCalculatorState;
  policies: PolicyReferenceCard[];
  updatedAt: string;
}
