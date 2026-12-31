import {
  ContactFormat,
  FieldhouseState,
  LiveUnitVisitScratchpad,
  RtMonthlyAttendanceSnapshot,
  Season2Wave1OperationsState,
  Troop377ParentInfoSheetPlan,
  UnitContactEntry,
  UnitMeetingNightObservation,
} from '../types';
import { resolveActiveProfile } from './v220DefaultsAndHelpers';
import { DEFAULT_ROUNDTABLE_LOCATION } from './wave1OnboardingSuite';
import { MY_SIX_PORTFOLIO_SPECS } from './wave5FieldSuite';
import { FRONTIER_44_UNIT_CODES } from './wave9FieldSuite';

// ============================================================================
// 0. CLEAN-SLATE DEFAULTS & RESOLVER (ZERO FAKE NUMBERS, ZERO YOUTH PII)
// ============================================================================

export const MY_SIX_RT_CODE_BY_UNIT_ID: Record<string, string> = {
  'pack-307': 'P-307F',
  'pack-333': 'P-333F',
  'pack-358': 'P-358B',
  'troop-358': 'T-358B',
  'pack-585': 'P-585F',
  'troop-585': 'T-585F',
};

export const VALID_CONTACT_FORMATS: readonly ContactFormat[] = [
  'In-Person Visit',
  'Phone/Text',
  'Email Outreach',
  'Committee Meeting',
  'District Event',
] as const;

export const DEFAULT_VISIT_SCRATCHPAD: LiveUnitVisitScratchpad = {
  activeUnitId: 'pack-307',
  visitDate: '',
  contactFormat: 'In-Person Visit',
  leadersPresentNote: '',
  quickStrengthsJot: '',
  quickGoalsJot: '',
  nextFollowUpJot: '',
  nextFollowUpDueDate: '',
};

export function createEmptyMeetingObservation(
  unitId: string
): UnitMeetingNightObservation {
  return {
    unitId,
    lastObservedDate: '',
    youthLedOpeningAndFlags: false,
    denOrPatrolBreakoutActive: false,
    handsOnGameOrSkillChallenge: false,
    pacingAndClosingMinuteOnTime: false,
    positiveHighlightNote: '',
  };
}

export function createEmptyMeetingObservationsMap(): Record<
  string,
  UnitMeetingNightObservation
> {
  const out: Record<string, UnitMeetingNightObservation> = {};
  for (const spec of MY_SIX_PORTFOLIO_SPECS) {
    out[spec.unitId] = createEmptyMeetingObservation(spec.unitId);
  }
  return out;
}

export const DEFAULT_TROOP_377_PARENT_INFO_SHEET: Troop377ParentInfoSheetPlan = {
  departureMeetTimeAndSpot: '',
  returnEstimateTimeAndSpot: '',
  venueAddressAnd911Note: '',
  perScoutFeeDollars: 0,
  feeDueDate: '',
  emergencyAdultContactNote: '',
  gearHighlightNote: '',
  ahmrAndPermissionReminderIncluded: true,
};

export const DEFAULT_SEASON2_WAVE1_OPERATIONS: Season2Wave1OperationsState = {
  visitScratchpad: { ...DEFAULT_VISIT_SCRATCHPAD },
  meetingObservationsByUnit: createEmptyMeetingObservationsMap(),
  rtMonthlyAttendanceHistory: [],
  troop377ParentInfoSheet: { ...DEFAULT_TROOP_377_PARENT_INFO_SHEET },
};

