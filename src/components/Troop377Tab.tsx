import React, { useEffect, useState } from 'react';
import {
  AlertTriangle,
  Car,
  Check,
  CheckCircle2,
  ClipboardCopy,
  Edit3,
  Minus,
  Navigation,
  Plus,
  QrCode,
  Share2,
  Trash2,
} from 'lucide-react';
import {
  FieldCommandV360State,
  FieldOpsV370State,
  FieldSafetyState,
  FundraiserBoxCalculatorState,
  HmsrSummerCampState,
  OutingCalculatorState,
  QuartermasterDutyState,
  TrailFieldOpsState,
  TroopCollaborator,
  TroopEventCampaign,
} from '../types';
import { TROOP_377_COLLABORATORS } from '../seedData';
import { QrSheetPayload } from './QrAndReportModal';
import {
  buildGoogleMapsSearchUrl,
  DEFAULT_FUNDRAISER_CALCULATOR,
} from '../utils/coachingAndSchedule';
import { FieldSafetyToolkitCard } from './FieldSafetyAndLanternModal';
import { QuartermasterAndDutyCard } from './QuartermasterAndDutyCard';
import {
  ActionOverflowMenu,
  PhotoBannerStrip,
  PhotoStageHero,
  SegmentedSubNav,
  VisualRingMetric,
} from './ProUiPrimitives';
import { OutingCostAndGrubmasterCard } from './FieldhouseV310Widgets';
import { TrailFieldOpsSuite } from './FieldhouseV350Widgets';
import {
  AsmConferenceAndBorDeckCard,
  FundraiserCashBoxAndCeremonySuite,
  HmsrBellAndCampusCompassCard,
  PatrolCommissaryAndMenuCard,
} from './FieldhouseV360Widgets';
import {
  Feb8FundraiserShiftBoardCard,
  WinterOkpikAndDriverManifestCard,
} from './FieldhouseV370Widgets';
import {
  cycleVehicleLeg,
  evaluateTwoLegCarpool,
  formatVehicleLegLabel,
} from '../utils/v340Features';
import { resolveStoredCoverToSrc } from '../utils/outdoorPhotoGallery';
import {
  ChangeCoverGlassPill,
  CoverPhotoPickerTarget,
} from './CoverPhotoPickerModal';

interface Troop377TabProps {
  customCoverPhotos?: Record<string, string>;
  onOpenCoverPicker?: (target: CoverPhotoPickerTarget) => void;
  campaigns: TroopEventCampaign[];
  fundraiserCalculator?: FundraiserBoxCalculatorState;
  fieldSafety?: FieldSafetyState;
  quartermasterDuty?: QuartermasterDutyState;
  trailFieldOps?: TrailFieldOpsState;
  fieldCommandV360?: FieldCommandV360State;
  fieldOpsV370?: FieldOpsV370State;
  onUpdateFieldOpsV370?: (updated: FieldOpsV370State) => void;
  jumpTargetId?: string | null;
  hmsrCamp: HmsrSummerCampState;
  calculator: OutingCalculatorState;
  onUpdateCampaign: (updated: TroopEventCampaign) => void;
  onAddCampaign: (created: TroopEventCampaign) => void;
  onUpdateFundraiserCalculator: (updated: FundraiserBoxCalculatorState) => void;
  onUpdateFieldSafety: (updated: FieldSafetyState) => void;
  onUpdateQuartermasterDuty: (updated: QuartermasterDutyState) => void;
  onUpdateTrailFieldOps?: (updated: TrailFieldOpsState) => void;
  onUpdateFieldCommandV360?: (updated: FieldCommandV360State) => void;
  onUpdateHmsrCamp: (updated: HmsrSummerCampState) => void;
  onUpdateCalculator: (updated: OutingCalculatorState) => void;
  onOpenQrSheet: (payload: QrSheetPayload) => void;
  onOpenQrScanner?: () => void;
  onScanGearPayload?: (gearId: string, gearLabel: string, gearCategory: string) => void;
  onOpenRedLantern: () => void;
  onToast: (msg: string) => void;
  controlledSection?: TroopSectionId;
  onSectionChange?: (sec: TroopSectionId) => void;
  hideSubNav?: boolean;
  hideHero?: boolean;
  hideStackedExtras?: boolean;
}

export type TroopSectionId =
  | 'safety'
  | 'trailops'
  | 'fundraisers'
  | 'hmsr'
  | 'quartermaster'
  | 'conferences';

