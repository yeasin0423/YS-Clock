package com.ys.clock.ui.timer

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ys.clock.data.Formats
import com.ys.clock.data.TimerItem
import com.ys.clock.data.TimerRepository
import com.ys.clock.data.TimerState
import com.ys.clock.timer.TimerCenter
import com.ys.clock.ui.ClockText
import com.ys.clock.ui.EmptyState
import com.ys.clock.ui.HeaderIconButton
import com.ys.clock.ui.OneUiCard
import com.ys.clock.ui.ScreenHeader
import com.ys.clock.ui.SoftPill
import com.ys.clock.ui.common.NumericKeypad
import com.ys.clock.ui.common.isLandscape
import com.ys.clock.ui.common.TimeSegment
import com.ys.clock.ui.common.contentMaxWidth
import com.ys.clock.ui.theme.LocalYsTokens
import kotlinx.coroutines.delay

@Composable
fun TimerScreen(
    is24Hour: Boolean,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val repo = remember { TimerRepository.get(context) }
    val timers by repo.timers.collectAsStateWithLifecycle()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var creating by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(timers.any { it.state == TimerState.RUNNING }) {
        while (true) {
            now = System.currentTimeMillis()
            delay(if (timers.any { it.state == TimerState.RUNNING }) 200 else 1000)
        }
    }

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = contentMaxWidth()).fillMaxHeight()) {
            ScreenHeader(
                title = "Timer",
                subtitle = if (timers.isEmpty()) "Set a countdown" else "${timers.size} timer${if (timers.size > 1) "s" else ""}",
                actions = { HeaderIconButton(Icons.Rounded.Settings, "Settings", onOpenSettings) },
            )
            if (timers.isEmpty()) {
                TimerSetup(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
                    onStart = { millis, label ->
                        TimerCenter.add(context, millis, label)
                    },
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(timers, key = { it.id }) { timer ->
                        TimerCard(
                            timer = timer,
                            now = now,
                            onStart = { TimerCenter.start(context, timer.id) },
                            onPause = { TimerCenter.pause(context, timer.id) },
                            onReset = { TimerCenter.reset(context, timer.id) },
                            onAddMinute = { TimerCenter.addMinute(context, timer.id) },
                            onDelete = { TimerCenter.delete(context, timer.id) },
                        )
                    }
                }
            }
        }

        if (timers.isNotEmpty()) {
            Surface(
                onClick = { creating = true },
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 22.dp, bottom = 24.dp).size(60.dp),
                shape = CircleShape,
                color = LocalYsTokens.current.accent,
                shadowElevation = 8.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Add, "Add timer", tint = LocalYsTokens.current.onAccent, modifier = Modifier.size(28.dp))
                }
            }
        }
    }

    if (creating) {
        Dialog(
            onDismissRequest = { creating = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
        ) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(top = 16.dp),
                ) {
                    Text(
                        "New timer",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 22.dp),
                    )
                    TimerSetup(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
                        onStart = { millis, label ->
                            TimerCenter.add(context, millis, label)
                            creating = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun TimerSetup(modifier: Modifier = Modifier, onStart: (Long, String) -> Unit) {
    var hours by rememberSaveable { mutableIntStateOf(0) }
    var minutes by rememberSaveable { mutableIntStateOf(0) }
    var seconds by rememberSaveable { mutableIntStateOf(0) }
    var field by rememberSaveable { mutableIntStateOf(1) }
    val tokens = LocalYsTokens.current

    val totalMs = (hours * 3600L + minutes * 60L + seconds) * 1000L

    fun push(value: Int) {
        when (field) {
            0 -> { hours = value.coerceIn(0, 23); if (value in 0..23) field = 1 }
            1 -> { minutes = value.coerceIn(0, 59); if (value in 0..59) field = 2 }
            else -> seconds = value.coerceIn(0, 59)
        }
    }

    // Landscape has no room to stack time, presets, keypad and Start, so the
    // setup turns into two columns: dial on the left, keypad on the right.
    val compact = isLandscape()
    val digitSize = if (compact) 42 else 52

    val timeRow: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TimeSegment("%02d".format(hours), field == 0, { field = 0 }, fontSize = digitSize)
            Text(
                ":",
                fontSize = (digitSize * 0.85f).sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.padding(horizontal = 1.dp),
            )
            TimeSegment("%02d".format(minutes), field == 1, { field = 1 }, fontSize = digitSize)
            Text(
                ":",
                fontSize = (digitSize * 0.85f).sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.padding(horizontal = 1.dp),
            )
            TimeSegment("%02d".format(seconds), field == 2, { field = 2 }, fontSize = digitSize)
        }
    }

    val presets: @Composable () -> Unit = {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            SoftPill("1 min", { minutes = 1; seconds = 0; hours = 0 })
            SoftPill("3 min", { minutes = 3; seconds = 0; hours = 0 })
            SoftPill("5 min", { minutes = 5; seconds = 0; hours = 0 })
            SoftPill("10 min", { minutes = 10; seconds = 0; hours = 0 })
        }
    }

    val keypad: @Composable () -> Unit = {
        NumericKeypad(
            keyHeight = if (compact) 44.dp else 56.dp,
            keyFontSize = if (compact) 21 else 24,
            onDigit = { d ->
                val current = when (field) {
                    0 -> hours
                    1 -> minutes
                    else -> seconds
                }
                val next = current * 10 + d
                val limit = when (field) { 0 -> 23; 1 -> 59; else -> 59 }
                push(if (next > limit) d else next)
            },
            onBackspace = {
                when (field) {
                    0 -> hours /= 10
                    1 -> minutes /= 10
                    else -> seconds /= 10
                }
            },
            extraLabel = "00",
            onExtra = {
                when (field) {
                    0 -> { hours = 0; field = 1 }
                    1 -> { minutes = 0; field = 2 }
                    else -> seconds = 0
                }
            },
        )
    }

    val startButton: @Composable () -> Unit = {
        Surface(
            onClick = { if (totalMs > 0) onStart(totalMs, "") },
            modifier = Modifier.fillMaxWidth().height(if (compact) 46.dp else 56.dp),
            shape = RoundedCornerShape(28.dp),
            color = if (totalMs > 0) tokens.accent else tokens.chip,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    "Start",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (totalMs > 0) tokens.onAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }

    if (compact) {
        Row(
            modifier.fillMaxSize().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                timeRow()
                Spacer(Modifier.height(6.dp))
                presets()
                Spacer(Modifier.height(14.dp))
                startButton()
            }
            Box(Modifier.weight(1f)) { keypad() }
        }
    } else {
        BoxWithConstraints(modifier) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).heightIn(min = maxHeight),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Spacer(Modifier.height(10.dp))
                timeRow()
                Spacer(Modifier.height(10.dp))
                presets()
                Spacer(Modifier.height(26.dp))
                keypad()
                Spacer(Modifier.height(20.dp))
                startButton()
                Spacer(Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun TimerCard(
    timer: TimerItem,
    now: Long,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onReset: () -> Unit,
    onAddMinute: () -> Unit,
    onDelete: () -> Unit,
) {
    val tokens = LocalYsTokens.current
    val remaining = timer.remaining(now)
    val progress = timer.progress(now)
    val animated by animateFloatAsState(progress, tween(220), label = "timerProgress")

    OneUiCard(contentPadding = PaddingValues(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(86.dp)) {
                    val stroke = 7.dp.toPx()
                    drawArc(
                        color = tokens.dialTrack,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                        size = Size(size.width - stroke, size.height - stroke),
                        topLeft = androidx.compose.ui.geometry.Offset(stroke / 2, stroke / 2),
                    )
                    drawArc(
                        color = if (timer.state == TimerState.EXPIRED) tokens.warning else tokens.accent,
                        startAngle = -90f,
                        sweepAngle = 360f * animated,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                        size = Size(size.width - stroke, size.height - stroke),
                        topLeft = androidx.compose.ui.geometry.Offset(stroke / 2, stroke / 2),
                    )
                }
                Text(
                    text = Formats.duration(remaining),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    timer.label.ifBlank { "Timer" },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    when (timer.state) {
                        TimerState.RUNNING -> "Running · ${Formats.duration(timer.lengthMs)} total"
                        TimerState.PAUSED -> "Paused · ${Formats.duration(remaining)} left"
                        TimerState.EXPIRED -> "Finished"
                        TimerState.IDLE -> "Ready · ${Formats.duration(timer.lengthMs)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimerIconButton(
                        icon = if (timer.state == TimerState.RUNNING) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        label = if (timer.state == TimerState.RUNNING) "Pause" else "Start",
                        onClick = { if (timer.state == TimerState.RUNNING) onPause() else onStart() },
                    )
                    TimerIconButton(Icons.Rounded.Refresh, "Reset", onReset)
                    TimerIconButton(Icons.Rounded.Add, "+1 min", onAddMinute)
                    TimerIconButton(Icons.Rounded.DeleteOutline, "Delete", onDelete)
                }
            }
        }
    }
}

@Composable
private fun TimerIconButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    val tokens = LocalYsTokens.current
    Box(
        Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.chip)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, label, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
    }
}