export function resolveSeason2Wave1Operations(
  stateOrRaw?: FieldhouseState | Season2Wave1OperationsState | null
): Season2Wave1OperationsState {
  const raw: Partial<Season2Wave1OperationsState> =
    stateOrRaw && 'units' in stateOrRaw && 'contacts' in stateOrRaw
      ? stateOrRaw.season2Wave1Operations || {}
      : (stateOrRaw as Partial<Season2Wave1OperationsState>) || {};

  const rawPad: Partial<LiveUnitVisitScratchpad> = raw.visitScratchpad || {};
  const validUnitIds = new Set(MY_SIX_PORTFOLIO_SPECS.map((s) => s.unitId));
  const resolvedUnitId =
    rawPad.activeUnitId && validUnitIds.has(rawPad.activeUnitId)
      ? rawPad.activeUnitId
      : 'pack-307';
  const resolvedFormat: ContactFormat =
    rawPad.contactFormat &&
    (VALID_CONTACT_FORMATS as readonly string[]).includes(rawPad.contactFormat)
      ? rawPad.contactFormat
      : 'In-Person Visit';

  const obsMap = createEmptyMeetingObservationsMap();
  const incomingObs = raw.meetingObservationsByUnit || {};
  for (const spec of MY_SIX_PORTFOLIO_SPECS) {
    const item = incomingObs[spec.unitId];
    if (item) {
      obsMap[spec.unitId] = {
        unitId: spec.unitId,
        lastObservedDate: item.lastObservedDate || '',
        youthLedOpeningAndFlags: Boolean(item.youthLedOpeningAndFlags),
        denOrPatrolBreakoutActive: Boolean(item.denOrPatrolBreakoutActive),
        handsOnGameOrSkillChallenge: Boolean(item.handsOnGameOrSkillChallenge),
        pacingAndClosingMinuteOnTime: Boolean(item.pacingAndClosingMinuteOnTime),
        positiveHighlightNote: item.positiveHighlightNote || '',
      };
    }
  }

  const history: RtMonthlyAttendanceSnapshot[] = Array.isArray(
    raw.rtMonthlyAttendanceHistory
  )
    ? raw.rtMonthlyAttendanceHistory
        .filter((h) => Boolean(h && h.monthIso && h.monthIso.trim()))
        .map((h, idx) => ({
          id: h.id || `rtm-${h.monthIso.trim()}-${idx}`,
          monthIso: h.monthIso.trim(),
          presentUnitCodes: Array.isArray(h.presentUnitCodes)
            ? Array.from(
                new Set(h.presentUnitCodes.map((c) => (c || '').trim()).filter(Boolean))
              )
            : [],
          updatedAt: h.updatedAt || '',
        }))
        .sort((a, b) => b.monthIso.localeCompare(a.monthIso))
    : [];

  const rawSheet: Partial<Troop377ParentInfoSheetPlan> =
    raw.troop377ParentInfoSheet || {};

  return {
    visitScratchpad: {
      activeUnitId: resolvedUnitId,
      visitDate: rawPad.visitDate || '',
      contactFormat: resolvedFormat,
      leadersPresentNote: rawPad.leadersPresentNote || '',
      quickStrengthsJot: rawPad.quickStrengthsJot || '',
      quickGoalsJot: rawPad.quickGoalsJot || '',
      nextFollowUpJot: rawPad.nextFollowUpJot || '',
      nextFollowUpDueDate: rawPad.nextFollowUpDueDate || '',
    },
    meetingObservationsByUnit: obsMap,
    rtMonthlyAttendanceHistory: history,
    troop377ParentInfoSheet: {
      departureMeetTimeAndSpot: rawSheet.departureMeetTimeAndSpot || '',
      returnEstimateTimeAndSpot: rawSheet.returnEstimateTimeAndSpot || '',
      venueAddressAnd911Note: rawSheet.venueAddressAnd911Note || '',
      perScoutFeeDollars: Math.max(0, Number(rawSheet.perScoutFeeDollars) || 0),
      feeDueDate: rawSheet.feeDueDate || '',
      emergencyAdultContactNote: rawSheet.emergencyAdultContactNote || '',
      gearHighlightNote: rawSheet.gearHighlightNote || '',
      ahmrAndPermissionReminderIncluded:
        rawSheet.ahmrAndPermissionReminderIncluded !== undefined
          ? Boolean(rawSheet.ahmrAndPermissionReminderIncluded)
          : true,
    },
  };
}

// ============================================================================
// 1. 1-TAP LIVE UNIT VISIT MODE ("IN THE BASEMENT NOW") -> CONTACT LOG
//    (Strictly excludes confidentialCoachingNote!)
// ============================================================================

export interface LiveVisitContextSummary {
  unitId: string;
  unitName: string;
  badgeLabel: string;
  knownLeadersSummary: string;
  lastOpenFollowUpText: string;
  hasDraftContent: boolean;
}

export function evaluateLiveVisitScratchpad(
  state: FieldhouseState,
  overrideUnitId?: string
): LiveVisitContextSummary {
  const s2w1 = resolveSeason2Wave1Operations(state);
  const targetId = overrideUnitId || s2w1.visitScratchpad.activeUnitId;
  const spec =
    MY_SIX_PORTFOLIO_SPECS.find((s) => s.unitId === targetId) ||
    MY_SIX_PORTFOLIO_SPECS[0];
  const unit = state.units.find((u) => u.id === spec.unitId);
  const namedLeaders = (unit?.leaders || [])
    .filter((l) => Boolean(l.name && l.name.trim()))
    .map((l) => `${l.name.trim()} (${l.role.trim() || 'Key Leader'})`);

  const openFollowUp = state.contacts
    .filter(
      (c) =>
        c.unitId === spec.unitId &&
        Boolean(c.followUpAction && c.followUpAction.trim()) &&
        !c.followUpCompleted
    )
    .sort((a, b) => b.contactDate.localeCompare(a.contactDate))[0];

  const pad = s2w1.visitScratchpad;
  const hasDraftContent = Boolean(
    pad.leadersPresentNote.trim() ||
      pad.quickStrengthsJot.trim() ||
      pad.quickGoalsJot.trim() ||
      pad.nextFollowUpJot.trim()
  );

  return {
    unitId: spec.unitId,
    unitName: unit?.name || spec.badgeLabel,
    badgeLabel: spec.badgeLabel,
    knownLeadersSummary:
      namedLeaders.length > 0
        ? namedLeaders.join(', ')
        : 'No Key-3 names entered yet',
    lastOpenFollowUpText: openFollowUp
      ? `${openFollowUp.followUpAction}${openFollowUp.followUpDueDate ? ` (Due ${openFollowUp.followUpDueDate})` : ''}`
      : 'No open follow-up queued',
    hasDraftContent,
  };
}

