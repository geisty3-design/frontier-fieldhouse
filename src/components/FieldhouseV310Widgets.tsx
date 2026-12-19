import React, { useState } from 'react';
import {
  AlertTriangle,
  CheckCircle2,
  ClipboardCopy,
  DollarSign,
  History,
  Minus,
  PackageCheck,
  Play,
  Plus,
  RotateCcw,
  Save,
  Share2,
  Users,
} from 'lucide-react';
import {
  AolCrossoverPipelineState,
  FieldhouseState,
  OutingCalculatorState,
  ScouterProfileOverride,
  StationJudgeState,
} from '../types';
import {
  buildParentOutingPermissionNote,
  computeOutingBudget,
  DEFAULT_AOL_CROSSOVER,
  DEFAULT_EXPECTED_PATROLS,
  DEFAULT_SLED_INSPECTION_ITEMS,
  DEFAULT_WIZARD_INPUTS,
  evaluate2027Wizard,
  formatFrontierTroopDirectoryText,
  loadSnapshotVault,
  nextDispatchStatus,
  OfflineVaultSnapshot,
  saveSnapshotToVault,
  WizardInputs,
  WizardScenarioType,
} from '../utils/v310Helpers';
import { triggerHaptic } from './HeaderMilestones';
import { ActionOverflowMenu, SegmentedSubNav } from './ProUiPrimitives';

