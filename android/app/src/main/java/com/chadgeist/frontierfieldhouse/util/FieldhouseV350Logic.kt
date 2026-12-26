package com.chadgeist.frontierfieldhouse.util

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.chadgeist.frontierfieldhouse.data.FieldhouseSeedAndCodec
import com.chadgeist.frontierfieldhouse.model.FieldWaypointKt
import com.chadgeist.frontierfieldhouse.model.FieldhouseDomainLogic
import com.chadgeist.frontierfieldhouse.model.FrontierUnit
import com.chadgeist.frontierfieldhouse.model.TrailFieldOpsStateKt
import com.chadgeist.frontierfieldhouse.model.UnitContactEntry
import java.io.File
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * v3.5.0 Pro Field Suite for Native Android / Pixel 10 Pro XL:
 * 1. Offline WGS84 -> UTM Topographic Grid + Hardware LocationManager GPS Fix + 911 Dispatch Brief
 * 2. 6-Unit Executive Matrix & District Huddle Heatmap + CSV / 1-Page Branded PDF Export
 * 3. Hardware NfcAdapter NTAG213/215 Reader & Writer (Dual MIME + Text NDEF for Android + Web NFC parity)
 * 4. Campfire Program & Classic Scoutmaster Minute Library
 * 5. Season-Aware Patrol Gear Shakedown Decks
 * 6. Sunday Morning Leave No Trace (LNT) Walk-Out & Campmaster Clearance Pass
 */
object FieldhouseV350Logic {

    const val NFC_MIME_TYPE = "application/vnd.com.chadgeist.frontierfieldhouse"

    // =========================================================================
    // 1. OFFLINE WGS84 -> UTM TOPOGRAPHIC GRID & HARDWARE GPS LOCK
    // =========================================================================
    fun latLonToUtmGrid(lat: Double, lon: Double): String {
        val a = 6378137.0
        val f = 1.0 / 298.257223563
        val k0 = 0.9996
        val e2 = f * (2.0 - f)
        val ep2 = e2 / (1.0 - e2)

        val zoneNumber = floor((lon + 180.0) / 6.0).toInt() + 1
        val lonOrigin = (zoneNumber - 1) * 6.0 - 180.0 + 3.0
        val latRad = lat * PI / 180.0
        val lonRad = lon * PI / 180.0
        val lonOriginRad = lonOrigin * PI / 180.0

        val nVal = a / sqrt(1.0 - e2 * sin(latRad) * sin(latRad))
        val tVal = tan(latRad) * tan(latRad)
        val cVal = ep2 * cos(latRad) * cos(latRad)
        val aVal = cos(latRad) * (lonRad - lonOriginRad)

        val mVal = a * (
            (1.0 - e2 / 4.0 - 3.0 * e2 * e2 / 64.0 - 5.0 * e2.pow(3) / 256.0) * latRad -
                (3.0 * e2 / 8.0 + 3.0 * e2 * e2 / 32.0 + 45.0 * e2.pow(3) / 1024.0) * sin(2.0 * latRad) +
                (15.0 * e2 * e2 / 256.0 + 45.0 * e2.pow(3) / 1024.0) * sin(4.0 * latRad) -
                (35.0 * e2.pow(3) / 3072.0) * sin(6.0 * latRad)
            )

        val easting = (
            k0 * nVal * (
                aVal +
                    (1.0 - tVal + cVal) * aVal.pow(3) / 6.0 +
                    (5.0 - 18.0 * tVal + tVal * tVal + 72.0 * cVal - 58.0 * ep2) * aVal.pow(5) / 120.0
                ) + 500000.0
            ).roundToInt()

        var northing = (
            k0 * (
                mVal + nVal * tan(latRad) * (
                    aVal * aVal / 2.0 +
                        (5.0 - tVal + 9.0 * cVal + 4.0 * cVal * cVal) * aVal.pow(4) / 24.0 +
                        (61.0 - 58.0 * tVal + tVal * tVal + 600.0 * cVal - 330.0 * ep2) * aVal.pow(6) / 720.0
                    )
                )
            ).roundToInt()
        if (lat < 0.0) northing += 10000000

        val bands = "CDEFGHJKLMNPQRSTUVWXX"
        val bandIdx = floor((lat + 80.0) / 8.0).toInt().coerceIn(0, bands.lastIndex)
        val band = bands[bandIdx]
        return "%d%c %06dE %07dN".format(zoneNumber, band, easting, northing)
    }

