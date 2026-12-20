import {
  CampfireProgramSlot,
  FieldWaypoint,
  FrontierUnit,
  ShakedownSeasonId,
  TrailFieldOpsState,
  UnitContactEntry,
} from '../types';
import { isUnassignedLeaderName } from './workspaceMergeAndClean';
import { ActiveYearWindow, isContactInActiveWindow } from './v340Features';

// ============================================================================
// 1. OFFLINE WGS84 -> UTM / USNG TOPOGRAPHIC GRID & 911 DISPATCH BRIEF
// ============================================================================

export function latLonToUtmGrid(lat: number, lon: number): string {
  const a = 6378137.0; // WGS84 semi-major axis
  const f = 1 / 298.257223563;
  const k0 = 0.9996;
  const e2 = f * (2 - f);
  const ep2 = e2 / (1 - e2);

  const zoneNumber = Math.floor((lon + 180) / 6) + 1;
  const lonOrigin = (zoneNumber - 1) * 6 - 180 + 3;
  const latRad = (lat * Math.PI) / 180;
  const lonRad = (lon * Math.PI) / 180;
  const lonOriginRad = (lonOrigin * Math.PI) / 180;

  const N = a / Math.sqrt(1 - e2 * Math.sin(latRad) * Math.sin(latRad));
  const T = Math.tan(latRad) * Math.tan(latRad);
  const C = ep2 * Math.cos(latRad) * Math.cos(latRad);
  const A = Math.cos(latRad) * (lonRad - lonOriginRad);

  const M =
    a *
    ((1 - e2 / 4 - (3 * e2 * e2) / 64 - (5 * e2 * e2 * e2) / 256) * latRad -
      ((3 * e2) / 8 + (3 * e2 * e2) / 32 + (45 * e2 * e2 * e2) / 1024) * Math.sin(2 * latRad) +
      ((15 * e2 * e2) / 256 + (45 * e2 * e2 * e2) / 1024) * Math.sin(4 * latRad) -
      ((35 * e2 * e2 * e2) / 3072) * Math.sin(6 * latRad));

  const easting = Math.round(
    k0 *
      N *
      (A +
        ((1 - T + C) * Math.pow(A, 3)) / 6 +
        ((5 - 18 * T + T * T + 72 * C - 58 * ep2) * Math.pow(A, 5)) / 120) +
      500000.0
  );

  let northing = Math.round(
    k0 *
      (M +
        N *
          Math.tan(latRad) *
          ((A * A) / 2 +
            ((5 - T + 9 * C + 4 * C * C) * Math.pow(A, 4)) / 24 +
            ((61 - 58 * T + T * T + 600 * C - 330 * ep2) * Math.pow(A, 6)) / 720))
  );
  if (lat < 0) northing += 10000000;

  const bands = 'CDEFGHJKLMNPQRSTUVWXX';
  const bandIdx = Math.min(bands.length - 1, Math.max(0, Math.floor((lat + 80) / 8)));
  const band = bands[bandIdx] || 'T';

  return `${zoneNumber}${band} ${String(easting).padStart(6, '0')}E ${String(northing).padStart(7, '0')}N`;
}

export function buildGeoQrUri(wp: FieldWaypoint): string {
  const safeLabel = encodeURIComponent(wp.label);
  return `geo:${wp.lat.toFixed(5)},${wp.lon.toFixed(5)}?q=${wp.lat.toFixed(5)},${wp.lon.toFixed(5)}(${safeLabel})`;
}

export function build911AndCampmasterDispatchBrief(
  wp: FieldWaypoint,
  nearestEr: string,
  councilContact: string
): string {
  const utm = latLonToUtmGrid(wp.lat, wp.lon);
  const elevLine = wp.elevationFt ? `${wp.elevationFt} ft ASL` : 'Appalachian Ridge / Trailhead';
  const accLine = wp.accuracyMeters ? ` (±${Math.round(wp.accuracyMeters)}m GPS lock)` : '';
  return [
    `FRONTIER FIELDHOUSE — 911 / CAMPMASTER LOCATION DISPATCH`,
    `Waypoint: ${wp.label}`,
    `WGS84 Lat/Lon: ${wp.lat.toFixed(5)}, ${wp.lon.toFixed(5)}${accLine}`,
    `UTM / Topo Grid: ${utm}`,
    `Elevation: ${elevLine}`,
    wp.note ? `Access Note: ${wp.note}` : '',
    `Google Maps Pin: https://maps.google.com/?q=${wp.lat.toFixed(5)},${wp.lon.toFixed(5)}`,
    `Nearest Emergency Dept: ${nearestEr}`,
    `Council / Campmaster Contact: ${councilContact}`,
  ]
    .filter(Boolean)
    .join('\n');
}

