package com.chadgeist.frontierfieldhouse.util

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.chadgeist.frontierfieldhouse.model.DistrictActivityCard
import com.chadgeist.frontierfieldhouse.model.DistrictMilestone
import com.chadgeist.frontierfieldhouse.model.FieldhouseState
import com.chadgeist.frontierfieldhouse.model.FrontierUnit
import com.chadgeist.frontierfieldhouse.model.TroopEventCampaign
import com.chadgeist.frontierfieldhouse.model.UnitContactEntry
import com.chadgeist.frontierfieldhouse.model.UnitLeader
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class SyncedAndroidCalendarCandidate(
    val id: String,
    val title: String,
    val dateIso: String,
    val timeLabel: String,
    val location: String,
    val matchedUnitId: String?,
    val category: String,
    val isFrontier: Boolean,
    val looksScouting: Boolean,
    val suggestedTarget: String // "milestone" | "unit-meeting" | "district-activity" | "troop377-event"
)

data class SyncedAndroidGmailCandidate(
    val id: String,
    val subject: String,
    val senderName: String,
    val senderEmail: String,
    val inferredRole: String,
    val dateIso: String,
    val snippet: String,
    val matchedUnitId: String?,
    val suggestedTarget: String // "unit-contact" | "unit-leader" | "milestone" | "district-activity" | "troop377-event"
)

object FieldhouseGmailCalendarSync {

    private val SCOUTING_KEYWORDS_REGEX = Regex(
        "\\b(pack|troop|scout|scouting|frontier|roundtable|klondike|hmsr|hawk\\s*mountain|camporee|pinewood|blue\\s*&\\s*gold|crossover|commissioner|oley|307|333|358|585|377|ypt|safeguarding|patrol|plc|court\\s*of\\s*honor)\\b",
        RegexOption.IGNORE_CASE
    )

    fun hasReadCalendarPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun detectMatchedPortfolioUnitId(text: String): String? {
        val lower = text.lowercase()
        return when {
            Regex("\\bpack\\s*307|\\b307f?\\b").containsMatchIn(lower) -> "pack-307"
            Regex("\\bpack\\s*333|\\b333f?\\b").containsMatchIn(lower) -> "pack-333"
            Regex("\\btroop\\s*358").containsMatchIn(lower) -> "troop-358"
            Regex("\\bpack\\s*358|\\b358b?\\b").containsMatchIn(lower) -> "pack-358"
            Regex("\\btroop\\s*585").containsMatchIn(lower) -> "troop-585"
            Regex("\\bpack\\s*585|\\b585f?\\b").containsMatchIn(lower) -> "pack-585"
            else -> null
        }
    }

    fun inferAdultLeaderRole(text: String, unitId: String?): String {
        val lower = text.lowercase()
        return when {
            Regex("\\bcubmaster|\\bcm\\b").containsMatchIn(lower) -> "Cubmaster"
            Regex("\\bscoutmaster|\\bsm\\b").containsMatchIn(lower) -> "Scoutmaster"
            Regex("\\bcommittee\\s*chair|\\bcc\\b").containsMatchIn(lower) -> "Committee Chair"
            Regex("\\bchartered\\s*org|\\bcor\\b").containsMatchIn(lower) -> "Chartered Org Rep (COR)"
            Regex("\\bden\\s*leader|\\baol\\b").containsMatchIn(lower) -> "Den Leader"
            Regex("\\basm\\b|\\bassistant\\s*scoutmaster").containsMatchIn(lower) -> "Assistant Scoutmaster"
            Regex("\\btreasurer").containsMatchIn(lower) -> "Treasurer"
            unitId?.startsWith("troop-") == true -> "Troop Key Leader"
            else -> "Pack Key Leader"
        }
    }

    fun classifyMilestoneCategory(text: String): Pair<String, Boolean> {
        val lower = text.lowercase()
        return when {
            Regex("\\btroop\\s*377|\\b377f?\\b|\\bkrispy|\\bgiving\\s*bean").containsMatchIn(lower) ->
                "Troop 377" to true
            Regex("\\broundtable|\\bfrontier|\\bklondike|\\boley|\\bcamporee|\\bfirst\\s*aid\\s*meet").containsMatchIn(lower) ->
                "Roundtable" to true
            Regex("\\brenewal|\\brecharter|\\bypt|\\bsafeguarding|\\bgtss").containsMatchIn(lower) ->
                "Policy" to true
            detectMatchedPortfolioUnitId(lower) != null || lower.contains("commissioner") ->
                "Commissioner" to true
            else ->
                "Roundtable" to (!lower.contains("council") || lower.contains("frontier"))
        }
    }

