package dev.vornmc.invsize.shared;

import dev.vornmc.invsize.core.PlayerSizeState;

public interface PlayerSizeAccess {

    PlayerSizeState invsize$state();

    void invsize$setState(PlayerSizeState state);
}
