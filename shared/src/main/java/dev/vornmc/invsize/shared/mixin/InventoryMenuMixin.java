package dev.vornmc.invsize.shared.mixin;

import dev.vornmc.invsize.shared.InventoryAccess;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(InventoryMenu.class)
public abstract class InventoryMenuMixin {

    private static final int CRAFT_END = 9;
    private static final int MAIN_START = 9;
    private static final int MAIN_END = 36;
    private static final int HOTBAR_END = 45;
    private static final int EXTRA_START = 46;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void invsize$addExtraRows(Inventory inventory, boolean active, Player owner, CallbackInfo ci) {
        AbstractContainerMenu self = (AbstractContainerMenu) (Object) this;
        if (InventoryAccess.extraRows() <= 0) {
            return;
        }
        Slot hotbar = InventoryAccess.lastHotbarSlot(self);
        if (hotbar != null) {
            InventoryAccess.appendExtraSlots(self, inventory, hotbar);
        }
    }

    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void invsize$quickMoveStack(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
        int extra = InventoryAccess.extraRows();
        if (extra <= 0) {
            return;
        }
        AbstractContainerMenu self = (AbstractContainerMenu) (Object) this;
        if (index < 0 || index >= self.slots.size()) {
            return;
        }
        Slot slot = self.slots.get(index);
        ItemStack stack = slot.getItem();
        if (stack.isEmpty()) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }
        ItemStack before = stack.copy();
        int extraEnd = HOTBAR_END + extra * 9;
        boolean moved;
        if (index == 0) {
            moved = move(self, stack, MAIN_START, MAIN_END, true)
                    || move(self, stack, EXTRA_START, extraEnd, true)
                    || move(self, stack, MAIN_END, HOTBAR_END, true);
            if (moved) {
                slot.onQuickCraft(stack, before);
            }
        } else if (index < CRAFT_END) {
            moved = move(self, stack, MAIN_START, MAIN_END, false)
                    || move(self, stack, EXTRA_START, extraEnd, false)
                    || move(self, stack, MAIN_END, HOTBAR_END, false);
        } else if (index < MAIN_END) {
            moved = move(self, stack, MAIN_END, HOTBAR_END, false);
        } else if (index < HOTBAR_END) {
            moved = move(self, stack, MAIN_START, MAIN_END, false)
                    || move(self, stack, EXTRA_START, extraEnd, false);
        } else if (index >= EXTRA_START && index < extraEnd) {
            moved = move(self, stack, MAIN_END, HOTBAR_END, false)
                    || move(self, stack, MAIN_START, MAIN_END, false);
        } else {
            moved = move(self, stack, MAIN_START, MAIN_END, false)
                    || move(self, stack, EXTRA_START, extraEnd, false)
                    || move(self, stack, MAIN_END, HOTBAR_END, false);
        }
        if (!moved) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == before.getCount()) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }
        slot.onTake(player, stack);
        cir.setReturnValue(before);
    }

    private static boolean move(AbstractContainerMenu menu, ItemStack stack, int start, int end, boolean reverse) {
        return ((AbstractContainerMenuInvoker) menu).invsize$moveItemStackTo(stack, start, end, reverse);
    }
}
