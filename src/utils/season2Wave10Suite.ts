import {
  ArchivedScoutingSeasonRecord,
  FieldhouseSeasonalLensId,
  FieldhouseState,
  ResolvedFieldhouseSeasonId,
  Season2Wave10OperationsState,
  TabId,
} from '../types';
import { formatCompactUnitMetricsSummary } from './officialUnitMetrics';
import { MY_SIX_PORTFOLIO_SPECS } from './wave5FieldSuite';
import {
  evaluateFrontier44CommissionerCoverage,
  evaluatePortfolioCharterAndVisibility,
  evaluateSixUnitSummerCampReadiness,
  evaluateTroop377HmsrWeeklongOps,
  evaluateDistrictFlyerDistribution,
  runConfidentialityFirewallLiveAudit,
} from './season2Waves6To9Suite';
import {
  evaluateOleyRtInteractiveSuite,
  evaluatePackDenOnboardingPortfolio,
  evaluateTroop377MultiFundraiserAndStewardship,
  evaluateTroopPatrolMethodPortfolio,
} from './season2Waves11To14Suite';
import type { DrawerSummaryPill } from '../components/CollapsibleToolsSection';

export interface SeasonalLensMeta {
  id: ResolvedFieldhouseSeasonId;
  shortLabel: string;
  wristBadge: string;
  widgetBadge: string;
  headline: string;
  coachingFocusPrompt: string;
  preferredUnitsCategoryId: 'coaching' | 'program' | 'leadership';
  preferredRtCategoryId: 'clinics' | 'attendance' | 'huddle';
  preferredDistrictEventsCategoryId: 'safety' | 'planning' | 'scoring';
  preferredTroopEventsCategoryId: 'budget' | 'recognition';
  preferredTroopHmsrCategoryId: 'campsite' | 'hmsr';
  preferredPolicyCategoryId: 'winter-cub' | 'camping-travel' | 'governance';
  recommendedTab: TabId;
}

export const SEASONAL_LENS_CATALOG: SeasonalLensMeta[] = [
  {
    id: 'fall-recruiting',
    shortLabel: 'Fall Recruiting',
    wristBadge: '🍂 Fall',
    widgetBadge: 'FALL RECRUITING',
    headline: 'Join-Scouting Nights, School E-Flyers, BeAScout Pins & Den Startup',
    coachingFocusPrompt:
      'Verify BeAScout pin coordinates, school-district flyer approvals, and 30-day new-family outdoor welcome.',
    preferredUnitsCategoryId: 'leadership',
    preferredRtCategoryId: 'clinics',
    preferredDistrictEventsCategoryId: 'planning',
    preferredTroopEventsCategoryId: 'budget',
    preferredTroopHmsrCategoryId: 'campsite',
    preferredPolicyCategoryId: 'governance',
    recommendedTab: 'units',
  },
  {
    id: 'winter-klondike-renewal',
    shortLabel: 'Winter Klondike/Renewal',
    wristBadge: '❄️ Winter',
    widgetBadge: 'WINTER KLONDIKE',
    headline: 'Klondike Derby, Charter Agreements, Scout Sunday & Winter Fundraiser',
    coachingFocusPrompt:
      'Check active Jan 1 registrations (no legacy grace period), cold-weather sled readiness, and Feb 8 fundraiser logistics.',
    preferredUnitsCategoryId: 'coaching',
    preferredRtCategoryId: 'huddle',
    preferredDistrictEventsCategoryId: 'safety',
    preferredTroopEventsCategoryId: 'recognition',
    preferredTroopHmsrCategoryId: 'campsite',
    preferredPolicyCategoryId: 'winter-cub',
    recommendedTab: 'roundtable',
  },
  {
    id: 'spring-crossover',
    shortLabel: 'Spring Crossover',
    wristBadge: '🌉 Spring',
    widgetBadge: 'SPRING CROSSOVER',
    headline: 'AOL-to-Troop Bridging, Blue & Gold, Feeder Open House & BALOO Bench',
    coachingFocusPrompt:
      'Confirm every graduating Arrow of Light Scout has a committed Troop home and my.scouting transfer plan.',
    preferredUnitsCategoryId: 'program',
    preferredRtCategoryId: 'clinics',
    preferredDistrictEventsCategoryId: 'planning',
    preferredTroopEventsCategoryId: 'recognition',
    preferredTroopHmsrCategoryId: 'campsite',
    preferredPolicyCategoryId: 'winter-cub',
    recommendedTab: 'units',
  },
  {
    id: 'summer-hmsr',
    shortLabel: 'Summer HMSR',
    wristBadge: '🏕️ Summer',
    widgetBadge: 'SUMMER HMSR',
    headline: 'HMSR Weeklong 7-Day Two-Deep Rotation, AHMR Part C & Cub Day Camp',
    coachingFocusPrompt:
      'Audit unbroken 7-day 21+ & female-overnight coverage at HMSR, Part C physician physicals, and medication lockboxes.',
    preferredUnitsCategoryId: 'program',
    preferredRtCategoryId: 'attendance',
    preferredDistrictEventsCategoryId: 'scoring',
    preferredTroopEventsCategoryId: 'budget',
    preferredTroopHmsrCategoryId: 'hmsr',
    preferredPolicyCategoryId: 'camping-travel',
    recommendedTab: 'troop377',
  },
];

