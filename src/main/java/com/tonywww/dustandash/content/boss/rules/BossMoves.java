package com.tonywww.dustandash.content.boss.rules;

import com.tonywww.dustandash.content.boss.rules.BossBody.Drift;
import com.tonywww.dustandash.content.boss.rules.BossBody.Lean;
import com.tonywww.dustandash.content.boss.rules.BossBody.Shape;
import com.tonywww.dustandash.content.boss.rules.BossForms.Block;
import com.tonywww.dustandash.content.boss.rules.BossForms.Bubbles;
import com.tonywww.dustandash.content.boss.rules.BossForms.Cell;
import com.tonywww.dustandash.content.boss.rules.BossForms.CutCell;
import com.tonywww.dustandash.content.boss.rules.BossForms.Hypercube;
import com.tonywww.dustandash.content.boss.rules.BossForms.Look;
import com.tonywww.dustandash.content.boss.rules.BossForms.Net;
import com.tonywww.dustandash.content.boss.rules.BossForms.Turn;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static com.tonywww.dustandash.content.boss.rules.BossForms.clamp;
import static com.tonywww.dustandash.content.boss.rules.BossForms.ease;
import static com.tonywww.dustandash.content.boss.rules.BossForms.mix;
import static com.tonywww.dustandash.content.boss.rules.BossForms.scatter;

/**
 * What the boss does: how many beats a move takes, where every block is at any time, which ground a move warns of and whom it
 * strikes. A move is settled when it starts, see {@link Plan}, so server and client work out the same from the same plan. The body
 * may have any form; only the beat, and that the ground turns black before a strike, can be relied upon.
 *
 * <p>The arena is a circle around x = 0 and z = 0 with the ground at y = 0. Yaw 0 looks along +z and grows towards +x.
 * Times are in beats since the start of the move.
 *
 * <p>The body has no weight. For whoever stays in the air a move has its own ground as high as they are, its floor, and
 * everything it does happens above that. Up there nothing holds it in one place either: it has several bodies at once, see
 * {@link #multiply}, and most of what they do reaches from the ground up to the sky, so that going up or down does not help.
 */
public final class BossMoves {
    /** The radius of the arena. */
    public static final double ARENA = 15;
    /** How close a block has to come to a player's middle to strike them. */
    static final double REACH = 0.22;
    /** A player is struck at these heights above their feet, by what comes so close. */
    private static final double[][] PLAYER = {{0.12, 0.1}, {0.6, REACH}, {1.05, REACH}, {1.5, 0.1}};
    /** Moves change their attitude within this part of a beat and then hold it, so that a beat can be seen. */
    private static final double SNAP = 0.35;
    private static final double RIGHT = Math.PI / 2;
    private static final double DEGREE = Math.PI / 180;
    private static final double CIRCLE = Math.PI * 2;
    private static final int REACTION_TICKS = 12;
    /** How fast a player gets away, all in all, starting from where they stand. */
    private static final double BLOCKS_PER_TICK = 0.23;
    /** A {@link Footprint} is left every so many ticks. */
    static final int TICKS_PER_STEP = 2;
    /** Whoever is lower than this may only be jumping, and the ground is what matters to them. */
    public static final double AIR = 1.5;
    /** What comes down in the air strikes from this far below its floor... */
    private static final double BELOW = -1.5;
    /** ...to this far above it: it falls from above, so there is no way out upwards. */
    private static final double ABOVE = 5;
    /** The net of the hypercube is at least this high. */
    private static final double NET_HEIGHT = 4.4;
    /** Its floor is this far below who is in the air, so that its bodies are around them and not above. */
    private static final double DROP = 3.5;

    private BossMoves() {
    }

    /** What a beat of a move is for. */
    public enum Beat {
        WARNING, STRIKE, RECOVERY,
        /** It stands still and open. */
        OPENING,
        /** Between moves. */
        BETWEEN
    }

    /** The moves and their beats: warning, strike, recovery. The numbers of beats never change, only the length of a beat does. */
    public enum Move {
        /** Line: rolls along a strip, a third of a turn on each beat. */
        ROLL(2, 3, 2, 2, 5),
        /** Line: lies down in the air and drops as a loop. */
        LOOP(3, 1, 2, 2, 3),
        /** Line: lies down and sweeps the ground once around. */
        SWEEP(2, 1, 2, 2, 3),
        /** Line: the highest corner stabs at the ground. */
        SPIKE(2, 1, 2, 2, 3),
        /** Surface: cuts along a straight line. */
        CUT(2, 1, 2, 2, 3),
        /** Surface: falls on its face; the gaps in it are safe. */
        SLAM(3, 1, 2, 2, 3),
        /** Surface: leans over and swings around its foot. */
        FLIP(3, 1, 2, 3, 4),
        /** Solid: jumps, and sends out a ring of blocks. */
        PRESS(2, 1, 2, 1, 2),
        /** Solid: sinks into the ground, which rises three times under the player. */
        SINK(2, 3, 2, 0, 0),
        /** Solid: the player's last steps are walked again. */
        ECHO(2, 2, 2, 0, 0),
        /** Solid: makes the ground deeper, so that crossing it takes longer. */
        BEND(0, 0, 2, 0, 0),
        /** Solid: a cut along an arc. */
        ARC(3, 1, 2, 3, 4),
        /** Hypercube: turns itself inside out four times and moves on with it. */
        EVERT(2, 4, 2, 0, 0),
        /** Hypercube: bubbles of it pass through space at the player's place. */
        PASS(3, 3, 1, 0, 0),
        /** Hypercube: unfolds into eight cubes and stays open. */
        UNFOLD(3, 1, 5, 0, 0),
        /** Hypercube: leaves the arena on one side and enters it on the opposite one. */
        WRAP(3, 2, 2, 3, 5),
        /** Between the third and the fourth phase: nothing is left but what someone has built, and the ground around it. */
        NULLIFY(8, 1, 3, 0, 0),
        REST(0, 0, 5, 0, 0),
        /** Between two moves. A part of its body goes another way. */
        STEP(0, 0, 1, 0, 0),
        /** Four beats that only show how long a beat is. */
        COUNT_IN(0, 0, 4, 0, 0),
        /** The same for a boss that was called: it grows out of the altar in the middle of the arena. */
        RISE(0, 0, 4, 0, 0),
        /** Takes the body of the next phase. */
        SHIFT(0, 0, 5, 0, 0),
        /** Grows a new body, which leans elsewhere. */
        RESHAPE(0, 0, 4, 0, 0),
        /** The end: it becomes what someone has built, stands still for four beats and comes apart. */
        SCATTER(0, 0, 12, 0, 0);

        private final int warning;
        private final int strike;
        private final int recovery;
        /** The beats in which all blocks move as one, whatever their delay. */
        private final int firmFrom;
        private final int firmTo;

        Move(int warning, int strike, int recovery, int firmFrom, int firmTo) {
            this.warning = warning;
            this.strike = strike;
            this.recovery = recovery;
            this.firmFrom = firmFrom;
            this.firmTo = firmTo;
        }

        public int warningBeats() {
            return warning;
        }

        public int strikeBeats() {
            return strike;
        }

        public int beats() {
            return warning + strike + recovery;
        }

        /** Whether it is a move that players have to answer. */
        public boolean isAttack() {
            return warning > 0;
        }

        public Beat beat(int index) {
            if (index < warning) return Beat.WARNING;
            if (index < warning + strike) return Beat.STRIKE;
            if (this == REST || this == UNFOLD) return Beat.OPENING;
            return isAttack() ? Beat.RECOVERY : Beat.BETWEEN;
        }

        /** Whether all of its ground is known when it starts, so that leaving it early can be measured. */
        boolean isShadedFromTheStart() {
            return switch (this) {
                case ROLL, LOOP, SPIKE, CUT, SLAM, FLIP, ECHO, ARC, UNFOLD, NULLIFY -> true;
                default -> false;
            };
        }
    }

    /** A place on the ground. */
    public record Spot(double x, double z) {
        public double distance(double toX, double toZ) {
            return Math.hypot(x - toX, z - toZ);
        }

        private Spot within(double radius) {
            double distance = Math.hypot(x, z);
            return distance > radius ? new Spot(x * radius / distance, z * radius / distance) : this;
        }

        private Spot mixed(Spot to, double part) {
            return new Spot(mix(x, to.x, part), mix(z, to.z, part));
        }
    }

    /** Where someone was. {@code y} is 0 on the ground, also during a jump. */
    public record Footprint(double x, double y, double z) {
        private double distance(double toX, double toZ) {
            return Math.hypot(x - toX, z - toZ);
        }

        private Spot spot() {
            return new Spot(x, z);
        }

        /** The same step elsewhere, turned around the middle of the arena. */
        private Footprint turned(double by) {
            return new Footprint(x * Math.cos(by) + z * Math.sin(by), y, z * Math.cos(by) - x * Math.sin(by));
        }
    }

    /**
     * How the body stands: where its foot is, then its angles, how high it is lifted, how far its blocks are spread, and how
     * much of its thickness it has, 1 for all of it.
     */
    public record Pose(double x, double z, double yaw, double tilt, double roll, double lift, double spread, double depth) {
        public static Pose standing(double x, double z, double yaw) {
            return new Pose(x, z, yaw, 0, 0, 0, 1, 1);
        }

        Pose straight() {
            return standing(x, z, yaw);
        }

        Spot spot() {
            return new Spot(x, z);
        }

        private Pose at(double toX, double toZ) {
            return new Pose(toX, toZ, yaw, tilt, roll, lift, spread, depth);
        }

        private Pose yawed(double by) {
            return new Pose(x, z, yaw + by, tilt, roll, lift, spread, depth);
        }

        private Pose tilted(double to) {
            return new Pose(x, z, yaw, to, roll, lift, spread, depth);
        }

        private Pose rolled(double to) {
            return new Pose(x, z, yaw, tilt, to, lift, spread, depth);
        }

        private Pose lifted(double to) {
            return new Pose(x, z, yaw, tilt, roll, to, spread, depth);
        }

        private Pose spread(double to) {
            return new Pose(x, z, yaw, tilt, roll, lift, to, depth);
        }

        private Pose deep(double to) {
            return new Pose(x, z, yaw, tilt, roll, lift, spread, to);
        }

        private Pose mixed(Pose to, double part) {
            double turn = Math.atan2(Math.sin(to.yaw - yaw), Math.cos(to.yaw - yaw));
            return new Pose(mix(x, to.x, part), mix(z, to.z, part), yaw + turn * part, mix(tilt, to.tilt, part), mix(roll, to.roll, part),
                mix(lift, to.lift, part), mix(spread, to.spread, part), mix(depth, to.depth, part));
        }

        private Turn turn() {
            return Turn.of(yaw, tilt, roll);
        }

        /** Even the thinnest body is not quite without a thickness. */
        private double thickness() {
            return 0.02 + 0.98 * depth;
        }

        /** Where a point of the body at rest is now. */
        private double[] place(double u, double y, double n) {
            double du = u * spread;
            double dy = y * spread;
            double dn = n * spread * thickness();
            double side = du * Math.cos(roll) - dy * Math.sin(roll);
            double up = du * Math.sin(roll) + dy * Math.cos(roll);
            double high = up * Math.cos(tilt) - dn * Math.sin(tilt);
            double forward = up * Math.sin(tilt) + dn * Math.cos(tilt);
            return new double[] {x + side * Math.cos(yaw) + forward * Math.sin(yaw), high + lift, z - side * Math.sin(yaw) + forward * Math.cos(yaw)};
        }

        /** The place of a point of the ground as seen from the foot: to the side and forward. */
        private double[] local(double px, double pz) {
            double dx = px - x;
            double dz = pz - z;
            return new double[] {dx * Math.cos(yaw) - dz * Math.sin(yaw), dx * Math.sin(yaw) + dz * Math.cos(yaw)};
        }
    }

