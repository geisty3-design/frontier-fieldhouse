import React, { useState } from 'react';
import {
  CalendarClock,
  ClipboardCopy,
  Filter,
  Flag,
  Megaphone,
  Minus,
  Plus,
  Tent,
  Users,
} from 'lucide-react';
import { ActivityStage, DistrictActivityCard, RoundtableCadenceState } from '../types';

interface FrontierRoundtableTabProps {
  frontierOnly: boolean;
  onToggleFrontierOnly: () => void;
  roundtable: RoundtableCadenceState;
  activities: DistrictActivityCard[];
  onUpdateRoundtable: (updated: RoundtableCadenceState) => void;
  onUpdateActivity: (updated: DistrictActivityCard) => void;
  onAddActivity: (card: DistrictActivityCard) => void;
  onToast: (msg: string) => void;
}

const STAGES: ('All' | ActivityStage)[] = ['All', 'Planning', 'Ready / Active', 'Retrospective'];

export const FrontierRoundtableTab: React.FC<FrontierRoundtableTabProps> = ({
  frontierOnly,
  onToggleFrontierOnly,
  roundtable,
  activities,
  onUpdateRoundtable,
  onUpdateActivity,
  onAddActivity,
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

  const handleToggleCadenceItem = (
    listKey: 'commissionerStaffAgenda' | 'roundtableOpeningAgenda' | 'workshopChecklist',
    itemId: string
  ) => {
    onUpdateRoundtable({
      ...roundtable,
      [listKey]: roundtable[listKey].map((item) =>
        item.id === itemId ? { ...item, completed: !item.completed } : item
      ),
    });
  };

  const handleCopyPromoBlurb = async () => {
    const blurb = [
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

    try {
      await navigator.clipboard.writeText(blurb);
      onToast('Copied Frontier Roundtable promo blurb for unit leaders!');
    } catch {
      onToast('Clipboard unavailable.');
    }
  };

  const handleToggleActivityChecklist = (card: DistrictActivityCard, itemId: string) => {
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
    <div className="space-y-5">
      {/* Persistent Frontier Only Filter Banner */}
      <section className="fieldhouse-card rounded-2xl p-3.5">
        <div className="flex flex-wrap items-center justify-between gap-2.5">
          <div>
            <h2 className="text-sm font-extrabold uppercase tracking-wider text-[#f59e0b]">
              Frontier District Roundtable &amp; Activities
            </h2>
            <p className="text-xs text-[#9cb3a5]">
              Working alongside District/RT Commissioner Andy Rimby &amp; Frontier DE Abby Wertman
            </p>
          </div>

          <button
            id="rt-frontier-only-toggle"
            type="button"
            onClick={onToggleFrontierOnly}
            className={`inline-flex items-center gap-1.5 rounded-xl border px-3 py-2 text-xs font-extrabold transition ${
              frontierOnly
                ? 'border-[#84a98c]/50 bg-[#234235] text-[#e6f4ea]'
                : 'border-amber-500/45 bg-amber-950/60 text-amber-200'
            }`}
          >
            <Filter className="h-3.5 w-3.5" />
            {frontierOnly
              ? `Frontier Only: ON (${hiddenCouncilCount} Council-Wide hidden)`
              : 'Frontier Only: OFF (Showing Council-Wide)'}
          </button>
        </div>
      </section>

      {/* 2nd Wednesday Monthly Cadence Dual-Block Card */}
      <section aria-label="2nd Wednesday Monthly Cadence Hub" className="fieldhouse-card rounded-2xl p-4">
        <div className="flex flex-wrap items-center justify-between gap-2 border-b border-[#2a473a] pb-3">
          <div>
            <span className="inline-flex items-center gap-1 text-[11px] font-bold uppercase tracking-wider text-[#84a98c]">
              <CalendarClock className="h-3.5 w-3.5 text-[#f59e0b]" />
              2nd Wednesday Monthly Cadence Hub
            </span>
            <h3 className="text-lg font-extrabold text-[#f3f6f1]">
              6:15 PM Commissioner Staff → 7:00 PM Frontier Roundtable
            </h3>
          </div>
          <input
            type="date"
            aria-label="Next 2nd Wednesday Roundtable Date"
            value={roundtable.nextMeetingDate}
            onChange={(e) =>
              onUpdateRoundtable({ ...roundtable, nextMeetingDate: e.target.value })
            }
            className="rounded-xl border border-[#2a473a] bg-[#0f1f18] px-3 py-1.5 font-mono text-xs font-bold text-[#f59e0b]"
          />
        </div>

        <div className="mt-3.5 grid grid-cols-1 gap-3.5 md:grid-cols-2">
          {/* Block 1: 6:15 PM District Commissioner Meeting */}
          <div className="fieldhouse-subcard rounded-xl p-3">
            <div className="flex items-center justify-between">
              <span className="rounded-md bg-amber-500/20 border border-amber-500/35 px-2 py-0.5 font-mono text-[11px] font-extrabold text-amber-200">
                6:15 PM • BLOCK 1
              </span>
              <span className="text-[11px] font-semibold text-[#84a98c]">
                Andy Rimby &amp; Abby Wertman
              </span>
            </div>
            <h4 className="mt-1.5 text-sm font-extrabold text-[#f3f6f1]">
              District Commissioner Meeting
            </h4>
            <div className="mt-2 space-y-1.5">
              {roundtable.commissionerStaffAgenda.map((item) => (
                <label
                  key={item.id}
                  className="flex cursor-pointer items-start gap-2 rounded-lg border border-[#2a473a]/80 bg-[#162921]/75 p-2"
                >
                  <input
                    type="checkbox"
                    checked={item.completed}
                    onChange={() => handleToggleCadenceItem('commissionerStaffAgenda', item.id)}
                    className="mt-0.5 h-4 w-4 accent-[#d97706]"
                  />
                  <div>
                    <p
                      className={`text-xs font-bold ${
                        item.completed ? 'line-through text-[#9cb3a5]' : 'text-[#f3f6f1]'
                      }`}
                    >
                      {item.label}
                    </p>
                    {item.detail && <p className="mt-0.5 text-[11px] text-[#b7c7bd]">{item.detail}</p>}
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
                    {
                      id: `dc-${Date.now()}`,
                      label: newDcAgendaText.trim(),
                      completed: false,
                    },
                  ],
                });
                setNewDcAgendaText('');
              }}
              className="mt-2 flex gap-1.5"
            >
              <input
                type="text"
                placeholder="Add 6:15 PM commissioner topic..."
                value={newDcAgendaText}
                onChange={(e) => setNewDcAgendaText(e.target.value)}
                className="flex-1 rounded-lg border border-[#2a473a] bg-[#0f1f18] px-2.5 py-1 text-xs text-[#f3f6f1]"
              />
              <button
                type="submit"
                className="rounded-lg bg-[#234235] px-2.5 py-1 text-xs font-bold text-[#d8f3dc]"
              >
                Add
              </button>
            </form>

            <div className="mt-2.5">
              <label className="block text-[10px] font-bold uppercase tracking-wider text-[#9cb3a5]">
                Commissioner Cabinet Notes
              </label>
              <textarea
                rows={2}
                value={roundtable.commissionerPrivateNotes}
                onChange={(e) =>
                  onUpdateRoundtable({ ...roundtable, commissionerPrivateNotes: e.target.value })
                }
                className="mt-1 w-full rounded-lg border border-[#2a473a] bg-[#0f1f18] px-2.5 py-1.5 text-xs text-[#dce6df]"
              />
            </div>
          </div>

          {/* Block 2: 7:00 PM Frontier District Roundtable */}
          <div className="fieldhouse-subcard rounded-xl p-3">
            <div className="flex items-center justify-between">
              <span className="rounded-md bg-emerald-500/20 border border-emerald-500/35 px-2 py-0.5 font-mono text-[11px] font-extrabold text-emerald-200">
                7:00 PM • BLOCK 2
              </span>
              <span className="text-[11px] font-semibold text-[#84a98c]">
                All Frontier Packs &amp; Troops
              </span>
            </div>
            <h4 className="mt-1.5 text-sm font-extrabold text-[#f3f6f1]">
              Frontier District Roundtable
            </h4>
            <div className="mt-2 space-y-1.5">
              {roundtable.roundtableOpeningAgenda.map((item) => (
                <label
                  key={item.id}
                  className="flex cursor-pointer items-start gap-2 rounded-lg border border-[#2a473a]/80 bg-[#162921]/75 p-2"
                >
                  <input
                    type="checkbox"
                    checked={item.completed}
                    onChange={() => handleToggleCadenceItem('roundtableOpeningAgenda', item.id)}
                    className="mt-0.5 h-4 w-4 accent-[#d97706]"
                  />
                  <div>
                    <p
                      className={`text-xs font-bold ${
                        item.completed ? 'line-through text-[#9cb3a5]' : 'text-[#f3f6f1]'
                      }`}
                    >
                      {item.label}
                    </p>
                    {item.detail && <p className="mt-0.5 text-[11px] text-[#b7c7bd]">{item.detail}</p>}
                  </div>
                </label>
              ))}
            </div>
          </div>
        </div>
      </section>

      {/* Roundtable Workshop & Breakout Planner */}
      <section aria-label="Roundtable Workshop and Breakout Planner" className="fieldhouse-card rounded-2xl p-4">
        <div className="flex flex-wrap items-start justify-between gap-2">
          <div>
            <span className="inline-flex items-center gap-1 text-[11px] font-bold uppercase tracking-wider text-[#f59e0b]">
              <Megaphone className="h-3.5 w-3.5" />
              Roundtable Workshop &amp; Breakout Planner
            </span>
            <h3 className="text-base font-extrabold text-[#f3f6f1]">
              Monthly Session Prep &amp; Unit Leader Promo Generator
            </h3>
          </div>
          <button
            id="copy-rt-promo-blurb-btn"
            type="button"
            onClick={handleCopyPromoBlurb}
            className="inline-flex items-center gap-1.5 rounded-xl bg-[#d97706] px-3.5 py-2 text-xs font-extrabold text-[#0f1f18] transition hover:bg-[#f59e0b]"
          >
            <ClipboardCopy className="h-3.5 w-3.5" />
            Copy Promo Blurb
          </button>
        </div>

        <div className="mt-3 grid grid-cols-1 gap-3 sm:grid-cols-2">
          <div>
            <label className="block text-[11px] font-bold text-[#9cb3a5]">Month &amp; Theme</label>
            <input
              type="text"
              value={roundtable.workshopMonthTheme}
              onChange={(e) =>
                onUpdateRoundtable({ ...roundtable, workshopMonthTheme: e.target.value })
              }
              className="mt-1 w-full rounded-xl border border-[#2a473a] bg-[#0f1f18] px-3 py-2 text-xs font-semibold text-[#f3f6f1]"
            />
          </div>
          <div>
            <label className="block text-[11px] font-bold text-[#9cb3a5]">Target Audience</label>
            <input
              type="text"
              value={roundtable.workshopAudience}
              onChange={(e) =>
                onUpdateRoundtable({ ...roundtable, workshopAudience: e.target.value })
              }
              className="mt-1 w-full rounded-xl border border-[#2a473a] bg-[#0f1f18] px-3 py-2 text-xs font-semibold text-[#f3f6f1]"
            />
          </div>
          <div className="sm:col-span-2">
            <label className="block text-[11px] font-bold text-[#9cb3a5]">Breakout Topic</label>
            <input
              type="text"
              value={roundtable.workshopBreakoutTopic}
              onChange={(e) =>
                onUpdateRoundtable({ ...roundtable, workshopBreakoutTopic: e.target.value })
              }
              className="mt-1 w-full rounded-xl border border-[#2a473a] bg-[#0f1f18] px-3 py-2 text-xs font-bold text-[#f59e0b]"
            />
          </div>
          <div className="sm:col-span-2">
            <label className="block text-[11px] font-bold text-[#9cb3a5]">
              Leader Takeaways (Included in Promo Blurb)
            </label>
            <textarea
              rows={2}
              value={roundtable.workshopTakeaways}
              onChange={(e) =>
                onUpdateRoundtable({ ...roundtable, workshopTakeaways: e.target.value })
              }
              className="mt-1 w-full rounded-xl border border-[#2a473a] bg-[#0f1f18] px-3 py-2 text-xs text-[#dce6df]"
            />
          </div>
        </div>

        <div className="mt-3">
          <span className="text-xs font-bold text-[#cbd5ce]">Handout, Slide &amp; Table Gear Checklist</span>
          <div className="mt-1.5 space-y-1.5">
            {roundtable.workshopChecklist.map((chk) => (
              <label
                key={chk.id}
                className="flex cursor-pointer items-center gap-2.5 rounded-lg border border-[#2a473a] bg-[#0f1f18]/75 px-3 py-2 text-xs"
              >
                <input
                  type="checkbox"
                  checked={chk.completed}
                  onChange={() => handleToggleCadenceItem('workshopChecklist', chk.id)}
                  className="h-4 w-4 accent-[#d97706]"
                />
                <span className={chk.completed ? 'line-through text-[#9cb3a5]' : 'text-[#f3f6f1]'}>
                  {chk.label}
                </span>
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
            className="mt-2 flex gap-2"
          >
            <input
              type="text"
              placeholder="Add handout or slide prep step..."
              value={newWorkshopCheck}
              onChange={(e) => setNewWorkshopCheck(e.target.value)}
              className="flex-1 rounded-xl border border-[#2a473a] bg-[#0f1f18] px-3 py-1.5 text-xs text-[#f3f6f1]"
            />
            <button
              type="submit"
              className="rounded-xl bg-[#234235] border border-[#84a98c]/40 px-3 py-1.5 text-xs font-bold text-[#e6f4ea]"
            >
              + Add
            </button>
          </form>
        </div>
      </section>

      {/* District Activities Board (Kanban / Checklist Cards) */}
      <section aria-label="District Activities Board" className="space-y-3">
        <div className="fieldhouse-card rounded-2xl p-3.5">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div className="flex items-center gap-2">
              <Tent className="h-4 w-4 text-[#f59e0b]" />
              <h3 className="text-base font-extrabold text-[#f3f6f1]">District Activities Board</h3>
            </div>
            <button
              type="button"
              onClick={() => setShowNewActivityForm((p) => !p)}
              className="rounded-xl bg-[#234235] border border-[#84a98c]/40 px-3 py-1.5 text-xs font-bold text-[#e6f4ea]"
            >
              {showNewActivityForm ? 'Cancel' : '+ New Event Card'}
            </button>
          </div>

          <div className="mt-2.5 flex gap-1.5 overflow-x-auto no-scrollbar">
            {STAGES.map((st) => (
              <button
                key={st}
                type="button"
                onClick={() => setStageFilter(st)}
                className={`shrink-0 rounded-xl px-3 py-1 text-xs font-bold transition ${
                  stageFilter === st
                    ? 'bg-[#d97706] text-[#0f1f18]'
                    : 'border border-[#2a473a] bg-[#0f1f18] text-[#b7c7bd]'
                }`}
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
              className="mt-3 space-y-2 rounded-xl border border-[#d97706]/40 bg-[#0f1f18] p-3"
            >
              <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                <input
                  type="text"
                  required
                  placeholder="Event title (e.g. Frontier Spring Camporee)"
                  value={newActTitle}
                  onChange={(e) => setNewActTitle(e.target.value)}
                  className="rounded-lg border border-[#2a473a] bg-[#162921] px-2.5 py-1.5 text-xs text-[#f3f6f1]"
                />
                <input
                  type="text"
                  placeholder="Season / Date label"
                  value={newActDate}
                  onChange={(e) => setNewActDate(e.target.value)}
                  className="rounded-lg border border-[#2a473a] bg-[#162921] px-2.5 py-1.5 text-xs text-[#f3f6f1]"
                />
              </div>
              <div className="flex items-center justify-between">
                <label className="flex items-center gap-2 text-xs text-[#cbd5ce]">
                  <input
                    type="checkbox"
                    checked={newActFrontier}
                    onChange={(e) => setNewActFrontier(e.target.checked)}
                    className="accent-[#d97706]"
                  />
                  Frontier District Event (uncheck for Council-Wide)
                </label>
                <button
                  type="submit"
                  className="rounded-lg bg-[#d97706] px-3 py-1.5 text-xs font-extrabold text-[#0f1f18]"
                >
                  Create Event Card
                </button>
              </div>
            </form>
          )}
        </div>

        {visibleActivities.map((card) => (
          <article key={card.id} className="fieldhouse-card rounded-2xl p-4 space-y-3">
            <div className="flex flex-wrap items-start justify-between gap-2">
              <div>
                <div className="flex flex-wrap items-center gap-2">
                  <span
                    className={`rounded-md px-2 py-0.5 text-[10px] font-extrabold uppercase ${
                      card.isFrontier
                        ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/35'
                        : 'bg-amber-500/20 text-amber-200 border border-amber-500/35'
                    }`}
                  >
                    {card.isFrontier ? 'Frontier District' : 'Council-Wide'}
                  </span>
                  <span className="text-xs font-semibold text-[#84a98c]">{card.dateLabel}</span>
                </div>
                <h4 className="mt-1 text-base font-extrabold text-[#f3f6f1]">{card.title}</h4>
              </div>

              <div className="flex items-center gap-2">
                <select
                  aria-label={`${card.title} stage`}
                  value={card.stage}
                  onChange={(e) =>
                    onUpdateActivity({ ...card, stage: e.target.value as ActivityStage })
                  }
                  className="rounded-lg border border-[#2a473a] bg-[#0f1f18] px-2.5 py-1 text-xs font-bold text-[#f59e0b]"
                >
                  <option value="Planning">Planning</option>
                  <option value="Ready / Active">Ready / Active</option>
                  <option value="Retrospective">Retrospective</option>
                </select>
              </div>
            </div>

            {/* Patrol Counter & Volunteer Leads */}
            <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-3">
              <div className="fieldhouse-subcard flex items-center justify-between rounded-xl p-2.5">
                <div>
                  <span className="text-[10px] font-bold uppercase text-[#9cb3a5]">Patrol Count</span>
                  <p className="font-mono text-lg font-extrabold text-[#f59e0b]">{card.patrolCount}</p>
                </div>
                <div className="flex items-center gap-1">
                  <button
                    type="button"
                    onClick={() =>
                      onUpdateActivity({ ...card, patrolCount: Math.max(0, card.patrolCount - 1) })
                    }
                    className="flex h-7 w-7 items-center justify-center rounded-lg border border-[#2a473a] bg-[#162921]"
                  >
                    <Minus className="h-3.5 w-3.5" />
                  </button>
                  <button
                    type="button"
                    onClick={() =>
                      onUpdateActivity({ ...card, patrolCount: card.patrolCount + 1 })
                    }
                    className="flex h-7 w-7 items-center justify-center rounded-lg bg-[#d97706] text-[#0f1f18]"
                  >
                    <Plus className="h-3.5 w-3.5" />
                  </button>
                </div>
              </div>

              <div className="sm:col-span-2 fieldhouse-subcard rounded-xl p-2.5">
                <label className="flex items-center gap-1 text-[10px] font-bold uppercase text-[#9cb3a5]">
                  <Users className="h-3 w-3 text-[#84a98c]" />
                  Volunteer Leads
                </label>
                <input
                  type="text"
                  value={card.volunteerLeads}
                  onChange={(e) => onUpdateActivity({ ...card, volunteerLeads: e.target.value })}
                  className="mt-0.5 w-full bg-transparent text-xs font-semibold text-[#f3f6f1] focus:outline-none"
                />
              </div>
            </div>

            <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
              <div className="fieldhouse-subcard rounded-xl p-2.5">
                <label className="block text-[10px] font-bold uppercase text-[#9cb3a5]">
                  Gear Bins &amp; Station Supplies
                </label>
                <textarea
                  rows={2}
                  value={card.gearBins}
                  onChange={(e) => onUpdateActivity({ ...card, gearBins: e.target.value })}
                  className="mt-1 w-full bg-transparent text-xs text-[#dce6df] focus:outline-none"
                />
              </div>
              <div className="fieldhouse-subcard rounded-xl p-2.5">
                <label className="block text-[10px] font-bold uppercase text-[#9cb3a5]">
                  Facility &amp; Safety Notes
                </label>
                <textarea
                  rows={2}
                  value={card.facilityNotes}
                  onChange={(e) => onUpdateActivity({ ...card, facilityNotes: e.target.value })}
                  className="mt-1 w-full bg-transparent text-xs text-[#dce6df] focus:outline-none"
                />
              </div>
            </div>

            <div className="fieldhouse-subcard rounded-xl p-2.5">
              <label className="flex items-center gap-1 text-[10px] font-bold uppercase text-[#f59e0b]">
                <Flag className="h-3 w-3" />
                Template &amp; Retrospective Playbook Notes
              </label>
              <textarea
                rows={2}
                value={card.retrospectiveNotes}
                onChange={(e) => onUpdateActivity({ ...card, retrospectiveNotes: e.target.value })}
                className="mt-1 w-full bg-transparent text-xs text-[#dce6df] focus:outline-none"
              />
            </div>

            {/* Event Checklist */}
            <div className="space-y-1.5">
              {card.checklist.map((item) => (
                <label
                  key={item.id}
                  className="flex cursor-pointer items-center gap-2.5 rounded-lg border border-[#2a473a] bg-[#0f1f18]/80 px-3 py-2 text-xs"
                >
                  <input
                    type="checkbox"
                    checked={item.completed}
                    onChange={() => handleToggleActivityChecklist(card, item.id)}
                    className="h-4 w-4 accent-[#d97706]"
                  />
                  <span className={item.completed ? 'line-through text-[#9cb3a5]' : 'text-[#f3f6f1]'}>
                    {item.label}
                  </span>
                </label>
              ))}

              <div className="flex gap-1.5 pt-1">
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
                  className="flex-1 rounded-xl border border-[#2a473a] bg-[#0f1f18] px-3 py-1.5 text-xs text-[#f3f6f1]"
                />
                <button
                  type="button"
                  onClick={() => handleAddActivityChecklist(card)}
                  className="rounded-xl bg-[#234235] border border-[#84a98c]/40 px-3 py-1.5 text-xs font-bold text-[#e6f4ea]"
                >
                  + Task
                </button>
              </div>
            </div>
          </article>
        ))}
      </section>
    </div>
  );
};
