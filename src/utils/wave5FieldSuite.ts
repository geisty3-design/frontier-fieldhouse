import {
  DistrictEventDutyRole,
  DistrictEventStaffAssignment,
  FieldhouseState,
  FrontierUnit,
  FundraiserFinancialSettlement,
  Key3SuccessionStatus,
  PostOutingGearTriage,
  UnitRenewalBillingMode,
  Wave5OperationsState,
  Wave5UnitSuccessionAndBudgetPlan,
} from '../types';
import { formatMetricCell, resolveUnitMetrics } from './officialUnitMetrics';
import {
  DEFAULT_QUARTERMASTER_DUTY,
  resolveActiveProfile,
} from './v220DefaultsAndHelpers';
import { DEFAULT_ROUNDTABLE_LOCATION } from './wave1OnboardingSuite';
import { isUnassignedLeaderName } from './workspaceMergeAndClean';

// ============================================================================
// 0. CLEAN-SLATE DEFAULTS & RESOLVER (ZERO FAKE NUMBERS, ZERO YOUTH PII)
// ============================================================================

export const MY_SIX_PORTFOLIO_SPECS: ReadonlyArray<{
  unitId: string;
  badgeLabel: string;
  program: 'Pack' | 'Troop';
  topLeaderRole: 'Cubmaster' | 'Scoutmaster';
  outdoorTrainingCourse: 'BALOO' | 'IOLS';
}> = [
  {
    unitId: 'pack-307',
    badgeLabel: 'Pack 307F',
    program: 'Pack',
    topLeaderRole: 'Cubmaster',
    outdoorTrainingCourse: 'BALOO',
  },
  {
    unitId: 'pack-333',
    badgeLabel: 'Pack 333F',
    program: 'Pack',
    topLeaderRole: 'Cubmaster',
    outdoorTrainingCourse: 'BALOO',
  },
  {
    unitId: 'pack-358',
    badgeLabel: 'Pack 358B',
    program: 'Pack',
    topLeaderRole: 'Cubmaster',
    outdoorTrainingCourse: 'BALOO',
  },
  {
    unitId: 'troop-358',
    badgeLabel: 'Troop 358B',
    program: 'Troop',
    topLeaderRole: 'Scoutmaster',
    outdoorTrainingCourse: 'IOLS',
  },
  {
    unitId: 'pack-585',
    badgeLabel: 'Pack 585F',
    program: 'Pack',
    topLeaderRole: 'Cubmaster',
    outdoorTrainingCourse: 'BALOO',
  },
  {
    unitId: 'troop-585',
    badgeLabel: 'Troop 585F',
    program: 'Troop',
    topLeaderRole: 'Scoutmaster',
    outdoorTrainingCourse: 'IOLS',
  },
] as const;

export const DISTRICT_EVENT_DUTY_ROLES: readonly DistrictEventDutyRole[] = [
  'Event Chair',
  'Health Officer / Medic',
  'Short-Term Camp Admin',
  'Station Mayor',
  'HQ Radio & Check-In',
] as const;

export function createEmptyUnitSuccessionAndBudgetPlan(
  unitId: string
): Wave5UnitSuccessionAndBudgetPlan {
  return {
    unitId,
    successionStatus: 'Unset',
    apprenticeRoleNote: '',
    iolsOrBalooTargetCount: 0,
    renewalBillingMode: 'Unset',
    annualBudgetAdopted: false,
    feb2028CommonCycleReady: false,
    annualDuesNote: '',
  };
}

export function createEmptyUnitPlansMap(): Record<string, Wave5UnitSuccessionAndBudgetPlan> {
  const out: Record<string, Wave5UnitSuccessionAndBudgetPlan> = {};
  for (const spec of MY_SIX_PORTFOLIO_SPECS) {
    out[spec.unitId] = createEmptyUnitSuccessionAndBudgetPlan(spec.unitId);
  }
  return out;
}

export const DEFAULT_FUNDRAISER_SETTLEMENT: FundraiserFinancialSettlement = {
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
};

export const DEFAULT_POST_OUTING_GEAR_TRIAGE: PostOutingGearTriage = {
  wetTentsDryingCount: 0,
  stoveOrLanternRepairCount: 0,
  consumablesRestockNote: '',
  assignedQmPatrolNote: '',
  allBinsReturnedVerified: false,
};

export const DEFAULT_WAVE5_OPERATIONS: Wave5OperationsState = {
  unitPlansByUnit: createEmptyUnitPlansMap(),
  rtHandoutResourceLinksNote: '',
  rtDistrictAnnouncementsNote: '',
  districtEventStaffRoster: [],
  fundraiserSettlement: { ...DEFAULT_FUNDRAISER_SETTLEMENT },
  postOutingGearTriage: { ...DEFAULT_POST_OUTING_GEAR_TRIAGE },
};

const VALID_SUCCESSION: readonly Key3SuccessionStatus[] = [
  'Unset',
  'Recruiting',
  'Apprentice',
  'Solid',
];

const VALID_BILLING: readonly UnitRenewalBillingMode[] = [
  'Unset',
  'Family-Pay',
  'Unit-Pay',
  'Hybrid',
];

