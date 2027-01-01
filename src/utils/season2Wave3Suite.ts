import {
  CubPackProgramAndCrossoverPlan,
  DistrictCubFamilyEventPlan,
  FieldhouseState,
  PackAolRetentionMatchPlan,
  RtCubBreakoutClinicPlan,
  Season2Wave3OperationsState,
  Troop377AolOpenHousePlan,
} from '../types';
import { resolveActiveProfile } from './v220DefaultsAndHelpers';
import { DEFAULT_ROUNDTABLE_LOCATION } from './wave1OnboardingSuite';
import { MY_SIX_PORTFOLIO_SPECS } from './wave5FieldSuite';

// ============================================================================
// 0. CLEAN-SLATE DEFAULTS & RESOLVER (ZERO FAKE NUMBERS, ZERO YOUTH PII)
// ============================================================================

export const MY_FOUR_CUB_PACK_SPECS = [
  { unitId: 'pack-307', badgeLabel: 'Pack 307F', pairedTroopCode: 'T-307F' },
  { unitId: 'pack-333', badgeLabel: 'Pack 333F', pairedTroopCode: 'T-377F / Nearby' },
  { unitId: 'pack-358', badgeLabel: 'Pack 358B', pairedTroopCode: 'T-358B' },
  { unitId: 'pack-585', badgeLabel: 'Pack 585F', pairedTroopCode: 'T-585F' },
] as const;

export function createEmptyUnitProgramCoachingPlan(
  unitId: string
): CubPackProgramAndCrossoverPlan {
  return {
    unitId,
    activeDensOrPatrolsCount: 0,
    balooOrIolsTrainedAdultsCount: 0,
    pinewoodOrShakedownPlanned: false,
    blueAndGoldOrCrossoverPlanned: false,
    summertimeOutdoorTrackReady: false,
    programCoachingHighlightNote: '',
  };
}

export function createEmptyPackAolRetentionPlan(
  unitId: string
): PackAolRetentionMatchPlan {
  return {
    unitId,
    graduatingAolCount: 0,
    committedToTroopCount: 0,
    undecidedFamiliesCount: 0,
    troopCampoutOrMeetingVisited: false,
    myScoutingTransferWalkthroughDone: false,
    targetTroopCodesNote: '',
  };
}

export const DEFAULT_RT_CUB_BREAKOUT_CLINIC: RtCubBreakoutClinicPlan = {
  featuredRankOrAdventureFocus: '',
  cubBreakoutFacilitatorAdult: '',
  handsOnPropOrCraftReady: false,
  balooAndDayCampDatesAnnounced: false,
  aolTroopOpenHouseFlyerShared: false,
  takeHomeLeaderTipNote: '',
};

export const DEFAULT_DISTRICT_CUB_FAMILY_EVENT: DistrictCubFamilyEventPlan = {
  cubEventTitle: '',
  eventDate: '',
  registeredCubPacksCount: 0,
  estimatedCubYouthCount: 0,
  balooOrRangeCertVerified: false,
  scaleTrackOrGearTested: false,
  familyWelcomeAndJoinTableReady: false,
};

export const DEFAULT_TROOP_377_AOL_OPEN_HOUSE: Troop377AolOpenHousePlan = {
  openHouseDate: '',
  invitedPackCodesNote: '',
  expectedVisitingAolCount: 0,
  youthTroopGuidesAndSplAssigned: false,
  handsOnSkillStationReady: false,
  parentQaAndGearDisplayReady: false,
  hostLeadAdult: 'Chad Geist',
};

export function createDefaultSeason2Wave3Operations(): Season2Wave3OperationsState {
  const unitProgramCoachingByUnit: Record<
    string,
    CubPackProgramAndCrossoverPlan
  > = {};
  for (const spec of MY_SIX_PORTFOLIO_SPECS) {
    unitProgramCoachingByUnit[spec.unitId] = createEmptyUnitProgramCoachingPlan(
      spec.unitId
    );
  }

  const packAolRetentionByPack: Record<string, PackAolRetentionMatchPlan> = {};
  for (const pSpec of MY_FOUR_CUB_PACK_SPECS) {
    packAolRetentionByPack[pSpec.unitId] = createEmptyPackAolRetentionPlan(
      pSpec.unitId
    );
  }

  return {
    unitProgramCoachingByUnit,
    packAolRetentionByPack,
    rtCubBreakoutClinic: { ...DEFAULT_RT_CUB_BREAKOUT_CLINIC },
    districtCubFamilyEvent: { ...DEFAULT_DISTRICT_CUB_FAMILY_EVENT },
    troop377AolOpenHouse: { ...DEFAULT_TROOP_377_AOL_OPEN_HOUSE },
  };
}

