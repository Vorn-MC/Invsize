package dev.vornmc.invsize.forge.api;

import dev.vornmc.invsize.core.PlayerSizeState;
import dev.vornmc.invsize.forge.InvSizeForge;
import dev.vornmc.invsize.shared.PlayerSizeAccess;
import dev.vornmc.invsize.shared.RowsChangedHooks;
import net.minecraft.server.level.ServerPlayer;

/**
 * Entry point for other mods and command-driven economies.
 */
public final class InventorySizeApi {

    private InventorySizeApi() {
    }

    public static int rows(ServerPlayer player) {
        return InvSizeForge.currentRows(player);
    }

    public static int addRows(ServerPlayer player, int rows) {
        if (rows <= 0) {
            return 0;
        }
        int current = rows(player);
        int allowed = Math.min(rows, InvSizeForge.CONFIG.maxRows() - current);
        if (allowed <= 0) {
            return 0;
        }
        PlayerSizeState state = ((PlayerSizeAccess) player).invsize$state();
        state.addGrantedRows(allowed);
        InvSizeForge.refresh(player, true);
        return allowed;
    }

    public static void setRows(ServerPlayer player, int target) {
        int current = rows(player);
        PlayerSizeState state = ((PlayerSizeAccess) player).invsize$state();
        int bonus = current - state.grantedRows();
        state.setGrantedRows(Math.max(0, target - bonus));
        InvSizeForge.refresh(player, true);
    }

    public static void revokeFlag(ServerPlayer player, String flag) {
        ((PlayerSizeAccess) player).invsize$state().removeFlag(flag);
        InvSizeForge.refresh(player, true);
    }

    /**
     * Registers a listener called before a size change is applied; returning false vetoes it.
     */
    public static void onRowsChanged(RowsChangedHooks.Listener listener) {
        RowsChangedHooks.register(listener);
    }

    public static void grantFlag(ServerPlayer player, String flag) {
        ((PlayerSizeAccess) player).invsize$state().addFlag(flag);
        InvSizeForge.refresh(player, true);
    }
}
