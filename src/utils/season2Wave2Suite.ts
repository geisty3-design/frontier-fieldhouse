import {
  DistrictEventCapacityForecastPlan,
  FieldhouseState,
  FrontierDistrictMomentumTargets,
  FrontierUnit,
  OfficialUnitMetrics,
  OfficialUnitMetricsSnapshot,
  Season2Wave2OperationsState,
  Troop377SeasonalRunwayPlan,
  UnitSeasonalCadenceForecastPlan,
} from '../types';
import {
  countEnteredUnitMetrics,
  OFFICIAL_UNIT_METRIC_SPECS,
  OfficialUnitMetricKey,
  resolveUnitMetrics,
} from './officialUnitMetrics';
import { resolveSeason2Wave1Operations } from './season2Wave1Suite';
import { resolveActiveProfile } from './v220DefaultsAndHelpers';
import { getActiveYearWindow, isContactInActiveWindow } from './v340Features';
import {
  evaluateTroop377FundraiserSettlement,
  MY_SIX_PORTFOLIO_SPECS,
} from './wave5FieldSuite';
import { FRONTIER_44_UNIT_CODES } from './wave9FieldSuite';

// ============================================================================
// 0. CLEAN-SLATE DEFAULTS & RESOLVER (ZERO FAKE NUMBERS, ZERO YOUTH PII)
// ============================================================================

export const SEASONAL_UNIT_FOCUS_PRESETS: readonly string[] = [
  'Spring Crossover',
  'Summer Camp Prep',
  'Fall Join Night',
  'Renewal & YPT Alignment',
  'Steady Monthly Check-In',
] as const;

export function createEmptyUnitSeasonalForecast(
  unitId: string
): UnitSeasonalCadenceForecastPlan {
  return {
    unitId,
    seasonalPriorityFocus: '',
    targetNextVisitMonth: '',
    plannedAdditionalContacts90d: 0,
    feb2028CommonCycleAligned: false,
  };
}

export const DEFAULT_DISTRICT_MOMENTUM_TARGETS: FrontierDistrictMomentumTargets =
  {
    springRecruitingPacksTargetCount: 0,
    summerCampTroopsTargetCount: 0,
    targetRtTurnoutUnitsCount: 0,
    seasonalDistrictFocusNote: '',
  };

export const DEFAULT_DISTRICT_EVENT_CAPACITY_FORECAST: DistrictEventCapacityForecastPlan =
  {
    eventTitle: '',
    priorYearYouthCount: 0,
    priorYearPatrolsOrDensCount: 0,
    expectedGrowthPct: 0,
    targetPatrolsPerStation: 2,
  };

export const DEFAULT_TROOP_377_SEASONAL_RUNWAY: Troop377SeasonalRunwayPlan = {
  activeYouthRosterCount: 0,
  projectedOutingTurnoutPct: 0,
  plannedCampoutsNext6Months: 0,
  estimatedSubsidyPerScoutPerCampoutDollars: 0,
  targetSummerCampReserveDollars: 0,
  currentEventReserveDollars: 0,
  treasurerRunwayNote: '',
};

export function createDefaultSeason2Wave2Operations(): Season2Wave2OperationsState {
  const unitSeasonalForecastByUnit: Record<
    string,
    UnitSeasonalCadenceForecastPlan
  > = {};
  for (const spec of MY_SIX_PORTFOLIO_SPECS) {
    unitSeasonalForecastByUnit[spec.unitId] = createEmptyUnitSeasonalForecast(
      spec.unitId
    );
  }
  return {
    unitSeasonalForecastByUnit,
    districtMomentumTargets: { ...DEFAULT_DISTRICT_MOMENTUM_TARGETS },
    districtEventCapacityForecast: {
      ...DEFAULT_DISTRICT_EVENT_CAPACITY_FORECAST,
    },
    troop377SeasonalRunway: { ...DEFAULT_TROOP_377_SEASONAL_RUNWAY },
  };
}

