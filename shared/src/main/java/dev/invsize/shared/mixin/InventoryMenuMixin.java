package dev.invsize.shared.mixin;

import dev.invsize.shared.InventoryAccess;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InventoryMenu.class)
public abstract class InventoryMenuMixin {

    @Shadow
    @Final
    public NonNullList<Slot> slots;

    @ModifyConstant(method = "<init>", constant = @Constant(intValue = 84))
    private int invsize$mainRowsY(int original) {
        return original + InventoryAccess.extraHeight();
    }

    @ModifyConstant(method = "<init>", constant = @Constant(intValue = 142))
    private int invsize$hotbarY(int original) {
        return original + InventoryAccess.extraHeight();
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void invsize$addExtraRows(Inventory inventory, boolean active, Player owner, CallbackInfo ci) {
        int extra = InventoryAccess.extraRows();
        for (int row = 0; row < extra; row++) {
            for (int column = 0; column < 9; column++) {
                slots.add(new Slot(inventory, 36 + row * 9 + column, 8 + column * 18, 84 + row * 18));
            }
        }
    }
}
