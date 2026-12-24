import {
  FieldCheckpointEntry,
  FieldhouseState,
  FrontierUnit,
  MissionModeId,
  PatrolTrailCheckIn,
  PlatformV400State,
  QuartermasterGearItem,
  TabId,
  UnitServicePlanGoal,
  UspGoalCategory,
  UspGoalStatus,
} from '../types';
import { DEFAULT_FUNDRAISER_CALCULATOR } from './coachingAndSchedule';
import {
  DEFAULT_FIELD_SAFETY,
  DEFAULT_QUARTERMASTER_DUTY,
  DEFAULT_STATION_JUDGE,
  resolveActiveProfile,
} from './v220DefaultsAndHelpers';
import { evaluateTwoLegCarpool } from './v340Features';
import {
  computeFundraiserCashBoxSummary,
  ensureFieldCommandV360,
} from './v360FieldSuite';
import {
  evaluateColdExposureProtocol,
  evaluateDriverManifestSafety,
  OKPIK_WINTER_CHECKLIST_ITEMS,
  resolveFieldOpsV370,
} from './v370FieldSuite';
import {
  computeUnitMomentumForecasts,
  resolveFlagshipV390,
} from './v390FlagshipSuite';
import { computeOverallDistrictStandings } from './workspaceMergeAndClean';

// ============================================================================
// DEFAULT V4.0.0 PLATFORM STATE (CLEAN REAL-DATA BASELINE — ZERO FAKE METRICS)
// ============================================================================

export const DEFAULT_PLATFORM_V400: PlatformV400State = {
  missionMode: 'standard',
  vaultPinHash: '',
  vaultAutoLockConfidential: false,
  checkpoints: [],
  unitServicePlanGoals: [],
  patrolTrailAccountability: [],
  klondikeRotationStartedEpochMs: null,
};

export function resolvePlatformV400(v?: PlatformV400State): PlatformV400State {
  if (!v) return DEFAULT_PLATFORM_V400;
  return {
    missionMode: v.missionMode || 'standard',
    vaultPinHash: v.vaultPinHash || '',
    vaultPasskeyCredentialId: v.vaultPasskeyCredentialId,
    vaultAutoLockConfidential: Boolean(v.vaultAutoLockConfidential),
    checkpoints: Array.isArray(v.checkpoints) ? v.checkpoints : [],
    unitServicePlanGoals: Array.isArray(v.unitServicePlanGoals) ? v.unitServicePlanGoals : [],
    patrolTrailAccountability: Array.isArray(v.patrolTrailAccountability)
      ? v.patrolTrailAccountability
      : [],
    klondikeRotationStartedEpochMs:
      typeof v.klondikeRotationStartedEpochMs === 'number'
        ? v.klondikeRotationStartedEpochMs
        : null,
  };
}

// ============================================================================
// 1. ROLE-AWARE "MISSION MODE" SWITCHER & UNIFIED TODAY COCKPIT
// ============================================================================

export interface MissionModeDescriptor {
  id: MissionModeId;
  shortLabel: string;
  title: string;
  primaryTab: TabId;
  badge: string;
  subtitle: string;
}

export const MISSION_MODES: MissionModeDescriptor[] = [
  {
    id: 'standard',
    shortLabel: 'All Roles',
    title: 'Unified Frontier & Troop 377 Command',
    primaryTab: 'units',
    badge: 'V4.0 COMMAND',
    subtitle: '6 Frontier Units · Oley Roundtable · Troop 377 · 2027 Policy',
  },
  {
    id: 'unit-visit-night',
    shortLabel: 'Unit Visit',
    title: 'Unit Visit & Voice Coaching Mode',
    primaryTab: 'units',
    badge: 'COMMISSIONER',
    subtitle: 'Priority unit dossier, Voice Debrief mic, Unit Service Plan & 2027 cutover',
  },
  {
    id: 'oley-rt-night',
    shortLabel: 'Oley RT',
    title: '2nd Wednesday Oley Roundtable Night',
    primaryTab: 'roundtable',
    badge: '6:15 DC / 7:00 RT',
    subtitle: 'Christ Lutheran Church, Oley · Andy & Abby Huddle · 6-Unit Roll Call',
  },
  {
    id: 'hmsr-klondike-command',
    shortLabel: 'HMSR Klondike',
    title: 'HMSR Klondike & Mayor HQ Race Control',
    primaryTab: 'roundtable',
    badge: 'JAN 16 TRAIL HQ',
    subtitle: 'NWS Wind-Chill timer, Offline HMSR Map, Mayor QR Scoreboard & Certificates',
  },
  {
    id: 'feb8-fundraiser-dock',
    shortLabel: 'Feb 8 Dock',
    title: 'Feb 8 Krispy Kreme & Giving Bean Dock',
    primaryTab: 'troop377',
    badge: 'TROOP 377 POS',
    subtitle: 'Master case counts, 4-shift floor board, family pickups & cash box deposit',
  },
];

export interface MissionActionTile {
  id: string;
  eyebrow: string;
  headline: string;
  detail: string;
  targetTab: TabId;
  targetDomId?: string;
}

