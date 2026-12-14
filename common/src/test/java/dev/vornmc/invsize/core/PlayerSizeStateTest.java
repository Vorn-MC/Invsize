package dev.vornmc.invsize.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerSizeStateTest {

    @Test
    void jsonRoundTripKeepsEverything() {
        PlayerSizeState state = new PlayerSizeState()
                .setGrantedRows(4)
                .addFlag("quest_5")
                .markVisited("minecraft:the_nether")
                .markObtained("minecraft:diamond");

        PlayerSizeState copy = PlayerSizeState.fromJson(state.toJson());
        assertEquals(4, copy.grantedRows());
        assertTrue(copy.hasFlag("quest_5"));
        assertTrue(copy.visited("minecraft:the_nether"));
        assertTrue(copy.obtained("minecraft:diamond"));
    }

    @Test
    void copyIsIndependentOfSource() {
        PlayerSizeState state = new PlayerSizeState()
                .setGrantedRows(2)
                .addFlag("quest_5")
                .markVisited("minecraft:the_nether")
                .markObtained("minecraft:diamond");

        PlayerSizeState copy = state.copy();
        state.addGrantedRows(1);
        state.addFlag("quest_6");
        state.markObtained("minecraft:emerald");

        assertEquals(2, copy.grantedRows());
        assertTrue(copy.hasFlag("quest_5"));
        assertFalse(copy.hasFlag("quest_6"));
        assertTrue(copy.visited("minecraft:the_nether"));
        assertTrue(copy.obtained("minecraft:diamond"));
        assertFalse(copy.obtained("minecraft:emerald"));
    }

    @Test
    void emptyAndCorruptJsonYieldEmptyState() {
        assertEquals(0, PlayerSizeState.fromJson(null).grantedRows());
        assertEquals(0, PlayerSizeState.fromJson("").grantedRows());
        assertEquals(0, PlayerSizeState.fromJson("{not json").grantedRows());
        assertEquals(0, PlayerSizeState.fromJson("[1,2,3]").grantedRows());
    }

    @Test
    void grantedRowsAreSaturating() {
        PlayerSizeState state = new PlayerSizeState();
        state.addGrantedRows(Integer.MAX_VALUE);
        state.addGrantedRows(10);
        assertEquals(Integer.MAX_VALUE, state.grantedRows());
        state.addGrantedRows(-Integer.MAX_VALUE);
        state.addGrantedRows(-10);
        assertEquals(0, state.grantedRows());
    }

    @Test
    void nullValuesAreIgnored() {
        PlayerSizeState state = new PlayerSizeState();
        state.addFlag(null);
        state.markVisited(null);
        state.markObtained(null);
        assertFalse(state.hasFlag(null));
        assertFalse(state.visited(null));
        assertFalse(state.obtained(null));
    }
}
