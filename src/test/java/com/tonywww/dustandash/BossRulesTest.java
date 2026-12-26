package com.tonywww.dustandash;

import com.tonywww.dustandash.content.boss.rules.BossAdaptation;
import com.tonywww.dustandash.content.boss.rules.BossAdaptation.Lesson;
import com.tonywww.dustandash.content.boss.rules.BossAdaptation.Rules;
import com.tonywww.dustandash.content.boss.rules.BossAdaptation.Setting;
import com.tonywww.dustandash.content.boss.rules.BossBody;
import com.tonywww.dustandash.content.boss.rules.BossBody.Drift;
import com.tonywww.dustandash.content.boss.rules.BossBody.Shape;
import com.tonywww.dustandash.content.boss.rules.BossFight;
import com.tonywww.dustandash.content.boss.rules.BossFight.Damage;
import com.tonywww.dustandash.content.boss.rules.BossFight.Fighter;
import com.tonywww.dustandash.content.boss.rules.BossFooting;
import com.tonywww.dustandash.content.boss.rules.BossForms.Block;
import com.tonywww.dustandash.content.boss.rules.BossForms.Cell;
import com.tonywww.dustandash.content.boss.rules.BossForms.Look;
import com.tonywww.dustandash.content.boss.rules.BossMoves;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Contact;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Footprint;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Mound;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Move;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Plan;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Pose;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Spot;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Start;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The boss fight as numbers, without a world. The body is disorder and never the same twice, so all of this is tried with random
 * ones. Above all it has to be fair: whoever sees a move and reacts within 0.6 seconds can get away from it at every speed and
 * whatever the body, with nothing but running and jumping, and the ground turns black exactly where a move will strike. In the
 * air the same goes for whoever is no faster there than on the ground.
 */
class BossRulesTest {
    private static final int TEMPOS = 4;
    private static final int DRIFTS = Drift.values().length;
    /** From so many places each move is tried at every setting. */
    private static final int STARTS = 4;
    private static final int REACTION_TICKS = 12;
    /** A player's feet stay this far from the edge of the arena. */
    private static final double EDGE = BossMoves.ARENA - 0.5;
    private static final List<Move> ATTACKS = Stream.of(Move.values()).filter(Move::isAttack).toList();
    /** Something a player may have built: an arch with a lamp. */
    private static final List<Cell> WORK = Stream.of(new int[] {-1, 0}, new int[] {-1, 1}, new int[] {-1, 2}, new int[] {0, 3}, new int[] {1, 0},
            new int[] {1, 1}, new int[] {1, 2}, new int[] {-1, 3}, new int[] {1, 3}, new int[] {0, 4})
        .map(at -> new Cell(at[0], at[1] + 0.5, 0, 0, 1, 0, at[1] == 4 ? Look.MAGMA : Look.PLANKS)).toList();

    /** The body that makes a move. */
    private static int bodyOf(Move move) {
        return switch (move) {
            case ROLL, LOOP, SWEEP, SPIKE -> 1;
            case CUT, SLAM, FLIP -> 2;
            case PRESS, SINK, ECHO, BEND, ARC, NULLIFY -> 3;
            default -> 4;
        };
    }

    // A player without equipment, as the game moves them

    private record Runner(double x, double y, double z, double vx, double vy, double vz, boolean grounded) {
        /** What a slow flier rises or sinks in a tick. */
        private static final double RISES = 0.2;

        static Runner at(double x, double y, double z) {
            return new Runner(x, y, z, 0, 0, 0, true);
        }

        /** One tick in the air, as fast to the side as on the ground, and up or down. */
        Runner hover(Plan plan, double beat, List<BossFooting.Box> firm, double dx, double dz, int climb, double stride) {
            Runner moved = new Runner(x, y, z, vx, 0, vz, true).step(plan, beat, firm, dx, dz, false, stride, y);
            double ny = Math.max(0, y + climb * RISES);
            return new Runner(moved.x, stops(moved.x, y, moved.z, moved.x, ny, moved.z, firm) ? y : ny, moved.z, moved.vx, 0, moved.vz, true);
        }

        Runner step(Plan plan, double beat, List<BossFooting.Box> firm, double dx, double dz, boolean jump, double stride) {
            return step(plan, beat, firm, dx, dz, jump, stride, 0);
        }

        /**
         * One tick of sprinting towards a direction, or of standing still if it is 0, on ground that slows them by {@code stride}.
         * The body, which is {@code firm}, is in their way, and they can stand on it.
         */
        private Runner step(Plan plan, double beat, List<BossFooting.Box> firm, double dx, double dz, boolean jump, double stride, double ground) {
            boolean jumps = jump && grounded;
            double speedUp = (grounded ? 0.13 : 0.026) * 0.98 * stride;
            double nvx = vx + dx * (speedUp + (jumps ? 0.2 : 0));
            double nvz = vz + dz * (speedUp + (jumps ? 0.2 : 0));
            double nvy = jumps ? 0.42 : vy;
            double ny = Math.max(ground, y + nvy);
            boolean lands = ny == ground;
            if (!lands && stops(x, y, z, x, ny, z, firm)) {
                double feet = y;
                BossFooting.Box in = box(x, ny, z);
                if (nvy <= 0) ny = Math.max(ground, firm.stream().filter(box -> box.maxY() <= feet + 1e-5 && box.meets(in)).mapToDouble(BossFooting.Box::maxY).max().orElse(y));
                else ny = y;
                lands = nvy <= 0;
                nvy = 0;
            }
            double nx = x;
            double nz = z;
            if (!stops(x, ny, z, x + nvx, ny, z, firm)) nx += nvx;
            else nvx = 0;
            if (!stops(nx, ny, z, nx, ny, z + nvz, firm)) nz += nvz;
            else nvz = 0;
            double distance = Math.hypot(nx, nz);
            if (distance > EDGE) {
                Spot passage = BossMoves.passage(plan, beat, nx, nz);
                nx = passage != null ? passage.x() : nx * EDGE / distance;
                nz = passage != null ? passage.z() : nz * EDGE / distance;
            }
            double drag = grounded ? 0.546 : 0.91;
            return new Runner(nx, ny, nz, nvx * drag, lands ? 0 : (nvy - 0.08) * 0.98, nvz * drag, lands);
        }

        /** Whether something is in the way. What they are in already is not, and they step onto what is low. */
        private boolean stops(double x, double y, double z, double toX, double toY, double toZ, List<BossFooting.Box> firm) {
            BossFooting.Box from = box(x, y, z);
            BossFooting.Box to = box(toX, toY, toZ);
            double low = grounded && y == toY ? y + 0.6 : Double.NEGATIVE_INFINITY;
            for (BossFooting.Box box : firm) {
                if (box.maxY() > low && box.meets(to) && !box.meets(from)) return true;
            }
            return false;
        }

        private static BossFooting.Box box(double x, double y, double z) {
            return new BossFooting.Box(x - 0.3, y, z - 0.3, x + 0.3, y + 1.8, z + 0.3);
        }
    }

    // Every move can be dodged

    @TestFactory
    Stream<DynamicTest> everyMoveCanBeDodged() {
        return ATTACKS.stream().map(move -> DynamicTest.dynamicTest(move.name(), () -> {
            List<String> caught = IntStream.range(0, TEMPOS * DRIFTS * STARTS).parallel().mapToObj(i -> {
                Setting setting = new Setting(i % TEMPOS, Drift.values()[i / TEMPOS % DRIFTS]);
                long seed = i / (TEMPOS * DRIFTS) + 1;
                return canBeDodged(start(move, setting, seed), seed) ? null : setting + " start " + seed;
            }).filter(Objects::nonNull).toList();
            assertEquals(List.of(), caught, move + " cannot be dodged");
        }));
    }

    /** The same for whoever stays in the air. Those who only know how to hover can get away from all but what is to be jumped over. */
    @TestFactory
    Stream<DynamicTest> everyMoveCanBeDodgedInTheAir() {
        return ATTACKS.stream().map(move -> DynamicTest.dynamicTest(move.name(), () -> {
            List<String> caught = IntStream.range(0, TEMPOS * DRIFTS * STARTS).parallel().mapToObj(i -> {
                Setting setting = new Setting(i % TEMPOS, Drift.values()[i / TEMPOS % DRIFTS]);
                long seed = i / (TEMPOS * DRIFTS) + 1;
                return canBeDodged(inTheAir(start(move, setting, seed), seed), seed) ? null : setting + " start " + seed;
            }).filter(Objects::nonNull).toList();
            assertEquals(List.of(), caught, move + " cannot be dodged");
        }));
    }

    /** The same start with a player up there. The boss is there already, or comes from the ground. */
    private static Start inTheAir(Start start, long seed) {
        double goal = 2 + seed * 7 % 19;
        List<Footprint> trail = start.trail().stream().map(step -> new Footprint(step.x(), goal, step.z())).toList();
        return new Start(start.move(), start.phase(), start.setting(), start.shape(), start.next(), start.from(), seed % 2 * goal, start.player(), goal,
            trail, start.work());
    }

