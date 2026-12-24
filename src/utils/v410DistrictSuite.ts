import {
  AwardNominationTrack,
  DistrictActivityCard,
  DistrictOpsV410State,
  FieldhouseState,
  FrontierUnitModelTag,
  FrontierUnitProgram,
  RtPresenterPipelineSlot,
  Troop377FeederPackCount,
  VolunteerRecognitionSpotEntry,
} from '../types';

export interface FrontierMasterUnitEntry {
  unitCode: string; // Canonical ID e.g. "P-307F", "T-377F", "T-0022"
  program: FrontierUnitProgram; // "Pack" | "Troop"
  designation: string; // Exact Frontier code e.g. "307F", "377F", "0022"
  displayLabel: string; // e.g. "Pack 307F", "Troop 377F", "Troop / Crew 0022"
  modelTag: FrontierUnitModelTag;
  isChadsAssignedSix: boolean;
  isTroop377Home: boolean;
  linkedPortfolioUnitId?: string; // e.g. "pack-307"
  defaultAssignedUc: string;
  defaultCorridor: string;
}

function inferModelTag(designation: string): FrontierUnitModelTag {
  if (designation === '0022') return 'Crew / 0022';
  const upper = designation.toUpperCase();
  if (upper.endsWith('G')) return 'Girls (G)';
  if (upper.endsWith('B')) return 'Boys (B)';
  return 'Family (F)';
}

const PACK_DESIGNATIONS = [
  '101F',
  '103F',
  '180F',
  '307F',
  '333F',
  '358B',
  '503F',
  '508F',
  '510F',
  '523F',
  '529B',
  '543F',
  '569F',
  '575F',
  '585F',
  '586F',
  '595F',
  '597F',
] as const;

const TROOP_DESIGNATIONS = [
  '101B',
  '101G',
  '103B',
  '104B',
  '183B',
  '307F',
  '315F',
  '319B',
  '358B',
  '377F',
  '503F',
  '503G',
  '505B',
  '508F',
  '510B',
  '523F',
  '529B',
  '543B',
  '543G',
  '569B',
  '575B',
  '585F',
  '586B',
  '595B',
  '597F',
  '0022',
] as const;

const DEFAULT_UC_BY_CODE: Record<string, string> = {
  'P-101F': 'Alyssa Barnette-Geist',
  'P-180F': 'Liz Witters',
  'P-307F': 'Chad Geist',
  'P-333F': 'Chad Geist',
  'P-358B': 'Chad Geist',
  'T-358B': 'Chad Geist',
  'P-503F': 'Alyssa Barnette-Geist',
  'P-508F': 'Bob Witmyer',
  'P-529B': 'Andy Rimby',
  'T-529B': 'Andy Rimby',
  'T-569B': 'Bob Witmyer',
  'P-575F': 'Andy Rimby',
  'P-585F': 'Chad Geist',
  'T-585F': 'Chad Geist',
  'P-595F': 'Dave Krauss',
  'P-597F': 'Bob Witmyer',
};

const PORTFOLIO_LINK_BY_CODE: Record<string, string> = {
  'P-307F': 'pack-307',
  'P-333F': 'pack-333',
  'P-358B': 'pack-358',
  'T-358B': 'troop-358',
  'P-585F': 'pack-585',
  'T-585F': 'troop-585',
};

const DEFAULT_CORRIDOR_BY_NUMBER_PREFIX: Record<string, string> = {
  '529': 'Gibraltar / Birdsboro Corridor',
  '377': 'Frontier District • Troop 377F Home',
  '307': 'Frontier District • 307 Charter Pair',
  '333': 'Frontier District • Pack 333F Corridor',
  '358': 'Frontier District • 358 Charter Pair',
  '585': 'Frontier District • 585 Charter Pair',
  '002': 'Frontier District • Older-Youth / Crew 0022',
};

function resolveDefaultCorridor(designation: string): string {
  const prefix = designation.slice(0, 3);
  return DEFAULT_CORRIDOR_BY_NUMBER_PREFIX[prefix] || 'Frontier District (District 05)';
}

