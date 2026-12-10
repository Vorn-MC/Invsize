package dev.invsize.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.LinkedHashSet;
import java.util.Set;

public final class PlayerSizeState {

    private int grantedRows;
    private final Set<String> flags = new LinkedHashSet<>();
    private final Set<String> visitedDimensions = new LinkedHashSet<>();
    private final Set<String> obtainedItems = new LinkedHashSet<>();

    public PlayerSizeState copy() {
        PlayerSizeState copy = new PlayerSizeState();
        copy.grantedRows = grantedRows;
        copy.flags.addAll(flags);
        copy.visitedDimensions.addAll(visitedDimensions);
        copy.obtainedItems.addAll(obtainedItems);
        return copy;
    }

    public int grantedRows() {
        return grantedRows;
    }

    public PlayerSizeState setGrantedRows(int rows) {
        grantedRows = Math.max(0, rows);
        return this;
    }

    public int addGrantedRows(int delta) {
        long next = (long) grantedRows + delta;
        grantedRows = (int) Math.max(0L, Math.min(Integer.MAX_VALUE, next));
        return grantedRows;
    }

    public PlayerSizeState addFlag(String flag) {
        if (flag != null && !flag.isBlank()) {
            flags.add(flag);
        }
        return this;
    }

    public PlayerSizeState removeFlag(String flag) {
        if (flag != null) {
            flags.remove(flag);
        }
        return this;
    }

    public boolean hasFlag(String flag) {
        return flag != null && flags.contains(flag);
    }

    public PlayerSizeState markVisited(String dimension) {
        if (dimension != null) {
            visitedDimensions.add(dimension);
        }
        return this;
    }

    public boolean visited(String dimension) {
        return dimension != null && visitedDimensions.contains(dimension);
    }

    public PlayerSizeState markObtained(String item) {
        if (item != null) {
            obtainedItems.add(item);
        }
        return this;
    }

    public boolean obtained(String item) {
        return item != null && obtainedItems.contains(item);
    }

    public Set<String> flags() {
        return Set.copyOf(flags);
    }

    public Set<String> visitedDimensions() {
        return Set.copyOf(visitedDimensions);
    }

    public Set<String> obtainedItems() {
        return Set.copyOf(obtainedItems);
    }

    public String toJson() {
        JsonObject root = new JsonObject();
        root.addProperty("grantedRows", grantedRows);
        root.add("flags", toArray(flags));
        root.add("visitedDimensions", toArray(visitedDimensions));
        root.add("obtainedItems", toArray(obtainedItems));
        return root.toString();
    }

    public static PlayerSizeState fromJson(String json) {
        PlayerSizeState state = new PlayerSizeState();
        if (json == null || json.isBlank()) {
            return state;
        }
        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            if (root.has("grantedRows")) {
                state.setGrantedRows(root.get("grantedRows").getAsInt());
            }
            readInto(root, "flags", state.flags);
            readInto(root, "visitedDimensions", state.visitedDimensions);
            readInto(root, "obtainedItems", state.obtainedItems);
        } catch (RuntimeException ignored) {
            return new PlayerSizeState();
        }
        return state;
    }

    private static JsonArray toArray(Set<String> values) {
        JsonArray array = new JsonArray();
        for (String value : values) {
            array.add(value);
        }
        return array;
    }

    private static void readInto(JsonObject root, String key, Set<String> target) {
        if (!root.has(key) || !root.get(key).isJsonArray()) {
            return;
        }
        for (JsonElement element : root.getAsJsonArray(key)) {
            if (!element.isJsonNull()) {
                target.add(element.getAsString());
            }
        }
    }
}
