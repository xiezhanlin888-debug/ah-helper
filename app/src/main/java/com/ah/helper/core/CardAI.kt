package com.ah.helper.core

/**
 * 棋牌出牌启发式：最小可压制 -> 结构优先 -> 残局收官。
 * 适用于跑得快、斗地主、争上游这类"跟牌压制"玩法。
 */
object CardAI {

    data class Advice(val action: String, val card: String, val reason: String)

    /** @param mine 手牌点数（3..17，2 最大，王用 16/17） */
    fun suggest(mine: List<Int>, lastPlayed: Int?, opponentCount: Int): Advice {
        if (mine.isEmpty()) return Advice("无牌", "-", "已出完")

        val groups = mine.groupingBy { it }.eachCount().toSortedMap()
        val singles = groups.keys.toList()

        // 残局：对手只剩一两张，优先走最大的单张，逼其拆牌
        if (opponentCount in 1..2 && lastPlayed == null) {
            val big = singles.maxOrNull() ?: 0
            return Advice("出牌", big.toString(), "残局逼牌")
        }

        if (lastPlayed == null) {
            // 我先出：走最小单张，保留组合结构
            val low = singles.minOrNull() ?: 0
            return Advice("出牌", low.toString(), "先手走小牌，保留结构")
        }

        // 跟牌：找最小可压制
        val beat = singles.firstOrNull { it > lastPlayed }
        if (beat != null) {
            val sameCount = groups[beat] ?: 1
            return Advice("压牌", beat.toString(), "最小可压，剩 $sameCount 张")
        }

        val bomb = groups.entries.firstOrNull { it.value >= 4 }?.key
        if (bomb != null) return Advice("炸", bomb.toString(), "仅有炸弹可压")

        return Advice("过牌", "-", "压不住，保留实力")
    }

    /** 对手可能持有的牌（全场 54 张 - 我的 - 已出） */
    fun unseen(mine: List<Int>, played: List<Int>): Map<Int, Int> {
        val all = HashMap<Int, Int>()
        for (v in 3..15) all[v] = 4
        all[16] = 1; all[17] = 1
        mine.forEach { all[it] = (all[it] ?: 0) - 1 }
        played.forEach { all[it] = (all[it] ?: 0) - 1 }
        return all.filterValues { it > 0 }
    }
}