export function convertScratchpadToContactEntry(
  state: FieldhouseState,
  todayIso: string,
  overrideUnitId?: string
): UnitContactEntry {
  const s2w1 = resolveSeason2Wave1Operations(state);
  const pad = s2w1.visitScratchpad;
  const ctx = evaluateLiveVisitScratchpad(state, overrideUnitId);
  const nowIso = new Date().toISOString();
  const unit = state.units.find((u) => u.id === ctx.unitId);
  const fallbackLeaders = (unit?.leaders || [])
    .filter((l) => Boolean(l.name && l.name.trim()))
    .map((l) => l.name.trim())
    .join(', ');

  return {
    id: `cnt-visit-${Date.now()}`,
    unitId: ctx.unitId,
    unitName: unit?.name || ctx.badgeLabel,
    contactDate: pad.visitDate.trim() || todayIso,
    contactFormat: pad.contactFormat,
    leadersSpokenWith:
      pad.leadersPresentNote.trim() || fallbackLeaders || 'Unit Key 3 / Leadership',
    strengthsObserved:
      pad.quickStrengthsJot.trim() ||
      'Positive youth engagement and steady program delivery.',
    collaborativeGoals:
      pad.quickGoalsJot.trim() ||
      'Continuing unit-selected seasonal program and membership goals.',
    followUpAction:
      pad.nextFollowUpJot.trim() || 'Continue monthly commissioner check-in.',
    followUpDueDate: pad.nextFollowUpDueDate.trim(),
    followUpCompleted: false,
    syncedToMyScouting: false,
    createdAt: nowIso,
    updatedAt: nowIso,
  };
}

export function formatScratchpadForCommissionerTools(
  state: FieldhouseState,
  todayIso: string,
  overrideUnitId?: string
): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const entry = convertScratchpadToContactEntry(state, todayIso, overrideUnitId);
  const dueSuffix = entry.followUpDueDate
    ? ` (Target: ${entry.followUpDueDate})`
    : '';
  return [
    `UNIT COMMISSIONER CONTACT — ${entry.unitName.toUpperCase()}`,
    `Date: ${entry.contactDate} | Format: ${entry.contactFormat}`,
    `Commissioner: ${profile.name} (BSA ID: ${profile.bsaId}) — ${profile.district}, ${profile.council}`,
    `Unit Leaders Spoken With: ${entry.leadersSpokenWith}`,
    '',
    'STRENGTHS OBSERVED:',
    entry.strengthsObserved,
    '',
    'COLLABORATIVE UNIT GOALS / SUPPORT REQUESTED:',
    entry.collaborativeGoals,
    '',
    `COMMISSIONER FOLLOW-UP:\n${entry.followUpAction}${dueSuffix}`,
  ].join('\n');
}

// ============================================================================
// 2. PACK VS. TROOP MEETING-NIGHT OBSERVATION CHECKLIST
//    (Tailored prompts for Cub Packs vs. Scouts BSA Troops; zero secret leaks!)
// ============================================================================

export interface MeetingObservationLabels {
  check1: string;
  check2: string;
  check3: string;
  check4: string;
}

export function getMeetingObservationLabels(
  programType: 'Pack' | 'Troop'
): MeetingObservationLabels {
  if (programType === 'Pack') {
    return {
      check1: 'Youth-Led Flag Opening & Scout Oath/Law',
      check2: 'Active Den Breakouts / Hands-On Adventure',
      check3: 'Parent Engagement & Brief Family Announcements',
      check4: 'Crisp 60-Minute Pacing & Positive Closing',
    };
  }
  return {
    check1: 'SPL / Youth-Led Opening & Uniformed Flags',
    check2: 'Patrol Corners & Older-Scout Skill Instruction',
    check3: 'Interpatrol Game or Hands-On Scouting Challenge',
    check4: 'Scoutmaster Minute & Youth PLC Wrap-Up on Time',
  };
}

export interface UnitMeetingObservationRow {
  unitId: string;
  badgeLabel: string;
  programType: 'Pack' | 'Troop';
  labels: MeetingObservationLabels;
  observation: UnitMeetingNightObservation;
  checksPassedCount: number;
  isObserved: boolean;
}

export interface PortfolioMeetingObservationSummary {
  rows: UnitMeetingObservationRow[];
  observedUnitsCount: number;
  compactBadge: string;
}

export function evaluatePortfolioMeetingObservations(
  state: FieldhouseState
): PortfolioMeetingObservationSummary {
  const s2w1 = resolveSeason2Wave1Operations(state);
  const rows: UnitMeetingObservationRow[] = MY_SIX_PORTFOLIO_SPECS.map((spec) => {
    const obs = s2w1.meetingObservationsByUnit[spec.unitId];
    const checks =
      (obs.youthLedOpeningAndFlags ? 1 : 0) +
      (obs.denOrPatrolBreakoutActive ? 1 : 0) +
      (obs.handsOnGameOrSkillChallenge ? 1 : 0) +
      (obs.pacingAndClosingMinuteOnTime ? 1 : 0);
    const isObserved =
      checks > 0 ||
      Boolean(obs.lastObservedDate.trim()) ||
      Boolean(obs.positiveHighlightNote.trim());
    return {
      unitId: spec.unitId,
      badgeLabel: spec.badgeLabel,
      programType: spec.program,
      labels: getMeetingObservationLabels(spec.program),
      observation: obs,
      checksPassedCount: checks,
      isObserved,
    };
  });

  const observedUnitsCount = rows.filter((r) => r.isObserved).length;
  return {
    rows,
    observedUnitsCount,
    compactBadge: `Meetings Observed ${observedUnitsCount}/6`,
  };
}

