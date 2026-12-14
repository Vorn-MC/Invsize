package dev.vornmc.invsize.shared.mixin;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractContainerMenu.class)
public interface AbstractContainerMenuInvoker {

    @Invoker("moveItemStackTo")
    boolean invsize$moveItemStackTo(ItemStack stack, int startIndex, int endIndex, boolean reverse);

    @Invoker("addSlot")
    Slot invsize$addSlot(Slot slot);
}
