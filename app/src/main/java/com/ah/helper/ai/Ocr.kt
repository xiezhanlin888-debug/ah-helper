package com.ah.helper.ai

import android.graphics.Bitmap
import android.graphics.RectF
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions

/** 区域 OCR：本地离线，40ms 量级。 */
object Ocr {

    private val client = TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())

    fun scan(bmp: Bitmap, zone: RectF, cb: (String) -> Unit) {
        val l = (zone.left * bmp.width).toInt().coerceIn(0, bmp.width - 1)
        val t = (zone.top * bmp.height).toInt().coerceIn(0, bmp.height - 1)
        val w = (zone.width() * bmp.width).toInt().coerceAtLeast(8)
        val h = (zone.height() * bmp.height).toInt().coerceAtLeast(8)
        val crop = Bitmap.createBitmap(
            bmp, l, t,
            minOf(w, bmp.width - l), minOf(h, bmp.height - t)
        )
        client.process(InputImage.fromBitmap(crop, 0))
            .addOnSuccessListener { cb(it.text) }
            .addOnFailureListener { cb("") }
    }
}
