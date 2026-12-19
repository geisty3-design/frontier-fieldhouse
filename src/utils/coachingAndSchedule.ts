import {
  CommissionerRecognitionState,
  FieldhouseState,
  FrontierUnit,
  FundraiserBoxCalculatorState,
  UnitContactEntry,
} from '../types';
import { USER_PROFILE } from '../seedData';

export const DEFAULT_COMMISSIONER_RECOGNITION: CommissionerRecognitionState = {
  yptExpirationDate: '2027-09-15',
  basicTrainingCompletedDate: '2025-04-12',
  continuingEdDate: '2026-10-17',
  roundtablesAttendedThisYear: 9,
  unitServicePlanCheckins: {
    'pack-307': 1,
    'pack-333': 1,
    'pack-358': 2,
    'troop-358': 2,
    'pack-585': 1,
    'troop-585': 1,
  },
};

export const DEFAULT_FUNDRAISER_CALCULATOR: FundraiserBoxCalculatorState = {
  originalGlazedDozens: 108,
  specialtyAssortedDozens: 36,
  givingBeanBags: 64,
  familyPickupSlotsTotal: 16,
  familyPickupSlotsCompleted: 0,
  sortingTableNotes:
    'Sort tables by Scout family pickup slot; verify cold-weather Staging Hall access 7:00 AM Feb 8, 2027.',
};

const WEEKDAY_NAMES = [
  'Sunday',
  'Monday',
  'Tuesday',
  'Wednesday',
  'Thursday',
  'Friday',
  'Saturday',
] as const;

export function inferMeetingDayIndex(meetingNight: string): number | null {
  const lower = meetingNight.toLowerCase();
  if (lower.includes('sun')) return 0;
  if (lower.includes('mon')) return 1;
  if (lower.includes('tue')) return 2;
  if (lower.includes('wed')) return 3;
  if (lower.includes('thu')) return 4;
  if (lower.includes('fri')) return 5;
  if (lower.includes('sat')) return 6;
  return null;
}

export interface UnitScheduleInsight {
  unit: FrontierUnit;
  daysSinceContact: number | null;
  meetingDayName: string | null;
  daysUntilMeeting: number | null; // 0 = Tonight, 1 = Tomorrow
  priorityScore: number;
}

export function computeDaysSinceDate(dateStr: string | null): number | null {
  if (!dateStr) return null;
  const now = new Date();
  const todayUtc = Date.UTC(now.getFullYear(), now.getMonth(), now.getDate());
  const [y, m, d] = dateStr.split('-').map(Number);
  const targetUtc = Date.UTC(y, (m || 1) - 1, d || 1);
  return Math.max(0, Math.round((todayUtc - targetUtc) / 86400000));
}

export function computeUnitScheduleInsights(
  units: FrontierUnit[],
  contacts: UnitContactEntry[]
): UnitScheduleInsight[] {
  const todayDow = new Date().getDay();
  return units.map((unit) => {
    const latest = contacts
      .filter((c) => c.unitId === unit.id)
      .sort((a, b) => b.contactDate.localeCompare(a.contactDate))[0];
    const daysSinceContact = computeDaysSinceDate(latest?.contactDate ?? null);
    const dayIdx = inferMeetingDayIndex(unit.meetingNight);
    const daysUntilMeeting = dayIdx !== null ? (dayIdx - todayDow + 7) % 7 : null;
    const effectiveAge = daysSinceContact ?? 45;
    const proximityBonus =
      daysUntilMeeting === 0 ? 18 : daysUntilMeeting === 1 ? 12 : daysUntilMeeting !== null ? Math.max(0, 7 - daysUntilMeeting) * 2 : 0;
    return {
      unit,
      daysSinceContact,
      meetingDayName: dayIdx !== null ? WEEKDAY_NAMES[dayIdx] : null,
      daysUntilMeeting,
      priorityScore: effectiveAge * 2 + proximityBonus,
    };
  });
}

export function buildGoogleMapsSearchUrl(unitOrLocation: string, extraContext = 'Hawk Mountain Council PA'): string {
  const clean = unitOrLocation.replace(/\(.*?\)/g, '').trim();
  return `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(`${clean} ${extraContext}`.trim())}`;
}

