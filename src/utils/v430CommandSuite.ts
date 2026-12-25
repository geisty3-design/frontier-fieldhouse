import {
  DeliveryPickupBayLot,
  FieldOpsV430State,
  FieldVenueAlmanacId,
  FieldhouseState,
  RtTopicPollOption,
  UnitJan1CorTriageItem,
} from '../types';
import { encodeStationQrPayload } from './workspaceMergeAndClean';

// ============================================================================
// V4.3.0 COMMAND SUITE — CLEAN REAL-DATA DEFAULTS (ZERO YOUTH PII, ZERO FAKE COUNTS)
// ============================================================================

export const SIX_PORTFOLIO_UNIT_LABELS: Array<{ unitId: string; badge: string }> = [
  { unitId: 'pack-307', badge: 'Pack 307F' },
  { unitId: 'pack-333', badge: 'Pack 333F' },
  { unitId: 'pack-358', badge: 'Pack 358B' },
  { unitId: 'troop-358', badge: 'Troop 358B' },
  { unitId: 'pack-585', badge: 'Pack 585F' },
  { unitId: 'troop-585', badge: 'Troop 585F' },
];

export function createDefaultCorTriageMap(): Record<string, UnitJan1CorTriageItem> {
  const map: Record<string, UnitJan1CorTriageItem> = {};
  for (const u of SIX_PORTFOLIO_UNIT_LABELS) {
    map[u.unitId] = {
      unitId: u.unitId,
      corSignoffReady: false,
      key3ActiveAndSafeguardingCurrent: false,
      councilSyncExceptionsCount: 0,
      charterAgreementDate: '',
      feb2028CycleBriefed: false,
    };
  }
  return map;
}

export const DEFAULT_DELIVERY_DAY_BAYS: DeliveryPickupBayLot[] = [
  {
    id: 'bay-a',
    bayLabel: 'Bay A • Patrol / Family Pickup 1',
    leadAdult: 'Jenna Savitsky',
    glazedDozensOrdered: 0,
    assortedDozensOrdered: 0,
    coffeeBagsOrdered: 0,
    sortedReady: false,
    pickedUpComplete: false,
    varianceNote: '',
  },
  {
    id: 'bay-b',
    bayLabel: 'Bay B • Patrol / Family Pickup 2',
    leadAdult: 'Caryn',
    glazedDozensOrdered: 0,
    assortedDozensOrdered: 0,
    coffeeBagsOrdered: 0,
    sortedReady: false,
    pickedUpComplete: false,
    varianceNote: '',
  },
  {
    id: 'bay-c',
    bayLabel: 'Bay C • Patrol / Family Pickup 3',
    leadAdult: 'Lauren Brensinger',
    glazedDozensOrdered: 0,
    assortedDozensOrdered: 0,
    coffeeBagsOrdered: 0,
    sortedReady: false,
    pickedUpComplete: false,
    varianceNote: '',
  },
  {
    id: 'bay-d',
    bayLabel: 'Bay D • Patrol / Family Pickup 4',
    leadAdult: 'Ryan Parsons',
    glazedDozensOrdered: 0,
    assortedDozensOrdered: 0,
    coffeeBagsOrdered: 0,
    sortedReady: false,
    pickedUpComplete: false,
    varianceNote: '',
  },
  {
    id: 'bay-e',
    bayLabel: 'Bay E • Extra / Walk-Up Reserve',
    leadAdult: 'Chad Geist',
    glazedDozensOrdered: 0,
    assortedDozensOrdered: 0,
    coffeeBagsOrdered: 0,
    sortedReady: false,
    pickedUpComplete: false,
    varianceNote: '',
  },
];

export const DEFAULT_RT_POLL_OPTIONS: RtTopicPollOption[] = [
  {
    id: 'poll-gtss2027',
    topicTitle: '2027 GTSS & Advancement Grandfathering Q&A',
    votes: 0,
  },
  {
    id: 'poll-aol-bridge',
    topicTitle: 'AOL-to-Troop Crossover & Spring Recruiting Playbook',
    votes: 0,
  },
  {
    id: 'poll-hmsr-med',
    topicTitle: 'HMSR Summer Camp Prep & Medical Part C Clinic Tips',
    votes: 0,
  },
  {
    id: 'poll-feb2028',
    topicTitle: 'Preparing for Unit-Managed Feb 2028 Common Renewal Cycle',
    votes: 0,
  },
  {
    id: 'poll-scoutquest',
    topicTitle: 'Scout Quest ("Merit Badges to Careers") Station Hosting',
    votes: 0,
  },
];

