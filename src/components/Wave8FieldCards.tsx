import React, { useMemo, useState } from 'react';
import {
  ArrowLeftRight,
  ClipboardCopy,
  Coins,
  Heart,
  Mic,
  Minus,
  Plus,
  Scale,
  Store,
  Trash2,
  Waves,
} from 'lucide-react';
import {
  FieldhouseState,
  PairedSiblingBridgePlan,
  RtGuestSpeakerSlot,
  UnitInactiveOutreachCadence,
  Wave8OperationsState,
  Wave8UnitRetentionPlan,
} from '../types';
import {
  buildDistrictEventBudgetText,
  buildRtSpeakerDeskText,
  buildSiblingUnitBridgeBriefText,
  buildTroop377BoothChecklistText,
  buildTroop377HmsrSwimBriefText,
  buildUnitRetentionCoachingBrief,
  createEmptyUnitRetentionPlan,
  evaluateDistrictEventBudgetAndPatches,
  evaluatePortfolioRetentionReadiness,
  evaluateRtSpeakerAndHospitality,
  evaluateSiblingUnitBridges,
  evaluateTroop377BoothChecklist,
  evaluateTroop377HmsrSwimAndDietary,
  getGovernance2027Ruling,
  GOVERNANCE_2027_RULINGS,
  INACTIVE_OUTREACH_CADENCE_OPTIONS,
  resolveWave8Operations,
  TROOP_377_BOOTH_LEADS,
} from '../utils/wave8FieldSuite';

async function copyText(text: string): Promise<void> {
  try {
    await navigator.clipboard?.writeText(text);
  } catch {
    // Clipboard fallback safely ignored
  }
}

// ============================================================================
// 1. UNIT RETENTION, FAMILY PULSE & INACTIVE-SCOUT RE-ENGAGEMENT PLAN
// ============================================================================

