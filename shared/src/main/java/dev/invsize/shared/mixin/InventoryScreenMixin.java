package dev.invsize.shared.mixin;

import dev.invsize.shared.InventoryAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin {

    @Shadow
    @Final
    public static ResourceLocation INVENTORY_LOCATION;

    @Shadow
    protected Minecraft minecraft;

    @Shadow
    public int width;

    @Shadow
    public int height;

    @Shadow
    protected int imageWidth;

    @Shadow
    protected int imageHeight;

    @Shadow
    protected int inventoryLabelY;

    @Shadow
    protected int leftPos;

    @Shadow
    protected int topPos;

    @Shadow
    private float xMouse;

    @Shadow
    private float yMouse;

    @Unique
    private int invsize$scroll;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void invsize$resize(Player player, CallbackInfo ci) {
        this.imageHeight = 166 + InventoryAccess.extraHeight();
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Inject(method = "init", at = @At("RETURN"))
    private void invsize$applyScroll(CallbackInfo ci) {
        int available = this.height - 20;
        if (this.imageHeight <= available) {
            invsize$scroll = 0;
            return;
        }
        int maxScroll = this.imageHeight - available;
        invsize$scroll = Math.max(0, Math.min(maxScroll, invsize$scroll));
        this.topPos = 10 - invsize$scroll;
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int available = this.height - 20;
        if (this.imageHeight <= available) {
            return false;
        }
        int maxScroll = this.imageHeight - available;
        int next = invsize$scroll - (int) Math.round(delta * 18);
        invsize$scroll = Math.max(0, Math.min(maxScroll, next));
        this.topPos = 10 - invsize$scroll;
        return true;
    }

    @Inject(method = "renderBg", at = @At("HEAD"), cancellable = true)
    private void invsize$renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY, CallbackInfo ci) {
        ci.cancel();
        int x = this.leftPos;
        int y = this.topPos;
        int extra = InventoryAccess.extraRows();
        graphics.blit(INVENTORY_LOCATION, x, y, 0, 0, this.imageWidth, 84);
        for (int row = 0; row < extra; row++) {
            graphics.blit(INVENTORY_LOCATION, x, y + 84 + row * 18, 0, 84, this.imageWidth, 18);
        }
        graphics.blit(INVENTORY_LOCATION, x, y + 84 + extra * 18, 0, 84, this.imageWidth, 82);

        int unlockedExtra = Math.max(0, Math.min(extra, InventoryAccess.clientRows() - 3));
        for (int row = unlockedExtra; row < extra; row++) {
            int color = InventoryAccess.showLockedSlots() ? 0x99000000 : 0xFFC6C6C6;
            int top = y + 84 + row * 18;
            graphics.fill(x + 1, top, x + this.imageWidth - 1, top + 18, color);
        }

        InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, x + 51, y + 75, 30,
                (float) (x + 51) - this.xMouse, (float) (y + 75 - 50) - this.yMouse, this.minecraft.player);
    }
}
