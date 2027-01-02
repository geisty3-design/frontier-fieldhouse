import {
  CommissionerDegreeProgressPlan,
  DistrictAwardOfMeritWorksheet,
  DistrictFlyerChannelItem,
  FieldhouseState,
  HmsrDailyLeaderCheckInItem,
  HmsrMedicalAndHeatSafetyAudit,
  HmsrPartialWeekAdultShift,
  RecentFieldEditLogEntry,
  Season2Wave6OperationsState,
  Season2Wave7OperationsState,
  Season2Wave8OperationsState,
  Season2Wave9OperationsState,
  Troop377AdultTrainingRecord,
  Troop377ScoutSundayAndCharterPlan,
  UnitCharterAndVisibilityPlan,
  UnitSummerAndDayCampPlan,
} from '../types';
import { formatCompactUnitMetricsSummary } from './officialUnitMetrics';
import {
  buildPriorityInboxGameplanText,
  buildSmartCoachingPrepBriefText,
} from './season2Wave5Suite';
import {
  buildOleyRtFacilitationPacketText,
  buildPackDenOnboardingBriefText,
  buildTroop377FundraiserAndStewardshipBriefText,
  buildTroopPlcCoachingBriefText,
  resolveSeason2Wave11Operations,
  resolveSeason2Wave12Operations,
  resolveSeason2Wave13Operations,
  resolveSeason2Wave14Operations,
} from './season2Waves11To14Suite';
import { resolveActiveProfile } from './v220DefaultsAndHelpers';
import { DEFAULT_ROUNDTABLE_LOCATION } from './wave1OnboardingSuite';
import { MY_SIX_PORTFOLIO_SPECS } from './wave5FieldSuite';
import { FRONTIER_44_UNIT_CODES } from './wave9FieldSuite';

// ============================================================================
// SHARED CONSTANTS (CLEAN-SLATE, ZERO FAKE NUMBERS, ZERO YOUTH PII)
// ============================================================================

export const MY_SIX_PORTFOLIO_CODES: readonly string[] = [
  'P-307F',
  'P-333F',
  'P-358B',
  'T-358B',
  'P-585F',
  'T-585F',
] as const;

export const FRONTIER_SCHOOL_AND_COMMUNITY_CHANNELS: readonly {
  id: string;
  name: string;
}[] = [
  { id: 'fc-oley', name: 'Oley Valley School District & Community Boards' },
  { id: 'fc-daniel-boone', name: 'Daniel Boone Area School District' },
  { id: 'fc-twin-valley', name: 'Twin Valley School District' },
  { id: 'fc-boyertown', name: 'Boyertown Area School District' },
  { id: 'fc-exeter', name: 'Exeter Township School District' },
  { id: 'fc-brandywine', name: 'Brandywine Heights Area School District' },
  { id: 'fc-kutztown', name: 'Kutztown Area School District & Libraries' },
] as const;

export const HMSR_WEEK_DAYS: readonly {
  key: string;
  shortLabel: string;
  fullLabel: string;
}[] = [
  { key: 'sun', shortLabel: 'Sun', fullLabel: 'Sun — Check-In, Med Re-Check & Swim Tests' },
  { key: 'mon', shortLabel: 'Mon', fullLabel: 'Mon — Merit Badge & Trailblazer Kickoff' },
  { key: 'tue', shortLabel: 'Tue', fullLabel: 'Tue — Ranges, Aquatics & Patrol Inspection' },
  { key: 'wed', shortLabel: 'Wed', fullLabel: 'Wed — Campwide Games & OA Call-Out Night' },
  { key: 'thu', shortLabel: 'Thu', fullLabel: 'Thu — Mile Swim, Outpost & Leaders Dinner' },
  { key: 'fri', shortLabel: 'Fri', fullLabel: 'Fri — Family Night, Awards & Closing Campfire' },
  { key: 'sat', shortLabel: 'Sat', fullLabel: 'Sat — Site Sweep, Med Box Return & Checkout' },
] as const;

export const TROOP_377_DEFAULT_ADULT_TEAM: readonly {
  id: string;
  name: string;
  role: string;
}[] = [
  { id: 't377-ldr-chad', name: 'Chad Geist', role: 'ASM & Special Events Chair' },
  { id: 't377-ldr-jenna', name: 'Jenna Savitsky', role: 'Troop 377F Adult Leader' },
  { id: 't377-ldr-caryn', name: 'Caryn', role: 'Troop 377F Adult Leader' },
  { id: 't377-ldr-lauren', name: 'Lauren Brensinger', role: 'Troop 377F Adult Leader' },
  { id: 't377-ldr-ryan', name: 'Ryan Parsons', role: 'Troop 377F Adult Leader' },
] as const;

// ============================================================================
// WAVE 6 (v6.1.0): CHARTERED PARTNER RELATIONS & COMMUNITY VISIBILITY
// ============================================================================

export function createEmptyUnitCharterAndVisibilityPlan(
  unitId: string
): UnitCharterAndVisibilityPlan {
  return {
    unitId,
    institutionalHeadName: '',
    corContactVerified: false,
    charterAgreementSignedDate: '',
    executiveVisitCompleted: false,
    primaryKeyholderAdult: '',
    backupKeyholderAdult: '',
    postMeetingRoomResetStandard: false,
    annualFacilityWalkthroughDone: false,
    beAScoutPinCoordinatesVerified: false,
    leadResponseOwnerAdult: '',
    googleMapsAndBulletinListed: false,
    localSocialVisibilityActive: false,
  };
}

export function createDefaultSeason2Wave6Operations(): Season2Wave6OperationsState {
  const charterAndVisibilityByUnit: Record<string, UnitCharterAndVisibilityPlan> = {};
  for (const spec of MY_SIX_PORTFOLIO_SPECS) {
    charterAndVisibilityByUnit[spec.unitId] = createEmptyUnitCharterAndVisibilityPlan(
      spec.unitId
    );
  }
  const districtFlyerChannels: DistrictFlyerChannelItem[] =
    FRONTIER_SCHOOL_AND_COMMUNITY_CHANNELS.map((ch) => ({
      id: ch.id,
      schoolOrCommunityName: ch.name,
      eflyerApproved: false,
      flyersDistributed: false,
      civicBoardPosted: false,
      leadVolunteer: '',
      updatedAt: '',
    }));

  return {
    charterAndVisibilityByUnit,
    districtFlyerChannels,
    troop377ScoutSundayPlan: {
      eventMode: 'Scout Sunday / Sabbath',
      eventDate: '',
      youthColorGuardAndGreetersCount: 0,
      youthImpactReportReady: false,
      pastorOrIhRecognitionReady: false,
      coordinatorAdult: 'Chad Geist',
      programNotes: '',
    },
  };
}

export function resolveSeason2Wave6Operations(
  state: FieldhouseState
): Season2Wave6OperationsState {
  const base = createDefaultSeason2Wave6Operations();
  const raw = state.season2Wave6Operations;
  if (!raw) return base;

  const charterMap: Record<string, UnitCharterAndVisibilityPlan> = {};
  for (const spec of MY_SIX_PORTFOLIO_SPECS) {
    const r = raw.charterAndVisibilityByUnit?.[spec.unitId];
    charterMap[spec.unitId] = r
      ? {
          unitId: spec.unitId,
          institutionalHeadName: (r.institutionalHeadName || '').trim(),
          corContactVerified: Boolean(r.corContactVerified),
          charterAgreementSignedDate: (r.charterAgreementSignedDate || '').trim(),
          executiveVisitCompleted: Boolean(r.executiveVisitCompleted),
          primaryKeyholderAdult: (r.primaryKeyholderAdult || '').trim(),
          backupKeyholderAdult: (r.backupKeyholderAdult || '').trim(),
          postMeetingRoomResetStandard: Boolean(r.postMeetingRoomResetStandard),
          annualFacilityWalkthroughDone: Boolean(r.annualFacilityWalkthroughDone),
          beAScoutPinCoordinatesVerified: Boolean(r.beAScoutPinCoordinatesVerified),
          leadResponseOwnerAdult: (r.leadResponseOwnerAdult || '').trim(),
          googleMapsAndBulletinListed: Boolean(r.googleMapsAndBulletinListed),
          localSocialVisibilityActive: Boolean(r.localSocialVisibilityActive),
        }
      : base.charterAndVisibilityByUnit[spec.unitId];
  }

  const rawChannels = Array.isArray(raw.districtFlyerChannels)
    ? raw.districtFlyerChannels
    : [];
  const mergedChannels: DistrictFlyerChannelItem[] =
    rawChannels.length > 0
      ? rawChannels.map((c, idx) => ({
          id: c.id || `fc-${idx}`,
          schoolOrCommunityName: (c.schoolOrCommunityName || '').trim() || `Frontier Channel ${idx + 1}`,
          eflyerApproved: Boolean(c.eflyerApproved),
          flyersDistributed: Boolean(c.flyersDistributed),
          civicBoardPosted: Boolean(c.civicBoardPosted),
          leadVolunteer: (c.leadVolunteer || '').trim(),
          updatedAt: c.updatedAt || '',
        }))
      : base.districtFlyerChannels;

  const ss: Partial<Troop377ScoutSundayAndCharterPlan> = raw.troop377ScoutSundayPlan || {};
  return {
    charterAndVisibilityByUnit: charterMap,
    districtFlyerChannels: mergedChannels,
    troop377ScoutSundayPlan: {
      eventMode:
        ss.eventMode === 'Chartered Org Appreciation Dinner'
          ? 'Chartered Org Appreciation Dinner'
          : 'Scout Sunday / Sabbath',
      eventDate: (ss.eventDate || '').trim(),
      youthColorGuardAndGreetersCount: Math.max(
        0,
        Math.floor(Number(ss.youthColorGuardAndGreetersCount) || 0)
      ),
      youthImpactReportReady: Boolean(ss.youthImpactReportReady),
      pastorOrIhRecognitionReady: Boolean(ss.pastorOrIhRecognitionReady),
      coordinatorAdult: (ss.coordinatorAdult || '').trim() || 'Chad Geist',
      programNotes: (ss.programNotes || '').trim(),
    },
  };
}

