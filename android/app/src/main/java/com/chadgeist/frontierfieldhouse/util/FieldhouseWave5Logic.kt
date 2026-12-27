package com.chadgeist.frontierfieldhouse.util

import com.chadgeist.frontierfieldhouse.data.FieldhouseSeedAndCodec
import com.chadgeist.frontierfieldhouse.model.*
import java.util.Locale
import kotlin.math.roundToInt

data class PortfolioUnitSpecKt(
    val unitId: String,
    val badgeLabel: String,
    val program: String, // "Pack" | "Troop"
    val topLeaderRole: String, // "Cubmaster" | "Scoutmaster"
    val outdoorTrainingCourse: String // "BALOO" | "IOLS"
)

data class UnitKey3SuccessionRowKt(
    val unitId: String,
    val badgeLabel: String,
    val program: String,
    val outdoorTrainingCourse: String,
    val hasTopUnitLeader: Boolean,
    val hasCommitteeChair: Boolean,
    val hasCor: Boolean,
    val filledKey3Count: Int,
    val namedLeadersCount: Int,
    val trainedLeadersCount: Int,
    val untrainedNamedLeadersCount: Int,
    val officialTrainingPctLabel: String,
    val plan: Wave5UnitSuccessionAndBudgetPlanKt
)

data class PortfolioSuccessionSummaryKt(
    val rows: List<UnitKey3SuccessionRowKt>,
    val unitsWithFullKey3: Int,
    val unitsWithSuccessionBench: Int,
    val totalSpringOutdoorCourseCandidates: Int,
    val compactBadge: String
)

data class UnitBudgetRenewalRowKt(
    val unitId: String,
    val badgeLabel: String,
    val retentionMetricLabel: String,
    val plan: Wave5UnitSuccessionAndBudgetPlanKt
)

data class PortfolioBudgetRenewalSummaryKt(
    val budgetsAdoptedCount: Int,
    val feb2028ReadyCount: Int,
    val unitPayOrHybridCount: Int,
    val rows: List<UnitBudgetRenewalRowKt>
)

data class DistrictEventSafetyEvaluationKt(
    val totalStaffCount: Int,
    val yptVerifiedCount: Int,
    val hasEventChair: Boolean,
    val hasHealthOfficer: Boolean,
    val hasShortTermCampAdmin5Yr: Boolean,
    val stationMayorCount: Int,
    val allSafetyGatesMet: Boolean,
    val compactSafetyBadge: String
)

data class FundraiserSettlementEvaluationKt(
    val glazedDozens: Int,
    val assortedDozens: Int,
    val coffeeBags: Int,
    val grossRevenue: Double,
    val wholesaleInvoiceTotal: Double,
    val expenses: Double,
    val netTroopProceeds: Double,
    val marginPct: Int,
    val vendorInvoicePaid: Boolean,
    val treasurerDepositVerified: Boolean,
    val isSettledComplete: Boolean,
    val compactProceedsBadge: String
)

data class GearReturnAuditEvaluationKt(
    val totalTrackedItems: Int,
    val checkedOutItemsCount: Int,
    val needsRepairBinsCount: Int,
    val wetTentsDryingCount: Int,
    val stoveOrLanternRepairCount: Int,
    val allCampReady: Boolean,
    val compactGearBadge: String
)

data class Camping2027MatrixRulingKt(
    val id: String,
    val shortTitle: String,
    val programScope: String,
    val verdictBadge: String,
    val rulingSummary: String,
    val citation: String,
    val leaderShareText: String
)

object FieldhouseWave5Logic {

    val MY_SIX_PORTFOLIO_SPECS: List<PortfolioUnitSpecKt> = listOf(
        PortfolioUnitSpecKt("pack-307", "Pack 307F", "Pack", "Cubmaster", "BALOO"),
        PortfolioUnitSpecKt("pack-333", "Pack 333F", "Pack", "Cubmaster", "BALOO"),
        PortfolioUnitSpecKt("pack-358", "Pack 358B", "Pack", "Cubmaster", "BALOO"),
        PortfolioUnitSpecKt("troop-358", "Troop 358B", "Troop", "Scoutmaster", "IOLS"),
        PortfolioUnitSpecKt("pack-585", "Pack 585F", "Pack", "Cubmaster", "BALOO"),
        PortfolioUnitSpecKt("troop-585", "Troop 585F", "Troop", "Scoutmaster", "IOLS")
    )

    val DISTRICT_EVENT_DUTY_ROLES: List<String> = listOf(
        "Event Chair",
        "Health Officer / Medic",
        "Short-Term Camp Admin",
        "Station Mayor",
        "HQ Radio & Check-In"
    )

    val SUCCESSION_OPTIONS: List<String> = listOf(
        "Unset",
        "Recruiting",
        "Apprentice",
        "Solid"
    )

