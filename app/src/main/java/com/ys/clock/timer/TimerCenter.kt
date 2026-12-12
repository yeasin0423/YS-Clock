package com.ys.clock.timer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.ys.clock.data.TimerItem
import com.ys.clock.data.TimerRepository
import com.ys.clock.data.TimerState
import com.ys.clock.notify.Notifications

/** Single place that keeps timers, their alarms and their notifications in sync. */
object TimerCenter {

    fun timers(context: Context): List<TimerItem> = TimerRepository.get(context).timers.value

    fun add(context: Context, lengthMs: Long, label: String = ""): TimerItem {
        val item = TimerRepository.get(context).add(lengthMs, label)
        schedule(context, item)
        notify(context, item)
        return item
    }

    fun start(context: Context, id: Long) {
        TimerRepository.get(context).start(id)
        afterChange(context, id)
    }

    fun pause(context: Context, id: Long) {
        TimerRepository.get(context).pause(id)
        afterChange(context, id)
    }

    fun reset(context: Context, id: Long) {
        TimerRepository.get(context).reset(id)
        cancel(context, id)
        afterChange(context, id)
    }

    fun addMinute(context: Context, id: Long) {
        TimerRepository.get(context).addMinute(id)
        afterChange(context, id)
    }

    fun delete(context: Context, id: Long) {
        cancel(context, id)
        TimerRepository.get(context).delete(id)
        Notifications.cancel(context, Notifications.ID_TIMER_BASE + id.toInt())
    }

    fun expire(context: Context, id: Long) {
        TimerRepository.get(context).expire(id)
        cancel(context, id)
    }

    fun stopRinging(context: Context, id: Long) {
        TimerRepository.get(context).reset(id)
        Notifications.cancel(context, Notifications.ID_TIMER_BASE + id.toInt())
    }

    private fun afterChange(context: Context, id: Long) {
        val item = TimerRepository.get(context).get(id) ?: return
        if (item.state == TimerState.RUNNING) schedule(context, item) else cancel(context, id)
        notify(context, item)
    }

    fun notify(context: Context, item: TimerItem) {
        val nm = androidx.core.app.NotificationManagerCompat.from(context)
        val id = Notifications.ID_TIMER_BASE + item.id.toInt()
        if (item.state == TimerState.IDLE || item.state == TimerState.EXPIRED) {
            nm.cancel(id)
            return
        }
        if (!nm.areNotificationsEnabled()) return
        runCatching { nm.notify(id, Notifications.timerRunningNotification(context, item)) }
    }

    fun schedule(context: Context, item: TimerItem) {
        if (item.state != TimerState.RUNNING) return
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = pendingIntent(context, item.id)
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        if (canExact) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, item.endAt, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, item.endAt, pi)
        }
    }

    fun cancel(context: Context, id: Long) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        am.cancel(pendingIntent(context, id))
    }

    private fun pendingIntent(context: Context, id: Long): PendingIntent {
        val intent = Intent(context, TimerReceiver::class.java).apply {
            action = TimerReceiver.ACTION_EXPIRE
            putExtra(TimerReceiver.EXTRA_TIMER_ID, id)
        }
        return PendingIntent.getBroadcast(
            context,
            (10_000 + (id % 100_000)).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun rescheduleAll(context: Context) {
        TimerRepository.get(context).timers.value.forEach { item ->
            if (item.state == TimerState.RUNNING) {
                if (item.endAt <= System.currentTimeMillis()) {
                    expire(context, item.id)
                } else {
                    schedule(context, item)
                }
            }
        }
    }
}
