import {
  FieldhouseState,
  FrontierUnit,
  OfficialUnitMetrics,
  UnitContactEntry,
  UnitLeader,
} from '../types';
import {
  computeUnitMetricDeltas,
  countEnteredUnitMetrics,
  EMPTY_OFFICIAL_UNIT_METRICS,
  formatMetricCell,
  OFFICIAL_UNIT_METRIC_SPECS,
  OfficialUnitMetricKey,
  parsePastedMyScoutingMetrics,
  resolveUnitMetrics,
  stampUnitMetricsSnapshot,
  UnitMetricDeltaInfo,
} from './officialUnitMetrics';
import { resolveWave1Onboarding } from './wave1OnboardingSuite';

export const UNIT_MODEL_BADGE_MAP: Record<string, string> = {
  'pack-307': 'Pack 307F',
  'pack-333': 'Pack 333F',
  'pack-358': 'Pack 358B',
  'troop-358': 'Troop 358B',
  'pack-585': 'Pack 585F',
  'troop-585': 'Troop 585F',
};

// ============================================================================
// 1. WAVE 2 ITEM 1: MULTI-UNIT MY.SCOUTING PORTFOLIO BATCH TABLE PARSER
// ============================================================================

export interface MultiUnitBatchRowMatch {
  unitId: string;
  unitName: string;
  badgeLabel: string;
  parsedMetrics: OfficialUnitMetrics;
  mergedMetrics: OfficialUnitMetrics;
  matchedCount: number;
  rawChunk: string;
}

const ORDERED_METRIC_KEYS: OfficialUnitMetricKey[] = [
  'training',
  'size',
  'growth',
  'advancementsLeadership',
  'outdoorSuperActivity',
  'retention',
];

/**
 * Identifies which of Chad's 6 Frontier units a line or block header refers to.
 * Carefully distinguishes Pack 358 vs Troop 358 and Pack 585 vs Troop 585.
 */
export function detectPortfolioUnitIdFromLine(rawLine: string): string | null {
  const s = (rawLine || '').trim();
  if (!s) return null;

  if (/\b(?:troop|t)[-\s]*0*358[b]?\b/i.test(s)) return 'troop-358';
  if (/\b(?:pack|cub\s*pack|p)[-\s]*0*358[b]?\b/i.test(s)) return 'pack-358';
  if (/\b(?:troop|t)[-\s]*0*585[f]?\b/i.test(s)) return 'troop-585';
  if (/\b(?:pack|cub\s*pack|p)[-\s]*0*585[f]?\b/i.test(s)) return 'pack-585';
  if (/\b(?:pack|cub\s*pack|p)[-\s]*0*307[f]?\b/i.test(s) || /^0*307f\b/i.test(s)) {
    return 'pack-307';
  }
  if (/\b(?:pack|cub\s*pack|p)[-\s]*0*333[f]?\b/i.test(s) || /^0*333f\b/i.test(s)) {
    return 'pack-333';
  }
  return null;
}

function stripLeadingUnitIdentifier(rawLine: string): string {
  return rawLine
    .replace(
      /^\s*(?:cub\s*pack|pack|troop|p|t)[-\s]*0*(?:307|333|358|585)[bf]?(?:\s*[-|:,\t]\s*|\s+)/i,
      ''
    )
    .trim();
}

function matchHeaderColumnKey(rawHeader: string): OfficialUnitMetricKey | null {
  const cleaned = (rawHeader || '')
    .replace(/[ⓘℹ]/g, '')
    .replace(/\(\s*i\s*\)/gi, '')
    .replace(/[:\-–—]+$/, '')
    .trim();
  if (!cleaned) return null;
  if (/^(advancements?\s*\/?\s*leadership|adv\s*\/\s*ldr|advancement)$/i.test(cleaned)) {
    return 'advancementsLeadership';
  }
  if (/^(outdoor\s*\/?\s*super\s*activity|out\s*\/\s*sup|outdoor|super\s*activity)$/i.test(cleaned)) {
    return 'outdoorSuperActivity';
  }
  if (/^(training|trn|trained\s*%?)$/i.test(cleaned)) return 'training';
  if (/^(size|youth\s*size|headcount|members)$/i.test(cleaned)) return 'size';
  if (/^(growth|grw|net\s*growth)$/i.test(cleaned)) return 'growth';
  if (/^(retention|ret|on-?time\s*retention)$/i.test(cleaned)) return 'retention';
  return null;
}

