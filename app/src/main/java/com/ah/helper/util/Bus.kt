package com.ah.helper.util

import android.os.Handler
import android.os.Looper

/** 极简主线程事件总线：识别层 → UI 层。 */
object Bus {
    private val main = Handler(Looper.getMainLooper())
    private val listeners = mutableListOf<(Event) -> Unit>()

    sealed class Event {
        data class Advice(val side: String, val ev: DoubleArray, val stake: Double) : Event()
        data class Cards(val player: List<String>, val banker: List<String>, val road: List<Char>) : Event()
        data class Log(val text: String) : Event()
        data class Status(val text: String) : Event()
    }

    fun on(l: (Event) -> Unit) { listeners += l }
    fun off(l: (Event) -> Unit) { listeners -= l }

    fun post(e: Event) = main.post { listeners.toList().forEach { it(e) } }
}
