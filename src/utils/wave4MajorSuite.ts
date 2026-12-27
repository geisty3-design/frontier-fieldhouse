import {
  DistrictMilestone,
  FieldhouseState,
  FrontierUnit,
  HmsrCampDayId,
  HmsrDailyAdultCoverage,
  StationJudgeEntry,
  Wave4OperationsState,
} from '../types';
import { DEFAULT_COMMISSIONER_RECOGNITION } from './coachingAndSchedule';
import { countEnteredUnitMetrics, formatMetricCell, resolveUnitMetrics } from './officialUnitMetrics';
import { resolveActiveProfile } from './v220DefaultsAndHelpers';
import { getActiveYearWindow, isContactInActiveWindow } from './v340Features';
import { computeFrontierRollCallMetrics, resolveDistrictOpsV410 } from './v410DistrictSuite';
import { DEFAULT_ROUNDTABLE_LOCATION } from './wave1OnboardingSuite';
import { MY_SIX_RT_ROLLCALL_MAP, resolveWave3Operations } from './wave3OperationsSuite';

// ============================================================================
// 0. WAVE 4 (V5.0.0) CLEAN-SLATE DEFAULTS & RESOLVER (ZERO FAKE NUMBERS)
// ============================================================================

export const HMSR_CAMP_DAYS: readonly HmsrCampDayId[] = [
  'Sun',
  'Mon',
  'Tue',
  'Wed',
  'Thu',
  'Fri',
  'Sat',
] as const;

export function createEmptyHmsrDailyCoverageMap(): Record<HmsrCampDayId, HmsrDailyAdultCoverage> {
  return {
    Sun: { day: 'Sun', registered21PlusCount: 0, female21PlusCount: 0 },
    Mon: { day: 'Mon', registered21PlusCount: 0, female21PlusCount: 0 },
    Tue: { day: 'Tue', registered21PlusCount: 0, female21PlusCount: 0 },
    Wed: { day: 'Wed', registered21PlusCount: 0, female21PlusCount: 0 },
    Thu: { day: 'Thu', registered21PlusCount: 0, female21PlusCount: 0 },
    Fri: { day: 'Fri', registered21PlusCount: 0, female21PlusCount: 0 },
    Sat: { day: 'Sat', registered21PlusCount: 0, female21PlusCount: 0 },
  };
}

export const DEFAULT_WAVE4_OPERATIONS: Wave4OperationsState = {
  hmsrFemaleYouthAttending: false,
  hmsrPaidEarlyBirdCount: 0,
  hmsrPaidRegularCount: 0,
  hmsrCampershipRequestedCount: 0,
  hmsrDailyAdultCoverage: createEmptyHmsrDailyCoverageMap(),
  pairedDenChiefCount358: 0,
  pairedDenChiefCount585: 0,
  pairedJointEventDate358: '',
  pairedJointEventDate585: '',
  klondikeEventTitleOverride: '',
};

export function resolveWave4Operations(
  stateOrRaw?: FieldhouseState | Wave4OperationsState | null
): Wave4OperationsState {
  const raw: Partial<Wave4OperationsState> =
    stateOrRaw && 'units' in stateOrRaw && 'contacts' in stateOrRaw
      ? stateOrRaw.wave4Operations || {}
      : ((stateOrRaw as Partial<Wave4OperationsState>) || {});

  const baseCoverage = createEmptyHmsrDailyCoverageMap();
  for (const day of HMSR_CAMP_DAYS) {
    const incoming = raw.hmsrDailyAdultCoverage?.[day];
    if (incoming) {
      baseCoverage[day] = {
        day,
        registered21PlusCount: Math.max(0, Number(incoming.registered21PlusCount) || 0),
        female21PlusCount: Math.max(0, Number(incoming.female21PlusCount) || 0),
      };
    }
  }

  return {
    hmsrFemaleYouthAttending: Boolean(raw.hmsrFemaleYouthAttending),
    hmsrPaidEarlyBirdCount: Math.max(0, Number(raw.hmsrPaidEarlyBirdCount) || 0),
    hmsrPaidRegularCount: Math.max(0, Number(raw.hmsrPaidRegularCount) || 0),
    hmsrCampershipRequestedCount: Math.max(0, Number(raw.hmsrCampershipRequestedCount) || 0),
    hmsrDailyAdultCoverage: baseCoverage,
    pairedDenChiefCount358: Math.max(0, Number(raw.pairedDenChiefCount358) || 0),
    pairedDenChiefCount585: Math.max(0, Number(raw.pairedDenChiefCount585) || 0),
    pairedJointEventDate358: (raw.pairedJointEventDate358 || '').trim(),
    pairedJointEventDate585: (raw.pairedJointEventDate585 || '').trim(),
    klondikeEventTitleOverride: (raw.klondikeEventTitleOverride || '').trim(),
  };
}

// ============================================================================
// 1. WAVE 4 ITEM 1: PAIRED-UNIT (358B & 585F) & CHARTER-PARTNER SYNERGY
//    (Strictly zero confidentialCoachingNote leakage!)
// ============================================================================