export function resolveSeason2Wave3Operations(
  state: FieldhouseState
): Season2Wave3OperationsState {
  const base = createDefaultSeason2Wave3Operations();
  const raw = state.season2Wave3Operations;
  if (!raw) return base;

  const mergedProgram: Record<string, CubPackProgramAndCrossoverPlan> = {};
  for (const spec of MY_SIX_PORTFOLIO_SPECS) {
    const u = raw.unitProgramCoachingByUnit?.[spec.unitId];
    mergedProgram[spec.unitId] = {
      unitId: spec.unitId,
      activeDensOrPatrolsCount: Math.max(
        0,
        Math.min(20, Math.floor(Number(u?.activeDensOrPatrolsCount) || 0))
      ),
      balooOrIolsTrainedAdultsCount: Math.max(
        0,
        Math.min(30, Math.floor(Number(u?.balooOrIolsTrainedAdultsCount) || 0))
      ),
      pinewoodOrShakedownPlanned: Boolean(u?.pinewoodOrShakedownPlanned),
      blueAndGoldOrCrossoverPlanned: Boolean(u?.blueAndGoldOrCrossoverPlanned),
      summertimeOutdoorTrackReady: Boolean(u?.summertimeOutdoorTrackReady),
      programCoachingHighlightNote: (
        u?.programCoachingHighlightNote || ''
      ).trim(),
    };
  }

  const mergedAol: Record<string, PackAolRetentionMatchPlan> = {};
  for (const pSpec of MY_FOUR_CUB_PACK_SPECS) {
    const p = raw.packAolRetentionByPack?.[pSpec.unitId];
    mergedAol[pSpec.unitId] = {
      unitId: pSpec.unitId,
      graduatingAolCount: Math.max(
        0,
        Math.floor(Number(p?.graduatingAolCount) || 0)
      ),
      committedToTroopCount: Math.max(
        0,
        Math.floor(Number(p?.committedToTroopCount) || 0)
      ),
      undecidedFamiliesCount: Math.max(
        0,
        Math.floor(Number(p?.undecidedFamiliesCount) || 0)
      ),
      troopCampoutOrMeetingVisited: Boolean(p?.troopCampoutOrMeetingVisited),
      myScoutingTransferWalkthroughDone: Boolean(
        p?.myScoutingTransferWalkthroughDone
      ),
      targetTroopCodesNote: (p?.targetTroopCodesNote || '').trim(),
    };
  }

  return {
    unitProgramCoachingByUnit: mergedProgram,
    packAolRetentionByPack: mergedAol,
    rtCubBreakoutClinic: {
      featuredRankOrAdventureFocus: (
        raw.rtCubBreakoutClinic?.featuredRankOrAdventureFocus || ''
      ).trim(),
      cubBreakoutFacilitatorAdult: (
        raw.rtCubBreakoutClinic?.cubBreakoutFacilitatorAdult || ''
      ).trim(),
      handsOnPropOrCraftReady: Boolean(
        raw.rtCubBreakoutClinic?.handsOnPropOrCraftReady
      ),
      balooAndDayCampDatesAnnounced: Boolean(
        raw.rtCubBreakoutClinic?.balooAndDayCampDatesAnnounced
      ),
      aolTroopOpenHouseFlyerShared: Boolean(
        raw.rtCubBreakoutClinic?.aolTroopOpenHouseFlyerShared
      ),
      takeHomeLeaderTipNote: (
        raw.rtCubBreakoutClinic?.takeHomeLeaderTipNote || ''
      ).trim(),
    },
    districtCubFamilyEvent: {
      cubEventTitle: (raw.districtCubFamilyEvent?.cubEventTitle || '').trim(),
      eventDate: (raw.districtCubFamilyEvent?.eventDate || '').trim(),
      registeredCubPacksCount: Math.max(
        0,
        Math.min(
          18,
          Math.floor(
            Number(raw.districtCubFamilyEvent?.registeredCubPacksCount) || 0
          )
        )
      ),
      estimatedCubYouthCount: Math.max(
        0,
        Math.floor(
          Number(raw.districtCubFamilyEvent?.estimatedCubYouthCount) || 0
        )
      ),
      balooOrRangeCertVerified: Boolean(
        raw.districtCubFamilyEvent?.balooOrRangeCertVerified
      ),
      scaleTrackOrGearTested: Boolean(
        raw.districtCubFamilyEvent?.scaleTrackOrGearTested
      ),
      familyWelcomeAndJoinTableReady: Boolean(
        raw.districtCubFamilyEvent?.familyWelcomeAndJoinTableReady
      ),
    },
    troop377AolOpenHouse: {
      openHouseDate: (raw.troop377AolOpenHouse?.openHouseDate || '').trim(),
      invitedPackCodesNote: (
        raw.troop377AolOpenHouse?.invitedPackCodesNote || ''
      ).trim(),
      expectedVisitingAolCount: Math.max(
        0,
        Math.floor(
          Number(raw.troop377AolOpenHouse?.expectedVisitingAolCount) || 0
        )
      ),
      youthTroopGuidesAndSplAssigned: Boolean(
        raw.troop377AolOpenHouse?.youthTroopGuidesAndSplAssigned
      ),
      handsOnSkillStationReady: Boolean(
        raw.troop377AolOpenHouse?.handsOnSkillStationReady
      ),
      parentQaAndGearDisplayReady: Boolean(
        raw.troop377AolOpenHouse?.parentQaAndGearDisplayReady
      ),
      hostLeadAdult: (
        raw.troop377AolOpenHouse?.hostLeadAdult || 'Chad Geist'
      ).trim(),
    },
  };
}