export function resolveSeason2Wave2Operations(
  state: FieldhouseState
): Season2Wave2OperationsState {
  const base = createDefaultSeason2Wave2Operations();
  const raw = state.season2Wave2Operations;
  if (!raw) return base;

  const mergedByUnit: Record<string, UnitSeasonalCadenceForecastPlan> = {};
  for (const spec of MY_SIX_PORTFOLIO_SPECS) {
    const u = raw.unitSeasonalForecastByUnit?.[spec.unitId];
    mergedByUnit[spec.unitId] = {
      unitId: spec.unitId,
      seasonalPriorityFocus: (u?.seasonalPriorityFocus || '').trim(),
      targetNextVisitMonth: (u?.targetNextVisitMonth || '').trim(),
      plannedAdditionalContacts90d: Math.max(
        0,
        Math.min(12, Math.floor(Number(u?.plannedAdditionalContacts90d) || 0))
      ),
      feb2028CommonCycleAligned: Boolean(u?.feb2028CommonCycleAligned),
    };
  }

  return {
    unitSeasonalForecastByUnit: mergedByUnit,
    districtMomentumTargets: {
      springRecruitingPacksTargetCount: Math.max(
        0,
        Math.min(
          18,
          Math.floor(
            Number(
              raw.districtMomentumTargets?.springRecruitingPacksTargetCount
            ) || 0
          )
        )
      ),
      summerCampTroopsTargetCount: Math.max(
        0,
        Math.min(
          26,
          Math.floor(
            Number(raw.districtMomentumTargets?.summerCampTroopsTargetCount) ||
              0
          )
        )
      ),
      targetRtTurnoutUnitsCount: Math.max(
        0,
        Math.min(
          44,
          Math.floor(
            Number(raw.districtMomentumTargets?.targetRtTurnoutUnitsCount) || 0
          )
        )
      ),
      seasonalDistrictFocusNote: (
        raw.districtMomentumTargets?.seasonalDistrictFocusNote || ''
      ).trim(),
    },
    districtEventCapacityForecast: {
      eventTitle: (raw.districtEventCapacityForecast?.eventTitle || '').trim(),
      priorYearYouthCount: Math.max(
        0,
        Math.floor(
          Number(raw.districtEventCapacityForecast?.priorYearYouthCount) || 0
        )
      ),
      priorYearPatrolsOrDensCount: Math.max(
        0,
        Math.floor(
          Number(
            raw.districtEventCapacityForecast?.priorYearPatrolsOrDensCount
          ) || 0
        )
      ),
      expectedGrowthPct: Math.max(
        -50,
        Math.min(
          100,
          Math.round(
            Number(raw.districtEventCapacityForecast?.expectedGrowthPct) || 0
          )
        )
      ),
      targetPatrolsPerStation: Math.max(
        1,
        Math.min(
          10,
          Math.floor(
            Number(
              raw.districtEventCapacityForecast?.targetPatrolsPerStation
            ) || 2
          )
        )
      ),
    },
    troop377SeasonalRunway: {
      activeYouthRosterCount: Math.max(
        0,
        Math.floor(
          Number(raw.troop377SeasonalRunway?.activeYouthRosterCount) || 0
        )
      ),
      projectedOutingTurnoutPct: Math.max(
        0,
        Math.min(
          100,
          Math.round(
            Number(raw.troop377SeasonalRunway?.projectedOutingTurnoutPct) || 0
          )
        )
      ),
      plannedCampoutsNext6Months: Math.max(
        0,
        Math.min(
          24,
          Math.floor(
            Number(raw.troop377SeasonalRunway?.plannedCampoutsNext6Months) || 0
          )
        )
      ),
      estimatedSubsidyPerScoutPerCampoutDollars: Math.max(
        0,
        Number(
          raw.troop377SeasonalRunway?.estimatedSubsidyPerScoutPerCampoutDollars
        ) || 0
      ),
      targetSummerCampReserveDollars: Math.max(
        0,
        Number(raw.troop377SeasonalRunway?.targetSummerCampReserveDollars) || 0
      ),
      currentEventReserveDollars: Math.max(
        0,
        Number(raw.troop377SeasonalRunway?.currentEventReserveDollars) || 0
      ),
      treasurerRunwayNote: (
        raw.troop377SeasonalRunway?.treasurerRunwayNote || ''
      ).trim(),
    },
  };
}

// ============================================================================
// 1. 6-METRIC TREND SPARKLINE & SNAPSHOT DELTA ANALYZER
//    (Strictly excludes confidentialCoachingNote!)
// ============================================================================

export type MetricDeltaDirection = 'up' | 'down' | 'flat' | 'new' | 'empty';

export interface MetricColumnDelta {
  key: OfficialUnitMetricKey;
  shortLabel: string;
  currentValue: string;
  previousValue: string;
  numericCurrent: number | null;
  numericDelta: number | null;
  direction: MetricDeltaDirection;
  deltaBadge: string;
  barHeightPct: number; // 12..100 for sparkbar visual
}

export interface UnitMetricsTrendRow {
  unitId: string;
  badgeLabel: string;
  programType: 'Pack' | 'Troop';
  enteredCount: number;
  snapshotCount: number;
  latestSnapshotDate: string;
  columns: MetricColumnDelta[];
  positiveDeltaColumnsCount: number;
  decliningColumnsCount: number;
  canStampSnapshot: boolean;
}

export interface PortfolioMetricsTrendSummary {
  rows: UnitMetricsTrendRow[];
  unitsWithMetricsCount: number;
  unitsWithSnapshotsCount: number;
  totalPositiveDeltasCount: number;
  compactBadge: string;
}

export function parseNumericMetricToken(raw: string): number | null {
  const clean = (raw || '').trim();
  if (!clean) return null;
  const match = clean.match(/[-+]?\d+(?:\.\d+)?/);
  if (!match) return null;
  const num = Number(match[0]);
  return Number.isFinite(num) ? num : null;
}

