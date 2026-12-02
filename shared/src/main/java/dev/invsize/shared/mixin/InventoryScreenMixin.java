package dev.invsize.shared.mixin;

import dev.invsize.shared.InventoryAccess;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin {

    @Shadow
    private float xMouse;

    @Shadow
    private float yMouse;

    @Unique
    private int invsize$scroll;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void invsize$resize(Player player, CallbackInfo ci) {
        ContainerScreenAccess access = (ContainerScreenAccess) (Object) this;
        access.setImageHeight(166 + InventoryAccess.extraHeight());
        access.setInventoryLabelY(access.getImageHeight() - 94);
    }

    @Inject(method = "init", at = @At("RETURN"))
    private void invsize$applyScroll(CallbackInfo ci) {
        Screen screen = (Screen) (Object) this;
        ContainerScreenAccess access = (ContainerScreenAccess) (Object) this;
        int available = screen.height - 20;
        if (access.getImageHeight() <= available) {
            invsize$scroll = 0;
            return;
        }
        int maxScroll = access.getImageHeight() - available;
        invsize$scroll = Math.max(0, Math.min(maxScroll, invsize$scroll));
        access.setTopPos(10 - invsize$scroll);
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        Screen screen = (Screen) (Object) this;
        ContainerScreenAccess access = (ContainerScreenAccess) (Object) this;
        int available = screen.height - 20;
        if (access.getImageHeight() <= available) {
            return false;
        }
        int maxScroll = access.getImageHeight() - available;
        int next = invsize$scroll - (int) Math.round(delta * 18);
        invsize$scroll = Math.max(0, Math.min(maxScroll, next));
        access.setTopPos(10 - invsize$scroll);
        return true;
    }

    @Inject(method = "renderBg", at = @At("HEAD"), cancellable = true)
    private void invsize$renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY, CallbackInfo ci) {
        ci.cancel();
        ContainerScreenAccess access = (ContainerScreenAccess) (Object) this;
        int x = access.getLeftPos();
        int y = access.getTopPos();
        int width = access.getImageWidth();
        int extra = InventoryAccess.extraRows();

        graphics.blit(AbstractContainerScreen.INVENTORY_LOCATION, x, y, 0, 0, width, 84);
        for (int row = 0; row < extra; row++) {
            graphics.blit(AbstractContainerScreen.INVENTORY_LOCATION, x, y + 84 + row * 18, 0, 84, width, 18);
        }
        graphics.blit(AbstractContainerScreen.INVENTORY_LOCATION, x, y + 84 + extra * 18, 0, 84, width, 82);

        int unlockedExtra = Math.max(0, Math.min(extra, InventoryAccess.clientRows() - 3));
        for (int row = unlockedExtra; row < extra; row++) {
            int color = InventoryAccess.showLockedSlots() ? 0x99000000 : 0xFFC6C6C6;
            int top = y + 84 + row * 18;
            graphics.fill(x + 1, top, x + width - 1, top + 18, color);
        }

        InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, x + 51, y + 75, 30,
                (float) (x + 51) - this.xMouse, (float) (y + 75 - 50) - this.yMouse,
                ((ScreenAccess) (Object) this).getMinecraft().player);
    }
}
