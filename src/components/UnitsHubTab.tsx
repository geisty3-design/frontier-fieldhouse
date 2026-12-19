import React, { useEffect, useMemo, useState } from 'react';
import {
  Award,
  CalendarPlus,
  Check,
  ClipboardCopy,
  Edit3,
  FileText,
  Layers,
  MapPin,
  Minus,
  Navigation,
  Plus,
  Share2,
  Sparkles,
  UserPlus,
  X,
} from 'lucide-react';
import {
  AolCrossoverPipelineState,
  ChecklistItem,
  CommissionerRecognitionState,
  DroppedYouthOutreachState,
  FrontierUnit,
  ScouterProfileOverride,
  UnitContactEntry,
} from '../types';
import {
  ContactLoggerPrefill,
  formatContactForCommissionerTools,
} from './ContactLoggerModal';
import { buildIcsAndDownload, getDaysUntil, triggerHaptic } from './HeaderMilestones';
import { QrSheetPayload } from './QrAndReportModal';
import {
  buildGoogleMapsSearchUrl,
  COLLABORATIVE_COACHING_PLAYBOOKS,
  computeUnitScheduleInsights,
  DEFAULT_COMMISSIONER_RECOGNITION,
} from '../utils/coachingAndSchedule';
import {
  buildDetailedUnitAssessmentText,
  resolveActiveProfile,
} from '../utils/v220DefaultsAndHelpers';
import {
  cleanLeaderRole,
  cleanMeetingNight,
  isUnassignedLeaderName,
} from '../utils/workspaceMergeAndClean';
import {
  buildKey3WelcomeKitText,
  computeHealthTrendDelta,
  getEffectiveHealthHistory,
  maskConfidentialText,
  recordHealthSnapshot,
} from '../utils/v310Helpers';
import {
  ActionOverflowMenu,
  HealthRadarChart,
  HealthRing,
  HealthTrendSparkline,
  SegmentedSubNav,
  SwipeableUnitRow,
} from './ProUiPrimitives';
import { AolCrossoverAndTroopDirectoryCard } from './FieldhouseV310Widgets';

interface UnitsHubTabProps {
  units: FrontierUnit[];
  contacts: UnitContactEntry[];
  recognition?: CommissionerRecognitionState;
  profileOverride?: ScouterProfileOverride;
  privacyBlurMode?: boolean;
  nextRoundtableDate?: string;
  nextRoundtableLocation?: string;
  outreach: DroppedYouthOutreachState;
  aolCrossover?: AolCrossoverPipelineState;
  onUpdateAolCrossover?: (updated: AolCrossoverPipelineState) => void;
  renewalChecklist: ChecklistItem[];
  selectedUnitId?: string;
  onSelectUnitId?: (unitId: string) => void;
  onOpenContactLogger: (unitTarget: string, prefill?: ContactLoggerPrefill) => void;
  onUpdateUnit: (updated: FrontierUnit) => void;
  onUpdateRecognition: (updated: CommissionerRecognitionState) => void;
  onToggleContactSynced: (contactId: string) => void;
  onMarkAllContactsSynced: () => void;
  onUpdateOutreach: (updated: DroppedYouthOutreachState) => void;
  onToggleRenewalItem: (itemId: string) => void;
  onAddRenewalItem: (label: string, dueDate: string) => void;
  onOpenQrSheet: (payload: QrSheetPayload) => void;
  onOpenMonthlyReport: () => void;
  onToast: (msg: string) => void;
}

type UnitsSectionId = 'portfolio' | 'outreach' | 'recognition';
type PortfolioFilter = 'all' | 'packs' | 'troops' | 'needs-visit';
type DossierTabId = 'overview' | 'roster' | 'coaching' | 'history';

export function computeDaysSince(dateStr: string | null): number | null {
  if (!dateStr) return null;
  const now = new Date();
  const todayUtc = Date.UTC(now.getFullYear(), now.getMonth(), now.getDate());
  const [y, m, d] = dateStr.split('-').map(Number);
  const contactUtc = Date.UTC(y, (m || 1) - 1, d || 1);
  return Math.max(0, Math.round((todayUtc - contactUtc) / 86400000));
}