export function detectAutoSeasonFromDate(
  todayIso: string = new Date().toISOString().slice(0, 10)
): ResolvedFieldhouseSeasonId {
  const month = Number((todayIso || '').slice(5, 7)) || 1;
  if (month >= 9 && month <= 11) return 'fall-recruiting';
  if (month === 12 || month === 1 || month === 2) return 'winter-klondike-renewal';
  if (month >= 3 && month <= 5) return 'spring-crossover';
  return 'summer-hmsr';
}

export function computeDefaultScoutingSeasonLabel(
  todayIso: string = new Date().toISOString().slice(0, 10)
): string {
  const yr = Number((todayIso || '').slice(0, 4)) || 2027;
  const mo = Number((todayIso || '').slice(5, 7)) || 1;
  // National Scouting Year runs Jun 1 -> May 31
  if (mo >= 6) {
    return `${yr}-${yr + 1} Scouting Year`;
  }
  return `${yr - 1}-${yr} Scouting Year`;
}

export function createDefaultSeason2Wave10State(
  todayIso: string = new Date().toISOString().slice(0, 10)
): Season2Wave10OperationsState {
  return {
    seasonalLensMode: 'auto',
    activeSeasonLabel: computeDefaultScoutingSeasonLabel(todayIso),
    archivedSeasons: [],
    selectedComparisonArchiveId: '',
    resetAnnualCheckboxesOnRollForward: true,
  };
}

export function resolveSeason2Wave10Operations(
  state: FieldhouseState,
  todayIso: string = new Date().toISOString().slice(0, 10)
): Season2Wave10OperationsState {
  const base = createDefaultSeason2Wave10State(todayIso);
  const raw = state.season2Wave10Operations;
  if (!raw) return base;

  const validModes = new Set<FieldhouseSeasonalLensId>([
    'auto',
    'fall-recruiting',
    'winter-klondike-renewal',
    'spring-crossover',
    'summer-hmsr',
  ]);
  const mode: FieldhouseSeasonalLensId = validModes.has(raw.seasonalLensMode)
    ? raw.seasonalLensMode
    : 'auto';

  const archives: ArchivedScoutingSeasonRecord[] = Array.isArray(raw.archivedSeasons)
    ? raw.archivedSeasons
        .filter((a) => Boolean(a && a.id && (a.seasonLabel || '').trim()))
        .map((a) => ({
          id: a.id,
          seasonLabel: a.seasonLabel.trim(),
          archivedDateIso: (a.archivedDateIso || '').trim(),
          unitContactsByUnit: a.unitContactsByUnit || {},
          totalPortfolioContacts: Math.max(
            0,
            Math.floor(Number(a.totalPortfolioContacts) || 0)
          ),
          unitsAtFivePlusCount: Math.max(
            0,
            Math.min(6, Math.floor(Number(a.unitsAtFivePlusCount) || 0))
          ),
          unitEndMetricsByUnit: a.unitEndMetricsByUnit || {},
          rtMonthsLoggedCount: Math.max(
            0,
            Math.floor(Number(a.rtMonthsLoggedCount) || 0)
          ),
          rtPeakUnitsPresentCount: Math.max(
            0,
            Math.min(44, Math.floor(Number(a.rtPeakUnitsPresentCount) || 0))
          ),
          rtAverageUnitsPresentCount: Math.max(
            0,
            Math.min(44, Math.floor(Number(a.rtAverageUnitsPresentCount) || 0))
          ),
          troop377OutingsCount: Math.max(
            0,
            Math.floor(Number(a.troop377OutingsCount) || 0)
          ),
          troop377HmsrYouthCount: Math.max(
            0,
            Math.floor(Number(a.troop377HmsrYouthCount) || 0)
          ),
          troop377ServiceHoursTotal: Math.max(
            0,
            Number(a.troop377ServiceHoursTotal) || 0
          ),
          seasonHighlightsNote: (a.seasonHighlightsNote || '').trim(),
          updatedAt: a.updatedAt || '',
        }))
    : [];

  return {
    seasonalLensMode: mode,
    activeSeasonLabel:
      (raw.activeSeasonLabel || '').trim() || base.activeSeasonLabel,
    archivedSeasons: archives,
    selectedComparisonArchiveId: (raw.selectedComparisonArchiveId || '').trim(),
    resetAnnualCheckboxesOnRollForward:
      raw.resetAnnualCheckboxesOnRollForward !== false,
  };
}

