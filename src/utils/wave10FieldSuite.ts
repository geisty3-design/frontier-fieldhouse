import {
  CommissionerAnnualServiceCapstone,
  DistrictEventGearAndTrophyLocker,
  FieldhouseState,
  RtAnnualThemeSlot,
  Troop377CourtOfHonorPlan,
  Troop377HealthFormBinderAudit,
  Wave10OperationsState,
  Wave10UnitAnnualCapstonePlan,
} from '../types';
import {
  countEnteredUnitMetrics,
  formatCompactUnitMetricsSummary,
} from './officialUnitMetrics';
import { resolveActiveProfile } from './v220DefaultsAndHelpers';
import { getActiveYearWindow, isContactInActiveWindow } from './v340Features';
import { DEFAULT_ROUNDTABLE_LOCATION } from './wave1OnboardingSuite';
import { MY_SIX_PORTFOLIO_SPECS } from './wave5FieldSuite';
import { evaluateQuarterlyCommissionerCadence } from './wave9FieldSuite';

// ============================================================================
// 0. CLEAN-SLATE DEFAULTS & RESOLVER (ZERO FAKE NUMBERS, ZERO YOUTH PII)
// ============================================================================

export const TROOP_377_SPECIAL_EVENT_CHAIRS: readonly string[] = [
  'Chad Geist',
  'Jenna Savitsky',
  'Caryn',
  'Lauren Brensinger',
  'Ryan Parsons',
] as const;

export function createEmptyUnitAnnualCapstonePlan(
  unitId: string
): Wave10UnitAnnualCapstonePlan {
  return {
    unitId,
    annualPlanningConferenceHeld: false,
    twelveMonthCalendarPublished: false,
    unitSelfAssessmentReviewed: false,
    topCapstoneStrengthNote: '',
    nextYearPriorityFocusNote: '',
  };
}

export function createEmptyWave10UnitCapstoneMap(): Record<
  string,
  Wave10UnitAnnualCapstonePlan
> {
  const out: Record<string, Wave10UnitAnnualCapstonePlan> = {};
  for (const spec of MY_SIX_PORTFOLIO_SPECS) {
    out[spec.unitId] = createEmptyUnitAnnualCapstonePlan(spec.unitId);
  }
  return out;
}

export const DEFAULT_COMMISSIONER_ANNUAL_CAPSTONE: CommissionerAnnualServiceCapstone = {
  annualContinuingEdEventNote: '',
  continuingEdCompleted: false,
  arrowheadOrExcellenceSubmitted: false,
  myScoutingAnnualSyncVerified: false,
  nextScoutingYearFocusNote: '',
};

export const DEFAULT_DISTRICT_EVENT_GEAR_LOCKER: DistrictEventGearAndTrophyLocker = {
  pinewoodTrackAndTimerStatusNote: '',
  klondikeSignsAndPolesStoredClean: false,
  firstAidManikinsAndKitsRestocked: false,
  perpetualTrophiesEngravedAndReady: false,
  storageCustodianAdult: '',
  storageLocationNote: '',
};

export const DEFAULT_TROOP_377_COURT_OF_HONOR: Troop377CourtOfHonorPlan = {
  courtOfHonorDate: '',
  advancementReportAndCardsPurchased: false,
  youthEmceeAndFlagTeamRehearsed: false,
  refreshmentsAndProgramPrinted: false,
  rankAndAwardPresentationsCount: 0,
  eventChairAdult: 'Chad Geist',
};

export const DEFAULT_TROOP_377_HEALTH_BINDER: Troop377HealthFormBinderAudit = {
  activeYouthFormsCurrentCount: 0,
  activeAdultFormsCurrentCount: 0,
  formsExpiringWithin60DaysCount: 0,
  lockedPrivacyBinderVerified: false,
  campoutFirstAidKitAndEpiCheck: false,
  medicalRecordsCoordinatorAdult: '',
};

