import React, { useMemo, useState } from 'react';
import {
  Award,
  Calendar,
  CheckCircle2,
  ClipboardCopy,
  CloudLightning,
  Compass,
  Minus,
  PartyPopper,
  Plus,
  Presentation,
  Scale,
  Tent,
  UserPlus,
  Users,
} from 'lucide-react';
import {
  EventWeatherPosture,
  FieldhouseState,
  UnitOutdoorRhythmStatus,
  Wave6OperationsState,
  Wave6UnitRecruitmentAndOutdoorPlan,
} from '../types';
import {
  buildDistrictEventContingencyBriefText,
  buildPortfolioOutdoorProgramBriefText,
  buildRtBreakoutFacilitatorRunSheetText,
  buildTroop377NewFamilyOnboardingText,
  buildTroop377SpecialEventPlanText,
  buildUnitRecruitmentCoachingBrief,
  createEmptyUnitRecruitmentAndOutdoorPlan,
  evaluateDistrictEventContingency,
  evaluatePortfolioOutdoorCalendarReadiness,
  evaluatePortfolioRecruitmentReadiness,
  evaluateRtBreakoutReadiness,
  evaluateTroop377NewScoutOnboarding,
  evaluateTroop377SpecialEventHospitality,
  EVENT_WEATHER_POSTURES,
  FISCAL_SAFEGUARDING_2027_RULINGS,
  FiscalSafeguarding2027TopicId,
  getFiscalSafeguarding2027Ruling,
  OUTDOOR_RHYTHM_OPTIONS,
  resolveWave6Operations,
  TROOP_377_HOSPITALITY_LEADS,
} from '../utils/wave6FieldSuite';

async function copyText(text: string): Promise<void> {
  try {
    await navigator.clipboard?.writeText(text);
  } catch {
    // Clipboard fallback safely ignored
  }
}

// ============================================================================
// 1. SPRING JOIN-SCOUTING & BEASCOUT DIGITAL FRONT-DOOR READINESS
// ============================================================================

