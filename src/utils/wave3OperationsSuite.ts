import {
  ChecklistItem,
  DistrictActivityCard,
  FieldhouseState,
  TroopCollaborator,
  TroopEventCampaign,
  UnitContactEntry,
  Wave3AolPackBridgePlan,
  Wave3OperationsState,
} from '../types';
import { DEFAULT_COMMISSIONER_RECOGNITION, DEFAULT_FUNDRAISER_CALCULATOR } from './coachingAndSchedule';
import { resolveActiveProfile } from './v220DefaultsAndHelpers';
import { evaluateTwoLegCarpool, getActiveYearWindow, isContactInActiveWindow } from './v340Features';
import { resolveDistrictOpsV410 } from './v410DistrictSuite';
import { resolveFieldOpsV430 } from './v430CommandSuite';
import { DEFAULT_ROUNDTABLE_LOCATION } from './wave1OnboardingSuite';

// ============================================================================
// 0. WAVE 3 CLEAN-SLATE DEFAULTS & RESOLVER (ZERO FAKE NUMBERS)
// ============================================================================

export const MY_SIX_RT_ROLLCALL_MAP: ReadonlyArray<{
  unitId: string;
  rtCode: string;
  badgeLabel: string;
  unitName: string;
}> = [
  { unitId: 'pack-307', rtCode: 'P-307F', badgeLabel: 'Pack 307F', unitName: 'Pack 307' },
  { unitId: 'pack-333', rtCode: 'P-333F', badgeLabel: 'Pack 333F', unitName: 'Pack 333' },
  { unitId: 'pack-358', rtCode: 'P-358B', badgeLabel: 'Pack 358B', unitName: 'Pack 358' },
  { unitId: 'troop-358', rtCode: 'T-358B', badgeLabel: 'Troop 358B', unitName: 'Troop 358' },
  { unitId: 'pack-585', rtCode: 'P-585F', badgeLabel: 'Pack 585F', unitName: 'Pack 585' },
  { unitId: 'troop-585', rtCode: 'T-585F', badgeLabel: 'Troop 585F', unitName: 'Troop 585' },
];

export const MY_FOUR_PACK_BRIDGE_SPECS: ReadonlyArray<{
  unitId: string;
  badgeLabel: string;
  pairedTroopCode: string | null;
  suggestedTroopCodes: string[];
}> = [
  {
    unitId: 'pack-307',
    badgeLabel: 'Pack 307F',
    pairedTroopCode: 'T-307F',
    suggestedTroopCodes: ['T-307F', 'T-377F', 'T-358B', 'T-585F'],
  },
  {
    unitId: 'pack-333',
    badgeLabel: 'Pack 333F',
    pairedTroopCode: null,
    suggestedTroopCodes: ['T-377F', 'T-358B', 'T-585F', 'T-307F'],
  },
  {
    unitId: 'pack-358',
    badgeLabel: 'Pack 358B',
    pairedTroopCode: 'T-358B',
    suggestedTroopCodes: ['T-358B', 'T-377F', 'T-585F'],
  },
  {
    unitId: 'pack-585',
    badgeLabel: 'Pack 585F',
    pairedTroopCode: 'T-585F',
    suggestedTroopCodes: ['T-585F', 'T-377F', 'T-358B'],
  },
];

export function createEmptyAolPackBridgePlan(unitId: string): Wave3AolPackBridgePlan {
  const spec = MY_FOUR_PACK_BRIDGE_SPECS.find((p) => p.unitId === unitId);
  return {
    unitId,
    expectedAolCount: 0,
    troopVisitDate: '',
    crossoverCeremonyDate: '',
    targetTroopCodes: spec?.pairedTroopCode ? [spec.pairedTroopCode] : [],
    jan1ActiveTransferVerified: false,
    notes: '',
  };
}

export const DEFAULT_WAVE3_OPERATIONS: Wave3OperationsState = {
  aolBridgeByPack: {
    'pack-307': createEmptyAolPackBridgePlan('pack-307'),
    'pack-333': createEmptyAolPackBridgePlan('pack-333'),
    'pack-358': createEmptyAolPackBridgePlan('pack-358'),
    'pack-585': createEmptyAolPackBridgePlan('pack-585'),
  },
  gtssTentingSeparateAnd2YrVerified: false,
  gtssEscooterAndBuddyBriefed: false,
  gtssRequirePartC72Hr: false,
  awardArrowheadTenureMet: false,
  awardCommissionerKeyProjectNote: '',
};

