package com.ys.clock.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** True when the window is wider than it is tall. */
@Composable
@ReadOnlyComposable
fun isLandscape(): Boolean {
    val configuration = LocalConfiguration.current
    return configuration.screenWidthDp > configuration.screenHeightDp
}

/** Width cap for phone-shaped content: wider in landscape for two-column layouts. */
@Composable
@ReadOnlyComposable
fun contentMaxWidth(): Dp = if (isLandscape()) 820.dp else 640.dp

/** True when there is very little vertical room (phones in landscape). */
@Composable
@ReadOnlyComposable
fun isShortScreen(): Boolean = LocalConfiguration.current.screenHeightDp < 480

/**
 * Keeps phone-shaped content readable on wide windows: the column is capped and
 * centred instead of stretching edge to edge in landscape or on a tablet.
 */
@Composable
fun CenteredContent(
    maxWidth: Dp = 640.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.widthIn(max = maxWidth).fillMaxSize(), content = content)
    }
}