export const UnitsHubTab: React.FC<UnitsHubTabProps> = ({
  units,
  contacts,
  recognition,
  profileOverride,
  privacyBlurMode = false,
  nextRoundtableDate = '2nd Wednesday',
  nextRoundtableLocation = 'Frontier District Roundtable Venue',
  outreach,
  aolCrossover,
  onUpdateAolCrossover,
  renewalChecklist,
  selectedUnitId: controlledUnitId,
  onSelectUnitId,
  onOpenContactLogger,
  onUpdateUnit,
  onUpdateRecognition,
  onToggleContactSynced,
  onMarkAllContactsSynced,
  onUpdateOutreach,
  onToggleRenewalItem,
  onAddRenewalItem,
  onOpenQrSheet,
  onOpenMonthlyReport,
  onToast,
}) => {
  const [section, setSection] = useState<UnitsSectionId>('portfolio');
  const [filter, setFilter] = useState<PortfolioFilter>('all');
  const [internalUnitId, setInternalUnitId] = useState<string>(units[0]?.id || 'pack-358');
  const [mobileDrawerOpen, setMobileDrawerOpen] = useState<boolean>(false);
  const [dossierTab, setDossierTab] = useState<DossierTabId>('overview');
  const [editingRoster, setEditingRoster] = useState<boolean>(false);
  const [newChecklistLabel, setNewChecklistLabel] = useState('');
  const [newChecklistDate, setNewChecklistDate] = useState('');

  const selectedId = controlledUnitId || internalUnitId;
  const selectUnit = (id: string, openMobile = false) => {
    setInternalUnitId(id);
    onSelectUnitId?.(id);
    setEditingRoster(false);
    if (openMobile) setMobileDrawerOpen(true);
  };

  useEffect(() => {
    if (controlledUnitId) {
      setInternalUnitId(controlledUnitId);
    }
  }, [controlledUnitId]);

  const activeProfile = resolveActiveProfile(profileOverride);
  const rec = recognition || DEFAULT_COMMISSIONER_RECOGNITION;

  const currentYear = useMemo(() => {
    const years = contacts.map((c) => Number(c.contactDate.slice(0, 4))).filter(Boolean);
    return years.length > 0 ? Math.max(...years) : new Date().getFullYear();
  }, [contacts]);

  const unitMetrics = useMemo(() => {
    return units.map((u) => {
      const unitContacts = contacts
        .filter((c) => c.unitId === u.id)
        .sort((a, b) => b.contactDate.localeCompare(a.contactDate));
      const latest = unitContacts[0] ?? null;
      const daysSince = computeDaysSince(latest?.contactDate ?? null);
      const annualCount = unitContacts.filter((c) =>
        c.contactDate.startsWith(String(currentYear))
      ).length;
      return {
        unit: u,
        unitContacts,
        latest,
        daysSince,
        annualCount,
        needsVisit: daysSince === null || daysSince >= 25,
      };
    });
  }, [units, contacts, currentYear]);

  const filteredUnits = useMemo(() => {
    return unitMetrics.filter((m) => {
      if (filter === 'packs') return m.unit.unitType === 'Pack';
      if (filter === 'troops') return m.unit.unitType === 'Troop';
      if (filter === 'needs-visit') return m.needsVisit;
      return true;
    });
  }, [unitMetrics, filter]);

  const activeDossierMetric =
    unitMetrics.find((m) => m.unit.id === selectedId) || unitMetrics[0];

  const scheduleInsights = useMemo(
    () => computeUnitScheduleInsights(units, contacts),
    [units, contacts]
  );
  const recommendedNext = useMemo(
    () => [...scheduleInsights].sort((a, b) => b.priorityScore - a.priorityScore)[0] ?? null,
    [scheduleInsights]
  );

  const unsyncedContacts = useMemo(
    () =>
      contacts
        .filter((c) => !c.syncedToMyScouting)
        .sort((a, b) => b.contactDate.localeCompare(a.contactDate)),
    [contacts]
  );

  const needsVisitCount = unitMetrics.filter((m) => m.needsVisit).length;
  const currentUnder25Count = unitMetrics.length - needsVisitCount;
  const totalOutreachFamilies =
    outreach.activePaidRenewalNeedsSync +
    outreach.confirmedSteppingBackOrMoved +
    outreach.bouncedEmailsForPhoneText +
    outreach.awaitingReply;

  const handleBatchCopyUnsynced = async () => {
    if (unsyncedContacts.length === 0) return;
    const batchText = unsyncedContacts
      .map((c) =>
        formatContactForCommissionerTools({
          unitName: c.unitName,
          contactDate: c.contactDate,
          contactFormat: c.contactFormat,
          leadersSpokenWith: c.leadersSpokenWith,
          strengthsObserved: c.strengthsObserved,
          collaborativeGoals: c.collaborativeGoals,
          followUpAction: c.followUpAction,
          followUpDueDate: c.followUpDueDate,
        })
      )
      .join('\n\n====================================\n\n');
    try {
      await navigator.clipboard.writeText(batchText);
      onToast(`Copied ${unsyncedContacts.length} contact log(s) for my.scouting`);
    } catch {
      onToast('Clipboard unavailable');
    }
  };

  const renderDossierBody = (metric: (typeof unitMetrics)[number]) => {
    const { unit, unitContacts, daysSince, annualCount } = metric;
    const namedLeaders = unit.leaders.filter((l) => !isUnassignedLeaderName(l.name));
    const openLeaderSlots = unit.leaders.filter((l) => isUnassignedLeaderName(l.name));

    const openDetailedAssessment = () => {
      const text = buildDetailedUnitAssessmentText(unit, annualCount, activeProfile);
      navigator.clipboard?.writeText(text).catch(() => {});
      onOpenQrSheet({
        mode: 'report',
        title: `${unit.name} — Detailed Assessment & 30/60/90 Plan`,
        subtitle: `${unit.charteredOrg} • ${activeProfile.name}`,
        qrText: `${unit.name} Assessment (${annualCount}/${unit.annualTargetContacts} contacts)`,
        fullText: text,
      });
      onToast(`Generated ${unit.name} Detailed Assessment`);
    };

    return (
      <div className="space-y-4">
        {/* Clean Dossier Header: 1 Primary CTA + `⋯` Overflow */}
        <div className="flex items-start justify-between gap-3">
          <div className="min-w-0">
            <div className="flex items-center gap-2">
              <h3 className="text-xl font-extrabold tracking-tight">{unit.name}</h3>
              <span
                className={`rounded-full px-2.5 py-0.5 font-mono text-[11px] font-extrabold tabular-nums ${
                  daysSince === null || daysSince >= 35
                    ? 'bg-rose-500/20 text-rose-300'
                    : daysSince >= 25
                      ? 'bg-amber-500/20 text-amber-300'
                      : 'bg-emerald-500/20 text-emerald-300'
                }`}
              >
                {daysSince === null ? 'No log' : `${daysSince}d ago`}
              </span>
            </div>
            <p className="mt-0.5 text-xs truncate" style={{ color: 'var(--fh-ink-muted)' }}>
              {cleanMeetingNight(unit.meetingNight)} · {unit.meetingLocation}
            </p>
          </div>

          <div className="flex items-center gap-1.5 shrink-0">
            <button
              type="button"
              onClick={() => onOpenContactLogger(unit.id)}
              className="fh-btn-primary inline-flex h-9 items-center gap-1.5 px-3.5 text-xs"
            >
              <Plus className="h-3.5 w-3.5 stroke-[2.5]" />
              Log Visit
            </button>
            <ActionOverflowMenu
              ariaLabel={`${unit.name} actions`}
              items={[
                {
                  id: 'maps',
                  label: 'Navigate in Google Maps',
                  icon: <Navigation className="h-3.5 w-3.5" />,
                  onSelect: () => {
                    window.open(
                      buildGoogleMapsSearchUrl(unit.meetingAddress || unit.meetingLocation),
                      '_blank',
                      'noopener,noreferrer'
                    );
                  },
                },
                ...(unit.pairedGroup
                  ? [
                      {
                        id: 'paired',
                        label: `Log Paired ${unit.pairedGroup} Visit (Pack + Troop)`,
                        icon: <Layers className="h-3.5 w-3.5" />,
                        onSelect: () => onOpenContactLogger(`paired-${unit.pairedGroup}`),
                      },
                    ]
                  : []),
                {
                  id: 'assessment',
                  label: 'Detailed Assessment & 30/60/90 Plan',
                  icon: <FileText className="h-3.5 w-3.5" />,
                  onSelect: openDetailedAssessment,
                },
                {
                  id: 'ics',
                  label: 'Schedule Visit on Calendar (.ics)',
                  icon: <CalendarPlus className="h-3.5 w-3.5" />,
                  onSelect: () => {
                    const nextWk = new Date(Date.now() + 7 * 86400000)
                      .toISOString()
                      .slice(0, 10);
                    buildIcsAndDownload(
                      `Unit Visit — ${unit.name}`,
                      nextWk,
                      unit.confidentialCoachingNote,
                      unit.meetingLocation
                    );
                  },
                },
                {
                  id: 'edit',
                  label: editingRoster ? 'Done Editing Roster & COR' : 'Edit Roster, Venue & COR',
                  icon: <Edit3 className="h-3.5 w-3.5" />,
                  onSelect: () => {
                    setDossierTab('roster');
                    setEditingRoster((e) => !e);
                  },
                },
              ]}
            />
          </div>
        </div>

        {/* 4 Focused Dossier Sub-Tabs */}
        <SegmentedSubNav<DossierTabId>
          active={dossierTab}
          onSelect={setDossierTab}
          items={[
            { id: 'overview', label: 'Pulse' },
            { id: 'roster', label: 'Roster & COR', badge: namedLeaders.length },
            { id: 'coaching', label: 'Coaching' },
            { id: 'history', label: 'Logs', badge: unitContacts.length },
          ]}
        />

        {dossierTab === 'overview' && (() => {
          const hist = getEffectiveHealthHistory(unit);
          const delta = computeHealthTrendDelta(unit);
          return (
            <div className="space-y-4">
              <div className="fieldhouse-subcard p-4 space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span className="text-xs font-extrabold uppercase tracking-wider opacity-75">
                    90-Day Health Momentum
                  </span>
                  <HealthTrendSparkline
                    averages={hist.map((s) => s.average)}
                    delta={delta}
                    width={72}
                    height={22}
                  />
                </div>
                <HealthRadarChart
                  health={unit.health}
                  onChange={(nextHealth) =>
                    onUpdateUnit({
                      ...unit,
                      health: nextHealth,
                      healthHistory: recordHealthSnapshot(unit, nextHealth),
                      updatedAt: new Date().toISOString(),
                    })
                  }
                />
                <div className="flex flex-wrap items-center gap-2 pt-1 text-[11px] font-mono opacity-80">
                  {hist.slice(-4).map((snap) => (
                    <span key={snap.date} className="rounded-lg bg-black/15 px-2 py-0.5">
                      {snap.date}: <strong>{snap.average.toFixed(1)}</strong>
                    </span>
                  ))}
                </div>
              </div>

              <div className="grid grid-cols-2 gap-2.5 text-xs tabular-nums">
                <div className="fieldhouse-subcard p-3.5">
                  <span className="block text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                    {currentYear} Annual Contacts
                  </span>
                  <strong className="mt-0.5 block text-base font-extrabold">
                    {annualCount} / {unit.annualTargetContacts}
                  </strong>
                </div>
                <div className="fieldhouse-subcard p-3.5">
                  <span className="block text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                    Service Plan Check-Ins
                  </span>
                  <button
                    type="button"
                    onClick={() => {
                      const cur = rec.unitServicePlanCheckins[unit.id] ?? 0;
                      onUpdateRecognition({
                        ...rec,
                        unitServicePlanCheckins: {
                          ...rec.unitServicePlanCheckins,
                          [unit.id]: (cur + 1) % 3,
                        },
                      });
                    }}
                    className="mt-0.5 text-base font-extrabold underline-offset-4 hover:underline"
                    style={{ color: 'var(--fh-primary)' }}
                  >
                    {rec.unitServicePlanCheckins[unit.id] ?? 0} / 2 reviews
                  </button>
                </div>
              </div>

              <div className="flex flex-wrap items-center gap-2">
                <button
                  type="button"
                  onClick={() =>
                    onUpdateUnit({
                      ...unit,
                      calendarShared: unit.calendarShared === false,
                      updatedAt: new Date().toISOString(),
                    })
                  }
                  className={`rounded-full px-3 py-1.5 text-xs font-bold transition ${
                    unit.calendarShared !== false
                      ? 'bg-emerald-500/20 text-emerald-300'
                      : 'fieldhouse-subcard opacity-75'
                  }`}
                >
                  {unit.calendarShared !== false ? '✓ Calendar Shared' : 'Calendar Pending'}
                </button>
                <button
                  type="button"
                  onClick={() =>
                    onUpdateUnit({
                      ...unit,
                      budgetPlanReady: unit.budgetPlanReady === false,
                      updatedAt: new Date().toISOString(),
                    })
                  }
                  className={`rounded-full px-3 py-1.5 text-xs font-bold transition ${
                    unit.budgetPlanReady !== false
                      ? 'bg-emerald-500/20 text-emerald-300'
                      : 'fieldhouse-subcard opacity-75'
                  }`}
                >
                  {unit.budgetPlanReady !== false ? '✓ Budget Ready' : 'Budget Review'}
                </button>
                <button
                  type="button"
                  onClick={openDetailedAssessment}
                  className="fh-btn-tonal px-3 py-1.5 text-xs"
                >
                  30/60/90 Assessment
                </button>
              </div>
            </div>
          );
        })()}

        {dossierTab === 'roster' && (
          <div className="space-y-3">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <span className="text-xs font-bold" style={{ color: 'var(--fh-ink-muted)' }}>
                {unit.charteredOrg}
              </span>
              <div className="flex items-center gap-1.5">
                <button
                  type="button"
                  onClick={async () => {
                    const welcome = buildKey3WelcomeKitText(
                      unit,
                      nextRoundtableDate,
                      nextRoundtableLocation,
                      activeProfile
                    );
                    if (navigator.share) {
                      try {
                        await navigator.share({
                          title: `Welcome to ${unit.name} Leadership`,
                          text: welcome,
                        });
                        return;
                      } catch {
                        // fallback to clipboard
                      }
                    }
                    await navigator.clipboard?.writeText(welcome);
                    onToast(`Copied ${unit.name} Key-3 Welcome Kit`);
                  }}
                  className="fh-btn-primary inline-flex items-center gap-1.5 px-3 py-1.5 text-xs"
                >
                  <Share2 className="h-3.5 w-3.5" />
                  Welcome Kit
                </button>
                <button
                  type="button"
                  onClick={() => setEditingRoster((e) => !e)}
                  className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 text-xs"
                >
                  {editingRoster ? <Check className="h-3.5 w-3.5" /> : <Edit3 className="h-3.5 w-3.5" />}
                  {editingRoster ? 'Done' : 'Edit'}
                </button>
              </div>
            </div>

            {!editingRoster ? (
              <div className="space-y-2">
                {namedLeaders.map((ldr) => {
                  const yptOk = ldr.yptCurrent !== false;
                  const trainedOk = ldr.positionTrained !== false;
                  const weatherOk = Boolean(ldr.hazardousWeatherTrained);
                  const toggleFlag = (
                    flag: 'yptCurrent' | 'positionTrained' | 'hazardousWeatherTrained',
                    nextVal: boolean
                  ) => {
                    triggerHaptic(5);
                    onUpdateUnit({
                      ...unit,
                      leaders: unit.leaders.map((x) =>
                        x.id === ldr.id ? { ...x, [flag]: nextVal } : x
                      ),
                      updatedAt: new Date().toISOString(),
                    });
                  };

                  return (
                    <div
                      key={ldr.id}
                      className="fieldhouse-subcard px-3.5 py-2.5 text-xs space-y-2"
                    >
                      <div className="flex items-center justify-between gap-2">
                        <span className="font-semibold" style={{ color: 'var(--fh-ink-muted)' }}>
                          {cleanLeaderRole(ldr.role)}
                        </span>
                        <strong className="font-extrabold">{ldr.name}</strong>
                      </div>
                      <div className="flex flex-wrap items-center gap-1.5">
                        <button
                          type="button"
                          onClick={() => toggleFlag('yptCurrent', !yptOk)}
                          className={`rounded-full px-2 py-0.5 text-[10px] font-bold ${
                            yptOk
                              ? 'bg-emerald-500/20 text-emerald-300'
                              : 'bg-rose-500/20 text-rose-300'
                          }`}
                        >
                          {yptOk ? '✓ YPT Current' : '! YPT Due'}
                        </button>
                        <button
                          type="button"
                          onClick={() => toggleFlag('positionTrained', !trainedOk)}
                          className={`rounded-full px-2 py-0.5 text-[10px] font-bold ${
                            trainedOk
                              ? 'bg-emerald-500/20 text-emerald-300'
                              : 'bg-amber-500/20 text-amber-300'
                          }`}
                        >
                          {trainedOk ? '✓ Position Trained' : 'Training Needed'}
                        </button>
                        <button
                          type="button"
                          onClick={() => toggleFlag('hazardousWeatherTrained', !weatherOk)}
                          className={`rounded-full px-2 py-0.5 text-[10px] font-bold ${
                            weatherOk ? 'bg-sky-500/20 text-sky-300' : 'bg-black/20 opacity-75'
                          }`}
                        >
                          {weatherOk ? '✓ Hazardous Weather' : '+ Weather Mod'}
                        </button>
                      </div>
                    </div>
                  );
                })}

                {openLeaderSlots.length > 0 && (
                  <div className="flex flex-wrap gap-2 pt-1">
                    {openLeaderSlots.map((slot) => (
                      <button
                        key={slot.id}
                        type="button"
                        onClick={() => setEditingRoster(true)}
                        className="inline-flex items-center gap-1.5 rounded-full border border-dashed px-3 py-1.5 text-xs font-semibold opacity-75 hover:opacity-100"
                        style={{ borderColor: 'var(--fh-outline)' }}
                      >
                        <UserPlus className="h-3 w-3" />
                        Assign {cleanLeaderRole(slot.role)}
                      </button>
                    ))}
                  </div>
                )}

                <div className="fieldhouse-subcard p-3.5 text-xs space-y-1">
                  <div className="flex items-center justify-between">
                    <span style={{ color: 'var(--fh-ink-muted)' }}>Charter Rep (COR)</span>
                    <span className="font-bold">
                      {unit.corName?.trim() || (
                        <button
                          type="button"
                          onClick={() => setEditingRoster(true)}
                          className="underline opacity-75"
                        >
                          + Set COR
                        </button>
                      )}
                    </span>
                  </div>
                  {unit.lastCorCheckIn && (
                    <p className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                      Last COR touchpoint: {unit.lastCorCheckIn}
                    </p>
                  )}
                </div>
              </div>
            ) : (
              <div className="fieldhouse-subcard p-4 space-y-2.5">
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                  <input
                    type="text"
                    value={cleanMeetingNight(unit.meetingNight)}
                    onChange={(e) =>
                      onUpdateUnit({
                        ...unit,
                        meetingNight: e.target.value,
                        updatedAt: new Date().toISOString(),
                      })
                    }
                    placeholder="Meeting night & time"
                    className="fh-input text-xs"
                  />
                  <input
                    type="text"
                    value={unit.meetingLocation}
                    onChange={(e) =>
                      onUpdateUnit({
                        ...unit,
                        meetingLocation: e.target.value,
                        updatedAt: new Date().toISOString(),
                      })
                    }
                    placeholder="Meeting venue"
                    className="fh-input text-xs"
                  />
                </div>
                <input
                  type="text"
                  value={unit.meetingAddress || ''}
                  onChange={(e) =>
                    onUpdateUnit({
                      ...unit,
                      meetingAddress: e.target.value,
                      updatedAt: new Date().toISOString(),
                    })
                  }
                  placeholder="Street address for Google Maps"
                  className="fh-input w-full text-xs"
                />
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                  <input
                    type="text"
                    value={unit.corName || ''}
                    onChange={(e) =>
                      onUpdateUnit({
                        ...unit,
                        corName: e.target.value,
                        updatedAt: new Date().toISOString(),
                      })
                    }
                    placeholder="Chartered Org Rep (COR) name"
                    className="fh-input text-xs"
                  />
                  <input
                    type="date"
                    value={unit.lastCorCheckIn || ''}
                    onChange={(e) =>
                      onUpdateUnit({
                        ...unit,
                        lastCorCheckIn: e.target.value,
                        updatedAt: new Date().toISOString(),
                      })
                    }
                    className="fh-input text-xs"
                  />
                </div>

                <div className="space-y-2 pt-2" style={{ borderTop: '1px solid var(--fh-outline)' }}>
                  {unit.leaders.map((ldr) => (
                    <div key={ldr.id} className="grid grid-cols-12 gap-2">
                      <input
                        type="text"
                        value={cleanLeaderRole(ldr.role)}
                        onChange={(e) =>
                          onUpdateUnit({
                            ...unit,
                            leaders: unit.leaders.map((x) =>
                              x.id === ldr.id ? { ...x, role: e.target.value } : x
                            ),
                            updatedAt: new Date().toISOString(),
                          })
                        }
                        placeholder="Role"
                        className="fh-input col-span-5 text-xs"
                      />
                      <input
                        type="text"
                        value={isUnassignedLeaderName(ldr.name) ? '' : ldr.name}
                        onChange={(e) =>
                          onUpdateUnit({
                            ...unit,
                            leaders: unit.leaders.map((x) =>
                              x.id === ldr.id ? { ...x, name: e.target.value } : x
                            ),
                            updatedAt: new Date().toISOString(),
                          })
                        }
                        placeholder="Leader name"
                        className="fh-input col-span-7 text-xs"
                      />
                    </div>
                  ))}
                  <button
                    type="button"
                    onClick={() =>
                      onUpdateUnit({
                        ...unit,
                        leaders: [
                          ...unit.leaders,
                          {
                            id: `ldr-${Date.now()}`,
                            role: 'Key 3 / Committee',
                            name: '',
                            contactNote: '',
                          },
                        ],
                        updatedAt: new Date().toISOString(),
                      })
                    }
                    className="fh-btn-tonal inline-flex items-center gap-1.5 px-3 py-1.5 text-xs"
                  >
                    <UserPlus className="h-3.5 w-3.5" />
                    Add Role
                  </button>
                </div>
              </div>
            )}
          </div>
        )}

        {dossierTab === 'coaching' && (
          <div className="space-y-3">
            <div className="fieldhouse-subcard p-3.5 space-y-1.5">
              <label className="block text-[11px] font-bold" style={{ color: 'var(--fh-ink-muted)' }}>
                Private Coaching Focus
              </label>
              {privacyBlurMode ? (
                <p className="rounded-xl bg-amber-500/10 px-3 py-2 text-xs font-semibold text-amber-200">
                  {maskConfidentialText(unit.confidentialCoachingNote, true)}
                </p>
              ) : (
                <textarea
                  rows={2}
                  value={unit.confidentialCoachingNote}
                  onChange={(e) =>
                    onUpdateUnit({
                      ...unit,
                      confidentialCoachingNote: e.target.value,
                      updatedAt: new Date().toISOString(),
                    })
                  }
                  className="fh-input w-full text-xs"
                />
              )}
            </div>

            <div className="space-y-2">
              {COLLABORATIVE_COACHING_PLAYBOOKS.map((pb) => (
                <div key={pb.id} className="fieldhouse-subcard p-3.5 space-y-2">
                  <div className="flex items-start justify-between gap-2">
                    <div>
                      <span
                        className="text-[10px] font-extrabold uppercase tracking-wider"
                        style={{ color: 'var(--fh-primary)' }}
                      >
                        {pb.badge}
                      </span>
                      <h4 className="text-xs font-extrabold">{pb.title}</h4>
                    </div>
                    <div className="flex items-center gap-1.5 shrink-0">
                      <button
                        type="button"
                        onClick={() =>
                          onOpenContactLogger(unit.id, {
                            strengths: pb.strengthsPrompt,
                            goals: pb.collaborativeGoalPrompt,
                            followUp: pb.followUpPrompt,
                          })
                        }
                        className="fh-btn-primary px-3 py-1.5 text-[11px]"
                      >
                        Use Goal
                      </button>
                      <button
                        type="button"
                        onClick={async () => {
                          const txt = pb.buildLeaderNote(unit);
                          if (navigator.share) {
                            try {
                              await navigator.share({ title: unit.name, text: txt });
                              return;
                            } catch {
                              // fallback
                            }
                          }
                          await navigator.clipboard?.writeText(txt);
                          onToast('Copied leader note');
                        }}
                        className="fh-btn-tonal p-2"
                        aria-label="Share supportive leader note"
                      >
                        <Share2 className="h-3.5 w-3.5" />
                      </button>
                    </div>
                  </div>
                  <p className="text-xs leading-relaxed" style={{ color: 'var(--fh-ink-muted)' }}>
                    {pb.collaborativeGoalPrompt}
                  </p>
                </div>
              ))}
            </div>
          </div>
        )}

        {dossierTab === 'history' && (
          <div className="space-y-2">
            {unitContacts.length === 0 ? (
              <p className="fieldhouse-subcard p-5 text-center text-xs opacity-70">
                No logged visits yet for {unit.name}.
              </p>
            ) : (
              unitContacts.map((entry) => (
                <div key={entry.id} className="fieldhouse-subcard p-3.5 space-y-1.5 text-xs">
                  <div className="flex items-center justify-between gap-2">
                    <span className="font-mono font-bold tabular-nums">
                      {entry.contactDate} · {entry.contactFormat}
                    </span>
                    <div className="flex items-center gap-1.5">
                      <button
                        type="button"
                        onClick={() => onToggleContactSynced(entry.id)}
                        className={`rounded-full px-2.5 py-0.5 text-[11px] font-bold ${
                          entry.syncedToMyScouting
                            ? 'bg-emerald-500/20 text-emerald-300'
                            : 'bg-amber-500/20 text-amber-300'
                        }`}
                      >
                        {entry.syncedToMyScouting ? '✓ Synced' : 'Queue'}
                      </button>
                      <button
                        type="button"
                        onClick={async () => {
                          const text = formatContactForCommissionerTools({
                            unitName: entry.unitName,
                            contactDate: entry.contactDate,
                            contactFormat: entry.contactFormat,
                            leadersSpokenWith: entry.leadersSpokenWith,
                            strengthsObserved: entry.strengthsObserved,
                            collaborativeGoals: entry.collaborativeGoals,
                            followUpAction: entry.followUpAction,
                            followUpDueDate: entry.followUpDueDate,
                          });
                          await navigator.clipboard?.writeText(text);
                          onToast(`Copied ${entry.unitName} entry`);
                        }}
                        className="fh-btn-tonal p-1.5"
                        aria-label="Copy for my.scouting"
                      >
                        <ClipboardCopy className="h-3.5 w-3.5" />
                      </button>
                    </div>
                  </div>
                  <p className="font-semibold">With: {entry.leadersSpokenWith}</p>
                  <p style={{ color: 'var(--fh-ink-muted)' }}>
                    {maskConfidentialText(entry.collaborativeGoals, privacyBlurMode)}
                  </p>
                </div>
              ))
            )}
          </div>
        )}
      </div>
    );
  };

  return (
    <div className="space-y-5">
      {/* Top Sub-View Bar — Eliminates Vertical Scroll Wall */}
      <SegmentedSubNav<UnitsSectionId>
        active={section}
        onSelect={setSection}
        items={[
          { id: 'portfolio', label: '6-Unit Portfolio', badge: `${currentUnder25Count}/6` },
          { id: 'outreach', label: 'Outreach & Renewals', badge: totalOutreachFamilies },
          { id: 'recognition', label: 'Recognition' },
        ]}
      />

      {section === 'portfolio' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-start">
          {/* LEFT PANE: Single-Screen Scannable Unit List */}
          <div className="lg:col-span-6 space-y-3.5">
            {/* Compact Portfolio Strip */}
            <div className="fieldhouse-card p-4 space-y-3">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div className="flex items-center gap-1.5 overflow-x-auto no-scrollbar">
                  {(
                    [
                      { id: 'all', label: `All (${units.length})` },
                      { id: 'packs', label: 'Packs (4)' },
                      { id: 'troops', label: 'Troops (2)' },
                      { id: 'needs-visit', label: `Due (${needsVisitCount})` },
                    ] as { id: PortfolioFilter; label: string }[]
                  ).map((pill) => (
                    <button
                      key={pill.id}
                      type="button"
                      onClick={() => setFilter(pill.id)}
                      className={`rounded-full px-3 py-1.5 text-xs font-bold whitespace-nowrap transition ${
                        filter === pill.id ? 'fh-btn-primary' : 'fh-btn-tonal opacity-80'
                      }`}
                    >
                      {pill.label}
                    </button>
                  ))}
                </div>

                <ActionOverflowMenu
                  ariaLabel="Portfolio batch actions"
                  items={[
                    {
                      id: 'pair-358',
                      label: 'Log Paired 358 Visit (Pack + Troop)',
                      icon: <Layers className="h-3.5 w-3.5" />,
                      onSelect: () => onOpenContactLogger('paired-358'),
                    },
                    {
                      id: 'pair-585',
                      label: 'Log Paired 585 Visit (Pack + Troop)',
                      icon: <Layers className="h-3.5 w-3.5" />,
                      onSelect: () => onOpenContactLogger('paired-585'),
                    },
                    {
                      id: 'report',
                      label: 'Monthly Frontier District Report',
                      icon: <FileText className="h-3.5 w-3.5" />,
                      onSelect: onOpenMonthlyReport,
                    },
                  ]}
                />
              </div>

              {unsyncedContacts.length > 0 && (
                <div className="fieldhouse-subcard flex items-center justify-between gap-2 px-3.5 py-2.5 text-xs">
                  <span className="font-bold">
                    <span className="font-mono text-amber-300">{unsyncedContacts.length}</span>{' '}
                    unsynced my.scouting log(s)
                  </span>
                  <div className="flex items-center gap-1.5">
                    <button
                      type="button"
                      onClick={handleBatchCopyUnsynced}
                      className="fh-btn-primary px-3 py-1 text-[11px]"
                    >
                      Copy All
                    </button>
                    <button
                      type="button"
                      onClick={onMarkAllContactsSynced}
                      className="fh-btn-tonal px-2.5 py-1 text-[11px]"
                    >
                      Clear
                    </button>
                  </div>
                </div>
              )}

              {/* All 6 Units on One Single Screen */}
              <div className="space-y-2">
                {filteredUnits.map((m) => {
                  const { unit, daysSince, annualCount } = m;
                  const isSelected = unit.id === activeDossierMetric?.unit.id;
                  const dotColor =
                    daysSince === null || daysSince >= 35
                      ? 'bg-rose-400'
                      : daysSince >= 25
                        ? 'bg-amber-400'
                        : 'bg-emerald-400';

                  return (
                    <SwipeableUnitRow
                      key={unit.id}
                      selected={isSelected}
                      onSelect={() => selectUnit(unit.id, true)}
                      onSwipeRightLog={() => onOpenContactLogger(unit.id)}
                      onSwipeLeftMaps={() =>
                        window.open(
                          buildGoogleMapsSearchUrl(unit.meetingAddress || unit.meetingLocation),
                          '_blank',
                          'noopener,noreferrer'
                        )
                      }
                    >
                      <div className="flex items-center justify-between gap-3">
                        <div className="flex items-center gap-3 min-w-0">
                          <HealthRing health={unit.health} size={40} />
                          <div className="min-w-0">
                            <div className="flex flex-wrap items-center gap-2">
                              <span className="text-sm font-extrabold truncate">
                                {unit.name}
                              </span>
                              <span className="inline-flex items-center gap-1 font-mono text-[11px] font-bold tabular-nums opacity-85">
                                <span className={`h-2 w-2 rounded-full ${dotColor}`} />
                                {daysSince === null ? 'New' : `${daysSince}d`}
                              </span>
                              <HealthTrendSparkline
                                averages={getEffectiveHealthHistory(unit).map((s) => s.average)}
                                delta={computeHealthTrendDelta(unit)}
                                width={44}
                                height={16}
                              />
                            </div>
                            <p
                              className="truncate text-xs"
                              style={{ color: 'var(--fh-ink-muted)' }}
                            >
                              {cleanMeetingNight(unit.meetingNight)} · {annualCount}/
                              {unit.annualTargetContacts} yr
                            </p>
                          </div>
                        </div>

                        <button
                          type="button"
                          onClick={(e) => {
                            e.stopPropagation();
                            triggerHaptic(8);
                            onOpenContactLogger(unit.id);
                          }}
                          className="fh-btn-tonal shrink-0 px-3 py-1.5 text-xs"
                        >
                          + Log
                        </button>
                      </div>
                    </SwipeableUnitRow>
                  );
                })}
              </div>

              {recommendedNext && (
                <div className="flex items-center justify-between gap-2 pt-1 text-xs px-1">
                  <span style={{ color: 'var(--fh-ink-muted)' }}>
                    <Sparkles className="inline h-3.5 w-3.5 mr-1 text-amber-400" />
                    Suggested next: <strong style={{ color: 'var(--fh-ink)' }}>{recommendedNext.unit.name}</strong> (
                    {cleanMeetingNight(recommendedNext.unit.meetingNight)})
                  </span>
                  <a
                    href={buildGoogleMapsSearchUrl(
                      recommendedNext.unit.meetingAddress || recommendedNext.unit.meetingLocation
                    )}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="inline-flex items-center gap-1 font-bold hover:underline"
                    style={{ color: 'var(--fh-primary)' }}
                  >
                    <MapPin className="h-3 w-3" />
                    Maps
                  </a>
                </div>
              )}
            </div>
          </div>

          {/* RIGHT PANE (Desktop Pinned Live Unit Dossier) */}
          {activeDossierMetric && (
            <aside className="hidden lg:block lg:col-span-6 sticky top-20 fieldhouse-card p-5">
              {renderDossierBody(activeDossierMetric)}
            </aside>
          )}
        </div>
      )}

      {/* MOBILE SLIDE-UP UNIT DOSSIER SHEET (<1024px) */}
      {mobileDrawerOpen && activeDossierMetric && (
        <div
          className="fixed inset-0 z-50 flex items-end justify-center bg-black/65 backdrop-blur-sm lg:hidden"
          onClick={() => setMobileDrawerOpen(false)}
          role="dialog"
          aria-modal="true"
          aria-label={`${activeDossierMetric.unit.name} Dossier`}
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="fieldhouse-card max-h-[86vh] w-full overflow-y-auto rounded-b-none p-5 pb-10 space-y-3"
          >
            <div className="mx-auto h-1.5 w-12 rounded-full bg-white/20" />
            <div className="flex justify-end">
              <button
                type="button"
                onClick={() => setMobileDrawerOpen(false)}
                className="fh-btn-tonal inline-flex h-8 w-8 items-center justify-center"
                aria-label="Close dossier"
              >
                <X className="h-4 w-4" />
              </button>
            </div>
            {renderDossierBody(activeDossierMetric)}
          </div>
        </div>
      )}

      {/* SUB-VIEW 2: OUTREACH & RENEWALS */}
      {section === 'outreach' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
          <section className="lg:col-span-6 fieldhouse-card p-5 space-y-4">
            <div className="flex items-start justify-between gap-2">
              <div>
                <h3 className="text-lg font-extrabold">Dropped-Youth Family Outreach</h3>
                <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
                  Packs 307, 333, 358 &amp; 585 ·{' '}
                  <strong className="font-mono tabular-nums">{totalOutreachFamilies}</strong>{' '}
                  families contacted
                </p>
              </div>
              <div className="flex items-center gap-1.5">
                <button
                  type="button"
                  onClick={async () => {
                    const summary = [
                      `FRONTIER DROPPED-YOUTH OUTREACH (${outreach.lastUpdated})`,
                      `From: ${activeProfile.name} (${activeProfile.district})`,
                      `To: Andy Rimby & Abby Wertman`,
                      `Total Families Contacted: ${totalOutreachFamilies}`,
                      `• Active Paid Renewal Needing Council Roster Sync: ${outreach.activePaidRenewalNeedsSync}`,
                      `• Bounced Emails Queued for Phone/Text: ${outreach.bouncedEmailsForPhoneText}`,
                      `• Confirmed Stepping Back / Moved: ${outreach.confirmedSteppingBackOrMoved}`,
                      `• Awaiting Reply: ${outreach.awaitingReply}`,
                      outreach.initialsAndUnitNotes ? `\n${outreach.initialsAndUnitNotes}` : '',
                    ].join('\n');
                    await navigator.clipboard?.writeText(summary);
                    onToast('Copied summary for Andy Rimby & Abby Wertman');
                  }}
                  className="fh-btn-primary inline-flex h-9 items-center gap-1.5 px-3.5 text-xs"
                >
                  <ClipboardCopy className="h-3.5 w-3.5" />
                  Copy for Andy &amp; Abby
                </button>
              </div>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5 tabular-nums">
              {[
                {
                  key: 'activePaidRenewalNeedsSync' as const,
                  label: 'Paid · Needs Council Sync',
                  accent: 'text-emerald-400',
                },
                {
                  key: 'bouncedEmailsForPhoneText' as const,
                  label: 'Bounced · Phone/Text Queue',
                  accent: 'text-amber-300',
                },
                {
                  key: 'confirmedSteppingBackOrMoved' as const,
                  label: 'Stepped Back / Moved',
                  accent: '',
                },
                {
                  key: 'awaitingReply' as const,
                  label: 'Awaiting Family Reply',
                  accent: '',
                },
              ].map((bucket) => (
                <div
                  key={bucket.key}
                  className="fieldhouse-subcard flex items-center justify-between p-3.5"
                >
                  <div className="min-w-0 pr-2">
                    <span className="block text-xs font-semibold">{bucket.label}</span>
                    <strong className={`font-mono text-xl font-extrabold ${bucket.accent}`}>
                      {outreach[bucket.key]}
                    </strong>
                  </div>
                  <div className="flex items-center gap-1">
                    <button
                      type="button"
                      onClick={() =>
                        onUpdateOutreach({
                          ...outreach,
                          [bucket.key]: Math.max(0, outreach[bucket.key] - 1),
                          lastUpdated: new Date().toISOString().slice(0, 10),
                        })
                      }
                      className="fh-btn-tonal flex h-8 w-8 items-center justify-center"
                    >
                      <Minus className="h-3.5 w-3.5" />
                    </button>
                    <button
                      type="button"
                      onClick={() =>
                        onUpdateOutreach({
                          ...outreach,
                          [bucket.key]: outreach[bucket.key] + 1,
                          lastUpdated: new Date().toISOString().slice(0, 10),
                        })
                      }
                      className="fh-btn-primary flex h-8 w-8 items-center justify-center"
                    >
                      <Plus className="h-3.5 w-3.5" />
                    </button>
                  </div>
                </div>
              ))}
            </div>

            <textarea
              rows={2}
              value={outreach.initialsAndUnitNotes}
              onChange={(e) =>
                onUpdateOutreach({
                  ...outreach,
                  initialsAndUnitNotes: e.target.value,
                  lastUpdated: new Date().toISOString().slice(0, 10),
                })
              }
              placeholder="Aggregate unit follow-up notes"
              className="fh-input w-full text-xs"
            />
          </section>

          <section className="lg:col-span-6 fieldhouse-card p-5 space-y-4">
            <div>
              <h3 className="text-lg font-extrabold">2027 Renewal &amp; AOL Bridging</h3>
              <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
                Active registration Jan 1, 2027 · Common Feb 2028 cycle · AOL crossover
              </p>
            </div>

            <div className="space-y-2">
              {renewalChecklist.map((item) => (
                <label
                  key={item.id}
                  className="fieldhouse-subcard flex cursor-pointer items-start gap-3 p-3.5"
                >
                  <input
                    type="checkbox"
                    checked={item.completed}
                    onChange={() => onToggleRenewalItem(item.id)}
                    className="mt-0.5 h-4 w-4 rounded accent-amber-500"
                  />
                  <div className="min-w-0 flex-1 text-xs">
                    <div className="flex items-center justify-between gap-2">
                      <span className={`font-bold ${item.completed ? 'line-through opacity-55' : ''}`}>
                        {item.label}
                      </span>
                      {item.dueDate && (
                        <span className="font-mono text-[11px] opacity-75">{item.dueDate}</span>
                      )}
                    </div>
                    {item.detail && (
                      <p className="mt-0.5 text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                        {item.detail}
                      </p>
                    )}
                  </div>
                </label>
              ))}
            </div>

            <form
              onSubmit={(e) => {
                e.preventDefault();
                if (!newChecklistLabel.trim()) return;
                onAddRenewalItem(newChecklistLabel.trim(), newChecklistDate);
                setNewChecklistLabel('');
                setNewChecklistDate('');
              }}
              className="flex gap-2"
            >
              <input
                type="text"
                value={newChecklistLabel}
                onChange={(e) => setNewChecklistLabel(e.target.value)}
                placeholder="Add renewal or bridging task..."
                className="fh-input flex-1 text-xs"
              />
              <button type="submit" className="fh-btn-tonal px-4 text-xs">
                Add
              </button>
            </form>
          </section>

          {onUpdateAolCrossover && (
            <div className="lg:col-span-12">
              <AolCrossoverAndTroopDirectoryCard
                aolCrossover={aolCrossover}
                profile={activeProfile}
                onUpdateAolCrossover={onUpdateAolCrossover}
                onToast={onToast}
              />
            </div>
          )}
        </div>
      )}

      {/* SUB-VIEW 3: COMMISSIONER RECOGNITION */}
      {section === 'recognition' && (
        <section className="fieldhouse-card p-5 space-y-4">
          <div className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-2.5">
              <Award className="h-5 w-5" style={{ color: 'var(--fh-primary)' }} />
              <div>
                <h3 className="text-lg font-extrabold">
                  Award of Excellence &amp; Arrowhead Honor
                </h3>
                <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
                  5+ annual contacts · 2x Unit Service Plan reviews · 9+ Roundtables · Current YPT
                </p>
              </div>
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 text-xs tabular-nums">
            <div className="fieldhouse-subcard p-4 space-y-2">
              <span style={{ color: 'var(--fh-ink-muted)' }}>Roundtables Attended</span>
              <div className="flex items-center justify-between">
                <strong className="font-mono text-lg font-extrabold">
                  {rec.roundtablesAttendedThisYear} / 9+
                </strong>
                <div className="flex gap-1">
                  <button
                    type="button"
                    onClick={() =>
                      onUpdateRecognition({
                        ...rec,
                        roundtablesAttendedThisYear: Math.max(
                          0,
                          rec.roundtablesAttendedThisYear - 1
                        ),
                      })
                    }
                    className="fh-btn-tonal h-7 w-7 flex items-center justify-center"
                  >
                    <Minus className="h-3 w-3" />
                  </button>
                  <button
                    type="button"
                    onClick={() =>
                      onUpdateRecognition({
                        ...rec,
                        roundtablesAttendedThisYear: rec.roundtablesAttendedThisYear + 1,
                      })
                    }
                    className="fh-btn-primary h-7 w-7 flex items-center justify-center"
                  >
                    <Plus className="h-3 w-3" />
                  </button>
                </div>
              </div>
            </div>

            <div className="fieldhouse-subcard p-4 space-y-1.5">
              <span style={{ color: 'var(--fh-ink-muted)' }}>
                SAFEguarding / YPT ({getDaysUntil(rec.yptExpirationDate)}d)
              </span>
              <input
                type="date"
                value={rec.yptExpirationDate}
                onChange={(e) =>
                  onUpdateRecognition({ ...rec, yptExpirationDate: e.target.value })
                }
                className="fh-input w-full text-xs"
              />
            </div>

            <div className="fieldhouse-subcard p-4 space-y-1.5">
              <span style={{ color: 'var(--fh-ink-muted)' }}>Continuing Ed (CED / CCS)</span>
              <input
                type="date"
                value={rec.continuingEdDate}
                onChange={(e) =>
                  onUpdateRecognition({ ...rec, continuingEdDate: e.target.value })
                }
                className="fh-input w-full text-xs"
              />
            </div>
          </div>

          <div className="grid grid-cols-2 sm:grid-cols-3 gap-2">
            {units.map((u) => {
              const count = rec.unitServicePlanCheckins[u.id] ?? 0;
              return (
                <button
                  key={u.id}
                  type="button"
                  onClick={() =>
                    onUpdateRecognition({
                      ...rec,
                      unitServicePlanCheckins: {
                        ...rec.unitServicePlanCheckins,
                        [u.id]: (count + 1) % 3,
                      },
                    })
                  }
                  className="fieldhouse-subcard flex items-center justify-between px-3.5 py-2.5 text-xs font-bold"
                >
                  <span>{u.name}</span>
                  <span
                    className={`font-mono ${count >= 2 ? 'text-emerald-400' : 'opacity-75'}`}
                  >
                    {count}/2 USP
                  </span>
                </button>
              );
            })}
          </div>
        </section>
      )}
    </div>
  );
};
