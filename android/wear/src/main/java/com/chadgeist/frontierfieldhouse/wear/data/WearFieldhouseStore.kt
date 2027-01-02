package com.chadgeist.frontierfieldhouse.wear.data

import android.content.ComponentName
import android.content.Context
import androidx.wear.tiles.TileService
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester
import com.chadgeist.frontierfieldhouse.wear.complication.FieldhouseComplicationService
import com.chadgeist.frontierfieldhouse.wear.tile.FieldhouseWearTileService
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

data class WearUnitPulse(
    val id: String, // e.g. "pack-307"
    val label: String, // e.g. "Pack 307F"
    val daysSinceContact: Int, // -1 if none logged yet
    val yearContacts: Int,
    val targetContacts: Int = 5,
    val healthAvg: Double = 3.0,
    val metricsSummary: String = "",
    val training: String = "",
    val size: String = "",
    val growth: String = "",
    val advancementsLeadership: String = "",
    val outdoorSuperActivity: String = "",
    val retention: String = "",
    val openFollowUpId: String = "",
    val openFollowUpText: String = "",
    val openFollowUpDue: String = ""
)

data class WearFrontierMasterUnit(
    val unitCode: String, // e.g. "P-307F", "T-377F", "T-0022"
    val program: String, // "Pack" | "Troop"
    val designation: String, // "307F", "377F", "0022"
    val displayLabel: String
)

data class WearHmsrBell(
    val time24: String,
    val label: String,
    val location: String
)

data class WearOutboxAction(
    val id: String,
    val type: String,
    val createdEpochMs: Long,
    val payload: JSONObject
)

data class WearDeliveryBay(
    val id: String,
    val bayLabel: String,
    val leadAdult: String,
    val glazedDoz: Int = 0,
    val assortedDoz: Int = 0,
    val coffeeBags: Int = 0,
    val sortedReady: Boolean = false,
    val pickedUpComplete: Boolean = false
)

data class WearLeaderboardPodiumRow(
    val rank: Int,
    val patrolName: String,
    val totalPoints: Int,
    val stationsCount: Int,
    val ribbonTier: String
)

data class WearFieldhouseSnapshot(
    val units: List<WearUnitPulse>,
    val rtPresentUnitCodes: List<String>,
    val nextRtDate: String,
    val rtVenue: String,
    val activeStationName: String,
    val stationDefaultMinutes: Int,
    val patrolNames: List<String>,
    val clearedStationsByPatrol: Map<String, List<String>>,
    val scoredTotalsByPatrol: Map<String, Int>,
    val lastThunderEpochMs: Long?,
    val klondikeRotationStartedEpochMs: Long?,
    val klondikeWarmupMinutes: Int,
    val localStationClockEndEpochMs: Long?,
    val localSpotlightClockEndEpochMs: Long?,
    val troop377ReadinessPct: Int,
    val troop377OutingName: String,
    val hmsrBells: List<WearHmsrBell>,
    val lastPhoneSyncEpochMs: Long,
    val connectedPhoneName: String,
    val deliveryBays: List<WearDeliveryBay> = WearFieldhouseStore.DEFAULT_DELIVERY_BAYS,
    val eapVenueId: String = "hmsr",
    val eapRallyPointNote: String = "Main Parade Field Flagpole",
    val troop377DepartureHeadline: String = "",
    val troop377BayReconBadge: String = "",
    val rtMySixLoggedCount: Int = 0,
    val leaderboardTop5: List<WearLeaderboardPodiumRow> = emptyList(),
    val hmsrCoverageBadge: String = "",
    val key3FullUnitsCount: Int = 0,
    val successionBenchUnitsCount: Int = 0,
    val eventSafetyReadyLabel: String = "0 Staff Assigned",
    val troopNetProceedsLabel: String = "Set Prices to Calculate",
    val gearReadyLabel: String = "0 Item(s) Need Return/Drying",
    val beAScoutVerifiedCount: Int = 0,
    val summerCampBookedCount: Int = 0,
    val specialEventBadge: String = "No Special Event Set",
    val scoutbookSyncedCount: Int = 0,
    val charterPartnerReadyCount: Int = 0,
    val troopServiceBadge: String = "0.0 Service Hrs",
    val pulseChecksCompletedCount: Int = 0,
    val denChiefsActiveTotal: Int = 0,
    val hmsrSwimBadge: String = "Swim 0 Checked",
    val fullyTrainedUnitsCount: Int = 0,
    val quarterlyCadencePct: Int = 0,
    val trailerReadyLabel: String = "Trailer 0/4 Checks",
    val annualPlannedUnitsCount: Int = 0,
    val cohReadyBadge: String = "CoH 0/3 Prep",
    val ahmrBinderBadge: String = "AHMR 0 Current",
    val meetingObservedUnitsCount: Int = 0,
    val rtArchivedMonthsCount: Int = 0,
    val parentSheetReady: Boolean = false,
    val metricsSnapshotUnitsCount: Int = 0,
    val unitsOnFivePlusPaceCount: Int = 0,
    val troopRunwayFunded: Boolean = false,
    val balooReadyPacksCount: Int = 0,
    val aolCommittedTotalCount: Int = 0,
    val troopAolHostReady: Boolean = false,
    val outdoorReadyUnitsCount: Int = 0,
    val klondikeSledsPassedCount: Int = 0,
    val coldWeatherPostureCode: String = "UNSET",
    val windChillF: Int = 32,
    val troopCampsitePlanReady: Boolean = false,
    val activeMissionMode: String = "unit-visit",
    val priorityInboxTotalCount: Int = 0,
    val priorityInboxUrgentCount: Int = 0,
    val topPriorityHeadline: String = "",
    val smartCoachHeadline: String = "",
    val charterAgreementsSignedCount: Int = 0,
    val summerCampUnitsBookedCount: Int = 0,
    val hmsrRotationVerified: Boolean = false,
    val frontierCoveredUnitsCount: Int = 6,
    val troop377TrainedAdultsCount: Int = 0,
    val firewallAuditPassed: Boolean = true,
    val qrRelayFrameCount: Int = 1,
    val activeSeasonId: String = "winter-klondike-renewal",
    val activeSeasonWristBadge: String = "❄️ Winter",
    val activeSeasonLabel: String = "2026-2027 Scouting Year",
    val archivedSeasonsCount: Int = 0,
    val yoyContactsBadge: String = "0 Visits",
    val plcYouthLedTroopsCount: Int = 0,
    val packsDenOnboardingReadyCount: Int = 0,
    val rtOpeningUnderTenMin: Boolean = true,
    val rtCompletedLessonsCount: Int = 0,
    val troopForm34427Ready: Boolean = false,
    val localBreakoutClockEndEpochMs: Long? = null
)

