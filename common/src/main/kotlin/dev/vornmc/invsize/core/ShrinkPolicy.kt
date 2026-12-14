package dev.vornmc.invsize.core

enum class ShrinkPolicy {
    TRANSFER_THEN_DROP, DROP_ONLY, NO_SHRINK;

    companion object {
        @JvmStatic
        fun parse(raw: String?): ShrinkPolicy {
            if (raw == null) return TRANSFER_THEN_DROP
            return values().firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }
                ?: TRANSFER_THEN_DROP
        }
    }
}