export function buildMeetingObservationBriefText(
  state: FieldhouseState,
  unitId?: string | null
): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const summary = evaluatePortfolioMeetingObservations(state);
  const targets = unitId
    ? summary.rows.filter((r) => r.unitId === unitId)
    : summary.rows;
  const lines: string[] = [
    unitId && targets.length > 0
      ? `MEETING-NIGHT COLLABORATIVE REFLECTION — ${targets[0].badgeLabel.toUpperCase()}`
      : 'FRONTIER 6-UNIT MEETING-NIGHT OBSERVATION SUMMARY',
    `Prepared by: ${profile.name}, Unit Commissioner (${profile.district})`,
    '',
  ];

  for (const r of targets) {
    lines.push(
      `• ${r.badgeLabel} (${r.programType} Meeting${r.observation.lastObservedDate ? ` • ${r.observation.lastObservedDate}` : ''}): ${r.checksPassedCount}/4 Pacing & Program Markers`
    );
    lines.push(
      `  [${r.observation.youthLedOpeningAndFlags ? '✓' : '·'}] ${r.labels.check1} | [${r.observation.denOrPatrolBreakoutActive ? '✓' : '·'}] ${r.labels.check2}`
    );
    lines.push(
      `  [${r.observation.handsOnGameOrSkillChallenge ? '✓' : '·'}] ${r.labels.check3} | [${r.observation.pacingAndClosingMinuteOnTime ? '✓' : '·'}] ${r.labels.check4}`
    );
    if (r.observation.positiveHighlightNote.trim()) {
      lines.push(`  Celebrated Highlight: ${r.observation.positiveHighlightNote.trim()}`);
    }
  }
  return lines.join('\n');
}

// ============================================================================
// 3. 1-TAP TEXT/EMAIL DRAFT TEMPLATES FOR KEY-3 & ANDY/ABBY
//    (Strictly excludes confidentialCoachingNote & commissionerPrivateNotes!)
// ============================================================================

export type OutreachDraftTemplateId =
  | 'pre-visit-checkin'
  | 'post-visit-thankyou'
  | 'jan-2027-renewal-headsup'
  | 'rt-personal-invite'
  | 'andy-abby-monthly-pulse';

export interface OutreachDraftTemplateMeta {
  id: OutreachDraftTemplateId;
  shortLabel: string;
  audienceType: 'unit-key3' | 'district-key3';
}

export const OUTREACH_DRAFT_TEMPLATES: readonly OutreachDraftTemplateMeta[] = [
  {
    id: 'pre-visit-checkin',
    shortLabel: 'Pre-Visit Check-In',
    audienceType: 'unit-key3',
  },
  {
    id: 'post-visit-thankyou',
    shortLabel: 'Post-Visit Thank-You',
    audienceType: 'unit-key3',
  },
  {
    id: 'jan-2027-renewal-headsup',
    shortLabel: '2027 Renewal & YPT Support',
    audienceType: 'unit-key3',
  },
  {
    id: 'rt-personal-invite',
    shortLabel: 'Oley Roundtable Invite',
    audienceType: 'unit-key3',
  },
  {
    id: 'andy-abby-monthly-pulse',
    shortLabel: 'Andy & Abby 6-Unit Pulse',
    audienceType: 'district-key3',
  },
] as const;

export interface GeneratedOutreachDraft {
  recipientLabel: string;
  recipientEmails: string[];
  recipientPhones: string[];
  subject: string;
  body: string;
  mailtoHref: string;
  smsHref: string;
}

