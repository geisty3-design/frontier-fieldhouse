import {
  DistrictEventContingencyPlan,
  EventWeatherPosture,
  FieldhouseState,
  RtBreakoutRunOfShowPlan,
  Troop377NewScoutOnboarding,
  Troop377SpecialEventHospitality,
  UnitOutdoorRhythmStatus,
  Wave6OperationsState,
  Wave6UnitRecruitmentAndOutdoorPlan,
} from '../types';
import { formatMetricCell, resolveUnitMetrics } from './officialUnitMetrics';
import { resolveActiveProfile } from './v220DefaultsAndHelpers';
import { DEFAULT_ROUNDTABLE_LOCATION } from './wave1OnboardingSuite';
import { MY_SIX_PORTFOLIO_SPECS } from './wave5FieldSuite';

// ============================================================================
// 0. CLEAN-SLATE DEFAULTS & RESOLVER (ZERO FAKE NUMBERS, ZERO YOUTH PII)
// ============================================================================

export const OUTDOOR_RHYTHM_OPTIONS: readonly UnitOutdoorRhythmStatus[] = [
  'Unset',
  'Building',
  'Monthly Active',
  'Year-Round',
] as const;

export const EVENT_WEATHER_POSTURES: readonly EventWeatherPosture[] = [
  'Green — Full Outdoor',
  'Amber — Modified / Warming Holds',
  'Red — Indoor Backup / Postpone',
] as const;

export const TROOP_377_HOSPITALITY_LEADS: readonly string[] = [
  'Jenna Savitsky',
  'Caryn',
  'Lauren Brensinger',
  'Ryan Parsons',
  'Chad Geist',
] as const;

export function createEmptyUnitRecruitmentAndOutdoorPlan(
  unitId: string
): Wave6UnitRecruitmentAndOutdoorPlan {
  return {
    unitId,
    joinNightDate: '',
    beAScoutPinVerified: false,
    onlineAppsReviewedCurrent: false,
    newFamilyWelcomeChairNote: '',
    targetNewYouthGoal: 0,
    outdoorRhythmStatus: 'Unset',
    summerOrDayCampBooked: false,
    annualCalendarShared: false,
    superActivityDestinationNote: '',
  };
}

export function createEmptyWave6UnitPlansMap(): Record<
  string,
  Wave6UnitRecruitmentAndOutdoorPlan
> {
  const out: Record<string, Wave6UnitRecruitmentAndOutdoorPlan> = {};
  for (const spec of MY_SIX_PORTFOLIO_SPECS) {
    out[spec.unitId] = createEmptyUnitRecruitmentAndOutdoorPlan(spec.unitId);
  }
  return out;
}

export const DEFAULT_RT_BREAKOUT_RUN_OF_SHOW: RtBreakoutRunOfShowPlan = {
  openingHook3Min: '',
  coreDemo12Min: '',
  unitTakeaway5Min: '',
  cubFacilitatorAdult: '',
  troopFacilitatorAdult: '',
  avAndHandoutsReady: false,
};

export const DEFAULT_DISTRICT_EVENT_CONTINGENCY: DistrictEventContingencyPlan = {
  hostPermitConfirmed: false,
  firstAidAndWarmingStocked: false,
  weatherPosture: 'Green — Full Outdoor',
  parkingAndTrailerNote: '',
  nearestUrgentCareNote: '',
  campmasterOrFacilityContact: '',
};

export const DEFAULT_TROOP_377_HOSPITALITY: Troop377SpecialEventHospitality = {
  eventTitle: '',
  eventDate: '',
  venueSetupNote: '',
  hospitalityLead: 'Chad Geist',
  expectedGuestsCount: 0,
  ceremonyScriptReady: false,
  hallSetupVerified: false,
};

export const DEFAULT_TROOP_377_NEW_SCOUT_ONBOARDING: Troop377NewScoutOnboarding = {
  incomingFirstYearCount: 0,
  parentOrientationHeld: false,
  patrolAndHandbookAssignedCount: 0,
  shakeoutCampoutCompletedCount: 0,
  hmsrFirstYearProgramNote: '',
  troopGuideAsmMentor: '',
};

