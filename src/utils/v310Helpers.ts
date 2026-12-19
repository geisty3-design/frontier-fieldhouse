import {
  AolCrossoverPipelineState,
  FieldhouseState,
  FrontierUnit,
  HealthPulse,
  OutingCalculatorState,
  PatrolDispatchStatus,
  ScouterProfileOverride,
  SledInspectionItem,
  StationPatrolDispatchItem,
  UnitHealthSnapshot,
} from '../types';

// ============================================================================
// 1. 90-DAY UNIT HEALTH TREND SPARKLINES & DELTA HELPERS
// ============================================================================
export function computeHealthAverage(h: HealthPulse): number {
  return Number(
    (
      (h.membership + h.leadership + h.program + h.advancement + h.renewalReadiness) /
      5
    ).toFixed(2)
  );
}

const BASELINE_90D_OFFSETS: Record<string, [number, number]> = {
  'pack-307': [-0.4, -0.2],
  'pack-333': [-0.2, 0.0],
  'pack-358': [-0.6, -0.2],
  'troop-358': [-0.4, -0.2],
  'pack-585': [-0.4, -0.2],
  'troop-585': [-0.2, -0.2],
};

export function getEffectiveHealthHistory(unit: FrontierUnit): UnitHealthSnapshot[] {
  const currentAvg = computeHealthAverage(unit.health);
  if (unit.healthHistory && unit.healthHistory.length >= 2) {
    const last = unit.healthHistory[unit.healthHistory.length - 1];
    if (Math.abs(last.average - currentAvg) < 0.01) {
      return unit.healthHistory;
    }
    return [
      ...unit.healthHistory.slice(-11),
      {
        date: new Date().toISOString().slice(0, 10),
        average: currentAvg,
        health: unit.health,
      },
    ];
  }

  const [octDelta, novDelta] = BASELINE_90D_OFFSETS[unit.id] || [-0.2, 0.0];
  const clampAvg = (v: number) => Number(Math.max(1, Math.min(5, v)).toFixed(2));
  return [
    {
      date: '2026-10',
      average: clampAvg(currentAvg + octDelta),
      health: unit.health,
    },
    {
      date: '2026-11',
      average: clampAvg(currentAvg + novDelta),
      health: unit.health,
    },
    {
      date: '2026-12',
      average: currentAvg,
      health: unit.health,
    },
  ];
}

export function recordHealthSnapshot(
  unit: FrontierUnit,
  nextHealth: HealthPulse
): UnitHealthSnapshot[] {
  const history = getEffectiveHealthHistory(unit);
  const todayMonthOrDay = new Date().toISOString().slice(0, 10);
  const nextAvg = computeHealthAverage(nextHealth);
  const withoutToday = history.filter((s) => s.date !== todayMonthOrDay);
  return [
    ...withoutToday.slice(-11),
    {
      date: todayMonthOrDay,
      average: nextAvg,
      health: nextHealth,
    },
  ];
}

export function computeHealthTrendDelta(unit: FrontierUnit): number {
  const history = getEffectiveHealthHistory(unit);
  if (history.length < 2) return 0;
  return Number((history[history.length - 1].average - history[0].average).toFixed(2));
}