export function buildOutreachDraft(
  state: FieldhouseState,
  templateId: OutreachDraftTemplateId,
  unitId: string
): GeneratedOutreachDraft {
  const profile = resolveActiveProfile(state.profileOverride);
  const spec =
    MY_SIX_PORTFOLIO_SPECS.find((s) => s.unitId === unitId) ||
    MY_SIX_PORTFOLIO_SPECS[0];
  const unit = state.units.find((u) => u.id === spec.unitId);
  const leaders = (unit?.leaders || []).filter((l) =>
    Boolean(l.name && l.name.trim())
  );
  const firstNames = leaders.map((l) => l.name.trim().split(/\s+/)[0]);
  const greeting =
    firstNames.length > 0
      ? `Hi ${firstNames.join(', ')},`
      : `Hi ${spec.badgeLabel} Key 3 Team,`;
  const emails = Array.from(
    new Set(
      leaders
        .map((l) => (l.email || '').trim())
        .filter((e) => e.includes('@'))
    )
  );
  const phones = Array.from(
    new Set(
      leaders
        .map((l) => (l.phone || '').trim())
        .filter((p) => p.length >= 7)
    )
  );

  const rtVenue = state.roundtable.location || DEFAULT_ROUNDTABLE_LOCATION;
  const rtDate = state.roundtable.nextMeetingDate || 'our upcoming 2nd Wednesday (7:00 PM)';
  const latestContact = state.contacts
    .filter((c) => c.unitId === spec.unitId)
    .sort((a, b) => b.contactDate.localeCompare(a.contactDate))[0];

  let subject = '';
  let body = '';
  let recipientLabel = `${spec.badgeLabel} Key 3`;

  switch (templateId) {
    case 'pre-visit-checkin': {
      subject = `${spec.badgeLabel} — Quick Commissioner Check-In`;
      body = [
        greeting,
        '',
        `Hope your week is going well! I wanted to check in ahead of your upcoming ${spec.badgeLabel} meeting${unit?.meetingNight ? ` (${unit.meetingNight})` : ''} to see if there is anything your leaders need from Frontier District or Hawk Mountain Council right now.`,
        '',
        'Would it work well for me to stop by for a quick hello and support visit? No special agenda needed—just happy to cheer on your program.',
        '',
        `Yours in Scouting,\n${profile.name}\nUnit Commissioner, ${profile.district}`,
      ].join('\n');
      break;
    }
    case 'post-visit-thankyou': {
      subject = `Thank You — ${spec.badgeLabel} Visit Follow-Up`;
      body = [
        greeting,
        '',
        `Thank you for welcoming me at ${spec.badgeLabel}! ${latestContact?.strengthsObserved ? `I really appreciated seeing: ${latestContact.strengthsObserved}` : 'It was great seeing the energy and Scout spirit in your unit.'}`,
        latestContact?.followUpAction
          ? `\nMy follow-up item for you: ${latestContact.followUpAction}${latestContact.followUpDueDate ? ` (by ${latestContact.followUpDueDate})` : ''}.`
          : '',
        '',
        'Please reach out anytime I can help with council syncs, Roundtable resources, or seasonal planning.',
        '',
        `Yours in Scouting,\n${profile.name}\nUnit Commissioner, ${profile.district}`,
      ]
        .filter((line, idx, arr) => !(line === '' && arr[idx - 1] === ''))
        .join('\n');
      break;
    }
    case 'jan-2027-renewal-headsup': {
      subject = `${spec.badgeLabel} — 2027 Active Registration & SAFEguarding Support`;
      body = [
        greeting,
        '',
        `Quick friendly check-in on ${spec.badgeLabel}’s my.scouting roster: with Scouting America’s elimination of membership grace periods effective January 1, 2027, every participating youth and adult needs active current registration and up-to-date SAFEguarding/YPT.`,
        '',
        'If you spot any paid renewal stuck in council sync or need a hand reviewing expiring adult training or the February 2028 common renewal alignment, let me know and I will gladly help escalate it with Abby Wertman.',
        '',
        `Yours in Scouting,\n${profile.name}\nUnit Commissioner, ${profile.district}`,
      ].join('\n');
      break;
    }
    case 'rt-personal-invite': {
      subject = `Frontier District Roundtable Invite — ${rtDate}`;
      body = [
        greeting,
        '',
        `Just a personal invite to join us for Frontier District Roundtable on ${rtDate} at ${rtVenue}!`,
        state.roundtable.workshopMonthTheme
          ? `This month’s focus: ${state.roundtable.workshopMonthTheme}${state.roundtable.workshopBreakoutTopic ? ` (${state.roundtable.workshopBreakoutTopic})` : ''}.`
          : 'We’ll have practical Cub & Scouts BSA breakouts, upcoming district activity details, and fellowship with neighboring Frontier leaders.',
        '',
        `Even having one leader or parent committee rep from ${spec.badgeLabel} there is awesome. Hope to see you in Oley!`,
        '',
        `Yours in Scouting,\n${profile.name}\nFrontier District Roundtable & Unit Commissioner`,
      ].join('\n');
      break;
    }
    case 'andy-abby-monthly-pulse': {
      recipientLabel = 'Andy Rimby & Abby Wertman (Frontier Key 3)';
      subject = `Frontier 6-Unit Commissioner Pulse — ${profile.name}`;
      const unitBullets = MY_SIX_PORTFOLIO_SPECS.map((s) => {
        const last = state.contacts
          .filter((c) => c.unitId === s.unitId)
          .sort((a, b) => b.contactDate.localeCompare(a.contactDate))[0];
        return `• ${s.badgeLabel}: Last contact ${last ? `${last.contactDate} (${last.contactFormat})` : 'Pending initial log'}`;
      });
      const out = state.droppedYouthOutreach;
      const totalContacted =
        out.activePaidRenewalNeedsSync +
        out.confirmedSteppingBackOrMoved +
        out.bouncedEmailsForPhoneText +
        out.awaitingReply;
      body = [
        'Hi Andy and Abby,',
        '',
        'Here is my quick Frontier 6-unit commissioner pulse ahead of our 6:15 PM District Commissioner huddle:',
        ...unitBullets,
        `• Dropped-Youth Outreach Summary: ${totalContacted} contacted (${out.activePaidRenewalNeedsSync} paid/needs council sync, ${out.awaitingReply} awaiting reply, ${out.bouncedEmailsForPhoneText} phone follow-ups).`,
        '',
        `See you Wednesday!\n${profile.name} (#${profile.bsaId})`,
      ].join('\n');
      break;
    }
  }

  const emailTo =
    templateId === 'andy-abby-monthly-pulse' ? '' : emails.join(',');
  const phoneTo =
    templateId === 'andy-abby-monthly-pulse' ? '' : phones[0] || '';
  const mailtoHref = `mailto:${encodeURIComponent(emailTo)}?subject=${encodeURIComponent(subject)}&body=${encodeURIComponent(body)}`;
  const smsHref = `sms:${encodeURIComponent(phoneTo)}?body=${encodeURIComponent(body)}`;

  return {
    recipientLabel,
    recipientEmails: emails,
    recipientPhones: phones,
    subject,
    body,
    mailtoHref,
    smsHref,
  };
}

// ============================================================================
// 4. OLEY ROUNDTABLE SIGN-IN QR POSTER & 44-UNIT ATTENDANCE STREAK TRACKER
//    (Strictly excludes commissionerPrivateNotes!)
// ============================================================================

