package dev.invsize.shared;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class InventoryAccess {

    private static final Map<UUID, Integer> SERVER_ROWS = new ConcurrentHashMap<>();
    private static volatile int clientRows = 3;
    private static volatile int maxRows = 6;
    private static volatile boolean showLockedSlots = true;

    private InventoryAccess() {
    }

    public static void configure(int configuredMaxRows, boolean showLocked) {
        maxRows = Math.max(3, configuredMaxRows);
        showLockedSlots = showLocked;
    }

    public static int maxRows() {
        return maxRows;
    }

    public static int extraRows() {
        return Math.max(0, maxRows - 3);
    }

    public static int extraHeight() {
        return extraRows() * 18;
    }

    public static boolean showLockedSlots() {
        return showLockedSlots;
    }

    public static int rows(Player player) {
        if (player.level().isClientSide()) {
            return clientRows;
        }
        return SERVER_ROWS.getOrDefault(player.getUUID(), 3);
    }

    public static int unlockedSlots(Player player) {
        return rows(player) * 9 + 9;
    }

    public static boolean isLocked(Inventory inventory, int slot) {
        return slot >= unlockedSlots(inventory.player);
    }

    public static void setClientRows(int rows) {
        clientRows = Math.max(3, rows);
    }

    public static int clientRows() {
        return clientRows;
    }

    public static void setServerRows(UUID id, int rows) {
        SERVER_ROWS.put(id, rows);
    }

    public static void forget(UUID id) {
        SERVER_ROWS.remove(id);
    }
}