export interface PairedCharterFamilyModel {
  familyKey: '358' | '585';
  familyBadge: string;
  pack: FrontierUnit | undefined;
  troop: FrontierUnit | undefined;
  packContactsInWindow: number;
  troopContactsInWindow: number;
  packMetricsEntered: number;
  troopMetricsEntered: number;
  sharedCharterPartner: string;
  sharedCorName: string;
  charterExpiresOn: string;
  expectedBridgingAols: number;
  denChiefCount: number;
  jointEventDate: string;
}

export function evaluatePairedCharterFamilies(
  state: FieldhouseState
): PairedCharterFamilyModel[] {
  const rec = state.commissionerRecognition || DEFAULT_COMMISSIONER_RECOGNITION;
  const win = getActiveYearWindow(state.contacts, Boolean(rec.useScoutingYear));
  const activeContacts = state.contacts.filter((c) =>
    isContactInActiveWindow(c.contactDate, win)
  );
  const w3 = resolveWave3Operations(state);
  const w4 = resolveWave4Operations(state);

  const buildFamily = (
    familyKey: '358' | '585',
    familyBadge: string,
    packId: string,
    troopId: string
  ): PairedCharterFamilyModel => {
    const pack = state.units.find((u) => u.id === packId);
    const troop = state.units.find((u) => u.id === troopId);
    const packContactsInWindow = activeContacts.filter((c) => c.unitId === packId).length;
    const troopContactsInWindow = activeContacts.filter((c) => c.unitId === troopId).length;
    const packMetricsEntered = countEnteredUnitMetrics(pack?.unitMetrics);
    const troopMetricsEntered = countEnteredUnitMetrics(troop?.unitMetrics);
    const sharedCharterPartner =
      pack?.charteredOrg?.trim() || troop?.charteredOrg?.trim() || 'Charter Partner Not Entered';
    const sharedCorName =
      pack?.corName?.trim() || troop?.corName?.trim() || '';
    const charterExpiresOn =
      pack?.charterExpiresOn?.trim() || troop?.charterExpiresOn?.trim() || '';
    const expectedBridgingAols = w3.aolBridgeByPack[packId]?.expectedAolCount || 0;
    const denChiefCount =
      familyKey === '358' ? w4.pairedDenChiefCount358 : w4.pairedDenChiefCount585;
    const jointEventDate =
      familyKey === '358' ? w4.pairedJointEventDate358 : w4.pairedJointEventDate585;

    return {
      familyKey,
      familyBadge,
      pack,
      troop,
      packContactsInWindow,
      troopContactsInWindow,
      packMetricsEntered,
      troopMetricsEntered,
      sharedCharterPartner,
      sharedCorName,
      charterExpiresOn,
      expectedBridgingAols,
      denChiefCount,
      jointEventDate,
    };
  };

  return [
    buildFamily('358', '358B Pack & Troop Family', 'pack-358', 'troop-358'),
    buildFamily('585', '585F Pack & Troop Family', 'pack-585', 'troop-585'),
  ];
}

export function buildCharterPartnerImpactBrief(
  state: FieldhouseState,
  familyKey: '358' | '585'
): string {
  const families = evaluatePairedCharterFamilies(state);
  const fam = families.find((f) => f.familyKey === familyKey) || families[0];
  const profile = resolveActiveProfile(state.profileOverride);
  const packMetrics = resolveUnitMetrics(fam.pack?.unitMetrics);
  const troopMetrics = resolveUnitMetrics(fam.troop?.unitMetrics);

  const packBadge = familyKey === '358' ? 'Pack 358B' : 'Pack 585F';
  const troopBadge = familyKey === '358' ? 'Troop 358B' : 'Troop 585F';
  const greetingTarget = fam.sharedCorName
    ? `${fam.sharedCorName} & ${fam.sharedCharterPartner} Leadership`
    : `${fam.sharedCharterPartner} Leadership & COR`;

  return [
    `ANNUAL CHARTER-PARTNER SCOUTING IMPACT & SYNERGY BRIEF — ${fam.familyBadge.toUpperCase()}`,
    `To: ${greetingTarget}`,
    `From: ${profile.name} (BSA ID: ${profile.bsaId}) — Unit Commissioner, Frontier District, Hawk Mountain Council`,
    ``,
    `Thank you for partnering with Scouting America to host and mentor local families through ${packBadge} and ${troopBadge}! Here is a quick snapshot of your paired Scouting family (aggregate metrics only — zero youth PII):`,
    ``,
    `1. ${packBadge.toUpperCase()} SNAPSHOT (${fam.packContactsInWindow}/${fam.pack?.annualTargetContacts || 5}+ Commissioner Visits Logged)`,
    `   • Size: ${formatMetricCell(packMetrics.size)} | Retention: ${formatMetricCell(packMetrics.retention)} | Training: ${formatMetricCell(packMetrics.training)} | Outdoor: ${formatMetricCell(packMetrics.outdoorSuperActivity)}`,
    ``,
    `2. ${troopBadge.toUpperCase()} SNAPSHOT (${fam.troopContactsInWindow}/${fam.troop?.annualTargetContacts || 5}+ Commissioner Visits Logged)`,
    `   • Size: ${formatMetricCell(troopMetrics.size)} | Retention: ${formatMetricCell(troopMetrics.retention)} | Training: ${formatMetricCell(troopMetrics.training)} | Outdoor: ${formatMetricCell(troopMetrics.outdoorSuperActivity)}`,
    ``,
    `3. PACK-TO-TROOP CONTINUITY & 2027 CHARTER READINESS`,
    `   • Arrow of Light Bridging Pipeline: ${fam.expectedBridgingAols} AOL Scout(s) tracked`,
    `   • Active Den Chiefs Supporting ${packBadge}: ${fam.denChiefCount}`,
    `   • Next Joint Pack/Troop Activity or Crossover: ${fam.jointEventDate || 'TBD with Key 3'}`,
    `   • Charter Renewal Target: ${fam.charterExpiresOn || 'Confirm in my.scouting'} (active paid registration required Jan 1, 2027; transitioning toward unit-managed common Feb 2028 cycle)`,
    ``,
    `Please reach out anytime if Frontier District or Hawk Mountain Council can support your facility calendar, Scouting Sunday / Charter Partner recognition, or COR my.scouting approvals!`,
  ].join('\n');
}