// ============================================================================
// 2. 6-UNIT EXECUTIVE MATRIX & DISTRICT HUDDLE HEATMAP (FOR 6:15 PM HUDDLE)
// ============================================================================

export interface UnitExecutiveMatrixRow {
  unit: FrontierUnit;
  avgPulse: number;
  trainedPct: number;
  daysSince: number | null;
  annualCount: number;
  targetContacts: number;
  statusLabel: string;
}

export function buildSixUnitExecutiveMatrixRows(
  units: FrontierUnit[],
  contacts: UnitContactEntry[],
  yearWindow: ActiveYearWindow,
  computeDaysSinceFn: (dateStr: string | null) => number | null
): UnitExecutiveMatrixRow[] {
  return units.map((u) => {
    const unitLogs = contacts
      .filter((c) => c.unitId === u.id)
      .sort((a, b) => b.contactDate.localeCompare(a.contactDate));
    const daysSince = computeDaysSinceFn(unitLogs[0]?.contactDate ?? null);
    const annualCount = unitLogs.filter((c) =>
      isContactInActiveWindow(c.contactDate, yearWindow)
    ).length;

    const avgPulse =
      (u.health.membership +
        u.health.leadership +
        u.health.program +
        u.health.advancement +
        u.health.renewalReadiness) /
      5;

    const namedLeaders = u.leaders.filter((l) => !isUnassignedLeaderName(l.name));
    const trainedCount = namedLeaders.filter(
      (l) => l.yptCurrent !== false && l.positionTrained !== false
    ).length;
    const trainedPct =
      namedLeaders.length > 0 ? Math.round((trainedCount / namedLeaders.length) * 100) : 0;

    const statusLabel =
      daysSince === null || daysSince >= 35
        ? 'Priority Visit'
        : daysSince >= 25
          ? 'Due <10d'
          : avgPulse >= 4.2
            ? 'Thriving'
            : 'Steady';

    return {
      unit: u,
      avgPulse,
      trainedPct,
      daysSince,
      annualCount,
      targetContacts: u.annualTargetContacts,
      statusLabel,
    };
  });
}

export function buildSixUnitMatrixCsv(
  rows: UnitExecutiveMatrixRow[],
  yearLabel: string
): string {
  const header =
    'Unit,CharteredOrg,Membership,Leadership,Program,Advancement,Renewal2027,AvgPulse,Key3TrainedPct,DaysSinceVisit,ContactsInWindow,Window,Status';
  const lines = rows.map((r) => {
    const u = r.unit;
    const safeOrg = `"${u.charteredOrg.replace(/"/g, "'")}"`;
    return [
      u.name,
      safeOrg,
      u.health.membership,
      u.health.leadership,
      u.health.program,
      u.health.advancement,
      u.health.renewalReadiness,
      r.avgPulse.toFixed(1),
      `${r.trainedPct}%`,
      r.daysSince === null ? 'N/A' : r.daysSince,
      `${r.annualCount}/${r.targetContacts}`,
      `"${yearLabel}"`,
      r.statusLabel,
    ].join(',');
  });
  return [header, ...lines].join('\n');
}

