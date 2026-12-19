import {
  FieldhouseState,
  FieldSafetyState,
  FrontierUnit,
  PolicyReferenceCard,
  QuartermasterDutyState,
  ScouterProfileOverride,
  StationJudgeState,
} from '../types';
import { USER_PROFILE } from '../seedData';

export const DEFAULT_STATION_JUDGE: StationJudgeState = {
  activeStationName: 'Frontier Klondike Station #3 — Hypothermia & Splint Rescue',
  timerMinutesDefault: 12,
  entries: [
    {
      id: 'st-358-wolf',
      unitAndPatrolName: 'Troop 358 • Timberwolf Patrol',
      patrolMethodScore: 23,
      technicalSkillScore: 22,
      scoutSpiritScore: 25,
      safetyGearScore: 24,
      judgeNote: 'Patrol Leader delegated scene safety & tarp shelter cleanly.',
    },
    {
      id: 'st-377-raven',
      unitAndPatrolName: 'Troop 377 • Raven Patrol',
      patrolMethodScore: 24,
      technicalSkillScore: 23,
      scoutSpiritScore: 24,
      safetyGearScore: 24,
      judgeNote: 'Strong buddy checks, SAM splint padding, and warm drink prep.',
    },
    {
      id: 'st-585-hawk',
      unitAndPatrolName: 'Troop 585 • Pine Hawk Patrol',
      patrolMethodScore: 21,
      technicalSkillScore: 22,
      scoutSpiritScore: 24,
      safetyGearScore: 22,
      judgeNote: 'Great Scout Spirit and clear communication under clock pressure.',
    },
  ],
};

export const DEFAULT_FIELD_SAFETY: FieldSafetyState = {
  lastThunderEpochMs: null,
  safeSupervision: true,
  safeAssessment: true,
  safeFitnessSkill: true,
  safeEquipmentEnv: true,
  hazardousWeatherCurrent: true,
  nearestMedicalFacility: 'Lehigh Valley Hospital–Schuylkill (Pottsville, PA — near HMSR)',
  councilEmergencyContact: 'Hawk Mountain Council Campmaster / Council Service Center (610-926-3406)',
  annualCampoutNights: 18,
  annualServiceHours: 142,
  lastGoodTurnProject: 'Frontier Community Food Pantry & Trail Conservation Day',
};

export const DEFAULT_QUARTERMASTER_DUTY: QuartermasterDutyState = {
  patrolNames: ['Raven Patrol', 'Timberwolf Patrol', 'Hawk Patrol', 'Cobra Patrol'],
  rotationOffset: 0,
  gearItems: [
    {
      id: 'qm-tents',
      label: 'Troop Tents #1–#8 (Canvas, Rainflies, Stakes & Poles)',
      category: 'Shelter',
      status: 'Packed Ready',
    },
    {
      id: 'qm-chuck',
      label: 'Patrol Chuckboxes & 3-Tub Hot Wash Station',
      category: 'Commissary',
      status: 'Packed Ready',
    },
    {
      id: 'qm-stoves',
      label: '2-Burner Propane Stoves, Hoses & Fuel Cylinders',
      category: 'Cooking',
      status: 'Packed Ready',
    },
    {
      id: 'qm-med',
      label: 'Troop First-Aid Kit, SAM Splint & AHMR Binder Lockbox',
      category: 'Safety',
      status: 'Packed Ready',
    },
    {
      id: 'qm-water',
      label: '5-Gal Igloo Water Coolers, Dining Flies & Bear Ropes',
      category: 'Campcraft',
      status: 'Packed Ready',
    },
  ],
};

export function resolveActiveProfile(
  input?: FieldhouseState | ScouterProfileOverride | null
): ScouterProfileOverride {
  const fallback: ScouterProfileOverride = {
    name: USER_PROFILE.name,
    bsaId: USER_PROFILE.bsaId,
    district: USER_PROFILE.district,
    council: USER_PROFILE.council,
  };
  if (!input) return fallback;
  if ('units' in input) {
    return input.profileOverride || fallback;
  }
  return input;
}