// ============================================================================
// 2. WAVE 4 ITEM 2: MULTI-STATION KLONDIKE & FIRST AID LEADERBOARD & CERTS
// ============================================================================

export type KlondikeRibbonTier = 'Gold Rush' | 'Silver Sled' | 'Frontier Trailblazer';

export interface KlondikeLeaderboardRow {
  rank: number;
  unitAndPatrolName: string; // Strictly Unit # & Patrol Name only — zero youth PII
  stationsCompleted: number;
  totalPoints: number;
  averageScore: number;
  patrolMethodAndSpiritTiebreak: number;
  safetyGearTiebreak: number;
  ribbonTier: KlondikeRibbonTier;
  stationBreakdown: Array<{ stationName: string; score: number }>;
}

export function classifyKlondikeRibbonTier(avgScore: number): KlondikeRibbonTier {
  if (avgScore >= 90) return 'Gold Rush';
  if (avgScore >= 80) return 'Silver Sled';
  return 'Frontier Trailblazer';
}

export function evaluateKlondikeMultiStationLeaderboard(
  state: FieldhouseState
): KlondikeLeaderboardRow[] {
  const sj = state.stationJudge;
  if (!sj) return [];

  // Collect per-station entries, deduplicating activeStationName against multiStationScores
  const byStation = new Map<string, StationJudgeEntry[]>();
  if (sj.multiStationScores) {
    for (const [stName, list] of Object.entries(sj.multiStationScores)) {
      if (Array.isArray(list) && list.length > 0) {
        byStation.set(stName.trim() || 'Station', list);
      }
    }
  }
  const activeSt = (sj.activeStationName || '').trim() || 'Active Station';
  if (Array.isArray(sj.entries) && sj.entries.length > 0) {
    const existing = byStation.get(activeSt) || [];
    const mergedByPatrol = new Map<string, StationJudgeEntry>();
    for (const e of existing) {
      mergedByPatrol.set(e.unitAndPatrolName.trim().toLowerCase(), e);
    }
    // Live entries override older snapshot for the active station
    for (const e of sj.entries) {
      mergedByPatrol.set(e.unitAndPatrolName.trim().toLowerCase(), e);
    }
    byStation.set(activeSt, Array.from(mergedByPatrol.values()));
  }

  interface Accumulator {
    displayName: string;
    totalPoints: number;
    pmSpirit: number;
    safety: number;
    breakdown: Array<{ stationName: string; score: number }>;
  }

  const patrolAcc = new Map<string, Accumulator>();

  for (const [stationName, entries] of byStation.entries()) {
    for (const entry of entries) {
      const rawName = (entry.unitAndPatrolName || '').trim();
      if (!rawName) continue;
      const key = rawName.toLowerCase();
      const score =
        (Number(entry.patrolMethodScore) || 0) +
        (Number(entry.technicalSkillScore) || 0) +
        (Number(entry.scoutSpiritScore) || 0) +
        (Number(entry.safetyGearScore) || 0);
      const cur = patrolAcc.get(key) || {
        displayName: rawName,
        totalPoints: 0,
        pmSpirit: 0,
        safety: 0,
        breakdown: [],
      };
      cur.totalPoints += score;
      cur.pmSpirit +=
        (Number(entry.patrolMethodScore) || 0) + (Number(entry.scoutSpiritScore) || 0);
      cur.safety += Number(entry.safetyGearScore) || 0;
      cur.breakdown.push({ stationName, score });
      patrolAcc.set(key, cur);
    }
  }

  const sorted = Array.from(patrolAcc.values()).sort((a, b) => {
    if (b.totalPoints !== a.totalPoints) return b.totalPoints - a.totalPoints;
    if (b.pmSpirit !== a.pmSpirit) return b.pmSpirit - a.pmSpirit;
    if (b.safety !== a.safety) return b.safety - a.safety;
    return a.displayName.localeCompare(b.displayName);
  });

  return sorted.map((acc, idx) => {
    const count = Math.max(1, acc.breakdown.length);
    const avg = Math.round((acc.totalPoints / count) * 10) / 10;
    return {
      rank: idx + 1,
      unitAndPatrolName: acc.displayName,
      stationsCompleted: acc.breakdown.length,
      totalPoints: acc.totalPoints,
      averageScore: avg,
      patrolMethodAndSpiritTiebreak: acc.pmSpirit,
      safetyGearTiebreak: acc.safety,
      ribbonTier: classifyKlondikeRibbonTier(avg),
      stationBreakdown: acc.breakdown,
    };
  });
}