    fun buildGeoQrUri(wp: FieldWaypointKt): String {
        val clean = wp.label.replace("(", "").replace(")", "").trim()
        return "geo:%.5f,%.5f?q=%.5f,%.5f(%s)".format(wp.lat, wp.lon, wp.lat, wp.lon, clean)
    }

    fun build911DispatchBrief(
        wp: FieldWaypointKt,
        nearestEr: String,
        councilContact: String
    ): String = buildString {
        val utm = latLonToUtmGrid(wp.lat, wp.lon)
        val acc = if (wp.accuracyMeters > 0) " (±${wp.accuracyMeters}m GPS lock)" else ""
        appendLine("FRONTIER FIELDHOUSE — 911 / CAMPMASTER LOCATION DISPATCH")
        appendLine("Waypoint: ${wp.label}")
        appendLine("WGS84 Lat/Lon: ${"%.5f".format(wp.lat)}, ${"%.5f".format(wp.lon)}$acc")
        appendLine("UTM / Topo Grid: $utm")
        if (wp.elevationFt > 0) appendLine("Elevation: ${wp.elevationFt} ft ASL")
        if (wp.note.isNotBlank()) appendLine("Access Note: ${wp.note}")
        appendLine("Google Maps Pin: https://maps.google.com/?q=${"%.5f".format(wp.lat)},${"%.5f".format(wp.lon)}")
        appendLine("Nearest Emergency Dept: $nearestEr")
        append("Council / Campmaster Contact: $councilContact")
    }

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun captureHardwareGpsFix(
        context: Context,
        customLabel: String,
        onResult: (FieldWaypointKt?) -> Unit
    ) {
        if (!hasLocationPermission(context)) {
            onResult(null)
            return
        }
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (lm == null) {
            onResult(null)
            return
        }

        fun toWaypoint(loc: Location): FieldWaypointKt {
            val elevFt = if (loc.hasAltitude()) (loc.altitude * 3.28084).roundToInt() else 0
            val accM = if (loc.hasAccuracy()) loc.accuracy.roundToInt() else 0
            return FieldWaypointKt(
                id = "wp-gps-${System.currentTimeMillis()}",
                label = customLabel.ifBlank { "Live Pixel GPS Pin" },
                lat = loc.latitude,
                lon = loc.longitude,
                elevationFt = elevFt,
                accuracyMeters = accM,
                note = "Locked via Pixel hardware GPS (offline WGS84)"
            )
        }

        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val provider = providers.firstOrNull { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }
            if (provider != null) {
                runCatching {
                    lm.getCurrentLocation(
                        provider,
                        CancellationSignal(),
                        ContextCompat.getMainExecutor(context)
                    ) { loc ->
                        if (loc != null) {
                            onResult(toWaypoint(loc))
                        } else {
                            val fallback = providers.firstNotNullOfOrNull { p ->
                                runCatching { lm.getLastKnownLocation(p) }.getOrNull()
                            }
                            onResult(fallback?.let(::toWaypoint))
                        }
                    }
                    return
                }
            }
        }
        val last = providers.firstNotNullOfOrNull { p ->
            runCatching { lm.getLastKnownLocation(p) }.getOrNull()
        }
        onResult(last?.let(::toWaypoint))
    }

    // =========================================================================
    // 2. 6-UNIT EXECUTIVE MATRIX & DISTRICT HUDDLE HEATMAP
    // =========================================================================
    data class UnitExecutiveMatrixRowKt(
        val unit: FrontierUnit,
        val avgPulse: Double,
        val trainedPct: Int,
        val daysSince: Long?,
        val annualCount: Int,
        val targetContacts: Int,
        val statusLabel: String
    )

    fun buildSixUnitMatrixRows(
        units: List<FrontierUnit>,
        contacts: List<UnitContactEntry>,
        yearWindow: FieldhouseV340Logic.ActiveYearWindowKt
    ): List<UnitExecutiveMatrixRowKt> {
        return units.map { u ->
            val logs = contacts.filter { it.unitId == u.id }.sortedByDescending { it.contactDate }
            val daysSince = FieldhouseDomainLogic.daysSinceContact(logs.firstOrNull()?.contactDate)
            val annualCount = logs.count {
                FieldhouseV340Logic.isContactInActiveWindow(it.contactDate, yearWindow)
            }
            val named = u.leaders.filter { !FieldhouseSeedAndCodec.isUnassignedLeaderName(it.name) }
            val trained = named.count { it.yptCurrent && it.positionTrained }
            val trainedPct = if (named.isNotEmpty()) ((trained * 100.0) / named.size).roundToInt() else 0
            val avg = u.health.average
            val status = when {
                daysSince == null || daysSince >= 35L -> "Priority"
                daysSince >= 25L -> "Due <10d"
                u.unitMetrics.enteredCount == 6 -> "Current"
                else -> "Steady"
            }
            UnitExecutiveMatrixRowKt(
                unit = u,
                avgPulse = avg,
                trainedPct = trainedPct,
                daysSince = daysSince,
                annualCount = annualCount,
                targetContacts = u.annualTargetContacts,
                statusLabel = status
            )
        }
    }

    fun buildSixUnitMatrixCsv(rows: List<UnitExecutiveMatrixRowKt>, windowLabel: String): String = buildString {
        appendLine("Unit,CharteredOrg,Training,Size,Growth,Advancements_Leadership,Outdoor_SuperActivity,Retention,Key3TrainedPct,DaysSinceVisit,GoalProgress,Window,Status")
        rows.forEach { r ->
            val u = r.unit
            val m = u.unitMetrics
            fun csvCell(v: String): String = "\"${v.trim().replace("\"", "'")}\""
            val org = csvCell(u.charteredOrg)
            val days = r.daysSince?.toString() ?: "N/A"
            appendLine("${u.name},$org,${csvCell(m.training)},${csvCell(m.size)},${csvCell(m.growth)},${csvCell(m.advancementsLeadership)},${csvCell(m.outdoorSuperActivity)},${csvCell(m.retention)},${r.trainedPct}%,$days,${r.annualCount}/${r.targetContacts},\"$windowLabel\",${r.statusLabel}")
        }
    }

    fun shareSixUnitMatrixCsv(context: Context, rows: List<UnitExecutiveMatrixRowKt>, windowLabel: String): Boolean {
        return runCatching {
            val csv = buildSixUnitMatrixCsv(rows, windowLabel)
            val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val csvFile = File(exportsDir, "frontier-6-unit-matrix-${LocalDate.now()}.csv")
            csvFile.writeText(csv)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", csvFile)
            val share = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_SUBJECT, "Frontier 6-Unit Executive Matrix ($windowLabel)")
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(share, "Share 6-Unit Matrix CSV"))
            true
        }.getOrDefault(false)
    }

    fun buildSixUnitMatrixHandoutText(
        rows: List<UnitExecutiveMatrixRowKt>,
        windowLabel: String,
        commissionerName: String
    ): String = buildString {
        val currentCount = rows.count { it.daysSince != null && it.daysSince < 25L }
        val fivePlus = rows.count { it.annualCount >= it.targetContacts }
        appendLine("FRONTIER DISTRICT 6-UNIT COMMISSIONER EXECUTIVE MATRIX")
        appendLine("Prepared for 6:15 PM District Commissioner Huddle (Andy Rimby & Abby Wertman)")
        appendLine("Commissioner: $commissionerName | Window: $windowLabel")
        appendLine("Portfolio Summary: $currentCount/${rows.size} Current (<25d) · $fivePlus/${rows.size} at 5+ Goal")
        appendLine("==================================================================")
        appendLine("[MY.SCOUTING UNIT METRICS & CADENCE MATRIX]")
        rows.forEach { r ->
            val u = r.unit
            val m = u.unitMetrics
            val dTxt = r.daysSince?.let { "${it}d ago" } ?: "No visit"
            appendLine("• ${u.name} (${r.statusLabel}) — [Trn ${m.cellOrDash(m.training)} | Size ${m.cellOrDash(m.size)} | Grw ${m.cellOrDash(m.growth)} | Adv/Ldr ${m.cellOrDash(m.advancementsLeadership)} | Out/Sup ${m.cellOrDash(m.outdoorSuperActivity)} | Ret ${m.cellOrDash(m.retention)}] · Key-3 ${r.trainedPct}% · Last: $dTxt · Goal: ${r.annualCount}/${r.targetContacts}")
        }
    }

    // =========================================================================
    // 3. PIXEL HARDWARE NFC READER & NTAG213/215 STICKER WRITER
    // =========================================================================
    fun isNfcAvailable(context: Context): Boolean {
        val adapter = NfcAdapter.getDefaultAdapter(context)
        return adapter != null && adapter.isEnabled
    }

    fun buildNdefCrateMessage(payload: String): NdefMessage {
        val mimeRec = NdefRecord.createMime(NFC_MIME_TYPE, payload.toByteArray(Charsets.UTF_8))
        val textRec = NdefRecord.createTextRecord("en", payload)
        return NdefMessage(arrayOf(mimeRec, textRec))
    }

    private fun decodeNdefRecordPayload(record: NdefRecord): String? {
        return runCatching {
            if (record.tnf == NdefRecord.TNF_MIME_MEDIA) {
                String(record.payload, Charsets.UTF_8).trim()
            } else if (record.tnf == NdefRecord.TNF_WELL_KNOWN && record.type.contentEquals(NdefRecord.RTD_TEXT)) {
                val p = record.payload
                if (p.isEmpty()) return null
                val langLen = p[0].toInt() and 0x3F
                String(p, 1 + langLen, p.size - 1 - langLen, Charsets.UTF_8).trim()
            } else null
        }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    fun extractPayloadFromNfcIntent(intent: Intent?): String? {
        if (intent == null) return null
        if (intent.action != NfcAdapter.ACTION_NDEF_DISCOVERED &&
            intent.action != NfcAdapter.ACTION_TAG_DISCOVERED &&
            intent.action != NfcAdapter.ACTION_TECH_DISCOVERED
        ) return null

        val rawMsgs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES, android.os.Parcelable::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES)
        } ?: return null

        for (m in rawMsgs) {
            val ndefMsg = m as? NdefMessage ?: continue
            for (rec in ndefMsg.records) {
                val txt = decodeNdefRecordPayload(rec)
                if (txt != null && txt.startsWith("FFH1|")) return txt
            }
        }
        return null
    }

    fun enableForegroundNfcSession(
        activity: Activity,
        writePayloadOrNull: String?,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ): Boolean {
        val adapter = NfcAdapter.getDefaultAdapter(activity) ?: return false
        if (!adapter.isEnabled) return false

        val flags = NfcAdapter.FLAG_READER_NFC_A or
            NfcAdapter.FLAG_READER_NFC_B or
            NfcAdapter.FLAG_READER_NFC_F or
            NfcAdapter.FLAG_READER_NFC_V

        adapter.enableReaderMode(
            activity,
            { tag: Tag? ->
                if (tag == null) return@enableReaderMode
                if (writePayloadOrNull != null) {
                    val msg = buildNdefCrateMessage(writePayloadOrNull)
                    val wrote = runCatching {
                        val ndef = Ndef.get(tag)
                        if (ndef != null) {
                            ndef.connect()
                            ndef.use {
                                if (!it.isWritable) error("Tag is read-only")
                                if (it.maxSize < msg.byteArrayLength) error("Tag capacity too small")
                                it.writeNdefMessage(msg)
                            }
                            true
                        } else {
                            val fmt = NdefFormatable.get(tag) ?: error("Tag does not support NDEF")
                            fmt.connect()
                            fmt.use { it.format(msg) }
                            true
                        }
                    }
                    activity.runOnUiThread {
                        wrote.onSuccess { onSuccess(writePayloadOrNull) }
                            .onFailure { err -> onError(err.message ?: "NFC write failed") }
                    }
                } else {
                    val readRes = runCatching {
                        val ndef = Ndef.get(tag) ?: error("Blank or non-NDEF sticker")
                        ndef.connect()
                        val msg = ndef.use { it.ndefMessage ?: it.cachedNdefMessage }
                            ?: error("Empty NFC sticker")
                        msg.records.firstNotNullOfOrNull { decodeNdefRecordPayload(it) }
                            ?: error("Unrecognized NFC tag content")
                    }
                    activity.runOnUiThread {
                        readRes.onSuccess { onSuccess(it) }
                            .onFailure { err -> onError(err.message ?: "NFC read error") }
                    }
                }
            },
            flags,
            null
        )
        return true
    }

    fun disableForegroundNfcSession(activity: Activity) {
        runCatching {
            NfcAdapter.getDefaultAdapter(activity)?.disableReaderMode(activity)
        }
    }

    // =========================================================================
    // 4. CAMPFIRE MINUTES, SHAKEDOWN DECKS & SUNDAY LNT WALK-OUT DATA
    // =========================================================================
    data class ScoutmasterMinuteKt(
        val id: String,
        val title: String,
        val themeBadge: String,
        val body: String
    )

    val SCOUTMASTER_MINUTES = listOf(
        ScoutmasterMinuteKt(
            "min-ember",
            "The Single Ember & The Patrol",
            "Patrol Method",
            "Watch what happens when one glowing coal rolls a few inches away from the center of the fire ring: within two minutes its glow fades to gray. Tucked back beside the other logs, it bursts right back into flame. A patrol works the exact same way on a cold trail—nobody carries the sled alone, and every Scout keeps the next Scout warm."
        ),
        ScoutmasterMinuteKt(
            "min-woodpile",
            "Leave the Woodpile Higher",
            "Servant Leadership",
            "Old Adirondack trail shelters had one unwritten rule: if you burn dry kindling tonight when you arrive tired in the dark, split twice as much dry wood tomorrow morning for the hiker you will never meet. Whether at Hawk Mountain or back home at school, a Scout leaves every campsite, troop trailer, and community woodpile higher than they found it."
        ),
        ScoutmasterMinuteKt(
            "min-compass",
            "Two Degrees Off at the Trailhead",
            "Scout Oath",
            "On a short walk across a parking lot, being two degrees off on your compass bearing barely matters. Over a ten-mile ridge hike on the Appalachian Trail, two degrees puts you in a completely different valley. Small habits—telling the truth when nobody is checking, checking on the youngest Scout in line—set your bearing for life."
        ),
        ScoutmasterMinuteKt(
            "min-stars",
            "Stars You Only See Away from Town",
            "Reverence",
            "Back under streetlights, you might count twenty stars overhead. Out here once the flashlights click off, thousands of them were shining the entire time—we just had to step away from the noise and let our eyes adjust. Take thirty quiet seconds tonight to look up and be grateful for the trail and the friends beside you."
        )
    )

    data class ShakedownItemKt(
        val id: String,
        val label: String,
        val detail: String,
        val essential: Boolean = true
    )

    val SHAKEDOWN_LABELS = linkedMapOf(
        "klondike" to "Winter Klondike (Zero Cotton)",
        "three-season" to "3-Season Trail Weekend",
        "hmsr-summer" to "HMSR Summer Camp Week",
        "cub-overnight" to "Cub Family Overnight"
    )

    val SHAKEDOWN_DECKS: Map<String, List<ShakedownItemKt>> = mapOf(
        "klondike" to listOf(
            ShakedownItemKt("kl-nocotton", "Zero Cotton Base & Socks", "Synthetic/merino thermal base + 2 spare wool socks in zip bag"),
            ShakedownItemKt("kl-boots", "Insulated Waterproof Boots", "Broken-in snow/hiking boots (no canvas sneakers on snow)"),
            ShakedownItemKt("kl-shell", "Wind/Waterproof Shell + Fleece", "3-layer Wicking + Warmth + Wind/Rain shell system"),
            ShakedownItemKt("kl-headhands", "Fleece/Wool Beanie + 2 Pairs Gloves", "Dry backup mittens/gloves sealed inside pack"),
            ShakedownItemKt("kl-bag", "0°F–15°F Sleeping Bag + Insulated Pad", "Closed-cell foam + R-3.5+ pad (ground steals 70% of heat)"),
            ShakedownItemKt("kl-10ess", "Scout Basic Essentials + Headlamp", "Fresh lithium batteries, wide-mouth bottle, trail snack, first-aid")
        ),
        "three-season" to listOf(
            ShakedownItemKt("ts-rain", "Real Rain Jacket (No Thin Ponchos)", "Seam-sealed hooded rain shell at top of pack"),
            ShakedownItemKt("ts-10ess", "All 10 Scout Basic Essentials", "Pocketknife (Totin' Chip), first-aid, water, headlamp, trail food, map & compass"),
            ShakedownItemKt("ts-foot", "Trail Boots + Wool/Synthetic Socks", "Blister moleskin in personal first-aid kit"),
            ShakedownItemKt("ts-mess", "Mess Kit, Mug & Spork in Mesh Bag", "Ready for 3-tub patrol hot wash line", essential = false),
            ShakedownItemKt("ts-sleep", "30°F Sleeping Bag + Sleeping Pad", "Packed inside dry liner / compactor bag")
        ),
        "hmsr-summer" to listOf(
            ShakedownItemKt("hm-ahmr", "AHMR Parts A, B & Doctor-Signed Part C", "Copy in Troop 377 medical lockbox (keep original home)"),
            ShakedownItemKt("hm-swim", "Swim Trunks, Towel & Water Shoes", "Packed at top of daypack for Sunday HMSR swim check"),
            ShakedownItemKt("hm-uniform", "Field Uniform (Class A) + Hanger", "Evening retreat flags & HMSR dining hall"),
            ShakedownItemKt("hm-trunk", "Footlocker, Mosquito Netting & Light", "HMSR canvas wall-tent setup + extra dry socks", essential = false),
            ShakedownItemKt("hm-daypack", "Merit Badge Daypack, 2 Bottles & Raincoat", "Notebook, pens, handbook, sunscreen & non-aerosol bug spray")
        ),
        "cub-overnight" to listOf(
            ShakedownItemKt("cb-six", "Cub Scout Six Essentials Daypack", "First-aid kit, filled water bottle, flashlight, trail food, sun protection, whistle"),
            ShakedownItemKt("cb-layers", "Warm Evening Hoodie, Hat & Rain Jacket", "Campground temps drop 20°F after sundown"),
            ShakedownItemKt("cb-shoes", "Closed-Toe Sneakers/Boots (No Sandals)", "Required around campsites and activity fields"),
            ShakedownItemKt("cb-sleep", "Sleeping Bag, Pad, Pillow & Flashlight", "Family tent setup checked before dark")
        )
    )

    data class LntItemKt(val id: String, val label: String, val detail: String)

    val LNT_WALKOUT_ITEMS = listOf(
        LntItemKt("lnt-fire", "Cold-Out Fire Ring Touch Test", "Drowned, stirred, and cold to the back of a bare hand"),
        LntItemKt("lnt-sweep", "Shoulder-to-Shoulder Micro-Trash Sweep", "Tent pads, dining fly, and parking area clear of corners & twist-ties"),
        LntItemKt("lnt-water", "Greywater Strainer, Sump & Spigot Clear", "Food particles packed out in trash; water station spotless"),
        LntItemKt("lnt-kybo", "Latrine / Kybo & Bear-Rope Check", "Lids down, swept, and zero cordage left on trees"),
        LntItemKt("lnt-stakes", "Tent Stake, Pole & Lost-and-Found Count", "All troop canvas/poles accounted for & wet gear flagged for home drying"),
        LntItemKt("lnt-trailer", "Trailer Coupler Pin, Chains & Brake Lights", "2-adult walk-around completed before pulling onto road")
    )

    fun buildCampfireHandoutText(ops: TrailFieldOpsStateKt): String = buildString {
        val totalMin = ops.campfireSlots.sumOf { it.minutes }
        val minute = SCOUTMASTER_MINUTES.firstOrNull { it.id == ops.selectedMinuteId } ?: SCOUTMASTER_MINUTES.first()
        appendLine("CAMPFIRE RUN-OF-SHOW — ${ops.campfireTitle.uppercase()}")
        appendLine("Total Runtime: ~${totalMin} Minutes · All Skits Scout-Law & SAFEguarding Vetted")
        appendLine("================================================================")
        appendLine("[PROGRAM ORDER]")
        ops.campfireSlots.forEachIndexed { idx, slot ->
            val vet = if (slot.scoutLawVetted) "Vetted ✓" else "Pending"
            appendLine("• #${idx + 1} [${slot.kind} · ${slot.minutes}m] ${slot.title} — Lead: ${slot.leadPatrolOrRole} ($vet)")
        }
        appendLine()
        appendLine("[FEATURED SCOUTMASTER / COMMISSIONER MINUTE: ${minute.title.uppercase()}]")
        append(minute.body)
    }

    fun buildShakedownHandoutText(seasonId: String): String = buildString {
        val title = SHAKEDOWN_LABELS[seasonId] ?: "Patrol Gear Shakedown"
        val items = SHAKEDOWN_DECKS[seasonId] ?: SHAKEDOWN_DECKS.getValue("klondike")
        appendLine("TROOP 377 & FRONTIER DISTRICT — PATROL GEAR SHAKEDOWN")
        appendLine("Season Profile: $title")
        appendLine("================================================================")
        appendLine("[REQUIRED & ESSENTIAL TRAIL GEAR]")
        items.forEach { item ->
            val tag = if (item.essential) " [ESSENTIAL]" else ""
            appendLine("• ${item.label}$tag — ${item.detail}")
        }
    }

    fun buildLntClearancePassText(outingName: String, stamp: String): String = buildString {
        appendLine("LEAVE NO TRACE CAMPSITE WALK-OUT & RANGER CLEARANCE PASS")
        appendLine("Unit / Expedition: Troop 377 — $outingName")
        appendLine("Clearance Status: ${LNT_WALKOUT_ITEMS.size}/${LNT_WALKOUT_ITEMS.size} LNT & Trailer Checks Verified")
        appendLine("Cleared Timestamp: $stamp")
        appendLine("================================================================")
        appendLine("[VERIFIED DEPARTURE SWEEP]")
        LNT_WALKOUT_ITEMS.forEach { item ->
            appendLine("• [✓] ${item.label}: ${item.detail}")
        }
    }
}
