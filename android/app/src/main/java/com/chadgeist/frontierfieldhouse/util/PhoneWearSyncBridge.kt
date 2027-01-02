package com.chadgeist.frontierfieldhouse.util

import android.content.Context
import android.os.Build
import com.chadgeist.frontierfieldhouse.data.FieldhouseRepository
import com.chadgeist.frontierfieldhouse.model.*
import com.chadgeist.frontierfieldhouse.network.AppUpdater
import com.chadgeist.frontierfieldhouse.network.CloudSyncManager
import com.chadgeist.frontierfieldhouse.widget.FieldhouseWidgetProvider
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.FileInputStream
import java.time.Instant
import java.time.LocalDate

data class ConnectedWatchInfo(
    val connected: Boolean,
    val displayNames: List<String>,
    val lastSyncLabel: String,
    val watchVersion: String = ""
)

object PhoneWearSyncBridge {

    const val PATH_WATCH_SNAPSHOT = "/fieldhouse/watch_snapshot"
    const val PATH_WATCH_ACTION = "/fieldhouse/watch_action"
    const val PATH_WATCH_OUTBOX = "/fieldhouse/watch_outbox"
    const val PATH_PHONE_ACK = "/fieldhouse/phone_ack"
    const val PATH_WATCH_APK_BEAM = "/fieldhouse/watch_apk_beam"

    private const val PREFS_NAME = "ffh_phone_wear_bridge_v420"
    private const val KEY_PROCESSED_IDS = "processed_action_ids"
    private const val KEY_LAST_SYNC_LABEL = "last_watch_sync_label"
    private const val KEY_LAST_WATCH_VERSION = "last_watch_version"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val inAppListeners = mutableSetOf<(FieldhouseState, String) -> Unit>()

    private val UNIT_MODEL_BADGE = mapOf(
        "pack-307" to "Pack 307F",
        "pack-333" to "Pack 333F",
        "pack-358" to "Pack 358B",
        "troop-358" to "Troop 358B",
        "pack-585" to "Pack 585F",
        "troop-585" to "Troop 585F"
    )

    fun registerInAppListener(listener: (FieldhouseState, String) -> Unit) {
        synchronized(inAppListeners) { inAppListeners.add(listener) }
    }

    fun unregisterInAppListener(listener: (FieldhouseState, String) -> Unit) {
        synchronized(inAppListeners) { inAppListeners.remove(listener) }
    }

    private fun notifyInApp(state: FieldhouseState, toast: String) {
        val copy = synchronized(inAppListeners) { inAppListeners.toList() }
        copy.forEach { runCatching { it(state, toast) } }
    }