export function resolveWave3Operations(
  stateOrRaw?: FieldhouseState | Wave3OperationsState | null
): Wave3OperationsState {
  const raw: Partial<Wave3OperationsState> =
    stateOrRaw && 'units' in stateOrRaw && 'contacts' in stateOrRaw
      ? stateOrRaw.wave3Operations || {}
      : ((stateOrRaw as Partial<Wave3OperationsState>) || {});

  const nextByPack: Record<string, Wave3AolPackBridgePlan> = {};
  for (const spec of MY_FOUR_PACK_BRIDGE_SPECS) {
    const cur = raw.aolBridgeByPack?.[spec.unitId];
    const base = createEmptyAolPackBridgePlan(spec.unitId);
    nextByPack[spec.unitId] = cur
      ? {
          unitId: spec.unitId,
          expectedAolCount: Math.max(0, Number(cur.expectedAolCount) || 0),
          troopVisitDate: (cur.troopVisitDate || '').trim(),
          crossoverCeremonyDate: (cur.crossoverCeremonyDate || '').trim(),
          targetTroopCodes: Array.isArray(cur.targetTroopCodes)
            ? Array.from(new Set(cur.targetTroopCodes.filter(Boolean)))
            : base.targetTroopCodes,
          jan1ActiveTransferVerified: Boolean(cur.jan1ActiveTransferVerified),
          notes: cur.notes || '',
        }
      : base;
  }

  return {
    aolBridgeByPack: nextByPack,
    gtssTentingSeparateAnd2YrVerified: Boolean(raw.gtssTentingSeparateAnd2YrVerified),
    gtssEscooterAndBuddyBriefed: Boolean(raw.gtssEscooterAndBuddyBriefed),
    gtssRequirePartC72Hr: Boolean(raw.gtssRequirePartC72Hr),
    awardArrowheadTenureMet: Boolean(raw.awardArrowheadTenureMet),
    awardCommissionerKeyProjectNote: raw.awardCommissionerKeyProjectNote || '',
  };
}

// ============================================================================
// 1. WAVE 3 ITEM 1: ROUNDTABLE ROLL-CALL -> 1-TAP MY.SCOUTING CONTACT BRIDGE
// ============================================================================

export interface RtMySixRollCallStatus {
  meetingDateIso: string;
  venue: string;
  presentMySix: Array<{
    unitId: string;
    rtCode: string;
    badgeLabel: string;
    alreadyLoggedForDate: boolean;
  }>;
  unloggedPresentUnitIds: string[];
  alreadyLoggedUnitIds: string[];
}

export function normalizeIsoDateOrToday(raw: string | undefined, fallbackToday?: string): string {
  const trimmed = (raw || '').trim();
  if (/^\d{4}-\d{2}-\d{2}$/.test(trimmed)) return trimmed;
  return fallbackToday || new Date().toISOString().slice(0, 10);
}

export function evaluateRtMySixRollCallStatus(
  state: FieldhouseState,
  todayIso?: string
): RtMySixRollCallStatus {
  const v410 = resolveDistrictOpsV410(state.districtOpsV410);
  const presentCodes = new Set(v410.rtPresentUnitCodes);
  const meetingDateIso = normalizeIsoDateOrToday(state.roundtable.nextMeetingDate, todayIso);
  const venue = (state.roundtable.location || '').trim() || DEFAULT_ROUNDTABLE_LOCATION;

  const alreadyLoggedUnitIds: string[] = [];
  const presentMySix: RtMySixRollCallStatus['presentMySix'] = [];

  for (const item of MY_SIX_RT_ROLLCALL_MAP) {
    const alreadyLogged = state.contacts.some(
      (c) =>
        c.unitId === item.unitId &&
        c.contactDate === meetingDateIso &&
        (c.contactFormat === 'District Event' ||
          /roundtable/i.test(c.strengthsObserved) ||
          /roundtable/i.test(c.collaborativeGoals))
    );
    if (alreadyLogged) alreadyLoggedUnitIds.push(item.unitId);
    if (presentCodes.has(item.rtCode)) {
      presentMySix.push({
        unitId: item.unitId,
        rtCode: item.rtCode,
        badgeLabel: item.badgeLabel,
        alreadyLoggedForDate: alreadyLogged,
      });
    }
  }

  return {
    meetingDateIso,
    venue,
    presentMySix,
    unloggedPresentUnitIds: presentMySix
      .filter((u) => !u.alreadyLoggedForDate)
      .map((u) => u.unitId),
    alreadyLoggedUnitIds,
  };
}

export function buildRtDistrictEventContactsFromRollCall(
  state: FieldhouseState,
  todayIso?: string
): { newEntries: UnitContactEntry[]; skippedAlreadyLoggedCount: number } {
  const status = evaluateRtMySixRollCallStatus(state, todayIso);
  const nowIso = new Date().toISOString();
  const breakout = (state.roundtable.workshopBreakoutTopic || '').trim();
  const theme = (state.roundtable.workshopMonthTheme || '').trim();

  const newEntries: UnitContactEntry[] = [];
  let skippedAlreadyLoggedCount = 0;

  for (const p of status.presentMySix) {
    if (p.alreadyLoggedForDate) {
      skippedAlreadyLoggedCount += 1;
      continue;
    }
    const unit = state.units.find((u) => u.id === p.unitId);
    const namedLeaders = (unit?.leaders || [])
      .map((l) => l.name.trim())
      .filter((n) => n.length > 0 && !/placeholder|tap edit|unassigned/i.test(n));
    const leadersSpokenWith =
      namedLeaders.slice(0, 2).join(', ') || `${p.badgeLabel} Roundtable Representative`;

    const topicTail = breakout
      ? ` Discussed "${breakout}"${theme ? ` (${theme})` : ''} takeaways.`
      : '';

    newEntries.push({
      id: `cnt-rt-${status.meetingDateIso}-${p.unitId}-${Date.now()}`,
      unitId: p.unitId,
      unitName: unit?.name || p.badgeLabel,
      contactDate: status.meetingDateIso,
      contactFormat: 'District Event',
      leadersSpokenWith,
      strengthsObserved: `Represented at Frontier District Roundtable (${status.venue}).${topicTail}`,
      collaborativeGoals:
        'Share Frontier District calendar updates and upcoming unit program priorities with Key 3.',
      followUpAction: '',
      followUpDueDate: '',
      followUpCompleted: false,
      syncedToMyScouting: false,
      createdAt: nowIso,
      updatedAt: nowIso,
    });
  }

  return { newEntries, skippedAlreadyLoggedCount };
}

