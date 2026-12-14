package dev.vornmc.invsize.shared;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import dev.vornmc.invsize.shared.mixin.AbstractContainerMenuInvoker;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class InventoryAccess {

    private static final Map<UUID, Integer> SERVER_ROWS = new ConcurrentHashMap<>();
    private static volatile int clientRows = 3;
    private static volatile int maxRows = 6;
    private static volatile boolean showLockedSlots = true;
    private static volatile boolean allowScrollableGui = true;

    private InventoryAccess() {
    }

    public static void configure(int configuredMaxRows, boolean showLocked, boolean scrollable) {
        maxRows = Math.max(3, configuredMaxRows);
        showLockedSlots = showLocked;
        allowScrollableGui = scrollable;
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

    public static boolean allowScrollableGui() {
        return allowScrollableGui;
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
        clientRows = Math.max(3, Math.min(maxRows, rows));
    }

    public static int clientRows() {
        return clientRows;
    }

    public static int firstExtraSlotY(AbstractContainerMenu menu) {
        int min = Integer.MAX_VALUE;
        for (Slot slot : menu.slots) {
            if (slot.container instanceof Inventory && slot.getContainerSlot() >= 36) {
                min = Math.min(min, slot.y);
            }
        }
        return min == Integer.MAX_VALUE ? -1 : min;
    }

    public static boolean hasExtraSlots(AbstractContainerMenu menu) {
        return firstExtraSlotY(menu) >= 0;
    }

    /**
     * Appends one slot per extra inventory position directly below the hotbar row, so the
     * player inventory block keeps its vanilla slot indices and nothing has to be moved.
     */
    public static void appendExtraSlots(AbstractContainerMenu menu, Inventory inventory, Slot hotbarSlot) {
        int extra = extraRows();
        if (extra <= 0) {
            return;
        }
        AbstractContainerMenuInvoker invoker = (AbstractContainerMenuInvoker) menu;
        int baseX = hotbarSlot.x - 8 * 18;
        for (int row = 0; row < extra; row++) {
            for (int column = 0; column < 9; column++) {
                invoker.invsize$addSlot(new Slot(inventory, 36 + row * 9 + column,
                        baseX + column * 18, hotbarSlot.y + 18 * (row + 1)));
            }
        }
    }

    public static Slot lastHotbarSlot(AbstractContainerMenu menu) {
        for (Slot slot : menu.slots) {
            if (slot.container instanceof Inventory && slot.getContainerSlot() == 8) {
                return slot;
            }
        }
        return null;
    }

    public static void setServerRows(UUID id, int rows) {
        SERVER_ROWS.put(id, rows);
    }

    public static void forget(UUID id) {
        SERVER_ROWS.remove(id);
    }
}