export const FRONTIER_DISTRICT_44_UNITS: FrontierMasterUnitEntry[] = [
  ...PACK_DESIGNATIONS.map((d): FrontierMasterUnitEntry => {
    const unitCode = `P-${d}`;
    return {
      unitCode,
      program: 'Pack',
      designation: d,
      displayLabel: `Pack ${d}`,
      modelTag: inferModelTag(d),
      isChadsAssignedSix: Boolean(PORTFOLIO_LINK_BY_CODE[unitCode]),
      isTroop377Home: false,
      linkedPortfolioUnitId: PORTFOLIO_LINK_BY_CODE[unitCode],
      defaultAssignedUc: DEFAULT_UC_BY_CODE[unitCode] || 'Unassigned / Open',
      defaultCorridor: resolveDefaultCorridor(d),
    };
  }),
  ...TROOP_DESIGNATIONS.map((d): FrontierMasterUnitEntry => {
    const unitCode = `T-${d}`;
    return {
      unitCode,
      program: 'Troop',
      designation: d,
      displayLabel: d === '0022' ? 'Troop / Crew 0022' : `Troop ${d}`,
      modelTag: inferModelTag(d),
      isChadsAssignedSix: Boolean(PORTFOLIO_LINK_BY_CODE[unitCode]),
      isTroop377Home: d === '377F',
      linkedPortfolioUnitId: PORTFOLIO_LINK_BY_CODE[unitCode],
      defaultAssignedUc: DEFAULT_UC_BY_CODE[unitCode] || 'Unassigned / Open',
      defaultCorridor: resolveDefaultCorridor(d),
    };
  }),
];

export const FRONTIER_COMMISSIONER_ROSTER = [
  'Chad Geist',
  'Andy Rimby',
  'Alyssa Barnette-Geist',
  'Bob Witmyer',
  'Dave Krauss',
  'Liz Witters',
  'Unassigned / Open',
] as const;

export const HYBRID_RT_STREAM_CHECKLIST = [
  {
    id: 'hyb-wifi',
    label: 'Christ Lutheran Oley Wi-Fi & upload speed verified',
  },
  {
    id: 'hyb-mic',
    label: 'Council wireless / lapel microphone audio levels checked',
  },
  {
    id: 'hyb-frame',
    label: 'Tripod framed on podium, US/Scout flags & Unit Spotlight speaker mark',
  },
  {
    id: 'hyb-chat',
    label: 'Facebook Live remote comment/question spotter assigned',
  },
  {
    id: 'hyb-nametags',
    label: 'Temporary paper nametags & QR sign-in tent card staged at door',
  },
] as const;

export const TROOP_377_ORIENTATION_ITEMS = [
  {
    id: 'ori-welcome',
    label: 'Share "Welcome to Troop 377F" Family Pocket Guide (zero-login HTML)',
  },
  {
    id: 'ori-handbook',
    label: 'Scouts BSA Handbook, neckerchief & patrol buddy welcome assigned',
  },
  {
    id: 'ori-hmsr-jan31',
    label: 'Brief Jan 31 HMSR Early-Bird Deposit ($550 early-bird / $20 hold) & Campership info',
  },
  {
    id: 'ori-ahmr',
    label: 'Explain AHMR Parts A & B (all outings) + Part C physical (HMSR Summer Camp)',
  },
  {
    id: 'ori-shakedown',
    label: 'Invite crossover Scouts & parents to first spring shakedown campout & YPT overview',
  },
] as const;

export const DEFAULT_RT_PRESENTER_PIPELINE: RtPresenterPipelineSlot[] = [
  {
    id: 'rtp-jan',
    monthLabel: 'Jan 2027',
    topicTitle: '2027 GTSS & GTA Grandfathering + Klondike Sled Prep',
    presenterName: 'Guest Speaker & Activities Staff',
    rtStaffLead: 'Andy Rimby & Chad Geist',
    status: 'Confirmed',
  },
  {
    id: 'rtp-feb',
    monthLabel: 'Feb 2027',
    topicTitle: 'Blue & Gold / AOL-to-Troop Bridging & HMSR Early-Bird Push',
    presenterName: 'February Guest Presenter',
    rtStaffLead: 'Andy Rimby',
    status: 'Confirmed',
  },
  {
    id: 'rtp-mar',
    monthLabel: 'Mar 2027',
    topicTitle: 'Scout Quest ("Merit Badges to Careers") & Spring BALOO / IOLS Prep',
    presenterName: 'Al Tomaselli & Andrew Heizmann',
    rtStaffLead: 'Chad Geist',
    status: 'Invited',
  },
  {
    id: 'rtp-apr',
    monthLabel: 'Apr 2027',
    topicTitle: 'Daniel Boone Day Camp, HMSR Medical Part C & Spring Recruiting',
    presenterName: 'Randy Harders & Abby Wertman',
    rtStaffLead: 'RT Staff Quarterly Team',
    status: 'Needs Lead',
  },
];