object WearFieldhouseStore {

    private const val PREFS_NAME = "frontier_fieldhouse_wear_v420"
    private const val KEY_SNAPSHOT_JSON = "snapshot_json"
    private const val KEY_OUTBOX_JSON = "outbox_json"

    const val PATH_WATCH_SNAPSHOT = "/fieldhouse/watch_snapshot"
    const val PATH_WATCH_ACTION = "/fieldhouse/watch_action"
    const val PATH_WATCH_OUTBOX = "/fieldhouse/watch_outbox"
    const val PATH_PHONE_ACK = "/fieldhouse/phone_ack"
    const val PATH_WATCH_APK_BEAM = "/fieldhouse/watch_apk_beam"

    val DEFAULT_DELIVERY_BAYS: List<WearDeliveryBay> = emptyList()

    val MY_SIX_RT_UNIT_CODES = listOf("P-307F", "P-333F", "P-358B", "T-358B", "P-585F", "T-585F")

    val PACK_DESIGNATIONS = listOf(
        "101F", "103F", "180F", "307F", "333F", "358B",
        "503F", "508F", "510F", "523F", "529B", "543F",
        "569F", "575F", "585F", "586F", "595F", "597F"
    )

    val TROOP_DESIGNATIONS = listOf(
        "101B", "101G", "103B", "104B", "183B", "307F",
        "315F", "319B", "358B", "377F", "503F", "503G",
        "505B", "508F", "510B", "523F", "529B", "543B",
        "543G", "569B", "575B", "585F", "586B", "595B",
        "597F", "0022"
    )

    val FRONTIER_44_UNITS: List<WearFrontierMasterUnit> = buildList {
        PACK_DESIGNATIONS.forEach { d ->
            add(WearFrontierMasterUnit("P-$d", "Pack", d, "Pack $d"))
        }
        TROOP_DESIGNATIONS.forEach { d ->
            add(
                WearFrontierMasterUnit(
                    "T-$d",
                    "Troop",
                    d,
                    if (d == "0022") "Crew 0022" else "Troop $d"
                )
            )
        }
    }

    val DEFAULT_HMSR_BELLS = listOf(
        WearHmsrBell("07:00", "Reveille & Wash", "Campsites"),
        WearHmsrBell("07:40", "Waiters Call", "Dining Hall"),
        WearHmsrBell("07:50", "Morning Colors", "Parade Field"),
        WearHmsrBell("08:00", "Breakfast", "Dining Hall"),
        WearHmsrBell("09:00", "Program Block 1", "Program Areas"),
        WearHmsrBell("10:00", "Program Block 2", "Program Areas"),
        WearHmsrBell("11:00", "Program Block 3", "Program Areas"),
        WearHmsrBell("12:15", "Lunch", "Dining Hall"),
        WearHmsrBell("13:00", "Siesta & Leaders RT", "Admin / Site"),
        WearHmsrBell("14:00", "Program Block 4", "Program Areas"),
        WearHmsrBell("15:00", "Program Block 5", "Program Areas"),
        WearHmsrBell("16:00", "Open Swim & Ranges", "Pool / Ranges"),
        WearHmsrBell("17:45", "Evening Retreat", "Parade Field"),
        WearHmsrBell("18:00", "Dinner", "Dining Hall"),
        WearHmsrBell("19:30", "Campwide Game / OA", "Parade / OA"),
        WearHmsrBell("22:00", "Taps & Quiet Hours", "All Sites")
    )

    val DEFAULT_SIX_UNITS = listOf(
        WearUnitPulse("pack-307", "Pack 307F", -1, 0, 5, 3.0),
        WearUnitPulse("pack-333", "Pack 333F", -1, 0, 5, 3.0),
        WearUnitPulse("pack-358", "Pack 358B", -1, 0, 5, 3.0),
        WearUnitPulse("troop-358", "Troop 358B", -1, 0, 5, 3.0),
        WearUnitPulse("pack-585", "Pack 585F", -1, 0, 5, 3.0),
        WearUnitPulse("troop-585", "Troop 585F", -1, 0, 5, 3.0)
    )

