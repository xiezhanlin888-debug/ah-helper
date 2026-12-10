package com.ah.helper.util

import android.graphics.RectF

/** 归一化区域，跟随分辨率与横竖屏自动换算。 */
object Profile {
    fun player(): RectF? = parse(Prefs.playerZone, 0.08f, 0.55f, 0.42f, 0.82f)
    fun banker(): RectF? = parse(Prefs.bankerZone, 0.56f, 0.18f, 0.92f, 0.48f)
    fun bet(): RectF? = parse(Prefs.betZone, 0.05f, 0.85f, 0.95f, 0.98f)

    private fun parse(s: String, dl: Float, dt: Float, dr: Float, db: Float): RectF {
        val p = s.split(",").mapNotNull { it.toFloatOrNull() }
        return if (p.size == 4) RectF(p[0], p[1], p[2], p[3]) else RectF(dl, dt, dr, db)
    }

    fun save(kind: String, r: RectF) {
        val s = "${r.left},${r.top},${r.right},${r.bottom}"
        when (kind) {
            "player" -> Prefs.playerZone = s
            "banker" -> Prefs.bankerZone = s
            "bet" -> Prefs.betZone = s
        }
        Prefs.save()
    }
}
