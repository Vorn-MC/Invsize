package dev.vornmc.invsize.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SizeConfigTest {

    @Test
    void defaultsAreValid() {
        SizeConfig config = SizeConfig.defaults();
        assertEquals(3, config.baseRows());
        assertEquals(6, config.maxRows());
        assertEquals(63, config.maxSlots());
        assertEquals(SizeConfig.defaults(), config.validated());
    }

    @Test
    void baseRowsCannotExceedMaxRows() {
        SizeConfig config = new SizeConfig(Mode.FIXED, 10, 9, 9, 12,
                ShrinkPolicy.TRANSFER_THEN_DROP, 1, true, false, 24, 2);
        assertThrows(IllegalArgumentException.class, config::validated);
    }

    @Test
    void warnThresholdsMustBeOrdered() {
        SizeConfig config = new SizeConfig(Mode.FIXED, 3, 9, 12, 9,
                ShrinkPolicy.TRANSFER_THEN_DROP, 1, true, false, 24, 2);
        assertThrows(IllegalArgumentException.class, config::validated);
    }

    @Test
    void modeDecidesWhichSourcesApply() {
        assertFalse(config(Mode.FIXED).allowsRules());
        assertFalse(config(Mode.FIXED).allowsGrants());
        assertTrue(config(Mode.DYNAMIC).allowsRules());
        assertFalse(config(Mode.DYNAMIC).allowsGrants());
        assertTrue(config(Mode.GROWTH).allowsGrants());
        assertFalse(config(Mode.GROWTH).allowsRules());
        assertTrue(config(Mode.COMBINED).allowsRules());
        assertTrue(config(Mode.COMBINED).allowsGrants());
    }

    @Test
    void modeParsingIsCaseInsensitiveAndFallsBack() {
        assertEquals(Mode.GROWTH, Mode.parse(" growth "));
        assertEquals(Mode.COMBINED, Mode.parse("nonsense"));
        assertEquals(Mode.COMBINED, Mode.parse(null));
    }

    private static SizeConfig config(Mode mode) {
        return new SizeConfig(mode, 3, 9, 9, 12, ShrinkPolicy.TRANSFER_THEN_DROP, 1, true, false, 24, 2);
    }
}
