package dev.vornmc.invsize.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ConfigPathsTest {

    @TempDir
    Path dir;

    @Test
    void migratesLegacyConfig() throws Exception {
        Path legacy = dir.resolve("inventorysize.json");
        Files.writeString(legacy, "{\"maxRows\":6}");

        Path resolved = ConfigPaths.resolve(dir);

        assertEquals(dir.resolve("invsize/config.json"), resolved);
        assertEquals("{\"maxRows\":6}", Files.readString(resolved));
    }

    @Test
    void keepsCurrentConfig() throws Exception {
        Path current = dir.resolve("invsize/config.json");
        Files.createDirectories(current.getParent());
        Files.writeString(current, "{\"maxRows\":7}");
        Files.writeString(dir.resolve("inventorysize.json"), "{\"maxRows\":6}");

        Path resolved = ConfigPaths.resolve(dir);

        assertEquals(current, resolved);
        assertEquals("{\"maxRows\":7}", Files.readString(resolved));
    }

    @Test
    void returnsCurrentPathWhenNoConfigExists() {
        assertEquals(dir.resolve("invsize/config.json"), ConfigPaths.resolve(dir));
    }
}