export const DEFAULT_WAVE6_OPERATIONS: Wave6OperationsState = {
  unitRecruitmentAndOutdoorByUnit: createEmptyWave6UnitPlansMap(),
  rtBreakoutRunOfShow: { ...DEFAULT_RT_BREAKOUT_RUN_OF_SHOW },
  districtEventContingency: { ...DEFAULT_DISTRICT_EVENT_CONTINGENCY },
  troop377Hospitality: { ...DEFAULT_TROOP_377_HOSPITALITY },
  troop377NewScoutOnboarding: { ...DEFAULT_TROOP_377_NEW_SCOUT_ONBOARDING },
};

export function resolveWave6Operations(
  stateOrRaw?: FieldhouseState | Wave6OperationsState | null
): Wave6OperationsState {
  const raw: Partial<Wave6OperationsState> =
    stateOrRaw && 'units' in stateOrRaw && 'contacts' in stateOrRaw
      ? stateOrRaw.wave6Operations || {}
      : ((stateOrRaw as Partial<Wave6OperationsState>) || {});

  const plans = createEmptyWave6UnitPlansMap();
  for (const spec of MY_SIX_PORTFOLIO_SPECS) {
    const incoming = raw.unitRecruitmentAndOutdoorByUnit?.[spec.unitId];
    if (incoming) {
      const rhythm: UnitOutdoorRhythmStatus = OUTDOOR_RHYTHM_OPTIONS.includes(
        incoming.outdoorRhythmStatus as UnitOutdoorRhythmStatus
      )
        ? (incoming.outdoorRhythmStatus as UnitOutdoorRhythmStatus)
        : 'Unset';
      plans[spec.unitId] = {
        unitId: spec.unitId,
        joinNightDate: (incoming.joinNightDate || '').trim(),
        beAScoutPinVerified: Boolean(incoming.beAScoutPinVerified),
        onlineAppsReviewedCurrent: Boolean(incoming.onlineAppsReviewedCurrent),
        newFamilyWelcomeChairNote: (incoming.newFamilyWelcomeChairNote || '').trim(),
        targetNewYouthGoal: Math.max(0, Number(incoming.targetNewYouthGoal) || 0),
        outdoorRhythmStatus: rhythm,
        summerOrDayCampBooked: Boolean(incoming.summerOrDayCampBooked),
        annualCalendarShared: Boolean(incoming.annualCalendarShared),
        superActivityDestinationNote: (incoming.superActivityDestinationNote || '').trim(),
      };
    }
  }

  const ros = raw.rtBreakoutRunOfShow || DEFAULT_RT_BREAKOUT_RUN_OF_SHOW;
  const ec = raw.districtEventContingency || DEFAULT_DISTRICT_EVENT_CONTINGENCY;
  const th = raw.troop377Hospitality || DEFAULT_TROOP_377_HOSPITALITY;
  const nso = raw.troop377NewScoutOnboarding || DEFAULT_TROOP_377_NEW_SCOUT_ONBOARDING;

  const posture: EventWeatherPosture = EVENT_WEATHER_POSTURES.includes(
    ec.weatherPosture as EventWeatherPosture
  )
    ? (ec.weatherPosture as EventWeatherPosture)
    : 'Green — Full Outdoor';

  return {
    unitRecruitmentAndOutdoorByUnit: plans,
    rtBreakoutRunOfShow: {
      openingHook3Min: (ros.openingHook3Min || '').trim(),
      coreDemo12Min: (ros.coreDemo12Min || '').trim(),
      unitTakeaway5Min: (ros.unitTakeaway5Min || '').trim(),
      cubFacilitatorAdult: (ros.cubFacilitatorAdult || '').trim(),
      troopFacilitatorAdult: (ros.troopFacilitatorAdult || '').trim(),
      avAndHandoutsReady: Boolean(ros.avAndHandoutsReady),
    },
    districtEventContingency: {
      hostPermitConfirmed: Boolean(ec.hostPermitConfirmed),
      firstAidAndWarmingStocked: Boolean(ec.firstAidAndWarmingStocked),
      weatherPosture: posture,
      parkingAndTrailerNote: (ec.parkingAndTrailerNote || '').trim(),
      nearestUrgentCareNote: (ec.nearestUrgentCareNote || '').trim(),
      campmasterOrFacilityContact: (ec.campmasterOrFacilityContact || '').trim(),
    },
    troop377Hospitality: {
      eventTitle: (th.eventTitle || '').trim(),
      eventDate: (th.eventDate || '').trim(),
      venueSetupNote: (th.venueSetupNote || '').trim(),
      hospitalityLead: (th.hospitalityLead || 'Chad Geist').trim() || 'Chad Geist',
      expectedGuestsCount: Math.max(0, Number(th.expectedGuestsCount) || 0),
      ceremonyScriptReady: Boolean(th.ceremonyScriptReady),
      hallSetupVerified: Boolean(th.hallSetupVerified),
    },
    troop377NewScoutOnboarding: {
      incomingFirstYearCount: Math.max(0, Number(nso.incomingFirstYearCount) || 0),
      parentOrientationHeld: Boolean(nso.parentOrientationHeld),
      patrolAndHandbookAssignedCount: Math.max(
        0,
        Number(nso.patrolAndHandbookAssignedCount) || 0
      ),
      shakeoutCampoutCompletedCount: Math.max(
        0,
        Number(nso.shakeoutCampoutCompletedCount) || 0
      ),
      hmsrFirstYearProgramNote: (nso.hmsrFirstYearProgramNote || '').trim(),
      troopGuideAsmMentor: (nso.troopGuideAsmMentor || '').trim(),
    },
  };
}

