package dev.vornmc.invsize.core

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale

object SizeConfigJson {

    @JvmStatic
    fun read(path: Path?): SizeConfig {
        if (path == null || !Files.isRegularFile(path)) return SizeConfig.defaults()
        return try {
            parse(Files.readString(path, StandardCharsets.UTF_8))
        } catch (_: IOException) {
            SizeConfig.defaults()
        } catch (_: RuntimeException) {
            SizeConfig.defaults()
        }
    }

    @JvmStatic
    fun parse(text: String?): SizeConfig {
        val defaults = SizeConfig.defaults()
        val root = JsonParser.parseString(stripComments(text)).asJsonObject
        return SizeConfig(
            Mode.parse(string(root, "mode", defaults.mode.name)),
            integer(root, "baseRows", defaults.baseRows),
            integer(root, "maxRows", defaults.maxRows),
            integer(root, "warnRows", defaults.warnRows),
            integer(root, "loudWarnRows", defaults.loudWarnRows),
            ShrinkPolicy.parse(string(root, "shrinkPolicy", defaults.shrinkPolicy.name)),
            integer(root, "expansionItemRows", defaults.expansionItemRows),
            bool(root, "allowScrollableGui", defaults.allowScrollableGui),
            bool(root, "showLockedSlots", defaults.showLockedSlots),
            integer(root, "traderPrice", defaults.traderPrice),
            integer(root, "traderStock", defaults.traderStock)
        )
    }

    @JvmStatic
    @Throws(IOException::class)
    fun write(path: Path, config: SizeConfig) {
        val lines = mutableListOf<String>()
        lines.add("{")
        lines.add("  // fixed: baseRows only. dynamic: datapack rules. growth: items/commands/API. combined: both.")
        lines.add("  \"mode\": \"" + config.mode.name.lowercase(Locale.ROOT) + "\",")
        lines.add("  // Rows every player starts with; 3 is the vanilla inventory.")
        lines.add("  \"baseRows\": " + config.baseRows + ",")
        lines.add("  // Hard allocation cap. Changing this needs a restart, everything else reloads.")
        lines.add("  \"maxRows\": " + config.maxRows + ",")
        lines.add("  // Log a warning above this many rows.")
        lines.add("  \"warnRows\": " + config.warnRows + ",")
        lines.add("  // Log an error and tell the player above this many rows.")
        lines.add("  \"loudWarnRows\": " + config.loudWarnRows + ",")
        lines.add("  // transfer_then_drop: move items up, then drop the rest. drop_only: drop the extra rows.")
        lines.add("  // no_shrink: never take rows back.")
        lines.add("  \"shrinkPolicy\": \"" + config.shrinkPolicy.name.lowercase(Locale.ROOT) + "\",")
        lines.add("  // Rows unlocked by one inventory_expansion item.")
        lines.add("  \"expansionItemRows\": " + config.expansionItemRows + ",")
        lines.add("  // Let the GUI scroll when a panel is taller than the window.")
        lines.add("  \"allowScrollableGui\": " + config.allowScrollableGui + ",")
        lines.add("  // Draw the rows the player has not unlocked yet.")
        lines.add("  \"showLockedSlots\": " + config.showLockedSlots + ",")
        lines.add("  // Emeralds a wandering trader asks for one inventory_expansion; 0 disables the trade.")
        lines.add("  \"traderPrice\": " + config.traderPrice + ",")
        lines.add("  // How many the wandering trader stocks per visit.")
        lines.add("  \"traderStock\": " + config.traderStock)
        lines.add("}")
        path.parent?.let { Files.createDirectories(it) }
        Files.writeString(
            path,
            lines.joinToString(System.lineSeparator()) + System.lineSeparator(),
            StandardCharsets.UTF_8
        )
    }

    /** Removes line and block comments, leaving string literals alone. */
    @JvmStatic
    fun stripComments(text: String?): String {
        if (text == null) return ""
        val out = StringBuilder(text.length)
        var inString = false
        var inLine = false
        var inBlock = false
        var i = 0
        while (i < text.length) {
            val current = text[i]
            val next = if (i + 1 < text.length) text[i + 1] else '\u0000'
            if (inLine) {
                if (current == '\n') {
                    inLine = false
                    out.append(current)
                }
                i++
                continue
            }
            if (inBlock) {
                if (current == '*' && next == '/') {
                    inBlock = false
                    i += 2
                } else {
                    i++
                }
                continue
            }
            if (inString) {
                out.append(current)
                if (current == '\\' && next != '\u0000') {
                    out.append(next)
                    i += 2
                } else {
                    if (current == '"') inString = false
                    i++
                }
                continue
            }
            when {
                current == '"' -> {
                    inString = true
                    out.append(current)
                    i++
                }
                current == '/' && next == '/' -> {
                    inLine = true
                    i += 2
                }
                current == '/' && next == '*' -> {
                    inBlock = true
                    i += 2
                }
                else -> {
                    out.append(current)
                    i++
                }
            }
        }
        return out.toString()
    }

    private fun string(root: JsonObject, key: String, fallback: String): String =
        if (root.has(key) && !root.get(key).isJsonNull) root.get(key).asString else fallback

    private fun integer(root: JsonObject, key: String, fallback: Int): Int =
        if (root.has(key) && !root.get(key).isJsonNull) root.get(key).asInt else fallback

    private fun bool(root: JsonObject, key: String, fallback: Boolean): Boolean =
        if (root.has(key) && !root.get(key).isJsonNull) root.get(key).asBoolean else fallback
}