export interface UnitCharterVisibilityRowEvaluation {
  unitId: string;
  badgeLabel: string;
  charteredOrgName: string;
  plan: UnitCharterAndVisibilityPlan;
  charterAgreementSigned: boolean;
  facilityStewardshipScore: number; // 0..4
  visibilityScore: number; // 0..4
  isFullyPartnerReady: boolean;
}

export interface PortfolioCharterVisibilitySummary {
  rows: UnitCharterVisibilityRowEvaluation[];
  charterAgreementsSignedCount: number;
  facilityReadyUnitsCount: number;
  visibilityReadyUnitsCount: number;
}

export function evaluatePortfolioCharterAndVisibility(
  state: FieldhouseState
): PortfolioCharterVisibilitySummary {
  const s2w6 = resolveSeason2Wave6Operations(state);
  const rows: UnitCharterVisibilityRowEvaluation[] = MY_SIX_PORTFOLIO_SPECS.map(
    (spec) => {
      const unit = state.units.find((u) => u.id === spec.unitId);
      const plan = s2w6.charterAndVisibilityByUnit[spec.unitId];
      const charterAgreementSigned = plan.charterAgreementSignedDate.length > 0;
      const facilityStewardshipScore =
        (plan.primaryKeyholderAdult.length > 0 ? 1 : 0) +
        (plan.backupKeyholderAdult.length > 0 ? 1 : 0) +
        (plan.postMeetingRoomResetStandard ? 1 : 0) +
        (plan.annualFacilityWalkthroughDone ? 1 : 0);
      const visibilityScore =
        (plan.beAScoutPinCoordinatesVerified ? 1 : 0) +
        (plan.leadResponseOwnerAdult.length > 0 ? 1 : 0) +
        (plan.googleMapsAndBulletinListed ? 1 : 0) +
        (plan.localSocialVisibilityActive ? 1 : 0);
      return {
        unitId: spec.unitId,
        badgeLabel: spec.badgeLabel,
        charteredOrgName: (unit?.charteredOrg || '').trim() || 'Chartered Partner Unset',
        plan,
        charterAgreementSigned,
        facilityStewardshipScore,
        visibilityScore,
        isFullyPartnerReady:
          charterAgreementSigned &&
          plan.corContactVerified &&
          facilityStewardshipScore >= 3 &&
          visibilityScore >= 3,
      };
    }
  );

  return {
    rows,
    charterAgreementsSignedCount: rows.filter((r) => r.charterAgreementSigned).length,
    facilityReadyUnitsCount: rows.filter((r) => r.facilityStewardshipScore >= 3).length,
    visibilityReadyUnitsCount: rows.filter((r) => r.visibilityScore >= 3).length,
  };
}

export function buildCharterPartnerAndVisibilityBriefText(
  state: FieldhouseState,
  scopedUnitId?: string
): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const evalSummary = evaluatePortfolioCharterAndVisibility(state);
  const rows = scopedUnitId
    ? evalSummary.rows.filter((r) => r.unitId === scopedUnitId)
    : evalSummary.rows;

  const lines: string[] = [
    'FRONTIER DISTRICT (05) — CHARTERED PARTNER, FACILITY STEWARDSHIP & VISIBILITY BRIEF',
    `Unit Commissioner: ${profile.name} (${profile.district}, ${profile.council})`,
    `Charter Agreements Signed: ${evalSummary.charterAgreementsSignedCount}/6 | Facility Stewardship Ready: ${evalSummary.facilityReadyUnitsCount}/6 | BeAScout/Map Ready: ${evalSummary.visibilityReadyUnitsCount}/6`,
    '',
  ];
  for (const r of rows) {
    lines.push(
      `• ${r.badgeLabel} (${r.charteredOrgName}) — ${
        r.isFullyPartnerReady ? 'Partner & Visibility Ready ✓' : 'In Progress'
      }`
    );
    lines.push(
      `  - IH: ${r.plan.institutionalHeadName || 'TBD'} | COR Verified: ${
        r.plan.corContactVerified ? 'Yes' : 'No'
      } | Agreement Signed: ${r.plan.charterAgreementSignedDate || 'Pending'}`
    );
    lines.push(
      `  - Facility & Keys (${r.facilityStewardshipScore}/4): Keyholders ${
        r.plan.primaryKeyholderAdult || 'TBD'
      } / ${r.plan.backupKeyholderAdult || 'TBD'} | Room Care: ${
        r.plan.postMeetingRoomResetStandard ? 'Verified' : 'Pending'
      }`
    );
    lines.push(
      `  - Visibility (${r.visibilityScore}/4): BeAScout ${
        r.plan.beAScoutPinCoordinatesVerified ? '✓' : '○'
      } | Lead Owner: ${r.plan.leadResponseOwnerAdult || 'TBD'} | Map/Bulletin ${
        r.plan.googleMapsAndBulletinListed ? '✓' : '○'
      }`
    );
  }
  lines.push('');
  lines.push('(Sanitized partner stewardship summary — zero Youth PII & zero confidential coaching notes.)');
  return lines.join('\n');
}

export function evaluateDistrictFlyerDistribution(state: FieldhouseState): {
  channels: DistrictFlyerChannelItem[];
  approvedCount: number;
  distributedCount: number;
  civicPostedCount: number;
} {
  const s2w6 = resolveSeason2Wave6Operations(state);
  const channels = s2w6.districtFlyerChannels;
  return {
    channels,
    approvedCount: channels.filter((c) => c.eflyerApproved).length,
    distributedCount: channels.filter((c) => c.flyersDistributed).length,
    civicPostedCount: channels.filter((c) => c.civicBoardPosted).length,
  };
}

export function buildDistrictFlyerDistributionBriefText(state: FieldhouseState): string {
  const ev = evaluateDistrictFlyerDistribution(state);
  const lines: string[] = [
    'FRONTIER DISTRICT (05) — SCHOOL DISTRICT & COMMUNITY FLYER DISTRIBUTION MATRIX',
    `E-Flyers Approved: ${ev.approvedCount}/${ev.channels.length} | Distributed: ${ev.distributedCount}/${ev.channels.length} | Civic Boards Posted: ${ev.civicPostedCount}/${ev.channels.length}`,
    '',
  ];
  for (const ch of ev.channels) {
    lines.push(
      `• ${ch.schoolOrCommunityName}: Approved ${ch.eflyerApproved ? '✓' : '○'} | Sent ${
        ch.flyersDistributed ? '✓' : '○'
      } | Civic Board ${ch.civicBoardPosted ? '✓' : '○'}${
        ch.leadVolunteer ? ` (Lead: ${ch.leadVolunteer})` : ''
      }`
    );
  }
  return lines.join('\n');
}

export function evaluateTroop377ScoutSundayPlan(state: FieldhouseState): {
  plan: Troop377ScoutSundayAndCharterPlan;
  isProgramReady: boolean;
} {
  const plan = resolveSeason2Wave6Operations(state).troop377ScoutSundayPlan;
  const isProgramReady =
    plan.eventDate.length > 0 &&
    plan.youthColorGuardAndGreetersCount >= 2 &&
    plan.youthImpactReportReady &&
    plan.pastorOrIhRecognitionReady;
  return { plan, isProgramReady };
}

export function buildTroop377ScoutSundayBriefText(state: FieldhouseState): string {
  const { plan, isProgramReady } = evaluateTroop377ScoutSundayPlan(state);
  return [
    `TROOP 377F — ${plan.eventMode.toUpperCase()} COORDINATOR BRIEF`,
    `Status: ${isProgramReady ? 'PROGRAM READY ✓' : 'PLANNING IN PROGRESS'} | Date: ${
      plan.eventDate || 'TBD'
    } | Adult Coordinator: ${plan.coordinatorAdult}`,
    `• Youth Color Guard & Ushers/Greeters: ${plan.youthColorGuardAndGreetersCount}`,
    `• Youth Annual Service & Impact Report Ready: ${plan.youthImpactReportReady ? 'Yes ✓' : 'Pending'}`,
    `• Chartered Partner / IH Recognition Certificate Ready: ${
      plan.pastorOrIhRecognitionReady ? 'Yes ✓' : 'Pending'
    }`,
    plan.programNotes ? `• Run-of-Service Notes: ${plan.programNotes}` : '',
  ]
    .filter(Boolean)
    .join('\n');
}

// ============================================================================
// WAVE 7 (v6.2.0): HMSR SUMMER CAMP WEEKLONG OPERATIONS & HIGH-ADVENTURE PREP
// ============================================================================

export function createEmptyUnitSummerAndDayCampPlan(
  unitId: string
): UnitSummerAndDayCampPlan {
  return {
    unitId,
    campDestination: '',
    campWeekDates: '',
    estimatedYouthCount: 0,
    depositSubmitted: false,
    campLeaderAdult: '',
    campershipsReviewed: false,
  };
}

