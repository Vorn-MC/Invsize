package dev.invsize.core;

import java.util.List;

public record ShrinkPlan(List<Move> moves, List<Integer> drops) {

    public record Move(int from, int to) {
    }

    public ShrinkPlan {
        moves = List.copyOf(moves);
        drops = List.copyOf(drops);
    }

    public boolean isEmpty() {
        return moves.isEmpty() && drops.isEmpty();
    }
}
