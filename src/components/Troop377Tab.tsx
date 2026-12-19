import React, { useState } from 'react';
import {
  AlertTriangle,
  Car,
  CheckCircle2,
  ClipboardCopy,
  Minus,
  Navigation,
  Plus,
  QrCode,
  Share2,
  Trash2,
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
import { ActionOverflowMenu, SegmentedSubNav } from './ProUiPrimitives';
import { OutingCostAndGrubmasterCard } from './FieldhouseV310Widgets';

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

type TroopSectionId = 'safety' | 'fundraisers' | 'hmsr' | 'quartermaster';

export const Troop377Tab: React.FC<Troop377TabProps> = ({
  campaigns,
  fundraiserCalculator,
  fieldSafety,
  quartermasterDuty,
  hmsrCamp,
  calculator,
  onUpdateCampaign,
  onUpdateFundraiserCalculator,
  onUpdateFieldSafety,
  onUpdateQuartermasterDuty,
  onUpdateHmsrCamp,
  onUpdateCalculator,
  onOpenQrSheet,
  onOpenRedLantern,
  onToast,
}) => {
  const [section, setSection] = useState<TroopSectionId>('safety');
  const boxCalc = fundraiserCalculator || DEFAULT_FUNDRAISER_CALCULATOR;
  const [selectedCollaborator, setSelectedCollaborator] = useState<TroopCollaborator | 'All'>(
    'All'
  );
  const [showArchived, setShowArchived] = useState<boolean>(false);
  const [taskDrafts, setTaskDrafts] = useState<Record<string, string>>({});
  const [newLeaderName, setNewLeaderName] = useState('');
  const [newLeaderWindow, setNewLeaderWindow] = useState('Sun–Sat (Full Week)');

  const visibleCampaigns = campaigns.filter((c) => {
    if (!showArchived && c.status === 'Archived') return false;
    if (selectedCollaborator !== 'All' && !c.collaborators.includes(selectedCollaborator)) {
      return false;
    }
    return true;
  });

  // Outing Seatbelt & Ratio Calculator Logic (Early 2027 GTSS compliant)
  const totalAdults =
    calculator.registered21PlusLeaders + calculator.additionalAdultDrivers;
  const totalPassengers = calculator.youthCount + totalAdults;
  const totalSeatbelts = calculator.vehicles.reduce(
    (sum, v) => sum + Math.max(0, v.seatbelts),
    0
  );
  const seatbeltDelta = totalSeatbelts - totalPassengers;
  const enoughBeltsAndDrivers =
    seatbeltDelta >= 0 && calculator.vehicles.length <= totalAdults;
  const hasTwoDeep21Plus = calculator.registered21PlusLeaders >= 2;
  const femaleLeaderRequired =
    calculator.isOvernight && calculator.femaleYouthAttending;
  const femaleLeaderSatisfied =
    !femaleLeaderRequired || calculator.registeredFemale21PlusLeaders >= 1;

  const standardVehicles = calculator.vehicles.filter((v) => !v.parentOnlyOwnChild);
  const parentOwnChildVehicles = calculator.vehicles.filter((v) => v.parentOnlyOwnChild);
  const remainingYouth = Math.max(0, calculator.youthCount - parentOwnChildVehicles.length);
  const remainingAdults = Math.max(0, totalAdults - parentOwnChildVehicles.length);

  const twoSeatConflict = standardVehicles.some((v) => v.seatbelts <= 2);
  const singleYouthConflict = remainingYouth === 1 && remainingAdults < 2;
  const carsNeedingMultiYouth = Math.max(
    0,
    standardVehicles.length - Math.max(0, remainingAdults - standardVehicles.length)
  );
  const splitWarning =
    standardVehicles.length > 0 &&
    remainingYouth > 0 &&
    remainingYouth < carsNeedingMultiYouth * 2 &&
    !(remainingYouth === 1 && remainingAdults >= 2 && standardVehicles.length === 1);
  const noOneOnOnePass = !twoSeatConflict && !singleYouthConflict && !splitWarning;
  const allOutingCompliant =
    enoughBeltsAndDrivers && hasTwoDeep21Plus && femaleLeaderSatisfied && noOneOnOnePass;

  const totalDozens = boxCalc.originalGlazedDozens + boxCalc.specialtyAssortedDozens;
  const donutCases = Math.ceil(totalDozens / 12);
  const coffeeCases = Math.ceil(boxCalc.givingBeanBags / 16);

  return (
    <div className="space-y-5">
      {/* Focused 4-Section Switcher — Zero Vertical Scroll Wall */}
      <SegmentedSubNav<TroopSectionId>
        active={section}
        onSelect={setSection}
        items={[
          { id: 'safety', label: 'Outing & Safety', badge: allOutingCompliant ? 'OK' : '!' },
          { id: 'fundraisers', label: 'Fundraisers', badge: `${totalDozens}d` },
          { id: 'hmsr', label: 'HMSR 2027', badge: `${hmsrCamp.youthAttendingCount}y` },
          { id: 'quartermaster', label: 'Quartermaster' },
        ]}
      />

      {/* SUB-VIEW 1: OUTING RATIOS, SEATBELTS, LIGHTNING CLOCK & SAFE */}
      {section === 'safety' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-start">
          <div className="lg:col-span-6">
            <FieldSafetyToolkitCard
              safety={fieldSafety}
              onUpdateSafety={onUpdateFieldSafety}
              onOpenRedLantern={onOpenRedLantern}
              onToast={onToast}
            />
          </div>

          <section
            id="outing-rule-checker"
            className="lg:col-span-6 fieldhouse-card p-5 space-y-4"
          >
            <div className="flex items-start justify-between gap-3">
              <div>
                <div className="flex items-center gap-2">
                  <Car className="h-4 w-4" style={{ color: 'var(--fh-primary)' }} />
                  <h3 className="text-lg font-extrabold">Transport &amp; Two-Deep Checker</h3>
                </div>
                <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
                  2027 GTSS ratios, seatbelts &amp; no-1-on-1 verification
                </p>
              </div>
              <span
                className={`inline-flex items-center gap-1 rounded-full px-3 py-1 text-xs font-extrabold ${
                  allOutingCompliant
                    ? 'bg-emerald-500/20 text-emerald-300'
                    : 'bg-rose-500/20 text-rose-300'
                }`}
              >
                {allOutingCompliant ? (
                  <>
                    <CheckCircle2 className="h-3.5 w-3.5" /> Ready
                  </>
                ) : (
                  <>
                    <AlertTriangle className="h-3.5 w-3.5" /> Check Ratios
                  </>
                )}
              </span>
            </div>

            <input
              type="text"
              value={calculator.outingName}
              onChange={(e) =>
                onUpdateCalculator({ ...calculator, outingName: e.target.value })
              }
              className="fh-input w-full text-xs font-bold"
              placeholder="Outing name"
            />

            <div className="flex flex-wrap gap-2">
              <button
                type="button"
                onClick={() =>
                  onUpdateCalculator({ ...calculator, isOvernight: !calculator.isOvernight })
                }
                className={`rounded-full px-3.5 py-1.5 text-xs font-bold ${
                  calculator.isOvernight ? 'fh-btn-primary' : 'fh-btn-tonal'
                }`}
              >
                {calculator.isOvernight ? 'Overnight Activity' : 'Daytime Only'}
              </button>
              <button
                type="button"
                onClick={() =>
                  onUpdateCalculator({
                    ...calculator,
                    femaleYouthAttending: !calculator.femaleYouthAttending,
                  })
                }
                className={`rounded-full px-3.5 py-1.5 text-xs font-bold ${
                  calculator.femaleYouthAttending ? 'fh-btn-primary' : 'fh-btn-tonal'
                }`}
              >
                {calculator.femaleYouthAttending
                  ? 'Female Youth Attending'
                  : 'No Female Youth'}
              </button>
            </div>

            <div className="grid grid-cols-2 gap-2.5 text-xs tabular-nums">
              {[
                { key: 'youthCount' as const, label: 'Youth Scouts' },
                { key: 'registered21PlusLeaders' as const, label: 'Registered 21+ Leaders' },
                {
                  key: 'registeredFemale21PlusLeaders' as const,
                  label: 'Female 21+ Leaders',
                },
                { key: 'additionalAdultDrivers' as const, label: 'Extra Adult Drivers' },
              ].map((row) => (
                <div key={row.key} className="fieldhouse-subcard p-3 space-y-1.5">
                  <span className="block text-[11px]" style={{ color: 'var(--fh-ink-muted)' }}>
                    {row.label}
                  </span>
                  <div className="flex items-center justify-between">
                    <button
                      type="button"
                      onClick={() =>
                        onUpdateCalculator({
                          ...calculator,
                          [row.key]: Math.max(0, calculator[row.key] - 1),
                        })
                      }
                      className="fh-btn-tonal h-7 w-7 flex items-center justify-center"
                    >
                      <Minus className="h-3 w-3" />
                    </button>
                    <strong className="font-mono text-base font-extrabold">
                      {calculator[row.key]}
                    </strong>
                    <button
                      type="button"
                      onClick={() =>
                        onUpdateCalculator({
                          ...calculator,
                          [row.key]: calculator[row.key] + 1,
                        })
                      }
                      className="fh-btn-primary h-7 w-7 flex items-center justify-center"
                    >
                      <Plus className="h-3 w-3" />
                    </button>
                  </div>
                </div>
              ))}
            </div>

            {/* Vehicles */}
            <div className="space-y-2 tabular-nums">
              <div className="flex items-center justify-between text-xs">
                <span className="font-bold">
                  Fleet ({totalSeatbelts} belts for {totalPassengers} riders)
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
                  className="fh-btn-tonal px-2.5 py-1 text-[11px]"
                >
                  + Vehicle
                </button>
              </div>

              {calculator.vehicles.map((veh) => (
                <div
                  key={veh.id}
                  className="fieldhouse-subcard flex flex-wrap items-center justify-between gap-2 px-3 py-2 text-xs"
                >
                  <input
                    type="text"
                    value={veh.label}
                    onChange={(e) =>
                      onUpdateCalculator({
                        ...calculator,
                        vehicles: calculator.vehicles.map((v) =>
                          v.id === veh.id ? { ...v, label: e.target.value } : v
                        ),
                      })
                    }
                    className="bg-transparent font-semibold focus:outline-none w-36"
                  />
                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      onClick={() =>
                        onUpdateCalculator({
                          ...calculator,
                          vehicles: calculator.vehicles.map((v) =>
                            v.id === veh.id
                              ? { ...v, parentOnlyOwnChild: !v.parentOnlyOwnChild }
                              : v
                          ),
                        })
                      }
                      className={`rounded-full px-2 py-0.5 text-[10px] font-bold ${
                        veh.parentOnlyOwnChild
                          ? 'bg-amber-500/25 text-amber-300'
                          : 'opacity-65 hover:opacity-100'
                      }`}
                    >
                      Parent+Own
                    </button>
                    <button
                      type="button"
                      onClick={() =>
                        onUpdateCalculator({
                          ...calculator,
                          vehicles: calculator.vehicles.map((v) =>
                            v.id === veh.id
                              ? { ...v, seatbelts: Math.max(1, v.seatbelts - 1) }
                              : v
                          ),
                        })
                      }
                      className="fh-btn-tonal h-6 w-6 flex items-center justify-center"
                    >
                      <Minus className="h-3 w-3" />
                    </button>
                    <span className="font-mono font-extrabold w-8 text-center">
                      {veh.seatbelts}b
                    </span>
                    <button
                      type="button"
                      onClick={() =>
                        onUpdateCalculator({
                          ...calculator,
                          vehicles: calculator.vehicles.map((v) =>
                            v.id === veh.id ? { ...v, seatbelts: v.seatbelts + 1 } : v
                          ),
                        })
                      }
                      className="fh-btn-primary h-6 w-6 flex items-center justify-center"
                    >
                      <Plus className="h-3 w-3" />
                    </button>
                    <button
                      type="button"
                      onClick={() =>
                        onUpdateCalculator({
                          ...calculator,
                          vehicles: calculator.vehicles.filter((v) => v.id !== veh.id),
                        })
                      }
                      className="p-1 text-rose-400 opacity-70 hover:opacity-100"
                      aria-label="Remove vehicle"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                    </button>
                  </div>
                </div>
              ))}
            </div>

            {/* 4 Live Rule Checks */}
            <div className="fieldhouse-subcard p-3.5 space-y-1.5 text-xs">
              {[
                {
                  ok: hasTwoDeep21Plus,
                  text: `Two-deep 21+ non-MBC leadership (${calculator.registered21PlusLeaders} registered)`,
                },
                {
                  ok: femaleLeaderSatisfied,
                  text: femaleLeaderRequired
                    ? `Overnight female 21+ leader required (${calculator.registeredFemale21PlusLeaders} assigned)`
                    : 'Female 21+ leader check satisfied (daytime or no female youth)',
                },
                {
                  ok: enoughBeltsAndDrivers,
                  text:
                    seatbeltDelta >= 0
                      ? `${totalSeatbelts} seatbelts (+${seatbeltDelta} spare)`
                      : `Short ${Math.abs(seatbeltDelta)} seatbelt(s)`,
                },
                {
                  ok: noOneOnOnePass,
                  text: noOneOnOnePass
                    ? 'No 1-on-1 vehicle ratio conflicts'
                    : '1-on-1 vehicle split risk — assign >=2 youth per single-adult car',
                },
              ].map((chk, idx) => (
                <div key={idx} className="flex items-center gap-2">
                  <span
                    className={`h-2 w-2 shrink-0 rounded-full ${
                      chk.ok ? 'bg-emerald-400' : 'bg-rose-400'
                    }`}
                  />
                  <span className={chk.ok ? '' : 'text-rose-300 font-bold'}>{chk.text}</span>
                </div>
              ))}
            </div>
          </section>

          <div className="lg:col-span-12">
            <OutingCostAndGrubmasterCard
              calculator={calculator}
              onUpdateCalculator={onUpdateCalculator}
              onToast={onToast}
            />
          </div>
        </div>
      )}

      {/* SUB-VIEW 2: FUNDRAISERS & FEB 8 SORTING COMMAND */}
      {section === 'fundraisers' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-start">
          <div className="lg:col-span-7 space-y-4">
            <div className="fieldhouse-card p-3.5 flex flex-wrap items-center justify-between gap-2">
              <div className="flex items-center gap-1.5 overflow-x-auto no-scrollbar">
                {(['All', ...TROOP_377_COLLABORATORS] as const).map((person) => (
                  <button
                    key={person}
                    type="button"
                    onClick={() => setSelectedCollaborator(person)}
                    className={`rounded-full px-3 py-1.5 text-xs font-bold whitespace-nowrap ${
                      selectedCollaborator === person
                        ? 'fh-btn-primary'
                        : 'fh-btn-tonal opacity-80'
                    }`}
                  >
                    {person}
                  </button>
                ))}
              </div>
              <button
                type="button"
                onClick={() => setShowArchived((s) => !s)}
                className="fh-btn-tonal px-3 py-1.5 text-xs"
              >
                {showArchived ? 'Hide Archived' : 'Archived (1)'}
              </button>
            </div>

            {visibleCampaigns.map((camp) => {
              const brief = `${camp.title}\n${camp.keyDateLabel}\n${camp.currentProgressLabel}\n${camp.cutoffNote}\n${camp.sortingAndDeliveryPlan}`;
              return (
                <article key={camp.id} className="fieldhouse-card p-5 space-y-3.5">
                  <div className="flex items-start justify-between gap-2">
                    <div>
                      <span
                        className="text-[11px] font-bold uppercase tracking-wider"
                        style={{ color: 'var(--fh-primary)' }}
                      >
                        {camp.status} · {camp.keyDateLabel}
                      </span>
                      <h3 className="text-lg font-extrabold">{camp.title}</h3>
                      <p className="text-xs font-semibold opacity-80">
                        {camp.currentProgressLabel}
                      </p>
                    </div>
                    <ActionOverflowMenu
                      ariaLabel={`${camp.title} actions`}
                      items={[
                        {
                          id: 'copy',
                          label: 'Copy Event Brief',
                          icon: <ClipboardCopy className="h-3.5 w-3.5" />,
                          onSelect: () => {
                            navigator.clipboard?.writeText(brief).catch(() => {});
                            onToast(`Copied ${camp.title}`);
                          },
                        },
                        {
                          id: 'share',
                          label: 'Share Update',
                          icon: <Share2 className="h-3.5 w-3.5" />,
                          onSelect: () => {
                            if (navigator.share) {
                              navigator.share({ title: camp.title, text: brief }).catch(() => {});
                            }
                          },
                        },
                      ]}
                    />
                  </div>

                  <p className="text-xs leading-relaxed" style={{ color: 'var(--fh-ink-muted)' }}>
                    {camp.sortingAndDeliveryPlan}
                  </p>

                  <div className="fieldhouse-subcard p-3.5 space-y-2">
                    {camp.checklist.map((item) => (
                      <label
                        key={item.id}
                        className="flex cursor-pointer items-start gap-2.5 text-xs"
                      >
                        <input
                          type="checkbox"
                          checked={item.completed}
                          onChange={() =>
                            onUpdateCampaign({
                              ...camp,
                              checklist: camp.checklist.map((c) =>
                                c.id === item.id ? { ...c, completed: !c.completed } : c
                              ),
                            })
                          }
                          className="mt-0.5 h-4 w-4 rounded accent-amber-500"
                        />
                        <span className={item.completed ? 'line-through opacity-55' : 'font-semibold'}>
                          {item.label}
                          {item.assignee ? ` · ${item.assignee}` : ''}
                        </span>
                      </label>
                    ))}
                    <form
                      onSubmit={(e) => {
                        e.preventDefault();
                        const txt = (taskDrafts[camp.id] || '').trim();
                        if (!txt) return;
                        onUpdateCampaign({
                          ...camp,
                          checklist: [
                            ...camp.checklist,
                            {
                              id: `tk-${Date.now()}`,
                              label: txt,
                              completed: false,
                              assignee: 'Chad Geist',
                            },
                          ],
                        });
                        setTaskDrafts((p) => ({ ...p, [camp.id]: '' }));
                      }}
                      className="flex gap-2 pt-1"
                    >
                      <input
                        type="text"
                        value={taskDrafts[camp.id] || ''}
                        onChange={(e) =>
                          setTaskDrafts((p) => ({ ...p, [camp.id]: e.target.value }))
                        }
                        placeholder="Add campaign task..."
                        className="fh-input flex-1 text-xs py-1.5"
                      />
                      <button type="submit" className="fh-btn-tonal px-3 text-xs">
                        Add
                      </button>
                    </form>
                  </div>
                </article>
              );
            })}
          </div>

          {/* Right: Feb 8 Box & Pickup Calculator */}
          <aside className="lg:col-span-5 fieldhouse-card p-5 space-y-4 tabular-nums">
            <div className="flex items-start justify-between gap-2">
              <div>
                <span
                  className="text-[11px] font-bold uppercase tracking-wider"
                  style={{ color: 'var(--fh-primary)' }}
                >
                  Feb 8, 2027 Delivery Day
                </span>
                <h3 className="text-base font-extrabold">Master Case &amp; Pickup Counter</h3>
              </div>
              <button
                type="button"
                onClick={() => {
                  const txt = `TROOP 377 FEB 8 SORTING SHEET\nOriginal Glazed: ${boxCalc.originalGlazedDozens} doz | Assorted: ${boxCalc.specialtyAssortedDozens} doz\nTotal Donuts: ${totalDozens} doz (${donutCases} master cases)\nGiving Bean: ${boxCalc.givingBeanBags} bags (${coffeeCases} cases)\nPickups: ${boxCalc.familyPickupSlotsCompleted}/${boxCalc.familyPickupSlotsTotal}`;
                  onOpenQrSheet({
                    mode: 'qr',
                    title: 'Feb 8 Delivery Sorting Sheet',
                    subtitle: `${donutCases} Donut Cases · ${coffeeCases} Coffee Cases`,
                    qrText: txt,
                    fullText: txt,
                  });
                }}
                className="fh-btn-primary inline-flex h-9 items-center gap-1.5 px-3.5 text-xs"
              >
                <QrCode className="h-3.5 w-3.5" />
                Sorting QR
              </button>
            </div>

            <div className="grid grid-cols-2 gap-2.5 text-xs">
              <div className="fieldhouse-subcard p-3">
                <span className="text-[11px] opacity-75">Donut Cases (12/case)</span>
                <strong className="block font-mono text-xl font-extrabold">{donutCases}</strong>
              </div>
              <div className="fieldhouse-subcard p-3">
                <span className="text-[11px] opacity-75">Coffee Cases (16/case)</span>
                <strong className="block font-mono text-xl font-extrabold">{coffeeCases}</strong>
              </div>
            </div>

            {[
              { key: 'originalGlazedDozens' as const, label: 'Original Glazed Dozens', step: 6 },
              { key: 'specialtyAssortedDozens' as const, label: 'Specialty Assorted Dozens', step: 6 },
              { key: 'givingBeanBags' as const, label: 'Giving Bean Bags', step: 4 },
              {
                key: 'familyPickupSlotsCompleted' as const,
                label: `Family Pickups (of ${boxCalc.familyPickupSlotsTotal})`,
                step: 1,
              },
            ].map((item) => (
              <div
                key={item.key}
                className="fieldhouse-subcard flex items-center justify-between px-3.5 py-2.5 text-xs"
              >
                <span className="font-semibold">{item.label}</span>
                <div className="flex items-center gap-1.5">
                  <button
                    type="button"
                    onClick={() =>
                      onUpdateFundraiserCalculator({
                        ...boxCalc,
                        [item.key]: Math.max(0, boxCalc[item.key] - item.step),
                      })
                    }
                    className="fh-btn-tonal h-7 w-7 flex items-center justify-center"
                  >
                    <Minus className="h-3 w-3" />
                  </button>
                  <strong className="font-mono text-sm w-10 text-center">
                    {boxCalc[item.key]}
                  </strong>
                  <button
                    type="button"
                    onClick={() =>
                      onUpdateFundraiserCalculator({
                        ...boxCalc,
                        [item.key]: boxCalc[item.key] + item.step,
                      })
                    }
                    className="fh-btn-primary h-7 w-7 flex items-center justify-center"
                  >
                    <Plus className="h-3 w-3" />
                  </button>
                </div>
              </div>
            ))}
          </aside>
        </div>
      )}

      {/* SUB-VIEW 3: 2027 HMSR SUMMER CAMP */}
      {section === 'hmsr' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-start">
          <section className="lg:col-span-7 fieldhouse-card p-5 space-y-4">
            <div className="flex items-start justify-between gap-2">
              <div>
                <span
                  className="text-[11px] font-bold uppercase tracking-wider"
                  style={{ color: 'var(--fh-primary)' }}
                >
                  {hmsrCamp.campDatesLabel}
                </span>
                <h3 className="text-lg font-extrabold">
                  Hawk Mountain Scout Reservation (HMSR)
                </h3>
              </div>
              <a
                href={buildGoogleMapsSearchUrl('Hawk Mountain Scout Reservation Schuylkill Haven PA')}
                target="_blank"
                rel="noopener noreferrer"
                className="fh-btn-tonal inline-flex h-9 items-center gap-1.5 px-3 text-xs"
              >
                <Navigation className="h-3.5 w-3.5" />
                HMSR Maps
              </a>
            </div>

            <div className="fieldhouse-subcard p-3.5 space-y-2">
              {hmsrCamp.depositMilestones.map((ms) => (
                <label key={ms.id} className="flex cursor-pointer items-center justify-between gap-2 text-xs">
                  <span className="flex items-center gap-2.5">
                    <input
                      type="checkbox"
                      checked={ms.completed}
                      onChange={() =>
                        onUpdateHmsrCamp({
                          ...hmsrCamp,
                          depositMilestones: hmsrCamp.depositMilestones.map((x) =>
                            x.id === ms.id ? { ...x, completed: !x.completed } : x
                          ),
                        })
                      }
                      className="h-4 w-4 rounded accent-amber-500"
                    />
                    <span className={ms.completed ? 'line-through opacity-55' : 'font-semibold'}>
                      {ms.label}
                    </span>
                  </span>
                  {ms.dueDate && <span className="font-mono text-[11px] opacity-75">{ms.dueDate}</span>}
                </label>
              ))}
            </div>

            {/* Adult Two-Deep Coverage Roster */}
            <div className="space-y-2">
              <h4 className="text-xs font-extrabold uppercase tracking-wider opacity-75">
                Adult Two-Deep Camp Coverage
              </h4>
              {hmsrCamp.adultCoverageRoster.map((slot) => (
                <div
                  key={slot.id}
                  className="fieldhouse-subcard flex items-center justify-between px-3.5 py-2.5 text-xs"
                >
                  <div>
                    <strong>{slot.leaderName}</strong>
                    <span className="ml-2 opacity-75">{slot.coverageWindow}</span>
                  </div>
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
                    className="p-1 text-rose-400 opacity-70 hover:opacity-100"
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                  </button>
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
                className="flex gap-2"
              >
                <input
                  type="text"
                  value={newLeaderName}
                  onChange={(e) => setNewLeaderName(e.target.value)}
                  placeholder="Leader name"
                  className="fh-input flex-1 text-xs"
                />
                <input
                  type="text"
                  value={newLeaderWindow}
                  onChange={(e) => setNewLeaderWindow(e.target.value)}
                  placeholder="Days covered"
                  className="fh-input w-36 text-xs"
                />
                <button type="submit" className="fh-btn-tonal px-3 text-xs">
                  Add
                </button>
              </form>
            </div>
          </section>

          {/* Right: AHMR Parts A, B & C Counters */}
          <aside className="lg:col-span-5 fieldhouse-card p-5 space-y-3 tabular-nums">
            <h3 className="text-base font-extrabold">Health Forms (AHMR A / B / C)</h3>
            {[
              { key: 'youthAttendingCount' as const, label: 'Youth Attending HMSR' },
              { key: 'youthPartsABCount' as const, label: 'Youth Parts A & B Received' },
              { key: 'youthPartCPhysicalCount' as const, label: 'Youth Part C Physicals' },
              { key: 'adultsAttendingCount' as const, label: 'Adults Attending HMSR' },
              { key: 'adultsPartsABCCount' as const, label: 'Adult Parts A, B & C Complete' },
            ].map((row) => (
              <div
                key={row.key}
                className="fieldhouse-subcard flex items-center justify-between px-3.5 py-2.5 text-xs"
              >
                <span className="font-semibold">{row.label}</span>
                <div className="flex items-center gap-1.5">
                  <button
                    type="button"
                    onClick={() =>
                      onUpdateHmsrCamp({
                        ...hmsrCamp,
                        [row.key]: Math.max(0, hmsrCamp[row.key] - 1),
                      })
                    }
                    className="fh-btn-tonal h-7 w-7 flex items-center justify-center"
                  >
                    <Minus className="h-3 w-3" />
                  </button>
                  <strong className="font-mono text-sm w-8 text-center">
                    {hmsrCamp[row.key]}
                  </strong>
                  <button
                    type="button"
                    onClick={() =>
                      onUpdateHmsrCamp({ ...hmsrCamp, [row.key]: hmsrCamp[row.key] + 1 })
                    }
                    className="fh-btn-primary h-7 w-7 flex items-center justify-center"
                  >
                    <Plus className="h-3 w-3" />
                  </button>
                </div>
              </div>
            ))}
          </aside>
        </div>
      )}

      {/* SUB-VIEW 4: QUARTERMASTER & PATROL DUTY MATRIX */}
      {section === 'quartermaster' && (
        <QuartermasterAndDutyCard
          qmDuty={quartermasterDuty}
          onUpdateQmDuty={onUpdateQuartermasterDuty}
          onOpenQrSheet={onOpenQrSheet}
          onToast={onToast}
        />
      )}
    </div>
  );
};
