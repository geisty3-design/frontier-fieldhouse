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

export const LEGACY_DEMO_CONTACT_IDS = new Set([
  'cnt-358-pack-dec',
  'cnt-358-troop-dec',
  'cnt-585-troop-dec',
  'cnt-585-pack-nov',
  'cnt-307-pack-nov',
  'cnt-333-pack-nov',
  'cnt-358-pack-oct',
  'cnt-358-pack-sep',
  'cnt-358-troop-oct',
]);

export const LEGACY_DEMO_MILESTONE_IDS = new Set([
  'ms-bounced-followup',
  'ms-pack333-checkin',
  'ms-grace-cutoff',
  'ms-2027-effective',
  'ms-council-nonfrontier-1',
  'ms-jan-rt',
  'ms-kk-delivery',
  'ms-1',
  'ms-2',
  'ms-3',
  'ms-4',
  'ms-5',
  'ms-6',
  'ms-council',
]);

const LEGACY_DEMO_STATION_ENTRY_IDS = new Set([
  'st-358-wolf',
  'st-377-raven',
  'st-585-hawk',
]);

const LEGACY_DEMO_DISPATCH_IDS = new Set([
  'disp-358-wolf',
  'disp-377-raven',
  'disp-585-hawk',
  'disp-358-eagle',
  'disp-377-cobra',
]);

const LEGACY_DEMO_MEETING_NIGHTS = new Set([
  'Tuesdays • 6:30 PM',
  'Wednesdays • 6:30 PM',
  'Mondays • 6:30 PM',
  'Mondays • 7:00 PM',
  'Thursdays • 6:30 PM',
  'Thursdays • 7:00 PM',
]);

const LEGACY_PLACEHOLDER_RT_LOCATIONS = new Set([
  '',
  'Frontier District Roundtable • 2nd Wednesday',
  'Frontier District Roundtable Venue',
  'Frontier District Roundtable Venue (Verify Monthly Site)',
  'Frontier District Roundtable Venue (Verify Monthly Location)',
]);

export const DEFAULT_FRONTIER_RT_VENUE =
  'Christ Lutheran Church, 325 Covered Bridge Rd, Oley, PA 19547';

/**
 * Normalizes legacy localStorage/Firestore states on load and upgrades schemaVersion < 2
 * to the Clean Real-Data Baseline (stripping artificial demo contacts, milestones,
 * patrol scores, and placeholder counters while keeping real user edits & 28-family outreach).
 */