export const DEFAULT_WAVE10_OPERATIONS: Wave10OperationsState = {
  unitAnnualCapstoneByUnit: createEmptyWave10UnitCapstoneMap(),
  commissionerAnnualCapstone: { ...DEFAULT_COMMISSIONER_ANNUAL_CAPSTONE },
  rtAnnualThemes: [],
  rtAnnualCalendarPublishedToUnits: false,
  districtEventGearLocker: { ...DEFAULT_DISTRICT_EVENT_GEAR_LOCKER },
  troop377CourtOfHonor: { ...DEFAULT_TROOP_377_COURT_OF_HONOR },
  troop377HealthBinder: { ...DEFAULT_TROOP_377_HEALTH_BINDER },
};

export function resolveWave10Operations(
  stateOrRaw?: FieldhouseState | Wave10OperationsState | null
): Wave10OperationsState {
  const raw: Partial<Wave10OperationsState> =
    stateOrRaw && 'units' in stateOrRaw && 'contacts' in stateOrRaw
      ? stateOrRaw.wave10Operations || {}
      : (stateOrRaw as Partial<Wave10OperationsState>) || {};

  const capstoneMap = createEmptyWave10UnitCapstoneMap();
  const incomingUnits = raw.unitAnnualCapstoneByUnit || {};
  for (const spec of MY_SIX_PORTFOLIO_SPECS) {
    const item = incomingUnits[spec.unitId];
    if (item) {
      capstoneMap[spec.unitId] = {
        unitId: spec.unitId,
        annualPlanningConferenceHeld: Boolean(item.annualPlanningConferenceHeld),
        twelveMonthCalendarPublished: Boolean(item.twelveMonthCalendarPublished),
        unitSelfAssessmentReviewed: Boolean(item.unitSelfAssessmentReviewed),
        topCapstoneStrengthNote: item.topCapstoneStrengthNote || '',
        nextYearPriorityFocusNote: item.nextYearPriorityFocusNote || '',
      };
    }
  }

  const rawComm: Partial<CommissionerAnnualServiceCapstone> =
    raw.commissionerAnnualCapstone || {};
  const rawLocker: Partial<DistrictEventGearAndTrophyLocker> =
    raw.districtEventGearLocker || {};
  const rawCoh: Partial<Troop377CourtOfHonorPlan> = raw.troop377CourtOfHonor || {};
  const rawBinder: Partial<Troop377HealthFormBinderAudit> =
    raw.troop377HealthBinder || {};

  const themes: RtAnnualThemeSlot[] = Array.isArray(raw.rtAnnualThemes)
    ? raw.rtAnnualThemes
        .filter((t) => Boolean(t && t.id))
        .map((t, idx) => ({
          id: t.id || `rtt-${idx}`,
          monthLabel: (t.monthLabel || '').trim(),
          coreTheme: (t.coreTheme || '').trim(),
          cubBreakoutLead: (t.cubBreakoutLead || '').trim(),
          troopBreakoutLead: (t.troopBreakoutLead || '').trim(),
          confirmed: Boolean(t.confirmed),
          updatedAt: t.updatedAt || '',
        }))
    : [];

  return {
    unitAnnualCapstoneByUnit: capstoneMap,
    commissionerAnnualCapstone: {
      annualContinuingEdEventNote: rawComm.annualContinuingEdEventNote || '',
      continuingEdCompleted: Boolean(rawComm.continuingEdCompleted),
      arrowheadOrExcellenceSubmitted: Boolean(rawComm.arrowheadOrExcellenceSubmitted),
      myScoutingAnnualSyncVerified: Boolean(rawComm.myScoutingAnnualSyncVerified),
      nextScoutingYearFocusNote: rawComm.nextScoutingYearFocusNote || '',
    },
    rtAnnualThemes: themes,
    rtAnnualCalendarPublishedToUnits: Boolean(raw.rtAnnualCalendarPublishedToUnits),
    districtEventGearLocker: {
      pinewoodTrackAndTimerStatusNote:
        rawLocker.pinewoodTrackAndTimerStatusNote || '',
      klondikeSignsAndPolesStoredClean: Boolean(
        rawLocker.klondikeSignsAndPolesStoredClean
      ),
      firstAidManikinsAndKitsRestocked: Boolean(
        rawLocker.firstAidManikinsAndKitsRestocked
      ),
      perpetualTrophiesEngravedAndReady: Boolean(
        rawLocker.perpetualTrophiesEngravedAndReady
      ),
      storageCustodianAdult: rawLocker.storageCustodianAdult || '',
      storageLocationNote: rawLocker.storageLocationNote || '',
    },
    troop377CourtOfHonor: {
      courtOfHonorDate: rawCoh.courtOfHonorDate || '',
      advancementReportAndCardsPurchased: Boolean(
        rawCoh.advancementReportAndCardsPurchased
      ),
      youthEmceeAndFlagTeamRehearsed: Boolean(rawCoh.youthEmceeAndFlagTeamRehearsed),
      refreshmentsAndProgramPrinted: Boolean(rawCoh.refreshmentsAndProgramPrinted),
      rankAndAwardPresentationsCount: Math.max(
        0,
        Number(rawCoh.rankAndAwardPresentationsCount) || 0
      ),
      eventChairAdult: rawCoh.eventChairAdult || 'Chad Geist',
    },
    troop377HealthBinder: {
      activeYouthFormsCurrentCount: Math.max(
        0,
        Number(rawBinder.activeYouthFormsCurrentCount) || 0
      ),
      activeAdultFormsCurrentCount: Math.max(
        0,
        Number(rawBinder.activeAdultFormsCurrentCount) || 0
      ),
      formsExpiringWithin60DaysCount: Math.max(
        0,
        Number(rawBinder.formsExpiringWithin60DaysCount) || 0
      ),
      lockedPrivacyBinderVerified: Boolean(rawBinder.lockedPrivacyBinderVerified),
      campoutFirstAidKitAndEpiCheck: Boolean(
        rawBinder.campoutFirstAidKitAndEpiCheck
      ),
      medicalRecordsCoordinatorAdult:
        rawBinder.medicalRecordsCoordinatorAdult || '',
    },
  };
}

