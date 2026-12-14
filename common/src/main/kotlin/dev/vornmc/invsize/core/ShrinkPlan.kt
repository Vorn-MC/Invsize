package dev.vornmc.invsize.core

data class ShrinkPlan(
    @get:JvmName("moves") val moves: List<Move>,
    @get:JvmName("drops") val drops: List<Int>
) {
    data class Move(
        @get:JvmName("from") val from: Int,
        @get:JvmName("to") val to: Int
    )

    fun isEmpty(): Boolean = moves.isEmpty() && drops.isEmpty()
}
