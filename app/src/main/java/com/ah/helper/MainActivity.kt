package com.ah.helper

import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.ah.helper.svc.CaptureService
import com.ah.helper.svc.FloatService
import com.ah.helper.ui.SettingsActivity

class MainActivity : AppCompatActivity() {

    private val capture = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == RESULT_OK && r.data != null) {
            val i = Intent(this, CaptureService::class.java)
                .putExtra("data", r.data)
                .putExtra("code", r.resultCode)
            ContextCompat.startForegroundService(this, i)
            ContextCompat.startForegroundService(this, Intent(this, FloatService::class.java))
        }
    }

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        val pad = (resources.displayMetrics.density * 24).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad * 3, pad, pad)
            setBackgroundColor(0xFF0B0F14.toInt())
        }

        fun title(t: String) = TextView(this).apply {
            text = t
            setTextColor(0xFFE6F4FF.toInt())
            textSize = 22f
            setPadding(0, pad / 2, 0, pad)
        }

        fun button(t: String, onClick: () -> Unit) = Button(this).apply {
            text = t
            textSize = 16f
            setOnClickListener { onClick() }
        }

        root.addView(title("AH 牌桌助手"))
        root.addView(TextView(this).apply {
            text = "依次开启三项权限，然后回到游戏。"
            setTextColor(0xFF93B0C4.toInt()); textSize = 14f
        })

        root.addView(button("① 悬浮窗权限") {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        })
        root.addView(button("② 无障碍服务") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })
        root.addView(button("③ 屏幕捕获 + 启动") {
            val dm = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            capture.launch(dm.createScreenCaptureIntent())
        })
        root.addView(button("设置 / 模型 / AI") {
            startActivity(Intent(this, SettingsActivity::class.java))
        })

        setContentView(root)
    }
}
