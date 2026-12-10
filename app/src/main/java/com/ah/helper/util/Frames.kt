package com.ah.helper.util

import android.graphics.Bitmap
import java.util.concurrent.atomic.AtomicReference

/** 只保留最新一帧，防止识别落后于画面。 */
object Frames {
    private val latest = AtomicReference<Bitmap?>(null)
    private val handlers = mutableListOf<(Bitmap) -> Unit>()
    private var running = false

    fun push(b: Bitmap) {
        latest.getAndSet(b)
        if (!running) { running = true; drain() }
    }

    fun on(h: (Bitmap) -> Unit) { handlers += h }

    private fun drain() {
        Thread {
            while (true) {
                val b = latest.getAndSet(null) ?: run { running = false; return@Thread }
                handlers.toList().forEach { runCatching { it(b) } }
            }
        }.start()
    }
}
