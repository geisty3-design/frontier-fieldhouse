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
import com.chadgeist.frontierfieldhouse.util.FieldhouseV340Logic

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
            runCatching {
                val repo = FieldhouseRepository(context)
                val cur = repo.loadState()
                repo.saveState(
                    cur.copy(
                        fieldSafety = cur.fieldSafety.copy(
                            lastThunderEpochMs = System.currentTimeMillis()
                        )
                    )
                )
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

            var currentUnder25 = 0
            var nextDueUnitName: String? = null
            var maxDays = -1L
            var sublineText = "Frontier District & Troop 377 Ready"

            if (state != null) {
                state.units.forEach { u ->
                    val latest = state.contacts
                        .filter { it.unitId == u.id }
                        .maxByOrNull { it.contactDate }
                        ?.contactDate
                    val days = FieldhouseDomainLogic.daysSinceContact(latest)
                    if (days != null && days < 25L) {
                        currentUnder25++
                    } else {
                        val effectiveDays = days ?: 999L
                        if (effectiveDays > maxDays) {
                            maxDays = effectiveDays
                            nextDueUnitName = u.name
                        }
                    }
                }

                val activeHold = FieldhouseV340Logic.formatActiveThunderHoldLine(
                    state.fieldSafety.lastThunderEpochMs
                )
                if (activeHold != null) {
                    sublineText = activeHold
                } else {
                    val upcoming = state.milestones
                        .filter { !state.frontierOnlyFilter || it.isFrontier }
                        .map { it to FieldhouseDomainLogic.daysUntil(it.date) }
                        .filter { it.second >= 0L }
                        .minByOrNull { it.second }

                    if (upcoming != null) {
                        val dayText = if (upcoming.second == 0L) "Today" else "In ${upcoming.second}d"
                        sublineText = "$dayText: ${upcoming.first.title}"
                    }
                }
            }

            val headlineText = if (nextDueUnitName != null) {
                "$currentUnder25/6 Current · Next: $nextDueUnitName"
            } else {
                "6/6 Units Current (<25d)"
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
                views.setTextViewText(R.id.widget_headline, headlineText)
                views.setTextViewText(R.id.widget_subline, sublineText)
                views.setOnClickPendingIntent(R.id.widget_root, openAppPi)
                views.setOnClickPendingIntent(R.id.widget_btn_log, logVisitPi)
                views.setOnClickPendingIntent(R.id.widget_btn_thunder, thunderBroadcastPi)
                views.setOnClickPendingIntent(R.id.widget_btn_rules, redLanternPi)
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
