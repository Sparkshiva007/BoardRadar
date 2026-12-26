package com.boardradar.app

import com.boardradar.app.data.local.OpportunityEntity
import com.boardradar.app.domain.DiscoverFilterState
import com.boardradar.app.domain.FilterEngine
import com.boardradar.app.domain.RecommendationEngine
import com.boardradar.app.domain.SortOption
import com.boardradar.app.domain.TaskScheduleGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FilterAndTaskTest {

    private val a = OpportunityEntity(
        id = "a", title = "STM32 Edge Contest", organiser = "ST",
        description = "IoT node", category = "Embedded Systems",
        technologiesJson = "[\"STM32\"]", officialUrl = "https://st.com",
        indiaEligibility = "ELIGIBLE", studentEligibility = "UNDERGRADUATE",
        hardwareSupportType = "DIRECT_FREE", isFreeEntry = true,
        prizeValueUsd = 2000.0, applicationDeadlineEpoch = 1_900_000_000_000L,
        verificationStatus = "VERIFIED", firstDiscovered = "2026-12-20"
    )
    private val b = OpportunityEntity(
        id = "b", title = "PCB Layout Contest", organiser = "PCBWay",
        description = "4-layer board", category = "PCB Design",
        technologiesJson = "[\"KiCad\"]", officialUrl = "https://pcbway.com",
        indiaEligibility = "UNKNOWN", studentEligibility = "ALL_STUDENTS",
        hardwareSupportType = "PURCHASE_REBATE", isFreeEntry = true,
        prizeValueUsd = 10000.0, applicationDeadlineEpoch = 1_850_000_000_000L,
        verificationStatus = "PARTIALLY_VERIFIED", firstDiscovered = "2026-12-25"
    )

    @Test
    fun filterEngineSupportsKeywordAndIndiaEligibilityAndSorting() {
        val scored = RecommendationEngine.scoreOpportunities(listOf(a, b), emptyList(), emptyMap(), emptySet(), true, false)

        val indiaOnly = FilterEngine.apply(scored, DiscoverFilterState(indiaEligibleOnly = true))
        assertEquals(listOf("a"), indiaOnly.map { it.opportunity.id })

        val byPrize = FilterEngine.apply(scored, DiscoverFilterState(sortOption = SortOption.HIGHEST_PRIZE))
        assertEquals(listOf("b", "a"), byPrize.map { it.opportunity.id })

        val searchKicad = FilterEngine.apply(scored, DiscoverFilterState(query = "kicad"))
        assertEquals(listOf("b"), searchKicad.map { it.opportunity.id })
    }

    @Test
    fun taskScheduleGeneratorScalesMilestonesChronologically() {
        val now = 1_798_000_000_000L
        val target = now + 30L * 86_400_000L
        val tasks = TaskScheduleGenerator.generateSuggestedTasks(
            opportunity = b.copy(submissionDeadlineEpoch = target),
            milestones = emptyList(),
            nowMillis = now
        )
        assertTrue(tasks.size >= 6)
        assertTrue(tasks.all { it.state == "PENDING" && it.isSuggested })
        assertTrue(tasks.zipWithNext().all { (t1, t2) -> (t1.dueDateEpoch ?: 0L) <= (t2.dueDateEpoch ?: 0L) })
        assertTrue(tasks.last().dueDateEpoch!! < target)
    }
}