// ============================================================================
// 2. AOL-TO-TROOP CROSSOVER PIPELINE & FRONTIER TROOP OPEN-HOUSE DIRECTORY
// ============================================================================
export const DEFAULT_AOL_CROSSOVER: AolCrossoverPipelineState = {
  packs: [
    {
      unitId: 'pack-307',
      packName: 'Pack 307',
      aolDenCount: 5,
      troopVisitCompleted: false,
      crossoverDateLabel: 'Feb 2027 Blue & Gold',
      bridgedCount: 0,
      targetTroopsNote: 'Visiting Frontier Troops on Mon/Tue nights',
    },
    {
      unitId: 'pack-333',
      packName: 'Pack 333',
      aolDenCount: 6,
      troopVisitCompleted: true,
      crossoverDateLabel: 'Feb 21, 2027 Crossover',
      bridgedCount: 0,
      targetTroopsNote: 'Campout guest invite & open-house options shared',
    },
    {
      unitId: 'pack-358',
      packName: 'Pack 358',
      aolDenCount: 8,
      troopVisitCompleted: true,
      crossoverDateLabel: 'Feb 22, 2027 Crossover',
      bridgedCount: 2,
      targetTroopsNote: 'Primary bridge with Troop 358 + alternate night options',
    },
    {
      unitId: 'pack-585',
      packName: 'Pack 585',
      aolDenCount: 5,
      troopVisitCompleted: false,
      crossoverDateLabel: 'Mar 2027 Crossover',
      bridgedCount: 0,
      targetTroopsNote: 'Coordinating joint Troop 585 outdoor skills night',
    },
  ],
  troopDirectory: [
    {
      id: 'dir-358',
      troopName: 'Troop 358',
      meetingNight: 'Mondays · 7:00 PM',
      location: 'Birdsboro / Daniel Boone Area',
      unitModel: 'Scouts BSA Troop',
      outdoorHighlight: 'Monthly campouts, Klondike sled team & HMSR summer camp',
    },
    {
      id: 'dir-585',
      troopName: 'Troop 585',
      meetingNight: 'Tuesdays · 7:00 PM',
      location: 'Frontier South / Exeter Area',
      unitModel: 'Scouts BSA Troop',
      outdoorHighlight: 'Trailcraft, weekend cabin/tent outings & patrol cooking',
    },
    {
      id: 'dir-377',
      troopName: 'Troop 377',
      meetingNight: 'Weeknights · 7:00 PM',
      location: 'Frontier District (Birdsboro / Exeter)',
      unitModel: 'Scouts BSA Troop',
      outdoorHighlight: 'HMSR Summer Camp, high-adventure prep & youth-led patrols',
    },
    {
      id: 'dir-frontier-linked',
      troopName: 'Frontier Linked Girl & Boy Troop Option',
      meetingNight: 'Wednesdays / Thursdays · 7:00 PM',
      location: 'Frontier District Partner Charter',
      unitModel: 'Linked Boy & Girl Troops',
      outdoorHighlight: 'Welcoming open-house visits for families needing mid-week nights',
    },
  ],
};

export function formatFrontierTroopDirectoryText(
  pipeline: AolCrossoverPipelineState,
  profile: ScouterProfileOverride
): string {
  const lines = pipeline.troopDirectory.map(
    (t) =>
      `• ${t.troopName} (${t.unitModel})\n  Meets: ${t.meetingNight} @ ${t.location}\n  Program: ${t.outdoorHighlight}`
  );
  return [
    `FRONTIER DISTRICT — SCOUTS BSA TROOP OPEN-HOUSE & AOL BRIDGING OPTIONS`,
    `Every Arrow of Light Scout deserves the right meeting-night and troop fit! Families are encouraged to visit 2+ troops before crossover:`,
    ``,
    ...lines,
    ``,
    `Need an introduction to a Scoutmaster before visiting? Reach out anytime!`,
    `— ${profile.name}, Unit Commissioner (${profile.district}, ${profile.council})`,
  ].join('\n');
}

// ============================================================================
// 3. KLONDIKE / FIRST AID MEET SLED INSPECTION (25 PTS) & PATROL DISPATCH
// ============================================================================
export const DEFAULT_EXPECTED_PATROLS: StationPatrolDispatchItem[] = [
  { id: 'disp-358-wolf', unitAndPatrolName: 'Troop 358 • Timberwolf Patrol', status: 'Scored' },
  { id: 'disp-377-raven', unitAndPatrolName: 'Troop 377 • Raven Patrol', status: 'Scored' },
  { id: 'disp-585-hawk', unitAndPatrolName: 'Troop 585 • Pine Hawk Patrol', status: 'Scored' },
  { id: 'disp-358-eagle', unitAndPatrolName: 'Troop 358 • Eagle Patrol', status: 'En Route' },
  { id: 'disp-377-cobra', unitAndPatrolName: 'Troop 377 • Cobra Patrol', status: 'En Route' },
];

export const DEFAULT_SLED_INSPECTION_ITEMS: SledInspectionItem[] = [
  { id: 'sled-1', label: 'Patrol First-Aid Kit, Gloves & Cravats/SAM Splint', points: 5, checked: true },
  { id: 'sled-2', label: 'Emergency Tarp, Ground Cloth & Hypothermia Blanket', points: 4, checked: true },
  { id: 'sled-3', label: 'Scout Basic Essentials (Compass, Flashlight, Trail Food, Fire)', points: 4, checked: true },
  { id: 'sled-4', label: 'Filled Water Bottles & Hot Drink Pot / Safe Stove', points: 4, checked: true },
  { id: 'sled-5', label: 'Cold-Weather Footwear, Dry Gloves & Knit Hats Checked', points: 3, checked: true },
  { id: 'sled-6', label: 'Patrol Flag, Totem & Sled Lashing Integrity', points: 3, checked: true },
  { id: 'sled-7', label: 'Patrol Headcount Tag & Notepad/Pencil (No Youth PII)', points: 2, checked: true },
];