export const DEFAULT_TROOP_377_FEEDER_COUNTS: Troop377FeederPackCount[] = [
  { packCode: 'P-333F', expectedAolCount: 0, visitCompleted: false },
  { packCode: 'P-307F', expectedAolCount: 0, visitCompleted: false },
  { packCode: 'P-508F', expectedAolCount: 0, visitCompleted: false },
  { packCode: 'P-358B', expectedAolCount: 0, visitCompleted: false },
];

export function resolveDistrictOpsV410(raw?: DistrictOpsV410State | null): DistrictOpsV410State {
  return {
    unitMetaOverrides: raw?.unitMetaOverrides || {},
    rtPresentUnitCodes: Array.isArray(raw?.rtPresentUnitCodes) ? raw!.rtPresentUnitCodes : [],
    rtAttendanceHistoryByMonth: raw?.rtAttendanceHistoryByMonth || {},
    selectedMatchUnitCodes: Array.isArray(raw?.selectedMatchUnitCodes)
      ? raw!.selectedMatchUnitCodes.slice(0, 3)
      : ['T-377F', 'T-307F', 'T-529B'],
    hybridStreamChecks: raw?.hybridStreamChecks || {},
    spotlightUnitCode: raw?.spotlightUnitCode || 'P-333F',
    spotlightWinNote: raw?.spotlightWinNote || '',
    rtPresenterPipeline:
      Array.isArray(raw?.rtPresenterPipeline) && raw!.rtPresenterPipeline.length > 0
        ? raw!.rtPresenterPipeline
        : DEFAULT_RT_PRESENTER_PIPELINE,
    volunteerRecognitionLog: Array.isArray(raw?.volunteerRecognitionLog)
      ? raw!.volunteerRecognitionLog
      : [],
    scoutQuestStationHostCodes: Array.isArray(raw?.scoutQuestStationHostCodes)
      ? raw!.scoutQuestStationHostCodes
      : [],
    scoutQuestAolPackCodes: Array.isArray(raw?.scoutQuestAolPackCodes)
      ? raw!.scoutQuestAolPackCodes
      : [],
    troop377CrossoverFeederCounts:
      Array.isArray(raw?.troop377CrossoverFeederCounts) &&
      raw!.troop377CrossoverFeederCounts.length > 0
        ? raw!.troop377CrossoverFeederCounts
        : DEFAULT_TROOP_377_FEEDER_COUNTS,
    troop377Jan31EarlyBirdCount: Math.max(0, Number(raw?.troop377Jan31EarlyBirdCount) || 0),
    troop377OrientationChecks: raw?.troop377OrientationChecks || {},
  };
}

export interface ResolvedFrontierMasterUnit extends FrontierMasterUnitEntry {
  assignedUc: string;
  corridorNote: string;
  meetingNightNote: string;
}

export function getResolvedFrontier44Units(
  state: FieldhouseState
): ResolvedFrontierMasterUnit[] {
  const v410 = resolveDistrictOpsV410(state.districtOpsV410);
  const portfolioById = new Map(state.units.map((u) => [u.id, u]));

  return FRONTIER_DISTRICT_44_UNITS.map((entry) => {
    const ov = v410.unitMetaOverrides[entry.unitCode] || {};
    const linked = entry.linkedPortfolioUnitId
      ? portfolioById.get(entry.linkedPortfolioUnitId)
      : undefined;

    return {
      ...entry,
      assignedUc: (ov.assignedUc || entry.defaultAssignedUc).trim() || 'Unassigned / Open',
      corridorNote:
        (ov.corridorNote || linked?.meetingLocation || entry.defaultCorridor).trim() ||
        entry.defaultCorridor,
      meetingNightNote:
        (ov.meetingNightNote || linked?.meetingNight || '').trim() || 'Set meeting night',
    };
  });
}

