package com.chadgeist.frontierfieldhouse.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.widget.RemoteViews
import com.chadgeist.frontierfieldhouse.MainActivity
import com.chadgeist.frontierfieldhouse.R
import com.chadgeist.frontierfieldhouse.data.FieldhouseRepository
import com.chadgeist.frontierfieldhouse.model.FieldhouseDomainLogic
import com.chadgeist.frontierfieldhouse.model.FieldhouseState
import com.chadgeist.frontierfieldhouse.util.FieldhouseActiveTimerNotifier
import com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave10Logic
import com.chadgeist.frontierfieldhouse.util.FieldhouseSeason2Wave5Logic
import com.chadgeist.frontierfieldhouse.util.FieldhouseV340Logic
import com.chadgeist.frontierfieldhouse.util.FieldhouseV390FlagshipLogic
import com.chadgeist.frontierfieldhouse.util.FieldhouseV400PlatformLogic
import java.time.LocalDate

class FieldhouseWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        renderWidgets(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WIDGET_THUNDER_HOLD) {
            val nowMs = System.currentTimeMillis()
            runCatching {
                val repo = FieldhouseRepository(context)
                val cur = repo.loadState()
                repo.saveState(
                    cur.copy(
                        fieldSafety = cur.fieldSafety.copy(
                            lastThunderEpochMs = nowMs
                        )
                    )
                )
                FieldhouseActiveTimerNotifier.startThunderHoldNotification(context, nowMs)
            }
            refreshAllWidgets(context)
        }
    }

    companion object {
        const val ACTION_WIDGET_THUNDER_HOLD = "com.chadgeist.frontierfieldhouse.ACTION_WIDGET_THUNDER_HOLD"

        fun buildWidgetSummaryLines(
            state: FieldhouseState,
            today: LocalDate = LocalDate.now()
        ): Triple<String, String, String> {
            val seasonal = FieldhouseSeason2Wave10Logic.evaluateActiveSeasonalLens(state, today)
            val inbox = FieldhouseSeason2Wave5Logic.evaluateCrossRolePriorityInbox(state, today)
            val yoy = FieldhouseSeason2Wave10Logic.evaluateYearOverYearComparison(state, null, today)

            val eyebrow = "FIELDHOUSE 7.0 • ${seasonal.meta.widgetBadge}"

            val currentUnder25 = FieldhouseV400PlatformLogic.countUnitsUnder25Days(state)
            val priorityForecast = FieldhouseV390FlagshipLogic.computeUnitMomentumForecasts(state).firstOrNull()
            val inboxTag = if (inbox.urgentCount > 0) {
                " · ${inbox.urgentCount} Urgent"
            } else if (inbox.items.isNotEmpty()) {
                " · ${inbox.items.size} Inbox"
            } else ""

            val headline = if (priorityForecast != null && currentUnder25 < 6) {
                "$currentUnder25/6 <25d · ${priorityForecast.unitName}$inboxTag"
            } else {
                "6/6 Units Current (<25d)$inboxTag"
            }

            val activeHold = FieldhouseV340Logic.formatActiveThunderHoldLine(
                state.fieldSafety.lastThunderEpochMs
            )
            val lifecycle = FieldhouseV400PlatformLogic.evaluateTroop377OutingLifecycle(state)

            val subline = when {
                activeHold != null -> activeHold
                inbox.effectiveMissionMode == "oley-rt" ->
                    "Oley RT: ${state.roundtable.nextMeetingDate.ifBlank { "2nd Wed" }} (6:15 DC / 7:00 RT)"
                else -> {
                    val upcoming = state.milestones
                        .filter { !state.frontierOnlyFilter || it.isFrontier }
                        .map { it to FieldhouseDomainLogic.daysUntil(it.date, today) }
                        .filter { it.second >= 0L }
                        .minByOrNull { it.second }
                    val yoySuffix = if (yoy.hasArchive) " · ${yoy.compactYoYContactsBadge}" else ""
                    if (upcoming != null) {
                        val dayText = if (upcoming.second == 0L) "Today" else "In ${upcoming.second}d"
                        "$dayText: ${upcoming.first.title} · T377 ${lifecycle.readinessPct}%$yoySuffix"
                    } else {
                        "${seasonal.meta.wristBadge} · T377 ${lifecycle.readinessPct}%$yoySuffix"
                    }
                }
            }

            return Triple(eyebrow, headline, subline)
        }

        @Volatile
        private var lastSyncedShortcutSeasonId: String = ""

        fun syncDynamicSeasonalShortcuts(context: Context, state: FieldhouseState) {
            runCatching {
                val seasonal = FieldhouseSeason2Wave10Logic.evaluateActiveSeasonalLens(state)
                if (seasonal.effectiveSeasonId == lastSyncedShortcutSeasonId) return
                val sm = context.getSystemService(ShortcutManager::class.java) ?: return
                val action = when (seasonal.meta.recommendedTabKey) {
                    "roundtable" -> MainActivity.ACTION_OLEY_RT_CHECKIN
                    "troop377" -> MainActivity.ACTION_RULE_CHECKER
                    else -> MainActivity.ACTION_LOG_CONTACT
                }
                val seasonalShortcut = ShortcutInfo.Builder(context, "seasonal_focus_v7")
                    .setShortLabel(seasonal.meta.wristBadge)
                    .setLongLabel("${seasonal.meta.wristBadge} · ${seasonal.meta.shortLabel}")
                    .setIcon(Icon.createWithResource(context, R.drawable.ic_launcher_foreground))
                    .setIntent(
                        Intent(context, MainActivity::class.java).apply {
                            this.action = action
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        }
                    )
                    .build()
                sm.dynamicShortcuts = listOf(seasonalShortcut)
                lastSyncedShortcutSeasonId = seasonal.effectiveSeasonId
            }
        }

        fun refreshAllWidgets(context: Context, preloadedState: FieldhouseState? = null) {
            runCatching {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, FieldhouseWidgetProvider::class.java))
                val state = preloadedState ?: if (ids.isNotEmpty() || lastSyncedShortcutSeasonId.isEmpty()) {
                    runCatching { FieldhouseRepository(context).loadState() }.getOrNull()
                } else null
                if (state != null) {
                    syncDynamicSeasonalShortcuts(context, state)
                }
                if (ids.isNotEmpty()) {
                    renderWidgets(context, mgr, ids, state)
                }
            }
        }

        private fun renderWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
            preloadedState: FieldhouseState? = null
        ) {
            val state = preloadedState ?: runCatching { FieldhouseRepository(context).loadState() }.getOrNull()

            var eyebrowText = "FIELDHOUSE 7.0 • SEASONAL COMMAND"
            var headlineText = "6-Unit Portfolio Pulse"
            var sublineText = "Next RT: Oley, PA · Troop 377F Ready"

            if (state != null) {
                syncDynamicSeasonalShortcuts(context, state)
                val (eb, hl, sl) = buildWidgetSummaryLines(state)
                eyebrowText = eb
                headlineText = hl
                sublineText = sl
            }

            val openAppPi = PendingIntent.getActivity(
                context,
                7100,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val logVisitPi = PendingIntent.getActivity(
                context,
                7101,
                Intent(context, MainActivity::class.java).apply {
                    action = MainActivity.ACTION_LOG_CONTACT
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val voiceDebriefPi = PendingIntent.getActivity(
                context,
                7102,
                Intent(context, MainActivity::class.java).apply {
                    action = MainActivity.ACTION_VOICE_DEBRIEF
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val thunderBroadcastPi = PendingIntent.getBroadcast(
                context,
                7103,
                Intent(context, FieldhouseWidgetProvider::class.java).apply {
                    action = ACTION_WIDGET_THUNDER_HOLD
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val redLanternPi = PendingIntent.getActivity(
                context,
                7104,
                Intent(context, MainActivity::class.java).apply {
                    action = MainActivity.ACTION_RED_LANTERN
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            appWidgetIds.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_fieldhouse)
                views.setTextViewText(R.id.widget_eyebrow, eyebrowText)
                views.setTextViewText(R.id.widget_headline, headlineText)
                views.setTextViewText(R.id.widget_subline, sublineText)
                views.setOnClickPendingIntent(R.id.widget_root, openAppPi)
                views.setOnClickPendingIntent(R.id.widget_btn_log, logVisitPi)
                views.setOnClickPendingIntent(R.id.widget_btn_voice, voiceDebriefPi)
                views.setOnClickPendingIntent(R.id.widget_btn_thunder, thunderBroadcastPi)
                views.setOnClickPendingIntent(R.id.widget_btn_rules, redLanternPi)
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
