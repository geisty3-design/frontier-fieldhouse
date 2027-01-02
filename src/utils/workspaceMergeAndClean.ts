import {
  ChecklistItem,
  DistrictActivityCard,
  FieldhouseState,
  FrontierUnit,
  OfficialUnitMetricsSnapshot,
  StationJudgeEntry,
  StationJudgeState,
  TroopEventCampaign,
  TrustedLeaderSender,
  UnitContactEntry,
} from '../types';
import { createInitialSeedState } from '../seedData';
import { DEFAULT_STATION_JUDGE } from './v220DefaultsAndHelpers';
import { normalizeLeaderEmail, resolveWave1Onboarding } from './wave1OnboardingSuite';

const BOILERPLATE_LEADER_PATTERNS = [
  /tap edit to set name/i,
  /placeholder/i,
  /edit after visit/i,
  /tap roster to edit/i,
];

const BOILERPLATE_MEETING_PATTERNS = [
  /\s*\(editable[^)]*\)/gi,
  /\s*\(verify[^)]*\)/gi,
  /^set meeting night$/i,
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
 * v4.5.0 Clean-Slate Baseline (schemaVersion 3):
 * Any stored state with schemaVersion < 3 is reset to a 100% blank clean slate
 * so only data explicitly entered by Chad or synced from his Gmail / Google Calendar exists.
 */