    private val listeners = mutableSetOf<() -> Unit>()

    fun addChangeListener(listener: () -> Unit) {
        synchronized(listeners) { listeners.add(listener) }
    }

    fun removeChangeListener(listener: () -> Unit) {
        synchronized(listeners) { listeners.remove(listener) }
    }

    fun notifyExternalChange(context: Context? = null) {
        val copy = synchronized(listeners) { listeners.toList() }
        copy.forEach { runCatching { it() } }
        if (context != null) {
            refreshTileAndComplications(context)
        }
    }

    private fun notifyListenersAndSurfaces(context: Context) {
        notifyExternalChange(context)
    }

    fun refreshTileAndComplications(context: Context) {
        runCatching {
            TileService.getUpdater(context).requestUpdate(FieldhouseWearTileService::class.java)
        }
        runCatching {
            ComplicationDataSourceUpdateRequester.create(
                context,
                ComponentName(context, FieldhouseComplicationService::class.java)
            ).requestUpdateAll()
        }
    }

    fun defaultSnapshot(): WearFieldhouseSnapshot {
        return WearFieldhouseSnapshot(
            units = DEFAULT_SIX_UNITS,
            rtPresentUnitCodes = emptyList(),
            nextRtDate = "",
            rtVenue = "Christ Lutheran Church, Oley",
            activeStationName = "",
            stationDefaultMinutes = 12,
            patrolNames = emptyList(),
            clearedStationsByPatrol = emptyMap(),
            scoredTotalsByPatrol = emptyMap(),
            lastThunderEpochMs = null,
            klondikeRotationStartedEpochMs = null,
            klondikeWarmupMinutes = 30,
            localStationClockEndEpochMs = null,
            localSpotlightClockEndEpochMs = null,
            troop377ReadinessPct = 0,
            troop377OutingName = "",
            hmsrBells = DEFAULT_HMSR_BELLS,
            lastPhoneSyncEpochMs = 0L,
            connectedPhoneName = "",
            deliveryBays = DEFAULT_DELIVERY_BAYS,
            eapVenueId = "hmsr",
            eapRallyPointNote = "Main Parade Field Flagpole"
        )
    }

