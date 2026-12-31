import {
  DistrictEventCommsAndGatePlan,
  FieldhouseState,
  Frontier44TriageNoteboard,
  Troop377EagleWorkdaySupport,
  Troop377TrailerSafetyReadiness,
  Wave9OperationsState,
  Wave9UnitAdultTrainingAndCadencePlan,
} from '../types';
import { formatMetricCell, resolveUnitMetrics } from './officialUnitMetrics';
import { resolveActiveProfile } from './v220DefaultsAndHelpers';
import { MY_SIX_PORTFOLIO_SPECS } from './wave5FieldSuite';

// ============================================================================
// 0. CLEAN-SLATE DEFAULTS & RESOLVER (ZERO FAKE NUMBERS, ZERO YOUTH PII)
// ============================================================================

export const FRONTIER_44_UNIT_CODES: readonly string[] = [
  'P-101F', 'P-103F', 'P-180F', 'P-307F', 'P-333F', 'P-358B',
  'P-503F', 'P-508F', 'P-510F', 'P-523F', 'P-529B', 'P-543F',
  'P-569F', 'P-575F', 'P-585F', 'P-586F', 'P-595F', 'P-597F',
  'T-101B', 'T-101G', 'T-103B', 'T-104B', 'T-183B', 'T-307F',
  'T-315F', 'T-319B', 'T-358B', 'T-377F', 'T-503F', 'T-503G',
  'T-505B', 'T-508F', 'T-510B', 'T-523F', 'T-529B', 'T-543B',
  'T-543G', 'T-569B', 'T-575B', 'T-585F', 'T-586B', 'T-595B',
  'T-597F', 'T-0022',
] as const;

export const TROOP_377_EAGLE_SUPPORT_LEADS: readonly string[] = [
  'Chad Geist',
  'Ryan Parsons',
  'Jenna Savitsky',
  'Caryn',
  'Lauren Brensinger',
] as const;

export function createEmptyUnitTrainingAndCadencePlan(
  unitId: string
): Wave9UnitAdultTrainingAndCadencePlan {
  return {
    unitId,
    directContactLeadersCount: 0,
    positionTrainedLeadersCount: 0,
    allAdultsSafeguardingCurrent: false,
    unitTrainingChairAdult: '',
    nextTrainingTargetNote: '',
    q1AssessmentLogged: false,
    q2SummerProgramCheck: false,
    q3FallJoinBudgetCheck: false,
    q4RenewalKey3Check: false,
  };
}

export function createEmptyWave9UnitPlansMap(): Record<
  string,
  Wave9UnitAdultTrainingAndCadencePlan
> {
  const out: Record<string, Wave9UnitAdultTrainingAndCadencePlan> = {};
  for (const spec of MY_SIX_PORTFOLIO_SPECS) {
    out[spec.unitId] = createEmptyUnitTrainingAndCadencePlan(spec.unitId);
  }
  return out;
}

export const DEFAULT_FRONTIER_44_TRIAGE: Frontier44TriageNoteboard = {
  priorityUnitCodes: [],
  openCommissionerRecruitsCount: 0,
  districtMembershipRallyNote: '',
  nextDistrictKey3BriefNote: '',
};

export const DEFAULT_DISTRICT_EVENT_COMMS_AND_GATE: DistrictEventCommsAndGatePlan = {
  checkInTableOpenTime: '',
  primaryFrsGmrsChannelNote: '',
  cellDeadZoneBackupNote: '',
  unitsCheckedInCount: 0,
  unitsCheckedOutCleanCount: 0,
  lostPersonProtocolBriefedToStaff: false,
  gateRegistrarAdult: '',
};

export const DEFAULT_TROOP_377_TRAILER_SAFETY: Troop377TrailerSafetyReadiness = {
  paInspectionExpirationMonth: '',
  registrationAndPlateCurrent: false,
  tiresBearingsAndSpareVerified: false,
  lightsBreakawayAndChainsChecked: false,
  fireExtinguisherAndFirstAidInTrailer: false,
  approvedTowDriversNote: '',
  trailerStorageLocationNote: '',
};

