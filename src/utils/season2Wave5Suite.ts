import {
  FieldhouseState,
  CommandMissionModeId,
  PinnedMissionPriorityItem,
  Season2Wave5OperationsState,
  TabId,
} from '../types';
import {
  countEnteredUnitMetrics,
  formatCompactUnitMetricsSummary,
} from './officialUnitMetrics';
import {
  CUB_AND_AOL_2027_POLICY_RULINGS,
  resolveSeason2Wave3Operations,
} from './season2Wave3Suite';
import {
  resolveSeason2Wave4Operations,
  WINTER_CAMPING_2027_POLICY_RULINGS,
} from './season2Wave4Suite';
import { GOVERNANCE_CAMP_ADULT_DIGITAL_2027_RULINGS } from './season2Waves6To9Suite';
import {
  PATROL_CUB_RT_FUNDRAISING_2027_RULINGS,
  RT_12_MONTH_BREAKOUT_LESSON_LIBRARY,
} from './season2Waves11To14Suite';
import { resolveActiveProfile } from './v220DefaultsAndHelpers';
import { DEFAULT_ROUNDTABLE_LOCATION } from './wave1OnboardingSuite';
import { MY_SIX_PORTFOLIO_SPECS } from './wave5FieldSuite';
import { FRONTIER_44_UNIT_CODES } from './wave9FieldSuite';

// ============================================================================
// 0. CLEAN-SLATE DEFAULTS & RESOLVER (ZERO FAKE NUMBERS, ZERO YOUTH PII)
// ============================================================================

export const MISSION_MODES: readonly {
  id: CommandMissionModeId;
  label: string;
  shortLabel: string;
  targetTab: TabId;
  description: string;
}[] = [
  {
    id: 'auto',
    label: 'Auto Smart Focus',
    shortLabel: 'Auto Focus',
    targetTab: 'units',
    description: 'Surfaces your highest-priority 14-day Scouting action automatically.',
  },
  {
    id: 'unit-visit',
    label: 'Unit Visit Night',
    shortLabel: 'Unit Visit',
    targetTab: 'units',
    description: 'Quick-jumps to unit contact logging, live visit scratchpad & coaching prompts.',
  },
  {
    id: 'oley-rt',
    label: 'Oley Roundtable Night',
    shortLabel: 'Oley RT',
    targetTab: 'roundtable',
    description: '6:15 PM DC Huddle, 7:00 PM Frontier Roundtable roll call & breakout clinics.',
  },
  {
    id: 'district-field',
    label: 'Klondike / District Event',
    shortLabel: 'District Field',
    targetTab: 'roundtable',
    description: 'Sled 10-essentials, NWS windchill, FRS/GMRS radio relay & 100-pt station judge.',
  },
  {
    id: 'troop-377',
    label: 'Troop 377F Outing / Event',
    shortLabel: 'Troop 377F',
    targetTab: 'troop377',
    description: 'GTSS seatbelt/2-deep gate, campsite duty roster, HMSR camp & fundraisers.',
  },
] as const;

const VALID_MISSION_MODES = new Set<CommandMissionModeId>([
  'auto',
  'unit-visit',
  'oley-rt',
  'district-field',
  'troop-377',
]);

export function createDefaultSeason2Wave5Operations(): Season2Wave5OperationsState {
  return {
    activeMissionMode: 'auto',
    commandCenterExpanded: false,
    pinnedPriorities: [],
    dismissedAutoPriorityIds: [],
    coachingFocusUnitId: 'pack-307',
  };
}

export function resolveSeason2Wave5Operations(
  state: FieldhouseState
): Season2Wave5OperationsState {
  const base = createDefaultSeason2Wave5Operations();
  const raw = state.season2Wave5Operations;
  if (!raw) return base;

  const validUnitIds = new Set(MY_SIX_PORTFOLIO_SPECS.map((s) => s.unitId));
  const mode: CommandMissionModeId = VALID_MISSION_MODES.has(raw.activeMissionMode)
    ? raw.activeMissionMode
    : 'auto';

  const pinned: PinnedMissionPriorityItem[] = Array.isArray(raw.pinnedPriorities)
    ? raw.pinnedPriorities
        .filter((item) => item && typeof item.title === 'string' && item.title.trim().length > 0)
        .map((item, idx) => ({
          id: item.id || `pin-${idx}`,
          title: item.title.trim(),
          roleScope:
            item.roleScope === 'roundtable' || item.roleScope === 'troop377'
              ? item.roleScope
              : 'units',
          dueDate: (item.dueDate || '').trim(),
          completed: Boolean(item.completed),
          updatedAt: item.updatedAt || '',
        }))
    : [];

  const dismissed = Array.isArray(raw.dismissedAutoPriorityIds)
    ? Array.from(
        new Set(
          raw.dismissedAutoPriorityIds
            .map((x) => String(x || '').trim())
            .filter(Boolean)
        )
      ).slice(-200)
    : [];

  return {
    activeMissionMode: mode,
    commandCenterExpanded: Boolean(raw.commandCenterExpanded),
    pinnedPriorities: pinned,
    dismissedAutoPriorityIds: dismissed,
    coachingFocusUnitId: validUnitIds.has(raw.coachingFocusUnitId)
      ? raw.coachingFocusUnitId
      : 'pack-307',
  };
}

// ============================================================================
// DATE HELPERS (PURE ISO YYYY-MM-DD — DETERMINISTIC & TIMEZONE-SAFE)
// ============================================================================