    fun encodeSnapshot(snap: WearFieldhouseSnapshot): String {
        return JSONObject().apply {
            put("units", JSONArray().apply {
                snap.units.forEach { u ->
                    put(JSONObject().apply {
                        put("id", u.id)
                        put("label", u.label)
                        put("daysSinceContact", u.daysSinceContact)
                        put("yearContacts", u.yearContacts)
                        put("targetContacts", u.targetContacts)
                        put("healthAvg", u.healthAvg)
                        put("metricsSummary", u.metricsSummary)
                        put("training", u.training)
                        put("size", u.size)
                        put("growth", u.growth)
                        put("advancementsLeadership", u.advancementsLeadership)
                        put("outdoorSuperActivity", u.outdoorSuperActivity)
                        put("retention", u.retention)
                        put("openFollowUpId", u.openFollowUpId)
                        put("openFollowUpText", u.openFollowUpText)
                        put("openFollowUpDue", u.openFollowUpDue)
                    })
                }
            })
            put("rtPresentUnitCodes", JSONArray(snap.rtPresentUnitCodes))
            put("nextRtDate", snap.nextRtDate)
            put("rtVenue", snap.rtVenue)
            put("activeStationName", snap.activeStationName)
            put("stationDefaultMinutes", snap.stationDefaultMinutes)
            put("patrolNames", JSONArray(snap.patrolNames))
            put("clearedStationsByPatrol", JSONObject().apply {
                snap.clearedStationsByPatrol.forEach { (k, v) -> put(k, JSONArray(v)) }
            })
            put("scoredTotalsByPatrol", JSONObject().apply {
                snap.scoredTotalsByPatrol.forEach { (k, v) -> put(k, v) }
            })
            put("lastThunderEpochMs", snap.lastThunderEpochMs ?: JSONObject.NULL)
            put("klondikeRotationStartedEpochMs", snap.klondikeRotationStartedEpochMs ?: JSONObject.NULL)
            put("klondikeWarmupMinutes", snap.klondikeWarmupMinutes)
            put("localStationClockEndEpochMs", snap.localStationClockEndEpochMs ?: JSONObject.NULL)
            put("localSpotlightClockEndEpochMs", snap.localSpotlightClockEndEpochMs ?: JSONObject.NULL)
            put("localBreakoutClockEndEpochMs", snap.localBreakoutClockEndEpochMs ?: JSONObject.NULL)
            put("troop377ReadinessPct", snap.troop377ReadinessPct)
            put("troop377OutingName", snap.troop377OutingName)
            put("hmsrBells", JSONArray().apply {
                snap.hmsrBells.forEach { b ->
                    put(JSONObject().apply {
                        put("time24", b.time24)
                        put("label", b.label)
                        put("location", b.location)
                    })
                }
            })
            put("deliveryBays", JSONArray().apply {
                snap.deliveryBays.forEach { b ->
                    put(JSONObject().apply {
                        put("id", b.id)
                        put("bayLabel", b.bayLabel)
                        put("leadAdult", b.leadAdult)
                        put("glazedDoz", b.glazedDoz)
                        put("assortedDoz", b.assortedDoz)
                        put("coffeeBags", b.coffeeBags)
                        put("sortedReady", b.sortedReady)
                        put("pickedUpComplete", b.pickedUpComplete)
                    })
                }
            })
            put("eapVenueId", snap.eapVenueId)
            put("eapRallyPointNote", snap.eapRallyPointNote)
            put("troop377DepartureHeadline", snap.troop377DepartureHeadline)
            put("troop377BayReconBadge", snap.troop377BayReconBadge)
            put("rtMySixLoggedCount", snap.rtMySixLoggedCount)
            put("leaderboardTop5", JSONArray().apply {
                snap.leaderboardTop5.forEach { r ->
                    put(JSONObject().apply {
                        put("rank", r.rank)
                        put("patrolName", r.patrolName)
                        put("totalPoints", r.totalPoints)
                        put("stationsCount", r.stationsCount)
                        put("ribbonTier", r.ribbonTier)
                    })
                }
            })
            put("hmsrCoverageBadge", snap.hmsrCoverageBadge)
            put("key3FullUnitsCount", snap.key3FullUnitsCount)
            put("successionBenchUnitsCount", snap.successionBenchUnitsCount)
            put("eventSafetyReadyLabel", snap.eventSafetyReadyLabel)
            put("troopNetProceedsLabel", snap.troopNetProceedsLabel)
            put("gearReadyLabel", snap.gearReadyLabel)
            put("beAScoutVerifiedCount", snap.beAScoutVerifiedCount)
            put("summerCampBookedCount", snap.summerCampBookedCount)
            put("specialEventBadge", snap.specialEventBadge)
            put("scoutbookSyncedCount", snap.scoutbookSyncedCount)
            put("charterPartnerReadyCount", snap.charterPartnerReadyCount)
            put("troopServiceBadge", snap.troopServiceBadge)
            put("pulseChecksCompletedCount", snap.pulseChecksCompletedCount)
            put("denChiefsActiveTotal", snap.denChiefsActiveTotal)
            put("hmsrSwimBadge", snap.hmsrSwimBadge)
            put("fullyTrainedUnitsCount", snap.fullyTrainedUnitsCount)
            put("quarterlyCadencePct", snap.quarterlyCadencePct)
            put("trailerReadyLabel", snap.trailerReadyLabel)
            put("annualPlannedUnitsCount", snap.annualPlannedUnitsCount)
            put("cohReadyBadge", snap.cohReadyBadge)
            put("ahmrBinderBadge", snap.ahmrBinderBadge)
            put("meetingObservedUnitsCount", snap.meetingObservedUnitsCount)
            put("rtArchivedMonthsCount", snap.rtArchivedMonthsCount)
            put("parentSheetReady", snap.parentSheetReady)
            put("metricsSnapshotUnitsCount", snap.metricsSnapshotUnitsCount)
            put("unitsOnFivePlusPaceCount", snap.unitsOnFivePlusPaceCount)
            put("troopRunwayFunded", snap.troopRunwayFunded)
            put("balooReadyPacksCount", snap.balooReadyPacksCount)
            put("aolCommittedTotalCount", snap.aolCommittedTotalCount)
            put("troopAolHostReady", snap.troopAolHostReady)
            put("outdoorReadyUnitsCount", snap.outdoorReadyUnitsCount)
            put("klondikeSledsPassedCount", snap.klondikeSledsPassedCount)
            put("coldWeatherPostureCode", snap.coldWeatherPostureCode)
            put("windChillF", snap.windChillF)
            put("troopCampsitePlanReady", snap.troopCampsitePlanReady)
            put("activeMissionMode", snap.activeMissionMode)
            put("priorityInboxTotalCount", snap.priorityInboxTotalCount)
            put("priorityInboxUrgentCount", snap.priorityInboxUrgentCount)
            put("topPriorityHeadline", snap.topPriorityHeadline)
            put("smartCoachHeadline", snap.smartCoachHeadline)
            put("charterAgreementsSignedCount", snap.charterAgreementsSignedCount)
            put("summerCampUnitsBookedCount", snap.summerCampUnitsBookedCount)
            put("hmsrRotationVerified", snap.hmsrRotationVerified)
            put("frontierCoveredUnitsCount", snap.frontierCoveredUnitsCount)
            put("troop377TrainedAdultsCount", snap.troop377TrainedAdultsCount)
            put("firewallAuditPassed", snap.firewallAuditPassed)
            put("qrRelayFrameCount", snap.qrRelayFrameCount)
            put("activeSeasonId", snap.activeSeasonId)
            put("activeSeasonWristBadge", snap.activeSeasonWristBadge)
            put("activeSeasonLabel", snap.activeSeasonLabel)
            put("archivedSeasonsCount", snap.archivedSeasonsCount)
            put("yoyContactsBadge", snap.yoyContactsBadge)
            put("plcYouthLedTroopsCount", snap.plcYouthLedTroopsCount)
            put("packsDenOnboardingReadyCount", snap.packsDenOnboardingReadyCount)
            put("rtOpeningUnderTenMin", snap.rtOpeningUnderTenMin)
            put("rtCompletedLessonsCount", snap.rtCompletedLessonsCount)
            put("troopForm34427Ready", snap.troopForm34427Ready)
            put("lastPhoneSyncEpochMs", snap.lastPhoneSyncEpochMs)
            put("connectedPhoneName", snap.connectedPhoneName)
        }.toString()
    }

