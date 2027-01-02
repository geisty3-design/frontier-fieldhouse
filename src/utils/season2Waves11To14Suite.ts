import {
  FieldhouseState,
  PackDenOnboardingAndActivationPlan,
  RtBreakoutTrackId,
  RtNewCubLeaderHuddlePlan,
  Season2Wave11OperationsState,
  Season2Wave12OperationsState,
  Season2Wave13OperationsState,
  Season2Wave14OperationsState,
  Troop377AsmCoachingAssignment,
  Troop377DayOfCashReconciliationPlan,
  Troop377FundraiserLedgerRow,
  Troop377FundraiserType,
  Troop377PickupDayLogisticsPlan,
  Troop377SponsorStewardshipEntry,
  Troop377UnitMoneyEarningAppChecklist,
  TroopPatrolMethodCoachingPlan,
} from '../types';
import { resolveActiveProfile } from './v220DefaultsAndHelpers';
import { DEFAULT_ROUNDTABLE_LOCATION } from './wave1OnboardingSuite';

const TROOP_377_DEFAULT_ADULT_TEAM: readonly { id: string; name: string }[] = [
  { id: 't377-ldr-chad', name: 'Chad Geist' },
  { id: 't377-ldr-jenna', name: 'Jenna Savitsky' },
  { id: 't377-ldr-caryn', name: 'Caryn' },
  { id: 't377-ldr-lauren', name: 'Lauren Brensinger' },
  { id: 't377-ldr-ryan', name: 'Ryan Parsons' },
] as const;

// ============================================================================
// CONSTANTS & CLEAN-SLATE DEFAULTS (ZERO FAKE NUMBERS, ZERO YOUTH PII)
// ============================================================================

export const PATROL_COACHING_TROOP_SPECS: readonly {
  unitId: string;
  badgeLabel: string;
  displayName: string;
  roleContext: string;
}[] = [
  {
    unitId: 'troop-358',
    badgeLabel: 'Troop 358B',
    displayName: 'Troop 358 (358B)',
    roleContext: 'Unit Commissioner Coaching',
  },
  {
    unitId: 'troop-585',
    badgeLabel: 'Troop 585F',
    displayName: 'Troop 585 (585F)',
    roleContext: 'Unit Commissioner Coaching',
  },
  {
    unitId: 'troop-377',
    badgeLabel: 'Troop 377F',
    displayName: 'Troop 377 (377F)',
    roleContext: 'ASM & Special Events Mentoring',
  },
] as const;

export const DEN_ACTIVATION_PACK_SPECS: readonly {
  unitId: string;
  badgeLabel: string;
  displayName: string;
  defaultPartnerTroopHint: string;
}[] = [
  {
    unitId: 'pack-307',
    badgeLabel: 'Pack 307F',
    displayName: 'Pack 307 (307F)',
    defaultPartnerTroopHint: 'T-307F',
  },
  {
    unitId: 'pack-333',
    badgeLabel: 'Pack 333F',
    displayName: 'Pack 333 (333F)',
    defaultPartnerTroopHint: 'T-377F / Nearby Frontier Troop',
  },
  {
    unitId: 'pack-358',
    badgeLabel: 'Pack 358B',
    displayName: 'Pack 358 (358B)',
    defaultPartnerTroopHint: 'T-358B',
  },
  {
    unitId: 'pack-585',
    badgeLabel: 'Pack 585F',
    displayName: 'Pack 585 (585F)',
    defaultPartnerTroopHint: 'T-585F',
  },
] as const;

export const RT_BREAKOUT_TRACKS: readonly RtBreakoutTrackId[] = [
  'Cub',
  'Scouts BSA',
  'Committee/COR',
  'Outdoor',
] as const;

export const FUNDRAISER_PRESET_TYPES: readonly Troop377FundraiserType[] = [
  'Krispy Kreme',
  'Giving Bean',
  'Bake Sale',
  'Trivia Night',
  'Storefront Booth',
  'Other',
] as const;

export interface RtMonthlyBreakoutLesson {
  monthKey: string;
  monthLabel: string;
  coreTheme: string;
  tracks: Record<
    RtBreakoutTrackId,
    {
      title: string;
      demoHook5Min: string;
      tableExercise10Min: string;
      takeHomeAction: string;
    }
  >;
}