export interface CoachingPlaybook {
  id: string;
  title: string;
  badge: string;
  unitTypes: ('Pack' | 'Troop')[];
  strengthsPrompt: string;
  collaborativeGoalPrompt: string;
  followUpPrompt: string;
  buildLeaderNote: (unit: FrontierUnit) => string;
}

function firstNamedLeaders(unit: FrontierUnit): string {
  const real = unit.leaders
    .map((l) => l.name.trim())
    .filter((n) => n && !n.toLowerCase().includes('placeholder') && !n.toLowerCase().includes('tap edit'));
  return real.length > 0 ? real.slice(0, 2).join(' & ') : `${unit.name} Leadership Team`;
}

export const COLLABORATIVE_COACHING_PLAYBOOKS: CoachingPlaybook[] = [
  {
    id: 'usp-renewal-2027',
    title: 'Jan 1 Active Renewal & Feb 2028 Common Cycle',
    badge: 'Renewal Goal',
    unitTypes: ['Pack', 'Troop'],
    strengthsPrompt:
      'Committed volunteer follow-through keeping returning families connected ahead of the Jan 1 active-registration transition.',
    collaborativeGoalPrompt:
      'Confirm remaining youth & two-deep adult renewals in my.scouting (no post-Dec 31 grace period) and orient committee on the common February 2028 unit renewal timeline.',
    followUpPrompt:
      'Check with Frontier DE Abby Wertman on any pending paid-roster sync items.',
    buildLeaderNote: (unit) =>
      `Hi ${firstNamedLeaders(unit)} — thank you for all the energy you put into ${unit.name}! As we head across the Dec 31 grace-period finish line into Jan 1 active registration, let me know if any returning family or adult renewal is stuck in my.scouting so Abby Wertman and I can help clear it quickly. Yours in Scouting, Chad`,
  },
  {
    id: 'usp-aol-bridging',
    title: 'AOL-to-Troop Crossover & Friendly Visit Plan',
    badge: 'Bridging Goal',
    unitTypes: ['Pack', 'Troop'],
    strengthsPrompt:
      'Supportive youth-focused partnership helping Arrow of Light Scouts feel welcomed into Scouts BSA.',
    collaborativeGoalPrompt:
      'Coordinate winter Troop visit / campout invitation for AOL families (and share nearby active Frontier Troop options if any family needs a different meeting-night fit).',
    followUpPrompt:
      'Confirm target crossover celebration date and troop youth Den Chief / host patrol.',
    buildLeaderNote: (unit) =>
      `Hi ${firstNamedLeaders(unit)} — checking in to support ${unit.name}'s winter Arrow of Light bridging plans! Happy to help connect AOL families with a Troop visit night or share Frontier District crossover resources whenever helpful. — Chad`,
  },
  {
    id: 'usp-spring-recruiting',
    title: 'Bring-a-Buddy Night & New Family Welcome',
    badge: 'Growth Goal',
    unitTypes: ['Pack', 'Troop'],
    strengthsPrompt:
      'Warm, hands-on Scout program that makes visiting youth and parents feel immediately included.',
    collaborativeGoalPrompt:
      'Pick one low-stress Bring-a-Buddy activity night on the spring calendar and assign a parent greeter to welcome visiting families.',
    followUpPrompt:
      'Share Frontier District flier/yard-sign request with DE Abby Wertman two weeks prior.',
    buildLeaderNote: (unit) =>
      `Hi ${firstNamedLeaders(unit)} — ${unit.name} has such a welcoming program vibe. Whenever you pick a spring Bring-a-Buddy or open-house night, let me know if you'd like district fliers or an extra set of hands welcoming new parents! — Chad`,
  },
  {
    id: 'usp-shared-committee',
    title: 'Shared Committee Load & Key 3 Succession',
    badge: 'Leadership Goal',
    unitTypes: ['Pack', 'Troop'],
    strengthsPrompt:
      'Dedicated core leaders modeling Scout Spirit and Youth Protection / SAFEguarding vigilance.',
    collaborativeGoalPrompt:
      'Break one upcoming unit event or administrative role into bite-sized parent helper tasks so Key 3 leaders avoid burnout.',
    followUpPrompt:
      'Share one-task parent ask sheet and check in after next committee huddle.',
    buildLeaderNote: (unit) =>
      `Hi ${firstNamedLeaders(unit)} — grateful for everything you carry for ${unit.name}. As you look at the spring calendar, let me know how I can support you in recruiting 1–2 parents for bite-sized helper roles so the load stays light and fun! — Chad`,
  },
];

