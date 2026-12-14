package dev.vornmc.invsize.core

import java.util.ArrayDeque

object ShrinkPlanner {

    @JvmStatic
    fun plan(occupied: BooleanArray, newSlotCount: Int): ShrinkPlan {
        val total = occupied.size
        if (newSlotCount >= total) return ShrinkPlan(emptyList(), emptyList())

        val moves = ArrayList<ShrinkPlan.Move>()
        val drops = ArrayList<Int>()
        val free = ArrayDeque<Int>()
        val boundary = newSlotCount.coerceAtLeast(0)

        for (slot in 0 until boundary) {
            if (!occupied[slot]) free.addLast(slot)
        }
        for (slot in boundary until total) {
            if (!occupied[slot]) continue
            val target = free.pollFirst()
            if (target != null) {
                occupied[target] = true
                moves.add(ShrinkPlan.Move(slot, target))
            } else {
                drops.add(slot)
            }
        }
        return ShrinkPlan(moves, drops)
    }
}