    private static Start start(Move move, Setting setting, long seed) {
        Random random = new Random(seed * 31 + move.ordinal());
        double angle = random.nextDouble() * Math.PI * 2;
        double away = random.nextDouble() * 7;
        Pose pose = Pose.standing(Math.cos(angle) * away, Math.sin(angle) * away, random.nextDouble() * Math.PI * 2);
        Spot player;
        do {
            double direction = random.nextDouble() * Math.PI * 2;
            double distance = Math.sqrt(random.nextDouble()) * 13;
            player = new Spot(Math.cos(direction) * distance, Math.sin(direction) * distance);
        } while (Math.hypot(player.x() - pose.x(), player.z() - pose.z()) < 1.2);
        // Where the player ran before: backwards from here, with a turn now and then.
        List<Footprint> trail = new ArrayList<>(List.of(new Footprint(player.x(), 0, player.z())));
        double direction = 0;
        for (int i = 0; i < 49; i++) {
            if (i % 6 == 0) direction = random.nextDouble() * Math.PI * 2;
            Footprint last = trail.get(0);
            double x = last.x() + Math.cos(direction) * 0.5;
            double z = last.z() + Math.sin(direction) * 0.5;
            if (Math.hypot(x, z) < EDGE) trail.add(0, new Footprint(x, 0, z));
        }
        return start(move, bodyOf(move), setting, seed, pose, player, trail);
    }

    private static Start start(Move move, int phase, Setting setting, long seed, Pose pose, Spot player, List<Footprint> trail) {
        Random random = new Random(seed * 17);
        Shape shape = Shape.random(setting.drift(), random);
        return new Start(move, phase, setting, shape, shape.twisted(random), pose, 0, player, 0, trail, WORK);
    }

    private static boolean canBeDodged(Start start, long seed) {
        Move move = start.move();
        // Every other time the ground is deep, except for the move that ends that.
        boolean deep = seed % 2 == 0 && bodyOf(move) == 3 && move != Move.SINK;
        Spot deepGround = deep ? new Spot(start.player().x() + 2 * Math.cos(seed), start.player().z() + 2 * Math.sin(seed)) : null;
        return new Search(start, seed, deepGround).succeeds(12) || new Search(start, seed, deepGround).succeeds(80);
    }

    /** One way to go on, and what the boss does then: it raises the ground where the player is. */
    private record Branch(Runner runner, Plan plan, double score) {
    }

    private static final class Search {
        /** A player decides anew this often. */
        private static final int DECISION_TICKS = 3;

        private final Start start;
        private final long seed;
        private final Spot deepGround;
        private final Plan plan;
        private final int end;
        private final Contact[] contacts;
        private final List<List<BossFooting.Box>> firm = new ArrayList<>();

        private Search(Start start, long seed, Spot deepGround) {
            this.start = start;
            this.seed = seed;
            this.deepGround = deepGround;
            this.plan = BossMoves.plan(start, seed);
            this.end = (plan.move().warningBeats() + plan.move().strikeBeats()) * plan.beatTicks();
            this.contacts = new Contact[end];
        }

        /** Tries out ways to run and jump, always going on with the {@code width} most promising ones. */
        private boolean succeeds(int width) {
            boolean flies = start.goal() > 0;
            // Only what is jumped over on the ground asks for more than going aside.
            boolean climbs = flies && (plan.move() == Move.SWEEP || plan.move() == Move.PRESS);
            List<Branch> branches = List.of(new Branch(Runner.at(start.player().x(), start.goal(), start.player().z()), plan, 0));
            for (int tick = 0; tick < end; tick += DECISION_TICKS) {
                List<Branch> next = new ArrayList<>();
                Set<List<Long>> seen = new HashSet<>();
                for (Branch branch : branches) {
                    for (int direction = 0; direction <= (tick < REACTION_TICKS ? 0 : 8); direction++) {
                        double dx = direction == 0 ? 0 : Math.cos(direction * Math.PI / 4);
                        double dz = direction == 0 ? 0 : Math.sin(direction * Math.PI / 4);
                        boolean may = tick >= Math.max(REACTION_TICKS, plan.beatTicks()) && (flies ? climbs : branch.runner().grounded());
                        for (int jump = may && flies ? -1 : 0; jump <= (may ? 1 : 0); jump++) {
                            Branch result = goOn(branch, tick, dx, dz, jump);
                            if (result != null && seen.add(about(result.runner()))) next.add(result);
                        }
                    }
                }
                next.sort(Comparator.comparingDouble(Branch::score));
                // Some of the others too, in case the best ones run into a dead end.
                List<Branch> kept = new ArrayList<>(next.subList(0, Math.min(width / 2, next.size())));
                int step = Math.max(1, (next.size() - kept.size()) / (width / 2));
                for (int i = kept.size(); i < next.size() && kept.size() < width; i += step) kept.add(next.get(i));
                branches = kept;
            }
            return !branches.isEmpty();
        }

        private static List<Long> about(Runner runner) {
            return List.of(Math.round(runner.x() * 3), Math.round(runner.z() * 3), Math.round(runner.y() * 3), Math.round(runner.vy() * 4));
        }

        /** Null if it is struck on the way. */
        private Branch goOn(Branch branch, int from, double dx, double dz, int jump) {
            Runner runner = branch.runner();
            Plan present = branch.plan();
            int beatTicks = plan.beatTicks();
            int to = Math.min(end, from + DECISION_TICKS);
            for (int tick = from; tick < to; tick++) {
                double stride = deepGround == null ? 1 : BossMoves.stride(deepGround, 1, runner.x(), runner.z());
                double beat = (double) tick / beatTicks;
                boolean raises = plan.move() == Move.SINK;
                while (firm.size() <= tick) firm.add(BossFooting.boxes(BossMoves.blocks(plan, (double) firm.size() / beatTicks, true)));
                List<BossFooting.Box> body = raises ? BossFooting.boxes(BossMoves.blocks(present, beat, true)) : firm.get(tick);
                runner = start.goal() > 0 ? runner.hover(present, beat, body, dx, dz, jump, stride)
                    : runner.step(present, beat, body, dx, dz, jump == 1 && tick == from, stride);
                if (raises && tick % beatTicks == 0 && tick / beatTicks < plan.move().strikeBeats()) {
                    present = withMound(present, tick / beatTicks, runner);
                }
                if (contacts[tick] == null) contacts[tick] = new Contact(plan, tick);
                Contact contact = raises ? new Contact(present, tick) : contacts[tick];
                if (contact.strikes(runner.x(), runner.y(), runner.z())) return null;
            }
            // The small part tells apart what is equally good.
            return new Branch(runner, present, danger(present, (double) to / beatTicks, runner) + Math.abs(runner.x() * 1000 % 1) * 0.3);
        }

        private Plan withMound(Plan present, int beat, Runner runner) {
            Plan raised = BossMoves.plan(start, seed);
            for (Mound mound : present.mounds()) raised.raise(mound.beat(), mound.x(), mound.y(), mound.z());
            raised.raiseAround(beat, runner.x(), start.goal(), runner.z(), runner.vx(), runner.vz());
            return raised;
        }
    }

    /** About how far it is to ground that is safe. */
    private static double danger(Plan plan, double beat, Runner runner) {
        double y = runner.y();
        double nearest = BossMoves.isShaded(plan, runner.x(), y, runner.z(), 0.3) ? 9 : 0;
        for (double distance = 0.5; distance < nearest; distance += 0.5) {
            for (int i = 0; i < 12; i++) {
                double x = runner.x() + Math.cos(i * Math.PI / 6) * distance;
                double z = runner.z() + Math.sin(i * Math.PI / 6) * distance;
                if (Math.hypot(x, z) < EDGE && !BossMoves.isShaded(plan, x, y, z, 0.3)) nearest = distance;
            }
        }
        if (plan.move() != Move.EVERT) return nearest;
        return Math.min(nearest, BossMoves.clearing(plan, beat).distance(runner.x(), runner.z()));
    }

    /** Standing still is no answer, nor is hovering: whatever its body, its moves come down where the player is, or at least often enough. */
    @TestFactory
    Stream<DynamicTest> everyMoveComesDownOnThePlayer() {
        return ATTACKS.stream().map(move -> DynamicTest.dynamicTest(move.name(), () -> {
            for (Drift drift : Drift.values()) {
                Setting setting = new Setting(1, drift);
                long struck = LongStream.rangeClosed(1, 100).parallel().filter(seed -> strikesWhoStands(start(move, setting, seed), seed, 0)).count();
                assertTrue(struck >= 16, move + " of " + drift + " strikes only " + struck + " of 100 who stand still");
                long up = LongStream.rangeClosed(1, 100).parallel()
                    .filter(seed -> strikesWhoStands(inTheAir(start(move, setting, seed), seed), seed, 0)).count();
                assertTrue(up >= 16, move + " of " + drift + " strikes only " + up + " of 100 who hover");
            }
        }));
    }

