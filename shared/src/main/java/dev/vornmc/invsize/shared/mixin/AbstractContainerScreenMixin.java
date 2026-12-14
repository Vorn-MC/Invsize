package dev.vornmc.invsize.shared.mixin;

import dev.vornmc.invsize.shared.InventoryAccess;
import dev.vornmc.invsize.shared.client.InventoryBand;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {

    @Unique
    private int invsize$scroll;

    /**
     * {@code ContainerScreen#renderBg} recomputes its own origin from the screen size instead of
     * using {@code topPos}, so scrolling only the slots would leave the background behind. The
     * background is translated by the scroll amount and the band is drawn inside that
     * translation with a matching offset.
     */
    @Inject(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderBg(Lnet/minecraft/client/gui/GuiGraphics;FII)V",
            shift = At.Shift.BEFORE))
    private void invsize$pushBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (invsize$scroll != 0) {
            graphics.pose().pushPose();
            graphics.pose().translate(0.0F, -invsize$scroll, 0.0F);
        }
    }

    @Inject(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderBg(Lnet/minecraft/client/gui/GuiGraphics;FII)V",
            shift = At.Shift.AFTER))
    private void invsize$drawExtraBand(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        ContainerScreenAccess access = (ContainerScreenAccess) (Object) this;
        AbstractContainerMenu menu = access.getMenu();
        if (!(menu instanceof InventoryMenu)) {
            int extra = InventoryAccess.extraRows();
            int firstY = InventoryAccess.firstExtraSlotY(menu);
            if (extra > 0 && firstY >= 0) {
                InventoryBand.draw(graphics, access.getLeftPos(), access.getImageWidth(),
                        access.getTopPos() + firstY - 1 + invsize$scroll, extra);
            }
        }
        if (invsize$scroll != 0) {
            graphics.pose().popPose();
        }
    }

    @Inject(method = "init", at = @At("RETURN"))
    private void invsize$layout(CallbackInfo ci) {
        ContainerScreenAccess access = (ContainerScreenAccess) (Object) this;
        AbstractContainerMenu menu = access.getMenu();
        if (menu instanceof InventoryMenu || InventoryAccess.extraRows() <= 0
                || !InventoryAccess.hasExtraSlots(menu)) {
            return;
        }
        Screen screen = (Screen) (Object) this;
        invsize$scroll = Math.max(0, Math.min(invsize$maxScroll(access, screen), invsize$scroll));
        access.setTopPos(invsize$vanillaTop(access, screen) - invsize$scroll);
    }

    @Unique
    private static int invsize$panelHeight(ContainerScreenAccess access) {
        return access.getImageHeight() + InventoryAccess.extraHeight();
    }

    @Unique
    private static int invsize$maxScroll(ContainerScreenAccess access, Screen screen) {
        if (!InventoryAccess.allowScrollableGui()) {
            return 0;
        }
        return Math.max(0, invsize$panelHeight(access) + 20 - screen.height);
    }

    @Unique
    private static int invsize$vanillaTop(ContainerScreenAccess access, Screen screen) {
        return (screen.height - access.getImageHeight()) / 2;
    }

    /**
     * Wheel support for panels taller than the window. Added to the target class, so it overrides
     * {@code Screen#mouseScrolled} and only claims the event when it actually scrolls.
     */
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        ContainerScreenAccess access = (ContainerScreenAccess) (Object) this;
        AbstractContainerMenu menu = access.getMenu();
        if (menu instanceof InventoryMenu || !InventoryAccess.hasExtraSlots(menu)) {
            return false;
        }
        Screen screen = (Screen) (Object) this;
        int maxScroll = invsize$maxScroll(access, screen);
        if (maxScroll <= 0) {
            return false;
        }
        int target = (int) Math.round(invsize$scroll - delta * 18);
        invsize$scroll = Math.max(0, Math.min(maxScroll, target));
        access.setTopPos(invsize$vanillaTop(access, screen) - invsize$scroll);
        return true;
    }
}
