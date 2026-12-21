package com.chadgeist.frontierfieldhouse.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.content.FileProvider
import com.chadgeist.frontierfieldhouse.model.DistrictMilestone
import com.chadgeist.frontierfieldhouse.model.QuartermasterGearItem
import com.chadgeist.frontierfieldhouse.model.UnitContactEntry
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

/**
 * v3.4.0 Competitive-Edge Scouting Utilities:
 * 1. Woggle-Style Two-Leg Vehicle Leg Helpers
 * 2. .ics Calendar Feed Parser & Deduplicating Merger (Zero Youth PII)
 * 3. National Scouting-Year (Jun 1 – May 31) vs. Calendar-Year Window
 * 4. GearLog-Style QR Chuckbox/Tent Tags (FFH1|GEAR|...) & Printable Tag Sheet
 * 5. Live NWS Trail Weather, Wind-Chill & Offline NOAA Astronomical Sunset
 * 6. Native Android PdfDocument 1-Page Branded Editorial PDF Exporter & Share Sheet
 */
object FieldhouseV340Logic {

    // =========================================================================
    // 1. VEHICLE LEG HELPERS
    // =========================================================================
    fun cycleVehicleLeg(current: String): String = when (current) {
        "both" -> "outbound"
        "outbound" -> "return"
        else -> "both"
    }

    fun formatVehicleLegLabel(leg: String): String = when (leg) {
        "outbound" -> "→ Fri"
        "return" -> "← Sun"
        else -> "⇄ Both"
    }

    // =========================================================================
    // 2. .ICS CALENDAR FEED PARSER (SCOUTBOOK PLUS / TROOPWEBHOST / HMC)
    // =========================================================================
    private fun unescapeIcs(raw: String): String = raw
        .replace(Regex("\\\\n", RegexOption.IGNORE_CASE), " ")
        .replace("\\,", ",")
        .replace("\\;", ";")
        .replace(Regex("\\s+"), " ")
        .trim()

    private fun classifyEvent(title: String, location: String): Pair<String, Boolean> {
        val hay = "$title $location".lowercase()
        val isTroop377 = hay.contains("377") || hay.contains("hmsr") || hay.contains("krispy") || hay.contains("giving bean")
        val isRoundtable = hay.contains("roundtable") || hay.contains("klondike") || hay.contains("first aid") || hay.contains("camporee")
        val isCommissioner = hay.contains("commissioner") || hay.contains("307") || hay.contains("333") ||
            hay.contains("358") || hay.contains("585") || hay.contains("recharter") || hay.contains("renewal")
        val isPolicy = hay.contains("gtss") || hay.contains("ypt") || hay.contains("safeguarding") || hay.contains("policy")
        val otherDistrict = (hay.contains("council") || hay.contains("octoraro") || hay.contains("cacoosing") || hay.contains("schuylkill")) &&
            !hay.contains("frontier")

        val category = when {
            isTroop377 -> "Troop 377"
            isRoundtable -> "Roundtable"
            isCommissioner -> "Commissioner"
            isPolicy -> "2027 Policy"
            else -> "Council"
        }
        val isFrontier = isTroop377 || isRoundtable || isCommissioner || hay.contains("frontier") || !otherDistrict
        return category to isFrontier
    }