function findComparisonBaselineMetrics(
  current: OfficialUnitMetrics,
  history: OfficialUnitMetricsSnapshot[]
): { baseline: OfficialUnitMetrics | null; latestDate: string } {
  if (!history || history.length === 0) {
    return { baseline: null, latestDate: '' };
  }
  const sorted = [...history].sort((a, b) =>
    (b.recordedDate || '').localeCompare(a.recordedDate || '')
  );
  const latest = sorted[0];
  const latestResolved = resolveUnitMetrics(latest.metrics);
  const sameAsCurrent = OFFICIAL_UNIT_METRIC_SPECS.every(
    (s) => latestResolved[s.key] === current[s.key]
  );
  if (sameAsCurrent && sorted.length >= 2) {
    return {
      baseline: resolveUnitMetrics(sorted[1].metrics),
      latestDate: latest.recordedDate,
    };
  }
  return {
    baseline: latestResolved,
    latestDate: latest.recordedDate,
  };
}

export function evaluatePortfolioMetricsTrends(
  state: FieldhouseState
): PortfolioMetricsTrendSummary {
  const rows: UnitMetricsTrendRow[] = MY_SIX_PORTFOLIO_SPECS.map((spec) => {
    const unit = state.units.find((u) => u.id === spec.unitId);
    const current = resolveUnitMetrics(unit);
    const enteredCount = countEnteredUnitMetrics(current);
    const history = unit?.unitMetricsHistory || [];
    const { baseline, latestDate } = findComparisonBaselineMetrics(
      current,
      history
    );

    const columns: MetricColumnDelta[] = OFFICIAL_UNIT_METRIC_SPECS.map(
      (mSpec) => {
        const curVal = current[mSpec.key];
        const prevVal = baseline ? baseline[mSpec.key] : '';
        const curNum = parseNumericMetricToken(curVal);
        const prevNum = parseNumericMetricToken(prevVal);

        let direction: MetricDeltaDirection = 'empty';
        let numericDelta: number | null = null;
        let deltaBadge = '—';

        if (curVal) {
          if (!prevVal) {
            direction = 'new';
            deltaBadge = 'New';
          } else if (curNum !== null && prevNum !== null) {
            numericDelta = Math.round((curNum - prevNum) * 10) / 10;
            if (numericDelta > 0) {
              direction = 'up';
              deltaBadge = `▲ +${numericDelta}`;
            } else if (numericDelta < 0) {
              direction = 'down';
              deltaBadge = `▼ ${numericDelta}`;
            } else {
              direction = 'flat';
              deltaBadge = '= 0';
            }
          } else {
            direction = curVal === prevVal ? 'flat' : 'new';
            deltaBadge = curVal === prevVal ? '=' : 'Updated';
          }
        }

        const barHeightPct =
          curNum !== null
            ? Math.max(18, Math.min(100, Math.round(Math.abs(curNum))))
            : curVal
              ? 65
              : 12;

        return {
          key: mSpec.key,
          shortLabel: mSpec.shortLabel,
          currentValue: curVal || '—',
          previousValue: prevVal || '—',
          numericCurrent: curNum,
          numericDelta,
          direction,
          deltaBadge,
          barHeightPct,
        };
      }
    );

    return {
      unitId: spec.unitId,
      badgeLabel: spec.badgeLabel,
      programType: spec.program,
      enteredCount,
      snapshotCount: history.length,
      latestSnapshotDate: latestDate,
      columns,
      positiveDeltaColumnsCount: columns.filter((c) => c.direction === 'up')
        .length,
      decliningColumnsCount: columns.filter((c) => c.direction === 'down')
        .length,
      canStampSnapshot: enteredCount > 0,
    };
  });

  const unitsWithMetricsCount = rows.filter((r) => r.enteredCount > 0).length;
  const unitsWithSnapshotsCount = rows.filter(
    (r) => r.snapshotCount > 0
  ).length;
  const totalPositiveDeltasCount = rows.reduce(
    (acc, r) => acc + r.positiveDeltaColumnsCount,
    0
  );

  return {
    rows,
    unitsWithMetricsCount,
    unitsWithSnapshotsCount,
    totalPositiveDeltasCount,
    compactBadge: `Snapshots ${unitsWithSnapshotsCount}/6 • ${totalPositiveDeltasCount} Gains`,
  };
}

export function stampUnitMetricsHistorySnapshot(
  unit: FrontierUnit,
  todayIso: string,
  note = ''
): FrontierUnit {
  const current = resolveUnitMetrics(unit);
  if (countEnteredUnitMetrics(current) === 0) return unit;

  const existing = unit.unitMetricsHistory || [];
  const snap: OfficialUnitMetricsSnapshot = {
    id: `msnap-${unit.id}-${todayIso}-${Date.now()}`,
    recordedDate: todayIso,
    metrics: { ...current },
    note: note.trim() || undefined,
  };
  const filtered = existing.filter((s) => s.recordedDate !== todayIso);
  return {
    ...unit,
    unitMetricsHistory: [snap, ...filtered].sort((a, b) =>
      b.recordedDate.localeCompare(a.recordedDate)
    ),
    updatedAt: new Date().toISOString(),
  };
}

