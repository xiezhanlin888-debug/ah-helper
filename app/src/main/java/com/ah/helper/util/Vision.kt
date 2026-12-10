package com.ah.helper.util

import android.graphics.Bitmap
import com.ah.helper.ai.CloudAI
import com.ah.helper.ai.LocalModel
import com.ah.helper.ai.Ocr
import com.ah.helper.core.Baccarat
import com.ah.helper.core.Table
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 识别融合管线，优先级：
 *   ① 本地模型（最准最快，需下载模型）
 *   ② 区域 OCR（离线兜底）
 *   ③ 云端视觉模型（准确率最高，可开关）
 *
 * 三路都走同一套解析，结果进 Table。
 */
object Vision {

    private val busy = AtomicBoolean(false)
    private var lastText = ""
    private var lastAdviceAt = 0L

    private val RANK = Regex("(?<![0-9])(10|[2-9]|[AJQKajqk])(?![0-9])")

    fun start() {
        Frames.on { bmp -> analyze(bmp) }
    }

    /** 无障碍文本：作为新局触发器 + 兜底解析源 */
    fun ingestText(text: String) {
        if (text == lastText) return
        lastText = text
        val cards = parse(text)
        if (cards.size >= 4) {
            Table.ingest(cards.take(2), cards.drop(2).take(3))
        }
    }

    private fun analyze(frame: Bitmap) {
        if (!busy.compareAndSet(false, true)) return
        try {
            val pz = Profile.player() ?: return
            val bz = Profile.banker() ?: return

            if (LocalModel.ready) {
                val p = readZone(frame, pz)
                val b = readZone(frame, bz)
                if (p.size >= 2 && b.size >= 2) {
                    Table.ingest(p.take(3), b.take(3))
                    busy.set(false)
                    return
                }
            }

            Ocr.scan(frame, pz) { pt ->
                Ocr.scan(frame, bz) { bt ->
                    val p = parse(pt)
                    val b = parse(bt)
                    if (p.size >= 2 && b.size >= 2) {
                        Table.ingest(p.take(3), b.take(3))
                    } else if (Prefs.autoCloud) {
                        cloudFallback(frame)
                    }
                    busy.set(false)
                }
            }
        } catch (t: Throwable) {
            Bus.post(Bus.Event.Log("识别异常：${t.message}"))
            busy.set(false)
        }
    }

    private fun cloudFallback(frame: Bitmap) {
        Thread {
            val risk = CloudAI.analyze(frame) ?: return@Thread
            val p = risk.optJSONArray("player")?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: emptyList()
            val b = risk.optJSONArray("banker")?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: emptyList()
            if (p.size >= 2 && b.size >= 2) {
                Table.ingest(p.take(3), b.take(3))
                Bus.post(Bus.Event.Log("云端识别：${p.joinToString("")} vs ${b.joinToString("")}"))
            }
        }.start()
    }

    /** 从区域里逐格切牌并分类 */
    private fun readZone(frame: Bitmap, zone: android.graphics.RectF): List<String> {
        val l = (zone.left * frame.width).toInt()
        val t = (zone.top * frame.height).toInt()
        val w = (zone.width() * frame.width).toInt()
        val h = (zone.height() * frame.height).toInt()
        if (w < 40 || h < 20) return emptyList()

        val out = mutableListOf<String>()
        val cell = h
        var x = l
        while (x + cell <= l + w && out.size < 3) {
            val bmp = Bitmap.createBitmap(frame, x, t, minOf(cell, frame.width - x), minOf(h, frame.height - t))
            LocalModel.classify(bmp)?.let { (rank, conf) ->
                if (conf > 0.55f) out += rank
            }
            bmp.recycle()
            x += cell
        }
        return out
    }

    private fun parse(text: String): List<String> =
        RANK.findAll(text.uppercase()).map { it.value }.take(8).toList()

    fun tick() {
        val now = System.currentTimeMillis()
        if (now - lastAdviceAt < 1000) return
        lastAdviceAt = now
        Baccarat.refresh()
    }
}