export const UnitRecruitmentAndBeAScoutCard: React.FC<{
  state: FieldhouseState;
  scopedUnitId?: string;
  onUpdateWave6: (updated: Wave6OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, scopedUnitId, onUpdateWave6, onToast }) => {
  const w6 = useMemo(() => resolveWave6Operations(state), [state]);
  const summary = useMemo(() => evaluatePortfolioRecruitmentReadiness(state), [state]);

  const visibleRows = useMemo(
    () =>
      scopedUnitId
        ? summary.rows.filter((r) => r.unitId === scopedUnitId)
        : summary.rows,
    [summary.rows, scopedUnitId]
  );

  const patchPlan = (
    unitId: string,
    patch: Partial<Wave6UnitRecruitmentAndOutdoorPlan>
  ) => {
    const existing =
      w6.unitRecruitmentAndOutdoorByUnit[unitId] ||
      createEmptyUnitRecruitmentAndOutdoorPlan(unitId);
    onUpdateWave6({
      ...w6,
      unitRecruitmentAndOutdoorByUnit: {
        ...w6.unitRecruitmentAndOutdoorByUnit,
        [unitId]: {
          ...existing,
          ...patch,
          unitId,
        },
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 sm:p-6 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Membership Growth &amp; Digital Front Door
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <UserPlus className="h-4 w-4 text-emerald-400" />
            Join-Scouting Night &amp; BeAScout Pin Readiness
          </h3>
          <p className="text-xs mt-1" style={{ color: 'var(--fh-ink-muted)' }}>
            Tracks BeAScout.scouting.org pin accuracy, online application turnaround, join-night dates, and adult New-Family Welcome leads (aggregate counts only • confidential notes never exported).
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          {!scopedUnitId && (
            <span className="rounded-full bg-emerald-500/15 border border-emerald-500/30 px-3 py-1 text-xs font-extrabold text-emerald-300">
              {summary.compactBadge} • +{summary.totalTargetNewYouthGoal} Goal
            </span>
          )}
          <button
            type="button"
            onClick={async () => {
              const brief = buildUnitRecruitmentCoachingBrief(state, scopedUnitId);
              await copyText(brief);
              onToast(
                scopedUnitId
                  ? 'Copied unit BeAScout & Join-Night check-in'
                  : 'Copied 6-unit Recruitment & BeAScout brief'
              );
            }}
            className="fh-btn-tonal inline-flex items-center gap-1.5 rounded-xl px-3 py-2 text-xs font-extrabold"
          >
            <ClipboardCopy className="h-3.5 w-3.5" />
            Copy Recruitment Brief
          </button>
        </div>
      </div>

      <div className="grid gap-3 md:grid-cols-2">
        {visibleRows.map((row) => (
          <div key={row.unitId} className="fieldhouse-subcard p-3.5 space-y-2.5">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div className="flex items-center gap-2">
                <span className="text-xs font-extrabold">{row.badgeLabel}</span>
                <span
                  className={`rounded-full px-2 py-0.5 text-[10px] font-extrabold ${
                    row.isDigitalFrontDoorReady
                      ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/30'
                      : 'bg-amber-500/20 text-amber-300 border border-amber-500/30'
                  }`}
                >
                  {row.isDigitalFrontDoorReady ? 'Front Door Ready ✓' : 'Check BeAScout'}
                </span>
              </div>
              <span className="text-[11px] font-bold" style={{ color: 'var(--fh-ink-muted)' }}>
                Size: {row.sizeMetricLabel} • Growth: {row.growthMetricLabel}
              </span>
            </div>

            <div className="flex flex-wrap gap-2">
              <button
                type="button"
                onClick={() =>
                  patchPlan(row.unitId, {
                    beAScoutPinVerified: !row.plan.beAScoutPinVerified,
                  })
                }
                className={`rounded-xl px-2.5 py-1.5 text-[11px] font-extrabold ${
                  row.plan.beAScoutPinVerified
                    ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
                    : 'bg-white/5 text-slate-300 border border-white/10'
                }`}
              >
                {row.plan.beAScoutPinVerified ? '✓ BeAScout Pin Verified' : 'Verify BeAScout Pin'}
              </button>

              <button
                type="button"
                onClick={() =>
                  patchPlan(row.unitId, {
                    onlineAppsReviewedCurrent: !row.plan.onlineAppsReviewedCurrent,
                  })
                }
                className={`rounded-xl px-2.5 py-1.5 text-[11px] font-extrabold ${
                  row.plan.onlineAppsReviewedCurrent
                    ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
                    : 'bg-white/5 text-slate-300 border border-white/10'
                }`}
              >
                {row.plan.onlineAppsReviewedCurrent
                  ? '✓ Online Apps Current'
                  : 'Check Online Apps'}
              </button>
            </div>

            <div className="flex flex-wrap items-center justify-between gap-2">
              <input
                type="date"
                aria-label={`${row.badgeLabel} Join-Scouting date`}
                value={row.plan.joinNightDate}
                onChange={(e) => patchPlan(row.unitId, { joinNightDate: e.target.value })}
                className="rounded-xl border border-white/10 bg-black/25 px-2.5 py-1.5 text-xs font-bold"
              />

              <div className="inline-flex items-center gap-1.5 rounded-xl bg-black/25 px-2.5 py-1 border border-white/10">
                <span className="text-[10px] font-extrabold text-amber-300">Goal +Youth</span>
                <button
                  type="button"
                  aria-label={`Decrease ${row.badgeLabel} new youth goal`}
                  onClick={() =>
                    patchPlan(row.unitId, {
                      targetNewYouthGoal: Math.max(0, row.plan.targetNewYouthGoal - 1),
                    })
                  }
                  className="rounded p-0.5 hover:bg-white/10"
                >
                  <Minus className="h-3 w-3" />
                </button>
                <span className="min-w-[18px] text-center text-xs font-extrabold">
                  {row.plan.targetNewYouthGoal}
                </span>
                <button
                  type="button"
                  aria-label={`Increase ${row.badgeLabel} new youth goal`}
                  onClick={() =>
                    patchPlan(row.unitId, {
                      targetNewYouthGoal: row.plan.targetNewYouthGoal + 1,
                    })
                  }
                  className="rounded p-0.5 hover:bg-white/10"
                >
                  <Plus className="h-3 w-3" />
                </button>
              </div>
            </div>

            <input
              type="text"
              value={row.plan.newFamilyWelcomeChairNote}
              placeholder={`Adult New-Family Welcome Chair for ${row.badgeLabel}`}
              onChange={(e) =>
                patchPlan(row.unitId, { newFamilyWelcomeChairNote: e.target.value })
              }
              className="w-full rounded-xl border border-white/10 bg-black/25 px-3 py-1.5 text-xs"
            />
          </div>
        ))}
      </div>
    </section>
  );
};

// ============================================================================
// 2. 12-MONTH UNIT OUTDOOR & SUPER-ACTIVITY CALENDAR READINESS
// ============================================================================

export const UnitOutdoorCalendarReadinessCard: React.FC<{
  state: FieldhouseState;
  onUpdateWave6: (updated: Wave6OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateWave6, onToast }) => {
  const w6 = useMemo(() => resolveWave6Operations(state), [state]);
  const summary = useMemo(
    () => evaluatePortfolioOutdoorCalendarReadiness(state),
    [state]
  );

  const patchPlan = (
    unitId: string,
    patch: Partial<Wave6UnitRecruitmentAndOutdoorPlan>
  ) => {
    const existing =
      w6.unitRecruitmentAndOutdoorByUnit[unitId] ||
      createEmptyUnitRecruitmentAndOutdoorPlan(unitId);
    onUpdateWave6({
      ...w6,
      unitRecruitmentAndOutdoorByUnit: {
        ...w6.unitRecruitmentAndOutdoorByUnit,
        [unitId]: {
          ...existing,
          ...patch,
          unitId,
        },
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 sm:p-6 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Program Retention &amp; Summer Camp Readiness
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <Compass className="h-4 w-4 text-amber-400" />
            12-Month Outdoor &amp; Super-Activity Calendar Readiness
          </h3>
          <p className="text-xs mt-1" style={{ color: 'var(--fh-ink-muted)' }}>
            Pairs each unit&rsquo;s official my.scouting Outdoor / Super-Activity metric with HMSR / Day Camp bookings and 12-month family calendar sharing.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <span className="rounded-full bg-amber-500/15 border border-amber-500/30 px-3 py-1 text-xs font-extrabold text-amber-300">
            {summary.compactBadge}
          </span>
          <button
            type="button"
            onClick={async () => {
              await copyText(buildPortfolioOutdoorProgramBriefText(state));
              onToast('Copied 6-unit Outdoor & Summer Camp Readiness Brief');
            }}
            className="fh-btn-tonal inline-flex items-center gap-1.5 rounded-xl px-3 py-2 text-xs font-extrabold"
          >
            <ClipboardCopy className="h-3.5 w-3.5" />
            Copy Outdoor Brief
          </button>
        </div>
      </div>

      <div className="grid gap-3 md:grid-cols-2">
        {summary.rows.map((row) => (
          <div key={row.unitId} className="fieldhouse-subcard p-3.5 space-y-2.5">
            <div className="flex items-center justify-between gap-2">
              <span className="text-xs font-extrabold">{row.badgeLabel}</span>
              <span className="text-[11px] font-bold" style={{ color: 'var(--fh-ink-muted)' }}>
                Outdoor Metric: {row.outdoorMetricLabel}
              </span>
            </div>

            <div className="flex flex-wrap gap-1">
              {OUTDOOR_RHYTHM_OPTIONS.map((opt: UnitOutdoorRhythmStatus) => (
                <button
                  key={opt}
                  type="button"
                  onClick={() => patchPlan(row.unitId, { outdoorRhythmStatus: opt })}
                  className={`rounded-lg px-2 py-1 text-[10px] font-extrabold transition ${
                    row.plan.outdoorRhythmStatus === opt
                      ? 'bg-amber-500 text-slate-950'
                      : 'bg-white/5 text-slate-300 border border-white/10'
                  }`}
                >
                  {opt}
                </button>
              ))}
            </div>

            <div className="flex flex-wrap gap-2">
              <button
                type="button"
                onClick={() =>
                  patchPlan(row.unitId, {
                    summerOrDayCampBooked: !row.plan.summerOrDayCampBooked,
                  })
                }
                className={`rounded-xl px-2.5 py-1.5 text-[11px] font-extrabold ${
                  row.plan.summerOrDayCampBooked
                    ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
                    : 'bg-white/5 text-slate-300 border border-white/10'
                }`}
              >
                {row.plan.summerOrDayCampBooked
                  ? row.program === 'Pack'
                    ? '✓ Day / Resident Camp Booked'
                    : '✓ Summer Camp Booked'
                  : 'Summer / Day Camp Pending'}
              </button>

              <button
                type="button"
                onClick={() =>
                  patchPlan(row.unitId, {
                    annualCalendarShared: !row.plan.annualCalendarShared,
                  })
                }
                className={`rounded-xl px-2.5 py-1.5 text-[11px] font-extrabold ${
                  row.plan.annualCalendarShared
                    ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
                    : 'bg-white/5 text-slate-300 border border-white/10'
                }`}
              >
                {row.plan.annualCalendarShared
                  ? '✓ 12-Mo Calendar Shared'
                  : '12-Mo Calendar Draft'}
              </button>
            </div>

            <input
              type="text"
              value={row.plan.superActivityDestinationNote}
              placeholder="HMSR week, Cub Day Camp, or annual super-activity note..."
              onChange={(e) =>
                patchPlan(row.unitId, { superActivityDestinationNote: e.target.value })
              }
              className="w-full rounded-xl border border-white/10 bg-black/25 px-3 py-1.5 text-xs"
            />
          </div>
        ))}
      </div>
    </section>
  );
};

// ============================================================================
// 3. OLEY ROUNDTABLE BREAKOUT FACILITATOR RUN-OF-SHOW & DEMO PREP KIT
// ============================================================================

export const RoundtableBreakoutRunOfShowCard: React.FC<{
  state: FieldhouseState;
  onUpdateWave6: (updated: Wave6OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateWave6, onToast }) => {
  const w6 = useMemo(() => resolveWave6Operations(state), [state]);
  const ros = w6.rtBreakoutRunOfShow;
  const evalRes = useMemo(() => evaluateRtBreakoutReadiness(state), [state]);

  const patchRos = (patch: Partial<typeof ros>) => {
    onUpdateWave6({
      ...w6,
      rtBreakoutRunOfShow: {
        ...ros,
        ...patch,
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 sm:p-6 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Oley Roundtable Breakout Contributor • 20-Minute Session
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <Presentation className="h-4 w-4 text-emerald-400" />
            Breakout Facilitator Run-of-Show &amp; Table Exercise Kit
          </h3>
          <p className="text-xs mt-1" style={{ color: 'var(--fh-ink-muted)' }}>
            Structures your 3-minute hook, 12-minute hands-on demo, and 5-minute Monday-night unit takeaway for Cub and Scouts BSA leaders (private commissioner notes never included).
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <span
            className={`rounded-full px-3 py-1 text-xs font-extrabold ${
              evalRes.isFacilitatorReady
                ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
                : 'bg-amber-500/15 text-amber-300 border border-amber-500/30'
            }`}
          >
            {evalRes.compactBadge}
          </span>
          <button
            type="button"
            onClick={async () => {
              await copyText(buildRtBreakoutFacilitatorRunSheetText(state));
              onToast('Copied 20-minute Roundtable Facilitator Run-Sheet');
            }}
            className="fh-btn-tonal inline-flex items-center gap-1.5 rounded-xl px-3 py-2 text-xs font-extrabold"
          >
            <ClipboardCopy className="h-3.5 w-3.5" />
            Copy Run-Sheet
          </button>
        </div>
      </div>

      <div className="grid gap-3 sm:grid-cols-3">
        <label className="space-y-1 block">
          <span className="text-xs font-extrabold">1. Opening Hook (3 Min)</span>
          <textarea
            rows={2}
            value={ros.openingHook3Min}
            placeholder="Quick table icebreaker or live question..."
            onChange={(e) => patchRos({ openingHook3Min: e.target.value })}
            className="w-full rounded-xl border border-white/10 bg-black/25 p-2.5 text-xs"
          />
        </label>
        <label className="space-y-1 block">
          <span className="text-xs font-extrabold">2. Core Demo / Exercise (12 Min)</span>
          <textarea
            rows={2}
            value={ros.coreDemo12Min}
            placeholder="Hands-on walkthrough, gear demo, or peer table swap..."
            onChange={(e) => patchRos({ coreDemo12Min: e.target.value })}
            className="w-full rounded-xl border border-white/10 bg-black/25 p-2.5 text-xs"
          />
        </label>
        <label className="space-y-1 block">
          <span className="text-xs font-extrabold">3. Unit Action Takeaway (5 Min)</span>
          <textarea
            rows={2}
            value={ros.unitTakeaway5Min}
            placeholder="1 concrete step leaders take back to committee/PLC..."
            onChange={(e) => patchRos({ unitTakeaway5Min: e.target.value })}
            className="w-full rounded-xl border border-white/10 bg-black/25 p-2.5 text-xs"
          />
        </label>
      </div>

      <div className="grid gap-2.5 sm:grid-cols-12 items-center">
        <input
          type="text"
          value={ros.cubFacilitatorAdult}
          placeholder="Cub Scout Breakout Facilitator (Adult)"
          onChange={(e) => patchRos({ cubFacilitatorAdult: e.target.value })}
          className="sm:col-span-4 rounded-xl border border-white/10 bg-black/25 px-3 py-2 text-xs font-bold"
        />
        <input
          type="text"
          value={ros.troopFacilitatorAdult}
          placeholder="Scouts BSA Breakout Facilitator (Adult)"
          onChange={(e) => patchRos({ troopFacilitatorAdult: e.target.value })}
          className="sm:col-span-4 rounded-xl border border-white/10 bg-black/25 px-3 py-2 text-xs font-bold"
        />
        <button
          type="button"
          onClick={() => patchRos({ avAndHandoutsReady: !ros.avAndHandoutsReady })}
          className={`sm:col-span-4 rounded-xl px-3 py-2 text-xs font-extrabold ${
            ros.avAndHandoutsReady
              ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
              : 'bg-white/5 text-slate-300 border border-white/10'
          }`}
        >
          {ros.avAndHandoutsReady ? '✓ Projector & Copies Ready' : 'Verify AV & Copies'}
        </button>
      </div>
    </section>
  );
};

// ============================================================================
// 4. DISTRICT EVENT SITE, EMS & WEATHER CONTINGENCY PLAN
// ============================================================================

export const DistrictEventSiteAndWeatherContingencyCard: React.FC<{
  state: FieldhouseState;
  onUpdateWave6: (updated: Wave6OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateWave6, onToast }) => {
  const w6 = useMemo(() => resolveWave6Operations(state), [state]);
  const ec = w6.districtEventContingency;
  const evalRes = useMemo(() => evaluateDistrictEventContingency(state), [state]);

  const patchEc = (patch: Partial<typeof ec>) => {
    onUpdateWave6({
      ...w6,
      districtEventContingency: {
        ...ec,
        ...patch,
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 sm:p-6 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Frontier District Activities • Site &amp; Weather Go / No-Go
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <CloudLightning className="h-4 w-4 text-amber-400" />
            District Event Facilities, EMS &amp; Weather Contingency Plan
          </h3>
          <p className="text-xs mt-1" style={{ color: 'var(--fh-ink-muted)' }}>
            Tracks host facility permits, warming/first-aid stations, trailer parking flow, and weather operating posture for Klondike, First Aid Meet, and Scout Quest.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <span
            className={`rounded-full px-3 py-1 text-xs font-extrabold ${
              evalRes.isSiteCleared
                ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
                : 'bg-amber-500/15 text-amber-300 border border-amber-500/30'
            }`}
          >
            {evalRes.compactBadge}
          </span>
          <button
            type="button"
            onClick={async () => {
              await copyText(buildDistrictEventContingencyBriefText(state));
              onToast('Copied District Event Site, EMS & Weather Contingency Plan');
            }}
            className="fh-btn-tonal inline-flex items-center gap-1.5 rounded-xl px-3 py-2 text-xs font-extrabold"
          >
            <ClipboardCopy className="h-3.5 w-3.5" />
            Copy Contingency Brief
          </button>
        </div>
      </div>

      <div className="flex flex-wrap gap-2">
        {EVENT_WEATHER_POSTURES.map((posture: EventWeatherPosture) => (
          <button
            key={posture}
            type="button"
            onClick={() => patchEc({ weatherPosture: posture })}
            className={`rounded-xl px-3 py-1.5 text-xs font-extrabold transition ${
              ec.weatherPosture === posture
                ? 'bg-amber-500 text-slate-950 shadow'
                : 'bg-white/5 text-slate-200 border border-white/10'
            }`}
          >
            {posture}
          </button>
        ))}
      </div>

      <div className="flex flex-wrap gap-2">
        <button
          type="button"
          onClick={() => patchEc({ hostPermitConfirmed: !ec.hostPermitConfirmed })}
          className={`rounded-xl px-3 py-1.5 text-xs font-extrabold ${
            ec.hostPermitConfirmed
              ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
              : 'bg-white/5 text-slate-300 border border-white/10'
          }`}
        >
          {ec.hostPermitConfirmed
            ? '✓ Host Permit / Campmaster Confirmed'
            : 'Confirm Host Permit'}
        </button>

        <button
          type="button"
          onClick={() =>
            patchEc({ firstAidAndWarmingStocked: !ec.firstAidAndWarmingStocked })
          }
          className={`rounded-xl px-3 py-1.5 text-xs font-extrabold ${
            ec.firstAidAndWarmingStocked
              ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
              : 'bg-white/5 text-slate-300 border border-white/10'
          }`}
        >
          {ec.firstAidAndWarmingStocked
            ? '✓ First-Aid & Warming Tent Stocked'
            : 'Verify First-Aid & Warming Tent'}
        </button>
      </div>

      <div className="grid gap-2.5 sm:grid-cols-3">
        <input
          type="text"
          value={ec.campmasterOrFacilityContact}
          placeholder="Campmaster / Host Facility Contact"
          onChange={(e) => patchEc({ campmasterOrFacilityContact: e.target.value })}
          className="rounded-xl border border-white/10 bg-black/25 px-3 py-2 text-xs font-bold"
        />
        <input
          type="text"
          value={ec.nearestUrgentCareNote}
          placeholder="Nearest Urgent Care / Hospital Route"
          onChange={(e) => patchEc({ nearestUrgentCareNote: e.target.value })}
          className="rounded-xl border border-white/10 bg-black/25 px-3 py-2 text-xs"
        />
        <input
          type="text"
          value={ec.parkingAndTrailerNote}
          placeholder="Unit Trailer & Carpool Staging Plan"
          onChange={(e) => patchEc({ parkingAndTrailerNote: e.target.value })}
          className="rounded-xl border border-white/10 bg-black/25 px-3 py-2 text-xs"
        />
      </div>
    </section>
  );
};

// ============================================================================
// 5. TROOP 377F SPECIAL EVENT & COURT OF HONOR HOSPITALITY PLANNER
// ============================================================================

export const Troop377SpecialEventHospitalityCard: React.FC<{
  state: FieldhouseState;
  onUpdateWave6: (updated: Wave6OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateWave6, onToast }) => {
  const w6 = useMemo(() => resolveWave6Operations(state), [state]);
  const th = w6.troop377Hospitality;
  const evalRes = useMemo(
    () => evaluateTroop377SpecialEventHospitality(state),
    [state]
  );

  const patchTh = (patch: Partial<typeof th>) => {
    onUpdateWave6({
      ...w6,
      troop377Hospitality: {
        ...th,
        ...patch,
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 sm:p-6 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Troop 377F Special Events Chair • Courts of Honor &amp; Family Nights
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <PartyPopper className="h-4 w-4 text-emerald-400" />
            Special Event, Banquet &amp; Court of Honor Hospitality Planner
          </h3>
          <p className="text-xs mt-1" style={{ color: 'var(--fh-ink-muted)' }}>
            Coordinates ceremony scripts, hall/table staging, aggregate guest headcount, and hospitality leads with Jenna Savitsky, Caryn, Lauren Brensinger, Ryan Parsons, and Chad Geist.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <span
            className={`rounded-full px-3 py-1 text-xs font-extrabold ${
              evalRes.isEventReady
                ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
                : 'bg-amber-500/15 text-amber-300 border border-amber-500/30'
            }`}
          >
            {evalRes.compactBadge}
          </span>
          <button
            type="button"
            onClick={async () => {
              await copyText(buildTroop377SpecialEventPlanText(state));
              onToast('Copied Troop 377F Special Event & Hospitality Plan');
            }}
            className="fh-btn-tonal inline-flex items-center gap-1.5 rounded-xl px-3 py-2 text-xs font-extrabold"
          >
            <ClipboardCopy className="h-3.5 w-3.5" />
            Copy Event Plan
          </button>
        </div>
      </div>

      <div className="grid gap-3 sm:grid-cols-12 items-center">
        <input
          type="text"
          value={th.eventTitle}
          placeholder="Event Title (e.g. Spring Court of Honor & Crossover Welcome)"
          onChange={(e) => patchTh({ eventTitle: e.target.value })}
          className="sm:col-span-5 rounded-xl border border-white/10 bg-black/25 px-3 py-2 text-xs font-extrabold"
        />
        <div className="sm:col-span-3 flex items-center gap-1.5">
          <Calendar className="h-3.5 w-3.5 text-amber-300 shrink-0" />
          <input
            type="date"
            aria-label="Special Event Date"
            value={th.eventDate}
            onChange={(e) => patchTh({ eventDate: e.target.value })}
            className="w-full rounded-xl border border-white/10 bg-black/25 px-2.5 py-2 text-xs font-bold"
          />
        </div>
        <div className="sm:col-span-4 fieldhouse-subcard p-2 flex items-center justify-between">
          <span className="text-xs font-bold">Guests: {th.expectedGuestsCount}</span>
          <div className="flex items-center gap-1">
            <button
              type="button"
              aria-label="Decrease expected guests by 5"
              onClick={() =>
                patchTh({
                  expectedGuestsCount: Math.max(0, th.expectedGuestsCount - 5),
                })
              }
              className="fh-btn-tonal px-2 py-1 text-xs font-extrabold"
            >
              -5
            </button>
            <button
              type="button"
              aria-label="Increase expected guests by 5"
              onClick={() =>
                patchTh({ expectedGuestsCount: th.expectedGuestsCount + 5 })
              }
              className="fh-btn-tonal px-2 py-1 text-xs font-extrabold"
            >
              +5
            </button>
          </div>
        </div>
      </div>

      <div className="flex flex-wrap items-center gap-1.5">
        <span className="text-[11px] font-extrabold opacity-80 mr-1">
          Hospitality Lead:
        </span>
        {TROOP_377_HOSPITALITY_LEADS.map((person) => (
          <button
            key={person}
            type="button"
            onClick={() => patchTh({ hospitalityLead: person })}
            className={`rounded-full px-3 py-1 text-xs font-extrabold transition ${
              th.hospitalityLead === person
                ? 'bg-amber-500 text-slate-950'
                : 'bg-white/5 text-slate-200 border border-white/10'
            }`}
          >
            {person}
          </button>
        ))}
      </div>

      <div className="flex flex-wrap items-center gap-2">
        <button
          type="button"
          onClick={() =>
            patchTh({ ceremonyScriptReady: !th.ceremonyScriptReady })
          }
          className={`rounded-xl px-3 py-1.5 text-xs font-extrabold ${
            th.ceremonyScriptReady
              ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
              : 'bg-white/5 text-slate-300 border border-white/10'
          }`}
        >
          {th.ceremonyScriptReady
            ? '✓ Ceremony / Program Script Ready'
            : 'Mark Script Ready'}
        </button>

        <button
          type="button"
          onClick={() => patchTh({ hallSetupVerified: !th.hallSetupVerified })}
          className={`rounded-xl px-3 py-1.5 text-xs font-extrabold ${
            th.hallSetupVerified
              ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
              : 'bg-white/5 text-slate-300 border border-white/10'
          }`}
        >
          {th.hallSetupVerified
            ? '✓ Hall, Tables & Refreshments Ready'
            : 'Verify Hall & Refreshments'}
        </button>

        <input
          type="text"
          value={th.venueSetupNote}
          placeholder="Venue, dessert/snack rotation, PA system, or table setup notes..."
          onChange={(e) => patchTh({ venueSetupNote: e.target.value })}
          className="flex-1 min-w-[220px] rounded-xl border border-white/10 bg-black/25 px-3 py-1.5 text-xs"
        />
      </div>
    </section>
  );
};

// ============================================================================
// 6. TROOP 377F NEW-SCOUT & PARENT ORIENTATION READINESS TRACKER
// ============================================================================

export const Troop377NewScoutOnboardingCard: React.FC<{
  state: FieldhouseState;
  onUpdateWave6: (updated: Wave6OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateWave6, onToast }) => {
  const w6 = useMemo(() => resolveWave6Operations(state), [state]);
  const nso = w6.troop377NewScoutOnboarding;
  const evalRes = useMemo(() => evaluateTroop377NewScoutOnboarding(state), [state]);

  const patchNso = (patch: Partial<typeof nso>) => {
    onUpdateWave6({
      ...w6,
      troop377NewScoutOnboarding: {
        ...nso,
        ...patch,
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 sm:p-6 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Troop 377F Assistant Scoutmaster • First-Year &amp; HMSR Welcome
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <Users className="h-4 w-4 text-emerald-400" />
            New-Scout &amp; Crossover Family Onboarding Tracker
          </h3>
          <p className="text-xs mt-1" style={{ color: 'var(--fh-ink-muted)' }}>
            Tracks aggregate patrol placement, parent HMSR camp orientation, and spring shakeout campout completion for incoming first-year Scouts (aggregate counts only — zero youth PII).
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <span
            className={`inline-flex items-center gap-1 rounded-full px-3 py-1 text-xs font-extrabold ${
              evalRes.isFullyOnboarded
                ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
                : 'bg-amber-500/15 text-amber-300 border border-amber-500/30'
            }`}
          >
            {evalRes.isFullyOnboarded ? (
              <CheckCircle2 className="h-3.5 w-3.5" />
            ) : (
              <Tent className="h-3.5 w-3.5" />
            )}
            {evalRes.compactBadge}
          </span>
          <button
            type="button"
            onClick={async () => {
              await copyText(buildTroop377NewFamilyOnboardingText(state));
              onToast('Copied Troop 377F New-Family Welcome Summary');
            }}
            className="fh-btn-tonal inline-flex items-center gap-1.5 rounded-xl px-3 py-2 text-xs font-extrabold"
          >
            <ClipboardCopy className="h-3.5 w-3.5" />
            Copy Welcome Summary
          </button>
        </div>
      </div>

      <div className="grid gap-3 sm:grid-cols-3">
        <div className="fieldhouse-subcard p-3 flex items-center justify-between">
          <div>
            <div className="text-[10px] font-bold uppercase opacity-75">
              First-Year Scouts
            </div>
            <div className="text-sm font-extrabold mt-0.5">
              {nso.incomingFirstYearCount}
            </div>
          </div>
          <div className="flex items-center gap-1">
            <button
              type="button"
              aria-label="Decrease incoming first-year Scouts"
              onClick={() =>
                patchNso({
                  incomingFirstYearCount: Math.max(0, nso.incomingFirstYearCount - 1),
                })
              }
              className="fh-btn-tonal p-1.5"
            >
              <Minus className="h-3 w-3" />
            </button>
            <button
              type="button"
              aria-label="Increase incoming first-year Scouts"
              onClick={() =>
                patchNso({ incomingFirstYearCount: nso.incomingFirstYearCount + 1 })
              }
              className="fh-btn-tonal p-1.5"
            >
              <Plus className="h-3 w-3" />
            </button>
          </div>
        </div>

        <div className="fieldhouse-subcard p-3 flex items-center justify-between">
          <div>
            <div className="text-[10px] font-bold uppercase opacity-75">
              Patrol &amp; Handbook Set
            </div>
            <div className="text-sm font-extrabold mt-0.5 text-amber-300">
              {nso.patrolAndHandbookAssignedCount}/{nso.incomingFirstYearCount}
            </div>
          </div>
          <div className="flex items-center gap-1">
            <button
              type="button"
              aria-label="Decrease patrol and handbook count"
              onClick={() =>
                patchNso({
                  patrolAndHandbookAssignedCount: Math.max(
                    0,
                    nso.patrolAndHandbookAssignedCount - 1
                  ),
                })
              }
              className="fh-btn-tonal p-1.5"
            >
              <Minus className="h-3 w-3" />
            </button>
            <button
              type="button"
              aria-label="Increase patrol and handbook count"
              onClick={() =>
                patchNso({
                  patrolAndHandbookAssignedCount:
                    nso.patrolAndHandbookAssignedCount + 1,
                })
              }
              className="fh-btn-tonal p-1.5"
            >
              <Plus className="h-3 w-3" />
            </button>
          </div>
        </div>

        <div className="fieldhouse-subcard p-3 flex items-center justify-between">
          <div>
            <div className="text-[10px] font-bold uppercase opacity-75">
              Shakeout Campout Done
            </div>
            <div className="text-sm font-extrabold mt-0.5 text-emerald-300">
              {nso.shakeoutCampoutCompletedCount}/{nso.incomingFirstYearCount}
            </div>
          </div>
          <div className="flex items-center gap-1">
            <button
              type="button"
              aria-label="Decrease shakeout campout completed count"
              onClick={() =>
                patchNso({
                  shakeoutCampoutCompletedCount: Math.max(
                    0,
                    nso.shakeoutCampoutCompletedCount - 1
                  ),
                })
              }
              className="fh-btn-tonal p-1.5"
            >
              <Minus className="h-3 w-3" />
            </button>
            <button
              type="button"
              aria-label="Increase shakeout campout completed count"
              onClick={() =>
                patchNso({
                  shakeoutCampoutCompletedCount:
                    nso.shakeoutCampoutCompletedCount + 1,
                })
              }
              className="fh-btn-tonal p-1.5"
            >
              <Plus className="h-3 w-3" />
            </button>
          </div>
        </div>
      </div>

      <div className="grid gap-2.5 sm:grid-cols-12 items-center">
        <button
          type="button"
          onClick={() =>
            patchNso({ parentOrientationHeld: !nso.parentOrientationHeld })
          }
          className={`sm:col-span-4 rounded-xl px-3 py-2 text-xs font-extrabold ${
            nso.parentOrientationHeld
              ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
              : 'bg-white/5 text-slate-300 border border-white/10'
          }`}
        >
          {nso.parentOrientationHeld
            ? '✓ Parent & HMSR Orientation Held'
            : 'Mark Parent Orientation Held'}
        </button>
        <input
          type="text"
          value={nso.troopGuideAsmMentor}
          placeholder="Adult ASM / First-Year Mentor Name"
          onChange={(e) => patchNso({ troopGuideAsmMentor: e.target.value })}
          className="sm:col-span-4 rounded-xl border border-white/10 bg-black/25 px-3 py-2 text-xs font-bold"
        />
        <input
          type="text"
          value={nso.hmsrFirstYearProgramNote}
          placeholder="HMSR first-year camper program / gear note..."
          onChange={(e) => patchNso({ hmsrFirstYearProgramNote: e.target.value })}
          className="sm:col-span-4 rounded-xl border border-white/10 bg-black/25 px-3 py-2 text-xs"
        />
      </div>
    </section>
  );
};

// ============================================================================
// 7. 2027 DIGITAL SAFEGUARDING, UNIT FUNDRAISING & FISCAL COMPLIANCE REFEREE
// ============================================================================

export const FiscalAndSafeguarding2027RefereeCard: React.FC<{
  onToast: (msg: string) => void;
}> = ({ onToast }) => {
  const [selectedId, setSelectedId] = useState<FiscalSafeguarding2027TopicId>(
    'unit-money-earning-and-accounts'
  );
  const ruling = useMemo(
    () => getFiscalSafeguarding2027Ruling(selectedId),
    [selectedId]
  );

  return (
    <section className="fieldhouse-card p-5 sm:p-6 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Committee &amp; SAFEguarding Quick Rulings • 2027 Standards
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <Scale className="h-4 w-4 text-amber-400" />
            Digital Two-Deep, Turning-18, Medical Forms &amp; Fiscal Referee
          </h3>
          <p className="text-xs mt-1" style={{ color: 'var(--fh-ink-muted)' }}>
            Instant unit-committee answers for Unit Money-Earning Applications, no-1-on-1 digital messaging, Scouts turning 18, AHMR Parts A/B/C, and venue Certificates of Insurance.
          </p>
        </div>

        <button
          type="button"
          onClick={async () => {
            await copyText(ruling.leaderShareText);
            onToast(`Copied policy guidance: ${ruling.shortTitle}`);
          }}
          className="fh-btn-tonal inline-flex items-center gap-1.5 rounded-xl px-3 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Ruling
        </button>
      </div>

      <div className="flex flex-wrap gap-2">
        {FISCAL_SAFEGUARDING_2027_RULINGS.map((item) => (
          <button
            key={item.id}
            type="button"
            onClick={() => setSelectedId(item.id)}
            className={`rounded-xl px-3 py-1.5 text-xs font-extrabold transition ${
              selectedId === item.id
                ? 'bg-amber-500 text-slate-950 shadow'
                : 'bg-white/5 text-slate-200 border border-white/10 hover:bg-white/10'
            }`}
          >
            {item.shortTitle}
          </button>
        ))}
      </div>

      <div className="fieldhouse-subcard p-4 space-y-2.5">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <span className="text-xs font-extrabold text-amber-300">
            {ruling.categoryLabel}
          </span>
          <span className="inline-flex items-center gap-1 rounded-full bg-emerald-500/20 border border-emerald-500/30 px-2.5 py-0.5 text-[10px] font-extrabold text-emerald-300">
            <Award className="h-3 w-3" />
            {ruling.verdictBadge}
          </span>
        </div>
        <p className="text-xs leading-relaxed font-semibold">{ruling.rulingSummary}</p>
        <p className="text-[11px] font-bold" style={{ color: 'var(--fh-ink-muted)' }}>
          Reference: {ruling.citation}
        </p>
      </div>
    </section>
  );
};
