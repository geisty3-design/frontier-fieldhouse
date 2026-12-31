import {
  DistrictEventBudgetAndPatches,
  FieldhouseState,
  PairedSiblingBridgePlan,
  RtGuestSpeakerSlot,
  Troop377HmsrSwimAndDietaryPrep,
  Troop377StorefrontBoothChecklist,
  UnitInactiveOutreachCadence,
  Wave8OperationsState,
  Wave8UnitRetentionPlan,
} from '../types';
import { formatMetricCell, resolveUnitMetrics } from './officialUnitMetrics';
import { resolveActiveProfile } from './v220DefaultsAndHelpers';
import { DEFAULT_ROUNDTABLE_LOCATION } from './wave1OnboardingSuite';
import { MY_SIX_PORTFOLIO_SPECS } from './wave5FieldSuite';

// ============================================================================
// 0. CLEAN-SLATE DEFAULTS & RESOLVER (ZERO FAKE NUMBERS, ZERO YOUTH PII)
// ============================================================================

export const INACTIVE_OUTREACH_CADENCE_OPTIONS: readonly UnitInactiveOutreachCadence[] = [
  'Unset',
  'Ad-Hoc',
  '3-Absence Check-In',
  'Proactive Den/Patrol Outreach',
] as const;

export const SIBLING_BRIDGE_SPECS: readonly { pairKey: string; label: string }[] = [
  { pairKey: 'paired-358', label: 'Pack 358B ↔ Troop 358B' },
  { pairKey: 'paired-585', label: 'Pack 585F ↔ Troop 585F' },
  { pairKey: 'partner-307', label: 'Pack 307F ↔ Partner Troop(s)' },
  { pairKey: 'partner-333', label: 'Pack 333F ↔ Partner Troop(s)' },
] as const;

export const TROOP_377_BOOTH_LEADS: readonly string[] = [
  'Jenna Savitsky',
  'Caryn',
  'Lauren Brensinger',
  'Ryan Parsons',
  'Chad Geist',
] as const;

export function createEmptyUnitRetentionPlan(unitId: string): Wave8UnitRetentionPlan {
  return {
    unitId,
    familyPulseCheckCompleted: false,
    inactiveOutreachCadence: 'Unset',
    familiesNeedingFollowUpCount: 0,
    retentionLeadAdult: '',
    programHighlightHookNote: '',
  };
}

export function createEmptyWave8RetentionMap(): Record<string, Wave8UnitRetentionPlan> {
  const out: Record<string, Wave8UnitRetentionPlan> = {};
  for (const spec of MY_SIX_PORTFOLIO_SPECS) {
    out[spec.unitId] = createEmptyUnitRetentionPlan(spec.unitId);
  }
  return out;
}

export function createEmptySiblingBridgesMap(): Record<string, PairedSiblingBridgePlan> {
  const out: Record<string, PairedSiblingBridgePlan> = {};
  for (const spec of SIBLING_BRIDGE_SPECS) {
    out[spec.pairKey] = {
      pairKey: spec.pairKey,
      label: spec.label,
      denChiefsPlacedCount: 0,
      jointEventOrCrossoverDate: '',
      gearAndTrailerSharingAgreed: false,
      jointCommitteeCheckInHeld: false,
      troopLiaisonAdult: '',
    };
  }
  return out;
}

export const DEFAULT_DISTRICT_EVENT_BUDGET_AND_PATCHES: DistrictEventBudgetAndPatches = {
  eventTitle: '',
  patchesOrderedCount: 0,
  patchesOnHandCount: 0,
  ribbonsAndAwardsReady: false,
  estimatedParticipantsCount: 0,
  perParticipantFeeDollars: 0,
  estimatedSiteAndSupplyCostDollars: 0,
  councilAccountCodeOrNote: '',
  budgetSubmittedToDe: false,
};

export const DEFAULT_TROOP_377_BOOTH_CHECKLIST: Troop377StorefrontBoothChecklist = {
  venueLocationLabel: '',
  twoDeepAdultCashCustodiansConfirmed: false,
  councilMoneyEarningPermitOnHand: false,
  changeBankStartingDollars: 0,
  digitalQrPaymentTested: false,
  youthCourtesyAndSafetyBriefed: false,
  boothShiftLeadAdult: 'Chad Geist',
};