// ============================================================================
// 1. SPRING JOIN-SCOUTING & BEASCOUT PIN RECRUITMENT READINESS
//    (Strictly zero confidentialCoachingNote leakage & zero youth PII!)
// ============================================================================

export interface UnitRecruitmentReadinessRow {
  unitId: string;
  badgeLabel: string;
  program: 'Pack' | 'Troop';
  sizeMetricLabel: string;
  growthMetricLabel: string;
  plan: Wave6UnitRecruitmentAndOutdoorPlan;
  isDigitalFrontDoorReady: boolean;
}

export interface PortfolioRecruitmentSummary {
  rows: UnitRecruitmentReadinessRow[];
  beAScoutVerifiedCount: number;
  joinNightsScheduledCount: number;
  digitalFrontDoorReadyCount: number;
  totalTargetNewYouthGoal: number;
  compactBadge: string;
}

export function evaluatePortfolioRecruitmentReadiness(
  state: FieldhouseState
): PortfolioRecruitmentSummary {
  const w6 = resolveWave6Operations(state);
  const rows: UnitRecruitmentReadinessRow[] = MY_SIX_PORTFOLIO_SPECS.map((spec) => {
    const unit = state.units.find((u) => u.id === spec.unitId);
    const metrics = resolveUnitMetrics(unit);
    const plan =
      w6.unitRecruitmentAndOutdoorByUnit[spec.unitId] ||
      createEmptyUnitRecruitmentAndOutdoorPlan(spec.unitId);
    const isDigitalFrontDoorReady =
      plan.beAScoutPinVerified && plan.onlineAppsReviewedCurrent;

    return {
      unitId: spec.unitId,
      badgeLabel: spec.badgeLabel,
      program: spec.program,
      sizeMetricLabel: formatMetricCell(metrics.size),
      growthMetricLabel: formatMetricCell(metrics.growth),
      plan,
      isDigitalFrontDoorReady,
    };
  });

  const beAScoutVerifiedCount = rows.filter((r) => r.plan.beAScoutPinVerified).length;
  const joinNightsScheduledCount = rows.filter((r) => Boolean(r.plan.joinNightDate)).length;
  const digitalFrontDoorReadyCount = rows.filter((r) => r.isDigitalFrontDoorReady).length;
  const totalTargetNewYouthGoal = rows.reduce(
    (sum, r) => sum + r.plan.targetNewYouthGoal,
    0
  );

  return {
    rows,
    beAScoutVerifiedCount,
    joinNightsScheduledCount,
    digitalFrontDoorReadyCount,
    totalTargetNewYouthGoal,
    compactBadge: `BeAScout ${beAScoutVerifiedCount}/6 • Join Nights ${joinNightsScheduledCount}/6`,
  };
}