// ============================================================================
// 1. AOL-TO-TROOP CROSSOVER PIPELINE & FRONTIER TROOP OPEN-HOUSE DIRECTORY
// ============================================================================
export const AolCrossoverAndTroopDirectoryCard: React.FC<{
  aolCrossover?: AolCrossoverPipelineState;
  profile: ScouterProfileOverride;
  onUpdateAolCrossover: (updated: AolCrossoverPipelineState) => void;
  onToast: (msg: string) => void;
}> = ({ aolCrossover, profile, onUpdateAolCrossover, onToast }) => {
  const pipeline = aolCrossover || DEFAULT_AOL_CROSSOVER;
  const [addingTroop, setAddingTroop] = useState(false);
  const [editingPackId, setEditingPackId] = useState<string | null>(null);
  const [newTroopName, setNewTroopName] = useState('');
  const [newTroopNight, setNewTroopNight] = useState('');
  const [newTroopLoc, setNewTroopLoc] = useState('');

  const totalAol = pipeline.packs.reduce((s, p) => s + p.aolDenCount, 0);
  const totalBridged = pipeline.packs.reduce((s, p) => s + p.bridgedCount, 0);
  const visitsDone = pipeline.packs.filter((p) => p.troopVisitCompleted).length;

  const handleCopyDirectory = async () => {
    const txt = formatFrontierTroopDirectoryText(pipeline, profile);
    await navigator.clipboard?.writeText(txt);
    onToast('Copied Frontier Troop Open-House Directory');
  };

  const handleShareDirectory = async () => {
    const txt = formatFrontierTroopDirectoryText(pipeline, profile);
    if (navigator.share) {
      try {
        await navigator.share({
          title: 'Frontier District Scouts BSA Troop Open-House Directory',
          text: txt,
        });
        return;
      } catch {
        // fallback
      }
    }
    await handleCopyDirectory();
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex items-start justify-between gap-3">
        <div>
          <span
            className="text-[10px] font-extrabold uppercase tracking-wider"
            style={{ color: 'var(--fh-primary)' }}
          >
            {totalAol} AOL Scouts · {visitsDone}/{pipeline.packs.length} Visits · {totalBridged} Bridged
          </span>
          <h3 className="font-display text-xl font-bold">
            AOL Crossover &amp; Troop Directory
          </h3>
        </div>
        <div className="flex items-center gap-1.5 shrink-0">
          <button
            type="button"
            onClick={() => void handleCopyDirectory()}
            className="fh-btn-primary inline-flex h-8 items-center gap-1.5 px-3.5 text-xs"
          >
            <ClipboardCopy className="h-3.5 w-3.5" />
            Copy Directory
          </button>
          <ActionOverflowMenu
            ariaLabel="AOL directory actions"
            items={[
              {
                id: 'share',
                label: 'Share Directory with Cubmaster',
                icon: <Share2 className="h-3.5 w-3.5" />,
                onSelect: () => void handleShareDirectory(),
              },
              {
                id: 'add-troop',
                label: addingTroop ? 'Close Add Troop Form' : 'Add Frontier Troop Option',
                icon: <Plus className="h-3.5 w-3.5" />,
                onSelect: () => setAddingTroop((v) => !v),
              },
            ]}
          />
        </div>
      </div>

      {/* 4 Frontier Pack AOL Den Trackers (Clean Read Mode by Default) */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
        {pipeline.packs.map((pack) => {
          const isEditing = editingPackId === pack.unitId;
          return (
            <div key={pack.unitId} className="fieldhouse-subcard p-3.5 space-y-2.5 text-xs">
              <div className="flex items-center justify-between gap-2">
                <div>
                  <strong className="text-sm font-extrabold">{pack.packName}</strong>
                  <button
                    type="button"
                    onClick={() =>
                      setEditingPackId((prev) => (prev === pack.unitId ? null : pack.unitId))
                    }
                    className="ml-2 font-mono text-[11px] opacity-70 hover:opacity-100 underline"
                  >
                    {pack.crossoverDateLabel}
                  </button>
                </div>
                <button
                  type="button"
                  onClick={() => {
                    triggerHaptic(6);
                    onUpdateAolCrossover({
                      ...pipeline,
                      packs: pipeline.packs.map((p) =>
                        p.unitId === pack.unitId
                          ? { ...p, troopVisitCompleted: !p.troopVisitCompleted }
                          : p
                      ),
                    });
                  }}
                  className={`rounded-full px-2.5 py-1 text-[11px] font-bold transition ${
                    pack.troopVisitCompleted
                      ? 'bg-emerald-500/20 text-emerald-300'
                      : 'bg-amber-500/15 text-amber-300'
                  }`}
                >
                  {pack.troopVisitCompleted ? '✓ Visited' : 'Visit Due'}
                </button>
              </div>

              <div className="grid grid-cols-2 gap-2 tabular-nums">
                <div className="rounded-xl p-2 bg-black/15 flex items-center justify-between">
                  <span className="text-[11px] opacity-75">AOL Den</span>
                  <div className="flex items-center gap-1.5">
                    <button
                      type="button"
                      onClick={() =>
                        onUpdateAolCrossover({
                          ...pipeline,
                          packs: pipeline.packs.map((p) =>
                            p.unitId === pack.unitId
                              ? { ...p, aolDenCount: Math.max(0, p.aolDenCount - 1) }
                              : p
                          ),
                        })
                      }
                      className="fh-btn-tonal h-6 w-6 flex items-center justify-center"
                    >
                      <Minus className="h-3 w-3" />
                    </button>
                    <strong className="font-mono font-extrabold">{pack.aolDenCount}</strong>
                    <button
                      type="button"
                      onClick={() =>
                        onUpdateAolCrossover({
                          ...pipeline,
                          packs: pipeline.packs.map((p) =>
                            p.unitId === pack.unitId
                              ? { ...p, aolDenCount: p.aolDenCount + 1 }
                              : p
                          ),
                        })
                      }
                      className="fh-btn-tonal h-6 w-6 flex items-center justify-center"
                    >
                      <Plus className="h-3 w-3" />
                    </button>
                  </div>
                </div>

                <div className="rounded-xl p-2 bg-black/15 flex items-center justify-between">
                  <span className="text-[11px] opacity-75">Bridged</span>
                  <div className="flex items-center gap-1.5">
                    <button
                      type="button"
                      onClick={() =>
                        onUpdateAolCrossover({
                          ...pipeline,
                          packs: pipeline.packs.map((p) =>
                            p.unitId === pack.unitId
                              ? { ...p, bridgedCount: Math.max(0, p.bridgedCount - 1) }
                              : p
                          ),
                        })
                      }
                      className="fh-btn-tonal h-6 w-6 flex items-center justify-center"
                    >
                      <Minus className="h-3 w-3" />
                    </button>
                    <strong
                      className="font-mono font-extrabold"
                      style={{ color: 'var(--fh-primary)' }}
                    >
                      {pack.bridgedCount}
                    </strong>
                    <button
                      type="button"
                      onClick={() =>
                        onUpdateAolCrossover({
                          ...pipeline,
                          packs: pipeline.packs.map((p) =>
                            p.unitId === pack.unitId
                              ? { ...p, bridgedCount: p.bridgedCount + 1 }
                              : p
                          ),
                        })
                      }
                      className="fh-btn-tonal h-6 w-6 flex items-center justify-center"
                    >
                      <Plus className="h-3 w-3" />
                    </button>
                  </div>
                </div>
              </div>

              {isEditing ? (
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-1.5">
                  <input
                    type="text"
                    value={pack.crossoverDateLabel}
                    onChange={(e) =>
                      onUpdateAolCrossover({
                        ...pipeline,
                        packs: pipeline.packs.map((p) =>
                          p.unitId === pack.unitId
                            ? { ...p, crossoverDateLabel: e.target.value }
                            : p
                        ),
                      })
                    }
                    placeholder="Crossover date"
                    className="fh-input text-[11px] py-1.5"
                  />
                  <input
                    type="text"
                    value={pack.targetTroopsNote}
                    onChange={(e) =>
                      onUpdateAolCrossover({
                        ...pipeline,
                        packs: pipeline.packs.map((p) =>
                          p.unitId === pack.unitId
                            ? { ...p, targetTroopsNote: e.target.value }
                            : p
                        ),
                      })
                    }
                    placeholder="Target troops"
                    className="fh-input text-[11px] py-1.5"
                  />
                </div>
              ) : (
                <p className="truncate text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                  {pack.targetTroopsNote}
                </p>
              )}
            </div>
          );
        })}
      </div>

      {/* Shareable Frontier Troop Open-House Directory */}
      <div className="space-y-2 pt-2" style={{ borderTop: '1px solid var(--fh-outline)' }}>
        <div className="flex items-center justify-between">
          <h4 className="text-xs font-extrabold uppercase tracking-wider opacity-80">
            Frontier Troop Open-House Directory ({pipeline.troopDirectory.length})
          </h4>
          <button
            type="button"
            onClick={() => setAddingTroop((v) => !v)}
            className="fh-btn-tonal px-2.5 py-1 text-[11px]"
          >
            {addingTroop ? 'Cancel' : '+ Add Troop'}
          </button>
        </div>

        {addingTroop && (
          <form
            onSubmit={(e) => {
              e.preventDefault();
              if (!newTroopName.trim()) return;
              onUpdateAolCrossover({
                ...pipeline,
                troopDirectory: [
                  ...pipeline.troopDirectory,
                  {
                    id: `dir-${Date.now()}`,
                    troopName: newTroopName.trim(),
                    meetingNight: newTroopNight.trim() || 'Weeknights · 7:00 PM',
                    location: newTroopLoc.trim() || 'Frontier District',
                    unitModel: 'Scouts BSA Troop',
                    outdoorHighlight: 'Welcoming AOL den & family visits',
                  },
                ],
              });
              setNewTroopName('');
              setNewTroopNight('');
              setNewTroopLoc('');
              setAddingTroop(false);
              onToast('Added Frontier Troop option');
            }}
            className="fieldhouse-subcard p-3 grid grid-cols-1 sm:grid-cols-4 gap-2"
          >
            <input
              type="text"
              value={newTroopName}
              onChange={(e) => setNewTroopName(e.target.value)}
              placeholder="Troop # & Name"
              className="fh-input text-xs"
            />
            <input
              type="text"
              value={newTroopNight}
              onChange={(e) => setNewTroopNight(e.target.value)}
              placeholder="Meeting night"
              className="fh-input text-xs"
            />
            <input
              type="text"
              value={newTroopLoc}
              onChange={(e) => setNewTroopLoc(e.target.value)}
              placeholder="Town / Charter"
              className="fh-input text-xs"
            />
            <button type="submit" className="fh-btn-primary px-3 py-2 text-xs">
              Save Troop
            </button>
          </form>
        )}

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
          {pipeline.troopDirectory.map((tr) => (
            <div key={tr.id} className="fieldhouse-subcard p-3 text-xs space-y-1">
              <div className="flex items-center justify-between gap-2">
                <strong className="font-extrabold">{tr.troopName}</strong>
                <span
                  className="rounded-full px-2 py-0.5 text-[10px] font-bold"
                  style={{
                    backgroundColor: 'var(--fh-secondary-container)',
                    color: 'var(--fh-on-secondary-container)',
                  }}
                >
                  {tr.unitModel}
                </span>
              </div>
              <p className="font-semibold" style={{ color: 'var(--fh-primary)' }}>
                {tr.meetingNight} · {tr.location}
              </p>
              <p className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                {tr.outdoorHighlight}
              </p>
            </div>
          ))}
        </div>
      </div>
    </section>
  );
};

// ============================================================================
// 2. KLONDIKE / FIRST AID MEET SLED INSPECTION & PATROL DISPATCH GRID
// ============================================================================
export const SledInspectionAndDispatchStrip: React.FC<{
  stationJudge: StationJudgeState;
  onUpdateStationJudge: (updated: StationJudgeState) => void;
  onStartClockForPatrol?: (patrolName: string) => void;
  onToast: (msg: string) => void;
}> = ({ stationJudge, onUpdateStationJudge, onStartClockForPatrol, onToast }) => {
  const expected = stationJudge.expectedPatrols || DEFAULT_EXPECTED_PATROLS;
  const sledItems = stationJudge.sledInspectionItems || DEFAULT_SLED_INSPECTION_ITEMS;
  const [showSledChecklist, setShowSledChecklist] = useState(false);
  const [newDispatchPatrol, setNewDispatchPatrol] = useState('');
  const [applyTargetId, setApplyTargetId] = useState<string>(
    stationJudge.entries[0]?.id || ''
  );

  const sledScore = sledItems.reduce((s, item) => s + (item.checked ? item.points : 0), 0);
  const maxSledScore = sledItems.reduce((s, item) => s + item.points, 0) || 25;
  const normalized25 = Math.min(25, Math.round((sledScore / maxSledScore) * 25));

  const enRouteCount = expected.filter((p) => p.status === 'En Route').length;
  const onClockCount = expected.filter((p) => p.status === 'On Clock').length;
  const scoredCount = expected.filter((p) => p.status === 'Scored').length;

  return (
    <div className="space-y-3">
      {/* Expected Patrol Check-In & Rotation Grid */}
      <div className="fieldhouse-subcard p-3.5 space-y-2.5">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <Users className="h-4 w-4" style={{ color: 'var(--fh-primary)' }} />
            <span className="text-xs font-extrabold">
              Station Patrol Check-In ({scoredCount}/{expected.length} Scored · {enRouteCount} En
              Route{onClockCount > 0 ? ` · ${onClockCount} On Clock` : ''})
            </span>
          </div>
          <button
            type="button"
            onClick={() => setShowSledChecklist((v) => !v)}
            className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1 text-[11px]"
          >
            <PackageCheck className="h-3.5 w-3.5" />
            {showSledChecklist
              ? 'Hide Sled Check'
              : `Sled / Kit Check (${normalized25}/25 pts)`}
          </button>
        </div>

        <div className="flex flex-wrap gap-1.5">
          {expected.map((item) => {
            const nextStatus = nextDispatchStatus(item.status);
            const pillClass =
              item.status === 'Scored'
                ? 'bg-emerald-500/20 text-emerald-300'
                : item.status === 'On Clock'
                  ? 'bg-amber-500/25 text-amber-200 ring-1 ring-amber-400'
                  : 'bg-black/20 opacity-85';
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => {
                  triggerHaptic(8);
                  const updatedExpected = expected.map((p) =>
                    p.id === item.id ? { ...p, status: nextStatus } : p
                  );
                  const existsInScores = stationJudge.entries.some(
                    (e) =>
                      e.unitAndPatrolName.trim().toLowerCase() ===
                      item.unitAndPatrolName.trim().toLowerCase()
                  );
                  const nextEntries =
                    nextStatus === 'On Clock' && !existsInScores
                      ? [
                          {
                            id: `st-${Date.now()}`,
                            unitAndPatrolName: item.unitAndPatrolName,
                            patrolMethodScore: 20,
                            technicalSkillScore: 20,
                            scoutSpiritScore: 22,
                            safetyGearScore: normalized25,
                            judgeNote: '',
                          },
                          ...stationJudge.entries,
                        ]
                      : stationJudge.entries;

                  onUpdateStationJudge({
                    ...stationJudge,
                    expectedPatrols: updatedExpected,
                    entries: nextEntries,
                  });
                  if (nextStatus === 'On Clock') {
                    onStartClockForPatrol?.(item.unitAndPatrolName);
                    onToast(`${item.unitAndPatrolName} is ON CLOCK`);
                  }
                }}
                className={`inline-flex items-center gap-1.5 rounded-full px-3 py-1.5 text-xs font-bold transition ${pillClass}`}
                title="Tap to cycle En Route -> On Clock -> Scored"
              >
                {item.status === 'On Clock' && <Play className="h-3 w-3 fill-current" />}
                <span>{item.unitAndPatrolName}</span>
                <span className="rounded-full bg-black/25 px-1.5 py-0.2 text-[10px] font-mono">
                  {item.status}
                </span>
              </button>
            );
          })}
        </div>

        <form
          onSubmit={(e) => {
            e.preventDefault();
            const clean = newDispatchPatrol.trim();
            if (!clean) return;
            onUpdateStationJudge({
              ...stationJudge,
              expectedPatrols: [
                ...expected,
                { id: `disp-${Date.now()}`, unitAndPatrolName: clean, status: 'En Route' },
              ],
            });
            setNewDispatchPatrol('');
          }}
          className="flex gap-2 pt-1"
        >
          <input
            type="text"
            value={newDispatchPatrol}
            onChange={(e) => setNewDispatchPatrol(e.target.value)}
            placeholder="Add expected patrol (e.g. Troop 585 • Falcon Patrol)"
            className="fh-input flex-1 text-xs py-1.5"
          />
          <button type="submit" className="fh-btn-tonal px-3 py-1.5 text-xs">
            + Expect
          </button>
        </form>
      </div>

      {/* Collapsible 25-Pt Sled & First-Aid Kit Gear Inspection */}
      {showSledChecklist && (
        <div className="fieldhouse-subcard p-4 space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <h4 className="text-xs font-extrabold uppercase tracking-wider text-amber-300">
                Pre-Start Sled &amp; First-Aid Kit Inspection ({normalized25}/25 Safety &amp; Gear
                Pts)
              </h4>
              <p className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                Tap items present on sled/pack, then apply score directly to any patrol
              </p>
            </div>
            <button
              type="button"
              onClick={() =>
                onUpdateStationJudge({
                  ...stationJudge,
                  sledInspectionItems: sledItems.map((i) => ({ ...i, checked: true })),
                })
              }
              className="fh-btn-tonal px-2.5 py-1 text-[11px]"
            >
              Check All
            </button>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-1.5">
            {sledItems.map((item) => (
              <label
                key={item.id}
                className="flex cursor-pointer items-center justify-between gap-2 rounded-xl bg-black/15 px-3 py-2 text-xs"
              >
                <span className="flex items-center gap-2">
                  <input
                    type="checkbox"
                    checked={item.checked}
                    onChange={() =>
                      onUpdateStationJudge({
                        ...stationJudge,
                        sledInspectionItems: sledItems.map((x) =>
                          x.id === item.id ? { ...x, checked: !x.checked } : x
                        ),
                      })
                    }
                    className="h-4 w-4 rounded accent-amber-400"
                  />
                  <span className={item.checked ? 'font-semibold' : 'opacity-65'}>
                    {item.label}
                  </span>
                </span>
                <span className="font-mono text-[11px] font-bold text-amber-300">
                  +{item.points}
                </span>
              </label>
            ))}
          </div>

          {stationJudge.entries.length > 0 && (
            <div className="flex flex-wrap items-center gap-2 pt-1">
              <select
                value={applyTargetId || stationJudge.entries[0]?.id || ''}
                onChange={(e) => setApplyTargetId(e.target.value)}
                aria-label="Select patrol to apply sled inspection score"
                className="fh-input flex-1 text-xs py-1.5"
              >
                {stationJudge.entries.map((e) => (
                  <option key={e.id} value={e.id}>
                    {e.unitAndPatrolName} (currently {e.safetyGearScore}/25 Gear)
                  </option>
                ))}
              </select>
              <button
                type="button"
                onClick={() => {
                  const target =
                    stationJudge.entries.find((e) => e.id === applyTargetId) ||
                    stationJudge.entries[0];
                  if (!target) return;
                  triggerHaptic(10);
                  onUpdateStationJudge({
                    ...stationJudge,
                    entries: stationJudge.entries.map((e) =>
                      e.id === target.id ? { ...e, safetyGearScore: normalized25 } : e
                    ),
                  });
                  onToast(
                    `Applied ${normalized25}/25 Safety & Gear score to ${target.unitAndPatrolName}`
                  );
                }}
                className="fh-btn-primary px-3.5 py-2 text-xs"
              >
                Apply {normalized25}/25 to Patrol
              </button>
            </div>
          )}
        </div>
      )}
    </div>
  );
};