export function buildMetricsTrendBriefText(
  state: FieldhouseState,
  scopedUnitId?: string | null
): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const summary = evaluatePortfolioMetricsTrends(state);
  const targets = scopedUnitId
    ? summary.rows.filter((r) => r.unitId === scopedUnitId)
    : summary.rows;
  const lines: string[] = [
    scopedUnitId && targets.length > 0
      ? `UNIT METRICS TREND & SNAPSHOT BRIEF — ${targets[0].badgeLabel.toUpperCase()}`
      : 'FRONTIER 6-UNIT METRICS TREND & SNAPSHOT SUMMARY',
    `Prepared by: ${profile.name}, Unit Commissioner (${profile.district})`,
    '',
  ];

  for (const r of targets) {
    const snapTag =
      r.snapshotCount > 0
        ? `${r.snapshotCount} snapshot(s), latest ${r.latestSnapshotDate}`
        : 'No historical snapshot stamped yet';
    lines.push(
      `• ${r.badgeLabel} (${r.enteredCount}/6 Metrics • ${snapTag}):`
    );
    const colParts = r.columns.map(
      (c) =>
        `${c.shortLabel}: ${c.currentValue}${c.direction !== 'empty' ? ` [${c.deltaBadge}]` : ''}`
    );
    lines.push(`  ${colParts.join(' | ')}`);
  }
  return lines.join('\n');
}

// ============================================================================
// 2. 90-DAY SEASONAL VISIT CADENCE & FEB 2028 COMMON RENEWAL FORECAST
//    (Strictly excludes confidentialCoachingNote!)
// ============================================================================

export interface UnitCadenceForecastRow {
  unitId: string;
  badgeLabel: string;
  loggedContactsInWindow: number;
  annualTargetContacts: number;
  plannedAdditional90d: number;
  projectedWindowContacts: number;
  onTrackForFivePlus: boolean;
  daysSinceLastContact: number | null;
  seasonalPriorityFocus: string;
  targetNextVisitMonth: string;
  charterExpiresOn: string;
  feb2028CommonCycleAligned: boolean;
}

export interface PortfolioSeasonalCadenceSummary {
  windowLabel: string;
  rows: UnitCadenceForecastRow[];
  unitsOnFivePlusPaceCount: number;
  feb2028AlignedUnitsCount: number;
  totalProjectedContacts: number;
  compactBadge: string;
}

function computeDaysBetweenIso(fromIso: string, toIso: string): number | null {
  if (!fromIso || !toIso) return null;
  const f = Date.parse(`${fromIso.slice(0, 10)}T00:00:00Z`);
  const t = Date.parse(`${toIso.slice(0, 10)}T00:00:00Z`);
  if (!Number.isFinite(f) || !Number.isFinite(t)) return null;
  return Math.max(0, Math.round((t - f) / 86_400_000));
}

export function evaluatePortfolioSeasonalCadenceForecast(
  state: FieldhouseState,
  todayIso: string
): PortfolioSeasonalCadenceSummary {
  const s2w2 = resolveSeason2Wave2Operations(state);
  const window = getActiveYearWindow(
    state.contacts,
    Boolean(state.commissionerRecognition?.useScoutingYear)
  );

  const rows: UnitCadenceForecastRow[] = MY_SIX_PORTFOLIO_SPECS.map((spec) => {
    const unit = state.units.find((u) => u.id === spec.unitId);
    const plan = s2w2.unitSeasonalForecastByUnit[spec.unitId];
    const unitContacts = state.contacts
      .filter((c) => c.unitId === spec.unitId)
      .sort((a, b) => b.contactDate.localeCompare(a.contactDate));
    const loggedInWindow = unitContacts.filter((c) =>
      isContactInActiveWindow(c.contactDate, window)
    ).length;
    const targetContacts = unit?.annualTargetContacts || 5;
    const projected = loggedInWindow + plan.plannedAdditionalContacts90d;
    const daysSince = unitContacts[0]
      ? computeDaysBetweenIso(unitContacts[0].contactDate, todayIso)
      : null;

    return {
      unitId: spec.unitId,
      badgeLabel: spec.badgeLabel,
      loggedContactsInWindow: loggedInWindow,
      annualTargetContacts: targetContacts,
      plannedAdditional90d: plan.plannedAdditionalContacts90d,
      projectedWindowContacts: projected,
      onTrackForFivePlus: projected >= targetContacts,
      daysSinceLastContact: daysSince,
      seasonalPriorityFocus: plan.seasonalPriorityFocus,
      targetNextVisitMonth: plan.targetNextVisitMonth,
      charterExpiresOn: (unit?.charterExpiresOn || '').trim(),
      feb2028CommonCycleAligned: plan.feb2028CommonCycleAligned,
    };
  });

  const unitsOnFivePlusPaceCount = rows.filter(
    (r) => r.onTrackForFivePlus
  ).length;
  const feb2028AlignedUnitsCount = rows.filter(
    (r) => r.feb2028CommonCycleAligned
  ).length;
  const totalProjectedContacts = rows.reduce(
    (acc, r) => acc + r.projectedWindowContacts,
    0
  );

  return {
    windowLabel: window.shortLabel,
    rows,
    unitsOnFivePlusPaceCount,
    feb2028AlignedUnitsCount,
    totalProjectedContacts,
    compactBadge: `5+ Pace ${unitsOnFivePlusPaceCount}/6 • Feb '28 ${feb2028AlignedUnitsCount}/6`,
  };
}

