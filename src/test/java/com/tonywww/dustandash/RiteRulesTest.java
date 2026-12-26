package com.tonywww.dustandash;

import com.tonywww.dustandash.content.boss.rules.BossMoves;
import com.tonywww.dustandash.content.boss.rules.RiteState;
import com.tonywww.dustandash.content.boss.rules.RiteState.Needs;
import com.tonywww.dustandash.content.boss.rules.RiteState.Stage;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The ritual as numbers, without a world: what may be done when, and the ring that has to be jumped over. */
class RiteRulesTest {
    private static final int LEAST_WORK = Needs.USUAL.work();

    private static RiteState cleared() {
        RiteState state = new RiteState(3, Needs.USUAL);
        for (int sector = 0; sector < RiteState.SECTORS; sector++) {
            state.tick();
            assertTrue(state.clear(sector));
        }
        return state;
    }

    private static void layGems(RiteState state, int... elements) {
        for (int circle = 0; circle < elements.length; circle++) {
            state.tick();
            assertTrue(state.putGem(circle, elements[circle]));
        }
    }

    /** Everything but the name. */
    private static RiteState ready() {
        RiteState state = cleared();
        state.work(LEAST_WORK);
        layGems(state, 3, 1, 5, 2, 4);
        assertTrue(state.putCrystal(0, RiteState.DARK) && state.putCrystal(1, RiteState.LIGHT) && state.bleed(1, 1, 1));
        return state;
    }

    /** Whoever runs once along the line has cleared everything, wherever they start, and nobody has from the middle. */
    @Test
    void oneRoundClearsTheGround() {
        for (double away : new double[] {BossMoves.ARENA - 2, BossMoves.ARENA, BossMoves.ARENA + 2}) {
            RiteState state = new RiteState(1, Needs.USUAL);
            double run = 0.28;
            for (double way = 0; way <= Math.PI * 2 * away; way += run) {
                state.tick();
                double x = Math.sin(1 + way / away) * away;
                double z = Math.cos(1 + way / away) * away;
                assertTrue(RiteState.isAtTheLine(x, 3, z));
                state.clear(RiteState.sector(x, z));
            }
            assertTrue(state.isCleared(), "Someone who runs around at " + away + " has missed something");
        }
        assertFalse(RiteState.isAtTheLine(0, 0, 8));
    }

    @Test
    void nothingCanBeDoneBeforeTheGroundIsCleared() {
        RiteState state = new RiteState(3, Needs.USUAL);
        state.work(LEAST_WORK);
        assertFalse(state.putGem(0, 1) || state.putCrystal(0, RiteState.LIGHT) || state.bleed(0, 0, 0) || state.carve(0) > 0);
        assertTrue(state.clear(4));
        assertFalse(state.clear(4), "a part of the ground is cleared twice");
    }

    /** The name comes last: as long as anything is missing nobody can carve it. */
    @Test
    void theNameNeedsEverythingElse() {
        for (int missing = 0; missing < 4; missing++) {
            RiteState state = cleared();
            state.work(missing == 0 ? LEAST_WORK - 1 : LEAST_WORK);
            layGems(state, missing == 1 ? new int[] {1, 2, 3, 4} : new int[] {1, 2, 3, 4, 5});
            state.putCrystal(0, RiteState.LIGHT);
            if (missing != 2) state.putCrystal(1, RiteState.DARK);
            if (missing != 3) state.bleed(0, 1, 0);
            assertEquals(0, state.carve(0), "step " + missing + " is missing");
        }
        RiteState state = ready();
        assertEquals(List.of(3, 1, 5, 2, 4), state.song());
        assertEquals(1, state.carve(2));
        assertEquals(0, state.carve(2), "two signs on the same side");
        assertEquals(List.of(2, 3, 4), List.of(state.carve(0), state.carve(3), state.carve(1)));
        // Without a frame nobody has to build anything.
        RiteState bare = ready();
        bare.work(-1);
        assertEquals(1, bare.carve(0));
    }

    @Test
    void thereIsOneOfEach() {
        RiteState state = cleared();
        layGems(state, 1);
        assertFalse(state.putGem(0, 2), "two gems in a circle");
        assertFalse(state.putGem(1, 1), "the same gem twice");
        assertTrue(state.putCrystal(1, RiteState.DARK));
        assertFalse(state.putCrystal(0, RiteState.DARK), "darkness on both sides");
        assertEquals(0, state.mergesFrom());
        assertTrue(state.putCrystal(0, RiteState.LIGHT));
        assertFalse(state.isShadowless());
        for (int tick = 0; tick < 60; tick++) state.tick();
        assertTrue(state.isShadowless());
    }