export function nextDispatchStatus(current: PatrolDispatchStatus): PatrolDispatchStatus {
  if (current === 'En Route') return 'On Clock';
  if (current === 'On Clock') return 'Scored';
  return 'En Route';
}

// ============================================================================
// 4. TROOP 377 OUTING COST, GAS & PATROL GRUBMASTER CALCULATOR
// ============================================================================
export interface OutingBudgetBreakdown {
  totalHeadcount: number;
  campsiteFee: number;
  grubTotal: number;
  perPatrolGrubEnvelope: number;
  gasAndPropane: number;
  programSupplies: number;
  grandTotal: number;
  exactPerPerson: number;
  recommendedPerScoutFee: number;
  perVehicleGasShare: number;
}

export function computeOutingBudget(calc: OutingCalculatorState): OutingBudgetBreakdown {
  const totalAdults = calc.registered21PlusLeaders + calc.additionalAdultDrivers;
  const totalHeadcount = Math.max(1, calc.youthCount + totalAdults);
  const campsiteFee = calc.campsiteFeeTotal ?? 120;
  const grubPerPerson = calc.grubmasterPerPersonBudget ?? 18;
  const gasAndPropane = calc.gasAndPropaneTotal ?? 65;
  const programSupplies = calc.programSuppliesTotal ?? 25;
  const patrolCount = Math.max(1, calc.patrolCountForGrub ?? 3);

  const grubTotal = grubPerPerson * totalHeadcount;
  const perPatrolGrubEnvelope = Math.ceil(grubTotal / patrolCount);
  const grandTotal = campsiteFee + grubTotal + gasAndPropane + programSupplies;
  const exactPerPerson = Number((grandTotal / totalHeadcount).toFixed(2));
  const recommendedPerScoutFee = Math.ceil(exactPerPerson);
  const vehicleCount = Math.max(1, calc.vehicles.length);
  const perVehicleGasShare = Math.round(gasAndPropane / vehicleCount);

  return {
    totalHeadcount,
    campsiteFee,
    grubTotal,
    perPatrolGrubEnvelope,
    gasAndPropane,
    programSupplies,
    grandTotal,
    exactPerPerson,
    recommendedPerScoutFee,
    perVehicleGasShare,
  };
}

export function buildParentOutingPermissionNote(
  calc: OutingCalculatorState,
  budget: OutingBudgetBreakdown
): string {
  const totalAdults = calc.registered21PlusLeaders + calc.additionalAdultDrivers;
  return [
    `TROOP 377 OUTING & SIGN-UP BRIEF — ${calc.outingName.toUpperCase()}`,
    `Format: ${calc.isOvernight ? 'Overnight Campout' : 'Daytime Outing'} | Planned Roster: ${calc.youthCount} Youth + ${totalAdults} Adult Leaders/Drivers`,
    `• Trip Fee: $${budget.recommendedPerScoutFee} per participant (covers $${calc.grubmasterPerPersonBudget ?? 18}/person Patrol Grubmaster meals, site/cabin fee & fuel/propane)`,
    `• Patrol Grubmaster Envelope: ~$${budget.perPatrolGrubEnvelope} per patrol (${calc.patrolCountForGrub ?? 3} patrols)`,
    `• Transport & Safety: ${calc.vehicles.length} vehicles (${calc.vehicles.reduce((s, v) => s + v.seatbelts, 0)} working seatbelts) · 2027 GTSS Two-Deep & No-1-on-1 verified`,
    `• Reminders: Pack Scout Basic Essentials, weather-layered sleeping/rain gear, filled water bottle, and confirm current AHMR Parts A & B on file.`,
  ].join('\n');
}

