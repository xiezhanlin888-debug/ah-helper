package com.ah.helper.svc

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import com.ah.helper.util.Frames

/**
 * MediaProjection 抓屏：半分辨率、5fps 推帧，足以识别且省电。
 */
class CaptureService : Service() {

    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private lateinit var thread: HandlerThread

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val data = intent?.getParcelableExtra<Intent>("data") ?: return START_NOT_STICKY
        startForeground(1, notification())

        thread = HandlerThread("cap").also { it.start() }
        val dm = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val code = intent.getIntExtra("code", android.app.Activity.RESULT_OK)
        projection = dm.getMediaProjection(code, data)

        val m = resources.displayMetrics
        val w = m.widthPixels / 2
        val h = m.heightPixels / 2

        reader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2)
        display = projection?.createVirtualDisplay(
            "ah-cap", w, h, m.densityDpi / 2,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader?.surface, null, Handler(thread.looper)
        )

        var last = 0L
        reader?.setOnImageAvailableListener({ r ->
            val now = System.currentTimeMillis()
            val img = r.acquireLatestImage() ?: return@setOnImageAvailableListener
            try {
                if (now - last >= 200) {
                    last = now
                    Frames.push(img.toBitmap())
                }
            } catch (_: Throwable) {
            } finally {
                img.close()
            }
        }, Handler(thread.looper))

        return START_STICKY
    }

    private fun android.media.Image.toBitmap(): Bitmap {
        val plane = planes[0]
        val buffer = plane.buffer
        val pixelStride = plane.pixelStride
        val rowStride = plane.rowStride
        val rowPadding = rowStride - pixelStride * width
        val bmp = Bitmap.createBitmap(width + rowPadding / pixelStride, height, Bitmap.Config.ARGB_8888)
        bmp.copyPixelsFromBuffer(buffer)
        return Bitmap.createBitmap(bmp, 0, 0, width, height).also { bmp.recycle() }
    }

    private fun notification(): Notification {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel("cap", "屏幕识别", NotificationManager.IMPORTANCE_LOW)
            )
        }
        return Notification.Builder(this, "cap")
            .setContentTitle("AH 运行中")
            .setContentText("正在识别牌桌画面")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        reader?.close(); display?.release(); projection?.stop()
        thread.quitSafely()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
