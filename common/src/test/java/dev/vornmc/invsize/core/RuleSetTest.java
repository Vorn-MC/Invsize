package dev.vornmc.invsize.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RuleSetTest {

    private static final String RULES = """
            [
              {"id": "dragon", "rows": 2, "when": {"type": "advancement", "advancement": "minecraft:end/kill_dragon"}},
              {"id": "levels", "rows": 1, "when": {"type": "xp_level", "level": 30}},
              {"id": "rich", "rows": 1, "when": {"type": "scoreboard", "objective": "money", "min": 1000}},
              {"id": "time", "rows": 1, "when": {"type": "playtime", "ticks": 72000}},
              {"id": "nether", "rows": 1, "when": {"type": "dimension_visited", "dimension": "minecraft:the_nether"}},
              {"id": "diamond", "rows": 1, "when": {"type": "item_obtained", "item": "minecraft:diamond"}},
              {"id": "flag", "rows": 1, "when": {"type": "custom", "flag": "quest_5"}}
            ]
            """;

    @Test
    void parsesEveryPredicateType() {
        RuleSet rules = RuleSet.parse(RULES);
        assertEquals(7, rules.rules().size());
    }

    @Test
    void bonusIsAdditiveAndOnlyCountsSatisfiedRules() {
        RuleSet rules = RuleSet.parse(RULES);
        FakeFacts facts = new FakeFacts();
        assertEquals(0, rules.bonusFor(facts));

        facts.advancements.add("minecraft:end/kill_dragon");
        facts.xpLevel = 30;
        assertEquals(3, rules.bonusFor(facts));

        facts.score = 1000;
        facts.playtime = 72000;
        facts.dimensions.add("minecraft:the_nether");
        facts.items.add("minecraft:diamond");
        facts.flags.add("quest_5");
        assertEquals(8, rules.bonusFor(facts));
    }

    @Test
    void thresholdsAreInclusive() {
        RuleSet rules = RuleSet.parse("""
                [{"id": "levels", "rows": 1, "when": {"type": "xp_level", "level": 10}}]
                """);
        FakeFacts facts = new FakeFacts();
        facts.xpLevel = 9;
        assertEquals(0, rules.bonusFor(facts));
        facts.xpLevel = 10;
        assertEquals(1, rules.bonusFor(facts));
    }

    @Test
    void malformedEntriesAreDropped() {
        RuleSet rules = RuleSet.parse("""
                [
                  {"rows": 1},
                  {"id": "zero", "rows": 0, "when": {"type": "xp_level", "level": 1}},
                  {"id": "unknown", "rows": 1, "when": {"type": "nope"}},
                  {"id": "ok", "rows": 2, "when": {"type": "xp_level", "level": 1}}
                ]
                """);
        assertEquals(1, rules.rules().size());
        assertEquals("ok", rules.rules().get(0).id());
    }

    @Test
    void acceptsSingleRuleFile() {
        RuleSet rules = RuleSet.parse("""
                {"id": "solo", "rows": 1, "when": {"type": "custom", "flag": "x"}}
                """);
        assertEquals(1, rules.rules().size());
        assertEquals("solo", rules.rules().get(0).id());
    }

    @Test
    void acceptsObjectWrapper() {
        RuleSet rules = RuleSet.parse("""
                {"rules": [{"id": "a", "rows": 1, "when": {"type": "custom", "flag": "x"}}]}
                """);
        assertEquals(1, rules.rules().size());
    }
}
