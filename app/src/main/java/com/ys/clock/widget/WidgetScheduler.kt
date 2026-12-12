package com.ys.clock.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build

/**
 * The digital widget ticks by itself (TextClock), but the analog face is a
 * bitmap, so it needs a nudge once a minute. Only scheduled while an analog
 * widget actually sits on a home screen.
 */
object WidgetScheduler {

    private fun pending(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        90,
        Intent(context, WidgetTickReceiver::class.java).setAction(WidgetTickReceiver.ACTION_TICK),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    fun hasAnalogWidget(context: Context): Boolean {
        val mgr = AppWidgetManager.getInstance(context) ?: return false
        val ids = mgr.getAppWidgetIds(ComponentName(context, AnalogWidgetProvider::class.java))
        return ids != null && ids.isNotEmpty()
    }

    fun ensureScheduled(context: Context) {
        if (hasAnalogWidget(context)) scheduleNext(context) else cancel(context)
    }

    fun scheduleNext(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val now = System.currentTimeMillis()
        val next = now - (now % 60_000L) + 60_000L + 200L
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        runCatching {
            if (canExact) am.setExact(AlarmManager.RTC, next, pending(context))
            else am.set(AlarmManager.RTC, next, pending(context))
        }
    }

    fun cancel(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.cancel(pending(context))
    }

    fun rescheduleAll(context: Context) {
        DigitalWidgetProvider.refreshAll(context)
        AnalogWidgetProvider.refreshAll(context)
        ensureScheduled(context)
    }
}