// ============================================================================
// 3. TROOP 377 OUTING COST, GAS & PATROL GRUBMASTER CALCULATOR
// ============================================================================
export const OutingCostAndGrubmasterCard: React.FC<{
  calculator: OutingCalculatorState;
  onUpdateCalculator: (updated: OutingCalculatorState) => void;
  onToast: (msg: string) => void;
}> = ({ calculator, onUpdateCalculator, onToast }) => {
  const budget = computeOutingBudget(calculator);

  const handleCopyParentNote = async () => {
    const txt = buildParentOutingPermissionNote(calculator, budget);
    await navigator.clipboard?.writeText(txt);
    onToast('Copied Parent Sign-Up, Trip Fee & Packing Note');
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex items-start justify-between gap-3">
        <div>
          <div className="flex items-center gap-2">
            <DollarSign className="h-4 w-4" style={{ color: 'var(--fh-primary)' }} />
            <h3 className="text-lg font-extrabold">Outing Fee &amp; Patrol Grubmaster Splitter</h3>
          </div>
          <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
            Synced live to {budget.totalHeadcount} participants ({calculator.youthCount} youth +{' '}
            {budget.totalHeadcount - calculator.youthCount} adults)
          </p>
        </div>
        <button
          type="button"
          onClick={() => void handleCopyParentNote()}
          className="fh-btn-primary inline-flex h-9 items-center gap-1.5 px-3.5 text-xs shrink-0"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Parent Brief
        </button>
      </div>

      {/* Live Output Strip */}
      <div className="grid grid-cols-3 gap-2.5 text-center tabular-nums">
        <div className="fieldhouse-subcard p-3">
          <span className="block text-[10px] font-bold uppercase opacity-70">Trip Fee / Person</span>
          <strong
            className="mt-0.5 block font-mono text-xl font-extrabold"
            style={{ color: 'var(--fh-primary)' }}
          >
            ${budget.recommendedPerScoutFee}
          </strong>
          <span className="text-[10px] opacity-65">Exact ${budget.exactPerPerson.toFixed(2)}</span>
        </div>
        <div className="fieldhouse-subcard p-3">
          <span className="block text-[10px] font-bold uppercase opacity-70">
            Grub Envelope / Patrol
          </span>
          <strong className="mt-0.5 block font-mono text-xl font-extrabold text-emerald-300">
            ${budget.perPatrolGrubEnvelope}
          </strong>
          <span className="text-[10px] opacity-65">
            {calculator.patrolCountForGrub ?? 3} Patrols
          </span>
        </div>
        <div className="fieldhouse-subcard p-3">
          <span className="block text-[10px] font-bold uppercase opacity-70">Total Outing</span>
          <strong className="mt-0.5 block font-mono text-xl font-extrabold">
            ${budget.grandTotal}
          </strong>
          <span className="text-[10px] opacity-65">
            ~${budget.perVehicleGasShare}/car fuel
          </span>
        </div>
      </div>

      {/* Steppers */}
      <div className="grid grid-cols-2 sm:grid-cols-3 gap-2.5 text-xs tabular-nums">
        {[
          {
            label: 'Site / Cabin Total ($)',
            val: calculator.campsiteFeeTotal ?? 120,
            step: 10,
            set: (v: number) => onUpdateCalculator({ ...calculator, campsiteFeeTotal: v }),
          },
          {
            label: 'Grubmaster ($ / Person)',
            val: calculator.grubmasterPerPersonBudget ?? 18,
            step: 1,
            set: (v: number) =>
              onUpdateCalculator({ ...calculator, grubmasterPerPersonBudget: v }),
          },
          {
            label: 'Fuel & Propane ($)',
            val: calculator.gasAndPropaneTotal ?? 65,
            step: 5,
            set: (v: number) => onUpdateCalculator({ ...calculator, gasAndPropaneTotal: v }),
          },
          {
            label: 'Program / Wood ($)',
            val: calculator.programSuppliesTotal ?? 25,
            step: 5,
            set: (v: number) => onUpdateCalculator({ ...calculator, programSuppliesTotal: v }),
          },
          {
            label: 'Cooking Patrols',
            val: calculator.patrolCountForGrub ?? 3,
            step: 1,
            min: 1,
            set: (v: number) => onUpdateCalculator({ ...calculator, patrolCountForGrub: v }),
          },
        ].map((ctrl) => (
          <div key={ctrl.label} className="fieldhouse-subcard p-2.5 space-y-1.5">
            <span className="block text-[11px] truncate opacity-75">{ctrl.label}</span>
            <div className="flex items-center justify-between">
              <button
                type="button"
                onClick={() => ctrl.set(Math.max(ctrl.min ?? 0, ctrl.val - ctrl.step))}
                className="fh-btn-tonal h-7 w-7 flex items-center justify-center"
              >
                <Minus className="h-3 w-3" />
              </button>
              <strong className="font-mono text-sm font-extrabold">{ctrl.val}</strong>
              <button
                type="button"
                onClick={() => ctrl.set(ctrl.val + ctrl.step)}
                className="fh-btn-tonal h-7 w-7 flex items-center justify-center"
              >
                <Plus className="h-3 w-3" />
              </button>
            </div>
          </div>
        ))}
      </div>
    </section>
  );
};