export const DEFAULT_TROOP_377_HMSR_SWIM_AND_DIETARY: Troop377HmsrSwimAndDietaryPrep = {
  preCampSwimChecksCompletedCount: 0,
  preCampSwimTestDate: '',
  diningHallDietaryFormsSubmittedCount: 0,
  campershipApplicationsSubmitted: false,
  tradingPostAndFeeGuidanceShared: false,
  swimCheckCoordinatorAdult: '',
};

export const DEFAULT_WAVE8_OPERATIONS: Wave8OperationsState = {
  unitRetentionByUnit: createEmptyWave8RetentionMap(),
  siblingBridgesByKey: createEmptySiblingBridgesMap(),
  rtGuestSpeakers: [],
  rtChurchKeySetupLeadAdult: '',
  rtCoffeeHospitalityReady: false,
  districtEventBudgetAndPatches: { ...DEFAULT_DISTRICT_EVENT_BUDGET_AND_PATCHES },
  troop377BoothChecklist: { ...DEFAULT_TROOP_377_BOOTH_CHECKLIST },
  troop377HmsrSwimAndDietary: { ...DEFAULT_TROOP_377_HMSR_SWIM_AND_DIETARY },
};

export function resolveWave8Operations(
  stateOrRaw?: FieldhouseState | Wave8OperationsState | null
): Wave8OperationsState {
  const raw: Partial<Wave8OperationsState> =
    stateOrRaw && 'units' in stateOrRaw && 'contacts' in stateOrRaw
      ? stateOrRaw.wave8Operations || {}
      : (stateOrRaw as Partial<Wave8OperationsState>) || {};

  const retMap = createEmptyWave8RetentionMap();
  const incomingRet = raw.unitRetentionByUnit || {};
  for (const spec of MY_SIX_PORTFOLIO_SPECS) {
    const item = incomingRet[spec.unitId];
    if (item) {
      retMap[spec.unitId] = {
        ...retMap[spec.unitId],
        ...item,
        unitId: spec.unitId,
        familiesNeedingFollowUpCount: Math.max(
          0,
          Number(item.familiesNeedingFollowUpCount) || 0
        ),
        inactiveOutreachCadence: INACTIVE_OUTREACH_CADENCE_OPTIONS.includes(
          item.inactiveOutreachCadence as UnitInactiveOutreachCadence
        )
          ? (item.inactiveOutreachCadence as UnitInactiveOutreachCadence)
          : 'Unset',
      };
    }
  }

  const bridgeMap = createEmptySiblingBridgesMap();
  const incomingBridges = raw.siblingBridgesByKey || {};
  for (const spec of SIBLING_BRIDGE_SPECS) {
    const item = incomingBridges[spec.pairKey];
    if (item) {
      bridgeMap[spec.pairKey] = {
        ...bridgeMap[spec.pairKey],
        ...item,
        pairKey: spec.pairKey,
        label: spec.label,
        denChiefsPlacedCount: Math.max(0, Number(item.denChiefsPlacedCount) || 0),
      };
    }
  }

  const speakers: RtGuestSpeakerSlot[] = Array.isArray(raw.rtGuestSpeakers)
    ? raw.rtGuestSpeakers.map((s) => ({
        id: s.id || `spk-${Date.now()}`,
        monthOrDateLabel: s.monthOrDateLabel || '',
        speakerAdultName: s.speakerAdultName || '',
        roleOrCommittee: s.roleOrCommittee || '',
        segmentTopic: s.segmentTopic || '',
        allocatedMinutes: Math.max(1, Number(s.allocatedMinutes) || 10),
        materialsReceived: Boolean(s.materialsReceived),
        updatedAt: s.updatedAt || '',
      }))
    : [];

  const rawBud: Partial<DistrictEventBudgetAndPatches> =
    raw.districtEventBudgetAndPatches || {};
  const rawBooth: Partial<Troop377StorefrontBoothChecklist> =
    raw.troop377BoothChecklist || {};
  const rawSwim: Partial<Troop377HmsrSwimAndDietaryPrep> =
    raw.troop377HmsrSwimAndDietary || {};

  return {
    unitRetentionByUnit: retMap,
    siblingBridgesByKey: bridgeMap,
    rtGuestSpeakers: speakers,
    rtChurchKeySetupLeadAdult: raw.rtChurchKeySetupLeadAdult || '',
    rtCoffeeHospitalityReady: Boolean(raw.rtCoffeeHospitalityReady),
    districtEventBudgetAndPatches: {
      eventTitle: rawBud.eventTitle || '',
      patchesOrderedCount: Math.max(0, Number(rawBud.patchesOrderedCount) || 0),
      patchesOnHandCount: Math.max(0, Number(rawBud.patchesOnHandCount) || 0),
      ribbonsAndAwardsReady: Boolean(rawBud.ribbonsAndAwardsReady),
      estimatedParticipantsCount: Math.max(
        0,
        Number(rawBud.estimatedParticipantsCount) || 0
      ),
      perParticipantFeeDollars: Math.max(0, Number(rawBud.perParticipantFeeDollars) || 0),
      estimatedSiteAndSupplyCostDollars: Math.max(
        0,
        Number(rawBud.estimatedSiteAndSupplyCostDollars) || 0
      ),
      councilAccountCodeOrNote: rawBud.councilAccountCodeOrNote || '',
      budgetSubmittedToDe: Boolean(rawBud.budgetSubmittedToDe),
    },
    troop377BoothChecklist: {
      venueLocationLabel: rawBooth.venueLocationLabel || '',
      twoDeepAdultCashCustodiansConfirmed: Boolean(
        rawBooth.twoDeepAdultCashCustodiansConfirmed
      ),
      councilMoneyEarningPermitOnHand: Boolean(rawBooth.councilMoneyEarningPermitOnHand),
      changeBankStartingDollars: Math.max(
        0,
        Number(rawBooth.changeBankStartingDollars) || 0
      ),
      digitalQrPaymentTested: Boolean(rawBooth.digitalQrPaymentTested),
      youthCourtesyAndSafetyBriefed: Boolean(rawBooth.youthCourtesyAndSafetyBriefed),
      boothShiftLeadAdult: rawBooth.boothShiftLeadAdult || 'Chad Geist',
    },
    troop377HmsrSwimAndDietary: {
      preCampSwimChecksCompletedCount: Math.max(
        0,
        Number(rawSwim.preCampSwimChecksCompletedCount) || 0
      ),
      preCampSwimTestDate: rawSwim.preCampSwimTestDate || '',
      diningHallDietaryFormsSubmittedCount: Math.max(
        0,
        Number(rawSwim.diningHallDietaryFormsSubmittedCount) || 0
      ),
      campershipApplicationsSubmitted: Boolean(rawSwim.campershipApplicationsSubmitted),
      tradingPostAndFeeGuidanceShared: Boolean(rawSwim.tradingPostAndFeeGuidanceShared),
      swimCheckCoordinatorAdult: rawSwim.swimCheckCoordinatorAdult || '',
    },
  };
}

