package dev.vornmc.invsize.shared.mixin;

import dev.vornmc.invsize.shared.InventoryAccess;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Inventory.class)
public abstract class InventoryMixin {

    @ModifyConstant(method = "<init>", constant = @Constant(intValue = 36))
    private int invsize$allocateMax(int original) {
        return InventoryAccess.maxRows() * 9 + 9;
    }

    @Inject(method = "getFreeSlot", at = @At("HEAD"), cancellable = true)
    private void invsize$getFreeSlot(CallbackInfoReturnable<Integer> cir) {
        Inventory self = (Inventory) (Object) this;
        int limit = Math.min(InventoryAccess.unlockedSlots(self.player), self.items.size());
        for (int slot = 0; slot < limit; slot++) {
            if (self.items.get(slot).isEmpty()) {
                cir.setReturnValue(slot);
                return;
            }
        }
        cir.setReturnValue(-1);
    }

    @Inject(method = "getSlotWithRemainingSpace", at = @At("HEAD"), cancellable = true)
    private void invsize$getSlotWithRemainingSpace(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        Inventory self = (Inventory) (Object) this;
        NonNullList<ItemStack> items = self.items;
        int limit = Math.min(InventoryAccess.unlockedSlots(self.player), items.size());
        for (int slot = 0; slot < limit; slot++) {
            ItemStack existing = items.get(slot);
            if (!existing.isEmpty()
                    && ItemStack.isSameItemSameTags(existing, stack)
                    && existing.getCount() < existing.getMaxStackSize()) {
                cir.setReturnValue(slot);
                return;
            }
        }
        cir.setReturnValue(-1);
    }

    public boolean canPlaceItem(int slot, ItemStack stack) {
        return !InventoryAccess.isLocked((Inventory) (Object) this, slot);
    }
}
