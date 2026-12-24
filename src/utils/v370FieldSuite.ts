import {
  DistrictActivityCard,
  DistrictMilestone,
  FieldOpsV370State,
  FrontierUnit,
  FundraiserShiftSlot,
  FundraiserShiftStatus,
  StationJudgeState,
  TabId,
  UnitContactEntry,
  UnitCutoverChecks,
  WinterDriverManifestRow,
} from '../types';
import { computeOverallDistrictStandings } from './workspaceMergeAndClean';

export interface PinnableToolMeta {
  id: string;
  title: string;
  tab: TabId;
  badge: string;
}

export const PINNABLE_V370_TOOLS: PinnableToolMeta[] = [
  {
    id: 'v410-frontier-44-directory',
    title: 'Frontier 44-Unit Roll-Call',
    tab: 'roundtable',
    badge: 'v4.1 44 Units',
  },
  {
    id: 'v410-hybrid-rt-producer',
    title: 'Hybrid FB Live & Spotlight',
    tab: 'roundtable',
    badge: 'v4.1 Oley RT',
  },
  {
    id: 'v410-troop377-crossover-kit',
    title: 'Troop 377F Crossover Kit',
    tab: 'troop377',
    badge: 'v4.1 Jan 31',
  },
  {
    id: 'v400-usp-builder',
    title: 'Unit Service Plan Builder',
    tab: 'units',
    badge: 'v4.0 USP',
  },
  {
    id: 'v400-mayor-race-control',
    title: 'Mayor HQ Race & Certificates',
    tab: 'roundtable',
    badge: 'v4.0 HQ',
  },
  {
    id: 'v400-outing-autopilot',
    title: 'Outing 0–100% Autopilot',
    tab: 'troop377',
    badge: 'v4.0 Go/No-Go',
  },
  {
    id: 'v400-policy-referee',
    title: '2027 Tenting & GTA Referee',
    tab: 'policy2027',
    badge: 'v4.0 Cite',
  },
  {
    id: 'v390-voice-debrief',
    title: 'Voice Debrief Logger',
    tab: 'units',
    badge: '15s Mic',
  },
  {
    id: 'v390-hmsr-map',
    title: 'HMSR Offline Station Map',
    tab: 'roundtable',
    badge: 'Zero Signal',
  },
  {
    id: 'v390-ecosystem-bridge',
    title: 'Activities & Command Bridge',
    tab: 'roundtable',
    badge: '3 Apps',
  },
  {
    id: 'v380-dreambeans-deck',
    title: 'Morning Beans & Dreambeans',
    tab: 'units',
    badge: '3 Beans',
  },
  {
    id: 'v370-cutover',
    title: 'Jan 1, 2027 Cutover Triage',
    tab: 'units',
    badge: '6 Units',
  },
  {
    id: 'v370-pacing-2027',
    title: '2027 Annual Service Plan Grid',
    tab: 'units',
    badge: 'Jan–Dec',
  },
  {
    id: 'v370-frontier-venues',
    title: 'Verified Frontier 2027 Venues',
    tab: 'roundtable',
    badge: 'HMC 528',
  },
  {
    id: 'v370-klondike-ops',
    title: 'Klondike Wind-Chill & Mayor CSV',
    tab: 'roundtable',
    badge: 'Jan 16',
  },
  {
    id: 'v370-feb8-shifts',
    title: 'Feb 8 Delivery Crew & Shift Board',
    tab: 'troop377',
    badge: 'Troop 377',
  },
  {
    id: 'v370-okpik-manifest',
    title: 'OKPIK Cold Camp & Driver Manifest',
    tab: 'troop377',
    badge: 'Winter',
  },
];

export const DEFAULT_UNIT_CUTOVER_CHECKS: UnitCutoverChecks = {
  graceRosterCleared: false,
  key3YptVerified: false,
  gtss2027Shared: false,
  gtaGrandfatheringBriefed: false,
};

