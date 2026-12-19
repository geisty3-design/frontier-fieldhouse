import React, { useEffect, useState } from 'react';
import {
  AlertTriangle,
  CheckCircle2,
  ClipboardCopy,
  CloudLightning,
  Flame,
  HeartPulse,
  Minus,
  Navigation,
  Plus,
  ShieldCheck,
  SunDim,
  X,
} from 'lucide-react';
import { FieldSafetyState } from '../types';
import { DEFAULT_FIELD_SAFETY } from '../utils/v220DefaultsAndHelpers';
import { buildGoogleMapsSearchUrl } from '../utils/coachingAndSchedule';
import { triggerHaptic } from './HeaderMilestones';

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

  useEffect(() => {
    if (!s.lastThunderEpochMs) return;
    const interval = setInterval(() => setNowMs(Date.now()), 1000);
    return () => clearInterval(interval);
  }, [s.lastThunderEpochMs]);

  const elapsedMs = s.lastThunderEpochMs ? Math.max(0, nowMs - s.lastThunderEpochMs) : null;
  const remainingMs =
    elapsedMs !== null ? Math.max(0, THIRTY_MIN_MS - elapsedMs) : 0;
  const shelterActive = s.lastThunderEpochMs !== null && remainingMs > 0;
  const remMin = String(Math.floor(remainingMs / 60000)).padStart(2, '0');
  const remSec = String(Math.floor((remainingMs % 60000) / 1000)).padStart(2, '0');
  const allClearTimeStr = s.lastThunderEpochMs
    ? new Date(s.lastThunderEpochMs + THIRTY_MIN_MS).toLocaleTimeString([], {
        hour: '2-digit',
        minute: '2-digit',
      })
    : null;

  const safeChecks = [
    {
      key: 'safeSupervision' as const,
      title: 'S — Supervision',
      detail: 'Two registered 21+ leaders (non-MBC) & strict no-1-on-1 barriers verified',
    },
    {
      key: 'safeAssessment' as const,
      title: 'A — Assessment',
      detail: 'Reviewed GTSS Age-Appropriate Guidelines & Prohibited List (no e-bikes/e-scooters)',
    },
    {
      key: 'safeFitnessSkill' as const,
      title: 'F — Fitness & Skill',
      detail: 'AHMR Parts A/B (and C for >72h) on hand; physical demands match group skill',
    },
    {
      key: 'safeEquipmentEnv' as const,
      title: 'E — Equipment & Environment',
      detail: 'Gear inspected, water & emergency shelter identified',
    },
    {
      key: 'hazardousWeatherCurrent' as const,
      title: 'Hazardous Weather Currency',
      detail: 'At least one leader holds current Scouting America Hazardous Weather training',
    },
  ];

  const allSafeReady = safeChecks.every((c) => s[c.key]);

  return (
    <section
      aria-label="Scouting SAFE Pre-Flight, 30-Minute Lightning Clock and Red Map Light"
      className="fieldhouse-card p-5 sm:p-6 space-y-5"
    >
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div className="space-y-1">
          <span
            className={`inline-flex items-center gap-1.5 rounded-full px-3 py-1 text-[10px] font-extrabold uppercase tracking-wider ${
              allSafeReady
                ? 'bg-emerald-500/20 text-emerald-300'
                : 'bg-amber-500/20 text-amber-300'
            }`}
          >
            <ShieldCheck className="h-3.5 w-3.5" />
            {allSafeReady ? 'SAFE Pre-Flight Complete' : 'SAFE Review In Progress'}
          </span>
          <h3 className="text-lg sm:text-xl font-extrabold tracking-tight">
            SAFE Pre-Flight, 30-Min Lightning Clock &amp; Campcraft Log
          </h3>
        </div>

        <button
          type="button"
          onClick={() => {
            triggerHaptic(10);
            onOpenRedLantern();
          }}
          className="inline-flex h-10 items-center gap-1.5 rounded-full bg-red-950/90 border border-red-500/45 px-4 text-xs font-extrabold text-red-300 shadow-sm hover:bg-red-900/80"
        >
          <SunDim className="h-4 w-4 text-red-400" />
          Tent Red Map Light
        </button>
      </div>

      {/* 30-Minute GTSS Lightning / Thunder Reset Timer */}
      <div
        className={`fieldhouse-subcard p-4 sm:p-5 space-y-3 ${
          shelterActive ? 'border border-amber-400/60' : ''
        }`}
      >
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <span className="inline-flex items-center gap-1.5 text-xs font-extrabold uppercase tracking-wider text-amber-300">
              <CloudLightning className="h-4 w-4" />
              GTSS 30-Minute Lightning / Thunder All-Clear Timer
            </span>
            <p className="mt-1 text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
              {shelterActive
                ? `SHELTER ACTIVE — Wait until ${allClearTimeStr} (${remMin}:${remSec} left without thunder)`
                : s.lastThunderEpochMs
                  ? `ALL CLEAR — 30 minutes elapsed since last thunder (${allClearTimeStr})`
                  : 'Tap every time thunder is heard or lightning seen to reset mandatory 30:00 clock.'}
            </p>
          </div>

          <div className="flex items-center gap-2">
            {shelterActive && (
              <span className="font-mono text-2xl font-extrabold text-amber-300">
                {remMin}:{remSec}
              </span>
            )}
            <button
              type="button"
              onClick={() => {
                triggerHaptic(20);
                const now = Date.now();
                setNowMs(now);
                onUpdateSafety({ ...s, lastThunderEpochMs: now });
                onToast('Reset GTSS 30:00 Lightning Shelter Countdown!');
              }}
              className="fh-btn-primary inline-flex h-10 items-center gap-1.5 px-4 text-xs"
            >
              <CloudLightning className="h-4 w-4" />
              Thunder Heard — Reset 30:00
            </button>
            {s.lastThunderEpochMs && (
              <button
                type="button"
                onClick={() => onUpdateSafety({ ...s, lastThunderEpochMs: null })}
                className="fh-btn-tonal px-3 py-2 text-xs"
              >
                Clear
              </button>
            )}
          </div>
        </div>
      </div>

      {/* Scouting America SAFE Pre-Flight Toggles */}
      <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
        {safeChecks.map((item) => {
          const checked = s[item.key];
          return (
            <button
              key={item.key}
              type="button"
              onClick={() => {
                triggerHaptic(6);
                onUpdateSafety({ ...s, [item.key]: !checked });
              }}
              className="fieldhouse-subcard flex items-start gap-3 p-3.5 text-left transition"
            >
              <CheckCircle2
                className={`mt-0.5 h-5 w-5 shrink-0 ${
                  checked ? 'text-emerald-400' : 'opacity-35'
                }`}
              />
              <div>
                <p className="text-xs font-extrabold">{item.title}</p>
                <p className="mt-0.5 text-[11px] leading-relaxed" style={{ color: 'var(--fh-ink-muted)' }}>
                  {item.detail}
                </p>
              </div>
            </button>
          );
        })}
      </div>

      {/* Offline Emergency & Incident Reporting Decision Card */}
      <div className="fieldhouse-subcard p-4 space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <span className="inline-flex items-center gap-1.5 text-xs font-extrabold uppercase tracking-wider text-rose-300">
            <HeartPulse className="h-4 w-4" />
            Emergency Venue &amp; Incident Reporting Protocol
          </span>
          <a
            href={buildGoogleMapsSearchUrl(s.nearestMedicalFacility, '')}
            target="_blank"
            rel="noopener noreferrer"
            className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 text-xs"
          >
            <Navigation className="h-3.5 w-3.5 text-rose-300" />
            ER / Urgent Care Maps
          </a>
        </div>

        <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
          <div>
            <label
              className="block text-[11px] font-bold mb-1"
              style={{ color: 'var(--fh-ink-muted)' }}
            >
              Nearest Hospital / Urgent Care for Current Outing
            </label>
            <input
              type="text"
              value={s.nearestMedicalFacility}
              onChange={(e) =>
                onUpdateSafety({ ...s, nearestMedicalFacility: e.target.value })
              }
              className="fh-input w-full text-xs"
            />
          </div>
          <div>
            <label
              className="block text-[11px] font-bold mb-1"
              style={{ color: 'var(--fh-ink-muted)' }}
            >
              Hawk Mountain Council / Campmaster Emergency Contact
            </label>
            <input
              type="text"
              value={s.councilEmergencyContact}
              onChange={(e) =>
                onUpdateSafety({ ...s, councilEmergencyContact: e.target.value })
              }
              className="fh-input w-full text-xs"
            />
          </div>
        </div>

        <p className="text-[11px] leading-relaxed" style={{ color: 'var(--fh-ink-muted)' }}>
          <strong className="text-amber-300">Reporting Rule:</strong> 1) Immediate medical care /
          911 first. 2) Any Youth Protection / SAFEguarding concern: notify Scout Executive
          immediately &amp; mandatory state authorities. 3) Injury beyond Scout first aid or
          property damage: file Scouting America Incident / Near-Miss Report promptly with council.
        </p>
      </div>

      {/* Aggregate Troop 377 Camping Nights & Good Turn Service Hours (Zero Youth PII) */}
      <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
        <div className="fieldhouse-subcard p-4 flex items-center justify-between">
          <div>
            <span className="text-[11px] font-bold" style={{ color: 'var(--fh-ink-muted)' }}>
              Annual Campout Nights
            </span>
            <p className="mt-1 font-mono text-2xl font-extrabold" style={{ color: 'var(--fh-primary)' }}>
              {s.annualCampoutNights}
            </p>
          </div>
          <div className="flex gap-1.5">
            <button
              type="button"
              onClick={() =>
                onUpdateSafety({
                  ...s,
                  annualCampoutNights: Math.max(0, s.annualCampoutNights - 1),
                })
              }
              className="fh-btn-tonal h-9 w-9 flex items-center justify-center"
            >
              <Minus className="h-3.5 w-3.5" />
            </button>
            <button
              type="button"
              onClick={() =>
                onUpdateSafety({ ...s, annualCampoutNights: s.annualCampoutNights + 1 })
              }
              className="fh-btn-primary h-9 w-9 flex items-center justify-center"
            >
              <Plus className="h-3.5 w-3.5" />
            </button>
          </div>
        </div>

        <div className="fieldhouse-subcard p-4 flex items-center justify-between">
          <div>
            <span className="text-[11px] font-bold" style={{ color: 'var(--fh-ink-muted)' }}>
              Good Turn Service Hrs
            </span>
            <p className="mt-1 font-mono text-2xl font-extrabold text-emerald-400">
              {s.annualServiceHours}
            </p>
          </div>
          <div className="flex gap-1.5">
            <button
              type="button"
              onClick={() =>
                onUpdateSafety({
                  ...s,
                  annualServiceHours: Math.max(0, s.annualServiceHours - 2),
                })
              }
              className="fh-btn-tonal h-9 w-9 flex items-center justify-center"
            >
              <Minus className="h-3.5 w-3.5" />
            </button>
            <button
              type="button"
              onClick={() =>
                onUpdateSafety({ ...s, annualServiceHours: s.annualServiceHours + 2 })
              }
              className="fh-btn-primary h-9 w-9 flex items-center justify-center"
            >
              <Plus className="h-3.5 w-3.5" />
            </button>
          </div>
        </div>

        <div className="fieldhouse-subcard p-4 flex flex-col justify-between">
          <span className="text-[11px] font-bold" style={{ color: 'var(--fh-ink-muted)' }}>
            Export Aggregate Log
          </span>
          <button
            type="button"
            onClick={async () => {
              triggerHaptic(8);
              const txt = `TROOP 377 ANNUAL OUTDOOR & GOOD TURN SUMMARY (Unit Aggregate Only — Zero Youth PII)\n• Camping Nights Logged: ${s.annualCampoutNights}\n• Community Service Hours: ${s.annualServiceHours}\n• Recent Good Turn Project: ${s.lastGoodTurnProject}`;
              try {
                await navigator.clipboard.writeText(txt);
                onToast('Copied Troop 377 Camping & Service Hours summary!');
              } catch {
                onToast('Clipboard unavailable.');
              }
            }}
            className="fh-btn-tonal mt-2 inline-flex items-center justify-center gap-1.5 py-2 text-xs"
          >
            <ClipboardCopy className="h-3.5 w-3.5" />
            Copy Unit Totals
          </button>
        </div>
      </div>
    </section>
  );
};

