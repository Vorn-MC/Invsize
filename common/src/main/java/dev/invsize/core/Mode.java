package dev.invsize.core;

public enum Mode {
    FIXED, DYNAMIC, GROWTH, COMBINED;

    public static Mode parse(String raw) {
        if (raw == null) {
            return COMBINED;
        }
        for (Mode mode : values()) {
            if (mode.name().equalsIgnoreCase(raw.trim())) {
                return mode;
            }
        }
        return COMBINED;
    }
}
