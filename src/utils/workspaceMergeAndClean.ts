import {
  ChecklistItem,
  DistrictActivityCard,
  FieldhouseState,
  FrontierUnit,
  StationJudgeEntry,
  StationJudgeState,
  TroopEventCampaign,
  UnitContactEntry,
} from '../types';
import { DEFAULT_STATION_JUDGE } from './v220DefaultsAndHelpers';

const BOILERPLATE_LEADER_PATTERNS = [
  /tap edit to set name/i,
  /placeholder/i,
  /edit after visit/i,
  /tap roster to edit/i,
];

const BOILERPLATE_MEETING_PATTERNS = [
  /\s*\(editable[^)]*\)/gi,
  /\s*\(verify[^)]*\)/gi,
];

export function isUnassignedLeaderName(name?: string | null): boolean {
  if (!name) return true;
  const trimmed = name.trim();
  if (!trimmed) return true;
  return BOILERPLATE_LEADER_PATTERNS.some((rx) => rx.test(trimmed));
}

export function cleanLeaderRole(role: string): string {
  return role.replace(/\s*\/\s*Key 3 Slot$/i, '').replace(/\s+Slot$/i, '').trim();
}

export function cleanMeetingNight(meetingNight: string): string {
  let out = meetingNight || '';
  for (const rx of BOILERPLATE_MEETING_PATTERNS) {
    out = out.replace(rx, '');
  }
  return out.trim();
}

/**
 * Normalizes legacy localStorage/Firestore states on load so old parenthetical
 * placeholder boilerplate disappears without overwriting any custom names.
 */
export function normalizeLegacyBoilerplate(state: FieldhouseState): FieldhouseState {
  return {
    ...state,
    units: state.units.map((u) => ({
      ...u,
      meetingNight: cleanMeetingNight(u.meetingNight),
      leaders: u.leaders.map((l) => ({
        ...l,
        role: cleanLeaderRole(l.role),
        name: isUnassignedLeaderName(l.name) ? '' : l.name,
      })),
    })),
  };
}

function mergeByIdWithTimestamp<T extends { id: string; updatedAt?: string }>(
  localItems: T[],
  remoteItems: T[],
  preferRemoteWhenTie: boolean
): T[] {
  const map = new Map<string, T>();
  for (const item of localItems) {
    map.set(item.id, item);
  }
  for (const rItem of remoteItems) {
    const lItem = map.get(rItem.id);
    if (!lItem) {
      map.set(rItem.id, rItem);
      continue;
    }
    const lTime = lItem.updatedAt || '';
    const rTime = rItem.updatedAt || '';
    if (rTime > lTime || (rTime === lTime && preferRemoteWhenTie)) {
      map.set(rItem.id, rItem);
    }
  }
  return Array.from(map.values());
}

function mergeChecklistItems(
  localList: ChecklistItem[],
  remoteList: ChecklistItem[],
  preferRemote: boolean
): ChecklistItem[] {
  const map = new Map<string, ChecklistItem>();
  for (const item of localList) map.set(item.id, item);
  for (const rItem of remoteList) {
    const existing = map.get(rItem.id);
    if (!existing) {
      map.set(rItem.id, rItem);
    } else if (preferRemote) {
      map.set(rItem.id, {
        ...rItem,
        completed: rItem.completed || existing.completed,
      });
    } else {
      map.set(rItem.id, {
        ...existing,
        completed: existing.completed || rItem.completed,
      });
    }
  }
  return Array.from(map.values());
}

function mergeStationEntries(
  localEntries: StationJudgeEntry[],
  remoteEntries: StationJudgeEntry[],
  preferRemote: boolean
): StationJudgeEntry[] {
  const byKey = new Map<string, StationJudgeEntry>();
  for (const e of localEntries) {
    byKey.set(e.unitAndPatrolName.trim().toLowerCase(), e);
  }
  for (const re of remoteEntries) {
    const key = re.unitAndPatrolName.trim().toLowerCase();
    if (!byKey.has(key) || preferRemote) {
      byKey.set(key, re);
    }
  }
  return Array.from(byKey.values());
}

/**
 * Conflict-free entity-level merge between local device state and remote cloud workspace.
 * Prevents offline edits on one device (e.g. logging a unit visit on Pixel) from clobbering
 * edits made on another device (e.g. updating HMSR camp counts or scanning station QRs on laptop).
 */
