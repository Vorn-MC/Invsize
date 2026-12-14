package dev.vornmc.invsize.core;

import java.util.HashSet;
import java.util.Set;

public final class FakeFacts implements PlayerFacts {

    final Set<String> advancements = new HashSet<>();
    final Set<String> dimensions = new HashSet<>();
    final Set<String> items = new HashSet<>();
    final Set<String> flags = new HashSet<>();
    int xpLevel;
    long playtime;
    int score;

    @Override
    public boolean hasAdvancement(String id) {
        return advancements.contains(id);
    }

    @Override
    public int xpLevel() {
        return xpLevel;
    }

    @Override
    public int scoreboard(String objective) {
        return score;
    }

    @Override
    public long playtimeTicks() {
        return playtime;
    }

    @Override
    public boolean visitedDimension(String id) {
        return dimensions.contains(id);
    }

    @Override
    public boolean obtainedItem(String id) {
        return items.contains(id);
    }

    @Override
    public boolean hasFlag(String flag) {
        return flags.contains(flag);
    }
}
