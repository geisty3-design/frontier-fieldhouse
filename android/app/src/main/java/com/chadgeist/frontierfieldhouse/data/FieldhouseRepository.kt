package com.chadgeist.frontierfieldhouse.data

import android.content.Context
import com.chadgeist.frontierfieldhouse.model.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.Instant

object FieldhouseSeedAndCodec {

    val TROOP_377_TEAM = listOf(
        "Jenna Savitsky",
        "Caryn",
        "Lauren Brensinger",
        "Ryan Parsons",
        "Chad Geist"
    )

    fun createSeedState(): FieldhouseState {
        return FieldhouseState(
            schemaVersion = 1,
            frontierOnlyFilter = true,
            updatedAt = "2026-12-18T19:00:00.000Z",
            units = listOf(
                FrontierUnit(
                    id = "pack-307",
                    name = "Pack 307",
                    unitType = "Pack",
                    number = "307",
                    pairedGroup = null,
                    charteredOrg = "Frontier Community Charter Partner",
                    meetingNight = "Tuesdays • 6:30 PM",
                    meetingLocation = "Fellowship Hall — Frontier District",
                    annualTargetContacts = 5,
                    health = HealthPulse(3, 4, 4, 4, 3),
                    confidentialCoachingNote = "Support Cubmaster & Committee Chair on pre-Dec 31 grace-period renewals and spring AOL bridging visits.",
                    leaders = listOf(
                        UnitLeader("p307-cm", "Cubmaster", "", "Primary program lead"),
                        UnitLeader("p307-cc", "Committee Chair", "", "Roster & my.scouting renewals")
                    )
                ),
                FrontierUnit(
                    id = "pack-333",
                    name = "Pack 333",
                    unitType = "Pack",
                    number = "333",
                    pairedGroup = null,
                    charteredOrg = "Frontier Valley Charter Partner",
                    meetingNight = "Wednesdays • 6:30 PM",
                    meetingLocation = "Parish Activity Basement — Frontier District",
                    annualTargetContacts = 5,
                    health = HealthPulse(3, 3, 4, 3, 3),
                    confidentialCoachingNote = "Due for warm in-person pack night visit; review Jan 1 active-registration cutoff and AOL crossover plans.",
                    leaders = listOf(
                        UnitLeader("p333-cm", "Cubmaster", "", "Den leader coordination"),
                        UnitLeader("p333-cc", "Committee Chair", "", "SAFEguarding & renewal check")
                    )
                ),
                FrontierUnit(
                    id = "pack-358",
                    name = "Pack 358",
                    unitType = "Pack",
                    number = "358",
                    pairedGroup = "358",
                    charteredOrg = "358 Shared Charter Partner",
                    meetingNight = "Mondays • 6:30 PM",
                    meetingLocation = "Charter Social Hall — Frontier District",
                    annualTargetContacts = 5,
                    health = HealthPulse(4, 4, 5, 4, 4),
                    confidentialCoachingNote = "Strong Pack-to-Troop 358 relationship; confirm 1 paid renewal sync with council registrar before Dec 31.",
                    leaders = listOf(
                        UnitLeader("p358-1", "Key 3 / Unit Leader", "Terence Wade", "358 leadership team"),
                        UnitLeader("p358-2", "Key 3 / Committee", "William Lander", "358 leadership team"),
                        UnitLeader("p358-3", "Unit Leadership", "Michael Lenhart", "358 shared Pack/Troop"),
                        UnitLeader("p358-4", "Unit Leadership", "Robert Wright", "358 shared Pack/Troop")
                    )
                ),
                FrontierUnit(
                    id = "troop-358",
                    name = "Troop 358",
                    unitType = "Troop",
                    number = "358",
                    pairedGroup = "358",
                    charteredOrg = "358 Shared Charter Partner",
                    meetingNight = "Mondays • 7:00 PM",
                    meetingLocation = "Charter Youth Room — Frontier District",
                    annualTargetContacts = 5,
                    health = HealthPulse(4, 5, 4, 4, 4),
                    confidentialCoachingNote = "Prepping PLC for Klondike Derby sled stations and welcoming Pack 358 AOL Scouts for winter visit.",
                    leaders = listOf(
                        UnitLeader("t358-1", "Key 3 / Unit Leader", "Terence Wade", "358 leadership team"),
                        UnitLeader("t358-2", "Key 3 / Committee", "William Lander", "358 leadership team"),
                        UnitLeader("t358-3", "Unit Leadership", "Michael Lenhart", "358 shared Pack/Troop"),
                        UnitLeader("t358-4", "Unit Leadership", "Robert Wright", "358 shared Pack/Troop")
                    )
                ),
                FrontierUnit(
                    id = "pack-585",
                    name = "Pack 585",
                    unitType = "Pack",
                    number = "585",
                    pairedGroup = "585",
                    charteredOrg = "585 Shared Charter Partner",
                    meetingNight = "Thursdays • 6:30 PM",
                    meetingLocation = "585 Meeting Hall — Frontier District",
                    annualTargetContacts = 5,
                    health = HealthPulse(3, 3, 4, 3, 3),
                    confidentialCoachingNote = "Coordinate with Devin on winter pack visit, capture den/committee names, and review AOL bridging.",
                    leaders = listOf(
                        UnitLeader("p585-1", "Key Unit Contact", "Devin", "585 primary contact"),
                        UnitLeader("p585-2", "Cubmaster", "", ""),
                        UnitLeader("p585-3", "Committee Chair", "", "")
                    )
                ),
                FrontierUnit(
                    id = "troop-585",
                    name = "Troop 585",
                    unitType = "Troop",
                    number = "585",
                    pairedGroup = "585",
                    charteredOrg = "585 Shared Charter Partner",
                    meetingNight = "Thursdays • 7:00 PM",
                    meetingLocation = "585 Meeting Hall — Frontier District",
                    annualTargetContacts = 5,
                    health = HealthPulse(4, 4, 4, 4, 4),
                    confidentialCoachingNote = "Share Jan 1, 2027 GTA 7.0.4.3 advancement grandfathering summary and confirm First Aid Meet / Klondike patrol count.",
                    leaders = listOf(
                        UnitLeader("t585-1", "Key Unit Contact", "Devin", "585 primary contact"),
                        UnitLeader("t585-2", "Scoutmaster", "", ""),
                        UnitLeader("t585-3", "Committee Chair", "", "")
                    )
                )
            ),
            contacts = listOf(
                UnitContactEntry(
                    id = "cnt-358-pack-dec",
                    unitId = "pack-358",
                    unitName = "Pack 358",
                    contactDate = "2026-12-09",
                    contactFormat = "District Event",
                    leadersSpokenWith = "Terence Wade, William Lander",
                    strengthsObserved = "Welcoming Cub Scout program energy and proactive family follow-up on winter renewals.",
                    collaborativeGoals = "Close remaining pre-Dec 31 renewals and schedule Jan/Feb AOL visit with Troop 358.",
                    followUpAction = "Verify 1 paid family renewal syncs cleanly on council roster with Abby Wertman.",
                    followUpDueDate = "2026-12-28",
                    syncedToMyScouting = true,
                    createdAt = "2026-12-09T23:30:00.000Z",
                    updatedAt = "2026-12-09T23:30:00.000Z"
                ),
                UnitContactEntry(
                    id = "cnt-358-troop-dec",
                    unitId = "troop-358",
                    unitName = "Troop 358",
                    contactDate = "2026-12-09",
                    contactFormat = "District Event",
                    leadersSpokenWith = "Michael Lenhart, Robert Wright",
                    strengthsObserved = "Youth-led patrol planning underway for winter outings; current SAFEguarding/YPT awareness.",
                    collaborativeGoals = "Review Jan 1, 2027 rank/MB grandfathering guidance and confirm Klondike patrol count.",
                    followUpAction = "Send 1-page 2027 GTSS & GTA redline summary ahead of first January meeting.",
                    followUpDueDate = "2027-01-05",
                    syncedToMyScouting = true,
                    createdAt = "2026-12-09T23:35:00.000Z",
                    updatedAt = "2026-12-09T23:35:00.000Z"
                ),
                UnitContactEntry(
                    id = "cnt-585-troop-dec",
                    unitId = "troop-585",
                    unitName = "Troop 585",
                    contactDate = "2026-12-03",
                    contactFormat = "Phone/Text",
                    leadersSpokenWith = "Devin",
                    strengthsObserved = "Responsive communication and steady winter troop calendar focus.",
                    collaborativeGoals = "Schedule an in-person January visit to meet full adult team and capture updated roster roles.",
                    followUpAction = "Confirm Thursday meeting calendar for mid-January paired 585 visit.",
                    followUpDueDate = "2027-01-08",
                    syncedToMyScouting = false,
                    createdAt = "2026-12-03T20:15:00.000Z",
                    updatedAt = "2026-12-03T20:15:00.000Z"
                ),
                UnitContactEntry(
                    id = "cnt-585-pack-nov",
                    unitId = "pack-585",
                    unitName = "Pack 585",
                    contactDate = "2026-11-21",
                    contactFormat = "Email Outreach",
                    leadersSpokenWith = "Devin",
                    strengthsObserved = "Helpful feedback during Frontier dropped-youth family check-ins.",
                    collaborativeGoals = "Reconnect after holiday break to support late-renewing Cub families and AOL crossover planning.",
                    followUpAction = "Follow up on 1 bounced outreach email via phone/text and book January pack visit.",
                    followUpDueDate = "2026-12-23",
                    syncedToMyScouting = true,
                    createdAt = "2026-11-21T18:00:00.000Z",
                    updatedAt = "2026-11-21T18:00:00.000Z"
                ),
                UnitContactEntry(
                    id = "cnt-307-pack-nov",
                    unitId = "pack-307",
                    unitName = "Pack 307",
                    contactDate = "2026-11-19",
                    contactFormat = "In-Person Visit",
                    leadersSpokenWith = "Pack 307 Cubmaster & Committee Chair",
                    strengthsObserved = "Positive den energy and welcoming parent engagement during pack gathering.",
                    collaborativeGoals = "Ensure returning youth and two-deep leaders complete active renewal prior to Dec 31 grace-period end.",
                    followUpAction = "Quick pre-New-Year check-in call on my.scouting renewal queue.",
                    followUpDueDate = "2026-12-27",
                    syncedToMyScouting = true,
                    createdAt = "2026-11-19T23:55:00.000Z",
                    updatedAt = "2026-11-19T23:55:00.000Z"
                ),
                UnitContactEntry(
                    id = "cnt-333-pack-nov",
                    unitId = "pack-333",
                    unitName = "Pack 333",
                    contactDate = "2026-11-10",
                    contactFormat = "Phone/Text",
                    leadersSpokenWith = "Pack 333 Key 3 Contact",
                    strengthsObserved = "Committed core volunteers keeping den meetings consistent.",
                    collaborativeGoals = "Support winter renewal wrap-up and share nearby Frontier Troop bridging options if needed.",
                    followUpAction = "Priority outreach — over 35 days since last logged touchpoint.",
                    followUpDueDate = "2026-12-22",
                    syncedToMyScouting = true,
                    createdAt = "2026-11-10T19:20:00.000Z",
                    updatedAt = "2026-11-10T19:20:00.000Z"
                )
            ),
            droppedYouthOutreach = DroppedYouthOutreachState(
                activePaidRenewalNeedsSync = 1,
                confirmedSteppingBackOrMoved = 7,
                bouncedEmailsForPhoneText = 2,
                awaitingReply = 18,
                lastUpdated = "2026-12-18",
                initialsAndUnitNotes = "Aggregate across Packs 307, 333, 358 & 585 (28 families total — NO youth PII): 1 paid active renewal pending council registrar roster sync; 2 bounced emails queued for phone/text follow-up."
            ),
            renewalBridgingChecklist = listOf(
                ChecklistItem(
                    "ren-dec31-grace",
                    "Dec 31, 2026 End of Membership Grace Periods",
                    "Active registration required Jan 1, 2027 across all 6 Frontier units.",
                    false,
                    "2026-12-31"
                ),
                ChecklistItem(
                    "ren-ypt-safeguarding",
                    "Adult YPT / SAFEguarding Youth Currency Audit",
                    "Verify Key 3 and outing leaders hold current SAFEguarding past Jan 1.",
                    false,
                    "2026-12-30"
                ),
                ChecklistItem(
                    "ren-aol-bridging",
                    "AOL-to-Troop Bridging & Fit Options Check",
                    "Support AOL dens and share nearby active Frontier Troop bridging options if a family needs a new fit.",
                    false,
                    "2027-01-25"
                ),
                ChecklistItem(
                    "ren-feb2028-cycle",
                    "Common February 2028 Unit Renewal Cycle Orientation",
                    "Coach committees on transition toward unit-managed common February 2028 renewal cycle.",
                    false,
                    "2027-02-10"
                )
            ),
            milestones = listOf(
                DistrictMilestone("ms-1", "Phone/Text Follow-Up on 2 Bounced Dropped-Youth Emails", "2026-12-21", "Commissioner", true, "Packs 307/333/358/585"),
                DistrictMilestone("ms-2", "Pack 333 & Pack 307 Pre-Cutoff Renewal Check-In", "2026-12-27", "Commissioner", true, "Frontier District"),
                DistrictMilestone("ms-council", "Hawk Mountain Council Office Holiday Inventory Closure", "2026-12-29", "Council", false, "Reading Service Center"),
                DistrictMilestone("ms-3", "Membership Grace Periods End (Active Reg Required Jan 1)", "2026-12-31", "2027 Policy", true, "my.scouting"),
                DistrictMilestone("ms-4", "Jan 1, 2027 Advancement Grandfathering & GTSS Live", "2027-01-01", "2027 Policy", true, "Scouting America"),
                DistrictMilestone("ms-5", "2nd Wed Frontier Commissioner Mtg (6:15) & Roundtable (7:00)", "2027-01-13", "Roundtable", true, "Frontier RT Hall"),
                DistrictMilestone("ms-6", "Troop 377 Krispy Kreme & Giving Bean Delivery Day", "2027-02-08", "Troop 377", true, "Troop 377 Sorting Hub")
            ),
            roundtable = RoundtableCadenceState(
                nextMeetingDate = "2027-01-13",
                location = "Frontier District Roundtable Hall • 2nd Wednesday",
                commissionerStaffAgenda = listOf(
                    ChecklistItem("dc-1", "6:15 PM — 6-Unit Contact Metrics & my.scouting Sync Check", "Review green/amber/red touchpoints with Andy Rimby."),
                    ChecklistItem("dc-2", "Frontier Dropped-Youth Outreach Rollup (28 Families)", "Share status with Andy Rimby & DE Abby Wertman: 1 paid renewal needing registrar sync, 2 bounced emails."),
                    ChecklistItem("dc-3", "Jan 1 Active-Registration & AOL Bridging Watchlist", "Confidential commissioner cabinet check-in.")
                ),
                commissionerPrivateNotes = "Bring printed 1-page summary of Early 2027 GTSS updates (overnight female leader scope, e-scooters prohibited, STCA 5-yr recert).",
                roundtableOpeningAgenda = listOf(
                    ChecklistItem("rt-1", "7:00 PM — Flag Ceremony, Scout Oath & Scout Law", "Welcome Frontier Pack & Troop leaders."),
                    ChecklistItem("rt-2", "SAFEguarding Youth & Early 2027 GTSS Redline Spotlight", "Overnight female adult scope update, e-scooter prohibition, no 1-on-1 transport."),
                    ChecklistItem("rt-3", "District Activities Push: Klondike Derby & First Aid Meet", "Collect patrol headcounts and station volunteers.")
                ),
                workshopMonthTheme = "January 2027 • Navigating 2027 GTSS, Advancement & Winter Outings",
                workshopAudience = "Combined Cub Scout & Scouts BSA Unit Leaders",
                workshopBreakoutTopic = "Practical Field Guide: Jan 1 Advancement Grandfathering (GTA 7.0.4.3), Zero-Grace Renewals & Winter Patrol Readiness",
                workshopTakeaways = "1) Fairly applying GTA 7.0.4.3 for Scouts underway before Jan 1; 2) Outing seatbelt & two-deep pre-flight check; 3) Smooth AOL-to-Troop winter visits.",
                workshopChecklist = listOf(
                    ChecklistItem("wk-1", "Print 25 copies of 1-page 2027 GTSS & GTA Quick-Reference Sheet", completed = true),
                    ChecklistItem("wk-2", "Bring Klondike Derby station map & volunteer sign-up clipboard", completed = false),
                    ChecklistItem("wk-3", "Confirm flipchart/projector setup with Andy Rimby by 6:05 PM", completed = false)
                )
            ),
            districtActivities = listOf(
                DistrictActivityCard(
                    id = "act-klondike-2027",
                    title = "Frontier Klondike Derby Station Planning",
                    dateLabel = "Winter 2027 • Frontier District",
                    stage = "Ready / Active",
                    isFrontier = true,
                    volunteerLeads = "Chad Geist (Activities Lead), Andy Rimby, Abby Wertman & Station Mayors",
                    gearBins = "Bins #1–#3: Station stakes, rescue throw ropes, scoring clipboards, warming jugs",
                    facilityNotes = "Confirm sled inspection lane, warming shelter stove fuel, and two-deep adult station coverage.",
                    patrolCount = 14,
                    retrospectiveNotes = "Keep sled gear inspection tight at check-in so patrols launch on time.",
                    checklist = listOf(
                        ChecklistItem("kl-1", "Finalize 6 skill stations & Mayor volunteer assignments", completed = true),
                        ChecklistItem("kl-2", "Distribute sled gear checklist & scoring rubric at Roundtable", completed = true),
                        ChecklistItem("kl-3", "Confirm patrol counts from Troops 358, 585, 377 & neighbors", completed = false)
                    )
                ),
                DistrictActivityCard(
                    id = "act-first-aid-meet",
                    title = "Frontier District First Aid Meet",
                    dateLabel = "Spring Cycle / Reusable Template & Retro • Frontier District",
                    stage = "Planning",
                    isFrontier = true,
                    volunteerLeads = "Chad Geist, Frontier EMT/Medical Judges, Andy Rimby",
                    gearBins = "First Aid Scenario Totes A & B: moulage kit, bandages, splints, rubric pads",
                    facilityNotes = "Large gymnasium floor with 2-patrol buffer spacing; quiet scoring table for judges.",
                    patrolCount = 16,
                    retrospectiveNotes = "Pre-brief judges 30 mins early for uniform rubric scoring; print scenario cards in 16pt bold for dim gym lighting.",
                    checklist = listOf(
                        ChecklistItem("fa-1", "Lock host gymnasium date & COI request with Abby Wertman", completed = true),
                        ChecklistItem("fa-2", "Refresh 5 realistic patrol triage scenarios", completed = false),
                        ChecklistItem("fa-3", "Recruit 8 medical/adult judges (non-1-on-1 floor layout)", completed = false)
                    )
                ),
                DistrictActivityCard(
                    id = "act-council-dinner",
                    title = "Hawk Mountain Council Annual Recognition Dinner (Council-Wide)",
                    dateLabel = "Spring 2027 • Council-Wide Non-Frontier Listing",
                    stage = "Planning",
                    isFrontier = false,
                    volunteerLeads = "Hawk Mountain Council Program Committee",
                    gearBins = "N/A",
                    facilityNotes = "Hidden by default when Frontier Only filter is ON.",
                    patrolCount = 0,
                    retrospectiveNotes = "Council-wide calendar listing.",
                    checklist = listOf(
                        ChecklistItem("cd-1", "Submit Frontier volunteer recognition nominations", completed = false)
                    )
                )
            ),
            troopCampaigns = listOf(
                TroopEventCampaign(
                    id = "trp-krispy-givingbean-2027",
                    title = "Krispy Kreme & Giving Bean Winter Fundraiser",
                    status = "Active",
                    keyDateLabel = "Delivery Day: Sunday, February 8, 2027",
                    cutoffNote = "Final Scout order sheets & payment reconciliation cutoff: January 29, 2027 at Troop 377 meeting.",
                    sortingAndDeliveryPlan = "Feb 8, 2027 Logistics: 7:15 AM unload & master count; 7:45 AM patrol-table sorting pairing Krispy Kreme dozens with Giving Bean bags; 9:00–11:30 AM family pickup with two-deep supervision.",
                    summaryNotes = "Funds support 2027 HMSR Summer Camp & winter troop program.",
                    collaborators = listOf("Chad Geist", "Jenna Savitsky", "Caryn", "Lauren Brensinger", "Ryan Parsons"),
                    targetUnitsOrGoal = "250 Krispy Kreme Dozens + 140 Giving Bean Bags",
                    currentProgressLabel = "165 Dozens • 92 Coffee/Tea Bags Logged",
                    checklist = listOf(
                        ChecklistItem("kk-1", "Distribute Scout order forms & Giving Bean sheets", completed = true, assignee = "Chad Geist"),
                        ChecklistItem("kk-2", "Mid-campaign order push & family reminder", completed = false, dueDate = "2027-01-15", assignee = "Jenna Savitsky"),
                        ChecklistItem("kk-3", "Reconcile Scout order totals & payments", completed = false, dueDate = "2027-01-29", assignee = "Caryn"),
                        ChecklistItem("kk-4", "Submit master wholesale order", completed = false, dueDate = "2027-01-31", assignee = "Lauren Brensinger"),
                        ChecklistItem("kk-5", "Set up Feb 8 sorting tables & pickup sheets", completed = false, dueDate = "2027-02-08", assignee = "Ryan Parsons")
                    )
                ),
                TroopEventCampaign(
                    id = "trp-christmas-trivia-2026",
                    title = "Christmas Trivia Night & Bake Sale at Raymour & Flanigan",
                    status = "Archived",
                    keyDateLabel = "Completed: Thursday, December 10, 2026",
                    cutoffNote = "Completed & reconciled — archived for December 2027 playbook reuse.",
                    sortingAndDeliveryPlan = "Showroom table clusters at Raymour & Flanigan, Scout-in-uniform greeters, 4 holiday trivia rounds + bake sale.",
                    summaryNotes = "Great turnout! Pre-bundle $5/$10 bake sale grab-packs and bring wireless mic next year.",
                    collaborators = listOf("Chad Geist", "Jenna Savitsky", "Caryn", "Lauren Brensinger", "Ryan Parsons"),
                    targetUnitsOrGoal = "Community Holiday Event & Troop Bake Sale",
                    currentProgressLabel = "Completed Dec 10, 2026 • Thank-You Sent",
                    checklist = listOf(
                        ChecklistItem("rf-1", "Confirm Raymour & Flanigan layout", completed = true, assignee = "Chad Geist"),
                        ChecklistItem("rf-2", "Coordinate baked-goods drop-off & allergen tags", completed = true, assignee = "Jenna Savitsky"),
                        ChecklistItem("rf-3", "Reconcile proceeds & store thank-you note", completed = true, assignee = "Caryn")
                    )
                )
            ),
            hmsrCamp = HmsrSummerCampState(
                campDatesLabel = "Summer 2027 • Hawk Mountain Scout Reservation (HMSR)",
                campsiteName = "Troop 377 HMSR Campsite Reservation",
                meritBadgePrepNotes = "Troop Outing Prep Only (personal MBC roster kept separate): Collect Trail-to-First-Class & badge preferences before HMSR portal opens; apply Jan 1, 2027 GTA 7.0.4.3 rules.",
                depositMilestones = listOf(
                    ChecklistItem("hmsr-1", "Confirm Troop 377 HMSR campsite deposit", completed = true, dueDate = "2026-12-01"),
                    ChecklistItem("hmsr-2", "Early-Bird Scout commitment & initial camp deposit", completed = false, dueDate = "2027-02-18"),
                    ChecklistItem("hmsr-3", "HMSR Merit Badge & First-Year Camper sign-up night", completed = false, dueDate = "2027-04-08"),
                    ChecklistItem("hmsr-4", "AHMR Parts A, B & physician Part C turn-in night", completed = false, dueDate = "2027-05-20")
                ),
                adultCoverageRoster = listOf(
                    AdultCoverageSlot("cov-1", "Chad Geist (ASM)", "Sun–Sat (Full Week)", true, true, false),
                    AdultCoverageSlot("cov-2", "Ryan Parsons", "Sun–Wed (First Half)", true, true, false),
                    AdultCoverageSlot("cov-3", "Lauren Brensinger", "Wed–Sat (Second Half)", true, true, true)
                ),
                youthAttendingCount = 18,
                youthPartsABCount = 9,
                youthPartCPhysicalCount = 5,
                adultsAttendingCount = 5,
                adultsPartsABCCount = 3
            ),
            outingCalculator = OutingCalculatorState(
                outingName = "Troop 377 Winter Cabin / Klondike Outing",
                isOvernight = true,
                youthCount = 12,
                femaleYouthAttending = false,
                registered21PlusLeaders = 3,
                registeredFemale21PlusLeaders = 1,
                additionalAdultDrivers = 1,
                vehicles = listOf(
                    OutingVehicle("veh-1", "Chad SUV (7 belts)", 7, false),
                    OutingVehicle("veh-2", "Leader Crew Cab (5 belts)", 5, false),
                    OutingVehicle("veh-3", "Parent Crossover (5 belts)", 5, false)
                )
            ),
            policies = listOf(
                PolicyReferenceCard(
                    id = "pol-gtss-twodeep-2027",
                    category = "Early 2027 GTSS",
                    effectiveBadge = "Early 2027 GTSS",
                    title = "Activity-Wide Two-Deep Leadership & MBC Registration Rule",
                    summary = "Two registered adult leaders 21+ with current YPT/SAFEguarding are required for the Scouting activity as a whole.",
                    bullets = listOf(
                        "Merit Badge Counselor-only registration (Position Code 42) does NOT count toward unit two-deep leadership.",
                        "Strict no one-on-one adult/youth contact applies at all times indoors, outdoors, and online."
                    ),
                    citation = "Scouting America Guide to Safe Scouting — Adult Leadership (Early 2027)",
                    pinned = true
                ),
                PolicyReferenceCard(
                    id = "pol-gtss-female-overnight-2027",
                    category = "Early 2027 GTSS",
                    effectiveBadge = "Early 2027 Redline",
                    title = "Registered Female Adult Leader — Overnight Scope Update",
                    summary = "Updated to apply specifically to OVERNIGHT activities involving female youth rather than daytime-only single-day activities.",
                    bullets = listOf(
                        "Overnight campouts/cabins/summer camp with 1+ female youth MUST have at least one registered female adult leader 21+.",
                        "Daytime-only activities still require two-deep 21+ leadership and strict no-1-on-1 barriers."
                    ),
                    citation = "Scouting America Guide to Safe Scouting — Overnight Leadership (Early 2027)",
                    pinned = true
                ),
                PolicyReferenceCard(
                    id = "pol-gtss-escooters-2027",
                    category = "Early 2027 GTSS",
                    effectiveBadge = "Prohibited Activity",
                    title = "Prohibited Activities Update: E-Scooters Added",
                    summary = "E-scooters are explicitly prohibited alongside the existing e-bike prohibition in Scouting activities.",
                    bullets = listOf(
                        "Applies across unit outings, camp roads/trails, and Scouting events.",
                        "Human-powered bicycles with CPSC helmets remain authorized under cycling safety rules."
                    ),
                    citation = "Scouting America Guide to Safe Scouting — Prohibited Activities (Early 2027)",
                    pinned = false
                ),
                PolicyReferenceCard(
                    id = "pol-gtss-transport-tenting-2027",
                    category = "SAFEguarding & Tenting",
                    effectiveBadge = "Field Critical",
                    title = "Transportation, Separate Tenting & 'Truddy' Rules",
                    summary = "No 1-on-1 in vehicles (except parent with ONLY own child); separate adult/youth tenting in Scouts BSA; <2-yr youth tenting; buddy/truddy rules.",
                    bullets = listOf(
                        "Vehicles: Dedicated seatbelt per passenger; no 1-on-1 adult/youth except a parent driving ONLY their own child.",
                        "Scouts BSA Tenting: Adults always tent separately from youth (including parents).",
                        "Youth Tenting: Same gender and <2-year age gap (or solo tent).",
                        "Buddy System: Same-gender pairs within 2 years, or mixed-gender 'truddy' of 3."
                    ),
                    citation = "Scouting America Guide to Safe Scouting — Accommodations & Transportation",
                    pinned = true
                ),
                PolicyReferenceCard(
                    id = "pol-gtss-stca-2027",
                    category = "Early 2027 GTSS",
                    effectiveBadge = "Jan 2027 Update",
                    title = "Short-Term Camp Administrator (STCA) 5-Year Certificate",
                    summary = "STCA recertification moves to a 5-year certificate validity cycle starting January 2027.",
                    bullets = listOf(
                        "Covers council/district overnight short-term camps (1–3 nights) such as Camporees or overnight Klondikes."
                    ),
                    citation = "Scouting America NCAP / Short-Term Camp Administration (Jan 2027)",
                    pinned = false
                ),
                PolicyReferenceCard(
                    id = "pol-gta-grandfathering-2027",
                    category = "Jan 1, 2027 Advancement",
                    effectiveBadge = "Jan 1, 2027 Live",
                    title = "Grandfathering Rule (Guide to Advancement 7.0.4.3 & 4.0.0.1)",
                    summary = "Scouts starting a badge or rank on/after Jan 1, 2027 use updated requirements; Scouts already underway before Jan 1, 2027 may finish under prior rules.",
                    bullets = listOf(
                        "On/After Jan 1, 2027: New rank or merit badge starts must use the updated 2027 requirements.",
                        "Underway Before Jan 1, 2027: Scouts who already began actual requirement work may complete that specific rank or badge under the prior requirements.",
                        "Advancing to the next rank on/after Jan 1, 2027 uses the 2027 requirements."
                    ),
                    citation = "Scouting America Guide to Advancement 4.0.0.1 & 7.0.4.3",
                    pinned = true
                ),
                PolicyReferenceCard(
                    id = "pol-membership-grace-2027",
                    category = "Membership & Renewal",
                    effectiveBadge = "Cutoff Dec 31, 2026",
                    title = "Grace Periods End Dec 31, 2026 & Feb 2028 Common Cycle",
                    summary = "Active, unexpired registration is required Jan 1, 2027 (zero grace period), transitioning toward the common February 2028 unit renewal cycle.",
                    bullets = listOf(
                        "Verify paid renewals sync properly with council registrar before Jan 1 meetings/outings.",
                        "Orient unit committees during 2027 toward the unit-managed common February 2028 renewal cycle."
                    ),
                    citation = "Scouting America Membership Renewal Policy (Jan 1, 2027)",
                    pinned = true
                )
            )
        )
    }