export function buildDetailedUnitAssessmentText(
  unit: FrontierUnit,
  annualContacts: number,
  profile: ScouterProfileOverride
): string {
  const avg = (
    (unit.health.membership +
      unit.health.leadership +
      unit.health.program +
      unit.health.advancement +
      unit.health.renewalReadiness) /
    5
  ).toFixed(1);

  const corLabel = unit.corName?.trim() || 'Chartered Organization Representative (Verify name)';
  const corDate = unit.lastCorCheckIn?.trim() || 'Due this quarter';
  const fac = unit.facilityStatus || 'Strong';
  const cal = unit.calendarShared !== false ? 'Shared with families' : 'Drafting with committee';
  const bud = unit.budgetPlanReady !== false ? 'Ready' : 'In committee review';

  return [
    `MY.SCOUTING DETAILED UNIT ASSESSMENT & 30/60/90-DAY COLLABORATIVE PLAN`,
    `Unit: ${unit.name} (${unit.charteredOrg})`,
    `Unit Commissioner: ${profile.name} (BSA ID: ${profile.bsaId}) — ${profile.district}, ${profile.council}`,
    `Assessment Date: ${new Date().toISOString().slice(0, 10)} | Annual Logged Contacts: ${annualContacts}/${unit.annualTargetContacts}+`,
    `------------------------------------------------------------------`,
    `1. COLLABORATIVE UNIT HEALTH SCORECARD (Avg ${avg}/5.0):`,
    `   • Membership & Retention: ${unit.health.membership}/5`,
    `   • Volunteer Leadership & Two-Deep Depth: ${unit.health.leadership}/5`,
    `   • Hands-On Outdoor & Meeting Program: ${unit.health.program}/5`,
    `   • Youth Advancement & Recognition Pace: ${unit.health.advancement}/5`,
    `   • Active Registration & Renewal Readiness: ${unit.health.renewalReadiness}/5`,
    ``,
    `2. CHARTER PARTNER & GOVERNANCE RELATIONSHIP:`,
    `   • COR / Partner Contact: ${corLabel} (Last Check-In: ${corDate})`,
    `   • Meeting Facility Relationship: ${fac} (${unit.meetingLocation})`,
    `   • Annual Program Calendar: ${cal} | Unit Budget Plan: ${bud}`,
    ``,
    `3. COLLABORATIVE 30 / 60 / 90-DAY UNIT SERVICE PLAN:`,
    `   • 30-Day Focus: Confirm 100% active youth & adult registrations (post-Dec 31 grace sunset) and current SAFEguarding/YPT.`,
    `   • 60-Day Focus: ${
      unit.unitType === 'Pack'
        ? 'Support Arrow of Light den troop visit / crossover coordination and spring Bring-a-Buddy night.'
        : 'Support youth-led PLC outing prep (Klondike / HMSR) and Jan 1, 2027 GTA 7.0.4.3 rank/MB transition clarity.'
    }`,
    `   • 90-Day Focus: Touch base with Charter Partner (${corLabel}) to celebrate unit service impact and recruit 1–2 parent committee helpers.`,
  ].join('\n');
}

export function buildSanitizedStarterTemplate(state: FieldhouseState): FieldhouseState {
  const nowIso = new Date().toISOString();
  return {
    ...state,
    profileOverride: {
      name: 'Frontier Scouter (Edit Profile in Settings)',
      bsaId: '00000000',
      district: 'Frontier District',
      council: 'Hawk Mountain Council',
    },
    units: state.units.map((u, idx) => ({
      ...u,
      name: u.unitType === 'Pack' ? `Pack 10${idx + 1}` : `Troop 10${idx + 1}`,
      number: `10${idx + 1}`,
      charteredOrg: 'Charter Partner Organization (Editable)',
      meetingAddress: '',
      corName: '',
      lastCorCheckIn: '',
      confidentialCoachingNote: 'Add collaborative coaching goals after your next unit visit.',
      leaders: [
        {
          id: `tpl-ldr-${idx}-1`,
          role: u.unitType === 'Pack' ? 'Cubmaster' : 'Scoutmaster',
          name: 'Unit Leader (Tap Roster to edit)',
          contactNote: '',
        },
        {
          id: `tpl-ldr-${idx}-2`,
          role: 'Committee Chair',
          name: 'Committee Chair (Tap Roster to edit)',
          contactNote: '',
        },
      ],
    })),
    contacts: [],
    droppedYouthOutreach: {
      activePaidRenewalNeedsSync: 0,
      confirmedSteppingBackOrMoved: 0,
      bouncedEmailsForPhoneText: 0,
      awaitingReply: 0,
      lastUpdated: nowIso.slice(0, 10),
      initialsAndUnitNotes: 'Aggregate outreach rollup only — strictly zero youth PII.',
    },
    roundtable: {
      ...state.roundtable,
      commissionerPrivateNotes: '',
    },
    updatedAt: nowIso,
  };
}

