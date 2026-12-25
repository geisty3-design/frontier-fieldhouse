package com.chadgeist.frontierfieldhouse.wear

import com.chadgeist.frontierfieldhouse.wear.data.WearFieldhouseStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WearFieldhouseStoreTest {

    @Test
    fun pixelWatch4Store44UnitsTimersBellsAndCodecRoundTripWork() {
        // 1. Verify exact 44 Frontier District (District 05) units on watch: 18 Packs + 26 Troops/0022
        val all44 = WearFieldhouseStore.FRONTIER_44_UNITS
        assertEquals(44, all44.size)
        assertEquals(18, all44.count { it.program == "Pack" })
        assertEquals(26, all44.count { it.program == "Troop" })
        assertTrue(all44.any { it.unitCode == "P-307F" })
        assertTrue(all44.any { it.unitCode == "T-377F" })
        assertTrue(all44.any { it.unitCode == "T-0022" && it.displayLabel == "Crew 0022" })

        // 2. Verify 30-min GTSS Thunder Hold & HMSR Bell lookup
        val startMs = 1_800_000_000_000L
        val remAfter10Min = WearFieldhouseStore.computeThunderHoldRemainingSec(
            startMs,
            startMs + 10L * 60L * 1000L
        )
        assertEquals(1200, remAfter10Min)
        assertEquals(0, WearFieldhouseStore.computeThunderHoldRemainingSec(startMs, startMs + 31L * 60L * 1000L))

        val lunchBell = WearFieldhouseStore.computeNextHmsrBell(WearFieldhouseStore.DEFAULT_HMSR_BELLS, "11:45")
        assertEquals("12:15", lunchBell.time24)
        assertEquals("Lunch", lunchBell.label)

        // 3. Snapshot JSON encode/decode round-trip + Outbox JSON round-trip
        val snap = WearFieldhouseStore.defaultSnapshot().copy(
            rtPresentUnitCodes = listOf("P-307F", "T-377F", "T-0022"),
            lastThunderEpochMs = startMs,
            troop377ReadinessPct = 92,
            connectedPhoneName = "Pixel 10 Pro XL"
        )
        val decoded = WearFieldhouseStore.decodeSnapshot(WearFieldhouseStore.encodeSnapshot(snap))
        assertEquals(listOf("P-307F", "T-377F", "T-0022"), decoded.rtPresentUnitCodes)
        assertEquals(startMs, decoded.lastThunderEpochMs)
        assertEquals(92, decoded.troop377ReadinessPct)
        assertEquals("Pixel 10 Pro XL", decoded.connectedPhoneName)

        val voiceAction = WearFieldhouseStore.createVoiceContactAction(
            unitId = "pack-358",
            unitLabel = "Pack 358B",
            transcript = "Spoke with Terence Wade and William Lander about spring crossover",
            todayIso = "2026-12-24"
        )
        val outboxDecoded = WearFieldhouseStore.decodeOutboxJson(
            WearFieldhouseStore.encodeOutboxJson(listOf(voiceAction))
        )
        assertEquals(1, outboxDecoded.size)
        assertEquals("VOICE_CONTACT_DEBRIEF", outboxDecoded.first().type)
        assertEquals("pack-358", outboxDecoded.first().payload.optString("unitId"))

        // 4. Verify On-Watch OTA Updater selects FrontierFieldhouse-pixelwatch4.apk and never phone APK
        val multiAssets = org.json.JSONArray().apply {
            put(
                org.json.JSONObject()
                    .put("name", "FrontierFieldhouse-pixel10.apk")
                    .put("browser_download_url", "https://example.com/pixel10.apk")
            )
            put(
                org.json.JSONObject()
                    .put("name", "FrontierFieldhouse-pixelwatch4.apk")
                    .put("browser_download_url", "https://example.com/pixelwatch4.apk")
            )
        }
        assertEquals(
            "https://example.com/pixelwatch4.apk",
            com.chadgeist.frontierfieldhouse.wear.update.WearAppUpdater.selectWatchApkUrlFromAssets(multiAssets)
        )
        assertTrue(
            com.chadgeist.frontierfieldhouse.wear.update.WearAppUpdater.isRemoteVersionNewer("v4.2.1", "4.2.0")
        )
        org.junit.Assert.assertFalse(
            com.chadgeist.frontierfieldhouse.wear.update.WearAppUpdater.isRemoteVersionNewer("4.2.1", "4.2.1")
        )

        // 5. v4.3.0: Verify Wrist QR Matrix, Offline HMSR Daylight Almanac, 2027 Verdict & Tailgate Bays
        val qr = com.chadgeist.frontierfieldhouse.wear.util.WearCommandLogic.encodeQrMatrix("FRONTIER FIELDHOUSE OLEY RT")
        assertTrue(qr.size >= 21)
        assertTrue(qr[0][0] && qr[0][qr.size - 1] && qr[qr.size - 1][0])

        val janDaylight = com.chadgeist.frontierfieldhouse.wear.util.WearCommandLogic.computeOfflineDaylight(
            "hmsr",
            java.time.LocalDate.of(2027, 1, 16)
        )
        assertTrue(janDaylight.sunriseHHMM.startsWith("07:"))
        assertTrue(janDaylight.sunsetHHMM.startsWith("17:"))

        val stopAdultTent = com.chadgeist.frontierfieldhouse.wear.util.WearCommandLogic.evaluateWrist2027Verdict(
            topic = "tenting",
            optionA = true, // adult in tent
            optionB = false // Scouts BSA
        )
        assertEquals("STOP", stopAdultTent.level)

        val baysSnap = snap.copy(
            deliveryBays = listOf(
                com.chadgeist.frontierfieldhouse.wear.data.WearDeliveryBay(
                    id = "bay-a",
                    bayLabel = "Bay A",
                    leadAdult = "Chad Geist",
                    glazedDoz = 14,
                    sortedReady = true,
                    pickedUpComplete = true
                )
            ),
            eapVenueId = "oley-rt"
        )
        val decBays = WearFieldhouseStore.decodeSnapshot(WearFieldhouseStore.encodeSnapshot(baysSnap))
        assertEquals("oley-rt", decBays.eapVenueId)
        assertEquals(14, decBays.deliveryBays.first().glazedDoz)
        assertTrue(decBays.deliveryBays.first().pickedUpComplete)
    }
}