export const DEFAULT_TROOP_377_EAGLE_SUPPORT: Troop377EagleWorkdaySupport = {
  activeEagleWorkdaysCount: 0,
  committeeProposalReviewsCount: 0,
  fundraisingAppRulesBriefed: false,
  toolSafetyAdultSupervisorAssigned: false,
  beneficiarySignoffReminderShared: false,
  eagleAdvisorAdultLead: 'Chad Geist',
};

export const DEFAULT_WAVE9_OPERATIONS: Wave9OperationsState = {
  unitTrainingAndCadenceByUnit: createEmptyWave9UnitPlansMap(),
  frontier44Triage: { ...DEFAULT_FRONTIER_44_TRIAGE },
  districtEventCommsAndGate: { ...DEFAULT_DISTRICT_EVENT_COMMS_AND_GATE },
  troop377TrailerSafety: { ...DEFAULT_TROOP_377_TRAILER_SAFETY },
  troop377EagleSupport: { ...DEFAULT_TROOP_377_EAGLE_SUPPORT },
};

export function resolveWave9Operations(
  stateOrRaw?: FieldhouseState | Wave9OperationsState | null
): Wave9OperationsState {
  const raw: Partial<Wave9OperationsState> =
    stateOrRaw && 'units' in stateOrRaw && 'contacts' in stateOrRaw
      ? stateOrRaw.wave9Operations || {}
      : (stateOrRaw as Partial<Wave9OperationsState>) || {};

  const planMap = createEmptyWave9UnitPlansMap();
  const incomingPlans = raw.unitTrainingAndCadenceByUnit || {};
  for (const spec of MY_SIX_PORTFOLIO_SPECS) {
    const item = incomingPlans[spec.unitId];
    if (item) {
      planMap[spec.unitId] = {
        ...planMap[spec.unitId],
        ...item,
        unitId: spec.unitId,
        directContactLeadersCount: Math.max(
          0,
          Number(item.directContactLeadersCount) || 0
        ),
        positionTrainedLeadersCount: Math.max(
          0,
          Number(item.positionTrainedLeadersCount) || 0
        ),
      };
    }
  }

  const rawTriage: Partial<Frontier44TriageNoteboard> = raw.frontier44Triage || {};
  const rawGate: Partial<DistrictEventCommsAndGatePlan> =
    raw.districtEventCommsAndGate || {};
  const rawTrailer: Partial<Troop377TrailerSafetyReadiness> =
    raw.troop377TrailerSafety || {};
  const rawEagle: Partial<Troop377EagleWorkdaySupport> = raw.troop377EagleSupport || {};

  return {
    unitTrainingAndCadenceByUnit: planMap,
    frontier44Triage: {
      priorityUnitCodes: Array.isArray(rawTriage.priorityUnitCodes)
        ? Array.from(
            new Set(rawTriage.priorityUnitCodes.filter((c) => Boolean(c && c.trim())))
          )
        : [],
      openCommissionerRecruitsCount: Math.max(
        0,
        Number(rawTriage.openCommissionerRecruitsCount) || 0
      ),
      districtMembershipRallyNote: rawTriage.districtMembershipRallyNote || '',
      nextDistrictKey3BriefNote: rawTriage.nextDistrictKey3BriefNote || '',
    },
    districtEventCommsAndGate: {
      checkInTableOpenTime: rawGate.checkInTableOpenTime || '',
      primaryFrsGmrsChannelNote: rawGate.primaryFrsGmrsChannelNote || '',
      cellDeadZoneBackupNote: rawGate.cellDeadZoneBackupNote || '',
      unitsCheckedInCount: Math.max(0, Number(rawGate.unitsCheckedInCount) || 0),
      unitsCheckedOutCleanCount: Math.max(
        0,
        Number(rawGate.unitsCheckedOutCleanCount) || 0
      ),
      lostPersonProtocolBriefedToStaff: Boolean(rawGate.lostPersonProtocolBriefedToStaff),
      gateRegistrarAdult: rawGate.gateRegistrarAdult || '',
    },
    troop377TrailerSafety: {
      paInspectionExpirationMonth: rawTrailer.paInspectionExpirationMonth || '',
      registrationAndPlateCurrent: Boolean(rawTrailer.registrationAndPlateCurrent),
      tiresBearingsAndSpareVerified: Boolean(rawTrailer.tiresBearingsAndSpareVerified),
      lightsBreakawayAndChainsChecked: Boolean(
        rawTrailer.lightsBreakawayAndChainsChecked
      ),
      fireExtinguisherAndFirstAidInTrailer: Boolean(
        rawTrailer.fireExtinguisherAndFirstAidInTrailer
      ),
      approvedTowDriversNote: rawTrailer.approvedTowDriversNote || '',
      trailerStorageLocationNote: rawTrailer.trailerStorageLocationNote || '',
    },
    troop377EagleSupport: {
      activeEagleWorkdaysCount: Math.max(
        0,
        Number(rawEagle.activeEagleWorkdaysCount) || 0
      ),
      committeeProposalReviewsCount: Math.max(
        0,
        Number(rawEagle.committeeProposalReviewsCount) || 0
      ),
      fundraisingAppRulesBriefed: Boolean(rawEagle.fundraisingAppRulesBriefed),
      toolSafetyAdultSupervisorAssigned: Boolean(
        rawEagle.toolSafetyAdultSupervisorAssigned
      ),
      beneficiarySignoffReminderShared: Boolean(
        rawEagle.beneficiarySignoffReminderShared
      ),
      eagleAdvisorAdultLead: rawEagle.eagleAdvisorAdultLead || 'Chad Geist',
    },
  };
}

