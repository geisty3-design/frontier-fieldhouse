package com.chadgeist.frontierfieldhouse.util

import com.chadgeist.frontierfieldhouse.model.*
import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.roundToInt

object FieldhouseSeason2Waves11To14Logic {

    data class TroopSpecKt(
        val unitId: String,
        val badgeLabel: String,
        val displayName: String,
        val roleContext: String
    )

    data class PackSpecKt(
        val unitId: String,
        val badgeLabel: String,
        val displayName: String,
        val defaultPartnerTroopHint: String
    )

    data class RtTrackDetailKt(
        val title: String,
        val demoHook5Min: String,
        val tableExercise10Min: String,
        val takeHomeAction: String
    )

    data class RtMonthlyLessonKt(
        val monthKey: String,
        val monthLabel: String,
        val coreTheme: String,
        val tracks: Map<String, RtTrackDetailKt>
    )

    data class PolicyRulingW11To14Kt(
        val id: String,
        val waveBadge: String,
        val domainBadge: String,
        val topicTitle: String,
        val verdictBadge: String,
        val ruleSummary: String,
        val fieldChecklist: List<String>,
        val citation: String
    )

    val PATROL_COACHING_TROOP_SPECS = listOf(
        TroopSpecKt("troop-358", "Troop 358B", "Troop 358 (358B)", "Unit Commissioner Coaching"),
        TroopSpecKt("troop-585", "Troop 585F", "Troop 585 (585F)", "Unit Commissioner Coaching"),
        TroopSpecKt("troop-377", "Troop 377F", "Troop 377 (377F)", "ASM & Special Events Mentoring")
    )

    val DEN_ACTIVATION_PACK_SPECS = listOf(
        PackSpecKt("pack-307", "Pack 307F", "Pack 307 (307F)", "T-307F"),
        PackSpecKt("pack-333", "Pack 333F", "Pack 333 (333F)", "T-377F / Nearby Frontier Troop"),
        PackSpecKt("pack-358", "Pack 358B", "Pack 358 (358B)", "T-358B"),
        PackSpecKt("pack-585", "Pack 585F", "Pack 585 (585F)", "T-585F")
    )

    val RT_BREAKOUT_TRACKS = listOf("Cub", "Scouts BSA", "Committee/COR", "Outdoor")

    val FUNDRAISER_PRESET_TYPES = listOf(
        "Krispy Kreme",
        "Giving Bean",
        "Bake Sale",
        "Trivia Night",
        "Storefront Booth",
        "Other"
    )

