package dev.invsize.core;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads and writes {@code config/inventorysize.json}. The file is written with comments so pack
 * authors can edit it without the mod's documentation; comments are stripped again on read.
 */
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
        JsonObject root = JsonParser.parseString(stripComments(text)).getAsJsonObject();
        return new SizeConfig(
                Mode.parse(string(root, "mode", defaults.mode().name())),
                integer(root, "baseRows", defaults.baseRows()),
                integer(root, "maxRows", defaults.maxRows()),
                integer(root, "warnRows", defaults.warnRows()),
                integer(root, "loudWarnRows", defaults.loudWarnRows()),
                ShrinkPolicy.parse(string(root, "shrinkPolicy", defaults.shrinkPolicy().name())),
                integer(root, "expansionItemRows", defaults.expansionItemRows()),
                bool(root, "allowScrollableGui", defaults.allowScrollableGui()),
                bool(root, "showLockedSlots", defaults.showLockedSlots()),
                integer(root, "traderPrice", defaults.traderPrice()),
                integer(root, "traderStock", defaults.traderStock()));
    }

    public static void write(Path path, SizeConfig config) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add("{");
        lines.add("  // fixed: baseRows only. dynamic: datapack rules. growth: items/commands/API. combined: both.");
        lines.add("  \"mode\": \"" + config.mode().name().toLowerCase() + "\",");
        lines.add("  // Rows every player starts with; 3 is the vanilla inventory.");
        lines.add("  \"baseRows\": " + config.baseRows() + ",");
        lines.add("  // Hard allocation cap. Changing this needs a restart, everything else reloads.");
        lines.add("  \"maxRows\": " + config.maxRows() + ",");
        lines.add("  // Log a warning above this many rows.");
        lines.add("  \"warnRows\": " + config.warnRows() + ",");
        lines.add("  // Log an error and tell the player above this many rows.");
        lines.add("  \"loudWarnRows\": " + config.loudWarnRows() + ",");
        lines.add("  // transfer_then_drop: move items up, then drop the rest. drop_only: drop the extra rows.");
        lines.add("  // no_shrink: never take rows back.");
        lines.add("  \"shrinkPolicy\": \"" + config.shrinkPolicy().name().toLowerCase() + "\",");
        lines.add("  // Rows unlocked by one inventory_expansion item.");
        lines.add("  \"expansionItemRows\": " + config.expansionItemRows() + ",");
        lines.add("  // Let the GUI scroll when a panel is taller than the window.");
        lines.add("  \"allowScrollableGui\": " + config.allowScrollableGui() + ",");
        lines.add("  // Draw the rows the player has not unlocked yet.");
        lines.add("  \"showLockedSlots\": " + config.showLockedSlots() + ",");
        lines.add("  // Emeralds a wandering trader asks for one inventory_expansion; 0 disables the trade.");
        lines.add("  \"traderPrice\": " + config.traderPrice() + ",");
        lines.add("  // How many the wandering trader stocks per visit.");
        lines.add("  \"traderStock\": " + config.traderStock());
        lines.add("}");
        if (path.getParent() != null) {
            Files.createDirectories(path.getParent());
        }
        Files.writeString(path, String.join(System.lineSeparator(), lines) + System.lineSeparator(),
                StandardCharsets.UTF_8);
    }

    /** Removes line and block comments, leaving string literals alone. */
    static String stripComments(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder out = new StringBuilder(text.length());
        boolean inString = false;
        boolean inLine = false;
        boolean inBlock = false;
        for (int i = 0; i < text.length(); i++) {
            char current = text.charAt(i);
            char next = i + 1 < text.length() ? text.charAt(i + 1) : '\0';
            if (inLine) {
                if (current == '\n') {
                    inLine = false;
                    out.append(current);
                }
                continue;
            }
            if (inBlock) {
                if (current == '*' && next == '/') {
                    inBlock = false;
                    i++;
                }
                continue;
            }
            if (inString) {
                out.append(current);
                if (current == '\\' && next != '\0') {
                    out.append(next);
                    i++;
                } else if (current == '"') {
                    inString = false;
                }
                continue;
            }
            if (current == '"') {
                inString = true;
                out.append(current);
            } else if (current == '/' && next == '/') {
                inLine = true;
                i++;
            } else if (current == '/' && next == '*') {
                inBlock = true;
                i++;
            } else {
                out.append(current);
            }
        }
        return out.toString();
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
