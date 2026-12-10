package com.ah.helper.core

import com.ah.helper.util.Bus

/** 牌桌状态：已出牌、路子、手数。所有识别源最终都汇到这里。 */
object Table {

    val player = mutableListOf<String>()
    val banker = mutableListOf<String>()
    val road = mutableListOf<Char>()
    val shoe = mutableListOf<String>()
    var hand = 0
    var balance = 0.0

    fun valueOf(rank: String): Int = when (rank.uppercase()) {
        "A" -> 1
        "10", "J", "Q", "K" -> 0
        else -> rank.toIntOrNull() ?: 0
    }

    /** 一手的牌到齐后结算并入库；重复帧自动忽略。 */
    fun ingest(p: List<String>, b: List<String>) {
        if (p.size < 2 || b.size < 2) return
        if (p == player && b == banker) return
        player.clear(); player += p
        banker.clear(); banker += b

        val pv = player.sumOf { valueOf(it) } % 10
        val bv = banker.sumOf { valueOf(it) } % 10
        val win = if (pv > bv) 'P' else if (bv > pv) 'B' else 'T'
        road += win
        shoe += player + banker
        hand++
        Shoe.record(win, 0.0)
        Bus.post(Bus.Event.Cards(player.toList(), banker.toList(), road.toList()))
        Baccarat.refresh()
    }

    fun reset() {
        player.clear(); banker.clear(); road.clear(); shoe.clear(); hand = 0
        Shoe.reset()
        Bus.post(Bus.Event.Cards(emptyList(), emptyList(), emptyList()))
    }
}