export const RT_12_MONTH_BREAKOUT_LESSON_LIBRARY: readonly RtMonthlyBreakoutLesson[] = [
  {
    monthKey: 'aug',
    monthLabel: 'August — Fall Kickoff & School Join Nights',
    coreTheme: 'Welcoming New Families & Youth-Led First Impressions',
    tracks: {
      Cub: {
        title: 'Hands-On Join-Scouting Stations (Rockets, Slingshots & 30-Day Fun)',
        demoHook5Min: 'Run a 3-station rotating welcome layout so kids play while parents scan BeAScout QR.',
        tableExercise10Min: 'Map your Pack’s first outdoor family event within 21 days of Join Night.',
        takeHomeAction: 'Confirm BeAScout pin & school flyer drop dates before labor day.',
      },
      'Scouts BSA': {
        title: 'Fall Patrol Recruiting & Den Chief Deployment to Feeder Packs',
        demoHook5Min: 'Show how trained Den Chiefs are a Troop’s #1 bridge to spring AOL crossovers.',
        tableExercise10Min: 'Pair each Troop table with a nearby Pack Join Night needing youth game helpers.',
        takeHomeAction: 'Assign 1 ASM mentor to Den Chiefs and confirm fall AOL campout invite date.',
      },
      'Committee/COR': {
        title: 'Transparent Unit Budgets, Fee Assistance & New-Parent Welcome Packets',
        demoHook5Min: '1-page family calendar + clear dues/fundraiser sheet eliminates registration hesitation.',
        tableExercise10Min: 'Share your best micro-volunteer ask for brand-new parents on night one.',
        takeHomeAction: 'Publish 12-month calendar & treasurer dues summary before September.',
      },
      Outdoor: {
        title: 'September Shakeout Campouts & BALOO / IOLS Training Signups',
        demoHook5Min: 'Low-mileage shakeout campouts teach new families gear confidence before cold weather.',
        tableExercise10Min: 'Compare beginner-friendly Berks/Schuylkill campout sites & water access.',
        takeHomeAction: 'Verify at least 2 BALOO-trained or IOLS-trained adults for fall outings.',
      },
    },
  },
  {
    monthKey: 'sep',
    monthLabel: 'September — Den Onboarding & Patrol Autonomy',
    coreTheme: 'Activating New Adult Partners & Youth Patrol Leaders',
    tracks: {
      Cub: {
        title: 'Lion & Tiger Shared-Rotation Playbook (Every Parent Hosts 1 Adventure)',
        demoHook5Min: 'Demonstrate the 6-family Adventure Sign-Up wheel so no single parent burns out.',
        tableExercise10Min: 'Practice the 2-minute ask that turns a Lion Adult Partner into a co-leader.',
        takeHomeAction: 'Verify 100% SAFEguarding & 30-day Den Leader online training completion.',
      },
      'Scouts BSA': {
        title: 'Fall Troop Elections & Running ILST Within 30 Days',
        demoHook5Min: 'Walk through a 3-module Saturday morning ILST gameplan led by the SPL and SM.',
        tableExercise10Min: 'Audit who writes the weekly troop meeting plan: SPL/PLC or adults?',
        takeHomeAction: 'Put ILST and monthly written PLC agendas on the fall troop calendar.',
      },
      'Committee/COR': {
        title: '30-Day Adult Onboarding, SAFEguarding & CBC Verification',
        demoHook5Min: 'Review my.scouting Training Manager filters for direct-contact leaders.',
        tableExercise10Min: 'Build a 4-role micro-volunteer board (Snacks, Weigh-In, Decor, Songs).',
        takeHomeAction: 'Audit adult registrations & YPT/SAFEguarding currency in my.scouting.',
      },
      Outdoor: {
        title: 'Leave No Trace & Youth Outdoor Ethics Guide Projects',
        demoHook5Min: 'Quick bear-bag, greywater sump, and durable-surface campsite setup demo.',
        tableExercise10Min: 'Design a 15-minute patrol Leave No Trace challenge for October campouts.',
        takeHomeAction: 'Confirm fall campout permits and 2-deep 21+ registered leader rosters.',
      },
    },
  },
  {
    monthKey: 'oct',
    monthLabel: 'October — Service, Fundraising & Autumn Camporees',
    coreTheme: 'Good Turns, Compliant Money-Earning & Patrol Competition',
    tracks: {
      Cub: {
        title: 'Cub Fall Hike, Campfire Skits & Bobcat Pride',
        demoHook5Min: 'Model a 20-minute Pack campfire program where every den performs a 90-second skit.',
        tableExercise10Min: 'Swap no-prep Cub trail games that teach the Outdoor Code and buddy system.',
        takeHomeAction: 'Log autumn service/hiking adventures in Scoutbook Plus.',
      },
      'Scouts BSA': {
        title: 'Patrol Menu Autonomy, Grubmaster Coaching & Duty Rosters',
        demoHook5Min: 'Show the 4-column Patrol Duty Roster (Water/Wood, Cook, Assist, Clean/KP).',
        tableExercise10Min: 'How do ASMs coach patrol cooking from 20 feet back without taking the spatula?',
        takeHomeAction: 'Have each patrol build its own budget-capped campout menu & grocery list.',
      },
      'Committee/COR': {
        title: 'Unit Money-Earning Applications (Form 34427) & Dual-Adult Cash Controls',
        demoHook5Min: 'Walk through council Form 34427 rules, booth uniform etiquette, and no-raffle rules.',
        tableExercise10Min: 'Share high-margin, low-burnout community fundraisers and sponsor thank-you habits.',
        takeHomeAction: 'Submit council Unit Money-Earning Applications 14+ days prior to winter sales.',
      },
      Outdoor: {
        title: 'Cold-Night Gear Shakedowns & Sleep-System Layering',
        demoHook5Min: 'Sleeping pad R-value + dry sleep socks demo for 35°F October nights at HMSR.',
        tableExercise10Min: 'Checklist review: zero unvented tent heaters & separate adult/youth tenting.',
        takeHomeAction: 'Run a 10-minute sleeping-bag & rain-gear shakedown before November.',
      },
    },
  },
  {
    monthKey: 'nov',
    monthLabel: 'November — Charter Renewal Prep & AOL Visits',
    coreTheme: 'Retention Check-Ins, Chartered Partners & AOL Troop Invites',
    tracks: {
      Cub: {
        title: 'Preparing Arrow of Light Patrols for Troop Visits & Pinewood Kickoff',
        demoHook5Min: 'Show how AOL dens transition to patrol method before January/February crossover.',
        tableExercise10Min: 'Match every Pack’s AOL den with 2 local Frontier Troop visit dates.',
        takeHomeAction: ' distribute Pinewood car kits with clear rules and inclusive family build clinics.',
      },
      'Scouts BSA': {
        title: 'Hosting High-Energy AOL Open Houses & Campout Visits',
        demoHook5Min: 'Youth-run fire-building & first-aid stations beat adult slide decks every time.',
        tableExercise10Min: 'Script a 45-minute AOL visit where Troop Guides lead youth and SM/CC answer parent Q&A.',
        takeHomeAction: 'Send formal AOL Open House invitations to nearby Frontier Cubmasters.',
      },
      'Committee/COR': {
        title: 'Annual Chartered Organization Executive Visit & Common Renewal Readiness',
        demoHook5Min: 'How to deliver a 10-minute Good Turn impact report to your Pastor or Institutional Head.',
        tableExercise10Min: 'Triage expiring memberships, stuck renewals, and Feb 2028 common-cycle planning.',
        takeHomeAction: 'Schedule IH/COR annual charter agreement meeting and Scout Sunday date.',
      },
      Outdoor: {
        title: 'First Aid Meet Prep: Hurry Cases, Splinting & Patrol Triage',
        demoHook5Min: 'Hands-on patrol triage drill: scene safety, primary survey, and shock management.',
        tableExercise10Min: 'Build weekly 15-minute First Aid skill relays into November/December meetings.',
        takeHomeAction: 'Register patrols for Frontier District First Aid Meet & Klondike Derby.',
      },
    },
  },
  {
    monthKey: 'dec',
    monthLabel: 'December — Winter Fellowship, Klondike Sleds & Year-End Gratitude',
    coreTheme: ' Volunteer Appreciation, Cold-Weather Safety & No-Lapse Renewals',
    tracks: {
      Cub: {
        title: 'Indoor Winter Den Energy: Pinewood Build Clinics & Holiday Good Turns',
        demoHook5Min: 'Keep basement meetings moving with 10-minute hands-on stations and active games.',
        tableExercise10Min: 'Share local nursing-home, food-pantry, or chartered-org holiday service projects.',
        takeHomeAction: 'Confirm weigh-in team and track setup volunteers for January Pinewood Derby.',
      },
      'Scouts BSA': {
        title: 'Klondike Sled Inspection & Patrol Cold-Weather Leadership',
        demoHook5Min: 'Walk through the 10-Essentials sled checklist, tow-rope/brake safety, and dry-glove kits.',
        tableExercise10Min: 'How patrols divide Klondike station prep so older Scouts coach first-year Scouts.',
        takeHomeAction: 'Complete pre-Klondike sled inspection and confirm station volunteer mayors.',
      },
      'Committee/COR': {
        title: 'Zero-Lapse Membership Cutover & Volunteer Thank-You Notes',
        demoHook5Min: 'Verify Dec 31 / Jan 1 active registration rules so zero youth or leaders drop off roster.',
        tableExercise10Min: 'Draft personal thank-you notes for Den Leaders, ASMs, and business sponsors.',
        takeHomeAction: 'Confirm 100% active adult registration & YPT before January events.',
      },
      Outdoor: {
        title: '2027 Winter GTSS: Windchill, Warming Rotations & Carbon-Monoxide Safety',
        demoHook5Min: 'C.O.L.D. layering acronym + strict ban on fuel-burning heaters inside tents.',
        tableExercise10Min: 'Review hypothermia early warning signs and hot-broth hydration intervals.',
        takeHomeAction: 'Brief all winter campout adults on 2027 GTSS cold-weather & cabin CO rules.',
      },
    },
  },
  {
    monthKey: 'jan',
    monthLabel: 'January — Klondike Derby, Pinewood Derby & 2027 Policy Updates',
    coreTheme: 'Winter Flagship Events & January 1 Policy Redlines',
    tracks: {
      Cub: {
        title: 'Stress-Free Pinewood Derby Race Day & Sportsmanship Awards',
        demoHook5Min: 'Pit-pass check-in, dry-graphite station, and non-speed awards that celebrate every Cub.',
        tableExercise10Min: 'Troubleshoot race-day bottlenecks and keep heats under 2 hours for Lion families.',
        takeHomeAction: 'Promote summer Cub Day Camp / Resident Camp dates during Pinewood intermission.',
      },
      'Scouts BSA': {
        title: '2027 Advancement Grandfathering & Meaningful Boards of Review',
        demoHook5Min: 'Review Jan 1, 2027 GTA 7.0.4.3 grandfathering and non-retesting Board of Review spirit.',
        tableExercise10Min: 'Share favorite open-ended Board of Review questions that celebrate growth.',
        takeHomeAction: 'Brief advancement chairs and committee BOR members on 2027 GTA updates.',
      },
      'Committee/COR': {
        title: 'Scout Sunday / Sabbath & Chartered Partner Appreciation Planning',
        demoHook5Min: 'Coordinate youth color guard, greeters, and a 2-minute unit thank-you presentation.',
        tableExercise10Min: 'Plan a visible facility stewardship workday for your church or civic hall.',
        takeHomeAction: 'Confirm February Scout Sunday participation with Institutional Head & COR.',
      },
      Outdoor: {
        title: 'Klondike Station Mayor Briefing, FRS Radio Net & Score Relay',
        demoHook5Min: '100-point rubric (Patrol Method, Tech Skill, Spirit, Safety/Gear) & QR score relay.',
        tableExercise10Min: 'Assign warming stations, emergency vehicle access, and dead-zone radio relays.',
        takeHomeAction: 'Verify station gear bins and 2-deep adult coverage across all Klondike lanes.',
      },
    },
  },
  {
    monthKey: 'feb',
    monthLabel: 'February — Blue & Gold, AOL Crossover & Scout Sunday',
    coreTheme: 'Celebrating Scouting’s Birthday & Seamless Troop Bridging',
    tracks: {
      Cub: {
        title: 'Memorable Blue & Gold Banquets & my.scouting Online AOL Transfers',
        demoHook5Min: 'Keep ceremonies youth-centered and execute clean online my.scouting transfers (no re-app!).',
        tableExercise10Min: 'How do we follow up with undecided AOL families so zero youth drop at crossover?',
        takeHomeAction: 'Complete online my.scouting Pack-to-Troop transfers for every bridging AOL.',
      },
      'Scouts BSA': {
        title: 'First 30 Days in the Troop: New-Scout Patrols vs. Blended Patrols & HMSR Signups',
        demoHook5Min: 'Assign trained Troop Guides + ASM advisor so bridged Scouts attend HMSR Summer Camp.',
        tableExercise10Min: 'Walk new crossover parents through separate adult/youth tenting & patrol method.',
        takeHomeAction: 'Collect early-bird HMSR Summer Camp deposits from newly bridged families.',
      },
      'Committee/COR': {
        title: 'HMSR Camperships, AHMR Part C Physical Lead-Times & Spring Fundraising',
        demoHook5Min: 'Start Part C physician appointments in February/March before May/June clinic rush.',
        tableExercise10Min: 'Share campership communication tips that preserve family dignity and privacy.',
        takeHomeAction: 'Distribute blank AHMR Parts A, B & C forms and camp deposit dates this month.',
      },
      Outdoor: {
        title: 'Spring Shakedown Hikes & New-Scout 10-Essentials Check',
        demoHook5Min: 'Loaner gear closet tips so new families never feel forced to buy expensive gear on day 1.',
        tableExercise10Min: 'Plan an April beginner-friendly campout focused on Tenderfoot/Second Class campcraft.',
        takeHomeAction: 'Inspect unit tents, stoves, and patrol boxes coming out of winter storage.',
      },
    },
  },
  {
    monthKey: 'mar',
    monthLabel: 'March — Spring Campouts, Youth Leadership & Conservation',
    coreTheme: 'Spring Elections, Trail Stewardship & Older-Scout Retention',
    tracks: {
      Cub: {
        title: 'Spring Cub Hook: Fishing, Raingutter Regatta & Rising-AOL Patrol Transition',
        demoHook5Min: 'Move Webelos into rising-AOL patrol leadership as soon as older AOLs bridge.',
        tableExercise10Min: 'Plan 3 outdoor spring den meetings outside the church basement.',
        takeHomeAction: 'Recruit at least 1 additional parent for spring BALOO outdoor training.',
      },
      'Scouts BSA': {
        title: 'Keeping 14–17 Year-Old Scouts Engaged: High Adventure, OA & Youth Teaching',
        demoHook5Min: 'Give older Scouts real authority: trek planning, Venture patrols, Instructor & Den Chief roles.',
        tableExercise10Min: 'Design an older-Scout outpost or backpacking track alongside first-year campouts.',
        takeHomeAction: 'Hold spring youth elections and run spring ILST refresher.',
      },
      'Committee/COR': {
        title: 'Key-3 Succession Bench & Recruiting Next Fall’s Den/Committee Leads Now',
        demoHook5Min: 'Spring—not August—is when outgoing leaders should shadow incoming successors.',
        tableExercise10Min: 'Identify any Key-3 or Den Leader whose youngest Scout bridges within 12 months.',
        takeHomeAction: 'Pair 1 apprentice co-leader with every graduating key volunteer.',
      },
      Outdoor: {
        title: 'Spring Conservation Good Turns & Trail/Campsite Safety',
        demoHook5Min: 'Coordinate tool safety, age-appropriate hand tools (2027 matrix), and ranger projects.',
        tableExercise10Min: 'Match units with HMSR, Nolde Forest, French Creek, or chartered-org workdays.',
        takeHomeAction: 'Log spring conservation hours in Scoutbook Plus.',
      },
    },
  },
  {
    monthKey: 'apr',
    monthLabel: 'April — Spring Camporee, Swim Checks & HMSR Merit Badge Prep',
    coreTheme: 'Outdoor Momentum & Summer Camp Final Countdown',
    tracks: {
      Cub: {
        title: 'BALOO Family Campout Playbook: Campfire, Skits & Parent Tenting Rules',
        demoHook5Min: 'Review 2027 Cub overnight rules: council-approved site, BALOO lead, parent/child tenting rules.',
        tableExercise10Min: 'Build a simple Saturday family campout menu where parents help cook.',
        takeHomeAction: 'Confirm spring Pack family campout site permit and BALOO coverage.',
      },
      'Scouts BSA': {
        title: 'HMSR Merit Badge Selection Coaching (Balanced Fun + Trailblazer, Zero Burnout)',
        demoHook5Min: 'Help first-year Scouts mix Trailblazer with fun handicraft/aquatics time and patrol free time.',
        tableExercise10Min: 'Coordinate partial-week adult 2-deep & female-overnight camp coverage rotations.',
        takeHomeAction: 'Lock in 7-day HMSR adult two-deep coverage matrix.',
      },
      'Committee/COR': {
        title: 'AHMR Medical Binder Audit & Medication Lockbox Protocol',
        demoHook5Min: 'Privacy-locked binder audit: Parts A/B/C signed, tetanus current, double-locked med storage.',
        tableExercise10Min: 'Set a May 15 health-form collection night so nobody scrambles on camp Sunday.',
        takeHomeAction: 'Audit youth & adult AHMR Parts A, B, and C counts (counts only, zero digital PII).',
      },
      Outdoor: {
        title: 'Pre-Camp Swim Classification Checks & Safe Swim Defense / Safety Afloat',
        demoHook5Min: 'Doing swim checks before HMSR Sunday saves 2 hours on arrival day.',
        tableExercise10Min: 'Review 2027 Safe Swim Defense, buddy tags, and lightning 30-minute hold rules.',
        takeHomeAction: 'Verify current Safe Swim Defense & Safety Afloat certificates for camp leaders.',
      },
    },
  },
  {
    monthKey: 'may',
    monthLabel: 'May — Annual Program Planning & Spring Recognition',
    coreTheme: 'Youth-Led Annual Calendars & Summertime Pack/Troop Momentum',
    tracks: {
      Cub: {
        title: '3-Event Summertime Pack Calendar (June, July & August Keep Families Connected)',
        demoHook5Min: 'One casual event per summer month (fishing derby, minor-league ballgame, splash hike) boosts retention 25%+.',
        tableExercise10Min: 'Assign a different family host to June, July, and August so Cubmaster gets a break.',
        takeHomeAction: 'Hand every family a printed refrigerator magnet/card with summer + Sept kickoff dates.',
      },
      'Scouts BSA': {
        title: 'SPL-Led Annual Planning Conference & 12-Month Theme Calendar',
        demoHook5Min: 'Scouts vote on 12 monthly outdoor themes while committee checks dates & transport.',
        tableExercise10Min: 'Share top 3 campout destinations your Scouts begged to repeat.',
        takeHomeAction: 'Hold Troop Annual Planning Conference before school lets out.',
      },
      'Committee/COR': {
        title: 'Multi-Year Roll-Forward, Equipment Inventory & Annual Budget Draft',
        demoHook5Min: 'Tie the youth-voted 12-month calendar directly to next year’s fundraising target.',
        tableExercise10Min: 'Review dual-signature unit banking and summer trailer/gear maintenance.',
        takeHomeAction: 'Present draft annual calendar & budget to Chartered Org Representative.',
      },
      Outdoor: {
        title: 'Heat-Index Hydration, Tick/Lyme Prevention & Severe-Weather Drills',
        demoHook5Min: 'Permethrin gear prep, evening tick checks, shade breaks, and 30-minute thunder rule.',
        tableExercise10Min: 'Build a summer camp leader checklist for Sunday check-in through Saturday checkout.',
        takeHomeAction: 'Pack unit first-aid kit, electrolyte packets, and double-locked med box for HMSR.',
      },
    },
  },
  {
    monthKey: 'jun',
    monthLabel: 'June — HMSR Resident Camp, Cub Day Camp & Summer Trails',
    coreTheme: 'Peak Summer Outdoor Adventure & Camp Leader Support',
    tracks: {
      Cub: {
        title: 'Cub Day Camp & Resident Camp Buddy System & Family Carpools',
        demoHook5Min: 'Check no-1-on-1 carpool rules and sun/hydration prep for Cub Day Camp walkers.',
        tableExercise10Min: 'Capture photos (with opt-out respect) for August Join-Scouting display boards.',
        takeHomeAction: 'Check in with every family attending Cub Day Camp or HMSR Cub Adventure.',
      },
      'Scouts BSA': {
        title: 'HMSR Daily Camp Leader Huddle: Homesickness, Hydration & Patrol Spirit',
        demoHook5Min: 'Empower SPL and Patrol Leaders to lead morning campsite inspections and waiters.',
        tableExercise10Min: 'Share gentle, effective coaching tips for first-night homesickness.',
        takeHomeAction: 'Reconcile blue cards / Scoutbook Plus advancements before leaving camp Saturday.',
      },
      'Committee/COR': {
        title: 'Mid-Summer BeAScout & Fall School-Flyer Early Prep',
        demoHook5Min: 'Verify BeAScout lead-response owner while families search summer activities online.',
        tableExercise10Min: 'Draft August school e-flyers before July district submission deadlines.',
        takeHomeAction: 'Test BeAScout pin link and confirm 48-hour new-inquiry reply coverage.',
      },
      Outdoor: {
        title: 'Aquatics, Boating & Afternoon Thunderstorm Safety at Resident Camp',
        demoHook5Min: 'Strict 30-minute lightning hold resets on every thunder clap.',
        tableExercise10Min: 'Coordinate high-adventure shakedown hikes for July/August treks.',
        takeHomeAction: 'Dry and air out all canvas/nylon tents within 48 hours of returning from camp.',
      },
    },
  },
  {
    monthKey: 'jul',
    monthLabel: 'July — Fall Launch Blueprint, Key-3 Huddles & Gear Reset',
    coreTheme: 'Setting Up an Effortless August/September Launch',
    tracks: {
      Cub: {
        title: 'Den Leader Kit Reset & Peer-Recruiter "Bring-a-Buddy" Cards',
        demoHook5Min: 'Give returning Cubs 2 VIP buddy-invite cards for August pack popsicles/rockets night.',
        tableExercise10Min: 'Finalize Den Leader roster and Lion/Tiger orientation host for September.',
        takeHomeAction: 'Confirm school Open House table dates across all local elementaries.',
      },
      'Scouts BSA': {
        title: 'Post-HMSR Court of Honor & Fall PLC Kickoff Retreat',
        demoHook5Min: 'Celebrate summer camp achievements while memories are fresh and invite feeder AOLs.',
        tableExercise10Min: 'Outline fall patrol competitions and September beginner shakeout campout.',
        takeHomeAction: 'Schedule August PLC retreat and confirm Den Chief placements with neighboring Packs.',
      },
      'Committee/COR': {
        title: 'Facility Walkthrough, Key Custody Audit & Insurance / Charter Calendar Check',
        demoHook5Min: 'Confirm fall meeting room dates with church/school office before August calendar lock.',
        tableExercise10Min: 'Verify 2-deep adult coverage and YPT renewals expiring in Q3/Q4.',
        takeHomeAction: 'Send fall meeting schedule & room-care commitment to Chartered Partner.',
      },
      Outdoor: {
        title: 'Quartermaster Trailer Service, Stove Maintenance & First-Aid Restock',
        demoHook5Min: 'Youth Quartermaster + ASM trailer inspection: tires, lights, hoses, and restocked gauze.',
        tableExercise10Min: 'Lock in fall/winter cabin and campsite reservations 6 months out.',
        takeHomeAction: 'Complete PA trailer inspection check and restock unit first-aid kits.',
      },
    },
  },
] as const;