// ============================================================================
// 1. UNIT ADULT POSITION-TRAINED & SAFEGUARDING CURRENCY TRACKER
//    (Strictly excludes confidentialCoachingNote!)
// ============================================================================

export interface UnitAdultTrainingRow {
  unitId: string;
  badgeLabel: string;
  trainingMetricLabel: string;
  plan: Wave9UnitAdultTrainingAndCadencePlan;
  untrainedDirectContactGap: number;
  isFullyTrainedAndSafeguarded: boolean;
}

export interface PortfolioAdultTrainingSummary {
  rows: UnitAdultTrainingRow[];
  fullyTrainedUnitsCount: number;
  safeguardingVerifiedUnitsCount: number;
  totalUntrainedGap: number;
  compactBadge: string;
}

export function evaluatePortfolioAdultTraining(
  state: FieldhouseState
): PortfolioAdultTrainingSummary {
  const w9 = resolveWave9Operations(state);
  const rows: UnitAdultTrainingRow[] = MY_SIX_PORTFOLIO_SPECS.map((spec) => {
    const unit = state.units.find((u) => u.id === spec.unitId);
    const metrics = resolveUnitMetrics(unit);
    const plan = w9.unitTrainingAndCadenceByUnit[spec.unitId];
    const gap = Math.max(
      0,
      plan.directContactLeadersCount - plan.positionTrainedLeadersCount
    );
    const full =
      plan.directContactLeadersCount > 0 &&
      gap === 0 &&
      plan.allAdultsSafeguardingCurrent;
    return {
      unitId: spec.unitId,
      badgeLabel: spec.badgeLabel,
      trainingMetricLabel: formatMetricCell(metrics.training),
      plan,
      untrainedDirectContactGap: gap,
      isFullyTrainedAndSafeguarded: full,
    };
  });

  const fullyTrainedUnitsCount = rows.filter(
    (r) => r.isFullyTrainedAndSafeguarded
  ).length;
  const safeguardingVerifiedUnitsCount = rows.filter(
    (r) => r.plan.allAdultsSafeguardingCurrent
  ).length;
  const totalUntrainedGap = rows.reduce(
    (acc, r) => acc + r.untrainedDirectContactGap,
    0
  );

  return {
    rows,
    fullyTrainedUnitsCount,
    safeguardingVerifiedUnitsCount,
    totalUntrainedGap,
    compactBadge: `100% Trained ${fullyTrainedUnitsCount}/6 • SAFEguarding ${safeguardingVerifiedUnitsCount}/6`,
  };
}

