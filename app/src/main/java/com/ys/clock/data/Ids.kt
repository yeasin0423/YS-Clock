package com.ys.clock.data

/** Monotonic ids so two rows created in the same millisecond never collide. */
object Ids {
    private var last = 0L

    @Synchronized
    fun next(): Long {
        val now = System.currentTimeMillis()
        last = if (now > last) now else last + 1
        return last
    }
}