    /** After a lost fight only the blood and the name have to be given again. */
    @Test
    void aLostFightKeepsTheRest() {
        RiteState state = ready();
        for (int side = 0; side < RiteState.SIGNS; side++) state.carve(side);
        state.enter(Stage.NAMED);
        assertFalse(state.bleed(0, 0, 0), "someone can still take part once the name is written");
        state.fail();
        assertEquals(Stage.PREPARING, state.stage());
        assertEquals(List.of(3, 1, 5, 2, 4), state.song());
        assertTrue(state.isCleared() && state.mergesFrom() > 0);
        assertEquals(0, state.signs() + state.bled());
        assertEquals(0, state.carve(0));
        assertTrue(state.bleed(0, 0, 0));
        assertEquals(1, state.carve(0));
    }

    /** All of it is in its numbers. Those of something else are refused. */
    @Test
    void theNumbersAreAll() {
        RiteState state = ready();
        state.carve(1);
        RiteState again = new RiteState(state.numbers());
        assertArrayEquals(state.numbers(), again.numbers());
        assertEquals(1, again.sign(1));
        assertThrows(IllegalArgumentException.class, () -> new RiteState(new int[3]));
        int[] wrong = state.numbers();
        wrong[1] = 9;
        assertThrows(IllegalArgumentException.class, () -> new RiteState(wrong));
    }

    /** Rituals that were begun before data packs could change them go on. They have fewer numbers. */
    @Test
    void olderRitualsNeedTheUsual() {
        RiteState before = ready();
        RiteState old = new RiteState(Arrays.copyOf(before.numbers(), before.numbers().length - 14));
        assertArrayEquals(before.numbers(), old.numbers());
        assertTrue(old.mayBeNamed());
    }

    /** Each step but the name can be left out, and others can be added. */
    @Test
    void dataPacksDecideWhatIsNeeded() {
        RiteState bare = new RiteState(1, new Needs(false, 0, 0, false, false, List.of()));
        assertEquals(1, bare.progress());
        assertFalse(bare.isOpen(), "it begins before the altar is there");
        for (int tick = 0; tick < RiteState.JOINED; tick++) bare.tick();
        assertFalse(bare.clear(3) || bare.hasFrame() || bare.putGem(0, 1) || bare.putCrystal(0, RiteState.DARK) || bare.bleed(0, 0, 0), "something is done that is not needed");
        assertEquals(1, bare.carve(0));

        RiteState other = new RiteState(1, new Needs(true, 3, 2, false, true, List.of(4, 1)));
        for (int sector = 0; sector < RiteState.SECTORS; sector++) {
            other.tick();
            other.clear(sector);
        }
        assertEquals(1 / 6.0, other.progress(), 1e-9);
        other.work(3);
        layGems(other, 2, 1);
        assertFalse(other.putGem(2, 3), "a third gem");
        assertTrue(other.bleed(0, 0, 0));
        other.leave(0, 0);
        assertFalse(other.mayBeNamed(), "a step of another mod is missing");
        other.leave(1, 0);
        assertTrue(other.mayBeNamed());
        assertEquals(1, other.progress());
    }

    /** The ring sweeps away whoever stands or walks, wherever they are, but nobody who jumps in time. */
    @Test
    void theRingHasToBeJumpedOver() {
        for (double away = 1; away < BossMoves.ARENA; away += 0.25) {
            assertTrue(isSwept(away, -1), "standing at " + away + " is safe");
            // A jump lasts twelve ticks.
            boolean safe = false;
            for (int jump = 0; jump < 30; jump++) safe |= !isSwept(away, jump);
            assertTrue(safe, "nobody can jump over the ring at " + away);
        }
    }

    private static boolean isSwept(double away, int jump) {
        double y = 0;
        double speed = 0;
        for (int tick = 0; tick < (RiteState.COMES + 1 - RiteState.RING_CLOSES) * RiteState.BEAT; tick++) {
            if (tick == jump) speed = 0.42;
            y = Math.max(0, y + speed);
            speed = (speed - 0.08) * 0.98;
            if (RiteState.isSwept(RiteState.RING_CLOSES + (double) tick / RiteState.BEAT, 0, y, away)) return true;
        }
        return false;
    }

    /** What lies lower is back earlier: sand and torches would not stay without the ground below them. */
    @Test
    void everythingComesBackFromBelow() {
        for (int x = -16; x <= 16; x++) {
            for (int z = -16; z <= 16; z++) {
                for (int y = -1; y < RiteState.CEILING; y++) {
                    int back = RiteState.back(x, y, z);
                    assertTrue(back >= RiteState.FLIES && back <= RiteState.ALL_BACK, "a block is back at " + back);
                    assertTrue(y == -1 || back > RiteState.back(x, y - 1, z), "a block is back before the one below it");
                }
            }
        }
    }
}
