package com.ah.helper.core

import com.ah.helper.util.Bus
import com.ah.helper.util.Prefs
import kotlin.random.Random

/**
 * 百家乐：按真实补牌规则蒙特卡洛，算闲/庄/和概率与 5% 佣金后的 EV。
 * 只有"读全已出牌"时 EV 才有意义，牌少时偏差极小。
 */
object Baccarat {

    private const val ROUNDS = 120_000

    fun deck(dealt: List<String>): IntArray {
        val c = IntArray(10) { 32 }        // 8 副：10/J/Q/K 合并为 0 点，共 128 张
        for (r in dealt) c[Table.valueOf(r).coerceIn(0, 9)]--
        return c
    }

    fun simulate(counts: IntArray, rounds: Int = ROUNDS): DoubleArray? {
        val pool = ArrayList<Int>(counts.sum())
        for (r in 0..9) repeat(counts[r]) { pool += r }
        if (pool.size < 24) return null

        var pWin = 0; var bWin = 0; var tie = 0
        val rnd = Random.Default
        repeat(rounds) {
            fun draw() = pool[rnd.nextInt(pool.size)]
            var p = (draw() + draw()) % 10
            var b = (draw() + draw()) % 10
            var pCount = 2

            if (p < 8 && b < 8) {
                if (p <= 5) { p = (p + draw()) % 10; pCount++ }
                val bankerDraws = when {
                    b <= 2 -> true
                    b == 3 -> pCount < 3 || p != 8
                    b == 4 -> pCount < 3 && p in 2..7
                    b == 5 -> pCount < 3 && p in 4..7
                    b == 6 -> pCount < 3 && p in 6..7
                    else -> false
                }
                if (bankerDraws) b = (b + draw()) % 10
            }
            when {
                p > b -> pWin++
                b > p -> bWin++
                else -> tie++
            }
        }
        val n = rounds.toDouble()
        return doubleArrayOf(pWin / n, bWin / n, tie / n)
    }

    /** 返回 [闲, 庄, 和] 的期望值（每 1 单位下注） */
    fun ev(prob: DoubleArray): DoubleArray = doubleArrayOf(
        prob[0] - prob[1] - prob[2],
        prob[1] * 0.95 - prob[0] - prob[2],
        prob[2] * 8.0 - prob[0] - prob[1]
    )

    /** 1/4 凯利，单注不超过本金 2% */
    fun kelly(ev: Double, bank: Double): Double =
        if (ev <= 0.0) 0.0 else minOf(ev * 0.25 * bank, bank * 0.02)

    fun refresh() {
        val prob = simulate(deck(Table.shoe)) ?: run {
            Bus.post(Bus.Event.Status("牌堆数据不足"))
            return
        }
        val e = ev(prob)
        val best = e.indices.maxByOrNull { e[it] } ?: return
        val side = arrayOf("押闲", "押庄", "押和")[best]
        val stake = kelly(e[best], Prefs.bankroll)
        Bus.post(Bus.Event.Advice(side, e, stake))
    }
}