export function buildSeasonalCadenceForecastText(
  state: FieldhouseState,
  todayIso: string
): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const summary = evaluatePortfolioSeasonalCadenceForecast(state, todayIso);
  const lines: string[] = [
    `FRONTIER 6-UNIT 90-DAY VISIT CADENCE & FEB 2028 RENEWAL FORECAST (${summary.windowLabel})`,
    `Unit Commissioner: ${profile.name} (#${profile.bsaId}) — ${profile.district}`,
    `Portfolio Pace: ${summary.unitsOnFivePlusPaceCount}/6 units on 5+ contact pace (${summary.totalProjectedContacts} projected contacts) • ${summary.feb2028AlignedUnitsCount}/6 Feb 2028 cycle aligned`,
    '',
  ];
  for (const r of summary.rows) {
    const focus = r.seasonalPriorityFocus || 'Seasonal check-in';
    const nextMo = r.targetNextVisitMonth
      ? ` • Next target: ${r.targetNextVisitMonth}`
      : '';
    const feb28 = r.feb2028CommonCycleAligned
      ? 'Feb 2028 Aligned ✓'
      : r.charterExpiresOn
        ? `Charter ${r.charterExpiresOn}`
        : 'Feb 2028 cycle pending';
    lines.push(
      `• ${r.badgeLabel}: ${r.loggedContactsInWindow} logged + ${r.plannedAdditional90d} planned (90d) = ${r.projectedWindowContacts}/${r.annualTargetContacts} • ${focus}${nextMo} • ${feb28}`
    );
  }
  return lines.join('\n');
}

// ============================================================================
// 3. FRONTIER DISTRICT (05) SEASONAL ENROLLMENT & RT MOMENTUM FORECAST
//    (Strictly excludes commissionerPrivateNotes!)
// ============================================================================

export interface FrontierDistrictMomentumEvaluation {
  tonightPresentTotal: number;
  tonightPacksPresent: number; // out of 18
  tonightTroopsPresent: number; // out of 26
  latestArchivedMonthIso: string;
  monthOverMonthDelta: number | null;
  targetTurnoutGap: number;
  targets: FrontierDistrictMomentumTargets;
  compactBadge: string;
}

export function evaluateFrontierDistrictMomentum(
  state: FieldhouseState
): FrontierDistrictMomentumEvaluation {
  const s2w2 = resolveSeason2Wave2Operations(state);
  const s2w1 = resolveSeason2Wave1Operations(state);
  const validCodes = new Set<string>(FRONTIER_44_UNIT_CODES);
  const tonightCodes = Array.from(
    new Set(
      (state.districtOpsV410?.rtPresentUnitCodes || []).filter((c) =>
        validCodes.has(c)
      )
    )
  );
  const tonightPacksPresent = tonightCodes.filter((c) =>
    c.startsWith('P-')
  ).length;
  const tonightTroopsPresent = tonightCodes.filter((c) =>
    c.startsWith('T-')
  ).length;

  const sortedHistory = [...s2w1.rtMonthlyAttendanceHistory].sort((a, b) =>
    b.monthIso.localeCompare(a.monthIso)
  );
  const latestArchived = sortedHistory[0];
  const prevArchived = sortedHistory[1];
  const monthOverMonthDelta =
    latestArchived && prevArchived
      ? latestArchived.presentUnitCodes.length -
        prevArchived.presentUnitCodes.length
      : null;

  const activeTurnout =
    tonightCodes.length > 0
      ? tonightCodes.length
      : latestArchived
        ? latestArchived.presentUnitCodes.length
        : 0;
  const targetTurnoutGap = Math.max(
    0,
    s2w2.districtMomentumTargets.targetRtTurnoutUnitsCount - activeTurnout
  );

  const deltaLabel =
    monthOverMonthDelta !== null
      ? ` (${monthOverMonthDelta >= 0 ? `+${monthOverMonthDelta}` : monthOverMonthDelta} MoM)`
      : '';

  return {
    tonightPresentTotal: tonightCodes.length,
    tonightPacksPresent,
    tonightTroopsPresent,
    latestArchivedMonthIso: latestArchived?.monthIso || '',
    monthOverMonthDelta,
    targetTurnoutGap,
    targets: s2w2.districtMomentumTargets,
    compactBadge: `RT ${activeTurnout}/44 (${tonightPacksPresent}/18 P • ${tonightTroopsPresent}/26 T)${deltaLabel}`,
  };
}

