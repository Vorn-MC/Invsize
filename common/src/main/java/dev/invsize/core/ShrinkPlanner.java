package dev.invsize.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public final class ShrinkPlanner {

    private ShrinkPlanner() {
    }

    public static ShrinkPlan plan(boolean[] occupied, int newSlotCount) {
        int total = occupied.length;
        if (newSlotCount >= total) {
            return new ShrinkPlan(List.of(), List.of());
        }
        List<ShrinkPlan.Move> moves = new ArrayList<>();
        List<Integer> drops = new ArrayList<>();
        Deque<Integer> free = new ArrayDeque<>();
        for (int slot = 0; slot < Math.max(0, newSlotCount); slot++) {
            if (!occupied[slot]) {
                free.addLast(slot);
            }
        }
        for (int slot = Math.max(0, newSlotCount); slot < total; slot++) {
            if (!occupied[slot]) {
                continue;
            }
            Integer target = free.pollFirst();
            if (target != null) {
                occupied[target] = true;
                moves.add(new ShrinkPlan.Move(slot, target));
            } else {
                drops.add(slot);
            }
        }
        return new ShrinkPlan(moves, drops);
    }
}