export function evaluateActiveSeasonalLens(
  state: FieldhouseState,
  todayIso: string = new Date().toISOString().slice(0, 10)
): {
  configuredMode: FieldhouseSeasonalLensId;
  effectiveSeasonId: ResolvedFieldhouseSeasonId;
  isAutoDetected: boolean;
  meta: SeasonalLensMeta;
  activeSeasonLabel: string;
} {
  const s2w10 = resolveSeason2Wave10Operations(state, todayIso);
  const autoId = detectAutoSeasonFromDate(todayIso);
  const effectiveId: ResolvedFieldhouseSeasonId =
    s2w10.seasonalLensMode === 'auto' ? autoId : s2w10.seasonalLensMode;
  const meta =
    SEASONAL_LENS_CATALOG.find((m) => m.id === effectiveId) ||
    SEASONAL_LENS_CATALOG[1];

  return {
    configuredMode: s2w10.seasonalLensMode,
    effectiveSeasonId: effectiveId,
    isAutoDetected: s2w10.seasonalLensMode === 'auto',
    meta,
    activeSeasonLabel: s2w10.activeSeasonLabel,
  };
}

// ============================================================================
// LIVE SEASON SNAPSHOT & MULTI-YEAR ROLL-FORWARD WIZARD
// ============================================================================

export interface LiveSeasonAggregateStats {
  seasonLabel: string;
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
}

export function computeLiveSeasonAggregateStats(
  state: FieldhouseState,
  todayIso: string = new Date().toISOString().slice(0, 10)
): LiveSeasonAggregateStats {
  const s2w10 = resolveSeason2Wave10Operations(state, todayIso);
  const refYear = (todayIso || '2027').slice(0, 4);
  const useScoutingYear = Boolean(state.commissionerRecognition?.useScoutingYear);
  const refMonth = Number((todayIso || '').slice(5, 7)) || 1;
  const windowStart = useScoutingYear
    ? refMonth >= 6
      ? `${refYear}-06-01`
      : `${Number(refYear) - 1}-06-01`
    : `${refYear}-01-01`;
  const windowEnd = useScoutingYear
    ? refMonth >= 6
      ? `${Number(refYear) + 1}-05-31`
      : `${refYear}-05-31`
    : `${refYear}-12-31`;

  const unitContactsByUnit: Record<string, number> = {};
  const unitEndMetricsByUnit: Record<string, string> = {};
  let totalPortfolioContacts = 0;
  let unitsAtFivePlusCount = 0;

  for (const spec of MY_SIX_PORTFOLIO_SPECS) {
    const unit = state.units.find((u) => u.id === spec.unitId);
    const cnt = state.contacts.filter(
      (c) =>
        c.contactDate >= windowStart &&
        c.contactDate <= windowEnd &&
        (c.unitId === spec.unitId ||
          (unit?.pairedGroup === '358' && c.unitId === 'paired-358') ||
          (unit?.pairedGroup === '585' && c.unitId === 'paired-585'))
    ).length;
    unitContactsByUnit[spec.unitId] = cnt;
    totalPortfolioContacts += cnt;
    if (cnt >= (unit?.annualTargetContacts || 5)) {
      unitsAtFivePlusCount += 1;
    }
    unitEndMetricsByUnit[spec.unitId] = unit
      ? formatCompactUnitMetricsSummary(unit)
      : '— (0/6)';
  }

  const rtHistory = state.season2Wave1Operations?.rtMonthlyAttendanceHistory || [];
  const livePresentCount = state.districtOpsV410?.rtPresentUnitCodes?.length || 0;
  const allTurnouts = [
    ...rtHistory.map((m) => m.presentUnitCodes.length),
    ...(livePresentCount > 0 ? [livePresentCount] : []),
  ];
  const rtMonthsLoggedCount =
    rtHistory.length + (rtHistory.length === 0 && livePresentCount > 0 ? 1 : 0);
  const rtPeakUnitsPresentCount =
    allTurnouts.length > 0 ? Math.max(...allTurnouts) : 0;
  const rtAverageUnitsPresentCount =
    allTurnouts.length > 0
      ? Math.round(allTurnouts.reduce((a, b) => a + b, 0) / allTurnouts.length)
      : 0;

  const serviceProjects = state.wave7Operations?.troop377ServiceProjects || [];
  const troop377ServiceHoursTotal =
    Math.round(
      serviceProjects.reduce(
        (acc, p) =>
          acc +
          (Math.max(0, Number(p.youthCount) || 0) +
            Math.max(0, Number(p.adultCount) || 0)) *
            Math.max(0, Number(p.hoursPerPerson) || 0),
        0
      ) * 10
    ) / 10;

  const planned6Mo =
    state.season2Wave2Operations?.troop377SeasonalRunway?.plannedCampoutsNext6Months || 0;
  const troopMilestonesCount = state.milestones.filter(
    (m) => m.category === 'Troop 377'
  ).length;
  const troop377OutingsCount = Math.max(
    planned6Mo,
    troopMilestonesCount + state.troopCampaigns.length
  );

  return {
    seasonLabel: s2w10.activeSeasonLabel,
    unitContactsByUnit,
    totalPortfolioContacts,
    unitsAtFivePlusCount,
    unitEndMetricsByUnit,
    rtMonthsLoggedCount,
    rtPeakUnitsPresentCount,
    rtAverageUnitsPresentCount,
    troop377OutingsCount,
    troop377HmsrYouthCount: Math.max(0, state.hmsrCamp?.youthAttendingCount || 0),
    troop377ServiceHoursTotal,
  };
}