// ============================================================================
// 1. UNIT RETENTION, FAMILY PULSE & INACTIVE-SCOUT RE-ENGAGEMENT PLAN
//    (Strictly excludes confidentialCoachingNote & youth PII!)
// ============================================================================

export interface UnitRetentionRow {
  unitId: string;
  badgeLabel: string;
  retentionMetricLabel: string;
  plan: Wave8UnitRetentionPlan;
  isProactiveRetentionReady: boolean;
}

export interface PortfolioRetentionSummary {
  rows: UnitRetentionRow[];
  pulseChecksCompletedCount: number;
  proactiveCadenceCount: number;
  totalFamiliesNeedingFollowUp: number;
  compactBadge: string;
}

export function evaluatePortfolioRetentionReadiness(
  state: FieldhouseState
): PortfolioRetentionSummary {
  const w8 = resolveWave8Operations(state);
  const rows: UnitRetentionRow[] = MY_SIX_PORTFOLIO_SPECS.map((spec) => {
    const unit = state.units.find((u) => u.id === spec.unitId);
    const metrics = resolveUnitMetrics(unit);
    const plan = w8.unitRetentionByUnit[spec.unitId];
    const proactive =
      plan.familyPulseCheckCompleted &&
      (plan.inactiveOutreachCadence === '3-Absence Check-In' ||
        plan.inactiveOutreachCadence === 'Proactive Den/Patrol Outreach');
    return {
      unitId: spec.unitId,
      badgeLabel: spec.badgeLabel,
      retentionMetricLabel: formatMetricCell(metrics.retention),
      plan,
      isProactiveRetentionReady: proactive,
    };
  });

  const pulseChecksCompletedCount = rows.filter(
    (r) => r.plan.familyPulseCheckCompleted
  ).length;
  const proactiveCadenceCount = rows.filter((r) => r.isProactiveRetentionReady).length;
  const totalFamiliesNeedingFollowUp = rows.reduce(
    (acc, r) => acc + Math.max(0, r.plan.familiesNeedingFollowUpCount),
    0
  );

  return {
    rows,
    pulseChecksCompletedCount,
    proactiveCadenceCount,
    totalFamiliesNeedingFollowUp,
    compactBadge: `Pulse Checks ${pulseChecksCompletedCount}/6 • Follow-Ups ${totalFamiliesNeedingFollowUp}`,
  };
}