    fun decodeSnapshot(raw: String?): WearFieldhouseSnapshot {
        val base = defaultSnapshot()
        if (raw.isNullOrBlank()) return base
        return try {
            val o = JSONObject(raw)
            val unitsArr = o.optJSONArray("units")
            val units = if (unitsArr != null && unitsArr.length() > 0) {
                (0 until unitsArr.length()).map { idx ->
                    val u = unitsArr.getJSONObject(idx)
                    WearUnitPulse(
                        id = u.optString("id", "unit-$idx"),
                        label = u.optString("label", "Unit"),
                        daysSinceContact = u.optInt("daysSinceContact", -1),
                        yearContacts = u.optInt("yearContacts", 0),
                        targetContacts = u.optInt("targetContacts", 5),
                        healthAvg = u.optDouble("healthAvg", 3.0),
                        metricsSummary = u.optString("metricsSummary", ""),
                        training = u.optString("training", ""),
                        size = u.optString("size", ""),
                        growth = u.optString("growth", ""),
                        advancementsLeadership = u.optString("advancementsLeadership", ""),
                        outdoorSuperActivity = u.optString("outdoorSuperActivity", ""),
                        retention = u.optString("retention", ""),
                        openFollowUpId = u.optString("openFollowUpId", ""),
                        openFollowUpText = u.optString("openFollowUpText", ""),
                        openFollowUpDue = u.optString("openFollowUpDue", "")
                    )
                }
            } else base.units

            val rtArr = o.optJSONArray("rtPresentUnitCodes")
            val rtCodes = if (rtArr != null) {
                (0 until rtArr.length()).map { rtArr.optString(it) }.filter { it.isNotBlank() }
            } else emptyList()

            val patArr = o.optJSONArray("patrolNames")
            val patrols = if (patArr != null && patArr.length() > 0) {
                (0 until patArr.length()).map { patArr.optString(it) }.filter { it.isNotBlank() }
            } else base.patrolNames

            val clrObj = o.optJSONObject("clearedStationsByPatrol")
            val clrMap = LinkedHashMap<String, List<String>>()
            if (clrObj != null) {
                val keys = clrObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val arr = clrObj.optJSONArray(k)
                    if (arr != null) {
                        clrMap[k] = (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
                    }
                }
            }

            val scObj = o.optJSONObject("scoredTotalsByPatrol")
            val scMap = LinkedHashMap<String, Int>()
            if (scObj != null) {
                val keys = scObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    scMap[k] = scObj.optInt(k, 0)
                }
            }

            val bellsArr = o.optJSONArray("hmsrBells")
            val bells = if (bellsArr != null && bellsArr.length() > 0) {
                (0 until bellsArr.length()).map { idx ->
                    val b = bellsArr.getJSONObject(idx)
                    WearHmsrBell(
                        time24 = b.optString("time24", "08:00"),
                        label = b.optString("label", "Bell"),
                        location = b.optString("location", "HMSR")
                    )
                }
            } else base.hmsrBells

            val baysArr = o.optJSONArray("deliveryBays")
            val bays = if (baysArr != null && baysArr.length() > 0) {
                (0 until baysArr.length()).map { idx ->
                    val b = baysArr.getJSONObject(idx)
                    WearDeliveryBay(
                        id = b.optString("id", "bay-$idx"),
                        bayLabel = b.optString("bayLabel", "Bay ${idx + 1}"),
                        leadAdult = b.optString("leadAdult", "Troop 377F"),
                        glazedDoz = b.optInt("glazedDoz", 0),
                        assortedDoz = b.optInt("assortedDoz", 0),
                        coffeeBags = b.optInt("coffeeBags", 0),
                        sortedReady = b.optBoolean("sortedReady", false),
                        pickedUpComplete = b.optBoolean("pickedUpComplete", false)
                    )
                }
            } else base.deliveryBays

            val lbArr = o.optJSONArray("leaderboardTop5")
            val leaderboard = if (lbArr != null && lbArr.length() > 0) {
                (0 until lbArr.length()).mapNotNull { idx ->
                    val item = lbArr.optJSONObject(idx) ?: return@mapNotNull null
                    val pName = item.optString("patrolName", "").trim()
                    if (pName.isEmpty()) null
                    else WearLeaderboardPodiumRow(
                        rank = item.optInt("rank", idx + 1),
                        patrolName = pName,
                        totalPoints = item.optInt("totalPoints", 0),
                        stationsCount = item.optInt("stationsCount", 1),
                        ribbonTier = item.optString("ribbonTier", "Frontier Trailblazer")
                    )
                }
            } else emptyList()

            fun optNullableLong(key: String): Long? {
                if (!o.has(key) || o.isNull(key)) return null
                val v = o.optLong(key, 0L)
                return if (v > 0L) v else null
            }

            WearFieldhouseSnapshot(
                units = units,
                rtPresentUnitCodes = rtCodes,
                nextRtDate = o.optString("nextRtDate", base.nextRtDate),
                rtVenue = o.optString("rtVenue", base.rtVenue),
                activeStationName = o.optString("activeStationName", base.activeStationName),
                stationDefaultMinutes = o.optInt("stationDefaultMinutes", 12).coerceIn(1, 60),
                patrolNames = patrols,
                clearedStationsByPatrol = clrMap,
                scoredTotalsByPatrol = scMap,
                lastThunderEpochMs = optNullableLong("lastThunderEpochMs"),
                klondikeRotationStartedEpochMs = optNullableLong("klondikeRotationStartedEpochMs"),
                klondikeWarmupMinutes = o.optInt("klondikeWarmupMinutes", 30).coerceIn(5, 120),
                localStationClockEndEpochMs = optNullableLong("localStationClockEndEpochMs"),
                localSpotlightClockEndEpochMs = optNullableLong("localSpotlightClockEndEpochMs"),
                troop377ReadinessPct = o.optInt("troop377ReadinessPct", 100).coerceIn(0, 100),
                troop377OutingName = o.optString("troop377OutingName", base.troop377OutingName),
                hmsrBells = bells,
                lastPhoneSyncEpochMs = o.optLong("lastPhoneSyncEpochMs", 0L),
                connectedPhoneName = o.optString("connectedPhoneName", ""),
                deliveryBays = bays,
                eapVenueId = o.optString("eapVenueId", base.eapVenueId).ifBlank { "hmsr" },
                eapRallyPointNote = o.optString("eapRallyPointNote", base.eapRallyPointNote),
                troop377DepartureHeadline = o.optString("troop377DepartureHeadline", ""),
                troop377BayReconBadge = o.optString("troop377BayReconBadge", ""),
                rtMySixLoggedCount = o.optInt("rtMySixLoggedCount", 0),
                leaderboardTop5 = leaderboard,
                hmsrCoverageBadge = o.optString("hmsrCoverageBadge", ""),
                key3FullUnitsCount = o.optInt("key3FullUnitsCount", 0).coerceIn(0, 6),
                successionBenchUnitsCount = o.optInt("successionBenchUnitsCount", 0).coerceIn(0, 6),
                eventSafetyReadyLabel = o.optString("eventSafetyReadyLabel", base.eventSafetyReadyLabel),
                troopNetProceedsLabel = o.optString("troopNetProceedsLabel", base.troopNetProceedsLabel),
                gearReadyLabel = o.optString("gearReadyLabel", base.gearReadyLabel),
                beAScoutVerifiedCount = o.optInt("beAScoutVerifiedCount", 0).coerceIn(0, 6),
                summerCampBookedCount = o.optInt("summerCampBookedCount", 0).coerceIn(0, 6),
                specialEventBadge = o.optString("specialEventBadge", base.specialEventBadge),
                scoutbookSyncedCount = o.optInt("scoutbookSyncedCount", 0).coerceIn(0, 6),
                charterPartnerReadyCount = o.optInt("charterPartnerReadyCount", 0).coerceIn(0, 6),
                troopServiceBadge = o.optString("troopServiceBadge", base.troopServiceBadge),
                pulseChecksCompletedCount = o.optInt("pulseChecksCompletedCount", 0).coerceIn(0, 6),
                denChiefsActiveTotal = maxOf(0, o.optInt("denChiefsActiveTotal", 0)),
                hmsrSwimBadge = o.optString("hmsrSwimBadge", base.hmsrSwimBadge),
                fullyTrainedUnitsCount = o.optInt("fullyTrainedUnitsCount", 0).coerceIn(0, 6),
                quarterlyCadencePct = o.optInt("quarterlyCadencePct", 0).coerceIn(0, 100),
                trailerReadyLabel = o.optString("trailerReadyLabel", base.trailerReadyLabel),
                annualPlannedUnitsCount = o.optInt("annualPlannedUnitsCount", 0).coerceIn(0, 6),
                cohReadyBadge = o.optString("cohReadyBadge", base.cohReadyBadge),
                ahmrBinderBadge = o.optString("ahmrBinderBadge", base.ahmrBinderBadge),
                meetingObservedUnitsCount = o.optInt("meetingObservedUnitsCount", 0).coerceIn(0, 6),
                rtArchivedMonthsCount = maxOf(0, o.optInt("rtArchivedMonthsCount", 0)),
                parentSheetReady = o.optBoolean("parentSheetReady", false),
                metricsSnapshotUnitsCount = o.optInt("metricsSnapshotUnitsCount", 0).coerceIn(0, 6),
                unitsOnFivePlusPaceCount = o.optInt("unitsOnFivePlusPaceCount", 0).coerceIn(0, 6),
                troopRunwayFunded = o.optBoolean("troopRunwayFunded", false),
                balooReadyPacksCount = o.optInt("balooReadyPacksCount", 0).coerceIn(0, 4),
                aolCommittedTotalCount = maxOf(0, o.optInt("aolCommittedTotalCount", 0)),
                troopAolHostReady = o.optBoolean("troopAolHostReady", false),
                outdoorReadyUnitsCount = o.optInt("outdoorReadyUnitsCount", 0).coerceIn(0, 6),
                klondikeSledsPassedCount = maxOf(0, o.optInt("klondikeSledsPassedCount", 0)),
                coldWeatherPostureCode = o.optString("coldWeatherPostureCode", "UNSET").ifBlank { "UNSET" },
                windChillF = o.optInt("windChillF", 32).coerceIn(-80, 110),
                troopCampsitePlanReady = o.optBoolean("troopCampsitePlanReady", false),
                activeMissionMode = o.optString("activeMissionMode", "unit-visit").ifBlank { "unit-visit" },
                priorityInboxTotalCount = maxOf(0, o.optInt("priorityInboxTotalCount", 0)),
                priorityInboxUrgentCount = maxOf(0, o.optInt("priorityInboxUrgentCount", 0)),
                topPriorityHeadline = o.optString("topPriorityHeadline", ""),
                smartCoachHeadline = o.optString("smartCoachHeadline", ""),
                charterAgreementsSignedCount = o.optInt("charterAgreementsSignedCount", 0).coerceIn(0, 6),
                summerCampUnitsBookedCount = o.optInt("summerCampUnitsBookedCount", 0).coerceIn(0, 6),
                hmsrRotationVerified = o.optBoolean("hmsrRotationVerified", false),
                frontierCoveredUnitsCount = o.optInt("frontierCoveredUnitsCount", 6).coerceIn(0, 44),
                troop377TrainedAdultsCount = maxOf(0, o.optInt("troop377TrainedAdultsCount", 0)),
                firewallAuditPassed = o.optBoolean("firewallAuditPassed", true),
                qrRelayFrameCount = maxOf(1, o.optInt("qrRelayFrameCount", 1)),
                activeSeasonId = o.optString("activeSeasonId", "winter-klondike-renewal").ifBlank { "winter-klondike-renewal" },
                activeSeasonWristBadge = o.optString("activeSeasonWristBadge", "❄️ Winter").ifBlank { "❄️ Winter" },
                activeSeasonLabel = o.optString("activeSeasonLabel", "2026-2027 Scouting Year").ifBlank { "2026-2027 Scouting Year" },
                archivedSeasonsCount = maxOf(0, o.optInt("archivedSeasonsCount", 0)),
                yoyContactsBadge = o.optString("yoyContactsBadge", "0 Visits").ifBlank { "0 Visits" },
                plcYouthLedTroopsCount = o.optInt("plcYouthLedTroopsCount", 0).coerceIn(0, 3),
                packsDenOnboardingReadyCount = o.optInt("packsDenOnboardingReadyCount", 0).coerceIn(0, 4),
                rtOpeningUnderTenMin = o.optBoolean("rtOpeningUnderTenMin", true),
                rtCompletedLessonsCount = maxOf(0, o.optInt("rtCompletedLessonsCount", 0)),
                troopForm34427Ready = o.optBoolean("troopForm34427Ready", false),
                localBreakoutClockEndEpochMs = optNullableLong("localBreakoutClockEndEpochMs")
            )
        } catch (_: Exception) {
            base
        }
    }

    fun loadSnapshot(context: Context): WearFieldhouseSnapshot {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return decodeSnapshot(prefs.getString(KEY_SNAPSHOT_JSON, null))
    }

    fun saveSnapshot(context: Context, snapshot: WearFieldhouseSnapshot) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_SNAPSHOT_JSON, encodeSnapshot(snapshot)).apply()
        notifyListenersAndSurfaces(context)
    }

    /**
     * Merges a newly received phone snapshot while preserving watch-only local clocks
     * (12-min station timer, 3-min spotlight timer, & RT breakout timer) and connected phone metadata.
     */
    fun applyIncomingPhoneSnapshot(
        context: Context,
        phoneJson: String,
        phoneNodeLabel: String = "Pixel 10 Pro XL"
    ): WearFieldhouseSnapshot {
        val current = loadSnapshot(context)
        val incoming = decodeSnapshot(phoneJson)
        val merged = incoming.copy(
            localStationClockEndEpochMs = current.localStationClockEndEpochMs,
            localSpotlightClockEndEpochMs = current.localSpotlightClockEndEpochMs,
            localBreakoutClockEndEpochMs = current.localBreakoutClockEndEpochMs,
            lastPhoneSyncEpochMs = System.currentTimeMillis(),
            connectedPhoneName = phoneNodeLabel.ifBlank { current.connectedPhoneName.ifBlank { "Pixel 10 Pro XL" } }
        )
        saveSnapshot(context, merged)
        return merged
    }

    fun loadOutbox(context: Context): List<WearOutboxAction> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return decodeOutboxJson(prefs.getString(KEY_OUTBOX_JSON, null))
    }

    fun encodeOutboxJson(items: List<WearOutboxAction>): String {
        return JSONArray().apply {
            items.forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id)
                    put("type", a.type)
                    put("createdEpochMs", a.createdEpochMs)
                    put("payload", a.payload)
                })
            }
        }.toString()
    }

    fun decodeOutboxJson(raw: String?): List<WearOutboxAction> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { idx ->
                val o = arr.getJSONObject(idx)
                WearOutboxAction(
                    id = o.optString("id", "act-$idx"),
                    type = o.optString("type", "UNKNOWN"),
                    createdEpochMs = o.optLong("createdEpochMs", 0L),
                    payload = o.optJSONObject("payload") ?: JSONObject()
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun enqueueOutboxAction(context: Context, action: WearOutboxAction): List<WearOutboxAction> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = loadOutbox(context).filterNot { it.id == action.id }
        val updated = (current + action).takeLast(60)
        prefs.edit().putString(KEY_OUTBOX_JSON, encodeOutboxJson(updated)).apply()
        notifyListenersAndSurfaces(context)
        return updated
    }

    fun pruneAckedActions(context: Context, ackedIds: Set<String>): List<WearOutboxAction> {
        if (ackedIds.isEmpty()) return loadOutbox(context)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val remaining = loadOutbox(context).filterNot { ackedIds.contains(it.id) }
        prefs.edit().putString(KEY_OUTBOX_JSON, encodeOutboxJson(remaining)).apply()
        notifyListenersAndSurfaces(context)
        return remaining
    }

    fun computeThunderHoldRemainingSec(lastThunderEpochMs: Long?, nowMs: Long = System.currentTimeMillis()): Int {
        if (lastThunderEpochMs == null || lastThunderEpochMs <= 0L) return 0
        val endMs = lastThunderEpochMs + 30L * 60L * 1000L
        return ((endMs - nowMs) / 1000L).toInt().coerceAtLeast(0)
    }

    fun computeWarmingRemainingSec(
        startedEpochMs: Long?,
        warmupMinutes: Int,
        nowMs: Long = System.currentTimeMillis()
    ): Int {
        if (startedEpochMs == null || startedEpochMs <= 0L) return 0
        val endMs = startedEpochMs + warmupMinutes.coerceAtLeast(1) * 60L * 1000L
        return ((endMs - nowMs) / 1000L).toInt().coerceAtLeast(0)
    }

    fun computeNextHmsrBell(
        bells: List<WearHmsrBell>,
        nowHHMM: String = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
    ): WearHmsrBell {
        val list = bells.ifEmpty { DEFAULT_HMSR_BELLS }
        return list.firstOrNull { it.time24 >= nowHHMM } ?: list.first()
    }

    fun countUnitsUnder25Days(units: List<WearUnitPulse>): Int {
        return units.count { it.daysSinceContact in 0..24 }
    }

    /**
     * Wave 15 (v9.0.0): Returns the unit most in need of a Commissioner touchpoint:
     * 1. Any unit at 25+ days (highest daysSinceContact first)
     * 2. Else any unit with no contact logged yet (daysSinceContact < 0)
     * 3. Else the oldest recently contacted unit
     */
    fun findMostUrgentUnit(units: List<WearUnitPulse>): WearUnitPulse? {
        if (units.isEmpty()) return null
        val overdue = units.filter { it.daysSinceContact >= 25 }
        if (overdue.isNotEmpty()) {
            return overdue.maxByOrNull { it.daysSinceContact }
        }
        val unvisited = units.firstOrNull { it.daysSinceContact < 0 }
        if (unvisited != null) return unvisited
        return units.maxByOrNull { it.daysSinceContact }
    }

    /**
     * Wave 15 (v9.0.0): Offline watch-only 1-tap unit visit quick-log ("In-Person Visit", "Phone/Text", "District Event").
     */
    fun createQuickVisitLogAction(
        unitId: String,
        unitLabel: String,
        contactFormat: String,
        note: String = "",
        todayIso: String = LocalDate.now().toString()
    ): WearOutboxAction {
        val now = System.currentTimeMillis()
        return WearOutboxAction(
            id = "wact-qvisit-$now",
            type = "QUICK_UNIT_VISIT_LOG",
            createdEpochMs = now,
            payload = JSONObject().apply {
                put("unitId", unitId.trim())
                put("unitLabel", unitLabel.trim())
                put("contactFormat", contactFormat.trim())
                put("note", note.trim())
                put("contactDate", todayIso)
            }
        )
    }

    fun createVoiceContactAction(
        unitId: String,
        unitLabel: String,
        transcript: String,
        todayIso: String = LocalDate.now().toString()
    ): WearOutboxAction {
        val now = System.currentTimeMillis()
        return WearOutboxAction(
            id = "wact-voice-$now",
            type = "VOICE_CONTACT_DEBRIEF",
            createdEpochMs = now,
            payload = JSONObject().apply {
                put("unitId", unitId)
                put("unitLabel", unitLabel)
                put("transcript", transcript.trim())
                put("contactDate", todayIso)
            }
        )
    }

    fun createCompleteFollowUpAction(
        contactId: String,
        unitId: String,
        unitLabel: String
    ): WearOutboxAction {
        val now = System.currentTimeMillis()
        return WearOutboxAction(
            id = "wact-fup-$now",
            type = "COMPLETE_FOLLOW_UP",
            createdEpochMs = now,
            payload = JSONObject().apply {
                put("contactId", contactId.trim())
                put("unitId", unitId.trim())
                put("unitLabel", unitLabel.trim())
            }
        )
    }

    fun createLogRtMySixAction(): WearOutboxAction {
        val now = System.currentTimeMillis()
        return WearOutboxAction(
            id = "wact-rtmy6-$now",
            type = "LOG_RT_MY6_CONTACTS",
            createdEpochMs = now,
            payload = JSONObject()
        )
    }

    fun createSetSeasonalLensAction(seasonalLensMode: String): WearOutboxAction {
        val now = System.currentTimeMillis()
        return WearOutboxAction(
            id = "wact-season-$now",
            type = "SET_SEASONAL_LENS",
            createdEpochMs = now,
            payload = JSONObject().apply {
                put("seasonalLensMode", seasonalLensMode.trim())
            }
        )
    }
}