export interface RollForwardPreviewSummary {
  archivingSeasonLabel: string;
  nextSeasonLabel: string;
  preservedUnitsCount: number;
  preservedKeyLeadersCount: number;
  preservedRtVenue: string;
  liveStatsToArchive: LiveSeasonAggregateStats;
}

export function suggestNextScoutingSeasonLabel(currentLabel: string): string {
  const match = (currentLabel || '').match(/(\d{4})\s*[-–/]\s*(\d{4})/);
  if (match) {
    const y1 = Number(match[1]) + 1;
    const y2 = Number(match[2]) + 1;
    return `${y1}-${y2} Scouting Year`;
  }
  const singleYear = (currentLabel || '').match(/(\d{4})/);
  if (singleYear) {
    const nextYr = Number(singleYear[1]) + 1;
    return `${nextYr}-${nextYr + 1} Scouting Year`;
  }
  return '2027-2028 Scouting Year';
}

export function previewSeasonRollForward(
  state: FieldhouseState,
  nextSeasonLabelOverride?: string,
  todayIso: string = new Date().toISOString().slice(0, 10)
): RollForwardPreviewSummary {
  const live = computeLiveSeasonAggregateStats(state, todayIso);
  const nextLabel =
    (nextSeasonLabelOverride || '').trim() ||
    suggestNextScoutingSeasonLabel(live.seasonLabel);
  const preservedKeyLeadersCount = state.units.reduce(
    (sum, u) => sum + u.leaders.filter((l) => (l.name || '').trim().length > 0).length,
    0
  );

  return {
    archivingSeasonLabel: live.seasonLabel,
    nextSeasonLabel: nextLabel,
    preservedUnitsCount: state.units.length,
    preservedKeyLeadersCount,
    preservedRtVenue: state.roundtable.location || 'Christ Lutheran Church, Oley, PA',
    liveStatsToArchive: live,
  };
}

/**
 * Executes the Multi-Year Scouting Season Roll-Forward:
 * - Captures an immutable ArchivedScoutingSeasonRecord (sanitized, zero confidential notes & zero Youth PII)
 * - Keeps all 6 unit rosters, Key-3 contacts, meeting nights, chartered partners, Oley RT venue, and Troop 377F adult leaders intact
 * - Optionally resets annual cycle checkboxes so the new Scouting Year starts crisp
 */