export function formatKlondikeOfficialResultsText(state: FieldhouseState): string {
  const rows = evaluateKlondikeMultiStationLeaderboard(state);
  const w4 = resolveWave4Operations(state);
  const eventTitle =
    w4.klondikeEventTitleOverride || 'Frontier District Klondike Derby & First Aid Meet';

  if (rows.length === 0) {
    return `${eventTitle.toUpperCase()}\nNo patrol station scores recorded yet.`;
  }

  return [
    `${eventTitle.toUpperCase()} — OFFICIAL PATROL STANDINGS`,
    `Frontier District (05), Hawk Mountain Council • Zero Youth PII (Unit & Patrol Names Only)`,
    `Tie-Breaker: 1st Patrol Method + Scout Spirit · 2nd Safety & Gear`,
    ``,
    ...rows.map(
      (r) =>
        `#${r.rank} ${r.unitAndPatrolName} — ${r.totalPoints} pts (${r.stationsCompleted} stn · Avg ${r.averageScore}/100 · ${r.ribbonTier}) [PM+Spirit: ${r.patrolMethodAndSpiritTiebreak}]`
    ),
  ].join('\n');
}

export function buildKlondikeAwardCertificatesHtml(
  state: FieldhouseState,
  todayIso?: string
): string {
  const rows = evaluateKlondikeMultiStationLeaderboard(state);
  const w4 = resolveWave4Operations(state);
  const eventTitle =
    w4.klondikeEventTitleOverride || 'Frontier District Klondike Derby & First Aid Meet';
  const dateStr = todayIso || new Date().toISOString().slice(0, 10);
  const profile = resolveActiveProfile(state.profileOverride);

  const escapeHtml = (s: string) =>
    s
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');

  const cardsHtml =
    rows.length === 0
      ? `<p>No patrol scores recorded yet.</p>`
      : rows
          .map(
            (r) => `
      <section class="cert">
        <div class="eyebrow">FRONTIER DISTRICT (05) • HAWK MOUNTAIN COUNCIL • SCOUTING AMERICA</div>
        <h1>${escapeHtml(eventTitle)}</h1>
        <div class="ribbon">${escapeHtml(r.ribbonTier.toUpperCase())} RIBBON • PLACE #${r.rank}</div>
        <p class="awarded">Presented in recognition of Patrol Method, Scout Spirit, and Outdoor Skill to</p>
        <div class="patrol">${escapeHtml(r.unitAndPatrolName)}</div>
        <div class="score">Cumulative Score: <strong>${r.totalPoints} pts</strong> across <strong>${r.stationsCompleted}</strong> station(s) (Avg ${r.averageScore}/100)</div>
        <div class="sigs">
          <div><strong>Andy Rimby</strong><br/><span>District Commissioner</span></div>
          <div><strong>Abby Wertman</strong><br/><span>Frontier District Executive</span></div>
          <div><strong>${escapeHtml(profile.name)}</strong><br/><span>District Activities Lead</span></div>
        </div>
        <div class="date">Issued ${escapeHtml(dateStr)}</div>
      </section>`
          )
          .join('\n');

  return `<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8"/>
<title>${escapeHtml(eventTitle)} — Patrol Award Certificates</title>
<style>
  body { font-family: Georgia, 'Times New Roman', serif; background: #0f1f18; color: #111827; margin: 0; padding: 24px; }
  .cert { background: #fffdf7; border: 6px double #b45309; border-radius: 16px; padding: 36px; max-width: 780px; margin: 0 auto 28px auto; text-align: center; page-break-after: always; }
  .eyebrow { font-family: system-ui, sans-serif; font-size: 11px; font-weight: 800; letter-spacing: 0.14em; color: #065f46; }
  h1 { font-size: 26px; margin: 10px 0; color: #0f1f18; }
  .ribbon { display: inline-block; background: #fef3c7; border: 1px solid #d97706; color: #92400e; font-family: system-ui, sans-serif; font-weight: 800; font-size: 13px; padding: 6px 16px; border-radius: 999px; margin: 8px 0; }
  .awarded { font-size: 14px; color: #374151; margin: 12px 0 6px 0; }
  .patrol { font-size: 30px; font-weight: 800; color: #111827; margin: 8px 0 14px 0; }
  .score { font-family: system-ui, sans-serif; font-size: 13px; color: #1f2937; margin-bottom: 24px; }
  .sigs { display: flex; justify-content: space-around; gap: 16px; border-top: 1px solid #e5e7eb; padding-top: 16px; font-family: system-ui, sans-serif; font-size: 12px; }
  .sigs span { color: #6b7280; font-size: 11px; }
  .date { margin-top: 14px; font-family: system-ui, sans-serif; font-size: 11px; color: #6b7280; }
  @media print { body { background: #ffffff; padding: 0; } .cert { margin: 0 auto; box-shadow: none; } }
</style>
</head>
<body>
${cardsHtml}
</body>
</html>`;
}