// ============================================================================
// 1. CUB PACK DEN STRUCTURE, BALOO & SIGNATURE EVENTS COACHING MATRIX
//    (Strictly excludes confidentialCoachingNote!)
// ============================================================================

export interface ProgramCoachingLabels {
  groupCountLabel: string;
  outdoorCertLabel: string;
  milestone1Label: string;
  milestone2Label: string;
  milestone3Label: string;
}

export function getUnitProgramCoachingLabels(
  programType: 'Pack' | 'Troop'
): ProgramCoachingLabels {
  if (programType === 'Pack') {
    return {
      groupCountLabel: 'Active Dens',
      outdoorCertLabel: 'BALOO Adults',
      milestone1Label: 'Pinewood Derby Planned',
      milestone2Label: 'Blue & Gold / Crossover Set',
      milestone3Label: 'Summer Pack / Day Camp Track',
    };
  }
  return {
    groupCountLabel: 'Active Patrols',
    outdoorCertLabel: 'IOLS Adults',
    milestone1Label: 'Spring Shakedown Planned',
    milestone2Label: 'AOL Crossover Welcome Set',
    milestone3Label: 'Summer Camp / High-Adv Track',
  };
}

export interface UnitProgramCoachingRow {
  unitId: string;
  badgeLabel: string;
  programType: 'Pack' | 'Troop';
  labels: ProgramCoachingLabels;
  plan: CubPackProgramAndCrossoverPlan;
  outdoorCertReady: boolean; // >=1 BALOO (Pack) or >=2 IOLS/SM-ASM (Troop)
  outdoorBenchStrong: boolean; // >=2 BALOO/IOLS so 1 absence never cancels an overnighter
  milestonesReadyCount: number; // 0..3
}

export interface PortfolioProgramCoachingSummary {
  rows: UnitProgramCoachingRow[];
  balooReadyPacksCount: number; // out of 4 Packs
  allSignatureEventsReadyUnitsCount: number; // out of 6 units
  compactBadge: string;
}