function parseIsoDayMs(isoDate: string): number | null {
  const trimmed = (isoDate || '').trim().slice(0, 10);
  if (!/^\d{4}-\d{2}-\d{2}$/.test(trimmed)) return null;
  const [y, m, d] = trimmed.split('-').map(Number);
  const utc = Date.UTC(y, m - 1, d);
  return Number.isFinite(utc) ? utc : null;
}

export function diffDaysBetweenIso(fromIso: string, toIso: string): number | null {
  const a = parseIsoDayMs(fromIso);
  const b = parseIsoDayMs(toIso);
  if (a === null || b === null) return null;
  return Math.round((b - a) / 86_400_000);
}

function getLatestUnitContactDate(
  state: FieldhouseState,
  unitId: string,
  pairedGroup?: string
): string | null {
  let latest: string | null = null;
  for (const c of state.contacts) {
    const matchesUnit =
      c.unitId === unitId ||
      (pairedGroup === '358' && c.unitId === 'paired-358') ||
      (pairedGroup === '585' && c.unitId === 'paired-585');
    if (!matchesUnit) continue;
    const d = (c.contactDate || '').trim().slice(0, 10);
    if (/^\d{4}-\d{2}-\d{2}$/.test(d)) {
      if (!latest || d > latest) latest = d;
    }
  }
  return latest;
}

// ============================================================================
// 1. CROSS-ROLE 14-DAY PRIORITY INBOX & TONIGHT'S MISSION RESOLVER
// ============================================================================

export interface CrossRolePriorityInboxItem {
  id: string;
  sourceKind: 'pinned' | 'unit-visit' | 'follow-up' | 'my-scouting' | 'milestone' | 'troop-377';
  roleScope: 'units' | 'roundtable' | 'troop377' | 'policy2027';
  roleBadge: string;
  title: string;
  subtitle: string;
  urgencyRank: number; // Lower = more urgent (0 = overdue/pinned, 1 = due <=3d / 35+d, 2 = 14d / 25+d)
  dueBadge: string;
  targetTab: TabId;
  targetUnitId?: string;
  isPinnedCustom?: boolean;
  completed?: boolean;
}

export interface CrossRolePriorityInboxEvaluation {
  activeMissionMode: CommandMissionModeId;
  effectiveMissionMode: Exclude<CommandMissionModeId, 'auto'>;
  effectiveMissionHeadline: string;
  items: CrossRolePriorityInboxItem[];
  urgentCount: number;
  unsyncedContactsCount: number;
  overdueUnitsCount: number;
}

