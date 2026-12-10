package com.ah.helper.ui

import android.os.Bundle
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.ah.helper.ai.LocalModel
import com.ah.helper.util.Prefs

/** 设置：云端 AI、本地模型、本金/注码、区域坐标。 */
class SettingsActivity : AppCompatActivity() {

    private lateinit var provider: EditText
    private lateinit var key: EditText
    private lateinit var model: EditText
    private lateinit var endpoint: EditText
    private lateinit var modelUrl: EditText
    private lateinit var modelSha: EditText
    private lateinit var bankroll: EditText
    private lateinit var unit: EditText
    private lateinit var playerZone: EditText
    private lateinit var bankerZone: EditText
    private lateinit var cloudSwitch: Switch

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        val pad = (resources.displayMetrics.density * 20).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }

        fun field(label: String, value: String, hint: String = "", password: Boolean = false): EditText {
            root.addView(TextView(this).apply {
                text = label; textSize = 13f; setPadding(0, pad / 2, 0, 4)
            })
            val e = EditText(this).apply {
                setText(value); this.hint = hint
                if (password) inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                textSize = 14f
            }
            root.addView(e)
            return e
        }

        root.addView(TextView(this).apply { text = "云端视觉 AI"; textSize = 18f })
        provider = field("提供方（gemini / openai）", Prefs.cloudProvider, "gemini")
        key = field("API Key", Prefs.cloudKey, "sk-…", password = true)
        model = field("模型名", Prefs.cloudModel, "gemini-2.0-flash / gpt-4o-mini")
        endpoint = field("自定义 Endpoint（可留空）", Prefs.cloudEndpoint, "https://…")
        cloudSwitch = Switch(this).apply { text = "识别失败时调用云端"; isChecked = Prefs.autoCloud }
        root.addView(cloudSwitch)

        root.addView(TextView(this).apply { text = "本地模型（TFLite）"; textSize = 18f; setPadding(0, pad, 0, 0) })
        modelUrl = field("模型下载地址", Prefs.modelUrl, "https://…/cards.tflite")
        modelSha = field("SHA-256（可留空）", Prefs.modelSha256)

        root.addView(TextView(this).apply { text = "资金与注码"; textSize = 18f; setPadding(0, pad, 0, 0) })
        bankroll = field("本金", Prefs.bankroll.toString())
        unit = field("最小注码", Prefs.unit.toString())

        root.addView(TextView(this).apply { text = "牌区坐标（归一化 0~1，left,top,right,bottom）"; textSize = 18f; setPadding(0, pad, 0, 0) })
        playerZone = field("闲家牌区", Prefs.playerZone, "0.08,0.55,0.42,0.82")
        bankerZone = field("庄家牌区", Prefs.bankerZone, "0.56,0.18,0.92,0.48")

        root.addView(Button(this).apply {
            text = "保存"
            setOnClickListener {
                Prefs.cloudProvider = provider.text.toString().trim()
                Prefs.cloudKey = key.text.toString().trim()
                Prefs.cloudModel = model.text.toString().trim()
                Prefs.cloudEndpoint = endpoint.text.toString().trim()
                Prefs.autoCloud = cloudSwitch.isChecked
                Prefs.modelUrl = modelUrl.text.toString().trim()
                Prefs.modelSha256 = modelSha.text.toString().trim()
                Prefs.bankroll = bankroll.text.toString().toDoubleOrNull() ?: 1000.0
                Prefs.unit = unit.text.toString().toDoubleOrNull() ?: 10.0
                Prefs.playerZone = playerZone.text.toString().trim()
                Prefs.bankerZone = bankerZone.text.toString().trim()
                Prefs.save()
                if (Prefs.modelUrl.isNotBlank()) LocalModel.download(this@SettingsActivity, Prefs.modelUrl, Prefs.modelSha256) {}
                finish()
            }
        })

        setContentView(ScrollView(this).apply { addView(root) })
    }
}
