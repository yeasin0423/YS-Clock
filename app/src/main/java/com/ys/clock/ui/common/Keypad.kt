package com.ys.clock.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ys.clock.ui.theme.LocalYsTokens

/**
 * Samsung's numeric keypad: flat rounded keys, no borders, generous touch area.
 * Used by the alarm editor and the timer setup.
 */
@Composable
fun NumericKeypad(
    onDigit: (Int) -> Unit,
    onBackspace: () -> Unit,
    modifier: Modifier = Modifier,
    extraLabel: String? = null,
    extraSelected: Boolean = false,
    onExtra: () -> Unit = {},
    keyHeight: Dp = 56.dp,
    keyFontSize: Int = 24,
) {
    val tokens = LocalYsTokens.current
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf(extraLabel ?: "", "0", "⌫"),
    )
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { label ->
                    val isExtra = extraLabel != null && label == extraLabel
                    Box(
                        Modifier
                            .weight(1f)
                            .height(keyHeight)
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isExtra && extraSelected) tokens.accentSoft else Color.Transparent)
                            .clickable(enabled = label.isNotEmpty()) {
                                when (label) {
                                    "⌫" -> onBackspace()
                                    "" -> Unit
                                    else -> if (isExtra) onExtra() else label.toIntOrNull()?.let(onDigit)
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        when (label) {
                            "⌫" -> Icon(
                                Icons.Rounded.Backspace, "Backspace",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(24.dp),
                            )
                            "" -> Unit
                            else -> Text(
                                text = label,
                                fontSize = keyFontSize.sp,
                                fontWeight = FontWeight.Normal,
                                color = if (isExtra && extraSelected) tokens.accent else MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Large editable time, the way One UI renders it above the keypad. */
@Composable
fun TimeSegment(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fontSize: Int = 62,
) {
    val tokens = LocalYsTokens.current
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = text,
            fontSize = fontSize.sp,
            lineHeight = (fontSize * 1.1f).sp,
            fontWeight = FontWeight.Light,
            letterSpacing = (-fontSize * 0.03f).sp,
            color = if (selected) tokens.accent else MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
        )
        Box(
            Modifier
                .padding(top = 2.dp)
                .height(3.dp)
                .size(width = if (selected) (fontSize * 0.9f).dp else 0.dp, height = 3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(tokens.accent),
        )
    }
}