export function createDefaultSeason2Wave7Operations(): Season2Wave7OperationsState {
  const unitSummerCampByUnit: Record<string, UnitSummerAndDayCampPlan> = {};
  for (const spec of MY_SIX_PORTFOLIO_SPECS) {
    unitSummerCampByUnit[spec.unitId] = createEmptyUnitSummerAndDayCampPlan(spec.unitId);
  }
  const hmsrDailyCheckIns: Record<string, HmsrDailyLeaderCheckInItem> = {};
  for (const d of HMSR_WEEK_DAYS) {
    hmsrDailyCheckIns[d.key] = {
      dayKey: d.key,
      checkedIn: false,
      highlightOrActionNote: '',
    };
  }
  return {
    unitSummerCampByUnit,
    hmsrDailyCheckIns,
    hmsrAdultRotationShifts: [],
    hmsrMedicalAndHeatAudit: {
      femaleYouthOvernightAttending: false,
      sundayMedicalRecheckCount: 0,
      doubleLockedMedBoxVerified: false,
      dailyHydrationAndHeatIndexChecked: false,
      buddyBoardAndSiteFirstAidVerified: false,
      trailblazerFirstYearCount: 0,
      trailblazerMentorAdult: '',
      olderHighAdventureCount: 0,
      highAdventureMentorAdult: '',
      afternoonPatrolProjectNote: '',
    },
  };
}

export function resolveSeason2Wave7Operations(
  state: FieldhouseState
): Season2Wave7OperationsState {
  const base = createDefaultSeason2Wave7Operations();
  const raw = state.season2Wave7Operations;
  if (!raw) return base;

  const campMap: Record<string, UnitSummerAndDayCampPlan> = {};
  for (const spec of MY_SIX_PORTFOLIO_SPECS) {
    const r = raw.unitSummerCampByUnit?.[spec.unitId];
    campMap[spec.unitId] = r
      ? {
          unitId: spec.unitId,
          campDestination: (r.campDestination || '').trim(),
          campWeekDates: (r.campWeekDates || '').trim(),
          estimatedYouthCount: Math.max(0, Math.floor(Number(r.estimatedYouthCount) || 0)),
          depositSubmitted: Boolean(r.depositSubmitted),
          campLeaderAdult: (r.campLeaderAdult || '').trim(),
          campershipsReviewed: Boolean(r.campershipsReviewed),
        }
      : base.unitSummerCampByUnit[spec.unitId];
  }

  const dailyMap: Record<string, HmsrDailyLeaderCheckInItem> = {};
  for (const d of HMSR_WEEK_DAYS) {
    const r = raw.hmsrDailyCheckIns?.[d.key];
    dailyMap[d.key] = r
      ? {
          dayKey: d.key,
          checkedIn: Boolean(r.checkedIn),
          highlightOrActionNote: (r.highlightOrActionNote || '').trim(),
        }
      : base.hmsrDailyCheckIns[d.key];
  }

  const validDayKeys = new Set(HMSR_WEEK_DAYS.map((d) => d.key));
  const shifts: HmsrPartialWeekAdultShift[] = Array.isArray(raw.hmsrAdultRotationShifts)
    ? raw.hmsrAdultRotationShifts
        .filter((s) => s && typeof s.adultName === 'string' && s.adultName.trim().length > 0)
        .map((s, idx) => ({
          id: s.id || `hmsr-shift-${idx}`,
          adultName: s.adultName.trim(),
          isRegistered21PlusYpt: Boolean(s.isRegistered21PlusYpt),
          isFemale21Plus: Boolean(s.isFemale21Plus),
          coveredDays: Array.isArray(s.coveredDays)
            ? Array.from(new Set(s.coveredDays.filter((k) => validDayKeys.has(k))))
            : [],
          updatedAt: s.updatedAt || '',
        }))
    : [];

  const m: Partial<HmsrMedicalAndHeatSafetyAudit> = raw.hmsrMedicalAndHeatAudit || {};
  return {
    unitSummerCampByUnit: campMap,
    hmsrDailyCheckIns: dailyMap,
    hmsrAdultRotationShifts: shifts,
    hmsrMedicalAndHeatAudit: {
      femaleYouthOvernightAttending: Boolean(m.femaleYouthOvernightAttending),
      sundayMedicalRecheckCount: Math.max(0, Math.floor(Number(m.sundayMedicalRecheckCount) || 0)),
      doubleLockedMedBoxVerified: Boolean(m.doubleLockedMedBoxVerified),
      dailyHydrationAndHeatIndexChecked: Boolean(m.dailyHydrationAndHeatIndexChecked),
      buddyBoardAndSiteFirstAidVerified: Boolean(m.buddyBoardAndSiteFirstAidVerified),
      trailblazerFirstYearCount: Math.max(0, Math.floor(Number(m.trailblazerFirstYearCount) || 0)),
      trailblazerMentorAdult: (m.trailblazerMentorAdult || '').trim(),
      olderHighAdventureCount: Math.max(0, Math.floor(Number(m.olderHighAdventureCount) || 0)),
      highAdventureMentorAdult: (m.highAdventureMentorAdult || '').trim(),
      afternoonPatrolProjectNote: (m.afternoonPatrolProjectNote || '').trim(),
    },
  };
}

export function evaluateSixUnitSummerCampReadiness(state: FieldhouseState): {
  rows: {
    unitId: string;
    badgeLabel: string;
    program: string;
    plan: UnitSummerAndDayCampPlan;
    isCampBooked: boolean;
  }[];
  bookedUnitsCount: number;
  totalEstimatedYouthCount: number;
} {
  const s2w7 = resolveSeason2Wave7Operations(state);
  const rows = MY_SIX_PORTFOLIO_SPECS.map((spec) => {
    const plan = s2w7.unitSummerCampByUnit[spec.unitId];
    const isCampBooked =
      plan.campDestination.length > 0 &&
      plan.depositSubmitted &&
      plan.campLeaderAdult.length > 0;
    return {
      unitId: spec.unitId,
      badgeLabel: spec.badgeLabel,
      program: spec.program,
      plan,
      isCampBooked,
    };
  });
  return {
    rows,
    bookedUnitsCount: rows.filter((r) => r.isCampBooked).length,
    totalEstimatedYouthCount: rows.reduce((acc, r) => acc + r.plan.estimatedYouthCount, 0),
  };
}

export function buildSixUnitSummerCampBriefText(state: FieldhouseState): string {
  const ev = evaluateSixUnitSummerCampReadiness(state);
  const lines: string[] = [
    'FRONTIER DISTRICT (05) — 6-UNIT SUMMER RESIDENT & CUB DAY CAMP VERIFICATION',
    `Units Booked w/ Deposit & Camp Leader: ${ev.bookedUnitsCount}/6 | Aggregate Estimated Youth: ${ev.totalEstimatedYouthCount}`,
    '',
  ];
  for (const r of ev.rows) {
    lines.push(
      `• ${r.badgeLabel}: ${r.plan.campDestination || 'Destination TBD'} (${
        r.plan.campWeekDates || 'Dates TBD'
      }) | Youth: ${r.plan.estimatedYouthCount} | Deposit: ${
        r.plan.depositSubmitted ? 'Paid ✓' : 'Pending'
      } | Lead: ${r.plan.campLeaderAdult || 'TBD'}`
    );
  }
  lines.push('');
  lines.push('(Aggregate counts only — zero Youth PII & zero confidential unit struggle notes.)');
  return lines.join('\n');
}

export interface HmsrDayCoverageStatus {
  dayKey: string;
  shortLabel: string;
  twoDeep21PlusCount: number;
  female21PlusCount: number;
  dayPass: boolean;
}

export interface Troop377HmsrWeeklongEvaluation {
  checkedInDaysCount: number;
  dayCoverage: HmsrDayCoverageStatus[];
  unbrokenTwoDeepAll7Days: boolean;
  unbrokenFemaleOvernightAll7Days: boolean;
  rotationFullyCompliant: boolean;
  medicalAndHeatReady: boolean;
  programSplitConfigured: boolean;
}

export function evaluateTroop377HmsrWeeklongOps(
  state: FieldhouseState
): Troop377HmsrWeeklongEvaluation {
  const s2w7 = resolveSeason2Wave7Operations(state);
  const checkedInDaysCount = HMSR_WEEK_DAYS.filter(
    (d) => s2w7.hmsrDailyCheckIns[d.key]?.checkedIn
  ).length;
  const needFemale = s2w7.hmsrMedicalAndHeatAudit.femaleYouthOvernightAttending;

  const dayCoverage: HmsrDayCoverageStatus[] = HMSR_WEEK_DAYS.map((d) => {
    const activeShifts = s2w7.hmsrAdultRotationShifts.filter(
      (s) => s.isRegistered21PlusYpt && s.coveredDays.includes(d.key)
    );
    const twoDeep21PlusCount = activeShifts.length;
    const female21PlusCount = activeShifts.filter((s) => s.isFemale21Plus).length;
    const dayPass =
      twoDeep21PlusCount >= 2 && (!needFemale || female21PlusCount >= 1);
    return {
      dayKey: d.key,
      shortLabel: d.shortLabel,
      twoDeep21PlusCount,
      female21PlusCount,
      dayPass,
    };
  });

  const unbrokenTwoDeepAll7Days = dayCoverage.every((d) => d.twoDeep21PlusCount >= 2);
  const unbrokenFemaleOvernightAll7Days =
    !needFemale || dayCoverage.every((d) => d.female21PlusCount >= 1);
  const rotationFullyCompliant =
    unbrokenTwoDeepAll7Days && unbrokenFemaleOvernightAll7Days;

  const med = s2w7.hmsrMedicalAndHeatAudit;
  const medicalAndHeatReady =
    med.doubleLockedMedBoxVerified &&
    med.dailyHydrationAndHeatIndexChecked &&
    med.buddyBoardAndSiteFirstAidVerified;
  const programSplitConfigured =
    med.trailblazerFirstYearCount + med.olderHighAdventureCount > 0;

  return {
    checkedInDaysCount,
    dayCoverage,
    unbrokenTwoDeepAll7Days,
    unbrokenFemaleOvernightAll7Days,
    rotationFullyCompliant,
    medicalAndHeatReady,
    programSplitConfigured,
  };
}

