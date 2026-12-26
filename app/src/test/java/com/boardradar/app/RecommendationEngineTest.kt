package com.boardradar.app

import com.boardradar.app.data.local.OpportunityEntity
import com.boardradar.app.data.local.TrackerRecordEntity
import com.boardradar.app.data.local.UserBehaviorEventEntity
import com.boardradar.app.domain.RecommendationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecommendationEngineTest {

    private val pcbOpp = OpportunityEntity(
        id = "o1",
        title = "KiCad Power PCB Challenge",
        organiser = "OpenPCB",
        description = "Design a GaN converter PCB",
        category = "PCB Design",
        technologiesJson = "[\"KiCad\",\"BMS\"]",
        officialUrl = "https://example.org/pcb",
        indiaEligibility = "ELIGIBLE",
        studentEligibility = "UNDERGRADUATE",
        hardwareSupportType = "FREE_AFTER_SELECTION",
        verificationStatus = "VERIFIED",
        firstDiscovered = "2026-12-01"
    )

    private val rfOpp = OpportunityEntity(
        id = "o2",
        title = "Antenna Array Contest",
        organiser = "RFLab",
        description = "Microwave design",
        category = "RF & Instrumentation",
        technologiesJson = "[\"SDR\"]",
        officialUrl = "https://example.org/rf",
        indiaEligibility = "ELIGIBLE",
        studentEligibility = "UNDERGRADUATE",
        hardwareSupportType = "NONE",
        verificationStatus = "VERIFIED",
        firstDiscovered = "2026-12-01"
    )

    @Test
    fun behavioralSignalsBoostMatchingCategoryAndBlockMuted() {
        val now = System.currentTimeMillis()
        val events = listOf(
            UserBehaviorEventEntity(opportunityId = "o1", eventType = "APPLIED", timestampEpoch = now),
            UserBehaviorEventEntity(opportunityId = "o1", eventType = "MORE_LIKE_THIS", timestampEpoch = now),
            UserBehaviorEventEntity(opportunityId = "o2", eventType = "NEVER_SHOW_CATEGORY", targetKey = "RF & Instrumentation", timestampEpoch = now)
        )
        val weights = RecommendationEngine.recomputeWeights(
            events = events,
            opportunitiesById = mapOf("o1" to pcbOpp, "o2" to rfOpp),
            existingWeights = emptyMap(),
            nowMillis = now
        )
        val scored = RecommendationEngine.scoreOpportunities(
            opportunities = listOf(rfOpp, pcbOpp),
            weights = weights,
            trackerMap = emptyMap(),
            preferredCategories = emptySet(),
            freeHardwarePriority = true,
            personalisationEnabled = true
        )
        assertEquals("o1", scored.first().opportunity.id)
        assertTrue(scored.first().primaryReason.contains("engaged", ignoreCase = true) || scored.first().primaryReason.contains("PCB"))
        assertTrue(scored.first { it.opportunity.id == "o2" }.isBlocked)
    }

    @Test
    fun ignoredAndExcludedOpportunitiesRankLow() {
        val excluded = rfOpp.copy(id = "o3", indiaEligibility = "EXCLUDED")
        val scored = RecommendationEngine.scoreOpportunities(
            opportunities = listOf(excluded, pcbOpp),
            weights = emptyList(),
            trackerMap = mapOf("o3" to TrackerRecordEntity(opportunityId = "o3", status = "IGNORED")),
            preferredCategories = setOf("PCB Design"),
            freeHardwarePriority = true,
            personalisationEnabled = true
        )
        assertEquals("o1", scored.first().opportunity.id)
        assertTrue(scored.last().score < 0f)
    }
}
