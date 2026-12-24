import {
  ContactFormat,
  FieldhouseState,
  FlagshipV390State,
  FrontierUnit,
  HmsrStationStatus,
  HmsrTacticalStationPin,
  UnitContactEntry,
} from '../types';
import {
  DEFAULT_COMMISSIONER_RECOGNITION,
  DEFAULT_FUNDRAISER_CALCULATOR,
} from './coachingAndSchedule';
import { resolveActiveProfile } from './v220DefaultsAndHelpers';
import { computeHealthTrendDelta } from './v310Helpers';
import { evaluateTwoLegCarpool } from './v340Features';
import {
  computeCompassBearingAndDistance,
  computeExpirationRadarAlerts,
  computeFundraiserCashBoxSummary,
  resolveFieldCommandV360,
} from './v360FieldSuite';
import {
  countUnitCutoverCompleted,
  evaluateColdExposureProtocol,
  getUnitCutoverChecks,
  resolveFieldOpsV370,
} from './v370FieldSuite';
import { computeOverallDistrictStandings } from './workspaceMergeAndClean';

// ============================================================================
// SIBLING APP ECOSYSTEM CONSTANTS (VERIFIED FROM GEISTY3-DESIGN REPOS)
// ============================================================================

export const FRONTIER_ACTIVITIES_PACKAGE = 'com.chadgeist.frontieractivities';
export const FRONTIER_ACTIVITIES_WEB_URL =
  'https://geisty3-design.github.io/frontier-activities-hub/';

export const GEIST_COMMAND_CENTER_PACKAGE = 'com.geist.commandcenter';
export const GEIST_COMMAND_CENTER_WEB_URL =
  'https://geisty3-design.github.io/geist-command-center/';

// ============================================================================
// DEFAULT HMSR OFFLINE TACTICAL VECTOR MAP LANDMARKS & KLONDIKE STATIONS
// ============================================================================

export const HMSR_MAP_BOUNDS = {
  minLat: 40.6318,
  maxLat: 40.6406,
  minLon: -76.0326,
  maxLon: -76.0218,
} as const;

export interface HmsrFixedLandmark {
  id: string;
  code: string;
  label: string;
  lat: number;
  lon: number;
  kind: 'hq' | 'medical' | 'dining' | 'water' | 'trail';
}

export const HMSR_FIXED_LANDMARKS: HmsrFixedLandmark[] = [
  {
    id: 'lm-parade',
    code: 'HQ',
    label: 'Campmaster HQ & Parade Field',
    lat: 40.635,
    lon: -76.028,
    kind: 'hq',
  },
  {
    id: 'lm-health',
    code: 'MED',
    label: 'Health Lodge & Triage Warming Station',
    lat: 40.6356,
    lon: -76.0268,
    kind: 'medical',
  },
  {
    id: 'lm-dining',
    code: 'DH',
    label: 'Main Dining Hall & Hot Broth Commissary',
    lat: 40.6363,
    lon: -76.0274,
    kind: 'dining',
  },
  {
    id: 'lm-lake',
    code: 'LAKE',
    label: 'HMSR Waterfront & Ice Rescue Overlook',
    lat: 40.6338,
    lon: -76.0258,
    kind: 'water',
  },
  {
    id: 'lm-parking',
    code: 'GATE',
    label: 'Main Gate & Sled Trailer Staging',
    lat: 40.6331,
    lon: -76.0302,
    kind: 'trail',
  },
];

export const DEFAULT_HMSR_STATION_PINS: HmsrTacticalStationPin[] = [
  {
    id: 'pin-st1',
    code: 'ST-1',
    title: 'Sled Inspection & Check-In Gate',
    lat: 40.6344,
    lon: -76.0291,
    status: 'Open',
    hasWarmingTent: true,
    patrolQueueCount: 0,
    leadNote: 'Verify 7-point sled gear checklist & buddy tags',
  },
  {
    id: 'pin-st2',
    code: 'ST-2',
    title: 'Fire-Building & Boiling Water Challenge',
    lat: 40.6369,
    lon: -76.0289,
    status: 'Open',
    hasWarmingTent: false,
    patrolQueueCount: 0,
    leadNote: 'Natural tinder + snow base platform',
  },
  {
    id: 'pin-st3',
    code: 'ST-3',
    title: 'Hypothermia & SAM Splint Ridge Rescue',
    lat: 40.6384,
    lon: -76.0242,
    status: 'Open',
    hasWarmingTent: true,
    patrolQueueCount: 0,
    leadNote: 'North Woods junction — FRS Ch 3 medical link',
  },
  {
    id: 'pin-st4',
    code: 'ST-4',
    title: 'Compass Azimuth & Two-Man Crosscut Saw',
    lat: 40.6375,
    lon: -76.0261,
    status: 'Open',
    hasWarmingTent: false,
    patrolQueueCount: 0,
    leadNote: 'Eye/glove PPE check before saw clock starts',
  },
  {
    id: 'pin-st5',
    code: 'ST-5',
    title: 'Ice-Rescue Throw Bag & Lashing Tripod',
    lat: 40.6342,
    lon: -76.0247,
    status: 'Open',
    hasWarmingTent: true,
    patrolQueueCount: 0,
    leadNote: 'Shoreline throw-zone only — zero ice entry',
  },
];

export const DEFAULT_FLAGSHIP_V390: FlagshipV390State = {
  selectedMapPinId: 'pin-st3',
  hmsrStationPins: DEFAULT_HMSR_STATION_PINS,
  lastVoiceTranscript: '',
};

export function resolveFlagshipV390(v?: FlagshipV390State): FlagshipV390State {
  if (!v) return DEFAULT_FLAGSHIP_V390;
  return {
    selectedMapPinId: v.selectedMapPinId || 'pin-st3',
    hmsrStationPins:
      Array.isArray(v.hmsrStationPins) && v.hmsrStationPins.length > 0
        ? v.hmsrStationPins
        : DEFAULT_HMSR_STATION_PINS,
    lastVoiceTranscript: v.lastVoiceTranscript || '',
    lastEcosystemSyncStamp: v.lastEcosystemSyncStamp,
  };
}