export function buildFrontierDistrictMomentumBriefText(
  state: FieldhouseState
): string {
  const ev = evaluateFrontierDistrictMomentum(state);
  const t = ev.targets;
  const momStr =
    ev.monthOverMonthDelta !== null
      ? `${ev.monthOverMonthDelta >= 0 ? `+${ev.monthOverMonthDelta}` : ev.monthOverMonthDelta} units vs. prior archived month`
      : 'Stamp 2+ months to unlock month-over-month delta';
  return [
    'FRONTIER DISTRICT (05) SEASONAL MOMENTUM & ROUNDTABLE TURNOUT FORECAST',
    `• Active Oley Roundtable Turnout: ${ev.tonightPresentTotal}/44 units (${ev.tonightPacksPresent}/18 Packs • ${ev.tonightTroopsPresent}/26 Troops/0022)`,
    `• Multi-Month RT Trend: ${momStr}`,
    `• Roundtable Turnout Goal: ${t.targetRtTurnoutUnitsCount > 0 ? `${t.targetRtTurnoutUnitsCount}/44 units (${ev.targetTurnoutGap === 0 ? 'Goal Met ✓' : `${ev.targetTurnoutGap} more units to target`})` : 'Not set yet'}`,
    `• Spring Recruiting Packs Target: ${t.springRecruitingPacksTargetCount}/18 Packs`,
    `• Summer Camp Commitment Target: ${t.summerCampTroopsTargetCount}/26 Troops`,
    t.seasonalDistrictFocusNote
      ? `• District Seasonal Focus: ${t.seasonalDistrictFocusNote}`
      : '• District Seasonal Focus: Collaborative unit growth, Roundtable fellowship & outdoor readiness.',
  ].join('\n');
}

// ============================================================================
// 4. DISTRICT EVENT MULTI-YEAR ATTENDANCE & PATROL CAPACITY FORECASTER
// ============================================================================

export interface DistrictEventCapacityEvaluation {
  plan: DistrictEventCapacityForecastPlan;
  projectedYouthCount: number;
  projectedPatrolsOrDensCount: number;
  recommendedStationsCount: number;
  recommendedAdultStaffMin: number;
  isConfigured: boolean;
  compactBadge: string;
}

export function evaluateDistrictEventCapacityForecast(
  state: FieldhouseState
): DistrictEventCapacityEvaluation {
  const plan = resolveSeason2Wave2Operations(state).districtEventCapacityForecast;
  const factor = 1 + plan.expectedGrowthPct / 100;
  const projectedYouthCount = Math.max(
    0,
    Math.ceil(plan.priorYearYouthCount * factor)
  );
  const projectedPatrolsOrDensCount = Math.max(
    0,
    Math.ceil(plan.priorYearPatrolsOrDensCount * factor)
  );
  const recommendedStationsCount =
    projectedPatrolsOrDensCount > 0
      ? Math.max(
          1,
          Math.ceil(
            projectedPatrolsOrDensCount /
              Math.max(1, plan.targetPatrolsPerStation)
          )
        )
      : 0;
  const recommendedAdultStaffMin =
    recommendedStationsCount > 0
      ? Math.max(4, recommendedStationsCount * 2 + 2) // Two-deep per station + HQ/Medic two-deep
      : 0;
  const isConfigured =
    Boolean(plan.eventTitle) ||
    plan.priorYearYouthCount > 0 ||
    plan.priorYearPatrolsOrDensCount > 0;

  return {
    plan,
    projectedYouthCount,
    projectedPatrolsOrDensCount,
    recommendedStationsCount,
    recommendedAdultStaffMin,
    isConfigured,
    compactBadge: isConfigured
      ? `${projectedYouthCount} Youth • ${projectedPatrolsOrDensCount} Patrols • ${recommendedStationsCount} Stations`
      : 'Enter Prior-Year Baseline to Forecast',
  };
}

export function buildDistrictEventCapacityForecastText(
  state: FieldhouseState
): string {
  const ev = evaluateDistrictEventCapacityForecast(state);
  const p = ev.plan;
  const title = p.eventTitle || 'Upcoming Frontier District Activity';
  const growthSign =
    p.expectedGrowthPct >= 0
      ? `+${p.expectedGrowthPct}%`
      : `${p.expectedGrowthPct}%`;
  return [
    `FRONTIER DISTRICT EVENT CAPACITY & STATION FORECAST — ${title.toUpperCase()}`,
    `• Prior-Year Baseline: ${p.priorYearYouthCount} youth across ${p.priorYearPatrolsOrDensCount} patrols/dens`,
    `• Seasonal Growth Assumption: ${growthSign}`,
    `• Projected Turnout: ${ev.projectedYouthCount} youth • ${ev.projectedPatrolsOrDensCount} patrols/dens`,
    `• Station & Lane Sizing (${p.targetPatrolsPerStation} patrols/station): ${ev.recommendedStationsCount} active stations recommended`,
    `• GTSS Two-Deep Staff Minimum: ${ev.recommendedAdultStaffMin} registered adults (2 per station + 2 HQ/First Aid)`,
  ].join('\n');
}

// ============================================================================
// 5. TROOP 377F SEASONAL OUTING TURNOUT & FUNDRAISING RUNWAY FORECASTER
// ============================================================================

export interface Troop377SeasonalRunwayEvaluation {
  plan: Troop377SeasonalRunwayPlan;
  projectedScoutsPerCampout: number;
  sixMonthCampoutSubsidyNeedDollars: number;
  totalSixMonthBudgetNeedDollars: number;
  netFundraiserProceedsDollars: number;
  totalAvailableRunwayDollars: number;
  surplusOrGapDollars: number;
  isRunwayFunded: boolean;
  isConfigured: boolean;
  compactBadge: string;
}

