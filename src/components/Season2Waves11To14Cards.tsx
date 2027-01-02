import React, { useState } from 'react';
import {
  Award,
  BookOpen,
  CheckCircle2,
  ClipboardCopy,
  DollarSign,
  Flag,
  HeartHandshake,
  MessageSquare,
  Plus,
  QrCode,
  ShieldCheck,
  Sparkles,
  Trash2,
  Users,
} from 'lucide-react';
import {
  FieldhouseState,
  RtBreakoutTrackId,
  Season2Wave11OperationsState,
  Season2Wave12OperationsState,
  Season2Wave13OperationsState,
  Season2Wave14OperationsState,
  Troop377FundraiserType,
} from '../types';
import { triggerHaptic } from './HeaderMilestones';
import {
  buildOleyRtFacilitationPacketText,
  buildPackDenOnboardingBriefText,
  buildRtNewCubLeaderWelcomeScriptText,
  buildTroop377FundraiserAndStewardshipBriefText,
  buildTroopPlcCoachingBriefText,
  DEN_ACTIVATION_PACK_SPECS,
  evaluateOleyRtInteractiveSuite,
  evaluatePackDenOnboardingPortfolio,
  evaluateTroop377MultiFundraiserAndStewardship,
  evaluateTroopPatrolMethodPortfolio,
  FUNDRAISER_PRESET_TYPES,
  PATROL_COACHING_TROOP_SPECS,
  PATROL_CUB_RT_FUNDRAISING_2027_RULINGS,
  resolveSeason2Wave11Operations,
  resolveSeason2Wave12Operations,
  resolveSeason2Wave13Operations,
  resolveSeason2Wave14Operations,
  RT_12_MONTH_BREAKOUT_LESSON_LIBRARY,
  RT_BREAKOUT_TRACKS,
} from '../utils/season2Waves11To14Suite';
import { FRONTIER_44_UNIT_CODES } from '../utils/wave9FieldSuite';

// ============================================================================
// 1. TROOP PATROL METHOD COACHING, YOUTH PLC & ASM ROLE-CLARITY CARD (WAVE 11)
// ============================================================================

interface TroopPatrolMethodAndPlcCoachingCardProps {
  state: FieldhouseState;
  defaultTroopId?: string;
  showTroop377AsmMatrix?: boolean;
  onUpdateSeason2Wave11: (next: Season2Wave11OperationsState) => void;
  onToast: (msg: string) => void;
}

export const TroopPatrolMethodAndPlcCoachingCard: React.FC<
  TroopPatrolMethodAndPlcCoachingCardProps
