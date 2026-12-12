package com.ys.clock.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ys.clock.ui.theme.LocalYsTokens
import kotlinx.coroutines.delay
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.cos
import kotlin.math.sin

/**
 * Minimal analog face: hairline rim, 12 ticks, accent hour hand and a slim
 * minute hand. Matches the launcher icon's language without copying it.
 */
@Composable
fun AnalogClock(
    zone: ZoneId,
    modifier: Modifier = Modifier,
    size: Dp = 180.dp,
    showSeconds: Boolean = true,
    faceColor: Color? = null,
    rimColor: Color? = null,
    tickColor: Color? = null,
    hourHandColor: Color? = null,
    minuteHandColor: Color? = null,
) {
    val tokens = LocalYsTokens.current
    var now by remember { mutableStateOf(ZonedDateTime.now(zone)) }
    LaunchedEffect(zone) {
        while (true) {
            now = ZonedDateTime.now(zone)
            delay(if (showSeconds) 500 else 5_000)
        }
    }

    val face = faceColor ?: Color.Transparent
    val rim = rimColor ?: tokens.hairline
    val tick = tickColor ?: tokens.hairline
    val hourHand = hourHandColor ?: tokens.accent
    val minuteHand = minuteHandColor ?: androidx.compose.material3.MaterialTheme.colorScheme.onSurface

    Canvas(modifier.size(size)) {
        val radius = this.size.minDimension / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)

        if (face != Color.Transparent) drawCircle(face, radius, center)
        drawCircle(rim, radius - 1.dp.toPx(), center, style = Stroke(width = 1.5.dp.toPx()))

        // Hour ticks
        for (i in 0 until 12) {
            val angle = Math.toRadians((i * 30).toDouble() - 90)
            val major = i % 3 == 0
            val outer = radius * 0.90f
            val inner = if (major) radius * 0.80f else radius * 0.855f
            drawLine(
                color = if (major) tick.copy(alpha = 0.9f) else tick,
                start = center + Offset((cos(angle) * inner).toFloat(), (sin(angle) * inner).toFloat()),
                end = center + Offset((cos(angle) * outer).toFloat(), (sin(angle) * outer).toFloat()),
                strokeWidth = if (major) 2.4.dp.toPx() else 1.4.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        val hour = now.hour % 12
        val minute = now.minute
        val second = now.second

        val hourAngle = Math.toRadians((hour + minute / 60f) * 30.0 - 90.0)
        val minuteAngle = Math.toRadians((minute + second / 60f) * 6.0 - 90.0)
        val secondAngle = Math.toRadians(second * 6.0 - 90.0)

        hand(center, hourAngle, radius * 0.50f, 6.dp.toPx(), hourHand)
        hand(center, minuteAngle, radius * 0.72f, 4.5.dp.toPx(), minuteHand)
        if (showSeconds) hand(center, secondAngle, radius * 0.78f, 1.6.dp.toPx(), hourHand.copy(alpha = 0.55f))

        drawCircle(minuteHand, 4.dp.toPx(), center)
        drawCircle(face.takeIf { it != Color.Transparent } ?: Color.White, 1.6.dp.toPx(), center)
    }
}

private fun DrawScope.hand(center: Offset, angle: Double, length: Float, width: Float, color: Color) {
    drawLine(
        color = color,
        start = center,
        end = center + Offset((cos(angle) * length).toFloat(), (sin(angle) * length).toFloat()),
        strokeWidth = width,
        cap = StrokeCap.Round,
    )
}
