package com.ah.helper.core

/**
 * 数字型彩票统计：冷热、遗漏、连号，给出候选组合。
 *
 * 说明：彩票每期独立随机，这里做的是"频率与遗漏的分布分析"，
 * 输出的是候选集排序与投注结构建议，不构成中奖保证。
 */
object Lottery {

    enum class Kind(val label: String, val min: Int, val max: Int, val pick: Int) {
        P3("3D/排列三", 0, 9, 3),
        P5("5D/排列五", 0, 9, 5),
        PK10("PK10", 1, 10, 10),
        K3("快三", 1, 6, 3)
    }

    private val history = mutableListOf<List<Int>>()
    var kind: Kind = Kind.P3

    fun reset() = history.clear()

    fun add(draw: List<Int>) {
        if (draw.isNotEmpty()) history += draw
        if (history.size > 500) history.removeAt(0)
    }

    fun size() = history.size

    /** 每个号码的出现频次 */
    fun frequency(): Map<Int, Int> {
        val m = HashMap<Int, Int>()
        for (v in kind.min..kind.max) m[v] = 0
        history.flatten().forEach { m[it] = (m[it] ?: 0) + 1 }
        return m
    }

    /** 每个号码的当前遗漏期数 */
    fun omission(): Map<Int, Int> {
        val m = HashMap<Int, Int>()
        for (v in kind.min..kind.max) m[v] = history.size
        var gap = 0
        for (i in history.indices.reversed()) {
            val set = history[i].toSet()
            for (v in kind.min..kind.max) if (v in set && m[v] == history.size) m[v] = gap
            gap++
        }
        return m
    }

    /**
     * 综合评分：hot 0.45 + 遗漏 0.55，归一化后排序。
     * @return 号码 → 分数（0..1），降序
     */
    fun score(): List<Pair<Int, Double>> {
        if (history.isEmpty()) return emptyList()
        val f = frequency()
        val o = omission()
        val maxF = (f.values.maxOrNull() ?: 1).coerceAtLeast(1).toDouble()
        val maxO = (o.values.maxOrNull() ?: 1).coerceAtLeast(1).toDouble()
        return (kind.min..kind.max).map { v ->
            v to (f[v]!! / maxF * 0.45 + o[v]!! / maxO * 0.55)
        }.sortedByDescending { it.second }
    }

    fun report(): String {
        if (history.isEmpty()) return "彩票：先录入几期开奖号"
        val s = score()
        val hot = s.take(3).joinToString(" ") { it.first.toString() }
        val cold = s.takeLast(2).joinToString(" ") { it.first.toString() }
        val last = history.lastOrNull()?.joinToString(" ") ?: "-"
        return "已录 ${history.size} 期 · 最近 $last\n热号 $hot · 冷号 $cold"
    }

    /** 组合建议：按分数取前 N，二星/三星各一组 */
    fun suggest(): List<String> {
        val s = score()
        if (s.size < 3) return emptyList()
        val top = s.take(kind.pick.coerceAtMost(s.size)).map { it.first }
        return buildList {
            add("二星复式：" + top.take(2).joinToString(","))
            add("三星单注：" + top.take(3).joinToString(","))
            add("四码复式：" + top.take(4).joinToString(","))
        }
    }
}