// ============================================================================
// 1. UNIT ANNUAL PROGRAM & THRIVING-UNIT CAPSTONE REVIEW
//    (Strictly excludes confidentialCoachingNote!)
// ============================================================================

export interface UnitAnnualCapstoneRow {
  unitId: string;
  badgeLabel: string;
  enteredMetricsCount: number;
  metricsSummaryLabel: string;
  plan: Wave10UnitAnnualCapstonePlan;
  checksCompletedCount: number;
  isAnnualCapstoneComplete: boolean;
}

export interface PortfolioAnnualCapstoneSummary {
  rows: UnitAnnualCapstoneRow[];
  annualPlannedUnitsCount: number;
  calendarsPublishedCount: number;
  compactBadge: string;
}

export function evaluatePortfolioAnnualCapstone(
  state: FieldhouseState
): PortfolioAnnualCapstoneSummary {
  const w10 = resolveWave10Operations(state);
  const rows: UnitAnnualCapstoneRow[] = MY_SIX_PORTFOLIO_SPECS.map((spec) => {
    const unit = state.units.find((u) => u.id === spec.unitId);
    const plan = w10.unitAnnualCapstoneByUnit[spec.unitId];
    const checks =
      (plan.annualPlanningConferenceHeld ? 1 : 0) +
      (plan.twelveMonthCalendarPublished ? 1 : 0) +
      (plan.unitSelfAssessmentReviewed ? 1 : 0);
    return {
      unitId: spec.unitId,
      badgeLabel: spec.badgeLabel,
      enteredMetricsCount: unit ? countEnteredUnitMetrics(unit) : 0,
      metricsSummaryLabel: unit
        ? formatCompactUnitMetricsSummary(unit)
        : '— (0/6)',
      plan,
      checksCompletedCount: checks,
      isAnnualCapstoneComplete: checks === 3,
    };
  });

  const annualPlannedUnitsCount = rows.filter(
    (r) => r.isAnnualCapstoneComplete
  ).length;
  const calendarsPublishedCount = rows.filter(
    (r) => r.plan.twelveMonthCalendarPublished
  ).length;

  return {
    rows,
    annualPlannedUnitsCount,
    calendarsPublishedCount,
    compactBadge: `Annual Capstone ${annualPlannedUnitsCount}/6 • 12-Mo Calendars ${calendarsPublishedCount}/6`,
  };
}