export const DEFAULT_PLANNED_VISIT_MONTHS_2027: Record<string, number[]> = {
  'pack-307': [1, 3, 5, 9, 11],
  'pack-333': [1, 3, 5, 9, 11],
  'pack-358': [1, 2, 4, 9, 11],
  'troop-358': [1, 2, 4, 9, 11],
  'pack-585': [1, 2, 5, 10, 12],
  'troop-585': [1, 2, 5, 10, 12],
};

export const DEFAULT_FEB8_FUNDRAISER_SHIFTS: FundraiserShiftSlot[] = [
  {
    id: 'sh-unload',
    windowLabel: '06:30 – 07:15 AM',
    stationTitle: 'Truck Unload & Master Case Count',
    leadCollaborator: 'Chad Geist',
    status: 'Assigned',
    notes: 'Verify Krispy Kreme master dozens & Giving Bean case count before breaking pallets',
  },
  {
    id: 'sh-sort',
    windowLabel: '07:15 – 08:15 AM',
    stationTitle: 'Patrol Table Pairing (Donuts + Coffee)',
    leadCollaborator: 'Lauren Brensinger',
    status: 'Assigned',
    notes: 'Stage labeled family stacks alphabetically with two-deep adult floor coverage',
  },
  {
    id: 'sh-curb',
    windowLabel: '08:15 – 10:30 AM',
    stationTitle: 'Family Curbside Check-Out & Sign-Off',
    leadCollaborator: 'Ryan Parsons',
    status: 'Assigned',
    notes: 'Scout-in-uniform runners in buddy pairs; initial master pickup sheet',
  },
  {
    id: 'sh-pos',
    windowLabel: '08:15 – 11:00 AM',
    stationTitle: 'Walk-Up Extra-Box POS & Treasurer Audit',
    leadCollaborator: 'Caryn',
    status: 'Assigned',
    notes: 'Track extra dozens/bags & dual-adult cash box sign-off with Jenna Savitsky',
  },
];

export interface OkpikCheckDefinition {
  id: string;
  code: string;
  label: string;
  detail: string;
}

export const OKPIK_WINTER_CHECKLIST_ITEMS: OkpikCheckDefinition[] = [
  {
    id: 'okpik-clean-dry',
    code: 'C.O.L.D.',
    label: 'Zero-Cotton Base & Sleep Clothes Verified',
    detail: 'Dedicated dry synthetic/merino sleep base layer & wool socks sealed in dry bag.',
  },
  {
    id: 'okpik-pad',
    code: 'SLEEP R-3.5+',
    label: 'Insulated Closed-Cell + Air Pad (Combined R ≥ 3.5)',
    detail: 'Prevents ground conduction heat loss in sub-freezing PA cabin/tent conditions.',
  },
  {
    id: 'okpik-stoves',
    code: 'FUEL & CO',
    label: 'Cold-Rated Stoves Outdoors Only (Zero Tent Flames)',
    detail: 'Liquid white-gas or inverted-canister stoves tested; zero heaters/flames inside sleeping tents.',
  },
  {
    id: 'okpik-hydration',
    code: 'HYDRATION',
    label: 'Insulated Wide-Mouth Water Bottles & Hot Broth Plan',
    detail: 'Store bottles upside-down so threads do not freeze; warm drink check before Taps.',
  },
  {
    id: 'okpik-tenting',
    code: '2027 GTSS',
    label: 'Separate Adult Tenting & <2-Year Youth Tent Pairs',
    detail: 'Adults tent separately from youth (including parents); female 21+ leader present if female youth camp overnight.',
  },
  {
    id: 'okpik-buddy',
    code: 'BUDDY / TRUDDY',
    label: '30-Min Frostnip & Extremity Buddy Checks Briefed',
    detail: 'Same-gender buddy pairs (or mixed-gender truddy of 3) watch nose, cheeks, fingers, and toes.',
  },
];

