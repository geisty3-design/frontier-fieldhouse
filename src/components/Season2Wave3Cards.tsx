import React, { useMemo, useState } from 'react';
import {
  ArrowRightLeft,
  Award,
  Check,
  ClipboardCopy,
  Compass,
  Flame,
  ShieldCheck,
  Sparkles,
  Tent,
  Users,
} from 'lucide-react';
import {
  CubPackProgramAndCrossoverPlan,
  FieldhouseState,
  PackAolRetentionMatchPlan,
  Season2Wave3OperationsState,
} from '../types';
import {
  buildAolRetentionMatchmakerBriefText,
  buildDistrictCubFamilyEventText,
  buildRtCubBreakoutPromoText,
  buildTroop377AolOpenHouseInviteText,
  buildUnitProgramCoachingBriefText,
  CUB_AND_AOL_2027_POLICY_RULINGS,
  evaluateDistrictCubFamilyEvent,
  evaluatePortfolioAolRetention,
  evaluatePortfolioProgramCoaching,
  evaluateRtCubBreakoutClinic,
  evaluateTroop377AolOpenHouse,
  formatCubAndAol2027ShareText,
  getCubAndAol2027PolicyRuling,
  resolveSeason2Wave3Operations,
} from '../utils/season2Wave3Suite';

function copyToClipboard(text: string) {
  if (navigator.clipboard && navigator.clipboard.writeText) {
    navigator.clipboard.writeText(text);
  }
}

// ============================================================================
// 1. CUB PACK DEN STRUCTURE, BALOO & SIGNATURE EVENTS COACHING MATRIX
// ============================================================================

