import React, { useEffect, useMemo, useState } from 'react';
import {
  Award,
  CalendarPlus,
  Check,
  ClipboardCopy,
  Compass,
  Edit3,
  FileText,
  Layers,
  MapPin,
  Minus,
  Navigation,
  Plus,
  Share2,
  Sparkles,
  Table,
  Trash2,
  UserPlus,
  X,
} from 'lucide-react';
import {
  AolCrossoverPipelineState,
  ChecklistItem,
  CommissionerRecognitionState,
  DroppedYouthOutreachState,
  FieldOpsV370State,
  FieldhouseState,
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
  maskConfidentialText,
} from '../utils/v310Helpers';
import {
  ActionOverflowMenu,
  PhotoBannerStrip,
  PhotoStageHero,
  SegmentedSubNav,
  SwipeableUnitRow,
} from './ProUiPrimitives';
import {
  OfficialUnitMetricsPanel,
  UnitMetricsCompletionBadge,
} from './OfficialUnitMetricsPanel';
import { countEnteredUnitMetrics } from '../utils/officialUnitMetrics';
import { AolCrossoverAndTroopDirectoryCard } from './FieldhouseV310Widgets';
import { SixUnitExecutiveMatrixCard } from './FieldhouseV350Widgets';
import {
  AdultLeaderContactDock,
  CommissionerOpsDeckV360,
} from './FieldhouseV360Widgets';
import {
  AnnualServicePlan2027GridCard,
  Jan2027CutoverTriageCard,
} from './FieldhouseV370Widgets';
import { Wave2FollowUpAndYptRadarCard } from './Wave2CadenceModalsAndCards';
import {
  getActiveYearWindow,
  isContactInActiveWindow,
} from '../utils/v340Features';
import {
  defaultUnitPhotoPresetId,
  resolveUnitCoverPhoto,
} from '../utils/outdoorPhotoGallery';
import {
  ChangeCoverGlassPill,
  CoverPhotoPickerTarget,
} from './CoverPhotoPickerModal';

interface UnitsHubTabProps {
  fullState?: FieldhouseState;
  customCoverPhotos?: Record<string, string>;
  onOpenCoverPicker?: (target: CoverPhotoPickerTarget) => void;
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
  fieldOpsV370?: FieldOpsV370State;
  onUpdateFieldOpsV370?: (updated: FieldOpsV370State) => void;
  jumpTargetId?: string | null;
  renewalChecklist: ChecklistItem[];
  selectedUnitId?: string;
  onSelectUnitId?: (unitId: string) => void;
  onOpenContactLogger: (unitTarget: string, prefill?: ContactLoggerPrefill) => void;
  onEditContact?: (contact: UnitContactEntry) => void;
  onDeleteContact?: (contactId: string) => void;
  onUpdateUnit: (updated: FrontierUnit) => void;
  onReplaceUnits?: (updatedUnits: FrontierUnit[]) => void;
  onToggleFollowUpCompleted?: (contactId: string) => void;
  onUpdateRecognition: (updated: CommissionerRecognitionState) => void;
  onToggleContactSynced: (contactId: string) => void;
  onMarkAllContactsSynced: () => void;
  onUpdateOutreach: (updated: DroppedYouthOutreachState) => void;
  onToggleRenewalItem: (itemId: string) => void;
  onAddRenewalItem: (label: string, dueDate: string) => void;
  onOpenQrSheet: (payload: QrSheetPayload) => void;
  onOpenMonthlyReport: () => void;
  onOpenQuickUnitSetup?: (unitId: string) => void;
  onOpenMyScoutingQueue?: () => void;
  onOpenBatchMetricsModal?: () => void;
  onOpenParkingLotPrep?: (unitId: string) => void;
  onOpenDedicatedUnitWorkspace?: (unitId: string) => void;
  controlledSection?: UnitsSectionId;
  hideSubNav?: boolean;
  hideHero?: boolean;
  hideStackedExtras?: boolean;
  onToast: (msg: string) => void;
}