export function resolveWave5Operations(
  stateOrRaw?: FieldhouseState | Wave5OperationsState | null
): Wave5OperationsState {
  const raw: Partial<Wave5OperationsState> =
    stateOrRaw && 'units' in stateOrRaw && 'contacts' in stateOrRaw
      ? stateOrRaw.wave5Operations || {}
      : ((stateOrRaw as Partial<Wave5OperationsState>) || {});

  const plans = createEmptyUnitPlansMap();
  for (const spec of MY_SIX_PORTFOLIO_SPECS) {
    const incoming = raw.unitPlansByUnit?.[spec.unitId];
    if (incoming) {
      const succ: Key3SuccessionStatus = VALID_SUCCESSION.includes(
        incoming.successionStatus as Key3SuccessionStatus
      )
        ? (incoming.successionStatus as Key3SuccessionStatus)
        : 'Unset';
      const bill: UnitRenewalBillingMode = VALID_BILLING.includes(
        incoming.renewalBillingMode as UnitRenewalBillingMode
      )
        ? (incoming.renewalBillingMode as UnitRenewalBillingMode)
        : 'Unset';

      plans[spec.unitId] = {
        unitId: spec.unitId,
        successionStatus: succ,
        apprenticeRoleNote: (incoming.apprenticeRoleNote || '').trim(),
        iolsOrBalooTargetCount: Math.max(0, Number(incoming.iolsOrBalooTargetCount) || 0),
        renewalBillingMode: bill,
        annualBudgetAdopted: Boolean(incoming.annualBudgetAdopted),
        feb2028CommonCycleReady: Boolean(incoming.feb2028CommonCycleReady),
        annualDuesNote: (incoming.annualDuesNote || '').trim(),
      };
    }
  }

  const rawRoster = Array.isArray(raw.districtEventStaffRoster)
    ? raw.districtEventStaffRoster
    : [];
  const cleanRoster: DistrictEventStaffAssignment[] = rawRoster
    .filter((r): r is DistrictEventStaffAssignment => Boolean(r && r.id && r.adultName))
    .map((r) => ({
      id: String(r.id),
      adultName: String(r.adultName).trim(),
      dutyRole: DISTRICT_EVENT_DUTY_ROLES.includes(r.dutyRole as DistrictEventDutyRole)
        ? (r.dutyRole as DistrictEventDutyRole)
        : 'Station Mayor',
      eventTitle: (r.eventTitle || 'Frontier District Event').trim(),
      yptVerified: Boolean(r.yptVerified),
      cert5YrVerified: Boolean(r.cert5YrVerified),
      updatedAt: r.updatedAt || '',
    }));

  const fs = raw.fundraiserSettlement || DEFAULT_FUNDRAISER_SETTLEMENT;
  const gt = raw.postOutingGearTriage || DEFAULT_POST_OUTING_GEAR_TRIAGE;

  return {
    unitPlansByUnit: plans,
    rtHandoutResourceLinksNote: (raw.rtHandoutResourceLinksNote || '').trim(),
    rtDistrictAnnouncementsNote: (raw.rtDistrictAnnouncementsNote || '').trim(),
    districtEventStaffRoster: cleanRoster,
    fundraiserSettlement: {
      glazedSellPrice: Math.max(0, Number(fs.glazedSellPrice) || 0),
      glazedWholesaleCost: Math.max(0, Number(fs.glazedWholesaleCost) || 0),
      assortedSellPrice: Math.max(0, Number(fs.assortedSellPrice) || 0),
      assortedWholesaleCost: Math.max(0, Number(fs.assortedWholesaleCost) || 0),
      coffeeSellPrice: Math.max(0, Number(fs.coffeeSellPrice) || 0),
      coffeeWholesaleCost: Math.max(0, Number(fs.coffeeWholesaleCost) || 0),
      supplyAndDeliveryExpense: Math.max(0, Number(fs.supplyAndDeliveryExpense) || 0),
      vendorInvoicePaid: Boolean(fs.vendorInvoicePaid),
      treasurerDepositVerified: Boolean(fs.treasurerDepositVerified),
      settlementNote: (fs.settlementNote || '').trim(),
    },
    postOutingGearTriage: {
      wetTentsDryingCount: Math.max(0, Number(gt.wetTentsDryingCount) || 0),
      stoveOrLanternRepairCount: Math.max(0, Number(gt.stoveOrLanternRepairCount) || 0),
      consumablesRestockNote: (gt.consumablesRestockNote || '').trim(),
      assignedQmPatrolNote: (gt.assignedQmPatrolNote || '').trim(),
      allBinsReturnedVerified: Boolean(gt.allBinsReturnedVerified),
    },
  };
}

// ============================================================================
// 1. KEY-3 LEADERSHIP SUCCESSION & IOLS / BALOO TRAINING PLANNER
//    (Strictly zero confidentialCoachingNote leakage!)
// ============================================================================

export interface UnitKey3SuccessionRow {
  unitId: string;
  badgeLabel: string;
  program: 'Pack' | 'Troop';
  outdoorTrainingCourse: 'BALOO' | 'IOLS';
  hasTopUnitLeader: boolean;
  hasCommitteeChair: boolean;
  hasCor: boolean;
  filledKey3Count: number; // 0..3
  namedLeadersCount: number;
  trainedLeadersCount: number;
  untrainedNamedLeadersCount: number;
  officialTrainingPctLabel: string;
  plan: Wave5UnitSuccessionAndBudgetPlan;
}

export interface PortfolioSuccessionSummary {
  rows: UnitKey3SuccessionRow[];
  unitsWithFullKey3: number;
  unitsWithSuccessionBench: number; // Apprentice or Solid
  totalSpringOutdoorCourseCandidates: number;
  compactBadge: string;
}

