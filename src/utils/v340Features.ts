import {
  DistrictMilestone,
  OutingCalculatorState,
  OutingVehicle,
  QuartermasterGearItem,
  UnitContactEntry,
  VehicleLeg,
} from '../types';
import { encodeQrMatrix } from './qrCode';

// ============================================================================
// 1. WOGGLE-STYLE TWO-LEG CARPOOL SPLIT (FRIDAY OUTBOUND vs. SUNDAY RETURN)
// ============================================================================

export interface LegComplianceResult {
  leg: 'outbound' | 'return';
  vehicleCount: number;
  seatbelts: number;
  seatbeltDelta: number;
  enoughBeltsAndDrivers: boolean;
  noOneOnOnePass: boolean;
  compliant: boolean;
}

export interface TwoLegCarpoolEvaluation {
  totalAdults: number;
  totalPassengers: number;
  hasTwoDeep21Plus: boolean;
  femaleLeaderRequired: boolean;
  femaleLeaderSatisfied: boolean;
  outbound: LegComplianceResult;
  returnLeg: LegComplianceResult;
  allCompliant: boolean;
}

export function cycleVehicleLeg(current?: VehicleLeg): VehicleLeg {
  const leg = current || 'both';
  if (leg === 'both') return 'outbound';
  if (leg === 'outbound') return 'return';
  return 'both';
}

export function formatVehicleLegLabel(leg?: VehicleLeg): string {
  const norm = leg || 'both';
  if (norm === 'outbound') return '→ Fri';
  if (norm === 'return') return '← Sun';
  return '⇄ Both';
}

function evaluateSingleLeg(
  leg: 'outbound' | 'return',
  vehicles: OutingVehicle[],
  youthCount: number,
  totalAdults: number
): LegComplianceResult {
  const legVehicles = vehicles.filter((v) => {
    const vLeg = v.leg || 'both';
    return vLeg === 'both' || vLeg === leg;
  });
  const totalPassengers = youthCount + totalAdults;
  const seatbelts = legVehicles.reduce((sum, v) => sum + Math.max(0, v.seatbelts), 0);
  const seatbeltDelta = seatbelts - totalPassengers;
  const enoughBeltsAndDrivers = seatbeltDelta >= 0 && legVehicles.length <= totalAdults && legVehicles.length > 0;

  const standardVehicles = legVehicles.filter((v) => !v.parentOnlyOwnChild);
  const parentOwnChildVehicles = legVehicles.filter((v) => v.parentOnlyOwnChild);
  const remainingYouth = Math.max(0, youthCount - parentOwnChildVehicles.length);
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
  return {
    leg,
    vehicleCount: legVehicles.length,
    seatbelts,
    seatbeltDelta,
    enoughBeltsAndDrivers,
    noOneOnOnePass,
    compliant: enoughBeltsAndDrivers && noOneOnOnePass,
  };
}

export function evaluateTwoLegCarpool(calc: OutingCalculatorState): TwoLegCarpoolEvaluation {
  const totalAdults = calc.registered21PlusLeaders + calc.additionalAdultDrivers;
  const totalPassengers = calc.youthCount + totalAdults;
  const hasTwoDeep21Plus = calc.registered21PlusLeaders >= 2;
  const femaleLeaderRequired = calc.isOvernight && calc.femaleYouthAttending;
  const femaleLeaderSatisfied = !femaleLeaderRequired || calc.registeredFemale21PlusLeaders >= 1;

  const outbound = evaluateSingleLeg('outbound', calc.vehicles, calc.youthCount, totalAdults);
  const returnLeg = evaluateSingleLeg('return', calc.vehicles, calc.youthCount, totalAdults);

  return {
    totalAdults,
    totalPassengers,
    hasTwoDeep21Plus,
    femaleLeaderRequired,
    femaleLeaderSatisfied,
    outbound,
    returnLeg,
    allCompliant:
      hasTwoDeep21Plus && femaleLeaderSatisfied && outbound.compliant && returnLeg.compliant,
  };
}