export interface RtAttendanceStreakSummary {
  loggedMonthsCount: number;
  latestMonthIso: string;
  latestPresentCount: number;
  mySixStreaks: Array<{
    unitId: string;
    unitCode: string;
    badgeLabel: string;
    consecutiveMonthsPresent: number;
    missedThreePlusConsecutive: boolean;
  }>;
  districtUnitsMissedThreePlusCodes: string[];
  topStreakUnitCodes: Array<{ unitCode: string; streak: number }>;
  compactBadge: string;
}

export function stampTonightRtAttendanceSnapshot(
  existingHistory: RtMonthlyAttendanceSnapshot[],
  presentUnitCodes: string[],
  monthIso: string,
  nowIso: string = new Date().toISOString()
): RtMonthlyAttendanceSnapshot[] {
  const cleanMonth = (monthIso || '').trim().slice(0, 7);
  if (!cleanMonth) return existingHistory;
  const cleanCodes = Array.from(
    new Set(presentUnitCodes.map((c) => (c || '').trim()).filter(Boolean))
  );
  const filtered = existingHistory.filter((h) => h.monthIso !== cleanMonth);
  const entry: RtMonthlyAttendanceSnapshot = {
    id: `rtm-${cleanMonth}`,
    monthIso: cleanMonth,
    presentUnitCodes: cleanCodes,
    updatedAt: nowIso,
  };
  return [entry, ...filtered].sort((a, b) =>
    b.monthIso.localeCompare(a.monthIso)
  );
}

export function evaluateRtAttendanceStreaks(
  state: FieldhouseState
): RtAttendanceStreakSummary {
  const s2w1 = resolveSeason2Wave1Operations(state);
  const sorted = [...s2w1.rtMonthlyAttendanceHistory].sort((a, b) =>
    b.monthIso.localeCompare(a.monthIso)
  );
  const loggedMonthsCount = sorted.length;
  const latest = sorted[0];

  const computeStreak = (code: string): number => {
    let s = 0;
    for (const snap of sorted) {
      if (snap.presentUnitCodes.includes(code)) s += 1;
      else break;
    }
    return s;
  };

  const computeMissedThreePlus = (code: string): boolean => {
    if (sorted.length < 3) return false;
    return (
      !sorted[0].presentUnitCodes.includes(code) &&
      !sorted[1].presentUnitCodes.includes(code) &&
      !sorted[2].presentUnitCodes.includes(code)
    );
  };

  const mySixStreaks = MY_SIX_PORTFOLIO_SPECS.map((spec) => {
    const code = MY_SIX_RT_CODE_BY_UNIT_ID[spec.unitId];
    return {
      unitId: spec.unitId,
      unitCode: code,
      badgeLabel: spec.badgeLabel,
      consecutiveMonthsPresent: computeStreak(code),
      missedThreePlusConsecutive: computeMissedThreePlus(code),
    };
  });

  const districtUnitsMissedThreePlusCodes = FRONTIER_44_UNIT_CODES.filter((c) =>
    computeMissedThreePlus(c)
  );

  const topStreakUnitCodes = FRONTIER_44_UNIT_CODES.map((code) => ({
    unitCode: code,
    streak: computeStreak(code),
  }))
    .filter((x) => x.streak > 0)
    .sort((a, b) => b.streak - a.streak || a.unitCode.localeCompare(b.unitCode))
    .slice(0, 8);

  return {
    loggedMonthsCount,
    latestMonthIso: latest?.monthIso || '',
    latestPresentCount: latest?.presentUnitCodes.length || 0,
    mySixStreaks,
    districtUnitsMissedThreePlusCodes,
    topStreakUnitCodes,
    compactBadge:
      loggedMonthsCount === 0
        ? '0 RT Months Archived'
        : `${loggedMonthsCount} Mo Archived • Latest ${latest.presentUnitCodes.length}/44`,
  };
}

export function buildRtSignInPosterAndStreakText(
  state: FieldhouseState
): { qrText: string; fullPosterText: string } {
  const venue = state.roundtable.location || DEFAULT_ROUNDTABLE_LOCATION;
  const nextDate = state.roundtable.nextMeetingDate || '2nd Wednesday • 7:00 PM';
  const theme =
    state.roundtable.workshopMonthTheme || 'Frontier District Monthly Roundtable';
  const ev = evaluateRtAttendanceStreaks(state);

  const qrText = `FFH1|RT_SIGNIN|${nextDate}|${venue}|${theme}`;
  const fullPosterText = [
    'FRONTIER DISTRICT (05) ROUNDTABLE — TABLE-TENT SIGN-IN & ATTENDANCE SUMMARY',
    `Date: ${nextDate} • Venue: ${venue}`,
    `Monthly Focus: ${theme}`,
    'Sign-In Instructions: Check off your Pack or Troop at the Frontier welcome table so your unit receives tonight’s breakout packet & announcements!',
    '',
    `Archived Roundtable Months Tracked: ${ev.loggedMonthsCount}`,
    ev.topStreakUnitCodes.length > 0
      ? `Active Attendance Streaks: ${ev.topStreakUnitCodes.map((x) => `${x.unitCode} (${x.streak}m)`).join(', ')}`
      : 'Active Attendance Streaks: Stamp tonight’s roll-call to start tracking multi-month unit streaks.',
    ev.districtUnitsMissedThreePlusCodes.length > 0
      ? `Units Absent 3+ Consecutive Months (Friendly UC Invite Target): ${ev.districtUnitsMissedThreePlusCodes.join(', ')}`
      : '',
  ]
    .filter(Boolean)
    .join('\n');

  return { qrText, fullPosterText };
}

