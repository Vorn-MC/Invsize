package dev.invsize.shared.mixin;

import dev.invsize.shared.InventoryAccess;
import dev.invsize.shared.client.InventoryBand;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {

    @Inject(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderBg(Lnet/minecraft/client/gui/GuiGraphics;FII)V",
            shift = At.Shift.AFTER))
    private void invsize$drawExtraBand(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        ContainerScreenAccess access = (ContainerScreenAccess) (Object) this;
        AbstractContainerMenu menu = access.getMenu();
        if (menu instanceof InventoryMenu) {
            return;
        }
        int extra = InventoryAccess.extraRows();
        if (extra <= 0) {
            return;
        }
        int firstY = InventoryAccess.firstExtraSlotY(menu);
        if (firstY < 0) {
            return;
        }
        InventoryBand.draw(graphics, access.getLeftPos(), access.getImageWidth(),
                access.getTopPos() + firstY - 1, extra);
    }
}