// ============================================================================
// WAVES 11–14: 2027 POLICY & GTSS / GTA REFEREE RULINGS (INDEXED IN GLOBAL SEARCH)
// ============================================================================

export interface Wave11To14PolicyRuling {
  id: string;
  waveBadge: string;
  domainBadge: string;
  topicTitle: string;
  verdictBadge: string;
  ruleSummary: string;
  fieldChecklist: string[];
  citation: string;
}

export const PATROL_CUB_RT_FUNDRAISING_2027_RULINGS: readonly Wave11To14PolicyRuling[] = [
  {
    id: 'w11-por-tenure',
    waveBadge: '2027 Youth POR',
    domainBadge: 'GTA 4.2.3.4',
    topicTitle: 'Youth Positions of Responsibility (POR) & Star/Life/Eagle Tenure',
    verdictBadge: 'APPROVED POR LIST ONLY',
    ruleSummary:
      'Star, Life, and Eagle require active service in an approved Handbook Position of Responsibility after earning the prior rank (or a Scoutmaster-assigned leadership project for Star/Life—never Eagle). Once a youth holds the position and expectations are coached, tenure cannot be retroactively revoked at the end if adults never mentored along the way.',
    fieldChecklist: [
      'Coach expectations up front with ILST & ASM mentor check-ins—no surprise disqualifications at BOR.',
      'Eagle POR must come from the official Eagle-qualifying POR list (Assistant Patrol Leader does NOT count).',
      'Non-overlapping tenure counts across multiple positions within the current rank period.',
    ],
    citation: '2027 Guide to Advancement §4.2.3.4 (Positions of Responsibility)',
  },
  {
    id: 'w11-bor-rules',
    waveBadge: '2027 Board of Review',
    domainBadge: 'GTA 8.0.1',
    topicTitle: 'Scouts BSA Boards of Review — Composition & Non-Retesting Rule',
    verdictBadge: '3–6 COMMITTEE • NO RETESTING',
    ruleSummary:
      'Boards of Review for Tenderfoot through Life consist of 3 to 6 registered Unit Committee members at least 21 years old. The Scoutmaster, Assistant Scoutmasters, and the Scout’s parents/guardians may NOT serve on the board or sit in as observers (unless parent insists per GTA 8.0.1.0). A BOR is a encouraging review of the Scout’s experience—not a skill retest.',
    fieldChecklist: [
      '3 to 6 Committee Members (21+); SM/ASMs never sit on the Board of Review.',
      'Strict two-deep / barriers to abuse: keep door window visible or open in sight of other adults.',
      'Never require uniform perfection or re-tying knots already signed off.',
    ],
    citation: '2027 Guide to Advancement §8.0.1 & 2027 GTSS Barriers to Abuse',
  },
  {
    id: 'w12-lion-tiger-partner',
    waveBadge: '2027 Lion & Tiger',
    domainBadge: 'Cub GTSS',
    topicTitle: 'Lion & Tiger Adult Partner Mandatory Attendance & Overnight Rules',
    verdictBadge: '1:1 ADULT PARTNER REQUIRED',
    ruleSummary:
      'Every Lion (Kindergarten) and Tiger (1st Grade) Cub Scout MUST be accompanied at all den meetings, pack meetings, outings, and campouts by their own Adult Partner (parent/guardian or BSA-registered adult living in the same household). Lions may participate in Pack family campouts at council-approved locations under BALOO-trained leadership.',
    fieldChecklist: [
      'Adult Partner attends every Lion and Tiger activity side-by-side with their youth.',
      'Use shared-leadership rotation so each Adult Partner co-hosts 1 adventure with the Den Leader.',
      'Youth only tent with their own parent/legal guardian (or age-appropriate youth rules); never an unrelated adult.',
    ],
    citation: '2027 Guide to Safe Scouting — Cub Scout Camping & Adult Supervision',
  },
  {
    id: 'w12-den-leader-chief',
    waveBadge: '2027 Den Leaders & Den Chiefs',
    domainBadge: 'SAFEguarding',
    topicTitle: 'Den Leader Two-Deep Supervision & Den Chief Youth Status',
    verdictBadge: '2 REGISTERED ADULTS 21+ • DEN CHIEF = YOUTH',
    ruleSummary:
      'Every Cub den meeting and activity requires two registered adult leaders 21+ (or one registered leader 21+ and a participating Scout’s parent/guardian, while the overall Pack activity maintains two registered 21+ leaders). A Scouts BSA Den Chief is a YOUTH leader—never counted toward adult two-deep supervision and must follow youth-on-youth age-gap tenting & no-1-on-1 barriers.',
    fieldChecklist: [
      'Complete SAFEguarding Youth (YPT) prior to registration and Den Leader position training within 30 days.',
      'Den Chiefs wear Scouts BSA uniform + Den Chief cord and are mentored by both Den Leader and ASM.',
      'Den Chiefs never supervise Cubs alone without adult two-deep presence.',
    ],
    citation: '2027 Guide to Safe Scouting — Leadership Requirements & Den Chief Service',
  },
  {
    id: 'w13-rt-commissioner-standards',
    waveBadge: '2027 Roundtable & UC',
    domainBadge: 'Unit Service',
    topicTitle: 'Commissioner Collaborative Coaching & Confidential Unit Care',
    verdictBadge: 'COACH • NEVER COMMAND • KEEP PRIVATE',
    ruleSummary:
      'Unit Commissioners and Roundtable Commissioners serve as collaborative coaches and friends of the unit—never inspectors or commanders. Unit Leaders set their own Unit Service Plan goals, and sensitive internal unit struggles stay strictly confidential between the UC, District Commissioner, and District Executive—never aired at Roundtable tables or public handouts.',
    fieldChecklist: [
      'Keep general Roundtable announcements crisp (<10 min) so 75%+ of time goes to hands-on breakouts & fellowship.',
      'Log supportive, factual unit contacts in my.scouting Commissioner Tools; keep sensitive struggle notes private.',
      'Greet every first-time Roundtable leader personally and connect them with their assigned UC.',
    ],
    citation: 'Scouting America Commissioner Fieldbook & Roundtable Support Manual (2027)',
  },
  {
    id: 'w14-money-earning-34427',
    waveBadge: '2027 Unit Fundraising',
    domainBadge: 'Form 34427',
    topicTitle: 'Unit Money-Earning Application (Form 34427) & Commercial Booth Uniforms',
    verdictBadge: 'COUNCIL APPROVAL 14+ DAYS PRIOR',
    ruleSummary:
      'All unit fundraisers outside council-sponsored product sales (popcorn/camp cards) require an approved Unit Money-Earning Application submitted to the council service center after Chartered Org and Unit Committee approval. Products/services must offer real value for price; Scouts may wear the official uniform ONLY during approved unit money-earning projects—never to solicit donations or endorse commercial businesses.',
    fieldChecklist: [
      'Obtain Chartered Org + Committee sign-off and submit Form 34427 to Hawk Mountain Council 14+ days ahead.',
      'Sell a real product or service (donuts, coffee, bake sale, car wash)—never ask for direct cash donations in uniform.',
      'Maintain two-deep 21+ registered adults and dual-adult cash counting at every storefront or pickup shift.',
    ],
    citation: 'Scouting America Unit Money-Earning Application (Form 34427) & Rules and Regulations',
  },
  {
    id: 'w14-no-raffles-isa',
    waveBadge: '2027 Raffles & Tax Rules',
    domainBadge: 'Fiscal Policy',
    topicTitle: 'Prohibition on Raffles / Lotteries & Individual Scout Account (ISA) Rules',
    verdictBadge: 'NO RAFFLES / 50-50s • UNIT-OWNED FUNDS',
    ruleSummary:
      'Raffles, 50/50 drawings, bingo-for-cash, sports pools, and games of chance are strictly prohibited for Scouting units under Scouting America national fiscal rules, even if permitted locally for charities. All raised funds belong to the Chartered Organization for the unit as a whole; per IRS private-benefit rules, fundraising credits cannot be paid out as cash or transferred outside Scouting.',
    fieldChecklist: [
      'Trivia Night / Banquet door prizes may be awarded free with admission, but NEVER sell separate raffle or 50/50 tickets.',
      'Deposit all proceeds into the two-signature unit bank account under the Chartered Org EIN.',
      'Ensure business hosts receive prompt thank-you notes without issuing improper personal tax-deduction receipts for goods purchased.',
    ],
    citation: 'Scouting America Fiscal Policies and Procedures for BSA Units (2027 Revision)',
  },
] as const;

