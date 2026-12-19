export type TabId = 'units' | 'roundtable' | 'troop377' | 'policy2027';

export type FocusLensId = 'all' | 'commissioner' | 'roundtable' | 'campout';

export type FieldhouseThemeMode = 'pine' | 'campfire' | 'daylight';

export type UnitType = 'Pack' | 'Troop';

export interface UnitLeader {
  id: string;
  role: string;
  name: string;
  contactNote: string;
}

export interface HealthPulse {
  membership: number; // 1-5
  leadership: number; // 1-5
  program: number; // 1-5
  advancement: number; // 1-5
  renewalReadiness: number; // 1-5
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
  facilityStatus?: 'Strong' | 'Needs Check-In';
  calendarShared?: boolean;
  budgetPlanReady?: boolean;
  annualTargetContacts: number; // default 5
  health: HealthPulse;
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
  // Aggregate counts only — NO youth PII
  youthAttendingCount: number;
  youthPartsABCount: number;
  youthPartCPhysicalCount: number;
  adultsAttendingCount: number;
  adultsPartsABCCount: number;
}

export interface OutingVehicle {
  id: string;
  label: string;
  seatbelts: number;
  parentOnlyOwnChild: boolean;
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
  // Tenting & Truddy Planner (Aggregate counts only)
  maleYouthUnder14?: number;
  maleYouth14Plus?: number;
  femaleYouthUnder14?: number;
  femaleYouth14Plus?: number;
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
  unitServicePlanCheckins: Record<string, number>; // unitId -> 0, 1, or 2 (Target 2x/year collaborative goal reviews)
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
}

export interface QuartermasterDutyState {
  patrolNames: string[]; // Patrol names only — zero youth PII
  rotationOffset: number;
  gearItems: QuartermasterGearItem[];
}

export interface FieldhouseState {
  schemaVersion: number;
  themeMode?: FieldhouseThemeMode;
  focusLens?: FocusLensId;
  profileOverride?: ScouterProfileOverride;
  frontierOnlyFilter: boolean;
  units: FrontierUnit[];
  contacts: UnitContactEntry[];
  commissionerRecognition?: CommissionerRecognitionState;
  droppedYouthOutreach: DroppedYouthOutreachState;
  renewalBridgingChecklist: ChecklistItem[];
  milestones: DistrictMilestone[];
  roundtable: RoundtableCadenceState;
  districtActivities: DistrictActivityCard[];
  stationJudge?: StationJudgeState;
  troopCampaigns: TroopEventCampaign[];
  fundraiserCalculator?: FundraiserBoxCalculatorState;
  quartermasterDuty?: QuartermasterDutyState;
  fieldSafety?: FieldSafetyState;
  hmsrCamp: HmsrSummerCampState;
  outingCalculator: OutingCalculatorState;
  policies: PolicyReferenceCard[];
  updatedAt: string;
}