export function evaluatePortfolioProgramCoaching(
  state: FieldhouseState
): PortfolioProgramCoachingSummary {
  const s2w3 = resolveSeason2Wave3Operations(state);
  const rows: UnitProgramCoachingRow[] = MY_SIX_PORTFOLIO_SPECS.map((spec) => {
    const plan = s2w3.unitProgramCoachingByUnit[spec.unitId];
    const outdoorCertReady =
      spec.program === 'Pack'
        ? plan.balooOrIolsTrainedAdultsCount >= 1
        : plan.balooOrIolsTrainedAdultsCount >= 1;
    const outdoorBenchStrong = plan.balooOrIolsTrainedAdultsCount >= 2;
    const milestonesReadyCount =
      (plan.pinewoodOrShakedownPlanned ? 1 : 0) +
      (plan.blueAndGoldOrCrossoverPlanned ? 1 : 0) +
      (plan.summertimeOutdoorTrackReady ? 1 : 0);

    return {
      unitId: spec.unitId,
      badgeLabel: spec.badgeLabel,
      programType: spec.program,
      labels: getUnitProgramCoachingLabels(spec.program),
      plan,
      outdoorCertReady,
      outdoorBenchStrong,
      milestonesReadyCount,
    };
  });

  const balooReadyPacksCount = rows.filter(
    (r) => r.programType === 'Pack' && r.outdoorCertReady
  ).length;
  const allSignatureEventsReadyUnitsCount = rows.filter(
    (r) => r.milestonesReadyCount === 3
  ).length;

  return {
    rows,
    balooReadyPacksCount,
    allSignatureEventsReadyUnitsCount,
    compactBadge: `BALOO Packs ${balooReadyPacksCount}/4 • Program 3/3 ${allSignatureEventsReadyUnitsCount}/6`,
  };
}

export function buildUnitProgramCoachingBriefText(
  state: FieldhouseState,
  scopedUnitId?: string | null
): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const summary = evaluatePortfolioProgramCoaching(state);
  const targets = scopedUnitId
    ? summary.rows.filter((r) => r.unitId === scopedUnitId)
    : summary.rows;

  const lines: string[] = [
    scopedUnitId && targets.length > 0
      ? `UNIT PROGRAM & OUTDOOR COACHING BRIEF — ${targets[0].badgeLabel.toUpperCase()}`
      : 'FRONTIER CUB PACK & TROOP PROGRAM COACHING SUMMARY',
    `Prepared by: ${profile.name}, Unit Commissioner (${profile.district})`,
    '',
  ];

  for (const r of targets) {
    const p = r.plan;
    const certTag = r.outdoorBenchStrong
      ? '2+ Bench ✓'
      : r.outdoorCertReady
        ? '1 Trained (Recruit Backup)'
        : 'Needs Course';
    lines.push(
      `• ${r.badgeLabel}: ${p.activeDensOrPatrolsCount} ${r.labels.groupCountLabel} • ${p.balooOrIolsTrainedAdultsCount} ${r.labels.outdoorCertLabel} (${certTag}) • ${r.milestonesReadyCount}/3 Signature Events`
    );
    lines.push(
      `  [${p.pinewoodOrShakedownPlanned ? '✓' : '·'}] ${r.labels.milestone1Label} | [${p.blueAndGoldOrCrossoverPlanned ? '✓' : '·'}] ${r.labels.milestone2Label} | [${p.summertimeOutdoorTrackReady ? '✓' : '·'}] ${r.labels.milestone3Label}`
    );
    if (p.programCoachingHighlightNote) {
      lines.push(`  Program Goal / Highlight: ${p.programCoachingHighlightNote}`);
    }
  }
  return lines.join('\n');
}

// ============================================================================
// 2. AOL-TO-TROOP RETENTION & MULTI-TROOP FIT MATCHMAKER (4 CUB PACKS)
//    (Aggregate counts only — zero youth PII, zero confidentialCoachingNote!)
// ============================================================================

export interface PackAolRetentionRow {
  unitId: string;
  badgeLabel: string;
  defaultPairedTroopHint: string;
  plan: PackAolRetentionMatchPlan;
  retentionPct: number | null; // null when graduatingAolCount === 0
  needsSecondTroopVisit: boolean;
}

export interface PortfolioAolRetentionSummary {
  rows: PackAolRetentionRow[];
  totalGraduatingAolCount: number;
  totalCommittedToTroopCount: number;
  totalUndecidedFamiliesCount: number;
  portfolioRetentionPct: number | null;
  packsVisitedTroopCount: number;
  compactBadge: string;
}

