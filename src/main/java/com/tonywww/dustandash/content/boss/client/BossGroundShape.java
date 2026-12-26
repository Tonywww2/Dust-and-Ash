package com.tonywww.dustandash.content.boss.client;

import com.tonywww.dustandash.content.boss.client.BossClient.Frame;
import com.tonywww.dustandash.content.boss.rules.BossForms.Turn;
import com.tonywww.dustandash.content.boss.rules.BossMoves;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Circle;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Footprint;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Mound;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Move;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Plan;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Spot;
import com.tonywww.dustandash.platform.client.BlockTextures;
import com.tonywww.dustandash.platform.client.WorldShape;
import org.jetbrains.annotations.Nullable;

import java.util.BitSet;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;

/**
 * What a move does to the ground: it is gone, with a white edge, wherever the move will strike. A blow over the whole
 * ground, which has to be jumped over, only shows how far it reaches. Holes and white never lie on top of each other. For who is
 * in the air see {@link BossAirShape}.
 *
 * @param deepGround the middle of the ground that takes longer to cross, see {@link Move#BEND}
 * @param deepness   how deep it is, from 0 to 1
 * @param mode       {@link Mode#HOLES} for what is black, {@link Mode#BLOCKS} for all the rest
 */
record BossGroundShape(Frame frame, @Nullable Spot deepGround, double deepness, Mode mode) implements WorldShape {
    /** How high everything is above the ground, so that none of it flickers. */
    private static final double RIM_HEIGHT = 0.015;
    private static final double INK_HEIGHT = 0.03;
    private static final double LINE_HEIGHT = 0.045;
    private static final double LINE = 0.16;
    /** The blackness runs out from the foot of the boss within this part of a beat. */
    private static final double SPREADS = 0.4;
    /** When everything is gone, it runs out from the middle for this many beats. */
    private static final double SPREADS_AT_LAST = 7.6;
    private static final double FARTHEST = 34;
    private static final double DOOR_HEIGHT = 13;
    private static final double DOOR_HEIGHT_IN_THE_AIR = 70;
    private static final double DOOR_ANGLE = 0.19;
    private static final double DOOR_DISTANCE = BossMoves.ARENA + 0.6;
    /** The grid on deep ground: up to this far from its middle, and the shade and the width of its lines. */
    private static final double GRID = 9;
    private static final int GRID_SHADE = 0x282828;
    private static final double GRID_LINE = 0.06;
    private static final int GRAIN = 8;

    private static final Map<Plan, Work> WORKS = new WeakHashMap<>();

    /** Draws a corner of a flat piece at the height it was made for. */
    @FunctionalInterface
    interface Pen {
        void corner(double x, double z, boolean white);
    }

    /** The ink of a plan and what is needed to see whether it is still up to date. */
    private static final class Work {
        private record Key(double level, double goal, int mounds) {
        }

        private final List<Circle> circles;
        private CompletableFuture<Ink> next = CompletableFuture.completedFuture(null);
        private Key key;
        private Ink ink;

        private Work(Plan plan) {
            circles = BossMoves.circles(plan);
        }

        /** Works it out on another thread, on a plan of its own: it can take as long as several frames. Until then the last one stays. */
        @Nullable
        private Ink ink(Plan plan, double y) {
            if (!plan.move().isAttack() || !circles.isEmpty()) {
                return null;
            }
            Key wanted = new Key(plan.level(y), plan.goal(), plan.mounds().size());
            if (next.isDone()) {
                ink = next.join();
                if (!wanted.equals(key)) {
                    key = wanted;
                    Plan own = plan.copy();
                    next = CompletableFuture.supplyAsync(() -> new Ink(own, y));
                }
            }
            return ink;
        }
    }

    /** The arena in squares: which of them are black at a height, and which of the others are next to a black one. */
    static final class Ink {
        private final Squares fine;
        /** The same in squares twice as wide, to be drawn many times; null if one is enough. */
        @Nullable
        private final Squares coarse;