// ============================================================================
// 3. WAVE 4 ITEM 3: POST-ROUNDTABLE RECAP & 3-MONTH MISSING-UNIT OUTREACH
// ============================================================================

export interface PostRtOutreachModel {
  meetingDate: string;
  venue: string;
  presentMySixBadges: string[];
  missingMySix: Array<{ unitId: string; rtCode: string; badgeLabel: string }>;
  missingThreePlusMonthCodes: string[];
}

export function evaluatePostRtOutreach(state: FieldhouseState): PostRtOutreachModel {
  const v410 = resolveDistrictOpsV410(state.districtOpsV410);
  const presentSet = new Set(v410.rtPresentUnitCodes);
  const rollMetrics = computeFrontierRollCallMetrics(v410);

  const presentMySixBadges: string[] = [];
  const missingMySix: Array<{ unitId: string; rtCode: string; badgeLabel: string }> = [];

  for (const u of MY_SIX_RT_ROLLCALL_MAP) {
    if (presentSet.has(u.rtCode)) {
      presentMySixBadges.push(u.badgeLabel);
    } else {
      missingMySix.push({
        unitId: u.unitId,
        rtCode: u.rtCode,
        badgeLabel: u.badgeLabel,
      });
    }
  }

  return {
    meetingDate: (state.roundtable.nextMeetingDate || '').trim() || '2nd Wednesday',
    venue: (state.roundtable.location || '').trim() || DEFAULT_ROUNDTABLE_LOCATION,
    presentMySixBadges,
    missingMySix,
    missingThreePlusMonthCodes: rollMetrics.missingThreePlusMonthsCodes,
  };
}

export function buildPostRtAbsentUnitRecapText(
  state: FieldhouseState,
  targetBadgeLabel?: string
): string {
  const rt = state.roundtable;
  const profile = resolveActiveProfile(state.profileOverride);
  const greeting = targetBadgeLabel ? `Hi ${targetBadgeLabel} Key 3 Team,` : `Hi Key 3 Team,`;
  const openChecks = (rt.workshopChecklist || []).map((c) => `• ${c.label}`);

  return [
    greeting,
    ``,
    `We missed seeing you at Frontier District Roundtable (${rt.nextMeetingDate || '2nd Wednesday'} at ${rt.location || DEFAULT_ROUNDTABLE_LOCATION}), so I wanted to pass along the quick 60-second highlights and handouts for your leaders:`,
    ``,
    `• Monthly Theme: ${rt.workshopMonthTheme || 'Frontier District Program Updates'}`,
    `• Breakout Spotlight: ${rt.workshopBreakoutTopic || 'Unit Operations & Upcoming District Calendar'}`,
    ...(rt.workshopTakeaways?.trim() ? [`• Key Takeaways: ${rt.workshopTakeaways.trim()}`] : []),
    ...(openChecks.length > 0 ? [``, `Handouts / Action Checklist:`, ...openChecks.slice(0, 5)] : []),
    ``,
    `Let me know if I can drop off any resources or help with anything on your upcoming unit calendar!`,
    ``,
    `Yours in Scouting,`,
    `${profile.name}`,
    `Unit Commissioner — Frontier District, Hawk Mountain Council`,
  ].join('\n');
}

export function buildThreeMonthMissingStaffTriageText(state: FieldhouseState): string {
  const model = evaluatePostRtOutreach(state);
  const v410 = resolveDistrictOpsV410(state.districtOpsV410);
  const monthsRecorded = Object.keys(v410.rtAttendanceHistoryByMonth || {}).length;

  return [
    `FRONTIER DISTRICT (05) ROUNDTABLE 3+ MONTH ABSENCE TRIAGE`,
    `For: Andy Rimby (District / Roundtable Commissioner) & Abby Wertman (Frontier DE)`,
    `Recorded Roundtable Months in History: ${monthsRecorded} | Tonight Checked-In: ${v410.rtPresentUnitCodes.length}/44`,
    ``,
    model.missingThreePlusMonthCodes.length === 0
      ? `No Frontier units flagged with 3+ consecutive recorded Roundtable absences yet (stamp monthly attendance after each 2nd Wednesday roll-call to track multi-month trends).`
      : `Units Absent Across Last 3 Recorded Roundtables (${model.missingThreePlusMonthCodes.length}):\n• ${model.missingThreePlusMonthCodes.join(', ')}`,
  ].join('\n');
}