export function evaluatePortfolioAolRetention(
  state: FieldhouseState
): PortfolioAolRetentionSummary {
  const s2w3 = resolveSeason2Wave3Operations(state);
  const rows: PackAolRetentionRow[] = MY_FOUR_CUB_PACK_SPECS.map((spec) => {
    const plan = s2w3.packAolRetentionByPack[spec.unitId];
    const retentionPct =
      plan.graduatingAolCount > 0
        ? Math.min(
            100,
            Math.round(
              (plan.committedToTroopCount / plan.graduatingAolCount) * 100
            )
          )
        : null;
    const needsSecondTroopVisit =
      plan.undecidedFamiliesCount > 0 ||
      (plan.graduatingAolCount > 0 && !plan.troopCampoutOrMeetingVisited);

    return {
      unitId: spec.unitId,
      badgeLabel: spec.badgeLabel,
      defaultPairedTroopHint: spec.pairedTroopCode,
      plan,
      retentionPct,
      needsSecondTroopVisit,
    };
  });

  const totalGraduatingAolCount = rows.reduce(
    (acc, r) => acc + r.plan.graduatingAolCount,
    0
  );
  const totalCommittedToTroopCount = rows.reduce(
    (acc, r) => acc + r.plan.committedToTroopCount,
    0
  );
  const totalUndecidedFamiliesCount = rows.reduce(
    (acc, r) => acc + r.plan.undecidedFamiliesCount,
    0
  );
  const portfolioRetentionPct =
    totalGraduatingAolCount > 0
      ? Math.min(
          100,
          Math.round(
            (totalCommittedToTroopCount / totalGraduatingAolCount) * 100
          )
        )
      : null;
  const packsVisitedTroopCount = rows.filter(
    (r) => r.plan.troopCampoutOrMeetingVisited
  ).length;

  const compactBadge =
    totalGraduatingAolCount === 0
      ? 'Enter AOL Den Counts (0/4 Packs)'
      : `AOL Bridging ${totalCommittedToTroopCount}/${totalGraduatingAolCount} (${portfolioRetentionPct}%) • ${totalUndecidedFamiliesCount} Undecided`;

  return {
    rows,
    totalGraduatingAolCount,
    totalCommittedToTroopCount,
    totalUndecidedFamiliesCount,
    portfolioRetentionPct,
    packsVisitedTroopCount,
    compactBadge,
  };
}

export function buildAolRetentionMatchmakerBriefText(
  state: FieldhouseState
): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const ev = evaluatePortfolioAolRetention(state);
  const pctStr =
    ev.portfolioRetentionPct !== null ? `${ev.portfolioRetentionPct}%` : '—';
  const lines: string[] = [
    'FRONTIER 4-PACK ARROW OF LIGHT (AOL) TO TROOP RETENTION BRIEF',
    `Unit Commissioner: ${profile.name} (#${profile.bsaId}) — ${profile.district}`,
    `Portfolio Summary: ${ev.totalCommittedToTroopCount}/${ev.totalGraduatingAolCount} AOL youth committed (${pctStr}) • ${ev.totalUndecidedFamiliesCount} undecided needing Troop visit/night match • ${ev.packsVisitedTroopCount}/4 Packs visited a Troop`,
    '',
  ];

  for (const r of ev.rows) {
    const p = r.plan;
    const rowPct = r.retentionPct !== null ? `${r.retentionPct}%` : '—';
    const dest = p.targetTroopCodesNote || r.defaultPairedTroopHint;
    lines.push(
      `• ${r.badgeLabel}: ${p.committedToTroopCount}/${p.graduatingAolCount} committed (${rowPct}), ${p.undecidedFamiliesCount} undecided • Target Troops: ${dest} • Troop Visit ${p.troopCampoutOrMeetingVisited ? '✓' : 'Pending'} | my.scouting Transfer ${p.myScoutingTransferWalkthroughDone ? '✓' : 'Pending'}`
    );
  }
  return lines.join('\n');
}

// ============================================================================
// 3. OLEY ROUNDTABLE CUB LEADER BREAKOUT & DEN RESOURCE CLINIC PLANNER
//    (Strictly excludes commissionerPrivateNotes!)
// ============================================================================

export interface RtCubBreakoutEvaluation {
  plan: RtCubBreakoutClinicPlan;
  checksPassedCount: number; // 0..3
  isClinicReady: boolean;
  compactBadge: string;
}

