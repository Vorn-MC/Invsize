package dev.vornmc.invsize.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShrinkPlannerTest {

    @Test
    void movesItemsIntoLowestFreeSlots() {
        boolean[] occupied = new boolean[45];
        occupied[40] = true;
        occupied[43] = true;
        occupied[10] = true;

        ShrinkPlan plan = ShrinkPlanner.plan(occupied, 36);
        assertEquals(2, plan.moves().size());
        assertEquals(new ShrinkPlan.Move(40, 0), plan.moves().get(0));
        assertEquals(new ShrinkPlan.Move(43, 1), plan.moves().get(1));
        assertTrue(plan.drops().isEmpty());
    }

    @Test
    void surplusIsDroppedNotDiscarded() {
        boolean[] occupied = new boolean[45];
        for (int i = 0; i < 45; i++) {
            occupied[i] = true;
        }

        ShrinkPlan plan = ShrinkPlanner.plan(occupied, 36);
        assertTrue(plan.moves().isEmpty());
        assertEquals(9, plan.drops().size());
        assertEquals(36, plan.drops().get(0));
    }

    @Test
    void noopWhenNothingToRemove() {
        boolean[] occupied = new boolean[45];
        occupied[3] = true;
        assertTrue(ShrinkPlanner.plan(occupied, 45).isEmpty());
        assertTrue(ShrinkPlanner.plan(occupied, 60).isEmpty());
    }

    @Test
    void movesFillGapsBelowBoundary() {
        boolean[] occupied = new boolean[40];
        occupied[0] = true;
        occupied[2] = true;
        occupied[38] = true;

        ShrinkPlan plan = ShrinkPlanner.plan(occupied, 36);
        assertEquals(1, plan.moves().size());
        assertEquals(new ShrinkPlan.Move(38, 1), plan.moves().get(0));
    }
}