function splitTableCells(line: string): string[] {
  if (line.includes('\t')) return line.split('\t').map((c) => c.trim());
  if (line.includes('|')) {
    return line
      .split('|')
      .map((c) => c.trim())
      .filter((c, idx, arr) => !((idx === 0 || idx === arr.length - 1) && c === ''));
  }
  if (/\s{2,}/.test(line)) return line.split(/\s{2,}/).map((c) => c.trim());
  if (line.includes(',')) return line.split(',').map((c) => c.trim());
  return line.split(/\s+/).map((c) => c.trim());
}

function cleanBatchCellVal(raw: string): string {
  const v = (raw || '').replace(/[ⓘℹ]/g, '').trim();
  if (!v || v === '—' || v === '-' || /^n\/?a$/i.test(v) || /^none$/i.test(v)) return '';
  return v.slice(0, 32);
}

/**
 * Parses an entire multi-unit my.scouting "Assigned Units" table or multi-block paste
 * into per-unit 6-column matches across Pack 307, Pack 333, Pack 358, Troop 358, Pack 585, and Troop 585.
 */
export function parseMultiUnitMyScoutingBatch(
  rawText: string,
  units: FrontierUnit[]
): MultiUnitBatchRowMatch[] {
  const trimmed = (rawText || '').trim();
  if (!trimmed) return [];

  const lines = trimmed
    .replace(/\r\n/g, '\n')
    .replace(/\r/g, '\n')
    .split('\n')
    .map((l) => l.trim())
    .filter(Boolean);

  // Detect optional top header row for custom column ordering
  let headerMap: (OfficialUnitMetricKey | null)[] | null = null;
  for (const line of lines.slice(0, 3)) {
    const cells = splitTableCells(line);
    const mapped = cells.map(matchHeaderColumnKey);
    if (mapped.filter(Boolean).length >= 3) {
      headerMap = mapped;
      break;
    }
  }

  // Group lines by unit header/row so both single-line TSV rows and multi-line DOM blocks work!
  const chunksByUnit = new Map<string, string[]>();
  let currentUnitId: string | null = null;

  for (const line of lines) {
    const detectedUnit = detectPortfolioUnitIdFromLine(line);
    if (detectedUnit) {
      currentUnitId = detectedUnit;
      const existing = chunksByUnit.get(detectedUnit) || [];
      existing.push(line);
      chunksByUnit.set(detectedUnit, existing);
    } else if (currentUnitId) {
      // Skip pure table header line
      const maybeHeaders = splitTableCells(line).map(matchHeaderColumnKey);
      if (maybeHeaders.filter(Boolean).length >= 3) continue;
      const existing = chunksByUnit.get(currentUnitId) || [];
      existing.push(line);
      chunksByUnit.set(currentUnitId, existing);
    }
  }

  const results: MultiUnitBatchRowMatch[] = [];

  for (const unit of units) {
    const unitLines = chunksByUnit.get(unit.id);
    if (!unitLines || unitLines.length === 0) continue;

    let parsed: OfficialUnitMetrics = { ...EMPTY_OFFICIAL_UNIT_METRICS };

    // Case A: Single-line table row with optional custom headerMap
    if (unitLines.length === 1) {
      const singleLine = unitLines[0];
      const stripped = stripLeadingUnitIdentifier(singleLine);

      if (headerMap) {
        const rawCells = splitTableCells(singleLine);
        const strippedCells = splitTableCells(stripped);
        const nonNullHeaderKeys = headerMap.filter((k): k is OfficialUnitMetricKey => k !== null);

        if (strippedCells.length === nonNullHeaderKeys.length) {
          nonNullHeaderKeys.forEach((k, idx) => {
            parsed[k] = cleanBatchCellVal(strippedCells[idx]);
          });
        } else {
          const offset =
            rawCells.length === headerMap.length + 1 && detectPortfolioUnitIdFromLine(rawCells[0])
              ? 1
              : 0;
          headerMap.forEach((k, idx) => {
            if (k && rawCells[idx + offset] !== undefined) {
              parsed[k] = cleanBatchCellVal(rawCells[idx + offset]);
            }
          });
        }
      }

      if (countEnteredUnitMetrics(parsed) === 0) {
        const fallback = parsePastedMyScoutingMetrics(stripped || singleLine);
        if (fallback.matchedCount > 0) {
          parsed = fallback.parsed;
        } else {
          const bareCells = splitTableCells(stripped).filter(Boolean);
          if (bareCells.length >= 6) {
            ORDERED_METRIC_KEYS.forEach((k, idx) => {
              parsed[k] = cleanBatchCellVal(bareCells[idx]);
            });
          }
        }
      }
    } else {
      // Case B: Multi-line block per unit (e.g. Unit title line followed by stacked Header/Value lines or 6-cell row)
      const firstStripped = stripLeadingUnitIdentifier(unitLines[0]);
      const joinedBlock = [firstStripped, ...unitLines.slice(1)].filter(Boolean).join('\n');
      const blockResult = parsePastedMyScoutingMetrics(joinedBlock);
      if (blockResult.matchedCount > 0) {
        parsed = blockResult.parsed;
      } else {
        // Fallback: 6 sequential value lines under unit header
        const valueLines = [firstStripped, ...unitLines.slice(1)]
          .map((l) => l.trim())
          .filter((l) => l.length > 0 && !matchHeaderColumnKey(l));
        if (valueLines.length === 6) {
          ORDERED_METRIC_KEYS.forEach((k, idx) => {
            parsed[k] = cleanBatchCellVal(valueLines[idx]);
          });
        }
      }
    }

    const matchedCount = countEnteredUnitMetrics(parsed);
    if (matchedCount === 0) continue;

    const current = resolveUnitMetrics(unit);
    const mergedMetrics: OfficialUnitMetrics = {
      training: parsed.training || current.training,
      size: parsed.size || current.size,
      growth: parsed.growth || current.growth,
      advancementsLeadership: parsed.advancementsLeadership || current.advancementsLeadership,
      outdoorSuperActivity: parsed.outdoorSuperActivity || current.outdoorSuperActivity,
      retention: parsed.retention || current.retention,
    };

    results.push({
      unitId: unit.id,
      unitName: unit.name,
      badgeLabel: UNIT_MODEL_BADGE_MAP[unit.id] || unit.name,
      parsedMetrics: parsed,
      mergedMetrics,
      matchedCount,
      rawChunk: unitLines.join(' | '),
    });
  }

  return results;
}