export function executeSeasonRollForward(
  state: FieldhouseState,
  options: {
    nextSeasonLabel?: string;
    seasonHighlightsNote?: string;
    resetAnnualCheckboxes?: boolean;
  } = {},
  todayIso: string = new Date().toISOString().slice(0, 10)
): {
  nextState: FieldhouseState;
  archivedRecord: ArchivedScoutingSeasonRecord;
} {
  const s2w10 = resolveSeason2Wave10Operations(state, todayIso);
  const preview = previewSeasonRollForward(state, options.nextSeasonLabel, todayIso);
  const nowIso = new Date().toISOString();
  const shouldReset =
    options.resetAnnualCheckboxes ?? s2w10.resetAnnualCheckboxesOnRollForward;

  const archivedRecord: ArchivedScoutingSeasonRecord = {
    id: `season-${Date.now()}`,
    seasonLabel: preview.archivingSeasonLabel,
    archivedDateIso: todayIso,
    unitContactsByUnit: preview.liveStatsToArchive.unitContactsByUnit,
    totalPortfolioContacts: preview.liveStatsToArchive.totalPortfolioContacts,
    unitsAtFivePlusCount: preview.liveStatsToArchive.unitsAtFivePlusCount,
    unitEndMetricsByUnit: preview.liveStatsToArchive.unitEndMetricsByUnit,
    rtMonthsLoggedCount: preview.liveStatsToArchive.rtMonthsLoggedCount,
    rtPeakUnitsPresentCount: preview.liveStatsToArchive.rtPeakUnitsPresentCount,
    rtAverageUnitsPresentCount:
      preview.liveStatsToArchive.rtAverageUnitsPresentCount,
    troop377OutingsCount: preview.liveStatsToArchive.troop377OutingsCount,
    troop377HmsrYouthCount: preview.liveStatsToArchive.troop377HmsrYouthCount,
    troop377ServiceHoursTotal:
      preview.liveStatsToArchive.troop377ServiceHoursTotal,
    seasonHighlightsNote: (options.seasonHighlightsNote || '').trim(),
    updatedAt: nowIso,
  };

  const updatedArchives = [
    archivedRecord,
    ...s2w10.archivedSeasons.filter(
      (a) => a.seasonLabel.toLowerCase() !== archivedRecord.seasonLabel.toLowerCase()
    ),
  ];

  let nextState: FieldhouseState = {
    ...state,
    season2Wave10Operations: {
      ...s2w10,
      activeSeasonLabel: preview.nextSeasonLabel,
      archivedSeasons: updatedArchives,
      selectedComparisonArchiveId: archivedRecord.id,
      resetAnnualCheckboxesOnRollForward: shouldReset,
    },
    updatedAt: nowIso,
  };

  if (shouldReset) {
    nextState = {
      ...nextState,
      renewalBridgingChecklist: state.renewalBridgingChecklist.map((item) => ({
        ...item,
        completed: false,
      })),
      districtOpsV410: state.districtOpsV410
        ? {
            ...state.districtOpsV410,
            rtPresentUnitCodes: [],
          }
        : state.districtOpsV410,
      season2Wave1Operations: state.season2Wave1Operations
        ? {
            ...state.season2Wave1Operations,
            rtMonthlyAttendanceHistory: [],
          }
        : state.season2Wave1Operations,
      hmsrCamp: {
        ...state.hmsrCamp,
        depositMilestones: state.hmsrCamp.depositMilestones.map((m) => ({
          ...m,
          completed: false,
        })),
      },
      season2Wave7Operations: state.season2Wave7Operations
        ? {
            ...state.season2Wave7Operations,
            hmsrDailyCheckIns: Object.fromEntries(
              ['sun', 'mon', 'tue', 'wed', 'thu', 'fri', 'sat'].map((dk) => [
                dk,
                { dayKey: dk, checkedIn: false, highlightOrActionNote: '' },
              ])
            ),
          }
        : state.season2Wave7Operations,
    };
  }

  return {
    nextState,
    archivedRecord,
  };
}

// ============================================================================
// SIDE-BY-SIDE YEAR-OVER-YEAR (YoY) COMPARISON ENGINE
// ============================================================================

export interface UnitYoYContactRow {
  unitId: string;
  badgeLabel: string;
  liveContacts: number;
  archivedContacts: number;
  deltaContacts: number;
  liveMetrics: string;
  archivedMetrics: string;
}

export interface YearOverYearComparisonReport {
  hasArchive: boolean;
  liveSeasonLabel: string;
  comparisonSeasonLabel: string;
  totalContactsLive: number;
  totalContactsArchived: number;
  totalContactsDelta: number;
  fivePlusUnitsLive: number;
  fivePlusUnitsArchived: number;
  fivePlusUnitsDelta: number;
  unitRows: UnitYoYContactRow[];
  rtMonthsLive: number;
  rtMonthsArchived: number;
  rtPeakLive: number;
  rtPeakArchived: number;
  rtPeakDelta: number;
  rtAvgLive: number;
  rtAvgArchived: number;
  rtAvgDelta: number;
  troopOutingsLive: number;
  troopOutingsArchived: number;
  troopOutingsDelta: number;
  troopHmsrYouthLive: number;
  troopHmsrYouthArchived: number;
  troopHmsrYouthDelta: number;
  troopServiceHoursLive: number;
  troopServiceHoursArchived: number;
  troopServiceHoursDelta: number;
  compactYoYContactsBadge: string;
}