export function buildUnitAnnualCapstoneBrief(
  state: FieldhouseState,
  unitId?: string | null
): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const summary = evaluatePortfolioAnnualCapstone(state);
  const targets = unitId
    ? summary.rows.filter((r) => r.unitId === unitId)
    : summary.rows;

  const lines: string[] = [
    unitId && targets.length > 0
      ? `ANNUAL PROGRAM & THRIVING-UNIT REVIEW — ${targets[0].badgeLabel.toUpperCase()}`
      : 'FRONTIER 6-UNIT ANNUAL PROGRAM & THRIVING-UNIT CAPSTONE BRIEF',
    `Prepared by: ${profile.name}, Unit Commissioner (${profile.district}, ${profile.council})`,
    '',
  ];

  for (const r of targets) {
    lines.push(
      `• ${r.badgeLabel}: Planning Conference ${r.plan.annualPlanningConferenceHeld ? 'Held ✓' : 'Pending'} | 12-Mo Calendar ${r.plan.twelveMonthCalendarPublished ? 'Published ✓' : 'Pending'} | Unit Self-Review ${r.plan.unitSelfAssessmentReviewed ? 'Complete ✓' : 'Pending'}`
    );
    lines.push(`  my.scouting Snapshot: ${r.metricsSummaryLabel}`);
    if (r.plan.topCapstoneStrengthNote || r.plan.nextYearPriorityFocusNote) {
      lines.push(
        `  Celebrated Strength: ${r.plan.topCapstoneStrengthNote || 'Steady Scouting program'} • Next-Year Unit Goal: ${r.plan.nextYearPriorityFocusNote || 'Leader-selected annual focus'}`
      );
    }
  }
  return lines.join('\n');
}

// ============================================================================
// 2. COMMISSIONER YEAR-END SERVICE PORTFOLIO & CONTINUING-ED CAPSTONE
// ============================================================================

export interface CommissionerCapstoneEvaluation {
  unitsAtFivePlusContactsCount: number;
  totalActiveWindowContacts: number;
  quarterlyCadencePct: number;
  isYearEndCapstoneReady: boolean;
  compactBadge: string;
}

export function evaluateCommissionerAnnualCapstone(
  state: FieldhouseState
): CommissionerCapstoneEvaluation {
  const w10 = resolveWave10Operations(state);
  const c = w10.commissionerAnnualCapstone;
  const qtr = evaluateQuarterlyCommissionerCadence(state);
  const window = getActiveYearWindow(
    state.contacts,
    Boolean(state.commissionerRecognition?.useScoutingYear)
  );

  let unitsAtFivePlus = 0;
  let totalContacts = 0;
  for (const spec of MY_SIX_PORTFOLIO_SPECS) {
    const cnt = state.contacts.filter(
      (entry) =>
        entry.unitId === spec.unitId &&
        isContactInActiveWindow(entry.contactDate, window)
    ).length;
    totalContacts += cnt;
    if (cnt >= 5) unitsAtFivePlus += 1;
  }

  const ready =
    c.continuingEdCompleted &&
    c.myScoutingAnnualSyncVerified &&
    c.arrowheadOrExcellenceSubmitted;

  return {
    unitsAtFivePlusContactsCount: unitsAtFivePlus,
    totalActiveWindowContacts: totalContacts,
    quarterlyCadencePct: qtr.completionPct,
    isYearEndCapstoneReady: ready,
    compactBadge: ready
      ? `Year-End Capstone Ready ✓ (${unitsAtFivePlus}/6 @ 5+ Contacts)`
      : `${unitsAtFivePlus}/6 Units @ 5+ • ${totalContacts} Contacts`,
  };
}

