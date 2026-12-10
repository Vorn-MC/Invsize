package dev.invsize.shared;

import dev.invsize.core.PlayerSizeState;

public interface PlayerSizeAccess {

    PlayerSizeState invsize$state();

    void invsize$setState(PlayerSizeState state);
}
