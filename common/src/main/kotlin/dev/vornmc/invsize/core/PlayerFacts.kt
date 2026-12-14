package dev.vornmc.invsize.core

interface PlayerFacts {
    fun hasAdvancement(id: String): Boolean
    fun xpLevel(): Int
    fun scoreboard(objective: String): Int
    fun playtimeTicks(): Long
    fun visitedDimension(id: String): Boolean
    fun obtainedItem(id: String): Boolean
    fun hasFlag(flag: String): Boolean
}
