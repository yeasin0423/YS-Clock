package com.ys.clock.alarm

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.offset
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
import androidx.compose.foundation.shape.CircleShape as Circle
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ys.clock.data.AlarmRepository
import com.ys.clock.data.Formats
import com.ys.clock.data.SettingsRepository
import com.ys.clock.ui.ClockText
import com.ys.clock.ui.common.isLandscape
import com.ys.clock.ui.theme.Accents
import com.ys.clock.ui.theme.YsClockTheme
import kotlinx.coroutines.delay
import java.time.ZonedDateTime
import kotlin.math.abs
import kotlin.math.roundToInt

/** Full screen alarm alert. Deliberately its own activity so it can appear over the keyguard. */
class AlarmAlertActivity : ComponentActivity() {

    private var alarmId: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, 0L)
        setUpWindow()
        val settings = SettingsRepository.get(this)
        setContent {
            val accent = settings.current.accent
            YsClockTheme(darkTheme = true, accentIndex = accent) {
                AlarmAlertScreen(
                    alarmId = alarmId,
                    onDismiss = { dismissAlarm() },
                    onSnooze = { snoozeAlarm() },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
    }

    private fun setUpWindow() {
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
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD)
        (getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager)?.requestDismissKeyguard(this, null)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            when (SettingsRepository.get(this).current.volumeButtons) {
                0 -> { snoozeAlarm(); return true }
                1 -> { dismissAlarm(); return true }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun dismissAlarm() {
        startService(
            Intent(this, AlarmRingService::class.java).apply {
                action = AlarmRingService.ACTION_DISMISS
                putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            },
        )
        finish()
    }

    private fun snoozeAlarm() {
        startService(
            Intent(this, AlarmRingService::class.java).apply {
                action = AlarmRingService.ACTION_SNOOZE
                putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            },
        )
        finish()
    }
}

@Composable
internal fun AlarmAlertScreen(alarmId: Long, onDismiss: () -> Unit, onSnooze: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { AlarmRepository.get(context) }
    val alarm = remember(alarmId) { repo.get(alarmId) }
    val is24 = remember { SettingsRepository.get(context).is24Hour() }
    val stored = SettingsRepository.get(context).current
    val accent = Accents.getOrElse(stored.accent) { Accents[0] }.color
    val sliders = stored.alertStyle == 1
    val landscape = isLandscape()
    var now by remember { mutableStateOf(ZonedDateTime.now()) }

    BackHandler { /* alarms must be dealt with explicitly */ }

    LaunchedEffect(Unit) {
        while (true) {
            now = ZonedDateTime.now()
            delay(1000)
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF0B0C10),
                        accent.copy(alpha = 0.28f).compositeOver(Color(0xFF0B0C10)),
                        Color(0xFF0B0C10),
                    ),
                ),
            ),
    ) {
        if (landscape) {
            // Landscape: clock on the left, actions on the right, so the buttons
            // and the slider stay on screen.
            Row(
                Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(28.dp),
            ) {
                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    AlertClock(alarm?.label, now, is24, accent, compact = true)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                    AlertActions(sliders, accent, onSnooze, onDismiss)
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                AlertClock(alarm?.label, now, is24, accent, compact = false)
                Spacer(Modifier.height(56.dp))
                AlertActions(sliders, accent, onSnooze, onDismiss)
            }
        }
    }
}

@Composable
private fun AlertClock(
    label: String?,
    now: ZonedDateTime,
    is24: Boolean,
    accent: Color,
    compact: Boolean,
) {
    val pulse = rememberInfiniteTransition(label = "pulse")
    val ringScale by pulse.animateFloat(
        initialValue = 0.94f, targetValue = 1.10f,
        animationSpec = infiniteRepeatable(tween(1900), RepeatMode.Reverse), label = "ringScale",
    )
    val ringAlpha by pulse.animateFloat(
        initialValue = 0.30f, targetValue = 0.06f,
        animationSpec = infiniteRepeatable(tween(1900), RepeatMode.Reverse), label = "ringAlpha",
    )
    val halo = if (compact) 130.dp else 220.dp
    val disc = if (compact) 64.dp else 92.dp

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(halo)
                    .scale(ringScale)
                    .alpha(ringAlpha)
                    .background(accent, CircleShape),
            )
            Box(
                Modifier
                    .size(disc)
                    .background(accent.copy(alpha = 0.22f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Alarm, null,
                    tint = accent,
                    modifier = Modifier.size(if (compact) 30.dp else 42.dp),
                )
            }
        }

        Spacer(Modifier.height(if (compact) 12.dp else 28.dp))
        Text(
            "ALARM",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.55f),
            letterSpacing = 3.sp,
        )
        Spacer(Modifier.height(if (compact) 4.dp else 10.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            ClockText(
                text = Formats.time(now.hour, now.minute, is24),
                size = if (compact) 54 else 78,
                color = Color.White,
            )
            if (!is24) {
                Text(
                    Formats.period(now.hour, false),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.padding(start = 6.dp, bottom = if (compact) 8.dp else 14.dp),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            label?.ifBlank { "Alarm" } ?: "Alarm",
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White.copy(alpha = 0.92f),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            Formats.fullDate(now),
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.5f),
        )
    }
}