// ============================================================================
// 5. TROOP 377F PERMISSION-SLIP & OUTING PARENT INFO SHEET GENERATOR
//    (Zero youth PII!)
// ============================================================================

export interface Troop377ParentSheetEvaluation {
  isParentSheetComplete: boolean;
  compactBadge: string;
}

export function evaluateTroop377ParentInfoSheet(
  state: FieldhouseState
): Troop377ParentSheetEvaluation {
  const p = resolveSeason2Wave1Operations(state).troop377ParentInfoSheet;
  const complete =
    Boolean(p.departureMeetTimeAndSpot.trim()) &&
    Boolean(p.returnEstimateTimeAndSpot.trim()) &&
    Boolean(p.venueAddressAnd911Note.trim()) &&
    Boolean(p.emergencyAdultContactNote.trim());

  return {
    isParentSheetComplete: complete,
    compactBadge: complete
      ? 'Parent Info Sheet Ready ✓'
      : 'Fill Meet Times & Emergency Contact',
  };
}

export function buildTroop377ParentInfoSheetText(
  state: FieldhouseState
): string {
  const calc = state.outingCalculator;
  const p = resolveSeason2Wave1Operations(state).troop377ParentInfoSheet;
  const title = calc.outingName.trim() || 'Upcoming Troop 377F Outing';
  return [
    `TROOP 377F FAMILY OUTING & PERMISSION INFO SHEET — ${title.toUpperCase()}`,
    `Format: ${calc.isOvernight ? 'Overnight Campout (GTSS Two-Deep & Separate Tenting)' : 'Day Activity'}`,
    `• Meet / Departure: ${p.departureMeetTimeAndSpot || 'TBD at Chartered Org parking lot'}`,
    `• Estimated Return / Pickup: ${p.returnEstimateTimeAndSpot || 'TBD (text tree update 30 min out)'}`,
    `• Destination & 911 Address: ${p.venueAddressAnd911Note || 'TBD'}`,
    `• Per-Scout Outing/Grub Fee: $${p.perScoutFeeDollars.toFixed(2)}${p.feeDueDate ? ` (Due ${p.feeDueDate})` : ''}`,
    `• Adult Outing Leader Contact: ${p.emergencyAdultContactNote || 'Chad Geist / Troop 377F Adult Leadership'}`,
    `• Key Packing & Weather Gear: ${p.gearHighlightNote || 'Ten Essentials, weather layers, refillable water bottle, headlamp, and Class A/B uniform per PLC plan.'}`,
    p.ahmrAndPermissionReminderIncluded
      ? '• Required Before Departure: Signed Troop 377F Activity Permission Slip + current Annual Health & Medical Record (Parts A & B) on file + labeled personal medications handed to adult medic.'
      : '',
  ]
    .filter(Boolean)
    .join('\n');
}

// ============================================================================
// 6. 2027 AGE- & RANK-APPROPRIATE ACTIVITY MATRIX (CUB VS. SCOUTS BSA)
// ============================================================================

export interface AgeAppropriate2027ActivityRow {
  id: string;
  shortTitle: string;
  categoryLabel: string;
  lionsTigersRule: string;
  wolvesBearsRule: string;
  webelosAolRule: string;
  scoutsBsaRule: string;
  citation: string;
}

