import React, { useState } from 'react';
import {
  CalendarClock,
  ClipboardCopy,
  FastForward,
  FileText,
  Filter,
  Flag,
  Megaphone,
  Minus,
  Navigation,
  Plus,
  QrCode,
  Share2,
  Tent,
  Users,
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

interface FrontierRoundtableTabProps {
  frontierOnly: boolean;
  onToggleFrontierOnly: () => void;
  roundtable: RoundtableCadenceState;
  activities: DistrictActivityCard[];
  stationJudge?: StationJudgeState;
  onUpdateRoundtable: (updated: RoundtableCadenceState) => void;
  onUpdateActivity: (updated: DistrictActivityCard) => void;
  onAddActivity: (card: DistrictActivityCard) => void;
  onUpdateStationJudge: (updated: StationJudgeState) => void;
  onOpenQrSheet: (payload: QrSheetPayload) => void;
  onOpenMonthlyReport: () => void;
  onToast: (msg: string) => void;
}

const STAGES: ('All' | ActivityStage)[] = ['All', 'Planning', 'Ready / Active', 'Retrospective'];

/** Computes the 2nd Wednesday of the month following `currentDateStr` (YYYY-MM-DD). */
export function computeNextMonthSecondWednesday(currentDateStr: string): string {
  const [y, m] = currentDateStr.split('-').map(Number);
  const baseYear = y || new Date().getFullYear();
  const baseMonthIndex = (m || 1) - 1;
  const nextMonthDate = new Date(Date.UTC(baseYear, baseMonthIndex + 1, 1));
  const year = nextMonthDate.getUTCFullYear();
  const month = nextMonthDate.getUTCMonth();

  // Find first Wednesday (UTC day 3), then add 7 days for 2nd Wednesday
  const firstDayOfWeek = new Date(Date.UTC(year, month, 1)).getUTCDay();
  const offsetToFirstWed = (3 - firstDayOfWeek + 7) % 7;
  const secondWednesdayDay = 1 + offsetToFirstWed + 7;
  const mm = String(month + 1).padStart(2, '0');
  const dd = String(secondWednesdayDay).padStart(2, '0');
  return `${year}-${mm}-${dd}`;
}

export const FrontierRoundtableTab: React.FC<FrontierRoundtableTabProps> = ({
  frontierOnly,
  onToggleFrontierOnly,
  roundtable,
  activities,
  stationJudge,
  onUpdateRoundtable,
  onUpdateActivity,
  onAddActivity,
  onUpdateStationJudge,
  onOpenQrSheet,
  onOpenMonthlyReport,
  onToast,
}) => {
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
    onToast(`Advanced cadence to 2nd Wednesday (${nextWed}) & reset monthly agenda checks`);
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
      `📣 FRONTIER DISTRICT ROUNDTABLE — 2ND WEDNESDAY (${roundtable.nextMeetingDate})`,
      `Location: ${roundtable.location}`,
      `• 6:15 PM: Frontier Commissioner Staff Huddle (with DC/RTC Andy Rimby & DE Abby Wertman)`,
      `• 7:00 PM: Frontier District Roundtable & Unit Leader Breakouts`,
      ``,
      `🌲 Featured Workshop: ${roundtable.workshopBreakoutTopic}`,
      `Theme: ${roundtable.workshopMonthTheme} | Audience: ${roundtable.workshopAudience}`,
      `Key Takeaways: ${roundtable.workshopTakeaways}`,
      ``,
      `Bring a fellow Pack or Troop volunteer — yours in Scouting,`,
      `Chad D. Geist • Frontier District Roundtable & Activities Team`,
    ].join('\n');

  const handleCopyPromoBlurb = async () => {
    triggerHaptic(8);
    try {
      await navigator.clipboard.writeText(buildPromoBlurb());
      onToast('Copied Frontier Roundtable promo blurb for unit leaders!');
    } catch {
      onToast('Clipboard unavailable.');
    }
  };

  const handleSharePromoBlurb = async () => {
    triggerHaptic(8);
    const text = buildPromoBlurb();
    if (navigator.share) {
      try {
        await navigator.share({ title: 'Frontier District Roundtable', text });
        return;
      } catch {
        // cancelled
      }
    }
    await handleCopyPromoBlurb();
  };

  const handleCopyActivityBrief = async (card: DistrictActivityCard) => {
    triggerHaptic(8);
    const text = [
      `FRONTIER DISTRICT ACTIVITY BRIEF — ${card.title.toUpperCase()}`,
      `${card.dateLabel} | Stage: ${card.stage} | Registered Patrols: ${card.patrolCount}`,
      `Volunteer Leads: ${card.volunteerLeads}`,
      `Gear Bins: ${card.gearBins}`,
      `Facility & Safety: ${card.facilityNotes}`,
      ``,
      `Checklist:`,
      ...card.checklist.map((c) => `${c.completed ? '[x]' : '[ ]'} ${c.label}`),
    ].join('\n');
    try {
      await navigator.clipboard.writeText(text);
      onToast(`Copied ${card.title} station lead brief!`);
    } catch {
      onToast('Clipboard unavailable.');
    }
  };

  const handleToggleActivityChecklist = (card: DistrictActivityCard, itemId: string) => {
    triggerHaptic(6);
    onUpdateActivity({
      ...card,
      checklist: card.checklist.map((item) =>
        item.id === itemId ? { ...item, completed: !item.completed } : item
      ),
    });
  };

  const handleAddActivityChecklist = (card: DistrictActivityCard) => {
    const draft = (activityCheckDrafts[card.id] || '').trim();
    if (!draft) return;
    onUpdateActivity({
      ...card,
      checklist: [
        ...card.checklist,
        { id: `chk-${Date.now()}`, label: draft, completed: false },
      ],
    });
    setActivityCheckDrafts((prev) => ({ ...prev, [card.id]: '' }));
  };

  return (
    <div className="space-y-6">
      {/* Android 18 Expressive Hero Card — Frontier Roundtable & Filter Guardrail */}
      <section className="fieldhouse-hero p-5 sm:p-7">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div className="space-y-1.5">
            <span className="inline-block rounded-full bg-white/12 px-3 py-1 text-[11px] font-extrabold uppercase tracking-wider text-emerald-200">
              2nd Wednesday Cadence · Frontier District
            </span>
            <h2 className="text-2xl font-extrabold tracking-tight text-white sm:text-3xl">
              Roundtable &amp; District Activities
            </h2>
            <p className="text-xs sm:text-sm text-emerald-100/80 max-w-xl">
              Coordinating with District/RT Commissioner Andy Rimby &amp; Frontier DE Abby Wertman.
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <button
              type="button"
              onClick={() => {
                triggerHaptic(8);
                onOpenMonthlyReport();
              }}
              className="inline-flex items-center gap-1.5 rounded-full bg-white/14 px-4 py-2.5 text-xs font-extrabold text-white transition hover:bg-white/22"
            >
              <FileText className="h-3.5 w-3.5" />
              Monthly District Report
            </button>

            <button
              id="rt-frontier-only-toggle"
              type="button"
              onClick={() => {
                triggerHaptic(8);
                onToggleFrontierOnly();
              }}
              className={`inline-flex items-center gap-2 rounded-full px-4 py-2.5 text-xs font-extrabold transition ${
                frontierOnly
                  ? 'bg-[#f3be58] text-[#0b1b14] shadow-sm'
                  : 'bg-white/14 text-white'
              }`}
            >
              <Filter className="h-3.5 w-3.5" />
              {frontierOnly
                ? `Frontier Only (${hiddenCouncilCount} Council hidden)`
                : 'Showing Council-Wide'}
            </button>
          </div>
        </div>
      </section>

      {/* 2nd Wednesday Monthly Cadence Dual-Block Card */}
      <section
        aria-label="2nd Wednesday Monthly Cadence Hub"
        className="fieldhouse-card p-5 sm:p-6 space-y-5"
      >
        <div
          className="flex flex-wrap items-center justify-between gap-3 pb-4"
          style={{ borderBottom: '1px solid var(--fh-outline)' }}
        >
          <div className="space-y-1">
            <span
              className="inline-flex items-center gap-1.5 text-xs font-extrabold uppercase tracking-wider"
              style={{ color: 'var(--fh-primary)' }}
            >
              <CalendarClock className="h-4 w-4" />
              2nd Wednesday Monthly Cadence
            </span>
            <h3 className="text-lg font-extrabold tracking-tight sm:text-xl">
              6:15 PM Commissioner Staff → 7:00 PM Frontier Roundtable
            </h3>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <a
              href={buildGoogleMapsSearchUrl(roundtable.location)}
              target="_blank"
              rel="noopener noreferrer"
              className="fh-btn-tonal inline-flex h-10 items-center gap-1.5 px-3.5 text-xs"
            >
              <Navigation className="h-3.5 w-3.5" style={{ color: 'var(--fh-secondary)' }} />
              Maps
            </a>
            <input
              type="date"
              aria-label="Next 2nd Wednesday Roundtable Date"
              value={roundtable.nextMeetingDate}
              onChange={(e) =>
                onUpdateRoundtable({ ...roundtable, nextMeetingDate: e.target.value })
              }
              className="fh-input font-mono text-xs font-bold"
            />
            <button
              type="button"
              onClick={handleRollToNextSecondWednesday}
              title="Advance to next month's 2nd Wednesday and reset agenda checkboxes"
              className="fh-btn-tonal inline-flex h-10 items-center gap-1.5 px-3.5 text-xs"
            >
              <FastForward className="h-3.5 w-3.5" style={{ color: 'var(--fh-primary)' }} />
              Next 2nd Wed
            </button>
          </div>
        </div>

        <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
          {/* Block 1: 6:15 PM District Commissioner Meeting */}
          <div className="fieldhouse-subcard p-4 sm:p-5 space-y-3.5">
            <div className="flex items-center justify-between gap-2">
              <span className="rounded-full bg-amber-500/20 px-3 py-1 font-mono text-[11px] font-extrabold text-amber-400">
                6:15 PM · BLOCK 1
              </span>
              <span className="text-xs font-bold" style={{ color: 'var(--fh-secondary)' }}>
                Andy Rimby &amp; Abby Wertman
              </span>
            </div>
            <h4 className="text-base font-extrabold">District Commissioner Meeting</h4>

            <div className="space-y-2.5">
              {roundtable.commissionerStaffAgenda.map((item) => (
                <label
                  key={item.id}
                  className="fieldhouse-tile-high flex cursor-pointer items-start gap-3 p-3.5"
                >
                  <input
                    type="checkbox"
                    checked={item.completed}
                    onChange={() => handleToggleCadenceItem('commissionerStaffAgenda', item.id)}
                    className="mt-0.5 h-4 w-4 accent-[#d97706]"
                  />
                  <div>
                    <p className={`text-xs font-bold ${item.completed ? 'line-through opacity-65' : ''}`}>
                      {item.label}
                    </p>
                    {item.detail && (
                      <p className="mt-1 text-[11px] leading-relaxed" style={{ color: 'var(--fh-ink-muted)' }}>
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
              className="flex gap-2"
            >
              <input
                type="text"
                placeholder="Add 6:15 PM commissioner topic..."
                value={newDcAgendaText}
                onChange={(e) => setNewDcAgendaText(e.target.value)}
                className="fh-input flex-1 text-xs"
              />
              <button type="submit" className="fh-btn-primary px-4 py-2 text-xs">
                Add
              </button>
            </form>

            <div>
              <label
                className="block text-[11px] font-bold uppercase tracking-wider mb-1.5"
                style={{ color: 'var(--fh-ink-muted)' }}
              >
                Commissioner Cabinet Notes
              </label>
              <textarea
                rows={2}
                value={roundtable.commissionerPrivateNotes}
                onChange={(e) =>
                  onUpdateRoundtable({ ...roundtable, commissionerPrivateNotes: e.target.value })
                }
                className="fh-input w-full text-xs"
              />
            </div>
          </div>

          {/* Block 2: 7:00 PM Frontier District Roundtable */}
          <div className="fieldhouse-subcard p-4 sm:p-5 space-y-3.5">
            <div className="flex items-center justify-between gap-2">
              <span className="rounded-full bg-emerald-500/20 px-3 py-1 font-mono text-[11px] font-extrabold text-emerald-400">
                7:00 PM · BLOCK 2
              </span>
              <span className="text-xs font-bold" style={{ color: 'var(--fh-secondary)' }}>
                All Frontier Packs &amp; Troops
              </span>
            </div>
            <h4 className="text-base font-extrabold">Frontier District Roundtable</h4>
            <div className="space-y-2.5">
              {roundtable.roundtableOpeningAgenda.map((item) => (
                <label
                  key={item.id}
                  className="fieldhouse-tile-high flex cursor-pointer items-start gap-3 p-3.5"
                >
                  <input
                    type="checkbox"
                    checked={item.completed}
                    onChange={() => handleToggleCadenceItem('roundtableOpeningAgenda', item.id)}
                    className="mt-0.5 h-4 w-4 accent-[#d97706]"
                  />
                  <div>
                    <p className={`text-xs font-bold ${item.completed ? 'line-through opacity-65' : ''}`}>
                      {item.label}
                    </p>
                    {item.detail && (
                      <p className="mt-1 text-[11px] leading-relaxed" style={{ color: 'var(--fh-ink-muted)' }}>
                        {item.detail}
                      </p>
                    )}
                  </div>
                </label>
              ))}
            </div>
          </div>
        </div>
      </section>

      {/* Roundtable Workshop & Breakout Planner */}
      <section
        aria-label="Roundtable Workshop and Breakout Planner"
        className="fieldhouse-card p-5 sm:p-6 space-y-5"
      >
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div className="space-y-1">
            <span
              className="inline-flex items-center gap-1.5 text-xs font-extrabold uppercase tracking-wider"
              style={{ color: 'var(--fh-primary)' }}
            >
              <Megaphone className="h-4 w-4" />
              Roundtable Workshop &amp; Breakout Planner
            </span>
            <h3 className="text-lg font-extrabold tracking-tight">
              Monthly Session Prep &amp; Unit Leader Promo Generator
            </h3>
          </div>

          <div className="flex items-center gap-2">
            <button
              id="copy-rt-promo-blurb-btn"
              type="button"
              onClick={handleCopyPromoBlurb}
              className="fh-btn-primary inline-flex h-10 items-center gap-1.5 px-4 text-xs shadow-sm"
            >
              <ClipboardCopy className="h-3.5 w-3.5" />
              Copy Promo Blurb
            </button>
            <button
              type="button"
              onClick={handleSharePromoBlurb}
              className="fh-btn-tonal inline-flex h-10 items-center gap-1.5 px-4 text-xs"
            >
              <Share2 className="h-3.5 w-3.5" />
              Share
            </button>
          </div>
        </div>

        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <div>
            <label className="block text-xs font-bold mb-1.5" style={{ color: 'var(--fh-ink-muted)' }}>
              Month &amp; Theme
            </label>
            <input
              type="text"
              value={roundtable.workshopMonthTheme}
              onChange={(e) =>
                onUpdateRoundtable({ ...roundtable, workshopMonthTheme: e.target.value })
              }
              className="fh-input w-full font-semibold"
            />
          </div>
          <div>
            <label className="block text-xs font-bold mb-1.5" style={{ color: 'var(--fh-ink-muted)' }}>
              Target Audience
            </label>
            <input
              type="text"
              value={roundtable.workshopAudience}
              onChange={(e) =>
                onUpdateRoundtable({ ...roundtable, workshopAudience: e.target.value })
              }
              className="fh-input w-full font-semibold"
            />
          </div>
          <div className="sm:col-span-2">
            <label className="block text-xs font-bold mb-1.5" style={{ color: 'var(--fh-ink-muted)' }}>
              Breakout Topic
            </label>
            <input
              type="text"
              value={roundtable.workshopBreakoutTopic}
              onChange={(e) =>
                onUpdateRoundtable({ ...roundtable, workshopBreakoutTopic: e.target.value })
              }
              className="fh-input w-full font-bold"
              style={{ color: 'var(--fh-primary)' }}
            />
          </div>
          <div className="sm:col-span-2">
            <label className="block text-xs font-bold mb-1.5" style={{ color: 'var(--fh-ink-muted)' }}>
              Leader Takeaways (Included in Promo Blurb)
            </label>
            <textarea
              rows={2}
              value={roundtable.workshopTakeaways}
              onChange={(e) =>
                onUpdateRoundtable({ ...roundtable, workshopTakeaways: e.target.value })
              }
              className="fh-input w-full"
            />
          </div>
        </div>

        <div className="space-y-2.5">
          <span className="text-xs font-bold" style={{ color: 'var(--fh-ink-muted)' }}>
            Handout, Slide &amp; Table Gear Checklist
          </span>
          <div className="space-y-2">
            {roundtable.workshopChecklist.map((chk) => (
              <label
                key={chk.id}
                className="fieldhouse-subcard flex cursor-pointer items-center gap-3 px-4 py-3 text-xs font-medium"
              >
                <input
                  type="checkbox"
                  checked={chk.completed}
                  onChange={() => handleToggleCadenceItem('workshopChecklist', chk.id)}
                  className="h-4 w-4 accent-[#d97706]"
                />
                <span className={chk.completed ? 'line-through opacity-65' : ''}>{chk.label}</span>
              </label>
            ))}
          </div>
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
              placeholder="Add handout or slide prep step..."
              value={newWorkshopCheck}
              onChange={(e) => setNewWorkshopCheck(e.target.value)}
              className="fh-input flex-1"
            />
            <button type="submit" className="fh-btn-tonal px-4 py-2 text-xs">
              + Add
            </button>
          </form>
        </div>
      </section>

      {/* Live Klondike Derby & First Aid Meet Station Judge & Stopwatch */}
      <StationJudgeCard
        stationJudge={stationJudge}
        onUpdateStationJudge={onUpdateStationJudge}
        onOpenQrSheet={onOpenQrSheet}
        onToast={onToast}
      />

      {/* District Activities Board */}
      <section aria-label="District Activities Board" className="space-y-5">
        <div className="fieldhouse-card p-5 space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-2.5">
              <Tent className="h-5 w-5" style={{ color: 'var(--fh-primary)' }} />
              <h3 className="text-lg font-extrabold tracking-tight">District Activities Board</h3>
            </div>
            <button
              type="button"
              onClick={() => setShowNewActivityForm((p) => !p)}
              className="fh-btn-tonal px-4 py-2 text-xs"
            >
              {showNewActivityForm ? 'Cancel' : '+ New Event Card'}
            </button>
          </div>

          <div
            className="flex gap-1.5 overflow-x-auto no-scrollbar rounded-full p-1"
            style={{ backgroundColor: 'var(--fh-surface)' }}
          >
            {STAGES.map((st) => (
              <button
                key={st}
                type="button"
                onClick={() => setStageFilter(st)}
                className={`flex-1 shrink-0 rounded-full px-4 py-2 text-xs font-extrabold transition ${
                  stageFilter === st ? 'fh-btn-primary shadow-xs' : ''
                }`}
                style={stageFilter !== st ? { color: 'var(--fh-ink-muted)' } : undefined}
              >
                {st}
              </button>
            ))}
          </div>

          {showNewActivityForm && (
            <form
              onSubmit={(e) => {
                e.preventDefault();
                if (!newActTitle.trim()) return;
                onAddActivity({
                  id: `act-${Date.now()}`,
                  title: newActTitle.trim(),
                  dateLabel: newActDate.trim() || 'Upcoming Frontier Season',
                  stage: 'Planning',
                  isFrontier: newActFrontier,
                  volunteerLeads: 'Chad Geist, Andy Rimby',
                  gearBins: 'TBD',
                  facilityNotes: 'Confirm host site & SAFEguarding layout',
                  patrolCount: 8,
                  retrospectiveNotes: '',
                  checklist: [],
                });
                setNewActTitle('');
                setNewActDate('');
                setShowNewActivityForm(false);
              }}
              className="fieldhouse-subcard space-y-3 p-4"
            >
              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                <input
                  type="text"
                  required
                  placeholder="Event title (e.g. Frontier Spring Camporee)"
                  value={newActTitle}
                  onChange={(e) => setNewActTitle(e.target.value)}
                  className="fh-input"
                />
                <input
                  type="text"
                  placeholder="Season / Date label"
                  value={newActDate}
                  onChange={(e) => setNewActDate(e.target.value)}
                  className="fh-input"
                />
              </div>
              <div className="flex flex-wrap items-center justify-between gap-2">
                <label className="flex items-center gap-2 text-xs font-semibold">
                  <input
                    type="checkbox"
                    checked={newActFrontier}
                    onChange={(e) => setNewActFrontier(e.target.checked)}
                    className="h-4 w-4 accent-[#d97706]"
                  />
                  Frontier District Event (uncheck for Council-Wide)
                </label>
                <button type="submit" className="fh-btn-primary px-5 py-2 text-xs">
                  Create Event Card
                </button>
              </div>
            </form>
          )}
        </div>

        {visibleActivities.map((card) => {
          const doneTasks = card.checklist.filter((c) => c.completed).length;
          const readinessPct =
            card.checklist.length > 0 ? Math.round((doneTasks / card.checklist.length) * 100) : 100;

          return (
            <article key={card.id} className="fieldhouse-card p-5 sm:p-6 space-y-4">
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div className="space-y-1">
                  <div className="flex flex-wrap items-center gap-2">
                    <span
                      className={`rounded-full px-3 py-1 text-[10px] font-extrabold uppercase ${
                        card.isFrontier
                          ? 'bg-emerald-500/20 text-emerald-400'
                          : 'bg-amber-500/20 text-amber-400'
                      }`}
                    >
                      {card.isFrontier ? 'Frontier District' : 'Council-Wide'}
                    </span>
                    <span className="text-xs font-semibold" style={{ color: 'var(--fh-ink-muted)' }}>
                      {card.dateLabel}
                    </span>
                    <span className="font-mono text-xs font-bold" style={{ color: 'var(--fh-primary)' }}>
                      {readinessPct}% Ready
                    </span>
                  </div>
                  <h4 className="text-lg font-extrabold tracking-tight">{card.title}</h4>
                </div>

                <div className="flex flex-wrap items-center gap-2">
                  <button
                    type="button"
                    onClick={() => {
                      triggerHaptic(8);
                      const fullText = [
                        `FRONTIER DISTRICT STATION CARD — ${card.title.toUpperCase()}`,
                        `${card.dateLabel} | Stage: ${card.stage} | Patrols: ${card.patrolCount}`,
                        `Leads: ${card.volunteerLeads}`,
                        `Gear Bins: ${card.gearBins}`,
                        `Facility / Safety: ${card.facilityNotes}`,
                        ``,
                        `Checklist (${doneTasks}/${card.checklist.length}):`,
                        ...card.checklist.map((c) => `${c.completed ? '[x]' : '[ ]'} ${c.label}`),
                      ].join('\n');
                      const qrText = [
                        `${card.title} (${card.dateLabel})`,
                        `Patrols: ${card.patrolCount} | Leads: ${card.volunteerLeads}`,
                        `Gear: ${card.gearBins}`,
                        ...card.checklist.slice(0, 6).map((c) => `${c.completed ? '[x]' : '[ ]'} ${c.label}`),
                      ].join('\n');
                      onOpenQrSheet({
                        mode: 'qr',
                        title: card.title,
                        subtitle: `${card.dateLabel} • ${card.patrolCount} Patrols • ${readinessPct}% Ready`,
                        qrText,
                        fullText,
                      });
                    }}
                    className="fh-btn-tonal inline-flex h-9 items-center gap-1.5 px-3.5 text-xs"
                    title="Show offline scannable QR code & 1-page printable station sheet"
                  >
                    <QrCode className="h-3.5 w-3.5" style={{ color: 'var(--fh-primary)' }} />
                    QR / Print
                  </button>
                  <button
                    type="button"
                    onClick={() => handleCopyActivityBrief(card)}
                    className="fh-btn-tonal inline-flex h-9 items-center gap-1.5 px-3.5 text-xs"
                  >
                    <ClipboardCopy className="h-3.5 w-3.5" />
                    Brief
                  </button>
                  <select
                    aria-label={`${card.title} stage`}
                    value={card.stage}
                    onChange={(e) =>
                      onUpdateActivity({ ...card, stage: e.target.value as ActivityStage })
                    }
                    className="fh-input py-1.5 text-xs font-bold"
                  >
                    <option value="Planning">Planning</option>
                    <option value="Ready / Active">Ready / Active</option>
                    <option value="Retrospective">Retrospective</option>
                  </select>
                </div>
              </div>

              {/* Patrol Counter & Volunteer Leads */}
              <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-3">
                <div className="fieldhouse-subcard flex items-center justify-between p-4">
                  <div>
                    <span
                      className="text-[11px] font-bold uppercase"
                      style={{ color: 'var(--fh-ink-muted)' }}
                    >
                      Patrol Count
                    </span>
                    <p
                      className="mt-1 font-mono text-2xl font-extrabold"
                      style={{ color: 'var(--fh-primary)' }}
                    >
                      {card.patrolCount}
                    </p>
                  </div>
                  <div className="flex items-center gap-1.5">
                    <button
                      type="button"
                      onClick={() =>
                        onUpdateActivity({ ...card, patrolCount: Math.max(0, card.patrolCount - 1) })
                      }
                      className="fh-btn-tonal flex h-9 w-9 items-center justify-center"
                    >
                      <Minus className="h-4 w-4" />
                    </button>
                    <button
                      type="button"
                      onClick={() =>
                        onUpdateActivity({ ...card, patrolCount: card.patrolCount + 1 })
                      }
                      className="fh-btn-primary flex h-9 w-9 items-center justify-center"
                    >
                      <Plus className="h-4 w-4" />
                    </button>
                  </div>
                </div>

                <div className="sm:col-span-2 fieldhouse-subcard p-4">
                  <label
                    className="flex items-center gap-1.5 text-[11px] font-bold uppercase"
                    style={{ color: 'var(--fh-ink-muted)' }}
                  >
                    <Users className="h-3.5 w-3.5" style={{ color: 'var(--fh-secondary)' }} />
                    Volunteer Leads
                  </label>
                  <input
                    type="text"
                    value={card.volunteerLeads}
                    onChange={(e) =>
                      onUpdateActivity({ ...card, volunteerLeads: e.target.value })
                    }
                    className="mt-1.5 w-full bg-transparent text-xs font-semibold focus:outline-none"
                  />
                </div>
              </div>

              <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-2">
                <div className="fieldhouse-subcard p-4">
                  <label
                    className="block text-[11px] font-bold uppercase"
                    style={{ color: 'var(--fh-ink-muted)' }}
                  >
                    Gear Bins &amp; Station Supplies
                  </label>
                  <textarea
                    rows={2}
                    value={card.gearBins}
                    onChange={(e) => onUpdateActivity({ ...card, gearBins: e.target.value })}
                    className="mt-1.5 w-full bg-transparent text-xs leading-relaxed focus:outline-none"
                  />
                </div>
                <div className="fieldhouse-subcard p-4">
                  <label
                    className="block text-[11px] font-bold uppercase"
                    style={{ color: 'var(--fh-ink-muted)' }}
                  >
                    Facility &amp; Safety Notes
                  </label>
                  <textarea
                    rows={2}
                    value={card.facilityNotes}
                    onChange={(e) => onUpdateActivity({ ...card, facilityNotes: e.target.value })}
                    className="mt-1.5 w-full bg-transparent text-xs leading-relaxed focus:outline-none"
                  />
                </div>
              </div>

              <div className="fieldhouse-subcard p-4">
                <label
                  className="flex items-center gap-1.5 text-[11px] font-bold uppercase"
                  style={{ color: 'var(--fh-primary)' }}
                >
                  <Flag className="h-3.5 w-3.5" />
                  Template &amp; Retrospective Playbook Notes
                </label>
                <textarea
                  rows={2}
                  value={card.retrospectiveNotes}
                  onChange={(e) =>
                    onUpdateActivity({ ...card, retrospectiveNotes: e.target.value })
                  }
                  className="mt-1.5 w-full bg-transparent text-xs leading-relaxed focus:outline-none"
                />
              </div>

              {/* Event Checklist */}
              <div className="space-y-2">
                {card.checklist.map((item) => (
                  <label
                    key={item.id}
                    className="fieldhouse-subcard flex cursor-pointer items-center gap-3 px-4 py-3 text-xs font-medium"
                  >
                    <input
                      type="checkbox"
                      checked={item.completed}
                      onChange={() => handleToggleActivityChecklist(card, item.id)}
                      className="h-4 w-4 accent-[#d97706]"
                    />
                    <span className={item.completed ? 'line-through opacity-65' : ''}>
                      {item.label}
                    </span>
                  </label>
                ))}

                <div className="flex gap-2 pt-1">
                  <input
                    type="text"
                    placeholder="Add station or logistics task..."
                    value={activityCheckDrafts[card.id] || ''}
                    onChange={(e) =>
                      setActivityCheckDrafts((prev) => ({ ...prev, [card.id]: e.target.value }))
                    }
                    onKeyDown={(e) => {
                      if (e.key === 'Enter') {
                        e.preventDefault();
                        handleAddActivityChecklist(card);
                      }
                    }}
                    className="fh-input flex-1"
                  />
                  <button
                    type="button"
                    onClick={() => handleAddActivityChecklist(card)}
                    className="fh-btn-tonal px-4 py-2 text-xs"
                  >
                    + Task
                  </button>
                </div>
              </div>
            </article>
          );
        })}
      </section>
    </div>
  );
};