export function cycleHmsrStationStatus(status: HmsrStationStatus): HmsrStationStatus {
  if (status === 'Open') return 'Active Patrol';
  if (status === 'Active Patrol') return 'Warming Tent';
  if (status === 'Warming Tent') return 'Hold';
  return 'Open';
}

/**
 * Projects (lat, lon) onto normalized SVG [0..100, 0..100] canvas coordinates inside HMSR bounds.
 */
export function projectHmsrLatLonToCanvas(
  lat: number,
  lon: number
): { xPct: number; yPct: number; insideBounds: boolean } {
  const rawX =
    ((lon - HMSR_MAP_BOUNDS.minLon) /
      (HMSR_MAP_BOUNDS.maxLon - HMSR_MAP_BOUNDS.minLon)) *
    100;
  const rawY =
    ((HMSR_MAP_BOUNDS.maxLat - lat) /
      (HMSR_MAP_BOUNDS.maxLat - HMSR_MAP_BOUNDS.minLat)) *
    100;
  const insideBounds = rawX >= -5 && rawX <= 105 && rawY >= -5 && rawY <= 105;
  return {
    xPct: Math.min(94, Math.max(6, Math.round(rawX * 10) / 10)),
    yPct: Math.min(92, Math.max(8, Math.round(rawY * 10) / 10)),
    insideBounds,
  };
}

export function encodeHmsrMapPinsQr(pins: HmsrTacticalStationPin[]): string {
  const rows = pins.slice(0, 8).map((p) => {
    const cleanTitle = p.title.replace(/[|;,\n]/g, ' ').trim().slice(0, 28);
    return `${p.code},${cleanTitle},${p.lat.toFixed(4)},${p.lon.toFixed(4)},${p.status},${
      p.hasWarmingTent ? 1 : 0
    },${p.patrolQueueCount}`;
  });
  return `FFH1|HMSRMAP|${rows.join(';')}`;
}

// ============================================================================
// 1. HANDS-FREE "DRIVE-HOME VOICE DEBRIEF" -> STRUCTURED MY.SCOUTING LOG PARSER
// ============================================================================

export interface ParsedVoiceDebriefDraft {
  unitTarget: string; // e.g. 'pack-358', 'paired-358', 'troop-585'
  unitDisplayLabel: string;
  contactFormat: ContactFormat;
  leadersSpokenWith: string;
  strengthsObserved: string;
  collaborativeGoals: string;
  followUpAction: string;
  followUpDueDate: string;
}

function addDaysIso(baseIso: string, days: number): string {
  const [y, m, d] = baseIso.split('-').map(Number);
  const dt = new Date(Date.UTC(y || 2026, (m || 1) - 1, (d || 1) + days));
  return dt.toISOString().slice(0, 10);
}

function resolveNextWeekdayIso(baseIso: string, targetDow0Sun: number): string {
  const [y, m, d] = baseIso.split('-').map(Number);
  const base = new Date(Date.UTC(y || 2026, (m || 1) - 1, d || 1));
  const curDow = base.getUTCDay();
  const delta = ((targetDow0Sun - curDow + 7) % 7) || 7;
  return addDaysIso(baseIso, delta);
}

