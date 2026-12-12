package com.ys.clock.data

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.TextStyle
import java.util.Locale

/** All the little text/format helpers the UI needs, kept in one place. */
object Formats {

    fun time(hour: Int, minute: Int, is24: Boolean, seconds: Int? = null): String {
        val sb = StringBuilder()
        if (is24) {
            sb.append(hour.toString().padStart(2, '0'))
        } else {
            val h = if (hour % 12 == 0) 12 else hour % 12
            sb.append(h)
        }
        sb.append(':').append(minute.toString().padStart(2, '0'))
        if (seconds != null) sb.append(':').append(seconds.toString().padStart(2, '0'))
        return sb.toString()
    }

    fun period(hour: Int, is24: Boolean): String = if (is24) "" else if (hour < 12) "AM" else "PM"

    fun hourLabel(hour: Int, is24: Boolean): String =
        if (is24) hour.toString().padStart(2, '0') else (if (hour % 12 == 0) 12 else hour % 12).toString()

    fun minuteLabel(minute: Int): String = minute.toString().padStart(2, '0')

    /** "in 8 hr 12 min" / "in 42 min" for the next alarm banner. */
    fun untilText(target: Instant, now: Instant = Instant.now()): String {
        val d = Duration.between(now, target)
        if (d.isNegative) return "now"
        val hours = d.toHours()
        val minutes = d.toMinutes() % 60
        return when {
            hours > 0 && minutes > 0 -> "in $hours hr $minutes min"
            hours > 0 -> "in $hours hr"
            minutes > 0 -> "in $minutes min"
            else -> "in less than a minute"
        }
    }

    fun duration(ms: Long, showMillis: Boolean = false): String {
        val total = (ms / 1000).coerceAtLeast(0)
        val h = total / 3600
        val m = (total % 3600) / 60
        val s = total % 60
        val base = if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.US, "%02d:%02d", m, s)
        return if (showMillis) base + String.format(Locale.US, ".%02d", (ms % 1000) / 10) else base
    }

    fun stopwatch(ms: Long): String {
        val total = ms.coerceAtLeast(0)
        val h = total / 3_600_000
        val m = (total % 3_600_000) / 60_000
        val s = (total % 60_000) / 1000
        val cs = (total % 1000) / 10
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d.%02d", h, m, s, cs)
        else String.format(Locale.US, "%02d:%02d.%02d", m, s, cs)
    }

    /** "+3h", "-2h", "Same time" between two zones. */
    fun offsetText(zone: ZoneId, home: ZoneId, at: Instant = Instant.now()): String {
        val other = at.atZone(zone).offset.totalSeconds
        val base = at.atZone(home).offset.totalSeconds
        val diffMinutes = (other - base) / 60
        if (diffMinutes == 0) return "Same time"
        val sign = if (diffMinutes > 0) "+" else "-"
        val abs = kotlin.math.abs(diffMinutes)
        val h = abs / 60
        val m = abs % 60
        return if (m == 0) "$sign${h}h" else "$sign${h}h ${m}m"
    }

    /** "Today" / "Tomorrow" / "Yesterday" / weekday name for a zone's local date. */
    fun dayRelation(zone: ZoneId, home: ZoneId, at: Instant = Instant.now()): String {
        val a: LocalDate = at.atZone(zone).toLocalDate()
        val b: LocalDate = at.atZone(home).toLocalDate()
        return when (a.toEpochDay() - b.toEpochDay()) {
            0L -> "Today"
            1L -> "Tomorrow"
            -1L -> "Yesterday"
            else -> a.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
        }
    }

    fun zoneTime(zone: ZoneId, at: Instant = Instant.now()): ZonedDateTime = at.atZone(zone)

    fun greeting(now: ZonedDateTime = ZonedDateTime.now()): String = when (now.hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..21 -> "Good evening"
        else -> "Good night"
    }

    fun fullDate(now: ZonedDateTime = ZonedDateTime.now()): String =
        "${now.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)}, " +
            "${now.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)} ${now.dayOfMonth}"

    fun shortDate(now: ZonedDateTime = ZonedDateTime.now()): String =
        "${now.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)} ${now.dayOfMonth} " +
            now.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)

    fun weekday(now: ZonedDateTime = ZonedDateTime.now()): String =
        now.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)

    fun dayMonth(now: ZonedDateTime = ZonedDateTime.now()): String =
        "${now.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)} ${now.dayOfMonth}"

    fun snoozeLabel(minutes: Int): String = "$minutes min"
}
