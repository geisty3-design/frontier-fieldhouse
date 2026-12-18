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
}