@Composable
private fun AlertActions(sliders: Boolean, accent: Color, onSnooze: () -> Unit, onDismiss: () -> Unit) {
    if (sliders) {
        SlideBothWays(accent = accent, onSnooze = onSnooze, onDismiss = onDismiss)
    } else {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Surface(
                onClick = onSnooze,
                modifier = Modifier.weight(1f).height(58.dp),
                shape = RoundedCornerShape(29.dp),
                color = Color.White.copy(alpha = 0.12f),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        "Snooze",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Surface(
                onClick = onDismiss,
                modifier = Modifier.weight(1f).height(58.dp),
                shape = RoundedCornerShape(29.dp),
                color = accent,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        "Dismiss",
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

/**
 * One slider, two outcomes: drag the knob left to snooze, right to dismiss.
 * The knob has to travel most of its half of the track before anything fires,
 * so a pocket touch cannot silence an alarm.
 */
@Composable
private fun SlideBothWays(accent: Color, onSnooze: () -> Unit, onDismiss: () -> Unit) {
    val density = LocalDensity.current
    val trackHeight = 66.dp
    val knob = 58.dp
    var trackPx by remember { mutableFloatStateOf(1f) }
    var drag by remember { mutableFloatStateOf(0f) }   // -1 = snooze, +1 = dismiss
    var fired by remember { mutableStateOf(false) }
    val knobPx = with(density) { knob.toPx() }
    // The knob keeps a gap to the track edge, so its centre travels this far
    // either side of the middle. Subtracting the gap is what puts the knob dead
    // centre at rest: using the plain half width let it reach the edge, which
    // left it 4dp to the right of centre and the two labels looking off.
    val gapPx = with(density) { (trackHeight - knob).toPx() } / 2f
    val maxPx = ((trackPx - knobPx) / 2f - gapPx).coerceAtLeast(1f)
    val animated by animateFloatAsState(
        drag,
        spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
        label = "slide",
    )
    val strength = abs(drag)
    val trackColor = lerp(Color.White.copy(alpha = 0.10f), accent.copy(alpha = 0.26f), strength.coerceIn(0f, 1f))
    // The label the knob is heading for fades out over the last third of the
    // travel, so it is gone just before the knob reaches the rim it sits
    // against - otherwise the text would show through the knob's translucent
    // fill. The other label stays put.
    val snoozeAlpha = if (drag < 0f) ((0.72f + drag) / 0.3f).coerceIn(0f, 1f) else 1f
    val dismissAlpha = if (drag > 0f) ((0.72f - drag) / 0.3f).coerceIn(0f, 1f) else 1f

    Box(
        Modifier
            .fillMaxWidth()
            .height(trackHeight)
            .onSizeChanged { trackPx = it.width.toFloat() }
            .clip(RoundedCornerShape(trackHeight / 2))
            .background(trackColor)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        when {
                            drag > 0.78f && !fired -> { fired = true; onDismiss() }
                            drag < -0.78f && !fired -> { fired = true; onSnooze() }
                            else -> drag = 0f
                        }
                    },
                    onDragCancel = { drag = 0f },
                ) { change, delta ->
                    change.consume()
                    drag = ((drag * maxPx + delta) / maxPx).coerceIn(-1f, 1f)
                }
            },
    ) {
        // Labels sit against the rims of the track, like a slide-to-unlock bar:
        // the knob rests dead centre and travels towards whichever end it is
        // heading for, fading that label out as it arrives. Centring each label
        // in its own half instead bunched both of them around the knob and left
        // the ends of the track looking empty.
        Row(
            Modifier.matchParentSize().padding(horizontal = 22.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EndLabel(Icons.Rounded.Snooze, "Snooze", snoozeAlpha, iconOnRight = false)
            EndLabel(Icons.Rounded.Close, "Dismiss", dismissAlpha, iconOnRight = true)
        }
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .offset { IntOffset(((trackPx - knobPx) / 2f + animated * maxPx).roundToInt(), 0) }
                .size(knob)
                .background(if (strength > 0.5f) accent else Color.White.copy(alpha = 0.20f), Circle),
            contentAlignment = Alignment.Center,
        ) {
            if (strength < 0.1f) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.ChevronLeft, null,
                        tint = Color.White.copy(alpha = 0.75f),
                        modifier = Modifier.size(15.dp),
                    )
                    Icon(
                        Icons.Rounded.ChevronRight, null,
                        tint = Color.White.copy(alpha = 0.75f),
                        modifier = Modifier.size(15.dp),
                    )
                }
            } else {
                Icon(
                    if (drag < 0f) Icons.Rounded.Snooze else Icons.Rounded.Close,
                    null,
                    tint = if (strength > 0.5f) Color.Black.copy(alpha = 0.85f) else Color.White,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

@Composable
private fun EndLabel(icon: ImageVector, text: String, alpha: Float, iconOnRight: Boolean) {
    val tint = Color.White.copy(alpha = 0.55f * alpha)
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (!iconOnRight) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(17.dp))
            Spacer(Modifier.size(6.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White.copy(alpha = 0.75f * alpha),
            fontWeight = FontWeight.Medium,
            // One line, never wrapped: the label has to stay a single run inside
            // a 66dp track even when the screen is narrow enough to crowd it.
            maxLines = 1,
            softWrap = false,
        )
        if (iconOnRight) {
            Spacer(Modifier.size(6.dp))
            Icon(icon, null, tint = tint, modifier = Modifier.size(17.dp))
        }
    }
}

private fun Color.compositeOver(background: Color): Color {
    val a = alpha + background.alpha * (1 - alpha)
    if (a == 0f) return Color.Transparent
    return Color(
        red = (red * alpha + background.red * background.alpha * (1 - alpha)) / a,
        green = (green * alpha + background.green * background.alpha * (1 - alpha)) / a,
        blue = (blue * alpha + background.blue * background.alpha * (1 - alpha)) / a,
        alpha = a,
    )
}
