import {
  DcHuddleActionItem,
  DistrictEventAfterActionPlaybook,
  FieldhouseState,
  Troop377CampoutCommissarySafety,
  Troop377ServiceProjectEntry,
  UnitRecognitionCadenceStatus,
  Wave7OperationsState,
  Wave7UnitAdvancementAndCharterPlan,
} from '../types';
import { formatMetricCell, resolveUnitMetrics } from './officialUnitMetrics';
import { resolveActiveProfile } from './v220DefaultsAndHelpers';
import { DEFAULT_ROUNDTABLE_LOCATION } from './wave1OnboardingSuite';
import { MY_SIX_PORTFOLIO_SPECS } from './wave5FieldSuite';

// ============================================================================
// 0. CLEAN-SLATE DEFAULTS & RESOLVER (ZERO FAKE NUMBERS, ZERO YOUTH PII)
// ============================================================================

export const RECOGNITION_CADENCE_OPTIONS: readonly UnitRecognitionCadenceStatus[] = [
  'Unset',
  'Ad-Hoc',
  'Monthly Pack / Quarterly CoH',
  'Immediate + Ceremonial',
] as const;

export const DC_HUDDLE_OWNERS: readonly string[] = [
  'Chad Geist',
  'Andy Rimby',
  'Abby Wertman',
  'UC Staff',
] as const;

export const DC_HUDDLE_UNIT_TARGETS: readonly string[] = [
  'All Frontier',
  'P-307F',
  'P-333F',
  'P-358B',
  'T-358B',
  'P-585F',
  'T-585F',
] as const;

export const TROOP_377_SERVICE_LEADS: readonly string[] = [
  'Chad Geist',
  'Jenna Savitsky',
  'Caryn',
  'Lauren Brensinger',
  'Ryan Parsons',
] as const;

export function createEmptyUnitAdvancementAndCharterPlan(
  unitId: string
): Wave7UnitAdvancementAndCharterPlan {
  return {
    unitId,
    scoutbookPlusSynced: false,
    recognitionCadenceStatus: 'Unset',
    nextCelebrationDate: '',
    advancementChairAdult: '',
    youthLeadershipOrDenChiefActive: false,
    annualReportPresentedToCharter: false,
    facilityWalkthroughVerified: false,
    serviceOrScoutSundayDate: '',
    charterPartnerGratitudeNote: '',
  };
}

export function createEmptyWave7UnitPlansMap(): Record<
  string,
  Wave7UnitAdvancementAndCharterPlan
> {
  const out: Record<string, Wave7UnitAdvancementAndCharterPlan> = {};
  for (const spec of MY_SIX_PORTFOLIO_SPECS) {
    out[spec.unitId] = createEmptyUnitAdvancementAndCharterPlan(spec.unitId);
  }
  return out;
}

export const DEFAULT_DISTRICT_EVENT_AFTER_ACTION: DistrictEventAfterActionPlaybook = {
  eventTitle: '',
  participatingPatrolsOrDensCount: 0,
  registeredAdultVolunteersCount: 0,
  whatWorkedBestNote: '',
  fixForNextYearNote: '',
  gearAndConsumablesRestockNote: '',
  thankYouNotesSent: false,
};

export const DEFAULT_TROOP_377_COMMISSARY_SAFETY: Troop377CampoutCommissarySafety = {
  activePatrolMenusCount: 0,
  menusAndDutyRostersVerifiedCount: 0,
  allergyAndDietaryControlsConfirmed: false,
  adultLiquidFuelSupervisionVerified: false,
  bearBagOrCritterLockConfirmed: false,
  waterAndFuelReservesNote: '',
  grubmasterAdultAdvisor: '',
};

export const DEFAULT_WAVE7_OPERATIONS: Wave7OperationsState = {
  unitAdvancementAndCharterByUnit: createEmptyWave7UnitPlansMap(),
  dcHuddleActions: [],
  dcCouncilSyncWinsNote: '',
  dcCalendarHeadsUpNote: '',
  districtEventAfterAction: { ...DEFAULT_DISTRICT_EVENT_AFTER_ACTION },
  troop377ServiceProjects: [],
  troop377CommissarySafety: { ...DEFAULT_TROOP_377_COMMISSARY_SAFETY },
};