export function evaluateCrossRolePriorityInbox(
  state: FieldhouseState,
  todayIso: string = new Date().toISOString().slice(0, 10)
): CrossRolePriorityInboxEvaluation {
  const s2w5 = resolveSeason2Wave5Operations(state);
  const dismissedSet = new Set(s2w5.dismissedAutoPriorityIds);
  const items: CrossRolePriorityInboxItem[] = [];

  // A. Custom Pinned Priorities (open ones first)
  for (const pin of s2w5.pinnedPriorities) {
    if (pin.completed) continue;
    const daysUntil = pin.dueDate ? diffDaysBetweenIso(todayIso, pin.dueDate) : null;
    const dueBadge =
      daysUntil === null
        ? 'Pinned'
        : daysUntil < 0
          ? `${Math.abs(daysUntil)}d overdue`
          : daysUntil === 0
            ? 'Today'
            : `In ${daysUntil}d`;
    items.push({
      id: pin.id,
      sourceKind: 'pinned',
      roleScope: pin.roleScope,
      roleBadge:
        pin.roleScope === 'roundtable'
          ? 'Frontier RT'
          : pin.roleScope === 'troop377'
            ? 'Troop 377F'
            : 'My 6 Units',
      title: pin.title,
      subtitle: pin.dueDate ? `Pinned mission target (${pin.dueDate})` : 'Pinned mission priority',
      urgencyRank: 0,
      dueBadge,
      targetTab: pin.roleScope,
      isPinnedCustom: true,
      completed: false,
    });
  }

  // B. Unsynced my.scouting Contact Logs
  const unsyncedContacts = state.contacts.filter((c) => !c.syncedToMyScouting);
  if (unsyncedContacts.length > 0 && !dismissedSet.has('auto-unsynced-myscouting')) {
    items.push({
      id: 'auto-unsynced-myscouting',
      sourceKind: 'my-scouting',
      roleScope: 'units',
      roleBadge: 'my.scouting',
      title: `${unsyncedContacts.length} contact log${unsyncedContacts.length === 1 ? '' : 's'} ready to paste into Commissioner Tools`,
      subtitle: 'Open 1-Tap Commissioner Tools Queue to copy & mark synced',
      urgencyRank: 1,
      dueBadge: 'Queue Ready',
      targetTab: 'units',
    });
  }

  // C. Unit Commissioner 25+ / 35+ Day Visit Gaps (only when unit has active data/contacts so clean-slate stays zero-noise!)
  let overdueUnitsCount = 0;
  for (const spec of MY_SIX_PORTFOLIO_SPECS) {
    const unit = state.units.find((u) => u.id === spec.unitId);
    if (!unit) continue;
    const latestDate = getLatestUnitContactDate(state, unit.id, unit.pairedGroup);
    const hasConfiguredData =
      latestDate !== null ||
      countEnteredUnitMetrics(unit.unitMetrics) > 0 ||
      unit.leaders.some((l) => l.name.trim().length > 0) ||
      unit.meetingNight.trim().length > 0;

    if (!hasConfiguredData) continue;

    const daysSince = latestDate ? diffDaysBetweenIso(latestDate, todayIso) : null;
    if (daysSince === null || daysSince >= 25) {
      overdueUnitsCount += 1;
      const autoId = `auto-visit-${unit.id}`;
      if (!dismissedSet.has(autoId)) {
        const isRed = daysSince === null || daysSince >= 35;
        items.push({
          id: autoId,
          sourceKind: 'unit-visit',
          roleScope: 'units',
          roleBadge: spec.badgeLabel,
          title:
            daysSince === null
              ? `${spec.badgeLabel}: First Commissioner contact log due`
              : `${spec.badgeLabel}: ${daysSince} days since last logged contact`,
          subtitle: unit.meetingNight
            ? `Meets ${unit.meetingNight}${unit.meetingLocation ? ` • ${unit.meetingLocation}` : ''}`
            : 'Friendly unit check-in or meeting visit recommended',
          urgencyRank: isRed ? 1 : 2,
          dueBadge: daysSince === null ? 'First Log' : `${daysSince}d gap`,
          targetTab: 'units',
          targetUnitId: unit.id,
        });
      }
    }
  }

  // D. Open Contact Follow-Up Actions due within 14 days (or overdue)
  for (const c of state.contacts) {
    if (c.followUpCompleted || !c.followUpAction.trim()) continue;
    const daysUntil = c.followUpDueDate
      ? diffDaysBetweenIso(todayIso, c.followUpDueDate)
      : null;
    if (daysUntil !== null && daysUntil > 14) continue;
    const autoId = `auto-followup-${c.id}`;
    if (dismissedSet.has(autoId)) continue;
    const targetUid = c.unitId.startsWith('paired-358')
      ? 'pack-358'
      : c.unitId.startsWith('paired-585')
        ? 'pack-585'
        : c.unitId;
    items.push({
      id: autoId,
      sourceKind: 'follow-up',
      roleScope: 'units',
      roleBadge: c.unitName || 'Unit Follow-Up',
      title: c.followUpAction.trim(),
      subtitle: `From ${c.contactDate} ${c.contactFormat}`,
      urgencyRank: daysUntil !== null && daysUntil <= 0 ? 0 : 1,
      dueBadge:
        daysUntil === null
          ? 'Open'
          : daysUntil < 0
            ? `${Math.abs(daysUntil)}d overdue`
            : daysUntil === 0
              ? 'Due Today'
              : `Due in ${daysUntil}d`,
      targetTab: 'units',
      targetUnitId: targetUid,
    });
  }

  // E. Upcoming 14-Day Scouting Milestones (respects frontierOnlyFilter!)
  for (const ms of state.milestones) {
    if (state.frontierOnlyFilter && !ms.isFrontier) continue;
    const daysUntil = diffDaysBetweenIso(todayIso, ms.date);
    if (daysUntil === null || daysUntil < -1 || daysUntil > 14) continue;
    const autoId = `auto-ms-${ms.id}`;
    if (dismissedSet.has(autoId)) continue;
    const targetTab: TabId =
      ms.category === 'Troop 377'
        ? 'troop377'
        : ms.category === '2027 Policy'
          ? 'policy2027'
          : ms.category === 'Commissioner'
            ? 'units'
            : 'roundtable';
    items.push({
      id: autoId,
      sourceKind: 'milestone',
      roleScope:
        targetTab === 'troop377'
          ? 'troop377'
          : targetTab === 'policy2027'
            ? 'policy2027'
            : targetTab === 'units'
              ? 'units'
              : 'roundtable',
      roleBadge: ms.category,
      title: ms.title,
      subtitle: ms.location ? `${ms.date} • ${ms.location}` : ms.date,
      urgencyRank: daysUntil <= 2 ? 0 : 2,
      dueBadge:
        daysUntil < 0
          ? 'Yesterday'
          : daysUntil === 0
            ? 'Today'
            : daysUntil === 1
              ? 'Tomorrow'
              : `In ${daysUntil}d`,
      targetTab,
    });
  }

  // F. Troop 377F Open HMSR Deposit Milestones & Active Campaign Deadlines within 14 days
  for (const dep of state.hmsrCamp.depositMilestones) {
    if (dep.completed || !dep.dueDate) continue;
    const daysUntil = diffDaysBetweenIso(todayIso, dep.dueDate);
    if (daysUntil === null || daysUntil > 14) continue;
    const autoId = `auto-hmsr-${dep.id}`;
    if (dismissedSet.has(autoId)) continue;
    items.push({
      id: autoId,
      sourceKind: 'troop-377',
      roleScope: 'troop377',
      roleBadge: 'Troop 377F HMSR',
      title: dep.label,
      subtitle: `HMSR Summer Camp milestone (${dep.dueDate})`,
      urgencyRank: daysUntil <= 0 ? 0 : 1,
      dueBadge:
        daysUntil < 0
          ? `${Math.abs(daysUntil)}d overdue`
          : daysUntil === 0
            ? 'Due Today'
            : `In ${daysUntil}d`,
      targetTab: 'troop377',
    });
  }

  items.sort((a, b) => a.urgencyRank - b.urgencyRank || a.title.localeCompare(b.title));

  // Resolve effective mission mode when activeMissionMode === 'auto'
  let effectiveMissionMode: Exclude<CommandMissionModeId, 'auto'> = 'unit-visit';
  if (s2w5.activeMissionMode !== 'auto') {
    effectiveMissionMode = s2w5.activeMissionMode;
  } else {
    const rtDays = state.roundtable.nextMeetingDate
      ? diffDaysBetweenIso(todayIso, state.roundtable.nextMeetingDate)
      : null;
    if (rtDays !== null && rtDays >= 0 && rtDays <= 2) {
      effectiveMissionMode = 'oley-rt';
    } else if (
      resolveSeason2Wave4Operations(state).coldWeatherSafety.hasWeatherReading
    ) {
      effectiveMissionMode = 'district-field';
    } else if (items[0]?.roleScope === 'troop377') {
      effectiveMissionMode = 'troop-377';
    } else if (items[0]?.roleScope === 'roundtable') {
      effectiveMissionMode = 'oley-rt';
    } else {
      effectiveMissionMode = 'unit-visit';
    }
  }

  const urgentCount = items.filter((i) => i.urgencyRank <= 1).length;
  const effectiveMissionHeadline =
    items.length > 0
      ? items[0].title
      : 'Clean 14-day slate — log a unit visit, sync calendar, or pin tonight’s goal';

  return {
    activeMissionMode: s2w5.activeMissionMode,
    effectiveMissionMode,
    effectiveMissionHeadline,
    items,
    urgentCount,
    unsyncedContactsCount: unsyncedContacts.length,
    overdueUnitsCount,
  };
}

