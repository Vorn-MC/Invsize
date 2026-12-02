package dev.invsize.shared.mixin;

import dev.invsize.shared.InventoryAccess;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Slot.class)
public abstract class SlotMixin {

    @Shadow
    @Final
    public Container container;

    @Shadow
    public abstract int getContainerSlot();

    @Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
    private void invsize$mayPlace(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (invsize$locked()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "mayPickup", at = @At("HEAD"), cancellable = true)
    private void invsize$mayPickup(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (invsize$locked()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "isActive", at = @At("HEAD"), cancellable = true)
    private void invsize$isActive(CallbackInfoReturnable<Boolean> cir) {
        if (invsize$locked()) {
            cir.setReturnValue(false);
        }
    }

    private boolean invsize$locked() {
        if (container instanceof Inventory inventory) {
            return InventoryAccess.isLocked(inventory, getContainerSlot());
        }
        return false;
    }
}