        private Ink(Plan plan, double y) {
            BitSet black = new BitSet();
            int side = Squares.side(GRAIN);
            for (int square = 0; square < side * side; square++) {
                double x = Squares.place(square % side, GRAIN);
                double z = Squares.place(square / side, GRAIN);
                if (Math.hypot(x, z) < BossMoves.ARENA + 0.5 && BossMoves.isShaded(plan, x, y, z, 0)) {
                    black.set(square);
                }
            }
            fine = new Squares(black, GRAIN);
            if (isStacked(plan)) {
                BitSet half = new BitSet();
                black.stream().filter(square -> square % side % 2 == 0 && square / side % 2 == 0)
                    .forEach(square -> half.set(square / side / 2 * (side / 2) + square % side / 2));
                coarse = new Squares(half, GRAIN / 2);
            } else {
                coarse = null;
            }
        }

        private boolean isBlack(double x, double z) {
            int column = (int) Math.floor((x + BossMoves.ARENA + 1) * GRAIN);
            int row = (int) Math.floor((z + BossMoves.ARENA + 1) * GRAIN);
            return column >= 0 && row >= 0 && column < Squares.side(GRAIN) && fine.black.get(row * Squares.side(GRAIN) + column);
        }
    }

    /** Squares of which {@code grain} are as wide as a block. Those next to each other in a row are drawn as one. */
    private static final class Squares {
        private final int grain;
        private final int side;
        private final BitSet black;
        private final int[] blackRows;
        private final int[] whiteRows;

        private Squares(BitSet black, int grain) {
            this.grain = grain;
            this.side = side(grain);
            this.black = black;
            BitSet white = new BitSet();
            black.stream().flatMap(square -> IntStream.of(square - 1, square + 1, square - side, square + side)).filter(square -> square >= 0 && !black.get(square))
                .forEach(white::set);
            this.blackRows = rows(black);
            this.whiteRows = rows(white);
        }

        private static int side(int grain) {
            return (int) (BossMoves.ARENA + 1) * 2 * grain;
        }

        /** The middle of a square. */
        private static double place(int number, int grain) {
            return (number + 0.5) / grain - BossMoves.ARENA - 1;
        }

        /** Row, first square and the one after the last, for each piece of a row. */
        private int[] rows(BitSet squares) {
            IntStream.Builder rows = IntStream.builder();
            for (int first = squares.nextSetBit(0); first >= 0; ) {
                int row = first / side;
                int end = Math.min(squares.nextClearBit(first), (row + 1) * side);
                rows.add(row).add(first - row * side).add(end - row * side);
                first = squares.nextSetBit(end);
            }
            return rows.build().toArray();
        }
    }

    /** A part of a row, from one place to another; empty if the second one is not greater. */
    private record Part(double from, double to) {
        private Part within(Part other) {
            return new Part(Math.max(from, other.from), Math.min(to, other.to));
        }

        private boolean isEmpty() {
            return to - from < 1e-4;
        }
    }

    /** The safe ground of {@link Move#EVERT}: a rectangle that looks along {@code yaw}. */
    private record Clearing(Spot middle, double yaw, double halfWidth, double halfLength) {
        @Nullable
        private static Clearing of(Plan plan, double beat) {
            if (plan.move() != Move.EVERT) {
                return null;
            }
            Spot from = plan.foot(0);
            Spot to = plan.foot(plan.move().beats());
            double part = Math.min(1, beat / SPREADS);
            return new Clearing(BossMoves.clearing(plan, beat), Math.atan2(to.x() - from.x(), to.z() - from.z()), 2.6 * part, 1.85 * part);
        }

        /** What of the row at {@code z} is in it. */
        private Part at(double z) {
            double away = z - middle.z();
            return between(Math.cos(yaw), -Math.sin(yaw) * away, halfWidth).within(between(Math.sin(yaw), Math.cos(yaw) * away, halfLength));
        }

        /** Where {@code slope * (x - middle) + rest} is at most {@code half} away from 0. */
        private Part between(double slope, double rest, double half) {
            if (Math.abs(slope) < 1e-9) {
                return Math.abs(rest) < half ? new Part(-FARTHEST, FARTHEST) : new Part(0, 0);
            }
            double one = middle.x() + (-half - rest) / slope;
            double other = middle.x() + (half - rest) / slope;
            return new Part(Math.min(one, other), Math.max(one, other));
        }
    }

    BossGroundShape holes() {
        return new BossGroundShape(frame, deepGround, deepness, Mode.HOLES);
    }

    /** What to draw of the ground that a move warns of at a height above it; null if there is nothing, or if it is still worked out. */
    @Nullable
    static Ink ink(Plan plan, double beat, double y) {
        return beat < end(plan.move()) ? WORKS.computeIfAbsent(plan, Work::new).ink(plan, y) : null;
    }