export interface FrontierRollCallMetrics {
  totalUnits: number; // 44
  totalPacks: number; // 18
  totalTroops: number; // 26 (25 Troops + 0022)
  presentCount: number;
  presentPacksCount: number;
  presentTroopsCount: number;
  representationPct: number;
  packsPct: number;
  troopsPct: number;
  recordedMonthsSorted: string[];
  missingThreePlusMonthsCodes: string[];
}

export function computeFrontierRollCallMetrics(
  v410: DistrictOpsV410State
): FrontierRollCallMetrics {
  const presentSet = new Set(v410.rtPresentUnitCodes);
  const packs = FRONTIER_DISTRICT_44_UNITS.filter((u) => u.program === 'Pack');
  const troops = FRONTIER_DISTRICT_44_UNITS.filter((u) => u.program === 'Troop');

  const presentPacksCount = packs.filter((u) => presentSet.has(u.unitCode)).length;
  const presentTroopsCount = troops.filter((u) => presentSet.has(u.unitCode)).length;
  const presentCount = presentPacksCount + presentTroopsCount;
  const totalUnits = FRONTIER_DISTRICT_44_UNITS.length;

  const recordedMonthsSorted = Object.keys(v410.rtAttendanceHistoryByMonth || {}).sort((a, b) =>
    b.localeCompare(a)
  );
  const recentThree = recordedMonthsSorted.slice(0, 3);
  const missingThreePlusMonthsCodes: string[] = [];

  if (recentThree.length >= 3) {
    const recentUnion = new Set<string>();
    for (const m of recentThree) {
      for (const code of v410.rtAttendanceHistoryByMonth[m] || []) {
        recentUnion.add(code);
      }
    }
    for (const u of FRONTIER_DISTRICT_44_UNITS) {
      if (!recentUnion.has(u.unitCode) && !presentSet.has(u.unitCode)) {
        missingThreePlusMonthsCodes.push(u.unitCode);
      }
    }
  }

  return {
    totalUnits,
    totalPacks: packs.length,
    totalTroops: troops.length,
    presentCount,
    presentPacksCount,
    presentTroopsCount,
    representationPct: Math.round((presentCount / totalUnits) * 100),
    packsPct: Math.round((presentPacksCount / packs.length) * 100),
    troopsPct: Math.round((presentTroopsCount / troops.length) * 100),
    recordedMonthsSorted,
    missingThreePlusMonthsCodes,
  };
}

export function formatFrontierRollCallForAndy(
  state: FieldhouseState,
  monthStamp: string
): string {
  const v410 = resolveDistrictOpsV410(state.districtOpsV410);
  const metrics = computeFrontierRollCallMetrics(v410);
  const presentSet = new Set(v410.rtPresentUnitCodes);
  const packsIn = FRONTIER_DISTRICT_44_UNITS.filter(
    (u) => u.program === 'Pack' && presentSet.has(u.unitCode)
  ).map((u) => u.designation);
  const troopsIn = FRONTIER_DISTRICT_44_UNITS.filter(
    (u) => u.program === 'Troop' && presentSet.has(u.unitCode)
  ).map((u) => u.designation);

  const lines = [
    `FRONTIER DISTRICT (05) ROUNDTABLE ROLL-CALL — ${monthStamp}`,
    `Venue: ${state.roundtable.location}`,
    `Overall Representation: ${metrics.presentCount}/${metrics.totalUnits} units (${metrics.representationPct}%)`,
    `• Packs Present (${metrics.presentPacksCount}/${metrics.totalPacks} • ${metrics.packsPct}%): ${packsIn.length > 0 ? packsIn.join(', ') : 'None checked in yet'}`,
    `• Troops & 0022 Present (${metrics.presentTroopsCount}/${metrics.totalTroops} • ${metrics.troopsPct}%): ${troopsIn.length > 0 ? troopsIn.join(', ') : 'None checked in yet'}`,
  ];

  if (metrics.missingThreePlusMonthsCodes.length > 0) {
    lines.push(
      `• 3+ Month Absence Outreach Queue (${metrics.missingThreePlusMonthsCodes.length}): ${metrics.missingThreePlusMonthsCodes.join(', ')}`
    );
  }
  return lines.join('\n');
}

