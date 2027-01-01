import React, { useMemo, useState } from 'react';
import {
  Check,
  ClipboardCopy,
  Compass,
  Flame,
  Megaphone,
  Radio,
  ShieldCheck,
  Snowflake,
  Tent,
  ThermometerSnowflake,
  Wind,
} from 'lucide-react';
import {
  FieldhouseState,
  Season2Wave4OperationsState,
  UnitOutdoorCamporeeReadinessPlan,
} from '../types';
import {
  buildKlondikeAndColdWeatherBriefText,
  buildOfflineRadioCommsCardText,
  buildPortfolioOutdoorReadinessBriefText,
  buildRtOutdoorPromoAnnouncementText,
  buildTroop377CampsiteDutyBriefText,
  evaluateColdWeatherSafety,
  evaluateKlondikeSledInspection,
  evaluateOfflineRadioRelay,
  evaluatePortfolioOutdoorReadiness,
  evaluateRtOutdoorPromoTracker,
  evaluateTroop377CampsiteDuty,
  formatWinterCamping2027ShareText,
  getWinterCamping2027PolicyRuling,
  OFFLINE_RADIO_VENUE_PRESETS,
  resolveSeason2Wave4Operations,
  TROOP_377_ADULT_COLLABORATORS,
  WINTER_CAMPING_2027_POLICY_RULINGS,
} from '../utils/season2Wave4Suite';

function copyToClipboard(text: string) {
  if (navigator.clipboard && navigator.clipboard.writeText) {
    navigator.clipboard.writeText(text);
  }
}

// ============================================================================
// 1. 6-UNIT CAMPOREE / KLONDIKE / DAY-CAMP OUTDOOR READINESS CARD
// ============================================================================