    private static List<Circle> circles(Plan plan, double beat) {
        return beat < end(plan.move()) ? WORKS.computeIfAbsent(plan, Work::new).circles : List.of();
    }

    /** Whether a place is black by now for a player who is so high. */
    static boolean isBlack(Frame frame, double x, double z) {
        Ink ink = ink(frame.plan(), frame.beat(), height(frame));
        return ink != null && ink.isBlack(x, z);
    }

    /** At which height the ground is looked at: that of the player, once they are in the air. */
    static double height(Frame frame) {
        return isInTheAir(frame) ? frame.viewer().y() : 0;
    }

    /** Whether the ink is not drawn on the ground. In the end there is only the ground. */
    static boolean isInTheAir(Frame frame) {
        return frame.isUp() && frame.plan().move() != Move.NULLIFY;
    }

    /** Whether the same ground is black from bottom to top, and flying up or down does not help. */
    static boolean isStacked(Plan plan) {
        return plan.isHigh() && plan.reachesToTheSky();
    }

    /** Until when the ground warns: the strike itself has to be seen, too. */
    private static double end(Move move) {
        return switch (move) {
            case PRESS -> 2;
            case CUT -> 2.5;
            case SPIKE -> 2.6;
            case LOOP, SWEEP, SLAM -> 3;
            case UNFOLD -> 3.05;
            case ARC -> 3.6;
            case FLIP -> 3.95;
            case ECHO -> 4.2;
            case ROLL -> 4.6;
            case SINK, WRAP -> 5;
            case EVERT -> 5.8;
            case PASS -> 6;
            case NULLIFY -> 9;
            default -> 0;
        };
    }

    @Override
    public void draw(Vertices vertices) {
        Boxes boxes = frame.boxes(vertices);
        Plan plan = frame.plan();
        double beat = frame.beat();
        double floor = plan.floor(beat);
        Ink ink = isInTheAir(frame) ? null : ink(plan, beat, 0);
        if (ink != null) {
            drawInk(frame, ink, pen(boxes, INK_HEIGHT), pen(boxes, LINE_HEIGHT), false, FARTHEST);
        }
        if (plan.move() == Move.WRAP) {
            drawDoors(boxes, isInTheAir(frame) || floor > 1 ? DOOR_HEIGHT_IN_THE_AIR : DOOR_HEIGHT);
        }
        if (mode == Mode.HOLES) {
            if (plan.move() == Move.ECHO) {
                drawShadows(boxes);
            }
            return;
        }
        ring(pen(boxes, RIM_HEIGHT), new Spot(0, 0), BossMoves.ARENA, BossMoves.ARENA + LINE, 0, Math.PI * 2);
        if (floor < 1) {
            drawCircles(frame, pen(boxes, floor + LINE_HEIGHT));
        }
        if (deepness > 0) {
            drawDeepGround(boxes, deepGround);
        }
        if (plan.move() == Move.PRESS) {
            drawWave(boxes, floor);
        }
    }

    /** Only draws what this shape is for. */
    private Pen pen(Boxes boxes, double height) {
        return (x, z, white) -> {
            if (white && mode == Mode.BLOCKS) {
                boxes.plate(x, height, z, Boxes.WHITE);
            } else if (!white && mode == Mode.HOLES) {
                boxes.corner(x, height, z, 0, 255);
            }
        };
    }

    /**
     * @param line   draws what lies on the ink
     * @param coarse whether squares twice as wide will do
     * @param piece  no piece is longer than this
     */
    static void drawInk(Frame frame, Ink ink, Pen pen, Pen line, boolean coarse, double piece) {
        Plan plan = frame.plan();
        double beat = frame.beat();
        Spot from = plan.move() == Move.NULLIFY ? new Spot(0, 0) : plan.foot(0);
        double reach = switch (plan.move()) {
            case SINK -> FARTHEST;
            case NULLIFY -> (BossMoves.ARENA + 1) * Math.min(1, beat / SPREADS_AT_LAST);
            default -> FARTHEST * Math.min(1, beat / SPREADS);
        };
        Clearing clearing = Clearing.of(plan, beat);
        Squares squares = coarse ? ink.coarse : ink.fine;
        rows(squares, squares.blackRows, from, reach, clearing, pen, false, piece);
        rows(squares, squares.whiteRows, from, reach, clearing, pen, true, piece);
        if (clearing != null) {
            frame(line, clearing);
        }
    }

