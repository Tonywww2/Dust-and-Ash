package com.tonywww.dustandash;

import com.tonywww.dustandash.content.illumiarm.rules.HitRules;
import com.tonywww.dustandash.content.illumiarm.rules.LightState;
import com.tonywww.dustandash.content.illumiarm.rules.LoadoutRules;
import com.tonywww.dustandash.content.illumiarm.rules.MarkRules;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The rules of the Illumiarm, with the numbers that the configuration has by itself. */
class IllumiarmRulesTest {
    private static final double SMALL = 1e-9;
    private static final double ROOM = 100;
    private static final LightState.Rules RULES = new LightState.Rules(1, 100, 5, true, 1, 20, 8, 50, 100, 0.15, 0.25, 40, 5, 40, 40, 60);

    private final LightState state = new LightState();

    private void ticks(long from, int many) {
        for (int tick = 0; tick < many; tick++) {
            state.tick(RULES, from + tick, ROOM);
        }
    }

    @Test
    void lightComesFromHitsAndFromRest() {
        ticks(0, 40);
        assertEquals(10, state.light(), SMALL, "two seconds of rest");
        state.fight(40);
        state.gain(RULES, 4);
        ticks(40, 100);
        assertEquals(14, state.light(), SMALL, "a hit, and nothing more during a fight");
        ticks(140, 20);
        assertEquals(19, state.light(), SMALL, "rest after the fight");
        ticks(160, 2000);
        assertEquals(ROOM, state.light(), SMALL, "no more than there is room for");
        state.tick(RULES, 3000, 70);
        assertEquals(70, state.light(), SMALL, "an Illumiarm with less room");
    }

    @Test
    void radianceRisesWithSkillsAndFallsAfterThem() {
        assertFalse(state.use(RULES, 0, 30));
        assertEquals(1, state.skillFactor(RULES), SMALL);
        ticks(1, 19);
        assertEquals(30, state.radiance(), SMALL, "it does not fall at once");
        ticks(20, 20);
        assertEquals(22, state.radiance(), SMALL, "8 a second");
        assertFalse(state.use(RULES, 40, 30));
        assertEquals(1.15, state.skillFactor(RULES), SMALL, "from 50 on skills do more");
        assertEquals(1.25, state.hurtFactor(RULES), SMALL, "and the player suffers more");
        assertFalse(state.use(RULES, 41, 30));
        assertTrue(state.use(RULES, 42, 30), "the top");
        assertEquals(LightState.MOST_RADIANCE, state.radiance(), SMALL);
        assertEquals(40, state.blockedFor(42), "two seconds without skills");
        assertFalse(state.isBlocked(82));
    }

    @Test
    void anotherFormFillsACell() {
        assertEquals(1, state.skillsSinceSwitch(), "the first skill ever does not follow a change");
        assertFalse(state.earnsCell(RULES, 0));
        state.switched(0);
        assertEquals(0, state.skillsSinceSwitch());
        assertTrue(state.earnsCell(RULES, 40));
        assertFalse(state.earnsCell(RULES, 40), "each change is good for one");
        state.switched(50);
        assertFalse(state.earnsCell(RULES, 91), "too late");
        for (int cell = 0; cell < 7; cell++) {
            assertFalse(state.canBloom(RULES) && cell < 5);
            assertEquals(cell < 5, state.fill(RULES, 100 + cell * 40L, 1), "cell " + cell);
            assertFalse(state.fill(RULES, 100 + cell * 40L + 39, 1), "too soon after cell " + cell);
        }
        assertTrue(state.canBloom(RULES));
        state.bloomed(1000);
        assertEquals(0, state.bloom());
    }

    @Test
    void comboEndsWithoutHits() {
        state.hit(0);
        assertEquals(2, state.hit(50));
        state.fight(100);
        ticks(51, 60);
        assertEquals(2, state.combo(), "being hurt leaves it alone");
        ticks(111, 1);
        assertEquals(0, state.combo());
    }

    @Test
    void deathTakesAllButTheBloom() {
        state.add(50);
        state.use(RULES, 0, 100);
        state.hit(1);
        state.fill(RULES, 2, 3);
        state.die();
        assertEquals(0, state.light(), SMALL);
        assertEquals(0, state.radiance(), SMALL);
        assertEquals(0, state.combo());
        assertEquals(3, state.bloom());
        assertFalse(state.isBlocked(3));
    }

    @Test
    void manyBeamsAndTargetsHaveALimit() {
        assertEquals(1.5, HitRules.merged(List.of(1D, 1D, 1D), 0.25), SMALL, "three beams in one target");
        assertEquals(1, HitRules.groupPart(List.of(1D, 1D), 2.5), SMALL);
        double part = HitRules.groupPart(List.of(1D, 1D, 1D, 1D, 1D), 2.5);
        assertEquals(2.5, 5 * part, SMALL, "five targets together");
        assertEquals(1, HitRules.groupPart(List.of(), 2.5), SMALL);
        assertEquals(30, HitRules.capped(50, 0, 300, 0.1), SMALL, "a tenth of a boss");
        assertEquals(0, HitRules.capped(50, 30, 300, 0.1), SMALL, "and no more");
    }

    @Test
    void marksReactOnlyInTheirOrder() {
        assertEquals(MarkRules.Outcome.MARKED, MarkRules.of(null, "fire", false, false, true));
        assertEquals(MarkRules.Outcome.RENEWED, MarkRules.of("fire", "fire", false, false, true));
        assertEquals(MarkRules.Outcome.MARKED, MarkRules.of("life", "fire", false, false, true), "the other way round nothing happens");
        assertEquals(MarkRules.Outcome.STRENGTHENED, MarkRules.of("fire", "life", true, true, true));
        assertEquals(MarkRules.Outcome.USED_UP, MarkRules.of("fire", "order", true, false, true));
        assertEquals(MarkRules.Outcome.TOO_EARLY, MarkRules.of("fire", "order", true, false, false));
    }

    @Test
    void partsNeedAPlace() {
        assertNull(LoadoutRules.forms(2, List.of("a", "b")));
        assertEquals(LoadoutRules.Problem.NO_SLOT, LoadoutRules.forms(1, List.of("a", "b")));
        assertEquals(LoadoutRules.Problem.TWICE, LoadoutRules.forms(3, List.of("a", "a")));
        assertNull(LoadoutRules.petals(4, List.of("a", "b"), 4));
        assertEquals(LoadoutRules.Problem.TOO_EXPENSIVE, LoadoutRules.petals(4, List.of("a", "b"), 5));
        assertEquals(LoadoutRules.Problem.TWICE, LoadoutRules.petals(4, List.of("a", "a"), 2));
    }
}
