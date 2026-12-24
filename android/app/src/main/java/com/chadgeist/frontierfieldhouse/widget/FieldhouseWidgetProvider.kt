package com.chadgeist.frontierfieldhouse.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.chadgeist.frontierfieldhouse.MainActivity
import com.chadgeist.frontierfieldhouse.R
import com.chadgeist.frontierfieldhouse.data.FieldhouseRepository
import com.chadgeist.frontierfieldhouse.model.FieldhouseDomainLogic
import com.chadgeist.frontierfieldhouse.util.FieldhouseActiveTimerNotifier
import com.chadgeist.frontierfieldhouse.util.FieldhouseV340Logic
import com.chadgeist.frontierfieldhouse.util.FieldhouseV390FlagshipLogic
import com.chadgeist.frontierfieldhouse.util.FieldhouseV400PlatformLogic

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

        fun refreshAllWidgets(context: Context) {
            runCatching {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, FieldhouseWidgetProvider::class.java))
                if (ids.isNotEmpty()) {
                    renderWidgets(context, mgr, ids)
                }
            }
        }

        private fun renderWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
        ) {
            val state = runCatching { FieldhouseRepository(context).loadState() }.getOrNull()

            var eyebrowText = "FRONTIER FIELDHOUSE v4.0 • COMMAND"
            var headlineText = "6-Unit Portfolio Pulse"
            var sublineText = "Next RT: Oley, PA · Troop 377 Ready"

            if (state != null) {
                val modeMeta = FieldhouseV400PlatformLogic.getMissionModeMeta(state.platformV400.missionMode)
                eyebrowText = "FIELDHOUSE v4.0 • ${modeMeta.badge}"

                val currentUnder25 = FieldhouseV400PlatformLogic.countUnitsUnder25Days(state)
                val priorityForecast = FieldhouseV390FlagshipLogic.computeUnitMomentumForecasts(state).firstOrNull()
                headlineText = if (priorityForecast != null && currentUnder25 < 6) {
                    "$currentUnder25/6 <25d · Focus: ${priorityForecast.unitName} (${priorityForecast.score100})"
                } else {
                    "6/6 Units Current (<25d)"
                }

                val activeHold = FieldhouseV340Logic.formatActiveThunderHoldLine(
                    state.fieldSafety.lastThunderEpochMs
                )
                val lifecycle = FieldhouseV400PlatformLogic.evaluateTroop377OutingLifecycle(state)

                sublineText = when {
                    activeHold != null -> activeHold
                    state.platformV400.missionMode == "oley-rt-night" ->
                        "Oley RT: ${state.roundtable.nextMeetingDate} (6:15 DC / 7:00 RT)"
                    state.platformV400.missionMode == "feb8-fundraiser-dock" -> {
                        val doz = state.fundraiserCalculator.originalGlazedDozens +
                            state.fundraiserCalculator.specialtyAssortedDozens
                        "Feb 8 Dock: $doz doz · ${state.fundraiserCalculator.givingBeanBags} bags"
                    }
                    else -> {
                        val upcoming = state.milestones
                            .filter { !state.frontierOnlyFilter || it.isFrontier }
                            .map { it to FieldhouseDomainLogic.daysUntil(it.date) }
                            .filter { it.second >= 0L }
                            .minByOrNull { it.second }
                        if (upcoming != null) {
                            val dayText = if (upcoming.second == 0L) "Today" else "In ${upcoming.second}d"
                            "$dayText: ${upcoming.first.title} · T377 ${lifecycle.readinessPct}%"
                        } else {
                            "RT ${state.roundtable.nextMeetingDate} (Oley) · T377 Pre-Flight ${lifecycle.readinessPct}%"
                        }
                    }
                }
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