    private static void rows(Squares squares, int[] rows, Spot from, double reach, @Nullable Clearing clearing, Pen pen, boolean white, double piece) {
        double middle = BossMoves.ARENA + 1;
        for (int i = 0; i < rows.length; i += 3) {
            double north = (double) rows[i] / squares.grain - middle;
            double south = north + 1.0 / squares.grain;
            double z = (north + south) / 2;
            double half = Math.sqrt(Math.max(0, reach * reach - (z - from.z()) * (z - from.z())));
            Part part = new Part((double) rows[i + 1] / squares.grain - middle, (double) rows[i + 2] / squares.grain - middle)
                .within(new Part(from.x() - half, from.x() + half));
            Part hole = clearing == null ? new Part(0, 0) : clearing.at(z);
            if (hole.isEmpty()) {
                strip(pen, part, north, south, white, piece);
            } else {
                strip(pen, part.within(new Part(-FARTHEST, hole.from)), north, south, white, piece);
                strip(pen, part.within(new Part(hole.to, FARTHEST)), north, south, white, piece);
            }
        }
    }

    private static void strip(Pen pen, Part part, double north, double south, boolean white, double piece) {
        if (part.isEmpty()) {
            return;
        }
        int pieces = (int) Math.ceil((part.to - part.from) / piece);
        for (int i = 0; i < pieces; i++) {
            double west = part.from + (part.to - part.from) * i / pieces;
            double east = part.from + (part.to - part.from) * (i + 1) / pieces;
            flat(pen, white, west, south, east, south, east, north, west, north);
        }
    }

    private static void frame(Pen pen, Clearing clearing) {
        double wide = clearing.halfWidth;
        double lengthy = clearing.halfLength;
        double line = LINE / 2;
        beam(pen, clearing, -wide - line, wide + line, lengthy - line, lengthy + line);
        beam(pen, clearing, -wide - line, wide + line, -lengthy - line, -lengthy + line);
        beam(pen, clearing, -wide - line, -wide + line, -lengthy + line, lengthy - line);
        beam(pen, clearing, wide - line, wide + line, -lengthy + line, lengthy - line);
    }

    /** From {@code left} to {@code right} across the clearing, from {@code near} to {@code far} along it. */
    private static void beam(Pen pen, Clearing clearing, double left, double right, double near, double far) {
        if (right <= left || far <= near) {
            return;
        }
        double sin = Math.sin(clearing.yaw);
        double cos = Math.cos(clearing.yaw);
        double x = clearing.middle.x();
        double z = clearing.middle.z();
        flat(pen, true, x + left * cos + far * sin, z - left * sin + far * cos, x + right * cos + far * sin, z - right * sin + far * cos,
            x + right * cos + near * sin, z - right * sin + near * cos, x + left * cos + near * sin, z - left * sin + near * cos);
    }

    /** How far the blow of each of its bodies reaches; if it goes around, the way it takes is drawn beforehand. */
    static void drawCircles(Frame frame, Pen pen) {
        for (Circle circle : circles(frame.plan(), frame.beat())) {
            ring(pen, circle.middle(), circle.radius(), circle.radius() + LINE, 0, Math.PI * 2);
            if (circle.direction() != 0) {
                double turned = circle.yaw() + circle.direction() * Math.PI * 2 * Math.min(1, frame.beat() / frame.plan().move().warningBeats());
                double inside = circle.radius() * 0.62;
                ring(pen, circle.middle(), inside, inside + 0.7, Math.min(circle.yaw(), turned), Math.max(circle.yaw(), turned));
            }
        }
    }

    /** A white ring or a part of one. */
    private static void ring(Pen pen, Spot around, double inside, double outside, double from, double to) {
        int pieces = (int) Math.ceil((to - from) / 0.07);
        for (int piece = 0; piece < pieces; piece++) {
            double one = from + (to - from) * piece / pieces;
            double other = from + (to - from) * (piece + 1) / pieces;
            flat(pen, true, around.x() + Math.sin(one) * inside, around.z() + Math.cos(one) * inside,
                around.x() + Math.sin(one) * outside, around.z() + Math.cos(one) * outside,
                around.x() + Math.sin(other) * outside, around.z() + Math.cos(other) * outside,
                around.x() + Math.sin(other) * inside, around.z() + Math.cos(other) * inside);
        }
    }