// ============================================================================
// 2. .ICS CALENDAR FEED IMPORTER (SCOUTBOOK PLUS / TROOPWEBHOST / HMC)
// ============================================================================

function unescapeIcsValue(val: string): string {
  return val
    .replace(/\\n/gi, ' ')
    .replace(/\\,/g, ',')
    .replace(/\\;/g, ';')
    .replace(/\s+/g, ' ')
    .trim();
}

function classifyMilestoneFromTitle(
  title: string,
  location: string
): { category: DistrictMilestone['category']; isFrontier: boolean } {
  const hay = `${title} ${location}`.toLowerCase();
  const isTroop377 = hay.includes('377') || hay.includes('hmsr') || hay.includes('krispy') || hay.includes('giving bean');
  const isRoundtable = hay.includes('roundtable') || hay.includes('klondike') || hay.includes('first aid') || hay.includes('camporee');
  const isCommissioner =
    hay.includes('commissioner') ||
    hay.includes('307') ||
    hay.includes('333') ||
    hay.includes('358') ||
    hay.includes('585') ||
    hay.includes('recharter') ||
    hay.includes('renewal');
  const isPolicy = hay.includes('gtss') || hay.includes('ypt') || hay.includes('safeguarding') || hay.includes('policy');
  const mentionsOtherDistrict =
    (hay.includes('council') || hay.includes('octoraro') || hay.includes('cacoosing') || hay.includes('schuylkill')) &&
    !hay.includes('frontier');

  const category: DistrictMilestone['category'] = isTroop377
    ? 'Troop 377'
    : isRoundtable
      ? 'Roundtable'
      : isCommissioner
        ? 'Commissioner'
        : isPolicy
          ? '2027 Policy'
          : 'Council';

  const isFrontier = isTroop377 || isRoundtable || isCommissioner || hay.includes('frontier') || !mentionsOtherDistrict;
  return { category, isFrontier };
}

export function parseIcsCalendarEvents(rawIcs: string): DistrictMilestone[] {
  if (!rawIcs || !rawIcs.includes('BEGIN:VEVENT')) return [];
  // Unfold RFC 5545 folded lines (CRLF + space/tab)
  const unfolded = rawIcs.replace(/\r?\n[ \t]/g, '');
  const lines = unfolded.split(/\r?\n/);

  const parsed: DistrictMilestone[] = [];
  let inEvent = false;
  let summary = '';
  let dtStart = '';
  let location = '';

  for (const line of lines) {
    const trimmed = line.trim();
    if (trimmed === 'BEGIN:VEVENT') {
      inEvent = true;
      summary = '';
      dtStart = '';
      location = '';
      continue;
    }
    if (trimmed === 'END:VEVENT') {
      if (inEvent && summary && dtStart) {
        const { category, isFrontier } = classifyMilestoneFromTitle(summary, location);
        parsed.push({
          id: `ics-${dtStart}-${summary.toLowerCase().replace(/[^a-z0-9]+/g, '-').slice(0, 28)}`,
          title: summary.slice(0, 96),
          date: dtStart,
          category,
          isFrontier,
          location: location ? location.slice(0, 80) : undefined,
        });
      }
      inEvent = false;
      continue;
    }
    if (!inEvent) continue;

    // Strictly ignore ATTENDEE / ORGANIZER lines so zero personal emails/PII ever enter state
    if (/^(ATTENDEE|ORGANIZER)/i.test(trimmed)) continue;

    const colonIdx = trimmed.indexOf(':');
    if (colonIdx <= 0) continue;
    const keyPart = trimmed.slice(0, colonIdx).toUpperCase();
    const valPart = trimmed.slice(colonIdx + 1);

    if (keyPart === 'SUMMARY' || keyPart.startsWith('SUMMARY;')) {
      summary = unescapeIcsValue(valPart);
    } else if (keyPart === 'LOCATION' || keyPart.startsWith('LOCATION;')) {
      location = unescapeIcsValue(valPart);
    } else if (keyPart === 'DTSTART' || keyPart.startsWith('DTSTART;')) {
      const m = valPart.trim().match(/^(\d{4})(\d{2})(\d{2})/);
      if (m) {
        dtStart = `${m[1]}-${m[2]}-${m[3]}`;
      }
    }
  }

  return parsed.sort((a, b) => a.date.localeCompare(b.date));
}

