package dev.vornmc.invsize.shared.client;

import dev.vornmc.invsize.shared.InventoryAccess;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

/**
 * Draws the extra inventory rows as a panel extension below the hotbar. The vanilla
 * inventory texture already contains a slot row at v=84 and the bottom border at v=160,
 * so a 176 wide GUI can be extended without any new texture.
 */
public final class InventoryBand {

    private static final int VANILLA_WIDTH = 176;
    private static final int ROW_HEIGHT = 18;
    private static final int BORDER_HEIGHT = 6;

    private InventoryBand() {
    }

    public static void draw(GuiGraphics graphics, int x, int width, int firstRowY, int extraRows) {
        if (width == VANILLA_WIDTH) {
            for (int row = 0; row < extraRows; row++) {
                graphics.blit(AbstractContainerScreen.INVENTORY_LOCATION, x, firstRowY + row * ROW_HEIGHT,
                        0, 84, VANILLA_WIDTH, ROW_HEIGHT);
            }
            graphics.blit(AbstractContainerScreen.INVENTORY_LOCATION, x, firstRowY + extraRows * ROW_HEIGHT,
                    0, 160, VANILLA_WIDTH, BORDER_HEIGHT);
        } else {
            graphics.fill(x, firstRowY, x + width, firstRowY + extraRows * ROW_HEIGHT + BORDER_HEIGHT, 0xFFC6C6C6);
            for (int row = 0; row < extraRows; row++) {
                int rowY = firstRowY + row * ROW_HEIGHT;
                for (int column = 0; column < 9; column++) {
                    int slotX = x + 7 + column * ROW_HEIGHT;
                    graphics.fill(slotX, rowY, slotX + ROW_HEIGHT, rowY + ROW_HEIGHT, 0xFF8B8B8B);
                    graphics.fill(slotX + 1, rowY + 1, slotX + ROW_HEIGHT - 1, rowY + ROW_HEIGHT - 1, 0xFF373737);
                }
            }
        }
        int unlocked = Math.max(0, Math.min(extraRows, InventoryAccess.clientRows() - 3));
        for (int row = unlocked; row < extraRows; row++) {
            int color = InventoryAccess.showLockedSlots() ? 0x99000000 : 0xFFC6C6C6;
            int rowY = firstRowY + row * ROW_HEIGHT;
            graphics.fill(x + 1, rowY, x + width - 1, rowY + ROW_HEIGHT, color);
        }
    }

    public static int height(int extraRows) {
        return extraRows * ROW_HEIGHT + BORDER_HEIGHT;
    }
}
