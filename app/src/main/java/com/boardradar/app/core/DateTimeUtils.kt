package com.boardradar.app.core

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

/**
 * Timezone-preserving date/time utilities.
 * Always keeps the organiser's official timezone alongside Asia/Kolkata (IST) display.
 */
object DateTimeUtils {
    val IST: ZoneId = ZoneId.of("Asia/Kolkata")

    private val displayDateFmt = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)
    private val displayDateTimeFmt = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a", Locale.ENGLISH)
    private val shortMonthDayFmt = DateTimeFormatter.ofPattern("MMM dd", Locale.ENGLISH)
    private val dayHeaderFmt = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH)
    private val timeOnlyFmt = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH)

    private val knownTimezoneAliases = mapOf(
        "IST" to "Asia/Kolkata",
        "UTC" to "UTC",
        "GMT" to "UTC",
        "EST" to "America/New_York",
        "EDT" to "America/New_York",
        "PST" to "America/Los_Angeles",
        "PDT" to "America/Los_Angeles",
        "CST" to "America/Chicago",
        "CDT" to "America/Chicago",
        "CET" to "Europe/Berlin",
        "CEST" to "Europe/Berlin",
        "JST" to "Asia/Tokyo",
        "KST" to "Asia/Seoul",
        "SGT" to "Asia/Singapore",
        "AOE" to "Etc/GMT+12"
    )

    fun resolveZoneId(timezone: String?): ZoneId {
        if (timezone.isNullOrBlank()) return IST
        val normalized = timezone.trim()
        knownTimezoneAliases[normalized.uppercase(Locale.ENGLISH)]?.let { alias ->
            return runCatching { ZoneId.of(alias) }.getOrDefault(IST)
        }
        return runCatching { ZoneId.of(normalized) }.getOrDefault(IST)
    }

    /**
     * Parses an ISO-8601 instant, zoned datetime, offset datetime, or date-only string
     * using the supplied official timezone (or UTC when unspecified).
     */
    fun parseToEpochMillis(isoString: String?, officialTimezone: String? = null): Long? {
        if (isoString.isNullOrBlank()) return null
        val trimmed = isoString.trim()
        return try {
            Instant.parse(trimmed).toEpochMilli()
        } catch (_: DateTimeParseException) {
            try {
                ZonedDateTime.parse(trimmed).toInstant().toEpochMilli()
            } catch (_: DateTimeParseException) {
                try {
                    val zone = resolveZoneId(officialTimezone ?: "UTC")
                    LocalDateTime.parse(trimmed).atZone(zone).toInstant().toEpochMilli()
                } catch (_: DateTimeParseException) {
                    try {
                        val zone = resolveZoneId(officialTimezone ?: "UTC")
                        LocalDate.parse(trimmed).atTime(23, 59, 59).atZone(zone).toInstant().toEpochMilli()
                    } catch (_: DateTimeParseException) {
                        null
                    }
                }
            }
        }
    }

    fun formatDualTimezone(
        isoString: String?,
        officialTimezone: String?,
        targetTimezone: String = "Asia/Kolkata"
    ): DualTimeDisplay {
        if (isoString.isNullOrBlank()) {
            return DualTimeDisplay(
                originalFormatted = "Not announced",
                localFormatted = "Not announced",
                hasTimezoneMismatch = false
            )
        }
        val millis = parseToEpochMillis(isoString, officialTimezone)
            ?: return DualTimeDisplay(
                originalFormatted = isoString,
                localFormatted = "Unverified format",
                hasTimezoneMismatch = false
            )
        val isDateOnly = isoString.trim().length == 10
        val instant = Instant.ofEpochMilli(millis)
        val officialZone = resolveZoneId(officialTimezone ?: "UTC")
        val localZone = resolveZoneId(targetTimezone)
        val officialZdt = instant.atZone(officialZone)
        val localZdt = instant.atZone(localZone)

        val fmt = if (isDateOnly) displayDateFmt else displayDateTimeFmt
        val tzLabel = if (officialTimezone.isNullOrBlank()) "TZ unconfirmed" else officialTimezone
        val localLabel = if (localZone == IST) "IST" else localZone.id

        return DualTimeDisplay(
            originalFormatted = "${officialZdt.format(fmt)} ($tzLabel)",
            localFormatted = "${localZdt.format(fmt)} ($localLabel)",
            hasTimezoneMismatch = officialZone.rules.getOffset(instant) != localZone.rules.getOffset(instant)
        )
    }

    fun formatEpochIst(millis: Long?, includeTime: Boolean = false): String {
        if (millis == null) return "TBA"
        val zdt = Instant.ofEpochMilli(millis).atZone(IST)
        return zdt.format(if (includeTime) displayDateTimeFmt else displayDateFmt)
    }

    fun formatEpochShort(millis: Long?): String {
        if (millis == null) return "TBA"
        return Instant.ofEpochMilli(millis).atZone(IST).format(shortMonthDayFmt)
    }

    fun formatTodayHeader(nowMillis: Long = System.currentTimeMillis()): String {
        return Instant.ofEpochMilli(nowMillis).atZone(IST).format(dayHeaderFmt)
    }

    fun formatTime(millis: Long): String {
        return Instant.ofEpochMilli(millis).atZone(IST).format(timeOnlyFmt)
    }

    fun daysRemaining(targetMillis: Long?, nowMillis: Long = System.currentTimeMillis()): Long? {
        if (targetMillis == null) return null
        val diff = Duration.ofMillis(targetMillis - nowMillis)
        return if (diff.isNegative) {
            -((-diff.toHours()) / 24 + if ((-diff.toHours()) % 24 > 0) 1 else 0)
        } else {
            diff.toHours() / 24 + if (diff.toHours() % 24 > 0) 1 else 0
        }
    }

    fun countdownLabel(targetMillis: Long?, nowMillis: Long = System.currentTimeMillis()): String {
        val days = daysRemaining(targetMillis, nowMillis) ?: return "Deadline TBA"
        return when {
            days < 0 -> "Closed ${-days}d ago"
            days == 0L -> "Due today"
            days == 1L -> "1 day left"
            days <= 30 -> "$days days left"
            else -> "${days / 30}mo ${days % 30}d left"
        }
    }

    fun isInQuietHours(
        nowMillis: Long,
        quietStartHour: Int,
        quietEndHour: Int,
        zoneId: ZoneId = IST
    ): Boolean {
        val hour = Instant.ofEpochMilli(nowMillis).atZone(zoneId).hour
        return if (quietStartHour == quietEndHour) {
            false
        } else if (quietStartHour < quietEndHour) {
            hour in quietStartHour until quietEndHour
        } else {
            hour >= quietStartHour || hour < quietEndHour
        }
    }

    fun greetingForNow(nowMillis: Long = System.currentTimeMillis()): String {
        val hour = Instant.ofEpochMilli(nowMillis).atZone(IST).hour
        return when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Late-night lab session"
        }
    }

    data class DualTimeDisplay(
        val originalFormatted: String,
        val localFormatted: String,
        val hasTimezoneMismatch: Boolean
    )
}