export function buildMissionCockpitTiles(
  state: FieldhouseState,
  todayIso = new Date().toISOString().slice(0, 10)
): MissionActionTile[] {
  const v400 = resolvePlatformV400(state.platformV400);
  const v360 = ensureFieldCommandV360(state.fieldCommandV360);
  const v370 = resolveFieldOpsV370(state.fieldOpsV370);
  const v390 = resolveFlagshipV390(state.flagshipV390);
  const forecasts = computeUnitMomentumForecasts(state, todayIso);
  const priorityUnit = forecasts[0];
  const unsyncedCount = state.contacts.filter((c) => !c.syncedToMyScouting).length;
  const activeUspCount = v400.unitServicePlanGoals.filter(
    (g) => g.status !== 'Celebrated'
  ).length;
  const cold = evaluateColdExposureProtocol(v370.klondikeTempF, v370.klondikeWindMph);
  const standings = computeOverallDistrictStandings(
    state.stationJudge || DEFAULT_STATION_JUDGE
  );
  const boxCalc = state.fundraiserCalculator || DEFAULT_FUNDRAISER_CALCULATOR;
  const totalDozens = boxCalc.originalGlazedDozens + boxCalc.specialtyAssortedDozens;
  const cashSummary = computeFundraiserCashBoxSummary(v360.cashBox);
  const lifecycle = evaluateTroop377OutingLifecycle(state);

  if (v400.missionMode === 'unit-visit-night') {
    return [
      {
        id: 'mm-priority-unit',
        eyebrow: 'Priority Unit Touchpoint',
        headline: priorityUnit
          ? `${priorityUnit.unitName} (${priorityUnit.score100}/100)`
          : '6-Unit Portfolio Ready',
        detail: priorityUnit?.recommendedServiceMove || 'Open unit dossier & Key-3 roster',
        targetTab: 'units',
        targetDomId: 'v390-momentum-forecast',
      },
      {
        id: 'mm-voice-log',
        eyebrow: 'Drive-Home Voice Debrief',
        headline:
          unsyncedCount > 0
            ? `${unsyncedCount} Unsynced my.scouting Log(s)`
            : 'Speak Once → my.scouting Draft',
        detail: 'Auto-parses paired 358/585 visits, Key-3 names & follow-up date',
        targetTab: 'units',
        targetDomId: 'v390-voice-debrief',
      },
      {
        id: 'mm-usp',
        eyebrow: 'Unit Service Plan Builder',
        headline: `${activeUspCount} Active Collaborative Goal(s)`,
        detail: 'Co-build Key-3 goals & copy my.scouting Detailed Assessment',
        targetTab: 'units',
        targetDomId: 'v400-usp-builder',
      },
    ];
  }

  if (v400.missionMode === 'oley-rt-night') {
    const openDe = v360.deActionQueue.filter((q) => !q.resolved).length;
    return [
      {
        id: 'mm-dc-huddle',
        eyebrow: '6:15 PM DC Huddle (Andy & Abby)',
        headline: `${state.roundtable.nextMeetingDate} · Christ Lutheran, Oley`,
        detail: `28-family outreach summary + ${openDe} open registrar item(s)`,
        targetTab: 'roundtable',
        targetDomId: 'v390-visual-briefs',
      },
      {
        id: 'mm-rt-rollcall',
        eyebrow: '6-Unit Roundtable Roll Call',
        headline: `${v360.rtAttendingUnitIds.length}/6 Frontier Units Marked Present`,
        detail: '1-tap batch logs District Event contacts across attending units',
        targetTab: 'roundtable',
      },
      {
        id: 'mm-rt-breakout',
        eyebrow: '7:00 PM Breakout Workshop',
        headline: state.roundtable.workshopBreakoutTopic,
        detail: state.roundtable.workshopMonthTheme,
        targetTab: 'roundtable',
      },
    ];
  }

  if (v400.missionMode === 'hmsr-klondike-command') {
    return [
      {
        id: 'mm-klondike-chill',
        eyebrow: 'NWS Wind-Chill & Warming Clock',
        headline: `${cold.windChillF}°F Feels-Like · Rotate Every ${cold.recommendedRotationMinutes}m`,
        detail: `${v390.hmsrStationPins.filter((p) => p.hasWarmingTent).length} warming tent(s) pinned on Offline HMSR Map`,
        targetTab: 'roundtable',
        targetDomId: 'v390-hmsr-map',
      },
      {
        id: 'mm-mayor-hq',
        eyebrow: 'Mayor HQ Race Control',
        headline: `${standings.length} Patrol Sled(s) on District Leaderboard`,
        detail: 'Multi-station QR aggregator, trail check-ins & HTML award certificates',
        targetTab: 'roundtable',
        targetDomId: 'v400-mayor-race-control',
      },
      {
        id: 'mm-radio-net',
        eyebrow: 'FRS / GMRS District Radio Net',
        headline: `${v360.radioChannels.filter((r) => r.checkedIn).length}/${v360.radioChannels.length} Channels Checked In`,
        detail: 'Ch 1 HQ · Ch 3 First-Aid Triage · Ch 5 Trail Stations · Ch 7 Gate',
        targetTab: 'roundtable',
      },
    ];
  }

  if (v400.missionMode === 'feb8-fundraiser-dock') {
    const donutCases = Math.ceil(totalDozens / 12);
    const coffeeCases = Math.ceil(boxCalc.givingBeanBags / 16);
    const assignedShifts = v370.fundraiserShifts.filter((s) => s.status !== 'Open').length;
    return [
      {
        id: 'mm-feb8-cases',
        eyebrow: 'Feb 8 Master Unload Count',
        headline: `${totalDozens} Doz (${donutCases} Cases) · ${boxCalc.givingBeanBags} Bags (${coffeeCases} Cases)`,
        detail: `Pickups completed: ${boxCalc.familyPickupSlotsCompleted}/${boxCalc.familyPickupSlotsTotal}`,
        targetTab: 'troop377',
      },
      {
        id: 'mm-feb8-shifts',
        eyebrow: 'Two-Deep Floor Crew Shifts',
        headline: `${assignedShifts}/${v370.fundraiserShifts.length} Stations Assigned`,
        detail: 'Jenna Savitsky · Caryn · Lauren Brensinger · Ryan Parsons · Chad Geist',
        targetTab: 'troop377',
        targetDomId: 'v370-feb8-shifts',
      },
      {
        id: 'mm-feb8-cashbox',
        eyebrow: 'Walk-Up POS & Treasurer Audit',
        headline: `$${cashSummary.netTreasurerDeposit} Net Deposit Ready`,
        detail: `Expected cash in box: $${cashSummary.expectedCashInBox}`,
        targetTab: 'troop377',
      },
    ];
  }

  // Standard All-Roles Today Cockpit
  return [
    {
      id: 'mm-std-units',
      eyebrow: '1 · 6-Unit Commissioner Pulse',
      headline: priorityUnit
        ? `Next Focus: ${priorityUnit.unitName} (${priorityUnit.score100}/100)`
        : 'All 6 Frontier Units Active',
      detail: `${activeUspCount} active USP goal(s) · ${unsyncedCount} unsynced my.scouting log(s)`,
      targetTab: 'units',
      targetDomId: 'v400-usp-builder',
    },
    {
      id: 'mm-std-rt',
      eyebrow: '2 · Frontier RT & Activities',
      headline: `Next RT: ${state.roundtable.nextMeetingDate} (Oley, PA)`,
      detail: `Klondike wind-chill ${cold.windChillF}°F · ${standings.length} scored patrol(s)`,
      targetTab: 'roundtable',
      targetDomId: 'v400-mayor-race-control',
    },
    {
      id: 'mm-std-t377',
      eyebrow: '3 · Troop 377 Lifecycle Autopilot',
      headline: `${lifecycle.readinessPct}% Outing Pre-Flight (${lifecycle.verdictLabel})`,
      detail:
        lifecycle.carryForwardRepairs.length > 0
          ? `${lifecycle.carryForwardRepairs.length} gear item(s) flagged Needs Repair / Wet`
          : `Feb 8 Fundraiser: ${totalDozens} doz / ${boxCalc.givingBeanBags} coffee bags`,
      targetTab: 'troop377',
      targetDomId: 'v400-outing-autopilot',
    },
  ];
}