    val BILLING_MODE_OPTIONS: List<String> = listOf(
        "Unset",
        "Family-Pay",
        "Unit-Pay",
        "Hybrid"
    )

    private fun fmtUsd(amount: Double): String = String.format(Locale.US, "%.2f", amount)

    private fun escapeHtml(raw: String): String = raw
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    // =========================================================================
    // 1. KEY-3 LEADERSHIP SUCCESSION & IOLS / BALOO TRAINING PLANNER
    //    (Strictly zero confidentialCoachingNote leakage!)
    // =========================================================================

    fun evaluatePortfolioKey3Succession(state: FieldhouseState): PortfolioSuccessionSummaryKt {
        val w5 = state.wave5Operations
        val rows = MY_SIX_PORTFOLIO_SPECS.map { spec ->
            val unit = state.units.firstOrNull { it.id == spec.unitId }
            val namedLeaders = (unit?.leaders ?: emptyList())
                .filterNot { FieldhouseSeedAndCodec.isUnassignedLeaderName(it.name) }

            val hasTopUnitLeader = namedLeaders.any { l ->
                val r = l.role.lowercase()
                (r.contains("cubmaster") || r.contains("scoutmaster") || r == "cm" || r == "sm") &&
                    !r.contains("assistant")
            }
            val hasCommitteeChair = namedLeaders.any { l ->
                val r = l.role.lowercase()
                r.contains("committee chair") || r == "cc"
            }
            val hasCor = !FieldhouseSeedAndCodec.isUnassignedLeaderName(unit?.corName) ||
                namedLeaders.any { l ->
                    val r = l.role.lowercase()
                    r.contains("chartered org") || r == "cor"
                }

            val filledKey3Count =
                (if (hasTopUnitLeader) 1 else 0) +
                    (if (hasCommitteeChair) 1 else 0) +
                    (if (hasCor) 1 else 0)

            val trainedCount = namedLeaders.count { it.positionTrained }
            val untrainedCount = maxOf(0, namedLeaders.size - trainedCount)
            val metrics = unit?.unitMetrics ?: OfficialUnitMetricsKt()
            val plan = w5.unitPlansByUnit[spec.unitId]
                ?: Wave5UnitSuccessionAndBudgetPlanKt(unitId = spec.unitId)

            UnitKey3SuccessionRowKt(
                unitId = spec.unitId,
                badgeLabel = spec.badgeLabel,
                program = spec.program,
                outdoorTrainingCourse = spec.outdoorTrainingCourse,
                hasTopUnitLeader = hasTopUnitLeader,
                hasCommitteeChair = hasCommitteeChair,
                hasCor = hasCor,
                filledKey3Count = filledKey3Count,
                namedLeadersCount = namedLeaders.size,
                trainedLeadersCount = trainedCount,
                untrainedNamedLeadersCount = untrainedCount,
                officialTrainingPctLabel = metrics.cellOrDash(metrics.training),
                plan = plan
            )
        }

        val fullKey3 = rows.count { it.filledKey3Count == 3 }
        val benchCount = rows.count {
            it.plan.successionStatus == "Apprentice" || it.plan.successionStatus == "Solid"
        }
        val springCandidates = rows.sumOf { maxOf(0, it.plan.iolsOrBalooTargetCount) }

        return PortfolioSuccessionSummaryKt(
            rows = rows,
            unitsWithFullKey3 = fullKey3,
            unitsWithSuccessionBench = benchCount,
            totalSpringOutdoorCourseCandidates = springCandidates,
            compactBadge = "Key-3 $fullKey3/6 • Bench $benchCount/6"
        )
    }

