package com.ys.clock.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.ys.clock.MainActivity
import com.ys.clock.R

/**
 * The digital widget.
 *
 * There is one layout and one composition, so the widget looks the same at
 * every size and the weekday never jumps from one side to the other while it
 * is being resized. All the scaling happens in the layout itself, where every
 * line is auto-sized against the band it is actually given; nothing here reads
 * the dp values from [AppWidgetManager.getAppWidgetOptions], because several
 * launchers report a number far smaller than the frame they hand over.
 *
 * The layout uses framework views only. A custom ViewGroup cannot be used in a
 * widget: the launcher inflates the layout in its own process, and on several
 * launchers (Samsung One UI among them) that inflation uses the launcher's
 * class loader, so classes from this APK are not found and the widget fails
 * with "Can't load widget".
 *
 * The widget is monochrome white on purpose: no accent, no theme colours, so
 * it reads the same on any wallpaper and in either system theme. All the
 * provider does is set that white and the tap target.
 */
class DigitalWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { update(context, manager, it) }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        id: Int,
        newOptions: android.os.Bundle,
    ) {
        update(context, manager, id)
    }

    fun update(context: Context, manager: AppWidgetManager, id: Int) {
        val views = RemoteViews(context.packageName, R.layout.widget_digital)

        // White everywhere, in both themes. The layout already carries these
        // colours; setting them again here is what overwrites the dark text and
        // accent weekday that an existing widget may still hold from 1.6.
        views.setTextColor(R.id.widget_time, WHITE)
        views.setTextColor(R.id.widget_weekday, WHITE)
        views.setTextColor(R.id.widget_date, WHITE)

        val launch = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_OPEN_TAB, MainActivity.TAB_ALARM)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        views.setOnClickPendingIntent(R.id.widget_root, launch)
        manager.updateAppWidget(id, views)
    }

    fun refreshAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context) ?: return
        val ids = manager.getAppWidgetIds(ComponentName(context, this::class.java))
        ids.forEach { update(context, manager, it) }
    }

    companion object {
        private const val WHITE = 0xFFFFFFFF.toInt()

        fun refreshAll(context: Context) = DigitalWidgetProvider().refreshAll(context)
    }
}