// ============================================================================
// 2. COMMISSIONER VAULT (PIN / PASSKEY) & TIME-MACHINE CHECKPOINTS + DIFFS
// ============================================================================

/**
 * Deterministic cross-platform FNV-1a hash so PIN hashes match between Kotlin & TypeScript.
 */
export function hashVaultPin(pin: string): string {
  const clean = pin.trim();
  if (!clean) return '';
  let h = 0x811c9dc5;
  const salted = `ffh-v4-vault:${clean}:14690091`;
  for (let i = 0; i < salted.length; i++) {
    h ^= salted.charCodeAt(i);
    h = Math.imul(h, 0x01000193);
  }
  return `fnv1a:${(h >>> 0).toString(16).padStart(8, '0')}`;
}

export function verifyVaultPin(inputPin: string, storedHash: string): boolean {
  if (!storedHash) return true;
  return hashVaultPin(inputPin) === storedHash;
}

export function countUnitsUnder25Days(
  state: FieldhouseState,
  todayIso = new Date().toISOString().slice(0, 10)
): number {
  const [ty, tm, td] = todayIso.split('-').map(Number);
  const todayUtc = Date.UTC(ty || 2026, (tm || 1) - 1, td || 1);
  return state.units.filter((u) => {
    const latest = state.contacts
      .filter((c) => c.unitId === u.id)
      .sort((a, b) => b.contactDate.localeCompare(a.contactDate))[0];
    if (!latest) return false;
    const [cy, cm, cd] = latest.contactDate.split('-').map(Number);
    const days = Math.max(
      0,
      Math.round((todayUtc - Date.UTC(cy || 2026, (cm || 1) - 1, cd || 1)) / 86400000)
    );
    return days < 25;
  }).length;
}

export function createFieldCheckpoint(
  state: FieldhouseState,
  label: string,
  nowIso = new Date().toISOString()
): FieldCheckpointEntry {
  const v400 = resolvePlatformV400(state.platformV400);
  const standings = computeOverallDistrictStandings(
    state.stationJudge || DEFAULT_STATION_JUDGE
  );
  const lifecycle = evaluateTroop377OutingLifecycle(state);

  // Strip nested checkpoints from stored snapshotJson so backups stay compact
  const leanCopy: FieldhouseState = {
    ...state,
    platformV400: {
      ...v400,
      checkpoints: [],
    },
  };

  return {
    id: `cp-${Date.now()}`,
    label: label.trim() || `Checkpoint ${nowIso.slice(0, 10)}`,
    createdAt: nowIso,
    contactsCount: state.contacts.length,
    unitsUnder25Count: countUnitsUnder25Days(state, nowIso.slice(0, 10)),
    uspGoalsCount: v400.unitServicePlanGoals.length,
    patrolsScoredCount: standings.length,
    outingReadinessPct: lifecycle.readinessPct,
    snapshotJson: JSON.stringify(leanCopy),
  };
}

export interface CheckpointDiffSummary {
  checkpointLabel: string;
  createdAtDate: string;
  contactsDelta: number;
  unitsUnder25Delta: number;
  uspGoalsDelta: number;
  patrolsScoredDelta: number;
  outingReadinessDelta: number;
  narrativeLines: string[];
}

export function computeCheckpointDiff(
  currentState: FieldhouseState,
  checkpoint: FieldCheckpointEntry,
  todayIso = new Date().toISOString().slice(0, 10)
): CheckpointDiffSummary {
  const v400 = resolvePlatformV400(currentState.platformV400);
  const standings = computeOverallDistrictStandings(
    currentState.stationJudge || DEFAULT_STATION_JUDGE
  );
  const lifecycle = evaluateTroop377OutingLifecycle(currentState);
  const curUnder25 = countUnitsUnder25Days(currentState, todayIso);

  const contactsDelta = currentState.contacts.length - checkpoint.contactsCount;
  const unitsUnder25Delta = curUnder25 - checkpoint.unitsUnder25Count;
  const uspGoalsDelta = v400.unitServicePlanGoals.length - checkpoint.uspGoalsCount;
  const patrolsScoredDelta = standings.length - checkpoint.patrolsScoredCount;
  const outingReadinessDelta = lifecycle.readinessPct - checkpoint.outingReadinessPct;

  const fmt = (n: number, noun: string) =>
    n === 0 ? `No change in ${noun}` : `${n > 0 ? `+${n}` : `${n}`} ${noun}`;

  return {
    checkpointLabel: checkpoint.label,
    createdAtDate: checkpoint.createdAt.slice(0, 10),
    contactsDelta,
    unitsUnder25Delta,
    uspGoalsDelta,
    patrolsScoredDelta,
    outingReadinessDelta,
    narrativeLines: [
      `${fmt(contactsDelta, 'logged unit contacts')} (now ${currentState.contacts.length})`,
      `${fmt(unitsUnder25Delta, 'units under 25-day visit window')} (now ${curUnder25}/6)`,
      `${fmt(uspGoalsDelta, 'Unit Service Plan goals')} (now ${v400.unitServicePlanGoals.length})`,
      `${fmt(patrolsScoredDelta, 'scored district patrols')} (now ${standings.length})`,
      `Troop 377 Outing Pre-Flight: ${
        outingReadinessDelta >= 0 ? `+${outingReadinessDelta}` : outingReadinessDelta
      }% (now ${lifecycle.readinessPct}%)`,
    ],
  };
}

// ============================================================================
// 3. INTERACTIVE SCOUTING AMERICA "UNIT SERVICE PLAN" (USP) CO-BUILDER
// ============================================================================

