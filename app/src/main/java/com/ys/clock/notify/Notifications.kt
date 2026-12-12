package com.ys.clock.notify

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.ys.clock.MainActivity
import com.ys.clock.R
import com.ys.clock.alarm.AlarmAlertActivity
import com.ys.clock.alarm.AlarmRingService
import com.ys.clock.alarm.AlarmScheduler
import com.ys.clock.data.Alarm
import com.ys.clock.data.Formats
import com.ys.clock.data.SettingsRepository
import com.ys.clock.data.TimerItem
import com.ys.clock.data.TimerState
import com.ys.clock.timer.TimerAlarmActivity
import com.ys.clock.timer.TimerService

object Notifications {

    const val CHANNEL_ALARM = "channel_alarm"
    const val CHANNEL_TIMER = "channel_timer"
    const val CHANNEL_ONGOING = "channel_timer_ongoing"

    const val ID_ALARM = 1001
    const val ID_TIMER_BASE = 2000

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return

        val alarm = NotificationChannel(
            CHANNEL_ALARM, "Alarms", NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Alarms that are ringing"
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setBypassDnd(true)
        }
        val timer = NotificationChannel(
            CHANNEL_TIMER, "Timers", NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Timer alerts"
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        val ongoing = NotificationChannel(
            CHANNEL_ONGOING, "Running timers", NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Countdown for timers that are running"
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }
        nm.createNotificationChannels(listOf(alarm, timer, ongoing))
    }

    private fun openApp(context: Context, tab: String): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_tab", tab)
        }
        return PendingIntent.getActivity(
            context, tab.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun alarmNotification(context: Context, alarm: Alarm): Notification {
        val is24 = SettingsRepository.get(context).is24Hour()
        val time = Formats.time(alarm.hour, alarm.minute, is24)
        val label = alarm.label.ifBlank { "Alarm" }

        val fullScreen = PendingIntent.getActivity(
            context, 11,
            Intent(context, AlarmAlertActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarm.id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val snooze = PendingIntent.getService(
            context, 12,
            Intent(context, AlarmRingService::class.java).apply {
                action = AlarmRingService.ACTION_SNOOZE
                putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarm.id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val dismiss = PendingIntent.getService(
            context, 13,
            Intent(context, AlarmRingService::class.java).apply {
                action = AlarmRingService.ACTION_DISMISS
                putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarm.id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(context, CHANNEL_ALARM)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle("$time  $label")
            .setContentText("Alarm")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setOngoing(true)
            .setAutoCancel(false)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setFullScreenIntent(fullScreen, true)
            .setContentIntent(fullScreen)
            .setColor(0xFF3D7EFF.toInt())
            .addAction(0, "Snooze", snooze)
            .addAction(0, "Dismiss", dismiss)
            .build()
    }

    fun timerRunningNotification(context: Context, timer: TimerItem): Notification {
        val title = timer.label.ifBlank { "Timer" }
        val pauseResume = PendingIntent.getService(
            context, (3000 + timer.id).toInt(),
            Intent(context, TimerService::class.java).apply {
                action = if (timer.state == TimerState.RUNNING) TimerService.ACTION_PAUSE else TimerService.ACTION_RESUME
                putExtra(TimerService.EXTRA_TIMER_ID, timer.id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val addMinute = PendingIntent.getService(
            context, (4000 + timer.id).toInt(),
            Intent(context, TimerService::class.java).apply {
                action = TimerService.ACTION_ADD_MINUTE
                putExtra(TimerService.EXTRA_TIMER_ID, timer.id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(context, CHANNEL_ONGOING)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle(title)
            .setContentIntent(openApp(context, "timer"))
            .setOngoing(timer.state == TimerState.RUNNING)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, if (timer.state == TimerState.RUNNING) "Pause" else "Resume", pauseResume)
            .addAction(0, "+1 min", addMinute)

        if (timer.state == TimerState.RUNNING) {
            builder.setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setWhen(timer.endAt)
                .setShowWhen(true)
        } else {
            builder.setContentText(Formats.duration(timer.remainingMs) + " paused")
        }
        return builder.build()
    }

    fun timerExpiredNotification(context: Context, timer: TimerItem): Notification {
        val fullScreen = PendingIntent.getActivity(
            context, (5000 + timer.id).toInt(),
            Intent(context, TimerAlarmActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                putExtra(TimerService.EXTRA_TIMER_ID, timer.id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stop = PendingIntent.getService(
            context, (6000 + timer.id).toInt(),
            Intent(context, TimerService::class.java).apply {
                action = TimerService.ACTION_STOP_RINGING
                putExtra(TimerService.EXTRA_TIMER_ID, timer.id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val addMinute = PendingIntent.getService(
            context, (7000 + timer.id).toInt(),
            Intent(context, TimerService::class.java).apply {
                action = TimerService.ACTION_ADD_MINUTE
                putExtra(TimerService.EXTRA_TIMER_ID, timer.id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(context, CHANNEL_TIMER)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle(timer.label.ifBlank { "Timer" } + " finished")
            .setContentText("Tap to open")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setOngoing(true)
            .setAutoCancel(false)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setFullScreenIntent(fullScreen, true)
            .setContentIntent(fullScreen)
            .addAction(0, "Stop", stop)
            .addAction(0, "+1 min", addMinute)
            .build()
    }

    fun cancel(context: Context, id: Int) {
        context.getSystemService(NotificationManager::class.java)?.cancel(id)
    }
}
