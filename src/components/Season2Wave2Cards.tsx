import React, { useMemo, useState } from 'react';
import {
  BarChart3,
  CalendarClock,
  Camera,
  Check,
  ClipboardCopy,
  Compass,
  DollarSign,
  Milestone,
  TrendingUp,
  Users,
} from 'lucide-react';
import {
  FieldhouseState,
  FrontierUnit,
  Season2Wave2OperationsState,
  UnitSeasonalCadenceForecastPlan,
} from '../types';
import {
  buildDistrictEventCapacityForecastText,
  buildFrontierDistrictMomentumBriefText,
  buildMetricsTrendBriefText,
  buildSeasonalCadenceForecastText,
  buildTroop377SeasonalRunwayText,
  evaluateDistrictEventCapacityForecast,
  evaluateFrontierDistrictMomentum,
  evaluatePortfolioMetricsTrends,
  evaluatePortfolioSeasonalCadenceForecast,
  evaluateTroop377SeasonalRunway,
  formatTransition2027TimelineShareText,
  getTransition2027TimelineMilestone,
  resolveSeason2Wave2Operations,
  SEASONAL_UNIT_FOCUS_PRESETS,
  stampUnitMetricsHistorySnapshot,
  TRANSITION_2027_TIMELINE_MILESTONES,
} from '../utils/season2Wave2Suite';

function copyToClipboard(text: string) {
  if (navigator.clipboard && navigator.clipboard.writeText) {
    navigator.clipboard.writeText(text);
  }
}

// ============================================================================
// 1. 6-METRIC TREND SPARKLINE & SNAPSHOT DELTA ANALYZER
// ============================================================================

