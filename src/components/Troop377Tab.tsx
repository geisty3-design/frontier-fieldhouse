import React, { useState } from 'react';
import {
  AlertTriangle,
  Archive,
  Car,
  CheckCircle2,
  ClipboardCopy,
  Flame,
  Minus,
  Navigation,
  Package,
  Plus,
  QrCode,
  Share2,
  ShieldAlert,
  ShieldCheck,
  Sparkles,
  Tent,
  Trash2,
  Users,
} from 'lucide-react';
import {
  FieldSafetyState,
  FundraiserBoxCalculatorState,
  HmsrSummerCampState,
  OutingCalculatorState,
  QuartermasterDutyState,
  TroopCollaborator,
  TroopEventCampaign,
} from '../types';
import { TROOP_377_COLLABORATORS } from '../seedData';
import { triggerHaptic } from './HeaderMilestones';
import { QrSheetPayload } from './QrAndReportModal';
import {
  buildGoogleMapsSearchUrl,
  DEFAULT_FUNDRAISER_CALCULATOR,
} from '../utils/coachingAndSchedule';
import { FieldSafetyToolkitCard } from './FieldSafetyAndLanternModal';
import { QuartermasterAndDutyCard } from './QuartermasterAndDutyCard';

interface Troop377TabProps {
  campaigns: TroopEventCampaign[];
  fundraiserCalculator?: FundraiserBoxCalculatorState;
  fieldSafety?: FieldSafetyState;
  quartermasterDuty?: QuartermasterDutyState;
  hmsrCamp: HmsrSummerCampState;
  calculator: OutingCalculatorState;
  onUpdateCampaign: (updated: TroopEventCampaign) => void;
  onAddCampaign: (created: TroopEventCampaign) => void;
  onUpdateFundraiserCalculator: (updated: FundraiserBoxCalculatorState) => void;
  onUpdateFieldSafety: (updated: FieldSafetyState) => void;
  onUpdateQuartermasterDuty: (updated: QuartermasterDutyState) => void;
  onUpdateHmsrCamp: (updated: HmsrSummerCampState) => void;
  onUpdateCalculator: (updated: OutingCalculatorState) => void;
  onOpenQrSheet: (payload: QrSheetPayload) => void;
  onOpenRedLantern: () => void;
  onToast: (msg: string) => void;
}

