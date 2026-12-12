package com.ys.clock.data

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class Lap(val index: Int, val totalMs: Long, val splitMs: Long)

data class StopwatchState(
    val running: Boolean = false,
    val accumulatedMs: Long = 0L,
    val startedAt: Long = 0L,
    val laps: List<Lap> = emptyList(),
) {
    fun elapsed(now: Long = SystemClock.elapsedRealtime()): Long =
        if (running) accumulatedMs + (now - startedAt).coerceAtLeast(0L) else accumulatedMs
}

class StopwatchRepository private constructor(context: Context) {

    private val prefs: SharedPreferences? =
        runCatching { context.getSharedPreferences("ys_stopwatch", Context.MODE_PRIVATE) }.getOrNull()
    private val _state = MutableStateFlow(load())
    val state: StateFlow<StopwatchState> = _state.asStateFlow()

    private fun load(): StopwatchState = runCatching {
        val raw = prefs?.getString("value", null) ?: return StopwatchState()
        val o = JSONObject(raw)
        val lapsArr = o.optJSONArray("laps") ?: JSONArray()
        val laps = (0 until lapsArr.length()).map {
            val l = lapsArr.getJSONObject(it)
            Lap(l.optInt("index"), l.optLong("total"), l.optLong("split"))
        }
        StopwatchState(
            running = o.optBoolean("running"),
            accumulatedMs = o.optLong("accumulated"),
            startedAt = o.optLong("startedAt"),
            laps = laps,
        )
    }.getOrDefault(StopwatchState())

    private fun persist(state: StopwatchState) {
        val o = JSONObject().apply {
            put("running", state.running)
            put("accumulated", state.accumulatedMs)
            put("startedAt", state.startedAt)
            val arr = JSONArray()
            state.laps.forEach {
                arr.put(JSONObject().put("index", it.index).put("total", it.totalMs).put("split", it.splitMs))
            }
            put("laps", arr)
        }
        runCatching { prefs?.edit()?.putString("value", o.toString())?.apply() }
        _state.value = state
    }

    fun start() {
        val s = _state.value
        if (s.running) return
        persist(s.copy(running = true, startedAt = SystemClock.elapsedRealtime()))
    }

    fun pause() {
        val s = _state.value
        if (!s.running) return
        persist(s.copy(running = false, accumulatedMs = s.elapsed(), startedAt = 0L))
    }

    fun reset() = persist(StopwatchState())

    fun lap() {
        val s = _state.value
        if (!s.running) return
        val total = s.elapsed()
        val previous = s.laps.lastOrNull()?.totalMs ?: 0L
        val lap = Lap(s.laps.size + 1, total, total - previous)
        persist(s.copy(laps = listOf(lap) + s.laps))
    }

    companion object {
        @Volatile private var instance: StopwatchRepository? = null
        fun get(context: Context): StopwatchRepository = instance ?: synchronized(this) {
            instance ?: StopwatchRepository(context.applicationContext).also { instance = it }
        }
    }
}
