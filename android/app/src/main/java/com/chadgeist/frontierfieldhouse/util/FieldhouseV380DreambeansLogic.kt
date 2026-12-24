package com.chadgeist.frontierfieldhouse.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.chadgeist.frontierfieldhouse.R
import com.chadgeist.frontierfieldhouse.model.*
import java.time.Instant
import java.time.LocalDate
import kotlin.math.abs

data class MorningScoutingBeanKt(
    val id: String,
    val beanNumber: Int,
    val tag: String,
    val title: String,
    val story: String,
    val photoResId: Int,
    val ctaLabel: String,
    val targetTab: FieldhouseTab,
    val targetUnitId: String? = null
)

object FieldhouseV380DreambeansLogic {

    const val DREAMBEANS_PACKAGE = "com.google.android.apps.labs.lotus"
    const val DREAMBEANS_WEB_URL = "https://labs.google/dreambeans"
    const val DREAMBEANS_PLAY_URL =
        "https://play.google.com/store/apps/details?id=com.google.android.apps.labs.lotus"

    fun isDreambeansInstalled(context: Context): Boolean {
        return runCatching {
            context.packageManager.getLaunchIntentForPackage(DREAMBEANS_PACKAGE) != null
        }.getOrDefault(false)
    }

    fun openGoogleDreambeansAppOrWeb(context: Context): Boolean {
        val launchIntent = runCatching {
            context.packageManager.getLaunchIntentForPackage(DREAMBEANS_PACKAGE)
        }.getOrNull()
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            return true
        }
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(DREAMBEANS_WEB_URL)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
        return false
    }

    fun brewMorningScoutingBeans(
        state: FieldhouseState,
        todayIso: String = LocalDate.now().toString()
    ): List<MorningScoutingBeanKt> {
        val today = runCatching { LocalDate.parse(todayIso) }.getOrElse { LocalDate.now() }
        val dayHash = abs(todayIso.hashCode()) + abs(state.dreambeansBridge.brewShuffleSeed * 17)

        // BEAN 1: Unit Coaching & Relationship Bean
        val unitsByAge = state.units.map { u ->
            val latest = state.contacts
                .filter { it.unitId == u.id }
                .maxByOrNull { it.contactDate }
            val age = FieldhouseDomainLogic.daysSinceContact(latest?.contactDate, today) ?: 999L
            Triple(u, latest?.contactDate, age)
        }.sortedByDescending { it.third }

        val pickIdx = if (unitsByAge.isNotEmpty()) dayHash % minOf(2, unitsByAge.size) else 0
        val chosen = unitsByAge.getOrNull(pickIdx)
        val focusUnit = chosen?.first ?: state.units.firstOrNull()
        val focusAge = chosen?.third ?: 999L
        val leadNames = focusUnit?.leaders
            ?.map { it.name.trim() }
            ?.filter { it.isNotBlank() }
            ?.take(2)
            ?.joinToString(" & ")
            .orEmpty()

        val bean1 = MorningScoutingBeanKt(
            id = "bean-unit-coaching",
            beanNumber = 1,
            tag = "Bean 01 · Unit Coaching",
            title = if (focusUnit != null) "${focusUnit.name} Check-In & 2027 Cutover" else "6-Unit Portfolio Check",
            story = if (focusUnit != null) {
                val ageTxt = if (focusAge >= 900L) "Ready for your first logged ${focusUnit.name} touchpoint" else "$focusAge days since last logged ${focusUnit.name} contact"
                val leadTxt = if (leadNames.isNotBlank()) " ($leadNames)" else ""
                "$ageTxt$leadTxt. Friendly year-end ask: confirm everyone attending January outings cleared the Dec 31 registration grace sunset."
            } else {
                "Review your 6 Frontier units ahead of the January 1, 2027 registration and GTSS cutover."
            },
            photoResId = R.drawable.photo_frontier_ridge,
            ctaLabel = if (focusUnit != null) "Open ${focusUnit.name}" else "Open My 6 Units",
            targetTab = FieldhouseTab.UNITS,
            targetUnitId = focusUnit?.id
        )

        // BEAN 2: Frontier District Roundtable & Winter Klondike Bean
        val cold = FieldhouseV370Logic.evaluateColdExposureProtocol(
            state.fieldOpsV370.klondikeTempF,
            state.fieldOpsV370.klondikeWindMph
        )
        val rtVenue = state.roundtable.location.ifBlank {
            "Christ Lutheran Church, 325 Covered Bridge Rd, Oley, PA 19547"
        }
        val bean2 = MorningScoutingBeanKt(
            id = "bean-frontier-district",
            beanNumber = 2,
            tag = "Bean 02 · Frontier District",
            title = "Oley Roundtable & ${cold.windChillF}°F Klondike Prep",
            story = "Next 2nd Wednesday (${state.roundtable.nextMeetingDate}) meets at $rtVenue (6:15 PM Commissioners / 7:00 PM RT). HMSR Klondike wind-chill sits at ${cold.windChillF}°F (${cold.recommendedRotationMinutes}m warming cycle).",
            photoResId = R.drawable.photo_klondike_sled,
            ctaLabel = "Open Frontier RT",
            targetTab = FieldhouseTab.ROUNDTABLE
        )

        // BEAN 3: Troop 377 & 2027 Pocket Policy Spark Bean
        val chosenPolicy = if (state.policies.isNotEmpty()) {
            state.policies[dayHash % state.policies.size]
        } else null
        val activeCamp = state.troopCampaigns.firstOrNull { it.status == "Active" }
            ?: state.troopCampaigns.firstOrNull()

        val bean3 = MorningScoutingBeanKt(
            id = "bean-troop377-policy",
            beanNumber = 3,
            tag = "Bean 03 · Troop 377 & 2027 Rule",
            title = chosenPolicy?.title ?: (activeCamp?.title ?: "Feb 8 Delivery & Winter Prep"),
            story = if (chosenPolicy != null) {
                "${chosenPolicy.summary} Pair this 60-second safety check with Troop 377's ${activeCamp?.keyDateLabel ?: "upcoming winter campout"}."
            } else {
                "Review Feb 8 Krispy Kreme & Giving Bean table shifts and OKPIK cold-weather gear readiness."
            },
            photoResId = R.drawable.photo_camp_coffee,
            ctaLabel = "Open Troop 377",
            targetTab = FieldhouseTab.TROOP_377
        )

        return listOf(bean1, bean2, bean3)
    }

    fun buildOutboundDreambeansSignalDigest(
        state: FieldhouseState,
        todayIso: String = LocalDate.now().toString()
    ): Pair<String, String> {
        val beans = brewMorningScoutingBeans(state, todayIso)
        val upcoming = state.milestones
            .filter { it.isFrontier && it.date >= todayIso }
            .take(4)
            .map { "• ${it.date}: ${it.title}${if (it.location.isNotBlank()) " (${it.location})" else ""}" }
        val activeCamp = state.troopCampaigns.firstOrNull { it.status == "Active" }

        val subject = "[Dreambeans Scouting Signal] Frontier District & Troop 377 Priorities ($todayIso)"
        val body = buildString {
            appendLine("Personal Scouting Planning Signal for ${state.profileOverride.name} (${state.profileOverride.district}, ${state.profileOverride.council})")
            appendLine("Privacy Guardrail: Adult leadership & aggregate logistics only — zero youth personal data.")
            appendLine()
            appendLine("1. CURRENT MORNING FOCUS BEANS:")
            beans.forEach { b -> appendLine("• ${b.title}: ${b.story}") }
            appendLine()
            appendLine("2. UPCOMING FRONTIER DISTRICT & TROOP 377 DATES:")
            if (upcoming.isNotEmpty()) {
                upcoming.forEach { appendLine(it) }
            } else {
                appendLine("• ${state.roundtable.nextMeetingDate}: Frontier Commissioners (6:15 PM) & Roundtable (7:00 PM) at ${state.roundtable.location}")
                appendLine("• 2027-01-12: Frontier Activities Committee at Grand Central Taproom, Fleetwood, PA")
                appendLine("• 2027-01-16: 2027 HMSR Scouts BSA Klondike Derby at Hawk Mountain Scout Reservation")
                appendLine("• 2027-02-08: ${activeCamp?.title ?: "Troop 377 Krispy Kreme & Giving Bean Delivery Day"}")
            }
            appendLine()
            appendLine("3. IDEAS TO SURFACE IN TOMORROW'S DREAMBEANS STORIES:")
            appendLine("• Pennsylvania winter trail weather, OKPIK cold-weather layering, and warming-tent logistics near Oley & Schuylkill Haven, PA")
            appendLine("• Volunteer appreciation, collaborative unit coaching questions, and 3-minute campfire Scoutmaster Minute analogies")
            append("• Smooth community coffee & donut pickup table workflows for Sunday morning volunteer crews")
        }
        return subject to body
    }

    fun buildDreambeansTuningPrompt(): String =
        "Tune my future Dreambeans stories toward my volunteer Scouting leadership roles in Berks & Schuylkill County, PA: " +
            "1) Winter outdoor trail safety, NWS wind-chill prep, and Hawk Mountain / Blue Mountain campcraft. " +
            "2) Collaborative volunteer coaching ideas for supporting 6 local Scouting units and monthly Oley Roundtable workshops. " +
            "3) Practical event logistics for our Feb 8 Krispy Kreme & Giving Bean coffee fundraiser and memorable 3-minute campfire stories. " +
            "(Keep stories focused on adult leadership, outdoor skills, and event ideas — never youth personal info.)"

    fun createCapturedBeanFromShare(
        rawTitle: String,
        rawText: String,
        sourceLabel: String = "Google Dreambeans Share",
        nowIso: String = Instant.now().toString()
    ): CapturedBeanItemKt? {
        val body = rawText.trim().ifBlank { rawTitle.trim() }.take(1800)
        if (body.isBlank()) return null
        val title = rawTitle.trim()
            .ifBlank { body.lineSequence().firstOrNull()?.trim().orEmpty() }
            .ifBlank { "Captured Dreambeans Spark" }
            .take(96)
        return CapturedBeanItemKt(
            id = "bean-${System.currentTimeMillis()}-${abs(body.hashCode() % 9999)}",
            title = title,
            body = body,
            sourceLabel = sourceLabel,
            routedTo = "inbox",
            createdAt = nowIso
        )
    }

    fun extractSharedBeanFromIntent(intent: Intent?): CapturedBeanItemKt? {
        if (intent == null || intent.action != Intent.ACTION_SEND) return null
        if (intent.type?.startsWith("text/") != true) return null
        val sharedSubject = intent.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty()
        val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        return createCapturedBeanFromShare(
            rawTitle = sharedSubject,
            rawText = sharedText,
            sourceLabel = "Shared via Pixel Share Sheet"
        )
    }
}