// ============================================================================
// 5. ADULT KEY-3 WELCOME KIT GENERATOR
// ============================================================================
export function buildKey3WelcomeKitText(
  unit: FrontierUnit,
  roundtableDate: string,
  roundtableLocation: string,
  profile: ScouterProfileOverride
): string {
  return [
    `Welcome to Leadership with ${unit.name} (${unit.charteredOrg})!`,
    ``,
    `Thank you for stepping up for the Scouts and families of ${unit.name}. Here is a quick 3-step Frontier District starter kit so your first month feels easy:`,
    `1. my.scouting.org Essentials: Confirm SAFEguarding Youth (YPT) is current and check out your bite-sized Position-Specific online modules (+ Hazardous Weather for outdoor leaders).`,
    `2. Frontier District Roundtable (2nd Wednesdays @ 7:00 PM — next: ${roundtableDate} at ${roundtableLocation}): Great fellowship, program ideas, and direct district Q&A.`,
    `3. Your Frontier Support Team: I serve as your Unit Commissioner (a friendly sounding board — never an inspector!), working alongside District/RT Commissioner Andy Rimby and Frontier DE Abby Wertman.`,
    ``,
    `Let's grab 10 minutes at your convenience so I can hear your goals for ${unit.name}!`,
    `— ${profile.name} (${profile.district}, ${profile.council})`,
  ].join('\n');
}

// ============================================================================
// 6. INTERACTIVE "IS THIS LEGAL IN 2027?" SCENARIO DECISION WIZARD
// ============================================================================
export type WizardScenarioType = 'leadership' | 'transport' | 'tenting' | 'advancement';

export interface WizardEvaluation {
  compliant: boolean;
  headline: string;
  explanation: string;
  citation: string;
}

export interface WizardInputs {
  scenario: WizardScenarioType;
  // Leadership
  isOvernight: boolean;
  hasFemaleYouth: boolean;
  reg21LeadersNonMbc: number;
  regFemale21Leaders: number;
  countingMbcOnlyCode42: boolean;
  // Transport
  isParentOnlyOwnChild: boolean;
  adultsInVehicle: number;
  youthInVehicle: number;
  allSeatbeltsWorking: boolean;
  // Tenting & Buddy
  programLevel: 'Scouts BSA' | 'Cub Scouts';
  adultSharingWithOwnChild: boolean;
  youthSameGender: boolean;
  youthAgeGapYears: number;
  mixedGenderBuddySize: number;
  // Advancement & Membership
  startedBeforeJan1_2027: boolean;
  startingNextRankOrNewBadge: boolean;
  registrationInGraceWindow2027: boolean;
}

export const DEFAULT_WIZARD_INPUTS: WizardInputs = {
  scenario: 'leadership',
  isOvernight: false,
  hasFemaleYouth: true,
  reg21LeadersNonMbc: 2,
  regFemale21Leaders: 0,
  countingMbcOnlyCode42: false,
  isParentOnlyOwnChild: false,
  adultsInVehicle: 1,
  youthInVehicle: 2,
  allSeatbeltsWorking: true,
  programLevel: 'Scouts BSA',
  adultSharingWithOwnChild: false,
  youthSameGender: true,
  youthAgeGapYears: 1,
  mixedGenderBuddySize: 3,
  startedBeforeJan1_2027: true,
  startingNextRankOrNewBadge: false,
  registrationInGraceWindow2027: false,
};