    val RT_12_MONTH_BREAKOUT_LESSON_LIBRARY: List<RtMonthlyLessonKt> = listOf(
        RtMonthlyLessonKt(
            "aug",
            "August — Fall Kickoff & School Join Nights",
            "Welcoming New Families & Youth-Led First Impressions",
            mapOf(
                "Cub" to RtTrackDetailKt(
                    "Hands-On Join-Scouting Stations (Rockets, Slingshots & 30-Day Fun)",
                    "Run a 3-station rotating welcome layout so kids play while parents scan BeAScout QR.",
                    "Map your Pack's first outdoor family event within 21 days of Join Night.",
                    "Confirm BeAScout pin & school flyer drop dates before Labor Day."
                ),
                "Scouts BSA" to RtTrackDetailKt(
                    "Fall Patrol Recruiting & Den Chief Deployment to Feeder Packs",
                    "Show how trained Den Chiefs are a Troop's #1 bridge to spring AOL crossovers.",
                    "Pair each Troop table with a nearby Pack Join Night needing youth game helpers.",
                    "Assign 1 ASM mentor to Den Chiefs and confirm fall AOL campout invite date."
                ),
                "Committee/COR" to RtTrackDetailKt(
                    "Transparent Unit Budgets, Fee Assistance & New-Parent Welcome Packets",
                    "1-page family calendar + clear dues/fundraiser sheet eliminates registration hesitation.",
                    "Share your best micro-volunteer ask for brand-new parents on night one.",
                    "Publish 12-month calendar & treasurer dues summary before September."
                ),
                "Outdoor" to RtTrackDetailKt(
                    "September Shakeout Campouts & BALOO / IOLS Training Signups",
                    "Low-mileage shakeout campouts teach new families gear confidence before cold weather.",
                    "Compare beginner-friendly Berks/Schuylkill campout sites & water access.",
                    "Verify at least 2 BALOO-trained or IOLS-trained adults for fall outings."
                )
            )
        ),
        RtMonthlyLessonKt(
            "sep",
            "September — Den Onboarding & Patrol Autonomy",
            "Activating New Adult Partners & Youth Patrol Leaders",
            mapOf(
                "Cub" to RtTrackDetailKt(
                    "Lion & Tiger Shared-Rotation Playbook (Every Parent Hosts 1 Adventure)",
                    "Demonstrate the 6-family Adventure Sign-Up wheel so no single parent burns out.",
                    "Practice the 2-minute ask that turns a Lion Adult Partner into a co-leader.",
                    "Verify 100% SAFEguarding & 30-day Den Leader online training completion."
                ),
                "Scouts BSA" to RtTrackDetailKt(
                    "Fall Troop Elections & Running ILST Within 30 Days",
                    "Walk through a 3-module Saturday morning ILST gameplan led by the SPL and SM.",
                    "Audit who writes the weekly troop meeting plan: SPL/PLC or adults?",
                    "Put ILST and monthly written PLC agendas on the fall troop calendar."
                ),
                "Committee/COR" to RtTrackDetailKt(
                    "30-Day Adult Onboarding, SAFEguarding & CBC Verification",
                    "Review my.scouting Training Manager filters for direct-contact leaders.",
                    "Build a 4-role micro-volunteer board (Snacks, Weigh-In, Decor, Songs).",
                    "Audit adult registrations & YPT/SAFEguarding currency in my.scouting."
                ),
                "Outdoor" to RtTrackDetailKt(
                    "Leave No Trace & Youth Outdoor Ethics Guide Projects",
                    "Quick bear-bag, greywater sump, and durable-surface campsite setup demo.",
                    "Design a 15-minute patrol Leave No Trace challenge for October campouts.",
                    "Confirm fall campout permits and 2-deep 21+ registered leader rosters."
                )
            )
        ),
        RtMonthlyLessonKt(
            "oct",
            "October — Service, Fundraising & Autumn Camporees",
            "Good Turns, Compliant Money-Earning & Patrol Competition",
            mapOf(
                "Cub" to RtTrackDetailKt(
                    "Cub Fall Hike, Campfire Skits & Bobcat Pride",
                    "Model a 20-minute Pack campfire program where every den performs a 90-second skit.",
                    "Swap no-prep Cub trail games that teach the Outdoor Code and buddy system.",
                    "Log autumn service/hiking adventures in Scoutbook Plus."
                ),
                "Scouts BSA" to RtTrackDetailKt(
                    "Patrol Menu Autonomy, Grubmaster Coaching & Duty Rosters",
                    "Show the 4-column Patrol Duty Roster (Water/Wood, Cook, Assist, Clean/KP).",
                    "How do ASMs coach patrol cooking from 20 feet back without taking the spatula?",
                    "Have each patrol build its own budget-capped campout menu & grocery list."
                ),
                "Committee/COR" to RtTrackDetailKt(
                    "Unit Money-Earning Applications (Form 34427) & Dual-Adult Cash Controls",
                    "Walk through council Form 34427 rules, booth uniform etiquette, and no-raffle rules.",
                    "Share high-margin, low-burnout community fundraisers and sponsor thank-you habits.",
                    "Submit council Unit Money-Earning Applications 14+ days prior to winter sales."
                ),
                "Outdoor" to RtTrackDetailKt(
                    "Cold-Night Gear Shakedowns & Sleep-System Layering",
                    "Sleeping pad R-value + dry sleep socks demo for 35F October nights at HMSR.",
                    "Checklist review: zero unvented tent heaters & separate adult/youth tenting.",
                    "Run a 10-minute sleeping-bag & rain-gear shakedown before November."
                )
            )
        ),
        RtMonthlyLessonKt(
            "nov",
            "November — Charter Renewal Prep & AOL Visits",
            "Retention Check-Ins, Chartered Partners & AOL Troop Invites",
            mapOf(
                "Cub" to RtTrackDetailKt(
                    "Preparing Arrow of Light Patrols for Troop Visits & Pinewood Kickoff",
                    "Show how AOL dens transition to patrol method before January/February crossover.",
                    "Match every Pack's AOL den with 2 local Frontier Troop visit dates.",
                    "Distribute Pinewood car kits with clear rules and inclusive family build clinics."
                ),
                "Scouts BSA" to RtTrackDetailKt(
                    "Hosting High-Energy AOL Open Houses & Campout Visits",
                    "Youth-run fire-building & first-aid stations beat adult slide decks every time.",
                    "Script a 45-minute AOL visit where Troop Guides lead youth and SM/CC answer parent Q&A.",
                    "Send formal AOL Open House invitations to nearby Frontier Cubmasters."
                ),
                "Committee/COR" to RtTrackDetailKt(
                    "Annual Chartered Organization Executive Visit & Common Renewal Readiness",
                    "How to deliver a 10-minute Good Turn impact report to your Pastor or Institutional Head.",
                    "Triage expiring memberships, stuck renewals, and Feb 2028 common-cycle planning.",
                    "Schedule IH/COR annual charter agreement meeting and Scout Sunday date."
                ),
                "Outdoor" to RtTrackDetailKt(
                    "First Aid Meet Prep: Hurry Cases, Splinting & Patrol Triage",
                    "Hands-on patrol triage drill: scene safety, primary survey, and shock management.",
                    "Build weekly 15-minute First Aid skill relays into November/December meetings.",
                    "Register patrols for Frontier District First Aid Meet & Klondike Derby."
                )
            )
        ),
        RtMonthlyLessonKt(
            "dec",
            "December — Winter Fellowship, Klondike Sleds & Year-End Gratitude",
            "Volunteer Appreciation, Cold-Weather Safety & No-Lapse Renewals",
            mapOf(
                "Cub" to RtTrackDetailKt(
                    "Indoor Winter Den Energy: Pinewood Build Clinics & Holiday Good Turns",
                    "Keep basement meetings moving with 10-minute hands-on stations and active games.",
                    "Share local nursing-home, food-pantry, or chartered-org holiday service projects.",
                    "Confirm weigh-in team and track setup volunteers for January Pinewood Derby."
                ),
                "Scouts BSA" to RtTrackDetailKt(
                    "Klondike Sled Inspection & Patrol Cold-Weather Leadership",
                    "Walk through the 10-Essentials sled checklist, tow-rope/brake safety, and dry-glove kits.",
                    "How patrols divide Klondike station prep so older Scouts coach first-year Scouts.",
                    "Complete pre-Klondike sled inspection and confirm station volunteer mayors."
                ),
                "Committee/COR" to RtTrackDetailKt(
                    "Zero-Lapse Membership Cutover & Volunteer Thank-You Notes",
                    "Verify Dec 31 / Jan 1 active registration rules so zero youth or leaders drop off roster.",
                    "Draft personal thank-you notes for Den Leaders, ASMs, and business sponsors.",
                    "Confirm 100% active adult registration & YPT before January events."
                ),
                "Outdoor" to RtTrackDetailKt(
                    "2027 Winter GTSS: Windchill, Warming Rotations & Carbon-Monoxide Safety",
                    "C.O.L.D. layering acronym + strict ban on fuel-burning heaters inside tents.",
                    "Review hypothermia early warning signs and hot-broth hydration intervals.",
                    "Brief all winter campout adults on 2027 GTSS cold-weather & cabin CO rules."
                )
            )
        ),
        RtMonthlyLessonKt(
            "jan",
            "January — Klondike Derby, Pinewood Derby & 2027 Policy Updates",
            "Winter Flagship Events & January 1 Policy Redlines",
            mapOf(
                "Cub" to RtTrackDetailKt(
                    "Stress-Free Pinewood Derby Race Day & Sportsmanship Awards",
                    "Pit-pass check-in, dry-graphite station, and non-speed awards that celebrate every Cub.",
                    "Troubleshoot race-day bottlenecks and keep heats under 2 hours for Lion families.",
                    "Promote summer Cub Day Camp / Resident Camp dates during Pinewood intermission."
                ),
                "Scouts BSA" to RtTrackDetailKt(
                    "2027 Advancement Grandfathering & Meaningful Boards of Review",
                    "Review Jan 1, 2027 GTA 7.0.4.3 grandfathering and non-retesting Board of Review spirit.",
                    "Share favorite open-ended Board of Review questions that celebrate growth.",
                    "Brief advancement chairs and committee BOR members on 2027 GTA updates."
                ),
                "Committee/COR" to RtTrackDetailKt(
                    "Scout Sunday / Sabbath & Chartered Partner Appreciation Planning",
                    "Coordinate youth color guard, greeters, and a 2-minute unit thank-you presentation.",
                    "Plan a visible facility stewardship workday for your church or civic hall.",
                    "Confirm February Scout Sunday participation with Institutional Head & COR."
                ),
                "Outdoor" to RtTrackDetailKt(
                    "Klondike Station Mayor Briefing, FRS Radio Net & Score Relay",
                    "100-point rubric (Patrol Method, Tech Skill, Spirit, Safety/Gear) & QR score relay.",
                    "Assign warming stations, emergency vehicle access, and dead-zone radio relays.",
                    "Verify station gear bins and 2-deep adult coverage across all Klondike lanes."
                )
            )
        ),
        RtMonthlyLessonKt(
            "feb",
            "February — Blue & Gold, AOL Crossover & Scout Sunday",
            "Celebrating Scouting's Birthday & Seamless Troop Bridging",
            mapOf(
                "Cub" to RtTrackDetailKt(
                    "Memorable Blue & Gold Banquets & my.scouting Online AOL Transfers",
                    "Keep ceremonies youth-centered and execute clean online my.scouting transfers (no re-app!).",
                    "How do we follow up with undecided AOL families so zero youth drop at crossover?",
                    "Complete online my.scouting Pack-to-Troop transfers for every bridging AOL."
                ),
                "Scouts BSA" to RtTrackDetailKt(
                    "First 30 Days in the Troop: New-Scout Patrols vs. Blended Patrols & HMSR Signups",
                    "Assign trained Troop Guides + ASM advisor so bridged Scouts attend HMSR Summer Camp.",
                    "Walk new crossover parents through separate adult/youth tenting & patrol method.",
                    "Collect early-bird HMSR Summer Camp deposits from newly bridged families."
                ),
                "Committee/COR" to RtTrackDetailKt(
                    "HMSR Camperships, AHMR Part C Physical Lead-Times & Spring Fundraising",
                    "Start Part C physician appointments in February/March before May/June clinic rush.",
                    "Share campership communication tips that preserve family dignity and privacy.",
                    "Distribute blank AHMR Parts A, B & C forms and camp deposit dates this month."
                ),
                "Outdoor" to RtTrackDetailKt(
                    "Spring Shakedown Hikes & New-Scout 10-Essentials Check",
                    "Loaner gear closet tips so new families never feel forced to buy expensive gear on day 1.",
                    "Plan an April beginner-friendly campout focused on Tenderfoot/Second Class campcraft.",
                    "Inspect unit tents, stoves, and patrol boxes coming out of winter storage."
                )
            )
        ),
        RtMonthlyLessonKt(
            "mar",
            "March — Spring Campouts, Youth Leadership & Conservation",
            "Spring Elections, Trail Stewardship & Older-Scout Retention",
            mapOf(
                "Cub" to RtTrackDetailKt(
                    "Spring Cub Hook: Fishing, Raingutter Regatta & Rising-AOL Patrol Transition",
                    "Move Webelos into rising-AOL patrol leadership as soon as older AOLs bridge.",
                    "Plan 3 outdoor spring den meetings outside the church basement.",
                    "Recruit at least 1 additional parent for spring BALOO outdoor training."
                ),
                "Scouts BSA" to RtTrackDetailKt(
                    "Keeping 14–17 Year-Old Scouts Engaged: High Adventure, OA & Youth Teaching",
                    "Give older Scouts real authority: trek planning, Venture patrols, Instructor & Den Chief roles.",
                    "Design an older-Scout outpost or backpacking track alongside first-year campouts.",
                    "Hold spring youth elections and run spring ILST refresher."
                ),
                "Committee/COR" to RtTrackDetailKt(
                    "Key-3 Succession Bench & Recruiting Next Fall's Den/Committee Leads Now",
                    "Spring—not August—is when outgoing leaders should shadow incoming successors.",
                    "Identify any Key-3 or Den Leader whose youngest Scout bridges within 12 months.",
                    "Pair 1 apprentice co-leader with every graduating key volunteer."
                ),
                "Outdoor" to RtTrackDetailKt(
                    "Spring Conservation Good Turns & Trail/Campsite Safety",
                    "Coordinate tool safety, age-appropriate hand tools (2027 matrix), and ranger projects.",
                    "Match units with HMSR, Nolde Forest, French Creek, or chartered-org workdays.",
                    "Log spring conservation hours in Scoutbook Plus."
                )
            )
        ),
        RtMonthlyLessonKt(
            "apr",
            "April — Spring Camporee, Swim Checks & HMSR Merit Badge Prep",
            "Outdoor Momentum & Summer Camp Final Countdown",
            mapOf(
                "Cub" to RtTrackDetailKt(
                    "BALOO Family Campout Playbook: Campfire, Skits & Parent Tenting Rules",
                    "Review 2027 Cub overnight rules: council-approved site, BALOO lead, parent/child tenting.",
                    "Build a simple Saturday family campout menu where parents help cook.",
                    "Confirm spring Pack family campout site permit and BALOO coverage."
                ),
                "Scouts BSA" to RtTrackDetailKt(
                    "HMSR Merit Badge Selection Coaching (Balanced Fun + Trailblazer, Zero Burnout)",
                    "Help first-year Scouts mix Trailblazer with fun handicraft/aquatics time and patrol free time.",
                    "Coordinate partial-week adult 2-deep & female-overnight camp coverage rotations.",
                    "Lock in 7-day HMSR adult two-deep coverage matrix."
                ),
                "Committee/COR" to RtTrackDetailKt(
                    "AHMR Medical Binder Audit & Medication Lockbox Protocol",
                    "Privacy-locked binder audit: Parts A/B/C signed, tetanus current, double-locked med storage.",
                    "Set a May 15 health-form collection night so nobody scrambles on camp Sunday.",
                    "Audit youth & adult AHMR Parts A, B, and C counts (counts only, zero digital PII)."
                ),
                "Outdoor" to RtTrackDetailKt(
                    "Pre-Camp Swim Classification Checks & Safe Swim Defense / Safety Afloat",
                    "Doing swim checks before HMSR Sunday saves 2 hours on arrival day.",
                    "Review 2027 Safe Swim Defense, buddy tags, and lightning 30-minute hold rules.",
                    "Verify current Safe Swim Defense & Safety Afloat certificates for camp leaders."
                )
            )
        ),
        RtMonthlyLessonKt(
            "may",
            "May — Annual Program Planning & Spring Recognition",
            "Youth-Led Annual Calendars & Summertime Pack/Troop Momentum",
            mapOf(
                "Cub" to RtTrackDetailKt(
                    "3-Event Summertime Pack Calendar (June, July & August Keep Families Connected)",
                    "One casual event per summer month boosts fall retention significantly.",
                    "Assign a different family host to June, July, and August so Cubmaster gets a break.",
                    "Hand every family a summer + September kickoff calendar card."
                ),
                "Scouts BSA" to RtTrackDetailKt(
                    "SPL-Led Annual Planning Conference & 12-Month Theme Calendar",
                    "Scouts vote on 12 monthly outdoor themes while committee checks dates & transport.",
                    "Share top 3 campout destinations your Scouts begged to repeat.",
                    "Hold Troop Annual Planning Conference before school lets out."
                ),
                "Committee/COR" to RtTrackDetailKt(
                    "Multi-Year Roll-Forward, Equipment Inventory & Annual Budget Draft",
                    "Tie the youth-voted 12-month calendar directly to next year's fundraising target.",
                    "Review dual-signature unit banking and summer trailer/gear maintenance.",
                    "Present draft annual calendar & budget to Chartered Org Representative."
                ),
                "Outdoor" to RtTrackDetailKt(
                    "Heat-Index Hydration, Tick/Lyme Prevention & Severe-Weather Drills",
                    "Permethrin gear prep, evening tick checks, shade breaks, and 30-minute thunder rule.",
                    "Build a summer camp leader checklist for Sunday check-in through Saturday checkout.",
                    "Pack unit first-aid kit, electrolyte packets, and double-locked med box for HMSR."
                )
            )
        ),
        RtMonthlyLessonKt(
            "jun",
            "June — HMSR Resident Camp, Cub Day Camp & Summer Trails",
            "Peak Summer Outdoor Adventure & Camp Leader Support",
            mapOf(
                "Cub" to RtTrackDetailKt(
                    "Cub Day Camp & Resident Camp Buddy System & Family Carpools",
                    "Check no-1-on-1 carpool rules and sun/hydration prep for Cub Day Camp walkers.",
                    "Capture photos (with opt-out respect) for August Join-Scouting display boards.",
                    "Check in with every family attending Cub Day Camp or HMSR Cub Adventure."
                ),
                "Scouts BSA" to RtTrackDetailKt(
                    "HMSR Daily Camp Leader Huddle: Homesickness, Hydration & Patrol Spirit",
                    "Empower SPL and Patrol Leaders to lead morning campsite inspections and waiters.",
                    "Share gentle, effective coaching tips for first-night homesickness.",
                    "Reconcile Scoutbook Plus advancements before leaving camp Saturday."
                ),
                "Committee/COR" to RtTrackDetailKt(
                    "Mid-Summer BeAScout & Fall School-Flyer Early Prep",
                    "Verify BeAScout lead-response owner while families search summer activities online.",
                    "Draft August school e-flyers before July district submission deadlines.",
                    "Test BeAScout pin link and confirm 48-hour new-inquiry reply coverage."
                ),
                "Outdoor" to RtTrackDetailKt(
                    "Aquatics, Boating & Afternoon Thunderstorm Safety at Resident Camp",
                    "Strict 30-minute lightning hold resets on every thunder clap.",
                    "Coordinate high-adventure shakedown hikes for July/August treks.",
                    "Dry and air out all tents within 48 hours of returning from camp."
                )
            )
        ),
        RtMonthlyLessonKt(
            "jul",
            "July — Fall Launch Blueprint, Key-3 Huddles & Gear Reset",
            "Setting Up an Effortless August/September Launch",
            mapOf(
                "Cub" to RtTrackDetailKt(
                    "Den Leader Kit Reset & Peer-Recruiter Bring-a-Buddy Cards",
                    "Give returning Cubs 2 buddy-invite cards for August pack kickoff night.",
                    "Finalize Den Leader roster and Lion/Tiger orientation host for September.",
                    "Confirm school Open House table dates across all local elementaries."
                ),
                "Scouts BSA" to RtTrackDetailKt(
                    "Post-HMSR Court of Honor & Fall PLC Kickoff Retreat",
                    "Celebrate summer camp achievements while memories are fresh and invite feeder AOLs.",
                    "Outline fall patrol competitions and September beginner shakeout campout.",
                    "Schedule August PLC retreat and confirm Den Chief placements with neighboring Packs."
                ),
                "Committee/COR" to RtTrackDetailKt(
                    "Facility Walkthrough, Key Custody Audit & Charter Calendar Check",
                    "Confirm fall meeting room dates with church/school office before August calendar lock.",
                    "Verify 2-deep adult coverage and YPT renewals expiring in Q3/Q4.",
                    "Send fall meeting schedule & room-care commitment to Chartered Partner."
                ),
                "Outdoor" to RtTrackDetailKt(
                    "Quartermaster Trailer Service, Stove Maintenance & First-Aid Restock",
                    "Youth Quartermaster + ASM trailer inspection: tires, lights, hoses, and restocked gauze.",
                    "Lock in fall/winter cabin and campsite reservations 6 months out.",
                    "Complete PA trailer inspection check and restock unit first-aid kits."
                )
            )
        )
    )