export function normalizeLegacyBoilerplate(state: FieldhouseState): FieldhouseState {
  if ((state.schemaVersion || 1) < 3) {
    const fresh = createInitialSeedState();
    return {
      ...fresh,
      schemaVersion: 3,
      frontierOnlyFilter:
        typeof state.frontierOnlyFilter === 'boolean'
          ? state.frontierOnlyFilter
          : fresh.frontierOnlyFilter,
      privacyBlurMode: Boolean(state.privacyBlurMode),
      profileOverride: state.profileOverride || fresh.profileOverride,
      updatedAt: new Date().toISOString(),
    };
  }

  const cleanedRtLocation = LEGACY_PLACEHOLDER_RT_LOCATIONS.has(
    (state.roundtable?.location || '').trim()
  )
    ? DEFAULT_FRONTIER_RT_VENUE
    : state.roundtable.location;

  const w1 = resolveWave1Onboarding(state);
  const deletedSet = new Set(w1.deletedContactIds);

  const cleanedUnits = state.units.map((u) => ({
    ...u,
    unitMetrics: {
      training: (u.unitMetrics?.training || '').trim(),
      size: (u.unitMetrics?.size || '').trim(),
      growth: (u.unitMetrics?.growth || '').trim(),
      advancementsLeadership: (u.unitMetrics?.advancementsLeadership || '').trim(),
      outdoorSuperActivity: (u.unitMetrics?.outdoorSuperActivity || '').trim(),
      retention: (u.unitMetrics?.retention || '').trim(),
    },
    unitMetricsHistory: Array.isArray(u.unitMetricsHistory)
      ? u.unitMetricsHistory.map((snap) => ({
          id: snap.id || `ums-${u.id}-${snap.recordedDate}`,
          recordedDate: (snap.recordedDate || '').trim(),
          metrics: {
            training: (snap.metrics?.training || '').trim(),
            size: (snap.metrics?.size || '').trim(),
            growth: (snap.metrics?.growth || '').trim(),
            advancementsLeadership: (snap.metrics?.advancementsLeadership || '').trim(),
            outdoorSuperActivity: (snap.metrics?.outdoorSuperActivity || '').trim(),
            retention: (snap.metrics?.retention || '').trim(),
          },
          note: snap.note?.trim() || undefined,
        }))
      : [],
    meetingNight: cleanMeetingNight(u.meetingNight),
    leaders: u.leaders.map((l) => ({
      ...l,
      role: cleanLeaderRole(l.role),
      name: isUnassignedLeaderName(l.name) ? '' : l.name,
    })),
  }));

  return {
    ...state,
    schemaVersion: 3,
    roundtable: {
      ...state.roundtable,
      location: cleanedRtLocation,
    },
    units: cleanedUnits,
    contacts: (state.contacts || []).filter(
      (c) => !LEGACY_DEMO_CONTACT_IDS.has(c.id) && !deletedSet.has(c.id)
    ),
    milestones: (state.milestones || []).filter((m) => !LEGACY_DEMO_MILESTONE_IDS.has(m.id)),
    wave1Onboarding: w1,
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
 * Enforces schemaVersion >= 3 so pre-v4.5.0 pre-seeded data never merges back in.
 */
export function mergeFieldhouseStates(
  rawLocal: FieldhouseState,
  rawRemote: FieldhouseState
): FieldhouseState {
  const remoteHadV3 = (rawRemote.schemaVersion || 1) >= 3;
  const localHadV3 = (rawLocal.schemaVersion || 1) >= 3;
  if (localHadV3 && !remoteHadV3) {
    return normalizeLegacyBoilerplate(rawLocal);
  }
  if (remoteHadV3 && !localHadV3) {
    return normalizeLegacyBoilerplate(rawRemote);
  }
  if (!localHadV3 && !remoteHadV3) {
    return normalizeLegacyBoilerplate(rawLocal);
  }

  const local = normalizeLegacyBoilerplate(rawLocal);
  const remote = normalizeLegacyBoilerplate(rawRemote);
  const remoteIsNewer = (rawRemote.updatedAt || '') >= (rawLocal.updatedAt || '');
  const primary = remoteIsNewer ? remote : local;
  void DEFAULT_STATION_JUDGE;

  const localW1 = resolveWave1Onboarding(local);
  const remoteW1 = resolveWave1Onboarding(remote);
  const mergedDeletedContactIds = Array.from(
    new Set([...localW1.deletedContactIds, ...remoteW1.deletedContactIds])
  );
  const deletedContactSet = new Set(mergedDeletedContactIds);
  const mergedImportedSyncKeys = Array.from(
    new Set([...localW1.importedSyncKeys, ...remoteW1.importedSyncKeys])
  );

  const trustedMap = new Map<string, TrustedLeaderSender>();
  for (const s of localW1.trustedLeaderSenders) {
    const key = normalizeLeaderEmail(s.email);
    if (key) trustedMap.set(key, s);
  }
  for (const rs of remoteW1.trustedLeaderSenders) {
    const key = normalizeLeaderEmail(rs.email);
    if (!key) continue;
    const existing = trustedMap.get(key);
    if (!existing || (rs.updatedAt || '') > (existing.updatedAt || '')) {
      trustedMap.set(key, rs);
    }
  }

  const baseMergedUnits: FrontierUnit[] = mergeByIdWithTimestamp(
    local.units,
    remote.units,
    remoteIsNewer
  );

  const mergedUnits: FrontierUnit[] = baseMergedUnits.map((u) => {
    const lUnit = local.units.find((x) => x.id === u.id);
    const rUnit = remote.units.find((x) => x.id === u.id);
    // If the winning unit was explicitly cleared to 0 metrics and empty history, keep it empty
    if ((u.unitMetricsHistory || []).length === 0 && (u.updatedAt || '') > '') {
      const loser = u === rUnit ? lUnit : rUnit;
      if (loser && (u.updatedAt || '') > (loser.updatedAt || '')) {
        return u;
      }
    }
    const snapMap = new Map<string, OfficialUnitMetricsSnapshot>();
    for (const s of lUnit?.unitMetricsHistory || []) snapMap.set(s.id, s);
    for (const s of rUnit?.unitMetricsHistory || []) snapMap.set(s.id, s);
    return {
      ...u,
      unitMetricsHistory: Array.from(snapMap.values())
        .sort((a, b) => (b.recordedDate || '').localeCompare(a.recordedDate || ''))
        .slice(0, 24),
    };
  });

  const mergedContacts: UnitContactEntry[] = mergeByIdWithTimestamp(
    local.contacts.filter((c) => !LEGACY_DEMO_CONTACT_IDS.has(c.id) && !deletedContactSet.has(c.id)),
    remote.contacts.filter((c) => !LEGACY_DEMO_CONTACT_IDS.has(c.id) && !deletedContactSet.has(c.id)),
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
    schemaVersion: 3,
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
    wave1Onboarding: {
      trustedLeaderSenders: Array.from(trustedMap.values()).slice(0, 120),
      importedSyncKeys: mergedImportedSyncKeys.slice(-500),
      deletedContactIds: mergedDeletedContactIds.slice(-500),
    },
    wave3Operations:
      primary.wave3Operations || local.wave3Operations || remote.wave3Operations
        ? {
            ...(local.wave3Operations || remote.wave3Operations || primary.wave3Operations!),
            ...(primary.wave3Operations || {}),
            aolBridgeByPack: {
              ...(local.wave3Operations?.aolBridgeByPack || {}),
              ...(remote.wave3Operations?.aolBridgeByPack || {}),
              ...(primary.wave3Operations?.aolBridgeByPack || {}),
            },
          }
        : undefined,
    wave4Operations:
      primary.wave4Operations || local.wave4Operations || remote.wave4Operations
        ? (() => {
            const fallbackW4 =
              (local.wave4Operations || remote.wave4Operations || primary.wave4Operations)!;
            return {
              ...fallbackW4,
              ...(primary.wave4Operations || {}),
              hmsrDailyAdultCoverage: {
                ...fallbackW4.hmsrDailyAdultCoverage,
                ...(local.wave4Operations?.hmsrDailyAdultCoverage || {}),
                ...(remote.wave4Operations?.hmsrDailyAdultCoverage || {}),
                ...(primary.wave4Operations?.hmsrDailyAdultCoverage || {}),
              },
            };
          })()
        : undefined,
    wave5Operations:
      primary.wave5Operations || local.wave5Operations || remote.wave5Operations
        ? {
            ...(local.wave5Operations || remote.wave5Operations || primary.wave5Operations!),
            ...(primary.wave5Operations || {}),
            unitPlansByUnit: {
              ...(local.wave5Operations?.unitPlansByUnit || {}),
              ...(remote.wave5Operations?.unitPlansByUnit || {}),
              ...(primary.wave5Operations?.unitPlansByUnit || {}),
            },
            districtEventStaffRoster: mergeByIdWithTimestamp(
              local.wave5Operations?.districtEventStaffRoster || [],
              remote.wave5Operations?.districtEventStaffRoster || [],
              remoteIsNewer
            ),
            fundraiserSettlement:
              primary.wave5Operations?.fundraiserSettlement ||
              local.wave5Operations?.fundraiserSettlement ||
              remote.wave5Operations?.fundraiserSettlement || {
                glazedSellPrice: 0,
                glazedWholesaleCost: 0,
                assortedSellPrice: 0,
                assortedWholesaleCost: 0,
                coffeeSellPrice: 0,
                coffeeWholesaleCost: 0,
                supplyAndDeliveryExpense: 0,
                vendorInvoicePaid: false,
                treasurerDepositVerified: false,
                settlementNote: '',
              },
            postOutingGearTriage:
              primary.wave5Operations?.postOutingGearTriage ||
              local.wave5Operations?.postOutingGearTriage ||
              remote.wave5Operations?.postOutingGearTriage || {
                wetTentsDryingCount: 0,
                stoveOrLanternRepairCount: 0,
                consumablesRestockNote: '',
                assignedQmPatrolNote: '',
                allBinsReturnedVerified: false,
              },
          }
        : undefined,
    wave6Operations:
      primary.wave6Operations || local.wave6Operations || remote.wave6Operations
        ? (() => {
            const fallbackW6 =
              (local.wave6Operations || remote.wave6Operations || primary.wave6Operations)!;
            return {
              ...fallbackW6,
              ...(primary.wave6Operations || {}),
              unitRecruitmentAndOutdoorByUnit: {
                ...(local.wave6Operations?.unitRecruitmentAndOutdoorByUnit || {}),
                ...(remote.wave6Operations?.unitRecruitmentAndOutdoorByUnit || {}),
                ...(primary.wave6Operations?.unitRecruitmentAndOutdoorByUnit || {}),
              },
              rtBreakoutRunOfShow:
                primary.wave6Operations?.rtBreakoutRunOfShow ||
                local.wave6Operations?.rtBreakoutRunOfShow ||
                remote.wave6Operations?.rtBreakoutRunOfShow ||
                fallbackW6.rtBreakoutRunOfShow,
              districtEventContingency:
                primary.wave6Operations?.districtEventContingency ||
                local.wave6Operations?.districtEventContingency ||
                remote.wave6Operations?.districtEventContingency ||
                fallbackW6.districtEventContingency,
              troop377Hospitality:
                primary.wave6Operations?.troop377Hospitality ||
                local.wave6Operations?.troop377Hospitality ||
                remote.wave6Operations?.troop377Hospitality ||
                fallbackW6.troop377Hospitality,
              troop377NewScoutOnboarding:
                primary.wave6Operations?.troop377NewScoutOnboarding ||
                local.wave6Operations?.troop377NewScoutOnboarding ||
                remote.wave6Operations?.troop377NewScoutOnboarding ||
                fallbackW6.troop377NewScoutOnboarding,
            };
          })()
        : undefined,
    wave7Operations:
      primary.wave7Operations || local.wave7Operations || remote.wave7Operations
        ? (() => {
            const fallbackW7 =
              (local.wave7Operations || remote.wave7Operations || primary.wave7Operations)!;
            return {
              ...fallbackW7,
              ...(primary.wave7Operations || {}),
              unitAdvancementAndCharterByUnit: {
                ...(local.wave7Operations?.unitAdvancementAndCharterByUnit || {}),
                ...(remote.wave7Operations?.unitAdvancementAndCharterByUnit || {}),
                ...(primary.wave7Operations?.unitAdvancementAndCharterByUnit || {}),
              },
              dcHuddleActions: mergeByIdWithTimestamp(
                local.wave7Operations?.dcHuddleActions || [],
                remote.wave7Operations?.dcHuddleActions || [],
                remoteIsNewer
              ),
              districtEventAfterAction:
                primary.wave7Operations?.districtEventAfterAction ||
                local.wave7Operations?.districtEventAfterAction ||
                remote.wave7Operations?.districtEventAfterAction ||
                fallbackW7.districtEventAfterAction,
              troop377ServiceProjects: mergeByIdWithTimestamp(
                local.wave7Operations?.troop377ServiceProjects || [],
                remote.wave7Operations?.troop377ServiceProjects || [],
                remoteIsNewer
              ),
              troop377CommissarySafety:
                primary.wave7Operations?.troop377CommissarySafety ||
                local.wave7Operations?.troop377CommissarySafety ||
                remote.wave7Operations?.troop377CommissarySafety ||
                fallbackW7.troop377CommissarySafety,
            };
          })()
        : undefined,
    wave8Operations:
      primary.wave8Operations || local.wave8Operations || remote.wave8Operations
        ? (() => {
            const fallbackW8 =
              (local.wave8Operations || remote.wave8Operations || primary.wave8Operations)!;
            return {
              ...fallbackW8,
              ...(primary.wave8Operations || {}),
              unitRetentionByUnit: {
                ...(local.wave8Operations?.unitRetentionByUnit || {}),
                ...(remote.wave8Operations?.unitRetentionByUnit || {}),
                ...(primary.wave8Operations?.unitRetentionByUnit || {}),
              },
              siblingBridgesByKey: {
                ...(local.wave8Operations?.siblingBridgesByKey || {}),
                ...(remote.wave8Operations?.siblingBridgesByKey || {}),
                ...(primary.wave8Operations?.siblingBridgesByKey || {}),
              },
              rtGuestSpeakers: mergeByIdWithTimestamp(
                local.wave8Operations?.rtGuestSpeakers || [],
                remote.wave8Operations?.rtGuestSpeakers || [],
                remoteIsNewer
              ),
              districtEventBudgetAndPatches:
                primary.wave8Operations?.districtEventBudgetAndPatches ||
                local.wave8Operations?.districtEventBudgetAndPatches ||
                remote.wave8Operations?.districtEventBudgetAndPatches ||
                fallbackW8.districtEventBudgetAndPatches,
              troop377BoothChecklist:
                primary.wave8Operations?.troop377BoothChecklist ||
                local.wave8Operations?.troop377BoothChecklist ||
                remote.wave8Operations?.troop377BoothChecklist ||
                fallbackW8.troop377BoothChecklist,
              troop377HmsrSwimAndDietary:
                primary.wave8Operations?.troop377HmsrSwimAndDietary ||
                local.wave8Operations?.troop377HmsrSwimAndDietary ||
                remote.wave8Operations?.troop377HmsrSwimAndDietary ||
                fallbackW8.troop377HmsrSwimAndDietary,
            };
          })()
        : undefined,
    wave9Operations:
      primary.wave9Operations || local.wave9Operations || remote.wave9Operations
        ? (() => {
            const fallbackW9 =
              (local.wave9Operations || remote.wave9Operations || primary.wave9Operations)!;
            const baseTriage =
              primary.wave9Operations?.frontier44Triage ||
              local.wave9Operations?.frontier44Triage ||
              remote.wave9Operations?.frontier44Triage ||
              fallbackW9.frontier44Triage;
            const unionPriorityCodes = Array.from(
              new Set([
                ...(local.wave9Operations?.frontier44Triage?.priorityUnitCodes || []),
                ...(remote.wave9Operations?.frontier44Triage?.priorityUnitCodes || []),
              ])
            );
            return {
              ...fallbackW9,
              ...(primary.wave9Operations || {}),
              unitTrainingAndCadenceByUnit: {
                ...(local.wave9Operations?.unitTrainingAndCadenceByUnit || {}),
                ...(remote.wave9Operations?.unitTrainingAndCadenceByUnit || {}),
                ...(primary.wave9Operations?.unitTrainingAndCadenceByUnit || {}),
              },
              frontier44Triage: {
                ...baseTriage,
                priorityUnitCodes: unionPriorityCodes,
              },
              districtEventCommsAndGate:
                primary.wave9Operations?.districtEventCommsAndGate ||
                local.wave9Operations?.districtEventCommsAndGate ||
                remote.wave9Operations?.districtEventCommsAndGate ||
                fallbackW9.districtEventCommsAndGate,
              troop377TrailerSafety:
                primary.wave9Operations?.troop377TrailerSafety ||
                local.wave9Operations?.troop377TrailerSafety ||
                remote.wave9Operations?.troop377TrailerSafety ||
                fallbackW9.troop377TrailerSafety,
              troop377EagleSupport:
                primary.wave9Operations?.troop377EagleSupport ||
                local.wave9Operations?.troop377EagleSupport ||
                remote.wave9Operations?.troop377EagleSupport ||
                fallbackW9.troop377EagleSupport,
            };
          })()
        : undefined,
    wave10Operations:
      primary.wave10Operations || local.wave10Operations || remote.wave10Operations
        ? (() => {
            const fallbackW10 =
              (local.wave10Operations ||
                remote.wave10Operations ||
                primary.wave10Operations)!;
            return {
              ...fallbackW10,
              ...(primary.wave10Operations || {}),
              unitAnnualCapstoneByUnit: {
                ...(local.wave10Operations?.unitAnnualCapstoneByUnit || {}),
                ...(remote.wave10Operations?.unitAnnualCapstoneByUnit || {}),
                ...(primary.wave10Operations?.unitAnnualCapstoneByUnit || {}),
              },
              commissionerAnnualCapstone:
                primary.wave10Operations?.commissionerAnnualCapstone ||
                local.wave10Operations?.commissionerAnnualCapstone ||
                remote.wave10Operations?.commissionerAnnualCapstone ||
                fallbackW10.commissionerAnnualCapstone,
              rtAnnualThemes: mergeByIdWithTimestamp(
                local.wave10Operations?.rtAnnualThemes || [],
                remote.wave10Operations?.rtAnnualThemes || [],
                remoteIsNewer
              ),
              districtEventGearLocker:
                primary.wave10Operations?.districtEventGearLocker ||
                local.wave10Operations?.districtEventGearLocker ||
                remote.wave10Operations?.districtEventGearLocker ||
                fallbackW10.districtEventGearLocker,
              troop377CourtOfHonor:
                primary.wave10Operations?.troop377CourtOfHonor ||
                local.wave10Operations?.troop377CourtOfHonor ||
                remote.wave10Operations?.troop377CourtOfHonor ||
                fallbackW10.troop377CourtOfHonor,
              troop377HealthBinder:
                primary.wave10Operations?.troop377HealthBinder ||
                local.wave10Operations?.troop377HealthBinder ||
                remote.wave10Operations?.troop377HealthBinder ||
                fallbackW10.troop377HealthBinder,
            };
          })()
        : undefined,
    season2Wave1Operations:
      primary.season2Wave1Operations ||
      local.season2Wave1Operations ||
      remote.season2Wave1Operations
        ? (() => {
            const fallbackS2W1 =
              (local.season2Wave1Operations ||
                remote.season2Wave1Operations ||
                primary.season2Wave1Operations)!;
            return {
              ...fallbackS2W1,
              ...(primary.season2Wave1Operations || {}),
              visitScratchpad:
                primary.season2Wave1Operations?.visitScratchpad ||
                local.season2Wave1Operations?.visitScratchpad ||
                remote.season2Wave1Operations?.visitScratchpad ||
                fallbackS2W1.visitScratchpad,
              meetingObservationsByUnit: {
                ...(local.season2Wave1Operations?.meetingObservationsByUnit ||
                  {}),
                ...(remote.season2Wave1Operations?.meetingObservationsByUnit ||
                  {}),
                ...(primary.season2Wave1Operations?.meetingObservationsByUnit ||
                  {}),
              },
              rtMonthlyAttendanceHistory: mergeByIdWithTimestamp(
                local.season2Wave1Operations?.rtMonthlyAttendanceHistory || [],
                remote.season2Wave1Operations?.rtMonthlyAttendanceHistory || [],
                remoteIsNewer
              ),
              troop377ParentInfoSheet:
                primary.season2Wave1Operations?.troop377ParentInfoSheet ||
                local.season2Wave1Operations?.troop377ParentInfoSheet ||
                remote.season2Wave1Operations?.troop377ParentInfoSheet ||
                fallbackS2W1.troop377ParentInfoSheet,
            };
          })()
        : undefined,
    season2Wave2Operations:
      local.season2Wave2Operations || remote.season2Wave2Operations
        ? (() => {
            const fallbackUnits: Record<string, import('../types').UnitSeasonalCadenceForecastPlan> = {};
            for (const uid of [
              'pack-307',
              'pack-333',
              'pack-358',
              'troop-358',
              'pack-585',
              'troop-585',
            ]) {
              fallbackUnits[uid] = {
                unitId: uid,
                seasonalPriorityFocus: '',
                targetNextVisitMonth: '',
                plannedAdditionalContacts90d: 0,
                feb2028CommonCycleAligned: false,
              };
            }
            return {
              unitSeasonalForecastByUnit: {
                ...fallbackUnits,
                ...(local.season2Wave2Operations?.unitSeasonalForecastByUnit ||
                  {}),
                ...(remote.season2Wave2Operations?.unitSeasonalForecastByUnit ||
                  {}),
                ...(primary.season2Wave2Operations?.unitSeasonalForecastByUnit ||
                  {}),
              },
              districtMomentumTargets:
                primary.season2Wave2Operations?.districtMomentumTargets ||
                local.season2Wave2Operations?.districtMomentumTargets ||
                remote.season2Wave2Operations?.districtMomentumTargets || {
                  springRecruitingPacksTargetCount: 0,
                  summerCampTroopsTargetCount: 0,
                  targetRtTurnoutUnitsCount: 0,
                  seasonalDistrictFocusNote: '',
                },
              districtEventCapacityForecast:
                primary.season2Wave2Operations?.districtEventCapacityForecast ||
                local.season2Wave2Operations?.districtEventCapacityForecast ||
                remote.season2Wave2Operations?.districtEventCapacityForecast || {
                  eventTitle: '',
                  priorYearYouthCount: 0,
                  priorYearPatrolsOrDensCount: 0,
                  expectedGrowthPct: 0,
                  targetPatrolsPerStation: 2,
                },
              troop377SeasonalRunway:
                primary.season2Wave2Operations?.troop377SeasonalRunway ||
                local.season2Wave2Operations?.troop377SeasonalRunway ||
                remote.season2Wave2Operations?.troop377SeasonalRunway || {
                  activeYouthRosterCount: 0,
                  projectedOutingTurnoutPct: 0,
                  plannedCampoutsNext6Months: 0,
                  estimatedSubsidyPerScoutPerCampoutDollars: 0,
                  targetSummerCampReserveDollars: 0,
                  currentEventReserveDollars: 0,
                  treasurerRunwayNote: '',
                },
            };
          })()
        : undefined,
    season2Wave3Operations:
      local.season2Wave3Operations || remote.season2Wave3Operations
        ? (() => {
            const fallbackProg: Record<string, import('../types').CubPackProgramAndCrossoverPlan> = {};
            for (const uid of [
              'pack-307',
              'pack-333',
              'pack-358',
              'troop-358',
              'pack-585',
              'troop-585',
            ]) {
              fallbackProg[uid] = {
                unitId: uid,
                activeDensOrPatrolsCount: 0,
                balooOrIolsTrainedAdultsCount: 0,
                pinewoodOrShakedownPlanned: false,
                blueAndGoldOrCrossoverPlanned: false,
                summertimeOutdoorTrackReady: false,
                programCoachingHighlightNote: '',
              };
            }
            const fallbackAol: Record<string, import('../types').PackAolRetentionMatchPlan> = {};
            for (const pid of ['pack-307', 'pack-333', 'pack-358', 'pack-585']) {
              fallbackAol[pid] = {
                unitId: pid,
                graduatingAolCount: 0,
                committedToTroopCount: 0,
                undecidedFamiliesCount: 0,
                troopCampoutOrMeetingVisited: false,
                myScoutingTransferWalkthroughDone: false,
                targetTroopCodesNote: '',
              };
            }
            return {
              unitProgramCoachingByUnit: {
                ...fallbackProg,
                ...(local.season2Wave3Operations?.unitProgramCoachingByUnit || {}),
                ...(remote.season2Wave3Operations?.unitProgramCoachingByUnit || {}),
                ...(primary.season2Wave3Operations?.unitProgramCoachingByUnit || {}),
              },
              packAolRetentionByPack: {
                ...fallbackAol,
                ...(local.season2Wave3Operations?.packAolRetentionByPack || {}),
                ...(remote.season2Wave3Operations?.packAolRetentionByPack || {}),
                ...(primary.season2Wave3Operations?.packAolRetentionByPack || {}),
              },
              rtCubBreakoutClinic:
                primary.season2Wave3Operations?.rtCubBreakoutClinic ||
                local.season2Wave3Operations?.rtCubBreakoutClinic ||
                remote.season2Wave3Operations?.rtCubBreakoutClinic || {
                  featuredRankOrAdventureFocus: '',
                  cubBreakoutFacilitatorAdult: '',
                  handsOnPropOrCraftReady: false,
                  balooAndDayCampDatesAnnounced: false,
                  aolTroopOpenHouseFlyerShared: false,
                  takeHomeLeaderTipNote: '',
                },
              districtCubFamilyEvent:
                primary.season2Wave3Operations?.districtCubFamilyEvent ||
                local.season2Wave3Operations?.districtCubFamilyEvent ||
                remote.season2Wave3Operations?.districtCubFamilyEvent || {
                  cubEventTitle: '',
                  eventDate: '',
                  registeredCubPacksCount: 0,
                  estimatedCubYouthCount: 0,
                  balooOrRangeCertVerified: false,
                  scaleTrackOrGearTested: false,
                  familyWelcomeAndJoinTableReady: false,
                },
              troop377AolOpenHouse:
                primary.season2Wave3Operations?.troop377AolOpenHouse ||
                local.season2Wave3Operations?.troop377AolOpenHouse ||
                remote.season2Wave3Operations?.troop377AolOpenHouse || {
                  openHouseDate: '',
                  invitedPackCodesNote: '',
                  expectedVisitingAolCount: 0,
                  youthTroopGuidesAndSplAssigned: false,
                  handsOnSkillStationReady: false,
                  parentQaAndGearDisplayReady: false,
                  hostLeadAdult: 'Chad Geist',
                },
            };
          })()
        : undefined,
    season2Wave4Operations:
      local.season2Wave4Operations || remote.season2Wave4Operations
        ? (() => {
            const fallbackOutdoor: Record<
              string,
              import('../types').UnitOutdoorCamporeeReadinessPlan
            > = {};
            for (const uid of [
              'pack-307',
              'pack-333',
              'pack-358',
              'troop-358',
              'pack-585',
              'troop-585',
            ]) {
              fallbackOutdoor[uid] = {
                unitId: uid,
                registeredForNextDistrictEvent: false,
                sledsOrPatrolsEnteredCount: 0,
                coldOrWetWeatherShakedownDone: false,
                twoDeepOutdoorAdultsConfirmed: false,
                outdoorCoachingNote: '',
              };
            }
            return {
              unitOutdoorReadinessByUnit: {
                ...fallbackOutdoor,
                ...(local.season2Wave4Operations?.unitOutdoorReadinessByUnit || {}),
                ...(remote.season2Wave4Operations?.unitOutdoorReadinessByUnit || {}),
                ...(primary.season2Wave4Operations?.unitOutdoorReadinessByUnit || {}),
              },
              klondikeSledInspection:
                primary.season2Wave4Operations?.klondikeSledInspection ||
                local.season2Wave4Operations?.klondikeSledInspection ||
                remote.season2Wave4Operations?.klondikeSledInspection || {
                  eventTitle: '',
                  sledsInspectedCount: 0,
                  sledsPassedFullGearCount: 0,
                  tenEssentialsVerified: false,
                  sledBrakeAndTowRopeSafe: false,
                  patrolFirstAidAndBlanketVerified: false,
                  drySocksAndSpareGlovesVerified: false,
                  chiefInspectorAdult: '',
                  inspectionHighlightsNote: '',
                },
              coldWeatherSafety:
                primary.season2Wave4Operations?.coldWeatherSafety ||
                local.season2Wave4Operations?.coldWeatherSafety ||
                remote.season2Wave4Operations?.coldWeatherSafety || {
                  hasWeatherReading: false,
                  ambientTempF: 32,
                  windMph: 10,
                  warmingStationsActiveCount: 0,
                  hotBrothHydrationReady: false,
                  buddyCheckIntervalMinutes: 0,
                  warmingStationLeadAdult: '',
                  coldWeatherAdvisoryNote: '',
                },
              offlineRadioRelay:
                primary.season2Wave4Operations?.offlineRadioRelay ||
                local.season2Wave4Operations?.offlineRadioRelay ||
                remote.season2Wave4Operations?.offlineRadioRelay || {
                  venuePresetId: 'hmsr',
                  primaryCommandChannelNote: '',
                  medicalSafetyChannelNote: '',
                  parkingGateChannelNote: '',
                  knownCellDeadZonesNote: '',
                  scheduledRadioCheckTimesNote: '',
                  netControlAdult: '',
                },
              rtOutdoorPromoTracker:
                primary.season2Wave4Operations?.rtOutdoorPromoTracker ||
                local.season2Wave4Operations?.rtOutdoorPromoTracker ||
                remote.season2Wave4Operations?.rtOutdoorPromoTracker || {
                  featuredOutdoorEventTitle: '',
                  earlyBirdCutoffDate: '',
                  registeredFrontierPacksCount: 0,
                  registeredFrontierTroopsCount: 0,
                  promoDisplayAndLeaderGuideAtRt: false,
                  outdoorPromoLeadAdult: '',
                },
              troop377CampsiteDuty:
                primary.season2Wave4Operations?.troop377CampsiteDuty ||
                local.season2Wave4Operations?.troop377CampsiteDuty ||
                remote.season2Wave4Operations?.troop377CampsiteDuty || {
                  campsiteOrCabinName: '',
                  activePatrolsCount: 0,
                  youthTentsCount: 0,
                  adultSoloTentsCount: 0,
                  waterAndWoodPatrolNote: '',
                  cookAndCleanKpPatrolNote: '',
                  bearBagAndSumpVerified: false,
                  separateAdultYouthTentingVerified: false,
                  twoYearAgeGapYouthTentingVerified: false,
                  campsiteLeadAdult: 'Chad Geist',
                },
            };
          })()
        : undefined,
    season2Wave5Operations:
      local.season2Wave5Operations || remote.season2Wave5Operations
        ? {
            activeMissionMode:
              primary.season2Wave5Operations?.activeMissionMode ||
              local.season2Wave5Operations?.activeMissionMode ||
              remote.season2Wave5Operations?.activeMissionMode ||
              'auto',
            commandCenterExpanded: Boolean(
              primary.season2Wave5Operations?.commandCenterExpanded
            ),
            pinnedPriorities: mergeByIdWithTimestamp(
              local.season2Wave5Operations?.pinnedPriorities || [],
              remote.season2Wave5Operations?.pinnedPriorities || [],
              remoteIsNewer
            ),
            dismissedAutoPriorityIds: Array.from(
              new Set([
                ...(local.season2Wave5Operations?.dismissedAutoPriorityIds || []),
                ...(remote.season2Wave5Operations?.dismissedAutoPriorityIds || []),
              ])
            ).slice(-200),
            coachingFocusUnitId:
              primary.season2Wave5Operations?.coachingFocusUnitId ||
              local.season2Wave5Operations?.coachingFocusUnitId ||
              remote.season2Wave5Operations?.coachingFocusUnitId ||
              'pack-307',
          }
        : undefined,
    season2Wave6Operations:
      local.season2Wave6Operations || remote.season2Wave6Operations
        ? {
            charterAndVisibilityByUnit: {
              ...(local.season2Wave6Operations?.charterAndVisibilityByUnit || {}),
              ...(remote.season2Wave6Operations?.charterAndVisibilityByUnit || {}),
              ...(primary.season2Wave6Operations?.charterAndVisibilityByUnit || {}),
            },
            districtFlyerChannels: mergeByIdWithTimestamp(
              local.season2Wave6Operations?.districtFlyerChannels || [],
              remote.season2Wave6Operations?.districtFlyerChannels || [],
              remoteIsNewer
            ),
            troop377ScoutSundayPlan:
              primary.season2Wave6Operations?.troop377ScoutSundayPlan ||
              local.season2Wave6Operations?.troop377ScoutSundayPlan ||
              remote.season2Wave6Operations?.troop377ScoutSundayPlan || {
                eventMode: 'Scout Sunday / Sabbath',
                eventDate: '',
                youthColorGuardAndGreetersCount: 0,
                youthImpactReportReady: false,
                pastorOrIhRecognitionReady: false,
                coordinatorAdult: 'Chad Geist',
                programNotes: '',
              },
          }
        : undefined,
    season2Wave7Operations:
      local.season2Wave7Operations || remote.season2Wave7Operations
        ? {
            unitSummerCampByUnit: {
              ...(local.season2Wave7Operations?.unitSummerCampByUnit || {}),
              ...(remote.season2Wave7Operations?.unitSummerCampByUnit || {}),
              ...(primary.season2Wave7Operations?.unitSummerCampByUnit || {}),
            },
            hmsrDailyCheckIns: {
              ...(local.season2Wave7Operations?.hmsrDailyCheckIns || {}),
              ...(remote.season2Wave7Operations?.hmsrDailyCheckIns || {}),
              ...(primary.season2Wave7Operations?.hmsrDailyCheckIns || {}),
            },
            hmsrAdultRotationShifts: mergeByIdWithTimestamp(
              local.season2Wave7Operations?.hmsrAdultRotationShifts || [],
              remote.season2Wave7Operations?.hmsrAdultRotationShifts || [],
              remoteIsNewer
            ),
            hmsrMedicalAndHeatAudit:
              primary.season2Wave7Operations?.hmsrMedicalAndHeatAudit ||
              local.season2Wave7Operations?.hmsrMedicalAndHeatAudit ||
              remote.season2Wave7Operations?.hmsrMedicalAndHeatAudit || {
                femaleYouthOvernightAttending: false,
                sundayMedicalRecheckCount: 0,
                doubleLockedMedBoxVerified: false,
                dailyHydrationAndHeatIndexChecked: false,
                buddyBoardAndSiteFirstAidVerified: false,
                trailblazerFirstYearCount: 0,
                trailblazerMentorAdult: '',
                olderHighAdventureCount: 0,
                highAdventureMentorAdult: '',
                afternoonPatrolProjectNote: '',
              },
          }
        : undefined,
    season2Wave8Operations:
      local.season2Wave8Operations || remote.season2Wave8Operations
        ? {
            peerUcAssignedUnitCodes: Array.from(
              new Set([
                ...(local.season2Wave8Operations?.peerUcAssignedUnitCodes || []),
                ...(remote.season2Wave8Operations?.peerUcAssignedUnitCodes || []),
              ])
            ),
            peerHandoffSelectedUnitId:
              primary.season2Wave8Operations?.peerHandoffSelectedUnitId ||
              local.season2Wave8Operations?.peerHandoffSelectedUnitId ||
              remote.season2Wave8Operations?.peerHandoffSelectedUnitId ||
              'pack-307',
            peerCoVisitCommissionerName:
              primary.season2Wave8Operations?.peerCoVisitCommissionerName ||
              local.season2Wave8Operations?.peerCoVisitCommissionerName ||
              remote.season2Wave8Operations?.peerCoVisitCommissionerName ||
              '',
            commissionerDegreePlan:
              primary.season2Wave8Operations?.commissionerDegreePlan ||
              local.season2Wave8Operations?.commissionerDegreePlan ||
              remote.season2Wave8Operations?.commissionerDegreePlan || {
                serviceStartDate: '',
                mastersTrackCompleted: false,
                doctorateProjectOrThesisTopic: '',
                doctorateAdvisorAdult: 'Andy Rimby',
                knotsAwardedCount: 0,
              },
            districtMeritNomination:
              primary.season2Wave8Operations?.districtMeritNomination ||
              local.season2Wave8Operations?.districtMeritNomination ||
              remote.season2Wave8Operations?.districtMeritNomination || {
                nomineeAdultName: '',
                nomineeRoleAndUnitCode: '',
                scoutingTenureYears: 0,
                noteworthyDistrictServiceNote: '',
                communityServiceNote: '',
                secondingEndorsementsReady: false,
              },
            troop377AdultRecognitionRoster: mergeByIdWithTimestamp(
              local.season2Wave8Operations?.troop377AdultRecognitionRoster || [],
              remote.season2Wave8Operations?.troop377AdultRecognitionRoster || [],
              remoteIsNewer
            ),
          }
        : undefined,
    season2Wave9Operations:
      local.season2Wave9Operations || remote.season2Wave9Operations
        ? {
            qrRelayPacketMode:
              primary.season2Wave9Operations?.qrRelayPacketMode ||
              local.season2Wave9Operations?.qrRelayPacketMode ||
              remote.season2Wave9Operations?.qrRelayPacketMode ||
              'rt-rollcall',
            lastSelfHealIso:
              (remote.season2Wave9Operations?.lastSelfHealIso || '') >
              (local.season2Wave9Operations?.lastSelfHealIso || '')
                ? remote.season2Wave9Operations?.lastSelfHealIso || ''
                : local.season2Wave9Operations?.lastSelfHealIso || '',
            lastFirewallAuditIso:
              (remote.season2Wave9Operations?.lastFirewallAuditIso || '') >
              (local.season2Wave9Operations?.lastFirewallAuditIso || '')
                ? remote.season2Wave9Operations?.lastFirewallAuditIso || ''
                : local.season2Wave9Operations?.lastFirewallAuditIso || '',
            recentEditHistory: [
              ...(primary.season2Wave9Operations?.recentEditHistory || []),
              ...(local.season2Wave9Operations?.recentEditHistory || []),
              ...(remote.season2Wave9Operations?.recentEditHistory || []),
            ]
              .filter(
                (item, idx, arr) => arr.findIndex((x) => x.id === item.id) === idx
              )
              .slice(0, 5),
            selectedRoleExportScope:
              primary.season2Wave9Operations?.selectedRoleExportScope ||
              local.season2Wave9Operations?.selectedRoleExportScope ||
              remote.season2Wave9Operations?.selectedRoleExportScope ||
              'units',
          }
        : undefined,
    season2Wave10Operations:
      local.season2Wave10Operations || remote.season2Wave10Operations
        ? {
            seasonalLensMode:
              primary.season2Wave10Operations?.seasonalLensMode ||
              local.season2Wave10Operations?.seasonalLensMode ||
              remote.season2Wave10Operations?.seasonalLensMode ||
              'auto',
            activeSeasonLabel:
              primary.season2Wave10Operations?.activeSeasonLabel ||
              local.season2Wave10Operations?.activeSeasonLabel ||
              remote.season2Wave10Operations?.activeSeasonLabel ||
              '2026-2027 Scouting Year',
            archivedSeasons: mergeByIdWithTimestamp(
              local.season2Wave10Operations?.archivedSeasons || [],
              remote.season2Wave10Operations?.archivedSeasons || [],
              remoteIsNewer
            ),
            selectedComparisonArchiveId:
              primary.season2Wave10Operations?.selectedComparisonArchiveId ||
              local.season2Wave10Operations?.selectedComparisonArchiveId ||
              remote.season2Wave10Operations?.selectedComparisonArchiveId ||
              '',
            resetAnnualCheckboxesOnRollForward:
              primary.season2Wave10Operations?.resetAnnualCheckboxesOnRollForward !==
              false,
          }
        : undefined,
    season2Wave11Operations:
      local.season2Wave11Operations || remote.season2Wave11Operations
        ? {
            troopPatrolCoachingByTroop: {
              ...(local.season2Wave11Operations?.troopPatrolCoachingByTroop || {}),
              ...(remote.season2Wave11Operations?.troopPatrolCoachingByTroop || {}),
              ...(primary.season2Wave11Operations?.troopPatrolCoachingByTroop || {}),
            },
            troop377AsmCoachingMatrix: mergeByIdWithTimestamp(
              local.season2Wave11Operations?.troop377AsmCoachingMatrix || [],
              remote.season2Wave11Operations?.troop377AsmCoachingMatrix || [],
              remoteIsNewer
            ),
            rtScoutsBsaPlcClinic:
              primary.season2Wave11Operations?.rtScoutsBsaPlcClinic ||
              local.season2Wave11Operations?.rtScoutsBsaPlcClinic ||
              remote.season2Wave11Operations?.rtScoutsBsaPlcClinic || {
                clinicFocusTopic: '',
                facilitatorAdult: '',
                plcAgendaTemplateHandoutReady: false,
                ilstQuickStartGuideReady: false,
                olderScoutHighAdventureRetentionHookReady: false,
                clinicTakeawayNote: '',
              },
          }
        : undefined,
    season2Wave12Operations:
      local.season2Wave12Operations || remote.season2Wave12Operations
        ? {
            packDenActivationByPack: {
              ...(local.season2Wave12Operations?.packDenActivationByPack || {}),
              ...(remote.season2Wave12Operations?.packDenActivationByPack || {}),
              ...(primary.season2Wave12Operations?.packDenActivationByPack || {}),
            },
            rtNewCubLeaderHuddle:
              primary.season2Wave12Operations?.rtNewCubLeaderHuddle ||
              local.season2Wave12Operations?.rtNewCubLeaderHuddle ||
              remote.season2Wave12Operations?.rtNewCubLeaderHuddle || {
                huddleHostAdult: '',
                firstTimeCubLeadersWelcomedCount: 0,
                bobcatAndAdventureLoopDemoReady: false,
                twoDeepAndLionTigerPartnerBriefed: false,
                buddyCommissionerPaired: false,
                welcomeScriptCustomNote: '',
              },
          }
        : undefined,
    season2Wave13Operations:
      local.season2Wave13Operations || remote.season2Wave13Operations
        ? {
            selectedLessonMonthKey:
              primary.season2Wave13Operations?.selectedLessonMonthKey ||
              local.season2Wave13Operations?.selectedLessonMonthKey ||
              remote.season2Wave13Operations?.selectedLessonMonthKey ||
              'jan',
            selectedLessonTrack:
              primary.season2Wave13Operations?.selectedLessonTrack ||
              local.season2Wave13Operations?.selectedLessonTrack ||
              remote.season2Wave13Operations?.selectedLessonTrack ||
              'Cub',
            completedLessonKeys: Array.from(
              new Set([
                ...(local.season2Wave13Operations?.completedLessonKeys || []),
                ...(remote.season2Wave13Operations?.completedLessonKeys || []),
              ])
            ),
            customLessonAdaptationNote:
              primary.season2Wave13Operations?.customLessonAdaptationNote ||
              local.season2Wave13Operations?.customLessonAdaptationNote ||
              remote.season2Wave13Operations?.customLessonAdaptationNote ||
              '',
            activeTablePromptTopic:
              primary.season2Wave13Operations?.activeTablePromptTopic ||
              local.season2Wave13Operations?.activeTablePromptTopic ||
              remote.season2Wave13Operations?.activeTablePromptTopic ||
              '',
            pulseQuestionText:
              primary.season2Wave13Operations?.pulseQuestionText ||
              local.season2Wave13Operations?.pulseQuestionText ||
              remote.season2Wave13Operations?.pulseQuestionText ||
              '',
            pulseResponsesLoggedCount: Math.max(
              local.season2Wave13Operations?.pulseResponsesLoggedCount || 0,
              remote.season2Wave13Operations?.pulseResponsesLoggedCount || 0
            ),
            pulseTopActionForAndy:
              primary.season2Wave13Operations?.pulseTopActionForAndy ||
              local.season2Wave13Operations?.pulseTopActionForAndy ||
              remote.season2Wave13Operations?.pulseTopActionForAndy ||
              '',
            bullet1ActionAndDate:
              primary.season2Wave13Operations?.bullet1ActionAndDate ||
              local.season2Wave13Operations?.bullet1ActionAndDate ||
              remote.season2Wave13Operations?.bullet1ActionAndDate ||
              '',
            bullet2ActionAndDate:
              primary.season2Wave13Operations?.bullet2ActionAndDate ||
              local.season2Wave13Operations?.bullet2ActionAndDate ||
              remote.season2Wave13Operations?.bullet2ActionAndDate ||
              '',
            bullet3ActionAndDate:
              primary.season2Wave13Operations?.bullet3ActionAndDate ||
              local.season2Wave13Operations?.bullet3ActionAndDate ||
              remote.season2Wave13Operations?.bullet3ActionAndDate ||
              '',
            targetOpeningMinutes:
              primary.season2Wave13Operations?.targetOpeningMinutes || 8,
            firstTimeGreeterAdult:
              primary.season2Wave13Operations?.firstTimeGreeterAdult ||
              local.season2Wave13Operations?.firstTimeGreeterAdult ||
              remote.season2Wave13Operations?.firstTimeGreeterAdult ||
              '',
            firstTimeAttendeesCount: Math.max(
              local.season2Wave13Operations?.firstTimeAttendeesCount || 0,
              remote.season2Wave13Operations?.firstTimeAttendeesCount || 0
            ),
            firstTimeUnitCodes: Array.from(
              new Set([
                ...(local.season2Wave13Operations?.firstTimeUnitCodes || []),
                ...(remote.season2Wave13Operations?.firstTimeUnitCodes || []),
              ])
            ),
            nameTagsAndCoffeeReady: Boolean(
              primary.season2Wave13Operations?.nameTagsAndCoffeeReady
            ),
          }
        : undefined,
    season2Wave14Operations:
      local.season2Wave14Operations || remote.season2Wave14Operations
        ? {
            campaignRows: mergeByIdWithTimestamp(
              local.season2Wave14Operations?.campaignRows || [],
              remote.season2Wave14Operations?.campaignRows || [],
              remoteIsNewer
            ),
            sponsorStewardshipRows: mergeByIdWithTimestamp(
              local.season2Wave14Operations?.sponsorStewardshipRows || [],
              remote.season2Wave14Operations?.sponsorStewardshipRows || [],
              remoteIsNewer
            ),
            pickupDayLogistics: {
              foldingTablesAndSignsPacked: Boolean(
                primary.season2Wave14Operations?.pickupDayLogistics
                  ?.foldingTablesAndSignsPacked
              ),
              cashBoxReceiptBookAndPensPacked: Boolean(
                primary.season2Wave14Operations?.pickupDayLogistics
                  ?.cashBoxReceiptBookAndPensPacked
              ),
              masterOrderSheetsAndHighlightersPacked: Boolean(
                primary.season2Wave14Operations?.pickupDayLogistics
                  ?.masterOrderSheetsAndHighlightersPacked
              ),
              handSanitizerGlovesAndBagsPacked: Boolean(
                primary.season2Wave14Operations?.pickupDayLogistics
                  ?.handSanitizerGlovesAndBagsPacked
              ),
              shiftAssignmentsByAdult: {
                ...(local.season2Wave14Operations?.pickupDayLogistics
                  ?.shiftAssignmentsByAdult || {}),
                ...(remote.season2Wave14Operations?.pickupDayLogistics
                  ?.shiftAssignmentsByAdult || {}),
                ...(primary.season2Wave14Operations?.pickupDayLogistics
                  ?.shiftAssignmentsByAdult || {}),
              },
            },
            dayOfCashReconciliation:
              primary.season2Wave14Operations?.dayOfCashReconciliation ||
              local.season2Wave14Operations?.dayOfCashReconciliation ||
              remote.season2Wave14Operations?.dayOfCashReconciliation || {
                startingCashBankDollars: 0,
                extraDozensOrBagsOnHandCount: 0,
                extraUnitsSoldDayOfCount: 0,
                unclaimedPreordersCount: 0,
                dayOfCashCountedDollars: 0,
                dayOfDigitalQrTotalDollars: 0,
                twoAdultDualCountInitialsNote: '',
              },
            moneyEarningAppChecklist:
              primary.season2Wave14Operations?.moneyEarningAppChecklist ||
              local.season2Wave14Operations?.moneyEarningAppChecklist ||
              remote.season2Wave14Operations?.moneyEarningAppChecklist || {
                submittedToCouncil14DaysPrior: false,
                charteredOrgAndCommitteeApproved: false,
                productValueForPriceVerified: false,
                noGamblingRafflesOrSolicitationVerified: false,
                twoDeepAndYouthSafetyPlanAttached: false,
                submissionTargetDate: '',
              },
          }
        : undefined,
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