export const AGE_APPROPRIATE_2027_ACTIVITY_MATRIX: readonly AgeAppropriate2027ActivityRow[] =
  [
    {
      id: 'archery-bb-and-shooting-sports',
      shortTitle: 'Range & Target Activities',
      categoryLabel: '2027 Range & Target Activities Manual',
      lionsTigersRule:
        'Council/district day-camp or council-operated ranges ONLY: Archery & slingshot allowed; Lions prohibited from BB guns (Tigers may shoot BB at council events with 1-on-1 adult partner). Prohibited at den/pack unit meetings.',
      wolvesBearsRule:
        'Council/district range events ONLY with certified Range Safety Officer: Archery, BB gun, and slingshot permitted. Unit-level Pack/Den shooting ranges remain strictly prohibited.',
      webelosAolRule:
        'Council/district range events ONLY: Archery, BB/pellet rifle, and slingshot under certified range supervision. No unit-level shooting sports.',
      scoutsBsaRule:
        'Archery, rifle (.22 / air), shotgun, and tomahawk permitted on approved ranges with NRA/USA Archery certified Range Masters and GTSS ratios.',
      citation: 'Early 2027 GTSS & Range and Target Activities Manual',
    },
    {
      id: 'pocketknives-saws-and-axes',
      shortTitle: 'Knives, Saws & Woods Tools',
      categoryLabel: 'Whittling / Totin’ Chip Progression',
      lionsTigersRule:
        'Pocketknives, fixed blades, saws, and axes are NOT permitted for Lions or Tigers.',
      wolvesBearsRule:
        'Bears (3rd grade) may earn pocketknife privileges via the Bear Claws adventure (folding pocketknife only under direct adult supervision; no saws/axes). Wolves do not use knives.',
      webelosAolRule:
        'Folding pocketknives permitted after earning Webelos/AOL knife safety adventure; camp saws and axes remain reserved for Scouts BSA.',
      scoutsBsaRule:
        'Folding pocketknives, camp saws, and hand axes/hatchets permitted inside a safe ax yard after earning Totin’ Chip (sheath knives discouraged/restricted per camp policy).',
      citation: 'Guide to Safe Scouting — Age-Appropriate Guidelines & Knife Safety',
    },
    {
      id: 'overnight-camping-and-baloo',
      shortTitle: 'Overnight Camping & Trips',
      categoryLabel: 'BALOO vs. Patrol Overnighters',
      lionsTigersRule:
        'Pack-coordinated family overnighters on council-approved sites with >=1 BALOO-trained adult + parent/guardian attending with their Lion or Tiger (no solo den campouts).',
      wolvesBearsRule:
        'Pack-coordinated family overnighters on council-approved sites with >=1 BALOO-trained leader; youth tent with parent/guardian or same-gender <2-yr gap.',
      webelosAolRule:
        'Pack BALOO overnighters OR council-approved Webelos/AOL den overnighters (max 2 consecutive nights) with BALOO-trained leadership; may visit a Troop campout as day visitors or accompanied by parents/Pack BALOO leadership.',
      scoutsBsaRule:
        'Multi-night patrol & troop campouts, winter camping, Klondike overnighters, and weeklong HMSR resident camp with two-deep 21+ leadership (separate adult/youth tenting, <=2-yr youth age gap).',
      citation: 'Early 2027 Guide to Safe Scouting — Camping & BALOO Matrix',
    },
    {
      id: 'service-project-tools-and-machinery',
      shortTitle: 'Service & Eagle Project Tools',
      categoryLabel: 'Age-Graded Tool & Ladder Safety',
      lionsTigersRule:
        'Manual hand litter-pickers, rakes, trowels, and painting brushes at ground level only; zero power tools or ladders.',
      wolvesBearsRule:
        'Manual hand garden tools and ground-level painting/sorting only; zero power tools, lawnmowers, or ladders.',
      webelosAolRule:
        'Manual hand tools (rakes, shovels, hand screwdrivers, paint rollers) at ground level only; zero motorized or power tools.',
      scoutsBsaRule:
        'Under 14: manual tools + cordless drills/sanders under adult supervision. 14–15: select residential cordless tools & step ladders <=6 ft. 16–17: supervised circular/miter saws & trimmers per GTSS Service Project Tool Matrix (chainsaws & riding mowers prohibited for all youth <18).',
      citation: 'Guide to Safe Scouting — Service Project Planning & Tool Matrix',
    },
    {
      id: 'climbing-bouldering-and-cope',
      shortTitle: 'Climbing, Rappelling & COPE',
      categoryLabel: 'Climb On Safely',
      lionsTigersRule:
        'Low bouldering (feet <= shoulder height with spotters) and age-rated council climbing towers only; no rappelling or COPE.',
      wolvesBearsRule:
        'Bouldering and council/commercial top-rope climbing walls under Climb On Safely qualified instructors; no free-fall rappelling or high COPE.',
      webelosAolRule:
        'Top-rope climbing walls/towers under Climb On Safely supervision; rappelling and COPE remain Scouts BSA+.',
      scoutsBsaRule:
        'Top-rope rock climbing, rappelling, and Low COPE (all Scouts BSA); High COPE and lead-climbing programs generally restricted to older Scouts (13+/14+) per Climb On Safely.',
      citation: 'Guide to Safe Scouting — Climb On Safely & Age Guidelines',
    },
    {
      id: 'aquatics-canoeing-and-rafting',
      shortTitle: 'Swimming, Canoes & Whitewater',
      categoryLabel: 'Safe Swim Defense & Safety Afloat',
      lionsTigersRule:
        'Safe Swim Defense designated shallow areas; flatwater family rowboats/canoes at council camps only with adult in boat and fitted PFD (no moving water/rivers).',
      wolvesBearsRule:
        'Safe Swim Defense pools/lakes; calm flatwater canoes/kayaks/rowboats under Safety Afloat (zero moving river currents).',
      webelosAolRule:
        'Safe Swim Defense & calm flatwater canoeing/kayaking/paddleboarding under Safety Afloat (zero whitewater/rapids).',
      scoutsBsaRule:
        'Full Safe Swim Defense & Safety Afloat flatwater paddling, sailing, motorboating, and gentle moving water; Class II–III whitewater rafting/paddling requires Swimmer test, helmets, and qualified guides/supervision.',
      citation: 'Early 2027 Guide to Safe Scouting — Aquatics (SSD & Safety Afloat)',
    },
  ];

export function getAgeAppropriate2027ActivityRow(
  topicId: string
): AgeAppropriate2027ActivityRow {
  return (
    AGE_APPROPRIATE_2027_ACTIVITY_MATRIX.find((r) => r.id === topicId) ||
    AGE_APPROPRIATE_2027_ACTIVITY_MATRIX[0]
  );
}

export function formatAgeAppropriate2027ShareText(
  row: AgeAppropriate2027ActivityRow
): string {
  return [
    `2027 SCOUTING AMERICA AGE-APPROPRIATE RULING — ${row.shortTitle.toUpperCase()}`,
    `• Lions & Tigers (K–1): ${row.lionsTigersRule}`,
    `• Wolves & Bears (2–3): ${row.wolvesBearsRule}`,
    `• Webelos & Arrow of Light (4–5): ${row.webelosAolRule}`,
    `• Scouts BSA (11–17): ${row.scoutsBsaRule}`,
    `Citation: ${row.citation}`,
  ].join('\n');
}