export function buildPriorityInboxGameplanText(
  state: FieldhouseState,
  todayIso: string = new Date().toISOString().slice(0, 10)
): string {
  const profile = resolveActiveProfile(state);
  const ev = evaluateCrossRolePriorityInbox(state, todayIso);
  const lines = [
    `FRONTIER FIELDHOUSE — 14-DAY CROSS-ROLE SCOUTING GAMEPLAN (${todayIso})`,
    `Scouter: ${profile.name} (${profile.district}, ${profile.council})`,
    `Urgent Priorities: ${ev.urgentCount} | Total 14-Day Items: ${ev.items.length} | Unsynced my.scouting Logs: ${ev.unsyncedContactsCount}`,
    '',
  ];
  if (ev.items.length === 0) {
    lines.push('• All 14-day unit, Frontier Roundtable, and Troop 377F queues are clear.');
  } else {
    for (const item of ev.items.slice(0, 15)) {
      lines.push(`• [${item.roleBadge} • ${item.dueBadge}] ${item.title}`);
      if (item.subtitle) {
        lines.push(`  - ${item.subtitle}`);
      }
    }
  }
  return lines.join('\n');
}

// ============================================================================
// 2. GLOBAL SUB-10MS OFFLINE SEARCH ACROSS ALL 4 ROLES & 44 FRONTIER UNITS
//    (Strictly excludes confidentialCoachingNote & commissionerPrivateNotes!)
// ============================================================================

export interface GlobalFieldhouseSearchResult {
  id: string;
  category:
    | 'My 6 Units'
    | 'Frontier 44 Units'
    | 'Frontier RT & Events'
    | 'Troop 377F'
    | '2027 Policy & GTSS';
  title: string;
  subtitle: string;
  badge: string;
  targetTab: TabId;
  targetUnitId?: string;
  score: number;
}

const PORTFOLIO_CODE_TO_UNIT_ID: Record<string, string> = {
  'P-307F': 'pack-307',
  'P-333F': 'pack-333',
  'P-358B': 'pack-358',
  'T-358B': 'troop-358',
  'P-585F': 'pack-585',
  'T-585F': 'troop-585',
};