// ============================================================================
// 4. WAVE 4 ITEM 4: HEADER 14-DAY MILESTONE RADAR FULL CRUD HELPERS
// ============================================================================

export function upsertDistrictMilestoneInList(
  existing: DistrictMilestone[],
  milestone: DistrictMilestone
): DistrictMilestone[] {
  const filtered = existing.filter((m) => m.id !== milestone.id);
  return [...filtered, milestone].sort((a, b) => a.date.localeCompare(b.date));
}

export function deleteDistrictMilestoneFromList(
  existing: DistrictMilestone[],
  milestoneId: string
): DistrictMilestone[] {
  return existing.filter((m) => m.id !== milestoneId);
}

// ============================================================================
// 5. WAVE 4 ITEM 5: TROOP 377F 2027 HMSR SUMMER CAMP READINESS COMMAND
// ============================================================================

export interface HmsrDayCoverageStatus {
  day: HmsrCampDayId;
  registered21PlusCount: number;
  female21PlusCount: number;
  twoDeepMet: boolean;
  femaleOvernightMet: boolean;
  dayCompliant: boolean;
}

export interface HmsrCampReadinessModel {
  youthAttending: number;
  adultsAttending: number;
  paidDepositsTotal: number;
  unpaidYouthGap: number;
  youthPartsABGap: number;
  youthPartCGap: number;
  adultsPartsABCGap: number;
  dailyCoverage: HmsrDayCoverageStatus[];
  compliantDaysCount: number;
  gapDays: HmsrCampDayId[];
  compactCoverageBadge: string;
}

export function evaluateHmsrSummerCampReadiness(
  state: FieldhouseState
): HmsrCampReadinessModel {
  const hmsr = state.hmsrCamp;
  const w4 = resolveWave4Operations(state);

  const youthAttending = Math.max(0, Number(hmsr.youthAttendingCount) || 0);
  const adultsAttending = Math.max(0, Number(hmsr.adultsAttendingCount) || 0);

  const paidDepositsTotal =
    w4.hmsrPaidEarlyBirdCount + w4.hmsrPaidRegularCount + w4.hmsrCampershipRequestedCount;
  const unpaidYouthGap = Math.max(0, youthAttending - paidDepositsTotal);
  const youthPartsABGap = Math.max(0, youthAttending - (Number(hmsr.youthPartsABCount) || 0));
  const youthPartCGap = Math.max(0, youthAttending - (Number(hmsr.youthPartCPhysicalCount) || 0));
  const adultsPartsABCGap = Math.max(
    0,
    adultsAttending - (Number(hmsr.adultsPartsABCCount) || 0)
  );

  const dailyCoverage: HmsrDayCoverageStatus[] = HMSR_CAMP_DAYS.map((day) => {
    const slot = w4.hmsrDailyAdultCoverage[day];
    const twoDeepMet = slot.registered21PlusCount >= 2;
    const femaleOvernightMet = !w4.hmsrFemaleYouthAttending || slot.female21PlusCount >= 1;
    return {
      day,
      registered21PlusCount: slot.registered21PlusCount,
      female21PlusCount: slot.female21PlusCount,
      twoDeepMet,
      femaleOvernightMet,
      dayCompliant: twoDeepMet && femaleOvernightMet,
    };
  });

  const compliantDaysCount = dailyCoverage.filter((d) => d.dayCompliant).length;
  const gapDays = dailyCoverage.filter((d) => !d.dayCompliant).map((d) => d.day);

  const hasAnyHmsrInput =
    youthAttending > 0 ||
    adultsAttending > 0 ||
    dailyCoverage.some((d) => d.registered21PlusCount > 0);

  const compactCoverageBadge = !hasAnyHmsrInput
    ? 'HMSR: Awaiting Roster'
    : gapDays.length === 0 && youthPartCGap === 0
      ? 'HMSR: 7/7 2-Deep & Part C ✓'
      : `HMSR: ${compliantDaysCount}/7 Days · ${youthPartCGap} Part C Due`;

  return {
    youthAttending,
    adultsAttending,
    paidDepositsTotal,
    unpaidYouthGap,
    youthPartsABGap,
    youthPartCGap,
    adultsPartsABCGap,
    dailyCoverage,
    compliantDaysCount,
    gapDays,
    compactCoverageBadge,
  };
}

