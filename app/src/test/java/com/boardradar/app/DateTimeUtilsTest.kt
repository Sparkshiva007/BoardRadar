package com.boardradar.app

import com.boardradar.app.core.DateTimeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class DateTimeUtilsTest {

    @Test
    fun dualTimezoneConvertsUtcToIstCorrectly() {
        val display = DateTimeUtils.formatDualTimezone(
            isoString = "2027-01-15T12:00:00",
            officialTimezone = "UTC",
            targetTimezone = "Asia/Kolkata"
        )
        assertTrue(display.hasTimezoneMismatch)
        assertTrue(display.originalFormatted.contains("12:00 PM"))
        assertTrue(display.localFormatted.contains("05:30 PM"))
        assertTrue(display.localFormatted.contains("IST"))
    }

    @Test
    fun parseToEpochMillisHandlesAoEAndDateOnly() {
        val aoe = DateTimeUtils.parseToEpochMillis("2027-03-01", "AoE")
        val utc = DateTimeUtils.parseToEpochMillis("2027-03-01", "UTC")
        assertNotNull(aoe)
        assertNotNull(utc)
        // AoE is UTC-12, so end-of-day AoE is 12 hours AFTER end-of-day UTC
        assertEquals(12L * 3600L * 1000L, aoe!! - utc!!)
    }

    @Test
    fun quietHoursWrapAcrossMidnight() {
        val nightIst = Instant.parse("2026-12-26T18:00:00Z").toEpochMilli() // 23:30 IST
        val noonIst = Instant.parse("2026-12-26T06:30:00Z").toEpochMilli()  // 12:00 IST
        assertTrue(DateTimeUtils.isInQuietHours(nightIst, 22, 7))
        assertFalse(DateTimeUtils.isInQuietHours(noonIst, 22, 7))
    }

    @Test
    fun countdownLabelsHandlePastTodayAndFuture() {
        val now = Instant.parse("2026-12-26T10:00:00Z").toEpochMilli()
        assertEquals("Due today", DateTimeUtils.countdownLabel(now + 1000, now))
        assertEquals("1 day left", DateTimeUtils.countdownLabel(now + 24 * 3600_000L, now))
        assertTrue(DateTimeUtils.countdownLabel(now - 48 * 3600_000L, now).startsWith("Closed"))
    }
}