// ============================================================================
// 2. WAVE 3 ITEM 2: SPRING AOL CROSSOVER & PAIRED-UNIT (358B & 585F) BRIDGING
// ============================================================================

export function buildAolBridgingCoordinationNote(state: FieldhouseState): string {
  const w3 = resolveWave3Operations(state);
  const profile = resolveActiveProfile(state.profileOverride);
  const rows = MY_FOUR_PACK_BRIDGE_SPECS.map((spec) => {
    const plan = w3.aolBridgeByPack[spec.unitId];
    const targets =
      plan.targetTroopCodes.length > 0 ? plan.targetTroopCodes.join(', ') : 'Receiving Troop TBD';
    const visitTxt = plan.troopVisitDate ? `Troop Visit ${plan.troopVisitDate}` : 'Troop Visit TBD';
    const crossTxt = plan.crossoverCeremonyDate
      ? `Crossover ${plan.crossoverCeremonyDate}`
      : 'Crossover Date TBD';
    const regTxt = plan.jan1ActiveTransferVerified
      ? 'Active Registration Transfer Ready ✓'
      : 'Verify Active Paid Registration before Transfer (Jan 1 zero-grace rule)';
    const extra = plan.notes.trim() ? ` — Note: ${plan.notes.trim()}` : '';
    return `• ${spec.badgeLabel}: ${plan.expectedAolCount} AOL Scout(s) -> ${targets} | ${visitTxt} | ${crossTxt} | ${regTxt}${extra}`;
  });

  const totalAols = MY_FOUR_PACK_BRIDGE_SPECS.reduce(
    (sum, s) => sum + (w3.aolBridgeByPack[s.unitId]?.expectedAolCount || 0),
    0
  );

  return [
    `FRONTIER DISTRICT AOL-TO-TROOP BRIDGING COORDINATION (AGGREGATE ONLY — ZERO YOUTH PII)`,
    `From: ${profile.name} (BSA ID: ${profile.bsaId}) — Unit Commissioner`,
    `Total Expected Bridging AOLs Across Assigned Packs: ${totalAols}`,
    ``,
    ...rows,
    ``,
    `2027 Reminder: With legacy 60-day registration grace periods ended Dec 31, 2026, please confirm active paid youth registration in my.scouting prior to online Troop transfer so every bridging Scout stays seamlessly covered.`,
  ].join('\n');
}

// ============================================================================
// 3. WAVE 3 ITEM 3: 1-PASTE HMC / FRONTIER EVENT & KLONDIKE STATION PARSER
// ============================================================================

export interface ParsedDistrictEventDraft {
  title: string;
  dateIso: string; // YYYY-MM-DD if detected, else ''
  dateLabel: string;
  venue: string;
  isFrontier: boolean;
  volunteerLeads: string;
  gearBins: string;
  patrolCount: number;
  checklistLabels: string[];
}

const MONTH_NAME_TO_NUM: Record<string, string> = {
  jan: '01',
  january: '01',
  feb: '02',
  february: '02',
  mar: '03',
  march: '03',
  apr: '04',
  april: '04',
  may: '05',
  jun: '06',
  june: '06',
  jul: '07',
  july: '07',
  aug: '08',
  august: '08',
  sep: '09',
  sept: '09',
  september: '09',
  oct: '10',
  october: '10',
  nov: '11',
  november: '11',
  dec: '12',
  december: '12',
};