export function buildHmsrParentReadinessUpdateText(state: FieldhouseState): string {
  const hmsr = state.hmsrCamp;
  const w4 = resolveWave4Operations(state);
  const model = evaluateHmsrSummerCampReadiness(state);

  return [
    `TROOP 377F — 2027 HAWK MOUNTAIN SCOUT RESERVATION (HMSR) READINESS UPDATE`,
    `Camp Dates: ${hmsr.campDatesLabel || 'Summer 2027'} | Campsite: ${hmsr.campsiteName || 'HMSR Campsite'}`,
    `Aggregate Counts Only — Strictly Zero Youth PII`,
    ``,
    `1. SCOUT REGISTRATION & DEPOSIT TIERS`,
    `   • Scouts Attending: ${model.youthAttending} | Deposits Tracked: ${model.paidDepositsTotal} (Early-Bird: ${w4.hmsrPaidEarlyBirdCount} · Regular: ${w4.hmsrPaidRegularCount} · Campership: ${w4.hmsrCampershipRequestedCount})`,
    `   • Remaining Deposits Needed: ${model.unpaidYouthGap}`,
    ``,
    `2. ANNUAL HEALTH & MEDICAL RECORD (PARTS A, B & DOCTOR PHYSICAL PART C)`,
    `   • Youth Parts A & B Received: ${hmsr.youthPartsABCount}/${model.youthAttending} (${model.youthPartsABGap} remaining)`,
    `   • Youth Part C Pre-Participation Physical (>72-hr camp requirement): ${hmsr.youthPartCPhysicalCount}/${model.youthAttending} (${model.youthPartCGap} remaining — schedule doctor visits early!)`,
    `   • Adult Leaders Parts A, B & C: ${hmsr.adultsPartsABCCount}/${model.adultsAttending}`,
    ``,
    `3. SUN–SAT ADULT TWO-DEEP & OVERNIGHT COVERAGE`,
    `   • Days Fully Covered (2+ Registered 21+ Leaders${w4.hmsrFemaleYouthAttending ? ' incl. 1+ Female 21+ Leader' : ''}): ${model.compliantDaysCount}/7`,
    model.gapDays.length === 0
      ? `   • All 7 days Sun–Sat meet Early-2027 GTSS overnight two-deep coverage ✓`
      : `   • Split-Shift Adult Coverage Still Needed On: ${model.gapDays.join(', ')}`,
  ].join('\n');
}

// ============================================================================
// 6. WAVE 4 ITEM 6: JAN 1, 2027 ADVANCEMENT GRANDFATHERING & GTSS REFEREE
//    (Strictly non-Merit-Badge-Counselor tracking — unit rank & policy rulings)
// ============================================================================

export type Policy2027RefereeScenarioId =
  | 'rank-underway-before-jan1'
  | 'rank-started-after-jan1'
  | 'membership-zero-grace-jan1'
  | 'female-leader-overnight-vs-day'
  | 'escooter-ebike-prohibition'
  | 'short-term-camp-5yr-cert';

export interface Policy2027RefereeRuling {
  id: Policy2027RefereeScenarioId;
  shortTitle: string;
  verdictBadge: string;
  citation: string;
  rulingSummary: string;
  actionBullets: string[];
  shareableExplanation: string;
}

