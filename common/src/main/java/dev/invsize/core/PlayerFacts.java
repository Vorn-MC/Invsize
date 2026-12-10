package dev.invsize.core;

public interface PlayerFacts {

    boolean hasAdvancement(String id);

    int xpLevel();

    int scoreboard(String objective);

    long playtimeTicks();

    boolean visitedDimension(String id);

    boolean obtainedItem(String id);

    boolean hasFlag(String flag);
}