    /** In the air a few blocks up or down are no way out, wherever it leans to, but going aside is. What is to be flown over is in {@link #aDiscIsFlownOver}. */
    @TestFactory
    Stream<DynamicTest> neitherUpNorDownIsAWayOut() {
        return ATTACKS.stream().filter(move -> !List.of(Move.SWEEP, Move.PRESS, Move.ECHO, Move.NULLIFY).contains(move))
            .map(move -> DynamicTest.dynamicTest(move.name(), () -> {
                for (int seed = 1; seed <= 100; seed++) {
                    Start start = inTheAir(start(move, new Setting(1, Drift.values()[seed % DRIFTS]), seed), seed);
                    boolean struck = strikesWhoStands(start, seed, 0);
                    for (double climbed : new double[] {-start.goal(), -1.5, 1.5, 6}) assertEquals(struck, strikesWhoStands(start, seed, climbed), "who goes " + climbed);
                }
            }));
    }

    @Test
    void aDiscIsFlownOver() {
        for (Move move : List.of(Move.SWEEP, Move.PRESS)) {
            for (int seed = 1; seed <= 40; seed++) {
                Start start = inTheAir(start(move, new Setting(1, Drift.WANDER), seed), seed);
                assertFalse(strikesWhoStands(start, seed, 6), move + " strikes who flies over it");
            }
        }
    }

    /**
     * Whoever never looks and only flies in circles, or to and fro, is struck by more than half of what it does. On the ground
     * running in circles is no better, and so the air is no hiding place.
     */
    @TestFactory
    Stream<DynamicTest> flyingAboutIsNoWayOut() {
        return Stream.of(0.49, 0.8).flatMap(speed -> Stream.of(6.0, 9.0).map(away ->
            DynamicTest.dynamicTest(speed * 20 + " blocks per second, " + away + " away", () -> {
                int struck = 0;
                int all = 0;
                for (int phase = 1; phase <= BossFight.LAST_PHASE; phase++) {
                    Recorder seen = new Recorder();
                    seen.phase = phase;
                    BossFight fight = new BossFight(phase, 5 + phase, Pose.standing(0, 0, 0), new BossAdaptation(Rules.DEFAULT, Setting.DEFAULT), Map.of(), WORK, seen);
                    Set<Plan> struckBy = Collections.newSetFromMap(new IdentityHashMap<>());
                    for (int tick = 1; tick < 1500; tick++) {
                        double angle = tick * speed / away;
                        Fighter fighter = new Fighter(SOMEONE, Math.cos(angle) * away, 12 + 3 * Math.sin(tick * 0.05), Math.sin(angle) * away);
                        int before = seen.hits.size();
                        fight.tick(List.of(fighter), fighter);
                        if (seen.hits.size() > before) struckBy.add(fight.plan());
                    }
                    all += (int) seen.moves.stream().filter(plan -> plan.move().isAttack()).count();
                    struck += struckBy.size();
                }
                assertTrue(struck > all * 0.5, "only " + struck + " of " + all + " moves strike");
            })));
    }

    /** Its other bodies come out of the first one and go back into it. */
    @TestFactory
    Stream<DynamicTest> itGrowsMoreBodiesInTheAir() {
        return Stream.of(Move.ROLL, Move.LOOP, Move.SWEEP, Move.CUT, Move.SLAM, Move.FLIP, Move.ARC, Move.PASS, Move.UNFOLD, Move.WRAP)
            .map(move -> DynamicTest.dynamicTest(move.name(), () -> {
                int more = 0;
                for (int seed = 1; seed <= 20; seed++) {
                    Start start = start(move, new Setting(seed % TEMPOS, Drift.values()[seed % DRIFTS]), seed);
                    Plan down = BossMoves.plan(start, seed);
                    Plan up = BossMoves.plan(inTheAir(start, seed), seed);
                    assertEquals(0, down.others(), "it has more than one body on the ground");
                    if (up.others() == 0) continue;
                    more++;
                    assertEquals(BossMoves.blocks(down, 0, true).size(), BossMoves.blocks(up, 0, true).size(), "they are there from the start");
                    assertTrue(mass(up) > 1.4 * mass(down), "nobody sees them");
                    assertEquals(BossMoves.blocks(down, down.move().beats(), true).size(), BossMoves.blocks(up, up.move().beats(), true).size(),
                        "they are still there in the end");
                }
                assertTrue(more >= 10, move + " has more bodies only " + more + " times of 20");
            }));
    }

    private static double mass(Plan plan) {
        return IntStream.range(0, 4 * plan.move().beats()).mapToLong(i -> BossMoves.blocks(plan, i / 4.0, true).size()).average().orElse(0);
    }

    /** {@code climbed} is how far they went up once its floor is where it stays. */
    private static boolean strikesWhoStands(Start start, long seed, double climbed) {
        Plan plan = BossMoves.plan(start, seed);
        Spot player = start.player();
        for (int tick = 0; tick < plan.ticks(); tick++) {
            int beat = tick / plan.beatTicks();
            if (plan.move() == Move.SINK && tick % plan.beatTicks() == 0 && beat < plan.move().strikeBeats()) plan.raise(beat, player.x(), start.goal(), player.z());
            if (new Contact(plan, tick).strikes(player.x(), start.goal() + (beat > 0 ? climbed : 0), player.z())) return true;
        }
        return false;
    }

    // The black ground is the ground that is struck

    /** Someone stands still at many places, or hovers at many heights. They are struck where it is black and nowhere else. */
    @TestFactory
    Stream<DynamicTest> onlyBlackGroundIsStruck() {
        return ATTACKS.stream().flatMap(move -> Stream.of(false, true).filter(up -> up && move == Move.SWEEP || move != Move.SWEEP && move != Move.PRESS)
            .map(up -> DynamicTest.dynamicTest(move.name() + (up ? " in the air" : ""), () -> {
                Count total = IntStream.range(0, DRIFTS * TEMPOS).filter(i -> move != Move.SWEEP || i / TEMPOS == Drift.RISE.ordinal()).parallel()
                    .mapToObj(i -> count(start(move, new Setting(i % TEMPOS, Drift.values()[i / TEMPOS]), i + 1), up, i + 1))
                    .reduce(new Count(0, 0, 0), Count::plus);
                assertEquals(0, total.struckOutside(), "places outside the black ground where it strikes");
                assertTrue(total.inside() > 0 && total.struckInside() > total.inside() * 0.9,
                    "only " + total.struckInside() + " of " + total.inside() + " black places are struck");
            })));
    }

    private record Count(int inside, int struckInside, int struckOutside) {
        Count plus(Count other) {
            return new Count(inside + other.inside, struckInside + other.struckInside, struckOutside + other.struckOutside);
        }
    }

    private static Count count(Start onGround, boolean up, long seed) {
        Start start = up ? inTheAir(onGround, seed) : onGround;
        Plan plan = BossMoves.plan(start, seed);
        // Any height near its floor, and now and then the ground far below.
        double y = up ? Math.max(0, seed % 5 == 0 ? 0 : start.goal() + (seed * 3 % 14 - 5) / 2.0) : 0;
        if (plan.move() == Move.SINK) IntStream.range(0, 3).forEach(beat -> plan.raise(beat, beat * 5 - 5, start.goal(), seed % 7 - 3));
        List<Contact> contacts = IntStream.range(0, plan.ticks()).mapToObj(tick -> new Contact(plan, tick)).toList();
        Count count = new Count(0, 0, 0);
        for (double x = -14; x <= 14; x += 0.7) {
            for (double z = -14; z <= 14; z += 0.7) {
                boolean inside = BossMoves.isShaded(plan, x, y, z, 0);
                // Whoever stands with a foot on the edge cannot complain.
                if (Math.hypot(x, z) > EDGE || !inside && BossMoves.isShaded(plan, x, y, z, 0.35)) continue;
                double px = x;
                double pz = z;
                boolean struck = contacts.stream().anyMatch(contact -> contact.strikes(px, y, pz));
                count = count.plus(new Count(inside ? 1 : 0, inside && struck ? 1 : 0, !inside && struck ? 1 : 0));
            }
        }
        return count;
    }

