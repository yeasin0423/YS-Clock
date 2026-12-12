package com.ys.clock.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray

class WorldClockRepository private constructor(context: Context) {

    private val prefs: SharedPreferences? =
        runCatching { context.getSharedPreferences("ys_world", Context.MODE_PRIVATE) }.getOrNull()
    private val store = MutableStateFlowList(load())
    val zones = store.flow

    private fun load(): List<String> = runCatching {
        val raw = prefs?.getString("items", null) ?: return DEFAULT
        val arr = JSONArray(raw)
        (0 until arr.length()).map { arr.getString(it) }
    }.getOrDefault(DEFAULT)

    fun add(zoneId: String) {
        if (store.current().contains(zoneId)) return
        persist(store.current() + zoneId)
    }

    fun remove(zoneId: String) = persist(store.current().filterNot { it == zoneId })

    fun move(from: Int, to: Int) {
        val list = store.current().toMutableList()
        if (from !in list.indices || to !in list.indices) return
        val item = list.removeAt(from)
        list.add(to, item)
        persist(list)
    }

    private fun persist(list: List<String>) {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        runCatching { prefs?.edit()?.putString("items", arr.toString())?.apply() }
        store.set(list)
    }

    companion object {
        private val DEFAULT = listOf("Europe/London", "America/New_York", "Asia/Tokyo")
        @Volatile private var instance: WorldClockRepository? = null
        fun get(context: Context): WorldClockRepository = instance ?: synchronized(this) {
            instance ?: WorldClockRepository(context.applicationContext).also { instance = it }
        }
    }
}
