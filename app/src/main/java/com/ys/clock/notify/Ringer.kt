package com.ys.clock.notify

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Plays the alarm/timer sound with an optional volume ramp and vibration.
 * Kept deliberately small: one player, one vibrator, no audio focus juggling
 * (an alarm must be heard even when something else is playing).
 */
class Ringer(private val context: Context) {

    private var player: MediaPlayer? = null
    private var ringtone: android.media.Ringtone? = null
    private var vibrator: Vibrator? = null
    private val handler = Handler(Looper.getMainLooper())
    private var rampStep = 0

    private val rampRunnable = object : Runnable {
        override fun run() {
            rampStep = (rampStep + 1).coerceAtMost(10)
            val volume = 0.08f + 0.092f * rampStep
            runCatching { player?.setVolume(volume, volume) }
            if (rampStep < 10) handler.postDelayed(this, 1600)
        }
    }

    fun start(uriString: String?, ramp: Boolean, vibrate: Boolean) {
        stop()
        val uri: Uri = uriString?.let { Uri.parse(it) } ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        val started = runCatching {
            player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                setDataSource(context, uri)
                isLooping = true
                prepare()
                setVolume(if (ramp) 0.08f else 1f, if (ramp) 0.08f else 1f)
                start()
            }
            true
        }.getOrElse { false }

        if (!started) {
            // Some ringtone providers are not readable through MediaPlayer;
            // android.media.Ringtone handles those cases itself.
            runCatching {
                ringtone = RingtoneManager.getRingtone(context, uri)?.apply {
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                        isLooping = true
                    }
                    play()
                }
            }
        } else if (ramp) {
            rampStep = 0
            handler.postDelayed(rampRunnable, 1600)
        }
        if (vibrate) startVibration()
    }

    private fun vibrator(): Vibrator? {
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private fun startVibration() {
        val v = vibrator() ?: return
        vibrator = v
        runCatching {
            val pattern = longArrayOf(0, 500, 700, 500, 700)
            v.vibrate(VibrationEffect.createWaveform(pattern, 0))
        }
    }

    fun stop() {
        handler.removeCallbacks(rampRunnable)
        runCatching {
            player?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        }
        player = null
        runCatching { ringtone?.stop() }
        ringtone = null
        runCatching { vibrator?.cancel() }
        vibrator = null
    }
}