export function evaluateYearOverYearComparison(
  state: FieldhouseState,
  archiveIdOverride?: string,
  todayIso: string = new Date().toISOString().slice(0, 10)
): YearOverYearComparisonReport {
  const s2w10 = resolveSeason2Wave10Operations(state, todayIso);
  const live = computeLiveSeasonAggregateStats(state, todayIso);
  const targetId = archiveIdOverride || s2w10.selectedComparisonArchiveId;
  const archive =
    s2w10.archivedSeasons.find((a) => a.id === targetId) ||
    s2w10.archivedSeasons[0] ||
    null;

  const unitRows: UnitYoYContactRow[] = MY_SIX_PORTFOLIO_SPECS.map((spec) => {
    const lc = live.unitContactsByUnit[spec.unitId] || 0;
    const ac = archive ? archive.unitContactsByUnit[spec.unitId] || 0 : 0;
    return {
      unitId: spec.unitId,
      badgeLabel: spec.badgeLabel,
      liveContacts: lc,
      archivedContacts: ac,
      deltaContacts: lc - ac,
      liveMetrics: live.unitEndMetricsByUnit[spec.unitId] || '— (0/6)',
      archivedMetrics: archive
        ? archive.unitEndMetricsByUnit[spec.unitId] || '— (0/6)'
        : '—',
    };
  });

  if (!archive) {
    return {
      hasArchive: false,
      liveSeasonLabel: live.seasonLabel,
      comparisonSeasonLabel: 'No Archived Season Yet',
      totalContactsLive: live.totalPortfolioContacts,
      totalContactsArchived: 0,
      totalContactsDelta: live.totalPortfolioContacts,
      fivePlusUnitsLive: live.unitsAtFivePlusCount,
      fivePlusUnitsArchived: 0,
      fivePlusUnitsDelta: live.unitsAtFivePlusCount,
      unitRows,
      rtMonthsLive: live.rtMonthsLoggedCount,
      rtMonthsArchived: 0,
      rtPeakLive: live.rtPeakUnitsPresentCount,
      rtPeakArchived: 0,
      rtPeakDelta: live.rtPeakUnitsPresentCount,
      rtAvgLive: live.rtAverageUnitsPresentCount,
      rtAvgArchived: 0,
      rtAvgDelta: live.rtAverageUnitsPresentCount,
      troopOutingsLive: live.troop377OutingsCount,
      troopOutingsArchived: 0,
      troopOutingsDelta: live.troop377OutingsCount,
      troopHmsrYouthLive: live.troop377HmsrYouthCount,
      troopHmsrYouthArchived: 0,
      troopHmsrYouthDelta: live.troop377HmsrYouthCount,
      troopServiceHoursLive: live.troop377ServiceHoursTotal,
      troopServiceHoursArchived: 0,
      troopServiceHoursDelta: live.troop377ServiceHoursTotal,
      compactYoYContactsBadge: `${live.totalPortfolioContacts} Visits`,
    };
  }

  const contactsDelta = live.totalPortfolioContacts - archive.totalPortfolioContacts;
  const sign = contactsDelta > 0 ? `+${contactsDelta}` : `${contactsDelta}`;

  return {
    hasArchive: true,
    liveSeasonLabel: live.seasonLabel,
    comparisonSeasonLabel: archive.seasonLabel,
    totalContactsLive: live.totalPortfolioContacts,
    totalContactsArchived: archive.totalPortfolioContacts,
    totalContactsDelta: contactsDelta,
    fivePlusUnitsLive: live.unitsAtFivePlusCount,
    fivePlusUnitsArchived: archive.unitsAtFivePlusCount,
    fivePlusUnitsDelta: live.unitsAtFivePlusCount - archive.unitsAtFivePlusCount,
    unitRows,
    rtMonthsLive: live.rtMonthsLoggedCount,
    rtMonthsArchived: archive.rtMonthsLoggedCount,
    rtPeakLive: live.rtPeakUnitsPresentCount,
    rtPeakArchived: archive.rtPeakUnitsPresentCount,
    rtPeakDelta: live.rtPeakUnitsPresentCount - archive.rtPeakUnitsPresentCount,
    rtAvgLive: live.rtAverageUnitsPresentCount,
    rtAvgArchived: archive.rtAverageUnitsPresentCount,
    rtAvgDelta:
      live.rtAverageUnitsPresentCount - archive.rtAverageUnitsPresentCount,
    troopOutingsLive: live.troop377OutingsCount,
    troopOutingsArchived: archive.troop377OutingsCount,
    troopOutingsDelta: live.troop377OutingsCount - archive.troop377OutingsCount,
    troopHmsrYouthLive: live.troop377HmsrYouthCount,
    troopHmsrYouthArchived: archive.troop377HmsrYouthCount,
    troopHmsrYouthDelta:
      live.troop377HmsrYouthCount - archive.troop377HmsrYouthCount,
    troopServiceHoursLive: live.troop377ServiceHoursTotal,
    troopServiceHoursArchived: archive.troop377ServiceHoursTotal,
    troopServiceHoursDelta:
      Math.round(
        (live.troop377ServiceHoursTotal - archive.troop377ServiceHoursTotal) * 10
      ) / 10,
    compactYoYContactsBadge: `YoY ${sign} Visits`,
  };
}

