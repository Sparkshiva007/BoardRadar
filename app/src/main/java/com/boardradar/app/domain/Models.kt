package com.boardradar.app.domain

enum class VerificationStatus(val label: String) {
    VERIFIED("VERIFIED"),
    PARTIALLY_VERIFIED("PARTIALLY VERIFIED"),
    NEEDS_REVIEW("NEEDS REVIEW"),
    EXPIRED("EXPIRED");

    companion object {
        fun from(raw: String?): VerificationStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NEEDS_REVIEW
    }
}

enum class IndiaEligibility(val label: String) {
    ELIGIBLE("India Eligible"),
    LIKELY_UNCONFIRMED("Global (Unconfirmed)"),
    UNKNOWN("Unconfirmed"),
    EXCLUDED("Excludes India");

    companion object {
        fun from(raw: String?): IndiaEligibility =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UNKNOWN
    }
}

enum class HardwareSupportType(val label: String, val shortLabel: String, val priorityRank: Int) {
    DIRECT_FREE("Free Board Shipped Directly", "Direct Free Board", 1),
    FREE_AFTER_SELECTION("Free Board After Selection", "Free on Selection", 2),
    PURCHASE_REBATE("Purchase-First Reimbursement", "Rebate / Purchase-First", 3),
    WAITLIST("Hardware Waitlist", "Waitlist", 4),
    SELECTIVE_ASSISTANCE("Selective Hardware Assistance", "Selective Aid", 5),
    HARDWARE_PRIZE_ONLY("Hardware Prize Only", "Prize Only", 6),
    NONE("No Hardware Provided", "No Hardware", 7),
    UNKNOWN("Hardware Support Unconfirmed", "Unconfirmed", 8);

    val isHardwareListing: Boolean
        get() = priorityRank <= 6

    companion object {
        fun from(raw: String?): HardwareSupportType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UNKNOWN
    }
}

enum class LifecycleStage(val label: String, val isAppliedOrLater: Boolean) {
    DISCOVERED("Discovered", false),
    INTERESTED("Interested", false),
    PLANNING_TO_APPLY("Planning to Apply", false),
    APPLIED("Applied", true),
    APPLICATION_SUBMITTED("Application Submitted", true),
    SHORTLISTED("Shortlisted", true),
    SELECTED("Selected", true),
    BUILDING("Building Project", true),
    FINAL_SUBMISSION("Final Submission", true),
    RESULTS_ANNOUNCED("Results Announced", true),
    WON("Won", true),
    NOT_SELECTED("Not Selected", true),
    COMPLETED("Completed", true),
    IGNORED("Ignored", false);

    companion object {
        val visibleTrackerStages: List<LifecycleStage> = listOf(
            INTERESTED,
            PLANNING_TO_APPLY,
            APPLIED,
            APPLICATION_SUBMITTED,
            SHORTLISTED,
            SELECTED,
            BUILDING,
            FINAL_SUBMISSION,
            RESULTS_ANNOUNCED,
            WON,
            NOT_SELECTED,
            COMPLETED,
            IGNORED
        )

        fun from(raw: String?): LifecycleStage =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DISCOVERED
    }
}

enum class SortOption(val label: String) {
    BEST_MATCH("Best match"),
    DEADLINE_SOONEST("Deadline approaching"),
    FREE_HARDWARE_FIRST("Free hardware first"),
    HIGHEST_PRIZE("Highest prize"),
    NEWEST("Newest discovered")
}

data class DiscoverFilterState(
    val query: String = "",
    val categories: Set<String> = emptySet(),
    val indiaEligibleOnly: Boolean = false,
    val undergradEligibleOnly: Boolean = false,
    val individualOnly: Boolean = false,
    val teamAllowedOnly: Boolean = false,
    val freeEntryOnly: Boolean = false,
    val freeHardwareOnly: Boolean = false,
    val purchaseRebateOnly: Boolean = false,
    val prizeOnly: Boolean = false,
    val internationalShippingOnly: Boolean = false,
    val cashPrizeOnly: Boolean = false,
    val eventFormat: String? = null,      // ONLINE, OFFLINE, HYBRID
    val maxDaysUntilDeadline: Int? = null, // 7, 14, 30, 90
    val includeExpired: Boolean = false,
    val includeNeedsReview: Boolean = true,
    val sortOption: SortOption = SortOption.BEST_MATCH
) {
    val activeCount: Int
        get() = listOf(
            categories.isNotEmpty(),
            indiaEligibleOnly,
            undergradEligibleOnly,
            individualOnly,
            teamAllowedOnly,
            freeEntryOnly,
            freeHardwareOnly,
            purchaseRebateOnly,
            prizeOnly,
            internationalShippingOnly,
            cashPrizeOnly,
            eventFormat != null,
            maxDaysUntilDeadline != null,
            !includeNeedsReview,
            includeExpired
        ).count { it }
}

val ALL_HARDWARE_CATEGORIES: List<String> = listOf(
    "Semiconductor",
    "Embedded Systems",
    "IoT & AIoT",
    "Robotics",
    "PCB Design",
    "Analog & Power",
    "RF & Instrumentation",
    "Sensors & Automation",
    "Edge AI & TinyML",
    "Maker & Open Hardware"
)