export const CubPackProgramAndBalooCoachingCard: React.FC<{
  state: FieldhouseState;
  scopedUnitId?: string | null;
  onUpdateSeason2Wave3: (next: Season2Wave3OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, scopedUnitId = null, onUpdateSeason2Wave3, onToast }) => {
  const s2w3 = useMemo(() => resolveSeason2Wave3Operations(state), [state]);
  const summary = useMemo(
    () => evaluatePortfolioProgramCoaching(state),
    [state]
  );
  const visibleRows = useMemo(
    () =>
      scopedUnitId
        ? summary.rows.filter((r) => r.unitId === scopedUnitId)
        : summary.rows,
    [summary.rows, scopedUnitId]
  );

  const patchUnit = (
    unitId: string,
    patch: Partial<CubPackProgramAndCrossoverPlan>
  ) => {
    const existing = s2w3.unitProgramCoachingByUnit[unitId];
    onUpdateSeason2Wave3({
      ...s2w3,
      unitProgramCoachingByUnit: {
        ...s2w3.unitProgramCoachingByUnit,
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
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Cub Pack BALOO &amp; Signature Program Coaching
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <Tent className="h-4 w-4 text-emerald-400" />
            Den/Patrol Structure, BALOO Bench &amp; Signature Milestones
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            {summary.compactBadge} • Tracks active dens/patrols, outdoor certs &amp; annual program hooks
          </p>
        </div>

        <button
          type="button"
          onClick={() => {
            const txt = buildUnitProgramCoachingBriefText(state, scopedUnitId);
            copyToClipboard(txt);
            onToast('Copied Cub Pack & Troop Program Coaching Brief');
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Program Brief
        </button>
      </div>

      <div className="grid gap-3 md:grid-cols-2">
        {visibleRows.map((row) => {
          const p = row.plan;
          return (
            <div key={row.unitId} className="fieldhouse-subcard p-3.5 space-y-2.5 text-xs">
              <div className="flex items-center justify-between gap-2">
                <span className="font-extrabold text-amber-300">
                  {row.badgeLabel} ({row.programType})
                </span>
                <span
                  className={`rounded-full px-2.5 py-0.5 text-[11px] font-extrabold ${
                    row.outdoorBenchStrong
                      ? 'bg-emerald-500/20 text-emerald-300'
                      : row.outdoorCertReady
                        ? 'bg-amber-500/20 text-amber-300'
                        : 'bg-rose-500/20 text-rose-300'
                  }`}
                >
                  {row.outdoorBenchStrong
                    ? '2+ Outdoor Bench ✓'
                    : row.outdoorCertReady
                      ? '1 Trained (Add Backup)'
                      : 'Needs BALOO/IOLS'}
                </span>
              </div>

              <div className="grid grid-cols-2 gap-2">
                <label className="space-y-1">
                  <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                    {row.labels.groupCountLabel}
                  </span>
                  <input
                    type="number"
                    min={0}
                    max={20}
                    value={p.activeDensOrPatrolsCount || ''}
                    placeholder="0"
                    onChange={(e) =>
                      patchUnit(row.unitId, {
                        activeDensOrPatrolsCount: Math.max(
                          0,
                          Math.min(20, Number(e.target.value) || 0)
                        ),
                      })
                    }
                    className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 font-mono"
                  />
                </label>

                <label className="space-y-1">
                  <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                    {row.labels.outdoorCertLabel}
                  </span>
                  <input
                    type="number"
                    min={0}
                    max={30}
                    value={p.balooOrIolsTrainedAdultsCount || ''}
                    placeholder="0"
                    onChange={(e) =>
                      patchUnit(row.unitId, {
                        balooOrIolsTrainedAdultsCount: Math.max(
                          0,
                          Math.min(30, Number(e.target.value) || 0)
                        ),
                      })
                    }
                    className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 font-mono"
                  />
                </label>
              </div>

              <div className="flex flex-wrap gap-1.5">
                {(
                  [
                    ['pinewoodOrShakedownPlanned', row.labels.milestone1Label],
                    ['blueAndGoldOrCrossoverPlanned', row.labels.milestone2Label],
                    ['summertimeOutdoorTrackReady', row.labels.milestone3Label],
                  ] as const
                ).map(([field, label]) => {
                  const checked = p[field];
                  return (
                    <button
                      key={field}
                      type="button"
                      onClick={() => patchUnit(row.unitId, { [field]: !checked })}
                      className={`inline-flex items-center gap-1 rounded-lg px-2.5 py-1 text-[11px] font-bold transition ${
                        checked
                          ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
                          : 'bg-white/5 text-slate-300 border border-white/10'
                      }`}
                    >
                      <Check className="h-3 w-3" />
                      {label}
                    </button>
                  );
                })}
              </div>

              <input
                type="text"
                value={p.programCoachingHighlightNote}
                placeholder="Collaborative program highlight or BALOO signup goal..."
                onChange={(e) =>
                  patchUnit(row.unitId, {
                    programCoachingHighlightNote: e.target.value,
                  })
                }
                className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 text-xs"
              />
            </div>
          );
        })}
      </div>
    </section>
  );
};

// ============================================================================
// 2. AOL-TO-TROOP RETENTION & MULTI-TROOP FIT MATCHMAKER (4 CUB PACKS)
// ============================================================================

export const PackAolRetentionMatchmakerCard: React.FC<{
  state: FieldhouseState;
  onUpdateSeason2Wave3: (next: Season2Wave3OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateSeason2Wave3, onToast }) => {
  const s2w3 = useMemo(() => resolveSeason2Wave3Operations(state), [state]);
  const summary = useMemo(
    () => evaluatePortfolioAolRetention(state),
    [state]
  );

  const patchPack = (
    unitId: string,
    patch: Partial<PackAolRetentionMatchPlan>
  ) => {
    const existing = s2w3.packAolRetentionByPack[unitId];
    onUpdateSeason2Wave3({
      ...s2w3,
      packAolRetentionByPack: {
        ...s2w3.packAolRetentionByPack,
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
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            5th-Grade Arrow of Light Bridging &amp; Multi-Troop Fit
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <ArrowRightLeft className="h-4 w-4 text-amber-400" />
            4-Pack AOL-to-Troop Retention &amp; Matchmaker Tracker
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            {summary.compactBadge} • Aggregate counts only (zero youth PII)
          </p>
        </div>

        <button
          type="button"
          onClick={() => {
            const txt = buildAolRetentionMatchmakerBriefText(state);
            copyToClipboard(txt);
            onToast('Copied 4-Pack AOL Bridging & Retention Brief');
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy AOL Retention Brief
        </button>
      </div>

      <div className="grid gap-3 md:grid-cols-2">
        {summary.rows.map((row) => {
          const p = row.plan;
          return (
            <div key={row.unitId} className="fieldhouse-subcard p-3.5 space-y-2.5 text-xs">
              <div className="flex items-center justify-between gap-2">
                <span className="font-extrabold text-amber-300">{row.badgeLabel}</span>
                <span
                  className={`rounded-full px-2.5 py-0.5 text-[11px] font-extrabold ${
                    row.retentionPct !== null && row.retentionPct >= 80
                      ? 'bg-emerald-500/20 text-emerald-300'
                      : row.needsSecondTroopVisit
                        ? 'bg-amber-500/20 text-amber-300'
                        : 'bg-white/10 text-slate-300'
                  }`}
                >
                  {row.retentionPct !== null
                    ? `${p.committedToTroopCount}/${p.graduatingAolCount} Bridging (${row.retentionPct}%)`
                    : 'No AOL count set'}
                </span>
              </div>

              <div className="grid grid-cols-3 gap-2">
                <label className="space-y-1">
                  <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                    AOL Total
                  </span>
                  <input
                    type="number"
                    min={0}
                    value={p.graduatingAolCount || ''}
                    placeholder="0"
                    onChange={(e) =>
                      patchPack(row.unitId, {
                        graduatingAolCount: Math.max(
                          0,
                          Number(e.target.value) || 0
                        ),
                      })
                    }
                    className="w-full rounded-lg border border-white/10 bg-black/30 px-2 py-1.5 font-mono"
                  />
                </label>

                <label className="space-y-1">
                  <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                    Committed
                  </span>
                  <input
                    type="number"
                    min={0}
                    value={p.committedToTroopCount || ''}
                    placeholder="0"
                    onChange={(e) =>
                      patchPack(row.unitId, {
                        committedToTroopCount: Math.max(
                          0,
                          Number(e.target.value) || 0
                        ),
                      })
                    }
                    className="w-full rounded-lg border border-white/10 bg-black/30 px-2 py-1.5 font-mono"
                  />
                </label>

                <label className="space-y-1">
                  <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                    Undecided
                  </span>
                  <input
                    type="number"
                    min={0}
                    value={p.undecidedFamiliesCount || ''}
                    placeholder="0"
                    onChange={(e) =>
                      patchPack(row.unitId, {
                        undecidedFamiliesCount: Math.max(
                          0,
                          Number(e.target.value) || 0
                        ),
                      })
                    }
                    className="w-full rounded-lg border border-white/10 bg-black/30 px-2 py-1.5 font-mono"
                  />
                </label>
              </div>

              <input
                type="text"
                value={p.targetTroopCodesNote}
                placeholder={`Destination Troops (e.g. ${row.defaultPairedTroopHint}, T-377F)`}
                onChange={(e) =>
                  patchPack(row.unitId, { targetTroopCodesNote: e.target.value })
                }
                className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 text-xs"
              />

              <div className="flex flex-wrap gap-1.5">
                <button
                  type="button"
                  onClick={() =>
                    patchPack(row.unitId, {
                      troopCampoutOrMeetingVisited: !p.troopCampoutOrMeetingVisited,
                    })
                  }
                  className={`inline-flex items-center gap-1 rounded-lg px-2.5 py-1 text-[11px] font-bold transition ${
                    p.troopCampoutOrMeetingVisited
                      ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
                      : 'bg-white/5 text-slate-300 border border-white/10'
                  }`}
                >
                  <Check className="h-3 w-3" />
                  Troop Meeting / Campout Visited
                </button>

                <button
                  type="button"
                  onClick={() =>
                    patchPack(row.unitId, {
                      myScoutingTransferWalkthroughDone:
                        !p.myScoutingTransferWalkthroughDone,
                    })
                  }
                  className={`inline-flex items-center gap-1 rounded-lg px-2.5 py-1 text-[11px] font-bold transition ${
                    p.myScoutingTransferWalkthroughDone
                      ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
                      : 'bg-white/5 text-slate-300 border border-white/10'
                  }`}
                >
                  <Check className="h-3 w-3" />
                  my.scouting Online Transfer Briefed
                </button>
              </div>
            </div>
          );
        })}
      </div>
    </section>
  );
};

// ============================================================================
// 3. OLEY ROUNDTABLE CUB LEADER BREAKOUT & DEN RESOURCE CLINIC PLANNER
// ============================================================================

export const RtCubBreakoutClinicPlannerCard: React.FC<{
  state: FieldhouseState;
  onUpdateSeason2Wave3: (next: Season2Wave3OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateSeason2Wave3, onToast }) => {
  const s2w3 = useMemo(() => resolveSeason2Wave3Operations(state), [state]);
  const ev = useMemo(() => evaluateRtCubBreakoutClinic(state), [state]);
  const p = s2w3.rtCubBreakoutClinic;

  const patchClinic = (patch: Partial<typeof p>) => {
    onUpdateSeason2Wave3({
      ...s2w3,
      rtCubBreakoutClinic: {
        ...p,
        ...patch,
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Oley Roundtable Cub Scout Breakout Clinic
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <Sparkles className="h-4 w-4 text-emerald-400" />
            Cub Leader Den Resource &amp; BALOO/Crossover Breakout
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            {ev.compactBadge}
          </p>
        </div>

        <button
          type="button"
          onClick={() => {
            const txt = buildRtCubBreakoutPromoText(state);
            copyToClipboard(txt);
            onToast('Copied Cub Roundtable Breakout Promo');
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Cub Clinic Promo
        </button>
      </div>

      <div className="grid gap-3 sm:grid-cols-2 text-xs">
        <label className="space-y-1">
          <span style={{ color: 'var(--fh-ink-muted)' }}>
            Featured Cub Adventure / Program Clinic
          </span>
          <input
            type="text"
            value={p.featuredRankOrAdventureFocus}
            placeholder="e.g. Pinewood Inspection & AOL Outdoor Adventurer"
            onChange={(e) =>
              patchClinic({ featuredRankOrAdventureFocus: e.target.value })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5"
          />
        </label>

        <label className="space-y-1">
          <span style={{ color: 'var(--fh-ink-muted)' }}>
            Cub Breakout Facilitator
          </span>
          <input
            type="text"
            value={p.cubBreakoutFacilitatorAdult}
            placeholder="Adult facilitator name"
            onChange={(e) =>
              patchClinic({ cubBreakoutFacilitatorAdult: e.target.value })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5"
          />
        </label>
      </div>

      <div className="flex flex-wrap gap-2 text-xs">
        {(
          [
            ['handsOnPropOrCraftReady', 'Take-Home Den Activity Prop Ready'],
            ['balooAndDayCampDatesAnnounced', 'HMC BALOO & Cub Day Camp Dates Shared'],
            ['aolTroopOpenHouseFlyerShared', 'Frontier Troop AOL Open-House List Shared'],
          ] as const
        ).map(([field, label]) => {
          const checked = p[field];
          return (
            <button
              key={field}
              type="button"
              onClick={() => patchClinic({ [field]: !checked })}
              className={`inline-flex items-center gap-1 rounded-xl px-3 py-1.5 font-bold transition ${
                checked
                  ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
                  : 'bg-white/5 text-slate-300 border border-white/10'
              }`}
            >
              <Check className="h-3.5 w-3.5" />
              {label}
            </button>
          );
        })}
      </div>

      <input
        type="text"
        value={p.takeHomeLeaderTipNote}
        placeholder="60-second take-home Den Leader tip for tonight's packet..."
        onChange={(e) => patchClinic({ takeHomeLeaderTipNote: e.target.value })}
        className="w-full rounded-xl border border-white/10 bg-black/30 px-3 py-2 text-xs"
      />
    </section>
  );
};

// ============================================================================
// 4. FRONTIER DISTRICT CUB FAMILY DAY / PINEWOOD / FISHING DERBY PLANNER
// ============================================================================

export const DistrictCubFamilyEventPlannerCard: React.FC<{
  state: FieldhouseState;
  onUpdateSeason2Wave3: (next: Season2Wave3OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateSeason2Wave3, onToast }) => {
  const s2w3 = useMemo(() => resolveSeason2Wave3Operations(state), [state]);
  const ev = useMemo(() => evaluateDistrictCubFamilyEvent(state), [state]);
  const p = s2w3.districtCubFamilyEvent;

  const patchEvent = (patch: Partial<typeof p>) => {
    onUpdateSeason2Wave3({
      ...s2w3,
      districtCubFamilyEvent: {
        ...p,
        ...patch,
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Frontier 18-Pack District Cub Activity
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <Award className="h-4 w-4 text-amber-400" />
            District Cub Family Day / Pinewood / Derby Planner
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            {ev.compactBadge}
          </p>
        </div>

        <button
          type="button"
          onClick={() => {
            const txt = buildDistrictCubFamilyEventText(state);
            copyToClipboard(txt);
            onToast('Copied District Cub Family Event Readiness');
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Cub Event Brief
        </button>
      </div>

      <div className="grid gap-3 sm:grid-cols-4 text-xs">
        <label className="space-y-1 sm:col-span-2">
          <span style={{ color: 'var(--fh-ink-muted)' }}>Cub District Event</span>
          <input
            type="text"
            value={p.cubEventTitle}
            placeholder="e.g. Frontier District Pinewood Championship"
            onChange={(e) => patchEvent({ cubEventTitle: e.target.value })}
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5"
          />
        </label>

        <label className="space-y-1">
          <span style={{ color: 'var(--fh-ink-muted)' }}>Event Date</span>
          <input
            type="text"
            value={p.eventDate}
            placeholder="YYYY-MM-DD"
            onChange={(e) => patchEvent({ eventDate: e.target.value })}
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 font-mono"
          />
        </label>

        <label className="space-y-1">
          <span style={{ color: 'var(--fh-ink-muted)' }}>Packs (/18)</span>
          <input
            type="number"
            min={0}
            max={18}
            value={p.registeredCubPacksCount || ''}
            placeholder="0–18"
            onChange={(e) =>
              patchEvent({
                registeredCubPacksCount: Math.max(
                  0,
                  Math.min(18, Number(e.target.value) || 0)
                ),
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 font-mono"
          />
        </label>
      </div>

      <div className="flex flex-wrap items-center gap-2 text-xs">
        <label className="inline-flex items-center gap-2 rounded-xl bg-black/30 px-3 py-1.5 border border-white/10">
          <span style={{ color: 'var(--fh-ink-muted)' }}>Est. Cub Youth:</span>
          <input
            type="number"
            min={0}
            value={p.estimatedCubYouthCount || ''}
            placeholder="0"
            onChange={(e) =>
              patchEvent({
                estimatedCubYouthCount: Math.max(0, Number(e.target.value) || 0),
              })
            }
            className="w-20 bg-transparent font-mono font-bold focus:outline-none"
          />
        </label>

        {(
          [
            ['balooOrRangeCertVerified', 'BALOO / Range Safety Verified'],
            ['scaleTrackOrGearTested', 'Track / Scales / Gear Tested'],
            ['familyWelcomeAndJoinTableReady', 'Welcome & BeAScout Table Ready'],
          ] as const
        ).map(([field, label]) => {
          const checked = p[field];
          return (
            <button
              key={field}
              type="button"
              onClick={() => patchEvent({ [field]: !checked })}
              className={`inline-flex items-center gap-1 rounded-xl px-3 py-1.5 font-bold transition ${
                checked
                  ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
                  : 'bg-white/5 text-slate-300 border border-white/10'
              }`}
            >
              <Check className="h-3.5 w-3.5" />
              {label}
            </button>
          );
        })}
      </div>
    </section>
  );
};

// ============================================================================
// 5. TROOP 377F FEEDER-PACK AOL OPEN HOUSE & WEBELOS WOODS HOSTING PLANNER
// ============================================================================

export const Troop377AolOpenHousePlannerCard: React.FC<{
  state: FieldhouseState;
  onUpdateSeason2Wave3: (next: Season2Wave3OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateSeason2Wave3, onToast }) => {
  const s2w3 = useMemo(() => resolveSeason2Wave3Operations(state), [state]);
  const ev = useMemo(() => evaluateTroop377AolOpenHouse(state), [state]);
  const p = s2w3.troop377AolOpenHouse;

  const patchHost = (patch: Partial<typeof p>) => {
    onUpdateSeason2Wave3({
      ...s2w3,
      troop377AolOpenHouse: {
        ...p,
        ...patch,
      },
    });
  };

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Troop 377F Feeder-Pack Recruiting &amp; AOL Hosting
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <Flame className="h-4 w-4 text-amber-400" />
            Troop 377F AOL Open House &amp; Patrol Skill Night Planner
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            {ev.compactBadge}
          </p>
        </div>

        <button
          type="button"
          onClick={() => {
            const txt = buildTroop377AolOpenHouseInviteText(state);
            copyToClipboard(txt);
            onToast('Copied Troop 377F AOL Open House Invite');
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Open House Invite
        </button>
      </div>

      <div className="grid gap-3 sm:grid-cols-4 text-xs">
        <label className="space-y-1">
          <span style={{ color: 'var(--fh-ink-muted)' }}>Open House Date</span>
          <input
            type="text"
            value={p.openHouseDate}
            placeholder="YYYY-MM-DD"
            onChange={(e) => patchHost({ openHouseDate: e.target.value })}
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 font-mono"
          />
        </label>

        <label className="space-y-1 sm:col-span-2">
          <span style={{ color: 'var(--fh-ink-muted)' }}>Invited Frontier Packs</span>
          <input
            type="text"
            value={p.invitedPackCodesNote}
            placeholder="e.g. Pack 333F, Pack 307F, Pack 585F"
            onChange={(e) => patchHost({ invitedPackCodesNote: e.target.value })}
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5"
          />
        </label>

        <label className="space-y-1">
          <span style={{ color: 'var(--fh-ink-muted)' }}>Est. Visiting AOLs</span>
          <input
            type="number"
            min={0}
            value={p.expectedVisitingAolCount || ''}
            placeholder="0"
            onChange={(e) =>
              patchHost({
                expectedVisitingAolCount: Math.max(
                  0,
                  Number(e.target.value) || 0
                ),
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 font-mono"
          />
        </label>
      </div>

      <div className="flex flex-wrap gap-2 text-xs">
        {(
          [
            ['youthTroopGuidesAndSplAssigned', 'SPL & Youth Troop Guides Assigned'],
            ['handsOnSkillStationReady', 'Hands-On Outdoor Skill / Cobbler Station'],
            ['parentQaAndGearDisplayReady', 'Parent Q&A, HMSR Preview & Transfer Sheet'],
          ] as const
        ).map(([field, label]) => {
          const checked = p[field];
          return (
            <button
              key={field}
              type="button"
              onClick={() => patchHost({ [field]: !checked })}
              className={`inline-flex items-center gap-1 rounded-xl px-3 py-1.5 font-bold transition ${
                checked
                  ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
                  : 'bg-white/5 text-slate-300 border border-white/10'
              }`}
            >
              <Users className="h-3.5 w-3.5" />
              {label}
            </button>
          );
        })}
      </div>
    </section>
  );
};

// ============================================================================
// 6. 2027 CUB SCOUT CAMPING, BALOO & AOL CROSSOVER GTSS REFEREE
// ============================================================================

export const CubAndAol2027PolicyRefereeCard: React.FC<{
  onToast: (msg: string) => void;
}> = ({ onToast }) => {
  const [selectedId, setSelectedId] = useState<string>(
    CUB_AND_AOL_2027_POLICY_RULINGS[0].id
  );
  const ruling = useMemo(
    () => getCubAndAol2027PolicyRuling(selectedId),
    [selectedId]
  );

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            2027 Cub Scout Outdoor &amp; Bridging Guardrails
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <ShieldCheck className="h-4 w-4 text-emerald-400" />
            Cub Camping, BALOO, Tenting &amp; AOL Crossover Referee
          </h3>
        </div>

        <button
          type="button"
          onClick={() => {
            const txt = formatCubAndAol2027ShareText(ruling);
            copyToClipboard(txt);
            onToast(`Copied "${ruling.shortTitle}" ruling`);
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Cub Ruling
        </button>
      </div>

      <div className="flex flex-wrap gap-2">
        {CUB_AND_AOL_2027_POLICY_RULINGS.map((r) => (
          <button
            key={r.id}
            type="button"
            onClick={() => setSelectedId(r.id)}
            className={`rounded-xl px-3 py-1.5 text-xs font-extrabold transition ${
              r.id === ruling.id
                ? 'bg-amber-500 text-slate-950 shadow'
                : 'bg-white/5 text-slate-200 border border-white/10'
            }`}
          >
            {r.shortTitle}
          </button>
        ))}
      </div>

      <div className="fieldhouse-subcard p-4 space-y-2.5 text-xs">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <span className="font-extrabold text-amber-300 flex items-center gap-1.5">
            <Compass className="h-3.5 w-3.5" />
            {ruling.shortTitle}
          </span>
          <span className="rounded-full bg-emerald-500/20 px-2.5 py-0.5 text-[11px] font-extrabold text-emerald-300">
            {ruling.verdictBadge}
          </span>
        </div>

        <p className="leading-relaxed">{ruling.ruleSummary}</p>

        <div className="rounded-lg bg-black/30 p-3 space-y-1">
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-sky-300">
            Collaborative Coaching Tip
          </span>
          <p className="leading-relaxed">{ruling.fieldCoachingTip}</p>
        </div>

        <p className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
          Citation: {ruling.citation}
        </p>
      </div>
    </section>
  );
};
