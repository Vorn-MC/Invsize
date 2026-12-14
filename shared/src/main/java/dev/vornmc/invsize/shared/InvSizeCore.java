package dev.vornmc.invsize.shared;

import dev.vornmc.invsize.core.ConfigPaths;
import dev.vornmc.invsize.core.PlayerFacts;
import dev.vornmc.invsize.core.PlayerSizeState;
import dev.vornmc.invsize.core.RuleSet;
import dev.vornmc.invsize.core.ShrinkPlan;
import dev.vornmc.invsize.core.ShrinkPlanner;
import dev.vornmc.invsize.core.SizeConfig;
import dev.vornmc.invsize.core.SizeConfigJson;
import dev.vornmc.invsize.core.SizeService;
import dev.vornmc.invsize.core.WarningLevel;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Java-facing entry point for the Kotlin core. Mixins and loader code call this facade instead of
 * depending on Kotlin-generated method names or companion objects directly.
 */
public final class InvSizeCore {

    private InvSizeCore() {
    }

    public static SizeConfig defaultConfig() {
        return SizeConfig.defaults();
    }

    public static Path resolveConfigPath(Path configDir) {
        return ConfigPaths.resolve(configDir);
    }

    public static SizeService service(SizeConfig config, RuleSet rules) {
        return new SizeService(config, rules);
    }

    public static RuleSet emptyRules() {
        return RuleSet.empty();
    }

    public static RuleSet parseRules(String json) {
        return RuleSet.parse(json);
    }

    public static SizeConfig config(SizeService service) {
        return service.config();
    }

    public static RuleSet rules(SizeService service) {
        return service.rules();
    }

    public static int rows(SizeService service, PlayerSizeState state, PlayerFacts facts) {
        return service.rowsFor(state, facts);
    }

    public static WarningLevel warning(SizeService service, int rows) {
        return service.warningFor(rows);
    }

    public static boolean canGrant(SizeService service, int rows) {
        return service.canGrant(rows);
    }

    public static ShrinkPlan planShrink(boolean[] occupied, int newSlots) {
        return ShrinkPlanner.plan(occupied, newSlots);
    }

    public static SizeConfig readConfig(Path path) {
        return SizeConfigJson.read(path);
    }

    public static void writeConfig(Path path, SizeConfig config) throws IOException {
        SizeConfigJson.write(path, config);
    }
}