export function buildUnitRetentionCoachingBrief(
  state: FieldhouseState,
  unitId?: string | null
): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const summary = evaluatePortfolioRetentionReadiness(state);
  const targets = unitId ? summary.rows.filter((r) => r.unitId === unitId) : summary.rows;
  const lines: string[] = [
    unitId && targets.length > 0
      ? `UNIT RETENTION & FAMILY ENGAGEMENT CHECK-IN — ${targets[0].badgeLabel.toUpperCase()}`
      : 'FRONTIER 6-UNIT RETENTION & FAMILY ENGAGEMENT BRIEF',
    `Prepared by: ${profile.name}, Unit Commissioner (${profile.district}, ${profile.council})`,
    '',
  ];

  for (const r of targets) {
    const pulse = r.plan.familyPulseCheckCompleted ? 'Completed ✓' : 'Recommended';
    lines.push(
      `• ${r.badgeLabel}: my.scouting Retention ${r.retentionMetricLabel} | Family Pulse ${pulse} | Outreach: ${r.plan.inactiveOutreachCadence} | Aggregate Follow-Ups: ${r.plan.familiesNeedingFollowUpCount}`
    );
    if (r.plan.retentionLeadAdult || r.plan.programHighlightHookNote) {
      lines.push(
        `  Retention Lead: ${r.plan.retentionLeadAdult || 'TBD'} • Upcoming Program Invite Hook: ${r.plan.programHighlightHookNote || 'Invite to next campout / pack event'}`
      );
    }
  }
  lines.push('');
  lines.push(
    'Collaborative Tip: A friendly personal invite to an upcoming campout, derby, or campfire before a Scout misses three meetings in a row is the strongest retention habit in Scouting.'
  );
  return lines.join('\n');
}

// ============================================================================
// 2. PAIRED 358 & 585 DEN CHIEF, GEAR-SHARE & JOINT CALENDAR BRIDGE
// ============================================================================

export interface SiblingBridgeSummary {
  rows: PairedSiblingBridgePlan[];
  totalDenChiefsPlaced: number;
  jointEventsScheduledCount: number;
  compactBadge: string;
}

export function evaluateSiblingUnitBridges(state: FieldhouseState): SiblingBridgeSummary {
  const w8 = resolveWave8Operations(state);
  const rows = SIBLING_BRIDGE_SPECS.map((s) => w8.siblingBridgesByKey[s.pairKey]);
  const totalDenChiefsPlaced = rows.reduce(
    (acc, r) => acc + Math.max(0, r.denChiefsPlacedCount),
    0
  );
  const jointEventsScheduledCount = rows.filter((r) =>
    Boolean(r.jointEventOrCrossoverDate.trim())
  ).length;

  return {
    rows,
    totalDenChiefsPlaced,
    jointEventsScheduledCount,
    compactBadge: `${totalDenChiefsPlaced} Den Chief(s) • ${jointEventsScheduledCount}/4 Joint Dates`,
  };
}

export function buildSiblingUnitBridgeBriefText(state: FieldhouseState): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const summary = evaluateSiblingUnitBridges(state);
  const lines: string[] = [
    'FRONTIER PACK-TO-TROOP DEN CHIEF & SIBLING UNIT COLLABORATION BRIEF',
    `Unit Commissioner: ${profile.name} (${profile.district}, ${profile.council})`,
    `Active Den Chiefs Placed: ${summary.totalDenChiefsPlaced} • Joint Pack/Troop Dates Set: ${summary.jointEventsScheduledCount}/4`,
    '',
  ];
  for (const r of summary.rows) {
    const gear = r.gearAndTrailerSharingAgreed ? 'Gear-Share ✓' : 'Gear-Share TBD';
    const comm = r.jointCommitteeCheckInHeld ? 'Joint Key-3 ✓' : 'Key-3 Sync Pending';
    lines.push(
      `• ${r.label}: ${r.denChiefsPlacedCount} Den Chief(s) | Joint Date: ${r.jointEventOrCrossoverDate || 'TBD'} | ${gear} | ${comm} | Liaison: ${r.troopLiaisonAdult || 'TBD'}`
    );
  }
  return lines.join('\n');
}