export function resolveWave7Operations(
  stateOrRaw?: FieldhouseState | Wave7OperationsState | null
): Wave7OperationsState {
  const raw: Partial<Wave7OperationsState> =
    stateOrRaw && 'units' in stateOrRaw && 'contacts' in stateOrRaw
      ? stateOrRaw.wave7Operations || {}
      : (stateOrRaw as Partial<Wave7OperationsState>) || {};

  const mergedByUnit = createEmptyWave7UnitPlansMap();
  const incomingMap = raw.unitAdvancementAndCharterByUnit || {};
  for (const spec of MY_SIX_PORTFOLIO_SPECS) {
    const item = incomingMap[spec.unitId];
    if (item) {
      mergedByUnit[spec.unitId] = {
        ...mergedByUnit[spec.unitId],
        ...item,
        unitId: spec.unitId,
        recognitionCadenceStatus: RECOGNITION_CADENCE_OPTIONS.includes(
          item.recognitionCadenceStatus as UnitRecognitionCadenceStatus
        )
          ? (item.recognitionCadenceStatus as UnitRecognitionCadenceStatus)
          : 'Unset',
      };
    }
  }

  const actions = Array.isArray(raw.dcHuddleActions)
    ? raw.dcHuddleActions.map((a) => ({
        id: a.id || `dch-${Date.now()}`,
        owner: a.owner || 'Chad Geist',
        targetUnitCode: a.targetUnitCode || 'All Frontier',
        topicSummary: a.topicSummary || '',
        dueDate: a.dueDate || '',
        resolved: Boolean(a.resolved),
        updatedAt: a.updatedAt || '',
      }))
    : [];

  const projects = Array.isArray(raw.troop377ServiceProjects)
    ? raw.troop377ServiceProjects.map((p) => ({
        id: p.id || `svc-${Date.now()}`,
        projectTitle: p.projectTitle || '',
        serviceDate: p.serviceDate || '',
        beneficiaryOrg: p.beneficiaryOrg || '',
        youthCount: Math.max(0, Number(p.youthCount) || 0),
        adultCount: Math.max(0, Number(p.adultCount) || 0),
        hoursPerPerson: Math.max(0, Number(p.hoursPerPerson) || 0),
        isConservation: Boolean(p.isConservation),
        adultLead: p.adultLead || 'Chad Geist',
        loggedInScoutbookPlus: Boolean(p.loggedInScoutbookPlus),
        updatedAt: p.updatedAt || '',
      }))
    : [];

  const rawAar: Partial<DistrictEventAfterActionPlaybook> = raw.districtEventAfterAction || {};
  const rawComm: Partial<Troop377CampoutCommissarySafety> = raw.troop377CommissarySafety || {};

  return {
    unitAdvancementAndCharterByUnit: mergedByUnit,
    dcHuddleActions: actions,
    dcCouncilSyncWinsNote: raw.dcCouncilSyncWinsNote || '',
    dcCalendarHeadsUpNote: raw.dcCalendarHeadsUpNote || '',
    districtEventAfterAction: {
      eventTitle: rawAar.eventTitle || '',
      participatingPatrolsOrDensCount: Math.max(
        0,
        Number(rawAar.participatingPatrolsOrDensCount) || 0
      ),
      registeredAdultVolunteersCount: Math.max(
        0,
        Number(rawAar.registeredAdultVolunteersCount) || 0
      ),
      whatWorkedBestNote: rawAar.whatWorkedBestNote || '',
      fixForNextYearNote: rawAar.fixForNextYearNote || '',
      gearAndConsumablesRestockNote: rawAar.gearAndConsumablesRestockNote || '',
      thankYouNotesSent: Boolean(rawAar.thankYouNotesSent),
    },
    troop377ServiceProjects: projects,
    troop377CommissarySafety: {
      activePatrolMenusCount: Math.max(0, Number(rawComm.activePatrolMenusCount) || 0),
      menusAndDutyRostersVerifiedCount: Math.max(
        0,
        Number(rawComm.menusAndDutyRostersVerifiedCount) || 0
      ),
      allergyAndDietaryControlsConfirmed: Boolean(rawComm.allergyAndDietaryControlsConfirmed),
      adultLiquidFuelSupervisionVerified: Boolean(rawComm.adultLiquidFuelSupervisionVerified),
      bearBagOrCritterLockConfirmed: Boolean(rawComm.bearBagOrCritterLockConfirmed),
      waterAndFuelReservesNote: rawComm.waterAndFuelReservesNote || '',
      grubmasterAdultAdvisor: rawComm.grubmasterAdultAdvisor || '',
    },
  };
}

