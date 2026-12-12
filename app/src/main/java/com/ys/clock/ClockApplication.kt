package com.ys.clock

import android.app.Application
import com.ys.clock.alarm.AlarmScheduler
import com.ys.clock.notify.Notifications
import com.ys.clock.timer.TimerCenter
import com.ys.clock.widget.WidgetScheduler

class ClockApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        Notifications.ensureChannels(this)
        // Keep the analog widget bitmap fresh even when the launcher is idle.
        WidgetScheduler.ensureScheduled(this)
        // Safety net: re-arm alarms and timers whenever the process starts.
        AlarmScheduler.rescheduleAll(this)
        TimerCenter.rescheduleAll(this)
    }
}