export function evaluatePortfolioKey3Succession(
  state: FieldhouseState
): PortfolioSuccessionSummary {
  const w5 = resolveWave5Operations(state);
  const rows: UnitKey3SuccessionRow[] = MY_SIX_PORTFOLIO_SPECS.map((spec) => {
    const unit: FrontierUnit | undefined = state.units.find((u) => u.id === spec.unitId);
    const namedLeaders = (unit?.leaders || []).filter((l) => !isUnassignedLeaderName(l.name));

    const hasTopUnitLeader = namedLeaders.some((l) => {
      const r = l.role.toLowerCase();
      return (
        r.includes('cubmaster') ||
        r.includes('scoutmaster') ||
        r === 'cm' ||
        r === 'sm'
      ) && !r.includes('assistant');
    });
    const hasCommitteeChair = namedLeaders.some((l) => {
      const r = l.role.toLowerCase();
      return r.includes('committee chair') || r === 'cc';
    });
    const hasCor =
      !isUnassignedLeaderName(unit?.corName) ||
      namedLeaders.some((l) => {
        const r = l.role.toLowerCase();
        return r.includes('chartered org') || r === 'cor';
      });

    const filledKey3Count =
      (hasTopUnitLeader ? 1 : 0) + (hasCommitteeChair ? 1 : 0) + (hasCor ? 1 : 0);
    const trainedLeadersCount = namedLeaders.filter(
      (l) => l.positionTrained !== false
    ).length;
    const untrainedNamedLeadersCount = Math.max(0, namedLeaders.length - trainedLeadersCount);
    const metrics = resolveUnitMetrics(unit);
    const plan =
      w5.unitPlansByUnit[spec.unitId] || createEmptyUnitSuccessionAndBudgetPlan(spec.unitId);

    return {
      unitId: spec.unitId,
      badgeLabel: spec.badgeLabel,
      program: spec.program,
      outdoorTrainingCourse: spec.outdoorTrainingCourse,
      hasTopUnitLeader,
      hasCommitteeChair,
      hasCor,
      filledKey3Count,
      namedLeadersCount: namedLeaders.length,
      trainedLeadersCount,
      untrainedNamedLeadersCount,
      officialTrainingPctLabel: formatMetricCell(metrics.training),
      plan,
    };
  });

  const unitsWithFullKey3 = rows.filter((r) => r.filledKey3Count === 3).length;
  const unitsWithSuccessionBench = rows.filter(
    (r) => r.plan.successionStatus === 'Apprentice' || r.plan.successionStatus === 'Solid'
  ).length;
  const totalSpringOutdoorCourseCandidates = rows.reduce(
    (sum, r) => sum + r.plan.iolsOrBalooTargetCount,
    0
  );

  return {
    rows,
    unitsWithFullKey3,
    unitsWithSuccessionBench,
    totalSpringOutdoorCourseCandidates,
    compactBadge: `Key-3 ${unitsWithFullKey3}/6 • Bench ${unitsWithSuccessionBench}/6`,
  };
}

export function buildKey3SuccessionCoachingBrief(
  state: FieldhouseState,
  unitId?: string
): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const summary = evaluatePortfolioKey3Succession(state);
  const targets = unitId ? summary.rows.filter((r) => r.unitId === unitId) : summary.rows;

  const lines: string[] = [
    unitId && targets[0]
      ? `KEY-3 LEADERSHIP CONTINUITY & TRAINING CHECK-IN — ${targets[0].badgeLabel.toUpperCase()}`
      : 'FRONTIER 6-UNIT KEY-3 SUCCESSION & SPRING IOLS/BALOO TRAINING BRIEF',
    `Prepared by: ${profile.name}, Unit Commissioner (${profile.district}, ${profile.council})`,
    '',
  ];

  for (const r of targets) {
    const missingRoles: string[] = [];
    if (!r.hasTopUnitLeader) {
      missingRoles.push(r.program === 'Pack' ? 'Cubmaster' : 'Scoutmaster');
    }
    if (!r.hasCommitteeChair) missingRoles.push('Committee Chair');
    if (!r.hasCor) missingRoles.push('COR');

    lines.push(
      `• ${r.badgeLabel}: Key-3 ${r.filledKey3Count}/3${
        missingRoles.length > 0 ? ` (Open: ${missingRoles.join(', ')})` : ' (Full Key-3 ✓)'
      } | my.scouting Trained: ${r.officialTrainingPctLabel} | Bench: ${r.plan.successionStatus}`
    );
    if (r.plan.apprenticeRoleNote) {
      lines.push(`  Next-in-Line / Apprentice Focus: ${r.plan.apprenticeRoleNote}`);
    }
    if (r.plan.iolsOrBalooTargetCount > 0 || r.untrainedNamedLeadersCount > 0) {
      lines.push(
        `  Spring Training Opportunity: ${r.plan.iolsOrBalooTargetCount} adult(s) queued for ${r.outdoorTrainingCourse}${
          r.untrainedNamedLeadersCount > 0
            ? ` • ${r.untrainedNamedLeadersCount} adult(s) completing online position modules`
            : ''
        }`
      );
    }
  }

  lines.push(
    '',
    'Collaborative Coaching Note: Strong units invite one apprentice adult alongside each Key-3 chair early so families enjoy seamless leadership continuity.'
  );
  return lines.join('\n');
}

// ============================================================================
// 2. ANNUAL UNIT BUDGET, DUES & FEB 2028 COMMON RENEWAL CYCLE READINESS
// ============================================================================

export interface PortfolioBudgetRenewalSummary {
  budgetsAdoptedCount: number;
  feb2028ReadyCount: number;
  unitPayOrHybridCount: number;
  rows: Array<{
    unitId: string;
    badgeLabel: string;
    retentionMetricLabel: string;
    plan: Wave5UnitSuccessionAndBudgetPlan;
  }>;
}