// ============================================================================
// WAVE 11 (v7.1.0): TROOP PATROL METHOD COACHING & YOUTH PLC MENTORING
// ============================================================================

export function createEmptyTroopPatrolMethodPlan(
  unitId: string
): TroopPatrolMethodCoachingPlan {
  return {
    unitId,
    plcYouthLedScore: 0,
    monthlyPlcHeldWithWrittenAgenda: false,
    annualYouthPlanningConferenceLedBySpl: false,
    nextYouthElectionDate: '',
    ilstDeliveredWithin45Days: false,
    trainedYouthLeadersCount: 0,
    activePatrolsCount: 0,
    patrolsWithFlagsAndYellsCount: 0,
    patrolMenuAndCampcraftAutonomyVerified: false,
    coachingObservationNote: '',
  };
}

export function createDefaultSeason2Wave11Operations(): Season2Wave11OperationsState {
  const troopPatrolCoachingByTroop: Record<string, TroopPatrolMethodCoachingPlan> = {};
  for (const spec of PATROL_COACHING_TROOP_SPECS) {
    troopPatrolCoachingByTroop[spec.unitId] = createEmptyTroopPatrolMethodPlan(spec.unitId);
  }
  const troop377AsmCoachingMatrix: Troop377AsmCoachingAssignment[] =
    TROOP_377_DEFAULT_ADULT_TEAM.map((adult) => ({
      id: `asm-coach-${adult.id}`,
      adultName: adult.name,
      mentoredYouthPorOrPatrolArea: '',
      nextScoutmasterMinuteDate: '',
      minuteThemeNote: '',
      updatedAt: '',
    }));

  return {
    troopPatrolCoachingByTroop,
    troop377AsmCoachingMatrix,
    rtScoutsBsaPlcClinic: {
      clinicFocusTopic: '',
      facilitatorAdult: '',
      plcAgendaTemplateHandoutReady: false,
      ilstQuickStartGuideReady: false,
      olderScoutHighAdventureRetentionHookReady: false,
      clinicTakeawayNote: '',
    },
  };
}

export function resolveSeason2Wave11Operations(
  state: FieldhouseState
): Season2Wave11OperationsState {
  const base = createDefaultSeason2Wave11Operations();
  const raw = state.season2Wave11Operations;
  if (!raw) return base;

  const troopPatrolCoachingByTroop: Record<string, TroopPatrolMethodCoachingPlan> = {
    ...base.troopPatrolCoachingByTroop,
  };
  for (const spec of PATROL_COACHING_TROOP_SPECS) {
    const incoming = raw.troopPatrolCoachingByTroop?.[spec.unitId];
    if (incoming) {
      troopPatrolCoachingByTroop[spec.unitId] = {
        ...base.troopPatrolCoachingByTroop[spec.unitId],
        ...incoming,
        unitId: spec.unitId,
        plcYouthLedScore: Math.max(0, Math.min(5, Number(incoming.plcYouthLedScore) || 0)),
        trainedYouthLeadersCount: Math.max(0, Number(incoming.trainedYouthLeadersCount) || 0),
        activePatrolsCount: Math.max(0, Number(incoming.activePatrolsCount) || 0),
        patrolsWithFlagsAndYellsCount: Math.max(
          0,
          Number(incoming.patrolsWithFlagsAndYellsCount) || 0
        ),
      };
    }
  }

  const asmRoster =
    Array.isArray(raw.troop377AsmCoachingMatrix) && raw.troop377AsmCoachingMatrix.length > 0
      ? raw.troop377AsmCoachingMatrix
      : base.troop377AsmCoachingMatrix;

  return {
    troopPatrolCoachingByTroop,
    troop377AsmCoachingMatrix: asmRoster,
    rtScoutsBsaPlcClinic: {
      ...base.rtScoutsBsaPlcClinic,
      ...(raw.rtScoutsBsaPlcClinic || {}),
    },
  };
}

export interface TroopPatrolCoachingSummary {
  troopRows: {
    unitId: string;
    badgeLabel: string;
    displayName: string;
    roleContext: string;
    plan: TroopPatrolMethodCoachingPlan;
    readinessChecksPassed: number; // 0..5
    youthLedTierLabel: string;
  }[];
  youthLedStrongTroopsCount: number; // score >= 4 & monthly PLC
  ilstCompletedTroopsCount: number;
  patrolAutonomyTroopsCount: number;
  asmAssignedRolesCount: number;
  asmMinutesScheduledCount: number;
  rtPlcClinicReadyCount: number; // 0..3
  compactBadge: string;
}