// ============================================================================
// 3. OLEY ROUNDTABLE GUEST SPEAKER, COUNCIL REP & HOSPITALITY ROSTER
//    (Strictly excludes commissionerPrivateNotes!)
// ============================================================================

export interface RtSpeakerDeskEvaluation {
  speakersCount: number;
  totalAllocatedMinutes: number;
  hospitalityAndSetupReady: boolean;
  compactBadge: string;
}

export function evaluateRtSpeakerAndHospitality(
  state: FieldhouseState
): RtSpeakerDeskEvaluation {
  const w8 = resolveWave8Operations(state);
  const speakersCount = w8.rtGuestSpeakers.length;
  const totalAllocatedMinutes = w8.rtGuestSpeakers.reduce(
    (acc, s) => acc + Math.max(0, s.allocatedMinutes),
    0
  );
  const hospitalityAndSetupReady =
    Boolean(w8.rtChurchKeySetupLeadAdult.trim()) && w8.rtCoffeeHospitalityReady;

  return {
    speakersCount,
    totalAllocatedMinutes,
    hospitalityAndSetupReady,
    compactBadge: `${speakersCount} Speaker(s) (${totalAllocatedMinutes}m) • ${hospitalityAndSetupReady ? 'Hall Ready ✓' : 'Setup Pending'}`,
  };
}

export function buildRtSpeakerDeskText(state: FieldhouseState): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const w8 = resolveWave8Operations(state);
  const ev = evaluateRtSpeakerAndHospitality(state);
  const venue = state.roundtable.location?.trim() || DEFAULT_ROUNDTABLE_LOCATION;
  const lines: string[] = [
    'FRONTIER DISTRICT ROUNDTABLE — GUEST SPEAKER & HOSPITALITY DESK',
    `Date: ${state.roundtable.nextMeetingDate || '2nd Wednesday'} • 7:00 PM Roundtable (${venue})`,
    `Roundtable Team: Andy Rimby (DC/RTC) • Abby Wertman (Frontier DE) • ${profile.name}`,
    `Hall Unlock & Setup Lead: ${w8.rtChurchKeySetupLeadAdult || 'TBD'} | Coffee & Refreshments: ${w8.rtCoffeeHospitalityReady ? 'Ready ✓' : 'Pending'}`,
    `Guest Segments: ${ev.speakersCount} (${ev.totalAllocatedMinutes} min total)`,
    '',
  ];
  if (w8.rtGuestSpeakers.length === 0) {
    lines.push('• No guest speakers scheduled yet.');
  } else {
    for (const s of w8.rtGuestSpeakers) {
      const slides = s.materialsReceived ? 'Handout/Slides ✓' : 'Materials Pending';
      lines.push(
        `• [${s.monthOrDateLabel || 'Session'}] ${s.speakerAdultName || 'Guest'} (${s.roleOrCommittee || 'District/Council'}) — "${s.segmentTopic || 'Program Update'}" (${s.allocatedMinutes}m, ${slides})`
      );
    }
  }
  return lines.join('\n');
}

// ============================================================================
// 4. DISTRICT EVENT BUDGET, FEE BREAK-EVEN & PATCH INVENTORY TRACKER
// ============================================================================

export interface DistrictEventBudgetEvaluation {
  projectedFeeRevenue: number;
  projectedNetBalance: number;
  patchDelta: number;
  isBudgetAndPatchesReady: boolean;
  compactBadge: string;
}