export const DEFAULT_FIELD_OPS_V370: FieldOpsV370State = {
  viewDensity: 'full',
  pinnedCardIds: ['v370-cutover', 'v370-klondike-ops'],
  collapsedCardIds: [],
  cutoverChecksByUnit: {},
  plannedVisitMonths2027: DEFAULT_PLANNED_VISIT_MONTHS_2027,
  klondikeTempF: 26,
  klondikeWindMph: 14,
  klondikeWarmupMinutes: 30,
  fundraiserShifts: DEFAULT_FEB8_FUNDRAISER_SHIFTS,
  okpikCheckedIds: {},
  driverManifest: [],
};

export function resolveFieldOpsV370(v?: FieldOpsV370State): FieldOpsV370State {
  if (!v) return DEFAULT_FIELD_OPS_V370;
  return {
    viewDensity: v.viewDensity === 'compact' ? 'compact' : 'full',
    pinnedCardIds: Array.isArray(v.pinnedCardIds)
      ? v.pinnedCardIds
      : DEFAULT_FIELD_OPS_V370.pinnedCardIds,
    collapsedCardIds: Array.isArray(v.collapsedCardIds) ? v.collapsedCardIds : [],
    cutoverChecksByUnit: v.cutoverChecksByUnit || {},
    plannedVisitMonths2027: {
      ...DEFAULT_PLANNED_VISIT_MONTHS_2027,
      ...(v.plannedVisitMonths2027 || {}),
    },
    klondikeTempF: typeof v.klondikeTempF === 'number' ? v.klondikeTempF : 26,
    klondikeWindMph: typeof v.klondikeWindMph === 'number' ? v.klondikeWindMph : 14,
    klondikeWarmupMinutes:
      typeof v.klondikeWarmupMinutes === 'number' ? v.klondikeWarmupMinutes : 30,
    fundraiserShifts:
      Array.isArray(v.fundraiserShifts) && v.fundraiserShifts.length > 0
        ? v.fundraiserShifts
        : DEFAULT_FEB8_FUNDRAISER_SHIFTS,
    okpikCheckedIds: v.okpikCheckedIds || {},
    driverManifest: Array.isArray(v.driverManifest) ? v.driverManifest : [],
  };
}

export function toggleIdInList(list: string[], id: string): string[] {
  return list.includes(id) ? list.filter((item) => item !== id) : [...list, id];
}

// ============================================================================
// 1. JAN 1, 2027 CUTOVER READINESS & DEC 31 GRACE-PERIOD FINAL TRIAGE
// ============================================================================

export function getUnitCutoverChecks(
  v370: FieldOpsV370State,
  unitId: string
): UnitCutoverChecks {
  return {
    ...DEFAULT_UNIT_CUTOVER_CHECKS,
    ...(v370.cutoverChecksByUnit[unitId] || {}),
  };
}

export function countUnitCutoverCompleted(checks: UnitCutoverChecks): number {
  return [
    checks.graceRosterCleared,
    checks.key3YptVerified,
    checks.gtss2027Shared,
    checks.gtaGrandfatheringBriefed,
  ].filter(Boolean).length;
}

export function computePortfolioCutoverProgress(
  units: FrontierUnit[],
  v370: FieldOpsV370State
): { completedSteps: number; totalSteps: number; unitsFullyReady: number } {
  let completedSteps = 0;
  let unitsFullyReady = 0;
  for (const u of units) {
    const c = countUnitCutoverCompleted(getUnitCutoverChecks(v370, u.id));
    completedSteps += c;
    if (c === 4) unitsFullyReady += 1;
  }
  return {
    completedSteps,
    totalSteps: Math.max(1, units.length * 4),
    unitsFullyReady,
  };
}