export function buildAolAndFamilyMatchSheetText(
  resolvedUnits: ResolvedFrontierMasterUnit[],
  selectedCodes: string[],
  familyNeedLabel: string
): string {
  const picks = resolvedUnits.filter((u) => selectedCodes.includes(u.unitCode));
  const lines = [
    `FRONTIER DISTRICT (HAWK MOUNTAIN COUNCIL) — NEARBY UNIT VISIT OPTIONS`,
    `Focus: ${familyNeedLabel || 'AOL Bridging / Family Schedule Fit'}`,
    `Prepared by: Frontier District Commissioner Corps (Zero Youth PII)`,
    '',
  ];

  if (picks.length === 0) {
    lines.push('• Select up to 3 Frontier Packs or Troops above to build a family visit card.');
  } else {
    picks.forEach((u, idx) => {
      lines.push(
        `${idx + 1}. ${u.displayLabel} [${u.modelTag}]`,
        `   Area / Corridor: ${u.corridorNote}`,
        `   Meeting Night: ${u.meetingNightNote}`,
        ''
      );
    });
  }

  lines.push(
    'Tip for Families: Visit 2–3 units on a regular meeting night so your Scout can experience each unit’s culture, outdoor rhythm, and patrol/den energy firsthand!',
    'More Frontier District info: https://hmcscouting.org'
  );
  return lines.join('\n');
}

export function buildHybridFacebookLiveStreamPost(state: FieldhouseState): string {
  const v410 = resolveDistrictOpsV410(state.districtOpsV410);
  const spotlightUnit =
    FRONTIER_DISTRICT_44_UNITS.find((u) => u.unitCode === v410.spotlightUnitCode)
      ?.displayLabel || v410.spotlightUnitCode;

  return [
    `🌲 LIVE TONIGHT (7:00 PM) — FRONTIER DISTRICT ROUNDTABLE`,
    `📍 In-Person: ${state.roundtable.location}`,
    `🎥 Hybrid Stream: Frontier District Facebook Live (drop your unit number in the comments to check in!)`,
    '',
    `Tonight’s Theme: ${state.roundtable.workshopMonthTheme}`,
    `Featured Breakout: ${state.roundtable.workshopBreakoutTopic}`,
    `3-Minute Unit Spotlight: ${spotlightUnit}${v410.spotlightWinNote ? ` — ${v410.spotlightWinNote}` : ''}`,
    '',
    `All 18 Frontier Packs & 26 Frontier Troops/Crew 0022 are welcome — drop questions in chat and our Roundtable team will answer them live!`,
  ].join('\n');
}

export function buildUnitSpotlightPromptText(
  unitDisplayLabel: string,
  nextRtDate: string
): string {
  return [
    `Hi ${unitDisplayLabel} Key 3! We’d love to feature ${unitDisplayLabel} for a quick, zero-pressure 3-Minute Unit Highlight at Frontier District Roundtable (${nextRtDate}, 7:00 PM at Christ Lutheran Church in Oley — or we can read it on your behalf!).`,
    '',
    `Reply with 3 quick bullets whenever you have a minute:`,
    `1. A recent outing, service project, or den/patrol win your Scouts loved`,
    `2. One upcoming event on your unit calendar`,
    `3. One practical tip or traditions idea other Frontier units might enjoy`,
    '',
    `Yours in Scouting,`,
    `Chad Geist • Frontier District Roundtable & Commissioner Team`,
  ].join('\n');
}