export function evaluatePortfolioBudgetAndRenewalReadiness(
  state: FieldhouseState
): PortfolioBudgetRenewalSummary {
  const w5 = resolveWave5Operations(state);
  const rows = MY_SIX_PORTFOLIO_SPECS.map((spec) => {
    const unit = state.units.find((u) => u.id === spec.unitId);
    const metrics = resolveUnitMetrics(unit);
    const plan =
      w5.unitPlansByUnit[spec.unitId] || createEmptyUnitSuccessionAndBudgetPlan(spec.unitId);
    return {
      unitId: spec.unitId,
      badgeLabel: spec.badgeLabel,
      retentionMetricLabel: formatMetricCell(metrics.retention),
      plan,
    };
  });

  return {
    budgetsAdoptedCount: rows.filter((r) => r.plan.annualBudgetAdopted).length,
    feb2028ReadyCount: rows.filter((r) => r.plan.feb2028CommonCycleReady).length,
    unitPayOrHybridCount: rows.filter(
      (r) => r.plan.renewalBillingMode === 'Unit-Pay' || r.plan.renewalBillingMode === 'Hybrid'
    ).length,
    rows,
  };
}

export function buildFeb2028BudgetCoachingSheetText(state: FieldhouseState): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const evalRes = evaluatePortfolioBudgetAndRenewalReadiness(state);
  const lines: string[] = [
    'UNIT ANNUAL PROGRAM BUDGET & FEB 2028 COMMON RENEWAL CYCLE COACHING SHEET',
    `Unit Commissioner: ${profile.name} (${profile.district}, ${profile.council})`,
    `Portfolio Progress: ${evalRes.budgetsAdoptedCount}/6 Annual Budgets Adopted • ${evalRes.feb2028ReadyCount}/6 Feb 2028 Cycle Ready`,
    '',
    '2027 -> FEB 2028 RENEWAL PLANNING CHECKPOINTS:',
    '1. Active Registration Rule (Effective Jan 1, 2027): Membership grace periods ended Dec 31, 2026 — all youth and adults participating in outings or advancement must hold active registration.',
    '2. Transition to Common Feb 2028 Renewal Cycle: Align unit program budgeting, fundraising reserves, and committee treasurer tracking toward the unit-managed February 2028 common renewal window.',
    '3. Clear Family Communication: Separate National/Council registration from unit program dues and show how product sales offset family out-of-pocket costs.',
    '',
    'UNIT STATUS SNAPSHOT (AGGREGATE ONLY — ZERO YOUTH PII):',
  ];

  for (const r of evalRes.rows) {
    lines.push(
      `• ${r.badgeLabel}: Mode ${r.plan.renewalBillingMode} | Budget ${
        r.plan.annualBudgetAdopted ? 'Adopted ✓' : 'In Draft'
      } | Feb 2028 ${r.plan.feb2028CommonCycleReady ? 'Aligned ✓' : 'Planning'} | Retention ${
        r.retentionMetricLabel
      }${r.plan.annualDuesNote ? ` (${r.plan.annualDuesNote})` : ''}`
    );
  }
  return lines.join('\n');
}

// ============================================================================
// 3. OLEY ROUNDTABLE TAKE-HOME PACKET & BREAKOUT HANDOUT BUILDER
//    (Strictly respects frontierOnlyFilter & excludes commissionerPrivateNotes!)
// ============================================================================

function escapeHtml(raw: string): string {
  return raw
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

export function buildRoundtableTakeHomePacketText(state: FieldhouseState): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const w5 = resolveWave5Operations(state);
  const rt = state.roundtable;
  const venue = rt.location || DEFAULT_ROUNDTABLE_LOCATION;
  const visibleActivities = state.districtActivities.filter((a) =>
    state.frontierOnlyFilter ? a.isFrontier : true
  );

  const lines: string[] = [
    `FRONTIER DISTRICT (05) ROUNDTABLE TAKE-HOME PACKET`,
    `Meeting Date: ${rt.nextMeetingDate || '2nd Wednesday'} • 7:00 PM Roundtable (6:15 PM Commissioner Staff)`,
    `Venue: ${venue}`,
    `District Leadership: Andy Rimby (DC/RTC) • Abby Wertman (Frontier DE) • ${profile.name} (RT & Activities)`,
    '',
    `FEATURED BREAKOUT: ${rt.workshopBreakoutTopic || 'Monthly Unit Program Spotlight'}`,
    `Theme: ${rt.workshopMonthTheme || 'Frontier District Program'} • Audience: ${rt.workshopAudience || 'All Frontier Leaders'}`,
  ];

  if (rt.workshopTakeaways.trim()) {
    lines.push(`Key Takeaways:\n${rt.workshopTakeaways.trim()}`);
  }
  if (w5.rtDistrictAnnouncementsNote) {
    lines.push('', `DISTRICT ANNOUNCEMENTS & REMINDERS:\n${w5.rtDistrictAnnouncementsNote}`);
  }
  if (w5.rtHandoutResourceLinksNote) {
    lines.push('', `HANDOUT RESOURCES & LINKS:\n${w5.rtHandoutResourceLinksNote}`);
  }

  if (visibleActivities.length > 0) {
    lines.push('', 'UPCOMING FRONTIER DISTRICT EVENTS:');
    for (const act of visibleActivities.slice(0, 6)) {
      lines.push(
        `• ${act.title} (${act.dateLabel || 'TBD'})${
          act.facilityNotes ? ` — ${act.facilityNotes}` : ''
        }`
      );
    }
  }

  lines.push(
    '',
    '2027 POLICY REMINDERS: Active registration required Jan 1, 2027 (zero grace period) • Two-deep 21+ leadership applies to activity as a whole • Female 21+ registered leader required on overnight female youth activities • E-scooters & e-bikes prohibited.'
  );
  return lines.join('\n');
}