    /** The ground that rises where a player was, {@code y} above that of the arena. {@code beat} is when it starts to swell; two beats later it stands. */
    public record Mound(int beat, double x, double y, double z) {
    }

    /**
     * What a move starts from.
     *
     * @param next   the body it has afterwards; only {@link Move#STEP} and {@link Move#RESHAPE} change it
     * @param height how high the floor is that it comes from
     * @param goal   how high the player is who stays in the air; 0 for everybody else
     * @param trail  where the player went lately, oldest first, a place every two ticks
     * @param work   what someone has built for it: {@code u} and {@code n} from -2 to 2, {@code y} from 0.5 to 4.5; only the end and what comes before
     *               the last phase need it
     */
    public record Start(Move move, int phase, BossAdaptation.Setting setting, Shape shape, Shape next, Pose from, double height, Spot player, double goal,
                        List<Footprint> trail, List<Cell> work) {
        private Start instead(Move other) {
            return new Start(other, phase, setting, shape, next, from, height, player, goal, trail, work);
        }
    }

    /** A move that has been settled. Only its {@link #aim}, and the {@link #mounds} of {@link Move#SINK}, are added while it runs. */
    public static final class Plan {
        private Start start;
        private long seed;
        private final Move move;
        private final int phase;
        private final BossAdaptation.Setting setting;
        private final Shape shape;
        private final Shape next;
        private final BossBody body;
        private final Pose from;
        private Pose to;

        /** Where its floor goes with each beat, and where it goes last. */
        private final double[] floors;
        private double floor;
        private double goal;
        /** How far above the floor the player is it aims at. */
        private double drop;
        /** {@link Move#SWEEP} against who stays in the air: around in a circle that stands upright. */
        private boolean wheel;
        private Lean lean = new Lean(0, new double[0]);

        /** The moves that end elsewhere. */
        private Spot end;
        /** Cuts: the way they go. {@code bend} is by how much the direction changes with each block. */
        private double heading;
        private double bend;
        private double length;
        private double[] lanes = {0};
        private List<Footprint> way = List.of();
        private double width;
        /** Moves that turn: 1 with growing yaw, -1 against it. */
        private int direction = 1;
        private double startAngle;
        private double sweep;
        private double middle;
        private Hypercube hypercube;
        private Bubbles bubbles;
        private Net net;
        private double yaw;
        private Spot outside = new Spot(0, 1);
        private final List<Mound> mounds = new ArrayList<>();
        /** Its other bodies in the air. They do the same move elsewhere and have none of their own. */
        private final List<Plan> others = new ArrayList<>();
        /** {@link Move#SPIKE} in the air: all the places it stabs at. */
        private List<Spot> ends = List.of();
        private Ground ground;
        private Map<Integer, List<Cell>> around;
        private Change change;

        private Plan(Start start) {
            this.start = start;
            this.move = start.move();
            this.phase = start.phase();
            this.setting = start.setting();
            this.shape = start.shape();
            this.next = start.next();
            this.body = BossBody.of(shape);
            this.from = start.from();
            this.to = from.straight();
            this.end = to.spot();
            this.floors = new double[move.beats() + 1];
        }

        /** What it was settled from, together with {@link #seed}. It may have turned into another {@link #move} on the way. */
        public Start start() {
            return start;
        }

        public long seed() {
            return seed;
        }

        public Move move() {
            return move;
        }

        public BossAdaptation.Setting setting() {
            return setting;
        }

        public Shape shape() {
            return shape;
        }

        /** The body it has when the move is over. */
        public Shape next() {
            return next;
        }

        public Pose from() {
            return from;
        }

        /** How high the player was in the air at whom it aims; 0 if they are not. */
        public double goal() {
            return goal;
        }

        /** Whether it was settled against someone who stays in the air. */
        public boolean isHigh() {
            return start.goal() > 0;
        }

        /** How many bodies it has apart from its own. */
        public int others() {
            return others.size();
        }

        /**
         * Whether going up or down is no way out. In the air that is so for everything but what goes around as a disc or comes as a
         * ring, which is to be flown over or under, and its floor follows whoever it aims at until it is over.
         */
        public boolean reachesToTheSky() {
            return switch (move) {
                case CUT, ARC -> true;
                case PRESS, ECHO, NULLIFY -> false;
                case SWEEP -> wheel;
                default -> isHigh() && move.isAttack();
            };
        }

        /** The same move once more with all that was added to it so far, for another thread. */
        public Plan copy() {
            Plan copy = plan(start, seed);
            copy.follow(this);
            return copy;
        }

        private void follow(Plan model) {
            goal = model.goal;
            floor = model.floor;
            System.arraycopy(model.floors, 0, floors, 0, floors.length);
            mounds.clear();
            mounds.addAll(model.mounds);
            for (int i = 0; i < others.size(); i++) others.get(i).follow(model.others.get(i));
        }

        /** The last beat with which it still aims at how high they are; from then on its floor stays where it is. */
        public int lastAim() {
            return !move.isAttack() ? 0 : isHigh() && reachesToTheSky() ? move.warningBeats() + move.strikeBeats() - 1 : 1;
        }

        /** Aims once more at how high the player is, with a beat up to {@link #lastAim}. */
        public void aim(int beat, double goal) {
            this.goal = goal;
            this.floor = floorFor(this, goal);
            Arrays.fill(floors, beat, floors.length, floor);
            for (Plan other : others) other.aim(beat, goal);
        }

        /** How high its floor is at a time. */
        public double floor(double beat) {
            double height = mix(start.height(), floors[0], ease(beat, 0, 0.65));
            for (int i = 1; i <= beat && i < floors.length; i++) {
                if (floors[i] != floors[i - 1]) height = mix(height, floors[i], ease(beat, i, SNAP));
            }
            return height;
        }

        /**
         * How high someone is above its floor, in half blocks; what counts for this move is a cut at this level, so what is shaded only
         * changes with it.
         */
        public double level(double y) {
            return reachesToTheSky() ? drop : standing(y) - floor;
        }

        private double above(double y) {
            return reachesToTheSky() ? drop : y - floor;
        }

        /** The place it stands on at a time, without how high that is. */
        public Spot foot(double beat) {
            if (move == Move.EVERT) return beat < move.warningBeats() ? from.spot() : to.spot();
            Spot spot = pose(this, beat).spot();
            return move == Move.WRAP ? opposite(this, spot.x(), spot.z()) : spot;
        }

        /** Where a strike at a place comes from. */
        Spot source(double beat, double x, double z) {
            return switch (move) {
                case PASS -> end;
                case NULLIFY -> new Spot(0, 0);
                case SINK -> mounds.stream().filter(mound -> beat >= mound.beat() + 2).map(mound -> new Spot(mound.x(), mound.z()))
                    .min(Comparator.comparingDouble(spot -> spot.distance(x, z))).orElse(from.spot());
                case ECHO -> way.stream().min(Comparator.comparingDouble(step -> step.distance(x, z))).map(Footprint::spot).orElse(from.spot());
                default -> Stream.concat(Stream.of(this), others.stream()).map(plan -> plan.foot(beat))
                    .min(Comparator.comparingDouble(spot -> spot.distance(x, z))).orElseThrow();
            };
        }

        /** {@link Move#ECHO}: the steps that are walked again, first one first; empty for every other move. */
        public List<Footprint> way() {
            return way;
        }

        /** How it stands when the move is over. */
        public Pose after() {
            Spot foot = foot(move.beats());
            return Pose.standing(foot.x(), foot.z(), pose(this, move.beats()).yaw());
        }

        public int beatTicks() {
            return setting.beatTicks();
        }

        /** How long the whole move takes, in ticks. */
        public int ticks() {
            return move.beats() * beatTicks();
        }

        public List<Mound> mounds() {
            return List.copyOf(mounds);
        }

        /** The ground starts to rise under a place; on each of the first three beats of {@link Move#SINK}. {@code y} is 0 but for who stays in the air. */
        public void raise(int beat, double x, double y, double z) {
            mounds.add(new Mound(beat, Math.round(x), standing(y), Math.round(z)));
        }

        /**
         * The same for who stays in the air at a speed in blocks per tick: also where they will be when it stands there, and at two
         * more places. There is always a way between them.
         */
        public void raiseAround(int beat, double x, double y, double z, double speedX, double speedZ) {
            raise(beat, x, y, z);
            if (!isHigh() || y <= 0) return;
            Random random = new Random(seed * 31 + beat);
            double apart = 2 * width + 2.5;
            List<Spot> spots = new ArrayList<>(List.of(new Spot(x, z)));
            for (int i = 0; i < 24 && spots.size() < 4; i++) {
                double away = i == 0 ? 0 : 2 + random.nextDouble() * 9;
                double angle = random.nextDouble() * CIRCLE;
                Spot spot = new Spot(x + speedX * 2 * beatTicks() + Math.cos(angle) * away, z + speedZ * 2 * beatTicks() + Math.sin(angle) * away).within(ARENA - 1);
                if (spots.stream().anyMatch(other -> other.distance(spot.x(), spot.z()) < apart)) continue;
                spots.add(spot);
                raise(beat, spot.x(), y, spot.z());
            }
        }

        /** Its cells that are less than a block away from a place in its own plane, and some more. */
        private List<Cell> cellsAround(double u, double y) {
            if (around == null) {
                around = new HashMap<>();
                for (Cell cell : cells()) {
                    for (int i = 0; i < 9; i++) around.computeIfAbsent(square(cell.u() + i % 3 - 1, cell.y() + i / 3 - 1), key -> new ArrayList<>()).add(cell);
                }
            }
            return around.getOrDefault(square(u, y), List.of());
        }

        private static int square(double u, double y) {
            return (int) Math.floor(u) * 1000 + (int) Math.floor(y);
        }

        private List<Cell> cells() {
            return body.cells(phase);
        }

        private List<Cell> nextCells() {
            return BossBody.of(next).cells(phase);
        }

        private Change change() {
            if (change == null) change = new Change(cells(), nextCells());
            return change;
        }

        /** The ground its blocks reach while they strike. */
        private Ground ground() {
            if (ground == null) ground = new Ground(this);
            return ground;
        }
    }

    // Settling a move

    /** Settles a move. The same start and seed always give the same plan. */
    public static Plan plan(Start start, long seed) {
        Random random = new Random(seed);
        Plan plan = alone(start, random, false);
        plan.start = start;
        plan.seed = seed;
        if (plan.isHigh()) multiply(plan, random);
        return plan;
    }