function fmtDelta(n: number, suffix = ''): string {
  if (n > 0) return `+${n}${suffix}`;
  return `${n}${suffix}`;
}

export function buildYearOverYearExecutiveBriefText(
  state: FieldhouseState,
  archiveIdOverride?: string,
  todayIso: string = new Date().toISOString().slice(0, 10)
): string {
  const rep = evaluateYearOverYearComparison(state, archiveIdOverride, todayIso);
  const profileName = state.profileOverride?.name || 'Chad D. Geist';
  const lines: string[] = [
    `FRONTIER FIELDHOUSE — SIDE-BY-SIDE YEAR-OVER-YEAR (YoY) EXECUTIVE BRIEF`,
    `Scouter: ${profileName} (Frontier District 05, Hawk Mountain Council)`,
    `Active Season: ${rep.liveSeasonLabel} vs. Baseline: ${rep.comparisonSeasonLabel}`,
    '',
    `1. 6-UNIT COMMISSIONER PORTFOLIO:`,
    `• Total Logged Contacts: ${rep.totalContactsLive} vs. ${rep.totalContactsArchived} (${fmtDelta(rep.totalContactsDelta)}) | 5+ Goal Units: ${rep.fivePlusUnitsLive}/6 vs. ${rep.fivePlusUnitsArchived}/6 (${fmtDelta(rep.fivePlusUnitsDelta)})`,
    ...rep.unitRows.map(
      (r) =>
        `  - ${r.badgeLabel}: ${r.liveContacts} vs. ${r.archivedContacts} (${fmtDelta(r.deltaContacts)}) | Metrics: ${r.liveMetrics}`
    ),
    '',
    `2. FRONTIER DISTRICT (05) OLEY ROUNDTABLE (44 UNITS):`,
    `• Months Logged: ${rep.rtMonthsLive} vs. ${rep.rtMonthsArchived} | Peak Turnout: ${rep.rtPeakLive}/44 vs. ${rep.rtPeakArchived}/44 (${fmtDelta(rep.rtPeakDelta)}) | Avg Turnout: ${rep.rtAvgLive}/44 vs. ${rep.rtAvgArchived}/44 (${fmtDelta(rep.rtAvgDelta)})`,
    '',
    `3. TROOP 377F OUTINGS, SERVICE & HMSR SUMMER CAMP:`,
    `• Outings & Campaigns: ${rep.troopOutingsLive} vs. ${rep.troopOutingsArchived} (${fmtDelta(rep.troopOutingsDelta)}) | HMSR Scouts Committed: ${rep.troopHmsrYouthLive} vs. ${rep.troopHmsrYouthArchived} (${fmtDelta(rep.troopHmsrYouthDelta)}) | Service Hours: ${rep.troopServiceHoursLive} vs. ${rep.troopServiceHoursArchived} (${fmtDelta(rep.troopServiceHoursDelta, 'h')})`,
    '',
    `(Sanitized YoY aggregate executive report — zero Youth PII & zero confidential unit coaching notes.)`,
  ];
  return lines.join('\n');
}

// ============================================================================
// DRAWER CONSOLIDATION PASS 2: LIVE COLLAPSED DRAWER HEADER SUMMARY PILLS
// ============================================================================