    fun buildWatchSnapshotJson(
        state: FieldhouseState,
        today: LocalDate = LocalDate.now(),
        phoneLabel: String = Build.MODEL?.takeIf { it.isNotBlank() } ?: "Pixel 10 Pro XL"
    ): String {
        val yearPrefix = today.year.toString()
        val lifecycle = FieldhouseV400PlatformLogic.evaluateTroop377OutingLifecycle(state)

        val patrolSet = LinkedHashSet<String>()
        state.stationJudge.expectedPatrols.forEach {
            if (it.unitAndPatrolName.isNotBlank()) patrolSet.add(it.unitAndPatrolName.trim())
        }
        state.stationJudge.entries.forEach {
            if (it.unitAndPatrolName.isNotBlank()) patrolSet.add(it.unitAndPatrolName.trim())
        }
        state.platformV400.patrolTrailAccountability.forEach {
            if (it.patrolName.isNotBlank()) patrolSet.add(it.patrolName.trim())
        }
        if (patrolSet.isEmpty()) {
            patrolSet.add("Troop 377F • Patrol")
            patrolSet.add("Troop 358B • Patrol")
            patrolSet.add("Troop 585F • Patrol")
        }

        val clearedMap = JSONObject()
        state.platformV400.patrolTrailAccountability.forEach { pt ->
            clearedMap.put(pt.patrolName, JSONArray(pt.clearedStationCodes))
        }

        val scoredMap = JSONObject()
        state.stationJudge.entries.forEach { e ->
            scoredMap.put(e.unitAndPatrolName, e.totalScore)
        }

        return JSONObject().apply {
            put("units", JSONArray().apply {
                state.units.forEach { u ->
                    val unitContacts = state.contacts
                        .filter { it.unitId == u.id }
                        .sortedByDescending { it.contactDate }
                    val lastDate = unitContacts.firstOrNull()?.contactDate
                    val days = FieldhouseDomainLogic.daysSinceContact(lastDate, today)?.toInt() ?: -1
                    val yearCount = unitContacts.count { it.contactDate.startsWith(yearPrefix) }
                    val topFollowUp = FieldhouseWave2Logic
                        .getOpenFollowUpInboxItems(unitContacts, today)
                        .firstOrNull()
                    put(JSONObject().apply {
                        put("id", u.id)
                        put("label", UNIT_MODEL_BADGE[u.id] ?: u.name)
                        put("daysSinceContact", days)
                        put("yearContacts", yearCount)
                        put("targetContacts", u.annualTargetContacts)
                        put("healthAvg", u.health.average)
                        put("metricsSummary", u.unitMetrics.compactSummary())
                        put("training", u.unitMetrics.training)
                        put("size", u.unitMetrics.size)
                        put("growth", u.unitMetrics.growth)
                        put("advancementsLeadership", u.unitMetrics.advancementsLeadership)
                        put("outdoorSuperActivity", u.unitMetrics.outdoorSuperActivity)
                        put("retention", u.unitMetrics.retention)
                        put("openFollowUpId", topFollowUp?.contactId.orEmpty())
                        put("openFollowUpText", topFollowUp?.followUpAction.orEmpty())
                        put("openFollowUpDue", topFollowUp?.followUpDueDate.orEmpty())
                    })
                }
            })
            put("rtPresentUnitCodes", JSONArray(state.districtOpsV410.rtPresentUnitCodes))
            put("nextRtDate", state.roundtable.nextMeetingDate)
            put("rtVenue", state.roundtable.location)
            put("activeStationName", state.stationJudge.activeStationName)
            put("stationDefaultMinutes", state.stationJudge.timerMinutesDefault)
            put("patrolNames", JSONArray(patrolSet.toList()))
            put("clearedStationsByPatrol", clearedMap)
            put("scoredTotalsByPatrol", scoredMap)
            put("lastThunderEpochMs", state.fieldSafety.lastThunderEpochMs ?: JSONObject.NULL)
            put(
                "klondikeRotationStartedEpochMs",
                state.platformV400.klondikeRotationStartedEpochMs ?: JSONObject.NULL
            )
            put("klondikeWarmupMinutes", state.fieldOpsV370.klondikeWarmupMinutes)
            put("troop377ReadinessPct", lifecycle.readinessPct)
            put("troop377OutingName", state.outingCalculator.outingName)
            put("hmsrBells", JSONArray().apply {
                state.fieldCommandV360.hmsrBells.forEach { b ->
                    put(JSONObject().apply {
                        put("time24", b.time24)
                        put("label", b.label)
                        put("location", b.locationNote)
                    })
                }
            })
            put("deliveryBays", JSONArray().apply {
                state.fieldOpsV430.deliveryDayBays.forEach { b ->
                    put(JSONObject().apply {
                        put("id", b.id)
                        put("bayLabel", b.bayLabel)
                        put("leadAdult", b.leadAdult)
                        put("glazedDoz", b.glazedDozensOrdered)
                        put("assortedDoz", b.assortedDozensOrdered)
                        put("coffeeBags", b.coffeeBagsOrdered)
                        put("sortedReady", b.sortedReady)
                        put("pickedUpComplete", b.pickedUpComplete)
                    })
                }
            })
            val gtssVerdict = FieldhouseWave3Logic.evaluateTroop377GtssDepartureVerdict(state)
            val bayRecon = FieldhouseWave3Logic.evaluateFundraiserBayReconciliation(state)
            val rtMySix = FieldhouseWave3Logic.evaluateRtMySixRollCallStatus(state, today.toString())
            val podiumTop5 = FieldhouseWave4Logic.evaluateKlondikeMultiStationLeaderboard(state).take(5)
            val hmsrReadiness = FieldhouseWave4Logic.evaluateHmsrSummerCampReadiness(state)
            put("eapVenueId", state.fieldOpsV430.selectedAlmanacVenueId)
            put("eapRallyPointNote", state.fieldOpsV430.eapRallyPointNote)
            put("troop377DepartureHeadline", gtssVerdict.statusHeadline)
            put("troop377BayReconBadge", bayRecon.compactStatusBadge)
            put("rtMySixLoggedCount", rtMySix.alreadyLoggedUnitIds.size)
            put("leaderboardTop5", JSONArray().apply {
                podiumTop5.forEach { row ->
                    put(JSONObject().apply {
                        put("rank", row.rank)
                        put("patrolName", row.unitAndPatrolName)
                        put("totalPoints", row.totalPoints)
                        put("stationsCount", row.stationsCompleted)
                        put("ribbonTier", row.ribbonTier)
                    })
                }
            })
            put("hmsrCoverageBadge", hmsrReadiness.compactCoverageBadge)
            val key3Summary = FieldhouseWave5Logic.evaluatePortfolioKey3Succession(state)
            val eventSafety = FieldhouseWave5Logic.evaluateDistrictEventStaffSafety(state)
            val settlement = FieldhouseWave5Logic.evaluateTroop377FundraiserSettlement(state)
            val gearAudit = FieldhouseWave5Logic.evaluateTroop377PostOutingGearAudit(state)
            put("key3FullUnitsCount", key3Summary.unitsWithFullKey3)
            put("successionBenchUnitsCount", key3Summary.unitsWithSuccessionBench)
            put("eventSafetyReadyLabel", eventSafety.compactSafetyBadge)
            put("troopNetProceedsLabel", settlement.compactProceedsBadge)
            put("gearReadyLabel", gearAudit.compactGearBadge)
            val recruitmentSummary = FieldhouseWave6Logic.evaluatePortfolioRecruitmentReadiness(state)
            val outdoorSummary = FieldhouseWave6Logic.evaluatePortfolioOutdoorCalendarReadiness(state)
            val hospitalityEval = FieldhouseWave6Logic.evaluateTroop377SpecialEventHospitality(state)
            put("beAScoutVerifiedCount", recruitmentSummary.beAScoutVerifiedCount)
            put("summerCampBookedCount", outdoorSummary.summerCampBookedCount)
            put("specialEventBadge", hospitalityEval.compactBadge)
            val advSummary = FieldhouseWave7Logic.evaluatePortfolioAdvancementRhythm(state)
            val charterSummary = FieldhouseWave7Logic.evaluatePortfolioCharterStewardship(state)
            val serviceSummary = FieldhouseWave7Logic.evaluateTroop377ServiceHours(state)
            put("scoutbookSyncedCount", advSummary.scoutbookSyncedCount)
            put("charterPartnerReadyCount", charterSummary.charterPartnerReadyCount)
            put("troopServiceBadge", serviceSummary.compactBadge)
            val retentionSummary = FieldhouseWave8Logic.evaluatePortfolioRetentionReadiness(state)
            val bridgeSummary = FieldhouseWave8Logic.evaluateSiblingUnitBridges(state)
            val swimEval = FieldhouseWave8Logic.evaluateTroop377HmsrSwimAndDietary(state)
            put("pulseChecksCompletedCount", retentionSummary.pulseChecksCompletedCount)
            put("denChiefsActiveTotal", bridgeSummary.totalDenChiefsPlaced)
            put("hmsrSwimBadge", swimEval.compactBadge)
            val trainingSummary = FieldhouseWave9Logic.evaluatePortfolioAdultTraining(state)
            val cadenceSummary = FieldhouseWave9Logic.evaluateQuarterlyCommissionerCadence(state)
            val trailerEval = FieldhouseWave9Logic.evaluateTroop377TrailerSafety(state)
            put("fullyTrainedUnitsCount", trainingSummary.fullyTrainedUnitsCount)
            put("quarterlyCadencePct", cadenceSummary.completionPct)
            put("trailerReadyLabel", trailerEval.compactBadge)
            val annualCapstoneSummary = FieldhouseWave10Logic.evaluatePortfolioAnnualCapstone(state)
            val cohEval = FieldhouseWave10Logic.evaluateTroop377CourtOfHonor(state)
            val binderEval = FieldhouseWave10Logic.evaluateTroop377HealthBinder(state)
            put("annualPlannedUnitsCount", annualCapstoneSummary.annualPlannedUnitsCount)
            put("cohReadyBadge", cohEval.compactBadge)
            put("ahmrBinderBadge", binderEval.compactBadge)
            val meetingObsSummary = FieldhouseSeason2Wave1Logic.evaluatePortfolioMeetingObservations(state)
            val rtStreakEval = FieldhouseSeason2Wave1Logic.evaluateRtAttendanceStreaks(state)
            val parentSheetEval = FieldhouseSeason2Wave1Logic.evaluateTroop377ParentInfoSheet(state)
            put("meetingObservedUnitsCount", meetingObsSummary.observedUnitsCount)
            put("rtArchivedMonthsCount", rtStreakEval.loggedMonthsCount)
            put("parentSheetReady", parentSheetEval.isParentSheetComplete)
            val metricsTrendSummary = FieldhouseSeason2Wave2Logic.evaluatePortfolioMetricsTrends(state)
            val cadenceForecastSummary = FieldhouseSeason2Wave2Logic.evaluatePortfolioSeasonalCadenceForecast(state, today)
            val runwayEval = FieldhouseSeason2Wave2Logic.evaluateTroop377SeasonalRunway(state)
            put("metricsSnapshotUnitsCount", metricsTrendSummary.unitsWithSnapshotsCount)
            put("unitsOnFivePlusPaceCount", cadenceForecastSummary.unitsOnFivePlusPaceCount)
            put("troopRunwayFunded", runwayEval.isRunwayFunded)
            val cubProgSummary = FieldhouseSeason2Wave3Logic.evaluatePortfolioProgramCoaching(state)
            val aolRetSummary = FieldhouseSeason2Wave3Logic.evaluatePortfolioAolRetention(state)
            val aolHostEval = FieldhouseSeason2Wave3Logic.evaluateTroop377AolOpenHouse(state)
            put("balooReadyPacksCount", cubProgSummary.balooReadyPacksCount)
            put("aolCommittedTotalCount", aolRetSummary.totalCommittedToTroopCount)
            put("troopAolHostReady", aolHostEval.isHostingReady)
            val s2w4OutdoorSummary = FieldhouseSeason2Wave4Logic.evaluatePortfolioOutdoorReadiness(state)
            val s2w4KsiEval = FieldhouseSeason2Wave4Logic.evaluateKlondikeSledInspection(state)
            val s2w4CwEval = FieldhouseSeason2Wave4Logic.evaluateColdWeatherSafety(state)
            val s2w4CampDutyEval = FieldhouseSeason2Wave4Logic.evaluateTroop377CampsiteDuty(state)
            put("outdoorReadyUnitsCount", s2w4OutdoorSummary.fieldReadyUnitsCount)
            put("klondikeSledsPassedCount", s2w4KsiEval.plan.sledsPassedFullGearCount)
            put("coldWeatherPostureCode", s2w4CwEval.postureCode)
            put("windChillF", s2w4CwEval.windChillF)
            put("troopCampsitePlanReady", s2w4CampDutyEval.isCampsiteReady)
            val s2w5InboxEval = FieldhouseSeason2Wave5Logic.evaluateCrossRolePriorityInbox(state, today)
            val s2w5CoachEval = FieldhouseSeason2Wave5Logic.evaluateSmartCoachingSuggestions(state, today)
            put("activeMissionMode", s2w5InboxEval.effectiveMissionMode)
            put("priorityInboxTotalCount", s2w5InboxEval.items.size)
            put("priorityInboxUrgentCount", s2w5InboxEval.urgentCount)
            put("topPriorityHeadline", s2w5InboxEval.effectiveMissionHeadline)
            put("smartCoachHeadline", s2w5CoachEval.topHeadline)
            val s2w69CharterEval = FieldhouseSeason2Waves6To9Logic.evaluatePortfolioCharterAndVisibility(state)
            val s2w69CampEval = FieldhouseSeason2Waves6To9Logic.evaluateSixUnitSummerCampReadiness(state)
            val s2w69HmsrEval = FieldhouseSeason2Waves6To9Logic.evaluateTroop377HmsrWeeklongOps(state)
            val s2w69CovEval = FieldhouseSeason2Waves6To9Logic.evaluateFrontier44CommissionerCoverage(state)
            val s2w69AdultEval = FieldhouseSeason2Waves6To9Logic.evaluateTroop377AdultRecognition(state)
            val s2w69FirewallEval = FieldhouseSeason2Waves6To9Logic.runConfidentialityFirewallLiveAudit(state, today)
            val s2w69QrEval = FieldhouseSeason2Waves6To9Logic.buildMultiFrameOfflineQrRelay(state)
            put("charterAgreementsSignedCount", s2w69CharterEval.charterAgreementsSignedCount)
            put("summerCampUnitsBookedCount", s2w69CampEval.bookedUnitsCount)
            put("hmsrRotationVerified", s2w69HmsrEval.rotationFullyCompliant)
            put("frontierCoveredUnitsCount", s2w69CovEval.coveredTotalCount)
            put("troop377TrainedAdultsCount", s2w69AdultEval.fullyTrainedOutdoorCount)
            put("firewallAuditPassed", s2w69FirewallEval.passed)
            put("qrRelayFrameCount", s2w69QrEval.frames.size)
            val s2w10SeasonEval = FieldhouseSeason2Wave10Logic.evaluateActiveSeasonalLens(state, today)
            val s2w10YoYEval = FieldhouseSeason2Wave10Logic.evaluateYearOverYearComparison(state, null, today)
            put("activeSeasonId", s2w10SeasonEval.effectiveSeasonId)
            put("activeSeasonWristBadge", s2w10SeasonEval.meta.wristBadge)
            put("activeSeasonLabel", s2w10SeasonEval.activeSeasonLabel)
            put("archivedSeasonsCount", state.season2Wave10Operations.archivedSeasons.size)
            put("yoyContactsBadge", s2w10YoYEval.compactYoYContactsBadge)
            val s2w11PlcEval = FieldhouseSeason2Waves11To14Logic.evaluateTroopPatrolMethodPortfolio(state)
            val s2w12DenEval = FieldhouseSeason2Waves11To14Logic.evaluatePackDenOnboardingPortfolio(state)
            val s2w13RtEval = FieldhouseSeason2Waves11To14Logic.evaluateOleyRtInteractiveSuite(state, today)
            val s2w14FrEval = FieldhouseSeason2Waves11To14Logic.evaluateTroop377MultiFundraiserAndStewardship(state)
            put("plcYouthLedTroopsCount", s2w11PlcEval.youthLedStrongTroopsCount)
            put("packsDenOnboardingReadyCount", s2w12DenEval.packsOnboarding30dReadyCount)
            put("rtOpeningUnderTenMin", s2w13RtEval.openingUnderTenMinCompliant)
            put("rtCompletedLessonsCount", state.season2Wave13Operations.completedLessonKeys.size)
            put("troopForm34427Ready", s2w14FrEval.form34427Compliant)
            put("lastPhoneSyncEpochMs", System.currentTimeMillis())
            put("connectedPhoneName", phoneLabel)
        }.toString()
    }