    /** A move of one body. What is only {@code further} takes the first place it finds, whether or not it comes down on someone. */
    private static Plan alone(Start start, Random random, boolean further) {
        Pose from = start.from();
        Spot player = start.player();
        double distance = Math.max(1e-6, Math.hypot(player.x() - from.x(), player.z() - from.z()));
        double dx = (player.x() - from.x()) / distance;
        double dz = (player.z() - from.z()) / distance;
        double facing = Math.atan2(dx, dz);
        BossBody body = BossBody.of(start.shape());
        // Farther away than it is tall it cannot fall on the player, so it cuts.
        Plan plan = new Plan(start.move() == Move.SLAM && distance > body.height + 2 ? start.instead(Move.CUT) : start);
        int range = start.setting().range();
        boolean high = plan.isHigh();
        plan.wheel = high && start.setting().drift() == Drift.RISE && plan.move == Move.SWEEP;
        double most = switch (plan.move) {
            // The bubbles are widest in their middle.
            case PASS -> half(range);
            case SPIKE -> body.tip[1] - 0.2;
            case SWEEP -> plan.wheel ? DROP : 0;
            case ROLL, LOOP, CUT, ARC, SLAM, FLIP, UNFOLD, WRAP -> DROP;
            case PRESS -> start.setting().drift() == Drift.RISE ? DROP : 0;
            default -> 0;
        };
        plan.drop = high ? Math.min(most, standing(start.goal())) : 0;
        plan.aim(0, start.goal());
        double along = from.x() * dx + from.z() * dz;
        double square = from.x() * from.x() + from.z() * from.z();
        switch (plan.move) {
            case STEP -> plan.to = ahead(from, dx, dz, distance > 5.5 ? Math.min(start.setting().chaseBlocks(), distance - 5) : 0, facing);
            case COUNT_IN, RISE, REST -> plan.to = Pose.standing(from.x(), from.z(), facing);
            case SINK -> {
                plan.to = Pose.standing(from.x(), from.z(), facing);
                // Short beats leave no time to get out of a wide mound.
                plan.width = Math.min(new double[] {1.8, 2.2, 2.7}[range], new double[] {2.7, 2.7, 2.2, 1.8}[start.setting().beat()]);
            }
            case ECHO -> {
                plan.to = Pose.standing(from.x(), from.z(), facing);
                plan.width = new double[] {0.7, 0.95, 1.2}[range];
                plan.way = start.trail().isEmpty() ? List.of(new Footprint(player.x(), standing(start.goal()), player.z())) : List.copyOf(start.trail());
                // Up there it also goes ways nobody has gone.
                if (high) plan.way = plan.way.stream().flatMap(step -> IntStream.range(0, 3).mapToObj(i -> step.turned(i * CIRCLE / 3))).toList();
            }
            case BEND -> {
                plan.to = Pose.standing(from.x(), from.z(), facing);
                double angle = random.nextDouble() * CIRCLE;
                plan.end = new Spot(player.x() + Math.cos(angle) * 2, player.z() + Math.sin(angle) * 2).within(ARENA - 4);
            }
            case ROLL -> {
                double way = clamp(distance + 4, 5, edge(along, square, ARENA - 4));
                plan.to = Pose.standing(from.x(), from.z(), facing + RIGHT);
                plan.end = new Spot(from.x() + dx * way, from.z() + dz * way);
            }
            case LOOP -> {
                if (!settle(plan, player, overhead(body, from, player, facing, random), further)) return alone(start.instead(Move.SPIKE), random, further);
            }
            case SWEEP -> {
                plan.direction = random.nextDouble() < 0.5 ? 1 : -1;
                plan.to = Pose.standing(from.x(), from.z(), plan.wheel ? facing + RIGHT : facing - plan.direction * CIRCLE * SWEEP_ARRIVES / SWEEP_TICKS);
            }
            case SPIKE -> {
                double reach = Math.min(distance, 12 * start.setting().rangeFactor());
                plan.to = Pose.standing(from.x(), from.z(), facing);
                plan.end = new Spot(from.x() + dx * (reach + 0.6), from.z() + dz * (reach + 0.6));
                // In the air it stabs all around, like the spokes of a wheel, as many as leave room between them.
                for (int spokes = 8; high && spokes > 0; spokes--) {
                    int count = spokes;
                    plan.ends = IntStream.range(0, count).mapToObj(i -> {
                        double angle = facing + i * CIRCLE / count;
                        double sin = Math.sin(angle);
                        double cos = Math.cos(angle);
                        double way = Math.max(2, edge(from.x() * sin + from.z() * cos, square, ARENA));
                        return new Spot(from.x() + sin * way, from.z() + cos * way);
                    }).toList();
                    plan.ground = null;
                    if (canBeLeft(plan, player)) break;
                }
            }
            case CUT, ARC -> planCut(plan, dx, dz, distance, facing, random);
            case SLAM -> {
                Pose pose = ahead(from, dx, dz, clamp(distance - body.height / 2, -2, 3), facing);
                List<Pose> poses = IntStream.of(0, 1, -1, 3, -3, 5, -5)
                    .mapToObj(side -> pose.at(pose.x() + side / 2.0 * Math.cos(facing), pose.z() - side / 2.0 * Math.sin(facing))).toList();
                if (!settle(plan, player, poses, further)) return alone(start.instead(Move.CUT), random, further);
            }
            case FLIP -> {
                plan.direction = random.nextDouble() < 0.5 ? 1 : -1;
                plan.sweep = Math.PI * (1 + 0.25 * range);
                plan.startAngle = facing - plan.direction * RIGHT;
                // Of what it can bring down on the player, first what leaves a gap nearby.
                double blocks = playersWay(plan);
                plan.lean = body.leaning(plan.drop);
                List<Pose> poses = Arrays.stream(plan.lean.swings()).map(swing -> distance - swing).filter(way -> way > -6 && way < 4).boxed()
                    .sorted(Comparator.<Double, Boolean>comparing(way -> !plan.lean.hasGap(distance - way, blocks)).thenComparing(Math::abs))
                    .limit(3).map(way -> ahead(from, dx, dz, way, plan.startAngle + RIGHT)).toList();
                if (!settle(plan, player, poses, further)) return alone(start.instead(Move.CUT), random, further);
            }
            case PRESS -> {
                plan.width = high ? 2 * ARENA : new double[] {8, 12, 17}[range];
                plan.to = ahead(from, dx, dz, clamp(distance - 4, 0, 3), facing);
            }
            case EVERT -> {
                double way = clamp(distance + 3, 5, Math.min(8.8, Math.max(5, edge(along, square, ARENA - 4))));
                plan.hypercube = new Hypercube(random);
                plan.yaw = facing - RIGHT;
                plan.end = new Spot(from.x() + dx * way, from.z() + dz * way);
                plan.to = Pose.standing(plan.end.x(), plan.end.z(), from.yaw());
            }
            case PASS -> {
                int half = half(range);
                plan.bubbles = new Bubbles(half, random);
                plan.middle = half + 0.5;
                plan.end = new Spot(Math.floor(player.x()) + 0.5, Math.floor(player.z()) + 0.5);
                Spot after = plan.end.within(ARENA - 6);
                plan.to = Pose.standing(after.x(), after.z(), from.yaw());
            }
            case UNFOLD -> {
                Spot toPlayer = ahead(from, dx, dz, clamp(distance - 4, 0, 4), facing).spot();
                plan.end = toPlayer.within(high ? ARENA - 5 : 6);
                plan.to = Pose.standing(plan.end.x(), plan.end.z(), from.yaw());
                // It unfolds in a way that covers the player, if it finds one.
                for (int i = 0; i < 40; i++) {
                    if (i % 4 == 0) plan.net = new Net(random);
                    plan.yaw = facing + i * RIGHT;
                    if (further) break;
                    if (isShadedAt(plan, plan.drop, player.x(), player.z(), 0) && canBeLeft(plan, player)) break;
                }
            }
            case WRAP -> {
                double far = Math.hypot(player.x(), player.z());
                double angle = far > 1 ? Math.atan2(player.x(), player.z()) : random.nextDouble() * CIRCLE;
                plan.outside = new Spot(Math.sin(angle), Math.cos(angle));
                plan.length = 20 + 2 * range;
                plan.to = Pose.standing(-plan.outside.x() * 8, -plan.outside.z() * 8, angle + Math.PI + RIGHT);
                plan.end = new Spot(-plan.outside.x() * plan.length, -plan.outside.z() * plan.length);
            }
            // The body falls away from the player.
            case SHIFT -> {
                plan.hypercube = new Hypercube(random);
                if (plan.phase == 2) plan.to = Pose.standing(from.x(), from.z(), facing + Math.PI);
            }
            case RESHAPE -> plan.to = Pose.standing(from.x(), from.z(), facing);
            case NULLIFY, SCATTER -> {
            }
        }
        return plan;
    }

    /** How many bodies more it has in the air at most. */
    private static int mostOthers(Move move) {
        return switch (move) {
            case LOOP, SLAM -> 6;
            case ROLL, SWEEP, FLIP, PASS -> 3;
            case ARC, UNFOLD, WRAP -> 2;
            case CUT -> 1;
            default -> 0;
        };
    }

    /**
     * On the ground one name holds it in one place. In the air it does not: it grows more bodies, first where the player will be if
     * they go on like this, then wherever there is most room, until about half of the sky is black. A gap always stays within the
     * reach of someone no faster than on the ground.
     */
    private static void multiply(Plan plan, Random random) {
        int most = mostOthers(plan.move);
        Spot player = plan.start.player();
        List<Spot> taken = new ArrayList<>(List.of(player));
        for (int i = 0; i < most * 2 && plan.others.size() < most; i++) {
            Spot spot = i == 0 && expected(plan).distance(player.x(), player.z()) > 4 ? expected(plan) : roomiest(taken, random);
            Plan other = other(plan, i, spot, random);
            if (other.move != plan.move) continue;
            plan.others.add(other);
            boolean fair = !hasBlackGround(plan) || canBeLeft(plan, player);
            if (!fair) plan.others.remove(other);
            else taken.add(spot);
            if (hasBlackGround(plan) && plan.move != Move.CUT && plan.move != Move.WRAP && blackPart(plan) > 0.5) break;
        }
    }

    private static boolean hasBlackGround(Plan plan) {
        return plan.move != Move.SWEEP || plan.wheel;
    }

    /** Where the player is when it strikes if they go on as before. */
    private static Spot expected(Plan plan) {
        List<Footprint> trail = plan.start.trail();
        Spot player = plan.start.player();
        if (trail.size() < 6) return player;
        Footprint last = trail.get(trail.size() - 1);
        Footprint before = trail.get(trail.size() - 6);
        double steps = plan.move.warningBeats() * plan.beatTicks() / (5.0 * TICKS_PER_STEP);
        return new Spot(player.x() + (last.x() - before.x()) * steps, player.z() + (last.z() - before.z()) * steps).within(ARENA - 3);
    }

    /** Of some places the one that is farthest from all others. */
    private static Spot roomiest(List<Spot> taken, Random random) {
        return IntStream.range(0, 10).mapToObj(i -> {
            double angle = random.nextDouble() * CIRCLE;
            double away = Math.sqrt(random.nextDouble()) * (ARENA - 2.5);
            return new Spot(Math.cos(angle) * away, Math.sin(angle) * away);
        }).toList().stream().max(Comparator.comparingDouble(spot -> taken.stream().mapToDouble(other -> other.distance(spot.x(), spot.z())).min().orElse(0))).orElseThrow();
    }

    /** Another body that does the same at another place. */
    private static Plan other(Plan plan, int index, Spot spot, Random random) {
        Start start = plan.start;
        Pose from = plan.from;
        double angle = random.nextDouble() * CIRCLE;
        double away = switch (plan.move) {
            case LOOP, UNFOLD -> 3;
            case SLAM -> 5;
            case FLIP -> 3 + random.nextDouble() * 3;
            case ROLL, ARC -> 7;
            default -> 0;
        };
        Spot place = switch (plan.move) {
            case CUT, PASS, WRAP -> from.spot();
            default -> new Spot(spot.x() - Math.sin(angle) * away, spot.z() - Math.cos(angle) * away).within(ARENA - 4);
        };
        Spot aim = switch (plan.move) {
            case SWEEP, WRAP -> start.player();
            // Across the cuts of the first body.
            case CUT -> new Spot(from.x() + start.player().z() - from.z(), from.z() - start.player().x() + from.x());
            default -> spot;
        };
        Shape shape = Shape.random(start.shape().drift(), random);
        Plan other = alone(new Start(plan.move, start.phase(), start.setting(), shape, shape, Pose.standing(place.x(), place.z(), angle), start.height(), aim,
            start.goal(), List.of(), List.of()), random, true);
        if (plan.move == Move.WRAP) {
            double aside = index % 2 == 0 ? 6 : -6;
            other.to = other.to.at(other.to.x() + plan.outside.z() * aside, other.to.z() - plan.outside.x() * aside);
            other.end = new Spot(other.end.x() + plan.outside.z() * aside, other.end.z() - plan.outside.x() * aside);
        }
        return other;
    }

