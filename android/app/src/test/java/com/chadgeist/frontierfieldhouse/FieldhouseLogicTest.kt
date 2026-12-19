package com.chadgeist.frontierfieldhouse

import com.chadgeist.frontierfieldhouse.data.FieldhouseSeedAndCodec
import com.chadgeist.frontierfieldhouse.model.FieldhouseDomainLogic
import com.chadgeist.frontierfieldhouse.model.OutingCalculatorState
import com.chadgeist.frontierfieldhouse.model.OutingVehicle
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
        assertEquals(28, seed.droppedYouthOutreach.totalContacted)
        assertTrue(seed.frontierOnlyFilter)

        val encoded = FieldhouseSeedAndCodec.encodeToJson(seed)
        val decoded = FieldhouseSeedAndCodec.decodeFromJson(encoded)
        assertEquals(6, decoded.units.size)
        assertEquals(28, decoded.droppedYouthOutreach.totalContacted)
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
        val modified = seed.copy(
            commissionerRecognition = seed.commissionerRecognition.copy(roundtablesAttendedThisYear = 11),
            fundraiserCalculator = seed.fundraiserCalculator.copy(familyPickupSlotsCompleted = 7)
        )
        val decoded = FieldhouseSeedAndCodec.decodeFromJson(FieldhouseSeedAndCodec.encodeToJson(modified))
        assertEquals(11, decoded.commissionerRecognition.roundtablesAttendedThisYear)
        assertEquals(7, decoded.fundraiserCalculator.familyPickupSlotsCompleted)

        val monday = LocalDate.of(2026, 12, 21) // Monday -> Pack 358 & Troop 358 meet Mondays!
        val insights = com.chadgeist.frontierfieldhouse.util.FieldhouseCoachingAndReport
            .computeScheduleInsights(seed.units, seed.contacts, monday)
        val pack358 = insights.first { it.unit.id == "pack-358" }
        assertEquals(0, pack358.daysUntilMeeting)
    }

    @Test
    fun v220ModulesAndSanitizedTemplateRoundTripCleanly() {
        val seed = FieldhouseSeedAndCodec.createSeedState()
        val thunderTs = 1797724800000L
        val modified = seed.copy(
            profileOverride = seed.profileOverride.copy(name = "Andy Rimby", bsaId = "88888888"),
            units = seed.units.map {
                if (it.id == "pack-358") it.copy(corName = "Rev. Miller", calendarShared = false) else it
            },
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
        assertEquals(3, decoded.stationJudge.entries.size)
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
        // Seed state has zero parenthetical boilerplate placeholders
        assertTrue(base.units.all { u ->
            !u.meetingNight.contains("Editable", ignoreCase = true) &&
                u.leaders.all { !it.name.contains("Placeholder", ignoreCase = true) && !it.name.contains("Tap Edit", ignoreCase = true) }
        })

        // Verify legacy saved JSON normalization strips old placeholder strings without touching real leader names
        val legacyDirty = base.copy(
            units = base.units.map { u ->
                when (u.id) {
                    "pack-307" -> u.copy(
                        meetingNight = "Weeknight Evening (Editable after check-in)",
                        leaders = u.leaders.map {
                            if (it.id == "p307-cm") it.copy(name = "Cubmaster Slot (Tap Edit to set name)") else it
                        }
                    )
                    else -> u
                }
            }
        )
        val normalized = FieldhouseSeedAndCodec.normalizeLegacyBoilerplate(legacyDirty)
        val p307 = normalized.units.first { it.id == "pack-307" }
        assertEquals("Weeknight Evening", p307.meetingNight)
        assertEquals("", p307.leaders.first { it.id == "p307-cm" }.name)
        // Terence Wade in Pack 358 remains untouched
        val p358 = normalized.units.first { it.id == "pack-358" }
        assertTrue(p358.leaders.any { it.name == "Terence Wade" })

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
        val qrPayload = FieldhouseSeedAndCodec.encodeStationQrPayload(
            base.stationJudge.activeStationName,
            base.stationJudge.entries
        )
        assertTrue(qrPayload.startsWith("FFH1|STATION|"))
        val parsed = FieldhouseSeedAndCodec.parseScannedStationQr(qrPayload)
        assertTrue(parsed != null)
        assertEquals(base.stationJudge.activeStationName, parsed!!.first)
        assertEquals(base.stationJudge.entries.size, parsed.second.size)

        val multiJudge = base.stationJudge.copy(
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
}