export function buildUnitRecruitmentCoachingBrief(
  state: FieldhouseState,
  unitId?: string
): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const summary = evaluatePortfolioRecruitmentReadiness(state);
  const targets = unitId ? summary.rows.filter((r) => r.unitId === unitId) : summary.rows;

  const lines: string[] = [
    unitId && targets[0]
      ? `JOIN-SCOUTING & BEASCOUT DIGITAL FRONT-DOOR CHECK-IN — ${targets[0].badgeLabel.toUpperCase()}`
      : 'FRONTIER 6-UNIT RECRUITMENT & BEASCOUT PIN READINESS BRIEF',
    `Prepared by: ${profile.name}, Unit Commissioner (${profile.district}, ${profile.council})`,
    '',
  ];

  for (const r of targets) {
    lines.push(
      `• ${r.badgeLabel}: Size ${r.sizeMetricLabel} | Growth ${r.growthMetricLabel} | BeAScout Pin ${
        r.plan.beAScoutPinVerified ? 'Verified ✓' : 'Needs Review'
      } | Online Apps ${
        r.plan.onlineAppsReviewedCurrent ? 'Current ✓' : 'Check my.scouting'
      }`
    );
    if (r.plan.joinNightDate || r.plan.targetNewYouthGoal > 0) {
      lines.push(
        `  Join Event: ${r.plan.joinNightDate || 'Date TBD'} • Welcome Goal: +${r.plan.targetNewYouthGoal} New Scouts`
      );
    }
    if (r.plan.newFamilyWelcomeChairNote) {
      lines.push(`  New-Family Welcome Lead: ${r.plan.newFamilyWelcomeChairNote}`);
    }
  }

  lines.push(
    '',
    'Collaborative Tip: Verifying meeting time, contact email, and online application settings on BeAScout.scouting.org ensures inquiring Frontier families get a warm same-week welcome.'
  );
  return lines.join('\n');
}

// ============================================================================
// 2. 12-MONTH UNIT OUTDOOR & SUPER-ACTIVITY CALENDAR READINESS
// ============================================================================

export interface UnitOutdoorCalendarRow {
  unitId: string;
  badgeLabel: string;
  program: 'Pack' | 'Troop';
  outdoorMetricLabel: string;
  plan: Wave6UnitRecruitmentAndOutdoorPlan;
}

export interface PortfolioOutdoorCalendarSummary {
  rows: UnitOutdoorCalendarRow[];
  summerCampBookedCount: number;
  calendarsSharedCount: number;
  monthlyOrYearRoundCount: number;
  compactBadge: string;
}

export function evaluatePortfolioOutdoorCalendarReadiness(
  state: FieldhouseState
): PortfolioOutdoorCalendarSummary {
  const w6 = resolveWave6Operations(state);
  const rows: UnitOutdoorCalendarRow[] = MY_SIX_PORTFOLIO_SPECS.map((spec) => {
    const unit = state.units.find((u) => u.id === spec.unitId);
    const metrics = resolveUnitMetrics(unit);
    const plan =
      w6.unitRecruitmentAndOutdoorByUnit[spec.unitId] ||
      createEmptyUnitRecruitmentAndOutdoorPlan(spec.unitId);

    return {
      unitId: spec.unitId,
      badgeLabel: spec.badgeLabel,
      program: spec.program,
      outdoorMetricLabel: formatMetricCell(metrics.outdoorSuperActivity),
      plan,
    };
  });

  const summerCampBookedCount = rows.filter((r) => r.plan.summerOrDayCampBooked).length;
  const calendarsSharedCount = rows.filter((r) => r.plan.annualCalendarShared).length;
  const monthlyOrYearRoundCount = rows.filter(
    (r) =>
      r.plan.outdoorRhythmStatus === 'Monthly Active' ||
      r.plan.outdoorRhythmStatus === 'Year-Round'
  ).length;

  return {
    rows,
    summerCampBookedCount,
    calendarsSharedCount,
    monthlyOrYearRoundCount,
    compactBadge: `Camp Booked ${summerCampBookedCount}/6 • Calendars ${calendarsSharedCount}/6`,
  };
}