export const UnitMetricsTrendAndSparklineCard: React.FC<{
  state: FieldhouseState;
  scopedUnitId?: string | null;
  onUpdateUnit: (updatedUnit: FrontierUnit) => void;
  onToast: (msg: string) => void;
}> = ({ state, scopedUnitId = null, onUpdateUnit, onToast }) => {
  const summary = useMemo(
    () => evaluatePortfolioMetricsTrends(state),
    [state]
  );
  const visibleRows = useMemo(
    () =>
      scopedUnitId
        ? summary.rows.filter((r) => r.unitId === scopedUnitId)
        : summary.rows,
    [summary.rows, scopedUnitId]
  );
  const todayIso = useMemo(() => new Date().toISOString().slice(0, 10), []);

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            my.scouting Unit Metrics Trend Analytics
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <TrendingUp className="h-4 w-4 text-emerald-400" />
            6-Metric Trend Sparkbars &amp; Snapshot Deltas
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            {summary.compactBadge} • Compares entered metrics against dated history snapshots
          </p>
        </div>

        <button
          type="button"
          onClick={() => {
            const txt = buildMetricsTrendBriefText(state, scopedUnitId);
            copyToClipboard(txt);
            onToast('Copied Unit Metrics Trend & Snapshot Brief');
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Trend Brief
        </button>
      </div>

      <div className="grid gap-3 md:grid-cols-2">
        {visibleRows.map((row) => {
          const unitObj = state.units.find((u) => u.id === row.unitId);
          return (
            <div key={row.unitId} className="fieldhouse-subcard p-3.5 space-y-3">
              <div className="flex items-center justify-between gap-2">
                <div>
                  <span className="text-xs font-extrabold text-amber-300">
                    {row.badgeLabel} ({row.programType})
                  </span>
                  <p className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                    {row.enteredCount}/6 entered •{' '}
                    {row.snapshotCount > 0
                      ? `${row.snapshotCount} snapshot(s), latest ${row.latestSnapshotDate}`
                      : 'No baseline snapshot yet'}
                  </p>
                </div>

                {unitObj && (
                  <button
                    type="button"
                    disabled={!row.canStampSnapshot}
                    onClick={() => {
                      const nextUnit = stampUnitMetricsHistorySnapshot(
                        unitObj,
                        todayIso
                      );
                      onUpdateUnit(nextUnit);
                      onToast(
                        `Stamped ${todayIso} metrics snapshot for ${row.badgeLabel}`
                      );
                    }}
                    className={`inline-flex items-center gap-1 rounded-xl px-2.5 py-1.5 text-[11px] font-extrabold transition ${
                      row.canStampSnapshot
                        ? 'fh-btn-tonal text-emerald-300'
                        : 'bg-white/5 text-slate-500 cursor-not-allowed'
                    }`}
                  >
                    <Camera className="h-3 w-3" />
                    Stamp Snapshot
                  </button>
                )}
              </div>

              {/* 6-Column Visual Sparkbar + Delta Strip */}
              <div className="grid grid-cols-6 gap-1.5">
                {row.columns.map((col) => {
                  const badgeColor =
                    col.direction === 'up'
                      ? 'text-emerald-300'
                      : col.direction === 'down'
                        ? 'text-rose-300'
                        : col.direction === 'new'
                          ? 'text-amber-300'
                          : 'text-slate-400';
                  const barColor =
                    col.direction === 'up'
                      ? 'bg-emerald-400'
                      : col.direction === 'down'
                        ? 'bg-rose-400'
                        : col.currentValue !== '—'
                          ? 'bg-amber-400'
                          : 'bg-white/10';
                  return (
                    <div
                      key={col.key}
                      className="rounded-lg bg-black/30 p-1.5 flex flex-col items-center text-center"
                    >
                      <div className="h-9 w-full flex items-end justify-center pb-0.5">
                        <div
                          className={`w-3.5 rounded-t ${barColor} transition-all`}
                          style={{ height: `${col.barHeightPct}%` }}
                        />
                      </div>
                      <span className="text-[10px] font-bold truncate w-full">
                        {col.shortLabel}
                      </span>
                      <span className="font-mono text-[11px] font-extrabold">
                        {col.currentValue}
                      </span>
                      <span className={`text-[9px] font-extrabold ${badgeColor}`}>
                        {col.deltaBadge}
                      </span>
                    </div>
                  );
                })}
              </div>
            </div>
          );
        })}
      </div>
    </section>
  );
};

// ============================================================================
// 2. 90-DAY SEASONAL VISIT CADENCE & FEB 2028 COMMON RENEWAL FORECAST
// ============================================================================

export const SeasonalVisitCadenceAndFeb2028ForecastCard: React.FC<{
  state: FieldhouseState;
  onUpdateSeason2Wave2: (next: Season2Wave2OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateSeason2Wave2, onToast }) => {
  const s2w2 = useMemo(() => resolveSeason2Wave2Operations(state), [state]);
  const todayIso = useMemo(() => new Date().toISOString().slice(0, 10), []);
  const summary = useMemo(
    () => evaluatePortfolioSeasonalCadenceForecast(state, todayIso),
    [state, todayIso]
  );

  const patchUnitPlan = (
    unitId: string,
    patch: Partial<UnitSeasonalCadenceForecastPlan>
  ) => {
    const existing = s2w2.unitSeasonalForecastByUnit[unitId];
    onUpdateSeason2Wave2({
      ...s2w2,
      unitSeasonalForecastByUnit: {
        ...s2w2.unitSeasonalForecastByUnit,
        [unitId]: {
          ...existing,
          ...patch,
          unitId,
        },
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            90-Day Commissioner Pacing &amp; Charter Horizon
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <CalendarClock className="h-4 w-4 text-amber-400" />
            Seasonal Visit Cadence &amp; Feb 2028 Renewal Forecast
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            {summary.compactBadge} • Projects {summary.windowLabel} 5+ contact award pacing
          </p>
        </div>

        <button
          type="button"
          onClick={() => {
            const txt = buildSeasonalCadenceForecastText(state, todayIso);
            copyToClipboard(txt);
            onToast('Copied 90-Day Visit & Feb 2028 Renewal Forecast');
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy 90-Day Forecast
        </button>
      </div>

      <div className="grid gap-3 md:grid-cols-2">
        {summary.rows.map((row) => (
          <div key={row.unitId} className="fieldhouse-subcard p-3.5 space-y-2.5 text-xs">
            <div className="flex items-center justify-between gap-2">
              <span className="font-extrabold text-amber-300">{row.badgeLabel}</span>
              <span
                className={`rounded-full px-2.5 py-0.5 text-[11px] font-extrabold ${
                  row.onTrackForFivePlus
                    ? 'bg-emerald-500/20 text-emerald-300'
                    : 'bg-amber-500/20 text-amber-300'
                }`}
              >
                {row.loggedContactsInWindow} logged + {row.plannedAdditional90d} (90d) ={' '}
                {row.projectedWindowContacts}/{row.annualTargetContacts}
              </span>
            </div>

            <div className="grid grid-cols-3 gap-2">
              <label className="space-y-1 col-span-2">
                <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                  Seasonal Coaching Focus
                </span>
                <select
                  value={row.seasonalPriorityFocus}
                  onChange={(e) =>
                    patchUnitPlan(row.unitId, {
                      seasonalPriorityFocus: e.target.value,
                    })
                  }
                  className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 text-xs"
                >
                  <option value="">Select seasonal focus...</option>
                  {SEASONAL_UNIT_FOCUS_PRESETS.map((preset) => (
                    <option key={preset} value={preset}>
                      {preset}
                    </option>
                  ))}
                </select>
              </label>

              <label className="space-y-1">
                <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                  +90d Visits
                </span>
                <input
                  type="number"
                  min={0}
                  max={12}
                  value={row.plannedAdditional90d}
                  onChange={(e) =>
                    patchUnitPlan(row.unitId, {
                      plannedAdditionalContacts90d: Math.max(
                        0,
                        Math.min(12, Number(e.target.value) || 0)
                      ),
                    })
                  }
                  className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 text-xs font-mono"
                />
              </label>
            </div>

            <div className="flex flex-wrap items-center justify-between gap-2 pt-1">
              <input
                type="text"
                placeholder="Next Visit Month (YYYY-MM)"
                value={row.targetNextVisitMonth}
                onChange={(e) =>
                  patchUnitPlan(row.unitId, {
                    targetNextVisitMonth: e.target.value,
                  })
                }
                className="flex-1 min-w-[140px] rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 text-xs"
              />

              <button
                type="button"
                onClick={() =>
                  patchUnitPlan(row.unitId, {
                    feb2028CommonCycleAligned: !row.feb2028CommonCycleAligned,
                  })
                }
                className={`inline-flex items-center gap-1 rounded-lg px-2.5 py-1.5 text-[11px] font-extrabold transition ${
                  row.feb2028CommonCycleAligned
                    ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
                    : 'bg-white/5 text-slate-300 border border-white/10'
                }`}
              >
                <Check className="h-3 w-3" />
                Feb 2028 Cycle Aligned
              </button>
            </div>
          </div>
        ))}
      </div>
    </section>
  );
};

// ============================================================================
// 3. FRONTIER DISTRICT (05) SEASONAL ENROLLMENT & RT MOMENTUM FORECAST
// ============================================================================

export const FrontierDistrictMomentumForecastCard: React.FC<{
  state: FieldhouseState;
  onUpdateSeason2Wave2: (next: Season2Wave2OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateSeason2Wave2, onToast }) => {
  const s2w2 = useMemo(() => resolveSeason2Wave2Operations(state), [state]);
  const ev = useMemo(() => evaluateFrontierDistrictMomentum(state), [state]);
  const t = s2w2.districtMomentumTargets;

  const patchTargets = (
    patch: Partial<typeof s2w2.districtMomentumTargets>
  ) => {
    onUpdateSeason2Wave2({
      ...s2w2,
      districtMomentumTargets: {
        ...t,
        ...patch,
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Frontier District (05) Seasonal Forecasting
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <BarChart3 className="h-4 w-4 text-emerald-400" />
            44-Unit Roundtable &amp; Seasonal Program Momentum
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            {ev.compactBadge}
          </p>
        </div>

        <button
          type="button"
          onClick={() => {
            const txt = buildFrontierDistrictMomentumBriefText(state);
            copyToClipboard(txt);
            onToast('Copied Frontier District Seasonal Momentum Brief');
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Momentum Brief
        </button>
      </div>

      <div className="grid gap-3 sm:grid-cols-3 text-xs">
        <label className="fieldhouse-subcard p-3 space-y-1">
          <span style={{ color: 'var(--fh-ink-muted)' }}>
            RT Turnout Goal (/44 Units)
          </span>
          <input
            type="number"
            min={0}
            max={44}
            value={t.targetRtTurnoutUnitsCount || ''}
            placeholder="0–44"
            onChange={(e) =>
              patchTargets({
                targetRtTurnoutUnitsCount: Math.max(
                  0,
                  Math.min(44, Number(e.target.value) || 0)
                ),
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 font-mono font-bold"
          />
        </label>

        <label className="fieldhouse-subcard p-3 space-y-1">
          <span style={{ color: 'var(--fh-ink-muted)' }}>
            Spring Recruiting Packs (/18)
          </span>
          <input
            type="number"
            min={0}
            max={18}
            value={t.springRecruitingPacksTargetCount || ''}
            placeholder="0–18"
            onChange={(e) =>
              patchTargets({
                springRecruitingPacksTargetCount: Math.max(
                  0,
                  Math.min(18, Number(e.target.value) || 0)
                ),
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 font-mono font-bold"
          />
        </label>

        <label className="fieldhouse-subcard p-3 space-y-1">
          <span style={{ color: 'var(--fh-ink-muted)' }}>
            Summer Camp Troops (/26)
          </span>
          <input
            type="number"
            min={0}
            max={26}
            value={t.summerCampTroopsTargetCount || ''}
            placeholder="0–26"
            onChange={(e) =>
              patchTargets({
                summerCampTroopsTargetCount: Math.max(
                  0,
                  Math.min(26, Number(e.target.value) || 0)
                ),
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 font-mono font-bold"
          />
        </label>
      </div>

      <input
        type="text"
        value={t.seasonalDistrictFocusNote}
        onChange={(e) =>
          patchTargets({ seasonalDistrictFocusNote: e.target.value })
        }
        placeholder="District seasonal priority note for Andy Rimby & Abby Wertman..."
        className="w-full rounded-xl border border-white/10 bg-black/30 px-3 py-2 text-xs"
      />
    </section>
  );
};

// ============================================================================
// 4. DISTRICT EVENT MULTI-YEAR ATTENDANCE & PATROL CAPACITY FORECASTER
// ============================================================================

export const DistrictEventCapacityForecasterCard: React.FC<{
  state: FieldhouseState;
  onUpdateSeason2Wave2: (next: Season2Wave2OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateSeason2Wave2, onToast }) => {
  const s2w2 = useMemo(() => resolveSeason2Wave2Operations(state), [state]);
  const ev = useMemo(
    () => evaluateDistrictEventCapacityForecast(state),
    [state]
  );
  const p = s2w2.districtEventCapacityForecast;

  const patchPlan = (
    patch: Partial<typeof s2w2.districtEventCapacityForecast>
  ) => {
    onUpdateSeason2Wave2({
      ...s2w2,
      districtEventCapacityForecast: {
        ...p,
        ...patch,
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Klondike / First Aid Meet / Camporee Sizing
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <Users className="h-4 w-4 text-amber-400" />
            District Event Turnout &amp; Station Capacity Forecaster
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            {ev.compactBadge}
          </p>
        </div>

        <button
          type="button"
          onClick={() => {
            const txt = buildDistrictEventCapacityForecastText(state);
            copyToClipboard(txt);
            onToast('Copied District Event Capacity & Station Forecast');
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Capacity Forecast
        </button>
      </div>

      <div className="grid gap-3 sm:grid-cols-5 text-xs">
        <label className="space-y-1 sm:col-span-2">
          <span style={{ color: 'var(--fh-ink-muted)' }}>District Event Name</span>
          <input
            type="text"
            value={p.eventTitle}
            placeholder="e.g. Frontier Klondike Derby"
            onChange={(e) => patchPlan({ eventTitle: e.target.value })}
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5"
          />
        </label>

        <label className="space-y-1">
          <span style={{ color: 'var(--fh-ink-muted)' }}>Prior Youth</span>
          <input
            type="number"
            min={0}
            value={p.priorYearYouthCount || ''}
            placeholder="0"
            onChange={(e) =>
              patchPlan({
                priorYearYouthCount: Math.max(0, Number(e.target.value) || 0),
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 font-mono"
          />
        </label>

        <label className="space-y-1">
          <span style={{ color: 'var(--fh-ink-muted)' }}>Prior Patrols</span>
          <input
            type="number"
            min={0}
            value={p.priorYearPatrolsOrDensCount || ''}
            placeholder="0"
            onChange={(e) =>
              patchPlan({
                priorYearPatrolsOrDensCount: Math.max(
                  0,
                  Number(e.target.value) || 0
                ),
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 font-mono"
          />
        </label>

        <label className="space-y-1">
          <span style={{ color: 'var(--fh-ink-muted)' }}>Growth (%)</span>
          <input
            type="number"
            min={-50}
            max={100}
            value={p.expectedGrowthPct}
            onChange={(e) =>
              patchPlan({
                expectedGrowthPct: Math.max(
                  -50,
                  Math.min(100, Number(e.target.value) || 0)
                ),
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 font-mono"
          />
        </label>
      </div>

      <div className="fieldhouse-subcard p-3 grid grid-cols-2 sm:grid-cols-4 gap-3 text-xs">
        <div>
          <span style={{ color: 'var(--fh-ink-muted)' }}>Projected Youth</span>
          <p className="text-sm font-extrabold text-amber-300 font-mono">
            {ev.projectedYouthCount}
          </p>
        </div>
        <div>
          <span style={{ color: 'var(--fh-ink-muted)' }}>Projected Patrols</span>
          <p className="text-sm font-extrabold text-amber-300 font-mono">
            {ev.projectedPatrolsOrDensCount}
          </p>
        </div>
        <div>
          <span style={{ color: 'var(--fh-ink-muted)' }}>
            Stations ({p.targetPatrolsPerStation}/st)
          </span>
          <p className="text-sm font-extrabold text-emerald-300 font-mono">
            {ev.recommendedStationsCount}
          </p>
        </div>
        <div>
          <span style={{ color: 'var(--fh-ink-muted)' }}>GTSS 2-Deep Staff Min</span>
          <p className="text-sm font-extrabold text-emerald-300 font-mono">
            {ev.recommendedAdultStaffMin} Adults
          </p>
        </div>
      </div>
    </section>
  );
};

// ============================================================================
// 5. TROOP 377F SEASONAL OUTING TURNOUT & FUNDRAISING RUNWAY FORECASTER
// ============================================================================

export const Troop377SeasonalRunwayForecasterCard: React.FC<{
  state: FieldhouseState;
  onUpdateSeason2Wave2: (next: Season2Wave2OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateSeason2Wave2, onToast }) => {
  const s2w2 = useMemo(() => resolveSeason2Wave2Operations(state), [state]);
  const ev = useMemo(() => evaluateTroop377SeasonalRunway(state), [state]);
  const p = s2w2.troop377SeasonalRunway;

  const patchRunway = (
    patch: Partial<typeof s2w2.troop377SeasonalRunway>
  ) => {
    onUpdateSeason2Wave2({
      ...s2w2,
      troop377SeasonalRunway: {
        ...p,
        ...patch,
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Troop 377F 6-Month Program &amp; HMSR Budget Forecast
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <DollarSign className="h-4 w-4 text-emerald-400" />
            Seasonal Outing Turnout &amp; Fundraising Runway Forecaster
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            {ev.compactBadge}
          </p>
        </div>

        <button
          type="button"
          onClick={() => {
            const txt = buildTroop377SeasonalRunwayText(state);
            copyToClipboard(txt);
            onToast('Copied Troop 377F Seasonal Fundraising Runway');
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Runway Brief
        </button>
      </div>

      <div className="grid gap-3 sm:grid-cols-3 text-xs">
        <label className="space-y-1">
          <span style={{ color: 'var(--fh-ink-muted)' }}>Active Youth Count</span>
          <input
            type="number"
            min={0}
            value={p.activeYouthRosterCount || ''}
            placeholder="0"
            onChange={(e) =>
              patchRunway({
                activeYouthRosterCount: Math.max(0, Number(e.target.value) || 0),
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 font-mono"
          />
        </label>

        <label className="space-y-1">
          <span style={{ color: 'var(--fh-ink-muted)' }}>Turnout (%)</span>
          <input
            type="number"
            min={0}
            max={100}
            value={p.projectedOutingTurnoutPct || ''}
            placeholder="e.g. 75"
            onChange={(e) =>
              patchRunway({
                projectedOutingTurnoutPct: Math.max(
                  0,
                  Math.min(100, Number(e.target.value) || 0)
                ),
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 font-mono"
          />
        </label>

        <label className="space-y-1">
          <span style={{ color: 'var(--fh-ink-muted)' }}>6-Mo Campouts</span>
          <input
            type="number"
            min={0}
            max={24}
            value={p.plannedCampoutsNext6Months || ''}
            placeholder="e.g. 5"
            onChange={(e) =>
              patchRunway({
                plannedCampoutsNext6Months: Math.max(
                  0,
                  Math.min(24, Number(e.target.value) || 0)
                ),
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 font-mono"
          />
        </label>

        <label className="space-y-1">
          <span style={{ color: 'var(--fh-ink-muted)' }}>
            Troop Subsidy / Scout / Campout ($)
          </span>
          <input
            type="number"
            min={0}
            step="0.5"
            value={p.estimatedSubsidyPerScoutPerCampoutDollars || ''}
            placeholder="0.00"
            onChange={(e) =>
              patchRunway({
                estimatedSubsidyPerScoutPerCampoutDollars: Math.max(
                  0,
                  Number(e.target.value) || 0
                ),
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 font-mono"
          />
        </label>

        <label className="space-y-1">
          <span style={{ color: 'var(--fh-ink-muted)' }}>
            2027 HMSR Reserve Goal ($)
          </span>
          <input
            type="number"
            min={0}
            step="10"
            value={p.targetSummerCampReserveDollars || ''}
            placeholder="0.00"
            onChange={(e) =>
              patchRunway({
                targetSummerCampReserveDollars: Math.max(
                  0,
                  Number(e.target.value) || 0
                ),
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 font-mono"
          />
        </label>

        <label className="space-y-1">
          <span style={{ color: 'var(--fh-ink-muted)' }}>
            Current Event Reserve ($)
          </span>
          <input
            type="number"
            min={0}
            step="10"
            value={p.currentEventReserveDollars || ''}
            placeholder="0.00"
            onChange={(e) =>
              patchRunway({
                currentEventReserveDollars: Math.max(
                  0,
                  Number(e.target.value) || 0
                ),
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 font-mono"
          />
        </label>
      </div>

      <div className="fieldhouse-subcard p-3 grid grid-cols-2 sm:grid-cols-4 gap-3 text-xs">
        <div>
          <span style={{ color: 'var(--fh-ink-muted)' }}>Scouts / Outing</span>
          <p className="text-sm font-extrabold font-mono">
            ~{ev.projectedScoutsPerCampout}
          </p>
        </div>
        <div>
          <span style={{ color: 'var(--fh-ink-muted)' }}>6-Mo Need</span>
          <p className="text-sm font-extrabold text-amber-300 font-mono">
            ${ev.totalSixMonthBudgetNeedDollars.toFixed(0)}
          </p>
        </div>
        <div>
          <span style={{ color: 'var(--fh-ink-muted)' }}>
            Reserve + Net Fundraiser
          </span>
          <p className="text-sm font-extrabold text-sky-300 font-mono">
            ${ev.totalAvailableRunwayDollars.toFixed(0)}
          </p>
        </div>
        <div>
          <span style={{ color: 'var(--fh-ink-muted)' }}>Surplus / Gap</span>
          <p
            className={`text-sm font-extrabold font-mono ${
              ev.surplusOrGapDollars >= 0 ? 'text-emerald-300' : 'text-rose-300'
            }`}
          >
            {ev.surplusOrGapDollars >= 0 ? '+' : '-'}$
            {Math.abs(ev.surplusOrGapDollars).toFixed(0)}
          </p>
        </div>
      </div>

      <input
        type="text"
        value={p.treasurerRunwayNote}
        onChange={(e) => patchRunway({ treasurerRunwayNote: e.target.value })}
        placeholder="Committee & special-events note (Jenna, Caryn, Lauren, Ryan, Chad)..."
        className="w-full rounded-xl border border-white/10 bg-black/30 px-3 py-2 text-xs"
      />
    </section>
  );
};

// ============================================================================
// 6. 2027 RENEWAL, PRORATION & ADVANCEMENT TRANSITION TIMELINE CALCULATOR
// ============================================================================

export const Transition2027TimelineCalculatorCard: React.FC<{
  onToast: (msg: string) => void;
}> = ({ onToast }) => {
  const [selectedId, setSelectedId] = useState<string>(
    TRANSITION_2027_TIMELINE_MILESTONES[0].id
  );
  const milestone = useMemo(
    () => getTransition2027TimelineMilestone(selectedId),
    [selectedId]
  );

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            2027–2028 Membership, Charter &amp; Advancement Horizons
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <Milestone className="h-4 w-4 text-emerald-400" />
            2027 Transition &amp; Common Renewal Timeline Referee
          </h3>
        </div>

        <button
          type="button"
          onClick={() => {
            const txt = formatTransition2027TimelineShareText(milestone);
            copyToClipboard(txt);
            onToast(`Copied "${milestone.shortTitle}" ruling`);
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Timeline Ruling
        </button>
      </div>

      <div className="flex flex-wrap gap-2">
        {TRANSITION_2027_TIMELINE_MILESTONES.map((m) => (
          <button
            key={m.id}
            type="button"
            onClick={() => setSelectedId(m.id)}
            className={`rounded-xl px-3 py-1.5 text-xs font-extrabold transition ${
              m.id === milestone.id
                ? 'bg-amber-500 text-slate-950 shadow'
                : 'bg-white/5 text-slate-200 border border-white/10'
            }`}
          >
            {m.shortTitle}
          </button>
        ))}
      </div>

      <div className="fieldhouse-subcard p-4 space-y-2.5 text-xs">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <span className="font-extrabold text-amber-300 flex items-center gap-1.5">
            <Compass className="h-3.5 w-3.5" />
            {milestone.effectiveWindow}
          </span>
          <span className="rounded-full bg-emerald-500/20 px-2.5 py-0.5 text-[11px] font-extrabold text-emerald-300">
            {milestone.verdictBadge}
          </span>
        </div>

        <p className="leading-relaxed">{milestone.ruleSummary}</p>

        <div className="rounded-lg bg-black/30 p-3 space-y-1">
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-sky-300">
            my.scouting &amp; Scoutbook+ Action
          </span>
          <p className="leading-relaxed">{milestone.myScoutingAndScoutbookAction}</p>
        </div>

        <p className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
          Citation: {milestone.citation}
        </p>
      </div>
    </section>
  );
};