export interface UspTemplatePreset {
  id: string;
  forType: 'Pack' | 'Troop' | 'Both';
  title: string;
  category: UspGoalCategory;
  unitOwnerRole: string;
  collaborativeSupportNote: string;
  defaultMilestones: string[];
}

export const USP_COACHING_TEMPLATES: UspTemplatePreset[] = [
  {
    id: 'usp-tpl-2027-renewal',
    forType: 'Both',
    title: 'Zero-Grace 2027 Registration & Key-3 SAFEguarding Currency',
    category: 'Membership & Renewal',
    unitOwnerRole: 'Committee Chair & COR',
    collaborativeSupportNote:
      'Review my.scouting roster post-Dec 31 grace sunset and confirm unexpired SAFEguarding Youth training across all 21+ leaders.',
    defaultMilestones: [
      'Audit active paid youth & adult registrations on my.scouting',
      'Verify 100% unexpired SAFEguarding / YPT for Key 3 and outing adults',
      'Brief committee on common February 2028 renewal cycle transition',
    ],
  },
  {
    id: 'usp-tpl-aol-crossover',
    forType: 'Pack',
    title: 'Spring Arrow of Light Troop Visit & 100% Bridging Pipeline',
    category: 'Advancement & Bridging',
    unitOwnerRole: 'Cubmaster & AOL Den Leader',
    collaborativeSupportNote:
      'Connect AOL families with Frontier Troops (358, 585, and neighboring options) for a welcoming campout/meeting visit before Blue & Gold.',
    defaultMilestones: [
      'Confirm target Blue & Gold / Crossover ceremony date',
      'Schedule joint AOL den visit with welcoming Frontier Scouts BSA Troop',
      'Share Troop directory & meeting nights with every AOL family',
    ],
  },
  {
    id: 'usp-tpl-troop-outdoor',
    forType: 'Troop',
    title: 'PLC Winter Klondike, GTA 7.0.4.3 Briefing & Summer Camp Commitment',
    category: 'Outdoor & Program',
    unitOwnerRole: 'Scoutmaster & PLC',
    collaborativeSupportNote:
      'Support Patrol Leaders Council on Jan 16 HMSR Klondike sled readiness and brief advancement chair on Jan 1, 2027 GTA 7.0.4.3 grandfathering.',
    defaultMilestones: [
      'Register patrol sled(s) for Jan 16 Frontier Klondike at HMSR',
      'Brief ASMs & Advancement Chair on Jan 1, 2027 rank/badge grandfathering',
      'Confirm 2027 summer camp deposit & two-deep 21+ adult coverage plan',
    ],
  },
  {
    id: 'usp-tpl-committee-bench',
    forType: 'Both',
    title: 'Two-Deep Volunteer Bench & Parent Onboarding Plan',
    category: 'Key-3 & Leadership',
    unitOwnerRole: 'Key 3 Leadership Team',
    collaborativeSupportNote:
      'Help Key 3 invite 2 new parents into bite-sized committee or den/ASM helper roles and attend Oley Roundtable.',
    defaultMilestones: [
      'Identify 2 bite-sized unit volunteer roles for spring program',
      'Personal invite & position-trained onboarding checklist',
      'Bring unit representative to 2nd Wednesday Roundtable in Oley',
    ],
  },
];

export function createUspGoalFromTemplate(
  unit: FrontierUnit,
  preset: UspTemplatePreset,
  targetDateIso: string,
  nowIso = new Date().toISOString()
): UnitServicePlanGoal {
  return {
    id: `usp-${unit.id}-${Date.now()}`,
    unitId: unit.id,
    title: preset.title,
    category: preset.category,
    targetDate: targetDateIso,
    status: 'Active',
    unitOwnerRole: preset.unitOwnerRole,
    collaborativeSupportNote: preset.collaborativeSupportNote,
    milestones: preset.defaultMilestones.map((lbl, idx) => ({
      id: `ms-${idx + 1}`,
      label: lbl,
      done: false,
    })),
    updatedAt: nowIso,
  };
}

export function cycleUspGoalStatus(status: UspGoalStatus): UspGoalStatus {
  if (status === 'Active') return 'Milestone Met';
  if (status === 'Milestone Met') return 'Celebrated';
  return 'Active';
}

/**
 * Formats a unit's Detailed Assessment & Collaborative Unit Service Plan for pasting into my.scouting.
 * STRICT PRIVACY GUARDRAIL: Excludes confidentialCoachingNote and any youth PII.
 */
export function formatUnitServicePlanForMyScouting(
  unit: FrontierUnit,
  goals: UnitServicePlanGoal[],
  state: FieldhouseState,
  todayIso = new Date().toISOString().slice(0, 10)
): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const unitGoals = goals.filter((g) => g.unitId === unit.id);
  const avg = (
    (unit.health.membership +
      unit.health.leadership +
      unit.health.program +
      unit.health.advancement +
      unit.health.renewalReadiness) /
    5
  ).toFixed(1);

  return [
    `SCOUTING AMERICA DETAILED ASSESSMENT & UNIT SERVICE PLAN — ${unit.name.toUpperCase()}`,
    `Date: ${todayIso} | Commissioner: ${profile.name} (BSA ID #${profile.bsaId})`,
    `District/Council: ${profile.district}, ${profile.council}`,
    `Chartered Partner: ${unit.charteredOrg} | Meeting: ${unit.meetingNight} @ ${unit.meetingLocation}`,
    `Composite Health Pulse: ${avg}/5.0 (Membership ${unit.health.membership} · Leadership ${unit.health.leadership} · Program ${unit.health.program} · Advancement ${unit.health.advancement} · Renewal ${unit.health.renewalReadiness})`,
    ``,
    `COLLABORATIVE UNIT-OWNED GOALS (${unitGoals.length}):`,
    ...(unitGoals.length === 0
      ? ['• No formal USP goals recorded yet — co-develop 2–3 goals with unit Key 3 at next visit.']
      : unitGoals.flatMap((g, idx) => [
          `${idx + 1}. [${g.status.toUpperCase()}] ${g.title} (${g.category} · Target ${g.targetDate})`,
          `   Unit Lead: ${g.unitOwnerRole}`,
          `   Support Plan: ${g.collaborativeSupportNote}`,
          ...g.milestones.map((m) => `   ${m.done ? '[x]' : '[ ]'} ${m.label}`),
        ])),
  ].join('\n');
}

