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
        assertTrue(AppUpdater.isRemoteVersionNewer("v2.0.0", "1.9.9"))
        assertFalse(AppUpdater.isRemoteVersionNewer("1.1.0", "1.1.0"))
        assertFalse(AppUpdater.isRemoteVersionNewer("1.0.0", "1.1.0"))
    }
}