export const UnitRetentionAndPulseCard: React.FC<{
  state: FieldhouseState;
  scopedUnitId?: string;
  onUpdateWave8: (updated: Wave8OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, scopedUnitId, onUpdateWave8, onToast }) => {
  const w8 = useMemo(() => resolveWave8Operations(state), [state]);
  const summary = useMemo(() => evaluatePortfolioRetentionReadiness(state), [state]);

  const visibleRows = useMemo(
    () =>
      scopedUnitId
        ? summary.rows.filter((r) => r.unitId === scopedUnitId)
        : summary.rows,
    [summary.rows, scopedUnitId]
  );

  const patchPlan = (unitId: string, patch: Partial<Wave8UnitRetentionPlan>) => {
    const existing =
      w8.unitRetentionByUnit[unitId] || createEmptyUnitRetentionPlan(unitId);
    onUpdateWave8({
      ...w8,
      unitRetentionByUnit: {
        ...w8.unitRetentionByUnit,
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
            Youth Retention &amp; Family Engagement
          </span>
          <h3 className="text-base font-extrabold flex items-center gap-2 mt-0.5">
            <Heart className="h-4 w-4 text-emerald-400" />
            Family Pulse Check &amp; 3-Absence Re-Engagement Cadence
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            {summary.compactBadge} • Aggregate counts only (confidential notes never exported)
          </p>
        </div>

        <button
          type="button"
          onClick={async () => {
            await copyText(buildUnitRetentionCoachingBrief(state, scopedUnitId));
            onToast('Copied unit-safe Retention & Family Engagement Brief');
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Retention Brief
        </button>
      </div>

      <div className="grid gap-3 md:grid-cols-2">
        {visibleRows.map((row) => (
          <div key={row.unitId} className="fieldhouse-subcard p-3.5 space-y-2.5">
            <div className="flex items-center justify-between gap-2">
              <span
                className={`text-sm font-extrabold ${
                  row.isProactiveRetentionReady ? 'text-emerald-300' : 'text-amber-300'
                }`}
              >
                {row.badgeLabel}
              </span>
              <span className="font-mono text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                Retention: {row.retentionMetricLabel}
              </span>
            </div>

            <div className="flex flex-wrap items-center justify-between gap-2">
              <button
                type="button"
                onClick={() =>
                  patchPlan(row.unitId, {
                    familyPulseCheckCompleted: !row.plan.familyPulseCheckCompleted,
                  })
                }
                className={`rounded-xl px-2.5 py-1.5 text-xs font-bold transition ${
                  row.plan.familyPulseCheckCompleted
                    ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-400/40'
                    : 'bg-white/5 text-slate-300 border border-white/10'
                }`}
              >
                {row.plan.familyPulseCheckCompleted
                  ? '✓ Family Pulse Done'
                  : 'Run Family Pulse Check'}
              </button>

              <div className="flex items-center gap-1.5 text-xs">
                <span className="font-bold">
                  Follow-Ups: {row.plan.familiesNeedingFollowUpCount}
                </span>
                <button
                  type="button"
                  onClick={() =>
                    patchPlan(row.unitId, {
                      familiesNeedingFollowUpCount: Math.max(
                        0,
                        row.plan.familiesNeedingFollowUpCount - 1
                      ),
                    })
                  }
                  className="fh-btn-tonal p-1"
                >
                  <Minus className="h-3 w-3" />
                </button>
                <button
                  type="button"
                  onClick={() =>
                    patchPlan(row.unitId, {
                      familiesNeedingFollowUpCount:
                        row.plan.familiesNeedingFollowUpCount + 1,
                    })
                  }
                  className="fh-btn-tonal p-1"
                >
                  <Plus className="h-3 w-3" />
                </button>
              </div>
            </div>

            <div className="flex flex-wrap gap-1.5">
              {INACTIVE_OUTREACH_CADENCE_OPTIONS.map((opt) => (
                <button
                  key={opt}
                  type="button"
                  onClick={() =>
                    patchPlan(row.unitId, {
                      inactiveOutreachCadence: opt as UnitInactiveOutreachCadence,
                    })
                  }
                  className={`rounded-lg px-2 py-1 text-[11px] font-bold ${
                    row.plan.inactiveOutreachCadence === opt
                      ? 'bg-amber-500 text-slate-950'
                      : 'bg-white/5 text-slate-300 border border-white/10'
                  }`}
                >
                  {opt}
                </button>
              ))}
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2 text-xs">
              <input
                type="text"
                placeholder="Adult Retention / Membership Lead"
                value={row.plan.retentionLeadAdult}
                onChange={(e) =>
                  patchPlan(row.unitId, { retentionLeadAdult: e.target.value })
                }
                className="rounded-lg border border-white/10 bg-black/25 px-2.5 py-1.5 text-xs"
              />
              <input
                type="text"
                placeholder="Program invite hook (e.g. Pinewood / Campout)"
                value={row.plan.programHighlightHookNote}
                onChange={(e) =>
                  patchPlan(row.unitId, { programHighlightHookNote: e.target.value })
                }
                className="rounded-lg border border-white/10 bg-black/25 px-2.5 py-1.5 text-xs"
              />
            </div>
          </div>
        ))}
      </div>
    </section>
  );
};

// ============================================================================
// 2. PAIRED 358 & 585 DEN CHIEF, GEAR-SHARE & JOINT CALENDAR BRIDGE
// ============================================================================

export const SiblingDenChiefAndGearBridgeCard: React.FC<{
  state: FieldhouseState;
  onUpdateWave8: (updated: Wave8OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateWave8, onToast }) => {
  const w8 = useMemo(() => resolveWave8Operations(state), [state]);
  const summary = useMemo(() => evaluateSiblingUnitBridges(state), [state]);

  const patchRow = (pairKey: string, patch: Partial<PairedSiblingBridgePlan>) => {
    const existing = w8.siblingBridgesByKey[pairKey];
    if (!existing) return;
    onUpdateWave8({
      ...w8,
      siblingBridgesByKey: {
        ...w8.siblingBridgesByKey,
        [pairKey]: {
          ...existing,
          ...patch,
          pairKey,
        },
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Pack-to-Troop Continuity &amp; Den Chiefs
          </span>
          <h3 className="text-base font-extrabold flex items-center gap-2 mt-0.5">
            <ArrowLeftRight className="h-4 w-4 text-amber-400" />
            Paired 358 / 585 &amp; Pack Den Chief, Gear-Share &amp; Joint Dates
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            {summary.compactBadge} • Aggregate Den Chief counts &amp; adult troop liaisons
          </p>
        </div>

        <button
          type="button"
          onClick={async () => {
            await copyText(buildSiblingUnitBridgeBriefText(state));
            onToast('Copied Pack-to-Troop Den Chief & Sibling Bridge Brief');
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Bridge Brief
        </button>
      </div>

      <div className="grid gap-3 md:grid-cols-2">
        {summary.rows.map((row) => (
          <div key={row.pairKey} className="fieldhouse-subcard p-3.5 space-y-2.5 text-xs">
            <div className="flex items-center justify-between gap-2">
              <span className="text-sm font-extrabold text-amber-300">{row.label}</span>
              <div className="flex items-center gap-1.5">
                <span className="font-bold">Den Chiefs: {row.denChiefsPlacedCount}</span>
                <button
                  type="button"
                  onClick={() =>
                    patchRow(row.pairKey, {
                      denChiefsPlacedCount: Math.max(0, row.denChiefsPlacedCount - 1),
                    })
                  }
                  className="fh-btn-tonal p-1"
                >
                  <Minus className="h-3 w-3" />
                </button>
                <button
                  type="button"
                  onClick={() =>
                    patchRow(row.pairKey, {
                      denChiefsPlacedCount: row.denChiefsPlacedCount + 1,
                    })
                  }
                  className="fh-btn-tonal p-1"
                >
                  <Plus className="h-3 w-3" />
                </button>
              </div>
            </div>

            <div className="flex flex-wrap gap-1.5">
              <button
                type="button"
                onClick={() =>
                  patchRow(row.pairKey, {
                    gearAndTrailerSharingAgreed: !row.gearAndTrailerSharingAgreed,
                  })
                }
                className={`rounded-xl px-2.5 py-1.5 text-xs font-bold ${
                  row.gearAndTrailerSharingAgreed
                    ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-400/40'
                    : 'bg-white/5 text-slate-300 border border-white/10'
                }`}
              >
                {row.gearAndTrailerSharingAgreed ? '✓ Gear-Share Active' : 'Gear-Share'}
              </button>

              <button
                type="button"
                onClick={() =>
                  patchRow(row.pairKey, {
                    jointCommitteeCheckInHeld: !row.jointCommitteeCheckInHeld,
                  })
                }
                className={`rounded-xl px-2.5 py-1.5 text-xs font-bold ${
                  row.jointCommitteeCheckInHeld
                    ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-400/40'
                    : 'bg-white/5 text-slate-300 border border-white/10'
                }`}
              >
                {row.jointCommitteeCheckInHeld ? '✓ Joint Key-3 Sync' : 'Joint Key-3 Sync'}
              </button>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
              <input
                type="date"
                aria-label={`${row.label} joint campfire or crossover date`}
                value={row.jointEventOrCrossoverDate}
                onChange={(e) =>
                  patchRow(row.pairKey, { jointEventOrCrossoverDate: e.target.value })
                }
                className="rounded-lg border border-white/10 bg-black/25 px-2.5 py-1.5 text-xs"
              />
              <input
                type="text"
                placeholder="Adult Troop Liaison"
                value={row.troopLiaisonAdult}
                onChange={(e) =>
                  patchRow(row.pairKey, { troopLiaisonAdult: e.target.value })
                }
                className="rounded-lg border border-white/10 bg-black/25 px-2.5 py-1.5 text-xs"
              />
            </div>
          </div>
        ))}
      </div>
    </section>
  );
};

// ============================================================================
// 3. OLEY ROUNDTABLE GUEST SPEAKER, COUNCIL REP & HOSPITALITY ROSTER
// ============================================================================

export const RtGuestSpeakerAndHospitalityCard: React.FC<{
  state: FieldhouseState;
  onUpdateWave8: (updated: Wave8OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateWave8, onToast }) => {
  const w8 = useMemo(() => resolveWave8Operations(state), [state]);
  const ev = useMemo(() => evaluateRtSpeakerAndHospitality(state), [state]);

  const [monthLabel, setMonthLabel] = useState('');
  const [speakerName, setSpeakerName] = useState('');
  const [roleLabel, setRoleLabel] = useState('');
  const [topic, setTopic] = useState('');
  const [minutes, setMinutes] = useState(10);

  const addSpeaker = () => {
    if (!speakerName.trim() && !topic.trim()) return;
    const slot: RtGuestSpeakerSlot = {
      id: `spk-${Date.now()}`,
      monthOrDateLabel: monthLabel.trim() || state.roundtable.nextMeetingDate || 'Next RT',
      speakerAdultName: speakerName.trim() || 'Guest Presenter',
      roleOrCommittee: roleLabel.trim() || 'Council / District Guest',
      segmentTopic: topic.trim() || 'Program Spotlight',
      allocatedMinutes: Math.max(2, minutes),
      materialsReceived: false,
      updatedAt: new Date().toISOString(),
    };
    onUpdateWave8({
      ...w8,
      rtGuestSpeakers: [slot, ...w8.rtGuestSpeakers],
    });
    setSpeakerName('');
    setTopic('');
    onToast('Added Oley Roundtable guest speaker slot');
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Christ Lutheran Church • 7:00 PM Roundtable
          </span>
          <h3 className="text-base font-extrabold flex items-center gap-2 mt-0.5">
            <Mic className="h-4 w-4 text-amber-400" />
            Guest Speakers, Council Reps &amp; Hall Hospitality Desk
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            {ev.compactBadge} • Private commissioner notes never included
          </p>
        </div>

        <button
          type="button"
          onClick={async () => {
            await copyText(buildRtSpeakerDeskText(state));
            onToast('Copied Roundtable Speaker & Hospitality Run-Sheet');
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Speaker Desk
        </button>
      </div>

      <div className="grid gap-2.5 sm:grid-cols-2 text-xs">
        <input
          type="text"
          placeholder="Church Unlock & Hall Setup Adult Lead"
          value={w8.rtChurchKeySetupLeadAdult}
          onChange={(e) =>
            onUpdateWave8({ ...w8, rtChurchKeySetupLeadAdult: e.target.value })
          }
          className="rounded-xl border border-white/10 bg-black/25 px-3 py-2 text-xs"
        />
        <button
          type="button"
          onClick={() =>
            onUpdateWave8({
              ...w8,
              rtCoffeeHospitalityReady: !w8.rtCoffeeHospitalityReady,
            })
          }
          className={`rounded-xl px-3 py-2 text-xs font-extrabold ${
            w8.rtCoffeeHospitalityReady
              ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-400/40'
              : 'bg-white/5 text-slate-300 border border-white/10'
          }`}
        >
          {w8.rtCoffeeHospitalityReady
            ? '✓ Coffee, Sign-In Table & Refreshments Ready'
            : 'Confirm Coffee & Sign-In Table'}
        </button>
      </div>

      <div className="fieldhouse-subcard p-3.5 space-y-2.5 text-xs">
        <div className="grid gap-2 sm:grid-cols-4">
          <input
            type="text"
            placeholder="Month/Date (e.g. Feb RT)"
            value={monthLabel}
            onChange={(e) => setMonthLabel(e.target.value)}
            className="rounded-lg border border-white/10 bg-black/25 px-2.5 py-1.5 text-xs"
          />
          <input
            type="text"
            placeholder="Adult Speaker Name"
            value={speakerName}
            onChange={(e) => setSpeakerName(e.target.value)}
            className="rounded-lg border border-white/10 bg-black/25 px-2.5 py-1.5 text-xs"
          />
          <input
            type="text"
            placeholder="Role (e.g. OA / Camping)"
            value={roleLabel}
            onChange={(e) => setRoleLabel(e.target.value)}
            className="rounded-lg border border-white/10 bg-black/25 px-2.5 py-1.5 text-xs"
          />
          <input
            type="text"
            placeholder="Segment Topic"
            value={topic}
            onChange={(e) => setTopic(e.target.value)}
            className="rounded-lg border border-white/10 bg-black/25 px-2.5 py-1.5 text-xs"
          />
        </div>
        <div className="flex items-center justify-between gap-2">
          <div className="flex items-center gap-1.5">
            <span className="font-bold">Allocated: {minutes} min</span>
            <button
              type="button"
              onClick={() => setMinutes((v) => Math.max(2, v - 2))}
              className="fh-btn-tonal px-2 py-0.5"
            >
              -2m
            </button>
            <button
              type="button"
              onClick={() => setMinutes((v) => v + 2)}
              className="fh-btn-tonal px-2 py-0.5"
            >
              +2m
            </button>
          </div>
          <button
            type="button"
            onClick={addSpeaker}
            className="fh-btn-primary inline-flex items-center gap-1 px-3 py-1.5 text-xs font-extrabold"
          >
            <Plus className="h-3.5 w-3.5" />
            Add Speaker
          </button>
        </div>
      </div>

      {w8.rtGuestSpeakers.length > 0 && (
        <div className="space-y-2">
          {w8.rtGuestSpeakers.map((s) => (
            <div
              key={s.id}
              className="fieldhouse-subcard p-3 flex flex-wrap items-center justify-between gap-2 text-xs"
            >
              <div>
                <div className="font-extrabold text-amber-200">
                  [{s.monthOrDateLabel}] {s.speakerAdultName} ({s.roleOrCommittee}) —{' '}
                  {s.allocatedMinutes}m
                </div>
                <div className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                  {s.segmentTopic}
                </div>
              </div>
              <div className="flex items-center gap-1.5">
                <button
                  type="button"
                  onClick={() =>
                    onUpdateWave8({
                      ...w8,
                      rtGuestSpeakers: w8.rtGuestSpeakers.map((item) =>
                        item.id === s.id
                          ? {
                              ...item,
                              materialsReceived: !item.materialsReceived,
                              updatedAt: new Date().toISOString(),
                            }
                          : item
                      ),
                    })
                  }
                  className={`rounded-lg px-2.5 py-1 text-[11px] font-bold ${
                    s.materialsReceived
                      ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-400/40'
                      : 'bg-white/5 text-slate-300 border border-white/10'
                  }`}
                >
                  {s.materialsReceived ? '✓ Handouts Ready' : 'Handouts Pending'}
                </button>
                <button
                  type="button"
                  aria-label="Remove guest speaker"
                  onClick={() =>
                    onUpdateWave8({
                      ...w8,
                      rtGuestSpeakers: w8.rtGuestSpeakers.filter((x) => x.id !== s.id),
                    })
                  }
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
// 4. DISTRICT EVENT BUDGET, FEE BREAK-EVEN & PATCH INVENTORY TRACKER
// ============================================================================

export const DistrictEventBudgetAndPatchesCard: React.FC<{
  state: FieldhouseState;
  onUpdateWave8: (updated: Wave8OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateWave8, onToast }) => {
  const w8 = useMemo(() => resolveWave8Operations(state), [state]);
  const b = w8.districtEventBudgetAndPatches;
  const ev = useMemo(() => evaluateDistrictEventBudgetAndPatches(state), [state]);

  const patchBud = (patch: Partial<typeof b>) => {
    onUpdateWave8({
      ...w8,
      districtEventBudgetAndPatches: {
        ...b,
        ...patch,
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            District Activities Fiscal &amp; Recognition
          </span>
          <h3 className="text-base font-extrabold flex items-center gap-2 mt-0.5">
            <Coins className="h-4 w-4 text-emerald-400" />
            Event Fee Break-Even, DE Budget &amp; Patch Inventory
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            {ev.compactBadge} • Revenue ${ev.projectedFeeRevenue.toFixed(0)} vs Cost $
            {b.estimatedSiteAndSupplyCostDollars.toFixed(0)}
          </p>
        </div>

        <button
          type="button"
          onClick={async () => {
            await copyText(buildDistrictEventBudgetText(state));
            onToast('Copied District Event Budget & Patch Brief');
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Event Budget
        </button>
      </div>

      <div className="grid gap-2.5 sm:grid-cols-2 text-xs">
        <input
          type="text"
          placeholder="Event Title (e.g. Frontier Klondike Derby)"
          value={b.eventTitle}
          onChange={(e) => patchBud({ eventTitle: e.target.value })}
          className="rounded-xl border border-white/10 bg-black/25 px-3 py-2 text-xs font-bold"
        />
        <input
          type="text"
          placeholder="Council Budget / DE Account Note"
          value={b.councilAccountCodeOrNote}
          onChange={(e) => patchBud({ councilAccountCodeOrNote: e.target.value })}
          className="rounded-xl border border-white/10 bg-black/25 px-3 py-2 text-xs"
        />
      </div>

      <div className="grid gap-2.5 sm:grid-cols-3 text-xs">
        <label className="fieldhouse-subcard p-3 space-y-1">
          <span style={{ color: 'var(--fh-ink-muted)' }}>Est. Participants</span>
          <input
            type="number"
            min={0}
            value={b.estimatedParticipantsCount}
            onChange={(e) =>
              patchBud({
                estimatedParticipantsCount: Math.max(0, Number(e.target.value) || 0),
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/25 px-2.5 py-1.5 font-bold"
          />
        </label>
        <label className="fieldhouse-subcard p-3 space-y-1">
          <span style={{ color: 'var(--fh-ink-muted)' }}>Fee / Participant ($)</span>
          <input
            type="number"
            min={0}
            step="0.5"
            value={b.perParticipantFeeDollars}
            onChange={(e) =>
              patchBud({
                perParticipantFeeDollars: Math.max(0, Number(e.target.value) || 0),
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/25 px-2.5 py-1.5 font-bold"
          />
        </label>
        <label className="fieldhouse-subcard p-3 space-y-1">
          <span style={{ color: 'var(--fh-ink-muted)' }}>Site &amp; Supply Cost ($)</span>
          <input
            type="number"
            min={0}
            value={b.estimatedSiteAndSupplyCostDollars}
            onChange={(e) =>
              patchBud({
                estimatedSiteAndSupplyCostDollars: Math.max(
                  0,
                  Number(e.target.value) || 0
                ),
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/25 px-2.5 py-1.5 font-bold"
          />
        </label>
      </div>

      <div className="grid gap-2.5 sm:grid-cols-2 text-xs">
        <label className="fieldhouse-subcard p-3 space-y-1">
          <span style={{ color: 'var(--fh-ink-muted)' }}>Patches Ordered</span>
          <input
            type="number"
            min={0}
            value={b.patchesOrderedCount}
            onChange={(e) =>
              patchBud({ patchesOrderedCount: Math.max(0, Number(e.target.value) || 0) })
            }
            className="w-full rounded-lg border border-white/10 bg-black/25 px-2.5 py-1.5 font-bold"
          />
        </label>
        <label className="fieldhouse-subcard p-3 space-y-1">
          <span style={{ color: 'var(--fh-ink-muted)' }}>Patches On Hand</span>
          <input
            type="number"
            min={0}
            value={b.patchesOnHandCount}
            onChange={(e) =>
              patchBud({ patchesOnHandCount: Math.max(0, Number(e.target.value) || 0) })
            }
            className="w-full rounded-lg border border-white/10 bg-black/25 px-2.5 py-1.5 font-bold"
          />
        </label>
      </div>

      <div className="flex flex-wrap gap-2">
        <button
          type="button"
          onClick={() => patchBud({ budgetSubmittedToDe: !b.budgetSubmittedToDe })}
          className={`rounded-xl px-3 py-2 text-xs font-extrabold ${
            b.budgetSubmittedToDe
              ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-400/40'
              : 'bg-white/5 text-slate-300 border border-white/10'
          }`}
        >
          {b.budgetSubmittedToDe ? '✓ Budget Submitted to DE' : 'Mark Submitted to DE'}
        </button>

        <button
          type="button"
          onClick={() => patchBud({ ribbonsAndAwardsReady: !b.ribbonsAndAwardsReady })}
          className={`rounded-xl px-3 py-2 text-xs font-extrabold ${
            b.ribbonsAndAwardsReady
              ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-400/40'
              : 'bg-white/5 text-slate-300 border border-white/10'
          }`}
        >
          {b.ribbonsAndAwardsReady
            ? '✓ Patrol Ribbons & Certificates Ready'
            : 'Verify Ribbons & Certificates'}
        </button>
      </div>
    </section>
  );
};

// ============================================================================
// 5. TROOP 377F STOREFRONT / BOOTH SAFETY & DUAL-ADULT CASH CUSTODY
// ============================================================================

export const Troop377StorefrontBoothCard: React.FC<{
  state: FieldhouseState;
  onUpdateWave8: (updated: Wave8OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateWave8, onToast }) => {
  const w8 = useMemo(() => resolveWave8Operations(state), [state]);
  const b = w8.troop377BoothChecklist;
  const ev = useMemo(() => evaluateTroop377BoothChecklist(state), [state]);

  const patchBooth = (patch: Partial<typeof b>) => {
    onUpdateWave8({
      ...w8,
      troop377BoothChecklist: {
        ...b,
        ...patch,
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Troop 377F Storefront &amp; Pickup Table Safety
          </span>
          <h3 className="text-base font-extrabold flex items-center gap-2 mt-0.5">
            <Store className="h-4 w-4 text-amber-400" />
            Fundraiser Booth Two-Deep &amp; Dual-Adult Cash Custody
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            {ev.compactBadge} • Two-deep leadership &amp; dual cash sign-off
          </p>
        </div>

        <button
          type="button"
          onClick={async () => {
            await copyText(buildTroop377BoothChecklistText(state));
            onToast('Copied Troop 377F Storefront & Booth Checklist');
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Booth Checklist
        </button>
      </div>

      <div className="grid gap-2.5 sm:grid-cols-2 text-xs">
        <input
          type="text"
          placeholder="Booth / Pickup Location (e.g. Fellowship Hall)"
          value={b.venueLocationLabel}
          onChange={(e) => patchBooth({ venueLocationLabel: e.target.value })}
          className="rounded-xl border border-white/10 bg-black/25 px-3 py-2 text-xs"
        />
        <label className="flex items-center justify-between rounded-xl border border-white/10 bg-black/25 px-3 py-2">
          <span>Starting Change Bank ($):</span>
          <input
            type="number"
            min={0}
            value={b.changeBankStartingDollars}
            onChange={(e) =>
              patchBooth({
                changeBankStartingDollars: Math.max(0, Number(e.target.value) || 0),
              })
            }
            className="w-24 rounded bg-black/40 px-2 py-1 text-right font-bold"
          />
        </label>
      </div>

      <div className="flex flex-wrap gap-1.5">
        {TROOP_377_BOOTH_LEADS.map((lead) => (
          <button
            key={lead}
            type="button"
            onClick={() => patchBooth({ boothShiftLeadAdult: lead })}
            className={`rounded-lg px-2.5 py-1 text-xs font-bold ${
              b.boothShiftLeadAdult === lead
                ? 'bg-amber-500 text-slate-950'
                : 'bg-white/5 text-slate-300 border border-white/10'
            }`}
          >
            {lead}
          </button>
        ))}
      </div>

      <div className="flex flex-wrap gap-2">
        <button
          type="button"
          onClick={() =>
            patchBooth({
              twoDeepAdultCashCustodiansConfirmed:
                !b.twoDeepAdultCashCustodiansConfirmed,
            })
          }
          className={`rounded-xl px-3 py-2 text-xs font-extrabold ${
            b.twoDeepAdultCashCustodiansConfirmed
              ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-400/40'
              : 'bg-white/5 text-slate-300 border border-white/10'
          }`}
        >
          {b.twoDeepAdultCashCustodiansConfirmed
            ? '✓ 2-Deep & Dual Cash Custodians'
            : 'Confirm 2-Deep & Cash Custodians'}
        </button>

        <button
          type="button"
          onClick={() =>
            patchBooth({
              councilMoneyEarningPermitOnHand: !b.councilMoneyEarningPermitOnHand,
            })
          }
          className={`rounded-xl px-3 py-2 text-xs font-extrabold ${
            b.councilMoneyEarningPermitOnHand
              ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-400/40'
              : 'bg-white/5 text-slate-300 border border-white/10'
          }`}
        >
          {b.councilMoneyEarningPermitOnHand
            ? '✓ Council Money-Earning App On Hand'
            : 'Verify Money-Earning App'}
        </button>

        <button
          type="button"
          onClick={() =>
            patchBooth({ digitalQrPaymentTested: !b.digitalQrPaymentTested })
          }
          className={`rounded-xl px-3 py-2 text-xs font-extrabold ${
            b.digitalQrPaymentTested
              ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-400/40'
              : 'bg-white/5 text-slate-300 border border-white/10'
          }`}
        >
          {b.digitalQrPaymentTested ? '✓ QR / Payment Tested' : 'Test QR / Payment'}
        </button>

        <button
          type="button"
          onClick={() =>
            patchBooth({
              youthCourtesyAndSafetyBriefed: !b.youthCourtesyAndSafetyBriefed,
            })
          }
          className={`rounded-xl px-3 py-2 text-xs font-extrabold ${
            b.youthCourtesyAndSafetyBriefed
              ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-400/40'
              : 'bg-white/5 text-slate-300 border border-white/10'
          }`}
        >
          {b.youthCourtesyAndSafetyBriefed
            ? '✓ Parking-Lot & Courtesy Briefed'
            : 'Brief Youth Safety & Courtesy'}
        </button>
      </div>
    </section>
  );
};

// ============================================================================
// 6. TROOP 377F HMSR PRE-CAMP SWIM CHECK & DINING HALL READINESS
// ============================================================================

export const Troop377HmsrSwimAndDietaryCard: React.FC<{
  state: FieldhouseState;
  onUpdateWave8: (updated: Wave8OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateWave8, onToast }) => {
  const w8 = useMemo(() => resolveWave8Operations(state), [state]);
  const s = w8.troop377HmsrSwimAndDietary;
  const ev = useMemo(() => evaluateTroop377HmsrSwimAndDietary(state), [state]);

  const patchSwim = (patch: Partial<typeof s>) => {
    onUpdateWave8({
      ...w8,
      troop377HmsrSwimAndDietary: {
        ...s,
        ...patch,
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            HMSR Sunday Check-In Accelerator
          </span>
          <h3 className="text-base font-extrabold flex items-center gap-2 mt-0.5">
            <Waves className="h-4 w-4 text-sky-400" />
            Pre-Camp Swim Checks, Dietary Count &amp; Camperships
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            {ev.compactBadge} • Aggregate counts only (zero youth names or medical PII)
          </p>
        </div>

        <button
          type="button"
          onClick={async () => {
            await copyText(buildTroop377HmsrSwimBriefText(state));
            onToast('Copied Troop 377F HMSR Swim Check & Dining Hall Brief');
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Pre-Camp Brief
        </button>
      </div>

      <div className="grid gap-3 sm:grid-cols-2">
        <div className="fieldhouse-subcard p-3 flex items-center justify-between text-xs">
          <span className="font-bold">
            Pre-Camp Swim Checks: {s.preCampSwimChecksCompletedCount}
            {ev.totalCampersExpected > 0 ? ` / ${ev.totalCampersExpected}` : ''}
          </span>
          <div className="flex gap-1.5">
            <button
              type="button"
              onClick={() =>
                patchSwim({
                  preCampSwimChecksCompletedCount: Math.max(
                    0,
                    s.preCampSwimChecksCompletedCount - 1
                  ),
                })
              }
              className="fh-btn-tonal p-1.5"
            >
              <Minus className="h-3.5 w-3.5" />
            </button>
            <button
              type="button"
              onClick={() =>
                patchSwim({
                  preCampSwimChecksCompletedCount:
                    s.preCampSwimChecksCompletedCount + 1,
                })
              }
              className="fh-btn-tonal p-1.5"
            >
              <Plus className="h-3.5 w-3.5" />
            </button>
          </div>
        </div>

        <div className="fieldhouse-subcard p-3 flex items-center justify-between text-xs">
          <span className="font-bold">
            Dining Hall Dietary Forms: {s.diningHallDietaryFormsSubmittedCount}
          </span>
          <div className="flex gap-1.5">
            <button
              type="button"
              onClick={() =>
                patchSwim({
                  diningHallDietaryFormsSubmittedCount: Math.max(
                    0,
                    s.diningHallDietaryFormsSubmittedCount - 1
                  ),
                })
              }
              className="fh-btn-tonal p-1.5"
            >
              <Minus className="h-3.5 w-3.5" />
            </button>
            <button
              type="button"
              onClick={() =>
                patchSwim({
                  diningHallDietaryFormsSubmittedCount:
                    s.diningHallDietaryFormsSubmittedCount + 1,
                })
              }
              className="fh-btn-tonal p-1.5"
            >
              <Plus className="h-3.5 w-3.5" />
            </button>
          </div>
        </div>
      </div>

      <div className="grid gap-2.5 sm:grid-cols-2 text-xs">
        <input
          type="date"
          aria-label="Pre-camp swim test date"
          value={s.preCampSwimTestDate}
          onChange={(e) => patchSwim({ preCampSwimTestDate: e.target.value })}
          className="rounded-xl border border-white/10 bg-black/25 px-3 py-2 text-xs"
        />
        <input
          type="text"
          placeholder="Adult Swim Check Coordinator"
          value={s.swimCheckCoordinatorAdult}
          onChange={(e) => patchSwim({ swimCheckCoordinatorAdult: e.target.value })}
          className="rounded-xl border border-white/10 bg-black/25 px-3 py-2 text-xs"
        />
      </div>

      <div className="flex flex-wrap gap-2">
        <button
          type="button"
          onClick={() =>
            patchSwim({
              campershipApplicationsSubmitted: !s.campershipApplicationsSubmitted,
            })
          }
          className={`rounded-xl px-3 py-2 text-xs font-extrabold ${
            s.campershipApplicationsSubmitted
              ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-400/40'
              : 'bg-white/5 text-slate-300 border border-white/10'
          }`}
        >
          {s.campershipApplicationsSubmitted
            ? '✓ Camperships Submitted'
            : 'Check Campership Deadlines'}
        </button>

        <button
          type="button"
          onClick={() =>
            patchSwim({
              tradingPostAndFeeGuidanceShared: !s.tradingPostAndFeeGuidanceShared,
            })
          }
          className={`rounded-xl px-3 py-2 text-xs font-extrabold ${
            s.tradingPostAndFeeGuidanceShared
              ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-400/40'
              : 'bg-white/5 text-slate-300 border border-white/10'
          }`}
        >
          {s.tradingPostAndFeeGuidanceShared
            ? '✓ Packing & Trading Post Guide Shared'
            : 'Share Packing & Trading Post Guide'}
        </button>
      </div>
    </section>
  );
};

// ============================================================================
// 7. 2027 YOUTH LEADERSHIP, BOARDS OF REVIEW, CUB DO-YOUR-BEST & OA REFEREE
// ============================================================================

export const GovernanceAndCeremonies2027RefereeCard: React.FC<{
  onToast: (msg: string) => void;
}> = ({ onToast }) => {
  const [selectedId, setSelectedId] = useState<string>(GOVERNANCE_2027_RULINGS[0].id);
  const ruling = useMemo(() => getGovernance2027Ruling(selectedId), [selectedId]);

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            2027 Advancement &amp; Youth Leadership Referee
          </span>
          <h3 className="text-base font-extrabold flex items-center gap-2 mt-0.5">
            <Scale className="h-4 w-4 text-amber-400" />
            PLC Patrol Method, Rank BORs, Cub &ldquo;Do Your Best&rdquo; &amp; OA Quorum
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            Offline GTA &amp; GTSS verdicts for unit committees, pack nights &amp; Courts of Honor
          </p>
        </div>

        <button
          type="button"
          onClick={async () => {
            await copyText(`${ruling.leaderShareText}\n(${ruling.citation})`);
            onToast(`Copied "${ruling.shortTitle}" ruling`);
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Ruling
        </button>
      </div>

      <div className="flex flex-wrap gap-1.5">
        {GOVERNANCE_2027_RULINGS.map((item) => (
          <button
            key={item.id}
            type="button"
            onClick={() => setSelectedId(item.id)}
            className={`rounded-xl px-3 py-1.5 text-xs font-extrabold transition ${
              selectedId === item.id
                ? 'bg-amber-500 text-slate-950 shadow'
                : 'bg-white/5 text-slate-200 border border-white/10'
            }`}
          >
            {item.shortTitle}
          </button>
        ))}
      </div>

      <div className="fieldhouse-subcard p-4 space-y-2">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-emerald-300">
            {ruling.categoryLabel}
          </span>
          <span className="rounded-full bg-amber-500/20 border border-amber-400/40 px-2.5 py-0.5 text-[11px] font-extrabold text-amber-200">
            {ruling.verdictBadge}
          </span>
        </div>
        <p className="text-xs leading-relaxed">{ruling.rulingSummary}</p>
        <p className="text-[11px] font-semibold" style={{ color: 'var(--fh-ink-muted)' }}>
          Citation: {ruling.citation}
        </p>
      </div>
    </section>
  );
};
