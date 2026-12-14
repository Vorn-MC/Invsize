package dev.vornmc.invsize.core

import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path

object ConfigPaths {

    const val LEGACY_FILE = "inventorysize.json"
    const val CURRENT_FILE = "invsize/config.json"

    /**
     * Returns the current config path, copying the legacy file into it once.
     * If the copy fails, the legacy path is returned so existing settings stay readable.
     */
    @JvmStatic
    fun resolve(configDir: Path): Path {
        val legacy = configDir.resolve(LEGACY_FILE)
        val current = configDir.resolve(CURRENT_FILE)
        if (!Files.isRegularFile(current) && Files.isRegularFile(legacy)) {
            try {
                Files.createDirectories(current.parent)
                Files.copy(legacy, current)
            } catch (_: IOException) {
                return legacy
            }
        }
        return current
    }
}
