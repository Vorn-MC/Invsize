package dev.vornmc.invsize.core

enum class Mode {
    FIXED, DYNAMIC, GROWTH, COMBINED;

    companion object {
        @JvmStatic
        fun parse(raw: String?): Mode {
            if (raw == null) return COMBINED
            return values().firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: COMBINED
        }
    }
}