export const EAP_INCIDENT_CHECKLIST_ITEMS: Array<{ id: string; label: string }> = [
  { id: 'eap-scene', label: 'Scene safe & two-deep adult supervision maintained for rest of group' },
  { id: 'eap-911', label: '911 / Camp Ranger / Camp Health Officer notified if urgent care needed' },
  { id: 'eap-ab', label: 'AHMR Parts A/B emergency contact & allergy sheet pulled (offline binder)' },
  { id: 'eap-parent', label: 'Unit Leader / Parent or Guardian contacted directly by registered adult' },
  { id: 'eap-incident', label: 'Scouting America Incident Report filed within required council window' },
];

export function createDefaultFieldOpsV430(todayIso?: string): FieldOpsV430State {
  const iso = todayIso || new Date().toISOString().slice(0, 10);
  return {
    corTriageByUnit: createDefaultCorTriageMap(),
    deliveryDayBays: DEFAULT_DELIVERY_DAY_BAYS,
    masterTruckVerified: false,
    glazeStagingStartedEpochMs: null,
    deliveryVarianceSummary: '',
    selectedAlmanacVenueId: 'hmsr',
    almanacDateIso: iso,
    eapRangerOrVenueContact: 'HMSR Campmaster / Ranger Desk (set live duty # on arrival)',
    eapHealthOfficerRole: 'Unit Health Officer & Two-Deep Lead',
    eapRallyPointNote: 'Main Parade Field Flagpole (Primary) • Dining Hall Porch (Severe Weather)',
    eapIncidentChecks: {},
    rtTopicPollOptions: DEFAULT_RT_POLL_OPTIONS,
  };
}

export function resolveFieldOpsV430(state: FieldhouseState): FieldOpsV430State {
  const base = createDefaultFieldOpsV430();
  const raw = state.fieldOpsV430;
  if (!raw) return base;
  const mergedTriage = { ...base.corTriageByUnit };
  for (const [k, v] of Object.entries(raw.corTriageByUnit || {})) {
    if (v) mergedTriage[k] = { ...mergedTriage[k], ...v, unitId: k };
  }
  return {
    ...base,
    ...raw,
    corTriageByUnit: mergedTriage,
    deliveryDayBays:
      Array.isArray(raw.deliveryDayBays) && raw.deliveryDayBays.length > 0
        ? raw.deliveryDayBays
        : base.deliveryDayBays,
    rtTopicPollOptions:
      Array.isArray(raw.rtTopicPollOptions) && raw.rtTopicPollOptions.length > 0
        ? raw.rtTopicPollOptions
        : base.rtTopicPollOptions,
    eapIncidentChecks: raw.eapIncidentChecks || {},
  };
}

// ============================================================================
// 1. JAN 1, 2027 CUTOVER & CHARTER-PARTNER (COR) TRIAGE SUMMARIES
//    (Strictly excludes confidentialCoachingNote!)
// ============================================================================

export function computeDaysUntilJan1Cutover(todayIso?: string): number {
  const ref = todayIso ? new Date(`${todayIso}T00:00:00Z`) : new Date();
  const target = new Date('2027-01-01T00:00:00Z');
  const diffDays = Math.ceil((target.getTime() - ref.getTime()) / 86_400_000);
  return Math.max(0, diffDays);
}

export function buildJan1CorCutoverBriefForDistrict(state: FieldhouseState): string {
  const v430 = resolveFieldOpsV430(state);
  const daysLeft = computeDaysUntilJan1Cutover();
  const lines: string[] = [
    'FRONTIER DISTRICT (05) — JAN 1, 2027 CUTOVER & COR READINESS BRIEF',
    'Unit Commissioner: Chad D. Geist (BSA ID: 14690091) | For: Andy Rimby & Abby Wertman',
    daysLeft > 0
      ? `Countdown: ${daysLeft} day(s) until Dec 31, 2026 grace-period expiration (Active registration required Jan 1, 2027)`
      : 'Status: Post-Jan 1, 2027 Active Registration & 2027 GTSS Cutover Active',
    `Portfolio Paid Renewal Sync Queue (Dropped-Youth Tracker): ${state.droppedYouthOutreach.activePaidRenewalNeedsSync}`,
    '',
  ];

  let corReadyCount = 0;
  let key3ReadyCount = 0;
  let totalSyncExceptions = 0;

  for (const item of SIX_PORTFOLIO_UNIT_LABELS) {
    const row = v430.corTriageByUnit[item.unitId] || {
      unitId: item.unitId,
      corSignoffReady: false,
      key3ActiveAndSafeguardingCurrent: false,
      councilSyncExceptionsCount: 0,
      charterAgreementDate: '',
      feb2028CycleBriefed: false,
    };
    if (row.corSignoffReady) corReadyCount += 1;
    if (row.key3ActiveAndSafeguardingCurrent) key3ReadyCount += 1;
    totalSyncExceptions += row.councilSyncExceptionsCount;

    const statusParts = [
      row.corSignoffReady ? 'COR ✓' : 'COR Pending',
      row.key3ActiveAndSafeguardingCurrent ? 'Key-3/SAFEguarding ✓' : 'Key-3 Check Needed',
      row.feb2028CycleBriefed ? 'Feb 2028 Cycle Briefed ✓' : 'Feb 2028 Brief Pending',
    ];
    if (row.councilSyncExceptionsCount > 0) {
      statusParts.push(`${row.councilSyncExceptionsCount} Roster Sync Exception(s)`);
    }
    if (row.charterAgreementDate) {
      statusParts.push(`Charter Agreement: ${row.charterAgreementDate}`);
    }
    lines.push(`• ${item.badge}: ${statusParts.join(' | ')}`);
  }

  lines.push('');
  lines.push(
    `Portfolio Totals: COR Sign-Off ${corReadyCount}/6 | Key-3 & SAFEguarding ${key3ReadyCount}/6 | Roster Sync Exceptions: ${totalSyncExceptions}`
  );
  return lines.join('\n');
}

