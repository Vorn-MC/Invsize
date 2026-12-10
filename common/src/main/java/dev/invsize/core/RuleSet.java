package dev.invsize.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.List;

public final class RuleSet {

    private final List<SizeRule> rules;

    public RuleSet(List<SizeRule> rules) {
        this.rules = List.copyOf(rules);
    }

    public static RuleSet empty() {
        return new RuleSet(List.of());
    }

    public List<SizeRule> rules() {
        return rules;
    }

    public int bonusFor(PlayerFacts facts) {
        int bonus = 0;
        for (SizeRule rule : rules) {
            if (matches(rule.when(), facts)) {
                bonus += rule.rows();
            }
        }
        return bonus;
    }

    public static boolean matches(PredicateSpec spec, PlayerFacts facts) {
        if (spec instanceof PredicateSpec.Advancement advancement) {
            return facts.hasAdvancement(advancement.id());
        }
        if (spec instanceof PredicateSpec.XpLevel xpLevel) {
            return facts.xpLevel() >= xpLevel.level();
        }
        if (spec instanceof PredicateSpec.Scoreboard scoreboard) {
            return facts.scoreboard(scoreboard.objective()) >= scoreboard.min();
        }
        if (spec instanceof PredicateSpec.Playtime playtime) {
            return facts.playtimeTicks() >= playtime.ticks();
        }
        if (spec instanceof PredicateSpec.DimensionVisited dimension) {
            return facts.visitedDimension(dimension.dimension());
        }
        if (spec instanceof PredicateSpec.ItemObtained item) {
            return facts.obtainedItem(item.item());
        }
        if (spec instanceof PredicateSpec.Custom custom) {
            return facts.hasFlag(custom.flag());
        }
        return false;
    }

    public static RuleSet parse(String json) {
        if (json == null || json.isBlank()) {
            return empty();
        }
        JsonElement root = JsonParser.parseString(json);
        JsonArray array;
        if (root.isJsonArray()) {
            array = root.getAsJsonArray();
        } else if (root.isJsonObject() && root.getAsJsonObject().has("rules")) {
            array = root.getAsJsonObject().getAsJsonArray("rules");
        } else if (root.isJsonObject() && root.getAsJsonObject().has("when")) {
            SizeRule single = parseRule(root.getAsJsonObject(), 0);
            return single == null ? empty() : new RuleSet(List.of(single));
        } else {
            return empty();
        }
        List<SizeRule> parsed = new ArrayList<>();
        int index = 0;
        for (JsonElement element : array) {
            SizeRule rule = parseRule(element.getAsJsonObject(), index++);
            if (rule != null) {
                parsed.add(rule);
            }
        }
        return new RuleSet(parsed);
    }

    private static SizeRule parseRule(JsonObject object, int index) {
        String id = object.has("id") ? object.get("id").getAsString() : "rule_" + index;
        int rows = object.has("rows") ? object.get("rows").getAsInt() : 0;
        if (!object.has("when") || !object.get("when").isJsonObject()) {
            return null;
        }
        PredicateSpec spec = parsePredicate(object.getAsJsonObject("when"));
        if (spec == null || rows <= 0) {
            return null;
        }
        return new SizeRule(id, spec, rows);
    }

    private static PredicateSpec parsePredicate(JsonObject when) {
        String type = when.has("type") ? when.get("type").getAsString() : "";
        switch (type) {
            case "advancement":
                return when.has("advancement") ? new PredicateSpec.Advancement(when.get("advancement").getAsString()) : null;
            case "xp_level":
                return when.has("level") ? new PredicateSpec.XpLevel(when.get("level").getAsInt()) : null;
            case "scoreboard":
                if (!when.has("objective")) {
                    return null;
                }
                return new PredicateSpec.Scoreboard(when.get("objective").getAsString(),
                        when.has("min") ? when.get("min").getAsInt() : 1);
            case "playtime":
                return when.has("ticks") ? new PredicateSpec.Playtime(when.get("ticks").getAsLong()) : null;
            case "dimension_visited":
                return when.has("dimension") ? new PredicateSpec.DimensionVisited(when.get("dimension").getAsString()) : null;
            case "item_obtained":
                return when.has("item") ? new PredicateSpec.ItemObtained(when.get("item").getAsString()) : null;
            case "custom":
                return when.has("flag") ? new PredicateSpec.Custom(when.get("flag").getAsString()) : null;
            default:
                return null;
        }
    }
}