export function buildUnitAdultTrainingBrief(
  state: FieldhouseState,
  unitId?: string | null
): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const summary = evaluatePortfolioAdultTraining(state);
  const targets = unitId ? summary.rows.filter((r) => r.unitId === unitId) : summary.rows;
  const lines: string[] = [
    unitId && targets.length > 0
      ? `ADULT POSITION-TRAINED & SAFEGUARDING CHECK-IN — ${targets[0].badgeLabel.toUpperCase()}`
      : 'FRONTIER 6-UNIT ADULT POSITION-TRAINED & SAFEGUARDING BRIEF',
    `Prepared by: ${profile.name}, Unit Commissioner (${profile.district}, ${profile.council})`,
    '',
  ];
  for (const r of targets) {
    const sg = r.plan.allAdultsSafeguardingCurrent ? 'Current ✓' : 'Verify YPT/SAFEguarding';
    lines.push(
      `• ${r.badgeLabel}: my.scouting Training ${r.trainingMetricLabel} | Direct-Contact Trained: ${r.plan.positionTrainedLeadersCount}/${r.plan.directContactLeadersCount} (${r.untrainedDirectContactGap} gap) | SAFEguarding: ${sg}`
    );
    if (r.plan.unitTrainingChairAdult || r.plan.nextTrainingTargetNote) {
      lines.push(
        `  Unit Training Chair: ${r.plan.unitTrainingChairAdult || 'TBD'} • Next Course Target: ${r.plan.nextTrainingTargetNote || 'my.scouting online modules / BALOO / IOLS'}`
      );
    }
  }
  return lines.join('\n');
}

// ============================================================================
// 2. COMMISSIONER QUARTERLY SERVICE CADENCE (Q1–Q4 BENCHMARKS ACROSS 6 UNITS)
// ============================================================================

export interface QuarterlyCadenceSummary {
  completedCheckpointsCount: number; // Out of 24 (6 units * 4 quarters)
  totalCheckpoints: number;
  completionPct: number;
  unitsAllFourQuartersCount: number;
  compactBadge: string;
}

export function evaluateQuarterlyCommissionerCadence(
  state: FieldhouseState
): QuarterlyCadenceSummary {
  const w9 = resolveWave9Operations(state);
  let completed = 0;
  let allFour = 0;
  for (const spec of MY_SIX_PORTFOLIO_SPECS) {
    const p = w9.unitTrainingAndCadenceByUnit[spec.unitId];
    const c =
      (p.q1AssessmentLogged ? 1 : 0) +
      (p.q2SummerProgramCheck ? 1 : 0) +
      (p.q3FallJoinBudgetCheck ? 1 : 0) +
      (p.q4RenewalKey3Check ? 1 : 0);
    completed += c;
    if (c === 4) allFour += 1;
  }
  const totalCheckpoints = MY_SIX_PORTFOLIO_SPECS.length * 4;
  const completionPct = Math.round((completed / totalCheckpoints) * 100);

  return {
    completedCheckpointsCount: completed,
    totalCheckpoints,
    completionPct,
    unitsAllFourQuartersCount: allFour,
    compactBadge: `${completed}/${totalCheckpoints} Qtr Checkpoints (${completionPct}%)`,
  };
}

