package dev.vornmc.invsize.core

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser

class RuleSet(rules: List<SizeRule>) {

    @get:JvmName("rules")
    val rules: List<SizeRule> = rules.toList()

    fun bonusFor(facts: PlayerFacts): Int =
        rules.sumOf { if (matches(it.predicate, facts)) it.rows else 0 }

    companion object {
        @JvmStatic
        fun empty(): RuleSet = RuleSet(emptyList())

        @JvmStatic
        fun matches(spec: PredicateSpec, facts: PlayerFacts): Boolean = when (spec) {
            is PredicateSpec.Advancement -> facts.hasAdvancement(spec.id)
            is PredicateSpec.XpLevel -> facts.xpLevel() >= spec.level
            is PredicateSpec.Scoreboard -> facts.scoreboard(spec.objective) >= spec.min
            is PredicateSpec.Playtime -> facts.playtimeTicks() >= spec.ticks
            is PredicateSpec.DimensionVisited -> facts.visitedDimension(spec.dimension)
            is PredicateSpec.ItemObtained -> facts.obtainedItem(spec.item)
            is PredicateSpec.Custom -> facts.hasFlag(spec.flag)
        }

        @JvmStatic
        fun parse(json: String?): RuleSet {
            if (json.isNullOrBlank()) return empty()
            val root = JsonParser.parseString(json)
            val array: JsonArray = when {
                root.isJsonArray -> root.asJsonArray
                root.isJsonObject && root.asJsonObject.has("rules") ->
                    root.asJsonObject.getAsJsonArray("rules")
                root.isJsonObject && root.asJsonObject.has("when") -> {
                    val single = parseRule(root.asJsonObject, 0)
                    return single?.let { RuleSet(listOf(it)) } ?: empty()
                }
                else -> return empty()
            }
            val parsed = ArrayList<SizeRule>()
            var index = 0
            for (element in array) {
                parseRule(element.asJsonObject, index++)?.let { parsed.add(it) }
            }
            return RuleSet(parsed)
        }

        private fun parseRule(obj: JsonObject, index: Int): SizeRule? {
            val id = if (obj.has("id")) obj.get("id").asString else "rule_$index"
            val rows = if (obj.has("rows")) obj.get("rows").asInt else 0
            if (!obj.has("when") || !obj.get("when").isJsonObject) return null
            val spec = parsePredicate(obj.getAsJsonObject("when"))
            if (spec == null || rows <= 0) return null
            return SizeRule(id, spec, rows)
        }

        private fun parsePredicate(whenObject: JsonObject): PredicateSpec? {
            val type = if (whenObject.has("type")) whenObject.get("type").asString else ""
            return when (type) {
                "advancement" -> if (whenObject.has("advancement"))
                    PredicateSpec.Advancement(whenObject.get("advancement").asString) else null
                "xp_level" -> if (whenObject.has("level"))
                    PredicateSpec.XpLevel(whenObject.get("level").asInt) else null
                "scoreboard" -> if (!whenObject.has("objective")) null else PredicateSpec.Scoreboard(
                    whenObject.get("objective").asString,
                    if (whenObject.has("min")) whenObject.get("min").asInt else 1
                )
                "playtime" -> if (whenObject.has("ticks"))
                    PredicateSpec.Playtime(whenObject.get("ticks").asLong) else null
                "dimension_visited" -> if (whenObject.has("dimension"))
                    PredicateSpec.DimensionVisited(whenObject.get("dimension").asString) else null
                "item_obtained" -> if (whenObject.has("item"))
                    PredicateSpec.ItemObtained(whenObject.get("item").asString) else null
                "custom" -> if (whenObject.has("flag"))
                    PredicateSpec.Custom(whenObject.get("flag").asString) else null
                else -> null
            }
        }
    }
}