    val PATROL_CUB_RT_FUNDRAISING_2027_RULINGS: List<PolicyRulingW11To14Kt> = listOf(
        PolicyRulingW11To14Kt(
            "w11-por-tenure",
            "2027 Youth POR",
            "GTA 4.2.3.4",
            "Youth Positions of Responsibility (POR) & Star/Life/Eagle Tenure",
            "APPROVED POR LIST ONLY",
            "Star, Life, and Eagle require active service in an approved Handbook Position of Responsibility after earning the prior rank (or SM-assigned leadership project for Star/Life—never Eagle). Once a youth holds the position, tenure cannot be retroactively revoked at the end without ongoing coaching.",
            listOf(
                "Coach expectations up front with ILST & ASM check-ins—no surprise disqualifications at BOR.",
                "Eagle POR must come from the official Eagle-qualifying list (Assistant Patrol Leader does NOT count).",
                "Non-overlapping tenure counts across multiple positions within the current rank period."
            ),
            "2027 Guide to Advancement §4.2.3.4 (Positions of Responsibility)"
        ),
        PolicyRulingW11To14Kt(
            "w11-bor-rules",
            "2027 Board of Review",
            "GTA 8.0.1",
            "Scouts BSA Boards of Review — Composition & Non-Retesting Rule",
            "3–6 COMMITTEE • NO RETESTING",
            "Boards of Review for Tenderfoot through Life consist of 3 to 6 registered Unit Committee members 21+. Scoutmasters, ASMs, and parents/guardians may NOT serve on the board. A BOR is an encouraging review—never a skill retest.",
            listOf(
                "3 to 6 Committee Members (21+); SM/ASMs never sit on the Board of Review.",
                "Maintain strict two-deep / open-sightline barriers to abuse at all times.",
                "Never require uniform perfection or re-tying knots already signed off."
            ),
            "2027 Guide to Advancement §8.0.1 & 2027 GTSS Barriers to Abuse"
        ),
        PolicyRulingW11To14Kt(
            "w12-lion-tiger-partner",
            "2027 Lion & Tiger",
            "Cub GTSS",
            "Lion & Tiger Adult Partner Mandatory Attendance & Overnight Rules",
            "1:1 ADULT PARTNER REQUIRED",
            "Every Lion (Kindergarten) and Tiger (1st Grade) Cub Scout MUST be accompanied at all den meetings, pack meetings, outings, and campouts by their own Adult Partner. Lions may attend Pack family campouts at council-approved sites under BALOO leadership.",
            listOf(
                "Adult Partner attends every Lion and Tiger activity side-by-side with their youth.",
                "Use shared-leadership rotation so each Adult Partner co-hosts 1 adventure with the Den Leader.",
                "Youth only tent with their own parent/legal guardian (or age-appropriate youth rules)."
            ),
            "2027 Guide to Safe Scouting — Cub Scout Camping & Adult Supervision"
        ),
        PolicyRulingW11To14Kt(
            "w12-den-leader-chief",
            "2027 Den Leaders & Den Chiefs",
            "SAFEguarding",
            "Den Leader Two-Deep Supervision & Den Chief Youth Status",
            "2 REGISTERED ADULTS 21+ • DEN CHIEF = YOUTH",
            "Every Cub activity maintains two registered adult leaders 21+. A Scouts BSA Den Chief is a YOUTH leader—never counted toward adult two-deep supervision and must follow youth age-gap tenting & no-1-on-1 barriers.",
            listOf(
                "Complete SAFEguarding Youth (YPT) prior to registration and Den Leader training within 30 days.",
                "Den Chiefs wear Scouts BSA uniform + Den Chief cord and are mentored by Den Leader & ASM.",
                "Den Chiefs never supervise Cubs alone without adult two-deep presence."
            ),
            "2027 Guide to Safe Scouting — Leadership Requirements & Den Chief Service"
        ),
        PolicyRulingW11To14Kt(
            "w13-rt-commissioner-standards",
            "2027 Roundtable & UC",
            "Unit Service",
            "Commissioner Collaborative Coaching & Confidential Unit Care",
            "COACH • NEVER COMMAND • KEEP PRIVATE",
            "Unit Commissioners and Roundtable Commissioners serve as collaborative coaches—never commanders. Unit Leaders set their own goals, and sensitive internal struggles stay strictly confidential between UC, DC, and DE.",
            listOf(
                "Keep general Roundtable announcements crisp (<=10 min) so 75%+ goes to breakouts & fellowship.",
                "Log supportive, factual unit contacts in my.scouting; keep sensitive struggle notes private.",
                "Greet every first-time Roundtable leader personally and connect them with their UC."
            ),
            "Scouting America Commissioner Fieldbook & Roundtable Support Manual (2027)"
        ),
        PolicyRulingW11To14Kt(
            "w14-money-earning-34427",
            "2027 Unit Fundraising",
            "Form 34427",
            "Unit Money-Earning Application (Form 34427) & Commercial Booth Uniforms",
            "COUNCIL APPROVAL 14+ DAYS PRIOR",
            "All unit fundraisers outside council product sales require an approved Unit Money-Earning Application submitted after Chartered Org and Committee sign-off. Scouts wear uniform ONLY during approved projects offering real product/service value—never to solicit cash donations.",
            listOf(
                "Obtain Chartered Org + Committee sign-off and submit Form 34427 to HMC 14+ days ahead.",
                "Sell a real product or service—never ask for direct cash donations in uniform.",
                "Maintain two-deep 21+ registered adults and dual-adult cash counting at every shift."
            ),
            "Scouting America Unit Money-Earning Application (Form 34427)"
        ),
        PolicyRulingW11To14Kt(
            "w14-no-raffles-isa",
            "2027 Raffles & Tax Rules",
            "Fiscal Policy",
            "Prohibition on Raffles / Lotteries & Individual Scout Account Rules",
            "NO RAFFLES / 50-50s • UNIT-OWNED FUNDS",
            "Raffles, 50/50 drawings, bingo-for-cash, and games of chance are strictly prohibited for Scouting units. All raised funds belong to the Chartered Organization for the unit as a whole under IRS non-private-benefit rules.",
            listOf(
                "Trivia Night / Banquet door prizes may be free with entry, but NEVER sell raffle or 50/50 tickets.",
                "Deposit all proceeds into the two-signature unit bank account under the Chartered Org EIN.",
                "Send prompt thank-you notes to business hosts."
            ),
            "Scouting America Fiscal Policies and Procedures for BSA Units (2027 Revision)"
        )
    )

