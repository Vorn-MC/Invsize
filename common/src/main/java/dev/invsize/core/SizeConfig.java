package dev.invsize.core;

public record SizeConfig(
        Mode mode,
        int baseRows,
        int maxRows,
        int warnRows,
        int loudWarnRows,
        ShrinkPolicy shrinkPolicy,
        int expansionItemRows,
        boolean allowScrollableGui,
        boolean showLockedSlots,
        int traderPrice,
        int traderStock) {

    public static SizeConfig defaults() {
        return new SizeConfig(Mode.COMBINED, 3, 6, 6, 9,
                ShrinkPolicy.TRANSFER_THEN_DROP, 1, true, true, 24, 2);
    }

    public boolean allowsRules() {
        return mode == Mode.DYNAMIC || mode == Mode.COMBINED;
    }

    public boolean allowsGrants() {
        return mode == Mode.GROWTH || mode == Mode.COMBINED;
    }

    public int maxSlots() {
        return maxRows * 9 + 9;
    }

    public SizeConfig validated() {
        if (maxRows < 1) {
            throw new IllegalArgumentException("maxRows must be >= 1, got " + maxRows);
        }
        if (baseRows < 0) {
            throw new IllegalArgumentException("baseRows must be >= 0, got " + baseRows);
        }
        if (baseRows > maxRows) {
            throw new IllegalArgumentException("baseRows (" + baseRows + ") must be <= maxRows (" + maxRows + ")");
        }
        if (warnRows < 1) {
            throw new IllegalArgumentException("warnRows must be >= 1, got " + warnRows);
        }
        if (loudWarnRows < warnRows) {
            throw new IllegalArgumentException("loudWarnRows (" + loudWarnRows + ") must be >= warnRows (" + warnRows + ")");
        }
        if (expansionItemRows < 0) {
            throw new IllegalArgumentException("expansionItemRows must be >= 0, got " + expansionItemRows);
        }
        if (traderPrice < 0) {
            throw new IllegalArgumentException("traderPrice must be >= 0, got " + traderPrice);
        }
        if (traderStock < 0) {
            throw new IllegalArgumentException("traderStock must be >= 0, got " + traderStock);
        }
        return this;
    }
}