export function evaluateTroopPatrolMethodPortfolio(
  state: FieldhouseState
): TroopPatrolCoachingSummary {
  const s2w11 = resolveSeason2Wave11Operations(state);
  let youthLedStrongTroopsCount = 0;
  let ilstCompletedTroopsCount = 0;
  let patrolAutonomyTroopsCount = 0;

  const troopRows = PATROL_COACHING_TROOP_SPECS.map((spec) => {
    const plan =
      s2w11.troopPatrolCoachingByTroop[spec.unitId] ||
      createEmptyTroopPatrolMethodPlan(spec.unitId);
    const checks = [
      plan.plcYouthLedScore >= 4,
      plan.monthlyPlcHeldWithWrittenAgenda,
      plan.annualYouthPlanningConferenceLedBySpl,
      plan.ilstDeliveredWithin45Days,
      plan.patrolMenuAndCampcraftAutonomyVerified,
    ].filter(Boolean).length;

    if (plan.plcYouthLedScore >= 4 && plan.monthlyPlcHeldWithWrittenAgenda) {
      youthLedStrongTroopsCount += 1;
    }
    if (plan.ilstDeliveredWithin45Days) {
      ilstCompletedTroopsCount += 1;
    }
    if (plan.patrolMenuAndCampcraftAutonomyVerified) {
      patrolAutonomyTroopsCount += 1;
    }

    const youthLedTierLabel =
      plan.plcYouthLedScore === 0
        ? 'Unscored'
        : plan.plcYouthLedScore >= 4
          ? `${plan.plcYouthLedScore}/5 Youth-Led ✓`
          : plan.plcYouthLedScore === 3
            ? '3/5 Shared Transition'
            : `${plan.plcYouthLedScore}/5 Adult-Heavy`;

    return {
      unitId: spec.unitId,
      badgeLabel: spec.badgeLabel,
      displayName: spec.displayName,
      roleContext: spec.roleContext,
      plan,
      readinessChecksPassed: checks,
      youthLedTierLabel,
    };
  });

  const asmAssignedRolesCount = s2w11.troop377AsmCoachingMatrix.filter(
    (a) => a.mentoredYouthPorOrPatrolArea.trim().length > 0
  ).length;
  const asmMinutesScheduledCount = s2w11.troop377AsmCoachingMatrix.filter(
    (a) => a.nextScoutmasterMinuteDate.trim().length > 0 || a.minuteThemeNote.trim().length > 0
  ).length;

  const clinic = s2w11.rtScoutsBsaPlcClinic;
  const rtPlcClinicReadyCount = [
    clinic.plcAgendaTemplateHandoutReady,
    clinic.ilstQuickStartGuideReady,
    clinic.olderScoutHighAdventureRetentionHookReady,
  ].filter(Boolean).length;

  return {
    troopRows,
    youthLedStrongTroopsCount,
    ilstCompletedTroopsCount,
    patrolAutonomyTroopsCount,
    asmAssignedRolesCount,
    asmMinutesScheduledCount,
    rtPlcClinicReadyCount,
    compactBadge: `PLC ${youthLedStrongTroopsCount}/3 • ILST ${ilstCompletedTroopsCount}/3`,
  };
}

/**
 * Generates a collaborative, confidentiality-safe Patrol Method & PLC coaching brief.
 * NEVER reads or outputs confidentialCoachingNote or commissionerPrivateNotes!
 */
export function buildTroopPlcCoachingBriefText(
  state: FieldhouseState,
  targetTroopId?: string
): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const evalRes = evaluateTroopPatrolMethodPortfolio(state);
  const s2w11 = resolveSeason2Wave11Operations(state);
  const scopedRows = targetTroopId
    ? evalRes.troopRows.filter((r) => r.unitId === targetTroopId)
    : evalRes.troopRows;

  const lines: string[] = [
    `FRONTIER DISTRICT TROOP PATROL METHOD & YOUTH PLC COACHING BRIEF`,
    `Prepared by: ${profile.name} (${profile.district})`,
    '',
  ];

  for (const r of scopedRows) {
    const p = r.plan;
    lines.push(`${r.displayName.toUpperCase()} — ${r.roleContext}:`);
    lines.push(
      `• Youth-Led PLC Balance: ${r.youthLedTierLabel} | Monthly Written PLC: ${p.monthlyPlcHeldWithWrittenAgenda ? 'Yes' : 'Goal'} | SPL Annual Plan: ${p.annualYouthPlanningConferenceLedBySpl ? 'Yes' : 'Goal'}`
    );
    lines.push(
      `• Elections & ILST: Next Election ${p.nextYouthElectionDate || 'TBD'} | ILST <=45d: ${p.ilstDeliveredWithin45Days ? 'Completed ✓' : 'Pending'} | Trained Youth Leaders: ${p.trainedYouthLeadersCount}`
    );
    lines.push(
      `• Patrol Spirit & Autonomy: ${p.patrolsWithFlagsAndYellsCount}/${p.activePatrolsCount} Patrols w/ Flags & Yells | Menu/Campcraft Autonomy: ${p.patrolMenuAndCampcraftAutonomyVerified ? 'Verified ✓' : 'In Progress'}`
    );
    if (p.coachingObservationNote.trim()) {
      lines.push(`• Collaborative Coaching Focus: ${p.coachingObservationNote.trim()}`);
    }
    lines.push('');
  }

  if (!targetTroopId || targetTroopId === 'troop-377') {
    lines.push(`TROOP 377F ASM MENTORING & SCOUTMASTER MINUTE MATRIX:`);
    for (const asm of s2w11.troop377AsmCoachingMatrix) {
      const area = asm.mentoredYouthPorOrPatrolArea.trim() || 'Unassigned POR/Patrol Area';
      const minSuffix =
        asm.nextScoutmasterMinuteDate || asm.minuteThemeNote
          ? ` | SM Minute: ${[asm.nextScoutmasterMinuteDate, asm.minuteThemeNote].filter(Boolean).join(' — ')}`
          : '';
      lines.push(`• ${asm.adultName}: ${area}${minSuffix}`);
    }
    lines.push('');
  }

  lines.push(
    `(Collaborative Patrol Method summary — aggregate counts & youth POR titles only, zero Youth PII & zero confidential unit struggle notes.)`
  );
  return lines.join('\n');
}

// ============================================================================
// WAVE 12 (v7.2.0): DEN LEADER ONBOARDING & LION/TIGER FAMILY ACTIVATION
// ============================================================================

export function createEmptyPackDenOnboardingPlan(
  unitId: string
): PackDenOnboardingAndActivationPlan {
  return {
    unitId,
    newDenLeadersOnboardingCount: 0,
    safeguardingAndDenLeaderTraining30dDone: false,
    denLeaderResourcesAndFirstTwoMeetingsReady: false,
    lionFamiliesCount: 0,
    tigerFamiliesCount: 0,
    sharedAdventureHostRotationPublished: false,
    pinewoodWeighInMicroLead: '',
    snackCoordinatorMicroLead: '',
    blueAndGoldDecorMicroLead: '',
    campfireSongMicroLead: '',
    denChiefsRequestedCount: 0,
    denChiefsTrainedAndPairedCount: 0,
    partnerTroopCode: '',
  };
}

export function createDefaultSeason2Wave12Operations(): Season2Wave12OperationsState {
  const packDenActivationByPack: Record<string, PackDenOnboardingAndActivationPlan> = {};
  for (const spec of DEN_ACTIVATION_PACK_SPECS) {
    packDenActivationByPack[spec.unitId] = createEmptyPackDenOnboardingPlan(spec.unitId);
  }
  return {
    packDenActivationByPack,
    rtNewCubLeaderHuddle: {
      huddleHostAdult: '',
      firstTimeCubLeadersWelcomedCount: 0,
      bobcatAndAdventureLoopDemoReady: false,
      twoDeepAndLionTigerPartnerBriefed: false,
      buddyCommissionerPaired: false,
      welcomeScriptCustomNote: '',
    },
  };
}

export function resolveSeason2Wave12Operations(
  state: FieldhouseState
): Season2Wave12OperationsState {
  const base = createDefaultSeason2Wave12Operations();
  const raw = state.season2Wave12Operations;
  if (!raw) return base;

  const packDenActivationByPack: Record<string, PackDenOnboardingAndActivationPlan> = {
    ...base.packDenActivationByPack,
  };
  for (const spec of DEN_ACTIVATION_PACK_SPECS) {
    const incoming = raw.packDenActivationByPack?.[spec.unitId];
    if (incoming) {
      packDenActivationByPack[spec.unitId] = {
        ...base.packDenActivationByPack[spec.unitId],
        ...incoming,
        unitId: spec.unitId,
        newDenLeadersOnboardingCount: Math.max(
          0,
          Number(incoming.newDenLeadersOnboardingCount) || 0
        ),
        lionFamiliesCount: Math.max(0, Number(incoming.lionFamiliesCount) || 0),
        tigerFamiliesCount: Math.max(0, Number(incoming.tigerFamiliesCount) || 0),
        denChiefsRequestedCount: Math.max(0, Number(incoming.denChiefsRequestedCount) || 0),
        denChiefsTrainedAndPairedCount: Math.max(
          0,
          Number(incoming.denChiefsTrainedAndPairedCount) || 0
        ),
      };
    }
  }

  return {
    packDenActivationByPack,
    rtNewCubLeaderHuddle: {
      ...base.rtNewCubLeaderHuddle,
      ...(raw.rtNewCubLeaderHuddle || {}),
      firstTimeCubLeadersWelcomedCount: Math.max(
        0,
        Number(raw.rtNewCubLeaderHuddle?.firstTimeCubLeadersWelcomedCount) || 0
      ),
    },
  };
}

export interface PackDenOnboardingSummary {
  packRows: {
    unitId: string;
    badgeLabel: string;
    displayName: string;
    defaultPartnerTroopHint: string;
    plan: PackDenOnboardingAndActivationPlan;
    microRolesFilledCount: number; // 0..4
    onboarding30dReady: boolean;
  }[];
  packsOnboarding30dReadyCount: number; // 0..4
  packsLionTigerRotationPublishedCount: number; // 0..4
  totalMicroRolesFilledCount: number; // 0..16
  totalDenChiefsPairedCount: number;
  huddleChecklistReadyCount: number; // 0..3
  compactBadge: string;
}

