import {
  ColdWeatherSafetyAndWarmingPlan,
  FieldhouseState,
  KlondikeSledInspectionPlan,
  OfflineRadioAndDeadZoneRelayPlan,
  RtOutdoorPromoAndCamporeePlan,
  Season2Wave4OperationsState,
  Troop377CampsiteAndDutyPlan,
  UnitOutdoorCamporeeReadinessPlan,
} from '../types';
import { resolveActiveProfile } from './v220DefaultsAndHelpers';
import { DEFAULT_ROUNDTABLE_LOCATION } from './wave1OnboardingSuite';
import { MY_SIX_PORTFOLIO_SPECS } from './wave5FieldSuite';

// ============================================================================
// 0. CLEAN-SLATE DEFAULTS & RESOLVER (ZERO FAKE NUMBERS, ZERO YOUTH PII)
// ============================================================================

export function createEmptyUnitOutdoorReadinessPlan(
  unitId: string
): UnitOutdoorCamporeeReadinessPlan {
  return {
    unitId,
    registeredForNextDistrictEvent: false,
    sledsOrPatrolsEnteredCount: 0,
    coldOrWetWeatherShakedownDone: false,
    twoDeepOutdoorAdultsConfirmed: false,
    outdoorCoachingNote: '',
  };
}

export const DEFAULT_KLONDIKE_SLED_INSPECTION: KlondikeSledInspectionPlan = {
  eventTitle: '',
  sledsInspectedCount: 0,
  sledsPassedFullGearCount: 0,
  tenEssentialsVerified: false,
  sledBrakeAndTowRopeSafe: false,
  patrolFirstAidAndBlanketVerified: false,
  drySocksAndSpareGlovesVerified: false,
  chiefInspectorAdult: '',
  inspectionHighlightsNote: '',
};

export const DEFAULT_COLD_WEATHER_SAFETY: ColdWeatherSafetyAndWarmingPlan = {
  hasWeatherReading: false,
  ambientTempF: 32,
  windMph: 10,
  warmingStationsActiveCount: 0,
  hotBrothHydrationReady: false,
  buddyCheckIntervalMinutes: 0,
  warmingStationLeadAdult: '',
  coldWeatherAdvisoryNote: '',
};

export interface OfflineVenueRadioPreset {
  id: string;
  label: string;
  primaryChannelSuggestion: string;
  medicalChannelSuggestion: string;
  parkingChannelSuggestion: string;
  deadZoneGuidance: string;
  radioCheckCadenceSuggestion: string;
}

export const OFFLINE_RADIO_VENUE_PRESETS: readonly OfflineVenueRadioPreset[] = [
  {
    id: 'hmsr',
    label: 'HMSR — Hawk Mountain Scout Reservation',
    primaryChannelSuggestion: 'FRS/GMRS Ch 5 (462.6625 MHz) — Event Mayor HQ',
    medicalChannelSuggestion: 'FRS/GMRS Ch 9 (462.6375 MHz) — Health Lodge / First Aid',
    parkingChannelSuggestion: 'FRS/GMRS Ch 3 (462.6125 MHz) — Main Gate & Trailer Lot',
    deadZoneGuidance:
      'Lower creek valley & ridge north bowls drop cell service; post midpoint relay radio at Dining Hall / Parade Field.',
    radioCheckCadenceSuggestion: 'Top of every hour (:00) from Station Mayors to Mayor HQ',
  },
  {
    id: 'oley-rt',
    label: 'Christ Lutheran Church (Oley Roundtable HQ)',
    primaryChannelSuggestion: 'FRS/GMRS Ch 1 — Fellowship Hall & Breakout Rooms',
    medicalChannelSuggestion: 'FRS/GMRS Ch 9 — Entrance Desk & First Aid Kit',
    parkingChannelSuggestion: 'FRS/GMRS Ch 2 — Covered Bridge Rd Parking Lot',
    deadZoneGuidance:
      'Lower fellowship basement walls attenuate weak carrier signal; step to upstairs narthex or use Church Wi-Fi / SMS fallback.',
    radioCheckCadenceSuggestion: '6:10 PM DC Huddle check & 6:55 PM Roundtable opening bell',
  },
  {
    id: 'blue-mtn-at',
    label: 'Blue Mountain / Appalachian Trailhead',
    primaryChannelSuggestion: 'FRS/GMRS Ch 7 — Trail Lead & Sweep ASM',
    medicalChannelSuggestion: 'FRS/GMRS Ch 9 / 20 — Emergency & Trailhead Extraction',
    parkingChannelSuggestion: 'FRS/GMRS Ch 3 — PA-61 / PA-183 Trailhead Staging Lot',
    deadZoneGuidance:
      'Gap hollows have zero cell bars; ridge rocky overlooks carry strongest LTE + line-of-sight GMRS.',
    radioCheckCadenceSuggestion: 'Every 30 min on trail & at every water/junction regroup',
  },
  {
    id: 'custom-field',
    label: 'Custom Camporee / Local Park Field',
    primaryChannelSuggestion: 'FRS/GMRS Ch 5 — Event HQ & Station Mayors',
    medicalChannelSuggestion: 'FRS/GMRS Ch 9 — First Aid & Warming Tent',
    parkingChannelSuggestion: 'FRS/GMRS Ch 3 — Check-In & Trailer Staging',
    deadZoneGuidance: 'Verify carrier dead zones during Friday setup walk and mark high-ground cell spot.',
    radioCheckCadenceSuggestion: 'Every 60 min (:00) plus weather-shift all-call',
  },
] as const;

