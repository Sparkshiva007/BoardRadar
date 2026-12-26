package com.boardradar.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Public competition record. Strictly separated from private user tracker data.
 * Null means unknown / not officially disclosed — never fabricate defaults.
 */
@Entity(
    tableName = "opportunities",
    indices = [
        Index(value = ["category"]),
        Index(value = ["verificationStatus"]),
        Index(value = ["hardwareSupportType"]),
        Index(value = ["applicationDeadlineEpoch"]),
        Index(value = ["status"])
    ]
)
data class OpportunityEntity(
    @PrimaryKey val id: String,
    val title: String,
    val organiser: String,
    val description: String,
    val logoUrl: String? = null,
    val category: String,
    val categoriesJson: String = "[]",
    val technologiesJson: String = "[]",
    val officialUrl: String,
    val applicationUrl: String? = null,
    val rulesUrl: String? = null,
    val resultsUrl: String? = null,
    val announcementsUrl: String? = null,
    val eligibility: String? = null,
    val indiaEligibility: String = "UNKNOWN",      // ELIGIBLE, LIKELY_UNCONFIRMED, UNKNOWN, EXCLUDED
    val studentEligibility: String = "UNKNOWN",    // UNDERGRADUATE, ALL_STUDENTS, OPEN, UNKNOWN
    val teamSize: String? = null,
    val applicationDeadline: String? = null,       // Raw ISO-8601
    val applicationTimezone: String? = null,       // Official timezone e.g. America/Los_Angeles
    val applicationDeadlineEpoch: Long? = null,
    val submissionDeadline: String? = null,
    val submissionTimezone: String? = null,
    val submissionDeadlineEpoch: Long? = null,
    val prizes: String? = null,
    val prizeValueUsd: Double? = null,             // Null if unquantified
    val hardwareSupportType: String = "UNKNOWN",   // DIRECT_FREE, FREE_AFTER_SELECTION, PURCHASE_REBATE, WAITLIST, SELECTIVE_ASSISTANCE, HARDWARE_PRIZE_ONLY, NONE, UNKNOWN
    val hardwareDetails: String? = null,
    val boardManufacturer: String? = null,
    val boardName: String? = null,
    val boardCountDisclosed: Int? = null,
    val purchaseRequired: Boolean? = null,
    val rebateConditions: String? = null,
    val shippingConditions: String? = null,
    val customsConditions: String? = null,
    val entryFee: String? = null,                  // Null if unknown; "Free" only when confirmed
    val isFreeEntry: Boolean? = null,
    val projectRequirements: String? = null,
    val selectionProcess: String? = null,
    val eventFormat: String? = null,               // ONLINE, OFFLINE, HYBRID, UNKNOWN
    val finalLocation: String? = null,
    val travelRequirements: String? = null,
    val verificationStatus: String = "NEEDS_REVIEW", // VERIFIED, PARTIALLY_VERIFIED, NEEDS_REVIEW, EXPIRED
    val verificationReason: String? = null,
    val confidenceScore: Float = 0.0f,
    val evidenceJson: String = "[]",
    val conflictFlagsJson: String = "[]",
    val firstDiscovered: String,
    val lastVerified: String? = null,
    val status: String = "OPEN",                   // OPEN, UPCOMING, CLOSING_SOON, EXPIRED, UNVERIFIED_SEED
    val isSampleData: Boolean = false,
    val sourceName: String? = null
)

/**
 * Separate dated milestones for each competition (registration, abstract, hardware shipment, finale, results).
 */