export function buildCommissionerAnnualCapstoneText(
  state: FieldhouseState
): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const c = resolveWave10Operations(state).commissionerAnnualCapstone;
  const ev = evaluateCommissionerAnnualCapstone(state);
  return [
    'FRONTIER DISTRICT — UNIT COMMISSIONER YEAR-END SERVICE PORTFOLIO SUMMARY',
    `Commissioner: ${profile.name} (BSA ID: ${profile.bsaId}) • ${profile.district}, ${profile.council}`,
    `Portfolio Coverage: ${ev.unitsAtFivePlusContactsCount}/6 Frontier Units at 5+ Logged Contacts (${ev.totalActiveWindowContacts} total contacts) • Quarterly Cadence: ${ev.quarterlyCadencePct}%`,
    `• Continuing Education (${c.annualContinuingEdEventNote || 'CCS / Commissioner Training'}): ${c.continuingEdCompleted ? 'Completed ✓' : 'In Progress'}`,
    `• All Contacts Synced to my.scouting Commissioner Tools: ${c.myScoutingAnnualSyncVerified ? 'Verified ✓' : 'Pending'}`,
    `• Commissioner Award of Excellence / Arrowhead Application Submitted: ${c.arrowheadOrExcellenceSubmitted ? 'Submitted ✓' : 'Pending'}`,
    c.nextScoutingYearFocusNote.trim()
      ? `Next Scouting Year Priority: ${c.nextScoutingYearFocusNote.trim()}`
      : '',
  ]
    .filter(Boolean)
    .join('\n');
}

// ============================================================================
// 3. FRONTIER ROUNDTABLE ANNUAL PROGRAM CALENDAR & THEME ARC PLANNER
//    (Strictly excludes commissionerPrivateNotes!)
// ============================================================================

export interface RtAnnualThemeEvaluation {
  totalPlannedMonthsCount: number;
  confirmedMonthsCount: number;
  publishedToUnits: boolean;
  compactBadge: string;
}

export function evaluateRtAnnualThemeCalendar(
  state: FieldhouseState
): RtAnnualThemeEvaluation {
  const w10 = resolveWave10Operations(state);
  const confirmed = w10.rtAnnualThemes.filter((t) => t.confirmed).length;
  return {
    totalPlannedMonthsCount: w10.rtAnnualThemes.length,
    confirmedMonthsCount: confirmed,
    publishedToUnits: w10.rtAnnualCalendarPublishedToUnits,
    compactBadge:
      w10.rtAnnualThemes.length === 0
        ? '0 Months Planned'
        : `${confirmed}/${w10.rtAnnualThemes.length} Themes Confirmed${w10.rtAnnualCalendarPublishedToUnits ? ' • Published ✓' : ''}`,
  };
}

export function buildRtAnnualThemeScheduleText(state: FieldhouseState): string {
  const w10 = resolveWave10Operations(state);
  const venue = state.roundtable.location || DEFAULT_ROUNDTABLE_LOCATION;
  const lines: string[] = [
    'FRONTIER DISTRICT ROUNDTABLE — ANNUAL MONTHLY THEME & BREAKOUT SCHEDULE',
    `2nd Wednesdays (7:00 PM RT) • Venue: ${venue}`,
    `Roundtable Staff: Andy Rimby (District/RT Commissioner) • Abby Wertman (Frontier DE) • Chad Geist`,
    `Published to Frontier Unit Leaders: ${w10.rtAnnualCalendarPublishedToUnits ? 'Published ✓' : 'Draft'}`,
    '',
  ];
  if (w10.rtAnnualThemes.length === 0) {
    lines.push('• Add monthly themes below to build the annual Oley Roundtable program arc.');
  } else {
    for (const slot of w10.rtAnnualThemes) {
      lines.push(
        `• ${slot.monthLabel || 'Month TBD'} — ${slot.coreTheme || 'Theme TBD'} [${slot.confirmed ? 'Confirmed ✓' : 'Draft'}] (Cub Lead: ${slot.cubBreakoutLead || 'TBD'} | Scouts BSA Lead: ${slot.troopBreakoutLead || 'TBD'})`
      );
    }
  }
  return lines.join('\n');
}

// ============================================================================
// 4. FRONTIER DISTRICT EVENT GEAR, PINEWOOD/KLONDIKE & TROPHY LOCKER INVENTORY
// ============================================================================

export interface DistrictGearLockerEvaluation {
  checksPassedCount: number;
  isLockerVerified: boolean;
  compactBadge: string;
}