export function buildTroop377HmsrWeeklongBriefText(state: FieldhouseState): string {
  const s2w7 = resolveSeason2Wave7Operations(state);
  const ev = evaluateTroop377HmsrWeeklongOps(state);
  const med = s2w7.hmsrMedicalAndHeatAudit;

  const lines: string[] = [
    'TROOP 377F — HAWK MOUNTAIN SCOUT RESERVATION (HMSR) WEEKLONG LEADER BRIEF',
    `Daily Leader Check-Ins: ${ev.checkedInDaysCount}/7 | Unbroken 7-Day GTSS Two-Deep Rotation: ${
      ev.rotationFullyCompliant ? 'VERIFIED ✓' : 'GAP DETECTED — CHECK SHIFTS'
    }`,
    `• Health Lodge Re-Check Count: ${med.sundayMedicalRecheckCount} | Double-Locked Med Box: ${
      med.doubleLockedMedBoxVerified ? 'Verified ✓' : 'Pending'
    } | Hydration & Heat-Safety Station: ${
      med.dailyHydrationAndHeatIndexChecked ? 'Verified ✓' : 'Pending'
    }`,
    `• Program Cohorts: Trailblazer / First-Year (${med.trailblazerFirstYearCount}, Mentor: ${
      med.trailblazerMentorAdult || 'TBD'
    }) | Older High-Adventure (${med.olderHighAdventureCount}, Mentor: ${
      med.highAdventureMentorAdult || 'TBD'
    })`,
    '• Day-by-Day 21+ Coverage (Sun–Sat): ' +
      ev.dayCoverage
        .map(
          (d) =>
            `${d.shortLabel}: ${d.twoDeep21PlusCount} (F:${d.female21PlusCount}) ${
              d.dayPass ? '✓' : '⚠'
            }`
        )
        .join(' | '),
  ];
  if (med.afternoonPatrolProjectNote) {
    lines.push(`• Afternoon Patrol Project: ${med.afternoonPatrolProjectNote}`);
  }
  lines.push('(Aggregate counts only — zero Youth PII.)');
  return lines.join('\n');
}

// ============================================================================
// WAVE 8 (v6.3.0): COMMISSIONER STAFF COLLABORATION & RECOGNITION PIPELINE
// ============================================================================

export function createDefaultSeason2Wave8Operations(): Season2Wave8OperationsState {
  return {
    peerUcAssignedUnitCodes: [],
    peerHandoffSelectedUnitId: 'pack-307',
    peerCoVisitCommissionerName: '',
    commissionerDegreePlan: {
      serviceStartDate: '',
      mastersTrackCompleted: false,
      doctorateProjectOrThesisTopic: '',
      doctorateAdvisorAdult: 'Andy Rimby',
      knotsAwardedCount: 0,
    },
    districtMeritNomination: {
      nomineeAdultName: '',
      nomineeRoleAndUnitCode: '',
      scoutingTenureYears: 0,
      noteworthyDistrictServiceNote: '',
      communityServiceNote: '',
      secondingEndorsementsReady: false,
    },
    troop377AdultRecognitionRoster: TROOP_377_DEFAULT_ADULT_TEAM.map((m) => ({
      id: m.id,
      adultName: m.name,
      roleLabel: m.role,
      safeguardingCurrent: false,
      positionSpecificTrained: false,
      iolsOutdoorTrained: false,
      woodBadgeOrKnotEligible: false,
      updatedAt: '',
    })),
  };
}

export function resolveSeason2Wave8Operations(
  state: FieldhouseState
): Season2Wave8OperationsState {
  const base = createDefaultSeason2Wave8Operations();
  const raw = state.season2Wave8Operations;
  if (!raw) return base;

  const valid44 = new Set(FRONTIER_44_UNIT_CODES);
  const mySixSet = new Set(MY_SIX_PORTFOLIO_CODES);
  const peerCodes = Array.isArray(raw.peerUcAssignedUnitCodes)
    ? Array.from(
        new Set(
          raw.peerUcAssignedUnitCodes
            .map((c) => (c || '').trim().toUpperCase())
            .filter((c) => valid44.has(c) && !mySixSet.has(c))
        )
      )
    : [];

  const validUnitIds = new Set(MY_SIX_PORTFOLIO_SPECS.map((s) => s.unitId));
  const deg: Partial<CommissionerDegreeProgressPlan> = raw.commissionerDegreePlan || {};
  const nom: Partial<DistrictAwardOfMeritWorksheet> = raw.districtMeritNomination || {};

  const rawRoster = Array.isArray(raw.troop377AdultRecognitionRoster)
    ? raw.troop377AdultRecognitionRoster
    : [];
  const roster: Troop377AdultTrainingRecord[] =
    rawRoster.length > 0
      ? rawRoster
          .filter((r) => r && typeof r.adultName === 'string' && r.adultName.trim().length > 0)
          .map((r, idx) => ({
            id: r.id || `t377-ldr-${idx}`,
            adultName: r.adultName.trim(),
            roleLabel: (r.roleLabel || '').trim() || 'Troop 377F Adult Leader',
            safeguardingCurrent: Boolean(r.safeguardingCurrent),
            positionSpecificTrained: Boolean(r.positionSpecificTrained),
            iolsOutdoorTrained: Boolean(r.iolsOutdoorTrained),
            woodBadgeOrKnotEligible: Boolean(r.woodBadgeOrKnotEligible),
            updatedAt: r.updatedAt || '',
          }))
      : base.troop377AdultRecognitionRoster;

  return {
    peerUcAssignedUnitCodes: peerCodes,
    peerHandoffSelectedUnitId: validUnitIds.has(raw.peerHandoffSelectedUnitId)
      ? raw.peerHandoffSelectedUnitId
      : 'pack-307',
    peerCoVisitCommissionerName: (raw.peerCoVisitCommissionerName || '').trim(),
    commissionerDegreePlan: {
      serviceStartDate: (deg.serviceStartDate || '').trim(),
      mastersTrackCompleted: Boolean(deg.mastersTrackCompleted),
      doctorateProjectOrThesisTopic: (deg.doctorateProjectOrThesisTopic || '').trim(),
      doctorateAdvisorAdult: (deg.doctorateAdvisorAdult || '').trim() || 'Andy Rimby',
      knotsAwardedCount: Math.max(0, Math.floor(Number(deg.knotsAwardedCount) || 0)),
    },
    districtMeritNomination: {
      nomineeAdultName: (nom.nomineeAdultName || '').trim(),
      nomineeRoleAndUnitCode: (nom.nomineeRoleAndUnitCode || '').trim(),
      scoutingTenureYears: Math.max(0, Math.floor(Number(nom.scoutingTenureYears) || 0)),
      noteworthyDistrictServiceNote: (nom.noteworthyDistrictServiceNote || '').trim(),
      communityServiceNote: (nom.communityServiceNote || '').trim(),
      secondingEndorsementsReady: Boolean(nom.secondingEndorsementsReady),
    },
    troop377AdultRecognitionRoster: roster,
  };
}

export function evaluateFrontier44CommissionerCoverage(state: FieldhouseState): {
  chadAssignedCodes: string[];
  peerAssignedCodes: string[];
  openUnassignedCodes: string[];
  coveredTotalCount: number;
  coveragePct: number;
} {
  const s2w8 = resolveSeason2Wave8Operations(state);
  const mySixSet = new Set(MY_SIX_PORTFOLIO_CODES);
  const peerSet = new Set(s2w8.peerUcAssignedUnitCodes);

  const chadAssignedCodes = FRONTIER_44_UNIT_CODES.filter((c) => mySixSet.has(c));
  const peerAssignedCodes = FRONTIER_44_UNIT_CODES.filter((c) => peerSet.has(c));
  const openUnassignedCodes = FRONTIER_44_UNIT_CODES.filter(
    (c) => !mySixSet.has(c) && !peerSet.has(c)
  );
  const coveredTotalCount = chadAssignedCodes.length + peerAssignedCodes.length;
  const coveragePct = Math.round((coveredTotalCount / FRONTIER_44_UNIT_CODES.length) * 100);

  return {
    chadAssignedCodes,
    peerAssignedCodes,
    openUnassignedCodes,
    coveredTotalCount,
    coveragePct,
  };
}

export function buildFrontier44CoverageHeatmapText(state: FieldhouseState): string {
  const ev = evaluateFrontier44CommissionerCoverage(state);
  return [
    'FRONTIER DISTRICT (05) — 44-UNIT COMMISSIONER COVERAGE HEATMAP (FOR DC ANDY RIMBY)',
    `Total Covered Units: ${ev.coveredTotalCount}/44 (${ev.coveragePct}%) | Chad Geist Portfolio: ${ev.chadAssignedCodes.length} | Peer UCs: ${ev.peerAssignedCodes.length} | Open Units Needing UC: ${ev.openUnassignedCodes.length}`,
    '',
    `• Chad Geist (6 Units): ${ev.chadAssignedCodes.join(', ')}`,
    `• Peer UCs (${ev.peerAssignedCodes.length}): ${
      ev.peerAssignedCodes.length > 0 ? ev.peerAssignedCodes.join(', ') : 'None marked yet'
    }`,
    `• Open / Unassigned Frontier Units (${ev.openUnassignedCodes.length}): ${
      ev.openUnassignedCodes.length > 0 ? ev.openUnassignedCodes.join(', ') : '100% District Coverage!'
    }`,
  ].join('\n');
}