export function parseVoiceDebriefToContactDraft(
  transcript: string,
  units: FrontierUnit[],
  defaultUnitId = 'pack-358',
  todayIso = new Date().toISOString().slice(0, 10)
): ParsedVoiceDebriefDraft {
  const clean = transcript.replace(/\s+/g, ' ').trim();
  const lower = clean.toLowerCase();

  // 1. Detect Unit or Paired 358 / 585 Visit
  let unitTarget = defaultUnitId;
  let unitDisplayLabel =
    units.find((u) => u.id === defaultUnitId)?.name || 'Pack 358';

  const mentionsPack = /\bpack\b/.test(lower);
  const mentionsTroop = /\btroop\b/.test(lower);
  const mentionsBoth = /\b(both|paired|pack and troop|troop and pack)\b/.test(lower);

  if (/\b358\b/.test(lower)) {
    if ((mentionsPack && mentionsTroop) || mentionsBoth) {
      unitTarget = 'paired-358';
      unitDisplayLabel = 'Pack 358 + Troop 358 (Paired)';
    } else if (mentionsTroop) {
      unitTarget = 'troop-358';
      unitDisplayLabel = 'Troop 358';
    } else {
      unitTarget = 'pack-358';
      unitDisplayLabel = 'Pack 358';
    }
  } else if (/\b585\b/.test(lower)) {
    if ((mentionsPack && mentionsTroop) || mentionsBoth) {
      unitTarget = 'paired-585';
      unitDisplayLabel = 'Pack 585 + Troop 585 (Paired)';
    } else if (mentionsTroop) {
      unitTarget = 'troop-585';
      unitDisplayLabel = 'Troop 585';
    } else {
      unitTarget = 'pack-585';
      unitDisplayLabel = 'Pack 585';
    }
  } else if (/\b307\b/.test(lower)) {
    unitTarget = 'pack-307';
    unitDisplayLabel = 'Pack 307';
  } else if (/\b333\b/.test(lower)) {
    unitTarget = 'pack-333';
    unitDisplayLabel = 'Pack 333';
  }

  // 2. Detect Contact Format
  let contactFormat: ContactFormat = 'In-Person Visit';
  if (/\b(call|called|phone|text|texted|sms)\b/.test(lower)) {
    contactFormat = 'Phone/Text';
  } else if (/\b(email|emailed|inbox)\b/.test(lower)) {
    contactFormat = 'Email Outreach';
  } else if (/\b(committee)\b/.test(lower)) {
    contactFormat = 'Committee Meeting';
  } else if (/\b(roundtable|klondike|derby|district event)\b/.test(lower)) {
    contactFormat = 'District Event';
  }

  // 3. Match Known Adult Roster Names + Conversational "spoke with X"
  const candidateUnits = unitTarget.startsWith('paired-')
    ? units.filter((u) => u.pairedGroup === unitTarget.replace('paired-', ''))
    : units.filter((u) => u.id === unitTarget);

  const matchedLeaders = new Set<string>();
  for (const u of candidateUnits) {
    for (const l of u.leaders) {
      const fullName = l.name.trim();
      if (!fullName) continue;
      const firstName = fullName.split(/\s+/)[0].toLowerCase();
      if (
        lower.includes(fullName.toLowerCase()) ||
        (firstName.length >= 3 && new RegExp(`\\b${firstName}\\b`, 'i').test(clean))
      ) {
        matchedLeaders.add(fullName);
      }
    }
  }

  if (matchedLeaders.size === 0) {
    const spokeMatch = clean.match(
      /(?:talked with|spoke with|spoke to|met with|checked in with)\s+([A-Z][a-z]+(?:\s+[A-Z][a-z]+)?(?:\s+and\s+[A-Z][a-z]+(?:\s+[A-Z][a-z]+)?)?)/
    );
    if (spokeMatch?.[1]) {
      matchedLeaders.add(spokeMatch[1].trim());
    }
  }

  // 4. Split Sentences into Strengths, Collaborative Goals, and Follow-Up
  const clauses = clean
    .split(/(?:[.!?;]|\band need to\b|\bfollow up\b)/i)
    .map((s) => s.trim())
    .filter(Boolean);

  const followMatch = clean.match(
    /(?:follow[- ]?up|need to|will send|remind|action item|check back)[^.!?;]*/i
  );
  const goalMatch = clean.match(
    /(?:goal|working on|planning|preparing|need help|sync|bridging|crossover|renewal)[^.!?;]*/i
  );

  const strengthsObserved =
    clauses[0] ||
    'Positive unit check-in aligned with the Scout Oath and Scout Law.';
  const collaborativeGoals =
    goalMatch?.[0]?.trim() ||
    clauses[1] ||
    'Supporting unit Key 3 seasonal program and 2027 renewal readiness goals.';
  const followUpAction =
    followMatch?.[0]?.trim() ||
    clauses[2] ||
    'Check in before next Frontier Roundtable.';

  // 5. Resolve Relative Follow-Up Date
  let followUpDueDate = addDaysIso(todayIso, 7);
  if (/\btomorrow\b/.test(lower)) {
    followUpDueDate = addDaysIso(todayIso, 1);
  } else {
    const inDays = lower.match(/\bin\s+(\d+)\s+days?\b/);
    if (inDays?.[1]) {
      followUpDueDate = addDaysIso(todayIso, Math.min(90, Number(inDays[1]) || 7));
    } else {
      const weekdays: [RegExp, number][] = [
        [/\bsunday\b/, 0],
        [/\bmonday\b/, 1],
        [/\btuesday\b/, 2],
        [/\bwednesday\b/, 3],
        [/\bthursday\b/, 4],
        [/\bfriday\b/, 5],
        [/\bsaturday\b/, 6],
      ];
      for (const [rx, dow] of weekdays) {
        if (rx.test(lower)) {
          followUpDueDate = resolveNextWeekdayIso(todayIso, dow);
          break;
        }
      }
    }
  }

  return {
    unitTarget,
    unitDisplayLabel,
    contactFormat,
    leadersSpokenWith:
      Array.from(matchedLeaders).join(', ') || 'Unit Key 3 Leadership',
    strengthsObserved,
    collaborativeGoals,
    followUpAction,
    followUpDueDate,
  };
}

// ============================================================================
// 2. COMMISSIONER EARLY-WARNING & UNIT MOMENTUM FORECASTING ENGINE
// ============================================================================

export type MomentumBand = 'thriving' | 'steady' | 'watch-60d' | 'priority-coaching';

export interface UnitMomentumForecast {
  unitId: string;
  unitName: string;
  score100: number;
  band: MomentumBand;
  bandLabel: string;
  daysSinceContact: number | null;
  signals: string[];
  recommendedServiceMove: string;
}