export function buildPortfolioOutdoorProgramBriefText(state: FieldhouseState): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const summary = evaluatePortfolioOutdoorCalendarReadiness(state);

  const lines: string[] = [
    'FRONTIER 6-UNIT ANNUAL OUTDOOR & SUMMER CAMP READINESS BRIEF',
    `Unit Commissioner: ${profile.name} (${profile.district}, ${profile.council})`,
    `Summary: ${summary.summerCampBookedCount}/6 Summer/Day Camps Booked • ${summary.calendarsSharedCount}/6 Family Calendars Shared • ${summary.monthlyOrYearRoundCount}/6 Monthly/Year-Round Outdoor Rhythm`,
    '',
  ];

  for (const r of summary.rows) {
    lines.push(
      `• ${r.badgeLabel}: my.scouting Outdoor/Super-Activity ${r.outdoorMetricLabel} | Rhythm: ${
        r.plan.outdoorRhythmStatus
      } | Camp: ${r.plan.summerOrDayCampBooked ? 'Booked ✓' : 'Planning'} | 12-Mo Calendar: ${
        r.plan.annualCalendarShared ? 'Shared ✓' : 'Draft'
      }${
        r.plan.superActivityDestinationNote
          ? ` (${r.plan.superActivityDestinationNote})`
          : ''
      }`
    );
  }
  return lines.join('\n');
}

// ============================================================================
// 3. OLEY ROUNDTABLE BREAKOUT FACILITATOR RUN-OF-SHOW & DEMO PREP KIT
//    (Strictly excludes commissionerPrivateNotes!)
// ============================================================================

export function evaluateRtBreakoutReadiness(state: FieldhouseState): {
  blocksDraftedCount: number;
  isFacilitatorReady: boolean;
  compactBadge: string;
} {
  const ros = resolveWave6Operations(state).rtBreakoutRunOfShow;
  const blocksDraftedCount =
    (ros.openingHook3Min ? 1 : 0) +
    (ros.coreDemo12Min ? 1 : 0) +
    (ros.unitTakeaway5Min ? 1 : 0);
  const isFacilitatorReady = blocksDraftedCount === 3 && ros.avAndHandoutsReady;

  return {
    blocksDraftedCount,
    isFacilitatorReady,
    compactBadge: isFacilitatorReady
      ? '20-Min Run-of-Show Ready ✓'
      : `${blocksDraftedCount}/3 Blocks Drafted`,
  };
}

export function buildRtBreakoutFacilitatorRunSheetText(state: FieldhouseState): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const rt = state.roundtable;
  const ros = resolveWave6Operations(state).rtBreakoutRunOfShow;
  const venue = rt.location || DEFAULT_ROUNDTABLE_LOCATION;

  const lines: string[] = [
    'FRONTIER DISTRICT ROUNDTABLE — 20-MINUTE BREAKOUT FACILITATOR RUN-SHEET',
    `Session Date: ${rt.nextMeetingDate || '2nd Wednesday'} • 7:00 PM Roundtable (${venue})`,
    `Breakout Topic: ${rt.workshopBreakoutTopic || 'Monthly Unit Program Breakout'} (${rt.workshopAudience || 'All Frontier Leaders'})`,
    `Roundtable Team: Andy Rimby (DC/RTC) • Abby Wertman (Frontier DE) • ${profile.name}`,
    `Facilitators: Cub Leaders — ${ros.cubFacilitatorAdult || 'TBD'} | Scouts BSA — ${ros.troopFacilitatorAdult || 'TBD'}`,
    `AV / Printed Copies Status: ${ros.avAndHandoutsReady ? 'Verified Ready ✓' : 'In Prep'}`,
    '',
    `1. OPENING HOOK & QUESTION (3 MIN):\n${ros.openingHook3Min || 'Invite leaders to share one win from this month.'}`,
    '',
    `2. HANDS-ON DEMO / TABLE DISCUSSION (12 MIN):\n${ros.coreDemo12Min || 'Walk through practical unit-level template and peer examples.'}`,
    '',
    `3. MONDAY-NIGHT UNIT TAKEAWAY (5 MIN):\n${ros.unitTakeaway5Min || 'Give every unit 1 concrete action they can use at their next committee or PLC meeting.'}`,
  ];
  return lines.join('\n');
}

// ============================================================================
// 4. DISTRICT EVENT SITE, MEDICAL & WEATHER CONTINGENCY PLAN
// ============================================================================