export function normalizeLegacyBoilerplate(state: FieldhouseState): FieldhouseState {
  const cleanedRtLocation = LEGACY_PLACEHOLDER_RT_LOCATIONS.has(
    (state.roundtable?.location || '').trim()
  )
    ? DEFAULT_FRONTIER_RT_VENUE
    : state.roundtable.location;

  const cleanedTrailOps = state.trailFieldOps
    ? {
        ...state.trailFieldOps,
        waypoints: state.trailFieldOps.waypoints.map((wp) =>
          wp.id === 'wp-frontier-rt' &&
          (Math.abs(wp.lat - 40.264) < 0.001 ||
            (wp.note || '').includes('Birdsboro / Exeter'))
            ? {
                ...wp,
                label: 'Frontier District Roundtable — Christ Lutheran Church',
                lat: 40.3621,
                lon: -75.7457,
                elevationFt: 380,
                note: '325 Covered Bridge Rd, Oley, PA 19547 — 6:15 PM Commissioners / 7:00 PM RT',
              }
            : wp
        ),
      }
    : state.trailFieldOps;

  const cleanedUnits = state.units.map((u) => {
    const cleanedNight = cleanMeetingNight(u.meetingNight);
    return {
      ...u,
      meetingNight:
        (state.schemaVersion || 1) < 2 && LEGACY_DEMO_MEETING_NIGHTS.has(cleanedNight)
          ? 'Set meeting night'
          : cleanedNight,
      health:
        (state.schemaVersion || 1) < 2 && (!u.updatedAt || u.updatedAt <= '2026-12-19T00:00:00.000Z')
          ? {
              membership: 3 as const,
              leadership: 3 as const,
              program: 3 as const,
              advancement: 3 as const,
              renewalReadiness: 3 as const,
            }
          : u.health,
      healthHistory: (state.schemaVersion || 1) < 2 ? [] : u.healthHistory,
      leaders: u.leaders.map((l) => ({
        ...l,
        role: cleanLeaderRole(l.role),
        name: isUnassignedLeaderName(l.name) ? '' : l.name,
      })),
    };
  });

  if ((state.schemaVersion || 1) >= 2) {
    return {
      ...state,
      roundtable: {
        ...state.roundtable,
        location: cleanedRtLocation,
      },
      trailFieldOps: cleanedTrailOps,
      units: cleanedUnits,
      contacts: (state.contacts || []).filter((c) => !LEGACY_DEMO_CONTACT_IDS.has(c.id)),
      milestones: (state.milestones || []).filter((m) => !LEGACY_DEMO_MILESTONE_IDS.has(m.id)),
    };
  }

  // Upgrade schemaVersion < 2 -> schemaVersion 2 Clean Real-Data Baseline
  const sj = state.stationJudge || DEFAULT_STATION_JUDGE;
  const hmsr = state.hmsrCamp;
  const isUntouchedHmsr =
    hmsr &&
    hmsr.youthAttendingCount === 18 &&
    hmsr.youthPartsABCount === 9 &&
    hmsr.youthPartCPhysicalCount === 5;

  const fCalc = state.fundraiserCalculator;
  const isUntouchedFundCalc =
    !fCalc ||
    (fCalc.originalGlazedDozens === 108 &&
      fCalc.specialtyAssortedDozens === 36 &&
      fCalc.givingBeanBags === 64);

  const fs = state.fieldSafety;
  const isUntouchedSafety =
    !fs || (fs.annualCampoutNights === 18 && fs.annualServiceHours === 142);

  const rec = state.commissionerRecognition;
  const isUntouchedRec =
    !rec ||
    (rec.roundtablesAttendedThisYear === 9 && rec.yptExpirationDate === '2027-09-15');

  const calc = state.outingCalculator;
  const isUntouchedCalc =
    calc &&
    calc.youthCount === 12 &&
    calc.vehicles.length === 3 &&
    calc.vehicles[0]?.id === 'veh-1';

  return {
    ...state,
    schemaVersion: 2,
    updatedAt: new Date().toISOString(),
    roundtable: {
      ...state.roundtable,
      location: cleanedRtLocation,
    },
    trailFieldOps: cleanedTrailOps,
    units: cleanedUnits,
    contacts: (state.contacts || []).filter((c) => !LEGACY_DEMO_CONTACT_IDS.has(c.id)),
    milestones: (state.milestones || []).filter((m) => !LEGACY_DEMO_MILESTONE_IDS.has(m.id)),
    districtActivities: (state.districtActivities || []).map((act) => ({
      ...act,
      patrolCount: act.patrolCount === 14 || act.patrolCount === 16 ? 0 : act.patrolCount,
    })),
    troopCampaigns: (state.troopCampaigns || []).map((camp) =>
      camp.id === 'trp-krispy-givingbean-2027' &&
      camp.currentProgressLabel === '165 Dozens • 92 Coffee/Tea Bags Logged'
        ? {
            ...camp,
            targetUnitsOrGoal: 'Set troop fundraiser goal',
            currentProgressLabel: '0 Dozens • 0 Coffee/Tea Bags Logged',
          }
        : camp
    ),
    hmsrCamp: isUntouchedHmsr
      ? {
          ...hmsr,
          youthAttendingCount: 0,
          youthPartsABCount: 0,
          youthPartCPhysicalCount: 0,
          adultsAttendingCount: 0,
          adultsPartsABCCount: 0,
        }
      : hmsr,
    outingCalculator: isUntouchedCalc
      ? {
          ...calc,
          outingName: 'Troop 377 Outing',
          youthCount: 0,
          registered21PlusLeaders: 2,
          registeredFemale21PlusLeaders: 0,
          additionalAdultDrivers: 0,
          vehicles: [],
        }
      : calc,
    fundraiserCalculator: isUntouchedFundCalc
      ? {
          originalGlazedDozens: 0,
          specialtyAssortedDozens: 0,
          givingBeanBags: 0,
          familyPickupSlotsTotal: 0,
          familyPickupSlotsCompleted: 0,
          sortingTableNotes: fCalc?.sortingTableNotes || '',
        }
      : fCalc,
    fieldSafety:
      fs && isUntouchedSafety
        ? {
            ...fs,
            annualCampoutNights: 0,
            annualServiceHours: 0,
            lastGoodTurnProject: '',
          }
        : fs,
    commissionerRecognition:
      rec && isUntouchedRec
        ? {
            ...rec,
            yptExpirationDate: '',
            basicTrainingCompletedDate: '',
            continuingEdDate: '',
            roundtablesAttendedThisYear: 0,
            unitServicePlanCheckins: {
              'pack-307': 0,
              'pack-333': 0,
              'pack-358': 0,
              'troop-358': 0,
              'pack-585': 0,
              'troop-585': 0,
            },
          }
        : rec,
    aolCrossover: state.aolCrossover
      ? {
          ...state.aolCrossover,
          packs: state.aolCrossover.packs.map((p) =>
            [5, 6, 8].includes(p.aolDenCount)
              ? {
                  ...p,
                  aolDenCount: 0,
                  troopVisitCompleted: false,
                  bridgedCount: 0,
                  targetTroopsNote: '',
                }
              : p
          ),
        }
      : undefined,
    stationJudge: {
      ...sj,
      entries: (sj.entries || []).filter((e) => !LEGACY_DEMO_STATION_ENTRY_IDS.has(e.id)),
      expectedPatrols: (sj.expectedPatrols || []).filter(
        (p) => !LEGACY_DEMO_DISPATCH_IDS.has(p.id)
      ),
    },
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
    if (LEGACY_DEMO_STATION_ENTRY_IDS.has(e.id)) continue;
    byKey.set(e.unitAndPatrolName.trim().toLowerCase(), e);
  }
  for (const re of remoteEntries) {
    if (LEGACY_DEMO_STATION_ENTRY_IDS.has(re.id)) continue;
    const key = re.unitAndPatrolName.trim().toLowerCase();
    if (!byKey.has(key) || preferRemote) {
      byKey.set(key, re);
    }
  }
  return Array.from(byKey.values());
}

