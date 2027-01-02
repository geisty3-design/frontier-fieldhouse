import React, { useEffect, useState } from 'react';
import {
  Camera,
  Check,
  ClipboardCopy,
  Edit3,
  FastForward,
  FileText,
  Filter,
  Minus,
  Navigation,
  Plus,
  QrCode,
  Share2,
} from 'lucide-react';
import {
  ActivityStage,
  DistrictActivityCard,
  DistrictMilestone,
  FieldCommandV360State,
  FieldOpsV370State,
  FrontierUnit,
  RoundtableCadenceState,
  StationJudgeState,
  UnitContactEntry,
} from '../types';
import { triggerHaptic } from './HeaderMilestones';
import { QrSheetPayload } from './QrAndReportModal';
import { buildGoogleMapsSearchUrl } from '../utils/coachingAndSchedule';
import { StationJudgeCard } from './StationJudgeCard';
import {
  ActionOverflowMenu,
  PhotoBannerStrip,
  PhotoStageHero,
  SegmentedSubNav,
} from './ProUiPrimitives';
import {
  EventRadioAndShortTermPreFlightCard,
  RoundtableRollCallAndDeQueueCard,
} from './FieldhouseV360Widgets';
import {
  KlondikeWinterOpsAndMayorPackCard,
  VerifiedFrontierVenuesDirectoryCard,
} from './FieldhouseV370Widgets';
import {
  defaultActivityPhotoPresetId,
  resolveActivityCoverPhoto,
  resolveStoredCoverToSrc,
} from '../utils/outdoorPhotoGallery';
import {
  ChangeCoverGlassPill,
  CoverPhotoPickerTarget,
} from './CoverPhotoPickerModal';

interface FrontierRoundtableTabProps {
  customCoverPhotos?: Record<string, string>;
  onOpenCoverPicker?: (target: CoverPhotoPickerTarget) => void;
  frontierOnly: boolean;
  privacyBlurMode?: boolean;
  onToggleFrontierOnly: () => void;
  units?: FrontierUnit[];
  contacts?: UnitContactEntry[];
  milestones?: DistrictMilestone[];
  onAddMilestone?: (ms: DistrictMilestone) => void;
  fieldCommandV360?: FieldCommandV360State;
  onUpdateFieldCommandV360?: (updated: FieldCommandV360State) => void;
  fieldOpsV370?: FieldOpsV370State;
  onUpdateFieldOpsV370?: (updated: FieldOpsV370State) => void;
  jumpTargetId?: string | null;
  onBatchSaveContacts?: (entries: UnitContactEntry[]) => void;
  roundtable: RoundtableCadenceState;
  activities: DistrictActivityCard[];
  stationJudge?: StationJudgeState;
  onUpdateRoundtable: (updated: RoundtableCadenceState) => void;
  onUpdateActivity: (updated: DistrictActivityCard) => void;
  onAddActivity: (card: DistrictActivityCard) => void;
  onUpdateStationJudge: (updated: StationJudgeState) => void;
  onOpenQrSheet: (payload: QrSheetPayload) => void;
  onOpenQrScanner?: () => void;
  onOpenMonthlyReport: () => void;
  onToast: (msg: string) => void;
  controlledSection?: RtSectionId;
  onSectionChange?: (sec: RtSectionId) => void;
  hideSubNav?: boolean;
  hideHero?: boolean;
  hideStackedExtras?: boolean;
}

export type RtSectionId = 'cadence' | 'activities' | 'judge';
const STAGES: ('All' | ActivityStage)[] = ['All', 'Planning', 'Ready / Active', 'Retrospective'];

export function computeNextMonthSecondWednesday(currentDateStr: string): string {
  const [y, m] = currentDateStr.split('-').map(Number);
  const baseYear = y || new Date().getFullYear();
  const baseMonthIndex = (m || 1) - 1;
  const nextMonthDate = new Date(Date.UTC(baseYear, baseMonthIndex + 1, 1));
  const year = nextMonthDate.getUTCFullYear();
  const month = nextMonthDate.getUTCMonth();

  const firstDayOfWeek = new Date(Date.UTC(year, month, 1)).getUTCDay();
  const offsetToFirstWed = (3 - firstDayOfWeek + 7) % 7;
  const secondWednesdayDay = 1 + offsetToFirstWed + 7;
  const mm = String(month + 1).padStart(2, '0');
  const dd = String(secondWednesdayDay).padStart(2, '0');
  return `${year}-${mm}-${dd}`;
}

