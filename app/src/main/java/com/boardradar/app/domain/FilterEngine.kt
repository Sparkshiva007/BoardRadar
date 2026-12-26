package com.boardradar.app.domain

import com.boardradar.app.core.DateTimeUtils
import com.boardradar.app.data.local.OpportunityEntity

/**
 * Fully offline filtering and sorting engine over cached Room opportunity records.
 */
object FilterEngine {

    fun apply(
        scored: List<RecommendationEngine.ScoredOpportunity>,
        filter: DiscoverFilterState,
        nowMillis: Long = System.currentTimeMillis()
    ): List<RecommendationEngine.ScoredOpportunity> {
        val q = filter.query.trim().lowercase()

        val filtered = scored.filter { item ->
            val opp = item.opportunity

            if (!filter.includeExpired && opp.verificationStatus == "EXPIRED") return@filter false
            if (!filter.includeNeedsReview && opp.verificationStatus == "NEEDS_REVIEW") return@filter false

            // Keyword search across title, organiser, description, board name, technologies, category
            if (q.isNotEmpty()) {
                val haystack = buildString {
                    append(opp.title).append(' ')
                    append(opp.organiser).append(' ')
                    append(opp.description).append(' ')
                    append(opp.category).append(' ')
                    append(opp.boardName.orEmpty()).append(' ')
                    append(opp.boardManufacturer.orEmpty()).append(' ')
                    append(opp.technologiesJson)
                }.lowercase()
                if (!q.split(" ").filter { it.isNotBlank() }.all { haystack.contains(it) }) {
                    return@filter false
                }
            }

            if (filter.categories.isNotEmpty() && opp.category !in filter.categories) {
                val extraCats = RecommendationEngine.parseStringList(opp.categoriesJson)
                if (extraCats.none { it in filter.categories }) return@filter false
            }

            if (filter.indiaEligibleOnly && opp.indiaEligibility != "ELIGIBLE") return@filter false
            if (filter.undergradEligibleOnly && opp.studentEligibility !in setOf("UNDERGRADUATE", "ALL_STUDENTS", "OPEN")) {
                return@filter false
            }
            if (filter.individualOnly) {
                val ts = opp.teamSize?.lowercase().orEmpty()
                if (!ts.contains("individual") && !ts.contains("1")) return@filter false
            }
            if (filter.teamAllowedOnly) {
                val ts = opp.teamSize?.lowercase().orEmpty()
                if (!ts.contains("team") && !ts.contains("2") && !ts.contains("3") && !ts.contains("4") && !ts.contains("5")) {
                    return@filter false
                }
            }
            if (filter.freeEntryOnly && opp.isFreeEntry != true) return@filter false
            if (filter.freeHardwareOnly && opp.hardwareSupportType !in setOf("DIRECT_FREE", "FREE_AFTER_SELECTION")) {
                return@filter false
            }
            if (filter.purchaseRebateOnly && opp.hardwareSupportType != "PURCHASE_REBATE") return@filter false
            if (filter.prizeOnly && opp.hardwareSupportType != "HARDWARE_PRIZE_ONLY") return@filter false
            if (filter.internationalShippingOnly) {
                val ship = opp.shippingConditions?.lowercase().orEmpty()
                if (!ship.contains("international") && !ship.contains("global") && !ship.contains("worldwide") && !ship.contains("india")) {
                    return@filter false
                }
            }
            if (filter.cashPrizeOnly) {
                val p = opp.prizes?.lowercase().orEmpty()
                val hasCash = (opp.prizeValueUsd ?: 0.0) > 0.0 || p.contains("$") || p.contains("₹") || p.contains("€") || p.contains("cash") || p.contains("inr") || p.contains("usd")
                if (!hasCash) return@filter false
            }
            if (filter.eventFormat != null && !opp.eventFormat.equals(filter.eventFormat, ignoreCase = true)) {
                return@filter false
            }
            if (filter.maxDaysUntilDeadline != null) {
                val days = DateTimeUtils.daysRemaining(opp.applicationDeadlineEpoch, nowMillis)
                if (days == null || days < 0 || days > filter.maxDaysUntilDeadline) return@filter false
            }

            true
        }

        return when (filter.sortOption) {
            SortOption.BEST_MATCH -> filtered.sortedByDescending { it.score }
            SortOption.DEADLINE_SOONEST -> filtered.sortedBy {
                val ep = it.opportunity.applicationDeadlineEpoch
                if (ep == null || ep < nowMillis) Long.MAX_VALUE else ep
            }
            SortOption.FREE_HARDWARE_FIRST -> filtered.sortedWith(
                compareBy<RecommendationEngine.ScoredOpportunity> {
                    HardwareSupportType.from(it.opportunity.hardwareSupportType).priorityRank
                }.thenByDescending { it.score }
            )
            SortOption.HIGHEST_PRIZE -> filtered.sortedByDescending {
                it.opportunity.prizeValueUsd ?: -1.0
            }
            SortOption.NEWEST -> filtered.sortedByDescending {
                it.opportunity.firstDiscovered
            }
        }
    }
}