export function computeUnitMomentumForecasts(
  state: FieldhouseState,
  todayIso = new Date().toISOString().slice(0, 10)
): UnitMomentumForecast[] {
  const v370 = resolveFieldOpsV370(state.fieldOpsV370);
  const alerts = computeExpirationRadarAlerts(
    state.units,
    state.profileOverride?.name || 'Chad Geist',
    todayIso
  );
  const [ty, tm, td] = todayIso.split('-').map(Number);
  const todayUtc = Date.UTC(ty || 2026, (tm || 1) - 1, td || 1);

  return state.units
    .map((unit) => {
      let score = 84;
      const signals: string[] = [];

      // Contact recency
      const unitLogs = state.contacts
        .filter((c) => c.unitId === unit.id)
        .sort((a, b) => b.contactDate.localeCompare(a.contactDate));
      const latest = unitLogs[0];
      let daysSince: number | null = null;
      if (!latest) {
        score -= 18;
        signals.push('No logged visit yet in current baseline');
      } else {
        const [cy, cm, cd] = latest.contactDate.split('-').map(Number);
        daysSince = Math.max(
          0,
          Math.round((todayUtc - Date.UTC(cy || 2026, (cm || 1) - 1, cd || 1)) / 86400000)
        );
        if (daysSince >= 35) {
          score -= 22;
          signals.push(`${daysSince}d since last contact (35d+ red threshold)`);
        } else if (daysSince >= 25) {
          score -= 10;
          signals.push(`${daysSince}d since last contact (due within 10d)`);
        } else {
          score += 6;
        }
      }

      // Named Key-3 depth
      const namedLeaders = unit.leaders.filter((l) => l.name.trim().length > 0).length;
      if (namedLeaders < 2) {
        score -= 12;
        signals.push(`Only ${namedLeaders} named Key-3 contact(s) on file`);
      }

      // 60-day YPT / Charter radar alerts
      const unitAlerts = alerts.filter((a) => a.unitId === unit.id);
      if (unitAlerts.length > 0) {
        score -= Math.min(24, unitAlerts.length * 10);
        signals.push(`${unitAlerts.length} 60-day YPT/Charter expiration item(s)`);
      }

      // Jan 1, 2027 Cutover readiness
      const cutDone = countUnitCutoverCompleted(getUnitCutoverChecks(v370, unit.id));
      if (cutDone === 4) {
        score += 6;
      } else if (cutDone === 0) {
        score -= 6;
        signals.push('2027 Grace-Sunset check-in not yet marked');
      }

      // Health pulse average & historical trend
      const avgPulse =
        (unit.health.membership +
          unit.health.leadership +
          unit.health.program +
          unit.health.advancement +
          unit.health.renewalReadiness) /
        5;
      score += Math.round((avgPulse - 3) * 8);

      const trendDelta = computeHealthTrendDelta(unit);
      if (trendDelta < -0.2) {
        score -= 10;
        signals.push(`Health pulse trending ${trendDelta.toFixed(1)} vs. prior snapshot`);
      } else if (trendDelta > 0.2) {
        score += 5;
      }

      const clamped = Math.max(15, Math.min(100, score));
      let band: MomentumBand = 'thriving';
      let bandLabel = 'Thriving Momentum';
      let move =
        'Celebrate unit strengths at Oley Roundtable and maintain steady monthly check-in.';

      if (clamped < 52) {
        band = 'priority-coaching';
        bandLabel = 'Priority Coaching Needed';
        move =
          'Schedule a supportive 15-minute Key-3 coffee/phone check-in this week and review Dec 31 grace-sunset + leadership bench.';
      } else if (clamped < 70) {
        band = 'watch-60d';
        bandLabel = '60-Day Early-Warning Watch';
        move =
          unit.unitType === 'Pack'
            ? 'Send friendly 2027 check-in text, verify Key-3 SAFEguarding currency, and check spring AOL troop visit date.'
            : 'Check in with SM/CC on winter Klondike patrol attendance and GTA 7.0.4.3 Jan 1 rank grandfathering.';
      } else if (clamped < 85) {
        band = 'steady';
        bandLabel = 'Steady · On Pace';
        move =
          'Confirm meeting night/venue and invite Key 3 to next 2nd Wednesday Roundtable at Christ Lutheran Church, Oley.';
      }

      if (signals.length === 0) {
        signals.push('Current contact cadence & Key-3 roster healthy');
      }

      return {
        unitId: unit.id,
        unitName: unit.name,
        score100: clamped,
        band,
        bandLabel,
        daysSinceContact: daysSince,
        signals,
        recommendedServiceMove: move,
      };
    })
    .sort((a, b) => a.score100 - b.score100);
}

// ============================================================================
// 3. CROSS-APP PIXEL ECOSYSTEM BRIDGE (FIELDHOUSE <-> ACTIVITIES HUB & COMMAND CENTER)
// ============================================================================

export interface ParsedEcosystemPacket {
  sourceApp: string;
  targetChannel: 'ACTIVITIES' | 'COMMAND';
  generatedAt: string;
  summaryLines: string[];
  patrolCountUpdate?: { activityTitleContains: string; patrolCount: number };
  incomingMilestones?: { title: string; date: string; location: string }[];
}

export function buildFrontierActivitiesHandoffPacket(state: FieldhouseState): string {
  const v360 = resolveFieldCommandV360(state.fieldCommandV360);
  const v370 = resolveFieldOpsV370(state.fieldOpsV370);
  const v390 = resolveFlagshipV390(state.flagshipV390);
  const cold = evaluateColdExposureProtocol(v370.klondikeTempF, v370.klondikeWindMph);
  const standings = computeOverallDistrictStandings(
    state.stationJudge || {
      activeStationName: 'Klondike Station',
      timerMinutesDefault: 12,
      entries: [],
    }
  );

  const payload = {
    v: 1,
    sourceApp: 'Frontier Fieldhouse v3.9.0',
    targetChannel: 'ACTIVITIES',
    generatedAt: new Date().toISOString(),
    roundtableVenue: state.roundtable.location,
    nextRoundtableDate: state.roundtable.nextMeetingDate,
    klondikeWindChillF: cold.windChillF,
    recommendedWarmupMin: cold.recommendedRotationMinutes,
    radioNet: v360.radioChannels.map((r) => ({
      ch: r.channelLabel,
      role: r.assignment,
      lead: r.leadAdult,
    })),
    hmsrStations: v390.hmsrStationPins.map((p) => ({
      code: p.code,
      title: p.title,
      status: p.status,
      warmingTent: p.hasWarmingTent,
      queue: p.patrolQueueCount,
    })),
    frontierEvents: state.districtActivities
      .filter((a) => a.isFrontier)
      .map((a) => ({
        title: a.title,
        dateLabel: a.dateLabel,
        stage: a.stage,
        patrolCount: a.patrolCount,
      })),
    scoredPatrolsCount: standings.length,
  };
  return `FFH1|ECOSYSTEM|ACTIVITIES|${JSON.stringify(payload)}`;
}

