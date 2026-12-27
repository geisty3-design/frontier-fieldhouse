import React, { useMemo, useState } from 'react';
import {
  Award,
  Backpack,
  Calculator,
  CheckCircle2,
  ClipboardCopy,
  DollarSign,
  Download,
  FileText,
  Flame,
  GraduationCap,
  Minus,
  Plus,
  ShieldAlert,
  ShieldCheck,
  Tent,
  Trash2,
  Users,
} from 'lucide-react';
import {
  DistrictEventDutyRole,
  DistrictEventStaffAssignment,
  FieldhouseState,
  Key3SuccessionStatus,
  UnitRenewalBillingMode,
  Wave5OperationsState,
  Wave5UnitSuccessionAndBudgetPlan,
} from '../types';
import {
  buildFeb2028BudgetCoachingSheetText,
  buildKey3SuccessionCoachingBrief,
  buildRoundtableTakeHomePacketHtml,
  buildRoundtableTakeHomePacketText,
  buildTroop377PostOutingQmReportText,
  buildTroop377TreasurerSettlementText,
  CAMPING_2027_MATRIX_RULINGS,
  Camping2027MatrixTopicId,
  createEmptyUnitSuccessionAndBudgetPlan,
  DISTRICT_EVENT_DUTY_ROLES,
  evaluateDistrictEventStaffSafety,
  evaluatePortfolioBudgetAndRenewalReadiness,
  evaluatePortfolioKey3Succession,
  evaluateTroop377FundraiserSettlement,
  evaluateTroop377PostOutingGearAudit,
  formatDistrictEventStaffRosterText,
  getCamping2027MatrixRuling,
  resolveWave5Operations,
} from '../utils/wave5FieldSuite';

async function copyText(text: string): Promise<void> {
  try {
    await navigator.clipboard?.writeText(text);
  } catch {
    // Clipboard fallback safely ignored
  }
}