    /** Four corners, against the clock as seen from above; {@code places} are x and z in turn. */
    private static void flat(Pen pen, boolean white, double... places) {
        for (int corner = 0; corner < places.length; corner += 2) {
            pen.corner(places[corner], places[corner + 1], white);
        }
    }

    /** What stands on the ground comes up in a ring that gets wider. */
    private void drawWave(Boxes boxes, double floor) {
        double ring = BossMoves.ring(frame.beat());
        BlockTextures.Area ground = BlockTextures.of(frame.boss().ground());
        double most = BossMoves.ringHeight(frame.plan());
        for (Circle circle : WORKS.computeIfAbsent(frame.plan(), Work::new).circles) {
            if (frame.beat() < 2.25 || ring > circle.radius() + 0.5) {
                continue;
            }
            Spot from = circle.middle();
            int reach = (int) Math.ceil(ring + 2);
            for (int x = (int) Math.floor(from.x()) - reach; x <= from.x() + reach; x++) {
                for (int z = (int) Math.floor(from.z()) - reach; z <= from.z() + reach; z++) {
                    double away = Math.abs(from.distance(x, z) - ring);
                    double height = most * Math.cos(away * Math.PI / 2);
                    if (away < 1 && height > 0.05 && Math.hypot(x, z) < BossMoves.ARENA) {
                        int blocks = (int) Math.ceil(height);
                        for (int i = 0; i < blocks; i++) {
                            boxes.box(x, floor + height * (i + 0.5) / blocks, z, Turn.NONE, 0.98, height / blocks, 0.98)
                                .textured(ground, Light.AROUND);
                        }
                    }
                }
            }
        }
    }

    /** The two black openings through which it leaves the arena and comes back. */
    private void drawDoors(Boxes boxes, double most) {
        double height = most * Boxes.eased(frame.beat() - 1, 0.8) * (1 - Boxes.eased(frame.beat() - 6, 0.7));
        if (height < 0.05) {
            return;
        }
        Spot opening = BossMoves.opening(frame.plan());
        double yaw = Math.atan2(opening.x(), opening.z());
        for (double side : new double[] {yaw, yaw + Math.PI}) {
            if (mode == Mode.HOLES) {
                int pieces = 14;
                for (int piece = 0; piece < pieces; piece++) {
                    wall(boxes, side + DOOR_ANGLE * (2.0 * piece / pieces - 1), side + DOOR_ANGLE * (2.0 * (piece + 1) / pieces - 1), height);
                }
            } else {
                for (double angle : new double[] {side - DOOR_ANGLE, side + DOOR_ANGLE}) {
                    boxes.box(Math.sin(angle) * DOOR_DISTANCE, height / 2, Math.cos(angle) * DOOR_DISTANCE, Boxes.turned(angle, 0), LINE, height, LINE).shining();
                }
            }
        }
    }

    private static void wall(Boxes boxes, double from, double to, double height) {
        double[][] corners = {{from, 0}, {to, 0}, {to, height}, {from, height}};
        for (double[] corner : corners) {
            boxes.corner(Math.sin(corner[0]) * DOOR_DISTANCE, corner[1], Math.cos(corner[0]) * DOOR_DISTANCE, 0, 255);
        }
    }

    /** {@link Move#ECHO}: the shadow of someone who walks where the player went. In the air there are three of them. */
    private void drawShadows(Boxes boxes) {
        double beat = frame.beat();
        List<Footprint> way = frame.plan().way();
        int shadows = frame.plan().isHigh() ? 3 : 1;
        int last = way.size() / shadows - 1;
        double size = 0.94 * Boxes.eased(beat - 0.3, 0.5);
        if (last < 1 || size < 0.05 || beat > 4.05) {
            return;
        }
        double at = Math.max(0, Math.min(1, (beat - 2) / 2)) * last;
        int step = Math.min(last - 1, (int) at);
        for (int shadow = 0; shadow < shadows; shadow++) {
            Footprint from = way.get(step * shadows + shadow);
            Footprint to = way.get((step + 1) * shadows + shadow);
            double part = at - step;
            person(boxes, from.x() + (to.x() - from.x()) * part, from.y() + (to.y() - from.y()) * part, from.z() + (to.z() - from.z()) * part,
                Math.atan2(to.x() - from.x(), to.z() - from.z()), beat < 2 ? 0 : Math.sin(at * 0.9) * 0.9, size);
        }
    }

