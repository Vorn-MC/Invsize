package dev.vornmc.invsize.shared;

import dev.vornmc.invsize.core.PlayerFacts;
import dev.vornmc.invsize.core.PlayerSizeState;
import net.minecraft.advancements.Advancement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.scores.Objective;

public final class Facts implements PlayerFacts {

    private final ServerPlayer player;
    private final PlayerSizeState state;

    public Facts(ServerPlayer player, PlayerSizeState state) {
        this.player = player;
        this.state = state;
    }

    @Override
    public boolean hasAdvancement(String id) {
        ResourceLocation location = ResourceLocation.tryParse(id);
        if (location == null) {
            return false;
        }
        Advancement advancement = player.getServer().getAdvancements().getAdvancement(location);
        return advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone();
    }

    @Override
    public int xpLevel() {
        return player.experienceLevel;
    }

    @Override
    public int scoreboard(String objective) {
        Objective found = player.getScoreboard().getObjective(objective);
        if (found == null) {
            return 0;
        }
        return player.getScoreboard().getOrCreatePlayerScore(player.getScoreboardName(), found).getScore();
    }

    @Override
    public long playtimeTicks() {
        return player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME));
    }

    @Override
    public boolean visitedDimension(String id) {
        return state.visited(id);
    }

    @Override
    public boolean obtainedItem(String id) {
        return state.obtained(id);
    }

    @Override
    public boolean hasFlag(String flag) {
        return state.hasFlag(flag);
    }
}
