import React, { useMemo, useState } from 'react';
import {
  Award,
  Check,
  CheckCircle2,
  ClipboardCopy,
  ClipboardPaste,
  Compass,
  Edit3,
  Minus,
  PackageCheck,
  Plus,
  ShieldAlert,
  ShieldCheck,
  Sparkles,
  Trash2,
  Users,
} from 'lucide-react';
import {
  CommissionerRecognitionState,
  DistrictActivityCard,
  DistrictMilestone,
  DistrictOpsV410State,
  FieldhouseState,
  TroopCollaborator,
  TroopEventCampaign,
  UnitContactEntry,
  Wave3AolPackBridgePlan,
  Wave3OperationsState,
} from '../types';
import { TROOP_377_COLLABORATORS } from '../seedData';
import { DEFAULT_COMMISSIONER_RECOGNITION } from '../utils/coachingAndSchedule';
import { resolveDistrictOpsV410 } from '../utils/v410DistrictSuite';
import {
  buildAolBridgingCoordinationNote,
  buildDistrictActivityCardFromParsedDraft,
  buildRtDistrictEventContactsFromRollCall,
  buildTroop377CollaboratorDispatchText,
  buildTroop377DepartureBriefText,
  evaluateCommissionerAwardAudit,
  evaluateFundraiserBayReconciliation,
  evaluateRtMySixRollCallStatus,
  evaluateTroop377GtssDepartureVerdict,
  formatCommissionerAwardAuditSummary,
  MY_FOUR_PACK_BRIDGE_SPECS,
  MY_SIX_RT_ROLLCALL_MAP,
  parsePastedFrontierEventAnnouncement,
  resolveWave3Operations,
} from '../utils/wave3OperationsSuite';

async function copyText(text: string): Promise<void> {
  try {
    await navigator.clipboard?.writeText(text);
  } catch {
    // Ignore clipboard fallback errors
  }
}

// ============================================================================
// 1. WAVE 3 ITEM 1: OLEY ROUNDTABLE ROLL-CALL -> 1-TAP MY.SCOUTING CREDIT
// ============================================================================

export const RtRollCallToMyScoutingBridgeCard: React.FC<{
  state: FieldhouseState;
  onUpdateV410: (updated: DistrictOpsV410State) => void;
  onBatchSaveContacts: (entries: UnitContactEntry[]) => void;
  onOpenMyScoutingQueue?: () => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateV410, onBatchSaveContacts, onOpenMyScoutingQueue, onToast }) => {
  const v410 = useMemo(() => resolveDistrictOpsV410(state.districtOpsV410), [state.districtOpsV410]);
  const rtStatus = useMemo(() => evaluateRtMySixRollCallStatus(state), [state]);
  const presentSet = useMemo(() => new Set(v410.rtPresentUnitCodes), [v410.rtPresentUnitCodes]);
  const alreadySet = useMemo(
    () => new Set(rtStatus.alreadyLoggedUnitIds),
    [rtStatus.alreadyLoggedUnitIds]
  );

  const toggleUnitPresent = (rtCode: string) => {
    const nextCodes = presentSet.has(rtCode)
      ? v410.rtPresentUnitCodes.filter((c) => c !== rtCode)
      : [...v410.rtPresentUnitCodes, rtCode];
    onUpdateV410({ ...v410, rtPresentUnitCodes: nextCodes });
  };

  const handleLogPresentUnits = () => {
    const { newEntries, skippedAlreadyLoggedCount } =
      buildRtDistrictEventContactsFromRollCall(state);
    if (newEntries.length === 0) {
      onToast(
        skippedAlreadyLoggedCount > 0
          ? `All ${skippedAlreadyLoggedCount} present unit(s) already logged for ${rtStatus.meetingDateIso}`
          : 'Tap any of your 6 assigned units present at Oley Roundtable first'
      );
      return;
    }
    onBatchSaveContacts(newEntries);
    onToast(
      `Logged ${newEntries.length} Roundtable District Event contact(s) into my.scouting Paste Queue`
    );
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Wave 3 • Roundtable -&gt; my.scouting 1-Tap Credit Bridge
          </span>
          <h3 className="text-base font-extrabold mt-0.5">
            My 6 Units at Oley Roundtable ({rtStatus.presentMySix.length}/6 Present)
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            {rtStatus.meetingDateIso} • {rtStatus.venue}
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <button
            type="button"
            onClick={handleLogPresentUnits}
            disabled={rtStatus.unloggedPresentUnitIds.length === 0}
            className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold disabled:opacity-45"
          >
            <Sparkles className="h-3.5 w-3.5" />
            Log {rtStatus.unloggedPresentUnitIds.length} Present to my.scouting
          </button>

          {onOpenMyScoutingQueue && (
            <button
              type="button"
              onClick={onOpenMyScoutingQueue}
              className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-2 text-xs font-bold"
            >
              Open Paste Queue
            </button>
          )}
        </div>
      </div>

      <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-2">
        {MY_SIX_RT_ROLLCALL_MAP.map((item) => {
          const isPresent = presentSet.has(item.rtCode);
          const isLogged = alreadySet.has(item.unitId);
          return (
            <button
              key={item.rtCode}
              type="button"
              onClick={() => toggleUnitPresent(item.rtCode)}
              className={`rounded-2xl p-2.5 text-left transition border ${
                isPresent
                  ? 'bg-emerald-500/20 border-emerald-400/50 text-emerald-100'
                  : 'bg-black/25 border-white/10 text-slate-300 hover:border-white/20'
              }`}
            >
              <div className="flex items-center justify-between gap-1">
                <span className="text-xs font-extrabold">{item.badgeLabel}</span>
                {isPresent && <Check className="h-3.5 w-3.5 text-emerald-300" />}
              </div>
              <div className="mt-1 text-[10px] font-bold">
                {isLogged ? (
                  <span className="text-amber-300">✓ Logged ({rtStatus.meetingDateIso})</span>
                ) : isPresent ? (
                  <span className="text-emerald-300">Present • Ready to log</span>
                ) : (
                  <span style={{ color: 'var(--fh-ink-muted)' }}>Tap if present</span>
                )}
              </div>
            </button>
          );
        })}
      </div>
    </section>
  );
};