export function buildGeistCommandCenterHandoffPacket(state: FieldhouseState): string {
  const forecasts = computeUnitMomentumForecasts(state);
  const topUnits = forecasts.slice(0, 3).map((f) => ({
    unit: f.unitName,
    score: f.score100,
    band: f.bandLabel,
    nextMove: f.recommendedServiceMove,
  }));
  const unsyncedCount = state.contacts.filter((c) => !c.syncedToMyScouting).length;
  const activeCamp = state.troopCampaigns.find((c) => c.status === 'Active');

  const payload = {
    v: 1,
    sourceApp: 'Frontier Fieldhouse v3.9.0',
    targetChannel: 'COMMAND',
    generatedAt: new Date().toISOString(),
    scoutingSummary: {
      unsyncedMyScoutingLogs: unsyncedCount,
      nextFrontierRt: `${state.roundtable.nextMeetingDate} @ ${state.roundtable.location}`,
      topUnitTouchpoints: topUnits,
      troop377Focus: activeCamp
        ? `${activeCamp.title} (${activeCamp.keyDateLabel})`
        : state.outingCalculator.outingName,
    },
  };
  return `FFH1|ECOSYSTEM|COMMAND|${JSON.stringify(payload)}`;
}

export function parseIncomingEcosystemPacket(raw: string): ParsedEcosystemPacket | null {
  const trimmed = (raw || '').trim();
  const prefixMatch = trimmed.match(/^FFH1\|ECOSYSTEM\|(ACTIVITIES|COMMAND)\|(.+)$/s);
  const jsonCandidate = prefixMatch ? prefixMatch[2] : trimmed.startsWith('{') ? trimmed : '';
  if (!jsonCandidate) return null;

  try {
    const obj = JSON.parse(jsonCandidate) as Record<string, unknown>;
    const sourceApp = String(obj.sourceApp || 'Sibling Pixel App');
    const targetChannel =
      prefixMatch?.[1] === 'COMMAND' || obj.targetChannel === 'COMMAND'
        ? 'COMMAND'
        : 'ACTIVITIES';
    const summaryLines: string[] = [];

    if (Array.isArray(obj.frontierEvents)) {
      for (const ev of obj.frontierEvents.slice(0, 3) as Record<string, unknown>[]) {
        summaryLines.push(
          `${String(ev.title || 'District Event')}: ${Number(ev.patrolCount) || 0} patrols (${String(
            ev.stage || 'Planning'
          )})`
        );
      }
    }
    if (obj.scoutingSummary && typeof obj.scoutingSummary === 'object') {
      const ss = obj.scoutingSummary as Record<string, unknown>;
      if (ss.nextFrontierRt) summaryLines.push(`RT: ${String(ss.nextFrontierRt)}`);
      if (ss.troop377Focus) summaryLines.push(`Troop 377: ${String(ss.troop377Focus)}`);
    }

    let patrolCountUpdate:
      | { activityTitleContains: string; patrolCount: number }
      | undefined;
    if (Array.isArray(obj.frontierEvents) && obj.frontierEvents.length > 0) {
      const firstEv = obj.frontierEvents[0] as Record<string, unknown>;
      if (typeof firstEv.patrolCount === 'number' && firstEv.title) {
        patrolCountUpdate = {
          activityTitleContains: String(firstEv.title).slice(0, 18),
          patrolCount: Math.max(0, firstEv.patrolCount),
        };
      }
    }

    const incomingMilestones: { title: string; date: string; location: string }[] = [];
    if (Array.isArray(obj.milestones)) {
      for (const m of obj.milestones as Record<string, unknown>[]) {
        if (m.title && /^\d{4}-\d{2}-\d{2}$/.test(String(m.date || ''))) {
          incomingMilestones.push({
            title: String(m.title),
            date: String(m.date),
            location: String(m.location || 'Frontier District'),
          });
        }
      }
    }

    return {
      sourceApp,
      targetChannel,
      generatedAt: String(obj.generatedAt || new Date().toISOString()),
      summaryLines:
        summaryLines.length > 0
          ? summaryLines
          : [`Verified ecosystem packet from ${sourceApp}`],
      patrolCountUpdate,
      incomingMilestones,
    };
  } catch {
    return null;
  }
}

// ============================================================================
// 4. 1-TAP ZERO-LOGIN MOBILE HTML "CREW & KEY-3 VISUAL BRIEFS" (NO PRIVATE NOTES)
// ============================================================================

export type VisualBriefTemplateId =
  | 'feb8-delivery-crew'
  | 'klondike-station-card'
  | 'unit-key3-2027-sheet';