    fun buildKey3SuccessionCoachingBrief(
        state: FieldhouseState,
        unitId: String? = null
    ): String {
        val profile = state.profileOverride
        val summary = evaluatePortfolioKey3Succession(state)
        val targets = if (unitId != null) {
            summary.rows.filter { it.unitId == unitId }
        } else {
            summary.rows
        }

        return buildString {
            if (unitId != null && targets.isNotEmpty()) {
                appendLine("KEY-3 LEADERSHIP CONTINUITY & TRAINING CHECK-IN — ${targets.first().badgeLabel.uppercase()}")
            } else {
                appendLine("FRONTIER 6-UNIT KEY-3 SUCCESSION & SPRING IOLS/BALOO TRAINING BRIEF")
            }
            appendLine("Prepared by: ${profile.name}, Unit Commissioner (${profile.district}, ${profile.council})")
            appendLine()

            for (r in targets) {
                val missing = mutableListOf<String>()
                if (!r.hasTopUnitLeader) missing.add(if (r.program == "Pack") "Cubmaster" else "Scoutmaster")
                if (!r.hasCommitteeChair) missing.add("Committee Chair")
                if (!r.hasCor) missing.add("COR")

                val key3Detail = if (missing.isNotEmpty()) {
                    " (Open: ${missing.joinToString(", ")})"
                } else {
                    " (Full Key-3 ✓)"
                }
                appendLine("• ${r.badgeLabel}: Key-3 ${r.filledKey3Count}/3$key3Detail | my.scouting Trained: ${r.officialTrainingPctLabel} | Bench: ${r.plan.successionStatus}")
                if (r.plan.apprenticeRoleNote.isNotBlank()) {
                    appendLine("  Next-in-Line / Apprentice Focus: ${r.plan.apprenticeRoleNote}")
                }
                if (r.plan.iolsOrBalooTargetCount > 0 || r.untrainedNamedLeadersCount > 0) {
                    val onlineSuffix = if (r.untrainedNamedLeadersCount > 0) {
                        " • ${r.untrainedNamedLeadersCount} adult(s) completing online position modules"
                    } else ""
                    appendLine("  Spring Training Opportunity: ${r.plan.iolsOrBalooTargetCount} adult(s) queued for ${r.outdoorTrainingCourse}$onlineSuffix")
                }
            }
            appendLine()
            append("Collaborative Coaching Note: Strong units invite one apprentice adult alongside each Key-3 chair early so families enjoy seamless leadership continuity.")
        }
    }

    // =========================================================================
    // 2. ANNUAL UNIT BUDGET, DUES & FEB 2028 COMMON RENEWAL CYCLE READINESS
    // =========================================================================

    fun evaluatePortfolioBudgetAndRenewalReadiness(
        state: FieldhouseState
    ): PortfolioBudgetRenewalSummaryKt {
        val w5 = state.wave5Operations
        val rows = MY_SIX_PORTFOLIO_SPECS.map { spec ->
            val unit = state.units.firstOrNull { it.id == spec.unitId }
            val metrics = unit?.unitMetrics ?: OfficialUnitMetricsKt()
            val plan = w5.unitPlansByUnit[spec.unitId]
                ?: Wave5UnitSuccessionAndBudgetPlanKt(unitId = spec.unitId)
            UnitBudgetRenewalRowKt(
                unitId = spec.unitId,
                badgeLabel = spec.badgeLabel,
                retentionMetricLabel = metrics.cellOrDash(metrics.retention),
                plan = plan
            )
        }
        return PortfolioBudgetRenewalSummaryKt(
            budgetsAdoptedCount = rows.count { it.plan.annualBudgetAdopted },
            feb2028ReadyCount = rows.count { it.plan.feb2028CommonCycleReady },
            unitPayOrHybridCount = rows.count {
                it.plan.renewalBillingMode == "Unit-Pay" || it.plan.renewalBillingMode == "Hybrid"
            },
            rows = rows
        )
    }

    fun buildFeb2028BudgetCoachingSheetText(state: FieldhouseState): String {
        val profile = state.profileOverride
        val evalRes = evaluatePortfolioBudgetAndRenewalReadiness(state)
        return buildString {
            appendLine("UNIT ANNUAL PROGRAM BUDGET & FEB 2028 COMMON RENEWAL CYCLE COACHING SHEET")
            appendLine("Unit Commissioner: ${profile.name} (${profile.district}, ${profile.council})")
            appendLine("Portfolio Progress: ${evalRes.budgetsAdoptedCount}/6 Annual Budgets Adopted • ${evalRes.feb2028ReadyCount}/6 Feb 2028 Cycle Ready")
            appendLine()
            appendLine("2027 -> FEB 2028 RENEWAL PLANNING CHECKPOINTS:")
            appendLine("1. Active Registration Rule (Effective Jan 1, 2027): Membership grace periods ended Dec 31, 2026 — all youth and adults participating in outings or advancement must hold active registration.")
            appendLine("2. Transition to Common Feb 2028 Renewal Cycle: Align unit program budgeting, fundraising reserves, and committee treasurer tracking toward the unit-managed February 2028 common renewal window.")
            appendLine("3. Clear Family Communication: Separate National/Council registration from unit program dues and show how product sales offset family out-of-pocket costs.")
            appendLine()
            appendLine("UNIT STATUS SNAPSHOT (AGGREGATE ONLY — ZERO YOUTH PII):")
            for (r in evalRes.rows) {
                val bStatus = if (r.plan.annualBudgetAdopted) "Adopted ✓" else "In Draft"
                val cStatus = if (r.plan.feb2028CommonCycleReady) "Aligned ✓" else "Planning"
                val duesSuffix = if (r.plan.annualDuesNote.isNotBlank()) " (${r.plan.annualDuesNote})" else ""
                appendLine("• ${r.badgeLabel}: Mode ${r.plan.renewalBillingMode} | Budget $bStatus | Feb 2028 $cStatus | Retention ${r.retentionMetricLabel}$duesSuffix")
            }
        }.trimEnd()
    }

