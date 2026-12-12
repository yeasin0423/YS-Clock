package com.ys.clock.timer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class TimerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(EXTRA_TIMER_ID, 0L)
        if (id == 0L) return
        val service = Intent(context, TimerService::class.java).apply {
            action = TimerService.ACTION_EXPIRE
            putExtra(TimerService.EXTRA_TIMER_ID, id)
        }
        runCatching { context.startForegroundService(service) }
    }

    companion object {
        const val ACTION_EXPIRE = "com.ys.clock.action.TIMER_EXPIRE"
        const val EXTRA_TIMER_ID = "com.ys.clock.extra.TIMER_ID"
    }
}