export function buildRoundtableTakeHomePacketHtml(state: FieldhouseState): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const w5 = resolveWave5Operations(state);
  const rt = state.roundtable;
  const venue = rt.location || DEFAULT_ROUNDTABLE_LOCATION;
  const visibleActivities = state.districtActivities.filter((a) =>
    state.frontierOnlyFilter ? a.isFrontier : true
  );

  const eventItemsHtml =
    visibleActivities.length === 0
      ? '<li>Check Hawk Mountain Council Frontier District calendar for upcoming dates.</li>'
      : visibleActivities
          .slice(0, 6)
          .map(
            (a) =>
              `<li><strong>${escapeHtml(a.title)}</strong> (${escapeHtml(
                a.dateLabel || 'Date TBD'
              )})${a.facilityNotes ? ` — ${escapeHtml(a.facilityNotes)}` : ''}</li>`
          )
          .join('');

  return `<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8" />
<title>Frontier District Roundtable Take-Home Packet</title>
<style>
  body { font-family: system-ui, -apple-system, sans-serif; color: #0f1f18; max-width: 800px; margin: 24px auto; padding: 0 20px; line-height: 1.5; }
  .banner { background: #0f1f18; color: #f8fafc; padding: 20px 24px; border-radius: 16px; border-bottom: 5px solid #d97706; }
  .eyebrow { color: #fbbf24; font-size: 12px; font-weight: 800; text-transform: uppercase; letter-spacing: 0.08em; }
  h1 { margin: 6px 0 4px; font-size: 22px; }
  .card { border: 1px solid #cbd5e1; border-radius: 14px; padding: 16px 18px; margin-top: 16px; background: #f8fafc; }
  h2 { margin: 0 0 8px; font-size: 15px; color: #14532d; text-transform: uppercase; letter-spacing: 0.04em; }
  pre { white-space: pre-wrap; font-family: inherit; margin: 0; }
  @media print { body { margin: 0; } }
</style>
</head>
<body>
  <div class="banner">
    <div class="eyebrow">Frontier District (05) • Hawk Mountain Council • 2nd Wednesday</div>
    <h1>Roundtable Leader Take-Home Packet (${escapeHtml(rt.nextMeetingDate || 'Monthly Session')})</h1>
    <div style="font-size:13px;opacity:0.9;">${escapeHtml(venue)} • Andy Rimby (DC/RTC) • Abby Wertman (DE) • ${escapeHtml(profile.name)}</div>
  </div>
  <div class="card">
    <h2>Featured Breakout: ${escapeHtml(rt.workshopBreakoutTopic || 'Unit Program Workshop')}</h2>
    <div><strong>Theme:</strong> ${escapeHtml(rt.workshopMonthTheme || 'Frontier District')} • <strong>Audience:</strong> ${escapeHtml(rt.workshopAudience || 'All Frontier Leaders')}</div>
    ${rt.workshopTakeaways.trim() ? `<pre style="margin-top:8px;">${escapeHtml(rt.workshopTakeaways.trim())}</pre>` : ''}
  </div>
  ${
    w5.rtDistrictAnnouncementsNote
      ? `<div class="card"><h2>District Announcements</h2><pre>${escapeHtml(w5.rtDistrictAnnouncementsNote)}</pre></div>`
      : ''
  }
  ${
    w5.rtHandoutResourceLinksNote
      ? `<div class="card"><h2>Breakout Resources &amp; Reference Links</h2><pre>${escapeHtml(w5.rtHandoutResourceLinksNote)}</pre></div>`
      : ''
  }
  <div class="card">
    <h2>Upcoming Frontier District Events</h2>
    <ul>${eventItemsHtml}</ul>
  </div>
  <div class="card">
    <h2>2027 Guide to Safe Scouting &amp; Advancement Quick Reminders</h2>
    <ul>
      <li><strong>Active Registration (Jan 1, 2027):</strong> Grace periods ended Dec 31, 2026 — active registration required for all youth and adult participants.</li>
      <li><strong>Two-Deep &amp; Overnight Female Leadership:</strong> Two registered 21+ leaders (MBC-only does not count); female 21+ leader required on overnight female youth activities.</li>
      <li><strong>GTSS Prohibitions &amp; Advancement:</strong> E-scooters &amp; e-bikes prohibited; Scouts underway on rank/merit badge before Jan 1, 2027 may finish under prior requirements (GTA 7.0.4.3).</li>
    </ul>
  </div>
</body>
</html>`;
}

// ============================================================================
// 4. DISTRICT EVENT ADULT STAFF & SAFETY COVERAGE ROSTER (ADULT ONLY — ZERO PII)
// ============================================================================

export interface DistrictEventSafetyEvaluation {
  totalStaffCount: number;
  yptVerifiedCount: number;
  hasEventChair: boolean;
  hasHealthOfficer: boolean;
  hasShortTermCampAdmin5Yr: boolean;
  stationMayorCount: number;
  allSafetyGatesMet: boolean;
  compactSafetyBadge: string;
}