    /**
     * Strictly READ-ONLY query against Pixel's synced Google Calendar instances.
     * Never accesses CalendarContract.Attendees (zero youth PII) and never writes to Calendar.
     */
    fun queryPixelGoogleCalendarEvents(
        context: Context,
        daysBack: Long = 7L,
        daysForward: Long = 180L
    ): List<SyncedAndroidCalendarCandidate> {
        if (!hasReadCalendarPermission(context)) return emptyList()

        val nowMs = System.currentTimeMillis()
        val startMs = nowMs - daysBack * 86_400_000L
        val endMs = nowMs + daysForward * 86_400_000L

        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.EVENT_LOCATION
        )

        val out = mutableListOf<SyncedAndroidCalendarCandidate>()
        val seenKeys = mutableSetOf<String>()
        val zone = ZoneId.systemDefault()
        val timeFmt = DateTimeFormatter.ofPattern("EEE h:mm a")

        try {
            CalendarContract.Instances.query(
                context.contentResolver,
                projection,
                startMs,
                endMs
            )?.use { cursor ->
                while (cursor.moveToNext() && out.size < 120) {
                    val eventId = cursor.getLong(0)
                    val title = (cursor.getString(1) ?: "").trim()
                    if (title.isEmpty()) continue
                    val beginMs = cursor.getLong(2)
                    val allDay = cursor.getInt(3) == 1
                    val location = (cursor.getString(4) ?: "").trim()

                    val zdt = Instant.ofEpochMilli(beginMs).atZone(if (allDay) ZoneId.of("UTC") else zone)
                    val dateIso = zdt.toLocalDate().toString()
                    val dedupeKey = "${title.lowercase()}|$dateIso"
                    if (!seenKeys.add(dedupeKey)) continue

                    val timeLabel = if (allDay) "All Day" else zdt.format(timeFmt)
                    val combined = "$title $location"
                    val looksScouting = SCOUTING_KEYWORDS_REGEX.containsMatchIn(combined)
                    val matchedUnitId = detectMatchedPortfolioUnitId(combined)
                    val (cat, isFrontier) = classifyMilestoneCategory(combined)

                    val suggestedTarget = when {
                        Regex("\\btroop\\s*377|\\b377f?\\b", RegexOption.IGNORE_CASE).containsMatchIn(combined) ->
                            "troop377-event"
                        Regex("\\bfrontier|\\bklondike|\\bcamporee|\\bfirst\\s*aid", RegexOption.IGNORE_CASE).containsMatchIn(combined) ->
                            "district-activity"
                        matchedUnitId != null && combined.contains("meeting", ignoreCase = true) ->
                            "unit-meeting"
                        else -> "milestone"
                    }

                    out += SyncedAndroidCalendarCandidate(
                        id = "pcal-$eventId-$dateIso",
                        title = title,
                        dateIso = dateIso,
                        timeLabel = timeLabel,
                        location = location,
                        matchedUnitId = matchedUnitId,
                        category = cat,
                        isFrontier = isFrontier,
                        looksScouting = looksScouting,
                        suggestedTarget = suggestedTarget
                    )
                }
            }
        } catch (_: SecurityException) {
            return emptyList()
        } catch (_: Exception) {
            return emptyList()
        }

