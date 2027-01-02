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
        val thunderRemSec = WearFieldhouseStore.computeThunderHoldRemainingSec(snap.lastThunderEpochMs)
        val under25 = WearFieldhouseStore.countUnitsUnder25Days(snap.units)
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

        val shortText = if (thunderRemSec > 0) {
            "⚡${(thunderRemSec + 59) / 60}m"
        } else {
            "$under25/6"
        }
        val titleText = if (thunderRemSec > 0) "HOLD" else seasonBadge.take(9)
        val longText = if (thunderRemSec > 0) {
            "GTSS Thunder Hold ${(thunderRemSec + 59) / 60}m left"
        } else {
            "$seasonBadge · Units $under25/6 · ${snap.yoyContactsBadge.ifBlank { "${nextBell.time24} ${nextBell.label}" }}"
        }

        return buildComplicationForType(
            type = request.complicationType,
            shortLabel = shortText,
            titleLabel = titleText,
            longLabel = longText,
            rangeValue = if (thunderRemSec > 0) (thunderRemSec / 60f).coerceIn(0f, 30f) else under25.toFloat(),
            rangeMax = if (thunderRemSec > 0) 30f else 6f,
            tapAction = tapIntent
        )
    }

    override fun getPreviewData(type: ComplicationType): ComplicationData? {
        return buildComplicationForType(
            type = type,
            shortLabel = "6/6",
            titleLabel = "❄️ Winter",
            longLabel = "❄️ Winter · Units 6/6 · YoY +4 Visits",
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
                .setTitle(PlainComplicationText.Builder("Fieldhouse 7.0").build())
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