export function applyMultiUnitMetricsBatch(
  units: FrontierUnit[],
  matches: MultiUnitBatchRowMatch[],
  stampSnapshots = true,
  recordedDate = new Date().toISOString().slice(0, 10),
  snapshotNote = 'Batch my.scouting Sync'
): FrontierUnit[] {
  if (matches.length === 0) return units;
  const byId = new Map(matches.map((m) => [m.unitId, m]));
  const nowIso = new Date().toISOString();

  return units.map((u) => {
    const match = byId.get(u.id);
    if (!match) return u;

    const rawSize = match.mergedMetrics.size.trim();
    const parsedSize = /^\d+$/.test(rawSize) ? parseInt(rawSize, 10) : null;
    let nextUnit: FrontierUnit = {
      ...u,
      unitMetrics: match.mergedMetrics,
      youthMemberCount:
        rawSize === ''
          ? 0
          : parsedSize !== null && !Number.isNaN(parsedSize)
            ? parsedSize
            : u.youthMemberCount,
      updatedAt: nowIso,
    };

    if (stampSnapshots && countEnteredUnitMetrics(match.mergedMetrics) > 0) {
      nextUnit = {
        ...nextUnit,
        unitMetricsHistory: stampUnitMetricsSnapshot(nextUnit, recordedDate, snapshotNote),
      };
    }
    return nextUnit;
  });
}