export function buildVolunteerNominationPacketText(
  entries: VolunteerRecognitionSpotEntry[]
): string {
  const lines = [
    `FRONTIER DISTRICT VOLUNTEER RECOGNITION & NOMINATION CITATIONS`,
    `Prepared for: Andy Rimby (District Commissioner), Randy Harders (District Chair) & Eric Parks`,
    `Annual District Award Deadline Reminder: November 15 (Frontiersman Award / District Award of Merit / Silver Beaver)`,
    '',
  ];

  if (entries.length === 0) {
    lines.push('No adult volunteer citations logged yet.');
    return lines.join('\n');
  }

  const tracks: AwardNominationTrack[] = [
    'Frontiersman Award',
    'District Award of Merit',
    'Silver Beaver',
    'Thank-You Note',
  ];

  for (const track of tracks) {
    const bucket = entries.filter((e) => e.awardTrack === track);
    if (bucket.length === 0) continue;
    lines.push(`=== ${track.toUpperCase()} (${bucket.length}) ===`);
    for (const item of bucket) {
      lines.push(
        `• [${item.date}] ${item.adultVolunteerName} (${item.unitCode}) — ${item.citationNote}`
      );
    }
    lines.push('');
  }

  return lines.join('\n').trim();
}

export interface CommissionerCoverageGroup {
  commissionerName: string;
  units: ResolvedFrontierMasterUnit[];
}

export function computeCommissionerCoverageGroups(
  resolvedUnits: ResolvedFrontierMasterUnit[]
): CommissionerCoverageGroup[] {
  const byUc = new Map<string, ResolvedFrontierMasterUnit[]>();
  for (const uc of FRONTIER_COMMISSIONER_ROSTER) {
    byUc.set(uc, []);
  }
  for (const u of resolvedUnits) {
    const key = u.assignedUc || 'Unassigned / Open';
    if (!byUc.has(key)) byUc.set(key, []);
    byUc.get(key)!.push(u);
  }

  return Array.from(byUc.entries())
    .filter(([, list]) => list.length > 0)
    .map(([commissionerName, units]) => ({
      commissionerName,
      units,
    }));
}

export function buildQuickUcRelayText(
  unit: ResolvedFrontierMasterUnit,
  observationNote: string,
  senderName: string
): string {
  const recipient =
    unit.assignedUc && unit.assignedUc !== 'Unassigned / Open'
      ? unit.assignedUc
      : 'Andy Rimby (DC — Unit Unassigned)';

  return [
    `QUICK FRONTIER UC RELAY → ${recipient}`,
    `Unit: ${unit.displayLabel} (${unit.modelTag})`,
    `From: ${senderName}`,
    `Field Touchpoint / Note: ${observationNote.trim() || 'Connected briefly at District Roundtable / event — unit doing well and asked for a quick follow-up.'}`,
  ].join('\n');
}

export function createScoutQuestActivityCard(): DistrictActivityCard {
  return {
    id: 'act-frontier-scout-quest-2027',
    title: 'Frontier District Scout Quest Camporee ("Merit Badges to Careers")',
    dateLabel: 'Spring Weekend Camporee • Fleetwood Park',
    stage: 'Planning',
    isFrontier: true,
    volunteerLeads: 'Al Tomaselli (Program VC), Chad Geist, Andy Rimby, Abby Wertman',
    gearBins: 'Station signage totes, patrol scorecards, canopy weights, FRS Ch 1/3/5 radios, water jugs',
    facilityNotes:
      'Fleetwood Park — Friday 6:00 PM check-in through Sunday 12:00 PM closing; Troops encouraged to invite feeder Pack Arrow of Light dens.',
    patrolCount: 0,
    retrospectiveNotes:
      'Career & trade skill hands-on stations hosted by Frontier Troops & Crew 0022; keep scoring rubric simple and defined upfront.',
    checklist: [
      {
        id: 'sq-1',
        label: 'Confirm Fleetwood Park borough permit, campsite zones & fire-ring rules',
        completed: false,
        assignee: 'Al Tomaselli & Abby Wertman',
      },
      {
        id: 'sq-2',
        label: 'Recruit 8–10 career/skill station hosts across Frontier Troops & Crew 0022',
        completed: false,
        assignee: 'Chad Geist',
      },
      {
        id: 'sq-3',
        label: 'Send AOL Den daytime/overnight invitation flyer to all 18 Frontier Packs',
        completed: false,
        assignee: 'Commissioner Corps',
      },
      {
        id: 'sq-4',
        label: 'Verify onsite Health Officer, AHMR Parts A/B check-in workflow & GTSS two-deep coverage',
        completed: false,
        assignee: 'Activities Team',
      },
    ],
  };
}

