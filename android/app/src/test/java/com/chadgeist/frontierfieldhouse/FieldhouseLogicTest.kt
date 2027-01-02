package com.chadgeist.frontierfieldhouse

import com.chadgeist.frontierfieldhouse.data.FieldhouseSeedAndCodec
import com.chadgeist.frontierfieldhouse.model.*
import com.chadgeist.frontierfieldhouse.network.AppUpdater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FieldhouseLogicTest {

    @Test
    fun seedDataMatchesChadPortfolioAndOutreachCounts() {
        val seed = FieldhouseSeedAndCodec.createSeedState()
        assertEquals(6, seed.units.size)
        assertEquals(0, seed.droppedYouthOutreach.totalContacted)
        assertTrue(seed.frontierOnlyFilter)

        val encoded = FieldhouseSeedAndCodec.encodeToJson(seed)
        val decoded = FieldhouseSeedAndCodec.decodeFromJson(encoded)
        assertEquals(6, decoded.units.size)
        assertEquals(0, decoded.droppedYouthOutreach.totalContacted)
    }

    @Test
    fun contactUrgencyThresholdsFollow25And35DayRules() {
        val ref = LocalDate.of(2026, 12, 18)
        assertEquals(0, FieldhouseDomainLogic.contactUrgencyTier(FieldhouseDomainLogic.daysSinceContact("2026-12-09", ref)))
        assertEquals(1, FieldhouseDomainLogic.contactUrgencyTier(FieldhouseDomainLogic.daysSinceContact("2026-11-21", ref)))
        assertEquals(2, FieldhouseDomainLogic.contactUrgencyTier(FieldhouseDomainLogic.daysSinceContact("2026-11-10", ref)))
    }

    @Test
    fun early2027GtssOvernightFemaleAndTwoDeepRulesEnforced() {
        val baseCalc = OutingCalculatorState(
            outingName = "Test Campout",
            isOvernight = true,
            youthCount = 6,
            femaleYouthAttending = true,
            registered21PlusLeaders = 2,
            registeredFemale21PlusLeaders = 0,
            additionalAdultDrivers = 0,
            vehicles = listOf(
                OutingVehicle("v1", "Van 1", 5, false),
                OutingVehicle("v2", "Van 2", 5, false)
            )
        )
        val overnightReport = FieldhouseDomainLogic.evaluateOutingCompliance(baseCalc)
        assertFalse(overnightReport.femaleLeaderSatisfied)
        assertFalse(overnightReport.allCompliant)

        val daytimeReport = FieldhouseDomainLogic.evaluateOutingCompliance(baseCalc.copy(isOvernight = false))
        assertTrue(daytimeReport.femaleLeaderSatisfied)
        assertTrue(daytimeReport.allCompliant)
    }

    @Test
    fun otaSemanticVersionComparisonDetectsNewerReleases() {
        assertTrue(AppUpdater.isRemoteVersionNewer("1.2.0", "1.1.0"))
        assertTrue(AppUpdater.isRemoteVersionNewer("v2.1.0", "2.0.0"))
        assertFalse(AppUpdater.isRemoteVersionNewer("1.1.0", "1.1.0"))
        assertFalse(AppUpdater.isRemoteVersionNewer("1.0.0", "1.1.0"))
    }

    @Test
    fun offlineQrGeneratorAndV210CodecRoundTripCleanly() {
        val qr = com.chadgeist.frontierfieldhouse.util.QrCodeGenerator.encodeMatrix(
            "Frontier Fieldhouse Feb 8 Sorting Sheet • 144 Dozens"
        )
        assertTrue(qr.size >= 21)
        assertEquals(qr.size, qr[0].size)
        // Top-left finder corner must be dark
        assertTrue(qr[0][0])

        val seed = FieldhouseSeedAndCodec.createSeedState()
        assertEquals(3, seed.schemaVersion)
        assertTrue(seed.contacts.isEmpty())
        assertTrue(seed.milestones.isEmpty())
        val modified = seed.copy(
            units = seed.units.map {
                if (it.id == "pack-358") it.copy(meetingNight = "Mondays • 6:30 PM") else it
            },
            commissionerRecognition = seed.commissionerRecognition.copy(roundtablesAttendedThisYear = 11),
            fundraiserCalculator = seed.fundraiserCalculator.copy(familyPickupSlotsCompleted = 7)
        )
        val decoded = FieldhouseSeedAndCodec.decodeFromJson(FieldhouseSeedAndCodec.encodeToJson(modified))
        assertEquals(11, decoded.commissionerRecognition.roundtablesAttendedThisYear)
        assertEquals(7, decoded.fundraiserCalculator.familyPickupSlotsCompleted)

        val monday = LocalDate.of(2026, 12, 21) // Monday -> Pack 358 configured for Mondays
        val insights = com.chadgeist.frontierfieldhouse.util.FieldhouseCoachingAndReport
            .computeScheduleInsights(decoded.units, decoded.contacts, monday)
        val pack358 = insights.first { it.unit.id == "pack-358" }
        assertEquals(0, pack358.daysUntilMeeting)
    }

    @Test
    fun v220ModulesAndSanitizedTemplateRoundTripCleanly() {
        val seed = FieldhouseSeedAndCodec.createSeedState()
        val thunderTs = 1797724800000L
        val sampleEntry = com.chadgeist.frontierfieldhouse.model.StationJudgeEntry(
            id = "st-user-raven",
            unitAndPatrolName = "Troop 377 • Raven Patrol",
            patrolMethodScore = 24,
            technicalSkillScore = 23,
            scoutSpiritScore = 24,
            safetyGearScore = 24,
            judgeNote = "Strong buddy checks"
        )
        val modified = seed.copy(
            profileOverride = seed.profileOverride.copy(name = "Andy Rimby", bsaId = "88888888"),
            units = seed.units.map {
                if (it.id == "pack-358") it.copy(corName = "Rev. Miller", calendarShared = false) else it
            },
            stationJudge = seed.stationJudge.copy(entries = listOf(sampleEntry)),
            fieldSafety = seed.fieldSafety.copy(
                lastThunderEpochMs = thunderTs,
                annualCampoutNights = 22,
                annualServiceHours = 165
            ),
            quartermasterDuty = seed.quartermasterDuty.copy(rotationOffset = 2)
        )

        val decoded = FieldhouseSeedAndCodec.decodeFromJson(FieldhouseSeedAndCodec.encodeToJson(modified))
        assertEquals("Andy Rimby", decoded.profileOverride.name)
        assertEquals(thunderTs, decoded.fieldSafety.lastThunderEpochMs)
        assertEquals(22, decoded.fieldSafety.annualCampoutNights)
        assertEquals(165, decoded.fieldSafety.annualServiceHours)
        assertEquals(2, decoded.quartermasterDuty.rotationOffset)
        val p358 = decoded.units.first { it.id == "pack-358" }
        assertEquals("Rev. Miller", p358.corName)
        assertFalse(p358.calendarShared)
        assertEquals(1, decoded.stationJudge.entries.size)
        assertEquals(95, decoded.stationJudge.entries.maxOf { it.totalScore })

        val sanitized = com.chadgeist.frontierfieldhouse.util.FieldhouseCoachingAndReport
            .buildSanitizedStarterTemplate(decoded)
        assertTrue(sanitized.contacts.isEmpty())
        assertEquals(0, sanitized.droppedYouthOutreach.totalContacted)
        assertTrue(sanitized.roundtable.commissionerPrivateNotes.isEmpty())
        assertTrue(sanitized.units.all { it.corName.isEmpty() })

        val assessment = com.chadgeist.frontierfieldhouse.util.FieldhouseCoachingAndReport
            .buildDetailedUnitAssessmentText(p358, 5, decoded.profileOverride)
        assertTrue(assessment.contains("30 / 60 / 90-DAY"))
        assertTrue(assessment.contains("Rev. Miller"))
    }

    @Test
    fun v300MergeBoilerplateAndStationQrTabulatorWork() {
        val base = FieldhouseSeedAndCodec.createSeedState()
        // v4.5.0 schemaVersion 3 clean slate has zero pre-seeded leaders, contacts, milestones, campaigns, or outreach counts
        assertEquals(3, base.schemaVersion)
        assertTrue(base.contacts.isEmpty())
        assertTrue(base.milestones.isEmpty())
        assertTrue(base.districtActivities.isEmpty())
        assertTrue(base.troopCampaigns.isEmpty())
        assertEquals(0, base.droppedYouthOutreach.totalContacted)
        assertTrue(base.units.all { it.leaders.isEmpty() && it.confidentialCoachingNote.isEmpty() })

        // Verify schemaVersion < 3 migration resets pre-seeded legacy state cleanly to schemaVersion 3 blank slate
        val legacyPreV3 = base.copy(
            schemaVersion = 2,
            frontierOnlyFilter = false,
            milestones = listOf(
                com.chadgeist.frontierfieldhouse.model.DistrictMilestone("ms-1", "Legacy Demo Milestone", "2026-12-21", "Commissioner", true)
            )
        )
        val upgradedV3 = FieldhouseSeedAndCodec.normalizeLegacyBoilerplate(legacyPreV3)
        assertEquals(3, upgradedV3.schemaVersion)
        assertEquals(false, upgradedV3.frontierOnlyFilter)
        assertTrue(upgradedV3.milestones.isEmpty())

        // Verify schemaVersion 3 normalizer preserves real user-added logs & milestones while stripping boilerplate
        val userV3 = base.copy(
            schemaVersion = 3,
            milestones = listOf(
                com.chadgeist.frontierfieldhouse.model.DistrictMilestone("ms-1", "Legacy Demo Milestone", "2026-12-21", "Commissioner", true),
                com.chadgeist.frontierfieldhouse.model.DistrictMilestone("ms-user-real", "My Manual Unit Visit", "2027-01-10", "Commissioner", true)
            ),
            contacts = listOf(
                com.chadgeist.frontierfieldhouse.model.UnitContactEntry(
                    id = "cnt-real-user-1",
                    unitId = "pack-358",
                    unitName = "Pack 358",
                    contactDate = "2026-12-20",
                    contactFormat = "In-Person Visit",
                    leadersSpokenWith = "Unit Leader",
                    strengthsObserved = "Real visit",
                    collaborativeGoals = "Real goal",
                    followUpAction = "Follow up",
                    followUpDueDate = "2027-01-05",
                    syncedToMyScouting = false,
                    createdAt = "2026-12-20T00:00:00Z",
                    updatedAt = "2026-12-20T00:00:00Z"
                )
            ),
            units = base.units.map { u ->
                if (u.id == "pack-307") {
                    u.copy(
                        meetingNight = "Weeknight Evening (Editable after check-in)",
                        leaders = listOf(
                            com.chadgeist.frontierfieldhouse.model.UnitLeader("p307-cm", "Cubmaster", "Cubmaster Slot (Tap Edit to set name)", "")
                        )
                    )
                } else u
            }
        )
        val normalized = FieldhouseSeedAndCodec.normalizeLegacyBoilerplate(userV3)
        assertEquals(3, normalized.schemaVersion)
        assertEquals(1, normalized.milestones.size)
        assertEquals("ms-user-real", normalized.milestones.first().id)
        assertEquals(1, normalized.contacts.size)
        assertEquals("cnt-real-user-1", normalized.contacts.first().id)
        val p307 = normalized.units.first { it.id == "pack-307" }
        assertEquals("Weeknight Evening", p307.meetingNight)
        assertEquals("", p307.leaders.first { it.id == "p307-cm" }.name)

        // Verify conflict-free per-entity cloud merge across two offline devices
        val deviceA = normalized.copy(
            updatedAt = "2026-12-19T01:00:00Z",
            units = normalized.units.map {
                if (it.id == "pack-307") it.copy(corName = "Pastor Dan", updatedAt = "2026-12-19T01:00:00Z") else it
            },
            contacts = listOf(
                com.chadgeist.frontierfieldhouse.model.UnitContactEntry(
                    id = "cnt-device-a",
                    unitId = "pack-307",
                    unitName = "Pack 307",
                    contactDate = "2026-12-19",
                    contactFormat = "In-Person Visit",
                    leadersSpokenWith = "Pastor Dan",
                    strengthsObserved = "Strong pack meeting",
                    collaborativeGoals = "Pinewood Derby prep",
                    followUpAction = "Send derby rules",
                    followUpDueDate = "2026-12-28",
                    syncedToMyScouting = false,
                    createdAt = "2026-12-19T01:00:00Z",
                    updatedAt = "2026-12-19T01:00:00Z"
                )
            ) + normalized.contacts
        )
        val deviceB = normalized.copy(
            updatedAt = "2026-12-19T02:00:00Z",
            units = normalized.units.map {
                if (it.id == "pack-333") it.copy(corName = "Chair Sarah", updatedAt = "2026-12-19T02:00:00Z") else it
            },
            contacts = listOf(
                com.chadgeist.frontierfieldhouse.model.UnitContactEntry(
                    id = "cnt-device-b",
                    unitId = "pack-333",
                    unitName = "Pack 333",
                    contactDate = "2026-12-19",
                    contactFormat = "Phone/Text",
                    leadersSpokenWith = "Chair Sarah",
                    strengthsObserved = "Blue & Gold planned",
                    collaborativeGoals = "AOL crossover",
                    followUpAction = "Confirm Troop visit",
                    followUpDueDate = "2026-12-30",
                    syncedToMyScouting = false,
                    createdAt = "2026-12-19T02:00:00Z",
                    updatedAt = "2026-12-19T02:00:00Z"
                )
            ) + normalized.contacts
        )

        val merged = FieldhouseSeedAndCodec.mergeWorkspaces(deviceA, deviceB)
        assertEquals("Pastor Dan", merged.units.first { it.id == "pack-307" }.corName)
        assertEquals("Chair Sarah", merged.units.first { it.id == "pack-333" }.corName)
        assertTrue(merged.contacts.any { it.id == "cnt-device-a" })
        assertTrue(merged.contacts.any { it.id == "cnt-device-b" })

        // Verify structured FFH1|STATION QR payload round-trip and Mayor multi-station standings
        val stationEntries = listOf(
            com.chadgeist.frontierfieldhouse.model.StationJudgeEntry(
                id = "s1-1",
                unitAndPatrolName = "Troop 377 • Raven Patrol",
                patrolMethodScore = 24,
                technicalSkillScore = 23,
                scoutSpiritScore = 24,
                safetyGearScore = 24,
                judgeNote = "Great teamwork"
            )
        )
        val testStationName = "Station 1 — Hypothermia Ridge"
        val qrPayload = FieldhouseSeedAndCodec.encodeStationQrPayload(
            testStationName,
            stationEntries
        )
        assertTrue(qrPayload.startsWith("FFH1|STATION|"))
        val parsed = FieldhouseSeedAndCodec.parseScannedStationQr(qrPayload)
        assertTrue(parsed != null)
        assertEquals(testStationName, parsed!!.first)
        assertEquals(1, parsed.second.size)

        val multiJudge = base.stationJudge.copy(
            activeStationName = testStationName,
            entries = stationEntries,
            multiStationScores = mapOf(
                "Station 2 — Ice Rescue" to listOf(
                    com.chadgeist.frontierfieldhouse.model.StationJudgeEntry(
                        id = "s2-1",
                        unitAndPatrolName = "Troop 377 • Raven Patrol",
                        patrolMethodScore = 22,
                        technicalSkillScore = 22,
                        scoutSpiritScore = 23,
                        safetyGearScore = 21,
                        judgeNote = "Fast throw bag"
                    )
                )
            )
        )
        val overall = FieldhouseSeedAndCodec.computeOverallDistrictStandings(multiJudge)
        val raven = overall.first { it.unitAndPatrolName.contains("Raven") }
        assertEquals(2, raven.stationsCompleted)
        assertEquals(95 + 88, raven.totalPoints)
    }

    @Test
    fun v310SparklinesAolSledBudgetAndWizardWork() {
        val base = FieldhouseSeedAndCodec.createSeedState()
        val p358 = base.units.first { it.id == "pack-358" }

        // 1. 90-Day Health Sparkline Clean Neutral Baseline (0.0 artificial delta) & Snapshot Recording
        val baselineHist = com.chadgeist.frontierfieldhouse.util.FieldhouseV310Logic.getEffectiveHealthHistory(p358)
        assertEquals(3, baselineHist.size)
        assertEquals(0.0, com.chadgeist.frontierfieldhouse.util.FieldhouseV310Logic.computeHealthTrendDelta(p358), 0.01)
        val boostedHealth = p358.health.copy(membership = 5, leadership = 5, program = 5, advancement = 5, renewalReadiness = 5)
        val updatedHist = com.chadgeist.frontierfieldhouse.util.FieldhouseV310Logic.recordHealthSnapshot(p358, boostedHealth)
        assertEquals(5.0, updatedHist.last().average, 0.01)

        // 2. Klondike Sled 25-pt Inspection (clean slate starts empty = 0; explicit 5x5pt checklist = 25)
        assertEquals(0, com.chadgeist.frontierfieldhouse.util.FieldhouseV310Logic.computeSledScore25(base.stationJudge.sledInspectionItems))
        val customSledItems = listOf(
            com.chadgeist.frontierfieldhouse.model.SledInspectionItem("sled-1", "Patrol First Aid Kit", 5, true),
            com.chadgeist.frontierfieldhouse.model.SledInspectionItem("sled-2", "Emergency Shelter Tarp & Poles", 5, true),
            com.chadgeist.frontierfieldhouse.model.SledInspectionItem("sled-3", "Throw Rope & Rescue Blanket", 5, true),
            com.chadgeist.frontierfieldhouse.model.SledInspectionItem("sled-4", "Compass, Map & Whistle", 5, true),
            com.chadgeist.frontierfieldhouse.model.SledInspectionItem("sled-5", "Dry Tinder, Water & Hot Drink Kit", 5, true)
        )
        assertEquals(25, com.chadgeist.frontierfieldhouse.util.FieldhouseV310Logic.computeSledScore25(customSledItems))
        val missingFirstAid = customSledItems.map {
            if (it.id == "sled-1") it.copy(checked = false) else it
        }
        assertEquals(20, com.chadgeist.frontierfieldhouse.util.FieldhouseV310Logic.computeSledScore25(missingFirstAid))

        // 3. Outing Cost & Grubmaster Splitter (explicit outing inputs: 12 youth + 4 adults = 16 headcount)
        val sampleOuting = base.outingCalculator.copy(
            youthCount = 12,
            registered21PlusLeaders = 3,
            additionalAdultDrivers = 1,
            campsiteFeeTotal = 120,
            grubmasterPerPersonBudget = 18,
            gasAndPropaneTotal = 65,
            programSuppliesTotal = 25,
            patrolCountForGrub = 3
        )
        val budget = com.chadgeist.frontierfieldhouse.util.FieldhouseV310Logic.computeOutingBudget(sampleOuting)
        assertEquals(16, budget.totalHeadcount)
        assertEquals(16 * 18, budget.grubTotal)
        assertTrue(budget.recommendedPerScoutFee >= 31)

        // 4. Interactive 2027 Policy Scenario Decision Wizard
        val daytimeFemaleNoFemaleAdult = com.chadgeist.frontierfieldhouse.util.FieldhouseV310Logic.evaluate2027Wizard(
            com.chadgeist.frontierfieldhouse.util.WizardInputsKt(
                scenario = "leadership",
                isOvernight = false,
                hasFemaleYouth = true,
                reg21LeadersNonMbc = 2,
                regFemale21Leaders = 0
            )
        )
        assertTrue(daytimeFemaleNoFemaleAdult.compliant)

        val overnightFemaleNoFemaleAdult = com.chadgeist.frontierfieldhouse.util.FieldhouseV310Logic.evaluate2027Wizard(
            com.chadgeist.frontierfieldhouse.util.WizardInputsKt(
                scenario = "leadership",
                isOvernight = true,
                hasFemaleYouth = true,
                reg21LeadersNonMbc = 2,
                regFemale21Leaders = 0
            )
        )
        assertFalse(overnightFemaleNoFemaleAdult.compliant)

        val mbcCode42Only = com.chadgeist.frontierfieldhouse.util.FieldhouseV310Logic.evaluate2027Wizard(
            com.chadgeist.frontierfieldhouse.util.WizardInputsKt(
                scenario = "leadership",
                reg21LeadersNonMbc = 1,
                countingMbcOnlyCode42 = true
            )
        )
        assertFalse(mbcCode42Only.compliant)

        val graceExpired2027 = com.chadgeist.frontierfieldhouse.util.FieldhouseV310Logic.evaluate2027Wizard(
            com.chadgeist.frontierfieldhouse.util.WizardInputsKt(
                scenario = "advancement",
                registrationInGraceWindow2027 = true
            )
        )
        assertFalse(graceExpired2027.compliant)

        // 5. Codec Round-Trip for v3.1.0 State
        val customTroops = listOf(
            com.chadgeist.frontierfieldhouse.model.FrontierTroopDirectoryEntry("tr-358", "Troop 358B", "", "", "", ""),
            com.chadgeist.frontierfieldhouse.model.FrontierTroopDirectoryEntry("tr-585", "Troop 585F", "", "", "", ""),
            com.chadgeist.frontierfieldhouse.model.FrontierTroopDirectoryEntry("tr-377", "Troop 377F", "", "", "", "")
        )
        val modified = base.copy(
            privacyBlurMode = true,
            aolCrossover = base.aolCrossover.copy(troopDirectory = customTroops),
            units = base.units.map { if (it.id == "pack-358") it.copy(health = boostedHealth, healthHistory = updatedHist) else it },
            stationJudge = base.stationJudge.copy(sledInspectionItems = missingFirstAid)
        )
        val roundTripped = FieldhouseSeedAndCodec.decodeFromJson(FieldhouseSeedAndCodec.encodeToJson(modified))
        assertTrue(roundTripped.privacyBlurMode)
        assertEquals(4, roundTripped.aolCrossover.packs.size)
        assertEquals(3, roundTripped.aolCrossover.troopDirectory.size)
        assertEquals(4, roundTripped.units.first { it.id == "pack-358" }.healthHistory.size)
        assertFalse(roundTripped.stationJudge.sledInspectionItems.first { it.id == "sled-1" }.checked)
    }

    @Test
    fun v340TwoLegCarpoolIcsScoutingYearGearQrAndWeatherWork() {
        val base = FieldhouseSeedAndCodec.createSeedState()

        // 1. Woggle-Style Two-Leg Carpool Split (Friday Outbound OK, Sunday Return Shortfall Caught!)
        val splitCarpool = OutingCalculatorState(
            outingName = "Klondike Weekend",
            isOvernight = true,
            youthCount = 6,
            femaleYouthAttending = false,
            registered21PlusLeaders = 2,
            registeredFemale21PlusLeaders = 0,
            additionalAdultDrivers = 0,
            vehicles = listOf(
                OutingVehicle("v1", "Chad Truck", 5, false, leg = "both"),
                OutingVehicle("v2", "Ryan SUV (Fri Drop-Off Only)", 5, false, leg = "outbound")
            )
        )
        val splitReport = FieldhouseDomainLogic.evaluateOutingCompliance(splitCarpool)
        assertTrue(splitReport.outboundCompliant)
        assertEquals(10, splitReport.outboundSeatbelts)
        assertFalse(splitReport.returnCompliant)
        assertEquals(5, splitReport.returnSeatbelts)
        assertFalse(splitReport.allCompliant)

        // Adding a Sunday Return pickup vehicle resolves the Sunday shortfall
        val balancedCarpool = splitCarpool.copy(
            vehicles = splitCarpool.vehicles + OutingVehicle("v3", "Jenna Van (Sun Pickup)", 5, false, leg = "return")
        )
        val balancedReport = FieldhouseDomainLogic.evaluateOutingCompliance(balancedCarpool)
        assertTrue(balancedReport.outboundCompliant)
        assertTrue(balancedReport.returnCompliant)
        assertTrue(balancedReport.allCompliant)

        // 2. .ics Calendar Feed Importer (Unfolds lines, classifies Frontier/Troop 377, strips ATTENDEE PII)
        val sampleIcs = """
            BEGIN:VCALENDAR
            VERSION:2.0
            BEGIN:VEVENT
            DTSTART:20270123T080000Z
            SUMMARY:Frontier District Klondike
              Derby 2027
            LOCATION:Hawk Mountain Scout Reservation
            ATTENDEE;CN=Youth Name:mailto:private@example.com
            END:VEVENT
            BEGIN:VEVENT
            DTSTART;VALUE=DATE:20270208
            SUMMARY:Troop 377 Krispy Kreme Sorting Morning
            LOCATION:Birdsboro Staging Hall
            END:VEVENT
            END:VCALENDAR
        """.trimIndent()

        val parsedIcs = com.chadgeist.frontierfieldhouse.util.FieldhouseV340Logic.parseIcsCalendarEvents(sampleIcs)
        assertEquals(2, parsedIcs.size)
        assertEquals("2027-01-23", parsedIcs[0].date)
        assertEquals("Frontier District Klondike Derby 2027", parsedIcs[0].title)
        assertTrue(parsedIcs[0].isFrontier)
        assertEquals("Troop 377", parsedIcs[1].category)

        val (mergedMs, addedCount) = com.chadgeist.frontierfieldhouse.util.FieldhouseV340Logic
            .mergeImportedMilestones(base.milestones, parsedIcs)
        assertTrue(addedCount >= 1)
        // Re-importing the exact same .ics deduplicates cleanly
        val (_, secondAdded) = com.chadgeist.frontierfieldhouse.util.FieldhouseV340Logic
            .mergeImportedMilestones(mergedMs, parsedIcs)
        assertEquals(0, secondAdded)

        // 3. National Scouting-Year (Jun 1 – May 31) vs. Calendar-Year Contact Window
        val sampleContact = com.chadgeist.frontierfieldhouse.model.UnitContactEntry(
            id = "c-base",
            unitId = "pack-358",
            unitName = "Pack 358",
            contactDate = "2026-10-12",
            contactFormat = "In-Person Visit",
            leadersSpokenWith = "Terence Wade",
            strengthsObserved = "Strong den program",
            collaborativeGoals = "AOL visit",
            followUpAction = "Check in",
            followUpDueDate = "2026-11-01",
            syncedToMyScouting = true,
            createdAt = "2026-10-12T00:00:00Z",
            updatedAt = "2026-10-12T00:00:00Z"
        )
        val contactsSample = listOf(
            sampleContact.copy(id = "c-may", contactDate = "2026-05-15"),
            sampleContact.copy(id = "c-oct", contactDate = "2026-10-12"),
            sampleContact.copy(id = "c-feb27", contactDate = "2027-02-10")
        )
        val scoutingWin = com.chadgeist.frontierfieldhouse.util.FieldhouseV340Logic
            .getActiveYearWindow(contactsSample, useScoutingYear = true)
        assertEquals("2026-06-01", scoutingWin.startDate)
        assertEquals("2027-05-31", scoutingWin.endDate)
        assertFalse(com.chadgeist.frontierfieldhouse.util.FieldhouseV340Logic.isContactInActiveWindow("2026-05-15", scoutingWin))
        assertTrue(com.chadgeist.frontierfieldhouse.util.FieldhouseV340Logic.isContactInActiveWindow("2026-10-12", scoutingWin))
        assertTrue(com.chadgeist.frontierfieldhouse.util.FieldhouseV340Logic.isContactInActiveWindow("2027-02-10", scoutingWin))

        // 4. GearLog-Style QR Chuckbox/Tent Tag Codec Round-Trip + JSON Persistence
        val chuckbox = com.chadgeist.frontierfieldhouse.model.QuartermasterGearItem(
            id = "qm-chuck-1",
            label = "Patrol Chuckbox #1",
            category = "Commissary",
            status = "Packed Ready",
            assignedPatrol = "Raven Patrol"
        )
        val gearQr = com.chadgeist.frontierfieldhouse.util.FieldhouseV340Logic.encodeGearQrPayload(chuckbox)
        assertTrue(gearQr.startsWith("FFH1|GEAR|"))
        val decodedGear = com.chadgeist.frontierfieldhouse.util.FieldhouseV340Logic.parseScannedGearQr(gearQr)
        assertTrue(decodedGear != null)
        assertEquals(chuckbox.id, decodedGear!!.id)

        // 5. Wind-Chill & Offline NOAA Astronomical Sunset Sanity Check + Full Codec Round-Trip
        assertTrue(com.chadgeist.frontierfieldhouse.util.FieldhouseV340Logic.computeWindChillF(24, 18) < 20)
        val hmsrSunset = com.chadgeist.frontierfieldhouse.util.FieldhouseV340Logic.computeLocalSunsetLabel(
            40.6350, -76.0280, LocalDate.of(2026, 12, 19)
        )
        assertTrue(hmsrSunset.isNotBlank())

        val v340State = base.copy(
            milestones = mergedMs,
            outingCalculator = balancedCarpool,
            commissionerRecognition = base.commissionerRecognition.copy(useScoutingYear = true),
            quartermasterDuty = base.quartermasterDuty.copy(
                gearItems = listOf(chuckbox) + base.quartermasterDuty.gearItems
            )
        )
        val roundTripped = FieldhouseSeedAndCodec.decodeFromJson(FieldhouseSeedAndCodec.encodeToJson(v340State))
        assertTrue(roundTripped.commissionerRecognition.useScoutingYear)
        assertEquals("outbound", roundTripped.outingCalculator.vehicles[1].leg)
        assertEquals("return", roundTripped.outingCalculator.vehicles[2].leg)
        assertEquals("Raven Patrol", roundTripped.quartermasterDuty.gearItems.first().assignedPatrol)
        assertEquals(mergedMs.size, roundTripped.milestones.size)
    }

    @Test
    fun v350UtmGridExecutiveMatrixAndTrailOpsRoundTripWork() {
        val base = FieldhouseSeedAndCodec.createSeedState()

        // 1. Offline WGS84 -> UTM Topographic Grid & 911 Dispatch Brief (HMSR Parade Field: 40.6350, -76.0280 -> Zone 18T)
        val utm = com.chadgeist.frontierfieldhouse.util.FieldhouseV350Logic.latLonToUtmGrid(40.6350, -76.0280)
        assertTrue(utm.startsWith("18T "))
        assertTrue(utm.contains("E "))
        assertTrue(utm.endsWith("N"))
        val hmsrWp = base.trailFieldOps.waypoints.first { it.id == "wp-hmsr-parade" }
        val geoUri = com.chadgeist.frontierfieldhouse.util.FieldhouseV350Logic.buildGeoQrUri(hmsrWp)
        assertTrue(geoUri.startsWith("geo:40.63500,-76.02800?q="))
        val brief911 = com.chadgeist.frontierfieldhouse.util.FieldhouseV350Logic.build911DispatchBrief(
            hmsrWp,
            base.fieldSafety.nearestMedicalFacility,
            base.fieldSafety.councilEmergencyContact
        )
        assertTrue(brief911.contains("18T "))
        assertTrue(brief911.contains("911 / CAMPMASTER LOCATION DISPATCH"))

        // 2. 6-Unit Executive Matrix & CSV Export
        val win = com.chadgeist.frontierfieldhouse.util.FieldhouseV340Logic.getActiveYearWindow(base.contacts, false)
        val matrixRows = com.chadgeist.frontierfieldhouse.util.FieldhouseV350Logic
            .buildSixUnitMatrixRows(base.units, base.contacts, win)
        assertEquals(6, matrixRows.size)
        val csv = com.chadgeist.frontierfieldhouse.util.FieldhouseV350Logic
            .buildSixUnitMatrixCsv(matrixRows, win.pillLabel)
        assertTrue(csv.contains("Pack 358"))
        assertTrue(csv.contains("Troop 585"))

        // 3. TrailFieldOpsStateKt JSON Codec & Merge Round-Trip
        val customWp = com.chadgeist.frontierfieldhouse.model.FieldWaypointKt(
            id = "wp-custom-ridge",
            label = "Pinnacle Overlook Trailhead",
            lat = 40.6123,
            lon = -75.9891,
            elevationFt = 1480,
            accuracyMeters = 4,
            note = "Blue Blaze junction"
        )
        val updatedOps = base.trailFieldOps.copy(
            activeWaypointId = customWp.id,
            waypoints = listOf(customWp) + base.trailFieldOps.waypoints,
            selectedMinuteId = "min-bridge",
            activeShakedownSeason = "summer",
            checkedShakedownIds = mapOf("sm-partc" to true, "sm-bottle" to true),
            checkedLntIds = mapOf("lnt-fire" to true, "lnt-trash" to true, "lnt-hitch" to true),
            lastLntClearanceStamp = "2026-12-20 10:15"
        )
        val encoded = FieldhouseSeedAndCodec.encodeToJson(base.copy(trailFieldOps = updatedOps))
        val decoded = FieldhouseSeedAndCodec.decodeFromJson(encoded)
        assertEquals("wp-custom-ridge", decoded.trailFieldOps.activeWaypointId)
        assertEquals("Pinnacle Overlook Trailhead", decoded.trailFieldOps.waypoints.first().label)
        assertEquals("min-bridge", decoded.trailFieldOps.selectedMinuteId)
        assertEquals("summer", decoded.trailFieldOps.activeShakedownSeason)
        assertTrue(decoded.trailFieldOps.checkedShakedownIds["sm-partc"] == true)
        assertTrue(decoded.trailFieldOps.checkedLntIds["lnt-hitch"] == true)
        assertEquals("2026-12-20 10:15", decoded.trailFieldOps.lastLntClearanceStamp)
    }

    @Test
    fun v360FieldCommandAndZeroPiiCsvSuiteWorks() {
        val base = FieldhouseSeedAndCodec.createSeedState()
        assertEquals(
            "Christ Lutheran Church, 325 Covered Bridge Rd, Oley, PA 19547",
            base.roundtable.location
        )
        val migratedVenue = FieldhouseSeedAndCodec.normalizeLegacyBoilerplate(
            base.copy(roundtable = base.roundtable.copy(location = "Frontier District Roundtable • 2nd Wednesday"))
        )
        assertEquals(
            "Christ Lutheran Church, 325 Covered Bridge Rd, Oley, PA 19547",
            migratedVenue.roundtable.location
        )

        // 0. Clean Real-Data Baseline verification on v3.6.0 defaults
        assertEquals(0, base.fieldCommandV360.rtAttendingUnitIds.size)
        assertEquals(0, base.fieldCommandV360.deActionQueue.size)
        assertEquals(0, base.fieldCommandV360.cashBox.startingFloatDollars)
        assertEquals(0, base.fieldCommandV360.cashBox.extraDozensLoaded)
        assertEquals(0, base.fieldCommandV360.cashBox.cashCollectedDollars)
        assertEquals(0, base.fieldCommandV360.commissary.groceryItems.size)
        assertEquals(0, com.chadgeist.frontierfieldhouse.util.FieldhouseV360Logic.computeExpirationRadarAlerts(base.units, "Chad D. Geist").size)

        // 1. my.scouting CSV Importer syncs adult Key-3 & strips youth PII in RAM
        val sampleCsv = """
            Unit,Member Type,Position,Full Name,YPT Expiration,Position Trained,Email,Phone,Charter Expiration
            Pack 307,Adult,Cubmaster,"Alex Rivera",01/15/2027,Yes,alex@example.org,610-555-0101,02/28/2027
            Pack 307,Youth,Youth Member,"Secret Youth One",,,youth1@example.org,610-555-9999,02/28/2027
            Pack 307,Youth,Cub Scout,"Secret Youth Two",,,youth2@example.org,610-555-9998,02/28/2027
            Troop 358,Adult,Scoutmaster,"Terence Wade",2027-08-20,Yes,terence@example.org,610-555-0158,2028-02-28
        """.trimIndent()

        val csvRes = com.chadgeist.frontierfieldhouse.util.FieldhouseV360Logic.parseMyScoutingCsvToUnits(
            csvText = sampleCsv,
            existingUnits = base.units,
            todayIso = "2026-12-20"
        )
        assertEquals(2, csvRes.adultsImportedOrUpdated)
        assertEquals(2, csvRes.youthRowsCountedAndStripped)
        val p307 = csvRes.updatedUnits.first { it.id == "pack-307" }
        assertEquals("Alex Rivera", p307.leaders.first { it.role.contains("Cubmaster") }.name)
        assertEquals("2027-01-15", p307.leaders.first { it.role.contains("Cubmaster") }.yptExpiresOn)
        assertEquals(2, p307.youthMemberCount)
        assertEquals("2027-02-28", p307.charterExpiresOn)
        // Confirm zero youth names entered leader array or serialized JSON
        val serializedAfterCsv = FieldhouseSeedAndCodec.encodeToJson(base.copy(units = csvRes.updatedUnits))
        assertTrue(!serializedAfterCsv.contains("Secret Youth"))

        // 2. 60-Day Renewal & YPT Radar catches Jan 15 YPT (26d) but ignores Aug 2027 YPT
        val alerts = com.chadgeist.frontierfieldhouse.util.FieldhouseV360Logic.computeExpirationRadarAlerts(
            units = csvRes.updatedUnits,
            commissionerName = "Chad D. Geist",
            today = LocalDate.parse("2026-12-20")
        )
        assertTrue(alerts.any { it.subjectLabel.contains("Alex Rivera") && it.severity == "critical-30d" })
        assertTrue(alerts.none { it.subjectLabel.contains("Terence Wade") })

        // 3. Roundtable Roll-Call 1-Tap Batch Contact Logger
        val rtContacts = com.chadgeist.frontierfieldhouse.util.FieldhouseV360Logic.buildRoundtableRollCallContacts(
            units = csvRes.updatedUnits,
            attendingUnitIds = listOf("pack-307", "troop-358"),
            existingContacts = emptyList(),
            meetingDateIso = "2027-01-13",
            workshopTopic = "2027 Winter Klondike Prep"
        )
        assertEquals(2, rtContacts.size)
        assertEquals("District Event", rtContacts.first().contactFormat)

        // 4. Fundraiser Cash Box & Treasurer Math
        val box = com.chadgeist.frontierfieldhouse.model.FundraiserCashBoxStateKt(
            startingFloatDollars = 100,
            donutPricePerDozen = 14,
            coffeePricePerBag = 15,
            extraDozensLoaded = 10,
            extraDozensSold = 4,
            extraBagsLoaded = 8,
            extraBagsSold = 2,
            cashCollectedDollars = 86,
            digitalVenmoChecksDollars = 45,
            supplyReceiptsDollars = 16
        )
        val boxSummary = com.chadgeist.frontierfieldhouse.util.FieldhouseV360Logic.computeFundraiserCashBoxSummary(box)
        assertEquals(6, boxSummary.extraDozensRemaining)
        assertEquals(6, boxSummary.extraBagsRemaining)
        assertEquals(86, boxSummary.walkUpComputedSales)
        assertEquals(170, boxSummary.expectedCashInBox)
        assertEquals(115, boxSummary.netTreasurerDeposit)

        // 5. HMSR Bell Clock & Campus Compass Bearing
        val bellEval = com.chadgeist.frontierfieldhouse.util.FieldhouseV360Logic.evaluateActiveHmsrBell(
            base.fieldCommandV360.hmsrBells,
            java.time.LocalTime.of(8, 25)
        )
        assertEquals("08:00", bellEval.currentBell?.time24)
        assertEquals("09:00", bellEval.nextBell?.time24)
        assertEquals(35, bellEval.minutesUntilNext)

        val bearing = com.chadgeist.frontierfieldhouse.util.FieldhouseV360Logic.computeCompassBearingAndDistance(
            40.6350, -76.0280, 40.6368, -76.0249
        )
        assertTrue(bearing.distanceYards in 250..450)
        assertTrue(bearing.bearingDeg in 30..75)

        // 6. Full FieldCommandV360StateKt JSON Round-Trip
        val customV360 = base.fieldCommandV360.copy(
            rtAttendingUnitIds = listOf("pack-307", "pack-358"),
            deActionQueue = listOf(
                com.chadgeist.frontierfieldhouse.model.DistrictDeActionItemKt(
                    id = "deq-1",
                    unitLabel = "Pack 358",
                    question = "Roster sync check",
                    resolved = false,
                    createdAt = "2027-01-13T23:59:00Z"
                )
            ),
            shortTermCampChecks = mapOf("stc-admin" to true, "stc-twodeep" to true),
            cashBox = box
        )
        val enc360 = FieldhouseSeedAndCodec.encodeToJson(
            base.copy(
                units = csvRes.updatedUnits,
                contacts = rtContacts.mapIndexed { idx, c -> if (idx == 0) c.copy(followUpAction = "Send flyer", followUpCompleted = true) else c },
                fieldCommandV360 = customV360
            )
        )
        val dec360 = FieldhouseSeedAndCodec.decodeFromJson(enc360)
        assertEquals(listOf("pack-307", "pack-358"), dec360.fieldCommandV360.rtAttendingUnitIds)
        assertEquals(1, dec360.fieldCommandV360.deActionQueue.size)
        assertEquals(100, dec360.fieldCommandV360.cashBox.startingFloatDollars)
        assertTrue(dec360.fieldCommandV360.shortTermCampChecks["stc-admin"] == true)
        assertTrue(dec360.contacts.first().followUpCompleted)
        assertEquals("610-555-0101", dec360.units.first { it.id == "pack-307" }.leaders.first().phone)
    }

    @Test
    fun v370WinterCutoverPacingAndKlondikeSuiteWorks() {
        val base = FieldhouseSeedAndCodec.createSeedState()
        assertEquals("full", base.fieldOpsV370.viewDensity)
        assertEquals(5, com.chadgeist.frontierfieldhouse.util.FieldhouseV370Logic.VERIFIED_FRONTIER_2027_DIRECTORY.size)

        // 1. NWS Wind Chill formula verification (20°F at 15 mph -> ~6°F warning; 10°F at 20 mph -> ~-9°F extreme)
        val cold = com.chadgeist.frontierfieldhouse.util.FieldhouseV370Logic.evaluateColdExposureProtocol(20, 15)
        assertTrue(cold.windChillF in 4..8)
        assertEquals("warning", com.chadgeist.frontierfieldhouse.util.FieldhouseV370Logic.evaluateColdExposureProtocol(15, 15).tier)
        assertEquals("extreme", com.chadgeist.frontierfieldhouse.util.FieldhouseV370Logic.evaluateColdExposureProtocol(10, 20).tier)

        // 2. 2027 Annual Service Plan Grid counts paired 358 co-visits
        val sample2027Contacts = listOf(
            com.chadgeist.frontierfieldhouse.model.UnitContactEntry(
                id = "c1", unitId = "pack-358", unitName = "Pack 358", contactDate = "2027-01-20",
                contactFormat = "In-Person Visit", leadersSpokenWith = "Terence Wade",
                strengthsObserved = "Strong den program", collaborativeGoals = "Blue & Gold",
                followUpAction = "", followUpDueDate = "", syncedToMyScouting = false,
                createdAt = "2027-01-20T00:00:00Z", updatedAt = "2027-01-20T00:00:00Z"
            ),
            com.chadgeist.frontierfieldhouse.model.UnitContactEntry(
                id = "c2", unitId = "troop-358", unitName = "Troop 358", contactDate = "2027-01-20",
                contactFormat = "In-Person Visit", leadersSpokenWith = "William Lander",
                strengthsObserved = "Klondike prep", collaborativeGoals = "Crossover",
                followUpAction = "", followUpDueDate = "", syncedToMyScouting = false,
                createdAt = "2027-01-20T00:00:00Z", updatedAt = "2027-01-20T00:00:00Z"
            )
        )
        val grid = com.chadgeist.frontierfieldhouse.util.FieldhouseV370Logic.compute2027AnnualServiceGrid(
            base.units, sample2027Contacts, base.fieldOpsV370.plannedVisitMonths2027
        )
        assertEquals(2, grid.totalLogged2027)
        assertEquals(1, grid.pairedVisitsLogged2027)

        // 3. Adult Driver Manifest 1-on-1 conflict detection (1 adult + 1 youth = conflict; 1 adult + 2 youth = pass)
        val badFleet = listOf(
            com.chadgeist.frontierfieldhouse.model.WinterDriverManifestRowKt(
                id = "d1", driverName = "Chad Geist", vehicleLabel = "SUV",
                youthSeatsAssigned = 1, adultCountInVehicle = 1
            )
        )
        assertTrue(com.chadgeist.frontierfieldhouse.util.FieldhouseV370Logic.evaluateDriverManifestSafety(badFleet).hasOneOnOneConflict)

        val goodFleet = listOf(
            com.chadgeist.frontierfieldhouse.model.WinterDriverManifestRowKt(
                id = "d2", driverName = "Chad Geist", vehicleLabel = "SUV",
                youthSeatsAssigned = 3, adultCountInVehicle = 1
            )
        )
        assertTrue(!com.chadgeist.frontierfieldhouse.util.FieldhouseV370Logic.evaluateDriverManifestSafety(goodFleet).hasOneOnOneConflict)

        // 4. Full FieldOpsV370StateKt JSON Round-Trip
        val updatedV370 = base.fieldOpsV370.copy(
            viewDensity = "compact",
            pinnedCardIds = listOf("v370-cutover", "v370-feb8-shifts"),
            cutoverChecksByUnit = mapOf(
                "pack-358" to com.chadgeist.frontierfieldhouse.model.UnitCutoverChecksKt(
                    graceRosterCleared = true,
                    key3YptVerified = true,
                    gtss2027Shared = true,
                    gtaGrandfatheringBriefed = true
                )
            ),
            klondikeTempF = 18,
            klondikeWindMph = 16,
            okpikCheckedIds = mapOf("okpik-clean-dry" to true, "okpik-pad" to true),
            driverManifest = goodFleet
        )
        val encoded = FieldhouseSeedAndCodec.encodeToJson(base.copy(fieldOpsV370 = updatedV370))
        val decoded = FieldhouseSeedAndCodec.decodeFromJson(encoded)
        assertEquals("compact", decoded.fieldOpsV370.viewDensity)
        assertEquals(4, decoded.fieldOpsV370.cutoverChecksByUnit["pack-358"]?.completedCount)
        assertEquals(18, decoded.fieldOpsV370.klondikeTempF)
        assertTrue(decoded.fieldOpsV370.okpikCheckedIds["okpik-pad"] == true)
        assertEquals(1, decoded.fieldOpsV370.driverManifest.size)
    }

    @Test
    fun v380DreambeansBridgeAndMorningBrewWorks() {
        val base = FieldhouseSeedAndCodec.createSeedState()
        assertEquals("geisty3@gmail.com", base.dreambeansBridge.digestRecipientEmail)

        // 1. Finite 3-Bean Morning Brew generates exactly 3 Scouting stories
        val beans = com.chadgeist.frontierfieldhouse.util.FieldhouseV380DreambeansLogic.brewMorningScoutingBeans(
            state = base,
            todayIso = "2026-12-24"
        )
        assertEquals(3, beans.size)
        assertTrue(beans[1].story.contains("Christ Lutheran Church"))

        // 2. Outbound Gmail signal digest contains zero youth PII guardrail & Frontier context
        val (subj, body) = com.chadgeist.frontierfieldhouse.util.FieldhouseV380DreambeansLogic.buildOutboundDreambeansSignalDigest(
            state = base,
            todayIso = "2026-12-24"
        )
        assertTrue(subj.contains("Dreambeans Scouting Signal"))
        assertTrue(body.contains("zero youth personal data"))
        assertTrue(body.contains("Christ Lutheran Church"))

        // 3. Incoming Share-Sheet capture & JSON round-trip persistence
        val caught = com.chadgeist.frontierfieldhouse.util.FieldhouseV380DreambeansLogic.createCapturedBeanFromShare(
            rawTitle = "Winter Campfire Ember Story",
            rawText = "Great 3-minute analogy connecting dry tinder preparation to Patrol Leader Council planning.",
            sourceLabel = "Shared via Pixel Share Sheet",
            nowIso = "2026-12-24T07:30:00Z"
        )
        assertTrue(caught != null)

        val updatedBridge = base.dreambeansBridge.copy(
            lastBrewReadDate = "2026-12-24",
            brewShuffleSeed = 2,
            deckExpanded = false,
            capturedBeans = listOf(caught!!)
        )
        val encoded = FieldhouseSeedAndCodec.encodeToJson(base.copy(dreambeansBridge = updatedBridge))
        val decoded = FieldhouseSeedAndCodec.decodeFromJson(encoded)
        assertEquals("2026-12-24", decoded.dreambeansBridge.lastBrewReadDate)
        assertEquals(2, decoded.dreambeansBridge.brewShuffleSeed)
        assertEquals(false, decoded.dreambeansBridge.deckExpanded)
        assertEquals(1, decoded.dreambeansBridge.capturedBeans.size)
        assertEquals("Winter Campfire Ember Story", decoded.dreambeansBridge.capturedBeans.first().title)
    }

    @Test
    fun v390FlagshipVoiceMapEcosystemAndForecastSuiteWorks() {
        val base = FieldhouseSeedAndCodec.createSeedState()

        // 1. Hands-Free Drive-Home Voice Debrief -> Paired 358 + Leader Matching + Relative Friday Date
        val unitsWithTestLeaders = base.units.map { u ->
            if (u.id == "pack-358") {
                u.copy(
                    leaders = listOf(
                        com.chadgeist.frontierfieldhouse.model.UnitLeader("l1", "Cubmaster", "Terence Wade", ""),
                        com.chadgeist.frontierfieldhouse.model.UnitLeader("l2", "Committee Chair", "William Lander", "")
                    )
                )
            } else u
        }
        val voice = com.chadgeist.frontierfieldhouse.util.FieldhouseV390FlagshipLogic.parseVoiceDebriefToContactDraft(
            transcript = "Visited Pack and Troop 358 tonight, spoke with Terence and William. Den energy was awesome; planning Blue & Gold crossover; follow up Friday with 2027 GTSS sheet.",
            units = unitsWithTestLeaders,
            defaultUnitId = "pack-307",
            todayIso = "2026-12-24" // Thursday -> next Friday is 2026-12-25
        )
        assertEquals("paired-358", voice.unitTarget)
        assertTrue(voice.leadersSpokenWith.contains("Terence Wade"))
        assertTrue(voice.leadersSpokenWith.contains("William Lander"))
        assertTrue(voice.collaborativeGoals.lowercase().contains("planning"))
        assertEquals("2026-12-25", voice.followUpDueDate)

        // 2. Unit Momentum Forecast ranks all 6 units cleanly (0..100)
        val forecasts = com.chadgeist.frontierfieldhouse.util.FieldhouseV390FlagshipLogic.computeUnitMomentumForecasts(
            state = base,
            todayIso = "2026-12-24"
        )
        assertEquals(6, forecasts.size)
        assertTrue(forecasts.all { it.score100 in 15..100 })
        assertTrue(forecasts.first().score100 <= forecasts.last().score100)

        // 3. Offline HMSR Tactical Map Projection & QR Pin Round-Trip
        val paradeProj = com.chadgeist.frontierfieldhouse.util.FieldhouseV390FlagshipLogic.projectHmsrLatLonToCanvas(
            40.6350,
            -76.0280
        )
        assertTrue(paradeProj.insideBounds)
        assertTrue(paradeProj.xPct in 20f..80f)
        assertTrue(paradeProj.yPct in 20f..80f)

        assertEquals(1, base.flagshipV390.hmsrStationPins.size)
        val testPins = base.flagshipV390.hmsrStationPins + listOf(
            com.chadgeist.frontierfieldhouse.model.HmsrTacticalStationPinKt(
                id = "pin-st3",
                code = "ST-3",
                title = "Hypothermia Ridge",
                lat = 40.6378,
                lon = -76.0242,
                status = "Open",
                patrolQueueCount = 0,
                leadNote = "Test pin"
            ),
            com.chadgeist.frontierfieldhouse.model.HmsrTacticalStationPinKt(
                id = "pin-st5",
                code = "ST-5",
                title = "Bear Bag & Knot Relay",
                lat = 40.6334,
                lon = -76.0264,
                status = "Open",
                patrolQueueCount = 0,
                leadNote = "Test pin"
            )
        )
        val mapQr = com.chadgeist.frontierfieldhouse.util.FieldhouseV390FlagshipLogic.encodeHmsrMapPinsQr(
            testPins
        )
        assertTrue(mapQr.startsWith("FFH1|HMSRMAP|"))
        val decodedPins = com.chadgeist.frontierfieldhouse.util.FieldhouseV390FlagshipLogic.parseScannedHmsrMapPinsQr(mapQr)
        assertTrue(decodedPins != null)
        assertEquals(3, decodedPins!!.size)
        assertEquals("ST-3", decodedPins[1].code)

        // 4. Cross-App Ecosystem Packet Round-Trip (Frontier Activities Hub & Geist Command Center)
        val actPacket = com.chadgeist.frontierfieldhouse.util.FieldhouseV390FlagshipLogic.buildFrontierActivitiesHandoffPacket(base)
        assertTrue(actPacket.startsWith("FFH1|ECOSYSTEM|ACTIVITIES|"))
        val parsedAct = com.chadgeist.frontierfieldhouse.util.FieldhouseV390FlagshipLogic.parseIncomingEcosystemPacket(actPacket)
        assertTrue(parsedAct != null)
        assertEquals("ACTIVITIES", parsedAct!!.targetChannel)
        assertTrue(parsedAct.summaryLines.isNotEmpty())

        val cmdPacket = com.chadgeist.frontierfieldhouse.util.FieldhouseV390FlagshipLogic.buildGeistCommandCenterHandoffPacket(base)
        assertTrue(cmdPacket.startsWith("FFH1|ECOSYSTEM|COMMAND|"))
        val parsedCmd = com.chadgeist.frontierfieldhouse.util.FieldhouseV390FlagshipLogic.parseIncomingEcosystemPacket(cmdPacket)
        assertTrue(parsedCmd != null)
        assertEquals("COMMAND", parsedCmd!!.targetChannel)

        // 5. Confidentiality-Safe Shareable HTML Visual Brief NEVER leaks confidentialCoachingNote
        val secretNote = "TOP_SECRET_PRIVATE_COACHING_STRUGGLE_DO_NOT_LEAK"
        val secretState = base.copy(
            units = base.units.map {
                if (it.id == "pack-358") it.copy(confidentialCoachingNote = secretNote) else it
            },
            troopCampaigns = listOf(
                com.chadgeist.frontierfieldhouse.model.TroopEventCampaign(
                    id = "camp-test",
                    title = "Winter Fundraiser",
                    status = "Active",
                    keyDateLabel = "Feb 8, 2027",
                    cutoffNote = "",
                    sortingAndDeliveryPlan = "Staging Hall",
                    summaryNotes = "",
                    collaborators = listOf("Jenna Savitsky", "Chad Geist"),
                    targetUnitsOrGoal = "Troop 377",
                    currentProgressLabel = "Active",
                    checklist = emptyList()
                )
            )
        )
        val htmlBrief = com.chadgeist.frontierfieldhouse.util.FieldhouseV390FlagshipLogic.buildShareableVisualBriefHtml(
            state = secretState,
            templateId = "unit-key3-2027-sheet",
            targetUnitId = "pack-358",
            todayIso = "2026-12-24"
        )
        assertTrue(htmlBrief.html.contains("<!DOCTYPE html>"))
        assertTrue(htmlBrief.html.contains("Pack 358"))
        assertFalse(htmlBrief.html.contains(secretNote))
        assertFalse(htmlBrief.plainSummary.contains(secretNote))

        // 6. Role-Separated Committee-Night Packets (6:15 DC Huddle vs Troop 377 Committee)
        val dcPacket = com.chadgeist.frontierfieldhouse.util.FieldhouseV390FlagshipLogic.buildDistrictCommissionerHuddlePacket(
            secretState,
            "2026-12-24"
        )
        assertTrue(dcPacket.contains("Andy Rimby"))
        assertTrue(dcPacket.contains("Abby Wertman"))
        assertFalse(dcPacket.contains(secretNote))

        val t377Packet = com.chadgeist.frontierfieldhouse.util.FieldhouseV390FlagshipLogic.buildTroop377CommitteeNightPacket(
            secretState,
            "2026-12-24"
        )
        assertTrue(t377Packet.contains("TROOP 377 COMMITTEE NIGHT"))
        assertTrue(t377Packet.contains("Jenna Savitsky"))
        assertFalse(t377Packet.contains("Dropped-Youth"))

        // 7. Full FlagshipV390StateKt JSON Codec Round-Trip
        val customV390 = base.flagshipV390.copy(
            selectedMapPinId = "pin-st5",
            lastVoiceTranscript = "Checked in with Devin on 585 winter calendar.",
            lastEcosystemSyncStamp = "2026-12-24",
            hmsrStationPins = testPins.map {
                if (it.id == "pin-st5") it.copy(status = "Active Patrol", patrolQueueCount = 2) else it
            }
        )
        val roundTripped = FieldhouseSeedAndCodec.decodeFromJson(
            FieldhouseSeedAndCodec.encodeToJson(base.copy(flagshipV390 = customV390))
        )
        assertEquals("pin-st5", roundTripped.flagshipV390.selectedMapPinId)
        assertEquals("Checked in with Devin on 585 winter calendar.", roundTripped.flagshipV390.lastVoiceTranscript)
        assertEquals("2026-12-24", roundTripped.flagshipV390.lastEcosystemSyncStamp)
        val st5 = roundTripped.flagshipV390.hmsrStationPins.first { it.id == "pin-st5" }
        assertEquals("Active Patrol", st5.status)
        assertEquals(2, st5.patrolQueueCount)
    }

    @Test
    fun v400MajorPlatformMissionVaultUspMayorAutopilotAndRefereeWorks() {
        val base = FieldhouseSeedAndCodec.createSeedState()

        // 1. Mission Mode Cockpit generates 3 role-prioritized tiles across all 5 modes
        com.chadgeist.frontierfieldhouse.util.FieldhouseV400PlatformLogic.MISSION_MODES.forEach { mode ->
            val modeState = base.copy(
                platformV400 = base.platformV400.copy(missionMode = mode.id)
            )
            val tiles = com.chadgeist.frontierfieldhouse.util.FieldhouseV400PlatformLogic.buildMissionCockpitTiles(
                modeState,
                "2026-12-24"
            )
            assertEquals(3, tiles.size)
        }

        // 2. Commissioner Vault deterministic cross-platform FNV-1a PIN hash & Time-Machine Checkpoint Diff
        val pinHash = com.chadgeist.frontierfieldhouse.util.FieldhouseV400PlatformLogic.hashVaultPin("2027")
        assertTrue(pinHash.startsWith("fnv1a:"))
        assertEquals(14, pinHash.length)
        assertTrue(com.chadgeist.frontierfieldhouse.util.FieldhouseV400PlatformLogic.verifyVaultPin("2027", pinHash))
        assertFalse(com.chadgeist.frontierfieldhouse.util.FieldhouseV400PlatformLogic.verifyVaultPin("9999", pinHash))

        val cp = com.chadgeist.frontierfieldhouse.util.FieldhouseV400PlatformLogic.createFieldCheckpoint(
            base,
            "Jan 1 Cutover Baseline",
            "2026-12-24T12:00:00Z"
        )
        val afterOneContact = base.copy(
            contacts = listOf(
                com.chadgeist.frontierfieldhouse.model.UnitContactEntry(
                    id = "c-v4",
                    unitId = "pack-358",
                    unitName = "Pack 358",
                    contactDate = "2026-12-24",
                    contactFormat = "In-Person Visit",
                    leadersSpokenWith = "Terence Wade",
                    strengthsObserved = "Strong den energy",
                    collaborativeGoals = "Spring AOL visit",
                    followUpAction = "Check in",
                    followUpDueDate = "2027-01-10",
                    syncedToMyScouting = false,
                    createdAt = "2026-12-24T12:05:00Z",
                    updatedAt = "2026-12-24T12:05:00Z"
                )
            )
        )
        val diff = com.chadgeist.frontierfieldhouse.util.FieldhouseV400PlatformLogic.computeCheckpointDiff(
            afterOneContact,
            cp,
            "2026-12-24"
        )
        assertEquals(1, diff.contactsDelta)
        assertEquals(1, diff.unitsUnder25Delta)

        // 3. Unit Service Plan Co-Builder & Confidentiality Guardrail (NEVER leaks confidentialCoachingNote)
        val secretStruggle = "CONFIDENTIAL_INTERNAL_COMMITTEE_CONFLICT_NEVER_SHARE"
        val p358 = base.units.first { it.id == "pack-358" }.copy(confidentialCoachingNote = secretStruggle)
        val tpl = com.chadgeist.frontierfieldhouse.util.FieldhouseV400PlatformLogic.USP_COACHING_TEMPLATES.first {
            it.id == "usp-tpl-aol-crossover"
        }
        val uspGoal = com.chadgeist.frontierfieldhouse.util.FieldhouseV400PlatformLogic.createUspGoalFromTemplate(
            p358,
            tpl,
            "2027-03-01",
            "2026-12-24T12:00:00Z"
        )
        val myScoutingUsp = com.chadgeist.frontierfieldhouse.util.FieldhouseV400PlatformLogic.formatUnitServicePlanForMyScouting(
            p358,
            listOf(uspGoal),
            base,
            "2026-12-24"
        )
        val key3Usp = com.chadgeist.frontierfieldhouse.util.FieldhouseV400PlatformLogic.formatKey3UnitGoalSheet(
            p358,
            listOf(uspGoal),
            base
        )
        assertTrue(myScoutingUsp.contains("Arrow of Light"))
        assertFalse(myScoutingUsp.contains(secretStruggle))
        assertFalse(key3Usp.contains(secretStruggle))

        // 4. Mayor HQ Race Control 3-Tier Tie-Breaker & HTML Award Certificate
        val tiedJudge = base.stationJudge.copy(
            entries = listOf(
                com.chadgeist.frontierfieldhouse.model.StationJudgeEntry(
                    id = "e1", unitAndPatrolName = "Troop 358 Wolf",
                    patrolMethodScore = 22, technicalSkillScore = 25, scoutSpiritScore = 23, safetyGearScore = 20 // 90 total, 23 spirit
                ),
                com.chadgeist.frontierfieldhouse.model.StationJudgeEntry(
                    id = "e2", unitAndPatrolName = "Troop 377 Raven",
                    patrolMethodScore = 21, technicalSkillScore = 24, scoutSpiritScore = 25, safetyGearScore = 20 // 90 total, 25 spirit -> wins tie-break #1!
                )
            )
        )
        val raceRows = com.chadgeist.frontierfieldhouse.util.FieldhouseV400PlatformLogic.computeMayorHqRaceStandings(
            base.copy(stationJudge = tiedJudge)
        )
        assertEquals(2, raceRows.size)
        assertEquals("Troop 377 Raven", raceRows[0].unitAndPatrolName)
        assertEquals(1, raceRows[0].rank)
        assertTrue(raceRows[1].tieBreakReason.contains("Scout Spirit"))

        val cert = com.chadgeist.frontierfieldhouse.util.FieldhouseV400PlatformLogic.buildPatrolAwardCertificateHtml(
            "2027 Frontier Klondike Derby",
            raceRows[0],
            base,
            "2027-01-16"
        )
        assertTrue(cert.html.contains("1st Place Gold Sled Honor"))
        assertTrue(cert.html.contains("Troop 377 Raven"))

        // 5. Troop 377 Outing Lifecycle Autopilot catches "Needs Repair / Wet" carry-forward gear
        val wetGearState = base.copy(
            quartermasterDuty = base.quartermasterDuty.copy(
                gearItems = listOf(
                    com.chadgeist.frontierfieldhouse.model.QuartermasterGearItem(
                        id = "qm-tent-1",
                        label = "Patrol Tent #1",
                        category = "Shelter",
                        status = "Needs Repair / Wet",
                        assignedPatrol = "Troop 377"
                    )
                )
            )
        )
        val lifecycle = com.chadgeist.frontierfieldhouse.util.FieldhouseV400PlatformLogic.evaluateTroop377OutingLifecycle(wetGearState)
        assertEquals(1, lifecycle.carryForwardRepairs.size)
        assertTrue(lifecycle.readinessPct in 0..100)

        // 6. Interactive 2027 Tenting/Truddy Matrix & GTA 7.0.4.3 Grandfathering Referee
        val tentVerdict = com.chadgeist.frontierfieldhouse.util.FieldhouseV400PlatformLogic.evaluateYouthTentingAndBuddyMatrix(
            com.chadgeist.frontierfieldhouse.util.FieldhouseV400PlatformLogic.TentingAndBuddyMatrixInputKt(
                maleAge10to11 = 2,
                femaleAge10to11 = 1,
                adultLeadersAndParents = 3,
                tentCapacityPerYouthTent = 2
            )
        )
        assertEquals(1, tentVerdict.maleYouthTents)
        assertEquals(1, tentVerdict.femaleYouthTents)
        assertEquals(3, tentVerdict.separateAdultTents)
        assertEquals(1, tentVerdict.mixedGenderTruddiesOf3)
        assertEquals(0, tentVerdict.isolatedYouthCount)
        assertTrue(tentVerdict.compliant)

        val blockedGrace = com.chadgeist.frontierfieldhouse.util.FieldhouseV400PlatformLogic.evaluateGta2027GrandfatheringReferee(
            com.chadgeist.frontierfieldhouse.util.FieldhouseV400PlatformLogic.Gta2027RefereeInputKt(
                itemType = "Rank Advancement",
                workStartedBeforeJan1_2027 = true,
                registrationCurrentlyActiveUnexpired = false
            )
        )
        assertEquals("blocked-unregistered", blockedGrace.status)

        val grandfatheredMb = com.chadgeist.frontierfieldhouse.util.FieldhouseV400PlatformLogic.evaluateGta2027GrandfatheringReferee(
            com.chadgeist.frontierfieldhouse.util.FieldhouseV400PlatformLogic.Gta2027RefereeInputKt(
                itemType = "Merit Badge",
                workStartedBeforeJan1_2027 = true,
                registrationCurrentlyActiveUnexpired = true
            )
        )
        assertEquals("grandfathered-2026", grandfatheredMb.status)

        // 7. Full PlatformV400StateKt JSON Codec Round-Trip
        val customV400 = com.chadgeist.frontierfieldhouse.model.PlatformV400StateKt(
            missionMode = "hmsr-klondike-command",
            vaultPinHash = pinHash,
            vaultAutoLockConfidential = true,
            checkpoints = listOf(cp),
            unitServicePlanGoals = listOf(uspGoal),
            patrolTrailAccountability = listOf(
                com.chadgeist.frontierfieldhouse.model.PatrolTrailCheckInKt(
                    patrolName = "Troop 377 Raven",
                    clearedStationCodes = listOf("ST-1", "ST-2"),
                    lastSeenHHMM = "10:30"
                )
            ),
            klondikeRotationStartedEpochMs = 1798000000000L
        )
        val decodedV400 = FieldhouseSeedAndCodec.decodeFromJson(
            FieldhouseSeedAndCodec.encodeToJson(base.copy(platformV400 = customV400))
        ).platformV400
        assertEquals("hmsr-klondike-command", decodedV400.missionMode)
        assertEquals(pinHash, decodedV400.vaultPinHash)
        assertEquals(1, decodedV400.checkpoints.size)
        assertEquals(1, decodedV400.unitServicePlanGoals.size)
        assertEquals(listOf("ST-1", "ST-2"), decodedV400.patrolTrailAccountability.first().clearedStationCodes)
        assertEquals(1798000000000L, decodedV400.klondikeRotationStartedEpochMs)
    }

    @Test
    fun v410Frontier44UnitDirectoryHybridProducerAwardSpotterAndCrossoverWorks() {
        val base = FieldhouseSeedAndCodec.createSeedState()

        // 1. Verify exact 44 Frontier District (District 05) units: 18 Packs + 26 Troops/0022
        val all44 = com.chadgeist.frontierfieldhouse.util.FieldhouseV410DistrictLogic.FRONTIER_DISTRICT_44_UNITS
        assertEquals(44, all44.size)
        val packs = all44.filter { it.program == "Pack" }
        val troops = all44.filter { it.program == "Troop" }
        assertEquals(18, packs.size)
        assertEquals(26, troops.size)
        assertTrue(packs.any { it.designation == "101F" && it.modelTag == "Family (F)" })
        assertTrue(packs.any { it.designation == "358B" && it.isChadsAssignedSix })
        assertTrue(troops.any { it.designation == "377F" && it.isTroop377Home && it.modelTag == "Family (F)" })
        assertTrue(troops.any { it.designation == "101G" && it.modelTag == "Girls (G)" })
        assertTrue(troops.any { it.designation == "0022" && it.modelTag == "Crew / 0022" })

        // 2. Clean real-data baseline on v4.1.0 defaults
        assertEquals(0, base.districtOpsV410.rtPresentUnitCodes.size)
        assertEquals(0, base.districtOpsV410.troop377Jan31EarlyBirdCount)
        assertEquals(0, base.districtOpsV410.volunteerRecognitionLog.size)

        // 3. Roll-Call % & 3+ Month Absence Outreach Queue
        val customV410 = base.districtOpsV410.copy(
            rtPresentUnitCodes = listOf("P-307F", "P-333F", "T-377F", "T-0022"),
            rtAttendanceHistoryByMonth = mapOf(
                "2026-10" to listOf("P-307F", "T-377F"),
                "2026-11" to listOf("P-333F", "T-377F"),
                "2026-12" to listOf("P-358B", "T-377F")
            ),
            spotlightUnitCode = "P-307F",
            spotlightWinNote = "Hosted winter STEM hike",
            scoutQuestStationHostCodes = listOf("T-377F", "T-529B"),
            scoutQuestAolPackCodes = listOf("P-333F"),
            troop377Jan31EarlyBirdCount = 6,
            volunteerRecognitionLog = listOf(
                com.chadgeist.frontierfieldhouse.model.VolunteerRecognitionSpotEntryKt(
                    id = "spot-1",
                    date = "2026-12-24",
                    adultVolunteerName = "Al Tomaselli",
                    unitCode = "Troop 503F",
                    awardTrack = "Frontiersman Award",
                    citationNote = "Stepped up to coordinate Scout Quest & District Activities",
                    updatedAt = "2026-12-24T19:00:00Z"
                )
            )
        )
        val metrics = com.chadgeist.frontierfieldhouse.util.FieldhouseV410DistrictLogic.computeFrontierRollCallMetrics(customV410)
        assertEquals(4, metrics.presentCount)
        assertEquals(2, metrics.presentPacksCount)
        assertEquals(2, metrics.presentTroopsCount)
        assertTrue(metrics.missingThreePlusMonthsCodes.contains("P-101F"))
        assertFalse(metrics.missingThreePlusMonthsCodes.contains("P-307F"))

        // 4. AOL Matchmaker, Hybrid FB Live Post, UC Relay, Award Packet & Troop 377F Welcome HTML
        val secretNote410 = "SECRET_PRIVATE_COACHING_410_DO_NOT_LEAK"
        val stateWith410 = base.copy(
            districtOpsV410 = customV410,
            units = base.units.mapIndexed { idx, u ->
                if (idx == 0) u.copy(confidentialCoachingNote = secretNote410) else u
            }
        )
        val resolved = com.chadgeist.frontierfieldhouse.util.FieldhouseV410DistrictLogic.getResolvedFrontier44Units(stateWith410)
        val matchCard = com.chadgeist.frontierfieldhouse.util.FieldhouseV410DistrictLogic.buildAolAndFamilyMatchSheetText(
            resolved,
            listOf("T-377F", "T-307F", "T-529B"),
            "Spring AOL Crossover"
        )
        assertTrue(matchCard.contains("Troop 377F"))
        assertTrue(matchCard.contains("Zero Youth PII"))

        val fbPost = com.chadgeist.frontierfieldhouse.util.FieldhouseV410DistrictLogic.buildHybridFacebookLiveStreamPost(stateWith410)
        assertTrue(fbPost.contains("Pack 307F — Hosted winter STEM hike"))
        assertTrue(fbPost.contains("Christ Lutheran Church"))

        val nomPkt = com.chadgeist.frontierfieldhouse.util.FieldhouseV410DistrictLogic.buildVolunteerNominationPacketText(customV410.volunteerRecognitionLog)
        assertTrue(nomPkt.contains("FRONTIERSMAN AWARD (1)"))
        assertTrue(nomPkt.contains("Al Tomaselli"))

        val welcomeHtml = com.chadgeist.frontierfieldhouse.util.FieldhouseV410DistrictLogic.buildTroop377WelcomePocketHtml(stateWith410)
        assertTrue(welcomeHtml.contains("Welcome to Troop 377F!"))
        assertFalse(welcomeHtml.contains(secretNote410))

        // 5. Full JSON Encode/Decode & Workspace Merge Round-Trip
        val decoded = FieldhouseSeedAndCodec.decodeFromJson(FieldhouseSeedAndCodec.encodeToJson(stateWith410))
        assertEquals(listOf("P-307F", "P-333F", "T-377F", "T-0022"), decoded.districtOpsV410.rtPresentUnitCodes)
        assertEquals(6, decoded.districtOpsV410.troop377Jan31EarlyBirdCount)
        assertEquals(1, decoded.districtOpsV410.volunteerRecognitionLog.size)
        assertEquals("Al Tomaselli", decoded.districtOpsV410.volunteerRecognitionLog.first().adultVolunteerName)
        assertEquals(3, decoded.districtOpsV410.rtAttendanceHistoryByMonth.size)
    }

    @Test
    fun v420PhoneWearSyncBridgeSnapshotAndIncomingWatchActionsWork() {
        val base = FieldhouseSeedAndCodec.createSeedState()

        // 1. Phone -> Pixel Watch 4 Snapshot JSON contains all 6 units, 16 HMSR bells, and readiness %
        val snapJson = com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge.buildWatchSnapshotJson(
            state = base,
            today = LocalDate.of(2026, 12, 24),
            phoneLabel = "Pixel 10 Pro XL"
        )
        val snapObj = org.json.JSONObject(snapJson)
        assertEquals(6, snapObj.getJSONArray("units").length())
        assertEquals(16, snapObj.getJSONArray("hmsrBells").length())
        assertEquals("Pixel 10 Pro XL", snapObj.getString("connectedPhoneName"))

        // 2. Watch -> Phone 30:00 GTSS Thunder Hold Reset
        val thunderAct = org.json.JSONObject().apply {
            put("id", "wact-1")
            put("type", "THUNDER_HOLD_RESET")
            put("payload", org.json.JSONObject().put("epochMs", 1_800_123_000_000L))
        }
        val (afterThunder, _, mutated1) = com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge
            .applyWatchActionToState(base, thunderAct, null)
        assertTrue(mutated1)
        assertEquals(1_800_123_000_000L, afterThunder.fieldSafety.lastThunderEpochMs)

        // 3. Watch -> Phone 15-Second Wrist Voice Contact Debrief
        val voiceAct = org.json.JSONObject().apply {
            put("id", "wact-2")
            put("type", "VOICE_CONTACT_DEBRIEF")
            put(
                "payload",
                org.json.JSONObject()
                    .put("unitId", "pack-358")
                    .put("transcript", "Visited Pack 358 with Terence Wade and William Lander; strong AOL den momentum")
                    .put("contactDate", "2026-12-24")
            )
        }
        val (afterVoice, _, mutated2) = com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge
            .applyWatchActionToState(afterThunder, voiceAct, null)
        assertTrue(mutated2)
        assertEquals(base.contacts.size + 1, afterVoice.contacts.size)
        assertTrue(afterVoice.contacts.first().strengthsObserved.contains("[Pixel Watch 4]"))

        // 4. Watch -> Phone 44-Unit Oley RT Roll-Call Toggle + Trail Check-In + Station Score
        val rtAct = org.json.JSONObject().apply {
            put("id", "wact-3")
            put("type", "TOGGLE_RT_ROLLCALL")
            put("payload", org.json.JSONObject().put("unitCode", "T-0022").put("present", true))
        }
        val (afterRt, _, _) = com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge
            .applyWatchActionToState(afterVoice, rtAct, null)
        assertTrue(afterRt.districtOpsV410.rtPresentUnitCodes.contains("T-0022"))

        val trailAct = org.json.JSONObject().apply {
            put("id", "wact-4")
            put("type", "PATROL_TRAIL_CHECKIN")
            put(
                "payload",
                org.json.JSONObject()
                    .put("patrolName", "Troop 377F • Patrol")
                    .put("stationCode", "ST-3")
                    .put("cleared", true)
                    .put("hhmm", "10:42")
            )
        }
        val (afterTrail, _, _) = com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge
            .applyWatchActionToState(afterRt, trailAct, null)
        assertTrue(
            afterTrail.platformV400.patrolTrailAccountability
                .first { it.patrolName == "Troop 377F • Patrol" }
                .clearedStationCodes.contains("ST-3")
        )

        val scoreAct = org.json.JSONObject().apply {
            put("id", "wact-5")
            put("type", "STATION_JUDGE_SCORE")
            put(
                "payload",
                org.json.JSONObject()
                    .put("stationName", "Hypothermia Ridge")
                    .put("patrolName", "Troop 377F • Patrol")
                    .put("patrolMethod", 24)
                    .put("techSkill", 23)
                    .put("spirit", 25)
                    .put("safetyGear", 24)
            )
        }
        val (afterScore, _, _) = com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge
            .applyWatchActionToState(afterTrail, scoreAct, null)
        assertEquals(96, afterScore.stationJudge.entries.first().totalScore)

        // v4.2.1: Multi-APK release asset separation (Phone OTA picks pixel10.apk; Watch Beam picks pixelwatch4.apk)
        val releaseAssets = org.json.JSONArray().apply {
            put(
                org.json.JSONObject()
                    .put("name", "FrontierFieldhouse-pixelwatch4.apk")
                    .put("browser_download_url", "https://example.com/FrontierFieldhouse-pixelwatch4.apk")
            )
            put(
                org.json.JSONObject()
                    .put("name", "FrontierFieldhouse-pixel10.apk")
                    .put("browser_download_url", "https://example.com/FrontierFieldhouse-pixel10.apk")
            )
        }
        assertEquals(
            "https://example.com/FrontierFieldhouse-pixel10.apk",
            com.chadgeist.frontierfieldhouse.network.AppUpdater.selectPhoneApkUrlFromAssets(releaseAssets)
        )
        assertEquals(
            "https://example.com/FrontierFieldhouse-pixelwatch4.apk",
            com.chadgeist.frontierfieldhouse.network.AppUpdater.selectWatchApkUrlFromAssets(releaseAssets)
        )

        val beamReqAct = org.json.JSONObject().apply {
            put("id", "wact-beam-1")
            put("type", "REQUEST_WATCH_APK_BEAM")
            put("watchVersion", "4.2.0")
            put("payload", org.json.JSONObject().put("watchVersion", "4.2.0"))
        }
        val (_, beamSummary, beamMutated) = com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge
            .applyWatchActionToState(afterScore, beamReqAct, null)
        org.junit.Assert.assertFalse(beamMutated)
        assertTrue(beamSummary.contains("OTA APK beam"))
    }

    @Test
    fun v430CommandSuiteAndWatchTailgateWork() {
        val base = FieldhouseSeedAndCodec.createSeedState()

        // 1. Jan 1, 2027 COR Triage brief never leaks confidentialCoachingNote
        val secretMarker = "CONFIDENTIAL_DO_NOT_LEAK_430"
        val withSecret = base.copy(
            units = base.units.mapIndexed { idx, u ->
                if (idx == 0) u.copy(confidentialCoachingNote = secretMarker) else u
            }
        )
        val corBrief = com.chadgeist.frontierfieldhouse.util.FieldhouseV430CommandLogic
            .buildJan1CorCutoverBriefForDistrict(withSecret, java.time.LocalDate.of(2026, 12, 25))
        org.junit.Assert.assertFalse(corBrief.contains(secretMarker))
        assertTrue(corBrief.contains("7 day(s)"))

        // 2. 2027 Policy Simulator: Scouts BSA parent tenting STOP, Cub parent PASS, MBC-only excluded, E-scooter STOP
        val sbsaParentTent = com.chadgeist.frontierfieldhouse.util.FieldhouseV430CommandLogic
            .evaluateTentingScenario2027("Scouts BSA", true, true, true, 14, 13, false)
        assertEquals("STOP", sbsaParentTent.level)

        val cubParentTent = com.chadgeist.frontierfieldhouse.util.FieldhouseV430CommandLogic
            .evaluateTentingScenario2027("Cub Scouts", true, true, true, 9, 9, false)
        assertEquals("PASS", cubParentTent.level)

        val mbcExcluded = com.chadgeist.frontierfieldhouse.util.FieldhouseV430CommandLogic
            .evaluateLeadershipAndActivityScenario2027(2, 1, false, false, false, false)
        assertEquals("STOP", mbcExcluded.level)

        val daytimeFemalePass = com.chadgeist.frontierfieldhouse.util.FieldhouseV430CommandLogic
            .evaluateLeadershipAndActivityScenario2027(2, 0, false, true, false, false)
        assertEquals("PASS", daytimeFemalePass.level)

        val eScooterStop = com.chadgeist.frontierfieldhouse.util.FieldhouseV430CommandLogic
            .evaluateLeadershipAndActivityScenario2027(3, 0, false, false, true, true)
        assertEquals("STOP", eScooterStop.level)

        // 3. Offline NOAA Daylight Almanac (Winter EST vs Summer EDT at HMSR) & Manual .ICS
        val hmsrJan = com.chadgeist.frontierfieldhouse.util.FieldhouseV430CommandLogic
            .computeOfflineDaylightAlmanac("hmsr", "2027-01-16")
        val hmsrJul = com.chadgeist.frontierfieldhouse.util.FieldhouseV430CommandLogic
            .computeOfflineDaylightAlmanac("hmsr", "2027-07-15")
        org.junit.Assert.assertFalse(hmsrJan.isDst)
        assertTrue(hmsrJul.isDst)
        assertTrue(hmsrJul.totalDaylightMinutes > hmsrJan.totalDaylightMinutes + 240)

        val ics = com.chadgeist.frontierfieldhouse.util.FieldhouseV430CommandLogic.buildManualSingleEventIcs(
            uidSuffix = "oley-rt",
            title = "Frontier District Roundtable",
            dateIso = "2027-01-13",
            startHHMM = "18:15",
            endHHMM = "20:30",
            location = "Christ Lutheran Church, Oley",
            description = "Monthly RT"
        )
        assertTrue(ics.contains("DTSTART:20270113T181500"))

        // 4. Pixel Watch 4 TOGGLE_DELIVERY_BAY_STATUS action + FieldOpsV430StateKt JSON round-trip
        val bayAct = org.json.JSONObject().apply {
            put("id", "wact-bay-a")
            put("type", "TOGGLE_DELIVERY_BAY_STATUS")
            put(
                "payload",
                org.json.JSONObject()
                    .put("bayId", "bay-a")
                    .put("sortedReady", true)
                    .put("pickedUpComplete", true)
            )
        }
        val (afterBay, _, bayMutated) = com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge
            .applyWatchActionToState(base, bayAct, null)
        assertTrue(bayMutated)
        assertTrue(afterBay.fieldOpsV430.deliveryDayBays.first { it.id == "bay-a" }.pickedUpComplete)

        val decoded430 = FieldhouseSeedAndCodec.decodeFromJson(FieldhouseSeedAndCodec.encodeToJson(afterBay))
        assertTrue(decoded430.fieldOpsV430.deliveryDayBays.first { it.id == "bay-a" }.pickedUpComplete)
    }

    @Test
    fun v450CleanSlateAndGmailCalendarSyncParserWorks() {
        val base = FieldhouseSeedAndCodec.createSeedState()
        assertEquals(3, base.schemaVersion)
        assertTrue(base.units.all { it.leaders.isEmpty() && it.meetingNight.isEmpty() && it.charteredOrg.isEmpty() })
        assertTrue(base.districtActivities.isEmpty())
        assertTrue(base.troopCampaigns.isEmpty())
        assertTrue(base.fieldOpsV430.deliveryDayBays.isEmpty())
        assertTrue(base.fieldOpsV430.rtTopicPollOptions.isEmpty())

        // Parse pasted/shared Gmail thread for Pack 307 Cubmaster -> imports Contact + Key-3 Leader with zero youth PII
        val gmailSample = """
            From: Sarah Jenkins <sarah.jenkins@example.org>
            Subject: Pack 307 Cubmaster Update — Blue & Gold Planning
            Date: 2027-01-14
            Hi Chad, our committee meets Tuesday evening to finalize AOL crossover dates.
        """.trimIndent()

        val parsed = com.chadgeist.frontierfieldhouse.util.FieldhouseGmailCalendarSync
            .parseGmailMessageText(gmailSample, "2027-01-14")
        assertTrue(parsed != null)
        assertEquals("pack-307", parsed!!.matchedUnitId)
        assertEquals("Sarah Jenkins", parsed.senderName)
        assertEquals("sarah.jenkins@example.org", parsed.senderEmail)
        assertEquals("Cubmaster", parsed.inferredRole)
        assertEquals("unit-contact", parsed.suggestedTarget)

        val updated = com.chadgeist.frontierfieldhouse.util.FieldhouseGmailCalendarSync
            .applyGmailCandidateToState(
                state = base,
                candidate = parsed,
                target = parsed.suggestedTarget,
                targetUnitId = "pack-307"
            )
        assertEquals(1, updated.contacts.size)
        assertEquals("pack-307", updated.contacts.first().unitId)
        val p307 = updated.units.first { it.id == "pack-307" }
        assertEquals(1, p307.leaders.size)
        assertEquals("Sarah Jenkins", p307.leaders.first().name)
        assertEquals("Cubmaster", p307.leaders.first().role)
    }

    @Test
    fun v460OfficialMyScoutingSixUnitMetricsRoundTripAndExportsWork() {
        val base = FieldhouseSeedAndCodec.createSeedState()
        // 1. All 6 units start 100% blank (0/6 entered) with zero fake metrics
        assertTrue(base.units.all { it.unitMetrics.enteredCount == 0 && it.unitMetrics.compactSummary() == "— (0/6)" })

        // 2. Enter real my.scouting 6-column metrics on Pack 358 and verify JSON round-trip
        val updatedUnits = base.units.map { u ->
            if (u.id == "pack-358") {
                u.copy(
                    confidentialCoachingNote = "PRIVATE COACHING SECRET",
                    youthMemberCount = 24,
                    unitMetrics = com.chadgeist.frontierfieldhouse.model.OfficialUnitMetricsKt(
                        training = "85%",
                        size = "24",
                        growth = "+12%",
                        advancementsLeadership = "74%",
                        outdoorSuperActivity = "Yes",
                        retention = "88%"
                    )
                )
            } else u
        }
        val stateWithMetrics = base.copy(units = updatedUnits)
        val encoded = FieldhouseSeedAndCodec.encodeToJson(stateWithMetrics)
        val decoded = FieldhouseSeedAndCodec.decodeFromJson(encoded)
        val p358 = decoded.units.first { it.id == "pack-358" }
        assertEquals(6, p358.unitMetrics.enteredCount)
        assertEquals("85%", p358.unitMetrics.training)
        assertEquals("24", p358.unitMetrics.size)
        assertEquals("+12%", p358.unitMetrics.growth)
        assertEquals("74%", p358.unitMetrics.advancementsLeadership)
        assertEquals("Yes", p358.unitMetrics.outdoorSuperActivity)
        assertEquals("88%", p358.unitMetrics.retention)

        // 3. Matrix CSV, Detailed Unit Assessment, and Unit Service Plan output the 6 official metrics & never leak confidentialCoachingNote
        val window = com.chadgeist.frontierfieldhouse.util.FieldhouseV340Logic.getActiveYearWindow(decoded.contacts, false)
        val rows = com.chadgeist.frontierfieldhouse.util.FieldhouseV350Logic.buildSixUnitMatrixRows(decoded.units, decoded.contacts, window)
        val csv = com.chadgeist.frontierfieldhouse.util.FieldhouseV350Logic.buildSixUnitMatrixCsv(rows, window.pillLabel)
        assertTrue(csv.contains("Training,Size,Growth,Advancements_Leadership,Outdoor_SuperActivity,Retention"))
        assertTrue(csv.contains("\"85%\",\"24\",\"+12%\",\"74%\",\"Yes\",\"88%\""))
        org.junit.Assert.assertFalse(csv.contains("PRIVATE COACHING SECRET"))

        val assessment = com.chadgeist.frontierfieldhouse.util.FieldhouseCoachingAndReport
            .buildDetailedUnitAssessmentText(p358, 2, decoded.profileOverride)
        assertTrue(assessment.contains("OFFICIAL MY.SCOUTING UNIT METRICS (6/6 Entered)"))
        assertTrue(assessment.contains("Advancements / Leadership: 74%"))
        assertTrue(assessment.contains("Outdoor / Super Activity: Yes"))
        assertTrue(assessment.contains("Retention: 88%"))
        org.junit.Assert.assertFalse(assessment.contains("PRIVATE COACHING SECRET"))

        val usp = com.chadgeist.frontierfieldhouse.util.FieldhouseV400PlatformLogic
            .formatUnitServicePlanForMyScouting(p358, emptyList(), decoded, "2027-01-15")
        assertTrue(usp.contains("Official my.scouting Unit Metrics:"))
        assertTrue(usp.contains("Retention: 88%"))
        org.junit.Assert.assertFalse(usp.contains("PRIVATE COACHING SECRET"))
    }

    @Test
    fun v470Wave1OnboardingMetricsParserSnapshotsDedupQueueAndSelectiveClearWork() {
        val base = FieldhouseSeedAndCodec.createSeedState()

        // 1. Wave 1 Item 1: 1-Paste my.scouting Unit Metrics Parser (TSV row, Stacked DOM block, Inline Label: Value)
        val (tsvParsed, tsvCount) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic
            .parsePastedMyScoutingMetrics("Pack 358\t79%\t19\t+8%\t72%\tNo\t84%")
        assertEquals(6, tsvCount)
        assertEquals("79%", tsvParsed.training)
        assertEquals("19", tsvParsed.size)
        assertEquals("+8%", tsvParsed.growth)
        assertEquals("72%", tsvParsed.advancementsLeadership)
        assertEquals("No", tsvParsed.outdoorSuperActivity)
        assertEquals("84%", tsvParsed.retention)

        val stackedBlock = """
            Training ⓘ
            85%
            Size ⓘ
            24
            Growth ⓘ
            +14%
            Advancements / Leadership ⓘ
            78%
            Outdoor / Super Activity ⓘ
            Yes
            Retention
            90%
        """.trimIndent()
        val (stackedParsed, stackedCount) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic
            .parsePastedMyScoutingMetrics(stackedBlock)
        assertEquals(6, stackedCount)
        assertEquals("85%", stackedParsed.training)
        assertEquals("24", stackedParsed.size)
        assertEquals("Yes", stackedParsed.outdoorSuperActivity)
        assertEquals("90%", stackedParsed.retention)

        val (inlineParsed, inlineCount) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic
            .parsePastedMyScoutingMetrics("Training: 91% | Size: 27 | Retention: 93%")
        assertEquals(3, inlineCount)
        assertEquals("91%", inlineParsed.training)
        assertEquals("27", inlineParsed.size)
        assertEquals("93%", inlineParsed.retention)

        // 2. Wave 1 Item 2: Dated my.scouting Snapshots & Real Delta Arrows + JSON Round-Trip
        var p358 = base.units.first { it.id == "pack-358" }.copy(unitMetrics = tsvParsed, youthMemberCount = 19)
        p358 = p358.copy(
            unitMetricsHistory = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic
                .stampUnitMetricsSnapshot(p358, recordedDate = "2026-12-01", note = "Dec Baseline")
        )
        p358 = p358.copy(unitMetrics = stackedParsed, youthMemberCount = 24)
        p358 = p358.copy(
            unitMetricsHistory = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic
                .stampUnitMetricsSnapshot(p358, recordedDate = "2027-01-05", note = "Jan Update")
        )
        val deltas = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic.computeUnitMetricDeltas(p358)
        assertEquals("↑ +6%", deltas["training"]?.deltaLabel)
        assertEquals("↑ +5", deltas["size"]?.deltaLabel)
        assertEquals("No → Yes", deltas["outdoorSuperActivity"]?.deltaLabel)
        assertEquals("↑ +6%", deltas["retention"]?.deltaLabel)

        // 3. Wave 1 Item 5 & 6: Gmail Trusted Leader Memory, Smart Deduplication & Unsynced Paste Queue
        val gmailRaw = """
            From: Terence Wade <twade358@example.org>
            Subject: Pack 358 Committee Update
            Date: 2027-01-10
            Hi Chad, confirming our January committee goals and crossover planning.
        """.trimIndent()
        val gmailCand = com.chadgeist.frontierfieldhouse.util.FieldhouseGmailCalendarSync
            .parseGmailMessageText(gmailRaw, "2027-01-10")!!
        var stateAfterSync = base.copy(
            units = base.units.map { if (it.id == "pack-358") p358 else it }
        )
        stateAfterSync = com.chadgeist.frontierfieldhouse.util.FieldhouseGmailCalendarSync
            .applyGmailCandidateToState(
                state = stateAfterSync,
                candidate = gmailCand,
                target = "unit-contact",
                targetUnitId = "pack-358",
                rememberTrustedSender = true
            )
        assertTrue(
            com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic
                .isGmailCandidateAlreadySynced(gmailCand, stateAfterSync)
        )
        val trustedMatch = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic
            .findTrustedLeaderForEmail("TWADE358@example.org", stateAfterSync)
        assertTrue(trustedMatch != null)
        assertEquals("pack-358", trustedMatch!!.targetOrgId)

        val unsyncedQueue = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic
            .getUnsyncedMyScoutingContacts(stateAfterSync.contacts)
        assertEquals(1, unsyncedQueue.size)
        assertEquals("pack-358", unsyncedQueue.first().unitId)

        // Add a Pack 307 contact + metric, then verify JSON codec round-trip of Wave 1 fields
        val p307Contact = com.chadgeist.frontierfieldhouse.model.UnitContactEntry(
            id = "cnt-p307-test",
            unitId = "pack-307",
            unitName = "Pack 307",
            contactDate = "2027-01-08",
            contactFormat = "In-Person Visit",
            leadersSpokenWith = "Sarah Jenkins",
            strengthsObserved = "Strong den engagement",
            collaborativeGoals = "Finalize Blue & Gold",
            followUpAction = "Send crossover checklist",
            followUpDueDate = "2027-01-20",
            syncedToMyScouting = false,
            createdAt = "2027-01-08T19:00:00Z",
            updatedAt = "2027-01-08T19:00:00Z"
        )
        stateAfterSync = stateAfterSync.copy(
            units = stateAfterSync.units.map {
                if (it.id == "pack-307") it.copy(charteredOrg = "Oley Civic Partner", unitMetrics = inlineParsed) else it
            },
            contacts = stateAfterSync.contacts + p307Contact
        )

        val roundTripped = FieldhouseSeedAndCodec.decodeFromJson(FieldhouseSeedAndCodec.encodeToJson(stateAfterSync))
        assertEquals(2, roundTripped.units.first { it.id == "pack-358" }.unitMetricsHistory.size)
        assertEquals(1, roundTripped.wave1Onboarding.trustedLeaderSenders.size)
        assertTrue(roundTripped.wave1Onboarding.importedSyncKeys.isNotEmpty())

        // 4. Wave 1 Item 7: Selective Single-Unit Clear tombstones Pack 307 contacts without touching Pack 358
        val (afterClear, purgedIds, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic
            .applySelectiveSectionClear(roundTripped, "unit:pack-307", includeUnitContacts = true)
        assertEquals(listOf("cnt-p307-test"), purgedIds)
        assertTrue(afterClear.wave1Onboarding.deletedContactIds.contains("cnt-p307-test"))
        assertEquals(0, afterClear.units.first { it.id == "pack-307" }.unitMetrics.enteredCount)
        assertEquals("", afterClear.units.first { it.id == "pack-307" }.charteredOrg)
        assertEquals(6, afterClear.units.first { it.id == "pack-358" }.unitMetrics.enteredCount)
        assertEquals(1, afterClear.contacts.size)
        assertEquals("pack-358", afterClear.contacts.first().unitId)
    }

    @Test
    fun v480Wave2BatchMetricsEditDeletePrepFollowUpYptRadarHuddleAndWearSyncWork() {
        val base = FieldhouseSeedAndCodec.createSeedState()
        val refToday = LocalDate.of(2026, 12, 26)

        // 1. Wave 2 Item 1: Multi-Unit my.scouting Portfolio Batch Table Importer (keeps paired Pack 358B & Troop 358B distinct!)
        val batchTable = """
            Unit	Training	Size	Growth	Advancements/Leadership	Outdoor/Super Activity	Retention
            Pack 307F	83%	31	+4	78%	Yes	88%
            Pack 358B	90%	44	+6	85%	Yes	92%
            Troop 358B	100%	27	+3	76%	9 nights	95%
        """.trimIndent()
        val matches = com.chadgeist.frontierfieldhouse.util.FieldhouseWave2Logic
            .parseMultiUnitMyScoutingBatch(batchTable, base.units)
        assertEquals(3, matches.size)
        val batchUnits = com.chadgeist.frontierfieldhouse.util.FieldhouseWave2Logic
            .applyMultiUnitMetricsBatch(
                units = base.units,
                matches = matches,
                stampSnapshots = true,
                recordedDate = "2026-12-26",
                snapshotNote = "Dec 2026 Batch"
            )
        val p307 = batchUnits.first { it.id == "pack-307" }
        val p358 = batchUnits.first { it.id == "pack-358" }
        val t358 = batchUnits.first { it.id == "troop-358" }
        assertEquals(31, p307.youthMemberCount)
        assertEquals("88%", p307.unitMetrics.retention)
        assertEquals("44", p358.unitMetrics.size)
        assertEquals("92%", p358.unitMetrics.retention)
        assertEquals("27", t358.unitMetrics.size)
        assertEquals("95%", t358.unitMetrics.retention)
        assertEquals(1, p358.unitMetricsHistory.size)
        assertEquals(1, t358.unitMetricsHistory.size)

        // 2. Wave 2 Item 2: Edit & Delete Existing Logged Unit Contacts (with Cloud Tombstones)
        val cOverdue = com.chadgeist.frontierfieldhouse.model.UnitContactEntry(
            id = "cnt-w2-overdue",
            unitId = "pack-358",
            unitName = "Pack 358",
            contactDate = "2026-12-10",
            contactFormat = "In-Person Visit",
            leadersSpokenWith = "Terence Wade",
            strengthsObserved = "Strong winter den turnout",
            collaborativeGoals = "Confirm AOL crossover date",
            followUpAction = "Share Troop 358B crossover bridge checklist",
            followUpDueDate = "2026-12-20",
            syncedToMyScouting = false,
            createdAt = "2026-12-10T19:00:00Z",
            updatedAt = "2026-12-10T19:00:00Z"
        )
        val cUpcoming = com.chadgeist.frontierfieldhouse.model.UnitContactEntry(
            id = "cnt-w2-upcoming",
            unitId = "troop-358",
            unitName = "Troop 358",
            contactDate = "2026-12-22",
            contactFormat = "Committee Meeting",
            leadersSpokenWith = "Robert Wright",
            strengthsObserved = "Klondike sled inspection complete",
            collaborativeGoals = "Verify two-deep driver roster",
            followUpAction = "Send Klondike station gear list",
            followUpDueDate = "2027-01-10",
            syncedToMyScouting = true,
            createdAt = "2026-12-22T19:30:00Z",
            updatedAt = "2026-12-22T19:30:00Z"
        )
        var working = base.copy(
            units = batchUnits.map { u ->
                when (u.id) {
                    "pack-358" -> u.copy(
                        confidentialCoachingNote = "PRIVATE_SENSITIVE_COACHING_DO_NOT_LEAK",
                        charterExpiresOn = "2027-01-15",
                        leaders = listOf(
                            com.chadgeist.frontierfieldhouse.model.UnitLeader(
                                id = "ldr-tw",
                                role = "Cubmaster",
                                name = "Terence Wade",
                                contactNote = "",
                                yptCurrent = true,
                                phone = "610-555-0135",
                                email = "twade@example.org",
                                yptExpiresOn = "2026-12-20"
                            )
                        )
                    )
                    else -> u
                }
            },
            contacts = listOf(cUpcoming, cOverdue)
        )

        working = com.chadgeist.frontierfieldhouse.util.FieldhouseWave2Logic
            .updateExistingContactInState(
                working,
                cOverdue.copy(followUpAction = "Share updated 2027 AOL crossover checklist")
            )
        assertEquals(
            "Share updated 2027 AOL crossover checklist",
            working.contacts.first { it.id == "cnt-w2-overdue" }.followUpAction
        )

        // 3. Wave 2 Items 3 & 4: Follow-Up Inbox urgency sorting + Parking-Lot Prep Card confidentiality
        val inbox = com.chadgeist.frontierfieldhouse.util.FieldhouseWave2Logic
            .getOpenFollowUpInboxItems(working.contacts, refToday)
        assertEquals(2, inbox.size)
        assertEquals("cnt-w2-overdue", inbox[0].contactId)
        assertEquals("overdue", inbox[0].urgency)
        assertEquals("cnt-w2-upcoming", inbox[1].contactId)

        val prep = com.chadgeist.frontierfieldhouse.util.FieldhouseWave2Logic
            .buildParkingLotPrepModel(
                unit = working.units.first { it.id == "pack-358" },
                allContacts = working.contacts,
                annualContactsCount = 1,
                today = refToday
            )
        val prepShare = com.chadgeist.frontierfieldhouse.util.FieldhouseWave2Logic
            .formatParkingLotPrepShareText(prep)
        assertTrue(prepShare.contains("Retention: 92%"))
        assertFalse(prepShare.contains("PRIVATE_SENSITIVE_COACHING_DO_NOT_LEAK"))

        // 4. Wave 2 Items 5 & 6: YPT/Charter Radar + Courteous Key-3 Nudge + 6:15 PM District Huddle Brief
        val radar = com.chadgeist.frontierfieldhouse.util.FieldhouseWave2Logic
            .scanAdultYptAndCharterRadar(working.units, refToday)
        assertEquals(2, radar.size)
        assertEquals("expired", radar[0].severity)
        assertEquals("critical-30", radar[1].severity)

        val nudge = com.chadgeist.frontierfieldhouse.util.FieldhouseWave2Logic
            .buildCourteousKey3RenewalNudge(
                unit = working.units.first { it.id == "pack-358" },
                unitAlerts = radar
            )
        assertTrue(nudge.contains("Terence Wade"))
        assertTrue(nudge.contains("Jan 1, 2027"))

        val huddleBrief = com.chadgeist.frontierfieldhouse.util.FieldhouseWave2Logic
            .buildSixFifteenCommissionerHuddleBrief(working, refToday)
        assertTrue(huddleBrief.contains("Andy Rimby"))
        assertTrue(huddleBrief.contains("Abby Wertman"))
        assertTrue(huddleBrief.contains("Retention 92%"))
        assertFalse(huddleBrief.contains("PRIVATE_SENSITIVE_COACHING_DO_NOT_LEAK"))

        // 5. Wave 2 Item 7: Pixel Watch 4 6-Column Metrics + 1-Tap Wrist COMPLETE_FOLLOW_UP Sync
        val watchJson = com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge
            .buildWatchSnapshotJson(working)
        val unitsJson = org.json.JSONObject(watchJson).getJSONArray("units")
        var foundP358Watch = false
        for (i in 0 until unitsJson.length()) {
            val uObj = unitsJson.getJSONObject(i)
            if (uObj.getString("id") == "pack-358") {
                foundP358Watch = true
                assertEquals("92%", uObj.getString("retention"))
                assertEquals("44", uObj.getString("size"))
                assertEquals("cnt-w2-overdue", uObj.getString("openFollowUpId"))
            }
        }
        assertTrue(foundP358Watch)

        val completePayload = org.json.JSONObject().apply {
            put("type", "COMPLETE_FOLLOW_UP")
            put(
                "payload",
                org.json.JSONObject()
                    .put("contactId", "cnt-w2-overdue")
                    .put("unitId", "pack-358")
            )
        }
        val (afterWristDone, _, mutated) = com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge
            .applyWatchActionToState(working, completePayload)
        assertTrue(mutated)
        assertTrue(afterWristDone.contacts.first { it.id == "cnt-w2-overdue" }.followUpCompleted)

        // Delete contact with tombstone
        val afterDelete = com.chadgeist.frontierfieldhouse.util.FieldhouseWave2Logic
            .deleteContactWithTombstoneInState(afterWristDone, "cnt-w2-overdue")
        assertEquals(1, afterDelete.contacts.size)
        assertTrue(afterDelete.wave1Onboarding.deletedContactIds.contains("cnt-w2-overdue"))
    }

    @Test
    fun v490Wave3RtCreditAolBridgeEventParserAwardAuditBayReconGtssGateAndWearSyncWork() {
        val base = FieldhouseSeedAndCodec.createSeedState()

        // 1. Wave 3 Item 1 & Item 7: Oley Roundtable Roll-Call -> 1-Tap my.scouting District Event Credit + Watch Action
        val rtState = base.copy(
            roundtable = base.roundtable.copy(
                nextMeetingDate = "2027-01-13",
                location = "Christ Lutheran Church, 325 Covered Bridge Rd, Oley, PA 19547",
                workshopMonthTheme = "Winter Klondike Readiness",
                workshopBreakoutTopic = "Cold-Weather Patrol Layering"
            ),
            districtOpsV410 = base.districtOpsV410.copy(
                rtPresentUnitCodes = listOf("P-307F", "P-358B", "T-358B", "T-101B")
            )
        )
        val rtStatus = com.chadgeist.frontierfieldhouse.util.FieldhouseWave3Logic
            .evaluateRtMySixRollCallStatus(rtState, "2027-01-13")
        assertEquals(3, rtStatus.presentMySix.size)
        assertEquals(3, rtStatus.unloggedPresentUnitIds.size)

        val watchRtAction = org.json.JSONObject().apply {
            put("type", "LOG_RT_MY6_CONTACTS")
            put("payload", org.json.JSONObject())
        }
        val (afterRtLogged, _, rtMutated) = com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge
            .applyWatchActionToState(rtState, watchRtAction)
        assertTrue(rtMutated)
        assertEquals(3, afterRtLogged.contacts.size)
        assertTrue(afterRtLogged.contacts.all { it.contactFormat == "District Event" && !it.syncedToMyScouting })

        // Duplicate guard prevents double-logging the exact same Roundtable date
        val (dupEntries, skippedDupCount) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave3Logic
            .buildRtDistrictEventContactsFromRollCall(afterRtLogged, "2027-01-13")
        assertEquals(0, dupEntries.size)
        assertEquals(3, skippedDupCount)

        // 2. Wave 3 Item 2: 4-Pack AOL Bridging Matrix & Jan 1 Active-Registration Coordination Note
        val updatedW3 = afterRtLogged.wave3Operations.copy(
            aolBridgeByPack = afterRtLogged.wave3Operations.aolBridgeByPack + (
                "pack-358" to com.chadgeist.frontierfieldhouse.model.Wave3AolPackBridgePlanKt(
                    unitId = "pack-358",
                    expectedAolCount = 6,
                    troopVisitDate = "2027-01-21",
                    crossoverCeremonyDate = "2027-02-27",
                    targetTroopCodes = listOf("T-358B", "T-377F"),
                    jan1ActiveTransferVerified = true,
                    notes = "Joint campfire w/ Troop 358B"
                )
            ),
            gtssTentingSeparateAnd2YrVerified = true,
            gtssEscooterAndBuddyBriefed = true,
            gtssRequirePartC72Hr = false,
            awardArrowheadTenureMet = true,
            awardCommissionerKeyProjectNote = "Frontier Dropped-Youth Renewal Outreach"
        )
        var working = afterRtLogged.copy(wave3Operations = updatedW3)
        val aolNote = com.chadgeist.frontierfieldhouse.util.FieldhouseWave3Logic
            .buildAolBridgingCoordinationNote(working)
        assertTrue(aolNote.contains("Pack 358B: 6 AOL Scout(s) -> T-358B, T-377F"))
        assertTrue(aolNote.contains("Dec 31, 2026"))

        // 3. Wave 3 Item 3: 1-Paste HMC / Frontier District Event & Klondike Station Parser
        val pastedBlurb = """
            Event: Frontier District Klondike Derby 2027
            Date: January 23, 2027
            Location: Hawk Mountain Scout Reservation
            Leads: Andy Rimby, Chad Geist
            14 patrols registered
            - Station 1: First Aid & Splinting
            - Station 2: Two-Man Saw & Firebuilding
            - Station 3: Compass Bearing Relay
        """.trimIndent()
        val parsedEvent = com.chadgeist.frontierfieldhouse.util.FieldhouseWave3Logic
            .parsePastedFrontierEventAnnouncement(pastedBlurb)
        assertTrue(parsedEvent != null)
        assertEquals("Frontier District Klondike Derby 2027", parsedEvent!!.title)
        assertEquals("2027-01-23", parsedEvent.dateIso)
        assertTrue(parsedEvent.isFrontier)
        assertEquals(14, parsedEvent.patrolCount)
        assertEquals(3, parsedEvent.checklistLabels.size)
        val builtCard = com.chadgeist.frontierfieldhouse.util.FieldhouseWave3Logic
            .buildDistrictActivityCardFromParsedDraft(parsedEvent)
        assertEquals(3, builtCard.checklist.size)

        // 4. Wave 3 Item 4: Commissioner Award of Excellence & Arrowhead Honor Audit
        working = working.copy(
            commissionerRecognition = working.commissionerRecognition.copy(
                yptExpirationDate = "2028-04-01",
                basicTrainingCompletedDate = "2026-03-15",
                continuingEdDate = "2026-11-10",
                roundtablesAttendedThisYear = 9
            )
        )
        val awardAudit = com.chadgeist.frontierfieldhouse.util.FieldhouseWave3Logic
            .evaluateCommissionerAwardAudit(working, "2027-01-14")
        assertEquals(3, awardAudit.unitsWithActiveGoals)
        assertTrue(awardAudit.arrowheadReady)
        val awardText = com.chadgeist.frontierfieldhouse.util.FieldhouseWave3Logic
            .formatCommissionerAwardAuditSummary(working, "2027-01-14")
        assertTrue(awardText.contains("Andy Rimby"))
        assertTrue(awardText.contains("Frontier Dropped-Youth Renewal Outreach"))

        // 5. Wave 3 Item 5: Troop 377F Feb 8 Master-Truck-to-Bay Reconciliation & Collaborator Dispatch
        working = working.copy(
            fundraiserCalculator = working.fundraiserCalculator.copy(
                originalGlazedDozens = 40,
                specialtyAssortedDozens = 15,
                givingBeanBags = 24
            ),
            fieldOpsV430 = working.fieldOpsV430.copy(
                deliveryDayBays = listOf(
                    com.chadgeist.frontierfieldhouse.model.DeliveryPickupBayLotKt(
                        id = "bay-1",
                        bayLabel = "Bay A — Raven Patrol",
                        leadAdult = "Jenna Savitsky",
                        glazedDozensOrdered = 25,
                        assortedDozensOrdered = 15,
                        coffeeBagsOrdered = 24,
                        sortedReady = true
                    ),
                    com.chadgeist.frontierfieldhouse.model.DeliveryPickupBayLotKt(
                        id = "bay-2",
                        bayLabel = "Bay B — Hawk Patrol",
                        leadAdult = "Ryan Parsons",
                        glazedDozensOrdered = 15,
                        assortedDozensOrdered = 0,
                        coffeeBagsOrdered = 0,
                        sortedReady = true
                    )
                )
            )
        )
        val recon = com.chadgeist.frontierfieldhouse.util.FieldhouseWave3Logic
            .evaluateFundraiserBayReconciliation(working)
        assertTrue(recon.isFullyBalanced)
        assertEquals("Truck = Bays Balanced ✓", recon.compactStatusBadge)
        val jennaDispatch = com.chadgeist.frontierfieldhouse.util.FieldhouseWave3Logic
            .buildTroop377CollaboratorDispatchText(working, "Jenna Savitsky")
        assertTrue(jennaDispatch.contains("Bay A — Raven Patrol"))

        // 6. Wave 3 Item 6: Troop 377F Early-2027 GTSS Pre-Departure Verdict Gate + Watch Snapshot + JSON Round-Trip
        working = working.copy(
            outingCalculator = working.outingCalculator.copy(
                outingName = "HMSR Winter Cabin Shakedown",
                isOvernight = true,
                youthCount = 8,
                femaleYouthAttending = true,
                registered21PlusLeaders = 2,
                registeredFemale21PlusLeaders = 1,
                additionalAdultDrivers = 1,
                vehicles = listOf(
                    com.chadgeist.frontierfieldhouse.model.OutingVehicle("v1", "Adult SUV 1", 6, false, "both"),
                    com.chadgeist.frontierfieldhouse.model.OutingVehicle("v2", "Adult SUV 2", 6, false, "both")
                )
            ),
            hmsrCamp = working.hmsrCamp.copy(
                youthAttendingCount = 8,
                youthPartsABCount = 8
            )
        )
        val gtssVerdict = com.chadgeist.frontierfieldhouse.util.FieldhouseWave3Logic
            .evaluateTroop377GtssDepartureVerdict(working)
        assertTrue(gtssVerdict.readyToDepart)
        assertEquals("GO FOR DEPARTURE ✓", gtssVerdict.statusHeadline)

        val watchSnapJson = org.json.JSONObject(
            com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge
                .buildWatchSnapshotJson(working, LocalDate.of(2027, 1, 13))
        )
        assertEquals("GO FOR DEPARTURE ✓", watchSnapJson.getString("troop377DepartureHeadline"))
        assertEquals("Truck = Bays Balanced ✓", watchSnapJson.getString("troop377BayReconBadge"))
        assertEquals(3, watchSnapJson.getInt("rtMySixLoggedCount"))

        val roundTripped = FieldhouseSeedAndCodec.decodeFromJson(FieldhouseSeedAndCodec.encodeToJson(working))
        assertEquals(6, roundTripped.wave3Operations.aolBridgeByPack["pack-358"]?.expectedAolCount)
        assertTrue(roundTripped.wave3Operations.gtssTentingSeparateAnd2YrVerified)
        assertTrue(roundTripped.wave3Operations.awardArrowheadTenureMet)
    }

    @Test
    fun v500Wave4PairedSynergyKlondikeLeaderboardPostRtMilestoneCrudHmsrGridRefereeAndWearWork() {
        var state = FieldhouseSeedAndCodec.createSeedState()

        // 1. Wave 4 Item 1: Paired-Unit (358B & 585F) & Charter-Partner Impact Brief (zero confidential leakage)
        state = state.copy(
            units = state.units.map { u ->
                if (u.id == "pack-358") {
                    u.copy(
                        charteredOrg = "Oley Valley Community Church",
                        corName = "Terence Wade",
                        confidentialCoachingNote = "PRIVATE_COACHING_DO_NOT_LEAK"
                    )
                } else u
            },
            wave3Operations = state.wave3Operations.copy(
                aolBridgeByPack = mapOf(
                    "pack-358" to com.chadgeist.frontierfieldhouse.model.Wave3AolPackBridgePlanKt(
                        unitId = "pack-358",
                        expectedAolCount = 5
                    )
                )
            ),
            wave4Operations = state.wave4Operations.copy(
                pairedDenChiefCount358 = 2,
                pairedJointEventDate358 = "2027-02-20"
            )
        )
        val families = com.chadgeist.frontierfieldhouse.util.FieldhouseWave4Logic
            .evaluatePairedCharterFamilies(state)
        assertEquals(2, families.size)
        val fam358 = families.first { it.familyKey == "358" }
        assertEquals("Oley Valley Community Church", fam358.sharedCharterPartner)
        assertEquals(5, fam358.expectedBridgingAols)
        assertEquals(2, fam358.denChiefCount)
        val corBrief = com.chadgeist.frontierfieldhouse.util.FieldhouseWave4Logic
            .buildCharterPartnerImpactBrief(state, "358")
        assertTrue(corBrief.contains("Oley Valley Community Church"))
        assertTrue(corBrief.contains("Active Den Chiefs Supporting Pack 358B: 2"))
        assertFalse(corBrief.contains("PRIVATE_COACHING_DO_NOT_LEAK"))

        // 2. Wave 4 Item 2: Multi-Station Klondike Leaderboard deduplication, tie-breaker, and HTML certificates
        val st1Alpha = com.chadgeist.frontierfieldhouse.model.StationJudgeEntry(
            id = "e1",
            unitAndPatrolName = "Troop 377F • Raven Patrol",
            patrolMethodScore = 25,
            technicalSkillScore = 20,
            scoutSpiritScore = 25,
            safetyGearScore = 22
        ) // 92 pts, PM+Spirit = 50
        val st1Bravo = com.chadgeist.frontierfieldhouse.model.StationJudgeEntry(
            id = "e2",
            unitAndPatrolName = "Troop 358B • Wolf Patrol",
            patrolMethodScore = 22,
            technicalSkillScore = 25,
            scoutSpiritScore = 22,
            safetyGearScore = 23
        ) // 92 pts, PM+Spirit = 44 (loses tie-break to Raven Patrol!)
        val st2Alpha = com.chadgeist.frontierfieldhouse.model.StationJudgeEntry(
            id = "e3",
            unitAndPatrolName = "Troop 377F • Raven Patrol",
            patrolMethodScore = 24,
            technicalSkillScore = 23,
            scoutSpiritScore = 24,
            safetyGearScore = 23
        ) // 94 pts -> total 186
        val st2Bravo = com.chadgeist.frontierfieldhouse.model.StationJudgeEntry(
            id = "e4",
            unitAndPatrolName = "Troop 358B • Wolf Patrol",
            patrolMethodScore = 23,
            technicalSkillScore = 24,
            scoutSpiritScore = 23,
            safetyGearScore = 24
        ) // 94 pts -> total 186
        state = state.copy(
            stationJudge = state.stationJudge.copy(
                activeStationName = "Station 1 — Fire & Shelter",
                entries = listOf(st1Alpha, st1Bravo),
                multiStationScores = mapOf(
                    "Station 1 — Fire & Shelter" to listOf(st1Alpha), // overlapped with active station: must NOT double-count!
                    "Station 2 — First Aid Triage" to listOf(st2Alpha, st2Bravo)
                )
            )
        )
        val leaderboard = com.chadgeist.frontierfieldhouse.util.FieldhouseWave4Logic
            .evaluateKlondikeMultiStationLeaderboard(state)
        assertEquals(2, leaderboard.size)
        assertEquals("Troop 377F • Raven Patrol", leaderboard[0].unitAndPatrolName)
        assertEquals(186, leaderboard[0].totalPoints)
        assertEquals(2, leaderboard[0].stationsCompleted)
        assertEquals("Gold Rush", leaderboard[0].ribbonTier)
        assertEquals("Troop 358B • Wolf Patrol", leaderboard[1].unitAndPatrolName)
        assertEquals(186, leaderboard[1].totalPoints)

        val certsHtml = com.chadgeist.frontierfieldhouse.util.FieldhouseWave4Logic
            .buildKlondikeAwardCertificatesHtml(state, "2027-01-23")
        assertTrue(certsHtml.contains("GOLD RUSH RIBBON • PLACE #1"))
        assertTrue(certsHtml.contains("Troop 377F • Raven Patrol"))

        // 3. Wave 4 Item 3 & Item 4: Post-RT Absent-Unit Recap + 14-Day Milestone Radar CRUD
        state = state.copy(
            districtOpsV410 = state.districtOpsV410.copy(
                rtPresentUnitCodes = listOf("P-307F", "P-358B", "T-358B")
            )
        )
        val postRt = com.chadgeist.frontierfieldhouse.util.FieldhouseWave4Logic.evaluatePostRtOutreach(state)
        assertEquals(3, postRt.presentMySixBadges.size)
        assertEquals(3, postRt.missingMySix.size)
        assertTrue(postRt.missingMySix.any { it.badgeLabel == "Pack 333F" })
        val recap333 = com.chadgeist.frontierfieldhouse.util.FieldhouseWave4Logic
            .buildPostRtAbsentUnitRecapText(state, "Pack 333F")
        assertTrue(recap333.contains("Hi Pack 333F Key 3 Team,"))

        val ms1 = com.chadgeist.frontierfieldhouse.model.DistrictMilestone("m1", "Klondike Check-In", "2027-01-23", "Roundtable", true)
        val ms2 = com.chadgeist.frontierfieldhouse.model.DistrictMilestone("m2", "Oley Roundtable", "2027-01-13", "Roundtable", true)
        val upserted = com.chadgeist.frontierfieldhouse.util.FieldhouseWave4Logic
            .upsertDistrictMilestoneInList(listOf(ms1), ms2)
        assertEquals("m2", upserted.first().id)
        val afterDelete = com.chadgeist.frontierfieldhouse.util.FieldhouseWave4Logic
            .deleteDistrictMilestoneFromList(upserted, "m2")
        assertEquals(1, afterDelete.size)

        // 4. Wave 4 Item 5 & Item 6: HMSR Sun-Sat Split-Shift Coverage Matrix + Jan 1, 2027 Advancement Referee
        val fullDays = com.chadgeist.frontierfieldhouse.util.FieldhouseWave4Logic.HMSR_CAMP_DAYS.associateWith { day ->
            com.chadgeist.frontierfieldhouse.model.HmsrDailyAdultCoverageKt(
                day = day,
                registered21PlusCount = 2,
                female21PlusCount = if (day == "Wed") 0 else 1 // Wed missing female 21+ overnight leader!
            )
        }
        state = state.copy(
            hmsrCamp = state.hmsrCamp.copy(
                youthAttendingCount = 12,
                adultsAttendingCount = 4,
                youthPartsABCount = 12,
                youthPartCPhysicalCount = 9
            ),
            wave4Operations = state.wave4Operations.copy(
                hmsrPaidEarlyBirdCount = 10,
                hmsrPaidRegularCount = 1,
                hmsrCampershipRequestedCount = 1,
                hmsrFemaleYouthAttending = true,
                hmsrDailyAdultCoverage = fullDays
            )
        )
        val hmsrModel = com.chadgeist.frontierfieldhouse.util.FieldhouseWave4Logic
            .evaluateHmsrSummerCampReadiness(state)
        assertEquals(12, hmsrModel.paidDepositsTotal)
        assertEquals(0, hmsrModel.unpaidYouthGap)
        assertEquals(3, hmsrModel.youthPartCGap)
        assertEquals(6, hmsrModel.compliantDaysCount)
        assertEquals(listOf("Wed"), hmsrModel.gapDays)

        val ruling = com.chadgeist.frontierfieldhouse.util.FieldhouseWave4Logic
            .getPolicy2027RefereeRuling("rank-underway-before-jan1")
        assertTrue(ruling.citation.contains("4.0.0.1"))

        // 5. Wave 4 Item 7: Pixel Watch 4 v5.0.0 Snapshot + Codec Round-Trip
        val watchObj = org.json.JSONObject(
            com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge
                .buildWatchSnapshotJson(state, LocalDate.of(2027, 1, 23))
        )
        assertEquals(2, watchObj.getJSONArray("leaderboardTop5").length())
        assertEquals(
            "Troop 377F • Raven Patrol",
            watchObj.getJSONArray("leaderboardTop5").getJSONObject(0).getString("patrolName")
        )
        assertEquals("HMSR: 6/7 Days · 3 Part C Due", watchObj.getString("hmsrCoverageBadge"))

        val roundTripped = FieldhouseSeedAndCodec.decodeFromJson(FieldhouseSeedAndCodec.encodeToJson(state))
        assertEquals(10, roundTripped.wave4Operations.hmsrPaidEarlyBirdCount)
        assertEquals(2, roundTripped.wave4Operations.pairedDenChiefCount358)
        assertEquals(2, roundTripped.wave4Operations.hmsrDailyAdultCoverage["Sun"]?.registered21PlusCount)
    }

    @Test
    fun v520Wave5Key3SuccessionBudgetFeb2028RtPacketEventSafetyFundraiserSettlementGearAuditAndCampingMatrixWork() {
        var state = FieldhouseSeedAndCodec.createSeedState()

        // 0. Clean-slate baseline check
        val baseKey3 = com.chadgeist.frontierfieldhouse.util.FieldhouseWave5Logic.evaluatePortfolioKey3Succession(state)
        assertEquals(0, baseKey3.unitsWithFullKey3)
        assertEquals(0, baseKey3.unitsWithSuccessionBench)
        assertEquals(0, baseKey3.totalSpringOutdoorCourseCandidates)

        // 1. Key-3 Succession + BALOO/IOLS + Confidential Note Isolation
        val secretUnitNote = "CONFIDENTIAL_INTERNAL_UNIT_STRUGGLE_NEVER_LEAK_520"
        state = state.copy(
            units = state.units.map { u ->
                when (u.id) {
                    "pack-358" -> u.copy(
                        corName = "Robert Wright",
                        confidentialCoachingNote = secretUnitNote,
                        unitMetrics = u.unitMetrics.copy(training = "80%", retention = "78%"),
                        leaders = listOf(
                            com.chadgeist.frontierfieldhouse.model.UnitLeader("l1", "Cubmaster", "Terence Wade", "", positionTrained = true),
                            com.chadgeist.frontierfieldhouse.model.UnitLeader("l2", "Committee Chair", "William Lander", "", positionTrained = true),
                            com.chadgeist.frontierfieldhouse.model.UnitLeader("l3", "Den Leader", "Michael Lenhart", "", positionTrained = false)
                        )
                    )
                    else -> u
                }
            },
            wave5Operations = state.wave5Operations.copy(
                unitPlansByUnit = state.wave5Operations.unitPlansByUnit + mapOf(
                    "pack-358" to com.chadgeist.frontierfieldhouse.model.Wave5UnitSuccessionAndBudgetPlanKt(
                        unitId = "pack-358",
                        successionStatus = "Apprentice",
                        apprenticeRoleNote = "Assistant Cubmaster shadowing spring crossover",
                        iolsOrBalooTargetCount = 2,
                        renewalBillingMode = "Unit-Pay",
                        annualBudgetAdopted = true,
                        feb2028CommonCycleReady = true,
                        annualDuesNote = "Product sale covers 60% of dues"
                    ),
                    "troop-358" to com.chadgeist.frontierfieldhouse.model.Wave5UnitSuccessionAndBudgetPlanKt(
                        unitId = "troop-358",
                        successionStatus = "Solid",
                        iolsOrBalooTargetCount = 1,
                        renewalBillingMode = "Hybrid",
                        annualBudgetAdopted = true,
                        feb2028CommonCycleReady = false
                    )
                )
            )
        )

        val key3After = com.chadgeist.frontierfieldhouse.util.FieldhouseWave5Logic.evaluatePortfolioKey3Succession(state)
        assertEquals(1, key3After.unitsWithFullKey3)
        assertEquals(2, key3After.unitsWithSuccessionBench)
        assertEquals(3, key3After.totalSpringOutdoorCourseCandidates)

        val key3Brief = com.chadgeist.frontierfieldhouse.util.FieldhouseWave5Logic.buildKey3SuccessionCoachingBrief(state)
        assertTrue(key3Brief.contains("Pack 358B: Key-3 3/3 (Full Key-3 ✓)"))
        assertTrue(key3Brief.contains("2 adult(s) queued for BALOO"))
        assertFalse(key3Brief.contains(secretUnitNote))

        // 2. Annual Unit Budget & Feb 2028 Common Renewal Readiness
        val budgetSummary = com.chadgeist.frontierfieldhouse.util.FieldhouseWave5Logic.evaluatePortfolioBudgetAndRenewalReadiness(state)
        assertEquals(2, budgetSummary.budgetsAdoptedCount)
        assertEquals(1, budgetSummary.feb2028ReadyCount)
        assertEquals(2, budgetSummary.unitPayOrHybridCount)
        val budgetSheet = com.chadgeist.frontierfieldhouse.util.FieldhouseWave5Logic.buildFeb2028BudgetCoachingSheetText(state)
        assertTrue(budgetSheet.contains("February 2028 common renewal window"))
        assertTrue(budgetSheet.contains("Product sale covers 60% of dues"))

        // 3. Oley Roundtable Take-Home Packet (frontierOnlyFilter + commissionerPrivateNotes isolation)
        val secretCommissionerNotes = "PRIVATE_COMMISSIONER_STAFF_HUDDLE_ONLY_520"
        state = state.copy(
            frontierOnlyFilter = true,
            roundtable = state.roundtable.copy(
                nextMeetingDate = "2027-01-13",
                commissionerPrivateNotes = secretCommissionerNotes,
                workshopBreakoutTopic = "Feb 2028 Common Renewal Cycle Prep",
                workshopTakeaways = "Align committee treasurer calendars early."
            ),
            districtActivities = listOf(
                com.chadgeist.frontierfieldhouse.model.DistrictActivityCard(
                    id = "a-fr",
                    title = "Frontier Klondike Derby",
                    dateLabel = "Jan 23, 2027",
                    stage = "Ready / Active",
                    isFrontier = true,
                    volunteerLeads = "Chad Geist",
                    gearBins = "Sled stations",
                    facilityNotes = "HMSR",
                    patrolCount = 14,
                    retrospectiveNotes = "",
                    checklist = emptyList()
                ),
                com.chadgeist.frontierfieldhouse.model.DistrictActivityCard(
                    id = "a-council",
                    title = "Non-Frontier Council Gala",
                    dateLabel = "Feb 20, 2027",
                    stage = "Planning",
                    isFrontier = false,
                    volunteerLeads = "",
                    gearBins = "",
                    facilityNotes = "Reading",
                    patrolCount = 0,
                    retrospectiveNotes = "",
                    checklist = emptyList()
                )
            ),
            wave5Operations = state.wave5Operations.copy(
                rtDistrictAnnouncementsNote = "Spring BALOO registration opens Monday.",
                rtHandoutResourceLinksNote = "scouting.org/health-and-safety/gss/"
            )
        )
        val rtText = com.chadgeist.frontierfieldhouse.util.FieldhouseWave5Logic.buildRoundtableTakeHomePacketText(state)
        val rtHtml = com.chadgeist.frontierfieldhouse.util.FieldhouseWave5Logic.buildRoundtableTakeHomePacketHtml(state)
        assertTrue(rtText.contains("Frontier Klondike Derby"))
        assertFalse(rtText.contains("Non-Frontier Council Gala"))
        assertFalse(rtText.contains(secretCommissionerNotes))
        assertTrue(rtHtml.contains("<!DOCTYPE html>"))
        assertFalse(rtHtml.contains(secretCommissionerNotes))

        // 4. District Event Adult Staff & Safety Coverage Roster
        state = state.copy(
            wave5Operations = state.wave5Operations.copy(
                districtEventStaffRoster = listOf(
                    com.chadgeist.frontierfieldhouse.model.DistrictEventStaffAssignmentKt(
                        id = "st-1",
                        adultName = "Chad Geist",
                        dutyRole = "Event Chair",
                        eventTitle = "Frontier Klondike Derby",
                        yptVerified = true,
                        cert5YrVerified = false,
                        updatedAt = "2026-12-27T12:00:00Z"
                    ),
                    com.chadgeist.frontierfieldhouse.model.DistrictEventStaffAssignmentKt(
                        id = "st-2",
                        adultName = "Andy Rimby",
                        dutyRole = "Health Officer / Medic",
                        eventTitle = "Frontier Klondike Derby",
                        yptVerified = true,
                        cert5YrVerified = true,
                        updatedAt = "2026-12-27T12:00:00Z"
                    ),
                    com.chadgeist.frontierfieldhouse.model.DistrictEventStaffAssignmentKt(
                        id = "st-3",
                        adultName = "Abby Wertman",
                        dutyRole = "Short-Term Camp Admin",
                        eventTitle = "Frontier Klondike Derby",
                        yptVerified = true,
                        cert5YrVerified = true,
                        updatedAt = "2026-12-27T12:00:00Z"
                    )
                )
            )
        )
        val eventSafety = com.chadgeist.frontierfieldhouse.util.FieldhouseWave5Logic.evaluateDistrictEventStaffSafety(state)
        assertTrue(eventSafety.allSafetyGatesMet)
        assertTrue(eventSafety.hasShortTermCampAdmin5Yr)
        assertEquals("3 Staff • Safety Ready ✓", eventSafety.compactSafetyBadge)

        // 5. Troop 377F Fundraiser Financial Settlement & Treasurer Net Proceeds
        state = state.copy(
            fundraiserCalculator = state.fundraiserCalculator.copy(
                originalGlazedDozens = 100,
                specialtyAssortedDozens = 40,
                givingBeanBags = 50
            ),
            wave5Operations = state.wave5Operations.copy(
                fundraiserSettlement = com.chadgeist.frontierfieldhouse.model.FundraiserFinancialSettlementKt(
                    glazedSellPrice = 13.0,
                    glazedWholesaleCost = 7.0,
                    assortedSellPrice = 15.0,
                    assortedWholesaleCost = 9.0,
                    coffeeSellPrice = 16.0,
                    coffeeWholesaleCost = 9.6,
                    supplyAndDeliveryExpense = 60.0,
                    vendorInvoicePaid = true,
                    treasurerDepositVerified = true,
                    settlementNote = "Check #1042 deposited"
                )
            )
        )
        val settlement = com.chadgeist.frontierfieldhouse.util.FieldhouseWave5Logic.evaluateTroop377FundraiserSettlement(state)
        // Gross = 100*13 + 40*15 + 50*16 = 1300 + 600 + 800 = 2700
        // Wholesale = 100*7 + 40*9 + 50*9.6 = 700 + 360 + 480 = 1540
        // Net = 2700 - 1540 - 60 = 1100
        assertEquals(2700.0, settlement.grossRevenue, 0.01)
        assertEquals(1540.0, settlement.wholesaleInvoiceTotal, 0.01)
        assertEquals(1100.0, settlement.netTroopProceeds, 0.01)
        assertTrue(settlement.isSettledComplete)
        assertTrue(com.chadgeist.frontierfieldhouse.util.FieldhouseWave5Logic.buildTroop377TreasurerSettlementText(state).contains("1100.00"))

        // 6. Troop 377F Post-Outing Gear Return, Tent Drying & Repair Triage
        state = state.copy(
            quartermasterDuty = state.quartermasterDuty.copy(
                gearItems = listOf(
                    com.chadgeist.frontierfieldhouse.model.QuartermasterGearItem("g1", "Timberwolf Patrol Box", "Cookware", "Checked Out", "Timberwolf"),
                    com.chadgeist.frontierfieldhouse.model.QuartermasterGearItem("g2", "2-Burner Stove #2", "Stoves", "Needs Repair / Wet", "Raven")
                )
            ),
            wave5Operations = state.wave5Operations.copy(
                postOutingGearTriage = com.chadgeist.frontierfieldhouse.model.PostOutingGearTriageKt(
                    wetTentsDryingCount = 3,
                    stoveOrLanternRepairCount = 1,
                    consumablesRestockNote = "2 green propane cylinders",
                    assignedQmPatrolNote = "Raven Patrol",
                    allBinsReturnedVerified = false
                )
            )
        )
        val gearAudit = com.chadgeist.frontierfieldhouse.util.FieldhouseWave5Logic.evaluateTroop377PostOutingGearAudit(state)
        assertEquals(1, gearAudit.checkedOutItemsCount)
        assertEquals(1, gearAudit.needsRepairBinsCount)
        assertFalse(gearAudit.allCampReady)
        assertEquals("6 Item(s) Need Return/Drying", gearAudit.compactGearBadge)

        // 7. 2027 Overnight Camping Matrix + Watch Snapshot + Codec Round-Trip + Selective Clear
        val stcaRuling = com.chadgeist.frontierfieldhouse.util.FieldhouseWave5Logic.getCamping2027MatrixRuling("short-term-camp-5yr-admin")
        assertTrue(stcaRuling.verdictBadge.contains("5-YEAR"))

        val watchJson = org.json.JSONObject(
            com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge.buildWatchSnapshotJson(
                state,
                LocalDate.of(2027, 2, 8)
            )
        )
        assertEquals(1, watchJson.getInt("key3FullUnitsCount"))
        assertEquals(2, watchJson.getInt("successionBenchUnitsCount"))
        assertEquals("3 Staff • Safety Ready ✓", watchJson.getString("eventSafetyReadyLabel"))
        assertTrue(watchJson.getString("troopNetProceedsLabel").startsWith("Net $1100.00"))
        assertEquals("6 Item(s) Need Return/Drying", watchJson.getString("gearReadyLabel"))

        val decoded = FieldhouseSeedAndCodec.decodeFromJson(FieldhouseSeedAndCodec.encodeToJson(state))
        assertEquals("Apprentice", decoded.wave5Operations.unitPlansByUnit["pack-358"]?.successionStatus)
        assertEquals(3, decoded.wave5Operations.districtEventStaffRoster.size)
        assertEquals(13.0, decoded.wave5Operations.fundraiserSettlement.glazedSellPrice, 0.01)
        assertEquals(3, decoded.wave5Operations.postOutingGearTriage.wetTentsDryingCount)

        // Selective clear isolation: clearing troop-377 resets settlement & gear triage while keeping pack-358 plan & RT roster intact
        val (afterT377Clear, _, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic.applySelectiveSectionClear(
            decoded,
            "troop-377"
        )
        assertEquals(0.0, afterT377Clear.wave5Operations.fundraiserSettlement.glazedSellPrice, 0.01)
        assertEquals(0, afterT377Clear.wave5Operations.postOutingGearTriage.wetTentsDryingCount)
        assertEquals("Apprentice", afterT377Clear.wave5Operations.unitPlansByUnit["pack-358"]?.successionStatus)
        assertEquals(3, afterT377Clear.wave5Operations.districtEventStaffRoster.size)
    }

    @Test
    fun v530Wave6RecruitmentOutdoorCalendarRtRunOfShowEventContingencyHospitalityOnboardingAndFiscalRefereeWork() {
        var state = FieldhouseSeedAndCodec.createSeedState()

        // 1. Clean-slate baseline: 0/6 BeAScout pins, 0/6 summer camps booked, 0 first-year Scouts
        val baseRecruit = com.chadgeist.frontierfieldhouse.util.FieldhouseWave6Logic.evaluatePortfolioRecruitmentReadiness(state)
        assertEquals(0, baseRecruit.beAScoutVerifiedCount)
        assertEquals(0, baseRecruit.joinNightsScheduledCount)
        val baseOutdoor = com.chadgeist.frontierfieldhouse.util.FieldhouseWave6Logic.evaluatePortfolioOutdoorCalendarReadiness(state)
        assertEquals(0, baseOutdoor.summerCampBookedCount)
        val baseOnboard = com.chadgeist.frontierfieldhouse.util.FieldhouseWave6Logic.evaluateTroop377NewScoutOnboarding(state)
        assertEquals(0, baseOnboard.incomingCount)

        // 2. Join-Scouting Night & BeAScout Pin Readiness + confidentiality guardrail (zero confidentialCoachingNote leakage)
        val secretUnitNote = "CONFIDENTIAL_UC_PRIVATE_STRUGGLE_NEVER_EXPORT_W6"
        state = state.copy(
            units = state.units.map { u ->
                if (u.id == "pack-358") {
                    u.copy(
                        confidentialCoachingNote = secretUnitNote,
                        unitMetrics = u.unitMetrics.copy(size = "42", growth = "+14%")
                    )
                } else u
            },
            wave6Operations = state.wave6Operations.copy(
                unitRecruitmentAndOutdoorByUnit = state.wave6Operations.unitRecruitmentAndOutdoorByUnit + mapOf(
                    "pack-358" to com.chadgeist.frontierfieldhouse.model.Wave6UnitRecruitmentAndOutdoorPlanKt(
                        unitId = "pack-358",
                        joinNightDate = "2027-09-14",
                        beAScoutPinVerified = true,
                        onlineAppsReviewedCurrent = true,
                        newFamilyWelcomeChairNote = "Terence Wade",
                        targetNewYouthGoal = 8,
                        outdoorRhythmStatus = "Year-Round",
                        summerOrDayCampBooked = true,
                        annualCalendarShared = true,
                        superActivityDestinationNote = "HMSR Cub Adventure Camp"
                    ),
                    "troop-585" to com.chadgeist.frontierfieldhouse.model.Wave6UnitRecruitmentAndOutdoorPlanKt(
                        unitId = "troop-585",
                        joinNightDate = "",
                        beAScoutPinVerified = true,
                        onlineAppsReviewedCurrent = false,
                        newFamilyWelcomeChairNote = "Devin",
                        targetNewYouthGoal = 4,
                        outdoorRhythmStatus = "Monthly Active",
                        summerOrDayCampBooked = true,
                        annualCalendarShared = false,
                        superActivityDestinationNote = "HMSR Week 3"
                    )
                )
            )
        )
        val recruitEval = com.chadgeist.frontierfieldhouse.util.FieldhouseWave6Logic.evaluatePortfolioRecruitmentReadiness(state)
        assertEquals(2, recruitEval.beAScoutVerifiedCount)
        assertEquals(1, recruitEval.joinNightsScheduledCount)
        assertEquals(1, recruitEval.digitalFrontDoorReadyCount)
        assertEquals(12, recruitEval.totalTargetNewYouthGoal)

        val unitBrief = com.chadgeist.frontierfieldhouse.util.FieldhouseWave6Logic.buildUnitRecruitmentCoachingBrief(state, "pack-358")
        assertTrue(unitBrief.contains("PACK 358B"))
        assertTrue(unitBrief.contains("Terence Wade"))
        assertFalse(unitBrief.contains(secretUnitNote))
        val portfolioRecruitBrief = com.chadgeist.frontierfieldhouse.util.FieldhouseWave6Logic.buildUnitRecruitmentCoachingBrief(state, null)
        assertFalse(portfolioRecruitBrief.contains(secretUnitNote))

        // 3. 12-Month Outdoor & Super-Activity Calendar Readiness
        val outdoorEval = com.chadgeist.frontierfieldhouse.util.FieldhouseWave6Logic.evaluatePortfolioOutdoorCalendarReadiness(state)
        assertEquals(2, outdoorEval.summerCampBookedCount)
        assertEquals(1, outdoorEval.calendarsSharedCount)
        assertEquals(2, outdoorEval.monthlyOrYearRoundCount)
        val outdoorBrief = com.chadgeist.frontierfieldhouse.util.FieldhouseWave6Logic.buildPortfolioOutdoorProgramBriefText(state)
        assertTrue(outdoorBrief.contains("HMSR Cub Adventure Camp"))
        assertFalse(outdoorBrief.contains(secretUnitNote))

        // 4. Roundtable 20-Minute Breakout Run-of-Show + strict exclusion of commissionerPrivateNotes
        val secretRtNote = "PRIVATE_DC_HUDDLE_SENSITIVE_STAFF_NOTE_DO_NOT_LEAK"
        state = state.copy(
            roundtable = state.roundtable.copy(
                nextMeetingDate = "2027-01-13",
                workshopBreakoutTopic = "Spring AOL Crossover & New-Family Welcome",
                commissionerPrivateNotes = secretRtNote
            ),
            wave6Operations = state.wave6Operations.copy(
                rtBreakoutRunOfShow = com.chadgeist.frontierfieldhouse.model.RtBreakoutRunOfShowPlanKt(
                    openingHook3Min = "Ask each table for their favorite crossover ceremony tradition.",
                    coreDemo12Min = "Walk through joint Pack-Troop shakeout campout & BeAScout welcome checklist.",
                    unitTakeaway5Min = "Pick 1 spring visit date with your paired unit before leaving tonight.",
                    cubFacilitatorAdult = "Andy Rimby",
                    troopFacilitatorAdult = "Chad Geist",
                    avAndHandoutsReady = true
                )
            )
        )
        val rosEval = com.chadgeist.frontierfieldhouse.util.FieldhouseWave6Logic.evaluateRtBreakoutReadiness(state)
        assertEquals(3, rosEval.blocksDraftedCount)
        assertTrue(rosEval.isFacilitatorReady)
        val runSheet = com.chadgeist.frontierfieldhouse.util.FieldhouseWave6Logic.buildRtBreakoutFacilitatorRunSheetText(state)
        assertTrue(runSheet.contains("20-MINUTE BREAKOUT FACILITATOR RUN-SHEET"))
        assertTrue(runSheet.contains("Andy Rimby"))
        assertFalse(runSheet.contains(secretRtNote))

        // 5. District Event Site, EMS & Weather Contingency Plan
        state = state.copy(
            wave6Operations = state.wave6Operations.copy(
                districtEventContingency = com.chadgeist.frontierfieldhouse.model.DistrictEventContingencyPlanKt(
                    hostPermitConfirmed = true,
                    firstAidAndWarmingStocked = true,
                    weatherPosture = "Amber — Modified / Warming Holds",
                    parkingAndTrailerNote = "Stage unit trailers in lower gravel lot",
                    nearestUrgentCareNote = "LVHN Urgent Care — Route 61 Pottsville (14 min)",
                    campmasterOrFacilityContact = "HMSR Campmaster Cabin"
                )
            )
        )
        val contingencyEval = com.chadgeist.frontierfieldhouse.util.FieldhouseWave6Logic.evaluateDistrictEventContingency(state)
        assertTrue(contingencyEval.isSiteCleared)
        assertEquals("Amber • Site Cleared ✓", contingencyEval.compactBadge)
        val contingencyBrief = com.chadgeist.frontierfieldhouse.util.FieldhouseWave6Logic.buildDistrictEventContingencyBriefText(state)
        assertTrue(contingencyBrief.contains("LVHN Urgent Care"))
        assertTrue(contingencyBrief.contains("e-scooters"))

        // 6. Troop 377F Special Event & Court of Honor Hospitality Planner
        state = state.copy(
            wave6Operations = state.wave6Operations.copy(
                troop377Hospitality = com.chadgeist.frontierfieldhouse.model.Troop377SpecialEventHospitalityKt(
                    eventTitle = "Winter Court of Honor & Family Potluck",
                    eventDate = "2027-02-22",
                    venueSetupNote = "8 round tables, troop flags & advancement table",
                    hospitalityLead = "Jenna Savitsky",
                    expectedGuestsCount = 54,
                    ceremonyScriptReady = true,
                    hallSetupVerified = true
                ),
                troop377NewScoutOnboarding = com.chadgeist.frontierfieldhouse.model.Troop377NewScoutOnboardingKt(
                    incomingFirstYearCount = 6,
                    parentOrientationHeld = true,
                    patrolAndHandbookAssignedCount = 6,
                    shakeoutCampoutCompletedCount = 4,
                    hmsrFirstYearProgramNote = "First-Year Camper / Mountain Laurel block",
                    troopGuideAsmMentor = "Ryan Parsons"
                )
            )
        )
        val hospEval = com.chadgeist.frontierfieldhouse.util.FieldhouseWave6Logic.evaluateTroop377SpecialEventHospitality(state)
        assertTrue(hospEval.isEventReady)
        assertEquals("54 Guests • Ready ✓", hospEval.compactBadge)
        val hospPlan = com.chadgeist.frontierfieldhouse.util.FieldhouseWave6Logic.buildTroop377SpecialEventPlanText(state)
        assertTrue(hospPlan.contains("Jenna Savitsky"))
        assertTrue(hospPlan.contains("54 Guests"))

        // 7. Troop 377F New-Scout Onboarding, 2027 Fiscal/SAFEguarding Referee, Watch Snapshot, Codec & Selective Clear
        val onboardEval = com.chadgeist.frontierfieldhouse.util.FieldhouseWave6Logic.evaluateTroop377NewScoutOnboarding(state)
        assertEquals(6, onboardEval.incomingCount)
        assertEquals(0, onboardEval.handbookGap)
        assertEquals(2, onboardEval.shakeoutGap)
        assertFalse(onboardEval.isFullyOnboarded)
        assertTrue(com.chadgeist.frontierfieldhouse.util.FieldhouseWave6Logic.buildTroop377NewFamilyOnboardingText(state).contains("Ryan Parsons"))

        val digitalRuling = com.chadgeist.frontierfieldhouse.util.FieldhouseWave6Logic.getFiscalSafeguarding2027Ruling("digital-two-deep-messaging")
        assertTrue(digitalRuling.verdictBadge.contains("NO 1-ON-1"))
        val turning18Ruling = com.chadgeist.frontierfieldhouse.util.FieldhouseWave6Logic.getFiscalSafeguarding2027Ruling("youth-turning-18-transition")
        assertTrue(turning18Ruling.verdictBadge.contains("SEPARATE TENTING"))

        val watchJson = org.json.JSONObject(
            com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge.buildWatchSnapshotJson(
                state,
                LocalDate.of(2027, 2, 10)
            )
        )
        assertEquals(2, watchJson.getInt("beAScoutVerifiedCount"))
        assertEquals(2, watchJson.getInt("summerCampBookedCount"))
        assertEquals("54 Guests • Ready ✓", watchJson.getString("specialEventBadge"))

        // Full JSON round-trip of wave6Operations
        val decoded = FieldhouseSeedAndCodec.decodeFromJson(FieldhouseSeedAndCodec.encodeToJson(state))
        assertTrue(decoded.wave6Operations.unitRecruitmentAndOutdoorByUnit["pack-358"]?.beAScoutPinVerified == true)
        assertEquals("Year-Round", decoded.wave6Operations.unitRecruitmentAndOutdoorByUnit["pack-358"]?.outdoorRhythmStatus)
        assertTrue(decoded.wave6Operations.rtBreakoutRunOfShow.avAndHandoutsReady)
        assertEquals("Amber — Modified / Warming Holds", decoded.wave6Operations.districtEventContingency.weatherPosture)
        assertEquals("Winter Court of Honor & Family Potluck", decoded.wave6Operations.troop377Hospitality.eventTitle)
        assertEquals(6, decoded.wave6Operations.troop377NewScoutOnboarding.incomingFirstYearCount)

        // Selective clear isolation across unit:pack-358, frontier-rt, and troop-377
        val (afterPack358Clear, _, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic.applySelectiveSectionClear(decoded, "unit:pack-358")
        assertFalse(afterPack358Clear.wave6Operations.unitRecruitmentAndOutdoorByUnit["pack-358"]?.beAScoutPinVerified == true)
        assertTrue(afterPack358Clear.wave6Operations.unitRecruitmentAndOutdoorByUnit["troop-585"]?.beAScoutPinVerified == true)
        assertTrue(afterPack358Clear.wave6Operations.rtBreakoutRunOfShow.avAndHandoutsReady)
        assertEquals(54, afterPack358Clear.wave6Operations.troop377Hospitality.expectedGuestsCount)

        val (afterRtClear, _, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic.applySelectiveSectionClear(afterPack358Clear, "frontier-rt")
        assertFalse(afterRtClear.wave6Operations.rtBreakoutRunOfShow.avAndHandoutsReady)
        assertEquals("Green — Full Outdoor", afterRtClear.wave6Operations.districtEventContingency.weatherPosture)
        assertTrue(afterRtClear.wave6Operations.unitRecruitmentAndOutdoorByUnit["troop-585"]?.beAScoutPinVerified == true)
        assertEquals(54, afterRtClear.wave6Operations.troop377Hospitality.expectedGuestsCount)

        val (afterT377Clear, _, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic.applySelectiveSectionClear(afterRtClear, "troop-377")
        assertEquals("", afterT377Clear.wave6Operations.troop377Hospitality.eventTitle)
        assertEquals(0, afterT377Clear.wave6Operations.troop377NewScoutOnboarding.incomingFirstYearCount)
        assertTrue(afterT377Clear.wave6Operations.unitRecruitmentAndOutdoorByUnit["troop-585"]?.beAScoutPinVerified == true)
    }

    @Test
    fun v540Wave7AdvancementCharterDcHuddleAfterActionServiceHoursCommissaryAndHazardsRefereeWork() {
        var state = FieldhouseSeedAndCodec.createSeedState()

        // 1. Clean-slate baseline: 0/6 Scoutbook+, 0/6 Charter Partner ready, 0 DC actions, 0.0 service hours
        val baseAdv = com.chadgeist.frontierfieldhouse.util.FieldhouseWave7Logic.evaluatePortfolioAdvancementRhythm(state)
        assertEquals(0, baseAdv.scoutbookSyncedCount)
        assertEquals(0, baseAdv.youthLeadershipActiveCount)
        val baseCharter = com.chadgeist.frontierfieldhouse.util.FieldhouseWave7Logic.evaluatePortfolioCharterStewardship(state)
        assertEquals(0, baseCharter.charterPartnerReadyCount)
        val baseHuddle = com.chadgeist.frontierfieldhouse.util.FieldhouseWave7Logic.evaluateDcHuddleActions(state)
        assertEquals(0, baseHuddle.totalActions)
        val baseService = com.chadgeist.frontierfieldhouse.util.FieldhouseWave7Logic.evaluateTroop377ServiceHours(state)
        assertEquals(0.0, baseService.totalServiceHours, 0.01)

        // 2. Advancement, Scoutbook+ & Charter Partner Stewardship + strict confidentiality guardrail
        val secretUnitNote = "CONFIDENTIAL_PRIVATE_COACHING_STRUGGLE_NEVER_LEAK_W7"
        state = state.copy(
            units = state.units.map { u ->
                if (u.id == "pack-358") {
                    u.copy(
                        charteredOrg = "St. Paul's Lutheran",
                        corName = "William Lander",
                        confidentialCoachingNote = secretUnitNote,
                        unitMetrics = u.unitMetrics.copy(advancementsLeadership = "78%")
                    )
                } else u
            },
            wave7Operations = state.wave7Operations.copy(
                unitAdvancementAndCharterByUnit = state.wave7Operations.unitAdvancementAndCharterByUnit + mapOf(
                    "pack-358" to com.chadgeist.frontierfieldhouse.model.Wave7UnitAdvancementAndCharterPlanKt(
                        unitId = "pack-358",
                        scoutbookPlusSynced = true,
                        recognitionCadenceStatus = "Immediate + Ceremonial",
                        nextCelebrationDate = "2027-02-20",
                        advancementChairAdult = "Michael Lenhart",
                        youthLeadershipOrDenChiefActive = true,
                        annualReportPresentedToCharter = true,
                        facilityWalkthroughVerified = true,
                        serviceOrScoutSundayDate = "2027-02-07",
                        charterPartnerGratitudeNote = "Scout Sunday greeting & fellowship hall cleanup"
                    ),
                    "troop-358" to com.chadgeist.frontierfieldhouse.model.Wave7UnitAdvancementAndCharterPlanKt(
                        unitId = "troop-358",
                        scoutbookPlusSynced = true,
                        recognitionCadenceStatus = "Monthly Pack / Quarterly CoH",
                        nextCelebrationDate = "2027-03-10",
                        advancementChairAdult = "Robert Wright",
                        youthLeadershipOrDenChiefActive = true,
                        annualReportPresentedToCharter = true,
                        facilityWalkthroughVerified = false
                    )
                )
            )
        )
        val advEval = com.chadgeist.frontierfieldhouse.util.FieldhouseWave7Logic.evaluatePortfolioAdvancementRhythm(state)
        assertEquals(2, advEval.scoutbookSyncedCount)
        assertEquals(2, advEval.youthLeadershipActiveCount)
        assertEquals(2, advEval.healthyRhythmCount)
        val advBrief = com.chadgeist.frontierfieldhouse.util.FieldhouseWave7Logic.buildUnitAdvancementCoachingBrief(state, "pack-358")
        assertTrue(advBrief.contains("Michael Lenhart"))
        assertTrue(advBrief.contains("7.0.4.3"))
        assertFalse(advBrief.contains(secretUnitNote))

        val charterEval = com.chadgeist.frontierfieldhouse.util.FieldhouseWave7Logic.evaluatePortfolioCharterStewardship(state)
        assertEquals(2, charterEval.annualReportsSharedCount)
        assertEquals(1, charterEval.facilitiesVerifiedCount)
        assertEquals(1, charterEval.charterPartnerReadyCount)
        val charterBrief = com.chadgeist.frontierfieldhouse.util.FieldhouseWave7Logic.buildCharterPartnerStewardshipSummaryText(state)
        assertTrue(charterBrief.contains("William Lander"))
        assertFalse(charterBrief.contains(secretUnitNote))

        // 3. 6:15 PM DC Huddle Action Tracker (Andy Rimby & Abby Wertman) + zero confidentialCoachingNote / commissionerPrivateNotes leakage
        val secretRtNote = "PRIVATE_STAFF_SENSITIVE_NOTE_DO_NOT_LEAK_W7"
        state = state.copy(
            roundtable = state.roundtable.copy(
                nextMeetingDate = "2027-01-13",
                commissionerPrivateNotes = secretRtNote
            ),
            wave7Operations = state.wave7Operations.copy(
                dcCouncilSyncWinsNote = "1 paid renewal synced cleanly on my.scouting roster",
                dcCalendarHeadsUpNote = "Klondike sled inspection opens 7:45 AM",
                dcHuddleActions = listOf(
                    com.chadgeist.frontierfieldhouse.model.DcHuddleActionItemKt(
                        id = "dch-1",
                        owner = "Abby Wertman",
                        targetUnitCode = "P-307F",
                        topicSummary = "Verify online renewal sync with registrar",
                        dueDate = "2027-01-18",
                        resolved = false,
                        updatedAt = "2026-12-30T12:00:00Z"
                    ),
                    com.chadgeist.frontierfieldhouse.model.DcHuddleActionItemKt(
                        id = "dch-2",
                        owner = "Andy Rimby",
                        targetUnitCode = "All Frontier",
                        topicSummary = "Share Feb 2028 renewal cycle FAQ at Roundtable",
                        dueDate = "2027-01-13",
                        resolved = true,
                        updatedAt = "2026-12-30T12:00:00Z"
                    )
                ),
                districtEventAfterAction = com.chadgeist.frontierfieldhouse.model.DistrictEventAfterActionPlaybookKt(
                    eventTitle = "Frontier District First Aid Meet",
                    participatingPatrolsOrDensCount = 16,
                    registeredAdultVolunteersCount = 24,
                    whatWorkedBestNote = "Scenario triage rotation every 14 minutes kept zero bottlenecks",
                    fixForNextYearNote = "Bring 2 extra splinting & gauze practice bins",
                    gearAndConsumablesRestockNote = "Triangular bandages & moulage wipes",
                    thankYouNotesSent = true
                )
            )
        )
        val huddleEval = com.chadgeist.frontierfieldhouse.util.FieldhouseWave7Logic.evaluateDcHuddleActions(state)
        assertEquals(2, huddleEval.totalActions)
        assertEquals(1, huddleEval.openActionsCount)
        assertEquals(1, huddleEval.resolvedActionsCount)
        val huddleText = com.chadgeist.frontierfieldhouse.util.FieldhouseWave7Logic.buildDcHuddleActionSummaryText(state)
        assertTrue(huddleText.contains("Abby Wertman"))
        assertTrue(huddleText.contains("Andy Rimby"))
        assertFalse(huddleText.contains(secretUnitNote))
        assertFalse(huddleText.contains(secretRtNote))

        // 4. District Event Post-Action Retrospective & Playbook
        val aarEval = com.chadgeist.frontierfieldhouse.util.FieldhouseWave7Logic.evaluateDistrictEventAfterAction(state)
        assertTrue(aarEval.isPlaybookComplete)
        assertEquals("16 Patrols/Dens • AAR Complete ✓", aarEval.compactBadge)
        assertTrue(com.chadgeist.frontierfieldhouse.util.FieldhouseWave7Logic.buildDistrictEventAfterActionText(state).contains("Triangular bandages"))

        // 5. Troop 377F Service Project & Conservation Hours Log + 6. Campout Commissary & Fuel Safety
        state = state.copy(
            wave7Operations = state.wave7Operations.copy(
                troop377ServiceProjects = listOf(
                    com.chadgeist.frontierfieldhouse.model.Troop377ServiceProjectEntryKt(
                        id = "svc-1",
                        projectTitle = "HMSR Trail Drainage & Erosion Workday",
                        serviceDate = "2027-04-10",
                        beneficiaryOrg = "Hawk Mountain Scout Reservation",
                        youthCount = 10,
                        adultCount = 4,
                        hoursPerPerson = 3.0,
                        isConservation = true,
                        adultLead = "Chad Geist",
                        loggedInScoutbookPlus = true,
                        updatedAt = "2026-12-30T12:00:00Z"
                    ),
                    com.chadgeist.frontierfieldhouse.model.Troop377ServiceProjectEntryKt(
                        id = "svc-2",
                        projectTitle = "Community Food Pantry Sorting",
                        serviceDate = "2027-03-06",
                        beneficiaryOrg = "Local Food Bank",
                        youthCount = 8,
                        adultCount = 2,
                        hoursPerPerson = 2.0,
                        isConservation = false,
                        adultLead = "Jenna Savitsky",
                        loggedInScoutbookPlus = false,
                        updatedAt = "2026-12-30T12:00:00Z"
                    )
                ),
                troop377CommissarySafety = com.chadgeist.frontierfieldhouse.model.Troop377CampoutCommissarySafetyKt(
                    activePatrolMenusCount = 3,
                    menusAndDutyRostersVerifiedCount = 3,
                    allergyAndDietaryControlsConfirmed = true,
                    adultLiquidFuelSupervisionVerified = true,
                    bearBagOrCritterLockConfirmed = true,
                    waterAndFuelReservesNote = "6 propane cylinders + 4 five-gallon water jugs",
                    grubmasterAdultAdvisor = "Ryan Parsons"
                )
            )
        )
        val svcEval = com.chadgeist.frontierfieldhouse.util.FieldhouseWave7Logic.evaluateTroop377ServiceHours(state)
        // (10+4)*3 = 42.0 conservation; (8+2)*2 = 20.0 community -> total 62.0
        assertEquals(62.0, svcEval.totalServiceHours, 0.01)
        assertEquals(42.0, svcEval.conservationHours, 0.01)
        assertEquals(1, svcEval.unloggedScoutbookCount)
        assertTrue(com.chadgeist.frontierfieldhouse.util.FieldhouseWave7Logic.buildTroop377ServiceSummaryText(state).contains("62.0 hrs"))

        val commEval = com.chadgeist.frontierfieldhouse.util.FieldhouseWave7Logic.evaluateTroop377CommissarySafety(state)
        assertTrue(commEval.allSafetyControlsMet)
        assertEquals(0, commEval.unverifiedMenusGap)
        assertTrue(com.chadgeist.frontierfieldhouse.util.FieldhouseWave7Logic.buildTroop377CommissaryBriefText(state).contains("Ryan Parsons"))

        // 7. 2027 Outdoor Hazards Referee + Watch Snapshot + Codec Round-Trip + Selective Clear Isolation
        val stoveRuling = com.chadgeist.frontierfieldhouse.util.FieldhouseWave7Logic.getOutdoorHazards2027Ruling("chemical-fuels-and-camp-stoves")
        assertTrue(stoveRuling.verdictBadge.contains("NO TENT HEATERS"))
        val scooterRuling = com.chadgeist.frontierfieldhouse.util.FieldhouseWave7Logic.getOutdoorHazards2027Ruling("unauthorized-and-restricted-activities")
        assertTrue(scooterRuling.verdictBadge.contains("E-SCOOTERS"))

        val watchJson = org.json.JSONObject(
            com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge.buildWatchSnapshotJson(
                state,
                LocalDate.of(2027, 4, 12)
            )
        )
        assertEquals(2, watchJson.getInt("scoutbookSyncedCount"))
        assertEquals(1, watchJson.getInt("charterPartnerReadyCount"))
        assertEquals("62.0 Service Hrs (42.0 Conserv.)", watchJson.getString("troopServiceBadge"))

        // Full JSON round-trip of wave7Operations
        val decoded = FieldhouseSeedAndCodec.decodeFromJson(FieldhouseSeedAndCodec.encodeToJson(state))
        assertTrue(decoded.wave7Operations.unitAdvancementAndCharterByUnit["pack-358"]?.scoutbookPlusSynced == true)
        assertEquals("Immediate + Ceremonial", decoded.wave7Operations.unitAdvancementAndCharterByUnit["pack-358"]?.recognitionCadenceStatus)
        assertEquals(2, decoded.wave7Operations.dcHuddleActions.size)
        assertEquals(16, decoded.wave7Operations.districtEventAfterAction.participatingPatrolsOrDensCount)
        assertEquals(2, decoded.wave7Operations.troop377ServiceProjects.size)
        assertEquals(3, decoded.wave7Operations.troop377CommissarySafety.activePatrolMenusCount)

        // Selective clear isolation across unit:pack-358, frontier-rt, and troop-377
        val (afterPack358Clear, _, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic.applySelectiveSectionClear(decoded, "unit:pack-358")
        assertFalse(afterPack358Clear.wave7Operations.unitAdvancementAndCharterByUnit["pack-358"]?.scoutbookPlusSynced == true)
        assertTrue(afterPack358Clear.wave7Operations.unitAdvancementAndCharterByUnit["troop-358"]?.scoutbookPlusSynced == true)
        assertEquals(2, afterPack358Clear.wave7Operations.dcHuddleActions.size)
        assertEquals(2, afterPack358Clear.wave7Operations.troop377ServiceProjects.size)

        val (afterRtClear, _, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic.applySelectiveSectionClear(afterPack358Clear, "frontier-rt")
        assertEquals(0, afterRtClear.wave7Operations.dcHuddleActions.size)
        assertEquals("", afterRtClear.wave7Operations.districtEventAfterAction.eventTitle)
        assertTrue(afterRtClear.wave7Operations.unitAdvancementAndCharterByUnit["troop-358"]?.scoutbookPlusSynced == true)
        assertEquals(2, afterRtClear.wave7Operations.troop377ServiceProjects.size)

        val (afterT377Clear, _, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic.applySelectiveSectionClear(afterRtClear, "troop-377")
        assertEquals(0, afterT377Clear.wave7Operations.troop377ServiceProjects.size)
        assertEquals(0, afterT377Clear.wave7Operations.troop377CommissarySafety.activePatrolMenusCount)
        assertTrue(afterT377Clear.wave7Operations.unitAdvancementAndCharterByUnit["troop-358"]?.scoutbookPlusSynced == true)
    }

    @Test
    fun v550Wave8RetentionDenChiefBridgeRtSpeakersEventBudgetBoothSafetyHmsrSwimAndGovernanceRefereeWork() {
        var state = FieldhouseSeedAndCodec.createSeedState()

        // 1. Clean-slate baseline: 0/6 family pulse checks, 0 Den Chiefs, 0 speakers, 0 swim checks
        val baseRet = com.chadgeist.frontierfieldhouse.util.FieldhouseWave8Logic.evaluatePortfolioRetentionReadiness(state)
        assertEquals(0, baseRet.pulseChecksCompletedCount)
        assertEquals(0, baseRet.totalFamiliesNeedingFollowUp)
        val baseBridges = com.chadgeist.frontierfieldhouse.util.FieldhouseWave8Logic.evaluateSiblingUnitBridges(state)
        assertEquals(0, baseBridges.totalDenChiefsPlaced)
        val baseSpk = com.chadgeist.frontierfieldhouse.util.FieldhouseWave8Logic.evaluateRtSpeakerAndHospitality(state)
        assertEquals(0, baseSpk.speakersCount)

        // 2. Unit Retention & Family Pulse + Sibling Den Chief Bridge + strict confidentiality guardrail
        val secretUnitNote = "CONFIDENTIAL_UC_PRIVATE_STRUGGLE_NEVER_LEAK_W8"
        state = state.copy(
            units = state.units.map { u ->
                if (u.id == "pack-358") {
                    u.copy(
                        confidentialCoachingNote = secretUnitNote,
                        unitMetrics = u.unitMetrics.copy(retention = "86%")
                    )
                } else u
            },
            hmsrCamp = state.hmsrCamp.copy(youthAttendingCount = 14, adultsAttendingCount = 4),
            wave8Operations = state.wave8Operations.copy(
                unitRetentionByUnit = state.wave8Operations.unitRetentionByUnit + mapOf(
                    "pack-358" to com.chadgeist.frontierfieldhouse.model.Wave8UnitRetentionPlanKt(
                        unitId = "pack-358",
                        familyPulseCheckCompleted = true,
                        inactiveOutreachCadence = "3-Absence Check-In",
                        familiesNeedingFollowUpCount = 2,
                        retentionLeadAdult = "Terence Wade",
                        programHighlightHookNote = "Pinewood Derby Workshop"
                    ),
                    "pack-585" to com.chadgeist.frontierfieldhouse.model.Wave8UnitRetentionPlanKt(
                        unitId = "pack-585",
                        familyPulseCheckCompleted = true,
                        inactiveOutreachCadence = "Proactive Den/Patrol Outreach",
                        familiesNeedingFollowUpCount = 1,
                        retentionLeadAdult = "Devin",
                        programHighlightHookNote = "Spring Cub Family Campout"
                    )
                ),
                siblingBridgesByKey = state.wave8Operations.siblingBridgesByKey + mapOf(
                    "paired-358" to com.chadgeist.frontierfieldhouse.model.PairedSiblingBridgePlanKt(
                        pairKey = "paired-358",
                        label = "Pack 358B ↔ Troop 358B",
                        denChiefsPlacedCount = 2,
                        jointEventOrCrossoverDate = "2027-03-20",
                        gearAndTrailerSharingAgreed = true,
                        jointCommitteeCheckInHeld = true,
                        troopLiaisonAdult = "Robert Wright"
                    ),
                    "paired-585" to com.chadgeist.frontierfieldhouse.model.PairedSiblingBridgePlanKt(
                        pairKey = "paired-585",
                        label = "Pack 585F ↔ Troop 585F",
                        denChiefsPlacedCount = 1,
                        jointEventOrCrossoverDate = "2027-04-04",
                        gearAndTrailerSharingAgreed = true,
                        jointCommitteeCheckInHeld = false,
                        troopLiaisonAdult = "Devin"
                    )
                )
            )
        )
        val retEval = com.chadgeist.frontierfieldhouse.util.FieldhouseWave8Logic.evaluatePortfolioRetentionReadiness(state)
        assertEquals(2, retEval.pulseChecksCompletedCount)
        assertEquals(2, retEval.proactiveCadenceCount)
        assertEquals(3, retEval.totalFamiliesNeedingFollowUp)
        val retBrief = com.chadgeist.frontierfieldhouse.util.FieldhouseWave8Logic.buildUnitRetentionCoachingBrief(state, "pack-358")
        assertTrue(retBrief.contains("Terence Wade"))
        assertFalse(retBrief.contains(secretUnitNote))

        val bridgeEval = com.chadgeist.frontierfieldhouse.util.FieldhouseWave8Logic.evaluateSiblingUnitBridges(state)
        assertEquals(3, bridgeEval.totalDenChiefsPlaced)
        assertEquals(2, bridgeEval.jointEventsScheduledCount)
        assertTrue(com.chadgeist.frontierfieldhouse.util.FieldhouseWave8Logic.buildSiblingUnitBridgeBriefText(state).contains("Robert Wright"))

        // 3. Roundtable Guest Speakers & Hospitality + 4. District Event Budget & Patches (zero commissionerPrivateNotes leakage)
        val secretRtNote = "PRIVATE_STAFF_HUDDLE_NOTE_NEVER_LEAK_W8"
        state = state.copy(
            roundtable = state.roundtable.copy(commissionerPrivateNotes = secretRtNote),
            wave8Operations = state.wave8Operations.copy(
                rtChurchKeySetupLeadAdult = "Andy Rimby",
                rtCoffeeHospitalityReady = true,
                rtGuestSpeakers = listOf(
                    com.chadgeist.frontierfieldhouse.model.RtGuestSpeakerSlotKt(
                        id = "spk-1",
                        monthOrDateLabel = "Feb RT",
                        speakerAdultName = "Abby Wertman",
                        roleOrCommittee = "Frontier DE",
                        segmentTopic = "Spring Recruitment & Campership Dates",
                        allocatedMinutes = 12,
                        materialsReceived = true,
                        updatedAt = "2026-12-30T14:00:00Z"
                    )
                ),
                districtEventBudgetAndPatches = com.chadgeist.frontierfieldhouse.model.DistrictEventBudgetAndPatchesKt(
                    eventTitle = "Frontier Klondike Derby",
                    patchesOrderedCount = 140,
                    patchesOnHandCount = 140,
                    ribbonsAndAwardsReady = true,
                    estimatedParticipantsCount = 120,
                    perParticipantFeeDollars = 10.0,
                    estimatedSiteAndSupplyCostDollars = 950.0,
                    councilAccountCodeOrNote = "Submitted to Abby Wertman",
                    budgetSubmittedToDe = true
                ),
                troop377BoothChecklist = com.chadgeist.frontierfieldhouse.model.Troop377StorefrontBoothChecklistKt(
                    venueLocationLabel = "Raymour & Flanigan Community Table",
                    twoDeepAdultCashCustodiansConfirmed = true,
                    councilMoneyEarningPermitOnHand = true,
                    changeBankStartingDollars = 150.0,
                    digitalQrPaymentTested = true,
                    youthCourtesyAndSafetyBriefed = true,
                    boothShiftLeadAdult = "Lauren Brensinger"
                ),
                troop377HmsrSwimAndDietary = com.chadgeist.frontierfieldhouse.model.Troop377HmsrSwimAndDietaryPrepKt(
                    preCampSwimChecksCompletedCount = 15,
                    preCampSwimTestDate = "2027-06-12",
                    diningHallDietaryFormsSubmittedCount = 2,
                    campershipApplicationsSubmitted = true,
                    tradingPostAndFeeGuidanceShared = true,
                    swimCheckCoordinatorAdult = "Caryn"
                )
            )
        )
        val spkEval = com.chadgeist.frontierfieldhouse.util.FieldhouseWave8Logic.evaluateRtSpeakerAndHospitality(state)
        assertEquals(1, spkEval.speakersCount)
        assertEquals(12, spkEval.totalAllocatedMinutes)
        assertTrue(spkEval.hospitalityAndSetupReady)
        val spkText = com.chadgeist.frontierfieldhouse.util.FieldhouseWave8Logic.buildRtSpeakerDeskText(state)
        assertTrue(spkText.contains("Abby Wertman"))
        assertFalse(spkText.contains(secretRtNote))

        val budEval = com.chadgeist.frontierfieldhouse.util.FieldhouseWave8Logic.evaluateDistrictEventBudgetAndPatches(state)
        assertEquals(1200.0, budEval.projectedFeeRevenue, 0.01)
        assertEquals(250.0, budEval.projectedNetBalance, 0.01)
        assertEquals(20, budEval.patchDelta)
        assertTrue(budEval.isBudgetAndPatchesReady)

        // 5. Troop 377F Storefront Booth Safety + 6. HMSR Swim Check & Dietary + 7. Governance Referee & Watch Sync
        val boothEval = com.chadgeist.frontierfieldhouse.util.FieldhouseWave8Logic.evaluateTroop377BoothChecklist(state)
        assertTrue(boothEval.isBoothClearedToOpen)
        assertEquals(4, boothEval.checksPassedCount)
        assertTrue(com.chadgeist.frontierfieldhouse.util.FieldhouseWave8Logic.buildTroop377BoothChecklistText(state).contains("Lauren Brensinger"))

        val swimEval = com.chadgeist.frontierfieldhouse.util.FieldhouseWave8Logic.evaluateTroop377HmsrSwimAndDietary(state)
        assertEquals(18, swimEval.totalCampersExpected)
        assertEquals(3, swimEval.swimChecksRemainingGap)
        assertEquals("Swim 15/18", swimEval.compactBadge)

        val borRuling = com.chadgeist.frontierfieldhouse.util.FieldhouseWave8Logic.getGovernance2027Ruling("boards-of-review-and-appeals-gta-8")
        assertTrue(borRuling.verdictBadge.contains("NOT A RETEST"))

        val watchJson = org.json.JSONObject(
            com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge.buildWatchSnapshotJson(
                state,
                LocalDate.of(2027, 5, 10)
            )
        )
        assertEquals(2, watchJson.getInt("pulseChecksCompletedCount"))
        assertEquals(3, watchJson.getInt("denChiefsActiveTotal"))
        assertEquals("Swim 15/18", watchJson.getString("hmsrSwimBadge"))

        val decoded = FieldhouseSeedAndCodec.decodeFromJson(FieldhouseSeedAndCodec.encodeToJson(state))
        assertTrue(decoded.wave8Operations.unitRetentionByUnit["pack-358"]?.familyPulseCheckCompleted == true)
        assertEquals(2, decoded.wave8Operations.siblingBridgesByKey["paired-358"]?.denChiefsPlacedCount)
        assertEquals(1, decoded.wave8Operations.rtGuestSpeakers.size)
        assertEquals(140, decoded.wave8Operations.districtEventBudgetAndPatches.patchesOnHandCount)
        assertEquals("Lauren Brensinger", decoded.wave8Operations.troop377BoothChecklist.boothShiftLeadAdult)
        assertEquals(15, decoded.wave8Operations.troop377HmsrSwimAndDietary.preCampSwimChecksCompletedCount)

        // Selective clear isolation across unit:pack-358, frontier-rt, and troop-377
        val (afterPack358Clear, _, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic.applySelectiveSectionClear(decoded, "unit:pack-358")
        assertFalse(afterPack358Clear.wave8Operations.unitRetentionByUnit["pack-358"]?.familyPulseCheckCompleted == true)
        assertTrue(afterPack358Clear.wave8Operations.unitRetentionByUnit["pack-585"]?.familyPulseCheckCompleted == true)
        assertEquals(1, afterPack358Clear.wave8Operations.rtGuestSpeakers.size)

        val (afterRtClear, _, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic.applySelectiveSectionClear(afterPack358Clear, "frontier-rt")
        assertEquals(0, afterRtClear.wave8Operations.rtGuestSpeakers.size)
        assertEquals("", afterRtClear.wave8Operations.districtEventBudgetAndPatches.eventTitle)
        assertEquals(15, afterRtClear.wave8Operations.troop377HmsrSwimAndDietary.preCampSwimChecksCompletedCount)

        val (afterT377Clear, _, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic.applySelectiveSectionClear(afterRtClear, "troop-377")
        assertEquals("", afterT377Clear.wave8Operations.troop377BoothChecklist.venueLocationLabel)
        assertEquals(0, afterT377Clear.wave8Operations.troop377HmsrSwimAndDietary.preCampSwimChecksCompletedCount)
        assertTrue(afterT377Clear.wave8Operations.unitRetentionByUnit["pack-585"]?.familyPulseCheckCompleted == true)
    }

    @Test
    fun v560Wave9AdultTrainingQuarterlyCadenceFrontier44TriageEventGateTrailerSafetyEagleSupportAndTrekRefereeWork() {
        var state = FieldhouseSeedAndCodec.createSeedState()

        // 1. Clean-slate defaults: zero pre-seeded counts or priority flags
        assertEquals(6, state.wave9Operations.unitTrainingAndCadenceByUnit.size)
        assertTrue(state.wave9Operations.unitTrainingAndCadenceByUnit.values.all {
            it.directContactLeadersCount == 0 &&
                it.positionTrainedLeadersCount == 0 &&
                !it.allAdultsSafeguardingCurrent &&
                !it.q1AssessmentLogged
        })
        assertTrue(state.wave9Operations.frontier44Triage.priorityUnitCodes.isEmpty())
        assertEquals(0, state.wave9Operations.districtEventCommsAndGate.unitsCheckedInCount)
        assertEquals(0, state.wave9Operations.troop377EagleSupport.activeEagleWorkdaysCount)

        // 2. Unit Adult Position-Trained & SAFEguarding + Quarterly Cadence (zero confidentialCoachingNote leakage!)
        val secretUnitNote = "CONFIDENTIAL_W9_COACHING_NEVER_LEAK"
        state = state.copy(
            units = state.units.map { u ->
                if (u.id == "pack-358") {
                    u.copy(
                        confidentialCoachingNote = secretUnitNote,
                        unitMetrics = u.unitMetrics.copy(training = "100%")
                    )
                } else u
            },
            wave9Operations = state.wave9Operations.copy(
                unitTrainingAndCadenceByUnit = state.wave9Operations.unitTrainingAndCadenceByUnit + mapOf(
                    "pack-358" to com.chadgeist.frontierfieldhouse.model.Wave9UnitAdultTrainingAndCadencePlanKt(
                        unitId = "pack-358",
                        directContactLeadersCount = 6,
                        positionTrainedLeadersCount = 6,
                        allAdultsSafeguardingCurrent = true,
                        unitTrainingChairAdult = "William Lander",
                        nextTrainingTargetNote = "Spring BALOO refresh",
                        q1AssessmentLogged = true,
                        q2SummerProgramCheck = true,
                        q3FallJoinBudgetCheck = true,
                        q4RenewalKey3Check = true
                    ),
                    "pack-585" to com.chadgeist.frontierfieldhouse.model.Wave9UnitAdultTrainingAndCadencePlanKt(
                        unitId = "pack-585",
                        directContactLeadersCount = 5,
                        positionTrainedLeadersCount = 4,
                        allAdultsSafeguardingCurrent = true,
                        unitTrainingChairAdult = "Devin",
                        nextTrainingTargetNote = "1 Den Leader online module",
                        q1AssessmentLogged = true,
                        q2SummerProgramCheck = true,
                        q3FallJoinBudgetCheck = false,
                        q4RenewalKey3Check = false
                    )
                ),
                frontier44Triage = com.chadgeist.frontierfieldhouse.model.Frontier44TriageNoteboardKt(
                    priorityUnitCodes = listOf("P-307F", "T-585F"),
                    openCommissionerRecruitsCount = 2,
                    districtMembershipRallyNote = "Spring Join Scouting nights across Oley & Fleetwood",
                    nextDistrictKey3BriefNote = "Review UC recruiting prospects with Andy Rimby & Abby Wertman"
                ),
                districtEventCommsAndGate = com.chadgeist.frontierfieldhouse.model.DistrictEventCommsAndGatePlanKt(
                    checkInTableOpenTime = "7:15 AM",
                    primaryFrsGmrsChannelNote = "FRS Ch 5 / Tone 0",
                    cellDeadZoneBackupNote = "Runner to HQ Cabin",
                    unitsCheckedInCount = 14,
                    unitsCheckedOutCleanCount = 11,
                    lostPersonProtocolBriefedToStaff = true,
                    gateRegistrarAdult = "Andy Rimby"
                ),
                troop377TrailerSafety = com.chadgeist.frontierfieldhouse.model.Troop377TrailerSafetyReadinessKt(
                    paInspectionExpirationMonth = "2027-09",
                    registrationAndPlateCurrent = true,
                    tiresBearingsAndSpareVerified = true,
                    lightsBreakawayAndChainsChecked = true,
                    fireExtinguisherAndFirstAidInTrailer = true,
                    approvedTowDriversNote = "Ryan Parsons, Chad Geist",
                    trailerStorageLocationNote = "Chartered Org North Lot"
                ),
                troop377EagleSupport = com.chadgeist.frontierfieldhouse.model.Troop377EagleWorkdaySupportKt(
                    activeEagleWorkdaysCount = 2,
                    committeeProposalReviewsCount = 3,
                    fundraisingAppRulesBriefed = true,
                    toolSafetyAdultSupervisorAssigned = true,
                    beneficiarySignoffReminderShared = true,
                    eagleAdvisorAdultLead = "Ryan Parsons"
                )
            )
        )

        val trnEval = com.chadgeist.frontierfieldhouse.util.FieldhouseWave9Logic.evaluatePortfolioAdultTraining(state)
        assertEquals(1, trnEval.fullyTrainedUnitsCount)
        assertEquals(2, trnEval.safeguardingVerifiedUnitsCount)
        assertEquals(1, trnEval.totalUntrainedGap)
        val trnBrief = com.chadgeist.frontierfieldhouse.util.FieldhouseWave9Logic.buildUnitAdultTrainingBrief(state, "pack-358")
        assertTrue(trnBrief.contains("William Lander"))
        assertFalse(trnBrief.contains(secretUnitNote))

        val qtrEval = com.chadgeist.frontierfieldhouse.util.FieldhouseWave9Logic.evaluateQuarterlyCommissionerCadence(state)
        assertEquals(6, qtrEval.completedCheckpointsCount)
        assertEquals(24, qtrEval.totalCheckpoints)
        assertEquals(25, qtrEval.completionPct)
        assertEquals(1, qtrEval.unitsAllFourQuartersCount)

        val triageEval = com.chadgeist.frontierfieldhouse.util.FieldhouseWave9Logic.evaluateFrontier44Triage(state)
        assertEquals(2, triageEval.priorityUnitsCount)
        assertEquals(2, triageEval.openRecruitsCount)
        assertTrue(com.chadgeist.frontierfieldhouse.util.FieldhouseWave9Logic.buildFrontier44TriageText(state).contains("P-307F, T-585F"))

        val gateEval = com.chadgeist.frontierfieldhouse.util.FieldhouseWave9Logic.evaluateDistrictEventCommsAndGate(state)
        assertEquals(3, gateEval.unitsStillOnCourse)
        assertTrue(gateEval.isGateAndCommsCleared)

        val trailerEval = com.chadgeist.frontierfieldhouse.util.FieldhouseWave9Logic.evaluateTroop377TrailerSafety(state)
        assertEquals(4, trailerEval.checksPassedCount)
        assertTrue(trailerEval.isRoadReady)
        assertEquals("Trailer Road-Ready ✓", trailerEval.compactBadge)

        val eagleEval = com.chadgeist.frontierfieldhouse.util.FieldhouseWave9Logic.evaluateTroop377EagleSupport(state)
        assertTrue(eagleEval.isWorkdaySafetyReady)
        assertTrue(com.chadgeist.frontierfieldhouse.util.FieldhouseWave9Logic.buildTroop377EagleSupportText(state).contains("Ryan Parsons"))

        val wfaRuling = com.chadgeist.frontierfieldhouse.util.FieldhouseWave9Logic.getTravelAndTrek2027Ruling("wilderness-first-aid-and-high-adventure")
        assertTrue(wfaRuling.verdictBadge.contains("16-HR WFA"))

        // Watch snapshot serialization & Wear decode round-trip check
        val watchJson = org.json.JSONObject(
            com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge.buildWatchSnapshotJson(
                state,
                LocalDate.of(2027, 5, 15)
            )
        )
        assertEquals(1, watchJson.getInt("fullyTrainedUnitsCount"))
        assertEquals(25, watchJson.getInt("quarterlyCadencePct"))
        assertEquals("Trailer Road-Ready ✓", watchJson.getString("trailerReadyLabel"))

        // Full JSON codec round-trip
        val decoded = FieldhouseSeedAndCodec.decodeFromJson(FieldhouseSeedAndCodec.encodeToJson(state))
        assertEquals(6, decoded.wave9Operations.unitTrainingAndCadenceByUnit["pack-358"]?.positionTrainedLeadersCount)
        assertEquals(listOf("P-307F", "T-585F"), decoded.wave9Operations.frontier44Triage.priorityUnitCodes)
        assertEquals(14, decoded.wave9Operations.districtEventCommsAndGate.unitsCheckedInCount)
        assertTrue(decoded.wave9Operations.troop377TrailerSafety.registrationAndPlateCurrent)
        assertEquals(2, decoded.wave9Operations.troop377EagleSupport.activeEagleWorkdaysCount)

        // Selective clear isolation across unit:pack-358, frontier-rt, and troop-377
        val (afterPack358Clear, _, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic.applySelectiveSectionClear(decoded, "unit:pack-358")
        assertEquals(0, afterPack358Clear.wave9Operations.unitTrainingAndCadenceByUnit["pack-358"]?.directContactLeadersCount)
        assertEquals(5, afterPack358Clear.wave9Operations.unitTrainingAndCadenceByUnit["pack-585"]?.directContactLeadersCount)
        assertEquals(2, afterPack358Clear.wave9Operations.frontier44Triage.priorityUnitCodes.size)

        val (afterRtClear, _, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic.applySelectiveSectionClear(afterPack358Clear, "frontier-rt")
        assertTrue(afterRtClear.wave9Operations.frontier44Triage.priorityUnitCodes.isEmpty())
        assertEquals(0, afterRtClear.wave9Operations.districtEventCommsAndGate.unitsCheckedInCount)
        assertTrue(afterRtClear.wave9Operations.troop377TrailerSafety.registrationAndPlateCurrent)

        val (afterT377Clear, _, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic.applySelectiveSectionClear(afterRtClear, "troop-377")
        assertFalse(afterT377Clear.wave9Operations.troop377TrailerSafety.registrationAndPlateCurrent)
        assertEquals(0, afterT377Clear.wave9Operations.troop377EagleSupport.activeEagleWorkdaysCount)
        assertEquals(5, afterT377Clear.wave9Operations.unitTrainingAndCadenceByUnit["pack-585"]?.directContactLeadersCount)
    }

    @Test
    fun v570Wave10AnnualProgramCapstoneCommissionerPortfolioRtThemesGearLockerCourtOfHonorHealthBinderAndRefereeWork() {
        var state = FieldhouseSeedAndCodec.createSeedState()

        // 1. Clean-slate defaults: zero pre-seeded counts, themes, or checkboxes
        assertEquals(6, state.wave10Operations.unitAnnualCapstoneByUnit.size)
        assertTrue(state.wave10Operations.unitAnnualCapstoneByUnit.values.all {
            !it.annualPlanningConferenceHeld &&
                !it.twelveMonthCalendarPublished &&
                !it.unitSelfAssessmentReviewed
        })
        assertTrue(state.wave10Operations.rtAnnualThemes.isEmpty())
        assertEquals(0, state.wave10Operations.troop377CourtOfHonor.rankAndAwardPresentationsCount)
        assertEquals(0, state.wave10Operations.troop377HealthBinder.activeYouthFormsCurrentCount)

        // 2. Unit Annual Program Capstone + Commissioner Portfolio + RT Annual Themes + Gear Locker + CoH + Health Binder
        val secretUnitNote = "CONFIDENTIAL_W10_UNIT_NOTE_NEVER_LEAK"
        val secretRtNote = "PRIVATE_W10_RT_HUDDLE_NOTE_NEVER_LEAK"

        val fiveContactsFor358 = (1..5).map { idx ->
            com.chadgeist.frontierfieldhouse.model.UnitContactEntry(
                id = "w10-c-$idx",
                unitId = "pack-358",
                unitName = "Pack 358",
                contactDate = "2027-0$idx-10",
                contactFormat = "In-Person Visit",
                leadersSpokenWith = "Terence Wade",
                strengthsObserved = "Strong den program",
                collaborativeGoals = "Annual planning",
                followUpAction = "Share calendar template",
                followUpDueDate = "2027-0$idx-20",
                syncedToMyScouting = true,
                createdAt = "2027-0$idx-10T19:00:00Z",
                updatedAt = "2027-0$idx-10T19:00:00Z"
            )
        }

        state = state.copy(
            units = state.units.map { u ->
                if (u.id == "pack-358") {
                    u.copy(
                        confidentialCoachingNote = secretUnitNote,
                        unitMetrics = com.chadgeist.frontierfieldhouse.model.OfficialUnitMetricsKt(
                            training = "100%",
                            size = "28",
                            growth = "+15%",
                            advancementsLeadership = "82%",
                            outdoorSuperActivity = "Yes",
                            retention = "91%"
                        )
                    )
                } else u
            },
            contacts = fiveContactsFor358,
            roundtable = state.roundtable.copy(commissionerPrivateNotes = secretRtNote),
            wave10Operations = state.wave10Operations.copy(
                unitAnnualCapstoneByUnit = state.wave10Operations.unitAnnualCapstoneByUnit + mapOf(
                    "pack-358" to com.chadgeist.frontierfieldhouse.model.Wave10UnitAnnualCapstonePlanKt(
                        unitId = "pack-358",
                        annualPlanningConferenceHeld = true,
                        twelveMonthCalendarPublished = true,
                        unitSelfAssessmentReviewed = true,
                        topCapstoneStrengthNote = "Consistent outdoor den adventures",
                        nextYearPriorityFocusNote = "Grow Lion & Tiger dens in September"
                    ),
                    "pack-585" to com.chadgeist.frontierfieldhouse.model.Wave10UnitAnnualCapstonePlanKt(
                        unitId = "pack-585",
                        annualPlanningConferenceHeld = true,
                        twelveMonthCalendarPublished = true,
                        unitSelfAssessmentReviewed = false,
                        topCapstoneStrengthNote = "Engaged parent helpers",
                        nextYearPriorityFocusNote = "Finalize spring crossover bridge"
                    )
                ),
                commissionerAnnualCapstone = com.chadgeist.frontierfieldhouse.model.CommissionerAnnualServiceCapstoneKt(
                    annualContinuingEdEventNote = "HMC College of Commissioner Science",
                    continuingEdCompleted = true,
                    arrowheadOrExcellenceSubmitted = true,
                    myScoutingAnnualSyncVerified = true,
                    nextScoutingYearFocusNote = "Support all 6 units to 100% direct-contact trained"
                ),
                rtAnnualThemes = listOf(
                    com.chadgeist.frontierfieldhouse.model.RtAnnualThemeSlotKt(
                        id = "rtt-sep",
                        monthLabel = "Sep 2027",
                        coreTheme = "Fall Join Scouting & New-Family Onboarding",
                        cubBreakoutLead = "Andy Rimby",
                        troopBreakoutLead = "Chad Geist",
                        confirmed = true,
                        updatedAt = "2026-12-31T06:00:00Z"
                    )
                ),
                rtAnnualCalendarPublishedToUnits = true,
                districtEventGearLocker = com.chadgeist.frontierfieldhouse.model.DistrictEventGearAndTrophyLockerKt(
                    pinewoodTrackAndTimerStatusNote = "Electronic finish gate tested OK",
                    klondikeSignsAndPolesStoredClean = true,
                    firstAidManikinsAndKitsRestocked = true,
                    perpetualTrophiesEngravedAndReady = true,
                    storageCustodianAdult = "Chad Geist",
                    storageLocationNote = "Frontier District Gear Shed"
                ),
                troop377CourtOfHonor = com.chadgeist.frontierfieldhouse.model.Troop377CourtOfHonorPlanKt(
                    courtOfHonorDate = "2027-03-18",
                    advancementReportAndCardsPurchased = true,
                    youthEmceeAndFlagTeamRehearsed = true,
                    refreshmentsAndProgramPrinted = true,
                    rankAndAwardPresentationsCount = 22,
                    eventChairAdult = "Jenna Savitsky"
                ),
                troop377HealthBinder = com.chadgeist.frontierfieldhouse.model.Troop377HealthFormBinderAuditKt(
                    activeYouthFormsCurrentCount = 19,
                    activeAdultFormsCurrentCount = 9,
                    formsExpiringWithin60DaysCount = 0,
                    lockedPrivacyBinderVerified = true,
                    campoutFirstAidKitAndEpiCheck = true,
                    medicalRecordsCoordinatorAdult = "Caryn"
                )
            )
        )

        val unitCapEval = com.chadgeist.frontierfieldhouse.util.FieldhouseWave10Logic.evaluatePortfolioAnnualCapstone(state)
        assertEquals(1, unitCapEval.annualPlannedUnitsCount)
        assertEquals(2, unitCapEval.calendarsPublishedCount)
        val unitCapBrief = com.chadgeist.frontierfieldhouse.util.FieldhouseWave10Logic.buildUnitAnnualCapstoneBrief(state, "pack-358")
        assertTrue(unitCapBrief.contains("Consistent outdoor den adventures"))
        assertFalse(unitCapBrief.contains(secretUnitNote))

        val commEval = com.chadgeist.frontierfieldhouse.util.FieldhouseWave10Logic.evaluateCommissionerAnnualCapstone(state)
        assertEquals(1, commEval.unitsAtFivePlusContactsCount)
        assertEquals(5, commEval.totalActiveWindowContacts)
        assertTrue(commEval.isYearEndCapstoneReady)
        assertTrue(com.chadgeist.frontierfieldhouse.util.FieldhouseWave10Logic.buildCommissionerAnnualCapstoneText(state).contains("HMC College of Commissioner Science"))

        val rtThemeEval = com.chadgeist.frontierfieldhouse.util.FieldhouseWave10Logic.evaluateRtAnnualThemeCalendar(state)
        assertEquals(1, rtThemeEval.totalPlannedMonthsCount)
        assertEquals(1, rtThemeEval.confirmedMonthsCount)
        assertTrue(rtThemeEval.publishedToUnits)
        val rtThemeBrief = com.chadgeist.frontierfieldhouse.util.FieldhouseWave10Logic.buildRtAnnualThemeScheduleText(state)
        assertTrue(rtThemeBrief.contains("Fall Join Scouting"))
        assertFalse(rtThemeBrief.contains(secretRtNote))

        val lockerEval = com.chadgeist.frontierfieldhouse.util.FieldhouseWave10Logic.evaluateDistrictEventGearLocker(state)
        assertEquals(3, lockerEval.checksPassedCount)
        assertTrue(lockerEval.isLockerVerified)

        val cohEval = com.chadgeist.frontierfieldhouse.util.FieldhouseWave10Logic.evaluateTroop377CourtOfHonor(state)
        assertEquals(3, cohEval.checksPassedCount)
        assertTrue(cohEval.isCeremonyReady)
        assertEquals("CoH Ready ✓ (22 Awards)", cohEval.compactBadge)

        val binderEval = com.chadgeist.frontierfieldhouse.util.FieldhouseWave10Logic.evaluateTroop377HealthBinder(state)
        assertEquals(28, binderEval.totalCurrentFormsCount)
        assertTrue(binderEval.isBinderCompliant)
        assertEquals("AHMR Binder Ready ✓ (28 Current)", binderEval.compactBadge)

        val gta10Ruling = com.chadgeist.frontierfieldhouse.util.FieldhouseWave10Logic.getInclusionAndRenewal2027Ruling("special-needs-and-advancement-accommodations-gta-10")
        assertTrue(gta10Ruling.verdictBadge.contains("DO YOUR BEST"))

        // Watch snapshot serialization check
        val watchJson = org.json.JSONObject(
            com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge.buildWatchSnapshotJson(
                state,
                LocalDate.of(2027, 5, 20)
            )
        )
        assertEquals(1, watchJson.getInt("annualPlannedUnitsCount"))
        assertEquals("CoH Ready ✓ (22 Awards)", watchJson.getString("cohReadyBadge"))
        assertEquals("AHMR Binder Ready ✓ (28 Current)", watchJson.getString("ahmrBinderBadge"))

        // Full JSON codec round-trip
        val decoded = FieldhouseSeedAndCodec.decodeFromJson(FieldhouseSeedAndCodec.encodeToJson(state))
        assertTrue(decoded.wave10Operations.unitAnnualCapstoneByUnit["pack-358"]?.annualPlanningConferenceHeld == true)
        assertTrue(decoded.wave10Operations.commissionerAnnualCapstone.continuingEdCompleted)
        assertEquals(1, decoded.wave10Operations.rtAnnualThemes.size)
        assertTrue(decoded.wave10Operations.districtEventGearLocker.perpetualTrophiesEngravedAndReady)
        assertEquals("Jenna Savitsky", decoded.wave10Operations.troop377CourtOfHonor.eventChairAdult)
        assertEquals(19, decoded.wave10Operations.troop377HealthBinder.activeYouthFormsCurrentCount)

        // Selective clear isolation across unit:pack-358, frontier-rt, and troop-377
        val (afterPack358Clear, _, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic.applySelectiveSectionClear(decoded, "unit:pack-358")
        assertFalse(afterPack358Clear.wave10Operations.unitAnnualCapstoneByUnit["pack-358"]?.annualPlanningConferenceHeld == true)
        assertTrue(afterPack358Clear.wave10Operations.unitAnnualCapstoneByUnit["pack-585"]?.twelveMonthCalendarPublished == true)
        assertEquals(1, afterPack358Clear.wave10Operations.rtAnnualThemes.size)

        val (afterRtClear, _, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic.applySelectiveSectionClear(afterPack358Clear, "frontier-rt")
        assertTrue(afterRtClear.wave10Operations.rtAnnualThemes.isEmpty())
        assertFalse(afterRtClear.wave10Operations.districtEventGearLocker.perpetualTrophiesEngravedAndReady)
        assertEquals(22, afterRtClear.wave10Operations.troop377CourtOfHonor.rankAndAwardPresentationsCount)

        val (afterT377Clear, _, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic.applySelectiveSectionClear(afterRtClear, "troop-377")
        assertEquals(0, afterT377Clear.wave10Operations.troop377CourtOfHonor.rankAndAwardPresentationsCount)
        assertEquals(0, afterT377Clear.wave10Operations.troop377HealthBinder.activeYouthFormsCurrentCount)
        assertTrue(afterT377Clear.wave10Operations.unitAnnualCapstoneByUnit["pack-585"]?.twelveMonthCalendarPublished == true)
    }

    @Test
    fun v580Season2Wave1VisitScratchpadMeetingObservationOutreachDraftsRtStreaksParentInfoSheetAndAgeMatrixWork() {
        val base = FieldhouseSeedAndCodec.createSeedState()

        // 1. Clean-slate assertions
        assertEquals("pack-307", base.season2Wave1Operations.visitScratchpad.activeUnitId)
        assertTrue(base.season2Wave1Operations.visitScratchpad.quickStrengthsJot.isBlank())
        assertEquals(0, com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave1Logic.evaluatePortfolioMeetingObservations(base).observedUnitsCount)
        assertEquals(0, com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave1Logic.evaluateRtAttendanceStreaks(base).loggedMonthsCount)
        assertFalse(com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave1Logic.evaluateTroop377ParentInfoSheet(base).isParentSheetComplete)

        // 2. Confidentiality guardrails + populated Season 2 Wave 1 state
        val secretUnitNote = "CONFIDENTIAL_S2W1_UNIT_COACHING_STRUGGLE"
        val secretRtNote = "PRIVATE_S2W1_RT_COMMISSIONER_NOTE"

        var rtHist = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave1Logic.stampTonightRtAttendanceSnapshot(
            emptyList(),
            listOf("P-358B", "T-358B", "T-377F"),
            "2027-01"
        )
        rtHist = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave1Logic.stampTonightRtAttendanceSnapshot(
            rtHist,
            listOf("P-358B", "T-358B"),
            "2027-02"
        )
        rtHist = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave1Logic.stampTonightRtAttendanceSnapshot(
            rtHist,
            listOf("P-358B"),
            "2027-03"
        )

        val state = base.copy(
            units = base.units.map { u ->
                if (u.id == "pack-358") {
                    u.copy(
                        meetingNight = "Tuesdays 6:30 PM",
                        confidentialCoachingNote = secretUnitNote,
                        leaders = listOf(
                            com.chadgeist.frontierfieldhouse.model.UnitLeader(
                                id = "ldr-358-cm",
                                role = "Cubmaster",
                                name = "Terence Wade",
                                contactNote = "",
                                phone = "610-555-0199",
                                email = "terence@example.org"
                            )
                        )
                    )
                } else u
            },
            roundtable = base.roundtable.copy(
                nextMeetingDate = "2027-04-14",
                workshopMonthTheme = "Spring Outdoor Recruiting",
                commissionerPrivateNotes = secretRtNote
            ),
            outingCalculator = base.outingCalculator.copy(
                outingName = "Pinnacle Ridge Shakedown",
                isOvernight = true
            ),
            season2Wave1Operations = base.season2Wave1Operations.copy(
                visitScratchpad = base.season2Wave1Operations.visitScratchpad.copy(
                    activeUnitId = "pack-358",
                    visitDate = "2027-03-18",
                    contactFormat = "In-Person Visit",
                    leadersPresentNote = "Terence Wade, William Lander",
                    quickStrengthsJot = "Lively den breakout stations and crisp flag ceremony",
                    quickGoalsJot = "Confirm crossover bridge ceremony date with Troop 358B",
                    nextFollowUpJot = "Send HMSR Cub family camp flyer",
                    nextFollowUpDueDate = "2027-03-25"
                ),
                meetingObservationsByUnit = mapOf(
                    "pack-358" to com.chadgeist.frontierfieldhouse.model.UnitMeetingNightObservationKt(
                        unitId = "pack-358",
                        lastObservedDate = "2027-03-18",
                        youthLedOpeningAndFlags = true,
                        denOrPatrolBreakoutActive = true,
                        handsOnGameOrSkillChallenge = true,
                        pacingAndClosingMinuteOnTime = true,
                        positiveHighlightNote = "Bears led the Scout Law opening!"
                    ),
                    "troop-585" to com.chadgeist.frontierfieldhouse.model.UnitMeetingNightObservationKt(
                        unitId = "troop-585",
                        lastObservedDate = "2027-03-19",
                        youthLedOpeningAndFlags = true,
                        denOrPatrolBreakoutActive = true
                    )
                ),
                rtMonthlyAttendanceHistory = rtHist,
                troop377ParentInfoSheet = com.chadgeist.frontierfieldhouse.model.Troop377ParentInfoSheetPlanKt(
                    departureMeetTimeAndSpot = "Fri 5:30 PM @ St. Paul's Lot",
                    returnEstimateTimeAndSpot = "Sun 11:30 AM @ St. Paul's Lot",
                    venueAddressAnd911Note = "Pinnacle Trailhead, Hamburg PA",
                    perScoutFeeDollars = 22.5,
                    feeDueDate = "2027-04-02",
                    emergencyAdultContactNote = "Chad Geist (610-555-0137)",
                    gearHighlightNote = "Rain shell, broken-in boots, 2L water",
                    ahmrAndPermissionReminderIncluded = true
                )
            )
        )

        // Scratchpad -> ContactEntry & my.scouting format
        val padCtx = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave1Logic.evaluateLiveVisitScratchpad(state)
        assertTrue(padCtx.hasDraftContent)
        assertTrue(padCtx.knownLeadersSummary.contains("Terence Wade"))
        val converted = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave1Logic.convertScratchpadToContactEntry(state, "2027-03-18")
        assertEquals("pack-358", converted.unitId)
        assertEquals("2027-03-18", converted.contactDate)
        assertTrue(converted.strengthsObserved.contains("den breakout"))
        val myScoutingTxt = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave1Logic.formatScratchpadForCommissionerTools(state, "2027-03-18")
        assertFalse(myScoutingTxt.contains(secretUnitNote))

        // Pack vs Troop Meeting Observation rubric
        val packLabels = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave1Logic.getMeetingObservationLabels("Pack")
        val troopLabels = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave1Logic.getMeetingObservationLabels("Troop")
        assertTrue(packLabels.check2.contains("Den"))
        assertTrue(troopLabels.check2.contains("Patrol"))
        val obsSummary = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave1Logic.evaluatePortfolioMeetingObservations(state)
        assertEquals(2, obsSummary.observedUnitsCount)
        val obsBrief = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave1Logic.buildMeetingObservationBriefText(state, "pack-358")
        assertTrue(obsBrief.contains("Bears led the Scout Law opening!"))
        assertFalse(obsBrief.contains(secretUnitNote))

        // 1-Tap Outreach Drafts never leak confidential notes
        com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave1Logic.OUTREACH_DRAFT_TEMPLATES.forEach { tpl ->
            val draft = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave1Logic.buildOutreachDraft(state, tpl.id, "pack-358")
            assertFalse(draft.body.contains(secretUnitNote))
            assertFalse(draft.body.contains(secretRtNote))
        }
        val key3Draft = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave1Logic.buildOutreachDraft(state, "pre-visit-checkin", "pack-358")
        assertTrue(key3Draft.body.contains("Hi Terence"))
        assertEquals(listOf("terence@example.org"), key3Draft.recipientEmails)

        // Oley RT Sign-In QR & 44-Unit Attendance Streaks
        val streakEval = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave1Logic.evaluateRtAttendanceStreaks(state)
        assertEquals(3, streakEval.loggedMonthsCount)
        val p358Streak = streakEval.mySixStreaks.first { it.unitCode == "P-358B" }
        val p307Streak = streakEval.mySixStreaks.first { it.unitCode == "P-307F" }
        assertEquals(3, p358Streak.consecutiveMonthsPresent)
        assertFalse(p358Streak.missedThreePlusConsecutive)
        assertEquals(0, p307Streak.consecutiveMonthsPresent)
        assertTrue(p307Streak.missedThreePlusConsecutive)
        assertTrue(streakEval.districtUnitsMissedThreePlusCodes.contains("P-307F"))
        val (qrText, rtPosterTxt) = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave1Logic.buildRtSignInPosterAndStreakText(state)
        assertTrue(qrText.startsWith("FFH1|RT_SIGNIN|"))
        assertFalse(rtPosterTxt.contains(secretRtNote))

        // Troop 377F Parent Info Sheet
        val sheetEval = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave1Logic.evaluateTroop377ParentInfoSheet(state)
        assertTrue(sheetEval.isParentSheetComplete)
        val sheetTxt = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave1Logic.buildTroop377ParentInfoSheetText(state)
        assertTrue(sheetTxt.contains("PINNACLE RIDGE SHAKEDOWN"))
        assertTrue(sheetTxt.contains("$22.50"))
        assertTrue(sheetTxt.contains("Parts A & B"))

        // 2027 Age-Appropriate Activity Matrix
        val rangeRow = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave1Logic.getAgeAppropriate2027ActivityRow("archery-bb-and-shooting-sports")
        assertTrue(rangeRow.lionsTigersRule.contains("Lions prohibited from BB guns"))
        assertTrue(com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave1Logic.formatAgeAppropriate2027ShareText(rangeRow).contains("RANGE & TARGET ACTIVITIES"))

        // Watch snapshot serialization check
        val watchJson = org.json.JSONObject(
            com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge.buildWatchSnapshotJson(
                state,
                LocalDate.of(2027, 3, 20)
            )
        )
        assertEquals(2, watchJson.getInt("meetingObservedUnitsCount"))
        assertEquals(3, watchJson.getInt("rtArchivedMonthsCount"))
        assertTrue(watchJson.getBoolean("parentSheetReady"))

        // Full JSON codec round-trip
        val decoded = FieldhouseSeedAndCodec.decodeFromJson(FieldhouseSeedAndCodec.encodeToJson(state))
        assertEquals("Terence Wade, William Lander", decoded.season2Wave1Operations.visitScratchpad.leadersPresentNote)
        assertTrue(decoded.season2Wave1Operations.meetingObservationsByUnit["pack-358"]?.pacingAndClosingMinuteOnTime == true)
        assertEquals(3, decoded.season2Wave1Operations.rtMonthlyAttendanceHistory.size)
        assertEquals(22.5, decoded.season2Wave1Operations.troop377ParentInfoSheet.perScoutFeeDollars, 0.001)

        // Selective clear isolation across unit:pack-358, frontier-rt, and troop-377
        val (afterPack358Clear, _, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic.applySelectiveSectionClear(decoded, "unit:pack-358")
        assertTrue(afterPack358Clear.season2Wave1Operations.visitScratchpad.leadersPresentNote.isBlank())
        assertFalse(afterPack358Clear.season2Wave1Operations.meetingObservationsByUnit["pack-358"]?.youthLedOpeningAndFlags == true)
        assertTrue(afterPack358Clear.season2Wave1Operations.meetingObservationsByUnit["troop-585"]?.youthLedOpeningAndFlags == true)
        assertEquals(3, afterPack358Clear.season2Wave1Operations.rtMonthlyAttendanceHistory.size)

        val (afterRtClear, _, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic.applySelectiveSectionClear(afterPack358Clear, "frontier-rt")
        assertTrue(afterRtClear.season2Wave1Operations.rtMonthlyAttendanceHistory.isEmpty())
        assertEquals(22.5, afterRtClear.season2Wave1Operations.troop377ParentInfoSheet.perScoutFeeDollars, 0.001)

        val (afterT377Clear, _, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic.applySelectiveSectionClear(afterRtClear, "troop-377")
        assertEquals(0.0, afterT377Clear.season2Wave1Operations.troop377ParentInfoSheet.perScoutFeeDollars, 0.001)
        assertTrue(afterT377Clear.season2Wave1Operations.meetingObservationsByUnit["troop-585"]?.youthLedOpeningAndFlags == true)
    }

    @Test
    fun v590Season2Wave2MetricsTrendsSeasonalCadenceDistrictMomentumEventCapacityTroopRunwayAndTimelineWork() {
        val base = FieldhouseSeedAndCodec.createSeedState()
        val testToday = LocalDate.of(2027, 4, 10)

        // 1. Clean-slate assertions (zero fake numbers)
        val cleanTrends = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave2Logic.evaluatePortfolioMetricsTrends(base)
        assertEquals(0, cleanTrends.unitsWithMetricsCount)
        assertEquals(0, cleanTrends.unitsWithSnapshotsCount)
        assertEquals(0, cleanTrends.totalPositiveDeltasCount)
        assertEquals(0, com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave2Logic.evaluatePortfolioSeasonalCadenceForecast(base, testToday).unitsOnFivePlusPaceCount)
        assertFalse(com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave2Logic.evaluateDistrictEventCapacityForecast(base).isConfigured)
        assertFalse(com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave2Logic.evaluateTroop377SeasonalRunway(base).isConfigured)

        // 2. Confidentiality guardrails + real snapshot deltas & seasonal forecasts
        val secretUnitNote = "CONFIDENTIAL_S2W2_UNIT_STRUGGLE_PRIVATE"
        val secretRtNote = "PRIVATE_S2W2_COMMISSIONER_RT_NOTE"

        // Stamp a baseline snapshot on pack-358 (Size 20 -> current Size 24, Training 75% -> 90%)
        val pack358Baseline = base.units.first { it.id == "pack-358" }.copy(
            confidentialCoachingNote = secretUnitNote,
            unitMetrics = com.chadgeist.frontierfieldhouse.model.OfficialUnitMetricsKt(
                training = "75%",
                size = "20",
                retention = "82%"
            )
        )
        val pack358Stamped = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave2Logic
            .stampUnitMetricsHistorySnapshot(pack358Baseline, "2027-02-15")
            .copy(
                unitMetrics = com.chadgeist.frontierfieldhouse.model.OfficialUnitMetricsKt(
                    training = "90%",
                    size = "24",
                    retention = "82%"
                )
            )

        val rtHist = listOf(
            com.chadgeist.frontierfieldhouse.model.RtMonthlyAttendanceSnapshotKt(
                id = "rtm-2027-03",
                monthIso = "2027-03",
                presentUnitCodes = listOf("P-358B", "P-585F", "T-358B", "T-377F", "T-585F"),
                updatedAt = "2027-03-10T20:00:00Z"
            ),
            com.chadgeist.frontierfieldhouse.model.RtMonthlyAttendanceSnapshotKt(
                id = "rtm-2027-02",
                monthIso = "2027-02",
                presentUnitCodes = listOf("P-358B", "T-358B", "T-377F"),
                updatedAt = "2027-02-10T20:00:00Z"
            )
        )

        val contacts = (1..3).map { idx ->
            com.chadgeist.frontierfieldhouse.model.UnitContactEntry(
                id = "cnt-s2w2-$idx",
                unitId = "pack-358",
                unitName = "Pack 358",
                contactDate = "2027-0$idx-15",
                contactFormat = "In-Person Visit",
                leadersSpokenWith = "Terence Wade",
                strengthsObserved = "Strong den program",
                collaborativeGoals = "Spring recruiting",
                followUpAction = "",
                followUpDueDate = "",
                syncedToMyScouting = true,
                createdAt = "2027-0$idx-15T12:00:00Z",
                updatedAt = "2027-0$idx-15T12:00:00Z"
            )
        }

        val state = base.copy(
            units = base.units.map { if (it.id == "pack-358") pack358Stamped else it },
            contacts = contacts,
            roundtable = base.roundtable.copy(commissionerPrivateNotes = secretRtNote),
            districtOpsV410 = base.districtOpsV410.copy(
                rtPresentUnitCodes = listOf("P-307F", "P-358B", "T-358B", "T-377F", "T-585F")
            ),
            fundraiserCalculator = base.fundraiserCalculator.copy(
                originalGlazedDozens = 100
            ),
            wave5Operations = base.wave5Operations.copy(
                fundraiserSettlement = base.wave5Operations.fundraiserSettlement.copy(
                    glazedSellPrice = 14.0,
                    glazedWholesaleCost = 8.0
                )
            ),
            season2Wave1Operations = base.season2Wave1Operations.copy(
                rtMonthlyAttendanceHistory = rtHist
            ),
            season2Wave2Operations = base.season2Wave2Operations.copy(
                unitSeasonalForecastByUnit = base.season2Wave2Operations.unitSeasonalForecastByUnit + mapOf(
                    "pack-358" to com.chadgeist.frontierfieldhouse.model.UnitSeasonalCadenceForecastPlanKt(
                        unitId = "pack-358",
                        seasonalPriorityFocus = "Spring Crossover",
                        targetNextVisitMonth = "2027-05",
                        plannedAdditionalContacts90d = 2,
                        feb2028CommonCycleAligned = true
                    ),
                    "troop-585" to com.chadgeist.frontierfieldhouse.model.UnitSeasonalCadenceForecastPlanKt(
                        unitId = "troop-585",
                        seasonalPriorityFocus = "Summer Camp Prep",
                        plannedAdditionalContacts90d = 5,
                        feb2028CommonCycleAligned = true
                    )
                ),
                districtMomentumTargets = com.chadgeist.frontierfieldhouse.model.FrontierDistrictMomentumTargetsKt(
                    springRecruitingPacksTargetCount = 14,
                    summerCampTroopsTargetCount = 22,
                    targetRtTurnoutUnitsCount = 20,
                    seasonalDistrictFocusNote = "Spring Pack join-night coaching & HMSR readiness"
                ),
                districtEventCapacityForecast = com.chadgeist.frontierfieldhouse.model.DistrictEventCapacityForecastPlanKt(
                    eventTitle = "Frontier Klondike Derby",
                    priorYearYouthCount = 120,
                    priorYearPatrolsOrDensCount = 15,
                    expectedGrowthPct = 20,
                    targetPatrolsPerStation = 2
                ),
                troop377SeasonalRunway = com.chadgeist.frontierfieldhouse.model.Troop377SeasonalRunwayPlanKt(
                    activeYouthRosterCount = 20,
                    projectedOutingTurnoutPct = 75,
                    plannedCampoutsNext6Months = 4,
                    estimatedSubsidyPerScoutPerCampoutDollars = 5.0,
                    targetSummerCampReserveDollars = 500.0,
                    currentEventReserveDollars = 400.0,
                    treasurerRunwayNote = "Feb 8 Krispy Kreme proceeds cover spring campouts"
                )
            )
        )

        // Metrics Trend Sparkbars & Snapshot Deltas
        val trendEval = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave2Logic.evaluatePortfolioMetricsTrends(state)
        assertEquals(1, trendEval.unitsWithMetricsCount)
        assertEquals(1, trendEval.unitsWithSnapshotsCount)
        assertEquals(2, trendEval.totalPositiveDeltasCount)
        val p358Trend = trendEval.rows.first { it.unitId == "pack-358" }
        val sizeCol = p358Trend.columns.first { it.key == "size" }
        assertEquals("up", sizeCol.direction)
        assertEquals("▲ +4", sizeCol.deltaBadge)
        val trendBrief = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave2Logic.buildMetricsTrendBriefText(state)
        assertTrue(trendBrief.contains("▲ +4"))
        assertFalse(trendBrief.contains(secretUnitNote))

        // 90-Day Visit Cadence & Feb 2028 Forecast
        val cadenceEval = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave2Logic.evaluatePortfolioSeasonalCadenceForecast(state, testToday)
        assertEquals(2, cadenceEval.unitsOnFivePlusPaceCount)
        assertEquals(2, cadenceEval.feb2028AlignedUnitsCount)
        val cadenceTxt = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave2Logic.buildSeasonalCadenceForecastText(state, testToday)
        assertTrue(cadenceTxt.contains("Spring Crossover"))
        assertFalse(cadenceTxt.contains(secretUnitNote))

        // Frontier District 44-Unit Momentum
        val momEval = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave2Logic.evaluateFrontierDistrictMomentum(state)
        assertEquals(5, momEval.tonightPresentTotal)
        assertEquals(2, momEval.tonightPacksPresent)
        assertEquals(3, momEval.tonightTroopsPresent)
        assertEquals(2, momEval.monthOverMonthDelta)
        assertEquals(15, momEval.targetTurnoutGap)
        val momTxt = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave2Logic.buildFrontierDistrictMomentumBriefText(state)
        assertTrue(momTxt.contains("+2 units vs. prior archived month"))
        assertFalse(momTxt.contains(secretRtNote))

        // District Event Capacity Forecaster (120 * 1.2 = 144 youth, 15 * 1.2 = 18 patrols -> 9 stations -> 20 adults)
        val capEval = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave2Logic.evaluateDistrictEventCapacityForecast(state)
        assertTrue(capEval.isConfigured)
        assertEquals(144, capEval.projectedYouthCount)
        assertEquals(18, capEval.projectedPatrolsOrDensCount)
        assertEquals(9, capEval.recommendedStationsCount)
        assertEquals(20, capEval.recommendedAdultStaffMin)

        // Troop 377F Seasonal Runway (20 * 75% = 15 Scouts * 4 trips * $5 = $300 + $500 HMSR = $800 need; $400 reserve + $600 net fundraiser = $1000 -> +$200 surplus)
        val runwayEval = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave2Logic.evaluateTroop377SeasonalRunway(state)
        assertEquals(15, runwayEval.projectedScoutsPerCampout)
        assertEquals(800.0, runwayEval.totalSixMonthBudgetNeedDollars, 0.01)
        assertEquals(600.0, runwayEval.netFundraiserProceedsDollars, 0.01)
        assertEquals(1000.0, runwayEval.totalAvailableRunwayDollars, 0.01)
        assertEquals(200.0, runwayEval.surplusOrGapDollars, 0.01)
        assertTrue(runwayEval.isRunwayFunded)

        // 2027 Transition Timeline Referee
        val feb28Rule = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave2Logic.getTransition2027TimelineMilestone("feb-2028-common-unit-renewal-cycle")
        assertTrue(feb28Rule.verdictBadge.contains("UNIT-MANAGED"))
        assertTrue(com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave2Logic.formatTransition2027TimelineShareText(feb28Rule).contains("FEB 2028 COMMON CHARTER CYCLE"))

        // Watch snapshot serialization check
        val watchJson = org.json.JSONObject(
            com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge.buildWatchSnapshotJson(state, testToday)
        )
        assertEquals(1, watchJson.getInt("metricsSnapshotUnitsCount"))
        assertEquals(2, watchJson.getInt("unitsOnFivePlusPaceCount"))
        assertTrue(watchJson.getBoolean("troopRunwayFunded"))

        // Full JSON codec round-trip
        val decoded = FieldhouseSeedAndCodec.decodeFromJson(FieldhouseSeedAndCodec.encodeToJson(state))
        assertEquals("Spring Crossover", decoded.season2Wave2Operations.unitSeasonalForecastByUnit["pack-358"]?.seasonalPriorityFocus)
        assertEquals(20, decoded.season2Wave2Operations.districtMomentumTargets.targetRtTurnoutUnitsCount)
        assertEquals("Frontier Klondike Derby", decoded.season2Wave2Operations.districtEventCapacityForecast.eventTitle)
        assertEquals(400.0, decoded.season2Wave2Operations.troop377SeasonalRunway.currentEventReserveDollars, 0.001)

        // Selective clear isolation across unit:pack-358, frontier-rt, and troop-377
        val (afterPack358Clear, _, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic.applySelectiveSectionClear(decoded, "unit:pack-358")
        assertTrue(afterPack358Clear.season2Wave2Operations.unitSeasonalForecastByUnit["pack-358"]?.seasonalPriorityFocus.isNullOrBlank())
        assertEquals("Summer Camp Prep", afterPack358Clear.season2Wave2Operations.unitSeasonalForecastByUnit["troop-585"]?.seasonalPriorityFocus)
        assertEquals(20, afterPack358Clear.season2Wave2Operations.districtMomentumTargets.targetRtTurnoutUnitsCount)

        val (afterRtClear, _, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic.applySelectiveSectionClear(afterPack358Clear, "frontier-rt")
        assertEquals(0, afterRtClear.season2Wave2Operations.districtMomentumTargets.targetRtTurnoutUnitsCount)
        assertTrue(afterRtClear.season2Wave2Operations.districtEventCapacityForecast.eventTitle.isBlank())
        assertEquals(400.0, afterRtClear.season2Wave2Operations.troop377SeasonalRunway.currentEventReserveDollars, 0.001)

        val (afterT377Clear, _, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic.applySelectiveSectionClear(afterRtClear, "troop-377")
        assertEquals(0.0, afterT377Clear.season2Wave2Operations.troop377SeasonalRunway.currentEventReserveDollars, 0.001)
        assertEquals("Summer Camp Prep", afterT377Clear.season2Wave2Operations.unitSeasonalForecastByUnit["troop-585"]?.seasonalPriorityFocus)
    }

    @Test
    fun v5100Season2Wave3CubProgramBalooAolRetentionRtClinicDistrictCubEventTroopOpenHouseAndRefereeWork() {
        val base = FieldhouseSeedAndCodec.createSeedState()

        // 1. Clean-slate assertions (zero fake numbers)
        val cleanProg = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave3Logic.evaluatePortfolioProgramCoaching(base)
        assertEquals(0, cleanProg.balooReadyPacksCount)
        assertEquals(0, cleanProg.allSignatureEventsReadyUnitsCount)
        val cleanAol = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave3Logic.evaluatePortfolioAolRetention(base)
        assertEquals(0, cleanAol.totalGraduatingAolCount)
        assertEquals(0, cleanAol.totalCommittedToTroopCount)
        assertEquals(null, cleanAol.portfolioRetentionPct)
        assertFalse(com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave3Logic.evaluateRtCubBreakoutClinic(base).isClinicReady)
        assertFalse(com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave3Logic.evaluateDistrictCubFamilyEvent(base).isEventReady)
        assertFalse(com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave3Logic.evaluateTroop377AolOpenHouse(base).isHostingReady)

        // 2. Confidentiality guardrails + populated Season 2 Wave 3 state
        val secretUnitNote = "CONFIDENTIAL_S2W3_PACK_COACHING_STRUGGLE"
        val secretRtNote = "PRIVATE_S2W3_RT_COMMISSIONER_NOTE"

        val state = base.copy(
            units = base.units.map { u ->
                if (u.id == "pack-358") u.copy(confidentialCoachingNote = secretUnitNote) else u
            },
            roundtable = base.roundtable.copy(
                nextMeetingDate = "2027-02-10",
                commissionerPrivateNotes = secretRtNote
            ),
            season2Wave3Operations = base.season2Wave3Operations.copy(
                unitProgramCoachingByUnit = base.season2Wave3Operations.unitProgramCoachingByUnit + mapOf(
                    "pack-358" to com.chadgeist.frontierfieldhouse.model.CubPackProgramAndCrossoverPlanKt(
                        unitId = "pack-358",
                        activeDensOrPatrolsCount = 6,
                        balooOrIolsTrainedAdultsCount = 2,
                        pinewoodOrShakedownPlanned = true,
                        blueAndGoldOrCrossoverPlanned = true,
                        summertimeOutdoorTrackReady = true,
                        programCoachingHighlightNote = "Two parents registered for spring HMC BALOO"
                    ),
                    "pack-585" to com.chadgeist.frontierfieldhouse.model.CubPackProgramAndCrossoverPlanKt(
                        unitId = "pack-585",
                        activeDensOrPatrolsCount = 5,
                        balooOrIolsTrainedAdultsCount = 1,
                        pinewoodOrShakedownPlanned = true
                    )
                ),
                packAolRetentionByPack = base.season2Wave3Operations.packAolRetentionByPack + mapOf(
                    "pack-358" to com.chadgeist.frontierfieldhouse.model.PackAolRetentionMatchPlanKt(
                        unitId = "pack-358",
                        graduatingAolCount = 8,
                        committedToTroopCount = 7,
                        undecidedFamiliesCount = 1,
                        troopCampoutOrMeetingVisited = true,
                        myScoutingTransferWalkthroughDone = true,
                        targetTroopCodesNote = "T-358B, T-377F"
                    ),
                    "pack-333" to com.chadgeist.frontierfieldhouse.model.PackAolRetentionMatchPlanKt(
                        unitId = "pack-333",
                        graduatingAolCount = 4,
                        committedToTroopCount = 2,
                        undecidedFamiliesCount = 2,
                        troopCampoutOrMeetingVisited = false,
                        targetTroopCodesNote = "T-377F"
                    )
                ),
                rtCubBreakoutClinic = com.chadgeist.frontierfieldhouse.model.RtCubBreakoutClinicPlanKt(
                    featuredRankOrAdventureFocus = "Pinewood Inspection & AOL Outdoor Adventurer",
                    cubBreakoutFacilitatorAdult = "Chad Geist",
                    handsOnPropOrCraftReady = true,
                    balooAndDayCampDatesAnnounced = true,
                    aolTroopOpenHouseFlyerShared = true,
                    takeHomeLeaderTipNote = "Keep Pinewood power saws adult-operated behind a safety line"
                ),
                districtCubFamilyEvent = com.chadgeist.frontierfieldhouse.model.DistrictCubFamilyEventPlanKt(
                    cubEventTitle = "Frontier District Pinewood Championship",
                    eventDate = "2027-03-20",
                    registeredCubPacksCount = 12,
                    estimatedCubYouthCount = 95,
                    balooOrRangeCertVerified = true,
                    scaleTrackOrGearTested = true,
                    familyWelcomeAndJoinTableReady = true
                ),
                troop377AolOpenHouse = com.chadgeist.frontierfieldhouse.model.Troop377AolOpenHousePlanKt(
                    openHouseDate = "2027-02-22",
                    invitedPackCodesNote = "Pack 333F, Pack 307F, Pack 585F",
                    expectedVisitingAolCount = 11,
                    youthTroopGuidesAndSplAssigned = true,
                    handsOnSkillStationReady = true,
                    parentQaAndGearDisplayReady = true,
                    hostLeadAdult = "Chad Geist"
                )
            )
        )

        // Cub Pack BALOO & Signature Milestones
        val progEval = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave3Logic.evaluatePortfolioProgramCoaching(state)
        assertEquals(2, progEval.balooReadyPacksCount)
        assertEquals(1, progEval.allSignatureEventsReadyUnitsCount)
        val p358Prog = progEval.rows.first { it.unitId == "pack-358" }
        assertTrue(p358Prog.outdoorBenchStrong)
        val progBrief = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave3Logic.buildUnitProgramCoachingBriefText(state)
        assertTrue(progBrief.contains("2+ Bench ✓"))
        assertFalse(progBrief.contains(secretUnitNote))

        // 4-Pack AOL-to-Troop Retention Matchmaker (9/12 = 75%)
        val aolEval = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave3Logic.evaluatePortfolioAolRetention(state)
        assertEquals(12, aolEval.totalGraduatingAolCount)
        assertEquals(9, aolEval.totalCommittedToTroopCount)
        assertEquals(3, aolEval.totalUndecidedFamiliesCount)
        assertEquals(75, aolEval.portfolioRetentionPct)
        val aolBrief = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave3Logic.buildAolRetentionMatchmakerBriefText(state)
        assertTrue(aolBrief.contains("9/12 AOL youth committed (75%)"))
        assertFalse(aolBrief.contains(secretUnitNote))

        // Oley RT Cub Breakout Clinic
        val clinicEval = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave3Logic.evaluateRtCubBreakoutClinic(state)
        assertTrue(clinicEval.isClinicReady)
        val clinicPromo = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave3Logic.buildRtCubBreakoutPromoText(state)
        assertTrue(clinicPromo.contains("Pinewood Inspection"))
        assertFalse(clinicPromo.contains(secretRtNote))

        // District Cub Family Event (12/18 = 67%)
        val cubEv = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave3Logic.evaluateDistrictCubFamilyEvent(state)
        assertTrue(cubEv.isEventReady)
        assertEquals(67, cubEv.packParticipationPct)

        // Troop 377F AOL Open House Hosting
        val hostEv = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave3Logic.evaluateTroop377AolOpenHouse(state)
        assertTrue(hostEv.isHostingReady)
        assertTrue(com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave3Logic.buildTroop377AolOpenHouseInviteText(state).contains("Pack 333F"))

        // 2027 Cub & AOL GTSS Referee
        val tentRule = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave3Logic.getCubAndAol2027PolicyRuling("cub-family-and-youth-tenting")
        assertTrue(tentRule.verdictBadge.contains("OWN PARENT PERMITTED IN CUBS ONLY"))
        assertTrue(com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave3Logic.formatCubAndAol2027ShareText(tentRule).contains("CUB PARENT VS. YOUTH TENTING"))

        // Watch snapshot serialization check
        val watchJson = org.json.JSONObject(
            com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge.buildWatchSnapshotJson(
                state,
                LocalDate.of(2027, 2, 12)
            )
        )
        assertEquals(2, watchJson.getInt("balooReadyPacksCount"))
        assertEquals(9, watchJson.getInt("aolCommittedTotalCount"))
        assertTrue(watchJson.getBoolean("troopAolHostReady"))

        // Full JSON codec round-trip
        val decoded = FieldhouseSeedAndCodec.decodeFromJson(FieldhouseSeedAndCodec.encodeToJson(state))
        assertEquals(2, decoded.season2Wave3Operations.unitProgramCoachingByUnit["pack-358"]?.balooOrIolsTrainedAdultsCount)
        assertEquals(7, decoded.season2Wave3Operations.packAolRetentionByPack["pack-358"]?.committedToTroopCount)
        assertEquals("Chad Geist", decoded.season2Wave3Operations.rtCubBreakoutClinic.cubBreakoutFacilitatorAdult)
        assertEquals(12, decoded.season2Wave3Operations.districtCubFamilyEvent.registeredCubPacksCount)
        assertEquals(11, decoded.season2Wave3Operations.troop377AolOpenHouse.expectedVisitingAolCount)

        // Selective clear isolation across unit:pack-358, frontier-rt, and troop-377
        val (afterPack358Clear, _, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic.applySelectiveSectionClear(decoded, "unit:pack-358")
        assertEquals(0, afterPack358Clear.season2Wave3Operations.unitProgramCoachingByUnit["pack-358"]?.balooOrIolsTrainedAdultsCount)
        assertEquals(0, afterPack358Clear.season2Wave3Operations.packAolRetentionByPack["pack-358"]?.committedToTroopCount)
        assertEquals(1, afterPack358Clear.season2Wave3Operations.unitProgramCoachingByUnit["pack-585"]?.balooOrIolsTrainedAdultsCount)
        assertEquals(2, afterPack358Clear.season2Wave3Operations.packAolRetentionByPack["pack-333"]?.committedToTroopCount)
        assertEquals(12, afterPack358Clear.season2Wave3Operations.districtCubFamilyEvent.registeredCubPacksCount)

        val (afterRtClear, _, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic.applySelectiveSectionClear(afterPack358Clear, "frontier-rt")
        assertTrue(afterRtClear.season2Wave3Operations.rtCubBreakoutClinic.featuredRankOrAdventureFocus.isBlank())
        assertEquals(0, afterRtClear.season2Wave3Operations.districtCubFamilyEvent.registeredCubPacksCount)
        assertEquals(11, afterRtClear.season2Wave3Operations.troop377AolOpenHouse.expectedVisitingAolCount)

        val (afterT377Clear, _, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic.applySelectiveSectionClear(afterRtClear, "troop-377")
        assertEquals(0, afterT377Clear.season2Wave3Operations.troop377AolOpenHouse.expectedVisitingAolCount)
        assertEquals(1, afterT377Clear.season2Wave3Operations.unitProgramCoachingByUnit["pack-585"]?.balooOrIolsTrainedAdultsCount)
    }

    @Test
    fun v5110Season2Wave4KlondikeSledsWindchillRadioRelayRtOutdoorPromoTroopCampsiteAndWinterRefereeWork() {
        val base = FieldhouseSeedAndCodec.createSeedState()

        // 1. Clean-slate baseline: zero fake counts, weather reading unset, hmsr preset default
        val cleanOutdoor = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave4Logic.evaluatePortfolioOutdoorReadiness(base)
        assertEquals(0, cleanOutdoor.registeredUnitsCount)
        assertEquals(0, cleanOutdoor.fieldReadyUnitsCount)
        assertEquals(0, cleanOutdoor.totalSledsOrPatrolsCount)
        val cleanKsi = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave4Logic.evaluateKlondikeSledInspection(base)
        assertEquals(0, cleanKsi.plan.sledsInspectedCount)
        assertFalse(cleanKsi.isInspectionStationReady)
        val cleanCw = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave4Logic.evaluateColdWeatherSafety(base)
        assertEquals("UNSET", cleanCw.postureCode)
        val cleanRadio = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave4Logic.evaluateOfflineRadioRelay(base)
        assertEquals("hmsr", cleanRadio.preset.id)
        assertFalse(cleanRadio.isCommsPlanComplete)
        assertEquals(0, com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave4Logic.evaluateRtOutdoorPromoTracker(base).totalRegisteredUnitsCount)
        assertFalse(com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave4Logic.evaluateTroop377CampsiteDuty(base).isCampsiteReady)

        // 2. Confidentiality guardrails + populated Season 2 Wave 4 state
        val secretUnitNote = "CONFIDENTIAL_S2W4_TROOP_COACHING_STRUGGLE"
        val secretRtNote = "PRIVATE_S2W4_RT_COMMISSIONER_NOTE"

        val state = base.copy(
            units = base.units.map { u ->
                if (u.id == "troop-358") u.copy(confidentialCoachingNote = secretUnitNote) else u
            },
            roundtable = base.roundtable.copy(
                nextMeetingDate = "2027-01-13",
                commissionerPrivateNotes = secretRtNote
            ),
            season2Wave4Operations = base.season2Wave4Operations.copy(
                unitOutdoorReadinessByUnit = base.season2Wave4Operations.unitOutdoorReadinessByUnit + mapOf(
                    "troop-358" to com.chadgeist.frontierfieldhouse.model.UnitOutdoorCamporeeReadinessPlanKt(
                        unitId = "troop-358",
                        registeredForNextDistrictEvent = true,
                        sledsOrPatrolsEnteredCount = 2,
                        coldOrWetWeatherShakedownDone = true,
                        twoDeepOutdoorAdultsConfirmed = true,
                        outdoorCoachingNote = "Two sleds prepped with spare mittens"
                    ),
                    "pack-585" to com.chadgeist.frontierfieldhouse.model.UnitOutdoorCamporeeReadinessPlanKt(
                        unitId = "pack-585",
                        registeredForNextDistrictEvent = true,
                        sledsOrPatrolsEnteredCount = 1,
                        coldOrWetWeatherShakedownDone = false,
                        twoDeepOutdoorAdultsConfirmed = true
                    )
                ),
                klondikeSledInspection = com.chadgeist.frontierfieldhouse.model.KlondikeSledInspectionPlanKt(
                    eventTitle = "Frontier District Klondike Derby @ HMSR",
                    sledsInspectedCount = 16,
                    sledsPassedFullGearCount = 14,
                    tenEssentialsVerified = true,
                    sledBrakeAndTowRopeSafe = true,
                    patrolFirstAidAndBlanketVerified = true,
                    drySocksAndSpareGlovesVerified = true,
                    chiefInspectorAdult = "Chad Geist",
                    inspectionHighlightsNote = "All patrols carried emergency tarps"
                ),
                coldWeatherSafety = com.chadgeist.frontierfieldhouse.model.ColdWeatherSafetyAndWarmingPlanKt(
                    hasWeatherReading = true,
                    ambientTempF = 18,
                    windMph = 15,
                    warmingStationsActiveCount = 2,
                    hotBrothHydrationReady = true,
                    buddyCheckIntervalMinutes = 30,
                    warmingStationLeadAdult = "Andy Rimby"
                ),
                offlineRadioRelay = com.chadgeist.frontierfieldhouse.model.OfflineRadioAndDeadZoneRelayPlanKt(
                    venuePresetId = "blue-mtn-at",
                    primaryCommandChannelNote = "GMRS Ch 7 — Ridge Lead",
                    netControlAdult = "Chad Geist"
                ),
                rtOutdoorPromoTracker = com.chadgeist.frontierfieldhouse.model.RtOutdoorPromoAndCamporeePlanKt(
                    featuredOutdoorEventTitle = "Frontier Winter Klondike",
                    earlyBirdCutoffDate = "2027-01-20",
                    registeredFrontierPacksCount = 8,
                    registeredFrontierTroopsCount = 14,
                    promoDisplayAndLeaderGuideAtRt = true,
                    outdoorPromoLeadAdult = "Chad Geist"
                ),
                troop377CampsiteDuty = com.chadgeist.frontierfieldhouse.model.Troop377CampsiteAndDutyPlanKt(
                    campsiteOrCabinName = "HMSR Mohawk Site",
                    activePatrolsCount = 3,
                    youthTentsCount = 9,
                    adultSoloTentsCount = 4,
                    waterAndWoodPatrolNote = "Raven Patrol",
                    cookAndCleanKpPatrolNote = "Fox Patrol",
                    bearBagAndSumpVerified = true,
                    separateAdultYouthTentingVerified = true,
                    twoYearAgeGapYouthTentingVerified = true,
                    campsiteLeadAdult = "Ryan Parsons"
                )
            )
        )

        // 6-Unit Outdoor Readiness
        val outEval = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave4Logic.evaluatePortfolioOutdoorReadiness(state)
        assertEquals(2, outEval.registeredUnitsCount)
        assertEquals(1, outEval.fieldReadyUnitsCount)
        assertEquals(3, outEval.totalSledsOrPatrolsCount)
        val outBrief = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave4Logic.buildPortfolioOutdoorReadinessBriefText(state)
        assertTrue(outBrief.contains("Field-Ready ✓"))
        assertFalse(outBrief.contains(secretUnitNote))

        // Klondike Sled Inspection (14/16 = 88%) + NWS Windchill (18°F @ 15mph = 4°F -> ORANGE)
        val ksiEval = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave4Logic.evaluateKlondikeSledInspection(state)
        assertTrue(ksiEval.isInspectionStationReady)
        assertEquals(88, ksiEval.passPct)
        val cwEval = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave4Logic.evaluateColdWeatherSafety(state)
        assertEquals(4, cwEval.windChillF)
        assertEquals("ORANGE", cwEval.postureCode)
        assertTrue(cwEval.isWarmingReady)

        // Offline Radio Relay
        val radEval = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave4Logic.evaluateOfflineRadioRelay(state)
        assertTrue(radEval.isCommsPlanComplete)
        assertEquals("GMRS Ch 7 — Ridge Lead", radEval.effectivePrimaryChannel)
        assertTrue(com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave4Logic.buildOfflineRadioCommsCardText(state).contains("Blue Mountain"))

        // Oley RT Outdoor Promo (22/44 = 50%)
        val rtOutEval = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave4Logic.evaluateRtOutdoorPromoTracker(state)
        assertEquals(22, rtOutEval.totalRegisteredUnitsCount)
        assertEquals(50, rtOutEval.districtParticipationPct)
        assertTrue(rtOutEval.isPromoTableReady)
        val rtPromoText = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave4Logic.buildRtOutdoorPromoAnnouncementText(state)
        assertTrue(rtPromoText.contains("22/44 units"))
        assertFalse(rtPromoText.contains(secretRtNote))

        // Troop 377F Campsite Duty & Separate Tenting
        val campEval = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave4Logic.evaluateTroop377CampsiteDuty(state)
        assertTrue(campEval.isCampsiteReady)
        assertTrue(com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave4Logic.buildTroop377CampsiteDutyBriefText(state).contains("HMSR Mohawk Site"))

        // 2027 Winter Camping & Heater Ban Referee
        val heaterRule = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave4Logic.getWinterCamping2027PolicyRuling("tent-flame-and-heater-ban")
        assertTrue(heaterRule.verdictBadge.contains("STRICT BAN"))
        assertTrue(com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave4Logic.formatWinterCamping2027ShareText(heaterRule).contains("COMBUSTION HEATERS"))

        // Watch snapshot serialization check
        val watchJson = org.json.JSONObject(
            com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge.buildWatchSnapshotJson(
                state,
                LocalDate.of(2027, 1, 23)
            )
        )
        assertEquals(1, watchJson.getInt("outdoorReadyUnitsCount"))
        assertEquals(14, watchJson.getInt("klondikeSledsPassedCount"))
        assertEquals("ORANGE", watchJson.getString("coldWeatherPostureCode"))
        assertEquals(4, watchJson.getInt("windChillF"))
        assertTrue(watchJson.getBoolean("troopCampsitePlanReady"))

        // Full JSON codec round-trip
        val decoded = FieldhouseSeedAndCodec.decodeFromJson(FieldhouseSeedAndCodec.encodeToJson(state))
        assertEquals(2, decoded.season2Wave4Operations.unitOutdoorReadinessByUnit["troop-358"]?.sledsOrPatrolsEnteredCount)
        assertEquals(14, decoded.season2Wave4Operations.klondikeSledInspection.sledsPassedFullGearCount)
        assertEquals(18, decoded.season2Wave4Operations.coldWeatherSafety.ambientTempF)
        assertEquals("blue-mtn-at", decoded.season2Wave4Operations.offlineRadioRelay.venuePresetId)
        assertEquals(14, decoded.season2Wave4Operations.rtOutdoorPromoTracker.registeredFrontierTroopsCount)
        assertEquals("HMSR Mohawk Site", decoded.season2Wave4Operations.troop377CampsiteDuty.campsiteOrCabinName)

        // Selective clear isolation across unit:troop-358, frontier-rt, and troop-377
        val (afterT358Clear, _, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic.applySelectiveSectionClear(decoded, "unit:troop-358")
        assertEquals(0, afterT358Clear.season2Wave4Operations.unitOutdoorReadinessByUnit["troop-358"]?.sledsOrPatrolsEnteredCount)
        assertEquals(1, afterT358Clear.season2Wave4Operations.unitOutdoorReadinessByUnit["pack-585"]?.sledsOrPatrolsEnteredCount)
        assertEquals(14, afterT358Clear.season2Wave4Operations.klondikeSledInspection.sledsPassedFullGearCount)

        val (afterRtClear, _, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic.applySelectiveSectionClear(afterT358Clear, "frontier-rt")
        assertEquals(0, afterRtClear.season2Wave4Operations.klondikeSledInspection.sledsInspectedCount)
        assertFalse(afterRtClear.season2Wave4Operations.coldWeatherSafety.hasWeatherReading)
        assertEquals("hmsr", afterRtClear.season2Wave4Operations.offlineRadioRelay.venuePresetId)
        assertEquals(0, afterRtClear.season2Wave4Operations.rtOutdoorPromoTracker.registeredFrontierTroopsCount)
        assertEquals("HMSR Mohawk Site", afterRtClear.season2Wave4Operations.troop377CampsiteDuty.campsiteOrCabinName)

        val (afterT377Clear, _, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic.applySelectiveSectionClear(afterRtClear, "troop-377")
        assertTrue(afterT377Clear.season2Wave4Operations.troop377CampsiteDuty.campsiteOrCabinName.isBlank())
        assertEquals(1, afterT377Clear.season2Wave4Operations.unitOutdoorReadinessByUnit["pack-585"]?.sledsOrPatrolsEnteredCount)
    }

    @Test
    fun v600MajorUpgradeCommandCenterPriorityInboxGlobalSearchSmartCoachingAndWatchSyncWork() {
        val cleanBase = FieldhouseSeedAndCodec.createSeedState()
        val refToday = LocalDate.of(2027, 1, 15)

        // 1. Clean-slate zero-noise check: fresh seed has 0 priority inbox items & defaults to unit-visit mode
        val cleanInbox = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave5Logic
            .evaluateCrossRolePriorityInbox(cleanBase, refToday)
        assertEquals(0, cleanInbox.items.size)
        assertEquals(0, cleanInbox.urgentCount)
        assertEquals("unit-visit", cleanInbox.effectiveMissionMode)

        // 2. Confidentiality firewall + populated cross-role state
        val secretUnitNote = "CONFIDENTIAL_UNIT_STRUGGLE_V600_NEVER_INDEX"
        val secretRtNote = "PRIVATE_DC_HUDDLE_NOTE_V600_NEVER_INDEX"
        val state = cleanBase.copy(
            frontierOnlyFilter = true,
            units = cleanBase.units.map { u ->
                when (u.id) {
                    "pack-307" -> u.copy(
                        charteredOrg = "Oley Community Partner",
                        meetingNight = "Mondays 6:30 PM",
                        confidentialCoachingNote = secretUnitNote,
                        unitMetrics = com.chadgeist.frontierfieldhouse.model.OfficialUnitMetricsKt(
                            training = "68%",
                            size = "22",
                            retention = "91%"
                        )
                    )
                    "pack-358" -> u.copy(
                        charteredOrg = "Birdsboro Civic Hall",
                        meetingNight = "Tuesdays 6:30 PM",
                        unitMetrics = com.chadgeist.frontierfieldhouse.model.OfficialUnitMetricsKt(
                            training = "92%",
                            size = "34",
                            retention = "89%"
                        )
                    )
                    "troop-585" -> u.copy(
                        meetingNight = "Thursdays 7:00 PM"
                    )
                    else -> u
                }
            },
            contacts = listOf(
                // Pack 358 contact 10 days ago with an overdue follow-up & unsynced my.scouting flag
                com.chadgeist.frontierfieldhouse.model.UnitContactEntry(
                    id = "cnt-v600-p358",
                    unitId = "pack-358",
                    unitName = "Pack 358",
                    contactDate = "2027-01-05",
                    contactFormat = "In-Person Visit",
                    leadersSpokenWith = "Terence Wade",
                    strengthsObserved = "High Pinewood Derby engagement",
                    collaborativeGoals = "Finalize AOL Troop visits",
                    followUpAction = "Send Frontier Troop open-house calendar",
                    followUpDueDate = "2027-01-12",
                    followUpCompleted = false,
                    syncedToMyScouting = false,
                    createdAt = "2027-01-05T19:00:00Z",
                    updatedAt = "2027-01-05T19:00:00Z"
                ),
                // Troop 585 contact 40 days ago (35+d red visit gap)
                com.chadgeist.frontierfieldhouse.model.UnitContactEntry(
                    id = "cnt-v600-t585",
                    unitId = "troop-585",
                    unitName = "Troop 585",
                    contactDate = "2026-12-06",
                    contactFormat = "Phone/Text",
                    leadersSpokenWith = "Devin",
                    strengthsObserved = "Winter shakedown scheduled",
                    collaborativeGoals = "Klondike sled roster",
                    followUpAction = "",
                    followUpDueDate = "",
                    followUpCompleted = true,
                    syncedToMyScouting = true,
                    createdAt = "2026-12-06T19:00:00Z",
                    updatedAt = "2026-12-06T19:00:00Z"
                )
            ),
            roundtable = cleanBase.roundtable.copy(
                nextMeetingDate = "2027-01-16", // 1 day out -> auto-resolves to oley-rt!
                workshopMonthTheme = "Klondike Cold-Weather Patrol Method",
                commissionerPrivateNotes = secretRtNote
            ),
            milestones = listOf(
                com.chadgeist.frontierfieldhouse.model.DistrictMilestone(
                    id = "ms-frontier-1",
                    title = "Frontier Klondike Sled Check-In",
                    date = "2027-01-23",
                    category = "District Event",
                    location = "HMSR",
                    isFrontier = true
                ),
                com.chadgeist.frontierfieldhouse.model.DistrictMilestone(
                    id = "ms-council-nonfrontier",
                    title = "Non-Frontier Council Banquet",
                    date = "2027-01-20",
                    category = "Council",
                    location = "Reading",
                    isFrontier = false
                )
            ),
            season2Wave3Operations = cleanBase.season2Wave3Operations.copy(
                packAolRetentionByPack = cleanBase.season2Wave3Operations.packAolRetentionByPack + (
                    "pack-333" to com.chadgeist.frontierfieldhouse.model.PackAolRetentionMatchPlanKt(
                        unitId = "pack-333",
                        graduatingAolCount = 6,
                        committedToTroopCount = 4,
                        undecidedFamiliesCount = 2
                    )
                )
            ),
            season2Wave5Operations = com.chadgeist.frontierfieldhouse.model.Season2Wave5OperationsStateKt(
                activeMissionMode = "auto",
                commandCenterExpanded = true,
                pinnedPriorities = listOf(
                    com.chadgeist.frontierfieldhouse.model.PinnedMissionPriorityItemKt(
                        id = "pin-rt-1",
                        title = "Print Oley RT Table-Tent QR Sheets",
                        roleScope = "roundtable",
                        dueDate = "2027-01-16",
                        completed = false,
                        updatedAt = "2027-01-14T12:00:00Z"
                    ),
                    com.chadgeist.frontierfieldhouse.model.PinnedMissionPriorityItemKt(
                        id = "pin-t377-1",
                        title = "Confirm Feb 8 Krispy Kreme Loading Bays",
                        roleScope = "troop377",
                        dueDate = "2027-01-25",
                        completed = false,
                        updatedAt = "2027-01-14T12:05:00Z"
                    )
                ),
                dismissedAutoPriorityIds = emptyList(),
                coachingFocusUnitId = "pack-307"
            )
        )

        // 3. Sub-10ms Global Offline Search & strict confidentiality firewall
        assertTrue(
            com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave5Logic
                .searchFieldhouseGlobalIndex(state, "CONFIDENTIAL_UNIT_STRUGGLE_V600_NEVER_INDEX")
                .isEmpty()
        )
        assertTrue(
            com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave5Logic
                .searchFieldhouseGlobalIndex(state, "PRIVATE_DC_HUDDLE_NOTE_V600_NEVER_INDEX")
                .isEmpty()
        )
        // Finds portfolio unit, authoritative 44 Frontier units (P-529B, T-0022, T-377F), Oley RT, HMSR, and 2027 Winter/Cub GTSS rules
        val p307Hits = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave5Logic
            .searchFieldhouseGlobalIndex(state, "Oley Community Partner")
        assertTrue(p307Hits.any { it.targetUnitId == "pack-307" })

        val f44PackHits = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave5Logic
            .searchFieldhouseGlobalIndex(state, "P-529B")
        assertTrue(f44PackHits.any { it.badge == "P-529B" })

        val f44Unit0022Hits = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave5Logic
            .searchFieldhouseGlobalIndex(state, "0022")
        assertTrue(f44Unit0022Hits.any { it.badge.contains("0022") })

        val heaterHits = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave5Logic
            .searchFieldhouseGlobalIndex(state, "heater")
        assertTrue(heaterHits.any { it.targetTabKey == "policy2027" })

        val balooHits = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave5Logic
            .searchFieldhouseGlobalIndex(state, "BALOO")
        assertTrue(balooHits.any { it.targetTabKey == "policy2027" })

        // 4. Cross-Role 14-Day Priority Inbox ordering & Frontier-Only Filter enforcement
        val inboxEval = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave5Logic
            .evaluateCrossRolePriorityInbox(state, refToday)
        assertEquals("oley-rt", inboxEval.effectiveMissionMode)
        assertEquals(1, inboxEval.unsyncedContactsCount)
        assertTrue(inboxEval.items.any { it.id == "pin-rt-1" && it.urgencyRank == 0 })
        assertTrue(inboxEval.items.any { it.id == "auto-followup-cnt-v600-p358" && it.urgencyRank == 0 })
        assertTrue(inboxEval.items.any { it.id == "auto-visit-troop-585" && it.dueBadge == "40d gap" })
        assertTrue(inboxEval.items.any { it.id == "auto-unsynced-myscouting" })
        assertTrue(inboxEval.items.any { it.id == "auto-ms-ms-frontier-1" })
        // Non-Frontier council milestone MUST be hidden while frontierOnlyFilter == true
        assertFalse(inboxEval.items.any { it.id == "auto-ms-ms-council-nonfrontier" })

        val gameplanText = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave5Logic
            .buildPriorityInboxGameplanText(state, refToday)
        assertTrue(gameplanText.contains("Print Oley RT Table-Tent QR Sheets"))
        assertFalse(gameplanText.contains(secretUnitNote))

        // 5. Smart Coaching Suggestion Engine deterministic signals & confidential-free prep sheet
        val coachEval = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave5Logic
            .evaluateSmartCoachingSuggestions(state, refToday)
        val s307 = coachEval.suggestions.first { it.unitId == "pack-307" }
        val s358 = coachEval.suggestions.first { it.unitId == "pack-358" }
        val s585 = coachEval.suggestions.first { it.unitId == "troop-585" }
        // Pack 307 has meetingNight entered and 0 logs -> Training 68% (<75%) or BALOO prompt
        assertTrue(s307.signalBadge.contains("Training") || s307.signalBadge.contains("BALOO"))
        assertEquals("Open Follow-Up", s358.signalBadge)
        assertEquals("40d Visit Gap", s585.signalBadge)

        val coachBrief = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave5Logic
            .buildSmartCoachingPrepBriefText(state, null, refToday)
        assertTrue(coachBrief.contains("Open Follow-Up"))
        assertFalse(coachBrief.contains(secretUnitNote))
        assertFalse(coachBrief.contains(secretRtNote))

        // 6. Pixel Watch 4 v6.0 Mission & Priority Glance snapshot + JSON codec round-trip + Selective Clear isolation
        val watchObj = org.json.JSONObject(
            com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge
                .buildWatchSnapshotJson(state, refToday)
        )
        assertEquals("oley-rt", watchObj.getString("activeMissionMode"))
        assertEquals(inboxEval.items.size, watchObj.getInt("priorityInboxTotalCount"))
        assertEquals(inboxEval.urgentCount, watchObj.getInt("priorityInboxUrgentCount"))
        assertTrue(watchObj.getString("smartCoachHeadline").isNotBlank())

        val decoded = FieldhouseSeedAndCodec.decodeFromJson(FieldhouseSeedAndCodec.encodeToJson(state))
        assertFalse(decoded.season2Wave5Operations.commandCenterExpanded)
        assertEquals(2, decoded.season2Wave5Operations.pinnedPriorities.size)
        assertEquals("Print Oley RT Table-Tent QR Sheets", decoded.season2Wave5Operations.pinnedPriorities[0].title)

        val (afterRtClear, _, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic
            .applySelectiveSectionClear(decoded, "frontier-rt")
        assertEquals(1, afterRtClear.season2Wave5Operations.pinnedPriorities.size)
        assertEquals("troop377", afterRtClear.season2Wave5Operations.pinnedPriorities.first().roleScope)

        val (afterT377Clear, _, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic
            .applySelectiveSectionClear(afterRtClear, "troop-377")
        assertTrue(afterT377Clear.season2Wave5Operations.pinnedPriorities.isEmpty())
    }

    @Test
    fun v640Waves6To9CharterVisibilityHmsrWeeklongCommissionerCoverageQrRelaySelfHealerAndFirewallWork() {
        val refToday = java.time.LocalDate.of(2027, 7, 14)
        val secretUnitNote = "CONFIDENTIAL_V640_PACK307_STRUGGLE_DO_NOT_LEAK"
        val secretRtNote = "PRIVATE_V640_DC_HUDDLE_STRUGGLE_DO_NOT_LEAK"

        val baseSeed = FieldhouseSeedAndCodec.createSeedState()
        // Verify clean-slate baseline on Waves 6-9
        assertEquals(0, com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves6To9Logic.evaluatePortfolioCharterAndVisibility(baseSeed).charterAgreementsSignedCount)
        assertEquals(0, com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves6To9Logic.evaluateSixUnitSummerCampReadiness(baseSeed).bookedUnitsCount)
        assertEquals(6, com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves6To9Logic.evaluateFrontier44CommissionerCoverage(baseSeed).coveredTotalCount)

        val all7Days = listOf("sun", "mon", "tue", "wed", "thu", "fri", "sat")
        val sunToFriOnly = listOf("sun", "mon", "tue", "wed", "thu", "fri") // Missing Saturday female coverage initially!

        val stateWithGap = baseSeed.copy(
            units = baseSeed.units.map { u ->
                if (u.id == "pack-307") {
                    u.copy(
                        charteredOrg = "Oley Lutheran Partner",
                        meetingNight = "Tuesdays 6:30 PM",
                        meetingLocation = "Parish Fellowship Hall",
                        confidentialCoachingNote = secretUnitNote
                    )
                } else u
            },
            roundtable = baseSeed.roundtable.copy(
                nextMeetingDate = "2027-08-11",
                workshopMonthTheme = "Fall Recruitment & Popcorn Kickoff",
                commissionerPrivateNotes = secretRtNote
            ),
            districtOpsV410 = baseSeed.districtOpsV410.copy(
                rtPresentUnitCodes = listOf("P-307F", "P-333F", "T-377F", "P-503F", "T-503G", "T-0022")
            ),
            commissionerRecognition = baseSeed.commissionerRecognition.copy(
                basicTrainingCompletedDate = "2026-04-10",
                yptExpirationDate = "2028-04-10",
                continuingEdDate = "2027-03-15",
                roundtablesAttendedThisYear = 8
            ),
            season2Wave6Operations = baseSeed.season2Wave6Operations.copy(
                charterAndVisibilityByUnit = baseSeed.season2Wave6Operations.charterAndVisibilityByUnit + (
                    "pack-307" to UnitCharterAndVisibilityPlanKt(
                        unitId = "pack-307",
                        institutionalHeadName = "Pastor E. Miller",
                        corContactVerified = true,
                        charterAgreementSignedDate = "2027-01-20",
                        executiveVisitCompleted = true,
                        primaryKeyholderAdult = "Cubmaster",
                        backupKeyholderAdult = "Committee Chair",
                        postMeetingRoomResetStandard = true,
                        annualFacilityWalkthroughDone = true,
                        beAScoutPinCoordinatesVerified = true,
                        leadResponseOwnerAdult = "Membership Chair",
                        googleMapsAndBulletinListed = true,
                        localSocialVisibilityActive = true
                    )
                    ),
                districtFlyerChannels = baseSeed.season2Wave6Operations.districtFlyerChannels.mapIndexed { idx, ch ->
                    if (idx < 3) ch.copy(eflyerApproved = true, flyersDistributed = true, civicBoardPosted = true, leadVolunteer = "Abby Wertman")
                    else ch
                },
                troop377ScoutSundayPlan = Troop377ScoutSundayAndCharterPlanKt(
                    eventMode = "Scout Sunday / Sabbath",
                    eventDate = "2027-02-07",
                    youthColorGuardAndGreetersCount = 6,
                    youthImpactReportReady = true,
                    pastorOrIhRecognitionReady = true,
                    coordinatorAdult = "Chad Geist",
                    programNotes = "8:45 AM uniform inspection in narthex"
                )
            ),
            season2Wave7Operations = baseSeed.season2Wave7Operations.copy(
                unitSummerCampByUnit = baseSeed.season2Wave7Operations.unitSummerCampByUnit + (
                    "pack-307" to UnitSummerAndDayCampPlanKt(
                        unitId = "pack-307",
                        campDestination = "HMSR Cub Day Camp",
                        campWeekDates = "July 19-23, 2027",
                        estimatedYouthCount = 14,
                        depositSubmitted = true,
                        campLeaderAdult = "Pack 307 Camp Lead",
                        campershipsReviewed = true
                    )
                    ) + (
                    "troop-358" to UnitSummerAndDayCampPlanKt(
                        unitId = "troop-358",
                        campDestination = "Hawk Mountain Scout Reservation (HMSR)",
                        campWeekDates = "July 11-17, 2027",
                        estimatedYouthCount = 18,
                        depositSubmitted = true,
                        campLeaderAdult = "Terence Wade",
                        campershipsReviewed = true
                    )
                    ),
                hmsrDailyCheckIns = baseSeed.season2Wave7Operations.hmsrDailyCheckIns + (
                    "sun" to HmsrDailyLeaderCheckInItemKt("sun", checkedIn = true, highlightOrActionNote = "All swim checks & med re-checks complete")
                    ) + (
                    "mon" to HmsrDailyLeaderCheckInItemKt("mon", checkedIn = true, highlightOrActionNote = "Trailblazer cohort launched smoothly")
                    ),
                hmsrAdultRotationShifts = listOf(
                    HmsrPartialWeekAdultShiftKt("sh-chad", "Chad Geist", isRegistered21PlusYpt = true, isFemale21Plus = false, coveredDays = all7Days),
                    HmsrPartialWeekAdultShiftKt("sh-ryan", "Ryan Parsons", isRegistered21PlusYpt = true, isFemale21Plus = false, coveredDays = all7Days),
                    HmsrPartialWeekAdultShiftKt("sh-jenna", "Jenna Savitsky", isRegistered21PlusYpt = true, isFemale21Plus = true, coveredDays = sunToFriOnly)
                ),
                hmsrMedicalAndHeatAudit = HmsrMedicalAndHeatSafetyAuditKt(
                    femaleYouthOvernightAttending = true,
                    sundayMedicalRecheckCount = 19,
                    doubleLockedMedBoxVerified = true,
                    dailyHydrationAndHeatIndexChecked = true,
                    buddyBoardAndSiteFirstAidVerified = true,
                    trailblazerFirstYearCount = 7,
                    trailblazerMentorAdult = "Lauren Brensinger",
                    olderHighAdventureCount = 12,
                    highAdventureMentorAdult = "Chad Geist",
                    afternoonPatrolProjectNote = "Pioneering monkey bridge"
                )
            ),
            season2Wave8Operations = baseSeed.season2Wave8Operations.copy(
                peerUcAssignedUnitCodes = listOf("P-101F", "T-101B", "T-101G", "T-377F", "P-307F"), // P-307F is Chad's unit so deduplicated!
                peerHandoffSelectedUnitId = "pack-307",
                peerCoVisitCommissionerName = "Andy Rimby",
                commissionerDegreePlan = CommissionerDegreeProgressPlanKt(
                    serviceStartDate = "2024-09-01",
                    mastersTrackCompleted = true,
                    doctorateProjectOrThesisTopic = "Paired Pack-to-Troop AOL Retention Playbook",
                    doctorateAdvisorAdult = "Andy Rimby",
                    knotsAwardedCount = 2
                ),
                districtMeritNomination = DistrictAwardOfMeritWorksheetKt(
                    nomineeAdultName = "Frontier Volunteer Lead",
                    nomineeRoleAndUnitCode = "District Activities Committee",
                    scoutingTenureYears = 9,
                    noteworthyDistrictServiceNote = "Coordinated First Aid Meet & Klondike logistics",
                    communityServiceNote = "Local volunteer fire & youth athletics",
                    secondingEndorsementsReady = true
                ),
                troop377AdultRecognitionRoster = baseSeed.season2Wave8Operations.troop377AdultRecognitionRoster.mapIndexed { idx, r ->
                    if (idx < 3) r.copy(safeguardingCurrent = true, positionSpecificTrained = true, iolsOutdoorTrained = true, woodBadgeOrKnotEligible = true)
                    else r.copy(safeguardingCurrent = true)
                }
            )
        )

        // 1. Wave 6 assertions (Charter, Facility, Visibility, Flyers, Scout Sunday)
        val charterSummary = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves6To9Logic
            .evaluatePortfolioCharterAndVisibility(stateWithGap)
        assertEquals(1, charterSummary.charterAgreementsSignedCount)
        assertEquals(1, charterSummary.facilityReadyUnitsCount)
        assertEquals(1, charterSummary.visibilityReadyUnitsCount)
        assertTrue(charterSummary.rows.first { it.unitId == "pack-307" }.isFullyPartnerReady)

        val charterBrief = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves6To9Logic
            .buildCharterPartnerAndVisibilityBriefText(stateWithGap)
        assertTrue(charterBrief.contains("Pastor E. Miller"))
        assertFalse(charterBrief.contains(secretUnitNote))

        val flyerEval = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves6To9Logic
            .evaluateDistrictFlyerDistribution(stateWithGap)
        assertEquals(7, flyerEval.channels.size)
        assertEquals(3, flyerEval.approvedCount)
        assertEquals(3, flyerEval.distributedCount)

        val (_, scoutSundayReady) = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves6To9Logic
            .evaluateTroop377ScoutSundayPlan(stateWithGap)
        assertTrue(scoutSundayReady)

        // 2. Wave 7 assertions (6-Unit Summer Camp + HMSR 7-day unbroken two-deep & female-overnight detector)
        val campSummary = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves6To9Logic
            .evaluateSixUnitSummerCampReadiness(stateWithGap)
        assertEquals(2, campSummary.bookedUnitsCount)
        assertEquals(32, campSummary.totalEstimatedYouthCount)

        val hmsrGapEval = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves6To9Logic
            .evaluateTroop377HmsrWeeklongOps(stateWithGap)
        assertEquals(2, hmsrGapEval.checkedInDaysCount)
        assertTrue(hmsrGapEval.unbrokenTwoDeepAll7Days)
        assertFalse(hmsrGapEval.unbrokenFemaleOvernightAll7Days) // Saturday female gap caught!
        assertFalse(hmsrGapEval.rotationFullyCompliant)
        assertTrue(hmsrGapEval.medicalAndHeatReady)

        // Add Lauren Brensinger covering Fri-Sat -> unbroken 7-day female-overnight & two-deep passes!
        val stateCompliant = stateWithGap.copy(
            season2Wave7Operations = stateWithGap.season2Wave7Operations.copy(
                hmsrAdultRotationShifts = stateWithGap.season2Wave7Operations.hmsrAdultRotationShifts +
                    HmsrPartialWeekAdultShiftKt("sh-lauren", "Lauren Brensinger", isRegistered21PlusYpt = true, isFemale21Plus = true, coveredDays = listOf("fri", "sat"))
            )
        )
        val hmsrOkEval = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves6To9Logic
            .evaluateTroop377HmsrWeeklongOps(stateCompliant)
        assertTrue(hmsrOkEval.unbrokenFemaleOvernightAll7Days)
        assertTrue(hmsrOkEval.rotationFullyCompliant)

        // 3. Wave 8 assertions (44-Unit Coverage Heatmap, Sanitized Peer-UC Handoff, Doctorate %, Troop 377F Adult Training)
        val covEval = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves6To9Logic
            .evaluateFrontier44CommissionerCoverage(stateCompliant)
        assertEquals(6, covEval.chadAssignedCodes.size)
        assertEquals(4, covEval.peerAssignedCodes.size) // P-101F, T-101B, T-101G, T-377F
        assertEquals(10, covEval.coveredTotalCount)
        assertEquals(34, covEval.openUnassignedCodes.size)

        val handoffBrief = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves6To9Logic
            .buildSanitizedPeerUcHandoffBriefText(stateCompliant, "pack-307")
        assertTrue(handoffBrief.contains("Andy Rimby"))
        assertTrue(handoffBrief.contains("Oley Lutheran Partner"))
        assertFalse(handoffBrief.contains(secretUnitNote))

        val degEval = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves6To9Logic
            .evaluateCommissionerDegreeAndExcellence(stateCompliant, "2027-07-14")
        assertEquals(100, degEval.doctoratePct)

        val t377AdultEval = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves6To9Logic
            .evaluateTroop377AdultRecognition(stateCompliant)
        assertEquals(5, t377AdultEval.safeguardingCurrentCount)
        assertEquals(3, t377AdultEval.fullyTrainedOutdoorCount)
        assertEquals(3, t377AdultEval.knotEligibleCount)

        // 4. Wave 9 assertions (Multi-Frame FFH2| QR Relay, Storage Self-Healer, Live Confidentiality Firewall, Role Export, 2027 Rulings)
        val qrBundle = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves6To9Logic
            .buildMultiFrameOfflineQrRelay(stateCompliant, mode = "six-unit-matrix", maxChunkChars = 90)
        assertTrue(qrBundle.frames.size >= 2)
        assertTrue(qrBundle.frames.first().startsWith("FFH2|1/${qrBundle.frames.size}|${qrBundle.checksum}|"))

        // Partial scan -> incomplete; reversed out-of-order full scan -> 100% checksum-verified payload!
        val partialReassembly = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves6To9Logic
            .reassembleMultiFrameOfflineQrRelay(qrBundle.frames.first())
        assertFalse(partialReassembly.complete)

        val reversedInput = qrBundle.frames.reversed().joinToString("\n")
        val fullReassembly = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves6To9Logic
            .reassembleMultiFrameOfflineQrRelay(reversedInput)
        assertTrue(fullReassembly.complete)
        assertTrue(fullReassembly.checksumVerified)
        assertEquals(qrBundle.rawPayloadJson, fullReassembly.payloadJson)

        // Corrupt negative counters -> Self-Healer detects and repairs cleanly
        val corrupted = stateCompliant.copy(
            schemaVersion = 2,
            units = stateCompliant.units.map { u -> if (u.id == "pack-307") u.copy(youthMemberCount = -5) else u },
            droppedYouthOutreach = stateCompliant.droppedYouthOutreach.copy(awaitingReply = -3)
        )
        val badHealth = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves6To9Logic
            .evaluateStorageHealthAndIntegrity(corrupted)
        assertFalse(badHealth.isHealthy)
        val (healedState, repairCount) = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves6To9Logic
            .runAutomaticWorkspaceSelfHealer(corrupted)
        assertTrue(repairCount >= 3)
        assertTrue(
            com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves6To9Logic
                .evaluateStorageHealthAndIntegrity(healedState)
                .isHealthy
        )

        // Live Confidentiality Firewall Auditor checks all shareable surfaces (8+) against live secrets + synthetic canaries
        val firewall = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves6To9Logic
            .runConfidentialityFirewallLiveAudit(healedState, refToday)
        assertTrue(firewall.passed)
        assertTrue(firewall.surfacesCheckedCount >= 8)
        assertTrue(firewall.leaksDetected.isEmpty())

        // Selective Role Export strips confidential notes by default
        val sanitizedUnitsExport = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves6To9Logic
            .buildSelectiveRoleExportJson(healedState, "units", includeConfidentialNotes = false)
        assertFalse(sanitizedUnitsExport.contains(secretUnitNote))

        // Global Search indexes Waves 6-9 2027 rulings (COI, Part C, 91U, Digital 1-on-1)
        assertTrue(
            com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave5Logic
                .searchFieldhouseGlobalIndex(healedState, "91U")
                .any { it.targetTabKey == "policy2027" }
        )
        assertTrue(
            com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave5Logic
                .searchFieldhouseGlobalIndex(healedState, "Part C")
                .any { it.targetTabKey == "policy2027" }
        )

        // 5. Pixel Watch 4 snapshot + JSON encode/decode round-trip + Selective Clear isolation
        val watchJson = com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge
            .buildWatchSnapshotJson(healedState, refToday)
        val watchObj = org.json.JSONObject(watchJson)
        assertEquals(1, watchObj.getInt("charterAgreementsSignedCount"))
        assertEquals(2, watchObj.getInt("summerCampUnitsBookedCount"))
        assertTrue(watchObj.getBoolean("hmsrRotationVerified"))
        assertEquals(10, watchObj.getInt("frontierCoveredUnitsCount"))
        assertEquals(3, watchObj.getInt("troop377TrainedAdultsCount"))
        assertTrue(watchObj.getBoolean("firewallAuditPassed"))

        val roundTripped = FieldhouseSeedAndCodec.decodeFromJson(FieldhouseSeedAndCodec.encodeToJson(healedState))
        assertEquals("Pastor E. Miller", roundTripped.season2Wave6Operations.charterAndVisibilityByUnit["pack-307"]?.institutionalHeadName)
        assertEquals(4, roundTripped.season2Wave7Operations.hmsrAdultRotationShifts.size)
        assertEquals(4, roundTripped.season2Wave8Operations.peerUcAssignedUnitCodes.filter { it != "P-307F" }.size)

        val (afterP307Clear, _, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic
            .applySelectiveSectionClear(roundTripped, "unit:pack-307")
        assertEquals("", afterP307Clear.season2Wave6Operations.charterAndVisibilityByUnit["pack-307"]?.institutionalHeadName)
        // Troop 358 summer camp & Frontier RT peer UCs remain untouched!
        assertEquals("Terence Wade", afterP307Clear.season2Wave7Operations.unitSummerCampByUnit["troop-358"]?.campLeaderAdult)
        assertTrue(afterP307Clear.season2Wave8Operations.peerUcAssignedUnitCodes.contains("P-101F"))

        val (afterRtClear, _, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic
            .applySelectiveSectionClear(afterP307Clear, "frontier-rt")
        assertTrue(afterRtClear.season2Wave8Operations.peerUcAssignedUnitCodes.isEmpty())
        assertEquals(0, com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves6To9Logic.evaluateDistrictFlyerDistribution(afterRtClear).approvedCount)

        val (afterT377Clear, _, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic
            .applySelectiveSectionClear(afterRtClear, "troop-377")
        assertTrue(afterT377Clear.season2Wave7Operations.hmsrAdultRotationShifts.isEmpty())
        assertEquals("", afterT377Clear.season2Wave6Operations.troop377ScoutSundayPlan.eventDate)
    }

    @Test
    fun v700Wave10SeasonalModesRollForwardArchiveYoYComparisonDrawerPillsWidgetAndWatchWork() {
        val secretUnitNote = "CONFIDENTIAL_V700_DO_NOT_LEAK_IN_YOY"
        val secretRtNote = "PRIVATE_V700_DC_NOTE_DO_NOT_LEAK_IN_YOY"
        val baseSeed = FieldhouseSeedAndCodec.createSeedState()

        // 1. Automatic Seasonal Lens detection across all 4 Scouting quarters
        assertEquals(
            "fall-recruiting",
            com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave10Logic
                .detectAutoSeasonFromDate(java.time.LocalDate.of(2027, 9, 15))
        )
        assertEquals(
            "winter-klondike-renewal",
            com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave10Logic
                .detectAutoSeasonFromDate(java.time.LocalDate.of(2027, 1, 15))
        )
        assertEquals(
            "spring-crossover",
            com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave10Logic
                .detectAutoSeasonFromDate(java.time.LocalDate.of(2027, 4, 10))
        )
        assertEquals(
            "summer-hmsr",
            com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave10Logic
                .detectAutoSeasonFromDate(java.time.LocalDate.of(2027, 7, 14))
        )

        // Clean-slate baseline starts with 0 fake archived seasons
        assertTrue(baseSeed.season2Wave10Operations.archivedSeasons.isEmpty())

        // 2. Populate authentic 2026-2027 Scouting Year activity and execute Multi-Year Roll-Forward Wizard
        val mayEnd = java.time.LocalDate.of(2027, 5, 28)
        val fiveContactsFor307 = (1..5).map { idx ->
            UnitContactEntry(
                id = "cnt-v700-307-$idx",
                unitId = "pack-307",
                unitName = "Pack 307",
                contactDate = "2027-0$idx-12",
                contactFormat = "In-Person Visit",
                leadersSpokenWith = "Cubmaster",
                strengthsObserved = "Strong den energy",
                collaborativeGoals = "Spring crossover prep",
                followUpAction = "",
                followUpDueDate = "",
                syncedToMyScouting = true,
                createdAt = "2027-0$idx-12T12:00:00Z",
                updatedAt = "2027-0$idx-12T12:00:00Z"
            )
        }

        val activeYearState = baseSeed.copy(
            commissionerRecognition = baseSeed.commissionerRecognition.copy(useScoutingYear = true),
            units = baseSeed.units.map { u ->
                if (u.id == "pack-307") {
                    u.copy(
                        charteredOrg = "Oley Community Church",
                        meetingNight = "Tuesdays 6:30 PM",
                        leaders = listOf(UnitLeader(id = "ldr-307-cm", role = "Cubmaster", name = "Alex Weber", contactNote = "")),
                        confidentialCoachingNote = secretUnitNote
                    )
                } else u
            },
            contacts = fiveContactsFor307,
            roundtable = baseSeed.roundtable.copy(
                location = "Christ Lutheran Church, 325 Covered Bridge Rd, Oley, PA 19547",
                commissionerPrivateNotes = secretRtNote
            ),
            districtOpsV410 = baseSeed.districtOpsV410.copy(
                rtPresentUnitCodes = listOf("P-307F", "P-333F", "P-358B", "T-358B", "T-377F", "P-503F", "T-0022")
            ),
            hmsrCamp = baseSeed.hmsrCamp.copy(youthAttendingCount = 16),
            renewalBridgingChecklist = listOf(
                ChecklistItem("chk-1", "Annual Charter Signed", completed = true)
            ),
            season2Wave10Operations = baseSeed.season2Wave10Operations.copy(
                seasonalLensMode = "spring-crossover",
                activeSeasonLabel = "2026-2027 Scouting Year",
                resetAnnualCheckboxesOnRollForward = true
            )
        )

        val lensEval = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave10Logic
            .evaluateActiveSeasonalLens(activeYearState, mayEnd)
        assertFalse(lensEval.isAutoDetected)
        assertEquals("spring-crossover", lensEval.effectiveSeasonId)
        assertEquals("🌉 Spring", lensEval.meta.wristBadge)

        val preview = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave10Logic
            .previewSeasonRollForward(activeYearState, null, mayEnd)
        assertEquals("2026-2027 Scouting Year", preview.archivingSeasonLabel)
        assertEquals("2027-2028 Scouting Year", preview.nextSeasonLabel)
        assertEquals(6, preview.preservedUnitsCount)
        assertEquals(5, preview.liveStatsToArchive.totalPortfolioContacts)
        assertEquals(1, preview.liveStatsToArchive.unitsAtFivePlusCount)
        assertEquals(7, preview.liveStatsToArchive.rtPeakUnitsPresentCount)

        val (rolledState, archivedRecord) = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave10Logic
            .executeSeasonRollForward(
                state = activeYearState,
                nextSeasonLabelOverride = null,
                seasonHighlightsNote = "Completed 5/5 visits on Pack 307F",
                resetAnnualCheckboxesOverride = true,
                today = mayEnd
            )

        // Verify rosters, chartered partners, venues, and confidential notes stay 100% preserved while annual checkmarks reset!
        assertEquals("2027-2028 Scouting Year", rolledState.season2Wave10Operations.activeSeasonLabel)
        assertEquals(1, rolledState.season2Wave10Operations.archivedSeasons.size)
        assertEquals(5, archivedRecord.totalPortfolioContacts)
        assertEquals("Oley Community Church", rolledState.units.first { it.id == "pack-307" }.charteredOrg)
        assertEquals("Alex Weber", rolledState.units.first { it.id == "pack-307" }.leaders.first().name)
        assertTrue(rolledState.roundtable.location.contains("Christ Lutheran Church"))
        assertTrue(rolledState.districtOpsV410.rtPresentUnitCodes.isEmpty())
        assertFalse(rolledState.renewalBridgingChecklist.first().completed)

        // 3. Side-by-Side YoY Comparison in the new 2027-2028 Scouting Year (Sept 2027) after logging 7 new contacts
        val septNewYear = java.time.LocalDate.of(2027, 9, 20)
        val sevenNewYearContacts = (1..7).map { idx ->
            UnitContactEntry(
                id = "cnt-v700-ny-$idx",
                unitId = if (idx <= 5) "pack-307" else "troop-358",
                unitName = if (idx <= 5) "Pack 307" else "Troop 358",
                contactDate = "2027-09-0${minOf(idx, 9)}",
                contactFormat = "In-Person Visit",
                leadersSpokenWith = "Key 3",
                strengthsObserved = "Fall recruiting launch",
                collaborativeGoals = "School flyers",
                followUpAction = "",
                followUpDueDate = "",
                syncedToMyScouting = true,
                createdAt = "2027-09-0${minOf(idx, 9)}T12:00:00Z",
                updatedAt = "2027-09-0${minOf(idx, 9)}T12:00:00Z"
            )
        }
        val newYearLiveState = rolledState.copy(
            contacts = sevenNewYearContacts + rolledState.contacts,
            districtOpsV410 = rolledState.districtOpsV410.copy(
                rtPresentUnitCodes = listOf("P-307F", "P-333F", "P-358B", "T-358B", "P-585F", "T-585F", "T-377F", "P-101F", "T-101B")
            ),
            hmsrCamp = rolledState.hmsrCamp.copy(youthAttendingCount = 19),
            season2Wave10Operations = rolledState.season2Wave10Operations.copy(seasonalLensMode = "auto")
        )

        val yoy = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave10Logic
            .evaluateYearOverYearComparison(newYearLiveState, null, septNewYear)
        assertTrue(yoy.hasArchive)
        assertEquals(7, yoy.totalContactsLive)
        assertEquals(5, yoy.totalContactsArchived)
        assertEquals(2, yoy.totalContactsDelta)
        assertEquals("YoY +2 Visits", yoy.compactYoYContactsBadge)
        assertEquals(9, yoy.rtPeakLive)
        assertEquals(7, yoy.rtPeakArchived)
        assertEquals(2, yoy.rtPeakDelta)
        assertEquals(19, yoy.troopHmsrYouthLive)
        assertEquals(16, yoy.troopHmsrYouthArchived)

        val yoyBrief = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave10Logic
            .buildYearOverYearExecutiveBriefText(newYearLiveState, null, septNewYear)
        assertTrue(yoyBrief.contains("2027-2028 Scouting Year vs. Baseline: 2026-2027 Scouting Year"))
        assertFalse(yoyBrief.contains(secretUnitNote))
        assertFalse(yoyBrief.contains(secretRtNote))

        // 4. Drawer Consolidation Pass 2 Pills + Fieldhouse 7.0 App Widget Summary + Pixel Watch 4 Seasonal Sync & SET_SEASONAL_LENS
        val pills = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave10Logic
            .buildAllDrawerHeaderSummaryPills(newYearLiveState, septNewYear)
        assertTrue(pills.unitsDrawerPills.any { it.label == "🍂 Fall" })
        assertTrue(pills.unitsDrawerPills.any { it.label == "YoY +2 Visits" })
        assertTrue(pills.rtDrawerPills.any { it.label == "RT Present 9/44" })

        val (widgetEyebrow, _, widgetSubline) = com.chadgeist.frontierfieldhouse.widget.FieldhouseWidgetProvider
            .buildWidgetSummaryLines(newYearLiveState, septNewYear)
        assertEquals("FIELDHOUSE 7.0 • FALL RECRUITING", widgetEyebrow)
        assertTrue(widgetSubline.contains("YoY +2 Visits"))

        val watchObj = org.json.JSONObject(
            com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge
                .buildWatchSnapshotJson(newYearLiveState, septNewYear)
        )
        assertEquals("fall-recruiting", watchObj.getString("activeSeasonId"))
        assertEquals("🍂 Fall", watchObj.getString("activeSeasonWristBadge"))
        assertEquals(1, watchObj.getInt("archivedSeasonsCount"))
        assertEquals("YoY +2 Visits", watchObj.getString("yoyContactsBadge"))

        // Wrist SET_SEASONAL_LENS action updates phone state cleanly
        val watchAction = org.json.JSONObject()
            .put("type", "SET_SEASONAL_LENS")
            .put("payload", org.json.JSONObject().put("seasonalLensMode", "summer-hmsr"))
        val (afterWatchSeason, _, mutated) = com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge
            .applyWatchActionToState(newYearLiveState, watchAction, null)
        assertTrue(mutated)
        assertEquals("summer-hmsr", afterWatchSeason.season2Wave10Operations.seasonalLensMode)

        // JSON encode/decode round-trip preserves archivedSeasons and seasonalLensMode
        val roundTripped = FieldhouseSeedAndCodec.decodeFromJson(FieldhouseSeedAndCodec.encodeToJson(afterWatchSeason))
        assertEquals("summer-hmsr", roundTripped.season2Wave10Operations.seasonalLensMode)
        assertEquals(1, roundTripped.season2Wave10Operations.archivedSeasons.size)
        assertEquals("2026-2027 Scouting Year", roundTripped.season2Wave10Operations.archivedSeasons.first().seasonLabel)
        assertEquals(5, roundTripped.season2Wave10Operations.archivedSeasons.first().totalPortfolioContacts)
    }

    @Test
    fun v740Waves11To14PatrolMethodDenOnboardingRtLibraryAndMultiFundraiserWork() {
        val clean = FieldhouseSeedAndCodec.createSeedState()

        // 0. Clean-slate zero-fake-data check across Waves 11-14
        val cleanW11 = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves11To14Logic
            .evaluateTroopPatrolMethodPortfolio(clean)
        assertEquals(0, cleanW11.youthLedStrongTroopsCount)
        assertEquals(0, cleanW11.ilstCompletedTroopsCount)
        assertEquals(0, cleanW11.asmAssignedRolesCount)

        val cleanW12 = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves11To14Logic
            .evaluatePackDenOnboardingPortfolio(clean)
        assertEquals(0, cleanW12.packsOnboarding30dReadyCount)
        assertEquals(0, cleanW12.totalMicroRolesFilledCount)
        assertEquals(0, cleanW12.totalDenChiefsPairedCount)

        val cleanW13 = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves11To14Logic
            .evaluateOleyRtInteractiveSuite(clean, LocalDate.of(2027, 1, 13))
        assertTrue(cleanW13.openingUnderTenMinCompliant)
        assertEquals(12, com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves11To14Logic.RT_12_MONTH_BREAKOUT_LESSON_LIBRARY.size)

        val cleanW14 = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves11To14Logic
            .evaluateTroop377MultiFundraiserAndStewardship(clean)
        assertEquals(0, cleanW14.evaluatedCampaigns.size)
        assertEquals(0.0, cleanW14.totalNetProfitDollars, 0.001)
        assertFalse(cleanW14.form34427Compliant)

        // 1. Populate realistic user-entered Waves 11-14 data + confidential canary strings
        val secretUnitStruggle = "CONFIDENTIAL_CANARY_W11_14_UNIT_STRUGGLE"
        val secretRtStaffNote = "CONFIDENTIAL_CANARY_W11_14_RT_STAFF"

        val populated = clean.copy(
            units = clean.units.map { u ->
                if (u.id == "troop-358") u.copy(confidentialCoachingNote = secretUnitStruggle) else u
            },
            roundtable = clean.roundtable.copy(commissionerPrivateNotes = secretRtStaffNote),
            season2Wave11Operations = clean.season2Wave11Operations.copy(
                troopPatrolCoachingByTroop = clean.season2Wave11Operations.troopPatrolCoachingByTroop + (
                    "troop-358" to TroopPatrolMethodCoachingPlanKt(
                        unitId = "troop-358",
                        plcYouthLedScore = 4,
                        monthlyPlcHeldWithWrittenAgenda = true,
                        annualYouthPlanningConferenceLedBySpl = true,
                        nextYouthElectionDate = "2027-03-15",
                        ilstDeliveredWithin45Days = true,
                        trainedYouthLeadersCount = 7,
                        activePatrolsCount = 3,
                        patrolsWithFlagsAndYellsCount = 3,
                        patrolMenuAndCampcraftAutonomyVerified = true,
                        coachingObservationNote = "SPL runs opening and closing cleanly"
                    )
                ) + (
                    "troop-377" to TroopPatrolMethodCoachingPlanKt(
                        unitId = "troop-377",
                        plcYouthLedScore = 5,
                        monthlyPlcHeldWithWrittenAgenda = true,
                        annualYouthPlanningConferenceLedBySpl = true,
                        ilstDeliveredWithin45Days = true,
                        trainedYouthLeadersCount = 9,
                        activePatrolsCount = 4,
                        patrolsWithFlagsAndYellsCount = 4,
                        patrolMenuAndCampcraftAutonomyVerified = true
                    )
                ),
                troop377AsmCoachingMatrix = clean.season2Wave11Operations.troop377AsmCoachingMatrix.map { asm ->
                    when (asm.adultName) {
                        "Chad Geist" -> asm.copy(
                            mentoredYouthPorOrPatrolArea = "SPL & Quartermaster Mentoring",
                            nextScoutmasterMinuteDate = "2027-01-20",
                            minuteThemeNote = "Trustworthy in the Cold"
                        )
                        "Jenna Savitsky" -> asm.copy(
                            mentoredYouthPorOrPatrolArea = "Troop Guides & First-Year Patrol"
                        )
                        else -> asm
                    }
                }
            ),
            season2Wave12Operations = clean.season2Wave12Operations.copy(
                packDenActivationByPack = clean.season2Wave12Operations.packDenActivationByPack + (
                    "pack-307" to PackDenOnboardingAndActivationPlanKt(
                        unitId = "pack-307",
                        newDenLeadersOnboardingCount = 2,
                        safeguardingAndDenLeaderTraining30dDone = true,
                        denLeaderResourcesAndFirstTwoMeetingsReady = true,
                        lionFamiliesCount = 5,
                        tigerFamiliesCount = 6,
                        sharedAdventureHostRotationPublished = true,
                        pinewoodWeighInMicroLead = "Parent Team A",
                        snackCoordinatorMicroLead = "Parent Team B",
                        denChiefsRequestedCount = 2,
                        denChiefsTrainedAndPairedCount = 2,
                        partnerTroopCode = "T-307F"
                    )
                ),
                rtNewCubLeaderHuddle = RtNewCubLeaderHuddlePlanKt(
                    huddleHostAdult = "Chad Geist",
                    firstTimeCubLeadersWelcomedCount = 4,
                    bobcatAndAdventureLoopDemoReady = true,
                    twoDeepAndLionTigerPartnerBriefed = true,
                    buddyCommissionerPaired = true
                )
            ),
            season2Wave13Operations = clean.season2Wave13Operations.copy(
                selectedLessonMonthKey = "feb",
                selectedLessonTrack = "Cub",
                completedLessonKeys = listOf("jan:Cub", "feb:Cub"),
                bullet1ActionAndDate = "Feb 8 Krispy Kreme & Scout Sunday Weekend",
                bullet2ActionAndDate = "Feb 2027 AOL Online Transfers in my.scouting",
                bullet3ActionAndDate = "HMSR Early-Bird Deposit Window Open",
                targetOpeningMinutes = 7,
                firstTimeGreeterAdult = "Chad Geist",
                firstTimeAttendeesCount = 3,
                firstTimeUnitCodes = listOf("P-307F", "P-333F"),
                nameTagsAndCoffeeReady = true,
                pulseResponsesLoggedCount = 14,
                pulseTopActionForAndy = "Run March Den Chief pairing table"
            ),
            season2Wave14Operations = clean.season2Wave14Operations.copy(
                campaignRows = listOf(
                    Troop377FundraiserLedgerRowKt(
                        id = "fr-kk-2027",
                        campaignType = "Krispy Kreme",
                        campaignLabel = "Feb 8 Winter Krispy Kreme",
                        eventDate = "2027-02-08",
                        grossReceiptsDollars = 1800.0,
                        directCostsDollars = 900.0,
                        youthParticipatingCount = 15,
                        volunteerHoursTotal = 18.0
                    ),
                    Troop377FundraiserLedgerRowKt(
                        id = "fr-gb-2027",
                        campaignType = "Giving Bean",
                        campaignLabel = "Feb 8 Giving Bean Coffee",
                        eventDate = "2027-02-08",
                        grossReceiptsDollars = 960.0,
                        directCostsDollars = 560.0,
                        youthParticipatingCount = 14,
                        volunteerHoursTotal = 10.0
                    )
                ),
                sponsorStewardshipRows = listOf(
                    Troop377SponsorStewardshipEntryKt(
                        id = "sp-rf",
                        businessOrHostName = "Raymour & Flanigan",
                        hostedEventLabel = "Trivia & Bake Sale Host",
                        thankYouLetterSent = true,
                        certificatePresented = true,
                        targetRebookDate = "2027-12-09"
                    )
                ),
                pickupDayLogistics = Troop377PickupDayLogisticsPlanKt(
                    shiftAssignmentsByAdult = mapOf(
                        "Chad Geist" to "Bay 1 Lead (7:30-10:30 AM)",
                        "Jenna Savitsky" to "Bay 2 Coffee Sort",
                        "Caryn" to "Cash Box Dual Count",
                        "Lauren Brensinger" to "Runner Check-Off",
                        "Ryan Parsons" to "Tailgate Traffic"
                    ),
                    foldingTablesAndSignsPacked = true,
                    cashBoxReceiptBookAndPensPacked = true,
                    masterOrderSheetsAndHighlightersPacked = true,
                    handSanitizerGlovesAndBagsPacked = true
                ),
                dayOfCashReconciliation = Troop377DayOfCashReconciliationPlanKt(
                    startingCashBankDollars = 100.0,
                    extraDozensOrBagsOnHandCount = 12,
                    extraUnitsSoldDayOfCount = 10,
                    unclaimedPreordersCount = 1,
                    dayOfCashCountedDollars = 240.0,
                    dayOfDigitalQrTotalDollars = 60.0,
                    twoAdultDualCountInitialsNote = "CG + C"
                ),
                moneyEarningAppChecklist = Troop377UnitMoneyEarningAppChecklistKt(
                    submittedToCouncil14DaysPrior = true,
                    charteredOrgAndCommitteeApproved = true,
                    productValueForPriceVerified = true,
                    noGamblingRafflesOrSolicitationVerified = true,
                    twoDeepAndYouthSafetyPlanAttached = true,
                    submissionTargetDate = "2027-01-15"
                )
            )
        )

        // 2. Verify Waves 11-14 Evaluators
        val evalW11 = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves11To14Logic
            .evaluateTroopPatrolMethodPortfolio(populated)
        assertEquals(2, evalW11.youthLedStrongTroopsCount)
        assertEquals(2, evalW11.ilstCompletedTroopsCount)
        assertEquals(2, evalW11.asmAssignedRolesCount)

        val evalW12 = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves11To14Logic
            .evaluatePackDenOnboardingPortfolio(populated)
        assertEquals(1, evalW12.packsOnboarding30dReadyCount)
        assertEquals(2, evalW12.totalMicroRolesFilledCount)
        assertEquals(2, evalW12.totalDenChiefsPairedCount)

        val evalW13 = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves11To14Logic
            .evaluateOleyRtInteractiveSuite(populated, LocalDate.of(2027, 2, 10))
        assertTrue(evalW13.isActiveLessonCompleted)
        assertTrue(evalW13.openingUnderTenMinCompliant)
        assertEquals(2, evalW13.firstTimeUnitsCount)

        val evalW14 = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves11To14Logic
            .evaluateTroop377MultiFundraiserAndStewardship(populated)
        assertEquals(1300.0, evalW14.totalNetProfitDollars, 0.01)
        assertEquals(1, evalW14.sponsorsFullyThankedCount)
        assertEquals(5, evalW14.pickupAdultsAssignedCount)
        assertEquals(2, evalW14.remainingExtraUnitsCount)
        assertEquals(200.0, evalW14.netDayOfProceedsAfterStartingBankDollars, 0.01)
        assertTrue(evalW14.dualAdultCountVerified)
        assertTrue(evalW14.form34427Compliant)

        // 3. Confidentiality Firewall canary verification across all new Waves 11-14 briefs
        val firewall = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Waves6To9Logic
            .runConfidentialityFirewallLiveAudit(populated, LocalDate.of(2027, 2, 10))
        assertTrue(firewall.passed)
        assertTrue(firewall.leaksDetected.isEmpty())

        // 4. Global Search hits 2027 Form 34427 & GTA 4.2.3.4 rulings
        val search34427 = com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave5Logic
            .searchFieldhouseGlobalIndex(populated, "34427")
        assertTrue(search34427.any { it.title.contains("34427", ignoreCase = true) || it.subtitle.contains("34427", ignoreCase = true) })

        // 5. Watch snapshot JSON & WearFieldhouseStore round-trip
        val watchJson = com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge
            .buildWatchSnapshotJson(populated, LocalDate.of(2027, 2, 10))
        val watchObj = org.json.JSONObject(watchJson)
        assertEquals(2, watchObj.getInt("plcYouthLedTroopsCount"))
        assertEquals(1, watchObj.getInt("packsDenOnboardingReadyCount"))
        assertTrue(watchObj.getBoolean("rtOpeningUnderTenMin"))
        assertEquals(2, watchObj.getInt("rtCompletedLessonsCount"))
        assertTrue(watchObj.getBoolean("troopForm34427Ready"))

        // 6. JSON encode/decode round-trip + selective clear
        val decoded = FieldhouseSeedAndCodec.decodeFromJson(FieldhouseSeedAndCodec.encodeToJson(populated))
        assertEquals(2, decoded.season2Wave14Operations.campaignRows.size)
        assertEquals(2, decoded.season2Wave13Operations.completedLessonKeys.size)
        assertEquals(5, decoded.season2Wave12Operations.packDenActivationByPack["pack-307"]?.lionFamiliesCount)
        assertEquals(4, decoded.season2Wave11Operations.troopPatrolCoachingByTroop["troop-358"]?.plcYouthLedScore)

        val (clearedT377, _, _) = com.chadgeist.frontierfieldhouse.util.FieldhouseWave1Logic
            .applySelectiveSectionClear(decoded, "troop-377", false)
        assertEquals(0, clearedT377.season2Wave14Operations.campaignRows.size)
        assertEquals(0, clearedT377.season2Wave11Operations.troopPatrolCoachingByTroop["troop-377"]?.plcYouthLedScore)
        // Unit Commissioner Troop 358 coaching stays intact when clearing Troop 377!
        assertEquals(4, clearedT377.season2Wave11Operations.troopPatrolCoachingByTroop["troop-358"]?.plcYouthLedScore)
    }

    @Test
    fun wave15AllTrailsPhotoCoversAndWatchQuickVisitLogWork() {
        val base = FieldhouseSeedAndCodec.createSeedState()

        // 1. Verify all 10 curated PA outdoor presets exist and resolve deterministically
        assertEquals(10, com.chadgeist.frontierfieldhouse.ui.FieldhouseOutdoorPhotoStudio.CURATED_PA_SCENES.size)
        assertEquals(
            "pinewood-track",
            com.chadgeist.frontierfieldhouse.ui.FieldhouseOutdoorPhotoStudio.defaultUnitPresetId("pack-333", "Pack")
        )
        assertEquals(
            "campfire-embers",
            com.chadgeist.frontierfieldhouse.ui.FieldhouseOutdoorPhotoStudio.defaultPolicyPresetId("Early 2027 GTSS")
        )
        assertEquals(
            R.drawable.photo_oley_covered_bridge,
            com.chadgeist.frontierfieldhouse.ui.FieldhouseOutdoorPhotoStudio.presetIdToDrawable("preset:oley-covered-bridge")
        )

        // 2. Custom cover photos JSON round-trip & merge
        val stateWithCovers = base.copy(
            customCoverPhotos = mapOf(
                "unit:pack-307" to "preset:pinewood-track",
                "tab:troop377" to "preset:blue-mountain-vista",
                "hmsr-2027" to "data:image/jpeg;base64,TESTJPEG960"
            ),
            updatedAt = "2027-01-02T12:00:00Z"
        )
        val decoded = FieldhouseSeedAndCodec.decodeFromJson(FieldhouseSeedAndCodec.encodeToJson(stateWithCovers))
        assertEquals(3, decoded.customCoverPhotos.size)
        assertEquals("preset:pinewood-track", decoded.customCoverPhotos["unit:pack-307"])
        assertEquals("data:image/jpeg;base64,TESTJPEG960", decoded.customCoverPhotos["hmsr-2027"])
        assertEquals(
            R.drawable.photo_pinewood_track,
            com.chadgeist.frontierfieldhouse.ui.FieldhouseOutdoorPhotoStudio.presetIdToDrawable(
                decoded.customCoverPhotos.getValue("unit:pack-307")
            )
        )

        // 3. Pixel Watch 4 QUICK_UNIT_VISIT_LOG action logs In-Person, Phone/Text, and District Event entries cleanly
        val quickAct = org.json.JSONObject().apply {
            put("id", "wact-qvisit-1")
            put("type", "QUICK_UNIT_VISIT_LOG")
            put(
                "payload",
                org.json.JSONObject()
                    .put("unitId", "troop-585")
                    .put("contactFormat", "District Event")
                    .put("note", "Roundtable check-in with Troop 585F leaders at Oley.")
                    .put("contactDate", "2027-01-13")
            )
        }
        val (afterQuick, summary, mutated) = com.chadgeist.frontierfieldhouse.util.PhoneWearSyncBridge
            .applyWatchActionToState(decoded, quickAct, null)
        assertTrue(mutated)
        assertTrue(summary.contains("Troop 585"))
        assertEquals(1, afterQuick.contacts.size)
        assertEquals("troop-585", afterQuick.contacts.first().unitId)
        assertEquals("District Event", afterQuick.contacts.first().contactFormat)
        assertEquals("2027-01-13", afterQuick.contacts.first().contactDate)
        assertTrue(afterQuick.contacts.first().strengthsObserved.contains("[Pixel Watch 4]"))
    }
}