function downloadHtmlFile(filename: string, html: string): void {
  const blob = new Blob([html], { type: 'text/html;charset=utf-8' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  setTimeout(() => URL.revokeObjectURL(url), 1500);
}

const SUCCESSION_OPTIONS: readonly Key3SuccessionStatus[] = [
  'Unset',
  'Recruiting',
  'Apprentice',
  'Solid',
];

const BILLING_MODE_OPTIONS: readonly UnitRenewalBillingMode[] = [
  'Unset',
  'Family-Pay',
  'Unit-Pay',
  'Hybrid',
];

// ============================================================================
// 1. KEY-3 LEADERSHIP SUCCESSION & IOLS / BALOO TRAINING PLANNER
// ============================================================================

export const Key3SuccessionAndTrainingCard: React.FC<{
  state: FieldhouseState;
  scopedUnitId?: string;
  onUpdateWave5: (updated: Wave5OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, scopedUnitId, onUpdateWave5, onToast }) => {
  const w5 = useMemo(() => resolveWave5Operations(state), [state]);
  const summary = useMemo(() => evaluatePortfolioKey3Succession(state), [state]);

  const visibleRows = useMemo(
    () =>
      scopedUnitId
        ? summary.rows.filter((r) => r.unitId === scopedUnitId)
        : summary.rows,
    [summary.rows, scopedUnitId]
  );

  const patchUnitPlan = (
    unitId: string,
    patch: Partial<Wave5UnitSuccessionAndBudgetPlan>
  ) => {
    const existing =
      w5.unitPlansByUnit[unitId] || createEmptyUnitSuccessionAndBudgetPlan(unitId);
    onUpdateWave5({
      ...w5,
      unitPlansByUnit: {
        ...w5.unitPlansByUnit,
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
            Unit Leadership Continuity &amp; Outdoor Training
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <GraduationCap className="h-4 w-4 text-emerald-400" />
            Key-3 Succession &amp; Spring BALOO / IOLS Planner
          </h3>
          <p className="text-xs mt-1" style={{ color: 'var(--fh-ink-muted)' }}>
            Tracks filled Key-3 chairs, adult apprentice depth, and Spring outdoor leader training candidates (adults only • confidential notes never exported).
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          {!scopedUnitId && (
            <span className="rounded-full bg-emerald-500/15 border border-emerald-500/30 px-3 py-1 text-xs font-extrabold text-emerald-300">
              {summary.compactBadge} • {summary.totalSpringOutdoorCourseCandidates} Spring Trainees
            </span>
          )}
          <button
            type="button"
            onClick={async () => {
              const brief = buildKey3SuccessionCoachingBrief(state, scopedUnitId);
              await copyText(brief);
              onToast(
                scopedUnitId
                  ? 'Copied unit Key-3 continuity & training check-in'
                  : 'Copied 6-unit Key-3 succession & training brief'
              );
            }}
            className="fh-btn-tonal inline-flex items-center gap-1.5 rounded-xl px-3 py-2 text-xs font-extrabold"
          >
            <ClipboardCopy className="h-3.5 w-3.5" />
            Copy Training Brief
          </button>
        </div>
      </div>

      <div className="grid gap-3 md:grid-cols-2">
        {visibleRows.map((row) => {
          const key3Complete = row.filledKey3Count === 3;
          return (
            <div key={row.unitId} className="fieldhouse-subcard p-3.5 space-y-2.5">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div className="flex items-center gap-2">
                  <span className="text-xs font-extrabold">{row.badgeLabel}</span>
                  <span
                    className={`rounded-full px-2 py-0.5 text-[10px] font-extrabold ${
                      key3Complete
                        ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/30'
                        : 'bg-amber-500/20 text-amber-300 border border-amber-500/30'
                    }`}
                  >
                    Key-3 {row.filledKey3Count}/3
                  </span>
                </div>
                <span className="text-[11px] font-bold" style={{ color: 'var(--fh-ink-muted)' }}>
                  Trained: {row.officialTrainingPctLabel}
                </span>
              </div>

              <div className="flex flex-wrap gap-1.5 text-[10px] font-bold">
                <span
                  className={`rounded-lg px-2 py-0.5 ${
                    row.hasTopUnitLeader
                      ? 'bg-emerald-500/15 text-emerald-300'
                      : 'bg-rose-500/15 text-rose-300'
                  }`}
                >
                  {row.program === 'Pack' ? 'Cubmaster' : 'Scoutmaster'}{' '}
                  {row.hasTopUnitLeader ? '✓' : 'Open'}
                </span>
                <span
                  className={`rounded-lg px-2 py-0.5 ${
                    row.hasCommitteeChair
                      ? 'bg-emerald-500/15 text-emerald-300'
                      : 'bg-rose-500/15 text-rose-300'
                  }`}
                >
                  CC {row.hasCommitteeChair ? '✓' : 'Open'}
                </span>
                <span
                  className={`rounded-lg px-2 py-0.5 ${
                    row.hasCor
                      ? 'bg-emerald-500/15 text-emerald-300'
                      : 'bg-rose-500/15 text-rose-300'
                  }`}
                >
                  COR {row.hasCor ? '✓' : 'Open'}
                </span>
              </div>

              <div className="flex flex-wrap items-center justify-between gap-2 pt-1">
                <div className="flex flex-wrap gap-1">
                  {SUCCESSION_OPTIONS.map((opt) => (
                    <button
                      key={opt}
                      type="button"
                      onClick={() => patchUnitPlan(row.unitId, { successionStatus: opt })}
                      className={`rounded-lg px-2 py-1 text-[10px] font-extrabold transition ${
                        row.plan.successionStatus === opt
                          ? 'bg-amber-500 text-slate-950'
                          : 'bg-white/5 text-slate-300 border border-white/10'
                      }`}
                    >
                      {opt}
                    </button>
                  ))}
                </div>

                <div className="inline-flex items-center gap-1.5 rounded-xl bg-black/25 px-2.5 py-1 border border-white/10">
                  <span className="text-[10px] font-extrabold text-amber-300">
                    {row.outdoorTrainingCourse}
                  </span>
                  <button
                    type="button"
                    aria-label={`Decrease ${row.badgeLabel} ${row.outdoorTrainingCourse} candidates`}
                    onClick={() =>
                      patchUnitPlan(row.unitId, {
                        iolsOrBalooTargetCount: Math.max(
                          0,
                          row.plan.iolsOrBalooTargetCount - 1
                        ),
                      })
                    }
                    className="rounded p-0.5 hover:bg-white/10"
                  >
                    <Minus className="h-3 w-3" />
                  </button>
                  <span className="min-w-[16px] text-center text-xs font-extrabold">
                    {row.plan.iolsOrBalooTargetCount}
                  </span>
                  <button
                    type="button"
                    aria-label={`Increase ${row.badgeLabel} ${row.outdoorTrainingCourse} candidates`}
                    onClick={() =>
                      patchUnitPlan(row.unitId, {
                        iolsOrBalooTargetCount: row.plan.iolsOrBalooTargetCount + 1,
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
                value={row.plan.apprenticeRoleNote}
                placeholder={`Adult apprentice / succession focus for ${row.badgeLabel}`}
                onChange={(e) =>
                  patchUnitPlan(row.unitId, { apprenticeRoleNote: e.target.value })
                }
                className="w-full rounded-xl border border-white/10 bg-black/25 px-3 py-1.5 text-xs"
              />
            </div>
          );
        })}
      </div>
    </section>
  );
};

// ============================================================================
// 2. ANNUAL UNIT BUDGET, DUES & FEB 2028 COMMON RENEWAL CYCLE READINESS
// ============================================================================

export const UnitBudgetAndFeb2028RenewalCard: React.FC<{
  state: FieldhouseState;
  onUpdateWave5: (updated: Wave5OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateWave5, onToast }) => {
  const w5 = useMemo(() => resolveWave5Operations(state), [state]);
  const summary = useMemo(
    () => evaluatePortfolioBudgetAndRenewalReadiness(state),
    [state]
  );

  const patchUnitPlan = (
    unitId: string,
    patch: Partial<Wave5UnitSuccessionAndBudgetPlan>
  ) => {
    const existing =
      w5.unitPlansByUnit[unitId] || createEmptyUnitSuccessionAndBudgetPlan(unitId);
    onUpdateWave5({
      ...w5,
      unitPlansByUnit: {
        ...w5.unitPlansByUnit,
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
            Unit Fiscal Health &amp; Common Cycle Transition
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <DollarSign className="h-4 w-4 text-amber-400" />
            Annual Program Budget &amp; Feb 2028 Common Renewal Readiness
          </h3>
          <p className="text-xs mt-1" style={{ color: 'var(--fh-ink-muted)' }}>
            Coaches unit Committee Chairs and Treasurers on annual program budgeting, family vs. unit-pay renewals, and the February 2028 common renewal cycle.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <span className="rounded-full bg-amber-500/15 border border-amber-500/30 px-3 py-1 text-xs font-extrabold text-amber-300">
            {summary.budgetsAdoptedCount}/6 Budgets • {summary.feb2028ReadyCount}/6 Feb 2028 Ready
          </span>
          <button
            type="button"
            onClick={async () => {
              await copyText(buildFeb2028BudgetCoachingSheetText(state));
              onToast('Copied Feb 2028 common renewal & budget coaching sheet');
            }}
            className="fh-btn-tonal inline-flex items-center gap-1.5 rounded-xl px-3 py-2 text-xs font-extrabold"
          >
            <ClipboardCopy className="h-3.5 w-3.5" />
            Copy Committee Coaching Sheet
          </button>
        </div>
      </div>

      <div className="grid gap-3 md:grid-cols-2">
        {summary.rows.map((row) => (
          <div key={row.unitId} className="fieldhouse-subcard p-3.5 space-y-2.5">
            <div className="flex items-center justify-between gap-2">
              <span className="text-xs font-extrabold">{row.badgeLabel}</span>
              <span className="text-[11px] font-bold" style={{ color: 'var(--fh-ink-muted)' }}>
                Retention: {row.retentionMetricLabel}
              </span>
            </div>

            <div className="flex flex-wrap gap-1">
              {BILLING_MODE_OPTIONS.map((mode) => (
                <button
                  key={mode}
                  type="button"
                  onClick={() => patchUnitPlan(row.unitId, { renewalBillingMode: mode })}
                  className={`rounded-lg px-2.5 py-1 text-[10px] font-extrabold transition ${
                    row.plan.renewalBillingMode === mode
                      ? 'bg-amber-500 text-slate-950'
                      : 'bg-white/5 text-slate-300 border border-white/10'
                  }`}
                >
                  {mode}
                </button>
              ))}
            </div>

            <div className="flex flex-wrap gap-2">
              <button
                type="button"
                onClick={() =>
                  patchUnitPlan(row.unitId, {
                    annualBudgetAdopted: !row.plan.annualBudgetAdopted,
                  })
                }
                className={`rounded-xl px-2.5 py-1.5 text-[11px] font-extrabold ${
                  row.plan.annualBudgetAdopted
                    ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
                    : 'bg-white/5 text-slate-300 border border-white/10'
                }`}
              >
                {row.plan.annualBudgetAdopted ? '✓ Annual Budget Adopted' : 'Annual Budget Draft'}
              </button>

              <button
                type="button"
                onClick={() =>
                  patchUnitPlan(row.unitId, {
                    feb2028CommonCycleReady: !row.plan.feb2028CommonCycleReady,
                  })
                }
                className={`rounded-xl px-2.5 py-1.5 text-[11px] font-extrabold ${
                  row.plan.feb2028CommonCycleReady
                    ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
                    : 'bg-white/5 text-slate-300 border border-white/10'
                }`}
              >
                {row.plan.feb2028CommonCycleReady ? '✓ Feb 2028 Cycle Aligned' : 'Feb 2028 Planning'}
              </button>
            </div>

            <input
              type="text"
              value={row.plan.annualDuesNote}
              placeholder="Program dues / fundraiser offset note (aggregate only)"
              onChange={(e) => patchUnitPlan(row.unitId, { annualDuesNote: e.target.value })}
              className="w-full rounded-xl border border-white/10 bg-black/25 px-3 py-1.5 text-xs"
            />
          </div>
        ))}
      </div>
    </section>
  );
};

// ============================================================================
// 3. OLEY ROUNDTABLE TAKE-HOME PACKET & BREAKOUT HANDOUT BUILDER
// ============================================================================

export const RoundtableTakeHomePacketCard: React.FC<{
  state: FieldhouseState;
  onUpdateWave5: (updated: Wave5OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateWave5, onToast }) => {
  const w5 = useMemo(() => resolveWave5Operations(state), [state]);
  const visibleEventCount = useMemo(
    () =>
      state.districtActivities.filter((a) =>
        state.frontierOnlyFilter ? a.isFrontier : true
      ).length,
    [state.districtActivities, state.frontierOnlyFilter]
  );

  return (
    <section className="fieldhouse-card p-5 sm:p-6 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Christ Lutheran Church, Oley • 2nd Wednesday Handout
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <FileText className="h-4 w-4 text-amber-400" />
            Oley Roundtable Leader Take-Home Packet Builder
          </h3>
          <p className="text-xs mt-1" style={{ color: 'var(--fh-ink-muted)' }}>
            Combines your breakout takeaways, Frontier District announcements, {visibleEventCount} active event(s), and 2027 GTSS reminders into a clean unit-leader packet (commissioner private staff notes are never included).
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <button
            type="button"
            onClick={async () => {
              await copyText(buildRoundtableTakeHomePacketText(state));
              onToast('Copied Oley Roundtable Take-Home Packet');
            }}
            className="fh-btn-tonal inline-flex items-center gap-1.5 rounded-xl px-3 py-2 text-xs font-extrabold"
          >
            <ClipboardCopy className="h-3.5 w-3.5" />
            Copy Packet Text
          </button>

          <button
            type="button"
            onClick={() => {
              const dateSlug = (state.roundtable.nextMeetingDate || 'roundtable')
                .replace(/[^a-zA-Z0-9_-]/g, '-')
                .toLowerCase();
              downloadHtmlFile(
                `frontier-rt-take-home-${dateSlug}.html`,
                buildRoundtableTakeHomePacketHtml(state)
              );
              onToast('Downloaded printable Roundtable Take-Home Packet (.HTML)');
            }}
            className="fh-btn-primary inline-flex items-center gap-1.5 rounded-xl px-3.5 py-2 text-xs font-extrabold"
          >
            <Download className="h-3.5 w-3.5" />
            Printable Handout (.HTML)
          </button>
        </div>
      </div>

      <div className="grid gap-3 sm:grid-cols-2">
        <label className="space-y-1.5 block">
          <span className="text-xs font-extrabold">
            District Announcements (Andy Rimby &amp; Abby Wertman)
          </span>
          <textarea
            rows={3}
            value={w5.rtDistrictAnnouncementsNote}
            placeholder="Key dates, camporee signups, training dates, or council updates for Frontier units..."
            onChange={(e) =>
              onUpdateWave5({ ...w5, rtDistrictAnnouncementsNote: e.target.value })
            }
            className="w-full rounded-xl border border-white/10 bg-black/25 p-3 text-xs"
          />
        </label>

        <label className="space-y-1.5 block">
          <span className="text-xs font-extrabold">
            Breakout Resource Links &amp; Reference Notes
          </span>
          <textarea
            rows={3}
            value={w5.rtHandoutResourceLinksNote}
            placeholder="Guide to Safe Scouting links, BALOO/IOLS registration URLs, or breakout slide links..."
            onChange={(e) =>
              onUpdateWave5({ ...w5, rtHandoutResourceLinksNote: e.target.value })
            }
            className="w-full rounded-xl border border-white/10 bg-black/25 p-3 text-xs"
          />
        </label>
      </div>
    </section>
  );
};

// ============================================================================
// 4. DISTRICT EVENT ADULT STAFF & SAFETY COVERAGE ROSTER
// ============================================================================

export const DistrictEventStaffSafetyCard: React.FC<{
  state: FieldhouseState;
  onUpdateWave5: (updated: Wave5OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateWave5, onToast }) => {
  const w5 = useMemo(() => resolveWave5Operations(state), [state]);
  const safety = useMemo(() => evaluateDistrictEventStaffSafety(state), [state]);

  const defaultEventTitle =
    state.districtActivities.find((a) => !state.frontierOnlyFilter || a.isFrontier)?.title ||
    'Frontier District Event';

  const [adultName, setAdultName] = useState('');
  const [dutyRole, setDutyRole] = useState<DistrictEventDutyRole>('Station Mayor');
  const [eventTitle, setEventTitle] = useState('');

  const handleAddStaff = () => {
    const cleanName = adultName.trim();
    if (!cleanName) return;
    const nextItem: DistrictEventStaffAssignment = {
      id: `dstaff-${Date.now()}`,
      adultName: cleanName,
      dutyRole,
      eventTitle: (eventTitle || defaultEventTitle).trim(),
      yptVerified: true,
      cert5YrVerified: dutyRole === 'Short-Term Camp Admin',
      updatedAt: new Date().toISOString(),
    };
    onUpdateWave5({
      ...w5,
      districtEventStaffRoster: [...w5.districtEventStaffRoster, nextItem],
    });
    setAdultName('');
    onToast(`Added ${cleanName} (${dutyRole}) to event staff roster`);
  };

  const toggleStaffField = (
    id: string,
    field: 'yptVerified' | 'cert5YrVerified'
  ) => {
    const now = new Date().toISOString();
    onUpdateWave5({
      ...w5,
      districtEventStaffRoster: w5.districtEventStaffRoster.map((item) =>
        item.id === id ? { ...item, [field]: !item[field], updatedAt: now } : item
      ),
    });
  };

  const removeStaff = (id: string) => {
    onUpdateWave5({
      ...w5,
      districtEventStaffRoster: w5.districtEventStaffRoster.filter((i) => i.id !== id),
    });
  };

  return (
    <section className="fieldhouse-card p-5 sm:p-6 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            District Activities Safety &amp; Command Roster
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <Users className="h-4 w-4 text-emerald-400" />
            District Event Adult Staff &amp; Safety Coverage
          </h3>
          <p className="text-xs mt-1" style={{ color: 'var(--fh-ink-muted)' }}>
            Verifies Event Chair, Health Officer / Medic, Station Mayors, and the January 2027 5-year Short-Term Camp Administrator certificate (adult volunteers only).
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <span
            className={`inline-flex items-center gap-1 rounded-full px-3 py-1 text-xs font-extrabold ${
              safety.allSafetyGatesMet
                ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
                : 'bg-amber-500/15 text-amber-300 border border-amber-500/30'
            }`}
          >
            {safety.allSafetyGatesMet ? (
              <ShieldCheck className="h-3.5 w-3.5" />
            ) : (
              <ShieldAlert className="h-3.5 w-3.5" />
            )}
            {safety.compactSafetyBadge}
          </span>

          <button
            type="button"
            onClick={async () => {
              await copyText(formatDistrictEventStaffRosterText(state));
              onToast('Copied District Event Adult Staff & Safety Roster');
            }}
            className="fh-btn-tonal inline-flex items-center gap-1.5 rounded-xl px-3 py-2 text-xs font-extrabold"
          >
            <ClipboardCopy className="h-3.5 w-3.5" />
            Copy Duty Roster
          </button>
        </div>
      </div>

      <div className="flex flex-wrap gap-2 text-[11px] font-extrabold">
        <span
          className={`rounded-xl px-2.5 py-1 ${
            safety.hasEventChair
              ? 'bg-emerald-500/15 text-emerald-300'
              : 'bg-white/5 text-slate-300'
          }`}
        >
          Event Chair {safety.hasEventChair ? '✓' : 'Needed'}
        </span>
        <span
          className={`rounded-xl px-2.5 py-1 ${
            safety.hasHealthOfficer
              ? 'bg-emerald-500/15 text-emerald-300'
              : 'bg-white/5 text-slate-300'
          }`}
        >
          Health Officer / Medic {safety.hasHealthOfficer ? '✓' : 'Needed'}
        </span>
        <span
          className={`rounded-xl px-2.5 py-1 ${
            safety.hasShortTermCampAdmin5Yr
              ? 'bg-emerald-500/15 text-emerald-300'
              : 'bg-white/5 text-slate-300'
          }`}
        >
          Short-Term Camp Admin (5-Yr Cert) {safety.hasShortTermCampAdmin5Yr ? '✓' : 'Overnight Only'}
        </span>
        <span className="rounded-xl bg-white/5 px-2.5 py-1 text-slate-200">
          Station Mayors: {safety.stationMayorCount}
        </span>
      </div>

      <div className="fieldhouse-subcard p-3 grid gap-2 sm:grid-cols-12 items-center">
        <input
          type="text"
          value={adultName}
          placeholder="Adult Volunteer Name"
          onChange={(e) => setAdultName(e.target.value)}
          className="sm:col-span-4 rounded-xl border border-white/10 bg-black/25 px-3 py-2 text-xs font-bold"
        />
        <select
          aria-label="Event Duty Role"
          value={dutyRole}
          onChange={(e) => setDutyRole(e.target.value as DistrictEventDutyRole)}
          className="sm:col-span-3 rounded-xl border border-white/10 bg-black/30 px-2.5 py-2 text-xs font-bold text-amber-300"
        >
          {DISTRICT_EVENT_DUTY_ROLES.map((role) => (
            <option key={role} value={role}>
              {role}
            </option>
          ))}
        </select>
        <input
          type="text"
          value={eventTitle}
          placeholder={defaultEventTitle}
          onChange={(e) => setEventTitle(e.target.value)}
          className="sm:col-span-3 rounded-xl border border-white/10 bg-black/25 px-3 py-2 text-xs"
        />
        <button
          type="button"
          onClick={handleAddStaff}
          className="sm:col-span-2 fh-btn-primary rounded-xl px-3 py-2 text-xs font-extrabold"
        >
          + Assign
        </button>
      </div>

      {w5.districtEventStaffRoster.length > 0 && (
        <div className="space-y-2">
          {w5.districtEventStaffRoster.map((staff) => (
            <div
              key={staff.id}
              className="fieldhouse-subcard p-3 flex flex-wrap items-center justify-between gap-2"
            >
              <div>
                <div className="text-xs font-extrabold">
                  {staff.adultName}{' '}
                  <span className="text-amber-300">• {staff.dutyRole}</span>
                </div>
                <div className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                  {staff.eventTitle}
                </div>
              </div>

              <div className="flex flex-wrap items-center gap-1.5">
                <button
                  type="button"
                  onClick={() => toggleStaffField(staff.id, 'yptVerified')}
                  className={`rounded-lg px-2.5 py-1 text-[10px] font-extrabold ${
                    staff.yptVerified
                      ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
                      : 'bg-rose-500/20 text-rose-300 border border-rose-500/40'
                  }`}
                >
                  {staff.yptVerified ? 'YPT ✓' : 'Verify YPT'}
                </button>
                <button
                  type="button"
                  onClick={() => toggleStaffField(staff.id, 'cert5YrVerified')}
                  className={`rounded-lg px-2.5 py-1 text-[10px] font-extrabold ${
                    staff.cert5YrVerified
                      ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
                      : 'bg-white/5 text-slate-300 border border-white/10'
                  }`}
                >
                  {staff.cert5YrVerified ? '5-Yr / Med Cert ✓' : '5-Yr / Med Cert'}
                </button>
                <button
                  type="button"
                  aria-label={`Remove ${staff.adultName}`}
                  onClick={() => removeStaff(staff.id)}
                  className="fh-btn-tonal p-1.5 text-rose-300"
                >
                  <Trash2 className="h-3.5 w-3.5" />
                </button>
              </div>
            </div>
          ))}
        </div>
      )}
    </section>
  );
};

// ============================================================================
// 5. TROOP 377F FUNDRAISER FINANCIAL SETTLEMENT & TREASURER NET PROCEEDS
// ============================================================================

export const Troop377FundraiserSettlementCard: React.FC<{
  state: FieldhouseState;
  onUpdateWave5: (updated: Wave5OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateWave5, onToast }) => {
  const w5 = useMemo(() => resolveWave5Operations(state), [state]);
  const fs = w5.fundraiserSettlement;
  const ev = useMemo(() => evaluateTroop377FundraiserSettlement(state), [state]);

  const patchSettlement = (patch: Partial<typeof fs>) => {
    onUpdateWave5({
      ...w5,
      fundraiserSettlement: {
        ...fs,
        ...patch,
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 sm:p-6 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Troop 377F Committee Treasurer Closeout
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <Calculator className="h-4 w-4 text-emerald-400" />
            Fundraiser Financial Settlement &amp; Net Troop Proceeds
          </h3>
          <p className="text-xs mt-1" style={{ color: 'var(--fh-ink-muted)' }}>
            Calculates Gross Collected, Wholesale Vendor Invoice, and Net Troop 377F Proceeds from your live order counts ({ev.glazedDozens} glazed doz • {ev.assortedDozens} assorted doz • {ev.coffeeBags} coffee bags — aggregate dollars only).
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <span
            className={`rounded-full px-3 py-1 text-xs font-extrabold ${
              ev.isSettledComplete
                ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
                : 'bg-amber-500/15 text-amber-300 border border-amber-500/30'
            }`}
          >
            {ev.compactProceedsBadge}
          </span>
          <button
            type="button"
            onClick={async () => {
              await copyText(buildTroop377TreasurerSettlementText(state));
              onToast('Copied Troop 377F Treasurer Settlement Summary');
            }}
            className="fh-btn-tonal inline-flex items-center gap-1.5 rounded-xl px-3 py-2 text-xs font-extrabold"
          >
            <ClipboardCopy className="h-3.5 w-3.5" />
            Copy Treasurer Summary
          </button>
        </div>
      </div>

      <div className="grid gap-3 sm:grid-cols-3">
        <div className="fieldhouse-subcard p-3 space-y-2">
          <div className="text-xs font-extrabold">
            Original Glazed ({ev.glazedDozens} doz)
          </div>
          <div className="grid grid-cols-2 gap-2">
            <label className="text-[10px] font-bold">
              Sell ($)
              <input
                type="number"
                min={0}
                step="0.5"
                value={fs.glazedSellPrice || ''}
                placeholder="0.00"
                onChange={(e) =>
                  patchSettlement({ glazedSellPrice: Math.max(0, Number(e.target.value) || 0) })
                }
                className="mt-1 w-full rounded-lg border border-white/10 bg-black/25 px-2 py-1 text-xs font-extrabold"
              />
            </label>
            <label className="text-[10px] font-bold">
              Cost ($)
              <input
                type="number"
                min={0}
                step="0.5"
                value={fs.glazedWholesaleCost || ''}
                placeholder="0.00"
                onChange={(e) =>
                  patchSettlement({
                    glazedWholesaleCost: Math.max(0, Number(e.target.value) || 0),
                  })
                }
                className="mt-1 w-full rounded-lg border border-white/10 bg-black/25 px-2 py-1 text-xs font-extrabold"
              />
            </label>
          </div>
        </div>

        <div className="fieldhouse-subcard p-3 space-y-2">
          <div className="text-xs font-extrabold">
            Specialty Assorted ({ev.assortedDozens} doz)
          </div>
          <div className="grid grid-cols-2 gap-2">
            <label className="text-[10px] font-bold">
              Sell ($)
              <input
                type="number"
                min={0}
                step="0.5"
                value={fs.assortedSellPrice || ''}
                placeholder="0.00"
                onChange={(e) =>
                  patchSettlement({
                    assortedSellPrice: Math.max(0, Number(e.target.value) || 0),
                  })
                }
                className="mt-1 w-full rounded-lg border border-white/10 bg-black/25 px-2 py-1 text-xs font-extrabold"
              />
            </label>
            <label className="text-[10px] font-bold">
              Cost ($)
              <input
                type="number"
                min={0}
                step="0.5"
                value={fs.assortedWholesaleCost || ''}
                placeholder="0.00"
                onChange={(e) =>
                  patchSettlement({
                    assortedWholesaleCost: Math.max(0, Number(e.target.value) || 0),
                  })
                }
                className="mt-1 w-full rounded-lg border border-white/10 bg-black/25 px-2 py-1 text-xs font-extrabold"
              />
            </label>
          </div>
        </div>

        <div className="fieldhouse-subcard p-3 space-y-2">
          <div className="text-xs font-extrabold">
            Giving Bean Coffee ({ev.coffeeBags} bags)
          </div>
          <div className="grid grid-cols-2 gap-2">
            <label className="text-[10px] font-bold">
              Sell ($)
              <input
                type="number"
                min={0}
                step="0.5"
                value={fs.coffeeSellPrice || ''}
                placeholder="0.00"
                onChange={(e) =>
                  patchSettlement({ coffeeSellPrice: Math.max(0, Number(e.target.value) || 0) })
                }
                className="mt-1 w-full rounded-lg border border-white/10 bg-black/25 px-2 py-1 text-xs font-extrabold"
              />
            </label>
            <label className="text-[10px] font-bold">
              Cost ($)
              <input
                type="number"
                min={0}
                step="0.5"
                value={fs.coffeeWholesaleCost || ''}
                placeholder="0.00"
                onChange={(e) =>
                  patchSettlement({
                    coffeeWholesaleCost: Math.max(0, Number(e.target.value) || 0),
                  })
                }
                className="mt-1 w-full rounded-lg border border-white/10 bg-black/25 px-2 py-1 text-xs font-extrabold"
              />
            </label>
          </div>
        </div>
      </div>

      <div className="grid gap-3 sm:grid-cols-4">
        <div className="fieldhouse-subcard p-3">
          <div className="text-[10px] font-bold uppercase opacity-75">Gross Collected</div>
          <div className="text-sm font-extrabold mt-0.5">${ev.grossRevenue.toFixed(2)}</div>
        </div>
        <div className="fieldhouse-subcard p-3">
          <div className="text-[10px] font-bold uppercase opacity-75">Wholesale Invoice</div>
          <div className="text-sm font-extrabold mt-0.5 text-amber-300">
            ${ev.wholesaleInvoiceTotal.toFixed(2)}
          </div>
        </div>
        <label className="fieldhouse-subcard p-3 block">
          <span className="text-[10px] font-bold uppercase opacity-75">
            Delivery / Supplies ($)
          </span>
          <input
            type="number"
            min={0}
            step="1"
            value={fs.supplyAndDeliveryExpense || ''}
            placeholder="0.00"
            onChange={(e) =>
              patchSettlement({
                supplyAndDeliveryExpense: Math.max(0, Number(e.target.value) || 0),
              })
            }
            className="mt-1 w-full rounded-lg border border-white/10 bg-black/25 px-2 py-1 text-xs font-extrabold"
          />
        </label>
        <div className="fieldhouse-subcard p-3">
          <div className="text-[10px] font-bold uppercase opacity-75">Net Troop Proceeds</div>
          <div className="text-sm font-extrabold mt-0.5 text-emerald-300">
            ${ev.netTroopProceeds.toFixed(2)} ({ev.marginPct}%)
          </div>
        </div>
      </div>

      <div className="flex flex-wrap items-center gap-2">
        <button
          type="button"
          onClick={() => patchSettlement({ vendorInvoicePaid: !fs.vendorInvoicePaid })}
          className={`rounded-xl px-3 py-1.5 text-xs font-extrabold ${
            fs.vendorInvoicePaid
              ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
              : 'bg-white/5 text-slate-300 border border-white/10'
          }`}
        >
          {fs.vendorInvoicePaid ? '✓ Vendor Invoice Paid' : 'Mark Vendor Invoice Paid'}
        </button>

        <button
          type="button"
          onClick={() =>
            patchSettlement({ treasurerDepositVerified: !fs.treasurerDepositVerified })
          }
          className={`rounded-xl px-3 py-1.5 text-xs font-extrabold ${
            fs.treasurerDepositVerified
              ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
              : 'bg-white/5 text-slate-300 border border-white/10'
          }`}
        >
          {fs.treasurerDepositVerified
            ? '✓ Treasurer Deposit Verified'
            : 'Verify Treasurer Deposit'}
        </button>

        <input
          type="text"
          value={fs.settlementNote}
          placeholder="Check # / deposit memo / committee treasurer note"
          onChange={(e) => patchSettlement({ settlementNote: e.target.value })}
          className="flex-1 min-w-[200px] rounded-xl border border-white/10 bg-black/25 px-3 py-1.5 text-xs"
        />
      </div>
    </section>
  );
};

// ============================================================================
// 6. TROOP 377F POST-OUTING GEAR RETURN, TENT DRYING & REPAIR TRIAGE
// ============================================================================

export const Troop377PostOutingGearTriageCard: React.FC<{
  state: FieldhouseState;
  onUpdateWave5: (updated: Wave5OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateWave5, onToast }) => {
  const w5 = useMemo(() => resolveWave5Operations(state), [state]);
  const gt = w5.postOutingGearTriage;
  const audit = useMemo(() => evaluateTroop377PostOutingGearAudit(state), [state]);

  const patchGearTriage = (patch: Partial<typeof gt>) => {
    onUpdateWave5({
      ...w5,
      postOutingGearTriage: {
        ...gt,
        ...patch,
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 sm:p-6 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Troop 377F Sunday Return &amp; Quartermaster Closeout
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <Backpack className="h-4 w-4 text-amber-400" />
            Post-Outing Gear Return, Tent Drying &amp; Repair Triage
          </h3>
          <p className="text-xs mt-1" style={{ color: 'var(--fh-ink-muted)' }}>
            Tracks wet tents sent home for hang-drying, stove/lantern repairs, and checked-out patrol bins so mildew and missing gear never surprise the next campout.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <span
            className={`inline-flex items-center gap-1 rounded-full px-3 py-1 text-xs font-extrabold ${
              audit.allCampReady
                ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
                : 'bg-amber-500/15 text-amber-300 border border-amber-500/30'
            }`}
          >
            {audit.allCampReady ? (
              <CheckCircle2 className="h-3.5 w-3.5" />
            ) : (
              <Flame className="h-3.5 w-3.5" />
            )}
            {audit.compactGearBadge}
          </span>

          <button
            type="button"
            onClick={async () => {
              await copyText(buildTroop377PostOutingQmReportText(state));
              onToast('Copied Post-Outing Quartermaster & Tent-Drying Report');
            }}
            className="fh-btn-tonal inline-flex items-center gap-1.5 rounded-xl px-3 py-2 text-xs font-extrabold"
          >
            <ClipboardCopy className="h-3.5 w-3.5" />
            Copy QM Triage
          </button>
        </div>
      </div>

      <div className="grid gap-3 sm:grid-cols-4">
        <div className="fieldhouse-subcard p-3 flex items-center justify-between">
          <div>
            <div className="text-[10px] font-bold uppercase opacity-75">Wet Tents Drying</div>
            <div className="text-sm font-extrabold mt-0.5">{gt.wetTentsDryingCount}</div>
          </div>
          <div className="flex items-center gap-1">
            <button
              type="button"
              aria-label="Decrease wet tents drying"
              onClick={() =>
                patchGearTriage({
                  wetTentsDryingCount: Math.max(0, gt.wetTentsDryingCount - 1),
                })
              }
              className="fh-btn-tonal p-1.5"
            >
              <Minus className="h-3 w-3" />
            </button>
            <button
              type="button"
              aria-label="Increase wet tents drying"
              onClick={() =>
                patchGearTriage({ wetTentsDryingCount: gt.wetTentsDryingCount + 1 })
              }
              className="fh-btn-tonal p-1.5"
            >
              <Plus className="h-3 w-3" />
            </button>
          </div>
        </div>

        <div className="fieldhouse-subcard p-3 flex items-center justify-between">
          <div>
            <div className="text-[10px] font-bold uppercase opacity-75">Stove / Lantern Fix</div>
            <div className="text-sm font-extrabold mt-0.5">{gt.stoveOrLanternRepairCount}</div>
          </div>
          <div className="flex items-center gap-1">
            <button
              type="button"
              aria-label="Decrease stove or lantern repairs"
              onClick={() =>
                patchGearTriage({
                  stoveOrLanternRepairCount: Math.max(0, gt.stoveOrLanternRepairCount - 1),
                })
              }
              className="fh-btn-tonal p-1.5"
            >
              <Minus className="h-3 w-3" />
            </button>
            <button
              type="button"
              aria-label="Increase stove or lantern repairs"
              onClick={() =>
                patchGearTriage({
                  stoveOrLanternRepairCount: gt.stoveOrLanternRepairCount + 1,
                })
              }
              className="fh-btn-tonal p-1.5"
            >
              <Plus className="h-3 w-3" />
            </button>
          </div>
        </div>

        <div className="fieldhouse-subcard p-3">
          <div className="text-[10px] font-bold uppercase opacity-75">Bins Checked Out</div>
          <div className="text-sm font-extrabold mt-0.5 text-amber-300">
            {audit.checkedOutItemsCount}
          </div>
        </div>

        <div className="fieldhouse-subcard p-3">
          <div className="text-[10px] font-bold uppercase opacity-75">Bins Needs Repair</div>
          <div className="text-sm font-extrabold mt-0.5 text-rose-300">
            {audit.needsRepairBinsCount}
          </div>
        </div>
      </div>

      <div className="grid gap-3 sm:grid-cols-12 items-center">
        <input
          type="text"
          value={gt.assignedQmPatrolNote}
          placeholder="Duty Patrol / Quartermaster crew (patrol name only)"
          onChange={(e) => patchGearTriage({ assignedQmPatrolNote: e.target.value })}
          className="sm:col-span-4 rounded-xl border border-white/10 bg-black/25 px-3 py-2 text-xs font-bold"
        />
        <input
          type="text"
          value={gt.consumablesRestockNote}
          placeholder="Propane, mantles, soap, sponges, or first-aid restock list..."
          onChange={(e) => patchGearTriage({ consumablesRestockNote: e.target.value })}
          className="sm:col-span-5 rounded-xl border border-white/10 bg-black/25 px-3 py-2 text-xs"
        />
        <button
          type="button"
          onClick={() =>
            patchGearTriage({ allBinsReturnedVerified: !gt.allBinsReturnedVerified })
          }
          className={`sm:col-span-3 rounded-xl px-3 py-2 text-xs font-extrabold ${
            gt.allBinsReturnedVerified
              ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
              : 'bg-white/5 text-slate-300 border border-white/10'
          }`}
        >
          {gt.allBinsReturnedVerified ? '✓ All Gear Stored Dry' : 'Verify Trailer Dry'}
        </button>
      </div>
    </section>
  );
};

// ============================================================================
// 7. 2027 CUB SCOUT & SCOUTS BSA OVERNIGHT CAMPING & ACTIVITY MATRIX
// ============================================================================

export const Camping2027OvernightMatrixCard: React.FC<{
  onToast: (msg: string) => void;
}> = ({ onToast }) => {
  const [selectedId, setSelectedId] = useState<Camping2027MatrixTopicId>(
    'cub-pack-overnight-baloo'
  );
  const ruling = useMemo(() => getCamping2027MatrixRuling(selectedId), [selectedId]);

  return (
    <section className="fieldhouse-card p-5 sm:p-6 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Early 2027 Guide to Safe Scouting • Program Comparison
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <Tent className="h-4 w-4 text-emerald-400" />
            2027 Cub Scout, AOL Bridging &amp; Scouts BSA Overnight Matrix
          </h3>
          <p className="text-xs mt-1" style={{ color: 'var(--fh-ink-muted)' }}>
            Offline side-by-side rulings for Pack BALOO overnighters, AOL-to-Troop visits, 5-year Short-Term Camp Admin certificates, and 2027 GTSS leadership/prohibited activities.
          </p>
        </div>

        <button
          type="button"
          onClick={async () => {
            await copyText(ruling.leaderShareText);
            onToast(`Copied 2027 GTSS ruling: ${ruling.shortTitle}`);
          }}
          className="fh-btn-tonal inline-flex items-center gap-1.5 rounded-xl px-3 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Leader Guidance
        </button>
      </div>

      <div className="flex flex-wrap gap-2">
        {CAMPING_2027_MATRIX_RULINGS.map((item) => (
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
            {ruling.programScope}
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
