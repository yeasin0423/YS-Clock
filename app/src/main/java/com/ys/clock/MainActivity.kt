package com.ys.clock

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.AlarmClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ys.clock.data.SettingsRepository
import com.ys.clock.ui.ClockApp
import com.ys.clock.ui.NavBus
import com.ys.clock.ui.theme.YsClockTheme

class MainActivity : ComponentActivity() {

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        // Route the launch intent before the first composition, so a widget tap
        // paints the requested tab as frame one (see NavBus.consumePending).
        // A recreation (rotation) hands back the very same Intent instance that
        // was already routed; routing it again would drag the user back to the
        // widget's tab. After a process death that memory is gone, so a widget
        // tap still lands where it should.
        if (savedInstanceState == null || intent !== lastRoutedIntent) handleIntent(intent)
        askForNotificationPermission()

        val repo = SettingsRepository.get(this)
        setContent {
            val settings by repo.settings.collectAsStateWithLifecycle()
            val dark = when (settings.themeMode) {
                1 -> false
                2 -> true
                else -> isSystemInDarkTheme()
            }
            YsClockTheme(darkTheme = dark, accentIndex = settings.accent, monet = settings.monet) {
                ClockApp(settings = settings)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        lastRoutedIntent = intent
        // The explicit extra wins; otherwise honour the public clock actions so
        // "open alarms" from a shortcut or another app lands on the right tab.
        val tab = intent.getStringExtra(EXTRA_OPEN_TAB) ?: when (intent.action) {
            AlarmClock.ACTION_SHOW_ALARMS -> TAB_ALARM
            AlarmClock.ACTION_SHOW_TIMERS -> TAB_TIMER
            else -> null
        }
        tab?.let { NavBus.open(it) }
    }

    private fun askForNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) {
            runCatching { notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }
        }
    }

    companion object {
        /** The intent this process already routed, used to ignore recreations. */
        private var lastRoutedIntent: Intent? = null

        /** Extra the widgets and notifications use to pick the landing tab. */
        const val EXTRA_OPEN_TAB = "open_tab"

        /** Values for [EXTRA_OPEN_TAB]; they match [com.ys.clock.ui.ClockTab.key]. */
        const val TAB_ALARM = "alarm"
        const val TAB_WORLD = "world"
        const val TAB_TIMER = "timer"
        const val TAB_STOPWATCH = "stopwatch"

        /** System screen that lets the app schedule exact alarms, when needed. */
        fun exactAlarmSettingsIntent(context: Context): Intent? {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
            val am = context.getSystemService(AlarmManager::class.java) ?: return null
            if (am.canScheduleExactAlarms()) return null
            return Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                .setData(android.net.Uri.parse("package:${context.packageName}"))
        }
    }
}