export type SpringPromoKind = 'scout-quest' | 'iols-baloo' | 'daniel-boone-camp';

export function buildSpringProgramPromoBlurb(
  kind: SpringPromoKind,
  v410: DistrictOpsV410State
): string {
  if (kind === 'scout-quest') {
    const hosts = v410.scoutQuestStationHostCodes.length;
    const packs = v410.scoutQuestAolPackCodes.length;
    return [
      `🏕️ FRONTIER DISTRICT SCOUT QUEST — FLEETWOOD PARK`,
      `Theme: "Merit Badges to Careers"`,
      `All 26 Frontier Troops & Crew 0022 are invited for a full weekend of hands-on career/skill stations, patrol spirit, and prizes — and Troops are strongly encouraged to invite Arrow of Light dens from our 18 Frontier Packs!`,
      `Current Momentum: ${hosts} Troop station host${hosts === 1 ? '' : 's'} & ${packs} AOL Pack group${packs === 1 ? '' : 's'} tracking.`,
      `Want to host a station or volunteer? Connect with Al Tomaselli or Chad Geist at Roundtable!`,
    ].join('\n');
  }
  if (kind === 'iols-baloo') {
    return [
      `🧭 FRONTIER SPRING OUTDOOR LEADER TRAINING — IOLS & BALOO (APRIL / MAY)`,
      `Need BALOO for your Pack’s spring/fall overnighters or IOLS to complete Scoutmaster / ASM position-trained status?`,
      `Frontier Training Chair Andrew Heizmann is assembling both participants and course staff for April/May!`,
      `• Every Pack overnight requires at least one BALOO-trained adult onsite.`,
      `• Reach out to Andrew Heizmann at Frontier Roundtable (Christ Lutheran Church, Oley) or check hmcscouting.org/calendar to register.`,
    ].join('\n');
  }
  return [
    `🏹 DANIEL BOONE CUB DAY CAMP & HMSR SUMMER CAMP PREP`,
    `Frontier District’s Daniel Boone Day Camp planning is underway for Cub Scouts across all 18 Frontier Packs (Archery, BB, Slingshot, Scoutcraft, STEM & outdoor games)!`,
    `• Interested in helping on camp staff or serving as your Pack’s Day Camp coordinator? Connect with District Chair Randy Harders or DE Abby Wertman.`,
    `• Scouts BSA Troops: Remember the Jan 31 Hawk Mountain Scout Reservation (HMSR) Summer Camp early-bird milestone ($550 early-bird / $20 hold)!`,
  ].join('\n');
}

