package com.ys.clock.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import java.time.ZonedDateTime

class AlarmRepository private constructor(context: Context) {

    private val prefs: SharedPreferences? =
        runCatching { context.getSharedPreferences("ys_alarms", Context.MODE_PRIVATE) }.getOrNull()
    private val _alarms = MutableStateFlowList(load())
    val alarms: kotlinx.coroutines.flow.StateFlow<List<Alarm>> = _alarms.flow

    private fun load(): List<Alarm> = runCatching {
        val raw = prefs?.getString("items", null) ?: return emptyList()
        val arr = JSONArray(raw)
        (0 until arr.length()).map { Alarm.fromJson(arr.getJSONObject(it)) }
    }.getOrDefault(emptyList())

    private fun persist(list: List<Alarm>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        runCatching { prefs?.edit()?.putString("items", arr.toString())?.apply() }
        _alarms.set(list)
    }

    fun upsert(alarm: Alarm): Alarm {
        val list = _alarms.current().toMutableList()
        val index = list.indexOfFirst { it.id == alarm.id }
        // Editing the time or the repeat days invalidates a pending snooze; see
        // Alarm.afterEdit. Done here rather than in the editor so every caller
        // (editor, quick add, a future import) gets the same rule.
        val existing = if (index >= 0) list[index] else null
        val edited = existing?.afterEdit(alarm) ?: alarm
        val stored = if (edited.id == 0L) edited.copy(id = Ids.next()) else edited
        if (index >= 0) list[index] = stored else list.add(stored)
        persist(list.sortedWith(compareBy({ it.hour }, { it.minute })))
        return stored
    }

    fun setEnabled(id: Long, enabled: Boolean) {
        persist(_alarms.current().map {
            if (it.id == id) it.copy(enabled = enabled, snoozeUntil = if (enabled) it.snoozeUntil else 0L) else it
        })
    }

    /** Snoozes a ringing alarm: it rings again [minutes] from now. */
    fun snooze(id: Long, minutes: Int) {
        val now = System.currentTimeMillis()
        persist(_alarms.current().map { if (it.id == id) it.afterSnooze(minutes, now) else it })
    }

    fun delete(id: Long) {
        persist(_alarms.current().filterNot { it.id == id })
    }

    fun get(id: Long): Alarm? = _alarms.current().firstOrNull { it.id == id }

    fun nextAlarm(): Pair<Alarm, ZonedDateTime>? {
        val now = ZonedDateTime.now()
        return _alarms.current().filter { it.enabled }
            .map { it to it.nextRing(now) }
            .minByOrNull { it.second.toInstant() }
    }

    /** An alarm started ringing. See [Alarm.afterFired]. */
    fun markFired(id: Long) {
        persist(_alarms.current().mapNotNull { if (it.id == id) it.afterFired() else it })
    }

    /** The user dismissed it. See [Alarm.afterDismiss]; null deletes the row. */
    fun dismiss(id: Long) {
        persist(_alarms.current().mapNotNull { if (it.id == id) it.afterDismiss() else it })
    }

    companion object {
        @Volatile private var instance: AlarmRepository? = null
        fun get(context: Context): AlarmRepository = instance ?: synchronized(this) {
            instance ?: AlarmRepository(context.applicationContext).also { instance = it }
        }
    }
}
