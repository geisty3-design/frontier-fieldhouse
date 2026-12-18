import React, { useState } from 'react';
import {
  AlertTriangle,
  Archive,
  Car,
  CheckCircle2,
  ClipboardCopy,
  Flame,
  Minus,
  Plus,
  ShieldAlert,
  ShieldCheck,
  Sparkles,
  Trash2,
  Users,
} from 'lucide-react';
import {
  HmsrSummerCampState,
  OutingCalculatorState,
  TroopCollaborator,
  TroopEventCampaign,
} from '../types';
import { TROOP_377_COLLABORATORS } from '../seedData';

interface Troop377TabProps {
  campaigns: TroopEventCampaign[];
  hmsrCamp: HmsrSummerCampState;
  calculator: OutingCalculatorState;
  onUpdateCampaign: (updated: TroopEventCampaign) => void;
  onAddCampaign: (created: TroopEventCampaign) => void;
  onUpdateHmsrCamp: (updated: HmsrSummerCampState) => void;
  onUpdateCalculator: (updated: OutingCalculatorState) => void;
  onToast: (msg: string) => void;
}

export const Troop377Tab: React.FC<Troop377TabProps> = ({
  campaigns,
  hmsrCamp,
  calculator,
  onUpdateCampaign,
  onAddCampaign,
  onUpdateHmsrCamp,
  onUpdateCalculator,
  onToast,
}) => {
  const [selectedCollaborator, setSelectedCollaborator] = useState<TroopCollaborator | 'All'>('All');
  const [showArchived, setShowArchived] = useState<boolean>(true);
  const [taskDrafts, setTaskDrafts] = useState<Record<string, string>>({});
  const [taskAssignees, setTaskAssignees] = useState<Record<string, TroopCollaborator>>({});
  const [newLeaderName, setNewLeaderName] = useState('');
  const [newLeaderWindow, setNewLeaderWindow] = useState('Full Week');

  const visibleCampaigns = campaigns.filter((c) => {
    if (!showArchived && c.status === 'Archived') return false;
    if (selectedCollaborator !== 'All' && !c.collaborators.includes(selectedCollaborator)) {
      return false;
    }
    return true;
  });

  const handleToggleCampaignCollaborator = (
    camp: TroopEventCampaign,
    person: TroopCollaborator
  ) => {
    const exists = camp.collaborators.includes(person);
    const next = exists
      ? camp.collaborators.filter((p) => p !== person)
      : [...camp.collaborators, person];
    onUpdateCampaign({ ...camp, collaborators: next });
  };

  const handleCopyCampaignBrief = async (camp: TroopEventCampaign) => {
    const openSteps = camp.checklist
      .filter((i) => !i.completed)
      .map((i) => `• [ ] ${i.label}${i.assignee ? ` (${i.assignee})` : ''}${i.dueDate ? ` — Due ${i.dueDate}` : ''}`)
      .join('\n');

    const text = [
      `TROOP 377 SPECIAL EVENTS — ${camp.title.toUpperCase()}`,
      `${camp.keyDateLabel} | Status: ${camp.status}`,
      `Team: ${camp.collaborators.join(', ')}`,
      `Progress: ${camp.currentProgressLabel} (Target: ${camp.targetUnitsOrGoal})`,
      ``,
      `Cutoffs: ${camp.cutoffNote}`,
      `Logistics: ${camp.sortingAndDeliveryPlan}`,
      openSteps ? `\nNext Action Items:\n${openSteps}` : '',
    ].join('\n');

    try {
      await navigator.clipboard.writeText(text);
      onToast(`Copied ${camp.title} update for Troop 377 committee!`);
    } catch {
      onToast('Clipboard unavailable.');
    }
  };

  // Outing Seatbelt & Ratio Calculator Logic (Early 2027 GTSS compliant)
  const totalAdultsDrivingOrLeading =
    calculator.registered21PlusLeaders + calculator.additionalAdultDrivers;
  const totalPassengers = calculator.youthCount + totalAdultsDrivingOrLeading;
  const totalSeatbelts = calculator.vehicles.reduce((sum, v) => sum + Math.max(0, v.seatbelts), 0);
  const seatbeltDelta = totalSeatbelts - totalPassengers;

  const hasTwoDeep21Plus = calculator.registered21PlusLeaders >= 2;
  const femaleLeaderRequired = calculator.isOvernight && calculator.femaleYouthAttending;
  const femaleLeaderSatisfied =
    !femaleLeaderRequired || calculator.registeredFemale21PlusLeaders >= 1;

  // Check 1-on-1 vehicle risk:
  // Non-parent-only vehicles need capacity and youth/adult counts allowing >=2 youth per single-adult car (or >=2 adults + 1 youth).
  const standardVehicles = calculator.vehicles.filter((v) => !v.parentOnlyOwnChild);
  const parentOwnChildVehicles = calculator.vehicles.filter((v) => v.parentOnlyOwnChild);
  const remainingYouthForPool = Math.max(0, calculator.youthCount - parentOwnChildVehicles.length);
  const remainingAdultsForPool = Math.max(
    0,
    totalAdultsDrivingOrLeading - parentOwnChildVehicles.length
  );

  const twoSeatNonParentVehicle = standardVehicles.some((v) => v.seatbelts <= 2);
  // If there is exactly 1 youth in the shared pool and only 1 adult in that car, that creates a 1-on-1 conflict unless >=2 adults ride together
  const singleYouthConflict =
    remainingYouthForPool === 1 && remainingAdultsForPool < 2;
  // Also warn if number of standard vehicles > floor(remainingYouthForPool / 2) when single-adult drivers are used without extra co-adults
  const carsNeedingMultipleYouth = Math.max(
    0,
    standardVehicles.length - Math.max(0, remainingAdultsForPool - standardVehicles.length)
  );
  const potentialSplit1on1Warning =
    standardVehicles.length > 0 &&
    remainingYouthForPool > 0 &&
    remainingYouthForPool < carsNeedingMultipleYouth * 2 &&
    !(remainingYouthForPool === 1 && remainingAdultsForPool >= 2 && standardVehicles.length === 1);

  const noOneOnOnePass =
    !twoSeatNonParentVehicle && !singleYouthConflict && !potentialSplit1on1Warning;

  const overallOutingSafe =
    seatbeltDelta >= 0 &&
    calculator.vehicles.length <= totalAdultsDrivingOrLeading &&
    hasTwoDeep21Plus &&
    femaleLeaderSatisfied &&
    noOneOnOnePass;

  const youthAhmrPct =
    hmsrCamp.youthAttendingCount > 0
      ? Math.min(
          100,
          Math.round((hmsrCamp.youthPartCPhysicalCount / hmsrCamp.youthAttendingCount) * 100)
        )
      : 0;

  return (
    <div className="space-y-5">
      {/* Collaborator Filter Bar & Fundraisers Header */}
      <section aria-label="Troop 377 Special Events Hub" className="fieldhouse-card rounded-2xl p-3.5">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h2 className="text-sm font-extrabold uppercase tracking-wider text-[#f59e0b]">
              Troop 377 Special Events &amp; Outings
            </h2>
            <p className="text-xs text-[#9cb3a5]">
              Assistant Scoutmaster &amp; Special Events Chair • Tap collaborator chip to filter
            </p>
          </div>
          <button
            type="button"
            onClick={() => setShowArchived((p) => !p)}
            className={`inline-flex items-center gap-1 rounded-xl border px-2.5 py-1.5 text-xs font-bold ${
              showArchived
                ? 'border-[#84a98c]/45 bg-[#234235] text-[#e6f4ea]'
                : 'border-[#2a473a] bg-[#0f1f18] text-[#9cb3a5]'
            }`}
          >
            <Archive className="h-3.5 w-3.5" />
            {showArchived ? 'Archive Shown' : 'Show Dec 10 Archive'}
          </button>
        </div>

        <div className="mt-2.5 flex gap-1.5 overflow-x-auto no-scrollbar pb-0.5">
          <button
            type="button"
            onClick={() => setSelectedCollaborator('All')}
            className={`shrink-0 rounded-xl px-3 py-1 text-xs font-bold ${
              selectedCollaborator === 'All'
                ? 'bg-[#d97706] text-[#0f1f18]'
                : 'border border-[#2a473a] bg-[#0f1f18] text-[#b7c7bd]'
            }`}
          >
            All Team ({TROOP_377_COLLABORATORS.length})
          </button>
          {TROOP_377_COLLABORATORS.map((person) => (
            <button
              key={person}
              type="button"
              onClick={() => setSelectedCollaborator(person)}
              className={`shrink-0 rounded-xl px-3 py-1 text-xs font-bold transition ${
                selectedCollaborator === person
                  ? 'bg-[#d97706] text-[#0f1f18]'
                  : 'border border-[#2a473a] bg-[#0f1f18] text-[#b7c7bd] hover:border-[#84a98c]/45'
              }`}
            >
              {person}
            </button>
          ))}
        </div>
      </section>

      {/* Fundraiser & Special Event Cards */}
      <section className="space-y-3.5">
        {visibleCampaigns.map((camp) => (
          <article key={camp.id} className="fieldhouse-card rounded-2xl p-4 space-y-3">
            <div className="flex flex-wrap items-start justify-between gap-2">
              <div>
                <div className="flex flex-wrap items-center gap-2">
                  <span
                    className={`rounded-md px-2 py-0.5 text-[10px] font-extrabold uppercase ${
                      camp.status === 'Active'
                        ? 'bg-amber-500/20 text-amber-200 border border-amber-500/40'
                        : 'bg-[#0f1f18] text-[#9cb3a5] border border-[#2a473a]'
                    }`}
                  >
                    {camp.status === 'Active' ? 'Active Campaign' : 'Completed & Archived'}
                  </span>
                  <span className="font-mono text-xs font-bold text-[#f59e0b]">{camp.keyDateLabel}</span>
                </div>
                <h3 className="mt-1 text-base font-extrabold text-[#f3f6f1]">{camp.title}</h3>
              </div>

              <div className="flex items-center gap-1.5">
                <button
                  type="button"
                  onClick={() => handleCopyCampaignBrief(camp)}
                  className="inline-flex items-center gap-1 rounded-xl border border-[#84a98c]/40 bg-[#234235] px-2.5 py-1.5 text-xs font-bold text-[#e6f4ea]"
                >
                  <ClipboardCopy className="h-3.5 w-3.5" />
                  Copy Brief
                </button>
                <button
                  type="button"
                  onClick={() =>
                    onUpdateCampaign({
                      ...camp,
                      status: camp.status === 'Active' ? 'Archived' : 'Active',
                    })
                  }
                  className="rounded-xl border border-[#2a473a] bg-[#0f1f18] px-2.5 py-1.5 text-xs font-semibold text-[#9cb3a5] hover:text-white"
                >
                  {camp.status === 'Active' ? 'Archive' : 'Reopen'}
                </button>
              </div>
            </div>

            {/* Collaborator Assignment Chips */}
            <div>
              <span className="text-[10px] font-bold uppercase tracking-wider text-[#9cb3a5]">
                Assigned Collaborators (Tap to Toggle)
              </span>
              <div className="mt-1 flex flex-wrap gap-1.5">
                {TROOP_377_COLLABORATORS.map((person) => {
                  const assigned = camp.collaborators.includes(person);
                  return (
                    <button
                      key={person}
                      type="button"
                      onClick={() => handleToggleCampaignCollaborator(camp, person)}
                      className={`inline-flex items-center gap-1 rounded-lg px-2.5 py-1 text-xs font-semibold transition ${
                        assigned
                          ? 'bg-[#234235] text-[#e6f4ea] border border-[#84a98c]/55'
                          : 'bg-[#0f1f18]/70 text-[#6b8577] border border-[#2a473a]'
                      }`}
                    >
                      <Users className="h-3 w-3" />
                      {person}
                    </button>
                  );
                })}
              </div>
            </div>

            {/* Progress & Logistics */}
            <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
              <div className="fieldhouse-subcard rounded-xl p-2.5">
                <label className="block text-[10px] font-bold uppercase text-[#9cb3a5]">
                  Campaign Goal
                </label>
                <input
                  type="text"
                  value={camp.targetUnitsOrGoal}
                  onChange={(e) =>
                    onUpdateCampaign({ ...camp, targetUnitsOrGoal: e.target.value })
                  }
                  className="mt-0.5 w-full bg-transparent text-xs font-bold text-[#f3f6f1] focus:outline-none"
                />
              </div>
              <div className="fieldhouse-subcard rounded-xl p-2.5">
                <label className="block text-[10px] font-bold uppercase text-[#9cb3a5]">
                  Current Logged Tallies
                </label>
                <input
                  type="text"
                  value={camp.currentProgressLabel}
                  onChange={(e) =>
                    onUpdateCampaign({ ...camp, currentProgressLabel: e.target.value })
                  }
                  className="mt-0.5 w-full bg-transparent font-mono text-xs font-bold text-[#f59e0b] focus:outline-none"
                />
              </div>
            </div>

            <div className="fieldhouse-subcard rounded-xl p-2.5 space-y-2">
              <div>
                <label className="block text-[10px] font-bold uppercase text-[#f59e0b]">
                  Order Cutoff &amp; Reconciliation
                </label>
                <textarea
                  rows={2}
                  value={camp.cutoffNote}
                  onChange={(e) => onUpdateCampaign({ ...camp, cutoffNote: e.target.value })}
                  className="mt-0.5 w-full bg-transparent text-xs text-[#dce6df] focus:outline-none"
                />
              </div>
              <div className="border-t border-[#2a473a]/70 pt-2">
                <label className="block text-[10px] font-bold uppercase text-[#84a98c]">
                  Sorting Plan &amp; Delivery Day Logistics
                </label>
                <textarea
                  rows={3}
                  value={camp.sortingAndDeliveryPlan}
                  onChange={(e) =>
                    onUpdateCampaign({ ...camp, sortingAndDeliveryPlan: e.target.value })
                  }
                  className="mt-0.5 w-full bg-transparent text-xs text-[#dce6df] focus:outline-none"
                />
              </div>
            </div>

            {/* Checklist with Collaborator Assignee */}
            <div className="space-y-1.5">
              {camp.checklist.map((item) => (
                <label
                  key={item.id}
                  className="flex cursor-pointer items-center justify-between gap-2 rounded-lg border border-[#2a473a] bg-[#0f1f18]/80 px-3 py-2 text-xs"
                >
                  <span className="flex items-center gap-2.5 min-w-0">
                    <input
                      type="checkbox"
                      checked={item.completed}
                      onChange={() =>
                        onUpdateCampaign({
                          ...camp,
                          checklist: camp.checklist.map((i) =>
                            i.id === item.id ? { ...i, completed: !i.completed } : i
                          ),
                        })
                      }
                      className="h-4 w-4 shrink-0 accent-[#d97706]"
                    />
                    <span className={item.completed ? 'line-through text-[#9cb3a5]' : 'text-[#f3f6f1]'}>
                      {item.label}
                    </span>
                  </span>
                  <span className="flex items-center gap-1.5 shrink-0">
                    {item.assignee && (
                      <span className="rounded bg-[#234235] px-2 py-0.5 text-[10px] font-bold text-[#d8f3dc]">
                        {item.assignee}
                      </span>
                    )}
                    {item.dueDate && (
                      <span className="font-mono text-[10px] text-[#f59e0b]">{item.dueDate}</span>
                    )}
                  </span>
                </label>
              ))}

              {camp.status === 'Active' && (
                <div className="flex flex-col gap-1.5 pt-1 sm:flex-row">
                  <input
                    type="text"
                    placeholder="Add fundraiser task..."
                    value={taskDrafts[camp.id] || ''}
                    onChange={(e) =>
                      setTaskDrafts((prev) => ({ ...prev, [camp.id]: e.target.value }))
                    }
                    className="flex-1 rounded-xl border border-[#2a473a] bg-[#0f1f18] px-3 py-1.5 text-xs text-[#f3f6f1]"
                  />
                  <select
                    value={taskAssignees[camp.id] || 'Chad Geist'}
                    onChange={(e) =>
                      setTaskAssignees((prev) => ({
                        ...prev,
                        [camp.id]: e.target.value as TroopCollaborator,
                      }))
                    }
                    className="rounded-xl border border-[#2a473a] bg-[#0f1f18] px-2.5 py-1.5 text-xs font-semibold text-[#cbd5ce]"
                  >
                    {TROOP_377_COLLABORATORS.map((p) => (
                      <option key={p} value={p}>
                        {p}
                      </option>
                    ))}
                  </select>
                  <button
                    type="button"
                    onClick={() => {
                      const label = (taskDrafts[camp.id] || '').trim();
                      if (!label) return;
                      onUpdateCampaign({
                        ...camp,
                        checklist: [
                          ...camp.checklist,
                          {
                            id: `tsk-${Date.now()}`,
                            label,
                            completed: false,
                            assignee: taskAssignees[camp.id] || 'Chad Geist',
                          },
                        ],
                      });
                      setTaskDrafts((prev) => ({ ...prev, [camp.id]: '' }));
                    }}
                    className="rounded-xl bg-[#d97706] px-3 py-1.5 text-xs font-extrabold text-[#0f1f18]"
                  >
                    + Assign
                  </button>
                </div>
              )}
            </div>
          </article>
        ))}

        <button
          type="button"
          onClick={() =>
            onAddCampaign({
              id: `trp-${Date.now()}`,
              title: 'New Troop 377 Special Event / Fundraiser',
              status: 'Active',
              keyDateLabel: 'Spring 2027 • TBD',
              cutoffNote: 'Set signup & payment cutoff date',
              sortingAndDeliveryPlan: 'Outline setup, two-deep supervision & pickup plan',
              summaryNotes: '',
              collaborators: ['Chad Geist', 'Jenna Savitsky'],
              targetUnitsOrGoal: 'Set troop target',
              currentProgressLabel: 'Planning kickoff',
              checklist: [],
            })
          }
          className="w-full rounded-2xl border border-dashed border-[#84a98c]/40 bg-[#162921]/50 py-2.5 text-xs font-bold text-[#9cb3a5] hover:border-[#d97706] hover:text-[#f3f6f1]"
        >
          + Add Another Troop 377 Fundraiser or Special Event Card
        </button>
      </section>

      {/* 2027 HMSR Summer Camp Tracker */}
      <section aria-label="2027 HMSR Summer Camp Tracker" className="fieldhouse-card rounded-2xl p-4 space-y-3.5">
        <div className="flex flex-wrap items-start justify-between gap-2">
          <div>
            <div className="flex items-center gap-2">
              <span className="inline-flex items-center gap-1 rounded-md border border-emerald-500/35 bg-emerald-950/80 px-2 py-0.5 text-[10px] font-extrabold uppercase text-emerald-300">
                <Flame className="h-3 w-3 text-[#f59e0b]" />
                HMSR 2027 • Counts Only (No Youth PII)
              </span>
            </div>
            <h3 className="mt-1 text-base font-extrabold text-[#f3f6f1]">
              2027 Hawk Mountain Scout Reservation (HMSR) Summer Camp
            </h3>
            <p className="text-xs text-[#9cb3a5]">{hmsrCamp.campDatesLabel}</p>
          </div>
          <span className="rounded-xl border border-[#2a473a] bg-[#0f1f18] px-3 py-1 font-mono text-xs font-bold text-[#f59e0b]">
            Part C Ready: {youthAhmrPct}%
          </span>
        </div>

        {/* AHMR Aggregate Counters (Parts A, B, C — Counts Only) */}
        <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-3">
          {[
            {
              label: 'Scouts Committed',
              val: hmsrCamp.youthAttendingCount,
              onDelta: (d: number) =>
                onUpdateHmsrCamp({
                  ...hmsrCamp,
                  youthAttendingCount: Math.max(0, hmsrCamp.youthAttendingCount + d),
                }),
            },
            {
              label: 'Youth AHMR Parts A & B',
              val: hmsrCamp.youthPartsABCount,
              sub: `of ${hmsrCamp.youthAttendingCount}`,
              onDelta: (d: number) =>
                onUpdateHmsrCamp({
                  ...hmsrCamp,
                  youthPartsABCount: Math.max(0, hmsrCamp.youthPartsABCount + d),
                }),
            },
            {
              label: 'Youth Part C (Physician)',
              val: hmsrCamp.youthPartCPhysicalCount,
              sub: `of ${hmsrCamp.youthAttendingCount}`,
              onDelta: (d: number) =>
                onUpdateHmsrCamp({
                  ...hmsrCamp,
                  youthPartCPhysicalCount: Math.max(0, hmsrCamp.youthPartCPhysicalCount + d),
                }),
            },
          ].map((c) => (
            <div key={c.label} className="fieldhouse-subcard flex items-center justify-between rounded-xl p-2.5">
              <div>
                <p className="text-[11px] font-bold text-[#cbd5ce]">{c.label}</p>
                <p className="font-mono text-lg font-extrabold text-[#f59e0b]">
                  {c.val}{' '}
                  {c.sub ? <span className="text-xs font-normal text-[#9cb3a5]">{c.sub}</span> : null}
                </p>
              </div>
              <div className="flex gap-1">
                <button
                  type="button"
                  onClick={() => c.onDelta(-1)}
                  className="flex h-7 w-7 items-center justify-center rounded-lg border border-[#2a473a] bg-[#162921]"
                >
                  <Minus className="h-3.5 w-3.5" />
                </button>
                <button
                  type="button"
                  onClick={() => c.onDelta(1)}
                  className="flex h-7 w-7 items-center justify-center rounded-lg bg-[#d97706] text-[#0f1f18]"
                >
                  <Plus className="h-3.5 w-3.5" />
                </button>
              </div>
            </div>
          ))}
        </div>

        <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
          <div className="fieldhouse-subcard flex items-center justify-between rounded-xl p-2.5">
            <div>
              <p className="text-[11px] font-bold text-[#cbd5ce]">Adults Attending HMSR</p>
              <p className="font-mono text-base font-extrabold text-[#84a98c]">
                {hmsrCamp.adultsAttendingCount}
              </p>
            </div>
            <div className="flex gap-1">
              <button
                type="button"
                onClick={() =>
                  onUpdateHmsrCamp({
                    ...hmsrCamp,
                    adultsAttendingCount: Math.max(0, hmsrCamp.adultsAttendingCount - 1),
                  })
                }
                className="flex h-7 w-7 items-center justify-center rounded-lg border border-[#2a473a] bg-[#162921]"
              >
                <Minus className="h-3.5 w-3.5" />
              </button>
              <button
                type="button"
                onClick={() =>
                  onUpdateHmsrCamp({
                    ...hmsrCamp,
                    adultsAttendingCount: hmsrCamp.adultsAttendingCount + 1,
                  })
                }
                className="flex h-7 w-7 items-center justify-center rounded-lg bg-[#234235] text-[#e6f4ea]"
              >
                <Plus className="h-3.5 w-3.5" />
              </button>
            </div>
          </div>

          <div className="fieldhouse-subcard flex items-center justify-between rounded-xl p-2.5">
            <div>
              <p className="text-[11px] font-bold text-[#cbd5ce]">Adult AHMR Parts A+B+C Complete</p>
              <p className="font-mono text-base font-extrabold text-[#84a98c]">
                {hmsrCamp.adultsPartsABCCount} / {hmsrCamp.adultsAttendingCount}
              </p>
            </div>
            <div className="flex gap-1">
              <button
                type="button"
                onClick={() =>
                  onUpdateHmsrCamp({
                    ...hmsrCamp,
                    adultsPartsABCCount: Math.max(0, hmsrCamp.adultsPartsABCCount - 1),
                  })
                }
                className="flex h-7 w-7 items-center justify-center rounded-lg border border-[#2a473a] bg-[#162921]"
              >
                <Minus className="h-3.5 w-3.5" />
              </button>
              <button
                type="button"
                onClick={() =>
                  onUpdateHmsrCamp({
                    ...hmsrCamp,
                    adultsPartsABCCount: hmsrCamp.adultsPartsABCCount + 1,
                  })
                }
                className="flex h-7 w-7 items-center justify-center rounded-lg bg-[#234235] text-[#e6f4ea]"
              >
                <Plus className="h-3.5 w-3.5" />
              </button>
            </div>
          </div>
        </div>

        {/* Merit Badge Signup & Trail-to-First-Class Prep Notes */}
        <div className="fieldhouse-subcard rounded-xl p-2.5">
          <label className="flex items-center gap-1 text-[10px] font-bold uppercase text-[#f59e0b]">
            <Sparkles className="h-3 w-3" />
            HMSR Program &amp; Merit Badge Signup Prep Notes
          </label>
          <textarea
            rows={2}
            value={hmsrCamp.meritBadgePrepNotes}
            onChange={(e) =>
              onUpdateHmsrCamp({ ...hmsrCamp, meritBadgePrepNotes: e.target.value })
            }
            className="mt-1 w-full bg-transparent text-xs text-[#dce6df] focus:outline-none"
          />
        </div>

        {/* Adult Two-Deep Coverage Roster */}
        <div className="space-y-2">
          <span className="text-xs font-bold text-[#cbd5ce]">
            Adult Two-Deep Camp Coverage Roster (21+ Registered &amp; SAFEguarding Current)
          </span>
          {hmsrCamp.adultCoverageRoster.map((slot) => (
            <div
              key={slot.id}
              className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-[#2a473a] bg-[#0f1f18]/80 px-3 py-2 text-xs"
            >
              <div>
                <span className="font-bold text-[#f3f6f1]">{slot.leaderName}</span>
                <span className="ml-2 font-mono text-[11px] text-[#f59e0b]">{slot.coverageWindow}</span>
              </div>
              <div className="flex items-center gap-1.5">
                <button
                  type="button"
                  onClick={() =>
                    onUpdateHmsrCamp({
                      ...hmsrCamp,
                      adultCoverageRoster: hmsrCamp.adultCoverageRoster.map((s) =>
                        s.id === slot.id ? { ...s, yptCurrent: !s.yptCurrent } : s
                      ),
                    })
                  }
                  className={`rounded-md px-2 py-0.5 text-[10px] font-bold ${
                    slot.yptCurrent
                      ? 'bg-emerald-950 text-emerald-300 border border-emerald-500/40'
                      : 'bg-rose-950 text-rose-200 border border-rose-500/40'
                  }`}
                >
                  {slot.yptCurrent ? 'YPT Current' : 'Verify YPT'}
                </button>
                <button
                  type="button"
                  onClick={() =>
                    onUpdateHmsrCamp({
                      ...hmsrCamp,
                      adultCoverageRoster: hmsrCamp.adultCoverageRoster.filter(
                        (s) => s.id !== slot.id
                      ),
                    })
                  }
                  aria-label="Remove coverage leader"
                  className="p-1 text-[#9cb3a5] hover:text-rose-300"
                >
                  <Trash2 className="h-3.5 w-3.5" />
                </button>
              </div>
            </div>
          ))}
          <form
            onSubmit={(e) => {
              e.preventDefault();
              if (!newLeaderName.trim()) return;
              onUpdateHmsrCamp({
                ...hmsrCamp,
                adultCoverageRoster: [
                  ...hmsrCamp.adultCoverageRoster,
                  {
                    id: `cov-${Date.now()}`,
                    leaderName: newLeaderName.trim(),
                    coverageWindow: newLeaderWindow.trim() || 'Full Week',
                    is21PlusRegistered: true,
                    yptCurrent: true,
                    isFemaleLeader: false,
                  },
                ],
              });
              setNewLeaderName('');
            }}
            className="flex flex-col gap-1.5 sm:flex-row"
          >
            <input
              type="text"
              placeholder="Add registered 21+ camp leader..."
              value={newLeaderName}
              onChange={(e) => setNewLeaderName(e.target.value)}
              className="flex-1 rounded-xl border border-[#2a473a] bg-[#0f1f18] px-3 py-1.5 text-xs text-[#f3f6f1]"
            />
            <input
              type="text"
              placeholder="Days (e.g. Sun–Wed)"
              value={newLeaderWindow}
              onChange={(e) => setNewLeaderWindow(e.target.value)}
              className="sm:w-40 rounded-xl border border-[#2a473a] bg-[#0f1f18] px-3 py-1.5 text-xs text-[#f3f6f1]"
            />
            <button
              type="submit"
              className="rounded-xl bg-[#234235] border border-[#84a98c]/40 px-3 py-1.5 text-xs font-bold text-[#e6f4ea]"
            >
              + Add Leader
            </button>
          </form>
        </div>

        {/* HMSR Deposit Milestones */}
        <div className="space-y-1.5 pt-1">
          <span className="text-xs font-bold text-[#cbd5ce]">HMSR Deposit &amp; Prep Milestones</span>
          {hmsrCamp.depositMilestones.map((ms) => (
            <label
              key={ms.id}
              className="flex cursor-pointer items-center justify-between gap-2 rounded-lg border border-[#2a473a] bg-[#0f1f18]/80 px-3 py-2 text-xs"
            >
              <span className="flex items-center gap-2.5">
                <input
                  type="checkbox"
                  checked={ms.completed}
                  onChange={() =>
                    onUpdateHmsrCamp({
                      ...hmsrCamp,
                      depositMilestones: hmsrCamp.depositMilestones.map((m) =>
                        m.id === ms.id ? { ...m, completed: !m.completed } : m
                      ),
                    })
                  }
                  className="h-4 w-4 accent-[#d97706]"
                />
                <span className={ms.completed ? 'line-through text-[#9cb3a5]' : 'text-[#f3f6f1]'}>
                  {ms.label}
                </span>
              </span>
              {ms.dueDate && <span className="font-mono text-[10px] text-[#f59e0b]">{ms.dueDate}</span>}
            </label>
          ))}
        </div>
      </section>

      {/* Outing Seatbelt & Ratio Calculator (Shortcut Anchor: #outing-rule-checker) */}
      <section
        id="outing-rule-checker"
        aria-label="Outing Seatbelt and Ratio Calculator"
        className="fieldhouse-card rounded-2xl p-4 space-y-3.5"
      >
        <div className="flex flex-wrap items-start justify-between gap-2">
          <div>
            <span className="inline-flex items-center gap-1 text-[11px] font-bold uppercase tracking-wider text-[#f59e0b]">
              <Car className="h-3.5 w-3.5" />
              Outing Rule Checker • 2027 GTSS Pre-Flight
            </span>
            <h3 className="text-base font-extrabold text-[#f3f6f1]">
              Outing Seatbelt, Two-Deep &amp; No-1-on-1 Vehicle Calculator
            </h3>
          </div>
          <span
            className={`inline-flex items-center gap-1.5 rounded-xl border px-3 py-1.5 text-xs font-extrabold ${
              overallOutingSafe
                ? 'border-emerald-500/45 bg-emerald-950/85 text-emerald-300'
                : 'border-rose-500/45 bg-rose-950/85 text-rose-200'
            }`}
          >
            {overallOutingSafe ? (
              <>
                <ShieldCheck className="h-4 w-4" />
                GTSS Compliant
              </>
            ) : (
              <>
                <ShieldAlert className="h-4 w-4" />
                Action Needed
              </>
            )}
          </span>
        </div>

        {/* Counts Grid */}
        <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-3">
          <div className="fieldhouse-subcard rounded-xl p-2.5">
            <label className="block text-[11px] font-bold text-[#cbd5ce]">Youth Attending</label>
            <div className="mt-1 flex items-center justify-between">
              <span className="font-mono text-xl font-extrabold text-[#f59e0b]">
                {calculator.youthCount}
              </span>
              <div className="flex gap-1">
                <button
                  type="button"
                  onClick={() =>
                    onUpdateCalculator({
                      ...calculator,
                      youthCount: Math.max(0, calculator.youthCount - 1),
                    })
                  }
                  className="flex h-7 w-7 items-center justify-center rounded-lg border border-[#2a473a] bg-[#162921]"
                >
                  <Minus className="h-3.5 w-3.5" />
                </button>
                <button
                  type="button"
                  onClick={() =>
                    onUpdateCalculator({
                      ...calculator,
                      youthCount: calculator.youthCount + 1,
                    })
                  }
                  className="flex h-7 w-7 items-center justify-center rounded-lg bg-[#d97706] text-[#0f1f18]"
                >
                  <Plus className="h-3.5 w-3.5" />
                </button>
              </div>
            </div>
          </div>

          <div className="fieldhouse-subcard rounded-xl p-2.5">
            <label className="block text-[11px] font-bold text-[#cbd5ce]">
              Registered 21+ Leaders (Non-MBC-Only)
            </label>
            <div className="mt-1 flex items-center justify-between">
              <span className="font-mono text-xl font-extrabold text-emerald-300">
                {calculator.registered21PlusLeaders}
              </span>
              <div className="flex gap-1">
                <button
                  type="button"
                  onClick={() =>
                    onUpdateCalculator({
                      ...calculator,
                      registered21PlusLeaders: Math.max(0, calculator.registered21PlusLeaders - 1),
                    })
                  }
                  className="flex h-7 w-7 items-center justify-center rounded-lg border border-[#2a473a] bg-[#162921]"
                >
                  <Minus className="h-3.5 w-3.5" />
                </button>
                <button
                  type="button"
                  onClick={() =>
                    onUpdateCalculator({
                      ...calculator,
                      registered21PlusLeaders: calculator.registered21PlusLeaders + 1,
                    })
                  }
                  className="flex h-7 w-7 items-center justify-center rounded-lg bg-[#d97706] text-[#0f1f18]"
                >
                  <Plus className="h-3.5 w-3.5" />
                </button>
              </div>
            </div>
          </div>

          <div className="fieldhouse-subcard rounded-xl p-2.5">
            <label className="block text-[11px] font-bold text-[#cbd5ce]">
              Other Adult Drivers (18+)
            </label>
            <div className="mt-1 flex items-center justify-between">
              <span className="font-mono text-xl font-extrabold text-[#cbd5ce]">
                {calculator.additionalAdultDrivers}
              </span>
              <div className="flex gap-1">
                <button
                  type="button"
                  onClick={() =>
                    onUpdateCalculator({
                      ...calculator,
                      additionalAdultDrivers: Math.max(0, calculator.additionalAdultDrivers - 1),
                    })
                  }
                  className="flex h-7 w-7 items-center justify-center rounded-lg border border-[#2a473a] bg-[#162921]"
                >
                  <Minus className="h-3.5 w-3.5" />
                </button>
                <button
                  type="button"
                  onClick={() =>
                    onUpdateCalculator({
                      ...calculator,
                      additionalAdultDrivers: calculator.additionalAdultDrivers + 1,
                    })
                  }
                  className="flex h-7 w-7 items-center justify-center rounded-lg bg-[#234235] text-[#e6f4ea]"
                >
                  <Plus className="h-3.5 w-3.5" />
                </button>
              </div>
            </div>
          </div>
        </div>

        {/* 2027 Overnight & Female Youth Toggles */}
        <div className="grid grid-cols-1 gap-2 sm:grid-cols-3">
          <label className="fieldhouse-subcard flex cursor-pointer items-center justify-between rounded-xl px-3 py-2 text-xs font-semibold">
            <span>Overnight Activity</span>
            <input
              type="checkbox"
              checked={calculator.isOvernight}
              onChange={(e) =>
                onUpdateCalculator({ ...calculator, isOvernight: e.target.checked })
              }
              className="h-4 w-4 accent-[#d97706]"
            />
          </label>
          <label className="fieldhouse-subcard flex cursor-pointer items-center justify-between rounded-xl px-3 py-2 text-xs font-semibold">
            <span>Female Youth Attending</span>
            <input
              type="checkbox"
              checked={calculator.femaleYouthAttending}
              onChange={(e) =>
                onUpdateCalculator({ ...calculator, femaleYouthAttending: e.target.checked })
              }
              className="h-4 w-4 accent-[#d97706]"
            />
          </label>
          <div className="fieldhouse-subcard flex items-center justify-between rounded-xl px-3 py-2 text-xs font-semibold">
            <span>Reg. Female 21+ Leaders</span>
            <div className="flex items-center gap-1.5">
              <button
                type="button"
                onClick={() =>
                  onUpdateCalculator({
                    ...calculator,
                    registeredFemale21PlusLeaders: Math.max(
                      0,
                      calculator.registeredFemale21PlusLeaders - 1
                    ),
                  })
                }
                className="h-6 w-6 rounded bg-[#162921] text-center font-bold"
              >
                -
              </button>
              <span className="font-mono font-bold text-[#f59e0b]">
                {calculator.registeredFemale21PlusLeaders}
              </span>
              <button
                type="button"
                onClick={() =>
                  onUpdateCalculator({
                    ...calculator,
                    registeredFemale21PlusLeaders: calculator.registeredFemale21PlusLeaders + 1,
                  })
                }
                className="h-6 w-6 rounded bg-[#d97706] text-center font-bold text-[#0f1f18]"
              >
                +
              </button>
            </div>
          </div>
        </div>

        {/* Vehicle Seatbelt List */}
        <div className="space-y-2">
          <div className="flex items-center justify-between">
            <span className="text-xs font-bold text-[#cbd5ce]">
              Vehicle Fleet &amp; Working Manufacturer Seatbelts ({calculator.vehicles.length} vehicles •{' '}
              <span className="font-mono text-[#f59e0b]">{totalSeatbelts} belts</span> for{' '}
              <span className="font-mono">{totalPassengers} people</span>)
            </span>
            <button
              type="button"
              onClick={() =>
                onUpdateCalculator({
                  ...calculator,
                  vehicles: [
                    ...calculator.vehicles,
                    {
                      id: `veh-${Date.now()}`,
                      label: `Vehicle ${calculator.vehicles.length + 1}`,
                      seatbelts: 5,
                      parentOnlyOwnChild: false,
                    },
                  ],
                })
              }
              className="rounded-lg bg-[#234235] border border-[#84a98c]/40 px-2.5 py-1 text-[11px] font-bold text-[#e6f4ea]"
            >
              + Add Vehicle
            </button>
          </div>

          {calculator.vehicles.map((v) => (
            <div
              key={v.id}
              className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-[#2a473a] bg-[#0f1f18]/85 px-3 py-2 text-xs"
            >
              <input
                type="text"
                value={v.label}
                onChange={(e) =>
                  onUpdateCalculator({
                    ...calculator,
                    vehicles: calculator.vehicles.map((item) =>
                      item.id === v.id ? { ...item, label: e.target.value } : item
                    ),
                  })
                }
                className="min-w-[140px] flex-1 bg-transparent font-semibold text-[#f3f6f1] focus:outline-none"
              />

              <div className="flex items-center gap-3">
                <label className="flex items-center gap-1.5 text-[11px] text-[#9cb3a5]">
                  <input
                    type="checkbox"
                    checked={v.parentOnlyOwnChild}
                    onChange={(e) =>
                      onUpdateCalculator({
                        ...calculator,
                        vehicles: calculator.vehicles.map((item) =>
                          item.id === v.id
                            ? { ...item, parentOnlyOwnChild: e.target.checked }
                            : item
                        ),
                      })
                    }
                    className="accent-[#d97706]"
                  />
                  Parent + own child ONLY
                </label>

                <div className="flex items-center gap-1">
                  <button
                    type="button"
                    onClick={() =>
                      onUpdateCalculator({
                        ...calculator,
                        vehicles: calculator.vehicles.map((item) =>
                          item.id === v.id
                            ? { ...item, seatbelts: Math.max(1, item.seatbelts - 1) }
                            : item
                        ),
                      })
                    }
                    className="h-6 w-6 rounded border border-[#2a473a] bg-[#162921]"
                  >
                    -
                  </button>
                  <span className="w-14 text-center font-mono font-bold text-[#f59e0b]">
                    {v.seatbelts} belts
                  </span>
                  <button
                    type="button"
                    onClick={() =>
                      onUpdateCalculator({
                        ...calculator,
                        vehicles: calculator.vehicles.map((item) =>
                          item.id === v.id ? { ...item, seatbelts: item.seatbelts + 1 } : item
                        ),
                      })
                    }
                    className="h-6 w-6 rounded bg-[#d97706] font-bold text-[#0f1f18]"
                  >
                    +
                  </button>
                </div>

                <button
                  type="button"
                  onClick={() =>
                    onUpdateCalculator({
                      ...calculator,
                      vehicles: calculator.vehicles.filter((item) => item.id !== v.id),
                    })
                  }
                  aria-label="Remove vehicle"
                  className="text-[#9cb3a5] hover:text-rose-300"
                >
                  <Trash2 className="h-3.5 w-3.5" />
                </button>
              </div>
            </div>
          ))}
        </div>

        {/* Live Compliance Verdict Rows */}
        <div className="space-y-1.5 rounded-xl border border-[#2a473a] bg-[#0f1f18]/90 p-3 text-xs">
          <div className="flex items-start gap-2">
            {seatbeltDelta >= 0 && calculator.vehicles.length <= totalAdultsDrivingOrLeading ? (
              <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-400" />
            ) : (
              <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-rose-400" />
            )}
            <span>
              <strong>Seatbelt &amp; Driver Capacity:</strong>{' '}
              {calculator.vehicles.length > totalAdultsDrivingOrLeading
                ? `More vehicles (${calculator.vehicles.length}) than adult drivers (${totalAdultsDrivingOrLeading}).`
                : seatbeltDelta >= 0
                  ? `${totalSeatbelts} working seatbelts for ${totalPassengers} riders (+${seatbeltDelta} spare).`
                  : `SHORT by ${Math.abs(seatbeltDelta)} seatbelts (${totalSeatbelts} belts for ${totalPassengers} riders).`}
            </span>
          </div>

          <div className="flex items-start gap-2">
            {hasTwoDeep21Plus ? (
              <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-400" />
            ) : (
              <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-rose-400" />
            )}
            <span>
              <strong>Activity Two-Deep Leadership (21+):</strong>{' '}
              {hasTwoDeep21Plus
                ? `${calculator.registered21PlusLeaders} registered 21+ unit leaders confirmed (remember: MBC-only Code 42 does not count).`
                : 'STOP: Minimum 2 registered adult leaders age 21+ with current YPT required for any Scouting activity.'}
            </span>
          </div>

          <div className="flex items-start gap-2">
            {femaleLeaderSatisfied ? (
              <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-400" />
            ) : (
              <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-rose-400" />
            )}
            <span>
              <strong>Early 2027 Female Leader Scope:</strong>{' '}
              {femaleLeaderRequired
                ? femaleLeaderSatisfied
                  ? 'Overnight with female youth: Registered female adult leader 21+ confirmed.'
                  : 'STOP: Overnight activity with female youth requires at least 1 registered female adult leader 21+.'
                : calculator.femaleYouthAttending && !calculator.isOvernight
                  ? 'Daytime-only activity: Early 2027 GTSS update does not require a female 21+ leader for daytime-only events (two-deep 21+ still applies).'
                  : 'No female youth flagged for this outing.'}
            </span>
          </div>

          <div className="flex items-start gap-2">
            {noOneOnOnePass ? (
              <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-400" />
            ) : (
              <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-amber-400" />
            )}
            <span>
              <strong>No 1-on-1 Vehicle Assignment Check:</strong>{' '}
              {twoSeatNonParentVehicle
                ? 'Conflict: A 2-seat vehicle cannot carry 1 adult + 1 non-child youth without violating no-1-on-1 (unless parent driving ONLY own child).'
                : singleYouthConflict
                  ? 'Conflict: Only 1 youth in shared pool — must ride with 2+ adults (never 1 adult + 1 unrelated youth).'
                  : potentialSplit1on1Warning
                    ? 'Watch vehicle assignments: ensure every single-adult car carries at least 2 youth (or pair 2 adults in a vehicle) so no car becomes 1-on-1.'
                    : 'Fleet ratio allows every shared vehicle to carry 2+ youth per adult (or 2+ adults).'}
            </span>
          </div>
        </div>
      </section>
    </div>
  );
};
