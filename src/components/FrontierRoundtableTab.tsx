import React, { useState } from 'react';
import {
  Camera,
  ClipboardCopy,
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
  RoundtableCadenceState,
  StationJudgeState,
} from '../types';
import { triggerHaptic } from './HeaderMilestones';
import { QrSheetPayload } from './QrAndReportModal';
import { buildGoogleMapsSearchUrl } from '../utils/coachingAndSchedule';
import { StationJudgeCard } from './StationJudgeCard';
import { ActionOverflowMenu, SegmentedSubNav } from './ProUiPrimitives';

interface FrontierRoundtableTabProps {
  frontierOnly: boolean;
  privacyBlurMode?: boolean;
  onToggleFrontierOnly: () => void;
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
}

type RtSectionId = 'cadence' | 'activities' | 'judge';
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
  frontierOnly,
  privacyBlurMode = false,
  onToggleFrontierOnly,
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
}) => {
  const [section, setSection] = useState<RtSectionId>('cadence');
  const [stageFilter, setStageFilter] = useState<'All' | ActivityStage>('All');
  const [newDcAgendaText, setNewDcAgendaText] = useState('');
  const [newWorkshopCheck, setNewWorkshopCheck] = useState('');
  const [activityCheckDrafts, setActivityCheckDrafts] = useState<Record<string, string>>({});
  const [showNewActivityForm, setShowNewActivityForm] = useState(false);
  const [newActTitle, setNewActTitle] = useState('');
  const [newActDate, setNewActDate] = useState('');
  const [newActFrontier, setNewActFrontier] = useState(true);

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
    <div className="space-y-5">
      <SegmentedSubNav<RtSectionId>
        active={section}
        onSelect={setSection}
        items={[
          { id: 'cadence', label: '2nd Wed & RT' },
          { id: 'activities', label: 'Activities', badge: visibleActivities.length },
          {
            id: 'judge',
            label: 'Station Judge',
            badge: (stationJudge?.entries || []).length || 3,
          },
        ]}
      />

      {/* SUB-VIEW 1: 2ND WEDNESDAY CADENCE & BREAKOUT PLANNER */}
      {section === 'cadence' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-start">
          {/* Left: Dual-Block 6:15 PM & 7:00 PM Agenda */}
          <section className="lg:col-span-7 fieldhouse-card p-5 space-y-4">
            <div className="flex items-start justify-between gap-3">
              <div>
                <span
                  className="text-[11px] font-bold uppercase tracking-wider"
                  style={{ color: 'var(--fh-primary)' }}
                >
                  2nd Wednesday · {roundtable.nextMeetingDate}
                </span>
                <h3 className="text-lg font-extrabold">
                  6:15 PM Staff Huddle → 7:00 PM Roundtable
                </h3>
                <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
                  {roundtable.location}
                </p>
              </div>

              <div className="flex items-center gap-1.5 shrink-0">
                <button
                  type="button"
                  onClick={handleRollToNextSecondWednesday}
                  className="fh-btn-tonal inline-flex h-9 items-center gap-1.5 px-3 text-xs"
                >
                  <FastForward className="h-3.5 w-3.5" />
                  Next Month
                </button>
                <ActionOverflowMenu
                  ariaLabel="Roundtable cadence actions"
                  items={[
                    {
                      id: 'maps',
                      label: 'Navigate to Roundtable Venue',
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
                      label: 'Monthly Frontier District Report',
                      icon: <FileText className="h-3.5 w-3.5" />,
                      onSelect: onOpenMonthlyReport,
                    },
                  ]}
                />
              </div>
            </div>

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

            {/* 6:15 PM Commissioner Staff Huddle */}
            <div className="fieldhouse-subcard p-4 space-y-2.5">
              <div className="flex items-center justify-between">
                <h4 className="text-xs font-extrabold uppercase tracking-wider text-amber-300">
                  6:15 PM · District Commissioner Staff
                </h4>
                <span className="text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                  Andy Rimby &amp; Abby Wertman
                </span>
              </div>
              {roundtable.commissionerStaffAgenda.map((item) => (
                <label key={item.id} className="flex cursor-pointer items-start gap-2.5 text-xs">
                  <input
                    type="checkbox"
                    checked={item.completed}
                    onChange={() => handleToggleCadenceItem('commissionerStaffAgenda', item.id)}
                    className="mt-0.5 h-4 w-4 rounded accent-amber-500"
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
                  placeholder="Add 6:15 PM huddle item..."
                  className="fh-input flex-1 text-xs py-1.5"
                />
                <button type="submit" className="fh-btn-tonal px-3 text-xs">
                  Add
                </button>
              </form>

              {privacyBlurMode ? (
                <p className="rounded-xl bg-amber-500/10 px-3 py-2 text-xs font-semibold text-amber-200">
                  •••••••• (6:15 PM Staff Notes Hidden — Tabletop Privacy Shield Active)
                </p>
              ) : (
                <textarea
                  rows={2}
                  value={roundtable.commissionerPrivateNotes}
                  onChange={(e) =>
                    onUpdateRoundtable({
                      ...roundtable,
                      commissionerPrivateNotes: e.target.value,
                    })
                  }
                  placeholder="Private 6:15 PM DC / DE notes..."
                  className="fh-input w-full text-xs mt-1"
                />
              )}
            </div>

            {/* 7:00 PM Frontier District Roundtable */}
            <div className="fieldhouse-subcard p-4 space-y-2.5">
              <h4 className="text-xs font-extrabold uppercase tracking-wider text-emerald-300">
                7:00 PM · Frontier District Roundtable
              </h4>
              {roundtable.roundtableOpeningAgenda.map((item) => (
                <label key={item.id} className="flex cursor-pointer items-start gap-2.5 text-xs">
                  <input
                    type="checkbox"
                    checked={item.completed}
                    onChange={() => handleToggleCadenceItem('roundtableOpeningAgenda', item.id)}
                    className="mt-0.5 h-4 w-4 rounded accent-amber-500"
                  />
                  <span className={item.completed ? 'line-through opacity-55' : 'font-semibold'}>
                    {item.label}
                  </span>
                </label>
              ))}
            </div>
          </section>

          {/* Right: Breakout Workshop & Promo Blurb */}
          <section className="lg:col-span-5 fieldhouse-card p-5 space-y-4">
            <div className="flex items-start justify-between gap-2">
              <div>
                <h3 className="text-base font-extrabold">Workshop &amp; Breakout</h3>
                <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
                  Topic, takeaways &amp; handout prep
                </p>
              </div>
              <div className="flex items-center gap-1.5">
                <button
                  type="button"
                  onClick={() => void handleCopyPromoBlurb()}
                  className="fh-btn-primary inline-flex h-9 items-center gap-1.5 px-3.5 text-xs"
                >
                  <ClipboardCopy className="h-3.5 w-3.5" />
                  Copy Promo
                </button>
                <ActionOverflowMenu
                  ariaLabel="Workshop promo actions"
                  items={[
                    {
                      id: 'qr',
                      label: 'Show Breakout QR & Handout Sheet',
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
                      label: 'Share via OS Share Sheet',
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
            </div>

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
                placeholder="Key leader takeaways"
                className="fh-input w-full text-xs"
              />
            </div>

            <div className="fieldhouse-subcard p-3.5 space-y-2">
              {roundtable.workshopChecklist.map((item) => (
                <label key={item.id} className="flex cursor-pointer items-center gap-2.5 text-xs">
                  <input
                    type="checkbox"
                    checked={item.completed}
                    onChange={() => handleToggleCadenceItem('workshopChecklist', item.id)}
                    className="h-4 w-4 rounded accent-amber-500"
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
                  placeholder="Add handout / slide task..."
                  className="fh-input flex-1 text-xs py-1.5"
                />
                <button type="submit" className="fh-btn-tonal px-3 text-xs">
                  Add
                </button>
              </form>
            </div>
          </section>
        </div>
      )}

      {/* SUB-VIEW 2: DISTRICT ACTIVITIES BOARD */}
      {section === 'activities' && (
        <div className="space-y-4">
          <div className="fieldhouse-card p-4 flex flex-wrap items-center justify-between gap-2">
            <div className="flex items-center gap-1.5 overflow-x-auto no-scrollbar">
              {STAGES.map((st) => (
                <button
                  key={st}
                  type="button"
                  onClick={() => setStageFilter(st)}
                  className={`rounded-full px-3 py-1.5 text-xs font-bold whitespace-nowrap transition ${
                    stageFilter === st ? 'fh-btn-primary' : 'fh-btn-tonal opacity-80'
                  }`}
                >
                  {st}
                </button>
              ))}
            </div>

            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={onToggleFrontierOnly}
                className={`inline-flex items-center gap-1.5 rounded-full px-3 py-1.5 text-xs font-bold ${
                  frontierOnly ? 'bg-emerald-500/20 text-emerald-300' : 'fh-btn-tonal'
                }`}
              >
                <Filter className="h-3 w-3" />
                {frontierOnly
                  ? `Frontier Only (${hiddenCouncilCount} council hidden)`
                  : 'All Council'}
              </button>
              <button
                type="button"
                onClick={() => setShowNewActivityForm((p) => !p)}
                className="fh-btn-tonal px-3 py-1.5 text-xs"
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
                  volunteerLeads: 'Chad Geist, Andy Rimby, Abby Wertman',
                  gearBins: '',
                  facilityNotes: '',
                  patrolCount: 8,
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
                placeholder="Date / season"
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

          <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
            {visibleActivities.map((act) => {
              const done = act.checklist.filter((c) => c.completed).length;
              const brief = [
                `${act.title} (${act.dateLabel})`,
                `Stage: ${act.stage} | Patrols: ${act.patrolCount}`,
                `Leads: ${act.volunteerLeads}`,
                `Gear Bins: ${act.gearBins}`,
                `Facility: ${act.facilityNotes}`,
                act.retrospectiveNotes ? `Notes: ${act.retrospectiveNotes}` : '',
              ].join('\n');

              return (
                <article key={act.id} className="fieldhouse-card p-5 space-y-3.5">
                  <div className="flex items-start justify-between gap-2">
                    <div className="min-w-0">
                      <div className="flex items-center gap-2">
                        <select
                          value={act.stage}
                          onChange={(e) =>
                            onUpdateActivity({ ...act, stage: e.target.value as ActivityStage })
                          }
                          aria-label={`${act.title} stage`}
                          className="rounded-full bg-amber-500/20 px-2.5 py-0.5 text-[11px] font-extrabold text-amber-300 focus:outline-none"
                        >
                          <option value="Planning">Planning</option>
                          <option value="Ready / Active">Ready / Active</option>
                          <option value="Retrospective">Retrospective</option>
                        </select>
                        <span className="text-[11px] font-mono opacity-75">{act.dateLabel}</span>
                      </div>
                      <h4 className="mt-1 text-base font-extrabold">{act.title}</h4>
                    </div>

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
                          label: 'Open in Station Judge Mode',
                          icon: <Camera className="h-3.5 w-3.5" />,
                          onSelect: () => setSection('judge'),
                        },
                      ]}
                    />
                  </div>

                  <div className="fieldhouse-subcard flex items-center justify-between px-3.5 py-2 text-xs tabular-nums">
                    <span className="font-semibold">Registered Patrols</span>
                    <div className="flex items-center gap-1.5">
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

                  <div className="space-y-1.5 text-xs">
                    <p>
                      <strong style={{ color: 'var(--fh-ink-muted)' }}>Leads:</strong>{' '}
                      {act.volunteerLeads}
                    </p>
                    {act.gearBins && (
                      <p>
                        <strong style={{ color: 'var(--fh-ink-muted)' }}>Gear:</strong>{' '}
                        {act.gearBins}
                      </p>
                    )}
                    {act.retrospectiveNotes && (
                      <p style={{ color: 'var(--fh-ink-muted)' }}>{act.retrospectiveNotes}</p>
                    )}
                  </div>

                  <div className="fieldhouse-subcard p-3 space-y-1.5">
                    <div className="flex items-center justify-between text-[11px] font-bold opacity-75">
                      <span>Checklist</span>
                      <span className="font-mono">
                        {done}/{act.checklist.length}
                      </span>
                    </div>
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
                          className="h-3.5 w-3.5 rounded accent-amber-500"
                        />
                        <span className={item.completed ? 'line-through opacity-55' : ''}>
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
                        placeholder="Add station task..."
                        className="fh-input flex-1 text-xs py-1"
                      />
                      <button type="submit" className="fh-btn-tonal px-2.5 text-xs">
                        +
                      </button>
                    </form>
                  </div>
                </article>
              );
            })}
          </div>
        </div>
      )}

      {/* SUB-VIEW 3: LIVE STATION JUDGE & MAYOR QR CAMERA TABULATOR */}
      {section === 'judge' && (
        <StationJudgeCard
          stationJudge={stationJudge}
          onUpdateStationJudge={onUpdateStationJudge}
          onOpenQrSheet={onOpenQrSheet}
          onOpenQrScanner={onOpenQrScanner}
          onToast={onToast}
        />
      )}
    </div>
  );
};