    fun parseIcsCalendarEvents(rawIcs: String): List<DistrictMilestone> {
        if (rawIcs.isBlank() || !rawIcs.contains("BEGIN:VEVENT")) return emptyList()
        val unfolded = rawIcs.replace(Regex("\\r?\\n[ \\t]"), "")
        val lines = unfolded.lines()

        val result = mutableListOf<DistrictMilestone>()
        var inEvent = false
        var summary = ""
        var dtStart = ""
        var location = ""

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed == "BEGIN:VEVENT") {
                inEvent = true
                summary = ""
                dtStart = ""
                location = ""
                continue
            }
            if (trimmed == "END:VEVENT") {
                if (inEvent && summary.isNotBlank() && dtStart.isNotBlank()) {
                    val (cat, isFr) = classifyEvent(summary, location)
                    val slug = summary.lowercase().replace(Regex("[^a-z0-9]+"), "-").take(28)
                    result.add(
                        DistrictMilestone(
                            id = "ics-$dtStart-$slug",
                            title = summary.take(96),
                            date = dtStart,
                            category = cat,
                            isFrontier = isFr,
                            location = location.take(80)
                        )
                    )
                }
                inEvent = false
                continue
            }
            if (!inEvent) continue
            // Strictly strip ATTENDEE / ORGANIZER lines so zero personal emails/PII ever enter state
            if (trimmed.startsWith("ATTENDEE", ignoreCase = true) || trimmed.startsWith("ORGANIZER", ignoreCase = true)) {
                continue
            }
            val colon = trimmed.indexOf(':')
            if (colon <= 0) continue
            val key = trimmed.substring(0, colon).uppercase()
            val value = trimmed.substring(colon + 1)