function escapeHtml(text: string): string {
  return (text || '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

/**
 * Generates a self-contained, zero-login responsive HTML visual brief card.
 * STRICT PRIVACY GUARDRAIL: Never reads unit.confidentialCoachingNote or youth PII.
 */
export function buildShareableVisualBriefHtml(
  state: FieldhouseState,
  templateId: VisualBriefTemplateId,
  targetUnitId = 'pack-358'
): { filename: string; title: string; html: string; plainSummary: string } {
  const profile = resolveActiveProfile(state.profileOverride);
  const v360 = resolveFieldCommandV360(state.fieldCommandV360);
  const v370 = resolveFieldOpsV370(state.fieldOpsV370);
  const v390 = resolveFlagshipV390(state.flagshipV390);
  const boxCalc = state.fundraiserCalculator || DEFAULT_FUNDRAISER_CALCULATOR;
  const todayIso = new Date().toISOString().slice(0, 10);

  let title = '';
  let subtitle = '';
  let filename = '';
  let sectionsHtml = '';
  let plainSummary = '';

  if (templateId === 'feb8-delivery-crew') {
    const totalDozens = boxCalc.originalGlazedDozens + boxCalc.specialtyAssortedDozens;
    const donutCases = Math.ceil(totalDozens / 12);
    const coffeeCases = Math.ceil(boxCalc.givingBeanBags / 16);
    title = 'Troop 377 — Feb 8, 2027 Delivery Crew & Table Station Card';
    subtitle = `Krispy Kreme & Giving Bean Winter Fundraiser • Prepared by ${profile.name}`;
    filename = `troop-377-feb8-delivery-crew-${todayIso}.html`;

    const shiftRows = v370.fundraiserShifts
      .map(
        (s) =>
          `<div class="row"><div><strong>${escapeHtml(s.windowLabel)}</strong> — ${escapeHtml(
            s.stationTitle
          )}<div class="muted">${escapeHtml(s.notes || '')}</div></div><span class="pill">${escapeHtml(
            s.leadCollaborator
          )} · ${escapeHtml(s.status)}</span></div>`
      )
      .join('');

    sectionsHtml = `
      <div class="metrics">
        <div class="metric"><span class="k">Donut Volume</span><strong>${totalDozens} doz (${donutCases} cases)</strong></div>
        <div class="metric"><span class="k">Giving Bean</span><strong>${boxCalc.givingBeanBags} bags (${coffeeCases} cases)</strong></div>
        <div class="metric"><span class="k">Family Pickups</span><strong>${boxCalc.familyPickupSlotsCompleted}/${boxCalc.familyPickupSlotsTotal}</strong></div>
      </div>
      <h2>Delivery-Day Volunteer Stations (Two-Deep Floor Coverage)</h2>
      <div class="card">${shiftRows}</div>
    `;
    plainSummary = `${title}\nDonuts: ${totalDozens} doz (${donutCases} cases) | Coffee: ${boxCalc.givingBeanBags} bags (${coffeeCases} cases)\n` +
      v370.fundraiserShifts
        .map((s) => `• ${s.windowLabel} ${s.stationTitle}: ${s.leadCollaborator} [${s.status}]`)
        .join('\n');
  } else if (templateId === 'klondike-station-card') {
    const cold = evaluateColdExposureProtocol(v370.klondikeTempF, v370.klondikeWindMph);
    title = 'Frontier District — Jan 16 HMSR Klondike Judge & Radio Pocket Card';
    subtitle = `Hawk Mountain Scout Reservation • ${profile.district}, ${profile.council}`;
    filename = `frontier-hmsr-klondike-pocket-card-${todayIso}.html`;

    const stationRows = v390.hmsrStationPins
      .map(
        (p) =>
          `<div class="row"><div><strong>${escapeHtml(p.code)} · ${escapeHtml(
            p.title
          )}</strong><div class="muted">${p.lat.toFixed(4)}, ${p.lon.toFixed(4)} — ${escapeHtml(
            p.leadNote || ''
          )}</div></div><span class="pill">${escapeHtml(p.status)}${
            p.hasWarmingTent ? ' · 🔥 Warm Tent' : ''
          }</span></div>`
      )
      .join('');

    const radioRows = v360.radioChannels
      .map(
        (r) =>
          `<div class="row"><div><strong>${escapeHtml(r.channelLabel)}</strong> — ${escapeHtml(
            r.assignment
          )}</div><span class="pill">${escapeHtml(r.leadAdult || 'Station Net')}</span></div>`
      )
      .join('');

    sectionsHtml = `
      <div class="metrics">
        <div class="metric"><span class="k">NWS Wind-Chill</span><strong>${cold.windChillF}°F (${v370.klondikeTempF}°F / ${v370.klondikeWindMph} mph)</strong></div>
        <div class="metric"><span class="k">Warming Rotation</span><strong>Every ${cold.recommendedRotationMinutes} min</strong></div>
        <div class="metric"><span class="k">2027 GTSS Rule</span><strong>Two-Deep 21+ Activity-Wide</strong></div>
      </div>
      <h2>HMSR Tactical Station Coordinates</h2>
      <div class="card">${stationRows}</div>
      <h2>FRS / GMRS District Event Radio Net</h2>
      <div class="card">${radioRows}</div>
    `;
    plainSummary =
      `${title}\nWind-Chill: ${cold.windChillF}°F (Rotate every ${cold.recommendedRotationMinutes}m)\n` +
      v390.hmsrStationPins.map((p) => `• ${p.code} ${p.title} (${p.lat.toFixed(4)}, ${p.lon.toFixed(4)})`).join('\n');
  } else {
    const unit = state.units.find((u) => u.id === targetUnitId) || state.units[0];
    const checks = getUnitCutoverChecks(v370, unit.id);
    title = `${unit.name} — 2027 Renewal, GTSS & Bridging Quick-Action Sheet`;
    subtitle = `Shared by ${profile.name} • Frontier District Unit Commissioner`;
    filename = `${unit.id}-2027-key3-action-sheet-${todayIso}.html`;

    const items = [
      {
        done: checks.graceRosterCleared,
        label: 'Dec 31, 2026 Grace-Period Sunset Cleared',
        note: 'Active paid registration required starting Jan 1, 2027 for all youth & adult participants.',
      },
      {
        done: checks.key3YptVerified,
        label: 'Key-3 & Outing Adult SAFEguarding / YPT Verified',
        note: 'Confirm all registered 21+ leaders hold unexpired SAFEguarding Youth training on my.scouting.',
      },
      {
        done: checks.gtss2027Shared,
        label: 'Early 2027 Guide to Safe Scouting Redlines Shared',
        note: 'Activity-wide 21+ two-deep (MBC-only Code 42 excluded), overnight female 21+ leader scope, and e-scooter ban.',
      },
      {
        done: checks.gtaGrandfatheringBriefed,
        label:
          unit.unitType === 'Troop'
            ? 'Jan 1, 2027 GTA 7.0.4.3 Rank & Badge Grandfathering Briefed'
            : 'Spring Arrow of Light Troop Visits & Bridging Timeline Confirmed',
        note:
          unit.unitType === 'Troop'
            ? 'Scouts underway before Jan 1 may finish current rank/badge under prior rules; new starts use 2027 rules.'
            : 'Connect AOL families with Frontier troops and next 2nd Wednesday Roundtable in Oley.',
      },
    ];

    sectionsHtml = `
      <div class="metrics">
        <div class="metric"><span class="k">Unit</span><strong>${escapeHtml(unit.name)}</strong></div>
        <div class="metric"><span class="k">Next Frontier RT</span><strong>${escapeHtml(state.roundtable.nextMeetingDate)} (7:00 PM)</strong></div>
        <div class="metric"><span class="k">RT Venue</span><strong>Christ Lutheran, Oley PA</strong></div>
      </div>
      <h2>2027 Key-3 Readiness Checklist</h2>
      <div class="card">${items
        .map(
          (i) =>
            `<div class="row"><div><strong>${i.done ? '✅' : '⬜'} ${escapeHtml(
              i.label
            )}</strong><div class="muted">${escapeHtml(i.note)}</div></div></div>`
        )
        .join('')}</div>
    `;
    plainSummary =
      `${title}\nNext Roundtable: ${state.roundtable.nextMeetingDate} @ ${state.roundtable.location}\n` +
      items.map((i) => `${i.done ? '[x]' : '[ ]'} ${i.label}`).join('\n');
  }

  const html = `<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8" />
<meta name="viewport" content="width=device-width,initial-scale=1" />
<title>${escapeHtml(title)}</title>
<style>
  body { margin:0; font-family:-apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,sans-serif; background:#0f1f18; color:#edf5f0; padding:20px; line-height:1.5; }
  .wrap { max-width:760px; margin:0 auto; background:#152920; border:1px solid rgba(243,190,88,0.28); border-radius:22px; padding:22px; }
  .eyebrow { color:#f3be58; font-size:11px; font-weight:800; text-transform:uppercase; letter-spacing:0.08em; }
  h1 { margin:4px 0 4px; font-size:21px; }
  h2 { margin:18px 0 8px; font-size:14px; color:#f3be58; text-transform:uppercase; letter-spacing:0.05em; }
  .sub { color:#9bb3a6; font-size:13px; margin-bottom:14px; }
  .metrics { display:grid; grid-template-columns:repeat(auto-fit,minmax(170px,1fr)); gap:10px; margin-bottom:14px; }
  .metric { background:#102019; border-radius:14px; padding:12px; border:1px solid rgba(255,255,255,0.08); }
  .metric .k { display:block; font-size:11px; color:#9bb3a6; }
  .metric strong { font-size:15px; color:#fff; }
  .card { background:#102019; border-radius:16px; padding:8px 14px; border:1px solid rgba(255,255,255,0.08); }
  .row { display:flex; flex-wrap:wrap; justify-content:space-between; align-items:center; gap:8px; padding:10px 0; border-bottom:1px solid rgba(255,255,255,0.07); font-size:13px; }
  .row:last-child { border-bottom:none; }
  .muted { color:#9bb3a6; font-size:12px; margin-top:2px; }
  .pill { background:rgba(243,190,88,0.18); color:#f3be58; border-radius:999px; padding:3px 10px; font-size:11px; font-weight:700; white-space:nowrap; }
  .foot { margin-top:16px; font-size:11px; color:#9bb3a6; display:flex; justify-content:space-between; flex-wrap:wrap; gap:8px; }
  @media print { body { background:#fff; color:#111; padding:0; } .wrap,.metric,.card { background:#fff; color:#111; border-color:#ccc; } .eyebrow,h2,.pill { color:#8a5a00; } .muted,.sub,.foot { color:#444; } }
</style>
</head>
<body>
  <div class="wrap">
    <div class="eyebrow">Frontier Fieldhouse Visual Brief • Zero Youth PII</div>
    <h1>${escapeHtml(title)}</h1>
    <div class="sub">${escapeHtml(subtitle)}</div>
    ${sectionsHtml}
    <div class="foot">
      <span>Generated ${todayIso} • Scouting America SAFEguarding Compliant (No Youth PII / No Confidential Notes)</span>
      <span>${escapeHtml(profile.name)} (#${escapeHtml(profile.bsaId)})</span>
    </div>
  </div>
</body>
</html>`;

  return { filename, title, html, plainSummary };
}

// ============================================================================
// 5. ROLE-SEPARATED COMMITTEE-NIGHT PACKET BUILDER (6:15 DC HUDDLE vs TROOP 377)
// ============================================================================

export function buildDistrictCommissionerHuddlePacket(
  state: FieldhouseState,
  todayIso = new Date().toISOString().slice(0, 10)
): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const rec = state.commissionerRecognition || DEFAULT_COMMISSIONER_RECOGNITION;
  const v360 = resolveFieldCommandV360(state.fieldCommandV360);
  const forecasts = computeUnitMomentumForecasts(state, todayIso);
  const outreach = state.droppedYouthOutreach;
  const totalOutreach =
    outreach.activePaidRenewalNeedsSync +
    outreach.bouncedEmailsForPhoneText +
    outreach.confirmedSteppingBackOrMoved +
    outreach.awaitingReply;

  const openDeItems = v360.deActionQueue.filter((i) => !i.resolved);

  return [
    `FRONTIER DISTRICT COMMISSIONER 6:15 PM HUDDLE PACKET (${todayIso})`,
    `Prepared by: ${profile.name} (BSA ID #${profile.bsaId})`,
    `For: Andy Rimby (DC/RTC) & Abby Wertman (Frontier DE)`,
    `Venue: ${state.roundtable.location}`,
    `Guardrail: Strictly Frontier Commissioner & District Activities scope (Troop 377 internal business & confidential coaching notes excluded; zero youth PII).`,
    `====================================================================`,
    ``,
    `1. 6-UNIT PORTFOLIO MOMENTUM & CONTACT STATUS`,
    ...forecasts.map(
      (f) =>
        `• ${f.unitName}: ${f.bandLabel} (${f.score100}/100) | Last Contact: ${
          f.daysSinceContact === null ? 'Pending baseline log' : `${f.daysSinceContact}d ago`
        } | Next Move: ${f.recommendedServiceMove}`
    ),
    `• Unsynced my.scouting Logs in Queue: ${
      state.contacts.filter((c) => !c.syncedToMyScouting).length
    } | Roundtables Attended: ${rec.roundtablesAttendedThisYear}/9+`,
    ``,
    `2. DROPPED-YOUTH & RENEWAL SYNC SUMMARY (AGGREGATE ONLY — ${totalOutreach} FAMILIES)`,
    `• Active Paid Renewal Needing Council Registrar Sync: ${outreach.activePaidRenewalNeedsSync}`,
    `• Bounced Emails Queued for Phone/Text: ${outreach.bouncedEmailsForPhoneText}`,
    `• Confirmed Stepping Back / Moved: ${outreach.confirmedSteppingBackOrMoved}`,
    `• Awaiting Family Reply: ${outreach.awaitingReply}`,
    ``,
    `3. OPEN "ASK ANDY / ABBY" COUNCIL & REGISTRAR ITEMS (${openDeItems.length})`,
    ...(openDeItems.length > 0
      ? openDeItems.map((i) => `• [${i.unitLabel}] ${i.question}`)
      : ['• No open registrar escalations; confirm Feb–Jun 2027 Black Pug 2nd Wednesday RT series at Christ Lutheran Church, Oley.']),
    ``,
    `4. 7:00 PM ROUNDTABLE & FRONTIER ACTIVITIES READINESS`,
    `• Breakout Topic: ${state.roundtable.workshopBreakoutTopic} (${state.roundtable.workshopAudience})`,
    ...state.districtActivities
      .filter((a) => a.isFrontier)
      .map((a) => `• ${a.title} (${a.dateLabel}): Stage=${a.stage} | Patrols=${a.patrolCount}`),
  ].join('\n');
}

export function buildTroop377CommitteeNightPacket(
  state: FieldhouseState,
  todayIso = new Date().toISOString().slice(0, 10)
): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const boxCalc = state.fundraiserCalculator || DEFAULT_FUNDRAISER_CALCULATOR;
  const v360 = resolveFieldCommandV360(state.fieldCommandV360);
  const v370 = resolveFieldOpsV370(state.fieldOpsV370);
  const cashSummary = computeFundraiserCashBoxSummary(v360.cashBox);
  const twoLeg = evaluateTwoLegCarpool(state.outingCalculator);
  const hmsr = state.hmsrCamp;

  const totalDozens = boxCalc.originalGlazedDozens + boxCalc.specialtyAssortedDozens;
  const donutCases = Math.ceil(totalDozens / 12);
  const coffeeCases = Math.ceil(boxCalc.givingBeanBags / 16);

  return [
    `TROOP 377 COMMITTEE NIGHT — ASM & SPECIAL EVENTS REPORT (${todayIso})`,
    `Prepared by: ${profile.name} (ASM & Special Events Chair, Troop 377)`,
    `Team: Jenna Savitsky, Caryn, Lauren Brensinger, Ryan Parsons, Chad Geist`,
    `Guardrail: Troop 377 operations only — aggregate counts only, zero youth PII.`,
    `====================================================================`,
    ``,
    `1. FEB 8, 2027 KRISPY KREME & GIVING BEAN WINTER FUNDRAISER`,
    `• Current Order Tallies: ${totalDozens} Donut Dozens (${donutCases} cases) | ${boxCalc.givingBeanBags} Giving Bean Bags (${coffeeCases} cases)`,
    `• Family Pickup Progress: ${boxCalc.familyPickupSlotsCompleted}/${boxCalc.familyPickupSlotsTotal} slots`,
    `• Delivery-Day Crew Shifts Assigned: ${
      v370.fundraiserShifts.filter((s) => s.status !== 'Open').length
    }/${v370.fundraiserShifts.length}`,
    `• Cash Box & Walk-Up POS Net Deposit Ready: $${cashSummary.netTreasurerDeposit} (Walk-Up Extra Sold: ${v360.cashBox.extraDozensSold} doz / ${v360.cashBox.extraBagsSold} bags)`,
    ``,
    `2. UPCOMING OUTING & EARLY 2027 GTSS COMPLIANCE (${state.outingCalculator.outingName})`,
    `• Headcount: ${state.outingCalculator.youthCount} Youth + ${
      state.outingCalculator.registered21PlusLeaders +
      state.outingCalculator.additionalAdultDrivers
    } Adults (${twoLeg.totalPassengers} total seats needed)`,
    `• Two-Deep 21+ Leadership: ${twoLeg.hasTwoDeep21Plus ? 'PASS' : 'NEEDS 2+ REGISTERED 21+ LEADERS'}`,
    `• Overnight Female 21+ Rule: ${twoLeg.femaleLeaderSatisfied ? 'PASS' : 'NEEDS FEMALE 21+ LEADER'}`,
    `• Two-Leg Seatbelts (Outbound / Return): ${twoLeg.outbound.seatbelts}b / ${twoLeg.returnLeg.seatbelts}b (${
      twoLeg.allCompliant ? 'GTSS COMPLIANT' : 'CHECK FLEET'
    })`,
    ``,
    `3. 2027 HAWK MOUNTAIN SCOUT RESERVATION (HMSR) SUMMER CAMP PREP`,
    `• Committed Counts: ${hmsr.youthAttendingCount} Scouts | ${hmsr.adultsAttendingCount} Adults (${hmsr.adultCoverageRoster.length} adult windows on roster)`,
    `• AHMR Medical Readiness (Counts Only): Youth Parts A+B ${hmsr.youthPartsABCount}/${hmsr.youthAttendingCount} | Youth Part C Physicals ${hmsr.youthPartCPhysicalCount}/${hmsr.youthAttendingCount} | Adult A+B+C ${hmsr.adultsPartsABCCount}/${hmsr.adultsAttendingCount}`,
    `• Deposit Milestones Completed: ${
      hmsr.depositMilestones.filter((m) => m.completed).length
    }/${hmsr.depositMilestones.length}`,
  ].join('\n');
}
