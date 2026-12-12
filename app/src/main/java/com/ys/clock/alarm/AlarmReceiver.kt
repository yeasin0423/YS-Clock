package com.ys.clock.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ys.clock.data.AlarmRepository

/**
 * Entry point when an alarm becomes due. Starts the ringing service, then hands
 * the alarm back to [AlarmScheduler.onFired], which re-arms a repeating alarm
 * for its next day and switches a one-shot alarm off until it is dismissed.
 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, 0L)
        val alarm = AlarmRepository.get(context).get(id) ?: return

        val service = Intent(context, AlarmRingService::class.java).apply {
            action = AlarmRingService.ACTION_START
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, id)
        }
        runCatching { context.startForegroundService(service) }

        AlarmScheduler.onFired(context, alarm.id)
    }
}