export function buildKey3CutoverCheckInText(
  unit: FrontierUnit,
  commissionerName = 'Chad Geist'
): string {
  const leadNames = unit.leaders
    .map((l) => l.name.trim())
    .filter(Boolean)
    .slice(0, 3);
  const greeting =
    leadNames.length > 0 ? `Hi ${leadNames.join(', ')} —` : `Hi ${unit.name} Key 3 Team —`;

  const programLine =
    unit.unitType === 'Troop'
      ? '• Jan 1 Advancement (GTA 7.0.4.3): Scouts already underway on a rank or badge before Jan 1 may finish under current requirements; new starts on/after Jan 1 use the 2027 requirements.'
      : '• AOL & Spring Bridging: Let me know if your Arrow of Light families need any Frontier troop visit connections or winter renewal sync support.';

  return [
    `${greeting}`,
    `Quick friendly year-end check-in for ${unit.name} ahead of the January 1, 2027 Scouting America updates:`,
    `• Dec 31 Grace Sunset: Legacy 60-day registration grace periods end Dec 31, 2026 — everyone attending January meetings/outings needs active paid registration & current SAFEguarding/YPT on my.scouting.`,
    `• Early 2027 GTSS: Two-deep 21+ leadership applies activity-wide (MBC-only Code 42 doesn't count), registered female 21+ leadership is required specifically for overnight female youth activities, and e-scooters join e-bikes on the prohibited list.`,
    programLine,
    ``,
    `How is ${unit.name}'s roster looking for January? Happy to help flag any council sync items with Andy Rimby or Abby Wertman!`,
    `— ${commissionerName}, Frontier District Unit Commissioner`,
  ].join('\n');
}

// ============================================================================
// 2. VERIFIED JAN–JUN 2027 FRONTIER DISTRICT OFFICIAL VENUES (HMC BLACK PUG 528)
// ============================================================================

export interface VerifiedFrontierVenueListing {
  id: string;
  title: string;
  nextDateIso: string;
  scheduleSummary: string;
  venueName: string;
  fullAddress: string;
  category: DistrictMilestone['category'];
  blackPugStatus: 'Verified Live on HMC 528' | 'Series Stops After Jan 13 — Confirm w/ DE';
  notes: string;
}

export const VERIFIED_FRONTIER_2027_DIRECTORY: VerifiedFrontierVenueListing[] = [
  {
    id: 'fr-2027-committee-jan',
    title: 'Frontier District Committee Meeting',
    nextDateIso: '2027-01-06',
    scheduleSummary: '1st Wednesday · 7:00 PM – 8:30 PM',
    venueName: 'Pennside Presbyterian Church',
    fullAddress: '253 N 25th St, Reading, PA 19606',
    category: 'Commissioner',
    blackPugStatus: 'Series Stops After Jan 13 — Confirm w/ DE',
    notes: 'Hosted by Frontier District (FR) on HMC Black Pug (calendarID 602247). Feb–Jun recurring dates not yet posted on scoutingevent.com/528.',
  },
  {
    id: 'fr-2027-membership-series',
    title: 'Frontier District Membership Meeting',
    nextDateIso: '2027-01-07',
    scheduleSummary: '1st Thursday (Jan 7, Feb 4, Mar 4, Apr 1, May 6, Jun 3) · 7:00 PM',
    venueName: 'Zoom Remote Session (Brennan Malenovitch)',
    fullAddress: 'Hawk Mountain Council Zoom Link',
    category: 'Commissioner',
    blackPugStatus: 'Verified Live on HMC 528',
    notes: 'All Jan–Jun 2027 1st Thursday sessions live on scoutingevent.com/528; Zoom link emailed prior to meeting.',
  },
  {
    id: 'fr-2027-activities-jan',
    title: 'Frontier Activities Committee Meeting',
    nextDateIso: '2027-01-12',
    scheduleSummary: '2nd Tuesday · 7:00 PM – 8:30 PM',
    venueName: 'Grand Central Taproom',
    fullAddress: '204 E Main St, Fleetwood, PA 19522',
    category: 'Roundtable',
    blackPugStatus: 'Verified Live on HMC 528',
    notes: 'Final station, sled inspection, and volunteer check before Jan 16 HMSR Klondike Derby.',
  },
  {
    id: 'fr-2027-rt-jan',
    title: 'Frontier Commissioners (6:15 PM) & Roundtable (7:00 PM)',
    nextDateIso: '2027-01-13',
    scheduleSummary: '2nd Wednesday · 6:15 PM Commissioners / 7:00 PM Roundtable',
    venueName: 'Christ Lutheran Church',
    fullAddress: '325 Covered Bridge Rd, Oley, PA 19547',
    category: 'Roundtable',
    blackPugStatus: 'Series Stops After Jan 13 — Confirm w/ DE',
    notes: 'Default Fieldhouse RT venue (40.3621, -75.7457). Ask Andy Rimby & Abby Wertman to extend Feb 10 – Jun 9 Black Pug listings.',
  },
  {
    id: 'fr-2027-klondike-hmsr',
    title: '2027 HMSR Scouts BSA Klondike Derby',
    nextDateIso: '2027-01-16',
    scheduleSummary: 'Saturday, Jan 16, 2027 · All-Day Winter Trail Derby',
    venueName: 'Hawk Mountain Scout Reservation (HMSR)',
    fullAddress: '402 Blue Mountain Rd, Schuylkill Haven, PA 17972',
    category: 'Roundtable',
    blackPugStatus: 'Verified Live on HMC 528',
    notes: 'Official HMC event 528-123486 at HMSR North & Parade Trail stations.',
  },
];