export function buildQuarterlyCadenceSummaryText(state: FieldhouseState): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const w9 = resolveWave9Operations(state);
  const ev = evaluateQuarterlyCommissionerCadence(state);
  const lines: string[] = [
    'FRONTIER UNIT COMMISSIONER — QUARTERLY SERVICE CADENCE SUMMARY',
    `Commissioner: ${profile.name} (#${profile.bsaId}) • ${profile.district}, ${profile.council}`,
    `Quarterly Progress: ${ev.completedCheckpointsCount}/${ev.totalCheckpoints} (${ev.completionPct}%) • ${ev.unitsAllFourQuartersCount}/6 Units All 4 Quarters`,
    '',
  ];
  for (const spec of MY_SIX_PORTFOLIO_SPECS) {
    const p = w9.unitTrainingAndCadenceByUnit[spec.unitId];
    const q1 = p.q1AssessmentLogged ? 'Q1 ✓' : 'Q1 ·';
    const q2 = p.q2SummerProgramCheck ? 'Q2 ✓' : 'Q2 ·';
    const q3 = p.q3FallJoinBudgetCheck ? 'Q3 ✓' : 'Q3 ·';
    const q4 = p.q4RenewalKey3Check ? 'Q4 ✓' : 'Q4 ·';
    lines.push(`• ${spec.badgeLabel}: ${q1} | ${q2} | ${q3} | ${q4}`);
  }
  return lines.join('\n');
}

// ============================================================================
// 3. FRONTIER 44-UNIT DISTRICT TRIAGE & COMMISSIONER RECRUITING NOTEBOARD
// ============================================================================

export interface Frontier44TriageEvaluation {
  priorityUnitsCount: number;
  openRecruitsCount: number;
  compactBadge: string;
}

export function evaluateFrontier44Triage(
  state: FieldhouseState
): Frontier44TriageEvaluation {
  const t = resolveWave9Operations(state).frontier44Triage;
  return {
    priorityUnitsCount: t.priorityUnitCodes.length,
    openRecruitsCount: t.openCommissionerRecruitsCount,
    compactBadge: `${t.priorityUnitCodes.length} Priority Unit(s) • ${t.openCommissionerRecruitsCount} UC Recruit Target(s)`,
  };
}

export function buildFrontier44TriageText(state: FieldhouseState): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const t = resolveWave9Operations(state).frontier44Triage;
  return [
    'FRONTIER DISTRICT (05) — 44-UNIT COVERAGE & TRIAGE BRIEF',
    `Prepared with: Andy Rimby (District Commissioner) • Abby Wertman (Frontier DE) • ${profile.name}`,
    `Priority Support Units Flagged (${t.priorityUnitCodes.length}): ${t.priorityUnitCodes.length > 0 ? t.priorityUnitCodes.join(', ') : 'None flagged'}`,
    `Unit Commissioner Recruiting Goal: ${t.openCommissionerRecruitsCount} prospective UC(s)`,
    t.districtMembershipRallyNote.trim()
      ? `District Membership & Program Note: ${t.districtMembershipRallyNote.trim()}`
      : 'District Membership & Program Note: Coordinate unit support across all 18 Packs and 26 Troops/0022.',
    t.nextDistrictKey3BriefNote.trim()
      ? `Next District Key-3 Agenda Item: ${t.nextDistrictKey3BriefNote.trim()}`
      : '',
  ]
    .filter(Boolean)
    .join('\n');
}

// ============================================================================
// 4. DISTRICT EVENT CHECK-IN GATE, RADIO/CELL COMMS & LOST-PERSON PROTOCOL
// ============================================================================

export interface DistrictEventGateEvaluation {
  unitsStillOnCourse: number;
  isGateAndCommsCleared: boolean;
  compactBadge: string;
}

export function evaluateDistrictEventCommsAndGate(
  state: FieldhouseState
): DistrictEventGateEvaluation {
  const g = resolveWave9Operations(state).districtEventCommsAndGate;
  const unitsStillOnCourse = Math.max(
    0,
    g.unitsCheckedInCount - g.unitsCheckedOutCleanCount
  );
  const isGateAndCommsCleared =
    Boolean(g.primaryFrsGmrsChannelNote.trim()) &&
    g.lostPersonProtocolBriefedToStaff &&
    Boolean(g.gateRegistrarAdult.trim());

  return {
    unitsStillOnCourse,
    isGateAndCommsCleared,
    compactBadge:
      g.unitsCheckedInCount > 0
        ? `In ${g.unitsCheckedInCount} • Out ${g.unitsCheckedOutCleanCount} (${unitsStillOnCourse} Active)`
        : isGateAndCommsCleared
          ? 'Gate & Radio Protocol Ready ✓'
          : 'Set Radio Channel & Gate Lead',
  };
}