export function evaluateDistrictEventContingency(state: FieldhouseState): {
  isSiteCleared: boolean;
  weatherPosture: EventWeatherPosture;
  compactBadge: string;
} {
  const ec = resolveWave6Operations(state).districtEventContingency;
  const isSiteCleared =
    ec.hostPermitConfirmed &&
    ec.firstAidAndWarmingStocked &&
    Boolean(ec.nearestUrgentCareNote);

  return {
    isSiteCleared,
    weatherPosture: ec.weatherPosture,
    compactBadge: isSiteCleared
      ? `${ec.weatherPosture.split('—')[0].trim()} • Site Cleared ✓`
      : `${ec.weatherPosture.split('—')[0].trim()} • Verify Permit/EMS`,
  };
}

export function buildDistrictEventContingencyBriefText(state: FieldhouseState): string {
  const ec = resolveWave6Operations(state).districtEventContingency;
  const activeEvent =
    state.districtActivities.find((a) => !state.frontierOnlyFilter || a.isFrontier)?.title ||
    'Frontier District Event';

  const lines: string[] = [
    `FRONTIER DISTRICT EVENT SITE, EMS & WEATHER CONTINGENCY PLAN — ${activeEvent.toUpperCase()}`,
    `Weather & Operating Posture: ${ec.weatherPosture}`,
    `Host Permit / Reservation: ${ec.hostPermitConfirmed ? 'Confirmed ✓' : 'Pending'} | First-Aid & Warming Station: ${
      ec.firstAidAndWarmingStocked ? 'Stocked ✓' : 'Pending'
    }`,
    `Facility / Campmaster Contact: ${ec.campmasterOrFacilityContact || 'Verify on arrival'}`,
    `Nearest Urgent Care / EMS Routing: ${ec.nearestUrgentCareNote || 'Verify local EMS / hospital route'}`,
    `Parking & Trailer Staging: ${ec.parkingAndTrailerNote || 'Standard unit trailer & carpool lot'}`,
    '',
    'GTSS Weather Reminder: Any thunder or lightning triggers an immediate 30-minute shelter hold; e-scooters and e-bikes remain prohibited on event grounds.',
  ];
  return lines.join('\n');
}

// ============================================================================
// 5. TROOP 377F SPECIAL EVENT & COURT OF HONOR HOSPITALITY PLANNER
//    (Aggregate guest count & adult leads only — strictly zero youth PII!)
// ============================================================================

export function evaluateTroop377SpecialEventHospitality(state: FieldhouseState): {
  isEventReady: boolean;
  compactBadge: string;
} {
  const th = resolveWave6Operations(state).troop377Hospitality;
  const isEventReady =
    Boolean(th.eventTitle) && th.ceremonyScriptReady && th.hallSetupVerified;

  return {
    isEventReady,
    compactBadge: !th.eventTitle
      ? 'No Special Event Set'
      : isEventReady
        ? `${th.expectedGuestsCount} Guests • Ready ✓`
        : `${th.expectedGuestsCount} Guests • In Prep`,
  };
}

export function buildTroop377SpecialEventPlanText(state: FieldhouseState): string {
  const th = resolveWave6Operations(state).troop377Hospitality;
  const lines: string[] = [
    `TROOP 377F SPECIAL EVENTS & HOSPITALITY PLAN — ${(th.eventTitle || 'UPCOMING TROOP EVENT').toUpperCase()}`,
    `Date: ${th.eventDate || 'Date TBD'} • Hospitality & Events Lead: ${th.hospitalityLead}`,
    `Expected Attendance (Aggregate Headcount): ${th.expectedGuestsCount} Guests`,
    `Program / Ceremony Script: ${th.ceremonyScriptReady ? 'Ready ✓' : 'Drafting'} | Hall & Table Setup: ${
      th.hallSetupVerified ? 'Verified ✓' : 'Pending'
    }`,
  ];
  if (th.venueSetupNote) {
    lines.push(`Venue, Refreshments & Setup Notes: ${th.venueSetupNote}`);
  }
  lines.push(
    '',
    'Troop 377F Special Events Committee: Chad Geist, Jenna Savitsky, Caryn, Lauren Brensinger, Ryan Parsons'
  );
  return lines.join('\n');
}

// ============================================================================
// 6. TROOP 377F NEW-SCOUT & CROSSOVER FAMILY ONBOARDING TRACKER
//    (Aggregate counts only — strictly zero youth PII!)
// ============================================================================