interface RedMapLanternModalProps {
  isOpen: boolean;
  onClose: () => void;
}

export const RedMapLanternModal: React.FC<RedMapLanternModalProps> = ({ isOpen, onClose }) => {
  const [intensity, setIntensity] = useState<number>(65);
  if (!isOpen) return null;

  const alpha = Math.max(0.15, Math.min(1, intensity / 100));

  return (
    <div
      className="fixed inset-0 z-[60] flex flex-col justify-between p-6 select-none"
      style={{ backgroundColor: '#000000' }}
      role="dialog"
      aria-modal="true"
      aria-label="Tent-Safe Zero-Blue-Light Red Map Lantern"
    >
      {/* Pure Deep Crimson Zero-Blue-Light Glow Surface */}
      <div
        className="flex-1 rounded-[36px] flex flex-col items-center justify-center p-8 transition-opacity"
        style={{
          backgroundColor: `rgba(210, 12, 12, ${alpha})`,
          boxShadow: `0 0 120px rgba(220, 16, 16, ${alpha * 0.8})`,
        }}
      >
        <Flame className="h-12 w-12 text-black/75" />
        <p className="mt-3 text-center text-sm font-extrabold uppercase tracking-widest text-black/85">
          Zero-Blue-Light Red Map Lantern
        </p>
        <p className="mt-1 text-center text-xs font-bold text-black/70 max-w-xs">
          Preserves rhodopsin night vision inside tents, Klondike check-in tables &amp; star
          hikes.
        </p>
      </div>

      <div className="mt-5 flex flex-wrap items-center justify-between gap-4 rounded-full bg-[#1a0505] border border-red-900/60 px-5 py-3">
        <label className="flex flex-1 items-center gap-3 text-xs font-extrabold text-red-400">
          <span>Dimmer {intensity}%</span>
          <input
            type="range"
            min={15}
            max={100}
            value={intensity}
            onChange={(e) => setIntensity(Number(e.target.value))}
            className="flex-1 accent-red-600"
          />
        </label>
        <button
          type="button"
          onClick={onClose}
          className="inline-flex items-center gap-1.5 rounded-full bg-red-900/60 px-4 py-2 text-xs font-extrabold text-red-200"
        >
          <X className="h-4 w-4" />
          Exit Lantern
        </button>
      </div>
    </div>
  );
};