    /** How much of the arena is black. */
    private static double blackPart(Plan plan) {
        int all = 0;
        int black = 0;
        for (double x = 1.5 - ARENA; x < ARENA; x += 1.5) {
            for (double z = 1.5 - ARENA; z < ARENA; z += 1.5) {
                if (Math.hypot(x, z) > ARENA - 1) continue;
                all++;
                if (isBlack(plan, x, z, 0)) black++;
            }
        }
        return (double) black / all;
    }

    /** How high someone stands: 0 on the ground and during a jump, else in half blocks. */
    private static double standing(double y) {
        return y < AIR ? 0 : Math.round(y * 2) / 2.0;
    }

    private static int half(int range) {
        return range == 0 ? 2 : 3;
    }

    /** How high its floor is for a player who stays in the air. It rests and changes on the ground, and what is made there is made there. */
    private static double floorFor(Plan plan, double goal) {
        return switch (plan.move) {
            case RISE, REST, RESHAPE, SHIFT, NULLIFY, SCATTER -> 0;
            default -> Math.max(0, standing(goal) - plan.drop);
        };
    }

    /** How far it is forward to a circle around the middle of the arena. */
    private static double edge(double along, double square, double radius) {
        return -along + Math.sqrt(Math.max(0, along * along - square + radius * radius));
    }

    private static Pose ahead(Pose from, double dx, double dz, double way, double yaw) {
        Spot spot = new Spot(from.x() + dx * way, from.z() + dz * way).within(ARENA - 5);
        return Pose.standing(spot.x(), spot.z(), yaw);
    }

    /**
     * Takes the first of these places where a part of the body, not a gap in it, comes down on the player. Whatever form the body
     * has, there has to be a gap or an edge that can be reached in time; false if there is no such place.
     */
    private static boolean settle(Plan plan, Spot player, List<Pose> poses, boolean further) {
        if (further && !poses.isEmpty()) {
            plan.to = poses.get(0);
            return true;
        }
        Pose second = null;
        for (Pose pose : poses) {
            plan.to = pose;
            plan.ground = null;
            if (!canBeLeft(plan, player)) continue;
            if (isShadedAt(plan, plan.drop, player.x(), player.z(), 0)) return true;
            if (second == null) second = pose;
        }
        plan.to = second;
        plan.ground = null;
        return second != null;
    }

    /** How far a player who takes 0.6 seconds to react gets before the strike. */
    private static double playersWay(Plan plan) {
        return (plan.move.warningBeats() * plan.beatTicks() - REACTION_TICKS) * BLOCKS_PER_TICK;
    }

    /** Whether such a player can leave the black ground in time, straight on and past the body. */
    private static boolean canBeLeft(Plan plan, Spot player) {
        double blocks = playersWay(plan);
        for (int i = 0; i < 16; i++) {
            for (double way = 0; way < blocks; way += 0.4) {
                double x = player.x() + Math.cos(i * CIRCLE / 16) * way;
                double z = player.z() + Math.sin(i * CIRCLE / 16) * way;
                if (Math.hypot(x, z) > ARENA - 0.6 || way > 0 && isSolidAt(plan, 1, x, plan.drop, z)) break;
                if (!isBlack(plan, x, z, 0.4)) return true;
            }
        }
        return false;
    }

    /** Where to lie so that a part of the line comes down on the player; first where most of it lies inside the arena. */
    private static List<Pose> overhead(BossBody body, Pose from, Spot player, double yaw, Random random) {
        return IntStream.range(0, 14).mapToObj(i -> {
            Cell cell = body.line.get(4 + random.nextInt(body.line.size() - 4));
            double x = player.x() - (cell.u() * Math.cos(yaw) + cell.y() * Math.sin(yaw));
            double z = player.z() - (cell.y() * Math.cos(yaw) - cell.u() * Math.sin(yaw));
            return Pose.standing(x, z, yaw);
        }).filter(pose -> Math.hypot(pose.x(), pose.z()) < ARENA).sorted(Comparator.comparingDouble(pose -> {
            double[] middle = pose.tilted(RIGHT).place(body.lineU, body.lineY, 0);
            return Math.hypot(middle[0], middle[2]) + Math.hypot(pose.x() - from.x(), pose.z() - from.z()) * 0.3;
        })).toList();
    }

    /** So far apart are its cuts in the air. */
    private static final double LANES = 5.4;

    private static void planCut(Plan plan, double dx, double dz, double distance, double facing, Random random) {
        int range = plan.setting.range();
        double turn = 0;
        if (plan.move == Move.ARC) {
            turn = (random.nextDouble() < 0.5 ? 1 : -1) * (0.55 + random.nextDouble() * 0.3) * (range > 0 ? 1.15 : 1);
        } else if (range == 1) {
            plan.lanes = new double[] {0, random.nextDouble() < 0.5 ? 2.6 : -2.6};
        } else if (range == 2) {
            plan.lanes = new double[] {0, 2.6, -2.6};
        }
        double back = plan.move == Move.CUT ? 1 : 0;
        if (plan.isHigh() && plan.move == Move.CUT) {
            // In the air it cuts everything into squares, from one end to the other.
            plan.lanes = new double[] {0, LANES, -LANES, 2 * LANES, -2 * LANES};
            double along = plan.from.x() * dx + plan.from.z() * dz;
            back = Math.max(1, edge(-along, plan.from.x() * plan.from.x() + plan.from.z() * plan.from.z(), ARENA - 1));
        }
        plan.heading = facing - turn;
        // Right next to it the arc would be so tight that it cuts through itself.
        plan.bend = 2 * Math.sin(turn) / Math.max(distance, 4);
        plan.to = Pose.standing(plan.from.x() - dx * back, plan.from.z() - dz * back, plan.heading + RIGHT);
        double toPlayer = turn == 0 ? distance + back : distance * turn / Math.sin(turn);
        double length = 0.5;
        while (length < (plan.isHigh() ? 2 * ARENA : toPlayer + 4)) {
            double[] at = follow(plan.to.x(), plan.to.z(), plan.heading, plan.bend, length);
            if (Math.hypot(at[0], at[1]) > ARENA - (plan.isHigh() ? 1 : 4.5) && length > (plan.isHigh() ? 6 : 1)) break;
            length += 0.25;
        }
        plan.length = length;
    }

    /** Where you are after {@code way} blocks, and where you look, when the direction changes by {@code bend} with each block. */
    private static double[] follow(double x, double z, double heading, double bend, double way) {
        if (Math.abs(bend) < 1e-4) return new double[] {x + Math.sin(heading) * way, z + Math.cos(heading) * way, heading};
        double end = heading + bend * way;
        return new double[] {x + (Math.cos(heading) - Math.cos(end)) / bend, z + (Math.sin(end) - Math.sin(heading)) / bend, end};
    }

    // The body in motion

    /** How the body stands at a time. */
    public static Pose pose(Plan plan, double beat) {
        Pose from = plan.from;
        Pose to = plan.to;
        Pose pose = from.mixed(to, ease(beat, 0, SNAP));
        double held = ease(beat, 0, SNAP);
        switch (plan.move) {
            case STEP:
                double hop = from.spot().distance(to.x(), to.z()) > 0 ? 0.5 : 0.08;
                return pose.lifted(pose.lift() + Math.sin(Math.PI * held) * hop);
            case COUNT_IN:
                double part = (beat - Math.floor(beat)) / 0.4;
                return pose.lifted(pose.lift() + Math.max(0, 1 - part) * part * 0.9);
            case REST:
                return from.mixed(to.tilted(14 * DEGREE).spread(1.07), held).mixed(to, ease(beat, 4.6, 0.4));
            case BEND:
                return pose.tilted(20 * DEGREE * held * (1 - ease(beat, 1.4, SNAP)));
            case ROLL:
                double turned = rolled(beat) / 3;
                if (beat < SNAP) return pose;
                return pose.at(mix(to.x(), plan.end.x(), turned), mix(to.z(), plan.end.z(), turned));
            case LOOP:
                double height = mix(mix(0, 6, held), 7, ease(beat, 1, SNAP));
                if (beat > 2.75) height = 7 - 6.55 * squared(clamp((beat - 2.75) / 0.25, 0, 1));
                height = mix(mix(height, 2.5, ease(beat, 4, SNAP)), 0, ease(beat, 5, SNAP));
                return from.mixed(to, ease(beat, 0, 0.6)).lifted(height).tilted(lying(beat));
            case SWEEP:
                double wind = -0.12 * ease(beat, 1, SNAP) * (1 - ease(beat, 2, 0.05));
                if (plan.wheel) return pose.rolled(plan.direction * (2 * wind + CIRCLE * clamp((beat - 2) * plan.beatTicks() / SWEEP_TICKS, 0, 1)));
                return pose.tilted(lying(beat)).yawed(plan.direction * (wind + CIRCLE * clamp((beat - 2) * plan.beatTicks() / SWEEP_TICKS, 0, 1)));
            case SPIKE:
                double tension = ease(beat, 1, SNAP) * (1 - ease(beat, 4, SNAP));
                return pose.tilted(10 * DEGREE * tension).spread(1 - 0.06 * tension);
            case CUT:
            case ARC:
                return cutPose(plan, pose, beat);
            case SLAM:
                double fall = mix(mix(0, -9, ease(beat, 1, SNAP)), -17, ease(beat, 2, SNAP));
                if (beat > 2.7) fall = mix(-17, 90, squared(clamp((beat - 2.7) / 0.3, 0, 1)));
                fall = mix(mix(fall, 50, ease(beat, 4, SNAP)), 0, ease(beat, 5, SNAP)) * DEGREE;
                return pose.tilted(fall).lifted(0.5 * Math.max(0, Math.sin(fall)));
            case FLIP:
                double aim = -0.2 * ease(beat, 2, SNAP) * (1 - ease(beat, 3, 0.08));
                return pose.rolled(plan.lean.degrees() * DEGREE * held * (1 - ease(beat, 5, SNAP)))
                    .yawed(plan.direction * (aim + plan.sweep * clamp((beat - 3) / 0.9, 0, 1)));
            case PRESS:
                if (beat > 1.75) return pose.lifted(4.4 * (1 - squared(clamp((beat - 1.75) / 0.25, 0, 1))));
                return pose.lifted(mix(mix(0, 2.2, held), 4.4, ease(beat, 1, SNAP)));
            case SINK:
                return pose.lifted(-9 * ease(beat, 0, 0.8) * (1 - ease(beat, 5, 0.8)));
            case ECHO:
                return pose.tilted(8 * DEGREE * held * (1 - ease(beat, 4, SNAP)));
            case RESHAPE:
                return pose.spread(1 - 0.12 * ease(beat, 0, 0.6) * (1 - ease(beat, 0.6, 0.1)));
            case WRAP:
                double gone = beat > 3 ? ease(beat, 3, 1.8) : 0;
                return from.mixed(to, ease(beat, 0, 1)).at(
                    beat > 3 ? mix(to.x(), plan.end.x(), gone) : mix(from.x(), to.x(), ease(beat, 0, 1)),
                    beat > 3 ? mix(to.z(), plan.end.z(), gone) : mix(from.z(), to.z(), ease(beat, 0, 1)))
                    .deep(1 - 0.95 * ease(beat, 0, SNAP) * (1 - ease(beat, 5, SNAP))).rolled(22 * DEGREE * ease(beat, 2, SNAP) * (1 - ease(beat, 5, SNAP)));
            default:
                return pose;
        }
    }

    /** One turn of the sweep takes this long at every tempo, so jumping on the beat is always right. */
    private static final double SWEEP_TICKS = 9;
    /** The line reaches the player this many ticks after the beat, when someone who jumped on it is highest. */
    private static final double SWEEP_ARRIVES = 5.5;
    /** How far the line spreads to either side while it sweeps, so that it has passed before someone who jumped comes down. */
    private static final double SWEEP_WIDTH = 36 * DEGREE;

