package com.chadgeist.frontierfieldhouse.wear.tile

import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.DimensionBuilders.dp
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.DimensionBuilders.sp
import androidx.wear.protolayout.DimensionBuilders.wrap
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.LayoutElementBuilders.Box
import androidx.wear.protolayout.LayoutElementBuilders.Column
import androidx.wear.protolayout.LayoutElementBuilders.FontStyle
import androidx.wear.protolayout.LayoutElementBuilders.LayoutElement
import androidx.wear.protolayout.LayoutElementBuilders.Row
import androidx.wear.protolayout.LayoutElementBuilders.Spacer
import androidx.wear.protolayout.LayoutElementBuilders.Text
import androidx.wear.protolayout.ModifiersBuilders.Background
import androidx.wear.protolayout.ModifiersBuilders.Clickable
import androidx.wear.protolayout.ModifiersBuilders.Corner
import androidx.wear.protolayout.ModifiersBuilders.Modifiers
import androidx.wear.protolayout.ModifiersBuilders.Padding
import androidx.wear.protolayout.ResourceBuilders.Resources
import androidx.wear.protolayout.TimelineBuilders.Timeline
import androidx.wear.tiles.RequestBuilders.ResourcesRequest
import androidx.wear.tiles.RequestBuilders.TileRequest
import androidx.wear.tiles.TileBuilders.Tile
import androidx.wear.tiles.TileService
import com.chadgeist.frontierfieldhouse.wear.WearMainActivity
import com.chadgeist.frontierfieldhouse.wear.data.WearFieldhouseStore
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

class FieldhouseWearTileService : TileService() {

    companion object {
        private const val RESOURCES_VERSION = "v900"
    }

    override fun onTileResourcesRequest(requestParams: ResourcesRequest): ListenableFuture<Resources> {
        return Futures.immediateFuture(
            Resources.Builder()
                .setVersion(RESOURCES_VERSION)
                .build()
        )
    }