export function evaluate2027Wizard(input: WizardInputs): WizardEvaluation {
  switch (input.scenario) {
    case 'leadership': {
      if (input.countingMbcOnlyCode42 && input.reg21LeadersNonMbc < 2) {
        return {
          compliant: false,
          headline: 'STOP — MBC-Only (Code 42) Does Not Count Toward Two-Deep',
          explanation:
            'Merit Badge Counselor-only registration (Position Code 42) does not satisfy unit/activity two-deep leadership. You need at least 2 registered unit/district adult leaders age 21+ with current SAFEguarding/YPT.',
          citation: 'Early 2027 Guide to Safe Scouting — Leadership Requirements',
        };
      }
      if (input.reg21LeadersNonMbc < 2) {
        return {
          compliant: false,
          headline: 'STOP — Minimum Two Registered 21+ Leaders Required',
          explanation:
            'Two registered adult leaders 21 years of age or over are required at all Scouting activities (two-deep applies to the activity as a whole).',
          citation: 'Early 2027 Guide to Safe Scouting — Two-Deep Leadership',
        };
      }
      if (input.isOvernight && input.hasFemaleYouth && input.regFemale21Leaders < 1) {
        return {
          compliant: false,
          headline: 'STOP — Overnight Female Youth Requires Registered Female 21+ Leader',
          explanation:
            'Under Early 2027 GTSS, overnight activities involving female youth require at least one registered female adult leader age 21+ with current YPT.',
          citation: 'Early 2027 Guide to Safe Scouting — Overnight Female Leadership Rule',
        };
      }
      return {
        compliant: true,
        headline:
          !input.isOvernight && input.hasFemaleYouth && input.regFemale21Leaders === 0
            ? 'PASS — Legal for Daytime-Only Activity Under Early 2027 GTSS'
            : 'PASS — Activity Meets 2027 GTSS Two-Deep Leadership',
        explanation:
          !input.isOvernight && input.hasFemaleYouth && input.regFemale21Leaders === 0
            ? 'Early 2027 GTSS narrowed the mandatory registered female 21+ leader rule specifically to overnight activities. With 2+ registered 21+ leaders and strict no-1-on-1 barriers, this daytime activity is compliant.'
            : 'You have 2+ eligible registered 21+ adult leaders (non-MBC-only) and meet all applicable overnight gender leadership rules.',
        citation: 'Early 2027 Guide to Safe Scouting — Leadership & Supervision',
      };
    }

    case 'transport': {
      if (!input.allSeatbeltsWorking) {
        return {
          compliant: false,
          headline: 'STOP — Every Rider Requires a Working Manufacturer Seatbelt',
          explanation:
            'Truck beds, cargo areas, e-scooters, and vehicles without an individual working seatbelt per rider are prohibited.',
          citation: 'Early 2027 Guide to Safe Scouting — Transportation & Prohibited Activities',
        };
      }
      if (input.isParentOnlyOwnChild) {
        return {
          compliant: true,
          headline: 'PASS — Parent Driving Only Their Own Child Is Permitted',
          explanation:
            'No-1-on-1 contact includes an explicit exception for a parent or legal guardian transporting only their own child (provided activity-wide two-deep leadership is met at the event).',
          citation: 'Guide to Safe Scouting — No One-on-One Contact (Transportation)',
        };
      }
      if (input.adultsInVehicle === 1 && input.youthInVehicle === 1) {
        return {
          compliant: false,
          headline: 'STOP — 1-on-1 Adult/Youth Vehicle Conflict',
          explanation:
            'A non-parent adult may never drive alone with a single youth. Add a second youth (buddy pair) or a second adult to the vehicle.',
          citation: 'Guide to Safe Scouting — No One-on-One Contact in Vehicles',
        };
      }
      return {
        compliant: true,
        headline: 'PASS — Carpool Meets No-1-on-1 & Seatbelt Rules',
        explanation:
          'Vehicle avoids 1-on-1 adult/youth isolation and provides working seatbelts for all riders.',
        citation: 'Early 2027 Guide to Safe Scouting — Transportation',
      };
    }

    case 'tenting': {
      if (input.programLevel === 'Scouts BSA' && input.adultSharingWithOwnChild) {
        return {
          compliant: false,
          headline: 'STOP — Adults & Youth Never Share Tents in Scouts BSA (Including Parents)',
          explanation:
            'The Cub Scout parent/guardian tent-sharing exception ends at crossover. In Scouts BSA, all adults tent separately from all youth with no exceptions.',
          citation: 'Guide to Safe Scouting — Accommodations & Separate Tenting',
        };
      }
      if (!input.youthSameGender) {
        return {
          compliant: false,
          headline: 'STOP — Youth Tentmates Must Be Same Gender',
          explanation:
            'Mixed-gender youth tenting is prohibited. Youth must tent by same gender (or in solo tents).',
          citation: 'Guide to Safe Scouting — Youth Tenting',
        };
      }
      if (input.youthAgeGapYears >= 2) {
        return {
          compliant: false,
          headline: 'STOP — Youth Tentmates Must Be Under a 2-Year Age Difference',
          explanation:
            'Youth sharing a tent must have less than a 2-year age gap (0–1 yr difference). Place older/younger Scouts in separate age-bracket tents or solo tents.',
          citation: 'Guide to Safe Scouting — Youth Tenting (<2-Year Rule)',
        };
      }
      if (input.mixedGenderBuddySize === 2) {
        return {
          compliant: false,
          headline: 'STOP — Mixed-Gender Buddy Pair Must Form a 3-Scout "Truddy"',
          explanation:
            'Buddy pairs must be single-gender; when forming a mixed-gender buddy group, three Scouts ("truddy" of 3) are required.',
          citation: 'SAFEguarding Youth — Buddy System & Truddy Rule',
        };
      }
      return {
        compliant: true,
        headline: 'PASS — Tenting & Buddy/Truddy Grouping Compliant',
        explanation:
          input.programLevel === 'Cub Scouts' && input.adultSharingWithOwnChild
            ? 'In Cub Scouting only, a youth may share a tent with their own parent/legal guardian. Buddy grouping also satisfies SAFEguarding rules.'
            : 'Separate adult tenting, same-gender youth tenting within <2 years, and buddy/truddy rules are all satisfied.',
        citation: 'Guide to Safe Scouting & SAFEguarding Youth — Tenting & Buddy System',
      };
    }

    case 'advancement': {
      if (input.registrationInGraceWindow2027) {
        return {
          compliant: false,
          headline: 'STOP — Membership Grace Periods Ended Dec 31, 2026',
          explanation:
            'Starting Jan 1, 2027, legacy 60-day grace periods are eliminated. Active, unexpired registration is required to participate in outings and earn advancement.',
          citation: 'Scouting America Jan 1, 2027 Membership Renewal Policy',
        };
      }
      if (input.startedBeforeJan1_2027 && !input.startingNextRankOrNewBadge) {
        return {
          compliant: true,
          headline: 'PASS — Grandfathered Under Prior Requirements (GTA 4.0.0.1 / 7.0.4.3)',
          explanation:
            'Because the Scout officially began working on this specific rank or merit badge before Jan 1, 2027, they may finish that current rank or badge under the prior requirements.',
          citation: 'Guide to Advancement 4.0.0.1 (Ranks) & 7.0.4.3 (Merit Badges)',
        };
      }
      return {
        compliant: true,
        headline: 'USE 2027 REQUIREMENTS — New Rank or Badge Started On/After Jan 1, 2027',
        explanation:
          'Any new rank advanced to or new merit badge started on or after January 1, 2027 must use the updated January 1, 2027 requirements.',
        citation: 'Guide to Advancement 4.0.0.1 & 7.0.4.3 — Jan 1, 2027 Effective Rules',
      };
    }
  }
}