@Entity(
    tableName = "milestones",
    foreignKeys = [
        ForeignKey(
            entity = OpportunityEntity::class,
            parentColumns = ["id"],
            childColumns = ["opportunityId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("opportunityId"), Index("dateEpoch")]
)
data class MilestoneEntity(
    @PrimaryKey val id: String,
    val opportunityId: String,
    val title: String,
    val milestoneType: String,     // REGISTRATION_OPEN, REGISTRATION_CLOSE, APPLICATION, IDEA, ABSTRACT, PROPOSAL, PRELIMINARY_EVAL, SHORTLIST, PROTOTYPE, HARDWARE_SHIPMENT, REVIEW, MENTORING, FINAL_SUBMISSION, DEMO, FINALE, RESULTS, PRIZE_DISTRIBUTION
    val dateIso: String,
    val timezone: String? = null,
    val dateEpoch: Long? = null,
    val sourceUrl: String? = null,
    val evidence: String? = null,
    val confidenceScore: Float = 0.5f,
    val lastVerified: String? = null,
    val isVerified: Boolean = false
)

/**
 * Immutable history of official deadline changes — never silently overwrite deadlines.
 */
@Entity(
    tableName = "deadline_history",
    indices = [Index("opportunityId"), Index("detectedAtEpoch")]
)
data class DeadlineHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val opportunityId: String,
    val fieldName: String,         // application_deadline, submission_deadline, milestone:<id>
    val previousDateIso: String?,
    val previousTimezone: String?,
    val newDateIso: String?,
    val newTimezone: String?,
    val sourceUrl: String? = null,
    val evidence: String? = null,
    val detectedAtEpoch: Long = System.currentTimeMillis()
)

/**
 * Private user tracking record — NEVER synced to public hosting, NEVER overwritten by remote sync.
 */
@Entity(
    tableName = "tracker_records",
    indices = [Index("status"), Index("isBookmarked")]
)
data class TrackerRecordEntity(
    @PrimaryKey val opportunityId: String,
    val status: String = "DISCOVERED", // Full lifecycle: DISCOVERED, INTERESTED, PLANNING_TO_APPLY, APPLIED, APPLICATION_SUBMITTED, SHORTLISTED, SELECTED, BUILDING, FINAL_SUBMISSION, RESULTS_ANNOUNCED, WON, NOT_SELECTED, COMPLETED, IGNORED
    val isBookmarked: Boolean = false,
    val notes: String = "",
    val personalDeadlineEpoch: Long? = null,
    val appliedAtEpoch: Long? = null,
    val statusUpdatedAtEpoch: Long = System.currentTimeMillis(),
    val customStagesJson: String? = null,
    // Optional non-sensitive matching info for public winner/shortlist lists (stays local!)
    val teamName: String = "",
    val projectName: String = "",
    val applicationCode: String = "",
    val pendingApplyClickAtEpoch: Long? = null,
    val winnerCelebrationShown: Boolean = false,
    val resultEvidenceUrl: String? = null,
    val resultVerifiedAtEpoch: Long? = null
)

/**
 * Records explicit user clicks on "Apply / Visit Official Website" and confirmations.
 */
@Entity(
    tableName = "application_attempts",
    indices = [Index("opportunityId")]
)
data class ApplicationAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val opportunityId: String,
    val clickedUrl: String,
    val clickedAtEpoch: Long,
    val userResponse: String = "PENDING", // PENDING, APPLIED, NOT_YET, DECIDED_NOT_TO, REMIND_LATER
    val respondedAtEpoch: Long? = null
)

/**
 * Competition-specific project tasks and subtasks.
 */
@Entity(
    tableName = "tasks",
    indices = [Index("opportunityId"), Index("dueDateEpoch"), Index("state")]
)
data class TaskEntity(
    @PrimaryKey val id: String,
    val opportunityId: String,
    val title: String,
    val description: String = "",
    val dueDateEpoch: Long? = null,
    val priority: String = "MEDIUM",       // LOW, MEDIUM, HIGH, CRITICAL
    val state: String = "PENDING",         // PENDING, IN_PROGRESS, COMPLETED
    val parentTaskId: String? = null,
    val dependsOnTaskId: String? = null,
    val referenceLink: String? = null,
    val repeatRule: String = "NONE",       // NONE, DAILY, WEEKLY
    val isSuggested: Boolean = false,
    val reminderEnabled: Boolean = true,
    val createdAtEpoch: Long = System.currentTimeMillis(),
    val completedAtEpoch: Long? = null
)

/**
 * Official announcements, shortlist posts, deadline extensions, and results.
 */
@Entity(
    tableName = "announcements",
    indices = [Index("opportunityId"), Index("publishedAtEpoch"), Index("matchStatus")]
)
data class AnnouncementEntity(
    @PrimaryKey val id: String,
    val opportunityId: String,
    val title: String,
    val summary: String,
    val announcementType: String,   // DEADLINE_EXTENSION, RULE_CHANGE, SHORTLIST, INTERVIEW, FINALIST, WINNER_LIST, RESULTS, HARDWARE_UPDATE, GENERAL
    val sourceUrl: String,
    val evidenceSnippet: String? = null,
    val publishedAtIso: String? = null,
    val publishedAtEpoch: Long? = null,
    val detectedAtEpoch: Long = System.currentTimeMillis(),
    val rawTextForMatching: String? = null,
    val isCompleteList: Boolean = false,
    // Entity matching result evaluated locally against user's teamName/projectName/applicationCode
    val matchStatus: String = "NONE", // NONE, POSSIBLE_MATCH, CONFIRMED_WIN, CONFIRMED_SHORTLIST
    val matchReason: String? = null,
    val userVerifiedMatch: Boolean = false
)

/**
 * Persistent audit timeline for every competition.
 */
@Entity(
    tableName = "activity_events",
    indices = [Index("opportunityId"), Index("timestampEpoch")]
)
data class ActivityEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val opportunityId: String,
    val eventType: String, // DISCOVERED, VERIFIED, DEADLINE_CHANGED, APPLY_CLICKED, STATUS_CHANGED, NOTE_UPDATED, TASK_CREATED, TASK_COMPLETED, ANNOUNCEMENT_DETECTED, WINNER_MATCH, NOTIFICATION_SENT, USER_FEEDBACK
    val title: String,
    val details: String? = null,
    val evidenceUrl: String? = null,
    val timestampEpoch: Long = System.currentTimeMillis()
)