/**
 * Conflict-free entity-level merge between local device state and remote cloud workspace.
 * Both sides are normalized to schemaVersion >= 2 first so legacy demo items cannot resurrect.
 */
export function mergeFieldhouseStates(
  rawLocal: FieldhouseState,
  rawRemote: FieldhouseState
): FieldhouseState {
  const local = normalizeLegacyBoilerplate(rawLocal);
  const remote = normalizeLegacyBoilerplate(rawRemote);
  const remoteHadV2 = (rawRemote.schemaVersion || 1) >= 2;
  const localHadV2 = (rawLocal.schemaVersion || 1) >= 2;
  const remoteIsNewer =
    remoteHadV2 && !localHadV2
      ? true
      : localHadV2 && !remoteHadV2
        ? false
        : (rawRemote.updatedAt || '') >= (rawLocal.updatedAt || '');
  const primary = remoteIsNewer ? remote : local;

  const mergedUnits: FrontierUnit[] = mergeByIdWithTimestamp(
    local.units,
    remote.units,
    remoteIsNewer
  );

  const mergedContacts: UnitContactEntry[] = mergeByIdWithTimestamp(
    local.contacts.filter((c) => !LEGACY_DEMO_CONTACT_IDS.has(c.id)),
    remote.contacts.filter((c) => !LEGACY_DEMO_CONTACT_IDS.has(c.id)),
    remoteIsNewer
  ).sort((a, b) => (b.contactDate || '').localeCompare(a.contactDate || ''));

  const mergedMilestones = mergeByIdWithTimestamp(
    local.milestones.filter((m) => !LEGACY_DEMO_MILESTONE_IDS.has(m.id)),
    remote.milestones.filter((m) => !LEGACY_DEMO_MILESTONE_IDS.has(m.id)),
    remoteIsNewer
  ).sort((a, b) => (a.date || '').localeCompare(b.date || ''));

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
    schemaVersion: 2,
    units: mergedUnits,
    contacts: mergedContacts,
    milestones: mergedMilestones,
    districtActivities: mergedActivities,
    troopCampaigns: mergedCampaigns,
    aolCrossover: primary.aolCrossover || local.aolCrossover || remote.aolCrossover,
    trailFieldOps: primary.trailFieldOps || local.trailFieldOps || remote.trailFieldOps,
    fieldCommandV360:
      primary.fieldCommandV360 || local.fieldCommandV360 || remote.fieldCommandV360,
    fieldOpsV370: primary.fieldOpsV370 || local.fieldOpsV370 || remote.fieldOpsV370,
    dreambeansBridge:
      primary.dreambeansBridge || local.dreambeansBridge || remote.dreambeansBridge
        ? {
            ...(local.dreambeansBridge || remote.dreambeansBridge || primary.dreambeansBridge!),
            ...(primary.dreambeansBridge || {}),
            capturedBeans: mergeByIdWithTimestamp(
              local.dreambeansBridge?.capturedBeans || [],
              remote.dreambeansBridge?.capturedBeans || [],
              remoteIsNewer
            ),
          }
        : undefined,
    flagshipV390: primary.flagshipV390 || local.flagshipV390 || remote.flagshipV390,
    platformV400:
      primary.platformV400 || local.platformV400 || remote.platformV400
        ? {
            ...(local.platformV400 || remote.platformV400 || primary.platformV400!),
            ...(primary.platformV400 || {}),
            unitServicePlanGoals: mergeByIdWithTimestamp(
              local.platformV400?.unitServicePlanGoals || [],
              remote.platformV400?.unitServicePlanGoals || [],
              remoteIsNewer
            ),
            checkpoints: mergeByIdWithTimestamp(
              (local.platformV400?.checkpoints || []).map((c) => ({
                ...c,
                updatedAt: c.createdAt,
              })),
              (remote.platformV400?.checkpoints || []).map((c) => ({
                ...c,
                updatedAt: c.createdAt,
              })),
              remoteIsNewer
            )
              .sort((a, b) => (b.createdAt || '').localeCompare(a.createdAt || ''))
              .slice(0, 12),
          }
        : undefined,
    districtOpsV410:
      primary.districtOpsV410 || local.districtOpsV410 || remote.districtOpsV410
        ? {
            ...(local.districtOpsV410 || remote.districtOpsV410 || primary.districtOpsV410!),
            ...(primary.districtOpsV410 || {}),
            unitMetaOverrides: {
              ...(local.districtOpsV410?.unitMetaOverrides || {}),
              ...(remote.districtOpsV410?.unitMetaOverrides || {}),
              ...(primary.districtOpsV410?.unitMetaOverrides || {}),
            },
            rtAttendanceHistoryByMonth: {
              ...(local.districtOpsV410?.rtAttendanceHistoryByMonth || {}),
              ...(remote.districtOpsV410?.rtAttendanceHistoryByMonth || {}),
              ...(primary.districtOpsV410?.rtAttendanceHistoryByMonth || {}),
            },
            volunteerRecognitionLog: mergeByIdWithTimestamp(
              local.districtOpsV410?.volunteerRecognitionLog || [],
              remote.districtOpsV410?.volunteerRecognitionLog || [],
              remoteIsNewer
            ).sort((a, b) => (b.date || '').localeCompare(a.date || '')),
          }
        : undefined,
    fieldOpsV430:
      primary.fieldOpsV430 || local.fieldOpsV430 || remote.fieldOpsV430
        ? {
            ...(local.fieldOpsV430 || remote.fieldOpsV430 || primary.fieldOpsV430!),
            ...(primary.fieldOpsV430 || {}),
            corTriageByUnit: {
              ...(local.fieldOpsV430?.corTriageByUnit || {}),
              ...(remote.fieldOpsV430?.corTriageByUnit || {}),
              ...(primary.fieldOpsV430?.corTriageByUnit || {}),
            },
            eapIncidentChecks: {
              ...(local.fieldOpsV430?.eapIncidentChecks || {}),
              ...(remote.fieldOpsV430?.eapIncidentChecks || {}),
              ...(primary.fieldOpsV430?.eapIncidentChecks || {}),
            },
          }
        : undefined,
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
