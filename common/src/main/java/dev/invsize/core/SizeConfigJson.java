package dev.invsize.core;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class SizeConfigJson {

    private SizeConfigJson() {
    }

    public static SizeConfig read(Path path) {
        if (path == null || !Files.isRegularFile(path)) {
            return SizeConfig.defaults();
        }
        try {
            return parse(Files.readString(path, StandardCharsets.UTF_8));
        } catch (IOException | RuntimeException e) {
            return SizeConfig.defaults();
        }
    }

    public static SizeConfig parse(String text) {
        SizeConfig defaults = SizeConfig.defaults();
        JsonObject root = JsonParser.parseString(text).getAsJsonObject();
        return new SizeConfig(
                Mode.parse(string(root, "mode", defaults.mode().name())),
                integer(root, "baseRows", defaults.baseRows()),
                integer(root, "maxRows", defaults.maxRows()),
                integer(root, "warnRows", defaults.warnRows()),
                integer(root, "loudWarnRows", defaults.loudWarnRows()),
                ShrinkPolicy.parse(string(root, "shrinkPolicy", defaults.shrinkPolicy().name())),
                integer(root, "expansionItemRows", defaults.expansionItemRows()),
                bool(root, "allowScrollableGui", defaults.allowScrollableGui()),
                bool(root, "showLockedSlots", defaults.showLockedSlots()));
    }

    public static void write(Path path, SizeConfig config) throws IOException {
        JsonObject root = new JsonObject();
        root.addProperty("mode", config.mode().name().toLowerCase());
        root.addProperty("baseRows", config.baseRows());
        root.addProperty("maxRows", config.maxRows());
        root.addProperty("warnRows", config.warnRows());
        root.addProperty("loudWarnRows", config.loudWarnRows());
        root.addProperty("shrinkPolicy", config.shrinkPolicy().name().toLowerCase());
        root.addProperty("expansionItemRows", config.expansionItemRows());
        root.addProperty("allowScrollableGui", config.allowScrollableGui());
        root.addProperty("showLockedSlots", config.showLockedSlots());
        if (path.getParent() != null) {
            Files.createDirectories(path.getParent());
        }
        Files.writeString(path, root.toString() + System.lineSeparator(), StandardCharsets.UTF_8);
    }

    private static String string(JsonObject root, String key, String fallback) {
        return root.has(key) && !root.get(key).isJsonNull() ? root.get(key).getAsString() : fallback;
    }

    private static int integer(JsonObject root, String key, int fallback) {
        return root.has(key) && !root.get(key).isJsonNull() ? root.get(key).getAsInt() : fallback;
    }

    private static boolean bool(JsonObject root, String key, boolean fallback) {
        return root.has(key) && !root.get(key).isJsonNull() ? root.get(key).getAsBoolean() : fallback;
    }
}
