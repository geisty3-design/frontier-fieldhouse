import React, { useMemo, useState } from 'react';
import {
  Award,
  Building2,
  CheckCircle2,
  ClipboardCheck,
  ClipboardCopy,
  Flame,
  HeartHandshake,
  Minus,
  Plus,
  Scale,
  Trash2,
  Trees,
  Users,
} from 'lucide-react';
import {
  DcHuddleActionItem,
  FieldhouseState,
  Troop377ServiceProjectEntry,
  UnitRecognitionCadenceStatus,
  Wave7OperationsState,
  Wave7UnitAdvancementAndCharterPlan,
} from '../types';
import {
  buildCharterPartnerStewardshipSummaryText,
  buildDcHuddleActionSummaryText,
  buildDistrictEventAfterActionText,
  buildTroop377CommissaryBriefText,
  buildTroop377ServiceSummaryText,
  buildUnitAdvancementCoachingBrief,
  computeProjectTotalHours,
  createEmptyUnitAdvancementAndCharterPlan,
  DC_HUDDLE_OWNERS,
  DC_HUDDLE_UNIT_TARGETS,
  evaluateDcHuddleActions,
  evaluateDistrictEventAfterAction,
  evaluatePortfolioAdvancementRhythm,
  evaluatePortfolioCharterStewardship,
  evaluateTroop377CommissarySafety,
  evaluateTroop377ServiceHours,
  getOutdoorHazards2027Ruling,
  OUTDOOR_HAZARDS_2027_RULINGS,
  RECOGNITION_CADENCE_OPTIONS,
  resolveWave7Operations,
  TROOP_377_SERVICE_LEADS,
} from '../utils/wave7FieldSuite';

async function copyText(text: string): Promise<void> {
  try {
    await navigator.clipboard?.writeText(text);
  } catch {
    // Clipboard fallback safely ignored
  }
}

// ============================================================================
// 1. UNIT ADVANCEMENT, SCOUTBOOK PLUS & RECOGNITION RHYTHM
// ============================================================================

