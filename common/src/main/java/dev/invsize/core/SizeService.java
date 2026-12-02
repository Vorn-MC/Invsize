package dev.invsize.core;

public final class SizeService {

    private final SizeConfig config;
    private final RuleSet ruleSet;

    public SizeService(SizeConfig config, RuleSet ruleSet) {
        this.config = config.validated();
        this.ruleSet = ruleSet == null ? RuleSet.empty() : ruleSet;
    }

    public SizeConfig config() {
        return config;
    }

    public RuleSet rules() {
        return ruleSet;
    }

    public int rowsFor(PlayerSizeState state, PlayerFacts facts) {
        long rows = config.baseRows();
        if (config.allowsRules()) {
            rows += ruleSet.bonusFor(facts);
        }
        if (config.allowsGrants()) {
            rows += state.grantedRows();
        }
        return (int) Math.max(0L, Math.min((long) config.maxRows(), rows));
    }

    public WarningLevel warningFor(int rows) {
        if (rows > config.loudWarnRows()) {
            return WarningLevel.CRITICAL;
        }
        if (rows > config.warnRows()) {
            return WarningLevel.WARNING;
        }
        return WarningLevel.NONE;
    }

    public boolean canGrant(int currentRows) {
        return currentRows < config.maxRows();
    }
}
