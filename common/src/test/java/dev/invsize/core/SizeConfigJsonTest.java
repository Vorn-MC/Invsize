package dev.invsize.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SizeConfigJsonTest {

    @Test
    void missingFileYieldsDefaults(@TempDir Path dir) {
        assertEquals(SizeConfig.defaults(), SizeConfigJson.read(dir.resolve("absent.json")));
    }

    @Test
    void partialFileKeepsDefaultsForMissingKeys() {
        SizeConfig config = SizeConfigJson.parse("{\"baseRows\": 5, \"mode\": \"fixed\"}");
        assertEquals(5, config.baseRows());
        assertEquals(Mode.FIXED, config.mode());
        assertEquals(SizeConfig.defaults().maxRows(), config.maxRows());
        assertEquals(SizeConfig.defaults().shrinkPolicy(), config.shrinkPolicy());
    }

    @Test
    void unknownKeysAreIgnored() {
        SizeConfig config = SizeConfigJson.parse("{\"baseRows\": 4, \"unknown\": true}");
        assertEquals(4, config.baseRows());
    }

    @Test
    void roundTrip(@TempDir Path dir) {
        Path file = dir.resolve("inventorysize.json");
        SizeConfig original = new SizeConfig(Mode.DYNAMIC, 2, 7, 8, 10,
                ShrinkPolicy.DROP_ONLY, 2, false, true);
        try {
            SizeConfigJson.write(file, original);
        } catch (Exception e) {
            throw new AssertionError(e);
        }
        assertEquals(original, SizeConfigJson.read(file));
    }

    @Test
    void invalidValuesAreRejectedOnValidation() {
        SizeConfig config = SizeConfigJson.parse("{\"maxRows\": 0}");
        assertThrows(IllegalArgumentException.class, config::validated);
    }
}
