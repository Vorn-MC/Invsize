package dev.vornmc.invsize.fabric;

import dev.vornmc.invsize.shared.InvSizeCore;
import dev.vornmc.invsize.core.RuleSet;
import dev.vornmc.invsize.core.SizeRule;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class Rules implements SimpleSynchronousResourceReloadListener {

    public static volatile RuleSet current = InvSizeCore.emptyRules();

    @Override
    public ResourceLocation getFabricId() {
        return new ResourceLocation("invsize", "inventory_size_rules");
    }

    @Override
    public void onResourceManagerReload(ResourceManager manager) {
        List<SizeRule> parsed = new ArrayList<>();
        Map<ResourceLocation, Resource> found =
                manager.listResources("inventory_size_rules", path -> path.getPath().endsWith(".json"));
        for (Map.Entry<ResourceLocation, Resource> entry : found.entrySet()) {
            try (InputStream stream = entry.getValue().open()) {
                String text = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
                parsed.addAll(InvSizeCore.parseRules(text).rules());
            } catch (Exception e) {
                InvSizeFabric.LOGGER.warn("could not read rules from {}", entry.getKey(), e);
            }
        }
        current = new RuleSet(parsed);
        InvSizeFabric.rebuildService();
        InvSizeFabric.LOGGER.info("loaded {} inventory size rules", parsed.size());
    }
}