> = ({
  state,
  defaultTroopId = 'troop-358',
  showTroop377AsmMatrix = true,
  onUpdateSeason2Wave11,
  onToast,
}) => {
  const [selectedTroopId, setSelectedTroopId] = useState<string>(defaultTroopId);
  const s2w11 = resolveSeason2Wave11Operations(state);
  const summary = evaluateTroopPatrolMethodPortfolio(state);
  const activeRow =
    summary.troopRows.find((r) => r.unitId === selectedTroopId) || summary.troopRows[0];
  const plan = activeRow.plan;

  const updateActivePlan = (
    patch: Partial<typeof plan>
  ) => {
    triggerHaptic(6);
    onUpdateSeason2Wave11({
      ...s2w11,
      troopPatrolCoachingByTroop: {
        ...s2w11.troopPatrolCoachingByTroop,
        [activeRow.unitId]: {
          ...plan,
          ...patch,
        },
      },
    });
  };

  const handleCopyBrief = async () => {
    triggerHaptic(10);
    const text = buildTroopPlcCoachingBriefText(state);
    try {
      await navigator.clipboard.writeText(text);
      onToast('Copied Patrol Method & Youth PLC coaching brief');
    } catch {
      onToast('Prepared Patrol Method brief');
    }
  };

  return (
    <section
      className="rounded-3xl p-5 space-y-4"
      style={{
        backgroundColor: 'var(--fh-surface)',
        border: '1px solid var(--fh-outline)',
      }}
    >
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <div className="flex items-center gap-2 text-xs font-extrabold uppercase tracking-wider text-amber-400">
            <Flag className="h-3.5 w-3.5" />
            <span>Troop Patrol Method & Youth PLC Mentoring</span>
          </div>
          <h3 className="mt-1 text-base font-extrabold">
            Youth-Led PLC Rubric, Elections/ILST & Patrol Autonomy
          </h3>
          <p className="text-xs opacity-75">
            Troops 358B, 585F & 377F • Aggregate counts & POR titles only (zero Youth PII)
          </p>
        </div>

        <div className="flex items-center gap-2">
          <span className="rounded-full bg-emerald-500/15 px-3 py-1 text-xs font-extrabold text-emerald-300">
            {summary.compactBadge}
          </span>
          <button
            type="button"
            onClick={handleCopyBrief}
            className="fh-btn-secondary inline-flex items-center gap-1.5 rounded-full px-3 py-1.5 text-xs font-extrabold"
          >
            <ClipboardCopy className="h-3.5 w-3.5" />
            Copy PLC Brief
          </button>
        </div>
      </div>

      {/* Troop Selector Pills */}
      <div className="flex flex-wrap gap-2">
        {PATROL_COACHING_TROOP_SPECS.map((spec) => {
          const row = summary.troopRows.find((r) => r.unitId === spec.unitId);
          const active = activeRow.unitId === spec.unitId;
          return (
            <button
              key={spec.unitId}
              type="button"
              onClick={() => {
                triggerHaptic(6);
                setSelectedTroopId(spec.unitId);
              }}
              className={`rounded-full px-3.5 py-1.5 text-xs font-extrabold transition ${
                active
                  ? 'bg-amber-500 text-slate-950'
                  : 'bg-white/5 hover:bg-white/10 opacity-85'
              }`}
            >
              {spec.badgeLabel} ({row?.readinessChecksPassed || 0}/5)
            </button>
          );
        })}
      </div>

      {/* 1-5 Youth-Led vs Adult-Run PLC Balance Rubric */}
      <div
        className="rounded-2xl p-4 space-y-3"
        style={{ backgroundColor: 'var(--fh-surface-low)' }}
      >
        <div className="flex flex-wrap items-center justify-between gap-2">
          <span className="text-xs font-extrabold">
            {activeRow.displayName} — Youth-Led vs. Adult-Run PLC Balance:
          </span>
          <span className="text-xs font-bold text-amber-300">
            {activeRow.youthLedTierLabel}
          </span>
        </div>
        <div className="flex flex-wrap gap-2">
          {[0, 1, 2, 3, 4, 5].map((score) => (
            <button
              key={score}
              type="button"
              onClick={() => updateActivePlan({ plcYouthLedScore: score })}
              className={`rounded-xl px-3 py-1.5 text-xs font-extrabold transition ${
                plan.plcYouthLedScore === score
                  ? 'bg-amber-500 text-slate-950'
                  : 'bg-white/5 hover:bg-white/10'
              }`}
            >
              {score === 0 ? 'Unset' : `${score}/5`}
            </button>
          ))}
        </div>

        <div className="grid gap-2 sm:grid-cols-2 pt-1">
          <label className="flex items-center gap-2.5 rounded-xl bg-white/5 px-3 py-2 text-xs font-semibold cursor-pointer">
            <input
              type="checkbox"
              checked={plan.monthlyPlcHeldWithWrittenAgenda}
              onChange={(e) =>
                updateActivePlan({ monthlyPlcHeldWithWrittenAgenda: e.target.checked })
              }
              className="h-4 w-4 accent-amber-500"
            />
            <span>Monthly SPL-Led PLC w/ Written Agenda</span>
          </label>
          <label className="flex items-center gap-2.5 rounded-xl bg-white/5 px-3 py-2 text-xs font-semibold cursor-pointer">
            <input
              type="checkbox"
              checked={plan.annualYouthPlanningConferenceLedBySpl}
              onChange={(e) =>
                updateActivePlan({
                  annualYouthPlanningConferenceLedBySpl: e.target.checked,
                })
              }
              className="h-4 w-4 accent-amber-500"
            />
            <span>SPL-Led Annual Planning Conference</span>
          </label>
          <label className="flex items-center gap-2.5 rounded-xl bg-white/5 px-3 py-2 text-xs font-semibold cursor-pointer">
            <input
              type="checkbox"
              checked={plan.ilstDeliveredWithin45Days}
              onChange={(e) =>
                updateActivePlan({ ilstDeliveredWithin45Days: e.target.checked })
              }
              className="h-4 w-4 accent-amber-500"
            />
            <span>ILST Delivered Within 45 Days of Elections</span>
          </label>
          <label className="flex items-center gap-2.5 rounded-xl bg-white/5 px-3 py-2 text-xs font-semibold cursor-pointer">
            <input
              type="checkbox"
              checked={plan.patrolMenuAndCampcraftAutonomyVerified}
              onChange={(e) =>
                updateActivePlan({
                  patrolMenuAndCampcraftAutonomyVerified: e.target.checked,
                })
              }
              className="h-4 w-4 accent-amber-500"
            />
            <span>Patrol Menu & Campsite Cooking Autonomy</span>
          </label>
        </div>

        {/* Elections, ILST & Patrol Spirit Counters */}
        <div className="grid gap-3 sm:grid-cols-4 pt-2">
          <label className="space-y-1 text-xs">
            <span className="opacity-75 font-bold">Next Youth Election</span>
            <input
              type="date"
              value={plan.nextYouthElectionDate}
              onChange={(e) =>
                updateActivePlan({ nextYouthElectionDate: e.target.value })
              }
              className="w-full rounded-xl bg-white/5 px-3 py-2 text-xs font-semibold"
            />
          </label>
          <label className="space-y-1 text-xs">
            <span className="opacity-75 font-bold">ILST Trained Youth (#)</span>
            <input
              type="number"
              min={0}
              value={plan.trainedYouthLeadersCount}
              onChange={(e) =>
                updateActivePlan({
                  trainedYouthLeadersCount: Math.max(0, Number(e.target.value) || 0),
                })
              }
              className="w-full rounded-xl bg-white/5 px-3 py-2 text-xs font-semibold"
            />
          </label>
          <label className="space-y-1 text-xs">
            <span className="opacity-75 font-bold">Active Patrols (#)</span>
            <input
              type="number"
              min={0}
              value={plan.activePatrolsCount}
              onChange={(e) =>
                updateActivePlan({
                  activePatrolsCount: Math.max(0, Number(e.target.value) || 0),
                })
              }
              className="w-full rounded-xl bg-white/5 px-3 py-2 text-xs font-semibold"
            />
          </label>
          <label className="space-y-1 text-xs">
            <span className="opacity-75 font-bold">Flags & Yells Ready (#)</span>
            <input
              type="number"
              min={0}
              value={plan.patrolsWithFlagsAndYellsCount}
              onChange={(e) =>
                updateActivePlan({
                  patrolsWithFlagsAndYellsCount: Math.max(
                    0,
                    Number(e.target.value) || 0
                  ),
                })
              }
              className="w-full rounded-xl bg-white/5 px-3 py-2 text-xs font-semibold"
            />
          </label>
        </div>

        <label className="block space-y-1 text-xs pt-1">
          <span className="opacity-75 font-bold">
            Collaborative Patrol Method Observation / Goal (Shareable, Non-Confidential)
          </span>
          <input
            type="text"
            placeholder="e.g., SPL running opening & inter-patrol knot relay; spring ILST targeted after elections"
            value={plan.coachingObservationNote}
            onChange={(e) =>
              updateActivePlan({ coachingObservationNote: e.target.value })
            }
            className="w-full rounded-xl bg-white/5 px-3 py-2 text-xs"
          />
        </label>
      </div>

      {/* Troop 377F Scoutmaster Minute & ASM Coaching Role-Clarity Matrix */}
      {showTroop377AsmMatrix && (
        <div
          className="rounded-2xl p-4 space-y-3"
          style={{ backgroundColor: 'var(--fh-surface-low)' }}
        >
          <div className="flex flex-wrap items-center justify-between gap-2">
            <span className="text-xs font-extrabold text-amber-300">
              Troop 377F ASM Role-Clarity & Scoutmaster Minute Rotation ({summary.asmAssignedRolesCount}/
              {s2w11.troop377AsmCoachingMatrix.length} Assigned)
            </span>
            <span className="text-[11px] opacity-70">
              Youth POR titles only • Zero Youth PII
            </span>
          </div>

          <div className="space-y-2">
            {s2w11.troop377AsmCoachingMatrix.map((asm) => (
              <div
                key={asm.id}
                className="grid gap-2 sm:grid-cols-12 items-center rounded-xl bg-white/5 p-2.5 text-xs"
              >
                <div className="sm:col-span-3 font-extrabold">{asm.adultName}</div>
                <div className="sm:col-span-4">
                  <input
                    type="text"
                    placeholder="Mentored Youth POR / Patrol Area (e.g., QM & Scribe)"
                    value={asm.mentoredYouthPorOrPatrolArea}
                    onChange={(e) => {
                      const nowIso = new Date().toISOString();
                      onUpdateSeason2Wave11({
                        ...s2w11,
                        troop377AsmCoachingMatrix: s2w11.troop377AsmCoachingMatrix.map(
                          (row) =>
                            row.id === asm.id
                              ? {
                                  ...row,
                                  mentoredYouthPorOrPatrolArea: e.target.value,
                                  updatedAt: nowIso,
                                }
                              : row
                        ),
                      });
                    }}
                    className="w-full rounded-lg bg-black/20 px-2.5 py-1.5 text-xs"
                  />
                </div>
                <div className="sm:col-span-2">
                  <input
                    type="date"
                    value={asm.nextScoutmasterMinuteDate}
                    onChange={(e) => {
                      const nowIso = new Date().toISOString();
                      onUpdateSeason2Wave11({
                        ...s2w11,
                        troop377AsmCoachingMatrix: s2w11.troop377AsmCoachingMatrix.map(
                          (row) =>
                            row.id === asm.id
                              ? {
                                  ...row,
                                  nextScoutmasterMinuteDate: e.target.value,
                                  updatedAt: nowIso,
                                }
                              : row
                        ),
                      });
                    }}
                    className="w-full rounded-lg bg-black/20 px-2 py-1.5 text-xs"
                  />
                </div>
                <div className="sm:col-span-3">
                  <input
                    type="text"
                    placeholder="SM Minute Theme (Oath/Law point)"
                    value={asm.minuteThemeNote}
                    onChange={(e) => {
                      const nowIso = new Date().toISOString();
                      onUpdateSeason2Wave11({
                        ...s2w11,
                        troop377AsmCoachingMatrix: s2w11.troop377AsmCoachingMatrix.map(
                          (row) =>
                            row.id === asm.id
                              ? {
                                  ...row,
                                  minuteThemeNote: e.target.value,
                                  updatedAt: nowIso,
                                }
                              : row
                        ),
                      });
                    }}
                    className="w-full rounded-lg bg-black/20 px-2.5 py-1.5 text-xs"
                  />
                </div>
              </div>
            ))}
          </div>
        </div>
      )}
    </section>
  );
};

// ============================================================================
// 2. PACK DEN LEADER ONBOARDING & LION/TIGER FAMILY ACTIVATION CARD (WAVE 12)
// ============================================================================

interface PackDenLeaderAndLionTigerActivationCardProps {
  state: FieldhouseState;
  onUpdateSeason2Wave12: (next: Season2Wave12OperationsState) => void;
  onToast: (msg: string) => void;
}

export const PackDenLeaderAndLionTigerActivationCard: React.FC<
  PackDenLeaderAndLionTigerActivationCardProps
> = ({ state, onUpdateSeason2Wave12, onToast }) => {
  const [selectedPackId, setSelectedPackId] = useState<string>('pack-307');
  const s2w12 = resolveSeason2Wave12Operations(state);
  const summary = evaluatePackDenOnboardingPortfolio(state);
  const activeRow =
    summary.packRows.find((r) => r.unitId === selectedPackId) || summary.packRows[0];
  const plan = activeRow.plan;

  const updatePackPlan = (patch: Partial<typeof plan>) => {
    triggerHaptic(6);
    onUpdateSeason2Wave12({
      ...s2w12,
      packDenActivationByPack: {
        ...s2w12.packDenActivationByPack,
        [activeRow.unitId]: {
          ...plan,
          ...patch,
        },
      },
    });
  };

  const handleCopyBrief = async () => {
    triggerHaptic(10);
    const text = buildPackDenOnboardingBriefText(state);
    try {
      await navigator.clipboard.writeText(text);
      onToast('Copied 4-Pack Den Leader & Lion/Tiger activation brief');
    } catch {
      onToast('Prepared Pack Den Onboarding brief');
    }
  };

  return (
    <section
      className="rounded-3xl p-5 space-y-4"
      style={{
        backgroundColor: 'var(--fh-surface)',
        border: '1px solid var(--fh-outline)',
      }}
    >
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <div className="flex items-center gap-2 text-xs font-extrabold uppercase tracking-wider text-amber-400">
            <Users className="h-3.5 w-3.5" />
            <span>Den Leader 30-Day Onboarding & Lion/Tiger Activation</span>
          </div>
          <h3 className="mt-1 text-base font-extrabold">
            Shared Parent Rotation, Micro-Volunteer Cards & Den Chief Pairing
          </h3>
          <p className="text-xs opacity-75">
            Packs 307F, 333F, 358B & 585F • Aggregate family counts only (zero Youth PII)
          </p>
        </div>

        <div className="flex items-center gap-2">
          <span className="rounded-full bg-emerald-500/15 px-3 py-1 text-xs font-extrabold text-emerald-300">
            {summary.compactBadge}
          </span>
          <button
            type="button"
            onClick={handleCopyBrief}
            className="fh-btn-secondary inline-flex items-center gap-1.5 rounded-full px-3 py-1.5 text-xs font-extrabold"
          >
            <ClipboardCopy className="h-3.5 w-3.5" />
            Copy Pack Plan
          </button>
        </div>
      </div>

      {/* Pack Selector Pills */}
      <div className="flex flex-wrap gap-2">
        {DEN_ACTIVATION_PACK_SPECS.map((spec) => {
          const row = summary.packRows.find((r) => r.unitId === spec.unitId);
          const active = activeRow.unitId === spec.unitId;
          return (
            <button
              key={spec.unitId}
              type="button"
              onClick={() => {
                triggerHaptic(6);
                setSelectedPackId(spec.unitId);
              }}
              className={`rounded-full px-3.5 py-1.5 text-xs font-extrabold transition ${
                active
                  ? 'bg-amber-500 text-slate-950'
                  : 'bg-white/5 hover:bg-white/10 opacity-85'
              }`}
            >
              {spec.badgeLabel} ({row?.microRolesFilledCount || 0}/4 Micro)
            </button>
          );
        })}
      </div>

      <div
        className="rounded-2xl p-4 space-y-3"
        style={{ backgroundColor: 'var(--fh-surface-low)' }}
      >
        {/* 30-Day Quick-Start & Lion/Tiger Checkboxes */}
        <div className="grid gap-2 sm:grid-cols-3">
          <label className="flex items-center gap-2.5 rounded-xl bg-white/5 px-3 py-2 text-xs font-semibold cursor-pointer">
            <input
              type="checkbox"
              checked={plan.safeguardingAndDenLeaderTraining30dDone}
              onChange={(e) =>
                updatePackPlan({
                  safeguardingAndDenLeaderTraining30dDone: e.target.checked,
                })
              }
              className="h-4 w-4 accent-amber-500"
            />
            <span>30-Day SAFEguarding + Den Training</span>
          </label>
          <label className="flex items-center gap-2.5 rounded-xl bg-white/5 px-3 py-2 text-xs font-semibold cursor-pointer">
            <input
              type="checkbox"
              checked={plan.denLeaderResourcesAndFirstTwoMeetingsReady}
              onChange={(e) =>
                updatePackPlan({
                  denLeaderResourcesAndFirstTwoMeetingsReady: e.target.checked,
                })
              }
              className="h-4 w-4 accent-amber-500"
            />
            <span>First 2 Den Plans & Kit Ready</span>
          </label>
          <label className="flex items-center gap-2.5 rounded-xl bg-white/5 px-3 py-2 text-xs font-semibold cursor-pointer">
            <input
              type="checkbox"
              checked={plan.sharedAdventureHostRotationPublished}
              onChange={(e) =>
                updatePackPlan({
                  sharedAdventureHostRotationPublished: e.target.checked,
                })
              }
              className="h-4 w-4 accent-amber-500"
            />
            <span>Lion/Tiger Shared Host Wheel</span>
          </label>
        </div>

        {/* Aggregate Counts & Den Chief Pairing */}
        <div className="grid gap-3 sm:grid-cols-6">
          <label className="space-y-1 text-xs">
            <span className="opacity-75 font-bold">New Den Ldrs</span>
            <input
              type="number"
              min={0}
              value={plan.newDenLeadersOnboardingCount}
              onChange={(e) =>
                updatePackPlan({
                  newDenLeadersOnboardingCount: Math.max(
                    0,
                    Number(e.target.value) || 0
                  ),
                })
              }
              className="w-full rounded-xl bg-white/5 px-2.5 py-2 text-xs font-semibold"
            />
          </label>
          <label className="space-y-1 text-xs">
            <span className="opacity-75 font-bold">Lion Families</span>
            <input
              type="number"
              min={0}
              value={plan.lionFamiliesCount}
              onChange={(e) =>
                updatePackPlan({
                  lionFamiliesCount: Math.max(0, Number(e.target.value) || 0),
                })
              }
              className="w-full rounded-xl bg-white/5 px-2.5 py-2 text-xs font-semibold"
            />
          </label>
          <label className="space-y-1 text-xs">
            <span className="opacity-75 font-bold">Tiger Families</span>
            <input
              type="number"
              min={0}
              value={plan.tigerFamiliesCount}
              onChange={(e) =>
                updatePackPlan({
                  tigerFamiliesCount: Math.max(0, Number(e.target.value) || 0),
                })
              }
              className="w-full rounded-xl bg-white/5 px-2.5 py-2 text-xs font-semibold"
            />
          </label>
          <label className="space-y-1 text-xs">
            <span className="opacity-75 font-bold">Den Chiefs Req</span>
            <input
              type="number"
              min={0}
              value={plan.denChiefsRequestedCount}
              onChange={(e) =>
                updatePackPlan({
                  denChiefsRequestedCount: Math.max(0, Number(e.target.value) || 0),
                })
              }
              className="w-full rounded-xl bg-white/5 px-2.5 py-2 text-xs font-semibold"
            />
          </label>
          <label className="space-y-1 text-xs">
            <span className="opacity-75 font-bold">Paired & Trained</span>
            <input
              type="number"
              min={0}
              value={plan.denChiefsTrainedAndPairedCount}
              onChange={(e) =>
                updatePackPlan({
                  denChiefsTrainedAndPairedCount: Math.max(
                    0,
                    Number(e.target.value) || 0
                  ),
                })
              }
              className="w-full rounded-xl bg-white/5 px-2.5 py-2 text-xs font-semibold"
            />
          </label>
          <label className="space-y-1 text-xs">
            <span className="opacity-75 font-bold">Partner Troop</span>
            <input
              type="text"
              placeholder={activeRow.defaultPartnerTroopHint}
              value={plan.partnerTroopCode}
              onChange={(e) => updatePackPlan({ partnerTroopCode: e.target.value })}
              className="w-full rounded-xl bg-white/5 px-2.5 py-2 text-xs font-semibold"
            />
          </label>
        </div>

        {/* 4 Pack Committee Micro-Volunteer Role Cards */}
        <div className="pt-1">
          <div className="mb-2 text-xs font-extrabold text-amber-300">
            Pack Committee Micro-Volunteer Role Cards ({activeRow.microRolesFilledCount}/4 Filled)
          </div>
          <div className="grid gap-2 sm:grid-cols-2">
            <label className="rounded-xl bg-white/5 p-2.5 text-xs space-y-1">
              <span className="font-bold opacity-80">1. Pinewood Weigh-In & Pit Pass Lead</span>
              <input
                type="text"
                placeholder="Parent volunteer name (adult only)"
                value={plan.pinewoodWeighInMicroLead}
                onChange={(e) =>
                  updatePackPlan({ pinewoodWeighInMicroLead: e.target.value })
                }
                className="w-full rounded-lg bg-black/20 px-2.5 py-1.5 text-xs"
              />
            </label>
            <label className="rounded-xl bg-white/5 p-2.5 text-xs space-y-1">
              <span className="font-bold opacity-80">2. Pack Snack & Hospitality Lead</span>
              <input
                type="text"
                placeholder="Parent volunteer name (adult only)"
                value={plan.snackCoordinatorMicroLead}
                onChange={(e) =>
                  updatePackPlan({ snackCoordinatorMicroLead: e.target.value })
                }
                className="w-full rounded-lg bg-black/20 px-2.5 py-1.5 text-xs"
              />
            </label>
            <label className="rounded-xl bg-white/5 p-2.5 text-xs space-y-1">
              <span className="font-bold opacity-80">3. Blue & Gold Decor / Photo Board Lead</span>
              <input
                type="text"
                placeholder="Parent volunteer name (adult only)"
                value={plan.blueAndGoldDecorMicroLead}
                onChange={(e) =>
                  updatePackPlan({ blueAndGoldDecorMicroLead: e.target.value })
                }
                className="w-full rounded-lg bg-black/20 px-2.5 py-1.5 text-xs"
              />
            </label>
            <label className="rounded-xl bg-white/5 p-2.5 text-xs space-y-1">
              <span className="font-bold opacity-80">4. Campfire Song & Skit Spark Lead</span>
              <input
                type="text"
                placeholder="Parent volunteer name (adult only)"
                value={plan.campfireSongMicroLead}
                onChange={(e) =>
                  updatePackPlan({ campfireSongMicroLead: e.target.value })
                }
                className="w-full rounded-lg bg-black/20 px-2.5 py-1.5 text-xs"
              />
            </label>
          </div>
        </div>
      </div>
    </section>
  );
};

// ============================================================================
// 3. OLEY ROUNDTABLE INTERACTIVE TABLE EXERCISES & 12-MONTH BREAKOUT LIBRARY (W11-13)
// ============================================================================

interface OleyRtInteractiveBreakoutsAndLibraryCardProps {
  state: FieldhouseState;
  onUpdateSeason2Wave11: (next: Season2Wave11OperationsState) => void;
  onUpdateSeason2Wave12: (next: Season2Wave12OperationsState) => void;
  onUpdateSeason2Wave13: (next: Season2Wave13OperationsState) => void;
  onOpenQrSheet?: (payload: {
    mode: 'report' | 'qr';
    title: string;
    subtitle: string;
    qrText: string;
    fullText: string;
  }) => void;
  onToast: (msg: string) => void;
}

export const OleyRtInteractiveBreakoutsAndLibraryCard: React.FC<
  OleyRtInteractiveBreakoutsAndLibraryCardProps
> = ({
  state,
  onUpdateSeason2Wave11,
  onUpdateSeason2Wave12,
  onUpdateSeason2Wave13,
  onOpenQrSheet,
  onToast,
}) => {
  const [subMode, setSubMode] = useState<'library' | 'opening' | 'welcome'>('library');
  const s2w11 = resolveSeason2Wave11Operations(state);
  const s2w12 = resolveSeason2Wave12Operations(state);
  const s2w13 = resolveSeason2Wave13Operations(state);
  const summary = evaluateOleyRtInteractiveSuite(state);

  const toggleLessonDone = () => {
    triggerHaptic(8);
    const key = summary.activeLessonCompletionKey;
    const exists = s2w13.completedLessonKeys.includes(key);
    onUpdateSeason2Wave13({
      ...s2w13,
      completedLessonKeys: exists
        ? s2w13.completedLessonKeys.filter((k) => k !== key)
        : [...s2w13.completedLessonKeys, key],
    });
  };

  const toggleFirstTimeUnit = (code: string) => {
    triggerHaptic(6);
    const exists = s2w13.firstTimeUnitCodes.includes(code);
    onUpdateSeason2Wave13({
      ...s2w13,
      firstTimeUnitCodes: exists
        ? s2w13.firstTimeUnitCodes.filter((c) => c !== code)
        : [...s2w13.firstTimeUnitCodes, code],
    });
  };

  const handleCopyPacket = async () => {
    triggerHaptic(10);
    const text = buildOleyRtFacilitationPacketText(state);
    try {
      await navigator.clipboard.writeText(text);
      onToast('Copied Oley Roundtable Facilitation & Table Exercise Packet');
    } catch {
      onToast('Prepared Oley Roundtable Facilitation Packet');
    }
  };

  const handleCopyCubHuddleScript = async () => {
    triggerHaptic(10);
    const text = buildRtNewCubLeaderWelcomeScriptText(state);
    try {
      await navigator.clipboard.writeText(text);
      onToast('Copied 15-Minute New Cub Leader Welcome Huddle Script');
    } catch {
      onToast('Prepared 15-Min Welcome Huddle Script');
    }
  };

  return (
    <section
      className="rounded-3xl p-5 space-y-4"
      style={{
        backgroundColor: 'var(--fh-surface)',
        border: '1px solid var(--fh-outline)',
      }}
    >
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <div className="flex items-center gap-2 text-xs font-extrabold uppercase tracking-wider text-amber-400">
            <MessageSquare className="h-3.5 w-3.5" />
            <span>Oley Roundtable Breakout Library & Table Exercises</span>
          </div>
          <h3 className="mt-1 text-base font-extrabold">
            12-Month Lesson Library, 10-Min Table Prompts, 3-Bullet Opening & 1-Q Pulse
          </h3>
          <p className="text-xs opacity-75">
            Christ Lutheran Church, Oley • Keeps announcements ≤10 min & fellowship interactive
          </p>
        </div>

        <div className="flex items-center gap-2">
          <span
            className={`rounded-full px-3 py-1 text-xs font-extrabold ${
              summary.openingUnderTenMinCompliant
                ? 'bg-emerald-500/15 text-emerald-300'
                : 'bg-amber-500/20 text-amber-300'
            }`}
          >
            {summary.compactBadge}
          </span>
          <button
            type="button"
            onClick={handleCopyPacket}
            className="fh-btn-secondary inline-flex items-center gap-1.5 rounded-full px-3 py-1.5 text-xs font-extrabold"
          >
            <ClipboardCopy className="h-3.5 w-3.5" />
            Copy RT Packet
          </button>
        </div>
      </div>

      {/* Sub-mode switcher */}
      <div className="flex flex-wrap gap-2">
        {[
          { id: 'library' as const, label: '12-Mo Lesson Library & Table Prompts' },
          { id: 'opening' as const, label: '3-Bullet Opening (<10m) & 1-Q Pulse QR' },
          { id: 'welcome' as const, label: 'First-Timers, Cub Huddle & PLC Clinic' },
        ].map((tab) => (
          <button
            key={tab.id}
            type="button"
            onClick={() => {
              triggerHaptic(6);
              setSubMode(tab.id);
            }}
            className={`rounded-full px-3.5 py-1.5 text-xs font-extrabold transition ${
              subMode === tab.id
                ? 'bg-amber-500 text-slate-950'
                : 'bg-white/5 hover:bg-white/10 opacity-85'
            }`}
          >
            {tab.label}
          </button>
        ))}
      </div>

      {subMode === 'library' && (
        <div
          className="rounded-2xl p-4 space-y-3"
          style={{ backgroundColor: 'var(--fh-surface-low)' }}
        >
          <div className="grid gap-3 sm:grid-cols-2">
            <label className="space-y-1 text-xs">
              <span className="font-bold opacity-80">Select Roundtable Month</span>
              <select
                value={summary.activeLesson.monthKey}
                onChange={(e) =>
                  onUpdateSeason2Wave13({
                    ...s2w13,
                    selectedLessonMonthKey: e.target.value,
                  })
                }
                className="w-full rounded-xl bg-white/10 px-3 py-2 text-xs font-bold"
              >
                {RT_12_MONTH_BREAKOUT_LESSON_LIBRARY.map((m) => (
                  <option key={m.monthKey} value={m.monthKey} className="bg-slate-900">
                    {m.monthLabel}
                  </option>
                ))}
              </select>
            </label>

            <div className="space-y-1 text-xs">
              <span className="font-bold opacity-80">Breakout Track</span>
              <div className="flex flex-wrap gap-1.5">
                {RT_BREAKOUT_TRACKS.map((track: RtBreakoutTrackId) => (
                  <button
                    key={track}
                    type="button"
                    onClick={() =>
                      onUpdateSeason2Wave13({ ...s2w13, selectedLessonTrack: track })
                    }
                    className={`rounded-xl px-3 py-2 text-xs font-extrabold transition ${
                      s2w13.selectedLessonTrack === track
                        ? 'bg-amber-500 text-slate-950'
                        : 'bg-white/5 hover:bg-white/10'
                    }`}
                  >
                    {track}
                  </button>
                ))}
              </div>
            </div>
          </div>

          <div className="rounded-xl bg-white/5 p-3.5 space-y-2 text-xs">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <span className="font-extrabold text-amber-300">
                {summary.activeTrackLesson.title}
              </span>
              <button
                type="button"
                onClick={toggleLessonDone}
                className={`inline-flex items-center gap-1 rounded-full px-2.5 py-1 text-[11px] font-extrabold ${
                  summary.isActiveLessonCompleted
                    ? 'bg-emerald-500/20 text-emerald-300'
                    : 'bg-white/10 opacity-85'
                }`}
              >
                <CheckCircle2 className="h-3.5 w-3.5" />
                {summary.isActiveLessonCompleted ? 'Delivered ✓' : 'Mark Delivered'}
              </button>
            </div>
            <p>
              <strong>5-Min Demo Hook:</strong> {summary.activeTrackLesson.demoHook5Min}
            </p>
            <p>
              <strong>10-Min Table Exercise:</strong>{' '}
              {summary.activeTrackLesson.tableExercise10Min}
            </p>
            <p>
              <strong>Unit Take-Home Action:</strong>{' '}
              {summary.activeTrackLesson.takeHomeAction}
            </p>
          </div>

          <div className="grid gap-2 sm:grid-cols-2">
            <label className="space-y-1 text-xs">
              <span className="font-bold opacity-75">
                Custom Table Prompt Focus (Optional)
              </span>
              <input
                type="text"
                placeholder="e.g., HMSR early-bird signups or rainy-day den games"
                value={s2w13.activeTablePromptTopic}
                onChange={(e) =>
                  onUpdateSeason2Wave13({
                    ...s2w13,
                    activeTablePromptTopic: e.target.value,
                  })
                }
                className="w-full rounded-xl bg-white/5 px-3 py-2 text-xs"
              />
            </label>
            <label className="space-y-1 text-xs">
              <span className="font-bold opacity-75">
                Christ Lutheran Room / Prop Adaptation Note
              </span>
              <input
                type="text"
                placeholder="e.g., Fellowship tables 1–3 Cub, sanctuary overflow Scouts BSA"
                value={s2w13.customLessonAdaptationNote}
                onChange={(e) =>
                  onUpdateSeason2Wave13({
                    ...s2w13,
                    customLessonAdaptationNote: e.target.value,
                  })
                }
                className="w-full rounded-xl bg-white/5 px-3 py-2 text-xs"
              />
            </label>
          </div>

          <div className="rounded-xl bg-black/20 p-3 space-y-1.5 text-xs">
            <div className="font-extrabold text-emerald-300">
              Generated 10-Minute Fellowship Table Discussion Prompts:
            </div>
            {summary.tableDiscussionPrompts.map((prompt, idx) => (
              <div key={idx} className="opacity-90">
                {idx + 1}. {prompt}
              </div>
            ))}
          </div>
        </div>
      )}

      {subMode === 'opening' && (
        <div
          className="rounded-2xl p-4 space-y-3"
          style={{ backgroundColor: 'var(--fh-surface-low)' }}
        >
          <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
            <span className="font-extrabold text-amber-300">
              District Announcements 3-Bullet Discipline Formatter ({summary.populatedBulletsCount}
              /3 Bullets • Est. {summary.estimatedOpeningMinutes} min)
            </span>
            <label className="inline-flex items-center gap-1.5">
              <span className="opacity-75">Target Min:</span>
              <input
                type="number"
                min={3}
                max={15}
                value={s2w13.targetOpeningMinutes}
                onChange={(e) =>
                  onUpdateSeason2Wave13({
                    ...s2w13,
                    targetOpeningMinutes: Math.max(
                      3,
                      Math.min(15, Number(e.target.value) || 8)
                    ),
                  })
                }
                className="w-14 rounded-lg bg-white/10 px-2 py-1 text-center text-xs font-bold"
              />
            </label>
          </div>

          <div className="space-y-2">
            <input
              type="text"
              placeholder="Bullet 1 (Action + Date): e.g., Klondike patrol roster cutoff Jan 15 — scan table QR"
              value={s2w13.bullet1ActionAndDate}
              onChange={(e) =>
                onUpdateSeason2Wave13({ ...s2w13, bullet1ActionAndDate: e.target.value })
              }
              className="w-full rounded-xl bg-white/5 px-3 py-2 text-xs"
            />
            <input
              type="text"
              placeholder="Bullet 2 (Action + Date): e.g., Spring BALOO & IOLS registration open on HMC calendar"
              value={s2w13.bullet2ActionAndDate}
              onChange={(e) =>
                onUpdateSeason2Wave13({ ...s2w13, bullet2ActionAndDate: e.target.value })
              }
              className="w-full rounded-xl bg-white/5 px-3 py-2 text-xs"
            />
            <input
              type="text"
              placeholder="Bullet 3 (Action + Date): e.g., District Award of Merit nominations due to Andy Rimby"
              value={s2w13.bullet3ActionAndDate}
              onChange={(e) =>
                onUpdateSeason2Wave13({ ...s2w13, bullet3ActionAndDate: e.target.value })
              }
              className="w-full rounded-xl bg-white/5 px-3 py-2 text-xs"
            />
          </div>

          {/* Post-Roundtable 1-Question Pulse QR & Action Capture for Andy Rimby */}
          <div className="rounded-xl bg-white/5 p-3.5 space-y-2.5 text-xs">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <span className="font-extrabold text-emerald-300">
                Post-Roundtable &ldquo;1-Question Pulse&rdquo; & Action Capture for Andy Rimby
              </span>
              {onOpenQrSheet && (
                <button
                  type="button"
                  onClick={() => {
                    triggerHaptic(8);
                    onOpenQrSheet({
                      mode: 'qr',
                      title: 'Oley Roundtable 1-Question Pulse',
                      subtitle: 'Christ Lutheran Church Exit Table QR',
                      qrText: summary.pulseQrPayloadText,
                      fullText: summary.pulseQrPayloadText,
                    });
                  }}
                  className="fh-btn-secondary inline-flex items-center gap-1.5 rounded-full px-3 py-1 text-[11px] font-extrabold"
                >
                  <QrCode className="h-3.5 w-3.5" />
                  Show 1-Q Pulse QR
                </button>
              )}
            </div>

            <div className="grid gap-2 sm:grid-cols-12">
              <input
                type="text"
                placeholder="1-Question Pulse prompt for tonight's leaders..."
                value={s2w13.pulseQuestionText}
                onChange={(e) =>
                  onUpdateSeason2Wave13({ ...s2w13, pulseQuestionText: e.target.value })
                }
                className="sm:col-span-6 rounded-xl bg-black/20 px-3 py-2 text-xs"
              />
              <input
                type="number"
                min={0}
                placeholder="Replies #"
                value={s2w13.pulseResponsesLoggedCount}
                onChange={(e) =>
                  onUpdateSeason2Wave13({
                    ...s2w13,
                    pulseResponsesLoggedCount: Math.max(
                      0,
                      Number(e.target.value) || 0
                    ),
                  })
                }
                className="sm:col-span-2 rounded-xl bg-black/20 px-3 py-2 text-xs font-bold"
              />
              <input
                type="text"
                placeholder="Top action item captured for Andy Rimby & RT staff"
                value={s2w13.pulseTopActionForAndy}
                onChange={(e) =>
                  onUpdateSeason2Wave13({
                    ...s2w13,
                    pulseTopActionForAndy: e.target.value,
                  })
                }
                className="sm:col-span-4 rounded-xl bg-black/20 px-3 py-2 text-xs"
              />
            </div>
          </div>
        </div>
      )}

      {subMode === 'welcome' && (
        <div
          className="rounded-2xl p-4 space-y-4"
          style={{ backgroundColor: 'var(--fh-surface-low)' }}
        >
          {/* First-Time Roundtable Attendee Welcome & 44-Unit Checkoff */}
          <div className="space-y-2.5 text-xs">
            <div className="font-extrabold text-amber-300">
              First-Time Roundtable Attendee Greeting & 44-Unit Checkoff ({summary.firstTimeUnitsCount}{' '}
              Unit(s) Welcomed)
            </div>
            <div className="grid gap-2 sm:grid-cols-3">
              <input
                type="text"
                placeholder="Door Greeter Adult (e.g., Chad Geist)"
                value={s2w13.firstTimeGreeterAdult}
                onChange={(e) =>
                  onUpdateSeason2Wave13({
                    ...s2w13,
                    firstTimeGreeterAdult: e.target.value,
                  })
                }
                className="rounded-xl bg-white/5 px-3 py-2 text-xs"
              />
              <input
                type="number"
                min={0}
                placeholder="First-Time Leaders #"
                value={s2w13.firstTimeAttendeesCount}
                onChange={(e) =>
                  onUpdateSeason2Wave13({
                    ...s2w13,
                    firstTimeAttendeesCount: Math.max(0, Number(e.target.value) || 0),
                  })
                }
                className="rounded-xl bg-white/5 px-3 py-2 text-xs font-bold"
              />
              <label className="flex items-center gap-2 rounded-xl bg-white/5 px-3 py-2 font-semibold cursor-pointer">
                <input
                  type="checkbox"
                  checked={s2w13.nameTagsAndCoffeeReady}
                  onChange={(e) =>
                    onUpdateSeason2Wave13({
                      ...s2w13,
                      nameTagsAndCoffeeReady: e.target.checked,
                    })
                  }
                  className="h-4 w-4 accent-amber-500"
                />
                <span>Name Tags & Coffee Table Ready</span>
              </label>
            </div>

            <div className="flex flex-wrap gap-1.5 max-h-28 overflow-y-auto pt-1">
              {FRONTIER_44_UNIT_CODES.map((code) => {
                const checked = s2w13.firstTimeUnitCodes.includes(code);
                return (
                  <button
                    key={code}
                    type="button"
                    onClick={() => toggleFirstTimeUnit(code)}
                    className={`rounded-full px-2.5 py-1 text-[11px] font-extrabold transition ${
                      checked
                        ? 'bg-emerald-500 text-slate-950'
                        : 'bg-white/5 hover:bg-white/10 opacity-75'
                    }`}
                  >
                    {code}
                  </button>
                );
              })}
            </div>
          </div>

          {/* 15-Min New Cub Leader Welcome Huddle + Scouts BSA PLC Clinic Kit */}
          <div className="grid gap-3 sm:grid-cols-2 text-xs">
            <div className="rounded-xl bg-white/5 p-3 space-y-2">
              <div className="flex items-center justify-between gap-2">
                <span className="font-extrabold text-emerald-300">
                  15-Min New Cub Leader Huddle
                </span>
                <button
                  type="button"
                  onClick={handleCopyCubHuddleScript}
                  className="rounded-full bg-white/10 px-2.5 py-1 text-[11px] font-extrabold"
                >
                  Copy 15m Script
                </button>
              </div>
              <input
                type="text"
                placeholder="Huddle Host Adult"
                value={s2w12.rtNewCubLeaderHuddle.huddleHostAdult}
                onChange={(e) =>
                  onUpdateSeason2Wave12({
                    ...s2w12,
                    rtNewCubLeaderHuddle: {
                      ...s2w12.rtNewCubLeaderHuddle,
                      huddleHostAdult: e.target.value,
                    },
                  })
                }
                className="w-full rounded-lg bg-black/20 px-2.5 py-1.5 text-xs"
              />
              <label className="flex items-center gap-2 cursor-pointer">
                <input
                  type="checkbox"
                  checked={s2w12.rtNewCubLeaderHuddle.bobcatAndAdventureLoopDemoReady}
                  onChange={(e) =>
                    onUpdateSeason2Wave12({
                      ...s2w12,
                      rtNewCubLeaderHuddle: {
                        ...s2w12.rtNewCubLeaderHuddle,
                        bobcatAndAdventureLoopDemoReady: e.target.checked,
                      },
                    })
                  }
                  className="h-3.5 w-3.5 accent-amber-500"
                />
                <span>Bobcat & 2-Page Den Plan Demo Ready</span>
              </label>
              <label className="flex items-center gap-2 cursor-pointer">
                <input
                  type="checkbox"
                  checked={s2w12.rtNewCubLeaderHuddle.twoDeepAndLionTigerPartnerBriefed}
                  onChange={(e) =>
                    onUpdateSeason2Wave12({
                      ...s2w12,
                      rtNewCubLeaderHuddle: {
                        ...s2w12.rtNewCubLeaderHuddle,
                        twoDeepAndLionTigerPartnerBriefed: e.target.checked,
                      },
                    })
                  }
                  className="h-3.5 w-3.5 accent-amber-500"
                />
                <span>2-Deep & Lion/Tiger 1:1 Partner Briefed</span>
              </label>
              <label className="flex items-center gap-2 cursor-pointer">
                <input
                  type="checkbox"
                  checked={s2w12.rtNewCubLeaderHuddle.buddyCommissionerPaired}
                  onChange={(e) =>
                    onUpdateSeason2Wave12({
                      ...s2w12,
                      rtNewCubLeaderHuddle: {
                        ...s2w12.rtNewCubLeaderHuddle,
                        buddyCommissionerPaired: e.target.checked,
                      },
                    })
                  }
                  className="h-3.5 w-3.5 accent-amber-500"
                />
                <span>Paired w/ Assigned Unit Commissioner</span>
              </label>
            </div>

            <div className="rounded-xl bg-white/5 p-3 space-y-2">
              <div className="font-extrabold text-amber-300">
                Scouts BSA Youth-Led PLC & Older-Scout Clinic Kit
              </div>
              <input
                type="text"
                placeholder="Clinic Focus (e.g., SPL-Led PLC & 14+ Trek Hooks)"
                value={s2w11.rtScoutsBsaPlcClinic.clinicFocusTopic}
                onChange={(e) =>
                  onUpdateSeason2Wave11({
                    ...s2w11,
                    rtScoutsBsaPlcClinic: {
                      ...s2w11.rtScoutsBsaPlcClinic,
                      clinicFocusTopic: e.target.value,
                    },
                  })
                }
                className="w-full rounded-lg bg-black/20 px-2.5 py-1.5 text-xs"
              />
              <label className="flex items-center gap-2 cursor-pointer">
                <input
                  type="checkbox"
                  checked={s2w11.rtScoutsBsaPlcClinic.plcAgendaTemplateHandoutReady}
                  onChange={(e) =>
                    onUpdateSeason2Wave11({
                      ...s2w11,
                      rtScoutsBsaPlcClinic: {
                        ...s2w11.rtScoutsBsaPlcClinic,
                        plcAgendaTemplateHandoutReady: e.target.checked,
                      },
                    })
                  }
                  className="h-3.5 w-3.5 accent-amber-500"
                />
                <span>Written 60-Min PLC Agenda Template Ready</span>
              </label>
              <label className="flex items-center gap-2 cursor-pointer">
                <input
                  type="checkbox"
                  checked={s2w11.rtScoutsBsaPlcClinic.ilstQuickStartGuideReady}
                  onChange={(e) =>
                    onUpdateSeason2Wave11({
                      ...s2w11,
                      rtScoutsBsaPlcClinic: {
                        ...s2w11.rtScoutsBsaPlcClinic,
                        ilstQuickStartGuideReady: e.target.checked,
                      },
                    })
                  }
                  className="h-3.5 w-3.5 accent-amber-500"
                />
                <span>ILST 3-Module Troop Facilitator Sheet Ready</span>
              </label>
              <label className="flex items-center gap-2 cursor-pointer">
                <input
                  type="checkbox"
                  checked={
                    s2w11.rtScoutsBsaPlcClinic.olderScoutHighAdventureRetentionHookReady
                  }
                  onChange={(e) =>
                    onUpdateSeason2Wave11({
                      ...s2w11,
                      rtScoutsBsaPlcClinic: {
                        ...s2w11.rtScoutsBsaPlcClinic,
                        olderScoutHighAdventureRetentionHookReady: e.target.checked,
                      },
                    })
                  }
                  className="h-3.5 w-3.5 accent-amber-500"
                />
                <span>Older-Scout (14–17) High-Adventure Hook Ready</span>
              </label>
            </div>
          </div>
        </div>
      )}
    </section>
  );
};

// ============================================================================
// 4. TROOP 377F MULTI-CAMPAIGN FUNDRAISING & SPONSOR STEWARDSHIP CARD (WAVE 14)
// ============================================================================

interface Troop377MultiFundraiserAndSponsorStewardshipCardProps {
  state: FieldhouseState;
  onUpdateSeason2Wave14: (next: Season2Wave14OperationsState) => void;
  onToast: (msg: string) => void;
}

export const Troop377MultiFundraiserAndSponsorStewardshipCard: React.FC<
  Troop377MultiFundraiserAndSponsorStewardshipCardProps
> = ({ state, onUpdateSeason2Wave14, onToast }) => {
  const [subTab, setSubTab] = useState<'compare' | 'sponsors' | 'pickup'>('compare');
  const [newType, setNewType] = useState<Troop377FundraiserType>('Krispy Kreme');
  const [newLabel, setNewLabel] = useState('');
  const [newHostName, setNewHostName] = useState('');
  const [newHostEvent, setNewHostEvent] = useState('');

  const s2w14 = resolveSeason2Wave14Operations(state);
  const summary = evaluateTroop377MultiFundraiserAndStewardship(state);

  const handleAddCampaignRow = () => {
    triggerHaptic(8);
    const label = newLabel.trim() || `${newType} Fundraiser`;
    const nowIso = new Date().toISOString();
    onUpdateSeason2Wave14({
      ...s2w14,
      campaignRows: [
        ...s2w14.campaignRows,
        {
          id: `t377-fr-${Date.now()}`,
          campaignType: newType,
          campaignLabel: label,
          eventDate: '',
          grossReceiptsDollars: 0,
          directCostsDollars: 0,
          youthParticipatingCount: 0,
          volunteerHoursTotal: 0,
          updatedAt: nowIso,
        },
      ],
    });
    setNewLabel('');
  };

  const handleAddSponsor = () => {
    if (!newHostName.trim()) return;
    triggerHaptic(8);
    const nowIso = new Date().toISOString();
    onUpdateSeason2Wave14({
      ...s2w14,
      sponsorStewardshipRows: [
        ...s2w14.sponsorStewardshipRows,
        {
          id: `t377-sp-${Date.now()}`,
          businessOrHostName: newHostName.trim(),
          contactPersonLabel: '',
          hostedEventLabel: newHostEvent.trim() || 'Community Fundraiser Host',
          thankYouLetterSent: false,
          certificatePresented: false,
          targetRebookDate: '',
          stewardshipLeadAdult: 'Chad Geist',
          updatedAt: nowIso,
        },
      ],
    });
    setNewHostName('');
    setNewHostEvent('');
  };

  const handleCopyBrief = async () => {
    triggerHaptic(10);
    const text = buildTroop377FundraiserAndStewardshipBriefText(state);
    try {
      await navigator.clipboard.writeText(text);
      onToast('Copied Troop 377F Fundraising, Stewardship & Reconciliation Brief');
    } catch {
      onToast('Prepared Troop 377F Fundraising Brief');
    }
  };

  return (
    <section
      className="rounded-3xl p-5 space-y-4"
      style={{
        backgroundColor: 'var(--fh-surface)',
        border: '1px solid var(--fh-outline)',
      }}
    >
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <div className="flex items-center gap-2 text-xs font-extrabold uppercase tracking-wider text-amber-400">
            <DollarSign className="h-3.5 w-3.5" />
            <span>Troop 377F Multi-Campaign Fundraising & Sponsor Stewardship</span>
          </div>
          <h3 className="mt-1 text-base font-extrabold">
            Yield Comparison, Host Thank-Yous, Pickup Shifts, Cash Recon & Form 34427
          </h3>
          <p className="text-xs opacity-75">
            Jenna, Caryn, Lauren, Ryan & Chad • Real figures only (zero pre-seeded numbers)
          </p>
        </div>

        <div className="flex items-center gap-2">
          <span
            className={`rounded-full px-3 py-1 text-xs font-extrabold ${
              summary.form34427Compliant
                ? 'bg-emerald-500/15 text-emerald-300'
                : 'bg-amber-500/20 text-amber-300'
            }`}
          >
            {summary.compactBadge}
          </span>
          <button
            type="button"
            onClick={handleCopyBrief}
            className="fh-btn-secondary inline-flex items-center gap-1.5 rounded-full px-3 py-1.5 text-xs font-extrabold"
          >
            <ClipboardCopy className="h-3.5 w-3.5" />
            Copy Brief
          </button>
        </div>
      </div>

      {/* Sub-tabs */}
      <div className="flex flex-wrap gap-2">
        {[
          { id: 'compare' as const, label: 'Multi-Fundraiser Yield & Form 34427' },
          {
            id: 'sponsors' as const,
            label: `Host Stewardship (${summary.sponsorsFullyThankedCount}/${summary.sponsorsTotalCount})`,
          },
          { id: 'pickup' as const, label: 'Pickup Shifts, Supplies & Cash Recon' },
        ].map((tab) => (
          <button
            key={tab.id}
            type="button"
            onClick={() => {
              triggerHaptic(6);
              setSubTab(tab.id);
            }}
            className={`rounded-full px-3.5 py-1.5 text-xs font-extrabold transition ${
              subTab === tab.id
                ? 'bg-amber-500 text-slate-950'
                : 'bg-white/5 hover:bg-white/10 opacity-85'
            }`}
          >
            {tab.label}
          </button>
        ))}
      </div>

      {subTab === 'compare' && (
        <div
          className="rounded-2xl p-4 space-y-4"
          style={{ backgroundColor: 'var(--fh-surface-low)' }}
        >
          {/* Add Campaign Row */}
          <div className="flex flex-wrap items-center gap-2 text-xs">
            <select
              value={newType}
              onChange={(e) => setNewType(e.target.value as Troop377FundraiserType)}
              className="rounded-xl bg-white/10 px-3 py-2 text-xs font-bold"
            >
              {FUNDRAISER_PRESET_TYPES.map((t) => (
                <option key={t} value={t} className="bg-slate-900">
                  {t}
                </option>
              ))}
            </select>
            <input
              type="text"
              placeholder="Campaign label (e.g., Feb 2027 Krispy Kreme)"
              value={newLabel}
              onChange={(e) => setNewLabel(e.target.value)}
              className="flex-1 min-w-[180px] rounded-xl bg-white/5 px-3 py-2 text-xs"
            />
            <button
              type="button"
              onClick={handleAddCampaignRow}
              className="fh-btn-primary inline-flex items-center gap-1 rounded-xl px-3.5 py-2 text-xs font-extrabold"
            >
              <Plus className="h-3.5 w-3.5" />
              Add Campaign
            </button>
          </div>

          {summary.evaluatedCampaigns.length === 0 ? (
            <div className="rounded-xl bg-white/5 p-3.5 text-xs opacity-75">
              Clean-slate ledger: add Krispy Kreme, Giving Bean, Bake Sale, Trivia Night, or
              Storefront Booth rows above to compare real net profit, margin %, and net
              dollars per volunteer hour.
            </div>
          ) : (
            <div className="space-y-2">
              {summary.evaluatedCampaigns.map((item) => (
                <div
                  key={item.row.id}
                  className="rounded-xl bg-white/5 p-3 space-y-2 text-xs"
                >
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <div className="font-extrabold">
                      {item.row.campaignLabel}{' '}
                      <span className="opacity-65">({item.row.campaignType})</span>
                    </div>
                    <div className="flex items-center gap-2">
                      <span className="rounded-full bg-emerald-500/15 px-2.5 py-0.5 text-[11px] font-extrabold text-emerald-300">
                        Net ${item.netProfitDollars.toFixed(2)} ({item.marginPct}%
                        {item.netDollarsPerVolunteerHour > 0
                          ? ` • $${item.netDollarsPerVolunteerHour}/hr`
                          : ''}
                        )
                      </span>
                      <button
                        type="button"
                        onClick={() =>
                          onUpdateSeason2Wave14({
                            ...s2w14,
                            campaignRows: s2w14.campaignRows.filter(
                              (r) => r.id !== item.row.id
                            ),
                          })
                        }
                        className="rounded-lg p-1 opacity-65 hover:opacity-100"
                        aria-label="Remove campaign row"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                      </button>
                    </div>
                  </div>
                  <div className="grid gap-2 sm:grid-cols-4">
                    <label className="space-y-0.5">
                      <span className="text-[11px] opacity-70">Gross ($)</span>
                      <input
                        type="number"
                        min={0}
                        step="0.01"
                        value={item.row.grossReceiptsDollars}
                        onChange={(e) => {
                          const nowIso = new Date().toISOString();
                          onUpdateSeason2Wave14({
                            ...s2w14,
                            campaignRows: s2w14.campaignRows.map((r) =>
                              r.id === item.row.id
                                ? {
                                    ...r,
                                    grossReceiptsDollars: Math.max(
                                      0,
                                      Number(e.target.value) || 0
                                    ),
                                    updatedAt: nowIso,
                                  }
                                : r
                            ),
                          });
                        }}
                        className="w-full rounded-lg bg-black/20 px-2.5 py-1.5 text-xs font-bold"
                      />
                    </label>
                    <label className="space-y-0.5">
                      <span className="text-[11px] opacity-70">Direct Cost ($)</span>
                      <input
                        type="number"
                        min={0}
                        step="0.01"
                        value={item.row.directCostsDollars}
                        onChange={(e) => {
                          const nowIso = new Date().toISOString();
                          onUpdateSeason2Wave14({
                            ...s2w14,
                            campaignRows: s2w14.campaignRows.map((r) =>
                              r.id === item.row.id
                                ? {
                                    ...r,
                                    directCostsDollars: Math.max(
                                      0,
                                      Number(e.target.value) || 0
                                    ),
                                    updatedAt: nowIso,
                                  }
                                : r
                            ),
                          });
                        }}
                        className="w-full rounded-lg bg-black/20 px-2.5 py-1.5 text-xs font-bold"
                      />
                    </label>
                    <label className="space-y-0.5">
                      <span className="text-[11px] opacity-70">Youth Count (#)</span>
                      <input
                        type="number"
                        min={0}
                        value={item.row.youthParticipatingCount}
                        onChange={(e) => {
                          const nowIso = new Date().toISOString();
                          onUpdateSeason2Wave14({
                            ...s2w14,
                            campaignRows: s2w14.campaignRows.map((r) =>
                              r.id === item.row.id
                                ? {
                                    ...r,
                                    youthParticipatingCount: Math.max(
                                      0,
                                      Number(e.target.value) || 0
                                    ),
                                    updatedAt: nowIso,
                                  }
                                : r
                            ),
                          });
                        }}
                        className="w-full rounded-lg bg-black/20 px-2.5 py-1.5 text-xs font-bold"
                      />
                    </label>
                    <label className="space-y-0.5">
                      <span className="text-[11px] opacity-70">Volunteer Hrs</span>
                      <input
                        type="number"
                        min={0}
                        step="0.5"
                        value={item.row.volunteerHoursTotal}
                        onChange={(e) => {
                          const nowIso = new Date().toISOString();
                          onUpdateSeason2Wave14({
                            ...s2w14,
                            campaignRows: s2w14.campaignRows.map((r) =>
                              r.id === item.row.id
                                ? {
                                    ...r,
                                    volunteerHoursTotal: Math.max(
                                      0,
                                      Number(e.target.value) || 0
                                    ),
                                    updatedAt: nowIso,
                                  }
                                : r
                            ),
                          });
                        }}
                        className="w-full rounded-lg bg-black/20 px-2.5 py-1.5 text-xs font-bold"
                      />
                    </label>
                  </div>
                </div>
              ))}
            </div>
          )}

          {/* Unit Money-Earning Application (Form 34427) 5-Point Pre-Submission Checklist */}
          <div className="rounded-xl bg-white/5 p-3.5 space-y-2 text-xs">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <span className="font-extrabold text-amber-300">
                Council Unit Money-Earning Application (Form 34427) Pre-Submission ({summary.form34427ChecksPassedCount}
                /5)
              </span>
              <input
                type="date"
                value={s2w14.moneyEarningAppChecklist.submissionTargetDate}
                onChange={(e) =>
                  onUpdateSeason2Wave14({
                    ...s2w14,
                    moneyEarningAppChecklist: {
                      ...s2w14.moneyEarningAppChecklist,
                      submissionTargetDate: e.target.value,
                    },
                  })
                }
                className="rounded-lg bg-black/20 px-2.5 py-1 text-xs"
              />
            </div>

            <div className="grid gap-2 sm:grid-cols-2">
              {[
                {
                  key: 'charteredOrgAndCommitteeApproved' as const,
                  label: 'Chartered Org & Troop Committee Signed Off',
                },
                {
                  key: 'submittedToCouncil14DaysPrior' as const,
                  label: 'Submitted to Hawk Mountain Council 14+ Days Prior',
                },
                {
                  key: 'productValueForPriceVerified' as const,
                  label: 'Real Product/Service Value (No Cash Solicitation in Uniform)',
                },
                {
                  key: 'noGamblingRafflesOrSolicitationVerified' as const,
                  label: 'Zero Raffles, 50/50s, Lotteries, or Games of Chance',
                },
                {
                  key: 'twoDeepAndYouthSafetyPlanAttached' as const,
                  label: '2-Deep 21+ Adults & Dual-Adult Cash Custody Confirmed',
                },
              ].map((chk) => (
                <label
                  key={chk.key}
                  className="flex items-center gap-2 rounded-lg bg-black/20 px-2.5 py-2 cursor-pointer"
                >
                  <input
                    type="checkbox"
                    checked={s2w14.moneyEarningAppChecklist[chk.key]}
                    onChange={(e) =>
                      onUpdateSeason2Wave14({
                        ...s2w14,
                        moneyEarningAppChecklist: {
                          ...s2w14.moneyEarningAppChecklist,
                          [chk.key]: e.target.checked,
                        },
                      })
                    }
                    className="h-3.5 w-3.5 accent-amber-500"
                  />
                  <span>{chk.label}</span>
                </label>
              ))}
            </div>
          </div>
        </div>
      )}

      {subTab === 'sponsors' && (
        <div
          className="rounded-2xl p-4 space-y-3"
          style={{ backgroundColor: 'var(--fh-surface-low)' }}
        >
          <div className="flex flex-wrap items-center gap-2 text-xs">
            <input
              type="text"
              placeholder="Business / Community Venue Host (e.g., Raymour & Flanigan)"
              value={newHostName}
              onChange={(e) => setNewHostName(e.target.value)}
              className="flex-1 min-w-[180px] rounded-xl bg-white/5 px-3 py-2 text-xs"
            />
            <input
              type="text"
              placeholder="Hosted Event (e.g., Trivia & Bake Sale)"
              value={newHostEvent}
              onChange={(e) => setNewHostEvent(e.target.value)}
              className="flex-1 min-w-[160px] rounded-xl bg-white/5 px-3 py-2 text-xs"
            />
            <button
              type="button"
              onClick={handleAddSponsor}
              className="fh-btn-primary inline-flex items-center gap-1 rounded-xl px-3.5 py-2 text-xs font-extrabold"
            >
              <HeartHandshake className="h-3.5 w-3.5" />
              Add Host
            </button>
          </div>

          {s2w14.sponsorStewardshipRows.length === 0 ? (
            <div className="rounded-xl bg-white/5 p-3.5 text-xs opacity-75">
              Add community hosts or business partners above to track youth-signed thank-you
              letters, appreciation certificates, and next-season re-booking dates.
            </div>
          ) : (
            <div className="space-y-2">
              {s2w14.sponsorStewardshipRows.map((sp) => (
                <div
                  key={sp.id}
                  className="rounded-xl bg-white/5 p-3 space-y-2 text-xs"
                >
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <span className="font-extrabold">
                      {sp.businessOrHostName}{' '}
                      <span className="opacity-70">• {sp.hostedEventLabel}</span>
                    </span>
                    <button
                      type="button"
                      onClick={() =>
                        onUpdateSeason2Wave14({
                          ...s2w14,
                          sponsorStewardshipRows: s2w14.sponsorStewardshipRows.filter(
                            (x) => x.id !== sp.id
                          ),
                        })
                      }
                      className="rounded-lg p-1 opacity-65 hover:opacity-100"
                      aria-label="Remove host"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                    </button>
                  </div>
                  <div className="grid gap-2 sm:grid-cols-3 items-center">
                    <label className="flex items-center gap-2 cursor-pointer">
                      <input
                        type="checkbox"
                        checked={sp.thankYouLetterSent}
                        onChange={(e) => {
                          const nowIso = new Date().toISOString();
                          onUpdateSeason2Wave14({
                            ...s2w14,
                            sponsorStewardshipRows: s2w14.sponsorStewardshipRows.map(
                              (x) =>
                                x.id === sp.id
                                  ? {
                                      ...x,
                                      thankYouLetterSent: e.target.checked,
                                      updatedAt: nowIso,
                                    }
                                  : x
                            ),
                          });
                        }}
                        className="h-3.5 w-3.5 accent-amber-500"
                      />
                      <span>Thank-You Letter Sent</span>
                    </label>
                    <label className="flex items-center gap-2 cursor-pointer">
                      <input
                        type="checkbox"
                        checked={sp.certificatePresented}
                        onChange={(e) => {
                          const nowIso = new Date().toISOString();
                          onUpdateSeason2Wave14({
                            ...s2w14,
                            sponsorStewardshipRows: s2w14.sponsorStewardshipRows.map(
                              (x) =>
                                x.id === sp.id
                                  ? {
                                      ...x,
                                      certificatePresented: e.target.checked,
                                      updatedAt: nowIso,
                                    }
                                  : x
                            ),
                          });
                        }}
                        className="h-3.5 w-3.5 accent-amber-500"
                      />
                      <span>Appreciation Certificate</span>
                    </label>
                    <input
                      type="date"
                      value={sp.targetRebookDate}
                      onChange={(e) => {
                        const nowIso = new Date().toISOString();
                        onUpdateSeason2Wave14({
                          ...s2w14,
                          sponsorStewardshipRows: s2w14.sponsorStewardshipRows.map((x) =>
                            x.id === sp.id
                              ? {
                                  ...x,
                                  targetRebookDate: e.target.value,
                                  updatedAt: nowIso,
                                }
                              : x
                          ),
                        });
                      }}
                      className="rounded-lg bg-black/20 px-2.5 py-1.5 text-xs"
                    />
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {subTab === 'pickup' && (
        <div
          className="rounded-2xl p-4 space-y-4"
          style={{ backgroundColor: 'var(--fh-surface-low)' }}
        >
          {/* Adult Shifts & Table-Supply Packing */}
          <div className="space-y-2 text-xs">
            <div className="font-extrabold text-amber-300">
              Pickup-Day Adult Shifts ({summary.pickupAdultsAssignedCount}/5) & Table Supplies (
              {summary.pickupSuppliesPackedCount}/4)
            </div>
            <div className="grid gap-2 sm:grid-cols-5">
              {Object.entries(s2w14.pickupDayLogistics.shiftAssignmentsByAdult).map(
                ([adult, shift]) => (
                  <label key={adult} className="rounded-xl bg-white/5 p-2 space-y-1">
                    <span className="font-extrabold block truncate">{adult}</span>
                    <input
                      type="text"
                      placeholder="Shift / Bay"
                      value={shift}
                      onChange={(e) =>
                        onUpdateSeason2Wave14({
                          ...s2w14,
                          pickupDayLogistics: {
                            ...s2w14.pickupDayLogistics,
                            shiftAssignmentsByAdult: {
                              ...s2w14.pickupDayLogistics.shiftAssignmentsByAdult,
                              [adult]: e.target.value,
                            },
                          },
                        })
                      }
                      className="w-full rounded-lg bg-black/20 px-2 py-1 text-xs"
                    />
                  </label>
                )
              )}
            </div>

            <div className="grid gap-2 sm:grid-cols-2 pt-1">
              {[
                {
                  key: 'foldingTablesAndSignsPacked' as const,
                  label: 'Folding Tables, Troop Banner & Bay A–C Signs Packed',
                },
                {
                  key: 'cashBoxReceiptBookAndPensPacked' as const,
                  label: 'Locked Cash Box, Change Bank & Receipt Book Packed',
                },
                {
                  key: 'masterOrderSheetsAndHighlightersPacked' as const,
                  label: 'Printed Master Pickup Sheets & Highlighters Packed',
                },
                {
                  key: 'handSanitizerGlovesAndBagsPacked' as const,
                  label: 'Food-Handling Gloves, Carry Bags & Sanitizer Packed',
                },
              ].map((item) => (
                <label
                  key={item.key}
                  className="flex items-center gap-2 rounded-xl bg-white/5 px-3 py-2 cursor-pointer"
                >
                  <input
                    type="checkbox"
                    checked={s2w14.pickupDayLogistics[item.key]}
                    onChange={(e) =>
                      onUpdateSeason2Wave14({
                        ...s2w14,
                        pickupDayLogistics: {
                          ...s2w14.pickupDayLogistics,
                          [item.key]: e.target.checked,
                        },
                      })
                    }
                    className="h-3.5 w-3.5 accent-amber-500"
                  />
                  <span>{item.label}</span>
                </label>
              ))}
            </div>
          </div>

          {/* Unclaimed-Order & Extra-Dozen/Bag Day-Of Cash Reconciliation */}
          <div className="rounded-xl bg-white/5 p-3.5 space-y-2.5 text-xs">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <span className="font-extrabold text-emerald-300">
                Unclaimed-Order & Extra-Dozen/Bag Day-Of Cash Reconciliation
              </span>
              <span className="font-extrabold">
                Net Day-Of Sales: $
                {summary.netDayOfProceedsAfterStartingBankDollars.toFixed(2)} •{' '}
                {summary.remainingExtraUnitsCount} Extra Left
              </span>
            </div>

            <div className="grid gap-2 sm:grid-cols-4">
              <label className="space-y-0.5">
                <span className="text-[11px] opacity-75">Starting Bank ($)</span>
                <input
                  type="number"
                  min={0}
                  step="0.01"
                  value={s2w14.dayOfCashReconciliation.startingCashBankDollars}
                  onChange={(e) =>
                    onUpdateSeason2Wave14({
                      ...s2w14,
                      dayOfCashReconciliation: {
                        ...s2w14.dayOfCashReconciliation,
                        startingCashBankDollars: Math.max(
                          0,
                          Number(e.target.value) || 0
                        ),
                      },
                    })
                  }
                  className="w-full rounded-lg bg-black/20 px-2.5 py-1.5 text-xs font-bold"
                />
              </label>
              <label className="space-y-0.5">
                <span className="text-[11px] opacity-75">End Cash Count ($)</span>
                <input
                  type="number"
                  min={0}
                  step="0.01"
                  value={s2w14.dayOfCashReconciliation.dayOfCashCountedDollars}
                  onChange={(e) =>
                    onUpdateSeason2Wave14({
                      ...s2w14,
                      dayOfCashReconciliation: {
                        ...s2w14.dayOfCashReconciliation,
                        dayOfCashCountedDollars: Math.max(
                          0,
                          Number(e.target.value) || 0
                        ),
                      },
                    })
                  }
                  className="w-full rounded-lg bg-black/20 px-2.5 py-1.5 text-xs font-bold"
                />
              </label>
              <label className="space-y-0.5">
                <span className="text-[11px] opacity-75">Digital / QR ($)</span>
                <input
                  type="number"
                  min={0}
                  step="0.01"
                  value={s2w14.dayOfCashReconciliation.dayOfDigitalQrTotalDollars}
                  onChange={(e) =>
                    onUpdateSeason2Wave14({
                      ...s2w14,
                      dayOfCashReconciliation: {
                        ...s2w14.dayOfCashReconciliation,
                        dayOfDigitalQrTotalDollars: Math.max(
                          0,
                          Number(e.target.value) || 0
                        ),
                      },
                    })
                  }
                  className="w-full rounded-lg bg-black/20 px-2.5 py-1.5 text-xs font-bold"
                />
              </label>
              <label className="space-y-0.5">
                <span className="text-[11px] opacity-75">2-Adult Initials</span>
                <input
                  type="text"
                  placeholder="e.g., CG + JS"
                  value={s2w14.dayOfCashReconciliation.twoAdultDualCountInitialsNote}
                  onChange={(e) =>
                    onUpdateSeason2Wave14({
                      ...s2w14,
                      dayOfCashReconciliation: {
                        ...s2w14.dayOfCashReconciliation,
                        twoAdultDualCountInitialsNote: e.target.value,
                      },
                    })
                  }
                  className="w-full rounded-lg bg-black/20 px-2.5 py-1.5 text-xs font-bold"
                />
              </label>
            </div>

            <div className="grid gap-2 sm:grid-cols-3">
              <label className="space-y-0.5">
                <span className="text-[11px] opacity-75">Extra Doz/Bags On Hand</span>
                <input
                  type="number"
                  min={0}
                  value={s2w14.dayOfCashReconciliation.extraDozensOrBagsOnHandCount}
                  onChange={(e) =>
                    onUpdateSeason2Wave14({
                      ...s2w14,
                      dayOfCashReconciliation: {
                        ...s2w14.dayOfCashReconciliation,
                        extraDozensOrBagsOnHandCount: Math.max(
                          0,
                          Number(e.target.value) || 0
                        ),
                      },
                    })
                  }
                  className="w-full rounded-lg bg-black/20 px-2.5 py-1.5 text-xs font-bold"
                />
              </label>
              <label className="space-y-0.5">
                <span className="text-[11px] opacity-75">Extra Sold Day-Of</span>
                <input
                  type="number"
                  min={0}
                  value={s2w14.dayOfCashReconciliation.extraUnitsSoldDayOfCount}
                  onChange={(e) =>
                    onUpdateSeason2Wave14({
                      ...s2w14,
                      dayOfCashReconciliation: {
                        ...s2w14.dayOfCashReconciliation,
                        extraUnitsSoldDayOfCount: Math.max(
                          0,
                          Number(e.target.value) || 0
                        ),
                      },
                    })
                  }
                  className="w-full rounded-lg bg-black/20 px-2.5 py-1.5 text-xs font-bold"
                />
              </label>
              <label className="space-y-0.5">
                <span className="text-[11px] opacity-75">Unclaimed Preorders</span>
                <input
                  type="number"
                  min={0}
                  value={s2w14.dayOfCashReconciliation.unclaimedPreordersCount}
                  onChange={(e) =>
                    onUpdateSeason2Wave14({
                      ...s2w14,
                      dayOfCashReconciliation: {
                        ...s2w14.dayOfCashReconciliation,
                        unclaimedPreordersCount: Math.max(
                          0,
                          Number(e.target.value) || 0
                        ),
                      },
                    })
                  }
                  className="w-full rounded-lg bg-black/20 px-2.5 py-1.5 text-xs font-bold"
                />
              </label>
            </div>
          </div>
        </div>
      )}
    </section>
  );
};

// ============================================================================
// 5. 2027 YOUTH POR, LION/TIGER, RT STANDARDS & FORM 34427 REFEREE CARD (W11-14)
// ============================================================================

export const PatrolCubRtFundraising2027RefereeCard: React.FC<{
  onToast: (msg: string) => void;
}> = ({ onToast }) => {
  const [activeRulingId, setActiveRulingId] = useState<string>(
    PATROL_CUB_RT_FUNDRAISING_2027_RULINGS[0].id
  );
  const ruling =
    PATROL_CUB_RT_FUNDRAISING_2027_RULINGS.find((r) => r.id === activeRulingId) ||
    PATROL_CUB_RT_FUNDRAISING_2027_RULINGS[0];

  const handleCopyRuling = async () => {
    triggerHaptic(8);
    const text = [
      `${ruling.topicTitle.toUpperCase()} [${ruling.verdictBadge}]`,
      ruling.ruleSummary,
      '',
      ...ruling.fieldChecklist.map((b) => `• ${b}`),
      `Source: ${ruling.citation}`,
    ].join('\n');
    try {
      await navigator.clipboard.writeText(text);
      onToast(`Copied 2027 ruling: ${ruling.waveBadge}`);
    } catch {
      onToast(`Selected 2027 ruling: ${ruling.waveBadge}`);
    }
  };

  return (
    <section
      className="rounded-3xl p-5 space-y-4"
      style={{
        backgroundColor: 'var(--fh-surface)',
        border: '1px solid var(--fh-outline)',
      }}
    >
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <div className="flex items-center gap-2 text-xs font-extrabold uppercase tracking-wider text-amber-400">
            <ShieldCheck className="h-3.5 w-3.5" />
            <span>2027 POR, Boards of Review, Lion/Tiger & Unit Money-Earning Referee</span>
          </div>
          <h3 className="mt-1 text-base font-extrabold">
            Youth POR & BOR, Lion/Tiger 1:1 Partners, Den Chiefs & Form 34427 Fiscal Rules
          </h3>
        </div>

        <button
          type="button"
          onClick={handleCopyRuling}
          className="fh-btn-secondary inline-flex items-center gap-1.5 rounded-full px-3 py-1.5 text-xs font-extrabold"
        >
          <BookOpen className="h-3.5 w-3.5" />
          Copy Ruling
        </button>
      </div>

      <div className="flex flex-wrap gap-1.5">
        {PATROL_CUB_RT_FUNDRAISING_2027_RULINGS.map((item) => (
          <button
            key={item.id}
            type="button"
            onClick={() => {
              triggerHaptic(6);
              setActiveRulingId(item.id);
            }}
            className={`rounded-full px-3 py-1.5 text-xs font-extrabold transition ${
              ruling.id === item.id
                ? 'bg-amber-500 text-slate-950'
                : 'bg-white/5 hover:bg-white/10 opacity-85'
            }`}
          >
            {item.waveBadge}
          </button>
        ))}
      </div>

      <div
        className="rounded-2xl p-4 space-y-2.5 text-xs"
        style={{ backgroundColor: 'var(--fh-surface-low)' }}
      >
        <div className="flex flex-wrap items-center justify-between gap-2">
          <span className="font-extrabold text-sm">{ruling.topicTitle}</span>
          <span className="rounded-full bg-emerald-500/15 px-3 py-0.5 text-[11px] font-extrabold text-emerald-300">
            {ruling.verdictBadge}
          </span>
        </div>
        <p className="leading-relaxed opacity-90">{ruling.ruleSummary}</p>
        <ul className="space-y-1 pt-1">
          {ruling.fieldChecklist.map((chk, idx) => (
            <li key={idx} className="flex items-start gap-2">
              <Sparkles className="h-3.5 w-3.5 shrink-0 text-amber-400 mt-0.5" />
              <span>{chk}</span>
            </li>
          ))}
        </ul>
        <div className="pt-1 text-[11px] opacity-65 flex items-center gap-1.5">
          <Award className="h-3.5 w-3.5" />
          <span>{ruling.citation}</span>
        </div>
      </div>
    </section>
  );
};
