package dev.vornmc.invsize.core

class SizeService(config: SizeConfig, ruleSet: RuleSet?) {

    @get:JvmName("config")
    val config: SizeConfig = config.validated()

    @get:JvmName("rules")
    val rules: RuleSet = ruleSet ?: RuleSet.empty()

    fun rowsFor(state: PlayerSizeState, facts: PlayerFacts): Int {
        var rows = config.baseRows.toLong()
        if (config.allowsRules()) rows += rules.bonusFor(facts)
        if (config.allowsGrants()) rows += state.grantedRows
        return rows.coerceIn(0L, config.maxRows.toLong()).toInt()
    }

    fun warningFor(rows: Int): WarningLevel = when {
        rows > config.loudWarnRows -> WarningLevel.CRITICAL
        rows > config.warnRows -> WarningLevel.WARNING
        else -> WarningLevel.NONE
    }

    fun canGrant(currentRows: Int): Boolean = currentRows < config.maxRows
}