export function evaluateDistrictEventStaffSafety(
  state: FieldhouseState,
  eventFilterTitle?: string
): DistrictEventSafetyEvaluation {
  const w5 = resolveWave5Operations(state);
  const roster = eventFilterTitle
    ? w5.districtEventStaffRoster.filter(
        (r) => r.eventTitle.toLowerCase() === eventFilterTitle.toLowerCase()
      )
    : w5.districtEventStaffRoster;

  const yptVerifiedCount = roster.filter((r) => r.yptVerified).length;
  const hasEventChair = roster.some((r) => r.dutyRole === 'Event Chair' && r.yptVerified);
  const hasHealthOfficer = roster.some(
    (r) => r.dutyRole === 'Health Officer / Medic' && r.yptVerified
  );
  const hasShortTermCampAdmin5Yr = roster.some(
    (r) => r.dutyRole === 'Short-Term Camp Admin' && r.yptVerified && r.cert5YrVerified
  );
  const stationMayorCount = roster.filter((r) => r.dutyRole === 'Station Mayor').length;

  const allSafetyGatesMet =
    roster.length >= 2 &&
    yptVerifiedCount === roster.length &&
    hasEventChair &&
    hasHealthOfficer;

  return {
    totalStaffCount: roster.length,
    yptVerifiedCount,
    hasEventChair,
    hasHealthOfficer,
    hasShortTermCampAdmin5Yr,
    stationMayorCount,
    allSafetyGatesMet,
    compactSafetyBadge:
      roster.length === 0
        ? '0 Staff Assigned'
        : allSafetyGatesMet
          ? `${roster.length} Staff • Safety Ready ✓`
          : `${roster.length} Staff • Check Medic/Chair`,
  };
}

export function formatDistrictEventStaffRosterText(state: FieldhouseState): string {
  const w5 = resolveWave5Operations(state);
  const evalRes = evaluateDistrictEventStaffSafety(state);
  const lines: string[] = [
    'FRONTIER DISTRICT EVENT ADULT STAFF & SAFETY DUTY ROSTER',
    `Summary: ${evalRes.totalStaffCount} Adult Volunteers (${evalRes.yptVerifiedCount}/${evalRes.totalStaffCount} YPT Verified) • Station Mayors: ${evalRes.stationMayorCount}`,
    `Safety Gates: Event Chair ${evalRes.hasEventChair ? '✓' : 'Needed'} | Health Officer/Medic ${
      evalRes.hasHealthOfficer ? '✓' : 'Needed'
    } | Short-Term Camp Admin (5-Yr Cert) ${evalRes.hasShortTermCampAdmin5Yr ? '✓' : 'Optional/Day Event'}`,
    '',
  ];

  if (w5.districtEventStaffRoster.length === 0) {
    lines.push('No adult event staff assigned yet.');
  } else {
    for (const s of w5.districtEventStaffRoster) {
      lines.push(
        `• [${s.dutyRole}] ${s.adultName} — ${s.eventTitle} (${
          s.yptVerified ? 'YPT ✓' : 'Verify YPT'
        }${s.cert5YrVerified ? ', 5-Yr Cert/Med ✓' : ''})`
      );
    }
  }
  return lines.join('\n');
}

// ============================================================================
// 5. TROOP 377F FUNDRAISER FINANCIAL SETTLEMENT & TREASURER NET PROCEEDS
//    (Aggregate counts & dollars only — strictly zero youth PII)
// ============================================================================

export interface FundraiserSettlementEvaluation {
  glazedDozens: number;
  assortedDozens: number;
  coffeeBags: number;
  grossRevenue: number;
  wholesaleInvoiceTotal: number;
  expenses: number;
  netTroopProceeds: number;
  marginPct: number;
  vendorInvoicePaid: boolean;
  treasurerDepositVerified: boolean;
  isSettledComplete: boolean;
  compactProceedsBadge: string;
}

export function evaluateTroop377FundraiserSettlement(
  state: FieldhouseState
): FundraiserSettlementEvaluation {
  const calc = state.fundraiserCalculator || {
    originalGlazedDozens: 0,
    specialtyAssortedDozens: 0,
    givingBeanBags: 0,
  };
  const fs = resolveWave5Operations(state).fundraiserSettlement;

  const glazedDozens = Math.max(0, calc.originalGlazedDozens);
  const assortedDozens = Math.max(0, calc.specialtyAssortedDozens);
  const coffeeBags = Math.max(0, calc.givingBeanBags);

  const grossRevenue =
    glazedDozens * fs.glazedSellPrice +
    assortedDozens * fs.assortedSellPrice +
    coffeeBags * fs.coffeeSellPrice;

  const wholesaleInvoiceTotal =
    glazedDozens * fs.glazedWholesaleCost +
    assortedDozens * fs.assortedWholesaleCost +
    coffeeBags * fs.coffeeWholesaleCost;

  const expenses = fs.supplyAndDeliveryExpense;
  const netTroopProceeds = grossRevenue - wholesaleInvoiceTotal - expenses;
  const marginPct =
    grossRevenue > 0 ? Math.round((netTroopProceeds / grossRevenue) * 100) : 0;

  const isSettledComplete =
    grossRevenue > 0 && fs.vendorInvoicePaid && fs.treasurerDepositVerified;

  return {
    glazedDozens,
    assortedDozens,
    coffeeBags,
    grossRevenue,
    wholesaleInvoiceTotal,
    expenses,
    netTroopProceeds,
    marginPct,
    vendorInvoicePaid: fs.vendorInvoicePaid,
    treasurerDepositVerified: fs.treasurerDepositVerified,
    isSettledComplete,
    compactProceedsBadge:
      grossRevenue === 0
        ? 'Set Prices to Calculate'
        : `Net $${netTroopProceeds.toFixed(2)} (${marginPct}%)`,
  };
}