export const DEFAULT_OFFLINE_RADIO_RELAY: OfflineRadioAndDeadZoneRelayPlan = {
  venuePresetId: 'hmsr',
  primaryCommandChannelNote: '',
  medicalSafetyChannelNote: '',
  parkingGateChannelNote: '',
  knownCellDeadZonesNote: '',
  scheduledRadioCheckTimesNote: '',
  netControlAdult: '',
};

export const DEFAULT_RT_OUTDOOR_PROMO_TRACKER: RtOutdoorPromoAndCamporeePlan = {
  featuredOutdoorEventTitle: '',
  earlyBirdCutoffDate: '',
  registeredFrontierPacksCount: 0,
  registeredFrontierTroopsCount: 0,
  promoDisplayAndLeaderGuideAtRt: false,
  outdoorPromoLeadAdult: '',
};

export const TROOP_377_ADULT_COLLABORATORS = [
  'Jenna Savitsky',
  'Caryn',
  'Lauren Brensinger',
  'Ryan Parsons',
  'Chad Geist',
] as const;

export const DEFAULT_TROOP_377_CAMPSITE_DUTY: Troop377CampsiteAndDutyPlan = {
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
};

export function createDefaultSeason2Wave4Operations(): Season2Wave4OperationsState {
  const unitOutdoorReadinessByUnit: Record<
    string,
    UnitOutdoorCamporeeReadinessPlan
  > = {};
  for (const spec of MY_SIX_PORTFOLIO_SPECS) {
    unitOutdoorReadinessByUnit[spec.unitId] =
      createEmptyUnitOutdoorReadinessPlan(spec.unitId);
  }

  return {
    unitOutdoorReadinessByUnit,
    klondikeSledInspection: { ...DEFAULT_KLONDIKE_SLED_INSPECTION },
    coldWeatherSafety: { ...DEFAULT_COLD_WEATHER_SAFETY },
    offlineRadioRelay: { ...DEFAULT_OFFLINE_RADIO_RELAY },
    rtOutdoorPromoTracker: { ...DEFAULT_RT_OUTDOOR_PROMO_TRACKER },
    troop377CampsiteDuty: { ...DEFAULT_TROOP_377_CAMPSITE_DUTY },
  };
}

