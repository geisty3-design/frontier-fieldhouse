import React, { useEffect, useState } from 'react';
import {
  Check,
  CloudLightning,
  Compass,
  Edit3,
  Flame,
  HeartPulse,
  Minus,
  Navigation,
  Plus,
  ShieldCheck,
  SunDim,
  Tent,
  X,
} from 'lucide-react';
import { FieldSafetyState } from '../types';
import { DEFAULT_FIELD_SAFETY } from '../utils/v220DefaultsAndHelpers';
import { buildGoogleMapsSearchUrl } from '../utils/coachingAndSchedule';
import { triggerHaptic } from './HeaderMilestones';
import { PhotoBannerStrip } from './ProUiPrimitives';

interface FieldSafetyToolkitCardProps {
  safety?: FieldSafetyState;
  onUpdateSafety: (updated: FieldSafetyState) => void;
  onOpenRedLantern: () => void;
  onToast: (msg: string) => void;
}

const THIRTY_MIN_MS = 30 * 60 * 1000;

export const FieldSafetyToolkitCard: React.FC<FieldSafetyToolkitCardProps> = ({
  safety,
  onUpdateSafety,
  onOpenRedLantern,
  onToast,
}) => {
  const s = safety || DEFAULT_FIELD_SAFETY;
  const [nowMs, setNowMs] = useState<number>(() => Date.now());
  const [editingEmergency, setEditingEmergency] = useState(false);

  useEffect(() => {
    if (!s.lastThunderEpochMs) return;
    const interval = setInterval(() => setNowMs(Date.now()), 1000);
    return () => clearInterval(interval);
  }, [s.lastThunderEpochMs]);

  const elapsedMs = s.lastThunderEpochMs ? Math.max(0, nowMs - s.lastThunderEpochMs) : null;
  const remainingMs = elapsedMs !== null ? Math.max(0, THIRTY_MIN_MS - elapsedMs) : 0;
  const shelterActive = s.lastThunderEpochMs !== null && remainingMs > 0;
  const remMin = String(Math.floor(remainingMs / 60000)).padStart(2, '0');
  const remSec = String(Math.floor((remainingMs % 60000) / 1000)).padStart(2, '0');
  const allClearTimeStr = s.lastThunderEpochMs
    ? new Date(s.lastThunderEpochMs + THIRTY_MIN_MS).toLocaleTimeString([], {
        hour: '2-digit',
        minute: '2-digit',
      })
    : null;

  const safePills = [
    { key: 'safeSupervision' as const, code: 'S', label: 'Supervision' },
    { key: 'safeAssessment' as const, code: 'A', label: 'Assessment' },
    { key: 'safeFitnessSkill' as const, code: 'F', label: 'Fitness' },
    { key: 'safeEquipmentEnv' as const, code: 'E', label: 'Equipment' },
  ];

  const readyCount =
    safePills.filter((c) => s[c.key]).length + (s.hazardousWeatherCurrent ? 1 : 0);

  return (
    <section
      aria-label="Trail Weather, SAFE Telemetry & Campcraft"
      className="fieldhouse-card"
    >
      <PhotoBannerStrip
        imageSrc="./images/compass-topo.jpg"
        imageAlt="Brass orienteering compass on topographic trail map"
        badge={`SAFE ${readyCount}/5 · TRAIL READY`}
        title="Weather & SAFE Command"
        subtitle={
          shelterActive
            ? `Hold until ${allClearTimeStr}`
            : `${s.annualCampoutNights} camp nights · ${s.annualServiceHours}h service`
        }
        rightSlot={
          <button
            type="button"
            onClick={() => {
              triggerHaptic(10);
              onOpenRedLantern();
            }}
            className="inline-flex h-8 items-center gap-1.5 rounded-full bg-red-950/85 border border-red-400/40 px-3 text-[11px] font-extrabold text-red-200 backdrop-blur-md hover:bg-red-900/80"
          >
            <SunDim className="h-3.5 w-3.5 text-red-400" />
            Red Lantern
          </button>
        }
      />

      <div className="p-5 space-y-4">
        {/* 1. Tactile 30-Minute GTSS Lightning Instrument */}
        <div
          className={`fieldhouse-subcard p-4 flex items-center justify-between gap-3 ${
            shelterActive ? 'ring-1 ring-amber-400/60' : ''
          }`}
        >
          <div className="min-w-0">
            <span className="inline-flex items-center gap-1.5 text-[11px] font-extrabold uppercase tracking-wider text-amber-300">
              <CloudLightning className="h-3.5 w-3.5" />
              {shelterActive ? 'Shelter Hold Active' : '30-Min Thunder Timer'}
            </span>
            <div className="mt-0.5 flex items-baseline gap-2 tabular-nums">
              <strong className="font-mono text-2xl font-extrabold">
                {shelterActive ? `${remMin}:${remSec}` : '30:00'}
              </strong>
              {allClearTimeStr && (
                <span className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
                  Clear {allClearTimeStr}
                </span>
              )}
            </div>
          </div>

          <div className="flex items-center gap-1.5 shrink-0">
            <button
              type="button"
              onClick={() => {
                triggerHaptic(20);
                const now = Date.now();
                setNowMs(now);
                onUpdateSafety({ ...s, lastThunderEpochMs: now });
                onToast('Reset 30:00 lightning countdown');
              }}
              className="fh-btn-primary inline-flex h-10 items-center gap-1.5 px-4 text-xs"
            >
              <CloudLightning className="h-4 w-4" />
              Thunder
            </button>
            {s.lastThunderEpochMs && (
              <button
                type="button"
                onClick={() => onUpdateSafety({ ...s, lastThunderEpochMs: null })}
                className="fh-btn-tonal h-10 px-3 text-xs"
              >
                Clear
              </button>
            )}
          </div>
        </div>

        {/* 2. Clean 4-Tile Visual S-A-F-E Instrument Grid (Zero Medical Paragraph Bloat) */}
        <div className="grid grid-cols-2 sm:grid-cols-4 gap-2">
          {safePills.map((item) => {
            const active = s[item.key];
            return (
              <button
                key={item.key}
                type="button"
                onClick={() => {
                  triggerHaptic(6);
                  onUpdateSafety({ ...s, [item.key]: !active });
                }}
                className={`rounded-2xl p-3 text-left transition ${
                  active
                    ? 'bg-emerald-500/15 ring-1 ring-emerald-400/35'
                    : 'fieldhouse-subcard opacity-65 hover:opacity-100'
                }`}
              >
                <div className="flex items-center justify-between">
                  <span className="font-mono text-sm font-extrabold text-amber-300">
                    {item.code}
                  </span>
                  <ShieldCheck
                    className={`h-4 w-4 ${active ? 'text-emerald-400' : 'opacity-30'}`}
                  />
                </div>
                <span className="mt-1 block text-xs font-bold truncate">{item.label}</span>
              </button>
            );
          })}
        </div>

        {/* 3. Compact Emergency ER Pill & Hideable Edit Drawer */}
        <div className="fieldhouse-subcard px-3.5 py-3 space-y-2.5">
          <div className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-2 min-w-0">
              <HeartPulse className="h-4 w-4 text-rose-400 shrink-0" />
              <span className="truncate text-xs font-bold">{s.nearestMedicalFacility}</span>
            </div>
            <div className="flex items-center gap-1.5 shrink-0">
              <a
                href={buildGoogleMapsSearchUrl(s.nearestMedicalFacility, '')}
                target="_blank"
                rel="noopener noreferrer"
                className="fh-btn-tonal inline-flex h-7 items-center gap-1 px-2.5 text-[11px]"
              >
                <Navigation className="h-3 w-3 text-rose-300" />
                ER Maps
              </a>
              <button
                type="button"
                onClick={() => setEditingEmergency((v) => !v)}
                className="fh-btn-tonal inline-flex h-7 w-7 items-center justify-center"
                aria-label="Edit emergency venues"
              >
                {editingEmergency ? <Check className="h-3.5 w-3.5" /> : <Edit3 className="h-3.5 w-3.5" />}
              </button>
            </div>
          </div>

          {editingEmergency && (
            <div className="space-y-2 pt-1">
              <input
                type="text"
                value={s.nearestMedicalFacility}
                onChange={(e) =>
                  onUpdateSafety({ ...s, nearestMedicalFacility: e.target.value })
                }
                placeholder="Nearest ER / Urgent Care"
                className="fh-input w-full text-xs"
              />
              <input
                type="text"
                value={s.councilEmergencyContact}
                onChange={(e) =>
                  onUpdateSafety({ ...s, councilEmergencyContact: e.target.value })
                }
                placeholder="Council emergency contact"
                className="fh-input w-full text-xs"
              />
              <input
                type="text"
                value={s.lastGoodTurnProject}
                onChange={(e) =>
                  onUpdateSafety({ ...s, lastGoodTurnProject: e.target.value })
                }
                placeholder="Latest Good Turn project"
                className="fh-input w-full text-xs"
              />
            </div>
          )}
        </div>

        {/* 4. Outdoor Log Telemetry Counters */}
        <div className="grid grid-cols-2 gap-2.5 tabular-nums">
          <div className="fieldhouse-subcard p-3 flex items-center justify-between">
            <div>
              <span className="flex items-center gap-1 text-[10px] font-bold uppercase tracking-wider opacity-70">
                <Tent className="h-3 w-3 text-emerald-400" />
                Camp Nights
              </span>
              <strong className="font-mono text-lg font-extrabold">
                {s.annualCampoutNights}
              </strong>
            </div>
            <div className="flex gap-1">
              <button
                type="button"
                onClick={() =>
                  onUpdateSafety({
                    ...s,
                    annualCampoutNights: Math.max(0, s.annualCampoutNights - 1),
                  })
                }
                className="fh-btn-tonal h-7 w-7 flex items-center justify-center"
              >
                <Minus className="h-3 w-3" />
              </button>
              <button
                type="button"
                onClick={() =>
                  onUpdateSafety({
                    ...s,
                    annualCampoutNights: s.annualCampoutNights + 1,
                  })
                }
                className="fh-btn-primary h-7 w-7 flex items-center justify-center"
              >
                <Plus className="h-3 w-3" />
              </button>
            </div>
          </div>

          <div className="fieldhouse-subcard p-3 flex items-center justify-between">
            <div>
              <span className="flex items-center gap-1 text-[10px] font-bold uppercase tracking-wider opacity-70">
                <Compass className="h-3 w-3 text-amber-300" />
                Good Turn
              </span>
              <strong className="font-mono text-lg font-extrabold">
                {s.annualServiceHours}h
              </strong>
            </div>
            <div className="flex gap-1">
              <button
                type="button"
                onClick={() =>
                  onUpdateSafety({
                    ...s,
                    annualServiceHours: Math.max(0, s.annualServiceHours - 5),
                  })
                }
                className="fh-btn-tonal h-7 w-7 flex items-center justify-center"
              >
                <Minus className="h-3 w-3" />
              </button>
              <button
                type="button"
                onClick={() =>
                  onUpdateSafety({
                    ...s,
                    annualServiceHours: s.annualServiceHours + 5,
                  })
                }
                className="fh-btn-primary h-7 w-7 flex items-center justify-center"
              >
                <Plus className="h-3 w-3" />
              </button>
            </div>
          </div>
        </div>
      </div>
    </section>
  );
};

