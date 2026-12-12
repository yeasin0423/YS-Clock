package com.ys.clock.ui.world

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ys.clock.data.Cities
import com.ys.clock.data.Formats
import com.ys.clock.data.Settings
import com.ys.clock.data.WorldClockRepository
import com.ys.clock.ui.ClockText
import com.ys.clock.ui.EmptyState
import com.ys.clock.ui.HeaderIconButton
import com.ys.clock.ui.HairlineDivider
import com.ys.clock.ui.OneUiCard
import com.ys.clock.ui.OneUiClickableCard
import com.ys.clock.ui.ScreenHeader
import com.ys.clock.ui.common.AnalogClock
import com.ys.clock.ui.common.contentMaxWidth
import com.ys.clock.ui.theme.LocalYsTokens
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

@Composable
fun WorldClockScreen(
    settings: Settings,
    is24Hour: Boolean,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val repo = remember { WorldClockRepository.get(context) }
    val zones by repo.zones.collectAsStateWithLifecycle()
    val home = remember(settings.homeZone) { runCatching { ZoneId.of(settings.homeZone) }.getOrDefault(ZoneId.systemDefault()) }
    var now by remember { mutableStateOf(Instant.now()) }
    var adding by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf<String?>(null) }

    // Seconds are only on screen when the user asks for them.
    LaunchedEffect(settings.showSeconds) {
        val period = if (settings.showSeconds) 1000L else 15_000L
        while (true) {
            now = Instant.now()
            delay(period - (System.currentTimeMillis() % period))
        }
    }

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = contentMaxWidth()).fillMaxHeight()) {
            ScreenHeader(
                title = "World clock",
                subtitle = "Home · ${Cities.cityOnly(home.id)}  ${Cities.gmtOffset(home.id, now)}",
                actions = { HeaderIconButton(Icons.Rounded.Settings, "Settings", onOpenSettings) },
            )
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item("hero") { HomeClockCard(home, now, is24Hour, settings.showSeconds) }
                items(zones, key = { it }) { zoneId ->
                    CityRow(
                        zoneId = zoneId,
                        home = home,
                        now = now,
                        is24Hour = is24Hour,
                        showSeconds = settings.showSeconds,
                        onClick = { removing = zoneId },
                    )
                }
                if (zones.isEmpty()) {
                    item("empty") {
                        Box(Modifier.fillMaxWidth().padding(top = 50.dp)) {
                            EmptyState(
                                icon = Icons.Rounded.LightMode,
                                title = "No cities yet",
                                message = "Add a city to see its local time next to yours.",
                            )
                        }
                    }
                }
            }
        }

        Surface(
            onClick = { adding = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 22.dp, bottom = 24.dp).size(60.dp),
            shape = CircleShape,
            color = LocalYsTokens.current.accent,
            shadowElevation = 8.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Add, "Add city", tint = LocalYsTokens.current.onAccent, modifier = Modifier.size(28.dp))
            }
        }
    }

    if (adding) {
        CityPickerDialog(
            onDismiss = { adding = false },
            onPick = { zone ->
                repo.add(zone)
                adding = false
            },
        )
    }

    removing?.let { zoneId ->
        Dialog(onDismissRequest = { removing = null }) {
            OneUiCard {
                Text(
                    "Remove ${Cities.cityOnly(zoneId)}?",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "It will disappear from your world clock.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        onClick = { removing = null },
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape = RoundedCornerShape(22.dp),
                        color = LocalYsTokens.current.chip,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("Cancel", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                    Surface(
                        onClick = {
                            repo.remove(zoneId)
                            removing = null
                        },
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.error,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                "Remove",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onError,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeClockCard(home: ZoneId, now: Instant, is24Hour: Boolean, showSeconds: Boolean) {
    val tokens = LocalYsTokens.current
    val local = ZonedDateTime.ofInstant(now, home)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    listOf(tokens.accent.copy(alpha = 0.15f), tokens.accent.copy(alpha = 0.03f)),
                ),
            ),
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            AnalogClock(
                zone = home,
                size = 116.dp,
                showSeconds = showSeconds,
                faceColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                rimColor = tokens.accent.copy(alpha = 0.35f),
            )
            Spacer(Modifier.width(20.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    Cities.cityOnly(home.id),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    ClockText(
                        // Seconds follow the same switch as the analog face, so
                        // both clocks stay in step.
                        text = Formats.time(
                            local.hour, local.minute, is24Hour,
                            if (showSeconds) local.second else null,
                        ),
                        // Seconds add two glyphs and a colon, so the digits drop a
                        // size step to keep the AM/PM label on the same line.
                        size = if (showSeconds) 34 else 48,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (!is24Hour) {
                        Text(
                            Formats.period(local.hour, false),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            // Never break "PM" into "P" / "M" on a narrow phone.
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(start = 4.dp, bottom = 7.dp),
                        )
                    }
                }
                Text(
                    "${Formats.shortDate(local)} · ${Cities.gmtOffset(home.id, now)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CityRow(
    zoneId: String,
    home: ZoneId,
    now: Instant,
    is24Hour: Boolean,
    showSeconds: Boolean,
    onClick: () -> Unit,
) {
    val zone = remember(zoneId) { runCatching { ZoneId.of(zoneId) }.getOrDefault(ZoneId.systemDefault()) }
    val local = ZonedDateTime.ofInstant(now, zone)
    val daytime = local.hour in 6..17
    OneUiClickableCard(onClick = onClick, contentPadding = PaddingValues(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    Cities.cityOnly(zoneId),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (daytime) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        "${Formats.dayRelation(zone, home, now)} · ${Formats.offsetText(zone, home, now)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(verticalAlignment = Alignment.Bottom) {
                ClockText(
                    text = Formats.time(
                        local.hour, local.minute, is24Hour,
                        if (showSeconds) local.second else null,
                    ),
                    size = if (showSeconds) 24 else 32,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!is24Hour) {
                    Text(
                        Formats.period(local.hour, false),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(start = 3.dp, bottom = 5.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CityPickerDialog(onDismiss: () -> Unit, onPick: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    val results = remember(query) { Cities.search(query, 80) }
    val tokens = LocalYsTokens.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.86f),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Add city",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    HeaderIconButton(Icons.Rounded.Close, "Close", onDismiss)
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(tokens.chip)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Rounded.Search, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            Box {
                                if (query.isEmpty()) {
                                    Text(
                                        "Search cities",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    )
                                }
                                inner()
                            }
                        },
                    )
                }
                Spacer(Modifier.height(12.dp))
                LazyColumn(Modifier.weight(1f)) {
                    items(results, key = { it }) { zoneId ->
                        val zone = remember(zoneId) { runCatching { ZoneId.of(zoneId) }.getOrDefault(ZoneId.systemDefault()) }
                        val local = ZonedDateTime.now(zone)
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onPick(zoneId) }
                                .padding(horizontal = 8.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    Cities.cityOnly(zoneId),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    Cities.gmtOffset(zoneId),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                Formats.time(local.hour, local.minute, is24 = true),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 16.sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.End,
                            )
                        }
                        HairlineDivider(startPadding = 8)
                    }
                }
            }
        }
    }
}