    // 100% JSON schema compatible with the React PWA Export/Import JSON backup!
    fun encodeToJson(state: FieldhouseState): String {
        val root = JSONObject()
        root.put("schemaVersion", state.schemaVersion)
        root.put("frontierOnlyFilter", state.frontierOnlyFilter)
        root.put("updatedAt", state.updatedAt)

        root.put("units", JSONArray().apply {
            state.units.forEach { u ->
                put(JSONObject().apply {
                    put("id", u.id)
                    put("name", u.name)
                    put("unitType", u.unitType)
                    put("number", u.number)
                    if (u.pairedGroup != null) put("pairedGroup", u.pairedGroup)
                    put("charteredOrg", u.charteredOrg)
                    put("meetingNight", u.meetingNight)
                    put("meetingLocation", u.meetingLocation)
                    if (u.meetingAddress.isNotBlank()) put("meetingAddress", u.meetingAddress)
                    if (u.corName.isNotBlank()) put("corName", u.corName)
                    if (u.lastCorCheckIn.isNotBlank()) put("lastCorCheckIn", u.lastCorCheckIn)
                    put("facilityStatus", u.facilityStatus)
                    put("calendarShared", u.calendarShared)
                    put("budgetPlanReady", u.budgetPlanReady)
                    if (u.updatedAt.isNotBlank()) put("updatedAt", u.updatedAt)
                    put("annualTargetContacts", u.annualTargetContacts)
                    put("confidentialCoachingNote", u.confidentialCoachingNote)
                    put("health", JSONObject().apply {
                        put("membership", u.health.membership)
                        put("leadership", u.health.leadership)
                        put("program", u.health.program)
                        put("advancement", u.health.advancement)
                        put("renewalReadiness", u.health.renewalReadiness)
                    })
                    put("leaders", JSONArray().apply {
                        u.leaders.forEach { l ->
                            put(JSONObject().apply {
                                put("id", l.id)
                                put("role", l.role)
                                put("name", l.name)
                                put("contactNote", l.contactNote)
                                put("yptCurrent", l.yptCurrent)
                                put("positionTrained", l.positionTrained)
                                put("hazardousWeatherTrained", l.hazardousWeatherTrained)
                            })
                        }
                    })
                    if (u.healthHistory.isNotEmpty()) {
                        put("healthHistory", JSONArray().apply {
                            u.healthHistory.forEach { snap ->
                                put(JSONObject().apply {
                                    put("date", snap.date)
                                    put("average", snap.average)
                                    put("health", JSONObject().apply {
                                        put("membership", snap.health.membership)
                                        put("leadership", snap.health.leadership)
                                        put("program", snap.health.program)
                                        put("advancement", snap.health.advancement)
                                        put("renewalReadiness", snap.health.renewalReadiness)
                                    })
                                })
                            }
                        })
                    }
                })
            }
        })

        root.put("contacts", JSONArray().apply {
            state.contacts.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("unitId", c.unitId)
                    put("unitName", c.unitName)
                    put("contactDate", c.contactDate)
                    put("contactFormat", c.contactFormat)
                    put("leadersSpokenWith", c.leadersSpokenWith)
                    put("strengthsObserved", c.strengthsObserved)
                    put("collaborativeGoals", c.collaborativeGoals)
                    put("followUpAction", c.followUpAction)
                    put("followUpDueDate", c.followUpDueDate)
                    put("syncedToMyScouting", c.syncedToMyScouting)
                    put("createdAt", c.createdAt)
                    put("updatedAt", c.updatedAt)
                })
            }
        })

        root.put("droppedYouthOutreach", JSONObject().apply {
            put("activePaidRenewalNeedsSync", state.droppedYouthOutreach.activePaidRenewalNeedsSync)
            put("confirmedSteppingBackOrMoved", state.droppedYouthOutreach.confirmedSteppingBackOrMoved)
            put("bouncedEmailsForPhoneText", state.droppedYouthOutreach.bouncedEmailsForPhoneText)
            put("awaitingReply", state.droppedYouthOutreach.awaitingReply)
            put("lastUpdated", state.droppedYouthOutreach.lastUpdated)
            put("initialsAndUnitNotes", state.droppedYouthOutreach.initialsAndUnitNotes)
        })

        root.put("renewalBridgingChecklist", encodeChecklist(state.renewalBridgingChecklist))

        root.put("milestones", JSONArray().apply {
            state.milestones.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id)
                    put("title", m.title)
                    put("date", m.date)
                    put("category", m.category)
                    put("isFrontier", m.isFrontier)
                    put("location", m.location)
                })
            }
        })

        root.put("roundtable", JSONObject().apply {
            put("nextMeetingDate", state.roundtable.nextMeetingDate)
            put("location", state.roundtable.location)
            put("commissionerStaffAgenda", encodeChecklist(state.roundtable.commissionerStaffAgenda))
            put("commissionerPrivateNotes", state.roundtable.commissionerPrivateNotes)
            put("roundtableOpeningAgenda", encodeChecklist(state.roundtable.roundtableOpeningAgenda))
            put("workshopMonthTheme", state.roundtable.workshopMonthTheme)
            put("workshopAudience", state.roundtable.workshopAudience)
            put("workshopBreakoutTopic", state.roundtable.workshopBreakoutTopic)
            put("workshopTakeaways", state.roundtable.workshopTakeaways)
            put("workshopChecklist", encodeChecklist(state.roundtable.workshopChecklist))
        })

        root.put("districtActivities", JSONArray().apply {
            state.districtActivities.forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id)
                    put("title", a.title)
                    put("dateLabel", a.dateLabel)
                    put("stage", a.stage)
                    put("isFrontier", a.isFrontier)
                    put("volunteerLeads", a.volunteerLeads)
                    put("gearBins", a.gearBins)
                    put("facilityNotes", a.facilityNotes)
                    put("patrolCount", a.patrolCount)
                    put("retrospectiveNotes", a.retrospectiveNotes)
                    put("checklist", encodeChecklist(a.checklist))
                })
            }
        })

        root.put("troopCampaigns", JSONArray().apply {
            state.troopCampaigns.forEach { tc ->
                put(JSONObject().apply {
                    put("id", tc.id)
                    put("title", tc.title)
                    put("status", tc.status)
                    put("keyDateLabel", tc.keyDateLabel)
                    put("cutoffNote", tc.cutoffNote)
                    put("sortingAndDeliveryPlan", tc.sortingAndDeliveryPlan)
                    put("summaryNotes", tc.summaryNotes)
                    put("collaborators", JSONArray(tc.collaborators))
                    put("targetUnitsOrGoal", tc.targetUnitsOrGoal)
                    put("currentProgressLabel", tc.currentProgressLabel)
                    put("checklist", encodeChecklist(tc.checklist))
                })
            }
        })

        root.put("hmsrCamp", JSONObject().apply {
            put("campDatesLabel", state.hmsrCamp.campDatesLabel)
            put("campsiteName", state.hmsrCamp.campsiteName)
            put("meritBadgePrepNotes", state.hmsrCamp.meritBadgePrepNotes)
            put("depositMilestones", encodeChecklist(state.hmsrCamp.depositMilestones))
            put("adultCoverageRoster", JSONArray().apply {
                state.hmsrCamp.adultCoverageRoster.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("leaderName", s.leaderName)
                        put("coverageWindow", s.coverageWindow)
                        put("is21PlusRegistered", s.is21PlusRegistered)
                        put("yptCurrent", s.yptCurrent)
                        put("isFemaleLeader", s.isFemaleLeader)
                    })
                }
            })
            put("youthAttendingCount", state.hmsrCamp.youthAttendingCount)
            put("youthPartsABCount", state.hmsrCamp.youthPartsABCount)
            put("youthPartCPhysicalCount", state.hmsrCamp.youthPartCPhysicalCount)
            put("adultsAttendingCount", state.hmsrCamp.adultsAttendingCount)
            put("adultsPartsABCCount", state.hmsrCamp.adultsPartsABCCount)
        })

        root.put("outingCalculator", JSONObject().apply {
            put("outingName", state.outingCalculator.outingName)
            put("isOvernight", state.outingCalculator.isOvernight)
            put("youthCount", state.outingCalculator.youthCount)
            put("femaleYouthAttending", state.outingCalculator.femaleYouthAttending)
            put("registered21PlusLeaders", state.outingCalculator.registered21PlusLeaders)
            put("registeredFemale21PlusLeaders", state.outingCalculator.registeredFemale21PlusLeaders)
            put("additionalAdultDrivers", state.outingCalculator.additionalAdultDrivers)
            put("campsiteFeeTotal", state.outingCalculator.campsiteFeeTotal)
            put("grubmasterPerPersonBudget", state.outingCalculator.grubmasterPerPersonBudget)
            put("gasAndPropaneTotal", state.outingCalculator.gasAndPropaneTotal)
            put("programSuppliesTotal", state.outingCalculator.programSuppliesTotal)
            put("patrolCountForGrub", state.outingCalculator.patrolCountForGrub)
            put("vehicles", JSONArray().apply {
                state.outingCalculator.vehicles.forEach { v ->
                    put(JSONObject().apply {
                        put("id", v.id)
                        put("label", v.label)
                        put("seatbelts", v.seatbelts)
                        put("parentOnlyOwnChild", v.parentOnlyOwnChild)
                        put("leg", v.leg.ifBlank { "both" })
                    })
                }
            })
        })

        root.put("policies", JSONArray().apply {
            state.policies.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("category", p.category)
                    put("effectiveBadge", p.effectiveBadge)
                    put("title", p.title)
                    put("summary", p.summary)
                    put("bullets", JSONArray(p.bullets))
                    put("citation", p.citation)
                    put("pinned", p.pinned)
                })
            }
        })

        root.put("commissionerRecognition", JSONObject().apply {
            val rec = state.commissionerRecognition
            put("yptExpirationDate", rec.yptExpirationDate)
            put("basicTrainingCompletedDate", rec.basicTrainingCompletedDate)
            put("continuingEdDate", rec.continuingEdDate)
            put("roundtablesAttendedThisYear", rec.roundtablesAttendedThisYear)
            put("useScoutingYear", rec.useScoutingYear)
            put("unitServicePlanCheckins", JSONObject().apply {
                rec.unitServicePlanCheckins.forEach { (k, v) -> put(k, v) }
            })
        })

        root.put("fundraiserCalculator", JSONObject().apply {
            val fc = state.fundraiserCalculator
            put("originalGlazedDozens", fc.originalGlazedDozens)
            put("specialtyAssortedDozens", fc.specialtyAssortedDozens)
            put("givingBeanBags", fc.givingBeanBags)
            put("familyPickupSlotsTotal", fc.familyPickupSlotsTotal)
            put("familyPickupSlotsCompleted", fc.familyPickupSlotsCompleted)
            put("sortingTableNotes", fc.sortingTableNotes)
        })

        root.put("profileOverride", JSONObject().apply {
            put("name", state.profileOverride.name)
            put("bsaId", state.profileOverride.bsaId)
            put("district", state.profileOverride.district)
            put("council", state.profileOverride.council)
        })

        root.put("focusLens", state.focusLens)
        root.put("privacyBlurMode", state.privacyBlurMode)

        root.put("aolCrossover", JSONObject().apply {
            put("packs", JSONArray().apply {
                state.aolCrossover.packs.forEach { pk ->
                    put(JSONObject().apply {
                        put("unitId", pk.unitId)
                        put("packName", pk.packName)
                        put("aolDenCount", pk.aolDenCount)
                        put("troopVisitCompleted", pk.troopVisitCompleted)
                        put("crossoverDateLabel", pk.crossoverDateLabel)
                        put("bridgedCount", pk.bridgedCount)
                        put("targetTroopsNote", pk.targetTroopsNote)
                    })
                }
            })
            put("troopDirectory", JSONArray().apply {
                state.aolCrossover.troopDirectory.forEach { td ->
                    put(JSONObject().apply {
                        put("id", td.id)
                        put("troopName", td.troopName)
                        put("meetingNight", td.meetingNight)
                        put("location", td.location)
                        put("unitModel", td.unitModel)
                        put("outdoorHighlight", td.outdoorHighlight)
                    })
                }
            })
        })

        root.put("stationJudge", JSONObject().apply {
            val sj = state.stationJudge
            put("activeStationName", sj.activeStationName)
            put("timerMinutesDefault", sj.timerMinutesDefault)
            put("entries", JSONArray().apply {
                sj.entries.forEach { e ->
                    put(JSONObject().apply {
                        put("id", e.id)
                        put("unitAndPatrolName", e.unitAndPatrolName)
                        put("patrolMethodScore", e.patrolMethodScore)
                        put("technicalSkillScore", e.technicalSkillScore)
                        put("scoutSpiritScore", e.scoutSpiritScore)
                        put("safetyGearScore", e.safetyGearScore)
                        put("judgeNote", e.judgeNote)
                    })
                }
            })
            if (sj.multiStationScores.isNotEmpty()) {
                put("multiStationScores", JSONObject().apply {
                    sj.multiStationScores.forEach { (stName, list) ->
                        put(stName, JSONArray().apply {
                            list.forEach { e ->
                                put(JSONObject().apply {
                                    put("id", e.id)
                                    put("unitAndPatrolName", e.unitAndPatrolName)
                                    put("patrolMethodScore", e.patrolMethodScore)
                                    put("technicalSkillScore", e.technicalSkillScore)
                                    put("scoutSpiritScore", e.scoutSpiritScore)
                                    put("safetyGearScore", e.safetyGearScore)
                                    put("judgeNote", e.judgeNote)
                                })
                            }
                        })
                    }
                })
            }
            put("expectedPatrols", JSONArray().apply {
                sj.expectedPatrols.forEach { ep ->
                    put(JSONObject().apply {
                        put("id", ep.id)
                        put("unitAndPatrolName", ep.unitAndPatrolName)
                        put("status", ep.status)
                    })
                }
            })
            put("sledInspectionItems", JSONArray().apply {
                sj.sledInspectionItems.forEach { si ->
                    put(JSONObject().apply {
                        put("id", si.id)
                        put("label", si.label)
                        put("points", si.points)
                        put("checked", si.checked)
                    })
                }
            })
        })

        root.put("fieldSafety", JSONObject().apply {
            val fs = state.fieldSafety
            if (fs.lastThunderEpochMs != null) {
                put("lastThunderEpochMs", fs.lastThunderEpochMs)
            } else {
                put("lastThunderEpochMs", JSONObject.NULL)
            }
            put("safeSupervision", fs.safeSupervision)
            put("safeAssessment", fs.safeAssessment)
            put("safeFitnessSkill", fs.safeFitnessSkill)
            put("safeEquipmentEnv", fs.safeEquipmentEnv)
            put("hazardousWeatherCurrent", fs.hazardousWeatherCurrent)
            put("nearestMedicalFacility", fs.nearestMedicalFacility)
            put("councilEmergencyContact", fs.councilEmergencyContact)
            put("annualCampoutNights", fs.annualCampoutNights)
            put("annualServiceHours", fs.annualServiceHours)
            put("lastGoodTurnProject", fs.lastGoodTurnProject)
        })

        root.put("quartermasterDuty", JSONObject().apply {
            val qm = state.quartermasterDuty
            put("patrolNames", JSONArray(qm.patrolNames))
            put("rotationOffset", qm.rotationOffset)
            put("gearItems", JSONArray().apply {
                qm.gearItems.forEach { g ->
                    put(JSONObject().apply {
                        put("id", g.id)
                        put("label", g.label)
                        put("category", g.category)
                        put("status", g.status)
                        if (g.assignedPatrol.isNotBlank()) put("assignedPatrol", g.assignedPatrol)
                    })
                }
            })
        })

        root.put("trailFieldOps", JSONObject().apply {
            val ops = state.trailFieldOps
            put("activeWaypointId", ops.activeWaypointId)
            put("waypoints", JSONArray().apply {
                ops.waypoints.forEach { wp ->
                    put(JSONObject().apply {
                        put("id", wp.id)
                        put("label", wp.label)
                        put("lat", wp.lat)
                        put("lon", wp.lon)
                        put("elevationFt", wp.elevationFt)
                        put("accuracyMeters", wp.accuracyMeters)
                        if (wp.note.isNotBlank()) put("note", wp.note)
                    })
                }
            })
            put("campfireTitle", ops.campfireTitle)
            put("selectedMinuteId", ops.selectedMinuteId)
            put("campfireSlots", JSONArray().apply {
                ops.campfireSlots.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("kind", s.kind)
                        put("title", s.title)
                        put("leadPatrolOrRole", s.leadPatrolOrRole)
                        put("minutes", s.minutes)
                        put("scoutLawVetted", s.scoutLawVetted)
                    })
                }
            })
            put("activeShakedownSeason", ops.activeShakedownSeason)
            put("checkedShakedownIds", JSONObject().apply {
                ops.checkedShakedownIds.forEach { (k, v) -> put(k, v) }
            })
            put("checkedLntIds", JSONObject().apply {
                ops.checkedLntIds.forEach { (k, v) -> put(k, v) }
            })
            if (ops.lastLntClearanceStamp.isNotBlank()) {
                put("lastLntClearanceStamp", ops.lastLntClearanceStamp)
            }
        })

        return root.toString(2)
    }

    private fun encodeChecklist(items: List<ChecklistItem>): JSONArray {
        return JSONArray().apply {
            items.forEach { i ->
                put(JSONObject().apply {
                    put("id", i.id)
                    put("label", i.label)
                    if (i.detail.isNotBlank()) put("detail", i.detail)
                    put("completed", i.completed)
                    if (i.dueDate.isNotBlank()) put("dueDate", i.dueDate)
                    if (i.assignee.isNotBlank()) put("assignee", i.assignee)
                })
            }
        }
    }

    private fun decodeChecklist(arr: JSONArray?): List<ChecklistItem> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).map { idx ->
            val o = arr.getJSONObject(idx)
            ChecklistItem(
                id = o.optString("id", "chk-$idx"),
                label = o.optString("label", ""),
                detail = o.optString("detail", ""),
                completed = o.optBoolean("completed", false),
                dueDate = o.optString("dueDate", ""),
                assignee = o.optString("assignee", "")
            )
        }
    }

    fun decodeFromJson(raw: String): FieldhouseState {
        val seed = createSeedState()
        val root = JSONObject(raw)

        val unitsArr = root.optJSONArray("units")
        val units = if (unitsArr != null && unitsArr.length() > 0) {
            (0 until unitsArr.length()).map { i ->
                val u = unitsArr.getJSONObject(i)
                val h = u.optJSONObject("health")
                val lArr = u.optJSONArray("leaders")
                val hhArr = u.optJSONArray("healthHistory")
                FrontierUnit(
                    id = u.optString("id"),
                    name = u.optString("name"),
                    unitType = u.optString("unitType", "Pack"),
                    number = u.optString("number"),
                    pairedGroup = u.optString("pairedGroup", "").ifBlank { null },
                    charteredOrg = u.optString("charteredOrg"),
                    meetingNight = u.optString("meetingNight"),
                    meetingLocation = u.optString("meetingLocation"),
                    annualTargetContacts = u.optInt("annualTargetContacts", 5),
                    health = HealthPulse(
                        membership = h?.optInt("membership", 4) ?: 4,
                        leadership = h?.optInt("leadership", 4) ?: 4,
                        program = h?.optInt("program", 4) ?: 4,
                        advancement = h?.optInt("advancement", 4) ?: 4,
                        renewalReadiness = h?.optInt("renewalReadiness", 4) ?: 4
                    ),
                    confidentialCoachingNote = u.optString("confidentialCoachingNote"),
                    leaders = if (lArr != null) {
                        (0 until lArr.length()).map { li ->
                            val lo = lArr.getJSONObject(li)
                            UnitLeader(
                                id = lo.optString("id", "ldr-$li"),
                                role = lo.optString("role"),
                                name = lo.optString("name"),
                                contactNote = lo.optString("contactNote"),
                                yptCurrent = lo.optBoolean("yptCurrent", true),
                                positionTrained = lo.optBoolean("positionTrained", true),
                                hazardousWeatherTrained = lo.optBoolean("hazardousWeatherTrained", false)
                            )
                        }
                    } else emptyList(),
                    meetingAddress = u.optString("meetingAddress", ""),
                    corName = u.optString("corName", ""),
                    lastCorCheckIn = u.optString("lastCorCheckIn", ""),
                    facilityStatus = u.optString("facilityStatus", "Strong"),
                    calendarShared = u.optBoolean("calendarShared", true),
                    budgetPlanReady = u.optBoolean("budgetPlanReady", true),
                    updatedAt = u.optString("updatedAt", ""),
                    healthHistory = if (hhArr != null) {
                        (0 until hhArr.length()).map { hi ->
                            val ho = hhArr.getJSONObject(hi)
                            val sh = ho.optJSONObject("health")
                            val pulse = HealthPulse(
                                membership = sh?.optInt("membership", 4) ?: 4,
                                leadership = sh?.optInt("leadership", 4) ?: 4,
                                program = sh?.optInt("program", 4) ?: 4,
                                advancement = sh?.optInt("advancement", 4) ?: 4,
                                renewalReadiness = sh?.optInt("renewalReadiness", 4) ?: 4
                            )
                            UnitHealthSnapshot(
                                date = ho.optString("date", ""),
                                average = ho.optDouble("average", pulse.average),
                                health = pulse
                            )
                        }
                    } else emptyList()
                )
            }
        } else seed.units

        val contactsArr = root.optJSONArray("contacts")
        val contacts = if (contactsArr != null) {
            (0 until contactsArr.length()).map { i ->
                val c = contactsArr.getJSONObject(i)
                UnitContactEntry(
                    id = c.optString("id", "cnt-$i"),
                    unitId = c.optString("unitId"),
                    unitName = c.optString("unitName"),
                    contactDate = c.optString("contactDate"),
                    contactFormat = c.optString("contactFormat", "In-Person Visit"),
                    leadersSpokenWith = c.optString("leadersSpokenWith"),
                    strengthsObserved = c.optString("strengthsObserved"),
                    collaborativeGoals = c.optString("collaborativeGoals"),
                    followUpAction = c.optString("followUpAction"),
                    followUpDueDate = c.optString("followUpDueDate"),
                    syncedToMyScouting = c.optBoolean("syncedToMyScouting", false),
                    createdAt = c.optString("createdAt"),
                    updatedAt = c.optString("updatedAt")
                )
            }
        } else seed.contacts

        val outObj = root.optJSONObject("droppedYouthOutreach")
        val outreach = if (outObj != null) {
            DroppedYouthOutreachState(
                activePaidRenewalNeedsSync = outObj.optInt("activePaidRenewalNeedsSync", 1),
                confirmedSteppingBackOrMoved = outObj.optInt("confirmedSteppingBackOrMoved", 7),
                bouncedEmailsForPhoneText = outObj.optInt("bouncedEmailsForPhoneText", 2),
                awaitingReply = outObj.optInt("awaitingReply", 18),
                lastUpdated = outObj.optString("lastUpdated", "2026-12-18"),
                initialsAndUnitNotes = outObj.optString("initialsAndUnitNotes", "")
            )
        } else seed.droppedYouthOutreach

        val rtObj = root.optJSONObject("roundtable")
        val roundtable = if (rtObj != null) {
            RoundtableCadenceState(
                nextMeetingDate = rtObj.optString("nextMeetingDate", seed.roundtable.nextMeetingDate),
                location = rtObj.optString("location", seed.roundtable.location),
                commissionerStaffAgenda = decodeChecklist(rtObj.optJSONArray("commissionerStaffAgenda")),
                commissionerPrivateNotes = rtObj.optString("commissionerPrivateNotes"),
                roundtableOpeningAgenda = decodeChecklist(rtObj.optJSONArray("roundtableOpeningAgenda")),
                workshopMonthTheme = rtObj.optString("workshopMonthTheme"),
                workshopAudience = rtObj.optString("workshopAudience"),
                workshopBreakoutTopic = rtObj.optString("workshopBreakoutTopic"),
                workshopTakeaways = rtObj.optString("workshopTakeaways"),
                workshopChecklist = decodeChecklist(rtObj.optJSONArray("workshopChecklist"))
            )
        } else seed.roundtable

        val actArr = root.optJSONArray("districtActivities")
        val activities = if (actArr != null) {
            (0 until actArr.length()).map { i ->
                val a = actArr.getJSONObject(i)
                DistrictActivityCard(
                    id = a.optString("id", "act-$i"),
                    title = a.optString("title"),
                    dateLabel = a.optString("dateLabel"),
                    stage = a.optString("stage", "Planning"),
                    isFrontier = a.optBoolean("isFrontier", true),
                    volunteerLeads = a.optString("volunteerLeads"),
                    gearBins = a.optString("gearBins"),
                    facilityNotes = a.optString("facilityNotes"),
                    patrolCount = a.optInt("patrolCount", 0),
                    retrospectiveNotes = a.optString("retrospectiveNotes"),
                    checklist = decodeChecklist(a.optJSONArray("checklist"))
                )
            }
        } else seed.districtActivities

        val tcArr = root.optJSONArray("troopCampaigns")
        val campaigns = if (tcArr != null) {
            (0 until tcArr.length()).map { i ->
                val tc = tcArr.getJSONObject(i)
                val colArr = tc.optJSONArray("collaborators")
                val cols = if (colArr != null) (0 until colArr.length()).map { colArr.getString(it) } else emptyList()
                TroopEventCampaign(
                    id = tc.optString("id", "trp-$i"),
                    title = tc.optString("title"),
                    status = tc.optString("status", "Active"),
                    keyDateLabel = tc.optString("keyDateLabel"),
                    cutoffNote = tc.optString("cutoffNote"),
                    sortingAndDeliveryPlan = tc.optString("sortingAndDeliveryPlan"),
                    summaryNotes = tc.optString("summaryNotes"),
                    collaborators = cols,
                    targetUnitsOrGoal = tc.optString("targetUnitsOrGoal"),
                    currentProgressLabel = tc.optString("currentProgressLabel"),
                    checklist = decodeChecklist(tc.optJSONArray("checklist"))
                )
            }
        } else seed.troopCampaigns

        val hmsrObj = root.optJSONObject("hmsrCamp")
        val hmsr = if (hmsrObj != null) {
            val covArr = hmsrObj.optJSONArray("adultCoverageRoster")
            HmsrSummerCampState(
                campDatesLabel = hmsrObj.optString("campDatesLabel", seed.hmsrCamp.campDatesLabel),
                campsiteName = hmsrObj.optString("campsiteName", seed.hmsrCamp.campsiteName),
                meritBadgePrepNotes = hmsrObj.optString("meritBadgePrepNotes", seed.hmsrCamp.meritBadgePrepNotes),
                depositMilestones = decodeChecklist(hmsrObj.optJSONArray("depositMilestones")),
                adultCoverageRoster = if (covArr != null) {
                    (0 until covArr.length()).map { idx ->
                        val s = covArr.getJSONObject(idx)
                        AdultCoverageSlot(
                            id = s.optString("id", "cov-$idx"),
                            leaderName = s.optString("leaderName"),
                            coverageWindow = s.optString("coverageWindow"),
                            is21PlusRegistered = s.optBoolean("is21PlusRegistered", true),
                            yptCurrent = s.optBoolean("yptCurrent", true),
                            isFemaleLeader = s.optBoolean("isFemaleLeader", false)
                        )
                    }
                } else seed.hmsrCamp.adultCoverageRoster,
                youthAttendingCount = hmsrObj.optInt("youthAttendingCount", 18),
                youthPartsABCount = hmsrObj.optInt("youthPartsABCount", 9),
                youthPartCPhysicalCount = hmsrObj.optInt("youthPartCPhysicalCount", 5),
                adultsAttendingCount = hmsrObj.optInt("adultsAttendingCount", 5),
                adultsPartsABCCount = hmsrObj.optInt("adultsPartsABCCount", 3)
            )
        } else seed.hmsrCamp

        val calcObj = root.optJSONObject("outingCalculator")
        val calc = if (calcObj != null) {
            val vArr = calcObj.optJSONArray("vehicles")
            OutingCalculatorState(
                outingName = calcObj.optString("outingName", seed.outingCalculator.outingName),
                isOvernight = calcObj.optBoolean("isOvernight", true),
                youthCount = calcObj.optInt("youthCount", 12),
                femaleYouthAttending = calcObj.optBoolean("femaleYouthAttending", false),
                registered21PlusLeaders = calcObj.optInt("registered21PlusLeaders", 3),
                registeredFemale21PlusLeaders = calcObj.optInt("registeredFemale21PlusLeaders", 1),
                additionalAdultDrivers = calcObj.optInt("additionalAdultDrivers", 1),
                vehicles = if (vArr != null) {
                    (0 until vArr.length()).map { idx ->
                        val vo = vArr.getJSONObject(idx)
                        OutingVehicle(
                            id = vo.optString("id", "veh-$idx"),
                            label = vo.optString("label", "Vehicle ${idx + 1}"),
                            seatbelts = vo.optInt("seatbelts", 5),
                            parentOnlyOwnChild = vo.optBoolean("parentOnlyOwnChild", false),
                            leg = vo.optString("leg", "both").ifBlank { "both" }
                        )
                    }
                } else seed.outingCalculator.vehicles,
                campsiteFeeTotal = calcObj.optInt("campsiteFeeTotal", 120),
                grubmasterPerPersonBudget = calcObj.optInt("grubmasterPerPersonBudget", 18),
                gasAndPropaneTotal = calcObj.optInt("gasAndPropaneTotal", 65),
                programSuppliesTotal = calcObj.optInt("programSuppliesTotal", 25),
                patrolCountForGrub = calcObj.optInt("patrolCountForGrub", 3).coerceAtLeast(1)
            )
        } else seed.outingCalculator

        val polArr = root.optJSONArray("policies")
        val policies = if (polArr != null && polArr.length() > 0) {
            (0 until polArr.length()).map { i ->
                val p = polArr.getJSONObject(i)
                val bArr = p.optJSONArray("bullets")
                PolicyReferenceCard(
                    id = p.optString("id", "pol-$i"),
                    category = p.optString("category"),
                    effectiveBadge = p.optString("effectiveBadge"),
                    title = p.optString("title"),
                    summary = p.optString("summary"),
                    bullets = if (bArr != null) (0 until bArr.length()).map { bArr.getString(it) } else emptyList(),
                    citation = p.optString("citation"),
                    pinned = p.optBoolean("pinned", false)
                )
            }
        } else seed.policies

        val recObj = root.optJSONObject("commissionerRecognition")
        val recognition = if (recObj != null) {
            val uspObj = recObj.optJSONObject("unitServicePlanCheckins")
            val uspMap = mutableMapOf<String, Int>()
            seed.commissionerRecognition.unitServicePlanCheckins.forEach { (k, v) -> uspMap[k] = v }
            if (uspObj != null) {
                val keys = uspObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    uspMap[k] = uspObj.optInt(k, 0)
                }
            }
            CommissionerRecognitionState(
                yptExpirationDate = recObj.optString("yptExpirationDate", "2027-09-15"),
                basicTrainingCompletedDate = recObj.optString("basicTrainingCompletedDate", "2025-04-12"),
                continuingEdDate = recObj.optString("continuingEdDate", "2026-10-17"),
                roundtablesAttendedThisYear = recObj.optInt("roundtablesAttendedThisYear", 9),
                unitServicePlanCheckins = uspMap,
                useScoutingYear = recObj.optBoolean("useScoutingYear", false)
            )
        } else seed.commissionerRecognition

        val fcObj = root.optJSONObject("fundraiserCalculator")
        val fundraiserCalc = if (fcObj != null) {
            FundraiserBoxCalculatorState(
                originalGlazedDozens = fcObj.optInt("originalGlazedDozens", 108),
                specialtyAssortedDozens = fcObj.optInt("specialtyAssortedDozens", 36),
                givingBeanBags = fcObj.optInt("givingBeanBags", 64),
                familyPickupSlotsTotal = fcObj.optInt("familyPickupSlotsTotal", 16),
                familyPickupSlotsCompleted = fcObj.optInt("familyPickupSlotsCompleted", 0),
                sortingTableNotes = fcObj.optString(
                    "sortingTableNotes",
                    seed.fundraiserCalculator.sortingTableNotes
                )
            )
        } else seed.fundraiserCalculator

        val profObj = root.optJSONObject("profileOverride")
        val profileOverride = if (profObj != null) {
            ScouterProfileOverride(
                name = profObj.optString("name", seed.profileOverride.name).ifBlank { seed.profileOverride.name },
                bsaId = profObj.optString("bsaId", seed.profileOverride.bsaId).ifBlank { seed.profileOverride.bsaId },
                district = profObj.optString("district", seed.profileOverride.district).ifBlank { seed.profileOverride.district },
                council = profObj.optString("council", seed.profileOverride.council).ifBlank { seed.profileOverride.council }
            )
        } else seed.profileOverride

        val aolObj = root.optJSONObject("aolCrossover")
        val aolCrossover = if (aolObj != null) {
            val pkArr = aolObj.optJSONArray("packs")
            val tdArr = aolObj.optJSONArray("troopDirectory")
            AolCrossoverPipelineState(
                packs = if (pkArr != null && pkArr.length() > 0) {
                    (0 until pkArr.length()).map { idx ->
                        val po = pkArr.getJSONObject(idx)
                        AolPackBridgeCard(
                            unitId = po.optString("unitId", "pack-$idx"),
                            packName = po.optString("packName", "Pack"),
                            aolDenCount = po.optInt("aolDenCount", 0),
                            troopVisitCompleted = po.optBoolean("troopVisitCompleted", false),
                            crossoverDateLabel = po.optString("crossoverDateLabel", "Feb 2027 Crossover"),
                            bridgedCount = po.optInt("bridgedCount", 0),
                            targetTroopsNote = po.optString("targetTroopsNote", "")
                        )
                    }
                } else seed.aolCrossover.packs,
                troopDirectory = if (tdArr != null && tdArr.length() > 0) {
                    (0 until tdArr.length()).map { idx ->
                        val to = tdArr.getJSONObject(idx)
                        FrontierTroopDirectoryEntry(
                            id = to.optString("id", "dir-$idx"),
                            troopName = to.optString("troopName", "Frontier Troop"),
                            meetingNight = to.optString("meetingNight", "Weeknights · 7:00 PM"),
                            location = to.optString("location", "Frontier District"),
                            unitModel = to.optString("unitModel", "Scouts BSA Troop"),
                            outdoorHighlight = to.optString("outdoorHighlight", "")
                        )
                    }
                } else seed.aolCrossover.troopDirectory
            )
        } else seed.aolCrossover

        val sjObj = root.optJSONObject("stationJudge")
        val stationJudge = if (sjObj != null) {
            val entArr = sjObj.optJSONArray("entries")
            val expArr = sjObj.optJSONArray("expectedPatrols")
            val sledArr = sjObj.optJSONArray("sledInspectionItems")
            val multiObj = sjObj.optJSONObject("multiStationScores")
            val multiMap = LinkedHashMap<String, List<StationJudgeEntry>>()
            if (multiObj != null) {
                val keys = multiObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val arr = multiObj.optJSONArray(k)
                    if (arr != null) {
                        multiMap[k] = (0 until arr.length()).map { idx ->
                            val eo = arr.getJSONObject(idx)
                            StationJudgeEntry(
                                id = eo.optString("id", "scan-$idx"),
                                unitAndPatrolName = eo.optString("unitAndPatrolName", "Patrol ${idx + 1}"),
                                patrolMethodScore = eo.optInt("patrolMethodScore", 20).coerceIn(0, 25),
                                technicalSkillScore = eo.optInt("technicalSkillScore", 20).coerceIn(0, 25),
                                scoutSpiritScore = eo.optInt("scoutSpiritScore", 20).coerceIn(0, 25),
                                safetyGearScore = eo.optInt("safetyGearScore", 20).coerceIn(0, 25),
                                judgeNote = eo.optString("judgeNote", "")
                            )
                        }
                    }
                }
            }
            StationJudgeState(
                activeStationName = sjObj.optString("activeStationName", seed.stationJudge.activeStationName),
                timerMinutesDefault = sjObj.optInt("timerMinutesDefault", 12).coerceIn(1, 60),
                entries = if (entArr != null) {
                    (0 until entArr.length()).map { idx ->
                        val eo = entArr.getJSONObject(idx)
                        StationJudgeEntry(
                            id = eo.optString("id", "st-$idx"),
                            unitAndPatrolName = eo.optString("unitAndPatrolName", "Patrol ${idx + 1}"),
                            patrolMethodScore = eo.optInt("patrolMethodScore", 20).coerceIn(0, 25),
                            technicalSkillScore = eo.optInt("technicalSkillScore", 20).coerceIn(0, 25),
                            scoutSpiritScore = eo.optInt("scoutSpiritScore", 20).coerceIn(0, 25),
                            safetyGearScore = eo.optInt("safetyGearScore", 20).coerceIn(0, 25),
                            judgeNote = eo.optString("judgeNote", "")
                        )
                    }
                } else seed.stationJudge.entries,
                multiStationScores = multiMap,
                expectedPatrols = if (expArr != null && expArr.length() > 0) {
                    (0 until expArr.length()).map { idx ->
                        val eo = expArr.getJSONObject(idx)
                        StationPatrolDispatchItem(
                            id = eo.optString("id", "disp-$idx"),
                            unitAndPatrolName = eo.optString("unitAndPatrolName", "Patrol ${idx + 1}"),
                            status = eo.optString("status", "En Route")
                        )
                    }
                } else seed.stationJudge.expectedPatrols,
                sledInspectionItems = if (sledArr != null && sledArr.length() > 0) {
                    (0 until sledArr.length()).map { idx ->
                        val so = sledArr.getJSONObject(idx)
                        SledInspectionItem(
                            id = so.optString("id", "sled-$idx"),
                            label = so.optString("label", "Sled Item ${idx + 1}"),
                            points = so.optInt("points", 3),
                            checked = so.optBoolean("checked", true)
                        )
                    }
                } else seed.stationJudge.sledInspectionItems
            )
        } else seed.stationJudge

        val fsObj = root.optJSONObject("fieldSafety")
        val fieldSafety = if (fsObj != null) {
            val rawEpoch = if (fsObj.has("lastThunderEpochMs") && !fsObj.isNull("lastThunderEpochMs")) {
                fsObj.optLong("lastThunderEpochMs", 0L).takeIf { it > 0L }
            } else null
            FieldSafetyState(
                lastThunderEpochMs = rawEpoch,
                safeSupervision = fsObj.optBoolean("safeSupervision", true),
                safeAssessment = fsObj.optBoolean("safeAssessment", true),
                safeFitnessSkill = fsObj.optBoolean("safeFitnessSkill", true),
                safeEquipmentEnv = fsObj.optBoolean("safeEquipmentEnv", true),
                hazardousWeatherCurrent = fsObj.optBoolean("hazardousWeatherCurrent", true),
                nearestMedicalFacility = fsObj.optString("nearestMedicalFacility", seed.fieldSafety.nearestMedicalFacility),
                councilEmergencyContact = fsObj.optString("councilEmergencyContact", seed.fieldSafety.councilEmergencyContact),
                annualCampoutNights = fsObj.optInt("annualCampoutNights", 18),
                annualServiceHours = fsObj.optInt("annualServiceHours", 142),
                lastGoodTurnProject = fsObj.optString("lastGoodTurnProject", seed.fieldSafety.lastGoodTurnProject)
            )
        } else seed.fieldSafety

        val qmObj = root.optJSONObject("quartermasterDuty")
        val quartermasterDuty = if (qmObj != null) {
            val pArr = qmObj.optJSONArray("patrolNames")
            val gArr = qmObj.optJSONArray("gearItems")
            QuartermasterDutyState(
                patrolNames = if (pArr != null && pArr.length() > 0) {
                    (0 until pArr.length()).map { pArr.optString(it, "Patrol ${it + 1}") }
                } else seed.quartermasterDuty.patrolNames,
                rotationOffset = qmObj.optInt("rotationOffset", 0),
                gearItems = if (gArr != null && gArr.length() > 0) {
                    (0 until gArr.length()).map { idx ->
                        val go = gArr.getJSONObject(idx)
                        QuartermasterGearItem(
                            id = go.optString("id", "qm-$idx"),
                            label = go.optString("label", "Gear Item ${idx + 1}"),
                            category = go.optString("category", "Gear"),
                            status = go.optString("status", "Packed Ready"),
                            assignedPatrol = go.optString("assignedPatrol", "")
                        )
                    }
                } else seed.quartermasterDuty.gearItems
            )
        } else seed.quartermasterDuty

        val msArr = root.optJSONArray("milestones")
        val decodedMilestones = if (msArr != null && msArr.length() > 0) {
            (0 until msArr.length()).map { idx ->
                val mo = msArr.getJSONObject(idx)
                DistrictMilestone(
                    id = mo.optString("id", "ms-$idx"),
                    title = mo.optString("title", ""),
                    date = mo.optString("date", ""),
                    category = mo.optString("category", "Commissioner"),
                    isFrontier = mo.optBoolean("isFrontier", true),
                    location = mo.optString("location", "")
                )
            }
        } else seed.milestones

        val opsObj = root.optJSONObject("trailFieldOps")
        val decodedTrailFieldOps = if (opsObj != null) {
            val wpArr = opsObj.optJSONArray("waypoints")
            val decodedWps = if (wpArr != null && wpArr.length() > 0) {
                (0 until wpArr.length()).map { idx ->
                    val wo = wpArr.getJSONObject(idx)
                    com.chadgeist.frontierfieldhouse.model.FieldWaypointKt(
                        id = wo.optString("id", "wp-$idx"),
                        label = wo.optString("label", "Trail Waypoint"),
                        lat = wo.optDouble("lat", 40.6350),
                        lon = wo.optDouble("lon", -76.0280),
                        elevationFt = wo.optInt("elevationFt", 0),
                        accuracyMeters = wo.optInt("accuracyMeters", 0),
                        note = wo.optString("note", "")
                    )
                }
            } else seed.trailFieldOps.waypoints

            val slotArr = opsObj.optJSONArray("campfireSlots")
            val decodedSlots = if (slotArr != null && slotArr.length() > 0) {
                (0 until slotArr.length()).map { idx ->
                    val so = slotArr.getJSONObject(idx)
                    com.chadgeist.frontierfieldhouse.model.CampfireProgramSlotKt(
                        id = so.optString("id", "cf-$idx"),
                        kind = so.optString("kind", "Skit"),
                        title = so.optString("title", "Campfire Slot"),
                        leadPatrolOrRole = so.optString("leadPatrolOrRole", "Patrol"),
                        minutes = so.optInt("minutes", 5),
                        scoutLawVetted = so.optBoolean("scoutLawVetted", true)
                    )
                }
            } else seed.trailFieldOps.campfireSlots

            val shakedownObj = opsObj.optJSONObject("checkedShakedownIds")
            val decodedShakedown = if (shakedownObj != null) {
                buildMap {
                    val keys = shakedownObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        put(k, shakedownObj.optBoolean(k, false))
                    }
                }
            } else seed.trailFieldOps.checkedShakedownIds

            val lntObj = opsObj.optJSONObject("checkedLntIds")
            val decodedLnt = if (lntObj != null) {
                buildMap {
                    val keys = lntObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        put(k, lntObj.optBoolean(k, false))
                    }
                }
            } else seed.trailFieldOps.checkedLntIds

            com.chadgeist.frontierfieldhouse.model.TrailFieldOpsStateKt(
                activeWaypointId = opsObj.optString("activeWaypointId", seed.trailFieldOps.activeWaypointId),
                waypoints = decodedWps,
                campfireTitle = opsObj.optString("campfireTitle", seed.trailFieldOps.campfireTitle),
                selectedMinuteId = opsObj.optString("selectedMinuteId", seed.trailFieldOps.selectedMinuteId),
                campfireSlots = decodedSlots,
                activeShakedownSeason = opsObj.optString("activeShakedownSeason", seed.trailFieldOps.activeShakedownSeason),
                checkedShakedownIds = decodedShakedown,
                checkedLntIds = decodedLnt,
                lastLntClearanceStamp = opsObj.optString("lastLntClearanceStamp", "")
            )
        } else seed.trailFieldOps

        return normalizeLegacyBoilerplate(
            FieldhouseState(
                schemaVersion = root.optInt("schemaVersion", 1),
                frontierOnlyFilter = root.optBoolean("frontierOnlyFilter", true),
                units = units,
                contacts = contacts,
                droppedYouthOutreach = outreach,
                renewalBridgingChecklist = decodeChecklist(root.optJSONArray("renewalBridgingChecklist")).ifEmpty { seed.renewalBridgingChecklist },
                milestones = decodedMilestones,
                roundtable = roundtable,
                districtActivities = activities,
                troopCampaigns = campaigns,
                hmsrCamp = hmsr,
                outingCalculator = calc,
                policies = policies,
                updatedAt = root.optString("updatedAt", Instant.now().toString()),
                commissionerRecognition = recognition,
                fundraiserCalculator = fundraiserCalc,
                profileOverride = profileOverride,
                stationJudge = stationJudge,
                fieldSafety = fieldSafety,
                quartermasterDuty = quartermasterDuty,
                focusLens = root.optString("focusLens", "all").ifBlank { "all" },
                privacyBlurMode = root.optBoolean("privacyBlurMode", false),
                aolCrossover = aolCrossover,
                trailFieldOps = decodedTrailFieldOps
            )
        )
    }

    fun isUnassignedLeaderName(name: String?): Boolean {
        if (name.isNullOrBlank()) return true
        val lower = name.trim().lowercase()
        return lower.contains("tap edit") ||
            lower.contains("placeholder") ||
            lower.contains("edit after visit") ||
            lower.contains("tap roster")
    }

    fun cleanLeaderRole(role: String): String {
        return role.replace(Regex("\\s*/\\s*Key 3 Slot$", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s+Slot$", RegexOption.IGNORE_CASE), "")
            .trim()
    }

    fun cleanMeetingNight(meetingNight: String): String {
        return meetingNight
            .replace(Regex("\\s*\\(editable[^)]*\\)", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s*\\(verify[^)]*\\)", RegexOption.IGNORE_CASE), "")
            .trim()
    }

    fun normalizeLegacyBoilerplate(state: FieldhouseState): FieldhouseState {
        return state.copy(
            units = state.units.map { u ->
                u.copy(
                    meetingNight = cleanMeetingNight(u.meetingNight),
                    leaders = u.leaders.map { l ->
                        l.copy(
                            role = cleanLeaderRole(l.role),
                            name = if (isUnassignedLeaderName(l.name)) "" else l.name
                        )
                    }
                )
            }
        )
    }

    private fun mergeStationList(
        local: List<StationJudgeEntry>,
        remote: List<StationJudgeEntry>,
        preferRemote: Boolean
    ): List<StationJudgeEntry> {
        val byPatrol = LinkedHashMap<String, StationJudgeEntry>()
        local.forEach { byPatrol[it.unitAndPatrolName.trim().lowercase()] = it }
        remote.forEach { re ->
            val key = re.unitAndPatrolName.trim().lowercase()
            if (!byPatrol.containsKey(key) || preferRemote) {
                byPatrol[key] = re
            }
        }
        return byPatrol.values.toList()
    }

    /**
     * Conflict-free entity-level merge across units, contacts, checklists, and station scores.
     */
    fun mergeWorkspaces(local: FieldhouseState, remote: FieldhouseState): FieldhouseState {
        val remoteNewer = remote.updatedAt >= local.updatedAt
        val primary = if (remoteNewer) remote else local

        // Merge units per unit.updatedAt
        val unitMap = LinkedHashMap<String, FrontierUnit>()
        local.units.forEach { unitMap[it.id] = it }
        remote.units.forEach { ru ->
            val lu = unitMap[ru.id]
            if (lu == null || ru.updatedAt > lu.updatedAt || (ru.updatedAt == lu.updatedAt && remoteNewer)) {
                unitMap[ru.id] = ru
            }
        }

        // Merge contacts per contact.updatedAt
        val contactMap = LinkedHashMap<String, UnitContactEntry>()
        local.contacts.forEach { contactMap[it.id] = it }
        remote.contacts.forEach { rc ->
            val lc = contactMap[rc.id]
            if (lc == null || rc.updatedAt > lc.updatedAt || (rc.updatedAt == lc.updatedAt && remoteNewer)) {
                contactMap[rc.id] = rc
            }
        }

        // Merge renewal checklist
        val chkMap = LinkedHashMap<String, ChecklistItem>()
        local.renewalBridgingChecklist.forEach { chkMap[it.id] = it }
        remote.renewalBridgingChecklist.forEach { rItem ->
            val existing = chkMap[rItem.id]
            if (existing == null) {
                chkMap[rItem.id] = rItem
            } else {
                val base = if (remoteNewer) rItem else existing
                chkMap[rItem.id] = base.copy(completed = existing.completed || rItem.completed)
            }
        }

        // Merge active & multi-station scores
        val mergedMulti = LinkedHashMap<String, List<StationJudgeEntry>>()
        local.stationJudge.multiStationScores.forEach { (k, v) -> mergedMulti[k] = v }
        remote.stationJudge.multiStationScores.forEach { (k, v) ->
            mergedMulti[k] = mergeStationList(mergedMulti[k] ?: emptyList(), v, remoteNewer)
        }

        val mergedJudge = StationJudgeState(
            activeStationName = primary.stationJudge.activeStationName,
            timerMinutesDefault = primary.stationJudge.timerMinutesDefault,
            entries = mergeStationList(local.stationJudge.entries, remote.stationJudge.entries, remoteNewer),
            multiStationScores = mergedMulti,
            expectedPatrols = primary.stationJudge.expectedPatrols,
            sledInspectionItems = primary.stationJudge.sledInspectionItems
        )

        return normalizeLegacyBoilerplate(
            primary.copy(
                units = unitMap.values.toList(),
                contacts = contactMap.values.sortedByDescending { it.contactDate },
                renewalBridgingChecklist = chkMap.values.toList(),
                stationJudge = mergedJudge,
                aolCrossover = primary.aolCrossover,
                trailFieldOps = primary.trailFieldOps,
                updatedAt = maxOf(local.updatedAt, remote.updatedAt)
            )
        )
    }

    fun encodeStationQrPayload(stationName: String, entries: List<StationJudgeEntry>): String {
        val cleanSt = stationName.replace(Regex("[|;\\n]"), " ").trim().take(64)
        val rows = entries.take(10).joinToString(";") { e ->
            val p = e.unitAndPatrolName.replace(Regex("[|;,\\n]"), " ").trim().take(32)
            "$p,${e.patrolMethodScore},${e.technicalSkillScore},${e.scoutSpiritScore},${e.safetyGearScore}"
        }
        return "FFH1|STATION|$cleanSt|$rows"
    }

    fun parseScannedStationQr(raw: String): Pair<String, List<StationJudgeEntry>>? {
        val trimmed = raw.trim()
        if (trimmed.startsWith("FFH1|STATION|")) {
            val parts = trimmed.split("|")
            if (parts.size >= 4) {
                val stName = parts[2].trim().ifBlank { "Scanned Frontier Station" }
                val rowsRaw = parts.drop(3).joinToString("|")
                val entries = rowsRaw.split(";").mapNotNull { row ->
                    val cols = row.trim().split(",")
                    if (cols.size >= 5 && cols[0].isNotBlank()) {
                        StationJudgeEntry(
                            id = "scan-${System.currentTimeMillis()}-${cols[0].hashCode()}",
                            unitAndPatrolName = cols[0].trim(),
                            patrolMethodScore = (cols[1].toIntOrNull() ?: 0).coerceIn(0, 25),
                            technicalSkillScore = (cols[2].toIntOrNull() ?: 0).coerceIn(0, 25),
                            scoutSpiritScore = (cols[3].toIntOrNull() ?: 0).coerceIn(0, 25),
                            safetyGearScore = (cols[4].toIntOrNull() ?: 0).coerceIn(0, 25),
                            judgeNote = "Imported via QR ($stName)"
                        )
                    } else null
                }
                if (entries.isNotEmpty()) return stName to entries
            }
        }
        return null
    }

    fun computeOverallDistrictStandings(sj: StationJudgeState): List<MultiStationStandingKt> {
        val allMap = LinkedHashMap<String, List<StationJudgeEntry>>()
        sj.multiStationScores.forEach { (k, v) -> allMap[k] = v }
        allMap[sj.activeStationName.ifBlank { "Active Station" }] = sj.entries

        val agg = LinkedHashMap<String, MultiStationStandingKt>()
        allMap.values.forEach { list ->
            list.forEach { e ->
                val key = e.unitAndPatrolName.trim().lowercase()
                if (key.isNotEmpty()) {
                    val prev = agg[key]
                    if (prev == null) {
                        agg[key] = MultiStationStandingKt(
                            unitAndPatrolName = e.unitAndPatrolName.trim(),
                            stationsCompleted = 1,
                            totalPoints = e.totalScore,
                            averagePerStation = e.totalScore.toDouble(),
                            spiritPoints = e.scoutSpiritScore
                        )
                    } else {
                        val nextCount = prev.stationsCompleted + 1
                        val nextTotal = prev.totalPoints + e.totalScore
                        agg[key] = prev.copy(
                            stationsCompleted = nextCount,
                            totalPoints = nextTotal,
                            averagePerStation = ((nextTotal.toDouble() / nextCount) * 10.0).toInt() / 10.0,
                            spiritPoints = prev.spiritPoints + e.scoutSpiritScore
                        )
                    }
                }
            }
        }
        return agg.values.sortedWith(
            compareByDescending<MultiStationStandingKt> { it.totalPoints }
                .thenByDescending { it.spiritPoints }
        )
    }
}

class FieldhouseRepository(context: Context) {
    private val storageFile = File(context.filesDir, "frontier_fieldhouse_state_v1.json")

    fun loadState(): FieldhouseState {
        if (storageFile.exists()) {
            try {
                return FieldhouseSeedAndCodec.decodeFromJson(storageFile.readText())
            } catch (_: Exception) {
                // Fall back to fresh seed on corrupted file
            }
        }
        val seeded = FieldhouseSeedAndCodec.createSeedState()
        saveState(seeded)
        return seeded
    }

    fun saveState(state: FieldhouseState): FieldhouseState {
        val stamped = state.copy(updatedAt = Instant.now().toString())
        storageFile.writeText(FieldhouseSeedAndCodec.encodeToJson(stamped))
        return stamped
    }

    fun saveRemoteState(remoteState: FieldhouseState): FieldhouseState {
        storageFile.writeText(FieldhouseSeedAndCodec.encodeToJson(remoteState))
        return remoteState
    }

    fun resetToDemoSeed(): FieldhouseState {
        val seeded = FieldhouseSeedAndCodec.createSeedState()
        saveState(seeded)
        return seeded
    }
}