    // =========================================================================
    // WAVE 11 EVALUATOR & SANITIZED BRIEF
    // =========================================================================

    data class TroopRowEvalKt(
        val spec: TroopSpecKt,
        val plan: TroopPatrolMethodCoachingPlanKt,
        val readinessChecksPassed: Int,
        val youthLedTierLabel: String
    )

    data class TroopPatrolPortfolioEvalKt(
        val troopRows: List<TroopRowEvalKt>,
        val youthLedStrongTroopsCount: Int,
        val ilstCompletedTroopsCount: Int,
        val patrolAutonomyTroopsCount: Int,
        val asmAssignedRolesCount: Int,
        val asmMinutesScheduledCount: Int,
        val rtPlcClinicReadyCount: Int,
        val compactBadge: String
    )

    fun evaluateTroopPatrolMethodPortfolio(state: FieldhouseState): TroopPatrolPortfolioEvalKt {
        val s2w11 = state.season2Wave11Operations
        var strongCount = 0
        var ilstCount = 0
        var autonomyCount = 0

        val rows = PATROL_COACHING_TROOP_SPECS.map { spec ->
            val plan = s2w11.troopPatrolCoachingByTroop[spec.unitId]
                ?: TroopPatrolMethodCoachingPlanKt(unitId = spec.unitId)
            val checks = listOf(
                plan.plcYouthLedScore >= 4,
                plan.monthlyPlcHeldWithWrittenAgenda,
                plan.annualYouthPlanningConferenceLedBySpl,
                plan.ilstDeliveredWithin45Days,
                plan.patrolMenuAndCampcraftAutonomyVerified
            ).count { it }

            if (plan.plcYouthLedScore >= 4 && plan.monthlyPlcHeldWithWrittenAgenda) strongCount += 1
            if (plan.ilstDeliveredWithin45Days) ilstCount += 1
            if (plan.patrolMenuAndCampcraftAutonomyVerified) autonomyCount += 1

            val tierLabel = when {
                plan.plcYouthLedScore <= 0 -> "Unscored"
                plan.plcYouthLedScore >= 4 -> "${plan.plcYouthLedScore}/5 Youth-Led ✓"
                plan.plcYouthLedScore == 3 -> "3/5 Shared Transition"
                else -> "${plan.plcYouthLedScore}/5 Adult-Heavy"
            }
            TroopRowEvalKt(spec, plan, checks, tierLabel)
        }

        val asmAssigned = s2w11.troop377AsmCoachingMatrix.count { it.mentoredYouthPorOrPatrolArea.isNotBlank() }
        val asmMinutes = s2w11.troop377AsmCoachingMatrix.count {
            it.nextScoutmasterMinuteDate.isNotBlank() || it.minuteThemeNote.isNotBlank()
        }
        val clinic = s2w11.rtScoutsBsaPlcClinic
        val clinicReady = listOf(
            clinic.plcAgendaTemplateHandoutReady,
            clinic.ilstQuickStartGuideReady,
            clinic.olderScoutHighAdventureRetentionHookReady
        ).count { it }

        return TroopPatrolPortfolioEvalKt(
            troopRows = rows,
            youthLedStrongTroopsCount = strongCount,
            ilstCompletedTroopsCount = ilstCount,
            patrolAutonomyTroopsCount = autonomyCount,
            asmAssignedRolesCount = asmAssigned,
            asmMinutesScheduledCount = asmMinutes,
            rtPlcClinicReadyCount = clinicReady,
            compactBadge = "PLC $strongCount/3 • ILST $ilstCount/3"
        )
    }