export function buildGentleUnitJan1CheckInMessage(unitBadge: string): string {
  return [
    `Hi ${unitBadge} Key 3 Team — quick supportive check-in ahead of the January 1, 2027 Scouting America cutover!`,
    '1) With membership grace periods ending Dec 31, 2026, let me know if any paid youth/adult renewals are still waiting on council my.scouting roster sync so I can flag them with Abby Wertman.',
    '2) Happy to verify Key-3 / COR sign-off or walk through the transition toward the common February 2028 unit-managed renewal cycle whenever convenient.',
    '— Chad Geist, Frontier District Unit Commissioner',
  ].join('\n');
}

// ============================================================================
// 2. FEB 8, 2027 FUNDRAISER DELIVERY-DAY TAILGATE DISPATCH
// ============================================================================

export interface DeliveryDayTotals {
  totalBays: number;
  sortedCount: number;
  pickedUpCount: number;
  totalGlazedDozens: number;
  totalAssortedDozens: number;
  totalCoffeeBags: number;
}

export function computeDeliveryDayTotals(bays: DeliveryPickupBayLot[]): DeliveryDayTotals {
  return bays.reduce<DeliveryDayTotals>(
    (acc, bay) => ({
      totalBays: acc.totalBays + 1,
      sortedCount: acc.sortedCount + (bay.sortedReady ? 1 : 0),
      pickedUpCount: acc.pickedUpCount + (bay.pickedUpComplete ? 1 : 0),
      totalGlazedDozens: acc.totalGlazedDozens + Math.max(0, bay.glazedDozensOrdered || 0),
      totalAssortedDozens: acc.totalAssortedDozens + Math.max(0, bay.assortedDozensOrdered || 0),
      totalCoffeeBags: acc.totalCoffeeBags + Math.max(0, bay.coffeeBagsOrdered || 0),
    }),
    {
      totalBays: 0,
      sortedCount: 0,
      pickedUpCount: 0,
      totalGlazedDozens: 0,
      totalAssortedDozens: 0,
      totalCoffeeBags: 0,
    }
  );
}

export function buildDeliveryDayDispatchText(state: FieldhouseState): string {
  const v430 = resolveFieldOpsV430(state);
  const totals = computeDeliveryDayTotals(v430.deliveryDayBays);
  const lines: string[] = [
    'TROOP 377F — FEB 8, 2027 KRISPY KREME & GIVING BEAN DELIVERY-DAY DISPATCH',
    `Master Truck Count Verified: ${v430.masterTruckVerified ? 'YES ✓' : 'Pending Arrival'}`,
    `Pickup Bays Sorted: ${totals.sortedCount}/${totals.totalBays} | Loaded Out: ${totals.pickedUpCount}/${totals.totalBays}`,
    `Totals Across Bays: ${totals.totalGlazedDozens} Glazed Doz • ${totals.totalAssortedDozens} Assorted Doz • ${totals.totalCoffeeBags} Giving Bean Bags`,
    '',
  ];
  for (const b of v430.deliveryDayBays) {
    const badge = b.pickedUpComplete ? '[LOADED ✓]' : b.sortedReady ? '[SORTED]' : '[STAGING]';
    const counts = `${b.glazedDozensOrdered}G / ${b.assortedDozensOrdered}A doz • ${b.coffeeBagsOrdered} bags`;
    const note = b.varianceNote ? ` (${b.varianceNote})` : '';
    lines.push(`${badge} ${b.bayLabel} — Lead: ${b.leadAdult} — ${counts}${note}`);
  }
  if (v430.deliveryVarianceSummary.trim()) {
    lines.push('');
    lines.push(`Variance / Extra Box Note: ${v430.deliveryVarianceSummary.trim()}`);
  }
  return lines.join('\n');
}

