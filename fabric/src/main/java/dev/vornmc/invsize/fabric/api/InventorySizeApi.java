package dev.vornmc.invsize.fabric.api;

import dev.vornmc.invsize.core.PlayerSizeState;
import dev.vornmc.invsize.fabric.InvSizeFabric;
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
        return InvSizeFabric.currentRows(player);
    }

    /**
     * Grants rows, saturating at the configured maxRows. Returns the number of rows actually granted.
     */
    public static int addRows(ServerPlayer player, int rows) {
        if (rows <= 0) {
            return 0;
        }
        int current = rows(player);
        int allowed = Math.min(rows, InvSizeFabric.CONFIG.maxRows() - current);
        if (allowed <= 0) {
            return 0;
        }
        PlayerSizeState state = ((PlayerSizeAccess) player).invsize$state();
        state.addGrantedRows(allowed);
        InvSizeFabric.refresh(player, true);
        return allowed;
    }

    public static void setRows(ServerPlayer player, int target) {
        int current = rows(player);
        PlayerSizeState state = ((PlayerSizeAccess) player).invsize$state();
        int bonus = current - state.grantedRows();
        state.setGrantedRows(Math.max(0, target - bonus));
        InvSizeFabric.refresh(player, true);
    }

    public static void revokeFlag(ServerPlayer player, String flag) {
        ((PlayerSizeAccess) player).invsize$state().removeFlag(flag);
        InvSizeFabric.refresh(player, true);
    }

    /**
     * Registers a listener called before a size change is applied; returning false vetoes it.
     */
    public static void onRowsChanged(RowsChangedHooks.Listener listener) {
        RowsChangedHooks.register(listener);
    }

    public static void grantFlag(ServerPlayer player, String flag) {
        ((PlayerSizeAccess) player).invsize$state().addFlag(flag);
        InvSizeFabric.refresh(player, true);
    }
}
