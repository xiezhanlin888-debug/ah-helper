package com.ah.helper.core

/**
 * 分靴统计：一靴内的庄/闲/和分布、连庄连闲、单靴 EV 轨迹。
 * 8 副牌打掉约 85% 自动换靴，与实体牌靴节奏一致。
 */
object Shoe {

    data class Snapshot(
        val hands: Int,
        val player: Int,
        val banker: Int,
        val tie: Int,
        val maxPlayerRun: Int,
        val maxBankerRun: Int,
        val currentRun: Int,
        val currentSide: Char
    )

    private var hands = 0
    private var p = 0
    private var b = 0
    private var t = 0
    private var run = 0
    private var side = '-'
    private var maxP = 0
    private var maxB = 0
    private val evHistory = mutableListOf<Double>()

    fun record(win: Char, bestEv: Double) {
        hands++
        when (win) {
            'P' -> {
                p += 1
                if (side == 'P') run += 1 else { run = 1; side = 'P' }
            }
            'B' -> {
                b += 1
                if (side == 'B') run += 1 else { run = 1; side = 'B' }
            }
            else -> {
                t += 1
                run = 0
                side = 'T'
            }
        }
        if (win == 'P') maxP = maxOf(maxP, run)
        if (win == 'B') maxB = maxOf(maxB, run)
        if (bestEv.isFinite()) evHistory += bestEv
    }

    fun snapshot() = Snapshot(hands, p, b, t, maxP, maxB, run, side)

    /** 牌靴剩余不足 15% 时判定换靴 */
    fun shoeDone(remainingCards: Int): Boolean = remainingCards <= 62

    fun reset() {
        hands = 0; p = 0; b = 0; t = 0; run = 0; side = '-'; maxP = 0; maxB = 0
        evHistory.clear()
    }

    fun report(): String {
        if (hands == 0) return "本靴尚无数据"
        val winRate = (p + b).toDouble() / hands * 100
        return "本靴 $hands 手 · 庄 $b / 闲 $p / 和 $t · 有效局 ${"%.0f".format(winRate)}%\n" +
            "最长连庄 $maxB · 最长连闲 $maxP · 当前 ${if (side == '-') "—" else "$side 连 $run"}"
    }
}