export type UnitsSectionId = 'portfolio' | 'matrix' | 'outreach' | 'recognition';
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
  fullState,
  customCoverPhotos,
  onOpenCoverPicker,
  units,
  contacts,
  recognition,
  profileOverride,
  privacyBlurMode = false,
  nextRoundtableDate = '2nd Wednesday',
  nextRoundtableLocation = 'Christ Lutheran Church, 325 Covered Bridge Rd, Oley, PA 19547',
  outreach,
  aolCrossover,
  onUpdateAolCrossover,
  fieldOpsV370,
  onUpdateFieldOpsV370,
  jumpTargetId,
  renewalChecklist,
  selectedUnitId: controlledUnitId,
  onSelectUnitId,
  onOpenContactLogger,
  onEditContact,
  onDeleteContact,
  onUpdateUnit,
  onReplaceUnits,
  onToggleFollowUpCompleted,
  onUpdateRecognition,
  onToggleContactSynced,
  onMarkAllContactsSynced,
  onUpdateOutreach,
  onToggleRenewalItem,
  onAddRenewalItem,
  onOpenQrSheet,
  onOpenMonthlyReport,
  onOpenQuickUnitSetup,
  onOpenMyScoutingQueue,
  onOpenBatchMetricsModal,
  onOpenParkingLotPrep,
  onOpenDedicatedUnitWorkspace,
  controlledSection,
  hideSubNav = false,
  hideHero = false,
  hideStackedExtras = false,
  onToast,
}) => {
  const [section, setSection] = useState<UnitsSectionId>(controlledSection || 'portfolio');
  const [filter, setFilter] = useState<PortfolioFilter>('all');
  const [internalUnitId, setInternalUnitId] = useState<string>(units[0]?.id || 'pack-358');
  const [mobileDrawerOpen, setMobileDrawerOpen] = useState<boolean>(false);
  const [dossierTab, setDossierTab] = useState<DossierTabId>('overview');
  const [editingRoster, setEditingRoster] = useState<boolean>(false);
  const [editingCoachingNote, setEditingCoachingNote] = useState<boolean>(false);
  const [editingOutreachNote, setEditingOutreachNote] = useState<boolean>(false);
  const [editingRecDates, setEditingRecDates] = useState<boolean>(false);
  const [newChecklistLabel, setNewChecklistLabel] = useState('');

  const selectedId = controlledUnitId || internalUnitId;
  const selectUnit = (id: string, openMobile = false) => {
    setInternalUnitId(id);
    onSelectUnitId?.(id);
    setEditingRoster(false);
    setEditingCoachingNote(false);
    if (openMobile) setMobileDrawerOpen(true);
  };

  useEffect(() => {
    if (controlledUnitId) {
      setInternalUnitId(controlledUnitId);
    }
  }, [controlledUnitId]);

  useEffect(() => {
    if (controlledSection) {
      setSection(controlledSection);
    }
  }, [controlledSection]);

  useEffect(() => {
    if (!jumpTargetId) return;
    const baseId = jumpTargetId.split(':')[0];
    if (baseId === 'v370-cutover' || baseId === 'v370-pacing-2027') {
      setSection('portfolio');
    }
  }, [jumpTargetId]);

  const activeProfile = resolveActiveProfile(profileOverride);
  const rec = recognition || DEFAULT_COMMISSIONER_RECOGNITION;

  const activeYearWindow = useMemo(
    () => getActiveYearWindow(contacts, Boolean(rec.useScoutingYear)),
    [contacts, rec.useScoutingYear]
  );

  const unitMetrics = useMemo(() => {
    return units.map((u) => {
      const unitContacts = contacts
        .filter((c) => c.unitId === u.id)
        .sort((a, b) => b.contactDate.localeCompare(a.contactDate));
      const latest = unitContacts[0] ?? null;
      const daysSince = computeDaysSince(latest?.contactDate ?? null);
      const annualCount = unitContacts.filter((c) =>
        isContactInActiveWindow(c.contactDate, activeYearWindow)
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
  }, [units, contacts, activeYearWindow]);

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
  const fivePlusCount = unitMetrics.filter(
    (m) => m.annualCount >= m.unit.annualTargetContacts
  ).length;
  const totalEnteredUnitMetrics = useMemo(
    () => units.reduce((acc, u) => acc + countEnteredUnitMetrics(u), 0),
    [units]
  );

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
    const uspCount = rec.unitServicePlanCheckins[unit.id] ?? 0;

    const openDetailedAssessment = () => {
      const text = buildDetailedUnitAssessmentText(unit, annualCount, activeProfile);
      navigator.clipboard?.writeText(text).catch(() => {});
      onOpenQrSheet({
        mode: 'report',
        title: `${unit.name} — 30/60/90 Assessment`,
        subtitle: `${unit.charteredOrg} • ${activeProfile.name}`,
        qrText: `${unit.name} Assessment (${annualCount}/${unit.annualTargetContacts} contacts)`,
        fullText: text,
      });
      onToast(`Generated ${unit.name} Detailed Assessment`);
    };

    return (
      <div>
        {/* Photographic Dossier Cover — Flush Full-Bleed */}
        <PhotoBannerStrip
          imageSrc={resolveUnitCoverPhoto(unit, customCoverPhotos ?? fullState?.customCoverPhotos)}
          imageAlt={`${unit.name} outdoor backdrop`}
          badge={daysSince === null ? 'FIRST VISIT' : `${daysSince}D AGO · ${annualCount}/${unit.annualTargetContacts} YR`}
          title={unit.name}
          subtitle={`${cleanMeetingNight(unit.meetingNight)} · ${unit.meetingLocation}`}
          heightClass="h-40 sm:h-44"
          rightSlot={
            <div className="flex items-center gap-2">
              {onOpenCoverPicker && (
                <ChangeCoverGlassPill
                  onClick={() =>
                    onOpenCoverPicker({
                      coverKey: `unit:${unit.id}`,
                      title: unit.name,
                      fallbackPresetId: defaultUnitPhotoPresetId(unit.id, unit.unitType),
                    })
                  }
                />
              )}
              <button
                type="button"
                onClick={() => onOpenContactLogger(unit.id)}
                className="fh-btn-primary inline-flex h-9 items-center gap-1.5 px-3.5 text-xs shadow"
              >
                <Plus className="h-3.5 w-3.5" />
                Log Visit
              </button>
              <ActionOverflowMenu
                ariaLabel={`${unit.name} actions`}
                items={[
                  ...(onOpenDedicatedUnitWorkspace
                    ? [
                        {
                          id: 'dedicated-ws',
                          label: `Open ${unit.name} Full Workspace`,
                          icon: <Compass className="h-3.5 w-3.5" />,
                          onSelect: () => {
                            setMobileDrawerOpen(false);
                            onOpenDedicatedUnitWorkspace(unit.id);
                          },
                        },
                      ]
                    : []),
                  {
                    id: 'maps',
                    label: 'Navigate in Google Maps',
                    icon: <Navigation className="h-3.5 w-3.5" />,
                    onSelect: () =>
                      window.open(
                        buildGoogleMapsSearchUrl(unit.meetingAddress || unit.meetingLocation),
                        '_blank',
                        'noopener,noreferrer'
                      ),
                  },
                  ...(onOpenParkingLotPrep
                    ? [
                        {
                          id: 'parking-prep',
                          label: 'Parking-Lot Visit Prep Card',
                          icon: <Sparkles className="h-3.5 w-3.5" />,
                          onSelect: () => onOpenParkingLotPrep(unit.id),
                        },
                      ]
                    : []),
                  ...(unit.pairedGroup
                    ? [
                        {
                          id: 'paired',
                          label: `Log Paired ${unit.pairedGroup} Visit`,
                          icon: <Layers className="h-3.5 w-3.5" />,
                          onSelect: () => onOpenContactLogger(`paired-${unit.pairedGroup}`),
                        },
                      ]
                    : []),
                  {
                    id: 'assess',
                    label: '30/60/90 Assessment & QR',
                    icon: <FileText className="h-3.5 w-3.5" />,
                    onSelect: openDetailedAssessment,
                  },
                  {
                    id: 'ics',
                    label: 'Add Visit to Calendar (.ics)',
                    icon: <CalendarPlus className="h-3.5 w-3.5" />,
                    onSelect: () => {
                      const nextWeek = new Date(Date.now() + 7 * 86400000)
                        .toISOString()
                        .slice(0, 10);
                      buildIcsAndDownload(
                        `Unit Visit — ${unit.name}`,
                        nextWeek,
                        `${cleanMeetingNight(unit.meetingNight)} @ ${unit.meetingLocation}`,
                        unit.meetingAddress || unit.meetingLocation
                      );
                      onToast(`Downloaded ${unit.name} .ics`);
                    },
                  },
                  {
                    id: 'edit',
                    label: 'Edit Roster, Venue & COR',
                    icon: <Edit3 className="h-3.5 w-3.5" />,
                    onSelect: () => {
                      setDossierTab('roster');
                      setEditingRoster(true);
                    },
                  },
                ]}
              />
            </div>
          }
        />

        <div className="p-6 sm:p-7 space-y-5">
        {/* Focused 4-Tab Dossier Switcher */}
        <SegmentedSubNav<DossierTabId>
          active={dossierTab}
          onSelect={setDossierTab}
          items={[
            {
              id: 'overview',
              label: 'Unit Metrics',
              badge: countEnteredUnitMetrics(unit) || undefined,
            },
            { id: 'roster', label: 'Roster', badge: namedLeaders.length },
            { id: 'coaching', label: 'Coaching' },
            { id: 'history', label: 'Logs', badge: unitContacts.length },
          ]}
        />

        {dossierTab === 'overview' && (
          <div className="space-y-3">
            <div className="fieldhouse-subcard p-4">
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
                  onOpenQuickUnitSetup ? () => onOpenQuickUnitSetup(unit.id) : undefined
                }
                onToast={onToast}
              />
            </div>

            <div className="flex flex-wrap items-center gap-2 text-xs">
              <button
                type="button"
                onClick={() =>
                  onUpdateUnit({
                    ...unit,
                    calendarShared: unit.calendarShared === false ? true : false,
                    updatedAt: new Date().toISOString(),
                  })
                }
                className={`rounded-full px-3 py-1.5 font-bold ${
                  unit.calendarShared !== false
                    ? 'bg-emerald-500/15 text-emerald-300'
                    : 'fieldhouse-subcard opacity-75'
                }`}
              >
                {unit.calendarShared !== false ? '✓ Calendar' : 'Calendar'}
              </button>
              <button
                type="button"
                onClick={() =>
                  onUpdateUnit({
                    ...unit,
                    budgetPlanReady: unit.budgetPlanReady === false ? true : false,
                    updatedAt: new Date().toISOString(),
                  })
                }
                className={`rounded-full px-3 py-1.5 font-bold ${
                  unit.budgetPlanReady !== false
                    ? 'bg-emerald-500/15 text-emerald-300'
                    : 'fieldhouse-subcard opacity-75'
                }`}
              >
                {unit.budgetPlanReady !== false ? '✓ Budget' : 'Budget'}
              </button>
              <button
                type="button"
                onClick={() =>
                  onUpdateRecognition({
                    ...rec,
                    unitServicePlanCheckins: {
                      ...rec.unitServicePlanCheckins,
                      [unit.id]: (uspCount + 1) % 3,
                    },
                  })
                }
                className="fieldhouse-subcard px-3 py-1.5 font-mono font-bold"
              >
                USP {uspCount}/2
              </button>
              <button
                type="button"
                onClick={openDetailedAssessment}
                className="fh-btn-tonal ml-auto px-3 py-1.5 text-xs"
              >
                30/60/90 Plan
              </button>
            </div>
          </div>
        )}

        {dossierTab === 'roster' && (
          <div className="space-y-3">
            <div className="flex items-center justify-between gap-2">
              <span className="truncate text-xs font-semibold" style={{ color: 'var(--fh-ink-muted)' }}>
                {unit.charteredOrg}
              </span>
              <div className="flex items-center gap-1.5 shrink-0">
                <button
                  type="button"
                  onClick={async () => {
                    const welcome = buildKey3WelcomeKitText(
                      unit,
                      nextRoundtableDate,
                      nextRoundtableLocation,
                      activeProfile
                    );
                    await navigator.clipboard?.writeText(welcome);
                    onToast(`Copied ${unit.name} Welcome Kit`);
                  }}
                  className="fh-btn-primary inline-flex items-center gap-1 px-3 py-1.5 text-[11px]"
                >
                  <ClipboardCopy className="h-3 w-3" />
                  Welcome Kit
                </button>
                <button
                  type="button"
                  onClick={() => setEditingRoster((e) => !e)}
                  className="fh-btn-tonal inline-flex items-center gap-1 px-3 py-1.5 text-xs"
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
                      className="fieldhouse-subcard px-3.5 py-2.5 text-xs space-y-1.5"
                    >
                      <div className="flex flex-wrap items-center justify-between gap-2">
                        <div>
                          <strong className="font-extrabold block">{ldr.name}</strong>
                          <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                            {cleanLeaderRole(ldr.role)}
                          </span>
                        </div>
                        <div className="flex items-center gap-1">
                          <button
                            type="button"
                            onClick={() => toggleFlag('yptCurrent', !yptOk)}
                            className={`rounded-full px-2 py-0.5 text-[10px] font-bold ${
                              yptOk
                                ? 'bg-emerald-500/20 text-emerald-300'
                                : 'bg-rose-500/20 text-rose-300'
                            }`}
                          >
                            {yptOk ? '✓ YPT' : '! YPT'}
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
                            {trainedOk ? '✓ Trained' : 'Train'}
                          </button>
                          <button
                            type="button"
                            onClick={() => toggleFlag('hazardousWeatherTrained', !weatherOk)}
                            className={`rounded-full px-2 py-0.5 text-[10px] font-bold ${
                              weatherOk ? 'bg-sky-500/20 text-sky-300' : 'bg-black/20 opacity-70'
                            }`}
                          >
                            {weatherOk ? '✓ Weather' : 'Weather'}
                          </button>
                        </div>
                      </div>
                      <AdultLeaderContactDock
                        unit={unit}
                        leader={ldr}
                        commissionerName={activeProfile.name}
                        onToast={onToast}
                      />
                    </div>
                  );
                })}

                {openLeaderSlots.length > 0 && (
                  <div className="flex flex-wrap gap-1.5">
                    {openLeaderSlots.map((slot) => (
                      <button
                        key={slot.id}
                        type="button"
                        onClick={() => setEditingRoster(true)}
                        className="inline-flex items-center gap-1 rounded-full border border-dashed px-3 py-1 text-[11px] font-semibold opacity-75 hover:opacity-100"
                        style={{ borderColor: 'var(--fh-outline)' }}
                      >
                        <UserPlus className="h-3 w-3" />
                        {cleanLeaderRole(slot.role)}
                      </button>
                    ))}
                  </div>
                )}

                <div className="fieldhouse-subcard px-3.5 py-2.5 text-xs flex flex-wrap items-center justify-between gap-2">
                  <span style={{ color: 'var(--fh-ink-muted)' }}>Charter Rep (COR)</span>
                  <span className="font-bold">
                    {unit.corName?.trim() || (
                      <button
                        type="button"
                        onClick={() => setEditingRoster(true)}
                        className="underline opacity-75"
                      >
                        + Assign COR
                      </button>
                    )}
                  </span>
                </div>

                {((unit.youthMemberCount ?? 0) > 0 || Boolean(unit.charterExpiresOn?.trim())) && (
                  <div className="fieldhouse-subcard px-3.5 py-2 text-xs flex flex-wrap items-center justify-between gap-2">
                    {(unit.youthMemberCount ?? 0) > 0 && (
                      <span>
                        Registered Youth (Aggregate):{' '}
                        <strong className="font-mono">{unit.youthMemberCount}</strong>
                      </span>
                    )}
                    {unit.charterExpiresOn?.trim() && (
                      <span className="font-mono" style={{ color: 'var(--fh-primary)' }}>
                        Renewal: {unit.charterExpiresOn}
                      </span>
                    )}
                  </div>
                )}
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
                    placeholder="Meeting night"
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
                    placeholder="Venue"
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
                  placeholder="Street address for Maps"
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
                    placeholder="COR name"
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
                    title="Last COR Check-In"
                    className="fh-input text-xs"
                  />
                </div>
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                  <label className="text-[11px] space-y-1">
                    <span style={{ color: 'var(--fh-ink-muted)' }}>Unit Renewal Target Date</span>
                    <input
                      type="date"
                      value={unit.charterExpiresOn || ''}
                      onChange={(e) =>
                        onUpdateUnit({
                          ...unit,
                          charterExpiresOn: e.target.value,
                          updatedAt: new Date().toISOString(),
                        })
                      }
                      className="fh-input w-full text-xs"
                    />
                  </label>
                  <label className="text-[11px] space-y-1">
                    <span style={{ color: 'var(--fh-ink-muted)' }}>Registered Youth Count (Aggregate)</span>
                    <input
                      type="number"
                      min={0}
                      value={unit.youthMemberCount ?? ''}
                      onChange={(e) =>
                        onUpdateUnit({
                          ...unit,
                          youthMemberCount:
                            e.target.value === '' ? undefined : Math.max(0, Number(e.target.value) || 0),
                          updatedAt: new Date().toISOString(),
                        })
                      }
                      placeholder="0"
                      className="fh-input w-full text-xs"
                    />
                  </label>
                </div>

                <div className="space-y-3 pt-2" style={{ borderTop: '1px solid var(--fh-outline)' }}>
                  {unit.leaders.map((ldr) => (
                    <div
                      key={ldr.id}
                      className="rounded-2xl p-2.5 space-y-2"
                      style={{ backgroundColor: 'var(--fh-surface-low)' }}
                    >
                      <div className="grid grid-cols-12 gap-2">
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
                      <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
                        <input
                          type="tel"
                          value={ldr.phone || ''}
                          onChange={(e) =>
                            onUpdateUnit({
                              ...unit,
                              leaders: unit.leaders.map((x) =>
                                x.id === ldr.id ? { ...x, phone: e.target.value } : x
                              ),
                              updatedAt: new Date().toISOString(),
                            })
                          }
                          placeholder="Adult mobile"
                          className="fh-input text-xs"
                        />
                        <input
                          type="email"
                          value={ldr.email || ''}
                          onChange={(e) =>
                            onUpdateUnit({
                              ...unit,
                              leaders: unit.leaders.map((x) =>
                                x.id === ldr.id ? { ...x, email: e.target.value } : x
                              ),
                              updatedAt: new Date().toISOString(),
                            })
                          }
                          placeholder="Adult email"
                          className="fh-input text-xs"
                        />
                        <input
                          type="date"
                          value={ldr.yptExpiresOn || ''}
                          onChange={(e) =>
                            onUpdateUnit({
                              ...unit,
                              leaders: unit.leaders.map((x) =>
                                x.id === ldr.id ? { ...x, yptExpiresOn: e.target.value } : x
                              ),
                              updatedAt: new Date().toISOString(),
                            })
                          }
                          title="Adult SAFEguarding / YPT Expiration Date"
                          className="fh-input text-xs"
                        />
                      </div>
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
            <div className="fieldhouse-subcard p-3.5 space-y-2">
              <div className="flex items-center justify-between">
                <span className="text-[11px] font-bold uppercase tracking-wider text-amber-300">
                  Confidential Focus
                </span>
                {!privacyBlurMode && (
                  <button
                    type="button"
                    onClick={() => setEditingCoachingNote((v) => !v)}
                    className="fh-btn-tonal inline-flex h-6 w-6 items-center justify-center"
                    aria-label="Edit coaching focus"
                  >
                    {editingCoachingNote ? <Check className="h-3 w-3" /> : <Edit3 className="h-3 w-3" />}
                  </button>
                )}
              </div>
              {privacyBlurMode ? (
                <p className="text-xs font-semibold text-amber-200/90">
                  {maskConfidentialText(unit.confidentialCoachingNote, true)}
                </p>
              ) : editingCoachingNote ? (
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
              ) : (
                <p className="text-xs leading-relaxed">
                  {unit.confidentialCoachingNote}
                </p>
              )}
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
              {COLLABORATIVE_COACHING_PLAYBOOKS.map((pb) => (
                <div
                  key={pb.id}
                  className="fieldhouse-subcard p-3 flex flex-col justify-between gap-2.5"
                >
                  <div>
                    <span
                      className="text-[10px] font-extrabold uppercase tracking-wider"
                      style={{ color: 'var(--fh-primary)' }}
                    >
                      {pb.badge}
                    </span>
                    <h4 className="text-xs font-extrabold leading-snug">{pb.title}</h4>
                  </div>
                  <div className="flex items-center gap-1.5">
                    <button
                      type="button"
                      onClick={() =>
                        onOpenContactLogger(unit.id, {
                          strengths: pb.strengthsPrompt,
                          goals: pb.collaborativeGoalPrompt,
                          followUp: pb.followUpPrompt,
                        })
                      }
                      className="fh-btn-primary flex-1 py-1.5 text-[11px]"
                    >
                      Log Goal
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
                      className="fh-btn-tonal p-1.5"
                      aria-label="Share leader note"
                    >
                      <Share2 className="h-3.5 w-3.5" />
                    </button>
                  </div>
                </div>
              ))}
            </div>
          </div>
        )}

        {dossierTab === 'history' && (
          <div className="space-y-2">
            {unitContacts.length === 0 ? (
              <p className="fieldhouse-subcard p-5 text-center text-xs opacity-70">
                No visits logged yet.
              </p>
            ) : (
              unitContacts.map((entry) => (
                <div key={entry.id} className="fieldhouse-subcard p-3 space-y-1 text-xs">
                  <div className="flex items-center justify-between gap-2">
                    <span className="font-mono font-bold tabular-nums">
                      {entry.contactDate} · {entry.contactFormat}
                    </span>
                    <div className="flex items-center gap-1.5">
                      <button
                        type="button"
                        onClick={() => onToggleContactSynced(entry.id)}
                        className={`rounded-full px-2 py-0.5 text-[10px] font-bold ${
                          entry.syncedToMyScouting
                            ? 'bg-emerald-500/20 text-emerald-300'
                            : 'bg-amber-500/20 text-amber-300'
                        }`}
                      >
                        {entry.syncedToMyScouting ? '✓ Synced' : 'Queue'}
                      </button>
                      {onEditContact && (
                        <button
                          type="button"
                          onClick={() => onEditContact(entry)}
                          className="fh-btn-tonal p-1.5"
                          aria-label="Edit contact log"
                        >
                          <Edit3 className="h-3 w-3" />
                        </button>
                      )}
                      {onDeleteContact && (
                        <button
                          type="button"
                          onClick={() => onDeleteContact(entry.id)}
                          className="fh-btn-tonal p-1.5 text-rose-300"
                          aria-label="Delete contact log"
                        >
                          <Trash2 className="h-3 w-3" />
                        </button>
                      )}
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
                        <ClipboardCopy className="h-3 w-3" />
                      </button>
                    </div>
                  </div>
                  <p className="font-semibold truncate">{entry.leadersSpokenWith}</p>
                  <p className="line-clamp-2" style={{ color: 'var(--fh-ink-muted)' }}>
                    {maskConfidentialText(entry.collaborativeGoals, privacyBlurMode)}
                  </p>
                </div>
              ))
            )}
          </div>
        )}
        </div>
      </div>
    );
  };

  return (
    <div className="space-y-7">
      {!hideHero && (
        <PhotoStageHero
          imageSrc="./images/frontier-ridge.jpg"
          imageAlt="Golden sunrise mist rising over Hawk Mountain pine ridges"
          eyebrow={`${activeProfile.district} · ${activeProfile.council}`}
          title="Frontier Unit Fieldhouse"
          subtitle={
            recommendedNext
              ? `Next up: ${recommendedNext.unit.name} (${cleanMeetingNight(recommendedNext.unit.meetingNight)})`
              : 'Packs 307 · 333 · 358 · 585 & Troops 358 · 585'
          }
          primaryAction={{
            label: 'Log Visit',
            icon: <Plus className="h-3.5 w-3.5" />,
            onClick: () => onOpenContactLogger(activeDossierMetric?.unit.id || 'pack-358'),
          }}
          stats={[
            {
              label: 'Current',
              value: `${currentUnder25Count}/6`,
              accent: currentUnder25Count >= 5 ? 'emerald' : 'amber',
            },
            { label: 'Unit Metrics', value: `${totalEnteredUnitMetrics}/36` },
            { label: '5+ Goal', value: `${fivePlusCount}/6`, accent: 'emerald' },
          ]}
        />
      )}

      {!hideSubNav && (
        <SegmentedSubNav<UnitsSectionId>
          active={section}
          onSelect={setSection}
          items={[
            { id: 'portfolio', label: '6 Units', badge: `${currentUnder25Count}/6` },
            { id: 'matrix', label: 'Matrix' },
            { id: 'outreach', label: 'Outreach & AOL', badge: totalOutreachFamilies },
            { id: 'recognition', label: 'Recognition' },
          ]}
        />
      )}

      {section === 'matrix' && (
        <SixUnitExecutiveMatrixCard
          units={units}
          contacts={contacts}
          yearWindow={activeYearWindow}
          commissionerName={activeProfile.name}
          computeDaysSinceFn={computeDaysSince}
          onSelectUnit={(unitId) => {
            selectUnit(unitId, true);
            setSection('portfolio');
          }}
          onToast={onToast}
        />
      )}

      {section === 'portfolio' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 lg:gap-7 items-start">
          {/* LEFT PANE: Spacious AllTrails Photographic Unit Gallery */}
          <div className="lg:col-span-6 space-y-5">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div className="flex items-center gap-2 overflow-x-auto no-scrollbar">
                {(
                  [
                    { id: 'all', label: `All (${units.length})` },
                    { id: 'packs', label: 'Packs' },
                    { id: 'troops', label: 'Troops' },
                    { id: 'needs-visit', label: 'Needs Visit' },
                  ] as { id: PortfolioFilter; label: string }[]
                ).map((pill) => (
                  <button
                    key={pill.id}
                    type="button"
                    onClick={() => setFilter(pill.id)}
                    className={`rounded-full px-4 py-2 text-xs font-bold whitespace-nowrap transition ${
                      filter === pill.id ? 'fh-btn-primary' : 'fh-btn-tonal opacity-85'
                    }`}
                  >
                    {pill.label}
                  </button>
                ))}
              </div>

              <div className="flex items-center gap-2 shrink-0">
                <ActionOverflowMenu
                  ariaLabel="Portfolio actions"
                  items={[
                    ...(onOpenQuickUnitSetup
                      ? [
                          {
                            id: 'quick-setup',
                            label: '60s Guided Unit Setup',
                            icon: <Edit3 className="h-3.5 w-3.5" />,
                            onSelect: () => onOpenQuickUnitSetup(selectedId),
                          },
                        ]
                      : []),
                    ...(onOpenBatchMetricsModal
                      ? [
                          {
                            id: 'batch-metrics',
                            label: '1-Paste All 6 Units Metrics',
                            icon: <Table className="h-3.5 w-3.5" />,
                            onSelect: onOpenBatchMetricsModal,
                          },
                        ]
                      : []),
                    ...(onOpenParkingLotPrep
                      ? [
                          {
                            id: 'parking-prep',
                            label: 'Parking-Lot Visit Prep Card',
                            icon: <Sparkles className="h-3.5 w-3.5" />,
                            onSelect: () => onOpenParkingLotPrep(selectedId),
                          },
                        ]
                      : []),
                    ...(onOpenMyScoutingQueue
                      ? [
                          {
                            id: 'paste-queue',
                            label: `my.scouting Paste Queue (${unsyncedContacts.length})`,
                            icon: <ClipboardCopy className="h-3.5 w-3.5" />,
                            onSelect: onOpenMyScoutingQueue,
                          },
                        ]
                      : []),
                    {
                      id: 'pair-358',
                      label: 'Log Paired 358 Visit',
                      icon: <Layers className="h-3.5 w-3.5" />,
                      onSelect: () => onOpenContactLogger('paired-358'),
                    },
                    {
                      id: 'pair-585',
                      label: 'Log Paired 585 Visit',
                      icon: <Layers className="h-3.5 w-3.5" />,
                      onSelect: () => onOpenContactLogger('paired-585'),
                    },
                    {
                      id: 'year-mode',
                      label: rec.useScoutingYear
                        ? 'Switch to Calendar Year (Jan–Dec)'
                        : 'Switch to Scouting Year (Jun–May)',
                      icon: <CalendarPlus className="h-3.5 w-3.5" />,
                      onSelect: () => {
                        const nextMode = !rec.useScoutingYear;
                        onUpdateRecognition({
                          ...rec,
                          useScoutingYear: nextMode,
                        });
                      },
                    },
                    {
                      id: 'report',
                      label: 'Monthly Frontier Report',
                      icon: <FileText className="h-3.5 w-3.5" />,
                      onSelect: onOpenMonthlyReport,
                    },
                  ]}
                />
              </div>
            </div>

            {/* All 6 Units — Spacious AllTrails Photographic Cards */}
            <div className="space-y-5">
              {filteredUnits.map((m) => {
                const { unit, daysSince, annualCount } = m;
                const isSelected = unit.id === activeDossierMetric?.unit.id;
                const statusLabel =
                  daysSince === null
                    ? 'Ready for first visit'
                    : daysSince === 0
                      ? 'Visited today'
                      : daysSince === 1
                        ? 'Visited yesterday'
                        : `Visited ${daysSince}d ago`;
                const statusTone =
                  daysSince === null
                    ? 'bg-black/65 text-white'
                    : daysSince >= 35
                      ? 'bg-rose-950/85 text-rose-200'
                      : daysSince >= 25
                        ? 'bg-amber-950/85 text-amber-200'
                        : 'bg-emerald-950/85 text-emerald-200';

                const rawNight = cleanMeetingNight(unit.meetingNight);
                const cleanNight =
                  rawNight && !/tbd/i.test(rawNight) ? rawNight : '';
                const cleanVenue =
                  unit.meetingLocation && !/tbd/i.test(unit.meetingLocation)
                    ? unit.meetingLocation.trim()
                    : '';
                const subtitleLine =
                  [cleanNight, cleanVenue].filter(Boolean).join(' · ') ||
                  'Tap to add meeting night & key leaders';
                const hasVenue = Boolean(cleanVenue || unit.meetingAddress?.trim());

                return (
                  <SwipeableUnitRow
                    key={unit.id}
                    selected={isSelected}
                    onSelect={() => {
                      if (onOpenDedicatedUnitWorkspace) {
                        onOpenDedicatedUnitWorkspace(unit.id);
                      } else {
                        selectUnit(unit.id, true);
                      }
                    }}
                    onSwipeRightLog={() => onOpenContactLogger(unit.id)}
                    onSwipeLeftMaps={() =>
                      window.open(
                        buildGoogleMapsSearchUrl(unit.meetingAddress || unit.meetingLocation),
                        '_blank',
                        'noopener,noreferrer'
                      )
                    }
                  >
                    <div className="relative h-36 w-full overflow-hidden">
                      <img
                        src={resolveUnitCoverPhoto(
                          unit,
                          customCoverPhotos ?? fullState?.customCoverPhotos
                        )}
                        alt={unit.name}
                        loading="lazy"
                        className="h-full w-full object-cover transition-transform duration-500 hover:scale-105"
                      />
                      <div className="pointer-events-none absolute inset-0 bg-gradient-to-b from-black/30 via-transparent to-black/50" />
                      <div className="absolute inset-x-3.5 top-3.5 flex items-center justify-between gap-2">
                        <span className="rounded-full bg-black/65 px-3 py-1 text-[11px] font-semibold text-white backdrop-blur-md">
                          {unit.unitType === 'Pack' ? 'Cub Scout Pack' : 'Scouts BSA Troop'}
                        </span>
                        <span
                          className={`rounded-full px-3 py-1 text-[11px] font-semibold backdrop-blur-md ${statusTone}`}
                        >
                          {statusLabel}
                        </span>
                      </div>
                      {onOpenCoverPicker && (
                        <div className="absolute bottom-3 right-3.5">
                          <ChangeCoverGlassPill
                            onClick={() =>
                              onOpenCoverPicker({
                                coverKey: `unit:${unit.id}`,
                                title: unit.name,
                                fallbackPresetId: defaultUnitPhotoPresetId(unit.id, unit.unitType),
                              })
                            }
                          />
                        </div>
                      )}
                    </div>

                    <div className="p-5 space-y-4">
                      <div className="space-y-1">
                        <div className="flex items-center justify-between gap-3">
                          <h3 className="text-lg font-bold tracking-tight truncate">
                            {unit.name}
                          </h3>
                          <span
                            className="text-xs font-medium shrink-0 tabular-nums"
                            style={{ color: 'var(--fh-ink-muted)' }}
                          >
                            {annualCount} of {unit.annualTargetContacts} visits
                          </span>
                        </div>
                        <p
                          className="truncate text-sm"
                          style={{ color: 'var(--fh-ink-muted)' }}
                        >
                          {subtitleLine}
                        </p>
                      </div>

                      <div className="flex items-center gap-2.5">
                        <button
                          type="button"
                          onClick={(e) => {
                            e.stopPropagation();
                            triggerHaptic(8);
                            onOpenContactLogger(unit.id);
                          }}
                          className="fh-btn-primary flex-1 h-10 inline-flex items-center justify-center gap-1.5 px-4 text-xs"
                        >
                          <Plus className="h-3.5 w-3.5 stroke-[2.5]" />
                          Log Visit
                        </button>
                        {hasVenue ? (
                          <a
                            href={buildGoogleMapsSearchUrl(
                              unit.meetingAddress || unit.meetingLocation
                            )}
                            target="_blank"
                            rel="noopener noreferrer"
                            onClick={(e) => e.stopPropagation()}
                            className="fh-btn-tonal h-10 inline-flex items-center justify-center gap-1.5 px-4 text-xs"
                          >
                            <Navigation className="h-3.5 w-3.5" />
                            Directions
                          </a>
                        ) : (
                          <button
                            type="button"
                            onClick={(e) => {
                              e.stopPropagation();
                              if (onOpenDedicatedUnitWorkspace) {
                                onOpenDedicatedUnitWorkspace(unit.id);
                              } else {
                                selectUnit(unit.id, true);
                              }
                            }}
                            className="fh-btn-tonal h-10 inline-flex items-center justify-center px-4 text-xs"
                          >
                            Open Unit
                          </button>
                        )}
                      </div>
                    </div>
                  </SwipeableUnitRow>
                );
              })}
            </div>
          </div>

          {/* RIGHT PANE (Desktop Pinned Photographic Dossier — p-0 so banner is flush) */}
          {activeDossierMetric && (
            <aside className="hidden lg:block lg:col-span-6 sticky top-24 fieldhouse-card">
              {renderDossierBody(activeDossierMetric)}
            </aside>
          )}

          {!hideStackedExtras && (
            <>
              {fullState && (
                <div className="lg:col-span-12">
                  <Wave2FollowUpAndYptRadarCard
                    state={fullState}
                    onToggleFollowUpCompleted={(cid) => onToggleFollowUpCompleted?.(cid)}
                    onEditContact={onEditContact}
                    onSelectUnit={(uid) => selectUnit(uid, true)}
                    onUpdateUnit={onUpdateUnit}
                    onOpenBatchMetricsModal={() => onOpenBatchMetricsModal?.()}
                    onOpenParkingLotPrep={(uid) => onOpenParkingLotPrep?.(uid)}
                    onToast={onToast}
                  />
                </div>
              )}

              <div className="lg:col-span-12">
                <CommissionerOpsDeckV360
                  units={units}
                  contacts={contacts}
                  commissionerName={activeProfile.name}
                  onReplaceUnits={(updatedUnits) => {
                    if (onReplaceUnits) {
                      onReplaceUnits(updatedUnits);
                    } else {
                      updatedUnits.forEach((u) => onUpdateUnit(u));
                    }
                  }}
                  onToggleFollowUpCompleted={(contactId) => onToggleFollowUpCompleted?.(contactId)}
                  onSelectUnit={(unitId) => selectUnit(unitId, true)}
                  onToast={onToast}
                />
              </div>

              {onUpdateFieldOpsV370 && (
                <div className="lg:col-span-12 space-y-6">
                  <Jan2027CutoverTriageCard
                    units={units}
                    commissionerName={activeProfile.name}
                    v370={fieldOpsV370}
                    onUpdateV370={onUpdateFieldOpsV370}
                    onToast={onToast}
                  />
                  <AnnualServicePlan2027GridCard
                    units={units}
                    contacts={contacts}
                    v370={fieldOpsV370}
                    onUpdateV370={onUpdateFieldOpsV370}
                    onOpenContactLogger={(target) => onOpenContactLogger(target)}
                    onToast={onToast}
                  />
                </div>
              )}
            </>
          )}
        </div>
      )}

      {/* MOBILE SLIDE-UP DOSSIER SHEET (<1024px) — Dedicated top bar prevents X overlap */}
      {mobileDrawerOpen && activeDossierMetric && (
        <div
          className="fixed inset-0 z-50 flex items-end justify-center bg-black/70 backdrop-blur-sm lg:hidden"
          onClick={() => setMobileDrawerOpen(false)}
          role="dialog"
          aria-modal="true"
          aria-label={`${activeDossierMetric.unit.name} Dossier`}
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="fieldhouse-card relative max-h-[90vh] w-full overflow-y-auto rounded-b-none pb-12"
          >
            <div
              className="sticky top-0 z-20 flex items-center justify-between px-5 py-3 backdrop-blur-xl"
              style={{
                backgroundColor: 'color-mix(in srgb, var(--fh-surface-low) 90%, transparent)',
                borderBottom: '1px solid var(--fh-outline)',
              }}
            >
              <span className="text-xs font-extrabold uppercase tracking-wider opacity-70">
                Unit Dossier
              </span>
              <button
                type="button"
                onClick={() => setMobileDrawerOpen(false)}
                className="fh-btn-tonal inline-flex h-8 items-center gap-1 px-3 text-xs"
                aria-label="Close dossier"
              >
                <X className="h-3.5 w-3.5" />
                Close
              </button>
            </div>
            {renderDossierBody(activeDossierMetric)}
          </div>
        </div>
      )}

      {/* SUB-VIEW 2: OUTREACH, RENEWALS & AOL CROSSOVER */}
      {section === 'outreach' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 lg:gap-7">
          <section className="lg:col-span-6 fieldhouse-card">
            <PhotoBannerStrip
              imageSrc="./images/trail-bridge.jpg"
              imageAlt="Timber footbridge over Appalachian mountain stream"
              badge={`${totalOutreachFamilies} FAMILIES · AGGREGATE ONLY`}
              title="Dropped-Youth Outreach"
              subtitle="Packs 307 · 333 · 358 · 585"
              rightSlot={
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
                    onToast('Copied summary for Andy & Abby');
                  }}
                  className="fh-btn-primary inline-flex h-8 items-center gap-1 px-3 text-xs shadow"
                >
                  <ClipboardCopy className="h-3.5 w-3.5" />
                  Copy Brief
                </button>
              }
            />

            <div className="p-5 space-y-3">
              <div className="grid grid-cols-2 gap-2.5 tabular-nums">
                {[
                  {
                    key: 'activePaidRenewalNeedsSync' as const,
                    label: 'Needs Sync',
                    accent: 'text-emerald-400',
                  },
                  {
                    key: 'bouncedEmailsForPhoneText' as const,
                    label: 'Bounced',
                    accent: 'text-amber-300',
                  },
                  {
                    key: 'confirmedSteppingBackOrMoved' as const,
                    label: 'Stepped Back',
                    accent: '',
                  },
                  {
                    key: 'awaitingReply' as const,
                    label: 'Awaiting Reply',
                    accent: '',
                  },
                ].map((bucket) => (
                  <div
                    key={bucket.key}
                    className="fieldhouse-subcard p-3.5 flex items-center justify-between"
                  >
                    <div>
                      <span className="block text-[11px] font-semibold opacity-75">
                        {bucket.label}
                      </span>
                      <strong className={`font-mono text-2xl font-extrabold ${bucket.accent}`}>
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
                        className="fh-btn-tonal flex h-7 w-7 items-center justify-center"
                      >
                        <Minus className="h-3 w-3" />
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
                        className="fh-btn-primary flex h-7 w-7 items-center justify-center"
                      >
                        <Plus className="h-3 w-3" />
                      </button>
                    </div>
                  </div>
                ))}
              </div>

              <div className="fieldhouse-subcard p-3 space-y-1.5 text-xs">
                <div className="flex items-center justify-between">
                  <span className="text-[11px] font-bold opacity-70">Outreach Notes</span>
                  <button
                    type="button"
                    onClick={() => setEditingOutreachNote((v) => !v)}
                    className="fh-btn-tonal inline-flex h-6 w-6 items-center justify-center"
                    aria-label="Edit outreach notes"
                  >
                    {editingOutreachNote ? <Check className="h-3 w-3" /> : <Edit3 className="h-3 w-3" />}
                  </button>
                </div>
                {editingOutreachNote ? (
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
                    className="fh-input w-full text-xs"
                  />
                ) : (
                  <p className="leading-relaxed" style={{ color: 'var(--fh-ink-muted)' }}>
                    {outreach.initialsAndUnitNotes}
                  </p>
                )}
              </div>
            </div>
          </section>

          <section className="lg:col-span-6 fieldhouse-card p-5 space-y-3.5">
            <div>
              <span
                className="text-[10px] font-extrabold uppercase tracking-wider"
                style={{ color: 'var(--fh-primary)' }}
              >
                Zero Grace Jan 1, 2027 · Common Feb 2028
              </span>
              <h3 className="font-display text-xl font-bold">Renewal Milestones</h3>
            </div>

            <div className="space-y-2">
              {renewalChecklist.map((item) => (
                <label
                  key={item.id}
                  className="fieldhouse-subcard flex cursor-pointer items-center justify-between gap-3 px-3.5 py-2.5 text-xs"
                >
                  <span className="flex items-center gap-2.5 min-w-0">
                    <input
                      type="checkbox"
                      checked={item.completed}
                      onChange={() => onToggleRenewalItem(item.id)}
                      className="h-4 w-4 shrink-0 rounded accent-amber-500"
                    />
                    <span className={`font-bold truncate ${item.completed ? 'line-through opacity-55' : ''}`}>
                      {item.label}
                    </span>
                  </span>
                  {item.dueDate && (
                    <span className="font-mono text-[11px] opacity-70 shrink-0">
                      {item.dueDate.slice(5)}
                    </span>
                  )}
                </label>
              ))}
            </div>

            <form
              onSubmit={(e) => {
                e.preventDefault();
                if (!newChecklistLabel.trim()) return;
                onAddRenewalItem(newChecklistLabel.trim(), '');
                setNewChecklistLabel('');
              }}
              className="flex gap-2"
            >
              <input
                type="text"
                value={newChecklistLabel}
                onChange={(e) => setNewChecklistLabel(e.target.value)}
                placeholder="+ Add milestone..."
                className="fh-input flex-1 text-xs"
              />
              {newChecklistLabel.trim() && (
                <button type="submit" className="fh-btn-primary px-3.5 text-xs">
                  Add
                </button>
              )}
            </form>
          </section>

          {!hideStackedExtras && onUpdateAolCrossover && (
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
              <h3 className="font-display text-xl font-bold">
                Award of Excellence &amp; Arrowhead
              </h3>
            </div>
            <button
              type="button"
              onClick={() => setEditingRecDates((v) => !v)}
              className="fh-btn-tonal inline-flex items-center gap-1 px-3 py-1.5 text-xs"
            >
              {editingRecDates ? <Check className="h-3.5 w-3.5" /> : <Edit3 className="h-3.5 w-3.5" />}
              {editingRecDates ? 'Done' : 'Dates'}
            </button>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 text-xs tabular-nums">
            <div className="fieldhouse-subcard p-4 flex items-center justify-between">
              <div>
                <span className="block text-[11px] opacity-70">Roundtables</span>
                <strong className="font-mono text-xl font-extrabold">
                  {rec.roundtablesAttendedThisYear}/9+
                </strong>
              </div>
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

            <div className="fieldhouse-subcard p-4">
              <span className="block text-[11px] opacity-70">SAFEguarding / YPT</span>
              {editingRecDates ? (
                <input
                  type="date"
                  value={rec.yptExpirationDate}
                  onChange={(e) =>
                    onUpdateRecognition({ ...rec, yptExpirationDate: e.target.value })
                  }
                  className="fh-input mt-1 w-full text-xs"
                />
              ) : (
                <strong className="font-mono text-lg font-extrabold text-emerald-400">
                  {getDaysUntil(rec.yptExpirationDate)}d valid
                </strong>
              )}
            </div>

            <div className="fieldhouse-subcard p-4">
              <span className="block text-[11px] opacity-70">Continuing Ed (CED)</span>
              {editingRecDates ? (
                <input
                  type="date"
                  value={rec.continuingEdDate}
                  onChange={(e) =>
                    onUpdateRecognition({ ...rec, continuingEdDate: e.target.value })
                  }
                  className="fh-input mt-1 w-full text-xs"
                />
              ) : (
                <strong className="font-mono text-lg font-extrabold">
                  {rec.continuingEdDate}
                </strong>
              )}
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