export function resolveSeason2Wave4Operations(
  state: FieldhouseState
): Season2Wave4OperationsState {
  const base = createDefaultSeason2Wave4Operations();
  const raw = state.season2Wave4Operations;
  if (!raw) return base;

  const mergedUnitOutdoor: Record<string, UnitOutdoorCamporeeReadinessPlan> =
    {};
  for (const spec of MY_SIX_PORTFOLIO_SPECS) {
    const u = raw.unitOutdoorReadinessByUnit?.[spec.unitId];
    mergedUnitOutdoor[spec.unitId] = {
      unitId: spec.unitId,
      registeredForNextDistrictEvent: Boolean(
        u?.registeredForNextDistrictEvent
      ),
      sledsOrPatrolsEnteredCount: Math.max(
        0,
        Math.min(20, Math.floor(Number(u?.sledsOrPatrolsEnteredCount) || 0))
      ),
      coldOrWetWeatherShakedownDone: Boolean(u?.coldOrWetWeatherShakedownDone),
      twoDeepOutdoorAdultsConfirmed: Boolean(u?.twoDeepOutdoorAdultsConfirmed),
      outdoorCoachingNote: (u?.outdoorCoachingNote || '').trim(),
    };
  }

  const ksi = raw.klondikeSledInspection;
  const inspected = Math.max(
    0,
    Math.floor(Number(ksi?.sledsInspectedCount) || 0)
  );
  const passed = Math.max(
    0,
    Math.min(inspected, Math.floor(Number(ksi?.sledsPassedFullGearCount) || 0))
  );

  const cw = raw.coldWeatherSafety;
  const ambientTempF = Number.isFinite(Number(cw?.ambientTempF))
    ? Math.max(-40, Math.min(110, Math.round(Number(cw?.ambientTempF))))
    : 32;
  const windMph = Number.isFinite(Number(cw?.windMph))
    ? Math.max(0, Math.min(80, Math.round(Number(cw?.windMph))))
    : 10;

  const rad = raw.offlineRadioRelay;
  const validPreset = OFFLINE_RADIO_VENUE_PRESETS.some(
    (p) => p.id === rad?.venuePresetId
  )
    ? rad!.venuePresetId
    : 'hmsr';

  const rtp = raw.rtOutdoorPromoTracker;
  const camp = raw.troop377CampsiteDuty;

  return {
    unitOutdoorReadinessByUnit: mergedUnitOutdoor,
    klondikeSledInspection: {
      eventTitle: (ksi?.eventTitle || '').trim(),
      sledsInspectedCount: inspected,
      sledsPassedFullGearCount: passed,
      tenEssentialsVerified: Boolean(ksi?.tenEssentialsVerified),
      sledBrakeAndTowRopeSafe: Boolean(ksi?.sledBrakeAndTowRopeSafe),
      patrolFirstAidAndBlanketVerified: Boolean(
        ksi?.patrolFirstAidAndBlanketVerified
      ),
      drySocksAndSpareGlovesVerified: Boolean(
        ksi?.drySocksAndSpareGlovesVerified
      ),
      chiefInspectorAdult: (ksi?.chiefInspectorAdult || '').trim(),
      inspectionHighlightsNote: (ksi?.inspectionHighlightsNote || '').trim(),
    },
    coldWeatherSafety: {
      hasWeatherReading: Boolean(cw?.hasWeatherReading),
      ambientTempF,
      windMph,
      warmingStationsActiveCount: Math.max(
        0,
        Math.min(20, Math.floor(Number(cw?.warmingStationsActiveCount) || 0))
      ),
      hotBrothHydrationReady: Boolean(cw?.hotBrothHydrationReady),
      buddyCheckIntervalMinutes: Math.max(
        0,
        Math.min(120, Math.floor(Number(cw?.buddyCheckIntervalMinutes) || 0))
      ),
      warmingStationLeadAdult: (cw?.warmingStationLeadAdult || '').trim(),
      coldWeatherAdvisoryNote: (cw?.coldWeatherAdvisoryNote || '').trim(),
    },
    offlineRadioRelay: {
      venuePresetId: validPreset,
      primaryCommandChannelNote: (rad?.primaryCommandChannelNote || '').trim(),
      medicalSafetyChannelNote: (rad?.medicalSafetyChannelNote || '').trim(),
      parkingGateChannelNote: (rad?.parkingGateChannelNote || '').trim(),
      knownCellDeadZonesNote: (rad?.knownCellDeadZonesNote || '').trim(),
      scheduledRadioCheckTimesNote: (
        rad?.scheduledRadioCheckTimesNote || ''
      ).trim(),
      netControlAdult: (rad?.netControlAdult || '').trim(),
    },
    rtOutdoorPromoTracker: {
      featuredOutdoorEventTitle: (rtp?.featuredOutdoorEventTitle || '').trim(),
      earlyBirdCutoffDate: (rtp?.earlyBirdCutoffDate || '').trim(),
      registeredFrontierPacksCount: Math.max(
        0,
        Math.min(18, Math.floor(Number(rtp?.registeredFrontierPacksCount) || 0))
      ),
      registeredFrontierTroopsCount: Math.max(
        0,
        Math.min(
          26,
          Math.floor(Number(rtp?.registeredFrontierTroopsCount) || 0)
        )
      ),
      promoDisplayAndLeaderGuideAtRt: Boolean(
        rtp?.promoDisplayAndLeaderGuideAtRt
      ),
      outdoorPromoLeadAdult: (rtp?.outdoorPromoLeadAdult || '').trim(),
    },
    troop377CampsiteDuty: {
      campsiteOrCabinName: (camp?.campsiteOrCabinName || '').trim(),
      activePatrolsCount: Math.max(
        0,
        Math.min(15, Math.floor(Number(camp?.activePatrolsCount) || 0))
      ),
      youthTentsCount: Math.max(
        0,
        Math.min(50, Math.floor(Number(camp?.youthTentsCount) || 0))
      ),
      adultSoloTentsCount: Math.max(
        0,
        Math.min(30, Math.floor(Number(camp?.adultSoloTentsCount) || 0))
      ),
      waterAndWoodPatrolNote: (camp?.waterAndWoodPatrolNote || '').trim(),
      cookAndCleanKpPatrolNote: (camp?.cookAndCleanKpPatrolNote || '').trim(),
      bearBagAndSumpVerified: Boolean(camp?.bearBagAndSumpVerified),
      separateAdultYouthTentingVerified: Boolean(
        camp?.separateAdultYouthTentingVerified
      ),
      twoYearAgeGapYouthTentingVerified: Boolean(
        camp?.twoYearAgeGapYouthTentingVerified
      ),
      campsiteLeadAdult: (camp?.campsiteLeadAdult || '').trim() || 'Chad Geist',
    },
  };
}

// ============================================================================
// 1. 6-UNIT CAMPOREE / KLONDIKE / DAY-CAMP OUTDOOR READINESS EVALUATOR
// ============================================================================

export interface UnitOutdoorReadinessRow {
  unitId: string;
  badgeLabel: string;
  programType: 'Pack' | 'Troop';
  plan: UnitOutdoorCamporeeReadinessPlan;
  checksCompletedCount: number;
  isFieldReady: boolean;
}

export interface PortfolioOutdoorReadinessSummary {
  rows: UnitOutdoorReadinessRow[];
  registeredUnitsCount: number;
  fieldReadyUnitsCount: number;
  totalSledsOrPatrolsCount: number;
  compactBadge: string;
}