// ============================================================================
// 4. INTERACTIVE "IS THIS LEGAL IN 2027?" 3-TAP SCENARIO DECISION WIZARD
// ============================================================================
export const Interactive2027ScenarioWizard: React.FC<{
  onToast: (msg: string) => void;
}> = ({ onToast }) => {
  const [inputs, setInputs] = useState<WizardInputs>(DEFAULT_WIZARD_INPUTS);
  const verdict = evaluate2027Wizard(inputs);

  const handleCopyVerdict = async () => {
    const txt = [
      `2027 SCOUTING AMERICA SCENARIO VERDICT`,
      `Result: ${verdict.headline}`,
      `Why: ${verdict.explanation}`,
      `Ref: ${verdict.citation}`,
    ].join('\n');
    await navigator.clipboard?.writeText(txt);
    onToast('Copied 2027 Scenario Verdict & Citation');
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex items-start justify-between gap-3">
        <div>
          <span
            className="text-[11px] font-bold uppercase tracking-wider"
            style={{ color: 'var(--fh-primary)' }}
          >
            Interactive 2027 Decision Tree
          </span>
          <h3 className="text-lg font-extrabold">
            &ldquo;Is This Legal in 2027?&rdquo; Scenario Checker
          </h3>
        </div>
        <button
          type="button"
          onClick={() => setInputs(DEFAULT_WIZARD_INPUTS)}
          className="fh-btn-tonal inline-flex h-8 items-center gap-1 px-2.5 text-xs"
        >
          <RotateCcw className="h-3.5 w-3.5" />
          Reset
        </button>
      </div>

      <SegmentedSubNav<WizardScenarioType>
        active={inputs.scenario}
        onSelect={(sc) => setInputs({ ...inputs, scenario: sc })}
        items={[
          { id: 'leadership', label: 'Two-Deep & Female 21+' },
          { id: 'transport', label: 'Carpool & 1-on-1' },
          { id: 'tenting', label: 'Tenting & Truddy' },
          { id: 'advancement', label: 'Jan 1 GTA & Grace' },
        ]}
      />

      {/* Scenario Controls */}
      {inputs.scenario === 'leadership' && (
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs">
          <div className="fieldhouse-subcard p-3.5 space-y-2">
            <span className="block text-[11px] font-bold opacity-75">Activity Format &amp; Youth</span>
            <div className="flex flex-wrap gap-2">
              <button
                type="button"
                onClick={() => setInputs({ ...inputs, isOvernight: !inputs.isOvernight })}
                className={`rounded-full px-3 py-1.5 font-bold ${
                  inputs.isOvernight ? 'fh-btn-primary' : 'fh-btn-tonal'
                }`}
              >
                {inputs.isOvernight ? 'Overnight Campout' : 'Daytime-Only Activity'}
              </button>
              <button
                type="button"
                onClick={() => setInputs({ ...inputs, hasFemaleYouth: !inputs.hasFemaleYouth })}
                className={`rounded-full px-3 py-1.5 font-bold ${
                  inputs.hasFemaleYouth ? 'fh-btn-primary' : 'fh-btn-tonal'
                }`}
              >
                {inputs.hasFemaleYouth ? 'Female Youth Present' : 'No Female Youth'}
              </button>
              <button
                type="button"
                onClick={() =>
                  setInputs({ ...inputs, countingMbcOnlyCode42: !inputs.countingMbcOnlyCode42 })
                }
                className={`rounded-full px-3 py-1.5 font-bold ${
                  inputs.countingMbcOnlyCode42
                    ? 'bg-rose-500/25 text-rose-200'
                    : 'fh-btn-tonal'
                }`}
              >
                {inputs.countingMbcOnlyCode42
                  ? 'Relying on MBC-Only (Code 42)'
                  : 'Unit/District Leaders Only'}
              </button>
            </div>
          </div>

          <div className="fieldhouse-subcard p-3.5 space-y-2.5 tabular-nums">
            <div className="flex items-center justify-between">
              <span>Registered 21+ Unit Leaders (Non-MBC)</span>
              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={() =>
                    setInputs({
                      ...inputs,
                      reg21LeadersNonMbc: Math.max(0, inputs.reg21LeadersNonMbc - 1),
                    })
                  }
                  className="fh-btn-tonal h-7 w-7 flex items-center justify-center"
                >
                  <Minus className="h-3 w-3" />
                </button>
                <strong className="font-mono text-base">{inputs.reg21LeadersNonMbc}</strong>
                <button
                  type="button"
                  onClick={() =>
                    setInputs({ ...inputs, reg21LeadersNonMbc: inputs.reg21LeadersNonMbc + 1 })
                  }
                  className="fh-btn-tonal h-7 w-7 flex items-center justify-center"
                >
                  <Plus className="h-3 w-3" />
                </button>
              </div>
            </div>
            <div className="flex items-center justify-between">
              <span>Registered Female 21+ Leaders</span>
              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={() =>
                    setInputs({
                      ...inputs,
                      regFemale21Leaders: Math.max(0, inputs.regFemale21Leaders - 1),
                    })
                  }
                  className="fh-btn-tonal h-7 w-7 flex items-center justify-center"
                >
                  <Minus className="h-3 w-3" />
                </button>
                <strong className="font-mono text-base">{inputs.regFemale21Leaders}</strong>
                <button
                  type="button"
                  onClick={() =>
                    setInputs({ ...inputs, regFemale21Leaders: inputs.regFemale21Leaders + 1 })
                  }
                  className="fh-btn-tonal h-7 w-7 flex items-center justify-center"
                >
                  <Plus className="h-3 w-3" />
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      {inputs.scenario === 'transport' && (
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs">
          <div className="fieldhouse-subcard p-3.5 space-y-2">
            <span className="block text-[11px] font-bold opacity-75">Vehicle Conditions</span>
            <div className="flex flex-wrap gap-2">
              <button
                type="button"
                onClick={() =>
                  setInputs({ ...inputs, isParentOnlyOwnChild: !inputs.isParentOnlyOwnChild })
                }
                className={`rounded-full px-3 py-1.5 font-bold ${
                  inputs.isParentOnlyOwnChild ? 'fh-btn-primary' : 'fh-btn-tonal'
                }`}
              >
                {inputs.isParentOnlyOwnChild
                  ? 'Parent Driving ONLY Own Child'
                  : 'Shared Unit Carpool'}
              </button>
              <button
                type="button"
                onClick={() =>
                  setInputs({ ...inputs, allSeatbeltsWorking: !inputs.allSeatbeltsWorking })
                }
                className={`rounded-full px-3 py-1.5 font-bold ${
                  inputs.allSeatbeltsWorking
                    ? 'bg-emerald-500/20 text-emerald-300'
                    : 'bg-rose-500/25 text-rose-200'
                }`}
              >
                {inputs.allSeatbeltsWorking
                  ? '✓ Working Seatbelt Per Rider'
                  : 'Missing Belt / E-Scooter / Truck Bed'}
              </button>
            </div>
          </div>

          <div className="fieldhouse-subcard p-3.5 space-y-2.5 tabular-nums">
            <div className="flex items-center justify-between">
              <span>Adults in This Vehicle</span>
              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={() =>
                    setInputs({
                      ...inputs,
                      adultsInVehicle: Math.max(1, inputs.adultsInVehicle - 1),
                    })
                  }
                  className="fh-btn-tonal h-7 w-7 flex items-center justify-center"
                >
                  <Minus className="h-3 w-3" />
                </button>
                <strong className="font-mono text-base">{inputs.adultsInVehicle}</strong>
                <button
                  type="button"
                  onClick={() =>
                    setInputs({ ...inputs, adultsInVehicle: inputs.adultsInVehicle + 1 })
                  }
                  className="fh-btn-tonal h-7 w-7 flex items-center justify-center"
                >
                  <Plus className="h-3 w-3" />
                </button>
              </div>
            </div>
            <div className="flex items-center justify-between">
              <span>Youth in This Vehicle</span>
              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={() =>
                    setInputs({
                      ...inputs,
                      youthInVehicle: Math.max(0, inputs.youthInVehicle - 1),
                    })
                  }
                  className="fh-btn-tonal h-7 w-7 flex items-center justify-center"
                >
                  <Minus className="h-3 w-3" />
                </button>
                <strong className="font-mono text-base">{inputs.youthInVehicle}</strong>
                <button
                  type="button"
                  onClick={() =>
                    setInputs({ ...inputs, youthInVehicle: inputs.youthInVehicle + 1 })
                  }
                  className="fh-btn-tonal h-7 w-7 flex items-center justify-center"
                >
                  <Plus className="h-3 w-3" />
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      {inputs.scenario === 'tenting' && (
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs">
          <div className="fieldhouse-subcard p-3.5 space-y-2">
            <span className="block text-[11px] font-bold opacity-75">Program &amp; Tent Pairing</span>
            <div className="flex flex-wrap gap-2">
              <button
                type="button"
                onClick={() =>
                  setInputs({
                    ...inputs,
                    programLevel:
                      inputs.programLevel === 'Scouts BSA' ? 'Cub Scouts' : 'Scouts BSA',
                  })
                }
                className="fh-btn-primary rounded-full px-3 py-1.5 font-bold"
              >
                Program: {inputs.programLevel}
              </button>
              <button
                type="button"
                onClick={() =>
                  setInputs({
                    ...inputs,
                    adultSharingWithOwnChild: !inputs.adultSharingWithOwnChild,
                  })
                }
                className={`rounded-full px-3 py-1.5 font-bold ${
                  inputs.adultSharingWithOwnChild ? 'bg-amber-500/25 text-amber-200' : 'fh-btn-tonal'
                }`}
              >
                {inputs.adultSharingWithOwnChild
                  ? 'Parent Sharing Tent w/ Own Child'
                  : 'Adults Tent Separately'}
              </button>
              <button
                type="button"
                onClick={() => setInputs({ ...inputs, youthSameGender: !inputs.youthSameGender })}
                className={`rounded-full px-3 py-1.5 font-bold ${
                  inputs.youthSameGender
                    ? 'bg-emerald-500/20 text-emerald-300'
                    : 'bg-rose-500/25 text-rose-200'
                }`}
              >
                {inputs.youthSameGender ? 'Same-Gender Youth Tent' : 'Mixed-Gender Youth Tent'}
              </button>
            </div>
          </div>

          <div className="fieldhouse-subcard p-3.5 space-y-2.5 tabular-nums">
            <div className="flex items-center justify-between">
              <span>Youth Tentmate Age Gap (Years)</span>
              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={() =>
                    setInputs({
                      ...inputs,
                      youthAgeGapYears: Math.max(0, inputs.youthAgeGapYears - 1),
                    })
                  }
                  className="fh-btn-tonal h-7 w-7 flex items-center justify-center"
                >
                  <Minus className="h-3 w-3" />
                </button>
                <strong className="font-mono text-base">{inputs.youthAgeGapYears} yr</strong>
                <button
                  type="button"
                  onClick={() =>
                    setInputs({
                      ...inputs,
                      youthAgeGapYears: Math.min(5, inputs.youthAgeGapYears + 1),
                    })
                  }
                  className="fh-btn-tonal h-7 w-7 flex items-center justify-center"
                >
                  <Plus className="h-3 w-3" />
                </button>
              </div>
            </div>
            <div className="flex items-center justify-between">
              <span>Mixed-Gender Buddy Group Size</span>
              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={() =>
                    setInputs({
                      ...inputs,
                      mixedGenderBuddySize: inputs.mixedGenderBuddySize === 3 ? 2 : 3,
                    })
                  }
                  className="fh-btn-tonal px-3 py-1 text-xs font-bold"
                >
                  {inputs.mixedGenderBuddySize === 3 ? '3-Scout "Truddy"' : '2-Scout Pair'}
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      {inputs.scenario === 'advancement' && (
        <div className="fieldhouse-subcard p-3.5 flex flex-wrap gap-2 text-xs">
          <button
            type="button"
            onClick={() =>
              setInputs({ ...inputs, startedBeforeJan1_2027: !inputs.startedBeforeJan1_2027 })
            }
            className={`rounded-full px-3.5 py-1.5 font-bold ${
              inputs.startedBeforeJan1_2027 ? 'fh-btn-primary' : 'fh-btn-tonal'
            }`}
          >
            {inputs.startedBeforeJan1_2027
              ? 'Started Rank/Badge BEFORE Jan 1, 2027'
              : 'Started ON/AFTER Jan 1, 2027'}
          </button>
          <button
            type="button"
            onClick={() =>
              setInputs({
                ...inputs,
                startingNextRankOrNewBadge: !inputs.startingNextRankOrNewBadge,
              })
            }
            className={`rounded-full px-3.5 py-1.5 font-bold ${
              inputs.startingNextRankOrNewBadge ? 'bg-amber-500/25 text-amber-200' : 'fh-btn-tonal'
            }`}
          >
            {inputs.startingNextRankOrNewBadge
              ? 'Advancing to NEXT Rank / New Badge'
              : 'Finishing Current Underway Rank/Badge'}
          </button>
          <button
            type="button"
            onClick={() =>
              setInputs({
                ...inputs,
                registrationInGraceWindow2027: !inputs.registrationInGraceWindow2027,
              })
            }
            className={`rounded-full px-3.5 py-1.5 font-bold ${
              inputs.registrationInGraceWindow2027
                ? 'bg-rose-500/25 text-rose-200'
                : 'bg-emerald-500/20 text-emerald-300'
            }`}
          >
            {inputs.registrationInGraceWindow2027
              ? 'Registration Expired (Relying on Old Grace)'
              : '✓ Active Unexpired Registration'}
          </button>
        </div>
      )}

      {/* Live Verdict Banner */}
      <div
        className={`rounded-2xl p-4 space-y-2 border ${
          verdict.compliant
            ? 'bg-emerald-500/12 border-emerald-500/40'
            : 'bg-rose-500/12 border-rose-500/40'
        }`}
      >
        <div className="flex items-start justify-between gap-3">
          <div className="flex items-center gap-2">
            {verdict.compliant ? (
              <CheckCircle2 className="h-5 w-5 text-emerald-400 shrink-0" />
            ) : (
              <AlertTriangle className="h-5 w-5 text-rose-400 shrink-0" />
            )}
            <h4 className="text-sm font-extrabold">{verdict.headline}</h4>
          </div>
          <button
            type="button"
            onClick={() => void handleCopyVerdict()}
            className="fh-btn-tonal inline-flex items-center gap-1 px-3 py-1 text-xs shrink-0"
          >
            <ClipboardCopy className="h-3.5 w-3.5" />
            Copy Verdict
          </button>
        </div>
        <p className="text-xs leading-relaxed">{verdict.explanation}</p>
        <p className="font-mono text-[11px] opacity-75">{verdict.citation}</p>
      </div>
    </section>
  );
};

// ============================================================================
// 5. ROLLING 5-SLOT OFFLINE SNAPSHOT VAULT (SETTINGS MODAL)
// ============================================================================
export const SnapshotVaultSection: React.FC<{
  state: FieldhouseState;
  onRestoreState: (restored: FieldhouseState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onRestoreState, onToast }) => {
  const [snapshots, setSnapshots] = useState<OfflineVaultSnapshot[]>(() => loadSnapshotVault());

  const handleSaveManual = () => {
    triggerHaptic(8);
    const label = `Checkpoint · ${new Date().toLocaleTimeString([], {
      hour: '2-digit',
      minute: '2-digit',
    })}`;
    const next = saveSnapshotToVault(state, label, 0);
    setSnapshots(next);
    onToast('Saved offline snapshot to 5-slot vault');
  };

  return (
    <div className="fieldhouse-subcard p-4 space-y-3">
      <div className="flex items-center justify-between gap-2">
        <div className="flex items-center gap-2">
          <History className="h-4 w-4" style={{ color: 'var(--fh-primary)' }} />
          <div>
            <h3 className="text-xs font-extrabold uppercase tracking-wider">
              5-Slot Offline Snapshot Vault
            </h3>
            <p className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
              Instant on-device rollback checkpoints (no file hunting needed)
            </p>
          </div>
        </div>
        <button
          type="button"
          onClick={handleSaveManual}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3 py-1.5 text-xs shrink-0"
        >
          <Save className="h-3.5 w-3.5" />
          Save Slot
        </button>
      </div>

      {snapshots.length === 0 ? (
        <p className="text-xs opacity-70">
          No checkpoints saved yet — tap Save Slot or edit your workspace to auto-checkpoint.
        </p>
      ) : (
        <div className="space-y-1.5">
          {snapshots.map((snap) => (
            <div
              key={snap.id}
              className="flex items-center justify-between gap-2 rounded-xl bg-black/15 px-3 py-2 text-xs"
            >
              <div className="min-w-0">
                <strong className="block truncate font-bold">{snap.label}</strong>
                <span className="font-mono text-[10px] opacity-70">
                  {snap.savedAt.slice(0, 16).replace('T', ' ')} · {snap.unitsCount} units ·{' '}
                  {snap.contactsCount} logs
                </span>
              </div>
              <button
                type="button"
                onClick={() => {
                  try {
                    const parsed = JSON.parse(snap.payloadJson) as FieldhouseState;
                    if (parsed && Array.isArray(parsed.units)) {
                      triggerHaptic(10);
                      onRestoreState({
                        ...parsed,
                        updatedAt: new Date().toISOString(),
                      });
                      onToast(`Restored "${snap.label}"`);
                    }
                  } catch {
                    onToast('Snapshot corrupted');
                  }
                }}
                className="fh-btn-tonal px-2.5 py-1 text-[11px] font-bold shrink-0"
              >
                Restore
              </button>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};
