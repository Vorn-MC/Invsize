package dev.vornmc.invsize.core

data class SizeConfig(
    @get:JvmName("mode") val mode: Mode,
    @get:JvmName("baseRows") val baseRows: Int,
    @get:JvmName("maxRows") val maxRows: Int,
    @get:JvmName("warnRows") val warnRows: Int,
    @get:JvmName("loudWarnRows") val loudWarnRows: Int,
    @get:JvmName("shrinkPolicy") val shrinkPolicy: ShrinkPolicy,
    @get:JvmName("expansionItemRows") val expansionItemRows: Int,
    @get:JvmName("allowScrollableGui") val allowScrollableGui: Boolean,
    @get:JvmName("showLockedSlots") val showLockedSlots: Boolean,
    @get:JvmName("traderPrice") val traderPrice: Int,
    @get:JvmName("traderStock") val traderStock: Int
) {
    fun allowsRules(): Boolean = mode == Mode.DYNAMIC || mode == Mode.COMBINED

    fun allowsGrants(): Boolean = mode == Mode.GROWTH || mode == Mode.COMBINED

    fun maxSlots(): Int = maxRows * 9 + 9

    fun validated(): SizeConfig {
        require(maxRows >= 1) { "maxRows must be >= 1, got $maxRows" }
        require(baseRows >= 0) { "baseRows must be >= 0, got $baseRows" }
        require(baseRows <= maxRows) { "baseRows ($baseRows) must be <= maxRows ($maxRows)" }
        require(warnRows >= 1) { "warnRows must be >= 1, got $warnRows" }
        require(loudWarnRows >= warnRows) {
            "loudWarnRows ($loudWarnRows) must be >= warnRows ($warnRows)"
        }
        require(expansionItemRows >= 0) {
            "expansionItemRows must be >= 0, got $expansionItemRows"
        }
        require(traderPrice >= 0) { "traderPrice must be >= 0, got $traderPrice" }
        require(traderStock >= 0) { "traderStock must be >= 0, got $traderStock" }
        return this
    }

    companion object {
        @JvmStatic
        fun defaults(): SizeConfig = SizeConfig(
            Mode.COMBINED, 3, 6, 6, 9,
            ShrinkPolicy.TRANSFER_THEN_DROP, 1, true, true, 24, 2
        )
    }
}