/**
 * Strictly sanitized Peer-UC Handoff & Co-Visit Briefing Generator.
 * NEVER touches or includes confidentialCoachingNote or commissionerPrivateNotes!
 */
export function buildSanitizedPeerUcHandoffBriefText(
  state: FieldhouseState,
  unitId?: string
): string {
  const s2w8 = resolveSeason2Wave8Operations(state);
  const targetId = unitId || s2w8.peerHandoffSelectedUnitId;
  const spec =
    MY_SIX_PORTFOLIO_SPECS.find((s) => s.unitId === targetId) || MY_SIX_PORTFOLIO_SPECS[0];
  const unit = state.units.find((u) => u.id === spec.unitId);
  const profile = resolveActiveProfile(state.profileOverride);

  const unitContacts = state.contacts
    .filter(
      (c) =>
        c.unitId === spec.unitId ||
        (unit?.pairedGroup === '358' && c.unitId === 'paired-358') ||
        (unit?.pairedGroup === '585' && c.unitId === 'paired-585')
    )
    .sort((a, b) => b.contactDate.localeCompare(a.contactDate));

  const latest = unitContacts[0];
  const leadersSummary =
    unit?.leaders
      .filter((l) => l.name.trim().length > 0)
      .map((l) => `${l.role}: ${l.name}`)
      .join(' | ') || 'Key-3 contacts not entered yet';

  return [
    `FRONTIER DISTRICT (05) — SANITIZED PEER-UC CO-VISIT / HANDOFF BRIEF (${spec.badgeLabel})`,
    `From UC: ${profile.name} -> Co-Visit / Coverage UC: ${
      s2w8.peerCoVisitCommissionerName || 'Frontier Commissioner Colleague'
    }`,
    `• Unit: ${spec.badgeLabel} (${unit?.charteredOrg || 'Chartered Partner TBD'})`,
    `• Meeting Cadence & Venue: ${unit?.meetingNight || 'Night TBD'} • ${
      unit?.meetingLocation || 'Location TBD'
    }`,
    `• Key-3 Roster: ${leadersSummary}`,
    `• Official my.scouting Metrics: ${
      unit ? formatCompactUnitMetricsSummary(unit) : '— (0/6)'
    }`,
    `• Latest Logged Contact: ${
      latest
        ? `${latest.contactDate} (${latest.contactFormat}) — Goal: ${
            latest.collaborativeGoals || 'Seasonal check-in'
          }`
        : 'No visits logged yet'
    }`,
    '',
    '(Sanitized Peer-UC Handoff — private unit struggle notes & Youth PII strictly excluded.)',
  ].join('\n');
}

export function evaluateCommissionerDegreeAndExcellence(
  state: FieldhouseState,
  todayIso?: string
): {
  unitsAtFivePlusContacts: number;
  basicTrained: boolean;
  yptCurrent: boolean;
  arrowheadPct: number;
  excellenceAwardPct: number;
  doctoratePct: number;
} {
  const s2w8 = resolveSeason2Wave8Operations(state);
  const rec = state.commissionerRecognition;
  const refYear = (todayIso || new Date().toISOString().slice(0, 10)).slice(0, 4);

  let unitsAtFivePlusContacts = 0;
  for (const spec of MY_SIX_PORTFOLIO_SPECS) {
    const unit = state.units.find((u) => u.id === spec.unitId);
    const cnt = state.contacts.filter(
      (c) =>
        c.contactDate.startsWith(refYear) &&
        (c.unitId === spec.unitId ||
          (unit?.pairedGroup === '358' && c.unitId === 'paired-358') ||
          (unit?.pairedGroup === '585' && c.unitId === 'paired-585'))
    ).length;
    if (cnt >= (unit?.annualTargetContacts || 5)) {
      unitsAtFivePlusContacts += 1;
    }
  }

  const basicTrained = Boolean(rec?.basicTrainingCompletedDate);
  const yptCurrent = Boolean(rec?.yptExpirationDate);
  const rtCount = rec?.roundtablesAttendedThisYear || 0;
  const ceDone = Boolean(rec?.continuingEdDate);

  const arrowheadChecks =
    (yptCurrent ? 1 : 0) +
    (basicTrained ? 1 : 0) +
    (unitsAtFivePlusContacts >= 3 ? 1 : 0) +
    (rtCount >= 6 ? 1 : 0);
  const arrowheadPct = Math.round((arrowheadChecks / 4) * 100);

  const excellenceChecks =
    (yptCurrent ? 1 : 0) +
    (basicTrained ? 1 : 0) +
    (ceDone ? 1 : 0) +
    (unitsAtFivePlusContacts === 6 ? 1 : 0) +
    (rtCount >= 8 ? 1 : 0);
  const excellenceAwardPct = Math.round((excellenceChecks / 5) * 100);

  const doctorateChecks =
    (basicTrained ? 1 : 0) +
    (ceDone ? 1 : 0) +
    (s2w8.commissionerDegreePlan.mastersTrackCompleted ? 1 : 0) +
    (s2w8.commissionerDegreePlan.doctorateProjectOrThesisTopic.length > 0 ? 1 : 0) +
    (s2w8.commissionerDegreePlan.serviceStartDate.length > 0 ? 1 : 0);
  const doctoratePct = Math.round((doctorateChecks / 5) * 100);

  return {
    unitsAtFivePlusContacts,
    basicTrained,
    yptCurrent,
    arrowheadPct,
    excellenceAwardPct,
    doctoratePct,
  };
}

export function buildCommissionerDegreeSummaryText(
  state: FieldhouseState,
  todayIso?: string
): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const s2w8 = resolveSeason2Wave8Operations(state);
  const ev = evaluateCommissionerDegreeAndExcellence(state, todayIso);
  return [
    'FRONTIER DISTRICT (05) — COMMISSIONER RECOGNITION & DOCTORATE MILESTONE AUDIT',
    `Commissioner: ${profile.name} (BSA ID: ${profile.bsaId}) | Advisor: ${s2w8.commissionerDegreePlan.doctorateAdvisorAdult}`,
    `• Arrowhead Honor Readiness: ${ev.arrowheadPct}%`,
    `• Award of Excellence in Unit Service: ${ev.excellenceAwardPct}% (${ev.unitsAtFivePlusContacts}/6 units at 5+ logged contacts)`,
    `• Doctorate of Commissioner Science Track: ${ev.doctoratePct}% (Thesis/Project: ${
      s2w8.commissionerDegreePlan.doctorateProjectOrThesisTopic || 'TBD'
    })`,
  ].join('\n');
}

export function buildDistrictAwardOfMeritWorksheetText(state: FieldhouseState): string {
  const nom = resolveSeason2Wave8Operations(state).districtMeritNomination;
  return [
    'FRONTIER DISTRICT (05) — VOLUNTEER APPRECIATION & DISTRICT AWARD OF MERIT WORKSHEET',
    `Adult Nominee: ${nom.nomineeAdultName || 'TBD'} (${nom.nomineeRoleAndUnitCode || 'Role/Unit TBD'})`,
    `Scouting Tenure: ${nom.scoutingTenureYears} yr(s) | Seconding Endorsements Ready: ${
      nom.secondingEndorsementsReady ? 'Yes ✓' : 'In Progress'
    }`,
    `• Noteworthy Frontier District Service: ${nom.noteworthyDistrictServiceNote || 'Pending notes'}`,
    `• Community & Civic Service Outside Scouting: ${nom.communityServiceNote || 'Pending notes'}`,
  ].join('\n');
}

export function evaluateTroop377AdultRecognition(state: FieldhouseState): {
  roster: Troop377AdultTrainingRecord[];
  safeguardingCurrentCount: number;
  fullyTrainedOutdoorCount: number;
  knotEligibleCount: number;
} {
  const roster = resolveSeason2Wave8Operations(state).troop377AdultRecognitionRoster;
  return {
    roster,
    safeguardingCurrentCount: roster.filter((r) => r.safeguardingCurrent).length,
    fullyTrainedOutdoorCount: roster.filter(
      (r) => r.safeguardingCurrent && r.positionSpecificTrained && r.iolsOutdoorTrained
    ).length,
    knotEligibleCount: roster.filter((r) => r.woodBadgeOrKnotEligible).length,
  };
}

export function buildTroop377AdultRecognitionBriefText(state: FieldhouseState): string {
  const ev = evaluateTroop377AdultRecognition(state);
  const lines: string[] = [
    'TROOP 377F — ADULT ASM & COMMITTEE TRAINING & RECOGNITION ROSTER',
    `SAFEguarding Current: ${ev.safeguardingCurrentCount}/${ev.roster.length} | Full Position + IOLS Trained: ${ev.fullyTrainedOutdoorCount}/${ev.roster.length} | Training Knot / WB Eligible: ${ev.knotEligibleCount}`,
    '',
  ];
  for (const r of ev.roster) {
    lines.push(
      `• ${r.adultName} (${r.roleLabel}): SAFEguarding ${
        r.safeguardingCurrent ? '✓' : '○'
      } | Position ${r.positionSpecificTrained ? '✓' : '○'} | IOLS ${
        r.iolsOutdoorTrained ? '✓' : '○'
      }${r.woodBadgeOrKnotEligible ? ' ★ Knot/WB Ready' : ''}`
    );
  }
  return lines.join('\n');
}

