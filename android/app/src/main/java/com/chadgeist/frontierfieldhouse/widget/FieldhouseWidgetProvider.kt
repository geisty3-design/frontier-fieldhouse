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

class FieldhouseWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        renderWidgets(context, appWidgetManager, appWidgetIds)
    }

    companion object {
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
            var needsVisit = 0
            var nextMilestoneLine = "Frontier District & Troop 377 Ready"

            if (state != null) {
                state.units.forEach { u ->
                    val latest = state.contacts
                        .filter { it.unitId == u.id }
                        .maxByOrNull { it.contactDate }
                        ?.contactDate
                    val days = FieldhouseDomainLogic.daysSinceContact(latest)
                    if (days != null && days < 25L) currentUnder25++ else needsVisit++
                }

                val upcoming = state.milestones
                    .filter { !state.frontierOnlyFilter || it.isFrontier }
                    .map { it to FieldhouseDomainLogic.daysUntil(it.date) }
                    .filter { it.second >= 0L }
                    .minByOrNull { it.second }

                if (upcoming != null) {
                    val dayText = if (upcoming.second == 0L) "Today" else "In ${upcoming.second}d"
                    nextMilestoneLine = "$dayText: ${upcoming.first.title}"
                }
            }

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPi = PendingIntent.getActivity(
                context,
                7100,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val logVisitIntent = Intent(context, MainActivity::class.java).apply {
                action = MainActivity.ACTION_LOG_CONTACT
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val logVisitPi = PendingIntent.getActivity(
                context,
                7101,
                logVisitIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val ruleCheckerIntent = Intent(context, MainActivity::class.java).apply {
                action = MainActivity.ACTION_RULE_CHECKER
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val ruleCheckerPi = PendingIntent.getActivity(
                context,
                7102,
                ruleCheckerIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            appWidgetIds.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_fieldhouse)
                views.setTextViewText(
                    R.id.widget_headline,
                    "$currentUnder25/6 Units Current · $needsVisit Need Visit"
                )
                views.setTextViewText(R.id.widget_subline, nextMilestoneLine)
                views.setOnClickPendingIntent(R.id.widget_root, openAppPi)
                views.setOnClickPendingIntent(R.id.widget_btn_log, logVisitPi)
                views.setOnClickPendingIntent(R.id.widget_btn_rules, ruleCheckerPi)
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