    private static void person(Boxes boxes, double x, double y, double z, double yaw, double stride, double size) {
        limb(boxes, x, y, z, yaw, 0, size, 0, 2, 0.5, 0.5, 0.5);
        limb(boxes, x, y, z, yaw, 0, size, 0, 1.5, 0.5, 0.75, 0.25);
        limb(boxes, x, y, z, yaw, -stride, size, -0.37, 1.5, 0.22, 0.75, 0.24);
        limb(boxes, x, y, z, yaw, stride, size, 0.37, 1.5, 0.22, 0.75, 0.24);
        limb(boxes, x, y, z, yaw, stride, size, -0.13, 0.75, 0.24, 0.75, 0.24);
        limb(boxes, x, y, z, yaw, -stride, size, 0.13, 0.75, 0.24, 0.75, 0.24);
    }

    /** Hangs from ({@code side}, {@code top}) and swings by {@code swing}. */
    private static void limb(Boxes boxes, double x, double y, double z, double yaw, double swing, double size, double side, double top, double wide,
                             double high, double deep) {
        double down = -Math.cos(swing) * high / 2;
        double ahead = -Math.sin(swing) * high / 2;
        boxes.box(x + (side * Math.cos(yaw) + ahead * Math.sin(yaw)) * size, y + (top + down) * size, z + (ahead * Math.cos(yaw) - side * Math.sin(yaw)) * size,
            Boxes.turned(yaw, swing), wide * size, high * size, deep * size).hole();
    }

    /** Where the ground is deeper there is more of it: the lines between its blocks are closer to each other. */
    private void drawDeepGround(Boxes boxes, Spot middle) {
        // How far a place at each tenth of a block is from the middle for whoever walks there, as in BossMoves.stride.
        double[] ways = new double[(int) (GRID * 10) + 1];
        for (int i = 1; i < ways.length; i++) {
            double away = (i - 0.5) / 10;
            ways[i] = ways[i - 1] + 0.1 * (1 + 1.76 * deepness * Math.exp(-away * away / 16));
        }
        Pen pen = (x, z, white) -> boxes.plate(x, RIM_HEIGHT, z, GRID_SHADE);
        int most = (int) Math.ceil(ways[ways.length - 1]);
        for (int line = -most; line <= most; line++) {
            for (int along = -most; along < most; along++) {
                double across = Math.floor(middle.x()) + 0.5 + line - middle.x();
                segment(pen, middle, ways, across, along, across, along + 1);
                across = Math.floor(middle.z()) + 0.5 + line - middle.z();
                segment(pen, middle, ways, along, across, along + 1, across);
            }
        }
    }

    /** A piece of a line of the grid, given by how far its ends are from the middle for whoever walks there. */
    private void segment(Pen pen, Spot middle, double[] ways, double fromX, double fromZ, double toX, double toZ) {
        double from = closer(ways, Math.hypot(fromX, fromZ));
        double to = closer(ways, Math.hypot(toX, toZ));
        double x = middle.x() + fromX * from;
        double z = middle.z() + fromZ * from;
        double dx = middle.x() + toX * to - x;
        double dz = middle.z() + toZ * to - z;
        double length = Math.hypot(dx, dz);
        if (from == 0 || to == 0 || Math.hypot(x, z) > BossMoves.ARENA || Math.hypot(x + dx, z + dz) > BossMoves.ARENA) {
            return;
        }
        double fades = 1 - Boxes.eased(middle.distance(x, z) - GRID * 0.6, GRID * 0.4);
        double sideX = -dz / length * GRID_LINE / 2 * deepness * fades;
        double sideZ = dx / length * GRID_LINE / 2 * deepness * fades;
        flat(pen, false, x + sideX, z + sideZ, x + dx + sideX, z + dz + sideZ, x + dx - sideX, z + dz - sideZ, x - sideX, z - sideZ);
    }

    /** By which part of the way there a place is really away; 0 if it is outside of the grid. */
    private static double closer(double[] ways, double way) {
        int next = 1;
        while (next < ways.length && ways[next] < way) {
            next++;
        }
        return next == ways.length ? 0 : way < 1e-6 ? 1 : (next - (ways[next] - way) / (ways[next] - ways[next - 1])) / 10 / way;
    }
}
