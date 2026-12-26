package com.boardradar.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class OpportunityFeedEnvelope(
    @SerialName("schema_version") val schemaVersion: Int = 2,
    @SerialName("generated_at") val generatedAt: String = "",
    @SerialName("is_sample_data") val isSampleData: Boolean = false,
    val opportunities: List<RemoteOpportunity> = emptyList(),
    val sources: List<RemoteSource> = emptyList()
)

@Serializable
data class RemoteOpportunity(
    val id: String,
    val title: String,
    val organiser: String,
    val description: String = "",
    @SerialName("logo_url") val logoUrl: String? = null,
    val category: String = "Embedded Systems",
    val categories: List<String> = emptyList(),
    val technologies: List<String> = emptyList(),
    @SerialName("official_url") val officialUrl: String,
    @SerialName("application_url") val applicationUrl: String? = null,
    @SerialName("rules_url") val rulesUrl: String? = null,
    @SerialName("results_url") val resultsUrl: String? = null,
    @SerialName("announcements_url") val announcementsUrl: String? = null,
    val eligibility: String? = null,
    @SerialName("india_eligibility") val indiaEligibility: String = "UNKNOWN",
    @SerialName("student_eligibility") val studentEligibility: String = "UNKNOWN",
    @SerialName("team_size") val teamSize: String? = null,
    @SerialName("application_deadline") val applicationDeadline: String? = null,
    @SerialName("application_timezone") val applicationTimezone: String? = null,
    @SerialName("submission_deadline") val submissionDeadline: String? = null,
    @SerialName("submission_timezone") val submissionTimezone: String? = null,
    val prizes: String? = null,
    @SerialName("prize_value_usd") val prizeValueUsd: Double? = null,
    @SerialName("hardware_support_type") val hardwareSupportType: String = "UNKNOWN",
    @SerialName("hardware_details") val hardwareDetails: String? = null,
    @SerialName("board_manufacturer") val boardManufacturer: String? = null,
    @SerialName("board_name") val boardName: String? = null,
    @SerialName("board_count_disclosed") val boardCountDisclosed: Int? = null,
    @SerialName("purchase_required") val purchaseRequired: Boolean? = null,
    @SerialName("rebate_conditions") val rebateConditions: String? = null,
    @SerialName("shipping_conditions") val shippingConditions: String? = null,
    @SerialName("customs_conditions") val customsConditions: String? = null,
    @SerialName("entry_fee") val entryFee: String? = null,
    @SerialName("is_free_entry") val isFreeEntry: Boolean? = null,
    @SerialName("project_requirements") val projectRequirements: String? = null,
    @SerialName("selection_process") val selectionProcess: String? = null,
    @SerialName("event_format") val eventFormat: String? = null,
    @SerialName("final_location") val finalLocation: String? = null,
    @SerialName("travel_requirements") val travelRequirements: String? = null,
    @SerialName("verification_status") val verificationStatus: String = "NEEDS_REVIEW",
    @SerialName("verification_reason") val verificationReason: String? = null,
    @SerialName("confidence_score") val confidenceScore: Float = 0.0f,
    val evidence: List<String> = emptyList(),
    @SerialName("conflict_flags") val conflictFlags: List<String> = emptyList(),
    @SerialName("first_discovered") val firstDiscovered: String = "",
    @SerialName("last_verified") val lastVerified: String? = null,
    val status: String = "UNVERIFIED_SEED",
    @SerialName("is_sample_data") val isSampleData: Boolean = false,
    @SerialName("source_name") val sourceName: String? = null,
    val milestones: List<RemoteMilestone> = emptyList()
)

@Serializable
data class RemoteMilestone(
    val id: String,
    val title: String,
    @SerialName("milestone_type") val milestoneType: String = "APPLICATION",
    @SerialName("date_iso") val dateIso: String,
    val timezone: String? = null,
    @SerialName("source_url") val sourceUrl: String? = null,
    val evidence: String? = null,
    @SerialName("confidence_score") val confidenceScore: Float = 0.5f,
    @SerialName("last_verified") val lastVerified: String? = null,
    @SerialName("is_verified") val isVerified: Boolean = false
)

@Serializable
data class RemoteSource(
    @SerialName("source_id") val sourceId: String,
    val name: String,
    val url: String,
    @SerialName("source_type") val sourceType: String = "HTML",
    @SerialName("last_status") val lastStatus: String = "OK",
    @SerialName("item_count") val itemCount: Int = 0
)

@Serializable
data class AnnouncementsFeedEnvelope(
    @SerialName("generated_at") val generatedAt: String = "",
    @SerialName("is_sample_data") val isSampleData: Boolean = false,
    val announcements: List<RemoteAnnouncement> = emptyList()
)

@Serializable
data class RemoteAnnouncement(
    val id: String,
    @SerialName("opportunity_id") val opportunityId: String,
    val title: String,
    val summary: String,
    @SerialName("announcement_type") val announcementType: String = "GENERAL",
    @SerialName("source_url") val sourceUrl: String,
    @SerialName("evidence_snippet") val evidenceSnippet: String? = null,
    @SerialName("published_at_iso") val publishedAtIso: String? = null,
    @SerialName("raw_text_for_matching") val rawTextForMatching: String? = null,
    @SerialName("is_complete_list") val isCompleteList: Boolean = false
)
