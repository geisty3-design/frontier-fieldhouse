import { FieldhouseState } from './types';
import { EMPTY_OFFICIAL_UNIT_METRICS } from './utils/officialUnitMetrics';
import { DEFAULT_FIELD_COMMAND_V360 } from './utils/v360FieldSuite';

export const USER_PROFILE = {
  name: 'Chad D. Geist',
  bsaId: '14690091',
  district: 'Frontier District',
  council: 'Hawk Mountain Council',
  roles: [
    'Unit Commissioner — Packs 307F, 333F, 358B, 585F & Troops 358B, 585F',
    'Frontier District Roundtable & District Activities',
    'Assistant Scoutmaster & Special Events Chair — Troop 377F',
  ],
  guardrailNote:
    'Private non-MBC field-operations hub (Merit Badge Counselor tracking lives in a separate dashboard). Strictly no youth PII — only data you enter or sync from your Gmail & Google Calendar.',
};

export const TROOP_377_COLLABORATORS = ['Chad Geist'] as const;

export function createInitialSeedState(): FieldhouseState {
  const neutralHealth = {
    membership: 3 as const,
    leadership: 3 as const,
    program: 3 as const,
    advancement: 3 as const,
    renewalReadiness: 3 as const,
  };

  return {
    schemaVersion: 3,
    frontierOnlyFilter: true,
    updatedAt: new Date().toISOString(),
    fieldCommandV360: DEFAULT_FIELD_COMMAND_V360,
    units: [
      {
        id: 'pack-307',
        name: 'Pack 307',
        unitType: 'Pack',
        number: '307',
        charteredOrg: '',
        meetingNight: '',
        meetingLocation: '',
        annualTargetContacts: 5,
        health: { ...neutralHealth },
        unitMetrics: { ...EMPTY_OFFICIAL_UNIT_METRICS },
        confidentialCoachingNote: '',
        leaders: [],
      },
      {
        id: 'pack-333',
        name: 'Pack 333',
        unitType: 'Pack',
        number: '333',
        charteredOrg: '',
        meetingNight: '',
        meetingLocation: '',
        annualTargetContacts: 5,
        health: { ...neutralHealth },
        unitMetrics: { ...EMPTY_OFFICIAL_UNIT_METRICS },
        confidentialCoachingNote: '',
        leaders: [],
      },
      {
        id: 'pack-358',
        name: 'Pack 358',
        unitType: 'Pack',
        number: '358',
        pairedGroup: '358',
        charteredOrg: '',
        meetingNight: '',
        meetingLocation: '',
        annualTargetContacts: 5,
        health: { ...neutralHealth },
        unitMetrics: { ...EMPTY_OFFICIAL_UNIT_METRICS },
        confidentialCoachingNote: '',
        leaders: [],
      },
      {
        id: 'troop-358',
        name: 'Troop 358',
        unitType: 'Troop',
        number: '358',
        pairedGroup: '358',
        charteredOrg: '',
        meetingNight: '',
        meetingLocation: '',
        annualTargetContacts: 5,
        health: { ...neutralHealth },
        unitMetrics: { ...EMPTY_OFFICIAL_UNIT_METRICS },
        confidentialCoachingNote: '',
        leaders: [],
      },
      {
        id: 'pack-585',
        name: 'Pack 585',
        unitType: 'Pack',
        number: '585',
        pairedGroup: '585',
        charteredOrg: '',
        meetingNight: '',
        meetingLocation: '',
        annualTargetContacts: 5,
        health: { ...neutralHealth },
        unitMetrics: { ...EMPTY_OFFICIAL_UNIT_METRICS },
        confidentialCoachingNote: '',
        leaders: [],
      },
      {
        id: 'troop-585',
        name: 'Troop 585',
        unitType: 'Troop',
        number: '585',
        pairedGroup: '585',
        charteredOrg: '',
        meetingNight: '',
        meetingLocation: '',
        annualTargetContacts: 5,
        health: { ...neutralHealth },
        unitMetrics: { ...EMPTY_OFFICIAL_UNIT_METRICS },
        confidentialCoachingNote: '',
        leaders: [],
      },
    ],
    contacts: [],
    droppedYouthOutreach: {
      activePaidRenewalNeedsSync: 0,
      confirmedSteppingBackOrMoved: 0,
      bouncedEmailsForPhoneText: 0,
      awaitingReply: 0,
      lastUpdated: '',
      initialsAndUnitNotes: '',
    },
    renewalBridgingChecklist: [],
    milestones: [],
    roundtable: {
      nextMeetingDate: '',
      location: 'Christ Lutheran Church, 325 Covered Bridge Rd, Oley, PA 19547',
      commissionerStaffAgenda: [],
      commissionerPrivateNotes: '',
      roundtableOpeningAgenda: [],
      workshopMonthTheme: '',
      workshopAudience: '',
      workshopBreakoutTopic: '',
      workshopTakeaways: '',
      workshopChecklist: [],
    },
    districtActivities: [],
    troopCampaigns: [],
    hmsrCamp: {
      campDatesLabel: '',
      campsiteName: '',
      meritBadgePrepNotes: '',
      depositMilestones: [],
      adultCoverageRoster: [],
      youthAttendingCount: 0,
      youthPartsABCount: 0,
      youthPartCPhysicalCount: 0,
      adultsAttendingCount: 0,
      adultsPartsABCCount: 0,
    },
    outingCalculator: {
      outingName: '',
      isOvernight: true,
      youthCount: 0,
      femaleYouthAttending: false,
      registered21PlusLeaders: 0,
      registeredFemale21PlusLeaders: 0,
      additionalAdultDrivers: 0,
      vehicles: [],
    },
    policies: [
      {
        id: 'pol-gtss-twodeep-2027',
        category: 'Early 2027 GTSS',
        effectiveBadge: 'Early 2027 GTSS',
        title: 'Activity-Wide Two-Deep Leadership & MBC Registration Rule',
        summary:
          'Two registered adult leaders 21 years of age or over are required at all Scouting activities. Two-deep leadership applies to the Scouting activity as a whole.',
        bullets: [
          'Both leaders must be 21+, currently registered in an eligible unit/district leadership role, and current in Youth Protection / SAFEguarding Youth training.',
          'Merit Badge Counselor-only registration (Position Code 42) does NOT count toward unit two-deep leadership minimum requirements.',
          'Even when patrols operate out of direct sight during program activities, strict no one-on-one adult/youth contact applies at every moment.',
        ],
        citation:
          'Scouting America Guide to Safe Scouting — Youth Protection & Adult Leadership (Early 2027 Update)',
        pinned: true,
      },
      {
        id: 'pol-gtss-female-overnight-2027',
        category: 'Early 2027 GTSS',
        effectiveBadge: 'Early 2027 Redline',
        title: 'Registered Female Adult Leader Requirement — Overnight Scope Update',
        summary:
          'Updated in Early 2027: A registered female adult leader 21+ is required specifically for OVERNIGHT activities involving female youth (no longer mandated for daytime-only single-day activities).',
        bullets: [
          'Overnight campouts, cabin trips, lock-ins, and summer camp with 1+ female youth MUST have at least one registered female adult leader 21+ on-site.',
          'Daytime-only unit meetings, service projects, and day hikes with female youth still require two-deep registered 21+ leadership, but both 21+ leaders are not required to include a female leader if none is available.',
          'All SAFEguarding barriers (no 1-on-1 contact, separate restroom/changing privacy, buddy/truddy pairs) remain mandatory day and night.',
        ],
        citation:
          'Scouting America Guide to Safe Scouting — Leadership Requirements for Overnight Activities (Early 2027)',
        pinned: true,
      },
      {
        id: 'pol-gtss-escooters-2027',
        category: 'Early 2027 GTSS',
        effectiveBadge: 'Prohibited Activity',
        title: 'Motorized Devices Update: E-Scooters Added to E-Bike Prohibition',
        summary:
          'Electric scooters (e-scooters) are explicitly prohibited in Scouting activities alongside the existing prohibition on e-bikes and unauthorized motorized personal vehicles.',
        bullets: [
          'Applies to unit campouts, summer camp roads/trails, bike treks, and parade/event travel under Scouting auspices.',
          'Standard human-powered bicycles with proper CPSC-approved helmets remain authorized per GTSS cycling guidelines.',
          'Mobility-assistance devices required for an individual participant’s documented accessibility accommodation remain governed by medical/accessibility guidelines.',
        ],
        citation:
          'Scouting America Guide to Safe Scouting — Prohibited Activities Chart (Early 2027 Update)',
        pinned: false,
      },
      {
        id: 'pol-gtss-transport-tenting-2027',
        category: 'SAFEguarding & Tenting',
        effectiveBadge: 'Field Critical',
        title: 'Transportation, Separate Tenting & "Truddy" Buddy Rules',
        summary:
          'Strict vehicle no-1-on-1 rule, separate adult/youth tenting in Scouts BSA (including parents), <2-year youth tenting rule, and buddy/truddy pairing.',
        bullets: [
          'Vehicles: Every passenger needs a manufacturer seatbelt; NO 1-on-1 adult/youth in a vehicle (sole exception: a parent/legal guardian transporting ONLY their own child).',
          'Scouts BSA Tenting: All adults tent separately from youth — NO parent-child tent sharing in Scouts BSA (parent/guardian tenting with own child applies to Cub Scouts only).',
          'Youth Tenting: Same gender only, and less than a 2-year age difference between tentmates (or solo tenting when age spread > 2 years).',
          'Buddy System: Buddy pairs must be same gender and within 2 years of age; when mixed-gender youth form a buddy group, use a "truddy" (group of 3) rather than a mixed-gender pair of 2.',
        ],
        citation:
          'Scouting America Guide to Safe Scouting — Barriers to Abuse: Accommodations & Transportation',
        pinned: true,
      },
      {
        id: 'pol-gtss-stca-2027',
        category: 'Early 2027 GTSS',
        effectiveBadge: 'Jan 2027 Update',
        title: 'Short-Term Camp Administrator (STCA) 5-Year Recertification',
        summary:
          'Starting January 2027, Short-Term Camp Administrator (STCA) certification/recertification moves to a 5-year certificate validity cycle.',
        bullets: [
          'Applies to district and council overnight events lasting 1 to 3 nights.',
          'Verify the assigned Short-Term Camp Administrator holds an active certificate covering the event dates and completes the NCAP short-term camp readiness checklist.',
        ],
        citation:
          'Scouting America NCAP / Guide to Safe Scouting — Short-Term Camp Administration (Jan 2027)',
        pinned: false,
      },
      {
        id: 'pol-gta-grandfathering-2027',
        category: 'Jan 1, 2027 Advancement',
        effectiveBadge: 'Jan 1, 2027 Live',
        title: 'Advancement Grandfathering Rule (GTA 7.0.4.3 & 4.0.0.1)',
        summary:
          'Scouts starting a rank or merit badge on or after Jan 1, 2027 use the updated 2027 requirements; Scouts already actively underway before Jan 1, 2027 may finish under the prior requirements.',
        bullets: [
          'New Starts (On/After Jan 1, 2027): Any Scout beginning work on a rank or opening a new merit badge on or after Jan 1, 2027 must use the newly effective 2027 requirements.',
          'Already Underway (Before Jan 1, 2027): If a Scout had genuinely begun actual requirement work on that specific rank or merit badge prior to Jan 1, 2027, they may continue using the requirements in effect when they started until completion of that rank/badge.',
          'Next Rank Transition: Finishing Tenderfoot under 2026 rules does NOT grandfather Second Class — once advancing to the next rank on/after Jan 1, 2027, current 2027 requirements apply.',
          'Unit leaders may not shorten or add to official deadlines, nor force a Scout who was already underway before Jan 1 to restart completed items.',
        ],
        citation:
          'Scouting America Guide to Advancement — Sections 4.0.0.1 & 7.0.4.3',
        pinned: true,
      },
      {
        id: 'pol-membership-grace-2027',
        category: 'Membership & Renewal',
        effectiveBadge: 'Cutoff Dec 31, 2026',
        title: 'End of Membership Grace Periods & Common Feb 2028 Renewal Roadmap',
        summary:
          'Legacy post-expiration grace periods end Dec 31, 2026. Active registration is mandatory Jan 1, 2027, leading into the unit-managed common February 2028 renewal cycle.',
        bullets: [
          'Zero Grace Period (Effective Jan 1, 2027): Youth and adults whose registration expires without renewal by Dec 31, 2026 drop immediately — active registration is required to attend outings, serve in leadership, or earn/approve advancement.',
          'February 2028 Common Cycle Alignment: Align unit renewal communications and budgeting toward the common February 2028 renewal cycle.',
        ],
        citation:
          'Scouting America Membership Renewal Policy — Jan 1, 2027 Grace-Period Sunset & 2028 Cycle Alignment',
        pinned: true,
      },
      {
        id: 'pol-digital-safeguarding-2027',
        category: 'SAFEguarding & Tenting',
        effectiveBadge: 'SAFEguarding Youth',
        title: 'Two-Deep Digital Communication & Strict No-PII Field Hygiene',
        summary:
          'No one-on-one private texts, DMs, emails, or calls between adults and youth. Keep personal commissioner/outing trackers free of youth PII.',
        bullets: [
          'Always copy a parent/legal guardian or a second registered adult leader on every email, text thread, troop chat, or advancement follow-up with a youth.',
          'Privacy Guardrail: Store only aggregate headcounts or adult leader contact notes in field apps.',
        ],
        citation:
          'Scouting America SAFEguarding Youth — Barriers to Abuse (Digital & Social Media)',
        pinned: false,
      },
    ],
  };
}
