package dev.vornmc.invsize.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SizeServiceTest {

    private static final String RULES = """
            [{"id": "levels", "rows": 2, "when": {"type": "xp_level", "level": 30}}]
            """;

    @Test
    void fixedModeIgnoresRulesAndGrants() {
        SizeService service = service(Mode.FIXED, 3, 9, 9, 12);
        PlayerSizeState state = new PlayerSizeState().setGrantedRows(2);
        FakeFacts facts = new FakeFacts();
        facts.xpLevel = 100;
        assertEquals(3, service.rowsFor(state, facts));
    }

    @Test
    void dynamicModeCountsRulesOnly() {
        SizeService service = service(Mode.DYNAMIC, 3, 9, 9, 12);
        PlayerSizeState state = new PlayerSizeState().setGrantedRows(2);
        FakeFacts facts = new FakeFacts();
        facts.xpLevel = 30;
        assertEquals(5, service.rowsFor(state, facts));
    }

    @Test
    void growthModeCountsGrantsOnly() {
        SizeService service = service(Mode.GROWTH, 3, 9, 9, 12);
        PlayerSizeState state = new PlayerSizeState().setGrantedRows(2);
        FakeFacts facts = new FakeFacts();
        facts.xpLevel = 30;
        assertEquals(5, service.rowsFor(state, facts));
    }

    @Test
    void combinedModeCountsBoth() {
        SizeService service = service(Mode.COMBINED, 3, 9, 9, 12);
        PlayerSizeState state = new PlayerSizeState().setGrantedRows(2);
        FakeFacts facts = new FakeFacts();
        facts.xpLevel = 30;
        assertEquals(7, service.rowsFor(state, facts));
    }

    @Test
    void rowsNeverExceedMax() {
        SizeService service = service(Mode.COMBINED, 3, 9, 9, 12);
        PlayerSizeState state = new PlayerSizeState().setGrantedRows(50);
        assertEquals(9, service.rowsFor(state, new FakeFacts()));
    }

    @Test
    void rowsNeverGoNegative() {
        SizeService service = service(Mode.COMBINED, 3, 9, 9, 12);
        PlayerSizeState state = new PlayerSizeState().setGrantedRows(-100);
        assertEquals(3, service.rowsFor(state, new FakeFacts()));
    }

    @Test
    void warningThresholds() {
        SizeService service = service(Mode.COMBINED, 3, 20, 9, 12);
        assertEquals(WarningLevel.NONE, service.warningFor(9));
        assertEquals(WarningLevel.WARNING, service.warningFor(10));
        assertEquals(WarningLevel.WARNING, service.warningFor(12));
        assertEquals(WarningLevel.CRITICAL, service.warningFor(13));
    }

    @Test
    void grantsStopAtMaxRows() {
        SizeService service = service(Mode.GROWTH, 3, 9, 9, 12);
        assertTrue(service.canGrant(8));
        assertFalse(service.canGrant(9));
    }

    private static SizeService service(Mode mode, int base, int max, int warn, int loud) {
        SizeConfig config = new SizeConfig(mode, base, max, warn, loud,
                ShrinkPolicy.TRANSFER_THEN_DROP, 1, true, false, 24, 2);
        return new SizeService(config, RuleSet.parse(RULES));
    }
}