export function toMilestoneFromVerifiedListing(
  listing: VerifiedFrontierVenueListing
): DistrictMilestone {
  return {
    id: `ms-verified-${listing.id}`,
    title: listing.title,
    date: listing.nextDateIso,
    category: listing.category,
    isFrontier: true,
    location: `${listing.venueName}, ${listing.fullAddress}`,
  };
}

export function toActivityCardFromVerifiedListing(
  listing: VerifiedFrontierVenueListing
): DistrictActivityCard {
  return {
    id: `act-verified-${listing.id}-${Date.now()}`,
    title: listing.title,
    dateLabel: `${listing.nextDateIso} • ${listing.scheduleSummary}`,
    stage: 'Planning',
    isFrontier: true,
    volunteerLeads: 'Chad Geist, Andy Rimby, Abby Wertman',
    gearBins: 'Frontier District Table & Sign-In Kit',
    facilityNotes: `${listing.venueName} — ${listing.fullAddress}`,
    patrolCount: 0,
    retrospectiveNotes: listing.notes,
    checklist: [
      {
        id: `chk-${Date.now()}-1`,
        label: `Confirm ${listing.venueName} room/table setup`,
        completed: false,
      },
      {
        id: `chk-${Date.now()}-2`,
        label: 'Share Frontier announcement blurb with unit Key-3 leaders',
        completed: false,
      },
    ],
  };
}

export function buildAndyAbbyCalendarSyncNote(): string {
  return [
    'Hi Andy & Abby —',
    'Quick note from checking the Hawk Mountain Council calendar (scoutingevent.com/528) for Frontier District:',
    '• Jan 6 District Committee (Pennside Presbyterian), Jan 12 Activities (Grand Central Taproom, Fleetwood), Jan 13 Commissioners 6:15 PM + Roundtable 7:00 PM (Christ Lutheran Church, Oley), and Jan 16 HMSR Klondike Derby are all live.',
    '• Heads-up: The recurring Black Pug calendar series for Frontier Roundtable, Commissioners Meeting, and District Committee currently stop after Jan 13, 2027 (only Membership Meetings are posted Feb–Jun).',
    'Can council extend the 2nd Wednesday Roundtable/Commissioners series (Feb 10, Mar 10, Apr 14, May 12, Jun 9) at Christ Lutheran Church in Oley so unit calendars pick them up?',
    '— Chad',
  ].join('\n');
}

// ============================================================================
// 3. KLONDIKE DERBY WINTER FIELD-OPS PACK (NWS WIND-CHILL & MAYOR CSV/PRINT)
// ============================================================================

export type ColdRiskTier = 'safe' | 'caution' | 'warning' | 'extreme';

export interface ColdExposureAssessment {
  windChillF: number;
  tier: ColdRiskTier;
  badgeLabel: string;
  recommendedRotationMinutes: number;
  guidance: string;
}

/**
 * Official National Weather Service (NWS) Wind Chill Index (°F).
 * Valid for T <= 50°F and V >= 3 mph; returns ambient tempF otherwise.
 */