export const Troop377Tab: React.FC<Troop377TabProps> = ({
  customCoverPhotos,
  onOpenCoverPicker,
  campaigns,
  fundraiserCalculator,
  fieldSafety,
  quartermasterDuty,
  trailFieldOps,
  fieldCommandV360,
  fieldOpsV370,
  onUpdateFieldOpsV370,
  jumpTargetId,
  hmsrCamp,
  calculator,
  onUpdateCampaign,
  onAddCampaign,
  onUpdateFundraiserCalculator,
  onUpdateFieldSafety,
  onUpdateQuartermasterDuty,
  onUpdateTrailFieldOps,
  onUpdateFieldCommandV360,
  onUpdateHmsrCamp,
  onUpdateCalculator,
  onOpenQrSheet,
  onOpenQrScanner,
  onScanGearPayload,
  onOpenRedLantern,
  onToast,
  controlledSection,
  onSectionChange,
  hideSubNav = false,
  hideHero = false,
  hideStackedExtras = false,
}) => {
  const [section, setSection] = useState<TroopSectionId>(controlledSection || 'safety');

  useEffect(() => {
    if (controlledSection) setSection(controlledSection);
  }, [controlledSection]);

  useEffect(() => {
    if (!jumpTargetId) return;
    const baseId = jumpTargetId.split(':')[0];
    if (baseId === 'v370-feb8-shifts') {
      setSection('fundraisers');
      onSectionChange?.('fundraisers');
    }
    if (baseId === 'v370-okpik-manifest') {
      setSection('safety');
      onSectionChange?.('safety');
    }
  }, [jumpTargetId, onSectionChange]);
  const boxCalc = fundraiserCalculator || DEFAULT_FUNDRAISER_CALCULATOR;
  const [selectedCollaborator, setSelectedCollaborator] = useState<TroopCollaborator | 'All'>(
    'All'
  );
  const [showArchived, setShowArchived] = useState<boolean>(false);
  const [showNewCampaignForm, setShowNewCampaignForm] = useState<boolean>(false);
  const [newCampaignTitle, setNewCampaignTitle] = useState<string>('');
  const [newCampaignDate, setNewCampaignDate] = useState<string>('');
  const [editingOutingTitle, setEditingOutingTitle] = useState<boolean>(false);
  const [editingFleetNames, setEditingFleetNames] = useState<boolean>(false);
  const [addingCampAdult, setAddingCampAdult] = useState<boolean>(false);
  const [taskDrafts, setTaskDrafts] = useState<Record<string, string>>({});
  const [newLeaderName, setNewLeaderName] = useState('');
  const [newLeaderWindow, setNewLeaderWindow] = useState('Sun–Sat (Full Week)');

  const archivedCount = campaigns.filter((c) => c.status === 'Archived').length;
  const visibleCampaigns = campaigns.filter((c) => {
    if (!showArchived && c.status === 'Archived') return false;
    if (selectedCollaborator !== 'All' && !c.collaborators.includes(selectedCollaborator)) {
      return false;
    }
    return true;
  });

  // Woggle-Style Two-Leg Carpool & Early 2027 GTSS Evaluation
  const twoLeg = evaluateTwoLegCarpool(calculator);
  const {
    totalPassengers,
    hasTwoDeep21Plus,
    femaleLeaderSatisfied,
    outbound,
    returnLeg,
    allCompliant: allOutingCompliant,
  } = twoLeg;
  const minLegSeatbelts = Math.min(outbound.seatbelts, returnLeg.seatbelts);

  const totalDozens = boxCalc.originalGlazedDozens + boxCalc.specialtyAssortedDozens;
  const donutCases = Math.ceil(totalDozens / 12);
  const coffeeCases = Math.ceil(boxCalc.givingBeanBags / 16);

  return (
    <div className="space-y-7">
      {!hideHero && (
        <PhotoStageHero
          imageSrc={resolveStoredCoverToSrc(
            customCoverPhotos?.['tab:troop377'],
            'campfire-embers'
          )}
          imageAlt="Glowing stone-ring Scout campfire with cast-iron Dutch oven at twilight"
          eyebrow="Troop 377 · Outings & Special Events"
          title="Troop 377 Fieldhouse"
          subtitle={calculator.outingName}
          primaryAction={{
            label: 'Feb 8 Sorting QR',
            icon: <QrCode className="h-3.5 w-3.5" />,
            onClick: () => {
              const txt = `TROOP 377 FEB 8 SORTING SHEET\nOriginal Glazed: ${boxCalc.originalGlazedDozens} doz | Assorted: ${boxCalc.specialtyAssortedDozens} doz\nTotal Donuts: ${totalDozens} doz (${donutCases} master cases)\nGiving Bean: ${boxCalc.givingBeanBags} bags (${coffeeCases} cases)\nPickups: ${boxCalc.familyPickupSlotsCompleted}/${boxCalc.familyPickupSlotsTotal}`;
              onOpenQrSheet({
                mode: 'qr',
                title: 'Feb 8 Delivery Sorting Sheet',
                subtitle: `${donutCases} Donut Cases · ${coffeeCases} Coffee Cases`,
                qrText: txt,
                fullText: txt,
              });
            },
          }}
          secondarySlot={
            onOpenCoverPicker ? (
              <ChangeCoverGlassPill
                onClick={() =>
                  onOpenCoverPicker({
                    coverKey: 'tab:troop377',
                    title: 'Troop 377 Fieldhouse',
                    fallbackPresetId: 'campfire-embers',
                  })
                }
              />
            ) : undefined
          }
          stats={[
            {
              label: 'Fleet',
              value: `${minLegSeatbelts}b / ${totalPassengers}`,
              accent: allOutingCompliant ? 'emerald' : 'rose',
            },
            { label: 'HMSR 2027', value: `${hmsrCamp.youthAttendingCount} Scouts` },
            { label: 'Feb 8 Cases', value: `${donutCases + coffeeCases}`, accent: 'amber' },
          ]}
        />
      )}

      {!hideSubNav && (
        <SegmentedSubNav<TroopSectionId>
          active={section}
          onSelect={(next) => {
            setSection(next);
            onSectionChange?.(next);
          }}
          items={[
            { id: 'safety', label: 'Outing & Safety', badge: allOutingCompliant ? 'OK' : '!' },
            { id: 'trailops', label: 'Trail & Campfire' },
            { id: 'fundraisers', label: 'Events & POS', badge: `${totalDozens}d` },
            { id: 'hmsr', label: 'HMSR 2027', badge: hmsrCamp.youthAttendingCount },
            { id: 'quartermaster', label: 'QM & Grub' },
            { id: 'conferences', label: 'ASM Conferences' },
          ]}
        />
      )}

      {/* SUB-VIEW 1: OUTING RATIOS, TWO-LEG CARPOOL, LIGHTNING CLOCK & TRIP BUDGET */}
      {section === 'safety' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 lg:gap-7 items-start">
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
            className="lg:col-span-6 fieldhouse-card p-6 sm:p-7 space-y-5"
          >
            <div className="flex items-start justify-between gap-3">
              <div className="min-w-0">
                <span
                  className="text-[10px] font-extrabold uppercase tracking-wider"
                  style={{ color: 'var(--fh-primary)' }}
                >
                  2027 GTSS Two-Leg Carpool &amp; Leadership
                </span>
                {editingOutingTitle ? (
                  <div className="mt-1 flex items-center gap-1.5">
                    <input
                      type="text"
                      value={calculator.outingName}
                      onChange={(e) =>
                        onUpdateCalculator({ ...calculator, outingName: e.target.value })
                      }
                      className="fh-input text-xs font-bold"
                    />
                    <button
                      type="button"
                      onClick={() => setEditingOutingTitle(false)}
                      className="fh-btn-primary h-8 w-8 inline-flex items-center justify-center"
                    >
                      <Check className="h-3.5 w-3.5" />
                    </button>
                  </div>
                ) : (
                  <div className="flex items-center gap-2">
                    <h3 className="font-display text-xl font-bold truncate">
                      {calculator.outingName}
                    </h3>
                    <button
                      type="button"
                      onClick={() => setEditingOutingTitle(true)}
                      className="opacity-60 hover:opacity-100"
                      aria-label="Rename outing"
                    >
                      <Edit3 className="h-3.5 w-3.5" />
                    </button>
                  </div>
                )}
              </div>

              <span
                className={`inline-flex shrink-0 items-center gap-1 rounded-full px-3 py-1 text-xs font-extrabold ${
                  allOutingCompliant
                    ? 'bg-emerald-500/20 text-emerald-300'
                    : 'bg-rose-500/20 text-rose-300'
                }`}
              >
                {allOutingCompliant ? (
                  <>
                    <CheckCircle2 className="h-3.5 w-3.5" /> GTSS Ready
                  </>
                ) : (
                  <>
                    <AlertTriangle className="h-3.5 w-3.5" /> Check
                  </>
                )}
              </span>
            </div>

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
                {calculator.isOvernight ? 'Overnight' : 'Daytime'}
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
                {calculator.femaleYouthAttending ? 'Female Youth' : 'No Female Youth'}
              </button>
            </div>

            {/* Dual Friday Outbound vs. Sunday Return Seatbelt Gauges */}
            <div className="grid grid-cols-2 gap-2.5 tabular-nums">
              {[
                { title: '→ Fri Outbound', res: outbound },
                { title: '← Sun Return', res: returnLeg },
              ].map(({ title, res }) => {
                const pct =
                  res.seatbelts > 0
                    ? Math.min(100, Math.round((totalPassengers / res.seatbelts) * 100))
                    : 100;
                return (
                  <div key={title} className="fieldhouse-subcard p-3.5 space-y-2">
                    <div className="flex items-center justify-between text-xs">
                      <span className="inline-flex items-center gap-1 font-bold">
                        <Car className="h-3.5 w-3.5" style={{ color: 'var(--fh-primary)' }} />
                        {title}
                      </span>
                      <strong className="font-mono text-[11px]">
                        {totalPassengers}/{res.seatbelts}b
                      </strong>
                    </div>
                    <div className="h-2 w-full overflow-hidden rounded-full bg-black/25">
                      <div
                        className={`h-full rounded-full transition-all ${
                          res.compliant ? 'bg-emerald-400' : 'bg-rose-400'
                        }`}
                        style={{ width: `${pct}%` }}
                      />
                    </div>
                  </div>
                );
              })}
            </div>

            <div className="grid grid-cols-2 gap-2.5 text-xs tabular-nums">
              {[
                { key: 'youthCount' as const, label: 'Youth' },
                { key: 'registered21PlusLeaders' as const, label: '21+ Leaders' },
                { key: 'registeredFemale21PlusLeaders' as const, label: 'Female 21+' },
                { key: 'additionalAdultDrivers' as const, label: 'Extra Drivers' },
              ].map((row) => (
                <div key={row.key} className="fieldhouse-subcard p-3 flex items-center justify-between">
                  <div>
                    <span className="block text-[11px] opacity-70">{row.label}</span>
                    <strong className="font-mono text-lg font-extrabold">
                      {calculator[row.key]}
                    </strong>
                  </div>
                  <div className="flex gap-1">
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

            {/* Clean Vehicle Chips with 1-Tap Leg Switcher (⇄ Both / → Fri / ← Sun) */}
            <div className="space-y-2 tabular-nums">
              <div className="flex items-center justify-between text-xs">
                <span className="font-bold opacity-80">
                  Vehicles ({calculator.vehicles.length}) · Tap leg pill to split carpool
                </span>
                <div className="flex items-center gap-1.5">
                  <button
                    type="button"
                    onClick={() => setEditingFleetNames((v) => !v)}
                    className="fh-btn-tonal px-2.5 py-1 text-[11px]"
                  >
                    {editingFleetNames ? 'Done' : 'Rename'}
                  </button>
                  <button
                    type="button"
                    onClick={() =>
                      onUpdateCalculator({
                        ...calculator,
                        vehicles: [
                          ...calculator.vehicles,
                          {
                            id: `veh-${Date.now()}`,
                            label: `Car ${calculator.vehicles.length + 1}`,
                            seatbelts: 5,
                            parentOnlyOwnChild: false,
                            leg: 'both',
                          },
                        ],
                      })
                    }
                    className="fh-btn-primary px-2.5 py-1 text-[11px]"
                  >
                    + Car
                  </button>
                </div>
              </div>

              {calculator.vehicles.map((veh) => (
                <div
                  key={veh.id}
                  className="fieldhouse-subcard flex items-center justify-between gap-2 px-3 py-2 text-xs"
                >
                  {editingFleetNames ? (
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
                      className="fh-input py-1 text-xs flex-1"
                    />
                  ) : (
                    <span className="font-bold truncate">{veh.label}</span>
                  )}

                  <div className="flex items-center gap-1.5 shrink-0">
                    <button
                      type="button"
                      onClick={() =>
                        onUpdateCalculator({
                          ...calculator,
                          vehicles: calculator.vehicles.map((v) =>
                            v.id === veh.id ? { ...v, leg: cycleVehicleLeg(v.leg) } : v
                          ),
                        })
                      }
                      title="Cycle carpool leg: Both Ways / Fri Outbound / Sun Return"
                      className={`rounded-full px-2 py-0.5 text-[10px] font-extrabold ${
                        veh.leg && veh.leg !== 'both'
                          ? 'bg-sky-500/25 text-sky-200'
                          : 'fh-btn-tonal'
                      }`}
                    >
                      {formatVehicleLegLabel(veh.leg)}
                    </button>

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
                          : 'opacity-60 hover:opacity-100'
                      }`}
                    >
                      Parent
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
                    <span className="font-mono font-extrabold w-7 text-center">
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
                    {calculator.vehicles.length > 1 && (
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
                    )}
                  </div>
                </div>
              ))}
            </div>

            {/* 4 Compact Visual Rule Chips (Checking Both Legs!) */}
            <div className="grid grid-cols-2 gap-2 text-[11px] font-bold">
              {[
                { ok: hasTwoDeep21Plus, label: '21+ Two-Deep' },
                { ok: femaleLeaderSatisfied, label: 'Female 21+ Rule' },
                { ok: outbound.compliant, label: 'Fri Outbound OK' },
                { ok: returnLeg.compliant, label: 'Sun Return OK' },
              ].map((chk, idx) => (
                <div
                  key={idx}
                  className={`flex items-center gap-2 rounded-xl px-3 py-2 ${
                    chk.ok
                      ? 'bg-emerald-500/15 text-emerald-300'
                      : 'bg-rose-500/15 text-rose-300'
                  }`}
                >
                  <span
                    className={`h-2 w-2 rounded-full ${
                      chk.ok ? 'bg-emerald-400' : 'bg-rose-400'
                    }`}
                  />
                  <span className="truncate">{chk.label}</span>
                </div>
              ))}
            </div>
          </section>

          {!hideStackedExtras && (
            <>
              <div className="lg:col-span-12">
                <OutingCostAndGrubmasterCard
                  calculator={calculator}
                  onUpdateCalculator={onUpdateCalculator}
                  onToast={onToast}
                />
              </div>

              {onUpdateFieldOpsV370 && (
                <div className="lg:col-span-12">
                  <WinterOkpikAndDriverManifestCard
                    outingName={calculator.outingName}
                    v370={fieldOpsV370}
                    onUpdateV370={onUpdateFieldOpsV370}
                    onToast={onToast}
                  />
                </div>
              )}
            </>
          )}
        </div>
      )}

      {/* SUB-VIEW 2: PHOTOGRAPHIC FUNDRAISERS & FEB 8 SORTING COMMAND */}
      {section === 'fundraisers' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-start">
          <div className="lg:col-span-7 space-y-4">
            <div className="flex flex-wrap items-center justify-between gap-2">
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
              <div className="flex items-center gap-1.5">
                {archivedCount > 0 && (
                  <button
                    type="button"
                    onClick={() => setShowArchived((s) => !s)}
                    className="fh-btn-tonal px-3 py-1.5 text-xs"
                  >
                    {showArchived ? 'Active Only' : `Archived (${archivedCount})`}
                  </button>
                )}
                <button
                  type="button"
                  onClick={() => setShowNewCampaignForm((s) => !s)}
                  className="fh-btn-primary px-3.5 py-1.5 text-xs font-extrabold"
                >
                  + Event / Fundraiser
                </button>
              </div>
            </div>

            {showNewCampaignForm && (
              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  if (!newCampaignTitle.trim()) return;
                  onAddCampaign({
                    id: `camp-${Date.now()}`,
                    title: newCampaignTitle.trim(),
                    status: 'Active',
                    keyDateLabel: newCampaignDate.trim() || 'Upcoming · Troop 377',
                    cutoffNote: '',
                    sortingAndDeliveryPlan: '',
                    summaryNotes: '',
                    targetUnitsOrGoal: '',
                    currentProgressLabel: 'Active planning',
                    collaborators: ['Chad Geist'],
                    checklist: [],
                  });
                  setNewCampaignTitle('');
                  setNewCampaignDate('');
                  setShowNewCampaignForm(false);
                  onToast('Added Troop 377 event');
                }}
                className="fieldhouse-card p-4 grid grid-cols-1 sm:grid-cols-12 gap-2.5 items-center"
              >
                <input
                  type="text"
                  placeholder="Troop 377 event or fundraiser title..."
                  value={newCampaignTitle}
                  onChange={(e) => setNewCampaignTitle(e.target.value)}
                  className="fh-input sm:col-span-6 text-xs"
                />
                <input
                  type="text"
                  placeholder="Date / Window (e.g. Feb 8, 2027)"
                  value={newCampaignDate}
                  onChange={(e) => setNewCampaignDate(e.target.value)}
                  className="fh-input sm:col-span-4 text-xs"
                />
                <button type="submit" className="fh-btn-primary sm:col-span-2 py-2 text-xs">
                  Save
                </button>
              </form>
            )}

            {visibleCampaigns.length === 0 && !showNewCampaignForm && (
              <div className="fieldhouse-card p-6 text-center space-y-2.5">
                <p className="text-sm font-extrabold">No Troop 377 Events or Fundraisers Yet</p>
                <p className="text-xs" style={{ color: 'var(--fh-ink-muted)' }}>
                  Add your Troop 377 fundraisers and special events manually or import from Gmail &amp; Google Calendar.
                </p>
                <button
                  type="button"
                  onClick={() => setShowNewCampaignForm(true)}
                  className="fh-btn-primary px-4 py-2 text-xs font-extrabold"
                >
                  + Add Troop 377 Event
                </button>
              </div>
            )}

            {visibleCampaigns.map((camp) => {
              const brief = `${camp.title}\n${camp.keyDateLabel}\n${camp.currentProgressLabel}\n${camp.cutoffNote}\n${camp.sortingAndDeliveryPlan}`;
              return (
                <article key={camp.id} className="fieldhouse-card">
                  <PhotoBannerStrip
                    imageSrc={resolveStoredCoverToSrc(
                      customCoverPhotos?.[`campaign:${camp.id}`],
                      'camp-coffee'
                    )}
                    imageAlt="Steaming camp coffee mug, roasted beans, and glazed pastries"
                    badge={`${camp.status.toUpperCase()} · ${camp.keyDateLabel}`}
                    title={camp.title}
                    subtitle={camp.currentProgressLabel}
                    heightClass="h-40"
                    rightSlot={
                      <div className="flex items-center gap-2">
                        {onOpenCoverPicker && (
                          <ChangeCoverGlassPill
                            onClick={() =>
                              onOpenCoverPicker({
                                coverKey: `campaign:${camp.id}`,
                                title: camp.title,
                                fallbackPresetId: 'camp-coffee',
                              })
                            }
                          />
                        )}
                        <ActionOverflowMenu
                          ariaLabel={`${camp.title} actions`}
                          items={[
                            {
                              id: 'copy',
                              label: 'Copy Campaign Brief',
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
                    }
                  />

                  <div className="p-5 space-y-3">
                    <div className="fieldhouse-subcard p-3.5 space-y-2">
                      {camp.checklist.map((item) => (
                        <label
                          key={item.id}
                          className="flex cursor-pointer items-center justify-between gap-2.5 text-xs"
                        >
                          <span className="flex items-center gap-2.5 min-w-0">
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
                              className="h-4 w-4 shrink-0 rounded accent-amber-500"
                            />
                            <span className={`truncate ${item.completed ? 'line-through opacity-55' : 'font-semibold'}`}>
                              {item.label}
                            </span>
                          </span>
                          {item.assignee && (
                            <span className="rounded-full bg-black/20 px-2 py-0.5 text-[10px] font-bold shrink-0">
                              {item.assignee.split(' ')[0]}
                            </span>
                          )}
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
                          placeholder="+ Add task..."
                          className="fh-input flex-1 text-xs py-1.5"
                        />
                        {(taskDrafts[camp.id] || '').trim() && (
                          <button type="submit" className="fh-btn-primary px-3 text-xs">
                            Add
                          </button>
                        )}
                      </form>
                    </div>
                  </div>
                </article>
              );
            })}
          </div>

          {/* Right: Feb 8 Box & Visual Ring Pickup Counter */}
          <aside className="lg:col-span-5 fieldhouse-card p-5 space-y-4 tabular-nums">
            <div className="flex items-start justify-between gap-2">
              <div>
                <span
                  className="text-[10px] font-extrabold uppercase tracking-wider"
                  style={{ color: 'var(--fh-primary)' }}
                >
                  Feb 8, 2027 Delivery
                </span>
                <h3 className="font-display text-xl font-bold">Case &amp; Pickup Telemetry</h3>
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
                className="fh-btn-primary inline-flex h-8 items-center gap-1.5 px-3 text-xs"
              >
                <QrCode className="h-3.5 w-3.5" />
                QR Sheet
              </button>
            </div>

            <div className="grid grid-cols-3 gap-2 text-xs">
              <div className="fieldhouse-subcard p-3 text-center">
                <span className="block text-[10px] opacity-70">Donut Cases</span>
                <strong className="font-mono text-xl font-extrabold">{donutCases}</strong>
              </div>
              <div className="fieldhouse-subcard p-3 text-center">
                <span className="block text-[10px] opacity-70">Coffee Cases</span>
                <strong className="font-mono text-xl font-extrabold">{coffeeCases}</strong>
              </div>
              <VisualRingMetric
                label="Pickups"
                value={boxCalc.familyPickupSlotsCompleted}
                target={boxCalc.familyPickupSlotsTotal}
                onDecrement={() =>
                  onUpdateFundraiserCalculator({
                    ...boxCalc,
                    familyPickupSlotsCompleted: Math.max(
                      0,
                      boxCalc.familyPickupSlotsCompleted - 1
                    ),
                  })
                }
                onIncrement={() =>
                  onUpdateFundraiserCalculator({
                    ...boxCalc,
                    familyPickupSlotsCompleted: Math.min(
                      boxCalc.familyPickupSlotsTotal,
                      boxCalc.familyPickupSlotsCompleted + 1
                    ),
                  })
                }
              />
            </div>

            {[
              { key: 'originalGlazedDozens' as const, label: 'Glazed Dozens', step: 6 },
              { key: 'specialtyAssortedDozens' as const, label: 'Assorted Dozens', step: 6 },
              { key: 'givingBeanBags' as const, label: 'Giving Bean Bags', step: 4 },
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

          {!hideStackedExtras && onUpdateFieldOpsV370 && (
            <div className="lg:col-span-12">
              <Feb8FundraiserShiftBoardCard
                v370={fieldOpsV370}
                onUpdateV370={onUpdateFieldOpsV370}
                onToast={onToast}
              />
            </div>
          )}

          {!hideStackedExtras && onUpdateFieldCommandV360 && (
            <div className="lg:col-span-12">
              <FundraiserCashBoxAndCeremonySuite
                campaignTitle={
                  visibleCampaigns[0]?.title || 'Krispy Kreme & Giving Bean Winter Fundraiser'
                }
                v360={fieldCommandV360}
                onUpdateV360={onUpdateFieldCommandV360}
                onToast={onToast}
              />
            </div>
          )}
        </div>
      )}

      {/* SUB-VIEW 3: PHOTOGRAPHIC 2027 HMSR SUMMER CAMP & VISUAL RING GAUGES */}
      {section === 'hmsr' && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-start">
          <section className="lg:col-span-7 fieldhouse-card">
            <PhotoBannerStrip
              imageSrc={resolveStoredCoverToSrc(
                customCoverPhotos?.['troop377:hmsr'],
                'hmsr-camp'
              )}
              imageAlt="Hawk Mountain Scout Reservation wall tents at twilight"
              badge={hmsrCamp.campDatesLabel}
              title="Hawk Mountain Scout Reservation"
              subtitle={hmsrCamp.campsiteName}
              heightClass="h-40"
              rightSlot={
                <div className="flex items-center gap-2">
                  {onOpenCoverPicker && (
                    <ChangeCoverGlassPill
                      onClick={() =>
                        onOpenCoverPicker({
                          coverKey: 'troop377:hmsr',
                          title: 'HMSR Summer Camp',
                          fallbackPresetId: 'hmsr-camp',
                        })
                      }
                    />
                  )}
                  <a
                    href={buildGoogleMapsSearchUrl(
                      'Hawk Mountain Scout Reservation Schuylkill Haven PA'
                    )}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="fh-glass-pill inline-flex h-8 items-center gap-1.5 rounded-full px-3 text-xs font-bold text-white"
                  >
                    <Navigation className="h-3.5 w-3.5 text-amber-300" />
                    Maps
                  </a>
                </div>
              }
            />

            <div className="p-5 space-y-4">
              <div className="fieldhouse-subcard p-3.5 space-y-2">
                {hmsrCamp.depositMilestones.map((ms) => (
                  <label
                    key={ms.id}
                    className="flex cursor-pointer items-center justify-between gap-2 text-xs"
                  >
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
                    {ms.dueDate && (
                      <span className="font-mono text-[11px] opacity-70">
                        {ms.dueDate.slice(5)}
                      </span>
                    )}
                  </label>
                ))}
              </div>

              {/* Adult Two-Deep Coverage Roster */}
              <div className="space-y-2">
                <div className="flex items-center justify-between">
                  <h4 className="text-xs font-extrabold uppercase tracking-wider opacity-75">
                    Adult Camp Coverage ({hmsrCamp.adultCoverageRoster.length})
                  </h4>
                  <button
                    type="button"
                    onClick={() => setAddingCampAdult((v) => !v)}
                    className="fh-btn-tonal px-2.5 py-1 text-[11px]"
                  >
                    {addingCampAdult ? 'Close' : '+ Leader'}
                  </button>
                </div>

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

                {addingCampAdult && (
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
                      setAddingCampAdult(false);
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
                      placeholder="Window"
                      className="fh-input w-32 text-xs"
                    />
                    <button type="submit" className="fh-btn-primary px-3 text-xs">
                      Add
                    </button>
                  </form>
                )}
              </div>
            </div>
          </section>

          {/* Right: Visual Ring Telemetry Gauges (Replaces Clinical Form Spreadsheet) */}
          <aside className="lg:col-span-5 fieldhouse-card p-5 space-y-4 tabular-nums">
            <div>
              <span
                className="text-[10px] font-extrabold uppercase tracking-wider"
                style={{ color: 'var(--fh-primary)' }}
              >
                Zero Youth PII · Aggregate Counts
              </span>
              <h3 className="font-display text-xl font-bold">Camp Readiness Rings</h3>
            </div>

            <div className="grid grid-cols-2 gap-2.5 text-xs">
              <div className="fieldhouse-subcard p-3 flex items-center justify-between">
                <div>
                  <span className="block text-[10px] opacity-70">Scouts</span>
                  <strong className="font-mono text-lg font-extrabold">
                    {hmsrCamp.youthAttendingCount}
                  </strong>
                </div>
                <div className="flex gap-1">
                  <button
                    type="button"
                    onClick={() =>
                      onUpdateHmsrCamp({
                        ...hmsrCamp,
                        youthAttendingCount: Math.max(0, hmsrCamp.youthAttendingCount - 1),
                      })
                    }
                    className="fh-btn-tonal h-6 w-6 flex items-center justify-center"
                  >
                    <Minus className="h-3 w-3" />
                  </button>
                  <button
                    type="button"
                    onClick={() =>
                      onUpdateHmsrCamp({
                        ...hmsrCamp,
                        youthAttendingCount: hmsrCamp.youthAttendingCount + 1,
                      })
                    }
                    className="fh-btn-primary h-6 w-6 flex items-center justify-center"
                  >
                    <Plus className="h-3 w-3" />
                  </button>
                </div>
              </div>

              <div className="fieldhouse-subcard p-3 flex items-center justify-between">
                <div>
                  <span className="block text-[10px] opacity-70">Adults</span>
                  <strong className="font-mono text-lg font-extrabold">
                    {hmsrCamp.adultsAttendingCount}
                  </strong>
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
                    className="fh-btn-tonal h-6 w-6 flex items-center justify-center"
                  >
                    <Minus className="h-3 w-3" />
                  </button>
                  <button
                    type="button"
                    onClick={() =>
                      onUpdateHmsrCamp({
                        ...hmsrCamp,
                        adultsAttendingCount: hmsrCamp.adultsAttendingCount + 1,
                      })
                    }
                    className="fh-btn-primary h-6 w-6 flex items-center justify-center"
                  >
                    <Plus className="h-3 w-3" />
                  </button>
                </div>
              </div>
            </div>

            <div className="grid grid-cols-3 gap-2.5">
              <VisualRingMetric
                label="Youth A & B"
                value={hmsrCamp.youthPartsABCount}
                target={hmsrCamp.youthAttendingCount}
                onDecrement={() =>
                  onUpdateHmsrCamp({
                    ...hmsrCamp,
                    youthPartsABCount: Math.max(0, hmsrCamp.youthPartsABCount - 1),
                  })
                }
                onIncrement={() =>
                  onUpdateHmsrCamp({
                    ...hmsrCamp,
                    youthPartsABCount: hmsrCamp.youthPartsABCount + 1,
                  })
                }
              />
              <VisualRingMetric
                label="Youth Part C"
                value={hmsrCamp.youthPartCPhysicalCount}
                target={hmsrCamp.youthAttendingCount}
                onDecrement={() =>
                  onUpdateHmsrCamp({
                    ...hmsrCamp,
                    youthPartCPhysicalCount: Math.max(0, hmsrCamp.youthPartCPhysicalCount - 1),
                  })
                }
                onIncrement={() =>
                  onUpdateHmsrCamp({
                    ...hmsrCamp,
                    youthPartCPhysicalCount: hmsrCamp.youthPartCPhysicalCount + 1,
                  })
                }
              />
              <VisualRingMetric
                label="Adult A+B+C"
                value={hmsrCamp.adultsPartsABCCount}
                target={hmsrCamp.adultsAttendingCount}
                onDecrement={() =>
                  onUpdateHmsrCamp({
                    ...hmsrCamp,
                    adultsPartsABCCount: Math.max(0, hmsrCamp.adultsPartsABCCount - 1),
                  })
                }
                onIncrement={() =>
                  onUpdateHmsrCamp({
                    ...hmsrCamp,
                    adultsPartsABCCount: hmsrCamp.adultsAttendingCount
                      ? hmsrCamp.adultsPartsABCCount + 1
                      : hmsrCamp.adultsPartsABCCount + 1,
                  })
                }
              />
            </div>
          </aside>

          {onUpdateFieldCommandV360 && (
            <div className="lg:col-span-12">
              {(() => {
                const activeWp =
                  trailFieldOps?.waypoints?.find(
                    (w) => w.id === trailFieldOps.activeWaypointId
                  ) || trailFieldOps?.waypoints?.[0];
                return (
                  <HmsrBellAndCampusCompassCard
                    activeLat={activeWp?.lat ?? 40.635}
                    activeLon={activeWp?.lon ?? -76.028}
                    activeLocationLabel={
                      activeWp?.label || 'HMSR Main Campmaster & Parade Field'
                    }
                    v360={fieldCommandV360}
                    onUpdateV360={onUpdateFieldCommandV360}
                  />
                );
              })()}
            </div>
          )}
        </div>
      )}

      {/* SUB-VIEW: TRAIL & CAMPFIRE PRO SUITE (GPS/UTM, CAMPFIRE, SHAKEDOWN & LNT) */}
      {section === 'trailops' && (
        <TrailFieldOpsSuite
          trailOps={trailFieldOps}
          fieldSafety={fieldSafety}
          outingName={calculator.outingName}
          onUpdateTrailOps={(updatedOps) => onUpdateTrailFieldOps?.(updatedOps)}
          onUpdateFieldSafety={onUpdateFieldSafety}
          onOpenQrSheet={onOpenQrSheet}
          onToast={onToast}
        />
      )}

      {/* SUB-VIEW 4: QUARTERMASTER, PATROL DUTY MATRIX & GRUBMASTER COMMISSARY */}
      {section === 'quartermaster' && (
        <div className="space-y-6">
          <QuartermasterAndDutyCard
            qmDuty={quartermasterDuty}
            onUpdateQmDuty={onUpdateQuartermasterDuty}
            onOpenQrSheet={onOpenQrSheet}
            onOpenQrScanner={onOpenQrScanner}
            onScanGearPayload={onScanGearPayload}
            onToast={onToast}
          />
          {onUpdateFieldCommandV360 && (
            <PatrolCommissaryAndMenuCard
              patrolNames={
                quartermasterDuty?.patrolNames && quartermasterDuty.patrolNames.length > 0
                  ? quartermasterDuty.patrolNames
                  : ['Raven Patrol', 'Timberwolf Patrol', 'Hawk Patrol', 'Cobra Patrol']
              }
              outingName={calculator.outingName}
              v360={fieldCommandV360}
              onUpdateV360={onUpdateFieldCommandV360}
              onToast={onToast}
            />
          )}
        </div>
      )}

      {/* SUB-VIEW 5: ASM SCOUTMASTER CONFERENCE & BOARD OF REVIEW DECK */}
      {section === 'conferences' && <AsmConferenceAndBorDeckCard onToast={onToast} />}
    </div>
  );
};