    /**
     * What goes over the whole ground is jumped over. For the sweep it is right to jump on the beat, for the ring when it
     * arrives, and either way being two ticks early or late does not matter.
     */
    @Test
    void jumpingLeavesTime() {
        for (Move move : List.of(Move.SWEEP, Move.PRESS)) {
            for (int i = 0; i < TEMPOS * DRIFTS; i++) {
                Setting setting = new Setting(i % TEMPOS, Drift.values()[i / TEMPOS]);
                for (double distance = 2.5; distance <= 7; distance++) {
                    Spot player = new Spot(0, distance);
                    long seed = i * 100 + (long) (distance * 2);
                    Plan plan = BossMoves.plan(start(move, bodyOf(move), setting, seed, Pose.standing(0, 0, 0), player, List.of()), seed);
                    String what = move + " " + setting + " at " + distance;
                    int beat = move.warningBeats() * plan.beatTicks();
                    int first = beat - 10;
                    while (first < plan.ticks() && isStruckWhenJumping(plan, player, first)) first++;
                    int last = first;
                    while (last < plan.ticks() && !isStruckWhenJumping(plan, player, last + 1)) last++;
                    assertTrue(last - first >= 4, what + " leaves only the ticks " + first + " to " + last + ", the beat is at " + beat);
                    if (move == Move.SWEEP) assertTrue(first <= beat - 2 && last >= beat + 2,
                        what + " is not on the beat: " + first + " to " + last + ", " + beat);
                }
            }
        }
    }

    /** Whoever does not jump is safe outside the circle on the ground, and it is not drawn wider than needed. */
    @Test
    void aCircleIsWhereTheBlowEnds() {
        for (Move move : Move.values()) {
            for (int i = 0; i < TEMPOS * DRIFTS; i++) {
                Setting setting = new Setting(i % TEMPOS, Drift.values()[i / TEMPOS]);
                Plan plan = BossMoves.plan(start(move, bodyOf(move), setting, i, Pose.standing(0, 0, 0), new Spot(0, 4), List.of()), i);
                BossMoves.Circle circle = BossMoves.circle(plan);
                assertEquals(plan.move() == Move.SWEEP || plan.move() == Move.PRESS, circle != null, plan.move() + "");
                if (circle == null) continue;
                String what = move + " " + setting + " within " + circle.radius();
                assertFalse(strikesAround(plan, circle, circle.radius() + 0.05), what + " strikes outside");
                assertTrue(strikesAround(plan, circle, circle.radius() - 1.5), what + " is drawn too wide");
            }
        }
    }

    private static boolean strikesAround(Plan plan, BossMoves.Circle circle, double distance) {
        for (int tick = 0; tick < plan.ticks(); tick++) {
            Contact contact = new Contact(plan, tick);
            for (double angle = 0; angle < Math.PI * 2; angle += 0.05) {
                if (contact.strikes(circle.middle().x() + Math.sin(angle) * distance, 0, circle.middle().z() + Math.cos(angle) * distance)) return true;
            }
        }
        return false;
    }

    private static boolean isStruckWhenJumping(Plan plan, Spot player, int jumpTick) {
        Runner runner = Runner.at(player.x(), 0, player.z());
        for (int tick = 0; tick < plan.ticks(); tick++) {
            runner = runner.step(plan, (double) tick / plan.beatTicks(), List.of(), 0, 0, tick == jumpTick, 1);
            if (new Contact(plan, tick).strikes(runner.x(), runner.y(), runner.z())) return true;
        }
        return false;
    }

    // The body

    /** Server and client work out the same from the same start and seed. */
    @Test
    void aPlanIsRepeatable() {
        for (Move move : Move.values()) {
            Start start = start(move, new Setting(1, Drift.SPRAWL), 5);
            for (double beat = 0; beat < move.beats(); beat += 0.3) {
                assertEquals(BossMoves.blocks(BossMoves.plan(start, 9), beat, true), BossMoves.blocks(BossMoves.plan(start, 9), beat, true));
            }
        }
    }

    /** The joint is the one block that all bodies share. It is never missing while there is a body. */
    @Test
    void everyBodyHasOneJoint() {
        for (Move move : Move.values()) {
            for (int body : move == Move.SHIFT ? new int[] {1, 2, 3} : new int[] {bodyOf(move)}) {
                Start start = start(move, Setting.DEFAULT, 2);
                Plan plan = BossMoves.plan(start(move, body, start.setting(), 2, start.from(), start.player(), start.trail()), 2);
                // What someone has built has none: there is no mistake in it.
                double end = move == Move.SCATTER ? 0.5 : move.beats();
                for (double beat = 0; beat < end; beat += 0.05) {
                    List<Block> blocks = BossMoves.blocks(plan, beat, false);
                    long joints = blocks.stream().filter(block -> block.look() == Look.JOINT).count();
                    assertEquals(blocks.isEmpty() ? 0 : 1, joints, move + " with body " + body + " at beat " + beat);
                }
            }
        }
    }

    /** Pure disorder: of hundreds of bodies no two are alike, nor are the bodies before and after a step. */
    @Test
    void noTwoBodiesAreAlike() {
        Random random = new Random(3);
        for (int phase = 1; phase <= BossFight.LAST_PHASE; phase++) {
            Set<Set<List<Double>>> seen = new HashSet<>();
            for (int i = 0; i < 300; i++) {
                Shape shape = Shape.random(Drift.values()[i % DRIFTS], random);
                Set<List<Double>> places = places(shape, phase);
                assertTrue(seen.add(places), "a body comes twice");
                Set<List<Double>> twisted = places(shape.twisted(random), phase);
                assertNotEquals(places, twisted, "a step changes nothing");
            }
        }
    }

    private static Set<List<Double>> places(Shape shape, int phase) {
        return BossBody.of(shape).cells(phase).stream().map(cell -> List.of(cell.u(), cell.y(), cell.n())).collect(Collectors.toSet());
    }

    /** A body never gets so large that it does not fit the arena, or takes too long to draw, nor so small that it is no longer there. */
    @Test
    void bodiesStayWithinBounds() {
        Random random = new Random(4);
        for (int i = 0; i < 1000; i++) {
            Shape shape = Shape.random(Drift.values()[i % DRIFTS], random);
            for (int phase = 1; phase <= BossFight.LAST_PHASE; phase++) {
                List<Cell> cells = BossBody.of(shape).cells(phase);
                assertTrue(cells.size() >= 60 && cells.size() <= 450, shape + " has " + cells.size() + " blocks in phase " + phase);
                for (Cell cell : cells) assertTrue(cell.y() > 0 && cell.y() < 24 && Math.abs(cell.u()) < 18 && Math.abs(cell.n()) < 12,
                    shape + " has a block at " + cell);
            }
        }
    }

    /** What the boss makes of its opponent can be seen, although every body is random. */
    @Test
    void whereItLeansToShows() {
        Map<Drift, double[]> means = new EnumMap<>(Drift.class);
        for (Drift drift : Drift.values()) {
            double[] mean = new double[3];
            for (int i = 0; i < 200; i++) {
                List<Cell> cells = BossBody.of(Shape.random(drift, new Random(i))).cells(2);
                Set<List<Double>> places = cells.stream().map(cell -> List.of(cell.u(), cell.y())).collect(Collectors.toSet());
                double middle = cells.stream().mapToDouble(Cell::u).average().orElseThrow();
                mean[0] += cells.stream().mapToDouble(Cell::y).max().orElseThrow() / 200;
                mean[1] += Math.sqrt(cells.stream().mapToDouble(cell -> Math.pow(cell.u() - middle, 2)).average().orElseThrow())
                    / cells.stream().mapToDouble(Cell::y).max().orElseThrow() / 200;
                // Blocks with no more than one neighbour are the ends of spikes.
                mean[2] += cells.stream().filter(cell -> Stream.of(new int[] {1, 0}, new int[] {-1, 0}, new int[] {0, 1}, new int[] {0, -1})
                    .filter(side -> places.contains(List.of(cell.u() + side[0], cell.y() + side[1]))).count() <= 1).count() / 200.0;
            }
            means.put(drift, mean);
        }
        for (Drift drift : Drift.values()) {
            String all = means.entrySet().stream().map(entry -> entry.getKey() + " " + Arrays.toString(entry.getValue())).toList().toString();
            if (drift != Drift.REACH && drift != Drift.RISE) assertTrue(means.get(Drift.REACH)[0] > means.get(drift)[0] + 2, "tallest: " + all);
            if (drift != Drift.REACH && drift != Drift.RISE) assertTrue(means.get(Drift.RISE)[0] > means.get(drift)[0] + 2, "tallest: " + all);
            if (drift != Drift.RISE) assertTrue(means.get(Drift.RISE)[1] < means.get(drift)[1] / 1.5, "narrowest: " + all);
            if (drift != Drift.SPRAWL) assertTrue(means.get(Drift.SPRAWL)[0] < means.get(drift)[0] - 2, "lowest: " + all);
            if (drift != Drift.SPRAWL) assertTrue(means.get(Drift.SPRAWL)[1] > means.get(drift)[1] * 1.5, "widest: " + all);
            if (drift != Drift.CLUMP) assertTrue(means.get(Drift.CLUMP)[2] < means.get(drift)[2] - 2, "smoothest: " + all);
            if (drift != Drift.BRISTLE && drift != Drift.REACH) assertTrue(means.get(Drift.BRISTLE)[2] > means.get(drift)[2] + 3, "most spikes: " + all);
        }
    }