/**
 * Strictly local behavioral events driving the recommendation engine.
 * Never uploaded anywhere.
 */
@Entity(
    tableName = "user_behavior_events",
    indices = [Index("opportunityId"), Index("eventType"), Index("timestampEpoch")]
)
data class UserBehaviorEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val opportunityId: String,
    val eventType: String,   // OPEN, DWELL, SAVE, UNSAVE, SHARE, APPLY_CLICK, APPLIED, COMPLETE, IGNORE, MORE_LIKE_THIS, NOT_INTERESTED, NEVER_SHOW_CATEGORY, EXPLORE_CATEGORY
    val targetKey: String? = null, // e.g., category or tech tag
    val weightValue: Float = 1.0f,
    val durationMs: Long = 0L,
    val timestampEpoch: Long = System.currentTimeMillis()
)

/**
 * Aggregated local interest weights (recomputed incrementally with time decay).
 */
@Entity(tableName = "interest_weights")
data class InterestWeightEntity(
    @PrimaryKey val featureKey: String, // e.g., "cat:Embedded Systems", "tech:STM32", "hw:DIRECT_FREE", "fmt:ONLINE"
    val label: String,
    val featureType: String,            // CATEGORY, TECH, HARDWARE, FORMAT, ORGANISER
    val score: Float = 0f,
    val isBlocked: Boolean = false,     // "Never show this type again"
    val updatedAtEpoch: Long = System.currentTimeMillis()
)

/**
 * Deduplication log for local notifications so users never receive repeated alerts.
 */
@Entity(
    tableName = "notification_log",
    indices = [Index("dedupKey", unique = true)]
)
data class NotificationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dedupKey: String,
    val opportunityId: String?,
    val category: String,
    val title: String,
    val body: String,
    val sentAtEpoch: Long = System.currentTimeMillis()
)

/**
 * Tracks sync state & official source health.
 */
@Entity(tableName = "source_states")
data class SourceStateEntity(
    @PrimaryKey val sourceId: String,
    val name: String,
    val url: String,
    val sourceType: String,        // RSS, SITEMAP, HTML, JSON_FEED
    val isEnabled: Boolean = true,
    val lastCheckedEpoch: Long? = null,
    val lastStatus: String = "PENDING", // OK, UNCHANGED, ERROR, RATE_LIMITED, PENDING
    val itemCount: Int = 0
)
