import { FieldhouseState } from './types';
import { DEFAULT_FIELD_COMMAND_V360 } from './utils/v360FieldSuite';

export const USER_PROFILE = {
  name: 'Chad D. Geist',
  bsaId: '14690091',
  district: 'Frontier District',
  council: 'Hawk Mountain Council',
  roles: [
    'Unit Commissioner — Packs 307, 333, 358, 585 & Troops 358, 585',
    'Frontier District Roundtable Contributor & District Activities Lead (with DC/RTC Andy Rimby & Frontier DE Abby Wertman)',
    'Assistant Scoutmaster & Special Events Chair — Troop 377',
  ],
  guardrailNote:
    'Private non-MBC field-operations hub (Merit Badge Counselor tracking lives in a separate dashboard). Strictly no youth PII — aggregate counts & initials only.',
};

export const TROOP_377_COLLABORATORS = [
  'Jenna Savitsky',
  'Caryn',
  'Lauren Brensinger',
  'Ryan Parsons',
  'Chad Geist',
] as const;

export function createInitialSeedState(): FieldhouseState {
  const neutralHealth = {
    membership: 3 as const,
    leadership: 3 as const,
    program: 3 as const,
    advancement: 3 as const,
    renewalReadiness: 3 as const,
  };

  return {
    schemaVersion: 2,
    frontierOnlyFilter: true,
    updatedAt: new Date().toISOString(),
    fieldCommandV360: DEFAULT_FIELD_COMMAND_V360,
    units: [
      {
        id: 'pack-307',
        name: 'Pack 307',
        unitType: 'Pack',
        number: '307',
        charteredOrg: 'Frontier Community Charter Partner',
        meetingNight: 'Set meeting night',
        meetingLocation: 'Frontier District',
        annualTargetContacts: 5,
        health: { ...neutralHealth },
        confidentialCoachingNote:
          'Support Cubmaster & Committee Chair on pre-Dec 31 grace-period renewals and spring AOL bridging visits.',
        leaders: [
          {
            id: 'p307-cm',
            role: 'Cubmaster',
            name: '',
            contactNote: 'Primary program lead',
          },
          {
            id: 'p307-cc',
            role: 'Committee Chair',
            name: '',
            contactNote: 'Roster & my.scouting renewals',
          },
        ],
      },
      {
        id: 'pack-333',
        name: 'Pack 333',
        unitType: 'Pack',
        number: '333',
        charteredOrg: 'Frontier Valley Charter Partner',
        meetingNight: 'Set meeting night',
        meetingLocation: 'Frontier District',
        annualTargetContacts: 5,
        health: { ...neutralHealth },
        confidentialCoachingNote:
          'Check in with committee on Jan 1 active-registration cutoff and AOL den crossover plans.',
        leaders: [
          {
            id: 'p333-cm',
            role: 'Cubmaster',
            name: '',
            contactNote: 'Den leader coordination',
          },
          {
            id: 'p333-cc',
            role: 'Committee Chair',
            name: '',
            contactNote: 'SAFEguarding & renewal check',
          },
        ],
      },
      {
        id: 'pack-358',
        name: 'Pack 358',
        unitType: 'Pack',
        number: '358',
        pairedGroup: '358',
        charteredOrg: '358 Shared Charter Partner',
        meetingNight: 'Set meeting night',
        meetingLocation: 'Frontier District',
        annualTargetContacts: 5,
        health: { ...neutralHealth },
        confidentialCoachingNote:
          'Pack-to-Troop 358 shared charter; confirm paid renewal sync with council registrar.',
        leaders: [
          {
            id: 'p358-1',
            role: 'Key 3 / Unit Leader',
            name: 'Terence Wade',
            contactNote: '358 leadership team',
          },
          {
            id: 'p358-2',
            role: 'Key 3 / Committee',
            name: 'William Lander',
            contactNote: '358 leadership team',
          },
          {
            id: 'p358-3',
            role: 'Unit Leadership',
            name: 'Michael Lenhart',
            contactNote: '358 shared Pack/Troop leadership',
          },
          {
            id: 'p358-4',
            role: 'Unit Leadership',
            name: 'Robert Wright',
            contactNote: '358 shared Pack/Troop leadership',
          },
        ],
      },
      {
        id: 'troop-358',
        name: 'Troop 358',
        unitType: 'Troop',
        number: '358',
        pairedGroup: '358',
        charteredOrg: '358 Shared Charter Partner',
        meetingNight: 'Set meeting night',
        meetingLocation: 'Frontier District',
        annualTargetContacts: 5,
        health: { ...neutralHealth },
        confidentialCoachingNote:
          'Support PLC winter program planning and Pack 358 AOL crossover visits.',
        leaders: [
          {
            id: 't358-1',
            role: 'Key 3 / Unit Leader',
            name: 'Terence Wade',
            contactNote: '358 leadership team',
          },
          {
            id: 't358-2',
            role: 'Key 3 / Committee',
            name: 'William Lander',
            contactNote: '358 leadership team',
          },
          {
            id: 't358-3',
            role: 'Unit Leadership',
            name: 'Michael Lenhart',
            contactNote: '358 shared Pack/Troop leadership',
          },
          {
            id: 't358-4',
            role: 'Unit Leadership',
            name: 'Robert Wright',
            contactNote: '358 shared Pack/Troop leadership',
          },
        ],
      },
      {
        id: 'pack-585',
        name: 'Pack 585',
        unitType: 'Pack',
        number: '585',
        pairedGroup: '585',
        charteredOrg: '585 Shared Charter Partner',
        meetingNight: 'Set meeting night',
        meetingLocation: 'Frontier District',
        annualTargetContacts: 5,
        health: { ...neutralHealth },
        confidentialCoachingNote:
          'Coordinate with Devin on unit visit, capture den/committee names, and review AOL bridging preferences.',
        leaders: [
          {
            id: 'p585-1',
            role: 'Key Unit Contact',
            name: 'Devin',
            contactNote: '585 primary contact',
          },
          {
            id: 'p585-2',
            role: 'Cubmaster',
            name: '',
            contactNote: '',
          },
          {
            id: 'p585-3',
            role: 'Committee Chair',
            name: '',
            contactNote: '',
          },
        ],
      },
      {
        id: 'troop-585',
        name: 'Troop 585',
        unitType: 'Troop',
        number: '585',
        pairedGroup: '585',
        charteredOrg: '585 Shared Charter Partner',
        meetingNight: 'Set meeting night',
        meetingLocation: 'Frontier District',
        annualTargetContacts: 5,
        health: { ...neutralHealth },
        confidentialCoachingNote:
          'Share Jan 1, 2027 GTA 7.0.4.3 advancement grandfathering summary and check winter district event plans.',
        leaders: [
          {
            id: 't585-1',
            role: 'Key Unit Contact',
            name: 'Devin',
            contactNote: '585 primary contact',
          },
          {
            id: 't585-2',
            role: 'Scoutmaster',
            name: '',
            contactNote: '',
          },
          {
            id: 't585-3',
            role: 'Committee Chair',
            name: '',
            contactNote: '',
          },
        ],
      },
    ],
    contacts: [],
    droppedYouthOutreach: {
      activePaidRenewalNeedsSync: 1,
      confirmedSteppingBackOrMoved: 7,
      bouncedEmailsForPhoneText: 2,
      awaitingReply: 18,
      lastUpdated: '2026-12-18',
      initialsAndUnitNotes:
        'Aggregate across Packs 307, 333, 358 & 585 (28 families total — NO youth PII): 1 paid active renewal pending council registrar roster sync; 2 bounced emails queued for warm phone/text follow-up; 7 families thanked for their time in Scouting after confirming move/step-back.',
    },
    renewalBridgingChecklist: [
      {
        id: 'ren-dec31-grace',
        label: 'Dec 31, 2026 End of Membership Grace Periods',
        detail:
          'Confirm all youth & two-deep leaders across Packs 307, 333, 358, 585 & Troops 358, 585 hold active registration effective Jan 1, 2027 (no lapsed grace carry-over).',
        completed: false,
        dueDate: '2026-12-31',
      },
      {
        id: 'ren-ypt-safeguarding',
        label: 'Adult YPT / SAFEguarding Youth Currency Audit',
        detail:
          'Verify Key 3 and unit outing leaders have current SAFEguarding training without early-January expiration gaps.',
        completed: false,
        dueDate: '2026-12-30',
      },
      {
        id: 'ren-aol-bridging',
        label: 'AOL-to-Troop Bridging & Fit Options Check',
        detail:
          'Support Pack 307, 333, 358 & 585 Arrow of Light dens with winter Troop visits—and share nearby active Frontier Troop options if any family needs a different meeting night or program fit.',
        completed: false,
        dueDate: '2027-01-25',
      },
      {
        id: 'ren-feb2028-cycle',
        label: 'Common February 2028 Unit Renewal Cycle Orientation',
        detail:
          'Coach unit committee chairs & treasurers on 2027 anniversary tracking toward the unit-managed common February 2028 renewal cycle.',
        completed: false,
        dueDate: '2027-02-10',
      },
    ],
    milestones: [],
    roundtable: {
      nextMeetingDate: '2027-01-13',
      location: 'Christ Lutheran Church, 325 Covered Bridge Rd, Oley, PA 19547',
      commissionerStaffAgenda: [
        {
          id: 'dc-1',
          label: '6:15 PM — 6-Unit Contact Metrics & my.scouting Sync Check',
          detail: 'Review green/amber/red touchpoints across Packs 307, 333, 358, 585 & Troops 358, 585 with Andy Rimby.',
          completed: false,
        },
        {
          id: 'dc-2',
          label: 'Frontier Dropped-Youth Outreach Rollup (28 Families)',
          detail: 'Share status with Andy Rimby & DE Abby Wertman: 1 paid renewal needing registrar sync, 2 bounced queued for phone/text.',
          completed: false,
        },
        {
          id: 'dc-3',
          label: 'Jan 1 Active-Registration & AOL Bridging Watchlist',
          detail: 'Confidential unit coaching check-in (keep unit struggles private to commissioner cabinet).',
          completed: false,
        },
      ],
      commissionerPrivateNotes:
        'Bring printed 1-page summary of Early 2027 GTSS updates (overnight female leader scope, e-scooters prohibited, STCA 5-yr recert) for commissioner staff.',
      roundtableOpeningAgenda: [
        {
          id: 'rt-1',
          label: '7:00 PM — Flag Ceremony, Scout Oath & Scout Law',
          detail: 'Welcome Frontier Pack & Troop leaders.',
          completed: false,
        },
        {
          id: 'rt-2',
          label: 'SAFEguarding Youth & Early 2027 GTSS Redline Spotlight',
          detail: '3-minute briefing: overnight female adult rule clarification, e-scooter ban, no 1-on-1 transport.',
          completed: false,
        },
        {
          id: 'rt-3',
          label: 'District Activities Push: Klondike Derby & First Aid Meet',
          detail: 'Collect unit patrol headcounts and station volunteer sign-ups.',
          completed: false,
        },
      ],
      workshopMonthTheme: 'January 2027 • Navigating 2027 GTSS, Advancement & Winter Outings',
      workshopAudience: 'Combined Cub Scout & Scouts BSA Unit Leaders',
      workshopBreakoutTopic:
        'Practical Field Guide: Jan 1 Advancement Grandfathering (GTA 7.0.4.3), Zero-Grace Renewals & Winter Patrol Readiness',
      workshopTakeaways:
        '1) How to apply GTA 7.0.4.3 fairly for Scouts already underway before Jan 1; 2) Quick outing seatbelt & two-deep pre-flight check; 3) Smooth AOL-to-Troop winter visits.',
      workshopChecklist: [
        {
          id: 'wk-1',
          label: 'Print copies of 1-page 2027 GTSS & GTA Quick-Reference Sheet',
          completed: false,
        },
        {
          id: 'wk-2',
          label: 'Bring Klondike Derby station map & volunteer sign-up clipboard',
          completed: false,
        },
        {
          id: 'wk-3',
          label: 'Confirm projector / flipchart setup with Andy Rimby',
          completed: false,
        },
      ],
    },
    districtActivities: [
      {
        id: 'act-klondike-2027',
        title: 'Frontier Klondike Derby Station Planning',
        dateLabel: 'Winter 2027 • Frontier District',
        stage: 'Planning',
        isFrontier: true,
        volunteerLeads: 'Chad Geist (Activities Lead), Andy Rimby, Abby Wertman & Frontier Troop Station Mayors',
        gearBins: 'Station boundary stakes, rescue throw ropes, scoring clipboards, warming jugs',
        facilityNotes: 'Confirm sled inspection lane, warming shelter stove fuel, and dedicated adult two-deep station coverage.',
        patrolCount: 0,
        retrospectiveNotes:
          'Keep sled gear inspection tight at check-in so patrols launch on time; ensure every patrol carries dry spare gloves and water.',
        checklist: [
          {
            id: 'kl-1',
            label: 'Finalize skill stations & Mayor volunteer assignments',
            completed: false,
          },
          {
            id: 'kl-2',
            label: 'Distribute sled gear checklist & scoring rubric at Roundtable',
            completed: false,
          },
          {
            id: 'kl-3',
            label: 'Confirm patrol registration counts from Troops 358, 585, 377 & neighbors',
            completed: false,
          },
          {
            id: 'kl-4',
            label: 'Verify Short-Term Camp / first-aid medical officer coverage & AHMR binder rule',
            completed: false,
          },
        ],
      },
      {
        id: 'act-first-aid-meet',
        title: 'Frontier District First Aid Meet',
        dateLabel: 'Spring Cycle / Reusable Template & Retro • Frontier District',
        stage: 'Planning',
        isFrontier: true,
        volunteerLeads: 'Chad Geist, Frontier EMT/Medical Judges, Andy Rimby, Senior Youth Victim Crew',
        gearBins: 'First Aid Scenario Totes A & B: moulage kit, triangular bandages, splints, Judge rubric pads',
        facilityNotes:
          'Large gymnasium floor with 2-patrol buffer spacing; separate quiet scoring table for judges; check gym floor mat protection.',
        patrolCount: 0,
        retrospectiveNotes:
          'Retrospective Template Notes: Realistic timed triage scenarios scored highest with youth; pre-brief judges 30 mins early so GTA/First Aid rubric scoring stays uniform across stations; print scenario cards in 16pt bold for dim gym lighting.',
        checklist: [
          {
            id: 'fa-1',
            label: 'Lock host school/church gymnasium date & certificate of insurance request with Abby Wertman',
            completed: false,
          },
          {
            id: 'fa-2',
            label: 'Refresh realistic patrol scenarios (hurry cases, hypothermia, fracture/splint, shock, transport)',
            completed: false,
          },
          {
            id: 'fa-3',
            label: 'Recruit volunteer medical/adult judges (confirm non-1-on-1 floor layout)',
            completed: false,
          },
          {
            id: 'fa-4',
            label: 'Restock moulage & gauze consumables bin before event week',
            completed: false,
          },
        ],
      },
      {
        id: 'act-council-dinner',
        title: 'Hawk Mountain Council Annual Recognition Dinner (Council-Wide)',
        dateLabel: 'Spring 2027 • Council-Wide Non-Frontier Listing',
        stage: 'Planning',
        isFrontier: false,
        volunteerLeads: 'Hawk Mountain Council Program Committee',
        gearBins: 'N/A — Council banquet event',
        facilityNotes: 'Hidden by default when "Frontier Only" filter is active.',
        patrolCount: 0,
        retrospectiveNotes: 'Council-wide calendar reference.',
        checklist: [
          {
            id: 'cd-1',
            label: 'Submit Frontier District volunteer recognition nominations',
            completed: false,
          },
        ],
      },
    ],
    troopCampaigns: [
      {
        id: 'trp-krispy-givingbean-2027',
        title: 'Krispy Kreme & Giving Bean Winter Fundraiser',
        status: 'Active',
        keyDateLabel: 'Delivery Day: Sunday, February 8, 2027',
        cutoffNote:
          'Set final Scout paper + online order collection cutoff at Troop 377 meeting.',
        sortingAndDeliveryPlan:
          'Feb 8, 2027 Logistics: Truck/van unload & master count check; patrol-table sorting (pair Krispy Kreme dozens with pre-labeled Giving Bean coffee/tea bags by Scout family ticket); staggered family pickup window with two-deep adult supervision.',
        summaryNotes:
          'Funds offset 2027 HMSR Summer Camp & winter troop program costs. Keep clear allergen & storage handling notes on specialty doughnut boxes.',
        collaborators: [
          'Chad Geist',
          'Jenna Savitsky',
          'Caryn',
          'Lauren Brensinger',
          'Ryan Parsons',
        ],
        targetUnitsOrGoal: 'Set troop fundraiser goal',
        currentProgressLabel: '0 Dozens • 0 Coffee/Tea Bags Logged',
        checklist: [
          {
            id: 'kk-1',
            label: 'Distribute Scout order forms & Giving Bean flavor sheets to Troop 377 families',
            completed: false,
            assignee: 'Chad Geist',
          },
          {
            id: 'kk-2',
            label: 'Mid-campaign order push & parent reminder email',
            completed: false,
            assignee: 'Jenna Savitsky',
          },
          {
            id: 'kk-3',
            label: 'Collect & reconcile Scout order totals + checks/electronic tallies',
            completed: false,
            assignee: 'Caryn',
          },
          {
            id: 'kk-4',
            label: 'Submit master wholesale order to Krispy Kreme & Giving Bean',
            completed: false,
            assignee: 'Lauren Brensinger',
          },
          {
            id: 'kk-5',
            label: 'Set up Feb 8 sorting tables, family pick-tickets & pickup check-off sheets',
            completed: false,
            dueDate: '2027-02-08',
            assignee: 'Ryan Parsons',
          },
        ],
      },
      {
        id: 'trp-christmas-trivia-2026',
        title: 'Christmas Trivia Night & Bake Sale at Raymour & Flanigan',
        status: 'Archived',
        keyDateLabel: 'Completed: Thursday, December 10, 2026',
        cutoffNote: 'Completed & reconciled — archived for December 2027 playbook reuse.',
        sortingAndDeliveryPlan:
          'Showroom floor table cluster setup at Raymour & Flanigan, Youth-run bake sale display with Scout-in-uniform greeters, holiday trivia + tie-breaker.',
        summaryNotes:
          'Archived playbook notes for next December.',
        collaborators: [
          'Chad Geist',
          'Jenna Savitsky',
          'Caryn',
          'Lauren Brensinger',
          'Ryan Parsons',
        ],
        targetUnitsOrGoal: 'Community Holiday Event & Troop Bake Sale',
        currentProgressLabel: 'Completed Dec 10, 2026',
        checklist: [
          {
            id: 'rf-1',
            label: 'Confirm Raymour & Flanigan showroom layout & arrival time',
            completed: true,
            assignee: 'Chad Geist',
          },
          {
            id: 'rf-2',
            label: 'Coordinate Troop 377 family baked-goods drop-off & allergen labels',
            completed: true,
            assignee: 'Jenna Savitsky',
          },
          {
            id: 'rf-3',
            label: 'Cash box reconciliation & store manager thank-you card',
            completed: true,
            assignee: 'Caryn',
          },
        ],
      },
    ],
    hmsrCamp: {
      campDatesLabel: 'Summer 2027 • Hawk Mountain Scout Reservation (HMSR)',
      campsiteName: 'Troop 377 HMSR Campsite Reservation',
      meritBadgePrepNotes:
        'Troop Outing Prep Only (personal MBC counseling tracked separately): Collect Scout rank/Trail-to-First-Class & camp schedule preferences prior to HMSR portal opening; remind Scouts starting badges on/after Jan 1, 2027 to use 2027 requirements per GTA 7.0.4.3.',
      depositMilestones: [
        {
          id: 'hmsr-1',
          label: 'Confirm Troop 377 HMSR campsite deposit & estimated youth headcount',
          completed: false,
        },
        {
          id: 'hmsr-2',
          label: 'Early-Bird Scout commitment & initial family camp deposit collection',
          completed: false,
        },
        {
          id: 'hmsr-3',
          label: 'HMSR Merit Badge & First-Year Camper program sign-up night',
          completed: false,
        },
        {
          id: 'hmsr-4',
          label: 'Annual Health & Medical Record (Parts A, B & physician-signed Part C) turn-in night',
          completed: false,
        },
      ],
      adultCoverageRoster: [
        {
          id: 'cov-1',
          leaderName: 'Chad Geist (ASM)',
          coverageWindow: 'Set camp window',
          is21PlusRegistered: true,
          yptCurrent: true,
          isFemaleLeader: false,
        },
        {
          id: 'cov-2',
          leaderName: 'Ryan Parsons',
          coverageWindow: 'Set camp window',
          is21PlusRegistered: true,
          yptCurrent: true,
          isFemaleLeader: false,
        },
        {
          id: 'cov-3',
          leaderName: 'Lauren Brensinger',
          coverageWindow: 'Set camp window',
          is21PlusRegistered: true,
          yptCurrent: true,
          isFemaleLeader: true,
        },
      ],
      youthAttendingCount: 0,
      youthPartsABCount: 0,
      youthPartCPhysicalCount: 0,
      adultsAttendingCount: 0,
      adultsPartsABCCount: 0,
    },
    outingCalculator: {
      outingName: 'Troop 377 Outing',
      isOvernight: true,
      youthCount: 0,
      femaleYouthAttending: false,
      registered21PlusLeaders: 2,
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
        citation: 'Scouting America Guide to Safe Scouting — Youth Protection & Adult Leadership (Early 2027 Update)',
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
          'Overnight campouts, cabin trips, lock-ins, and HMSR summer camp with 1+ female youth MUST have at least one registered female adult leader 21+ on-site.',
          'Daytime-only unit meetings, service projects, and day hikes with female youth still require two-deep registered 21+ leadership, but both 21+ leaders are not required to include a female leader if none is available.',
          'All SAFEguarding barriers (no 1-on-1 contact, separate restroom/changing privacy, buddy/truddy pairs) remain mandatory day and night.',
        ],
        citation: 'Scouting America Guide to Safe Scouting — Leadership Requirements for Overnight Activities (Early 2027)',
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
          'Applies to unit campouts, summer camp roads/trails at HMSR, bike treks, and parade/event travel under Scouting auspices.',
          'Standard human-powered bicycles with proper CPSC-approved helmets remain authorized per GTSS cycling guidelines.',
          'Mobility-assistance devices required for an individual participant’s documented accessibility accommodation remain governed by medical/accessibility guidelines.',
        ],
        citation: 'Scouting America Guide to Safe Scouting — Prohibited Activities Chart (Early 2027 Update)',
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
        citation: 'Scouting America Guide to Safe Scouting — Barriers to Abuse: Accommodations & Transportation',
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
          'Applies to district and council overnight events lasting 1 to 3 nights (such as Frontier Klondike overnight or Camporee).',
          'Verify the assigned Frontier District STCA holds an active certificate covering the event dates and completes the NCAP short-term camp readiness checklist.',
        ],
        citation: 'Scouting America NCAP / Guide to Safe Scouting — Short-Term Camp Administration (Jan 2027)',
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
          'Already Underway (Before Jan 1, 2027): If a Scout had genuinely begun actual requirement work on that specific rank or merit badge prior to Jan 1, 2027, they may continue using the requirements in effect when they started until completion of that rank/badge (unless Scouting America specifies a mandatory safety exception).',
          'Next Rank Transition: Finishing Tenderfoot under 2026 rules does NOT grandfather Second Class — once advancing to the next rank on/after Jan 1, 2027 (or if simultaneous work had not started), current 2027 requirements apply.',
          'Unit leaders may not shorten or add to official deadlines, nor force a Scout who was already underway before Jan 1 to restart completed items.',
        ],
        citation: 'Scouting America Guide to Advancement — Sections 4.0.0.1 (Changes to Rank Requirements) & 7.0.4.3 (What to Do When Merit Badge Requirements Change)',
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
          'Dropped-Youth Re-Engagement: Confirm paid renewals sync cleanly between my.scouting and the council registrar (e.g., Frontier roster sync anomalies).',
          'February 2028 Common Cycle Alignment: Coach unit committees during 2027 to align member renewal communications and unit budgeting toward the common February 2028 renewal cycle.',
        ],
        citation: 'Scouting America Membership Renewal Policy — Jan 1, 2027 Grace-Period Sunset & 2028 Cycle Alignment',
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
          'Privacy Guardrail: Store only aggregate headcounts (e.g. AHMR Parts A/B/C counts, dropped-youth totals) or adult Key 3 leader contact notes in field apps.',
        ],
        citation: 'Scouting America SAFEguarding Youth — Barriers to Abuse (Digital & Social Media)',
        pinned: false,
      },
    ],
  };
}