export function evaluatePackDenOnboardingPortfolio(
  state: FieldhouseState
): PackDenOnboardingSummary {
  const s2w12 = resolveSeason2Wave12Operations(state);
  let packsOnboarding30dReadyCount = 0;
  let packsLionTigerRotationPublishedCount = 0;
  let totalMicroRolesFilledCount = 0;
  let totalDenChiefsPairedCount = 0;

  const packRows = DEN_ACTIVATION_PACK_SPECS.map((spec) => {
    const plan =
      s2w12.packDenActivationByPack[spec.unitId] ||
      createEmptyPackDenOnboardingPlan(spec.unitId);
    const microRolesFilledCount = [
      plan.pinewoodWeighInMicroLead,
      plan.snackCoordinatorMicroLead,
      plan.blueAndGoldDecorMicroLead,
      plan.campfireSongMicroLead,
    ].filter((v) => v.trim().length > 0).length;

    const onboarding30dReady =
      plan.safeguardingAndDenLeaderTraining30dDone &&
      plan.denLeaderResourcesAndFirstTwoMeetingsReady;

    if (onboarding30dReady) packsOnboarding30dReadyCount += 1;
    if (plan.sharedAdventureHostRotationPublished) {
      packsLionTigerRotationPublishedCount += 1;
    }
    totalMicroRolesFilledCount += microRolesFilledCount;
    totalDenChiefsPairedCount += plan.denChiefsTrainedAndPairedCount;

    return {
      unitId: spec.unitId,
      badgeLabel: spec.badgeLabel,
      displayName: spec.displayName,
      defaultPartnerTroopHint: spec.defaultPartnerTroopHint,
      plan,
      microRolesFilledCount,
      onboarding30dReady,
    };
  });

  const hud = s2w12.rtNewCubLeaderHuddle;
  const huddleChecklistReadyCount = [
    hud.bobcatAndAdventureLoopDemoReady,
    hud.twoDeepAndLionTigerPartnerBriefed,
    hud.buddyCommissionerPaired,
  ].filter(Boolean).length;

  return {
    packRows,
    packsOnboarding30dReadyCount,
    packsLionTigerRotationPublishedCount,
    totalMicroRolesFilledCount,
    totalDenChiefsPairedCount,
    huddleChecklistReadyCount,
    compactBadge: `Dens ${packsOnboarding30dReadyCount}/4 • Micro ${totalMicroRolesFilledCount}/16`,
  };
}

/**
 * Generates a collaborative Cub Pack Den Leader Onboarding & Lion/Tiger Activation brief.
 * Strictly sanitized — zero Youth PII & zero confidential unit coaching notes.
 */
export function buildPackDenOnboardingBriefText(
  state: FieldhouseState,
  targetPackId?: string
): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const evalRes = evaluatePackDenOnboardingPortfolio(state);
  const rows = targetPackId
    ? evalRes.packRows.filter((r) => r.unitId === targetPackId)
    : evalRes.packRows;

  const lines: string[] = [
    `FRONTIER CUB PACK DEN LEADER ONBOARDING & LION/TIGER ACTIVATION PLAN`,
    `Prepared by: ${profile.name}, Unit Commissioner (${profile.district})`,
    '',
  ];

  for (const r of rows) {
    const p = r.plan;
    lines.push(`${r.displayName.toUpperCase()}:`);
    lines.push(
      `• 30-Day New Den Leader Quick-Start: ${p.newDenLeadersOnboardingCount} Onboarding | SAFEguarding + Position Training: ${p.safeguardingAndDenLeaderTraining30dDone ? 'Done ✓' : 'In Progress'} | First 2 Den Plans Ready: ${p.denLeaderResourcesAndFirstTwoMeetingsReady ? 'Ready ✓' : 'Needed'}`
    );
    lines.push(
      `• Lion & Tiger Shared Rotation: ${p.lionFamiliesCount} Lion + ${p.tigerFamiliesCount} Tiger Families | Shared Host Wheel: ${p.sharedAdventureHostRotationPublished ? 'Published ✓' : 'Drafting'}`
    );
    lines.push(
      `• Micro-Volunteer Leads (${r.microRolesFilledCount}/4): Pinewood Weigh-In [${p.pinewoodWeighInMicroLead || 'Open'}] • Snacks [${p.snackCoordinatorMicroLead || 'Open'}] • Blue & Gold Decor [${p.blueAndGoldDecorMicroLead || 'Open'}] • Campfire Songs [${p.campfireSongMicroLead || 'Open'}]`
    );
    lines.push(
      `• Den Chief Pairing: ${p.denChiefsTrainedAndPairedCount}/${p.denChiefsRequestedCount} Trained & Paired | Partner Troop: ${p.partnerTroopCode || r.defaultPartnerTroopHint}`
    );
    lines.push('');
  }

  lines.push(
    `(Collaborative Pack activation sheet — aggregate family counts & adult volunteer roles only, zero Youth PII & zero confidential coaching notes.)`
  );
  return lines.join('\n');
}

export function buildRtNewCubLeaderWelcomeScriptText(state: FieldhouseState): string {
  const s2w12 = resolveSeason2Wave12Operations(state);
  const hud: RtNewCubLeaderHuddlePlan = s2w12.rtNewCubLeaderHuddle;
  const venue = state.roundtable.location || DEFAULT_ROUNDTABLE_LOCATION;
  const host = hud.huddleHostAdult.trim() || resolveActiveProfile(state.profileOverride).name;

  return [
    `15-MINUTE NEW CUB LEADER WELCOME HUDDLE SCRIPT — OLEY ROUNDTABLE`,
    `Venue: ${venue} | Host: ${host} | New Leaders Welcomed: ${hud.firstTimeCubLeadersWelcomedCount}`,
    '',
    `[Minutes 0–3] WARM WELCOME & YOU ARE NOT ALONE:`,
    `• Welcome to Frontier District! Introduce ${host}, RTC Andy Rimby, DE Abby Wertman, and each leader’s Unit Commissioner.`,
    `• Rule #1 of Cub Scouting: Keep It Simple, Make It Fun — hands-on games beat lectures every single week.`,
    '',
    `[Minutes 3–8] FIRST 30 DAYS & LION/TIGER SHARED ROTATION:`,
    `• Verify SAFEguarding Youth (YPT) + my.scouting Den Leader Fast Start, and always maintain 2-deep 21+ leadership.`,
    `• Lion & Tiger Adult Partners attend 1:1 — pass around the Adventure Host Sign-Up Wheel so every family leads 1 night! (${hud.twoDeepAndLionTigerPartnerBriefed ? 'Briefed ✓' : 'Ready to Brief'})`,
    '',
    `[Minutes 8–12] BOBCAT & ADVENTURE LOOP HANDS-ON DEMO:`,
    `• Open 1 two-page Den Leader resource plan: Gathering Game -> 15-min Hands-On Do -> Closing Cubmaster Minute. (${hud.bobcatAndAdventureLoopDemoReady ? 'Props Ready ✓' : 'Prep Props'})`,
    '',
    `[Minutes 12–15] BUDDY COMMISSIONER PAIRING & NEXT FRONTIER EVENT:`,
    `• Pair each new leader with their Unit Commissioner & experienced table buddy (${hud.buddyCommissionerPaired ? 'Paired ✓' : 'Pair Tonight'}).`,
    ...(hud.welcomeScriptCustomNote.trim()
      ? [`• Tonight’s Custom Note: ${hud.welcomeScriptCustomNote.trim()}`]
      : []),
  ].join('\n');
}

// ============================================================================
// WAVE 13 (v7.3.0): OLEY ROUNDTABLE INTERACTIVE TABLE EXERCISES & BREAKOUT LIBRARY
// ============================================================================

export function createDefaultSeason2Wave13Operations(
  todayIso: string = new Date().toISOString().slice(0, 10)
): Season2Wave13OperationsState {
  const monthIdx = Math.max(1, Math.min(12, Number((todayIso || '').slice(5, 7)) || 1)) - 1;
  const monthKeys = [
    'jan',
    'feb',
    'mar',
    'apr',
    'may',
    'jun',
    'jul',
    'aug',
    'sep',
    'oct',
    'nov',
    'dec',
  ];
  return {
    selectedLessonMonthKey: monthKeys[monthIdx] || 'jan',
    selectedLessonTrack: 'Cub',
    completedLessonKeys: [],
    customLessonAdaptationNote: '',
    activeTablePromptTopic: '',
    pulseQuestionText: '',
    pulseResponsesLoggedCount: 0,
    pulseTopActionForAndy: '',
    bullet1ActionAndDate: '',
    bullet2ActionAndDate: '',
    bullet3ActionAndDate: '',
    targetOpeningMinutes: 8,
    firstTimeGreeterAdult: '',
    firstTimeAttendeesCount: 0,
    firstTimeUnitCodes: [],
    nameTagsAndCoffeeReady: false,
  };
}

export function resolveSeason2Wave13Operations(
  state: FieldhouseState,
  todayIso: string = new Date().toISOString().slice(0, 10)
): Season2Wave13OperationsState {
  const base = createDefaultSeason2Wave13Operations(todayIso);
  const raw = state.season2Wave13Operations;
  if (!raw) return base;

  const validTrack: RtBreakoutTrackId = RT_BREAKOUT_TRACKS.includes(
    raw.selectedLessonTrack as RtBreakoutTrackId
  )
    ? (raw.selectedLessonTrack as RtBreakoutTrackId)
    : 'Cub';

  return {
    ...base,
    ...raw,
    selectedLessonTrack: validTrack,
    completedLessonKeys: Array.isArray(raw.completedLessonKeys)
      ? raw.completedLessonKeys.filter(Boolean)
      : [],
    pulseResponsesLoggedCount: Math.max(0, Number(raw.pulseResponsesLoggedCount) || 0),
    targetOpeningMinutes: Math.max(3, Math.min(15, Number(raw.targetOpeningMinutes) || 8)),
    firstTimeAttendeesCount: Math.max(0, Number(raw.firstTimeAttendeesCount) || 0),
    firstTimeUnitCodes: Array.isArray(raw.firstTimeUnitCodes)
      ? Array.from(new Set(raw.firstTimeUnitCodes.filter(Boolean)))
      : [],
  };
}

export interface OleyRtInteractiveSummary {
  activeLesson: RtMonthlyBreakoutLesson;
  activeTrackLesson: {
    title: string;
    demoHook5Min: string;
    tableExercise10Min: string;
    takeHomeAction: string;
  };
  activeLessonCompletionKey: string;
  isActiveLessonCompleted: boolean;
  tableDiscussionPrompts: string[];
  populatedBulletsCount: number; // 0..3
  estimatedOpeningMinutes: number;
  openingUnderTenMinCompliant: boolean;
  pulseQrPayloadText: string;
  firstTimeUnitsCount: number;
  compactBadge: string;
}