// ============================================================================
// 2. WAVE 2 ITEM 2: EDIT & DELETE EXISTING UNIT CONTACTS (WITH TOMBSTONES)
// ============================================================================

export function updateExistingContactInState(
  state: FieldhouseState,
  updatedEntry: UnitContactEntry
): FieldhouseState {
  const nowIso = new Date().toISOString();
  const stamped: UnitContactEntry = {
    ...updatedEntry,
    updatedAt: nowIso,
  };
  return {
    ...state,
    contacts: state.contacts.map((c) => (c.id === stamped.id ? stamped : c)),
    updatedAt: nowIso,
  };
}

export function deleteContactWithTombstoneInState(
  state: FieldhouseState,
  contactId: string
): FieldhouseState {
  const nowIso = new Date().toISOString();
  const w1 = resolveWave1Onboarding(state);
  const nextDeleted = Array.from(new Set([...w1.deletedContactIds, contactId])).slice(-500);
  return {
    ...state,
    contacts: state.contacts.filter((c) => c.id !== contactId),
    wave1Onboarding: {
      ...w1,
      deletedContactIds: nextDeleted,
    },
    updatedAt: nowIso,
  };
}

// ============================================================================
// 3. WAVE 2 ITEM 4: UNIFIED CROSS-PORTFOLIO FOLLOW-UP ACTION INBOX
// ============================================================================

export type FollowUpUrgencyBucket = 'overdue' | 'due-soon' | 'upcoming' | 'undated';

export interface OpenFollowUpInboxItem {
  contactId: string;
  unitId: string;
  unitName: string;
  badgeLabel: string;
  contactDate: string;
  leadersSpokenWith: string;
  followUpAction: string;
  followUpDueDate: string;
  daysUntilDue: number | null;
  urgency: FollowUpUrgencyBucket;
}

function diffDaysIso(targetIso: string, todayIso: string): number | null {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(targetIso) || !/^\d{4}-\d{2}-\d{2}$/.test(todayIso)) {
    return null;
  }
  const [ty, tm, td] = targetIso.split('-').map(Number);
  const [cy, cm, cd] = todayIso.split('-').map(Number);
  const targetUtc = Date.UTC(ty, (tm || 1) - 1, td || 1);
  const todayUtc = Date.UTC(cy, (cm || 1) - 1, cd || 1);
  return Math.round((targetUtc - todayUtc) / 86400000);
}

export function getOpenFollowUpInboxItems(
  contacts: UnitContactEntry[],
  todayIso = new Date().toISOString().slice(0, 10)
): OpenFollowUpInboxItem[] {
  const bucketRank: Record<FollowUpUrgencyBucket, number> = {
    overdue: 0,
    'due-soon': 1,
    upcoming: 2,
    undated: 3,
  };

  return contacts
    .filter((c) => !c.followUpCompleted && Boolean((c.followUpAction || '').trim()))
    .map((c) => {
      const due = (c.followUpDueDate || '').trim();
      const daysUntilDue = due ? diffDaysIso(due, todayIso) : null;
      let urgency: FollowUpUrgencyBucket = 'undated';
      if (daysUntilDue !== null) {
        if (daysUntilDue < 0) urgency = 'overdue';
        else if (daysUntilDue <= 7) urgency = 'due-soon';
        else urgency = 'upcoming';
      }
      return {
        contactId: c.id,
        unitId: c.unitId,
        unitName: c.unitName,
        badgeLabel: UNIT_MODEL_BADGE_MAP[c.unitId] || c.unitName,
        contactDate: c.contactDate,
        leadersSpokenWith: c.leadersSpokenWith,
        followUpAction: c.followUpAction.trim(),
        followUpDueDate: due,
        daysUntilDue,
        urgency,
      };
    })
    .sort((a, b) => {
      if (bucketRank[a.urgency] !== bucketRank[b.urgency]) {
        return bucketRank[a.urgency] - bucketRank[b.urgency];
      }
      if (a.daysUntilDue !== null && b.daysUntilDue !== null && a.daysUntilDue !== b.daysUntilDue) {
        return a.daysUntilDue - b.daysUntilDue;
      }
      return b.contactDate.localeCompare(a.contactDate);
    });
}