export function buildTroop377TreasurerSettlementText(state: FieldhouseState): string {
  const ev = evaluateTroop377FundraiserSettlement(state);
  const fs = resolveWave5Operations(state).fundraiserSettlement;
  const lines: string[] = [
    'TROOP 377F WINTER FUNDRAISER — COMMITTEE TREASURER SETTLEMENT SUMMARY',
    'Team: Chad Geist, Jenna Savitsky, Caryn, Lauren Brensinger, Ryan Parsons',
    '',
    `• Original Glazed: ${ev.glazedDozens} doz (Sell $${fs.glazedSellPrice.toFixed(2)} / Cost $${fs.glazedWholesaleCost.toFixed(2)})`,
    `• Specialty Assorted: ${ev.assortedDozens} doz (Sell $${fs.assortedSellPrice.toFixed(2)} / Cost $${fs.assortedWholesaleCost.toFixed(2)})`,
    `• Giving Bean Coffee: ${ev.coffeeBags} bags (Sell $${fs.coffeeSellPrice.toFixed(2)} / Cost $${fs.coffeeWholesaleCost.toFixed(2)})`,
    '',
    `Gross Collected: $${ev.grossRevenue.toFixed(2)}`,
    `Wholesale Vendor Invoice: $${ev.wholesaleInvoiceTotal.toFixed(2)} (${ev.vendorInvoicePaid ? 'PAID ✓' : 'Pending'})`,
    `Delivery & Sorting Supplies: $${ev.expenses.toFixed(2)}`,
    `NET TROOP 377F PROCEEDS: $${ev.netTroopProceeds.toFixed(2)} (${ev.marginPct}% net margin)`,
    `Treasurer Bank Deposit: ${ev.treasurerDepositVerified ? 'VERIFIED ✓' : 'Pending Deposit'}`,
  ];
  if (fs.settlementNote) {
    lines.push(`Notes: ${fs.settlementNote}`);
  }
  return lines.join('\n');
}

// ============================================================================
// 6. TROOP 377F POST-OUTING GEAR RETURN, TENT DRYING & REPAIR TRIAGE
// ============================================================================

export interface GearReturnAuditEvaluation {
  totalTrackedItems: number;
  checkedOutItemsCount: number;
  needsRepairBinsCount: number;
  wetTentsDryingCount: number;
  stoveOrLanternRepairCount: number;
  allCampReady: boolean;
  compactGearBadge: string;
}

export function evaluateTroop377PostOutingGearAudit(
  state: FieldhouseState
): GearReturnAuditEvaluation {
  const qm = state.quartermasterDuty || DEFAULT_QUARTERMASTER_DUTY;
  const gt = resolveWave5Operations(state).postOutingGearTriage;

  const totalTrackedItems = qm.gearItems.length;
  const checkedOutItemsCount = qm.gearItems.filter((g) => g.status === 'Checked Out').length;
  const needsRepairBinsCount = qm.gearItems.filter(
    (g) => g.status === 'Needs Repair / Wet'
  ).length;

  const openActionTotal =
    checkedOutItemsCount +
    needsRepairBinsCount +
    gt.wetTentsDryingCount +
    gt.stoveOrLanternRepairCount;

  const allCampReady = openActionTotal === 0 && (totalTrackedItems > 0 || gt.allBinsReturnedVerified);

  return {
    totalTrackedItems,
    checkedOutItemsCount,
    needsRepairBinsCount,
    wetTentsDryingCount: gt.wetTentsDryingCount,
    stoveOrLanternRepairCount: gt.stoveOrLanternRepairCount,
    allCampReady,
    compactGearBadge: allCampReady
      ? 'Quartermaster Ready ✓'
      : `${openActionTotal} Item(s) Need Return/Drying`,
  };
}

export function buildTroop377PostOutingQmReportText(state: FieldhouseState): string {
  const audit = evaluateTroop377PostOutingGearAudit(state);
  const gt = resolveWave5Operations(state).postOutingGearTriage;
  const qm = state.quartermasterDuty || DEFAULT_QUARTERMASTER_DUTY;
  const attentionItems = qm.gearItems.filter(
    (g) => g.status === 'Checked Out' || g.status === 'Needs Repair / Wet'
  );

  const lines: string[] = [
    `TROOP 377F POST-OUTING QUARTERMASTER & TENT-DRYING TRIAGE`,
    `Status: ${audit.compactGearBadge}${
      gt.assignedQmPatrolNote ? ` • Duty Patrol: ${gt.assignedQmPatrolNote}` : ''
    }`,
    `• Wet Tents Out for Hang-Drying: ${audit.wetTentsDryingCount}`,
    `• Stoves / Lanterns Queued for Repair: ${audit.stoveOrLanternRepairCount}`,
    `• Gear Bins Still Checked Out: ${audit.checkedOutItemsCount} | Marked Needs Repair: ${audit.needsRepairBinsCount}`,
  ];

  if (attentionItems.length > 0) {
    lines.push('', 'BINS NEEDING QUARTERMASTER FOLLOW-UP:');
    for (const item of attentionItems) {
      lines.push(
        `• ${item.label} (${item.category}) — ${item.status}${
          item.assignedPatrol ? ` [${item.assignedPatrol}]` : ''
        }`
      );
    }
  }

  if (gt.consumablesRestockNote) {
    lines.push('', `Consumables / Restock List: ${gt.consumablesRestockNote}`);
  }
  return lines.join('\n');
}