export function mergeFieldhouseStates(
  local: FieldhouseState,
  remote: FieldhouseState
): FieldhouseState {
  const remoteIsNewer = (remote.updatedAt || '') >= (local.updatedAt || '');
  const primary = remoteIsNewer ? remote : local;

  const mergedUnits: FrontierUnit[] = mergeByIdWithTimestamp(
    local.units,
    remote.units,
    remoteIsNewer
  );

  const mergedContacts: UnitContactEntry[] = mergeByIdWithTimestamp(
    local.contacts,
    remote.contacts,
    remoteIsNewer
  ).sort((a, b) => (b.contactDate || '').localeCompare(a.contactDate || ''));

  const mergedActivities: DistrictActivityCard[] = mergeByIdWithTimestamp(
    local.districtActivities as (DistrictActivityCard & { updatedAt?: string })[],
    remote.districtActivities as (DistrictActivityCard & { updatedAt?: string })[],
    remoteIsNewer
  );

  const mergedCampaigns: TroopEventCampaign[] = mergeByIdWithTimestamp(
    local.troopCampaigns as (TroopEventCampaign & { updatedAt?: string })[],
    remote.troopCampaigns as (TroopEventCampaign & { updatedAt?: string })[],
    remoteIsNewer
  );

  const localSj = local.stationJudge || DEFAULT_STATION_JUDGE;
  const remoteSj = remote.stationJudge || DEFAULT_STATION_JUDGE;
  const mergedMultiStation: Record<string, StationJudgeEntry[]> = {
    ...(localSj.multiStationScores || {}),
  };
  for (const [station, entries] of Object.entries(remoteSj.multiStationScores || {})) {
    mergedMultiStation[station] = mergeStationEntries(
      mergedMultiStation[station] || [],
      entries,
      remoteIsNewer
    );
  }

  const mergedStationJudge: StationJudgeState = {
    activeStationName: primary.stationJudge?.activeStationName || localSj.activeStationName,
    timerMinutesDefault: primary.stationJudge?.timerMinutesDefault || localSj.timerMinutesDefault,
    entries: mergeStationEntries(localSj.entries, remoteSj.entries, remoteIsNewer),
    multiStationScores: mergedMultiStation,
    expectedPatrols:
      primary.stationJudge?.expectedPatrols ||
      localSj.expectedPatrols ||
      remoteSj.expectedPatrols,
    sledInspectionItems:
      primary.stationJudge?.sledInspectionItems ||
      localSj.sledInspectionItems ||
      remoteSj.sledInspectionItems,
  };

  return normalizeLegacyBoilerplate({
    ...primary,
    units: mergedUnits,
    contacts: mergedContacts,
    districtActivities: mergedActivities,
    troopCampaigns: mergedCampaigns,
    aolCrossover: primary.aolCrossover || local.aolCrossover || remote.aolCrossover,
    trailFieldOps: primary.trailFieldOps || local.trailFieldOps || remote.trailFieldOps,
    renewalBridgingChecklist: mergeChecklistItems(
      local.renewalBridgingChecklist,
      remote.renewalBridgingChecklist,
      remoteIsNewer
    ),
    stationJudge: mergedStationJudge,
    updatedAt:
      (remote.updatedAt || '') > (local.updatedAt || '') ? remote.updatedAt : local.updatedAt,
  });
}

// ============================================================================
// STRUCTURED OFFLINE QR PROTOCOL FOR IN-APP CAMERA SCANNER & MAYOR TABULATOR
// ============================================================================

export function encodeStationQrPayload(
  stationName: string,
  entries: StationJudgeEntry[]
): string {
  const safeStation = stationName.replace(/[|;\n]/g, ' ').trim().slice(0, 64);
  const rows = entries.slice(0, 10).map((e) => {
    const patrol = e.unitAndPatrolName.replace(/[|;,\n]/g, ' ').trim().slice(0, 32);
    return `${patrol},${e.patrolMethodScore},${e.technicalSkillScore},${e.scoutSpiritScore},${e.safetyGearScore}`;
  });
  return `FFH1|STATION|${safeStation}|${rows.join(';')}`;
}

export interface ParsedScannedQr {
  kind: 'station' | 'gear' | 'text';
  stationName?: string;
  entries?: StationJudgeEntry[];
  gearId?: string;
  gearLabel?: string;
  gearCategory?: string;
  rawText: string;
}