// ============================================================================
// 1. UNIT ADVANCEMENT, SCOUTBOOK PLUS & RECOGNITION RHYTHM
//    (Strictly excludes confidentialCoachingNote & youth PII!)
// ============================================================================

export interface UnitAdvancementRhythmRow {
  unitId: string;
  badgeLabel: string;
  program: 'Pack' | 'Troop';
  advancementMetricLabel: string;
  plan: Wave7UnitAdvancementAndCharterPlan;
  isAdvancementRhythmHealthy: boolean;
}

export interface PortfolioAdvancementSummary {
  rows: UnitAdvancementRhythmRow[];
  scoutbookSyncedCount: number;
  youthLeadershipActiveCount: number;
  healthyRhythmCount: number;
  compactBadge: string;
}

export function evaluatePortfolioAdvancementRhythm(
  state: FieldhouseState
): PortfolioAdvancementSummary {
  const w7 = resolveWave7Operations(state);
  const rows: UnitAdvancementRhythmRow[] = MY_SIX_PORTFOLIO_SPECS.map((spec) => {
    const unit = state.units.find((u) => u.id === spec.unitId);
    const metrics = resolveUnitMetrics(unit);
    const plan = w7.unitAdvancementAndCharterByUnit[spec.unitId];
    const healthy =
      plan.scoutbookPlusSynced &&
      (plan.recognitionCadenceStatus === 'Monthly Pack / Quarterly CoH' ||
        plan.recognitionCadenceStatus === 'Immediate + Ceremonial');

    return {
      unitId: spec.unitId,
      badgeLabel: spec.badgeLabel,
      program: spec.program,
      advancementMetricLabel: formatMetricCell(metrics.advancementsLeadership),
      plan,
      isAdvancementRhythmHealthy: healthy,
    };
  });

  const scoutbookSyncedCount = rows.filter((r) => r.plan.scoutbookPlusSynced).length;
  const youthLeadershipActiveCount = rows.filter(
    (r) => r.plan.youthLeadershipOrDenChiefActive
  ).length;
  const healthyRhythmCount = rows.filter((r) => r.isAdvancementRhythmHealthy).length;

  return {
    rows,
    scoutbookSyncedCount,
    youthLeadershipActiveCount,
    healthyRhythmCount,
    compactBadge: `Scoutbook+ ${scoutbookSyncedCount}/6 • Youth Led ${youthLeadershipActiveCount}/6`,
  };
}

export function buildUnitAdvancementCoachingBrief(
  state: FieldhouseState,
  unitId?: string | null
): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const summary = evaluatePortfolioAdvancementRhythm(state);
  const targets = unitId ? summary.rows.filter((r) => r.unitId === unitId) : summary.rows;

  const lines: string[] = [];
  if (unitId && targets.length > 0) {
    lines.push(
      `ADVANCEMENT, SCOUTBOOK PLUS & YOUTH LEADERSHIP CHECK-IN — ${targets[0].badgeLabel.toUpperCase()}`
    );
  } else {
    lines.push('FRONTIER 6-UNIT ADVANCEMENT & RECOGNITION RHYTHM BRIEF');
  }
  lines.push(
    `Prepared by: ${profile.name}, Unit Commissioner (${profile.district}, ${profile.council})`
  );
  lines.push('');

  for (const r of targets) {
    const sb = r.plan.scoutbookPlusSynced ? 'Current ✓' : 'Needs Sync';
    const ylLabel =
      r.program === 'Pack'
        ? r.plan.youthLeadershipOrDenChiefActive
          ? 'Den Chiefs Active ✓'
          : 'Den Chief Opportunity'
        : r.plan.youthLeadershipOrDenChiefActive
          ? 'PLC / ILST Active ✓'
          : 'Schedule PLC / ILST';
    lines.push(
      `• ${r.badgeLabel}: my.scouting Adv/Leadership ${r.advancementMetricLabel} | Scoutbook+ ${sb} | Cadence: ${r.plan.recognitionCadenceStatus} | ${ylLabel}`
    );
    if (r.plan.nextCelebrationDate || r.plan.advancementChairAdult) {
      lines.push(
        `  Next Recognition Event: ${r.plan.nextCelebrationDate || 'Date TBD'} • Advancement Lead: ${r.plan.advancementChairAdult || 'TBD'}`
      );
    }
  }

  lines.push('');
  lines.push(
    '2027 Advancement Reminder: Per Guide to Advancement 7.0.4.3 & 4.0.0.1, Scouts underway on a rank before Jan 1, 2027 may finish under prior requirements, while new rank starts use the updated 2027 requirements.'
  );
  return lines.join('\n');
}