// ============================================================================
// WAVE 9 (v6.4.0): OFFLINE RESILIENCE, ZERO-SIGNAL PEER RELAY & DATA AUDITING
// ============================================================================

export function createDefaultSeason2Wave9Operations(): Season2Wave9OperationsState {
  return {
    qrRelayPacketMode: 'rt-rollcall',
    lastSelfHealIso: '',
    lastFirewallAuditIso: '',
    recentEditHistory: [],
    selectedRoleExportScope: 'units',
  };
}

export function resolveSeason2Wave9Operations(
  state: FieldhouseState
): Season2Wave9OperationsState {
  const base = createDefaultSeason2Wave9Operations();
  const raw = state.season2Wave9Operations;
  if (!raw) return base;

  const mode =
    raw.qrRelayPacketMode === 'klondike-scores' ||
    raw.qrRelayPacketMode === 'six-unit-matrix'
      ? raw.qrRelayPacketMode
      : 'rt-rollcall';
  const scope =
    raw.selectedRoleExportScope === 'roundtable' ||
    raw.selectedRoleExportScope === 'troop377'
      ? raw.selectedRoleExportScope
      : 'units';
  const hist: RecentFieldEditLogEntry[] = Array.isArray(raw.recentEditHistory)
    ? raw.recentEditHistory
        .filter((e) => e && typeof e.summaryLabel === 'string' && e.summaryLabel.trim().length > 0)
        .slice(0, 5)
        .map((e, idx) => ({
          id: e.id || `edit-${idx}`,
          timestampIso: e.timestampIso || '',
          summaryLabel: e.summaryLabel.trim(),
        }))
    : [];

  return {
    qrRelayPacketMode: mode,
    lastSelfHealIso: raw.lastSelfHealIso || '',
    lastFirewallAuditIso: raw.lastFirewallAuditIso || '',
    recentEditHistory: hist,
    selectedRoleExportScope: scope,
  };
}

export function appendRecentFieldEditLog(
  prev: Season2Wave9OperationsState | undefined,
  summaryLabel: string,
  nowIso = new Date().toISOString()
): Season2Wave9OperationsState {
  const base = prev || createDefaultSeason2Wave9Operations();
  const entry: RecentFieldEditLogEntry = {
    id: `edit-${Date.now()}`,
    timestampIso: nowIso,
    summaryLabel: summaryLabel.trim() || 'Workspace updated',
  };
  return {
    ...base,
    recentEditHistory: [entry, ...(base.recentEditHistory || [])].slice(0, 5),
  };
}

function computeSimpleHexChecksum(text: string): string {
  let h = 2166136261;
  for (let i = 0; i < text.length; i += 1) {
    h ^= text.charCodeAt(i);
    h = Math.imul(h, 16777619);
  }
  return (h >>> 0).toString(16).toUpperCase().padStart(8, '0');
}

export interface MultiFrameQrRelayBundle {
  mode: 'rt-rollcall' | 'klondike-scores' | 'six-unit-matrix';
  checksum: string;
  rawPayloadJson: string;
  frames: string[];
}

/**
 * Multi-Frame Animated Offline QR State Relay (zero confidential fields included!).
 */
export function buildMultiFrameOfflineQrRelay(
  state: FieldhouseState,
  mode: 'rt-rollcall' | 'klondike-scores' | 'six-unit-matrix',
  maxChunkChars = 220
): MultiFrameQrRelayBundle {
  let payloadObj: unknown;
  if (mode === 'rt-rollcall') {
    payloadObj = {
      kind: 'rt-rollcall',
      date: state.roundtable.nextMeetingDate || '',
      venue: state.roundtable.location || DEFAULT_ROUNDTABLE_LOCATION,
      theme: state.roundtable.workshopMonthTheme || '',
      presentCodes: state.districtOpsV410?.rtPresentUnitCodes || [],
    };
  } else if (mode === 'klondike-scores') {
    payloadObj = {
      kind: 'klondike-scores',
      activeStation: state.stationJudge?.activeStationName || '',
      entries: (state.stationJudge?.entries || []).map((e) => ({
        p: e.unitAndPatrolName,
        pm: e.patrolMethodScore,
        ts: e.technicalSkillScore,
        sp: e.scoutSpiritScore,
        sg: e.safetyGearScore,
      })),
      multi: state.stationJudge?.multiStationScores || {},
    };
  } else {
    payloadObj = {
      kind: 'six-unit-matrix',
      units: MY_SIX_PORTFOLIO_SPECS.map((spec) => {
        const u = state.units.find((x) => x.id === spec.unitId);
        return {
          code: spec.badgeLabel,
          night: u?.meetingNight || '',
          metrics: u ? formatCompactUnitMetricsSummary(u) : '— (0/6)',
        };
      }),
    };
  }

  const rawPayloadJson = JSON.stringify(payloadObj);
  const checksum = computeSimpleHexChecksum(rawPayloadJson);
  const safeChunkSize = Math.max(80, maxChunkChars);
  const chunks: string[] = [];
  for (let i = 0; i < rawPayloadJson.length; i += safeChunkSize) {
    chunks.push(rawPayloadJson.slice(i, i + safeChunkSize));
  }
  if (chunks.length === 0) chunks.push('{}');

  const total = chunks.length;
  const frames = chunks.map(
    (chunk, idx) => `FFH2|${idx + 1}/${total}|${checksum}|${chunk}`
  );

  return {
    mode,
    checksum,
    rawPayloadJson,
    frames,
  };
}

export function reassembleMultiFrameOfflineQrRelay(rawFramesInput: string): {
  complete: boolean;
  receivedFrames: number;
  totalFrames: number;
  checksumVerified: boolean;
  payloadJson: string;
  errorNote: string;
} {
  const lines = rawFramesInput
    .split(/\r?\n/)
    .map((l) => l.trim())
    .filter((l) => l.startsWith('FFH2|'));

  if (lines.length === 0) {
    return {
      complete: false,
      receivedFrames: 0,
      totalFrames: 0,
      checksumVerified: false,
      payloadJson: '',
      errorNote: 'No FFH2| QR relay frames pasted yet.',
    };
  }

  let expectedTotal = 0;
  let expectedChecksum = '';
  const partMap = new Map<number, string>();

  for (const line of lines) {
    const firstBar = line.indexOf('|');
    const secondBar = line.indexOf('|', firstBar + 1);
    const thirdBar = line.indexOf('|', secondBar + 1);
    if (firstBar < 0 || secondBar < 0 || thirdBar < 0) continue;

    const frac = line.slice(firstBar + 1, secondBar);
    const hash = line.slice(secondBar + 1, thirdBar);
    const body = line.slice(thirdBar + 1);
    const [idxStr, totStr] = frac.split('/');
    const idx = Number(idxStr);
    const tot = Number(totStr);
    if (!Number.isFinite(idx) || !Number.isFinite(tot) || idx < 1 || tot < 1) continue;

    if (expectedTotal === 0) {
      expectedTotal = tot;
      expectedChecksum = hash;
    } else if (tot !== expectedTotal || hash !== expectedChecksum) {
      return {
        complete: false,
        receivedFrames: partMap.size,
        totalFrames: expectedTotal,
        checksumVerified: false,
        payloadJson: '',
        errorNote: 'Mixed packet hashes detected — clear and scan frames from a single QR stream.',
      };
    }
    partMap.set(idx, body);
  }

  if (partMap.size < expectedTotal) {
    return {
      complete: false,
      receivedFrames: partMap.size,
      totalFrames: expectedTotal,
      checksumVerified: false,
      payloadJson: '',
      errorNote: `Collected ${partMap.size}/${expectedTotal} frames — scan remaining ${
        expectedTotal - partMap.size
      } frame(s).`,
    };
  }

  const ordered: string[] = [];
  for (let i = 1; i <= expectedTotal; i += 1) {
    ordered.push(partMap.get(i) || '');
  }
  const joined = ordered.join('');
  const actualHash = computeSimpleHexChecksum(joined);
  const checksumVerified = actualHash === expectedChecksum;

  return {
    complete: checksumVerified,
    receivedFrames: partMap.size,
    totalFrames: expectedTotal,
    checksumVerified,
    payloadJson: checksumVerified ? joined : '',
    errorNote: checksumVerified ? '' : 'Checksum mismatch on reassembled payload.',
  };
}

export interface WorkspaceStorageHealthReport {
  serializedBytes: number;
  firestoreHeadroomPct: number;
  schemaValid: boolean;
  allSixPortfolioUnitsPresent: boolean;
  anomalyNotes: string[];
  isHealthy: boolean;
}

