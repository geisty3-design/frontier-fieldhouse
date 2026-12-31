import React, { useMemo, useState } from 'react';
import {
  Archive,
  Award,
  CalendarRange,
  ClipboardCopy,
  Compass,
  HeartPulse,
  Medal,
  Minus,
  Plus,
  Sparkles,
  Trash2,
} from 'lucide-react';
import {
  CommissionerAnnualServiceCapstone,
  DistrictEventGearAndTrophyLocker,
  FieldhouseState,
  RtAnnualThemeSlot,
  Troop377CourtOfHonorPlan,
  Troop377HealthFormBinderAudit,
  Wave10OperationsState,
  Wave10UnitAnnualCapstonePlan,
} from '../types';
import {
  buildCommissionerAnnualCapstoneText,
  buildDistrictEventGearLockerText,
  buildRtAnnualThemeScheduleText,
  buildTroop377CourtOfHonorText,
  buildTroop377HealthBinderText,
  buildUnitAnnualCapstoneBrief,
  createEmptyUnitAnnualCapstonePlan,
  evaluateCommissionerAnnualCapstone,
  evaluateDistrictEventGearLocker,
  evaluatePortfolioAnnualCapstone,
  evaluateRtAnnualThemeCalendar,
  evaluateTroop377CourtOfHonor,
  evaluateTroop377HealthBinder,
  getInclusionAndRenewal2027Ruling,
  INCLUSION_AND_RENEWAL_2027_RULINGS,
  resolveWave10Operations,
  TROOP_377_SPECIAL_EVENT_CHAIRS,
} from '../utils/wave10FieldSuite';

async function copyText(text: string): Promise<void> {
  try {
    await navigator.clipboard?.writeText(text);
  } catch {
    // Clipboard fallback safely ignored
  }
}

// ============================================================================
// 1. UNIT ANNUAL PROGRAM & THRIVING-UNIT CAPSTONE REVIEW
// ============================================================================