    private static double squared(double value) {
        return value * value;
    }

    /** Lies down at once, rises halfway on beat 4 and all the way on beat 5. */
    private static double lying(double beat) {
        return RIGHT * ease(beat, 0, SNAP) * (1 - 0.5 * ease(beat, 4, SNAP)) * (1 - ease(beat, 5, SNAP));
    }

    /** Thirds of a turn the line has rolled. */
    private static double rolled(double beat) {
        double thirds = 0;
        for (int i = 0; i < 3; i++) thirds += Math.pow(clamp((beat - 2 - i) / 0.5, 0, 1), 1.6);
        return thirds;
    }

    private static Pose cutPose(Plan plan, Pose start, double beat) {
        int warning = plan.move.warningBeats();
        double roll = mix(-5 * DEGREE * ease(beat, 0, SNAP), -14 * DEGREE, ease(beat, warning - 1, SNAP));
        Pose pose = start.deep(1 - ease(beat, 0, SNAP) * (1 - ease(beat, warning + 2, SNAP)));
        if (beat >= warning) {
            double[] at = follow(plan.to.x(), plan.to.z(), plan.heading, plan.bend, plan.length * ease(beat, warning, 0.5));
            pose = new Pose(at[0], at[1], at[2] + RIGHT, 0, 0, pose.lift(), pose.spread(), pose.depth());
            roll = mix(-14, 24, clamp((beat - warning) / 0.12, 0, 1)) * DEGREE;
        }
        return pose.rolled(mix(mix(roll, 9 * DEGREE, ease(beat, warning + 1, SNAP)), 0, ease(beat, warning + 2, SNAP)));
    }

    /**
     * Every block of the body, and those it calls up, at a time. {@code loose} lets the blocks follow one another where a move
     * allows it; it is only for the eye, nothing is struck by it.
     */
    public static List<Block> blocks(Plan plan, double beat, boolean loose) {
        List<Block> blocks = aboveFloor(plan, beat, loose);
        for (int i = 0; i < plan.others.size(); i++) addOther(plan, plan.others.get(i), i, beat, loose, blocks);
        if (plan.start.height() != 0 || plan.floors[0] != 0 || plan.floor != 0) {
            // It sinks into the floor. In the air there is nothing that would hide it.
            if (plan.move == Move.SINK && plan.floor(beat) > 0) blocks.removeIf(block -> block.y() < 0);
            boolean up = plan.floor > plan.start.height();
            blocks.replaceAll(block -> {
                // What is foremost goes first, and draws the rest along.
                double behind = loose ? 0.3 * clamp(up ? 1 - block.y() / TALL : block.y() / TALL, 0, 1) : 0;
                return block.moved(block.x(), block.y() + plan.floor(beat - behind), block.z(), 1);
            });
        }
        if (plan.move == Move.SINK) addMounds(plan, beat, blocks);
        return blocks;
    }

    private static final double TALL = 20;

    /** Another body comes out of the first one and goes back into it. It has no joint, and lies a little higher, so that they do not flicker. */
    private static void addOther(Plan plan, Plan other, int index, double beat, boolean loose, List<Block> blocks) {
        double there = ease(beat, 0, 0.6) * (1 - ease(beat, plan.move.warningBeats() + plan.move.strikeBeats() + 0.2, 0.7));
        if (there <= 0) return;
        Spot foot = plan.foot(beat);
        for (Block block : aboveFloor(other, beat, loose)) {
            if (block.look() == Look.JOINT) continue;
            blocks.add(block.moved(mix(foot.x(), block.x(), there), mix(3, block.y() + 0.03 * (index + 1), there), mix(foot.z(), block.z(), there), there));
        }
    }

    /** The blocks as if its floor were at 0. */
    private static List<Block> aboveFloor(Plan plan, double beat, boolean loose) {
        return switch (plan.move) {
            case ROLL -> rolling(plan, beat);
            case SWEEP -> sweeping(plan, beat, loose);
            case SPIKE -> spike(plan, beat, loose);
            case CUT, ARC -> loose && beat < 1 ? rigid(plan.cells(), plan, beat, true) : cutting(plan, beat);
            case EVERT -> everting(plan, beat);
            case PASS -> passing(plan, beat);
            case UNFOLD -> unfolding(plan, beat);
            case WRAP -> wrapping(plan, beat, loose);
            case STEP -> twisting(plan, beat);
            case RISE -> rising(plan, beat);
            case SHIFT -> shifting(plan, beat);
            case RESHAPE -> reshaping(plan, beat);
            case SCATTER -> scattering(plan, beat);
            default -> rigid(plan.cells(), plan, beat, loose);
        };
    }

    private static List<Block> rigid(List<Cell> cells, Plan plan, double beat, boolean loose) {
        int whole = (int) Math.floor(beat);
        boolean firm = !loose || whole >= plan.move.firmFrom && whole < plan.move.firmTo;
        Pose pose = pose(plan, beat);
        List<Block> blocks = new ArrayList<>(cells.size() + 40);
        for (Cell cell : flattened(cells, pose.depth())) {
            Pose own = firm ? pose : pose(plan, whole + Math.max(0, beat - whole - cell.delay()));
            blocks.add(block(firm ? cell : seething(cell, beat, own), own));
        }
        return blocks;
    }

    /** Without any thickness only one block remains of those that lie one behind the other. */
    private static List<Cell> flattened(List<Cell> cells, double depth) {
        if (depth > 0.1) return cells;
        Set<List<Double>> seen = new HashSet<>();
        return cells.stream().filter(cell -> cell.look() == Look.JOINT || seen.add(List.of(cell.u(), cell.y()))).toList();
    }

    /**
     * It never quite holds still: with every beat its blocks start out of line, each a little differently, and some of them bulge
     * out and sink back.
     */
    private static Cell seething(Cell cell, double beat, Pose pose) {
        if (cell.look() == Look.JOINT) return cell;
        double part = beat - Math.floor(beat);
        double swell = Math.sin((beat + scatter(cell.u(), cell.y(), cell.n())) * CIRCLE) - 0.5;
        double apart = ease(part, 0, 0.12) * (1 - ease(part, 0.5, 0.5));
        // They leave in the order they are in, so no two of them come to have their faces in the same plane, where they would flicker.
        double out = cell.angle() != 0 ? cell.n() * 3 * apart
            : (BossBody.rank(cell.u(), cell.y(), cell.n()) / 7.0 - 0.5) * (0.09 / pose.thickness() + 0.51 * apart)
                + (scatter(cell.y(), cell.u(), 5) - 0.5) * 0.04 * apart;
        if (swell > 0 && scatter(cell.y(), cell.u(), 3) < 0.35) out += (scatter(cell.y(), cell.u(), 4) < 0.5 ? -1 : 1) * swell * 0.7;
        return new Cell(cell.u(), cell.y(), cell.n() + out, cell.angle(), cell.size(), cell.delay(), cell.look(), cell.kind());
    }

    /** What becomes of the blocks when one body turns into another one. Those that both have stay where they are. */
    private static final class Change {
        private final List<Cell> stay;
        private final List<Cell> leave;
        private final List<Cell> come;

        private Change(List<Cell> from, List<Cell> to) {
            Set<List<Double>> before = places(from);
            Set<List<Double>> after = places(to);
            this.stay = to.stream().filter(cell -> before.contains(place(cell))).toList();
            this.leave = from.stream().filter(cell -> !after.contains(place(cell))).toList();
            this.come = to.stream().filter(cell -> !before.contains(place(cell))).toList();
        }

        private static Set<List<Double>> places(List<Cell> cells) {
            return cells.stream().map(Change::place).collect(Collectors.toCollection(HashSet::new));
        }

        private static List<Double> place(Cell cell) {
            return List.of(cell.u(), cell.y(), cell.n());
        }

        private List<Block> at(Pose pose, double part) {
            List<Block> blocks = standing(stay, pose);
            if (leave.isEmpty() || come.isEmpty()) blocks.addAll(standing(part < 0.5 ? leave : come, pose));
            else blocks.addAll(changing(standing(leave, pose), standing(come, pose), part));
            return blocks;
        }
    }

    private static Block block(Cell cell, Pose pose) {
        double[] at = pose.place(cell.u(), cell.y(), cell.n());
        Turn turn = cell.angle() == 0 ? pose.turn() : pose.turn().after(Turn.of(0, 0, cell.angle()));
        double wide = narrowed(cell, pose.depth());
        return new Block(at[0], at[1], at[2], turn, wide, wide, cell.size(), cell.look(), cell.kind());
    }

    /** The thinner the body, the more its blocks are inside each other. So they get narrower one after the other, and their sides stay apart. */
    private static double narrowed(Cell cell, double depth) {
        return cell.size() * (1 - 0.012 * clamp(cell.n() + 9, 0, 18) * (1 - depth) * clamp(depth * 5 - 0.25, 0, 1));
    }

    private static List<Block> standing(List<Cell> cells, Pose pose) {
        List<Block> blocks = new ArrayList<>(cells.size());
        for (Cell cell : flattened(cells, pose.depth())) blocks.add(block(cell, pose));
        return blocks;
    }

    /** Turns blocks about the y axis, then moves them. */
    private static List<Block> placed(List<Block> blocks, Spot spot, double height, double yaw) {
        Turn turn = Turn.of(yaw, 0, 0);
        double cos = Math.cos(yaw);
        double sin = Math.sin(yaw);
        List<Block> result = new ArrayList<>(blocks.size());
        for (Block block : blocks) {
            result.add(new Block(spot.x() + block.x() * cos + block.z() * sin, height + block.y(), spot.z() - block.x() * sin + block.z() * cos,
                turn.after(block.turn()), block.sizeX(), block.sizeY(), block.sizeZ(), block.look(), block.kind()));
        }
        return result;
    }

    /** Every block of one body goes to its place in another one, not all at the same time. The joint stays the joint. */
    private static List<Block> changing(List<Block> from, List<Block> to, double part) {
        jointFirst(from);
        jointFirst(to);
        List<Block> blocks = new ArrayList<>();
        for (int i = 0; i < Math.max(from.size(), to.size()); i++) {
            Block a = from.get(i % from.size());
            Block b = to.get(i % to.size());
            double gone = ease(part, scatter(i, 3, 0) * 0.35, 0.65);
            boolean leaves = i >= to.size();
            boolean arrives = i >= from.size();
            if (leaves && gone > 0.98 || arrives && gone < 0.02) continue;
            double size = leaves ? 1 - gone : arrives ? gone : 1;
            // Whatever is left over starts or ends at any block, also at the joint, but is none itself.
            boolean own = gone < 0.5;
            if ((own ? a : b).look() == Look.JOINT && (own ? arrives : leaves)) own = !own;
            // They tumble on their way.
            double flight = Math.sin(Math.PI * gone);
            Turn tumble = Turn.of((scatter(i, 5, 1) - 0.5) * 3 * flight, (scatter(i, 5, 2) - 0.5) * 3 * flight, (scatter(i, 5, 3) - 0.5) * 3 * flight);
            blocks.add(new Block(mix(a.x(), b.x(), gone) + (scatter(i, 5, 4) - 0.5) * 2 * flight, mix(a.y(), b.y(), gone) + flight * 0.8,
                mix(a.z(), b.z(), gone) + (scatter(i, 5, 5) - 0.5) * 2 * flight, tumble.after(a.turn().mixed(b.turn(), gone)),
                mix(a.sizeX(), b.sizeX(), gone) * size, mix(a.sizeY(), b.sizeY(), gone) * size,
                mix(a.sizeZ(), b.sizeZ(), gone) * size, own ? a.look() : b.look(), own ? a.kind() : b.kind()));
        }
        return blocks;
    }

