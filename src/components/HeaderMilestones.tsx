import React, { useState } from 'react';
import {
  Calendar,
  ChevronDown,
  ChevronUp,
  Cloud,
  Compass,
  Eye,
  EyeOff,
  Filter,
  Flame,
  Moon,
  Navigation,
  Plus,
  Search,
  Settings,
  Sun,
  SunDim,
  WifiOff,
} from 'lucide-react';
import {
  DistrictMilestone,
  FieldhouseThemeMode,
  FocusLensId,
  FrontierUnit,
  ScouterProfileOverride,
} from '../types';
import { buildGoogleMapsSearchUrl, inferMeetingDayIndex } from '../utils/coachingAndSchedule';
import { resolveActiveProfile } from '../utils/v220DefaultsAndHelpers';
import { cleanMeetingNight } from '../utils/workspaceMergeAndClean';

interface HeaderMilestonesProps {
  milestones: DistrictMilestone[];
  units?: FrontierUnit[];
  profileOverride?: ScouterProfileOverride;
  focusLens?: FocusLensId;
  onSelectFocusLens?: (lens: FocusLensId) => void;
  privacyBlurMode?: boolean;
  onTogglePrivacyBlur?: () => void;
  frontierOnly: boolean;
  themeMode: FieldhouseThemeMode;
  onCycleThemeMode: () => void;
  onToggleFrontierOnly: () => void;
  onOpenQuickContact: () => void;
  onOpenUnitContact?: (unitId: string) => void;
  onOpenCommandPalette?: () => void;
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
    // Ignore on desktop
  }
}