export function computeNwsWindChill(tempF: number, windMph: number): number {
  if (tempF > 50 || windMph < 3) {
    return Math.round(tempF);
  }
  const vPow = Math.pow(windMph, 0.16);
  const wc = 35.74 + 0.6215 * tempF - 35.75 * vPow + 0.4275 * tempF * vPow;
  return Math.round(wc);
}

export function evaluateColdExposureProtocol(
  tempF: number,
  windMph: number
): ColdExposureAssessment {
  const windChillF = computeNwsWindChill(tempF, windMph);
  if (windChillF >= 25) {
    return {
      windChillF,
      tier: 'safe',
      badgeLabel: 'Green · Normal Winter Trail Ops',
      recommendedRotationMinutes: 45,
      guidance:
        'Standard winter layers, dry gloves, and regular hydration stops between Klondike stations.',
    };
  }
  if (windChillF >= 10) {
    return {
      windChillF,
      tier: 'caution',
      badgeLabel: 'Amber · Layer & Wet-Glove Check',
      recommendedRotationMinutes: 30,
      guidance:
        'Enforce hat/balaclava + dry spare mittens check at every station; rotate station judges out of wind every 30 min.',
    };
  }
  if (windChillF >= -5) {
    return {
      windChillF,
      tier: 'warning',
      badgeLabel: 'Orange · Mandatory 20-Min Warming Rotation',
      recommendedRotationMinutes: 20,
      guidance:
        'Active hypothermia/frostnip watch: 20-min max static exposure, mandatory hot broth/warming tent check, buddy face/ear checks.',
    };
  }
  return {
    windChillF,
    tier: 'extreme',
    badgeLabel: 'Red · Frostbite Hold / Move Stations Indoors',
    recommendedRotationMinutes: 10,
    guidance:
      'High frostbite risk on exposed skin: suspend exposed ridge travel and relocate patrol scenarios to heated lodges/pavilions.',
  };
}

export function buildMultiStationMayorCsv(stationJudge: StationJudgeState): string {
  const standings = computeOverallDistrictStandings(stationJudge);
  const sledMax = (stationJudge.sledInspectionItems || []).reduce((s, i) => s + i.points, 0);
  const sledEarned = (stationJudge.sledInspectionItems || [])
    .filter((i) => i.checked)
    .reduce((s, i) => s + i.points, 0);

  const header =
    'Overall_Rank,Unit_And_Patrol,Stations_Completed,Total_Points,Avg_Per_Station,Scout_Spirit_Pts,Patrol_Method_Pts,Active_Sled_Inspection';
  const rows = standings.map((row, idx) => {
    const safePatrol = `"${row.unitAndPatrolName.replace(/"/g, '""')}"`;
    return `${idx + 1},${safePatrol},${row.stationsCompleted},${row.totalPoints},${row.averagePerStation},${row.spiritPoints},${row.patrolMethodPoints},"${sledEarned}/${sledMax}"`;
  });
  return [header, ...rows].join('\n');
}

export function buildMultiStationMayorPrintableText(
  stationJudge: StationJudgeState
): string {
  const standings = computeOverallDistrictStandings(stationJudge);
  const stationCount = 1 + Object.keys(stationJudge.multiStationScores || {}).length;
  const sledItems = stationJudge.sledInspectionItems || [];
  const sledMax = sledItems.reduce((s, i) => s + i.points, 0);
  const sledEarned = sledItems.filter((i) => i.checked).reduce((s, i) => s + i.points, 0);

  const lines = standings.map(
    (s, idx) =>
      `#${idx + 1} ${s.unitAndPatrolName} — ${s.totalPoints} pts across ${s.stationsCompleted} station(s) (Avg ${s.averagePerStation}/100 | Spirit ${s.spiritPoints} | Patrol Method ${s.patrolMethodPoints})`
  );

  return [
    `FRONTIER DISTRICT KLONDIKE DERBY — MAYOR OVERALL STANDINGS`,
    `Generated: ${new Date().toISOString().slice(0, 10)} | Stations Aggregated: ${stationCount}`,
    `Active Sled Gear Checklist Template: ${sledEarned}/${sledMax} pts checked`,
    `----------------------------------------------------------------`,
    ...(lines.length > 0
      ? lines
      : ['No patrol station scores logged yet — score patrols or scan station QR sheets.']),
  ].join('\n');
}