    private static void jointFirst(List<Block> blocks) {
        for (int i = 0; i < blocks.size(); i++) {
            if (blocks.get(i).look() == Look.JOINT) Collections.swap(blocks, 0, i);
        }
    }

    /** How high above the altar floats what light and dark have become together. It is the joint of the body that rises. */
    public static final double NOTHING_HEIGHT = 1.5;
    /** How large it is there. */
    public static final double NOTHING_SIZE = 0.62;

    /** It grows out of the altar, from the bottom to the top. */
    private static List<Block> rising(Plan plan, double beat) {
        List<Block> blocks = new ArrayList<>();
        for (Block block : standing(plan.cells(), plan.to)) {
            boolean joint = block.look() == Look.JOINT;
            double high = clamp(block.y() / plan.body.height, 0, 1);
            double part = joint ? ease(beat, 0.2, 2.4) : ease(beat, 0.1 + 2.2 * high + 0.3 * scatter(block.x(), block.y(), block.z()), 0.8);
            if (part <= 0 && !joint) continue;
            blocks.add(block.moved(block.x() * part, mix(joint ? NOTHING_HEIGHT : 0.2, block.y(), part), block.z() * part,
                joint ? mix(NOTHING_SIZE / block.sizeX(), 1, part) : part));
        }
        return blocks;
    }

    private static List<Block> rolling(Plan plan, double beat) {
        BossBody body = plan.body;
        Pose pose = pose(plan, beat);
        double angle = rolled(beat) * CIRCLE / 3 - 6 * DEGREE * ease(beat, 1, SNAP) * (1 - ease(beat, 2, 0.1));
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        double lowest = Double.MAX_VALUE;
        for (Cell cell : body.line) lowest = Math.min(lowest, (cell.u() - body.lineU) * sin + (cell.y() - body.lineY) * cos);
        Pose upright = pose.straight();
        List<Block> blocks = new ArrayList<>();
        for (Cell cell : body.line) {
            double du = cell.u() - body.lineU;
            double dy = cell.y() - body.lineY;
            double[] at = upright.place(body.lineU + du * cos - dy * sin, du * sin + dy * cos - lowest + 0.45, cell.n());
            blocks.add(Block.cube(at[0], at[1], at[2], Turn.of(pose.yaw(), 0, angle + cell.angle()), cell.size(), cell.look()));
        }
        return blocks;
    }

    private static List<Block> sweeping(Plan plan, double beat, boolean loose) {
        if (plan.wheel) return rigid(plan.cells(), plan, beat, loose);
        double held = ease(beat, 0, SNAP) * (1 - ease(beat, 4, SNAP));
        return rigid(plan.cells().stream().map(cell -> closed(cell, held)).toList(), plan, beat, loose);
    }

    /** Whatever form the line has, it closes like a fan about its foot. */
    private static Cell closed(Cell cell, double part) {
        double angle = Math.atan2(cell.u(), cell.y());
        double turn = angle * (SWEEP_WIDTH / RIGHT - 1) * part;
        double away = Math.hypot(cell.u(), cell.y());
        return new Cell(Math.sin(angle + turn) * away, Math.cos(angle + turn) * away, cell.n(), cell.angle() - turn,
            cell.size(), cell.delay(), cell.look());
    }

    /** The look of blocks it calls up. */
    private static Look look(Plan plan, double a, double b, double c) {
        return plan.shape.drift().look(a + plan.shape.paint(), b, c);
    }

    private static final double SPIKE_STEP = 0.93;

    private static List<Block> spike(Plan plan, double beat, boolean loose) {
        List<Block> blocks = rigid(plan.cells(), plan, beat, loose);
        double out = clamp((beat - 2) / 0.15, 0, 1) * (1 - ease(beat, 3, SNAP));
        if (out <= 0) return blocks;
        double[] tip = pose(plan, beat).place(plan.body.tip[0], plan.body.tip[1], 0);
        for (Spot end : plan.isHigh() ? plan.ends : List.of(plan.end)) addSpike(plan, tip, end, out, blocks);
        return blocks;
    }

