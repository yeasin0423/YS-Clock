package com.ys.clock.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ys.clock.alarm.AlarmScheduler
import com.ys.clock.notify.Notifications
import com.ys.clock.timer.TimerCenter

/** Re-arms everything after a reboot, an app update, or a clock/timezone change. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Notifications.ensureChannels(context)
        AlarmScheduler.rescheduleAll(context)
        TimerCenter.rescheduleAll(context)
        com.ys.clock.widget.WidgetScheduler.rescheduleAll(context)
    }
}