        return out.sortedBy { it.dateIso }
    }

    fun parseFromHeader(rawFrom: String): Pair<String, String> {
        val trimmed = rawFrom.trim()
        val match = Regex("^(.*?)\\s*<([^>]+)>$").find(trimmed)
        if (match != null) {
            val cleanName = match.groupValues[1].trim().trim('"', '\'')
            val cleanEmail = match.groupValues[2].trim()
            return (cleanName.ifBlank { cleanEmail.substringBefore('@') }) to cleanEmail
        }
        if (trimmed.contains('@')) {
            return trimmed.substringBefore('@') to trimmed
        }
        return trimmed to ""
    }

    fun extractSharedGmailTextFromIntent(intent: Intent?): String? {
        if (intent?.action != Intent.ACTION_SEND || intent.type?.startsWith("text/") != true) {
            return null
        }
        val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)?.trim().orEmpty()
        val body = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
        if (body.isBlank() || body.startsWith("FFH1|")) return null
        val combined = "$subject\n$body"
        val hasEmailHeaders = Regex("^(From|Sent|Date|Subject):", setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE))
            .containsMatchIn(combined)
        val hasUnitSignal = detectMatchedPortfolioUnitId(combined) != null ||
            Regex("\\b(troop\\s*377|frontier\\s*district|roundtable)\\b", RegexOption.IGNORE_CASE).containsMatchIn(combined)
        if (!hasEmailHeaders && !hasUnitSignal) return null
        return if (subject.isNotBlank() && !body.contains("Subject:", ignoreCase = true)) {
            "Subject: $subject\n$body"
        } else {
            body
        }
    }

    fun parseGmailMessageText(
        rawText: String,
        todayIso: String = LocalDate.now().toString()
    ): SyncedAndroidGmailCandidate? {
        val clean = rawText.trim()
        if (clean.isEmpty()) return null

        val fromLine = Regex("^From:\\s*(.+)$", setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE))
            .find(clean)?.groupValues?.get(1)?.trim().orEmpty()
        val subjectLine = Regex("^Subject:\\s*(.+)$", setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE))
            .find(clean)?.groupValues?.get(1)?.trim()
            ?: clean.lineSequence()
                .map { it.trim() }
                .firstOrNull { it.isNotEmpty() && !it.startsWith("From:", true) && !it.startsWith("Date:", true) }
            ?: "Scouting Email Note"

        val isoMatch = Regex("\\b(202[6-9]-\\d{2}-\\d{2})\\b").find(clean)?.groupValues?.get(1)
        val dateIso = isoMatch ?: todayIso
        val (senderName, senderEmail) = if (fromLine.isNotBlank()) parseFromHeader(fromLine) else ("" to "")

        val bodyLines = clean.lineSequence()
            .filterNot {
                val t = it.trim()
                t.startsWith("From:", true) ||
                    t.startsWith("To:", true) ||
                    t.startsWith("Cc:", true) ||
                    t.startsWith("Date:", true) ||
                    t.startsWith("Sent:", true) ||
                    t.startsWith("Subject:", true)
            }
            .joinToString(" ")
            .replace(Regex("\\b\\d{3}[-.\\s]?\\d{2}[-.\\s]?\\d{4}\\b"), "[redacted]")
            .trim()
            .take(220)

        val snippet = bodyLines.ifBlank { subjectLine }
        val combined = "$subjectLine $senderName $snippet"
        val matchedUnitId = detectMatchedPortfolioUnitId(combined)

        val suggestedTarget = when {
            matchedUnitId != null -> "unit-contact"
            Regex("\\btroop\\s*377|\\b377f?\\b", RegexOption.IGNORE_CASE).containsMatchIn(combined) ->
                "troop377-event"
            Regex("\\bfrontier|\\broundtable|\\bklondike|\\bcamporee", RegexOption.IGNORE_CASE).containsMatchIn(combined) ->
                "district-activity"
            else -> "milestone"
        }

        return SyncedAndroidGmailCandidate(
            id = "gmail-${System.currentTimeMillis()}",
            subject = subjectLine,
            senderName = senderName,
            senderEmail = senderEmail,
            inferredRole = inferAdultLeaderRole(combined, matchedUnitId),
            dateIso = dateIso,
            snippet = snippet,
            matchedUnitId = matchedUnitId,
            suggestedTarget = suggestedTarget
        )
    }

    fun applySelectedCalendarCandidates(
        state: FieldhouseState,
        selected: List<SyncedAndroidCalendarCandidate>,
        targetById: Map<String, String>,
        unitById: Map<String, String>
    ): FieldhouseState {
        if (selected.isEmpty()) return state
        val nowIso = Instant.now().toString()

        val incomingMs = selected.map { c ->
            DistrictMilestone(
                id = "ms-${c.id}",
                title = c.title,
                date = c.dateIso,
                category = c.category,
                isFrontier = c.isFrontier,
                location = c.location
            )
        }
        val (mergedMs, _) = FieldhouseV340Logic.mergeImportedMilestones(state.milestones, incomingMs)

        var nextUnits = state.units
        var nextActivities = state.districtActivities
        var nextCampaigns = state.troopCampaigns

        for (c in selected) {
            when (targetById[c.id] ?: c.suggestedTarget) {
                "unit-meeting" -> {
                    val uid = unitById[c.id] ?: c.matchedUnitId ?: "pack-307"
                    nextUnits = nextUnits.map { u ->
                        if (u.id == uid) {
                            u.copy(
                                meetingNight = if (c.timeLabel.isNotBlank() && c.timeLabel != "All Day") c.timeLabel else u.meetingNight,
                                meetingLocation = c.location.ifBlank { u.meetingLocation },
                                updatedAt = nowIso
                            )
                        } else u
                    }
                }
                "district-activity" -> {
                    if (nextActivities.none { it.title.equals(c.title, ignoreCase = true) }) {
                        nextActivities = listOf(
                            DistrictActivityCard(
                                id = "act-${c.id}",
                                title = c.title,
                                dateLabel = "${c.dateIso} · ${c.timeLabel}",
                                stage = "Planning",
                                isFrontier = true,
                                volunteerLeads = "Chad Geist",
                                gearBins = "",
                                facilityNotes = c.location,
                                patrolCount = 0,
                                retrospectiveNotes = "",
                                checklist = emptyList()
                            )
                        ) + nextActivities
                    }
                }
                "troop377-event" -> {
                    if (nextCampaigns.none { it.title.equals(c.title, ignoreCase = true) }) {
                        nextCampaigns = listOf(
                            TroopEventCampaign(
                                id = "camp-${c.id}",
                                title = c.title,
                                status = "Active",
                                keyDateLabel = c.dateIso,
                                cutoffNote = "",
                                sortingAndDeliveryPlan = c.location,
                                summaryNotes = "",
                                collaborators = listOf("Chad Geist"),
                                targetUnitsOrGoal = "Troop 377",
                                currentProgressLabel = "Synced from Google Calendar",
                                checklist = emptyList()
                            )
                        ) + nextCampaigns
                    }
                }
            }
        }

        val nextKeys = (
            state.wave1Onboarding.importedSyncKeys +
                selected.flatMap { FieldhouseWave1Logic.buildCalendarSyncFingerprints(it.id, it.title, it.dateIso) }
            ).distinct().takeLast(500)

        return state.copy(
            milestones = mergedMs,
            units = nextUnits,
            districtActivities = nextActivities,
            troopCampaigns = nextCampaigns,
            wave1Onboarding = state.wave1Onboarding.copy(importedSyncKeys = nextKeys),
            updatedAt = nowIso
        )
    }

    fun applyGmailCandidateToState(
        state: FieldhouseState,
        candidate: SyncedAndroidGmailCandidate,
        target: String,
        targetUnitId: String,
        rememberTrustedSender: Boolean = true
    ): FieldhouseState {
        val nowIso = Instant.now().toString()
        val trusted = FieldhouseWave1Logic.findTrustedLeaderForEmail(candidate.senderEmail, state)
        val effectiveCandidate = if (trusted != null) {
            candidate.copy(
                senderName = candidate.senderName.ifBlank { trusted.name },
                inferredRole = trusted.role.ifBlank { candidate.inferredRole }
            )
        } else candidate

        var nextContacts = state.contacts
        var nextUnits = state.units
        var nextMilestones = state.milestones
        var nextActivities = state.districtActivities
        var nextCampaigns = state.troopCampaigns

        fun upsertLeader(units: List<FrontierUnit>, uid: String): List<FrontierUnit> {
            if (effectiveCandidate.senderName.isBlank()) return units
            return units.map { u ->
                if (u.id != uid) u
                else {
                    val exists = u.leaders.any {
                        (effectiveCandidate.senderEmail.isNotBlank() && it.email.equals(effectiveCandidate.senderEmail, ignoreCase = true)) ||
                            it.name.equals(effectiveCandidate.senderName, ignoreCase = true)
                    }
                    if (exists) u
                    else u.copy(
                        leaders = u.leaders + UnitLeader(
                            id = "ldr-${System.currentTimeMillis()}",
                            role = effectiveCandidate.inferredRole,
                            name = effectiveCandidate.senderName,
                            contactNote = effectiveCandidate.senderEmail.ifBlank { "Synced from Gmail" },
                            email = effectiveCandidate.senderEmail
                        ),
                        updatedAt = nowIso
                    )
                }
            }
        }

        when (target) {
            "unit-contact" -> {
                val unit = nextUnits.firstOrNull { it.id == targetUnitId } ?: nextUnits.first()
                if (!FieldhouseWave1Logic.isGmailCandidateAlreadySynced(effectiveCandidate, state)) {
                    val contact = UnitContactEntry(
                        id = "cnt-${effectiveCandidate.id}",
                        unitId = unit.id,
                        unitName = unit.name,
                        contactDate = effectiveCandidate.dateIso,
                        contactFormat = "Email Outreach",
                        leadersSpokenWith = effectiveCandidate.senderName.ifBlank { "Unit Leadership" },
                        strengthsObserved = "Gmail Sync: ${effectiveCandidate.subject}",
                        collaborativeGoals = effectiveCandidate.snippet,
                        followUpAction = "",
                        followUpDueDate = "",
                        syncedToMyScouting = false,
                        createdAt = nowIso,
                        updatedAt = nowIso
                    )
                    nextContacts = listOf(contact) + nextContacts
                }
                nextUnits = upsertLeader(nextUnits, unit.id)
            }
            "unit-leader" -> {
                nextUnits = upsertLeader(nextUnits, targetUnitId)
            }
            "district-activity" -> {
                if (nextActivities.none { it.title.equals(effectiveCandidate.subject, ignoreCase = true) }) {
                    nextActivities = listOf(
                        DistrictActivityCard(
                            id = "act-${effectiveCandidate.id}",
                            title = effectiveCandidate.subject,
                            dateLabel = effectiveCandidate.dateIso,
                            stage = "Planning",
                            isFrontier = true,
                            volunteerLeads = "Chad Geist",
                            gearBins = "",
                            facilityNotes = "",
                            patrolCount = 0,
                            retrospectiveNotes = effectiveCandidate.snippet,
                            checklist = emptyList()
                        )
                    ) + nextActivities
                }
            }
            "troop377-event" -> {
                if (nextCampaigns.none { it.title.equals(effectiveCandidate.subject, ignoreCase = true) }) {
                    nextCampaigns = listOf(
                        TroopEventCampaign(
                            id = "camp-${effectiveCandidate.id}",
                            title = effectiveCandidate.subject,
                            status = "Active",
                            keyDateLabel = effectiveCandidate.dateIso,
                            cutoffNote = "",
                            sortingAndDeliveryPlan = effectiveCandidate.snippet,
                            summaryNotes = "",
                            collaborators = listOf("Chad Geist"),
                            targetUnitsOrGoal = "Troop 377",
                            currentProgressLabel = "Synced from Gmail",
                            checklist = emptyList()
                        )
                    ) + nextCampaigns
                }
            }
            else -> {
                val ms = DistrictMilestone(
                    id = "ms-${effectiveCandidate.id}",
                    title = effectiveCandidate.subject,
                    date = effectiveCandidate.dateIso,
                    category = "Commissioner",
                    isFrontier = true
                )
                nextMilestones = FieldhouseV340Logic.mergeImportedMilestones(nextMilestones, listOf(ms)).first
            }
        }

        val nextKeys = (
            state.wave1Onboarding.importedSyncKeys +
                FieldhouseWave1Logic.buildGmailSyncFingerprints(
                    effectiveCandidate.id,
                    effectiveCandidate.senderEmail,
                    effectiveCandidate.subject,
                    effectiveCandidate.dateIso
                )
            ).distinct().takeLast(500)

        val nextTrusted = if (rememberTrustedSender && effectiveCandidate.senderEmail.contains('@')) {
            val orgId = when (target) {
                "district-activity" -> "frontier-rt"
                "troop377-event" -> "troop-377"
                else -> targetUnitId
            }
            FieldhouseWave1Logic.upsertTrustedLeaderSender(
                existing = state.wave1Onboarding.trustedLeaderSenders,
                email = effectiveCandidate.senderEmail,
                name = effectiveCandidate.senderName,
                role = effectiveCandidate.inferredRole,
                targetOrgId = orgId,
                defaultTarget = target,
                nowIso = nowIso
            )
        } else state.wave1Onboarding.trustedLeaderSenders

        return state.copy(
            contacts = nextContacts,
            units = nextUnits,
            milestones = nextMilestones,
            districtActivities = nextActivities,
            troopCampaigns = nextCampaigns,
            wave1Onboarding = state.wave1Onboarding.copy(
                trustedLeaderSenders = nextTrusted,
                importedSyncKeys = nextKeys
            ),
            updatedAt = nowIso
        )
    }
}