export function extractDateFromEventText(raw: string): { dateIso: string; dateLabel: string } {
  const isoMatch = raw.match(/\b(202[6-9])-(\d{2})-(\d{2})\b/);
  if (isoMatch) {
    return { dateIso: isoMatch[0], dateLabel: isoMatch[0] };
  }
  const slashMatch = raw.match(/\b(0?[1-9]|1[0-2])\/(0?[1-9]|[12]\d|3[01])\/(202[6-9])\b/);
  if (slashMatch) {
    const mm = slashMatch[1].padStart(2, '0');
    const dd = slashMatch[2].padStart(2, '0');
    const yyyy = slashMatch[3];
    return { dateIso: `${yyyy}-${mm}-${dd}`, dateLabel: `${yyyy}-${mm}-${dd}` };
  }
  const monthTextMatch = raw.match(
    /\b(Jan(?:uary)?|Feb(?:ruary)?|Mar(?:ch)?|Apr(?:il)?|May|Jun(?:e)?|Jul(?:y)?|Aug(?:ust)?|Sep(?:t(?:ember)?)?|Oct(?:ober)?|Nov(?:ember)?|Dec(?:ember)?)\.?\s+(\d{1,2})(?:\s*[-–]\s*\d{1,2})?,?\s*(202[6-9])?\b/i
  );
  if (monthTextMatch) {
    const mKey = monthTextMatch[1].toLowerCase().replace('.', '');
    const mm = MONTH_NAME_TO_NUM[mKey] || '01';
    const dd = monthTextMatch[2].padStart(2, '0');
    const yyyy = monthTextMatch[3] || '2027';
    return {
      dateIso: `${yyyy}-${mm}-${dd}`,
      dateLabel: monthTextMatch[0].trim(),
    };
  }
  return { dateIso: '', dateLabel: 'Date TBD' };
}

