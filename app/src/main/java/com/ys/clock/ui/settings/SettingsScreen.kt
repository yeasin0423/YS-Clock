package com.ys.clock.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.ui.platform.LocalContext
import com.ys.clock.data.Cities
import com.ys.clock.data.Settings
import com.ys.clock.data.SettingsRepository
import com.ys.clock.ui.HairlineDivider
import com.ys.clock.ui.HeaderIconButton
import com.ys.clock.ui.OneUiCard
import com.ys.clock.ui.SectionTitle
import com.ys.clock.ui.SegmentedPills
import com.ys.clock.ui.OneUiSwitch
import com.ys.clock.ui.SettingsRow
import com.ys.clock.ui.theme.Accents
import com.ys.clock.ui.common.contentMaxWidth
import com.ys.clock.ui.theme.LocalYsTokens

@Composable
fun SettingsScreen(
    settings: Settings,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val repo = remember { SettingsRepository.get(context) }
    var picker by remember { mutableStateOf<String?>(null) }

    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.TopCenter) {
    Column(Modifier.widthIn(max = contentMaxWidth()).fillMaxHeight()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HeaderIconButton(Icons.Rounded.ArrowBack, "Back", onBack)
            Spacer(Modifier.size(6.dp))
            Text(
                "Settings",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item("appearance") {
                Column {
                    SectionTitle("Appearance")
                    OneUiCard(contentPadding = PaddingValues(16.dp)) {
                        SegmentedPills(
                            options = listOf("System", "Light", "Dark"),
                            selected = settings.themeMode,
                            onSelect = { repo.update { s -> s.copy(themeMode = it) } },
                        )
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            HairlineDivider(startPadding = 0)
                            Spacer(Modifier.height(14.dp))
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "Wallpaper colours",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        "Match the Material You palette",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                OneUiSwitch(settings.monet, {
                                    repo.update { s -> s.copy(monet = it) }
                                })
                            }
                        }
                        val usesSystemPalette =
                            settings.monet && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                        Spacer(Modifier.height(18.dp))
                        Text(
                            "Accent colour",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            Modifier.fillMaxWidth().alpha(if (usesSystemPalette) 0.35f else 1f),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Accents.forEachIndexed { index, option ->
                                AccentDot(
                                    color = option.color,
                                    selected = !usesSystemPalette && settings.accent == index,
                                    onClick = {
                                        if (!usesSystemPalette) {
                                            repo.update { s -> s.copy(accent = index) }
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }

            item("time") {
                Column {
                    SectionTitle("Time and date")
                    OneUiCard(contentPadding = PaddingValues(0.dp)) {
                        Column(Modifier.padding(16.dp)) {
                            Text(
                                "Time format",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(10.dp))
                            SegmentedPills(
                                options = listOf("System", "12-hour", "24-hour"),
                                selected = settings.timeFormat,
                                onSelect = { repo.update { s -> s.copy(timeFormat = it) } },
                            )
                        }
                        HairlineDivider(startPadding = 16)
                        SettingsRow(
                            title = "Show seconds",
                            subtitle = "In the world clock face",
                            trailing = {
                                OneUiSwitch(settings.showSeconds, {
                                    repo.update { s -> s.copy(showSeconds = it) }
                                })
                            },
                        )
                        HairlineDivider(startPadding = 16)
                        SettingsRow(
                            title = "Home time zone",
                            subtitle = Cities.label(settings.homeZone),
                            onClick = { picker = "zone" },
                        )
                    }
                }
            }

            item("alarm") {
                Column {
                    SectionTitle("Alarms")
                    OneUiCard(contentPadding = PaddingValues(0.dp)) {
                        SettingsRow(
                            title = "Snooze length",
                            subtitle = "${settings.snoozeMinutes} minutes",
                            onClick = { picker = "snooze" },
                        )
                        HairlineDivider(startPadding = 16)
                        SettingsRow(
                            title = "Gradually increase volume",
                            subtitle = "Start quiet, get loud",
                            trailing = {
                                OneUiSwitch(settings.alarmRamp, {
                                    repo.update { s -> s.copy(alarmRamp = it) }
                                })
                            },
                        )
                        HairlineDivider(startPadding = 16)
                        SettingsRow(
                            title = "Silence after",
                            subtitle = "${settings.silenceAfter} minutes",
                            onClick = { picker = "silence" },
                        )
                        if (Build.VERSION.SDK_INT >= 34) {
                            HairlineDivider(startPadding = 16)
                            SettingsRow(
                                title = "Full-screen alerts",
                                subtitle = "Ring over the lock screen",
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(
                                                android.provider.Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                                                Uri.parse("package:${context.packageName}"),
                                            ),
                                        )
                                    }
                                },
                            )
                        }
                        HairlineDivider(startPadding = 16)
                        Column(Modifier.padding(16.dp)) {
                            Text(
                                "When an alarm rings",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(10.dp))
                            SegmentedPills(
                                options = listOf("Buttons", "Sliders"),
                                selected = settings.alertStyle,
                                onSelect = { repo.update { s -> s.copy(alertStyle = it) } },
                            )
                        }
                        HairlineDivider(startPadding = 16)
                        Column(Modifier.padding(16.dp)) {
                            Text(
                                "Volume buttons",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(10.dp))
                            SegmentedPills(
                                options = listOf("Snooze", "Dismiss", "Volume"),
                                selected = settings.volumeButtons,
                                onSelect = { repo.update { s -> s.copy(volumeButtons = it) } },
                            )
                        }
                    }
                }
            }

            item("timer") {
                Column {
                    SectionTitle("Timers")
                    OneUiCard(contentPadding = PaddingValues(0.dp)) {
                        SettingsRow(
                            title = "Vibrate when a timer ends",
                            trailing = {
                                OneUiSwitch(settings.timerVibrate, {
                                    repo.update { s -> s.copy(timerVibrate = it) }
                                })
                            },
                        )
                        HairlineDivider(startPadding = 16)
                        SettingsRow(
                            title = "Keep screen on while ringing",
                            trailing = {
                                OneUiSwitch(settings.keepScreenOn, {
                                    repo.update { s -> s.copy(keepScreenOn = it) }
                                })
                            },
                        )
                    }
                }
            }

            item("about") {
                Column {
                    SectionTitle("About")
                    OneUiCard(contentPadding = PaddingValues(0.dp)) {
                        SettingsRow(title = "Version", subtitle = "YS-Clock 1.3")
                        HairlineDivider(startPadding = 16)
                        SettingsRow(
                            title = "Built with Kotlin",
                            subtitle = "One UI inspired, independent of DeskClock",
                        )
                    }
                }
            }
        }
    }
    }

    when (picker) {
        "snooze" -> ChoiceDialog(
            title = "Snooze length",
            options = listOf(5, 10, 15, 20, 30).map { "$it minutes" },
            selected = listOf(5, 10, 15, 20, 30).indexOf(settings.snoozeMinutes),
            onSelect = { index ->
                repo.update { s -> s.copy(snoozeMinutes = listOf(5, 10, 15, 20, 30)[index]) }
                picker = null
            },
            onDismiss = { picker = null },
        )
        "silence" -> ChoiceDialog(
            title = "Silence after",
            options = listOf(1, 2, 5, 10, 15).map { if (it == 1) "1 minute" else "$it minutes" },
            selected = listOf(1, 2, 5, 10, 15).indexOf(settings.silenceAfter),
            onSelect = { index ->
                repo.update { s -> s.copy(silenceAfter = listOf(1, 2, 5, 10, 15)[index]) }
                picker = null
            },
            onDismiss = { picker = null },
        )
        "zone" -> ChoiceDialog(
            title = "Home time zone",
            options = Cities.allZones().take(40).map { Cities.label(it) },
            selected = Cities.allZones().take(40).indexOf(settings.homeZone),
            onSelect = { index ->
                repo.update { s -> s.copy(homeZone = Cities.allZones().take(40)[index]) }
                picker = null
            },
            onDismiss = { picker = null },
        )
    }
}

@Composable
private fun AccentDot(color: Color, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(color)
            .then(
                if (selected) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onBackground, CircleShape)
                else Modifier,
            )
            .clickable { onClick() },
    )
}

@Composable
private fun ChoiceDialog(
    title: String,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(18.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.heightIn(max = 300.dp)) {
                    options.forEachIndexed { index, option ->
                        item {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelect(index) }
                                    .padding(vertical = 12.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    option,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (index == selected) LocalYsTokens.current.accent
                                    else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