export function evaluatePortfolioOutdoorReadiness(
  state: FieldhouseState
): PortfolioOutdoorReadinessSummary {
  const s2w4 = resolveSeason2Wave4Operations(state);
  const rows: UnitOutdoorReadinessRow[] = MY_SIX_PORTFOLIO_SPECS.map((spec) => {
    const plan = s2w4.unitOutdoorReadinessByUnit[spec.unitId];
    const checksCompletedCount = [
      plan.registeredForNextDistrictEvent,
      plan.coldOrWetWeatherShakedownDone,
      plan.twoDeepOutdoorAdultsConfirmed,
    ].filter(Boolean).length;
    const isFieldReady =
      plan.registeredForNextDistrictEvent &&
      plan.coldOrWetWeatherShakedownDone &&
      plan.twoDeepOutdoorAdultsConfirmed;
    return {
      unitId: spec.unitId,
      badgeLabel: spec.badgeLabel,
      programType: spec.program,
      plan,
      checksCompletedCount,
      isFieldReady,
    };
  });

  const registeredUnitsCount = rows.filter(
    (r) => r.plan.registeredForNextDistrictEvent
  ).length;
  const fieldReadyUnitsCount = rows.filter((r) => r.isFieldReady).length;
  const totalSledsOrPatrolsCount = rows.reduce(
    (acc, r) => acc + r.plan.sledsOrPatrolsEnteredCount,
    0
  );

  return {
    rows,
    registeredUnitsCount,
    fieldReadyUnitsCount,
    totalSledsOrPatrolsCount,
    compactBadge: `${registeredUnitsCount}/6 Reg • ${fieldReadyUnitsCount}/6 Shakedown Ready`,
  };
}

export function buildPortfolioOutdoorReadinessBriefText(
  state: FieldhouseState,
  scopedUnitId?: string | null
): string {
  const profile = resolveActiveProfile(state);
  const summary = evaluatePortfolioOutdoorReadiness(state);
  const targetRows = scopedUnitId
    ? summary.rows.filter((r) => r.unitId === scopedUnitId)
    : summary.rows;

  const lines = [
    'FRONTIER DISTRICT (05) — 6-UNIT CAMPOREE / KLONDIKE OUTDOOR READINESS',
    `Prepared by: ${profile.name} (Unit Commissioner, ${profile.district})`,
    `Summary: ${summary.registeredUnitsCount}/6 units registered • ${summary.fieldReadyUnitsCount}/6 field-ready • ${summary.totalSledsOrPatrolsCount} patrols/dens entered`,
    '',
  ];
  for (const r of targetRows) {
    const p = r.plan;
    const status = r.isFieldReady
      ? 'Field-Ready ✓'
      : p.registeredForNextDistrictEvent
        ? `Registered (${r.checksCompletedCount}/3 checks)`
        : 'Not Yet Registered';
    lines.push(
      `• ${r.badgeLabel}: ${status} | ${r.programType === 'Troop' ? 'Patrols/Sleds' : 'Dens/Teams'}: ${p.sledsOrPatrolsEnteredCount} | Shakedown: ${p.coldOrWetWeatherShakedownDone ? '✓' : 'Open'} | 21+ 2-Deep: ${p.twoDeepOutdoorAdultsConfirmed ? '✓' : 'Open'}`
    );
    if (p.outdoorCoachingNote) {
      lines.push(`  - Outdoor Focus: ${p.outdoorCoachingNote}`);
    }
  }
  lines.push(
    '',
    '(Sanitized collaborative outdoor readiness brief — zero Youth PII and zero confidential unit notes.)'
  );
  return lines.join('\n');
}

// ============================================================================
// 2. KLONDIKE SLED & PATROL 10-ESSENTIALS INSPECTION + WINDCHILL BOARD
// ============================================================================

export interface KlondikeInspectionEvaluation {
  plan: KlondikeSledInspectionPlan;
  passPct: number;
  safetyPillarsCount: number;
  isInspectionStationReady: boolean;
  compactBadge: string;
}

export function evaluateKlondikeSledInspection(
  state: FieldhouseState
): KlondikeInspectionEvaluation {
  const plan = resolveSeason2Wave4Operations(state).klondikeSledInspection;
  const passPct =
    plan.sledsInspectedCount > 0
      ? Math.round(
          (plan.sledsPassedFullGearCount / plan.sledsInspectedCount) * 100
        )
      : 0;
  const safetyPillarsCount = [
    plan.tenEssentialsVerified,
    plan.sledBrakeAndTowRopeSafe,
    plan.patrolFirstAidAndBlanketVerified,
    plan.drySocksAndSpareGlovesVerified,
  ].filter(Boolean).length;

  const isInspectionStationReady =
    plan.eventTitle.length > 0 &&
    safetyPillarsCount === 4 &&
    plan.chiefInspectorAdult.length > 0;

  const compactBadge =
    plan.sledsInspectedCount > 0
      ? `${plan.sledsPassedFullGearCount}/${plan.sledsInspectedCount} Sleds Passed (${passPct}%)`
      : `${safetyPillarsCount}/4 Sled Check Gates`;

  return {
    plan,
    passPct,
    safetyPillarsCount,
    isInspectionStationReady,
    compactBadge,
  };
}

/**
 * Deterministic NWS Wind Chill Index (°F):
 * Valid when T <= 50°F and Wind >= 3 mph; otherwise returns ambientTempF.
 */