export function mergeImportedMilestones(
  existing: DistrictMilestone[],
  incoming: DistrictMilestone[]
): { merged: DistrictMilestone[]; addedCount: number } {
  const seen = new Set(
    existing.map((m) => `${m.date}|${m.title.trim().toLowerCase()}`)
  );
  const additions: DistrictMilestone[] = [];
  for (const item of incoming) {
    const key = `${item.date}|${item.title.trim().toLowerCase()}`;
    if (!seen.has(key)) {
      seen.add(key);
      additions.push(item);
    }
  }
  return {
    merged: [...existing, ...additions].sort((a, b) => a.date.localeCompare(b.date)),
    addedCount: additions.length,
  };
}

// ============================================================================
// 3. NATIONAL SCOUTING-YEAR (JUN 1 – MAY 31) vs. CALENDAR-YEAR TOGGLE
// ============================================================================

export interface ActiveYearWindow {
  startDate: string; // YYYY-MM-DD
  endDate: string; // YYYY-MM-DD
  shortLabel: string;
  modePillLabel: string;
}

export function getActiveYearWindow(
  contacts: UnitContactEntry[],
  useScoutingYear = false
): ActiveYearWindow {
  const latestIso =
    contacts
      .map((c) => c.contactDate)
      .filter((d) => /^\d{4}-\d{2}-\d{2}$/.test(d))
      .sort()
      .pop() || new Date().toISOString().slice(0, 10);

  const [y, m] = latestIso.split('-').map(Number);
  const year = y || new Date().getFullYear();
  const month = m || 1;

  if (!useScoutingYear) {
    return {
      startDate: `${year}-01-01`,
      endDate: `${year}-12-31`,
      shortLabel: `${year} Calendar Yr`,
      modePillLabel: `Calendar Yr (${year})`,
    };
  }

  // National Scouting Year runs June 1 -> May 31
  const startYr = month >= 6 ? year : year - 1;
  const endYr = startYr + 1;
  return {
    startDate: `${startYr}-06-01`,
    endDate: `${endYr}-05-31`,
    shortLabel: `Jun ${startYr}–May ${String(endYr).slice(2)}`,
    modePillLabel: `Scouting Yr (${String(startYr).slice(2)}–${String(endYr).slice(2)})`,
  };
}

export function isContactInActiveWindow(
  contactDate: string,
  window: ActiveYearWindow
): boolean {
  return contactDate >= window.startDate && contactDate <= window.endDate;
}

// ============================================================================
// 4. GEARLOG-STYLE QR CHUCKBOX / TENT TAGS & PRINTABLE STICKER SHEET
// ============================================================================

export function encodeGearQrPayload(item: QuartermasterGearItem): string {
  const safeId = item.id.replace(/[|\n]/g, '').trim().slice(0, 40);
  const safeLabel = item.label.replace(/[|\n]/g, ' ').trim().slice(0, 56);
  const safeCat = (item.category || 'Gear').replace(/[|\n]/g, ' ').trim().slice(0, 24);
  return `FFH1|GEAR|${safeId}|${safeLabel}|${safeCat}`;
}

export function renderQrMatrixSvgMarkup(text: string, pixelSize = 116): string {
  const matrix = encodeQrMatrix(text);
  const size = matrix.length;
  const quiet = 2;
  const vb = size + quiet * 2;
  const rects: string[] = [];
  for (let r = 0; r < size; r++) {
    for (let c = 0; c < size; c++) {
      if (matrix[r][c]) {
        rects.push(`<rect x="${c + quiet}" y="${r + quiet}" width="1" height="1" fill="#0b1b14"/>`);
      }
    }
  }
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${vb} ${vb}" width="${pixelSize}" height="${pixelSize}" shape-rendering="crispEdges"><rect width="${vb}" height="${vb}" fill="#ffffff" rx="2"/>${rects.join('')}</svg>`;
}