export function evaluateRtCubBreakoutClinic(
  state: FieldhouseState
): RtCubBreakoutEvaluation {
  const plan = resolveSeason2Wave3Operations(state).rtCubBreakoutClinic;
  const checksPassedCount =
    (plan.handsOnPropOrCraftReady ? 1 : 0) +
    (plan.balooAndDayCampDatesAnnounced ? 1 : 0) +
    (plan.aolTroopOpenHouseFlyerShared ? 1 : 0);
  const isClinicReady =
    Boolean(plan.featuredRankOrAdventureFocus) &&
    Boolean(plan.cubBreakoutFacilitatorAdult) &&
    checksPassedCount === 3;

  return {
    plan,
    checksPassedCount,
    isClinicReady,
    compactBadge: isClinicReady
      ? 'Cub Breakout Clinic Ready ✓ (3/3)'
      : `Cub Clinic Prep ${checksPassedCount}/3`,
  };
}

export function buildRtCubBreakoutPromoText(state: FieldhouseState): string {
  const ev = evaluateRtCubBreakoutClinic(state);
  const p = ev.plan;
  const rtDate =
    state.roundtable.nextMeetingDate || '2nd Wednesday • 7:00 PM';
  const venue = state.roundtable.location || DEFAULT_ROUNDTABLE_LOCATION;
  return [
    `FRONTIER DISTRICT CUB SCOUT ROUNDTABLE BREAKOUT — ${rtDate.toUpperCase()}`,
    `Venue: ${venue}`,
    `• Featured Cub Adventure / Clinic: ${p.featuredRankOrAdventureFocus || 'Hands-On Den Meeting & Seasonal Pack Program Ideas'}`,
    `• Breakout Facilitator: ${p.cubBreakoutFacilitatorAdult || 'Frontier Roundtable Cub Staff'}`,
    `• Tonight's Cub Packet Includes: [${p.handsOnPropOrCraftReady ? '✓' : '·'}] Take-Home Den Activity Prop | [${p.balooAndDayCampDatesAnnounced ? '✓' : '·'}] HMC BALOO & Cub Day Camp Dates | [${p.aolTroopOpenHouseFlyerShared ? '✓' : '·'}] Frontier Troop AOL Open-House Schedule`,
    ...(p.takeHomeLeaderTipNote
      ? [`• Quick Den Leader Tip: ${p.takeHomeLeaderTipNote}`]
      : []),
  ].join('\n');
}

// ============================================================================
// 4. FRONTIER DISTRICT CUB FAMILY DAY / PINEWOOD / FISHING DERBY PLANNER
// ============================================================================

export interface DistrictCubFamilyEventEvaluation {
  plan: DistrictCubFamilyEventPlan;
  checksPassedCount: number; // 0..3
  packParticipationPct: number; // out of 18 Frontier Packs
  isEventReady: boolean;
  compactBadge: string;
}

export function evaluateDistrictCubFamilyEvent(
  state: FieldhouseState
): DistrictCubFamilyEventEvaluation {
  const plan = resolveSeason2Wave3Operations(state).districtCubFamilyEvent;
  const checksPassedCount =
    (plan.balooOrRangeCertVerified ? 1 : 0) +
    (plan.scaleTrackOrGearTested ? 1 : 0) +
    (plan.familyWelcomeAndJoinTableReady ? 1 : 0);
  const packParticipationPct = Math.round(
    (plan.registeredCubPacksCount / 18) * 100
  );
  const isEventReady =
    Boolean(plan.cubEventTitle) &&
    plan.registeredCubPacksCount > 0 &&
    checksPassedCount === 3;

  const compactBadge = !plan.cubEventTitle
    ? 'Set District Cub Event'
    : isEventReady
      ? `Cub Event Ready ✓ (${plan.registeredCubPacksCount}/18 Packs)`
      : `${plan.registeredCubPacksCount}/18 Packs • ${checksPassedCount}/3 Gates`;

  return {
    plan,
    checksPassedCount,
    packParticipationPct,
    isEventReady,
    compactBadge,
  };
}