    override fun onTileRequest(requestParams: TileRequest): ListenableFuture<Tile> {
        val snap = WearFieldhouseStore.loadSnapshot(applicationContext)
        val nowMs = System.currentTimeMillis()
        val thunderRemSec = WearFieldhouseStore.computeThunderHoldRemainingSec(snap.lastThunderEpochMs, nowMs)
        val warmRemSec = WearFieldhouseStore.computeWarmingRemainingSec(
            snap.klondikeRotationStartedEpochMs,
            snap.klondikeWarmupMinutes,
            nowMs
        )
        val breakoutRemSec = (((snap.localBreakoutClockEndEpochMs ?: 0L) - nowMs) / 1000L).toInt().coerceAtLeast(0)
        val under25 = WearFieldhouseStore.countUnitsUnder25Days(snap.units)
        val urgentUnit = WearFieldhouseStore.findMostUrgentUnit(snap.units)
        val nextBell = WearFieldhouseStore.computeNextHmsrBell(snap.hmsrBells)
        val seasonBadge = snap.activeSeasonWristBadge.ifBlank { "❄️ Winter" }

        val activeTimerLine = when {
            thunderRemSec > 0 -> "⚡ Thunder Hold ${(thunderRemSec + 59) / 60}m left"
            breakoutRemSec > 0 -> "🔔 RT Breakout ${(breakoutRemSec + 59) / 60}m left"
            warmRemSec > 0 -> "🔥 Warming ${(warmRemSec + 59) / 60}m left"
            else -> null
        }

        val urgentOrHealthLine = when {
            activeTimerLine != null -> activeTimerLine
            urgentUnit != null && urgentUnit.daysSinceContact >= 25 ->
                "Visit due: ${urgentUnit.label} (${urgentUnit.daysSinceContact}d)"
            urgentUnit != null && urgentUnit.daysSinceContact < 0 ->
                "First visit: ${urgentUnit.label} ($under25/6 <25d)"
            else ->
                "All 6 units <25d ✓ · T377 ${snap.troop377ReadinessPct}%"
        }

        val statusColor = when {
            activeTimerLine != null -> 0xFFFBBF24.toInt()
            urgentUnit != null && (urgentUnit.daysSinceContact >= 25 || urgentUnit.daysSinceContact < 0) -> 0xFFF59E0B.toInt()
            else -> 0xFF52C48C.toInt()
        }

        val milestoneLine = snap.topPriorityHeadline.trim()
            .takeIf { it.isNotEmpty() }
            ?: "Bell ${nextBell.time24} · ${nextBell.label}"

        val openAppClickable = buildLaunchClickable("open_home", "")
        val unitsClickable = buildLaunchClickable("tile_units", "units")
        val timersClickable = buildLaunchClickable("tile_timers", "timers")

        val root: LayoutElement = Box.Builder()
            .setWidth(expand())
            .setHeight(expand())
            .setModifiers(
                Modifiers.Builder()
                    .setBackground(
                        Background.Builder()
                            .setColor(argb(0xFF0A120E.toInt()))
                            .build()
                    )
                    .setPadding(
                        Padding.Builder()
                            .setAll(dp(14f))
                            .build()
                    )
                    .setClickable(openAppClickable)
                    .build()
            )
            .addContent(
                Column.Builder()
                    .setWidth(expand())
                    .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
                    .addContent(
                        Text.Builder()
                            .setText("Fieldhouse 9.0 · $seasonBadge")
                            .setMaxLines(1)
                            .setFontStyle(
                                FontStyle.Builder()
                                    .setSize(sp(10f))
                                    .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                                    .setColor(argb(0xFFF59E0B.toInt()))
                                    .build()
                            )
                            .build()
                    )
                    .addContent(Spacer.Builder().setHeight(dp(4f)).build())
                    .addContent(
                        Text.Builder()
                            .setText(urgentOrHealthLine)
                            .setMaxLines(1)
                            .setFontStyle(
                                FontStyle.Builder()
                                    .setSize(sp(12.5f))
                                    .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                                    .setColor(argb(statusColor))
                                    .build()
                            )
                            .build()
                    )
                    .addContent(Spacer.Builder().setHeight(dp(3f)).build())
                    .addContent(
                        Text.Builder()
                            .setText(milestoneLine)
                            .setMaxLines(1)
                            .setFontStyle(
                                FontStyle.Builder()
                                    .setSize(sp(11f))
                                    .setColor(argb(0xFFB8C9BE.toInt()))
                                    .build()
                            )
                            .build()
                    )
                    .addContent(Spacer.Builder().setHeight(dp(10f)).build())
                    .addContent(
                        Row.Builder()
                            .setWidth(wrap())
                            .addContent(
                                buildPillButton(
                                    label = "+ Visit",
                                    bgArgb = 0xFF52C48C.toInt(),
                                    textArgb = 0xFF0A120E.toInt(),
                                    clickable = unitsClickable
                                )
                            )
                            .addContent(Spacer.Builder().setWidth(dp(8f)).build())
                            .addContent(
                                buildPillButton(
                                    label = "⏱ Timers",
                                    bgArgb = 0xFF16241D.toInt(),
                                    textArgb = 0xFFF4F7F4.toInt(),
                                    clickable = timersClickable
                                )
                            )
                            .build()
                    )
                    .build()
            )
            .build()

        val tile = Tile.Builder()
            .setResourcesVersion(RESOURCES_VERSION)
            .setFreshnessIntervalMillis(60_000L)
            .setTileTimeline(Timeline.fromLayoutElement(root))
            .build()

        return Futures.immediateFuture(tile)
    }

    private fun buildLaunchClickable(id: String, routeExtra: String): Clickable {
        val activityBuilder = ActionBuilders.AndroidActivity.Builder()
            .setPackageName(packageName)
            .setClassName(WearMainActivity::class.java.name)
        if (routeExtra.isNotEmpty()) {
            activityBuilder.addKeyToExtraMapping(
                WearMainActivity.EXTRA_TILE_ROUTE,
                ActionBuilders.stringExtra(routeExtra)
            )
        }
        return Clickable.Builder()
            .setId(id)
            .setOnClick(
                ActionBuilders.LaunchAction.Builder()
                    .setAndroidActivity(activityBuilder.build())
                    .build()
            )
            .build()
    }

    private fun buildPillButton(
        label: String,
        bgArgb: Int,
        textArgb: Int,
        clickable: Clickable
    ): LayoutElement {
        return Box.Builder()
            .setModifiers(
                Modifiers.Builder()
                    .setClickable(clickable)
                    .setBackground(
                        Background.Builder()
                            .setColor(argb(bgArgb))
                            .setCorner(Corner.Builder().setRadius(dp(18f)).build())
                            .build()
                    )
                    .setPadding(
                        Padding.Builder()
                            .setStart(dp(12f))
                            .setEnd(dp(12f))
                            .setTop(dp(8f))
                            .setBottom(dp(8f))
                            .build()
                    )
                    .build()
            )
            .addContent(
                Text.Builder()
                    .setText(label)
                    .setFontStyle(
                        FontStyle.Builder()
                            .setSize(sp(12f))
                            .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                            .setColor(argb(textArgb))
                            .build()
                    )
                    .build()
            )
            .build()
    }
}
