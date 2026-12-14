package dev.vornmc.invsize.core

sealed interface PredicateSpec {

    data class Advancement(@get:JvmName("id") val id: String) : PredicateSpec

    data class XpLevel(@get:JvmName("level") val level: Int) : PredicateSpec

    data class Scoreboard(
        @get:JvmName("objective") val objective: String,
        @get:JvmName("min") val min: Int
    ) : PredicateSpec

    data class Playtime(@get:JvmName("ticks") val ticks: Long) : PredicateSpec

    data class DimensionVisited(@get:JvmName("dimension") val dimension: String) : PredicateSpec

    data class ItemObtained(@get:JvmName("item") val item: String) : PredicateSpec

    data class Custom(@get:JvmName("flag") val flag: String) : PredicateSpec
}
