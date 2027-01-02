import React, { useMemo, useState } from 'react';
import {
  Archive,
  ArrowRightLeft,
  CalendarRange,
  CheckCircle2,
  ClipboardCopy,
  Plus,
  RotateCcw,
  Trash2,
} from 'lucide-react';
import {
  ArchivedScoutingSeasonRecord,
  FieldhouseSeasonalLensId,
  FieldhouseState,
  Season2Wave10OperationsState,
  TabId,
} from '../types';
import {
  buildYearOverYearExecutiveBriefText,
  evaluateActiveSeasonalLens,
  evaluateYearOverYearComparison,
  executeSeasonRollForward,
  previewSeasonRollForward,
  resolveSeason2Wave10Operations,
  SEASONAL_LENS_CATALOG,
} from '../utils/season2Wave10Suite';
import { MY_SIX_PORTFOLIO_SPECS } from '../utils/wave5PortfolioSuite';

function copyText(text: string) {
  if (navigator.clipboard && navigator.clipboard.writeText) {
    navigator.clipboard.writeText(text);
  }
}

function formatDeltaBadge(delta: number, suffix = ''): {
  text: string;
  cls: string;
} {
  if (delta > 0) {
    return {
      text: `+${delta}${suffix}`,
      cls: 'bg-emerald-500/20 text-emerald-200 border-emerald-400/40',
    };
  }
  if (delta < 0) {
    return {
      text: `${delta}${suffix}`,
      cls: 'bg-amber-500/20 text-amber-200 border-amber-400/40',
    };
  }
  return {
    text: `0${suffix}`,
    cls: 'bg-white/10 text-slate-300 border-white/15',
  };
}