// ============================================================================
// 2. CHARTERED ORGANIZATION ANNUAL RELATIONSHIP & SCOUTING SUNDAY PLAN
//    (Strictly excludes confidentialCoachingNote!)
// ============================================================================

export interface UnitCharterStewardshipRow {
  unitId: string;
  badgeLabel: string;
  charteredOrgLabel: string;
  corNameLabel: string;
  plan: Wave7UnitAdvancementAndCharterPlan;
  isCharterPartnerReady: boolean;
}

export interface PortfolioCharterStewardshipSummary {
  rows: UnitCharterStewardshipRow[];
  annualReportsSharedCount: number;
  facilitiesVerifiedCount: number;
  charterPartnerReadyCount: number;
  compactBadge: string;
}

export function evaluatePortfolioCharterStewardship(
  state: FieldhouseState
): PortfolioCharterStewardshipSummary {
  const w7 = resolveWave7Operations(state);
  const rows: UnitCharterStewardshipRow[] = MY_SIX_PORTFOLIO_SPECS.map((spec) => {
    const unit = state.units.find((u) => u.id === spec.unitId);
    const plan = w7.unitAdvancementAndCharterByUnit[spec.unitId];
    const ready = plan.annualReportPresentedToCharter && plan.facilityWalkthroughVerified;

    return {
      unitId: spec.unitId,
      badgeLabel: spec.badgeLabel,
      charteredOrgLabel: unit?.charteredOrg?.trim() || 'Charter Partner Unset',
      corNameLabel: unit?.corName?.trim() || 'COR Unset',
      plan,
      isCharterPartnerReady: ready,
    };
  });

  const annualReportsSharedCount = rows.filter(
    (r) => r.plan.annualReportPresentedToCharter
  ).length;
  const facilitiesVerifiedCount = rows.filter(
    (r) => r.plan.facilityWalkthroughVerified
  ).length;
  const charterPartnerReadyCount = rows.filter((r) => r.isCharterPartnerReady).length;

  return {
    rows,
    annualReportsSharedCount,
    facilitiesVerifiedCount,
    charterPartnerReadyCount,
    compactBadge: `Charter Reports ${annualReportsSharedCount}/6 • Spaces ${facilitiesVerifiedCount}/6`,
  };
}

export function buildCharterPartnerStewardshipSummaryText(state: FieldhouseState): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const summary = evaluatePortfolioCharterStewardship(state);
  const lines: string[] = [
    'FRONTIER 6-UNIT CHARTERED ORGANIZATION & COR STEWARDSHIP SUMMARY',
    `Unit Commissioner: ${profile.name} (${profile.district}, ${profile.council})`,
    `Progress: ${summary.annualReportsSharedCount}/6 Annual Unit Reports Shared • ${summary.facilitiesVerifiedCount}/6 Meeting Space Walkthroughs Verified`,
    '',
  ];

  for (const r of summary.rows) {
    const rpt = r.plan.annualReportPresentedToCharter ? 'Shared ✓' : 'Pending';
    const fac = r.plan.facilityWalkthroughVerified ? 'Verified ✓' : 'Pending';
    const svc = r.plan.serviceOrScoutSundayDate
      ? ` | Service / Scout Sunday: ${r.plan.serviceOrScoutSundayDate}`
      : '';
    lines.push(
      `• ${r.badgeLabel} (${r.charteredOrgLabel} • COR: ${r.corNameLabel}): Annual Report ${rpt} | Facility Check ${fac}${svc}`
    );
    if (r.plan.charterPartnerGratitudeNote) {
      lines.push(`  Stewardship Note: ${r.plan.charterPartnerGratitudeNote}`);
    }
  }
  return lines.join('\n');
}