function escapeHtml(raw: string): string {
  return raw
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

export function openPrintableGearQrLabelsSheet(
  gearItems: QuartermasterGearItem[],
  unitTitle = 'Troop 377 Quartermaster Trailer'
): boolean {
  const win = window.open('', '_blank', 'noopener,noreferrer,width=900,height=780');
  if (!win) return false;

  const cardsHtml = gearItems
    .map((item) => {
      const qrSvg = renderQrMatrixSvgMarkup(encodeGearQrPayload(item), 108);
      const patrolLine = item.assignedPatrol ? `Assigned: ${item.assignedPatrol}` : 'Trailer Pool';
      return `<div class="tag">
        <div class="qr">${qrSvg}</div>
        <div class="meta">
          <div class="eyebrow">TROOP 377 · ${escapeHtml(item.category || 'CHUCKBOX')}</div>
          <div class="label">${escapeHtml(item.label)}</div>
          <div class="sub">${escapeHtml(patrolLine)}</div>
          <div class="code">SCAN IN FIELDHOUSE TO CHECK OUT / DRY CHECK-IN</div>
        </div>
      </div>`;
    })
    .join('');

  win.document.write(`<!doctype html>
<html>
<head>
  <meta charset="utf-8"/>
  <title>${escapeHtml(unitTitle)} — QR Gear Tags</title>
  <style>
    * { box-sizing: border-box; }
    body { font-family: 'Plus Jakarta Sans', -apple-system, BlinkMacSystemFont, sans-serif; margin: 20px; color: #0f1f18; background: #fff; }
    header { display: flex; justify-content: space-between; align-items: flex-end; border-bottom: 2px solid #0f1f18; padding-bottom: 10px; margin-bottom: 16px; }
    h1 { margin: 0; font-size: 18px; letter-spacing: -0.02em; }
    .subhead { font-size: 11px; color: #475569; font-weight: 600; }
    .grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 12px; }
    .tag { display: flex; align-items: center; gap: 12px; border: 1.5px dashed #0f1f18; border-radius: 14px; padding: 10px 12px; break-inside: avoid; }
    .qr { flex-shrink: 0; }
    .eyebrow { font-size: 9px; font-weight: 800; letter-spacing: 0.08em; color: #b45309; text-transform: uppercase; }
    .label { font-size: 14px; font-weight: 800; margin-top: 2px; line-height: 1.2; }
    .sub { font-size: 11px; font-weight: 600; color: #334155; margin-top: 4px; }
    .code { font-size: 8.5px; font-weight: 700; letter-spacing: 0.05em; color: #64748b; margin-top: 6px; }
    @media print { body { margin: 10mm; } .no-print { display: none; } }
  </style>
</head>
<body>
  <header>
    <div>
      <h1>${escapeHtml(unitTitle)} — QR Chuckbox &amp; Tent Labels</h1>
      <div class="subhead">Laminate or tape inside tote lids · Scan with Frontier Fieldhouse QR Scanner (Zero Youth PII)</div>
    </div>
    <button class="no-print" onclick="window.print()" style="padding:8px 14px;border-radius:999px;border:none;background:#0f1f18;color:#f3be58;font-weight:800;cursor:pointer;">Print / Save PDF</button>
  </header>
  <div class="grid">${cardsHtml}</div>
</body>
</html>`);
  win.document.close();
  return true;
}

// ============================================================================
// 5. LIVE NWS TRAIL WEATHER, WIND-CHILL & NOAA ASTRONOMICAL SUNSET
// ============================================================================

export type TrailLocationId = 'hmsr' | 'frontier';

export interface TrailLocationSpec {
  id: TrailLocationId;
  shortName: string;
  fullName: string;
  lat: number;
  lon: number;
}

export const TRAIL_LOCATIONS: Record<TrailLocationId, TrailLocationSpec> = {
  hmsr: {
    id: 'hmsr',
    shortName: 'HMSR Camp',
    fullName: 'Hawk Mountain Scout Reservation (Schuylkill Haven)',
    lat: 40.635,
    lon: -76.028,
  },
  frontier: {
    id: 'frontier',
    shortName: 'Frontier RT · Oley',
    fullName: 'Frontier District RT (Christ Lutheran, Oley)',
    lat: 40.3621,
    lon: -75.7457,
  },
};

export interface TrailWeatherSnapshot {
  locationId: TrailLocationId;
  temperatureF: number;
  windSpeedMph: number;
  windLabel: string;
  windChillF: number;
  shortForecast: string;
  sunsetLabel: string;
  activeAlertHeadline: string | null;
  fetchedAtIso: string;
  fromCache?: boolean;
}

export function computeWindChillF(tempF: number, windMph: number): number {
  if (tempF > 50 || windMph <= 3) return Math.round(tempF);
  const wc =
    35.74 +
    0.6215 * tempF -
    35.75 * Math.pow(windMph, 0.16) +
    0.4275 * tempF * Math.pow(windMph, 0.16);
  return Math.round(wc);
}

/**
 * Deterministic NOAA solar sunset approximation so sunset countdown works 100% offline.
 */
export function computeLocalSunsetLabel(lat: number, lon: number, date = new Date()): string {
  const start = new Date(date.getFullYear(), 0, 0);
  const dayOfYear = Math.floor((date.getTime() - start.getTime()) / 86400000);
  const rad = Math.PI / 180;
  const gamma = ((2 * Math.PI) / 365) * (dayOfYear - 1);

  const eqTime =
    229.18 *
    (0.000075 +
      0.001868 * Math.cos(gamma) -
      0.032077 * Math.sin(gamma) -
      0.014615 * Math.cos(2 * gamma) -
      0.040849 * Math.sin(2 * gamma));

  const decl =
    0.006918 -
    0.399912 * Math.cos(gamma) +
    0.070257 * Math.sin(gamma) -
    0.006758 * Math.cos(2 * gamma) +
    0.000907 * Math.sin(2 * gamma) -
    0.002697 * Math.cos(3 * gamma) +
    0.00148 * Math.sin(3 * gamma);

  const cosHa =
    Math.cos(90.833 * rad) / (Math.cos(lat * rad) * Math.cos(decl)) -
    Math.tan(lat * rad) * Math.tan(decl);
  const clamped = Math.min(1, Math.max(-1, cosHa));
  const haDeg = Math.acos(clamped) / rad;

  const sunsetUtcMinutes = 720 - 4 * (lon - haDeg) - eqTime;
  const utcBase = Date.UTC(date.getFullYear(), date.getMonth(), date.getDate(), 0, 0, 0);
  const sunsetDate = new Date(utcBase + Math.round(sunsetUtcMinutes) * 60000);

  return sunsetDate.toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' });
}

const WEATHER_CACHE_PREFIX = 'ffh_nws_weather_v2_';

export function loadCachedTrailWeather(locId: TrailLocationId): TrailWeatherSnapshot | null {
  try {
    const raw = localStorage.getItem(`${WEATHER_CACHE_PREFIX}${locId}`);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as TrailWeatherSnapshot;
    const spec = TRAIL_LOCATIONS[locId];
    return {
      ...parsed,
      sunsetLabel: computeLocalSunsetLabel(spec.lat, spec.lon),
      fromCache: true,
    };
  } catch {
    return null;
  }
}

export async function fetchNwsTrailWeather(
  locId: TrailLocationId
): Promise<TrailWeatherSnapshot> {
  const spec = TRAIL_LOCATIONS[locId];
  const sunsetLabel = computeLocalSunsetLabel(spec.lat, spec.lon);
  const headers = { Accept: 'application/geo+json' };

  const ptRes = await fetch(
    `https://api.weather.gov/points/${spec.lat.toFixed(4)},${spec.lon.toFixed(4)}`,
    { headers }
  );
  if (!ptRes.ok) throw new Error(`NWS point HTTP ${ptRes.status}`);
  const ptJson = (await ptRes.json()) as {
    properties?: { forecast?: string; forecastHourly?: string };
  };
  const forecastUrl = ptJson.properties?.forecastHourly || ptJson.properties?.forecast;
  if (!forecastUrl) throw new Error('NWS forecast URL missing');

  const [fcRes, alertRes] = await Promise.all([
    fetch(forecastUrl, { headers }),
    fetch(
      `https://api.weather.gov/alerts/active?point=${spec.lat.toFixed(4)},${spec.lon.toFixed(4)}`,
      { headers }
    ).catch(() => null),
  ]);

  if (!fcRes.ok) throw new Error(`NWS forecast HTTP ${fcRes.status}`);
  const fcJson = (await fcRes.json()) as {
    properties?: {
      periods?: {
        temperature?: number;
        windSpeed?: string;
        windDirection?: string;
        shortForecast?: string;
      }[];
    };
  };
  const period = fcJson.properties?.periods?.[0];
  const tempF = typeof period?.temperature === 'number' ? period.temperature : 48;
  const windRaw = period?.windSpeed || '5 mph';
  const windNums = (windRaw.match(/\d+/g) || ['5']).map(Number);
  const windMph = Math.max(...windNums);
  const windLabel = `${windRaw}${period?.windDirection ? ` ${period.windDirection}` : ''}`.trim();

  let activeAlertHeadline: string | null = null;
  if (alertRes && alertRes.ok) {
    const alertJson = (await alertRes.json()) as {
      features?: { properties?: { event?: string; headline?: string } }[];
    };
    const firstAlert = alertJson.features?.[0]?.properties;
    if (firstAlert?.event) {
      activeAlertHeadline = firstAlert.event;
    }
  }

  const snapshot: TrailWeatherSnapshot = {
    locationId: locId,
    temperatureF: tempF,
    windSpeedMph: windMph,
    windLabel,
    windChillF: computeWindChillF(tempF, windMph),
    shortForecast: period?.shortForecast || 'Clear Trail Conditions',
    sunsetLabel,
    activeAlertHeadline,
    fetchedAtIso: new Date().toISOString(),
    fromCache: false,
  };

  try {
    localStorage.setItem(`${WEATHER_CACHE_PREFIX}${locId}`, JSON.stringify(snapshot));
  } catch {
    // ignore storage quota
  }
  return snapshot;
}

// ============================================================================
// 6. TROOP CAMPFIRE-STYLE MAGAZINE-CLEAN 1-PAGE BRANDED PDF HANDOUT
// ============================================================================

export function openBrandedPdfHandout(
  title: string,
  subtitle: string,
  qrText: string,
  fullText: string
): boolean {
  const win = window.open('', '_blank', 'noopener,noreferrer,width=880,height=980');
  if (!win) return false;

  const qrSvg = renderQrMatrixSvgMarkup(qrText || title, 96);
  const dateLabel = new Date().toLocaleDateString('en-US', {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
  });

  const formattedLines = fullText
    .split('\n')
    .map((line) => {
      const t = line.trim();
      if (!t || /^=+$/.test(t) || /^-+$/.test(t)) return '';
      if (/^\[.+\]$/.test(t) || (/^[A-Z0-9 &/—:-]{8,}$/.test(t) && t.endsWith(':'))) {
        return `<h3>${escapeHtml(t.replace(/^\[|\]$/g, ''))}</h3>`;
      }
      if (/^[•\-*]/.test(t)) {
        return `<div class="bullet">${escapeHtml(t)}</div>`;
      }
      return `<p>${escapeHtml(t)}</p>`;
    })
    .filter(Boolean)
    .join('\n');

  win.document.write(`<!doctype html>
<html>
<head>
  <meta charset="utf-8"/>
  <title>${escapeHtml(title)} — Frontier Fieldhouse</title>
  <link rel="preconnect" href="https://fonts.googleapis.com"/>
  <link href="https://fonts.googleapis.com/css2?family=Fraunces:opsz,wght@9..144,700&family=Plus+Jakarta+Sans:wght@500;700;800&display=swap" rel="stylesheet"/>
  <style>
    * { box-sizing: border-box; }
    body { margin: 0; padding: 24px; background: #f4f6f4; color: #0f1f18; font-family: 'Plus Jakarta Sans', -apple-system, sans-serif; }
    .sheet { max-width: 780px; margin: 0 auto; background: #ffffff; border-radius: 18px; overflow: hidden; box-shadow: 0 12px 36px rgba(15,31,24,0.12); border: 1px solid #d5dfd9; }
    .banner { display: flex; justify-content: space-between; align-items: center; gap: 18px; background: linear-gradient(135deg, #0b1b14 0%, #173327 100%); color: #edf5f0; padding: 22px 26px; border-bottom: 4px solid #d97706; }
    .eyebrow { font-size: 10px; font-weight: 800; letter-spacing: 0.12em; text-transform: uppercase; color: #f3be58; }
    h1 { font-family: 'Fraunces', Georgia, serif; font-size: 24px; line-height: 1.15; margin: 4px 0 6px; color: #ffffff; }
    .sub { font-size: 12px; color: #c5dcd0; font-weight: 600; }
    .qr-box { background: #ffffff; padding: 6px; border-radius: 10px; flex-shrink: 0; text-align: center; }
    .qr-cap { font-size: 8px; font-weight: 800; color: #0f1f18; letter-spacing: 0.06em; margin-top: 2px; }
    .content { padding: 22px 28px 24px; font-size: 12.5px; line-height: 1.55; }
    h3 { font-size: 11px; font-weight: 800; text-transform: uppercase; letter-spacing: 0.08em; color: #92400e; background: #fef3c7; display: inline-block; padding: 4px 10px; border-radius: 999px; margin: 14px 0 6px; }
    p { margin: 4px 0; color: #1e293b; }
    .bullet { padding: 3px 0 3px 8px; border-left: 2px solid #d97706; margin: 4px 0; font-weight: 600; color: #0f172a; }
    footer { display: flex; justify-content: space-between; align-items: center; padding: 12px 28px; background: #f8faf9; border-top: 1px solid #e2e8f0; font-size: 10px; font-weight: 700; color: #475569; }
    .toolbar { max-width: 780px; margin: 0 auto 14px; display: flex; justify-content: flex-end; gap: 10px; }
    .btn { padding: 9px 18px; border-radius: 999px; border: none; background: #0f1f18; color: #f3be58; font-weight: 800; font-size: 12px; cursor: pointer; }
    @page { size: letter; margin: 10mm; }
    @media print {
      body { background: #fff; padding: 0; }
      .toolbar { display: none; }
      .sheet { box-shadow: none; border-radius: 0; border: 1px solid #cbd5e1; }
      .banner { -webkit-print-color-adjust: exact; print-color-adjust: exact; }
      h3 { -webkit-print-color-adjust: exact; print-color-adjust: exact; }
    }
  </style>
</head>
<body>
  <div class="toolbar">
    <button class="btn" onclick="window.print()">Print / Save 1-Page PDF</button>
  </div>
  <article class="sheet">
    <div class="banner">
      <div>
        <div class="eyebrow">Frontier District · Hawk Mountain Council · Fieldhouse Brief</div>
        <h1>${escapeHtml(title)}</h1>
        <div class="sub">${escapeHtml(subtitle)}</div>
      </div>
      <div class="qr-box">
        ${qrSvg}
        <div class="qr-cap">SCAN OFFLINE</div>
      </div>
    </div>
    <div class="content">
      ${formattedLines}
    </div>
    <footer>
      <span>Scouting America SAFEguarding Compliant · Zero Youth PII</span>
      <span>Generated ${escapeHtml(dateLabel)} · Frontier Fieldhouse v3.4</span>
    </footer>
  </article>
</body>
</html>`);
  win.document.close();
  return true;
}
