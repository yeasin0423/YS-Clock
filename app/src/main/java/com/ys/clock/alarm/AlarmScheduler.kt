package com.ys.clock.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.ys.clock.MainActivity
import com.ys.clock.data.Alarm
import com.ys.clock.data.AlarmRepository
import java.time.ZonedDateTime

/**
 * Turns [Alarm] rows into [AlarmManager] alarms.
 *
 * Uses `setAlarmClock` so the system treats these as user visible alarms: they
 * survive Doze, are allowed to wake the device, and show in the status bar.
 *
 * Because `setAlarmClock` also feeds the system's own "next alarm" slot (status
 * bar icon, lock screen line, other apps reading `getNextAlarmClock`), every
 * alarm this app arms is written down in [PREFS]. Cancelling an alarm by id is
 * only possible while its id is known - and a deleted alarm is gone from the
 * repository before anyone gets a chance to cancel it, which is how a stale
 * "alarm set" icon used to survive an alarm that no longer existed. [rescheduleAll]
 * therefore cancels every id it has on record, not just the ones still in the list.
 */
object AlarmScheduler {

    const val ACTION_FIRE = "com.ys.clock.action.ALARM_FIRE"
    const val EXTRA_ALARM_ID = "com.ys.clock.extra.ALARM_ID"

    private const val PREFS = "ys_alarm_scheduled"
    private const val KEY_IDS = "ids"

    private fun canScheduleExact(context: Context): Boolean {
        val am = context.getSystemService(AlarmManager::class.java) ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) am.canScheduleExactAlarms() else true
    }

    private fun fireIntent(context: Context, alarmId: Long): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_FIRE
            putExtra(EXTRA_ALARM_ID, alarmId)
        }
        return PendingIntent.getBroadcast(
            context,
            (alarmId and 0xFFFFFF).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun showIntent(context: Context, alarmId: Long): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_TAB, MainActivity.TAB_ALARM)
        }
        return PendingIntent.getActivity(
            context,
            (alarmId and 0xFFFFFF).toInt() + 7,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun tracked(context: Context): MutableSet<String> =
        prefs(context).getStringSet(KEY_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()

    private fun track(context: Context, alarmId: Long) {
        val ids = tracked(context)
        if (ids.add(alarmId.toString())) prefs(context).edit().putStringSet(KEY_IDS, ids).apply()
    }

    private fun untrack(context: Context, alarmId: Long) {
        val ids = tracked(context)
        if (ids.remove(alarmId.toString())) prefs(context).edit().putStringSet(KEY_IDS, ids).apply()
    }

    fun schedule(context: Context, alarm: Alarm) {
        if (!alarm.enabled) return
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val trigger = alarm.nextRing(ZonedDateTime.now()).toInstant().toEpochMilli()
        val operation = fireIntent(context, alarm.id)
        // setAlarmClock throws if the exact-alarm grant was revoked between the
        // check and the call; recording an alarm that was never armed is what
        // leaves a phantom entry in the system's next-alarm slot.
        val armed = runCatching {
            if (canScheduleExact(context)) {
                am.setAlarmClock(AlarmManager.AlarmClockInfo(trigger, showIntent(context, alarm.id)), operation)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, operation)
            }
        }.isSuccess
        if (armed) track(context, alarm.id) else untrack(context, alarm.id)
    }

    fun cancel(context: Context, alarmId: Long) {
        context.getSystemService(AlarmManager::class.java)?.cancel(fireIntent(context, alarmId))
        untrack(context, alarmId)
    }

    fun rescheduleAll(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        // Cancel by record first: this also takes down alarms that were deleted
        // or replaced, which are no longer reachable from the repository.
        tracked(context).forEach { am.cancel(fireIntent(context, it.toLong())) }
        prefs(context).edit().remove(KEY_IDS).apply()

        val repo = AlarmRepository.get(context)
        repo.alarms.value.filter { it.enabled }.forEach { schedule(context, it) }
    }

    /**
     * An alarm started ringing. A repeating alarm is re-armed for its next day
     * straight away; a one-shot alarm is left switched off until the user either
     * snoozes it (which arms it again) or dismisses it.
     */
    fun onFired(context: Context, alarmId: Long) {
        val repo = AlarmRepository.get(context)
        repo.markFired(alarmId)
        val alarm = repo.get(alarmId)
        if (alarm != null && alarm.enabled) schedule(context, alarm) else cancel(context, alarmId)
    }

    /** Snooze pressed: arm the alarm again for now + [minutes]. */
    fun onSnooze(context: Context, alarmId: Long, minutes: Int) {
        val repo = AlarmRepository.get(context)
        repo.snooze(alarmId, minutes)
        repo.get(alarmId)?.let { schedule(context, it) }
    }

    /** Dismiss pressed: this occurrence is over, so stop it from coming back. */
    fun onDismiss(context: Context, alarmId: Long) {
        val repo = AlarmRepository.get(context)
        repo.dismiss(alarmId)
        val alarm = repo.get(alarmId)
        if (alarm != null && alarm.enabled) schedule(context, alarm) else cancel(context, alarmId)
    }
}