export function evaluateTroop377SeasonalRunway(
  state: FieldhouseState
): Troop377SeasonalRunwayEvaluation {
  const plan = resolveSeason2Wave2Operations(state).troop377SeasonalRunway;
  const settlement = evaluateTroop377FundraiserSettlement(state);
  const netFundraiserProceedsDollars = Math.max(0, settlement.netTroopProceeds);

  const projectedScoutsPerCampout = Math.round(
    (plan.activeYouthRosterCount * plan.projectedOutingTurnoutPct) / 100
  );
  const sixMonthCampoutSubsidyNeedDollars =
    Math.round(
      projectedScoutsPerCampout *
        plan.plannedCampoutsNext6Months *
        plan.estimatedSubsidyPerScoutPerCampoutDollars *
        100
    ) / 100;
  const totalSixMonthBudgetNeedDollars =
    Math.round(
      (sixMonthCampoutSubsidyNeedDollars +
        plan.targetSummerCampReserveDollars) *
        100
    ) / 100;
  const totalAvailableRunwayDollars =
    Math.round(
      (plan.currentEventReserveDollars + netFundraiserProceedsDollars) * 100
    ) / 100;
  const surplusOrGapDollars =
    Math.round(
      (totalAvailableRunwayDollars - totalSixMonthBudgetNeedDollars) * 100
    ) / 100;

  const isConfigured =
    plan.activeYouthRosterCount > 0 ||
    plan.plannedCampoutsNext6Months > 0 ||
    plan.targetSummerCampReserveDollars > 0 ||
    totalAvailableRunwayDollars > 0;
  const isRunwayFunded = isConfigured && surplusOrGapDollars >= 0;

  const compactBadge = !isConfigured
    ? 'Enter Roster & 6-Mo Outing Plan'
    : isRunwayFunded
      ? `Runway Funded ✓ (+$${surplusOrGapDollars.toFixed(0)})`
      : `Fundraising Gap -$${Math.abs(surplusOrGapDollars).toFixed(0)}`;

  return {
    plan,
    projectedScoutsPerCampout,
    sixMonthCampoutSubsidyNeedDollars,
    totalSixMonthBudgetNeedDollars,
    netFundraiserProceedsDollars,
    totalAvailableRunwayDollars,
    surplusOrGapDollars,
    isRunwayFunded,
    isConfigured,
    compactBadge,
  };
}

export function buildTroop377SeasonalRunwayText(
  state: FieldhouseState
): string {
  const ev = evaluateTroop377SeasonalRunway(state);
  const p = ev.plan;
  return [
    'TROOP 377F 6-MONTH OUTING TURNOUT & FUNDRAISING RUNWAY FORECAST',
    `• Active Youth Roster & Turnout Forecast: ${p.activeYouthRosterCount} youth @ ${p.projectedOutingTurnoutPct}% = ~${ev.projectedScoutsPerCampout} Scouts/outing`,
    `• 6-Month Campout Program Need (${p.plannedCampoutsNext6Months} campouts @ $${p.estimatedSubsidyPerScoutPerCampoutDollars.toFixed(2)}/Scout): $${ev.sixMonthCampoutSubsidyNeedDollars.toFixed(2)}`,
    `• 2027 HMSR Summer Camp Reserve Target: $${p.targetSummerCampReserveDollars.toFixed(2)}`,
    `• Total 6-Month Program Need: $${ev.totalSixMonthBudgetNeedDollars.toFixed(2)}`,
    `• Available Funds (Reserve $${p.currentEventReserveDollars.toFixed(2)} + Net Fundraiser $${ev.netFundraiserProceedsDollars.toFixed(2)}): $${ev.totalAvailableRunwayDollars.toFixed(2)}`,
    `• Net Runway Position: ${ev.surplusOrGapDollars >= 0 ? `+$${ev.surplusOrGapDollars.toFixed(2)} Surplus ✓` : `-$${Math.abs(ev.surplusOrGapDollars).toFixed(2)} Fundraising Target Gap`}`,
    ...(p.treasurerRunwayNote
      ? [`• Committee / Treasurer Note: ${p.treasurerRunwayNote}`]
      : []),
  ].join('\n');
}

// ============================================================================
// 6. 2027 RENEWAL, PRORATION & ADVANCEMENT TRANSITION TIMELINE CALCULATOR
// ============================================================================

export interface Transition2027TimelineMilestone {
  id: string;
  shortTitle: string;
  effectiveWindow: string;
  verdictBadge: string;
  ruleSummary: string;
  myScoutingAndScoutbookAction: string;
  citation: string;
}

