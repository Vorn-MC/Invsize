package dev.vornmc.invsize.core

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser

class PlayerSizeState {

    private var grantedRowsValue = 0
    private val flags = linkedSetOf<String>()
    private val visitedDimensions = linkedSetOf<String>()
    private val obtainedItems = linkedSetOf<String>()

    @get:JvmName("grantedRows")
    val grantedRows: Int
        get() = grantedRowsValue

    fun copy(): PlayerSizeState {
        val copy = PlayerSizeState()
        copy.grantedRowsValue = grantedRowsValue
        copy.flags.addAll(flags)
        copy.visitedDimensions.addAll(visitedDimensions)
        copy.obtainedItems.addAll(obtainedItems)
        return copy
    }

    fun setGrantedRows(rows: Int): PlayerSizeState {
        grantedRowsValue = rows.coerceAtLeast(0)
        return this
    }

    fun addGrantedRows(delta: Int): Int {
        val next = grantedRowsValue.toLong() + delta
        grantedRowsValue = next.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
        return grantedRowsValue
    }

    fun addFlag(flag: String?): PlayerSizeState {
        if (!flag.isNullOrBlank()) flags.add(flag)
        return this
    }

    fun removeFlag(flag: String?): PlayerSizeState {
        if (flag != null) flags.remove(flag)
        return this
    }

    fun hasFlag(flag: String?): Boolean = flag != null && flags.contains(flag)

    fun markVisited(dimension: String?): PlayerSizeState {
        if (dimension != null) visitedDimensions.add(dimension)
        return this
    }

    fun visited(dimension: String?): Boolean = dimension != null && visitedDimensions.contains(dimension)

    fun markObtained(item: String?): PlayerSizeState {
        if (item != null) obtainedItems.add(item)
        return this
    }

    fun obtained(item: String?): Boolean = item != null && obtainedItems.contains(item)

    fun flags(): Set<String> = flags.toSet()

    fun visitedDimensions(): Set<String> = visitedDimensions.toSet()

    fun obtainedItems(): Set<String> = obtainedItems.toSet()

    fun toJson(): String {
        val root = JsonObject()
        root.addProperty("grantedRows", grantedRowsValue)
        root.add("flags", toArray(flags))
        root.add("visitedDimensions", toArray(visitedDimensions))
        root.add("obtainedItems", toArray(obtainedItems))
        return root.toString()
    }

    companion object {
        @JvmStatic
        fun fromJson(json: String?): PlayerSizeState {
            val state = PlayerSizeState()
            if (json.isNullOrBlank()) return state
            try {
                val root = JsonParser.parseString(json).asJsonObject
                if (root.has("grantedRows")) state.setGrantedRows(root.get("grantedRows").asInt)
                readInto(root, "flags", state.flags)
                readInto(root, "visitedDimensions", state.visitedDimensions)
                readInto(root, "obtainedItems", state.obtainedItems)
            } catch (_: RuntimeException) {
                return PlayerSizeState()
            }
            return state
        }

        private fun toArray(values: Set<String>): JsonArray {
            val array = JsonArray()
            values.forEach { array.add(it) }
            return array
        }

        private fun readInto(root: JsonObject, key: String, target: MutableSet<String>) {
            if (!root.has(key) || !root.get(key).isJsonArray) return
            for (element in root.getAsJsonArray(key)) {
                if (!element.isJsonNull) target.add(element.asString)
            }
        }
    }
}
