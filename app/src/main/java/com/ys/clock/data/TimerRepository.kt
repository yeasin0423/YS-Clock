package com.ys.clock.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

enum class TimerState { IDLE, RUNNING, PAUSED, EXPIRED }

data class TimerItem(
    val id: Long,
    val label: String = "",
    val lengthMs: Long,
    /** Remaining time captured when the timer is not running. */
    val remainingMs: Long = lengthMs,
    /** Wall clock time at which a running timer expires. */
    val endAt: Long = 0L,
    val state: TimerState = TimerState.IDLE,
) {
    fun remaining(now: Long = System.currentTimeMillis()): Long = when (state) {
        TimerState.RUNNING -> (endAt - now).coerceAtLeast(0L)
        else -> remainingMs
    }

    fun progress(now: Long = System.currentTimeMillis()): Float {
        if (lengthMs <= 0L) return 0f
        return (remaining(now).toFloat() / lengthMs.toFloat()).coerceIn(0f, 1f)
    }

    val running: Boolean get() = state == TimerState.RUNNING

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("label", label); put("length", lengthMs)
        put("remaining", remainingMs); put("endAt", endAt); put("state", state.name)
    }

    companion object {
        fun fromJson(o: JSONObject) = TimerItem(
            id = o.optLong("id"),
            label = o.optString("label"),
            lengthMs = o.optLong("length"),
            remainingMs = o.optLong("remaining"),
            endAt = o.optLong("endAt"),
            state = runCatching { TimerState.valueOf(o.optString("state")) }.getOrDefault(TimerState.IDLE),
        )
    }
}

class TimerRepository private constructor(context: Context) {

    private val prefs: SharedPreferences? =
        runCatching { context.getSharedPreferences("ys_timers", Context.MODE_PRIVATE) }.getOrNull()
    private val store = MutableStateFlowList(load())
    val timers = store.flow

    private fun load(): List<TimerItem> = runCatching {
        val raw = prefs?.getString("items", null) ?: return emptyList()
        val arr = JSONArray(raw)
        (0 until arr.length()).map { TimerItem.fromJson(arr.getJSONObject(it)) }
    }.getOrDefault(emptyList())

    private fun persist(list: List<TimerItem>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        runCatching { prefs?.edit()?.putString("items", arr.toString())?.apply() }
        store.set(list)
    }

    fun add(lengthMs: Long, label: String = ""): TimerItem {
        val item = TimerItem(
            id = Ids.next(),
            label = label,
            lengthMs = lengthMs,
            remainingMs = lengthMs,
            endAt = System.currentTimeMillis() + lengthMs,
            state = TimerState.RUNNING,
        )
        persist(store.current() + item)
        return item
    }

    fun update(id: Long, transform: (TimerItem) -> TimerItem) {
        persist(store.current().map { if (it.id == id) transform(it) else it })
    }

    fun start(id: Long) = update(id) { t ->
        val remaining = if (t.remainingMs <= 0) t.lengthMs else t.remainingMs
        t.copy(state = TimerState.RUNNING, remainingMs = remaining, endAt = System.currentTimeMillis() + remaining)
    }

    fun pause(id: Long) = update(id) { t ->
        if (t.state != TimerState.RUNNING) t
        else t.copy(state = TimerState.PAUSED, remainingMs = t.remaining( ), endAt = 0L)
    }

    fun reset(id: Long) = update(id) { t ->
        t.copy(state = TimerState.IDLE, remainingMs = t.lengthMs, endAt = 0L)
    }

    fun addMinute(id: Long) = update(id) { t ->
        when (t.state) {
            TimerState.RUNNING -> t.copy(lengthMs = t.lengthMs + 60_000, endAt = t.endAt + 60_000)
            TimerState.EXPIRED, TimerState.IDLE -> t.copy(
                state = TimerState.RUNNING,
                lengthMs = t.lengthMs + 60_000,
                remainingMs = 60_000,
                endAt = System.currentTimeMillis() + 60_000,
            )
            TimerState.PAUSED -> t.copy(remainingMs = t.remainingMs + 60_000, lengthMs = t.lengthMs + 60_000)
        }
    }

    fun expire(id: Long) = update(id) { t -> t.copy(state = TimerState.EXPIRED, remainingMs = 0L, endAt = 0L) }

    fun delete(id: Long) = persist(store.current().filterNot { it.id == id })

    fun get(id: Long): TimerItem? = store.current().firstOrNull { it.id == id }

    fun hasRunning(): Boolean = store.current().any { it.state == TimerState.RUNNING }

    companion object {
        @Volatile private var instance: TimerRepository? = null
        fun get(context: Context): TimerRepository = instance ?: synchronized(this) {
            instance ?: TimerRepository(context.applicationContext).also { instance = it }
        }
    }
}