// ============================================================================
// 3. 6:15 PM DISTRICT COMMISSIONER HUDDLE ACTION & ESCALATION TRACKER
//    (Strictly excludes unit confidentialCoachingNote & youth PII!)
// ============================================================================

export interface DcHuddleEvaluation {
  totalActions: number;
  openActionsCount: number;
  resolvedActionsCount: number;
  compactBadge: string;
}

export function evaluateDcHuddleActions(state: FieldhouseState): DcHuddleEvaluation {
  const w7 = resolveWave7Operations(state);
  const totalActions = w7.dcHuddleActions.length;
  const openActionsCount = w7.dcHuddleActions.filter((a) => !a.resolved).length;
  const resolvedActionsCount = totalActions - openActionsCount;
  const compactBadge =
    totalActions === 0
      ? '0 Huddle Actions'
      : openActionsCount === 0
        ? `All ${totalActions} Resolved ✓`
        : `${openActionsCount} Open • ${resolvedActionsCount} Done`;

  return {
    totalActions,
    openActionsCount,
    resolvedActionsCount,
    compactBadge,
  };
}

export function buildDcHuddleActionSummaryText(state: FieldhouseState): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const w7 = resolveWave7Operations(state);
  const ev = evaluateDcHuddleActions(state);
  const venue = state.roundtable.location?.trim() || DEFAULT_ROUNDTABLE_LOCATION;
  const lines: string[] = [
    'FRONTIER DISTRICT — 6:15 PM COMMISSIONER HUDDLE ACTION SUMMARY',
    `Session: ${state.roundtable.nextMeetingDate || '2nd Wednesday'} • 6:15 PM DC Huddle (${venue})`,
    `Staff: Andy Rimby (District/RT Commissioner) • Abby Wertman (Frontier DE) • ${profile.name}`,
    `Status: ${ev.openActionsCount} Open Action(s) • ${ev.resolvedActionsCount} Completed`,
    '',
  ];

  if (w7.dcCouncilSyncWinsNote.trim()) {
    lines.push(`Roster & my.scouting Sync Notes: ${w7.dcCouncilSyncWinsNote.trim()}`);
  }
  if (w7.dcCalendarHeadsUpNote.trim()) {
    lines.push(`Upcoming Frontier Calendar Heads-Up: ${w7.dcCalendarHeadsUpNote.trim()}`);
  }
  if (w7.dcCouncilSyncWinsNote.trim() || w7.dcCalendarHeadsUpNote.trim()) {
    lines.push('');
  }

  if (w7.dcHuddleActions.length === 0) {
    lines.push('• No open commissioner huddle escalations logged yet.');
  } else {
    for (const a of w7.dcHuddleActions) {
      const box = a.resolved ? '[x]' : '[ ]';
      const due = a.dueDate ? ` (Due ${a.dueDate})` : '';
      lines.push(`${box} [${a.targetUnitCode}] ${a.owner}: ${a.topicSummary}${due}`);
    }
  }
  return lines.join('\n');
}

// ============================================================================
// 4. DISTRICT EVENT POST-ACTION RETROSPECTIVE & NEXT-YEAR PLAYBOOK
// ============================================================================

export interface DistrictEventAfterActionEvaluation {
  isPlaybookComplete: boolean;
  compactBadge: string;
}

export function evaluateDistrictEventAfterAction(
  state: FieldhouseState
): DistrictEventAfterActionEvaluation {
  const aar = resolveWave7Operations(state).districtEventAfterAction;
  const complete =
    Boolean(aar.eventTitle.trim()) &&
    Boolean(aar.whatWorkedBestNote.trim()) &&
    Boolean(aar.fixForNextYearNote.trim()) &&
    aar.thankYouNotesSent;

  const compactBadge = !aar.eventTitle.trim()
    ? 'No Event AAR Set'
    : complete
      ? `${aar.participatingPatrolsOrDensCount} Patrols/Dens • AAR Complete ✓`
      : `${aar.participatingPatrolsOrDensCount} Patrols/Dens • AAR Drafting`;

  return {
    isPlaybookComplete: complete,
    compactBadge,
  };
}

