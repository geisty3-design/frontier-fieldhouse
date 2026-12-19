import React, { useState } from 'react';
import {
  Calendar,
  ChevronDown,
  ChevronUp,
  Cloud,
  Compass,
  FileText,
  Filter,
  Flame,
  Moon,
  Navigation,
  Plus,
  Settings,
  Sun,
  SunDim,
  WifiOff,
} from 'lucide-react';
import {
  DistrictMilestone,
  FieldhouseThemeMode,
  FrontierUnit,
  ScouterProfileOverride,
} from '../types';
import { buildGoogleMapsSearchUrl, inferMeetingDayIndex } from '../utils/coachingAndSchedule';
import { resolveActiveProfile } from '../utils/v220DefaultsAndHelpers';

interface HeaderMilestonesProps {
  milestones: DistrictMilestone[];
  units?: FrontierUnit[];
  profileOverride?: ScouterProfileOverride;
  frontierOnly: boolean;
  themeMode: FieldhouseThemeMode;
  onCycleThemeMode: () => void;
  onToggleFrontierOnly: () => void;
  onOpenQuickContact: () => void;
  onOpenUnitContact?: (unitId: string) => void;
  onOpenMonthlyReport?: () => void;
  onOpenRedLantern?: () => void;
  onOpenSettings: () => void;
  isOnline: boolean;
  cloudSyncedUserEmail: string | null;
}

export function getDaysUntil(dateStr: string): number {
  const now = new Date();
  const todayUtc = Date.UTC(now.getFullYear(), now.getMonth(), now.getDate());
  const [y, m, d] = dateStr.split('-').map(Number);
  const targetUtc = Date.UTC(y, (m || 1) - 1, d || 1);
  return Math.round((targetUtc - todayUtc) / 86400000);
}

export function triggerHaptic(ms = 8) {
  try {
    if (typeof navigator !== 'undefined' && 'vibrate' in navigator) {
      navigator.vibrate(ms);
    }
  } catch {
    // Ignore on desktop browsers
  }
}