    // =========================================================================
    // 3. OLEY ROUNDTABLE TAKE-HOME PACKET & BREAKOUT HANDOUT BUILDER
    //    (Strictly respects frontierOnlyFilter & excludes commissionerPrivateNotes!)
    // =========================================================================

    fun buildRoundtableTakeHomePacketText(state: FieldhouseState): String {
        val profile = state.profileOverride
        val w5 = state.wave5Operations
        val rt = state.roundtable
        val venue = rt.location.ifBlank { FieldhouseSeedAndCodec.DEFAULT_FRONTIER_RT_VENUE }
        val visibleActivities = state.districtActivities.filter {
            if (state.frontierOnlyFilter) it.isFrontier else true
        }

        return buildString {
            appendLine("FRONTIER DISTRICT (05) ROUNDTABLE TAKE-HOME PACKET")
            appendLine("Meeting Date: ${rt.nextMeetingDate.ifBlank { "2nd Wednesday" }} • 7:00 PM Roundtable (6:15 PM Commissioner Staff)")
            appendLine("Venue: $venue")
            appendLine("District Leadership: Andy Rimby (DC/RTC) • Abby Wertman (Frontier DE) • ${profile.name} (RT & Activities)")
            appendLine()
            appendLine("FEATURED BREAKOUT: ${rt.workshopBreakoutTopic.ifBlank { "Monthly Unit Program Spotlight" }}")
            appendLine("Theme: ${rt.workshopMonthTheme.ifBlank { "Frontier District Program" }} • Audience: ${rt.workshopAudience.ifBlank { "All Frontier Leaders" }}")
            if (rt.workshopTakeaways.isNotBlank()) {
                appendLine("Key Takeaways:\n${rt.workshopTakeaways.trim()}")
            }
            if (w5.rtDistrictAnnouncementsNote.isNotBlank()) {
                appendLine()
                appendLine("DISTRICT ANNOUNCEMENTS & REMINDERS:\n${w5.rtDistrictAnnouncementsNote}")
            }
            if (w5.rtHandoutResourceLinksNote.isNotBlank()) {
                appendLine()
                appendLine("HANDOUT RESOURCES & LINKS:\n${w5.rtHandoutResourceLinksNote}")
            }
            if (visibleActivities.isNotEmpty()) {
                appendLine()
                appendLine("UPCOMING FRONTIER DISTRICT EVENTS:")
                for (act in visibleActivities.take(6)) {
                    val fac = if (act.facilityNotes.isNotBlank()) " — ${act.facilityNotes}" else ""
                    appendLine("• ${act.title} (${act.dateLabel.ifBlank { "TBD" }})$fac")
                }
            }
            appendLine()
            append("2027 POLICY REMINDERS: Active registration required Jan 1, 2027 (zero grace period) • Two-deep 21+ leadership applies to activity as a whole • Female 21+ registered leader required on overnight female youth activities • E-scooters & e-bikes prohibited.")
        }
    }

