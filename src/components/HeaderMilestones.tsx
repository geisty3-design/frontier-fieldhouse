import React, { useEffect, useRef, useState } from 'react';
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
  SlidersHorizontal,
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
  unsyncedMyScoutingCount?: number;
  onOpenMyScoutingQueue?: () => void;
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
  onOpenCommandPalette,
  onOpenRedLantern,
  onOpenSettings,
  unsyncedMyScoutingCount = 0,
  onOpenMyScoutingQueue,
  isOnline,
  cloudSyncedUserEmail,
}) => {
  const [quickToolsOpen, setQuickToolsOpen] = useState(false);
  const toolsRef = useRef<HTMLDivElement | null>(null);
  const activeProfile = resolveActiveProfile(profileOverride);

  useEffect(() => {
    if (!quickToolsOpen) return;
    const onDoc = (e: MouseEvent) => {
      if (toolsRef.current && !toolsRef.current.contains(e.target as Node)) {
        setQuickToolsOpen(false);
      }
    };
    document.addEventListener('mousedown', onDoc);
    return () => document.removeEventListener('mousedown', onDoc);
  }, [quickToolsOpen]);

  const themeIcon =
    themeMode === 'pine' ? (
      <Moon className="h-4 w-4" />
    ) : themeMode === 'campfire' ? (
      <Flame className="h-4 w-4 text-amber-400" />
    ) : (
      <Sun className="h-4 w-4" />
    );

  const themeLabel =
    themeMode === 'pine' ? 'Pine Slate' : themeMode === 'campfire' ? 'Campfire Tent' : 'Daylight Trail';

  return (
    <header
      className="sticky top-0 z-30 backdrop-blur-xl transition-colors"
      style={{
        backgroundColor: 'color-mix(in srgb, var(--fh-canvas) 88%, transparent)',
        borderBottom: '1px solid var(--fh-outline)',
      }}
    >
      <div className="mx-auto max-w-6xl px-5 sm:px-8 py-3.5">
        <div className="flex items-center justify-between gap-4">
          {/* Mobile Brand (Hidden on Desktop where Left Rail shows brand) */}
          <div className="flex items-center gap-3 min-w-0 lg:hidden">
            <div
              className="flex h-10 w-10 shrink-0 items-center justify-center rounded-2xl"
              style={{
                backgroundColor: 'var(--fh-surface-high)',
                color: 'var(--fh-primary)',
              }}
            >
              <Compass className="h-5 w-5" />
            </div>
            <div className="min-w-0">
              <div className="flex items-center gap-2">
                <h1 className="truncate text-base font-extrabold tracking-tight">
                  Frontier Fieldhouse
                </h1>
                {!isOnline ? (
                  <WifiOff className="h-3.5 w-3.5 text-amber-300 shrink-0" />
                ) : cloudSyncedUserEmail ? (
                  <Cloud className="h-3.5 w-3.5 text-emerald-400 shrink-0" />
                ) : null}
              </div>
              <p className="truncate text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
                {activeProfile.name} · #{activeProfile.bsaId}
              </p>
            </div>
          </div>

          {/* Desktop Omnibox Search Trigger */}
          {onOpenCommandPalette && (
            <button
              type="button"
              onClick={onOpenCommandPalette}
              className="hidden lg:flex items-center justify-between gap-6 rounded-full px-4.5 py-2.5 text-xs w-84 transition"
              style={{
                backgroundColor: 'var(--fh-surface)',
                color: 'var(--fh-ink-muted)',
                border: '1px solid var(--fh-outline)',
              }}
            >
              <span className="inline-flex items-center gap-2.5">
                <Search className="h-3.5 w-3.5" />
                Jump to unit, 2027 rule, timer...
              </span>
              <kbd className="rounded-md px-2 py-0.5 font-mono text-[10px] bg-black/20">
                ⌘K
              </kbd>
            </button>
          )}

          {/* Desktop Focus Lens Switcher */}
          {onSelectFocusLens && (
            <div
              className="hidden md:flex items-center gap-1 rounded-full p-1"
              style={{ backgroundColor: 'var(--fh-surface)' }}
            >
              {FOCUS_LENSES.map((lens) => (
                <button
                  key={lens.id}
                  type="button"
                  onClick={() => onSelectFocusLens(lens.id)}
                  className={`rounded-full px-3.5 py-1.5 text-xs font-bold transition ${
                    focusLens === lens.id ? 'fh-btn-primary' : 'opacity-70 hover:opacity-100'
                  }`}
                >
                  {lens.label}
                </button>
              ))}
            </div>
          )}

          {/* Right Action Cluster — Spacious gap-2.5 on mobile & desktop */}
          <div className="flex items-center gap-2.5 shrink-0">
            {onOpenMyScoutingQueue && unsyncedMyScoutingCount > 0 && (
              <button
                type="button"
                onClick={() => {
                  triggerHaptic(8);
                  onOpenMyScoutingQueue();
                }}
                title="Open Unsynced my.scouting Contact Paste Queue"
                className="inline-flex h-10 items-center gap-1.5 rounded-full border border-amber-400/50 bg-amber-500/20 px-3 text-xs font-extrabold text-amber-200 hover:bg-amber-500/30 transition"
              >
                <span>my.scouting</span>
                <span className="rounded-full bg-amber-400 px-1.5 py-0.5 font-mono text-[10px] font-black text-slate-950">
                  {unsyncedMyScoutingCount}
                </span>
              </button>
            )}

            {onOpenCommandPalette && (
              <button
                type="button"
                onClick={onOpenCommandPalette}
                aria-label="Quick search"
                className="fh-btn-tonal inline-flex lg:hidden h-10 w-10 items-center justify-center"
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
              className="fh-btn-primary hidden sm:inline-flex h-10 items-center gap-1.5 px-4 text-xs"
            >
              <Plus className="h-3.5 w-3.5 stroke-[2.5]" />
              <span>Log Visit</span>
            </button>

            {/* Desktop Secondary Icons (>=640px) */}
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
                className={`hidden sm:inline-flex h-10 w-10 items-center justify-center rounded-full transition ${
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
                className="fh-btn-tonal hidden sm:inline-flex h-10 w-10 items-center justify-center text-red-400"
              >
                <SunDim className="h-4 w-4" />
              </button>
            )}

            <button
              id="header-theme-mode-btn"
              type="button"
              onClick={onCycleThemeMode}
              aria-label="Cycle lighting mode"
              className="fh-btn-tonal hidden sm:inline-flex h-10 w-10 items-center justify-center"
            >
              {themeIcon}
            </button>

            {/* Mobile Quick Field Controls Popover (<640px) — keeps header airy & uncrowded */}
            <div ref={toolsRef} className="relative sm:hidden">
              <button
                type="button"
                onClick={() => {
                  triggerHaptic(6);
                  setQuickToolsOpen((v) => !v);
                }}
                aria-label="Field tools and lighting"
                className={`inline-flex h-10 w-10 items-center justify-center rounded-full transition ${
                  privacyBlurMode || focusLens !== 'all'
                    ? 'bg-amber-500/25 text-amber-300 ring-1 ring-amber-400'
                    : 'fh-btn-tonal'
                }`}
              >
                <SlidersHorizontal className="h-4 w-4" />
              </button>

              {quickToolsOpen && (
                <div
                  className="absolute right-0 top-12 z-50 w-64 rounded-3xl p-4 shadow-2xl space-y-3"
                  style={{
                    backgroundColor: 'var(--fh-surface-high)',
                    border: '1px solid var(--fh-outline)',
                  }}
                >
                  {onSelectFocusLens && (
                    <div className="space-y-1.5">
                      <span className="block text-[10px] font-extrabold uppercase tracking-wider opacity-65">
                        Role Focus Lens
                      </span>
                      <div className="grid grid-cols-2 gap-1.5">
                        {FOCUS_LENSES.map((lens) => (
                          <button
                            key={lens.id}
                            type="button"
                            onClick={() => {
                              onSelectFocusLens(lens.id);
                              setQuickToolsOpen(false);
                            }}
                            className={`rounded-full px-3 py-1.5 text-xs font-bold ${
                              focusLens === lens.id ? 'fh-btn-primary' : 'fh-btn-tonal opacity-80'
                            }`}
                          >
                            {lens.label}
                          </button>
                        ))}
                      </div>
                    </div>
                  )}

                  <div className="space-y-1.5 pt-1 border-t border-white/10">
                    {onTogglePrivacyBlur && (
                      <button
                        type="button"
                        onClick={() => {
                          onTogglePrivacyBlur();
                          setQuickToolsOpen(false);
                        }}
                        className="flex w-full items-center justify-between rounded-2xl px-3 py-2.5 text-xs font-bold hover:bg-black/15"
                      >
                        <span className="inline-flex items-center gap-2">
                          {privacyBlurMode ? <EyeOff className="h-4 w-4 text-amber-300" /> : <Eye className="h-4 w-4" />}
                          Privacy Shield
                        </span>
                        <span className="font-mono text-[10px] opacity-75">{privacyBlurMode ? 'ON' : 'OFF'}</span>
                      </button>
                    )}

                    {onOpenRedLantern && (
                      <button
                        type="button"
                        onClick={() => {
                          setQuickToolsOpen(false);
                          onOpenRedLantern();
                        }}
                        className="flex w-full items-center gap-2 rounded-2xl px-3 py-2.5 text-xs font-bold text-rose-300 hover:bg-black/15"
                      >
                        <SunDim className="h-4 w-4" />
                        Tent Red Map Lantern
                      </button>
                    )}

                    <button
                      type="button"
                      onClick={() => {
                        onCycleThemeMode();
                        setQuickToolsOpen(false);
                      }}
                      className="flex w-full items-center justify-between rounded-2xl px-3 py-2.5 text-xs font-bold hover:bg-black/15"
                    >
                      <span className="inline-flex items-center gap-2">
                        {themeIcon}
                        Lighting Theme
                      </span>
                      <span className="text-[11px] opacity-75">{themeLabel}</span>
                    </button>

                    <button
                      type="button"
                      onClick={() => {
                        onToggleFrontierOnly();
                        setQuickToolsOpen(false);
                      }}
                      className="flex w-full items-center justify-between rounded-2xl px-3 py-2.5 text-xs font-bold hover:bg-black/15"
                    >
                      <span className="inline-flex items-center gap-2">
                        <Filter className="h-4 w-4" />
                        District Scope
                      </span>
                      <span className="text-[11px] opacity-75">{frontierOnly ? 'Frontier' : 'Council'}</span>
                    </button>
                  </div>
                </div>
              )}
            </div>

            <button
              id="header-settings-btn"
              type="button"
              onClick={onOpenSettings}
              aria-label="Open Settings"
              className="fh-btn-tonal inline-flex lg:hidden h-10 w-10 items-center justify-center"
            >
              <Settings className="h-4 w-4" />
            </button>
          </div>
        </div>
      </div>
    </header>
  );
};

/* Scroll-Away Inline Milestone & Tonight Radar Strip (manual entry only — zero auto-seeded dates) */
export const MilestoneAndTonightStrip: React.FC<{
  milestones: DistrictMilestone[];
  units?: FrontierUnit[];
  frontierOnly: boolean;
  onToggleFrontierOnly: () => void;
  onOpenUnitContact?: (unitId: string) => void;
  onOpenIcsImport?: () => void;
  onAddMilestone?: (ms: DistrictMilestone) => void;
  onDeleteMilestone?: (id: string) => void;
}> = ({
  milestones,
  units = [],
  frontierOnly,
  onToggleFrontierOnly,
  onOpenUnitContact,
  onOpenIcsImport,
  onAddMilestone,
  onDeleteMilestone,
}) => {
  const [expanded, setExpanded] = useState(false);
  const [addingOpen, setAddingOpen] = useState(false);
  const [draftTitle, setDraftTitle] = useState('');
  const [draftDate, setDraftDate] = useState(() => new Date().toISOString().slice(0, 10));
  const [draftCategory, setDraftCategory] = useState<DistrictMilestone['category']>('Commissioner');
  const [draftFrontier, setDraftFrontier] = useState(true);

  const todayDow = new Date().getDay();
  const tonightUnits = units.filter((u) => inferMeetingDayIndex(u.meetingNight) === todayDow);

  const allFiltered = milestones
    .filter((m) => !frontierOnly || m.isFrontier)
    .map((m) => ({ ...m, daysUntil: getDaysUntil(m.date) }))
    .sort((a, b) => a.daysUntil - b.daysUntil);

  const in14 = allFiltered.filter((m) => m.daysUntil >= -1 && m.daysUntil <= 14);
  const upcomingFallback = allFiltered.filter((m) => m.daysUntil >= 0).slice(0, 6);
  const displayList = in14.length > 0 ? in14 : upcomingFallback;
  const nextUp = displayList[0];

  const handleSaveManual = (e: React.FormEvent) => {
    e.preventDefault();
    if (!draftTitle.trim() || !draftDate || !onAddMilestone) return;
    onAddMilestone({
      id: `ms-user-${Date.now()}`,
      title: draftTitle.trim(),
      date: draftDate,
      category: draftCategory,
      isFrontier: draftFrontier,
      location: draftFrontier ? 'Frontier District' : 'Hawk Mountain Council',
    });
    setDraftTitle('');
    setAddingOpen(false);
    setExpanded(true);
  };

  return (
    <div className="space-y-3">
      <div className="flex flex-wrap items-center justify-between gap-3 text-xs">
        {tonightUnits.length > 0 && (
          <div className="flex items-center gap-2.5 rounded-full bg-emerald-500/15 px-4 py-2 border border-emerald-400/20">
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
              className="inline-flex items-center gap-1 font-extrabold text-emerald-200 hover:underline"
            >
              <Navigation className="h-3.5 w-3.5" />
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
        )}

        <div
          className="flex flex-1 items-center justify-between gap-2.5 rounded-full px-4 py-2.5"
          style={{
            backgroundColor: 'var(--fh-surface-low)',
            border: '1px solid var(--fh-outline)',
          }}
        >
          <button
            type="button"
            onClick={() => setExpanded((p) => !p)}
            className="flex min-w-0 flex-1 items-center gap-2.5 text-left"
          >
            <Calendar className="h-4 w-4 shrink-0" style={{ color: 'var(--fh-primary)' }} />
            <span className="truncate font-semibold">
              {nextUp ? (
                <>
                  <strong style={{ color: 'var(--fh-primary)' }}>
                    {nextUp.daysUntil <= 0 ? 'Today' : `In ${nextUp.daysUntil}d`}:
                  </strong>{' '}
                  {nextUp.title}
                </>
              ) : (
                `My Schedule (${allFiltered.length} — Add Manually)`
              )}
            </span>
            {expanded ? (
              <ChevronUp className="h-4 w-4 shrink-0 opacity-65" />
            ) : (
              <ChevronDown className="h-4 w-4 shrink-0 opacity-65" />
            )}
          </button>

          <div className="flex items-center gap-1.5 shrink-0">
            {onAddMilestone && (
              <button
                type="button"
                onClick={() => {
                  triggerHaptic(6);
                  setAddingOpen((v) => !v);
                }}
                className="inline-flex items-center gap-1 rounded-full px-2.5 py-1 text-[11px] font-extrabold fh-btn-primary"
              >
                <Plus className="h-3 w-3" />
                Event
              </button>
            )}
            {onOpenIcsImport && (
              <button
                type="button"
                onClick={() => {
                  triggerHaptic(6);
                  onOpenIcsImport();
                }}
                title="Import .ics file manually"
                className="inline-flex items-center gap-1 rounded-full px-2.5 py-1 text-[11px] font-bold fh-btn-tonal"
              >
                .ics
              </button>
            )}
            <button
              type="button"
              onClick={onToggleFrontierOnly}
              className="inline-flex items-center gap-1.5 rounded-full px-3 py-1 text-[11px] font-bold fh-btn-tonal"
            >
              <Filter className="h-3 w-3" />
              {frontierOnly ? 'Frontier Only' : 'All Council'}
            </button>
          </div>
        </div>
      </div>

      {addingOpen && onAddMilestone && (
        <form
          onSubmit={handleSaveManual}
          className="fieldhouse-subcard p-4 flex flex-wrap items-end gap-3 text-xs"
        >
          <label className="flex-1 min-w-[180px] space-y-1">
            <span className="block text-[10px] font-extrabold uppercase opacity-70">Event Title</span>
            <input
              type="text"
              required
              value={draftTitle}
              onChange={(e) => setDraftTitle(e.target.value)}
              placeholder="e.g. Pack 358 Visit or Troop 377 Campout"
              className="fieldhouse-input px-3 py-2 text-xs"
            />
          </label>
          <label className="w-36 space-y-1">
            <span className="block text-[10px] font-extrabold uppercase opacity-70">Date</span>
            <input
              type="date"
              required
              value={draftDate}
              onChange={(e) => setDraftDate(e.target.value)}
              className="fieldhouse-input px-3 py-2 text-xs"
            />
          </label>
          <label className="w-36 space-y-1">
            <span className="block text-[10px] font-extrabold uppercase opacity-70">Role</span>
            <select
              value={draftCategory}
              onChange={(e) => setDraftCategory(e.target.value as DistrictMilestone['category'])}
              className="fieldhouse-input px-3 py-2 text-xs"
            >
              <option value="Commissioner">Commissioner</option>
              <option value="Roundtable">Roundtable</option>
              <option value="Troop 377">Troop 377</option>
              <option value="2027 Policy">2027 Policy</option>
              <option value="Council">Council</option>
            </select>
          </label>
          <button
            type="button"
            onClick={() => setDraftFrontier((v) => !v)}
            className="fh-btn-tonal h-9 px-3 text-xs font-bold"
          >
            {draftFrontier ? 'Frontier' : 'Council-Wide'}
          </button>
          <button type="submit" className="fh-btn-primary h-9 px-4 text-xs font-extrabold">
            Save
          </button>
        </form>
      )}

      {expanded && (
        <div className="flex gap-3.5 overflow-x-auto no-scrollbar pb-1">
          {allFiltered.length === 0 ? (
            <div className="fieldhouse-subcard w-full p-4 text-xs opacity-75">
              No events scheduled yet — tap <strong>+ Event</strong> above to add your own dates manually.
            </div>
          ) : (
            allFiltered.map((ms) => (
              <div
                key={ms.id}
                className="fieldhouse-subcard flex min-w-[240px] max-w-[280px] shrink-0 flex-col justify-between p-4 text-xs"
              >
                <div className="flex items-center justify-between gap-2">
                  <span className="text-[10px] font-extrabold uppercase tracking-wider opacity-70">
                    {ms.category}
                  </span>
                  <div className="flex items-center gap-2">
                    <span className="font-mono text-[11px] font-bold" style={{ color: 'var(--fh-primary)' }}>
                      {ms.date}
                    </span>
                    {onDeleteMilestone && (
                      <button
                        type="button"
                        onClick={() => onDeleteMilestone(ms.id)}
                        title="Remove event"
                        className="rounded-full px-1.5 py-0.5 text-[10px] font-extrabold text-rose-300 hover:bg-rose-500/20"
                      >
                        ✕
                      </button>
                    )}
                  </div>
                </div>
                <p className="mt-1.5 font-bold leading-snug">{ms.title}</p>
              </div>
            ))
          )}
        </div>
      )}
    </div>
  );
};
