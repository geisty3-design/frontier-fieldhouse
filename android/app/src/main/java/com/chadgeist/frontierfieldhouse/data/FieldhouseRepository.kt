package com.chadgeist.frontierfieldhouse.data

import android.content.Context
import com.chadgeist.frontierfieldhouse.model.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.Instant

object FieldhouseSeedAndCodec {

    val TROOP_377_TEAM = listOf(
        "Chad Geist"
    )

    fun createSeedState(): FieldhouseState {
        return FieldhouseState(
            schemaVersion = 3,
            frontierOnlyFilter = true,
            updatedAt = Instant.now().toString(),
            units = listOf(
                FrontierUnit(
                    id = "pack-307",
                    name = "Pack 307",
                    unitType = "Pack",
                    number = "307",
                    pairedGroup = null,
                    charteredOrg = "",
                    meetingNight = "",
                    meetingLocation = "",
                    annualTargetContacts = 5,
                    health = HealthPulse(3, 3, 3, 3, 3),
                    confidentialCoachingNote = "",
                    leaders = emptyList()
                ),
                FrontierUnit(
                    id = "pack-333",
                    name = "Pack 333",
                    unitType = "Pack",
                    number = "333",
                    pairedGroup = null,
                    charteredOrg = "",
                    meetingNight = "",
                    meetingLocation = "",
                    annualTargetContacts = 5,
                    health = HealthPulse(3, 3, 3, 3, 3),
                    confidentialCoachingNote = "",
                    leaders = emptyList()
                ),
                FrontierUnit(
                    id = "pack-358",
                    name = "Pack 358",
                    unitType = "Pack",
                    number = "358",
                    pairedGroup = "358",
                    charteredOrg = "",
                    meetingNight = "",
                    meetingLocation = "",
                    annualTargetContacts = 5,
                    health = HealthPulse(3, 3, 3, 3, 3),
                    confidentialCoachingNote = "",
                    leaders = emptyList()
                ),
                FrontierUnit(
                    id = "troop-358",
                    name = "Troop 358",
                    unitType = "Troop",
                    number = "358",
                    pairedGroup = "358",
                    charteredOrg = "",
                    meetingNight = "",
                    meetingLocation = "",
                    annualTargetContacts = 5,
                    health = HealthPulse(3, 3, 3, 3, 3),
                    confidentialCoachingNote = "",
                    leaders = emptyList()
                ),
                FrontierUnit(
                    id = "pack-585",
                    name = "Pack 585",
                    unitType = "Pack",
                    number = "585",
                    pairedGroup = "585",
                    charteredOrg = "",
                    meetingNight = "",
                    meetingLocation = "",
                    annualTargetContacts = 5,
                    health = HealthPulse(3, 3, 3, 3, 3),
                    confidentialCoachingNote = "",
                    leaders = emptyList()
                ),
                FrontierUnit(
                    id = "troop-585",
                    name = "Troop 585",
                    unitType = "Troop",
                    number = "585",
                    pairedGroup = "585",
                    charteredOrg = "",
                    meetingNight = "",
                    meetingLocation = "",
                    annualTargetContacts = 5,
                    health = HealthPulse(3, 3, 3, 3, 3),
                    confidentialCoachingNote = "",
                    leaders = emptyList()
                )
            ),
            contacts = emptyList(),
            droppedYouthOutreach = DroppedYouthOutreachState(
                activePaidRenewalNeedsSync = 0,
                confirmedSteppingBackOrMoved = 0,
                bouncedEmailsForPhoneText = 0,
                awaitingReply = 0,
                lastUpdated = "",
                initialsAndUnitNotes = ""
            ),
            renewalBridgingChecklist = emptyList(),
            milestones = emptyList(),
            roundtable = RoundtableCadenceState(
                nextMeetingDate = "",
                location = "Christ Lutheran Church, 325 Covered Bridge Rd, Oley, PA 19547",
                commissionerStaffAgenda = emptyList(),
                commissionerPrivateNotes = "",
                roundtableOpeningAgenda = emptyList(),
                workshopMonthTheme = "",
                workshopAudience = "",
                workshopBreakoutTopic = "",
                workshopTakeaways = "",
                workshopChecklist = emptyList()
            ),
            districtActivities = emptyList(),
            troopCampaigns = emptyList(),
            hmsrCamp = HmsrSummerCampState(
                campDatesLabel = "",
                campsiteName = "",
                meritBadgePrepNotes = "",
                depositMilestones = emptyList(),
                adultCoverageRoster = emptyList(),
                youthAttendingCount = 0,
                youthPartsABCount = 0,
                youthPartCPhysicalCount = 0,
                adultsAttendingCount = 0,
                adultsPartsABCCount = 0
            ),
            outingCalculator = OutingCalculatorState(
                outingName = "",
                isOvernight = true,
                youthCount = 0,
                femaleYouthAttending = false,
                registered21PlusLeaders = 0,
                registeredFemale21PlusLeaders = 0,
                additionalAdultDrivers = 0,
                vehicles = emptyList()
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
                    if (u.charterExpiresOn.isNotBlank()) put("charterExpiresOn", u.charterExpiresOn)
                    if (u.youthMemberCount > 0) put("youthMemberCount", u.youthMemberCount)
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
                    put("unitMetrics", JSONObject().apply {
                        put("training", u.unitMetrics.training.trim())
                        put("size", u.unitMetrics.size.trim())
                        put("growth", u.unitMetrics.growth.trim())
                        put("advancementsLeadership", u.unitMetrics.advancementsLeadership.trim())
                        put("outdoorSuperActivity", u.unitMetrics.outdoorSuperActivity.trim())
                        put("retention", u.unitMetrics.retention.trim())
                    })
                    if (u.unitMetricsHistory.isNotEmpty()) {
                        put("unitMetricsHistory", JSONArray().apply {
                            u.unitMetricsHistory.forEach { snap ->
                                put(JSONObject().apply {
                                    put("id", snap.id)
                                    put("recordedDate", snap.recordedDate)
                                    if (snap.note.isNotBlank()) put("note", snap.note)
                                    put("metrics", JSONObject().apply {
                                        put("training", snap.metrics.training.trim())
                                        put("size", snap.metrics.size.trim())
                                        put("growth", snap.metrics.growth.trim())
                                        put("advancementsLeadership", snap.metrics.advancementsLeadership.trim())
                                        put("outdoorSuperActivity", snap.metrics.outdoorSuperActivity.trim())
                                        put("retention", snap.metrics.retention.trim())
                                    })
                                })
                            }
                        })
                    }
                    put("leaders", JSONArray().apply {
                        u.leaders.forEach { l ->
                            put(JSONObject().apply {
                                put("id", l.id)
                                put("role", l.role)
                                put("name", l.name)
                                put("contactNote", l.contactNote)
                                if (l.phone.isNotBlank()) put("phone", l.phone)
                                if (l.email.isNotBlank()) put("email", l.email)
                                if (l.yptExpiresOn.isNotBlank()) put("yptExpiresOn", l.yptExpiresOn)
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
                    if (c.followUpCompleted) put("followUpCompleted", true)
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

        root.put("fieldCommandV360", JSONObject().apply {
            val fc360 = state.fieldCommandV360
            put("rtAttendingUnitIds", JSONArray(fc360.rtAttendingUnitIds))
            put("deActionQueue", JSONArray().apply {
                fc360.deActionQueue.forEach { d ->
                    put(JSONObject().apply {
                        put("id", d.id)
                        put("unitLabel", d.unitLabel)
                        put("question", d.question)
                        put("resolved", d.resolved)
                        if (d.createdAt.isNotBlank()) put("createdAt", d.createdAt)
                    })
                }
            })
            put("radioChannels", JSONArray().apply {
                fc360.radioChannels.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("channelLabel", r.channelLabel)
                        put("assignment", r.assignment)
                        put("leadAdult", r.leadAdult)
                        put("checkedIn", r.checkedIn)
                    })
                }
            })
            put("shortTermCampChecks", JSONObject().apply {
                fc360.shortTermCampChecks.forEach { (k, v) -> put(k, v) }
            })
            put("cashBox", JSONObject().apply {
                val cb = fc360.cashBox
                put("startingFloatDollars", cb.startingFloatDollars)
                put("donutPricePerDozen", cb.donutPricePerDozen)
                put("coffeePricePerBag", cb.coffeePricePerBag)
                put("extraDozensLoaded", cb.extraDozensLoaded)
                put("extraDozensSold", cb.extraDozensSold)
                put("extraBagsLoaded", cb.extraBagsLoaded)
                put("extraBagsSold", cb.extraBagsSold)
                put("cashCollectedDollars", cb.cashCollectedDollars)
                put("digitalVenmoChecksDollars", cb.digitalVenmoChecksDollars)
                put("supplyReceiptsDollars", cb.supplyReceiptsDollars)
                put("treasurerNote", cb.treasurerNote)
            })
            put("commissary", JSONObject().apply {
                val cm = fc360.commissary
                put("meals", JSONArray().apply {
                    cm.meals.forEach { m ->
                        put(JSONObject().apply {
                            put("id", m.id)
                            put("mealLabel", m.mealLabel)
                            put("menuPlan", m.menuPlan)
                            put("leadPatrol", m.leadPatrol)
                        })
                    }
                })
                put("patrolDietaryFlags", JSONObject().apply {
                    cm.patrolDietaryFlags.forEach { (patrol, flags) ->
                        put(patrol, JSONArray(flags))
                    }
                })
                put("threeTubSanitizeReady", cm.threeTubSanitizeReady)
                put("coldChainUnder40Ready", cm.coldChainUnder40Ready)
                put("groceryItems", JSONArray().apply {
                    cm.groceryItems.forEach { g ->
                        put(JSONObject().apply {
                            put("id", g.id)
                            put("aisle", g.aisle)
                            put("itemLabel", g.itemLabel)
                            put("quantityNote", g.quantityNote)
                            put("checked", g.checked)
                        })
                    }
                })
            })
            put("hmsrBells", JSONArray().apply {
                fc360.hmsrBells.forEach { b ->
                    put(JSONObject().apply {
                        put("id", b.id)
                        put("time24", b.time24)
                        put("label", b.label)
                        put("locationNote", b.locationNote)
                    })
                }
            })
            put("ceremony", JSONObject().apply {
                val cer = fc360.ceremony
                put("ceremonyTitle", cer.ceremonyTitle)
                put("ceremonyType", cer.ceremonyType)
                put("slots", JSONArray().apply {
                    cer.slots.forEach { s ->
                        put(JSONObject().apply {
                            put("id", s.id)
                            put("title", s.title)
                            put("presenterRole", s.presenterRole)
                            put("minutes", s.minutes)
                        })
                    }
                })
                put("checkedGearIds", JSONObject().apply {
                    cer.checkedGearIds.forEach { (k, v) -> put(k, v) }
                })
            })
        })

        root.put("fieldOpsV370", JSONObject().apply {
            val f370 = state.fieldOpsV370
            put("viewDensity", f370.viewDensity)
            put("pinnedCardIds", JSONArray(f370.pinnedCardIds))
            put("collapsedCardIds", JSONArray(f370.collapsedCardIds))
            put("cutoverChecksByUnit", JSONObject().apply {
                f370.cutoverChecksByUnit.forEach { (uid, chk) ->
                    put(uid, JSONObject().apply {
                        put("graceRosterCleared", chk.graceRosterCleared)
                        put("key3YptVerified", chk.key3YptVerified)
                        put("gtss2027Shared", chk.gtss2027Shared)
                        put("gtaGrandfatheringBriefed", chk.gtaGrandfatheringBriefed)
                    })
                }
            })
            put("plannedVisitMonths2027", JSONObject().apply {
                f370.plannedVisitMonths2027.forEach { (uid, months) ->
                    put(uid, JSONArray(months))
                }
            })
            put("klondikeTempF", f370.klondikeTempF)
            put("klondikeWindMph", f370.klondikeWindMph)
            put("klondikeWarmupMinutes", f370.klondikeWarmupMinutes)
            put("fundraiserShifts", JSONArray().apply {
                f370.fundraiserShifts.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("windowLabel", s.windowLabel)
                        put("stationTitle", s.stationTitle)
                        put("leadCollaborator", s.leadCollaborator)
                        put("status", s.status)
                        put("notes", s.notes)
                    })
                }
            })
            put("okpikCheckedIds", JSONObject().apply {
                f370.okpikCheckedIds.forEach { (k, v) -> put(k, v) }
            })
            put("driverManifest", JSONArray().apply {
                f370.driverManifest.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("driverName", r.driverName)
                        put("vehicleLabel", r.vehicleLabel)
                        put("leg", r.leg)
                        put("youthSeatsAssigned", r.youthSeatsAssigned)
                        put("adultCountInVehicle", r.adultCountInVehicle)
                        put("yptAndInsuranceVerified", r.yptAndInsuranceVerified)
                    })
                }
            })
        })

        root.put("dreambeansBridge", JSONObject().apply {
            val db = state.dreambeansBridge
            put("digestRecipientEmail", db.digestRecipientEmail)
            put("lastBrewReadDate", db.lastBrewReadDate)
            put("brewShuffleSeed", db.brewShuffleSeed)
            put("deckExpanded", db.deckExpanded)
            put("capturedBeans", JSONArray().apply {
                db.capturedBeans.forEach { b ->
                    put(JSONObject().apply {
                        put("id", b.id)
                        put("title", b.title)
                        put("body", b.body)
                        put("sourceLabel", b.sourceLabel)
                        put("routedTo", b.routedTo)
                        put("createdAt", b.createdAt)
                    })
                }
            })
        })

        root.put("flagshipV390", JSONObject().apply {
            val f390 = state.flagshipV390
            put("selectedMapPinId", f390.selectedMapPinId)
            put("lastVoiceTranscript", f390.lastVoiceTranscript)
            if (f390.lastEcosystemSyncStamp.isNotBlank()) {
                put("lastEcosystemSyncStamp", f390.lastEcosystemSyncStamp)
            }
            put("hmsrStationPins", JSONArray().apply {
                f390.hmsrStationPins.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("code", p.code)
                        put("title", p.title)
                        put("lat", p.lat)
                        put("lon", p.lon)
                        put("status", p.status)
                        put("hasWarmingTent", p.hasWarmingTent)
                        put("patrolQueueCount", p.patrolQueueCount)
                        if (p.leadNote.isNotBlank()) put("leadNote", p.leadNote)
                    })
                }
            })
        })

        root.put("platformV400", JSONObject().apply {
            val p400 = state.platformV400
            put("missionMode", p400.missionMode)
            put("vaultPinHash", p400.vaultPinHash)
            if (p400.vaultPasskeyCredentialId.isNotBlank()) {
                put("vaultPasskeyCredentialId", p400.vaultPasskeyCredentialId)
            }
            put("vaultAutoLockConfidential", p400.vaultAutoLockConfidential)
            if (p400.klondikeRotationStartedEpochMs != null) {
                put("klondikeRotationStartedEpochMs", p400.klondikeRotationStartedEpochMs)
            } else {
                put("klondikeRotationStartedEpochMs", JSONObject.NULL)
            }
            put("checkpoints", JSONArray().apply {
                p400.checkpoints.forEach { cp ->
                    put(JSONObject().apply {
                        put("id", cp.id)
                        put("label", cp.label)
                        put("createdAt", cp.createdAt)
                        put("contactsCount", cp.contactsCount)
                        put("unitsUnder25Count", cp.unitsUnder25Count)
                        put("uspGoalsCount", cp.uspGoalsCount)
                        put("patrolsScoredCount", cp.patrolsScoredCount)
                        put("outingReadinessPct", cp.outingReadinessPct)
                        put("snapshotJson", cp.snapshotJson)
                    })
                }
            })
            put("unitServicePlanGoals", JSONArray().apply {
                p400.unitServicePlanGoals.forEach { g ->
                    put(JSONObject().apply {
                        put("id", g.id)
                        put("unitId", g.unitId)
                        put("title", g.title)
                        put("category", g.category)
                        put("targetDate", g.targetDate)
                        put("status", g.status)
                        put("unitOwnerRole", g.unitOwnerRole)
                        put("collaborativeSupportNote", g.collaborativeSupportNote)
                        put("updatedAt", g.updatedAt)
                        put("milestones", JSONArray().apply {
                            g.milestones.forEach { m ->
                                put(JSONObject().apply {
                                    put("id", m.id)
                                    put("label", m.label)
                                    put("done", m.done)
                                })
                            }
                        })
                    })
                }
            })
            put("patrolTrailAccountability", JSONArray().apply {
                p400.patrolTrailAccountability.forEach { pt ->
                    put(JSONObject().apply {
                        put("patrolName", pt.patrolName)
                        put("clearedStationCodes", JSONArray(pt.clearedStationCodes))
                        put("lastSeenHHMM", pt.lastSeenHHMM)
                    })
                }
            })
        })

        val d410 = state.districtOpsV410
        root.put("districtOpsV410", JSONObject().apply {
            put("unitMetaOverrides", JSONObject().apply {
                d410.unitMetaOverrides.forEach { (code, ov) ->
                    put(code, JSONObject().apply {
                        if (ov.corridorNote.isNotBlank()) put("corridorNote", ov.corridorNote)
                        if (ov.meetingNightNote.isNotBlank()) put("meetingNightNote", ov.meetingNightNote)
                        if (ov.assignedUc.isNotBlank()) put("assignedUc", ov.assignedUc)
                    })
                }
            })
            put("rtPresentUnitCodes", JSONArray(d410.rtPresentUnitCodes))
            put("rtAttendanceHistoryByMonth", JSONObject().apply {
                d410.rtAttendanceHistoryByMonth.forEach { (month, codes) ->
                    put(month, JSONArray(codes))
                }
            })
            put("selectedMatchUnitCodes", JSONArray(d410.selectedMatchUnitCodes))
            put("hybridStreamChecks", JSONObject().apply {
                d410.hybridStreamChecks.forEach { (k, v) -> put(k, v) }
            })
            put("spotlightUnitCode", d410.spotlightUnitCode)
            put("spotlightWinNote", d410.spotlightWinNote)
            put("rtPresenterPipeline", JSONArray().apply {
                d410.rtPresenterPipeline.forEach { slot ->
                    put(JSONObject().apply {
                        put("id", slot.id)
                        put("monthLabel", slot.monthLabel)
                        put("topicTitle", slot.topicTitle)
                        put("presenterName", slot.presenterName)
                        put("rtStaffLead", slot.rtStaffLead)
                        put("status", slot.status)
                    })
                }
            })
            put("volunteerRecognitionLog", JSONArray().apply {
                d410.volunteerRecognitionLog.forEach { entry ->
                    put(JSONObject().apply {
                        put("id", entry.id)
                        put("date", entry.date)
                        put("adultVolunteerName", entry.adultVolunteerName)
                        put("unitCode", entry.unitCode)
                        put("awardTrack", entry.awardTrack)
                        put("citationNote", entry.citationNote)
                        put("updatedAt", entry.updatedAt)
                    })
                }
            })
            put("scoutQuestStationHostCodes", JSONArray(d410.scoutQuestStationHostCodes))
            put("scoutQuestAolPackCodes", JSONArray(d410.scoutQuestAolPackCodes))
            put("troop377CrossoverFeederCounts", JSONArray().apply {
                d410.troop377CrossoverFeederCounts.forEach { fc ->
                    put(JSONObject().apply {
                        put("packCode", fc.packCode)
                        put("expectedAolCount", fc.expectedAolCount)
                        put("visitCompleted", fc.visitCompleted)
                    })
                }
            })
            put("troop377Jan31EarlyBirdCount", d410.troop377Jan31EarlyBirdCount)
            put("troop377OrientationChecks", JSONObject().apply {
                d410.troop377OrientationChecks.forEach { (k, v) -> put(k, v) }
            })
        })

        val f430 = state.fieldOpsV430
        root.put("fieldOpsV430", JSONObject().apply {
            put("corTriageByUnit", JSONObject().apply {
                f430.corTriageByUnit.forEach { (uid, item) ->
                    put(uid, JSONObject().apply {
                        put("unitId", uid)
                        put("corSignoffReady", item.corSignoffReady)
                        put("key3ActiveAndSafeguardingCurrent", item.key3ActiveAndSafeguardingCurrent)
                        put("councilSyncExceptionsCount", item.councilSyncExceptionsCount)
                        put("charterAgreementDate", item.charterAgreementDate)
                        put("feb2028CycleBriefed", item.feb2028CycleBriefed)
                    })
                }
            })
            put("deliveryDayBays", JSONArray().apply {
                f430.deliveryDayBays.forEach { b ->
                    put(JSONObject().apply {
                        put("id", b.id)
                        put("bayLabel", b.bayLabel)
                        put("leadAdult", b.leadAdult)
                        put("glazedDozensOrdered", b.glazedDozensOrdered)
                        put("assortedDozensOrdered", b.assortedDozensOrdered)
                        put("coffeeBagsOrdered", b.coffeeBagsOrdered)
                        put("sortedReady", b.sortedReady)
                        put("pickedUpComplete", b.pickedUpComplete)
                        put("varianceNote", b.varianceNote)
                    })
                }
            })
            put("masterTruckVerified", f430.masterTruckVerified)
            put("glazeStagingStartedEpochMs", f430.glazeStagingStartedEpochMs ?: JSONObject.NULL)
            put("deliveryVarianceSummary", f430.deliveryVarianceSummary)
            put("selectedAlmanacVenueId", f430.selectedAlmanacVenueId)
            put("almanacDateIso", f430.almanacDateIso)
            put("eapRangerOrVenueContact", f430.eapRangerOrVenueContact)
            put("eapHealthOfficerRole", f430.eapHealthOfficerRole)
            put("eapRallyPointNote", f430.eapRallyPointNote)
            put("eapIncidentChecks", JSONObject().apply {
                f430.eapIncidentChecks.forEach { (k, v) -> put(k, v) }
            })
            put("rtTopicPollOptions", JSONArray().apply {
                f430.rtTopicPollOptions.forEach { opt ->
                    put(JSONObject().apply {
                        put("id", opt.id)
                        put("topicTitle", opt.topicTitle)
                        put("votes", opt.votes)
                    })
                }
            })
        })

        val w1 = state.wave1Onboarding
        root.put("wave1Onboarding", JSONObject().apply {
            put("trustedLeaderSenders", JSONArray().apply {
                w1.trustedLeaderSenders.forEach { s ->
                    put(JSONObject().apply {
                        put("email", s.email.trim().lowercase())
                        put("name", s.name.trim())
                        put("role", s.role.trim())
                        put("targetOrgId", s.targetOrgId.trim())
                        put("defaultTarget", s.defaultTarget.trim())
                        put("updatedAt", s.updatedAt)
                    })
                }
            })
            put("importedSyncKeys", JSONArray(w1.importedSyncKeys))
            put("deletedContactIds", JSONArray(w1.deletedContactIds))
        })

        val w3 = state.wave3Operations
        root.put("wave3Operations", JSONObject().apply {
            put("aolBridgeByPack", JSONObject().apply {
                w3.aolBridgeByPack.forEach { (k, plan) ->
                    put(k, JSONObject().apply {
                        put("unitId", plan.unitId)
                        put("expectedAolCount", plan.expectedAolCount)
                        put("troopVisitDate", plan.troopVisitDate)
                        put("crossoverCeremonyDate", plan.crossoverCeremonyDate)
                        put("targetTroopCodes", JSONArray(plan.targetTroopCodes))
                        put("jan1ActiveTransferVerified", plan.jan1ActiveTransferVerified)
                        put("notes", plan.notes)
                    })
                }
            })
            put("gtssTentingSeparateAnd2YrVerified", w3.gtssTentingSeparateAnd2YrVerified)
            put("gtssEscooterAndBuddyBriefed", w3.gtssEscooterAndBuddyBriefed)
            put("gtssRequirePartC72Hr", w3.gtssRequirePartC72Hr)
            put("awardArrowheadTenureMet", w3.awardArrowheadTenureMet)
            put("awardCommissionerKeyProjectNote", w3.awardCommissionerKeyProjectNote)
        })

        val w4 = state.wave4Operations
        root.put("wave4Operations", JSONObject().apply {
            put("hmsrFemaleYouthAttending", w4.hmsrFemaleYouthAttending)
            put("hmsrPaidEarlyBirdCount", w4.hmsrPaidEarlyBirdCount)
            put("hmsrPaidRegularCount", w4.hmsrPaidRegularCount)
            put("hmsrCampershipRequestedCount", w4.hmsrCampershipRequestedCount)
            put("hmsrDailyAdultCoverage", JSONObject().apply {
                w4.hmsrDailyAdultCoverage.forEach { (day, cov) ->
                    put(day, JSONObject().apply {
                        put("day", day)
                        put("registered21PlusCount", cov.registered21PlusCount)
                        put("female21PlusCount", cov.female21PlusCount)
                    })
                }
            })
            put("pairedDenChiefCount358", w4.pairedDenChiefCount358)
            put("pairedDenChiefCount585", w4.pairedDenChiefCount585)
            put("pairedJointEventDate358", w4.pairedJointEventDate358)
            put("pairedJointEventDate585", w4.pairedJointEventDate585)
            put("klondikeEventTitleOverride", w4.klondikeEventTitleOverride)
        })

        val w5 = state.wave5Operations
        root.put("wave5Operations", JSONObject().apply {
            put("unitPlansByUnit", JSONObject().apply {
                w5.unitPlansByUnit.forEach { (uid, plan) ->
                    put(uid, JSONObject().apply {
                        put("unitId", uid)
                        put("successionStatus", plan.successionStatus)
                        put("apprenticeRoleNote", plan.apprenticeRoleNote)
                        put("iolsOrBalooTargetCount", plan.iolsOrBalooTargetCount)
                        put("renewalBillingMode", plan.renewalBillingMode)
                        put("annualBudgetAdopted", plan.annualBudgetAdopted)
                        put("feb2028CommonCycleReady", plan.feb2028CommonCycleReady)
                        put("annualDuesNote", plan.annualDuesNote)
                    })
                }
            })
            put("rtHandoutResourceLinksNote", w5.rtHandoutResourceLinksNote)
            put("rtDistrictAnnouncementsNote", w5.rtDistrictAnnouncementsNote)
            put("districtEventStaffRoster", JSONArray().apply {
                w5.districtEventStaffRoster.forEach { staff ->
                    put(JSONObject().apply {
                        put("id", staff.id)
                        put("adultName", staff.adultName)
                        put("dutyRole", staff.dutyRole)
                        put("eventTitle", staff.eventTitle)
                        put("yptVerified", staff.yptVerified)
                        put("cert5YrVerified", staff.cert5YrVerified)
                        put("updatedAt", staff.updatedAt)
                    })
                }
            })
            put("fundraiserSettlement", JSONObject().apply {
                val fs = w5.fundraiserSettlement
                put("glazedSellPrice", fs.glazedSellPrice)
                put("glazedWholesaleCost", fs.glazedWholesaleCost)
                put("assortedSellPrice", fs.assortedSellPrice)
                put("assortedWholesaleCost", fs.assortedWholesaleCost)
                put("coffeeSellPrice", fs.coffeeSellPrice)
                put("coffeeWholesaleCost", fs.coffeeWholesaleCost)
                put("supplyAndDeliveryExpense", fs.supplyAndDeliveryExpense)
                put("vendorInvoicePaid", fs.vendorInvoicePaid)
                put("treasurerDepositVerified", fs.treasurerDepositVerified)
                put("settlementNote", fs.settlementNote)
            })
            put("postOutingGearTriage", JSONObject().apply {
                val gt = w5.postOutingGearTriage
                put("wetTentsDryingCount", gt.wetTentsDryingCount)
                put("stoveOrLanternRepairCount", gt.stoveOrLanternRepairCount)
                put("consumablesRestockNote", gt.consumablesRestockNote)
                put("assignedQmPatrolNote", gt.assignedQmPatrolNote)
                put("allBinsReturnedVerified", gt.allBinsReturnedVerified)
            })
        })

        val w6 = state.wave6Operations
        root.put("wave6Operations", JSONObject().apply {
            put("unitRecruitmentAndOutdoorByUnit", JSONObject().apply {
                w6.unitRecruitmentAndOutdoorByUnit.forEach { (uid, plan) ->
                    put(uid, JSONObject().apply {
                        put("unitId", uid)
                        put("joinNightDate", plan.joinNightDate)
                        put("beAScoutPinVerified", plan.beAScoutPinVerified)
                        put("onlineAppsReviewedCurrent", plan.onlineAppsReviewedCurrent)
                        put("newFamilyWelcomeChairNote", plan.newFamilyWelcomeChairNote)
                        put("targetNewYouthGoal", plan.targetNewYouthGoal)
                        put("outdoorRhythmStatus", plan.outdoorRhythmStatus)
                        put("summerOrDayCampBooked", plan.summerOrDayCampBooked)
                        put("annualCalendarShared", plan.annualCalendarShared)
                        put("superActivityDestinationNote", plan.superActivityDestinationNote)
                    })
                }
            })
            put("rtBreakoutRunOfShow", JSONObject().apply {
                val ros = w6.rtBreakoutRunOfShow
                put("openingHook3Min", ros.openingHook3Min)
                put("coreDemo12Min", ros.coreDemo12Min)
                put("unitTakeaway5Min", ros.unitTakeaway5Min)
                put("cubFacilitatorAdult", ros.cubFacilitatorAdult)
                put("troopFacilitatorAdult", ros.troopFacilitatorAdult)
                put("avAndHandoutsReady", ros.avAndHandoutsReady)
            })
            put("districtEventContingency", JSONObject().apply {
                val ec = w6.districtEventContingency
                put("hostPermitConfirmed", ec.hostPermitConfirmed)
                put("firstAidAndWarmingStocked", ec.firstAidAndWarmingStocked)
                put("weatherPosture", ec.weatherPosture)
                put("parkingAndTrailerNote", ec.parkingAndTrailerNote)
                put("nearestUrgentCareNote", ec.nearestUrgentCareNote)
                put("campmasterOrFacilityContact", ec.campmasterOrFacilityContact)
            })
            put("troop377Hospitality", JSONObject().apply {
                val th = w6.troop377Hospitality
                put("eventTitle", th.eventTitle)
                put("eventDate", th.eventDate)
                put("venueSetupNote", th.venueSetupNote)
                put("hospitalityLead", th.hospitalityLead)
                put("expectedGuestsCount", th.expectedGuestsCount)
                put("ceremonyScriptReady", th.ceremonyScriptReady)
                put("hallSetupVerified", th.hallSetupVerified)
            })
            put("troop377NewScoutOnboarding", JSONObject().apply {
                val nso = w6.troop377NewScoutOnboarding
                put("incomingFirstYearCount", nso.incomingFirstYearCount)
                put("parentOrientationHeld", nso.parentOrientationHeld)
                put("patrolAndHandbookAssignedCount", nso.patrolAndHandbookAssignedCount)
                put("shakeoutCampoutCompletedCount", nso.shakeoutCampoutCompletedCount)
                put("hmsrFirstYearProgramNote", nso.hmsrFirstYearProgramNote)
                put("troopGuideAsmMentor", nso.troopGuideAsmMentor)
            })
        })

        val w7 = state.wave7Operations
        root.put("wave7Operations", JSONObject().apply {
            put("unitAdvancementAndCharterByUnit", JSONObject().apply {
                w7.unitAdvancementAndCharterByUnit.forEach { (uid, plan) ->
                    put(uid, JSONObject().apply {
                        put("unitId", uid)
                        put("scoutbookPlusSynced", plan.scoutbookPlusSynced)
                        put("recognitionCadenceStatus", plan.recognitionCadenceStatus)
                        put("nextCelebrationDate", plan.nextCelebrationDate)
                        put("advancementChairAdult", plan.advancementChairAdult)
                        put("youthLeadershipOrDenChiefActive", plan.youthLeadershipOrDenChiefActive)
                        put("annualReportPresentedToCharter", plan.annualReportPresentedToCharter)
                        put("facilityWalkthroughVerified", plan.facilityWalkthroughVerified)
                        put("serviceOrScoutSundayDate", plan.serviceOrScoutSundayDate)
                        put("charterPartnerGratitudeNote", plan.charterPartnerGratitudeNote)
                    })
                }
            })
            put("dcHuddleActions", JSONArray().apply {
                w7.dcHuddleActions.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("owner", a.owner)
                        put("targetUnitCode", a.targetUnitCode)
                        put("topicSummary", a.topicSummary)
                        put("dueDate", a.dueDate)
                        put("resolved", a.resolved)
                        put("updatedAt", a.updatedAt)
                    })
                }
            })
            put("dcCouncilSyncWinsNote", w7.dcCouncilSyncWinsNote)
            put("dcCalendarHeadsUpNote", w7.dcCalendarHeadsUpNote)
            put("districtEventAfterAction", JSONObject().apply {
                val aar = w7.districtEventAfterAction
                put("eventTitle", aar.eventTitle)
                put("participatingPatrolsOrDensCount", aar.participatingPatrolsOrDensCount)
                put("registeredAdultVolunteersCount", aar.registeredAdultVolunteersCount)
                put("whatWorkedBestNote", aar.whatWorkedBestNote)
                put("fixForNextYearNote", aar.fixForNextYearNote)
                put("gearAndConsumablesRestockNote", aar.gearAndConsumablesRestockNote)
                put("thankYouNotesSent", aar.thankYouNotesSent)
            })
            put("troop377ServiceProjects", JSONArray().apply {
                w7.troop377ServiceProjects.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("projectTitle", p.projectTitle)
                        put("serviceDate", p.serviceDate)
                        put("beneficiaryOrg", p.beneficiaryOrg)
                        put("youthCount", p.youthCount)
                        put("adultCount", p.adultCount)
                        put("hoursPerPerson", p.hoursPerPerson)
                        put("isConservation", p.isConservation)
                        put("adultLead", p.adultLead)
                        put("loggedInScoutbookPlus", p.loggedInScoutbookPlus)
                        put("updatedAt", p.updatedAt)
                    })
                }
            })
            put("troop377CommissarySafety", JSONObject().apply {
                val cs = w7.troop377CommissarySafety
                put("activePatrolMenusCount", cs.activePatrolMenusCount)
                put("menusAndDutyRostersVerifiedCount", cs.menusAndDutyRostersVerifiedCount)
                put("allergyAndDietaryControlsConfirmed", cs.allergyAndDietaryControlsConfirmed)
                put("adultLiquidFuelSupervisionVerified", cs.adultLiquidFuelSupervisionVerified)
                put("bearBagOrCritterLockConfirmed", cs.bearBagOrCritterLockConfirmed)
                put("waterAndFuelReservesNote", cs.waterAndFuelReservesNote)
                put("grubmasterAdultAdvisor", cs.grubmasterAdultAdvisor)
            })
        })

        val w8 = state.wave8Operations
        root.put("wave8Operations", JSONObject().apply {
            put("unitRetentionByUnit", JSONObject().apply {
                w8.unitRetentionByUnit.forEach { (uid, plan) ->
                    put(uid, JSONObject().apply {
                        put("unitId", uid)
                        put("familyPulseCheckCompleted", plan.familyPulseCheckCompleted)
                        put("inactiveOutreachCadence", plan.inactiveOutreachCadence)
                        put("familiesNeedingFollowUpCount", plan.familiesNeedingFollowUpCount)
                        put("retentionLeadAdult", plan.retentionLeadAdult)
                        put("programHighlightHookNote", plan.programHighlightHookNote)
                    })
                }
            })
            put("siblingBridgesByKey", JSONObject().apply {
                w8.siblingBridgesByKey.forEach { (pk, b) ->
                    put(pk, JSONObject().apply {
                        put("pairKey", pk)
                        put("label", b.label)
                        put("denChiefsPlacedCount", b.denChiefsPlacedCount)
                        put("jointEventOrCrossoverDate", b.jointEventOrCrossoverDate)
                        put("gearAndTrailerSharingAgreed", b.gearAndTrailerSharingAgreed)
                        put("jointCommitteeCheckInHeld", b.jointCommitteeCheckInHeld)
                        put("troopLiaisonAdult", b.troopLiaisonAdult)
                    })
                }
            })
            put("rtGuestSpeakers", JSONArray().apply {
                w8.rtGuestSpeakers.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("monthOrDateLabel", s.monthOrDateLabel)
                        put("speakerAdultName", s.speakerAdultName)
                        put("roleOrCommittee", s.roleOrCommittee)
                        put("segmentTopic", s.segmentTopic)
                        put("allocatedMinutes", s.allocatedMinutes)
                        put("materialsReceived", s.materialsReceived)
                        put("updatedAt", s.updatedAt)
                    })
                }
            })
            put("rtChurchKeySetupLeadAdult", w8.rtChurchKeySetupLeadAdult)
            put("rtCoffeeHospitalityReady", w8.rtCoffeeHospitalityReady)
            put("districtEventBudgetAndPatches", JSONObject().apply {
                val eb = w8.districtEventBudgetAndPatches
                put("eventTitle", eb.eventTitle)
                put("patchesOrderedCount", eb.patchesOrderedCount)
                put("patchesOnHandCount", eb.patchesOnHandCount)
                put("ribbonsAndAwardsReady", eb.ribbonsAndAwardsReady)
                put("estimatedParticipantsCount", eb.estimatedParticipantsCount)
                put("perParticipantFeeDollars", eb.perParticipantFeeDollars)
                put("estimatedSiteAndSupplyCostDollars", eb.estimatedSiteAndSupplyCostDollars)
                put("councilAccountCodeOrNote", eb.councilAccountCodeOrNote)
                put("budgetSubmittedToDe", eb.budgetSubmittedToDe)
            })
            put("troop377BoothChecklist", JSONObject().apply {
                val bc = w8.troop377BoothChecklist
                put("venueLocationLabel", bc.venueLocationLabel)
                put("twoDeepAdultCashCustodiansConfirmed", bc.twoDeepAdultCashCustodiansConfirmed)
                put("councilMoneyEarningPermitOnHand", bc.councilMoneyEarningPermitOnHand)
                put("changeBankStartingDollars", bc.changeBankStartingDollars)
                put("digitalQrPaymentTested", bc.digitalQrPaymentTested)
                put("youthCourtesyAndSafetyBriefed", bc.youthCourtesyAndSafetyBriefed)
                put("boothShiftLeadAdult", bc.boothShiftLeadAdult)
            })
            put("troop377HmsrSwimAndDietary", JSONObject().apply {
                val sw = w8.troop377HmsrSwimAndDietary
                put("preCampSwimChecksCompletedCount", sw.preCampSwimChecksCompletedCount)
                put("preCampSwimTestDate", sw.preCampSwimTestDate)
                put("diningHallDietaryFormsSubmittedCount", sw.diningHallDietaryFormsSubmittedCount)
                put("campershipApplicationsSubmitted", sw.campershipApplicationsSubmitted)
                put("tradingPostAndFeeGuidanceShared", sw.tradingPostAndFeeGuidanceShared)
                put("swimCheckCoordinatorAdult", sw.swimCheckCoordinatorAdult)
            })
        })

        val w9 = state.wave9Operations
        root.put("wave9Operations", JSONObject().apply {
            put("unitTrainingAndCadenceByUnit", JSONObject().apply {
                w9.unitTrainingAndCadenceByUnit.forEach { (uid, p) ->
                    put(uid, JSONObject().apply {
                        put("unitId", uid)
                        put("directContactLeadersCount", p.directContactLeadersCount)
                        put("positionTrainedLeadersCount", p.positionTrainedLeadersCount)
                        put("allAdultsSafeguardingCurrent", p.allAdultsSafeguardingCurrent)
                        put("unitTrainingChairAdult", p.unitTrainingChairAdult)
                        put("nextTrainingTargetNote", p.nextTrainingTargetNote)
                        put("q1AssessmentLogged", p.q1AssessmentLogged)
                        put("q2SummerProgramCheck", p.q2SummerProgramCheck)
                        put("q3FallJoinBudgetCheck", p.q3FallJoinBudgetCheck)
                        put("q4RenewalKey3Check", p.q4RenewalKey3Check)
                    })
                }
            })
            put("frontier44Triage", JSONObject().apply {
                val ft = w9.frontier44Triage
                put("priorityUnitCodes", JSONArray().apply {
                    ft.priorityUnitCodes.forEach { put(it) }
                })
                put("openCommissionerRecruitsCount", ft.openCommissionerRecruitsCount)
                put("districtMembershipRallyNote", ft.districtMembershipRallyNote)
                put("nextDistrictKey3BriefNote", ft.nextDistrictKey3BriefNote)
            })
            put("districtEventCommsAndGate", JSONObject().apply {
                val cg = w9.districtEventCommsAndGate
                put("checkInTableOpenTime", cg.checkInTableOpenTime)
                put("primaryFrsGmrsChannelNote", cg.primaryFrsGmrsChannelNote)
                put("cellDeadZoneBackupNote", cg.cellDeadZoneBackupNote)
                put("unitsCheckedInCount", cg.unitsCheckedInCount)
                put("unitsCheckedOutCleanCount", cg.unitsCheckedOutCleanCount)
                put("lostPersonProtocolBriefedToStaff", cg.lostPersonProtocolBriefedToStaff)
                put("gateRegistrarAdult", cg.gateRegistrarAdult)
            })
            put("troop377TrailerSafety", JSONObject().apply {
                val tr = w9.troop377TrailerSafety
                put("paInspectionExpirationMonth", tr.paInspectionExpirationMonth)
                put("registrationAndPlateCurrent", tr.registrationAndPlateCurrent)
                put("tiresBearingsAndSpareVerified", tr.tiresBearingsAndSpareVerified)
                put("lightsBreakawayAndChainsChecked", tr.lightsBreakawayAndChainsChecked)
                put("fireExtinguisherAndFirstAidInTrailer", tr.fireExtinguisherAndFirstAidInTrailer)
                put("approvedTowDriversNote", tr.approvedTowDriversNote)
                put("trailerStorageLocationNote", tr.trailerStorageLocationNote)
            })
            put("troop377EagleSupport", JSONObject().apply {
                val eg = w9.troop377EagleSupport
                put("activeEagleWorkdaysCount", eg.activeEagleWorkdaysCount)
                put("committeeProposalReviewsCount", eg.committeeProposalReviewsCount)
                put("fundraisingAppRulesBriefed", eg.fundraisingAppRulesBriefed)
                put("toolSafetyAdultSupervisorAssigned", eg.toolSafetyAdultSupervisorAssigned)
                put("beneficiarySignoffReminderShared", eg.beneficiarySignoffReminderShared)
                put("eagleAdvisorAdultLead", eg.eagleAdvisorAdultLead)
            })
        })

        val w10 = state.wave10Operations
        root.put("wave10Operations", JSONObject().apply {
            put("unitAnnualCapstoneByUnit", JSONObject().apply {
                w10.unitAnnualCapstoneByUnit.forEach { (uid, p) ->
                    put(uid, JSONObject().apply {
                        put("unitId", uid)
                        put("annualPlanningConferenceHeld", p.annualPlanningConferenceHeld)
                        put("twelveMonthCalendarPublished", p.twelveMonthCalendarPublished)
                        put("unitSelfAssessmentReviewed", p.unitSelfAssessmentReviewed)
                        put("topCapstoneStrengthNote", p.topCapstoneStrengthNote)
                        put("nextYearPriorityFocusNote", p.nextYearPriorityFocusNote)
                    })
                }
            })
            put("commissionerAnnualCapstone", JSONObject().apply {
                val cc = w10.commissionerAnnualCapstone
                put("annualContinuingEdEventNote", cc.annualContinuingEdEventNote)
                put("continuingEdCompleted", cc.continuingEdCompleted)
                put("arrowheadOrExcellenceSubmitted", cc.arrowheadOrExcellenceSubmitted)
                put("myScoutingAnnualSyncVerified", cc.myScoutingAnnualSyncVerified)
                put("nextScoutingYearFocusNote", cc.nextScoutingYearFocusNote)
            })
            put("rtAnnualThemes", JSONArray().apply {
                w10.rtAnnualThemes.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("monthLabel", t.monthLabel)
                        put("coreTheme", t.coreTheme)
                        put("cubBreakoutLead", t.cubBreakoutLead)
                        put("troopBreakoutLead", t.troopBreakoutLead)
                        put("confirmed", t.confirmed)
                        put("updatedAt", t.updatedAt)
                    })
                }
            })
            put("rtAnnualCalendarPublishedToUnits", w10.rtAnnualCalendarPublishedToUnits)
            put("districtEventGearLocker", JSONObject().apply {
                val gl = w10.districtEventGearLocker
                put("pinewoodTrackAndTimerStatusNote", gl.pinewoodTrackAndTimerStatusNote)
                put("klondikeSignsAndPolesStoredClean", gl.klondikeSignsAndPolesStoredClean)
                put("firstAidManikinsAndKitsRestocked", gl.firstAidManikinsAndKitsRestocked)
                put("perpetualTrophiesEngravedAndReady", gl.perpetualTrophiesEngravedAndReady)
                put("storageCustodianAdult", gl.storageCustodianAdult)
                put("storageLocationNote", gl.storageLocationNote)
            })
            put("troop377CourtOfHonor", JSONObject().apply {
                val ch = w10.troop377CourtOfHonor
                put("courtOfHonorDate", ch.courtOfHonorDate)
                put("advancementReportAndCardsPurchased", ch.advancementReportAndCardsPurchased)
                put("youthEmceeAndFlagTeamRehearsed", ch.youthEmceeAndFlagTeamRehearsed)
                put("refreshmentsAndProgramPrinted", ch.refreshmentsAndProgramPrinted)
                put("rankAndAwardPresentationsCount", ch.rankAndAwardPresentationsCount)
                put("eventChairAdult", ch.eventChairAdult)
            })
            put("troop377HealthBinder", JSONObject().apply {
                val hb = w10.troop377HealthBinder
                put("activeYouthFormsCurrentCount", hb.activeYouthFormsCurrentCount)
                put("activeAdultFormsCurrentCount", hb.activeAdultFormsCurrentCount)
                put("formsExpiringWithin60DaysCount", hb.formsExpiringWithin60DaysCount)
                put("lockedPrivacyBinderVerified", hb.lockedPrivacyBinderVerified)
                put("campoutFirstAidKitAndEpiCheck", hb.campoutFirstAidKitAndEpiCheck)
                put("medicalRecordsCoordinatorAdult", hb.medicalRecordsCoordinatorAdult)
            })
        })

        val s2w1 = state.season2Wave1Operations
        root.put("season2Wave1Operations", JSONObject().apply {
            put("visitScratchpad", JSONObject().apply {
                val vp = s2w1.visitScratchpad
                put("activeUnitId", vp.activeUnitId)
                put("visitDate", vp.visitDate)
                put("contactFormat", vp.contactFormat)
                put("leadersPresentNote", vp.leadersPresentNote)
                put("quickStrengthsJot", vp.quickStrengthsJot)
                put("quickGoalsJot", vp.quickGoalsJot)
                put("nextFollowUpJot", vp.nextFollowUpJot)
                put("nextFollowUpDueDate", vp.nextFollowUpDueDate)
            })
            put("meetingObservationsByUnit", JSONObject().apply {
                s2w1.meetingObservationsByUnit.forEach { (uid, obs) ->
                    put(uid, JSONObject().apply {
                        put("unitId", uid)
                        put("lastObservedDate", obs.lastObservedDate)
                        put("youthLedOpeningAndFlags", obs.youthLedOpeningAndFlags)
                        put("denOrPatrolBreakoutActive", obs.denOrPatrolBreakoutActive)
                        put("handsOnGameOrSkillChallenge", obs.handsOnGameOrSkillChallenge)
                        put("pacingAndClosingMinuteOnTime", obs.pacingAndClosingMinuteOnTime)
                        put("positiveHighlightNote", obs.positiveHighlightNote)
                    })
                }
            })
            put("rtMonthlyAttendanceHistory", JSONArray().apply {
                s2w1.rtMonthlyAttendanceHistory.forEach { snap ->
                    put(JSONObject().apply {
                        put("id", snap.id)
                        put("monthIso", snap.monthIso)
                        put("presentUnitCodes", JSONArray().apply {
                            snap.presentUnitCodes.forEach { put(it) }
                        })
                        put("updatedAt", snap.updatedAt)
                    })
                }
            })
            put("troop377ParentInfoSheet", JSONObject().apply {
                val ps = s2w1.troop377ParentInfoSheet
                put("departureMeetTimeAndSpot", ps.departureMeetTimeAndSpot)
                put("returnEstimateTimeAndSpot", ps.returnEstimateTimeAndSpot)
                put("venueAddressAnd911Note", ps.venueAddressAnd911Note)
                put("perScoutFeeDollars", ps.perScoutFeeDollars)
                put("feeDueDate", ps.feeDueDate)
                put("emergencyAdultContactNote", ps.emergencyAdultContactNote)
                put("gearHighlightNote", ps.gearHighlightNote)
                put("ahmrAndPermissionReminderIncluded", ps.ahmrAndPermissionReminderIncluded)
            })
        })

        val s2w2 = state.season2Wave2Operations
        root.put("season2Wave2Operations", JSONObject().apply {
            put("unitSeasonalForecastByUnit", JSONObject().apply {
                s2w2.unitSeasonalForecastByUnit.forEach { (uid, plan) ->
                    put(uid, JSONObject().apply {
                        put("unitId", uid)
                        put("seasonalPriorityFocus", plan.seasonalPriorityFocus)
                        put("targetNextVisitMonth", plan.targetNextVisitMonth)
                        put("plannedAdditionalContacts90d", plan.plannedAdditionalContacts90d)
                        put("feb2028CommonCycleAligned", plan.feb2028CommonCycleAligned)
                    })
                }
            })
            put("districtMomentumTargets", JSONObject().apply {
                val t = s2w2.districtMomentumTargets
                put("springRecruitingPacksTargetCount", t.springRecruitingPacksTargetCount)
                put("summerCampTroopsTargetCount", t.summerCampTroopsTargetCount)
                put("targetRtTurnoutUnitsCount", t.targetRtTurnoutUnitsCount)
                put("seasonalDistrictFocusNote", t.seasonalDistrictFocusNote)
            })
            put("districtEventCapacityForecast", JSONObject().apply {
                val ec = s2w2.districtEventCapacityForecast
                put("eventTitle", ec.eventTitle)
                put("priorYearYouthCount", ec.priorYearYouthCount)
                put("priorYearPatrolsOrDensCount", ec.priorYearPatrolsOrDensCount)
                put("expectedGrowthPct", ec.expectedGrowthPct)
                put("targetPatrolsPerStation", ec.targetPatrolsPerStation)
            })
            put("troop377SeasonalRunway", JSONObject().apply {
                val tr = s2w2.troop377SeasonalRunway
                put("activeYouthRosterCount", tr.activeYouthRosterCount)
                put("projectedOutingTurnoutPct", tr.projectedOutingTurnoutPct)
                put("plannedCampoutsNext6Months", tr.plannedCampoutsNext6Months)
                put("estimatedSubsidyPerScoutPerCampoutDollars", tr.estimatedSubsidyPerScoutPerCampoutDollars)
                put("targetSummerCampReserveDollars", tr.targetSummerCampReserveDollars)
                put("currentEventReserveDollars", tr.currentEventReserveDollars)
                put("treasurerRunwayNote", tr.treasurerRunwayNote)
            })
        })

        val s2w3 = state.season2Wave3Operations
        root.put("season2Wave3Operations", JSONObject().apply {
            put("unitProgramCoachingByUnit", JSONObject().apply {
                s2w3.unitProgramCoachingByUnit.forEach { (uid, plan) ->
                    put(uid, JSONObject().apply {
                        put("unitId", uid)
                        put("activeDensOrPatrolsCount", plan.activeDensOrPatrolsCount)
                        put("balooOrIolsTrainedAdultsCount", plan.balooOrIolsTrainedAdultsCount)
                        put("pinewoodOrShakedownPlanned", plan.pinewoodOrShakedownPlanned)
                        put("blueAndGoldOrCrossoverPlanned", plan.blueAndGoldOrCrossoverPlanned)
                        put("summertimeOutdoorTrackReady", plan.summertimeOutdoorTrackReady)
                        put("programCoachingHighlightNote", plan.programCoachingHighlightNote)
                    })
                }
            })
            put("packAolRetentionByPack", JSONObject().apply {
                s2w3.packAolRetentionByPack.forEach { (uid, plan) ->
                    put(uid, JSONObject().apply {
                        put("unitId", uid)
                        put("graduatingAolCount", plan.graduatingAolCount)
                        put("committedToTroopCount", plan.committedToTroopCount)
                        put("undecidedFamiliesCount", plan.undecidedFamiliesCount)
                        put("troopCampoutOrMeetingVisited", plan.troopCampoutOrMeetingVisited)
                        put("myScoutingTransferWalkthroughDone", plan.myScoutingTransferWalkthroughDone)
                        put("targetTroopCodesNote", plan.targetTroopCodesNote)
                    })
                }
            })
            put("rtCubBreakoutClinic", JSONObject().apply {
                val rc = s2w3.rtCubBreakoutClinic
                put("featuredRankOrAdventureFocus", rc.featuredRankOrAdventureFocus)
                put("cubBreakoutFacilitatorAdult", rc.cubBreakoutFacilitatorAdult)
                put("handsOnPropOrCraftReady", rc.handsOnPropOrCraftReady)
                put("balooAndDayCampDatesAnnounced", rc.balooAndDayCampDatesAnnounced)
                put("aolTroopOpenHouseFlyerShared", rc.aolTroopOpenHouseFlyerShared)
                put("takeHomeLeaderTipNote", rc.takeHomeLeaderTipNote)
            })
            put("districtCubFamilyEvent", JSONObject().apply {
                val ce = s2w3.districtCubFamilyEvent
                put("cubEventTitle", ce.cubEventTitle)
                put("eventDate", ce.eventDate)
                put("registeredCubPacksCount", ce.registeredCubPacksCount)
                put("estimatedCubYouthCount", ce.estimatedCubYouthCount)
                put("balooOrRangeCertVerified", ce.balooOrRangeCertVerified)
                put("scaleTrackOrGearTested", ce.scaleTrackOrGearTested)
                put("familyWelcomeAndJoinTableReady", ce.familyWelcomeAndJoinTableReady)
            })
            put("troop377AolOpenHouse", JSONObject().apply {
                val oh = s2w3.troop377AolOpenHouse
                put("openHouseDate", oh.openHouseDate)
                put("invitedPackCodesNote", oh.invitedPackCodesNote)
                put("expectedVisitingAolCount", oh.expectedVisitingAolCount)
                put("youthTroopGuidesAndSplAssigned", oh.youthTroopGuidesAndSplAssigned)
                put("handsOnSkillStationReady", oh.handsOnSkillStationReady)
                put("parentQaAndGearDisplayReady", oh.parentQaAndGearDisplayReady)
                put("hostLeadAdult", oh.hostLeadAdult)
            })
        })

        val s2w4 = state.season2Wave4Operations
        root.put("season2Wave4Operations", JSONObject().apply {
            put("unitOutdoorReadinessByUnit", JSONObject().apply {
                s2w4.unitOutdoorReadinessByUnit.forEach { (uid, plan) ->
                    put(uid, JSONObject().apply {
                        put("unitId", uid)
                        put("registeredForNextDistrictEvent", plan.registeredForNextDistrictEvent)
                        put("sledsOrPatrolsEnteredCount", plan.sledsOrPatrolsEnteredCount)
                        put("coldOrWetWeatherShakedownDone", plan.coldOrWetWeatherShakedownDone)
                        put("twoDeepOutdoorAdultsConfirmed", plan.twoDeepOutdoorAdultsConfirmed)
                        put("outdoorCoachingNote", plan.outdoorCoachingNote)
                    })
                }
            })
            put("klondikeSledInspection", JSONObject().apply {
                val ksi = s2w4.klondikeSledInspection
                put("eventTitle", ksi.eventTitle)
                put("sledsInspectedCount", ksi.sledsInspectedCount)
                put("sledsPassedFullGearCount", ksi.sledsPassedFullGearCount)
                put("tenEssentialsVerified", ksi.tenEssentialsVerified)
                put("sledBrakeAndTowRopeSafe", ksi.sledBrakeAndTowRopeSafe)
                put("patrolFirstAidAndBlanketVerified", ksi.patrolFirstAidAndBlanketVerified)
                put("drySocksAndSpareGlovesVerified", ksi.drySocksAndSpareGlovesVerified)
                put("chiefInspectorAdult", ksi.chiefInspectorAdult)
                put("inspectionHighlightsNote", ksi.inspectionHighlightsNote)
            })
            put("coldWeatherSafety", JSONObject().apply {
                val cw = s2w4.coldWeatherSafety
                put("hasWeatherReading", cw.hasWeatherReading)
                put("ambientTempF", cw.ambientTempF)
                put("windMph", cw.windMph)
                put("warmingStationsActiveCount", cw.warmingStationsActiveCount)
                put("hotBrothHydrationReady", cw.hotBrothHydrationReady)
                put("buddyCheckIntervalMinutes", cw.buddyCheckIntervalMinutes)
                put("warmingStationLeadAdult", cw.warmingStationLeadAdult)
                put("coldWeatherAdvisoryNote", cw.coldWeatherAdvisoryNote)
            })
            put("offlineRadioRelay", JSONObject().apply {
                val rad = s2w4.offlineRadioRelay
                put("venuePresetId", rad.venuePresetId)
                put("primaryCommandChannelNote", rad.primaryCommandChannelNote)
                put("medicalSafetyChannelNote", rad.medicalSafetyChannelNote)
                put("parkingGateChannelNote", rad.parkingGateChannelNote)
                put("knownCellDeadZonesNote", rad.knownCellDeadZonesNote)
                put("scheduledRadioCheckTimesNote", rad.scheduledRadioCheckTimesNote)
                put("netControlAdult", rad.netControlAdult)
            })
            put("rtOutdoorPromoTracker", JSONObject().apply {
                val rtp = s2w4.rtOutdoorPromoTracker
                put("featuredOutdoorEventTitle", rtp.featuredOutdoorEventTitle)
                put("earlyBirdCutoffDate", rtp.earlyBirdCutoffDate)
                put("registeredFrontierPacksCount", rtp.registeredFrontierPacksCount)
                put("registeredFrontierTroopsCount", rtp.registeredFrontierTroopsCount)
                put("promoDisplayAndLeaderGuideAtRt", rtp.promoDisplayAndLeaderGuideAtRt)
                put("outdoorPromoLeadAdult", rtp.outdoorPromoLeadAdult)
            })
            put("troop377CampsiteDuty", JSONObject().apply {
                val cd = s2w4.troop377CampsiteDuty
                put("campsiteOrCabinName", cd.campsiteOrCabinName)
                put("activePatrolsCount", cd.activePatrolsCount)
                put("youthTentsCount", cd.youthTentsCount)
                put("adultSoloTentsCount", cd.adultSoloTentsCount)
                put("waterAndWoodPatrolNote", cd.waterAndWoodPatrolNote)
                put("cookAndCleanKpPatrolNote", cd.cookAndCleanKpPatrolNote)
                put("bearBagAndSumpVerified", cd.bearBagAndSumpVerified)
                put("separateAdultYouthTentingVerified", cd.separateAdultYouthTentingVerified)
                put("twoYearAgeGapYouthTentingVerified", cd.twoYearAgeGapYouthTentingVerified)
                put("campsiteLeadAdult", cd.campsiteLeadAdult)
            })
        })

        val s2w5 = state.season2Wave5Operations
        root.put("season2Wave5Operations", JSONObject().apply {
            put("activeMissionMode", s2w5.activeMissionMode)
            put("commandCenterExpanded", s2w5.commandCenterExpanded)
            put("coachingFocusUnitId", s2w5.coachingFocusUnitId)
            put("dismissedAutoPriorityIds", JSONArray().apply {
                s2w5.dismissedAutoPriorityIds.forEach { put(it) }
            })
            put("pinnedPriorities", JSONArray().apply {
                s2w5.pinnedPriorities.forEach { pin ->
                    put(JSONObject().apply {
                        put("id", pin.id)
                        put("title", pin.title)
                        put("roleScope", pin.roleScope)
                        put("dueDate", pin.dueDate)
                        put("completed", pin.completed)
                        put("updatedAt", pin.updatedAt)
                    })
                }
            })
        })

        val s2w6 = state.season2Wave6Operations
        root.put("season2Wave6Operations", JSONObject().apply {
            put("charterAndVisibilityByUnit", JSONObject().apply {
                s2w6.charterAndVisibilityByUnit.forEach { (uid, p) ->
                    put(uid, JSONObject().apply {
                        put("unitId", p.unitId)
                        put("institutionalHeadName", p.institutionalHeadName)
                        put("corContactVerified", p.corContactVerified)
                        put("charterAgreementSignedDate", p.charterAgreementSignedDate)
                        put("executiveVisitCompleted", p.executiveVisitCompleted)
                        put("primaryKeyholderAdult", p.primaryKeyholderAdult)
                        put("backupKeyholderAdult", p.backupKeyholderAdult)
                        put("postMeetingRoomResetStandard", p.postMeetingRoomResetStandard)
                        put("annualFacilityWalkthroughDone", p.annualFacilityWalkthroughDone)
                        put("beAScoutPinCoordinatesVerified", p.beAScoutPinCoordinatesVerified)
                        put("leadResponseOwnerAdult", p.leadResponseOwnerAdult)
                        put("googleMapsAndBulletinListed", p.googleMapsAndBulletinListed)
                        put("localSocialVisibilityActive", p.localSocialVisibilityActive)
                    })
                }
            })
            put("districtFlyerChannels", JSONArray().apply {
                s2w6.districtFlyerChannels.forEach { ch ->
                    put(JSONObject().apply {
                        put("id", ch.id)
                        put("schoolOrCommunityName", ch.schoolOrCommunityName)
                        put("eflyerApproved", ch.eflyerApproved)
                        put("flyersDistributed", ch.flyersDistributed)
                        put("civicBoardPosted", ch.civicBoardPosted)
                        put("leadVolunteer", ch.leadVolunteer)
                        put("updatedAt", ch.updatedAt)
                    })
                }
            })
            val ss = s2w6.troop377ScoutSundayPlan
            put("troop377ScoutSundayPlan", JSONObject().apply {
                put("eventMode", ss.eventMode)
                put("eventDate", ss.eventDate)
                put("youthColorGuardAndGreetersCount", ss.youthColorGuardAndGreetersCount)
                put("youthImpactReportReady", ss.youthImpactReportReady)
                put("pastorOrIhRecognitionReady", ss.pastorOrIhRecognitionReady)
                put("coordinatorAdult", ss.coordinatorAdult)
                put("programNotes", ss.programNotes)
            })
        })

        val s2w7 = state.season2Wave7Operations
        root.put("season2Wave7Operations", JSONObject().apply {
            put("unitSummerCampByUnit", JSONObject().apply {
                s2w7.unitSummerCampByUnit.forEach { (uid, p) ->
                    put(uid, JSONObject().apply {
                        put("unitId", p.unitId)
                        put("campDestination", p.campDestination)
                        put("campWeekDates", p.campWeekDates)
                        put("estimatedYouthCount", p.estimatedYouthCount)
                        put("depositSubmitted", p.depositSubmitted)
                        put("campLeaderAdult", p.campLeaderAdult)
                        put("campershipsReviewed", p.campershipsReviewed)
                    })
                }
            })
            put("hmsrDailyCheckIns", JSONObject().apply {
                s2w7.hmsrDailyCheckIns.forEach { (dk, item) ->
                    put(dk, JSONObject().apply {
                        put("dayKey", item.dayKey)
                        put("checkedIn", item.checkedIn)
                        put("highlightOrActionNote", item.highlightOrActionNote)
                    })
                }
            })
            put("hmsrAdultRotationShifts", JSONArray().apply {
                s2w7.hmsrAdultRotationShifts.forEach { sh ->
                    put(JSONObject().apply {
                        put("id", sh.id)
                        put("adultName", sh.adultName)
                        put("isRegistered21PlusYpt", sh.isRegistered21PlusYpt)
                        put("isFemale21Plus", sh.isFemale21Plus)
                        put("coveredDays", JSONArray(sh.coveredDays))
                        put("updatedAt", sh.updatedAt)
                    })
                }
            })
            val med = s2w7.hmsrMedicalAndHeatAudit
            put("hmsrMedicalAndHeatAudit", JSONObject().apply {
                put("femaleYouthOvernightAttending", med.femaleYouthOvernightAttending)
                put("sundayMedicalRecheckCount", med.sundayMedicalRecheckCount)
                put("doubleLockedMedBoxVerified", med.doubleLockedMedBoxVerified)
                put("dailyHydrationAndHeatIndexChecked", med.dailyHydrationAndHeatIndexChecked)
                put("buddyBoardAndSiteFirstAidVerified", med.buddyBoardAndSiteFirstAidVerified)
                put("trailblazerFirstYearCount", med.trailblazerFirstYearCount)
                put("trailblazerMentorAdult", med.trailblazerMentorAdult)
                put("olderHighAdventureCount", med.olderHighAdventureCount)
                put("highAdventureMentorAdult", med.highAdventureMentorAdult)
                put("afternoonPatrolProjectNote", med.afternoonPatrolProjectNote)
            })
        })

        val s2w8 = state.season2Wave8Operations
        root.put("season2Wave8Operations", JSONObject().apply {
            put("peerUcAssignedUnitCodes", JSONArray(s2w8.peerUcAssignedUnitCodes))
            put("peerHandoffSelectedUnitId", s2w8.peerHandoffSelectedUnitId)
            put("peerCoVisitCommissionerName", s2w8.peerCoVisitCommissionerName)
            val deg = s2w8.commissionerDegreePlan
            put("commissionerDegreePlan", JSONObject().apply {
                put("serviceStartDate", deg.serviceStartDate)
                put("mastersTrackCompleted", deg.mastersTrackCompleted)
                put("doctorateProjectOrThesisTopic", deg.doctorateProjectOrThesisTopic)
                put("doctorateAdvisorAdult", deg.doctorateAdvisorAdult)
                put("knotsAwardedCount", deg.knotsAwardedCount)
            })
            val nom = s2w8.districtMeritNomination
            put("districtMeritNomination", JSONObject().apply {
                put("nomineeAdultName", nom.nomineeAdultName)
                put("nomineeRoleAndUnitCode", nom.nomineeRoleAndUnitCode)
                put("scoutingTenureYears", nom.scoutingTenureYears)
                put("noteworthyDistrictServiceNote", nom.noteworthyDistrictServiceNote)
                put("communityServiceNote", nom.communityServiceNote)
                put("secondingEndorsementsReady", nom.secondingEndorsementsReady)
            })
            put("troop377AdultRecognitionRoster", JSONArray().apply {
                s2w8.troop377AdultRecognitionRoster.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("adultName", r.adultName)
                        put("roleLabel", r.roleLabel)
                        put("safeguardingCurrent", r.safeguardingCurrent)
                        put("positionSpecificTrained", r.positionSpecificTrained)
                        put("iolsOutdoorTrained", r.iolsOutdoorTrained)
                        put("woodBadgeOrKnotEligible", r.woodBadgeOrKnotEligible)
                        put("updatedAt", r.updatedAt)
                    })
                }
            })
        })

        val s2w9 = state.season2Wave9Operations
        root.put("season2Wave9Operations", JSONObject().apply {
            put("qrRelayPacketMode", s2w9.qrRelayPacketMode)
            put("lastSelfHealIso", s2w9.lastSelfHealIso)
            put("lastFirewallAuditIso", s2w9.lastFirewallAuditIso)
            put("selectedRoleExportScope", s2w9.selectedRoleExportScope)
            put("recentEditHistory", JSONArray().apply {
                s2w9.recentEditHistory.forEach { e ->
                    put(JSONObject().apply {
                        put("id", e.id)
                        put("timestampIso", e.timestampIso)
                        put("summaryLabel", e.summaryLabel)
                    })
                }
            })
        })

        val s2w10 = state.season2Wave10Operations
        root.put("season2Wave10Operations", JSONObject().apply {
            put("seasonalLensMode", s2w10.seasonalLensMode)
            put("activeSeasonLabel", s2w10.activeSeasonLabel)
            put("selectedComparisonArchiveId", s2w10.selectedComparisonArchiveId)
            put("resetAnnualCheckboxesOnRollForward", s2w10.resetAnnualCheckboxesOnRollForward)
            put("archivedSeasons", JSONArray().apply {
                s2w10.archivedSeasons.forEach { arch ->
                    put(JSONObject().apply {
                        put("id", arch.id)
                        put("seasonLabel", arch.seasonLabel)
                        put("archivedDateIso", arch.archivedDateIso)
                        put("totalPortfolioContacts", arch.totalPortfolioContacts)
                        put("unitsAtFivePlusCount", arch.unitsAtFivePlusCount)
                        put("rtMonthsLoggedCount", arch.rtMonthsLoggedCount)
                        put("rtPeakUnitsPresentCount", arch.rtPeakUnitsPresentCount)
                        put("rtAverageUnitsPresentCount", arch.rtAverageUnitsPresentCount)
                        put("troop377OutingsCount", arch.troop377OutingsCount)
                        put("troop377HmsrYouthCount", arch.troop377HmsrYouthCount)
                        put("troop377ServiceHoursTotal", arch.troop377ServiceHoursTotal)
                        put("seasonHighlightsNote", arch.seasonHighlightsNote)
                        put("updatedAt", arch.updatedAt)
                        put("unitContactsByUnit", JSONObject().apply {
                            arch.unitContactsByUnit.forEach { (k, v) -> put(k, v) }
                        })
                        put("unitEndMetricsByUnit", JSONObject().apply {
                            arch.unitEndMetricsByUnit.forEach { (k, v) -> put(k, v) }
                        })
                    })
                }
            })
        })

        val s2w11 = state.season2Wave11Operations
        root.put("season2Wave11Operations", JSONObject().apply {
            put("troopPatrolCoachingByTroop", JSONObject().apply {
                s2w11.troopPatrolCoachingByTroop.forEach { (uid, p) ->
                    put(uid, JSONObject().apply {
                        put("unitId", uid)
                        put("plcYouthLedScore", p.plcYouthLedScore)
                        put("monthlyPlcHeldWithWrittenAgenda", p.monthlyPlcHeldWithWrittenAgenda)
                        put("annualYouthPlanningConferenceLedBySpl", p.annualYouthPlanningConferenceLedBySpl)
                        put("nextYouthElectionDate", p.nextYouthElectionDate)
                        put("ilstDeliveredWithin45Days", p.ilstDeliveredWithin45Days)
                        put("trainedYouthLeadersCount", p.trainedYouthLeadersCount)
                        put("activePatrolsCount", p.activePatrolsCount)
                        put("patrolsWithFlagsAndYellsCount", p.patrolsWithFlagsAndYellsCount)
                        put("patrolMenuAndCampcraftAutonomyVerified", p.patrolMenuAndCampcraftAutonomyVerified)
                        put("coachingObservationNote", p.coachingObservationNote)
                    })
                }
            })
            put("troop377AsmCoachingMatrix", JSONArray().apply {
                s2w11.troop377AsmCoachingMatrix.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("adultName", a.adultName)
                        put("mentoredYouthPorOrPatrolArea", a.mentoredYouthPorOrPatrolArea)
                        put("nextScoutmasterMinuteDate", a.nextScoutmasterMinuteDate)
                        put("minuteThemeNote", a.minuteThemeNote)
                        put("updatedAt", a.updatedAt)
                    })
                }
            })
            val cl = s2w11.rtScoutsBsaPlcClinic
            put("rtScoutsBsaPlcClinic", JSONObject().apply {
                put("clinicFocusTopic", cl.clinicFocusTopic)
                put("facilitatorAdult", cl.facilitatorAdult)
                put("plcAgendaTemplateHandoutReady", cl.plcAgendaTemplateHandoutReady)
                put("ilstQuickStartGuideReady", cl.ilstQuickStartGuideReady)
                put("olderScoutHighAdventureRetentionHookReady", cl.olderScoutHighAdventureRetentionHookReady)
                put("clinicTakeawayNote", cl.clinicTakeawayNote)
            })
        })

        val s2w12 = state.season2Wave12Operations
        root.put("season2Wave12Operations", JSONObject().apply {
            put("packDenActivationByPack", JSONObject().apply {
                s2w12.packDenActivationByPack.forEach { (uid, p) ->
                    put(uid, JSONObject().apply {
                        put("unitId", uid)
                        put("newDenLeadersOnboardingCount", p.newDenLeadersOnboardingCount)
                        put("safeguardingAndDenLeaderTraining30dDone", p.safeguardingAndDenLeaderTraining30dDone)
                        put("denLeaderResourcesAndFirstTwoMeetingsReady", p.denLeaderResourcesAndFirstTwoMeetingsReady)
                        put("lionFamiliesCount", p.lionFamiliesCount)
                        put("tigerFamiliesCount", p.tigerFamiliesCount)
                        put("sharedAdventureHostRotationPublished", p.sharedAdventureHostRotationPublished)
                        put("pinewoodWeighInMicroLead", p.pinewoodWeighInMicroLead)
                        put("snackCoordinatorMicroLead", p.snackCoordinatorMicroLead)
                        put("blueAndGoldDecorMicroLead", p.blueAndGoldDecorMicroLead)
                        put("campfireSongMicroLead", p.campfireSongMicroLead)
                        put("denChiefsRequestedCount", p.denChiefsRequestedCount)
                        put("denChiefsTrainedAndPairedCount", p.denChiefsTrainedAndPairedCount)
                        put("partnerTroopCode", p.partnerTroopCode)
                    })
                }
            })
            val hud = s2w12.rtNewCubLeaderHuddle
            put("rtNewCubLeaderHuddle", JSONObject().apply {
                put("huddleHostAdult", hud.huddleHostAdult)
                put("firstTimeCubLeadersWelcomedCount", hud.firstTimeCubLeadersWelcomedCount)
                put("bobcatAndAdventureLoopDemoReady", hud.bobcatAndAdventureLoopDemoReady)
                put("twoDeepAndLionTigerPartnerBriefed", hud.twoDeepAndLionTigerPartnerBriefed)
                put("buddyCommissionerPaired", hud.buddyCommissionerPaired)
                put("welcomeScriptCustomNote", hud.welcomeScriptCustomNote)
            })
        })

        val s2w13 = state.season2Wave13Operations
        root.put("season2Wave13Operations", JSONObject().apply {
            put("selectedLessonMonthKey", s2w13.selectedLessonMonthKey)
            put("selectedLessonTrack", s2w13.selectedLessonTrack)
            put("completedLessonKeys", JSONArray(s2w13.completedLessonKeys))
            put("customLessonAdaptationNote", s2w13.customLessonAdaptationNote)
            put("activeTablePromptTopic", s2w13.activeTablePromptTopic)
            put("pulseQuestionText", s2w13.pulseQuestionText)
            put("pulseResponsesLoggedCount", s2w13.pulseResponsesLoggedCount)
            put("pulseTopActionForAndy", s2w13.pulseTopActionForAndy)
            put("bullet1ActionAndDate", s2w13.bullet1ActionAndDate)
            put("bullet2ActionAndDate", s2w13.bullet2ActionAndDate)
            put("bullet3ActionAndDate", s2w13.bullet3ActionAndDate)
            put("targetOpeningMinutes", s2w13.targetOpeningMinutes)
            put("firstTimeGreeterAdult", s2w13.firstTimeGreeterAdult)
            put("firstTimeAttendeesCount", s2w13.firstTimeAttendeesCount)
            put("firstTimeUnitCodes", JSONArray(s2w13.firstTimeUnitCodes))
            put("nameTagsAndCoffeeReady", s2w13.nameTagsAndCoffeeReady)
        })

        val s2w14 = state.season2Wave14Operations
        root.put("season2Wave14Operations", JSONObject().apply {
            put("campaignRows", JSONArray().apply {
                s2w14.campaignRows.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("campaignType", r.campaignType)
                        put("campaignLabel", r.campaignLabel)
                        put("eventDate", r.eventDate)
                        put("grossReceiptsDollars", r.grossReceiptsDollars)
                        put("directCostsDollars", r.directCostsDollars)
                        put("youthParticipatingCount", r.youthParticipatingCount)
                        put("volunteerHoursTotal", r.volunteerHoursTotal)
                        put("updatedAt", r.updatedAt)
                    })
                }
            })
            put("sponsorStewardshipRows", JSONArray().apply {
                s2w14.sponsorStewardshipRows.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("businessOrHostName", s.businessOrHostName)
                        put("contactPersonLabel", s.contactPersonLabel)
                        put("hostedEventLabel", s.hostedEventLabel)
                        put("thankYouLetterSent", s.thankYouLetterSent)
                        put("certificatePresented", s.certificatePresented)
                        put("targetRebookDate", s.targetRebookDate)
                        put("stewardshipLeadAdult", s.stewardshipLeadAdult)
                        put("updatedAt", s.updatedAt)
                    })
                }
            })
            val pk = s2w14.pickupDayLogistics
            put("pickupDayLogistics", JSONObject().apply {
                put("foldingTablesAndSignsPacked", pk.foldingTablesAndSignsPacked)
                put("cashBoxReceiptBookAndPensPacked", pk.cashBoxReceiptBookAndPensPacked)
                put("masterOrderSheetsAndHighlightersPacked", pk.masterOrderSheetsAndHighlightersPacked)
                put("handSanitizerGlovesAndBagsPacked", pk.handSanitizerGlovesAndBagsPacked)
                put("shiftAssignmentsByAdult", JSONObject().apply {
                    pk.shiftAssignmentsByAdult.forEach { (adult, shift) -> put(adult, shift) }
                })
            })
            val rc = s2w14.dayOfCashReconciliation
            put("dayOfCashReconciliation", JSONObject().apply {
                put("startingCashBankDollars", rc.startingCashBankDollars)
                put("extraDozensOrBagsOnHandCount", rc.extraDozensOrBagsOnHandCount)
                put("extraUnitsSoldDayOfCount", rc.extraUnitsSoldDayOfCount)
                put("unclaimedPreordersCount", rc.unclaimedPreordersCount)
                put("dayOfCashCountedDollars", rc.dayOfCashCountedDollars)
                put("dayOfDigitalQrTotalDollars", rc.dayOfDigitalQrTotalDollars)
                put("twoAdultDualCountInitialsNote", rc.twoAdultDualCountInitialsNote)
            })
            val ap = s2w14.moneyEarningAppChecklist
            put("moneyEarningAppChecklist", JSONObject().apply {
                put("submittedToCouncil14DaysPrior", ap.submittedToCouncil14DaysPrior)
                put("charteredOrgAndCommitteeApproved", ap.charteredOrgAndCommitteeApproved)
                put("productValueForPriceVerified", ap.productValueForPriceVerified)
                put("noGamblingRafflesOrSolicitationVerified", ap.noGamblingRafflesOrSolicitationVerified)
                put("twoDeepAndYouthSafetyPlanAttached", ap.twoDeepAndYouthSafetyPlanAttached)
                put("submissionTargetDate", ap.submissionTargetDate)
            })
        })

        if (state.customCoverPhotos.isNotEmpty()) {
            root.put("customCoverPhotos", JSONObject().apply {
                state.customCoverPhotos.forEach { (k, v) ->
                    if (k.isNotBlank() && v.isNotBlank()) put(k, v)
                }
            })
        }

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
                        membership = h?.optInt("membership", 3) ?: 3,
                        leadership = h?.optInt("leadership", 3) ?: 3,
                        program = h?.optInt("program", 3) ?: 3,
                        advancement = h?.optInt("advancement", 3) ?: 3,
                        renewalReadiness = h?.optInt("renewalReadiness", 3) ?: 3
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
                                hazardousWeatherTrained = lo.optBoolean("hazardousWeatherTrained", false),
                                phone = lo.optString("phone", ""),
                                email = lo.optString("email", ""),
                                yptExpiresOn = lo.optString("yptExpiresOn", "")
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
                                membership = sh?.optInt("membership", 3) ?: 3,
                                leadership = sh?.optInt("leadership", 3) ?: 3,
                                program = sh?.optInt("program", 3) ?: 3,
                                advancement = sh?.optInt("advancement", 3) ?: 3,
                                renewalReadiness = sh?.optInt("renewalReadiness", 3) ?: 3
                            )
                            UnitHealthSnapshot(
                                date = ho.optString("date", ""),
                                average = ho.optDouble("average", pulse.average),
                                health = pulse
                            )
                        }
                    } else emptyList(),
                    charterExpiresOn = u.optString("charterExpiresOn", ""),
                    youthMemberCount = u.optInt("youthMemberCount", 0),
                    unitMetrics = u.optJSONObject("unitMetrics")?.let { mo ->
                        com.chadgeist.frontierfieldhouse.model.OfficialUnitMetricsKt(
                            training = mo.optString("training", "").trim(),
                            size = mo.optString("size", "").trim(),
                            growth = mo.optString("growth", "").trim(),
                            advancementsLeadership = mo.optString("advancementsLeadership", "").trim(),
                            outdoorSuperActivity = mo.optString("outdoorSuperActivity", "").trim(),
                            retention = mo.optString("retention", "").trim()
                        )
                    } ?: com.chadgeist.frontierfieldhouse.model.OfficialUnitMetricsKt(),
                    unitMetricsHistory = u.optJSONArray("unitMetricsHistory")?.let { umArr ->
                        (0 until umArr.length()).mapNotNull { idx ->
                            val so = umArr.optJSONObject(idx) ?: return@mapNotNull null
                            val smo = so.optJSONObject("metrics")
                            val rDate = so.optString("recordedDate", "").trim()
                            if (rDate.isBlank()) null
                            else com.chadgeist.frontierfieldhouse.model.OfficialUnitMetricsSnapshotKt(
                                id = so.optString("id", "ums-${u.optString("id")}-$rDate"),
                                recordedDate = rDate,
                                metrics = com.chadgeist.frontierfieldhouse.model.OfficialUnitMetricsKt(
                                    training = smo?.optString("training", "")?.trim().orEmpty(),
                                    size = smo?.optString("size", "")?.trim().orEmpty(),
                                    growth = smo?.optString("growth", "")?.trim().orEmpty(),
                                    advancementsLeadership = smo?.optString("advancementsLeadership", "")?.trim().orEmpty(),
                                    outdoorSuperActivity = smo?.optString("outdoorSuperActivity", "")?.trim().orEmpty(),
                                    retention = smo?.optString("retention", "")?.trim().orEmpty()
                                ),
                                note = so.optString("note", "").trim()
                            )
                        }
                    } ?: emptyList()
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
                    updatedAt = c.optString("updatedAt"),
                    followUpCompleted = c.optBoolean("followUpCompleted", false)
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
                youthAttendingCount = hmsrObj.optInt("youthAttendingCount", 0),
                youthPartsABCount = hmsrObj.optInt("youthPartsABCount", 0),
                youthPartCPhysicalCount = hmsrObj.optInt("youthPartCPhysicalCount", 0),
                adultsAttendingCount = hmsrObj.optInt("adultsAttendingCount", 0),
                adultsPartsABCCount = hmsrObj.optInt("adultsPartsABCCount", 0)
            )
        } else seed.hmsrCamp

        val calcObj = root.optJSONObject("outingCalculator")
        val calc = if (calcObj != null) {
            val vArr = calcObj.optJSONArray("vehicles")
            OutingCalculatorState(
                outingName = calcObj.optString("outingName", seed.outingCalculator.outingName),
                isOvernight = calcObj.optBoolean("isOvernight", true),
                youthCount = calcObj.optInt("youthCount", 0),
                femaleYouthAttending = calcObj.optBoolean("femaleYouthAttending", false),
                registered21PlusLeaders = calcObj.optInt("registered21PlusLeaders", 2),
                registeredFemale21PlusLeaders = calcObj.optInt("registeredFemale21PlusLeaders", 0),
                additionalAdultDrivers = calcObj.optInt("additionalAdultDrivers", 0),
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
                campsiteFeeTotal = calcObj.optInt("campsiteFeeTotal", 0),
                grubmasterPerPersonBudget = calcObj.optInt("grubmasterPerPersonBudget", 0),
                gasAndPropaneTotal = calcObj.optInt("gasAndPropaneTotal", 0),
                programSuppliesTotal = calcObj.optInt("programSuppliesTotal", 0),
                patrolCountForGrub = calcObj.optInt("patrolCountForGrub", 1).coerceAtLeast(1)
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
                yptExpirationDate = recObj.optString("yptExpirationDate", ""),
                basicTrainingCompletedDate = recObj.optString("basicTrainingCompletedDate", ""),
                continuingEdDate = recObj.optString("continuingEdDate", ""),
                roundtablesAttendedThisYear = recObj.optInt("roundtablesAttendedThisYear", 0),
                unitServicePlanCheckins = uspMap,
                useScoutingYear = recObj.optBoolean("useScoutingYear", false)
            )
        } else seed.commissionerRecognition

        val fcObj = root.optJSONObject("fundraiserCalculator")
        val fundraiserCalc = if (fcObj != null) {
            FundraiserBoxCalculatorState(
                originalGlazedDozens = fcObj.optInt("originalGlazedDozens", 0),
                specialtyAssortedDozens = fcObj.optInt("specialtyAssortedDozens", 0),
                givingBeanBags = fcObj.optInt("givingBeanBags", 0),
                familyPickupSlotsTotal = fcObj.optInt("familyPickupSlotsTotal", 0),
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
                            crossoverDateLabel = po.optString("crossoverDateLabel", "Spring 2027 Crossover"),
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
                            meetingNight = to.optString("meetingNight", "Set meeting night"),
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
                            checked = so.optBoolean("checked", false)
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
                annualCampoutNights = fsObj.optInt("annualCampoutNights", 0),
                annualServiceHours = fsObj.optInt("annualServiceHours", 0),
                lastGoodTurnProject = fsObj.optString("lastGoodTurnProject", "")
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

        val fc360Obj = root.optJSONObject("fieldCommandV360")
        val decodedV360 = if (fc360Obj != null) {
            val rtArr = fc360Obj.optJSONArray("rtAttendingUnitIds")
            val rtIds = if (rtArr != null) (0 until rtArr.length()).map { rtArr.getString(it) } else emptyList()

            val deArr = fc360Obj.optJSONArray("deActionQueue")
            val deList = if (deArr != null) {
                (0 until deArr.length()).map { idx ->
                    val o = deArr.getJSONObject(idx)
                    com.chadgeist.frontierfieldhouse.model.DistrictDeActionItemKt(
                        id = o.optString("id", "deq-$idx"),
                        unitLabel = o.optString("unitLabel", "Frontier"),
                        question = o.optString("question", ""),
                        resolved = o.optBoolean("resolved", false),
                        createdAt = o.optString("createdAt", "")
                    )
                }
            } else emptyList()

            val radArr = fc360Obj.optJSONArray("radioChannels")
            val radList = if (radArr != null && radArr.length() > 0) {
                (0 until radArr.length()).map { idx ->
                    val o = radArr.getJSONObject(idx)
                    com.chadgeist.frontierfieldhouse.model.EventRadioChannelSlotKt(
                        id = o.optString("id", "rad-$idx"),
                        channelLabel = o.optString("channelLabel", "FRS/GMRS Ch 1"),
                        assignment = o.optString("assignment", ""),
                        leadAdult = o.optString("leadAdult", ""),
                        checkedIn = o.optBoolean("checkedIn", false)
                    )
                }
            } else seed.fieldCommandV360.radioChannels

            val stcObj = fc360Obj.optJSONObject("shortTermCampChecks")
            val stcMap = if (stcObj != null) {
                buildMap {
                    val keys = stcObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        put(k, stcObj.optBoolean(k, false))
                    }
                }
            } else emptyMap()

            val cbObj = fc360Obj.optJSONObject("cashBox")
            val cashBox = if (cbObj != null) {
                com.chadgeist.frontierfieldhouse.model.FundraiserCashBoxStateKt(
                    startingFloatDollars = cbObj.optInt("startingFloatDollars", 0),
                    donutPricePerDozen = cbObj.optInt("donutPricePerDozen", 14),
                    coffeePricePerBag = cbObj.optInt("coffeePricePerBag", 15),
                    extraDozensLoaded = cbObj.optInt("extraDozensLoaded", 0),
                    extraDozensSold = cbObj.optInt("extraDozensSold", 0),
                    extraBagsLoaded = cbObj.optInt("extraBagsLoaded", 0),
                    extraBagsSold = cbObj.optInt("extraBagsSold", 0),
                    cashCollectedDollars = cbObj.optInt("cashCollectedDollars", 0),
                    digitalVenmoChecksDollars = cbObj.optInt("digitalVenmoChecksDollars", 0),
                    supplyReceiptsDollars = cbObj.optInt("supplyReceiptsDollars", 0),
                    treasurerNote = cbObj.optString("treasurerNote", "")
                )
            } else seed.fieldCommandV360.cashBox

            val cmObj = fc360Obj.optJSONObject("commissary")
            val commissary = if (cmObj != null) {
                val mealsArr = cmObj.optJSONArray("meals")
                val mealsList = if (mealsArr != null && mealsArr.length() > 0) {
                    (0 until mealsArr.length()).map { idx ->
                        val mo = mealsArr.getJSONObject(idx)
                        com.chadgeist.frontierfieldhouse.model.CampMealSlotKt(
                            id = mo.optString("id", "meal-$idx"),
                            mealLabel = mo.optString("mealLabel", "Camp Meal"),
                            menuPlan = mo.optString("menuPlan", ""),
                            leadPatrol = mo.optString("leadPatrol", "All Patrols")
                        )
                    }
                } else seed.fieldCommandV360.commissary.meals

                val flagsObj = cmObj.optJSONObject("patrolDietaryFlags")
                val flagsMap = if (flagsObj != null) {
                    buildMap {
                        val keys = flagsObj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            val fa = flagsObj.optJSONArray(k)
                            if (fa != null) {
                                put(k, (0 until fa.length()).map { fa.getString(it) })
                            }
                        }
                    }
                } else emptyMap()

                val grocArr = cmObj.optJSONArray("groceryItems")
                val grocList = if (grocArr != null) {
                    (0 until grocArr.length()).map { idx ->
                        val go = grocArr.getJSONObject(idx)
                        com.chadgeist.frontierfieldhouse.model.CommissaryGroceryItemKt(
                            id = go.optString("id", "groc-$idx"),
                            aisle = go.optString("aisle", "Produce"),
                            itemLabel = go.optString("itemLabel", ""),
                            quantityNote = go.optString("quantityNote", ""),
                            checked = go.optBoolean("checked", false)
                        )
                    }
                } else emptyList()

                com.chadgeist.frontierfieldhouse.model.PatrolCommissaryStateKt(
                    meals = mealsList,
                    patrolDietaryFlags = flagsMap,
                    threeTubSanitizeReady = cmObj.optBoolean("threeTubSanitizeReady", false),
                    coldChainUnder40Ready = cmObj.optBoolean("coldChainUnder40Ready", false),
                    groceryItems = grocList
                )
            } else seed.fieldCommandV360.commissary

            val bellsArr = fc360Obj.optJSONArray("hmsrBells")
            val bellsList = if (bellsArr != null && bellsArr.length() > 0) {
                (0 until bellsArr.length()).map { idx ->
                    val bo = bellsArr.getJSONObject(idx)
                    com.chadgeist.frontierfieldhouse.model.HmsrBellSlotKt(
                        id = bo.optString("id", "bell-$idx"),
                        time24 = bo.optString("time24", "08:00"),
                        label = bo.optString("label", "Camp Bell"),
                        locationNote = bo.optString("locationNote", "HMSR")
                    )
                }
            } else seed.fieldCommandV360.hmsrBells

            val cerObj = fc360Obj.optJSONObject("ceremony")
            val ceremony = if (cerObj != null) {
                val cSlotsArr = cerObj.optJSONArray("slots")
                val cSlots = if (cSlotsArr != null && cSlotsArr.length() > 0) {
                    (0 until cSlotsArr.length()).map { idx ->
                        val so = cSlotsArr.getJSONObject(idx)
                        com.chadgeist.frontierfieldhouse.model.CeremonySlotKt(
                            id = so.optString("id", "cer-$idx"),
                            title = so.optString("title", "Ceremony Segment"),
                            presenterRole = so.optString("presenterRole", "Troop / Pack"),
                            minutes = so.optInt("minutes", 5)
                        )
                    }
                } else seed.fieldCommandV360.ceremony.slots

                val cgObj = cerObj.optJSONObject("checkedGearIds")
                val cgMap = if (cgObj != null) {
                    buildMap {
                        val keys = cgObj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            put(k, cgObj.optBoolean(k, false))
                        }
                    }
                } else emptyMap()

                com.chadgeist.frontierfieldhouse.model.CeremonyProgramStateKt(
                    ceremonyTitle = cerObj.optString("ceremonyTitle", seed.fieldCommandV360.ceremony.ceremonyTitle),
                    ceremonyType = cerObj.optString("ceremonyType", seed.fieldCommandV360.ceremony.ceremonyType),
                    slots = cSlots,
                    checkedGearIds = cgMap
                )
            } else seed.fieldCommandV360.ceremony

            com.chadgeist.frontierfieldhouse.model.FieldCommandV360StateKt(
                rtAttendingUnitIds = rtIds,
                deActionQueue = deList,
                radioChannels = radList,
                shortTermCampChecks = stcMap,
                cashBox = cashBox,
                commissary = commissary,
                hmsrBells = bellsList,
                ceremony = ceremony
            )
        } else seed.fieldCommandV360

        val f370Obj = root.optJSONObject("fieldOpsV370")
        val decodedV370 = if (f370Obj != null) {
            val density = if (f370Obj.optString("viewDensity") == "compact") "compact" else "full"
            val pinnedArr = f370Obj.optJSONArray("pinnedCardIds")
            val pinnedIds = if (pinnedArr != null) {
                (0 until pinnedArr.length()).map { pinnedArr.optString(it) }.filter { it.isNotBlank() }
            } else seed.fieldOpsV370.pinnedCardIds

            val collapsedArr = f370Obj.optJSONArray("collapsedCardIds")
            val collapsedIds = if (collapsedArr != null) {
                (0 until collapsedArr.length()).map { collapsedArr.optString(it) }.filter { it.isNotBlank() }
            } else emptyList()

            val cutMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.UnitCutoverChecksKt>()
            val cutObj = f370Obj.optJSONObject("cutoverChecksByUnit")
            if (cutObj != null) {
                val keys = cutObj.keys()
                while (keys.hasNext()) {
                    val uid = keys.next()
                    val co = cutObj.optJSONObject(uid)
                    if (co != null) {
                        cutMap[uid] = com.chadgeist.frontierfieldhouse.model.UnitCutoverChecksKt(
                            graceRosterCleared = co.optBoolean("graceRosterCleared", false),
                            key3YptVerified = co.optBoolean("key3YptVerified", false),
                            gtss2027Shared = co.optBoolean("gtss2027Shared", false),
                            gtaGrandfatheringBriefed = co.optBoolean("gtaGrandfatheringBriefed", false)
                        )
                    }
                }
            }

            val plannedMap = LinkedHashMap<String, List<Int>>(seed.fieldOpsV370.plannedVisitMonths2027)
            val plannedObj = f370Obj.optJSONObject("plannedVisitMonths2027")
            if (plannedObj != null) {
                val keys = plannedObj.keys()
                while (keys.hasNext()) {
                    val uid = keys.next()
                    val arr = plannedObj.optJSONArray(uid)
                    if (arr != null) {
                        plannedMap[uid] = (0 until arr.length()).map { arr.optInt(it) }.filter { it in 1..12 }
                    }
                }
            }

            val shArr = f370Obj.optJSONArray("fundraiserShifts")
            val shifts = if (shArr != null && shArr.length() > 0) {
                (0 until shArr.length()).map { idx ->
                    val so = shArr.getJSONObject(idx)
                    com.chadgeist.frontierfieldhouse.model.FundraiserShiftSlotKt(
                        id = so.optString("id", "sh-$idx"),
                        windowLabel = so.optString("windowLabel", "08:00 AM"),
                        stationTitle = so.optString("stationTitle", "Delivery Table"),
                        leadCollaborator = so.optString("leadCollaborator", "Chad Geist"),
                        status = so.optString("status", "Assigned"),
                        notes = so.optString("notes", "")
                    )
                }
            } else seed.fieldOpsV370.fundraiserShifts

            val okpikMap = LinkedHashMap<String, Boolean>()
            val okpikObj = f370Obj.optJSONObject("okpikCheckedIds")
            if (okpikObj != null) {
                val keys = okpikObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    okpikMap[k] = okpikObj.optBoolean(k, false)
                }
            }

            val drvArr = f370Obj.optJSONArray("driverManifest")
            val drivers = if (drvArr != null) {
                (0 until drvArr.length()).map { idx ->
                    val dro = drvArr.getJSONObject(idx)
                    com.chadgeist.frontierfieldhouse.model.WinterDriverManifestRowKt(
                        id = dro.optString("id", "drv-$idx"),
                        driverName = dro.optString("driverName", "Adult Driver"),
                        vehicleLabel = dro.optString("vehicleLabel", "Vehicle"),
                        leg = dro.optString("leg", "both"),
                        youthSeatsAssigned = dro.optInt("youthSeatsAssigned", 0),
                        adultCountInVehicle = maxOf(1, dro.optInt("adultCountInVehicle", 1)),
                        yptAndInsuranceVerified = dro.optBoolean("yptAndInsuranceVerified", true)
                    )
                }
            } else emptyList()

            com.chadgeist.frontierfieldhouse.model.FieldOpsV370StateKt(
                viewDensity = density,
                pinnedCardIds = pinnedIds,
                collapsedCardIds = collapsedIds,
                cutoverChecksByUnit = cutMap,
                plannedVisitMonths2027 = plannedMap,
                klondikeTempF = f370Obj.optInt("klondikeTempF", 26),
                klondikeWindMph = f370Obj.optInt("klondikeWindMph", 14),
                klondikeWarmupMinutes = f370Obj.optInt("klondikeWarmupMinutes", 30),
                fundraiserShifts = shifts,
                okpikCheckedIds = okpikMap,
                driverManifest = drivers
            )
        } else seed.fieldOpsV370

        val dbObj = root.optJSONObject("dreambeansBridge")
        val decodedDreambeans = if (dbObj != null) {
            val beansArr = dbObj.optJSONArray("capturedBeans")
            val beansList = if (beansArr != null) {
                (0 until beansArr.length()).map { idx ->
                    val bo = beansArr.getJSONObject(idx)
                    com.chadgeist.frontierfieldhouse.model.CapturedBeanItemKt(
                        id = bo.optString("id", "bean-$idx"),
                        title = bo.optString("title", "Captured Dreambeans Spark"),
                        body = bo.optString("body", ""),
                        sourceLabel = bo.optString("sourceLabel", "Google Dreambeans Share"),
                        routedTo = bo.optString("routedTo", "inbox"),
                        createdAt = bo.optString("createdAt", "")
                    )
                }
            } else emptyList()

            com.chadgeist.frontierfieldhouse.model.DreambeansBridgeStateKt(
                digestRecipientEmail = dbObj.optString("digestRecipientEmail", "geisty3@gmail.com").ifBlank { "geisty3@gmail.com" },
                lastBrewReadDate = dbObj.optString("lastBrewReadDate", ""),
                brewShuffleSeed = dbObj.optInt("brewShuffleSeed", 0),
                deckExpanded = dbObj.optBoolean("deckExpanded", true),
                capturedBeans = beansList
            )
        } else seed.dreambeansBridge

        val f390Obj = root.optJSONObject("flagshipV390")
        val decodedFlagshipV390 = if (f390Obj != null) {
            val pinsArr = f390Obj.optJSONArray("hmsrStationPins")
            val pinsList = if (pinsArr != null && pinsArr.length() > 0) {
                (0 until pinsArr.length()).map { idx ->
                    val po = pinsArr.getJSONObject(idx)
                    com.chadgeist.frontierfieldhouse.model.HmsrTacticalStationPinKt(
                        id = po.optString("id", "pin-st${idx + 1}"),
                        code = po.optString("code", "ST-${idx + 1}"),
                        title = po.optString("title", "Klondike Station ${idx + 1}"),
                        lat = po.optDouble("lat", 40.6350),
                        lon = po.optDouble("lon", -76.0280),
                        status = po.optString("status", "Open"),
                        hasWarmingTent = po.optBoolean("hasWarmingTent", false),
                        patrolQueueCount = maxOf(0, po.optInt("patrolQueueCount", 0)),
                        leadNote = po.optString("leadNote", "")
                    )
                }
            } else seed.flagshipV390.hmsrStationPins

            com.chadgeist.frontierfieldhouse.model.FlagshipV390StateKt(
                selectedMapPinId = f390Obj.optString("selectedMapPinId", "pin-st3").ifBlank { "pin-st3" },
                hmsrStationPins = pinsList,
                lastVoiceTranscript = f390Obj.optString("lastVoiceTranscript", ""),
                lastEcosystemSyncStamp = f390Obj.optString("lastEcosystemSyncStamp", "")
            )
        } else seed.flagshipV390

        val p400Obj = root.optJSONObject("platformV400")
        val decodedPlatformV400 = if (p400Obj != null) {
            val cpArr = p400Obj.optJSONArray("checkpoints")
            val cps = if (cpArr != null) {
                (0 until cpArr.length()).map { idx ->
                    val co = cpArr.getJSONObject(idx)
                    com.chadgeist.frontierfieldhouse.model.FieldCheckpointEntryKt(
                        id = co.optString("id", "cp-$idx"),
                        label = co.optString("label", "Checkpoint ${idx + 1}"),
                        createdAt = co.optString("createdAt", ""),
                        contactsCount = co.optInt("contactsCount", 0),
                        unitsUnder25Count = co.optInt("unitsUnder25Count", 0),
                        uspGoalsCount = co.optInt("uspGoalsCount", 0),
                        patrolsScoredCount = co.optInt("patrolsScoredCount", 0),
                        outingReadinessPct = co.optInt("outingReadinessPct", 0),
                        snapshotJson = co.optString("snapshotJson", "")
                    )
                }
            } else emptyList()

            val uspArr = p400Obj.optJSONArray("unitServicePlanGoals")
            val uspGoals = if (uspArr != null) {
                (0 until uspArr.length()).map { idx ->
                    val go = uspArr.getJSONObject(idx)
                    val msArrG = go.optJSONArray("milestones")
                    val msList = if (msArrG != null) {
                        (0 until msArrG.length()).map { mi ->
                            val mo = msArrG.getJSONObject(mi)
                            com.chadgeist.frontierfieldhouse.model.UnitServicePlanMilestoneKt(
                                id = mo.optString("id", "ms-$mi"),
                                label = mo.optString("label", ""),
                                done = mo.optBoolean("done", false)
                            )
                        }
                    } else emptyList()
                    com.chadgeist.frontierfieldhouse.model.UnitServicePlanGoalKt(
                        id = go.optString("id", "usp-$idx"),
                        unitId = go.optString("unitId", "pack-358"),
                        title = go.optString("title", "Unit Service Plan Goal"),
                        category = go.optString("category", "Membership & Renewal"),
                        targetDate = go.optString("targetDate", "2027-03-15"),
                        status = go.optString("status", "Active"),
                        unitOwnerRole = go.optString("unitOwnerRole", "Key 3 Leadership Team"),
                        collaborativeSupportNote = go.optString("collaborativeSupportNote", ""),
                        milestones = msList,
                        updatedAt = go.optString("updatedAt", "")
                    )
                }
            } else emptyList()

            val ptArr = p400Obj.optJSONArray("patrolTrailAccountability")
            val patrolTrail = if (ptArr != null) {
                (0 until ptArr.length()).map { idx ->
                    val po = ptArr.getJSONObject(idx)
                    val codesArr = po.optJSONArray("clearedStationCodes")
                    val codes = if (codesArr != null) {
                        (0 until codesArr.length()).map { codesArr.optString(it) }.filter { it.isNotBlank() }
                    } else emptyList()
                    com.chadgeist.frontierfieldhouse.model.PatrolTrailCheckInKt(
                        patrolName = po.optString("patrolName", "Patrol ${idx + 1}"),
                        clearedStationCodes = codes,
                        lastSeenHHMM = po.optString("lastSeenHHMM", "--:--")
                    )
                }
            } else emptyList()

            val rotEpoch = if (p400Obj.has("klondikeRotationStartedEpochMs") && !p400Obj.isNull("klondikeRotationStartedEpochMs")) {
                p400Obj.optLong("klondikeRotationStartedEpochMs", 0L).takeIf { it > 0L }
            } else null

            com.chadgeist.frontierfieldhouse.model.PlatformV400StateKt(
                missionMode = p400Obj.optString("missionMode", "standard").ifBlank { "standard" },
                vaultPinHash = p400Obj.optString("vaultPinHash", ""),
                vaultPasskeyCredentialId = p400Obj.optString("vaultPasskeyCredentialId", ""),
                vaultAutoLockConfidential = p400Obj.optBoolean("vaultAutoLockConfidential", false),
                checkpoints = cps,
                unitServicePlanGoals = uspGoals,
                patrolTrailAccountability = patrolTrail,
                klondikeRotationStartedEpochMs = rotEpoch
            )
        } else seed.platformV400

        val d410Obj = root.optJSONObject("districtOpsV410")
        val decodedDistrictV410 = if (d410Obj != null) {
            val ovObj = d410Obj.optJSONObject("unitMetaOverrides")
            val ovMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.FrontierMasterUnitMetaOverrideKt>()
            if (ovObj != null) {
                val keys = ovObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val o = ovObj.optJSONObject(k)
                    if (o != null) {
                        ovMap[k] = com.chadgeist.frontierfieldhouse.model.FrontierMasterUnitMetaOverrideKt(
                            corridorNote = o.optString("corridorNote", ""),
                            meetingNightNote = o.optString("meetingNightNote", ""),
                            assignedUc = o.optString("assignedUc", "")
                        )
                    }
                }
            }

            val rtPresArr = d410Obj.optJSONArray("rtPresentUnitCodes")
            val rtPres = if (rtPresArr != null) {
                (0 until rtPresArr.length()).map { rtPresArr.optString(it) }.filter { it.isNotBlank() }
            } else emptyList()

            val histObj = d410Obj.optJSONObject("rtAttendanceHistoryByMonth")
            val histMap = LinkedHashMap<String, List<String>>()
            if (histObj != null) {
                val keys = histObj.keys()
                while (keys.hasNext()) {
                    val m = keys.next()
                    val arr = histObj.optJSONArray(m)
                    if (arr != null) {
                        histMap[m] = (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
                    }
                }
            }

            val matchArr = d410Obj.optJSONArray("selectedMatchUnitCodes")
            val matchCodes = if (matchArr != null) {
                (0 until matchArr.length()).map { matchArr.optString(it) }.filter { it.isNotBlank() }.take(3)
            } else seed.districtOpsV410.selectedMatchUnitCodes

            val hybObj = d410Obj.optJSONObject("hybridStreamChecks")
            val hybMap = LinkedHashMap<String, Boolean>()
            if (hybObj != null) {
                val keys = hybObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    hybMap[k] = hybObj.optBoolean(k, false)
                }
            }

            val pipeArr = d410Obj.optJSONArray("rtPresenterPipeline")
            val pipeline = if (pipeArr != null && pipeArr.length() > 0) {
                (0 until pipeArr.length()).map { idx ->
                    val po = pipeArr.getJSONObject(idx)
                    com.chadgeist.frontierfieldhouse.model.RtPresenterPipelineSlotKt(
                        id = po.optString("id", "rtp-$idx"),
                        monthLabel = po.optString("monthLabel", "Month"),
                        topicTitle = po.optString("topicTitle", "Topic"),
                        presenterName = po.optString("presenterName", "Presenter TBD"),
                        rtStaffLead = po.optString("rtStaffLead", "Chad Geist"),
                        status = po.optString("status", "Invited")
                    )
                }
            } else seed.districtOpsV410.rtPresenterPipeline

            val volArr = d410Obj.optJSONArray("volunteerRecognitionLog")
            val volLog = if (volArr != null) {
                (0 until volArr.length()).map { idx ->
                    val vo = volArr.getJSONObject(idx)
                    com.chadgeist.frontierfieldhouse.model.VolunteerRecognitionSpotEntryKt(
                        id = vo.optString("id", "spot-$idx"),
                        date = vo.optString("date", ""),
                        adultVolunteerName = vo.optString("adultVolunteerName", ""),
                        unitCode = vo.optString("unitCode", "Frontier District"),
                        awardTrack = vo.optString("awardTrack", "Frontiersman Award"),
                        citationNote = vo.optString("citationNote", ""),
                        updatedAt = vo.optString("updatedAt", "")
                    )
                }
            } else emptyList()

            val sqHostsArr = d410Obj.optJSONArray("scoutQuestStationHostCodes")
            val sqHosts = if (sqHostsArr != null) {
                (0 until sqHostsArr.length()).map { sqHostsArr.optString(it) }.filter { it.isNotBlank() }
            } else emptyList()

            val sqPacksArr = d410Obj.optJSONArray("scoutQuestAolPackCodes")
            val sqPacks = if (sqPacksArr != null) {
                (0 until sqPacksArr.length()).map { sqPacksArr.optString(it) }.filter { it.isNotBlank() }
            } else emptyList()

            val feedArr = d410Obj.optJSONArray("troop377CrossoverFeederCounts")
            val feeders = if (feedArr != null && feedArr.length() > 0) {
                (0 until feedArr.length()).map { idx ->
                    val fo = feedArr.getJSONObject(idx)
                    com.chadgeist.frontierfieldhouse.model.Troop377FeederPackCountKt(
                        packCode = fo.optString("packCode", "P-333F"),
                        expectedAolCount = maxOf(0, fo.optInt("expectedAolCount", 0)),
                        visitCompleted = fo.optBoolean("visitCompleted", false)
                    )
                }
            } else seed.districtOpsV410.troop377CrossoverFeederCounts

            val oriObj = d410Obj.optJSONObject("troop377OrientationChecks")
            val oriMap = LinkedHashMap<String, Boolean>()
            if (oriObj != null) {
                val keys = oriObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    oriMap[k] = oriObj.optBoolean(k, false)
                }
            }

            com.chadgeist.frontierfieldhouse.model.DistrictOpsV410StateKt(
                unitMetaOverrides = ovMap,
                rtPresentUnitCodes = rtPres,
                rtAttendanceHistoryByMonth = histMap,
                selectedMatchUnitCodes = matchCodes,
                hybridStreamChecks = hybMap,
                spotlightUnitCode = d410Obj.optString("spotlightUnitCode", "P-333F").ifBlank { "P-333F" },
                spotlightWinNote = d410Obj.optString("spotlightWinNote", ""),
                rtPresenterPipeline = pipeline,
                volunteerRecognitionLog = volLog,
                scoutQuestStationHostCodes = sqHosts,
                scoutQuestAolPackCodes = sqPacks,
                troop377CrossoverFeederCounts = feeders,
                troop377Jan31EarlyBirdCount = maxOf(0, d410Obj.optInt("troop377Jan31EarlyBirdCount", 0)),
                troop377OrientationChecks = oriMap
            )
        } else seed.districtOpsV410

        val f430Obj = root.optJSONObject("fieldOpsV430")
        val decodedFieldOpsV430 = if (f430Obj != null) {
            val corMap = seed.fieldOpsV430.corTriageByUnit.toMutableMap()
            val corObj = f430Obj.optJSONObject("corTriageByUnit")
            if (corObj != null) {
                val keys = corObj.keys()
                while (keys.hasNext()) {
                    val uid = keys.next()
                    val o = corObj.optJSONObject(uid) ?: continue
                    corMap[uid] = UnitJan1CorTriageItemKt(
                        unitId = uid,
                        corSignoffReady = o.optBoolean("corSignoffReady", false),
                        key3ActiveAndSafeguardingCurrent = o.optBoolean("key3ActiveAndSafeguardingCurrent", false),
                        councilSyncExceptionsCount = maxOf(0, o.optInt("councilSyncExceptionsCount", 0)),
                        charterAgreementDate = o.optString("charterAgreementDate", ""),
                        feb2028CycleBriefed = o.optBoolean("feb2028CycleBriefed", false)
                    )
                }
            }
            val baysArr = f430Obj.optJSONArray("deliveryDayBays")
            val bays = if (baysArr != null && baysArr.length() > 0) {
                (0 until baysArr.length()).mapNotNull { idx ->
                    val b = baysArr.optJSONObject(idx) ?: return@mapNotNull null
                    DeliveryPickupBayLotKt(
                        id = b.optString("id", "bay-$idx"),
                        bayLabel = b.optString("bayLabel", "Bay ${idx + 1}"),
                        leadAdult = b.optString("leadAdult", "Troop 377F Team"),
                        glazedDozensOrdered = maxOf(0, b.optInt("glazedDozensOrdered", 0)),
                        assortedDozensOrdered = maxOf(0, b.optInt("assortedDozensOrdered", 0)),
                        coffeeBagsOrdered = maxOf(0, b.optInt("coffeeBagsOrdered", 0)),
                        sortedReady = b.optBoolean("sortedReady", false),
                        pickedUpComplete = b.optBoolean("pickedUpComplete", false),
                        varianceNote = b.optString("varianceNote", "")
                    )
                }
            } else seed.fieldOpsV430.deliveryDayBays

            val eapChecks = LinkedHashMap<String, Boolean>()
            val eapObj = f430Obj.optJSONObject("eapIncidentChecks")
            if (eapObj != null) {
                val keys = eapObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    eapChecks[k] = eapObj.optBoolean(k, false)
                }
            }

            val pollArr = f430Obj.optJSONArray("rtTopicPollOptions")
            val pollOpts = if (pollArr != null && pollArr.length() > 0) {
                (0 until pollArr.length()).mapNotNull { idx ->
                    val o = pollArr.optJSONObject(idx) ?: return@mapNotNull null
                    val title = o.optString("topicTitle", "").trim()
                    if (title.isBlank()) null
                    else RtTopicPollOptionKt(
                        id = o.optString("id", "poll-$idx"),
                        topicTitle = title,
                        votes = maxOf(0, o.optInt("votes", 0))
                    )
                }.ifEmpty { seed.fieldOpsV430.rtTopicPollOptions }
            } else seed.fieldOpsV430.rtTopicPollOptions

            FieldOpsV430StateKt(
                corTriageByUnit = corMap,
                deliveryDayBays = bays,
                masterTruckVerified = f430Obj.optBoolean("masterTruckVerified", false),
                glazeStagingStartedEpochMs = if (f430Obj.isNull("glazeStagingStartedEpochMs")) null else f430Obj.optLong("glazeStagingStartedEpochMs"),
                deliveryVarianceSummary = f430Obj.optString("deliveryVarianceSummary", ""),
                selectedAlmanacVenueId = f430Obj.optString("selectedAlmanacVenueId", "hmsr").ifBlank { "hmsr" },
                almanacDateIso = f430Obj.optString("almanacDateIso", seed.fieldOpsV430.almanacDateIso).ifBlank { seed.fieldOpsV430.almanacDateIso },
                eapRangerOrVenueContact = f430Obj.optString("eapRangerOrVenueContact", seed.fieldOpsV430.eapRangerOrVenueContact),
                eapHealthOfficerRole = f430Obj.optString("eapHealthOfficerRole", seed.fieldOpsV430.eapHealthOfficerRole),
                eapRallyPointNote = f430Obj.optString("eapRallyPointNote", seed.fieldOpsV430.eapRallyPointNote),
                eapIncidentChecks = eapChecks,
                rtTopicPollOptions = pollOpts
            )
        } else seed.fieldOpsV430

        val w1Obj = root.optJSONObject("wave1Onboarding")
        val decodedWave1 = if (w1Obj != null) {
            val tArr = w1Obj.optJSONArray("trustedLeaderSenders")
            val trusted = if (tArr != null) {
                (0 until tArr.length()).mapNotNull { idx ->
                    val o = tArr.optJSONObject(idx) ?: return@mapNotNull null
                    val em = o.optString("email", "").trim().lowercase()
                    if (em.isBlank()) null
                    else com.chadgeist.frontierfieldhouse.model.TrustedLeaderSenderKt(
                        email = em,
                        name = o.optString("name", "").trim(),
                        role = o.optString("role", "Unit Leader").trim(),
                        targetOrgId = o.optString("targetOrgId", "pack-307").trim(),
                        defaultTarget = o.optString("defaultTarget", "unit-contact").trim(),
                        updatedAt = o.optString("updatedAt", "")
                    )
                }
            } else emptyList()

            val kArr = w1Obj.optJSONArray("importedSyncKeys")
            val syncKeys = if (kArr != null) {
                (0 until kArr.length()).map { kArr.optString(it, "").trim() }.filter { it.isNotBlank() }.distinct()
            } else emptyList()

            val dArr = w1Obj.optJSONArray("deletedContactIds")
            val delIds = if (dArr != null) {
                (0 until dArr.length()).map { dArr.optString(it, "").trim() }.filter { it.isNotBlank() }.distinct()
            } else emptyList()

            com.chadgeist.frontierfieldhouse.model.Wave1OnboardingStateKt(
                trustedLeaderSenders = trusted,
                importedSyncKeys = syncKeys,
                deletedContactIds = delIds
            )
        } else com.chadgeist.frontierfieldhouse.model.Wave1OnboardingStateKt()

        val defaultW3 = com.chadgeist.frontierfieldhouse.model.Wave3OperationsStateKt()
        val w3Obj = root.optJSONObject("wave3Operations")
        val decodedWave3 = if (w3Obj != null) {
            val packMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.Wave3AolPackBridgePlanKt>()
            defaultW3.aolBridgeByPack.forEach { (k, v) -> packMap[k] = v }
            val pObj = w3Obj.optJSONObject("aolBridgeByPack")
            if (pObj != null) {
                val keys = pObj.keys()
                while (keys.hasNext()) {
                    val uid = keys.next()
                    val row = pObj.optJSONObject(uid) ?: continue
                    val tArr = row.optJSONArray("targetTroopCodes")
                    val tCodes = if (tArr != null) {
                        (0 until tArr.length()).map { tArr.optString(it, "").trim() }.filter { it.isNotBlank() }.distinct()
                    } else defaultW3.aolBridgeByPack[uid]?.targetTroopCodes.orEmpty()
                    packMap[uid] = com.chadgeist.frontierfieldhouse.model.Wave3AolPackBridgePlanKt(
                        unitId = uid,
                        expectedAolCount = maxOf(0, row.optInt("expectedAolCount", 0)),
                        troopVisitDate = row.optString("troopVisitDate", "").trim(),
                        crossoverCeremonyDate = row.optString("crossoverCeremonyDate", "").trim(),
                        targetTroopCodes = tCodes,
                        jan1ActiveTransferVerified = row.optBoolean("jan1ActiveTransferVerified", false),
                        notes = row.optString("notes", "")
                    )
                }
            }
            com.chadgeist.frontierfieldhouse.model.Wave3OperationsStateKt(
                aolBridgeByPack = packMap,
                gtssTentingSeparateAnd2YrVerified = w3Obj.optBoolean("gtssTentingSeparateAnd2YrVerified", false),
                gtssEscooterAndBuddyBriefed = w3Obj.optBoolean("gtssEscooterAndBuddyBriefed", false),
                gtssRequirePartC72Hr = w3Obj.optBoolean("gtssRequirePartC72Hr", false),
                awardArrowheadTenureMet = w3Obj.optBoolean("awardArrowheadTenureMet", false),
                awardCommissionerKeyProjectNote = w3Obj.optString("awardCommissionerKeyProjectNote", "")
            )
        } else defaultW3

        val defaultW4 = com.chadgeist.frontierfieldhouse.model.Wave4OperationsStateKt()
        val w4Obj = root.optJSONObject("wave4Operations")
        val decodedWave4 = if (w4Obj != null) {
            val covMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.HmsrDailyAdultCoverageKt>()
            defaultW4.hmsrDailyAdultCoverage.forEach { (k, v) -> covMap[k] = v }
            val dObj = w4Obj.optJSONObject("hmsrDailyAdultCoverage")
            if (dObj != null) {
                listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { day ->
                    val row = dObj.optJSONObject(day)
                    if (row != null) {
                        covMap[day] = com.chadgeist.frontierfieldhouse.model.HmsrDailyAdultCoverageKt(
                            day = day,
                            registered21PlusCount = maxOf(0, row.optInt("registered21PlusCount", 0)),
                            female21PlusCount = maxOf(0, row.optInt("female21PlusCount", 0))
                        )
                    }
                }
            }
            com.chadgeist.frontierfieldhouse.model.Wave4OperationsStateKt(
                hmsrFemaleYouthAttending = w4Obj.optBoolean("hmsrFemaleYouthAttending", false),
                hmsrPaidEarlyBirdCount = maxOf(0, w4Obj.optInt("hmsrPaidEarlyBirdCount", 0)),
                hmsrPaidRegularCount = maxOf(0, w4Obj.optInt("hmsrPaidRegularCount", 0)),
                hmsrCampershipRequestedCount = maxOf(0, w4Obj.optInt("hmsrCampershipRequestedCount", 0)),
                hmsrDailyAdultCoverage = covMap,
                pairedDenChiefCount358 = maxOf(0, w4Obj.optInt("pairedDenChiefCount358", 0)),
                pairedDenChiefCount585 = maxOf(0, w4Obj.optInt("pairedDenChiefCount585", 0)),
                pairedJointEventDate358 = w4Obj.optString("pairedJointEventDate358", "").trim(),
                pairedJointEventDate585 = w4Obj.optString("pairedJointEventDate585", "").trim(),
                klondikeEventTitleOverride = w4Obj.optString("klondikeEventTitleOverride", "").trim()
            )
        } else defaultW4

        val defaultW5 = com.chadgeist.frontierfieldhouse.model.Wave5OperationsStateKt()
        val w5Obj = root.optJSONObject("wave5Operations")
        val decodedWave5 = if (w5Obj != null) {
            val planMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.Wave5UnitSuccessionAndBudgetPlanKt>()
            defaultW5.unitPlansByUnit.forEach { (k, v) -> planMap[k] = v }
            val plansObj = w5Obj.optJSONObject("unitPlansByUnit")
            if (plansObj != null) {
                listOf("pack-307", "pack-333", "pack-358", "troop-358", "pack-585", "troop-585").forEach { uid ->
                    val pObj = plansObj.optJSONObject(uid)
                    if (pObj != null) {
                        planMap[uid] = com.chadgeist.frontierfieldhouse.model.Wave5UnitSuccessionAndBudgetPlanKt(
                            unitId = uid,
                            successionStatus = pObj.optString("successionStatus", "Unset").ifBlank { "Unset" },
                            apprenticeRoleNote = pObj.optString("apprenticeRoleNote", "").trim(),
                            iolsOrBalooTargetCount = maxOf(0, pObj.optInt("iolsOrBalooTargetCount", 0)),
                            renewalBillingMode = pObj.optString("renewalBillingMode", "Unset").ifBlank { "Unset" },
                            annualBudgetAdopted = pObj.optBoolean("annualBudgetAdopted", false),
                            feb2028CommonCycleReady = pObj.optBoolean("feb2028CommonCycleReady", false),
                            annualDuesNote = pObj.optString("annualDuesNote", "").trim()
                        )
                    }
                }
            }

            val staffList = mutableListOf<com.chadgeist.frontierfieldhouse.model.DistrictEventStaffAssignmentKt>()
            val staffArr = w5Obj.optJSONArray("districtEventStaffRoster")
            if (staffArr != null) {
                for (idx in 0 until staffArr.length()) {
                    val sObj = staffArr.optJSONObject(idx) ?: continue
                    val sid = sObj.optString("id", "").trim()
                    val sName = sObj.optString("adultName", "").trim()
                    if (sid.isNotEmpty() && sName.isNotEmpty()) {
                        staffList.add(
                            com.chadgeist.frontierfieldhouse.model.DistrictEventStaffAssignmentKt(
                                id = sid,
                                adultName = sName,
                                dutyRole = sObj.optString("dutyRole", "Station Mayor").ifBlank { "Station Mayor" },
                                eventTitle = sObj.optString("eventTitle", "Frontier District Event").ifBlank { "Frontier District Event" },
                                yptVerified = sObj.optBoolean("yptVerified", true),
                                cert5YrVerified = sObj.optBoolean("cert5YrVerified", false),
                                updatedAt = sObj.optString("updatedAt", "")
                            )
                        )
                    }
                }
            }

            val fsObj = w5Obj.optJSONObject("fundraiserSettlement")
            val decodedFs = if (fsObj != null) {
                com.chadgeist.frontierfieldhouse.model.FundraiserFinancialSettlementKt(
                    glazedSellPrice = maxOf(0.0, fsObj.optDouble("glazedSellPrice", 0.0)),
                    glazedWholesaleCost = maxOf(0.0, fsObj.optDouble("glazedWholesaleCost", 0.0)),
                    assortedSellPrice = maxOf(0.0, fsObj.optDouble("assortedSellPrice", 0.0)),
                    assortedWholesaleCost = maxOf(0.0, fsObj.optDouble("assortedWholesaleCost", 0.0)),
                    coffeeSellPrice = maxOf(0.0, fsObj.optDouble("coffeeSellPrice", 0.0)),
                    coffeeWholesaleCost = maxOf(0.0, fsObj.optDouble("coffeeWholesaleCost", 0.0)),
                    supplyAndDeliveryExpense = maxOf(0.0, fsObj.optDouble("supplyAndDeliveryExpense", 0.0)),
                    vendorInvoicePaid = fsObj.optBoolean("vendorInvoicePaid", false),
                    treasurerDepositVerified = fsObj.optBoolean("treasurerDepositVerified", false),
                    settlementNote = fsObj.optString("settlementNote", "").trim()
                )
            } else com.chadgeist.frontierfieldhouse.model.FundraiserFinancialSettlementKt()

            val gtObj = w5Obj.optJSONObject("postOutingGearTriage")
            val decodedGt = if (gtObj != null) {
                com.chadgeist.frontierfieldhouse.model.PostOutingGearTriageKt(
                    wetTentsDryingCount = maxOf(0, gtObj.optInt("wetTentsDryingCount", 0)),
                    stoveOrLanternRepairCount = maxOf(0, gtObj.optInt("stoveOrLanternRepairCount", 0)),
                    consumablesRestockNote = gtObj.optString("consumablesRestockNote", "").trim(),
                    assignedQmPatrolNote = gtObj.optString("assignedQmPatrolNote", "").trim(),
                    allBinsReturnedVerified = gtObj.optBoolean("allBinsReturnedVerified", false)
                )
            } else com.chadgeist.frontierfieldhouse.model.PostOutingGearTriageKt()

            com.chadgeist.frontierfieldhouse.model.Wave5OperationsStateKt(
                unitPlansByUnit = planMap,
                rtHandoutResourceLinksNote = w5Obj.optString("rtHandoutResourceLinksNote", "").trim(),
                rtDistrictAnnouncementsNote = w5Obj.optString("rtDistrictAnnouncementsNote", "").trim(),
                districtEventStaffRoster = staffList,
                fundraiserSettlement = decodedFs,
                postOutingGearTriage = decodedGt
            )
        } else defaultW5

        val defaultW6 = com.chadgeist.frontierfieldhouse.model.Wave6OperationsStateKt()
        val w6Obj = root.optJSONObject("wave6Operations")
        val decodedWave6 = if (w6Obj != null) {
            val w6PlanMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.Wave6UnitRecruitmentAndOutdoorPlanKt>()
            defaultW6.unitRecruitmentAndOutdoorByUnit.forEach { (k, v) -> w6PlanMap[k] = v }
            val w6PlansObj = w6Obj.optJSONObject("unitRecruitmentAndOutdoorByUnit")
            if (w6PlansObj != null) {
                listOf("pack-307", "pack-333", "pack-358", "troop-358", "pack-585", "troop-585").forEach { uid ->
                    val pObj = w6PlansObj.optJSONObject(uid)
                    if (pObj != null) {
                        w6PlanMap[uid] = com.chadgeist.frontierfieldhouse.model.Wave6UnitRecruitmentAndOutdoorPlanKt(
                            unitId = uid,
                            joinNightDate = pObj.optString("joinNightDate", "").trim(),
                            beAScoutPinVerified = pObj.optBoolean("beAScoutPinVerified", false),
                            onlineAppsReviewedCurrent = pObj.optBoolean("onlineAppsReviewedCurrent", false),
                            newFamilyWelcomeChairNote = pObj.optString("newFamilyWelcomeChairNote", "").trim(),
                            targetNewYouthGoal = maxOf(0, pObj.optInt("targetNewYouthGoal", 0)),
                            outdoorRhythmStatus = pObj.optString("outdoorRhythmStatus", "Unset").ifBlank { "Unset" },
                            summerOrDayCampBooked = pObj.optBoolean("summerOrDayCampBooked", false),
                            annualCalendarShared = pObj.optBoolean("annualCalendarShared", false),
                            superActivityDestinationNote = pObj.optString("superActivityDestinationNote", "").trim()
                        )
                    }
                }
            }

            val rosObj = w6Obj.optJSONObject("rtBreakoutRunOfShow")
            val decodedRos = if (rosObj != null) {
                com.chadgeist.frontierfieldhouse.model.RtBreakoutRunOfShowPlanKt(
                    openingHook3Min = rosObj.optString("openingHook3Min", "").trim(),
                    coreDemo12Min = rosObj.optString("coreDemo12Min", "").trim(),
                    unitTakeaway5Min = rosObj.optString("unitTakeaway5Min", "").trim(),
                    cubFacilitatorAdult = rosObj.optString("cubFacilitatorAdult", "").trim(),
                    troopFacilitatorAdult = rosObj.optString("troopFacilitatorAdult", "").trim(),
                    avAndHandoutsReady = rosObj.optBoolean("avAndHandoutsReady", false)
                )
            } else com.chadgeist.frontierfieldhouse.model.RtBreakoutRunOfShowPlanKt()

            val ecObj = w6Obj.optJSONObject("districtEventContingency")
            val decodedEc = if (ecObj != null) {
                com.chadgeist.frontierfieldhouse.model.DistrictEventContingencyPlanKt(
                    hostPermitConfirmed = ecObj.optBoolean("hostPermitConfirmed", false),
                    firstAidAndWarmingStocked = ecObj.optBoolean("firstAidAndWarmingStocked", false),
                    weatherPosture = ecObj.optString("weatherPosture", "Green — Full Outdoor").ifBlank { "Green — Full Outdoor" },
                    parkingAndTrailerNote = ecObj.optString("parkingAndTrailerNote", "").trim(),
                    nearestUrgentCareNote = ecObj.optString("nearestUrgentCareNote", "").trim(),
                    campmasterOrFacilityContact = ecObj.optString("campmasterOrFacilityContact", "").trim()
                )
            } else com.chadgeist.frontierfieldhouse.model.DistrictEventContingencyPlanKt()

            val thObj = w6Obj.optJSONObject("troop377Hospitality")
            val decodedTh = if (thObj != null) {
                com.chadgeist.frontierfieldhouse.model.Troop377SpecialEventHospitalityKt(
                    eventTitle = thObj.optString("eventTitle", "").trim(),
                    eventDate = thObj.optString("eventDate", "").trim(),
                    venueSetupNote = thObj.optString("venueSetupNote", "").trim(),
                    hospitalityLead = thObj.optString("hospitalityLead", "Chad Geist").ifBlank { "Chad Geist" },
                    expectedGuestsCount = maxOf(0, thObj.optInt("expectedGuestsCount", 0)),
                    ceremonyScriptReady = thObj.optBoolean("ceremonyScriptReady", false),
                    hallSetupVerified = thObj.optBoolean("hallSetupVerified", false)
                )
            } else com.chadgeist.frontierfieldhouse.model.Troop377SpecialEventHospitalityKt()

            val nsoObj = w6Obj.optJSONObject("troop377NewScoutOnboarding")
            val decodedNso = if (nsoObj != null) {
                com.chadgeist.frontierfieldhouse.model.Troop377NewScoutOnboardingKt(
                    incomingFirstYearCount = maxOf(0, nsoObj.optInt("incomingFirstYearCount", 0)),
                    parentOrientationHeld = nsoObj.optBoolean("parentOrientationHeld", false),
                    patrolAndHandbookAssignedCount = maxOf(0, nsoObj.optInt("patrolAndHandbookAssignedCount", 0)),
                    shakeoutCampoutCompletedCount = maxOf(0, nsoObj.optInt("shakeoutCampoutCompletedCount", 0)),
                    hmsrFirstYearProgramNote = nsoObj.optString("hmsrFirstYearProgramNote", "").trim(),
                    troopGuideAsmMentor = nsoObj.optString("troopGuideAsmMentor", "").trim()
                )
            } else com.chadgeist.frontierfieldhouse.model.Troop377NewScoutOnboardingKt()

            com.chadgeist.frontierfieldhouse.model.Wave6OperationsStateKt(
                unitRecruitmentAndOutdoorByUnit = w6PlanMap,
                rtBreakoutRunOfShow = decodedRos,
                districtEventContingency = decodedEc,
                troop377Hospitality = decodedTh,
                troop377NewScoutOnboarding = decodedNso
            )
        } else defaultW6

        val defaultW7 = com.chadgeist.frontierfieldhouse.model.Wave7OperationsStateKt()
        val w7Obj = root.optJSONObject("wave7Operations")
        val decodedWave7 = if (w7Obj != null) {
            val w7PlanMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.Wave7UnitAdvancementAndCharterPlanKt>()
            defaultW7.unitAdvancementAndCharterByUnit.forEach { (k, v) -> w7PlanMap[k] = v }
            val w7PlansObj = w7Obj.optJSONObject("unitAdvancementAndCharterByUnit")
            if (w7PlansObj != null) {
                listOf("pack-307", "pack-333", "pack-358", "troop-358", "pack-585", "troop-585").forEach { uid ->
                    val pObj = w7PlansObj.optJSONObject(uid)
                    if (pObj != null) {
                        w7PlanMap[uid] = com.chadgeist.frontierfieldhouse.model.Wave7UnitAdvancementAndCharterPlanKt(
                            unitId = uid,
                            scoutbookPlusSynced = pObj.optBoolean("scoutbookPlusSynced", false),
                            recognitionCadenceStatus = pObj.optString("recognitionCadenceStatus", "Unset").ifBlank { "Unset" },
                            nextCelebrationDate = pObj.optString("nextCelebrationDate", "").trim(),
                            advancementChairAdult = pObj.optString("advancementChairAdult", "").trim(),
                            youthLeadershipOrDenChiefActive = pObj.optBoolean("youthLeadershipOrDenChiefActive", false),
                            annualReportPresentedToCharter = pObj.optBoolean("annualReportPresentedToCharter", false),
                            facilityWalkthroughVerified = pObj.optBoolean("facilityWalkthroughVerified", false),
                            serviceOrScoutSundayDate = pObj.optString("serviceOrScoutSundayDate", "").trim(),
                            charterPartnerGratitudeNote = pObj.optString("charterPartnerGratitudeNote", "").trim()
                        )
                    }
                }
            }

            val dcArr = w7Obj.optJSONArray("dcHuddleActions")
            val decodedDcActions = if (dcArr != null) {
                (0 until dcArr.length()).mapNotNull { idx ->
                    val aObj = dcArr.optJSONObject(idx) ?: return@mapNotNull null
                    val topic = aObj.optString("topicSummary", "").trim()
                    if (topic.isEmpty()) null
                    else com.chadgeist.frontierfieldhouse.model.DcHuddleActionItemKt(
                        id = aObj.optString("id", "dch-$idx"),
                        owner = aObj.optString("owner", "Chad Geist").ifBlank { "Chad Geist" },
                        targetUnitCode = aObj.optString("targetUnitCode", "All Frontier").ifBlank { "All Frontier" },
                        topicSummary = topic,
                        dueDate = aObj.optString("dueDate", "").trim(),
                        resolved = aObj.optBoolean("resolved", false),
                        updatedAt = aObj.optString("updatedAt", "")
                    )
                }
            } else emptyList()

            val aarObj = w7Obj.optJSONObject("districtEventAfterAction")
            val decodedAar = if (aarObj != null) {
                com.chadgeist.frontierfieldhouse.model.DistrictEventAfterActionPlaybookKt(
                    eventTitle = aarObj.optString("eventTitle", "").trim(),
                    participatingPatrolsOrDensCount = maxOf(0, aarObj.optInt("participatingPatrolsOrDensCount", 0)),
                    registeredAdultVolunteersCount = maxOf(0, aarObj.optInt("registeredAdultVolunteersCount", 0)),
                    whatWorkedBestNote = aarObj.optString("whatWorkedBestNote", "").trim(),
                    fixForNextYearNote = aarObj.optString("fixForNextYearNote", "").trim(),
                    gearAndConsumablesRestockNote = aarObj.optString("gearAndConsumablesRestockNote", "").trim(),
                    thankYouNotesSent = aarObj.optBoolean("thankYouNotesSent", false)
                )
            } else com.chadgeist.frontierfieldhouse.model.DistrictEventAfterActionPlaybookKt()

            val svcArr = w7Obj.optJSONArray("troop377ServiceProjects")
            val decodedSvc = if (svcArr != null) {
                (0 until svcArr.length()).mapNotNull { idx ->
                    val sObj = svcArr.optJSONObject(idx) ?: return@mapNotNull null
                    val title = sObj.optString("projectTitle", "").trim()
                    if (title.isEmpty()) null
                    else com.chadgeist.frontierfieldhouse.model.Troop377ServiceProjectEntryKt(
                        id = sObj.optString("id", "svc-$idx"),
                        projectTitle = title,
                        serviceDate = sObj.optString("serviceDate", "").trim(),
                        beneficiaryOrg = sObj.optString("beneficiaryOrg", "").trim(),
                        youthCount = maxOf(0, sObj.optInt("youthCount", 0)),
                        adultCount = maxOf(0, sObj.optInt("adultCount", 0)),
                        hoursPerPerson = maxOf(0.5, sObj.optDouble("hoursPerPerson", 2.0)),
                        isConservation = sObj.optBoolean("isConservation", false),
                        adultLead = sObj.optString("adultLead", "Chad Geist").ifBlank { "Chad Geist" },
                        loggedInScoutbookPlus = sObj.optBoolean("loggedInScoutbookPlus", false),
                        updatedAt = sObj.optString("updatedAt", "")
                    )
                }
            } else emptyList()

            val csObj = w7Obj.optJSONObject("troop377CommissarySafety")
            val decodedCs = if (csObj != null) {
                com.chadgeist.frontierfieldhouse.model.Troop377CampoutCommissarySafetyKt(
                    activePatrolMenusCount = maxOf(0, csObj.optInt("activePatrolMenusCount", 0)),
                    menusAndDutyRostersVerifiedCount = maxOf(0, csObj.optInt("menusAndDutyRostersVerifiedCount", 0)),
                    allergyAndDietaryControlsConfirmed = csObj.optBoolean("allergyAndDietaryControlsConfirmed", false),
                    adultLiquidFuelSupervisionVerified = csObj.optBoolean("adultLiquidFuelSupervisionVerified", false),
                    bearBagOrCritterLockConfirmed = csObj.optBoolean("bearBagOrCritterLockConfirmed", false),
                    waterAndFuelReservesNote = csObj.optString("waterAndFuelReservesNote", "").trim(),
                    grubmasterAdultAdvisor = csObj.optString("grubmasterAdultAdvisor", "").trim()
                )
            } else com.chadgeist.frontierfieldhouse.model.Troop377CampoutCommissarySafetyKt()

            com.chadgeist.frontierfieldhouse.model.Wave7OperationsStateKt(
                unitAdvancementAndCharterByUnit = w7PlanMap,
                dcHuddleActions = decodedDcActions,
                dcCouncilSyncWinsNote = w7Obj.optString("dcCouncilSyncWinsNote", "").trim(),
                dcCalendarHeadsUpNote = w7Obj.optString("dcCalendarHeadsUpNote", "").trim(),
                districtEventAfterAction = decodedAar,
                troop377ServiceProjects = decodedSvc,
                troop377CommissarySafety = decodedCs
            )
        } else defaultW7

        val defaultW8 = com.chadgeist.frontierfieldhouse.model.Wave8OperationsStateKt()
        val w8Obj = root.optJSONObject("wave8Operations")
        val decodedWave8 = if (w8Obj != null) {
            val w8RetMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.Wave8UnitRetentionPlanKt>()
            defaultW8.unitRetentionByUnit.forEach { (k, v) -> w8RetMap[k] = v }
            val w8RetObj = w8Obj.optJSONObject("unitRetentionByUnit")
            if (w8RetObj != null) {
                listOf("pack-307", "pack-333", "pack-358", "troop-358", "pack-585", "troop-585").forEach { uid ->
                    val rObj = w8RetObj.optJSONObject(uid)
                    if (rObj != null) {
                        w8RetMap[uid] = com.chadgeist.frontierfieldhouse.model.Wave8UnitRetentionPlanKt(
                            unitId = uid,
                            familyPulseCheckCompleted = rObj.optBoolean("familyPulseCheckCompleted", false),
                            inactiveOutreachCadence = rObj.optString("inactiveOutreachCadence", "Unset").ifBlank { "Unset" },
                            familiesNeedingFollowUpCount = maxOf(0, rObj.optInt("familiesNeedingFollowUpCount", 0)),
                            retentionLeadAdult = rObj.optString("retentionLeadAdult", "").trim(),
                            programHighlightHookNote = rObj.optString("programHighlightHookNote", "").trim()
                        )
                    }
                }
            }

            val w8BridgeMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.PairedSiblingBridgePlanKt>()
            defaultW8.siblingBridgesByKey.forEach { (k, v) -> w8BridgeMap[k] = v }
            val w8BridgeObj = w8Obj.optJSONObject("siblingBridgesByKey")
            if (w8BridgeObj != null) {
                defaultW8.siblingBridgesByKey.forEach { (pk, defRow) ->
                    val bObj = w8BridgeObj.optJSONObject(pk)
                    if (bObj != null) {
                        w8BridgeMap[pk] = com.chadgeist.frontierfieldhouse.model.PairedSiblingBridgePlanKt(
                            pairKey = pk,
                            label = defRow.label,
                            denChiefsPlacedCount = maxOf(0, bObj.optInt("denChiefsPlacedCount", 0)),
                            jointEventOrCrossoverDate = bObj.optString("jointEventOrCrossoverDate", "").trim(),
                            gearAndTrailerSharingAgreed = bObj.optBoolean("gearAndTrailerSharingAgreed", false),
                            jointCommitteeCheckInHeld = bObj.optBoolean("jointCommitteeCheckInHeld", false),
                            troopLiaisonAdult = bObj.optString("troopLiaisonAdult", "").trim()
                        )
                    }
                }
            }

            val spkArr = w8Obj.optJSONArray("rtGuestSpeakers")
            val decodedSpeakers = if (spkArr != null) {
                (0 until spkArr.length()).mapNotNull { idx ->
                    val sObj = spkArr.optJSONObject(idx) ?: return@mapNotNull null
                    com.chadgeist.frontierfieldhouse.model.RtGuestSpeakerSlotKt(
                        id = sObj.optString("id", "spk-$idx"),
                        monthOrDateLabel = sObj.optString("monthOrDateLabel", "").trim(),
                        speakerAdultName = sObj.optString("speakerAdultName", "").trim(),
                        roleOrCommittee = sObj.optString("roleOrCommittee", "").trim(),
                        segmentTopic = sObj.optString("segmentTopic", "").trim(),
                        allocatedMinutes = maxOf(1, sObj.optInt("allocatedMinutes", 10)),
                        materialsReceived = sObj.optBoolean("materialsReceived", false),
                        updatedAt = sObj.optString("updatedAt", "")
                    )
                }
            } else emptyList()

            val ebObj = w8Obj.optJSONObject("districtEventBudgetAndPatches")
            val decodedEb = if (ebObj != null) {
                com.chadgeist.frontierfieldhouse.model.DistrictEventBudgetAndPatchesKt(
                    eventTitle = ebObj.optString("eventTitle", "").trim(),
                    patchesOrderedCount = maxOf(0, ebObj.optInt("patchesOrderedCount", 0)),
                    patchesOnHandCount = maxOf(0, ebObj.optInt("patchesOnHandCount", 0)),
                    ribbonsAndAwardsReady = ebObj.optBoolean("ribbonsAndAwardsReady", false),
                    estimatedParticipantsCount = maxOf(0, ebObj.optInt("estimatedParticipantsCount", 0)),
                    perParticipantFeeDollars = maxOf(0.0, ebObj.optDouble("perParticipantFeeDollars", 0.0)),
                    estimatedSiteAndSupplyCostDollars = maxOf(0.0, ebObj.optDouble("estimatedSiteAndSupplyCostDollars", 0.0)),
                    councilAccountCodeOrNote = ebObj.optString("councilAccountCodeOrNote", "").trim(),
                    budgetSubmittedToDe = ebObj.optBoolean("budgetSubmittedToDe", false)
                )
            } else com.chadgeist.frontierfieldhouse.model.DistrictEventBudgetAndPatchesKt()

            val bcObj = w8Obj.optJSONObject("troop377BoothChecklist")
            val decodedBc = if (bcObj != null) {
                com.chadgeist.frontierfieldhouse.model.Troop377StorefrontBoothChecklistKt(
                    venueLocationLabel = bcObj.optString("venueLocationLabel", "").trim(),
                    twoDeepAdultCashCustodiansConfirmed = bcObj.optBoolean("twoDeepAdultCashCustodiansConfirmed", false),
                    councilMoneyEarningPermitOnHand = bcObj.optBoolean("councilMoneyEarningPermitOnHand", false),
                    changeBankStartingDollars = maxOf(0.0, bcObj.optDouble("changeBankStartingDollars", 0.0)),
                    digitalQrPaymentTested = bcObj.optBoolean("digitalQrPaymentTested", false),
                    youthCourtesyAndSafetyBriefed = bcObj.optBoolean("youthCourtesyAndSafetyBriefed", false),
                    boothShiftLeadAdult = bcObj.optString("boothShiftLeadAdult", "Chad Geist").ifBlank { "Chad Geist" }
                )
            } else com.chadgeist.frontierfieldhouse.model.Troop377StorefrontBoothChecklistKt()

            val swObj = w8Obj.optJSONObject("troop377HmsrSwimAndDietary")
            val decodedSw = if (swObj != null) {
                com.chadgeist.frontierfieldhouse.model.Troop377HmsrSwimAndDietaryPrepKt(
                    preCampSwimChecksCompletedCount = maxOf(0, swObj.optInt("preCampSwimChecksCompletedCount", 0)),
                    preCampSwimTestDate = swObj.optString("preCampSwimTestDate", "").trim(),
                    diningHallDietaryFormsSubmittedCount = maxOf(0, swObj.optInt("diningHallDietaryFormsSubmittedCount", 0)),
                    campershipApplicationsSubmitted = swObj.optBoolean("campershipApplicationsSubmitted", false),
                    tradingPostAndFeeGuidanceShared = swObj.optBoolean("tradingPostAndFeeGuidanceShared", false),
                    swimCheckCoordinatorAdult = swObj.optString("swimCheckCoordinatorAdult", "").trim()
                )
            } else com.chadgeist.frontierfieldhouse.model.Troop377HmsrSwimAndDietaryPrepKt()

            com.chadgeist.frontierfieldhouse.model.Wave8OperationsStateKt(
                unitRetentionByUnit = w8RetMap,
                siblingBridgesByKey = w8BridgeMap,
                rtGuestSpeakers = decodedSpeakers,
                rtChurchKeySetupLeadAdult = w8Obj.optString("rtChurchKeySetupLeadAdult", "").trim(),
                rtCoffeeHospitalityReady = w8Obj.optBoolean("rtCoffeeHospitalityReady", false),
                districtEventBudgetAndPatches = decodedEb,
                troop377BoothChecklist = decodedBc,
                troop377HmsrSwimAndDietary = decodedSw
            )
        } else defaultW8

        val defaultW9 = com.chadgeist.frontierfieldhouse.model.Wave9OperationsStateKt()
        val w9Obj = root.optJSONObject("wave9Operations")
        val decodedWave9 = if (w9Obj != null) {
            val w9PlanMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.Wave9UnitAdultTrainingAndCadencePlanKt>()
            defaultW9.unitTrainingAndCadenceByUnit.forEach { (k, v) -> w9PlanMap[k] = v }
            val w9PlansObj = w9Obj.optJSONObject("unitTrainingAndCadenceByUnit")
            if (w9PlansObj != null) {
                listOf("pack-307", "pack-333", "pack-358", "troop-358", "pack-585", "troop-585").forEach { uid ->
                    val pObj = w9PlansObj.optJSONObject(uid)
                    if (pObj != null) {
                        w9PlanMap[uid] = com.chadgeist.frontierfieldhouse.model.Wave9UnitAdultTrainingAndCadencePlanKt(
                            unitId = uid,
                            directContactLeadersCount = maxOf(0, pObj.optInt("directContactLeadersCount", 0)),
                            positionTrainedLeadersCount = maxOf(0, pObj.optInt("positionTrainedLeadersCount", 0)),
                            allAdultsSafeguardingCurrent = pObj.optBoolean("allAdultsSafeguardingCurrent", false),
                            unitTrainingChairAdult = pObj.optString("unitTrainingChairAdult", "").trim(),
                            nextTrainingTargetNote = pObj.optString("nextTrainingTargetNote", "").trim(),
                            q1AssessmentLogged = pObj.optBoolean("q1AssessmentLogged", false),
                            q2SummerProgramCheck = pObj.optBoolean("q2SummerProgramCheck", false),
                            q3FallJoinBudgetCheck = pObj.optBoolean("q3FallJoinBudgetCheck", false),
                            q4RenewalKey3Check = pObj.optBoolean("q4RenewalKey3Check", false)
                        )
                    }
                }
            }

            val ftObj = w9Obj.optJSONObject("frontier44Triage")
            val decodedFt = if (ftObj != null) {
                val codesArr = ftObj.optJSONArray("priorityUnitCodes")
                val codes = if (codesArr != null) {
                    (0 until codesArr.length()).mapNotNull { i ->
                        codesArr.optString(i, "").trim().takeIf { it.isNotBlank() }
                    }.distinct()
                } else emptyList()
                com.chadgeist.frontierfieldhouse.model.Frontier44TriageNoteboardKt(
                    priorityUnitCodes = codes,
                    openCommissionerRecruitsCount = maxOf(0, ftObj.optInt("openCommissionerRecruitsCount", 0)),
                    districtMembershipRallyNote = ftObj.optString("districtMembershipRallyNote", "").trim(),
                    nextDistrictKey3BriefNote = ftObj.optString("nextDistrictKey3BriefNote", "").trim()
                )
            } else com.chadgeist.frontierfieldhouse.model.Frontier44TriageNoteboardKt()

            val cgObj = w9Obj.optJSONObject("districtEventCommsAndGate")
            val decodedCg = if (cgObj != null) {
                com.chadgeist.frontierfieldhouse.model.DistrictEventCommsAndGatePlanKt(
                    checkInTableOpenTime = cgObj.optString("checkInTableOpenTime", "").trim(),
                    primaryFrsGmrsChannelNote = cgObj.optString("primaryFrsGmrsChannelNote", "").trim(),
                    cellDeadZoneBackupNote = cgObj.optString("cellDeadZoneBackupNote", "").trim(),
                    unitsCheckedInCount = maxOf(0, cgObj.optInt("unitsCheckedInCount", 0)),
                    unitsCheckedOutCleanCount = maxOf(0, cgObj.optInt("unitsCheckedOutCleanCount", 0)),
                    lostPersonProtocolBriefedToStaff = cgObj.optBoolean("lostPersonProtocolBriefedToStaff", false),
                    gateRegistrarAdult = cgObj.optString("gateRegistrarAdult", "").trim()
                )
            } else com.chadgeist.frontierfieldhouse.model.DistrictEventCommsAndGatePlanKt()

            val trObj = w9Obj.optJSONObject("troop377TrailerSafety")
            val decodedTr = if (trObj != null) {
                com.chadgeist.frontierfieldhouse.model.Troop377TrailerSafetyReadinessKt(
                    paInspectionExpirationMonth = trObj.optString("paInspectionExpirationMonth", "").trim(),
                    registrationAndPlateCurrent = trObj.optBoolean("registrationAndPlateCurrent", false),
                    tiresBearingsAndSpareVerified = trObj.optBoolean("tiresBearingsAndSpareVerified", false),
                    lightsBreakawayAndChainsChecked = trObj.optBoolean("lightsBreakawayAndChainsChecked", false),
                    fireExtinguisherAndFirstAidInTrailer = trObj.optBoolean("fireExtinguisherAndFirstAidInTrailer", false),
                    approvedTowDriversNote = trObj.optString("approvedTowDriversNote", "").trim(),
                    trailerStorageLocationNote = trObj.optString("trailerStorageLocationNote", "").trim()
                )
            } else com.chadgeist.frontierfieldhouse.model.Troop377TrailerSafetyReadinessKt()

            val egObj = w9Obj.optJSONObject("troop377EagleSupport")
            val decodedEg = if (egObj != null) {
                com.chadgeist.frontierfieldhouse.model.Troop377EagleWorkdaySupportKt(
                    activeEagleWorkdaysCount = maxOf(0, egObj.optInt("activeEagleWorkdaysCount", 0)),
                    committeeProposalReviewsCount = maxOf(0, egObj.optInt("committeeProposalReviewsCount", 0)),
                    fundraisingAppRulesBriefed = egObj.optBoolean("fundraisingAppRulesBriefed", false),
                    toolSafetyAdultSupervisorAssigned = egObj.optBoolean("toolSafetyAdultSupervisorAssigned", false),
                    beneficiarySignoffReminderShared = egObj.optBoolean("beneficiarySignoffReminderShared", false),
                    eagleAdvisorAdultLead = egObj.optString("eagleAdvisorAdultLead", "Chad Geist").ifBlank { "Chad Geist" }
                )
            } else com.chadgeist.frontierfieldhouse.model.Troop377EagleWorkdaySupportKt()

            com.chadgeist.frontierfieldhouse.model.Wave9OperationsStateKt(
                unitTrainingAndCadenceByUnit = w9PlanMap,
                frontier44Triage = decodedFt,
                districtEventCommsAndGate = decodedCg,
                troop377TrailerSafety = decodedTr,
                troop377EagleSupport = decodedEg
            )
        } else defaultW9

        val defaultW10 = com.chadgeist.frontierfieldhouse.model.Wave10OperationsStateKt()
        val w10Obj = root.optJSONObject("wave10Operations")
        val decodedWave10 = if (w10Obj != null) {
            val w10UnitMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.Wave10UnitAnnualCapstonePlanKt>()
            defaultW10.unitAnnualCapstoneByUnit.forEach { (k, v) -> w10UnitMap[k] = v }
            val w10UnitsObj = w10Obj.optJSONObject("unitAnnualCapstoneByUnit")
            if (w10UnitsObj != null) {
                listOf("pack-307", "pack-333", "pack-358", "troop-358", "pack-585", "troop-585").forEach { uid ->
                    val pObj = w10UnitsObj.optJSONObject(uid)
                    if (pObj != null) {
                        w10UnitMap[uid] = com.chadgeist.frontierfieldhouse.model.Wave10UnitAnnualCapstonePlanKt(
                            unitId = uid,
                            annualPlanningConferenceHeld = pObj.optBoolean("annualPlanningConferenceHeld", false),
                            twelveMonthCalendarPublished = pObj.optBoolean("twelveMonthCalendarPublished", false),
                            unitSelfAssessmentReviewed = pObj.optBoolean("unitSelfAssessmentReviewed", false),
                            topCapstoneStrengthNote = pObj.optString("topCapstoneStrengthNote", "").trim(),
                            nextYearPriorityFocusNote = pObj.optString("nextYearPriorityFocusNote", "").trim()
                        )
                    }
                }
            }

            val ccObj = w10Obj.optJSONObject("commissionerAnnualCapstone")
            val decodedCc = if (ccObj != null) {
                com.chadgeist.frontierfieldhouse.model.CommissionerAnnualServiceCapstoneKt(
                    annualContinuingEdEventNote = ccObj.optString("annualContinuingEdEventNote", "").trim(),
                    continuingEdCompleted = ccObj.optBoolean("continuingEdCompleted", false),
                    arrowheadOrExcellenceSubmitted = ccObj.optBoolean("arrowheadOrExcellenceSubmitted", false),
                    myScoutingAnnualSyncVerified = ccObj.optBoolean("myScoutingAnnualSyncVerified", false),
                    nextScoutingYearFocusNote = ccObj.optString("nextScoutingYearFocusNote", "").trim()
                )
            } else com.chadgeist.frontierfieldhouse.model.CommissionerAnnualServiceCapstoneKt()

            val themesArr = w10Obj.optJSONArray("rtAnnualThemes")
            val decodedThemes = if (themesArr != null) {
                (0 until themesArr.length()).mapNotNull { idx ->
                    val tObj = themesArr.optJSONObject(idx) ?: return@mapNotNull null
                    com.chadgeist.frontierfieldhouse.model.RtAnnualThemeSlotKt(
                        id = tObj.optString("id", "rtt-$idx"),
                        monthLabel = tObj.optString("monthLabel", "").trim(),
                        coreTheme = tObj.optString("coreTheme", "").trim(),
                        cubBreakoutLead = tObj.optString("cubBreakoutLead", "").trim(),
                        troopBreakoutLead = tObj.optString("troopBreakoutLead", "").trim(),
                        confirmed = tObj.optBoolean("confirmed", false),
                        updatedAt = tObj.optString("updatedAt", "")
                    )
                }
            } else emptyList()

            val glObj = w10Obj.optJSONObject("districtEventGearLocker")
            val decodedGl = if (glObj != null) {
                com.chadgeist.frontierfieldhouse.model.DistrictEventGearAndTrophyLockerKt(
                    pinewoodTrackAndTimerStatusNote = glObj.optString("pinewoodTrackAndTimerStatusNote", "").trim(),
                    klondikeSignsAndPolesStoredClean = glObj.optBoolean("klondikeSignsAndPolesStoredClean", false),
                    firstAidManikinsAndKitsRestocked = glObj.optBoolean("firstAidManikinsAndKitsRestocked", false),
                    perpetualTrophiesEngravedAndReady = glObj.optBoolean("perpetualTrophiesEngravedAndReady", false),
                    storageCustodianAdult = glObj.optString("storageCustodianAdult", "").trim(),
                    storageLocationNote = glObj.optString("storageLocationNote", "").trim()
                )
            } else com.chadgeist.frontierfieldhouse.model.DistrictEventGearAndTrophyLockerKt()

            val chObj = w10Obj.optJSONObject("troop377CourtOfHonor")
            val decodedCh = if (chObj != null) {
                com.chadgeist.frontierfieldhouse.model.Troop377CourtOfHonorPlanKt(
                    courtOfHonorDate = chObj.optString("courtOfHonorDate", "").trim(),
                    advancementReportAndCardsPurchased = chObj.optBoolean("advancementReportAndCardsPurchased", false),
                    youthEmceeAndFlagTeamRehearsed = chObj.optBoolean("youthEmceeAndFlagTeamRehearsed", false),
                    refreshmentsAndProgramPrinted = chObj.optBoolean("refreshmentsAndProgramPrinted", false),
                    rankAndAwardPresentationsCount = maxOf(0, chObj.optInt("rankAndAwardPresentationsCount", 0)),
                    eventChairAdult = chObj.optString("eventChairAdult", "Chad Geist").ifBlank { "Chad Geist" }
                )
            } else com.chadgeist.frontierfieldhouse.model.Troop377CourtOfHonorPlanKt()

            val hbObj = w10Obj.optJSONObject("troop377HealthBinder")
            val decodedHb = if (hbObj != null) {
                com.chadgeist.frontierfieldhouse.model.Troop377HealthFormBinderAuditKt(
                    activeYouthFormsCurrentCount = maxOf(0, hbObj.optInt("activeYouthFormsCurrentCount", 0)),
                    activeAdultFormsCurrentCount = maxOf(0, hbObj.optInt("activeAdultFormsCurrentCount", 0)),
                    formsExpiringWithin60DaysCount = maxOf(0, hbObj.optInt("formsExpiringWithin60DaysCount", 0)),
                    lockedPrivacyBinderVerified = hbObj.optBoolean("lockedPrivacyBinderVerified", false),
                    campoutFirstAidKitAndEpiCheck = hbObj.optBoolean("campoutFirstAidKitAndEpiCheck", false),
                    medicalRecordsCoordinatorAdult = hbObj.optString("medicalRecordsCoordinatorAdult", "").trim()
                )
            } else com.chadgeist.frontierfieldhouse.model.Troop377HealthFormBinderAuditKt()

            com.chadgeist.frontierfieldhouse.model.Wave10OperationsStateKt(
                unitAnnualCapstoneByUnit = w10UnitMap,
                commissionerAnnualCapstone = decodedCc,
                rtAnnualThemes = decodedThemes,
                rtAnnualCalendarPublishedToUnits = w10Obj.optBoolean("rtAnnualCalendarPublishedToUnits", false),
                districtEventGearLocker = decodedGl,
                troop377CourtOfHonor = decodedCh,
                troop377HealthBinder = decodedHb
            )
        } else defaultW10

        val defaultS2W1 = com.chadgeist.frontierfieldhouse.model.Season2Wave1OperationsStateKt()
        val s2w1Obj = root.optJSONObject("season2Wave1Operations")
        val decodedSeason2Wave1 = if (s2w1Obj != null) {
            val vpObj = s2w1Obj.optJSONObject("visitScratchpad")
            val validIds = setOf("pack-307", "pack-333", "pack-358", "troop-358", "pack-585", "troop-585")
            val decodedVp = if (vpObj != null) {
                val rawUid = vpObj.optString("activeUnitId", "pack-307").trim()
                com.chadgeist.frontierfieldhouse.model.LiveUnitVisitScratchpadKt(
                    activeUnitId = if (validIds.contains(rawUid)) rawUid else "pack-307",
                    visitDate = vpObj.optString("visitDate", "").trim(),
                    contactFormat = vpObj.optString("contactFormat", "In-Person Visit").ifBlank { "In-Person Visit" },
                    leadersPresentNote = vpObj.optString("leadersPresentNote", "").trim(),
                    quickStrengthsJot = vpObj.optString("quickStrengthsJot", "").trim(),
                    quickGoalsJot = vpObj.optString("quickGoalsJot", "").trim(),
                    nextFollowUpJot = vpObj.optString("nextFollowUpJot", "").trim(),
                    nextFollowUpDueDate = vpObj.optString("nextFollowUpDueDate", "").trim()
                )
            } else com.chadgeist.frontierfieldhouse.model.LiveUnitVisitScratchpadKt()

            val obsMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.UnitMeetingNightObservationKt>()
            defaultS2W1.meetingObservationsByUnit.forEach { (k, v) -> obsMap[k] = v }
            val obsObj = s2w1Obj.optJSONObject("meetingObservationsByUnit")
            if (obsObj != null) {
                validIds.forEach { uid ->
                    val oObj = obsObj.optJSONObject(uid)
                    if (oObj != null) {
                        obsMap[uid] = com.chadgeist.frontierfieldhouse.model.UnitMeetingNightObservationKt(
                            unitId = uid,
                            lastObservedDate = oObj.optString("lastObservedDate", "").trim(),
                            youthLedOpeningAndFlags = oObj.optBoolean("youthLedOpeningAndFlags", false),
                            denOrPatrolBreakoutActive = oObj.optBoolean("denOrPatrolBreakoutActive", false),
                            handsOnGameOrSkillChallenge = oObj.optBoolean("handsOnGameOrSkillChallenge", false),
                            pacingAndClosingMinuteOnTime = oObj.optBoolean("pacingAndClosingMinuteOnTime", false),
                            positiveHighlightNote = oObj.optString("positiveHighlightNote", "").trim()
                        )
                    }
                }
            }

            val histArr = s2w1Obj.optJSONArray("rtMonthlyAttendanceHistory")
            val decodedHist = if (histArr != null) {
                (0 until histArr.length()).mapNotNull { idx ->
                    val hObj = histArr.optJSONObject(idx) ?: return@mapNotNull null
                    val month = hObj.optString("monthIso", "").trim()
                    if (month.isBlank()) return@mapNotNull null
                    val codesArr = hObj.optJSONArray("presentUnitCodes")
                    val codes = if (codesArr != null) {
                        (0 until codesArr.length()).mapNotNull { i ->
                            codesArr.optString(i, "").trim().takeIf { it.isNotBlank() }
                        }.distinct()
                    } else emptyList()
                    com.chadgeist.frontierfieldhouse.model.RtMonthlyAttendanceSnapshotKt(
                        id = hObj.optString("id", "rtm-$month"),
                        monthIso = month,
                        presentUnitCodes = codes,
                        updatedAt = hObj.optString("updatedAt", "")
                    )
                }.sortedByDescending { it.monthIso }
            } else emptyList()

            val psObj = s2w1Obj.optJSONObject("troop377ParentInfoSheet")
            val decodedPs = if (psObj != null) {
                com.chadgeist.frontierfieldhouse.model.Troop377ParentInfoSheetPlanKt(
                    departureMeetTimeAndSpot = psObj.optString("departureMeetTimeAndSpot", "").trim(),
                    returnEstimateTimeAndSpot = psObj.optString("returnEstimateTimeAndSpot", "").trim(),
                    venueAddressAnd911Note = psObj.optString("venueAddressAnd911Note", "").trim(),
                    perScoutFeeDollars = maxOf(0.0, psObj.optDouble("perScoutFeeDollars", 0.0)),
                    feeDueDate = psObj.optString("feeDueDate", "").trim(),
                    emergencyAdultContactNote = psObj.optString("emergencyAdultContactNote", "").trim(),
                    gearHighlightNote = psObj.optString("gearHighlightNote", "").trim(),
                    ahmrAndPermissionReminderIncluded = psObj.optBoolean("ahmrAndPermissionReminderIncluded", true)
                )
            } else com.chadgeist.frontierfieldhouse.model.Troop377ParentInfoSheetPlanKt()

            com.chadgeist.frontierfieldhouse.model.Season2Wave1OperationsStateKt(
                visitScratchpad = decodedVp,
                meetingObservationsByUnit = obsMap,
                rtMonthlyAttendanceHistory = decodedHist,
                troop377ParentInfoSheet = decodedPs
            )
        } else defaultS2W1

        val defaultS2W2 = com.chadgeist.frontierfieldhouse.model.Season2Wave2OperationsStateKt()
        val s2w2Obj = root.optJSONObject("season2Wave2Operations")
        val decodedSeason2Wave2 = if (s2w2Obj != null) {
            val validIds = setOf("pack-307", "pack-333", "pack-358", "troop-358", "pack-585", "troop-585")
            val ufMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.UnitSeasonalCadenceForecastPlanKt>()
            defaultS2W2.unitSeasonalForecastByUnit.forEach { (k, v) -> ufMap[k] = v }
            val ufObj = s2w2Obj.optJSONObject("unitSeasonalForecastByUnit")
            if (ufObj != null) {
                validIds.forEach { uid ->
                    val uObj = ufObj.optJSONObject(uid)
                    if (uObj != null) {
                        ufMap[uid] = com.chadgeist.frontierfieldhouse.model.UnitSeasonalCadenceForecastPlanKt(
                            unitId = uid,
                            seasonalPriorityFocus = uObj.optString("seasonalPriorityFocus", "").trim(),
                            targetNextVisitMonth = uObj.optString("targetNextVisitMonth", "").trim(),
                            plannedAdditionalContacts90d = uObj.optInt("plannedAdditionalContacts90d", 0).coerceIn(0, 12),
                            feb2028CommonCycleAligned = uObj.optBoolean("feb2028CommonCycleAligned", false)
                        )
                    }
                }
            }

            val dmObj = s2w2Obj.optJSONObject("districtMomentumTargets")
            val decodedDm = if (dmObj != null) {
                com.chadgeist.frontierfieldhouse.model.FrontierDistrictMomentumTargetsKt(
                    springRecruitingPacksTargetCount = dmObj.optInt("springRecruitingPacksTargetCount", 0).coerceIn(0, 18),
                    summerCampTroopsTargetCount = dmObj.optInt("summerCampTroopsTargetCount", 0).coerceIn(0, 26),
                    targetRtTurnoutUnitsCount = dmObj.optInt("targetRtTurnoutUnitsCount", 0).coerceIn(0, 44),
                    seasonalDistrictFocusNote = dmObj.optString("seasonalDistrictFocusNote", "").trim()
                )
            } else com.chadgeist.frontierfieldhouse.model.FrontierDistrictMomentumTargetsKt()

            val ecObj = s2w2Obj.optJSONObject("districtEventCapacityForecast")
            val decodedEc = if (ecObj != null) {
                com.chadgeist.frontierfieldhouse.model.DistrictEventCapacityForecastPlanKt(
                    eventTitle = ecObj.optString("eventTitle", "").trim(),
                    priorYearYouthCount = maxOf(0, ecObj.optInt("priorYearYouthCount", 0)),
                    priorYearPatrolsOrDensCount = maxOf(0, ecObj.optInt("priorYearPatrolsOrDensCount", 0)),
                    expectedGrowthPct = ecObj.optInt("expectedGrowthPct", 0).coerceIn(-50, 100),
                    targetPatrolsPerStation = ecObj.optInt("targetPatrolsPerStation", 2).coerceIn(1, 10)
                )
            } else com.chadgeist.frontierfieldhouse.model.DistrictEventCapacityForecastPlanKt()

            val trObj = s2w2Obj.optJSONObject("troop377SeasonalRunway")
            val decodedTr = if (trObj != null) {
                com.chadgeist.frontierfieldhouse.model.Troop377SeasonalRunwayPlanKt(
                    activeYouthRosterCount = maxOf(0, trObj.optInt("activeYouthRosterCount", 0)),
                    projectedOutingTurnoutPct = trObj.optInt("projectedOutingTurnoutPct", 0).coerceIn(0, 100),
                    plannedCampoutsNext6Months = trObj.optInt("plannedCampoutsNext6Months", 0).coerceIn(0, 24),
                    estimatedSubsidyPerScoutPerCampoutDollars = maxOf(0.0, trObj.optDouble("estimatedSubsidyPerScoutPerCampoutDollars", 0.0)),
                    targetSummerCampReserveDollars = maxOf(0.0, trObj.optDouble("targetSummerCampReserveDollars", 0.0)),
                    currentEventReserveDollars = maxOf(0.0, trObj.optDouble("currentEventReserveDollars", 0.0)),
                    treasurerRunwayNote = trObj.optString("treasurerRunwayNote", "").trim()
                )
            } else com.chadgeist.frontierfieldhouse.model.Troop377SeasonalRunwayPlanKt()

            com.chadgeist.frontierfieldhouse.model.Season2Wave2OperationsStateKt(
                unitSeasonalForecastByUnit = ufMap,
                districtMomentumTargets = decodedDm,
                districtEventCapacityForecast = decodedEc,
                troop377SeasonalRunway = decodedTr
            )
        } else defaultS2W2

        val defaultS2W3 = com.chadgeist.frontierfieldhouse.model.Season2Wave3OperationsStateKt()
        val s2w3Obj = root.optJSONObject("season2Wave3Operations")
        val decodedSeason2Wave3 = if (s2w3Obj != null) {
            val validUnitIds = setOf("pack-307", "pack-333", "pack-358", "troop-358", "pack-585", "troop-585")
            val validPackIds = setOf("pack-307", "pack-333", "pack-358", "pack-585")

            val progMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.CubPackProgramAndCrossoverPlanKt>()
            defaultS2W3.unitProgramCoachingByUnit.forEach { (k, v) -> progMap[k] = v }
            val progObj = s2w3Obj.optJSONObject("unitProgramCoachingByUnit")
            if (progObj != null) {
                validUnitIds.forEach { uid ->
                    val uObj = progObj.optJSONObject(uid)
                    if (uObj != null) {
                        progMap[uid] = com.chadgeist.frontierfieldhouse.model.CubPackProgramAndCrossoverPlanKt(
                            unitId = uid,
                            activeDensOrPatrolsCount = uObj.optInt("activeDensOrPatrolsCount", 0).coerceIn(0, 20),
                            balooOrIolsTrainedAdultsCount = uObj.optInt("balooOrIolsTrainedAdultsCount", 0).coerceIn(0, 30),
                            pinewoodOrShakedownPlanned = uObj.optBoolean("pinewoodOrShakedownPlanned", false),
                            blueAndGoldOrCrossoverPlanned = uObj.optBoolean("blueAndGoldOrCrossoverPlanned", false),
                            summertimeOutdoorTrackReady = uObj.optBoolean("summertimeOutdoorTrackReady", false),
                            programCoachingHighlightNote = uObj.optString("programCoachingHighlightNote", "").trim()
                        )
                    }
                }
            }

            val aolMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.PackAolRetentionMatchPlanKt>()
            defaultS2W3.packAolRetentionByPack.forEach { (k, v) -> aolMap[k] = v }
            val aolObj = s2w3Obj.optJSONObject("packAolRetentionByPack")
            if (aolObj != null) {
                validPackIds.forEach { pid ->
                    val pObj = aolObj.optJSONObject(pid)
                    if (pObj != null) {
                        aolMap[pid] = com.chadgeist.frontierfieldhouse.model.PackAolRetentionMatchPlanKt(
                            unitId = pid,
                            graduatingAolCount = maxOf(0, pObj.optInt("graduatingAolCount", 0)),
                            committedToTroopCount = maxOf(0, pObj.optInt("committedToTroopCount", 0)),
                            undecidedFamiliesCount = maxOf(0, pObj.optInt("undecidedFamiliesCount", 0)),
                            troopCampoutOrMeetingVisited = pObj.optBoolean("troopCampoutOrMeetingVisited", false),
                            myScoutingTransferWalkthroughDone = pObj.optBoolean("myScoutingTransferWalkthroughDone", false),
                            targetTroopCodesNote = pObj.optString("targetTroopCodesNote", "").trim()
                        )
                    }
                }
            }

            val rcObj = s2w3Obj.optJSONObject("rtCubBreakoutClinic")
            val decodedRc = if (rcObj != null) {
                com.chadgeist.frontierfieldhouse.model.RtCubBreakoutClinicPlanKt(
                    featuredRankOrAdventureFocus = rcObj.optString("featuredRankOrAdventureFocus", "").trim(),
                    cubBreakoutFacilitatorAdult = rcObj.optString("cubBreakoutFacilitatorAdult", "").trim(),
                    handsOnPropOrCraftReady = rcObj.optBoolean("handsOnPropOrCraftReady", false),
                    balooAndDayCampDatesAnnounced = rcObj.optBoolean("balooAndDayCampDatesAnnounced", false),
                    aolTroopOpenHouseFlyerShared = rcObj.optBoolean("aolTroopOpenHouseFlyerShared", false),
                    takeHomeLeaderTipNote = rcObj.optString("takeHomeLeaderTipNote", "").trim()
                )
            } else com.chadgeist.frontierfieldhouse.model.RtCubBreakoutClinicPlanKt()

            val ceObj = s2w3Obj.optJSONObject("districtCubFamilyEvent")
            val decodedCe = if (ceObj != null) {
                com.chadgeist.frontierfieldhouse.model.DistrictCubFamilyEventPlanKt(
                    cubEventTitle = ceObj.optString("cubEventTitle", "").trim(),
                    eventDate = ceObj.optString("eventDate", "").trim(),
                    registeredCubPacksCount = ceObj.optInt("registeredCubPacksCount", 0).coerceIn(0, 18),
                    estimatedCubYouthCount = maxOf(0, ceObj.optInt("estimatedCubYouthCount", 0)),
                    balooOrRangeCertVerified = ceObj.optBoolean("balooOrRangeCertVerified", false),
                    scaleTrackOrGearTested = ceObj.optBoolean("scaleTrackOrGearTested", false),
                    familyWelcomeAndJoinTableReady = ceObj.optBoolean("familyWelcomeAndJoinTableReady", false)
                )
            } else com.chadgeist.frontierfieldhouse.model.DistrictCubFamilyEventPlanKt()

            val ohObj = s2w3Obj.optJSONObject("troop377AolOpenHouse")
            val decodedOh = if (ohObj != null) {
                com.chadgeist.frontierfieldhouse.model.Troop377AolOpenHousePlanKt(
                    openHouseDate = ohObj.optString("openHouseDate", "").trim(),
                    invitedPackCodesNote = ohObj.optString("invitedPackCodesNote", "").trim(),
                    expectedVisitingAolCount = maxOf(0, ohObj.optInt("expectedVisitingAolCount", 0)),
                    youthTroopGuidesAndSplAssigned = ohObj.optBoolean("youthTroopGuidesAndSplAssigned", false),
                    handsOnSkillStationReady = ohObj.optBoolean("handsOnSkillStationReady", false),
                    parentQaAndGearDisplayReady = ohObj.optBoolean("parentQaAndGearDisplayReady", false),
                    hostLeadAdult = ohObj.optString("hostLeadAdult", "Chad Geist").trim().ifBlank { "Chad Geist" }
                )
            } else com.chadgeist.frontierfieldhouse.model.Troop377AolOpenHousePlanKt()

            com.chadgeist.frontierfieldhouse.model.Season2Wave3OperationsStateKt(
                unitProgramCoachingByUnit = progMap,
                packAolRetentionByPack = aolMap,
                rtCubBreakoutClinic = decodedRc,
                districtCubFamilyEvent = decodedCe,
                troop377AolOpenHouse = decodedOh
            )
        } else defaultS2W3

        val defaultS2W4 = com.chadgeist.frontierfieldhouse.model.Season2Wave4OperationsStateKt()
        val s2w4Obj = root.optJSONObject("season2Wave4Operations")
        val decodedSeason2Wave4 = if (s2w4Obj != null) {
            val validUnitIds = setOf("pack-307", "pack-333", "pack-358", "troop-358", "pack-585", "troop-585")
            val validPresets = setOf("hmsr", "oley-rt", "blue-mtn-at", "custom-field")

            val outMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.UnitOutdoorCamporeeReadinessPlanKt>()
            defaultS2W4.unitOutdoorReadinessByUnit.forEach { (k, v) -> outMap[k] = v }
            val outObj = s2w4Obj.optJSONObject("unitOutdoorReadinessByUnit")
            if (outObj != null) {
                validUnitIds.forEach { uid ->
                    val uObj = outObj.optJSONObject(uid)
                    if (uObj != null) {
                        outMap[uid] = com.chadgeist.frontierfieldhouse.model.UnitOutdoorCamporeeReadinessPlanKt(
                            unitId = uid,
                            registeredForNextDistrictEvent = uObj.optBoolean("registeredForNextDistrictEvent", false),
                            sledsOrPatrolsEnteredCount = uObj.optInt("sledsOrPatrolsEnteredCount", 0).coerceIn(0, 20),
                            coldOrWetWeatherShakedownDone = uObj.optBoolean("coldOrWetWeatherShakedownDone", false),
                            twoDeepOutdoorAdultsConfirmed = uObj.optBoolean("twoDeepOutdoorAdultsConfirmed", false),
                            outdoorCoachingNote = uObj.optString("outdoorCoachingNote", "").trim()
                        )
                    }
                }
            }

            val ksiObj = s2w4Obj.optJSONObject("klondikeSledInspection")
            val decodedKsi = if (ksiObj != null) {
                val insp = maxOf(0, ksiObj.optInt("sledsInspectedCount", 0))
                val pass = ksiObj.optInt("sledsPassedFullGearCount", 0).coerceIn(0, insp)
                com.chadgeist.frontierfieldhouse.model.KlondikeSledInspectionPlanKt(
                    eventTitle = ksiObj.optString("eventTitle", "").trim(),
                    sledsInspectedCount = insp,
                    sledsPassedFullGearCount = pass,
                    tenEssentialsVerified = ksiObj.optBoolean("tenEssentialsVerified", false),
                    sledBrakeAndTowRopeSafe = ksiObj.optBoolean("sledBrakeAndTowRopeSafe", false),
                    patrolFirstAidAndBlanketVerified = ksiObj.optBoolean("patrolFirstAidAndBlanketVerified", false),
                    drySocksAndSpareGlovesVerified = ksiObj.optBoolean("drySocksAndSpareGlovesVerified", false),
                    chiefInspectorAdult = ksiObj.optString("chiefInspectorAdult", "").trim(),
                    inspectionHighlightsNote = ksiObj.optString("inspectionHighlightsNote", "").trim()
                )
            } else com.chadgeist.frontierfieldhouse.model.KlondikeSledInspectionPlanKt()

            val cwObj = s2w4Obj.optJSONObject("coldWeatherSafety")
            val decodedCw = if (cwObj != null) {
                com.chadgeist.frontierfieldhouse.model.ColdWeatherSafetyAndWarmingPlanKt(
                    hasWeatherReading = cwObj.optBoolean("hasWeatherReading", false),
                    ambientTempF = cwObj.optInt("ambientTempF", 32).coerceIn(-40, 110),
                    windMph = cwObj.optInt("windMph", 10).coerceIn(0, 80),
                    warmingStationsActiveCount = cwObj.optInt("warmingStationsActiveCount", 0).coerceIn(0, 20),
                    hotBrothHydrationReady = cwObj.optBoolean("hotBrothHydrationReady", false),
                    buddyCheckIntervalMinutes = cwObj.optInt("buddyCheckIntervalMinutes", 0).coerceIn(0, 120),
                    warmingStationLeadAdult = cwObj.optString("warmingStationLeadAdult", "").trim(),
                    coldWeatherAdvisoryNote = cwObj.optString("coldWeatherAdvisoryNote", "").trim()
                )
            } else com.chadgeist.frontierfieldhouse.model.ColdWeatherSafetyAndWarmingPlanKt()

            val radObj = s2w4Obj.optJSONObject("offlineRadioRelay")
            val decodedRad = if (radObj != null) {
                val rawPreset = radObj.optString("venuePresetId", "hmsr").trim()
                com.chadgeist.frontierfieldhouse.model.OfflineRadioAndDeadZoneRelayPlanKt(
                    venuePresetId = if (validPresets.contains(rawPreset)) rawPreset else "hmsr",
                    primaryCommandChannelNote = radObj.optString("primaryCommandChannelNote", "").trim(),
                    medicalSafetyChannelNote = radObj.optString("medicalSafetyChannelNote", "").trim(),
                    parkingGateChannelNote = radObj.optString("parkingGateChannelNote", "").trim(),
                    knownCellDeadZonesNote = radObj.optString("knownCellDeadZonesNote", "").trim(),
                    scheduledRadioCheckTimesNote = radObj.optString("scheduledRadioCheckTimesNote", "").trim(),
                    netControlAdult = radObj.optString("netControlAdult", "").trim()
                )
            } else com.chadgeist.frontierfieldhouse.model.OfflineRadioAndDeadZoneRelayPlanKt()

            val rtpObj = s2w4Obj.optJSONObject("rtOutdoorPromoTracker")
            val decodedRtp = if (rtpObj != null) {
                com.chadgeist.frontierfieldhouse.model.RtOutdoorPromoAndCamporeePlanKt(
                    featuredOutdoorEventTitle = rtpObj.optString("featuredOutdoorEventTitle", "").trim(),
                    earlyBirdCutoffDate = rtpObj.optString("earlyBirdCutoffDate", "").trim(),
                    registeredFrontierPacksCount = rtpObj.optInt("registeredFrontierPacksCount", 0).coerceIn(0, 18),
                    registeredFrontierTroopsCount = rtpObj.optInt("registeredFrontierTroopsCount", 0).coerceIn(0, 26),
                    promoDisplayAndLeaderGuideAtRt = rtpObj.optBoolean("promoDisplayAndLeaderGuideAtRt", false),
                    outdoorPromoLeadAdult = rtpObj.optString("outdoorPromoLeadAdult", "").trim()
                )
            } else com.chadgeist.frontierfieldhouse.model.RtOutdoorPromoAndCamporeePlanKt()

            val cdObj = s2w4Obj.optJSONObject("troop377CampsiteDuty")
            val decodedCd = if (cdObj != null) {
                com.chadgeist.frontierfieldhouse.model.Troop377CampsiteAndDutyPlanKt(
                    campsiteOrCabinName = cdObj.optString("campsiteOrCabinName", "").trim(),
                    activePatrolsCount = cdObj.optInt("activePatrolsCount", 0).coerceIn(0, 15),
                    youthTentsCount = cdObj.optInt("youthTentsCount", 0).coerceIn(0, 50),
                    adultSoloTentsCount = cdObj.optInt("adultSoloTentsCount", 0).coerceIn(0, 30),
                    waterAndWoodPatrolNote = cdObj.optString("waterAndWoodPatrolNote", "").trim(),
                    cookAndCleanKpPatrolNote = cdObj.optString("cookAndCleanKpPatrolNote", "").trim(),
                    bearBagAndSumpVerified = cdObj.optBoolean("bearBagAndSumpVerified", false),
                    separateAdultYouthTentingVerified = cdObj.optBoolean("separateAdultYouthTentingVerified", false),
                    twoYearAgeGapYouthTentingVerified = cdObj.optBoolean("twoYearAgeGapYouthTentingVerified", false),
                    campsiteLeadAdult = cdObj.optString("campsiteLeadAdult", "Chad Geist").trim().ifBlank { "Chad Geist" }
                )
            } else com.chadgeist.frontierfieldhouse.model.Troop377CampsiteAndDutyPlanKt()

            com.chadgeist.frontierfieldhouse.model.Season2Wave4OperationsStateKt(
                unitOutdoorReadinessByUnit = outMap,
                klondikeSledInspection = decodedKsi,
                coldWeatherSafety = decodedCw,
                offlineRadioRelay = decodedRad,
                rtOutdoorPromoTracker = decodedRtp,
                troop377CampsiteDuty = decodedCd
            )
        } else defaultS2W4

        val defaultS2W5 = com.chadgeist.frontierfieldhouse.model.Season2Wave5OperationsStateKt()
        val s2w5Obj = root.optJSONObject("season2Wave5Operations")
        val decodedSeason2Wave5 = if (s2w5Obj != null) {
            val validModes = setOf("auto", "unit-visit", "oley-rt", "district-field", "troop-377")
            val validUnits = setOf("pack-307", "pack-333", "pack-358", "troop-358", "pack-585", "troop-585")
            val rawMode = s2w5Obj.optString("activeMissionMode", "auto").trim()
            val rawFocusUnit = s2w5Obj.optString("coachingFocusUnitId", "pack-307").trim()

            val disArr = s2w5Obj.optJSONArray("dismissedAutoPriorityIds")
            val disList = if (disArr != null) {
                (0 until disArr.length()).map { disArr.optString(it).trim() }.filter { it.isNotBlank() }.distinct().takeLast(200)
            } else emptyList()

            val pinArr = s2w5Obj.optJSONArray("pinnedPriorities")
            val pinList = if (pinArr != null) {
                (0 until pinArr.length()).mapNotNull { idx ->
                    val po = pinArr.optJSONObject(idx) ?: return@mapNotNull null
                    val ttl = po.optString("title", "").trim()
                    if (ttl.isEmpty()) return@mapNotNull null
                    val rawScope = po.optString("roleScope", "units").trim()
                    com.chadgeist.frontierfieldhouse.model.PinnedMissionPriorityItemKt(
                        id = po.optString("id", "pin-$idx"),
                        title = ttl,
                        roleScope = if (rawScope == "roundtable" || rawScope == "troop377") rawScope else "units",
                        dueDate = po.optString("dueDate", "").trim(),
                        completed = po.optBoolean("completed", false),
                        updatedAt = po.optString("updatedAt", "")
                    )
                }
            } else emptyList()

            com.chadgeist.frontierfieldhouse.model.Season2Wave5OperationsStateKt(
                activeMissionMode = if (validModes.contains(rawMode)) rawMode else "auto",
                commandCenterExpanded = false,
                pinnedPriorities = pinList,
                dismissedAutoPriorityIds = disList,
                coachingFocusUnitId = if (validUnits.contains(rawFocusUnit)) rawFocusUnit else "pack-307"
            )
        } else defaultS2W5

        val defaultS2W6 = com.chadgeist.frontierfieldhouse.model.Season2Wave6OperationsStateKt()
        val s2w6Obj = root.optJSONObject("season2Wave6Operations")
        val decodedSeason2Wave6 = if (s2w6Obj != null) {
            val cvMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.UnitCharterAndVisibilityPlanKt>()
            defaultS2W6.charterAndVisibilityByUnit.forEach { (k, v) -> cvMap[k] = v }
            val cvObj = s2w6Obj.optJSONObject("charterAndVisibilityByUnit")
            if (cvObj != null) {
                listOf("pack-307", "pack-333", "pack-358", "troop-358", "pack-585", "troop-585").forEach { uid ->
                    val pObj = cvObj.optJSONObject(uid)
                    if (pObj != null) {
                        cvMap[uid] = com.chadgeist.frontierfieldhouse.model.UnitCharterAndVisibilityPlanKt(
                            unitId = uid,
                            institutionalHeadName = pObj.optString("institutionalHeadName", "").trim(),
                            corContactVerified = pObj.optBoolean("corContactVerified", false),
                            charterAgreementSignedDate = pObj.optString("charterAgreementSignedDate", "").trim(),
                            executiveVisitCompleted = pObj.optBoolean("executiveVisitCompleted", false),
                            primaryKeyholderAdult = pObj.optString("primaryKeyholderAdult", "").trim(),
                            backupKeyholderAdult = pObj.optString("backupKeyholderAdult", "").trim(),
                            postMeetingRoomResetStandard = pObj.optBoolean("postMeetingRoomResetStandard", false),
                            annualFacilityWalkthroughDone = pObj.optBoolean("annualFacilityWalkthroughDone", false),
                            beAScoutPinCoordinatesVerified = pObj.optBoolean("beAScoutPinCoordinatesVerified", false),
                            leadResponseOwnerAdult = pObj.optString("leadResponseOwnerAdult", "").trim(),
                            googleMapsAndBulletinListed = pObj.optBoolean("googleMapsAndBulletinListed", false),
                            localSocialVisibilityActive = pObj.optBoolean("localSocialVisibilityActive", false)
                        )
                    }
                }
            }
            val chArr = s2w6Obj.optJSONArray("districtFlyerChannels")
            val chList = if (chArr != null && chArr.length() > 0) {
                (0 until chArr.length()).mapNotNull { idx ->
                    val co = chArr.optJSONObject(idx) ?: return@mapNotNull null
                    com.chadgeist.frontierfieldhouse.model.DistrictFlyerChannelItemKt(
                        id = co.optString("id", "fc-$idx"),
                        schoolOrCommunityName = co.optString("schoolOrCommunityName", "Frontier Channel ${idx + 1}").trim(),
                        eflyerApproved = co.optBoolean("eflyerApproved", false),
                        flyersDistributed = co.optBoolean("flyersDistributed", false),
                        civicBoardPosted = co.optBoolean("civicBoardPosted", false),
                        leadVolunteer = co.optString("leadVolunteer", "").trim(),
                        updatedAt = co.optString("updatedAt", "")
                    )
                }
            } else defaultS2W6.districtFlyerChannels

            val ssObj = s2w6Obj.optJSONObject("troop377ScoutSundayPlan")
            val decodedSs = if (ssObj != null) {
                com.chadgeist.frontierfieldhouse.model.Troop377ScoutSundayAndCharterPlanKt(
                    eventMode = if (ssObj.optString("eventMode") == "Chartered Org Appreciation Dinner") {
                        "Chartered Org Appreciation Dinner"
                    } else "Scout Sunday / Sabbath",
                    eventDate = ssObj.optString("eventDate", "").trim(),
                    youthColorGuardAndGreetersCount = maxOf(0, ssObj.optInt("youthColorGuardAndGreetersCount", 0)),
                    youthImpactReportReady = ssObj.optBoolean("youthImpactReportReady", false),
                    pastorOrIhRecognitionReady = ssObj.optBoolean("pastorOrIhRecognitionReady", false),
                    coordinatorAdult = ssObj.optString("coordinatorAdult", "Chad Geist").ifBlank { "Chad Geist" },
                    programNotes = ssObj.optString("programNotes", "").trim()
                )
            } else defaultS2W6.troop377ScoutSundayPlan

            com.chadgeist.frontierfieldhouse.model.Season2Wave6OperationsStateKt(
                charterAndVisibilityByUnit = cvMap,
                districtFlyerChannels = chList,
                troop377ScoutSundayPlan = decodedSs
            )
        } else defaultS2W6

        val defaultS2W7 = com.chadgeist.frontierfieldhouse.model.Season2Wave7OperationsStateKt()
        val s2w7Obj = root.optJSONObject("season2Wave7Operations")
        val decodedSeason2Wave7 = if (s2w7Obj != null) {
            val scMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.UnitSummerAndDayCampPlanKt>()
            defaultS2W7.unitSummerCampByUnit.forEach { (k, v) -> scMap[k] = v }
            val scObj = s2w7Obj.optJSONObject("unitSummerCampByUnit")
            if (scObj != null) {
                listOf("pack-307", "pack-333", "pack-358", "troop-358", "pack-585", "troop-585").forEach { uid ->
                    val po = scObj.optJSONObject(uid)
                    if (po != null) {
                        scMap[uid] = com.chadgeist.frontierfieldhouse.model.UnitSummerAndDayCampPlanKt(
                            unitId = uid,
                            campDestination = po.optString("campDestination", "").trim(),
                            campWeekDates = po.optString("campWeekDates", "").trim(),
                            estimatedYouthCount = maxOf(0, po.optInt("estimatedYouthCount", 0)),
                            depositSubmitted = po.optBoolean("depositSubmitted", false),
                            campLeaderAdult = po.optString("campLeaderAdult", "").trim(),
                            campershipsReviewed = po.optBoolean("campershipsReviewed", false)
                        )
                    }
                }
            }
            val dcMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.HmsrDailyLeaderCheckInItemKt>()
            defaultS2W7.hmsrDailyCheckIns.forEach { (k, v) -> dcMap[k] = v }
            val dcObj = s2w7Obj.optJSONObject("hmsrDailyCheckIns")
            if (dcObj != null) {
                listOf("sun", "mon", "tue", "wed", "thu", "fri", "sat").forEach { dk ->
                    val io = dcObj.optJSONObject(dk)
                    if (io != null) {
                        dcMap[dk] = com.chadgeist.frontierfieldhouse.model.HmsrDailyLeaderCheckInItemKt(
                            dayKey = dk,
                            checkedIn = io.optBoolean("checkedIn", false),
                            highlightOrActionNote = io.optString("highlightOrActionNote", "").trim()
                        )
                    }
                }
            }
            val shArr = s2w7Obj.optJSONArray("hmsrAdultRotationShifts")
            val shList = if (shArr != null) {
                (0 until shArr.length()).mapNotNull { idx ->
                    val so = shArr.optJSONObject(idx) ?: return@mapNotNull null
                    val nm = so.optString("adultName", "").trim()
                    if (nm.isEmpty()) return@mapNotNull null
                    val cdArr = so.optJSONArray("coveredDays")
                    val days = if (cdArr != null) {
                        (0 until cdArr.length()).map { cdArr.optString(it).trim() }.filter { it.isNotBlank() }.distinct()
                    } else emptyList()
                    com.chadgeist.frontierfieldhouse.model.HmsrPartialWeekAdultShiftKt(
                        id = so.optString("id", "hmsr-rot-$idx"),
                        adultName = nm,
                        isRegistered21PlusYpt = so.optBoolean("isRegistered21PlusYpt", true),
                        isFemale21Plus = so.optBoolean("isFemale21Plus", false),
                        coveredDays = days,
                        updatedAt = so.optString("updatedAt", "")
                    )
                }
            } else emptyList()

            val mo = s2w7Obj.optJSONObject("hmsrMedicalAndHeatAudit")
            val decodedMed = if (mo != null) {
                com.chadgeist.frontierfieldhouse.model.HmsrMedicalAndHeatSafetyAuditKt(
                    femaleYouthOvernightAttending = mo.optBoolean("femaleYouthOvernightAttending", false),
                    sundayMedicalRecheckCount = maxOf(0, mo.optInt("sundayMedicalRecheckCount", 0)),
                    doubleLockedMedBoxVerified = mo.optBoolean("doubleLockedMedBoxVerified", false),
                    dailyHydrationAndHeatIndexChecked = mo.optBoolean("dailyHydrationAndHeatIndexChecked", false),
                    buddyBoardAndSiteFirstAidVerified = mo.optBoolean("buddyBoardAndSiteFirstAidVerified", false),
                    trailblazerFirstYearCount = maxOf(0, mo.optInt("trailblazerFirstYearCount", 0)),
                    trailblazerMentorAdult = mo.optString("trailblazerMentorAdult", "").trim(),
                    olderHighAdventureCount = maxOf(0, mo.optInt("olderHighAdventureCount", 0)),
                    highAdventureMentorAdult = mo.optString("highAdventureMentorAdult", "").trim(),
                    afternoonPatrolProjectNote = mo.optString("afternoonPatrolProjectNote", "").trim()
                )
            } else defaultS2W7.hmsrMedicalAndHeatAudit

            com.chadgeist.frontierfieldhouse.model.Season2Wave7OperationsStateKt(
                unitSummerCampByUnit = scMap,
                hmsrDailyCheckIns = dcMap,
                hmsrAdultRotationShifts = shList,
                hmsrMedicalAndHeatAudit = decodedMed
            )
        } else defaultS2W7

        val defaultS2W8 = com.chadgeist.frontierfieldhouse.model.Season2Wave8OperationsStateKt()
        val s2w8Obj = root.optJSONObject("season2Wave8Operations")
        val decodedSeason2Wave8 = if (s2w8Obj != null) {
            val pcArr = s2w8Obj.optJSONArray("peerUcAssignedUnitCodes")
            val pcList = if (pcArr != null) {
                (0 until pcArr.length()).map { pcArr.optString(it).trim().uppercase() }.filter { it.isNotBlank() }.distinct()
            } else emptyList()

            val degObj = s2w8Obj.optJSONObject("commissionerDegreePlan")
            val decodedDeg = if (degObj != null) {
                com.chadgeist.frontierfieldhouse.model.CommissionerDegreeProgressPlanKt(
                    serviceStartDate = degObj.optString("serviceStartDate", "").trim(),
                    mastersTrackCompleted = degObj.optBoolean("mastersTrackCompleted", false),
                    doctorateProjectOrThesisTopic = degObj.optString("doctorateProjectOrThesisTopic", "").trim(),
                    doctorateAdvisorAdult = degObj.optString("doctorateAdvisorAdult", "Andy Rimby").ifBlank { "Andy Rimby" },
                    knotsAwardedCount = maxOf(0, degObj.optInt("knotsAwardedCount", 0))
                )
            } else defaultS2W8.commissionerDegreePlan

            val nomObj = s2w8Obj.optJSONObject("districtMeritNomination")
            val decodedNom = if (nomObj != null) {
                com.chadgeist.frontierfieldhouse.model.DistrictAwardOfMeritWorksheetKt(
                    nomineeAdultName = nomObj.optString("nomineeAdultName", "").trim(),
                    nomineeRoleAndUnitCode = nomObj.optString("nomineeRoleAndUnitCode", "").trim(),
                    scoutingTenureYears = maxOf(0, nomObj.optInt("scoutingTenureYears", 0)),
                    noteworthyDistrictServiceNote = nomObj.optString("noteworthyDistrictServiceNote", "").trim(),
                    communityServiceNote = nomObj.optString("communityServiceNote", "").trim(),
                    secondingEndorsementsReady = nomObj.optBoolean("secondingEndorsementsReady", false)
                )
            } else defaultS2W8.districtMeritNomination

            val trArr = s2w8Obj.optJSONArray("troop377AdultRecognitionRoster")
            val trList = if (trArr != null && trArr.length() > 0) {
                (0 until trArr.length()).mapNotNull { idx ->
                    val ro = trArr.optJSONObject(idx) ?: return@mapNotNull null
                    val nm = ro.optString("adultName", "").trim()
                    if (nm.isEmpty()) return@mapNotNull null
                    com.chadgeist.frontierfieldhouse.model.Troop377AdultTrainingRecordKt(
                        id = ro.optString("id", "t377-ldr-$idx"),
                        adultName = nm,
                        roleLabel = ro.optString("roleLabel", "Troop 377F Adult Leader").ifBlank { "Troop 377F Adult Leader" },
                        safeguardingCurrent = ro.optBoolean("safeguardingCurrent", false),
                        positionSpecificTrained = ro.optBoolean("positionSpecificTrained", false),
                        iolsOutdoorTrained = ro.optBoolean("iolsOutdoorTrained", false),
                        woodBadgeOrKnotEligible = ro.optBoolean("woodBadgeOrKnotEligible", false),
                        updatedAt = ro.optString("updatedAt", "")
                    )
                }
            } else defaultS2W8.troop377AdultRecognitionRoster

            com.chadgeist.frontierfieldhouse.model.Season2Wave8OperationsStateKt(
                peerUcAssignedUnitCodes = pcList,
                peerHandoffSelectedUnitId = s2w8Obj.optString("peerHandoffSelectedUnitId", "pack-307").ifBlank { "pack-307" },
                peerCoVisitCommissionerName = s2w8Obj.optString("peerCoVisitCommissionerName", "").trim(),
                commissionerDegreePlan = decodedDeg,
                districtMeritNomination = decodedNom,
                troop377AdultRecognitionRoster = trList
            )
        } else defaultS2W8

        val defaultS2W9 = com.chadgeist.frontierfieldhouse.model.Season2Wave9OperationsStateKt()
        val s2w9Obj = root.optJSONObject("season2Wave9Operations")
        val decodedSeason2Wave9 = if (s2w9Obj != null) {
            val histArr = s2w9Obj.optJSONArray("recentEditHistory")
            val histList = if (histArr != null) {
                (0 until histArr.length()).mapNotNull { idx ->
                    val ho = histArr.optJSONObject(idx) ?: return@mapNotNull null
                    val lbl = ho.optString("summaryLabel", "").trim()
                    if (lbl.isEmpty()) return@mapNotNull null
                    com.chadgeist.frontierfieldhouse.model.RecentFieldEditLogEntryKt(
                        id = ho.optString("id", "edit-$idx"),
                        timestampIso = ho.optString("timestampIso", ""),
                        summaryLabel = lbl
                    )
                }.take(5)
            } else emptyList()

            val rawMode = s2w9Obj.optString("qrRelayPacketMode", "rt-rollcall")
            val rawScope = s2w9Obj.optString("selectedRoleExportScope", "units")
            com.chadgeist.frontierfieldhouse.model.Season2Wave9OperationsStateKt(
                qrRelayPacketMode = if (rawMode == "klondike-scores" || rawMode == "six-unit-matrix") rawMode else "rt-rollcall",
                lastSelfHealIso = s2w9Obj.optString("lastSelfHealIso", ""),
                lastFirewallAuditIso = s2w9Obj.optString("lastFirewallAuditIso", ""),
                recentEditHistory = histList,
                selectedRoleExportScope = if (rawScope == "roundtable" || rawScope == "troop377") rawScope else "units"
            )
        } else defaultS2W9

        val defaultS2W10 = com.chadgeist.frontierfieldhouse.model.Season2Wave10OperationsStateKt()
        val s2w10Obj = root.optJSONObject("season2Wave10Operations")
        val decodedSeason2Wave10 = if (s2w10Obj != null) {
            val archArr = s2w10Obj.optJSONArray("archivedSeasons")
            val archList = if (archArr != null) {
                (0 until archArr.length()).mapNotNull { idx ->
                    val ao = archArr.optJSONObject(idx) ?: return@mapNotNull null
                    val lbl = ao.optString("seasonLabel", "").trim()
                    if (lbl.isEmpty()) return@mapNotNull null
                    val cObj = ao.optJSONObject("unitContactsByUnit")
                    val cMap = LinkedHashMap<String, Int>()
                    if (cObj != null) {
                        val ks = cObj.keys()
                        while (ks.hasNext()) {
                            val k = ks.next()
                            cMap[k] = maxOf(0, cObj.optInt(k, 0))
                        }
                    }
                    val mObj = ao.optJSONObject("unitEndMetricsByUnit")
                    val mMap = LinkedHashMap<String, String>()
                    if (mObj != null) {
                        val ks = mObj.keys()
                        while (ks.hasNext()) {
                            val k = ks.next()
                            mMap[k] = mObj.optString(k, "")
                        }
                    }
                    com.chadgeist.frontierfieldhouse.model.ArchivedScoutingSeasonRecordKt(
                        id = ao.optString("id", "season-$idx"),
                        seasonLabel = lbl,
                        archivedDateIso = ao.optString("archivedDateIso", ""),
                        unitContactsByUnit = cMap,
                        totalPortfolioContacts = maxOf(0, ao.optInt("totalPortfolioContacts", 0)),
                        unitsAtFivePlusCount = ao.optInt("unitsAtFivePlusCount", 0).coerceIn(0, 6),
                        unitEndMetricsByUnit = mMap,
                        rtMonthsLoggedCount = maxOf(0, ao.optInt("rtMonthsLoggedCount", 0)),
                        rtPeakUnitsPresentCount = ao.optInt("rtPeakUnitsPresentCount", 0).coerceIn(0, 44),
                        rtAverageUnitsPresentCount = ao.optInt("rtAverageUnitsPresentCount", 0).coerceIn(0, 44),
                        troop377OutingsCount = maxOf(0, ao.optInt("troop377OutingsCount", 0)),
                        troop377HmsrYouthCount = maxOf(0, ao.optInt("troop377HmsrYouthCount", 0)),
                        troop377ServiceHoursTotal = maxOf(0.0, ao.optDouble("troop377ServiceHoursTotal", 0.0)),
                        seasonHighlightsNote = ao.optString("seasonHighlightsNote", ""),
                        updatedAt = ao.optString("updatedAt", "")
                    )
                }
            } else emptyList()

            val validLenses = setOf("auto", "fall-recruiting", "winter-klondike-renewal", "spring-crossover", "summer-hmsr")
            val rawLens = s2w10Obj.optString("seasonalLensMode", "auto")
            com.chadgeist.frontierfieldhouse.model.Season2Wave10OperationsStateKt(
                seasonalLensMode = if (validLenses.contains(rawLens)) rawLens else "auto",
                activeSeasonLabel = s2w10Obj.optString("activeSeasonLabel", "2026-2027 Scouting Year").ifBlank { "2026-2027 Scouting Year" },
                archivedSeasons = archList,
                selectedComparisonArchiveId = s2w10Obj.optString("selectedComparisonArchiveId", ""),
                resetAnnualCheckboxesOnRollForward = s2w10Obj.optBoolean("resetAnnualCheckboxesOnRollForward", true)
            )
        } else defaultS2W10

        val defaultS2W11 = com.chadgeist.frontierfieldhouse.model.Season2Wave11OperationsStateKt()
        val s2w11Obj = root.optJSONObject("season2Wave11Operations")
        val decodedSeason2Wave11 = if (s2w11Obj != null) {
            val tObj = s2w11Obj.optJSONObject("troopPatrolCoachingByTroop")
            val tMap = defaultS2W11.troopPatrolCoachingByTroop.toMutableMap()
            if (tObj != null) {
                listOf("troop-358", "troop-585", "troop-377").forEach { tid ->
                    val po = tObj.optJSONObject(tid)
                    if (po != null) {
                        tMap[tid] = com.chadgeist.frontierfieldhouse.model.TroopPatrolMethodCoachingPlanKt(
                            unitId = tid,
                            plcYouthLedScore = po.optInt("plcYouthLedScore", 0).coerceIn(0, 5),
                            monthlyPlcHeldWithWrittenAgenda = po.optBoolean("monthlyPlcHeldWithWrittenAgenda", false),
                            annualYouthPlanningConferenceLedBySpl = po.optBoolean("annualYouthPlanningConferenceLedBySpl", false),
                            nextYouthElectionDate = po.optString("nextYouthElectionDate", ""),
                            ilstDeliveredWithin45Days = po.optBoolean("ilstDeliveredWithin45Days", false),
                            trainedYouthLeadersCount = maxOf(0, po.optInt("trainedYouthLeadersCount", 0)),
                            activePatrolsCount = maxOf(0, po.optInt("activePatrolsCount", 0)),
                            patrolsWithFlagsAndYellsCount = maxOf(0, po.optInt("patrolsWithFlagsAndYellsCount", 0)),
                            patrolMenuAndCampcraftAutonomyVerified = po.optBoolean("patrolMenuAndCampcraftAutonomyVerified", false),
                            coachingObservationNote = po.optString("coachingObservationNote", "")
                        )
                    }
                }
            }
            val asmArr = s2w11Obj.optJSONArray("troop377AsmCoachingMatrix")
            val asmList = if (asmArr != null && asmArr.length() > 0) {
                (0 until asmArr.length()).mapNotNull { idx ->
                    val ao = asmArr.optJSONObject(idx) ?: return@mapNotNull null
                    val name = ao.optString("adultName", "").trim()
                    if (name.isEmpty()) return@mapNotNull null
                    com.chadgeist.frontierfieldhouse.model.Troop377AsmCoachingAssignmentKt(
                        id = ao.optString("id", "asm-coach-$idx"),
                        adultName = name,
                        mentoredYouthPorOrPatrolArea = ao.optString("mentoredYouthPorOrPatrolArea", ""),
                        nextScoutmasterMinuteDate = ao.optString("nextScoutmasterMinuteDate", ""),
                        minuteThemeNote = ao.optString("minuteThemeNote", ""),
                        updatedAt = ao.optString("updatedAt", "")
                    )
                }.ifEmpty { defaultS2W11.troop377AsmCoachingMatrix }
            } else defaultS2W11.troop377AsmCoachingMatrix
            val clObj = s2w11Obj.optJSONObject("rtScoutsBsaPlcClinic")
            val clinic = if (clObj != null) {
                com.chadgeist.frontierfieldhouse.model.RtScoutsBsaPlcClinicPlanKt(
                    clinicFocusTopic = clObj.optString("clinicFocusTopic", ""),
                    facilitatorAdult = clObj.optString("facilitatorAdult", ""),
                    plcAgendaTemplateHandoutReady = clObj.optBoolean("plcAgendaTemplateHandoutReady", false),
                    ilstQuickStartGuideReady = clObj.optBoolean("ilstQuickStartGuideReady", false),
                    olderScoutHighAdventureRetentionHookReady = clObj.optBoolean("olderScoutHighAdventureRetentionHookReady", false),
                    clinicTakeawayNote = clObj.optString("clinicTakeawayNote", "")
                )
            } else defaultS2W11.rtScoutsBsaPlcClinic
            com.chadgeist.frontierfieldhouse.model.Season2Wave11OperationsStateKt(
                troopPatrolCoachingByTroop = tMap,
                troop377AsmCoachingMatrix = asmList,
                rtScoutsBsaPlcClinic = clinic
            )
        } else defaultS2W11

        val defaultS2W12 = com.chadgeist.frontierfieldhouse.model.Season2Wave12OperationsStateKt()
        val s2w12Obj = root.optJSONObject("season2Wave12Operations")
        val decodedSeason2Wave12 = if (s2w12Obj != null) {
            val pObj = s2w12Obj.optJSONObject("packDenActivationByPack")
            val pMap = defaultS2W12.packDenActivationByPack.toMutableMap()
            if (pObj != null) {
                listOf("pack-307", "pack-333", "pack-358", "pack-585").forEach { pid ->
                    val po = pObj.optJSONObject(pid)
                    if (po != null) {
                        pMap[pid] = com.chadgeist.frontierfieldhouse.model.PackDenOnboardingAndActivationPlanKt(
                            unitId = pid,
                            newDenLeadersOnboardingCount = maxOf(0, po.optInt("newDenLeadersOnboardingCount", 0)),
                            safeguardingAndDenLeaderTraining30dDone = po.optBoolean("safeguardingAndDenLeaderTraining30dDone", false),
                            denLeaderResourcesAndFirstTwoMeetingsReady = po.optBoolean("denLeaderResourcesAndFirstTwoMeetingsReady", false),
                            lionFamiliesCount = maxOf(0, po.optInt("lionFamiliesCount", 0)),
                            tigerFamiliesCount = maxOf(0, po.optInt("tigerFamiliesCount", 0)),
                            sharedAdventureHostRotationPublished = po.optBoolean("sharedAdventureHostRotationPublished", false),
                            pinewoodWeighInMicroLead = po.optString("pinewoodWeighInMicroLead", ""),
                            snackCoordinatorMicroLead = po.optString("snackCoordinatorMicroLead", ""),
                            blueAndGoldDecorMicroLead = po.optString("blueAndGoldDecorMicroLead", ""),
                            campfireSongMicroLead = po.optString("campfireSongMicroLead", ""),
                            denChiefsRequestedCount = maxOf(0, po.optInt("denChiefsRequestedCount", 0)),
                            denChiefsTrainedAndPairedCount = maxOf(0, po.optInt("denChiefsTrainedAndPairedCount", 0)),
                            partnerTroopCode = po.optString("partnerTroopCode", "")
                        )
                    }
                }
            }
            val hObj = s2w12Obj.optJSONObject("rtNewCubLeaderHuddle")
            val hud = if (hObj != null) {
                com.chadgeist.frontierfieldhouse.model.RtNewCubLeaderHuddlePlanKt(
                    huddleHostAdult = hObj.optString("huddleHostAdult", ""),
                    firstTimeCubLeadersWelcomedCount = maxOf(0, hObj.optInt("firstTimeCubLeadersWelcomedCount", 0)),
                    bobcatAndAdventureLoopDemoReady = hObj.optBoolean("bobcatAndAdventureLoopDemoReady", false),
                    twoDeepAndLionTigerPartnerBriefed = hObj.optBoolean("twoDeepAndLionTigerPartnerBriefed", false),
                    buddyCommissionerPaired = hObj.optBoolean("buddyCommissionerPaired", false),
                    welcomeScriptCustomNote = hObj.optString("welcomeScriptCustomNote", "")
                )
            } else defaultS2W12.rtNewCubLeaderHuddle
            com.chadgeist.frontierfieldhouse.model.Season2Wave12OperationsStateKt(
                packDenActivationByPack = pMap,
                rtNewCubLeaderHuddle = hud
            )
        } else defaultS2W12

        val defaultS2W13 = com.chadgeist.frontierfieldhouse.model.Season2Wave13OperationsStateKt()
        val s2w13Obj = root.optJSONObject("season2Wave13Operations")
        val decodedSeason2Wave13 = if (s2w13Obj != null) {
            val compArr = s2w13Obj.optJSONArray("completedLessonKeys")
            val compList = if (compArr != null) {
                (0 until compArr.length()).mapNotNull { compArr.optString(it, "").takeIf { s -> s.isNotBlank() } }.distinct()
            } else emptyList()
            val ftArr = s2w13Obj.optJSONArray("firstTimeUnitCodes")
            val ftList = if (ftArr != null) {
                (0 until ftArr.length()).mapNotNull { ftArr.optString(it, "").takeIf { s -> s.isNotBlank() } }.distinct()
            } else emptyList()
            val validTracks = setOf("Cub", "Scouts BSA", "Committee/COR", "Outdoor")
            val rawTr = s2w13Obj.optString("selectedLessonTrack", "Cub")
            com.chadgeist.frontierfieldhouse.model.Season2Wave13OperationsStateKt(
                selectedLessonMonthKey = s2w13Obj.optString("selectedLessonMonthKey", "jan").ifBlank { "jan" },
                selectedLessonTrack = if (validTracks.contains(rawTr)) rawTr else "Cub",
                completedLessonKeys = compList,
                customLessonAdaptationNote = s2w13Obj.optString("customLessonAdaptationNote", ""),
                activeTablePromptTopic = s2w13Obj.optString("activeTablePromptTopic", ""),
                pulseQuestionText = s2w13Obj.optString("pulseQuestionText", ""),
                pulseResponsesLoggedCount = maxOf(0, s2w13Obj.optInt("pulseResponsesLoggedCount", 0)),
                pulseTopActionForAndy = s2w13Obj.optString("pulseTopActionForAndy", ""),
                bullet1ActionAndDate = s2w13Obj.optString("bullet1ActionAndDate", ""),
                bullet2ActionAndDate = s2w13Obj.optString("bullet2ActionAndDate", ""),
                bullet3ActionAndDate = s2w13Obj.optString("bullet3ActionAndDate", ""),
                targetOpeningMinutes = s2w13Obj.optInt("targetOpeningMinutes", 8).coerceIn(3, 15),
                firstTimeGreeterAdult = s2w13Obj.optString("firstTimeGreeterAdult", ""),
                firstTimeAttendeesCount = maxOf(0, s2w13Obj.optInt("firstTimeAttendeesCount", 0)),
                firstTimeUnitCodes = ftList,
                nameTagsAndCoffeeReady = s2w13Obj.optBoolean("nameTagsAndCoffeeReady", false)
            )
        } else defaultS2W13

        val defaultS2W14 = com.chadgeist.frontierfieldhouse.model.Season2Wave14OperationsStateKt()
        val s2w14Obj = root.optJSONObject("season2Wave14Operations")
        val decodedSeason2Wave14 = if (s2w14Obj != null) {
            val campArr = s2w14Obj.optJSONArray("campaignRows")
            val campRows = if (campArr != null) {
                (0 until campArr.length()).mapNotNull { idx ->
                    val ro = campArr.optJSONObject(idx) ?: return@mapNotNull null
                    val lbl = ro.optString("campaignLabel", "").trim()
                    if (lbl.isEmpty()) return@mapNotNull null
                    com.chadgeist.frontierfieldhouse.model.Troop377FundraiserLedgerRowKt(
                        id = ro.optString("id", "t377-fr-$idx"),
                        campaignType = ro.optString("campaignType", "Krispy Kreme").ifBlank { "Krispy Kreme" },
                        campaignLabel = lbl,
                        eventDate = ro.optString("eventDate", ""),
                        grossReceiptsDollars = maxOf(0.0, ro.optDouble("grossReceiptsDollars", 0.0)),
                        directCostsDollars = maxOf(0.0, ro.optDouble("directCostsDollars", 0.0)),
                        youthParticipatingCount = maxOf(0, ro.optInt("youthParticipatingCount", 0)),
                        volunteerHoursTotal = maxOf(0.0, ro.optDouble("volunteerHoursTotal", 0.0)),
                        updatedAt = ro.optString("updatedAt", "")
                    )
                }
            } else emptyList()
            val spArr = s2w14Obj.optJSONArray("sponsorStewardshipRows")
            val spRows = if (spArr != null) {
                (0 until spArr.length()).mapNotNull { idx ->
                    val so = spArr.optJSONObject(idx) ?: return@mapNotNull null
                    val bName = so.optString("businessOrHostName", "").trim()
                    if (bName.isEmpty()) return@mapNotNull null
                    com.chadgeist.frontierfieldhouse.model.Troop377SponsorStewardshipEntryKt(
                        id = so.optString("id", "t377-sp-$idx"),
                        businessOrHostName = bName,
                        contactPersonLabel = so.optString("contactPersonLabel", ""),
                        hostedEventLabel = so.optString("hostedEventLabel", ""),
                        thankYouLetterSent = so.optBoolean("thankYouLetterSent", false),
                        certificatePresented = so.optBoolean("certificatePresented", false),
                        targetRebookDate = so.optString("targetRebookDate", ""),
                        stewardshipLeadAdult = so.optString("stewardshipLeadAdult", "Chad Geist"),
                        updatedAt = so.optString("updatedAt", "")
                    )
                }
            } else emptyList()
            val pkObj = s2w14Obj.optJSONObject("pickupDayLogistics")
            val pk = if (pkObj != null) {
                val shMap = defaultS2W14.pickupDayLogistics.shiftAssignmentsByAdult.toMutableMap()
                val shObj = pkObj.optJSONObject("shiftAssignmentsByAdult")
                if (shObj != null) {
                    val ks = shObj.keys()
                    while (ks.hasNext()) {
                        val k = ks.next()
                        shMap[k] = shObj.optString(k, "")
                    }
                }
                com.chadgeist.frontierfieldhouse.model.Troop377PickupDayLogisticsPlanKt(
                    shiftAssignmentsByAdult = shMap,
                    foldingTablesAndSignsPacked = pkObj.optBoolean("foldingTablesAndSignsPacked", false),
                    cashBoxReceiptBookAndPensPacked = pkObj.optBoolean("cashBoxReceiptBookAndPensPacked", false),
                    masterOrderSheetsAndHighlightersPacked = pkObj.optBoolean("masterOrderSheetsAndHighlightersPacked", false),
                    handSanitizerGlovesAndBagsPacked = pkObj.optBoolean("handSanitizerGlovesAndBagsPacked", false)
                )
            } else defaultS2W14.pickupDayLogistics
            val rcObj = s2w14Obj.optJSONObject("dayOfCashReconciliation")
            val rc = if (rcObj != null) {
                com.chadgeist.frontierfieldhouse.model.Troop377DayOfCashReconciliationPlanKt(
                    startingCashBankDollars = maxOf(0.0, rcObj.optDouble("startingCashBankDollars", 0.0)),
                    extraDozensOrBagsOnHandCount = maxOf(0, rcObj.optInt("extraDozensOrBagsOnHandCount", 0)),
                    extraUnitsSoldDayOfCount = maxOf(0, rcObj.optInt("extraUnitsSoldDayOfCount", 0)),
                    unclaimedPreordersCount = maxOf(0, rcObj.optInt("unclaimedPreordersCount", 0)),
                    dayOfCashCountedDollars = maxOf(0.0, rcObj.optDouble("dayOfCashCountedDollars", 0.0)),
                    dayOfDigitalQrTotalDollars = maxOf(0.0, rcObj.optDouble("dayOfDigitalQrTotalDollars", 0.0)),
                    twoAdultDualCountInitialsNote = rcObj.optString("twoAdultDualCountInitialsNote", "")
                )
            } else defaultS2W14.dayOfCashReconciliation
            val apObj = s2w14Obj.optJSONObject("moneyEarningAppChecklist")
            val ap = if (apObj != null) {
                com.chadgeist.frontierfieldhouse.model.Troop377UnitMoneyEarningAppChecklistKt(
                    submittedToCouncil14DaysPrior = apObj.optBoolean("submittedToCouncil14DaysPrior", false),
                    charteredOrgAndCommitteeApproved = apObj.optBoolean("charteredOrgAndCommitteeApproved", false),
                    productValueForPriceVerified = apObj.optBoolean("productValueForPriceVerified", false),
                    noGamblingRafflesOrSolicitationVerified = apObj.optBoolean("noGamblingRafflesOrSolicitationVerified", false),
                    twoDeepAndYouthSafetyPlanAttached = apObj.optBoolean("twoDeepAndYouthSafetyPlanAttached", false),
                    submissionTargetDate = apObj.optString("submissionTargetDate", "")
                )
            } else defaultS2W14.moneyEarningAppChecklist
            com.chadgeist.frontierfieldhouse.model.Season2Wave14OperationsStateKt(
                campaignRows = campRows,
                sponsorStewardshipRows = spRows,
                pickupDayLogistics = pk,
                dayOfCashReconciliation = rc,
                moneyEarningAppChecklist = ap
            )
        } else defaultS2W14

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
                trailFieldOps = decodedTrailFieldOps,
                fieldCommandV360 = decodedV360,
                fieldOpsV370 = decodedV370,
                dreambeansBridge = decodedDreambeans,
                flagshipV390 = decodedFlagshipV390,
                platformV400 = decodedPlatformV400,
                districtOpsV410 = decodedDistrictV410,
                fieldOpsV430 = decodedFieldOpsV430,
                wave1Onboarding = decodedWave1,
                wave3Operations = decodedWave3,
                wave4Operations = decodedWave4,
                wave5Operations = decodedWave5,
                wave6Operations = decodedWave6,
                wave7Operations = decodedWave7,
                wave8Operations = decodedWave8,
                wave9Operations = decodedWave9,
                wave10Operations = decodedWave10,
                season2Wave1Operations = decodedSeason2Wave1,
                season2Wave2Operations = decodedSeason2Wave2,
                season2Wave3Operations = decodedSeason2Wave3,
                season2Wave4Operations = decodedSeason2Wave4,
                season2Wave5Operations = decodedSeason2Wave5,
                season2Wave6Operations = decodedSeason2Wave6,
                season2Wave7Operations = decodedSeason2Wave7,
                season2Wave8Operations = decodedSeason2Wave8,
                season2Wave9Operations = decodedSeason2Wave9,
                season2Wave10Operations = decodedSeason2Wave10,
                season2Wave11Operations = decodedSeason2Wave11,
                season2Wave12Operations = decodedSeason2Wave12,
                season2Wave13Operations = decodedSeason2Wave13,
                season2Wave14Operations = decodedSeason2Wave14,
                customCoverPhotos = run {
                    val cObj = root.optJSONObject("customCoverPhotos") ?: return@run emptyMap()
                    val map = LinkedHashMap<String, String>()
                    val keys = cObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = cObj.optString(k, "").trim()
                        if (k.isNotBlank() && v.isNotBlank()) {
                            map[k] = v
                        }
                    }
                    map
                }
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

    val LEGACY_DEMO_CONTACT_IDS = setOf(
        "cnt-358-pack-dec",
        "cnt-358-troop-dec",
        "cnt-585-troop-dec",
        "cnt-585-pack-nov",
        "cnt-307-pack-nov",
        "cnt-333-pack-nov",
        "cnt-358-pack-oct",
        "cnt-358-pack-sep",
        "cnt-358-troop-oct"
    )

    val LEGACY_DEMO_MILESTONE_IDS = setOf(
        "ms-bounced-followup",
        "ms-pack333-checkin",
        "ms-grace-cutoff",
        "ms-2027-effective",
        "ms-council-nonfrontier-1",
        "ms-jan-rt",
        "ms-kk-delivery",
        "ms-1",
        "ms-2",
        "ms-3",
        "ms-4",
        "ms-5",
        "ms-6",
        "ms-council"
    )

    private val LEGACY_DEMO_STATION_ENTRY_IDS = setOf(
        "st-358-wolf",
        "st-377-raven",
        "st-585-hawk"
    )

    private val LEGACY_DEMO_DISPATCH_IDS = setOf(
        "disp-358-wolf",
        "disp-377-raven",
        "disp-585-hawk",
        "disp-358-eagle",
        "disp-377-cobra"
    )

    private val LEGACY_DEMO_MEETING_NIGHTS = setOf(
        "Tuesdays • 6:30 PM",
        "Wednesdays • 6:30 PM",
        "Mondays • 6:30 PM",
        "Mondays • 7:00 PM",
        "Thursdays • 6:30 PM",
        "Thursdays • 7:00 PM"
    )

    private val LEGACY_PLACEHOLDER_RT_LOCATIONS = setOf(
        "",
        "Frontier District Roundtable • 2nd Wednesday",
        "Frontier District Roundtable Venue",
        "Frontier District Roundtable Venue (Verify Monthly Site)",
        "Frontier District Roundtable Venue (Verify Monthly Location)"
    )

    const val DEFAULT_FRONTIER_RT_VENUE =
        "Christ Lutheran Church, 325 Covered Bridge Rd, Oley, PA 19547"

    fun normalizeLegacyBoilerplate(state: FieldhouseState): FieldhouseState {
        if (state.schemaVersion < 3) {
            val fresh = createSeedState()
            return fresh.copy(
                schemaVersion = 3,
                frontierOnlyFilter = state.frontierOnlyFilter,
                privacyBlurMode = state.privacyBlurMode,
                profileOverride = state.profileOverride,
                updatedAt = Instant.now().toString()
            )
        }

        val cleanedRtLocation = if (LEGACY_PLACEHOLDER_RT_LOCATIONS.contains(state.roundtable.location.trim())) {
            DEFAULT_FRONTIER_RT_VENUE
        } else {
            state.roundtable.location
        }

        val deletedContactSet = state.wave1Onboarding.deletedContactIds.toSet()

        val cleanedUnits = state.units.map { u ->
            u.copy(
                meetingNight = cleanMeetingNight(u.meetingNight).let {
                    if (it.equals("Set meeting night", ignoreCase = true)) "" else it
                },
                leaders = u.leaders.map { l ->
                    l.copy(
                        role = cleanLeaderRole(l.role),
                        name = if (isUnassignedLeaderName(l.name)) "" else l.name
                    )
                }
            )
        }

        return state.copy(
            schemaVersion = 3,
            roundtable = state.roundtable.copy(location = cleanedRtLocation),
            units = cleanedUnits,
            contacts = state.contacts.filterNot {
                LEGACY_DEMO_CONTACT_IDS.contains(it.id) || deletedContactSet.contains(it.id)
            },
            milestones = state.milestones.filterNot { LEGACY_DEMO_MILESTONE_IDS.contains(it.id) }
        )
    }

    private fun mergeStationList(
        local: List<StationJudgeEntry>,
        remote: List<StationJudgeEntry>,
        preferRemote: Boolean
    ): List<StationJudgeEntry> {
        val byPatrol = LinkedHashMap<String, StationJudgeEntry>()
        local.filterNot { LEGACY_DEMO_STATION_ENTRY_IDS.contains(it.id) }
            .forEach { byPatrol[it.unitAndPatrolName.trim().lowercase()] = it }
        remote.filterNot { LEGACY_DEMO_STATION_ENTRY_IDS.contains(it.id) }
            .forEach { re ->
                val key = re.unitAndPatrolName.trim().lowercase()
                if (!byPatrol.containsKey(key) || preferRemote) {
                    byPatrol[key] = re
                }
            }
        return byPatrol.values.toList()
    }

    /**
     * Conflict-free entity-level merge across units, contacts, milestones, checklists, and station scores.
     * Enforces schemaVersion >= 3 so pre-v4.5.0 pre-seeded data never resurrects.
     */
    fun mergeWorkspaces(rawLocal: FieldhouseState, rawRemote: FieldhouseState): FieldhouseState {
        val remoteHadV3 = rawRemote.schemaVersion >= 3
        val localHadV3 = rawLocal.schemaVersion >= 3
        if (localHadV3 && !remoteHadV3) {
            return normalizeLegacyBoilerplate(rawLocal)
        }
        if (remoteHadV3 && !localHadV3) {
            return normalizeLegacyBoilerplate(rawRemote)
        }
        if (!localHadV3 && !remoteHadV3) {
            return normalizeLegacyBoilerplate(rawLocal)
        }

        val local = normalizeLegacyBoilerplate(rawLocal)
        val remote = normalizeLegacyBoilerplate(rawRemote)
        val remoteNewer = rawRemote.updatedAt >= rawLocal.updatedAt
        val primary = if (remoteNewer) remote else local

        val mergedDeletedIds = (local.wave1Onboarding.deletedContactIds + remote.wave1Onboarding.deletedContactIds)
            .distinct()
            .takeLast(500)
        val deletedSet = mergedDeletedIds.toSet()
        val mergedSyncKeys = (local.wave1Onboarding.importedSyncKeys + remote.wave1Onboarding.importedSyncKeys)
            .distinct()
            .takeLast(500)
        val trustedMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.TrustedLeaderSenderKt>()
        local.wave1Onboarding.trustedLeaderSenders.forEach { trustedMap[it.email.trim().lowercase()] = it }
        remote.wave1Onboarding.trustedLeaderSenders.forEach { rs ->
            val k = rs.email.trim().lowercase()
            val cur = trustedMap[k]
            if (cur == null || rs.updatedAt > cur.updatedAt) {
                trustedMap[k] = rs
            }
        }

        // Merge units per unit.updatedAt + union of unitMetricsHistory unless winner explicitly cleared
        val unitMap = LinkedHashMap<String, FrontierUnit>()
        local.units.forEach { unitMap[it.id] = it }
        remote.units.forEach { ru ->
            val lu = unitMap[ru.id]
            if (lu == null) {
                unitMap[ru.id] = ru
            } else {
                val winner = if (ru.updatedAt > lu.updatedAt || (ru.updatedAt == lu.updatedAt && remoteNewer)) ru else lu
                val loser = if (winner === ru) lu else ru
                val mergedHistory = if (winner.unitMetricsHistory.isEmpty() && winner.updatedAt > loser.updatedAt) {
                    emptyList()
                } else {
                    val snaps = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.OfficialUnitMetricsSnapshotKt>()
                    lu.unitMetricsHistory.forEach { snaps[it.id] = it }
                    ru.unitMetricsHistory.forEach { snaps[it.id] = it }
                    snaps.values.sortedByDescending { it.recordedDate }.take(24)
                }
                unitMap[ru.id] = winner.copy(unitMetricsHistory = mergedHistory)
            }
        }

        // Merge contacts per contact.updatedAt (excluding legacy demo IDs and deletedContactIds)
        val contactMap = LinkedHashMap<String, UnitContactEntry>()
        local.contacts.filterNot { LEGACY_DEMO_CONTACT_IDS.contains(it.id) || deletedSet.contains(it.id) }
            .forEach { contactMap[it.id] = it }
        remote.contacts.filterNot { LEGACY_DEMO_CONTACT_IDS.contains(it.id) || deletedSet.contains(it.id) }
            .forEach { rc ->
                val lc = contactMap[rc.id]
                if (lc == null || rc.updatedAt > lc.updatedAt || (rc.updatedAt == lc.updatedAt && remoteNewer)) {
                    contactMap[rc.id] = rc
                }
            }

        // Merge user milestones (excluding legacy demo IDs)
        val milestoneMap = LinkedHashMap<String, DistrictMilestone>()
        local.milestones.filterNot { LEGACY_DEMO_MILESTONE_IDS.contains(it.id) }
            .forEach { milestoneMap[it.id] = it }
        remote.milestones.filterNot { LEGACY_DEMO_MILESTONE_IDS.contains(it.id) }
            .forEach { rm ->
                if (!milestoneMap.containsKey(rm.id) || remoteNewer) {
                    milestoneMap[rm.id] = rm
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

        val mergedBeans = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.CapturedBeanItemKt>()
        local.dreambeansBridge.capturedBeans.forEach { mergedBeans[it.id] = it }
        remote.dreambeansBridge.capturedBeans.forEach { rb ->
            if (!mergedBeans.containsKey(rb.id) || remoteNewer) {
                mergedBeans[rb.id] = rb
            }
        }

        val mergedPins = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.HmsrTacticalStationPinKt>()
        local.flagshipV390.hmsrStationPins.forEach { mergedPins[it.id] = it }
        remote.flagshipV390.hmsrStationPins.forEach { rp ->
            if (!mergedPins.containsKey(rp.id) || remoteNewer) {
                mergedPins[rp.id] = rp
            }
        }

        val mergedUspGoals = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.UnitServicePlanGoalKt>()
        local.platformV400.unitServicePlanGoals.forEach { mergedUspGoals[it.id] = it }
        remote.platformV400.unitServicePlanGoals.forEach { rg ->
            val lg = mergedUspGoals[rg.id]
            if (lg == null || rg.updatedAt > lg.updatedAt || (rg.updatedAt == lg.updatedAt && remoteNewer)) {
                mergedUspGoals[rg.id] = rg
            }
        }

        val mergedCheckpoints = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.FieldCheckpointEntryKt>()
        local.platformV400.checkpoints.forEach { mergedCheckpoints[it.id] = it }
        remote.platformV400.checkpoints.forEach { rcp ->
            if (!mergedCheckpoints.containsKey(rcp.id) || remoteNewer) {
                mergedCheckpoints[rcp.id] = rcp
            }
        }

        val mergedMetaOverrides = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.FrontierMasterUnitMetaOverrideKt>()
        local.districtOpsV410.unitMetaOverrides.forEach { (k, v) -> mergedMetaOverrides[k] = v }
        remote.districtOpsV410.unitMetaOverrides.forEach { (k, v) ->
            if (!mergedMetaOverrides.containsKey(k) || remoteNewer) {
                mergedMetaOverrides[k] = v
            }
        }

        val mergedRtHistory = LinkedHashMap<String, List<String>>()
        local.districtOpsV410.rtAttendanceHistoryByMonth.forEach { (k, v) -> mergedRtHistory[k] = v }
        remote.districtOpsV410.rtAttendanceHistoryByMonth.forEach { (k, v) ->
            if (!mergedRtHistory.containsKey(k) || remoteNewer) {
                mergedRtHistory[k] = v
            }
        }

        val mergedVolunteerLog = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.VolunteerRecognitionSpotEntryKt>()
        local.districtOpsV410.volunteerRecognitionLog.forEach { mergedVolunteerLog[it.id] = it }
        remote.districtOpsV410.volunteerRecognitionLog.forEach { rv ->
            val lv = mergedVolunteerLog[rv.id]
            if (lv == null || rv.updatedAt > lv.updatedAt || (rv.updatedAt == lv.updatedAt && remoteNewer)) {
                mergedVolunteerLog[rv.id] = rv
            }
        }

        return normalizeLegacyBoilerplate(
            primary.copy(
                schemaVersion = 3,
                units = unitMap.values.toList(),
                contacts = contactMap.values.sortedByDescending { it.contactDate },
                milestones = milestoneMap.values.sortedBy { it.date },
                renewalBridgingChecklist = chkMap.values.toList(),
                stationJudge = mergedJudge,
                aolCrossover = primary.aolCrossover,
                trailFieldOps = primary.trailFieldOps,
                fieldCommandV360 = primary.fieldCommandV360,
                fieldOpsV370 = primary.fieldOpsV370,
                dreambeansBridge = primary.dreambeansBridge.copy(
                    capturedBeans = mergedBeans.values.sortedByDescending { it.createdAt }
                ),
                flagshipV390 = primary.flagshipV390.copy(
                    hmsrStationPins = mergedPins.values.toList().ifEmpty { primary.flagshipV390.hmsrStationPins }
                ),
                platformV400 = primary.platformV400.copy(
                    unitServicePlanGoals = mergedUspGoals.values.toList(),
                    checkpoints = mergedCheckpoints.values.sortedByDescending { it.createdAt }.take(12)
                ),
                districtOpsV410 = primary.districtOpsV410.copy(
                    unitMetaOverrides = mergedMetaOverrides,
                    rtAttendanceHistoryByMonth = mergedRtHistory,
                    volunteerRecognitionLog = mergedVolunteerLog.values.sortedByDescending { it.date }
                ),
                fieldOpsV430 = primary.fieldOpsV430.copy(
                    corTriageByUnit = local.fieldOpsV430.corTriageByUnit + remote.fieldOpsV430.corTriageByUnit + primary.fieldOpsV430.corTriageByUnit,
                    eapIncidentChecks = local.fieldOpsV430.eapIncidentChecks + remote.fieldOpsV430.eapIncidentChecks + primary.fieldOpsV430.eapIncidentChecks
                ),
                wave1Onboarding = com.chadgeist.frontierfieldhouse.model.Wave1OnboardingStateKt(
                    trustedLeaderSenders = trustedMap.values.toList().take(120),
                    importedSyncKeys = mergedSyncKeys,
                    deletedContactIds = mergedDeletedIds
                ),
                wave3Operations = primary.wave3Operations.copy(
                    aolBridgeByPack = local.wave3Operations.aolBridgeByPack +
                        remote.wave3Operations.aolBridgeByPack +
                        primary.wave3Operations.aolBridgeByPack
                ),
                wave4Operations = primary.wave4Operations.copy(
                    hmsrDailyAdultCoverage = local.wave4Operations.hmsrDailyAdultCoverage +
                        remote.wave4Operations.hmsrDailyAdultCoverage +
                        primary.wave4Operations.hmsrDailyAdultCoverage
                ),
                wave5Operations = run {
                    val staffMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.DistrictEventStaffAssignmentKt>()
                    for (s in local.wave5Operations.districtEventStaffRoster) staffMap[s.id] = s
                    for (rs in remote.wave5Operations.districtEventStaffRoster) {
                        val existing = staffMap[rs.id]
                        if (existing == null || rs.updatedAt > existing.updatedAt || (rs.updatedAt == existing.updatedAt && remoteNewer)) {
                            staffMap[rs.id] = rs
                        }
                    }
                    primary.wave5Operations.copy(
                        unitPlansByUnit = local.wave5Operations.unitPlansByUnit +
                            remote.wave5Operations.unitPlansByUnit +
                            primary.wave5Operations.unitPlansByUnit,
                        districtEventStaffRoster = staffMap.values.toList()
                    )
                },
                wave6Operations = primary.wave6Operations.copy(
                    unitRecruitmentAndOutdoorByUnit = local.wave6Operations.unitRecruitmentAndOutdoorByUnit +
                        remote.wave6Operations.unitRecruitmentAndOutdoorByUnit +
                        primary.wave6Operations.unitRecruitmentAndOutdoorByUnit
                ),
                wave7Operations = run {
                    val dcMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.DcHuddleActionItemKt>()
                    for (a in local.wave7Operations.dcHuddleActions) dcMap[a.id] = a
                    for (ra in remote.wave7Operations.dcHuddleActions) {
                        val existing = dcMap[ra.id]
                        if (existing == null || ra.updatedAt > existing.updatedAt || (ra.updatedAt == existing.updatedAt && remoteNewer)) {
                            dcMap[ra.id] = ra
                        }
                    }
                    val svcMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.Troop377ServiceProjectEntryKt>()
                    for (s in local.wave7Operations.troop377ServiceProjects) svcMap[s.id] = s
                    for (rs in remote.wave7Operations.troop377ServiceProjects) {
                        val existing = svcMap[rs.id]
                        if (existing == null || rs.updatedAt > existing.updatedAt || (rs.updatedAt == existing.updatedAt && remoteNewer)) {
                            svcMap[rs.id] = rs
                        }
                    }
                    primary.wave7Operations.copy(
                        unitAdvancementAndCharterByUnit = local.wave7Operations.unitAdvancementAndCharterByUnit +
                            remote.wave7Operations.unitAdvancementAndCharterByUnit +
                            primary.wave7Operations.unitAdvancementAndCharterByUnit,
                        dcHuddleActions = dcMap.values.toList(),
                        troop377ServiceProjects = svcMap.values.toList()
                    )
                },
                wave8Operations = run {
                    val spkMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.RtGuestSpeakerSlotKt>()
                    for (s in local.wave8Operations.rtGuestSpeakers) spkMap[s.id] = s
                    for (rs in remote.wave8Operations.rtGuestSpeakers) {
                        val existing = spkMap[rs.id]
                        if (existing == null || rs.updatedAt > existing.updatedAt || (rs.updatedAt == existing.updatedAt && remoteNewer)) {
                            spkMap[rs.id] = rs
                        }
                    }
                    primary.wave8Operations.copy(
                        unitRetentionByUnit = local.wave8Operations.unitRetentionByUnit +
                            remote.wave8Operations.unitRetentionByUnit +
                            primary.wave8Operations.unitRetentionByUnit,
                        siblingBridgesByKey = local.wave8Operations.siblingBridgesByKey +
                            remote.wave8Operations.siblingBridgesByKey +
                            primary.wave8Operations.siblingBridgesByKey,
                        rtGuestSpeakers = spkMap.values.toList()
                    )
                },
                wave9Operations = run {
                    val unionPriorityCodes = (
                        local.wave9Operations.frontier44Triage.priorityUnitCodes +
                            remote.wave9Operations.frontier44Triage.priorityUnitCodes
                        ).filter { it.isNotBlank() }.distinct()
                    primary.wave9Operations.copy(
                        unitTrainingAndCadenceByUnit = local.wave9Operations.unitTrainingAndCadenceByUnit +
                            remote.wave9Operations.unitTrainingAndCadenceByUnit +
                            primary.wave9Operations.unitTrainingAndCadenceByUnit,
                        frontier44Triage = primary.wave9Operations.frontier44Triage.copy(
                            priorityUnitCodes = unionPriorityCodes
                        )
                    )
                },
                wave10Operations = run {
                    val themeMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.RtAnnualThemeSlotKt>()
                    for (t in local.wave10Operations.rtAnnualThemes) themeMap[t.id] = t
                    for (rt in remote.wave10Operations.rtAnnualThemes) {
                        val existing = themeMap[rt.id]
                        if (existing == null || rt.updatedAt > existing.updatedAt || (rt.updatedAt == existing.updatedAt && remoteNewer)) {
                            themeMap[rt.id] = rt
                        }
                    }
                    primary.wave10Operations.copy(
                        unitAnnualCapstoneByUnit = local.wave10Operations.unitAnnualCapstoneByUnit +
                            remote.wave10Operations.unitAnnualCapstoneByUnit +
                            primary.wave10Operations.unitAnnualCapstoneByUnit,
                        rtAnnualThemes = themeMap.values.toList()
                    )
                },
                season2Wave1Operations = run {
                    val snapMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.RtMonthlyAttendanceSnapshotKt>()
                    for (s in local.season2Wave1Operations.rtMonthlyAttendanceHistory) snapMap[s.id] = s
                    for (rs in remote.season2Wave1Operations.rtMonthlyAttendanceHistory) {
                        val existing = snapMap[rs.id]
                        if (existing == null || rs.updatedAt > existing.updatedAt || (rs.updatedAt == existing.updatedAt && remoteNewer)) {
                            snapMap[rs.id] = rs
                        }
                    }
                    primary.season2Wave1Operations.copy(
                        meetingObservationsByUnit = local.season2Wave1Operations.meetingObservationsByUnit +
                            remote.season2Wave1Operations.meetingObservationsByUnit +
                            primary.season2Wave1Operations.meetingObservationsByUnit,
                        rtMonthlyAttendanceHistory = snapMap.values.sortedByDescending { it.monthIso }
                    )
                },
                season2Wave2Operations = primary.season2Wave2Operations.copy(
                    unitSeasonalForecastByUnit = local.season2Wave2Operations.unitSeasonalForecastByUnit +
                        remote.season2Wave2Operations.unitSeasonalForecastByUnit +
                        primary.season2Wave2Operations.unitSeasonalForecastByUnit
                ),
                season2Wave3Operations = primary.season2Wave3Operations.copy(
                    unitProgramCoachingByUnit = local.season2Wave3Operations.unitProgramCoachingByUnit +
                        remote.season2Wave3Operations.unitProgramCoachingByUnit +
                        primary.season2Wave3Operations.unitProgramCoachingByUnit,
                    packAolRetentionByPack = local.season2Wave3Operations.packAolRetentionByPack +
                        remote.season2Wave3Operations.packAolRetentionByPack +
                        primary.season2Wave3Operations.packAolRetentionByPack
                ),
                season2Wave4Operations = primary.season2Wave4Operations.copy(
                    unitOutdoorReadinessByUnit = local.season2Wave4Operations.unitOutdoorReadinessByUnit +
                        remote.season2Wave4Operations.unitOutdoorReadinessByUnit +
                        primary.season2Wave4Operations.unitOutdoorReadinessByUnit
                ),
                season2Wave5Operations = run {
                    val pinMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.PinnedMissionPriorityItemKt>()
                    for (p in local.season2Wave5Operations.pinnedPriorities) pinMap[p.id] = p
                    for (rp in remote.season2Wave5Operations.pinnedPriorities) {
                        val existing = pinMap[rp.id]
                        if (existing == null || rp.updatedAt > existing.updatedAt || (rp.updatedAt == existing.updatedAt && remoteNewer)) {
                            pinMap[rp.id] = rp
                        }
                    }
                    val unionDismissed = (
                        local.season2Wave5Operations.dismissedAutoPriorityIds +
                            remote.season2Wave5Operations.dismissedAutoPriorityIds
                        ).filter { it.isNotBlank() }.distinct().takeLast(200)
                    primary.season2Wave5Operations.copy(
                        pinnedPriorities = pinMap.values.toList(),
                        dismissedAutoPriorityIds = unionDismissed
                    )
                },
                season2Wave6Operations = run {
                    val chMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.DistrictFlyerChannelItemKt>()
                    for (c in local.season2Wave6Operations.districtFlyerChannels) chMap[c.id] = c
                    for (rc in remote.season2Wave6Operations.districtFlyerChannels) {
                        val existing = chMap[rc.id]
                        if (existing == null || rc.updatedAt > existing.updatedAt || (rc.updatedAt == existing.updatedAt && remoteNewer)) {
                            chMap[rc.id] = rc
                        }
                    }
                    primary.season2Wave6Operations.copy(
                        charterAndVisibilityByUnit = local.season2Wave6Operations.charterAndVisibilityByUnit +
                            remote.season2Wave6Operations.charterAndVisibilityByUnit +
                            primary.season2Wave6Operations.charterAndVisibilityByUnit,
                        districtFlyerChannels = chMap.values.toList()
                    )
                },
                season2Wave7Operations = run {
                    val shMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.HmsrPartialWeekAdultShiftKt>()
                    for (s in local.season2Wave7Operations.hmsrAdultRotationShifts) shMap[s.id] = s
                    for (rs in remote.season2Wave7Operations.hmsrAdultRotationShifts) {
                        val existing = shMap[rs.id]
                        if (existing == null || rs.updatedAt > existing.updatedAt || (rs.updatedAt == existing.updatedAt && remoteNewer)) {
                            shMap[rs.id] = rs
                        }
                    }
                    primary.season2Wave7Operations.copy(
                        unitSummerCampByUnit = local.season2Wave7Operations.unitSummerCampByUnit +
                            remote.season2Wave7Operations.unitSummerCampByUnit +
                            primary.season2Wave7Operations.unitSummerCampByUnit,
                        hmsrDailyCheckIns = local.season2Wave7Operations.hmsrDailyCheckIns +
                            remote.season2Wave7Operations.hmsrDailyCheckIns +
                            primary.season2Wave7Operations.hmsrDailyCheckIns,
                        hmsrAdultRotationShifts = shMap.values.toList()
                    )
                },
                season2Wave8Operations = run {
                    val unionPeers = (
                        local.season2Wave8Operations.peerUcAssignedUnitCodes +
                            remote.season2Wave8Operations.peerUcAssignedUnitCodes
                        ).map { it.trim().uppercase() }.filter { it.isNotBlank() }.distinct()
                    val trMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.Troop377AdultTrainingRecordKt>()
                    for (r in local.season2Wave8Operations.troop377AdultRecognitionRoster) trMap[r.id] = r
                    for (rr in remote.season2Wave8Operations.troop377AdultRecognitionRoster) {
                        val existing = trMap[rr.id]
                        if (existing == null || rr.updatedAt > existing.updatedAt || (rr.updatedAt == existing.updatedAt && remoteNewer)) {
                            trMap[rr.id] = rr
                        }
                    }
                    primary.season2Wave8Operations.copy(
                        peerUcAssignedUnitCodes = unionPeers,
                        troop377AdultRecognitionRoster = trMap.values.toList()
                    )
                },
                season2Wave9Operations = run {
                    val histMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.RecentFieldEditLogEntryKt>()
                    for (e in primary.season2Wave9Operations.recentEditHistory) histMap[e.id] = e
                    for (e in local.season2Wave9Operations.recentEditHistory) if (!histMap.containsKey(e.id)) histMap[e.id] = e
                    for (e in remote.season2Wave9Operations.recentEditHistory) if (!histMap.containsKey(e.id)) histMap[e.id] = e
                    primary.season2Wave9Operations.copy(
                        lastSelfHealIso = maxOf(
                            local.season2Wave9Operations.lastSelfHealIso,
                            remote.season2Wave9Operations.lastSelfHealIso
                        ),
                        lastFirewallAuditIso = maxOf(
                            local.season2Wave9Operations.lastFirewallAuditIso,
                            remote.season2Wave9Operations.lastFirewallAuditIso
                        ),
                        recentEditHistory = histMap.values.take(5)
                    )
                },
                season2Wave10Operations = run {
                    val archMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.ArchivedScoutingSeasonRecordKt>()
                    for (a in local.season2Wave10Operations.archivedSeasons) archMap[a.id] = a
                    for (ra in remote.season2Wave10Operations.archivedSeasons) {
                        val existing = archMap[ra.id]
                        if (existing == null || ra.updatedAt > existing.updatedAt || (ra.updatedAt == existing.updatedAt && remoteNewer)) {
                            archMap[ra.id] = ra
                        }
                    }
                    primary.season2Wave10Operations.copy(
                        archivedSeasons = archMap.values.toList()
                    )
                },
                season2Wave11Operations = run {
                    val asmMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.Troop377AsmCoachingAssignmentKt>()
                    for (a in local.season2Wave11Operations.troop377AsmCoachingMatrix) asmMap[a.id] = a
                    for (ra in remote.season2Wave11Operations.troop377AsmCoachingMatrix) {
                        val existing = asmMap[ra.id]
                        if (existing == null || ra.updatedAt > existing.updatedAt || (ra.updatedAt == existing.updatedAt && remoteNewer)) {
                            asmMap[ra.id] = ra
                        }
                    }
                    primary.season2Wave11Operations.copy(
                        troopPatrolCoachingByTroop = local.season2Wave11Operations.troopPatrolCoachingByTroop +
                            remote.season2Wave11Operations.troopPatrolCoachingByTroop +
                            primary.season2Wave11Operations.troopPatrolCoachingByTroop,
                        troop377AsmCoachingMatrix = asmMap.values.toList()
                    )
                },
                season2Wave12Operations = primary.season2Wave12Operations.copy(
                    packDenActivationByPack = local.season2Wave12Operations.packDenActivationByPack +
                        remote.season2Wave12Operations.packDenActivationByPack +
                        primary.season2Wave12Operations.packDenActivationByPack
                ),
                season2Wave13Operations = primary.season2Wave13Operations.copy(
                    completedLessonKeys = (
                        local.season2Wave13Operations.completedLessonKeys +
                            remote.season2Wave13Operations.completedLessonKeys
                        ).distinct(),
                    firstTimeUnitCodes = (
                        local.season2Wave13Operations.firstTimeUnitCodes +
                            remote.season2Wave13Operations.firstTimeUnitCodes
                        ).distinct(),
                    pulseResponsesLoggedCount = maxOf(
                        local.season2Wave13Operations.pulseResponsesLoggedCount,
                        remote.season2Wave13Operations.pulseResponsesLoggedCount
                    ),
                    firstTimeAttendeesCount = maxOf(
                        local.season2Wave13Operations.firstTimeAttendeesCount,
                        remote.season2Wave13Operations.firstTimeAttendeesCount
                    )
                ),
                season2Wave14Operations = run {
                    val frMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.Troop377FundraiserLedgerRowKt>()
                    for (r in local.season2Wave14Operations.campaignRows) frMap[r.id] = r
                    for (rr in remote.season2Wave14Operations.campaignRows) {
                        val existing = frMap[rr.id]
                        if (existing == null || rr.updatedAt > existing.updatedAt || (rr.updatedAt == existing.updatedAt && remoteNewer)) {
                            frMap[rr.id] = rr
                        }
                    }
                    val spMap = LinkedHashMap<String, com.chadgeist.frontierfieldhouse.model.Troop377SponsorStewardshipEntryKt>()
                    for (s in local.season2Wave14Operations.sponsorStewardshipRows) spMap[s.id] = s
                    for (rs in remote.season2Wave14Operations.sponsorStewardshipRows) {
                        val existing = spMap[rs.id]
                        if (existing == null || rs.updatedAt > existing.updatedAt || (rs.updatedAt == existing.updatedAt && remoteNewer)) {
                            spMap[rs.id] = rs
                        }
                    }
                    primary.season2Wave14Operations.copy(
                        campaignRows = frMap.values.toList(),
                        sponsorStewardshipRows = spMap.values.toList(),
                        pickupDayLogistics = primary.season2Wave14Operations.pickupDayLogistics.copy(
                            shiftAssignmentsByAdult = local.season2Wave14Operations.pickupDayLogistics.shiftAssignmentsByAdult +
                                remote.season2Wave14Operations.pickupDayLogistics.shiftAssignmentsByAdult +
                                primary.season2Wave14Operations.pickupDayLogistics.shiftAssignmentsByAdult
                        )
                    )
                },
                customCoverPhotos = if (remoteNewer) {
                    local.customCoverPhotos + remote.customCoverPhotos
                } else {
                    remote.customCoverPhotos + local.customCoverPhotos
                },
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
                            spiritPoints = e.scoutSpiritScore,
                            patrolMethodPoints = e.patrolMethodScore
                        )
                    } else {
                        val nextCount = prev.stationsCompleted + 1
                        val nextTotal = prev.totalPoints + e.totalScore
                        agg[key] = prev.copy(
                            stationsCompleted = nextCount,
                            totalPoints = nextTotal,
                            averagePerStation = ((nextTotal.toDouble() / nextCount) * 10.0).toInt() / 10.0,
                            spiritPoints = prev.spiritPoints + e.scoutSpiritScore,
                            patrolMethodPoints = prev.patrolMethodPoints + e.patrolMethodScore
                        )
                    }
                }
            }
        }
        return agg.values.sortedWith(
            compareByDescending<MultiStationStandingKt> { it.totalPoints }
                .thenByDescending { it.spiritPoints }
                .thenByDescending { it.patrolMethodPoints }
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
