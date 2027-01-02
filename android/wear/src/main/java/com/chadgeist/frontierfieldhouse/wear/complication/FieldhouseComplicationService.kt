package com.chadgeist.frontierfieldhouse.wear.complication

import android.app.PendingIntent
import android.content.Intent
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.LongTextComplicationData
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.RangedValueComplicationData
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService
import com.chadgeist.frontierfieldhouse.wear.WearMainActivity
import com.chadgeist.frontierfieldhouse.wear.data.WearFieldhouseStore

class FieldhouseComplicationService : SuspendingComplicationDataSourceService() {

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? {
        val snap = WearFieldhouseStore.loadSnapshot(applicationContext)
        val nowMs = System.currentTimeMillis()
        val thunderRemSec = WearFieldhouseStore.computeThunderHoldRemainingSec(snap.lastThunderEpochMs, nowMs)
        val breakoutRemSec = (((snap.localBreakoutClockEndEpochMs ?: 0L) - nowMs) / 1000L).toInt().coerceAtLeast(0)
        val under25 = WearFieldhouseStore.countUnitsUnder25Days(snap.units)
        val urgentUnit = WearFieldhouseStore.findMostUrgentUnit(snap.units)
        val nextBell = WearFieldhouseStore.computeNextHmsrBell(snap.hmsrBells)
        val seasonBadge = snap.activeSeasonWristBadge.ifBlank { "❄️ Winter" }

        val tapIntent = PendingIntent.getActivity(
            applicationContext,
            420,
            Intent(applicationContext, WearMainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val shortText = when {
            thunderRemSec > 0 -> "⚡${(thunderRemSec + 59) / 60}m"
            breakoutRemSec > 0 -> "🔔${(breakoutRemSec + 59) / 60}m"
            urgentUnit != null && urgentUnit.daysSinceContact >= 25 -> "${urgentUnit.daysSinceContact}d"
            else -> "$under25/6"
        }
        val titleText = when {
            thunderRemSec > 0 -> "HOLD"
            breakoutRemSec > 0 -> "RT"
            urgentUnit != null && urgentUnit.daysSinceContact >= 25 ->
                urgentUnit.label.replace("Pack ", "P").replace("Troop ", "T").take(7)
            else -> "Units"
        }
        val longText = when {
            thunderRemSec > 0 -> "GTSS Thunder Hold ${(thunderRemSec + 59) / 60}m left"
            breakoutRemSec > 0 -> "Roundtable Breakout ${(breakoutRemSec + 59) / 60}m left"
            urgentUnit != null && urgentUnit.daysSinceContact >= 25 ->
                "Visit due: ${urgentUnit.label} (${urgentUnit.daysSinceContact}d) · ${nextBell.time24} ${nextBell.label}"
            else ->
                "$seasonBadge · $under25/6 units <25d · ${nextBell.time24} ${nextBell.label}"
        }

        val rangeVal = when {
            thunderRemSec > 0 -> (thunderRemSec / 60f).coerceIn(0f, 30f)
            breakoutRemSec > 0 -> (breakoutRemSec / 60f).coerceIn(0f, 25f)
            else -> under25.toFloat()
        }
        val rangeMax = when {
            thunderRemSec > 0 -> 30f
            breakoutRemSec > 0 -> 25f
            else -> 6f
        }

        return buildComplicationForType(
            type = request.complicationType,
            shortLabel = shortText,
            titleLabel = titleText,
            longLabel = longText,
            rangeValue = rangeVal,
            rangeMax = rangeMax,
            tapAction = tapIntent
        )
    }

    override fun getPreviewData(type: ComplicationType): ComplicationData? {
        return buildComplicationForType(
            type = type,
            shortLabel = "6/6",
            titleLabel = "Units",
            longLabel = "❄️ Winter · 6/6 units <25d · 08:00 Breakfast",
            rangeValue = 6f,
            rangeMax = 6f,
            tapAction = null
        )
    }

    private fun buildComplicationForType(
        type: ComplicationType,
        shortLabel: String,
        titleLabel: String,
        longLabel: String,
        rangeValue: Float,
        rangeMax: Float,
        tapAction: PendingIntent?
    ): ComplicationData? {
        val desc = PlainComplicationText.Builder(longLabel).build()
        return when (type) {
            ComplicationType.SHORT_TEXT -> ShortTextComplicationData.Builder(
                text = PlainComplicationText.Builder(shortLabel).build(),
                contentDescription = desc
            )
                .setTitle(PlainComplicationText.Builder(titleLabel).build())
                .setTapAction(tapAction)
                .build()

            ComplicationType.LONG_TEXT -> LongTextComplicationData.Builder(
                text = PlainComplicationText.Builder(longLabel).build(),
                contentDescription = desc
            )
                .setTitle(PlainComplicationText.Builder("Fieldhouse 9.0").build())
                .setTapAction(tapAction)
                .build()

            ComplicationType.RANGED_VALUE -> RangedValueComplicationData.Builder(
                value = rangeValue.coerceIn(0f, rangeMax),
                min = 0f,
                max = rangeMax,
                contentDescription = desc
            )
                .setText(PlainComplicationText.Builder(shortLabel).build())
                .setTitle(PlainComplicationText.Builder(titleLabel).build())
                .setTapAction(tapAction)
                .build()

            else -> null
        }
    }
}