export function evaluateOleyRtInteractiveSuite(
  state: FieldhouseState,
  todayIso: string = new Date().toISOString().slice(0, 10)
): OleyRtInteractiveSummary {
  const s2w13 = resolveSeason2Wave13Operations(state, todayIso);
  const activeLesson =
    RT_12_MONTH_BREAKOUT_LESSON_LIBRARY.find(
      (m) => m.monthKey === s2w13.selectedLessonMonthKey
    ) || RT_12_MONTH_BREAKOUT_LESSON_LIBRARY[5]; // Jan default
  const activeTrackLesson = activeLesson.tracks[s2w13.selectedLessonTrack];
  const activeLessonCompletionKey = `${activeLesson.monthKey}:${s2w13.selectedLessonTrack}`;
  const isActiveLessonCompleted = s2w13.completedLessonKeys.includes(
    activeLessonCompletionKey
  );

  const customTopic = s2w13.activeTablePromptTopic.trim();
  const tableDiscussionPrompts = [
    `Round-Robin Win (2 min): What is 1 concrete ${customTopic || activeLesson.coreTheme.toLowerCase()} win your unit pulled off recently?`,
    `Hands-On Table Solve (5 min): ${activeTrackLesson.tableExercise10Min}${customTopic ? ` (Focus: ${customTopic})` : ''}`,
    `30-Day Take-Home Commit (3 min): Which single action (${activeTrackLesson.takeHomeAction}) will each leader bring back to their next unit meeting?`,
  ];

  const bullets = [
    s2w13.bullet1ActionAndDate.trim(),
    s2w13.bullet2ActionAndDate.trim(),
    s2w13.bullet3ActionAndDate.trim(),
  ].filter(Boolean);
  const totalWords = bullets.join(' ').split(/\s+/).filter(Boolean).length;
  // ~130 spoken words/min + 3 min flag opening & welcome
  const estimatedOpeningMinutes = Math.max(
    3,
    Math.min(15, Math.max(s2w13.targetOpeningMinutes, 3 + Math.ceil(totalWords / 110)))
  );
  const openingUnderTenMinCompliant =
    s2w13.targetOpeningMinutes <= 10 && estimatedOpeningMinutes <= 10;

  const pulseQuestion =
    s2w13.pulseQuestionText.trim() ||
    `What 1 topic or resource would help your Frontier unit most at next month's Roundtable?`;
  const rtDate = state.roundtable.nextMeetingDate || todayIso;
  const pulseQrPayloadText = [
    `FRONTIER OLEY ROUNDTABLE — 1-QUESTION PULSE (${rtDate})`,
    `Venue: ${state.roundtable.location || DEFAULT_ROUNDTABLE_LOCATION}`,
    `Question: ${pulseQuestion}`,
    `Reply to RTC Andy Rimby / UC Team before leaving fellowship hall!`,
  ].join('\n');

  return {
    activeLesson,
    activeTrackLesson,
    activeLessonCompletionKey,
    isActiveLessonCompleted,
    tableDiscussionPrompts,
    populatedBulletsCount: bullets.length,
    estimatedOpeningMinutes,
    openingUnderTenMinCompliant,
    pulseQrPayloadText,
    firstTimeUnitsCount: s2w13.firstTimeUnitCodes.length,
    compactBadge: openingUnderTenMinCompliant
      ? `RT <10m ✓ • ${s2w13.completedLessonKeys.length} Lessons`
      : `RT ${estimatedOpeningMinutes}m • Trim Opening`,
  };
}

/**
 * Generates the complete sanitized Oley Roundtable Facilitation & Andy Rimby Recap Packet.
 * NEVER outputs commissionerPrivateNotes or confidentialCoachingNote!
 */
export function buildOleyRtFacilitationPacketText(
  state: FieldhouseState,
  todayIso: string = new Date().toISOString().slice(0, 10)
): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const s2w11 = resolveSeason2Wave11Operations(state);
  const s2w12 = resolveSeason2Wave12Operations(state);
  const s2w13 = resolveSeason2Wave13Operations(state, todayIso);
  const evalRes = evaluateOleyRtInteractiveSuite(state, todayIso);
  const venue = state.roundtable.location || DEFAULT_ROUNDTABLE_LOCATION;

  const bullets = [
    s2w13.bullet1ActionAndDate.trim(),
    s2w13.bullet2ActionAndDate.trim(),
    s2w13.bullet3ActionAndDate.trim(),
  ];

  const lines: string[] = [
    `FRONTIER DISTRICT (05) OLEY ROUNDTABLE FACILITATION & TABLE EXERCISE PACKET`,
    `Venue: ${venue}`,
    `Facilitator: ${profile.name} (with RTC/DC Andy Rimby & DE Abby Wertman)`,
    '',
    `1. OPENING ANNOUNCEMENTS — 3-BULLET DISCIPLINE (${evalRes.estimatedOpeningMinutes} MIN / <=10 MIN TARGET):`,
    `• Bullet 1: ${bullets[0] || '(Set Action + Date + QR/Link #1)'}`,
    `• Bullet 2: ${bullets[1] || '(Set Action + Date + QR/Link #2)'}`,
    `• Bullet 3: ${bullets[2] || '(Set Action + Date + QR/Link #3)'}`,
    '',
    `2. FIRST-TIME ATTENDEE WELCOME & 15-MIN NEW CUB LEADER HUDDLE:`,
    `• Greeter: ${s2w13.firstTimeGreeterAdult || 'Assigned UC Greeter'} | Name Tags & Coffee: ${s2w13.nameTagsAndCoffeeReady ? 'Ready ✓' : 'Prep'}`,
    `• First-Time Leaders Welcomed: ${s2w13.firstTimeAttendeesCount} | Units Checked Off: ${s2w13.firstTimeUnitCodes.length > 0 ? s2w13.firstTimeUnitCodes.join(', ') : 'None logged yet'}`,
    `• New Cub Huddle Host: ${s2w12.rtNewCubLeaderHuddle.huddleHostAdult || profile.name} (${s2w12.rtNewCubLeaderHuddle.firstTimeCubLeadersWelcomedCount} new Cub leaders)`,
    '',
    `3. FEATURED BREAKOUT LESSON (${evalRes.activeLesson.monthLabel} — ${s2w13.selectedLessonTrack.toUpperCase()}):`,
    `• Session: ${evalRes.activeTrackLesson.title}`,
    `• 5-Min Demo Hook: ${evalRes.activeTrackLesson.demoHook5Min}`,
    ...(s2w13.customLessonAdaptationNote.trim()
      ? [`• Oley Room Adaptation: ${s2w13.customLessonAdaptationNote.trim()}`]
      : []),
    ...(s2w11.rtScoutsBsaPlcClinic.clinicFocusTopic.trim()
      ? [
          `• Scouts BSA PLC & Retention Clinic: ${s2w11.rtScoutsBsaPlcClinic.clinicFocusTopic.trim()} (${s2w11.rtScoutsBsaPlcClinic.facilitatorAdult || 'Troop Breakout Team'})`,
        ]
      : []),
    '',
    `4. 10-MINUTE CHRIST LUTHERAN FELLOWSHIP TABLE PROMPTS:`,
    ...evalRes.tableDiscussionPrompts.map((p, idx) => `  ${idx + 1}) ${p}`),
    '',
    `5. POST-ROUNDTABLE "1-QUESTION PULSE" FOR ANDY RIMBY:`,
    `• Pulse Question: ${s2w13.pulseQuestionText.trim() || 'What 1 topic or resource would help your Frontier unit most next month?'}`,
    `• Responses Captured: ${s2w13.pulseResponsesLoggedCount} | Top Action Item for Andy & Staff: ${s2w13.pulseTopActionForAndy.trim() || 'None logged yet'}`,
    '',
    `(Sanitized Frontier Roundtable facilitation sheet — zero Youth PII & zero private commissioner staff notes.)`,
  ];
  return lines.join('\n');
}

// ============================================================================
// WAVE 14 (v7.4.0): TROOP 377F MULTI-CAMPAIGN FUNDRAISING & SPONSOR STEWARDSHIP
// ============================================================================

export function createDefaultSeason2Wave14Operations(): Season2Wave14OperationsState {
  const shiftAssignmentsByAdult: Record<string, string> = {};
  for (const adult of TROOP_377_DEFAULT_ADULT_TEAM) {
    shiftAssignmentsByAdult[adult.name] = '';
  }

  return {
    campaignRows: [],
    sponsorStewardshipRows: [],
    pickupDayLogistics: {
      shiftAssignmentsByAdult,
      foldingTablesAndSignsPacked: false,
      cashBoxReceiptBookAndPensPacked: false,
      masterOrderSheetsAndHighlightersPacked: false,
      handSanitizerGlovesAndBagsPacked: false,
    },
    dayOfCashReconciliation: {
      startingCashBankDollars: 0,
      extraDozensOrBagsOnHandCount: 0,
      extraUnitsSoldDayOfCount: 0,
      unclaimedPreordersCount: 0,
      dayOfCashCountedDollars: 0,
      dayOfDigitalQrTotalDollars: 0,
      twoAdultDualCountInitialsNote: '',
    },
    moneyEarningAppChecklist: {
      submittedToCouncil14DaysPrior: false,
      charteredOrgAndCommitteeApproved: false,
      productValueForPriceVerified: false,
      noGamblingRafflesOrSolicitationVerified: false,
      twoDeepAndYouthSafetyPlanAttached: false,
      submissionTargetDate: '',
    },
  };
}

export function resolveSeason2Wave14Operations(
  state: FieldhouseState
): Season2Wave14OperationsState {
  const base = createDefaultSeason2Wave14Operations();
  const raw = state.season2Wave14Operations;
  if (!raw) return base;

  const shiftAssignmentsByAdult: Record<string, string> = {
    ...base.pickupDayLogistics.shiftAssignmentsByAdult,
    ...(raw.pickupDayLogistics?.shiftAssignmentsByAdult || {}),
  };

  const pickupDayLogistics: Troop377PickupDayLogisticsPlan = {
    ...base.pickupDayLogistics,
    ...(raw.pickupDayLogistics || {}),
    shiftAssignmentsByAdult,
  };

  const dayOfCashReconciliation: Troop377DayOfCashReconciliationPlan = {
    ...base.dayOfCashReconciliation,
    ...(raw.dayOfCashReconciliation || {}),
    startingCashBankDollars: Math.max(
      0,
      Number(raw.dayOfCashReconciliation?.startingCashBankDollars) || 0
    ),
    extraDozensOrBagsOnHandCount: Math.max(
      0,
      Number(raw.dayOfCashReconciliation?.extraDozensOrBagsOnHandCount) || 0
    ),
    extraUnitsSoldDayOfCount: Math.max(
      0,
      Number(raw.dayOfCashReconciliation?.extraUnitsSoldDayOfCount) || 0
    ),
    unclaimedPreordersCount: Math.max(
      0,
      Number(raw.dayOfCashReconciliation?.unclaimedPreordersCount) || 0
    ),
    dayOfCashCountedDollars: Math.max(
      0,
      Number(raw.dayOfCashReconciliation?.dayOfCashCountedDollars) || 0
    ),
    dayOfDigitalQrTotalDollars: Math.max(
      0,
      Number(raw.dayOfCashReconciliation?.dayOfDigitalQrTotalDollars) || 0
    ),
  };

  const moneyEarningAppChecklist: Troop377UnitMoneyEarningAppChecklist = {
    ...base.moneyEarningAppChecklist,
    ...(raw.moneyEarningAppChecklist || {}),
  };

  const campaignRows: Troop377FundraiserLedgerRow[] = Array.isArray(raw.campaignRows)
    ? raw.campaignRows.map((r) => ({
        ...r,
        grossReceiptsDollars: Math.max(0, Number(r.grossReceiptsDollars) || 0),
        directCostsDollars: Math.max(0, Number(r.directCostsDollars) || 0),
        youthParticipatingCount: Math.max(0, Number(r.youthParticipatingCount) || 0),
        volunteerHoursTotal: Math.max(0, Number(r.volunteerHoursTotal) || 0),
      }))
    : [];

  const sponsorStewardshipRows: Troop377SponsorStewardshipEntry[] = Array.isArray(
    raw.sponsorStewardshipRows
  )
    ? raw.sponsorStewardshipRows
    : [];

  return {
    campaignRows,
    sponsorStewardshipRows,
    pickupDayLogistics,
    dayOfCashReconciliation,
    moneyEarningAppChecklist,
  };
}