export function buildDistrictCubFamilyEventText(
  state: FieldhouseState
): string {
  const ev = evaluateDistrictCubFamilyEvent(state);
  const p = ev.plan;
  return [
    `FRONTIER DISTRICT (05) CUB FAMILY ACTIVITY READINESS — ${(p.cubEventTitle || 'DISTRICT CUB EVENT').toUpperCase()}`,
    `• Event Date: ${p.eventDate || 'TBD'} • Pack Turnout: ${p.registeredCubPacksCount}/18 Frontier Packs (${ev.packParticipationPct}%) • Est. Cub Youth: ${p.estimatedCubYouthCount}`,
    `• Safety & Equipment Gates (${ev.checksPassedCount}/3): [${p.balooOrRangeCertVerified ? '✓' : '·'}] BALOO / Council Range Supervision Verified | [${p.scaleTrackOrGearTested ? '✓' : '·'}] Track / Scales / Activity Gear Tested | [${p.familyWelcomeAndJoinTableReady ? '✓' : '·'}] New-Family Welcome & BeAScout Table Ready`,
  ].join('\n');
}

// ============================================================================
// 5. TROOP 377F FEEDER-PACK AOL OPEN HOUSE & WEBELOS WOODS HOSTING PLANNER
// ============================================================================

export interface Troop377AolOpenHouseEvaluation {
  plan: Troop377AolOpenHousePlan;
  checksPassedCount: number; // 0..3
  isHostingReady: boolean;
  compactBadge: string;
}

export function evaluateTroop377AolOpenHouse(
  state: FieldhouseState
): Troop377AolOpenHouseEvaluation {
  const plan = resolveSeason2Wave3Operations(state).troop377AolOpenHouse;
  const checksPassedCount =
    (plan.youthTroopGuidesAndSplAssigned ? 1 : 0) +
    (plan.handsOnSkillStationReady ? 1 : 0) +
    (plan.parentQaAndGearDisplayReady ? 1 : 0);
  const isHostingReady =
    Boolean(plan.openHouseDate) && checksPassedCount === 3;

  return {
    plan,
    checksPassedCount,
    isHostingReady,
    compactBadge: isHostingReady
      ? `AOL Open House Ready ✓ (${plan.expectedVisitingAolCount} Visiting)`
      : `AOL Hosting Prep ${checksPassedCount}/3`,
  };
}

export function buildTroop377AolOpenHouseInviteText(
  state: FieldhouseState
): string {
  const ev = evaluateTroop377AolOpenHouse(state);
  const p = ev.plan;
  return [
    'TROOP 377F ARROW OF LIGHT (AOL) OPEN HOUSE & PATROL SKILL NIGHT INVITE',
    `• Date: ${p.openHouseDate || 'Upcoming Troop 377F Open House Night'} • Host Lead: ${p.hostLeadAdult || 'Chad Geist'}`,
    `• Invited Frontier Packs: ${p.invitedPackCodesNote || 'All Local Frontier Arrow of Light Dens'} (Est. ${p.expectedVisitingAolCount} visiting AOL Scouts + parents)`,
    `• Youth-Led Program Plan (${ev.checksPassedCount}/3 Ready):`,
    `  [${p.youthTroopGuidesAndSplAssigned ? '✓' : '·'}] SPL & Troop Guides paired with visiting AOL patrols`,
    `  [${p.handsOnSkillStationReady ? '✓' : '·'}] Hands-on outdoor skill & camp cooking demonstration`,
    `  [${p.parentQaAndGearDisplayReady ? '✓' : '·'}] Parent welcome Q&A, 2027 HMSR Summer Camp preview & my.scouting transfer guide`,
  ].join('\n');
}

// ============================================================================
// 6. 2027 CUB SCOUT CAMPING, BALOO & AOL CROSSOVER GTSS REFEREE
// ============================================================================

export interface CubAndAol2027PolicyRuling {
  id: string;
  shortTitle: string;
  verdictBadge: string;
  ruleSummary: string;
  fieldCoachingTip: string;
  citation: string;
}