export function buildAllDrawerHeaderSummaryPills(
  state: FieldhouseState,
  todayIso: string = new Date().toISOString().slice(0, 10)
): {
  unitsDrawerPills: DrawerSummaryPill[];
  rtDrawerPills: DrawerSummaryPill[];
  districtEventsDrawerPills: DrawerSummaryPill[];
  troopEventsDrawerPills: DrawerSummaryPill[];
  troopHmsrDrawerPills: DrawerSummaryPill[];
  policyDrawerPills: DrawerSummaryPill[];
} {
  const season = evaluateActiveSeasonalLens(state, todayIso);
  const charter = evaluatePortfolioCharterAndVisibility(state);
  const camp = evaluateSixUnitSummerCampReadiness(state);
  const firewall = runConfidentialityFirewallLiveAudit(state);
  const yoy = evaluateYearOverYearComparison(state, undefined, todayIso);

  const cov = evaluateFrontier44CommissionerCoverage(state);
  const flyers = evaluateDistrictFlyerDistribution(state);
  const rtPresent = state.districtOpsV410?.rtPresentUnitCodes?.length || 0;
  const sledsPassed =
    state.season2Wave4Operations?.klondikeSledInspection?.sledsPassedFullGearCount ||
    0;

  const hmsrOps = evaluateTroop377HmsrWeeklongOps(state);
  const scoutSundayDate =
    state.season2Wave6Operations?.troop377ScoutSundayPlan?.eventDate || '';
  const plcEval = evaluateTroopPatrolMethodPortfolio(state);
  const denEval = evaluatePackDenOnboardingPortfolio(state);
  const rtInteractive = evaluateOleyRtInteractiveSuite(state, todayIso);
  const w14Eval = evaluateTroop377MultiFundraiserAndStewardship(state);

  return {
    unitsDrawerPills: [
      { label: season.meta.wristBadge, tone: 'amber' },
      {
        label: `Charter ${charter.charterAgreementsSignedCount}/6`,
        tone: charter.charterAgreementsSignedCount === 6 ? 'emerald' : 'slate',
      },
      {
        label: `PLC ${plcEval.youthLedStrongTroopsCount}/3 • Dens ${denEval.packsOnboarding30dReadyCount}/4`,
        tone:
          plcEval.youthLedStrongTroopsCount + denEval.packsOnboarding30dReadyCount > 0
            ? 'emerald'
            : 'slate',
      },
      {
        label: yoy.hasArchive
          ? yoy.compactYoYContactsBadge
          : `${yoy.totalContactsLive} Visits`,
        tone: 'amber',
      },
      {
        label: firewall.passed ? 'Firewall 0 Leaks ✓' : 'Firewall Alert',
        tone: firewall.passed ? 'emerald' : 'rose',
      },
    ],
    rtDrawerPills: [
      {
        label: `UC Cov ${cov.coveredTotalCount}/44`,
        tone: cov.coveredTotalCount >= 22 ? 'emerald' : 'amber',
      },
      {
        label: rtInteractive.openingUnderTenMinCompliant
          ? 'Opening ≤10m ✓'
          : `Opening ${rtInteractive.estimatedOpeningMinutes}m`,
        tone: rtInteractive.openingUnderTenMinCompliant ? 'emerald' : 'amber',
      },
      {
        label: `Flyers ${flyers.distributedCount}/${flyers.channels.length}`,
        tone: flyers.distributedCount > 0 ? 'emerald' : 'slate',
      },
      {
        label: `RT Present ${rtPresent}/44`,
        tone: rtPresent > 0 ? 'emerald' : 'slate',
      },
    ],
    districtEventsDrawerPills: [
      { label: season.meta.wristBadge, tone: 'amber' },
      {
        label: `${state.districtActivities.length} Event Board(s)`,
        tone: state.districtActivities.length > 0 ? 'emerald' : 'slate',
      },
      {
        label: `Sleds Passed ${sledsPassed}`,
        tone: sledsPassed > 0 ? 'emerald' : 'slate',
      },
    ],
    troopEventsDrawerPills: [
      {
        label: w14Eval.form34427Compliant
          ? 'Form 34427 ✓'
          : `Form 34427 ${w14Eval.form34427ChecksPassedCount}/5`,
        tone: w14Eval.form34427Compliant ? 'emerald' : 'slate',
      },
      {
        label: scoutSundayDate ? `Scout Sun ${scoutSundayDate}` : 'Scout Sunday TBD',
        tone: scoutSundayDate ? 'emerald' : 'slate',
      },
      {
        label: `${state.troopCampaigns.filter((c) => c.status === 'Active').length} Active Fundraiser(s)`,
        tone: 'amber',
      },
      {
        label: `Camp ${camp.bookedUnitsCount}/6`,
        tone: camp.bookedUnitsCount > 0 ? 'emerald' : 'slate',
      },
    ],
    troopHmsrDrawerPills: [
      {
        label: hmsrOps.rotationFullyCompliant
          ? 'HMSR 7-Day 2-Deep ✓'
          : 'HMSR Shifts Unset',
        tone: hmsrOps.rotationFullyCompliant ? 'emerald' : 'amber',
      },
      {
        label: `Check-Ins ${hmsrOps.checkedInDaysCount}/7`,
        tone: hmsrOps.checkedInDaysCount > 0 ? 'emerald' : 'slate',
      },
      {
        label: `HMSR Scouts ${state.hmsrCamp?.youthAttendingCount || 0}`,
        tone: 'slate',
      },
    ],
    policyDrawerPills: [
      { label: season.meta.wristBadge, tone: 'amber' },
      { label: '2027 GTSS, GTA & Form 34427 Verified', tone: 'emerald' },
    ],
  };
}
