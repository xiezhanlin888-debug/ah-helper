package com.ah.helper.util

import android.content.Context
import android.content.SharedPreferences

/**
 * 全局配置：透明度、位置、标定、模型、AI Key、本金与注码。
 */
object Prefs {
    private lateinit var sp: SharedPreferences

    var alpha: Float = 0.88f
    var posX: Int = 20
    var posY: Int = 160
    var folded: Boolean = false

    var bankroll: Double = 1000.0
    var unit: Double = 10.0
    var showRoad: Boolean = true
    var autoCloud: Boolean = true

    var cloudProvider: String = "gemini"      // gemini | openai
    var cloudKey: String = ""
    var cloudModel: String = ""
    var cloudEndpoint: String = ""

    var modelUrl: String = ""
    var modelSha256: String = ""

    var playerZone: String = ""               // 归一化 0..1 的 l,t,r,b
    var bankerZone: String = ""
    var betZone: String = ""

    fun init(ctx: Context) {
        sp = ctx.getSharedPreferences("ah", Context.MODE_PRIVATE)
        alpha = sp.getFloat("alpha", alpha)
        posX = sp.getInt("x", posX)
        posY = sp.getInt("y", posY)
        folded = sp.getBoolean("folded", folded)
        bankroll = sp.getFloat("bankroll", bankroll.toFloat()).toDouble()
        unit = sp.getFloat("unit", unit.toFloat()).toDouble()
        showRoad = sp.getBoolean("road", showRoad)
        autoCloud = sp.getBoolean("cloud", autoCloud)
        cloudProvider = sp.getString("provider", cloudProvider)!!
        cloudKey = sp.getString("key", "")!!
        cloudModel = sp.getString("model", "")!!
        cloudEndpoint = sp.getString("endpoint", "")!!
        modelUrl = sp.getString("modelUrl", "")!!
        modelSha256 = sp.getString("modelSha", "")!!
        playerZone = sp.getString("pzone", "")!!
        bankerZone = sp.getString("bzone", "")!!
        betZone = sp.getString("tz", "")!!
    }

    fun save() = sp.edit().apply {
        putFloat("alpha", alpha); putInt("x", posX); putInt("y", posY)
        putBoolean("folded", folded)
        putFloat("bankroll", bankroll.toFloat()); putFloat("unit", unit.toFloat())
        putBoolean("road", showRoad); putBoolean("cloud", autoCloud)
        putString("provider", cloudProvider); putString("key", cloudKey)
        putString("model", cloudModel); putString("endpoint", cloudEndpoint)
        putString("modelUrl", modelUrl); putString("modelSha", modelSha256)
        putString("pzone", playerZone); putString("bzone", bankerZone)
        putString("tz", betZone)
    }.apply()
}