export function evaluateDistrictEventGearLocker(
  state: FieldhouseState
): DistrictGearLockerEvaluation {
  const g = resolveWave10Operations(state).districtEventGearLocker;
  const checks =
    (g.klondikeSignsAndPolesStoredClean ? 1 : 0) +
    (g.firstAidManikinsAndKitsRestocked ? 1 : 0) +
    (g.perpetualTrophiesEngravedAndReady ? 1 : 0);
  const verified = checks === 3 && Boolean(g.storageCustodianAdult.trim());
  return {
    checksPassedCount: checks,
    isLockerVerified: verified,
    compactBadge: verified
      ? 'District Gear & Trophies Verified ✓'
      : `District Gear ${checks}/3 Verified`,
  };
}

export function buildDistrictEventGearLockerText(state: FieldhouseState): string {
  const g = resolveWave10Operations(state).districtEventGearLocker;
  return [
    'FRONTIER DISTRICT ACTIVITIES — EVENT GEAR, TRACK & PERPETUAL TROPHY INVENTORY',
    `Custodian: ${g.storageCustodianAdult || 'TBD'} • Storage Location: ${g.storageLocationNote || 'Verify District Storage / Trailer'}`,
    `Pinewood / Race Timer & Track Note: ${g.pinewoodTrackAndTimerStatusNote || 'Verify timer & track case'}`,
    `• Klondike Station Signs, Boundary Poles & Sled Flags Stored Dry: ${g.klondikeSignsAndPolesStoredClean ? 'Verified ✓' : 'Check'}`,
    `• First Aid Meet Moulage Kits, Splints & Training Supplies Restocked: ${g.firstAidManikinsAndKitsRestocked ? 'Verified ✓' : 'Check'}`,
    `• Frontier Perpetual Trophies & Plaques Accounted For / Engraved: ${g.perpetualTrophiesEngravedAndReady ? 'Verified ✓' : 'Check'}`,
  ].join('\n');
}

// ============================================================================
// 5. TROOP 377F COURT OF HONOR & FAMILY RECOGNITION NIGHT PLANNER
//    (Aggregate award counts only — strictly zero youth names/PII!)
// ============================================================================

export interface Troop377CourtOfHonorEvaluation {
  checksPassedCount: number;
  isCeremonyReady: boolean;
  compactBadge: string;
}

export function evaluateTroop377CourtOfHonor(
  state: FieldhouseState
): Troop377CourtOfHonorEvaluation {
  const c = resolveWave10Operations(state).troop377CourtOfHonor;
  const checks =
    (c.advancementReportAndCardsPurchased ? 1 : 0) +
    (c.youthEmceeAndFlagTeamRehearsed ? 1 : 0) +
    (c.refreshmentsAndProgramPrinted ? 1 : 0);
  const ready = checks === 3 && Boolean(c.courtOfHonorDate.trim());
  return {
    checksPassedCount: checks,
    isCeremonyReady: ready,
    compactBadge: ready
      ? `CoH Ready ✓ (${c.rankAndAwardPresentationsCount} Awards)`
      : c.courtOfHonorDate.trim()
        ? `CoH ${c.courtOfHonorDate} (${checks}/3)`
        : `CoH ${checks}/3 Prep`,
  };
}

export function buildTroop377CourtOfHonorText(state: FieldhouseState): string {
  const c = resolveWave10Operations(state).troop377CourtOfHonor;
  return [
    'TROOP 377F COURT OF HONOR & FAMILY RECOGNITION NIGHT LOGISTICS',
    `Date: ${c.courtOfHonorDate || 'TBD'} • Special Events Lead: ${c.eventChairAdult} (Aggregate counts only — zero youth PII)`,
    `• Aggregate Rank, Merit Badge & Special Award Presentations Packaged: ${c.rankAndAwardPresentationsCount}`,
    `• Scoutbook+ Advancement Report Filed & Pocket Certificates/Patches Purchased: ${c.advancementReportAndCardsPurchased ? 'Ready ✓' : 'Pending'}`,
    `• SPL / Youth Emcee Script, Candlelight & Color Guard Rehearsed: ${c.youthEmceeAndFlagTeamRehearsed ? 'Ready ✓' : 'Pending'}`,
    `• Printed Family Programs, Tables & Fellowship Refreshments Set: ${c.refreshmentsAndProgramPrinted ? 'Ready ✓' : 'Pending'}`,
  ].join('\n');
}