export function evaluateStorageHealthAndIntegrity(
  state: FieldhouseState
): WorkspaceStorageHealthReport {
  const json = JSON.stringify(state);
  const serializedBytes = json.length;
  const firestoreHeadroomPct = Math.max(
    0,
    Math.round(((240000 - serializedBytes) / 240000) * 100)
  );
  const anomalyNotes: string[] = [];

  const schemaValid = state.schemaVersion >= 3;
  if (!schemaValid) anomalyNotes.push(`Legacy schemaVersion (${state.schemaVersion}) needs upgrade to 3.`);

  const presentIds = new Set(state.units.map((u) => u.id));
  const missingSpecs = MY_SIX_PORTFOLIO_SPECS.filter((s) => !presentIds.has(s.unitId));
  const allSixPortfolioUnitsPresent = missingSpecs.length === 0;
  if (!allSixPortfolioUnitsPresent) {
    anomalyNotes.push(
      `Missing portfolio unit slot(s): ${missingSpecs.map((s) => s.badgeLabel).join(', ')}`
    );
  }

  const negYouth = state.units.some((u) => (u.youthMemberCount || 0) < 0);
  if (negYouth) anomalyNotes.push('Negative youthMemberCount detected on one or more units.');

  const negOutreach =
    state.droppedYouthOutreach.activePaidRenewalNeedsSync < 0 ||
    state.droppedYouthOutreach.confirmedSteppingBackOrMoved < 0 ||
    state.droppedYouthOutreach.bouncedEmailsForPhoneText < 0 ||
    state.droppedYouthOutreach.awaitingReply < 0;
  if (negOutreach) anomalyNotes.push('Negative dropped-youth counter detected.');

  if (!state.updatedAt || Number.isNaN(Date.parse(state.updatedAt))) {
    anomalyNotes.push('Invalid workspace updatedAt ISO timestamp.');
  }

  return {
    serializedBytes,
    firestoreHeadroomPct,
    schemaValid,
    allSixPortfolioUnitsPresent,
    anomalyNotes,
    isHealthy: anomalyNotes.length === 0,
  };
}

export function runAutomaticWorkspaceSelfHealer(state: FieldhouseState): {
  healedState: FieldhouseState;
  repairsApplied: number;
} {
  let repairs = 0;
  const nowIso = new Date().toISOString();

  const unitById = new Map(state.units.map((u) => [u.id, u]));
  const healedUnits = MY_SIX_PORTFOLIO_SPECS.map((spec) => {
    const existing = unitById.get(spec.unitId);
    if (!existing) {
      repairs += 1;
      return {
        id: spec.unitId,
        unitType: spec.program as 'Pack' | 'Troop',
        number: spec.badgeLabel.replace(/^[PT]-/, ''),
        name: `${spec.program} ${spec.badgeLabel.replace(/^[PT]-/, '').replace(/[BFG]$/, '')}`,
        pairedGroup:
          spec.unitId.includes('358')
            ? ('358' as const)
            : spec.unitId.includes('585')
            ? ('585' as const)
            : undefined,
        charteredOrg: '',
        meetingNight: '',
        meetingLocation: '',
        annualTargetContacts: 5,
        youthMemberCount: 0,
        health: {
          membership: 3,
          leadership: 3,
          program: 3,
          advancement: 3,
          renewalReadiness: 3,
        },
        confidentialCoachingNote: '',
        leaders: [],
      };
    }
    if ((existing.youthMemberCount || 0) < 0 || (existing.annualTargetContacts || 0) < 1) {
      repairs += 1;
      return {
        ...existing,
        youthMemberCount: Math.max(0, existing.youthMemberCount || 0),
        annualTargetContacts: Math.max(1, existing.annualTargetContacts || 5),
      };
    }
    return existing;
  });

  const dyo = state.droppedYouthOutreach;
  const healedDyo = {
    ...dyo,
    activePaidRenewalNeedsSync: Math.max(0, Math.floor(dyo.activePaidRenewalNeedsSync || 0)),
    confirmedSteppingBackOrMoved: Math.max(0, Math.floor(dyo.confirmedSteppingBackOrMoved || 0)),
    bouncedEmailsForPhoneText: Math.max(0, Math.floor(dyo.bouncedEmailsForPhoneText || 0)),
    awaitingReply: Math.max(0, Math.floor(dyo.awaitingReply || 0)),
  };
  if (
    healedDyo.activePaidRenewalNeedsSync !== dyo.activePaidRenewalNeedsSync ||
    healedDyo.confirmedSteppingBackOrMoved !== dyo.confirmedSteppingBackOrMoved ||
    healedDyo.bouncedEmailsForPhoneText !== dyo.bouncedEmailsForPhoneText ||
    healedDyo.awaitingReply !== dyo.awaitingReply
  ) {
    repairs += 1;
  }

  const nextSchema = Math.max(3, state.schemaVersion || 3);
  if (nextSchema !== state.schemaVersion) repairs += 1;

  const validUpdatedAt =
    state.updatedAt && !Number.isNaN(Date.parse(state.updatedAt)) ? state.updatedAt : nowIso;
  if (validUpdatedAt !== state.updatedAt) repairs += 1;

  const s2w9 = resolveSeason2Wave9Operations(state);

  return {
    healedState: {
      ...state,
      schemaVersion: nextSchema,
      units: healedUnits,
      droppedYouthOutreach: healedDyo,
      season2Wave9Operations: {
        ...s2w9,
        lastSelfHealIso: nowIso,
      },
      updatedAt: nowIso,
    },
    repairsApplied: repairs,
  };
}

export function buildSelectiveRoleExportJson(
  state: FieldhouseState,
  roleScope: 'units' | 'roundtable' | 'troop377',
  includeConfidentialNotes = false
): string {
  const profile = resolveActiveProfile(state.profileOverride);
  if (roleScope === 'units') {
    const sanitizedUnits = state.units.map((u) => ({
      ...u,
      confidentialCoachingNote: includeConfidentialNotes ? u.confidentialCoachingNote : '',
    }));
    return JSON.stringify(
      {
        exportKind: 'frontier-fieldhouse-role-slice',
        roleScope: 'units',
        exportedAt: new Date().toISOString(),
        scouter: profile.name,
        confidentialIncluded: includeConfidentialNotes,
        units: sanitizedUnits,
        contacts: state.contacts,
        droppedYouthOutreach: state.droppedYouthOutreach,
        renewalBridgingChecklist: state.renewalBridgingChecklist,
        charterAndVisibilityByUnit:
          resolveSeason2Wave6Operations(state).charterAndVisibilityByUnit,
        unitSummerCampByUnit: resolveSeason2Wave7Operations(state).unitSummerCampByUnit,
        troopPatrolCoachingByTroop:
          resolveSeason2Wave11Operations(state).troopPatrolCoachingByTroop,
        packDenActivationByPack:
          resolveSeason2Wave12Operations(state).packDenActivationByPack,
      },
      null,
      2
    );
  }

  if (roleScope === 'roundtable') {
    return JSON.stringify(
      {
        exportKind: 'frontier-fieldhouse-role-slice',
        roleScope: 'roundtable',
        exportedAt: new Date().toISOString(),
        scouter: profile.name,
        confidentialIncluded: includeConfidentialNotes,
        roundtable: {
          ...state.roundtable,
          commissionerPrivateNotes: includeConfidentialNotes
            ? state.roundtable.commissionerPrivateNotes
            : '',
        },
        districtActivities: state.districtActivities,
        stationJudge: state.stationJudge,
        districtFlyerChannels: resolveSeason2Wave6Operations(state).districtFlyerChannels,
        peerUcAssignedUnitCodes: resolveSeason2Wave8Operations(state).peerUcAssignedUnitCodes,
        rtScoutsBsaPlcClinic: resolveSeason2Wave11Operations(state).rtScoutsBsaPlcClinic,
        rtNewCubLeaderHuddle: resolveSeason2Wave12Operations(state).rtNewCubLeaderHuddle,
        rtInteractiveSuite: resolveSeason2Wave13Operations(state),
      },
      null,
      2
    );
  }

  return JSON.stringify(
    {
      exportKind: 'frontier-fieldhouse-role-slice',
      roleScope: 'troop377',
      exportedAt: new Date().toISOString(),
      scouter: profile.name,
      troopCampaigns: state.troopCampaigns,
      fundraiserCalculator: state.fundraiserCalculator,
      hmsrCamp: state.hmsrCamp,
      outingCalculator: state.outingCalculator,
      scoutSundayPlan: resolveSeason2Wave6Operations(state).troop377ScoutSundayPlan,
      hmsrWeeklongOps: {
        dailyCheckIns: resolveSeason2Wave7Operations(state).hmsrDailyCheckIns,
        adultRotationShifts: resolveSeason2Wave7Operations(state).hmsrAdultRotationShifts,
        medicalAndHeatAudit: resolveSeason2Wave7Operations(state).hmsrMedicalAndHeatAudit,
      },
      adultRecognitionRoster:
        resolveSeason2Wave8Operations(state).troop377AdultRecognitionRoster,
      troop377AsmCoachingMatrix:
        resolveSeason2Wave11Operations(state).troop377AsmCoachingMatrix,
      multiFundraiserAndStewardship: resolveSeason2Wave14Operations(state),
    },
    null,
    2
  );
}

export interface ConfidentialityFirewallAuditResult {
  passed: boolean;
  surfacesCheckedCount: number;
  leaksDetected: string[];
  checkedSurfaceLabels: string[];
}

/**
 * Live red-team auditor injecting canary confidential markers and verifying
 * 0 leaks across all shareable export & QR surfaces.
 */
