package com.ys.clock.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Tiny helper so repositories can expose an immutable list as a [StateFlow]. */
class MutableStateFlowList<T>(initial: List<T>) {
    private val _flow = MutableStateFlow(initial)
    val flow: StateFlow<List<T>> = _flow.asStateFlow()
    fun current(): List<T> = _flow.value
    fun set(list: List<T>) { _flow.value = list }
}