export const SeasonalModesAndMultiYearArchiveCard: React.FC<{
  state: FieldhouseState;
  onUpdateSeason2Wave10: (next: Season2Wave10OperationsState) => void;
  onApplyRolledForwardState: (nextState: FieldhouseState, archivedLabel: string) => void;
  onNavigateTab?: (tab: TabId) => void;
  onToast: (msg: string) => void;
}> = ({
  state,
  onUpdateSeason2Wave10,
  onApplyRolledForwardState,
  onNavigateTab,
  onToast,
}) => {
  const s2w10 = useMemo(() => resolveSeason2Wave10Operations(state), [state]);
  const activeLens = useMemo(() => evaluateActiveSeasonalLens(state), [state]);
  const yoy = useMemo(() => evaluateYearOverYearComparison(state), [state]);

  const [subTab, setSubTab] = useState<'seasonal' | 'yoy' | 'roll-forward'>(
    'seasonal'
  );

  // Roll-Forward Wizard draft state
  const initialPreview = useMemo(() => previewSeasonRollForward(state), [state]);
  const [nextSeasonInput, setNextSeasonInput] = useState(
    initialPreview.nextSeasonLabel
  );
  const [rollHighlightsInput, setRollHighlightsInput] = useState('');
  const [confirmRollStep, setConfirmRollStep] = useState(false);

  // Manual Prior-Year Baseline entry (clean-slate friendly!)
  const [showBaselineBuilder, setShowBaselineBuilder] = useState(false);
  const [baseLabel, setBaseLabel] = useState('2025-2026 Scouting Year');
  const [baseContactsTotal, setBaseContactsTotal] = useState(0);
  const [baseFivePlusUnits, setBaseFivePlusUnits] = useState(0);
  const [baseRtMonths, setBaseRtMonths] = useState(0);
  const [baseRtPeak, setBaseRtPeak] = useState(0);
  const [baseRtAvg, setBaseRtAvg] = useState(0);
  const [baseT377Outings, setBaseT377Outings] = useState(0);
  const [baseT377Hmsr, setBaseT377Hmsr] = useState(0);
  const [baseT377Hours, setBaseT377Hours] = useState(0);

  const preview = useMemo(
    () => previewSeasonRollForward(state, nextSeasonInput),
    [state, nextSeasonInput]
  );

  const handleSelectLens = (mode: FieldhouseSeasonalLensId) => {
    onUpdateSeason2Wave10({
      ...s2w10,
      seasonalLensMode: mode,
    });
    const label =
      mode === 'auto'
        ? `Auto Seasonal Lens (${activeLens.meta.shortLabel})`
        : SEASONAL_LENS_CATALOG.find((c) => c.id === mode)?.shortLabel || mode;
    onToast(`Switched Seasonal Lens to ${label} — drawers reordered`);
  };

  const handleSaveManualBaseline = (e: React.FormEvent) => {
    e.preventDefault();
    const cleanLabel = baseLabel.trim();
    if (!cleanLabel) return;
    const perUnitEven = Math.floor(Math.max(0, baseContactsTotal) / 6);
    const rem = Math.max(0, baseContactsTotal) % 6;
    const unitMap: Record<string, number> = {};
    const metricsMap: Record<string, string> = {};
    MY_SIX_PORTFOLIO_SPECS.forEach((sp, idx) => {
      unitMap[sp.unitId] = perUnitEven + (idx < rem ? 1 : 0);
      metricsMap[sp.unitId] = 'Baseline';
    });

    const created: ArchivedScoutingSeasonRecord = {
      id: `season-base-${Date.now()}`,
      seasonLabel: cleanLabel,
      archivedDateIso: new Date().toISOString().slice(0, 10),
      unitContactsByUnit: unitMap,
      totalPortfolioContacts: Math.max(0, baseContactsTotal),
      unitsAtFivePlusCount: Math.max(0, Math.min(6, baseFivePlusUnits)),
      unitEndMetricsByUnit: metricsMap,
      rtMonthsLoggedCount: Math.max(0, baseRtMonths),
      rtPeakUnitsPresentCount: Math.max(0, Math.min(44, baseRtPeak)),
      rtAverageUnitsPresentCount: Math.max(0, Math.min(44, baseRtAvg)),
      troop377OutingsCount: Math.max(0, baseT377Outings),
      troop377HmsrYouthCount: Math.max(0, baseT377Hmsr),
      troop377ServiceHoursTotal: Math.max(0, baseT377Hours),
      seasonHighlightsNote: 'Recorded prior-season comparison baseline',
      updatedAt: new Date().toISOString(),
    };

    onUpdateSeason2Wave10({
      ...s2w10,
      archivedSeasons: [
        created,
        ...s2w10.archivedSeasons.filter(
          (a) => a.seasonLabel.toLowerCase() !== cleanLabel.toLowerCase()
        ),
      ],
      selectedComparisonArchiveId: created.id,
    });
    setShowBaselineBuilder(false);
    onToast(`Saved ${cleanLabel} baseline for YoY comparison`);
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <p className="text-[11px] font-extrabold uppercase tracking-wider text-amber-300">
            SEASONAL LENS, MULTI-YEAR ARCHIVE &amp; YoY COMPARISON
          </p>
          <h3 className="text-base font-extrabold">
            {activeLens.meta.wristBadge} • {s2w10.activeSeasonLabel}
          </h3>
          <p className="text-xs text-slate-300 mt-0.5">
            {activeLens.meta.headline}
          </p>
        </div>

        <button
          type="button"
          onClick={() => {
            copyText(buildYearOverYearExecutiveBriefText(state));
            onToast('Copied sanitized YoY Executive Summary');
          }}
          className="inline-flex items-center gap-1.5 rounded-xl bg-amber-500/20 border border-amber-400/40 px-3 py-2 text-xs font-extrabold text-amber-200 hover:bg-amber-500/30 transition"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy YoY Brief
        </button>
      </div>

      {/* Sub-Tab Selector */}
      <div className="flex flex-wrap items-center gap-1.5">
        {(
          [
            ['seasonal', 'Seasonal Lens & Reordering'],
            ['yoy', `Side-by-Side YoY (${s2w10.archivedSeasons.length} Archive)`],
            ['roll-forward', 'Season Roll-Forward Wizard'],
          ] as const
        ).map(([id, lbl]) => (
          <button
            key={id}
            type="button"
            onClick={() => setSubTab(id)}
            className={`rounded-xl px-3 py-2 text-xs font-extrabold border transition ${
              subTab === id
                ? 'fh-btn-primary border-transparent'
                : 'bg-white/5 text-slate-200 border-white/10 hover:border-white/25'
            }`}
          >
            {lbl}
          </button>
        ))}
      </div>

      {/* SUB-TAB 1: AUTOMATIC & MANUAL SEASONAL LENS */}
      {subTab === 'seasonal' && (
        <div className="space-y-3.5">
          <div className="flex flex-wrap items-center gap-1.5">
            <button
              type="button"
              onClick={() => handleSelectLens('auto')}
              className={`rounded-full px-3 py-1.5 text-xs font-extrabold border transition ${
                s2w10.seasonalLensMode === 'auto'
                  ? 'bg-emerald-500/20 text-emerald-200 border-emerald-400/50'
                  : 'bg-white/5 text-slate-300 border-white/10 hover:border-white/25'
              }`}
            >
              Auto ({activeLens.isAutoDetected ? activeLens.meta.wristBadge : 'By Calendar'})
            </button>
            {SEASONAL_LENS_CATALOG.map((lens) => {
              const selected = s2w10.seasonalLensMode === lens.id;
              return (
                <button
                  key={lens.id}
                  type="button"
                  onClick={() => handleSelectLens(lens.id)}
                  className={`rounded-full px-3 py-1.5 text-xs font-extrabold border transition ${
                    selected
                      ? 'bg-amber-500/25 text-amber-200 border-amber-400/50'
                      : 'bg-white/5 text-slate-300 border-white/10 hover:border-white/25'
                  }`}
                >
                  {lens.wristBadge} · {lens.shortLabel}
                </button>
              );
            })}
          </div>

          <div className="rounded-2xl bg-black/25 border border-white/10 p-3.5 space-y-2">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <span className="inline-flex items-center gap-1.5 text-xs font-extrabold text-amber-200">
                <CalendarRange className="h-4 w-4 text-amber-300" />
                Active Seasonal Coaching Focus ({activeLens.meta.shortLabel})
              </span>
              {onNavigateTab && (
                <button
                  type="button"
                  onClick={() => onNavigateTab(activeLens.meta.recommendedTab)}
                  className="rounded-lg bg-white/10 px-2.5 py-1 text-[11px] font-bold text-amber-200 hover:bg-white/15 transition"
                >
                  Jump to Primary Role Hub →
                </button>
              )}
            </div>
            <p className="text-xs text-slate-200 leading-relaxed">
              {activeLens.meta.coachingFocusPrompt}
            </p>
            <div className="flex flex-wrap gap-1.5 pt-1 text-[10px] font-mono text-emerald-200">
              <span className="rounded-full bg-emerald-500/15 border border-emerald-400/30 px-2.5 py-0.5">
                ★ 6 Units Drawer → {activeLens.meta.preferredUnitsCategoryId}
              </span>
              <span className="rounded-full bg-emerald-500/15 border border-emerald-400/30 px-2.5 py-0.5">
                ★ Frontier RT Drawer → {activeLens.meta.preferredRtCategoryId}
              </span>
              <span className="rounded-full bg-emerald-500/15 border border-emerald-400/30 px-2.5 py-0.5">
                ★ Troop 377 HMSR Drawer → {activeLens.meta.preferredTroopHmsrCategoryId}
              </span>
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
            <label className="block space-y-1">
              <span className="text-[11px] font-bold text-slate-300">
                Active Scouting Year Label
              </span>
              <input
                type="text"
                value={s2w10.activeSeasonLabel}
                onChange={(e) =>
                  onUpdateSeason2Wave10({
                    ...s2w10,
                    activeSeasonLabel: e.target.value,
                  })
                }
                placeholder="2026-2027 Scouting Year"
                className="w-full rounded-xl bg-black/30 border border-white/15 px-3 py-2 text-xs font-semibold text-white"
              />
            </label>
          </div>
        </div>
      )}

      {/* SUB-TAB 2: SIDE-BY-SIDE YEAR-OVER-YEAR (YoY) COMPARISON */}
      {subTab === 'yoy' && (
        <div className="space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div className="flex flex-wrap items-center gap-2">
              <span className="text-xs font-bold text-slate-300">
                Compare{' '}
                <strong className="text-amber-200">{yoy.liveSeasonLabel}</strong>{' '}
                against:
              </span>
              {s2w10.archivedSeasons.length > 0 ? (
                <select
                  aria-label="Comparison Archived Season"
                  value={
                    s2w10.selectedComparisonArchiveId ||
                    s2w10.archivedSeasons[0].id
                  }
                  onChange={(e) =>
                    onUpdateSeason2Wave10({
                      ...s2w10,
                      selectedComparisonArchiveId: e.target.value,
                    })
                  }
                  className="rounded-xl bg-black/35 border border-white/15 px-3 py-1.5 text-xs font-bold text-white"
                >
                  {s2w10.archivedSeasons.map((a) => (
                    <option key={a.id} value={a.id}>
                      {a.seasonLabel} ({a.totalPortfolioContacts} visits)
                    </option>
                  ))}
                </select>
              ) : (
                <span className="rounded-full bg-white/10 px-2.5 py-0.5 text-[11px] font-semibold text-slate-300">
                  No archived season yet
                </span>
              )}
            </div>

            <button
              type="button"
              onClick={() => setShowBaselineBuilder((v) => !v)}
              className="inline-flex items-center gap-1 rounded-xl bg-white/10 px-3 py-1.5 text-xs font-bold text-amber-200 hover:bg-white/15 transition"
            >
              <Plus className="h-3.5 w-3.5" />
              {showBaselineBuilder ? 'Close Baseline Form' : 'Record Prior-Year Baseline'}
            </button>
          </div>

          {showBaselineBuilder && (
            <form
              onSubmit={handleSaveManualBaseline}
              className="rounded-2xl bg-black/30 border border-amber-400/30 p-3.5 space-y-3"
            >
              <p className="text-xs font-extrabold text-amber-200">
                Enter Authentic Prior-Season Totals (Zero Fake Pre-Seeds)
              </p>
              <div className="grid grid-cols-2 sm:grid-cols-3 gap-2.5">
                <label className="col-span-2 sm:col-span-1 space-y-1">
                  <span className="text-[10px] font-bold text-slate-300">
                    Season Label
                  </span>
                  <input
                    type="text"
                    value={baseLabel}
                    onChange={(e) => setBaseLabel(e.target.value)}
                    className="w-full rounded-lg bg-black/40 border border-white/15 px-2.5 py-1.5 text-xs text-white"
                  />
                </label>
                <label className="space-y-1">
                  <span className="text-[10px] font-bold text-slate-300">
                    6-Unit Contacts
                  </span>
                  <input
                    type="number"
                    min={0}
                    value={baseContactsTotal}
                    onChange={(e) => setBaseContactsTotal(Number(e.target.value) || 0)}
                    className="w-full rounded-lg bg-black/40 border border-white/15 px-2.5 py-1.5 text-xs text-white"
                  />
                </label>
                <label className="space-y-1">
                  <span className="text-[10px] font-bold text-slate-300">
                    Units at 5+ (0–6)
                  </span>
                  <input
                    type="number"
                    min={0}
                    max={6}
                    value={baseFivePlusUnits}
                    onChange={(e) => setBaseFivePlusUnits(Number(e.target.value) || 0)}
                    className="w-full rounded-lg bg-black/40 border border-white/15 px-2.5 py-1.5 text-xs text-white"
                  />
                </label>
                <label className="space-y-1">
                  <span className="text-[10px] font-bold text-slate-300">
                    RT Months Logged
                  </span>
                  <input
                    type="number"
                    min={0}
                    max={12}
                    value={baseRtMonths}
                    onChange={(e) => setBaseRtMonths(Number(e.target.value) || 0)}
                    className="w-full rounded-lg bg-black/40 border border-white/15 px-2.5 py-1.5 text-xs text-white"
                  />
                </label>
                <label className="space-y-1">
                  <span className="text-[10px] font-bold text-slate-300">
                    RT Peak Units (/44)
                  </span>
                  <input
                    type="number"
                    min={0}
                    max={44}
                    value={baseRtPeak}
                    onChange={(e) => setBaseRtPeak(Number(e.target.value) || 0)}
                    className="w-full rounded-lg bg-black/40 border border-white/15 px-2.5 py-1.5 text-xs text-white"
                  />
                </label>
                <label className="space-y-1">
                  <span className="text-[10px] font-bold text-slate-300">
                    RT Avg Units (/44)
                  </span>
                  <input
                    type="number"
                    min={0}
                    max={44}
                    value={baseRtAvg}
                    onChange={(e) => setBaseRtAvg(Number(e.target.value) || 0)}
                    className="w-full rounded-lg bg-black/40 border border-white/15 px-2.5 py-1.5 text-xs text-white"
                  />
                </label>
                <label className="space-y-1">
                  <span className="text-[10px] font-bold text-slate-300">
                    T377 Outings/Events
                  </span>
                  <input
                    type="number"
                    min={0}
                    value={baseT377Outings}
                    onChange={(e) => setBaseT377Outings(Number(e.target.value) || 0)}
                    className="w-full rounded-lg bg-black/40 border border-white/15 px-2.5 py-1.5 text-xs text-white"
                  />
                </label>
                <label className="space-y-1">
                  <span className="text-[10px] font-bold text-slate-300">
                    T377 HMSR Scouts
                  </span>
                  <input
                    type="number"
                    min={0}
                    value={baseT377Hmsr}
                    onChange={(e) => setBaseT377Hmsr(Number(e.target.value) || 0)}
                    className="w-full rounded-lg bg-black/40 border border-white/15 px-2.5 py-1.5 text-xs text-white"
                  />
                </label>
                <label className="space-y-1">
                  <span className="text-[10px] font-bold text-slate-300">
                    T377 Service Hrs
                  </span>
                  <input
                    type="number"
                    min={0}
                    step="0.5"
                    value={baseT377Hours}
                    onChange={(e) => setBaseT377Hours(Number(e.target.value) || 0)}
                    className="w-full rounded-lg bg-black/40 border border-white/15 px-2.5 py-1.5 text-xs text-white"
                  />
                </label>
              </div>
              <button
                type="submit"
                className="rounded-xl fh-btn-primary px-3.5 py-2 text-xs font-extrabold"
              >
                Save Prior-Season Baseline
              </button>
            </form>
          )}

          {/* 3 Side-by-Side YoY Domain Comparison Cards */}
          <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
            {/* Domain 1: 6-Unit Contacts */}
            <div className="rounded-2xl bg-black/25 border border-white/10 p-3.5 space-y-2">
              <div className="flex items-center justify-between">
                <span className="text-[11px] font-extrabold uppercase text-amber-300">
                  6-Unit Contacts
                </span>
                <span
                  className={`rounded-full border px-2 py-0.5 font-mono text-[10px] font-bold ${
                    formatDeltaBadge(yoy.totalContactsDelta).cls
                  }`}
                >
                  {formatDeltaBadge(yoy.totalContactsDelta).text}
                </span>
              </div>
              <p className="font-mono text-lg font-black text-white">
                {yoy.totalContactsLive}{' '}
                <span className="text-xs font-normal text-slate-400">
                  vs. {yoy.totalContactsArchived}
                </span>
              </p>
              <p className="text-[11px] text-slate-300">
                5+ Goal Units:{' '}
                <strong className="text-emerald-300">
                  {yoy.fivePlusUnitsLive}/6
                </strong>{' '}
                vs. {yoy.fivePlusUnitsArchived}/6
              </p>
            </div>

            {/* Domain 2: Oley Roundtable */}
            <div className="rounded-2xl bg-black/25 border border-white/10 p-3.5 space-y-2">
              <div className="flex items-center justify-between">
                <span className="text-[11px] font-extrabold uppercase text-amber-300">
                  Oley RT (44 Units)
                </span>
                <span
                  className={`rounded-full border px-2 py-0.5 font-mono text-[10px] font-bold ${
                    formatDeltaBadge(yoy.rtPeakDelta).cls
                  }`}
                >
                  Peak {formatDeltaBadge(yoy.rtPeakDelta).text}
                </span>
              </div>
              <p className="font-mono text-lg font-black text-white">
                {yoy.rtPeakLive}/44{' '}
                <span className="text-xs font-normal text-slate-400">
                  vs. {yoy.rtPeakArchived}/44 peak
                </span>
              </p>
              <p className="text-[11px] text-slate-300">
                Avg {yoy.rtAvgLive}/44 vs. {yoy.rtAvgArchived}/44 •{' '}
                {yoy.rtMonthsLive} mo logged
              </p>
            </div>

            {/* Domain 3: Troop 377F */}
            <div className="rounded-2xl bg-black/25 border border-white/10 p-3.5 space-y-2">
              <div className="flex items-center justify-between">
                <span className="text-[11px] font-extrabold uppercase text-amber-300">
                  Troop 377F &amp; HMSR
                </span>
                <span
                  className={`rounded-full border px-2 py-0.5 font-mono text-[10px] font-bold ${
                    formatDeltaBadge(yoy.troopOutingsDelta).cls
                  }`}
                >
                  {formatDeltaBadge(yoy.troopOutingsDelta).text} Outings
                </span>
              </div>
              <p className="font-mono text-lg font-black text-white">
                {yoy.troopOutingsLive}{' '}
                <span className="text-xs font-normal text-slate-400">
                  vs. {yoy.troopOutingsArchived} outings
                </span>
              </p>
              <p className="text-[11px] text-slate-300">
                HMSR Scouts: {yoy.troopHmsrYouthLive} vs.{' '}
                {yoy.troopHmsrYouthArchived} • {yoy.troopServiceHoursLive}h service
              </p>
            </div>
          </div>

          {/* Per-Unit YoY Breakdown */}
          <div className="rounded-2xl bg-black/20 border border-white/10 p-3 space-y-2">
            <p className="text-[11px] font-extrabold text-slate-200 flex items-center gap-1.5">
              <ArrowRightLeft className="h-3.5 w-3.5 text-amber-300" />
              Per-Unit Visit Pace ({yoy.liveSeasonLabel} vs. {yoy.comparisonSeasonLabel})
            </p>
            <div className="grid grid-cols-2 sm:grid-cols-3 gap-2">
              {yoy.unitRows.map((row) => {
                const db = formatDeltaBadge(row.deltaContacts);
                return (
                  <div
                    key={row.unitId}
                    className="rounded-xl bg-white/5 border border-white/10 px-2.5 py-2 space-y-0.5"
                  >
                    <div className="flex items-center justify-between">
                      <span className="text-xs font-extrabold text-white">
                        {row.badgeLabel}
                      </span>
                      <span
                        className={`rounded-full border px-1.5 py-0.2 font-mono text-[10px] font-bold ${db.cls}`}
                      >
                        {db.text}
                      </span>
                    </div>
                    <p className="font-mono text-xs text-amber-200 font-bold">
                      {row.liveContacts} vs. {row.archivedContacts} visits
                    </p>
                    <p className="truncate text-[10px] text-slate-400">
                      {row.liveMetrics}
                    </p>
                  </div>
                );
              })}
            </div>
          </div>

          {/* Archived Seasons List */}
          {s2w10.archivedSeasons.length > 0 && (
            <div className="space-y-1.5">
              <p className="text-[11px] font-bold text-slate-300">
                Archived Season Snapshots ({s2w10.archivedSeasons.length})
              </p>
              {s2w10.archivedSeasons.map((arch) => (
                <div
                  key={arch.id}
                  className="flex items-center justify-between gap-2 rounded-xl bg-white/5 border border-white/10 px-3 py-2 text-xs"
                >
                  <div className="min-w-0">
                    <p className="font-extrabold text-white truncate">
                      {arch.seasonLabel}{' '}
                      <span className="font-mono text-[10px] text-slate-400">
                        ({arch.archivedDateIso})
                      </span>
                    </p>
                    <p className="text-[11px] text-slate-300 truncate">
                      {arch.totalPortfolioContacts} visits ({arch.unitsAtFivePlusCount}/6 at 5+) • RT Peak {arch.rtPeakUnitsPresentCount}/44 • T377 {arch.troop377OutingsCount} outings
                    </p>
                  </div>
                  <button
                    type="button"
                    aria-label={`Remove ${arch.seasonLabel} archive`}
                    onClick={() => {
                      onUpdateSeason2Wave10({
                        ...s2w10,
                        archivedSeasons: s2w10.archivedSeasons.filter(
                          (x) => x.id !== arch.id
                        ),
                      });
                      onToast(`Removed ${arch.seasonLabel} archive snapshot`);
                    }}
                    className="rounded-lg p-1.5 text-slate-400 hover:text-rose-300 hover:bg-rose-500/15 transition"
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                  </button>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {/* SUB-TAB 3: MULTI-YEAR SCOUTING SEASON ROLL-FORWARD WIZARD */}
      {subTab === 'roll-forward' && (
        <div className="space-y-3.5">
          <div className="rounded-2xl bg-black/25 border border-white/10 p-3.5 space-y-2">
            <p className="text-xs font-extrabold text-amber-200 flex items-center gap-1.5">
              <Archive className="h-4 w-4 text-amber-300" />
              Archive &ldquo;{preview.archivingSeasonLabel}&rdquo; → Start &ldquo;
              {preview.nextSeasonLabel}&rdquo;
            </p>
            <p className="text-xs text-slate-300">
              Snapshots your completed season totals into the Multi-Year Archive while keeping{' '}
              <strong className="text-emerald-300">
                all {preview.preservedUnitsCount} units, {preview.preservedKeyLeadersCount} Key-3 leaders, meeting nights, chartered partners, Troop 377F adult leaders, and {preview.preservedRtVenue}
              </strong>{' '}
              100% intact.
            </p>
            <div className="flex flex-wrap gap-1.5 pt-1 font-mono text-[10px] text-slate-200">
              <span className="rounded-full bg-white/10 px-2.5 py-0.5">
                Visits: {preview.liveStatsToArchive.totalPortfolioContacts} ({preview.liveStatsToArchive.unitsAtFivePlusCount}/6 at 5+)
              </span>
              <span className="rounded-full bg-white/10 px-2.5 py-0.5">
                RT Peak: {preview.liveStatsToArchive.rtPeakUnitsPresentCount}/44
              </span>
              <span className="rounded-full bg-white/10 px-2.5 py-0.5">
                T377 Outings: {preview.liveStatsToArchive.troop377OutingsCount}
              </span>
              <span className="rounded-full bg-white/10 px-2.5 py-0.5">
                HMSR Scouts: {preview.liveStatsToArchive.troop377HmsrYouthCount}
              </span>
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
            <label className="space-y-1">
              <span className="text-[11px] font-bold text-slate-300">
                Incoming Scouting Year Label
              </span>
              <input
                type="text"
                value={nextSeasonInput}
                onChange={(e) => {
                  setNextSeasonInput(e.target.value);
                  setConfirmRollStep(false);
                }}
                placeholder="2027-2028 Scouting Year"
                className="w-full rounded-xl bg-black/30 border border-white/15 px-3 py-2 text-xs font-semibold text-white"
              />
            </label>
            <label className="space-y-1">
              <span className="text-[11px] font-bold text-slate-300">
                Season Highlights Note (Sanitized, No PII)
              </span>
              <input
                type="text"
                value={rollHighlightsInput}
                onChange={(e) => setRollHighlightsInput(e.target.value)}
                placeholder="e.g. Strong AOL crossover & Oley RT turnout"
                className="w-full rounded-xl bg-black/30 border border-white/15 px-3 py-2 text-xs text-white"
              />
            </label>
          </div>

          <label className="flex items-center gap-2 text-xs text-slate-200 cursor-pointer">
            <input
              type="checkbox"
              checked={s2w10.resetAnnualCheckboxesOnRollForward}
              onChange={(e) =>
                onUpdateSeason2Wave10({
                  ...s2w10,
                  resetAnnualCheckboxesOnRollForward: e.target.checked,
                })
              }
              className="rounded border-white/25"
            />
            <span>
              Reset annual transient checkmarks (renewal checklist, tonight&apos;s RT roll-call &amp; HMSR daily check-ins) for the new season
            </span>
          </label>

          {!confirmRollStep ? (
            <button
              type="button"
              onClick={() => setConfirmRollStep(true)}
              className="inline-flex items-center gap-1.5 rounded-xl fh-btn-primary px-4 py-2.5 text-xs font-extrabold"
            >
              <RotateCcw className="h-3.5 w-3.5" />
              Preview &amp; Confirm Season Roll-Forward
            </button>
          ) : (
            <div className="flex flex-wrap items-center gap-2 rounded-2xl bg-emerald-500/15 border border-emerald-400/40 p-3">
              <button
                type="button"
                onClick={() => {
                  const { nextState, archivedRecord } = executeSeasonRollForward(
                    state,
                    {
                      nextSeasonLabel: nextSeasonInput,
                      seasonHighlightsNote: rollHighlightsInput,
                      resetAnnualCheckboxes:
                        s2w10.resetAnnualCheckboxesOnRollForward,
                    }
                  );
                  onApplyRolledForwardState(nextState, archivedRecord.seasonLabel);
                  setConfirmRollStep(false);
                  setRollHighlightsInput('');
                  setSubTab('yoy');
                }}
                className="inline-flex items-center gap-1.5 rounded-xl bg-emerald-500 text-slate-950 px-3.5 py-2 text-xs font-black hover:bg-emerald-400 transition"
              >
                <CheckCircle2 className="h-4 w-4" />
                Confirm Archive &amp; Roll Forward Now
              </button>
              <button
                type="button"
                onClick={() => setConfirmRollStep(false)}
                className="rounded-xl bg-white/10 px-3 py-2 text-xs font-bold text-slate-200"
              >
                Cancel
              </button>
            </div>
          )}
        </div>
      )}
    </section>
  );
};