export function buildIcsAndDownload(
  title: string,
  dateStr: string,
  details: string,
  location = 'Frontier District'
) {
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

const FOCUS_LENSES: { id: FocusLensId; label: string }[] = [
  { id: 'all', label: 'All Roles' },
  { id: 'commissioner', label: 'Commissioner' },
  { id: 'roundtable', label: 'Roundtable' },
  { id: 'campout', label: 'Campout' },
];

export const HeaderMilestones: React.FC<HeaderMilestonesProps> = ({
  milestones,
  units = [],
  profileOverride,
  focusLens = 'all',
  onSelectFocusLens,
  privacyBlurMode = false,
  onTogglePrivacyBlur,
  frontierOnly,
  themeMode,
  onCycleThemeMode,
  onToggleFrontierOnly,
  onOpenQuickContact,
  onOpenUnitContact,
  onOpenCommandPalette,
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

  return (
    <header
      className="sticky top-0 z-30 backdrop-blur-xl transition-colors"
      style={{
        backgroundColor: 'color-mix(in srgb, var(--fh-canvas) 86%, transparent)',
        borderBottom: '1px solid var(--fh-outline)',
      }}
    >
      <div className="mx-auto max-w-6xl px-4 sm:px-6 py-2.5 space-y-2">
        {/* Top Row: Identity (mobile) / Search + Focus Lens + Quick Actions */}
        <div className="flex items-center justify-between gap-2.5">
          {/* Mobile Brand (Hidden on Desktop where Left Rail shows brand) */}
          <div className="flex items-center gap-2.5 min-w-0 lg:hidden">
            <div
              className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl"
              style={{
                backgroundColor: 'var(--fh-surface-high)',
                color: 'var(--fh-primary)',
              }}
            >
              <Compass className="h-4 w-4" />
            </div>
            <div className="min-w-0">
              <div className="flex items-center gap-1.5">
                <h1 className="truncate text-base font-extrabold tracking-tight">
                  Frontier Fieldhouse
                </h1>
                {!isOnline ? (
                  <WifiOff className="h-3.5 w-3.5 text-amber-300 shrink-0" />
                ) : cloudSyncedUserEmail ? (
                  <Cloud className="h-3.5 w-3.5 text-emerald-400 shrink-0" />
                ) : null}
              </div>
              <p className="truncate text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                {activeProfile.name} · #{activeProfile.bsaId}
              </p>
            </div>
          </div>

          {/* Desktop Omnibox Search Trigger */}
          {onOpenCommandPalette && (
            <button
              type="button"
              onClick={onOpenCommandPalette}
              className="hidden lg:flex items-center justify-between gap-6 rounded-full px-4 py-2 text-xs w-80 transition"
              style={{
                backgroundColor: 'var(--fh-surface)',
                color: 'var(--fh-ink-muted)',
                border: '1px solid var(--fh-outline)',
              }}
            >
              <span className="inline-flex items-center gap-2">
                <Search className="h-3.5 w-3.5" />
                Jump to unit, 2027 rule, timer...
              </span>
              <kbd className="rounded-md px-1.5 py-0.5 font-mono text-[10px] bg-black/20">
                ⌘K
              </kbd>
            </button>
          )}

          {/* Desktop Focus Lens Switcher */}
          {onSelectFocusLens && (
            <div className="hidden md:flex items-center gap-1 rounded-full p-1" style={{ backgroundColor: 'var(--fh-surface)' }}>
              {FOCUS_LENSES.map((lens) => (
                <button
                  key={lens.id}
                  type="button"
                  onClick={() => onSelectFocusLens(lens.id)}
                  className={`rounded-full px-3 py-1 text-xs font-bold transition ${
                    focusLens === lens.id ? 'fh-btn-primary' : 'opacity-70 hover:opacity-100'
                  }`}
                >
                  {lens.label}
                </button>
              ))}
            </div>
          )}

          {/* Right Action Cluster */}
          <div className="flex items-center gap-1.5 shrink-0">
            {onOpenCommandPalette && (
              <button
                type="button"
                onClick={onOpenCommandPalette}
                aria-label="Quick search"
                className="fh-btn-tonal inline-flex lg:hidden h-9 w-9 items-center justify-center"
              >
                <Search className="h-4 w-4" />
              </button>
            )}

            <button
              id="header-quick-log-btn"
              type="button"
              onClick={() => {
                triggerHaptic(10);
                onOpenQuickContact();
              }}
              className="fh-btn-primary inline-flex h-9 items-center gap-1.5 px-3.5 text-xs"
            >
              <Plus className="h-3.5 w-3.5 stroke-[2.5]" />
              <span>Log Visit</span>
            </button>

            {onTogglePrivacyBlur && (
              <button
                id="header-privacy-blur-btn"
                type="button"
                onClick={() => {
                  triggerHaptic(8);
                  onTogglePrivacyBlur();
                }}
                title={
                  privacyBlurMode
                    ? 'Tabletop Privacy Shield ON (tap to reveal coaching notes)'
                    : 'Tabletop Privacy Shield (mask confidential coaching notes)'
                }
                aria-label="Toggle Tabletop Privacy Shield"
                className={`inline-flex h-9 w-9 items-center justify-center rounded-full transition ${
                  privacyBlurMode
                    ? 'bg-amber-500/25 text-amber-300 ring-1 ring-amber-400'
                    : 'fh-btn-tonal'
                }`}
              >
                {privacyBlurMode ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
              </button>
            )}

            {onOpenRedLantern && (
              <button
                id="header-red-lantern-btn"
                type="button"
                onClick={onOpenRedLantern}
                title="Tent Red Map Lantern"
                aria-label="Open Red Map Lantern"
                className="fh-btn-tonal inline-flex h-9 w-9 items-center justify-center text-red-400"
              >
                <SunDim className="h-4 w-4" />
              </button>
            )}

            <button
              id="header-theme-mode-btn"
              type="button"
              onClick={onCycleThemeMode}
              aria-label="Cycle lighting mode"
              className="fh-btn-tonal inline-flex h-9 w-9 items-center justify-center"
            >
              {themeIcon}
            </button>

            <button
              id="header-settings-btn"
              type="button"
              onClick={onOpenSettings}
              aria-label="Open Settings"
              className="fh-btn-tonal inline-flex lg:hidden h-9 w-9 items-center justify-center"
            >
              <Settings className="h-4 w-4" />
            </button>
          </div>
        </div>

        {/* Mobile Focus Lens Strip (<768px) */}
        {onSelectFocusLens && (
          <div className="flex md:hidden items-center gap-1 overflow-x-auto no-scrollbar">
            {FOCUS_LENSES.map((lens) => (
              <button
                key={lens.id}
                type="button"
                onClick={() => onSelectFocusLens(lens.id)}
                className={`rounded-full px-3 py-1 text-[11px] font-bold whitespace-nowrap transition ${
                  focusLens === lens.id ? 'fh-btn-primary' : 'fh-btn-tonal opacity-75'
                }`}
              >
                {lens.label}
              </button>
            ))}
          </div>
        )}

        {/* Compact Tonight Radar + Collapsible 14-Day Milestone Strip */}
        <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
          {tonightUnits.length > 0 && (
            <div className="flex items-center gap-2 rounded-full bg-emerald-500/15 px-3 py-1">
              <span className="font-bold text-emerald-300">
                Tonight: <strong className="text-white">{tonightUnits.map((u) => u.name).join(' & ')}</strong>{' '}
                <span className="opacity-75">({cleanMeetingNight(tonightUnits[0].meetingNight)})</span>
              </span>
              <a
                href={buildGoogleMapsSearchUrl(
                  tonightUnits[0].meetingAddress || tonightUnits[0].meetingLocation
                )}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex items-center gap-0.5 font-extrabold text-emerald-200 hover:underline"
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
                  className="rounded-full bg-[#f3be58] px-2 py-0.5 text-[10px] font-extrabold text-[#0b1b14]"
                >
                  + Log
                </button>
              )}
            </div>
          )}

          <div className="flex flex-1 items-center justify-between gap-2 rounded-full px-3 py-1" style={{ backgroundColor: 'var(--fh-surface)' }}>
            <button
              type="button"
              onClick={() => setExpanded((p) => !p)}
              className="flex min-w-0 flex-1 items-center gap-2 text-left"
            >
              <Calendar className="h-3.5 w-3.5 shrink-0" style={{ color: 'var(--fh-primary)' }} />
              <span className="truncate font-semibold">
                {nextUp ? (
                  <>
                    <strong style={{ color: 'var(--fh-primary)' }}>
                      {nextUp.daysUntil <= 0 ? 'Today' : `In ${nextUp.daysUntil}d`}:
                    </strong>{' '}
                    {nextUp.title}
                  </>
                ) : (
                  `Milestones (${displayList.length})`
                )}
              </span>
              {expanded ? (
                <ChevronUp className="h-3.5 w-3.5 shrink-0 opacity-65" />
              ) : (
                <ChevronDown className="h-3.5 w-3.5 shrink-0 opacity-65" />
              )}
            </button>

            <button
              type="button"
              onClick={onToggleFrontierOnly}
              className="inline-flex shrink-0 items-center gap-1 rounded-full px-2.5 py-0.5 text-[11px] font-bold opacity-80 hover:opacity-100"
            >
              <Filter className="h-3 w-3" />
              {frontierOnly ? 'Frontier' : 'Council'}
            </button>
          </div>
        </div>

        {expanded && (
          <div className="flex gap-2.5 overflow-x-auto no-scrollbar pb-1 pt-0.5">
            {displayList.map((ms) => (
              <div
                key={ms.id}
                className="fieldhouse-subcard flex min-w-[220px] max-w-[260px] shrink-0 flex-col justify-between p-3 text-xs"
              >
                <div className="flex items-center justify-between gap-2">
                  <span className="text-[10px] font-extrabold uppercase tracking-wider opacity-70">
                    {ms.category}
                  </span>
                  <span className="font-mono text-[11px] font-bold" style={{ color: 'var(--fh-primary)' }}>
                    {ms.date.slice(5)}
                  </span>
                </div>
                <p className="mt-1 font-bold leading-snug">{ms.title}</p>
                <button
                  type="button"
                  onClick={() =>
                    buildIcsAndDownload(
                      ms.title,
                      ms.date,
                      `${ms.category} — Frontier Fieldhouse`,
                      ms.location || 'Frontier District'
                    )
                  }
                  className="mt-2 self-start text-[11px] font-bold hover:underline"
                  style={{ color: 'var(--fh-primary)' }}
                >
                  + Calendar (.ics)
                </button>
              </div>
            ))}
          </div>
        )}
      </div>
    </header>
  );
};
