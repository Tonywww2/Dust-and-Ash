package com.tonywww.dustandash;

import com.tonywww.dustandash.content.equipment.curio.OutsideGround;
import com.tonywww.dustandash.content.equipment.curio.OutsideGround.Cell;
import com.tonywww.dustandash.content.equipment.curio.OutsideGround.Change;
import com.tonywww.dustandash.content.equipment.curio.OutsideGround.Surface;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The outside goes with its target and stays where that was, until there is too much of it. */
class OutsideGroundTest {
    private static final double RANGE = 4;
    private static final Surface FLAT = (x, feet, z) -> OptionalInt.of(63);

    private final OutsideGround ground = new OutsideGround(4);

    @Test
    void coversWholeBlocksInRange() {
        Change change = ground.spread(0.5, 64, 0.5, RANGE, 2048, FLAT);
        assertEquals(49, change.added().size());
        assertTrue(ground.covers(4, 64, 0) && ground.covers(0, 64, -4) && ground.covers(-2, 64, 3));
        assertFalse(ground.covers(4, 64, 1) || ground.covers(5, 64, 0));
        assertEquals(List.of(), ground.spread(0.5, 64, 0.5, RANGE, 2048, FLAT).added(), "Covered twice");
    }

    @Test
    void reachesAboveTheGroundButNotBelow() {
        ground.spread(0.5, 64, 0.5, RANGE, 2048, FLAT);
        assertTrue(ground.covers(0, 68, 0) && ground.covers(0, 63, 0));
        assertFalse(ground.covers(0, 69, 0) || ground.covers(0, 62, 0));
    }

    @Test
    void staysWhereTheTargetWas() {
        for (int x = 0; x < 30; x++) ground.spread(x + 0.5, 64, 0.5, RANGE, 2048, FLAT);
        assertTrue(ground.covers(-4, 64, 0) && ground.covers(33, 64, 0));
    }

    /** What the client is told leads it to the same ground. */
    @Test
    void theOldestGoesFirst() {
        Set<Cell> told = new HashSet<>();
        for (int x = 0; x < 60; x++) {
            Change change = ground.spread(x + 0.5, 64, 0.5, RANGE, 200, FLAT);
            told.addAll(change.added());
            change.dropped().forEach(told::remove);
            assertTrue(ground.cells().size() <= 200);
            assertTrue(ground.covers(x, 64, 0) && ground.covers(x - 4, 64, 0) && ground.covers(x + 4, 64, 0), "Gone around the target");
        }
        assertFalse(ground.covers(0, 64, 0));
        assertEquals(new HashSet<>(ground.cells()), told);
    }

    /** However little may be there, around the target it is always. */
    @Test
    void neverGivesWayAroundTheTarget() {
        assertEquals(List.of(), ground.spread(0.5, 64, 0.5, RANGE, 10, FLAT).dropped());
        assertEquals(49, ground.cells().size());
    }

    @Test
    void climbsAndLeavesOutWhereNothingCanBe() {
        Surface stairs = (x, feet, z) -> x > 2 ? OptionalInt.empty() : OptionalInt.of(63 + Math.max(0, x));
        ground.spread(0.5, 64, 0.5, RANGE, 2048, stairs);
        assertTrue(ground.covers(2, 66, 0));
        assertFalse(ground.covers(3, 64, 0));
    }
}