export function buildDistrictEventGateBriefText(state: FieldhouseState): string {
  const g = resolveWave9Operations(state).districtEventCommsAndGate;
  const ev = evaluateDistrictEventCommsAndGate(state);
  return [
    'FRONTIER DISTRICT EVENT — HQ GATE CHECK-IN, RADIO COMMS & LOST-PERSON PROTOCOL',
    `HQ Check-In Open: ${g.checkInTableOpenTime || '7:30 AM'} • Gate Registrar: ${g.gateRegistrarAdult || 'TBD'}`,
    `Primary Staff Radio / Comms: ${g.primaryFrsGmrsChannelNote || 'FRS/GMRS Ch. TBD'}`,
    `Cell Dead-Zone / Runner Backup: ${g.cellDeadZoneBackupNote || 'Station Mayor runner to HQ cabin'}`,
    `• Units Checked In: ${g.unitsCheckedInCount} | Checked Out Clean (LNT Verified): ${g.unitsCheckedOutCleanCount} | Still On Course: ${ev.unitsStillOnCourse}`,
    `• Lost-Participant & Missing-Buddy Stop-Course Protocol Briefed to Staff: ${g.lostPersonProtocolBriefedToStaff ? 'Briefed ✓' : 'REQUIRED BEFORE START'}`,
  ].join('\n');
}

// ============================================================================
// 5. TROOP 377F EQUIPMENT TRAILER, HITCH & ANNUAL INSPECTION READINESS
// ============================================================================

export interface Troop377TrailerEvaluation {
  checksPassedCount: number;
  isRoadReady: boolean;
  compactBadge: string;
}

export function evaluateTroop377TrailerSafety(
  state: FieldhouseState
): Troop377TrailerEvaluation {
  const t = resolveWave9Operations(state).troop377TrailerSafety;
  const checksPassedCount =
    (t.registrationAndPlateCurrent ? 1 : 0) +
    (t.tiresBearingsAndSpareVerified ? 1 : 0) +
    (t.lightsBreakawayAndChainsChecked ? 1 : 0) +
    (t.fireExtinguisherAndFirstAidInTrailer ? 1 : 0);
  const isRoadReady = checksPassedCount === 4;

  return {
    checksPassedCount,
    isRoadReady,
    compactBadge: isRoadReady
      ? 'Trailer Road-Ready ✓'
      : `Trailer ${checksPassedCount}/4 Checks`,
  };
}

export function buildTroop377TrailerSafetyText(state: FieldhouseState): string {
  const t = resolveWave9Operations(state).troop377TrailerSafety;
  return [
    'TROOP 377F EQUIPMENT TRAILER & TOW-VEHICLE PRE-TRIP SAFETY CHECKLIST',
    `PA Inspection / Sticker Expiration: ${t.paInspectionExpirationMonth || 'Verify Sticker'} • Storage Spot: ${t.trailerStorageLocationNote || 'Chartered Org Lot'}`,
    `Approved Adult Tow Drivers: ${t.approvedTowDriversNote || 'Verify tow-vehicle insurance & hitch rating'}`,
    `• Registration Card & License Plate Current: ${t.registrationAndPlateCurrent ? 'Verified ✓' : 'Check'}`,
    `• Tire PSI, Wheel Bearings, Tongue Jack & Spare Tire: ${t.tiresBearingsAndSpareVerified ? 'Verified ✓' : 'Check'}`,
    `• Brake/Turn Lights, Crossed Safety Chains & Breakaway Pin: ${t.lightsBreakawayAndChainsChecked ? 'Verified ✓' : 'Check'}`,
    `• Fire Extinguisher, Wheel Chocks & First-Aid Kit Aboard: ${t.fireExtinguisherAndFirstAidInTrailer ? 'Verified ✓' : 'Check'}`,
    'GTSS Tow Reminder: Never allow any passenger in a towed trailer, truck bed, or cargo bay, and distribute heavy patrol boxes low and forward of the axle.',
  ].join('\n');
}