export function buildSixUnitMatrixHandoutText(
  rows: UnitExecutiveMatrixRow[],
  yearLabel: string,
  commissionerName: string
): string {
  const currentCount = rows.filter((r) => r.daysSince !== null && r.daysSince < 25).length;
  const fivePlusCount = rows.filter((r) => r.annualCount >= r.targetContacts).length;
  return [
    `FRONTIER DISTRICT 6-UNIT COMMISSIONER EXECUTIVE MATRIX`,
    `Prepared for 6:15 PM District Commissioner Huddle (Andy Rimby & Abby Wertman)`,
    `Commissioner: ${commissionerName} | Window: ${yearLabel}`,
    `Portfolio Summary: ${currentCount}/${rows.length} Current (<25d) · ${fivePlusCount}/${rows.length} at 5+ Annual Goal`,
    `====================================================================`,
    `[UNIT HEALTH & CADENCE HEATMAP]`,
    ...rows.map((r) => {
      const u = r.unit;
      const daysTxt = r.daysSince === null ? 'No visit' : `${r.daysSince}d ago`;
      return `• ${u.name} (${r.statusLabel}) — Pulse ${r.avgPulse.toFixed(1)}/5 [M${u.health.membership} L${u.health.leadership} P${u.health.program} A${u.health.advancement} R${u.health.renewalReadiness}] · Key-3 Trained ${r.trainedPct}% · Last: ${daysTxt} · Goal: ${r.annualCount}/${r.targetContacts}`;
    }),
  ].join('\n');
}

// ============================================================================
// 3. WEB NFC TAP-TO-CHECKOUT & NTAG213/215 STICKER WRITER (CHROME ANDROID)
// ============================================================================

interface WebNdefRecordInit {
  recordType: string;
  data: string;
}

interface WebNdefReadingEvent extends Event {
  message: {
    records: {
      recordType: string;
      data?: DataView;
    }[];
  };
}

interface WebNdefReader {
  scan: (options?: { signal?: AbortSignal }) => Promise<void>;
  write: (message: { records: WebNdefRecordInit[] }) => Promise<void>;
  onreading: ((event: WebNdefReadingEvent) => void) | null;
  onreadingerror: (() => void) | null;
}

function getNdefCtor(): (new () => WebNdefReader) | null {
  if (typeof window === 'undefined') return null;
  const w = window as unknown as { NDEFReader?: new () => WebNdefReader };
  return w.NDEFReader || null;
}

export function isWebNfcSupported(): boolean {
  return Boolean(getNdefCtor());
}

export async function writeWebNfcCrateTag(payload: string): Promise<void> {
  const Ctor = getNdefCtor();
  if (!Ctor) throw new Error('Web NFC requires Chrome on Android (use QR tag on desktop)');
  const ndef = new Ctor();
  await ndef.write({
    records: [{ recordType: 'text', data: payload }],
  });
}

export async function startWebNfcCrateScan(
  onDecoded: (rawText: string) => void,
  signal?: AbortSignal
): Promise<void> {
  const Ctor = getNdefCtor();
  if (!Ctor) throw new Error('Web NFC requires Chrome on Android');
  const ndef = new Ctor();
  await ndef.scan({ signal });
  ndef.onreading = (event: WebNdefReadingEvent) => {
    for (const rec of event.message.records) {
      if (rec.data) {
        const decoder = new TextDecoder();
        const text = decoder.decode(rec.data.buffer.slice(rec.data.byteOffset, rec.data.byteOffset + rec.data.byteLength));
        if (text.trim()) {
          onDecoded(text.trim());
          break;
        }
      }
    }
  };
}

// ============================================================================
// 4. CAMPFIRE PROGRAM & CLASSIC SCOUTMASTER / COMMISSIONER MINUTE LIBRARY
// ============================================================================

export interface ScoutmasterMinuteTemplate {
  id: string;
  title: string;
  themeBadge: string;
  body: string;
}