    private static void addSpike(Plan plan, double[] tip, Spot end, double out, List<Block> blocks) {
        double dx = end.x() - tip[0];
        double dy = plan.drop + 0.2 - tip[1];
        double dz = end.z() - tip[2];
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz) + 0.5;
        Turn turn = Turn.towards(dx, dy, dz);
        // It slides out of the corner, foremost block first.
        for (int i = 0; i * SPIKE_STEP < length * out; i++) {
            double part = (length * out - i * SPIKE_STEP) / length;
            blocks.add(Block.cube(tip[0] + dx * part, tip[1] + dy * part, tip[2] + dz * part, turn, 0.88, look(plan, i, 2, 0)));
        }
    }

    /** The surface follows the way it cuts, also where that is bent. Further lanes are black copies. */
    private static List<Block> cutting(Plan plan, double beat) {
        int warning = plan.move.warningBeats();
        Pose pose = pose(plan, beat);
        double bend = plan.bend * ease(beat, 1, SNAP) * (1 - ease(beat, warning + 1, SNAP));
        List<Block> blocks = new ArrayList<>();
        for (int lane = 0; lane < plan.lanes.length; lane++) {
            if (lane > 0 && (beat < warning - 0.3 || beat > warning + 1)) continue;
            for (Cell cell : lane > 0 ? plan.body.surface : flattened(plan.cells(), pose.depth())) {
                double u = cell.u() * Math.cos(pose.roll()) - cell.y() * Math.sin(pose.roll());
                double y = cell.u() * Math.sin(pose.roll()) + cell.y() * Math.cos(pose.roll());
                double[] at = follow(pose.x(), pose.z(), pose.yaw() - RIGHT, bend, -u);
                double side = plan.lanes[lane] + (lane > 0 ? 0 : cell.n() * pose.thickness());
                double yaw = at[2] + RIGHT;
                double wide = lane > 0 ? cell.size() : narrowed(cell, pose.depth());
                blocks.add(new Block(at[0] + side * Math.sin(yaw), y, at[1] + side * Math.cos(yaw), Turn.of(yaw, 0, pose.roll()), wide, wide, cell.size(),
                    lane > 0 ? Look.VOID : cell.look()));
            }
        }
        return blocks;
    }

    /** Where two mounds meet, only the higher one is there. */
    private static void addMounds(Plan plan, double beat, List<Block> blocks) {
        Map<Footprint, Double> heights = new LinkedHashMap<>();
        Set<Footprint> risen = new HashSet<>();
        for (Mound mound : plan.mounds) {
            double age = beat - mound.beat();
            if (age < 0 || age > 3.1) continue;
            for (double[] column : moundColumns(plan, mound)) {
                double shiver = age > 1 ? 0.12 * Math.abs(Math.sin(age * 25)) : 0;
                double height = age < 2 ? (0.35 * Math.min(1, age) + shiver) * (1 - column[2] / plan.width * 0.6)
                    : column[3] * clamp((age - 2) / 0.12, 0, 1) * (1 - ease(age, 2.65, 0.4));
                Footprint place = new Footprint(column[0], mound.y(), column[1]);
                if (height < 0.05 || height <= heights.getOrDefault(place, 0.0)) continue;
                heights.put(place, height);
                if (age < 2) risen.remove(place);
                else risen.add(place);
            }
        }
        heights.forEach((place, height) -> {
            if (!risen.contains(place)) blocks.add(new Block(place.x(), place.y() + height / 2, place.z(), Turn.NONE, 0.98, height, 0.98, Look.GROUND));
            else for (int y = 0; y < height; y++) {
                double size = Math.min(1, height - y);
                blocks.add(new Block(place.x(), place.y() + y + size / 2, place.z(), Turn.NONE, 0.96, size, 0.96, look(plan, place.x(), place.z(), y)));
            }
        });
    }

    /** The columns of ground that rise: x, z, how far from the middle and how high at most. */
    private static List<double[]> moundColumns(Plan plan, Mound mound) {
        List<double[]> columns = new ArrayList<>();
        for (int i = -3; i <= 3; i++) {
            for (int j = -3; j <= 3; j++) {
                double away = Math.hypot(i, j);
                if (away < plan.width) columns.add(new double[] {mound.x() + i, mound.z() + j, away, 1.5 + 5.5 * (1 - away / plan.width)});
            }
        }
        return columns;
    }

    /** The middle of the hypercube is this high, so that its lower edges lie on the ground. */
    private static final double HYPERCUBE_HEIGHT = 4.25;

    private static List<Block> hypercube(Plan plan, Spot spot, double yaw, double angle) {
        return placed(tinted(plan, plan.hypercube.at(angle)), spot, HYPERCUBE_HEIGHT, yaw);
    }

    /** What is not its body, but made of the same element. */
    private static List<Block> tinted(Plan plan, List<Block> blocks) {
        List<Block> result = new ArrayList<>(blocks.size());
        for (Block block : blocks) {
            Look look = plan.shape.drift().tinted(block.look(), plan.shape.paint());
            result.add(new Block(block.x(), block.y(), block.z(), block.turn(), block.sizeX(), block.sizeY(), block.sizeZ(), look));
        }
        return result;
    }

    /** Quarter turns the hypercube has made. */
    private static double everted(double beat) {
        double quarters = 0;
        for (int i = 0; i < 4; i++) quarters += ease(beat, 2 + i, 0.7);
        return quarters;
    }

    private static List<Block> everting(Plan plan, double beat) {
        if (beat < 1.6) return changing(standing(plan.cells(), plan.from.straight()), hypercube(plan, plan.from.spot(), plan.yaw, 0), beat / 1.6);
        if (beat >= 6) return changing(hypercube(plan, plan.end, plan.yaw, 0), standing(plan.cells(), plan.to), (beat - 6) / 1.4);
        double quarters = everted(beat);
        return hypercube(plan, plan.from.spot().mixed(plan.end, quarters / 4), plan.yaw, quarters * RIGHT);
    }

    private static List<Block> passing(Plan plan, double beat) {
        List<Block> blocks = new ArrayList<>();
        if (beat < 0.6 || beat >= 6) {
            Pose pose = beat < 0.6 ? plan.from.straight() : plan.to;
            double gone = beat < 0.6 ? ease(beat, 0, 0.55) : 1 - ease(beat, 6, 0.6);
            double[] joint = pose.place(-0.5, 1.5, 0);
            for (Block block : standing(plan.cells(), pose)) {
                blocks.add(block.moved(mix(block.x(), joint[0], gone), mix(block.y(), joint[1], gone), mix(block.z(), joint[2], gone), 1 - gone + 0.001));
            }
            return blocks;
        }
        if (beat < 3) return blocks;
        int joint = 0;
        double farthest = -1;
        for (CutCell cell : plan.bubbles.at((beat - 4.5) / 1.5)) {
            double x = cell.x();
            double z = cell.z();
            double y = plan.middle + cell.y();
            if (y <= -0.6) continue;
            if (y > 0.4 && y < 3 && Math.hypot(x, z) > farthest - 0.01) {
                joint = blocks.size();
                farthest = Math.hypot(x, z);
            }
            blocks.add(Block.cube(plan.end.x() + x, y, plan.end.z() + z, Turn.NONE, 0.985,
                plan.shape.drift().tinted(cell.look(), plan.shape.paint())));
        }
        if (!blocks.isEmpty()) {
            Block block = blocks.get(joint);
            blocks.set(joint, Block.cube(block.x(), block.y(), block.z(), block.turn(), block.sizeX(), Look.JOINT));
        }
        return blocks;
    }

    private static List<Block> unfolding(Plan plan, double beat) {
        double fold = RIGHT * (1 - squared(clamp((beat - 2.35) / 0.65, 0, 1)) * (1 - ease(beat, 8, 0.4)));
        List<Block> net = placed(tinted(plan, plan.net.at(fold)), plan.end, 0, plan.yaw);
        if (beat < 1.6) return changing(standing(plan.cells(), plan.from.straight()), net, beat / 1.6);
        return beat > 8.4 ? changing(net, standing(plan.cells(), plan.to), (beat - 8.4) / 0.6) : net;
    }

    private static List<Block> wrapping(Plan plan, double beat, boolean loose) {
        List<Block> blocks = rigid(plan.cells(), plan, beat, loose);
        if (beat < 3) return blocks;
        blocks.replaceAll(block -> {
            Spot spot = opposite(plan, block.x(), block.z());
            return block.moved(spot.x(), block.y(), spot.z(), 1);
        });
        if (beat < 5) return blocks;
        // It has arrived and straightens out.
        double part = ease(beat, 5, 0.8);
        Pose pose = plan.after();
        List<Cell> cells = flattened(plan.cells(), pose(plan, beat).depth());
        for (int i = 0; i < blocks.size(); i++) {
            Block block = blocks.get(i);
            Block to = block(loose ? seething(cells.get(i), beat, pose) : cells.get(i), pose);
            blocks.set(i, new Block(mix(block.x(), to.x(), part), mix(block.y(), to.y(), part), mix(block.z(), to.z(), part),
                block.turn().mixed(to.turn(), part),
                mix(block.sizeX(), to.sizeX(), part), mix(block.sizeY(), to.sizeY(), part), mix(block.sizeZ(), to.sizeZ(), part), block.look()));
        }
        return blocks;
    }

    /** Whatever leaves the arena along the open way is back at its other end. */
    private static Spot opposite(Plan plan, double x, double z) {
        double along = x * plan.outside.x() + z * plan.outside.z();
        double side = x * plan.outside.z() - z * plan.outside.x();
        double edge = Math.sqrt(Math.max(0, ARENA * ARENA - side * side));
        if (Math.abs(along) <= edge || edge == 0) return new Spot(x, z);
        double back = 2 * edge * Math.signum(along);
        return new Spot(x - plan.outside.x() * back, z - plan.outside.z() * back);
    }

    private static List<Block> shifting(Plan plan, double beat) {
        List<Block> blocks = new ArrayList<>();
        if (plan.phase == 1) {
            // Row after row, the line becomes a surface.
            double rows = beat / 4 * (plan.body.height + 2);
            List<Block> line = standing(plan.body.line, plan.to);
            jointFirst(line);
            line.stream().skip(1).filter(block -> block.y() > rows).forEach(blocks::add);
            for (int i = 0; i < plan.body.surface.size(); i++) {
                Cell cell = plan.body.surface.get(i);
                double here = clamp((rows - cell.y() - scatter(i, 1, 0) * 0.8) / 1.2, 0, 1);
                Block block = block(cell, plan.to);
                if (cell.look() == Look.JOINT) blocks.addAll(changing(new ArrayList<>(line.subList(0, 1)), new ArrayList<>(List.of(block)), here));
                if (here <= 0 || cell.look() == Look.JOINT) continue;
                blocks.add(block.moved(block.x(), block.y() + squared(1 - here) * 4, block.z(), Math.min(1, here * 2)));
            }
            return blocks;
        }
        if (plan.phase == 2) {
            // It falls over, grows thick and gets up again.
            double tilt = RIGHT * squared(clamp((beat - 0.6) / 0.4, 0, 1)) * (1 - ease(beat, 3, 0.8));
            double depth = ease(beat, 1.4, 1.4);
            Pose pose = plan.to.tilted(tilt).deep(depth).lifted((0.5 + 2 * depth) * Math.sin(tilt));
            for (Cell cell : beat < 1 ? plan.body.surface : flattened(plan.body.solid, depth)) {
                blocks.add(block(cell, pose));
            }
            return blocks;
        }
        // It shows once what it is now, and takes its body again.
        List<Block> solid = standing(plan.body.solid, plan.to);
        if (beat < 1.8) return changing(solid, hypercube(plan, plan.to.spot(), plan.to.yaw(), 0), beat / 1.8);
        if (beat < 3.2) return hypercube(plan, plan.to.spot(), plan.to.yaw(), ease(beat, 2, 1) * RIGHT);
        return changing(hypercube(plan, plan.to.spot(), plan.to.yaw(), 0), solid, (beat - 3.2) / 1.6);
    }

    private static List<Block> twisting(Plan plan, double beat) {
        return plan.change().at(pose(plan, beat), beat);
    }

    /** It draws itself together, and all blocks fly to their places in the new body. */
    private static List<Block> reshaping(Plan plan, double beat) {
        if (beat < 0.6) return rigid(plan.cells(), plan, beat, false);
        return changing(standing(plan.cells(), plan.to), standing(plan.nextCells(), plan.to), (beat - 0.6) / 2.4);
    }

    private static final int MOST_WORK = 420;

    /** For the first time it makes something without a mistake: what someone has built, larger. Then every block goes back where it came from. */
    private static List<Block> scattering(Plan plan, double beat) {
        List<Cell> work = plan.start.work().isEmpty() ? plan.body.surface.stream().filter(cell -> cell.look() != Look.JOINT).toList()
            : BossForms.enlarged(plan.start.work(), MOST_WORK);
        List<Block> body = standing(work, plan.to);
        if (beat < 3) return changing(standing(plan.body.solid, plan.to), body, beat / 3);
        double part = clamp((beat - 7) / 5, 0, 1);
        List<Block> blocks = new ArrayList<>();
        for (int i = 0; i < body.size(); i++) {
            Block block = body.get(i);
            double gone = ease(part, scatter(i, 4, 0) * 0.5, 0.5);
            if (gone >= 1) continue;
            double angle = scatter(i, 6, 0) * CIRCLE;
            double away = 6 + scatter(i, 7, 0) * 22;
            blocks.add(block.moved(mix(block.x(), Math.cos(angle) * away, gone), mix(block.y(), 0.5, gone) + Math.sin(Math.PI * gone) * 5,
                mix(block.z(), Math.sin(angle) * away, gone), 1));
        }
        return blocks;
    }

    // The ground a move warns of

    /** The middle of what someone has built. When everything else is gone it is still there. */
    public static final Spot REFUGE = new Spot(0, -5);
    /** So far from its middle, along x and along z, nothing is gone. */
    public static final double REFUGE_REACH = 5.5;

    /** Whether a move warns of the ground its own blocks will reach. Then nothing is struck anywhere else, not even by a corner. */
    private static boolean hasGround(Plan plan) {
        return switch (plan.move) {
            case ROLL, SPIKE, CUT, FLIP, ARC, EVERT, PASS, WRAP -> true;
            case SWEEP -> plan.wheel;
            default -> false;
        };
    }

    /**
     * Whether someone whose feet are at a place is where the move warns of, or at most {@code margin} to the side of it. In the air
     * this is a cut through the blow at their height.
     */
    public static boolean isShaded(Plan plan, double x, double y, double z, double margin) {
        if (isShadedAt(plan, plan.level(y), x, z, margin)) return true;
        for (Plan other : plan.others) {
            if (isShadedAt(other, other.level(y), x, z, margin)) return true;
        }
        return false;
    }

    /** The same as high as the player is it aims at. */
    private static boolean isBlack(Plan plan, double x, double z, double margin) {
        if (isShadedAt(plan, plan.drop, x, z, margin)) return true;
        for (Plan other : plan.others) {
            if (isShadedAt(other, other.drop, x, z, margin)) return true;
        }
        return false;
    }

    /** Up to where above its floor what comes down as a whole strikes; only on the ground it can be jumped over. */
    private static double top(Plan plan) {
        if (plan.isHigh()) return Double.MAX_VALUE;
        if (plan.move == Move.UNFOLD) return NET_HEIGHT + plan.drop;
        return plan.goal > 0 ? ABOVE + plan.drop : 0.95;
    }

    private static boolean isShadedAt(Plan plan, double level, double x, double z, double margin) {
        if (hasGround(plan)) return plan.ground().isNear(level, x, z, margin);
        switch (plan.move) {
            case ECHO:
                return isNear(plan, plan.way, x, level + plan.floor, z, plan.width + margin);
            case LOOP, SLAM: {
                if (level < BELOW || level >= top(plan)) return false;
                double[] at = plan.to.local(x, z);
                double reach = (plan.move == Move.LOOP ? 0.45 : 0.5) + margin;
                for (Cell cell : plan.cellsAround(at[0], at[1])) {
                    if (Math.abs(cell.u() - at[0]) < reach && Math.abs(cell.y() - at[1]) < reach) return true;
                }
                return false;
            }
            case UNFOLD: {
                if (level < BELOW || level >= top(plan)) return false;
                double[] at = Pose.standing(plan.end.x(), plan.end.z(), plan.yaw).local(x, z);
                for (double[] cube : plan.net.footprint) {
                    if (Math.abs(cube[0] - at[0]) < 2 + margin && Math.abs(cube[1] - at[1]) < 2 + margin) return true;
                }
                return false;
            }
            case SINK: {
                for (Mound mound : plan.mounds) {
                    if (Math.hypot(mound.x() - x, mound.z() - z) > plan.width + 1 + 2 * margin) continue;
                    double above = plan.isHigh() ? 0 : level + plan.floor - mound.y();
                    for (double[] column : moundColumns(plan, mound)) {
                        if (above < BELOW || above >= column[3]) continue;
                        if (Math.abs(column[0] - x) < 0.5 + margin && Math.abs(column[1] - z) < 0.5 + margin) return true;
                    }
                }
                return false;
            }
            case NULLIFY:
                return Math.max(Math.abs(x - REFUGE.x()), Math.abs(z - REFUGE.z())) > REFUGE_REACH;
            default:
                return false;
        }
    }

    /** Steps are walked again as high as they were. */
    private static boolean isNear(Plan plan, Collection<Footprint> way, double x, double y, double z, double distance) {
        double lowest = plan.isHigh() ? -DROP : BELOW;
        double highest = plan.isHigh() ? DROP : 2;
        for (Footprint step : way) {
            if (step.distance(x, z) < distance && y - step.y() >= lowest && y - step.y() < highest) return true;
        }
        return false;
    }

    /** The ground that blocks reach during a move, a quarter of a block fine, for each level someone may be at. Worked out once from the move itself. */
    private static final class Ground {
        private static final double GRAIN = 0.25;
        private static final int SIDE = (int) (2 * (ARENA + 1) / GRAIN);

        private final List<List<Block>> moments = new ArrayList<>();
        private final Map<Double, BitSet> levels = new HashMap<>();

        private Ground(Plan plan) {
            // Fewer moments than when it strikes: between two of them nothing goes farther than a player is wide.
            double[] contact = contact(plan.move);
            double step = Math.min(2, 2.5 / contact[2]) / plan.beatTicks();
            for (double beat = contact[0]; beat < contact[1]; beat += step) moments.add(strikingBlocks(plan, beat));
        }

        private BitSet at(double level) {
            return levels.computeIfAbsent(level, wanted -> {
                BitSet reached = new BitSet(SIDE * SIDE);
                for (List<Block> blocks : moments) {
                    for (Block block : blocks) mark(block, wanted, reached);
                }
                return reached;
            });
        }

        /** The same as {@link #touches} for all places, row by row: where a line of them enters the block and where it leaves it. */
        private static void mark(Block block, double level, BitSet reached) {
            double reach = Math.min(3, Math.sqrt(block.sizeX() * block.sizeX() + block.sizeY() * block.sizeY() + block.sizeZ() * block.sizeZ()) / 2 + REACH);
            if (block.y() - reach > level + 1.5 || block.y() + reach < level) return;
            double[][] axes = block.axes();
            int last = Math.min(SIDE - 1, column(block.x() + reach));
            for (double[] part : PLAYER) {
                double dy = level + part[0] - block.y();
                for (int i = Math.max(0, column(block.x() - reach)); i <= last; i++) {
                    double dx = place(i) - block.x();
                    double enters = -reach;
                    double leaves = reach;
                    for (double[] axis : axes) {
                        double at = dx * axis[0] + dy * axis[1];
                        double half = axis[3] / 2 + part[1];
                        if (Math.abs(axis[2]) < 1e-9) {
                            if (Math.abs(at) >= half) leaves = enters;
                            continue;
                        }
                        double one = (-half - at) / axis[2];
                        double two = (half - at) / axis[2];
                        enters = Math.max(enters, Math.min(one, two));
                        leaves = Math.min(leaves, Math.max(one, two));
                    }
                    int from = Math.max(0, column(block.z() + enters + GRAIN / 2));
                    int to = Math.min(SIDE, column(block.z() + leaves + GRAIN / 2));
                    if (enters < leaves && from < to) reached.set(i * SIDE + from, i * SIDE + to);
                }
            }
        }

        private static int column(double place) {
            return (int) Math.floor((place + ARENA + 1) / GRAIN);
        }

        private static double place(int column) {
            return (column + 0.5) * GRAIN - ARENA - 1;
        }

        private boolean isNear(double level, double x, double z, double margin) {
            BitSet reached = at(level);
            for (int i = Math.max(0, column(x - margin)); i <= Math.min(SIDE - 1, column(x + margin)); i++) {
                for (int j = Math.max(0, column(z - margin)); j <= Math.min(SIDE - 1, column(z + margin)); j++) {
                    if (reached.get(i * SIDE + j)) return true;
                }
            }
            return false;
        }
    }

    /** {@link Move#EVERT}: the middle of the ground inside the edges, 5 by 3.5 blocks, which moves with them and is safe from the ground up to the sky. */
    public static Spot clearing(Plan plan, double beat) {
        double way = Math.max(1e-9, plan.from.spot().distance(plan.end.x(), plan.end.z()));
        return plan.from.spot().mixed(plan.end, everted(beat) / 4 + 0.25 / way);
    }

    private static boolean isClear(Plan plan, double beat, double x, double z) {
        Spot middle = clearing(plan, beat);
        double way = Math.max(1e-9, plan.from.spot().distance(plan.end.x(), plan.end.z()));
        double alongX = (plan.end.x() - plan.from.x()) / way;
        double alongZ = (plan.end.z() - plan.from.z()) / way;
        double dx = x - middle.x();
        double dz = z - middle.z();
        return Math.abs(dx * alongX + dz * alongZ) <= 1.75 && Math.abs(dx * alongZ - dz * alongX) <= 2.5;
    }

    /** {@link Move#PRESS}: how far the ring of blocks is from the middle. It comes out a quarter of a beat after the landing. */
    public static double ring(double beat) {
        return 0.5 + (beat - 2.25) * 12;
    }

    /** {@link Move#PRESS}: who is less high above its floor is struck by the ring. */
    public static double ringHeight(Plan plan) {
        return plan.drop > 0 && plan.goal > 0 ? plan.drop + 1.5 : 0.6;
    }

    /**
     * A circle on the ground that has to be jumped over or left, instead of ground that turns black.
     *
     * @param direction 1 or -1 if the blow goes around once, with growing yaw or against it, from {@code yaw} on; 0 if it comes from the middle
     */
    public record Circle(Spot middle, double radius, double yaw, int direction) {
    }

    /** The circle that {@link Move#SWEEP} and {@link Move#PRESS} warn of; null for every other move. */
    public static Circle circle(Plan plan) {
        return switch (plan.move) {
            // As far as it reaches once it lies on the ground.
            case SWEEP -> plan.wheel ? null : new Circle(plan.to.spot(), REACH + aboveFloor(plan, 1.9, false).stream().filter(block -> block.y() < 2)
                .mapToDouble(block -> plan.to.spot().distance(block.x(), block.z()) + 0.7 * block.sizeX()).max().orElse(0), plan.to.yaw(), plan.direction);
            case PRESS -> new Circle(plan.to.spot(), plan.width + 0.3, 0, 0);
            default -> null;
        };
    }

    /** The circles of all of its bodies, that of its own first. */
    public static List<Circle> circles(Plan plan) {
        return Stream.concat(Stream.of(plan), plan.others.stream()).map(BossMoves::circle).filter(Objects::nonNull).toList();
    }

    /** {@link Move#WRAP}: the direction in which the arena is open; it is open on the opposite side, too. */
    public static Spot opening(Plan plan) {
        return plan.outside;
    }

    /** {@link Move#BEND}: the middle of the deep ground. */
    public static Spot deepGround(Plan plan) {
        return plan.end;
    }

    /** By how much deep ground slows whoever crosses it at a place: 1 is not at all. {@code strength} goes from 0 to 1. */
    public static double stride(Spot deepGround, double strength, double x, double z) {
        double distance = deepGround.distance(x, z);
        return 1 / (1 + 0.8 * strength * Math.exp(-distance * distance / 16));
    }

    /** {@link Move#WRAP}: where a player who walks out through the open edge comes in; null if there is no opening. */
    public static Spot passage(Plan plan, double beat, double x, double z) {
        double side = Math.abs(x * plan.outside.z() - z * plan.outside.x());
        if (plan.move != Move.WRAP || beat <= 1 || side >= 2.6 || Math.hypot(x, z) < ARENA - 0.5) return null;
        double along = x * plan.outside.x() + z * plan.outside.z();
        return new Spot(x - 2 * along * plan.outside.x(), z - 2 * along * plan.outside.z()).within(ARENA - 0.6);
    }

    // Whom it strikes

    /** From which beat to which beat the blocks themselves strike, and how often in a tick that is looked at. */
    private static double[] contact(Move move) {
        return switch (move) {
            case ROLL -> new double[] {2, 4.6, 5};
            case SWEEP -> new double[] {2, 2.99, 12};
            case SPIKE -> new double[] {2, 3, 3};
            case CUT -> new double[] {2, 2.6, 3};
            case ARC -> new double[] {3, 3.6, 4};
            case FLIP -> new double[] {3, 3.95, 8};
            case EVERT -> new double[] {2, 5.8, 2};
            case PASS -> new double[] {3, 5.99, 1};
            case WRAP -> new double[] {3, 4.9, 2};
            default -> new double[] {0, 0, 0};
        };
    }

    private static List<Block> strikingBlocks(Plan plan, double beat) {
        List<Block> blocks = aboveFloor(plan, beat, false);
        if (plan.move != Move.SPIKE) return blocks;
        // Of a spike only what stabs strikes, not the body it comes from. In the air it does not matter how steep it is.
        return blocks.subList(plan.cells().size(), blocks.size()).stream()
            .map(block -> plan.isHigh() ? block.moved(block.x(), plan.drop + 0.7, block.z(), 1) : block).toList();
    }

    /** What can strike someone during one tick. Work it out once and ask it for everyone. */
    public static final class Contact {
        private final Plan plan;
        private final int tick;
        private final double beat;
        private final List<List<Block>> moments = new ArrayList<>();
        private final List<Contact> others;

        public Contact(Plan plan, int tick) {
            this.plan = plan;
            this.tick = tick;
            this.beat = (double) tick / plan.beatTicks();
            this.others = plan.others.stream().map(other -> new Contact(other, tick)).toList();
            double[] contact = contact(plan.move);
            if (beat < contact[0] || beat >= contact[1]) return;
            for (int i = 0; i < contact[2]; i++) {
                moments.add(strikingBlocks(plan, (tick + i / contact[2]) / plan.beatTicks()));
            }
        }

        /** Whether it strikes a player whose feet are at a place, {@code y} above the ground of the arena. */
        public boolean strikes(double x, double y, double z) {
            double above = plan.above(y);
            if (plan.move == Move.EVERT && isClear(plan, beat, x, z)) return false;
            for (List<Block> blocks : moments) {
                for (Block block : blocks) {
                    if (touches(block, x, above, z)) return !hasGround(plan) || isShaded(plan, x, y, z, REACH);
                }
            }
            for (Contact other : others) {
                if (other.strikes(x, y, z)) return true;
            }
            int strike = plan.move.warningBeats();
            // In the air what has come down, and what has been cut, stays for a beat; whoever flies into it is struck.
            boolean now = plan.isHigh() ? beat >= strike && beat < strike + 1 : tick == strike * plan.beatTicks();
            return switch (plan.move) {
                case CUT, ARC -> plan.isHigh() && now && beat >= strike + 0.6 && isShaded(plan, x, y, z, REACH);
                case SLAM, LOOP, UNFOLD -> now && above >= BELOW && above < top(plan) && isShaded(plan, x, y, z, REACH);
                case NULLIFY -> now && isShaded(plan, x, y, z, REACH);
                case PRESS -> ringStrikes(x, above, z);
                case SINK -> moundStrikes(x, y, z);
                case ECHO -> echoStrikes(x, y, z);
                default -> false;
            };
        }

        private boolean ringStrikes(double x, double y, double z) {
            double ring = ring(beat);
            double distance = plan.to.spot().distance(x, z);
            return beat >= 2.25 && ring < plan.width && y >= BELOW && y < ringHeight(plan) && distance > ring - 0.8
                && distance < Math.min(plan.width, ring + 12.0 / plan.beatTicks()) + 0.3;
        }

        private boolean moundStrikes(double x, double y, double z) {
            for (Mound mound : plan.mounds) {
                double age = beat - mound.beat();
                if (age < 2 || age >= 2.6) continue;
                for (double[] column : moundColumns(plan, mound)) {
                    if (Math.abs(column[0] - x) < 0.5 + REACH && Math.abs(column[1] - z) < 0.5 + REACH
                        && (plan.isHigh() || y - mound.y() >= BELOW && y - mound.y() < column[3])) return true;
                }
            }
            return false;
        }

        private boolean echoStrikes(double x, double y, double z) {
            if (beat < 2 || beat >= 4) return false;
            int count = plan.way.size();
            int first = (int) Math.floor((beat - 2) / 2 * count);
            int last = (int) Math.ceil((beat + 1.0 / plan.beatTicks() - 2) / 2 * count);
            return isNear(plan, plan.way.subList(Math.min(first, count), Math.min(last, count)), x, y, z, plan.width + 0.1);
        }
    }

    /** Whether a block touches a player whose feet are at a place. */
    private static boolean touches(Block block, double x, double y, double z) {
        if (Math.abs(block.x() - x) > 3 || Math.abs(block.z() - z) > 3 || block.y() > y + 3.5 || block.y() < y - 2.5) return false;
        for (double[] part : PLAYER) {
            if (block.contains(x, y + part[0], z, part[1])) return true;
        }
        return false;
    }

    /** Whether the standing or fallen body is in the way of a player whose feet are at a place, seen from its floor. */
    private static boolean isSolidAt(Plan plan, double beat, double x, double y, double z) {
        boolean stands = switch (plan.move) {
            case STEP, COUNT_IN, REST, PRESS, SLAM, CUT, BEND, ECHO -> plan.phase > 1;
            default -> false;
        };
        if (!stands || y < -1.8) return false;
        Pose pose = pose(plan, beat);
        double[] at = pose.local(x, z);
        double reach = 0.5 + 0.3;
        List<Cell> cells = plan.move == Move.STEP && beat > 0.5 ? plan.nextCells() : plan.cells();
        if (pose.tilt() > 80 * DEGREE) {
            return y < 1 && cells.stream().anyMatch(cell -> Math.abs(cell.u() - at[0]) < reach && Math.abs(cell.y() - at[1]) < reach);
        }
        return Math.abs(pose.tilt()) < 0.4 && pose.lift() < 1.2 && Math.abs(pose.roll()) < 0.2 && pose.depth() > 0.5 && y < 9
            && cells.stream().anyMatch(cell -> cell.y() < Math.max(0, y) + 2 && cell.y() > y - 0.5 && Math.abs(cell.u() - at[0]) < reach && Math.abs(cell.n() - at[1]) < reach);
    }
}