// ============================================================================
// 6. TROOP 377F EAGLE SERVICE WORKDAY COMMITTEE & TOOL-SAFETY SUPPORT
//    (Aggregate project counts only — strictly zero youth names/PII!)
// ============================================================================

export interface Troop377EagleSupportEvaluation {
  isWorkdaySafetyReady: boolean;
  compactBadge: string;
}

export function evaluateTroop377EagleSupport(
  state: FieldhouseState
): Troop377EagleSupportEvaluation {
  const e = resolveWave9Operations(state).troop377EagleSupport;
  const isWorkdaySafetyReady =
    e.activeEagleWorkdaysCount > 0 &&
    e.fundraisingAppRulesBriefed &&
    e.toolSafetyAdultSupervisorAssigned &&
    e.beneficiarySignoffReminderShared;

  return {
    isWorkdaySafetyReady,
    compactBadge:
      e.activeEagleWorkdaysCount === 0
        ? '0 Active Eagle Workdays'
        : isWorkdaySafetyReady
          ? `${e.activeEagleWorkdaysCount} Workday(s) • GTSS Ready ✓`
          : `${e.activeEagleWorkdaysCount} Workday(s) • Verify GTSS/Forms`,
  };
}

export function buildTroop377EagleSupportText(state: FieldhouseState): string {
  const e = resolveWave9Operations(state).troop377EagleSupport;
  return [
    'TROOP 377F EAGLE SERVICE PROJECT WORKDAY & COMMITTEE SUPPORT SUMMARY',
    `Adult Eagle Project Coach / ASM Lead: ${e.eagleAdvisorAdultLead} (Aggregate project counts only — zero youth PII)`,
    `• Active Eagle Service Workdays in Planning/Execution: ${e.activeEagleWorkdaysCount}`,
    `• Committee Proposal Reviews Completed This Year: ${e.committeeProposalReviewsCount}`,
    `• Eagle Project Fundraising Application Rules Briefed (GTA 9.0.2.10): ${e.fundraisingAppRulesBriefed ? 'Briefed ✓' : 'Pending'}`,
    `• Two-Deep Adult Coverage & Age-Graded Power Tool Supervisor Assigned: ${e.toolSafetyAdultSupervisorAssigned ? 'Assigned ✓' : 'Pending'}`,
    `• Beneficiary & Unit Leader Final Sign-Off Sequence Reviewed: ${e.beneficiarySignoffReminderShared ? 'Reviewed ✓' : 'Pending'}`,
  ].join('\n');
}

// ============================================================================
// 7. 2027 TRANSPORTATION, PARADE FLOATS, HIGH-ADVENTURE & INCIDENT REFEREE
// ============================================================================

export interface TravelAndTrek2027Ruling {
  id: string;
  shortTitle: string;
  categoryLabel: string;
  verdictBadge: string;
  rulingSummary: string;
  citation: string;
  leaderShareText: string;
}