    /**
     * Eight cubes of four blocks each that lie side by side, in many different ways: no two blocks in one place, and the lowest
     * ones on the ground.
     */
    @Test
    void theNetDoesNotOverlap() {
        Set<List<Long>> ways = new HashSet<>();
        for (int seed = 1; seed <= 40; seed++) {
            Plan plan = BossMoves.plan(start(Move.UNFOLD, Setting.DEFAULT, seed), seed);
            List<Block> net = BossMoves.blocks(plan, 5, false).stream().filter(block -> block.look() != Look.JOINT).toList();
            assertEquals(8 * 32, net.size());
            assertEquals(0, net.stream().mapToDouble(block -> block.y() - block.sizeY() / 2).min().orElseThrow(), 0.05);
            for (int i = 0; i < net.size(); i++) {
                for (int j = 0; j < i; j++) {
                    // Blocks side by side are a block apart, also when the net lies askew.
                    Block a = net.get(i);
                    Block b = net.get(j);
                    double apart = Math.sqrt(Math.pow(a.x() - b.x(), 2) + Math.pow(a.y() - b.y(), 2) + Math.pow(a.z() - b.z(), 2));
                    assertTrue(apart > 0.95, a + " and " + b);
                }
            }
            // How far apart its blocks are does not depend on where it lies.
            Block first = net.get(0);
            ways.add(net.stream().map(block -> Math.round(Math.hypot(Math.hypot(block.x() - first.x(), block.y() - first.y()), block.z() - first.z()) * 8))
                .sorted().toList());
        }
        assertTrue(ways.size() > 20, "only " + ways.size() + " ways to unfold");
    }

    /** A block with the directions of its three axes and how far it reaches along each. */
    private record Box(double[] middle, double[][] axes, double[] reach) {
        static Box of(Block block) {
            double x = block.turn().x();
            double y = block.turn().y();
            double z = block.turn().z();
            double w = block.turn().w();
            return new Box(new double[] {block.x(), block.y(), block.z()}, new double[][] {
                {1 - 2 * (y * y + z * z), 2 * (x * y + z * w), 2 * (x * z - y * w)},
                {2 * (x * y - z * w), 1 - 2 * (x * x + z * z), 2 * (y * z + x * w)},
                {2 * (x * z + y * w), 2 * (y * z - x * w), 1 - 2 * (x * x + y * y)},
            }, new double[] {block.sizeX() / 2, block.sizeY() / 2, block.sizeZ() / 2});
        }

        boolean contains(double[] point) {
            return IntStream.range(0, 3).allMatch(axis -> Math.abs(along(point, axis)) < reach[axis]);
        }

        /** Where a point lies along one of the axes, as seen from the middle. */
        double along(double[] point, int axis) {
            return (point[0] - middle[0]) * axes[axis][0] + (point[1] - middle[1]) * axes[axis][1] + (point[2] - middle[2]) * axes[axis][2];
        }

        double[] point(double a, double b, double c) {
            double[] result = new double[3];
            for (int i = 0; i < 3; i++) result[i] = middle[i] + axes[0][i] * a + axes[1][i] * b + axes[2][i] * c;
            return result;
        }

        /** Whether one of its faces lies in the same plane as one of another block, over a part that nothing hides. */
        boolean flickersWith(Box other, List<Box> all) {
            for (int axis = 0; axis < 3; axis++) {
                for (int side = -1; side <= 1; side += 2) {
                    double[] face = new double[3];
                    face[axis] = side * reach[axis];
                    double[] middleOfFace = point(face[0], face[1], face[2]);
                    for (int i = 0; i < 3; i++) {
                        double same = axes[axis][0] * other.axes[i][0] + axes[axis][1] * other.axes[i][1] + axes[axis][2] * other.axes[i][2];
                        double apart = side * Math.signum(same) * other.along(middleOfFace, i) - other.reach[i];
                        if (Math.abs(same) > 0.9999 && Math.abs(apart) < FLUSH && isSharedInSight(other, all, axis, side, i)) return true;
                    }
                }
            }
            return false;
        }

        private boolean isSharedInSight(Box other, List<Box> all, int axis, int side, int otherAxis) {
            int shared = 0;
            for (int i = 0; i < 81; i++) {
                double[] at = new double[3];
                at[axis] = side * reach[axis];
                at[(axis + 1) % 3] = (i % 9 - 4) * 0.23 * reach[(axis + 1) % 3];
                at[(axis + 2) % 3] = (i / 9 - 4) * 0.23 * reach[(axis + 2) % 3];
                double[] point = point(at[0], at[1], at[2]);
                boolean within = IntStream.range(0, 3).allMatch(k -> k == otherAxis || Math.abs(other.along(point, k)) < other.reach[k] - 0.01);
                if (!within) continue;
                at[axis] += side * 0.006;
                double[] before = point(at[0], at[1], at[2]);
                if (before[1] > 0 && all.stream().noneMatch(box -> box != this && box != other && box.contains(before))) shared++;
            }
            return shared > 3;
        }
    }

    /** Faces that are closer than this cannot be told apart from far away, and flicker. */
    private static final double FLUSH = 0.004;

    private static int flickering(List<Block> blocks) {
        List<Box> boxes = blocks.stream().map(Box::of).toList();
        int count = 0;
        for (int i = 0; i < boxes.size(); i++) {
            for (int j = 0; j < i; j++) {
                double[] a = boxes.get(i).middle();
                double[] b = boxes.get(j).middle();
                if (Math.abs(a[0] - b[0]) < 1.9 && Math.abs(a[1] - b[1]) < 1.9 && Math.abs(a[2] - b[2]) < 1.9
                    && boxes.get(i).flickersWith(boxes.get(j), boxes)) count++;
            }
        }
        return count;
    }

    /** A body that stands there, on its own or as the folded net, shows no two faces in the same plane. */
    @Test
    void aBodyAtRestDoesNotFlicker() {
        LongStream.rangeClosed(1, 600).parallel().forEach(seed -> {
            Setting setting = new Setting(0, Drift.values()[(int) seed % DRIFTS]);
            for (int phase = 1; phase <= BossFight.LAST_PHASE; phase++) {
                Plan plan = BossMoves.plan(start(Move.REST, phase, setting, seed, Pose.standing(1.3, 0.7, seed * 0.7), new Spot(2, 6), trail()), seed);
                assertEquals(0, flickering(BossMoves.blocks(plan, 1, false)), "start " + seed + " in phase " + phase);
            }
            if (seed > 100) return;
            Plan net = BossMoves.plan(start(Move.UNFOLD, setting, seed), seed);
            assertEquals(0, flickering(BossMoves.blocks(net, 2.2, false)), "folded net " + seed);
            assertEquals(0, flickering(BossMoves.blocks(net, 5, false)), "net " + seed);
        });
    }

    /** While it moves, blocks slip past each other all the time, but only here and there two faces are in the same plane for a moment. */
    @TestFactory
    Stream<DynamicTest> movesHardlyFlicker() {
        return Stream.of(Move.values()).map(move -> DynamicTest.dynamicTest(move.name(), () -> {
            double mean = IntStream.range(0, 10).parallel().mapToDouble(i -> {
                Setting setting = new Setting(i % TEMPOS, Drift.values()[i % DRIFTS]);
                Plan plan = BossMoves.plan(start(move, setting, i + 1), i + 1);
                return IntStream.range(0, 16).map(part -> flickering(BossMoves.blocks(plan, move.beats() * (part + 0.4) / 16, true)))
                    .average().orElseThrow();
            }).average().orElseThrow();
            assertTrue(mean < 4, mean + " pairs of faces flicker at a time");
        }));
    }

    private static List<Footprint> trail() {
        return IntStream.range(0, 50).mapToObj(i -> new Footprint(i * 0.1, 0, 5)).toList();
    }

    /** However crooked the hypercube is, whoever stays over the middle of its ground is never struck, at any height. */
    @Test
    void theClearingStaysFree() {
        LongStream.rangeClosed(1, 120).parallel().forEach(seed -> {
            Plan plan = BossMoves.plan(start(Move.EVERT, new Setting((int) seed % TEMPOS, Drift.WANDER), seed), seed);
            Spot from = BossMoves.clearing(plan, 0);
            Spot to = BossMoves.clearing(plan, 6);
            double way = from.distance(to.x(), to.z());
            double dx = (to.x() - from.x()) / way;
            double dz = (to.z() - from.z()) / way;
            for (int tick = 0; tick < plan.ticks(); tick++) {
                Contact contact = new Contact(plan, tick);
                Spot middle = BossMoves.clearing(plan, (double) tick / plan.beatTicks());
                for (double along : new double[] {-1, 0, 1}) {
                    for (double aside : new double[] {-1, 0, 1}) {
                        double x = middle.x() + along * dx + aside * dz;
                        double z = middle.z() + along * dz - aside * dx;
                        for (double y : new double[] {0, 2.5, 7}) {
                            assertFalse(contact.strikes(x, y, z), "seed " + seed + " at tick " + tick + ", " + along + " " + aside + ", height " + y);
                        }
                    }
                }
            }
        });
    }