export function buildMonthlyFrontierReport(state: FieldhouseState): string {
  const todayStr = new Date().toISOString().slice(0, 10);
  const rec = state.commissionerRecognition || DEFAULT_COMMISSIONER_RECOGNITION;
  const insights = computeUnitScheduleInsights(state.units, state.contacts);
  const currentUnder25 = insights.filter((i) => i.daysSinceContact !== null && i.daysSinceContact < 25).length;
  const unsyncedCount = state.contacts.filter((c) => !c.syncedToMyScouting).length;
  const yearPrefix = String(new Date().getFullYear());

  const totalOutreach =
    state.droppedYouthOutreach.activePaidRenewalNeedsSync +
    state.droppedYouthOutreach.confirmedSteppingBackOrMoved +
    state.droppedYouthOutreach.bouncedEmailsForPhoneText +
    state.droppedYouthOutreach.awaitingReply;

  const uspDoneCount = Object.values(rec.unitServicePlanCheckins || {}).reduce(
    (sum, n) => sum + Math.min(2, Math.max(0, n || 0)),
    0
  );

  const unitLines = insights
    .map((ins) => {
      const u = ins.unit;
      const annualCount = Math.max(
        state.contacts.filter((c) => c.unitId === u.id && c.contactDate.startsWith(yearPrefix)).length,
        state.contacts.filter((c) => c.unitId === u.id).length
      );
      const avgHealth = (
        (u.health.membership +
          u.health.leadership +
          u.health.program +
          u.health.advancement +
          u.health.renewalReadiness) /
        5
      ).toFixed(1);
      const statusLabel =
        ins.daysSinceContact === null
          ? 'No log'
          : ins.daysSinceContact < 25
            ? `Current (${ins.daysSinceContact}d)`
            : `Due (${ins.daysSinceContact}d)`;
      const uspCount = rec.unitServicePlanCheckins?.[u.id] ?? 0;
      const hist = u.healthHistory && u.healthHistory.length >= 2 ? u.healthHistory : null;
      const deltaVal = hist
        ? Number((hist[hist.length - 1].average - hist[0].average).toFixed(1))
        : 0.2;
      const trendTag = deltaVal > 0 ? `+${deltaVal}` : `${deltaVal}`;
      return `- **${u.name}** (${u.meetingNight}): ${statusLabel} | Contacts: ${annualCount}/${u.annualTargetContacts} | Health Pulse: ${avgHealth}/5 (90d: ${trendTag}) | USP Reviews: ${uspCount}/2`;
    })
    .join('\n');

  const aolPacks = state.aolCrossover?.packs || [];
  const totalAol = aolPacks.reduce((s, p) => s + p.aolDenCount, 0);
  const totalBridged = aolPacks.reduce((s, p) => s + p.bridgedCount, 0);
  const visitsDone = aolPacks.filter((p) => p.troopVisitCompleted).length;

  const activityLines = state.districtActivities
    .filter((a) => a.isFrontier)
    .map((a) => {
      const done = a.checklist.filter((c) => c.completed).length;
      const pct = a.checklist.length > 0 ? Math.round((done * 100) / a.checklist.length) : 100;
      return `- **${a.title}** (${a.dateLabel}) — Stage: ${a.stage} | Patrols: ${a.patrolCount} | Readiness: ${pct}% (${done}/${a.checklist.length})`;
    })
    .join('\n');

  return [
    `# FRONTIER DISTRICT MONTHLY FIELD OPERATIONS REPORT`,
    `**Prepared By:** ${USER_PROFILE.name} (BSA ID: ${USER_PROFILE.bsaId})`,
    `**District / Council:** ${USER_PROFILE.district} • ${USER_PROFILE.council}`,
    `**Report Date:** ${todayStr}`,
    ``,
    `---`,
    ``,
    `## 1. 6-Unit Commissioner Portfolio & 90-Day Health Momentum`,
    `- **Units Current (<25 Days):** ${currentUnder25} / ${state.units.length}`,
    `- **Pending my.scouting Queue:** ${unsyncedCount} contact(s)`,
    unitLines,
    ``,
    `## 2. Commissioner Award of Excellence & Arrowhead Progress`,
    `- **Roundtables Contributed / Attended:** ${rec.roundtablesAttendedThisYear} / 9+ target`,
    `- **Collaborative Unit Service Plan (USP) Reviews:** ${uspDoneCount} / ${state.units.length * 2} semi-annual check-ins`,
    `- **SAFEguarding / YPT Valid Through:** ${rec.yptExpirationDate} | **Latest CED:** ${rec.continuingEdDate}`,
    ``,
    `## 3. Frontier Dropped-Youth Outreach & AOL Bridging Pipeline`,
    `- **Total Families Contacted:** ${totalOutreach}`,
    `- **Paid Active Renewal Needing Council Roster Sync:** ${state.droppedYouthOutreach.activePaidRenewalNeedsSync}`,
    `- **Bounced Emails Queued for Phone/Text Follow-Up:** ${state.droppedYouthOutreach.bouncedEmailsForPhoneText}`,
    `- **Confirmed Stepping Back or Moved Out of State:** ${state.droppedYouthOutreach.confirmedSteppingBackOrMoved}`,
    `- **Awaiting Family Reply:** ${state.droppedYouthOutreach.awaitingReply}`,
    ...(aolPacks.length > 0
      ? [
          `- **AOL Crossover Pipeline (Packs 307, 333, 358, 585):** ${totalAol} AOL Scouts | ${visitsDone}/${aolPacks.length} Packs Completed Troop Visits | ${totalBridged} Bridged`,
        ]
      : []),
    `- **Summary Note:** ${state.droppedYouthOutreach.initialsAndUnitNotes}`,
    ``,
    `## 4. Frontier Roundtable & District Activities`,
    `- **Next 2nd Wednesday Cadence:** ${state.roundtable.nextMeetingDate} @ ${state.roundtable.location} (6:15 PM DC Huddle / 7:00 PM Roundtable)`,
    `- **Featured Breakout:** ${state.roundtable.workshopBreakoutTopic} (*${state.roundtable.workshopMonthTheme}*)`,
    activityLines,
  ].join('\n');
}

