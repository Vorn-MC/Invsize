package dev.vornmc.invsize.forge;

import dev.vornmc.invsize.core.Ids;
import dev.vornmc.invsize.shared.InventoryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

public final class ForgeNetwork {

    private static final String PROTOCOL = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(Ids.MOD_ID, "main"))
            .networkProtocolVersion(() -> PROTOCOL)
            .clientAcceptedVersions(PROTOCOL::equals)
            .serverAcceptedVersions(PROTOCOL::equals)
            .simpleChannel();

    private ForgeNetwork() {
    }

    public static void register() {
        CHANNEL.messageBuilder(RowsMessage.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(RowsMessage::encode)
                .decoder(RowsMessage::decode)
                .consumerMainThread(RowsMessage::handle)
                .add();
        CHANNEL.messageBuilder(HelloMessage.class, 1, NetworkDirection.PLAY_TO_SERVER)
                .encoder(HelloMessage::encode)
                .decoder(HelloMessage::decode)
                .consumerMainThread(HelloMessage::handle)
                .add();
    }

    public static void sendRows(ServerPlayer player, int rows) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new RowsMessage(rows));
    }

    public record RowsMessage(int rows) {

        public static void encode(RowsMessage message, FriendlyByteBuf buffer) {
            buffer.writeVarInt(message.rows());
        }

        public static RowsMessage decode(FriendlyByteBuf buffer) {
            return new RowsMessage(buffer.readVarInt());
        }

        public static void handle(RowsMessage message, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> InventoryAccess.setClientRows(message.rows()));
            context.setPacketHandled(true);
        }
    }

    public record HelloMessage(int maxRows) {

        public static void encode(HelloMessage message, FriendlyByteBuf buffer) {
            buffer.writeInt(message.maxRows());
        }

        public static HelloMessage decode(FriendlyByteBuf buffer) {
            return new HelloMessage(buffer.readInt());
        }

        public static void handle(HelloMessage message, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player == null) {
                    return;
                }
                int serverMaxRows = InvSizeForge.CONFIG.maxRows();
                if (message.maxRows() != serverMaxRows) {
                    player.connection.disconnect(Component.literal(
                            "Inventory Size: client maxRows=" + message.maxRows()
                                    + " but server maxRows=" + serverMaxRows
                                    + ". Copy config/invsize/config.json from the server."));
                }
            });
            context.setPacketHandled(true);
        }
    }
}