export function computeWindChillF(ambientTempF: number, windMph: number): number {
  if (ambientTempF > 50 || windMph < 3) {
    return Math.round(ambientTempF);
  }
  const vPow = Math.pow(windMph, 0.16);
  const wc =
    35.74 +
    0.6215 * ambientTempF -
    35.75 * vPow +
    0.4275 * ambientTempF * vPow;
  return Math.round(wc);
}

export type ColdWeatherPostureCode =
  | 'UNSET'
  | 'GREEN'
  | 'AMBER'
  | 'ORANGE'
  | 'RED';

export interface ColdWeatherSafetyEvaluation {
  plan: ColdWeatherSafetyAndWarmingPlan;
  windChillF: number;
  postureCode: ColdWeatherPostureCode;
  postureLabel: string;
  recommendedAction: string;
  isWarmingReady: boolean;
}

export function evaluateColdWeatherSafety(
  state: FieldhouseState
): ColdWeatherSafetyEvaluation {
  const plan = resolveSeason2Wave4Operations(state).coldWeatherSafety;
  const windChillF = computeWindChillF(plan.ambientTempF, plan.windMph);

  if (!plan.hasWeatherReading) {
    return {
      plan,
      windChillF,
      postureCode: 'UNSET',
      postureLabel: 'Awaiting Field Weather Reading',
      recommendedAction:
        'Toggle live field weather reading at Friday check-in or Saturday trail start to compute windchill posture.',
      isWarmingReady: false,
    };
  }

  let postureCode: ColdWeatherPostureCode = 'GREEN';
  let postureLabel = 'Green — Standard Cold-Weather Buddy Checks';
  let recommendedAction =
    'Maintain 45–60 min hydration & dry-glove checks; keep warming tent staffed.';

  if (windChillF < 0) {
    postureCode = 'RED';
    postureLabel = 'Red — Suspend Exposed Trail Travel / Move Indoors';
    recommendedAction =
      'High frostbite/hypothermia risk (<0°F windchill): move stations into heated hall/cabins and account for all patrols immediately.';
  } else if (windChillF < 15) {
    postureCode = 'ORANGE';
    postureLabel = 'Orange — Mandatory 30-Min Warming-Station Rotations';
    recommendedAction =
      'Require 20–30 min buddy ear/nose/finger checks, mandatory hot broth stops, and dry sock swaps.';
  } else if (windChillF < 32) {
    postureCode = 'AMBER';
    postureLabel = 'Amber — Active Freeze Watch & Hot Hydration';
    recommendedAction =
      'Run 30-min patrol buddy checks, verify dry boots/mittens, and stage hot broth/water at HQ.';
  }

  const isWarmingReady =
    plan.hasWeatherReading &&
    plan.warmingStationsActiveCount >= 1 &&
    plan.hotBrothHydrationReady &&
    plan.buddyCheckIntervalMinutes > 0;

  return {
    plan,
    windChillF,
    postureCode,
    postureLabel,
    recommendedAction,
    isWarmingReady,
  };
}

export function buildKlondikeAndColdWeatherBriefText(
  state: FieldhouseState
): string {
  const ksiEval = evaluateKlondikeSledInspection(state);
  const cwEval = evaluateColdWeatherSafety(state);
  const ksi = ksiEval.plan;
  const cw = cwEval.plan;

  return [
    `FRONTIER DISTRICT (05) — KLONDIKE SLED INSPECTION & COLD-WEATHER SAFETY BRIEF`,
    `Event: ${ksi.eventTitle || 'Frontier District Klondike / Camporee'}`,
    `Chief Inspector: ${ksi.chiefInspectorAdult || 'TBD'} | Sleds Passed Full Gear: ${ksi.sledsPassedFullGearCount}/${ksi.sledsInspectedCount} (${ksiEval.passPct}%)`,
    `Sled Safety Gates (${ksiEval.safetyPillarsCount}/4): 10-Essentials ${ksi.tenEssentialsVerified ? '✓' : 'Open'} | Brake/Tow-Rope ${ksi.sledBrakeAndTowRopeSafe ? '✓' : 'Open'} | First Aid/Blanket ${ksi.patrolFirstAidAndBlanketVerified ? '✓' : 'Open'} | Dry Socks/Gloves ${ksi.drySocksAndSpareGlovesVerified ? '✓' : 'Open'}`,
    ksi.inspectionHighlightsNote
      ? `Inspection Note: ${ksi.inspectionHighlightsNote}`
      : null,
    '',
    cw.hasWeatherReading
      ? `Weather Reading: ${cw.ambientTempF}°F @ ${cw.windMph} mph wind → Windchill ${cwEval.windChillF}°F (${cwEval.postureLabel})`
      : 'Weather Reading: Not yet logged on field thermometer',
    `Warming Stations Active: ${cw.warmingStationsActiveCount} | Hot Broth/Hydration: ${cw.hotBrothHydrationReady ? 'Ready ✓' : 'Open'} | Buddy Frostbite Check: ${cw.buddyCheckIntervalMinutes > 0 ? `Every ${cw.buddyCheckIntervalMinutes} min` : 'Unset'}`,
    cw.warmingStationLeadAdult
      ? `Warming HQ Lead: ${cw.warmingStationLeadAdult}`
      : null,
    `Action Guidance: ${cwEval.recommendedAction}`,
    cw.coldWeatherAdvisoryNote
      ? `Field Advisory: ${cw.coldWeatherAdvisoryNote}`
      : null,
  ]
    .filter(Boolean)
    .join('\n');
}