export function searchFieldhouseGlobalIndex(
  state: FieldhouseState,
  rawQuery: string,
  limit: number = 24
): GlobalFieldhouseSearchResult[] {
  const q = (rawQuery || '').trim().toLowerCase();
  if (!q) return [];
  const tokens = q.split(/\s+/).filter(Boolean);

  const scoreHaystack = (title: string, body: string): number => {
    const tLow = title.toLowerCase();
    const bLow = body.toLowerCase();
    let score = 0;
    for (const tok of tokens) {
      const inTitle = tLow.includes(tok);
      const inBody = bLow.includes(tok);
      if (!inTitle && !inBody) return 0;
      if (tLow.startsWith(tok)) score += 12;
      else if (inTitle) score += 8;
      if (inBody) score += 3;
    }
    return score;
  };

  const results: GlobalFieldhouseSearchResult[] = [];

  // 1. My 6 Portfolio Units (strictly sanitized — NO confidentialCoachingNote!)
  for (const spec of MY_SIX_PORTFOLIO_SPECS) {
    const unit = state.units.find((u) => u.id === spec.unitId);
    if (!unit) continue;
    const leadersText = unit.leaders
      .filter((l) => l.name.trim().length > 0)
      .map((l) => `${l.role}: ${l.name}`)
      .join(', ');
    const metricsSummary = formatCompactUnitMetricsSummary(unit);
    const body = [
      unit.name,
      spec.badgeLabel,
      unit.charteredOrg,
      unit.meetingNight,
      unit.meetingLocation,
      unit.meetingAddress || '',
      leadersText,
      metricsSummary,
    ].join(' ');
    const sc = scoreHaystack(`${spec.badgeLabel} ${unit.name}`, body);
    if (sc > 0) {
      results.push({
        id: `search-unit-${unit.id}`,
        category: 'My 6 Units',
        title: `${spec.badgeLabel} — ${unit.charteredOrg || unit.name}`,
        subtitle:
          [unit.meetingNight, unit.meetingLocation, leadersText]
            .filter(Boolean)
            .join(' • ') || 'Tap to open dedicated Unit Commissioner workspace',
        badge: 'Portfolio Unit',
        targetTab: 'units',
        targetUnitId: unit.id,
        score: sc + 4,
      });
    }
  }

  // 2. Authoritative 44 Frontier District (05) Units
  const presentCodes = new Set(state.districtOpsV410?.rtPresentUnitCodes || []);
  for (const code of FRONTIER_44_UNIT_CODES) {
    const isPack = code.startsWith('P-');
    const numPart = code.slice(2);
    const expandedTitle = isPack
      ? `Frontier Pack ${numPart} (${code})`
      : `Frontier Troop ${numPart} (${code})`;
    const portfolioUid = PORTFOLIO_CODE_TO_UNIT_ID[code];
    const isTroop377 = code === 'T-377F';
    const body = `${code} ${expandedTitle} District 05 Hawk Mountain Council ${
      portfolioUid ? 'My 6 Units Commissioner Portfolio' : ''
    } ${isTroop377 ? 'Chad ASM Special Events Chair' : ''}`;
    const sc = scoreHaystack(expandedTitle, body);
    if (sc > 0) {
      results.push({
        id: `search-f44-${code}`,
        category: 'Frontier 44 Units',
        title: expandedTitle,
        subtitle: portfolioUid
          ? 'In your 6-Unit Commissioner Portfolio'
          : isTroop377
            ? 'Your Troop 377F ASM & Special Events Home Unit'
            : presentCodes.has(code)
              ? 'Frontier District 05 • Marked Present at Roundtable'
              : 'Frontier District 05 Authoritative Unit Roster',
        badge: code,
        targetTab: portfolioUid
          ? 'units'
          : isTroop377
            ? 'troop377'
            : 'roundtable',
        targetUnitId: portfolioUid,
        score: sc,
      });
    }
  }

  // 3. Frontier Roundtable, District Activities & Milestones (NO commissionerPrivateNotes!)
  const rt = state.roundtable;
  const rtBody = [
    rt.location || DEFAULT_ROUNDTABLE_LOCATION,
    rt.workshopMonthTheme,
    rt.workshopBreakoutTopic,
    rt.workshopTakeaways,
    'Andy Rimby Abby Wertman Oley Christ Lutheran 2nd Wednesday Roundtable',
  ].join(' ');
  const rtScore = scoreHaystack(
    `Frontier District Roundtable ${rt.workshopMonthTheme}`,
    rtBody
  );
  if (rtScore > 0) {
    results.push({
      id: 'search-rt-main',
      category: 'Frontier RT & Events',
      title: rt.workshopMonthTheme
        ? `Oley Roundtable: ${rt.workshopMonthTheme}`
        : 'Frontier District Roundtable (2nd Wednesday)',
      subtitle: `${rt.nextMeetingDate || '6:15 PM DC Huddle / 7:00 PM RT'} • ${
        rt.location || DEFAULT_ROUNDTABLE_LOCATION
      }`,
      badge: 'Roundtable',
      targetTab: 'roundtable',
      score: rtScore + 2,
    });
  }

  for (const act of state.districtActivities) {
    if (state.frontierOnlyFilter && !act.isFrontier) continue;
    const sc = scoreHaystack(
      act.title,
      `${act.dateLabel} ${act.stage} ${act.volunteerLeads} ${act.gearBins} ${act.facilityNotes}`
    );
    if (sc > 0) {
      results.push({
        id: `search-act-${act.id}`,
        category: 'Frontier RT & Events',
        title: act.title,
        subtitle: `${act.dateLabel || act.stage} • Leads: ${act.volunteerLeads || 'TBD'}`,
        badge: act.stage,
        targetTab: 'roundtable',
        score: sc + 2,
      });
    }
  }

  for (const ms of state.milestones) {
    if (state.frontierOnlyFilter && !ms.isFrontier) continue;
    const sc = scoreHaystack(ms.title, `${ms.date} ${ms.category} ${ms.location || ''}`);
    if (sc > 0) {
      results.push({
        id: `search-ms-${ms.id}`,
        category: 'Frontier RT & Events',
        title: ms.title,
        subtitle: `${ms.date}${ms.location ? ` • ${ms.location}` : ''}`,
        badge: ms.category,
        targetTab:
          ms.category === 'Troop 377'
            ? 'troop377'
            : ms.category === 'Commissioner'
              ? 'units'
              : ms.category === '2027 Policy'
                ? 'policy2027'
                : 'roundtable',
        score: sc,
      });
    }
  }

  // 4. Troop 377F Campaigns, HMSR Camp & Outings
  for (const camp of state.troopCampaigns) {
    const sc = scoreHaystack(
      camp.title,
      `${camp.keyDateLabel} ${camp.cutoffNote} ${camp.sortingAndDeliveryPlan} ${camp.collaborators.join(' ')}`
    );
    if (sc > 0) {
      results.push({
        id: `search-t377-camp-${camp.id}`,
        category: 'Troop 377F',
        title: camp.title,
        subtitle: `${camp.status} • ${camp.keyDateLabel || 'Troop 377F Special Event'}`,
        badge: `T-377F ${camp.status}`,
        targetTab: 'troop377',
        score: sc + 2,
      });
    }
  }

  const hmsrScore = scoreHaystack(
    `2027 HMSR Hawk Mountain Summer Camp ${state.hmsrCamp.campsiteName}`,
    `${state.hmsrCamp.campDatesLabel} ${state.hmsrCamp.meritBadgePrepNotes} Health Record Parts A B C Two-Deep`
  );
  if (hmsrScore > 0) {
    results.push({
      id: 'search-t377-hmsr',
      category: 'Troop 377F',
      title: 'Troop 377F — Hawk Mountain Scout Reservation (HMSR) Summer Camp',
      subtitle:
        [state.hmsrCamp.campDatesLabel, state.hmsrCamp.campsiteName]
          .filter(Boolean)
          .join(' • ') || 'Deposits, two-deep roster & AHMR Parts A/B/C counts',
      badge: 'HMSR Camp',
      targetTab: 'troop377',
      score: hmsrScore,
    });
  }

  // 5. 2027 Policy Reference Cards + Cub/AOL & Winter GTSS Referee Rulings
  for (const pol of state.policies) {
    const sc = scoreHaystack(
      pol.title,
      `${pol.category} ${pol.effectiveBadge} ${pol.summary} ${pol.bullets.join(' ')} ${pol.citation}`
    );
    if (sc > 0) {
      results.push({
        id: `search-pol-${pol.id}`,
        category: '2027 Policy & GTSS',
        title: pol.title,
        subtitle: `${pol.effectiveBadge} • ${pol.summary}`,
        badge: pol.category,
        targetTab: 'policy2027',
        score: sc + 3,
      });
    }
  }

  for (const cubRule of CUB_AND_AOL_2027_POLICY_RULINGS) {
    const sc = scoreHaystack(
      cubRule.shortTitle,
      `${cubRule.verdictBadge} ${cubRule.ruleSummary} ${cubRule.fieldCoachingTip} ${cubRule.citation}`
    );
    if (sc > 0) {
      results.push({
        id: `search-cub2027-${cubRule.id}`,
        category: '2027 Policy & GTSS',
        title: `${cubRule.shortTitle} — ${cubRule.verdictBadge}`,
        subtitle: cubRule.ruleSummary,
        badge: '2027 Cub/AOL',
        targetTab: 'policy2027',
        score: sc + 2,
      });
    }
  }

  for (const winRule of WINTER_CAMPING_2027_POLICY_RULINGS) {
    const sc = scoreHaystack(
      winRule.topicLabel,
      `${winRule.verdictBadge} ${winRule.coreRuleSummary} ${winRule.fieldChecklist.join(' ')} ${winRule.gtssCitation}`
    );
    if (sc > 0) {
      results.push({
        id: `search-win2027-${winRule.id}`,
        category: '2027 Policy & GTSS',
        title: `${winRule.topicLabel} — ${winRule.verdictBadge}`,
        subtitle: winRule.coreRuleSummary,
        badge: '2027 Winter GTSS',
        targetTab: 'policy2027',
        score: sc + 2,
      });
    }
  }

  for (const w69Rule of GOVERNANCE_CAMP_ADULT_DIGITAL_2027_RULINGS) {
    const sc = scoreHaystack(
      w69Rule.topicTitle,
      `${w69Rule.domainBadge} ${w69Rule.verdictBadge} ${w69Rule.ruleSummary} ${w69Rule.fieldChecklist.join(' ')} ${w69Rule.citation}`
    );
    if (sc > 0) {
      results.push({
        id: `search-w69-2027-${w69Rule.id}`,
        category: '2027 Policy & GTSS',
        title: `${w69Rule.topicTitle} — ${w69Rule.verdictBadge}`,
        subtitle: w69Rule.ruleSummary,
        badge: w69Rule.domainBadge,
        targetTab: 'policy2027',
        score: sc + 2,
      });
    }
  }

  for (const w1114Rule of PATROL_CUB_RT_FUNDRAISING_2027_RULINGS) {
    const sc = scoreHaystack(
      w1114Rule.topicTitle,
      `${w1114Rule.waveBadge} ${w1114Rule.domainBadge} ${w1114Rule.verdictBadge} ${w1114Rule.ruleSummary} ${w1114Rule.fieldChecklist.join(' ')} ${w1114Rule.citation}`
    );
    if (sc > 0) {
      results.push({
        id: `search-w1114-2027-${w1114Rule.id}`,
        category: '2027 Policy & GTSS',
        title: `${w1114Rule.topicTitle} — ${w1114Rule.verdictBadge}`,
        subtitle: w1114Rule.ruleSummary,
        badge: w1114Rule.waveBadge,
        targetTab: 'policy2027',
        score: sc + 2,
      });
    }
  }

  for (const lesson of RT_12_MONTH_BREAKOUT_LESSON_LIBRARY) {
    for (const [track, detail] of Object.entries(lesson.tracks)) {
      const sc = scoreHaystack(
        `${lesson.monthLabel} ${detail.title}`,
        `${track} ${lesson.coreTheme} ${detail.demoHook5Min} ${detail.tableExercise10Min} ${detail.takeHomeAction}`
      );
      if (sc > 0) {
        results.push({
          id: `search-rt-lib-${lesson.monthKey}-${track}`,
          category: 'Frontier RT & Events',
          title: `${detail.title} (${lesson.monthLabel.split('—')[0].trim()})`,
          subtitle: detail.tableExercise10Min,
          badge: `RT ${track}`,
          targetTab: 'roundtable',
          score: sc + 1,
        });
      }
    }
  }

  return results
    .sort((a, b) => b.score - a.score || a.title.localeCompare(b.title))
    .slice(0, Math.max(1, limit));
}