export function parsePastedFrontierEventAnnouncement(rawText: string): ParsedDistrictEventDraft | null {
  const lines = (rawText || '')
    .split(/\r?\n/)
    .map((l) => l.trim())
    .filter((l) => l.length > 0);
  if (lines.length === 0) return null;

  let title = '';
  let venue = '';
  let volunteerLeads = '';
  let gearBins = '';
  let patrolCount = 0;
  const checklistLabels: string[] = [];

  for (const line of lines) {
    const titleKv = line.match(/^(?:event|title|subject|activity)\s*:\s*(.+)$/i);
    if (titleKv && !title) {
      title = titleKv[1].trim();
      continue;
    }
    const locKv = line.match(/^(?:location|venue|where|place|camp)\s*:\s*(.+)$/i);
    if (locKv && !venue) {
      venue = locKv[1].trim();
      continue;
    }
    const leadKv = line.match(/^(?:leads?|chair|staff|coordinator|contact)\s*:\s*(.+)$/i);
    if (leadKv && !volunteerLeads) {
      volunteerLeads = leadKv[1].trim();
      continue;
    }
    const gearKv = line.match(/^(?:gear|supplies|equipment|bins?)\s*:\s*(.+)$/i);
    if (gearKv && !gearBins) {
      gearBins = gearKv[1].trim();
      continue;
    }
    const patrolKv = line.match(/(\d{1,3})\s+patrols?\b/i);
    if (patrolKv && patrolCount === 0) {
      patrolCount = Math.max(0, parseInt(patrolKv[1], 10) || 0);
    }

    const bulletMatch = line.match(/^(?:[-*•✓☐]|\d+[.)]|station\s*#?\d+\s*[:\-])\s*(.+)$/i);
    if (bulletMatch) {
      const cleaned = bulletMatch[1].trim();
      if (cleaned.length >= 3) checklistLabels.push(cleaned);
      continue;
    }

    if (!title && !/^(date|when|time)\s*:/i.test(line)) {
      title = line.replace(/^\[.*?\]\s*/, '').slice(0, 96);
    }
  }

  const fullLower = rawText.toLowerCase();
  if (!venue) {
    if (fullLower.includes('hmsr') || fullLower.includes('hawk mountain scout reservation')) {
      venue = 'Hawk Mountain Scout Reservation (HMSR)';
    } else if (fullLower.includes('christ lutheran') || fullLower.includes('oley')) {
      venue = DEFAULT_ROUNDTABLE_LOCATION;
    } else if (fullLower.includes('fleetwood')) {
      venue = 'Fleetwood Park, Fleetwood, PA';
    }
  }

  const isCouncilOnly =
    /\bcouncil[-\s]*wide\b/i.test(rawText) && !/\bfrontier\b/i.test(rawText);
  const { dateIso, dateLabel } = extractDateFromEventText(rawText);

  return {
    title: title || 'Frontier District Event',
    dateIso,
    dateLabel,
    venue,
    isFrontier: !isCouncilOnly,
    volunteerLeads,
    gearBins,
    patrolCount,
    checklistLabels: checklistLabels.slice(0, 20),
  };
}

export function buildDistrictActivityCardFromParsedDraft(
  draft: ParsedDistrictEventDraft
): DistrictActivityCard {
  const now = Date.now();
  const checklist: ChecklistItem[] = draft.checklistLabels.map((lbl, idx) => ({
    id: `act-chk-${now}-${idx}`,
    label: lbl,
    completed: false,
  }));
  return {
    id: `act-w3-${now}`,
    title: draft.title.trim() || 'Frontier District Activity',
    dateLabel: draft.dateLabel || draft.dateIso || 'Date TBD',
    stage: 'Planning',
    isFrontier: draft.isFrontier,
    volunteerLeads: draft.volunteerLeads.trim(),
    gearBins: draft.gearBins.trim(),
    facilityNotes: draft.venue.trim(),
    patrolCount: Math.max(0, draft.patrolCount),
    retrospectiveNotes: '',
    checklist,
  };
}

// ============================================================================
// 4. WAVE 3 ITEM 4: COMMISSIONER AWARD OF EXCELLENCE & ARROWHEAD HONOR AUDIT
// ============================================================================

export interface CommissionerAwardRequirementRow {
  id: string;
  label: string;
  detail: string;
  met: boolean;
}

export interface CommissionerAwardAuditModel {
  windowLabel: string;
  unitsMeetingFivePlus: number;
  totalAssignedUnits: number;
  unitsWithActiveGoals: number;
  totalActiveWindowContacts: number;
  syncedContactsCount: number;
  syncRatePct: number;
  roundtablesAttended: number;
  excellenceRequirementsMet: number;
  excellenceRequirementsTotal: number;
  excellenceReady: boolean;
  arrowheadReady: boolean;
  rows: CommissionerAwardRequirementRow[];
}

export function evaluateCommissionerAwardAudit(
  state: FieldhouseState,
  todayIso?: string
): CommissionerAwardAuditModel {
  const rec = state.commissionerRecognition || DEFAULT_COMMISSIONER_RECOGNITION;
  const w3 = resolveWave3Operations(state);
  const win = getActiveYearWindow(state.contacts, Boolean(rec.useScoutingYear));
  const refDate = normalizeIsoDateOrToday(todayIso);

  const totalUnits = state.units.length || 6;
  let unitsMeetingFivePlus = 0;
  let unitsWithActiveGoals = 0;

  const activeContacts = state.contacts.filter((c) =>
    isContactInActiveWindow(c.contactDate, win)
  );

  for (const u of state.units) {
    const unitActiveCount = activeContacts.filter((c) => c.unitId === u.id).length;
    if (unitActiveCount >= (u.annualTargetContacts || 5)) {
      unitsMeetingFivePlus += 1;
    }
    const hasRecentGoalLog = activeContacts.some(
      (c) => c.unitId === u.id && c.collaborativeGoals.trim().length > 0
    );
    const hasUspPlan = Boolean(
      state.platformV400?.unitServicePlanGoals?.some(
        (g) => g.unitId === u.id && g.title.trim().length > 0
      )
    );
    const hasCheckinCount = (rec.unitServicePlanCheckins?.[u.id] || 0) > 0;
    if (hasRecentGoalLog || hasUspPlan || hasCheckinCount) {
      unitsWithActiveGoals += 1;
    }
  }

  const syncedContactsCount = activeContacts.filter((c) => c.syncedToMyScouting).length;
  const syncRatePct =
    activeContacts.length > 0
      ? Math.round((syncedContactsCount / activeContacts.length) * 100)
      : 0;

  const yptValid =
    Boolean(rec.yptExpirationDate?.trim()) && rec.yptExpirationDate.trim() >= refDate;
  const basicTrained = Boolean(rec.basicTrainingCompletedDate?.trim());
  const cedCurrent = Boolean(rec.continuingEdDate?.trim());
  const roundtablesAttended = Math.max(0, Number(rec.roundtablesAttendedThisYear) || 0);

  const rows: CommissionerAwardRequirementRow[] = [
    {
      id: 'ypt-basic',
      label: 'Current SAFEguarding / YPT & Unit Commissioner Basic Training',
      detail: `SAFEguarding exp: ${rec.yptExpirationDate || 'Not entered'} · Basic trained: ${rec.basicTrainingCompletedDate || 'Not entered'}`,
      met: yptValid && basicTrained,
    },
    {
      id: 'ced',
      label: 'Annual Commissioner Continuing Education (CED / College of Commissioner Science)',
      detail: rec.continuingEdDate
        ? `Completed ${rec.continuingEdDate}`
        : 'Enter CED / CCS date in Recognition settings',
      met: cedCurrent,
    },
    {
      id: 'five-plus',
      label: `5+ Logged Contacts Logged Across Assigned Units (${win.pillLabel})`,
      detail: `${unitsMeetingFivePlus}/${totalUnits} units at 5+ contacts (${activeContacts.length} total window logs)`,
      met: totalUnits > 0 && unitsMeetingFivePlus >= totalUnits,
    },
    {
      id: 'usp-goals',
      label: 'Collaborative Unit Service Plan / Unit Goals Captured per Unit',
      detail: `${unitsWithActiveGoals}/${totalUnits} units with active collaborative goals`,
      met: totalUnits > 0 && unitsWithActiveGoals >= totalUnits,
    },
    {
      id: 'myscouting-sync',
      label: 'Contacts Logged & Synced into my.scouting Commissioner Tools',
      detail:
        activeContacts.length === 0
          ? 'No contacts logged in active window yet'
          : `${syncedContactsCount}/${activeContacts.length} synced (${syncRatePct}%)`,
      met: activeContacts.length >= totalUnits && syncRatePct >= 80,
    },
    {
      id: 'roundtable-9',
      label: 'Regular District Roundtable / Commissioner Staff Attendance (Target 9+/yr)',
      detail: `${roundtablesAttended}/9 monthly sessions recorded`,
      met: roundtablesAttended >= 9,
    },
  ];

  const excellenceRequirementsMet = rows.filter((r) => r.met).length;
  const excellenceReady = excellenceRequirementsMet === rows.length;
  const arrowheadReady = yptValid && basicTrained && w3.awardArrowheadTenureMet && unitsWithActiveGoals >= Math.min(3, totalUnits);

  return {
    windowLabel: win.pillLabel,
    unitsMeetingFivePlus,
    totalAssignedUnits: totalUnits,
    unitsWithActiveGoals,
    totalActiveWindowContacts: activeContacts.length,
    syncedContactsCount,
    syncRatePct,
    roundtablesAttended,
    excellenceRequirementsMet,
    excellenceRequirementsTotal: rows.length,
    excellenceReady,
    arrowheadReady,
    rows,
  };
}

export function formatCommissionerAwardAuditSummary(
  state: FieldhouseState,
  todayIso?: string
): string {
  const audit = evaluateCommissionerAwardAudit(state, todayIso);
  const profile = resolveActiveProfile(state.profileOverride);
  const w3 = resolveWave3Operations(state);

  return [
    `COMMISSIONER AWARD OF EXCELLENCE & ARROWHEAD HONOR PROGRESS (${audit.windowLabel})`,
    `Commissioner: ${profile.name} (BSA ID: ${profile.bsaId}) — Frontier District, Hawk Mountain Council`,
    `District Commissioner: Andy Rimby | Frontier DE: Abby Wertman`,
    ``,
    `Overall Award of Excellence Readiness: ${audit.excellenceRequirementsMet}/${audit.excellenceRequirementsTotal} Milestones Met (${audit.excellenceReady ? 'ELIGIBLE ✓' : 'IN PROGRESS'})`,
    `Arrowhead Honor Readiness: ${audit.arrowheadReady ? 'ELIGIBLE ✓' : 'IN PROGRESS'} (1-Yr Tenure Met: ${w3.awardArrowheadTenureMet ? 'Yes' : 'Pending'})`,
    ``,
    ...audit.rows.map((r) => `${r.met ? '✓' : '☐'} ${r.label}\n   ${r.detail}`),
    ...(w3.awardCommissionerKeyProjectNote.trim()
      ? [``, `Key Project / Service Note: ${w3.awardCommissionerKeyProjectNote.trim()}`]
      : []),
  ].join('\n');
}

// ============================================================================
// 5. WAVE 3 ITEM 5: TROOP 377F FEB 8 TRUCK-TO-BAY RECONCILIATION & DISPATCH
// ============================================================================

export interface FundraiserBayReconciliationModel {
  masterGlazedDoz: number;
  assignedGlazedDoz: number;
  deltaGlazedDoz: number; // master - assigned (+ = unassigned on truck, - = bays exceed master)
  masterAssortedDoz: number;
  assignedAssortedDoz: number;
  deltaAssortedDoz: number;
  masterCoffeeBags: number;
  assignedCoffeeBags: number;
  deltaCoffeeBags: number;
  bayCount: number;
  sortedBayCount: number;
  loadedBayCount: number;
  hasAnyOrderData: boolean;
  isFullyBalanced: boolean;
  compactStatusBadge: string;
}

export function evaluateFundraiserBayReconciliation(
  state: FieldhouseState
): FundraiserBayReconciliationModel {
  const calc = state.fundraiserCalculator || DEFAULT_FUNDRAISER_CALCULATOR;
  const v430 = resolveFieldOpsV430(state.fieldOpsV430);
  const bays = v430.deliveryDayBays || [];

  const masterGlazedDoz = Math.max(0, Number(calc.originalGlazedDozens) || 0);
  const masterAssortedDoz = Math.max(0, Number(calc.specialtyAssortedDozens) || 0);
  const masterCoffeeBags = Math.max(0, Number(calc.givingBeanBags) || 0);

  const assignedGlazedDoz = bays.reduce(
    (s, b) => s + Math.max(0, Number(b.glazedDozensOrdered) || 0),
    0
  );
  const assignedAssortedDoz = bays.reduce(
    (s, b) => s + Math.max(0, Number(b.assortedDozensOrdered) || 0),
    0
  );
  const assignedCoffeeBags = bays.reduce(
    (s, b) => s + Math.max(0, Number(b.coffeeBagsOrdered) || 0),
    0
  );

  const deltaGlazedDoz = masterGlazedDoz - assignedGlazedDoz;
  const deltaAssortedDoz = masterAssortedDoz - assignedAssortedDoz;
  const deltaCoffeeBags = masterCoffeeBags - assignedCoffeeBags;

  const hasAnyOrderData =
    masterGlazedDoz + masterAssortedDoz + masterCoffeeBags > 0 || bays.length > 0;
  const isFullyBalanced =
    hasAnyOrderData &&
    deltaGlazedDoz === 0 &&
    deltaAssortedDoz === 0 &&
    deltaCoffeeBags === 0;

  const totalAbsDelta =
    Math.abs(deltaGlazedDoz) + Math.abs(deltaAssortedDoz) + Math.abs(deltaCoffeeBags);

  const compactStatusBadge = !hasAnyOrderData
    ? 'Awaiting Feb 8 Counts'
    : isFullyBalanced
      ? 'Truck = Bays Balanced ✓'
      : `Variance: ${totalAbsDelta} item(s)`;

  return {
    masterGlazedDoz,
    assignedGlazedDoz,
    deltaGlazedDoz,
    masterAssortedDoz,
    assignedAssortedDoz,
    deltaAssortedDoz,
    masterCoffeeBags,
    assignedCoffeeBags,
    deltaCoffeeBags,
    bayCount: bays.length,
    sortedBayCount: bays.filter((b) => b.sortedReady).length,
    loadedBayCount: bays.filter((b) => b.pickedUpComplete).length,
    hasAnyOrderData,
    isFullyBalanced,
    compactStatusBadge,
  };
}

export function buildTroop377CollaboratorDispatchText(
  state: FieldhouseState,
  collaborator: TroopCollaborator | 'All'
): string {
  const v430 = resolveFieldOpsV430(state.fieldOpsV430);
  const recon = evaluateFundraiserBayReconciliation(state);

  const activeCampaigns = state.troopCampaigns.filter(
    (c: TroopEventCampaign) =>
      c.status === 'Active' &&
      (collaborator === 'All' || c.collaborators.includes(collaborator))
  );

  const matchingBays = (v430.deliveryDayBays || []).filter(
    (b) =>
      collaborator === 'All' ||
      b.leadAdult.toLowerCase().includes(collaborator.split(' ')[0].toLowerCase())
  );

  const lines: string[] = [
    `TROOP 377F SPECIAL EVENTS & FEB 8 DISPATCH — ${collaborator === 'All' ? 'ALL LEADS' : collaborator.toUpperCase()}`,
    `Truck-to-Bay Reconciliation: ${recon.compactStatusBadge} (Glazed ${recon.assignedGlazedDoz}/${recon.masterGlazedDoz} doz · Assorted ${recon.assignedAssortedDoz}/${recon.masterAssortedDoz} doz · Coffee ${recon.assignedCoffeeBags}/${recon.masterCoffeeBags} bags)`,
  ];

  if (activeCampaigns.length > 0) {
    lines.push('', 'ACTIVE CAMPAIGN CHECKLISTS:');
    for (const camp of activeCampaigns) {
      lines.push(`• ${camp.title} (${camp.keyDateLabel || 'Active'})`);
      const openTasks = camp.checklist.filter(
        (t) =>
          !t.completed &&
          (collaborator === 'All' ||
            !t.assignee ||
            t.assignee.toLowerCase().includes(collaborator.split(' ')[0].toLowerCase()))
      );
      if (openTasks.length === 0) {
        lines.push('  ✓ All checklist items marked complete');
      } else {
        for (const t of openTasks.slice(0, 8)) {
          lines.push(`  ☐ ${t.label}${t.dueDate ? ` (Due ${t.dueDate})` : ''}`);
        }
      }
    }
  }

  if (matchingBays.length > 0) {
    lines.push('', 'ASSIGNED FEB 8 PICKUP BAYS (ADULT / PATROL LABELS ONLY — ZERO YOUTH PII):');
    for (const b of matchingBays) {
      const st = b.pickedUpComplete ? 'LOADED ✓' : b.sortedReady ? 'SORTED' : 'STAGING';
      lines.push(
        `• ${b.bayLabel} (Lead: ${b.leadAdult || 'TBD'}) [${st}] — ${b.glazedDozensOrdered} Glazed / ${b.assortedDozensOrdered} Assorted / ${b.coffeeBagsOrdered} Coffee`
      );
    }
  }

  if (activeCampaigns.length === 0 && matchingBays.length === 0) {
    lines.push('', 'No open tasks or pickup bays currently assigned.');
  }

  return lines.join('\n');
}

// ============================================================================
// 6. WAVE 3 ITEM 6: TROOP 377F EARLY-2027 GTSS PRE-DEPARTURE VERDICT GATE
// ============================================================================

export interface GtssDepartureGateCheck {
  id: string;
  label: string;
  detail: string;
  passed: boolean;
}

export interface GtssDepartureVerdictModel {
  outingName: string;
  isOvernight: boolean;
  readyToDepart: boolean;
  passedCount: number;
  totalChecks: number;
  openBlockersCount: number;
  statusHeadline: string;
  checks: GtssDepartureGateCheck[];
}

export function evaluateTroop377GtssDepartureVerdict(
  state: FieldhouseState
): GtssDepartureVerdictModel {
  const calc = state.outingCalculator;
  const hmsr = state.hmsrCamp;
  const w3 = resolveWave3Operations(state);
  const twoLeg = evaluateTwoLegCarpool(calc);

  const outboundOk =
    twoLeg.outbound.seatbelts >= twoLeg.totalPassengers && !twoLeg.outbound.oneOnOneRisk;
  const returnOk =
    twoLeg.returnLeg.seatbelts >= twoLeg.totalPassengers && !twoLeg.returnLeg.oneOnOneRisk;

  const youthTarget = Math.max(calc.youthCount || 0, hmsr.youthAttendingCount || 0);
  const youthPartsABOk =
    youthTarget === 0 || hmsr.youthPartsABCount >= youthTarget;
  const partCOk =
    !w3.gtssRequirePartC72Hr ||
    (youthTarget === 0 || hmsr.youthPartCPhysicalCount >= youthTarget);
  const medicalPassed = youthPartsABOk && partCOk;

  const checks: GtssDepartureGateCheck[] = [
    {
      id: 'two-deep-21',
      label: 'Two-Deep Registered Unit Leadership (21+ w/ Current SAFEguarding)',
      detail: `${calc.registered21PlusLeaders} registered 21+ leader(s) assigned (MBC-only registration excluded per Early-2027 GTSS)`,
      passed: twoLeg.hasTwoDeep21Plus,
    },
    {
      id: 'female-overnight',
      label: 'Early-2027 Female Adult 21+ Overnight Rule',
      detail: !calc.femaleYouthAttending
        ? 'No female youth registered on this roster'
        : !calc.isOvernight
          ? 'Daytime-only activity — female 21+ leader not required under Early-2027 GTSS update'
          : `${calc.registeredFemale21PlusLeaders} registered female 21+ leader(s) on overnight roster`,
      passed: twoLeg.femaleLeaderSatisfied,
    },
    {
      id: 'carpool-both-legs',
      label: 'Outbound & Return Seatbelts + Zero 1-on-1 Vehicle Conflicts',
      detail: `Outbound ${twoLeg.outbound.seatbelts}/${twoLeg.totalPassengers} belts · Return ${twoLeg.returnLeg.seatbelts}/${twoLeg.totalPassengers} belts`,
      passed: twoLeg.totalPassengers > 0 && outboundOk && returnOk,
    },
    {
      id: 'tenting-2yr',
      label: 'Separate Adult/Youth Tenting & <=2-Year Youth Age-Gap Tenting',
      detail: calc.isOvernight
        ? w3.gtssTentingSeparateAnd2YrVerified
          ? 'Verified: Adults tent separately (incl. parents) & youth paired same-gender within 2-yr span'
          : 'Tap to confirm separate adult tenting & <=2-yr youth tenting plan'
        : 'Daytime-only trip (no overnight tenting)',
      passed: !calc.isOvernight || w3.gtssTentingSeparateAnd2YrVerified,
    },
    {
      id: 'escooter-buddy',
      label: '2027 E-Bike / E-Scooter Prohibition & Buddy / Truddy Safety Brief',
      detail: w3.gtssEscooterAndBuddyBriefed
        ? 'Verified: No e-bikes/e-scooters & same-gender buddy (or mixed-gender truddy of 3) briefed'
        : 'Tap to confirm 2027 prohibited e-scooter/e-bike & buddy/truddy briefing',
      passed: w3.gtssEscooterAndBuddyBriefed,
    },
    {
      id: 'ahmr-medical',
      label: w3.gtssRequirePartC72Hr
        ? 'AHMR Medical Forms Parts A, B & Part C (>72-Hr Camp Physical)'
        : 'AHMR Medical Forms Parts A & B Verified (Counts Only — Zero PII)',
      detail:
        youthTarget === 0
          ? 'Enter youth count in Outing / HMSR tracker to verify medical form coverage'
          : `Parts A&B: ${hmsr.youthPartsABCount}/${youthTarget} Scouts${w3.gtssRequirePartC72Hr ? ` · Part C: ${hmsr.youthPartCPhysicalCount}/${youthTarget}` : ''}`,
      passed: youthTarget > 0 && medicalPassed,
    },
  ];

  const passedCount = checks.filter((c) => c.passed).length;
  const openBlockersCount = checks.length - passedCount;
  const readyToDepart = openBlockersCount === 0;

  return {
    outingName: (calc.outingName || '').trim() || 'Troop 377F Outing',
    isOvernight: calc.isOvernight,
    readyToDepart,
    passedCount,
    totalChecks: checks.length,
    openBlockersCount,
    statusHeadline: readyToDepart
      ? 'GO FOR DEPARTURE ✓'
      : `HOLD — ${openBlockersCount} Gate Check(s) Open`,
    checks,
  };
}

export function buildTroop377DepartureBriefText(state: FieldhouseState): string {
  const verdict = evaluateTroop377GtssDepartureVerdict(state);
  const safety = state.fieldSafety;

  return [
    `TROOP 377F EARLY-2027 GTSS PRE-DEPARTURE BRIEF — ${verdict.outingName.toUpperCase()}`,
    `Mode: ${verdict.isOvernight ? 'Overnight Expedition' : 'Daytime Activity'} | Status: ${verdict.statusHeadline} (${verdict.passedCount}/${verdict.totalChecks})`,
    ``,
    ...verdict.checks.map((c) => `${c.passed ? '✓' : '☐'} ${c.label}\n   ${c.detail}`),
    ...(safety?.nearestMedicalFacility
      ? [``, `Emergency / Nearest Medical: ${safety.nearestMedicalFacility}`]
      : []),
  ].join('\n');
}