    fun buildTroopPlcCoachingBriefText(state: FieldhouseState, targetTroopId: String? = null): String {
        val eval = evaluateTroopPatrolMethodPortfolio(state)
        val s2w11 = state.season2Wave11Operations
        val rows = if (targetTroopId != null) {
            eval.troopRows.filter { it.spec.unitId == targetTroopId }
        } else eval.troopRows

        return buildString {
            appendLine("FRONTIER DISTRICT TROOP PATROL METHOD & YOUTH PLC COACHING BRIEF")
            appendLine("Prepared by: ${state.profileOverride.name} (${state.profileOverride.district})")
            appendLine()
            rows.forEach { r ->
                val p = r.plan
                appendLine("${r.spec.displayName.uppercase()} — ${r.spec.roleContext}:")
                appendLine("• Youth-Led PLC Balance: ${r.youthLedTierLabel} | Monthly Written PLC: ${if (p.monthlyPlcHeldWithWrittenAgenda) "Yes" else "Goal"} | SPL Annual Plan: ${if (p.annualYouthPlanningConferenceLedBySpl) "Yes" else "Goal"}")
                appendLine("• Elections & ILST: Next Election ${p.nextYouthElectionDate.ifBlank { "TBD" }} | ILST <=45d: ${if (p.ilstDeliveredWithin45Days) "Completed ✓" else "Pending"} | Trained Youth Leaders: ${p.trainedYouthLeadersCount}")
                appendLine("• Patrol Spirit & Autonomy: ${p.patrolsWithFlagsAndYellsCount}/${p.activePatrolsCount} Patrols w/ Flags & Yells | Menu/Campcraft Autonomy: ${if (p.patrolMenuAndCampcraftAutonomyVerified) "Verified ✓" else "In Progress"}")
                if (p.coachingObservationNote.isNotBlank()) {
                    appendLine("• Collaborative Coaching Focus: ${p.coachingObservationNote.trim()}")
                }
                appendLine()
            }
            if (targetTroopId == null || targetTroopId == "troop-377") {
                appendLine("TROOP 377F ASM MENTORING & SCOUTMASTER MINUTE MATRIX:")
                s2w11.troop377AsmCoachingMatrix.forEach { asm ->
                    val area = asm.mentoredYouthPorOrPatrolArea.ifBlank { "Unassigned POR/Patrol Area" }
                    val minParts = listOf(asm.nextScoutmasterMinuteDate, asm.minuteThemeNote).filter { it.isNotBlank() }
                    val minSuffix = if (minParts.isNotEmpty()) " | SM Minute: ${minParts.joinToString(" — ")}" else ""
                    appendLine("• ${asm.adultName}: $area$minSuffix")
                }
                appendLine()
            }
            append("(Collaborative Patrol Method summary — aggregate counts & youth POR titles only, zero Youth PII & zero confidential unit struggle notes.)")
        }
    }

    // =========================================================================
    // WAVE 12 EVALUATOR & SANITIZED BRIEF
    // =========================================================================

    data class PackDenRowEvalKt(
        val spec: PackSpecKt,
        val plan: PackDenOnboardingAndActivationPlanKt,
        val microRolesFilledCount: Int,
        val onboarding30dReady: Boolean
    )

    data class PackDenPortfolioEvalKt(
        val packRows: List<PackDenRowEvalKt>,
        val packsOnboarding30dReadyCount: Int,
        val packsLionTigerRotationPublishedCount: Int,
        val totalMicroRolesFilledCount: Int,
        val totalDenChiefsPairedCount: Int,
        val huddleChecklistReadyCount: Int,
        val compactBadge: String
    )

    fun evaluatePackDenOnboardingPortfolio(state: FieldhouseState): PackDenPortfolioEvalKt {
        val s2w12 = state.season2Wave12Operations
        var readyCount = 0
        var rotationCount = 0
        var microTotal = 0
        var denChiefsTotal = 0

        val rows = DEN_ACTIVATION_PACK_SPECS.map { spec ->
            val plan = s2w12.packDenActivationByPack[spec.unitId]
                ?: PackDenOnboardingAndActivationPlanKt(unitId = spec.unitId)
            val microFilled = listOf(
                plan.pinewoodWeighInMicroLead,
                plan.snackCoordinatorMicroLead,
                plan.blueAndGoldDecorMicroLead,
                plan.campfireSongMicroLead
            ).count { it.isNotBlank() }
            val ready = plan.safeguardingAndDenLeaderTraining30dDone &&
                plan.denLeaderResourcesAndFirstTwoMeetingsReady

            if (ready) readyCount += 1
            if (plan.sharedAdventureHostRotationPublished) rotationCount += 1
            microTotal += microFilled
            denChiefsTotal += maxOf(0, plan.denChiefsTrainedAndPairedCount)

            PackDenRowEvalKt(spec, plan, microFilled, ready)
        }

        val hud = s2w12.rtNewCubLeaderHuddle
        val hudReady = listOf(
            hud.bobcatAndAdventureLoopDemoReady,
            hud.twoDeepAndLionTigerPartnerBriefed,
            hud.buddyCommissionerPaired
        ).count { it }

        return PackDenPortfolioEvalKt(
            packRows = rows,
            packsOnboarding30dReadyCount = readyCount,
            packsLionTigerRotationPublishedCount = rotationCount,
            totalMicroRolesFilledCount = microTotal,
            totalDenChiefsPairedCount = denChiefsTotal,
            huddleChecklistReadyCount = hudReady,
            compactBadge = "Dens $readyCount/4 • Micro $microTotal/16"
        )
    }

