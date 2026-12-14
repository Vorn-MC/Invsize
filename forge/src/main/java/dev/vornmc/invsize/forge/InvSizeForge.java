package dev.vornmc.invsize.forge;

import dev.vornmc.invsize.shared.InvSizeCore;
import com.mojang.logging.LogUtils;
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
import dev.vornmc.invsize.forge.command.InvSizeCommand;
import dev.vornmc.invsize.forge.item.ExpansionItem;
import dev.vornmc.invsize.shared.Facts;
import dev.vornmc.invsize.shared.InventoryAccess;
import dev.vornmc.invsize.shared.PlayerSizeAccess;
import dev.vornmc.invsize.shared.RowsChangedHooks;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.village.WandererTradesEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.minecraft.util.RandomSource;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Mod(Ids.MOD_ID)
public final class InvSizeForge {

    public static final Logger LOGGER = LogUtils.getLogger();
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, Ids.MOD_ID);
    public static final RegistryObject<Item> EXPANSION_ITEM =
            ITEMS.register(Ids.ITEM_EXPANSION, () -> new ExpansionItem(new Item.Properties()));

    public static volatile SizeConfig CONFIG = InvSizeCore.defaultConfig();
    public static volatile SizeService SERVICE = InvSizeCore.service(CONFIG, InvSizeCore.emptyRules());

    public InvSizeForge() {
        loadConfig();
        verifyMixinTargets();
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(modBus);
        modBus.addListener(this::commonSetup);

        MinecraftForge.EVENT_BUS.addListener(this::onServerTick);
        MinecraftForge.EVENT_BUS.addListener(this::onJoin);
        MinecraftForge.EVENT_BUS.addListener(this::onLogout);
        MinecraftForge.EVENT_BUS.addListener(this::onRespawn);
        MinecraftForge.EVENT_BUS.addListener(this::onChangedDimension);
        MinecraftForge.EVENT_BUS.addListener(this::onRegisterCommands);
        MinecraftForge.EVENT_BUS.addListener(this::onAddReloadListener);
        MinecraftForge.EVENT_BUS.addListener(this::onWandererTrades);
        ForgeNetwork.register();
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        LOGGER.info("Inventory Size ready (mode={}, maxRows={})", CONFIG.mode(), CONFIG.maxRows());
    }

    /**
     * Dev-only sanity check: production runs remap Minecraft to obfuscated names, so the
     * named classes are absent there and Mixin already reports missing targets itself.
     */
    public static void verifyMixinTargets() {
        if (FMLEnvironment.production) {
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
                Class.forName(target, false, InvSizeForge.class.getClassLoader());
            } catch (ClassNotFoundException e) {
                LOGGER.error("mixin target missing: {}", target, e);
            }
        }
        LOGGER.info("inventory mixin targets verified");
    }

    public static void loadConfig() {
        Path path = InvSizeCore.resolveConfigPath(FMLPaths.CONFIGDIR.get());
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
        SERVICE = InvSizeCore.service(CONFIG, ForgeRules.current);
        InventoryAccess.configure(CONFIG.maxRows(), CONFIG.showLockedSlots(), CONFIG.allowScrollableGui());
    }

    public static void rebuildService() {
        SERVICE = InvSizeCore.service(CONFIG, ForgeRules.current);
    }

    private void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer() == null) {
            return;
        }
        if (event.getServer().getTickCount() % 20 != 0) {
            return;
        }
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            refresh(player, false);
        }
    }

    private void onJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (NetworkHooks.isVanillaConnection(player.connection.connection)) {
                player.connection.disconnect(net.minecraft.network.chat.Component.literal(
                        "Inventory Size: this server changes the player inventory size,"
                                + " so the mod is required on the client too."));
                return;
            }
            refresh(player, true);
        }
    }

    /**
     * Puts the expansion item on every wandering trader so packs get a vanilla purchase path
     * without an economy mod.
     */
    private void onWandererTrades(WandererTradesEvent event) {
        int price = CONFIG.traderPrice();
        if (price <= 0) {
            return;
        }
        int stock = Math.max(1, CONFIG.traderStock());
        event.getGenericTrades().add(new VillagerTrades.ItemListing() {
            @Override
            public MerchantOffer getOffer(Entity entity, RandomSource random) {
                return new MerchantOffer(new ItemStack(Items.EMERALD, price), ItemStack.EMPTY,
                        new ItemStack(EXPANSION_ITEM.get(), 1), stock, 1, 0.05F);
            }
        });
    }

    private void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        InventoryAccess.forget(event.getEntity().getUUID());
    }

    private void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            refresh(player, true);
        }
    }

    private void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            refresh(player, true);
        }
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        InvSizeCommand.register(event.getDispatcher());
    }

    private void onAddReloadListener(AddReloadListenerEvent event) {
        event.addListener(new ForgeRules());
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
        ForgeNetwork.sendRows(player, rows);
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
                if (found != Items.AIR && inventory.contains(new ItemStack(found))) {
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
        if (CONFIG.shrinkPolicy() == ShrinkPolicy.DROP_ONLY) {
            for (int slot = newSlots; slot < size; slot++) {
                dropSlot(player, inventory, slot);
            }
            return;
        }
        ShrinkPlan plan = InvSizeCore.planShrink(occupied, newSlots);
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
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "[Inventory Size] " + rows + " rows is beyond the supported range; sorting and transfer mods may misbehave."));
    }

    public static int currentRows(ServerPlayer player) {
        return InventoryAccess.rows(player);
    }
}