    // A whole fight

    private static final class Recorder implements BossFight.Listener {
        private final List<Plan> moves = new ArrayList<>();
        private final List<Integer> beats = new ArrayList<>();
        private final List<Move> hits = new ArrayList<>();
        private final List<Damage> damages = new ArrayList<>();
        private final List<Lesson> lessons = new ArrayList<>();
        private final Map<Plan, Map<Integer, Double>> aims = new IdentityHashMap<>();
        private int phase = 1;

        @Override
        public void aimed(Plan plan, int beat) {
            aims.computeIfAbsent(plan, key -> new TreeMap<>()).put(beat, plan.goal());
        }

        @Override
        public void moveStarted(Plan plan) {
            moves.add(plan);
            beats.add(0);
        }

        @Override
        public void beat(Plan plan, int beat) {
            assertEquals(beats.get(beats.size() - 1), beat, "a beat is missing or comes twice");
            beats.set(beats.size() - 1, beat + 1);
        }

        @Override
        public void hit(UUID fighter, Plan plan, Spot source, Damage damage) {
            hits.add(plan.move());
            damages.add(damage);
        }

        @Override
        public void phaseStarted(int phase) {
            assertEquals(++this.phase, phase);
        }

        @Override
        public void learned(Lesson lesson) {
            lessons.add(lesson);
        }
    }

    private static final UUID SOMEONE = new UUID(0, 1);

    /** Someone who only stands still sees every phase once, is struck by most moves, and never twice by the same one. */
    @Test
    void aFightGoesThroughAllPhases() {
        Recorder seen = new Recorder();
        Map<Move, Damage> damages = Map.of(Move.LOOP, Damage.parse("5+35%"));
        BossFight fight = new BossFight(1, 4, Pose.standing(0, 0, 0), new BossAdaptation(Rules.DEFAULT, Setting.DEFAULT), damages, WORK, seen);
        fight.rise();
        Fighter fighter = new Fighter(SOMEONE, 0, 0, 5);
        int ticks = 0;
        while (!fight.isOver()) {
            fight.tick(List.of(fighter), fighter);
            if (++ticks % 1500 == 0) fight.phaseCleared();
            assertTrue(ticks < 20000, "it never ends");
        }
        List<Move> moves = seen.moves.stream().map(Plan::move).toList();
        assertEquals(Move.RISE, moves.get(0));
        assertEquals(Move.SCATTER, moves.get(moves.size() - 1));
        assertEquals(3, moves.stream().filter(move -> move == Move.SHIFT).count());
        assertEquals(Move.SHIFT, moves.get(moves.indexOf(Move.NULLIFY) + 1), "the world goes dark before the last body");
        assertEquals(EnumSet.allOf(Move.class), EnumSet.copyOf(moves), "a move never comes");
        for (Plan plan : seen.moves) {
            boolean attack = plan.move().isAttack() && plan.move() != Move.NULLIFY;
            if (attack) assertEquals(bodyOf(plan.move()), bodyOfPlan(seen.moves, plan), plan.move() + " in the wrong phase");
        }
        List<Move> attacks = moves.stream().filter(Move::isAttack).toList();
        for (int i = 1; i < attacks.size(); i++) assertNotEquals(attacks.get(i - 1), attacks.get(i), "the same move twice in a row");
        for (int i = 0; i < seen.moves.size(); i++) assertEquals(seen.moves.get(i).move().beats(), seen.beats.get(i));
        // Between two attacks it always takes another body.
        List<Shape> shapes = seen.moves.stream().filter(plan -> plan.move().isAttack()).map(Plan::shape).toList();
        for (int i = 1; i < shapes.size(); i++) {
            if (attacks.get(i) != Move.NULLIFY && attacks.get(i - 1) != Move.NULLIFY)
                assertNotEquals(shapes.get(i - 1), shapes.get(i), "the same body twice");
        }
        assertTrue(seen.hits.size() > attacks.size() / 2 && seen.hits.size() <= attacks.size(), seen.hits.size() + " hits by " + attacks.size() + " moves");
        for (int i = 0; i < seen.hits.size(); i++) {
            assertEquals(seen.hits.get(i) == Move.LOOP ? "5+35%" : "0+100%", seen.damages.get(i).toString());
        }
    }

    private static int bodyOfPlan(List<Plan> plans, Plan plan) {
        return 1 + (int) plans.subList(0, plans.indexOf(plan)).stream().filter(earlier -> earlier.move() == Move.SHIFT).count();
    }

    /** The client gets no more than the start, the seed and the mounds of a move, and has to show the same. */
    @Test
    void aMoveCanBeWorkedOutAgain() {
        Recorder seen = new Recorder();
        BossFight fight = new BossFight(1, 6, Pose.standing(0, 0, 0), new BossAdaptation(Rules.DEFAULT, Setting.DEFAULT), Map.of(), WORK, seen);
        for (int tick = 1; !fight.isOver(); tick++) {
            Fighter fighter = new Fighter(SOMEONE, Math.cos(tick * 0.02) * 14, tick / 400 % 2 * (8 + 3 * Math.sin(tick * 0.1)), Math.sin(tick * 0.02) * 14);
            fight.tick(List.of(fighter), fighter);
            if (tick % 1500 == 0) fight.phaseCleared();
        }
        Set<Move> replaced = EnumSet.noneOf(Move.class);
        for (Plan plan : seen.moves) {
            Plan again = BossMoves.plan(plan.start(), plan.seed());
            seen.aims.getOrDefault(plan, Map.of()).forEach(again::aim);
            plan.mounds().forEach(mound -> again.raise(mound.beat(), mound.x(), mound.y(), mound.z()));
            assertEquals(plan.move(), again.move());
            assertEquals(plan.mounds(), again.mounds());
            if (plan.start().move() != plan.move()) replaced.add(plan.start().move());
            for (double beat = 0; beat <= plan.move().beats(); beat += 0.35) {
                assertEquals(BossMoves.blocks(plan, beat, true), BossMoves.blocks(again, beat, true), plan.move() + " looks different at " + beat);
                assertEquals(plan.foot(beat), again.foot(beat));
            }
        }
        assertTrue(seen.aims.values().stream().anyMatch(aims -> aims.size() > 2), "it never followed someone up or down");
        assertFalse(replaced.isEmpty(), "no move had to turn into another one, so this shows nothing about them");
    }

    /** After the world was loaded it counts in and goes on in the phase it was in. */
    @Test
    void aFightGoesOnInItsPhase() {
        for (int phase = 1; phase <= BossFight.LAST_PHASE; phase++) {
            Recorder seen = new Recorder();
            seen.phase = phase;
            BossAdaptation adaptation = new BossAdaptation(Rules.DEFAULT, new Setting(2, Drift.CLUMP));
            BossFight fight = new BossFight(phase, 3, Pose.standing(0, 0, 0), adaptation, Map.of(), WORK, seen);
            Fighter fighter = new Fighter(SOMEONE, 0, 0, 5);
            assertTrue(fight.isMoveOver());
            for (int tick = 0; tick < 1000; tick++) fight.tick(List.of(fighter), fighter);
            assertEquals(phase, fight.phase());
            assertEquals(Move.COUNT_IN, seen.moves.get(0).move());
            assertEquals(new Setting(2, Drift.CLUMP), seen.moves.get(0).setting());
            for (Plan plan : seen.moves) if (plan.move().isAttack()) assertEquals(phase, bodyOf(plan.move()), plan.move() + " in the wrong phase");
            fight.phaseCleared();
            while (seen.phase == phase && !fight.isOver()) fight.tick(List.of(fighter), fighter);
            assertEquals(Math.min(phase + 1, BossFight.LAST_PHASE), fight.phase());
        }
        BossAdaptation adaptation = new BossAdaptation(Rules.DEFAULT, Setting.DEFAULT);
        assertThrows(IllegalArgumentException.class, () -> new BossFight(5, 3, Pose.standing(0, 0, 0), adaptation, Map.of(), WORK, new Recorder()));
    }