    fun buildPackDenOnboardingBriefText(state: FieldhouseState, targetPackId: String? = null): String {
        val eval = evaluatePackDenOnboardingPortfolio(state)
        val rows = if (targetPackId != null) eval.packRows.filter { it.spec.unitId == targetPackId } else eval.packRows
        return buildString {
            appendLine("FRONTIER CUB PACK DEN LEADER ONBOARDING & LION/TIGER ACTIVATION PLAN")
            appendLine("Prepared by: ${state.profileOverride.name}, Unit Commissioner (${state.profileOverride.district})")
            appendLine()
            rows.forEach { r ->
                val p = r.plan
                appendLine("${r.spec.displayName.uppercase()}:")
                appendLine("• 30-Day New Den Leader Quick-Start: ${p.newDenLeadersOnboardingCount} Onboarding | SAFEguarding + Training: ${if (p.safeguardingAndDenLeaderTraining30dDone) "Done ✓" else "In Progress"} | First 2 Den Plans Ready: ${if (p.denLeaderResourcesAndFirstTwoMeetingsReady) "Ready ✓" else "Needed"}")
                appendLine("• Lion & Tiger Shared Rotation: ${p.lionFamiliesCount} Lion + ${p.tigerFamiliesCount} Tiger Families | Shared Host Wheel: ${if (p.sharedAdventureHostRotationPublished) "Published ✓" else "Drafting"}")
                appendLine("• Micro-Volunteer Leads (${r.microRolesFilledCount}/4): Pinewood [${p.pinewoodWeighInMicroLead.ifBlank { "Open" }}] • Snacks [${p.snackCoordinatorMicroLead.ifBlank { "Open" }}] • Blue & Gold [${p.blueAndGoldDecorMicroLead.ifBlank { "Open" }}] • Campfire [${p.campfireSongMicroLead.ifBlank { "Open" }}]")
                appendLine("• Den Chief Pairing: ${p.denChiefsTrainedAndPairedCount}/${p.denChiefsRequestedCount} Trained & Paired | Partner Troop: ${p.partnerTroopCode.ifBlank { r.spec.defaultPartnerTroopHint }}")
                appendLine()
            }
            append("(Collaborative Pack activation sheet — aggregate family counts & adult volunteer roles only, zero Youth PII & zero confidential coaching notes.)")
        }
    }

    fun buildRtNewCubLeaderWelcomeScriptText(state: FieldhouseState): String {
        val hud = state.season2Wave12Operations.rtNewCubLeaderHuddle
        val venue = state.roundtable.location.ifBlank { "Christ Lutheran Church, 325 Covered Bridge Rd, Oley, PA 19547" }
        val host = hud.huddleHostAdult.ifBlank { state.profileOverride.name }
        return buildString {
            appendLine("15-MINUTE NEW CUB LEADER WELCOME HUDDLE SCRIPT — OLEY ROUNDTABLE")
            appendLine("Venue: $venue | Host: $host | New Leaders Welcomed: ${hud.firstTimeCubLeadersWelcomedCount}")
            appendLine()
            appendLine("[Minutes 0–3] WARM WELCOME & YOU ARE NOT ALONE:")
            appendLine("• Introduce $host, RTC Andy Rimby, DE Abby Wertman, and each leader's Unit Commissioner.")
            appendLine("• Rule #1 of Cub Scouting: Keep It Simple, Make It Fun — hands-on games beat lectures every week.")
            appendLine()
            appendLine("[Minutes 3–8] FIRST 30 DAYS & LION/TIGER SHARED ROTATION:")
            appendLine("• Verify SAFEguarding Youth (YPT) + Den Leader Fast Start, and maintain 2-deep 21+ leadership.")
            appendLine("• Lion & Tiger Adult Partners attend 1:1 — use the Adventure Host Sign-Up Wheel! (${if (hud.twoDeepAndLionTigerPartnerBriefed) "Briefed ✓" else "Ready to Brief"})")
            appendLine()
            appendLine("[Minutes 8–12] BOBCAT & 2-PAGE DEN PLAN HANDS-ON DEMO (${if (hud.bobcatAndAdventureLoopDemoReady) "Props Ready ✓" else "Prep Props"}):")
            appendLine("• Gathering Game -> 15-min Hands-On Do -> Closing Cubmaster Minute.")
            appendLine()
            append("[Minutes 12–15] BUDDY COMMISSIONER PAIRING (${if (hud.buddyCommissionerPaired) "Paired ✓" else "Pair Tonight"})")
            if (hud.welcomeScriptCustomNote.isNotBlank()) {
                appendLine()
                append("• Custom Note: ${hud.welcomeScriptCustomNote.trim()}")
            }
        }
    }

    // =========================================================================
    // WAVE 13 EVALUATOR & OLEY RT FACILITATION PACKET
    // =========================================================================

    data class OleyRtInteractiveEvalKt(
        val activeLesson: RtMonthlyLessonKt,
        val activeTrackLesson: RtTrackDetailKt,
        val activeLessonCompletionKey: String,
        val isActiveLessonCompleted: Boolean,
        val tableDiscussionPrompts: List<String>,
        val populatedBulletsCount: Int,
        val estimatedOpeningMinutes: Int,
        val openingUnderTenMinCompliant: Boolean,
        val pulseQrPayloadText: String,
        val firstTimeUnitsCount: Int,
        val compactBadge: String
    )

