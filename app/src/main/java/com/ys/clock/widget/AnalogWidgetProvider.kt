package com.ys.clock.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.widget.RemoteViews
import com.ys.clock.MainActivity
import com.ys.clock.R
import com.ys.clock.data.SettingsRepository
import com.ys.clock.ui.theme.Accents
import androidx.compose.ui.graphics.toArgb
import java.time.LocalTime

/**
 * Analog widget that mirrors the launcher icon: same dial, same hands, redrawn
 * once a minute by [WidgetScheduler].
 */
class AnalogWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { update(context, manager, it) }
        WidgetScheduler.scheduleNext(context)
    }

    override fun onEnabled(context: Context) {
        WidgetScheduler.scheduleNext(context)
    }

    override fun onDisabled(context: Context) {
        WidgetScheduler.cancel(context)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, newOptions: android.os.Bundle) {
        update(context, manager, id)
    }

    fun update(context: Context, manager: AppWidgetManager, id: Int) {
        val night = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val accent = Accents.getOrElse(SettingsRepository.get(context).current.accent) { Accents[0] }.color.toArgb()
        val now = LocalTime.now()
        // Render at the size the widget is actually laid out at, capped so a
        // resized 4x4 widget does not allocate a huge bitmap every minute.
        val options = manager.getAppWidgetOptions(id)
        val widthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 130)
            .coerceAtLeast(110)
        val size = (widthDp * context.resources.displayMetrics.density).toInt().coerceIn(180, 640)
        val bitmap: Bitmap = ClockFaceRenderer.render(size, now.hour, now.minute, accent, dark = night)

        val views = RemoteViews(context.packageName, R.layout.widget_analog)
        views.setImageViewBitmap(R.id.widget_clock_image, bitmap)
        views.setOnClickPendingIntent(
            R.id.widget_root,
            PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra("open_tab", "world")
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            ),
        )
        manager.updateAppWidget(id, views)
    }

    companion object {
        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, AnalogWidgetProvider::class.java))
            ids.forEach { AnalogWidgetProvider().update(context, manager, it) }
        }
    }
}
