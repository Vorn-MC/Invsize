package dev.vornmc.invsize.forge;

import dev.vornmc.invsize.core.Ids;
import dev.vornmc.invsize.shared.InventoryAccess;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Ids.MOD_ID, value = Dist.CLIENT)
public final class InvSizeForgeClient {

    private InvSizeForgeClient() {
    }

    @SubscribeEvent
    public static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        ForgeNetwork.CHANNEL.sendToServer(new ForgeNetwork.HelloMessage(InventoryAccess.maxRows()));
    }
}