export function buildDeliveryDayDispatchHtml(state: FieldhouseState): string {
  const v430 = resolveFieldOpsV430(state);
  const totals = computeDeliveryDayTotals(v430.deliveryDayBays);
  const rowsHtml = v430.deliveryDayBays
    .map(
      (b) => `
      <tr>
        <td><strong>${escapeHtml(b.bayLabel)}</strong></td>
        <td>${escapeHtml(b.leadAdult)}</td>
        <td>${b.glazedDozensOrdered} doz</td>
        <td>${b.assortedDozensOrdered} doz</td>
        <td>${b.coffeeBagsOrdered} bags</td>
        <td>${b.pickedUpComplete ? 'LOADED ✓' : b.sortedReady ? 'SORTED' : 'STAGING'}</td>
        <td>${escapeHtml(b.varianceNote || '—')}</td>
      </tr>`
    )
    .join('');

  return `<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8" />
<title>Troop 377F — Feb 8, 2027 Delivery-Day Tailgate Sheet</title>
<style>
  body { font-family: system-ui, sans-serif; margin: 24px; color: #0f1f18; }
  h1 { margin-bottom: 4px; color: #162921; }
  .meta { color: #475569; font-size: 13px; margin-bottom: 16px; }
  table { width: 100%; border-collapse: collapse; font-size: 13px; }
  th, td { border: 1px solid #cbd5e1; padding: 8px 10px; text-align: left; }
  th { background: #162921; color: #fef3c7; }
</style>
</head>
<body>
  <h1>Troop 377F — Krispy Kreme &amp; Giving Bean Delivery-Day Dispatch</h1>
  <div class="meta">Target Delivery Date: February 8, 2027 | Master Truck Verified: ${v430.masterTruckVerified ? 'YES' : 'Pending'} | Glazed: ${totals.totalGlazedDozens} doz • Assorted: ${totals.totalAssortedDozens} doz • Giving Bean: ${totals.totalCoffeeBags} bags</div>
  <table>
    <thead>
      <tr><th>Pickup Bay</th><th>Adult Lead</th><th>Glazed</th><th>Assorted</th><th>Giving Bean</th><th>Status</th><th>Variance</th></tr>
    </thead>
    <tbody>${rowsHtml}</tbody>
  </table>
</body>
</html>`;
}

