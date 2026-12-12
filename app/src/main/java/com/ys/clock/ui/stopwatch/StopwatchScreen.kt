package com.ys.clock.ui.stopwatch

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ys.clock.data.Formats
import com.ys.clock.data.StopwatchRepository
import com.ys.clock.data.StopwatchState
import com.ys.clock.ui.ClockText
import com.ys.clock.ui.HeaderIconButton
import com.ys.clock.ui.HairlineDivider
import com.ys.clock.ui.ScreenHeader
import com.ys.clock.ui.common.isLandscape
import com.ys.clock.ui.common.contentMaxWidth
import com.ys.clock.ui.theme.LocalYsTokens
import kotlinx.coroutines.delay

@Composable
fun StopwatchScreen(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val repo = remember { StopwatchRepository.get(context) }
    val state by repo.state.collectAsStateWithLifecycle()
    var tick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(state.running) {
        while (state.running) {
            tick = System.currentTimeMillis()
            delay(31)
        }
    }

    val elapsed = remember(state, tick) { state.elapsed() }
    val landscape = isLandscape()

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = contentMaxWidth()).fillMaxHeight()) {
            ScreenHeader(
                title = "Stopwatch",
                subtitle = if (state.running) "Running" else if (elapsed > 0) "Paused" else "Ready",
                actions = { HeaderIconButton(Icons.Rounded.Settings, "Settings", onOpenSettings) },
            )

            if (landscape) {
                // Side by side: the clock and its buttons on the left, laps on
                // the right, so neither gets squeezed out of the window.
                Row(
                    Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        StopwatchDisplay(elapsed, state, compact = true)
                        Spacer(Modifier.height(14.dp))
                        StopwatchControls(state, elapsed, repo, compact = true)
                    }
                    LapList(state, Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                StopwatchDisplay(elapsed, state, compact = false)
                Spacer(Modifier.height(18.dp))
                StopwatchControls(state, elapsed, repo, compact = false)
                Spacer(Modifier.height(18.dp))
                LapList(state, Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
private fun StopwatchDisplay(elapsed: Long, state: StopwatchState, compact: Boolean) {
    val tokens = LocalYsTokens.current
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(30.dp))
            .background(
                Brush.verticalGradient(
                    listOf(tokens.accent.copy(alpha = 0.13f), tokens.accent.copy(alpha = 0.03f)),
                ),
            )
            .padding(vertical = if (compact) 16.dp else 34.dp),
        contentAlignment = Alignment.Center,
    ) {
        val text = Formats.stopwatch(elapsed)
        val dotIndex = text.indexOf('.')
        val digits = if (dotIndex >= 0) dotIndex else text.length
        val digitSize = when {
            digits <= 5 -> if (compact) 46 else 62
            digits <= 8 -> if (compact) 38 else 50
            digits <= 10 -> if (compact) 32 else 42
            else -> if (compact) 26 else 34
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.Bottom) {
                ClockText(
                    text = if (dotIndex >= 0) text.substring(0, dotIndex) else text,
                    size = digitSize,
                    color = MaterialTheme.colorScheme.onSurface,
                    weight = FontWeight.Light,
                )
                if (dotIndex >= 0) {
                    Text(
                        text.substring(dotIndex),
                        fontSize = (digitSize * 0.42f).sp,
                        fontWeight = FontWeight.Medium,
                        color = tokens.accent,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                if (state.laps.isEmpty()) "Tap Lap to record a split" else "${state.laps.size} laps",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StopwatchControls(
    state: StopwatchState,
    elapsed: Long,
    repo: StopwatchRepository,
    compact: Boolean,
) {
    val tokens = LocalYsTokens.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleAction(
            icon = Icons.Rounded.Flag,
            label = "Lap",
            enabled = state.running,
            onClick = { repo.lap() },
            modifier = Modifier.weight(1f),
        )
        Surface(
            onClick = { if (state.running) repo.pause() else repo.start() },
            modifier = Modifier.size(if (compact) 64.dp else 78.dp),
            shape = CircleShape,
            color = tokens.accent,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    if (state.running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    if (state.running) "Pause" else "Start",
                    tint = tokens.onAccent,
                    modifier = Modifier.size(if (compact) 28.dp else 34.dp),
                )
            }
        }
        CircleAction(
            icon = Icons.Rounded.Refresh,
            label = "Reset",
            enabled = elapsed > 0 || state.laps.isNotEmpty(),
            onClick = { repo.reset() },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun LapList(state: StopwatchState, modifier: Modifier = Modifier) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
        modifier = modifier,
    ) {
        items(state.laps, key = { it.index }) { lap ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "#${lap.index}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(52.dp),
                )
                Text(
                    Formats.stopwatch(lap.splitMs),
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    Formats.stopwatch(lap.totalMs),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            HairlineDivider()
        }
    }
}

@Composable
private fun CircleAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalYsTokens.current
    Box(
        modifier
            .height(52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(tokens.chip)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                icon, label,
                tint = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(19.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                label,
                style = MaterialTheme.typography.titleSmall,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
            )
        }
    }
}