// ============================================================================
// 7. 2027 CUB SCOUT & SCOUTS BSA OVERNIGHT CAMPING & ACTIVITY MATRIX
// ============================================================================

export type Camping2027MatrixTopicId =
  | 'cub-pack-overnight-baloo'
  | 'webelos-aol-troop-campout'
  | 'short-term-camp-5yr-admin'
  | 'daytime-vs-overnight-female-leader'
  | 'escooter-ebike-prohibition';

export interface Camping2027MatrixRuling {
  id: Camping2027MatrixTopicId;
  shortTitle: string;
  programScope: string;
  verdictBadge: string;
  rulingSummary: string;
  citation: string;
  leaderShareText: string;
}

export const CAMPING_2027_MATRIX_RULINGS: readonly Camping2027MatrixRuling[] = [
  {
    id: 'cub-pack-overnight-baloo',
    shortTitle: 'Cub Pack Overnight & BALOO',
    programScope: 'Cub Scouts (Packs 307F, 333F, 358B, 585F)',
    verdictBadge: 'BALOO + APPROVED SITE REQUIRED',
    rulingSummary:
      'Pack-organized overnight campouts require at least one BALOO-trained registered adult leader on-site throughout the event and must be held at a council-approved location. In Cub Scouting, youth may tent with a parent/legal guardian, or with same-gender youth within a 2-year age gap.',
    citation: 'Early 2027 Guide to Safe Scouting — Camping & Cub Scout Overnight Standards',
    leaderShareText:
      '2027 GTSS Cub Overnight Rule: Pack overnighters require 1+ BALOO-trained registered adult present on-site, two-deep 21+ registered leadership (MBC-only does not count), and a council-approved site. Parents/guardians may tent with their own Cub Scout.',
  },
  {
    id: 'webelos-aol-troop-campout',
    shortTitle: 'AOL Den & Scouts BSA Joint Visits',
    programScope: 'Arrow of Light -> Scouts BSA Bridging',
    verdictBadge: 'SEPARATE PROGRAM & TENTING STANDARDS',
    rulingSummary:
      'Arrow of Light dens may visit a Scouts BSA troop campout or Klondike/Scout Quest activity to prepare for bridging, with BALOO-trained Cub leadership and parent/guardian supervision per Cub Scout rules. In Scouts BSA troop camping, ALL adults (including parents) tent separately from youth.',
    citation: 'Early 2027 Guide to Safe Scouting — Cub Scout / Scouts BSA Camping & Tenting',
    leaderShareText:
      '2027 GTSS AOL/Troop Bridging Rule: AOL Scouts visiting a Troop outing follow Cub Scout BALOO/parent supervision rules, while bridged Scouts BSA youth follow strict Scouts BSA separate adult tenting (even from parents) and 2-year same-gender youth tenting.',
  },
  {
    id: 'short-term-camp-5yr-admin',
    shortTitle: 'Short-Term Camp Admin (5-Yr Cert)',
    programScope: 'District Events (Klondike / Camporees)',
    verdictBadge: '5-YEAR CERTIFICATE STARTING JAN 2027',
    rulingSummary:
      'District or council overnight short-term camps (1–3 nights, such as overnight Klondike Derbies or Spring Camporees) require a certified Short-Term Camp Administrator. Starting January 2027, National Camping School Short-Term Camp Administrator recertification moves to a 5-year certificate.',
    citation: 'Early 2027 Guide to Safe Scouting — Short-Term Camp Standards (Jan 2027)',
    leaderShareText:
      '2027 GTSS District Event Rule: District/council overnight short-term camps require a certified Short-Term Camp Administrator; starting January 2027, STCA certification carries a 5-year validity window.',
  },
  {
    id: 'daytime-vs-overnight-female-leader',
    shortTitle: 'Female 21+ Leader: Day vs. Overnight',
    programScope: 'All Family Packs & Troops',
    verdictBadge: 'REQUIRED FOR OVERNIGHT FEMALE YOUTH',
    rulingSummary:
      'Two-deep leadership (two registered leaders 21+ with current YPT; MBC-only excluded) applies to every Scouting activity as a whole. Under the Early 2027 GTSS update, the registered female 21+ leader requirement applies specifically to OVERNIGHT activities involving female youth rather than daytime-only activities.',
    citation: 'Early 2027 Guide to Safe Scouting — Leadership Requirements',
    leaderShareText:
      'Early 2027 GTSS Update: Two registered 21+ leaders are required for all activities, while the mandatory registered female 21+ leader requirement now applies specifically to OVERNIGHT activities with female youth (not daytime-only events).',
  },
  {
    id: 'escooter-ebike-prohibition',
    shortTitle: 'E-Scooters & E-Bikes Prohibited',
    programScope: 'All Scouting America Programs',
    verdictBadge: 'PROHIBITED ACTIVITY',
    rulingSummary:
      'Electric scooters (e-scooters) are explicitly prohibited in Scouting America activities under the Early 2027 GTSS prohibited-activities list, alongside the existing e-bike prohibition.',
    citation: 'Early 2027 Guide to Safe Scouting — Prohibited Activities',
    leaderShareText:
      'Early 2027 GTSS Prohibited Activities Update: Both e-scooters and e-bikes are prohibited at Scouting America unit, district, and camp activities.',
  },
] as const;

export function getCamping2027MatrixRuling(
  topicId: Camping2027MatrixTopicId
): Camping2027MatrixRuling {
  return (
    CAMPING_2027_MATRIX_RULINGS.find((r) => r.id === topicId) ||
    CAMPING_2027_MATRIX_RULINGS[0]
  );
}
