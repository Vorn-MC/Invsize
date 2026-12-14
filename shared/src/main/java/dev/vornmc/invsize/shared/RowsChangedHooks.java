package dev.vornmc.invsize.shared;

import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Listener registry shared by both loaders so a pack can veto or observe a size change before it
 * is applied (shrink included).
 */
public final class RowsChangedHooks {

    public interface Listener {
        /**
         * @return {@code false} to cancel the change and keep the current size.
         */
        boolean rowsChanged(ServerPlayer player, int previousRows, int newRows);
    }

    private static final List<Listener> LISTENERS = new CopyOnWriteArrayList<>();

    private RowsChangedHooks() {
    }

    public static void register(Listener listener) {
        if (listener != null) {
            LISTENERS.add(listener);
        }
    }

    public static void unregister(Listener listener) {
        LISTENERS.remove(listener);
    }

    public static boolean fire(ServerPlayer player, int previousRows, int newRows) {
        for (Listener listener : LISTENERS) {
            if (!listener.rowsChanged(player, previousRows, newRows)) {
                return false;
            }
        }
        return true;
    }
}