// ============================================================================
// 6. TROOP 377F HEALTH FORM (AHMR PARTS A/B/C) ANNUAL EXPIRATION & BINDER AUDIT
//    (Aggregate counts & storage controls only — zero youth/medical PII!)
// ============================================================================

export interface Troop377HealthBinderEvaluation {
  totalCurrentFormsCount: number;
  isBinderCompliant: boolean;
  compactBadge: string;
}

export function evaluateTroop377HealthBinder(
  state: FieldhouseState
): Troop377HealthBinderEvaluation {
  const b = resolveWave10Operations(state).troop377HealthBinder;
  const totalCurrent =
    b.activeYouthFormsCurrentCount + b.activeAdultFormsCurrentCount;
  const compliant =
    totalCurrent > 0 &&
    b.formsExpiringWithin60DaysCount === 0 &&
    b.lockedPrivacyBinderVerified &&
    b.campoutFirstAidKitAndEpiCheck;

  return {
    totalCurrentFormsCount: totalCurrent,
    isBinderCompliant: compliant,
    compactBadge: compliant
      ? `AHMR Binder Ready ✓ (${totalCurrent} Current)`
      : b.formsExpiringWithin60DaysCount > 0
        ? `AHMR: ${b.formsExpiringWithin60DaysCount} Expiring <60d`
        : `AHMR ${totalCurrent} Current`,
  };
}

export function buildTroop377HealthBinderText(state: FieldhouseState): string {
  const b = resolveWave10Operations(state).troop377HealthBinder;
  return [
    'TROOP 377F ANNUAL HEALTH & MEDICAL RECORD (AHMR) BINDER & PRIVACY AUDIT',
    `Medical Records Coordinator: ${b.medicalRecordsCoordinatorAdult || 'TBD'} (Aggregate counts only — zero individual medical PII)`,
    `• Current Active Youth AHMRs (Parts A/B, +C for >72h): ${b.activeYouthFormsCurrentCount}`,
    `• Current Active Adult AHMRs on File: ${b.activeAdultFormsCurrentCount}`,
    `• Forms Expiring Within Next 60 Days (Renewal Notice Needed): ${b.formsExpiringWithin60DaysCount}`,
    `• Locked / Controlled-Access Privacy Binder & Paper-Only GTSS Storage Verified: ${b.lockedPrivacyBinderVerified ? 'Verified ✓' : 'Check'}`,
    `• Troop First-Aid Kit & Emergency Medication Carry Protocol Checked: ${b.campoutFirstAidKitAndEpiCheck ? 'Verified ✓' : 'Check'}`,
  ].join('\n');
}

// ============================================================================
// 7. 2027 DIGITAL DEVICES, SPECIAL NEEDS, INTERFAITH, RESTROOMS & CHARTER REFEREE
// ============================================================================

export interface InclusionAndRenewal2027Ruling {
  id: string;
  shortTitle: string;
  categoryLabel: string;
  verdictBadge: string;
  rulingSummary: string;
  citation: string;
  leaderShareText: string;
}