export interface EvaluatedFundraiserRow {
  row: Troop377FundraiserLedgerRow;
  netProfitDollars: number;
  marginPct: number;
  netDollarsPerVolunteerHour: number;
}

export interface Troop377Wave14FundraisingSummary {
  evaluatedCampaigns: EvaluatedFundraiserRow[];
  totalGrossDollars: number;
  totalNetProfitDollars: number;
  topYieldCampaignLabel: string;
  sponsorsTotalCount: number;
  sponsorsFullyThankedCount: number;
  pickupAdultsAssignedCount: number; // 0..5
  pickupSuppliesPackedCount: number; // 0..4
  remainingExtraUnitsCount: number;
  netDayOfProceedsAfterStartingBankDollars: number;
  dualAdultCountVerified: boolean;
  form34427ChecksPassedCount: number; // 0..5
  form34427Compliant: boolean;
  compactBadge: string;
}

export function evaluateTroop377MultiFundraiserAndStewardship(
  state: FieldhouseState
): Troop377Wave14FundraisingSummary {
  const s2w14 = resolveSeason2Wave14Operations(state);

  let totalGrossDollars = 0;
  let totalNetProfitDollars = 0;

  const evaluatedCampaigns: EvaluatedFundraiserRow[] = s2w14.campaignRows.map((row) => {
    const netProfitDollars =
      Math.round((row.grossReceiptsDollars - row.directCostsDollars) * 100) / 100;
    const marginPct =
      row.grossReceiptsDollars > 0
        ? Math.round((netProfitDollars / row.grossReceiptsDollars) * 100)
        : 0;
    const netDollarsPerVolunteerHour =
      row.volunteerHoursTotal > 0
        ? Math.round((netProfitDollars / row.volunteerHoursTotal) * 10) / 10
        : 0;
    totalGrossDollars += row.grossReceiptsDollars;
    totalNetProfitDollars += netProfitDollars;
    return {
      row,
      netProfitDollars,
      marginPct,
      netDollarsPerVolunteerHour,
    };
  });

  totalGrossDollars = Math.round(totalGrossDollars * 100) / 100;
  totalNetProfitDollars = Math.round(totalNetProfitDollars * 100) / 100;

  const sortedByNet = [...evaluatedCampaigns].sort(
    (a, b) => b.netProfitDollars - a.netProfitDollars
  );
  const topYieldCampaignLabel =
    sortedByNet.length > 0 && sortedByNet[0].netProfitDollars > 0
      ? `${sortedByNet[0].row.campaignLabel} ($${sortedByNet[0].netProfitDollars.toFixed(0)} net)`
      : 'Add campaign numbers to compare';

  const sponsorsTotalCount = s2w14.sponsorStewardshipRows.length;
  const sponsorsFullyThankedCount = s2w14.sponsorStewardshipRows.filter(
    (s) => s.thankYouLetterSent
  ).length;

  const pickup = s2w14.pickupDayLogistics;
  const pickupAdultsAssignedCount = Object.values(pickup.shiftAssignmentsByAdult).filter(
    (v) => (v || '').trim().length > 0
  ).length;
  const pickupSuppliesPackedCount = [
    pickup.foldingTablesAndSignsPacked,
    pickup.cashBoxReceiptBookAndPensPacked,
    pickup.masterOrderSheetsAndHighlightersPacked,
    pickup.handSanitizerGlovesAndBagsPacked,
  ].filter(Boolean).length;

  const recon = s2w14.dayOfCashReconciliation;
  const remainingExtraUnitsCount = Math.max(
    0,
    recon.extraDozensOrBagsOnHandCount - recon.extraUnitsSoldDayOfCount
  );
  const netCashAboveBank = Math.max(
    0,
    recon.dayOfCashCountedDollars - recon.startingCashBankDollars
  );
  const netDayOfProceedsAfterStartingBankDollars =
    Math.round((netCashAboveBank + recon.dayOfDigitalQrTotalDollars) * 100) / 100;
  const dualAdultCountVerified = recon.twoAdultDualCountInitialsNote.trim().length >= 2;

  const app = s2w14.moneyEarningAppChecklist;
  const form34427ChecksPassedCount = [
    app.submittedToCouncil14DaysPrior,
    app.charteredOrgAndCommitteeApproved,
    app.productValueForPriceVerified,
    app.noGamblingRafflesOrSolicitationVerified,
    app.twoDeepAndYouthSafetyPlanAttached,
  ].filter(Boolean).length;
  const form34427Compliant = form34427ChecksPassedCount === 5;

  const compactBadge = form34427Compliant
    ? `Form 34427 ✓ • $${totalNetProfitDollars.toFixed(0)} Net`
    : `Form 34427 ${form34427ChecksPassedCount}/5 • ${evaluatedCampaigns.length} Camp.`;

  return {
    evaluatedCampaigns,
    totalGrossDollars,
    totalNetProfitDollars,
    topYieldCampaignLabel,
    sponsorsTotalCount,
    sponsorsFullyThankedCount,
    pickupAdultsAssignedCount,
    pickupSuppliesPackedCount,
    remainingExtraUnitsCount,
    netDayOfProceedsAfterStartingBankDollars,
    dualAdultCountVerified,
    form34427ChecksPassedCount,
    form34427Compliant,
    compactBadge,
  };
}

export function buildTroop377FundraiserAndStewardshipBriefText(
  state: FieldhouseState
): string {
  const profile = resolveActiveProfile(state.profileOverride);
  const s2w14 = resolveSeason2Wave14Operations(state);
  const evalRes = evaluateTroop377MultiFundraiserAndStewardship(state);
  const recon = s2w14.dayOfCashReconciliation;

  const lines: string[] = [
    `TROOP 377F MULTI-CAMPAIGN FUNDRAISING, SPONSOR STEWARDSHIP & RECONCILIATION BRIEF`,
    `Prepared by: ${profile.name} (ASM & Special Events Chair — Troop 377F)`,
    '',
    `1. MULTI-FUNDRAISER COMPARISON (${evalRes.evaluatedCampaigns.length} CAMPAIGN(S) TRACKED):`,
    ...(evalRes.evaluatedCampaigns.length === 0
      ? [`• No campaign figures entered yet (clean-slate baseline).`]
      : evalRes.evaluatedCampaigns.map(
          (c) =>
            `• ${c.row.campaignLabel} [${c.row.campaignType}${c.row.eventDate ? ` • ${c.row.eventDate}` : ''}]: Gross $${c.row.grossReceiptsDollars.toFixed(2)} - Cost $${c.row.directCostsDollars.toFixed(2)} = Net $${c.netProfitDollars.toFixed(2)} (${c.marginPct}% margin${c.netDollarsPerVolunteerHour > 0 ? ` • $${c.netDollarsPerVolunteerHour}/vol-hr` : ''})`
        )),
    `• Total Net Proceeds: $${evalRes.totalNetProfitDollars.toFixed(2)} | Top Yield: ${evalRes.topYieldCampaignLabel}`,
    '',
    `2. BUSINESS HOST & SPONSOR STEWARDSHIP (${evalRes.sponsorsFullyThankedCount}/${evalRes.sponsorsTotalCount} THANKED):`,
    ...(s2w14.sponsorStewardshipRows.length === 0
      ? [`• No sponsor hosts logged yet.`]
      : s2w14.sponsorStewardshipRows.map(
          (s) =>
            `• ${s.businessOrHostName} (${s.hostedEventLabel || 'Host'}): Thank-You ${s.thankYouLetterSent ? 'Sent ✓' : 'Pending'} | Certificate ${s.certificatePresented ? 'Presented ✓' : 'Pending'}${s.targetRebookDate ? ` | Re-Book: ${s.targetRebookDate}` : ''}`
        )),
    '',
    `3. PICKUP-DAY ADULT SHIFTS (${evalRes.pickupAdultsAssignedCount}/5) & TABLE SUPPLIES (${evalRes.pickupSuppliesPackedCount}/4):`,
    ...Object.entries(s2w14.pickupDayLogistics.shiftAssignmentsByAdult).map(
      ([adult, shift]) => `• ${adult}: ${(shift || '').trim() || 'Shift Unassigned'}`
    ),
    '',
    `4. DAY-OF CASH & EXTRA-INVENTORY RECONCILIATION:`,
    `• Starting Bank: $${recon.startingCashBankDollars.toFixed(2)} | Cash Counted: $${recon.dayOfCashCountedDollars.toFixed(2)} | Digital/QR: $${recon.dayOfDigitalQrTotalDollars.toFixed(2)} -> Net Day-Of Sales: $${evalRes.netDayOfProceedsAfterStartingBankDollars.toFixed(2)}`,
    `• Extra Dozens/Bags Sold: ${recon.extraUnitsSoldDayOfCount}/${recon.extraDozensOrBagsOnHandCount} (${evalRes.remainingExtraUnitsCount} remaining) | Unclaimed Preorders: ${recon.unclaimedPreordersCount} | Dual-Adult Initials: ${recon.twoAdultDualCountInitialsNote || 'Pending'}`,
    '',
    `5. COUNCIL UNIT MONEY-EARNING APPLICATION (FORM 34427): ${evalRes.form34427ChecksPassedCount}/5 CHECKS (${evalRes.form34427Compliant ? 'READY ✓' : 'INCOMPLETE'})`,
    '',
    `(Sanitized Troop 377F treasurer & committee summary — aggregate counts only, zero Youth PII.)`,
  ];

  return lines.join('\n');
}
