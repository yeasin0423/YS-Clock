package com.ys.clock.data

import android.content.Context
import android.content.SharedPreferences
import android.text.format.DateFormat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.time.ZoneId
import java.util.TimeZone

data class Settings(
    val themeMode: Int = 0,
    val accent: Int = 0,
    val timeFormat: Int = 0,
    val snoozeMinutes: Int = 10,
    val alarmRamp: Boolean = true,
    val silenceAfter: Int = 10,
    val volumeButtons: Int = 0,
    val timerVibrate: Boolean = true,
    val dynamicIcon: Boolean = true,
    val showSeconds: Boolean = false,
    val keepScreenOn: Boolean = false,
    val homeZone: String = TimeZone.getDefault().id,
    /** Follow the system wallpaper palette (Material You) on Android 12+. */
    val monet: Boolean = true,
    /** 0 = buttons, 1 = sliders on the ringing alarm screen. */
    val alertStyle: Int = 0,
) {
    fun toJson() = JSONObject().apply {
        put("themeMode", themeMode); put("accent", accent); put("timeFormat", timeFormat)
        put("snoozeMinutes", snoozeMinutes); put("alarmRamp", alarmRamp)
        put("silenceAfter", silenceAfter); put("volumeButtons", volumeButtons)
        put("timerVibrate", timerVibrate); put("dynamicIcon", dynamicIcon)
        put("showSeconds", showSeconds); put("keepScreenOn", keepScreenOn)
        put("homeZone", homeZone); put("monet", monet); put("alertStyle", alertStyle)
    }

    companion object {
        fun fromJson(o: JSONObject, def: Settings) = Settings(
            themeMode = o.optInt("themeMode", def.themeMode),
            accent = o.optInt("accent", def.accent),
            timeFormat = o.optInt("timeFormat", def.timeFormat),
            snoozeMinutes = o.optInt("snoozeMinutes", def.snoozeMinutes),
            alarmRamp = o.optBoolean("alarmRamp", def.alarmRamp),
            silenceAfter = o.optInt("silenceAfter", def.silenceAfter),
            volumeButtons = o.optInt("volumeButtons", def.volumeButtons),
            timerVibrate = o.optBoolean("timerVibrate", def.timerVibrate),
            dynamicIcon = o.optBoolean("dynamicIcon", def.dynamicIcon),
            showSeconds = o.optBoolean("showSeconds", def.showSeconds),
            keepScreenOn = o.optBoolean("keepScreenOn", def.keepScreenOn),
            homeZone = o.optString("homeZone", def.homeZone),
            monet = o.optBoolean("monet", def.monet),
            alertStyle = o.optInt("alertStyle", def.alertStyle),
        )
    }
}

class SettingsRepository private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences? =
        runCatching { appContext.getSharedPreferences("ys_settings", Context.MODE_PRIVATE) }.getOrNull()
    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    private fun load(): Settings = runCatching {
        val raw = prefs?.getString("value", null) ?: return Settings()
        Settings.fromJson(JSONObject(raw), Settings())
    }.getOrDefault(Settings())

    fun update(transform: (Settings) -> Settings) {
        val next = transform(_settings.value)
        runCatching { prefs?.edit()?.putString("value", next.toJson().toString())?.apply() }
        _settings.value = next
    }

    val current: Settings get() = _settings.value

    /** Honours the in-app override first, then the system 24-hour setting. */
    fun is24Hour(): Boolean = when (_settings.value.timeFormat) {
        1 -> false
        2 -> true
        else -> DateFormat.is24HourFormat(appContext)
    }

    fun zone(id: String = _settings.value.homeZone): ZoneId =
        runCatching { ZoneId.of(id) }.getOrDefault(ZoneId.systemDefault())

    companion object {
        @Volatile private var instance: SettingsRepository? = null
        fun get(context: Context): SettingsRepository = instance ?: synchronized(this) {
            instance ?: SettingsRepository(context.applicationContext).also { instance = it }
        }
    }
}
