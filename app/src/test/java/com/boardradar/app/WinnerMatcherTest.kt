package com.boardradar.app

import com.boardradar.app.data.local.AnnouncementEntity
import com.boardradar.app.data.local.TrackerRecordEntity
import com.boardradar.app.domain.WinnerMatcher
import org.junit.Assert.assertEquals
import org.junit.Test

class WinnerMatcherTest {

    private val tracker = TrackerRecordEntity(
        opportunityId = "c1",
        teamName = "CircuitPulse SSN",
        projectName = "EdgeFaultSense",
        applicationCode = "BR-2027-409"
    )

    @Test
    fun confirmsWinOnlyWithExactWinnerContext() {
        val ann = AnnouncementEntity(
            id = "a1",
            opportunityId = "c1",
            title = "Official Winners Announced",
            summary = "Congratulations! 1st place grand prize winner: CircuitPulse SSN for EdgeFaultSense.",
            announcementType = "WINNER_LIST",
            sourceUrl = "https://example.org/results"
        )
        assertEquals("CONFIRMED_WIN", WinnerMatcher.evaluate(ann, tracker).matchStatus)
    }

    @Test
    fun marksAmbiguousMatchAsPossibleMatchNotConfirmedWin() {
        val ann = AnnouncementEntity(
            id = "a2",
            opportunityId = "c1",
            title = "Community Spotlight",
            summary = "Thanks to CircuitPulse SSN for submitting a project photo!",
            announcementType = "GENERAL",
            sourceUrl = "https://example.org/blog"
        )
        assertEquals("POSSIBLE_MATCH", WinnerMatcher.evaluate(ann, tracker).matchStatus)
    }

    @Test
    fun confirmsShortlistSeparately() {
        val ann = AnnouncementEntity(
            id = "a3",
            opportunityId = "c1",
            title = "Finalist Shortlist Published",
            summary = "Shortlisted application IDs advancing to prototyping: BR-2027-409, BR-2027-512.",
            announcementType = "SHORTLIST",
            sourceUrl = "https://example.org/shortlist"
        )
        assertEquals("CONFIRMED_SHORTLIST", WinnerMatcher.evaluate(ann, tracker).matchStatus)
    }

    @Test
    fun ignoresUnmatchedAnnouncements() {
        val ann = AnnouncementEntity(
            id = "a4",
            opportunityId = "c1",
            title = "Official Winners Announced",
            summary = "1st place winner: Team NovaTech.",
            announcementType = "WINNER_LIST",
            sourceUrl = "https://example.org/results"
        )
        assertEquals("NONE", WinnerMatcher.evaluate(ann, tracker).matchStatus)
    }
}
