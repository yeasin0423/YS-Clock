package com.ys.clock.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import kotlin.math.cos
import kotlin.math.sin

/**
 * Draws the analog widget face: a dark, slightly domed dial inside a hairline
 * ring, twelve small ticks, a thick accent hour hand, a white minute hand and a
 * glowing hub. Everything is proportional to the bitmap size, so a 2x2 and a
 * resized 3x3 widget look identical, just bigger.
 */
object ClockFaceRenderer {

    fun render(
        sizePx: Int,
        hour: Int,
        minute: Int,
        accent: Int,
        dark: Boolean = true,
        showTicks: Boolean = true,
    ): Bitmap {
        val size = sizePx.coerceAtLeast(64)
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = size / 2f
        val cy = size / 2f
        val r = size / 2f

        // Dial: nearly black, a touch lighter at the top like a domed crystal.
        val faceRadius = r * 0.965f
        val face = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = if (dark) {
                RadialGradient(
                    cx, cy - faceRadius * 0.35f, faceRadius * 1.45f,
                    intArrayOf(0xFF31343B.toInt(), 0xFF1C1E23.toInt(), 0xFF0B0C0F.toInt()),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP,
                )
            } else {
                RadialGradient(
                    cx, cy - faceRadius * 0.35f, faceRadius * 1.45f,
                    intArrayOf(0xFFFFFFFF.toInt(), 0xFFF3F4F7.toInt(), 0xFFDFE1E7.toInt()),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
        }
        canvas.drawCircle(cx, cy, faceRadius, face)

        // Hairline ring just inside the edge.
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = size * 0.006f
            color = if (dark) 0x33FFFFFF else 0x1A000000
        }
        canvas.drawCircle(cx, cy, faceRadius * 0.955f, ring)

        if (showTicks) {
            val tick = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                strokeCap = Paint.Cap.ROUND
            }
            for (i in 0 until 12) {
                val angle = Math.toRadians(i * 30.0 - 90.0)
                val major = i % 3 == 0
                val outer = faceRadius * 0.88f
                val inner = if (major) faceRadius * 0.79f else faceRadius * 0.835f
                tick.strokeWidth = if (major) size * 0.011f else size * 0.007f
                tick.color = if (dark) {
                    if (major) 0xAAFFFFFF.toInt() else 0x55FFFFFF
                } else {
                    if (major) 0xAA000000.toInt() else 0x44000000
                }
                canvas.drawLine(
                    cx + (cos(angle) * inner).toFloat(),
                    cy + (sin(angle) * inner).toFloat(),
                    cx + (cos(angle) * outer).toFloat(),
                    cy + (sin(angle) * outer).toFloat(),
                    tick,
                )
            }
        }

        val hourAngle = Math.toRadians((hour % 12 + minute / 60f) * 30.0 - 90.0)
        val minuteAngle = Math.toRadians(minute * 6.0 - 90.0)

        // Minute hand first so the hour hand sits on top of it.
        val minutePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (dark) 0xFFF7F8FA.toInt() else 0xFF1B1C20.toInt()
            strokeCap = Paint.Cap.ROUND
            strokeWidth = size * 0.052f
        }
        canvas.drawLine(
            cx - (cos(minuteAngle) * size * 0.022f).toFloat(),
            cy - (sin(minuteAngle) * size * 0.022f).toFloat(),
            cx + (cos(minuteAngle) * faceRadius * 0.70f).toFloat(),
            cy + (sin(minuteAngle) * faceRadius * 0.70f).toFloat(),
            minutePaint,
        )

        val hourPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            strokeCap = Paint.Cap.ROUND
            strokeWidth = size * 0.078f
        }
        canvas.drawLine(
            cx - (cos(hourAngle) * size * 0.012f).toFloat(),
            cy - (sin(hourAngle) * size * 0.012f).toFloat(),
            cx + (cos(hourAngle) * faceRadius * 0.48f).toFloat(),
            cy + (sin(hourAngle) * faceRadius * 0.48f).toFloat(),
            hourPaint,
        )

        // Soft glow under the hub, then the hub itself.
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, size * 0.085f,
                intArrayOf(0x66FFFFFF, 0x00FFFFFF),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(cx, cy, size * 0.085f, glow)
        val hub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (dark) 0xFFFFFFFF.toInt() else 0xFF16171B.toInt()
        }
        canvas.drawCircle(cx, cy, size * 0.034f, hub)
        val hubInner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (dark) 0xFF1B1C21.toInt() else 0xFFFFFFFF.toInt()
        }
        canvas.drawCircle(cx, cy, size * 0.013f, hubInner)

        return bmp
    }

    /** Small face used inside notifications or lists. */
    fun renderSimple(sizePx: Int, hour: Int, minute: Int, accent: Int): Bitmap =
        render(sizePx, hour, minute, accent, dark = true, showTicks = false)
}
