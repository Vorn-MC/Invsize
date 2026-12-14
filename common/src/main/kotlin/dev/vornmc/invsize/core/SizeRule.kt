package dev.vornmc.invsize.core

data class SizeRule(
    @get:JvmName("id") val id: String,
    private val predicateValue: PredicateSpec?,
    @get:JvmName("rows") val rows: Int
) {
    val predicate: PredicateSpec = requireNotNull(predicateValue) { "rule $id has no predicate" }

    init {
        require(id.isNotBlank()) { "rule id is required" }
        require(rows >= 0) { "rule $id has negative rows" }
    }

    @get:JvmName("when")
    val whenPredicate: PredicateSpec
        get() = predicate
}
