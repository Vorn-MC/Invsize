package dev.vornmc.invsize.shared.mixin;

import dev.vornmc.invsize.core.Ids;
import dev.vornmc.invsize.core.PlayerSizeState;
import dev.vornmc.invsize.shared.PlayerSizeAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerStateMixin implements PlayerSizeAccess {

    @Unique
    private PlayerSizeState invsize$state = new PlayerSizeState();

    @Override
    public PlayerSizeState invsize$state() {
        return invsize$state;
    }

    @Override
    public void invsize$setState(PlayerSizeState state) {
        invsize$state = state == null ? new PlayerSizeState() : state;
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void invsize$read(CompoundTag tag, CallbackInfo ci) {
        if (tag.contains(Ids.STATE_TAG, Tag.TAG_STRING)) {
            invsize$state = PlayerSizeState.fromJson(tag.getString(Ids.STATE_TAG));
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void invsize$write(CompoundTag tag, CallbackInfo ci) {
        tag.putString(Ids.STATE_TAG, invsize$state.toJson());
    }
}
