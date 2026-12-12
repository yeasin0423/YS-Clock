package com.ys.clock.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class WidgetTickReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        AnalogWidgetProvider.refreshAll(context)
        WidgetScheduler.ensureScheduled(context)
    }

    companion object {
        const val ACTION_TICK = "com.ys.clock.action.WIDGET_TICK"
    }
}