    fun buildRoundtableTakeHomePacketHtml(state: FieldhouseState): String {
        val profile = state.profileOverride
        val w5 = state.wave5Operations
        val rt = state.roundtable
        val venue = rt.location.ifBlank { FieldhouseSeedAndCodec.DEFAULT_FRONTIER_RT_VENUE }
        val visibleActivities = state.districtActivities.filter {
            if (state.frontierOnlyFilter) it.isFrontier else true
        }
        val eventItemsHtml = if (visibleActivities.isEmpty()) {
            "<li>Check Hawk Mountain Council Frontier District calendar for upcoming dates.</li>"
        } else {
            visibleActivities.take(6).joinToString("") { a ->
                val fac = if (a.facilityNotes.isNotBlank()) " — ${escapeHtml(a.facilityNotes)}" else ""
                "<li><strong>${escapeHtml(a.title)}</strong> (${escapeHtml(a.dateLabel.ifBlank { "Date TBD" })})$fac</li>"
            }
        }

        val announcementsBlock = if (w5.rtDistrictAnnouncementsNote.isNotBlank()) {
            "<div class=\"card\"><h2>District Announcements</h2><pre>${escapeHtml(w5.rtDistrictAnnouncementsNote)}</pre></div>"
        } else ""
        val resourcesBlock = if (w5.rtHandoutResourceLinksNote.isNotBlank()) {
            "<div class=\"card\"><h2>Breakout Resources &amp; Reference Links</h2><pre>${escapeHtml(w5.rtHandoutResourceLinksNote)}</pre></div>"
        } else ""
        val takeawaysBlock = if (rt.workshopTakeaways.isNotBlank()) {
            "<pre style=\"margin-top:8px;\">${escapeHtml(rt.workshopTakeaways.trim())}</pre>"
        } else ""

        return """
            <!DOCTYPE html>
            <html lang="en">
            <head>
            <meta charset="utf-8" />
            <title>Frontier District Roundtable Take-Home Packet</title>
            <style>
              body { font-family: system-ui, -apple-system, sans-serif; color: #0f1f18; max-width: 800px; margin: 24px auto; padding: 0 20px; line-height: 1.5; }
              .banner { background: #0f1f18; color: #f8fafc; padding: 20px 24px; border-radius: 16px; border-bottom: 5px solid #d97706; }
              .eyebrow { color: #fbbf24; font-size: 12px; font-weight: 800; text-transform: uppercase; letter-spacing: 0.08em; }
              h1 { margin: 6px 0 4px; font-size: 22px; }
              .card { border: 1px solid #cbd5e1; border-radius: 14px; padding: 16px 18px; margin-top: 16px; background: #f8fafc; }
              h2 { margin: 0 0 8px; font-size: 15px; color: #14532d; text-transform: uppercase; letter-spacing: 0.04em; }
              pre { white-space: pre-wrap; font-family: inherit; margin: 0; }
            </style>
            </head>
            <body>
              <div class="banner">
                <div class="eyebrow">Frontier District (05) • Hawk Mountain Council • 2nd Wednesday</div>
                <h1>Roundtable Leader Take-Home Packet (${escapeHtml(rt.nextMeetingDate.ifBlank { "Monthly Session" })})</h1>
                <div style="font-size:13px;opacity:0.9;">${escapeHtml(venue)} • Andy Rimby (DC/RTC) • Abby Wertman (DE) • ${escapeHtml(profile.name)}</div>
              </div>
              <div class="card">
                <h2>Featured Breakout: ${escapeHtml(rt.workshopBreakoutTopic.ifBlank { "Unit Program Workshop" })}</h2>
                <div><strong>Theme:</strong> ${escapeHtml(rt.workshopMonthTheme.ifBlank { "Frontier District" })} • <strong>Audience:</strong> ${escapeHtml(rt.workshopAudience.ifBlank { "All Frontier Leaders" })}</div>
                $takeawaysBlock
              </div>
              $announcementsBlock
              $resourcesBlock
              <div class="card">
                <h2>Upcoming Frontier District Events</h2>
                <ul>$eventItemsHtml</ul>
              </div>
              <div class="card">
                <h2>2027 Guide to Safe Scouting &amp; Advancement Quick Reminders</h2>
                <ul>
                  <li><strong>Active Registration (Jan 1, 2027):</strong> Grace periods ended Dec 31, 2026 — active registration required for all youth and adult participants.</li>
                  <li><strong>Two-Deep &amp; Overnight Female Leadership:</strong> Two registered 21+ leaders (MBC-only does not count); female 21+ leader required on overnight female youth activities.</li>
                  <li><strong>GTSS Prohibitions &amp; Advancement:</strong> E-scooters &amp; e-bikes prohibited; Scouts underway on rank/merit badge before Jan 1, 2027 may finish under prior requirements (GTA 7.0.4.3).</li>
                </ul>
              </div>
            </body>
            </html>
        """.trimIndent()
    }

    // =========================================================================
    // 4. DISTRICT EVENT ADULT STAFF & SAFETY COVERAGE ROSTER
    // =========================================================================

    fun evaluateDistrictEventStaffSafety(
        state: FieldhouseState,
        eventFilterTitle: String? = null
    ): DistrictEventSafetyEvaluationKt {
        val w5 = state.wave5Operations
        val roster = if (!eventFilterTitle.isNullOrBlank()) {
            w5.districtEventStaffRoster.filter { it.eventTitle.equals(eventFilterTitle, ignoreCase = true) }
        } else {
            w5.districtEventStaffRoster
        }

        val yptCount = roster.count { it.yptVerified }
        val hasChair = roster.any { it.dutyRole == "Event Chair" && it.yptVerified }
        val hasMedic = roster.any { it.dutyRole == "Health Officer / Medic" && it.yptVerified }
        val hasStca5Yr = roster.any {
            it.dutyRole == "Short-Term Camp Admin" && it.yptVerified && it.cert5YrVerified
        }
        val mayorCount = roster.count { it.dutyRole == "Station Mayor" }
        val allMet = roster.size >= 2 && yptCount == roster.size && hasChair && hasMedic

        val badge = when {
            roster.isEmpty() -> "0 Staff Assigned"
            allMet -> "${roster.size} Staff • Safety Ready ✓"
            else -> "${roster.size} Staff • Check Medic/Chair"
        }

        return DistrictEventSafetyEvaluationKt(
            totalStaffCount = roster.size,
            yptVerifiedCount = yptCount,
            hasEventChair = hasChair,
            hasHealthOfficer = hasMedic,
            hasShortTermCampAdmin5Yr = hasStca5Yr,
            stationMayorCount = mayorCount,
            allSafetyGatesMet = allMet,
            compactSafetyBadge = badge
        )
    }