export const UnitOutdoorCamporeeReadinessCard: React.FC<{
  state: FieldhouseState;
  scopedUnitId?: string | null;
  onUpdateSeason2Wave4: (next: Season2Wave4OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, scopedUnitId = null, onUpdateSeason2Wave4, onToast }) => {
  const s2w4 = useMemo(() => resolveSeason2Wave4Operations(state), [state]);
  const summary = useMemo(
    () => evaluatePortfolioOutdoorReadiness(state),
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
    patch: Partial<UnitOutdoorCamporeeReadinessPlan>
  ) => {
    const existing = s2w4.unitOutdoorReadinessByUnit[unitId];
    onUpdateSeason2Wave4({
      ...s2w4,
      unitOutdoorReadinessByUnit: {
        ...s2w4.unitOutdoorReadinessByUnit,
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
            Camporee, Klondike &amp; Outdoor Shakedown Coaching
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <Compass className="h-4 w-4 text-emerald-400" />
            District Outdoor Registration, Shakedowns &amp; Two-Deep Bench
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            {summary.compactBadge} • {summary.totalSledsOrPatrolsCount} patrols/dens entered (aggregate counts only)
          </p>
        </div>

        <button
          type="button"
          onClick={() => {
            copyToClipboard(
              buildPortfolioOutdoorReadinessBriefText(state, scopedUnitId)
            );
            onToast('Copied Outdoor & Camporee Readiness Brief');
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Outdoor Brief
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
                    row.isFieldReady
                      ? 'bg-emerald-500/20 text-emerald-300'
                      : p.registeredForNextDistrictEvent
                        ? 'bg-amber-500/20 text-amber-300'
                        : 'bg-white/10 text-slate-300'
                  }`}
                >
                  {row.isFieldReady
                    ? 'Field-Ready ✓'
                    : `${row.checksCompletedCount}/3 Checks`}
                </span>
              </div>

              <label className="block space-y-1">
                <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                  {row.programType === 'Troop'
                    ? 'Patrols / Klondike Sleds Entered'
                    : 'Dens / Cub Teams Participating'}
                </span>
                <input
                  type="number"
                  min={0}
                  max={20}
                  value={p.sledsOrPatrolsEnteredCount || ''}
                  placeholder="0"
                  onChange={(e) =>
                    patchUnit(row.unitId, {
                      sledsOrPatrolsEnteredCount: Math.max(
                        0,
                        Math.min(20, Number(e.target.value) || 0)
                      ),
                    })
                  }
                  className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 font-mono"
                />
              </label>

              <div className="flex flex-wrap gap-1.5">
                {[
                  {
                    key: 'registeredForNextDistrictEvent' as const,
                    label: 'Registered for Event',
                    active: p.registeredForNextDistrictEvent,
                  },
                  {
                    key: 'coldOrWetWeatherShakedownDone' as const,
                    label: 'Gear Shakedown Done',
                    active: p.coldOrWetWeatherShakedownDone,
                  },
                  {
                    key: 'twoDeepOutdoorAdultsConfirmed' as const,
                    label: '21+ Two-Deep Confirmed',
                    active: p.twoDeepOutdoorAdultsConfirmed,
                  },
                ].map((chk) => (
                  <button
                    key={chk.key}
                    type="button"
                    onClick={() =>
                      patchUnit(row.unitId, { [chk.key]: !chk.active })
                    }
                    className={`inline-flex items-center gap-1 rounded-full px-2.5 py-1 text-[11px] font-bold transition ${
                      chk.active
                        ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-400/40'
                        : 'bg-white/5 text-slate-300 border border-white/10'
                    }`}
                  >
                    {chk.active && <Check className="h-3 w-3" />}
                    {chk.label}
                  </button>
                ))}
              </div>

              <input
                type="text"
                value={p.outdoorCoachingNote}
                placeholder="Outdoor coaching focus (e.g., pair with sibling unit sled or BALOO buddy)..."
                onChange={(e) =>
                  patchUnit(row.unitId, { outdoorCoachingNote: e.target.value })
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
// 2. KLONDIKE SLED 10-ESSENTIALS INSPECTION & COLD-WEATHER WINDCHILL BOARD
// ============================================================================

export const KlondikeSledAndColdWeatherSafetyCard: React.FC<{
  state: FieldhouseState;
  onUpdateSeason2Wave4: (next: Season2Wave4OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateSeason2Wave4, onToast }) => {
  const s2w4 = useMemo(() => resolveSeason2Wave4Operations(state), [state]);
  const ksiEval = useMemo(() => evaluateKlondikeSledInspection(state), [state]);
  const cwEval = useMemo(() => evaluateColdWeatherSafety(state), [state]);
  const ksi = ksiEval.plan;
  const cw = cwEval.plan;

  const postureTone =
    cwEval.postureCode === 'RED'
      ? 'bg-rose-500/20 text-rose-200 border-rose-400/40'
      : cwEval.postureCode === 'ORANGE'
        ? 'bg-orange-500/20 text-orange-200 border-orange-400/40'
        : cwEval.postureCode === 'AMBER'
          ? 'bg-amber-500/20 text-amber-200 border-amber-400/40'
          : cwEval.postureCode === 'GREEN'
            ? 'bg-emerald-500/20 text-emerald-200 border-emerald-400/40'
            : 'bg-white/5 text-slate-300 border-white/10';

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Klondike Sled Inspection &amp; Cold-Weather Command
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <Snowflake className="h-4 w-4 text-sky-300" />
            Patrol Sled 10-Essentials Check, NWS Windchill &amp; Warming Rotations
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            {ksiEval.compactBadge} • {cw.hasWeatherReading ? `Windchill ${cwEval.windChillF}°F` : 'Live Windchill Calculator'}
          </p>
        </div>

        <button
          type="button"
          onClick={() => {
            copyToClipboard(buildKlondikeAndColdWeatherBriefText(state));
            onToast('Copied Klondike Sled & Cold-Weather Safety Brief');
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Mayor Safety Brief
        </button>
      </div>

      {/* Sled & 10-Essentials Inspection Block */}
      <div className="fieldhouse-subcard p-3.5 space-y-3 text-xs">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <span className="font-extrabold text-amber-300">
            1. Klondike Sled &amp; Patrol 10-Essentials Inspection
          </span>
          <span className="rounded-full bg-white/10 px-2.5 py-0.5 text-[11px] font-bold">
            {ksiEval.safetyPillarsCount}/4 Safety Gates
          </span>
        </div>

        <div className="grid gap-2.5 sm:grid-cols-2 lg:grid-cols-4">
          <label className="space-y-1 sm:col-span-2">
            <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
              Event Title
            </span>
            <input
              type="text"
              value={ksi.eventTitle}
              placeholder="e.g., Frontier District Klondike Derby @ HMSR"
              onChange={(e) =>
                onUpdateSeason2Wave4({
                  ...s2w4,
                  klondikeSledInspection: {
                    ...ksi,
                    eventTitle: e.target.value,
                  },
                })
              }
              className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5"
            />
          </label>

          <label className="space-y-1">
            <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
              Sleds Inspected
            </span>
            <input
              type="number"
              min={0}
              value={ksi.sledsInspectedCount || ''}
              placeholder="0"
              onChange={(e) => {
                const nextInspected = Math.max(0, Number(e.target.value) || 0);
                onUpdateSeason2Wave4({
                  ...s2w4,
                  klondikeSledInspection: {
                    ...ksi,
                    sledsInspectedCount: nextInspected,
                    sledsPassedFullGearCount: Math.min(
                      ksi.sledsPassedFullGearCount,
                      nextInspected
                    ),
                  },
                });
              }}
              className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 font-mono"
            />
          </label>

          <label className="space-y-1">
            <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
              Passed Full Gear
            </span>
            <input
              type="number"
              min={0}
              max={ksi.sledsInspectedCount}
              value={ksi.sledsPassedFullGearCount || ''}
              placeholder="0"
              onChange={(e) =>
                onUpdateSeason2Wave4({
                  ...s2w4,
                  klondikeSledInspection: {
                    ...ksi,
                    sledsPassedFullGearCount: Math.max(
                      0,
                      Math.min(
                        ksi.sledsInspectedCount,
                        Number(e.target.value) || 0
                      )
                    ),
                  },
                })
              }
              className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 font-mono"
            />
          </label>
        </div>

        <div className="flex flex-wrap gap-1.5">
          {[
            {
              key: 'tenEssentialsVerified' as const,
              label: 'Patrol 10 Essentials Verified',
              active: ksi.tenEssentialsVerified,
            },
            {
              key: 'sledBrakeAndTowRopeSafe' as const,
              label: 'Sled Runners, Tow Harness & Brake Safe',
              active: ksi.sledBrakeAndTowRopeSafe,
            },
            {
              key: 'patrolFirstAidAndBlanketVerified' as const,
              label: 'Patrol First Aid + Emergency Blanket/Tarp',
              active: ksi.patrolFirstAidAndBlanketVerified,
            },
            {
              key: 'drySocksAndSpareGlovesVerified' as const,
              label: 'Spare Dry Socks & Mittens Checked',
              active: ksi.drySocksAndSpareGlovesVerified,
            },
          ].map((chk) => (
            <button
              key={chk.key}
              type="button"
              onClick={() =>
                onUpdateSeason2Wave4({
                  ...s2w4,
                  klondikeSledInspection: {
                    ...ksi,
                    [chk.key]: !chk.active,
                  },
                })
              }
              className={`inline-flex items-center gap-1 rounded-full px-2.5 py-1 text-[11px] font-bold transition ${
                chk.active
                  ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-400/40'
                  : 'bg-white/5 text-slate-300 border border-white/10'
              }`}
            >
              {chk.active && <Check className="h-3 w-3" />}
              {chk.label}
            </button>
          ))}
        </div>

        <div className="grid gap-2.5 sm:grid-cols-2">
          <input
            type="text"
            value={ksi.chiefInspectorAdult}
            placeholder="Chief Sled Inspector / Trail Mayor Adult..."
            onChange={(e) =>
              onUpdateSeason2Wave4({
                ...s2w4,
                klondikeSledInspection: {
                  ...ksi,
                  chiefInspectorAdult: e.target.value,
                },
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5"
          />
          <input
            type="text"
            value={ksi.inspectionHighlightsNote}
            placeholder="Inspection notes (e.g., tie-breaker bonus or missing compass fixes)..."
            onChange={(e) =>
              onUpdateSeason2Wave4({
                ...s2w4,
                klondikeSledInspection: {
                  ...ksi,
                  inspectionHighlightsNote: e.target.value,
                },
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5"
          />
        </div>
      </div>

      {/* Windchill & Warming-Station Block */}
      <div className="fieldhouse-subcard p-3.5 space-y-3 text-xs">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <span className="font-extrabold text-sky-300 flex items-center gap-1.5">
            <ThermometerSnowflake className="h-3.5 w-3.5" />
            2. Windchill, Hypothermia Watch &amp; Warming-Station Rotations
          </span>
          <button
            type="button"
            onClick={() =>
              onUpdateSeason2Wave4({
                ...s2w4,
                coldWeatherSafety: {
                  ...cw,
                  hasWeatherReading: !cw.hasWeatherReading,
                },
              })
            }
            className={`rounded-full px-3 py-1 text-[11px] font-extrabold border transition ${
              cw.hasWeatherReading
                ? 'bg-sky-500/20 text-sky-200 border-sky-400/40'
                : 'bg-white/5 text-slate-300 border-white/10'
            }`}
          >
            {cw.hasWeatherReading
              ? 'Live Field Reading Active ✓'
              : 'Log Field Thermometer Reading'}
          </button>
        </div>

        <div className={`rounded-xl border p-3 ${postureTone}`}>
          <div className="flex flex-wrap items-center justify-between gap-2 font-extrabold">
            <span>{cwEval.postureLabel}</span>
            {cw.hasWeatherReading && (
              <span className="font-mono text-sm">
                Windchill {cwEval.windChillF}°F ({cw.ambientTempF}°F / {cw.windMph} mph)
              </span>
            )}
          </div>
          <p className="text-[11px] mt-1 opacity-90">{cwEval.recommendedAction}</p>
        </div>

        <div className="grid gap-2.5 sm:grid-cols-4">
          <label className="space-y-1">
            <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
              Ambient Temp (°F)
            </span>
            <input
              type="number"
              min={-40}
              max={110}
              value={cw.ambientTempF}
              onChange={(e) =>
                onUpdateSeason2Wave4({
                  ...s2w4,
                  coldWeatherSafety: {
                    ...cw,
                    hasWeatherReading: true,
                    ambientTempF: Number(e.target.value) || 0,
                  },
                })
              }
              className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 font-mono"
            />
          </label>

          <label className="space-y-1">
            <span className="text-[11px] flex items-center gap-1" style={{ color: 'var(--fh-ink-muted)' }}>
              <Wind className="h-3 w-3" /> Wind (mph)
            </span>
            <input
              type="number"
              min={0}
              max={80}
              value={cw.windMph}
              onChange={(e) =>
                onUpdateSeason2Wave4({
                  ...s2w4,
                  coldWeatherSafety: {
                    ...cw,
                    hasWeatherReading: true,
                    windMph: Math.max(0, Number(e.target.value) || 0),
                  },
                })
              }
              className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 font-mono"
            />
          </label>

          <label className="space-y-1">
            <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
              Active Warming Stations
            </span>
            <input
              type="number"
              min={0}
              max={20}
              value={cw.warmingStationsActiveCount || ''}
              placeholder="0"
              onChange={(e) =>
                onUpdateSeason2Wave4({
                  ...s2w4,
                  coldWeatherSafety: {
                    ...cw,
                    warmingStationsActiveCount: Math.max(
                      0,
                      Number(e.target.value) || 0
                    ),
                  },
                })
              }
              className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 font-mono"
            />
          </label>

          <label className="space-y-1">
            <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
              Buddy Check Cadence
            </span>
            <select
              value={cw.buddyCheckIntervalMinutes}
              onChange={(e) =>
                onUpdateSeason2Wave4({
                  ...s2w4,
                  coldWeatherSafety: {
                    ...cw,
                    buddyCheckIntervalMinutes: Number(e.target.value) || 0,
                  },
                })
              }
              className="w-full rounded-lg border border-white/10 bg-black/40 px-2.5 py-1.5"
            >
              <option value={0}>Select interval...</option>
              <option value={15}>Every 15 min (Extreme Cold)</option>
              <option value={30}>Every 30 min (Klondike Standard)</option>
              <option value={45}>Every 45 min (Cool Trail)</option>
              <option value={60}>Every 60 min (Mild Cold)</option>
            </select>
          </label>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <button
            type="button"
            onClick={() =>
              onUpdateSeason2Wave4({
                ...s2w4,
                coldWeatherSafety: {
                  ...cw,
                  hotBrothHydrationReady: !cw.hotBrothHydrationReady,
                },
              })
            }
            className={`inline-flex items-center gap-1 rounded-full px-3 py-1 text-[11px] font-bold border transition ${
              cw.hotBrothHydrationReady
                ? 'bg-emerald-500/20 text-emerald-300 border-emerald-400/40'
                : 'bg-white/5 text-slate-300 border-white/10'
            }`}
          >
            <Flame className="h-3 w-3" />
            {cw.hotBrothHydrationReady
              ? 'Hot Broth / Warm Hydration Ready ✓'
              : 'Mark Hot Broth & Warm Hydration Ready'}
          </button>

          <input
            type="text"
            value={cw.warmingStationLeadAdult}
            placeholder="Warming Tent / Health Lodge Lead Adult..."
            onChange={(e) =>
              onUpdateSeason2Wave4({
                ...s2w4,
                coldWeatherSafety: {
                  ...cw,
                  warmingStationLeadAdult: e.target.value,
                },
              })
            }
            className="flex-1 min-w-[200px] rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5"
          />
        </div>
      </div>
    </section>
  );
};

// ============================================================================
// 3. OFFLINE FRS/GMRS RADIO CHANNEL & DEAD-ZONE RELAY CARD
// ============================================================================

export const OfflineRadioAndDeadZoneRelayCard: React.FC<{
  state: FieldhouseState;
  onUpdateSeason2Wave4: (next: Season2Wave4OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateSeason2Wave4, onToast }) => {
  const s2w4 = useMemo(() => resolveSeason2Wave4Operations(state), [state]);
  const ev = useMemo(() => evaluateOfflineRadioRelay(state), [state]);
  const rad = ev.plan;

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Zero-Signal Field Comms &amp; Dead-Zone Relay
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <Radio className="h-4 w-4 text-emerald-400" />
            Offline FRS/GMRS Radio Channels &amp; Trailhead Relay Plan
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            {ev.preset.label} • Works 100% offline in HMSR valleys &amp; church basements
          </p>
        </div>

        <button
          type="button"
          onClick={() => {
            copyToClipboard(buildOfflineRadioCommsCardText(state));
            onToast('Copied Offline Radio & Dead-Zone Comms Card');
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Radio Card
        </button>
      </div>

      <div className="flex flex-wrap gap-1.5">
        {OFFLINE_RADIO_VENUE_PRESETS.map((preset) => (
          <button
            key={preset.id}
            type="button"
            onClick={() =>
              onUpdateSeason2Wave4({
                ...s2w4,
                offlineRadioRelay: {
                  ...rad,
                  venuePresetId: preset.id,
                },
              })
            }
            className={`rounded-full px-3 py-1.5 text-xs font-bold border transition ${
              rad.venuePresetId === preset.id
                ? 'bg-amber-500/20 text-amber-200 border-amber-400/50'
                : 'bg-white/5 text-slate-300 border-white/10'
            }`}
          >
            {preset.label}
          </button>
        ))}
      </div>

      <div className="grid gap-2.5 sm:grid-cols-2 text-xs">
        <label className="space-y-1">
          <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
            Primary Command / Mayor HQ Channel
          </span>
          <input
            type="text"
            value={rad.primaryCommandChannelNote}
            placeholder={ev.preset.primaryChannelSuggestion}
            onChange={(e) =>
              onUpdateSeason2Wave4({
                ...s2w4,
                offlineRadioRelay: {
                  ...rad,
                  primaryCommandChannelNote: e.target.value,
                },
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5"
          />
        </label>

        <label className="space-y-1">
          <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
            Medical / First Aid / Safety Channel
          </span>
          <input
            type="text"
            value={rad.medicalSafetyChannelNote}
            placeholder={ev.preset.medicalChannelSuggestion}
            onChange={(e) =>
              onUpdateSeason2Wave4({
                ...s2w4,
                offlineRadioRelay: {
                  ...rad,
                  medicalSafetyChannelNote: e.target.value,
                },
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5"
          />
        </label>

        <label className="space-y-1">
          <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
            Parking / Gate / Check-In Channel
          </span>
          <input
            type="text"
            value={rad.parkingGateChannelNote}
            placeholder={ev.preset.parkingChannelSuggestion}
            onChange={(e) =>
              onUpdateSeason2Wave4({
                ...s2w4,
                offlineRadioRelay: {
                  ...rad,
                  parkingGateChannelNote: e.target.value,
                },
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5"
          />
        </label>

        <label className="space-y-1">
          <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
            Net Control / Comms Lead Adult
          </span>
          <input
            type="text"
            value={rad.netControlAdult}
            placeholder="e.g., Chad Geist / Event Mayor HQ"
            onChange={(e) =>
              onUpdateSeason2Wave4({
                ...s2w4,
                offlineRadioRelay: {
                  ...rad,
                  netControlAdult: e.target.value,
                },
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5"
          />
        </label>

        <label className="space-y-1">
          <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
            Radio Check Schedule
          </span>
          <input
            type="text"
            value={rad.scheduledRadioCheckTimesNote}
            placeholder={ev.preset.radioCheckCadenceSuggestion}
            onChange={(e) =>
              onUpdateSeason2Wave4({
                ...s2w4,
                offlineRadioRelay: {
                  ...rad,
                  scheduledRadioCheckTimesNote: e.target.value,
                },
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5"
          />
        </label>

        <label className="space-y-1">
          <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
            Known Cell Dead Zones &amp; Relay Midpoint
          </span>
          <input
            type="text"
            value={rad.knownCellDeadZonesNote}
            placeholder={ev.preset.deadZoneGuidance}
            onChange={(e) =>
              onUpdateSeason2Wave4({
                ...s2w4,
                offlineRadioRelay: {
                  ...rad,
                  knownCellDeadZonesNote: e.target.value,
                },
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5"
          />
        </label>
      </div>
    </section>
  );
};

// ============================================================================
// 4. ROUNDTABLE OUTDOOR PROMOTION TABLE & 44-UNIT CAMPOREE TRACKER
// ============================================================================

export const RtOutdoorPromoAndCamporeeRegistrationCard: React.FC<{
  state: FieldhouseState;
  onUpdateSeason2Wave4: (next: Season2Wave4OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateSeason2Wave4, onToast }) => {
  const s2w4 = useMemo(() => resolveSeason2Wave4Operations(state), [state]);
  const ev = useMemo(() => evaluateRtOutdoorPromoTracker(state), [state]);
  const p = ev.plan;

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Oley Roundtable Outdoor Promotion Table
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <Megaphone className="h-4 w-4 text-amber-300" />
            Upcoming Camporee / Klondike 44-Unit Registration Tracker
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            {ev.compactBadge} • Tracks 18 Frontier Packs &amp; 26 Troops/0022
          </p>
        </div>

        <button
          type="button"
          onClick={() => {
            copyToClipboard(buildRtOutdoorPromoAnnouncementText(state));
            onToast('Copied Roundtable Outdoor Promo Blurb');
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Outdoor Promo
        </button>
      </div>

      <div className="grid gap-2.5 sm:grid-cols-2 lg:grid-cols-4 text-xs">
        <label className="space-y-1 sm:col-span-2">
          <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
            Featured Frontier Outdoor Event
          </span>
          <input
            type="text"
            value={p.featuredOutdoorEventTitle}
            placeholder="e.g., Frontier Winter Klondike / Spring Camporee"
            onChange={(e) =>
              onUpdateSeason2Wave4({
                ...s2w4,
                rtOutdoorPromoTracker: {
                  ...p,
                  featuredOutdoorEventTitle: e.target.value,
                },
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5"
          />
        </label>

        <label className="space-y-1">
          <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
            Early-Bird Cutoff Date
          </span>
          <input
            type="date"
            value={p.earlyBirdCutoffDate}
            onChange={(e) =>
              onUpdateSeason2Wave4({
                ...s2w4,
                rtOutdoorPromoTracker: {
                  ...p,
                  earlyBirdCutoffDate: e.target.value,
                },
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5"
          />
        </label>

        <label className="space-y-1">
          <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
            Outdoor Table Host Adult
          </span>
          <input
            type="text"
            value={p.outdoorPromoLeadAdult}
            placeholder="e.g., Chad Geist / Activities Team"
            onChange={(e) =>
              onUpdateSeason2Wave4({
                ...s2w4,
                rtOutdoorPromoTracker: {
                  ...p,
                  outdoorPromoLeadAdult: e.target.value,
                },
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5"
          />
        </label>
      </div>

      <div className="grid gap-3 sm:grid-cols-3 text-xs items-end">
        <label className="space-y-1">
          <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
            Registered Frontier Packs (0–18)
          </span>
          <input
            type="number"
            min={0}
            max={18}
            value={p.registeredFrontierPacksCount || ''}
            placeholder="0"
            onChange={(e) =>
              onUpdateSeason2Wave4({
                ...s2w4,
                rtOutdoorPromoTracker: {
                  ...p,
                  registeredFrontierPacksCount: Math.max(
                    0,
                    Math.min(18, Number(e.target.value) || 0)
                  ),
                },
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 font-mono"
          />
        </label>

        <label className="space-y-1">
          <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
            Registered Frontier Troops (0–26)
          </span>
          <input
            type="number"
            min={0}
            max={26}
            value={p.registeredFrontierTroopsCount || ''}
            placeholder="0"
            onChange={(e) =>
              onUpdateSeason2Wave4({
                ...s2w4,
                rtOutdoorPromoTracker: {
                  ...p,
                  registeredFrontierTroopsCount: Math.max(
                    0,
                    Math.min(26, Number(e.target.value) || 0)
                  ),
                },
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 font-mono"
          />
        </label>

        <button
          type="button"
          onClick={() =>
            onUpdateSeason2Wave4({
              ...s2w4,
              rtOutdoorPromoTracker: {
                ...p,
                promoDisplayAndLeaderGuideAtRt:
                  !p.promoDisplayAndLeaderGuideAtRt,
              },
            })
          }
          className={`inline-flex items-center justify-center gap-1.5 rounded-xl px-3 py-2 font-bold border transition ${
            p.promoDisplayAndLeaderGuideAtRt
              ? 'bg-emerald-500/20 text-emerald-300 border-emerald-400/40'
              : 'bg-white/5 text-slate-300 border-white/10'
          }`}
        >
          {p.promoDisplayAndLeaderGuideAtRt && <Check className="h-3.5 w-3.5" />}
          Leader Guide &amp; Sled Packet at RT
        </button>
      </div>
    </section>
  );
};

// ============================================================================
// 5. TROOP 377F CAMPSITE LAYOUT, PATROL DUTY ROSTER & SEPARATE TENTING CARD
// ============================================================================

export const Troop377CampsiteDutyAndTentingCard: React.FC<{
  state: FieldhouseState;
  onUpdateSeason2Wave4: (next: Season2Wave4OperationsState) => void;
  onToast: (msg: string) => void;
}> = ({ state, onUpdateSeason2Wave4, onToast }) => {
  const s2w4 = useMemo(() => resolveSeason2Wave4Operations(state), [state]);
  const ev = useMemo(() => evaluateTroop377CampsiteDuty(state), [state]);
  const p = ev.plan;

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            Troop 377F Campsite &amp; Patrol Duty Planner
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <Tent className="h-4 w-4 text-emerald-400" />
            Patrol Duty Roster (Water/Wood/Cook/KP) &amp; Separate-Tenting Audit
          </h3>
          <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
            {ev.compactBadge} • Aggregate tent counts only (zero Youth PII)
          </p>
        </div>

        <button
          type="button"
          onClick={() => {
            copyToClipboard(buildTroop377CampsiteDutyBriefText(state));
            onToast('Copied Troop 377F Campsite & Duty Roster Brief');
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Campsite Plan
        </button>
      </div>

      <div className="grid gap-2.5 sm:grid-cols-4 text-xs">
        <label className="space-y-1">
          <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
            Campsite / Cabin Name
          </span>
          <input
            type="text"
            value={p.campsiteOrCabinName}
            placeholder="e.g., HMSR Mohawk / Dan Beard"
            onChange={(e) =>
              onUpdateSeason2Wave4({
                ...s2w4,
                troop377CampsiteDuty: {
                  ...p,
                  campsiteOrCabinName: e.target.value,
                },
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5"
          />
        </label>

        <label className="space-y-1">
          <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
            Active Patrols
          </span>
          <input
            type="number"
            min={0}
            max={15}
            value={p.activePatrolsCount || ''}
            placeholder="0"
            onChange={(e) =>
              onUpdateSeason2Wave4({
                ...s2w4,
                troop377CampsiteDuty: {
                  ...p,
                  activePatrolsCount: Math.max(0, Number(e.target.value) || 0),
                },
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 font-mono"
          />
        </label>

        <label className="space-y-1">
          <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
            Youth Tents
          </span>
          <input
            type="number"
            min={0}
            max={50}
            value={p.youthTentsCount || ''}
            placeholder="0"
            onChange={(e) =>
              onUpdateSeason2Wave4({
                ...s2w4,
                troop377CampsiteDuty: {
                  ...p,
                  youthTentsCount: Math.max(0, Number(e.target.value) || 0),
                },
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 font-mono"
          />
        </label>

        <label className="space-y-1">
          <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
            Adult Tents (Separate Zone)
          </span>
          <input
            type="number"
            min={0}
            max={30}
            value={p.adultSoloTentsCount || ''}
            placeholder="0"
            onChange={(e) =>
              onUpdateSeason2Wave4({
                ...s2w4,
                troop377CampsiteDuty: {
                  ...p,
                  adultSoloTentsCount: Math.max(0, Number(e.target.value) || 0),
                },
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5 font-mono"
          />
        </label>
      </div>

      <div className="grid gap-2.5 sm:grid-cols-2 text-xs">
        <label className="space-y-1">
          <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
            Water &amp; Firewood / Stove Setup Patrol Assignment
          </span>
          <input
            type="text"
            value={p.waterAndWoodPatrolNote}
            placeholder="e.g., Sat AM: Raven Patrol | Sun AM: Fox Patrol"
            onChange={(e) =>
              onUpdateSeason2Wave4({
                ...s2w4,
                troop377CampsiteDuty: {
                  ...p,
                  waterAndWoodPatrolNote: e.target.value,
                },
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5"
          />
        </label>

        <label className="space-y-1">
          <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
            Cook &amp; 3-Pot KP Clean-Up Patrol Assignment
          </span>
          <input
            type="text"
            value={p.cookAndCleanKpPatrolNote}
            placeholder="e.g., Sat Dinner: Fox Patrol | Sun Break: Raven Patrol"
            onChange={(e) =>
              onUpdateSeason2Wave4({
                ...s2w4,
                troop377CampsiteDuty: {
                  ...p,
                  cookAndCleanKpPatrolNote: e.target.value,
                },
              })
            }
            className="w-full rounded-lg border border-white/10 bg-black/30 px-2.5 py-1.5"
          />
        </label>
      </div>

      <div className="flex flex-wrap gap-1.5">
        {[
          {
            key: 'separateAdultYouthTentingVerified' as const,
            label: 'Adults Tent 100% Separately (Parents Included)',
            active: p.separateAdultYouthTentingVerified,
          },
          {
            key: 'twoYearAgeGapYouthTentingVerified' as const,
            label: 'Youth Same-Gender & ≤2-Yr Age Span',
            active: p.twoYearAgeGapYouthTentingVerified,
          },
          {
            key: 'bearBagAndSumpVerified' as const,
            label: 'Bear-Bag / Critter Lock & Wash Sump Checked',
            active: p.bearBagAndSumpVerified,
          },
        ].map((chk) => (
          <button
            key={chk.key}
            type="button"
            onClick={() =>
              onUpdateSeason2Wave4({
                ...s2w4,
                troop377CampsiteDuty: {
                  ...p,
                  [chk.key]: !chk.active,
                },
              })
            }
            className={`inline-flex items-center gap-1 rounded-full px-2.5 py-1 text-[11px] font-bold border transition ${
              chk.active
                ? 'bg-emerald-500/20 text-emerald-300 border-emerald-400/40'
                : 'bg-white/5 text-slate-300 border-white/10'
            }`}
          >
            {chk.active && <Check className="h-3 w-3" />}
            {chk.label}
          </button>
        ))}
      </div>

      <div className="flex flex-wrap items-center gap-1.5 text-xs">
        <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
          ASM / Committee Lead:
        </span>
        {TROOP_377_ADULT_COLLABORATORS.map((name) => (
          <button
            key={name}
            type="button"
            onClick={() =>
              onUpdateSeason2Wave4({
                ...s2w4,
                troop377CampsiteDuty: {
                  ...p,
                  campsiteLeadAdult: name,
                },
              })
            }
            className={`rounded-full px-2.5 py-1 text-[11px] font-bold border transition ${
              p.campsiteLeadAdult === name
                ? 'bg-amber-500/20 text-amber-200 border-amber-400/50'
                : 'bg-white/5 text-slate-300 border-white/10'
            }`}
          >
            {name}
          </button>
        ))}
      </div>
    </section>
  );
};

// ============================================================================
// 6. 2027 WINTER CAMPING, TENT HEATER BAN & COLD-WEATHER GTSS REFEREE CARD
// ============================================================================

export const WinterCampingAndHeaterBan2027RefereeCard: React.FC<{
  onToast: (msg: string) => void;
}> = ({ onToast }) => {
  const [selectedId, setSelectedId] = useState<string>(
    WINTER_CAMPING_2027_POLICY_RULINGS[0].id
  );
  const ruling = useMemo(
    () => getWinterCamping2027PolicyRuling(selectedId),
    [selectedId]
  );

  return (
    <section className="fieldhouse-card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div>
          <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
            2027 Winter Camping &amp; Cold-Weather GTSS Referee
          </span>
          <h3 className="text-base font-extrabold mt-0.5 flex items-center gap-2">
            <ShieldCheck className="h-4 w-4 text-emerald-400" />
            Tent Heater/Flame Ban, Cabin CO Alarms, Winter Tenting &amp; Sled Rules
          </h3>
        </div>

        <button
          type="button"
          onClick={() => {
            copyToClipboard(formatWinterCamping2027ShareText(ruling));
            onToast(`Copied 2027 Ruling: ${ruling.topicLabel}`);
          }}
          className="fh-btn-primary inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-extrabold"
        >
          <ClipboardCopy className="h-3.5 w-3.5" />
          Copy Ruling
        </button>
      </div>

      <div className="flex flex-wrap gap-1.5">
        {WINTER_CAMPING_2027_POLICY_RULINGS.map((item) => (
          <button
            key={item.id}
            type="button"
            onClick={() => setSelectedId(item.id)}
            className={`rounded-full px-3 py-1.5 text-xs font-bold border transition ${
              ruling.id === item.id
                ? 'bg-amber-500/20 text-amber-200 border-amber-400/50'
                : 'bg-white/5 text-slate-300 border-white/10'
            }`}
          >
            {item.topicLabel}
          </button>
        ))}
      </div>

      <div className="fieldhouse-subcard p-4 space-y-2.5 text-xs">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <span className="rounded-full bg-amber-500/20 px-3 py-1 text-[11px] font-extrabold text-amber-200">
            {ruling.verdictBadge}
          </span>
          <span className="text-[11px] font-mono" style={{ color: 'var(--fh-ink-muted)' }}>
            {ruling.gtssCitation}
          </span>
        </div>
        <p className="leading-relaxed">{ruling.coreRuleSummary}</p>
        <ul className="space-y-1.5 pt-1">
          {ruling.fieldChecklist.map((step, idx) => (
            <li key={idx} className="flex items-start gap-2">
              <Check className="h-3.5 w-3.5 text-emerald-400 shrink-0 mt-0.5" />
              <span>{step}</span>
            </li>
          ))}
        </ul>
      </div>
    </section>
  );
};