// ============================================================================
// 2. WAVE 3 ITEM 2: SPRING AOL CROSSOVER & PAIRED-UNIT (358B & 585F) BRIDGING
// ============================================================================

export const Wave3AolBridgingAndPairedSynergyCard: React.FC<{
  state: FieldhouseState;
  onUpdateWave3: (updated: Wave3OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateWave3, onToast }) => {
  const w3 = useMemo(() => resolveWave3Operations(state), [state]);
  const totalAols = MY_FOUR_PACK_BRIDGE_SPECS.reduce(
    (sum, s) => sum + (w3.aolBridgeByPack[s.unitId]?.expectedAolCount || 0),
    0
  );

  const updatePackPlan = (unitId: string, patch: Partial<Wave3AolPackBridgePlan>) => {
    const cur = w3.aolBridgeByPack[unitId];
    onUpdateWave3({
      ...w3,
      aolBridgeByPack: {
        ...w3.aolBridgeByPack,
        [unitId]: { ...cur, ...patch },
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Wave 3 • Spring AOL Crossover &amp; Paired Family Bridging (Zero Youth PII)
          </span>
          <h3 className="text-base font-extrabold mt-0.5">
            4-Pack Arrow of Light Bridging Matrix ({totalAols} AOLs Tracked)
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            Aggregate counts only • Supports paired 358B &amp; 585F continuity + Troop 377F / Frontier
            05 family-fit visits.
          </p>
        </div>

        <button
          type="button"
          onClick={async () => {
            await copyText(buildAolBridgingCoordinationNote(state));
            onToast('Copied AOL Bridging Coordination Note');
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Bridging Note
        </button>
      </div>

      <div className="grid gap-3 md:grid-cols-2">
        {MY_FOUR_PACK_BRIDGE_SPECS.map((spec) => {
          const plan = w3.aolBridgeByPack[spec.unitId];
          return (
            <div key={spec.unitId} className="fieldhouse-subcard p-3.5 space-y-3">
              <div className="flex items-center justify-between gap-2">
                <div>
                  <span className="text-sm font-extrabold text-amber-200">{spec.badgeLabel}</span>
                  {spec.pairedTroopCode && (
                    <span className="ml-2 rounded-full bg-emerald-500/15 px-2 py-0.5 text-[10px] font-bold text-emerald-300">
                      Paired w/ {spec.pairedTroopCode}
                    </span>
                  )}
                </div>

                <div className="flex items-center gap-1.5">
                  <span className="text-[11px] font-bold" style={{ color: 'var(--fh-ink-muted)' }}>
                    AOLs:
                  </span>
                  <button
                    type="button"
                    aria-label={`Decrease ${spec.badgeLabel} AOL count`}
                    onClick={() =>
                      updatePackPlan(spec.unitId, {
                        expectedAolCount: Math.max(0, plan.expectedAolCount - 1),
                      })
                    }
                    className="fh-btn-tonal h-7 w-7 inline-flex items-center justify-center rounded-lg"
                  >
                    <Minus className="h-3 w-3" />
                  </button>
                  <span className="w-7 text-center font-mono text-sm font-extrabold">
                    {plan.expectedAolCount}
                  </span>
                  <button
                    type="button"
                    aria-label={`Increase ${spec.badgeLabel} AOL count`}
                    onClick={() =>
                      updatePackPlan(spec.unitId, {
                        expectedAolCount: plan.expectedAolCount + 1,
                      })
                    }
                    className="fh-btn-primary h-7 w-7 inline-flex items-center justify-center rounded-lg"
                  >
                    <Plus className="h-3 w-3" />
                  </button>
                </div>
              </div>

              <div className="grid grid-cols-2 gap-2">
                <label className="block text-[10px] font-bold uppercase tracking-wider">
                  <span style={{ color: 'var(--fh-ink-muted)' }}>Troop Visit Date</span>
                  <input
                    type="date"
                    value={plan.troopVisitDate}
                    onChange={(e) => updatePackPlan(spec.unitId, { troopVisitDate: e.target.value })}
                    className="mt-1 w-full rounded-lg border border-white/10 bg-black/30 px-2 py-1.5 text-xs font-semibold"
                  />
                </label>

                <label className="block text-[10px] font-bold uppercase tracking-wider">
                  <span style={{ color: 'var(--fh-ink-muted)' }}>Crossover Date</span>
                  <input
                    type="date"
                    value={plan.crossoverCeremonyDate}
                    onChange={(e) =>
                      updatePackPlan(spec.unitId, { crossoverCeremonyDate: e.target.value })
                    }
                    className="mt-1 w-full rounded-lg border border-white/10 bg-black/30 px-2 py-1.5 text-xs font-semibold"
                  />
                </label>
              </div>

              <div className="space-y-1.5">
                <span className="text-[10px] font-bold uppercase tracking-wider" style={{ color: 'var(--fh-ink-muted)' }}>
                  Receiving Frontier Troops
                </span>
                <div className="flex flex-wrap gap-1.5">
                  {spec.suggestedTroopCodes.map((code) => {
                    const active = plan.targetTroopCodes.includes(code);
                    return (
                      <button
                        key={code}
                        type="button"
                        onClick={() => {
                          const next = active
                            ? plan.targetTroopCodes.filter((c) => c !== code)
                            : [...plan.targetTroopCodes, code];
                          updatePackPlan(spec.unitId, { targetTroopCodes: next });
                        }}
                        className={`rounded-full px-2.5 py-1 text-[11px] font-extrabold transition ${
                          active
                            ? 'bg-amber-500 text-slate-950'
                            : 'bg-white/5 text-slate-300 border border-white/10'
                        }`}
                      >
                        {code}
                      </button>
                    );
                  })}
                </div>
              </div>

              <button
                type="button"
                onClick={() =>
                  updatePackPlan(spec.unitId, {
                    jan1ActiveTransferVerified: !plan.jan1ActiveTransferVerified,
                  })
                }
                className={`w-full rounded-xl px-3 py-1.5 text-left text-[11px] font-extrabold transition ${
                  plan.jan1ActiveTransferVerified
                    ? 'bg-emerald-500/20 text-emerald-200 border border-emerald-400/40'
                    : 'bg-white/5 text-slate-300 border border-white/10'
                }`}
              >
                {plan.jan1ActiveTransferVerified
                  ? '✓ Active Paid Registration Verified for Online Transfer (Jan 1 Rule)'
                  : '☐ Verify Active Paid Registration Before Online Transfer (Zero Grace)'}
              </button>
            </div>
          );
        })}
      </div>
    </section>
  );
};

// ============================================================================
// 3. WAVE 3 ITEM 3: 1-PASTE HMC / FRONTIER EVENT IMPORTER + ACTIVITY EDIT/DELETE
// ============================================================================

export const Wave3FrontierEventPasteAndCrudCard: React.FC<{
  activities: DistrictActivityCard[];
  frontierOnly: boolean;
  onAddActivity: (created: DistrictActivityCard) => void;
  onUpdateActivity: (updated: DistrictActivityCard) => void;
  onDeleteActivity: (activityId: string) => void;
  onAddMilestone?: (ms: DistrictMilestone) => void;
  onToast: (msg: string) => void;
}> = ({
  activities,
  frontierOnly,
  onAddActivity,
  onUpdateActivity,
  onDeleteActivity,
  onAddMilestone,
  onToast,
}) => {
  const [rawPaste, setRawPaste] = useState('');
  const [alsoAddMilestone, setAlsoAddMilestone] = useState(true);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [confirmDeleteId, setConfirmDeleteId] = useState<string | null>(null);

  const preview = useMemo(() => parsePastedFrontierEventAnnouncement(rawPaste), [rawPaste]);

  const visibleActivities = useMemo(
    () => activities.filter((a) => (!frontierOnly ? true : a.isFrontier)),
    [activities, frontierOnly]
  );

  const handleImportParsed = () => {
    if (!preview) return;
    const card = buildDistrictActivityCardFromParsedDraft(preview);
    onAddActivity(card);
    if (alsoAddMilestone && preview.dateIso && onAddMilestone) {
      onAddMilestone({
        id: `ms-w3-${Date.now()}`,
        title: card.title,
        date: preview.dateIso,
        category: card.isFrontier ? 'Roundtable' : 'Council',
        isFrontier: card.isFrontier,
        location: card.facilityNotes || undefined,
      });
    }
    setRawPaste('');
    onToast(`Imported "${card.title}" (${card.checklist.length} checklist items)`);
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div>
        <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
          Wave 3 • 1-Paste HMC / Frontier Event Importer &amp; Card Manager
        </span>
        <h3 className="text-base font-extrabold mt-0.5">
          Paste Hawk Mountain Calendar Blurb, Email Flyer, or Klondike Station List
        </h3>
        <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
          Auto-detects Event Title, Date, HMSR / Oley / Fleetwood venue, Frontier vs. Council tag,
          and bulleted station/checklist items.
        </p>
      </div>

      <textarea
        rows={3}
        value={rawPaste}
        onChange={(e) => setRawPaste(e.target.value)}
        placeholder="Paste Frontier District event email, HMC calendar text, or Klondike Derby station list (- Station 1: Firebuilding...) here..."
        className="w-full rounded-2xl border border-white/10 bg-black/30 p-3 text-xs leading-relaxed"
      />

      {preview && (
        <div className="fieldhouse-subcard p-3.5 space-y-2.5 border border-amber-400/30">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <span className="text-xs font-extrabold text-amber-200">{preview.title}</span>
              <span className="ml-2 text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                {preview.dateLabel}
                {preview.venue ? ` • ${preview.venue}` : ''}
              </span>
            </div>
            <span
              className={`rounded-full px-2.5 py-0.5 text-[10px] font-extrabold ${
                preview.isFrontier
                  ? 'bg-emerald-500/20 text-emerald-300'
                  : 'bg-slate-500/20 text-slate-300'
              }`}
            >
              {preview.isFrontier ? 'Frontier District 05' : 'Council-Wide'}
            </span>
          </div>

          {preview.checklistLabels.length > 0 && (
            <div className="text-[11px] text-emerald-300 font-semibold">
              ✓ {preview.checklistLabels.length} station / checklist bullet(s) ready to import
            </div>
          )}

          <div className="flex flex-wrap items-center justify-between gap-2 pt-1">
            {preview.dateIso && onAddMilestone ? (
              <label className="inline-flex items-center gap-1.5 text-xs font-semibold">
                <input
                  type="checkbox"
                  checked={alsoAddMilestone}
                  onChange={(e) => setAlsoAddMilestone(e.target.checked)}
                />
                Also pin {preview.dateIso} to 14-Day Header Radar
              </label>
            ) : (
              <span />
            )}

            <button
              type="button"
              onClick={handleImportParsed}
              className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-1.5 text-xs font-extrabold"
            >
              <ClipboardPaste className="h-3.5 w-3.5" />
              Create District Event Card
            </button>
          </div>
        </div>
      )}

      {visibleActivities.length > 0 && (
        <div className="space-y-2 pt-1">
          <div className="text-[11px] font-extrabold uppercase tracking-wider" style={{ color: 'var(--fh-ink-muted)' }}>
            Quick Edit / Delete District Event Cards ({visibleActivities.length})
          </div>
          <div className="space-y-2">
            {visibleActivities.map((act) => {
              const isEditing = editingId === act.id;
              const isConfirmDelete = confirmDeleteId === act.id;
              return (
                <div key={act.id} className="fieldhouse-subcard p-3 space-y-2">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <div className="text-xs font-extrabold">
                      {act.title}{' '}
                      <span className="font-normal" style={{ color: 'var(--fh-ink-muted)' }}>
                        ({act.dateLabel})
                      </span>
                    </div>
                    <div className="flex items-center gap-1.5">
                      <button
                        type="button"
                        onClick={() => setEditingId(isEditing ? null : act.id)}
                        className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1 text-[11px] font-bold"
                      >
                        <Edit3 className="h-3 w-3" />
                        {isEditing ? 'Done' : 'Edit'}
                      </button>

                      {isConfirmDelete ? (
                        <button
                          type="button"
                          onClick={() => {
                            onDeleteActivity(act.id);
                            setConfirmDeleteId(null);
                            onToast(`Deleted "${act.title}"`);
                          }}
                          className="rounded-xl bg-rose-600 px-2.5 py-1 text-[11px] font-extrabold text-white"
                        >
                          Confirm Delete
                        </button>
                      ) : (
                        <button
                          type="button"
                          onClick={() => setConfirmDeleteId(act.id)}
                          aria-label={`Delete ${act.title}`}
                          className="fh-btn-tonal inline-flex items-center gap-1 px-2 py-1 text-[11px] font-bold text-rose-300"
                        >
                          <Trash2 className="h-3 w-3" />
                        </button>
                      )}
                    </div>
                  </div>

                  {isEditing && (
                    <div className="grid gap-2 sm:grid-cols-3 pt-1">
                      <input
                        type="text"
                        value={act.title}
                        onChange={(e) => onUpdateActivity({ ...act, title: e.target.value })}
                        placeholder="Activity Title"
                        className="rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 text-xs font-bold"
                      />
                      <input
                        type="text"
                        value={act.dateLabel}
                        onChange={(e) => onUpdateActivity({ ...act, dateLabel: e.target.value })}
                        placeholder="Date Label"
                        className="rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 text-xs"
                      />
                      <input
                        type="text"
                        value={act.facilityNotes}
                        onChange={(e) => onUpdateActivity({ ...act, facilityNotes: e.target.value })}
                        placeholder="Venue / Facility"
                        className="rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 text-xs"
                      />
                    </div>
                  )}
                </div>
              );
            })}
          </div>
        </div>
      )}
    </section>
  );
};

// ============================================================================
// 4. WAVE 3 ITEM 4: COMMISSIONER AWARD OF EXCELLENCE & ARROWHEAD HONOR AUDIT
// ============================================================================

export const Wave3CommissionerAwardAuditCard: React.FC<{
  state: FieldhouseState;
  onUpdateRecognition: (updated: CommissionerRecognitionState) => void;
  onUpdateWave3: (updated: Wave3OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateRecognition, onUpdateWave3, onToast }) => {
  const audit = useMemo(() => evaluateCommissionerAwardAudit(state), [state]);
  const rec = state.commissionerRecognition || DEFAULT_COMMISSIONER_RECOGNITION;
  const w3 = useMemo(() => resolveWave3Operations(state), [state]);

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Wave 3 • Live National Recognition Audit ({audit.windowLabel})
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <Award className="h-4 w-4 text-amber-400" />
            Commissioner Award of Excellence &amp; Arrowhead Honor ({audit.excellenceRequirementsMet}/
            {audit.excellenceRequirementsTotal})
          </h3>
        </div>

        <button
          type="button"
          onClick={async () => {
            await copyText(formatCommissionerAwardAuditSummary(state));
            onToast('Copied Award Progress Summary for Andy Rimby');
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Progress for Andy
        </button>
      </div>

      <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5">
        <div className="fieldhouse-subcard p-3">
          <div className="text-[10px] font-bold uppercase" style={{ color: 'var(--fh-ink-muted)' }}>
            Units at 5+ Contacts
          </div>
          <div className="text-lg font-mono font-extrabold text-amber-300 mt-0.5">
            {audit.unitsMeetingFivePlus}/{audit.totalAssignedUnits}
          </div>
        </div>
        <div className="fieldhouse-subcard p-3">
          <div className="text-[10px] font-bold uppercase" style={{ color: 'var(--fh-ink-muted)' }}>
            Units w/ Active Goals
          </div>
          <div className="text-lg font-mono font-extrabold text-emerald-300 mt-0.5">
            {audit.unitsWithActiveGoals}/{audit.totalAssignedUnits}
          </div>
        </div>
        <div className="fieldhouse-subcard p-3">
          <div className="text-[10px] font-bold uppercase" style={{ color: 'var(--fh-ink-muted)' }}>
            my.scouting Sync Rate
          </div>
          <div className="text-lg font-mono font-extrabold mt-0.5">
            {audit.syncRatePct}%{' '}
            <span className="text-xs font-normal" style={{ color: 'var(--fh-ink-muted)' }}>
              ({audit.syncedContactsCount}/{audit.totalActiveWindowContacts})
            </span>
          </div>
        </div>
        <div className="fieldhouse-subcard p-3 flex items-center justify-between">
          <div>
            <div className="text-[10px] font-bold uppercase" style={{ color: 'var(--fh-ink-muted)' }}>
              Roundtables
            </div>
            <div className="text-lg font-mono font-extrabold mt-0.5">
              {audit.roundtablesAttended}/9
            </div>
          </div>
          <div className="flex items-center gap-1">
            <button
              type="button"
              onClick={() =>
                onUpdateRecognition({
                  ...rec,
                  roundtablesAttendedThisYear: Math.max(0, rec.roundtablesAttendedThisYear - 1),
                })
              }
              className="fh-btn-tonal h-7 w-7 inline-flex items-center justify-center rounded-lg"
            >
              <Minus className="h-3 w-3" />
            </button>
            <button
              type="button"
              onClick={() =>
                onUpdateRecognition({
                  ...rec,
                  roundtablesAttendedThisYear: rec.roundtablesAttendedThisYear + 1,
                })
              }
              className="fh-btn-primary h-7 w-7 inline-flex items-center justify-center rounded-lg"
            >
              <Plus className="h-3 w-3" />
            </button>
          </div>
        </div>
      </div>

      <div className="space-y-2">
        {audit.rows.map((row) => (
          <div
            key={row.id}
            className={`rounded-2xl p-3 flex items-start gap-2.5 border ${
              row.met
                ? 'bg-emerald-500/10 border-emerald-400/30'
                : 'bg-black/25 border-white/10'
            }`}
          >
            <CheckCircle2
              className={`h-4 w-4 mt-0.5 shrink-0 ${
                row.met ? 'text-emerald-400' : 'text-slate-500'
              }`}
            />
            <div className="min-w-0 flex-1">
              <div className="text-xs font-extrabold">{row.label}</div>
              <div className="text-[11px] mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
                {row.detail}
              </div>
            </div>
          </div>
        ))}
      </div>

      <div className="flex flex-wrap items-center justify-between gap-2 pt-1">
        <button
          type="button"
          onClick={() =>
            onUpdateWave3({
              ...w3,
              awardArrowheadTenureMet: !w3.awardArrowheadTenureMet,
            })
          }
          className={`rounded-xl px-3 py-1.5 text-xs font-extrabold transition ${
            w3.awardArrowheadTenureMet
              ? 'bg-emerald-500/20 text-emerald-200 border border-emerald-400/40'
              : 'bg-white/5 text-slate-300 border border-white/10'
          }`}
        >
          {w3.awardArrowheadTenureMet
            ? '✓ Arrowhead Honor 1-Year UC Tenure Met'
            : '☐ Mark Arrowhead Honor 1-Year UC Tenure Met'}
        </button>

        <button
          type="button"
          onClick={() =>
            onUpdateRecognition({
              ...rec,
              useScoutingYear: !rec.useScoutingYear,
            })
          }
          className="fh-btn-tonal px-3 py-1.5 text-xs font-bold"
        >
          Window: {rec.useScoutingYear ? 'Scouting Year (Jun–May)' : 'Calendar Year'}
        </button>
      </div>
    </section>
  );
};

// ============================================================================
// 5. WAVE 3 ITEM 5: TROOP 377F FEB 8 TRUCK-TO-BAY RECONCILIATION & CAMPAIGN CRUD
// ============================================================================

export const Wave3Troop377ReconciliationAndCrudCard: React.FC<{
  state: FieldhouseState;
  onUpdateCampaign: (updated: TroopEventCampaign) => void;
  onDeleteCampaign: (campaignId: string) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateCampaign, onDeleteCampaign, onToast }) => {
  const recon = useMemo(() => evaluateFundraiserBayReconciliation(state), [state]);
  const [dispatchLead, setDispatchLead] = useState<TroopCollaborator | 'All'>('All');
  const [editingCampId, setEditingCampId] = useState<string | null>(null);
  const [confirmDeleteCampId, setConfirmDeleteCampId] = useState<string | null>(null);

  const renderDeltaPill = (delta: number, unitWord: string) => {
    if (!recon.hasAnyOrderData) {
      return <span className="text-[11px] text-slate-400">Enter counts</span>;
    }
    if (delta === 0) {
      return <span className="text-[11px] font-extrabold text-emerald-300">Balanced ✓</span>;
    }
    if (delta > 0) {
      return (
        <span className="text-[11px] font-extrabold text-amber-300">
          +{delta} {unitWord} unassigned
        </span>
      );
    }
    return (
      <span className="text-[11px] font-extrabold text-rose-300">
        {delta} {unitWord} over master!
      </span>
    );
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Wave 3 • Troop 377F Feb 8 Truck-to-Bay Reconciliation &amp; Team Dispatch
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <PackageCheck className="h-4 w-4 text-emerald-400" />
            Master Truck Order vs. Assigned Pickup Bays ({recon.compactStatusBadge})
          </h3>
        </div>

        <span
          className={`rounded-full px-3 py-1 text-xs font-extrabold ${
            recon.isFullyBalanced
              ? 'bg-emerald-500/20 text-emerald-200 border border-emerald-400/40'
              : 'bg-amber-500/20 text-amber-200 border border-amber-400/40'
          }`}
        >
          {recon.bayCount} Bay(s) • {recon.loadedBayCount} Loaded
        </span>
      </div>

      <div className="grid gap-2.5 sm:grid-cols-3">
        <div className="fieldhouse-subcard p-3 space-y-1">
          <div className="text-[10px] font-bold uppercase" style={{ color: 'var(--fh-ink-muted)' }}>
            Original Glazed
          </div>
          <div className="text-sm font-mono font-extrabold">
            {recon.assignedGlazedDoz} / {recon.masterGlazedDoz} doz
          </div>
          {renderDeltaPill(recon.deltaGlazedDoz, 'doz')}
        </div>

        <div className="fieldhouse-subcard p-3 space-y-1">
          <div className="text-[10px] font-bold uppercase" style={{ color: 'var(--fh-ink-muted)' }}>
            Specialty Assorted
          </div>
          <div className="text-sm font-mono font-extrabold">
            {recon.assignedAssortedDoz} / {recon.masterAssortedDoz} doz
          </div>
          {renderDeltaPill(recon.deltaAssortedDoz, 'doz')}
        </div>

        <div className="fieldhouse-subcard p-3 space-y-1">
          <div className="text-[10px] font-bold uppercase" style={{ color: 'var(--fh-ink-muted)' }}>
            Giving Bean Coffee
          </div>
          <div className="text-sm font-mono font-extrabold">
            {recon.assignedCoffeeBags} / {recon.masterCoffeeBags} bags
          </div>
          {renderDeltaPill(recon.deltaCoffeeBags, 'bags')}
        </div>
      </div>

      <div className="fieldhouse-subcard p-3.5 space-y-2.5">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <span className="text-xs font-extrabold flex items-center gap-1.5">
            <Users className="h-3.5 w-3.5 text-amber-400" />
            1-Tap Collaborator Task &amp; Bay Dispatch
          </span>
          <button
            type="button"
            onClick={async () => {
              await copyText(buildTroop377CollaboratorDispatchText(state, dispatchLead));
              onToast(
                `Copied Troop 377F dispatch for ${dispatchLead === 'All' ? 'All Collaborators' : dispatchLead}`
              );
            }}
            className="fh-btn-primary inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-extrabold"
          >
            <ClipboardCopy className="h-3.5 w-3.5" />
            Copy {dispatchLead === 'All' ? 'Team' : dispatchLead.split(' ')[0]} Dispatch
          </button>
        </div>

        <div className="flex flex-wrap gap-1.5">
          {(['All', ...TROOP_377_COLLABORATORS] as const).map((person) => (
            <button
              key={person}
              type="button"
              onClick={() => setDispatchLead(person)}
              className={`rounded-full px-2.5 py-1 text-[11px] font-extrabold transition ${
                dispatchLead === person
                  ? 'bg-amber-500 text-slate-950'
                  : 'bg-white/5 text-slate-300 border border-white/10'
              }`}
            >
              {person}
            </button>
          ))}
        </div>
      </div>

      {state.troopCampaigns.length > 0 && (
        <div className="space-y-2">
          <div className="text-[11px] font-extrabold uppercase tracking-wider" style={{ color: 'var(--fh-ink-muted)' }}>
            Manage Troop 377F Campaigns ({state.troopCampaigns.length})
          </div>
          {state.troopCampaigns.map((camp) => {
            const isEdit = editingCampId === camp.id;
            const isDel = confirmDeleteCampId === camp.id;
            return (
              <div key={camp.id} className="fieldhouse-subcard p-3 space-y-2">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="text-xs font-extrabold">
                    {camp.title}{' '}
                    <span className="text-[11px] font-normal" style={{ color: 'var(--fh-ink-muted)' }}>
                      ({camp.status} • {camp.keyDateLabel || 'Date TBD'})
                    </span>
                  </div>
                  <div className="flex items-center gap-1.5">
                    <button
                      type="button"
                      onClick={() => setEditingCampId(isEdit ? null : camp.id)}
                      className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1 text-[11px] font-bold"
                    >
                      <Edit3 className="h-3 w-3" />
                      {isEdit ? 'Done' : 'Edit'}
                    </button>
                    {isDel ? (
                      <button
                        type="button"
                        onClick={() => {
                          onDeleteCampaign(camp.id);
                          setConfirmDeleteCampId(null);
                          onToast(`Deleted campaign "${camp.title}"`);
                        }}
                        className="rounded-xl bg-rose-600 px-2.5 py-1 text-[11px] font-extrabold text-white"
                      >
                        Confirm Delete
                      </button>
                    ) : (
                      <button
                        type="button"
                        onClick={() => setConfirmDeleteCampId(camp.id)}
                        aria-label={`Delete ${camp.title}`}
                        className="fh-btn-tonal inline-flex items-center gap-1 px-2 py-1 text-[11px] font-bold text-rose-300"
                      >
                        <Trash2 className="h-3 w-3" />
                      </button>
                    )}
                  </div>
                </div>

                {isEdit && (
                  <div className="grid gap-2 sm:grid-cols-3 pt-1">
                    <input
                      type="text"
                      value={camp.title}
                      onChange={(e) => onUpdateCampaign({ ...camp, title: e.target.value })}
                      placeholder="Campaign Title"
                      className="rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 text-xs font-bold"
                    />
                    <input
                      type="text"
                      value={camp.keyDateLabel}
                      onChange={(e) => onUpdateCampaign({ ...camp, keyDateLabel: e.target.value })}
                      placeholder="Key Date (e.g. Feb 8, 2027)"
                      className="rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 text-xs"
                    />
                    <input
                      type="text"
                      value={camp.cutoffNote}
                      onChange={(e) => onUpdateCampaign({ ...camp, cutoffNote: e.target.value })}
                      placeholder="Order Cutoff / Staging Note"
                      className="rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 text-xs"
                    />
                  </div>
                )}
              </div>
            );
          })}
        </div>
      )}
    </section>
  );
};

// ============================================================================
// 6. WAVE 3 ITEM 6: TROOP 377F EARLY-2027 GTSS PRE-DEPARTURE VERDICT GATE
// ============================================================================

export const Wave3Troop377GtssDepartureGateCard: React.FC<{
  state: FieldhouseState;
  onUpdateWave3: (updated: Wave3OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateWave3, onToast }) => {
  const verdict = useMemo(() => evaluateTroop377GtssDepartureVerdict(state), [state]);
  const w3 = useMemo(() => resolveWave3Operations(state), [state]);

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Wave 3 • Early-2027 GTSS Pre-Departure Gate
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            {verdict.readyToDepart ? (
              <ShieldCheck className="h-4 w-4 text-emerald-400" />
            ) : (
              <ShieldAlert className="h-4 w-4 text-amber-400" />
            )}
            {verdict.outingName} — {verdict.statusHeadline}
          </h3>
        </div>

        <button
          type="button"
          onClick={async () => {
            await copyText(buildTroop377DepartureBriefText(state));
            onToast('Copied SPL & Adult Driver Departure Brief');
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <Compass className="h-3.5 w-3.5" />
          Copy Departure Brief
        </button>
      </div>

      <div className="flex flex-wrap gap-2">
        <button
          type="button"
          onClick={() =>
            onUpdateWave3({
              ...w3,
              gtssTentingSeparateAnd2YrVerified: !w3.gtssTentingSeparateAnd2YrVerified,
            })
          }
          className={`rounded-xl px-3 py-1.5 text-xs font-extrabold transition ${
            w3.gtssTentingSeparateAnd2YrVerified
              ? 'bg-emerald-500/20 text-emerald-200 border border-emerald-400/40'
              : 'bg-white/5 text-slate-300 border border-white/10'
          }`}
        >
          {w3.gtssTentingSeparateAnd2YrVerified
            ? '✓ Separate Adult & <=2-Yr Youth Tenting Verified'
            : '☐ Verify Separate Adult & <=2-Yr Youth Tenting'}
        </button>

        <button
          type="button"
          onClick={() =>
            onUpdateWave3({
              ...w3,
              gtssEscooterAndBuddyBriefed: !w3.gtssEscooterAndBuddyBriefed,
            })
          }
          className={`rounded-xl px-3 py-1.5 text-xs font-extrabold transition ${
            w3.gtssEscooterAndBuddyBriefed
              ? 'bg-emerald-500/20 text-emerald-200 border border-emerald-400/40'
              : 'bg-white/5 text-slate-300 border border-white/10'
          }`}
        >
          {w3.gtssEscooterAndBuddyBriefed
            ? '✓ No E-Scooters/E-Bikes & Buddy/Truddy Briefed'
            : '☐ Confirm No E-Scooters/E-Bikes & Buddy Brief'}
        </button>

        <button
          type="button"
          onClick={() =>
            onUpdateWave3({
              ...w3,
              gtssRequirePartC72Hr: !w3.gtssRequirePartC72Hr,
            })
          }
          className={`rounded-xl px-3 py-1.5 text-xs font-extrabold transition ${
            w3.gtssRequirePartC72Hr
              ? 'bg-amber-500/20 text-amber-200 border border-amber-400/40'
              : 'bg-white/5 text-slate-300 border border-white/10'
          }`}
        >
          {w3.gtssRequirePartC72Hr ? '>72-Hr Camp Mode (Part C Required)' : 'Weekend Trip (Parts A & B)'}
        </button>
      </div>

      <div className="grid gap-2 sm:grid-cols-2">
        {verdict.checks.map((chk) => (
          <div
            key={chk.id}
            className={`rounded-2xl p-3 flex items-start gap-2.5 border ${
              chk.passed
                ? 'bg-emerald-500/10 border-emerald-400/30'
                : 'bg-black/25 border-amber-400/25'
            }`}
          >
            <CheckCircle2
              className={`h-4 w-4 mt-0.5 shrink-0 ${
                chk.passed ? 'text-emerald-400' : 'text-amber-400'
              }`}
            />
            <div className="min-w-0 flex-1">
              <div className="text-xs font-extrabold">{chk.label}</div>
              <div className="text-[11px] mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
                {chk.detail}
              </div>
            </div>
          </div>
        ))}
      </div>
    </section>
  );
};