export const Troop377Tab: React.FC<Troop377TabProps> = ({
  campaigns,
  fundraiserCalculator,
  fieldSafety,
  quartermasterDuty,
  hmsrCamp,
  calculator,
  onUpdateCampaign,
  onAddCampaign,
  onUpdateFundraiserCalculator,
  onUpdateFieldSafety,
  onUpdateQuartermasterDuty,
  onUpdateHmsrCamp,
  onUpdateCalculator,
  onOpenQrSheet,
  onOpenRedLantern,
  onToast,
}) => {
  const boxCalc = fundraiserCalculator || DEFAULT_FUNDRAISER_CALCULATOR;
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
    triggerHaptic(6);
    const exists = camp.collaborators.includes(person);
    const next = exists
      ? camp.collaborators.filter((p) => p !== person)
      : [...camp.collaborators, person];
    onUpdateCampaign({ ...camp, collaborators: next });
  };

  const buildCampaignBrief = (camp: TroopEventCampaign) => {
    const openSteps = camp.checklist
      .filter((i) => !i.completed)
      .map(
        (i) =>
          `• [ ] ${i.label}${i.assignee ? ` (${i.assignee})` : ''}${
            i.dueDate ? ` — Due ${i.dueDate}` : ''
          }`
      )
      .join('\n');

    return [
      `TROOP 377 SPECIAL EVENTS — ${camp.title.toUpperCase()}`,
      `${camp.keyDateLabel} | Status: ${camp.status}`,
      `Team: ${camp.collaborators.join(', ')}`,
      `Progress: ${camp.currentProgressLabel} (Target: ${camp.targetUnitsOrGoal})`,
      ``,
      `Cutoffs: ${camp.cutoffNote}`,
      `Logistics: ${camp.sortingAndDeliveryPlan}`,
      openSteps ? `\nNext Action Items:\n${openSteps}` : '',
    ].join('\n');
  };

  const handleCopyCampaignBrief = async (camp: TroopEventCampaign) => {
    triggerHaptic(8);
    try {
      await navigator.clipboard.writeText(buildCampaignBrief(camp));
      onToast(`Copied ${camp.title} update for Troop 377!`);
    } catch {
      onToast('Clipboard unavailable.');
    }
  };

  const handleShareCampaignBrief = async (camp: TroopEventCampaign) => {
    triggerHaptic(8);
    const text = buildCampaignBrief(camp);
    if (navigator.share) {
      try {
        await navigator.share({ title: camp.title, text });
        return;
      } catch {
        // cancelled
      }
    }
    await handleCopyCampaignBrief(camp);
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

  const standardVehicles = calculator.vehicles.filter((v) => !v.parentOnlyOwnChild);
  const parentOwnChildVehicles = calculator.vehicles.filter((v) => v.parentOnlyOwnChild);
  const remainingYouthForPool = Math.max(0, calculator.youthCount - parentOwnChildVehicles.length);
  const remainingAdultsForPool = Math.max(
    0,
    totalAdultsDrivingOrLeading - parentOwnChildVehicles.length
  );

  const twoSeatNonParentVehicle = standardVehicles.some((v) => v.seatbelts <= 2);
  const singleYouthConflict = remainingYouthForPool === 1 && remainingAdultsForPool < 2;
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

  // Tenting & Truddy Planner (Scouts BSA separate adult/youth & <2-yr gap estimator)
  const maleUnder14 = calculator.maleYouthUnder14 ?? Math.ceil(calculator.youthCount * 0.6);
  const male14Plus = calculator.maleYouth14Plus ?? Math.max(0, calculator.youthCount - maleUnder14);
  const femaleUnder14 = calculator.femaleYouthUnder14 ?? (calculator.femaleYouthAttending ? 2 : 0);
  const female14Plus = calculator.femaleYouth14Plus ?? 0;

  const youthTentsNeeded =
    Math.ceil(maleUnder14 / 2) +
    Math.ceil(male14Plus / 2) +
    Math.ceil(femaleUnder14 / 2) +
    Math.ceil(female14Plus / 2);
  const adultTentsNeeded = totalAdultsDrivingOrLeading; // 1-per-adult recommended or separate adult tenting
  const totalYouthInBrackets = maleUnder14 + male14Plus + femaleUnder14 + female14Plus;
  const truddyNote =
    (maleUnder14 + male14Plus > 0 && femaleUnder14 + female14Plus > 0) ||
    totalYouthInBrackets % 2 === 1
      ? 'Odd or mixed-gender youth count: form a 3-Scout "Truddy" (never a 2-Scout mixed-gender pair).'
      : 'Even same-gender counts support standard 2-Scout buddy pairs (<2-year age difference).';

  const handleCopyOutingSafetyPlan = async () => {
    triggerHaptic(8);
    const plan = [
      `TROOP 377 OUTING SAFETY PRE-FLIGHT (${calculator.isOvernight ? 'OVERNIGHT' : 'DAY TRIP'})`,
      `Status: ${overallOutingSafe ? '2027 GTSS COMPLIANT' : 'REVIEW ACTION ITEMS'}`,
      `• Riders: ${calculator.youthCount} Youth + ${totalAdultsDrivingOrLeading} Adults (${calculator.registered21PlusLeaders} Reg. 21+ non-MBC leaders) = ${totalPassengers} total`,
      `• Fleet: ${calculator.vehicles.length} vehicles with ${totalSeatbelts} working manufacturer seatbelts (${seatbeltDelta >= 0 ? `+${seatbeltDelta} spare` : `SHORT ${Math.abs(seatbeltDelta)}`})`,
      `• Two-Deep 21+: ${hasTwoDeep21Plus ? 'PASS' : 'NEEDS 2+ REG 21+ LEADERS'} | Overnight Female 21+: ${femaleLeaderSatisfied ? 'PASS' : 'REQUIRED'}`,
      `• No-1-on-1 Transport: ${noOneOnOnePass ? 'PASS' : 'CHECK VEHICLE PAIRING'}`,
      calculator.isOvernight
        ? `• Scouts BSA Tenting Plan: ~${youthTentsNeeded} Youth 2-person tents (same gender, <2-yr age gap) + ${adultTentsNeeded} separate Adult tents (NO parent-child tent sharing in Scouts BSA).`
        : '',
      `• Buddy / Truddy Note: ${truddyNote}`,
    ]
      .filter(Boolean)
      .join('\n');

    try {
      await navigator.clipboard.writeText(plan);
      onToast('Copied Troop 377 Outing Safety Pre-Flight summary!');
    } catch {
      onToast('Clipboard unavailable.');
    }
  };

  const youthAhmrPct =
    hmsrCamp.youthAttendingCount > 0
      ? Math.min(
          100,
          Math.round((hmsrCamp.youthPartCPhysicalCount / hmsrCamp.youthAttendingCount) * 100)
        )
      : 0;

  return (
    <div className="space-y-6">
      {/* Android 18 Expressive Hero Card — Troop 377 Special Events & Collaborators */}
      <section aria-label="Troop 377 Special Events Hub" className="fieldhouse-hero p-5 sm:p-7">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div className="space-y-1.5">
            <span className="inline-block rounded-full bg-white/12 px-3 py-1 text-[11px] font-extrabold uppercase tracking-wider text-amber-200">
              ASM &amp; Special Events Chair · Troop 377
            </span>
            <h2 className="text-2xl font-extrabold tracking-tight text-white sm:text-3xl">
              Fundraisers, HMSR &amp; Outings
            </h2>
            <p className="text-xs sm:text-sm text-emerald-100/80">
              Filter tasks by Troop 377 collaborator or jump straight to the 2027 Outing Rule Checker.
            </p>
          </div>

          <button
            type="button"
            onClick={() => {
              triggerHaptic(6);
              setShowArchived((p) => !p);
            }}
            className="inline-flex items-center gap-1.5 rounded-full bg-white/14 px-4 py-2 text-xs font-bold text-white backdrop-blur-xs transition hover:bg-white/22"
          >
            <Archive className="h-3.5 w-3.5" />
            {showArchived ? 'Archive Shown' : 'Show Dec 10 Archive'}
          </button>
        </div>

        <div className="mt-5 flex gap-2 overflow-x-auto no-scrollbar pb-0.5">
          <button
            type="button"
            onClick={() => setSelectedCollaborator('All')}
            className={`shrink-0 rounded-full px-4 py-2 text-xs font-extrabold transition ${
              selectedCollaborator === 'All'
                ? 'bg-[#f3be58] text-[#0b1b14]'
                : 'bg-black/25 text-emerald-100/85 hover:text-white'
            }`}
          >
            All Team ({TROOP_377_COLLABORATORS.length})
          </button>
          {TROOP_377_COLLABORATORS.map((person) => (
            <button
              key={person}
              type="button"
              onClick={() => {
                triggerHaptic(6);
                setSelectedCollaborator(person);
              }}
              className={`shrink-0 rounded-full px-4 py-2 text-xs font-bold transition ${
                selectedCollaborator === person
                  ? 'bg-[#f3be58] text-[#0b1b14]'
                  : 'bg-black/25 text-emerald-100/85 hover:text-white'
              }`}
            >
              {person}
            </button>
          ))}
        </div>
      </section>

      {/* Fundraiser & Special Event Cards */}
      <section className="space-y-5">
        {visibleCampaigns.map((camp) => (
          <article key={camp.id} className="fieldhouse-card p-5 sm:p-6 space-y-5">
            <div className="flex flex-wrap items-start justify-between gap-3">
              <div className="space-y-1">
                <div className="flex flex-wrap items-center gap-2">
                  <span
                    className={`rounded-full px-3 py-1 text-[10px] font-extrabold uppercase ${
                      camp.status === 'Active'
                        ? 'bg-amber-500/20 text-amber-400'
                        : 'bg-emerald-500/15 text-emerald-400'
                    }`}
                  >
                    {camp.status === 'Active' ? 'Active Campaign' : 'Completed & Archived'}
                  </span>
                  <span className="font-mono text-xs font-bold" style={{ color: 'var(--fh-primary)' }}>
                    {camp.keyDateLabel}
                  </span>
                </div>
                <h3 className="text-xl font-extrabold tracking-tight">{camp.title}</h3>
              </div>

              <div className="flex flex-wrap items-center gap-2">
                <button
                  type="button"
                  onClick={() => handleCopyCampaignBrief(camp)}
                  className="fh-btn-primary inline-flex h-9 items-center gap-1.5 px-3.5 text-xs"
                >
                  <ClipboardCopy className="h-3.5 w-3.5" />
                  Copy Brief
                </button>
                <button
                  type="button"
                  onClick={() => handleShareCampaignBrief(camp)}
                  className="fh-btn-tonal inline-flex h-9 items-center gap-1.5 px-3.5 text-xs"
                >
                  <Share2 className="h-3.5 w-3.5" />
                  Share
                </button>
                <button
                  type="button"
                  onClick={() =>
                    onUpdateCampaign({
                      ...camp,
                      status: camp.status === 'Active' ? 'Archived' : 'Active',
                    })
                  }
                  className="fh-btn-tonal h-9 px-3.5 text-xs"
                >
                  {camp.status === 'Active' ? 'Archive' : 'Reopen'}
                </button>
              </div>
            </div>

            {/* Collaborator Assignment Capsules */}
            <div>
              <span
                className="block text-[11px] font-bold uppercase tracking-wider mb-2"
                style={{ color: 'var(--fh-ink-muted)' }}
              >
                Assigned Collaborators (Tap to Toggle)
              </span>
              <div className="flex flex-wrap gap-2">
                {TROOP_377_COLLABORATORS.map((person) => {
                  const assigned = camp.collaborators.includes(person);
                  return (
                    <button
                      key={person}
                      type="button"
                      onClick={() => handleToggleCampaignCollaborator(camp, person)}
                      className="inline-flex items-center gap-1.5 rounded-full px-3.5 py-1.5 text-xs font-bold transition"
                      style={{
                        backgroundColor: assigned
                          ? 'var(--fh-secondary-container)'
                          : 'var(--fh-surface)',
                        color: assigned
                          ? 'var(--fh-on-secondary-container)'
                          : 'var(--fh-ink-muted)',
                      }}
                    >
                      <Users className="h-3.5 w-3.5" />
                      {person}
                    </button>
                  );
                })}
              </div>
            </div>

            {/* Progress & Logistics */}
            <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-2">
              <div className="fieldhouse-subcard p-4">
                <label
                  className="block text-[11px] font-bold uppercase"
                  style={{ color: 'var(--fh-ink-muted)' }}
                >
                  Campaign Goal
                </label>
                <input
                  type="text"
                  value={camp.targetUnitsOrGoal}
                  onChange={(e) =>
                    onUpdateCampaign({ ...camp, targetUnitsOrGoal: e.target.value })
                  }
                  className="mt-1.5 w-full bg-transparent text-sm font-bold focus:outline-none"
                />
              </div>
              <div className="fieldhouse-subcard p-4">
                <label
                  className="block text-[11px] font-bold uppercase"
                  style={{ color: 'var(--fh-ink-muted)' }}
                >
                  Current Logged Tallies
                </label>
                <input
                  type="text"
                  value={camp.currentProgressLabel}
                  onChange={(e) =>
                    onUpdateCampaign({ ...camp, currentProgressLabel: e.target.value })
                  }
                  className="mt-1.5 w-full bg-transparent font-mono text-sm font-extrabold focus:outline-none"
                  style={{ color: 'var(--fh-primary)' }}
                />
              </div>
            </div>

            <div className="fieldhouse-subcard p-4 space-y-3.5">
              <div>
                <label
                  className="block text-[11px] font-bold uppercase"
                  style={{ color: 'var(--fh-primary)' }}
                >
                  Order Cutoff &amp; Reconciliation
                </label>
                <textarea
                  rows={2}
                  value={camp.cutoffNote}
                  onChange={(e) => onUpdateCampaign({ ...camp, cutoffNote: e.target.value })}
                  className="mt-1 w-full bg-transparent text-xs leading-relaxed focus:outline-none"
                />
              </div>
              <div className="pt-3" style={{ borderTop: '1px solid var(--fh-outline)' }}>
                <label
                  className="block text-[11px] font-bold uppercase"
                  style={{ color: 'var(--fh-secondary)' }}
                >
                  Sorting Plan &amp; Delivery Day Logistics
                </label>
                <textarea
                  rows={3}
                  value={camp.sortingAndDeliveryPlan}
                  onChange={(e) =>
                    onUpdateCampaign({ ...camp, sortingAndDeliveryPlan: e.target.value })
                  }
                  className="mt-1 w-full bg-transparent text-xs leading-relaxed focus:outline-none"
                />
              </div>
            </div>

            {/* Checklist with Collaborator Assignee */}
            <div className="space-y-2">
              {camp.checklist.map((item) => (
                <label
                  key={item.id}
                  className="fieldhouse-subcard flex cursor-pointer items-center justify-between gap-3 px-4 py-3 text-xs"
                >
                  <span className="flex items-center gap-3 min-w-0">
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
                    <span className={`font-medium ${item.completed ? 'line-through opacity-65' : ''}`}>
                      {item.label}
                    </span>
                  </span>
                  <span className="flex items-center gap-2 shrink-0">
                    {item.assignee && (
                      <span
                        className="rounded-full px-2.5 py-0.5 text-[10px] font-bold"
                        style={{
                          backgroundColor: 'var(--fh-secondary-container)',
                          color: 'var(--fh-on-secondary-container)',
                        }}
                      >
                        {item.assignee}
                      </span>
                    )}
                    {item.dueDate && (
                      <span className="font-mono text-[10px]" style={{ color: 'var(--fh-primary)' }}>
                        {item.dueDate}
                      </span>
                    )}
                  </span>
                </label>
              ))}

              {camp.status === 'Active' && (
                <div className="flex flex-col gap-2 pt-1 sm:flex-row">
                  <input
                    type="text"
                    placeholder="Add fundraiser task..."
                    value={taskDrafts[camp.id] || ''}
                    onChange={(e) =>
                      setTaskDrafts((prev) => ({ ...prev, [camp.id]: e.target.value }))
                    }
                    className="fh-input flex-1"
                  />
                  <select
                    value={taskAssignees[camp.id] || 'Chad Geist'}
                    onChange={(e) =>
                      setTaskAssignees((prev) => ({
                        ...prev,
                        [camp.id]: e.target.value as TroopCollaborator,
                      }))
                    }
                    className="fh-input text-xs font-bold"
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
                    className="fh-btn-primary px-5 py-2.5 text-xs"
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
              keyDateLabel: 'Spring 2027 · TBD',
              cutoffNote: 'Set signup & payment cutoff date',
              sortingAndDeliveryPlan: 'Outline setup, two-deep supervision & pickup plan',
              summaryNotes: '',
              collaborators: ['Chad Geist', 'Jenna Savitsky'],
              targetUnitsOrGoal: 'Set troop target',
              currentProgressLabel: 'Planning kickoff',
              checklist: [],
            })
          }
          className="fh-btn-tonal w-full py-3.5 text-xs"
        >
          + Add Another Troop 377 Fundraiser or Special Event Card
        </button>
      </section>

      {/* Feb 8, 2027 Fundraiser Box, Dozen & Pickup Slot Calculator */}
      {(() => {
        const totalDozens = boxCalc.originalGlazedDozens + boxCalc.specialtyAssortedDozens;
        const donutMasterCases = Math.ceil(totalDozens / 12);
        const coffeeMasterCases = Math.ceil(boxCalc.givingBeanBags / 16);
        const pickupPct =
          boxCalc.familyPickupSlotsTotal > 0
            ? Math.min(
                100,
                Math.round(
                  (boxCalc.familyPickupSlotsCompleted * 100) / boxCalc.familyPickupSlotsTotal
                )
              )
            : 0;

        const buildSortingSheetText = () =>
          [
            `TROOP 377 FEB 8, 2027 DELIVERY & SORTING SHEET`,
            `Krispy Kreme & Giving Bean Winter Fundraiser`,
            `• Original Glazed: ${boxCalc.originalGlazedDozens} doz | Specialty Assorted: ${boxCalc.specialtyAssortedDozens} doz`,
            `• Total Donuts: ${totalDozens} doz (~${donutMasterCases} master cases @ 12 doz/case)`,
            `• Giving Bean Coffee/Tea: ${boxCalc.givingBeanBags} bags (~${coffeeMasterCases} master cases @ 16 bags/case)`,
            `• Scout Family Pickup Check-Off: ${boxCalc.familyPickupSlotsCompleted} / ${boxCalc.familyPickupSlotsTotal} (${pickupPct}%)`,
            `• Staging Notes: ${boxCalc.sortingTableNotes}`,
          ].join('\n');

        return (
          <section
            aria-label="Fundraiser Box and Pickup Slot Calculator"
            className="fieldhouse-card p-5 sm:p-6 space-y-4"
          >
            <div className="flex flex-wrap items-start justify-between gap-3">
              <div className="space-y-1">
                <span
                  className="inline-flex items-center gap-1.5 rounded-full px-3 py-1 text-[10px] font-extrabold uppercase"
                  style={{
                    backgroundColor: 'var(--fh-secondary-container)',
                    color: 'var(--fh-on-secondary-container)',
                  }}
                >
                  <Package className="h-3.5 w-3.5" />
                  Feb 8, 2027 Sorting Command
                </span>
                <h3 className="text-lg font-extrabold tracking-tight sm:text-xl">
                  Krispy Kreme &amp; Giving Bean Box &amp; Pickup Calculator
                </h3>
                <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
                  Auto-computes master shipping cases &amp; tracks Feb 8 family pickup check-offs
                </p>
              </div>

              <button
                type="button"
                onClick={() => {
                  triggerHaptic(8);
                  const text = buildSortingSheetText();
                  onOpenQrSheet({
                    mode: 'qr',
                    title: 'Troop 377 Feb 8 Fundraiser Sorting Sheet',
                    subtitle: `${totalDozens} Dozens (${donutMasterCases} cases) • ${boxCalc.givingBeanBags} Bags (${coffeeMasterCases} cases)`,
                    qrText: text,
                    fullText: text,
                  });
                }}
                className="fh-btn-primary inline-flex h-10 items-center gap-1.5 px-4 text-xs"
              >
                <QrCode className="h-4 w-4" />
                QR / Print Sorting Sheet
              </button>
            </div>

            <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
              {[
                {
                  label: 'Original Glazed (Doz)',
                  val: boxCalc.originalGlazedDozens,
                  step: 6,
                  onSet: (v: number) =>
                    onUpdateFundraiserCalculator({
                      ...boxCalc,
                      originalGlazedDozens: Math.max(0, v),
                    }),
                },
                {
                  label: 'Specialty Assorted (Doz)',
                  val: boxCalc.specialtyAssortedDozens,
                  step: 6,
                  onSet: (v: number) =>
                    onUpdateFundraiserCalculator({
                      ...boxCalc,
                      specialtyAssortedDozens: Math.max(0, v),
                    }),
                },
                {
                  label: 'Giving Bean Bags',
                  val: boxCalc.givingBeanBags,
                  step: 4,
                  onSet: (v: number) =>
                    onUpdateFundraiserCalculator({
                      ...boxCalc,
                      givingBeanBags: Math.max(0, v),
                    }),
                },
              ].map((item) => (
                <div key={item.label} className="fieldhouse-subcard p-4 space-y-2">
                  <span
                    className="block text-[11px] font-bold"
                    style={{ color: 'var(--fh-ink-muted)' }}
                  >
                    {item.label}
                  </span>
                  <div className="flex items-center justify-between gap-2">
                    <button
                      type="button"
                      onClick={() => {
                        triggerHaptic(6);
                        item.onSet(item.val - 1);
                      }}
                      className="fh-btn-tonal h-9 w-9 flex items-center justify-center"
                    >
                      <Minus className="h-3.5 w-3.5" />
                    </button>
                    <input
                      type="number"
                      min={0}
                      value={item.val}
                      onChange={(e) => item.onSet(Number(e.target.value) || 0)}
                      className="w-16 bg-transparent text-center font-mono text-lg font-extrabold focus:outline-none"
                    />
                    <button
                      type="button"
                      onClick={() => {
                        triggerHaptic(6);
                        item.onSet(item.val + 1);
                      }}
                      className="fh-btn-primary h-9 w-9 flex items-center justify-center"
                    >
                      <Plus className="h-3.5 w-3.5" />
                    </button>
                  </div>
                </div>
              ))}
            </div>

            {/* Auto Master Case Summary + Live Family Pickup Check-Off */}
            <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
              <div className="fieldhouse-subcard p-4 flex items-center justify-between">
                <div>
                  <span
                    className="text-[11px] font-bold uppercase"
                    style={{ color: 'var(--fh-ink-muted)' }}
                  >
                    Estimated Master Cases
                  </span>
                  <p className="mt-1 font-mono text-sm font-extrabold">
                    <span style={{ color: 'var(--fh-primary)' }}>
                      {donutMasterCases} Donut Cases
                    </span>{' '}
                    ({totalDozens} doz) ·{' '}
                    <span className="text-emerald-400">{coffeeMasterCases} Coffee Cases</span>
                  </p>
                </div>
              </div>

              <div className="fieldhouse-subcard p-4 space-y-2">
                <div className="flex items-center justify-between text-xs font-bold">
                  <span>Feb 8 Scout Family Pickups</span>
                  <span className="font-mono" style={{ color: 'var(--fh-primary)' }}>
                    {boxCalc.familyPickupSlotsCompleted} / {boxCalc.familyPickupSlotsTotal} ({pickupPct}%)
                  </span>
                </div>
                <div className="flex items-center gap-2">
                  <button
                    type="button"
                    onClick={() =>
                      onUpdateFundraiserCalculator({
                        ...boxCalc,
                        familyPickupSlotsCompleted: Math.max(
                          0,
                          boxCalc.familyPickupSlotsCompleted - 1
                        ),
                      })
                    }
                    className="fh-btn-tonal px-3 py-1 text-xs"
                  >
                    -1
                  </button>
                  <div
                    className="h-2.5 flex-1 overflow-hidden rounded-full"
                    style={{ backgroundColor: 'var(--fh-canvas)' }}
                  >
                    <div
                      className="h-full rounded-full bg-emerald-400 transition-all"
                      style={{ width: `${pickupPct}%` }}
                    />
                  </div>
                  <button
                    type="button"
                    onClick={() =>
                      onUpdateFundraiserCalculator({
                        ...boxCalc,
                        familyPickupSlotsCompleted: Math.min(
                          boxCalc.familyPickupSlotsTotal,
                          boxCalc.familyPickupSlotsCompleted + 1
                        ),
                      })
                    }
                    className="fh-btn-primary px-3 py-1 text-xs"
                  >
                    +1 Picked Up
                  </button>
                </div>
              </div>
            </div>
          </section>
        );
      })()}

      {/* 2027 HMSR Summer Camp Tracker */}
      <section
        aria-label="2027 HMSR Summer Camp Tracker"
        className="fieldhouse-card p-5 sm:p-6 space-y-5"
      >
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div className="space-y-1">
            <span className="inline-flex items-center gap-1.5 rounded-full bg-emerald-500/18 px-3 py-1 text-[10px] font-extrabold uppercase text-emerald-400">
              <Flame className="h-3.5 w-3.5" />
              HMSR 2027 · Counts Only (No Youth PII)
            </span>
            <h3 className="text-lg font-extrabold tracking-tight sm:text-xl">
              2027 Hawk Mountain Scout Reservation (HMSR) Summer Camp
            </h3>
            <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
              {hmsrCamp.campDatesLabel}
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <a
              href={buildGoogleMapsSearchUrl(
                'Hawk Mountain Scout Reservation',
                '402 Blue Mountain Rd Schuylkill Haven PA 17972'
              )}
              target="_blank"
              rel="noopener noreferrer"
              className="fh-btn-tonal inline-flex h-9 items-center gap-1.5 px-3.5 text-xs"
            >
              <Navigation className="h-3.5 w-3.5" style={{ color: 'var(--fh-secondary)' }} />
              HMSR Maps
            </a>
            <span
              className="rounded-full px-4 py-1.5 font-mono text-xs font-extrabold"
              style={{
                backgroundColor: 'var(--fh-secondary-container)',
                color: 'var(--fh-on-secondary-container)',
              }}
            >
              Part C Ready: {youthAhmrPct}%
            </span>
          </div>
        </div>

        {/* AHMR Aggregate Counters (Parts A, B, C — Counts Only) */}
        <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-3">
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
            <div key={c.label} className="fieldhouse-subcard flex items-center justify-between p-4">
              <div>
                <p className="text-xs font-bold" style={{ color: 'var(--fh-ink-muted)' }}>
                  {c.label}
                </p>
                <p
                  className="mt-1 font-mono text-2xl font-extrabold"
                  style={{ color: 'var(--fh-primary)' }}
                >
                  {c.val}{' '}
                  {c.sub ? (
                    <span className="text-xs font-normal" style={{ color: 'var(--fh-ink-muted)' }}>
                      {c.sub}
                    </span>
                  ) : null}
                </p>
              </div>
              <div className="flex gap-1.5">
                <button
                  type="button"
                  onClick={() => c.onDelta(-1)}
                  className="fh-btn-tonal flex h-9 w-9 items-center justify-center"
                >
                  <Minus className="h-4 w-4" />
                </button>
                <button
                  type="button"
                  onClick={() => c.onDelta(1)}
                  className="fh-btn-primary flex h-9 w-9 items-center justify-center"
                >
                  <Plus className="h-4 w-4" />
                </button>
              </div>
            </div>
          ))}
        </div>

        <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-2">
          <div className="fieldhouse-subcard flex items-center justify-between p-4">
            <div>
              <p className="text-xs font-bold" style={{ color: 'var(--fh-ink-muted)' }}>
                Adults Attending HMSR
              </p>
              <p className="mt-1 font-mono text-xl font-extrabold" style={{ color: 'var(--fh-secondary)' }}>
                {hmsrCamp.adultsAttendingCount}
              </p>
            </div>
            <div className="flex gap-1.5">
              <button
                type="button"
                onClick={() =>
                  onUpdateHmsrCamp({
                    ...hmsrCamp,
                    adultsAttendingCount: Math.max(0, hmsrCamp.adultsAttendingCount - 1),
                  })
                }
                className="fh-btn-tonal flex h-9 w-9 items-center justify-center"
              >
                <Minus className="h-4 w-4" />
              </button>
              <button
                type="button"
                onClick={() =>
                  onUpdateHmsrCamp({
                    ...hmsrCamp,
                    adultsAttendingCount: hmsrCamp.adultsAttendingCount + 1,
                  })
                }
                className="fh-btn-tonal flex h-9 w-9 items-center justify-center"
              >
                <Plus className="h-4 w-4" />
              </button>
            </div>
          </div>

          <div className="fieldhouse-subcard flex items-center justify-between p-4">
            <div>
              <p className="text-xs font-bold" style={{ color: 'var(--fh-ink-muted)' }}>
                Adult AHMR Parts A+B+C Complete
              </p>
              <p className="mt-1 font-mono text-xl font-extrabold" style={{ color: 'var(--fh-secondary)' }}>
                {hmsrCamp.adultsPartsABCCount} / {hmsrCamp.adultsAttendingCount}
              </p>
            </div>
            <div className="flex gap-1.5">
              <button
                type="button"
                onClick={() =>
                  onUpdateHmsrCamp({
                    ...hmsrCamp,
                    adultsPartsABCCount: Math.max(0, hmsrCamp.adultsPartsABCCount - 1),
                  })
                }
                className="fh-btn-tonal flex h-9 w-9 items-center justify-center"
              >
                <Minus className="h-4 w-4" />
              </button>
              <button
                type="button"
                onClick={() =>
                  onUpdateHmsrCamp({
                    ...hmsrCamp,
                    adultsPartsABCCount: hmsrCamp.adultsPartsABCCount + 1,
                  })
                }
                className="fh-btn-tonal flex h-9 w-9 items-center justify-center"
              >
                <Plus className="h-4 w-4" />
              </button>
            </div>
          </div>
        </div>

        {/* Merit Badge Signup & Trail-to-First-Class Prep Notes */}
        <div className="fieldhouse-subcard p-4">
          <label
            className="flex items-center gap-1.5 text-[11px] font-bold uppercase"
            style={{ color: 'var(--fh-primary)' }}
          >
            <Sparkles className="h-3.5 w-3.5" />
            HMSR Program &amp; Merit Badge Signup Prep Notes
          </label>
          <textarea
            rows={2}
            value={hmsrCamp.meritBadgePrepNotes}
            onChange={(e) =>
              onUpdateHmsrCamp({ ...hmsrCamp, meritBadgePrepNotes: e.target.value })
            }
            className="mt-1.5 w-full bg-transparent text-xs leading-relaxed focus:outline-none"
          />
        </div>

        {/* Adult Two-Deep Coverage Roster */}
        <div className="space-y-2.5">
          <span className="text-xs font-bold" style={{ color: 'var(--fh-ink-muted)' }}>
            Adult Two-Deep Camp Coverage Roster (21+ Registered &amp; SAFEguarding Current)
          </span>
          {hmsrCamp.adultCoverageRoster.map((slot) => (
            <div
              key={slot.id}
              className="fieldhouse-subcard flex flex-wrap items-center justify-between gap-2 px-4 py-3 text-xs"
            >
              <div>
                <span className="font-bold">{slot.leaderName}</span>
                <span className="ml-2 font-mono text-[11px]" style={{ color: 'var(--fh-primary)' }}>
                  {slot.coverageWindow}
                </span>
              </div>
              <div className="flex items-center gap-2">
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
                  className={`rounded-full px-3 py-1 text-[10px] font-bold ${
                    slot.yptCurrent
                      ? 'bg-emerald-500/20 text-emerald-400'
                      : 'bg-rose-500/20 text-rose-400'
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
                  className="p-1.5 text-rose-400"
                >
                  <Trash2 className="h-4 w-4" />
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
            className="flex flex-col gap-2 pt-1 sm:flex-row"
          >
            <input
              type="text"
              placeholder="Add registered 21+ camp leader..."
              value={newLeaderName}
              onChange={(e) => setNewLeaderName(e.target.value)}
              className="fh-input flex-1"
            />
            <input
              type="text"
              placeholder="Days (e.g. Sun–Wed)"
              value={newLeaderWindow}
              onChange={(e) => setNewLeaderWindow(e.target.value)}
              className="fh-input sm:w-44"
            />
            <button type="submit" className="fh-btn-tonal px-4 py-2 text-xs">
              + Add Leader
            </button>
          </form>
        </div>

        {/* HMSR Deposit Milestones */}
        <div className="space-y-2 pt-1">
          <span className="text-xs font-bold" style={{ color: 'var(--fh-ink-muted)' }}>
            HMSR Deposit &amp; Prep Milestones
          </span>
          {hmsrCamp.depositMilestones.map((ms) => (
            <label
              key={ms.id}
              className="fieldhouse-subcard flex cursor-pointer items-center justify-between gap-2 px-4 py-3 text-xs"
            >
              <span className="flex items-center gap-3">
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
                <span className={`font-medium ${ms.completed ? 'line-through opacity-65' : ''}`}>
                  {ms.label}
                </span>
              </span>
              {ms.dueDate && (
                <span className="font-mono text-[11px]" style={{ color: 'var(--fh-primary)' }}>
                  {ms.dueDate}
                </span>
              )}
            </label>
          ))}
        </div>
      </section>

      {/* Outing Seatbelt, Ratio & Tenting/Truddy Rule Checker (Shortcut Anchor: #outing-rule-checker) */}
      <section
        id="outing-rule-checker"
        aria-label="Outing Seatbelt and Ratio Calculator"
        className="fieldhouse-card p-5 sm:p-6 space-y-5"
      >
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div className="space-y-1">
            <span
              className="inline-flex items-center gap-1.5 text-xs font-extrabold uppercase tracking-wider"
              style={{ color: 'var(--fh-primary)' }}
            >
              <Car className="h-4 w-4" />
              Outing Rule Checker · 2027 GTSS Pre-Flight
            </span>
            <h3 className="text-lg font-extrabold tracking-tight sm:text-xl">
              Seatbelt, Two-Deep, Tenting &amp; &ldquo;Truddy&rdquo; Calculator
            </h3>
          </div>

          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={handleCopyOutingSafetyPlan}
              className="fh-btn-tonal inline-flex h-9 items-center gap-1.5 px-3.5 text-xs"
            >
              <ClipboardCopy className="h-3.5 w-3.5" />
              Copy Plan
            </button>
            <span
              className={`inline-flex items-center gap-1.5 rounded-full px-4 py-1.5 text-xs font-extrabold ${
                overallOutingSafe
                  ? 'bg-emerald-500/20 text-emerald-400'
                  : 'bg-rose-500/20 text-rose-400'
              }`}
            >
              {overallOutingSafe ? (
                <>
                  <ShieldCheck className="h-4 w-4" />
                  GTSS Safe
                </>
              ) : (
                <>
                  <ShieldAlert className="h-4 w-4" />
                  Check Rules
                </>
              )}
            </span>
          </div>
        </div>

        {/* Counts Grid */}
        <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-3">
          <div className="fieldhouse-subcard p-4">
            <label className="block text-xs font-bold" style={{ color: 'var(--fh-ink-muted)' }}>
              Youth Attending
            </label>
            <div className="mt-2 flex items-center justify-between">
              <span
                className="font-mono text-2xl font-extrabold"
                style={{ color: 'var(--fh-primary)' }}
              >
                {calculator.youthCount}
              </span>
              <div className="flex gap-1.5">
                <button
                  type="button"
                  onClick={() =>
                    onUpdateCalculator({
                      ...calculator,
                      youthCount: Math.max(0, calculator.youthCount - 1),
                    })
                  }
                  className="fh-btn-tonal flex h-9 w-9 items-center justify-center"
                >
                  <Minus className="h-4 w-4" />
                </button>
                <button
                  type="button"
                  onClick={() =>
                    onUpdateCalculator({
                      ...calculator,
                      youthCount: calculator.youthCount + 1,
                    })
                  }
                  className="fh-btn-primary flex h-9 w-9 items-center justify-center"
                >
                  <Plus className="h-4 w-4" />
                </button>
              </div>
            </div>
          </div>

          <div className="fieldhouse-subcard p-4">
            <label className="block text-xs font-bold" style={{ color: 'var(--fh-ink-muted)' }}>
              Registered 21+ Leaders (Non-MBC)
            </label>
            <div className="mt-2 flex items-center justify-between">
              <span className="font-mono text-2xl font-extrabold text-emerald-400">
                {calculator.registered21PlusLeaders}
              </span>
              <div className="flex gap-1.5">
                <button
                  type="button"
                  onClick={() =>
                    onUpdateCalculator({
                      ...calculator,
                      registered21PlusLeaders: Math.max(0, calculator.registered21PlusLeaders - 1),
                    })
                  }
                  className="fh-btn-tonal flex h-9 w-9 items-center justify-center"
                >
                  <Minus className="h-4 w-4" />
                </button>
                <button
                  type="button"
                  onClick={() =>
                    onUpdateCalculator({
                      ...calculator,
                      registered21PlusLeaders: calculator.registered21PlusLeaders + 1,
                    })
                  }
                  className="fh-btn-primary flex h-9 w-9 items-center justify-center"
                >
                  <Plus className="h-4 w-4" />
                </button>
              </div>
            </div>
          </div>

          <div className="fieldhouse-subcard p-4">
            <label className="block text-xs font-bold" style={{ color: 'var(--fh-ink-muted)' }}>
              Other Adult Drivers (18+)
            </label>
            <div className="mt-2 flex items-center justify-between">
              <span className="font-mono text-2xl font-extrabold">
                {calculator.additionalAdultDrivers}
              </span>
              <div className="flex gap-1.5">
                <button
                  type="button"
                  onClick={() =>
                    onUpdateCalculator({
                      ...calculator,
                      additionalAdultDrivers: Math.max(0, calculator.additionalAdultDrivers - 1),
                    })
                  }
                  className="fh-btn-tonal flex h-9 w-9 items-center justify-center"
                >
                  <Minus className="h-4 w-4" />
                </button>
                <button
                  type="button"
                  onClick={() =>
                    onUpdateCalculator({
                      ...calculator,
                      additionalAdultDrivers: calculator.additionalAdultDrivers + 1,
                    })
                  }
                  className="fh-btn-tonal flex h-9 w-9 items-center justify-center"
                >
                  <Plus className="h-4 w-4" />
                </button>
              </div>
            </div>
          </div>
        </div>

        {/* 2027 Overnight & Female Youth Toggles */}
        <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
          <label className="fieldhouse-subcard flex cursor-pointer items-center justify-between px-4 py-3 text-xs font-bold">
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
          <label className="fieldhouse-subcard flex cursor-pointer items-center justify-between px-4 py-3 text-xs font-bold">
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
          <div className="fieldhouse-subcard flex items-center justify-between px-4 py-3 text-xs font-bold">
            <span>Reg. Female 21+ Leaders</span>
            <div className="flex items-center gap-2">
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
                className="fh-btn-tonal h-7 w-7 text-center font-bold"
              >
                -
              </button>
              <span className="font-mono font-extrabold" style={{ color: 'var(--fh-primary)' }}>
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
                className="fh-btn-primary h-7 w-7 text-center font-bold"
              >
                +
              </button>
            </div>
          </div>
        </div>

        {/* Vehicle Seatbelt List */}
        <div className="space-y-2.5">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <span className="text-xs font-bold" style={{ color: 'var(--fh-ink-muted)' }}>
              Vehicle Fleet ({calculator.vehicles.length} vehicles ·{' '}
              <span className="font-mono" style={{ color: 'var(--fh-primary)' }}>
                {totalSeatbelts} belts
              </span>{' '}
              for <span className="font-mono">{totalPassengers} riders</span>)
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
              className="fh-btn-tonal px-3.5 py-1.5 text-xs"
            >
              + Add Vehicle
            </button>
          </div>

          {calculator.vehicles.map((v) => (
            <div
              key={v.id}
              className="fieldhouse-subcard flex flex-wrap items-center justify-between gap-3 px-4 py-3 text-xs"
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
                className="min-w-[140px] flex-1 bg-transparent font-bold focus:outline-none"
              />

              <div className="flex flex-wrap items-center gap-3">
                <label
                  className="flex items-center gap-1.5 text-[11px] font-medium"
                  style={{ color: 'var(--fh-ink-muted)' }}
                >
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

                <div className="flex items-center gap-1.5">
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
                    className="fh-btn-tonal h-8 w-8"
                  >
                    -
                  </button>
                  <span
                    className="w-16 text-center font-mono font-extrabold"
                    style={{ color: 'var(--fh-primary)' }}
                  >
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
                    className="fh-btn-primary h-8 w-8"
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
                  className="p-1.5 text-rose-400"
                >
                  <Trash2 className="h-4 w-4" />
                </button>
              </div>
            </div>
          ))}
        </div>

        {/* Live Compliance Verdict Rows */}
        <div className="fieldhouse-subcard space-y-2.5 p-4 text-xs leading-relaxed">
          <div className="flex items-start gap-2.5">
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

          <div className="flex items-start gap-2.5">
            {hasTwoDeep21Plus ? (
              <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-400" />
            ) : (
              <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-rose-400" />
            )}
            <span>
              <strong>Activity Two-Deep Leadership (21+):</strong>{' '}
              {hasTwoDeep21Plus
                ? `${calculator.registered21PlusLeaders} registered 21+ unit leaders confirmed (MBC-only Code 42 excluded).`
                : 'STOP: Minimum 2 registered adult leaders age 21+ with current YPT required.'}
            </span>
          </div>

          <div className="flex items-start gap-2.5">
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
                  ? 'Daytime-only activity: Early 2027 GTSS update does not mandate a female 21+ leader for daytime-only events (two-deep 21+ still applies).'
                  : 'No female youth flagged for this outing.'}
            </span>
          </div>

          <div className="flex items-start gap-2.5">
            {noOneOnOnePass ? (
              <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-400" />
            ) : (
              <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-amber-400" />
            )}
            <span>
              <strong>No 1-on-1 Vehicle Check:</strong>{' '}
              {twoSeatNonParentVehicle
                ? 'Conflict: A 2-seat vehicle cannot carry 1 adult + 1 unrelated youth.'
                : singleYouthConflict
                  ? 'Conflict: Only 1 youth in shared pool — must ride with 2+ adults.'
                  : potentialSplit1on1Warning
                    ? 'Watch carpool assignments: keep >=2 youth per single-adult car (or 2+ adults).'
                    : 'Fleet ratio allows every shared vehicle to carry 2+ youth per adult.'}
            </span>
          </div>
        </div>

        {/* NEW Power Tool: Scouts BSA Separate Tenting & "Truddy" Estimator */}
        {calculator.isOvernight && (
          <div className="fieldhouse-subcard p-4 sm:p-5 space-y-3.5">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <span
                className="inline-flex items-center gap-1.5 text-xs font-extrabold uppercase tracking-wider"
                style={{ color: 'var(--fh-secondary)' }}
              >
                <Tent className="h-4 w-4" />
                Scouts BSA Separate Tenting &amp; &ldquo;Truddy&rdquo; Estimator
              </span>
              <span className="font-mono text-xs font-extrabold" style={{ color: 'var(--fh-primary)' }}>
                ~{youthTentsNeeded} Youth Tents + {adultTentsNeeded} Adult Tents
              </span>
            </div>

            <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
              {[
                {
                  label: 'Male Youth (11–13)',
                  val: maleUnder14,
                  set: (v: number) => onUpdateCalculator({ ...calculator, maleYouthUnder14: v }),
                },
                {
                  label: 'Male Youth (14–17)',
                  val: male14Plus,
                  set: (v: number) => onUpdateCalculator({ ...calculator, maleYouth14Plus: v }),
                },
                {
                  label: 'Female Youth (11–13)',
                  val: femaleUnder14,
                  set: (v: number) =>
                    onUpdateCalculator({
                      ...calculator,
                      femaleYouthUnder14: v,
                      femaleYouthAttending: v + female14Plus > 0,
                    }),
                },
                {
                  label: 'Female Youth (14–17)',
                  val: female14Plus,
                  set: (v: number) =>
                    onUpdateCalculator({
                      ...calculator,
                      femaleYouth14Plus: v,
                      femaleYouthAttending: femaleUnder14 + v > 0,
                    }),
                },
              ].map((b) => (
                <div key={b.label} className="fieldhouse-tile-high p-3 space-y-2">
                  <span className="block text-[11px] font-bold" style={{ color: 'var(--fh-ink-muted)' }}>
                    {b.label}
                  </span>
                  <div className="flex items-center justify-between">
                    <button
                      type="button"
                      onClick={() => b.set(Math.max(0, b.val - 1))}
                      className="fh-btn-tonal h-7 w-7 text-xs"
                    >
                      -
                    </button>
                    <span className="font-mono text-sm font-extrabold">{b.val}</span>
                    <button
                      type="button"
                      onClick={() => b.set(b.val + 1)}
                      className="fh-btn-primary h-7 w-7 text-xs"
                    >
                      +
                    </button>
                  </div>
                </div>
              ))}
            </div>

            <p className="text-xs leading-relaxed" style={{ color: 'var(--fh-ink-muted)' }}>
              <strong>GTSS Tenting &amp; Buddy Check:</strong> Adults always tent separately from
              youth in Scouts BSA (no parent-child tent sharing). Youth tentmates must be same
              gender and &lt;2 years apart. {truddyNote}
            </p>
          </div>
        )}
      </section>

      {/* Scouting America SAFE Pre-Flight, 30-Min Lightning Clock & Tent Red Lantern */}
      <FieldSafetyToolkitCard
        safety={fieldSafety}
        onUpdateSafety={onUpdateFieldSafety}
        onOpenRedLantern={onOpenRedLantern}
        onToast={onToast}
      />

      {/* Troop 377 Quartermaster Trailer Loadout & 1-Page Patrol Duty Roster Matrix */}
      <QuartermasterAndDutyCard
        qmDuty={quartermasterDuty}
        onUpdateQmDuty={onUpdateQuartermasterDuty}
        onOpenQrSheet={onOpenQrSheet}
        onToast={onToast}
      />
    </div>
  );
};