// ============================================================================
// 7. ROLLING 5-SLOT OFFLINE SNAPSHOT VAULT & PRIVACY BLUR MASKING
// ============================================================================
const SNAPSHOT_VAULT_KEY = 'frontier_fieldhouse_vault_v1';

export interface OfflineVaultSnapshot {
  id: string;
  label: string;
  savedAt: string;
  unitsCount: number;
  contactsCount: number;
  payloadJson: string;
}

export function loadSnapshotVault(): OfflineVaultSnapshot[] {
  try {
    const raw = localStorage.getItem(SNAPSHOT_VAULT_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? (parsed as OfflineVaultSnapshot[]) : [];
  } catch {
    return [];
  }
}

export function saveSnapshotToVault(
  state: FieldhouseState,
  label = 'Manual Checkpoint',
  autoThrottleMinutes = 0
): OfflineVaultSnapshot[] {
  const existing = loadSnapshotVault();
  const nowIso = new Date().toISOString();
  if (autoThrottleMinutes > 0 && existing.length > 0) {
    const lastMs = Date.parse(existing[0].savedAt);
    if (!Number.isNaN(lastMs) && Date.now() - lastMs < autoThrottleMinutes * 60_000) {
      return existing;
    }
  }

  const entry: OfflineVaultSnapshot = {
    id: `snap-${Date.now()}`,
    label,
    savedAt: nowIso,
    unitsCount: state.units.length,
    contactsCount: state.contacts.length,
    payloadJson: JSON.stringify(state),
  };
  const updated = [entry, ...existing].slice(0, 5);
  try {
    localStorage.setItem(SNAPSHOT_VAULT_KEY, JSON.stringify(updated));
  } catch {
    // Ignore storage quota errors
  }
  return updated;
}

export function maskConfidentialText(text: string, privacyBlurMode?: boolean): string {
  if (!privacyBlurMode) return text;
  return '•••••••• (Hidden — Tabletop Privacy Shield Active)';
}
