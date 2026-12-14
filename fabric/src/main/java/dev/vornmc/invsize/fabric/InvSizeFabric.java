package dev.vornmc.invsize.fabric;

import dev.vornmc.invsize.shared.InvSizeCore;
import dev.vornmc.invsize.core.Ids;
import dev.vornmc.invsize.core.Mode;
import dev.vornmc.invsize.core.PlayerSizeState;
import dev.vornmc.invsize.core.PredicateSpec;
import dev.vornmc.invsize.core.RuleSet;
import dev.vornmc.invsize.core.SizeConfig;
import dev.vornmc.invsize.core.SizeRule;
import dev.vornmc.invsize.core.SizeService;
import dev.vornmc.invsize.core.ShrinkPlan;
import dev.vornmc.invsize.core.ShrinkPolicy;
import dev.vornmc.invsize.core.WarningLevel;
import dev.vornmc.invsize.shared.Facts;
import dev.vornmc.invsize.shared.InventoryAccess;
import dev.vornmc.invsize.shared.PlayerSizeAccess;
import dev.vornmc.invsize.shared.RowsChangedHooks;
import dev.vornmc.invsize.fabric.command.InvSizeCommand;
import dev.vornmc.invsize.fabric.item.ExpansionItem;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class InvSizeFabric implements ModInitializer {

    public static final Logger LOGGER = LoggerFactory.getLogger(Ids.MOD_ID);
    public static final ResourceLocation ROWS_ID = new ResourceLocation(Ids.MOD_ID, "rows");
    public static final ResourceLocation HELLO_ID = new ResourceLocation(Ids.MOD_ID, "hello");

    public static volatile SizeConfig CONFIG = InvSizeCore.defaultConfig();
    public static volatile SizeService SERVICE = InvSizeCore.service(CONFIG, InvSizeCore.emptyRules());
    public static ExpansionItem EXPANSION_ITEM;

    @Override
    public void onInitialize() {
        loadConfig();
        verifyMixinTargets();
        Rules rules = new Rules();
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(rules);
        registerItem();
        registerNetwork();
        registerEvents();
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> InvSizeCommand.register(dispatcher));
    }

    /**
     * Dev-only sanity check: production runs use intermediary class names, so the named
     * classes are absent there and Mixin already reports missing targets itself.
     */
    public static void verifyMixinTargets() {
        if (!FabricLoader.getInstance().isDevelopmentEnvironment()) {
            return;
        }
        String[] targets = {
                "net.minecraft.world.entity.player.Inventory",
                "net.minecraft.world.entity.player.Player",
                "net.minecraft.world.inventory.Slot",
                "net.minecraft.world.inventory.InventoryMenu"
        };
        for (String target : targets) {
            try {
                Class.forName(target, false, InvSizeFabric.class.getClassLoader());
            } catch (ClassNotFoundException e) {
                LOGGER.error("mixin target missing: {}", target, e);
            }
        }
        LOGGER.info("inventory mixin targets verified");
    }

    public static void loadConfig() {
        Path path = InvSizeCore.resolveConfigPath(FabricLoader.getInstance().getConfigDir());
        SizeConfig config = InvSizeCore.readConfig(path);
        try {
            if (!Files.isRegularFile(path)) {
                InvSizeCore.writeConfig(path, config);
            }
        } catch (IOException e) {
            LOGGER.warn("could not write default config", e);
        }
        applyConfig(config);
    }

    public static void applyConfig(SizeConfig config) {
        try {
            CONFIG = config.validated();
        } catch (IllegalArgumentException e) {
            LOGGER.error("invalid invsize/config.json, falling back to defaults", e);
            CONFIG = InvSizeCore.defaultConfig();
        }
        SERVICE = InvSizeCore.service(CONFIG, Rules.current);
        InventoryAccess.configure(CONFIG.maxRows(), CONFIG.showLockedSlots(), CONFIG.allowScrollableGui());
    }

    public static void rebuildService() {
        SERVICE = InvSizeCore.service(CONFIG, Rules.current);
    }

    private void registerItem() {
        EXPANSION_ITEM = new ExpansionItem(new Item.Properties());
        Registry.register(BuiltInRegistries.ITEM, new ResourceLocation(Ids.MOD_ID, Ids.ITEM_EXPANSION), EXPANSION_ITEM);
    }

    private void registerNetwork() {
        ServerPlayNetworking.registerGlobalReceiver(HELLO_ID, (server, player, handler, buf, sender) -> {
            int clientMaxRows = buf.readInt();
            if (clientMaxRows != CONFIG.maxRows()) {
                server.execute(() -> player.connection.disconnect(Component.literal(
                        "Inventory Size: client maxRows=" + clientMaxRows
                                + " but server maxRows=" + CONFIG.maxRows()
                                + ". Copy config/invsize/config.json from the server.")));
            }
        });
    }

    private void registerEvents() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (!ServerPlayNetworking.canSend(handler.player, ROWS_ID)) {
                handler.player.connection.disconnect(Component.literal(
                        "Inventory Size: this server changes the player inventory size,"
                                + " so the mod is required on the client too."));
                return;
            }
            refresh(handler.player, true);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> InventoryAccess.forget(handler.player.getUUID()));
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof ServerPlayer player) {
                refresh(player, false);
            } else if (entity instanceof WanderingTrader trader) {
                stockTrader(trader);
            }
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> refresh(newPlayer, true));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 20 != 0) {
                return;
            }
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                refresh(player, false);
            }
        });
    }

    /**
     * Adds the expansion item to a wandering trader's offers once per entity, so a pack gets a
     * vanilla purchase path without wiring an economy mod.
     */
    private static void stockTrader(WanderingTrader trader) {
        int price = CONFIG.traderPrice();
        if (price <= 0 || EXPANSION_ITEM == null) {
            return;
        }
        if (trader.getTags().contains("invsize_stocked")) {
            return;
        }
        trader.addTag("invsize_stocked");
        trader.getOffers().add(new MerchantOffer(
                new ItemStack(Items.EMERALD, price),
                ItemStack.EMPTY,
                new ItemStack(EXPANSION_ITEM, 1),
                Math.max(1, CONFIG.traderStock()),
                1,
                0.05F));
    }

    public static void refresh(ServerPlayer player, boolean force) {
        PlayerSizeState state = ((PlayerSizeAccess) player).invsize$state();
        state.markVisited(player.level().dimension().location().toString());
        markObtainedItems(player, state);

        int rows = InvSizeCore.rows(SERVICE, state, new Facts(player, state));
        int previous = InventoryAccess.rows(player);
        if (!force && rows == previous) {
            return;
        }
        if (!RowsChangedHooks.fire(player, previous, rows)) {
            return;
        }
        if (rows < previous) {
            applyShrink(player, rows);
        }
        InventoryAccess.setServerRows(player.getUUID(), rows);
        sendRows(player, rows);
        report(player, rows);
    }

    private static void markObtainedItems(ServerPlayer player, PlayerSizeState state) {
        if (InvSizeCore.config(SERVICE).mode() == Mode.FIXED || InvSizeCore.config(SERVICE).mode() == Mode.GROWTH) {
            return;
        }
        Inventory inventory = player.getInventory();
        for (SizeRule rule : InvSizeCore.rules(SERVICE).rules()) {
            if (rule.when() instanceof PredicateSpec.ItemObtained item) {
                ResourceLocation location = ResourceLocation.tryParse(item.item());
                if (location == null) {
                    continue;
                }
                Item found = BuiltInRegistries.ITEM.get(location);
                if (found != net.minecraft.world.item.Items.AIR && inventory.contains(new ItemStack(found))) {
                    state.markObtained(item.item());
                }
            }
        }
    }

    private static void applyShrink(ServerPlayer player, int rows) {
        if (CONFIG.shrinkPolicy() == ShrinkPolicy.NO_SHRINK) {
            return;
        }
        Inventory inventory = player.getInventory();
        int size = inventory.items.size();
        int newSlots = rows * 9 + 9;
        if (newSlots >= size) {
            return;
        }
        boolean[] occupied = new boolean[size];
        for (int slot = 0; slot < size; slot++) {
            occupied[slot] = !inventory.items.get(slot).isEmpty();
        }
        ShrinkPlan plan = InvSizeCore.planShrink(occupied, newSlots);
        if (CONFIG.shrinkPolicy() == ShrinkPolicy.DROP_ONLY) {
            for (int slot = newSlots; slot < size; slot++) {
                dropSlot(player, inventory, slot);
            }
            return;
        }
        for (ShrinkPlan.Move move : plan.moves()) {
            inventory.items.set(move.to(), inventory.items.get(move.from()));
            inventory.items.set(move.from(), ItemStack.EMPTY);
        }
        for (int slot : plan.drops()) {
            dropSlot(player, inventory, slot);
        }
        inventory.setChanged();
    }

    private static void dropSlot(ServerPlayer player, Inventory inventory, int slot) {
        ItemStack stack = inventory.items.get(slot);
        if (!stack.isEmpty()) {
            inventory.items.set(slot, ItemStack.EMPTY);
            player.drop(stack, false);
        }
    }

    public static void sendRows(ServerPlayer player, int rows) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeVarInt(rows);
        ServerPlayNetworking.send(player, ROWS_ID, buf);
    }

    private static void report(ServerPlayer player, int rows) {
        WarningLevel level = InvSizeCore.warning(SERVICE, rows);
        if (level == WarningLevel.NONE) {
            return;
        }
        String message = "inventory rows for " + player.getGameProfile().getName() + " is " + rows
                + " (warnRows=" + CONFIG.warnRows() + ", loudWarnRows=" + CONFIG.loudWarnRows() + ")";
        if (level == WarningLevel.WARNING) {
            LOGGER.warn(message);
            return;
        }
        LOGGER.error(message + " -- unsupported size, mods that count slots may misbehave");
        player.sendSystemMessage(Component.literal("[Inventory Size] " + rows
                + " rows is beyond the supported range; sorting and transfer mods may misbehave."));
    }

    public static int currentRows(ServerPlayer player) {
        return InventoryAccess.rows(player);
    }
}