export interface PolicyRedlineComparison {
  before2027: string;
  starting2027: string;
}

export function getPolicyRedlineComparison(card: PolicyReferenceCard): PolicyRedlineComparison {
  const t = `${card.id} ${card.title}`.toLowerCase();
  if (t.includes('female') || t.includes('two-deep')) {
    return {
      before2027:
        'Female adult 21+ leader required on ALL activities with female youth (including daytime-only hikes); ambiguity around MBC Code 42 counting for two-deep.',
      starting2027:
        'Registered female 21+ leader required specifically on OVERNIGHT activities with female youth. Two-deep 21+ applies to the activity as a whole; MBC-only (Code 42) never counts.',
    };
  }
  if (t.includes('scooter') || t.includes('prohibited')) {
    return {
      before2027: 'E-bikes prohibited in Scouting activities; motorized e-scooters frequently asked about at campouts.',
      starting2027:
        'Motorized e-scooters are explicitly added to the GTSS Prohibited Activities list alongside e-bikes.',
    };
  }
  if (t.includes('tent') || t.includes('transport') || t.includes('truddy')) {
    return {
      before2027:
        'Frequent parent confusion over tenting with own child in Scouts BSA vs. Cub Scouts or driving single non-family Scouts.',
      starting2027:
        'In Scouts BSA, ALL adults (including parents) tent separately from youth. Youth tent same-gender within 2-yr age gap; no 1-on-1 in vehicles; mixed-gender "truddy" of 3 permitted.',
    };
  }
  if (t.includes('short-term') || t.includes('stca')) {
    return {
      before2027: 'Short-Term Camp Administrator (STCA) certification required more frequent renewal cycles.',
      starting2027:
        'Starting Jan 2027, STCA recertification moves to a 5-year certificate validity window.',
    };
  }
  if (t.includes('grandfather') || t.includes('7.0.4.3') || t.includes('advancement')) {
    return {
      before2027:
        'Confusion at Jan 1 requirement updates over whether underway Scouts must restart badges or ranks.',
      starting2027:
        'Under GTA 4.0.0.1 & 7.0.4.3, Scouts already underway before Jan 1, 2027 may finish that current rank or badge under prior rules; new starts on/after Jan 1 use 2027 rules.',
    };
  }
  return {
    before2027:
      'Legacy 60-day post-expiration membership grace periods and staggered charter renewal confusion.',
    starting2027:
      'Grace periods ended Dec 31, 2026 — active unexpired registration required Jan 1, 2027, transitioning toward common February 2028 unit renewal cycle.',
  };
}

function wrapCanvasLines(
  ctx: CanvasRenderingContext2D,
  text: string,
  maxWidth: number
): string[] {
  const words = text.split(/\s+/);
  const lines: string[] = [];
  let current = '';
  for (const w of words) {
    const test = current ? `${current} ${w}` : w;
    if (ctx.measureText(test).width > maxWidth && current) {
      lines.push(current);
      current = w;
    } else {
      current = test;
    }
  }
  if (current) lines.push(current);
  return lines;
}