export function evaluateDistrictEventBudgetAndPatches(
  state: FieldhouseState
): DistrictEventBudgetEvaluation {
  const b = resolveWave8Operations(state).districtEventBudgetAndPatches;
  const projectedFeeRevenue =
    Math.round(b.estimatedParticipantsCount * b.perParticipantFeeDollars * 100) / 100;
  const projectedNetBalance =
    Math.round((projectedFeeRevenue - b.estimatedSiteAndSupplyCostDollars) * 100) / 100;
  const patchDelta = b.patchesOnHandCount - b.estimatedParticipantsCount;
  const isBudgetAndPatchesReady =
    Boolean(b.eventTitle.trim()) &&
    b.budgetSubmittedToDe &&
    b.ribbonsAndAwardsReady &&
    projectedNetBalance >= 0 &&
    b.patchesOrderedCount >= b.estimatedParticipantsCount;

  const compactBadge = !b.eventTitle.trim()
    ? 'No Event Budget Set'
    : `Patches ${b.patchesOnHandCount}/${b.patchesOrderedCount} • Net $${projectedNetBalance.toFixed(0)}`;

  return {
    projectedFeeRevenue,
    projectedNetBalance,
    patchDelta,
    isBudgetAndPatchesReady,
    compactBadge,
  };
}

export function buildDistrictEventBudgetText(state: FieldhouseState): string {
  const b = resolveWave8Operations(state).districtEventBudgetAndPatches;
  const ev = evaluateDistrictEventBudgetAndPatches(state);
  return [
    `FRONTIER DISTRICT EVENT BUDGET & PATCH INVENTORY — ${(b.eventTitle || 'FRONTIER EVENT').toUpperCase()}`,
    `Council Budget / Account Note: ${b.councilAccountCodeOrNote || 'Submit to Frontier DE Abby Wertman'}`,
    `DE Budget Approval Status: ${b.budgetSubmittedToDe ? 'Submitted to DE ✓' : 'Drafting'}`,
    `• Estimated Attendance (Aggregate Count): ${b.estimatedParticipantsCount} × $${b.perParticipantFeeDollars.toFixed(2)} = $${ev.projectedFeeRevenue.toFixed(2)} Revenue`,
    `• Estimated Site, Program & Patch Cost: $${b.estimatedSiteAndSupplyCostDollars.toFixed(2)} → Net Balance: $${ev.projectedNetBalance.toFixed(2)}`,
    `• Event Patches: ${b.patchesOrderedCount} Ordered • ${b.patchesOnHandCount} On Hand (${ev.patchDelta >= 0 ? `+${ev.patchDelta} buffer` : `${ev.patchDelta} shortfall`})`,
    `• Patrol Ribbons & Certificates Ready: ${b.ribbonsAndAwardsReady ? 'Ready ✓' : 'Pending'}`,
  ].join('\n');
}

// ============================================================================
// 5. TROOP 377F STOREFRONT / BOOTH SAFETY & DUAL-ADULT CASH CUSTODY
// ============================================================================

export interface Troop377BoothEvaluation {
  checksPassedCount: number;
  isBoothClearedToOpen: boolean;
  compactBadge: string;
}

export function evaluateTroop377BoothChecklist(
  state: FieldhouseState
): Troop377BoothEvaluation {
  const b = resolveWave8Operations(state).troop377BoothChecklist;
  const checksPassedCount =
    (b.twoDeepAdultCashCustodiansConfirmed ? 1 : 0) +
    (b.councilMoneyEarningPermitOnHand ? 1 : 0) +
    (b.digitalQrPaymentTested ? 1 : 0) +
    (b.youthCourtesyAndSafetyBriefed ? 1 : 0);
  const isBoothClearedToOpen =
    Boolean(b.venueLocationLabel.trim()) &&
    b.twoDeepAdultCashCustodiansConfirmed &&
    b.councilMoneyEarningPermitOnHand &&
    b.youthCourtesyAndSafetyBriefed;

  return {
    checksPassedCount,
    isBoothClearedToOpen,
    compactBadge: isBoothClearedToOpen
      ? 'Booth Cleared ✓'
      : `${checksPassedCount}/4 Booth Checks`,
  };
}

export function buildTroop377BoothChecklistText(state: FieldhouseState): string {
  const b = resolveWave8Operations(state).troop377BoothChecklist;
  return [
    `TROOP 377F STOREFRONT & FUNDRAISER BOOTH OPERATIONS CHECKLIST`,
    `Venue / Table Location: ${b.venueLocationLabel || 'Location TBD'} • Shift Lead: ${b.boothShiftLeadAdult}`,
    `Starting Cash Box Change Bank: $${b.changeBankStartingDollars.toFixed(2)}`,
    `• Two-Deep Adult Leadership & Dual Cash Custodians: ${b.twoDeepAdultCashCustodiansConfirmed ? 'Confirmed ✓' : 'REQUIRED'}`,
    `• Council Unit Money-Earning Application / Venue Approval On Hand: ${b.councilMoneyEarningPermitOnHand ? 'Confirmed ✓' : 'Pending'}`,
    `• Digital QR / Card Reader Tested: ${b.digitalQrPaymentTested ? 'Tested ✓' : 'Cash Only / Untested'}`,
    `• Youth Parking-Lot Safety & Customer Courtesy Briefed: ${b.youthCourtesyAndSafetyBriefed ? 'Briefed ✓' : 'Pending'}`,
  ].join('\n');
}