// ============================================================================
// 4. WAVE 2 ITEM 3: PRE-VISIT "PARKING-LOT PREP CARD" (30-SECOND BRIEF)
// ============================================================================

export interface ParkingLotPrepModel {
  unit: FrontierUnit;
  badgeLabel: string;
  daysSinceLastVisit: number | null;
  annualContactsCount: number;
  lastContact: UnitContactEntry | null;
  openFollowUps: OpenFollowUpInboxItem[];
  metrics: OfficialUnitMetrics;
  enteredMetricsCount: number;
  deltas: Partial<Record<OfficialUnitMetricKey, UnitMetricDeltaInfo>>;
  namedLeaders: UnitLeader[];
}

export function buildParkingLotPrepModel(
  unit: FrontierUnit,
  allContacts: UnitContactEntry[],
  annualContactsCount: number,
  todayIso = new Date().toISOString().slice(0, 10)
): ParkingLotPrepModel {
  const unitLogs = allContacts
    .filter((c) => c.unitId === unit.id)
    .sort((a, b) => b.contactDate.localeCompare(a.contactDate));
  const lastContact = unitLogs[0] || null;
  const diffFromLast = lastContact ? diffDaysIso(todayIso, lastContact.contactDate) : null;
  const daysSinceLastVisit = diffFromLast !== null ? Math.max(0, diffFromLast) : null;

  const openFollowUps = getOpenFollowUpInboxItems(unitLogs, todayIso);
  const metrics = resolveUnitMetrics(unit);
  const deltas = computeUnitMetricDeltas(unit);
  const namedLeaders = (unit.leaders || []).filter(
    (l) => Boolean((l.name || '').trim()) && !/placeholder|tap edit|unassigned/i.test(l.name)
  );

  return {
    unit,
    badgeLabel: UNIT_MODEL_BADGE_MAP[unit.id] || unit.name,
    daysSinceLastVisit,
    annualContactsCount,
    lastContact,
    openFollowUps,
    metrics,
    enteredMetricsCount: countEnteredUnitMetrics(metrics),
    deltas,
    namedLeaders,
  };
}

/**
 * Formats a clean shareable Pre-Visit Prep checklist (strictly omitting confidentialCoachingNote).
 */
export function formatParkingLotPrepShareText(prep: ParkingLotPrepModel): string {
  const u = prep.unit;
  const metricLine = OFFICIAL_UNIT_METRIC_SPECS.map((s) => {
    const val = formatMetricCell(prep.metrics[s.key]);
    const d = prep.deltas[s.key];
    return `${s.shortLabel}: ${val}${d ? ` (${d.deltaLabel})` : ''}`;
  }).join(' | ');

  const lines = [
    `PARKING-LOT VISIT PREP — ${prep.badgeLabel.toUpperCase()}`,
    `Charter Partner: ${u.charteredOrg || 'Not entered'} | Meeting: ${u.meetingNight || 'Not entered'} @ ${u.meetingLocation || 'Venue TBD'}`,
    `Visit Currency: ${prep.daysSinceLastVisit === null ? 'First logged visit' : `${prep.daysSinceLastVisit}d since last contact`} | Annual Goal: ${prep.annualContactsCount}/${u.annualTargetContacts}+`,
    `my.scouting Metrics (${prep.enteredMetricsCount}/6): ${metricLine}`,
  ];

  if (prep.namedLeaders.length > 0) {
    lines.push(
      `Adult Key-3 / Leaders: ${prep.namedLeaders.map((l) => `${l.role}: ${l.name}`).join(' · ')}`
    );
  }
  if (prep.openFollowUps.length > 0) {
    lines.push(`Open Follow-Ups (${prep.openFollowUps.length}):`);
    prep.openFollowUps.forEach((f) => {
      lines.push(
        `• ${f.followUpAction}${f.followUpDueDate ? ` (Due ${f.followUpDueDate})` : ''}`
      );
    });
  }
  if (prep.lastContact) {
    lines.push(
      `Last Visit (${prep.lastContact.contactDate} · ${prep.lastContact.contactFormat}): ${prep.lastContact.collaborativeGoals}`
    );
  }
  return lines.join('\n');
}

