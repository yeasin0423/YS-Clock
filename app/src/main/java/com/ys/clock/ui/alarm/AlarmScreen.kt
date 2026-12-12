package com.ys.clock.ui.alarm

import android.app.AlarmManager
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ys.clock.MainActivity
import com.ys.clock.alarm.AlarmScheduler
import com.ys.clock.data.Alarm
import com.ys.clock.data.AlarmRepository
import com.ys.clock.data.Formats
import com.ys.clock.data.Settings
import com.ys.clock.ui.ClockText
import com.ys.clock.ui.EmptyState
import com.ys.clock.ui.HeaderIconButton
import com.ys.clock.ui.OneUiClickableCard
import com.ys.clock.ui.OneUiSwitch
import com.ys.clock.ui.ScreenHeader
import com.ys.clock.ui.common.contentMaxWidth
import com.ys.clock.ui.theme.LocalYsTokens
import kotlinx.coroutines.delay
import java.time.ZonedDateTime

@Composable
fun AlarmScreen(
    settings: Settings,
    is24Hour: Boolean,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val repo = remember { AlarmRepository.get(context) }
    val alarms by repo.alarms.collectAsStateWithLifecycle()
    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    // The open editor is remembered by alarm id, so rotating the phone does not
    // throw away the sheet the user was working in.
    var editorOpen by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableLongStateOf(-1L) }
    val editing = alarms.firstOrNull { it.id == editingId }

    // The header only shows hours and minutes and the countdown only minutes,
    // so a 15 s tick aligned to the wall clock is enough and saves 14 wake-ups
    // per second-window compared to a 1 s loop.
    LaunchedEffect(Unit) {
        while (true) {
            now = ZonedDateTime.now()
            delay(15_000L - (System.currentTimeMillis() % 15_000L))
        }
    }

    val exactAllowed = remember {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) true
        else context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() ?: true
    }

    val next = remember(alarms, now) {
        alarms.filter { it.enabled }
            .map { it to it.nextRing(now) }
            .minByOrNull { it.second.toInstant() }
    }

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        // Capped and centred so landscape and tablets do not stretch the rows
        // across the whole screen.
        Column(Modifier.widthIn(max = contentMaxWidth()).fillMaxHeight()) {
            ScreenHeader(
                title = "Alarm",
                subtitle = Formats.fullDate(now),
                actions = {
                    HeaderIconButton(Icons.Rounded.Settings, "Settings", onOpenSettings)
                },
            )
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (!exactAllowed) {
                    item("permission") { ExactAlarmCard { MainActivity.exactAlarmSettingsIntent(context)?.let { context.startActivity(it) } } }
                }
                next?.let { (alarm, trigger) ->
                    item("next") {
                        NextAlarmCard(alarm, trigger, now, is24Hour)
                    }
                }
                items(alarms, key = { it.id }) { alarm ->
                    AlarmRow(
                        alarm = alarm,
                        is24Hour = is24Hour,
                        onToggle = { enabled ->
                            repo.setEnabled(alarm.id, enabled)
                            AlarmScheduler.rescheduleAll(context)
                        },
                        onClick = {
                            editingId = alarm.id
                            editorOpen = true
                        },
                    )
                }
                if (alarms.isEmpty()) {
                    item("empty") {
                        Box(Modifier.fillMaxWidth().padding(top = 90.dp)) {
                            EmptyState(
                                icon = Icons.Rounded.Alarm,
                                title = "No alarms",
                                message = "Tap the + button to set your first alarm.",
                            )
                        }
                    }
                }
            }
        }

        Surface(
            onClick = {
                editingId = -1L
                editorOpen = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 22.dp, bottom = 24.dp)
                .size(60.dp),
            shape = CircleShape,
            color = LocalYsTokens.current.accent,
            shadowElevation = 8.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Rounded.Add, "Add alarm",
                    tint = LocalYsTokens.current.onAccent,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    }

    AnimatedVisibility(
        visible = editorOpen,
        enter = fadeIn(tween(160)),
        exit = fadeOut(tween(120)),
    ) {
        AlarmEditor(
            initial = editing,
            settings = settings,
            onDismiss = { editorOpen = false },
            onSave = { alarm ->
                repo.upsert(alarm)
                AlarmScheduler.rescheduleAll(context)
                editorOpen = false
                editingId = -1L
            },
            onDelete = { alarm ->
                repo.delete(alarm.id)
                AlarmScheduler.rescheduleAll(context)
                editorOpen = false
                editingId = -1L
            },
        )
    }
}

@Composable
private fun ExactAlarmCard(onAllow: () -> Unit) {
    val tokens = LocalYsTokens.current
    OneUiClickableCard(onClick = onAllow, contentPadding = PaddingValues(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.WarningAmber, null, tint = tokens.warning, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Allow exact alarms",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    "Otherwise alarms may ring late.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text("Allow", style = MaterialTheme.typography.labelLarge, color = tokens.accent)
        }
    }
}

@Composable
private fun NextAlarmCard(alarm: Alarm, trigger: ZonedDateTime, now: ZonedDateTime, is24Hour: Boolean) {
    val tokens = LocalYsTokens.current
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    listOf(tokens.accent.copy(alpha = 0.16f), tokens.accent.copy(alpha = 0.05f)),
                ),
            ),
    ) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(42.dp).clip(CircleShape).background(tokens.accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Alarm, null, tint = tokens.accent, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Next alarm",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        Formats.time(alarm.hour, alarm.minute, is24Hour),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (!is24Hour) {
                        Spacer(Modifier.width(4.dp))
                        Text(
                            Formats.period(alarm.hour, false),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 3.dp),
                        )
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    Formats.untilText(trigger.toInstant(), now.toInstant()),
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.accent,
                )
                if (alarm.snoozeUntil > now.toInstant().toEpochMilli()) {
                    Text(
                        "Snoozed",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun AlarmRow(
    alarm: Alarm,
    is24Hour: Boolean,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit,
) {
    val tokens = LocalYsTokens.current
    OneUiClickableCard(onClick = onClick, contentPadding = PaddingValues(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    ClockText(
                        text = Formats.time(alarm.hour, alarm.minute, is24Hour),
                        size = 44,
                        color = if (alarm.enabled) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        },
                    )
                    if (!is24Hour) {
                        Spacer(Modifier.width(5.dp))
                        Text(
                            Formats.period(alarm.hour, false),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 7.dp),
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    alarm.label.ifBlank { "Alarm" },
                    style = MaterialTheme.typography.titleMedium,
                    color = if (alarm.enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        alarm.repeatSummary(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (alarm.snoozeUntil > System.currentTimeMillis()) {
                        Spacer(Modifier.width(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.Snooze, null,
                                tint = tokens.accent,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                " snoozed",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.accent,
                            )
                        }
                    }
                }
            }
            OneUiSwitch(checked = alarm.enabled, onCheckedChange = onToggle)
        }
    }
}