export function runConfidentialityFirewallLiveAudit(
  state: FieldhouseState
): ConfidentialityFirewallAuditResult {
  const unitCanary = '__CANARY_UNIT_CONFIDENTIAL_DO_NOT_LEAK_991__';
  const rtCanary = '__CANARY_RT_PRIVATE_NOTE_DO_NOT_LEAK_992__';

  const liveSecrets = [
    ...state.units
      .map((u) => (u.confidentialCoachingNote || '').trim())
      .filter((s) => s.length >= 6),
    (state.roundtable.commissionerPrivateNotes || '').trim(),
  ].filter((s) => s.length >= 6);

  const canaryState: FieldhouseState = {
    ...state,
    units: state.units.map((u, idx) =>
      idx === 0 ? { ...u, confidentialCoachingNote: unitCanary } : u
    ),
    roundtable: {
      ...state.roundtable,
      commissionerPrivateNotes: rtCanary,
    },
  };

  const surfaces: { label: string; output: string }[] = [
    {
      label: 'Chartered Partner & Visibility Brief',
      output: buildCharterPartnerAndVisibilityBriefText(canaryState),
    },
    {
      label: '6-Unit Summer & Day Camp Brief',
      output: buildSixUnitSummerCampBriefText(canaryState),
    },
    {
      label: 'Sanitized Peer-UC Co-Visit Brief',
      output: buildSanitizedPeerUcHandoffBriefText(canaryState, 'pack-307'),
    },
    {
      label: 'Smart Coaching Prep Sheet',
      output: buildSmartCoachingPrepBriefText(canaryState),
    },
    {
      label: '14-Day Cross-Role Gameplan',
      output: buildPriorityInboxGameplanText(canaryState),
    },
    {
      label: 'Troop Patrol Method & Pack Den Onboarding Briefs',
      output:
        buildTroopPlcCoachingBriefText(canaryState) +
        '\n' +
        buildPackDenOnboardingBriefText(canaryState),
    },
    {
      label: 'Oley RT Facilitation & Troop 377F Fundraising Briefs',
      output:
        buildOleyRtFacilitationPacketText(canaryState) +
        '\n' +
        buildTroop377FundraiserAndStewardshipBriefText(canaryState),
    },
    {
      label: 'Multi-Frame QR Relay & Sanitized Role Exports',
      output:
        buildMultiFrameOfflineQrRelay(canaryState, 'six-unit-matrix').rawPayloadJson +
        '\n' +
        buildSelectiveRoleExportJson(canaryState, 'units', false) +
        '\n' +
        buildSelectiveRoleExportJson(canaryState, 'roundtable', false),
    },
  ];

  const leaksDetected: string[] = [];
  for (const surf of surfaces) {
    if (surf.output.includes(unitCanary) || surf.output.includes(rtCanary)) {
      leaksDetected.push(`${surf.label}: leaked confidential canary`);
    }
    for (const liveSec of liveSecrets) {
      if (surf.output.includes(liveSec)) {
        leaksDetected.push(`${surf.label}: leaked live confidential note`);
      }
    }
  }

  return {
    passed: leaksDetected.length === 0,
    surfacesCheckedCount: surfaces.length,
    leaksDetected,
    checkedSurfaceLabels: surfaces.map((s) => s.label),
  };
}

// ============================================================================
// WAVES 6–9 2027 POLICY REFEREE RULINGS (CHARTER, RESIDENT CAMP, ADULT REG & DIGITAL)
// ============================================================================

export interface Policy2027Waves6To9Ruling {
  id: string;
  domainBadge: 'Charter & Facility' | 'Resident Camp & Part C' | 'Adult Reg & 91U' | 'Digital Two-Deep';
  topicTitle: string;
  verdictBadge: string;
  ruleSummary: string;
  fieldChecklist: string[];
  citation: string;
}

export const GOVERNANCE_CAMP_ADULT_DIGITAL_2027_RULINGS: readonly Policy2027Waves6To9Ruling[] =
  [
    // Wave 6: Chartered Org, Insurance & Facility Use
    {
      id: 'charter-cor-ih-agreement-2027',
      domainBadge: 'Charter & Facility',
      topicTitle: 'Annual Charter Agreement, IH & COR Authority',
      verdictBadge: 'REQUIRED ANNUALLY',
      ruleSummary:
        'Every Chartered Organization executes the Annual Charter Agreement through its Institutional Head (IH) and appoints a Chartered Organization Representative (COR) who approves all adult leaders.',
      fieldChecklist: [
        'IH (or COR delegated in writing) signs the Annual Charter Agreement before renewal cutoff.',
        'COR & Committee Chair approve every adult registration; no adult serves before active registration & current SAFEguarding.',
        'COR may dual-register as Committee Chair or Committee Member within the same Chartered Organization.',
      ],
      citation: 'Scouting America Rules & Regulations — Chartered Organizations & Annual Agreement (2027)',
    },
    {
      id: 'coi-facility-insurance-2027',
      domainBadge: 'Charter & Facility',
      topicTitle: 'Certificates of Insurance (COI) & Hold-Harmless Contracts',
      verdictBadge: 'COUNCIL SIGNS CONTRACTS',
      ruleSummary:
        'Unit volunteers must never sign facility leases or hold-harmless indemnity clauses personally; submit COI requests and facility contracts through Hawk Mountain Council.',
      fieldChecklist: [
        'Request Certificates of Insurance (COI) via Hawk Mountain Council service center 2–3 weeks before events.',
        'Scouting general liability covers official Scouting activities; vehicle owners provide primary auto liability first.',
        'Leave borrowed halls, churches, and campsites cleaner than found after every meeting.',
      ],
      citation: '2027 Guide to Safe Scouting — Insurance & Facility Contracts',
    },
    // Wave 7: Resident Camp, High Adventure & AHMR Part C
    {
      id: 'resident-camp-part-c-72hr-2027',
      domainBadge: 'Resident Camp & Part C',
      topicTitle: 'Resident Camp >72-Hour AHMR Part C Physician Exam',
      verdictBadge: 'MANDATORY >72 HOURS',
      ruleSummary:
        'Any campout, HMSR summer camp week, or trek exceeding 72 cumulative hours requires Annual Health & Medical Record Parts A, B, AND Part C signed by a certified licensed health-care provider within 12 months.',
      fieldChecklist: [
        'School sports physicals cannot substitute for the official Scouting America AHMR Part C form.',
        'Applies equally to all attending youth AND all attending adults staying >72 cumulative hours.',
        'Store physical paper copies in a locked/private unit medical binder (never post youth medical PII publicly).',
      ],
      citation: '2027 Guide to Safe Scouting — Medical Information & First Aid (AHMR Parts A/B/C)',
    },
    {
      id: 'high-adventure-age-med-lockbox-2027',
      domainBadge: 'Resident Camp & Part C',
      topicTitle: 'High-Adventure Age Minimums & Camp Medication Lockbox',
      verdictBadge: 'AGE 13/14+ & LOCKED MEDS',
      ruleSummary:
        'National/council high-adventure treks require program age minimums (typically 13+ or 14+ by departure date), and prescription medications at resident camp must be secured per council/camp lockbox policy except emergency rescue inhalers/epinephrine.',
      fieldChecklist: [
        'Verify age-appropriate guidelines before signing youth up for COPE, climbing, ATV, or backcountry treks.',
        'Keep life-saving rescue meds (EpiPen, rescue inhaler) immediately accessible while locking controlled meds.',
        'Enforce hydration breaks and buddy checks during high heat-index afternoons at HMSR.',
      ],
      citation: '2027 Guide to Safe Scouting — Age-Appropriate Guidelines & Medication Administration',
    },
    // Wave 8: Adult Registration Categories, Multiple Reg & 91U
    {
      id: 'multiple-registration-and-91u-2027',
      domainBadge: 'Adult Reg & 91U',
      topicTitle: 'Multiple Adult Registration ($0 Duplicate Fee) & Unit Scouter Reserve (91U)',
      verdictBadge: 'COUNTS FOR TWO-DEEP (21+)',
      ruleSummary:
        'An adult with an active paid primary Scouting registration may multiple-register in additional unit/district roles without paying a duplicate national fee; Unit Scouter Reserve (91U) is a registered unit role that counts toward 21+ two-deep leadership when YPT/SAFEguarding is current.',
      fieldChecklist: [
        'Verify active registration on official my.scouting roster (Dec 31, 2026 grace periods ended; active registration required Jan 1, 2027).',
        'Unit Scouter Reserve (91U) requires COR approval and current SAFEguarding Youth training.',
        'Merit Badge Counselor-only (position code 42) is a district/council role and NEVER counts toward unit two-deep leadership.',
      ],
      citation: 'Scouting America 2027 Registration Guidebook & Early-2027 GTSS Leadership Requirements',
    },
    // Wave 9: Digital Privacy & Two-Deep Electronic Comms
    {
      id: 'digital-two-deep-texting-social-2027',
      domainBadge: 'Digital Two-Deep',
      topicTitle: 'No 1-on-1 Electronic Comms, Texting & Youth Digital Privacy',
      verdictBadge: 'COPY PARENT OR 2ND ADULT',
      ruleSummary:
        'Private one-on-one electronic communication (SMS text, direct message, email, phone call, Discord, Band, or social app) between any adult leader and a youth is strictly prohibited.',
      fieldChecklist: [
        'Always include the Scout’s parent/guardian or a second registered adult leader on every text, email, or DM.',
        'Do not post youth full names alongside photos or live camp GPS coordinates on public social pages.',
        'Honor family photo/media opt-outs and moderate official unit group chats with two-deep adult visibility.',
      ],
      citation: '2027 Barriers to Abuse / SAFEguarding Youth — Digital & Social Media Policy',
    },
  ] as const;

export function formatPolicy2027Waves6To9ShareText(
  ruling: Policy2027Waves6To9Ruling
): string {
  return [
    `2027 SCOUTING AMERICA POLICY REFEREE — ${ruling.topicTitle.toUpperCase()}`,
    `Verdict: ${ruling.verdictBadge} (${ruling.domainBadge})`,
    ruling.ruleSummary,
    ...ruling.fieldChecklist.map((b) => `• ${b}`),
    `Citation: ${ruling.citation}`,
  ].join('\n');
}