// ============================================================================
// 4. 2027 COMMISSIONER ANNUAL SERVICE PLAN & ARROWHEAD PACING GRID
// ============================================================================

export const MONTH_SHORT_LABELS = [
  'Jan',
  'Feb',
  'Mar',
  'Apr',
  'May',
  'Jun',
  'Jul',
  'Aug',
  'Sep',
  'Oct',
  'Nov',
  'Dec',
] as const;

export interface UnitAnnualPacingRow {
  unitId: string;
  unitName: string;
  pairedGroup?: '358' | '585';
  loggedByMonth: Record<number, number>; // 1..12 -> count in 2027
  plannedMonths: number[];
  totalLogged2027: number;
  totalPlannedRemaining: number;
  targetContacts: number;
}

export function compute2027AnnualServiceGrid(
  units: FrontierUnit[],
  contacts: UnitContactEntry[],
  plannedVisitMonths2027: Record<string, number[]>
): {
  rows: UnitAnnualPacingRow[];
  totalLogged2027: number;
  unitsOnTrackFor5Plus: number;
  pairedVisitsLogged2027: number;
} {
  const pairedDateGroups = new Set<string>();
  const seenUnitDates = new Map<string, Set<string>>();

  for (const c of contacts) {
    if (!c.contactDate.startsWith('2027-')) continue;
    const u = units.find((unit) => unit.id === c.unitId);
    if (u?.pairedGroup) {
      const key = `${u.pairedGroup}:${c.contactDate}`;
      const existingSet = seenUnitDates.get(key) || new Set<string>();
      existingSet.add(u.id);
      seenUnitDates.set(key, existingSet);
      if (existingSet.size >= 2) {
        pairedDateGroups.add(key);
      }
    }
  }

  let totalLogged2027 = 0;
  let unitsOnTrackFor5Plus = 0;

  const rows: UnitAnnualPacingRow[] = units.map((u) => {
    const loggedByMonth: Record<number, number> = {};
    for (let m = 1; m <= 12; m += 1) loggedByMonth[m] = 0;

    let unitTotal2027 = 0;
    for (const c of contacts) {
      if (c.unitId !== u.id || !c.contactDate.startsWith('2027-')) continue;
      const monthNum = Number(c.contactDate.slice(5, 7));
      if (monthNum >= 1 && monthNum <= 12) {
        loggedByMonth[monthNum] = (loggedByMonth[monthNum] || 0) + 1;
        unitTotal2027 += 1;
      }
    }

    const plannedMonths = (plannedVisitMonths2027[u.id] || []).filter(
      (m) => m >= 1 && m <= 12
    );
    const remainingPlanned = plannedMonths.filter((m) => (loggedByMonth[m] || 0) === 0).length;
    const target = u.annualTargetContacts || 5;
    if (unitTotal2027 + remainingPlanned >= target) {
      unitsOnTrackFor5Plus += 1;
    }
    totalLogged2027 += unitTotal2027;

    return {
      unitId: u.id,
      unitName: u.name,
      pairedGroup: u.pairedGroup,
      loggedByMonth,
      plannedMonths,
      totalLogged2027: unitTotal2027,
      totalPlannedRemaining: remainingPlanned,
      targetContacts: target,
    };
  });

  return {
    rows,
    totalLogged2027,
    unitsOnTrackFor5Plus,
    pairedVisitsLogged2027: pairedDateGroups.size,
  };
}