// ============================================================================
// 6. TROOP 377F HMSR PRE-CAMP SWIM CHECK & DINING HALL READINESS
//    (Aggregate counts only — zero youth names or medical PII!)
// ============================================================================

export interface Troop377HmsrSwimEvaluation {
  totalCampersExpected: number;
  swimChecksRemainingGap: number;
  isPreCampSwimReady: boolean;
  compactBadge: string;
}

export function evaluateTroop377HmsrSwimAndDietary(
  state: FieldhouseState
): Troop377HmsrSwimEvaluation {
  const s = resolveWave8Operations(state).troop377HmsrSwimAndDietary;
  const totalCampersExpected =
    Math.max(0, state.hmsrCamp.youthAttendingCount) +
    Math.max(0, state.hmsrCamp.adultsAttendingCount);
  const swimChecksRemainingGap = Math.max(
    0,
    totalCampersExpected - s.preCampSwimChecksCompletedCount
  );
  const isPreCampSwimReady =
    totalCampersExpected > 0 &&
    swimChecksRemainingGap === 0 &&
    s.tradingPostAndFeeGuidanceShared;

  const compactBadge =
    totalCampersExpected === 0
      ? `Swim ${s.preCampSwimChecksCompletedCount} Checked`
      : `Swim ${s.preCampSwimChecksCompletedCount}/${totalCampersExpected}`;

  return {
    totalCampersExpected,
    swimChecksRemainingGap,
    isPreCampSwimReady,
    compactBadge,
  };
}

export function buildTroop377HmsrSwimBriefText(state: FieldhouseState): string {
  const s = resolveWave8Operations(state).troop377HmsrSwimAndDietary;
  const ev = evaluateTroop377HmsrSwimAndDietary(state);
  return [
    'TROOP 377F HMSR PRE-CAMP SWIM CLASSIFICATION & DINING HALL PREP',
    `Swim Check Coordinator: ${s.swimCheckCoordinatorAdult || 'Troop 377F ASM Team'} • Pre-Camp Pool Date: ${s.preCampSwimTestDate || 'Date TBD'}`,
    `• Pre-Camp Swim Classifications Completed (Aggregate Count): ${s.preCampSwimChecksCompletedCount}/${ev.totalCampersExpected} (${ev.swimChecksRemainingGap} remaining for Sunday HMSR pool check)`,
    `• HMSR Dining Hall Special-Dietary Forms Submitted (Aggregate Count Only — Zero PII): ${s.diningHallDietaryFormsSubmittedCount}`,
    `• Council Campership Applications Submitted Ahead of Deadline: ${s.campershipApplicationsSubmitted ? 'Submitted ✓' : 'N/A or Pending'}`,
    `• Trading Post, Handicraft Fee & Packing Guidance Shared with Families: ${s.tradingPostAndFeeGuidanceShared ? 'Shared ✓' : 'Pending'}`,
  ].join('\n');
}

// ============================================================================
// 7. 2027 YOUTH LEADERSHIP, BOARDS OF REVIEW, CUB DO-YOUR-BEST & OA REFEREE
// ============================================================================

export interface Governance2027Ruling {
  id: string;
  shortTitle: string;
  categoryLabel: string;
  verdictBadge: string;
  rulingSummary: string;
  citation: string;
  leaderShareText: string;
}

