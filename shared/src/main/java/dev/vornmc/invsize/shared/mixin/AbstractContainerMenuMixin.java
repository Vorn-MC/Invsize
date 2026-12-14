package dev.vornmc.invsize.shared.mixin;

import dev.vornmc.invsize.shared.InventoryAccess;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Every vanilla container menu adds the player inventory as its last block of slots, so
 * extending right after the last hotbar slot keeps vanilla slot indices intact.
 */
@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMenuMixin {

    @Inject(method = "addSlot", at = @At("RETURN"))
    private void invsize$extendPlayerInventory(Slot added, CallbackInfoReturnable<Slot> cir) {
        if (InventoryAccess.extraRows() <= 0) {
            return;
        }
        if (!(added.container instanceof Inventory inventory) || added.getContainerSlot() != 8) {
            return;
        }
        AbstractContainerMenu self = (AbstractContainerMenu) (Object) this;
        if (self instanceof InventoryMenu || self.getClass().getName().contains("Creative")) {
            return;
        }
        if (InventoryAccess.hasExtraSlots(self)) {
            return;
        }
        InventoryAccess.appendExtraSlots(self, inventory, added);
    }
}
