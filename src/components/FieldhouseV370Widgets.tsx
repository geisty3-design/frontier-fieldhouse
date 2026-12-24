import React, { useEffect, useMemo, useState } from 'react';
import {
  AlertTriangle,
  CalendarPlus,
  Car,
  Check,
  CheckCircle2,
  ChevronDown,
  ChevronUp,
  ClipboardCopy,
  Clock,
  Download,
  ExternalLink,
  FileText,
  Layers,
  MapPin,
  Maximize2,
  Minimize2,
  Minus,
  Navigation,
  Pause,
  Play,
  Plus,
  RotateCcw,
  ShieldCheck,
  Snowflake,
  Star,
  ThermometerSnowflake,
  Trash2,
  Users,
} from 'lucide-react';
import {
  DistrictActivityCard,
  DistrictMilestone,
  FieldOpsV370State,
  FrontierUnit,
  StationJudgeState,
  TabId,
  TroopCollaborator,
  UnitContactEntry,
  UnitCutoverChecks,
  VehicleLeg,
} from '../types';
import { TROOP_377_COLLABORATORS } from '../seedData';
import { buildGoogleMapsSearchUrl } from '../utils/coachingAndSchedule';
import { DEFAULT_STATION_JUDGE } from '../utils/v220DefaultsAndHelpers';
import { computeOverallDistrictStandings } from '../utils/workspaceMergeAndClean';
import {
  build2027ServicePlanSummaryText,
  buildAndyAbbyCalendarSyncNote,
  buildFeb8ShiftRosterText,
  buildKey3CutoverCheckInText,
  buildMultiStationMayorCsv,
  buildMultiStationMayorPrintableText,
  buildWinterDriverManifestText,
  compute2027AnnualServiceGrid,
  computePortfolioCutoverProgress,
  countUnitCutoverCompleted,
  cycleShiftStatus,
  evaluateColdExposureProtocol,
  evaluateDriverManifestSafety,
  getUnitCutoverChecks,
  MONTH_SHORT_LABELS,
  OKPIK_WINTER_CHECKLIST_ITEMS,
  PINNABLE_V370_TOOLS,
  resolveFieldOpsV370,
  toggleIdInList,
  toActivityCardFromVerifiedListing,
  toMilestoneFromVerifiedListing,
  VERIFIED_FRONTIER_2027_DIRECTORY,
} from '../utils/v370FieldSuite';
import { buildIcsAndDownload, getDaysUntil, triggerHaptic } from './HeaderMilestones';
import { QrSheetPayload } from './QrAndReportModal';

// ============================================================================
// GLOBAL FIELD DENSITY SWITCHER & PINNED QUICK-JUMP BAR
// ============================================================================

interface FieldDensityAndPinnedBarProps {
  v370?: FieldOpsV370State;
  activeTab: TabId;
  onUpdateV370: (updated: FieldOpsV370State) => void;
  onJumpToPinnedTool: (tab: TabId, cardId: string) => void;
}

export const FieldDensityAndPinnedBar: React.FC<FieldDensityAndPinnedBarProps> = ({
  v370,
  activeTab,
  onUpdateV370,
  onJumpToPinnedTool,
}) => {
  const ops = resolveFieldOpsV370(v370);
  const isCompact = ops.viewDensity === 'compact';
  const pinnedTools = PINNABLE_V370_TOOLS.filter((t) => ops.pinnedCardIds.includes(t.id));

  return (
    <div
      className="fieldhouse-card px-3.5 py-2.5 flex flex-wrap items-center justify-between gap-2.5"
      aria-label="Field Density and Pinned Quick Jump Bar"
    >
      <div className="flex items-center gap-1.5 overflow-x-auto max-w-full py-0.5">
        <span
          className="inline-flex items-center gap-1 text-[10px] font-extrabold uppercase tracking-wider shrink-0 pr-1"
          style={{ color: 'var(--fh-primary)' }}
        >
          <Star className="h-3 w-3 fill-current" />
          Pinned
        </span>
        {pinnedTools.length === 0 ? (
          <span className="text-[11px] opacity-65">
            Tap ★ on any v3.7 card to pin one-thumb shortcuts here
          </span>
        ) : (
          pinnedTools.map((tool) => {
            const isHere = activeTab === tool.tab;
            return (
              <button
                key={tool.id}
                type="button"
                onClick={() => {
                  triggerHaptic(8);
                  onJumpToPinnedTool(tool.tab, tool.id);
                }}
                className={`inline-flex items-center gap-1.5 rounded-full px-3 py-1 text-[11px] font-bold transition shrink-0 ${
                  isHere ? 'fh-btn-primary' : 'fh-btn-tonal'
                }`}
              >
                <span>{tool.title}</span>
                <span className="rounded-full bg-black/20 px-1.5 py-0.2 text-[9px] font-mono">
                  {tool.badge}
                </span>
              </button>
            );
          })
        )}
      </div>

      <button
        type="button"
        onClick={() => {
          triggerHaptic(8);
          onUpdateV370({
            ...ops,
            viewDensity: isCompact ? 'full' : 'compact',
          });
        }}
        className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 text-[11px] font-extrabold shrink-0"
        title="Switch between Compact Field View and Full Detail View"
      >
        {isCompact ? (
          <>
            <Maximize2 className="h-3.5 w-3.5 text-amber-300" />
            <span>Compact Field · Tap for Full</span>
          </>
        ) : (
          <>
            <Minimize2 className="h-3.5 w-3.5" />
            <span>Full View · Tap for Compact</span>
          </>
        )}
      </button>
    </div>
  );
};

interface CardHeaderShellProps {
  cardId: string;
  eyebrow: string;
  title: string;
  badgeText?: string;
  badgeTone?: 'amber' | 'emerald' | 'rose' | 'neutral';
  icon?: React.ReactNode;
  v370?: FieldOpsV370State;
  onUpdateV370: (updated: FieldOpsV370State) => void;
  rightSlot?: React.ReactNode;
}