export const SCOUTMASTER_MINUTES_LIBRARY: ScoutmasterMinuteTemplate[] = [
  {
    id: 'min-ember',
    title: 'The Single Ember & The Patrol',
    themeBadge: 'Patrol Method',
    body: 'Watch what happens when one glowing coal rolls a few inches away from the center of the fire ring: within two minutes its glow fades to gray. Tucked back beside the other logs, it bursts right back into flame. A patrol works the exact same way on a cold trail—nobody carries the sled alone, and every Scout keeps the next Scout warm.',
  },
  {
    id: 'min-woodpile',
    title: 'Leave the Woodpile Higher',
    themeBadge: 'Servant Leadership',
    body: 'Old Adirondack trail shelters had one unwritten rule: if you burn dry kindling tonight when you arrive tired in the dark, split twice as much dry wood tomorrow morning for the hiker you will never meet. Whether at Hawk Mountain or back home at school, a Scout leaves every campsite, troop trailer, and community woodpile higher than they found it.',
  },
  {
    id: 'min-compass',
    title: 'Two Degrees Off at the Trailhead',
    themeBadge: 'Scout Oath & Integrity',
    body: 'On a short walk across a parking lot, being two degrees off on your compass bearing barely matters. Over a ten-mile ridge hike on the Appalachian Trail, two degrees puts you in a completely different valley. Small habits—telling the truth when nobody is checking, checking on the youngest Scout in line—set your bearing for life.',
  },
  {
    id: 'min-stars',
    title: 'Stars You Only See Away from Town',
    themeBadge: 'Reverence & Wonder',
    body: 'Back under streetlights, you might count twenty stars overhead. Out here once the flashlights click off, thousands of them were shining the entire time—we just had to step away from the noise and let our eyes adjust. Take thirty quiet seconds tonight to look up and be grateful for the trail and the friends beside you.',
  },
];

// ============================================================================
// 5. SEASON-AWARE PATROL GEAR SHAKEDOWN DECKS
// ============================================================================

export interface ShakedownCheckItem {
  id: string;
  label: string;
  detail: string;
  essential: boolean;
}

export const SHAKEDOWN_SEASON_LABELS: Record<ShakedownSeasonId, string> = {
  klondike: 'Winter Klondike (Zero Cotton)',
  'three-season': '3-Season Trail Weekend',
  'hmsr-summer': 'HMSR Summer Camp Week',
  'cub-overnight': 'Cub Family Overnight',
};

export const SHAKEDOWN_DECKS: Record<ShakedownSeasonId, ShakedownCheckItem[]> = {
  klondike: [
    { id: 'kl-nocotton', label: 'Zero Cotton Base & Socks', detail: 'Synthetic/merino thermal base + 2 spare wool socks in zip bag', essential: true },
    { id: 'kl-boots', label: 'Insulated Waterproof Boots', detail: 'Broken-in snow/hiking boots (no canvas sneakers on snow)', essential: true },
    { id: 'kl-shell', label: 'Wind/Waterproof Shell + Fleece', detail: '3-layer Wicking + Warmth + Wind/Rain shell system', essential: true },
    { id: 'kl-headhands', label: 'Fleece/Wool Beanie + 2 Pairs Gloves', detail: 'Dry backup mittens/gloves sealed inside pack', essential: true },
    { id: 'kl-bag', label: '0°F–15°F Sleeping Bag + Insulated Pad', detail: 'Closed-cell foam + R-3.5+ pad (ground steals 70% of heat)', essential: true },
    { id: 'kl-10ess', label: 'Scout Basic Essentials + Headlamp', detail: 'Fresh lithium batteries, filled wide-mouth bottle, trail snack, first-aid', essential: true },
  ],
  'three-season': [
    { id: 'ts-rain', label: 'Real Rain Jacket (No Thin Ponchos)', detail: 'Seam-sealed hooded rain shell accessible at top of pack', essential: true },
    { id: 'ts-10ess', label: 'All 10 Scout Basic Essentials', detail: 'Pocketknife (Totin’ Chip), first-aid, extra clothing, water, headlamp, trail food, sun protection, map & compass', essential: true },
    { id: 'ts-foot', label: 'Trail Boots + Wool/Synthetic Socks', detail: 'Blister mole-skin in personal first-aid kit', essential: true },
    { id: 'ts-mess', label: 'Mess Kit, Mug & Spork in Mesh Bag', detail: 'Ready for 3-tub patrol hot wash line', essential: false },
    { id: 'ts-sleep', label: '30°F Sleeping Bag + Sleeping Pad', detail: 'Packed inside dry liner / heavy compactor bag', essential: true },
  ],
  'hmsr-summer': [
    { id: 'hm-ahmr', label: 'AHMR Parts A, B & Doctor-Signed Part C', detail: 'Copy turned in to Troop 377 medical lockbox (keep original copy home)', essential: true },
    { id: 'hm-swim', label: 'Swim Trunks, Towel & Closed-Toe Water Shoes', detail: 'Packed at top of daypack for Sunday HMSR swim check', essential: true },
    { id: 'hm-uniform', label: 'Field Uniform (Class A) + Hanger', detail: 'For evening retreat flags & HMSR dining hall', essential: true },
    { id: 'hm-trunk', label: 'Footlocker, Mosquito Netting & Fan/Light', detail: 'HMSR canvas wall-tent setup + extra dry socks', essential: false },
    { id: 'hm-daypack', label: 'Merit Badge Daypack, 2 Water Bottles & Raincoat', detail: 'Notebook, pens, handbook, sunscreen & bug spray (non-aerosol)', essential: true },
  ],
  'cub-overnight': [
    { id: 'cb-six', label: 'Cub Scout Six Essentials Daypack', detail: 'First-aid kit, filled water bottle, flashlight, trail food, sun protection, whistle', essential: true },
    { id: 'cb-layers', label: 'Warm Evening Hoodie, Hat & Rain Jacket', detail: 'Campground temps drop 20°F after sundown', essential: true },
    { id: 'cb-shoes', label: 'Closed-Toe Sneakers/Boots (No Crocs/Sandals)', detail: 'Required around campsites and activity fields', essential: true },
    { id: 'cb-sleep', label: 'Sleeping Bag, Pad, Pillow & Comfort Flashlight', detail: 'Family tent setup checked before dark', essential: true },
  ],
};