    fun formatDistrictEventStaffRosterText(state: FieldhouseState): String {
        val w5 = state.wave5Operations
        val ev = evaluateDistrictEventStaffSafety(state)
        return buildString {
            appendLine("FRONTIER DISTRICT EVENT ADULT STAFF & SAFETY DUTY ROSTER")
            appendLine("Summary: ${ev.totalStaffCount} Adult Volunteers (${ev.yptVerifiedCount}/${ev.totalStaffCount} YPT Verified) • Station Mayors: ${ev.stationMayorCount}")
            appendLine(
                "Safety Gates: Event Chair ${if (ev.hasEventChair) "✓" else "Needed"} | Health Officer/Medic ${
                    if (ev.hasHealthOfficer) "✓" else "Needed"
                } | Short-Term Camp Admin (5-Yr Cert) ${if (ev.hasShortTermCampAdmin5Yr) "✓" else "Optional/Day Event"}"
            )
            appendLine()
            if (w5.districtEventStaffRoster.isEmpty()) {
                append("No adult event staff assigned yet.")
            } else {
                for (s in w5.districtEventStaffRoster) {
                    val yptLabel = if (s.yptVerified) "YPT ✓" else "Verify YPT"
                    val certLabel = if (s.cert5YrVerified) ", 5-Yr Cert/Med ✓" else ""
                    appendLine("• [${s.dutyRole}] ${s.adultName} — ${s.eventTitle} ($yptLabel$certLabel)")
                }
            }
        }.trimEnd()
    }

    // =========================================================================
    // 5. TROOP 377F FUNDRAISER FINANCIAL SETTLEMENT & TREASURER NET PROCEEDS
    // =========================================================================

    fun evaluateTroop377FundraiserSettlement(state: FieldhouseState): FundraiserSettlementEvaluationKt {
        val calc = state.fundraiserCalculator
        val fs = state.wave5Operations.fundraiserSettlement

        val glazed = maxOf(0, calc.originalGlazedDozens)
        val assorted = maxOf(0, calc.specialtyAssortedDozens)
        val coffee = maxOf(0, calc.givingBeanBags)

        val gross = glazed * fs.glazedSellPrice +
            assorted * fs.assortedSellPrice +
            coffee * fs.coffeeSellPrice
        val wholesale = glazed * fs.glazedWholesaleCost +
            assorted * fs.assortedWholesaleCost +
            coffee * fs.coffeeWholesaleCost
        val expenses = maxOf(0.0, fs.supplyAndDeliveryExpense)
        val net = gross - wholesale - expenses
        val marginPct = if (gross > 0.0) ((net / gross) * 100.0).roundToInt() else 0
        val settled = gross > 0.0 && fs.vendorInvoicePaid && fs.treasurerDepositVerified

        val badge = if (gross == 0.0) {
            "Set Prices to Calculate"
        } else {
            "Net $${fmtUsd(net)} ($marginPct%)"
        }

        return FundraiserSettlementEvaluationKt(
            glazedDozens = glazed,
            assortedDozens = assorted,
            coffeeBags = coffee,
            grossRevenue = gross,
            wholesaleInvoiceTotal = wholesale,
            expenses = expenses,
            netTroopProceeds = net,
            marginPct = marginPct,
            vendorInvoicePaid = fs.vendorInvoicePaid,
            treasurerDepositVerified = fs.treasurerDepositVerified,
            isSettledComplete = settled,
            compactProceedsBadge = badge
        )
    }

    fun buildTroop377TreasurerSettlementText(state: FieldhouseState): String {
        val ev = evaluateTroop377FundraiserSettlement(state)
        val fs = state.wave5Operations.fundraiserSettlement
        return buildString {
            appendLine("TROOP 377F WINTER FUNDRAISER — COMMITTEE TREASURER SETTLEMENT SUMMARY")
            appendLine("Team: Chad Geist, Jenna Savitsky, Caryn, Lauren Brensinger, Ryan Parsons")
            appendLine()
            appendLine("• Original Glazed: ${ev.glazedDozens} doz (Sell $${fmtUsd(fs.glazedSellPrice)} / Cost $${fmtUsd(fs.glazedWholesaleCost)})")
            appendLine("• Specialty Assorted: ${ev.assortedDozens} doz (Sell $${fmtUsd(fs.assortedSellPrice)} / Cost $${fmtUsd(fs.assortedWholesaleCost)})")
            appendLine("• Giving Bean Coffee: ${ev.coffeeBags} bags (Sell $${fmtUsd(fs.coffeeSellPrice)} / Cost $${fmtUsd(fs.coffeeWholesaleCost)})")
            appendLine()
            appendLine("Gross Collected: $${fmtUsd(ev.grossRevenue)}")
            appendLine("Wholesale Vendor Invoice: $${fmtUsd(ev.wholesaleInvoiceTotal)} (${if (ev.vendorInvoicePaid) "PAID ✓" else "Pending"})")
            appendLine("Delivery & Sorting Supplies: $${fmtUsd(ev.expenses)}")
            appendLine("NET TROOP 377F PROCEEDS: $${fmtUsd(ev.netTroopProceeds)} (${ev.marginPct}% net margin)")
            appendLine("Treasurer Bank Deposit: ${if (ev.treasurerDepositVerified) "VERIFIED ✓" else "Pending Deposit"}")
            if (fs.settlementNote.isNotBlank()) {
                append("Notes: ${fs.settlementNote}")
            }
        }.trimEnd()
    }

    // =========================================================================
    // 6. TROOP 377F POST-OUTING GEAR RETURN, TENT DRYING & REPAIR TRIAGE
    // =========================================================================

    fun evaluateTroop377PostOutingGearAudit(state: FieldhouseState): GearReturnAuditEvaluationKt {
        val qm = state.quartermasterDuty
        val gt = state.wave5Operations.postOutingGearTriage

        val totalItems = qm.gearItems.size
        val checkedOutCount = qm.gearItems.count { it.status == "Checked Out" }
        val needsRepairCount = qm.gearItems.count {
            it.status == "Needs Repair / Wet" || it.status == "Needs Repair"
        }

        val openTotal = checkedOutCount + needsRepairCount +
            maxOf(0, gt.wetTentsDryingCount) + maxOf(0, gt.stoveOrLanternRepairCount)
        val allReady = openTotal == 0 && (totalItems > 0 || gt.allBinsReturnedVerified)

        return GearReturnAuditEvaluationKt(
            totalTrackedItems = totalItems,
            checkedOutItemsCount = checkedOutCount,
            needsRepairBinsCount = needsRepairCount,
            wetTentsDryingCount = maxOf(0, gt.wetTentsDryingCount),
            stoveOrLanternRepairCount = maxOf(0, gt.stoveOrLanternRepairCount),
            allCampReady = allReady,
            compactGearBadge = if (allReady) "Quartermaster Ready ✓" else "$openTotal Item(s) Need Return/Drying"
        )
    }

    fun buildTroop377PostOutingQmReportText(state: FieldhouseState): String {
        val audit = evaluateTroop377PostOutingGearAudit(state)
        val gt = state.wave5Operations.postOutingGearTriage
        val attention = state.quartermasterDuty.gearItems.filter {
            it.status == "Checked Out" || it.status == "Needs Repair / Wet" || it.status == "Needs Repair"
        }

        return buildString {
            val dutySuffix = if (gt.assignedQmPatrolNote.isNotBlank()) " • Duty Patrol: ${gt.assignedQmPatrolNote}" else ""
            appendLine("TROOP 377F POST-OUTING QUARTERMASTER & TENT-DRYING TRIAGE")
            appendLine("Status: ${audit.compactGearBadge}$dutySuffix")
            appendLine("• Wet Tents Out for Hang-Drying: ${audit.wetTentsDryingCount}")
            appendLine("• Stoves / Lanterns Queued for Repair: ${audit.stoveOrLanternRepairCount}")
            appendLine("• Gear Bins Still Checked Out: ${audit.checkedOutItemsCount} | Marked Needs Repair: ${audit.needsRepairBinsCount}")
            if (attention.isNotEmpty()) {
                appendLine()
                appendLine("BINS NEEDING QUARTERMASTER FOLLOW-UP:")
                for (item in attention) {
                    val patrolTag = if (item.assignedPatrol.isNotBlank()) " [${item.assignedPatrol}]" else ""
                    appendLine("• ${item.label} (${item.category}) — ${item.status}$patrolTag")
                }
            }
            if (gt.consumablesRestockNote.isNotBlank()) {
                appendLine()
                append("Consumables / Restock List: ${gt.consumablesRestockNote}")
            }
        }.trimEnd()
    }

    // =========================================================================
    // 7. 2027 CUB SCOUT & SCOUTS BSA OVERNIGHT CAMPING & ACTIVITY MATRIX
    // =========================================================================

    val CAMPING_2027_MATRIX_RULINGS: List<Camping2027MatrixRulingKt> = listOf(
        Camping2027MatrixRulingKt(
            id = "cub-pack-overnight-baloo",
            shortTitle = "Cub Pack Overnight & BALOO",
            programScope = "Cub Scouts (Packs 307F, 333F, 358B, 585F)",
            verdictBadge = "BALOO + APPROVED SITE REQUIRED",
            rulingSummary = "Pack-organized overnight campouts require at least one BALOO-trained registered adult leader on-site throughout the event and must be held at a council-approved location. In Cub Scouting, youth may tent with a parent/legal guardian, or with same-gender youth within a 2-year age gap.",
            citation = "Early 2027 Guide to Safe Scouting — Camping & Cub Scout Overnight Standards",
            leaderShareText = "2027 GTSS Cub Overnight Rule: Pack overnighters require 1+ BALOO-trained registered adult present on-site, two-deep 21+ registered leadership (MBC-only does not count), and a council-approved site. Parents/guardians may tent with their own Cub Scout."
        ),
        Camping2027MatrixRulingKt(
            id = "webelos-aol-troop-campout",
            shortTitle = "AOL Den & Scouts BSA Joint Visits",
            programScope = "Arrow of Light -> Scouts BSA Bridging",
            verdictBadge = "SEPARATE PROGRAM & TENTING STANDARDS",
            rulingSummary = "Arrow of Light dens may visit a Scouts BSA troop campout or Klondike/Scout Quest activity to prepare for bridging, with BALOO-trained Cub leadership and parent/guardian supervision per Cub Scout rules. In Scouts BSA troop camping, ALL adults (including parents) tent separately from youth.",
            citation = "Early 2027 Guide to Safe Scouting — Cub Scout / Scouts BSA Camping & Tenting",
            leaderShareText = "2027 GTSS AOL/Troop Bridging Rule: AOL Scouts visiting a Troop outing follow Cub Scout BALOO/parent supervision rules, while bridged Scouts BSA youth follow strict Scouts BSA separate adult tenting (even from parents) and 2-year same-gender youth tenting."
        ),
        Camping2027MatrixRulingKt(
            id = "short-term-camp-5yr-admin",
            shortTitle = "Short-Term Camp Admin (5-Yr Cert)",
            programScope = "District Events (Klondike / Camporees)",
            verdictBadge = "5-YEAR CERTIFICATE STARTING JAN 2027",
            rulingSummary = "District or council overnight short-term camps (1–3 nights, such as overnight Klondike Derbies or Spring Camporees) require a certified Short-Term Camp Administrator. Starting January 2027, National Camping School Short-Term Camp Administrator recertification moves to a 5-year certificate.",
            citation = "Early 2027 Guide to Safe Scouting — Short-Term Camp Standards (Jan 2027)",
            leaderShareText = "2027 GTSS District Event Rule: District/council overnight short-term camps require a certified Short-Term Camp Administrator; starting January 2027, STCA certification carries a 5-year validity window."
        ),
        Camping2027MatrixRulingKt(
            id = "daytime-vs-overnight-female-leader",
            shortTitle = "Female 21+ Leader: Day vs. Overnight",
            programScope = "All Family Packs & Troops",
            verdictBadge = "REQUIRED FOR OVERNIGHT FEMALE YOUTH",
            rulingSummary = "Two-deep leadership (two registered leaders 21+ with current YPT; MBC-only excluded) applies to every Scouting activity as a whole. Under the Early 2027 GTSS update, the registered female 21+ leader requirement applies specifically to OVERNIGHT activities involving female youth rather than daytime-only activities.",
            citation = "Early 2027 Guide to Safe Scouting — Leadership Requirements",
            leaderShareText = "Early 2027 GTSS Update: Two registered 21+ leaders are required for all activities, while the mandatory registered female 21+ leader requirement now applies specifically to OVERNIGHT activities with female youth (not daytime-only events)."
        ),
        Camping2027MatrixRulingKt(
            id = "escooter-ebike-prohibition",
            shortTitle = "E-Scooters & E-Bikes Prohibited",
            programScope = "All Scouting America Programs",
            verdictBadge = "PROHIBITED ACTIVITY",
            rulingSummary = "Electric scooters (e-scooters) are explicitly prohibited in Scouting America activities under the Early 2027 GTSS prohibited-activities list, alongside the existing e-bike prohibition.",
            citation = "Early 2027 Guide to Safe Scouting — Prohibited Activities",
            leaderShareText = "Early 2027 GTSS Prohibited Activities Update: Both e-scooters and e-bikes are prohibited at Scouting America unit, district, and camp activities."
        )
    )

    fun getCamping2027MatrixRuling(topicId: String): Camping2027MatrixRulingKt {
        return CAMPING_2027_MATRIX_RULINGS.firstOrNull { it.id == topicId }
            ?: CAMPING_2027_MATRIX_RULINGS.first()
    }
}