function escapeHtml(raw: string): string {
  return (raw || '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

export function buildTroop377WelcomeText(state: FieldhouseState): string {
  const v410 = resolveDistrictOpsV410(state.districtOpsV410);
  const totalExpectedAols = v410.troop377CrossoverFeederCounts.reduce(
    (sum, item) => sum + Math.max(0, item.expectedAolCount),
    0
  );
  return [
    `WELCOME TO TROOP 377F — FRONTIER DISTRICT, HAWK MOUNTAIN COUNCIL`,
    `Scouting America Family Troop • Outdoor Adventure, Leadership & Service`,
    '',
    `Upcoming Highlights for New & Bridging Families:`,
    `• HMSR Summer Camp (${state.hmsrCamp.campDatesLabel} • Campsite: ${state.hmsrCamp.campsiteName}) — Jan 31 Early-Bird Deposit Window!`,
    `• Krispy Kreme & Giving Bean Winter Fundraiser Delivery: February 8, 2027`,
    `• Monthly Campouts, Frontier Klondike Derby, First Aid Meet & Scout Quest at Fleetwood Park`,
    `• Incoming Spring AOL Crossover Pipeline: ${totalExpectedAols} bridging Scout(s) tracked (aggregate count only — zero youth PII)`,
    '',
    `First-Month New Family Checklist:`,
    ...TROOP_377_ORIENTATION_ITEMS.map(
      (item) =>
        `[${v410.troop377OrientationChecks[item.id] ? 'x' : ' '}] ${item.label}`
    ),
    '',
    `Adult Event & ASM Contacts: Chad Geist (ASM & Special Events Chair), Jenna Savitsky, Caryn, Lauren Brensinger, Ryan Parsons`,
  ].join('\n');
}

export function buildTroop377WelcomePocketHtml(state: FieldhouseState): string {
  const v410 = resolveDistrictOpsV410(state.districtOpsV410);
  const totalExpectedAols = v410.troop377CrossoverFeederCounts.reduce(
    (sum, item) => sum + Math.max(0, item.expectedAolCount),
    0
  );
  const orientationRows = TROOP_377_ORIENTATION_ITEMS.map((item) => {
    const done = Boolean(v410.troop377OrientationChecks[item.id]);
    return `<li><span class="badge">${done ? 'READY' : 'STEP'}</span> ${escapeHtml(item.label)}</li>`;
  }).join('');

  return `<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8" />
<meta name="viewport" content="width=device-width, initial-scale=1" />
<title>Welcome to Troop 377F — Family Pocket Guide</title>
<style>
  body { margin: 0; font-family: system-ui, -apple-system, sans-serif; background: #0f1f18; color: #f4f7f4; padding: 20px; }
  .card { max-width: 640px; margin: 0 auto; background: #162921; border: 1px solid rgba(245,158,11,0.35); border-radius: 22px; padding: 24px; box-shadow: 0 16px 40px rgba(0,0,0,0.4); }
  .eyebrow { color: #fbbf24; font-size: 11px; font-weight: 800; letter-spacing: 0.1em; text-transform: uppercase; }
  h1 { margin: 6px 0 4px; font-size: 24px; color: #ffffff; }
  .sub { color: #b8c9be; font-size: 13px; margin-bottom: 18px; }
  .grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px; margin-bottom: 18px; }
  .stat { background: #0f1f18; border-radius: 14px; padding: 12px; border: 1px solid rgba(255,255,255,0.08); }
  .stat-k { font-size: 11px; color: #9ab0a2; font-weight: 700; }
  .stat-v { font-size: 16px; font-weight: 800; color: #fbbf24; margin-top: 2px; }
  h2 { font-size: 14px; text-transform: uppercase; letter-spacing: 0.06em; color: #fbbf24; margin: 18px 0 8px; }
  ul { list-style: none; padding: 0; margin: 0; display: grid; gap: 8px; }
  li { background: #0f1f18; padding: 10px 12px; border-radius: 12px; font-size: 13px; line-height: 1.4; }
  .badge { display: inline-block; font-size: 10px; font-weight: 800; padding: 2px 7px; border-radius: 999px; background: #d97706; color: #09130f; margin-right: 6px; }
  .foot { margin-top: 18px; font-size: 11px; color: #8fa698; border-top: 1px solid rgba(255,255,255,0.1); padding-top: 12px; }
</style>
</head>
<body>
  <div class="card">
    <div class="eyebrow">Frontier District • Hawk Mountain Council</div>
    <h1>Welcome to Troop 377F!</h1>
    <div class="sub">Scouting America Family Troop • Scout-Led Patrol Method, Campouts &amp; Community Service</div>
    <div class="grid">
      <div class="stat">
        <div class="stat-k">2027 HMSR Summer Camp</div>
        <div class="stat-v">${escapeHtml(state.hmsrCamp.campDatesLabel)}</div>
      </div>
      <div class="stat">
        <div class="stat-k">HMSR Campsite &amp; Early-Bird</div>
        <div class="stat-v">${escapeHtml(state.hmsrCamp.campsiteName)} • Jan 31</div>
      </div>
      <div class="stat">
        <div class="stat-k">Winter Fundraiser Delivery</div>
        <div class="stat-v">Feb 8, 2027</div>
      </div>
      <div class="stat">
        <div class="stat-k">Spring AOL Crossover Class</div>
        <div class="stat-v">${totalExpectedAols} Bridging Scouts</div>
      </div>
    </div>
    <h2>New-Scout &amp; Family Onboarding Steps</h2>
    <ul>${orientationRows}</ul>
    <div class="foot">
      Troop 377F Adult Support Team: Chad Geist (ASM &amp; Special Events Chair), Jenna Savitsky, Caryn, Lauren Brensinger &amp; Ryan Parsons • Privacy Guardrail: Zero Youth PII stored or shared.
    </div>
  </div>
</body>
</html>`;
}
