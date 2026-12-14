package dev.vornmc.invsize.shared.mixin;

import dev.vornmc.invsize.core.PlayerSizeState;
import dev.vornmc.invsize.shared.PlayerSizeAccess;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Dying respawns a fresh ServerPlayer and copies vanilla state over; without this the
 * rows bought through the growth mode would be lost.
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {

    @Inject(method = "restoreFrom", at = @At("TAIL"))
    private void invsize$restore(ServerPlayer oldPlayer, boolean keepInventory, CallbackInfo ci) {
        PlayerSizeState old = ((PlayerSizeAccess) oldPlayer).invsize$state();
        ((PlayerSizeAccess) this).invsize$setState(old.copy());
    }
}
