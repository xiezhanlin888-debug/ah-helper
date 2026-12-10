package com.ah.helper.ai

import android.graphics.Bitmap
import com.ah.helper.util.Bus
import com.ah.helper.util.Prefs
import okhttp3.OkHttpClient
import okhttp3.Request
import org.tensorflow.lite.Interpreter
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest

/**
 * 本地图像识别模型（TFLite）。
 *
 * 模型不打包进 APK：
 *   1) 设置页填模型 URL 与 SHA-256 → 首次运行下载到 files/models/cards.tflite
 *   2) 也可直接把模型放进 files/models/cards.tflite
 *
 * 输入  [1,64,64,3]  float32，归一化 0..1（牌面区域裁剪后缩放）
 * 输出  [1,13]       点数概率：A,2..10,J,Q,K
 */
object LocalModel {

    private var interpreter: Interpreter? = null
    private val labels = listOf("A","2","3","4","5","6","7","8","9","10","J","Q","K")
    private const val SIZE = 64

    val ready: Boolean get() = interpreter != null

    fun dir(ctx: android.content.Context): File = File(ctx.filesDir, "models").apply { mkdirs() }
    fun file(ctx: android.content.Context): File = File(dir(ctx), "cards.tflite")

    fun load(ctx: android.content.Context): Boolean {
        val f = file(ctx)
        if (!f.exists()) return false
        return runCatching {
            interpreter?.close()
            interpreter = Interpreter(f, Interpreter.Options().apply { setNumThreads(2) })
            true
        }.getOrDefault(false)
    }

    /** 后台下载模型并校验哈希。 */
    fun download(ctx: android.content.Context, url: String, sha: String, onDone: (Boolean) -> Unit) {
        Thread {
            val ok = runCatching {
                val client = OkHttpClient.Builder().build()
                val resp = client.newCall(Request.Builder().url(url).build()).execute()
                val bytes = resp.body?.bytes() ?: error("empty body")
                if (sha.isNotBlank()) {
                    val digest = MessageDigest.getInstance("SHA-256")
                        .digest(bytes).joinToString("") { "%02x".format(it) }
                    require(digest.equals(sha, ignoreCase = true)) { "sha256 mismatch" }
                }
                file(ctx).writeBytes(bytes)
                load(ctx)
            }.getOrDefault(false)
            Bus.post(Bus.Event.Log(if (ok) "模型就绪" else "模型下载失败"))
            onDone(ok)
        }.start()
    }

    /** 单张牌面分类，返回点数与置信度。 */
    fun classify(bmp: Bitmap): Pair<String, Float>? {
        val it0 = interpreter ?: return null
        val scaled = Bitmap.createScaledBitmap(bmp, SIZE, SIZE, true)
        val buf = ByteBuffer.allocateDirect(4 * SIZE * SIZE * 3).order(ByteOrder.nativeOrder())
        val px = IntArray(SIZE * SIZE)
        scaled.getPixels(px, 0, SIZE, 0, 0, SIZE, SIZE)
        for (it in px) {
            buf.putFloat((((it shr 16) and 0xFF) / 255f))
            buf.putFloat((((it shr 8) and 0xFF) / 255f))
            buf.putFloat(((it and 0xFF) / 255f))
        }
        buf.rewind()
        val out = Array(1) { FloatArray(13) }
        it0.run(buf, out)
        val probs = out[0]
        val best = probs.indices.maxByOrNull { probs[it] } ?: return null
        return labels[best] to probs[best]
    }
}