export const UnitAnnualProgramCapstoneCard: React.FC<{
  state: FieldhouseState;
  scopedUnitId?: string;
  onUpdateWave10: (updated: Wave10OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, scopedUnitId, onUpdateWave10, onToast }) => {
  const w10 = useMemo(() => resolveWave10Operations(state), [state]);
  const summary = useMemo(() => evaluatePortfolioAnnualCapstone(state), [state]);

  const visibleRows = useMemo(
    () =>
      scopedUnitId
        ? summary.rows.filter((r) => r.unitId === scopedUnitId)
        : summary.rows,
    [summary.rows, scopedUnitId]
  );

  const patchPlan = (
    unitId: string,
    patch: Partial<Wave10UnitAnnualCapstonePlan>
  ) => {
    const existing =
      w10.unitAnnualCapstoneByUnit[unitId] ||
      createEmptyUnitAnnualCapstonePlan(unitId);
    onUpdateWave10({
      ...w10,
      unitAnnualCapstoneByUnit: {
        ...w10.unitAnnualCapstoneByUnit,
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
            Annual Program Planning &amp; Unit Health
          </span>
          <h3 className="text-base font-extrabold text-white mt-0.5 flex items-center gap-2">
            <Sparkles className="w-4 h-4 text-amber-400" />
            {scopedUnitId
              ? 'Annual Program Conference & Thriving-Unit Review'
              : '6-Unit Annual Program Conference & Thriving-Unit Review'}
          </h3>
          <p className="text-xs text-slate-300 mt-0.5">
            Pairs each unit&apos;s official my.scouting metrics snapshot with
            their annual planning conference, 12-month calendar publication, and
            leader-chosen next-year focus (confidential notes never exported).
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
              await copyText(buildUnitAnnualCapstoneBrief(state, scopedUnitId));
              onToast('Copied Annual Program & Thriving-Unit Brief');
            }}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-amber-500 hover:bg-amber-400 text-slate-950 text-xs font-extrabold transition"
          >
            <ClipboardCopy className="w-3.5 h-3.5" />
            Copy Annual Brief
          </button>
        </div>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
        {visibleRows.map((row) => (
          <div
            key={row.unitId}
            className="rounded-xl bg-[#0b1812] border border-emerald-900/50 p-3.5 space-y-2.5"
          >
            <div className="flex flex-wrap items-center justify-between gap-2">
              <span className="text-sm font-extrabold text-white">
                {row.badgeLabel}
              </span>
              <span
                className={`text-[10px] font-extrabold px-2 py-0.5 rounded-full ${
                  row.isAnnualCapstoneComplete
                    ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
                    : 'bg-slate-800 text-slate-300'
                }`}
              >
                {row.isAnnualCapstoneComplete
                  ? 'Annual Plan Ready ✓'
                  : `${row.checksCompletedCount}/3 Annual Steps`}
              </span>
            </div>

            <div className="text-[11px] text-slate-300 bg-[#13261d] border border-emerald-900/40 rounded-lg px-2.5 py-1.5">
              my.scouting ({row.enteredMetricsCount}/6): {row.metricsSummaryLabel}
            </div>

            <div className="space-y-1.5">
              {(
                [
                  [
                    'annualPlanningConferenceHeld',
                    'Annual Program Planning Conference Held',
                  ],
                  [
                    'twelveMonthCalendarPublished',
                    '12-Month Family Calendar Published',
                  ],
                  [
                    'unitSelfAssessmentReviewed',
                    'Collaborative Unit Self-Assessment Reviewed',
                  ],
                ] as const
              ).map(([field, label]) => {
                const active = row.plan[field];
                return (
                  <button
                    key={field}
                    type="button"
                    onClick={() => patchPlan(row.unitId, { [field]: !active })}
                    className={`w-full px-2.5 py-1.5 rounded-lg text-[11px] font-bold border transition text-left ${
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

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
              <input
                type="text"
                value={row.plan.topCapstoneStrengthNote}
                onChange={(e) =>
                  patchPlan(row.unitId, {
                    topCapstoneStrengthNote: e.target.value,
                  })
                }
                placeholder="Top unit strength to celebrate"
                className="px-2.5 py-1.5 rounded-lg bg-[#13261d] border border-emerald-900/60 text-xs text-white placeholder:text-slate-400"
              />
              <input
                type="text"
                value={row.plan.nextYearPriorityFocusNote}
                onChange={(e) =>
                  patchPlan(row.unitId, {
                    nextYearPriorityFocusNote: e.target.value,
                  })
                }
                placeholder="Leader-selected next-year goal"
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
// 2. COMMISSIONER YEAR-END SERVICE PORTFOLIO & CONTINUING-ED CAPSTONE
// ============================================================================

export const CommissionerAnnualCapstoneCard: React.FC<{
  state: FieldhouseState;
  onUpdateWave10: (updated: Wave10OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateWave10, onToast }) => {
  const w10 = useMemo(() => resolveWave10Operations(state), [state]);
  const ev = useMemo(() => evaluateCommissionerAnnualCapstone(state), [state]);
  const cap = w10.commissionerAnnualCapstone;

  const patchCapstone = (
    patch: Partial<CommissionerAnnualServiceCapstone>
  ) => {
    onUpdateWave10({
      ...w10,
      commissionerAnnualCapstone: {
        ...cap,
        ...patch,
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Commissioner Service Portfolio
          </span>
          <h3 className="text-base font-extrabold text-white mt-0.5 flex items-center gap-2">
            <Medal className="w-4 h-4 text-amber-400" />
            Year-End Service Portfolio &amp; Continuing-Ed Review
          </h3>
          <p className="text-xs text-slate-300 mt-0.5">
            Consolidate annual 5+ contact coverage, College of Commissioner
            Science / continuing education, and Commissioner Tools sync for Andy
            Rimby &amp; Abby Wertman.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <span className="px-2.5 py-1 rounded-full text-[11px] font-bold bg-emerald-950/80 text-emerald-300 border border-emerald-700/40">
            {ev.compactBadge}
          </span>
          <button
            type="button"
            onClick={async () => {
              await copyText(buildCommissionerAnnualCapstoneText(state));
              onToast('Copied Commissioner Year-End Service Summary');
            }}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-amber-500 hover:bg-amber-400 text-slate-950 text-xs font-extrabold transition"
          >
            <ClipboardCopy className="w-3.5 h-3.5" />
            Copy Portfolio Summary
          </button>
        </div>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
        <div className="rounded-xl bg-[#0b1812] border border-emerald-900/50 p-3">
          <div className="text-[11px] text-slate-300 font-semibold">
            Units at 5+ Contacts
          </div>
          <div className="text-base font-extrabold text-emerald-300 mt-0.5">
            {ev.unitsAtFivePlusContactsCount} / 6
          </div>
        </div>
        <div className="rounded-xl bg-[#0b1812] border border-emerald-900/50 p-3">
          <div className="text-[11px] text-slate-300 font-semibold">
            Active-Year Contacts
          </div>
          <div className="text-base font-extrabold text-white mt-0.5">
            {ev.totalActiveWindowContacts}
          </div>
        </div>
        <div className="rounded-xl bg-[#0b1812] border border-emerald-900/50 p-3">
          <div className="text-[11px] text-slate-300 font-semibold">
            Q1–Q4 Service Cadence
          </div>
          <div className="text-base font-extrabold text-amber-300 mt-0.5">
            {ev.quarterlyCadencePct}%
          </div>
        </div>
      </div>

      <div className="space-y-2">
        {(
          [
            [
              'continuingEdCompleted',
              'Annual Commissioner Continuing Education Completed (CCS / District Training)',
            ],
            [
              'myScoutingAnnualSyncVerified',
              'All Logged Contacts Verified in my.scouting Commissioner Tools',
            ],
            [
              'arrowheadOrExcellenceSubmitted',
              'Commissioner Award of Excellence / Arrowhead Honor Submitted to DC',
            ],
          ] as const
        ).map(([field, label]) => {
          const checked = cap[field];
          return (
            <button
              key={field}
              type="button"
              onClick={() => patchCapstone({ [field]: !checked })}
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

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
        <input
          type="text"
          value={cap.annualContinuingEdEventNote}
          onChange={(e) =>
            patchCapstone({ annualContinuingEdEventNote: e.target.value })
          }
          placeholder="Continuing-ed event / course title"
          className="px-3 py-2 rounded-lg bg-[#0b1812] border border-emerald-900/60 text-xs text-white placeholder:text-slate-400"
        />
        <input
          type="text"
          value={cap.nextScoutingYearFocusNote}
          onChange={(e) =>
            patchCapstone({ nextScoutingYearFocusNote: e.target.value })
          }
          placeholder="Next Scouting year portfolio goal"
          className="px-3 py-2 rounded-lg bg-[#0b1812] border border-emerald-900/60 text-xs text-white placeholder:text-slate-400"
        />
      </div>
    </section>
  );
};

// ============================================================================
// 3. FRONTIER ROUNDTABLE ANNUAL PROGRAM CALENDAR & THEME ARC PLANNER
// ============================================================================

export const RtAnnualThemeCalendarCard: React.FC<{
  state: FieldhouseState;
  onUpdateWave10: (updated: Wave10OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateWave10, onToast }) => {
  const w10 = useMemo(() => resolveWave10Operations(state), [state]);
  const ev = useMemo(() => evaluateRtAnnualThemeCalendar(state), [state]);

  const [monthLabel, setMonthLabel] = useState('');
  const [coreTheme, setCoreTheme] = useState('');
  const [cubLead, setCubLead] = useState('');
  const [troopLead, setTroopLead] = useState('');

  const addThemeSlot = () => {
    const m = monthLabel.trim();
    const t = coreTheme.trim();
    if (!m && !t) return;
    const nextSlot: RtAnnualThemeSlot = {
      id: `rtt-${Date.now()}`,
      monthLabel: m || 'Upcoming RT',
      coreTheme: t || 'Roundtable Program Focus',
      cubBreakoutLead: cubLead.trim(),
      troopBreakoutLead: troopLead.trim(),
      confirmed: false,
      updatedAt: new Date().toISOString(),
    };
    onUpdateWave10({
      ...w10,
      rtAnnualThemes: [...w10.rtAnnualThemes, nextSlot],
    });
    setMonthLabel('');
    setCoreTheme('');
    setCubLead('');
    setTroopLead('');
    onToast(`Added ${nextSlot.monthLabel} Roundtable theme`);
  };

  const toggleConfirmed = (slotId: string) => {
    onUpdateWave10({
      ...w10,
      rtAnnualThemes: w10.rtAnnualThemes.map((s) =>
        s.id === slotId
          ? { ...s, confirmed: !s.confirmed, updatedAt: new Date().toISOString() }
          : s
      ),
    });
  };

  const deleteSlot = (slotId: string) => {
    onUpdateWave10({
      ...w10,
      rtAnnualThemes: w10.rtAnnualThemes.filter((s) => s.id !== slotId),
    });
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            2nd Wednesday Annual Arc • Oley
          </span>
          <h3 className="text-base font-extrabold text-white mt-0.5 flex items-center gap-2">
            <CalendarRange className="w-4 h-4 text-amber-400" />
            Roundtable Annual Program Calendar &amp; Breakout Arc
          </h3>
          <p className="text-xs text-slate-300 mt-0.5">
            Map monthly Roundtable themes and Cub / Scouts BSA breakout leads
            across the Scouting year (private commissioner notes never
            exported).
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <span className="px-2.5 py-1 rounded-full text-[11px] font-bold bg-emerald-950/80 text-emerald-300 border border-emerald-700/40">
            {ev.compactBadge}
          </span>
          <button
            type="button"
            onClick={async () => {
              await copyText(buildRtAnnualThemeScheduleText(state));
              onToast('Copied Frontier Roundtable Annual Theme Schedule');
            }}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-amber-500 hover:bg-amber-400 text-slate-950 text-xs font-extrabold transition"
          >
            <ClipboardCopy className="w-3.5 h-3.5" />
            Copy Annual Schedule
          </button>
        </div>
      </div>

      <button
        type="button"
        onClick={() =>
          onUpdateWave10({
            ...w10,
            rtAnnualCalendarPublishedToUnits:
              !w10.rtAnnualCalendarPublishedToUnits,
          })
        }
        className={`w-full px-3 py-2 rounded-xl text-xs font-bold border transition text-left ${
          w10.rtAnnualCalendarPublishedToUnits
            ? 'bg-emerald-500/20 text-emerald-200 border-emerald-500/40'
            : 'bg-[#0b1812] text-slate-300 border-emerald-900/50 hover:border-emerald-700'
        }`}
      >
        {w10.rtAnnualCalendarPublishedToUnits
          ? '✓ Annual Oley Roundtable Schedule Published to Frontier Unit Leaders'
          : '○ Mark Annual Oley Roundtable Schedule Published to Frontier Unit Leaders'}
      </button>

      <div className="grid grid-cols-1 sm:grid-cols-5 gap-2">
        <input
          type="text"
          value={monthLabel}
          onChange={(e) => setMonthLabel(e.target.value)}
          placeholder="Month (e.g., Sep 2027)"
          className="px-2.5 py-2 rounded-lg bg-[#0b1812] border border-emerald-900/60 text-xs text-white placeholder:text-slate-400"
        />
        <input
          type="text"
          value={coreTheme}
          onChange={(e) => setCoreTheme(e.target.value)}
          placeholder="Core RT theme"
          className="sm:col-span-2 px-2.5 py-2 rounded-lg bg-[#0b1812] border border-emerald-900/60 text-xs text-white placeholder:text-slate-400"
        />
        <input
          type="text"
          value={cubLead}
          onChange={(e) => setCubLead(e.target.value)}
          placeholder="Cub breakout lead"
          className="px-2.5 py-2 rounded-lg bg-[#0b1812] border border-emerald-900/60 text-xs text-white placeholder:text-slate-400"
        />
        <div className="flex gap-1.5">
          <input
            type="text"
            value={troopLead}
            onChange={(e) => setTroopLead(e.target.value)}
            placeholder="Troop lead"
            className="w-full px-2.5 py-2 rounded-lg bg-[#0b1812] border border-emerald-900/60 text-xs text-white placeholder:text-slate-400"
          />
          <button
            type="button"
            onClick={addThemeSlot}
            className="px-3 py-2 rounded-lg bg-amber-500 hover:bg-amber-400 text-slate-950 text-xs font-extrabold shrink-0"
          >
            + Add
          </button>
        </div>
      </div>

      {w10.rtAnnualThemes.length > 0 && (
        <div className="space-y-2">
          {w10.rtAnnualThemes.map((slot) => (
            <div
              key={slot.id}
              className="rounded-xl bg-[#0b1812] border border-emerald-900/50 p-3 flex flex-wrap items-center justify-between gap-2"
            >
              <div>
                <div className="text-xs font-extrabold text-white">
                  {slot.monthLabel} — {slot.coreTheme}
                </div>
                <div className="text-[11px] text-slate-300">
                  Cub Lead: {slot.cubBreakoutLead || 'TBD'} • Scouts BSA Lead:{' '}
                  {slot.troopBreakoutLead || 'TBD'}
                </div>
              </div>
              <div className="flex items-center gap-1.5">
                <button
                  type="button"
                  onClick={() => toggleConfirmed(slot.id)}
                  className={`px-2.5 py-1 rounded-lg text-[11px] font-bold border ${
                    slot.confirmed
                      ? 'bg-emerald-500/20 text-emerald-200 border-emerald-500/40'
                      : 'bg-[#13261d] text-slate-300 border-emerald-900/50'
                  }`}
                >
                  {slot.confirmed ? '✓ Confirmed' : 'Draft'}
                </button>
                <button
                  type="button"
                  aria-label={`Remove ${slot.monthLabel}`}
                  onClick={() => deleteSlot(slot.id)}
                  className="p-1.5 rounded-lg bg-rose-950/60 text-rose-300 hover:bg-rose-900/60"
                >
                  <Trash2 className="w-3.5 h-3.5" />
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
// 4. FRONTIER DISTRICT EVENT GEAR, PINEWOOD/KLONDIKE & TROPHY LOCKER INVENTORY
// ============================================================================

export const DistrictEventGearLockerCard: React.FC<{
  state: FieldhouseState;
  onUpdateWave10: (updated: Wave10OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateWave10, onToast }) => {
  const w10 = useMemo(() => resolveWave10Operations(state), [state]);
  const ev = useMemo(() => evaluateDistrictEventGearLocker(state), [state]);
  const locker = w10.districtEventGearLocker;

  const patchLocker = (patch: Partial<DistrictEventGearAndTrophyLocker>) => {
    onUpdateWave10({
      ...w10,
      districtEventGearLocker: {
        ...locker,
        ...patch,
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            District Equipment &amp; Perpetual Trophies
          </span>
          <h3 className="text-base font-extrabold text-white mt-0.5 flex items-center gap-2">
            <Archive className="w-4 h-4 text-amber-400" />
            District Event Gear, Track &amp; Perpetual Trophy Locker
          </h3>
          <p className="text-xs text-slate-300 mt-0.5">
            Track off-season custody for Klondike station signs, First Aid Meet
            moulage/splint kits, Pinewood timer/track notes, and Frontier
            perpetual trophies.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <span className="px-2.5 py-1 rounded-full text-[11px] font-bold bg-emerald-950/80 text-emerald-300 border border-emerald-700/40">
            {ev.compactBadge}
          </span>
          <button
            type="button"
            onClick={async () => {
              await copyText(buildDistrictEventGearLockerText(state));
              onToast('Copied District Gear & Trophy Inventory Brief');
            }}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-amber-500 hover:bg-amber-400 text-slate-950 text-xs font-extrabold transition"
          >
            <ClipboardCopy className="w-3.5 h-3.5" />
            Copy Gear Inventory
          </button>
        </div>
      </div>

      <div className="space-y-2">
        {(
          [
            [
              'klondikeSignsAndPolesStoredClean',
              'Klondike Station Signs, Boundary Poles & Sled Flags Stored Clean/Dry',
            ],
            [
              'firstAidManikinsAndKitsRestocked',
              'First Aid Meet Moulage Kits, Splints & Training Supplies Restocked',
            ],
            [
              'perpetualTrophiesEngravedAndReady',
              'Frontier Perpetual Trophies & Plaques Accounted For / Engraved',
            ],
          ] as const
        ).map(([field, label]) => {
          const checked = locker[field];
          return (
            <button
              key={field}
              type="button"
              onClick={() => patchLocker({ [field]: !checked })}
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

      <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
        <input
          type="text"
          value={locker.storageCustodianAdult}
          onChange={(e) =>
            patchLocker({ storageCustodianAdult: e.target.value })
          }
          placeholder="Adult gear custodian"
          className="px-3 py-2 rounded-lg bg-[#0b1812] border border-emerald-900/60 text-xs text-white placeholder:text-slate-400"
        />
        <input
          type="text"
          value={locker.storageLocationNote}
          onChange={(e) => patchLocker({ storageLocationNote: e.target.value })}
          placeholder="Storage locker / shed location"
          className="px-3 py-2 rounded-lg bg-[#0b1812] border border-emerald-900/60 text-xs text-white placeholder:text-slate-400"
        />
        <input
          type="text"
          value={locker.pinewoodTrackAndTimerStatusNote}
          onChange={(e) =>
            patchLocker({ pinewoodTrackAndTimerStatusNote: e.target.value })
          }
          placeholder="Track / timer / PA system note"
          className="px-3 py-2 rounded-lg bg-[#0b1812] border border-emerald-900/60 text-xs text-white placeholder:text-slate-400"
        />
      </div>
    </section>
  );
};

// ============================================================================
// 5. TROOP 377F COURT OF HONOR & FAMILY RECOGNITION NIGHT PLANNER
// ============================================================================

export const Troop377CourtOfHonorPlannerCard: React.FC<{
  state: FieldhouseState;
  onUpdateWave10: (updated: Wave10OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateWave10, onToast }) => {
  const w10 = useMemo(() => resolveWave10Operations(state), [state]);
  const ev = useMemo(() => evaluateTroop377CourtOfHonor(state), [state]);
  const coh = w10.troop377CourtOfHonor;

  const patchCoh = (patch: Partial<Troop377CourtOfHonorPlan>) => {
    onUpdateWave10({
      ...w10,
      troop377CourtOfHonor: {
        ...coh,
        ...patch,
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Troop 377F Special Events &amp; Recognition
          </span>
          <h3 className="text-base font-extrabold text-white mt-0.5 flex items-center gap-2">
            <Award className="w-4 h-4 text-amber-400" />
            Court of Honor &amp; Family Recognition Night Planner
          </h3>
          <p className="text-xs text-slate-300 mt-0.5">
            Coordinate Scout Shop advancement report pickup, SPL emcee &amp;
            flag rehearsal, and hospitality with Troop 377F Special Events leads
            (aggregate award counts only — zero youth PII).
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <span className="px-2.5 py-1 rounded-full text-[11px] font-bold bg-emerald-950/80 text-emerald-300 border border-emerald-700/40">
            {ev.compactBadge}
          </span>
          <button
            type="button"
            onClick={async () => {
              await copyText(buildTroop377CourtOfHonorText(state));
              onToast('Copied Troop 377F Court of Honor Checklist');
            }}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-amber-500 hover:bg-amber-400 text-slate-950 text-xs font-extrabold transition"
          >
            <ClipboardCopy className="w-3.5 h-3.5" />
            Copy CoH Checklist
          </button>
        </div>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
        <input
          type="text"
          value={coh.courtOfHonorDate}
          onChange={(e) => patchCoh({ courtOfHonorDate: e.target.value })}
          placeholder="Court of Honor date (e.g., 2027-03-18)"
          className="px-3 py-2 rounded-xl bg-[#0b1812] border border-emerald-900/60 text-xs text-white placeholder:text-slate-400"
        />

        <div className="rounded-xl bg-[#0b1812] border border-emerald-900/50 p-3 flex items-center justify-between">
          <span className="text-xs font-bold text-slate-200">
            Award Packets Packaged
          </span>
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={() =>
                patchCoh({
                  rankAndAwardPresentationsCount: Math.max(
                    0,
                    coh.rankAndAwardPresentationsCount - 1
                  ),
                })
              }
              className="p-1 rounded bg-emerald-950 text-slate-200 hover:bg-emerald-900"
            >
              <Minus className="w-3.5 h-3.5" />
            </button>
            <span className="text-sm font-extrabold text-amber-300 min-w-[1.5rem] text-center">
              {coh.rankAndAwardPresentationsCount}
            </span>
            <button
              type="button"
              onClick={() =>
                patchCoh({
                  rankAndAwardPresentationsCount:
                    coh.rankAndAwardPresentationsCount + 1,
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
          Special Events Lead:
        </span>
        {TROOP_377_SPECIAL_EVENT_CHAIRS.map((chair) => {
          const active = coh.eventChairAdult === chair;
          return (
            <button
              key={chair}
              type="button"
              onClick={() => patchCoh({ eventChairAdult: chair })}
              className={`px-2.5 py-1 rounded-full text-[11px] font-bold border transition ${
                active
                  ? 'bg-amber-500 text-slate-950 border-amber-400 font-extrabold'
                  : 'bg-[#0b1812] text-slate-300 border-emerald-900/50 hover:border-emerald-700'
              }`}
            >
              {chair}
            </button>
          );
        })}
      </div>

      <div className="space-y-2">
        {(
          [
            [
              'advancementReportAndCardsPurchased',
              'Scoutbook+ Advancement Report Filed & Pocket Certificates/Patches Purchased',
            ],
            [
              'youthEmceeAndFlagTeamRehearsed',
              'SPL / Youth Emcee Script, Candlelight & Color Guard Rehearsed',
            ],
            [
              'refreshmentsAndProgramPrinted',
              'Printed Family Programs, Tables & Fellowship Refreshments Set',
            ],
          ] as const
        ).map(([field, label]) => {
          const checked = coh[field];
          return (
            <button
              key={field}
              type="button"
              onClick={() => patchCoh({ [field]: !checked })}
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
// 6. TROOP 377F HEALTH FORM (AHMR) ANNUAL EXPIRATION & PRIVACY BINDER AUDIT
// ============================================================================

export const Troop377HealthBinderAuditCard: React.FC<{
  state: FieldhouseState;
  onUpdateWave10: (updated: Wave10OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateWave10, onToast }) => {
  const w10 = useMemo(() => resolveWave10Operations(state), [state]);
  const ev = useMemo(() => evaluateTroop377HealthBinder(state), [state]);
  const binder = w10.troop377HealthBinder;

  const patchBinder = (patch: Partial<Troop377HealthFormBinderAudit>) => {
    onUpdateWave10({
      ...w10,
      troop377HealthBinder: {
        ...binder,
        ...patch,
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Troop 377F Medical Readiness &amp; Privacy
          </span>
          <h3 className="text-base font-extrabold text-white mt-0.5 flex items-center gap-2">
            <HeartPulse className="w-4 h-4 text-amber-400" />
            AHMR Health-Form Binder &amp; 60-Day Expiration Audit
          </h3>
          <p className="text-xs text-slate-300 mt-0.5">
            Track aggregate current Parts A/B/C counts, forms expiring within 60
            days, and locked paper-binder privacy compliance (strictly zero
            individual youth or medical PII).
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <span className="px-2.5 py-1 rounded-full text-[11px] font-bold bg-emerald-950/80 text-emerald-300 border border-emerald-700/40">
            {ev.compactBadge}
          </span>
          <button
            type="button"
            onClick={async () => {
              await copyText(buildTroop377HealthBinderText(state));
              onToast('Copied Troop 377F AHMR Binder Audit');
            }}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-amber-500 hover:bg-amber-400 text-slate-950 text-xs font-extrabold transition"
          >
            <ClipboardCopy className="w-3.5 h-3.5" />
            Copy Binder Audit
          </button>
        </div>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
        <div className="rounded-xl bg-[#0b1812] border border-emerald-900/50 p-3 flex items-center justify-between">
          <span className="text-xs font-bold text-slate-200">
            Youth Current
          </span>
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={() =>
                patchBinder({
                  activeYouthFormsCurrentCount: Math.max(
                    0,
                    binder.activeYouthFormsCurrentCount - 1
                  ),
                })
              }
              className="p-1 rounded bg-emerald-950 text-slate-200 hover:bg-emerald-900"
            >
              <Minus className="w-3.5 h-3.5" />
            </button>
            <span className="text-sm font-extrabold text-white min-w-[1.5rem] text-center">
              {binder.activeYouthFormsCurrentCount}
            </span>
            <button
              type="button"
              onClick={() =>
                patchBinder({
                  activeYouthFormsCurrentCount:
                    binder.activeYouthFormsCurrentCount + 1,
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
            Adult Current
          </span>
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={() =>
                patchBinder({
                  activeAdultFormsCurrentCount: Math.max(
                    0,
                    binder.activeAdultFormsCurrentCount - 1
                  ),
                })
              }
              className="p-1 rounded bg-emerald-950 text-slate-200 hover:bg-emerald-900"
            >
              <Minus className="w-3.5 h-3.5" />
            </button>
            <span className="text-sm font-extrabold text-emerald-300 min-w-[1.5rem] text-center">
              {binder.activeAdultFormsCurrentCount}
            </span>
            <button
              type="button"
              onClick={() =>
                patchBinder({
                  activeAdultFormsCurrentCount:
                    binder.activeAdultFormsCurrentCount + 1,
                })
              }
              className="p-1 rounded bg-emerald-950 text-slate-200 hover:bg-emerald-900"
            >
              <Plus className="w-3.5 h-3.5" />
            </button>
          </div>
        </div>

        <div className="rounded-xl bg-[#0b1812] border border-emerald-900/50 p-3 flex items-center justify-between">
          <span className="text-xs font-bold text-amber-200">
            Expiring &lt;60d
          </span>
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={() =>
                patchBinder({
                  formsExpiringWithin60DaysCount: Math.max(
                    0,
                    binder.formsExpiringWithin60DaysCount - 1
                  ),
                })
              }
              className="p-1 rounded bg-emerald-950 text-slate-200 hover:bg-emerald-900"
            >
              <Minus className="w-3.5 h-3.5" />
            </button>
            <span className="text-sm font-extrabold text-amber-300 min-w-[1.5rem] text-center">
              {binder.formsExpiringWithin60DaysCount}
            </span>
            <button
              type="button"
              onClick={() =>
                patchBinder({
                  formsExpiringWithin60DaysCount:
                    binder.formsExpiringWithin60DaysCount + 1,
                })
              }
              className="p-1 rounded bg-emerald-950 text-slate-200 hover:bg-emerald-900"
            >
              <Plus className="w-3.5 h-3.5" />
            </button>
          </div>
        </div>
      </div>

      <input
        type="text"
        value={binder.medicalRecordsCoordinatorAdult}
        onChange={(e) =>
          patchBinder({ medicalRecordsCoordinatorAdult: e.target.value })
        }
        placeholder="Adult Medical Records Coordinator"
        className="w-full px-3 py-2 rounded-lg bg-[#0b1812] border border-emerald-900/60 text-xs text-white placeholder:text-slate-400"
      />

      <div className="space-y-2">
        {(
          [
            [
              'lockedPrivacyBinderVerified',
              'Locked / Controlled-Access Paper Binder Verified (No Unencrypted Scans)',
            ],
            [
              'campoutFirstAidKitAndEpiCheck',
              'Troop First-Aid Kit & Emergency Medication Carry Protocol Checked',
            ],
          ] as const
        ).map(([field, label]) => {
          const checked = binder[field];
          return (
            <button
              key={field}
              type="button"
              onClick={() => patchBinder({ [field]: !checked })}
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
// 7. 2027 DIGITAL SAFETY, GTA 10.0, INTERFAITH, CAMP PRIVACY & CHARTER REFEREE
// ============================================================================

export const InclusionAndRenewal2027RefereeCard: React.FC<{
  onToast: (msg: string) => void;
}> = ({ onToast }) => {
  const [selectedId, setSelectedId] = useState<string>(
    INCLUSION_AND_RENEWAL_2027_RULINGS[0].id
  );
  const ruling = useMemo(
    () => getInclusionAndRenewal2027Ruling(selectedId),
    [selectedId]
  );

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            SAFEguarding, Accommodations &amp; Charter Rules
          </span>
          <h3 className="text-base font-extrabold text-white mt-0.5 flex items-center gap-2">
            <Compass className="w-4 h-4 text-amber-400" />
            2027 Digital Devices, Special Needs, Interfaith, Facilities &amp; Charter Referee
          </h3>
          <p className="text-xs text-slate-300 mt-0.5">
            Instant offline rulings for youth digital/photo barriers, GTA 10.0
            accommodations, campout Scouts&apos; Own worship, shower/restroom
            privacy, and the Feb 2028 common charter cycle.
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
        {INCLUSION_AND_RENEWAL_2027_RULINGS.map((item) => {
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