export function build2027ServicePlanSummaryText(
  units: FrontierUnit[],
  contacts: UnitContactEntry[],
  plannedVisitMonths2027: Record<string, number[]>
): string {
  const grid = compute2027AnnualServiceGrid(units, contacts, plannedVisitMonths2027);
  const lines = grid.rows.map((r) => {
    const monthLabels = r.plannedMonths.map((m) => MONTH_SHORT_LABELS[m - 1]).join(', ');
    return `• ${r.unitName}: ${r.totalLogged2027}/${r.targetContacts} logged in 2027 | Target months: ${monthLabels || 'None set'}`;
  });
  return [
    `2027 FRONTIER UNIT COMMISSIONER ANNUAL SERVICE PLAN`,
    `Commissioner: Chad D. Geist (#14690091) • 6 Assigned Units`,
    `2027 Logged Contacts: ${grid.totalLogged2027} | Units Paced ≥5 Visits: ${grid.unitsOnTrackFor5Plus}/${units.length} | Paired 358/585 Co-Visits: ${grid.pairedVisitsLogged2027}`,
    `------------------------------------------------------------`,
    ...lines,
  ].join('\n');
}

// ============================================================================
// 5. TROOP 377 FEB 8 DELIVERY SHIFT BOARD & WINTER DRIVER MANIFEST
// ============================================================================

export function cycleShiftStatus(current: FundraiserShiftStatus): FundraiserShiftStatus {
  if (current === 'Open') return 'Assigned';
  if (current === 'Assigned') return 'Checked In';
  return 'Open';
}

export function buildFeb8ShiftRosterText(shifts: FundraiserShiftSlot[]): string {
  const lines = shifts.map(
    (s) =>
      `• ${s.windowLabel} — ${s.stationTitle}: ${s.leadCollaborator || 'Unassigned'} [${s.status}]${
        s.notes ? ` (${s.notes})` : ''
      }`
  );
  return [
    `TROOP 377 — FEB 8, 2027 KRISPY KREME & GIVING BEAN DELIVERY CREW`,
    `----------------------------------------------------------------`,
    ...lines,
  ].join('\n');
}

export function evaluateDriverManifestSafety(rows: WinterDriverManifestRow[]): {
  totalYouthSeats: number;
  totalAdults: number;
  hasOneOnOneConflict: boolean;
  allVerified: boolean;
} {
  let totalYouthSeats = 0;
  let totalAdults = 0;
  let hasOneOnOneConflict = false;
  let allVerified = rows.length > 0;

  for (const r of rows) {
    totalYouthSeats += Math.max(0, r.youthSeatsAssigned);
    totalAdults += Math.max(1, r.adultCountInVehicle);
    if (r.youthSeatsAssigned === 1 && r.adultCountInVehicle === 1) {
      hasOneOnOneConflict = true;
    }
    if (!r.yptAndInsuranceVerified) {
      allVerified = false;
    }
  }

  return {
    totalYouthSeats,
    totalAdults,
    hasOneOnOneConflict,
    allVerified,
  };
}

export function buildWinterDriverManifestText(
  outingName: string,
  rows: WinterDriverManifestRow[]
): string {
  const evalRes = evaluateDriverManifestSafety(rows);
  const lines = rows.map(
    (r, idx) =>
      `${idx + 1}. ${r.driverName || 'Adult Driver'} — ${r.vehicleLabel || 'Vehicle'} [${r.leg.toUpperCase()}] | Adults: ${r.adultCountInVehicle} | Youth Seats: ${r.youthSeatsAssigned} | YPT/Ins: ${
        r.yptAndInsuranceVerified ? 'VERIFIED' : 'PENDING'
      }`
  );
  return [
    `TROOP 377 ADULT DRIVER & TRAILHEAD PARKING MANIFEST (ZERO YOUTH PII)`,
    `Outing: ${outingName}`,
    `Total Youth Seats: ${evalRes.totalYouthSeats} | Adults in Fleet: ${evalRes.totalAdults} | No-1-on-1 Check: ${
      evalRes.hasOneOnOneConflict ? 'ALERT — FIX 1-ON-1 VEHICLE' : 'PASS'
    }`,
    `--------------------------------------------------------------------`,
    ...(lines.length > 0 ? lines : ['No adult drivers added yet.']),
  ].join('\n');
}