    /**
     * Pure state reducer applying an incoming Pixel Watch 4 action onto FieldhouseState.
     * Returns (updatedState, summaryMessage, stateMutated).
     */
    fun applyWatchActionToState(
        state: FieldhouseState,
        actionObj: JSONObject,
        contextForNotifications: Context? = null
    ): Triple<FieldhouseState, String, Boolean> {
        val type = actionObj.optString("type", "").trim()
        val payload = actionObj.optJSONObject("payload") ?: JSONObject()
        val nowIso = Instant.now().toString()

        return when (type) {
            "THUNDER_HOLD_RESET" -> {
                val epoch = payload.optLong("epochMs", System.currentTimeMillis())
                contextForNotifications?.let {
                    FieldhouseActiveTimerNotifier.startThunderHoldNotification(it, epoch)
                }
                Triple(
                    state.copy(
                        fieldSafety = state.fieldSafety.copy(lastThunderEpochMs = epoch),
                        updatedAt = nowIso
                    ),
                    "Pixel Watch 4 started 30:00 GTSS Thunder Hold",
                    true
                )
            }

            "THUNDER_HOLD_CLEAR" -> {
                Triple(
                    state.copy(
                        fieldSafety = state.fieldSafety.copy(lastThunderEpochMs = null),
                        updatedAt = nowIso
                    ),
                    "Pixel Watch 4 cleared Thunder Hold",
                    true
                )
            }

            "WARMING_ROTATION_START" -> {
                val epoch = payload.optLong("epochMs", System.currentTimeMillis())
                val mins = payload.optInt("minutes", state.fieldOpsV370.klondikeWarmupMinutes).coerceIn(5, 120)
                contextForNotifications?.let {
                    FieldhouseActiveTimerNotifier.startKlondikeRotationNotification(it, epoch, mins)
                }
                Triple(
                    state.copy(
                        platformV400 = state.platformV400.copy(klondikeRotationStartedEpochMs = epoch),
                        fieldOpsV370 = state.fieldOpsV370.copy(klondikeWarmupMinutes = mins),
                        updatedAt = nowIso
                    ),
                    "Pixel Watch 4 started ${mins}m Klondike Warming Rotation",
                    true
                )
            }

            "VOICE_CONTACT_DEBRIEF" -> {
                val unitId = payload.optString("unitId", "pack-358").ifBlank { "pack-358" }
                val transcript = payload.optString("transcript", "").trim()
                val contactDate = payload.optString("contactDate", LocalDate.now().toString())
                    .ifBlank { LocalDate.now().toString() }
                if (transcript.isBlank()) {
                    return Triple(state, "Empty voice transcript ignored", false)
                }
                val parsed = FieldhouseV390FlagshipLogic.parseVoiceDebriefToContactDraft(
                    transcript = transcript,
                    units = state.units,
                    defaultUnitId = unitId,
                    todayIso = contactDate
                )
                val targetUnits = when (parsed.unitTarget) {
                    "paired-358" -> state.units.filter { it.pairedGroup == "358" }
                    "paired-585" -> state.units.filter { it.pairedGroup == "585" }
                    else -> state.units.filter { it.id == unitId }.ifEmpty {
                        state.units.filter { it.id == parsed.unitTarget }
                    }
                }.ifEmpty { listOfNotNull(state.units.firstOrNull()) }

                val newEntries = targetUnits.mapIndexed { idx, u ->
                    UnitContactEntry(
                        id = "cnt-watch-${System.currentTimeMillis()}-$idx",
                        unitId = u.id,
                        unitName = u.name,
                        contactDate = contactDate,
                        contactFormat = parsed.contactFormat,
                        leadersSpokenWith = parsed.leadersSpokenWith,
                        strengthsObserved = "[Pixel Watch 4] ${parsed.strengthsObserved}",
                        collaborativeGoals = parsed.collaborativeGoals,
                        followUpAction = parsed.followUpAction,
                        followUpDueDate = parsed.followUpDueDate,
                        syncedToMyScouting = false,
                        createdAt = nowIso,
                        updatedAt = nowIso
                    )
                }
                Triple(
                    state.copy(
                        contacts = newEntries + state.contacts,
                        flagshipV390 = state.flagshipV390.copy(lastVoiceTranscript = transcript),
                        updatedAt = nowIso
                    ),
                    "Pixel Watch 4 logged visit for ${targetUnits.joinToString(" & ") { it.name }}",
                    true
                )
            }

            "QUICK_UNIT_VISIT_LOG" -> {
                val unitId = payload.optString("unitId", "pack-358").ifBlank { "pack-358" }
                val contactFormat = payload.optString("contactFormat", "In-Person Visit")
                    .ifBlank { "In-Person Visit" }
                val note = payload.optString("note", "").trim()
                val contactDate = payload.optString("contactDate", LocalDate.now().toString())
                    .ifBlank { LocalDate.now().toString() }
                val targetUnits = when (unitId) {
                    "paired-358" -> state.units.filter { it.pairedGroup == "358" }
                    "paired-585" -> state.units.filter { it.pairedGroup == "585" }
                    else -> state.units.filter { it.id == unitId }
                }.ifEmpty { listOfNotNull(state.units.firstOrNull()) }

                val newEntries = targetUnits.mapIndexed { idx, u ->
                    UnitContactEntry(
                        id = "cnt-watch-quick-${System.currentTimeMillis()}-$idx",
                        unitId = u.id,
                        unitName = u.name,
                        contactDate = contactDate,
                        contactFormat = contactFormat,
                        leadersSpokenWith = "${u.name} Key 3",
                        strengthsObserved = when {
                            note.isBlank() -> "[Pixel Watch 4] $contactFormat check-in with ${u.name} leadership."
                            note.startsWith("[Pixel Watch 4]") -> note
                            else -> "[Pixel Watch 4] $note"
                        },
                        collaborativeGoals = "Continuing unit-led seasonal program and membership goals.",
                        followUpAction = "",
                        followUpDueDate = "",
                        syncedToMyScouting = false,
                        createdAt = nowIso,
                        updatedAt = nowIso
                    )
                }
                Triple(
                    state.copy(
                        contacts = newEntries + state.contacts,
                        updatedAt = nowIso
                    ),
                    "Pixel Watch 4 quick-logged $contactFormat for ${targetUnits.joinToString(" & ") { it.name }}",
                    true
                )
            }

            "TOGGLE_RT_ROLLCALL" -> {
                val unitCode = payload.optString("unitCode", "").trim()
                val present = payload.optBoolean("present", true)
                if (unitCode.isBlank()) return Triple(state, "Missing unitCode", false)
                val cur = state.districtOpsV410.rtPresentUnitCodes
                val nextCodes = if (present) {
                    if (cur.contains(unitCode)) cur else cur + unitCode
                } else {
                    cur - unitCode
                }
                Triple(
                    state.copy(
                        districtOpsV410 = state.districtOpsV410.copy(rtPresentUnitCodes = nextCodes),
                        updatedAt = nowIso
                    ),
                    "Pixel Watch 4 RT Roll-Call: $unitCode (${nextCodes.size}/44)",
                    true
                )
            }

            "PATROL_TRAIL_CHECKIN" -> {
                val patrolName = payload.optString("patrolName", "").trim()
                val stationCode = payload.optString("stationCode", "ST-1").trim()
                val cleared = payload.optBoolean("cleared", true)
                val hhmm = payload.optString("hhmm", "--:--")
                if (patrolName.isBlank()) return Triple(state, "Missing patrolName", false)

                val existingList = state.platformV400.patrolTrailAccountability
                val existingRow = existingList.firstOrNull {
                    it.patrolName.equals(patrolName, ignoreCase = true)
                }
                val updatedList = if (existingRow == null) {
                    existingList + PatrolTrailCheckInKt(
                        patrolName = patrolName,
                        clearedStationCodes = if (cleared) listOf(stationCode) else emptyList(),
                        lastSeenHHMM = hhmm
                    )
                } else {
                    existingList.map { row ->
                        if (!row.patrolName.equals(patrolName, ignoreCase = true)) row
                        else {
                            val nextSet = if (cleared) {
                                (row.clearedStationCodes + stationCode).distinct()
                            } else {
                                row.clearedStationCodes - stationCode
                            }
                            row.copy(clearedStationCodes = nextSet, lastSeenHHMM = hhmm)
                        }
                    }
                }
                Triple(
                    state.copy(
                        platformV400 = state.platformV400.copy(patrolTrailAccountability = updatedList),
                        updatedAt = nowIso
                    ),
                    "Pixel Watch 4 Trail Check-In: $patrolName @ $stationCode",
                    true
                )
            }

            "STATION_JUDGE_SCORE" -> {
                val patrolName = payload.optString("patrolName", "").trim()
                val stationName = payload.optString("stationName", state.stationJudge.activeStationName).trim()
                val pm = payload.optInt("patrolMethod", 20).coerceIn(0, 25)
                val tech = payload.optInt("techSkill", 20).coerceIn(0, 25)
                val sp = payload.optInt("spirit", 20).coerceIn(0, 25)
                val gear = payload.optInt("safetyGear", 20).coerceIn(0, 25)
                if (patrolName.isBlank()) return Triple(state, "Missing patrolName", false)

                val newEntry = StationJudgeEntry(
                    id = "st-watch-${System.currentTimeMillis()}",
                    unitAndPatrolName = patrolName,
                    patrolMethodScore = pm,
                    technicalSkillScore = tech,
                    scoutSpiritScore = sp,
                    safetyGearScore = gear,
                    judgeNote = "Scored on Pixel Watch 4 ($stationName)"
                )
                val filtered = state.stationJudge.entries.filterNot {
                    it.unitAndPatrolName.equals(patrolName, ignoreCase = true)
                }
                val updatedEntries = listOf(newEntry) + filtered
                Triple(
                    state.copy(
                        stationJudge = state.stationJudge.copy(entries = updatedEntries),
                        updatedAt = nowIso
                    ),
                    "Pixel Watch 4 scored $patrolName: ${newEntry.totalScore}/100",
                    true
                )
            }

            "TOGGLE_DELIVERY_BAY_STATUS" -> {
                val bayId = payload.optString("bayId", "").trim()
                if (bayId.isBlank()) return Triple(state, "Missing bay ID", false)
                val sortedReady = payload.optBoolean("sortedReady", false)
                val pickedUpComplete = payload.optBoolean("pickedUpComplete", false)
                val existingBays = state.fieldOpsV430.deliveryDayBays
                val updatedBays = if (existingBays.none { it.id == bayId }) {
                    existingBays + com.chadgeist.frontierfieldhouse.model.DeliveryPickupBayLotKt(
                        id = bayId,
                        bayLabel = payload.optString("bayLabel", bayId).ifBlank { bayId },
                        leadAdult = "Chad Geist",
                        sortedReady = sortedReady,
                        pickedUpComplete = pickedUpComplete
                    )
                } else {
                    existingBays.map { b ->
                        if (b.id == bayId) {
                            b.copy(sortedReady = sortedReady, pickedUpComplete = pickedUpComplete)
                        } else b
                    }
                }
                val bayName = updatedBays.firstOrNull { it.id == bayId }?.bayLabel ?: bayId
                val stLabel = when {
                    pickedUpComplete -> "LOADED ✓"
                    sortedReady -> "SORTED"
                    else -> "STAGING"
                }
                Triple(
                    state.copy(
                        fieldOpsV430 = state.fieldOpsV430.copy(deliveryDayBays = updatedBays),
                        updatedAt = nowIso
                    ),
                    "Pixel Watch 4 Tailgate: $bayName → $stLabel",
                    true
                )
            }

            "COMPLETE_FOLLOW_UP" -> {
                val contactId = payload.optString("contactId", "").trim()
                val unitId = payload.optString("unitId", "").trim()
                val targetId = when {
                    contactId.isNotBlank() && state.contacts.any { it.id == contactId } -> contactId
                    unitId.isNotBlank() -> FieldhouseWave2Logic
                        .getOpenFollowUpInboxItems(state.contacts.filter { it.unitId == unitId })
                        .firstOrNull()
                        ?.contactId
                        .orEmpty()
                    else -> ""
                }
                if (targetId.isBlank()) {
                    return Triple(state, "No matching open follow-up to complete", false)
                }
                val matchedUnitName = state.contacts.firstOrNull { it.id == targetId }?.unitName
                    ?: payload.optString("unitLabel", "Unit").ifBlank { "Unit" }
                val updatedContacts = state.contacts.map { c ->
                    if (c.id == targetId) c.copy(followUpCompleted = true, updatedAt = nowIso) else c
                }
                Triple(
                    state.copy(
                        contacts = updatedContacts,
                        updatedAt = nowIso
                    ),
                    "Pixel Watch 4 completed follow-up ($matchedUnitName)",
                    true
                )
            }

            "LOG_RT_MY6_CONTACTS" -> {
                val (newEntries, skipped) = FieldhouseWave3Logic.buildRtDistrictEventContactsFromRollCall(state)
                if (newEntries.isEmpty()) {
                    return Triple(
                        state,
                        if (skipped > 0) "All $skipped present RT units already logged" else "No present My-6 units to log",
                        false
                    )
                }
                Triple(
                    state.copy(
                        contacts = newEntries + state.contacts,
                        updatedAt = nowIso
                    ),
                    "Pixel Watch 4 logged ${newEntries.size} Oley RT District Event contact(s)",
                    true
                )
            }

            "SET_SEASONAL_LENS" -> {
                val rawLens = payload.optString("seasonalLensMode", "auto").trim()
                val validLenses = setOf(
                    "auto",
                    "fall-recruiting",
                    "winter-klondike-renewal",
                    "spring-crossover",
                    "summer-hmsr"
                )
                val safeLens = if (validLenses.contains(rawLens)) rawLens else "auto"
                val nextState = state.copy(
                    season2Wave10Operations = state.season2Wave10Operations.copy(
                        seasonalLensMode = safeLens
                    ),
                    updatedAt = nowIso
                )
                val eval = FieldhouseSeason2Wave10Logic.evaluateActiveSeasonalLens(nextState)
                Triple(
                    nextState,
                    "Pixel Watch 4 switched Seasonal Lens to ${eval.meta.wristBadge} (${eval.meta.shortLabel})",
                    true
                )
            }

            "REQUEST_SYNC" -> Triple(state, "Pixel Watch 4 requested live snapshot", false)
            "REQUEST_WATCH_APK_BEAM" -> Triple(state, "Pixel Watch 4 requested OTA APK beam", false)
            else -> Triple(state, "Ignored unknown watch event", false)
        }
    }

