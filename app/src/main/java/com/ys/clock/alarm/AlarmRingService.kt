package com.ys.clock.alarm

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import com.ys.clock.data.AlarmRepository
import com.ys.clock.data.SettingsRepository
import com.ys.clock.notify.Notifications
import com.ys.clock.notify.Ringer

/**
 * Keeps an alarm ringing until it is dismissed or snoozed, independent of
 * whether the alert activity is visible.
 */
class AlarmRingService : Service() {

    private var ringer: Ringer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var currentAlarmId: Long = 0L
    private val handler = Handler(Looper.getMainLooper())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        Notifications.ensureChannels(this)
        ringer = Ringer(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val id = intent?.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, 0L) ?: 0L
        when (intent?.action) {
            ACTION_START -> start(id)
            ACTION_SNOOZE -> {
                val target = currentAlarmId.takeIf { it != 0L } ?: id
                val minutes = AlarmRepository.get(this).get(target)?.snoozeMinutes
                    ?: SettingsRepository.get(this).current.snoozeMinutes
                // Arms the alarm again at now + minutes. Doing this in the
                // scheduler matters: a one-shot alarm is switched off while it
                // rings, so the snooze has to both set the time and re-enable it.
                AlarmScheduler.onSnooze(this, target, minutes)
                stopRinging()
            }
            ACTION_DISMISS -> {
                val target = currentAlarmId.takeIf { it != 0L } ?: id
                // Ends this occurrence: repeating alarms move on to their next
                // day, one-shot alarms stay off, "delete after use" is deleted.
                AlarmScheduler.onDismiss(this, target)
                stopRinging()
            }
            else -> start(id)
        }
        return START_NOT_STICKY
    }

    private fun start(id: Long) {
        val alarm = AlarmRepository.get(this).get(id) ?: run { stopSelf(); return }
        currentAlarmId = id
        val settings = SettingsRepository.get(this).current
        val notification = Notifications.alarmNotification(this, alarm)
        ServiceCompat.startForeground(
            this,
            Notifications.ID_ALARM,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
        )

        acquireWakeLock()
        ringer?.start(alarm.ringtone, alarm.ramp && settings.alarmRamp, alarm.vibrate)

        // Best effort: bring the alert screen forward even if the full screen
        // intent is suppressed by the system.
        runCatching {
            startActivity(
                Intent(this, AlarmAlertActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    putExtra(AlarmScheduler.EXTRA_ALARM_ID, id)
                },
            )
        }

        handler.removeCallbacksAndMessages(null)
        val silenceAfter = settings.silenceAfter.coerceAtLeast(1) * 60_000L
        handler.postDelayed({ ringer?.stop() }, silenceAfter)
    }

    private fun stopRinging() {
        handler.removeCallbacksAndMessages(null)
        ringer?.stop()
        releaseWakeLock()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        Notifications.cancel(this, Notifications.ID_ALARM)
        stopSelf()
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(PowerManager::class.java) ?: return
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "YSClock:alarm").apply {
            setReferenceCounted(false)
            acquire(15 * 60_000L)
        }
    }

    private fun releaseWakeLock() {
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        wakeLock = null
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        ringer?.stop()
        releaseWakeLock()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.ys.clock.action.ALARM_START"
        const val ACTION_SNOOZE = "com.ys.clock.action.ALARM_SNOOZE"
        const val ACTION_DISMISS = "com.ys.clock.action.ALARM_DISMISS"
    }
}
