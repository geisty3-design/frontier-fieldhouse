import React, { useMemo, useState } from 'react';
import {
  Award,
  CalendarCheck,
  ClipboardCopy,
  Compass,
  GraduationCap,
  MapPin,
  Minus,
  Plus,
  Radio,
  Truck,
} from 'lucide-react';
import {
  DistrictEventCommsAndGatePlan,
  FieldhouseState,
  Frontier44TriageNoteboard,
  Troop377EagleWorkdaySupport,
  Troop377TrailerSafetyReadiness,
  Wave9OperationsState,
  Wave9UnitAdultTrainingAndCadencePlan,
} from '../types';
import { MY_SIX_PORTFOLIO_SPECS } from '../utils/wave5FieldSuite';
import {
  buildDistrictEventGateBriefText,
  buildFrontier44TriageText,
  buildQuarterlyCadenceSummaryText,
  buildTroop377EagleSupportText,
  buildTroop377TrailerSafetyText,
  buildUnitAdultTrainingBrief,
  createEmptyUnitTrainingAndCadencePlan,
  evaluateDistrictEventCommsAndGate,
  evaluateFrontier44Triage,
  evaluatePortfolioAdultTraining,
  evaluateQuarterlyCommissionerCadence,
  evaluateTroop377EagleSupport,
  evaluateTroop377TrailerSafety,
  FRONTIER_44_UNIT_CODES,
  getTravelAndTrek2027Ruling,
  resolveWave9Operations,
  TRAVEL_AND_TREK_2027_RULINGS,
  TROOP_377_EAGLE_SUPPORT_LEADS,
} from '../utils/wave9FieldSuite';

async function copyText(text: string): Promise<void> {
  try {
    await navigator.clipboard?.writeText(text);
  } catch {
    // Clipboard fallback safely ignored
  }
}

// ============================================================================
// 1. ADULT POSITION-TRAINED (100% DIRECT-CONTACT) & SAFEGUARDING CURRENCY
// ============================================================================

