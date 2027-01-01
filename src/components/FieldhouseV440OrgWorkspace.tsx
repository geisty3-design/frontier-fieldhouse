import React, { useMemo, useState } from 'react';
import {
  ArrowLeftRight,
  Building2,
  Calendar,
  Check,
  ClipboardCopy,
  Coffee,
  Edit3,
  Layers,
  Mic,
  Plus,
  Sparkles,
  Trash2,
  Users,
  Zap,
} from 'lucide-react';
import {
  FieldOpsV430State,
  FieldhouseState,
  FrontierUnit,
  PlatformV400State,
  TabId,
  UnitContactEntry,
  UnitLeader,
  Wave5OperationsState,
  Wave6OperationsState,
  Wave7OperationsState,
  Wave8OperationsState,
  Wave9OperationsState,
  Wave10OperationsState,
  Season2Wave1OperationsState,
  Season2Wave3OperationsState,
  Season2Wave4OperationsState,
} from '../types';
import {
  ContactLoggerPrefill,
  formatContactForCommissionerTools,
} from './ContactLoggerModal';
import { computeDaysSince } from './UnitsHubTab';
import { DriveHomeVoiceDebriefCard } from './FieldhouseV390FlagshipWidgets';
import { UnitServicePlanBuilderCard } from './FieldhouseV400PlatformWidgets';
import {
  buildGentleUnitJan1CheckInMessage,
  resolveFieldOpsV430,
  SIX_PORTFOLIO_UNIT_LABELS,
} from '../utils/v430CommandSuite';
import { maskConfidentialText } from '../utils/v310Helpers';
import { getActiveYearWindow, isContactInActiveWindow } from '../utils/v340Features';
import {
  countEnteredUnitMetrics,
  formatCompactUnitMetricsSummary,
} from '../utils/officialUnitMetrics';
import { OfficialUnitMetricsPanel } from './OfficialUnitMetricsPanel';
import { Key3SuccessionAndTrainingCard } from './Wave5FieldCards';
import { UnitRecruitmentAndBeAScoutCard } from './Wave6FieldCards';
import { UnitAdvancementAndScoutbookCard } from './Wave7FieldCards';
import { UnitRetentionAndPulseCard } from './Wave8FieldCards';
import { UnitAdultTrainingAndSafeguardingCard } from './Wave9FieldCards';
import { UnitAnnualProgramCapstoneCard } from './Wave10FieldCards';
import {
  LiveUnitVisitScratchpadCard,
  MeetingNightObservationCard,
} from './Season2Wave1Cards';
import { UnitMetricsTrendAndSparklineCard } from './Season2Wave2Cards';
import { CubPackProgramAndBalooCoachingCard } from './Season2Wave3Cards';
import { UnitOutdoorCamporeeReadinessCard } from './Season2Wave4Cards';
import { SmartCoachingSuggestionEngineCard } from './Season2Wave5Cards';

export type ActiveOrgSectionId =
  | 'unit:pack-307'
  | 'unit:pack-333'
  | 'unit:pack-358'
  | 'unit:troop-358'
  | 'unit:pack-585'
  | 'unit:troop-585'
  | 'uc-portfolio'
  | 'district-rt'
  | 'district-events'
  | 'district-directory'
  | 'troop-377'
  | 'policy-2027';

export type UcPortfolioSubSectionId = 'overview' | 'renewals' | 'corps' | 'vault';
export type DistrictRtSubSectionId = 'agenda' | 'stream-poll' | 'qr-beam';
export type DistrictEventsSubSectionId = 'events' | 'mayor-judge' | 'map-bridge';
export type Troop377OrgSubSectionId =
  | 'safety'
  | 'fundraisers'
  | 'hmsr'
  | 'quartermaster'
  | 'trailops'
  | 'conferences';
export type PolicyOrgSubSectionId = 'cards' | 'simulator';

const UNIT_BADGE_BY_ID: Record<string, string> = Object.fromEntries(
  SIX_PORTFOLIO_UNIT_LABELS.map((u) => [u.unitId, u.badge])
);

export function mapTabToDefaultOrgSection(tab: TabId): ActiveOrgSectionId {
  switch (tab) {
    case 'units':
      return 'uc-portfolio';
    case 'roundtable':
      return 'district-rt';
    case 'troop377':
      return 'troop-377';
    case 'policy2027':
      return 'policy-2027';
  }
}

export function mapOrgSectionToBottomTab(org: ActiveOrgSectionId): TabId {
  if (org.startsWith('unit:') || org === 'uc-portfolio') return 'units';
  if (org === 'district-rt' || org === 'district-events' || org === 'district-directory') {
    return 'roundtable';
  }
  if (org === 'troop-377') return 'troop377';
  return 'policy2027';
}

// ============================================================================
// 1. TOP ORGANIZATION SWITCHER BAR (SEPARATES EVERY ORGANIZATION CLEANLY)
// ============================================================================