export const FrontierRoundtableTab: React.FC<FrontierRoundtableTabProps> = ({
  customCoverPhotos,
  onOpenCoverPicker,
  frontierOnly,
  privacyBlurMode = false,
  onToggleFrontierOnly,
  units = [],
  contacts = [],
  milestones = [],
  onAddMilestone,
  fieldCommandV360,
  onUpdateFieldCommandV360,
  fieldOpsV370,
  onUpdateFieldOpsV370,
  jumpTargetId,
  onBatchSaveContacts,
  roundtable,
  activities,
  stationJudge,
  onUpdateRoundtable,
  onUpdateActivity,
  onAddActivity,
  onUpdateStationJudge,
  onOpenQrSheet,
  onOpenQrScanner,
  onOpenMonthlyReport,
  onToast,
  controlledSection,
  onSectionChange,
  hideSubNav = false,
  hideHero = false,
  hideStackedExtras = false,
}) => {
  const [section, setSection] = useState<RtSectionId>(controlledSection || 'cadence');
  const [stageFilter, setStageFilter] = useState<'All' | ActivityStage>('All');
  const [editingVenue, setEditingVenue] = useState(false);
  const [editingWorkshop, setEditingWorkshop] = useState(false);
  const [newDcAgendaText, setNewDcAgendaText] = useState('');
  const [newWorkshopCheck, setNewWorkshopCheck] = useState('');
  const [activityCheckDrafts, setActivityCheckDrafts] = useState<Record<string, string>>({});
  const [showNewActivityForm, setShowNewActivityForm] = useState(false);
  const [newActTitle, setNewActTitle] = useState('');
  const [newActDate, setNewActDate] = useState('');
  const [newActFrontier, setNewActFrontier] = useState(true);

  useEffect(() => {
    if (controlledSection) setSection(controlledSection);
  }, [controlledSection]);

  useEffect(() => {
    if (!jumpTargetId) return;
    const baseId = jumpTargetId.split(':')[0];
    if (baseId === 'v370-frontier-venues') setSection('cadence');
    if (baseId === 'v370-klondike-ops') setSection('judge');
  }, [jumpTargetId]);

  const hiddenCouncilCount = activities.filter((a) => !a.isFrontier).length;
  const visibleActivities = activities.filter((act) => {
    if (frontierOnly && !act.isFrontier) return false;
    if (stageFilter !== 'All' && act.stage !== stageFilter) return false;
    return true;
  });

  const handleRollToNextSecondWednesday = () => {
    triggerHaptic(10);
    const nextWed = computeNextMonthSecondWednesday(roundtable.nextMeetingDate);
    onUpdateRoundtable({
      ...roundtable,
      nextMeetingDate: nextWed,
      commissionerStaffAgenda: roundtable.commissionerStaffAgenda.map((i) => ({
        ...i,
        completed: false,
      })),
      roundtableOpeningAgenda: roundtable.roundtableOpeningAgenda.map((i) => ({
        ...i,
        completed: false,
      })),
    });
    onToast(`Rolled to next 2nd Wednesday (${nextWed})`);
  };

  const handleToggleCadenceItem = (
    listKey: 'commissionerStaffAgenda' | 'roundtableOpeningAgenda' | 'workshopChecklist',
    itemId: string
  ) => {
    triggerHaptic(6);
    onUpdateRoundtable({
      ...roundtable,
      [listKey]: roundtable[listKey].map((item) =>
        item.id === itemId ? { ...item, completed: !item.completed } : item
      ),
    });
  };

  const buildPromoBlurb = () =>
    [
      `FRONTIER DISTRICT ROUNDTABLE — 2ND WEDNESDAY (${roundtable.nextMeetingDate})`,
      `Location: ${roundtable.location}`,
      `• 6:15 PM: Commissioner Staff Huddle (Andy Rimby & Abby Wertman)`,
      `• 7:00 PM: Frontier District Roundtable & Unit Leader Breakouts`,
      ``,
      `Featured Breakout: ${roundtable.workshopBreakoutTopic}`,
      `Theme: ${roundtable.workshopMonthTheme} | Audience: ${roundtable.workshopAudience}`,
      `Takeaways: ${roundtable.workshopTakeaways}`,
    ].join('\n');

  const handleCopyPromoBlurb = async () => {
    await navigator.clipboard?.writeText(buildPromoBlurb());
    onToast('Copied Roundtable announcement');
  };

  return (
    <div className="space-y-7">
      {!hideHero && (
        <PhotoStageHero
          imageSrc={resolveStoredCoverToSrc(
            customCoverPhotos?.['tab:roundtable'],
            'oley-covered-bridge'
          )}
          imageAlt="Historic red covered bridge in Oley Valley, Berks County, Pennsylvania"
          eyebrow={`2nd Wednesday · ${roundtable.nextMeetingDate}`}
          title="Frontier Roundtable"
          subtitle={roundtable.location}
          primaryAction={{
            label: 'Copy Promo',
            icon: <ClipboardCopy className="h-3.5 w-3.5" />,
            onClick: () => void handleCopyPromoBlurb(),
          }}
          secondarySlot={
            <div className="flex items-center gap-2">
              {onOpenCoverPicker && (
                <ChangeCoverGlassPill
                  onClick={() =>
                    onOpenCoverPicker({
                      coverKey: 'tab:roundtable',
                      title: 'Frontier Roundtable',
                      fallbackPresetId: 'oley-covered-bridge',
                    })
                  }
                />
              )}
              <button
                type="button"
                onClick={onToggleFrontierOnly}
                className="fh-glass-pill inline-flex h-8 items-center gap-1.5 rounded-full px-3 text-xs font-semibold text-white"
              >
                <Filter className="h-3 w-3 text-emerald-300" />
                {frontierOnly ? 'Frontier Only' : 'All Council'}
              </button>
            </div>
          }
        />
      )}

      {!hideSubNav && (
        <SegmentedSubNav<RtSectionId>
          active={section}
          onSelect={(next) => {
            setSection(next);
            onSectionChange?.(next);
          }}
          items={[
            { id: 'cadence', label: '2nd Wed & RT' },
            { id: 'activities', label: 'Events', badge: visibleActivities.length },
            {
              id: 'judge',
              label: 'Station Judge',
              badge: (stationJudge?.entries || []).length || undefined,
            },
          ]}
        />
      )}

      {/* SUB-VIEW 1: CLEAN EDITORIAL TIMELINE & BREAKOUT */}
      {section === 'cadence' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 lg:gap-7 items-start">
          {/* Left: 6:15 PM & 7:00 PM Dual-Block Timeline */}
          <section className="lg:col-span-7 fieldhouse-card p-6 sm:p-7 space-y-5">
            <div className="flex items-start justify-between gap-3">
              <div>
                <span
                  className="text-[10px] font-extrabold uppercase tracking-wider"
                  style={{ color: 'var(--fh-primary)' }}
                >
                   Andy Rimby (DC/RTC) &amp; Abby Wertman (DE)
                </span>
                <h3 className="font-display text-xl font-bold">
                  6:15 Staff → 7:00 Roundtable
                </h3>
              </div>

              <div className="flex items-center gap-1.5 shrink-0">
                <button
                  type="button"
                  onClick={handleRollToNextSecondWednesday}
                  className="fh-btn-tonal inline-flex h-8 items-center gap-1 px-3 text-xs"
                >
                  <FastForward className="h-3.5 w-3.5" />
                  Next Month
                </button>
                <button
                  type="button"
                  onClick={() => setEditingVenue((v) => !v)}
                  className="fh-btn-tonal inline-flex h-8 w-8 items-center justify-center"
                  aria-label="Edit Roundtable date and venue"
                >
                  {editingVenue ? <Check className="h-3.5 w-3.5" /> : <Edit3 className="h-3.5 w-3.5" />}
                </button>
                <ActionOverflowMenu
                  ariaLabel="Roundtable actions"
                  items={[
                    {
                      id: 'maps',
                      label: 'Navigate to Venue',
                      icon: <Navigation className="h-3.5 w-3.5" />,
                      onSelect: () =>
                        window.open(
                          buildGoogleMapsSearchUrl(roundtable.location),
                          '_blank',
                          'noopener,noreferrer'
                        ),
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

            {editingVenue && (
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                <input
                  type="date"
                  value={roundtable.nextMeetingDate}
                  onChange={(e) =>
                    onUpdateRoundtable({ ...roundtable, nextMeetingDate: e.target.value })
                  }
                  className="fh-input text-xs"
                />
                <input
                  type="text"
                  value={roundtable.location}
                  onChange={(e) =>
                    onUpdateRoundtable({ ...roundtable, location: e.target.value })
                  }
                  placeholder="Venue"
                  className="fh-input text-xs"
                />
              </div>
            )}

            {/* 6:15 PM Commissioner Staff Huddle */}
            <div className="fieldhouse-subcard p-4 space-y-2.5">
              <div className="flex items-center justify-between">
                <span className="font-mono text-xs font-extrabold text-amber-300">
                  6:15 PM · COMMISSIONER CABINET
                </span>
              </div>
              {roundtable.commissionerStaffAgenda.map((item) => (
                <label key={item.id} className="flex cursor-pointer items-center gap-2.5 text-xs">
                  <input
                    type="checkbox"
                    checked={item.completed}
                    onChange={() => handleToggleCadenceItem('commissionerStaffAgenda', item.id)}
                    className="h-4 w-4 shrink-0 rounded accent-amber-500"
                  />
                  <span className={item.completed ? 'line-through opacity-55' : 'font-semibold'}>
                    {item.label}
                  </span>
                </label>
              ))}

              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  if (!newDcAgendaText.trim()) return;
                  onUpdateRoundtable({
                    ...roundtable,
                    commissionerStaffAgenda: [
                      ...roundtable.commissionerStaffAgenda,
                      { id: `dc-${Date.now()}`, label: newDcAgendaText.trim(), completed: false },
                    ],
                  });
                  setNewDcAgendaText('');
                }}
                className="flex gap-2 pt-1"
              >
                <input
                  type="text"
                  value={newDcAgendaText}
                  onChange={(e) => setNewDcAgendaText(e.target.value)}
                  placeholder="+ Huddle item..."
                  className="fh-input flex-1 text-xs py-1.5"
                />
                {newDcAgendaText.trim() && (
                  <button type="submit" className="fh-btn-primary px-3 text-xs">
                    Add
                  </button>
                )}
              </form>

              {privacyBlurMode ? (
                <p className="rounded-xl bg-amber-500/10 px-3 py-2 text-xs font-semibold text-amber-200">
                  •••••••• (6:15 PM Notes Hidden — Privacy Shield On)
                </p>
              ) : editingVenue ? (
                <textarea
                  rows={2}
                  value={roundtable.commissionerPrivateNotes}
                  onChange={(e) =>
                    onUpdateRoundtable({
                      ...roundtable,
                      commissionerPrivateNotes: e.target.value,
                    })
                  }
                  placeholder="Private 6:15 PM notes..."
                  className="fh-input w-full text-xs"
                />
              ) : (
                roundtable.commissionerPrivateNotes && (
                  <p className="pt-1 text-xs italic" style={{ color: 'var(--fh-ink-muted)' }}>
                    “{roundtable.commissionerPrivateNotes}”
                  </p>
                )
              )}
            </div>

            {/* 7:00 PM Frontier District Roundtable */}
            <div className="fieldhouse-subcard p-4 space-y-2.5">
              <span className="font-mono text-xs font-extrabold text-emerald-300 block">
                7:00 PM · DISTRICT ROUNDTABLE
              </span>
              {roundtable.roundtableOpeningAgenda.map((item) => (
                <label key={item.id} className="flex cursor-pointer items-center gap-2.5 text-xs">
                  <input
                    type="checkbox"
                    checked={item.completed}
                    onChange={() => handleToggleCadenceItem('roundtableOpeningAgenda', item.id)}
                    className="h-4 w-4 shrink-0 rounded accent-amber-500"
                  />
                  <span className={item.completed ? 'line-through opacity-55' : 'font-semibold'}>
                    {item.label}
                  </span>
                </label>
              ))}
            </div>
          </section>

          {/* Right: Editorial Breakout Card (Zero Open Form Clutter) */}
          <section className="lg:col-span-5 fieldhouse-card">
            <PhotoBannerStrip
              imageSrc="./images/compass-topo.jpg"
              imageAlt="Compass and topographic map"
              badge="FEATURED BREAKOUT"
              title={roundtable.workshopBreakoutTopic}
              subtitle={roundtable.workshopMonthTheme}
              rightSlot={
                <div className="flex items-center gap-1.5">
                  <button
                    type="button"
                    onClick={() => setEditingWorkshop((v) => !v)}
                    className="fh-glass-pill inline-flex h-8 w-8 items-center justify-center rounded-full"
                    aria-label="Edit workshop topic"
                  >
                    {editingWorkshop ? <Check className="h-3.5 w-3.5" /> : <Edit3 className="h-3.5 w-3.5" />}
                  </button>
                  <ActionOverflowMenu
                    ariaLabel="Workshop actions"
                    items={[
                      {
                        id: 'qr',
                        label: 'Show Breakout QR Sheet',
                        icon: <QrCode className="h-3.5 w-3.5" />,
                        onSelect: () =>
                          onOpenQrSheet({
                            mode: 'qr',
                            title: roundtable.workshopBreakoutTopic,
                            subtitle: roundtable.workshopMonthTheme,
                            qrText: buildPromoBlurb(),
                            fullText: buildPromoBlurb(),
                          }),
                      },
                      {
                        id: 'share',
                        label: 'Share Promo Blurb',
                        icon: <Share2 className="h-3.5 w-3.5" />,
                        onSelect: () => {
                          if (navigator.share) {
                            navigator
                              .share({
                                title: roundtable.workshopBreakoutTopic,
                                text: buildPromoBlurb(),
                              })
                              .catch(() => {});
                          } else {
                            void handleCopyPromoBlurb();
                          }
                        },
                      },
                    ]}
                  />
                </div>
              }
            />

            <div className="p-5 space-y-3.5">
              {editingWorkshop ? (
                <div className="space-y-2">
                  <input
                    type="text"
                    value={roundtable.workshopMonthTheme}
                    onChange={(e) =>
                      onUpdateRoundtable({ ...roundtable, workshopMonthTheme: e.target.value })
                    }
                    placeholder="Month & Theme"
                    className="fh-input w-full text-xs"
                  />
                  <input
                    type="text"
                    value={roundtable.workshopBreakoutTopic}
                    onChange={(e) =>
                      onUpdateRoundtable({ ...roundtable, workshopBreakoutTopic: e.target.value })
                    }
                    placeholder="Breakout Topic"
                    className="fh-input w-full text-xs font-bold"
                  />
                  <textarea
                    rows={2}
                    value={roundtable.workshopTakeaways}
                    onChange={(e) =>
                      onUpdateRoundtable({ ...roundtable, workshopTakeaways: e.target.value })
                    }
                    placeholder="Key takeaways"
                    className="fh-input w-full text-xs"
                  />
                </div>
              ) : (
                <p className="text-xs leading-relaxed" style={{ color: 'var(--fh-ink-muted)' }}>
                  {roundtable.workshopTakeaways}
                </p>
              )}

              <div className="fieldhouse-subcard p-3.5 space-y-2">
                {roundtable.workshopChecklist.map((item) => (
                  <label key={item.id} className="flex cursor-pointer items-center gap-2.5 text-xs">
                    <input
                      type="checkbox"
                      checked={item.completed}
                      onChange={() => handleToggleCadenceItem('workshopChecklist', item.id)}
                      className="h-4 w-4 shrink-0 rounded accent-amber-500"
                    />
                    <span className={item.completed ? 'line-through opacity-55' : 'font-semibold'}>
                      {item.label}
                    </span>
                  </label>
                ))}
                <form
                  onSubmit={(e) => {
                    e.preventDefault();
                    if (!newWorkshopCheck.trim()) return;
                    onUpdateRoundtable({
                      ...roundtable,
                      workshopChecklist: [
                        ...roundtable.workshopChecklist,
                        { id: `wk-${Date.now()}`, label: newWorkshopCheck.trim(), completed: false },
                      ],
                    });
                    setNewWorkshopCheck('');
                  }}
                  className="flex gap-2 pt-1"
                >
                  <input
                    type="text"
                    value={newWorkshopCheck}
                    onChange={(e) => setNewWorkshopCheck(e.target.value)}
                    placeholder="+ Prep item..."
                    className="fh-input flex-1 text-xs py-1.5"
                  />
                  {newWorkshopCheck.trim() && (
                    <button type="submit" className="fh-btn-primary px-3 text-xs">
                      Add
                    </button>
                  )}
                </form>
              </div>
            </div>
          </section>

          {!hideStackedExtras && onUpdateFieldCommandV360 && (
            <div className="lg:col-span-12">
              <RoundtableRollCallAndDeQueueCard
                units={units}
                contacts={contacts}
                meetingDate={roundtable.nextMeetingDate}
                workshopTopic={roundtable.workshopBreakoutTopic}
                v360={fieldCommandV360}
                onUpdateV360={onUpdateFieldCommandV360}
                onBatchSaveContacts={(entries) => onBatchSaveContacts?.(entries)}
                onToast={onToast}
              />
            </div>
          )}

          {!hideStackedExtras && onUpdateFieldOpsV370 && (
            <div className="lg:col-span-12">
              <VerifiedFrontierVenuesDirectoryCard
                existingMilestones={milestones}
                v370={fieldOpsV370}
                onUpdateV370={onUpdateFieldOpsV370}
                onAddMilestone={onAddMilestone}
                onAddActivity={onAddActivity}
                onToast={onToast}
              />
            </div>
          )}
        </div>
      )}

      {/* SUB-VIEW 2: MAGAZINE-STYLE PHOTOGRAPHIC ACTIVITIES BOARD */}
      {section === 'activities' && (
        <div className="space-y-5">
          {!hideStackedExtras && onUpdateFieldCommandV360 && (
            <EventRadioAndShortTermPreFlightCard
              eventTitle={visibleActivities[0]?.title || 'Frontier District Field Event'}
              v360={fieldCommandV360}
              onUpdateV360={onUpdateFieldCommandV360}
              onToast={onToast}
            />
          )}

          <div className="flex flex-wrap items-center justify-between gap-2">
            <div className="flex items-center gap-1.5 overflow-x-auto no-scrollbar">
              {STAGES.map((st) => (
                <button
                  key={st}
                  type="button"
                  onClick={() => setStageFilter(st)}
                  className={`rounded-full px-3.5 py-1.5 text-xs font-bold whitespace-nowrap transition ${
                    stageFilter === st ? 'fh-btn-primary' : 'fh-btn-tonal opacity-80'
                  }`}
                >
                  {st}
                </button>
              ))}
            </div>

            <div className="flex items-center gap-2">
              {hiddenCouncilCount > 0 && (
                <button
                  type="button"
                  onClick={onToggleFrontierOnly}
                  className="fh-btn-tonal px-3 py-1.5 text-xs"
                >
                  {frontierOnly ? `+${hiddenCouncilCount} Council Hidden` : 'Showing Council'}
                </button>
              )}
              <button
                type="button"
                onClick={() => setShowNewActivityForm((p) => !p)}
                className="fh-btn-primary px-3.5 py-1.5 text-xs"
              >
                + Event
              </button>
            </div>
          </div>

          {showNewActivityForm && (
            <form
              onSubmit={(e) => {
                e.preventDefault();
                if (!newActTitle.trim()) return;
                onAddActivity({
                  id: `act-${Date.now()}`,
                  title: newActTitle.trim(),
                  dateLabel: newActDate.trim() || 'Upcoming · Frontier District',
                  stage: 'Planning',
                  isFrontier: newActFrontier,
                  volunteerLeads: 'Chad Geist',
                  gearBins: '',
                  facilityNotes: '',
                  patrolCount: 0,
                  retrospectiveNotes: '',
                  checklist: [],
                });
                setNewActTitle('');
                setNewActDate('');
                setShowNewActivityForm(false);
              }}
              className="fieldhouse-card p-4 grid grid-cols-1 sm:grid-cols-12 gap-2.5 items-center"
            >
              <input
                type="text"
                placeholder="Event title (e.g. Spring Camporee)"
                value={newActTitle}
                onChange={(e) => setNewActTitle(e.target.value)}
                className="fh-input sm:col-span-5 text-xs"
              />
              <input
                type="text"
                placeholder="Season / Date"
                value={newActDate}
                onChange={(e) => setNewActDate(e.target.value)}
                className="fh-input sm:col-span-4 text-xs"
              />
              <label className="sm:col-span-2 flex items-center gap-1.5 text-xs font-semibold">
                <input
                  type="checkbox"
                  checked={newActFrontier}
                  onChange={(e) => setNewActFrontier(e.target.checked)}
                  className="accent-amber-500"
                />
                Frontier
              </label>
              <button type="submit" className="fh-btn-primary sm:col-span-1 py-2 text-xs">
                Save
              </button>
            </form>
          )}

          {visibleActivities.length === 0 && !showNewActivityForm && (
            <div className="fieldhouse-card p-6 text-center space-y-2.5">
              <p className="text-sm font-extrabold">No District Events Added Yet</p>
              <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
                Start fresh by adding your own Frontier District events or syncing from Gmail &amp; Google Calendar.
              </p>
              <button
                type="button"
                onClick={() => setShowNewActivityForm(true)}
                className="fh-btn-primary px-4 py-2 text-xs font-extrabold"
              >
                + Add District Event
              </button>
            </div>
          )}

          <div className="grid grid-cols-1 lg:grid-cols-2 gap-5">
            {visibleActivities.map((act) => {
              const done = act.checklist.filter((c) => c.completed).length;
              const pct = act.checklist.length
                ? Math.round((done / act.checklist.length) * 100)
                : 100;
              const brief = [
                `${act.title} (${act.dateLabel})`,
                `Stage: ${act.stage} | Patrols: ${act.patrolCount}`,
                `Leads: ${act.volunteerLeads}`,
                `Gear Bins: ${act.gearBins}`,
                `Facility: ${act.facilityNotes}`,
                act.retrospectiveNotes ? `Notes: ${act.retrospectiveNotes}` : '',
              ].join('\n');

              return (
                <article key={act.id} className="fieldhouse-card flex flex-col">
                  <PhotoBannerStrip
                    imageSrc={resolveActivityCoverPhoto(act, customCoverPhotos)}
                    imageAlt={act.title}
                    badge={`${act.stage.toUpperCase()} · ${pct}% READY`}
                    title={act.title}
                    subtitle={act.dateLabel}
                    heightClass="h-36 sm:h-40"
                    rightSlot={
                      <div className="flex items-center gap-2">
                        {onOpenCoverPicker && (
                          <ChangeCoverGlassPill
                            onClick={() =>
                              onOpenCoverPicker({
                                coverKey: `event:${act.id}`,
                                title: act.title,
                                fallbackPresetId: defaultActivityPhotoPresetId(act),
                              })
                            }
                          />
                        )}
                        <ActionOverflowMenu
                          ariaLabel={`${act.title} actions`}
                          items={[
                            {
                              id: 'qr',
                              label: 'Station Sheet QR & Print',
                              icon: <QrCode className="h-3.5 w-3.5" />,
                              onSelect: () =>
                                onOpenQrSheet({
                                  mode: 'qr',
                                  title: act.title,
                                  subtitle: `${act.patrolCount} patrols · ${act.stage}`,
                                  qrText: brief,
                                  fullText: brief,
                                }),
                            },
                            {
                              id: 'copy',
                              label: 'Copy Event Brief',
                              icon: <ClipboardCopy className="h-3.5 w-3.5" />,
                              onSelect: () => {
                                navigator.clipboard?.writeText(brief).catch(() => {});
                                onToast(`Copied ${act.title}`);
                              },
                            },
                            {
                              id: 'judge',
                              label: 'Open Station Judge',
                              icon: <Camera className="h-3.5 w-3.5" />,
                              onSelect: () => setSection('judge'),
                            },
                          ]}
                        />
                      </div>
                    }
                  />

                  <div className="p-5 space-y-3.5 flex-1 flex flex-col justify-between">
                    <div className="space-y-3">
                      {/* Compact Telemetry Bar */}
                      <div className="flex flex-wrap items-center justify-between gap-2 text-xs tabular-nums">
                        <select
                          value={act.stage}
                          onChange={(e) =>
                            onUpdateActivity({ ...act, stage: e.target.value as ActivityStage })
                          }
                          aria-label={`${act.title} stage`}
                          className="fieldhouse-subcard px-3 py-1.5 text-xs font-bold focus:outline-none"
                        >
                          <option value="Planning">Planning</option>
                          <option value="Ready / Active">Ready / Active</option>
                          <option value="Retrospective">Retrospective</option>
                        </select>

                        <div className="fieldhouse-subcard flex items-center gap-2 px-3 py-1">
                          <span className="text-[11px] font-semibold opacity-75">Patrols</span>
                          <button
                            type="button"
                            onClick={() =>
                              onUpdateActivity({
                                ...act,
                                patrolCount: Math.max(0, act.patrolCount - 1),
                              })
                            }
                            className="fh-btn-tonal h-6 w-6 flex items-center justify-center"
                          >
                            <Minus className="h-3 w-3" />
                          </button>
                          <strong className="font-mono text-sm w-6 text-center">
                            {act.patrolCount}
                          </strong>
                          <button
                            type="button"
                            onClick={() =>
                              onUpdateActivity({ ...act, patrolCount: act.patrolCount + 1 })
                            }
                            className="fh-btn-primary h-6 w-6 flex items-center justify-center"
                          >
                            <Plus className="h-3 w-3" />
                          </button>
                        </div>
                      </div>

                      {act.gearBins && act.gearBins !== 'N/A' && (
                        <p className="text-xs truncate" style={{ color: 'var(--fh-ink-muted)' }}>
                          {act.gearBins}
                        </p>
                      )}

                      <div className="fieldhouse-subcard p-3 space-y-1.5">
                        {act.checklist.map((item) => (
                          <label
                            key={item.id}
                            className="flex cursor-pointer items-center gap-2 text-xs"
                          >
                            <input
                              type="checkbox"
                              checked={item.completed}
                              onChange={() =>
                                onUpdateActivity({
                                  ...act,
                                  checklist: act.checklist.map((c) =>
                                    c.id === item.id ? { ...c, completed: !c.completed } : c
                                  ),
                                })
                              }
                              className="h-3.5 w-3.5 shrink-0 rounded accent-amber-500"
                            />
                            <span className={item.completed ? 'line-through opacity-55' : 'font-medium'}>
                              {item.label}
                            </span>
                          </label>
                        ))}
                        <form
                          onSubmit={(e) => {
                            e.preventDefault();
                            const txt = (activityCheckDrafts[act.id] || '').trim();
                            if (!txt) return;
                            onUpdateActivity({
                              ...act,
                              checklist: [
                                ...act.checklist,
                                { id: `chk-${Date.now()}`, label: txt, completed: false },
                              ],
                            });
                            setActivityCheckDrafts((p) => ({ ...p, [act.id]: '' }));
                          }}
                          className="flex gap-1.5 pt-1"
                        >
                          <input
                            type="text"
                            value={activityCheckDrafts[act.id] || ''}
                            onChange={(e) =>
                              setActivityCheckDrafts((p) => ({ ...p, [act.id]: e.target.value }))
                            }
                            placeholder="+ Station task..."
                            className="fh-input flex-1 text-xs py-1"
                          />
                          {(activityCheckDrafts[act.id] || '').trim() && (
                            <button type="submit" className="fh-btn-primary px-2.5 text-xs">
                              +
                            </button>
                          )}
                        </form>
                      </div>
                    </div>
                  </div>
                </article>
              );
            })}
          </div>
        </div>
      )}

      {/* SUB-VIEW 3: LIVE STATION JUDGE, KLONDIKE WINTER OPS & MAYOR QR CAMERA TABULATOR */}
      {section === 'judge' && (
        <div className="space-y-6">
          {onUpdateFieldOpsV370 && (
            <KlondikeWinterOpsAndMayorPackCard
              stationJudge={stationJudge}
              v370={fieldOpsV370}
              onUpdateV370={onUpdateFieldOpsV370}
              onOpenQrSheet={onOpenQrSheet}
              onToast={onToast}
            />
          )}
          <StationJudgeCard
            stationJudge={stationJudge}
            onUpdateStationJudge={onUpdateStationJudge}
            onOpenQrSheet={onOpenQrSheet}
            onOpenQrScanner={onOpenQrScanner}
            onToast={onToast}
          />
        </div>
      )}
    </div>
  );
};