// ============================================================================
// 5. WAVE 2 ITEM 5: ADULT YPT / SAFEGUARDING & CHARTER EXPIRATION RADAR
// ============================================================================

export type ExpirationSeverity = 'expired' | 'critical-30' | 'upcoming-60' | 'watch-90' | 'healthy';

export interface YptAndCharterRadarAlert {
  id: string;
  unitId: string;
  unitName: string;
  badgeLabel: string;
  kind: 'ypt' | 'charter';
  leaderId?: string;
  subjectLabel: string; // e.g. "Cubmaster Sarah Jenkins — SAFEguarding / YPT" or "Pack 307F Unit Charter"
  expiresOn: string; // YYYY-MM-DD or "" if flagged non-current without date
  daysRemaining: number | null;
  severity: ExpirationSeverity;
}

export function classifyExpirationDays(daysRemaining: number): ExpirationSeverity {
  if (daysRemaining < 0) return 'expired';
  if (daysRemaining <= 30) return 'critical-30';
  if (daysRemaining <= 60) return 'upcoming-60';
  if (daysRemaining <= 90) return 'watch-90';
  return 'healthy';
}

export function scanAdultYptAndCharterRadar(
  units: FrontierUnit[],
  todayIso = new Date().toISOString().slice(0, 10)
): YptAndCharterRadarAlert[] {
  const alerts: YptAndCharterRadarAlert[] = [];
  const sevRank: Record<ExpirationSeverity, number> = {
    expired: 0,
    'critical-30': 1,
    'upcoming-60': 2,
    'watch-90': 3,
    healthy: 4,
  };

  for (const u of units) {
    const badge = UNIT_MODEL_BADGE_MAP[u.id] || u.name;

    // 1. Unit Charter Expiration
    const charterDate = (u.charterExpiresOn || '').trim();
    if (charterDate) {
      const days = diffDaysIso(charterDate, todayIso);
      if (days !== null) {
        alerts.push({
          id: `charter-${u.id}`,
          unitId: u.id,
          unitName: u.name,
          badgeLabel: badge,
          kind: 'charter',
          subjectLabel: `${badge} Unit Charter Renewal`,
          expiresOn: charterDate,
          daysRemaining: days,
          severity: classifyExpirationDays(days),
        });
      }
    }

    // 2. Adult Key-3 / Leaders SAFEguarding & YPT Expiration
    for (const ldr of u.leaders || []) {
      const name = (ldr.name || '').trim();
      if (!name || /placeholder|tap edit|unassigned/i.test(name)) continue;

      const yptDate = (ldr.yptExpiresOn || '').trim();
      if (yptDate) {
        const days = diffDaysIso(yptDate, todayIso);
        if (days !== null) {
          alerts.push({
            id: `ypt-${u.id}-${ldr.id}`,
            unitId: u.id,
            unitName: u.name,
            badgeLabel: badge,
            kind: 'ypt',
            leaderId: ldr.id,
            subjectLabel: `${ldr.role || 'Leader'} ${name} — SAFEguarding / YPT`,
            expiresOn: yptDate,
            daysRemaining: days,
            severity: classifyExpirationDays(days),
          });
        }
      } else if (ldr.yptCurrent === false) {
        alerts.push({
          id: `ypt-flag-${u.id}-${ldr.id}`,
          unitId: u.id,
          unitName: u.name,
          badgeLabel: badge,
          kind: 'ypt',
          leaderId: ldr.id,
          subjectLabel: `${ldr.role || 'Leader'} ${name} — SAFEguarding / YPT Flagged Due`,
          expiresOn: '',
          daysRemaining: -1,
          severity: 'expired',
        });
      }
    }
  }

  return alerts.sort((a, b) => {
    if (sevRank[a.severity] !== sevRank[b.severity]) {
      return sevRank[a.severity] - sevRank[b.severity];
    }
    return (a.daysRemaining ?? 9999) - (b.daysRemaining ?? 9999);
  });
}