export const POLICY_2027_REFEREE_RULINGS: readonly Policy2027RefereeRuling[] = [
  {
    id: 'rank-underway-before-jan1',
    shortTitle: 'Rank Started Before Jan 1, 2027 (Underway)',
    verdictBadge: 'GRANDFATHERED ALLOWED ✓',
    citation: 'Guide to Advancement 4.0.0.1 & Jan 1, 2027 Effective Cutover Rule',
    rulingSummary:
      'Scouts who began working on a Scouts BSA rank prior to January 1, 2027 may continue to complete that rank under the prior requirements until they finish that rank (unless a specific national safety mandate states otherwise).',
    actionBullets: [
      'Confirm at least one requirement toward that specific rank was legitimately underway before Jan 1, 2027.',
      'Once that current rank is earned, the Scout uses the 2027 updated requirements when beginning the next rank.',
      'Never add extra local hurdles or re-test completed sign-offs (GTA 4.2.1.2).',
    ],
    shareableExplanation:
      'Quick 2027 Advancement Ruling (Guide to Advancement 4.0.0.1): Because work on this current Scouts BSA rank was already underway before January 1, 2027, the Scout is grandfathered to finish this current rank using the requirements in effect when they started. Once they complete this rank and begin the next rank, the updated 2027 requirements apply.',
  },
  {
    id: 'rank-started-after-jan1',
    shortTitle: 'New Rank Started On/After Jan 1, 2027',
    verdictBadge: 'USE 2027 REQUIREMENTS',
    citation: 'Guide to Advancement 4.0.0.1 & 7.0.4.3 (Effective Jan 1, 2027)',
    rulingSummary:
      'Any Scouts BSA rank or program award first started on or after January 1, 2027 must use the updated January 1, 2027 official requirements.',
    actionBullets: [
      'Verify Scoutbook Plus / handbook print edition reflects the Jan 1, 2027 requirement text.',
      'Review updated requirement wording during Scoutmaster / ASM conferences so youth leaders teach the current standard.',
    ],
    shareableExplanation:
      'Quick 2027 Advancement Ruling (Guide to Advancement 4.0.0.1): Any new rank or award started on or after January 1, 2027 uses the updated 2027 requirements in Scoutbook Plus. Let us know if you need a printout of the updated 2027 rank checklist!',
  },
  {
    id: 'membership-zero-grace-jan1',
    shortTitle: 'Membership Grace Period Ended Dec 31, 2026',
    verdictBadge: 'ACTIVE REG REQUIRED JAN 1',
    citation: 'Scouting America 2027 Registration & Renewal Policy',
    rulingSummary:
      'Legacy 60-day post-expiration membership grace periods ended December 31, 2026. Active paid registration and current adult SAFEguarding / YPT are required starting January 1, 2027 for participation, advancement credit, and leadership coverage.',
    actionBullets: [
      'Confirm every adult driver/leader on overnight rosters shows Active (unexpired) in my.scouting.',
      'Confirm Arrow of Light youth have active paid registration prior to online Pack-to-Troop transfer.',
      'Prepare Key 3 for the transition toward the unit-managed common February 2028 renewal cycle.',
    ],
    shareableExplanation:
      'Quick 2027 Membership Heads-Up: Legacy 60-day post-expiration grace periods ended December 31, 2026. Starting January 1, 2027, active paid registration in my.scouting (and current adult SAFEguarding/YPT) is required for campouts, leadership coverage, and advancement sync.',
  },
  {
    id: 'female-leader-overnight-vs-day',
    shortTitle: 'Female 21+ Leader: Overnight vs. Daytime',
    verdictBadge: 'OVERNIGHT SPECIFIC (2027 GTSS)',
    citation: 'Early 2027 Guide to Safe Scouting — Leadership Requirements',
    rulingSummary:
      'Two-deep leadership (two registered unit leaders 21+ with current YPT; MBC-only registration excluded) applies to all Scouting activities. Under the Early 2027 GTSS update, the registered female 21+ leader requirement applies specifically to OVERNIGHT activities involving female youth rather than daytime-only activities.',
    actionBullets: [
      'Daytime-only activity with female youth: Two registered 21+ unit leaders required (female 21+ leader optional for daytime-only).',
      'Overnight campout with female youth: At least one of the registered 21+ unit leaders on-site must be female.',
      'Merit Badge Counselor-only (position code 42) registration never counts toward unit two-deep leadership.',
    ],
    shareableExplanation:
      'Quick Early-2027 GTSS Update: Two registered unit leaders 21+ (excluding MBC-only registration) are required for every Scouting activity. The registered female 21+ adult leader requirement now applies specifically to OVERNIGHT activities involving female youth rather than daytime-only events.',
  },
  {
    id: 'escooter-ebike-prohibition',
    shortTitle: 'E-Scooters & E-Bikes on Scouting Activities',
    verdictBadge: 'PROHIBITED ACTIVITY',
    citation: 'Early 2027 Guide to Safe Scouting — Unauthorized & Restricted Activities',
    rulingSummary:
      'Motorized e-scooters have been explicitly added alongside e-bikes on the Scouting America prohibited activities list for unit outings and camp roadways.',
    actionBullets: [
      'Include "No e-bikes or e-scooters" on summer camp and weekend packing lists.',
      'Traditional human-powered bicycles with properly fitted helmets remain authorized.',
    ],
    shareableExplanation:
      'Quick Early-2027 GTSS Packing Reminder: Motorized e-scooters are now prohibited alongside e-bikes at Scouting activities and summer camp. Traditional pedal bicycles with approved helmets remain great to bring!',
  },
  {
    id: 'short-term-camp-5yr-cert',
    shortTitle: 'Short-Term Camp Administrator Certificate',
    verdictBadge: '5-YEAR CERT CYCLE (JAN 2027)',
    citation: 'Early 2027 Guide to Safe Scouting & NCAP Short-Term Camp Standards',
    rulingSummary:
      'Starting January 2027, National Camping School Short-Term Camp Administrator (STCA) certification moves to a 5-year certificate validity cycle for district camporees, Klondike Derbies, and council short-term camps.',
    actionBullets: [
      'Verify an active STCA-certified Scouter is assigned during Frontier District Klondike Derby and Scout Quest planning.',
      'Record certificate expiration year on the District Event Pre-Flight checklist.',
    ],
    shareableExplanation:
      'Quick Jan 2027 District Camping Note: Short-Term Camp Administrator (STCA) certification moves to a 5-year certificate cycle starting January 2027 for district overnight events like Klondike and Camporees.',
  },
] as const;

export function getPolicy2027RefereeRuling(
  scenarioId: Policy2027RefereeScenarioId
): Policy2027RefereeRuling {
  return (
    POLICY_2027_REFEREE_RULINGS.find((r) => r.id === scenarioId) ||
    POLICY_2027_REFEREE_RULINGS[0]
  );
}