// ============================================================================
// TENT-SAFE ZERO-BLUE-LIGHT RED MAP LANTERN FULL-SCREEN OVERLAY
// ============================================================================
export const RedMapLanternModal: React.FC<{
  isOpen: boolean;
  onClose: () => void;
}> = ({ isOpen, onClose }) => {
  const [brightness, setBrightness] = useState(72);

  if (!isOpen) return null;

  const alpha = Math.max(0.15, Math.min(1, brightness / 100));

  return (
    <div
      className="fixed inset-0 z-50 flex flex-col justify-between bg-black p-6 select-none"
      role="dialog"
      aria-modal="true"
      aria-label="Zero-Blue-Light Red Map Lantern"
    >
      <div
        className="flex-1 rounded-3xl flex flex-col items-center justify-center p-8 text-center transition-opacity"
        style={{
          backgroundColor: `rgba(210, 12, 12, ${alpha})`,
        }}
      >
        <Flame className="h-12 w-12 text-black/80 mb-3" />
        <h2 className="font-display text-2xl font-bold text-black/85">
          Night-Vision Red Lantern
        </h2>
        <p className="mt-1 text-xs font-bold text-black/70">
          Zero blue light for tent checks &amp; night trail maps
        </p>
      </div>

      <div className="mt-5 rounded-3xl bg-[#190404] border border-red-900/50 px-5 py-4 space-y-3">
        <div className="flex items-center justify-between">
          <span className="font-mono text-xs font-extrabold text-red-400">
            Dimmer {brightness}%
          </span>
          <button
            type="button"
            onClick={onClose}
            className="inline-flex items-center gap-1.5 rounded-full bg-red-900/70 px-4 py-1.5 text-xs font-extrabold text-red-200 hover:bg-red-800"
          >
            <X className="h-3.5 w-3.5" />
            Exit
          </button>
        </div>
        <input
          type="range"
          min={15}
          max={100}
          value={brightness}
          onChange={(e) => setBrightness(Number(e.target.value))}
          className="w-full accent-red-600 cursor-pointer"
          aria-label="Red lantern brightness"
        />
      </div>
    </div>
  );
};
