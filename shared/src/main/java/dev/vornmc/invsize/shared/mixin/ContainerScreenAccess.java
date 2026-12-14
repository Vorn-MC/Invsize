package dev.vornmc.invsize.shared.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractContainerScreen.class)
public interface ContainerScreenAccess {

    @Accessor("menu")
    AbstractContainerMenu getMenu();

    @Accessor("imageWidth")
    int getImageWidth();

    @Accessor("imageHeight")
    int getImageHeight();

    @Accessor("imageHeight")
    void setImageHeight(int value);

    @Accessor("inventoryLabelY")
    void setInventoryLabelY(int value);

    @Accessor("leftPos")
    int getLeftPos();

    @Accessor("topPos")
    int getTopPos();

    @Accessor("topPos")
    void setTopPos(int value);
}
