package com.ys.clock.timer

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ys.clock.data.Formats
import com.ys.clock.data.SettingsRepository
import com.ys.clock.data.TimerRepository
import com.ys.clock.ui.common.isLandscape
import com.ys.clock.ui.theme.Accents
import com.ys.clock.ui.theme.YsClockTheme

class TimerAlarmActivity : ComponentActivity() {

    private var timerId: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        timerId = intent.getLongExtra(TimerService.EXTRA_TIMER_ID, 0L)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val settings = SettingsRepository.get(this)
        setContent {
            YsClockTheme(darkTheme = true, accentIndex = settings.current.accent) {
                TimerAlarmScreen(
                    timerId = timerId,
                    onStop = { stopRinging() },
                    onAddMinute = { addMinute() },
                )
            }
        }
    }

    private fun stopRinging() {
        startService(
            android.content.Intent(this, TimerService::class.java).apply {
                action = TimerService.ACTION_STOP_RINGING
                putExtra(TimerService.EXTRA_TIMER_ID, timerId)
            },
        )
        finish()
    }

    private fun addMinute() {
        startService(
            android.content.Intent(this, TimerService::class.java).apply {
                action = TimerService.ACTION_ADD_MINUTE
                putExtra(TimerService.EXTRA_TIMER_ID, timerId)
            },
        )
        finish()
    }
}

@Composable
private fun TimerAlarmScreen(timerId: Long, onStop: () -> Unit, onAddMinute: () -> Unit) {
    val context = LocalContext.current
    val timer = remember(timerId) { TimerRepository.get(context).get(timerId) }
    val accent = Accents.getOrElse(SettingsRepository.get(context).current.accent) { Accents[0] }.color

    val compact = isLandscape()

    val transition = rememberInfiniteTransition(label = "timerPulse")
    val scale by transition.animateFloat(
        0.96f, 1.06f,
        infiniteRepeatable(tween(1500), RepeatMode.Reverse), label = "scale",
    )

    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                listOf(Color(0xFF0B0C10), accent.copy(alpha = 0.30f).let { c ->
                    Color(c.red * 0.55f + 0.04f, c.green * 0.55f + 0.04f, c.blue * 0.55f + 0.04f)
                }, Color(0xFF0B0C10)),
            ),
        ),
    ) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = if (compact) 12.dp else 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(if (compact) 132.dp else 210.dp).scale(scale)) {
                    drawCircle(color = accent.copy(alpha = 0.16f), radius = size.minDimension / 2)
                    drawCircle(color = accent.copy(alpha = 0.30f), radius = size.minDimension / 2.9f)
                }
                Text(
                    "00:00",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = if (compact) 30.sp else 44.sp,
                        fontWeight = FontWeight.Light,
                        fontFeatureSettings = "tnum",
                    ),
                    color = Color.White,
                )
            }
            Spacer(Modifier.height(if (compact) 10.dp else 30.dp))
            Text(
                "TIMER FINISHED",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.55f),
                letterSpacing = 3.sp,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                timer?.label?.ifBlank { "Timer" } ?: "Timer",
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Ran for ${Formats.duration(timer?.lengthMs ?: 0L)}",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.5f),
            )

            Spacer(Modifier.height(if (compact) 16.dp else 56.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Surface(
                    onClick = onAddMinute,
                    modifier = Modifier.weight(1f).height(58.dp),
                    shape = RoundedCornerShape(29.dp),
                    color = Color.White.copy(alpha = 0.12f),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            "+1 min",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                Surface(
                    onClick = onStop,
                    modifier = Modifier.weight(1f).height(58.dp),
                    shape = RoundedCornerShape(29.dp),
                    color = accent,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            "Stop",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.Black.copy(alpha = 0.85f),
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}
