package dev.vornmc.invsize.shared.mixin;

import dev.vornmc.invsize.shared.InventoryAccess;
import dev.vornmc.invsize.shared.client.InventoryBand;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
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

    private static final int VANILLA_HEIGHT = 166;
    private static final int BAND_TOP = 160;

    @Shadow
    private float xMouse;

    @Shadow
    private float yMouse;

    @Unique
    private int invsize$scroll;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void invsize$resize(Player player, CallbackInfo ci) {
        ContainerScreenAccess access = (ContainerScreenAccess) (Object) this;
        access.setImageHeight(VANILLA_HEIGHT + InventoryAccess.extraHeight());
        access.setInventoryLabelY(72);
    }

    @Inject(method = "init", at = @At("RETURN"))
    private void invsize$applyScroll(CallbackInfo ci) {
        invsize$layout();
    }

    /**
     * Anchors the panel to the vanilla top instead of re-centring on the taller image,
     * so widgets vanilla positions from {@code height / 2} (recipe book button and book)
     * stay aligned with the panel.
     */
    @Unique
    private void invsize$layout() {
        Screen screen = (Screen) (Object) this;
        ContainerScreenAccess access = (ContainerScreenAccess) (Object) this;
        int vanillaTop = (screen.height - VANILLA_HEIGHT) / 2;
        int maxScroll = Math.max(0, vanillaTop + access.getImageHeight() - (screen.height - 10));
        invsize$scroll = Math.max(0, Math.min(maxScroll, invsize$scroll));
        access.setTopPos(vanillaTop - invsize$scroll);

        int buttonY = screen.height / 2 - 22 - invsize$scroll;
        for (GuiEventListener listener : screen.children()) {
            if (listener instanceof ImageButton button) {
                button.setY(buttonY);
            }
        }
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        Screen screen = (Screen) (Object) this;
        ContainerScreenAccess access = (ContainerScreenAccess) (Object) this;
        if (access.getImageHeight() <= screen.height - 20) {
            return false;
        }
        invsize$scroll -= (int) Math.round(delta * 18);
        invsize$layout();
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

        graphics.blit(AbstractContainerScreen.INVENTORY_LOCATION, x, y, 0, 0, width, BAND_TOP);
        InventoryBand.draw(graphics, x, width, y + BAND_TOP, extra);

        InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, x + 51, y + 75, 30,
                (float) (x + 51) - this.xMouse, (float) (y + 75 - 50) - this.yMouse,
                ((ScreenAccess) (Object) this).getMinecraft().player);
    }
}