const CardHeaderShell: React.FC<CardHeaderShellProps> = ({
  cardId,
  eyebrow,
  title,
  badgeText,
  badgeTone = 'neutral',
  icon,
  v370,
  onUpdateV370,
  rightSlot,
}) => {
  const ops = resolveFieldOpsV370(v370);
  const isPinned = ops.pinnedCardIds.includes(cardId);
  const isCollapsed = ops.collapsedCardIds.includes(cardId);

  const badgeClass =
    badgeTone === 'emerald'
      ? 'bg-emerald-500/20 text-emerald-300 border-emerald-400/30'
      : badgeTone === 'rose'
        ? 'bg-rose-500/20 text-rose-300 border-rose-400/30'
        : badgeTone === 'amber'
          ? 'bg-amber-500/20 text-amber-300 border-amber-400/30'
          : 'bg-white/5 text-slate-200 border-white/10';

  return (
    <div className="flex flex-wrap items-start justify-between gap-3">
      <div className="min-w-0 flex-1">
        <div className="flex flex-wrap items-center gap-2">
          <span
            className="inline-flex items-center gap-1 text-[10px] font-extrabold uppercase tracking-wider"
            style={{ color: 'var(--fh-primary)' }}
          >
            {icon}
            {eyebrow}
          </span>
          {badgeText && (
            <span
              className={`inline-flex items-center rounded-full border px-2 py-0.5 text-[10px] font-extrabold ${badgeClass}`}
            >
              {badgeText}
            </span>
          )}
        </div>
        <h3 className="mt-0.5 text-base sm:text-lg font-extrabold tracking-tight">{title}</h3>
      </div>

      <div className="flex items-center gap-1.5 shrink-0">
        {rightSlot}
        <button
          type="button"
          onClick={() => {
            triggerHaptic(6);
            onUpdateV370({
              ...ops,
              pinnedCardIds: toggleIdInList(ops.pinnedCardIds, cardId),
            });
          }}
          aria-label={isPinned ? 'Unpin card' : 'Pin card to top shortcut bar'}
          title={isPinned ? 'Unpin from top bar' : 'Pin to top bar'}
          className={`inline-flex h-8 w-8 items-center justify-center rounded-full transition ${
            isPinned
              ? 'bg-amber-500/25 text-amber-300 ring-1 ring-amber-400/60'
              : 'fh-btn-tonal opacity-75 hover:opacity-100'
          }`}
        >
          <Star className={`h-3.5 w-3.5 ${isPinned ? 'fill-current' : ''}`} />
        </button>
        <button
          type="button"
          onClick={() => {
            triggerHaptic(6);
            onUpdateV370({
              ...ops,
              collapsedCardIds: toggleIdInList(ops.collapsedCardIds, cardId),
            });
          }}
          aria-label={isCollapsed ? 'Expand card' : 'Collapse card'}
          title={isCollapsed ? 'Expand card' : 'Collapse card'}
          className="fh-btn-tonal inline-flex h-8 w-8 items-center justify-center rounded-full"
        >
          {isCollapsed ? <ChevronDown className="h-4 w-4" /> : <ChevronUp className="h-4 w-4" />}
        </button>
      </div>
    </div>
  );
};

// ============================================================================
// 1. JAN 1, 2027 CUTOVER READINESS & DEC 31 GRACE-PERIOD FINAL TRIAGE
// ============================================================================

interface Jan2027CutoverTriageCardProps {
  units: FrontierUnit[];
  commissionerName?: string;
  v370?: FieldOpsV370State;
  onUpdateV370: (updated: FieldOpsV370State) => void;
  onToast: (msg: string) => void;
}

const CUTOVER_STEPS: { key: keyof UnitCutoverChecks; shortLabel: string }[] = [
  { key: 'graceRosterCleared', shortLabel: 'Dec 31 Grace Cleared' },
  { key: 'key3YptVerified', shortLabel: 'Key-3 SAFEguarding' },
  { key: 'gtss2027Shared', shortLabel: 'Early 2027 GTSS' },
  { key: 'gtaGrandfatheringBriefed', shortLabel: 'GTA 7.0.4.3 / Renewal' },
];

export const Jan2027CutoverTriageCard: React.FC<Jan2027CutoverTriageCardProps> = ({
  units,
  commissionerName = 'Chad Geist',
  v370,
  onUpdateV370,
  onToast,
}) => {
  const ops = resolveFieldOpsV370(v370);
  const isCollapsed = ops.collapsedCardIds.includes('v370-cutover');
  const daysToGraceEnd = getDaysUntil('2026-12-31');
  const progress = useMemo(
    () => computePortfolioCutoverProgress(units, ops),
    [units, ops]
  );

  const toggleUnitStep = (unitId: string, stepKey: keyof UnitCutoverChecks) => {
    triggerHaptic(6);
    const current = getUnitCutoverChecks(ops, unitId);
    onUpdateV370({
      ...ops,
      cutoverChecksByUnit: {
        ...ops.cutoverChecksByUnit,
        [unitId]: {
          ...current,
          [stepKey]: !current[stepKey],
        },
      },
    });
  };

  const countdownLabel =
    daysToGraceEnd > 0
      ? `${daysToGraceEnd}d to Dec 31 Grace Sunset`
      : daysToGraceEnd === 0
        ? 'TODAY: Dec 31 Grace Sunset'
        : '2027 Rules Active (No Grace Period)';

  return (
    <section id="v370-cutover" className="fieldhouse-card p-5 space-y-4">
      <CardHeaderShell
        cardId="v370-cutover"
        eyebrow="Jan 1, 2027 Cutover Triage"
        title="6-Unit Grace Sunset & 2027 Policy Readiness"
        badgeText={`${progress.unitsFullyReady}/${units.length} Ready · ${countdownLabel}`}
        badgeTone={progress.unitsFullyReady === units.length ? 'emerald' : 'amber'}
        icon={<ShieldCheck className="h-3.5 w-3.5" />}
        v370={ops}
        onUpdateV370={onUpdateV370}
      />

      {!isCollapsed && (
        <>
          <div className="space-y-1.5">
            <div className="flex items-center justify-between text-xs">
              <span style={{ color: 'var(--fh-ink-muted)' }}>
                Active paid registration required Jan 1, 2027 · Overnight female 21+ scope · E-scooter ban · GTA 7.0.4.3
              </span>
              <strong className="font-mono">
                {progress.completedSteps}/{progress.totalSteps}
              </strong>
            </div>
            <div className="h-2 w-full overflow-hidden rounded-full bg-black/30">
              <div
                className="h-full rounded-full transition-all bg-amber-500"
                style={{
                  width: `${Math.min(
                    100,
                    Math.round((progress.completedSteps / progress.totalSteps) * 100)
                  )}%`,
                }}
              />
            </div>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
            {units.map((unit) => {
              const checks = getUnitCutoverChecks(ops, unit.id);
              const doneCount = countUnitCutoverCompleted(checks);
              return (
                <div key={unit.id} className="fieldhouse-subcard p-3.5 space-y-2.5">
                  <div className="flex items-center justify-between gap-2">
                    <div className="flex items-center gap-2 min-w-0">
                      <span className="font-extrabold text-sm truncate">{unit.name}</span>
                      <span
                        className={`rounded-full px-2 py-0.5 font-mono text-[10px] font-bold ${
                          doneCount === 4
                            ? 'bg-emerald-500/20 text-emerald-300'
                            : 'bg-amber-500/15 text-amber-300'
                        }`}
                      >
                        {doneCount}/4
                      </span>
                    </div>
                    <button
                      type="button"
                      onClick={async () => {
                        triggerHaptic(8);
                        const txt = buildKey3CutoverCheckInText(unit, commissionerName);
                        await navigator.clipboard?.writeText(txt);
                        onToast(`Copied 2027 check-in note for ${unit.name}`);
                      }}
                      className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1 text-[11px] font-bold shrink-0"
                    >
                      <ClipboardCopy className="h-3 w-3" />
                      <span>Copy Check-In</span>
                    </button>
                  </div>

                  <div className="grid grid-cols-2 gap-1.5">
                    {CUTOVER_STEPS.map((step) => {
                      const checked = checks[step.key];
                      return (
                        <button
                          key={step.key}
                          type="button"
                          onClick={() => toggleUnitStep(unit.id, step.key)}
                          className={`flex items-center gap-1.5 rounded-xl px-2.5 py-1.5 text-left text-[11px] font-bold transition ${
                            checked
                              ? 'bg-emerald-500/20 text-emerald-200 ring-1 ring-emerald-400/40'
                              : 'bg-black/20 opacity-80 hover:opacity-100'
                          }`}
                        >
                          <span
                            className={`flex h-4 w-4 shrink-0 items-center justify-center rounded-full ${
                              checked ? 'bg-emerald-400 text-slate-950' : 'border border-white/30'
                            }`}
                          >
                            {checked && <Check className="h-2.5 w-2.5 stroke-[3]" />}
                          </span>
                          <span className="truncate">{step.shortLabel}</span>
                        </button>
                      );
                    })}
                  </div>
                </div>
              );
            })}
          </div>
        </>
      )}
    </section>
  );
};