export const GOVERNANCE_2027_RULINGS: readonly Governance2027Ruling[] = [
  {
    id: 'scout-led-plc-and-adult-role',
    shortTitle: 'Patrol Method & PLC Authority',
    categoryLabel: 'Youth-Led Troop Operations',
    verdictBadge: 'YOUTH PLAN & LEAD • ZERO HAZING',
    rulingSummary:
      'In Scouts BSA, the Patrol Leaders Council (PLC) plans and runs meetings and campouts with adult leaders coaching safety and policy boundaries. Initiations, hazing, secret troop rituals, or youth-imposed physical punishments (push-ups, laps) are strictly prohibited under Youth Protection / SAFEguarding.',
    citation: 'Guide to Safe Scouting — Youth Leadership & Anti-Hazing Policy',
    leaderShareText:
      'Patrol Method & SAFEguarding Rule: The youth PLC plans and leads troop activities with adult safety coaching; hazing, initiations, and physical discipline are strictly prohibited.',
  },
  {
    id: 'boards-of-review-and-appeals-gta-8',
    shortTitle: 'Rank Boards of Review (GTA 8.0)',
    categoryLabel: 'Scouts BSA Advancement Governance',
    verdictBadge: '3–6 COMMITTEE ADULTS 21+ • NOT A RETEST',
    rulingSummary:
      'Troop rank Boards of Review consist of 3 to 6 registered committee members age 21+. Scoutmasters, Assistant Scoutmasters, and the Scout’s parents/guardians may never sit on the board. A Board of Review is a supportive conversation—never a retest of signed-off skills—and a Scout cannot be turned away solely over missing uniform items.',
    citation: 'Guide to Advancement — Section 8.0.0.1 to 8.0.1.5',
    leaderShareText:
      'GTA 8.0 Board of Review Rule: 3–6 committee members (21+); no SM/ASMs or parents on the board; never retest signed-off skills or block a BOR over uniform pieces.',
  },
  {
    id: 'cub-scout-advancement-do-your-best',
    shortTitle: 'Cub Scout "Do Your Best" (GTA 4.1)',
    categoryLabel: 'Cub Scout Pack Advancement',
    verdictBadge: 'DO YOUR BEST • IMMEDIATE RECOGNITION',
    rulingSummary:
      'In Cub Scouting, "Do Your Best" is the sole performance standard as judged by the Den Leader or parent/adult partner. Packs must never add extra skill tests or withhold belt loops/pins until end-of-year banquets—present adventure loops promptly at den or pack meetings to keep youth momentum high.',
    citation: 'Guide to Advancement — Section 4.1.0.4 ("Do Your Best")',
    leaderShareText:
      'GTA 4.1 Cub Advancement Rule: "Do Your Best" is the official standard—no extra retesting, and award adventure loops promptly rather than holding recognition until spring.',
  },
  {
    id: 'uniform-insignia-and-ceremonies',
    shortTitle: 'Uniforms, Flags & Indoor Flames',
    categoryLabel: 'Ceremonies & Guide to Insignia',
    verdictBadge: 'CHECK HOST FIRE CODE FOR CANDLES',
    rulingSummary:
      'Courts of Honor and Blue & Gold ceremonies follow the Guide to Awards and Insignia and U.S. Flag Code (U.S. flag always on its own right / audience left). Indoor candle or ceremonial flame lighting requires explicit Chartered Organization / venue fire-marshal permission—keep LED candles ready for church fellowship halls.',
    citation: 'Guide to Awards and Insignia & Guide to Safe Scouting (Indoor Ceremonies)',
    leaderShareText:
      'Ceremony & Venue Safety Rule: Place the U.S. flag on its own right (audience left), and use battery/LED ceremonial candles indoors unless the host venue explicitly permits open flames.',
  },
  {
    id: 'order-of-the-arrow-unit-elections',
    shortTitle: 'OA Unit Elections & Quorum',
    categoryLabel: 'Order of the Arrow & Camping Nights',
    verdictBadge: '50% YOUTH QUORUM + FIRST CLASS + 15 NIGHTS',
    rulingSummary:
      'Annual OA unit elections must be conducted by a trained Lodge/Chapter election team with at least 50% of active registered youth under 21 present. Eligible youth candidates hold First Class rank (or equivalent) and at least 15 nights of Scouting camping within the prior 2 years (including one 5-night long-term resident camp).',
    citation: 'Order of the Arrow Guide for Officers and Advisers',
    leaderShareText:
      'OA Election Rule: At least 50% of active registered youth must be present for an official election; candidates need First Class rank and 15 camping nights in 2 years (including one long-term camp).',
  },
];

export function getGovernance2027Ruling(topicId: string): Governance2027Ruling {
  return (
    GOVERNANCE_2027_RULINGS.find((r) => r.id === topicId) || GOVERNANCE_2027_RULINGS[0]
  );
}