/**
 * Formats a friendly, zero-login Key-3 Progress Sheet safe to text/email directly to unit leaders.
 * STRICT PRIVACY GUARDRAIL: Never reads unit.confidentialCoachingNote or youth PII.
 */
export function formatKey3UnitGoalSheet(
  unit: FrontierUnit,
  goals: UnitServicePlanGoal[],
  state: FieldhouseState
): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const unitGoals = goals.filter((g) => g.unitId === unit.id);
  return [
    `${unit.name} — Collaborative 2027 Goal & Support Snapshot`,
    `Shared by ${profile.name}, Frontier District Unit Commissioner`,
    `Next Frontier Roundtable: ${state.roundtable.nextMeetingDate} (7:00 PM @ ${state.roundtable.location})`,
    ``,
    ...(unitGoals.length === 0
      ? ['• Ready to jot down 1–2 spring priorities chosen by your Key 3 at our next check-in!']
      : unitGoals.flatMap((g) => [
          `★ ${g.title} (${g.status} · Target ${g.targetDate})`,
          `  ${g.collaborativeSupportNote}`,
          ...g.milestones.map((m) => `  ${m.done ? '✓' : '○'} ${m.label}`),
          ``,
        ])),
  ]
    .join('\n')
    .trim();
}

// ============================================================================
// 4. KLONDIKE & FIRST-AID MEET "MAYOR HQ RACE CONTROL" + AWARD CERTIFICATES
// ============================================================================

export interface MayorRaceStandingRow {
  rank: number;
  unitAndPatrolName: string;
  stationsCompleted: number;
  totalPoints: number;
  averagePerStation: number;
  spiritPoints: number;
  patrolMethodPoints: number;
  tieBreakReason: string;
  ribbonTitle: string;
}

export function computeMayorHqRaceStandings(state: FieldhouseState): MayorRaceStandingRow[] {
  const sj = state.stationJudge || DEFAULT_STATION_JUDGE;
  const base = computeOverallDistrictStandings(sj);
  const sorted = [...base].sort(
    (a, b) =>
      b.totalPoints - a.totalPoints ||
      b.spiritPoints - a.spiritPoints ||
      b.patrolMethodPoints - a.patrolMethodPoints ||
      b.stationsCompleted - a.stationsCompleted
  );

  return sorted.map((row, idx) => {
    const prev = idx > 0 ? sorted[idx - 1] : null;
    let tieBreakReason = 'Outright Points Lead';
    if (prev && prev.totalPoints === row.totalPoints) {
      tieBreakReason =
        prev.spiritPoints !== row.spiritPoints
          ? 'Tie-Break #1: Scout Spirit'
          : 'Tie-Break #2: Patrol Method';
    } else if (idx > 0) {
      tieBreakReason = `${sorted[0].totalPoints - row.totalPoints} pts behind 1st`;
    }

    const ribbonTitle =
      idx === 0
        ? '1st Place Gold Sled Honor'
        : idx === 1
          ? '2nd Place Silver Sled Honor'
          : idx === 2
            ? '3rd Place Bronze Sled Honor'
            : row.spiritPoints >= 23 * Math.max(1, row.stationsCompleted)
              ? 'Scout Oath & Law Spirit Honor'
              : 'Frontier Trail Completion Ribbon';

    return {
      rank: idx + 1,
      ...row,
      tieBreakReason,
      ribbonTitle,
    };
  });
}