export function buildDistrictEventAfterActionText(state: FieldhouseState): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const aar = resolveWave7Operations(state).districtEventAfterAction;
  const title = aar.eventTitle.trim() || 'Frontier District Event';
  return [
    `FRONTIER DISTRICT EVENT AFTER-ACTION PLAYBOOK — ${title.toUpperCase()}`,
    `Activities Lead: ${profile.name} (${profile.district}, ${profile.council})`,
    `Turnout (Aggregate Counts Only): ${aar.participatingPatrolsOrDensCount} Patrols/Dens • ${aar.registeredAdultVolunteersCount} Registered Adult Staff`,
    `Host & Volunteer Thank-Yous Sent: ${aar.thankYouNotesSent ? 'Sent ✓' : 'Pending'}`,
    '',
    `1. WHAT WORKED BEST:\n${aar.whatWorkedBestNote.trim() || 'Add station & schedule highlights.'}`,
    '',
    `2. ADJUSTMENTS FOR NEXT YEAR:\n${aar.fixForNextYearNote.trim() || 'Add timing, gear, or traffic improvements.'}`,
    '',
    `3. DISTRICT GEAR BIN & CONSUMABLES RESTOCK:\n${aar.gearAndConsumablesRestockNote.trim() || 'All district bins accounted for.'}`,
  ].join('\n');
}

// ============================================================================
// 5. TROOP 377F SERVICE PROJECT & CONSERVATION HOURS LOG
//    (Aggregate headcounts only — strictly zero youth PII!)
// ============================================================================

export interface Troop377ServiceHoursSummary {
  projectsCount: number;
  totalServiceHours: number;
  conservationHours: number;
  unloggedScoutbookCount: number;
  compactBadge: string;
}

export function computeProjectTotalHours(entry: Troop377ServiceProjectEntry): number {
  const participants = Math.max(0, entry.youthCount) + Math.max(0, entry.adultCount);
  return Math.round(participants * Math.max(0, entry.hoursPerPerson) * 10) / 10;
}

export function evaluateTroop377ServiceHours(
  state: FieldhouseState
): Troop377ServiceHoursSummary {
  const projects = resolveWave7Operations(state).troop377ServiceProjects;
  let total = 0;
  let conservation = 0;
  let unlogged = 0;
  for (const p of projects) {
    const hrs = computeProjectTotalHours(p);
    total += hrs;
    if (p.isConservation) conservation += hrs;
    if (!p.loggedInScoutbookPlus) unlogged += 1;
  }
  total = Math.round(total * 10) / 10;
  conservation = Math.round(conservation * 10) / 10;

  return {
    projectsCount: projects.length,
    totalServiceHours: total,
    conservationHours: conservation,
    unloggedScoutbookCount: unlogged,
    compactBadge:
      projects.length === 0
        ? '0.0 Service Hrs'
        : `${total.toFixed(1)} Service Hrs (${conservation.toFixed(1)} Conserv.)`,
  };
}

export function buildTroop377ServiceSummaryText(state: FieldhouseState): string {
  const w7 = resolveWave7Operations(state);
  const summary = evaluateTroop377ServiceHours(state);
  const lines: string[] = [
    'TROOP 377F COMMUNITY SERVICE & CONSERVATION IMPACT LOG',
    `Projects Logged: ${summary.projectsCount} • Total Service Hours: ${summary.totalServiceHours.toFixed(1)} hrs (Conservation: ${summary.conservationHours.toFixed(1)} hrs)`,
    `Scoutbook Plus Activity Log Status: ${summary.unloggedScoutbookCount === 0 ? 'All Synced ✓' : `${summary.unloggedScoutbookCount} Project(s) Need Entry`}`,
    '',
  ];

  if (w7.troop377ServiceProjects.length === 0) {
    lines.push('• No Troop 377F service projects logged yet (aggregate youth/adult headcounts only).');
  } else {
    for (const p of w7.troop377ServiceProjects) {
      const hrs = computeProjectTotalHours(p).toFixed(1);
      const tag = p.isConservation ? ' [Conservation]' : '';
      const sb = p.loggedInScoutbookPlus ? 'Scoutbook+ ✓' : 'Log Pending';
      lines.push(
        `• ${p.serviceDate || 'Date TBD'} — ${p.projectTitle || 'Troop Service Project'}${tag} (${p.beneficiaryOrg || 'Community Partner'}): ${p.youthCount} Youth + ${p.adultCount} Adults × ${p.hoursPerPerson}h = ${hrs} hrs | Lead: ${p.adultLead} | ${sb}`
      );
    }
  }
  return lines.join('\n');
}