export function openPrintableOnePageSheet(title: string, subtitle: string, bodyText: string) {
  const win = window.open('', '_blank', 'noopener,noreferrer,width=860,height=960');
  if (!win) return false;
  const escaped = bodyText
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;');
  win.document.write(`<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <title>${title}</title>
  <style>
    body {
      font-family: 'Plus Jakarta Sans', -apple-system, BlinkMacSystemFont, sans-serif;
      color: #0f1f18;
      margin: 28px;
      line-height: 1.5;
    }
    .header {
      border-bottom: 3px solid #d97706;
      padding-bottom: 12px;
      margin-bottom: 18px;
      display: flex;
      justify-content: space-between;
      align-items: flex-end;
    }
    h1 { font-size: 20px; margin: 0; }
    .sub { font-size: 12px; color: #475569; margin-top: 4px; font-weight: 600; }
    .badge {
      background: #fef3c7;
      color: #92400e;
      padding: 4px 10px;
      border-radius: 999px;
      font-size: 11px;
      font-weight: 800;
    }
    pre {
      white-space: pre-wrap;
      word-wrap: break-word;
      font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
      font-size: 12px;
      background: #f8fafc;
      border: 1px solid #cbd5e1;
      border-radius: 14px;
      padding: 16px;
    }
    @media print {
      body { margin: 12mm; }
      .no-print { display: none; }
    }
  </style>
</head>
<body>
  <div class="header">
    <div>
      <h1>${title}</h1>
      <div class="sub">${subtitle}</div>
    </div>
    <span class="badge">Frontier Fieldhouse • Zero Youth PII</span>
  </div>
  <div class="no-print" style="margin-bottom:14px;">
    <button onclick="window.print()" style="background:#0f1f18;color:#fbbf24;border:none;border-radius:999px;padding:8px 18px;font-weight:800;cursor:pointer;">
      Print / Save as 1-Page PDF
    </button>
  </div>
  <pre>${escaped}</pre>
</body>
</html>`);
  win.document.close();
  return true;
}