export interface Troop377OnboardingEvaluation {
  incomingCount: number;
  handbookGap: number;
  shakeoutGap: number;
  parentOrientationHeld: boolean;
  isFullyOnboarded: boolean;
  compactBadge: string;
}

export function evaluateTroop377NewScoutOnboarding(
  state: FieldhouseState
): Troop377OnboardingEvaluation {
  const nso = resolveWave6Operations(state).troop377NewScoutOnboarding;
  const incomingCount = nso.incomingFirstYearCount;
  const handbookGap = Math.max(0, incomingCount - nso.patrolAndHandbookAssignedCount);
  const shakeoutGap = Math.max(0, incomingCount - nso.shakeoutCampoutCompletedCount);
  const isFullyOnboarded =
    incomingCount > 0 &&
    nso.parentOrientationHeld &&
    handbookGap === 0 &&
    shakeoutGap === 0;

  return {
    incomingCount,
    handbookGap,
    shakeoutGap,
    parentOrientationHeld: nso.parentOrientationHeld,
    isFullyOnboarded,
    compactBadge:
      incomingCount === 0
        ? '0 First-Year Scouts Set'
        : isFullyOnboarded
          ? `${incomingCount} First-Yr Onboarded ✓`
          : `${incomingCount} First-Yr • ${handbookGap} Patrol/Book Due`,
  };
}

export function buildTroop377NewFamilyOnboardingText(state: FieldhouseState): string {
  const nso = resolveWave6Operations(state).troop377NewScoutOnboarding;
  const ev = evaluateTroop377NewScoutOnboarding(state);
  const lines: string[] = [
    'TROOP 377F NEW-SCOUT & PARENT WELCOME ONBOARDING SUMMARY',
    `Incoming / First-Year Scouts (Aggregate Count): ${ev.incomingCount}`,
    `Adult Troop Guide / ASM Mentor: ${nso.troopGuideAsmMentor || 'Troop 377F ASM Team'}`,
    `• Parent Welcome & HMSR Orientation: ${nso.parentOrientationHeld ? 'Completed ✓' : 'Scheduled / Pending'}`,
    `• Patrol & Scoutbook/Handbook Assigned: ${nso.patrolAndHandbookAssignedCount}/${ev.incomingCount}`,
    `• Spring Shakeout Campout Completed: ${nso.shakeoutCampoutCompletedCount}/${ev.incomingCount}`,
  ];
  if (nso.hmsrFirstYearProgramNote) {
    lines.push(`HMSR First-Year Camper Prep: ${nso.hmsrFirstYearProgramNote}`);
  }
  lines.push(
    '',
    '2027 Reminder: All bridging youth and registered adult leaders must hold active registration (zero grace period) and current AHMR Parts A & B (plus Part C for HMSR Summer Camp).'
  );
  return lines.join('\n');
}

// ============================================================================
// 7. 2027 DIGITAL SAFEGUARDING, UNIT FUNDRAISING & FISCAL COMPLIANCE REFEREE
// ============================================================================

export type FiscalSafeguarding2027TopicId =
  | 'unit-money-earning-and-accounts'
  | 'digital-two-deep-messaging'
  | 'youth-turning-18-transition'
  | 'ahmr-parts-abc-medical-rules'
  | 'facility-coi-and-contracts';

export interface FiscalSafeguarding2027Ruling {
  id: FiscalSafeguarding2027TopicId;
  shortTitle: string;
  categoryLabel: string;
  verdictBadge: string;
  rulingSummary: string;
  citation: string;
  leaderShareText: string;
}