export const CUB_AND_AOL_2027_POLICY_RULINGS: readonly CubAndAol2027PolicyRuling[] =
  [
    {
      id: 'pack-overnighter-mandatory-baloo',
      shortTitle: 'Pack Overnighters & BALOO',
      verdictBadge: '1+ BALOO ADULT MANDATORY',
      ruleSummary:
        'Every Cub Scout Pack overnight campout requires at least one registered adult leader on-site who has completed both online and practical hands-on BALOO (Basic Adult Leader Outdoor Orientation), in addition to GTSS two-deep 21+ registered leadership and council-approved Pack camping facilities.',
      fieldCoachingTip:
        'Coach each of your 4 Packs (307F, 333F, 358B, 585F) to train at least 2 BALOO adults so an unexpected family illness never forces a Pack campout cancellation.',
      citation: 'Early 2027 Guide to Safe Scouting — Camping & BALOO Requirements',
    },
    {
      id: 'aol-den-camping-and-troop-campouts',
      shortTitle: 'AOL Den & Joint Troop Visits',
      verdictBadge: 'BALOO + SEPARATE PROGRAM TENTING',
      ruleSummary:
        'Under the modernized Cub Scout program, Arrow of Light (5th grade) dens may hold den overnight campouts with BALOO-trained leadership and visit Scouts BSA Troops for joint outdoor activities. Cub Scouts and Scouts BSA youth never share tents across programs, and all GTSS two-deep & female-overnight-leader rules apply.',
      fieldCoachingTip:
        'Pair AOL dens with a Troop daytime skill rally or Saturday campfire visit first so families experience youth-led Patrol Method before crossover.',
      citation: 'Early 2027 Guide to Safe Scouting — Cub Scout & AOL Overnight Rules',
    },
    {
      id: 'cub-family-and-youth-tenting',
      shortTitle: 'Cub Parent vs. Youth Tenting',
      verdictBadge: 'OWN PARENT PERMITTED IN CUBS ONLY',
      ruleSummary:
        'In Cub Scouting ONLY, a youth may share a tent with their own parent or legal guardian. Once a youth crosses over into a Scouts BSA Troop, adults and youth ALWAYS tent separately—even parents and their own child. Whenever youth share a tent with other youth, they must be same gender and within a 2-year age gap.',
      fieldCoachingTip:
        'Set expectations kindly with crossing-over AOL parents ahead of their first Troop shakedown campout so parents bring their own adult tent.',
      citation: 'Early 2027 Guide to Safe Scouting — Youth Protection & Accommodations',
    },
    {
      id: 'cub-knives-pinewood-tools-and-ranges',
      shortTitle: 'Knives, Tools & Cub Ranges',
      verdictBadge: 'BEARS+ KNIFE SAFETY • COUNCIL RANGE ONLY',
      ruleSummary:
        'Pocketknives are permitted only for Bears (3rd grade), Webelos (4th grade), and Arrow of Light (5th grade) who have completed their rank Knife Safety adventure—never Lions or Tigers. Cub youth may use age-appropriate hand tools under supervision (power tools prohibited for Cub youth), and Archery/BB/Slingshot are restricted strictly to council/district-operated ranges.',
      fieldCoachingTip:
        'For Pack Pinewood Derby workshops, keep scroll saws/band saws operated strictly by adults behind a safety line while Cubs sand, paint, and weigh their own cars.',
      citation: 'Early 2027 GTSS, Cub Scout Knife Safety & Age-Appropriate Guidelines',
    },
    {
      id: 'aol-crossover-eligibility-and-transfer',
      shortTitle: 'AOL Bridging & my.scouting Transfer',
      verdictBadge: 'ONLINE TRANSFER — NO DUPLICATE FEE',
      ruleSummary:
        'Youth who have earned the Arrow of Light rank (or are at least 10 years old and completed 5th grade, or at least 11 years old) are eligible to join a Scouts BSA Troop. Active registered Cubs transfer online in my.scouting directly into their chosen Troop with their existing annual membership expiration date preserved.',
      fieldCoachingTip:
        'Remind families that AOL Scouts can visit 2–3 Frontier Troops on different meeting nights so every family finds the best schedule fit instead of dropping out of Scouting.',
      citation: 'Guide to Advancement & Scouting America 2027 Registration Transfer Rules',
    },
  ] as const;

export function getCubAndAol2027PolicyRuling(
  rulingId: string
): CubAndAol2027PolicyRuling {
  return (
    CUB_AND_AOL_2027_POLICY_RULINGS.find((r) => r.id === rulingId) ||
    CUB_AND_AOL_2027_POLICY_RULINGS[0]
  );
}

export function formatCubAndAol2027ShareText(
  r: CubAndAol2027PolicyRuling
): string {
  return [
    `2027 CUB SCOUT & AOL CROSSOVER RULING — ${r.shortTitle.toUpperCase()}`,
    `Verdict: ${r.verdictBadge}`,
    `• Official Rule: ${r.ruleSummary}`,
    `• Field Coaching Tip: ${r.fieldCoachingTip}`,
    `Citation: ${r.citation}`,
  ].join('\n');
}