    fun evaluateOleyRtInteractiveSuite(
        state: FieldhouseState,
        today: LocalDate = LocalDate.now()
    ): OleyRtInteractiveEvalKt {
        val s2w13 = state.season2Wave13Operations
        val validTrack = if (RT_BREAKOUT_TRACKS.contains(s2w13.selectedLessonTrack)) s2w13.selectedLessonTrack else "Cub"
        val activeLesson = RT_12_MONTH_BREAKOUT_LESSON_LIBRARY.firstOrNull {
            it.monthKey == s2w13.selectedLessonMonthKey
        } ?: RT_12_MONTH_BREAKOUT_LESSON_LIBRARY[5] // Jan default
        val activeTrackLesson = activeLesson.tracks[validTrack] ?: activeLesson.tracks.values.first()
        val completionKey = "${activeLesson.monthKey}:$validTrack"
        val isCompleted = s2w13.completedLessonKeys.contains(completionKey)

        val customTopic = s2w13.activeTablePromptTopic.trim()
        val prompts = listOf(
            "Round-Robin Win (2 min): What is 1 concrete ${customTopic.ifBlank { activeLesson.coreTheme.lowercase() }} win your unit pulled off recently?",
            "Hands-On Table Solve (5 min): ${activeTrackLesson.tableExercise10Min}${if (customTopic.isNotBlank()) " (Focus: $customTopic)" else ""}",
            "30-Day Take-Home Commit (3 min): Which single action (${activeTrackLesson.takeHomeAction}) will each leader bring back to their next unit meeting?"
        )

        val bullets = listOf(
            s2w13.bullet1ActionAndDate.trim(),
            s2w13.bullet2ActionAndDate.trim(),
            s2w13.bullet3ActionAndDate.trim()
        ).filter { it.isNotEmpty() }
        val totalWords = bullets.joinToString(" ").split(Regex("\\s+")).count { it.isNotBlank() }
        val targetMins = s2w13.targetOpeningMinutes.coerceIn(3, 15)
        val estimatedMins = maxOf(targetMins, 3 + ceil(totalWords / 110.0).toInt()).coerceIn(3, 15)
        val underTen = targetMins <= 10 && estimatedMins <= 10

        val pulseQuestion = s2w13.pulseQuestionText.trim().ifBlank {
            "What 1 topic or resource would help your Frontier unit most at next month's Roundtable?"
        }
        val rtDate = state.roundtable.nextMeetingDate.ifBlank { today.toString() }
        val venue = state.roundtable.location.ifBlank { "Christ Lutheran Church, 325 Covered Bridge Rd, Oley, PA 19547" }
        val pulseQr = buildString {
            appendLine("FRONTIER OLEY ROUNDTABLE — 1-QUESTION PULSE ($rtDate)")
            appendLine("Venue: $venue")
            appendLine("Question: $pulseQuestion")
            append("Reply to RTC Andy Rimby / UC Team before leaving fellowship hall!")
        }

        val badge = if (underTen) {
            "RT <10m ✓ • ${s2w13.completedLessonKeys.size} Lessons"
        } else {
            "RT ${estimatedMins}m • Trim Opening"
        }

        return OleyRtInteractiveEvalKt(
            activeLesson = activeLesson,
            activeTrackLesson = activeTrackLesson,
            activeLessonCompletionKey = completionKey,
            isActiveLessonCompleted = isCompleted,
            tableDiscussionPrompts = prompts,
            populatedBulletsCount = bullets.size,
            estimatedOpeningMinutes = estimatedMins,
            openingUnderTenMinCompliant = underTen,
            pulseQrPayloadText = pulseQr,
            firstTimeUnitsCount = s2w13.firstTimeUnitCodes.size,
            compactBadge = badge
        )
    }