    /** Where it stands when a move ends is where the next one starts, and it never leaves the arena. */
    @Test
    void itMovesWithoutJumps() {
        Recorder seen = new Recorder();
        BossFight fight = new BossFight(1, 8, Pose.standing(0, 0, 0), new BossAdaptation(Rules.DEFAULT, new Setting(3, Drift.REACH)), Map.of(), WORK, seen);
        for (int tick = 1; !fight.isOver(); tick++) {
            Fighter fighter = new Fighter(SOMEONE, Math.cos(tick * 0.03) * 12, 0, Math.sin(tick * 0.03) * 12);
            fight.tick(List.of(fighter), fighter);
            if (tick % 2000 == 0) fight.phaseCleared();
        }
        for (int i = 1; i < seen.moves.size(); i++) {
            Shape shapeAfter = seen.moves.get(i - 1).next();
            Pose before = seen.moves.get(i - 1).after();
            Pose from = seen.moves.get(i).from();
            assertEquals(before, from);
            assertEquals(shapeAfter, seen.moves.get(i).shape(), "the body jumps");
            assertTrue(Math.hypot(from.x(), from.z()) <= BossMoves.ARENA, seen.moves.get(i - 1).move() + " ends outside at " + from);
        }
    }

    /** Its floor rises to whoever stays in the air and is where they are in time, without a jump from one move to the next. It rests on the ground. */
    @Test
    void itFollowsIntoTheAir() {
        for (Drift drift : Drift.values()) {
            Recorder seen = new Recorder();
            Map<Plan, Double> goals = new IdentityHashMap<>();
            BossAdaptation adaptation = new BossAdaptation(new Rules(false, false, 4, 0.4, 0.15, 1, 0.2, 0.4, 0.5, 0.28, 0.5, 0.35), new Setting(1, drift));
            BossFight fight = new BossFight(1, 8, Pose.standing(0, 0, 0), adaptation, Map.of(), WORK, seen);
            for (int tick = 1; !fight.isOver(); tick++) {
                double y = 15 + Math.sin(tick * 0.01) * 12;
                Fighter fighter = new Fighter(SOMEONE, Math.cos(tick * 0.03) * 8, y, Math.sin(tick * 0.03) * 8);
                fight.tick(List.of(fighter), fighter);
                if (fight.moveTick() == fight.plan().beatTicks() * fight.plan().lastAim() + 1) goals.put(fight.plan(), y);
                if (tick % 1500 == 0) fight.phaseCleared();
            }
            for (int i = 1; i < seen.moves.size(); i++) {
                Plan plan = seen.moves.get(i);
                Plan before = seen.moves.get(i - 1);
                assertEquals(before.floor(before.move().beats()), plan.floor(0), 1e-9, before.move() + " to " + plan.move() + " jumps");
                double floor = plan.floor(plan.lastAim() + 1);
                if (plan.move() == Move.REST || plan.move() == Move.NULLIFY || plan.move() == Move.SCATTER) assertEquals(0, floor, plan.move() + " is not on the ground");
                if (!plan.move().isAttack() || plan.move() == Move.NULLIFY || i < 2) continue;
                double above = goals.get(plan) - floor;
                assertTrue(above > -0.6 && above < (plan.move() == Move.SPIKE ? 20 : 5), plan.move() + " is at " + floor + " and they are " + above + " above it");
                assertEquals(floor, plan.floor(plan.move().beats()), "it goes on following");
            }
        }
    }

    /** One in the air and one on the ground: never more than two moves in a row are for the one up there. */
    @Test
    void itComesDownToThoseOnTheGround() {
        Recorder seen = new Recorder();
        BossFight fight = new BossFight(1, 3, Pose.standing(0, 0, 0), new BossAdaptation(Rules.DEFAULT, Setting.DEFAULT), Map.of(), WORK, seen);
        Fighter up = new Fighter(SOMEONE, 4, 18, 0);
        Fighter down = new Fighter(new UUID(0, 2), -5, 0, 0);
        for (int tick = 1; tick < 4000; tick++) {
            fight.tick(List.of(up, down), up);
            if (tick % 1200 == 0) fight.phaseCleared();
        }
        int inARow = 0;
        int all = 0;
        for (Plan plan : seen.moves) {
            // It also comes down to rest.
            if (plan.move() == Move.REST || plan.move() == Move.NULLIFY) inARow = 0;
            if (!plan.move().isAttack() || plan.move() == Move.NULLIFY) continue;
            inARow = plan.goal() > 0 ? inARow + 1 : 0;
            if (inARow > 0) all++;
            assertTrue(inARow <= 2, "it stays up");
        }
        assertTrue(all > 5, "it hardly ever goes up");
    }

    /** Someone who jumps, however often, is on the ground. */
    @Test
    void jumpingIsNotFlying() {
        Recorder seen = new Recorder();
        BossFight fight = new BossFight(1, 3, Pose.standing(0, 0, 0), new BossAdaptation(Rules.DEFAULT, Setting.DEFAULT), Map.of(), WORK, seen);
        for (int tick = 1; tick < 3000; tick++) {
            // A jump and a half, as with a jump boost.
            Fighter fighter = new Fighter(SOMEONE, 0, Math.max(0, 2.2 * Math.sin(tick * Math.PI / 15)), 5);
            fight.tick(List.of(fighter), fighter);
        }
        for (Plan plan : seen.moves) assertEquals(0, plan.goal(), plan.move() + " goes up");
    }

    /** In the end it becomes what someone has built, without anything else, and holds still for four beats. */
    @Test
    void inTheEndItGetsItRight() {
        for (int seed = 1; seed <= 20; seed++) {
            Plan plan = BossMoves.plan(start(Move.SCATTER, 3, new Setting(1, Drift.values()[seed % DRIFTS]), seed, Pose.standing(1, 2, seed), new Spot(0, 6), List.of()), seed);
            List<Block> work = BossMoves.blocks(plan, 3, true);
            assertEquals(Set.of(Look.PLANKS, Look.MAGMA), work.stream().map(Block::look).collect(Collectors.toSet()));
            for (double beat = 3; beat <= 7; beat += 0.25) assertEquals(work, BossMoves.blocks(plan, beat, true), "it does not hold still");
            assertEquals(0, flickering(work));
            assertTrue(work.stream().mapToDouble(Block::y).max().orElseThrow() > 14, "it is not larger");
            assertTrue(BossMoves.blocks(plan, 11.9, true).size() < work.size());
        }
    }

    /** Most of its blocks are of the element it leans to, and hardly any other body has those. */
    @Test
    void itsElementShows() {
        for (Drift drift : Drift.values()) {
            for (Drift other : Drift.values()) {
                if (drift == Drift.WANDER) continue;
                Set<Look> own = Set.copyOf(elementOf(drift));
                List<Look> looks = IntStream.range(0, 100).boxed()
                    .flatMap(seed -> BossBody.of(Shape.random(other, new Random(seed))).cells(3).stream().map(Cell::look)).toList();
                double part = (double) looks.stream().filter(own::contains).count() / looks.size();
                assertTrue(drift == other ? part > 0.5 : part < 0.35, own + " are " + part + " of " + other);
            }
        }
    }

    private static List<Look> elementOf(Drift drift) {
        return switch (drift) {
            case WANDER -> List.of();
            case REACH -> List.of(Look.LOG, Look.PLANKS, Look.LEAVES);
            case BRISTLE -> List.of(Look.IRON, Look.CUT_STONE);
            case SPRAWL -> List.of(Look.ICE, Look.PRISMARINE);
            case CLUMP -> List.of(Look.DIRT, Look.TERRACOTTA);
            case RISE -> List.of(Look.BRICKS, Look.MAGMA);
        };
    }

    /** Deep ground slows down, but not while the ground rises: nobody could run from that. */
    @Test
    void deepGroundEndsWhenItSinks() {
        Recorder seen = new Recorder();
        BossFight fight = new BossFight(1, 1, Pose.standing(0, 0, 0), new BossAdaptation(Rules.DEFAULT, Setting.DEFAULT), Map.of(), WORK, seen);
        Fighter fighter = new Fighter(SOMEONE, 0, 0, 5);
        double slowest = 1;
        int sinkingTicks = 0;
        for (int tick = 1; tick < 12000; tick++) {
            fight.tick(List.of(fighter), fighter);
            if (tick == 300 || tick == 600) fight.phaseCleared();
            double stride = fight.strideAt(fighter.x(), fighter.z());
            slowest = Math.min(slowest, stride);
            sinkingTicks = fight.plan().move() == Move.SINK ? sinkingTicks + 1 : 0;
            if (sinkingTicks > REACTION_TICKS) assertEquals(1, stride, "the ground is still deep");
        }
        assertEquals(3, fight.phase());
        assertTrue(slowest < 0.7, "the ground never gets deep");
    }

    // Learning

    /** Where someone who fights in a certain way is, given where the boss is. */
    private interface Style {
        Fighter at(int tick, Spot boss);
    }