export const FISCAL_SAFEGUARDING_2027_RULINGS: readonly FiscalSafeguarding2027Ruling[] = [
  {
    id: 'unit-money-earning-and-accounts',
    shortTitle: 'Fundraisers & Scout Accounts',
    categoryLabel: 'Unit Fiscal & Product Sales',
    verdictBadge: 'COUNCIL APPROVAL + NON-PROFIT RULES',
    rulingSummary:
      'Non-council unit fundraisers (such as donut, coffee, or bake sales) require a Unit Money-Earning Application submitted to Hawk Mountain Council in advance. Raffles, games of chance, and direct solicitation of cash donations are prohibited. Unit funds belong to the Chartered Organization for the benefit of the whole unit under IRS private-benefit rules.',
    citation: 'Scouting America Unit Money-Earning Application & Fiscal Policies',
    leaderShareText:
      'Scouting Fiscal Rule: Submit the Unit Money-Earning Application to Council ahead of unit fundraisers; raffles/games of chance are prohibited, and funds remain unit/chartered-org program assets.',
  },
  {
    id: 'digital-two-deep-messaging',
    shortTitle: 'Digital Two-Deep Messaging',
    categoryLabel: 'Youth Protection / SAFEguarding',
    verdictBadge: 'NO 1-ON-1 TEXTS, EMAILS OR DMs',
    rulingSummary:
      'No one-on-one private electronic communication is permitted between any adult leader and a youth member across text, email, phone calls, social media DMs, or chat apps. Always copy another registered adult leader or the Scout’s parent/legal guardian on every digital message.',
    citation: 'Guide to Safe Scouting — Barriers to Abuse (Digital & Electronic Communication)',
    leaderShareText:
      'SAFEguarding Digital Rule: Zero 1-on-1 texts, emails, or DMs between adults and youth — always include a second registered adult leader or the Scout’s parent/guardian.',
  },
  {
    id: 'youth-turning-18-transition',
    shortTitle: 'Scouts Turning 18 Mid-Year',
    categoryLabel: 'Registration, YPT & Tenting',
    verdictBadge: 'ADULT REGISTRATION + SEPARATE TENTING',
    rulingSummary:
      'When a Scouts BSA member turns 18, they must complete Youth Protection / SAFEguarding training, submit an adult registration with criminal background check authorization, and immediately follow adult tenting rules (tenting separately from all youth under 18, with zero 2-year exception across the 18th birthday).',
    citation: 'Early 2027 Guide to Safe Scouting — Youth Protection & Adult Registration',
    leaderShareText:
      'Turning-18 GTSS Rule: At age 18, participants transition immediately to adult SAFEguarding/YPT, adult registration/background check requirements, and separate adult tenting from youth under 18.',
  },
  {
    id: 'ahmr-parts-abc-medical-rules',
    shortTitle: 'Medical Forms Parts A, B & C',
    categoryLabel: 'Annual Health & Medical Record',
    verdictBadge: 'PARTS A+B ALL EVENTS • PART C >72 HRS',
    rulingSummary:
      'Every youth and adult participant needs Annual Health & Medical Record Parts A & B updated annually for all Scouting outings. Part C (pre-participation physical signed by a certified clinician within 12 months) is mandatory for resident summer camp (such as HMSR) and any trek or campout exceeding 72 cumulative hours.',
    citation: 'Guide to Safe Scouting — Medical Information & First Aid (AHMR)',
    leaderShareText:
      'AHMR Medical Rule: Parts A & B are required annually for all outings; Part C clinician physical is required for HMSR resident summer camp and any event over 72 hours.',
  },
  {
    id: 'facility-coi-and-contracts',
    shortTitle: 'Venue Insurance & Contracts',
    categoryLabel: 'Special Events & Chartered Orgs',
    verdictBadge: 'COUNCIL ISSUES COI • NO VOLUNTEER CONTRACTS',
    rulingSummary:
      'When hosting a fundraiser, storefront sale, or district activity at a community venue, request a Certificate of Insurance (COI) through Hawk Mountain Council. Unit volunteers must never sign facility contracts containing broad hold-harmless/indemnification clauses on behalf of Scouting America — route contracts through the Chartered Organization or Council.',
    citation: 'Guide to Safe Scouting — Insurance & Facility Use Agreements',
    leaderShareText:
      'Event Venue Insurance Rule: Request Certificates of Insurance from Hawk Mountain Council ahead of special events, and route any venue contract/indemnification forms to the Chartered Org or Council rather than signing personally.',
  },
] as const;

export function getFiscalSafeguarding2027Ruling(
  topicId: FiscalSafeguarding2027TopicId
): FiscalSafeguarding2027Ruling {
  return (
    FISCAL_SAFEGUARDING_2027_RULINGS.find((r) => r.id === topicId) ||
    FISCAL_SAFEGUARDING_2027_RULINGS[0]
  );
}
