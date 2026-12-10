package com.ah.helper.core

import android.graphics.Bitmap
import android.graphics.RectF

/**
 * 轻量自动定位：找画面中"高饱和 + 白底卡牌"的密集区域，作为牌区候选。
 * 用于没有手动标定时给出合理默认，不追求精确到像素。
 */
object Locator {

    fun detect(bmp: Bitmap): Pair<RectF, RectF>? {
        val w = bmp.width
        val h = bmp.height
        val step = 4
        val cols = IntArray(16)
        val rows = IntArray(16)

        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)

        for (y in 0 until h step step) {
            for (x in 0 until w step step) {
                val c = px[y * w + x]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                val bright = (r + g + b) / 3
                if (bright > 200 && maxOf(r, g, b) - minOf(r, g, b) < 40) {
                    cols[(x * 16 / w).coerceIn(0, 15)]++
                    rows[(y * 16 / h).coerceIn(0, 15)]++
                }
            }
        }

        val colPeak = cols.indices.maxByOrNull { cols[it] } ?: return null
        val rowPeak = rows.indices.maxByOrNull { rows[it] } ?: return null
        if (cols[colPeak] < 20) return null

        val cx = colPeak / 16f
        val cy = rowPeak / 16f
        val halfW = 0.20f
        val halfH = 0.14f

        val upper = RectF(
            (cx - halfW).coerceIn(0f, 0.8f),
            (cy - halfH * 2).coerceIn(0f, 0.8f),
            (cx + halfW).coerceIn(0.2f, 1f),
            (cy - halfH).coerceIn(0.2f, 1f)
        )
        val lower = RectF(
            (cx - halfW).coerceIn(0f, 0.8f),
            (cy + halfH).coerceIn(0f, 0.8f),
            (cx + halfW).coerceIn(0.2f, 1f),
            (cy + halfH * 2).coerceIn(0.2f, 1f)
        )
        return upper to lower
    }
}