export function parseScannedQrPayload(raw: string): ParsedScannedQr {
  const trimmed = (raw || '').trim();
  if (trimmed.startsWith('FFH1|GEAR|')) {
    const parts = trimmed.split('|');
    const gearId = (parts[2] || '').trim();
    const gearLabel = (parts[3] || 'Quartermaster Crate').trim();
    const gearCategory = (parts[4] || 'Gear').trim();
    if (gearId || gearLabel) {
      return {
        kind: 'gear',
        gearId,
        gearLabel,
        gearCategory,
        rawText: trimmed,
      };
    }
  }
  if (trimmed.startsWith('FFH1|STATION|')) {
    const parts = trimmed.split('|');
    const stationName = (parts[2] || 'Scanned Frontier Station').trim();
    const rowsRaw = parts.slice(3).join('|');
    const entries: StationJudgeEntry[] = rowsRaw
      .split(';')
      .map((r) => r.trim())
      .filter(Boolean)
      .map((row, idx) => {
        const cols = row.split(',');
        const unitAndPatrolName = (cols[0] || `Patrol ${idx + 1}`).trim();
        const pm = Math.min(25, Math.max(0, Number(cols[1]) || 0));
        const tech = Math.min(25, Math.max(0, Number(cols[2]) || 0));
        const sp = Math.min(25, Math.max(0, Number(cols[3]) || 0));
        const gear = Math.min(25, Math.max(0, Number(cols[4]) || 0));
        return {
          id: `scan-${Date.now()}-${idx}`,
          unitAndPatrolName,
          patrolMethodScore: pm,
          technicalSkillScore: tech,
          scoutSpiritScore: sp,
          safetyGearScore: gear,
          judgeNote: `Imported via QR (${stationName})`,
        };
      });
    if (entries.length > 0) {
      return {
        kind: 'station',
        stationName,
        entries,
        rawText: trimmed,
      };
    }
  }

  // Also parse legacy human-readable leaderboard QRs (#1 Troop 377 • Raven Patrol: 95/100 ...)
  const lines = trimmed.split(/\r?\n/);
  if (lines[0]?.includes('STATION JUDGE LEADERBOARD')) {
    const stationMatch = lines[0].split('—')[1]?.trim() || 'Scanned Station';
    const parsedEntries: StationJudgeEntry[] = [];
    for (const line of lines.slice(1)) {
      const m = line.match(
        /^#\d+\s+(.+?):\s+\d+\/100\s+\(Patrol Method\s+(\d+)\s*\|\s*Tech\s+(\d+)\s*\|\s*Spirit\s+(\d+)\s*\|\s*Safety\/Gear\s+(\d+)\)/i
      );
      if (m) {
        parsedEntries.push({
          id: `scan-legacy-${Date.now()}-${parsedEntries.length}`,
          unitAndPatrolName: m[1].trim(),
          patrolMethodScore: Number(m[2]) || 0,
          technicalSkillScore: Number(m[3]) || 0,
          scoutSpiritScore: Number(m[4]) || 0,
          safetyGearScore: Number(m[5]) || 0,
          judgeNote: `Imported via QR (${stationMatch})`,
        });
      }
    }
    if (parsedEntries.length > 0) {
      return {
        kind: 'station',
        stationName: stationMatch,
        entries: parsedEntries,
        rawText: trimmed,
      };
    }
  }

  return { kind: 'text', rawText: trimmed };
}

export interface MultiStationPatrolStanding {
  unitAndPatrolName: string;
  stationsCompleted: number;
  totalPoints: number;
  averagePerStation: number;
  spiritPoints: number;
  patrolMethodPoints: number;
}

export function computeOverallDistrictStandings(
  stationJudge: StationJudgeState
): MultiStationPatrolStanding[] {
  const allMap: Record<string, StationJudgeEntry[]> = {
    ...(stationJudge.multiStationScores || {}),
    [stationJudge.activeStationName || 'Active Station']: stationJudge.entries,
  };

  const patrolAgg = new Map<string, MultiStationPatrolStanding>();
  for (const entries of Object.values(allMap)) {
    for (const e of entries) {
      const key = e.unitAndPatrolName.trim().toLowerCase();
      if (!key) continue;
      const pts =
        e.patrolMethodScore + e.technicalSkillScore + e.scoutSpiritScore + e.safetyGearScore;
      const prev = patrolAgg.get(key);
      if (!prev) {
        patrolAgg.set(key, {
          unitAndPatrolName: e.unitAndPatrolName.trim(),
          stationsCompleted: 1,
          totalPoints: pts,
          averagePerStation: pts,
          spiritPoints: e.scoutSpiritScore,
          patrolMethodPoints: e.patrolMethodScore,
        });
      } else {
        const nextStations = prev.stationsCompleted + 1;
        const nextTotal = prev.totalPoints + pts;
        patrolAgg.set(key, {
          ...prev,
          stationsCompleted: nextStations,
          totalPoints: nextTotal,
          averagePerStation: Math.round((nextTotal / nextStations) * 10) / 10,
          spiritPoints: prev.spiritPoints + e.scoutSpiritScore,
          patrolMethodPoints: prev.patrolMethodPoints + e.patrolMethodScore,
        });
      }
    }
  }

  return Array.from(patrolAgg.values()).sort(
    (a, b) => b.totalPoints - a.totalPoints || b.spiritPoints - a.spiritPoints
  );
}