// ============================================================================
// 6. TROOP 377F CAMPOUT MEAL, STOVE FUEL & ALLERGY SAFETY MATRIX
// ============================================================================

export interface Troop377CommissaryEvaluation {
  unverifiedMenusGap: number;
  allSafetyControlsMet: boolean;
  compactBadge: string;
}

export function evaluateTroop377CommissarySafety(
  state: FieldhouseState
): Troop377CommissaryEvaluation {
  const c = resolveWave7Operations(state).troop377CommissarySafety;
  const active = Math.max(0, c.activePatrolMenusCount);
  const gap = Math.max(0, active - Math.max(0, c.menusAndDutyRostersVerifiedCount));
  const allSafetyControlsMet =
    active > 0 &&
    gap === 0 &&
    c.allergyAndDietaryControlsConfirmed &&
    c.adultLiquidFuelSupervisionVerified &&
    c.bearBagOrCritterLockConfirmed;

  const compactBadge =
    active === 0
      ? '0 Patrol Menus Set'
      : allSafetyControlsMet
        ? `${active} Patrols • Commissary & Fuel Safe ✓`
        : `${active} Patrols • Verify Fuel/Menus`;

  return {
    unverifiedMenusGap: gap,
    allSafetyControlsMet,
    compactBadge,
  };
}

export function buildTroop377CommissaryBriefText(state: FieldhouseState): string {
  const c = resolveWave7Operations(state).troop377CommissarySafety;
  const ev = evaluateTroop377CommissarySafety(state);
  const outing = state.outingCalculator.outingName?.trim() || 'Upcoming Troop 377F Campout';
  return [
    `TROOP 377F CAMPOUT COMMISSARY, STOVE FUEL & ALLERGY SAFETY BRIEF — ${outing.toUpperCase()}`,
    `Adult Commissary Advisor: ${c.grubmasterAdultAdvisor.trim() || 'Troop 377F ASM Team'}`,
    `• Patrol Menus & Duty Rosters Verified: ${c.menusAndDutyRostersVerifiedCount}/${c.activePatrolMenusCount} (${ev.unverifiedMenusGap} remaining)`,
    `• Aggregate Dietary & Cross-Contact Controls Confirmed (No Youth Medical PII): ${c.allergyAndDietaryControlsConfirmed ? 'Confirmed ✓' : 'Pending'}`,
    `• GTSS Chemical Fuel & Camp Stove Adult Supervision Plan: ${c.adultLiquidFuelSupervisionVerified ? 'Confirmed ✓' : 'Pending'}`,
    `• Bear-Bag / Critter Lock & Dishwashing Sump Ready: ${c.bearBagOrCritterLockConfirmed ? 'Confirmed ✓' : 'Pending'}`,
    c.waterAndFuelReservesNote.trim()
      ? `Potable Water & Stove Fuel Inventory: ${c.waterAndFuelReservesNote.trim()}`
      : 'Potable Water & Stove Fuel Inventory: Verify cylinders & water jugs at trailer load-out.',
  ].join('\n');
}

// ============================================================================
// 7. 2027 OUTDOOR HAZARDS, AQUATICS, RANGE, TOOLS & FUELS REFEREE
// ============================================================================

export interface OutdoorHazards2027Ruling {
  id: string;
  shortTitle: string;
  categoryLabel: string;
  verdictBadge: string;
  rulingSummary: string;
  citation: string;
  leaderShareText: string;
}