export const OrganizationSwitcherBar: React.FC<{
  state: FieldhouseState;
  activeOrg: ActiveOrgSectionId;
  showCockpitDrawer: boolean;
  showSparksDrawer: boolean;
  onSelectOrg: (org: ActiveOrgSectionId) => void;
  onToggleCockpitDrawer: () => void;
  onToggleSparksDrawer: () => void;
  onOpenGmailCalendarSync?: () => void;
}> = ({
  state,
  activeOrg,
  showCockpitDrawer,
  showSparksDrawer,
  onSelectOrg,
  onToggleCockpitDrawer,
  onToggleSparksDrawer,
  onOpenGmailCalendarSync,
}) => {
  const unitDaysMap = useMemo(() => {
    const map: Record<string, number | null> = {};
    for (const u of state.units) {
      const latest = state.contacts
        .filter((c) => c.unitId === u.id)
        .sort((a, b) => b.contactDate.localeCompare(a.contactDate))[0];
      map[u.id] = computeDaysSince(latest?.contactDate ?? null);
    }
    return map;
  }, [state.units, state.contacts]);

  const orgGroups: Array<{
    groupLabel: string;
    items: Array<{
      id: ActiveOrgSectionId;
      label: string;
      dotColor?: string;
    }>;
  }> = [
    {
      groupLabel: 'My 6 Units (UC)',
      items: [
        ...SIX_PORTFOLIO_UNIT_LABELS.map((u) => {
          const days = unitDaysMap[u.unitId];
          const dotColor =
            days === null || days >= 35
              ? 'bg-rose-400'
              : days >= 25
                ? 'bg-amber-400'
                : 'bg-emerald-400';
          return {
            id: `unit:${u.unitId}` as ActiveOrgSectionId,
            label: u.badge,
            dotColor,
          };
        }),
        { id: 'uc-portfolio', label: 'All 6 Rollup' },
      ],
    },
    {
      groupLabel: 'Frontier District 05',
      items: [
        { id: 'district-rt', label: 'Oley Roundtable' },
        { id: 'district-events', label: 'District Events & Mayor' },
        { id: 'district-directory', label: '44-Unit Directory' },
      ],
    },
    {
      groupLabel: 'Home Troop & National',
      items: [
        { id: 'troop-377', label: 'Troop 377F' },
        { id: 'policy-2027', label: '2027 Policy' },
      ],
    },
  ];

  return (
    <section
      aria-label="Organization workspace switcher"
      className="fieldhouse-card p-3.5 sm:p-4 space-y-3"
    >
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex items-center gap-2">
          <Building2 className="h-4 w-4 text-amber-400" />
          <span className="text-xs font-extrabold uppercase tracking-wider">
            Organization Workspaces
          </span>
          <span
            className="hidden sm:inline text-[11px]"
            style={{ color: 'var(--fh-ink-muted)' }}
          >
            • Only your own input &amp; Gmail / Calendar sync
          </span>
        </div>

        <div className="flex flex-wrap items-center gap-1.5">
          {onOpenGmailCalendarSync && (
            <button
              type="button"
              onClick={onOpenGmailCalendarSync}
              className="inline-flex items-center gap-1.5 rounded-full bg-amber-500/20 border border-amber-400/40 px-3 py-1 text-[11px] font-extrabold text-amber-200 transition hover:bg-amber-500/30"
            >
              <Calendar className="h-3 w-3 text-amber-300" />
              Sync Gmail &amp; Calendar
            </button>
          )}

          <button
            type="button"
            onClick={onToggleCockpitDrawer}
            className={`inline-flex items-center gap-1 rounded-full px-3 py-1 text-[11px] font-extrabold transition ${
              showCockpitDrawer
                ? 'bg-amber-500 text-slate-950'
                : 'bg-white/5 text-slate-200 border border-white/10'
            }`}
          >
            <Zap className="h-3 w-3" />
            Today Cockpit
          </button>

          <button
            type="button"
            onClick={onToggleSparksDrawer}
            className={`inline-flex items-center gap-1 rounded-full px-3 py-1 text-[11px] font-extrabold transition ${
              showSparksDrawer
                ? 'bg-emerald-400 text-slate-950'
                : 'bg-white/5 text-slate-200 border border-white/10'
            }`}
          >
            <Coffee className="h-3 w-3" />
            Sparks
          </button>
        </div>
      </div>

      <div className="flex flex-col gap-2.5 lg:flex-row lg:items-center lg:justify-between">
        {orgGroups.map((group) => (
          <div key={group.groupLabel} className="space-y-1">
            <div
              className="text-[10px] font-extrabold uppercase tracking-wider px-1"
              style={{ color: 'var(--fh-ink-muted)' }}
            >
              {group.groupLabel}
            </div>
            <div className="flex flex-wrap gap-1.5">
              {group.items.map((item) => {
                const isActive = activeOrg === item.id;
                return (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => onSelectOrg(item.id)}
                    className={`inline-flex items-center gap-1.5 rounded-xl px-3 py-1.5 text-xs font-extrabold transition ${
                      isActive
                        ? 'bg-amber-500 text-slate-950 shadow-md'
                        : 'bg-white/5 text-slate-200 border border-white/10 hover:bg-white/10'
                    }`}
                  >
                    {item.dotColor && (
                      <span className={`h-2 w-2 rounded-full ${item.dotColor}`} />
                    )}
                    {item.label}
                  </button>
                );
              })}
            </div>
          </div>
        ))}
      </div>
    </section>
  );
};