// ============================================================================
// 3. OFFLINE FRS/GMRS RADIO CHANNEL & DEAD-ZONE RELAY CARD
// ============================================================================

export interface OfflineRadioRelayEvaluation {
  plan: OfflineRadioAndDeadZoneRelayPlan;
  preset: OfflineVenueRadioPreset;
  effectivePrimaryChannel: string;
  effectiveMedicalChannel: string;
  effectiveParkingChannel: string;
  effectiveDeadZones: string;
  effectiveCheckCadence: string;
  isCommsPlanComplete: boolean;
}

export function evaluateOfflineRadioRelay(
  state: FieldhouseState
): OfflineRadioRelayEvaluation {
  const plan = resolveSeason2Wave4Operations(state).offlineRadioRelay;
  const preset =
    OFFLINE_RADIO_VENUE_PRESETS.find((p) => p.id === plan.venuePresetId) ||
    OFFLINE_RADIO_VENUE_PRESETS[0];

  const effectivePrimaryChannel =
    plan.primaryCommandChannelNote || preset.primaryChannelSuggestion;
  const effectiveMedicalChannel =
    plan.medicalSafetyChannelNote || preset.medicalChannelSuggestion;
  const effectiveParkingChannel =
    plan.parkingGateChannelNote || preset.parkingChannelSuggestion;
  const effectiveDeadZones =
    plan.knownCellDeadZonesNote || preset.deadZoneGuidance;
  const effectiveCheckCadence =
    plan.scheduledRadioCheckTimesNote || preset.radioCheckCadenceSuggestion;

  const isCommsPlanComplete =
    plan.netControlAdult.length > 0 && effectivePrimaryChannel.length > 0;

  return {
    plan,
    preset,
    effectivePrimaryChannel,
    effectiveMedicalChannel,
    effectiveParkingChannel,
    effectiveDeadZones,
    effectiveCheckCadence,
    isCommsPlanComplete,
  };
}

export function buildOfflineRadioCommsCardText(state: FieldhouseState): string {
  const ev = evaluateOfflineRadioRelay(state);
  return [
    `FRONTIER FIELDHOUSE — OFFLINE FRS/GMRS RADIO & DEAD-ZONE RELAY CARD`,
    `Venue: ${ev.preset.label}`,
    `Net Control / HQ Lead: ${ev.plan.netControlAdult || 'Assign at HQ Check-In'}`,
    `• Command / Mayor HQ: ${ev.effectivePrimaryChannel}`,
    `• First Aid / Safety: ${ev.effectiveMedicalChannel}`,
    `• Gate / Trailer Parking: ${ev.effectiveParkingChannel}`,
    `• Radio Check Schedule: ${ev.effectiveCheckCadence}`,
    `• Cell Dead-Zone Relay Plan: ${ev.effectiveDeadZones}`,
  ].join('\n');
}

// ============================================================================
// 4. ROUNDTABLE OUTDOOR PROMO TABLE & 44-UNIT CAMPOREE REGISTRATION TRACKER
// ============================================================================

export interface RtOutdoorPromoEvaluation {
  plan: RtOutdoorPromoAndCamporeePlan;
  totalRegisteredUnitsCount: number; // out of 44 Frontier District 05 units
  districtParticipationPct: number;
  isPromoTableReady: boolean;
  compactBadge: string;
}

export function evaluateRtOutdoorPromoTracker(
  state: FieldhouseState
): RtOutdoorPromoEvaluation {
  const plan = resolveSeason2Wave4Operations(state).rtOutdoorPromoTracker;
  const totalRegisteredUnitsCount =
    plan.registeredFrontierPacksCount + plan.registeredFrontierTroopsCount;
  const districtParticipationPct = Math.round(
    (totalRegisteredUnitsCount / 44) * 100
  );
  const isPromoTableReady =
    plan.featuredOutdoorEventTitle.length > 0 &&
    plan.promoDisplayAndLeaderGuideAtRt &&
    plan.outdoorPromoLeadAdult.length > 0;

  return {
    plan,
    totalRegisteredUnitsCount,
    districtParticipationPct,
    isPromoTableReady,
    compactBadge: `${totalRegisteredUnitsCount}/44 Frontier Units (${districtParticipationPct}%)`,
  };
}