export async function generateAndShareRumorBusterPng(
  card: PolicyReferenceCard,
  onToast: (msg: string) => void
) {
  const redline = getPolicyRedlineComparison(card);
  const canvas = document.createElement('canvas');
  canvas.width = 1080;
  canvas.height = 1080;
  const ctx = canvas.getContext('2d');
  if (!ctx) return;

  // Deep Pine Slate gradient background
  const grad = ctx.createLinearGradient(0, 0, 1080, 1080);
  grad.addColorStop(0, '#0b1b14');
  grad.addColorStop(1, '#162c22');
  ctx.fillStyle = grad;
  ctx.fillRect(0, 0, 1080, 1080);

  // Warm Gold top bar
  ctx.fillStyle = '#f3be58';
  ctx.fillRect(0, 0, 1080, 18);

  // Header Badge
  ctx.fillStyle = 'rgba(243, 190, 88, 0.16)';
  ctx.beginPath();
  ctx.roundRect(64, 60, 520, 52, 26);
  ctx.fill();

  ctx.fillStyle = '#f3be58';
  ctx.font = '800 22px system-ui, -apple-system, sans-serif';
  ctx.fillText(`2027 SCOUTING POLICY REDLINE • ${card.effectiveBadge.toUpperCase()}`, 88, 94);

  // Title
  ctx.fillStyle = '#ffffff';
  ctx.font = '800 44px system-ui, -apple-system, sans-serif';
  const titleLines = wrapCanvasLines(ctx, card.title, 952);
  let y = 168;
  for (const line of titleLines.slice(0, 2)) {
    ctx.fillText(line, 64, y);
    y += 54;
  }

  // BEFORE 2027 Box
  y += 14;
  ctx.fillStyle = 'rgba(239, 68, 68, 0.14)';
  ctx.beginPath();
  ctx.roundRect(64, y, 952, 220, 28);
  ctx.fill();

  ctx.fillStyle = '#fca5a5';
  ctx.font = '800 22px system-ui, -apple-system, sans-serif';
  ctx.fillText('PRIOR RULE / COMMON RUMOR:', 96, y + 46);

  ctx.fillStyle = '#e5efe9';
  ctx.font = '600 27px system-ui, -apple-system, sans-serif';
  let by = y + 92;
  for (const line of wrapCanvasLines(ctx, redline.before2027, 888).slice(0, 3)) {
    ctx.fillText(line, 96, by);
    by += 38;
  }

  // STARTING 2027 Box
  y += 248;
  ctx.fillStyle = 'rgba(34, 197, 94, 0.16)';
  ctx.beginPath();
  ctx.roundRect(64, y, 952, 275, 28);
  ctx.fill();

  ctx.fillStyle = '#86efac';
  ctx.font = '800 22px system-ui, -apple-system, sans-serif';
  ctx.fillText('OFFICIAL 2027 SCOUTING AMERICA RULE:', 96, y + 46);

  ctx.fillStyle = '#ffffff';
  ctx.font = '700 28px system-ui, -apple-system, sans-serif';
  let ay = y + 92;
  for (const line of wrapCanvasLines(ctx, redline.starting2027, 888).slice(0, 4)) {
    ctx.fillText(line, 96, ay);
    ay += 40;
  }

  // Citation & Footer
  ctx.fillStyle = '#9fd4b6';
  ctx.font = '700 23px ui-monospace, monospace';
  const citeLines = wrapCanvasLines(ctx, `Official Citation: ${card.citation}`, 952);
  let cy = 945;
  for (const cl of citeLines.slice(0, 2)) {
    ctx.fillText(cl, 64, cy);
    cy += 32;
  }

  ctx.fillStyle = 'rgba(255,255,255,0.55)';
  ctx.font = '600 20px system-ui, -apple-system, sans-serif';
  ctx.fillText('Frontier Fieldhouse • Frontier District, Hawk Mountain Council', 64, 1032);

  canvas.toBlob(async (blob) => {
    if (!blob) return;
    const filename = `2027-rule-${card.id}.png`;
    const file = new File([blob], filename, { type: 'image/png' });
    const nav = navigator as Navigator & { canShare?: (data?: ShareData) => boolean };
    if (nav.share && nav.canShare && nav.canShare({ files: [file] })) {
      try {
        await nav.share({
          title: card.title,
          text: `${card.title} (${card.citation})`,
          files: [file],
        });
        return;
      } catch {
        // user cancelled share, fall back to download
      }
    }
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
    onToast('Saved branded 2027 Rumor-Buster PNG card!');
  }, 'image/png');
}