export const UnitAdvancementAndScoutbookCard: React.FC<{
  state: FieldhouseState;
  scopedUnitId?: string;
  onUpdateWave7: (updated: Wave7OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, scopedUnitId, onUpdateWave7, onToast }) => {
  const w7 = useMemo(() => resolveWave7Operations(state), [state]);
  const summary = useMemo(() => evaluatePortfolioAdvancementRhythm(state), [state]);

  const visibleRows = useMemo(
    () =>
      scopedUnitId
        ? summary.rows.filter((r) => r.unitId === scopedUnitId)
        : summary.rows,
    [summary.rows, scopedUnitId]
  );

  const patchPlan = (
    unitId: string,
    patch: Partial<Wave7UnitAdvancementAndCharterPlan>
  ) => {
    const existing =
      w7.unitAdvancementAndCharterByUnit[unitId] ||
      createEmptyUnitAdvancementAndCharterPlan(unitId);
    onUpdateWave7({
      ...w7,
      unitAdvancementAndCharterByUnit: {
        ...w7.unitAdvancementAndCharterByUnit,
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
            Advancement &amp; Youth Leadership Rhythm
          </span>
          <h3 className="text-base font-extrabold flex items-center gap-2 mt-0.5">
            <Award className="h-4 w-4 text-amber-400" />
            Scoutbook Plus, Recognition Cadence &amp; Den Chiefs / PLC
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            {summary.compactBadge} • Confidential coaching notes never included in exports
          </p>
        </div>

        <button
          type="button"
          onClick={async () => {
            await copyText(buildUnitAdvancementCoachingBrief(state, scopedUnitId));
            onToast('Copied unit-safe Advancement & Recognition Coaching Brief');
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Advancement Brief
        </button>
      </div>

      <div className="grid gap-3 md:grid-cols-2">
        {visibleRows.map((row) => (
          <div key={row.unitId} className="fieldhouse-subcard p-3.5 space-y-2.5">
            <div className="flex items-center justify-between gap-2">
              <span
                className={`text-sm font-extrabold ${
                  row.isAdvancementRhythmHealthy ? 'text-emerald-300' : 'text-amber-300'
                }`}
              >
                {row.badgeLabel}
              </span>
              <span className="font-mono text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                Adv/Leadership: {row.advancementMetricLabel}
              </span>
            </div>

            <div className="flex flex-wrap gap-1.5">
              <button
                type="button"
                onClick={() =>
                  patchPlan(row.unitId, {
                    scoutbookPlusSynced: !row.plan.scoutbookPlusSynced,
                  })
                }
                className={`rounded-xl px-2.5 py-1.5 text-xs font-bold transition ${
                  row.plan.scoutbookPlusSynced
                    ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-400/40'
                    : 'bg-white/5 text-slate-300 border border-white/10'
                }`}
              >
                {row.plan.scoutbookPlusSynced ? '✓ Scoutbook+ Current' : 'Verify Scoutbook+'}
              </button>

              <button
                type="button"
                onClick={() =>
                  patchPlan(row.unitId, {
                    youthLeadershipOrDenChiefActive:
                      !row.plan.youthLeadershipOrDenChiefActive,
                  })
                }
                className={`rounded-xl px-2.5 py-1.5 text-xs font-bold transition ${
                  row.plan.youthLeadershipOrDenChiefActive
                    ? 'bg-sky-500/20 text-sky-300 border border-sky-400/40'
                    : 'bg-white/5 text-slate-300 border border-white/10'
                }`}
              >
                {row.program === 'Pack'
                  ? row.plan.youthLeadershipOrDenChiefActive
                    ? '✓ Den Chiefs Active'
                    : 'Den Chief Support'
                  : row.plan.youthLeadershipOrDenChiefActive
                    ? '✓ PLC / ILST Active'
                    : 'PLC / ILST Check'}
              </button>
            </div>

            <div className="flex flex-wrap gap-1.5">
              {RECOGNITION_CADENCE_OPTIONS.map((cadence) => (
                <button
                  key={cadence}
                  type="button"
                  onClick={() =>
                    patchPlan(row.unitId, {
                      recognitionCadenceStatus: cadence as UnitRecognitionCadenceStatus,
                    })
                  }
                  className={`rounded-lg px-2 py-1 text-[11px] font-bold ${
                    row.plan.recognitionCadenceStatus === cadence
                      ? 'bg-amber-500 text-slate-950'
                      : 'bg-white/5 text-slate-300 border border-white/10'
                  }`}
                >
                  {cadence}
                </button>
              ))}
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2 text-xs">
              <input
                type="date"
                aria-label={`${row.badgeLabel} next Pack Night or Court of Honor date`}
                value={row.plan.nextCelebrationDate}
                onChange={(e) =>
                  patchPlan(row.unitId, { nextCelebrationDate: e.target.value })
                }
                className="rounded-lg border border-white/10 bg-black/25 px-2.5 py-1.5 text-xs"
              />
              <input
                type="text"
                placeholder="Adult Advancement Chair"
                value={row.plan.advancementChairAdult}
                onChange={(e) =>
                  patchPlan(row.unitId, { advancementChairAdult: e.target.value })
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
// 2. CHARTERED ORGANIZATION ANNUAL RELATIONSHIP & SCOUTING SUNDAY PLAN
// ============================================================================

export const CharteredOrgStewardshipCard: React.FC<{
  state: FieldhouseState;
  onUpdateWave7: (updated: Wave7OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateWave7, onToast }) => {
  const w7 = useMemo(() => resolveWave7Operations(state), [state]);
  const summary = useMemo(() => evaluatePortfolioCharterStewardship(state), [state]);

  const patchPlan = (
    unitId: string,
    patch: Partial<Wave7UnitAdvancementAndCharterPlan>
  ) => {
    const existing =
      w7.unitAdvancementAndCharterByUnit[unitId] ||
      createEmptyUnitAdvancementAndCharterPlan(unitId);
    onUpdateWave7({
      ...w7,
      unitAdvancementAndCharterByUnit: {
        ...w7.unitAdvancementAndCharterByUnit,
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
            Charter Partner &amp; COR Relationship
          </span>
          <h3 className="text-base font-extrabold flex items-center gap-2 mt-0.5">
            <Building2 className="h-4 w-4 text-emerald-400" />
            Chartered Organization Stewardship &amp; Scout Sunday Plan
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            {summary.compactBadge} • Annual partner thank-you, facility check &amp; service day
          </p>
        </div>

        <button
          type="button"
          onClick={async () => {
            await copyText(buildCharterPartnerStewardshipSummaryText(state));
            onToast('Copied 6-Unit Charter Partner Stewardship Summary');
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Charter Summary
        </button>
      </div>

      <div className="grid gap-3 md:grid-cols-2">
        {summary.rows.map((row) => (
          <div key={row.unitId} className="fieldhouse-subcard p-3.5 space-y-2.5">
            <div className="flex items-center justify-between gap-2">
              <span
                className={`text-sm font-extrabold ${
                  row.isCharterPartnerReady ? 'text-emerald-300' : 'text-amber-300'
                }`}
              >
                {row.badgeLabel}
              </span>
              <span className="truncate text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                {row.charteredOrgLabel} • COR: {row.corNameLabel}
              </span>
            </div>

            <div className="flex flex-wrap gap-1.5">
              <button
                type="button"
                onClick={() =>
                  patchPlan(row.unitId, {
                    annualReportPresentedToCharter:
                      !row.plan.annualReportPresentedToCharter,
                  })
                }
                className={`rounded-xl px-2.5 py-1.5 text-xs font-bold transition ${
                  row.plan.annualReportPresentedToCharter
                    ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-400/40'
                    : 'bg-white/5 text-slate-300 border border-white/10'
                }`}
              >
                {row.plan.annualReportPresentedToCharter
                  ? '✓ Annual Report Shared'
                  : 'Annual Report to COR'}
              </button>

              <button
                type="button"
                onClick={() =>
                  patchPlan(row.unitId, {
                    facilityWalkthroughVerified: !row.plan.facilityWalkthroughVerified,
                  })
                }
                className={`rounded-xl px-2.5 py-1.5 text-xs font-bold transition ${
                  row.plan.facilityWalkthroughVerified
                    ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-400/40'
                    : 'bg-white/5 text-slate-300 border border-white/10'
                }`}
              >
                {row.plan.facilityWalkthroughVerified
                  ? '✓ Space Walkthrough'
                  : 'Verify Meeting Space'}
              </button>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2 text-xs">
              <input
                type="date"
                aria-label={`${row.badgeLabel} Scout Sunday or Charter Partner service date`}
                value={row.plan.serviceOrScoutSundayDate}
                onChange={(e) =>
                  patchPlan(row.unitId, { serviceOrScoutSundayDate: e.target.value })
                }
                className="rounded-lg border border-white/10 bg-black/25 px-2.5 py-1.5 text-xs"
              />
              <input
                type="text"
                placeholder="Stewardship / thank-you note"
                value={row.plan.charterPartnerGratitudeNote}
                onChange={(e) =>
                  patchPlan(row.unitId, { charterPartnerGratitudeNote: e.target.value })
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
// 3. 6:15 PM DISTRICT COMMISSIONER HUDDLE ACTION & ESCALATION TRACKER
// ============================================================================

export const DcHuddleActionTrackerCard: React.FC<{
  state: FieldhouseState;
  onUpdateWave7: (updated: Wave7OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateWave7, onToast }) => {
  const w7 = useMemo(() => resolveWave7Operations(state), [state]);
  const ev = useMemo(() => evaluateDcHuddleActions(state), [state]);

  const [draftOwner, setDraftOwner] = useState<string>('Chad Geist');
  const [draftTarget, setDraftTarget] = useState<string>('All Frontier');
  const [draftTopic, setDraftTopic] = useState<string>('');
  const [draftDue, setDraftDue] = useState<string>('');

  const addAction = () => {
    if (!draftTopic.trim()) return;
    const item: DcHuddleActionItem = {
      id: `dch-${Date.now()}`,
      owner: draftOwner,
      targetUnitCode: draftTarget,
      topicSummary: draftTopic.trim(),
      dueDate: draftDue,
      resolved: false,
      updatedAt: new Date().toISOString(),
    };
    onUpdateWave7({
      ...w7,
      dcHuddleActions: [item, ...w7.dcHuddleActions],
    });
    setDraftTopic('');
    setDraftDue('');
    onToast(`Added 6:15 PM DC huddle action for ${draftOwner}`);
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            6:15 PM Oley Commissioner Huddle
          </span>
          <h3 className="text-base font-extrabold flex items-center gap-2 mt-0.5">
            <Users className="h-4 w-4 text-amber-400" />
            DC &amp; DE Huddle Action Tracker (Andy Rimby &amp; Abby Wertman)
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            {ev.compactBadge} • Roster sync follow-ups &amp; district commissioner action items
          </p>
        </div>

        <button
          type="button"
          onClick={async () => {
            await copyText(buildDcHuddleActionSummaryText(state));
            onToast('Copied 6:15 PM DC Huddle Action Summary');
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Huddle Summary
        </button>
      </div>

      <div className="grid gap-2.5 sm:grid-cols-2 text-xs">
        <input
          type="text"
          placeholder="Roster / my.scouting sync items for Abby & Andy"
          value={w7.dcCouncilSyncWinsNote}
          onChange={(e) =>
            onUpdateWave7({ ...w7, dcCouncilSyncWinsNote: e.target.value })
          }
          className="rounded-xl border border-white/10 bg-black/25 px-3 py-2 text-xs"
        />
        <input
          type="text"
          placeholder="Upcoming Frontier calendar heads-up"
          value={w7.dcCalendarHeadsUpNote}
          onChange={(e) =>
            onUpdateWave7({ ...w7, dcCalendarHeadsUpNote: e.target.value })
          }
          className="rounded-xl border border-white/10 bg-black/25 px-3 py-2 text-xs"
        />
      </div>

      <div className="fieldhouse-subcard p-3.5 space-y-2.5">
        <div className="flex flex-wrap gap-1.5">
          {DC_HUDDLE_OWNERS.map((owner) => (
            <button
              key={owner}
              type="button"
              onClick={() => setDraftOwner(owner)}
              className={`rounded-lg px-2.5 py-1 text-xs font-bold ${
                draftOwner === owner
                  ? 'bg-amber-500 text-slate-950'
                  : 'bg-white/5 text-slate-300 border border-white/10'
              }`}
            >
              {owner}
            </button>
          ))}
        </div>

        <div className="flex flex-wrap gap-1.5">
          {DC_HUDDLE_UNIT_TARGETS.map((code) => (
            <button
              key={code}
              type="button"
              onClick={() => setDraftTarget(code)}
              className={`rounded-lg px-2 py-1 text-[11px] font-bold ${
                draftTarget === code
                  ? 'bg-emerald-500/25 text-emerald-200 border border-emerald-400/40'
                  : 'bg-white/5 text-slate-300 border border-white/10'
              }`}
            >
              {code}
            </button>
          ))}
        </div>

        <div className="grid gap-2 sm:grid-cols-12 items-center">
          <input
            type="text"
            placeholder="Action item (no youth PII — e.g. Confirm paid renewal sync)"
            value={draftTopic}
            onChange={(e) => setDraftTopic(e.target.value)}
            className="sm:col-span-7 rounded-lg border border-white/10 bg-black/25 px-3 py-1.5 text-xs"
          />
          <input
            type="date"
            aria-label="Huddle action due date"
            value={draftDue}
            onChange={(e) => setDraftDue(e.target.value)}
            className="sm:col-span-3 rounded-lg border border-white/10 bg-black/25 px-2.5 py-1.5 text-xs"
          />
          <button
            type="button"
            onClick={addAction}
            className="sm:col-span-2 fh-btn-primary inline-flex items-center justify-center gap-1 px-3 py-1.5 text-xs font-extrabold"
          >
            <Plus className="h-3.5 w-3.5" />
            Add
          </button>
        </div>
      </div>

      {w7.dcHuddleActions.length > 0 && (
        <div className="space-y-2">
          {w7.dcHuddleActions.map((item) => (
            <div
              key={item.id}
              className="fieldhouse-subcard p-3 flex flex-wrap items-center justify-between gap-2 text-xs"
            >
              <button
                type="button"
                onClick={() =>
                  onUpdateWave7({
                    ...w7,
                    dcHuddleActions: w7.dcHuddleActions.map((a) =>
                      a.id === item.id
                        ? {
                            ...a,
                            resolved: !a.resolved,
                            updatedAt: new Date().toISOString(),
                          }
                        : a
                    ),
                  })
                }
                className="flex items-center gap-2 text-left flex-1 min-w-0"
              >
                <CheckCircle2
                  className={`h-4 w-4 shrink-0 ${
                    item.resolved ? 'text-emerald-400' : 'opacity-40'
                  }`}
                />
                <span className={item.resolved ? 'line-through opacity-60' : 'font-semibold'}>
                  <strong className="text-amber-300">[{item.targetUnitCode}]</strong>{' '}
                  {item.owner}: {item.topicSummary}
                  {item.dueDate ? ` (Due ${item.dueDate})` : ''}
                </span>
              </button>
              <button
                type="button"
                aria-label="Remove huddle action"
                onClick={() =>
                  onUpdateWave7({
                    ...w7,
                    dcHuddleActions: w7.dcHuddleActions.filter((a) => a.id !== item.id),
                  })
                }
                className="fh-btn-tonal p-1.5 text-rose-300"
              >
                <Trash2 className="h-3.5 w-3.5" />
              </button>
            </div>
          ))}
        </div>
      )}
    </section>
  );
};

// ============================================================================
// 4. DISTRICT EVENT POST-ACTION RETROSPECTIVE & NEXT-YEAR PLAYBOOK
// ============================================================================

export const DistrictEventAfterActionPlaybookCard: React.FC<{
  state: FieldhouseState;
  onUpdateWave7: (updated: Wave7OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateWave7, onToast }) => {
  const w7 = useMemo(() => resolveWave7Operations(state), [state]);
  const aar = w7.districtEventAfterAction;
  const ev = useMemo(() => evaluateDistrictEventAfterAction(state), [state]);

  const patchAar = (patch: Partial<typeof aar>) => {
    onUpdateWave7({
      ...w7,
      districtEventAfterAction: {
        ...aar,
        ...patch,
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Frontier District Activities Playbook
          </span>
          <h3 className="text-base font-extrabold flex items-center gap-2 mt-0.5">
            <ClipboardCheck className="h-4 w-4 text-emerald-400" />
            District Event After-Action Review &amp; Next-Year Notes
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            {ev.compactBadge} • Capture lessons &amp; bin restock for First Aid Meet or Klondike
          </p>
        </div>

        <button
          type="button"
          onClick={async () => {
            await copyText(buildDistrictEventAfterActionText(state));
            onToast('Copied District Event After-Action Playbook');
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy AAR Playbook
        </button>
      </div>

      <div className="grid gap-3 sm:grid-cols-2 text-xs">
        <input
          type="text"
          placeholder="Event Title (e.g. Frontier Klondike Derby)"
          value={aar.eventTitle}
          onChange={(e) => patchAar({ eventTitle: e.target.value })}
          className="rounded-xl border border-white/10 bg-black/25 px-3 py-2 text-xs font-bold"
        />

        <button
          type="button"
          onClick={() => patchAar({ thankYouNotesSent: !aar.thankYouNotesSent })}
          className={`rounded-xl px-3 py-2 text-xs font-extrabold transition ${
            aar.thankYouNotesSent
              ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-400/40'
              : 'bg-white/5 text-slate-300 border border-white/10'
          }`}
        >
          {aar.thankYouNotesSent
            ? '✓ Host & Station Mayor Thank-Yous Sent'
            : 'Mark Host & Volunteer Thank-Yous Sent'}
        </button>
      </div>

      <div className="grid gap-3 sm:grid-cols-2">
        <div className="fieldhouse-subcard p-3 flex items-center justify-between">
          <span className="text-xs font-bold">
            Patrols / Dens: {aar.participatingPatrolsOrDensCount}
          </span>
          <div className="flex gap-1.5">
            <button
              type="button"
              onClick={() =>
                patchAar({
                  participatingPatrolsOrDensCount: Math.max(
                    0,
                    aar.participatingPatrolsOrDensCount - 1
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
                patchAar({
                  participatingPatrolsOrDensCount: aar.participatingPatrolsOrDensCount + 1,
                })
              }
              className="fh-btn-tonal p-1.5"
            >
              <Plus className="h-3.5 w-3.5" />
            </button>
          </div>
        </div>

        <div className="fieldhouse-subcard p-3 flex items-center justify-between">
          <span className="text-xs font-bold">
            Registered Adult Staff: {aar.registeredAdultVolunteersCount}
          </span>
          <div className="flex gap-1.5">
            <button
              type="button"
              onClick={() =>
                patchAar({
                  registeredAdultVolunteersCount: Math.max(
                    0,
                    aar.registeredAdultVolunteersCount - 1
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
                patchAar({
                  registeredAdultVolunteersCount: aar.registeredAdultVolunteersCount + 1,
                })
              }
              className="fh-btn-tonal p-1.5"
            >
              <Plus className="h-3.5 w-3.5" />
            </button>
          </div>
        </div>
      </div>

      <div className="grid gap-2.5 sm:grid-cols-3 text-xs">
        <textarea
          rows={2}
          placeholder="What worked best (stations, timing, venue)"
          value={aar.whatWorkedBestNote}
          onChange={(e) => patchAar({ whatWorkedBestNote: e.target.value })}
          className="rounded-xl border border-white/10 bg-black/25 px-3 py-2 text-xs"
        />
        <textarea
          rows={2}
          placeholder="Fix or adjust for next year"
          value={aar.fixForNextYearNote}
          onChange={(e) => patchAar({ fixForNextYearNote: e.target.value })}
          className="rounded-xl border border-white/10 bg-black/25 px-3 py-2 text-xs"
        />
        <textarea
          rows={2}
          placeholder="District gear bins & consumables to restock"
          value={aar.gearAndConsumablesRestockNote}
          onChange={(e) => patchAar({ gearAndConsumablesRestockNote: e.target.value })}
          className="rounded-xl border border-white/10 bg-black/25 px-3 py-2 text-xs"
        />
      </div>
    </section>
  );
};

// ============================================================================
// 5. TROOP 377F SERVICE PROJECT & CONSERVATION HOURS LOG
// ============================================================================

export const Troop377ServiceAndConservationCard: React.FC<{
  state: FieldhouseState;
  onUpdateWave7: (updated: Wave7OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateWave7, onToast }) => {
  const w7 = useMemo(() => resolveWave7Operations(state), [state]);
  const summary = useMemo(() => evaluateTroop377ServiceHours(state), [state]);

  const [title, setTitle] = useState('');
  const [date, setDate] = useState('');
  const [beneficiary, setBeneficiary] = useState('');
  const [youthCount, setYouthCount] = useState(0);
  const [adultCount, setAdultCount] = useState(2);
  const [hoursPerPerson, setHoursPerPerson] = useState(2);
  const [isConservation, setIsConservation] = useState(false);
  const [adultLead, setAdultLead] = useState('Chad Geist');

  const addServiceProject = () => {
    if (!title.trim()) return;
    const entry: Troop377ServiceProjectEntry = {
      id: `svc-${Date.now()}`,
      projectTitle: title.trim(),
      serviceDate: date,
      beneficiaryOrg: beneficiary.trim(),
      youthCount: Math.max(0, youthCount),
      adultCount: Math.max(0, adultCount),
      hoursPerPerson: Math.max(0.5, hoursPerPerson),
      isConservation,
      adultLead,
      loggedInScoutbookPlus: false,
      updatedAt: new Date().toISOString(),
    };
    onUpdateWave7({
      ...w7,
      troop377ServiceProjects: [entry, ...w7.troop377ServiceProjects],
    });
    setTitle('');
    setBeneficiary('');
    onToast(`Logged Troop 377F service project (${computeProjectTotalHours(entry)} hrs)`);
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Troop 377F Good Turn &amp; Conservation
          </span>
          <h3 className="text-base font-extrabold flex items-center gap-2 mt-0.5">
            <HeartHandshake className="h-4 w-4 text-emerald-400" />
            Service Project &amp; Conservation Hours Log
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            {summary.compactBadge} • Aggregate headcounts only (zero youth PII)
          </p>
        </div>

        <button
          type="button"
          onClick={async () => {
            await copyText(buildTroop377ServiceSummaryText(state));
            onToast('Copied Troop 377F Service & Conservation Summary');
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Service Log
        </button>
      </div>

      <div className="fieldhouse-subcard p-3.5 space-y-2.5 text-xs">
        <div className="grid gap-2 sm:grid-cols-3">
          <input
            type="text"
            placeholder="Project Title (e.g. Trail Clearing)"
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            className="rounded-lg border border-white/10 bg-black/25 px-2.5 py-1.5 text-xs"
          />
          <input
            type="date"
            aria-label="Service project date"
            value={date}
            onChange={(e) => setDate(e.target.value)}
            className="rounded-lg border border-white/10 bg-black/25 px-2.5 py-1.5 text-xs"
          />
          <input
            type="text"
            placeholder="Beneficiary / Partner Org"
            value={beneficiary}
            onChange={(e) => setBeneficiary(e.target.value)}
            className="rounded-lg border border-white/10 bg-black/25 px-2.5 py-1.5 text-xs"
          />
        </div>

        <div className="grid gap-2 sm:grid-cols-4 items-center">
          <label className="flex items-center justify-between rounded-lg bg-black/25 px-2.5 py-1.5">
            <span>Youth: {youthCount}</span>
            <span className="flex gap-1">
              <button
                type="button"
                onClick={() => setYouthCount((v) => Math.max(0, v - 1))}
                className="fh-btn-tonal px-1.5 py-0.5"
              >
                -
              </button>
              <button
                type="button"
                onClick={() => setYouthCount((v) => v + 1)}
                className="fh-btn-tonal px-1.5 py-0.5"
              >
                +
              </button>
            </span>
          </label>

          <label className="flex items-center justify-between rounded-lg bg-black/25 px-2.5 py-1.5">
            <span>Adults: {adultCount}</span>
            <span className="flex gap-1">
              <button
                type="button"
                onClick={() => setAdultCount((v) => Math.max(0, v - 1))}
                className="fh-btn-tonal px-1.5 py-0.5"
              >
                -
              </button>
              <button
                type="button"
                onClick={() => setAdultCount((v) => v + 1)}
                className="fh-btn-tonal px-1.5 py-0.5"
              >
                +
              </button>
            </span>
          </label>

          <label className="flex items-center justify-between rounded-lg bg-black/25 px-2.5 py-1.5">
            <span>Hrs/Person: {hoursPerPerson}</span>
            <span className="flex gap-1">
              <button
                type="button"
                onClick={() => setHoursPerPerson((v) => Math.max(0.5, v - 0.5))}
                className="fh-btn-tonal px-1.5 py-0.5"
              >
                -
              </button>
              <button
                type="button"
                onClick={() => setHoursPerPerson((v) => v + 0.5)}
                className="fh-btn-tonal px-1.5 py-0.5"
              >
                +
              </button>
            </span>
          </label>

          <button
            type="button"
            onClick={() => setIsConservation((v) => !v)}
            className={`rounded-lg px-2.5 py-1.5 text-xs font-bold inline-flex items-center justify-center gap-1 ${
              isConservation
                ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-400/40'
                : 'bg-white/5 text-slate-300 border border-white/10'
            }`}
          >
            <Trees className="h-3.5 w-3.5" />
            {isConservation ? 'Conservation ✓' : 'Community Service'}
          </button>
        </div>

        <div className="flex flex-wrap items-center justify-between gap-2">
          <div className="flex flex-wrap gap-1.5">
            {TROOP_377_SERVICE_LEADS.map((lead) => (
              <button
                key={lead}
                type="button"
                onClick={() => setAdultLead(lead)}
                className={`rounded-lg px-2.5 py-1 text-[11px] font-bold ${
                  adultLead === lead
                    ? 'bg-amber-500 text-slate-950'
                    : 'bg-white/5 text-slate-300 border border-white/10'
                }`}
              >
                {lead}
              </button>
            ))}
          </div>

          <button
            type="button"
            onClick={addServiceProject}
            className="fh-btn-primary inline-flex items-center gap-1 px-3.5 py-1.5 text-xs font-extrabold"
          >
            <Plus className="h-3.5 w-3.5" />
            Log Service Project
          </button>
        </div>
      </div>

      {w7.troop377ServiceProjects.length > 0 && (
        <div className="space-y-2">
          {w7.troop377ServiceProjects.map((p) => (
            <div
              key={p.id}
              className="fieldhouse-subcard p-3 flex flex-wrap items-center justify-between gap-2 text-xs"
            >
              <div>
                <div className="font-extrabold text-amber-200">
                  {p.projectTitle}{' '}
                  {p.isConservation && (
                    <span className="text-emerald-300">[Conservation]</span>
                  )}
                </div>
                <div className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                  {p.serviceDate || 'Date TBD'} • {p.beneficiaryOrg || 'Community Partner'} •{' '}
                  {p.youthCount}Y + {p.adultCount}A × {p.hoursPerPerson}h ={' '}
                  <strong>{computeProjectTotalHours(p).toFixed(1)} hrs</strong> • Lead:{' '}
                  {p.adultLead}
                </div>
              </div>

              <div className="flex items-center gap-1.5">
                <button
                  type="button"
                  onClick={() =>
                    onUpdateWave7({
                      ...w7,
                      troop377ServiceProjects: w7.troop377ServiceProjects.map((item) =>
                        item.id === p.id
                          ? {
                              ...item,
                              loggedInScoutbookPlus: !item.loggedInScoutbookPlus,
                              updatedAt: new Date().toISOString(),
                            }
                          : item
                      ),
                    })
                  }
                  className={`rounded-lg px-2.5 py-1 text-[11px] font-bold ${
                    p.loggedInScoutbookPlus
                      ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-400/40'
                      : 'bg-white/5 text-slate-300 border border-white/10'
                  }`}
                >
                  {p.loggedInScoutbookPlus ? '✓ Scoutbook+' : 'Mark Scoutbook+'}
                </button>
                <button
                  type="button"
                  aria-label="Delete service project"
                  onClick={() =>
                    onUpdateWave7({
                      ...w7,
                      troop377ServiceProjects: w7.troop377ServiceProjects.filter(
                        (item) => item.id !== p.id
                      ),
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
// 6. TROOP 377F CAMPOUT MEAL, STOVE FUEL & ALLERGY SAFETY MATRIX
// ============================================================================

export const Troop377CommissaryAndFuelSafetyCard: React.FC<{
  state: FieldhouseState;
  onUpdateWave7: (updated: Wave7OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateWave7, onToast }) => {
  const w7 = useMemo(() => resolveWave7Operations(state), [state]);
  const comm = w7.troop377CommissarySafety;
  const ev = useMemo(() => evaluateTroop377CommissarySafety(state), [state]);

  const patchComm = (patch: Partial<typeof comm>) => {
    onUpdateWave7({
      ...w7,
      troop377CommissarySafety: {
        ...comm,
        ...patch,
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Troop 377F Patrol Commissary &amp; GTSS Fuel Safety
          </span>
          <h3 className="text-base font-extrabold flex items-center gap-2 mt-0.5">
            <Flame className="h-4 w-4 text-amber-400" />
            Campout Meal Plans, Stove Fuel &amp; Dietary Safety Check
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            {ev.compactBadge} • Aggregate dietary controls only (zero youth medical PII)
          </p>
        </div>

        <button
          type="button"
          onClick={async () => {
            await copyText(buildTroop377CommissaryBriefText(state));
            onToast('Copied Troop 377F Campout Commissary & Fuel Safety Brief');
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Commissary Brief
        </button>
      </div>

      <div className="grid gap-3 sm:grid-cols-2">
        <div className="fieldhouse-subcard p-3 flex items-center justify-between">
          <span className="text-xs font-bold">
            Active Patrol Menus: {comm.activePatrolMenusCount}
          </span>
          <div className="flex gap-1.5">
            <button
              type="button"
              onClick={() =>
                patchComm({
                  activePatrolMenusCount: Math.max(0, comm.activePatrolMenusCount - 1),
                })
              }
              className="fh-btn-tonal p-1.5"
            >
              <Minus className="h-3.5 w-3.5" />
            </button>
            <button
              type="button"
              onClick={() =>
                patchComm({
                  activePatrolMenusCount: comm.activePatrolMenusCount + 1,
                })
              }
              className="fh-btn-tonal p-1.5"
            >
              <Plus className="h-3.5 w-3.5" />
            </button>
          </div>
        </div>

        <div className="fieldhouse-subcard p-3 flex items-center justify-between">
          <span className="text-xs font-bold">
            Menus &amp; Duty Rosters Checked: {comm.menusAndDutyRostersVerifiedCount}
          </span>
          <div className="flex gap-1.5">
            <button
              type="button"
              onClick={() =>
                patchComm({
                  menusAndDutyRostersVerifiedCount: Math.max(
                    0,
                    comm.menusAndDutyRostersVerifiedCount - 1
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
                patchComm({
                  menusAndDutyRostersVerifiedCount:
                    comm.menusAndDutyRostersVerifiedCount + 1,
                })
              }
              className="fh-btn-tonal p-1.5"
            >
              <Plus className="h-3.5 w-3.5" />
            </button>
          </div>
        </div>
      </div>

      <div className="flex flex-wrap gap-2">
        <button
          type="button"
          onClick={() =>
            patchComm({
              allergyAndDietaryControlsConfirmed: !comm.allergyAndDietaryControlsConfirmed,
            })
          }
          className={`rounded-xl px-3 py-2 text-xs font-extrabold transition ${
            comm.allergyAndDietaryControlsConfirmed
              ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-400/40'
              : 'bg-white/5 text-slate-300 border border-white/10'
          }`}
        >
          {comm.allergyAndDietaryControlsConfirmed
            ? '✓ Dietary Cross-Contact Controls'
            : 'Confirm Dietary Controls'}
        </button>

        <button
          type="button"
          onClick={() =>
            patchComm({
              adultLiquidFuelSupervisionVerified: !comm.adultLiquidFuelSupervisionVerified,
            })
          }
          className={`rounded-xl px-3 py-2 text-xs font-extrabold transition ${
            comm.adultLiquidFuelSupervisionVerified
              ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-400/40'
              : 'bg-white/5 text-slate-300 border border-white/10'
          }`}
        >
          {comm.adultLiquidFuelSupervisionVerified
            ? '✓ GTSS Stove & Fuel Supervision'
            : 'Verify Stove & Fuel Supervision'}
        </button>

        <button
          type="button"
          onClick={() =>
            patchComm({
              bearBagOrCritterLockConfirmed: !comm.bearBagOrCritterLockConfirmed,
            })
          }
          className={`rounded-xl px-3 py-2 text-xs font-extrabold transition ${
            comm.bearBagOrCritterLockConfirmed
              ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-400/40'
              : 'bg-white/5 text-slate-300 border border-white/10'
          }`}
        >
          {comm.bearBagOrCritterLockConfirmed
            ? '✓ Bear-Bag & Sump Ready'
            : 'Confirm Bear-Bag & Sump'}
        </button>
      </div>

      <div className="grid gap-2.5 sm:grid-cols-2 text-xs">
        <input
          type="text"
          placeholder="Adult ASM Commissary Advisor (e.g. Ryan Parsons)"
          value={comm.grubmasterAdultAdvisor}
          onChange={(e) => patchComm({ grubmasterAdultAdvisor: e.target.value })}
          className="rounded-xl border border-white/10 bg-black/25 px-3 py-2 text-xs"
        />
        <input
          type="text"
          placeholder="Potable water jugs & propane / stove fuel count"
          value={comm.waterAndFuelReservesNote}
          onChange={(e) => patchComm({ waterAndFuelReservesNote: e.target.value })}
          className="rounded-xl border border-white/10 bg-black/25 px-3 py-2 text-xs"
        />
      </div>
    </section>
  );
};

// ============================================================================
// 7. 2027 OUTDOOR HAZARDS, AQUATICS, RANGE, TOOLS & FUELS REFEREE
// ============================================================================

export const OutdoorHazards2027RefereeCard: React.FC<{
  onToast: (msg: string) => void;
}> = ({ onToast }) => {
  const [selectedId, setSelectedId] = useState<string>(
    OUTDOOR_HAZARDS_2027_RULINGS[0].id
  );
  const ruling = useMemo(() => getOutdoorHazards2027Ruling(selectedId), [selectedId]);

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            2027 Guide to Safe Scouting Field Referee
          </span>
          <h3 className="text-base font-extrabold flex items-center gap-2 mt-0.5">
            <Scale className="h-4 w-4 text-amber-400" />
            Aquatics, Chemical Fuels, Range Sports, Tools &amp; Prohibited Gear
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            100% offline GTSS verdicts for campouts, service workdays &amp; district activities
          </p>
        </div>

        <button
          type="button"
          onClick={async () => {
            await copyText(`${ruling.leaderShareText}\n(${ruling.citation})`);
            onToast(`Copied "${ruling.shortTitle}" GTSS ruling`);
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Ruling
        </button>
      </div>

      <div className="flex flex-wrap gap-1.5">
        {OUTDOOR_HAZARDS_2027_RULINGS.map((item) => (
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