// ============================================================================
// 3. DETERMINISTIC SMART COACHING SUGGESTION ENGINE (COLLABORATIVE & SAFE)
//    (Zero fake numbers, zero Youth PII, zero confidentialCoachingNote leaks!)
// ============================================================================

export interface SmartUnitCoachingSuggestion {
  unitId: string;
  badgeLabel: string;
  programType: 'Pack' | 'Troop';
  signalBadge: string;
  urgencyLevel: 'high' | 'medium' | 'steady';
  observedFact: string;
  collaborativeQuestion: string;
  suggestedFollowUp: string;
}

export interface PortfolioSmartCoachingSummary {
  suggestions: SmartUnitCoachingSuggestion[];
  highPriorityCount: number;
  configuredUnitsCount: number;
  topHeadline: string;
}

function parseLeadingPctOrNumber(raw?: string): number | null {
  if (!raw) return null;
  const m = raw.trim().match(/-?\d+(\.\d+)?/);
  return m ? Number(m[0]) : null;
}

export function evaluateSmartCoachingSuggestions(
  state: FieldhouseState,
  todayIso: string = new Date().toISOString().slice(0, 10)
): PortfolioSmartCoachingSummary {
  const s2w3 = resolveSeason2Wave3Operations(state);
  const s2w4 = resolveSeason2Wave4Operations(state);
  const suggestions: SmartUnitCoachingSuggestion[] = [];
  let configuredUnitsCount = 0;

  for (const spec of MY_SIX_PORTFOLIO_SPECS) {
    const unit = state.units.find((u) => u.id === spec.unitId);
    const latestDate = getLatestUnitContactDate(
      state,
      spec.unitId,
      unit?.pairedGroup
    );
    const daysSince = latestDate ? diffDaysBetweenIso(latestDate, todayIso) : null;
    const enteredMetricsCount = countEnteredUnitMetrics(unit?.unitMetrics);
    const namedLeadersCount =
      unit?.leaders.filter((l) => l.name.trim().length > 0).length || 0;
    const isConfigured =
      latestDate !== null ||
      enteredMetricsCount > 0 ||
      namedLeadersCount > 0 ||
      Boolean(unit?.meetingNight.trim());

    if (isConfigured) configuredUnitsCount += 1;

    const openFollowUp = state.contacts.find(
      (c) =>
        (c.unitId === spec.unitId ||
          (unit?.pairedGroup === '358' && c.unitId === 'paired-358') ||
          (unit?.pairedGroup === '585' && c.unitId === 'paired-585')) &&
        !c.followUpCompleted &&
        c.followUpAction.trim().length > 0
    );

    const progPlan = s2w3.unitProgramCoachingByUnit[spec.unitId];
    const aolPlan = s2w3.packAolRetentionByPack[spec.unitId];
    const outPlan = s2w4.unitOutdoorReadinessByUnit[spec.unitId];
    const trainingPct = parseLeadingPctOrNumber(unit?.unitMetrics?.training);
    const retentionPct = parseLeadingPctOrNumber(unit?.unitMetrics?.retention);

    if (!isConfigured) {
      suggestions.push({
        unitId: spec.unitId,
        badgeLabel: spec.badgeLabel,
        programType: spec.program,
        signalBadge: 'Baseline Setup',
        urgencyLevel: 'steady',
        observedFact: 'No unit roster, metrics, or visit logs entered yet.',
        collaborativeQuestion:
          'When is a good meeting night to stop by, introduce myself, and hear the Key 3’s top priority for this season?',
        suggestedFollowUp: 'Capture Key-3 names, meeting night & official my.scouting metrics',
      });
    } else if (openFollowUp) {
      suggestions.push({
        unitId: spec.unitId,
        badgeLabel: spec.badgeLabel,
        programType: spec.program,
        signalBadge: 'Open Follow-Up',
        urgencyLevel: 'high',
        observedFact: `Open follow-up from ${openFollowUp.contactDate}: "${openFollowUp.followUpAction.trim()}"`,
        collaborativeQuestion:
          'How did that action item come together, and is there anything from Frontier District or council that would help close the loop?',
        suggestedFollowUp: 'Close out open follow-up & log progress to Commissioner Tools',
      });
    } else if (daysSince !== null && daysSince >= 25) {
      suggestions.push({
        unitId: spec.unitId,
        badgeLabel: spec.badgeLabel,
        programType: spec.program,
        signalBadge: `${daysSince}d Visit Gap`,
        urgencyLevel: daysSince >= 35 ? 'high' : 'medium',
        observedFact: `${daysSince} days since last logged contact (${latestDate}).`,
        collaborativeQuestion:
          'What recent youth win is the unit proudest of this month, and what upcoming event can I help support?',
        suggestedFollowUp: 'Log monthly unit check-in and paste to my.scouting',
      });
    } else if (
      spec.program === 'Pack' &&
      progPlan &&
      progPlan.balooOrIolsTrainedAdultsCount < 2 &&
      enteredMetricsCount > 0
    ) {
      suggestions.push({
        unitId: spec.unitId,
        badgeLabel: spec.badgeLabel,
        programType: spec.program,
        signalBadge: `BALOO Bench (${progPlan.balooOrIolsTrainedAdultsCount})`,
        urgencyLevel: 'medium',
        observedFact: `${progPlan.balooOrIolsTrainedAdultsCount} BALOO-trained adult recorded for Pack overnight backup.`,
        collaborativeQuestion:
          'Would one or two Den Leaders or parents like upcoming HMC BALOO training dates so Pack campouts always have two-deep BALOO backup?',
        suggestedFollowUp: 'Share next council BALOO dates with Committee Chair & Cubmaster',
      });
    } else if (
      spec.program === 'Pack' &&
      aolPlan &&
      aolPlan.undecidedFamiliesCount > 0
    ) {
      suggestions.push({
        unitId: spec.unitId,
        badgeLabel: spec.badgeLabel,
        programType: spec.program,
        signalBadge: `${aolPlan.undecidedFamiliesCount} AOL Undecided`,
        urgencyLevel: 'high',
        observedFact: `${aolPlan.undecidedFamiliesCount} Arrow of Light famil${
          aolPlan.undecidedFamiliesCount === 1 ? 'y is' : 'ies are'
        } still exploring Troop fit.`,
        collaborativeQuestion:
          'Would it help if we shared 2 nearby Frontier Troop open-house nights so every AOL family finds a meeting night that fits?',
        suggestedFollowUp: 'Connect AOL Den Leader with nearby Frontier Troop visit dates',
      });
    } else if (trainingPct !== null && trainingPct < 75) {
      suggestions.push({
        unitId: spec.unitId,
        badgeLabel: spec.badgeLabel,
        programType: spec.program,
        signalBadge: `Training ${unit?.unitMetrics?.training}`,
        urgencyLevel: 'medium',
        observedFact: `Entered my.scouting Training metric is ${unit?.unitMetrics?.training}.`,
        collaborativeQuestion:
          'Which 1 or 2 direct-contact leaders are closest to finishing position-specific modules on my.scouting so we can celebrate 100% trained?',
        suggestedFollowUp: 'Review my.scouting Trained Leader report with Committee Chair',
      });
    } else if (retentionPct !== null && retentionPct < 80) {
      suggestions.push({
        unitId: spec.unitId,
        badgeLabel: spec.badgeLabel,
        programType: spec.program,
        signalBadge: `Retention ${unit?.unitMetrics?.retention}`,
        urgencyLevel: 'medium',
        observedFact: `Entered Retention metric is ${unit?.unitMetrics?.retention}.`,
        collaborativeQuestion:
          'Are there any quiet families we could invite back specifically for the next campout, Pinewood Derby, or summer camp kickoff?',
        suggestedFollowUp: 'Support friendly family re-engagement invitation before renewal',
      });
    } else {
      const outdoorReady = outPlan?.registeredForNextDistrictEvent;
      suggestions.push({
        unitId: spec.unitId,
        badgeLabel: spec.badgeLabel,
        programType: spec.program,
        signalBadge: outdoorReady ? 'Steady & Outdoor Ready' : 'Program Momentum',
        urgencyLevel: 'steady',
        observedFact:
          latestDate !== null
            ? `Last contact logged ${latestDate} (${daysSince ?? 0}d ago).`
            : `${enteredMetricsCount}/6 official unit metrics recorded.`,
        collaborativeQuestion:
          'How is youth-led patrol/den energy feeling right now, and would a Roundtable spotlight or district camporee tie-in boost momentum?',
        suggestedFollowUp: 'Celebrate unit strengths & check next seasonal outdoor milestone',
      });
    }
  }

  const highPriorityCount = suggestions.filter(
    (s) => s.urgencyLevel === 'high'
  ).length;
  const top =
    suggestions.find((s) => s.urgencyLevel === 'high') ||
    suggestions.find((s) => s.urgencyLevel === 'medium') ||
    suggestions[0];

  return {
    suggestions,
    highPriorityCount,
    configuredUnitsCount,
    topHeadline: top ? `${top.badgeLabel}: ${top.signalBadge}` : '6-Unit Coaching Ready',
  };
}

export function buildSmartCoachingPrepBriefText(
  state: FieldhouseState,
  scopedUnitId?: string | null,
  todayIso: string = new Date().toISOString().slice(0, 10)
): string {
  const profile = resolveActiveProfile(state);
  const summary = evaluateSmartCoachingSuggestions(state, todayIso);
  const rows = scopedUnitId
    ? summary.suggestions.filter((s) => s.unitId === scopedUnitId)
    : summary.suggestions;

  const lines = [
    'FRONTIER DISTRICT (05) — COLLABORATIVE COMMISSIONER COACHING PREP',
    `Prepared by: ${profile.name} (Unit Commissioner, ${profile.district}) • Date: ${todayIso}`,
    '',
  ];
  for (const r of rows) {
    lines.push(`• ${r.badgeLabel} [${r.signalBadge}]`);
    lines.push(`  - Context: ${r.observedFact}`);
    lines.push(`  - Collaborative Question: "${r.collaborativeQuestion}"`);
    lines.push(`  - Suggested Next Step: ${r.suggestedFollowUp}`);
  }
  lines.push(
    '',
    '(Sanitized collaborative coaching sheet — zero Youth PII and zero confidential struggle notes.)'
  );
  return lines.join('\n');
}
