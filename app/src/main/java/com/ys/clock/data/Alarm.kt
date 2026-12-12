package com.ys.clock.data

import org.json.JSONObject
import java.time.DayOfWeek
import java.time.ZonedDateTime
import java.time.format.TextStyle
import java.util.Locale

/**
 * A repeating or one-shot alarm.
 *
 * [days] is a bit mask where bit 0 is Monday and bit 6 is Sunday, which matches
 * [java.time.DayOfWeek.getValue] minus one.
 */
data class Alarm(
    val id: Long,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean = true,
    val label: String = "",
    val days: Int = 0,
    val vibrate: Boolean = true,
    val ringtone: String? = null,
    val snooze: Boolean = true,
    val snoozeMinutes: Int = 10,
    val ramp: Boolean = true,
    val deleteAfterUse: Boolean = false,
    /** Epoch millis of a pending snooze, if the user snoozed this alarm. */
    val snoozeUntil: Long = 0L,
) {
    val repeating: Boolean get() = days != 0

    fun daySet(): Set<DayOfWeek> = DayOfWeek.entries.filter { (days shr (it.value - 1)) and 1 == 1 }.toSet()

    fun nextTrigger(now: ZonedDateTime): ZonedDateTime {
        var candidate = now.toLocalDate().atTime(hour, minute).atZone(now.zone)
        if (!candidate.isAfter(now)) candidate = candidate.plusDays(1)
        if (!repeating) return candidate
        repeat(8) {
            val bit = candidate.dayOfWeek.value - 1
            if ((days shr bit) and 1 == 1) return candidate
            candidate = candidate.plusDays(1)
        }
        return candidate
    }

    /** Next moment this alarm should ring, honouring a pending snooze. */
    fun nextRing(now: ZonedDateTime): ZonedDateTime {
        val snooze = snoozeUntil
        if (snooze > now.toInstant().toEpochMilli()) {
            return java.time.Instant.ofEpochMilli(snooze).atZone(now.zone)
        }
        return nextTrigger(now)
    }

    // ---- state transitions -------------------------------------------------
    // Pure functions, so the ringing / snooze / dismiss rules live in one place
    // and can be checked without Android. Returning null means "delete this row".

    /**
     * The alarm started ringing.
     *
     * A repeating alarm stays armed and simply drops its stale snooze time. A
     * one-shot alarm is switched off so it cannot ring again tomorrow - but it is
     * kept, not deleted, because the user may still snooze it and the snooze has
     * to find the row.
     */
    fun afterFired(): Alarm? =
        if (repeating) copy(snoozeUntil = 0L) else copy(enabled = false, snoozeUntil = 0L)

    /**
     * The user snoozed it: armed again, ringing [minutes] after [nowMs].
     *
     * `enabled = true` is the whole point. A one-shot alarm is off while it
     * rings, so without this the row stays disabled, the scheduler skips it, and
     * the snooze is silently dropped.
     */
    fun afterSnooze(minutes: Int, nowMs: Long): Alarm =
        copy(enabled = true, snoozeUntil = nowMs + minutes * 60_000L)

    /** The user dismissed it: this occurrence is over. */
    fun afterDismiss(): Alarm? = when {
        deleteAfterUse -> null
        repeating -> copy(snoozeUntil = 0L)
        else -> copy(enabled = false, snoozeUntil = 0L)
    }

    /**
     * Applies an edit to [this] (the stored alarm), returning the row to save.
     *
     * A pending snooze belongs to the schedule it was set for. If the user
     * changes the time or the repeat days, that snooze has to go: [nextRing]
     * checks it first, so a leftover snooze would keep returning the old
     * instant and the new time would look like it never took effect - the
     * alarm would still say "snoozed" and still ring at the snoozed minute.
     * Editing the label, sound or switches leaves the snooze alone.
     */
    fun afterEdit(draft: Alarm): Alarm =
        if (snoozeUntil != 0L && !sameSchedule(draft)) draft.copy(snoozeUntil = 0L) else draft

    /** True when both describe the same schedule: same time and same repeat days. */
    fun sameSchedule(other: Alarm): Boolean =
        hour == other.hour && minute == other.minute && days == other.days

    fun repeatSummary(): String = when {
        days == 0 -> "Once"
        days == 0b1111111 -> "Every day"
        days == 0b0011111 -> "Weekdays"
        days == 0b1100000 -> "Weekends"
        else -> DayOfWeek.entries.filter { (days shr (it.value - 1)) and 1 == 1 }
            .joinToString(", ") { it.getDisplayName(TextStyle.SHORT, Locale.ENGLISH) }
    }

    fun withDays(day: DayOfWeek, on: Boolean): Alarm {
        val bit = 1 shl (day.value - 1)
        return copy(days = if (on) days or bit else days and bit.inv())
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("hour", hour); put("minute", minute)
        put("enabled", enabled); put("label", label); put("days", days)
        put("vibrate", vibrate); put("ringtone", ringtone ?: JSONObject.NULL)
        put("snooze", snooze); put("snoozeMinutes", snoozeMinutes); put("ramp", ramp)
        put("deleteAfterUse", deleteAfterUse); put("snoozeUntil", snoozeUntil)
    }

    companion object {
        fun fromJson(o: JSONObject) = Alarm(
            id = o.optLong("id"),
            hour = o.optInt("hour"),
            minute = o.optInt("minute"),
            enabled = o.optBoolean("enabled", true),
            label = o.optString("label"),
            days = o.optInt("days"),
            vibrate = o.optBoolean("vibrate", true),
            ringtone = if (o.isNull("ringtone")) null else o.optString("ringtone"),
            snooze = o.optBoolean("snooze", true),
            snoozeMinutes = o.optInt("snoozeMinutes", 10),
            ramp = o.optBoolean("ramp", true),
            deleteAfterUse = o.optBoolean("deleteAfterUse", false),
            snoozeUntil = o.optLong("snoozeUntil"),
        )
    }
}