    fun buildOleyRtFacilitationPacketText(
        state: FieldhouseState,
        today: LocalDate = LocalDate.now()
    ): String {
        val eval = evaluateOleyRtInteractiveSuite(state, today)
        val s2w11 = state.season2Wave11Operations
        val s2w12 = state.season2Wave12Operations
        val s2w13 = state.season2Wave13Operations
        val venue = state.roundtable.location.ifBlank { "Christ Lutheran Church, 325 Covered Bridge Rd, Oley, PA 19547" }

        return buildString {
            appendLine("FRONTIER DISTRICT (05) OLEY ROUNDTABLE FACILITATION & TABLE EXERCISE PACKET")
            appendLine("Venue: $venue")
            appendLine("Facilitator: ${state.profileOverride.name} (with RTC/DC Andy Rimby & DE Abby Wertman)")
            appendLine()
            appendLine("1. OPENING ANNOUNCEMENTS — 3-BULLET DISCIPLINE (${eval.estimatedOpeningMinutes} MIN / <=10 MIN TARGET):")
            appendLine("• Bullet 1: ${s2w13.bullet1ActionAndDate.ifBlank { "(Set Action + Date + QR/Link #1)" }}")
            appendLine("• Bullet 2: ${s2w13.bullet2ActionAndDate.ifBlank { "(Set Action + Date + QR/Link #2)" }}")
            appendLine("• Bullet 3: ${s2w13.bullet3ActionAndDate.ifBlank { "(Set Action + Date + QR/Link #3)" }}")
            appendLine()
            appendLine("2. FIRST-TIME ATTENDEE WELCOME & 15-MIN NEW CUB LEADER HUDDLE:")
            appendLine("• Greeter: ${s2w13.firstTimeGreeterAdult.ifBlank { "Assigned UC Greeter" }} | Name Tags & Coffee: ${if (s2w13.nameTagsAndCoffeeReady) "Ready ✓" else "Prep"}")
            appendLine("• First-Time Leaders Welcomed: ${s2w13.firstTimeAttendeesCount} | Units Checked Off: ${if (s2w13.firstTimeUnitCodes.isNotEmpty()) s2w13.firstTimeUnitCodes.joinToString(", ") else "None logged yet"}")
            appendLine("• New Cub Huddle Host: ${s2w12.rtNewCubLeaderHuddle.huddleHostAdult.ifBlank { state.profileOverride.name }} (${s2w12.rtNewCubLeaderHuddle.firstTimeCubLeadersWelcomedCount} new Cub leaders)")
            appendLine()
            appendLine("3. FEATURED BREAKOUT LESSON (${eval.activeLesson.monthLabel} — ${s2w13.selectedLessonTrack.uppercase()}):")
            appendLine("• Session: ${eval.activeTrackLesson.title}")
            appendLine("• 5-Min Demo Hook: ${eval.activeTrackLesson.demoHook5Min}")
            if (s2w13.customLessonAdaptationNote.isNotBlank()) {
                appendLine("• Oley Room Adaptation: ${s2w13.customLessonAdaptationNote.trim()}")
            }
            if (s2w11.rtScoutsBsaPlcClinic.clinicFocusTopic.isNotBlank()) {
                appendLine("• Scouts BSA PLC & Retention Clinic: ${s2w11.rtScoutsBsaPlcClinic.clinicFocusTopic.trim()} (${s2w11.rtScoutsBsaPlcClinic.facilitatorAdult.ifBlank { "Troop Breakout Team" }})")
            }
            appendLine()
            appendLine("4. 10-MINUTE CHRIST LUTHERAN FELLOWSHIP TABLE PROMPTS:")
            eval.tableDiscussionPrompts.forEachIndexed { idx, p ->
                appendLine("  ${idx + 1}) $p")
            }
            appendLine()
            appendLine("5. POST-ROUNDTABLE \"1-QUESTION PULSE\" FOR ANDY RIMBY:")
            appendLine("• Pulse Question: ${s2w13.pulseQuestionText.ifBlank { "What 1 topic or resource would help your Frontier unit most next month?" }}")
            appendLine("• Responses Captured: ${s2w13.pulseResponsesLoggedCount} | Top Action Item for Andy & Staff: ${s2w13.pulseTopActionForAndy.ifBlank { "None logged yet" }}")
            appendLine()
            append("(Sanitized Frontier Roundtable facilitation sheet — zero Youth PII & zero private commissioner staff notes.)")
        }
    }

    // =========================================================================
    // WAVE 14 EVALUATOR & TROOP 377F FUNDRAISING / STEWARDSHIP BRIEF
    // =========================================================================

    data class EvaluatedFundraiserRowKt(
        val row: Troop377FundraiserLedgerRowKt,
        val netProfitDollars: Double,
        val marginPct: Int,
        val netDollarsPerVolunteerHour: Double
    )

    data class Troop377Wave14EvalKt(
        val evaluatedCampaigns: List<EvaluatedFundraiserRowKt>,
        val totalGrossDollars: Double,
        val totalNetProfitDollars: Double,
        val topYieldCampaignLabel: String,
        val sponsorsTotalCount: Int,
        val sponsorsFullyThankedCount: Int,
        val pickupAdultsAssignedCount: Int,
        val pickupSuppliesPackedCount: Int,
        val remainingExtraUnitsCount: Int,
        val netDayOfProceedsAfterStartingBankDollars: Double,
        val dualAdultCountVerified: Boolean,
        val form34427ChecksPassedCount: Int,
        val form34427Compliant: Boolean,
        val compactBadge: String
    )

    fun evaluateTroop377MultiFundraiserAndStewardship(state: FieldhouseState): Troop377Wave14EvalKt {
        val s2w14 = state.season2Wave14Operations
        var totalGross = 0.0
        var totalNet = 0.0

        val evaluated = s2w14.campaignRows.map { row ->
            val net = ((row.grossReceiptsDollars - row.directCostsDollars) * 100.0).roundToInt() / 100.0
            val margin = if (row.grossReceiptsDollars > 0.0) {
                ((net / row.grossReceiptsDollars) * 100.0).roundToInt()
            } else 0
            val perHr = if (row.volunteerHoursTotal > 0.0) {
                ((net / row.volunteerHoursTotal) * 10.0).roundToInt() / 10.0
            } else 0.0
            totalGross += row.grossReceiptsDollars
            totalNet += net
            EvaluatedFundraiserRowKt(row, net, margin, perHr)
        }

        totalGross = (totalGross * 100.0).roundToInt() / 100.0
        totalNet = (totalNet * 100.0).roundToInt() / 100.0

        val topRow = evaluated.maxByOrNull { it.netProfitDollars }
        val topLabel = if (topRow != null && topRow.netProfitDollars > 0.0) {
            "${topRow.row.campaignLabel} ($${topRow.netProfitDollars.roundToInt()} net)"
        } else "Add campaign numbers to compare"

        val sponsorsTotal = s2w14.sponsorStewardshipRows.size
        val sponsorsThanked = s2w14.sponsorStewardshipRows.count { it.thankYouLetterSent }

        val pickup = s2w14.pickupDayLogistics
        val adultsAssigned = pickup.shiftAssignmentsByAdult.values.count { it.isNotBlank() }
        val suppliesPacked = listOf(
            pickup.foldingTablesAndSignsPacked,
            pickup.cashBoxReceiptBookAndPensPacked,
            pickup.masterOrderSheetsAndHighlightersPacked,
            pickup.handSanitizerGlovesAndBagsPacked
        ).count { it }

        val recon = s2w14.dayOfCashReconciliation
        val remainingExtra = maxOf(0, recon.extraDozensOrBagsOnHandCount - recon.extraUnitsSoldDayOfCount)
        val cashAboveBank = maxOf(0.0, recon.dayOfCashCountedDollars - recon.startingCashBankDollars)
        val netDayOf = ((cashAboveBank + recon.dayOfDigitalQrTotalDollars) * 100.0).roundToInt() / 100.0
        val dualCountOk = recon.twoAdultDualCountInitialsNote.trim().length >= 2

        val app = s2w14.moneyEarningAppChecklist
        val checksPassed = listOf(
            app.submittedToCouncil14DaysPrior,
            app.charteredOrgAndCommitteeApproved,
            app.productValueForPriceVerified,
            app.noGamblingRafflesOrSolicitationVerified,
            app.twoDeepAndYouthSafetyPlanAttached
        ).count { it }
        val compliant = checksPassed == 5

        val badge = if (compliant) {
            "Form 34427 ✓ • $${totalNet.roundToInt()} Net"
        } else {
            "Form 34427 $checksPassed/5 • ${evaluated.size} Camp."
        }

        return Troop377Wave14EvalKt(
            evaluatedCampaigns = evaluated,
            totalGrossDollars = totalGross,
            totalNetProfitDollars = totalNet,
            topYieldCampaignLabel = topLabel,
            sponsorsTotalCount = sponsorsTotal,
            sponsorsFullyThankedCount = sponsorsThanked,
            pickupAdultsAssignedCount = adultsAssigned,
            pickupSuppliesPackedCount = suppliesPacked,
            remainingExtraUnitsCount = remainingExtra,
            netDayOfProceedsAfterStartingBankDollars = netDayOf,
            dualAdultCountVerified = dualCountOk,
            form34427ChecksPassedCount = checksPassed,
            form34427Compliant = compliant,
            compactBadge = badge
        )
    }

    fun buildTroop377FundraiserAndStewardshipBriefText(state: FieldhouseState): String {
        val eval = evaluateTroop377MultiFundraiserAndStewardship(state)
        val s2w14 = state.season2Wave14Operations
        val recon = s2w14.dayOfCashReconciliation
        return buildString {
            appendLine("TROOP 377F MULTI-CAMPAIGN FUNDRAISING, SPONSOR STEWARDSHIP & RECONCILIATION BRIEF")
            appendLine("Prepared by: ${state.profileOverride.name} (ASM & Special Events Chair — Troop 377F)")
            appendLine()
            appendLine("1. MULTI-FUNDRAISER COMPARISON (${eval.evaluatedCampaigns.size} CAMPAIGN(S) TRACKED):")
            if (eval.evaluatedCampaigns.isEmpty()) {
                appendLine("• No campaign figures entered yet (clean-slate baseline).")
            } else {
                eval.evaluatedCampaigns.forEach { c ->
                    val hrPart = if (c.netDollarsPerVolunteerHour > 0.0) " • $${c.netDollarsPerVolunteerHour}/vol-hr" else ""
                    appendLine("• ${c.row.campaignLabel} [${c.row.campaignType}]: Gross $${"%.2f".format(c.row.grossReceiptsDollars)} - Cost $${"%.2f".format(c.row.directCostsDollars)} = Net $${"%.2f".format(c.netProfitDollars)} (${c.marginPct}% margin$hrPart)")
                }
            }
            appendLine("• Total Net Proceeds: $${"%.2f".format(eval.totalNetProfitDollars)} | Top Yield: ${eval.topYieldCampaignLabel}")
            appendLine()
            appendLine("2. BUSINESS HOST & SPONSOR STEWARDSHIP (${eval.sponsorsFullyThankedCount}/${eval.sponsorsTotalCount} THANKED):")
            if (s2w14.sponsorStewardshipRows.isEmpty()) {
                appendLine("• No sponsor hosts logged yet.")
            } else {
                s2w14.sponsorStewardshipRows.forEach { s ->
                    val rebook = if (s.targetRebookDate.isNotBlank()) " | Re-Book: ${s.targetRebookDate}" else ""
                    appendLine("• ${s.businessOrHostName} (${s.hostedEventLabel.ifBlank { "Host" }}): Thank-You ${if (s.thankYouLetterSent) "Sent ✓" else "Pending"} | Certificate ${if (s.certificatePresented) "Presented ✓" else "Pending"}$rebook")
                }
            }
            appendLine()
            appendLine("3. PICKUP-DAY ADULT SHIFTS (${eval.pickupAdultsAssignedCount}/5) & TABLE SUPPLIES (${eval.pickupSuppliesPackedCount}/4):")
            s2w14.pickupDayLogistics.shiftAssignmentsByAdult.forEach { (adult, shift) ->
                appendLine("• $adult: ${shift.ifBlank { "Shift Unassigned" }}")
            }
            appendLine()
            appendLine("4. DAY-OF CASH & EXTRA-INVENTORY RECONCILIATION:")
            appendLine("• Starting Bank: $${"%.2f".format(recon.startingCashBankDollars)} | Cash Counted: $${"%.2f".format(recon.dayOfCashCountedDollars)} | Digital/QR: $${"%.2f".format(recon.dayOfDigitalQrTotalDollars)} -> Net Day-Of Sales: $${"%.2f".format(eval.netDayOfProceedsAfterStartingBankDollars)}")
            appendLine("• Extra Sold: ${recon.extraUnitsSoldDayOfCount}/${recon.extraDozensOrBagsOnHandCount} (${eval.remainingExtraUnitsCount} left) | Unclaimed: ${recon.unclaimedPreordersCount} | Dual-Adult Initials: ${recon.twoAdultDualCountInitialsNote.ifBlank { "Pending" }}")
            appendLine()
            appendLine("5. COUNCIL UNIT MONEY-EARNING APPLICATION (FORM 34427): ${eval.form34427ChecksPassedCount}/5 CHECKS (${if (eval.form34427Compliant) "READY ✓" else "INCOMPLETE"})")
            appendLine()
            append("(Sanitized Troop 377F treasurer & committee summary — aggregate counts only, zero Youth PII.)")
        }
    }
}