export function buildRtOutdoorPromoAnnouncementText(
  state: FieldhouseState
): string {
  const ev = evaluateRtOutdoorPromoTracker(state);
  const p = ev.plan;
  const rtVenue = state.roundtable.location || DEFAULT_ROUNDTABLE_LOCATION;
  return [
    `FRONTIER DISTRICT (05) OUTDOOR PROMOTION & REGISTRATION UPDATE`,
    `Featured Event: ${p.featuredOutdoorEventTitle || 'Upcoming Frontier District Camporee / Klondike'}`,
    `Early-Bird Cutoff: ${p.earlyBirdCutoffDate || 'Announced at Roundtable'}`,
    `Current Frontier Registration: ${ev.totalRegisteredUnitsCount}/44 units (${p.registeredFrontierPacksCount}/18 Packs • ${p.registeredFrontierTroopsCount}/26 Troops)`,
    `Roundtable Outdoor Table (${rtVenue}): ${p.promoDisplayAndLeaderGuideAtRt ? 'Leader Guide & Sled/Station Packet Ready ✓' : 'Packet in prep'}`,
    `Outdoor Promo Lead: ${p.outdoorPromoLeadAdult || 'Frontier Activities Team'}`,
  ].join('\n');
}

// ============================================================================
// 5. TROOP 377F CAMPSITE LAYOUT, PATROL DUTY ROSTER & SEPARATE TENTING
// ============================================================================

export interface Troop377CampsiteDutyEvaluation {
  plan: Troop377CampsiteAndDutyPlan;
  gtssTentingCompliant: boolean;
  dutyRosterComplete: boolean;
  isCampsiteReady: boolean;
  compactBadge: string;
}

export function evaluateTroop377CampsiteDuty(
  state: FieldhouseState
): Troop377CampsiteDutyEvaluation {
  const plan = resolveSeason2Wave4Operations(state).troop377CampsiteDuty;
  const gtssTentingCompliant =
    plan.separateAdultYouthTentingVerified &&
    plan.twoYearAgeGapYouthTentingVerified;
  const dutyRosterComplete =
    plan.waterAndWoodPatrolNote.length > 0 &&
    plan.cookAndCleanKpPatrolNote.length > 0 &&
    plan.bearBagAndSumpVerified;
  const isCampsiteReady =
    plan.campsiteOrCabinName.length > 0 &&
    gtssTentingCompliant &&
    dutyRosterComplete;

  return {
    plan,
    gtssTentingCompliant,
    dutyRosterComplete,
    isCampsiteReady,
    compactBadge: isCampsiteReady
      ? 'Campsite & GTSS Tenting Ready ✓'
      : gtssTentingCompliant
        ? 'GTSS Tenting ✓ (Finish Duty Roster)'
        : 'Verify GTSS Tenting & Patrol Duties',
  };
}

export function buildTroop377CampsiteDutyBriefText(
  state: FieldhouseState
): string {
  const ev = evaluateTroop377CampsiteDuty(state);
  const p = ev.plan;
  return [
    `TROOP 377F — CAMPSITE LAYOUT, PATROL DUTY ROSTER & GTSS TENTING PLAN`,
    `Campsite / Cabin: ${p.campsiteOrCabinName || 'TBD'} | Adult ASM Check: ${p.campsiteLeadAdult}`,
    `Layout Counts: ${p.activePatrolsCount} Patrols • ${p.youthTentsCount} Youth Tents • ${p.adultSoloTentsCount} Adult Tents (Aggregate counts only — zero Youth PII)`,
    `GTSS Tenting Verification: Separate Adult/Youth Tenting ${p.separateAdultYouthTentingVerified ? '✓' : 'Open'} | Same-Gender <=2-Yr Youth Span ${p.twoYearAgeGapYouthTentingVerified ? '✓' : 'Open'}`,
    `• Water & Wood Patrols: ${p.waterAndWoodPatrolNote || 'Assign at SPL PLC huddle'}`,
    `• Cook & KP Clean-Up Patrols: ${p.cookAndCleanKpPatrolNote || 'Assign at SPL PLC huddle'}`,
    `• Bear-Bag / Critter Lock & Wash Sump: ${p.bearBagAndSumpVerified ? 'Verified ✓' : 'Pending evening check'}`,
  ].join('\n');
}

// ============================================================================
// 6. 2027 WINTER CAMPING, TENT HEATER BAN & COLD-WEATHER GTSS REFEREE
// ============================================================================

export type WinterCamping2027TopicId =
  | 'tent-flame-and-heater-ban'
  | 'cabin-co-detector-and-exits'
  | 'scouts-bsa-separate-tenting-winter'
  | 'cub-scout-winter-camping-limits'
  | 'snow-ice-and-sledding-safety';

export interface WinterCamping2027PolicyRuling {
  id: WinterCamping2027TopicId;
  topicLabel: string;
  verdictBadge: string;
  gtssCitation: string;
  coreRuleSummary: string;
  fieldChecklist: string[];
}

