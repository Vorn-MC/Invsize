package dev.invsize.core;

public sealed interface PredicateSpec {

    record Advancement(String id) implements PredicateSpec {
    }

    record XpLevel(int level) implements PredicateSpec {
    }

    record Scoreboard(String objective, int min) implements PredicateSpec {
    }

    record Playtime(long ticks) implements PredicateSpec {
    }

    record DimensionVisited(String dimension) implements PredicateSpec {
    }

    record ItemObtained(String item) implements PredicateSpec {
    }

    record Custom(String flag) implements PredicateSpec {
    }
}
