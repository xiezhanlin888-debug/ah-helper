package com.ah.helper.ui

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.ah.helper.core.CardAI
import com.ah.helper.core.Table
import com.ah.helper.util.Bus
import com.ah.helper.util.Prefs

/**
 * 悬浮面板：建议 / EV / 注额 / 牌面 / 路子 / 透明度 / 快捷操作。
 * 纯代码构建，无 XML 依赖，任一方向都能自适应。
 */
class PanelView(ctx: Context, private val onAlpha: (Float) -> Unit) : LinearLayout(ctx) {

    private val advice = TextView(ctx)
    private val evText = TextView(ctx)
    private val stakeText = TextView(ctx)
    private val cardsText = TextView(ctx)
    private val logText = TextView(ctx)
    private val statsText = TextView(ctx)

    init {
        orientation = VERTICAL
        setPadding(dp(14), dp(10), dp(14), dp(12))
        background = GradientDrawable().apply {
            setColor(0xF00C1016.toInt())
            cornerRadius = dp(16).toFloat()
            setStroke(dp(1), 0x4422D3EE)
        }

        addView(header())
        addView(advice.apply {
            text = "—"
            setTextColor(0xFF7CF7C4.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 26f)
            setPadding(0, dp(6), 0, dp(2))
        })
        addView(evText.apply {
            setTextColor(0xFF9FB6C8.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            text = "等待识别…"
        })
        addView(stakeText.apply {
            setTextColor(0xFFCFE9FF.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        })
        addView(cardsText.apply {
            setTextColor(0xFFE6F4FF.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(0, dp(6), 0, 0)
        })
        addView(statsText.apply {
            setTextColor(0xFF8FB6CC.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            setPadding(0, dp(8), 0, 0)
            text = "本靴尚无数据"
        })
        addView(alphaRow())
        addView(buttons())
        addView(logText.apply {
            setTextColor(0xFF7E94A6.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            setPadding(0, dp(6), 0, 0)
        })

        Bus.on { e ->
            when (e) {
                is Bus.Event.Advice -> {
                    advice.text = e.side
                    evText.text = "闲 %.2f%% · 庄 %.2f%% · 和 %.2f%%".format(e.ev[0] * 100, e.ev[1] * 100, e.ev[2] * 100)
                    stakeText.text = if (e.stake <= 0) "负 EV，建议观望" else "建议注额 %.2f".format(e.stake)
                }
                is Bus.Event.Cards -> {
                    cardsText.text = "闲 ${e.player.joinToString(" ")}  |  庄 ${e.banker.joinToString(" ")}\n路子 ${
                        e.road.takeLast(18).joinToString("")
                    }"
                }
                is Bus.Event.Log -> logText.text = e.text
                is Bus.Event.Status -> evText.text = e.text
            }
        }
    }

    private fun header(): View = LinearLayout(context).apply {
        gravity = Gravity.CENTER_VERTICAL
        addView(View(context).apply {
            background = GradientDrawable().apply { setColor(0xFF22D3EE.toInt()); cornerRadius = dp(4).toFloat() }
            layoutParams = LayoutParams(dp(8), dp(8)).apply { rightMargin = dp(8) }
        })
        addView(TextView(context).apply {
            text = "AH · 牌桌助手"
            setTextColor(0xFFE6F4FF.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        })
        addView(View(context), LayoutParams(0, 1, 1f))
        addView(TextView(context).apply {
            text = "—"
            setTextColor(0xFF9FB6C8.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setPadding(dp(10), 0, dp(10), 0)

        })
    }

    private fun alphaRow(): View = LinearLayout(context).apply {
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, dp(8), 0, 0)
        addView(TextView(context).apply {
            text = "透明"
            setTextColor(0xFF8FA6B8.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setPadding(0, 0, dp(8), 0)
        })
        addView(SeekBar(context).apply {
            max = 85
            progress = ((Prefs.alpha - 0.15f) * 100).toInt().coerceIn(0, 85)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                    if (fromUser) onAlpha(0.15f + p / 100f)
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        })
    }

    private fun buttons(): View = LinearLayout(context).apply {
        setPadding(0, dp(8), 0, 0)
        addView(small("标定") { startCalibration() })
        addView(small("手录") { manualEntry() })
        addView(small("彩票") { lotteryEntry() })
        addView(small("清空") { Table.reset(); com.ah.helper.core.Lottery.reset() })
    }

    private fun small(label: String, onClick: () -> Unit) = Button(context).apply {
        text = label
        textSize = 12f
        setTextColor(0xFFC8F4FF.toInt())
        background = GradientDrawable().apply {
            setColor(0x2222D3EE)
            cornerRadius = dp(10).toFloat()
            setStroke(dp(1), 0x4422D3EE)
        }
        setOnClickListener { onClick() }
        layoutParams = LayoutParams(0, dp(36), 1f).apply { rightMargin = dp(6) }
    }

    private fun startCalibration() {
        AlertDialog.Builder(context)
            .setTitle("标定")
            .setMessage("先用【手录】录入两手牌建立底池；标定区域请在设置页填写归一化坐标（0~1）。")
            .setPositiveButton("好的", null)
            .show()
    }

    private fun manualEntry() {
        val input = EditText(context).apply {
            hint = "例：A K 10 7（空格分隔，10/J/Q/K 记 0 点）"
            inputType = InputType.TYPE_CLASS_TEXT
        }
        AlertDialog.Builder(context)
            .setTitle("录入本手已出的牌")
            .setView(input)
            .setPositiveButton("确定") { _, _ ->
                val cards = input.text.toString().split(Regex("[\\s,，]+")).filter { it.isNotBlank() }
                if (cards.isNotEmpty()) {
                    Table.shoe += cards.map { it.uppercase() }
                    com.ah.helper.core.Baccarat.refresh()
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun lotteryEntry() {
        val input = EditText(context).apply {
            hint = "输入开奖号，空格或逗号分隔，例：3 7 1"
            inputType = InputType.TYPE_CLASS_TEXT
        }
        AlertDialog.Builder(context)
            .setTitle("录入一期开奖")
            .setView(input)
            .setPositiveButton("确定") { _, _ ->
                val nums = input.text.toString().split(Regex("[\\s,，]+"))
                    .mapNotNull { it.toIntOrNull() }
                if (nums.isNotEmpty()) {
                    com.ah.helper.core.Lottery.add(nums)
                    val tips = com.ah.helper.core.Lottery.suggest()
                    statsText.text = com.ah.helper.core.Lottery.report() +
                        (if (tips.isEmpty()) "" else "\n" + tips.joinToString("\n"))
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