export const INCLUSION_AND_RENEWAL_2027_RULINGS: readonly InclusionAndRenewal2027Ruling[] =
  [
    {
      id: 'digital-safety-and-personal-devices',
      shortTitle: 'Phones, Photos & Digital Barriers',
      categoryLabel: 'SAFEguarding Digital & Photo Policy',
      verdictBadge: 'ZERO 1-ON-1 TEXTS/DMs • NO TENT/SHOWER CAMERAS',
      rulingSummary:
        'All electronic communication between adults and youth must copy a second registered adult leader or the Scout’s parent/guardian. Cameras and smartphones are strictly prohibited inside tents, showers, restrooms, or changing areas, and unit social-media photos must never pair full youth names with location metadata.',
      citation: 'Early 2027 Barriers to Abuse — Digital & Social Media Safety',
      leaderShareText:
        'Digital SAFEguarding Rule: Always CC a parent or second registered adult on any message to a youth, prohibit cameras/phones in tents, showers, and restrooms, and omit youth full names on public unit posts.',
    },
    {
      id: 'special-needs-and-advancement-accommodations-gta-10',
      shortTitle: 'Special Needs & GTA 10.0 Accommodations',
      categoryLabel: 'Inclusive Scouting & Advancement',
      verdictBadge: 'CUB "DO YOUR BEST" • COUNCIL-APPROVED TROOP ALTS',
      rulingSummary:
        'In Cub Scouting, Cubmasters and Den Leaders may adapt requirements locally under the "Do Your Best" standard. In Scouts BSA, individual requirement substitutions for documented physical, cognitive, or developmental disabilities require formal council Advancement Committee approval under Guide to Advancement Section 10.0 (registration beyond age 18 is also available when approved).',
      citation: 'Guide to Advancement 2027 — Section 10.0 Advancement for Members With Special Needs',
      leaderShareText:
        'GTA 10.0 Accommodations Rule: Cub Scout requirements flex locally via "Do Your Best"; Scouts BSA rank/Eagle alternative requirements are approved through Hawk Mountain Council Advancement Committee.',
    },
    {
      id: 'religious-emblems-and-interfaith-services',
      shortTitle: 'Duty to God & Interfaith Services',
      categoryLabel: 'Reverence & Non-Sectarian Worship',
      verdictBadge: 'RESPECT ALL FAITHS • NEVER MANDATE SECTARIAN RITES',
      rulingSummary:
        'Scouting is non-sectarian: weekend campout "Scouts’ Own" interfaith services should be welcoming and respectful of every Scout’s family faith tradition without pressuring any youth to participate in sectarian liturgy. Religious emblems are earned through a family’s own faith leader/counselor and recognized with the Scouting America religious knot.',
      citation: 'Guide to Safe Scouting & Guide to Advancement — Duty to God',
      leaderShareText:
        'Duty to God Rule: Keep campout Scouts’ Own services inclusive and respectful of every family’s faith tradition; religious emblem requirements are signed off by the Scout’s own religious leader.',
    },
    {
      id: 'youth-protection-barriers-in-camp-showers-restrooms',
      shortTitle: 'Camp Showers, Latrines & Privacy',
      categoryLabel: 'Camp Facility Barriers to Abuse',
      verdictBadge: 'SEPARATE ADULT/YOUTH TIMES OR SINGLE-LOCK STALLS',
      rulingSummary:
        'Separate shower and restroom facilities must be provided for male and female participants as well as separate adult and youth shower schedules (or individually lockable single-person stalls). Adults monitor safety from outside common multi-stall youth facilities unless an immediate health/safety emergency requires two-adult intervention.',
      citation: 'Early 2027 Guide to Safe Scouting — Restrooms & Shower Facilities',
      leaderShareText:
        'GTSS Camp Facility Rule: Use individually locked single stalls or posted separate youth vs. adult shower times; adults supervise from outside multi-stall youth facilities except in a two-adult emergency.',
    },
    {
      id: 'unit-charter-renewal-and-feb-2028-common-cycle',
      shortTitle: 'Charter Agreement & Common Feb 2028 Cycle',
      categoryLabel: 'Unit Charter & Individual Membership',
      verdictBadge: 'ZERO GRACE JAN 1, 2027 • COMMON FEB 2028 TARGET',
      rulingSummary:
        'With individual 12-month youth/adult renewals decoupled from unit charters and grace periods eliminated effective January 1, 2027, every youth and adult must hold active paid registration to attend meetings or campouts. Units renew their annual Chartered Organization Agreement with Key-3 + COR approval while aligning toward the February 2028 common unit cycle.',
      citation: 'Scouting America 2027 Membership & Unit Renewal Operations Guide',
      leaderShareText:
        '2027 Charter & Renewal Rule: Every youth and adult needs active non-expired registration (zero grace period after Dec 31, 2026), while unit Key-3 + COR renew the annual charter toward the Feb 2028 common cycle.',
    },
  ];

export function getInclusionAndRenewal2027Ruling(
  topicId: string
): InclusionAndRenewal2027Ruling {
  return (
    INCLUSION_AND_RENEWAL_2027_RULINGS.find((r) => r.id === topicId) ||
    INCLUSION_AND_RENEWAL_2027_RULINGS[0]
  );
}