export function buildCourteousKey3RenewalNudge(
  unit: FrontierUnit,
  unitAlerts: YptAndCharterRadarAlert[],
  commissionerName = 'Chad D. Geist'
): string {
  const badge = UNIT_MODEL_BADGE_MAP[unit.id] || unit.name;
  const actionable = unitAlerts.filter((a) => a.severity !== 'healthy');
  const itemLines =
    actionable.length > 0
      ? actionable.map((a) => {
          const timing =
            a.daysRemaining === null
              ? 'check status in my.scouting'
              : a.daysRemaining < 0
                ? `expired ${Math.abs(a.daysRemaining)}d ago (${a.expiresOn || 'needs renewal'})`
                : `due in ${a.daysRemaining}d (${a.expiresOn})`;
          return `• ${a.subjectLabel} — ${timing}`;
        })
      : [`• Quick check on ${badge} my.scouting SAFEguarding/YPT & renewal dates ahead of the Jan 1 zero-grace cutover`];

  return [
    `Hi ${badge} Key 3 Team,`,
    ``,
    `Thank you for everything you are doing for our Scouts! With legacy 60-day registration grace periods ending Dec 31, 2026 (active paid registration & current SAFEguarding/YPT required starting Jan 1, 2027), I wanted to share a quick heads-up on upcoming items so nothing catches anyone off guard:`,
    ``,
    ...itemLines,
    ``,
    `Please let me know how I can help with my.scouting roster sync, COR approval, or anything else your unit needs!`,
    ``,
    `Yours in Scouting,`,
    `${commissionerName}`,
    `Unit Commissioner — Frontier District, Hawk Mountain Council`,
  ].join('\n');
}

// ============================================================================
// 6. WAVE 2 ITEM 6: 6:15 PM DISTRICT COMMISSIONER HUDDLE BRIEF GENERATOR
// ============================================================================

