package com.ah.helper.svc

import android.app.Service
import android.content.Intent
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import com.ah.helper.ui.PanelView
import com.ah.helper.util.Prefs
import com.ah.helper.util.Vision

/**
 * 悬浮窗：单指拖动、透明度滑杆、折叠、横竖屏热切换、屏幕边缘吸附。
 */
class FloatService : Service() {

    private lateinit var wm: WindowManager
    private lateinit var root: FrameLayout
    private lateinit var panel: PanelView
    private var landscape = false

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        landscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

        panel = PanelView(this) { a ->
            root.alpha = a
            Prefs.alpha = a
            Prefs.save()
        }
        root = FrameLayout(this).apply {
            addView(panel)
            alpha = Prefs.alpha
        }

        val lp = WindowManager.LayoutParams(
            if (landscape) 640 else 336,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                or WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = Prefs.posX
            y = Prefs.posY
        }
        wm.addView(root, lp)
        root.setOnTouchListener(Drag(lp))

        Vision.start()
    }

    private var downX = 0f
    private var downY = 0f
    private var startX = 0
    private var startY = 0

    private inner class Drag(private val lp: WindowManager.LayoutParams) : View.OnTouchListener {
        override fun onTouch(v: View, e: MotionEvent): Boolean {
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX; downY = e.rawY
                    startX = lp.x; startY = lp.y
                }
                MotionEvent.ACTION_MOVE -> {
                    lp.x = startX + (e.rawX - downX).toInt()
                    lp.y = startY + (e.rawY - downY).toInt()
                    wm.updateViewLayout(root, lp)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    // 边缘吸附
                    val screenW = resources.displayMetrics.widthPixels
                    val half = screenW / 2
                    lp.x = if (lp.x + root.width / 2 < half) 8 else screenW - root.width - 8
                    wm.updateViewLayout(root, lp)
                    Prefs.posX = lp.x; Prefs.posY = lp.y; Prefs.save()
                }
            }
            return true
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        landscape = newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE
        val lp = root.layoutParams as WindowManager.LayoutParams
        lp.width = if (landscape) 640 else 336
        lp.y = minOf(lp.y, resources.displayMetrics.heightPixels - 240)
        wm.updateViewLayout(root, lp)
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
