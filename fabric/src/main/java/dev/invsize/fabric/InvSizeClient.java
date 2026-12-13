package dev.invsize.fabric;

import dev.invsize.shared.InvSizeCore;
import dev.invsize.shared.InventoryAccess;
import dev.invsize.core.SizeConfig;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.FriendlyByteBuf;

public final class InvSizeClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        SizeConfig config = InvSizeCore.readConfig(
                FabricLoader.getInstance().getConfigDir().resolve("inventorysize.json"));
        InventoryAccess.configure(config.maxRows(), config.showLockedSlots(), config.allowScrollableGui());

        ClientPlayNetworking.registerGlobalReceiver(InvSizeFabric.ROWS_ID, (client, handler, buf, sender) -> {
            int rows = buf.readVarInt();
            client.execute(() -> InventoryAccess.setClientRows(rows));
        });

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            FriendlyByteBuf buf = PacketByteBufs.create();
            buf.writeInt(InventoryAccess.maxRows());
            ClientPlayNetworking.send(InvSizeFabric.HELLO_ID, buf);
        });
    }
}
