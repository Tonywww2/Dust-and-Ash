package com.tonywww.dustandash;

import com.tonywww.dustandash.content.boss.rules.BossAdaptation.Setting;
import com.tonywww.dustandash.content.boss.rules.BossBody.Drift;
import com.tonywww.dustandash.content.boss.rules.BossBody.Shape;
import com.tonywww.dustandash.content.boss.rules.BossFooting;
import com.tonywww.dustandash.content.boss.rules.BossFooting.Box;
import com.tonywww.dustandash.content.boss.rules.BossForms.Block;
import com.tonywww.dustandash.content.boss.rules.BossMoves;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Move;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Plan;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Pose;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Spot;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Start;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import java.util.List;
import java.util.Random;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** One can stand on the body of the boss, and is never caught in it. */
class BossFootingTest {
    private static final int MOST = 96;

    /** A player with their feet at a place. */
    private record Climber(double x, double y, double z) {
        private Box box() {
            return new Box(x - 0.3, y, z - 0.3, x + 0.3, y + 1.8, z + 0.3);
        }

        private Climber moved(double[] by) {
            return new Climber(x + by[0], y + by[1], z + by[2]);
        }

        /** One tick of falling onto what is firm. */
        private Climber fallen(List<Box> firm) {
            double floor = firm.stream().filter(box -> box.minX() < x + 0.3 && box.maxX() > x - 0.3 && box.minZ() < z + 0.3 && box.maxZ() > z - 0.3
                && box.maxY() <= y + 1e-6).mapToDouble(Box::maxY).max().orElse(Double.NEGATIVE_INFINITY);
            return new Climber(x, Math.max(floor, y - 0.08), z);
        }
    }

    private static Plan plan(Move move, int phase, long seed) {
        Random random = new Random(seed);
        Shape shape = Shape.random(Drift.values()[(int) (seed % Drift.values().length)], random);
        return BossMoves.plan(new Start(move, phase, new Setting(1, shape.drift()), shape, shape.twisted(random), Pose.standing(2, -3, seed), 0, new Spot(5, 5), 0,
            List.of(), List.of()), seed);
    }

    private static List<Block> blocks(Plan plan, int tick) {
        return BossMoves.blocks(plan, Math.min(plan.move().beats(), (double) tick / plan.beatTicks()), true);
    }

    /** Someone on top of the highest block. */
    private static Climber onTop(Plan plan) {
        Block highest = blocks(plan, 0).stream().filter(block -> block.sizeY() > 0.5).max((a, b) -> Double.compare(a.y(), b.y())).orElseThrow();
        return new Climber(highest.x(), highest.y() + highest.reach()[1], highest.z());
    }

    /** Whoever is on top of it mostly stays there between its blows, though its blocks never quite hold still. */
    @TestFactory
    Stream<DynamicTest> carries() {
        return Stream.of(Move.COUNT_IN, Move.REST, Move.BEND, Move.ECHO).map(move -> DynamicTest.dynamicTest(move.name(), () -> {
            int fell = 0;
            int climbers = 0;
            for (int phase = move == Move.BEND || move == Move.ECHO ? 3 : 1; phase <= 3; phase++) {
                for (long seed = 0; seed < 12; seed++) {
                    Plan plan = plan(move, phase, seed);
                    BossFooting footing = new BossFooting();
                    Climber climber = onTop(plan);
                    footing.follow(plan, blocks(plan, 0), climber.box(), true);
                    int lost = 0;
                    climbers++;
                    for (int tick = 1; tick <= plan.ticks(); tick++) {
                        climber = climber.fallen(footing.firm(climber.box(), MOST));
                        double[] way = footing.follow(plan, blocks(plan, tick), climber.box(), true);
                        if (way == null) lost++;
                        else climber = climber.moved(way);
                        climber = climber.moved(new double[] {0, footing.lift(climber.box()), 0});
                    }
                    // For a tick they may lose touch and land on it again.
                    if (lost > 3) fell++;
                }
            }
            assertTrue(fell <= climbers / 3, fell + " of " + climbers + " fell off");
        }));
    }

    /** What is in a player is not firm, whatever the body does. So they can always walk out of it. */
    @Test
    void catchesNobody() {
        for (Move move : Move.values()) {
            if (move == Move.SCATTER || move == Move.NULLIFY) continue;
            Plan plan = plan(move, 4, move.ordinal());
            BossFooting footing = new BossFooting();
            Climber climber = new Climber(2, 1, -3);
            for (int tick = 0; tick <= plan.ticks(); tick++) {
                footing.follow(plan, blocks(plan, tick), climber.box(), false);
                List<Box> firm = footing.firm(climber.box(), MOST);
                Box player = climber.box();
                assertTrue(firm.size() <= MOST, move + " has too many");
                assertTrue(firm.stream().noneMatch(box -> box.minX() < player.maxX() && box.maxX() > player.minX() && box.minY() < player.maxY() - 1e-4
                    && box.maxY() > player.minY() + 1e-4 && box.minZ() < player.maxZ() && box.maxZ() > player.minZ()), move + " catches a player at tick " + tick);
            }
        }
    }

    /** The blow that throws everyone off is faster than anyone can hold on. */
    @Test
    void losesThoseOnAFallingBody() {
        Plan plan = plan(Move.SLAM, 2, 3);
        BossFooting footing = new BossFooting();
        Climber climber = onTop(plan);
        footing.follow(plan, blocks(plan, 0), climber.box(), true);
        boolean lost = false;
        for (int tick = 1; tick <= plan.move().warningBeats() * plan.beatTicks() && !lost; tick++) {
            climber = climber.fallen(footing.firm(climber.box(), MOST));
            double[] way = footing.follow(plan, blocks(plan, tick), climber.box(), true);
            if (way == null) lost = true;
            else climber = climber.moved(way);
        }
        assertTrue(lost, "It takes them along while it falls on its face");
    }

    @Test
    void reachesThroughTheFaces() {
        Plan plan = plan(Move.COUNT_IN, 1, 5);
        for (Block block : blocks(plan, 0)) {
            // However it is turned, no side is closer than half of its size, and the corners are not reached.
            for (double reach : block.reach()) {
                assertTrue(reach >= block.sizeX() / 2 - 1e-9 && reach <= block.sizeX() * Math.sqrt(3) / 2 + 1e-9, block + " reaches " + reach);
            }
        }
    }
}
