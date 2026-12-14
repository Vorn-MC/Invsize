package dev.vornmc.invsize.forge;

import dev.vornmc.invsize.shared.InvSizeCore;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import dev.vornmc.invsize.core.RuleSet;
import dev.vornmc.invsize.core.SizeRule;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class ForgeRules extends SimpleJsonResourceReloadListener {

    public static volatile RuleSet current = InvSizeCore.emptyRules();

    public ForgeRules() {
        super(new Gson(), "inventory_size_rules");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> objects, ResourceManager manager, ProfilerFiller profiler) {
        List<SizeRule> parsed = new ArrayList<>();
        for (Map.Entry<ResourceLocation, JsonElement> entry : objects.entrySet()) {
            try {
                parsed.addAll(InvSizeCore.parseRules(entry.getValue().toString()).rules());
            } catch (RuntimeException e) {
                InvSizeForge.LOGGER.warn("could not read rules from {}", entry.getKey(), e);
            }
        }
        current = new RuleSet(parsed);
        InvSizeForge.rebuildService();
        InvSizeForge.LOGGER.info("loaded {} inventory size rules", parsed.size());
    }
}