export const TRANSITION_2027_TIMELINE_MILESTONES: readonly Transition2027TimelineMilestone[] =
  [
    {
      id: 'jan-1-2027-zero-grace-membership',
      shortTitle: 'Jan 1 Zero-Grace Cutover',
      effectiveWindow: 'Effective January 1, 2027 (Grace Ended Dec 31, 2026)',
      verdictBadge: 'ACTIVE REGISTRATION REQUIRED',
      ruleSummary:
        'Scouting America eliminated the legacy 60-day post-expiration membership grace period after December 31, 2026. Beginning January 1, 2027, youth and adult leaders must hold active current registration to participate in meetings, campouts, boards of review, or two-deep leadership.',
      myScoutingAndScoutbookAction:
        'Check my.scouting Organization Manager -> Member Roster for any lapsed or "Pending Council Sync" paid renewals before weekend outings; escalate stuck paid receipts immediately to Frontier DE Abby Wertman.',
      citation: 'Scouting America 2027 Membership Renewal & Registration Policy',
    },
    {
      id: 'gta-2027-advancement-grandfathering',
      shortTitle: 'GTA 7.0.4.3 Rank/Badge Cutover',
      effectiveWindow: 'January 1, 2027 Requirement Revision Window',
      verdictBadge: 'UNDERWAY SCOUTS GRANDFATHERED',
      ruleSummary:
        'Scouts who began actual work on a rank or merit badge before January 1, 2027 may continue to completion under the previous requirements unless Scouting America explicitly mandates an immediate safety override. Scouts starting a new rank or badge on or after January 1, 2027 must use the 2027 requirements.',
      myScoutingAndScoutbookAction:
        'Verify requirement version toggle in Scoutbook+ so Scouts already underway prior to Jan 1, 2027 keep their in-progress sign-offs without re-doing completed requirements.',
      citation: 'Guide to Advancement Sections 4.0.0.1 & 7.0.4.3',
    },
    {
      id: 'feb-2028-common-unit-renewal-cycle',
      shortTitle: 'Feb 2028 Common Charter Cycle',
      effectiveWindow: '2027 Bridge -> Common February 2028 Unit Renewal',
      verdictBadge: 'UNIT-MANAGED ALIGNMENT',
      ruleSummary:
        'Hawk Mountain Council and Scouting America are aligning unit charter renewals onto a common February 2028 unit-managed renewal cycle while individual youth/adult annual memberships renew on their anniversary or unit-pay election.',
      myScoutingAndScoutbookAction:
        'Confirm Institutional Head / COR email currency and Unit-Pay vs. Family-Pay setting in my.scouting 60 days ahead of charter anniversary so alignment to February 2028 processes smoothly.',
      citation: 'Hawk Mountain Council & Scouting America 2027–2028 Charter Renewal Guidance',
    },
    {
      id: 'safeguarding-and-5yr-stca-recert',
      shortTitle: 'YPT & 5-Yr Short-Term Camp Admin',
      effectiveWindow: 'Effective January 2027 Ongoing',
      verdictBadge: 'NO EXPIRED YPT / 5-YR STCA',
      ruleSummary:
        'All registered adults must maintain unbroken SAFEguarding Youth / YPT currency (zero grace period) and Merit Badge Counselor-only registration never counts toward unit two-deep leadership. National Camping School Short-Term Camp Administrator (STCA) certification moves to a 5-year certificate term starting January 2027.',
      myScoutingAndScoutbookAction:
        'Pull the my.scouting Training Manager YPT Aging Report 60 days ahead of expiration and verify an active 5-year STCA is assigned for any district camporee or 1–3 night council/district event.',
      citation: 'Early 2027 Guide to Safe Scouting & National Camping School Standards',
    },
    {
      id: 'aol-to-troop-crossover-transfer',
      shortTitle: 'AOL-to-Troop Online Transfer',
      effectiveWindow: 'Spring 2027 Crossover Window (Feb–Apr)',
      verdictBadge: 'IN-COUNCIL TRANSFER — NO RE-FEE',
      ruleSummary:
        'Arrow of Light youth holding active current registration in a Frontier Pack transfer online into a Scouts BSA Troop via my.scouting without paying a duplicate national registration fee; their existing annual membership expiration date carries forward to the Troop.',
      myScoutingAndScoutbookAction:
        'Have parents or the Pack Key-3 trigger the online Transfer in my.scouting / Scoutbook+ right after the crossover bridge ceremony, and confirm Troop Key-3 accepts the transfer within 7 days.',
      citation: 'Scouting America Youth Transfer & Guide to Advancement AOL Bridging Rules',
    },
  ] as const;

export function getTransition2027TimelineMilestone(
  milestoneId: string
): Transition2027TimelineMilestone {
  return (
    TRANSITION_2027_TIMELINE_MILESTONES.find((m) => m.id === milestoneId) ||
    TRANSITION_2027_TIMELINE_MILESTONES[0]
  );
}

export function formatTransition2027TimelineShareText(
  m: Transition2027TimelineMilestone
): string {
  return [
    `2027–2028 SCOUTING AMERICA TRANSITION RULING — ${m.shortTitle.toUpperCase()}`,
    `Window: ${m.effectiveWindow} | Status: ${m.verdictBadge}`,
    `• Policy Rule: ${m.ruleSummary}`,
    `• my.scouting / Scoutbook+ Action: ${m.myScoutingAndScoutbookAction}`,
    `Citation: ${m.citation}`,
  ].join('\n');
}