function escapeHtml(s: string): string {
  return (s || '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

// ============================================================================
// 3. 100% OFFLINE QR "FIELDHOUSE BEAM" PRESET PAYLOADS
// ============================================================================

export type QrBeamPresetId = 'oley-rt' | 'gtss-2027' | 'troop377-welcome' | 'station-scores';

export interface QrBeamCardSpec {
  id: QrBeamPresetId;
  title: string;
  subtitle: string;
  payload: string;
}

export function buildQrBeamPresets(state: FieldhouseState): QrBeamCardSpec[] {
  const rt = state.roundtable;
  const sj = state.stationJudge;
  const stationPayload =
    sj && sj.entries.length > 0
      ? encodeStationQrPayload(sj.activeStationName || 'Frontier Station', sj.entries)
      : `FFH1|STATION|${(sj?.activeStationName || 'Klondike Station #3').replace(/\|/g, ' ')}|`;

  return [
    {
      id: 'oley-rt',
      title: 'Oley Roundtable Agenda & Check-In',
      subtitle: 'Christ Lutheran Church • 6:15 PM DC / 7:00 PM RT',
      payload: [
        'FRONTIER DISTRICT (05) ROUNDTABLE',
        `Date: ${rt.nextMeetingDate} | Venue: ${rt.location}`,
        `Theme: ${rt.workshopMonthTheme}`,
        `Breakout: ${rt.workshopBreakoutTopic}`,
        '6:15 PM Commissioner Staff | 7:00 PM General & Breakouts',
      ]
        .join('\n')
        .slice(0, 420),
    },
    {
      id: 'gtss-2027',
      title: '2027 GTSS & GTA Redline Pocket Card',
      subtitle: 'Two-Deep • Overnight Female Rule • E-Scooters • GTA 7.0.4.3',
      payload: [
        '2027 SCOUTING AMERICA REDLINES',
        '• Two-Deep: 2 reg leaders 21+ w/ YPT (MBC-only does NOT count)',
        '• Female 21+ Leader: Required for OVERNIGHT female youth activities',
        '• Prohibited: E-bikes & E-scooters banned',
        '• Tenting: Adults separate in Scouts BSA; youth <=2 yr gap & same gender',
        '• GTA 7.0.4.3: Underway pre-Jan 1, 2027 may finish prior requirements',
      ]
        .join('\n')
        .slice(0, 420),
    },
    {
      id: 'troop377-welcome',
      title: 'Troop 377F Crossover & Welcome Card',
      subtitle: 'Hawk Mountain Council • Frontier District',
      payload: [
        'WELCOME TO TROOP 377F (FRONTIER DISTRICT, HMC)',
        'Scout-led outdoor adventure, campouts & 2027 HMSR Summer Camp!',
        'Ask ASM / Special Events Chair Chad Geist about AOL visit night,',
        'Feb 8 Winter Fundraiser & Jan 31 HMSR Early-Bird Camp Readiness.',
      ]
        .join('\n')
        .slice(0, 420),
    },
    {
      id: 'station-scores',
      title: 'Station-to-Mayor Offline Score Packet',
      subtitle: `${sj?.entries.length || 0} Patrol(s) encoded in FFH1|STATION format`,
      payload: stationPayload.slice(0, 430),
    },
  ];
}

// ============================================================================
// 4. INTERACTIVE 2027 "CAN WE DO THIS?" POLICY & GRANDFATHERING SIMULATOR
// ============================================================================

export type VerdictLevel = 'PASS' | 'CAUTION' | 'STOP';

export interface PolicyScenarioVerdict {
  level: VerdictLevel;
  headline: string;
  explanation: string;
  citation: string;
  copyableReply: string;
}

export interface TentingScenarioInput {
  program: 'Scouts BSA' | 'Cub Scouts';
  adultInTentWithYouth: boolean;
  adultIsParentOrGuardian: boolean;
  sameGenderYouth: boolean;
  olderYouthAge: number;
  youngerYouthAge: number;
  soloTent: boolean;
}

export function evaluateTentingScenario2027(input: TentingScenarioInput): PolicyScenarioVerdict {
  const citation = 'Early 2027 Guide to Safe Scouting — Youth Protection & Barriers to Abuse (Accommodations)';
  if (input.soloTent && !input.adultInTentWithYouth) {
    const headline = 'PASS — Solo Youth Tent Permitted';
    const explanation =
      'A single youth tenting alone satisfies all age-gap and gender separation requirements across Scouting America programs.';
    return {
      level: 'PASS',
      headline,
      explanation,
      citation,
      copyableReply: `${headline}: ${explanation} (${citation})`,
    };
  }

  if (input.adultInTentWithYouth) {
    if (input.program === 'Scouts BSA') {
      const headline = 'STOP — Adults Tent Separately in Scouts BSA (Including Parents)';
      const explanation =
        'In Scouts BSA, no adult may share a tent with a youth — even if the adult is the Scout’s own parent or legal guardian.';
      return {
        level: 'STOP',
        headline,
        explanation,
        citation,
        copyableReply: `${headline}: ${explanation} (${citation})`,
      };
    }
    if (input.adultIsParentOrGuardian) {
      const headline = 'PASS — Cub Scout Parent/Guardian Tenting Exception';
      const explanation =
        'In Cub Scouting ONLY, parents or legal guardians may share a tent with their own child (no other youth may share that tent).';
      return {
        level: 'PASS',
        headline,
        explanation,
        citation,
        copyableReply: `${headline}: ${explanation} (${citation})`,
      };
    }
    const headline = 'STOP — Non-Parent Adult Cannot Tent With Youth';
    const explanation = 'Adults may never tent with unrelated youth in any Scouting America program.';
    return {
      level: 'STOP',
      headline,
      explanation,
      citation,
      copyableReply: `${headline}: ${explanation} (${citation})`,
    };
  }

  if (!input.sameGenderYouth) {
    const headline = 'STOP — Separate Tents Required by Gender';
    const explanation = 'Male and female youth participants may not share the same tent.';
    return {
      level: 'STOP',
      headline,
      explanation,
      citation,
      copyableReply: `${headline}: ${explanation} (${citation})`,
    };
  }

  const gap = Math.abs((input.olderYouthAge || 0) - (input.youngerYouthAge || 0));
  if (gap >= 2) {
    // Wait: Scouting America rule is "less than 2 years age difference" or "within 2 years"?
    // Let's check User Request #1 verbatim:
    // "youth tent by same gender and within a 2-year age gap (or solo tents); buddy pairs same gender (or mixed-gender 'truddy' of 3)."
    if (gap > 2) {
      const headline = `STOP — ${gap}-Year Age Gap Exceeds 2-Year Youth Tenting Rule`;
      const explanation =
        'Youth sharing a tent must be the same gender and within a 2-year age gap; use solo tents or pair closer-age buddies.';
      return {
        level: 'STOP',
        headline,
        explanation,
        citation,
        copyableReply: `${headline}: ${explanation} (${citation})`,
      };
    }
    if (gap === 2) {
      const headline = 'CAUTION — Exactly 2-Year Age Difference (Verify Birthdates / GTSS Wording)';
      const explanation =
        'Youth are 2 years apart; confirm exact birthdates satisfy Scouting America’s 2-year tenting window or assign a solo tent.';
      return {
        level: 'CAUTION',
        headline,
        explanation,
        citation,
        copyableReply: `${headline}: ${explanation} (${citation})`,
      };
    }
  }

  const headline = `PASS — Same-Gender Youth Within 2-Year Window (${gap} yr diff)`;
  const explanation =
    'Same-gender youth within the 2-year age window satisfy 2027 Scouting America tenting rules.';
  return {
    level: 'PASS',
    headline,
    explanation,
    citation,
    copyableReply: `${headline}: ${explanation} (${citation})`,
  };
}

export interface LeadershipScenarioInput {
  totalRegistered21PlusAdults: number;
  mbcOnlyAdultsIncludedAbove: number;
  isOvernight: boolean;
  femaleYouthPresent: boolean;
  registeredFemale21PlusPresentOvernight: boolean;
  eBikeOrEScooterPlanned: boolean;
}

export function evaluateLeadershipAndActivityScenario2027(
  input: LeadershipScenarioInput
): PolicyScenarioVerdict {
  const citation = 'Early 2027 Guide to Safe Scouting — Leadership Requirements & Prohibited Activities';
  if (input.eBikeOrEScooterPlanned) {
    const headline = 'STOP — E-Scooters & E-Bikes Are Prohibited in 2027 GTSS';
    const explanation =
      'Early 2027 GTSS explicitly adds e-scooters alongside the existing e-bike prohibition for Scouting activities.';
    return {
      level: 'STOP',
      headline,
      explanation,
      citation,
      copyableReply: `${headline}: ${explanation} (${citation})`,
    };
  }

  const qualifyingTwoDeep = Math.max(
    0,
    (input.totalRegistered21PlusAdults || 0) - Math.max(0, input.mbcOnlyAdultsIncludedAbove || 0)
  );
  if (qualifyingTwoDeep < 2) {
    const headline = `STOP — Only ${qualifyingTwoDeep} Qualifying Unit Leader(s) 21+ (Need 2+)`;
    const explanation =
      'Two registered adult leaders 21+ with current YPT/SAFEguarding are required for all Scouting activities. Merit Badge Counselor-only registration does NOT count toward unit two-deep leadership.';
    return {
      level: 'STOP',
      headline,
      explanation,
      citation,
      copyableReply: `${headline}: ${explanation} (${citation})`,
    };
  }

  if (input.femaleYouthPresent && input.isOvernight && !input.registeredFemale21PlusPresentOvernight) {
    const headline = 'STOP — Overnight Female Youth Activity Requires Registered Female Leader 21+';
    const explanation =
      'Under the Early 2027 GTSS update, a registered female adult leader 21+ must be present for overnight activities involving female youth.';
    return {
      level: 'STOP',
      headline,
      explanation,
      citation,
      copyableReply: `${headline}: ${explanation} (${citation})`,
    };
  }

  if (input.femaleYouthPresent && !input.isOvernight && !input.registeredFemale21PlusPresentOvernight) {
    const headline = 'PASS — Daytime-Only Activity Satisfies 2027 Two-Deep Rule';
    const explanation =
      'Early 2027 GTSS narrowed the mandatory registered female adult leader 21+ requirement specifically to OVERNIGHT activities involving female youth, provided two qualifying registered leaders 21+ are present.';
    return {
      level: 'PASS',
      headline,
      explanation,
      citation,
      copyableReply: `${headline}: ${explanation} (${citation})`,
    };
  }

  const headline = `PASS — ${qualifyingTwoDeep} Qualifying Leaders 21+ & 2027 GTSS Compliant`;
  const explanation =
    'Activity satisfies two-deep unit leadership, overnight gender coverage, and prohibited-device checks.';
  return {
    level: 'PASS',
    headline,
    explanation,
    citation,
    copyableReply: `${headline}: ${explanation} (${citation})`,
  };
}

export function evaluateGrandfathering2027(
  itemType: 'Rank' | 'Merit Badge',
  underwayBeforeJan1_2027: boolean
): PolicyScenarioVerdict {
  const citation = 'Scouts BSA Jan 1, 2027 Update — Guide to Advancement 7.0.4.3 & 4.0.0.1';
  if (underwayBeforeJan1_2027) {
    const headline = `PASS — Grandfathered on Pre-2027 ${itemType} Requirements`;
    const explanation =
      itemType === 'Rank'
        ? 'Scouts actively working on their current rank before January 1, 2027 may complete that rank under the pre-2027 requirements (then switch to 2027 requirements for the next rank).'
        : 'Scouts who officially began a Merit Badge with unit leader approval/counselor work before January 1, 2027 may finish under the requirements in effect when they started.';
    return {
      level: 'PASS',
      headline,
      explanation,
      citation,
      copyableReply: `${headline}: ${explanation} (${citation})`,
    };
  }

  const headline = `USE 2027 REQUIREMENTS — Started On/After Jan 1, 2027`;
  const explanation = `Any ${itemType.toLowerCase()} started on or after January 1, 2027 must use the updated 2027 Scouts BSA requirements.`;
  return {
    level: 'CAUTION',
    headline,
    explanation,
    citation,
    copyableReply: `${headline}: ${explanation} (${citation})`,
  };
}

// ============================================================================
// 5. 100% OFFLINE ASTRONOMICAL DAYLIGHT ALMANAC (HMSR, OLEY RT, FLEETWOOD PARK)
// ============================================================================

export interface FieldVenueCoordSpec {
  id: FieldVenueAlmanacId;
  name: string;
  address: string;
  lat: number;
  lon: number;
  medicalRoutingNote: string;
}

export const FRONTIER_VENUE_ALMANAC_SPECS: FieldVenueCoordSpec[] = [
  {
    id: 'hmsr',
    name: 'Hawk Mountain Scout Reservation (HMSR)',
    address: '402 Blue Mountain Rd, Schuylkill Haven, PA 17972',
    lat: 40.636,
    lon: -76.0265,
    medicalRoutingNote:
      'Camp Health Lodge / Ranger Gate → Schuylkill Haven / Pottsville hospital corridor (dial 911 for EMS gate escort)',
  },
  {
    id: 'oley-rt',
    name: 'Christ Lutheran Church (Frontier RT)',
    address: '325 Covered Bridge Rd, Oley, PA 19547',
    lat: 40.3887,
    lon: -75.7921,
    medicalRoutingNote:
      'PA-73 / Covered Bridge Rd → Oley Valley EMS / Reading Hospital corridor (AED & Fellowship Hall main exit)',
  },
  {
    id: 'fleetwood-park',
    name: 'Fleetwood Community Park (Scout Quest)',
    address: '333 N Main St, Fleetwood, PA 19522',
    lat: 40.4534,
    lon: -75.8174,
    medicalRoutingNote:
      'Main Pavilion First Aid Tent → Fleetwood EMS / Reading Hospital corridor via PA-662',
  },
];

export interface DaylightAlmanacResult {
  venue: FieldVenueCoordSpec;
  dateIso: string;
  isDst: boolean;
  civilDawnHHMM: string;
  sunriseHHMM: string;
  goldenHourStartHHMM: string;
  sunsetHHMM: string;
  civilDuskHHMM: string;
  totalDaylightMinutes: number;
  daylightDurationLabel: string;
}

function isUsEasternDst(year: number, month1: number, day: number): boolean {
  if (month1 < 3 || month1 > 11) return false;
  if (month1 > 3 && month1 < 11) return true;
  // 2nd Sunday in March, 1st Sunday in November
  const firstDow = new Date(Date.UTC(year, month1 - 1, 1)).getUTCDay();
  if (month1 === 3) {
    const secondSunday = 8 + ((7 - firstDow) % 7);
    return day >= secondSunday;
  }
  const firstSunday = 1 + ((7 - firstDow) % 7);
  return day < firstSunday;
}

function dayOfYear(year: number, month1: number, day: number): number {
  const start = Date.UTC(year, 0, 1);
  const cur = Date.UTC(year, month1 - 1, day);
  return Math.floor((cur - start) / 86_400_000) + 1;
}

function formatMinutesOfDay(minsFloat: number): string {
  const wrapped = ((Math.round(minsFloat) % 1440) + 1440) % 1440;
  const hh = String(Math.floor(wrapped / 60)).padStart(2, '0');
  const mm = String(wrapped % 60).padStart(2, '0');
  return `${hh}:${mm}`;
}

function computeSolarEventMinutesLocal(
  latDeg: number,
  lonDeg: number,
  doy: number,
  zenithDeg: number,
  tzOffsetHours: number,
  isSunrise: boolean
): number {
  const rad = Math.PI / 180;
  const gamma = ((2 * Math.PI) / 365) * (doy - 1);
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
    Math.cos(zenithDeg * rad) / (Math.cos(latDeg * rad) * Math.cos(decl)) -
    Math.tan(latDeg * rad) * Math.tan(decl);
  const clamped = Math.max(-1, Math.min(1, cosHa));
  const haDeg = Math.acos(clamped) / rad;
  const signedHa = isSunrise ? haDeg : -haDeg;
  const utcMinutes = 720 - 4 * (lonDeg + signedHa) - eqTime;
  return utcMinutes + tzOffsetHours * 60;
}

export function computeOfflineDaylightAlmanac(
  venueId: FieldVenueAlmanacId,
  dateIso: string
): DaylightAlmanacResult {
  const venue =
    FRONTIER_VENUE_ALMANAC_SPECS.find((v) => v.id === venueId) || FRONTIER_VENUE_ALMANAC_SPECS[0];
  const parts = (dateIso || '2027-01-16').split('-').map((n) => parseInt(n, 10));
  const year = parts[0] || 2027;
  const month = parts[1] || 1;
  const day = parts[2] || 16;

  const isDst = isUsEasternDst(year, month, day);
  const tzOffset = isDst ? -4 : -5;
  const doy = dayOfYear(year, month, day);

  const civilDawnMin = computeSolarEventMinutesLocal(venue.lat, venue.lon, doy, 96.0, tzOffset, true);
  const sunriseMin = computeSolarEventMinutesLocal(venue.lat, venue.lon, doy, 90.833, tzOffset, true);
  const sunsetMin = computeSolarEventMinutesLocal(venue.lat, venue.lon, doy, 90.833, tzOffset, false);
  const civilDuskMin = computeSolarEventMinutesLocal(venue.lat, venue.lon, doy, 96.0, tzOffset, false);
  const goldenStartMin = Math.max(sunriseMin, sunsetMin - 45);
  const totalDaylight = Math.max(0, Math.round(sunsetMin - sunriseMin));
  const hrs = Math.floor(totalDaylight / 60);
  const mins = totalDaylight % 60;

  return {
    venue,
    dateIso: `${year}-${String(month).padStart(2, '0')}-${String(day).padStart(2, '0')}`,
    isDst,
    civilDawnHHMM: formatMinutesOfDay(civilDawnMin),
    sunriseHHMM: formatMinutesOfDay(sunriseMin),
    goldenHourStartHHMM: formatMinutesOfDay(goldenStartMin),
    sunsetHHMM: formatMinutesOfDay(sunsetMin),
    civilDuskHHMM: formatMinutesOfDay(civilDuskMin),
    totalDaylightMinutes: totalDaylight,
    daylightDurationLabel: `${hrs}h ${mins}m`,
  };
}

// ============================================================================
// 6. MANUAL SINGLE-EVENT .ICS EXPORTER (NEVER AUTO-WRITES TO GOOGLE CALENDAR)
// ============================================================================

export interface ManualIcsEventInput {
  uidSuffix: string;
  title: string;
  dateIso: string; // YYYY-MM-DD
  startHHMM: string; // e.g. "18:15"
  endHHMM: string; // e.g. "20:30"
  location: string;
  description: string;
}

export function buildManualSingleEventIcs(ev: ManualIcsEventInput): string {
  const cleanDate = (ev.dateIso || '2027-01-13').replace(/[^0-9]/g, '').slice(0, 8) || '20270113';
  const cleanStart = (ev.startHHMM || '18:15').replace(':', '').padEnd(4, '0').slice(0, 4);
  const cleanEnd = (ev.endHHMM || '20:30').replace(':', '').padEnd(4, '0').slice(0, 4);
  const stamp = new Date().toISOString().replace(/[-:]/g, '').slice(0, 15) + 'Z';
  const esc = (s: string) =>
    (s || '').replace(/\\/g, '\\\\').replace(/\n/g, '\\n').replace(/,/g, '\\,').replace(/;/g, '\\;');

  return [
    'BEGIN:VCALENDAR',
    'VERSION:2.0',
    'PRODID:-//Frontier Fieldhouse//Scouting Operations//EN',
    'CALSCALE:GREGORIAN',
    'METHOD:PUBLISH',
    'BEGIN:VEVENT',
    `UID:ffh-${ev.uidSuffix}-${cleanDate}@frontier-fieldhouse`,
    `DTSTAMP:${stamp}`,
    `DTSTART:${cleanDate}T${cleanStart}00`,
    `DTEND:${cleanDate}T${cleanEnd}00`,
    `SUMMARY:${esc(ev.title)}`,
    `LOCATION:${esc(ev.location)}`,
    `DESCRIPTION:${esc(ev.description)}`,
    'END:VEVENT',
    'END:VCALENDAR',
  ].join('\r\n');
}