export const WINTER_CAMPING_2027_POLICY_RULINGS: readonly WinterCamping2027PolicyRuling[] =
  [
    {
      id: 'tent-flame-and-heater-ban',
      topicLabel: 'Combustion Heaters & Flames in Tents',
      verdictBadge: 'NO FLAMES OR HEATERS IN TENTS — STRICT BAN',
      gtssCitation: '2027 GTSS Chemical Fuels & Equipment / Fire Safety',
      coreRuleSummary:
        'No open flames, candles, catalytic heaters, propane buddy heaters, kerosene heaters, charcoal, or stoves are ever permitted inside or under any tent or enclosed dining-fly wall due to lethal carbon monoxide poisoning and flash-fire hazards.',
      fieldChecklist: [
        'Warm Scouts with dry base layers, insulated sleeping pads (R-value), and cold-rated sleeping bags + hot-water Nalgene bottles.',
        'Keep all liquid-fuel and propane stoves outside under knowledgeable adult supervision at least 10+ feet from sleeping tents.',
        'Use LED battery lanterns/headlamps exclusively inside tents.',
      ],
    },
    {
      id: 'cabin-co-detector-and-exits',
      topicLabel: 'Winter Cabins, CO Alarms & Exits',
      verdictBadge: 'WORKING CO + SMOKE ALARMS & 2 UNBLOCKED EXITS REQUIRED',
      gtssCitation: '2027 GTSS Camp Standards & Winter Cabin Operations',
      coreRuleSummary:
        'Any heated cabin, Adirondacks enclosure, or lodge used for winter Scouting overnights must have verified working carbon monoxide and smoke detectors, unobstructed snow-cleared exits, and separate adult/youth sleeping areas.',
      fieldChecklist: [
        'Pack a spare battery-powered travel CO detector in the unit Quartermaster safety bin for rented cabins.',
        'Shovel snow/ice clear of all secondary fire doors immediately upon Friday arrival.',
        'Verify separate adult vs. youth bunk rooms or privacy partitions before lights-out.',
      ],
    },
    {
      id: 'scouts-bsa-separate-tenting-winter',
      topicLabel: 'Scouts BSA Cold-Weather Tenting (Parents & Youth)',
      verdictBadge: 'ADULTS TENT SEPARATELY IN SCOUTS BSA — NO COLD EXCEPTION',
      gtssCitation: '2027 Youth Protection & Barriers to Abuse — Accommodations',
      coreRuleSummary:
        'In Scouts BSA, no adult—including a youth’s own parent or guardian—may share a tent with a youth, even during sub-freezing winter campouts. Youth tent with same-gender youth within a 2-year age gap (or solo tent).',
      fieldChecklist: [
        'Inspect first-year Scouts’ sleeping bags and insulated ground pads at the pre-trip shakedown rather than pairing with a parent.',
        'Pair same-gender youth buddies within 2 years of age to share body warmth safely inside a properly pitched 2–3 person tent.',
        'Confirm registered female adult 21+ overnight leadership whenever female youth camp overnight.',
      ],
    },
    {
      id: 'cub-scout-winter-camping-limits',
      topicLabel: 'Cub Scout Cold-Season Overnight Guardrails',
      verdictBadge: 'APPROVED HEATED CABINS OR MILD WEATHER + BALOO REQUIRED',
      gtssCitation: '2027 GTSS Age-Appropriate Guidelines & Cub Overnight Rules',
      coreRuleSummary:
        'Cub Scouts do not conduct sub-freezing winter wilderness tent camping. Cold-month Cub overnights use council-approved heated cabins/museum lock-ins or mild-season council-approved campgrounds with BALOO-trained leadership.',
      fieldChecklist: [
        'Invite Arrow of Light dens to daytime Klondike exhibition trails without sub-freezing tent overnights unless approved cabin space is used.',
        'Keep at least 1 BALOO-trained registered adult on-site for any Pack overnight event.',
        'In Cub Scouting only, a youth may share a tent/room with their own parent/legal guardian.',
      ],
    },
    {
      id: 'snow-ice-and-sledding-safety',
      topicLabel: 'Klondike Sleds, Tobogganing & Ice Safety',
      verdictBadge: 'HELMETS FOR SLEDDING HILLS & ZERO MOTORIZED TOWING',
      gtssCitation: '2027 GTSS Winter Sports & Unauthorized Activities',
      coreRuleSummary:
        'Gravity hill sledding/tobogganing requires protective helmets, adult-supervised clear run-out lanes free of trees/rocks/roads, and zero towing behind vehicles/ATVs/snowmobiles. Ice activities require verified safe ice thickness and shore rescue gear.',
      fieldChecklist: [
        'Inspect Klondike patrol sleds for smooth runners, secure tow harnesses, brake drag/rope control, and zero sharp protruding bolts.',
        'Never tow any sled, tube, or Scout behind a truck, tractor, ATV, or snowmobile.',
        'Keep patrols off unverified pond/creek ice along trail shortcuts.',
      ],
    },
  ] as const;

export function getWinterCamping2027PolicyRuling(
  id: string
): WinterCamping2027PolicyRuling {
  return (
    WINTER_CAMPING_2027_POLICY_RULINGS.find((r) => r.id === id) ||
    WINTER_CAMPING_2027_POLICY_RULINGS[0]
  );
}

export function formatWinterCamping2027ShareText(
  ruling: WinterCamping2027PolicyRuling
): string {
  return [
    `2027 SCOUTING AMERICA WINTER & COLD-WEATHER GTSS RULING — ${ruling.topicLabel.toUpperCase()}`,
    `Verdict: ${ruling.verdictBadge}`,
    `Citation: ${ruling.gtssCitation}`,
    `Rule: ${ruling.coreRuleSummary}`,
    ...ruling.fieldChecklist.map((c) => `• ${c}`),
  ].join('\n');
}