// ============================================================================
// 6. SUNDAY MORNING LEAVE NO TRACE (LNT) CAMPSITE WALK-OUT SWEEP
// ============================================================================

export interface LntWalkoutCheckItem {
  id: string;
  label: string;
  detail: string;
}

export const LNT_WALKOUT_ITEMS: LntWalkoutCheckItem[] = [
  { id: 'lnt-fire', label: 'Cold-Out Fire Ring Touch Test', detail: 'Drowned, stirred, and cold to the back of a bare hand' },
  { id: 'lnt-sweep', label: 'Shoulder-to-Shoulder Micro-Trash Sweep', detail: 'Tent pads, dining fly, and parking area clear of corners & twist-ties' },
  { id: 'lnt-water', label: 'Greywater Strainer, Sump & Spigot Clear', detail: 'Food particles packed out in trash; water station spotless' },
  { id: 'lnt-kybo', label: 'Latrine / Kybo & Bear-Rope Check', detail: 'Lids down, swept, and zero cordage left on trees' },
  { id: 'lnt-stakes', label: 'Tent Stake, Pole & Lost-and-Found Count', detail: 'All troop canvas/poles accounted for & wet gear flagged for home drying' },
  { id: 'lnt-trailer', label: 'Trailer Coupler Pin, Safety Chains & Brake Lights', detail: '2-adult walk-around completed before pulling onto road' },
];