export function buildSixFifteenCommissionerHuddleBrief(
  state: FieldhouseState,
  todayIso = new Date().toISOString().slice(0, 10)
): string {
  const commissionerName = state.profileOverride?.name || 'Chad D. Geist';
  const bsaId = state.profileOverride?.bsaId || '14690091';
  const yearPrefix = todayIso.slice(0, 4);

  let greenUnder25 = 0;
  let amber25To34 = 0;
  let red35PlusOrNew = 0;
  let fivePlusMet = 0;

  const unitLines = state.units.map((u) => {
    const badge = UNIT_MODEL_BADGE_MAP[u.id] || u.name;
    const logs = state.contacts
      .filter((c) => c.unitId === u.id)
      .sort((a, b) => b.contactDate.localeCompare(a.contactDate));
    const lastDate = logs[0]?.contactDate || null;
    const diff = lastDate ? diffDaysIso(todayIso, lastDate) : null;
    const days = diff !== null ? Math.max(0, diff) : null;

    if (days !== null && days < 25) greenUnder25 += 1;
    else if (days !== null && days < 35) amber25To34 += 1;
    else red35PlusOrNew += 1;

    const yrCount = logs.filter((c) => c.contactDate.startsWith(yearPrefix)).length;
    if (yrCount >= u.annualTargetContacts) fivePlusMet += 1;

    const m = resolveUnitMetrics(u);
    const entered = countEnteredUnitMetrics(m);
    const deltas = computeUnitMetricDeltas(u);
    const metricSummary =
      entered === 0
        ? 'my.scouting Metrics: — (0/6)'
        : OFFICIAL_UNIT_METRIC_SPECS.map((s) => {
            const val = formatMetricCell(m[s.key]);
            const d = deltas[s.key];
            return `${s.shortLabel} ${val}${d ? ` (${d.deltaLabel})` : ''}`;
          }).join(' | ');

    const daysLabel = days === null ? 'No visit logged yet' : `${days}d ago`;
    return `• ${badge} [${daysLabel} · ${yrCount}/${u.annualTargetContacts}+ yr]\n  ${metricSummary}`;
  });

  const openFollowUps = getOpenFollowUpInboxItems(state.contacts, todayIso);
  const overdueFollowUps = openFollowUps.filter((f) => f.urgency === 'overdue');
  const radarAlerts = scanAdultYptAndCharterRadar(state.units, todayIso).filter(
    (a) => a.severity !== 'healthy'
  );

  const out = state.droppedYouthOutreach;
  const totalOutreach =
    out.activePaidRenewalNeedsSync +
    out.confirmedSteppingBackOrMoved +
    out.bouncedEmailsForPhoneText +
    out.awaitingReply;

  const lines: string[] = [
    `6:15 PM FRONTIER DISTRICT COMMISSIONER HUDDLE BRIEF (${todayIso})`,
    `From: ${commissionerName} (BSA ID: ${bsaId}) — Unit Commissioner (6 Units)`,
    `To: Andy Rimby (District / Roundtable Commissioner) & Abby Wertman (Frontier DE)`,
    `Venue: ${state.roundtable.location || 'Christ Lutheran Church, 325 Covered Bridge Rd, Oley, PA 19547'}`,
    ``,
    `1. 6-UNIT CONTACT CURRENCY & ANNUAL 5+ PROGRESS`,
    `• Currency (<25d Green): ${greenUnder25}/6 | Amber (25–34d): ${amber25To34} | Needs Visit (35+d/New): ${red35PlusOrNew}`,
    `• Annual 5+ Contact Goal Met (${yearPrefix}): ${fivePlusMet}/${state.units.length} units`,
    `• Unsynced my.scouting Logs Queued: ${state.contacts.filter((c) => !c.syncedToMyScouting).length}`,
    ``,
    `2. OFFICIAL MY.SCOUTING UNIT METRICS & SNAPSHOT DELTAS`,
    ...unitLines,
    ``,
    `3. SAFEGUARDING / YPT, CHARTER RENEWAL & OPEN FOLLOW-UPS (ZERO YOUTH PII)`,
    `• Adult YPT & Unit Charter Radar (<=90d or Expired): ${radarAlerts.length} item(s)`,
    ...radarAlerts.slice(0, 6).map(
      (a) =>
        `  - ${a.subjectLabel} (${
          a.daysRemaining !== null && a.daysRemaining < 0
            ? `EXPIRED ${Math.abs(a.daysRemaining)}d ago`
            : `${a.daysRemaining}d left · ${a.expiresOn}`
        })`
    ),
    `• Open Commissioner Follow-Ups: ${openFollowUps.length} (${overdueFollowUps.length} overdue)`,
    ...openFollowUps.slice(0, 5).map(
      (f) =>
        `  - ${f.badgeLabel}: ${f.followUpAction}${f.followUpDueDate ? ` (Due ${f.followUpDueDate})` : ''}`
    ),
  ];

  if (totalOutreach > 0) {
    lines.push(
      ``,
      `4. FRONTIER DROPPED-YOUTH OUTREACH AGGREGATE (${totalOutreach} Families Contacted — No Youth PII)`,
      `• Active Paid Renewal Needing Council Roster Sync: ${out.activePaidRenewalNeedsSync}`,
      `• Bounced Emails Queued for Phone/Text: ${out.bouncedEmailsForPhoneText}`,
      `• Confirmed Stepping Back / Moved: ${out.confirmedSteppingBackOrMoved}`,
      `• Awaiting Family Reply: ${out.awaitingReply}`
    );
  }

  return lines.join('\n');
}
