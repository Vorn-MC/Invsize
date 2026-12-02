package dev.invsize.core;

public record SizeRule(String id, PredicateSpec when, int rows) {

    public SizeRule {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("rule id is required");
        }
        if (when == null) {
            throw new IllegalArgumentException("rule " + id + " has no predicate");
        }
        if (rows < 0) {
            throw new IllegalArgumentException("rule " + id + " has negative rows");
        }
    }
}