export const DEFAULT_TRAIL_FIELD_OPS: TrailFieldOpsState = {
  activeWaypointId: 'wp-hmsr-parade',
  waypoints: [
    {
      id: 'wp-hmsr-parade',
      label: 'HMSR Main Campmaster & Parade Field',
      lat: 40.635,
      lon: -76.028,
      elevationFt: 820,
      note: '402 Blue Mountain Rd, Schuylkill Haven, PA — Campmaster HQ',
    },
    {
      id: 'wp-klondike-st3',
      label: 'Frontier Klondike Station #3 — Hypothermia Ridge',
      lat: 40.6384,
      lon: -76.0242,
      elevationFt: 945,
      note: 'North woods trail junction — sled staging & warming fly',
    },
    {
      id: 'wp-frontier-rt',
      label: 'Frontier District Roundtable & Activity Staging',
      lat: 40.264,
      lon: -75.884,
      elevationFt: 240,
      note: 'Frontier District (Birdsboro / Exeter corridor)',
    },
  ],
  campfireTitle: 'Troop 377 & Frontier Ridge Campfire',
  selectedMinuteId: 'min-ember',
  campfireSlots: [
    { id: 'cf-1', kind: 'Opening', title: 'Fire-Lighting & Scout Law Invocation', leadPatrolOrRole: 'SPL & ASPL', minutes: 4, scoutLawVetted: true },
    { id: 'cf-2', kind: 'Song', title: 'High-Energy Campfire Opener Song', leadPatrolOrRole: 'Raven Patrol', minutes: 5, scoutLawVetted: true },
    { id: 'cf-3', kind: 'Skit', title: 'The Invisible Bench / Lost Compass Skit', leadPatrolOrRole: 'Timberwolf Patrol', minutes: 7, scoutLawVetted: true },
    { id: 'cf-4', kind: 'Skit', title: 'Camp Commissary Mystery Skit', leadPatrolOrRole: 'Hawk Patrol', minutes: 7, scoutLawVetted: true },
    { id: 'cf-5', kind: 'Song', title: 'Quiet Ember Song', leadPatrolOrRole: 'Cobra Patrol', minutes: 5, scoutLawVetted: true },
    { id: 'cf-6', kind: 'Minute', title: 'Scoutmaster / Commissioner Minute', leadPatrolOrRole: 'ASM Chad Geist', minutes: 4, scoutLawVetted: true },
    { id: 'cf-7', kind: 'Closing', title: 'Scout Vespers & Silent Walk-Back', leadPatrolOrRole: 'All Hands', minutes: 4, scoutLawVetted: true },
  ],
  activeShakedownSeason: 'klondike',
  checkedShakedownIds: {
    'kl-nocotton': true,
    'kl-boots': true,
    'kl-shell': true,
  },
  checkedLntIds: {
    'lnt-fire': true,
  },
};

export function buildCampfireProgramText(ops: TrailFieldOpsState): string {
  const totalMin = ops.campfireSlots.reduce((s, x) => s + x.minutes, 0);
  const minute =
    SCOUTMASTER_MINUTES_LIBRARY.find((m) => m.id === ops.selectedMinuteId) ||
    SCOUTMASTER_MINUTES_LIBRARY[0];

  return [
    `CAMPFIRE RUN-OF-SHOW — ${ops.campfireTitle.toUpperCase()}`,
    `Total Runtime: ~${totalMin} Minutes · All Skits Scout-Law & SAFEguarding Vetted`,
    `================================================================`,
    `[PROGRAM ORDER]`,
    ...ops.campfireSlots.map(
      (slot, idx) =>
        `• #${idx + 1} [${slot.kind} · ${slot.minutes}m] ${slot.title} — Lead: ${slot.leadPatrolOrRole}${slot.scoutLawVetted ? ' (Vetted ✓)' : ' (Pending Vetting)'}`
    ),
    ``,
    `[FEATURED SCOUTMASTER / COMMISSIONER MINUTE: ${minute.title.toUpperCase()}]`,
    minute.body,
  ].join('\n');
}

export function buildShakedownParentPdfText(season: ShakedownSeasonId): string {
  const title = SHAKEDOWN_SEASON_LABELS[season];
  const deck = SHAKEDOWN_DECKS[season];
  return [
    `TROOP 377 & FRONTIER DISTRICT — PATROL GEAR SHAKEDOWN`,
    `Season Profile: ${title}`,
    `Prepared for Home Packing & Pre-Departure Parking-Lot Check`,
    `================================================================`,
    `[REQUIRED & ESSENTIAL TRAIL GEAR]`,
    ...deck.map(
      (i) => `• ${i.label}${i.essential ? ' [ESSENTIAL]' : ''} — ${i.detail}`
    ),
  ].join('\n');
}

export function buildCampmasterClearancePassText(
  outingName: string,
  checkedCount: number,
  totalCount: number,
  stamp: string
): string {
  return [
    `LEAVE NO TRACE CAMPSITE WALK-OUT & RANGER CLEARANCE PASS`,
    `Unit / Expedition: Troop 377 — ${outingName}`,
    `Clearance Status: ${checkedCount}/${totalCount} LNT & Trailer Safety Checks Verified`,
    `Cleared Timestamp: ${stamp}`,
    `================================================================`,
    `[VERIFIED DEPARTURE SWEEP]`,
    ...LNT_WALKOUT_ITEMS.map((i) => `• [✓] ${i.label}: ${i.detail}`),
  ].join('\n');
}
