package dev.invsize.core;

public enum ShrinkPolicy {
    TRANSFER_THEN_DROP, DROP_ONLY, NO_SHRINK;

    public static ShrinkPolicy parse(String raw) {
        if (raw == null) {
            return TRANSFER_THEN_DROP;
        }
        for (ShrinkPolicy policy : values()) {
            if (policy.name().equalsIgnoreCase(raw.trim())) {
                return policy;
            }
        }
        return TRANSFER_THEN_DROP;
    }
}