// ============================================================================
// 2. 2027 COMMISSIONER ANNUAL SERVICE PLAN & ARROWHEAD PACING GRID
// ============================================================================

interface AnnualServicePlan2027GridCardProps {
  units: FrontierUnit[];
  contacts: UnitContactEntry[];
  v370?: FieldOpsV370State;
  onUpdateV370: (updated: FieldOpsV370State) => void;
  onOpenContactLogger: (unitTarget: string) => void;
  onToast: (msg: string) => void;
}

export const AnnualServicePlan2027GridCard: React.FC<AnnualServicePlan2027GridCardProps> = ({
  units,
  contacts,
  v370,
  onUpdateV370,
  onOpenContactLogger,
  onToast,
}) => {
  const ops = resolveFieldOpsV370(v370);
  const isCollapsed = ops.collapsedCardIds.includes('v370-pacing-2027');

  const grid = useMemo(
    () => compute2027AnnualServiceGrid(units, contacts, ops.plannedVisitMonths2027),
    [units, contacts, ops.plannedVisitMonths2027]
  );

  const togglePlannedMonth = (unitId: string, monthNum: number) => {
    triggerHaptic(6);
    const existing = ops.plannedVisitMonths2027[unitId] || [];
    const nextMonths = existing.includes(monthNum)
      ? existing.filter((m) => m !== monthNum)
      : [...existing, monthNum].sort((a, b) => a - b);

    onUpdateV370({
      ...ops,
      plannedVisitMonths2027: {
        ...ops.plannedVisitMonths2027,
        [unitId]: nextMonths,
      },
    });
  };

  return (
    <section id="v370-pacing-2027" className="fieldhouse-card p-5 space-y-4">
      <CardHeaderShell
        cardId="v370-pacing-2027"
        eyebrow="2027 Annual Service Plan"
        title="Month-by-Month 6-Unit Contact & Paired-Visit Pacing"
        badgeText={`${grid.unitsOnTrackFor5Plus}/${units.length} Paced ≥5 · ${grid.totalLogged2027} Logged`}
        badgeTone={grid.unitsOnTrackFor5Plus === units.length ? 'emerald' : 'amber'}
        icon={<Layers className="h-3.5 w-3.5" />}
        v370={ops}
        onUpdateV370={onUpdateV370}
        rightSlot={
          <button
            type="button"
            onClick={async () => {
              const txt = build2027ServicePlanSummaryText(
                units,
                contacts,
                ops.plannedVisitMonths2027
              );
              await navigator.clipboard?.writeText(txt);
              onToast('Copied 2027 Annual Service Plan');
            }}
            className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1.5 text-[11px] font-bold"
          >
            <ClipboardCopy className="h-3 w-3" />
            <span>Copy Plan</span>
          </button>
        }
      />

      {!isCollapsed && (
        <>
          <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
            <span style={{ color: 'var(--fh-ink-muted)' }}>
              Tap any month cell to toggle a planned 2027 target visit. Green cells reflect real logged 2027 visits.
            </span>
            <span className="font-mono text-[11px] text-amber-300">
              Paired 358/585 Co-Visits Logged: {grid.pairedVisitsLogged2027}
            </span>
          </div>

          <div className="overflow-x-auto">
            <table className="w-full min-w-[640px] text-left text-xs border-separate border-spacing-y-1.5">
              <thead>
                <tr className="text-[10px] uppercase opacity-70">
                  <th className="pr-2 font-extrabold">Unit</th>
                  {MONTH_SHORT_LABELS.map((m) => (
                    <th key={m} className="px-1 text-center font-bold">
                      {m}
                    </th>
                  ))}
                  <th className="pl-2 text-right font-extrabold">2027 Pace</th>
                </tr>
              </thead>
              <tbody>
                {grid.rows.map((row) => {
                  const pacedTotal = row.totalLogged2027 + row.totalPlannedRemaining;
                  return (
                    <tr key={row.unitId} className="fieldhouse-subcard">
                      <td className="py-2 pl-3 pr-2 rounded-l-xl font-extrabold whitespace-nowrap">
                        <div className="flex items-center gap-1.5">
                          <span>{row.unitName}</span>
                          {row.pairedGroup && (
                            <button
                              type="button"
                              onClick={() => onOpenContactLogger(`paired-${row.pairedGroup}`)}
                              className="rounded bg-amber-500/20 px-1.5 py-0.5 text-[9px] font-mono text-amber-300"
                              title={`Log paired Pack + Troop ${row.pairedGroup} visit`}
                            >
                              {row.pairedGroup} Pair
                            </button>
                          )}
                        </div>
                      </td>
                      {MONTH_SHORT_LABELS.map((label, idx) => {
                        const monthNum = idx + 1;
                        const loggedCount = row.loggedByMonth[monthNum] || 0;
                        const isPlanned = row.plannedMonths.includes(monthNum);
                        return (
                          <td key={label} className="px-0.5 py-1.5 text-center">
                            <button
                              type="button"
                              onClick={() => togglePlannedMonth(row.unitId, monthNum)}
                              aria-label={`${row.unitName} ${label} 2027`}
                              className={`mx-auto flex h-7 w-7 items-center justify-center rounded-lg font-mono text-[11px] font-extrabold transition ${
                                loggedCount > 0
                                  ? 'bg-emerald-500/30 text-emerald-200 ring-1 ring-emerald-400'
                                  : isPlanned
                                    ? 'bg-amber-500/20 text-amber-300 ring-1 ring-amber-400/50'
                                    : 'bg-black/20 opacity-45 hover:opacity-90'
                              }`}
                            >
                              {loggedCount > 0 ? loggedCount : isPlanned ? '★' : '·'}
                            </button>
                          </td>
                        );
                      })}
                      <td className="py-2 pl-2 pr-3 rounded-r-xl text-right whitespace-nowrap font-mono">
                        <span
                          className={
                            pacedTotal >= row.targetContacts
                              ? 'text-emerald-300 font-extrabold'
                              : 'text-amber-300 font-extrabold'
                          }
                        >
                          {row.totalLogged2027}/{row.targetContacts}
                        </span>
                        <span className="ml-1 text-[10px] opacity-70">
                          (+{row.totalPlannedRemaining}★)
                        </span>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </>
      )}
    </section>
  );
};

// ============================================================================
// 3. VERIFIED JAN–JUN 2027 FRONTIER DISTRICT OFFICIAL VENUES (MANUAL OPT-IN)
// ============================================================================

interface VerifiedFrontierVenuesDirectoryCardProps {
  existingMilestones?: DistrictMilestone[];
  v370?: FieldOpsV370State;
  onUpdateV370: (updated: FieldOpsV370State) => void;
  onAddMilestone?: (ms: DistrictMilestone) => void;
  onAddActivity: (card: DistrictActivityCard) => void;
  onToast: (msg: string) => void;
}

export const VerifiedFrontierVenuesDirectoryCard: React.FC<
  VerifiedFrontierVenuesDirectoryCardProps
> = ({
  existingMilestones = [],
  v370,
  onUpdateV370,
  onAddMilestone,
  onAddActivity,
  onToast,
}) => {
  const ops = resolveFieldOpsV370(v370);
  const isCollapsed = ops.collapsedCardIds.includes('v370-frontier-venues');
  const existingMilestoneIds = new Set(existingMilestones.map((m) => m.id));

  return (
    <section id="v370-frontier-venues" className="fieldhouse-card p-5 space-y-4">
      <CardHeaderShell
        cardId="v370-frontier-venues"
        eyebrow="Official HMC Calendar (BSA528 · Hosted by FR)"
        title="Verified 2027 Frontier District Venues & Quick-Load"
        badgeText="Manual Opt-In · Zero Auto-Calendar Writes"
        badgeTone="emerald"
        icon={<MapPin className="h-3.5 w-3.5" />}
        v370={ops}
        onUpdateV370={onUpdateV370}
        rightSlot={
          <button
            type="button"
            onClick={async () => {
              await navigator.clipboard?.writeText(buildAndyAbbyCalendarSyncNote());
              onToast('Copied Feb–Jun Black Pug series note for Andy & Abby');
            }}
            className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1.5 text-[11px] font-bold"
          >
            <ClipboardCopy className="h-3 w-3" />
            <span>Note for Andy/Abby</span>
          </button>
        }
      />

      {!isCollapsed && (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
          {VERIFIED_FRONTIER_2027_DIRECTORY.map((listing) => {
            const msId = `ms-verified-${listing.id}`;
            const alreadyInMilestones = existingMilestoneIds.has(msId);
            const isZoom = listing.fullAddress.toLowerCase().includes('zoom');

            return (
              <article key={listing.id} className="fieldhouse-subcard p-4 space-y-2.5">
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <span className="font-mono text-[11px] font-bold text-amber-300">
                      {listing.nextDateIso} · {listing.scheduleSummary}
                    </span>
                    <h4 className="text-sm font-extrabold">{listing.title}</h4>
                  </div>
                  <span
                    className={`shrink-0 rounded-full px-2 py-0.5 text-[9px] font-extrabold ${
                      listing.blackPugStatus.startsWith('Verified')
                        ? 'bg-emerald-500/20 text-emerald-300'
                        : 'bg-amber-500/20 text-amber-300'
                    }`}
                  >
                    {listing.blackPugStatus.startsWith('Verified')
                      ? 'HMC 528 Live'
                      : 'Jan Only on 528'}
                  </span>
                </div>

                <p className="text-xs font-bold">
                  {listing.venueName} ·{' '}
                  <span className="font-normal opacity-80">{listing.fullAddress}</span>
                </p>
                <p className="text-[11px] opacity-75">{listing.notes}</p>

                <div className="flex flex-wrap items-center gap-1.5 pt-1">
                  {!isZoom && (
                    <a
                      href={buildGoogleMapsSearchUrl(
                        `${listing.venueName}, ${listing.fullAddress}`
                      )}
                      target="_blank"
                      rel="noreferrer"
                      className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1 text-[11px] font-bold"
                    >
                      <Navigation className="h-3 w-3" />
                      <span>Maps</span>
                    </a>
                  )}

                  <button
                    type="button"
                    onClick={() => {
                      buildIcsAndDownload(
                        listing.title,
                        listing.nextDateIso,
                        `${listing.scheduleSummary}\n${listing.notes}`,
                        `${listing.venueName}, ${listing.fullAddress}`
                      );
                      onToast(`Downloaded .ics file for ${listing.title}`);
                    }}
                    className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1 text-[11px] font-bold"
                  >
                    <CalendarPlus className="h-3 w-3" />
                    <span>.ics File</span>
                  </button>

                  {onAddMilestone && (
                    <button
                      type="button"
                      disabled={alreadyInMilestones}
                      onClick={() => {
                        onAddMilestone(toMilestoneFromVerifiedListing(listing));
                      }}
                      className={`inline-flex items-center gap-1 rounded-full px-2.5 py-1 text-[11px] font-bold ${
                        alreadyInMilestones
                          ? 'bg-emerald-500/20 text-emerald-300 opacity-80'
                          : 'fh-btn-tonal'
                      }`}
                    >
                      {alreadyInMilestones ? (
                        <>
                          <Check className="h-3 w-3" />
                          <span>In Radar</span>
                        </>
                      ) : (
                        <>
                          <Plus className="h-3 w-3" />
                          <span>Add to Radar</span>
                        </>
                      )}
                    </button>
                  )}

                  <button
                    type="button"
                    onClick={() => {
                      onAddActivity(toActivityCardFromVerifiedListing(listing));
                      onToast(`Loaded "${listing.title}" into District Events board`);
                    }}
                    className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1 text-[11px] font-bold"
                  >
                    <ExternalLink className="h-3 w-3" />
                    <span>+ Event Board</span>
                  </button>
                </div>
              </article>
            );
          })}
        </div>
      )}
    </section>
  );
};

// ============================================================================
// 4. KLONDIKE DERBY WINTER FIELD-OPS PACK (NWS WIND-CHILL & MAYOR CSV/PRINT)
// ============================================================================

interface KlondikeWinterOpsAndMayorPackCardProps {
  stationJudge?: StationJudgeState;
  v370?: FieldOpsV370State;
  onUpdateV370: (updated: FieldOpsV370State) => void;
  onOpenQrSheet: (payload: QrSheetPayload) => void;
  onToast: (msg: string) => void;
}

export const KlondikeWinterOpsAndMayorPackCard: React.FC<
  KlondikeWinterOpsAndMayorPackCardProps
> = ({ stationJudge, v370, onUpdateV370, onOpenQrSheet, onToast }) => {
  const ops = resolveFieldOpsV370(v370);
  const isCollapsed = ops.collapsedCardIds.includes('v370-klondike-ops');
  const judge = stationJudge || DEFAULT_STATION_JUDGE;

  const coldEval = useMemo(
    () => evaluateColdExposureProtocol(ops.klondikeTempF, ops.klondikeWindMph),
    [ops.klondikeTempF, ops.klondikeWindMph]
  );

  const [warmupSeconds, setWarmupSeconds] = useState<number>(
    (ops.klondikeWarmupMinutes || 30) * 60
  );
  const [warmupRunning, setWarmupRunning] = useState<boolean>(false);

  useEffect(() => {
    if (!warmupRunning) return;
    const iv = setInterval(() => {
      setWarmupSeconds((prev) => {
        if (prev <= 1) {
          setWarmupRunning(false);
          triggerHaptic(50);
          onToast('Warming-tent rotation check due! Rotate judges & check Scout extremities.');
          return 0;
        }
        return prev - 1;
      });
    }, 1000);
    return () => clearInterval(iv);
  }, [warmupRunning, onToast]);

  const standings = useMemo(() => computeOverallDistrictStandings(judge), [judge]);
  const stationTotalCount = 1 + Object.keys(judge.multiStationScores || {}).length;

  const mm = String(Math.floor(warmupSeconds / 60)).padStart(2, '0');
  const ss = String(warmupSeconds % 60).padStart(2, '0');

  const tierTone: 'emerald' | 'amber' | 'rose' =
    coldEval.tier === 'safe' ? 'emerald' : coldEval.tier === 'extreme' ? 'rose' : 'amber';

  const handleDownloadMayorCsv = () => {
    const csv = buildMultiStationMayorCsv(judge);
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `frontier-klondike-mayor-standings-${new Date().toISOString().slice(0, 10)}.csv`;
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
    onToast('Downloaded Multi-Station Klondike Mayor CSV');
  };

  return (
    <section id="v370-klondike-ops" className="fieldhouse-card p-5 space-y-4">
      <CardHeaderShell
        cardId="v370-klondike-ops"
        eyebrow="Jan 16 HMSR Klondike Winter Ops"
        title="NWS Wind-Chill Protocol, Warming Clock & Mayor Aggregator"
        badgeText={`Feels Like ${coldEval.windChillF}°F · ${coldEval.badgeLabel}`}
        badgeTone={tierTone}
        icon={<ThermometerSnowflake className="h-3.5 w-3.5" />}
        v370={ops}
        onUpdateV370={onUpdateV370}
      />

      {!isCollapsed && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-4">
          {/* LEFT: NWS WIND-CHILL & WARMING-TENT ROTATION TIMER */}
          <div className="lg:col-span-7 fieldhouse-subcard p-4 space-y-3">
            <div className="grid grid-cols-2 gap-3">
              <div>
                <span className="block text-[11px] font-bold opacity-75">
                  Ambient Temp ({ops.klondikeTempF}°F)
                </span>
                <div className="mt-1 flex items-center gap-1.5">
                  <button
                    type="button"
                    onClick={() =>
                      onUpdateV370({ ...ops, klondikeTempF: ops.klondikeTempF - 2 })
                    }
                    className="fh-btn-tonal h-8 w-8 flex items-center justify-center"
                  >
                    <Minus className="h-3.5 w-3.5" />
                  </button>
                  <strong className="flex-1 text-center font-mono text-base">
                    {ops.klondikeTempF}°F
                  </strong>
                  <button
                    type="button"
                    onClick={() =>
                      onUpdateV370({ ...ops, klondikeTempF: ops.klondikeTempF + 2 })
                    }
                    className="fh-btn-tonal h-8 w-8 flex items-center justify-center"
                  >
                    <Plus className="h-3.5 w-3.5" />
                  </button>
                </div>
              </div>

              <div>
                <span className="block text-[11px] font-bold opacity-75">
                  Ridge Wind ({ops.klondikeWindMph} mph)
                </span>
                <div className="mt-1 flex items-center gap-1.5">
                  <button
                    type="button"
                    onClick={() =>
                      onUpdateV370({
                        ...ops,
                        klondikeWindMph: Math.max(0, ops.klondikeWindMph - 2),
                      })
                    }
                    className="fh-btn-tonal h-8 w-8 flex items-center justify-center"
                  >
                    <Minus className="h-3.5 w-3.5" />
                  </button>
                  <strong className="flex-1 text-center font-mono text-base">
                    {ops.klondikeWindMph} mph
                  </strong>
                  <button
                    type="button"
                    onClick={() =>
                      onUpdateV370({ ...ops, klondikeWindMph: ops.klondikeWindMph + 2 })
                    }
                    className="fh-btn-tonal h-8 w-8 flex items-center justify-center"
                  >
                    <Plus className="h-3.5 w-3.5" />
                  </button>
                </div>
              </div>
            </div>

            <div className="rounded-xl bg-black/25 p-3 text-xs space-y-1">
              <div className="flex items-center justify-between font-extrabold">
                <span className="inline-flex items-center gap-1.5">
                  <Snowflake className="h-3.5 w-3.5 text-sky-300" />
                  NWS Wind-Chill: {coldEval.windChillF}°F
                </span>
                <span className="font-mono text-amber-300">
                  Rec Cycle: {coldEval.recommendedRotationMinutes}m
                </span>
              </div>
              <p className="opacity-85">{coldEval.guidance}</p>
            </div>

            <div className="flex flex-wrap items-center justify-between gap-2 pt-1">
              <div className="flex items-center gap-2">
                <Clock className="h-4 w-4 text-amber-300" />
                <span className="font-mono text-xl font-extrabold tabular-nums">
                  {mm}:{ss}
                </span>
                <button
                  type="button"
                  onClick={() => {
                    const recMin = coldEval.recommendedRotationMinutes;
                    onUpdateV370({ ...ops, klondikeWarmupMinutes: recMin });
                    setWarmupRunning(false);
                    setWarmupSeconds(recMin * 60);
                  }}
                  className="fh-btn-tonal px-2.5 py-1 text-[11px] font-bold"
                >
                  Sync {coldEval.recommendedRotationMinutes}m
                </button>
              </div>

              <div className="flex items-center gap-1.5">
                <button
                  type="button"
                  onClick={() => setWarmupRunning((r) => !r)}
                  className="fh-btn-primary inline-flex items-center gap-1 px-3 py-1.5 text-xs"
                >
                  {warmupRunning ? (
                    <>
                      <Pause className="h-3.5 w-3.5" />
                      <span>Pause</span>
                    </>
                  ) : (
                    <>
                      <Play className="h-3.5 w-3.5" />
                      <span>Warming Clock</span>
                    </>
                  )}
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setWarmupRunning(false);
                    setWarmupSeconds((ops.klondikeWarmupMinutes || 30) * 60);
                  }}
                  aria-label="Reset warming timer"
                  className="fh-btn-tonal inline-flex h-8 w-8 items-center justify-center"
                >
                  <RotateCcw className="h-3.5 w-3.5" />
                </button>
              </div>
            </div>
          </div>

          {/* RIGHT: MULTI-STATION MAYOR AGGREGATOR CSV & TROPHY SHEET */}
          <div className="lg:col-span-5 fieldhouse-subcard p-4 flex flex-col justify-between space-y-3">
            <div className="space-y-2">
              <div className="flex items-center justify-between text-xs font-extrabold">
                <span>Mayor Multi-Station Standings</span>
                <span className="font-mono text-amber-300">
                  {stationTotalCount} Station{stationTotalCount === 1 ? '' : 's'} ·{' '}
                  {standings.length} Patrols
                </span>
              </div>

              {standings.length === 0 ? (
                <p className="text-xs opacity-70">
                  Score patrols or scan QR sheets in the Station Judge view to tabulate overall HMSR Klondike rankings.
                </p>
              ) : (
                <ul className="space-y-1.5 text-xs">
                  {standings.slice(0, 4).map((row, idx) => (
                    <li
                      key={row.unitAndPatrolName}
                      className="flex items-center justify-between rounded-lg bg-black/20 px-2.5 py-1.5"
                    >
                      <span className="font-bold truncate">
                        #{idx + 1} {row.unitAndPatrolName}
                      </span>
                      <span className="font-mono font-extrabold text-emerald-300 shrink-0">
                        {row.totalPoints} pts ({row.stationsCompleted} st)
                      </span>
                    </li>
                  ))}
                </ul>
              )}
            </div>

            <div className="flex flex-wrap gap-2">
              <button
                type="button"
                onClick={handleDownloadMayorCsv}
                className="fh-btn-tonal flex-1 inline-flex items-center justify-center gap-1.5 px-3 py-2 text-xs font-bold"
              >
                <Download className="h-3.5 w-3.5" />
                <span>Mayor CSV</span>
              </button>
              <button
                type="button"
                onClick={() => {
                  const full = buildMultiStationMayorPrintableText(judge);
                  onOpenQrSheet({
                    mode: 'report',
                    title: 'HMSR Klondike Mayor Overall Standings',
                    subtitle: `${standings.length} Patrols across ${stationTotalCount} Station(s)`,
                    qrText: full.slice(0, 400),
                    fullText: full,
                  });
                }}
                className="fh-btn-primary flex-1 inline-flex items-center justify-center gap-1.5 px-3 py-2 text-xs font-bold"
              >
                <FileText className="h-3.5 w-3.5" />
                <span>Trophy Sheet</span>
              </button>
            </div>
          </div>
        </div>
      )}
    </section>
  );
};

// ============================================================================
// 5. TROOP 377 FEB 8 KRISPY KREME & GIVING BEAN DELIVERY SHIFT BOARD
// ============================================================================

interface Feb8FundraiserShiftBoardCardProps {
  v370?: FieldOpsV370State;
  onUpdateV370: (updated: FieldOpsV370State) => void;
  onToast: (msg: string) => void;
}

export const Feb8FundraiserShiftBoardCard: React.FC<Feb8FundraiserShiftBoardCardProps> = ({
  v370,
  onUpdateV370,
  onToast,
}) => {
  const ops = resolveFieldOpsV370(v370);
  const isCollapsed = ops.collapsedCardIds.includes('v370-feb8-shifts');
  const [newWindow, setNewWindow] = useState('10:30 – 11:30 AM');
  const [newStation, setNewStation] = useState('');

  const checkedInCount = ops.fundraiserShifts.filter((s) => s.status === 'Checked In').length;

  const rotateCollaborator = (shiftId: string) => {
    triggerHaptic(6);
    const pool: string[] = [...TROOP_377_COLLABORATORS];
    onUpdateV370({
      ...ops,
      fundraiserShifts: ops.fundraiserShifts.map((s) => {
        if (s.id !== shiftId) return s;
        const idx = pool.indexOf(s.leadCollaborator as TroopCollaborator);
        const nextLead = pool[(idx + 1) % pool.length];
        return { ...s, leadCollaborator: nextLead };
      }),
    });
  };

  return (
    <section id="v370-feb8-shifts" className="fieldhouse-card p-5 space-y-4">
      <CardHeaderShell
        cardId="v370-feb8-shifts"
        eyebrow="Sunday, February 8, 2027 Logistics"
        title="Krispy Kreme & Giving Bean Delivery Crew & Table Stations"
        badgeText={`${checkedInCount}/${ops.fundraiserShifts.length} Checked In`}
        badgeTone={checkedInCount === ops.fundraiserShifts.length ? 'emerald' : 'amber'}
        icon={<Users className="h-3.5 w-3.5" />}
        v370={ops}
        onUpdateV370={onUpdateV370}
        rightSlot={
          <button
            type="button"
            onClick={async () => {
              await navigator.clipboard?.writeText(
                buildFeb8ShiftRosterText(ops.fundraiserShifts)
              );
              onToast('Copied Feb 8 Delivery Crew shift sheet');
            }}
            className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1.5 text-[11px] font-bold"
          >
            <ClipboardCopy className="h-3 w-3" />
            <span>Copy Crew</span>
          </button>
        }
      />

      {!isCollapsed && (
        <>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
            {ops.fundraiserShifts.map((shift) => (
              <div key={shift.id} className="fieldhouse-subcard p-3.5 space-y-2">
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <span className="font-mono text-[11px] font-bold text-amber-300">
                      {shift.windowLabel}
                    </span>
                    <h4 className="text-sm font-extrabold">{shift.stationTitle}</h4>
                  </div>
                  <button
                    type="button"
                    onClick={() => {
                      triggerHaptic(6);
                      onUpdateV370({
                        ...ops,
                        fundraiserShifts: ops.fundraiserShifts.map((s) =>
                          s.id === shift.id
                            ? { ...s, status: cycleShiftStatus(s.status) }
                            : s
                        ),
                      });
                    }}
                    className={`rounded-full px-2.5 py-0.5 text-[10px] font-extrabold ${
                      shift.status === 'Checked In'
                        ? 'bg-emerald-500/25 text-emerald-200 ring-1 ring-emerald-400'
                        : shift.status === 'Assigned'
                          ? 'bg-amber-500/20 text-amber-200'
                          : 'bg-white/10 text-slate-300'
                    }`}
                  >
                    {shift.status}
                  </button>
                </div>

                {shift.notes && <p className="text-[11px] opacity-75">{shift.notes}</p>}

                <div className="flex items-center justify-between gap-2 pt-1">
                  <button
                    type="button"
                    onClick={() => rotateCollaborator(shift.id)}
                    className="fh-btn-tonal px-2.5 py-1 text-[11px] font-bold"
                    title="Tap to cycle Troop 377 lead collaborator"
                  >
                    Lead: {shift.leadCollaborator} ↻
                  </button>

                  {!shift.id.startsWith('sh-') && (
                    <button
                      type="button"
                      onClick={() =>
                        onUpdateV370({
                          ...ops,
                          fundraiserShifts: ops.fundraiserShifts.filter(
                            (s) => s.id !== shift.id
                          ),
                        })
                      }
                      aria-label="Remove custom shift"
                      className="text-rose-300 opacity-75 hover:opacity-100 p-1"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                    </button>
                  )}
                </div>
              </div>
            ))}
          </div>

          <form
            onSubmit={(e) => {
              e.preventDefault();
              const cleanTitle = newStation.trim();
              if (!cleanTitle) return;
              onUpdateV370({
                ...ops,
                fundraiserShifts: [
                  ...ops.fundraiserShifts,
                  {
                    id: `custom-sh-${Date.now()}`,
                    windowLabel: newWindow.trim() || '09:00 AM',
                    stationTitle: cleanTitle,
                    leadCollaborator: 'Jenna Savitsky',
                    status: 'Assigned',
                  },
                ],
              });
              setNewStation('');
            }}
            className="flex flex-wrap gap-2"
          >
            <input
              type="text"
              value={newWindow}
              onChange={(e) => setNewWindow(e.target.value)}
              placeholder="Time window"
              className="fh-input w-36 text-xs"
            />
            <input
              type="text"
              value={newStation}
              onChange={(e) => setNewStation(e.target.value)}
              placeholder="+ Add Feb 8 delivery table or runner shift..."
              className="fh-input flex-1 min-w-[200px] text-xs"
            />
            <button type="submit" className="fh-btn-primary px-3.5 py-2 text-xs">
              + Shift
            </button>
          </form>
        </>
      )}
    </section>
  );
};

// ============================================================================
// 6. PA WINTER CAMPOUT OKPIK GEAR & ADULT DRIVER MANIFEST CARD (ZERO PII)
// ============================================================================

interface WinterOkpikAndDriverManifestCardProps {
  outingName: string;
  v370?: FieldOpsV370State;
  onUpdateV370: (updated: FieldOpsV370State) => void;
  onToast: (msg: string) => void;
}

export const WinterOkpikAndDriverManifestCard: React.FC<
  WinterOkpikAndDriverManifestCardProps
> = ({ outingName, v370, onUpdateV370, onToast }) => {
  const ops = resolveFieldOpsV370(v370);
  const isCollapsed = ops.collapsedCardIds.includes('v370-okpik-manifest');
  const [driverName, setDriverName] = useState('');
  const [vehicleLabel, setVehicleLabel] = useState('');
  const [youthSeats, setYouthSeats] = useState(3);
  const [adultCount, setAdultCount] = useState(1);

  const okpikDoneCount = OKPIK_WINTER_CHECKLIST_ITEMS.filter(
    (i) => ops.okpikCheckedIds[i.id]
  ).length;
  const manifestSafety = useMemo(
    () => evaluateDriverManifestSafety(ops.driverManifest),
    [ops.driverManifest]
  );

  const cycleLeg = (leg: VehicleLeg): VehicleLeg => {
    if (leg === 'both') return 'outbound';
    if (leg === 'outbound') return 'return';
    return 'both';
  };

  return (
    <section id="v370-okpik-manifest" className="fieldhouse-card p-5 space-y-4">
      <CardHeaderShell
        cardId="v370-okpik-manifest"
        eyebrow="Winter Campout & Trailhead Safety"
        title="OKPIK Cold-Weather Readiness & Adult Driver Manifest"
        badgeText={
          manifestSafety.hasOneOnOneConflict
            ? '1-on-1 Vehicle Conflict'
            : `OKPIK ${okpikDoneCount}/${OKPIK_WINTER_CHECKLIST_ITEMS.length} · ${manifestSafety.totalYouthSeats} Youth Seats`
        }
        badgeTone={
          manifestSafety.hasOneOnOneConflict
            ? 'rose'
            : okpikDoneCount === OKPIK_WINTER_CHECKLIST_ITEMS.length
              ? 'emerald'
              : 'amber'
        }
        icon={<Car className="h-3.5 w-3.5" />}
        v370={ops}
        onUpdateV370={onUpdateV370}
        rightSlot={
          <button
            type="button"
            onClick={async () => {
              await navigator.clipboard?.writeText(
                buildWinterDriverManifestText(outingName, ops.driverManifest)
              );
              onToast('Copied Adult Trailhead Driver Manifest (zero youth PII)');
            }}
            className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1.5 text-[11px] font-bold"
          >
            <ClipboardCopy className="h-3 w-3" />
            <span>Copy Manifest</span>
          </button>
        }
      />

      {!isCollapsed && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-4">
          {/* LEFT: OKPIK C.O.L.D. WINTER CHECKLIST */}
          <div className="lg:col-span-6 space-y-2">
            <span className="text-xs font-extrabold">
              OKPIK Cold-Weather &amp; 2027 GTSS Winter Camp Shakedown
            </span>
            <div className="space-y-1.5">
              {OKPIK_WINTER_CHECKLIST_ITEMS.map((item) => {
                const checked = Boolean(ops.okpikCheckedIds[item.id]);
                return (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => {
                      triggerHaptic(6);
                      onUpdateV370({
                        ...ops,
                        okpikCheckedIds: {
                          ...ops.okpikCheckedIds,
                          [item.id]: !checked,
                        },
                      });
                    }}
                    className={`w-full text-left rounded-xl p-2.5 transition flex items-start gap-2.5 ${
                      checked
                        ? 'bg-emerald-500/15 ring-1 ring-emerald-400/40'
                        : 'fieldhouse-subcard'
                    }`}
                  >
                    <span
                      className={`mt-0.5 flex h-4 w-4 shrink-0 items-center justify-center rounded-full ${
                        checked ? 'bg-emerald-400 text-slate-950' : 'border border-white/30'
                      }`}
                    >
                      {checked && <Check className="h-2.5 w-2.5 stroke-[3]" />}
                    </span>
                    <div className="min-w-0">
                      <div className="flex items-center gap-1.5">
                        <span className="rounded bg-amber-500/20 px-1.5 py-0.2 font-mono text-[9px] font-bold text-amber-300">
                          {item.code}
                        </span>
                        <span className="text-xs font-bold">{item.label}</span>
                      </div>
                      <p className="text-[11px] opacity-70 mt-0.5">{item.detail}</p>
                    </div>
                  </button>
                );
              })}
            </div>
          </div>

          {/* RIGHT: ZERO-PII ADULT DRIVER & PARKING MANIFEST */}
          <div className="lg:col-span-6 fieldhouse-subcard p-4 space-y-3">
            <div className="flex items-center justify-between">
              <span className="text-xs font-extrabold">
                Adult Driver &amp; Trailhead Fleet (Adult Names Only)
              </span>
              {manifestSafety.hasOneOnOneConflict ? (
                <span className="inline-flex items-center gap-1 text-[11px] font-extrabold text-rose-300">
                  <AlertTriangle className="h-3.5 w-3.5" />
                  Fix 1-on-1 Car
                </span>
              ) : (
                <span className="inline-flex items-center gap-1 text-[11px] font-bold text-emerald-300">
                  <CheckCircle2 className="h-3.5 w-3.5" />
                  No 1-on-1 Conflicts
                </span>
              )}
            </div>

            {ops.driverManifest.length === 0 ? (
              <p className="text-xs opacity-70">
                Add adult drivers and youth seat counts for {outingName}. Never enter youth names — seat counts enforce GTSS no-1-on-1 transport rules.
              </p>
            ) : (
              <div className="space-y-2">
                {ops.driverManifest.map((row) => {
                  const rowConflict =
                    row.adultCountInVehicle === 1 && row.youthSeatsAssigned === 1;
                  return (
                    <div
                      key={row.id}
                      className={`rounded-xl p-2.5 text-xs space-y-1.5 ${
                        rowConflict
                          ? 'bg-rose-500/15 ring-1 ring-rose-400/50'
                          : 'bg-black/25'
                      }`}
                    >
                      <div className="flex items-center justify-between gap-2">
                        <strong className="truncate">
                          {row.driverName} · {row.vehicleLabel}
                        </strong>
                        <div className="flex items-center gap-1">
                          <button
                            type="button"
                            onClick={() =>
                              onUpdateV370({
                                ...ops,
                                driverManifest: ops.driverManifest.map((r) =>
                                  r.id === row.id ? { ...r, leg: cycleLeg(r.leg) } : r
                                ),
                              })
                            }
                            className="fh-btn-tonal px-2 py-0.5 text-[10px] font-mono uppercase"
                          >
                            {row.leg}
                          </button>
                          <button
                            type="button"
                            onClick={() =>
                              onUpdateV370({
                                ...ops,
                                driverManifest: ops.driverManifest.filter(
                                  (r) => r.id !== row.id
                                ),
                              })
                            }
                            aria-label="Remove driver"
                            className="text-rose-300 p-1"
                          >
                            <Trash2 className="h-3.5 w-3.5" />
                          </button>
                        </div>
                      </div>

                      <div className="flex flex-wrap items-center justify-between gap-2 text-[11px]">
                        <span>
                          Adults: <strong>{row.adultCountInVehicle}</strong> · Youth Seats:{' '}
                          <strong>{row.youthSeatsAssigned}</strong>
                        </span>
                        <button
                          type="button"
                          onClick={() =>
                            onUpdateV370({
                              ...ops,
                              driverManifest: ops.driverManifest.map((r) =>
                                r.id === row.id
                                  ? {
                                      ...r,
                                      yptAndInsuranceVerified: !r.yptAndInsuranceVerified,
                                    }
                                  : r
                              ),
                            })
                          }
                          className={`rounded-full px-2 py-0.5 text-[10px] font-bold ${
                            row.yptAndInsuranceVerified
                              ? 'bg-emerald-500/20 text-emerald-300'
                              : 'bg-amber-500/20 text-amber-300'
                          }`}
                        >
                          {row.yptAndInsuranceVerified ? 'YPT & Ins OK' : 'Verify YPT/Ins'}
                        </button>
                      </div>
                    </div>
                  );
                })}
              </div>
            )}

            <form
              onSubmit={(e) => {
                e.preventDefault();
                if (!driverName.trim()) return;
                onUpdateV370({
                  ...ops,
                  driverManifest: [
                    ...ops.driverManifest,
                    {
                      id: `drv-${Date.now()}`,
                      driverName: driverName.trim(),
                      vehicleLabel: vehicleLabel.trim() || 'SUV / Truck',
                      leg: 'both',
                      youthSeatsAssigned: Math.max(0, youthSeats),
                      adultCountInVehicle: Math.max(1, adultCount),
                      yptAndInsuranceVerified: true,
                    },
                  ],
                });
                setDriverName('');
                setVehicleLabel('');
              }}
              className="space-y-2 pt-1"
            >
              <div className="grid grid-cols-2 gap-2">
                <input
                  type="text"
                  value={driverName}
                  onChange={(e) => setDriverName(e.target.value)}
                  placeholder="Adult driver name"
                  className="fh-input text-xs"
                />
                <input
                  type="text"
                  value={vehicleLabel}
                  onChange={(e) => setVehicleLabel(e.target.value)}
                  placeholder="Vehicle (e.g. Tacoma)"
                  className="fh-input text-xs"
                />
              </div>
              <div className="flex flex-wrap items-center gap-2 text-xs">
                <label className="flex items-center gap-1">
                  <span className="opacity-75">Adults:</span>
                  <input
                    type="number"
                    min={1}
                    max={4}
                    value={adultCount}
                    onChange={(e) => setAdultCount(Number(e.target.value) || 1)}
                    className="fh-input w-14 text-xs py-1"
                  />
                </label>
                <label className="flex items-center gap-1">
                  <span className="opacity-75">Youth Seats:</span>
                  <input
                    type="number"
                    min={0}
                    max={12}
                    value={youthSeats}
                    onChange={(e) => setYouthSeats(Number(e.target.value) || 0)}
                    className="fh-input w-14 text-xs py-1"
                  />
                </label>
                <button type="submit" className="fh-btn-primary ml-auto px-3 py-1.5 text-xs">
                  + Driver
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </section>
  );
};