export const OUTDOOR_HAZARDS_2027_RULINGS: readonly OutdoorHazards2027Ruling[] = [
  {
    id: 'aquatics-safe-swim-and-safety-afloat',
    shortTitle: 'Aquatics & Boating Safety',
    categoryLabel: 'Safe Swim Defense & Safety Afloat',
    verdictBadge: '21+ TRAINED SUPERVISOR + BUDDY CHECKS',
    rulingSummary:
      'All unit swimming or boating requires a conscientious adult (21+) currently trained in Safe Swim Defense and/or Safety Afloat, verified swimmer ability groups, buddy pairs checked in and out of the water, and properly fitted USCG-approved life jackets (PFDs) worn by everyone on the water.',
    citation: 'Early 2027 Guide to Safe Scouting — Aquatics Safety',
    leaderShareText:
      'GTSS Aquatics Rule: Every unit swim or float requires a 21+ leader trained in Safe Swim Defense / Safety Afloat, ability groups, active buddy checks, and USCG life jackets on all watercraft.',
  },
  {
    id: 'chemical-fuels-and-camp-stoves',
    shortTitle: 'Camp Stoves & Chemical Fuels',
    categoryLabel: 'Fire & Chemical Fuels Safety',
    verdictBadge: 'ADULT SUPERVISION • NO TENT HEATERS',
    rulingSummary:
      'Commercial camp stoves and lanterns may be used under the supervision of a knowledgeable adult. Never use liquid fuel to start an open campfire or charcoal, always let stoves/lanterns cool completely before refueling or changing cylinders away from flames, and never operate any flame-producing stove, lantern, or heater inside or near a tent.',
    citation: 'Guide to Safe Scouting — Chemical Fuels and Equipment',
    leaderShareText:
      'GTSS Stove & Fuel Rule: Supervise camp stoves with a knowledgeable adult, never use liquid fuel on open fires, cool stoves before changing fuel, and strictly prohibit flames or heaters inside tents.',
  },
  {
    id: 'range-and-target-activities',
    shortTitle: 'Range & Target Activities',
    categoryLabel: 'Shooting Sports & Approved Ranges',
    verdictBadge: 'CERTIFIED RANGE STAFF + APPROVED VENUE',
    rulingSummary:
      'Archery, BB, rifle, shotgun, and tomahawk/knife throwing must follow the Scouting America National Range and Target Activities Manual on council-approved or qualified commercial/public ranges with required NRA/USA Archery/Scouting-certified supervision. Cub Scouts participate in range and target activities only at district/council-managed events, never as standalone pack/den outings.',
    citation: 'Early 2027 Guide to Safe Scouting — Range and Target Activities',
    leaderShareText:
      'GTSS Range Rule: Range & target activities require certified range supervision on approved ranges; Cub Scout shooting sports are permitted only at district/council-operated events.',
  },
  {
    id: 'service-project-tools-and-power-equipment',
    shortTitle: 'Service Project Tools & PPE',
    categoryLabel: 'Conservation & Eagle Workdays',
    verdictBadge: 'AGE-GRADED TOOL CHART • CHAINSAWS 18+ ONLY',
    rulingSummary:
      'Service projects must follow the Scouting America Age Guidelines for Tool Use and Work at Elevations or Excavations. Chainsaws, log splitters, and heavy power tools are restricted to trained adults 18+ wearing full PPE; youth may never ride on tractors, mowers, or utility trailers, and work above 4 feet on ladders/scaffolds follows strict age limits.',
    citation: 'Guide to Safe Scouting — Service Projects & Age Guidelines for Tool Use',
    leaderShareText:
      'GTSS Service Project Tool Rule: Follow the official Age Guidelines for Tool Use — chainsaws are 18+ trained adults only, eye/ear/glove PPE is required, and zero riders on trailers, tractors, or mowers.',
  },
  {
    id: 'unauthorized-and-restricted-activities',
    shortTitle: 'E-Scooters, E-Bikes & Fireworks',
    categoryLabel: 'Early 2027 Prohibited Activities',
    verdictBadge: 'E-SCOOTERS, E-BIKES & FIREWORKS PROHIBITED',
    rulingSummary:
      'Early 2027 Guide to Safe Scouting updates explicitly prohibit motorized e-scooters alongside e-bikes in Scouting activities. Fireworks (possession, sale, or use by units), paintball/airsoft/laser-tag human-target games, and unauthorized motorized ATV/UTV use outside approved council programs remain strictly prohibited.',
    citation: 'Early 2027 Guide to Safe Scouting — Prohibited & Unauthorized Activities List',
    leaderShareText:
      'Early 2027 GTSS Prohibited List: E-scooters and e-bikes, consumer fireworks, human-target projectile games, and non-council ATV outings are prohibited at Scouting activities.',
  },
];

export function getOutdoorHazards2027Ruling(topicId: string): OutdoorHazards2027Ruling {
  return (
    OUTDOOR_HAZARDS_2027_RULINGS.find((r) => r.id === topicId) ||
    OUTDOOR_HAZARDS_2027_RULINGS[0]
  );
}