            when {
                key == "SUMMARY" || key.startsWith("SUMMARY;") -> summary = unescapeIcs(value)
                key == "LOCATION" || key.startsWith("LOCATION;") -> location = unescapeIcs(value)
                key == "DTSTART" || key.startsWith("DTSTART;") -> {
                    val m = Regex("^(\\d{4})(\\d{2})(\\d{2})").find(value.trim())
                    if (m != null) {
                        dtStart = "${m.groupValues[1]}-${m.groupValues[2]}-${m.groupValues[3]}"
                    }
                }
            }
        }
        return result.sortedBy { it.date }
    }

    fun mergeImportedMilestones(
        existing: List<DistrictMilestone>,
        incoming: List<DistrictMilestone>
    ): Pair<List<DistrictMilestone>, Int> {
        val seen = existing.map { "${it.date}|${it.title.trim().lowercase()}" }.toMutableSet()
        val added = mutableListOf<DistrictMilestone>()
        for (ev in incoming) {
            val k = "${ev.date}|${ev.title.trim().lowercase()}"
            if (seen.add(k)) {
                added.add(ev)
            }
        }
        return (existing + added).sortedBy { it.date } to added.size
    }

    // =========================================================================
    // 3. NATIONAL SCOUTING-YEAR (JUN 1 – MAY 31) vs. CALENDAR-YEAR WINDOW
    // =========================================================================
    data class ActiveYearWindowKt(
        val startDate: String,
        val endDate: String,
        val pillLabel: String
    )

    fun getActiveYearWindow(
        contacts: List<UnitContactEntry>,
        useScoutingYear: Boolean,
        today: LocalDate = LocalDate.now()
    ): ActiveYearWindowKt {
        val latestIso = contacts
            .map { it.contactDate.trim() }
            .filter { Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(it) }
            .maxOrNull() ?: today.toString()

        val parts = latestIso.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: today.year
        val month = parts.getOrNull(1)?.toIntOrNull() ?: today.monthValue

        if (!useScoutingYear) {
            return ActiveYearWindowKt(
                startDate = "%04d-01-01".format(year),
                endDate = "%04d-12-31".format(year),
                pillLabel = "Calendar Yr ($year)"
            )
        }
        val startYr = if (month >= 6) year else year - 1
        val endYr = startYr + 1
        return ActiveYearWindowKt(
            startDate = "%04d-06-01".format(startYr),
            endDate = "%04d-05-31".format(endYr),
            pillLabel = "Scouting Yr (${startYr % 100}–${endYr % 100})"
        )
    }

    fun isContactInActiveWindow(contactDate: String, window: ActiveYearWindowKt): Boolean {
        val d = contactDate.trim()
        return d >= window.startDate && d <= window.endDate
    }

    // =========================================================================
    // 4. GEARLOG-STYLE QR CRATE TAGS (FFH1|GEAR|...)
    // =========================================================================
    data class ScannedGearTagKt(
        val id: String,
        val label: String,
        val category: String
    )

    fun encodeGearQrPayload(item: QuartermasterGearItem): String {
        val safeId = item.id.replace(Regex("[|\\n]"), "").trim().take(40)
        val safeLbl = item.label.replace(Regex("[|\\n]"), " ").trim().take(56)
        val safeCat = item.category.ifBlank { "Gear" }.replace(Regex("[|\\n]"), " ").trim().take(24)
        return "FFH1|GEAR|$safeId|$safeLbl|$safeCat"
    }

    fun parseScannedGearQr(raw: String): ScannedGearTagKt? {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("FFH1|GEAR|")) return null
        val parts = trimmed.split("|")
        if (parts.size < 4) return null
        val id = parts[2].trim()
        val label = parts[3].trim().ifBlank { "Quartermaster Crate" }
        val category = parts.getOrNull(4)?.trim().orEmpty().ifBlank { "Gear" }
        return ScannedGearTagKt(id, label, category)
    }

    fun printAllGearQrLabels(context: Context, gearItems: List<QuartermasterGearItem>) {
        val cardsHtml = gearItems.joinToString("") { item ->
            val matrix = QrCodeGenerator.encodeMatrix(encodeGearQrPayload(item))
            val n = matrix.size
            val quiet = 2
            val vb = n + quiet * 2
            val rects = buildString {
                for (r in 0 until n) {
                    for (c in 0 until n) {
                        if (matrix[r][c]) {
                            append("<rect x=\"${c + quiet}\" y=\"${r + quiet}\" width=\"1\" height=\"1\" fill=\"#0b1b14\"/>")
                        }
                    }
                }
            }
            val patrolLine = item.assignedPatrol.ifBlank { "Trailer Pool" }
            """
            <div class="tag">
              <svg viewBox="0 0 $vb $vb" width="96" height="96" shape-rendering="crispEdges">
                <rect width="$vb" height="$vb" fill="#fff"/>$rects
              </svg>
              <div>
                <div class="eye">TROOP 377 · ${item.category.uppercase()}</div>
                <div class="lbl">${item.label}</div>
                <div class="sub">$patrolLine</div>
              </div>
            </div>
            """.trimIndent()
        }

        val html = """
            <!doctype html><html><head><meta charset="utf-8"/>
            <style>
              body { font-family: sans-serif; margin: 16px; color: #0f1f18; }
              h1 { font-size: 17px; margin: 0 0 12px; border-bottom: 2px solid #0f1f18; padding-bottom: 6px; }
              .grid { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; }
              .tag { display: flex; gap: 10px; align-items: center; border: 1.5px dashed #0f1f18; border-radius: 12px; padding: 8px 10px; }
              .eye { font-size: 9px; font-weight: 800; color: #b45309; }
              .lbl { font-size: 13px; font-weight: 800; margin-top: 2px; }
              .sub { font-size: 11px; color: #475569; margin-top: 3px; }
            </style></head><body>
            <h1>Troop 377 Quartermaster QR Crate &amp; Tent Labels</h1>
            <div class="grid">$cardsHtml</div>
            </body></html>
        """.trimIndent()

        val webView = WebView(context)
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String?) {
                val pm = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
                val adapter = view.createPrintDocumentAdapter("Troop377_QR_Crate_Tags")
                pm.print("Troop 377 QR Crate Tags", adapter, PrintAttributes.Builder().build())
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }

    // =========================================================================
    // 5. LIVE NWS TRAIL WEATHER, WIND-CHILL & NOAA ASTRONOMICAL SUNSET
    // =========================================================================
    data class TrailLocationKt(
        val id: String,
        val shortName: String,
        val lat: Double,
        val lon: Double
    )

    val LOC_HMSR = TrailLocationKt("hmsr", "HMSR Camp", 40.6350, -76.0280)
    val LOC_FRONTIER = TrailLocationKt("frontier", "Frontier RT · Oley", 40.3621, -75.7457)

    data class TrailWeatherSnapshotKt(
        val locationId: String,
        val temperatureF: Int,
        val windSpeedMph: Int,
        val windLabel: String,
        val windChillF: Int,
        val shortForecast: String,
        val sunsetLabel: String,
        val activeAlert: String?
    )

    fun computeWindChillF(tempF: Int, windMph: Int): Int {
        if (tempF > 50 || windMph <= 3) return tempF
        val p = windMph.toDouble().pow(0.16)
        val wc = 35.74 + 0.6215 * tempF - 35.75 * p + 0.4275 * tempF * p
        return wc.roundToInt()
    }

    fun computeLocalSunsetLabel(
        lat: Double,
        lon: Double,
        date: LocalDate = LocalDate.now()
    ): String {
        val dayOfYear = date.dayOfYear
        val rad = PI / 180.0
        val gamma = (2.0 * PI / 365.0) * (dayOfYear - 1)

        val eqTime = 229.18 * (
            0.000075 +
                0.001868 * cos(gamma) -
                0.032077 * sin(gamma) -
                0.014615 * cos(2 * gamma) -
                0.040849 * sin(2 * gamma)
            )
        val decl = 0.006918 -
            0.399912 * cos(gamma) +
            0.070257 * sin(gamma) -
            0.006758 * cos(2 * gamma) +
            0.000907 * sin(2 * gamma) -
            0.002697 * cos(3 * gamma) +
            0.00148 * sin(3 * gamma)

        val cosHa = (cos(90.833 * rad) / (cos(lat * rad) * cos(decl))) - tan(lat * rad) * tan(decl)
        val haDeg = acos(cosHa.coerceIn(-1.0, 1.0)) / rad
        val sunsetUtcMinutes = (720.0 - 4.0 * (lon - haDeg) - eqTime).roundToInt()

        val utcMidnight = date.atStartOfDay(ZoneId.of("UTC"))
        val localSunset = utcMidnight.plusMinutes(sunsetUtcMinutes.toLong())
            .withZoneSameInstant(ZoneId.systemDefault())
            .toLocalTime()
        return localSunset.format(DateTimeFormatter.ofPattern("h:mm a"))
    }

    private const val WEATHER_PREFS = "frontier_fieldhouse_nws_cache"

    fun loadCachedTrailWeather(context: Context, loc: TrailLocationKt): TrailWeatherSnapshotKt? {
        val prefs = context.getSharedPreferences(WEATHER_PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString("wx_${loc.id}", null) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            val temp = o.optInt("tempF", 48)
            val windMph = o.optInt("windMph", 5)
            TrailWeatherSnapshotKt(
                locationId = loc.id,
                temperatureF = temp,
                windSpeedMph = windMph,
                windLabel = o.optString("windLabel", "5 mph"),
                windChillF = computeWindChillF(temp, windMph),
                shortForecast = o.optString("shortForecast", "Clear Trail"),
                sunsetLabel = computeLocalSunsetLabel(loc.lat, loc.lon),
                activeAlert = o.optString("activeAlert", "").ifBlank { null }
            )
        }.getOrNull()
    }

    private fun httpGetJson(urlStr: String): JSONObject {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6000
            readTimeout = 6000
            setRequestProperty("User-Agent", "FrontierFieldhouse/3.4 (ScoutingFieldOps)")
            setRequestProperty("Accept", "application/geo+json")
        }
        return conn.inputStream.bufferedReader().use { JSONObject(it.readText()) }
    }

    fun fetchNwsTrailWeather(context: Context, loc: TrailLocationKt): TrailWeatherSnapshotKt? {
        return runCatching {
            val coord = "%.4f,%.4f".format(loc.lat, loc.lon)
            val pt = httpGetJson("https://api.weather.gov/points/$coord")
            val props = pt.getJSONObject("properties")
            val fcUrl = props.optString("forecastHourly").ifBlank { props.getString("forecast") }
            val fc = httpGetJson(fcUrl)
            val first = fc.getJSONObject("properties").getJSONArray("periods").getJSONObject(0)

            val tempF = first.optInt("temperature", 48)
            val windSpeedStr = first.optString("windSpeed", "5 mph")
            val windDir = first.optString("windDirection", "")
            val windMph = Regex("\\d+").findAll(windSpeedStr)
                .mapNotNull { it.value.toIntOrNull() }
                .maxOrNull() ?: 5
            val windLabel = "$windSpeedStr $windDir".trim()
            val shortFc = first.optString("shortForecast", "Clear")

            val activeAlert = runCatching {
                val al = httpGetJson("https://api.weather.gov/alerts/active?point=$coord")
                val feats = al.optJSONArray("features")
                if (feats != null && feats.length() > 0) {
                    feats.getJSONObject(0).getJSONObject("properties").optString("event", "").ifBlank { null }
                } else null
            }.getOrNull()

            val snap = TrailWeatherSnapshotKt(
                locationId = loc.id,
                temperatureF = tempF,
                windSpeedMph = windMph,
                windLabel = windLabel,
                windChillF = computeWindChillF(tempF, windMph),
                shortForecast = shortFc,
                sunsetLabel = computeLocalSunsetLabel(loc.lat, loc.lon),
                activeAlert = activeAlert
            )

            val cacheJson = JSONObject().apply {
                put("tempF", snap.temperatureF)
                put("windMph", snap.windSpeedMph)
                put("windLabel", snap.windLabel)
                put("shortForecast", snap.shortForecast)
                put("activeAlert", snap.activeAlert ?: "")
            }
            context.getSharedPreferences(WEATHER_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString("wx_${loc.id}", cacheJson.toString())
                .apply()
            snap
        }.getOrNull() ?: loadCachedTrailWeather(context, loc)
    }

    // =========================================================================
    // 6. NATIVE ANDROID PdfDocument 1-PAGE BRANDED EDITORIAL PDF EXPORTER
    // =========================================================================
    fun exportAndShareOnePagePdf(
        context: Context,
        title: String,
        subtitle: String,
        qrText: String,
        fullText: String
    ): Boolean {
        return runCatching {
            val pageWidth = 612 // US Letter 8.5in * 72pt
            val pageHeight = 792 // US Letter 11in * 72pt
            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = doc.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            // Page background
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), bgPaint)

            // Deep Forest Header Banner + Amber Gold Accent Rule
            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0B1B14") }
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), 118f, headerPaint)
            val goldRulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D97706") }
            canvas.drawRect(0f, 118f, pageWidth.toFloat(), 123f, goldRulePaint)

            val eyebrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F3BE58")
                textSize = 9.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText(
                "FRONTIER DISTRICT · HAWK MOUNTAIN COUNCIL · FIELDHOUSE BRIEF",
                34f,
                32f,
                eyebrowPaint
            )

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 18.5f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            canvas.drawText(title.take(54), 34f, 62f, titlePaint)

            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#C5DCD0")
                textSize = 11f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            canvas.drawText(subtitle.take(76), 34f, 84f, subPaint)

            // Crisp Embedded QR Code in Top-Right of Header Banner
            val qrBoxSize = 86f
            val qrLeft = pageWidth - qrBoxSize - 28f
            val qrTop = 16f
            val whiteBox = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            canvas.drawRoundRect(
                RectF(qrLeft, qrTop, qrLeft + qrBoxSize, qrTop + qrBoxSize),
                8f,
                8f,
                whiteBox
            )
            val matrix = QrCodeGenerator.encodeMatrix(qrText.ifBlank { title })
            if (matrix.isNotEmpty()) {
                val n = matrix.size
                val pad = 6f
                val cell = (qrBoxSize - pad * 2f) / n.toFloat()
                val darkPaint = Paint().apply { color = Color.parseColor("#0B1B14") }
                for (r in 0 until n) {
                    for (c in 0 until n) {
                        if (matrix[r][c]) {
                            val x = qrLeft + pad + c * cell
                            val y = qrTop + pad + r * cell
                            canvas.drawRect(x, y, x + cell + 0.25f, y + cell + 0.25f, darkPaint)
                        }
                    }
                }
            }

            // Structured Body Copy (Auto-wrapped to fit 1 Page cleanly)
            val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#92400E")
                textSize = 10.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 10.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val bulletBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D97706")
            }

            var y = 148f
            val maxTextWidth = pageWidth - 68f
            val bottomLimit = pageHeight - 48f

            fun wrapLine(text: String, paint: Paint): List<String> {
                if (paint.measureText(text) <= maxTextWidth) return listOf(text)
                val words = text.split(" ")
                val lines = mutableListOf<String>()
                var current = ""
                for (w in words) {
                    val cand = if (current.isEmpty()) w else "$current $w"
                    if (paint.measureText(cand) <= maxTextWidth) {
                        current = cand
                    } else {
                        if (current.isNotEmpty()) lines.add(current)
                        current = w
                    }
                }
                if (current.isNotEmpty()) lines.add(current)
                return lines
            }

            for (rawLine in fullText.lines()) {
                if (y > bottomLimit) break
                val t = rawLine.trim()
                if (t.isEmpty() || t.all { it == '=' || it == '-' }) {
                    y += 4f
                    continue
                }
                val isHeading = (t.startsWith("[") && t.endsWith("]")) ||
                    (t.endsWith(":") && t.uppercase() == t && t.length >= 6)
                val isBullet = t.startsWith("•") || t.startsWith("- ") || t.startsWith("* ")

                if (isHeading) {
                    y += 6f
                    canvas.drawText(t.removePrefix("[").removeSuffix("]"), 34f, y, sectionPaint)
                    y += 15f
                } else {
                    val wrapped = wrapLine(t, bodyPaint)
                    wrapped.forEachIndexed { idx, wl ->
                        if (y <= bottomLimit) {
                            if (isBullet && idx == 0) {
                                canvas.drawRect(34f, y - 8f, 36.5f, y + 2f, bulletBarPaint)
                                canvas.drawText(wl, 42f, y, bodyPaint)
                            } else {
                                canvas.drawText(wl, if (isBullet) 42f else 34f, y, bodyPaint)
                            }
                            y += 14f
                        }
                    }
                }
            }

            // Footer Bar
            val footerBg = Paint().apply { color = Color.parseColor("#F1F5F3") }
            canvas.drawRect(0f, pageHeight - 32f, pageWidth.toFloat(), pageHeight.toFloat(), footerBg)
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#475569")
                textSize = 9f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText(
                "Scouting America SAFEguarding Compliant · Strictly Zero Youth PII",
                34f,
                pageHeight - 13f,
                footerPaint
            )
            val dateStamp = "Generated ${LocalDate.now()} · Frontier Fieldhouse v3.4"
            val rightX = pageWidth - 34f - footerPaint.measureText(dateStamp)
            canvas.drawText(dateStamp, rightX, pageHeight - 13f, footerPaint)

            doc.finishPage(page)

            val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val slug = title.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').take(36).ifBlank { "fieldhouse-brief" }
            val pdfFile = File(exportsDir, "$slug-${LocalDate.now()}.pdf")
            FileOutputStream(pdfFile).use { doc.writeTo(it) }
            doc.close()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share 1-Page PDF Handout"))
            true
        }.getOrDefault(false)
    }

    /**
     * Formats active 30-min lightning hold status for Widget & Quick Settings Tile.
     */
    fun formatActiveThunderHoldLine(lastThunderEpochMs: Long?): String? {
        val ts = lastThunderEpochMs ?: return null
        val remainingMs = 30L * 60_000L - (System.currentTimeMillis() - ts)
        if (remainingMs <= 0L) return null
        val minsLeft = (remainingMs + 59_999L) / 60_000L
        val allClear = LocalTime.now().plusSeconds(remainingMs / 1000L)
            .format(DateTimeFormatter.ofPattern("h:mm a"))
        return "⚡ Hold ${minsLeft}m · Clear $allClear"
    }
}