export const UnitAdultTrainingAndSafeguardingCard: React.FC<{
  state: FieldhouseState;
  scopedUnitId?: string;
  onUpdateWave9: (updated: Wave9OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, scopedUnitId, onUpdateWave9, onToast }) => {
  const w9 = useMemo(() => resolveWave9Operations(state), [state]);
  const summary = useMemo(() => evaluatePortfolioAdultTraining(state), [state]);

  const visibleRows = useMemo(
    () =>
      scopedUnitId
        ? summary.rows.filter((r) => r.unitId === scopedUnitId)
        : summary.rows,
    [summary.rows, scopedUnitId]
  );

  const patchPlan = (
    unitId: string,
    patch: Partial<Wave9UnitAdultTrainingAndCadencePlan>
  ) => {
    const existing =
      w9.unitTrainingAndCadenceByUnit[unitId] ||
      createEmptyUnitTrainingAndCadencePlan(unitId);
    onUpdateWave9({
      ...w9,
      unitTrainingAndCadenceByUnit: {
        ...w9.unitTrainingAndCadenceByUnit,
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
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Adult Leader Training &amp; SAFEguarding
          </span>
          <h3 className="text-base font-extrabold text-white mt-0.5 flex items-center gap-2">
            <GraduationCap className="w-4 h-4 text-amber-400" />
            {scopedUnitId
              ? 'Position-Trained & SAFEguarding Currency'
              : '6-Unit Position-Trained & SAFEguarding Tracker'}
          </h3>
          <p className="text-xs text-slate-300 mt-0.5">
            Pairs each unit&apos;s my.scouting Training percentage with aggregate
            direct-contact leader training counts and SAFEguarding Youth currency
            (unit-safe coaching export only).
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          {!scopedUnitId && (
            <span className="px-2.5 py-1 rounded-full text-[11px] font-bold bg-emerald-950/80 text-emerald-300 border border-emerald-700/40">
              {summary.compactBadge}
            </span>
          )}
          <button
            type="button"
            onClick={async () => {
              await copyText(buildUnitAdultTrainingBrief(state, scopedUnitId));
              onToast('Copied Adult Training & SAFEguarding Brief');
            }}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-amber-500 hover:bg-amber-400 text-slate-950 text-xs font-extrabold transition"
          >
            <ClipboardCopy className="w-3.5 h-3.5" />
            Copy Training Brief
          </button>
        </div>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
        {visibleRows.map((row) => (
          <div
            key={row.unitId}
            className="rounded-xl bg-[#0b1812] border border-emerald-900/50 p-3.5 space-y-2.5"
          >
            <div className="flex items-center justify-between gap-2">
              <div className="flex items-center gap-2">
                <span className="text-sm font-extrabold text-white">
                  {row.badgeLabel}
                </span>
                <span className="text-[11px] font-bold px-2 py-0.5 rounded-md bg-emerald-950/90 text-slate-200 border border-emerald-800/50">
                  my.scouting: {row.trainingMetricLabel}
                </span>
              </div>
              <span
                className={`text-[10px] font-extrabold px-2 py-0.5 rounded-full ${
                  row.isFullyTrainedAndSafeguarded
                    ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
                    : row.untrainedDirectContactGap > 0
                      ? 'bg-amber-500/20 text-amber-300 border border-amber-500/40'
                      : 'bg-slate-800 text-slate-300'
                }`}
              >
                {row.isFullyTrainedAndSafeguarded
                  ? '100% Trained + YPT ✓'
                  : row.untrainedDirectContactGap > 0
                    ? `${row.untrainedDirectContactGap} Untrained Gap`
                    : 'Set Counts'}
              </span>
            </div>

            <div className="grid grid-cols-2 gap-2">
              <div className="flex items-center justify-between rounded-lg bg-[#13261d] border border-emerald-900/50 px-2.5 py-1.5">
                <span className="text-[11px] text-slate-300 font-semibold">
                  Direct-Contact
                </span>
                <div className="flex items-center gap-1">
                  <button
                    type="button"
                    aria-label={`Decrease direct-contact leaders for ${row.badgeLabel}`}
                    onClick={() =>
                      patchPlan(row.unitId, {
                        directContactLeadersCount: Math.max(
                          0,
                          row.plan.directContactLeadersCount - 1
                        ),
                      })
                    }
                    className="p-1 rounded bg-emerald-950 text-slate-200 hover:bg-emerald-900"
                  >
                    <Minus className="w-3 h-3" />
                  </button>
                  <span className="text-xs font-extrabold text-white min-w-[1.25rem] text-center">
                    {row.plan.directContactLeadersCount}
                  </span>
                  <button
                    type="button"
                    aria-label={`Increase direct-contact leaders for ${row.badgeLabel}`}
                    onClick={() =>
                      patchPlan(row.unitId, {
                        directContactLeadersCount:
                          row.plan.directContactLeadersCount + 1,
                      })
                    }
                    className="p-1 rounded bg-emerald-950 text-slate-200 hover:bg-emerald-900"
                  >
                    <Plus className="w-3 h-3" />
                  </button>
                </div>
              </div>

              <div className="flex items-center justify-between rounded-lg bg-[#13261d] border border-emerald-900/50 px-2.5 py-1.5">
                <span className="text-[11px] text-slate-300 font-semibold">
                  Trained
                </span>
                <div className="flex items-center gap-1">
                  <button
                    type="button"
                    aria-label={`Decrease trained leaders for ${row.badgeLabel}`}
                    onClick={() =>
                      patchPlan(row.unitId, {
                        positionTrainedLeadersCount: Math.max(
                          0,
                          row.plan.positionTrainedLeadersCount - 1
                        ),
                      })
                    }
                    className="p-1 rounded bg-emerald-950 text-slate-200 hover:bg-emerald-900"
                  >
                    <Minus className="w-3 h-3" />
                  </button>
                  <span className="text-xs font-extrabold text-emerald-300 min-w-[1.25rem] text-center">
                    {row.plan.positionTrainedLeadersCount}
                  </span>
                  <button
                    type="button"
                    aria-label={`Increase trained leaders for ${row.badgeLabel}`}
                    onClick={() =>
                      patchPlan(row.unitId, {
                        positionTrainedLeadersCount:
                          row.plan.positionTrainedLeadersCount + 1,
                      })
                    }
                    className="p-1 rounded bg-emerald-950 text-slate-200 hover:bg-emerald-900"
                  >
                    <Plus className="w-3 h-3" />
                  </button>
                </div>
              </div>
            </div>

            <button
              type="button"
              onClick={() =>
                patchPlan(row.unitId, {
                  allAdultsSafeguardingCurrent:
                    !row.plan.allAdultsSafeguardingCurrent,
                })
              }
              className={`w-full px-2.5 py-1.5 rounded-lg text-xs font-bold border transition text-left ${
                row.plan.allAdultsSafeguardingCurrent
                  ? 'bg-emerald-500/20 text-emerald-200 border-emerald-500/40'
                  : 'bg-[#13261d] text-slate-300 border-emerald-900/50 hover:border-emerald-700'
              }`}
            >
              {row.plan.allAdultsSafeguardingCurrent
                ? '✓ All Registered Adults Current on SAFEguarding / YPT'
                : '○ Verify All Registered Adults Current on SAFEguarding / YPT'}
            </button>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
              <input
                type="text"
                value={row.plan.unitTrainingChairAdult}
                onChange={(e) =>
                  patchPlan(row.unitId, {
                    unitTrainingChairAdult: e.target.value,
                  })
                }
                placeholder="Unit Training Chair (adult)"
                className="px-2.5 py-1.5 rounded-lg bg-[#13261d] border border-emerald-900/60 text-xs text-white placeholder:text-slate-400"
              />
              <input
                type="text"
                value={row.plan.nextTrainingTargetNote}
                onChange={(e) =>
                  patchPlan(row.unitId, {
                    nextTrainingTargetNote: e.target.value,
                  })
                }
                placeholder="Next course (BALOO / IOLS / modules)"
                className="px-2.5 py-1.5 rounded-lg bg-[#13261d] border border-emerald-900/60 text-xs text-white placeholder:text-slate-400"
              />
            </div>
          </div>
        ))}
      </div>
    </section>
  );
};

// ============================================================================
// 2. COMMISSIONER QUARTERLY SERVICE CADENCE (Q1–Q4 CHECKPOINTS ACROSS 6 UNITS)
// ============================================================================

export const QuarterlyCommissionerCadenceCard: React.FC<{
  state: FieldhouseState;
  onUpdateWave9: (updated: Wave9OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateWave9, onToast }) => {
  const w9 = useMemo(() => resolveWave9Operations(state), [state]);
  const summary = useMemo(
    () => evaluateQuarterlyCommissionerCadence(state),
    [state]
  );

  const toggleQuarter = (
    unitId: string,
    field:
      | 'q1AssessmentLogged'
      | 'q2SummerProgramCheck'
      | 'q3FallJoinBudgetCheck'
      | 'q4RenewalKey3Check'
  ) => {
    const existing =
      w9.unitTrainingAndCadenceByUnit[unitId] ||
      createEmptyUnitTrainingAndCadencePlan(unitId);
    onUpdateWave9({
      ...w9,
      unitTrainingAndCadenceByUnit: {
        ...w9.unitTrainingAndCadenceByUnit,
        [unitId]: {
          ...existing,
          [field]: !existing[field],
          unitId,
        },
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Annual Service Rhythm
          </span>
          <h3 className="text-base font-extrabold text-white mt-0.5 flex items-center gap-2">
            <CalendarCheck className="w-4 h-4 text-amber-400" />
            Quarterly Commissioner Cadence (Q1–Q4 Checkpoints)
          </h3>
          <p className="text-xs text-slate-300 mt-0.5">
            Track seasonal Unit Service Plan touchpoints across all 6 Frontier
            units for Commissioner Award of Excellence &amp; Arrowhead Honor
            progress.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <span className="px-2.5 py-1 rounded-full text-[11px] font-bold bg-emerald-950/80 text-emerald-300 border border-emerald-700/40">
            {summary.compactBadge}
          </span>
          <button
            type="button"
            onClick={async () => {
              await copyText(buildQuarterlyCadenceSummaryText(state));
              onToast('Copied Quarterly Service Cadence Summary for Andy Rimby');
            }}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-amber-500 hover:bg-amber-400 text-slate-950 text-xs font-extrabold transition"
          >
            <ClipboardCopy className="w-3.5 h-3.5" />
            Copy Quarterly Summary
          </button>
        </div>
      </div>

      <div className="space-y-2">
        {MY_SIX_PORTFOLIO_SPECS.map((spec) => {
          const p =
            w9.unitTrainingAndCadenceByUnit[spec.unitId] ||
            createEmptyUnitTrainingAndCadencePlan(spec.unitId);
          return (
            <div
              key={spec.unitId}
              className="rounded-xl bg-[#0b1812] border border-emerald-900/50 p-3 flex flex-wrap items-center justify-between gap-2.5"
            >
              <span className="text-xs font-extrabold text-white min-w-[6.5rem]">
                {spec.badgeLabel}
              </span>
              <div className="grid grid-cols-2 sm:grid-cols-4 gap-1.5 flex-1">
                {(
                  [
                    ['q1AssessmentLogged', 'Q1 Assessment'],
                    ['q2SummerProgramCheck', 'Q2 Summer Plan'],
                    ['q3FallJoinBudgetCheck', 'Q3 Fall Join/Budget'],
                    ['q4RenewalKey3Check', 'Q4 Renewal/Key 3'],
                  ] as const
                ).map(([field, label]) => {
                  const active = p[field];
                  return (
                    <button
                      key={field}
                      type="button"
                      onClick={() => toggleQuarter(spec.unitId, field)}
                      className={`px-2.5 py-1.5 rounded-lg text-[11px] font-bold border transition ${
                        active
                          ? 'bg-emerald-500/20 text-emerald-200 border-emerald-500/40'
                          : 'bg-[#13261d] text-slate-300 border-emerald-900/50 hover:border-emerald-700'
                      }`}
                    >
                      {active ? `✓ ${label}` : `○ ${label}`}
                    </button>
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
// 3. FRONTIER 44-UNIT DISTRICT TRIAGE & UC RECRUITING NOTEBOARD
// ============================================================================

export const Frontier44DistrictTriageCard: React.FC<{
  state: FieldhouseState;
  onUpdateWave9: (updated: Wave9OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateWave9, onToast }) => {
  const w9 = useMemo(() => resolveWave9Operations(state), [state]);
  const ev = useMemo(() => evaluateFrontier44Triage(state), [state]);
  const triage = w9.frontier44Triage;

  const patchTriage = (patch: Partial<Frontier44TriageNoteboard>) => {
    onUpdateWave9({
      ...w9,
      frontier44Triage: {
        ...triage,
        ...patch,
      },
    });
  };

  const togglePriorityCode = (code: string) => {
    const exists = triage.priorityUnitCodes.includes(code);
    const nextCodes = exists
      ? triage.priorityUnitCodes.filter((c) => c !== code)
      : [...triage.priorityUnitCodes, code];
    patchTriage({ priorityUnitCodes: nextCodes });
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Frontier District (05) Staff Coverage
          </span>
          <h3 className="text-base font-extrabold text-white mt-0.5 flex items-center gap-2">
            <MapPin className="w-4 h-4 text-amber-400" />
            44-Unit District Triage &amp; Commissioner Recruiting Noteboard
          </h3>
          <p className="text-xs text-slate-300 mt-0.5">
            Flag high-priority Frontier Packs or Troops needing Key-3 follow-up
            and track Unit Commissioner recruiting targets with Andy Rimby &amp;
            Abby Wertman.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <span className="px-2.5 py-1 rounded-full text-[11px] font-bold bg-emerald-950/80 text-emerald-300 border border-emerald-700/40">
            {ev.compactBadge}
          </span>
          <button
            type="button"
            onClick={async () => {
              await copyText(buildFrontier44TriageText(state));
              onToast('Copied Frontier 44-Unit Triage Brief');
            }}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-amber-500 hover:bg-amber-400 text-slate-950 text-xs font-extrabold transition"
          >
            <ClipboardCopy className="w-3.5 h-3.5" />
            Copy District Triage
          </button>
        </div>
      </div>

      <div className="rounded-xl bg-[#0b1812] border border-emerald-900/50 p-3.5 space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <span className="text-xs font-bold text-slate-200">
            Tap any of the 44 Frontier Units to flag for District Commissioner
            priority review:
          </span>
          <div className="flex items-center gap-2">
            <span className="text-xs text-slate-300 font-semibold">
              Prospective UC Recruits:
            </span>
            <button
              type="button"
              onClick={() =>
                patchTriage({
                  openCommissionerRecruitsCount: Math.max(
                    0,
                    triage.openCommissionerRecruitsCount - 1
                  ),
                })
              }
              className="p-1 rounded bg-emerald-950 text-slate-200 hover:bg-emerald-900"
            >
              <Minus className="w-3 h-3" />
            </button>
            <span className="text-xs font-extrabold text-amber-300 min-w-[1.25rem] text-center">
              {triage.openCommissionerRecruitsCount}
            </span>
            <button
              type="button"
              onClick={() =>
                patchTriage({
                  openCommissionerRecruitsCount:
                    triage.openCommissionerRecruitsCount + 1,
                })
              }
              className="p-1 rounded bg-emerald-950 text-slate-200 hover:bg-emerald-900"
            >
              <Plus className="w-3 h-3" />
            </button>
          </div>
        </div>

        <div className="flex flex-wrap gap-1.5">
          {FRONTIER_44_UNIT_CODES.map((code) => {
            const flagged = triage.priorityUnitCodes.includes(code);
            return (
              <button
                key={code}
                type="button"
                onClick={() => togglePriorityCode(code)}
                className={`px-2 py-1 rounded-lg text-[11px] font-bold border transition ${
                  flagged
                    ? 'bg-amber-500 text-slate-950 border-amber-400 font-extrabold'
                    : 'bg-[#13261d] text-slate-300 border-emerald-900/50 hover:border-emerald-700'
                }`}
              >
                {code}
              </button>
            );
          })}
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-2.5">
          <input
            type="text"
            value={triage.districtMembershipRallyNote}
            onChange={(e) =>
              patchTriage({ districtMembershipRallyNote: e.target.value })
            }
            placeholder="District membership / unit rally note"
            className="px-3 py-2 rounded-lg bg-[#13261d] border border-emerald-900/60 text-xs text-white placeholder:text-slate-400"
          />
          <input
            type="text"
            value={triage.nextDistrictKey3BriefNote}
            onChange={(e) =>
              patchTriage({ nextDistrictKey3BriefNote: e.target.value })
            }
            placeholder="Next District Key-3 agenda note (Andy & Abby)"
            className="px-3 py-2 rounded-lg bg-[#13261d] border border-emerald-900/60 text-xs text-white placeholder:text-slate-400"
          />
        </div>
      </div>
    </section>
  );
};

// ============================================================================
// 4. DISTRICT EVENT HQ GATE CHECK-IN, RADIO COMMS & LOST-PERSON PROTOCOL
// ============================================================================

export const DistrictEventGateAndCommsCard: React.FC<{
  state: FieldhouseState;
  onUpdateWave9: (updated: Wave9OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateWave9, onToast }) => {
  const w9 = useMemo(() => resolveWave9Operations(state), [state]);
  const ev = useMemo(() => evaluateDistrictEventCommsAndGate(state), [state]);
  const gate = w9.districtEventCommsAndGate;

  const patchGate = (patch: Partial<DistrictEventCommsAndGatePlan>) => {
    onUpdateWave9({
      ...w9,
      districtEventCommsAndGate: {
        ...gate,
        ...patch,
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Event Command Post &amp; Comms
          </span>
          <h3 className="text-base font-extrabold text-white mt-0.5 flex items-center gap-2">
            <Radio className="w-4 h-4 text-amber-400" />
            HQ Gate Check-In, Radio Channel &amp; Lost-Person Protocol
          </h3>
          <p className="text-xs text-slate-300 mt-0.5">
            Track aggregate unit check-in / LNT check-out counts, staff
            FRS/GMRS channel plan, dead-zone runner backup, and missing-buddy
            protocol briefing.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <span className="px-2.5 py-1 rounded-full text-[11px] font-bold bg-emerald-950/80 text-emerald-300 border border-emerald-700/40">
            {ev.compactBadge}
          </span>
          <button
            type="button"
            onClick={async () => {
              await copyText(buildDistrictEventGateBriefText(state));
              onToast('Copied Event HQ Gate & Radio Protocol Brief');
            }}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-amber-500 hover:bg-amber-400 text-slate-950 text-xs font-extrabold transition"
          >
            <ClipboardCopy className="w-3.5 h-3.5" />
            Copy HQ Comms Brief
          </button>
        </div>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
        <div className="rounded-xl bg-[#0b1812] border border-emerald-900/50 p-3 flex items-center justify-between">
          <span className="text-xs font-bold text-slate-200">
            Units Checked In
          </span>
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={() =>
                patchGate({
                  unitsCheckedInCount: Math.max(0, gate.unitsCheckedInCount - 1),
                })
              }
              className="p-1 rounded bg-emerald-950 text-slate-200 hover:bg-emerald-900"
            >
              <Minus className="w-3.5 h-3.5" />
            </button>
            <span className="text-sm font-extrabold text-white min-w-[1.5rem] text-center">
              {gate.unitsCheckedInCount}
            </span>
            <button
              type="button"
              onClick={() =>
                patchGate({ unitsCheckedInCount: gate.unitsCheckedInCount + 1 })
              }
              className="p-1 rounded bg-emerald-950 text-slate-200 hover:bg-emerald-900"
            >
              <Plus className="w-3.5 h-3.5" />
            </button>
          </div>
        </div>

        <div className="rounded-xl bg-[#0b1812] border border-emerald-900/50 p-3 flex items-center justify-between">
          <span className="text-xs font-bold text-slate-200">
            Checked Out Clean
          </span>
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={() =>
                patchGate({
                  unitsCheckedOutCleanCount: Math.max(
                    0,
                    gate.unitsCheckedOutCleanCount - 1
                  ),
                })
              }
              className="p-1 rounded bg-emerald-950 text-slate-200 hover:bg-emerald-900"
            >
              <Minus className="w-3.5 h-3.5" />
            </button>
            <span className="text-sm font-extrabold text-emerald-300 min-w-[1.5rem] text-center">
              {gate.unitsCheckedOutCleanCount}
            </span>
            <button
              type="button"
              onClick={() =>
                patchGate({
                  unitsCheckedOutCleanCount: gate.unitsCheckedOutCleanCount + 1,
                })
              }
              className="p-1 rounded bg-emerald-950 text-slate-200 hover:bg-emerald-900"
            >
              <Plus className="w-3.5 h-3.5" />
            </button>
          </div>
        </div>

        <div className="rounded-xl bg-[#0b1812] border border-emerald-900/50 p-3 flex items-center justify-between">
          <span className="text-xs font-bold text-slate-300">
            Still On Course
          </span>
          <span className="text-sm font-extrabold text-amber-300">
            {ev.unitsStillOnCourse}
          </span>
        </div>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
        <input
          type="text"
          value={gate.checkInTableOpenTime}
          onChange={(e) => patchGate({ checkInTableOpenTime: e.target.value })}
          placeholder="HQ check-in open time (e.g., 7:30 AM)"
          className="px-3 py-2 rounded-lg bg-[#0b1812] border border-emerald-900/60 text-xs text-white placeholder:text-slate-400"
        />
        <input
          type="text"
          value={gate.gateRegistrarAdult}
          onChange={(e) => patchGate({ gateRegistrarAdult: e.target.value })}
          placeholder="HQ Gate Registrar (adult lead)"
          className="px-3 py-2 rounded-lg bg-[#0b1812] border border-emerald-900/60 text-xs text-white placeholder:text-slate-400"
        />
        <input
          type="text"
          value={gate.primaryFrsGmrsChannelNote}
          onChange={(e) =>
            patchGate({ primaryFrsGmrsChannelNote: e.target.value })
          }
          placeholder="Primary FRS/GMRS channel (e.g., Ch 5 / Tone 0)"
          className="px-3 py-2 rounded-lg bg-[#0b1812] border border-emerald-900/60 text-xs text-white placeholder:text-slate-400"
        />
        <input
          type="text"
          value={gate.cellDeadZoneBackupNote}
          onChange={(e) =>
            patchGate({ cellDeadZoneBackupNote: e.target.value })
          }
          placeholder="Cell dead-zone runner / HQ cabin backup plan"
          className="px-3 py-2 rounded-lg bg-[#0b1812] border border-emerald-900/60 text-xs text-white placeholder:text-slate-400"
        />
      </div>

      <button
        type="button"
        onClick={() =>
          patchGate({
            lostPersonProtocolBriefedToStaff:
              !gate.lostPersonProtocolBriefedToStaff,
          })
        }
        className={`w-full px-3 py-2 rounded-xl text-xs font-bold border transition text-left ${
          gate.lostPersonProtocolBriefedToStaff
            ? 'bg-emerald-500/20 text-emerald-200 border-emerald-500/40'
            : 'bg-[#0b1812] text-slate-300 border-emerald-900/50 hover:border-emerald-700'
        }`}
      >
        {gate.lostPersonProtocolBriefedToStaff
          ? '✓ Lost-Participant & Missing-Buddy Stop-Course Protocol Briefed to Station Mayors'
          : '○ Brief Lost-Participant & Missing-Buddy Stop-Course Protocol Before Opening Course'}
      </button>
    </section>
  );
};

// ============================================================================
// 5. TROOP 377F EQUIPMENT TRAILER, HITCH & ANNUAL INSPECTION READINESS
// ============================================================================

export const Troop377TrailerSafetyCard: React.FC<{
  state: FieldhouseState;
  onUpdateWave9: (updated: Wave9OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateWave9, onToast }) => {
  const w9 = useMemo(() => resolveWave9Operations(state), [state]);
  const ev = useMemo(() => evaluateTroop377TrailerSafety(state), [state]);
  const trailer = w9.troop377TrailerSafety;

  const patchTrailer = (patch: Partial<Troop377TrailerSafetyReadiness>) => {
    onUpdateWave9({
      ...w9,
      troop377TrailerSafety: {
        ...trailer,
        ...patch,
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Troop 377F Quartermaster &amp; Transport
          </span>
          <h3 className="text-base font-extrabold text-white mt-0.5 flex items-center gap-2">
            <Truck className="w-4 h-4 text-amber-400" />
            Equipment Trailer, Hitch &amp; Inspection Readiness
          </h3>
          <p className="text-xs text-slate-300 mt-0.5">
            Verify PA inspection/registration, tire PSI &amp; spare, brake/turn
            lights &amp; crossed safety chains, and approved adult tow drivers
            before pullout.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <span
            className={`px-2.5 py-1 rounded-full text-[11px] font-bold border ${
              ev.isRoadReady
                ? 'bg-emerald-500/20 text-emerald-300 border-emerald-500/40'
                : 'bg-emerald-950/80 text-amber-300 border-amber-700/40'
            }`}
          >
            {ev.compactBadge}
          </span>
          <button
            type="button"
            onClick={async () => {
              await copyText(buildTroop377TrailerSafetyText(state));
              onToast('Copied Troop 377F Trailer Pre-Trip Checklist');
            }}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-amber-500 hover:bg-amber-400 text-slate-950 text-xs font-extrabold transition"
          >
            <ClipboardCopy className="w-3.5 h-3.5" />
            Copy Pre-Trip Check
          </button>
        </div>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
        {(
          [
            [
              'registrationAndPlateCurrent',
              'Registration Card & License Plate Current',
            ],
            [
              'tiresBearingsAndSpareVerified',
              'Tire PSI, Bearings, Jack & Spare Verified',
            ],
            [
              'lightsBreakawayAndChainsChecked',
              'Brake/Turn Lights & Crossed Chains Checked',
            ],
            [
              'fireExtinguisherAndFirstAidInTrailer',
              'Extinguisher, Wheel Chocks & First Aid Aboard',
            ],
          ] as const
        ).map(([field, label]) => {
          const checked = trailer[field];
          return (
            <button
              key={field}
              type="button"
              onClick={() => patchTrailer({ [field]: !checked })}
              className={`px-3 py-2 rounded-xl text-xs font-bold border transition text-left ${
                checked
                  ? 'bg-emerald-500/20 text-emerald-200 border-emerald-500/40'
                  : 'bg-[#0b1812] text-slate-300 border-emerald-900/50 hover:border-emerald-700'
              }`}
            >
              {checked ? `✓ ${label}` : `○ ${label}`}
            </button>
          );
        })}
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
        <input
          type="text"
          value={trailer.paInspectionExpirationMonth}
          onChange={(e) =>
            patchTrailer({ paInspectionExpirationMonth: e.target.value })
          }
          placeholder="PA sticker / reg expiration"
          className="px-3 py-2 rounded-lg bg-[#0b1812] border border-emerald-900/60 text-xs text-white placeholder:text-slate-400"
        />
        <input
          type="text"
          value={trailer.approvedTowDriversNote}
          onChange={(e) =>
            patchTrailer({ approvedTowDriversNote: e.target.value })
          }
          placeholder="Approved adult tow drivers"
          className="px-3 py-2 rounded-lg bg-[#0b1812] border border-emerald-900/60 text-xs text-white placeholder:text-slate-400"
        />
        <input
          type="text"
          value={trailer.trailerStorageLocationNote}
          onChange={(e) =>
            patchTrailer({ trailerStorageLocationNote: e.target.value })
          }
          placeholder="Storage spot / hitch lock note"
          className="px-3 py-2 rounded-lg bg-[#0b1812] border border-emerald-900/60 text-xs text-white placeholder:text-slate-400"
        />
      </div>
    </section>
  );
};

// ============================================================================
// 6. TROOP 377F EAGLE SERVICE WORKDAY COMMITTEE & TOOL-SAFETY SUPPORT
// ============================================================================

export const Troop377EagleWorkdaySupportCard: React.FC<{
  state: FieldhouseState;
  onUpdateWave9: (updated: Wave9OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateWave9, onToast }) => {
  const w9 = useMemo(() => resolveWave9Operations(state), [state]);
  const ev = useMemo(() => evaluateTroop377EagleSupport(state), [state]);
  const eagle = w9.troop377EagleSupport;

  const patchEagle = (patch: Partial<Troop377EagleWorkdaySupport>) => {
    onUpdateWave9({
      ...w9,
      troop377EagleSupport: {
        ...eagle,
        ...patch,
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Troop 377F Life-to-Eagle Adult Support
          </span>
          <h3 className="text-base font-extrabold text-white mt-0.5 flex items-center gap-2">
            <Award className="w-4 h-4 text-amber-400" />
            Eagle Service Workday Committee &amp; Tool-Safety Support
          </h3>
          <p className="text-xs text-slate-300 mt-0.5">
            Coordinate aggregate committee proposal reviews, two-deep adult
            workday supervision, and GTSS age-graded tool rules (aggregate
            project counts only — zero youth PII).
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <span className="px-2.5 py-1 rounded-full text-[11px] font-bold bg-emerald-950/80 text-emerald-300 border border-emerald-700/40">
            {ev.compactBadge}
          </span>
          <button
            type="button"
            onClick={async () => {
              await copyText(buildTroop377EagleSupportText(state));
              onToast('Copied Troop 377F Eagle Workday Support Summary');
            }}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-amber-500 hover:bg-amber-400 text-slate-950 text-xs font-extrabold transition"
          >
            <ClipboardCopy className="w-3.5 h-3.5" />
            Copy Eagle Support
          </button>
        </div>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
        <div className="rounded-xl bg-[#0b1812] border border-emerald-900/50 p-3 flex items-center justify-between">
          <span className="text-xs font-bold text-slate-200">
            Active Eagle Workdays
          </span>
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={() =>
                patchEagle({
                  activeEagleWorkdaysCount: Math.max(
                    0,
                    eagle.activeEagleWorkdaysCount - 1
                  ),
                })
              }
              className="p-1 rounded bg-emerald-950 text-slate-200 hover:bg-emerald-900"
            >
              <Minus className="w-3.5 h-3.5" />
            </button>
            <span className="text-sm font-extrabold text-white min-w-[1.5rem] text-center">
              {eagle.activeEagleWorkdaysCount}
            </span>
            <button
              type="button"
              onClick={() =>
                patchEagle({
                  activeEagleWorkdaysCount: eagle.activeEagleWorkdaysCount + 1,
                })
              }
              className="p-1 rounded bg-emerald-950 text-slate-200 hover:bg-emerald-900"
            >
              <Plus className="w-3.5 h-3.5" />
            </button>
          </div>
        </div>

        <div className="rounded-xl bg-[#0b1812] border border-emerald-900/50 p-3 flex items-center justify-between">
          <span className="text-xs font-bold text-slate-200">
            Committee Proposal Reviews
          </span>
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={() =>
                patchEagle({
                  committeeProposalReviewsCount: Math.max(
                    0,
                    eagle.committeeProposalReviewsCount - 1
                  ),
                })
              }
              className="p-1 rounded bg-emerald-950 text-slate-200 hover:bg-emerald-900"
            >
              <Minus className="w-3.5 h-3.5" />
            </button>
            <span className="text-sm font-extrabold text-emerald-300 min-w-[1.5rem] text-center">
              {eagle.committeeProposalReviewsCount}
            </span>
            <button
              type="button"
              onClick={() =>
                patchEagle({
                  committeeProposalReviewsCount:
                    eagle.committeeProposalReviewsCount + 1,
                })
              }
              className="p-1 rounded bg-emerald-950 text-slate-200 hover:bg-emerald-900"
            >
              <Plus className="w-3.5 h-3.5" />
            </button>
          </div>
        </div>
      </div>

      <div className="flex flex-wrap items-center gap-1.5">
        <span className="text-[11px] font-bold text-slate-300 mr-1">
          Adult Support Lead:
        </span>
        {TROOP_377_EAGLE_SUPPORT_LEADS.map((lead) => {
          const active = eagle.eagleAdvisorAdultLead === lead;
          return (
            <button
              key={lead}
              type="button"
              onClick={() => patchEagle({ eagleAdvisorAdultLead: lead })}
              className={`px-2.5 py-1 rounded-full text-[11px] font-bold border transition ${
                active
                  ? 'bg-amber-500 text-slate-950 border-amber-400 font-extrabold'
                  : 'bg-[#0b1812] text-slate-300 border-emerald-900/50 hover:border-emerald-700'
              }`}
            >
              {lead}
            </button>
          );
        })}
      </div>

      <div className="space-y-2">
        {(
          [
            [
              'fundraisingAppRulesBriefed',
              'Eagle Project Fundraising Application Rules Briefed (GTA 9.0.2.10)',
            ],
            [
              'toolSafetyAdultSupervisorAssigned',
              'Two-Deep Adult Coverage & Age-Graded Power Tool Supervisor Assigned',
            ],
            [
              'beneficiarySignoffReminderShared',
              'Beneficiary & Unit Leader Final Sign-Off Sequence Reviewed',
            ],
          ] as const
        ).map(([field, label]) => {
          const checked = eagle[field];
          return (
            <button
              key={field}
              type="button"
              onClick={() => patchEagle({ [field]: !checked })}
              className={`w-full px-3 py-2 rounded-xl text-xs font-bold border transition text-left ${
                checked
                  ? 'bg-emerald-500/20 text-emerald-200 border-emerald-500/40'
                  : 'bg-[#0b1812] text-slate-300 border-emerald-900/50 hover:border-emerald-700'
              }`}
            >
              {checked ? `✓ ${label}` : `○ ${label}`}
            </button>
          );
        })}
      </div>
    </section>
  );
};

// ============================================================================
// 7. 2027 TRANSPORTATION, PARADE FLOATS, WFA, WINTER & INCIDENT REFEREE
// ============================================================================

export const TravelAndTrek2027RefereeCard: React.FC<{
  onToast: (msg: string) => void;
}> = ({ onToast }) => {
  const [selectedId, setSelectedId] = useState<string>(
    TRAVEL_AND_TREK_2027_RULINGS[0].id
  );
  const ruling = useMemo(
    () => getTravelAndTrek2027Ruling(selectedId),
    [selectedId]
  );

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            GTSS Travel, Backcountry &amp; Incident Rules
          </span>
          <h3 className="text-base font-extrabold text-white mt-0.5 flex items-center gap-2">
            <Compass className="w-4 h-4 text-amber-400" />
            2027 Transportation, Parade Floats, WFA, Winter &amp; Incident Referee
          </h3>
          <p className="text-xs text-slate-300 mt-0.5">
            Instant offline rulings for motor vehicles &amp; driving hours,
            parade floats, Wilderness First Aid, winter camping, and PA /
            council incident escalation.
          </p>
        </div>

        <button
          type="button"
          onClick={async () => {
            await copyText(`${ruling.leaderShareText} (${ruling.citation})`);
            onToast(`Copied ${ruling.shortTitle} ruling`);
          }}
          className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-amber-500 hover:bg-amber-400 text-slate-950 text-xs font-extrabold transition"
        >
          <ClipboardCopy className="w-3.5 h-3.5" />
          Copy Ruling
        </button>
      </div>

      <div className="flex flex-wrap gap-1.5">
        {TRAVEL_AND_TREK_2027_RULINGS.map((item) => {
          const active = item.id === ruling.id;
          return (
            <button
              key={item.id}
              type="button"
              onClick={() => setSelectedId(item.id)}
              className={`px-3 py-1.5 rounded-xl text-xs font-bold border transition ${
                active
                  ? 'bg-amber-500 text-slate-950 border-amber-400 font-extrabold'
                  : 'bg-[#0b1812] text-slate-300 border-emerald-900/60 hover:border-emerald-700'
              }`}
            >
              {item.shortTitle}
            </button>
          );
        })}
      </div>

      <div className="rounded-xl bg-[#0b1812] border border-emerald-800/60 p-4 space-y-2">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <span className="text-[11px] font-bold uppercase tracking-wider text-emerald-300">
            {ruling.categoryLabel}
          </span>
          <span className="px-2.5 py-0.5 rounded-full text-[11px] font-extrabold bg-amber-500/20 text-amber-300 border border-amber-500/40">
            {ruling.verdictBadge}
          </span>
        </div>
        <p className="text-xs text-slate-100 leading-relaxed">
          {ruling.rulingSummary}
        </p>
        <p className="text-[11px] text-slate-400 font-semibold">
          Citation: {ruling.citation}
        </p>
      </div>
    </section>
  );
};
