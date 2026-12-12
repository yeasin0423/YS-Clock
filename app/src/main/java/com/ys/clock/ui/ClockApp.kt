package com.ys.clock.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ys.clock.data.Settings
import com.ys.clock.ui.alarm.AlarmScreen
import com.ys.clock.ui.common.isLandscape
import com.ys.clock.ui.settings.SettingsScreen
import com.ys.clock.ui.stopwatch.StopwatchScreen
import com.ys.clock.ui.theme.LocalYsTokens
import com.ys.clock.ui.timer.TimerScreen
import com.ys.clock.ui.world.WorldClockScreen
import kotlinx.coroutines.flow.MutableStateFlow

enum class ClockTab(val label: String, val icon: ImageVector, val key: String) {
    ALARM("Alarm", Icons.Rounded.Alarm, "alarm"),
    WORLD("World clock", Icons.Rounded.Public, "world"),
    TIMER("Timer", Icons.Rounded.HourglassBottom, "timer"),
    STOPWATCH("Stopwatch", Icons.Rounded.Timer, "stopwatch"),
}

/** Lets widgets, notifications and intents ask the UI to switch tabs. */
object NavBus {
    val requests = MutableStateFlow<String?>(null)

    fun open(tab: String) {
        requests.value = tab
    }

    /**
     * Takes a request that arrived before the UI was built and clears it.
     *
     * This is what keeps a widget tap from flashing the wrong screen. The
     * intent is handled in [com.ys.clock.MainActivity.onCreate], i.e. before
     * the first composition, so the request is already sitting here when
     * [ClockApp] is first composed. Reading it synchronously lets the very
     * first frame be the alarm tab. Going through the flow instead would
     * compose the home tab first and only then jump, which is the visible
     * "world clock, then alarm" flicker.
     */
    fun consumePending(): String? {
        val pending = requests.value ?: return null
        requests.value = null
        return pending
    }
}

/**
 * Tab the app opens on. The world clock is the first thing you see; alarms are
 * one tap away. Change this one line to change the landing tab.
 */
private val HOME_TAB = ClockTab.WORLD.ordinal

@Composable
fun ClockApp(settings: Settings) {
    // Start on the tab the launch intent asked for, before anything is drawn.
    // A widget tap therefore paints the alarm tab as the first frame instead of
    // painting the home tab and switching a frame later.
    var tabIndex by rememberSaveable {
        mutableIntStateOf(
            NavBus.consumePending()
                ?.let { key -> ClockTab.entries.indexOfFirst { it.key == key } }
                ?.takeIf { it >= 0 }
                ?: HOME_TAB
        )
    }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val is24Hour = remember(settings.timeFormat) {
        when (settings.timeFormat) {
            1 -> false
            2 -> true
            else -> android.text.format.DateFormat.is24HourFormat(context)
        }
    }

    BackHandler(enabled = showSettings) { showSettings = false }
    BackHandler(enabled = !showSettings && tabIndex != HOME_TAB) { tabIndex = HOME_TAB }

    LaunchedEffect(Unit) {
        NavBus.requests.collect { request ->
            if (request != null) {
                val index = ClockTab.entries.indexOfFirst { it.key == request }
                if (index >= 0) tabIndex = index
                NavBus.requests.value = null
            }
        }
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                OneUiBottomBar(
                    selected = tabIndex,
                    onSelect = {
                        if (tabIndex == it) showSettings = false else tabIndex = it
                    },
                )
            },
        ) { padding ->
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(bottom = padding.calculateBottomPadding())
                    .statusBarsPadding()
                    // Landscape puts the navigation bar and any display cutout on
                    // the sides, so reserve that space horizontally as well.
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            ) {
                AnimatedContent(
                    targetState = tabIndex,
                    transitionSpec = {
                        (fadeIn(tween(190)) + slideInVertically(tween(190)) { it / 40 })
                            .togetherWith(fadeOut(tween(110)))
                    },
                    label = "tab",
                ) { index ->
                    when (ClockTab.entries[index]) {
                        ClockTab.ALARM -> AlarmScreen(
                            settings = settings,
                            is24Hour = is24Hour,
                            onOpenSettings = { showSettings = true },
                        )
                        ClockTab.WORLD -> WorldClockScreen(
                            settings = settings,
                            is24Hour = is24Hour,
                            onOpenSettings = { showSettings = true },
                        )
                        ClockTab.TIMER -> TimerScreen(
                            is24Hour = is24Hour,
                            onOpenSettings = { showSettings = true },
                        )
                        ClockTab.STOPWATCH -> StopwatchScreen(onOpenSettings = { showSettings = true })
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showSettings,
            enter = slideInHorizontally(tween(260)) { it } + fadeIn(tween(200)),
            exit = slideOutHorizontally(tween(220)) { it } + fadeOut(tween(160)),
        ) {
            Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                SettingsScreen(settings = settings, onBack = { showSettings = false })
            }
        }
    }
}

@Composable
private fun OneUiBottomBar(selected: Int, onSelect: (Int) -> Unit) {
    val tokens = LocalYsTokens.current
    // Landscape leaves barely 360dp of height, so the bar sheds its padding and
    // shrinks its icons instead of eating a fifth of the screen.
    val compact = isLandscape()
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column {
            Box(Modifier.fillMaxWidth().height(1.dp).background(tokens.hairline))
            Row(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .navigationBarsPadding()
                    .padding(vertical = if (compact) 2.dp else 6.dp),
            ) {
                ClockTab.entries.forEachIndexed { index, tab ->
                    val active = index == selected
                    val pillAlpha by animateFloatAsState(if (active) 1f else 0f, tween(180), label = "pill")
                    val interaction = remember { MutableInteractionSource() }
                    Column(
                        Modifier
                            .weight(1f)
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                            ) { onSelect(index) }
                            .padding(vertical = if (compact) 0.dp else 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier
                                .size(width = 54.dp, height = if (compact) 24.dp else 30.dp)
                                .background(
                                    tokens.accentSoft.copy(alpha = tokens.accentSoft.alpha * pillAlpha),
                                    RoundedCornerShape(15.dp),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                tab.icon,
                                tab.label,
                                tint = if (active) tokens.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(if (compact) 19.dp else 21.dp),
                            )
                        }
                        Spacer(Modifier.height(if (compact) 1.dp else 3.dp))
                        Text(
                            tab.label,
                            fontSize = if (compact) 9.5.sp else 10.5.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (active) tokens.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.alpha(if (active) 1f else 0.85f),
                        )
                    }
                }
            }
        }
    }
}