    fun recordWatchVersion(context: Context, version: String) {
        val clean = version.trim().removePrefix("v").removePrefix("V")
        if (clean.isNotBlank()) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LAST_WATCH_VERSION, clean)
                .apply()
        }
    }

    fun getLastKnownWatchVersion(context: Context): String {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LAST_WATCH_VERSION, "")
            .orEmpty()
    }

    fun pushStateToWatch(
        context: Context,
        state: FieldhouseState,
        onComplete: ((ConnectedWatchInfo) -> Unit)? = null
    ) {
        val appCtx = context.applicationContext
        scope.launch {
            try {
                val json = buildWatchSnapshotJson(state)
                val phoneLabel = Build.MODEL?.takeIf { it.isNotBlank() } ?: "Pixel 10 Pro XL"

                val putReq = PutDataMapRequest.create(PATH_WATCH_SNAPSHOT).apply {
                    dataMap.putString("payload_json", json)
                    dataMap.putString("phone_name", phoneLabel)
                    dataMap.putLong("timestamp_ms", System.currentTimeMillis())
                }.asPutDataRequest().setUrgent()

                Wearable.getDataClient(appCtx).putDataItem(putReq).await()

                val nodes = Wearable.getNodeClient(appCtx).connectedNodes.await()
                val bytes = json.toByteArray(Charsets.UTF_8)
                nodes.forEach { node ->
                    runCatching {
                        Wearable.getMessageClient(appCtx)
                            .sendMessage(node.id, PATH_WATCH_SNAPSHOT, bytes)
                            .await()
                    }
                }

                val stamp = java.time.LocalTime.now()
                    .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss"))
                val label = if (nodes.isNotEmpty()) {
                    "Synced to ${nodes.joinToString(", ") { it.displayName }} at $stamp"
                } else {
                    "Staged in Wearable Data Layer at $stamp"
                }
                appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_LAST_SYNC_LABEL, label)
                    .apply()

                val info = ConnectedWatchInfo(
                    connected = nodes.isNotEmpty(),
                    displayNames = nodes.map { it.displayName },
                    lastSyncLabel = label,
                    watchVersion = getLastKnownWatchVersion(appCtx)
                )
                withContext(Dispatchers.Main) {
                    onComplete?.invoke(info)
                }
            } catch (_: Exception) {
                val fallback = ConnectedWatchInfo(
                    connected = false,
                    displayNames = emptyList(),
                    lastSyncLabel = getLastSyncLabel(appCtx),
                    watchVersion = getLastKnownWatchVersion(appCtx)
                )
                withContext(Dispatchers.Main) {
                    onComplete?.invoke(fallback)
                }
            }
        }
    }

    fun beamLatestWatchApkToWatch(
        context: Context,
        targetNodeId: String? = null,
        onStatus: ((String) -> Unit)? = null,
        onComplete: ((Boolean, String) -> Unit)? = null
    ) {
        val appCtx = context.applicationContext
        scope.launch {
            suspend fun emitStatus(msg: String) {
                withContext(Dispatchers.Main) { onStatus?.invoke(msg) }
            }
            suspend fun finish(ok: Boolean, msg: String) {
                withContext(Dispatchers.Main) { onComplete?.invoke(ok, msg) }
            }

            try {
                val allNodes = Wearable.getNodeClient(appCtx).connectedNodes.await()
                val nodes = if (!targetNodeId.isNullOrBlank()) {
                    allNodes.filter { it.id == targetNodeId }.ifEmpty { allNodes }
                } else {
                    allNodes
                }

                if (nodes.isEmpty()) {
                    finish(false, "Pixel Watch 4 not connected over Bluetooth right now")
                    return@launch
                }

                val savedRepo = AppUpdater.getSavedRepo(appCtx)
                val knownWatchVer = getLastKnownWatchVersion(appCtx)
                emitStatus("Checking latest release on $savedRepo...")

                val releaseInfo = AppUpdater.checkLatestWatchRelease(
                    repoSlug = savedRepo,
                    currentWatchVersion = knownWatchVer
                ).getOrElse { err ->
                    finish(false, "Release lookup failed: ${err.message}")
                    return@launch
                }

                if (releaseInfo.apkDownloadUrl.isBlank()) {
                    finish(false, "Release ${releaseInfo.tagName} has no Pixel Watch 4 APK asset")
                    return@launch
                }

                // Notify watch that phone is downloading & preparing stream
                val metaStart = JSONObject()
                    .put("tagName", releaseInfo.tagName)
                    .put("status", "Pixel 10 downloading ${releaseInfo.tagName}...")
                    .toString()
                    .toByteArray(Charsets.UTF_8)
                nodes.forEach { node ->
                    runCatching {
                        Wearable.getMessageClient(appCtx)
                            .sendMessage(node.id, PATH_WATCH_APK_BEAM, metaStart)
                            .await()
                    }
                }

                emitStatus("Downloading ${releaseInfo.tagName} Watch APK...")
                val apkFile = AppUpdater.downloadWatchApkToCache(
                    context = appCtx,
                    downloadUrl = releaseInfo.apkDownloadUrl,
                    onProgress = { pct ->
                        if (pct % 20 == 0) {
                            scope.launch(Dispatchers.Main) {
                                onStatus?.invoke("Downloading ${releaseInfo.tagName} ($pct%)...")
                            }
                        }
                    }
                ).getOrElse { err ->
                    finish(false, "Watch APK download failed: ${err.message}")
                    return@launch
                }

                val sizeKb = apkFile.length() / 1024L
                val channelClient = Wearable.getChannelClient(appCtx)

                for (node in nodes) {
                    emitStatus("Streaming ${releaseInfo.tagName} (${sizeKb} KB) to ${node.displayName}...")
                    val metaStreaming = JSONObject()
                        .put("tagName", releaseInfo.tagName)
                        .put("status", "Streaming ${releaseInfo.tagName} (${sizeKb} KB)...")
                        .toString()
                        .toByteArray(Charsets.UTF_8)
                    runCatching {
                        Wearable.getMessageClient(appCtx)
                            .sendMessage(node.id, PATH_WATCH_APK_BEAM, metaStreaming)
                            .await()
                    }

                    val channel = channelClient.openChannel(node.id, PATH_WATCH_APK_BEAM).await()
                    try {
                        channelClient.getOutputStream(channel).await().use { out ->
                            FileInputStream(apkFile).use { input ->
                                input.copyTo(out)
                                out.flush()
                            }
                        }
                    } catch (streamErr: Exception) {
                        runCatching { channelClient.close(channel).await() }
                        throw streamErr
                    }
                }

                val names = nodes.joinToString(", ") { it.displayName }
                finish(
                    true,
                    "✓ Beamed ${releaseInfo.tagName} (${sizeKb} KB) to $names — check wrist to confirm install!"
                )
            } catch (e: Exception) {
                finish(false, "Watch APK beam failed: ${e.message ?: "Bluetooth interrupted"}")
            }
        }
    }

    suspend fun queryConnectedWatchInfo(context: Context): ConnectedWatchInfo {
        val appCtx = context.applicationContext
        return try {
            val nodes = Wearable.getNodeClient(appCtx).connectedNodes.await()
            ConnectedWatchInfo(
                connected = nodes.isNotEmpty(),
                displayNames = nodes.map { it.displayName },
                lastSyncLabel = getLastSyncLabel(appCtx),
                watchVersion = getLastKnownWatchVersion(appCtx)
            )
        } catch (_: Exception) {
            ConnectedWatchInfo(
                connected = false,
                displayNames = emptyList(),
                lastSyncLabel = getLastSyncLabel(appCtx),
                watchVersion = getLastKnownWatchVersion(appCtx)
            )
        }
    }

    fun getLastSyncLabel(context: Context): String {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LAST_SYNC_LABEL, "Ready for Pixel Watch 4 Bluetooth / Wi-Fi link")
            .orEmpty()
    }

    fun handleIncomingWatchActionsBatch(
        context: Context,
        actions: List<JSONObject>,
        sourceNodeId: String? = null
    ) {
        if (actions.isEmpty()) return
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val processedSet = LinkedHashSet(
            prefs.getString(KEY_PROCESSED_IDS, "").orEmpty()
                .split(",")
                .filter { it.isNotBlank() }
        )

        val repo = FieldhouseRepository(appCtx)
        var current = repo.loadState()
        var anyMutated = false
        var shouldBeamWatchApk = false
        var latestMsg = "Synced with Pixel Watch 4"
        val ackedIds = mutableListOf<String>()

        for (act in actions) {
            val id = act.optString("id", "")
            val type = act.optString("type", "")
            val reportedVer = act.optString("watchVersion", "")
                .ifBlank { act.optJSONObject("payload")?.optString("watchVersion", "").orEmpty() }
            if (reportedVer.isNotBlank()) {
                recordWatchVersion(appCtx, reportedVer)
            }

            val isRepeatableReq = type == "REQUEST_SYNC" || type == "REQUEST_WATCH_APK_BEAM"
            if (id.isNotBlank()) {
                ackedIds.add(id)
                if (!isRepeatableReq && processedSet.contains(id)) {
                    continue
                }
            }
            if (type == "REQUEST_WATCH_APK_BEAM") {
                shouldBeamWatchApk = true
            }

            val (nextState, msg, mutated) = applyWatchActionToState(current, act, appCtx)
            current = nextState
            if (mutated) {
                anyMutated = true
                latestMsg = msg
            }
            if (id.isNotBlank() && !isRepeatableReq) {
                processedSet.add(id)
            }
        }

        val trimmedIds = processedSet.toList().takeLast(120)
        prefs.edit().putString(KEY_PROCESSED_IDS, trimmedIds.joinToString(",")).apply()

        if (anyMutated) {
            current = repo.saveState(current)
            FieldhouseWidgetProvider.refreshAllWidgets(appCtx)
            notifyInApp(current, latestMsg)
            // Also push updated state to Firestore if Google Cloud Sync is linked!
            if (CloudSyncManager.getConnectedAccount(appCtx) != null) {
                scope.launch {
                    runCatching {
                        CloudSyncManager.syncWorkspace(
                            context = appCtx,
                            localState = current,
                            forcePushLocal = true
                        )
                    }
                }
            }
        }

        if (shouldBeamWatchApk) {
            notifyInApp(current, "Pixel Watch 4 requested OTA update — beaming APK over Bluetooth...")
            beamLatestWatchApkToWatch(
                context = appCtx,
                targetNodeId = sourceNodeId,
                onComplete = { _, msg -> notifyInApp(current, msg) }
            )
        }

        // Acknowledge processed action IDs back to Pixel Watch 4 & push fresh snapshot
        scope.launch {
            if (ackedIds.isNotEmpty()) {
                runCatching {
                    val ackPayload = JSONObject()
                        .put("ackedIds", JSONArray(ackedIds))
                        .toString()
                        .toByteArray(Charsets.UTF_8)
                    val targetNodes = if (!sourceNodeId.isNullOrBlank()) {
                        listOf(sourceNodeId)
                    } else {
                        Wearable.getNodeClient(appCtx).connectedNodes.await().map { it.id }
                    }
                    targetNodes.forEach { nid ->
                        Wearable.getMessageClient(appCtx)
                            .sendMessage(nid, PATH_PHONE_ACK, ackPayload)
                            .await()
                    }
                }
            }
            pushStateToWatch(appCtx, current)
        }
    }
}
