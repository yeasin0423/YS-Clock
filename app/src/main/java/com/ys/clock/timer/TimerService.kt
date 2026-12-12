package com.ys.clock.timer

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.RingtoneManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import com.ys.clock.data.SettingsRepository
import com.ys.clock.data.TimerRepository
import com.ys.clock.data.TimerState
import com.ys.clock.notify.Notifications
import com.ys.clock.notify.Ringer

/**
 * Background home for timers: fires the alert, plays the sound, and handles the
 * notification actions (pause, resume, +1 minute, stop) without opening the app.
 */
class TimerService : Service() {

    private var ringer: Ringer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private val handler = Handler(Looper.getMainLooper())
    private var ringingId: Long = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        Notifications.ensureChannels(this)
        ringer = Ringer(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val id = intent?.getLongExtra(EXTRA_TIMER_ID, 0L) ?: 0L
        when (intent?.action) {
            ACTION_EXPIRE -> expire(id)
            ACTION_STOP_RINGING -> stopRinging(id)
            ACTION_PAUSE -> { TimerCenter.pause(this, id); finishIfIdle() }
            ACTION_RESUME -> { TimerCenter.start(this, id); finishIfIdle() }
            ACTION_ADD_MINUTE -> {
                TimerCenter.addMinute(this, id)
                if (ringingId == id) stopRinging(id)
                finishIfIdle()
            }
            ACTION_DELETE -> { TimerCenter.delete(this, id); finishIfIdle() }
            ACTION_START -> { TimerCenter.start(this, id); finishIfIdle() }
            else -> finishIfIdle()
        }
        return START_NOT_STICKY
    }

    private fun expire(id: Long) {
        val timer = TimerRepository.get(this).get(id) ?: run { stopSelf(); return }
        ringingId = id
        TimerCenter.expire(this, id)
        ServiceCompat.startForeground(
            this,
            Notifications.ID_TIMER_BASE + id.toInt(),
            Notifications.timerExpiredNotification(this, timer),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
        )
        acquireWakeLock()
        val settings = SettingsRepository.get(this).current
        ringer?.start(
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM).toString(),
            ramp = false,
            vibrate = settings.timerVibrate,
        )
        runCatching {
            startActivity(
                Intent(this, TimerAlarmActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    putExtra(EXTRA_TIMER_ID, id)
                },
            )
        }
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({ ringer?.stop() }, 5 * 60_000L)
    }

    private fun stopRinging(id: Long) {
        handler.removeCallbacksAndMessages(null)
        ringer?.stop()
        releaseWakeLock()
        TimerCenter.stopRinging(this, id)
        Notifications.cancel(this, Notifications.ID_TIMER_BASE + id.toInt())
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        ringingId = 0L
        stopSelf()
    }

    private fun finishIfIdle() {
        val anyActive = TimerRepository.get(this).timers.value.any { it.state == TimerState.RUNNING }
        if (!anyActive && ringingId == 0L) stopSelf()
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(PowerManager::class.java) ?: return
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "YSClock:timer").apply {
            setReferenceCounted(false)
            acquire(10 * 60_000L)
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
        const val EXTRA_TIMER_ID = "com.ys.clock.extra.TIMER_ID"
        const val ACTION_EXPIRE = "com.ys.clock.action.TIMER_EXPIRE_IN"
        const val ACTION_STOP_RINGING = "com.ys.clock.action.TIMER_STOP"
        const val ACTION_PAUSE = "com.ys.clock.action.TIMER_PAUSE"
        const val ACTION_RESUME = "com.ys.clock.action.TIMER_RESUME"
        const val ACTION_ADD_MINUTE = "com.ys.clock.action.TIMER_ADD_MINUTE"
        const val ACTION_DELETE = "com.ys.clock.action.TIMER_DELETE"
        const val ACTION_START = "com.ys.clock.action.TIMER_START"
    }
}