    /** It leans elsewhere while the first phase still goes on, and to another side for everybody. Below the ground nothing strikes. */
    @Test
    void itLeansToWhatAnswers() {
        assertEquals(Drift.CLUMP, driftAgainst((tick, boss) -> new Fighter(SOMEONE, 6, 0, 0)), "takes every blow");
        assertEquals(Drift.BRISTLE, driftAgainst((tick, boss) -> new Fighter(SOMEONE, boss.x() + 3, -2.5, boss.z())), "blow upon blow");
        assertEquals(Drift.SPRAWL, driftAgainst((tick, boss) ->
            new Fighter(SOMEONE, boss.x() + Math.cos(tick * 0.04) * 6, -2.5, boss.z() + Math.sin(tick * 0.04) * 6)), "always running");
        assertEquals(Drift.REACH, driftAgainst((tick, boss) -> {
            double distance = Math.max(0.1, Math.hypot(boss.x(), boss.z()));
            return new Fighter(SOMEONE, -boss.x() / distance * 13, -2.5, -boss.z() / distance * 13);
        }), "always far away");
        assertEquals(Drift.RISE, driftAgainst((tick, boss) ->
            new Fighter(SOMEONE, Math.cos(tick * 0.09) * 9, 14 + Math.sin(tick * 0.17) * 5, Math.sin(tick * 0.09) * 9)), "always in the air");
    }

    private static Drift driftAgainst(Style style) {
        Recorder seen = new Recorder();
        BossAdaptation adaptation = new BossAdaptation(Rules.DEFAULT, Setting.DEFAULT);
        BossFight fight = new BossFight(1, 2, Pose.standing(0, 0, 1), adaptation, Map.of(), WORK, seen);
        for (int tick = 0; tick < 800; tick++) {
            Spot boss = fight.plan() == null ? new Spot(0, 0) : fight.plan().foot(fight.beat());
            Fighter fighter = style.at(tick, boss);
            fight.tick(List.of(fighter), fighter);
            if (tick % 20 == 0) fight.struckBy(SOMEONE);
        }
        assertEquals(1, fight.phase());
        assertTrue(seen.moves.stream().anyMatch(plan -> plan.move() == Move.RESHAPE), "nobody sees it change");
        return adaptation.setting().drift();
    }

    @Test
    void itAdaptsToTheFighter() {
        Setting plain = new Setting(1, Drift.WANDER);
        assertEquals(plain, lesson(plain, 5, 1, 0, 0.2, 0.1, 0.3, 0), "nothing stands out");
        assertEquals(new Setting(2, Drift.WANDER), lesson(plain, 5, 0, 1.2, 0.2, 0.1, 0.3, 0), "never struck and early");
        assertEquals(plain, lesson(plain, 5, 0, 0.8, 0.2, 0.1, 0.3, 0), "never struck but in the nick of time");
        assertEquals(new Setting(0, Drift.WANDER), lesson(plain, 5, 2, 1.2, 0.2, 0.1, 0.3, 0), "often struck");
        assertEquals(new Setting(0, Drift.CLUMP), lesson(plain, 5, 3, 1.2, 0.2, 0.1, 0.3, 0), "struck by most");
        assertEquals(new Setting(1, Drift.SPRAWL), lesson(plain, 5, 1, 0, 0.6, 0.1, 0.3, 0), "fast");
        assertEquals(new Setting(1, Drift.REACH), lesson(plain, 5, 1, 0, 0.2, 0.4, 0.3, 0), "far away");
        assertEquals(new Setting(1, Drift.REACH), lesson(plain, 5, 1, 0, 0.2, 0.1, 0.3, 0.8), "shoots");
        assertEquals(new Setting(1, Drift.BRISTLE), lesson(plain, 5, 1, 0, 0.2, 0, 0.8, 0), "blow upon blow");
        assertEquals(new Setting(1, Drift.SPRAWL), lesson(plain, 5, 1, 0, 0.9, 0, 0.8, 0), "blow upon blow, but above all fast");
        assertEquals(plain, lesson(plain, 3, 3, 0, 1, 1, 0, 1), "too few moves to tell");
        assertEquals(new Setting(1, Drift.BRISTLE), lesson(new Setting(1, Drift.BRISTLE), 5, 1, 0, 0.2, 0.1, 0.3, 0), "it goes back without a reason");
        assertEquals(new Setting(3, Drift.WANDER), lesson(new Setting(3, Drift.WANDER), 5, 0, 2, 0.2, 0.1, 0.3, 0), "there is nothing above the last step");
        assertEquals(new Setting(0, Drift.CLUMP), lesson(new Setting(0, Drift.CLUMP), 5, 5, 0, 0, 0, 0, 0), "there is nothing below the first step");
        assertEquals(new Setting(1, Drift.RISE), lesson(plain, 1, 1, 0.5), "in the air, and therefore fast and far away");
        assertEquals(new Setting(0, Drift.RISE), lesson(plain, 1, 3, 0.9), "in the air, even if struck there by most");
        assertEquals(new Setting(1, Drift.SPRAWL), lesson(plain, 1, 1, 0.2), "in the air only now and then");
    }

    /**
     * What it makes of one fighter. {@code speed} is a part of a sprint; {@code far} and {@code pressing} are parts of the time,
     * {@code shots} of the blows.
     */
    private static Setting lesson(Setting before, int moves, int hits, double early, double speed, double far, double pressing, double shots) {
        BossAdaptation adaptation = new BossAdaptation(Rules.DEFAULT, before);
        report(adaptation, SOMEONE, moves, hits, early, speed, far, pressing, shots);
        return adaptation.learn(true).after();
    }

    /** The same for someone fast who is in the air for a part of the time. */
    private static Setting lesson(Setting before, double speed, int hits, double up) {
        BossAdaptation adaptation = new BossAdaptation(Rules.DEFAULT, before);
        for (int i = 0; i < 5; i++) adaptation.met(SOMEONE);
        for (int i = 0; i < hits; i++) adaptation.struck(SOMEONE);
        for (int tick = 0; tick < 1000; tick++) adaptation.watched(SOMEONE, speed * 5.612 / 20, 7, tick < up * 1000, true);
        return adaptation.learn(true).after();
    }

    private static void report(BossAdaptation adaptation, UUID fighter, int moves, int hits, double early, double speed, double far,
                               double pressing, double shots) {
        for (int i = 0; i < moves; i++) adaptation.met(fighter);
        for (int i = 0; i < hits; i++) adaptation.struck(fighter);
        if (early > 0) adaptation.leftEarly(fighter, early);
        int blows = 0;
        for (int tick = 0; tick < 1000; tick++) {
            if (tick < pressing * 1000 && tick % 10 == 0) {
                adaptation.blow(fighter, 3);
                blows++;
            }
            adaptation.watched(fighter, speed * 5.612 / 20, tick < far * 1000 ? 12 : 7, false, true);
        }
        for (int i = 0; i < Math.min(1000, (blows + 1) * shots / (1 - shots)); i++) adaptation.blow(fighter, 12);
    }

    /** One player who is always struck does not decide for two who are not. */
    @Test
    void theFighterInTheMiddleDecides() {
        BossAdaptation adaptation = new BossAdaptation(Rules.DEFAULT, Setting.DEFAULT);
        report(adaptation, new UUID(0, 1), 6, 6, 0, 0.2, 0.1, 0.3, 0);
        report(adaptation, new UUID(0, 2), 6, 0, 1.5, 0.2, 0.1, 0.3, 0);
        report(adaptation, new UUID(0, 3), 6, 0, 1.5, 0.2, 0.1, 0.3, 0);
        assertEquals(new Setting(2, Drift.WANDER), adaptation.learn(true).after());
        assertEquals(new Setting(2, Drift.WANDER), adaptation.learn(true).after(), "it remembers what it has already used");
    }

    @Test
    void adaptingCanBeTurnedOff() {
        Rules fixed = new Rules(false, false, 1, 0.4, 0.15, 1, 0.2, 0.4, 0.5, 0.28, 0.5, 0.35);
        BossAdaptation adaptation = new BossAdaptation(fixed, Setting.DEFAULT);
        report(adaptation, SOMEONE, 6, 6, 0, 1, 1, 0, 1);
        assertEquals(Setting.DEFAULT, adaptation.learn(true).after());
        BossAdaptation last = new BossAdaptation(Rules.DEFAULT, Setting.DEFAULT);
        report(last, SOMEONE, 6, 6, 0, 1, 1, 0, 1);
        assertEquals(new Setting(0, Drift.WANDER), last.learn(false).after(), "in the last phase only the tempo changes");
    }

    // Damage

    @Test
    void damageIsAFixedAmountAndAShareOfTheAttack() {
        assertEquals(20, Damage.parse("0+100%").amount(20));
        assertEquals(12, Damage.parse("5+35%").amount(20), 1e-9);
        assertEquals(new Damage(2.5, 12.5), Damage.parse(" 2.5 + 12.5 % "));
        for (String text : List.of("0+100%", "5+35%", "2.5+12.5%", "1000000+0%")) assertEquals(text, Damage.parse(text).toString());
        for (String text : List.of("", "5", "35%", "5+35", "-5+35%", "5-35%", "a+b%", "5+35%+1")) {
            assertThrows(IllegalArgumentException.class, () -> Damage.parse(text), text);
        }
    }
}