export const TRAVEL_AND_TREK_2027_RULINGS: readonly TravelAndTrek2027Ruling[] = [
  {
    id: 'motor-vehicle-and-15-passenger-van-rules',
    shortTitle: 'Vehicles, Vans & Driving Hours',
    categoryLabel: 'GTSS Transportation Rules',
    verdictBadge: 'SEATBELTS FOR ALL • MAX 10-HR DRIVE DAY',
    rulingSummary:
      'Every passenger must have a dedicated factory seatbelt (zero truck-bed or cargo-area riders), drivers must be licensed adults 18+ with statutory insurance, driving time is capped at a maximum of 10 hours in any 24-hour period with frequent rest stops, and 15-passenger vans manufactured before 2005 are prohibited.',
    citation: 'Early 2027 Guide to Safe Scouting — Transportation',
    leaderShareText:
      'GTSS Driving Rule: Dedicated seatbelt for every person, zero 1-on-1 adult/youth in vehicles (except parent + own child), max 10 driving hours per 24-hr day, and pre-2005 15-passenger vans are prohibited.',
  },
  {
    id: 'parade-floats-hayrides-and-trailers',
    shortTitle: 'Parade Floats & Hayrides',
    categoryLabel: 'Community Parades & Special Events',
    verdictBadge: 'PARADE WALKING PREFERRED • STRICT GUARDRAILS',
    rulingSummary:
      'Riding in truck beds or trailers on public roadways is prohibited; narrow exception applies only to official slow-speed community parade floats or off-road hayrides when equipped with secure perimeter railings/hay bales, adult spotters walking alongside, and zero passengers during transit to or from the parade staging area.',
    citation: 'Guide to Safe Scouting — Parade Floats and Hayrides',
    leaderShareText:
      'GTSS Parade Rule: Zero passengers on floats or trailers while traveling to/from the staging lot; during the parade itself, floats must have secure perimeter barriers and adult walking spotters.',
  },
  {
    id: 'wilderness-first-aid-and-high-adventure',
    shortTitle: 'Wilderness First Aid (WFA) & CPR',
    categoryLabel: 'Backcountry & Remote Treks',
    verdictBadge: '16-HR WFA + CPR WHEN EMS > 30 MIN AWAY',
    rulingSummary:
      'For all high-adventure treks and backcountry campouts where emergency medical services (EMS) response exceeds 30–60 minutes, at least one (and strongly recommended two) participating leaders must hold current 16-hour Wilderness First Aid (WFA) and adult CPR/AED certification.',
    citation: 'Guide to Safe Scouting — Medical Information & Wilderness First Aid',
    leaderShareText:
      'GTSS Backcountry Medical Rule: Carry current 16-hour Wilderness First Aid (WFA) + CPR/AED trained leadership whenever camping or hiking more than 30 minutes from definitive EMS care.',
  },
  {
    id: 'winter-camping-cold-weather-gtss',
    shortTitle: 'Winter Camping & Cub Restrictions',
    categoryLabel: 'Cold-Weather & Klondike Operations',
    verdictBadge: 'NO CUB TENTING IN WINTER FREEZE • NO HEATERS',
    rulingSummary:
      'Scouts BSA patrols may winter-tent with cold-rated sleeping systems, insulated pads, dry change-before-bed clothing, and active warming shelters. Cub Scouts camp overnight only in fair/mild seasons on council-approved BALOO sites (or heated cabins for approved winter family events), and fuel-burning tent heaters are universally banned.',
    citation: 'Guide to Safe Scouting — Winter Activities & Age-Appropriate Camping',
    leaderShareText:
      'GTSS Winter Rule: Zero fuel-burning heaters inside any tent; Scouts BSA winter campouts require insulated pads, dry sleep layers, and warming plans, while Cub Scouts use heated cabins in winter conditions.',
  },
  {
    id: 'incident-reporting-and-near-miss-rules',
    shortTitle: 'Incident & Near-Miss Reporting',
    categoryLabel: 'SAFEguarding & Council Escalation',
    verdictBadge: 'YPT IMMEDIATELY TO SE • INJURIES VIA INCIDENT TOOL',
    rulingSummary:
      'Any suspected abuse or Youth Protection / SAFEguarding violation must be reported immediately to local law enforcement/child protective services (per PA mandated-reporter law) AND the Hawk Mountain Council Scout Executive. Medical injuries requiring clinician care or significant near-misses must be logged promptly via the Scouting America Incident Reporting Tool.',
    citation: 'Guide to Safe Scouting — Incident Reporting & Barriers to Abuse',
    leaderShareText:
      'Incident Escalation Rule: Report any Youth Protection concern immediately to PA authorities + the Scout Executive; log medical injuries beyond basic first aid and near-misses to Hawk Mountain Council promptly.',
  },
];

export function getTravelAndTrek2027Ruling(topicId: string): TravelAndTrek2027Ruling {
  return (
    TRAVEL_AND_TREK_2027_RULINGS.find((r) => r.id === topicId) ||
    TRAVEL_AND_TREK_2027_RULINGS[0]
  );
}