export function buildIcsAndDownload(title: string, dateStr: string, details: string, location = 'Frontier District') {
  const cleanDate = dateStr.replace(/-/g, '');
  const ics = [
    'BEGIN:VCALENDAR',
    'VERSION:2.0',
    'PRODID:-//Frontier Fieldhouse//Scouting Field Ops//EN',
    'BEGIN:VEVENT',
    `UID:ffh-${Date.now()}@frontierfieldhouse`,
    `DTSTAMP:${new Date().toISOString().replace(/[-:]/g, '').split('.')[0]}Z`,
    `DTSTART;VALUE=DATE:${cleanDate}`,
    `SUMMARY:${title.replace(/\n/g, ' ')}`,
    `DESCRIPTION:${details.replace(/\n/g, '\\n')}`,
    `LOCATION:${location.replace(/\n/g, ' ')}`,
    'END:VEVENT',
    'END:VCALENDAR',
  ].join('\r\n');

  const blob = new Blob([ics], { type: 'text/calendar;charset=utf-8' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = `${title.toLowerCase().replace(/[^a-z0-9]+/g, '-').slice(0, 36)}.ics`;
  document.body.appendChild(a);
  a.click();
  a.remove();
  URL.revokeObjectURL(url);
}

export const HeaderMilestones: React.FC<HeaderMilestonesProps> = ({
  milestones,
  units = [],
  profileOverride,
  frontierOnly,
  themeMode,
  onCycleThemeMode,
  onToggleFrontierOnly,
  onOpenQuickContact,
  onOpenUnitContact,
  onOpenMonthlyReport,
  onOpenRedLantern,
  onOpenSettings,
  isOnline,
  cloudSyncedUserEmail,
}) => {
  const [expanded, setExpanded] = useState(false);
  const activeProfile = resolveActiveProfile(profileOverride);

  const todayDow = new Date().getDay();
  const tonightUnits = units.filter((u) => inferMeetingDayIndex(u.meetingNight) === todayDow);

  const visibleMilestones = milestones
    .filter((m) => !frontierOnly || m.isFrontier)
    .map((m) => ({ ...m, daysUntil: getDaysUntil(m.date) }))
    .filter((m) => m.daysUntil >= -1 && m.daysUntil <= 14)
    .sort((a, b) => a.daysUntil - b.daysUntil);

  const upcomingFallback = milestones
    .filter((m) => !frontierOnly || m.isFrontier)
    .map((m) => ({ ...m, daysUntil: getDaysUntil(m.date) }))
    .filter((m) => m.daysUntil >= 0)
    .sort((a, b) => a.daysUntil - b.daysUntil)
    .slice(0, 4);

  const displayList = visibleMilestones.length > 0 ? visibleMilestones : upcomingFallback;
  const nextUp = displayList[0];

  const themeIcon =
    themeMode === 'pine' ? (
      <Moon className="h-4 w-4" />
    ) : themeMode === 'campfire' ? (
      <Flame className="h-4 w-4 text-amber-400" />
    ) : (
      <Sun className="h-4 w-4" />
    );

  const themeLabel =
    themeMode === 'pine'
      ? 'Pine Dark'
      : themeMode === 'campfire'
        ? 'Campfire Red-Light'
        : 'Daylight Trail';

  return (
    <header
      className="sticky top-0 z-30 backdrop-blur-xl transition-colors"
      style={{
        backgroundColor: 'color-mix(in srgb, var(--fh-canvas) 84%, transparent)',
        borderBottom: '1px solid var(--fh-outline)',
      }}
    >
      <div className="mx-auto max-w-3xl px-4 sm:px-6 pt-3.5 pb-3">
        {/* Android 18 Spatial Top App Bar */}
        <div className="flex items-center justify-between gap-3">
          <div className="flex items-center gap-3 min-w-0">
            <div
              className="flex h-11 w-11 shrink-0 items-center justify-center rounded-full shadow-sm"
              style={{
                backgroundColor: 'var(--fh-surface-high)',
                color: 'var(--fh-primary)',
              }}
            >
              <Compass className="h-5 w-5" />
            </div>
            <div className="min-w-0">
              <div className="flex items-center gap-2">
                <h1 className="truncate text-lg font-extrabold tracking-tight sm:text-xl">
                  Frontier
                </h1>
                <span
                  className="hidden sm:inline-block rounded-full px-2.5 py-0.5 text-[11px] font-bold"
                  style={{
                    backgroundColor: 'var(--fh-secondary-container)',
                    color: 'var(--fh-on-secondary-container)',
                  }}
                >
                  Fieldhouse
                </span>
                {!isOnline ? (
                  <span className="inline-flex items-center gap-1 rounded-full bg-amber-500/20 px-2.5 py-0.5 text-[10px] font-bold text-amber-300">
                    <WifiOff className="h-3 w-3" />
                    Offline
                  </span>
                ) : cloudSyncedUserEmail ? (
                  <span
                    title={`Synced as ${cloudSyncedUserEmail}`}
                    className="inline-flex items-center gap-1 rounded-full bg-emerald-500/20 px-2.5 py-0.5 text-[10px] font-bold text-emerald-400"
                  >
                    <Cloud className="h-3 w-3" />
                    Synced
                  </span>
                ) : null}
              </div>
              <p
                className="truncate text-xs font-medium"
                style={{ color: 'var(--fh-ink-muted)' }}
              >
                {activeProfile.name} · <span className="font-mono">#{activeProfile.bsaId}</span> ·{' '}
                {activeProfile.district}
              </p>
            </div>
          </div>

          {/* Spatial Circular Tonal Action Pills */}
          <div className="flex items-center gap-1.5 sm:gap-2 shrink-0">
            <button
              id="header-quick-log-btn"
              type="button"
              onClick={() => {
                triggerHaptic(10);
                onOpenQuickContact();
              }}
              className="fh-btn-primary inline-flex h-10 items-center gap-1.5 px-3.5 sm:px-4 text-xs shadow-sm"
            >
              <Plus className="h-4 w-4 stroke-[2.5]" />
              <span>Log Visit</span>
            </button>

            {onOpenMonthlyReport && (
              <button
                id="header-monthly-report-btn"
                type="button"
                onClick={() => {
                  triggerHaptic(8);
                  onOpenMonthlyReport();
                }}
                title="1-Tap Monthly Frontier District Report (Google Docs / PDF / .MD)"
                aria-label="Open Monthly Frontier District Report"
                className="fh-btn-tonal inline-flex h-10 w-10 items-center justify-center"
              >
                <FileText className="h-4 w-4" />
              </button>
            )}

            {onOpenRedLantern && (
              <button
                id="header-red-lantern-btn"
                type="button"
                onClick={() => {
                  triggerHaptic(8);
                  onOpenRedLantern();
                }}
                title="Tent-Safe Full-Screen Zero-Blue-Light Red Map Lantern"
                aria-label="Open Red Map Lantern"
                className="fh-btn-tonal inline-flex h-10 w-10 items-center justify-center text-red-400"
              >
                <SunDim className="h-4 w-4" />
              </button>
            )}

            <button
              id="header-theme-mode-btn"
              type="button"
              onClick={() => {
                triggerHaptic(8);
                onCycleThemeMode();
              }}
              title={`Lighting Mode: ${themeLabel} (Tap to cycle Pine Dark / Campfire / Daylight)`}
              aria-label={`Cycle lighting mode (${themeLabel})`}
              className="fh-btn-tonal inline-flex h-10 w-10 items-center justify-center"
            >
              {themeIcon}
            </button>

            <button
              id="header-settings-btn"
              type="button"
              onClick={() => {
                triggerHaptic(8);
                onOpenSettings();
              }}
              aria-label="Open Settings and Backup"
              className="fh-btn-tonal inline-flex h-10 w-10 items-center justify-center"
            >
              <Settings className="h-4 w-4" />
            </button>
          </div>
        </div>

        {/* Automatic "Who Meets Tonight?" Live Radar Banner */}
        {tonightUnits.length > 0 && (
          <div className="mt-2.5 flex flex-wrap items-center justify-between gap-2 rounded-full bg-emerald-500/15 px-3.5 py-1.5 text-xs">
            <span className="font-bold text-emerald-300">
              🌲 Meets Tonight:{' '}
              <strong className="text-white">
                {tonightUnits.map((u) => u.name).join(' & ')}
              </strong>{' '}
              <span className="opacity-80">({tonightUnits[0].meetingNight})</span>
            </span>
            <div className="flex items-center gap-2">
              <a
                href={buildGoogleMapsSearchUrl(
                  tonightUnits[0].meetingAddress || tonightUnits[0].meetingLocation
                )}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex items-center gap-1 rounded-full bg-emerald-500/25 px-2.5 py-0.5 text-[11px] font-extrabold text-emerald-200 hover:bg-emerald-500/35"
              >
                <Navigation className="h-3 w-3" />
                Maps
              </a>
              {onOpenUnitContact && (
                <button
                  type="button"
                  onClick={() =>
                    onOpenUnitContact(
                      tonightUnits.length > 1 && tonightUnits[0].pairedGroup
                        ? `paired-${tonightUnits[0].pairedGroup}`
                        : tonightUnits[0].id
                    )
                  }
                  className="rounded-full bg-[#f3be58] px-2.5 py-0.5 text-[11px] font-extrabold text-[#0b1b14]"
                >
                  + Log
                </button>
              )}
            </div>
          </div>
        )}

        {/* Sleek Collapsible 14-Day Milestone Capsule (Airy by default, expandable on tap) */}
        <div className="mt-2.5">
          <div
            className="fieldhouse-subcard flex flex-wrap items-center justify-between gap-2 px-3.5 py-2"
            style={{ borderRadius: expanded ? '22px 22px 10px 10px' : '9999px' }}
          >
            <button
              id="toggle-milestones-strip-btn"
              type="button"
              onClick={() => {
                triggerHaptic(6);
                setExpanded((prev) => !prev);
              }}
              className="flex min-w-0 flex-1 items-center gap-2 text-left"
            >
              <span
                className="inline-flex h-6 w-6 shrink-0 items-center justify-center rounded-full"
                style={{
                  backgroundColor: 'var(--fh-secondary-container)',
                  color: 'var(--fh-on-secondary-container)',
                }}
              >
                <Calendar className="h-3.5 w-3.5" />
              </span>
              <span className="truncate text-xs font-bold">
                {nextUp ? (
                  <>
                    <span style={{ color: 'var(--fh-primary)' }}>
                      {nextUp.daysUntil <= 0 ? 'Today' : `In ${nextUp.daysUntil}d`}:
                    </span>{' '}
                    {nextUp.title}
                  </>
                ) : (
                  `14-Day Milestones (${displayList.length})`
                )}
              </span>
              <span
                className="shrink-0 rounded-full px-2 py-0.5 text-[10px] font-bold"
                style={{
                  backgroundColor: 'var(--fh-surface-high)',
                  color: 'var(--fh-ink-muted)',
                }}
              >
                {displayList.length}
              </span>
              {expanded ? (
                <ChevronUp className="h-4 w-4 shrink-0 opacity-70" />
              ) : (
                <ChevronDown className="h-4 w-4 shrink-0 opacity-70" />
              )}
            </button>

            <button
              id="header-frontier-filter-toggle"
              type="button"
              onClick={() => {
                triggerHaptic(6);
                onToggleFrontierOnly();
              }}
              className="inline-flex shrink-0 items-center gap-1 rounded-full px-3 py-1 text-[11px] font-bold transition"
              style={{
                backgroundColor: frontierOnly
                  ? 'var(--fh-secondary-container)'
                  : 'var(--fh-surface-high)',
                color: frontierOnly
                  ? 'var(--fh-on-secondary-container)'
                  : 'var(--fh-ink-muted)',
              }}
              title="Hide council-wide non-Frontier calendar listings unless toggled off"
            >
              <Filter className="h-3 w-3" />
              {frontierOnly ? 'Frontier Only' : 'All Council'}
            </button>
          </div>

          {expanded && (
            <div className="mt-2 flex gap-3 overflow-x-auto no-scrollbar pb-1 pt-0.5">
              {displayList.map((ms) => {
                const dayLabel =
                  ms.daysUntil === 0
                    ? 'Today'
                    : ms.daysUntil === 1
                      ? 'Tomorrow'
                      : ms.daysUntil < 0
                        ? 'Active'
                        : `In ${ms.daysUntil}d`;

                return (
                  <div
                    key={ms.id}
                    className="fieldhouse-subcard flex min-w-[235px] max-w-[270px] shrink-0 flex-col justify-between p-3.5"
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span
                        className="rounded-full px-2.5 py-0.5 text-[10px] font-extrabold uppercase tracking-wider"
                        style={{
                          backgroundColor: 'var(--fh-secondary-container)',
                          color: 'var(--fh-on-secondary-container)',
                        }}
                      >
                        {ms.category}
                      </span>
                      <span
                        className="font-mono text-[11px] font-bold"
                        style={{ color: 'var(--fh-primary)' }}
                      >
                        {dayLabel} · {ms.date.slice(5)}
                      </span>
                    </div>
                    <p className="mt-2 text-xs font-bold leading-relaxed">{ms.title}</p>
                    <button
                      type="button"
                      onClick={() =>
                        buildIcsAndDownload(
                          ms.title,
                          ms.date,
                          `${ms.category} milestone — Frontier Fieldhouse`,
                          ms.location || 'Frontier District'
                        )
                      }
                      className="mt-2.5 self-start text-[11px] font-bold underline-offset-2 hover:underline"
                      style={{ color: 'var(--fh-primary)' }}
                    >
                      + Add to Calendar (.ics)
                    </button>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      </div>
    </header>
  );
};