function escCertHtml(text: string): string {
  return (text || '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

export function buildPatrolAwardCertificateHtml(
  eventName: string,
  standing: MayorRaceStandingRow,
  state: FieldhouseState,
  todayIso = new Date().toISOString().slice(0, 10)
): { filename: string; title: string; html: string; plainText: string } {
  const profile = resolveActiveProfile(state.profileOverride);
  const slug = standing.unitAndPatrolName
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-|-$/g, '');
  const filename = `frontier-award-${slug || 'patrol'}-${todayIso}.html`;
  const title = `${standing.ribbonTitle} — ${standing.unitAndPatrolName}`;

  const plainText = [
    `SCOUTING AMERICA • HAWK MOUNTAIN COUNCIL • FRONTIER DISTRICT`,
    `${eventName.toUpperCase()} — OFFICIAL PATROL CITATION`,
    `Award: ${standing.ribbonTitle} (Overall Rank #${standing.rank})`,
    `Presented To: ${standing.unitAndPatrolName} (Patrol Award — Zero Youth PII)`,
    `Score: ${standing.totalPoints} Total Pts across ${standing.stationsCompleted} Station(s) | Scout Spirit: ${standing.spiritPoints} Pts`,
    `Date: ${todayIso} • Hawk Mountain Scout Reservation`,
    `Signed: ${profile.name} (Frontier District Activities Lead) & Andy Rimby (District Commissioner)`,
  ].join('\n');

  const html = `<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8" />
<meta name="viewport" content="width=device-width,initial-scale=1" />
<title>${escCertHtml(title)}</title>
<style>
  body { margin:0; background:#0d1c15; color:#f4f7f4; font-family:Georgia,"Times New Roman",serif; padding:24px; }
  .frame { max-width:820px; margin:0 auto; background:linear-gradient(160deg,#13281f,#0d1c15); border:4px double #f3be58; border-radius:24px; padding:34px 28px; text-align:center; box-shadow:0 18px 44px rgba(0,0,0,0.45); }
  .council { font-family:-apple-system,BlinkMacSystemFont,"Segoe UI",sans-serif; font-size:12px; font-weight:800; letter-spacing:0.14em; text-transform:uppercase; color:#f3be58; }
  h1 { font-size:28px; margin:10px 0 4px; color:#ffffff; }
  .award { display:inline-block; margin:12px 0; padding:7px 20px; border-radius:999px; background:rgba(243,190,88,0.2); border:1px solid #f3be58; color:#f3be58; font-family:-apple-system,sans-serif; font-size:14px; font-weight:800; text-transform:uppercase; letter-spacing:0.08em; }
  .patrol { font-size:32px; font-weight:700; color:#fef3c7; margin:14px 0 8px; }
  .stats { font-family:-apple-system,sans-serif; font-size:14px; color:#b7cec1; margin:12px 0 22px; }
  .sigs { display:flex; justify-content:space-around; flex-wrap:wrap; gap:18px; margin-top:28px; padding-top:18px; border-top:1px solid rgba(243,190,88,0.28); font-family:-apple-system,sans-serif; font-size:12px; color:#d2e2d9; }
  .sig-line { min-width:210px; }
  .sig-line strong { display:block; font-size:14px; color:#fff; margin-bottom:2px; }
  @media print { body { background:#fff; color:#111; padding:0; } .frame { background:#fff; color:#111; border-color:#8a5a00; box-shadow:none; } h1,.patrol,.sig-line strong { color:#111; } .council,.award { color:#8a5a00; border-color:#8a5a00; } .stats,.sigs { color:#333; } }
</style>
</head>
<body>
  <div class="frame">
    <div class="council">Scouting America • ${escCertHtml(profile.council)} • ${escCertHtml(profile.district)}</div>
    <h1>${escCertHtml(eventName)}</h1>
    <div class="award">★ ${escCertHtml(standing.ribbonTitle)} · Rank #${standing.rank} ★</div>
    <div>Presented in recognition of Patrol Method, Outdoor Skill &amp; the Scout Oath and Law to</div>
    <div class="patrol">${escCertHtml(standing.unitAndPatrolName)}</div>
    <div class="stats">
      <strong>${standing.totalPoints} Total Points</strong> across ${standing.stationsCompleted} Station(s)
      • Avg ${standing.averagePerStation} pts/station • Scout Spirit ${standing.spiritPoints} pts
    </div>
    <div class="sigs">
      <div class="sig-line"><strong>${escCertHtml(profile.name)}</strong>Frontier District Activities Lead</div>
      <div class="sig-line"><strong>Andy Rimby</strong>Frontier District &amp; Roundtable Commissioner</div>
      <div class="sig-line"><strong>${escCertHtml(todayIso)}</strong>Hawk Mountain Scout Reservation</div>
    </div>
  </div>
</body>
</html>`;

  return { filename, title, html, plainText };
}

// ============================================================================
// 5. TROOP 377 END-TO-END "OUTING LIFECYCLE AUTOPILOT" (0-100% GO / NO-GO)
// ============================================================================

export interface OutingLifecycleGate {
  id: string;
  label: string;
  passed: boolean;
  weightPct: number;
  earnedPct: number;
  detail: string;
}

export interface OutingLifecycleEvaluation {
  readinessPct: number;
  verdictLabel: 'GO FOR LAUNCH' | 'ALMOST READY' | 'PRE-FLIGHT ACTION NEEDED';
  gates: OutingLifecycleGate[];
  carryForwardRepairs: QuartermasterGearItem[];
}

export function evaluateTroop377OutingLifecycle(
  state: FieldhouseState
): OutingLifecycleEvaluation {
  const twoLeg = evaluateTwoLegCarpool(state.outingCalculator);
  const safety = state.fieldSafety || DEFAULT_FIELD_SAFETY;
  const qm = state.quartermasterDuty || DEFAULT_QUARTERMASTER_DUTY;
  const v360 = ensureFieldCommandV360(state.fieldCommandV360);
  const v370 = resolveFieldOpsV370(state.fieldOpsV370);
  const driverEval = evaluateDriverManifestSafety(v370.driverManifest);

  const gates: OutingLifecycleGate[] = [];

  // Gate 1 (25%): Early 2027 GTSS Two-Deep 21+ & Overnight Female 21+ Leadership
  const g1Pass = twoLeg.hasTwoDeep21Plus && twoLeg.femaleLeaderSatisfied;
  gates.push({
    id: 'gate-leadership',
    label: '2027 GTSS Two-Deep 21+ & Overnight Female Coverage',
    passed: g1Pass,
    weightPct: 25,
    earnedPct: g1Pass ? 25 : twoLeg.hasTwoDeep21Plus ? 12 : 0,
    detail: g1Pass
      ? `${state.outingCalculator.registered21PlusLeaders} registered 21+ leaders (non-MBC-only)`
      : !twoLeg.hasTwoDeep21Plus
        ? 'Requires at least 2 registered 21+ leaders (Code 42 MBC-only excluded)'
        : 'Overnight with female youth requires ≥1 registered female 21+ leader',
  });

  // Gate 2 (20%): Two-Leg Friday/Sunday Seatbelts & Zero 1-on-1 Driver Manifest
  const fleetConfigured = state.outingCalculator.vehicles.length > 0;
  const g2Pass =
    fleetConfigured && twoLeg.allCompliant && !driverEval.hasOneOnOneConflict;
  gates.push({
    id: 'gate-transport',
    label: 'Two-Leg Seatbelts & No-1-on-1 Driver Manifest',
    passed: g2Pass,
    weightPct: 20,
    earnedPct: g2Pass ? 20 : fleetConfigured && !driverEval.hasOneOnOneConflict ? 10 : 0,
    detail: g2Pass
      ? `Fri ${twoLeg.outbound.seatbelts}b / Sun ${twoLeg.returnLeg.seatbelts}b for ${twoLeg.totalPassengers} riders`
      : driverEval.hasOneOnOneConflict
        ? '1-on-1 adult/youth vehicle conflict detected in driver manifest'
        : !fleetConfigured
          ? 'Add outing vehicles to verify Friday outbound & Sunday return seatbelts'
          : 'Check outbound/return seatbelt capacity vs. total headcount',
  });

  // Gate 3 (15%): GTSS SAFE 4-Point Pre-Outing & Hazardous Weather Training
  const safeCount = [
    safety.safeSupervision,
    safety.safeAssessment,
    safety.safeFitnessSkill,
    safety.safeEquipmentEnv,
    safety.hazardousWeatherCurrent,
  ].filter(Boolean).length;
  const g3Pass = safeCount === 5;
  gates.push({
    id: 'gate-safe',
    label: 'SAFE 4-Point Checklist & Hazardous Weather Currency',
    passed: g3Pass,
    weightPct: 15,
    earnedPct: Math.round((safeCount / 5) * 15),
    detail: `${safeCount}/5 SAFE & Hazardous Weather gates verified`,
  });

  // Gate 4 (15%): OKPIK / Seasonal Gear Shakedown
  const okpikCount = OKPIK_WINTER_CHECKLIST_ITEMS.filter((i) => v370.okpikCheckedIds[i.id]).length;
  const g4Pass = okpikCount >= Math.ceil(OKPIK_WINTER_CHECKLIST_ITEMS.length * 0.75);
  gates.push({
    id: 'gate-shakedown',
    label: 'OKPIK Cold-Weather & Personal Gear Shakedown',
    passed: g4Pass,
    weightPct: 15,
    earnedPct: Math.round((okpikCount / OKPIK_WINTER_CHECKLIST_ITEMS.length) * 15),
    detail: `${okpikCount}/${OKPIK_WINTER_CHECKLIST_ITEMS.length} OKPIK cold-weather checks completed`,
  });

  // Gate 5 (10%): Patrol Commissary Sanitize & <40°F Cold Chain
  const commScore =
    (v360.commissary.threeTubSanitizeReady ? 5 : 0) +
    (v360.commissary.coldChainUnder40Ready ? 5 : 0);
  gates.push({
    id: 'gate-commissary',
    label: 'Patrol Commissary 3-Tub Sanitize & <40°F Cold Chain',
    passed: commScore === 10,
    weightPct: 10,
    earnedPct: commScore,
    detail:
      commScore === 10
        ? '3-tub hot sanitize + <40°F cooler chain verified'
        : 'Confirm 3-tub dish sanitize kit and <40°F cooler thermometer check',
  });

  // Gate 6 (15%): Quartermaster Gear Readiness & Zero Unresolved Wet/Repair Carry-Forward
  const carryForwardRepairs = qm.gearItems.filter(
    (g) => g.status === 'Needs Repair / Wet'
  );
  const g6Pass = qm.gearItems.length > 0 && carryForwardRepairs.length === 0;
  gates.push({
    id: 'gate-quartermaster',
    label: 'Quartermaster Tents/Stoves & Post-Trip Repair Clear',
    passed: g6Pass,
    weightPct: 15,
    earnedPct: g6Pass ? 15 : Math.max(0, 15 - carryForwardRepairs.length * 8),
    detail: g6Pass
      ? `All ${qm.gearItems.length} troop crates Packed Ready / Checked Out`
      : `${carryForwardRepairs.length} item(s) flagged "Needs Repair / Wet" from prior outing`,
  });

  const readinessPct = Math.max(
    0,
    Math.min(
      100,
      gates.reduce((sum, g) => sum + g.earnedPct, 0)
    )
  );
  const verdictLabel =
    readinessPct >= 85
      ? 'GO FOR LAUNCH'
      : readinessPct >= 60
        ? 'ALMOST READY'
        : 'PRE-FLIGHT ACTION NEEDED';

  return {
    readinessPct,
    verdictLabel,
    gates,
    carryForwardRepairs,
  };
}

// ============================================================================
// 6. INTERACTIVE 2027 GTSS & ADVANCEMENT "FIELD REFEREE" CALCULATORS
// ============================================================================

export interface TentingAndBuddyMatrixInput {
  maleAge10to11: number;
  maleAge12to13: number;
  maleAge14to15: number;
  maleAge16to17: number;
  femaleAge10to11: number;
  femaleAge12to13: number;
  femaleAge14to15: number;
  femaleAge16to17: number;
  adultLeadersAndParents: number;
  tentCapacityPerYouthTent: number; // default 2
}

export interface TentingAndBuddyMatrixVerdict {
  totalYouth: number;
  maleYouthTents: number;
  femaleYouthTents: number;
  totalYouthTents: number;
  separateAdultTents: number;
  sameGenderBuddyPairs: number;
  mixedGenderTruddiesOf3: number;
  isolatedYouthCount: number;
  compliant: boolean;
  headline: string;
  guidanceLines: string[];
  citedCardText: string;
}

export function evaluateYouthTentingAndBuddyMatrix(
  input: TentingAndBuddyMatrixInput
): TentingAndBuddyMatrixVerdict {
  const cap = Math.max(1, Math.min(4, input.tentCapacityPerYouthTent || 2));
  const m10 = Math.max(0, input.maleAge10to11);
  const m12 = Math.max(0, input.maleAge12to13);
  const m14 = Math.max(0, input.maleAge14to15);
  const m16 = Math.max(0, input.maleAge16to17);

  const f10 = Math.max(0, input.femaleAge10to11);
  const f12 = Math.max(0, input.femaleAge12to13);
  const f14 = Math.max(0, input.femaleAge14to15);
  const f16 = Math.max(0, input.femaleAge16to17);
  const adults = Math.max(0, input.adultLeadersAndParents);

  // Each 2-year age bracket tents strictly within <=2-year age span & same gender (odd Scout gets solo tent)
  const maleYouthTents =
    Math.ceil(m10 / cap) +
    Math.ceil(m12 / cap) +
    Math.ceil(m14 / cap) +
    Math.ceil(m16 / cap);
  const femaleYouthTents =
    Math.ceil(f10 / cap) +
    Math.ceil(f12 / cap) +
    Math.ceil(f14 / cap) +
    Math.ceil(f16 / cap);
  const totalYouthTents = maleYouthTents + femaleYouthTents;
  const separateAdultTents = adults; // 1-per-adult recommended; zero adult/youth tent sharing in Scouts BSA

  const totalMale = m10 + m12 + m14 + m16;
  const totalFemale = f10 + f12 + f14 + f16;
  const totalYouth = totalMale + totalFemale;

  // Buddy / Truddy allocation:
  // Pair same-gender Scouts first; if 1 male and 1 female remain with >=3 total youth, form a 3-Scout mixed-gender truddy!
  let sameGenderBuddyPairs = Math.floor(totalMale / 2) + Math.floor(totalFemale / 2);
  let remMale = totalMale % 2;
  let remFemale = totalFemale % 2;
  let mixedGenderTruddiesOf3 = 0;
  let sameGenderTriples = 0;

  if (remMale === 1 && totalMale >= 3) {
    // Fold odd male Scout into a 3-person same-gender buddy group
    sameGenderBuddyPairs -= 1;
    sameGenderTriples += 1;
    remMale = 0;
  }
  if (remFemale === 1 && totalFemale >= 3) {
    sameGenderBuddyPairs -= 1;
    sameGenderTriples += 1;
    remFemale = 0;
  }
  // If 1 solo male + 1 solo female remain and there is at least one other pair we can borrow 1 Scout from (e.g. 2M + 1F = 3-Scout mixed-gender truddy)
  if (remMale === 1 && remFemale === 0 && totalFemale >= 2 && totalMale === 1) {
    sameGenderBuddyPairs -= 1;
    mixedGenderTruddiesOf3 += 1;
    remMale = 0;
  } else if (remFemale === 1 && remMale === 0 && totalMale >= 2 && totalFemale === 1) {
    sameGenderBuddyPairs -= 1;
    mixedGenderTruddiesOf3 += 1;
    remFemale = 0;
  }

  const isolatedYouthCount = remMale + remFemale;
  const compliant = isolatedYouthCount === 0 && (totalYouth === 0 || adults >= 2);
  const headline =
    totalYouth === 0
      ? 'Enter youth bracket counts to compute 2-year tenting & buddy matrix'
      : compliant
        ? `GTSS Compliant: ${totalYouthTents} Youth Tents + ${separateAdultTents} Separate Adult Tents`
        : isolatedYouthCount > 0
          ? `Buddy Alert: ${isolatedYouthCount} Scout(s) lack a valid same-gender buddy or 3-Scout truddy`
          : 'Two-Deep Alert: At least 2 registered 21+ leaders required';

  const guidanceLines = [
    `Scouts BSA Separate Tenting: Adults NEVER tent with youth in Scouts BSA (including a parent and their own child). Plan ${separateAdultTents} separate adult tent(s).`,
    `Strict 2-Year Age Gap & Same Gender: ${maleYouthTents} male youth tent(s) + ${femaleYouthTents} female youth tent(s) across 10–11, 12–13, 14–15, and 16–17 brackets (odd Scouts in a bracket tent solo).`,
    `Buddy & Truddy Groups: ${sameGenderBuddyPairs} same-gender pair(s)${
      sameGenderTriples > 0 ? `, ${sameGenderTriples} same-gender trio(s)` : ''
    }${
      mixedGenderTruddiesOf3 > 0
        ? `, and ${mixedGenderTruddiesOf3} mixed-gender 3-Scout "truddy" (2-year age rule applies)`
        : ''
    }. Mixed-gender pairs of 2 are prohibited.`,
  ];

  const citedCardText = [
    `2027 GTSS TENTING & BUDDY REFEREE VERDICT`,
    `Verdict: ${headline}`,
    ...guidanceLines.map((l) => `• ${l}`),
    `Citation: Scouting America Guide to Safe Scouting (Early 2027) — Youth Protection & Barriers to Abuse (Accommodations & Buddy System).`,
  ].join('\n');

  return {
    totalYouth,
    maleYouthTents,
    femaleYouthTents,
    totalYouthTents,
    separateAdultTents,
    sameGenderBuddyPairs,
    mixedGenderTruddiesOf3,
    isolatedYouthCount,
    compliant,
    headline,
    guidanceLines,
    citedCardText,
  };
}

export interface Gta2027RefereeInput {
  itemType: 'Rank Advancement' | 'Merit Badge';
  workStartedBeforeJan1_2027: boolean;
  transitioningToNextRank: boolean;
  registrationCurrentlyActiveUnexpired: boolean;
}

export interface Gta2027RefereeVerdict {
  status: 'grandfathered-2026' | 'use-2027-rules' | 'blocked-unregistered';
  badgeLabel: string;
  headline: string;
  explanation: string;
  citedReplyText: string;
}

export function evaluateGta2027GrandfatheringReferee(
  input: Gta2027RefereeInput
): Gta2027RefereeVerdict {
  if (!input.registrationCurrentlyActiveUnexpired) {
    const headline =
      'STOP — Active Paid Registration Required Starting Jan 1, 2027 (Grace Sunset)';
    const explanation =
      'Legacy 60-day membership grace periods ended December 31, 2026. A youth must hold an active, unexpired registration to participate in Scouting activities or earn/approve advancement on or after Jan 1, 2027.';
    return {
      status: 'blocked-unregistered',
      badgeLabel: 'REGISTRATION REQUIRED',
      headline,
      explanation,
      citedReplyText: `2027 ADVANCEMENT & MEMBERSHIP RULING\nVerdict: ${headline}\n• ${explanation}\nCitation: Scouting America Jan 1, 2027 Membership Grace-Period Sunset & Guide to Advancement 4.0.0.1.`,
    };
  }

  if (
    input.workStartedBeforeJan1_2027 &&
    !(input.itemType === 'Rank Advancement' && input.transitioningToNextRank)
  ) {
    const headline = `Grandfathered — May Complete Current ${input.itemType} Under Prior Requirements`;
    const explanation =
      input.itemType === 'Rank Advancement'
        ? 'Under Guide to Advancement 4.0.0.1, because the Scout genuinely began requirement work on THIS specific rank before Jan 1, 2027, they may finish that rank under the prior requirements. Once they earn it and start the NEXT rank in 2027, the 2027 requirements apply.'
        : 'Under Guide to Advancement 7.0.4.3, because the Scout genuinely began actual requirement work on this Merit Badge with a counselor before Jan 1, 2027, they may finish the badge under the prior requirements.';
    return {
      status: 'grandfathered-2026',
      badgeLabel: 'GRANDFATHERED ✓',
      headline,
      explanation,
      citedReplyText: `2027 ADVANCEMENT GRANDFATHERING RULING\nVerdict: ${headline}\n• ${explanation}\nCitation: Scouting America Guide to Advancement ${
        input.itemType === 'Rank Advancement' ? '4.0.0.1' : '7.0.4.3'
      } (Effective Jan 1, 2027).`,
    };
  }

  const headline = `Use Official Jan 1, 2027 ${input.itemType} Requirements`;
  const explanation =
    input.itemType === 'Rank Advancement' && input.transitioningToNextRank
      ? 'Grandfathering applies only to the single rank already underway before Jan 1, 2027. When advancing to the NEXT rank on or after Jan 1, 2027, the Scout uses the updated 2027 rank requirements.'
      : `Any ${input.itemType.toLowerCase()} started on or after January 1, 2027 must use the updated 2027 requirements.`;

  return {
    status: 'use-2027-rules',
    badgeLabel: '2027 REQUIREMENTS',
    headline,
    explanation,
    citedReplyText: `2027 ADVANCEMENT REQUIREMENTS RULING\nVerdict: ${headline}\n• ${explanation}\nCitation: Scouting America Guide to Advancement 4.0.0.1 & 7.0.4.3 (Effective Jan 1, 2027).`,
  };
}