// ============================================================================
// 2. DEDICATED SINGLE-UNIT WORKSPACE (PACK 307F, 333F, 358B, TROOP 358B, 585F)
// ============================================================================

type SingleUnitTabId = 'roster' | 'goals-cutover' | 'history';

export const SingleUnitDedicatedWorkspace: React.FC<{
  state: FieldhouseState;
  unitId: string;
  privacyBlurMode: boolean;
  onSelectOrg: (org: ActiveOrgSectionId) => void;
  onUpdateUnit: (updated: FrontierUnit) => void;
  onOpenContactLogger: (unitTarget: string, prefill?: ContactLoggerPrefill) => void;
  onEditContact?: (contact: UnitContactEntry) => void;
  onDeleteContact?: (contactId: string) => void;
  onOpenParkingLotPrep?: (unitId: string) => void;
  onSaveVoiceContacts: (entries: UnitContactEntry[]) => void;
  onToggleContactSynced: (contactId: string) => void;
  onToggleFollowUpCompleted: (contactId: string) => void;
  onUpdateV400: (updated: PlatformV400State) => void;
  onIncrementUspRecognitionCount: (unitId: string, count: number) => void;
  onUpdateV430: (updated: FieldOpsV430State) => void;
  onUpdateV390: (updated: NonNullable<FieldhouseState['flagshipV390']>) => void;
  onUpdateWave5?: (updated: Wave5OperationsState) => void;
  onUpdateWave6?: (updated: Wave6OperationsState) => void;
  onUpdateWave7?: (updated: Wave7OperationsState) => void;
  onUpdateWave8?: (updated: Wave8OperationsState) => void;
  onUpdateWave9?: (updated: Wave9OperationsState) => void;
  onUpdateWave10?: (updated: Wave10OperationsState) => void;
  onUpdateSeason2Wave1?: (updated: Season2Wave1OperationsState) => void;
  onUpdateSeason2Wave3?: (updated: Season2Wave3OperationsState) => void;
  onUpdateSeason2Wave4?: (updated: Season2Wave4OperationsState) => void;
  onOpenQuickSetup?: (unitId: string) => void;
  onOpenSelectiveClear?: (unitId: string) => void;
  onToast: (msg: string) => void;
}> = ({
  state,
  unitId,
  privacyBlurMode,
  onSelectOrg,
  onUpdateUnit,
  onOpenContactLogger,
  onEditContact,
  onDeleteContact,
  onOpenParkingLotPrep,
  onSaveVoiceContacts,
  onToggleContactSynced,
  onToggleFollowUpCompleted,
  onUpdateV400,
  onIncrementUspRecognitionCount,
  onUpdateV430,
  onUpdateV390,
  onUpdateWave5,
  onUpdateWave6,
  onUpdateWave7,
  onUpdateWave8,
  onUpdateWave9,
  onUpdateWave10,
  onUpdateSeason2Wave1,
  onUpdateSeason2Wave3,
  onUpdateSeason2Wave4,
  onOpenQuickSetup,
  onOpenSelectiveClear,
  onToast,
}) => {
  const unit = state.units.find((u) => u.id === unitId) || state.units[0];
  const badge = UNIT_BADGE_BY_ID[unit.id] || unit.name;
  const [subTab, setSubTab] = useState<SingleUnitTabId>('roster');
  const [showVoiceDrawer, setShowVoiceDrawer] = useState(false);
  const [editingMeta, setEditingMeta] = useState(false);
  const [newRole, setNewRole] = useState('');
  const [newName, setNewName] = useState('');
  const [newNote, setNewNote] = useState('');

  const siblingUnit = useMemo(() => {
    if (!unit.pairedGroup) return null;
    return state.units.find((u) => u.pairedGroup === unit.pairedGroup && u.id !== unit.id) || null;
  }, [state.units, unit]);

  const unitContacts = useMemo(
    () =>
      state.contacts
        .filter((c) => c.unitId === unit.id)
        .sort((a, b) => b.contactDate.localeCompare(a.contactDate)),
    [state.contacts, unit.id]
  );

  const activeWindow = useMemo(
    () => getActiveYearWindow(state.contacts, Boolean(state.commissionerRecognition?.useScoutingYear)),
    [state.contacts, state.commissionerRecognition?.useScoutingYear]
  );

  const annualCount = useMemo(
    () =>
      unitContacts.filter((c) => isContactInActiveWindow(c.contactDate, activeWindow)).length,
    [unitContacts, activeWindow]
  );

  const daysSince = computeDaysSince(unitContacts[0]?.contactDate ?? null);
  const enteredMetricsCount = countEnteredUnitMetrics(unit);
  const metricsSummary = formatCompactUnitMetricsSummary(unit);

  const v430 = resolveFieldOpsV430(state);
  const corRow = v430.corTriageByUnit[unit.id] || {
    unitId: unit.id,
    corSignoffReady: false,
    key3ActiveAndSafeguardingCurrent: false,
    councilSyncExceptionsCount: 0,
    charterAgreementDate: '',
    feb2028CycleBriefed: false,
  };

  const updateCorRow = (patch: Partial<typeof corRow>) => {
    onUpdateV430({
      ...v430,
      corTriageByUnit: {
        ...v430.corTriageByUnit,
        [unit.id]: { ...corRow, ...patch, unitId: unit.id },
      },
    });
  };

  const daysPillClass =
    daysSince === null || daysSince >= 35
      ? 'bg-rose-500/20 text-rose-300 border border-rose-500/40'
      : daysSince >= 25
        ? 'bg-amber-500/20 text-amber-300 border border-amber-500/40'
        : 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40';

  return (
    <div className="space-y-5">
      <div className="flex items-center justify-between gap-2">
        <button
          type="button"
          onClick={() => onSelectOrg('uc-portfolio')}
          className="fh-btn-tonal inline-flex items-center gap-1.5 rounded-full px-3.5 py-1.5 text-xs font-extrabold"
        >
          ← All 6 Units
        </button>
        {siblingUnit && (
          <button
            type="button"
            onClick={() => onSelectOrg(`unit:${siblingUnit.id}` as ActiveOrgSectionId)}
            className="fh-btn-tonal inline-flex items-center gap-1.5 rounded-full px-3.5 py-1.5 text-xs font-bold"
          >
            <ArrowLeftRight className="h-3.5 w-3.5 text-amber-300" />
            Switch to {UNIT_BADGE_BY_ID[siblingUnit.id] || siblingUnit.name}
          </button>
        )}
      </div>

      {/* Dedicated Single-Unit Hero Header */}
      <section className="fieldhouse-card p-5 sm:p-6 space-y-4">
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div>
            <div className="flex flex-wrap items-center gap-2">
              <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
                Unit Workspace • Frontier District (05)
              </span>
              <span className={`rounded-full px-2.5 py-0.5 text-[11px] font-extrabold ${daysPillClass}`}>
                {daysSince === null ? 'No Visit Logged Yet' : `${daysSince}d Since Contact`}
              </span>
            </div>

            <h2 className="font-display text-2xl font-extrabold mt-1">{badge}</h2>
            <p className="text-xs mt-0.5" style={{ color: 'var(--fh-ink-muted)' }}>
              {unit.charteredOrg || 'Charter Org (not entered)'} • {unit.meetingNight || 'Meeting Night (not entered)'} • {unit.meetingLocation || 'Venue (not entered)'}
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            {onOpenParkingLotPrep && (
              <button
                type="button"
                onClick={() => onOpenParkingLotPrep(unit.id)}
                className="fh-btn-tonal inline-flex min-h-[40px] items-center gap-1.5 px-3.5 text-xs font-extrabold text-emerald-300"
              >
                <Sparkles className="h-3.5 w-3.5" />
                Parking-Lot Prep
              </button>
            )}

            {onOpenQuickSetup && (
              <button
                type="button"
                onClick={() => onOpenQuickSetup(unit.id)}
                className="fh-btn-tonal inline-flex min-h-[40px] items-center gap-1.5 px-3.5 text-xs font-extrabold text-amber-300"
              >
                60s Unit Setup
              </button>
            )}

            <button
              type="button"
              onClick={() => onOpenContactLogger(unit.id)}
              className="fh-btn-primary inline-flex min-h-[40px] items-center gap-1.5 px-4 text-xs font-extrabold"
            >
              <Plus className="h-4 w-4" />
              Log {badge} Contact
            </button>

            {unit.pairedGroup && (
              <button
                type="button"
                onClick={() => onOpenContactLogger(`paired-${unit.pairedGroup}`)}
                className="fh-btn-tonal inline-flex min-h-[40px] items-center gap-1.5 px-3.5 text-xs font-extrabold"
              >
                <Layers className="h-3.5 w-3.5 text-amber-400" />
                Paired {unit.pairedGroup} Log
              </button>
            )}

            <button
              type="button"
              onClick={() => setShowVoiceDrawer((v) => !v)}
              className={`inline-flex min-h-[40px] items-center gap-1.5 rounded-full px-3.5 text-xs font-extrabold transition ${
                showVoiceDrawer
                  ? 'bg-emerald-400 text-slate-950'
                  : 'fh-btn-tonal'
              }`}
            >
              <Mic className="h-3.5 w-3.5" />
              Voice Log
            </button>

            {siblingUnit && (
              <button
                type="button"
                onClick={() => onSelectOrg(`unit:${siblingUnit.id}` as ActiveOrgSectionId)}
                className="fh-btn-tonal inline-flex min-h-[40px] items-center gap-1.5 px-3 text-xs font-bold"
              >
                <ArrowLeftRight className="h-3.5 w-3.5 text-amber-400" />
                {UNIT_BADGE_BY_ID[siblingUnit.id] || siblingUnit.name}
              </button>
            )}

            {onOpenSelectiveClear && (
              <button
                type="button"
                onClick={() => onOpenSelectiveClear(unit.id)}
                className="fh-btn-tonal inline-flex min-h-[40px] items-center gap-1.5 px-3 text-xs font-bold text-rose-300"
              >
                Reset Unit
              </button>
            )}
          </div>
        </div>

        {/* Annual 5+ Contact Progress & my.scouting Unit Metrics Summary Strip */}
        <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
          <div className="fieldhouse-subcard p-3 space-y-1.5">
            <div className="flex items-center justify-between text-xs">
              <span style={{ color: 'var(--fh-ink-muted)' }}>Annual 5+ Goal ({activeWindow.shortLabel})</span>
              <span className="font-extrabold text-amber-300">
                {annualCount} / {unit.annualTargetContacts}
              </span>
            </div>
            <div className="h-2 w-full rounded-full bg-black/40 overflow-hidden">
              <div
                className="h-full rounded-full bg-amber-400 transition-all"
                style={{
                  width: `${Math.min(100, Math.round((annualCount / Math.max(1, unit.annualTargetContacts)) * 100))}%`,
                }}
              />
            </div>
          </div>

          <div className="fieldhouse-subcard p-3 flex items-center justify-between gap-2">
            <span className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
              my.scouting Metrics
            </span>
            <span
              className={`font-mono text-xs font-extrabold ${
                enteredMetricsCount > 0 ? 'text-sky-300' : 'opacity-70'
              }`}
            >
              {metricsSummary}
            </span>
          </div>

          <div className="fieldhouse-subcard p-3 flex items-center justify-between">
            <span className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
              Meeting &amp; Charter Info
            </span>
            <button
              type="button"
              onClick={() => setEditingMeta((v) => !v)}
              className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1 text-xs font-bold"
            >
              {editingMeta ? <Check className="h-3.5 w-3.5" /> : <Edit3 className="h-3.5 w-3.5" />}
              {editingMeta ? 'Done' : 'Edit Info'}
            </button>
          </div>
        </div>

        {editingMeta && (
          <div className="fieldhouse-subcard p-3.5 grid gap-2.5 sm:grid-cols-3 text-xs">
            <label className="space-y-1">
              <span style={{ color: 'var(--fh-ink-muted)' }}>Chartered Organization</span>
              <input
                type="text"
                value={unit.charteredOrg}
                onChange={(e) => onUpdateUnit({ ...unit, charteredOrg: e.target.value })}
                className="w-full rounded-xl border border-white/10 bg-black/30 px-3 py-1.5"
              />
            </label>
            <label className="space-y-1">
              <span style={{ color: 'var(--fh-ink-muted)' }}>Meeting Night &amp; Time</span>
              <input
                type="text"
                value={unit.meetingNight}
                onChange={(e) => onUpdateUnit({ ...unit, meetingNight: e.target.value })}
                className="w-full rounded-xl border border-white/10 bg-black/30 px-3 py-1.5"
              />
            </label>
            <label className="space-y-1">
              <span style={{ color: 'var(--fh-ink-muted)' }}>Meeting Location</span>
              <input
                type="text"
                value={unit.meetingLocation}
                onChange={(e) => onUpdateUnit({ ...unit, meetingLocation: e.target.value })}
                className="w-full rounded-xl border border-white/10 bg-black/30 px-3 py-1.5"
              />
            </label>
          </div>
        )}
      </section>

      {showVoiceDrawer && (
        <DriveHomeVoiceDebriefCard
          state={state}
          selectedUnitId={unit.id}
          onUpdateV390={onUpdateV390}
          onInstantSaveContacts={onSaveVoiceContacts}
          onOpenFullContactLogger={(target, prefill) => onOpenContactLogger(target, prefill)}
          onToast={onToast}
        />
      )}

      {/* Clean 3-Pill Sub-Navigation Scoped strictly to THIS Unit */}
      <div className="flex flex-wrap gap-2">
        {(
          [
            ['roster', `Unit Metrics (${enteredMetricsCount}/6) & Key-3 (${unit.leaders.length})`],
            ['goals-cutover', 'Service Plan & Jan 1 Cutover'],
            ['history', `Visit History & Coaching (${unitContacts.length})`],
          ] as const
        ).map(([id, label]) => (
          <button
            key={id}
            type="button"
            onClick={() => setSubTab(id)}
            className={`rounded-xl px-4 py-2 text-xs font-extrabold transition ${
              subTab === id
                ? 'bg-amber-500 text-slate-950 shadow'
                : 'bg-white/5 text-slate-200 border border-white/10'
            }`}
          >
            {label}
          </button>
        ))}
      </div>

      {/* SUB-TAB 1: OFFICIAL 6-COLUMN MY.SCOUTING UNIT METRICS & KEY-3 ROSTER */}
      {subTab === 'roster' && (
        <div className="space-y-5">
          <section className="fieldhouse-card p-5">
            <OfficialUnitMetricsPanel
              unit={unit}
              onUpdateMetrics={(nextMetrics, parsedYouthCount, nextSnapshots) =>
                onUpdateUnit({
                  ...unit,
                  unitMetrics: nextMetrics,
                  youthMemberCount:
                    parsedYouthCount !== undefined ? parsedYouthCount : unit.youthMemberCount,
                  unitMetricsHistory:
                    nextSnapshots !== undefined ? nextSnapshots : unit.unitMetricsHistory,
                  updatedAt: new Date().toISOString(),
                })
              }
              onOpenQuickSetup={
                onOpenQuickSetup ? () => onOpenQuickSetup(unit.id) : undefined
              }
              onToast={onToast}
            />
          </section>

          <section className="fieldhouse-card p-5 space-y-3.5">
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-extrabold flex items-center gap-2">
                <Users className="h-4 w-4 text-emerald-400" />
                {badge} Key Adult Leadership Roster
              </h3>
              <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                Adults only • Zero youth PII
              </span>
            </div>

            <div className="space-y-2.5">
              {unit.leaders.map((ldr: UnitLeader) => (
                <div key={ldr.id} className="fieldhouse-subcard p-3 grid gap-2 sm:grid-cols-12 items-center">
                  <input
                    type="text"
                    value={ldr.role}
                    placeholder="Role (e.g. Cubmaster)"
                    onChange={(e) =>
                      onUpdateUnit({
                        ...unit,
                        leaders: unit.leaders.map((x) =>
                          x.id === ldr.id ? { ...x, role: e.target.value } : x
                        ),
                      })
                    }
                    className="sm:col-span-4 rounded-lg border border-white/10 bg-black/25 px-2.5 py-1.5 text-xs font-bold text-amber-300"
                  />
                  <input
                    type="text"
                    value={ldr.name}
                    placeholder="Adult Leader Name"
                    onChange={(e) =>
                      onUpdateUnit({
                        ...unit,
                        leaders: unit.leaders.map((x) =>
                          x.id === ldr.id ? { ...x, name: e.target.value } : x
                        ),
                      })
                    }
                    className="sm:col-span-4 rounded-lg border border-white/10 bg-black/25 px-2.5 py-1.5 text-xs font-extrabold"
                  />
                  <div className="sm:col-span-4 flex items-center gap-1.5">
                    <input
                      type="text"
                      value={ldr.contactNote}
                      placeholder="Phone / note"
                      onChange={(e) =>
                        onUpdateUnit({
                          ...unit,
                          leaders: unit.leaders.map((x) =>
                            x.id === ldr.id ? { ...x, contactNote: e.target.value } : x
                          ),
                        })
                      }
                      className="flex-1 rounded-lg border border-white/10 bg-black/25 px-2.5 py-1.5 text-xs"
                    />
                    <button
                      type="button"
                      aria-label="Remove leader slot"
                      onClick={() =>
                        onUpdateUnit({
                          ...unit,
                          leaders: unit.leaders.filter((x) => x.id !== ldr.id),
                        })
                      }
                      className="fh-btn-tonal p-1.5 text-rose-300"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                    </button>
                  </div>
                </div>
              ))}
            </div>

            <div className="fieldhouse-subcard p-3 grid gap-2 sm:grid-cols-12 items-center">
              <input
                type="text"
                placeholder="New Role (e.g. COR)"
                value={newRole}
                onChange={(e) => setNewRole(e.target.value)}
                className="sm:col-span-4 rounded-lg border border-white/10 bg-black/25 px-2.5 py-1.5 text-xs"
              />
              <input
                type="text"
                placeholder="Adult Name"
                value={newName}
                onChange={(e) => setNewName(e.target.value)}
                className="sm:col-span-4 rounded-lg border border-white/10 bg-black/25 px-2.5 py-1.5 text-xs"
              />
              <div className="sm:col-span-4 flex gap-1.5">
                <input
                  type="text"
                  placeholder="Note"
                  value={newNote}
                  onChange={(e) => setNewNote(e.target.value)}
                  className="flex-1 rounded-lg border border-white/10 bg-black/25 px-2.5 py-1.5 text-xs"
                />
                <button
                  type="button"
                  onClick={() => {
                    if (!newRole.trim() && !newName.trim()) return;
                    onUpdateUnit({
                      ...unit,
                      leaders: [
                        ...unit.leaders,
                        {
                          id: `ldr-${Date.now()}`,
                          role: newRole.trim() || 'Unit Leader',
                          name: newName.trim(),
                          contactNote: newNote.trim(),
                        },
                      ],
                    });
                    setNewRole('');
                    setNewName('');
                    setNewNote('');
                    onToast(`Added leader slot to ${badge}`);
                  }}
                  className="fh-btn-primary px-3 py-1.5 text-xs font-extrabold"
                >
                  + Add
                </button>
              </div>
            </div>
          </section>
        </div>
      )}

      {/* SUB-TAB 2: THIS UNIT'S SERVICE PLAN & JAN 1, 2027 CUTOVER */}
      {subTab === 'goals-cutover' && (
        <div className="space-y-5">
          <section className="fieldhouse-card p-5 space-y-3.5">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div>
                <span className="text-[11px] font-extrabold uppercase tracking-wider text-amber-400">
                  {badge} • Jan 1, 2027 Cutover &amp; COR Readiness
                </span>
                <h3 className="text-sm font-extrabold mt-0.5">
                  Charter Partner Sign-Off &amp; Active-Registration Check
                </h3>
              </div>
              <button
                type="button"
                onClick={() => {
                  const msg = buildGentleUnitJan1CheckInMessage(badge);
                  navigator.clipboard?.writeText(msg);
                  onToast(`Copied ${badge} Jan 1 check-in note`);
                }}
                className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-extrabold"
              >
                <ClipboardCopy className="h-3.5 w-3.5" />
                Copy {badge} Check-In Note
              </button>
            </div>

            <div className="flex flex-wrap gap-2">
              <button
                type="button"
                onClick={() => updateCorRow({ corSignoffReady: !corRow.corSignoffReady })}
                className={`rounded-xl px-3.5 py-2 text-xs font-extrabold ${
                  corRow.corSignoffReady
                    ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
                    : 'bg-white/5 text-slate-300 border border-white/10'
                }`}
              >
                {corRow.corSignoffReady ? '✓ COR Sign-Off Ready' : 'COR Sign-Off Pending'}
              </button>

              <button
                type="button"
                onClick={() =>
                  updateCorRow({
                    key3ActiveAndSafeguardingCurrent: !corRow.key3ActiveAndSafeguardingCurrent,
                  })
                }
                className={`rounded-xl px-3.5 py-2 text-xs font-extrabold ${
                  corRow.key3ActiveAndSafeguardingCurrent
                    ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
                    : 'bg-white/5 text-slate-300 border border-white/10'
                }`}
              >
                {corRow.key3ActiveAndSafeguardingCurrent
                  ? '✓ Key-3 Active & SAFEguarding Current'
                  : 'Verify Key-3 & SAFEguarding'}
              </button>

              <button
                type="button"
                onClick={() => updateCorRow({ feb2028CycleBriefed: !corRow.feb2028CycleBriefed })}
                className={`rounded-xl px-3.5 py-2 text-xs font-extrabold ${
                  corRow.feb2028CycleBriefed
                    ? 'bg-amber-500/20 text-amber-300 border border-amber-500/40'
                    : 'bg-white/5 text-slate-300 border border-white/10'
                }`}
              >
                {corRow.feb2028CycleBriefed
                  ? '✓ Feb 2028 Common Cycle Briefed'
                  : 'Brief Feb 2028 Common Cycle'}
              </button>
            </div>
          </section>

          {onUpdateWave5 && (
            <Key3SuccessionAndTrainingCard
              state={state}
              scopedUnitId={unit.id}
              onUpdateWave5={onUpdateWave5}
              onToast={onToast}
            />
          )}

          {onUpdateWave6 && (
            <UnitRecruitmentAndBeAScoutCard
              state={state}
              scopedUnitId={unit.id}
              onUpdateWave6={onUpdateWave6}
              onToast={onToast}
            />
          )}

          {onUpdateWave7 && (
            <UnitAdvancementAndScoutbookCard
              state={state}
              scopedUnitId={unit.id}
              onUpdateWave7={onUpdateWave7}
              onToast={onToast}
            />
          )}

          {onUpdateWave8 && (
            <UnitRetentionAndPulseCard
              state={state}
              scopedUnitId={unit.id}
              onUpdateWave8={onUpdateWave8}
              onToast={onToast}
            />
          )}

          {onUpdateWave9 && (
            <UnitAdultTrainingAndSafeguardingCard
              state={state}
              scopedUnitId={unit.id}
              onUpdateWave9={onUpdateWave9}
              onToast={onToast}
            />
          )}

          {onUpdateWave10 && (
            <UnitAnnualProgramCapstoneCard
              state={state}
              scopedUnitId={unit.id}
              onUpdateWave10={onUpdateWave10}
              onToast={onToast}
            />
          )}

          {onUpdateSeason2Wave1 && (
            <>
              <LiveUnitVisitScratchpadCard
                state={state}
                scopedUnitId={unit.id}
                onUpdateSeason2Wave1={onUpdateSeason2Wave1}
                onSaveLoggedContact={(entry) => onSaveVoiceContacts([entry])}
                onToast={onToast}
              />
              <MeetingNightObservationCard
                state={state}
                scopedUnitId={unit.id}
                onUpdateSeason2Wave1={onUpdateSeason2Wave1}
                onToast={onToast}
              />
            </>
          )}

          <UnitMetricsTrendAndSparklineCard
            state={state}
            scopedUnitId={unit.id}
            onUpdateUnit={onUpdateUnit}
            onToast={onToast}
          />

          {onUpdateSeason2Wave3 && (
            <CubPackProgramAndBalooCoachingCard
              state={state}
              scopedUnitId={unit.id}
              onUpdateSeason2Wave3={onUpdateSeason2Wave3}
              onToast={onToast}
            />
          )}

          {onUpdateSeason2Wave4 && (
            <UnitOutdoorCamporeeReadinessCard
              state={state}
              scopedUnitId={unit.id}
              onUpdateSeason2Wave4={onUpdateSeason2Wave4}
              onToast={onToast}
            />
          )}

          <SmartCoachingSuggestionEngineCard
            state={state}
            scopedUnitId={unit.id}
            onStartCoachingContact={(uid, collaborativeGoal, followUpAction) =>
              onOpenContactLogger(uid, {
                goals: collaborativeGoal,
                followUp: followUpAction,
              })
            }
            onToast={onToast}
          />

          <UnitServicePlanBuilderCard
            state={state}
            selectedUnitId={unit.id}
            onSelectUnitId={(nextUid) => onSelectOrg(`unit:${nextUid}` as ActiveOrgSectionId)}
            onUpdateV400={onUpdateV400}
            onIncrementUspRecognitionCount={onIncrementUspRecognitionCount}
            onToast={onToast}
          />
        </div>
      )}

      {/* SUB-TAB 3: THIS UNIT'S CONFIDENTIAL COACHING & CONTACT HISTORY */}
      {subTab === 'history' && (
        <div className="space-y-5">
          <section className="fieldhouse-card p-5 space-y-2.5">
            <div className="flex items-center justify-between">
              <span className="text-xs font-extrabold uppercase tracking-wider text-amber-400">
                Confidential Commissioner Coaching Note ({badge})
              </span>
              <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                Never included in unit-facing exports
              </span>
            </div>
            {privacyBlurMode ? (
              <div className="rounded-xl bg-black/30 p-3 text-xs italic text-slate-400">
                {maskConfidentialText(unit.confidentialCoachingNote, true)}
              </div>
            ) : (
              <textarea
                rows={3}
                value={unit.confidentialCoachingNote}
                onChange={(e) =>
                  onUpdateUnit({ ...unit, confidentialCoachingNote: e.target.value })
                }
                placeholder="Private collaborative coaching reminders for this unit..."
                className="w-full rounded-xl border border-white/10 bg-black/25 p-3 text-xs leading-relaxed"
              />
            )}
          </section>

          <section className="fieldhouse-card p-5 space-y-3">
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-extrabold">
                {badge} Logged Contacts ({unitContacts.length})
              </h3>
              <button
                type="button"
                onClick={() => onOpenContactLogger(unit.id)}
                className="fh-btn-primary px-3 py-1.5 text-xs font-extrabold"
              >
                + Log Visit
              </button>
            </div>

            {unitContacts.length === 0 ? (
              <p className="text-xs py-4 text-center" style={{ color: 'var(--fh-ink-muted)' }}>
                No contacts logged yet for {badge}. Tap &ldquo;+ Log Visit&rdquo; above after your
                next touchpoint.
              </p>
            ) : (
              <div className="space-y-2.5">
                {unitContacts.map((c) => (
                  <div key={c.id} className="fieldhouse-subcard p-3.5 space-y-2">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <div className="text-xs font-extrabold">
                        {c.contactDate} • {c.contactFormat}
                      </div>
                      <div className="flex flex-wrap items-center gap-1.5">
                        <button
                          type="button"
                          onClick={() => onToggleContactSynced(c.id)}
                          className={`rounded-full px-2.5 py-0.5 text-[11px] font-extrabold ${
                            c.syncedToMyScouting
                              ? 'bg-emerald-500/20 text-emerald-300'
                              : 'bg-amber-500/20 text-amber-300'
                          }`}
                        >
                          {c.syncedToMyScouting ? '✓ Synced my.scouting' : 'Unsynced'}
                        </button>
                        {onEditContact && (
                          <button
                            type="button"
                            onClick={() => onEditContact(c)}
                            className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1 text-[11px] font-bold"
                          >
                            <Edit3 className="h-3 w-3" />
                            Edit
                          </button>
                        )}
                        {onDeleteContact && (
                          <button
                            type="button"
                            onClick={() => onDeleteContact(c.id)}
                            className="fh-btn-tonal inline-flex items-center gap-1 px-2 py-1 text-[11px] font-bold text-rose-300"
                            aria-label="Delete contact log"
                          >
                            <Trash2 className="h-3 w-3" />
                          </button>
                        )}
                        <button
                          type="button"
                          onClick={() => {
                            const formatted = formatContactForCommissionerTools(c);
                            navigator.clipboard?.writeText(formatted);
                            onToast('Copied entry for my.scouting Commissioner Tools');
                          }}
                          className="fh-btn-tonal inline-flex items-center gap-1 px-2.5 py-1 text-[11px] font-bold"
                        >
                          <ClipboardCopy className="h-3 w-3" />
                          Copy for my.scouting
                        </button>
                      </div>
                    </div>

                    {c.leadersSpokenWith && (
                      <div className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
                        <strong>Spoke with:</strong> {c.leadersSpokenWith}
                      </div>
                    )}
                    {c.strengthsObserved && (
                      <div className="text-xs">{c.strengthsObserved}</div>
                    )}
                    {c.collaborativeGoals && (
                      <div className="text-xs text-amber-200/90">
                        <strong>Goals:</strong> {c.collaborativeGoals}
                      </div>
                    )}
                    {c.followUpAction && (
                      <button
                        type="button"
                        onClick={() => onToggleFollowUpCompleted(c.id)}
                        className="text-left text-xs font-bold text-emerald-300"
                      >
                        {c.followUpCompleted ? '✓ ' : '☐ '}
                        Follow-up: {c.followUpAction}
                        {c.followUpDueDate ? ` (due ${c.followUpDueDate})` : ''}
                      </button>
                    )}
                  </div>
                ))}
              </div>
            )}
          </section>
        </div>
      )}
    </div>
  );
};
