package com.tonywww.dustandash.content.boss.rules;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.IntStream;

/**
 * Blocks, and what four-dimensional things show of themselves in three dimensions: a crooked hypercube, its net, and bubbles that
 * pass through space. Nothing here knows the game. Lengths are in blocks; y points up and the ground is at 0.
 */
public final class BossForms {
    private static final String LOOKS = "scpbdlm";

    /** What a block of the body is made of. {@link #VOID} is plain black, {@link #GROUND} is what lies below the arena. */
    public enum Look {
        STONE, COBBLESTONE, PLANKS, BRICKS, DIRT, LOG, MOSS, GROUND, VOID, JOINT, LEAVES, IRON, CUT_STONE, ICE, PRISMARINE, TERRACOTTA, MAGMA,
        /** A block that someone has built with; {@code kind} tells which one. */
        OWN;

        private static Look of(char letter) {
            return switch (letter) {
                case 's' -> STONE;
                case 'c' -> COBBLESTONE;
                case 'p' -> PLANKS;
                case 'b' -> BRICKS;
                case 'd' -> DIRT;
                case 'l' -> LOG;
                case 'm' -> MOSS;
                default -> throw new IllegalArgumentException("Unknown look " + letter);
            };
        }
    }

    /**
     * A block of a body at rest: {@code u} to the side, {@code y} up, {@code n} forward. {@code angle} turns it within the
     * surface. {@code delay} is the part of a beat it is late by when the body moves loosely. {@code kind} is the number the game
     * has for a block that is {@link Look#OWN}, and 0 for all others.
     */
    public record Cell(double u, double y, double n, double angle, double size, double delay, Look look, int kind) {
        public Cell(double u, double y, double n, double angle, double size, double delay, Look look) {
            this(u, y, n, angle, size, delay, look, 0);
        }
    }

    /** A block in the arena, given by its middle. For {@code kind} see {@link Cell}. */
    public record Block(double x, double y, double z, Turn turn, double sizeX, double sizeY, double sizeZ, Look look, int kind) {
        Block(double x, double y, double z, Turn turn, double sizeX, double sizeY, double sizeZ, Look look) {
            this(x, y, z, turn, sizeX, sizeY, sizeZ, look, 0);
        }

        static Block cube(double x, double y, double z, Turn turn, double size, Look look) {
            return new Block(x, y, z, turn, size, size, size, look);
        }

        Block moved(double toX, double toY, double toZ, double scale) {
            return new Block(toX, toY, toZ, turn, sizeX * scale, sizeY * scale, sizeZ * scale, look, kind);
        }

        /** Its three sides: where each one points to, and how long it is. */
        double[][] axes() {
            double[] x = turn.undo(1, 0, 0);
            double[] y = turn.undo(0, 1, 0);
            double[] z = turn.undo(0, 0, 1);
            return new double[][] {{x[0], y[0], z[0], sizeX}, {x[1], y[1], z[1], sizeY}, {x[2], y[2], z[2], sizeZ}};
        }

        /** How far it reaches from its middle along x, y and z, straight through the face that is there. On its top one stands. */
        public double[] reach() {
            double[] reach = {Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY};
            for (double[] side : axes()) {
                for (int axis = 0; axis < 3; axis++) reach[axis] = Math.min(reach[axis], side[3] / 2 / Math.max(1e-9, Math.abs(side[axis])));
            }
            return reach;
        }

        /** Where a point that is firm on this block gets when the block moves to where {@code to} is. */
        double[] carry(Block to, double px, double py, double pz) {
            double[][] from = axes();
            double[][] now = to.axes();
            double[] at = {to.x, to.y, to.z};
            for (int side = 0; side < 3; side++) {
                double along = (px - x) * from[side][0] + (py - y) * from[side][1] + (pz - z) * from[side][2];
                for (int axis = 0; axis < 3; axis++) at[axis] += along * now[side][axis];
            }
            return at;
        }

        /** Whether a point is inside the block, or at most {@code margin} away from one of its faces. */
        boolean contains(double px, double py, double pz, double margin) {
            double dx = px - x;
            double dy = py - y;
            double dz = pz - z;
            double reach = (sizeX + sizeY + sizeZ) * 0.55 + margin;
            if (Math.abs(dx) > reach || Math.abs(dy) > reach || Math.abs(dz) > reach) return false;
            double[] own = turn.undo(dx, dy, dz);
            return Math.abs(own[0]) < sizeX / 2 + margin && Math.abs(own[1]) < sizeY / 2 + margin && Math.abs(own[2]) < sizeZ / 2 + margin;
        }
    }

    /** A rotation, as a unit quaternion. */
    public record Turn(double x, double y, double z, double w) {
        public static final Turn NONE = new Turn(0, 0, 0, 1);

        /** First {@code roll} about z, then {@code tilt} about x, then {@code yaw} about y. */
        static Turn of(double yaw, double tilt, double roll) {
            return new Turn(0, Math.sin(yaw / 2), 0, Math.cos(yaw / 2))
                .after(new Turn(Math.sin(tilt / 2), 0, 0, Math.cos(tilt / 2)))
                .after(new Turn(0, 0, Math.sin(roll / 2), Math.cos(roll / 2)));
        }

        /** Brings the x axis into a direction. */
        static Turn towards(double dx, double dy, double dz) {
            double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (length == 0) return NONE;
            double ay = dy / length;
            double az = dz / length;
            double aw = 1 + dx / length;
            if (aw < 1e-4) return new Turn(0, 1, 0, 0);
            double norm = Math.sqrt(az * az + ay * ay + aw * aw);
            return new Turn(0, -az / norm, ay / norm, aw / norm);
        }

        /** This rotation applied after {@code first}. */
        Turn after(Turn first) {
            return new Turn(
                w * first.x + x * first.w + y * first.z - z * first.y,
                w * first.y - x * first.z + y * first.w + z * first.x,
                w * first.z + x * first.y - y * first.x + z * first.w,
                w * first.w - x * first.x - y * first.y - z * first.z);
        }

        Turn mixed(Turn to, double part) {
            double sign = x * to.x + y * to.y + z * to.z + w * to.w < 0 ? -1 : 1;
            double mx = x + (to.x * sign - x) * part;
            double my = y + (to.y * sign - y) * part;
            double mz = z + (to.z * sign - z) * part;
            double mw = w + (to.w * sign - w) * part;
            double norm = Math.sqrt(mx * mx + my * my + mz * mz + mw * mw);
            return new Turn(mx / norm, my / norm, mz / norm, mw / norm);
        }

        private double[] undo(double px, double py, double pz) {
            double tx = 2 * (z * py - y * pz);
            double ty = 2 * (x * pz - z * px);
            double tz = 2 * (y * px - x * py);
            return new double[] {px + w * tx + z * ty - y * tz, py + w * ty + x * tz - z * tx, pz + w * tz + y * tx - x * ty};
        }
    }

    private BossForms() {
    }

    // Numbers

    public static double clamp(double value, double low, double high) {
        return Math.max(low, Math.min(high, value));
    }

    static double mix(double from, double to, double part) {
        return from + (to - from) * part;
    }

    /** 0 up to {@code start}, 1 from {@code length} later on, smooth between. */
    static double ease(double time, double start, double length) {
        double part = clamp((time - start) / length, 0, 1);
        return part * part * (3 - 2 * part);
    }

    /** A number in [0, 1) that is always the same for the same input, on server and client. */
    static double scatter(double a, double b, double c) {
        double value = StrictMath.sin(a * 12.9898 + b * 78.233 + c * 37.719) * 43758.5453;
        return value - Math.floor(value);
    }

    static Look look(double a, double b, double c) {
        return Look.of(LOOKS.charAt((int) (scatter(a, b, c) * 7)));
    }

    /** Whether a block is one that any body may have, so that another one can take its place. */
    static boolean isPlain(Look look) {
        return look.ordinal() < Look.GROUND.ordinal();
    }

    /**
     * What someone has built, larger: up to three blocks in each direction for every one of theirs, but no more than {@code most}
     * in all. Its blocks lie on a grid, with {@code y} at half a block above the ground for the lowest ones. Only what can be seen.
     */
    static List<Cell> enlarged(List<Cell> work, int most) {
        for (int scale = 3; scale > 1; scale--) {
            List<Cell> cells = enlargedBy(work, scale);
            if (cells.size() <= most) return cells;
        }
        return enlargedBy(work, 1);
    }

    private static List<Cell> enlargedBy(List<Cell> work, int scale) {
        Map<List<Integer>, Cell> filled = new LinkedHashMap<>();
        for (Cell cell : work) {
            for (int i = 0; i < scale * scale * scale; i++) {
                filled.put(List.of((int) Math.round(cell.u()) * scale + i % scale, (int) Math.floor(cell.y()) * scale + i / scale % scale,
                    (int) Math.round(cell.n()) * scale + i / scale / scale), cell);
            }
        }
        double half = (scale - 1) / 2.0;
        List<Cell> cells = new ArrayList<>();
        filled.forEach((at, whole) -> {
            boolean hidden = true;
            for (int axis = 0; axis < 6; axis++) {
                List<Integer> next = new ArrayList<>(at);
                next.set(axis / 2, at.get(axis / 2) + axis % 2 * 2 - 1);
                hidden &= filled.containsKey(next);
            }
            if (hidden) return;
            double size = 0.998 + 2 * BossBody.APART * BossBody.rank(at.get(0), at.get(1), at.get(2));
            cells.add(new Cell(at.get(0) - half, at.get(1) + 0.5, at.get(2) - half, 0, size, scatter(cells.size(), 5, 0) * 0.26,
                whole.look(), whole.kind()));
        });
        return cells;
    }

    // The hypercube. Its corners are at +-1 on four axes; the fourth one, w, is the way towards the eye.

    private static final double BEAM = 0.235;
    /** The looks of the eight cubes that bound a hypercube, and of bubbles. */
    private static final Look[] SIDE_LOOKS = {Look.PLANKS, Look.COBBLESTONE, Look.BRICKS, Look.LOG, Look.STONE, Look.MOSS, Look.DIRT, Look.LOG};

    /** A hypercube that has grown crooked. No two are alike, but the ground in its middle always stays free. */
    static final class Hypercube {
        private static final int PIECES = 6;

        private final double[][] corners = new double[16][];
        /** By how much the middle of each edge is out of line. */
        private final double[][] bows = new double[64][];
        private final double[] sizes = new double[64];
        private final int paint;

        Hypercube(Random random) {
            this.paint = random.nextInt(1000);
            for (int corner = 0; corner < 16; corner++) {
                double[] at = corner(corner);
                // Outwards to the sides, and hardly any higher at the bottom: that keeps the ground in the middle free.
                at[0] *= 1 + random.nextDouble() * 0.25;
                at[1] *= at[1] < 0 ? 1 - random.nextDouble() * 0.04 : 0.75 + random.nextDouble() * 0.7;
                at[2] *= 1 + random.nextDouble() * 0.4;
                at[3] *= 0.95 + random.nextDouble() * 0.1;
                corners[corner] = at;
            }
            for (int edge = 0; edge < 64; edge++) {
                double[] middle = between(corners[edge % 16], corners[(edge % 16) | 1 << edge / 16], 0.5);
                double[] bow = new double[4];
                for (int axis = 0; axis < 3; axis++) bow[axis] = Math.signum(middle[axis]) * random.nextDouble() * 0.35;
                bow[1] = Math.max(0, bow[1]);
                bows[edge] = bow;
                sizes[edge] = 0.75 + random.nextDouble() * 0.45;
            }
        }

        /**
         * The shadow of its edges, about its own middle, after turning by {@code angle} from x towards w: what was inside comes
         * out in front.
         */
        List<Block> at(double angle) {
            List<Block> blocks = new ArrayList<>();
            for (int corner = 0; corner < 16; corner++) {
                double[] at = shadow(corners[corner], angle);
                blocks.add(Block.cube(at[0], at[1], at[2], Turn.NONE, at[3] * BEAM * 1.3, Look.VOID));
            }
            double end = BEAM / 4;
            for (int edge = 0; edge < 64; edge++) {
                if ((edge % 16 >> edge / 16 & 1) == 1) continue;
                for (int piece = 0; piece < PIECES; piece++) {
                    double[] a = shadow(along(edge, end + (1 - 2 * end) * piece / PIECES), angle);
                    double[] b = shadow(along(edge, end + (1 - 2 * end) * (piece + 1) / PIECES), angle);
                    double dx = b[0] - a[0];
                    double dy = b[1] - a[1];
                    double dz = b[2] - a[2];
                    double thickness = (a[3] + b[3]) / 2 * BEAM * sizes[edge];
                    blocks.add(new Block((a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2, Turn.towards(dx, dy, dz),
                        Math.sqrt(dx * dx + dy * dy + dz * dz) * 0.97, thickness, thickness, look(edge, piece, paint)));
                }
            }
            blocks.add(Block.cube(0, 0, 0, Turn.NONE, 1.15, Look.JOINT));
            return blocks;
        }

        private double[] along(int edge, double part) {
            double[] point = between(corners[edge % 16], corners[(edge % 16) | 1 << edge / 16], part);
            for (int axis = 0; axis < 4; axis++) point[axis] += bows[edge][axis] * Math.sin(Math.PI * part);
            return point;
        }
    }

    private static double[] corner(int bits) {
        return new double[] {(bits & 1) * 2 - 1, (bits >> 1 & 1) * 2 - 1, (bits >> 2 & 1) * 2 - 1, (bits >> 3 & 1) * 2 - 1};
    }

    private static double[] between(double[] from, double[] to, double part) {
        double[] point = new double[4];
        for (int axis = 0; axis < 4; axis++) point[axis] = mix(from[axis], to[axis], part);
        return point;
    }

    /** x, y, z and how large things are there. */
    private static double[] shadow(double[] point, double angle) {
        double x = point[0] * Math.cos(angle) - point[3] * Math.sin(angle);
        double w = point[0] * Math.sin(angle) + point[3] * Math.cos(angle);
        double scale = 8.4 / (3 - w);
        return new double[] {x * scale, point[1] * scale, point[2] * scale, scale};
    }

    // Bubbles: four-dimensional things that pass through space, of which space only ever holds a cut

    /** A block of a cut, on the grid around its middle. */
    public record CutCell(int x, int y, int z, Look look) {
    }

    /** {@code form} is how it is measured: 0 along the grid, 1 round, 2 the farthest axis, which makes it a cube. */
    private record Bubble(double x, double y, double z, double w, double radius, int form, Look look) {
        private boolean contains(int px, int py, int pz, double pw) {
            double dx = Math.abs(px - x);
            double dy = Math.abs(py - y);
            double dz = Math.abs(pz - z);
            double dw = Math.abs(pw - w);
            return switch (form) {
                case 0 -> dx + dy + dz + dw <= radius * 1.4;
                case 1 -> dx * dx + dy * dy + dz * dz + dw * dw <= radius * radius;
                default -> Math.max(Math.max(dx, dy), Math.max(dz, dw)) <= radius * 0.8;
            };
        }
    }

    /** They swell, join and burst while they pass, each at its own time. One of them is there from beginning to end. */
    static final class Bubbles {
        private static final int STEPS = 24;

        private final List<Bubble> bubbles = new ArrayList<>();
        private final List<List<CutCell>> cuts = new ArrayList<>(Collections.nCopies(2 * STEPS + 1, null));
        private final int reach;
        private final double depth;

        Bubbles(int half, Random random) {
            this.reach = 2 * half + 3;
            this.depth = half + 0.4;
            bubbles.add(new Bubble(0, 0, 0, 0, half + 0.5, 1, SIDE_LOOKS[random.nextInt(8)]));
            int count = 6 + random.nextInt(4);
            for (int i = 0; i < count; i++) {
                double angle = random.nextDouble() * Math.PI * 2;
                double away = (0.5 + random.nextDouble() * 0.6) * half;
                double radius = 1 + random.nextDouble() * (half - 0.6);
                // None comes at once, so that there is time to leave.
                double least = Math.min(0.9, radius / depth - 0.7);
                bubbles.add(new Bubble(Math.cos(angle) * away, (random.nextDouble() * 2.6 - 1) * half, Math.sin(angle) * away,
                    (least + random.nextDouble() * (0.9 - least)) * depth, radius, random.nextInt(3), SIDE_LOOKS[random.nextInt(8)]));
            }
        }

        /** What space shows of them, from {@code progress} -1, the first contact, to 1, the last one. Only the blocks that can be seen. */
        List<CutCell> at(double progress) {
            int step = (int) clamp(Math.floor(progress * STEPS + 0.5) + STEPS, 0, 2 * STEPS);
            if (cuts.get(step) == null) cuts.set(step, cut(((double) step / STEPS - 1) * depth));
            return cuts.get(step);
        }

        private List<CutCell> cut(double w) {
            int side = 2 * reach + 3;
            Look[] filled = new Look[side * side * side];
            List<int[]> places = new ArrayList<>();
            for (int x = -reach; x <= reach; x++) {
                for (int y = -reach; y <= reach; y++) {
                    for (int z = -reach; z <= reach; z++) {
                        for (Bubble bubble : bubbles) {
                            if (!bubble.contains(x, y, z, w)) continue;
                            filled[((x + reach + 1) * side + y + reach + 1) * side + z + reach + 1] = bubble.look();
                            places.add(new int[] {x, y, z});
                            break;
                        }
                    }
                }
            }
            List<CutCell> cells = new ArrayList<>();
            for (int[] at : places) {
                int index = ((at[0] + reach + 1) * side + at[1] + reach + 1) * side + at[2] + reach + 1;
                boolean hidden = filled[index - 1] != null && filled[index + 1] != null && filled[index - side] != null
                    && filled[index + side] != null && filled[index - side * side] != null && filled[index + side * side] != null;
                if (!hidden) cells.add(new CutCell(at[0], at[1], at[2], places.size() == 1 ? Look.VOID : filled[index]));
            }
            return List.copyOf(cells);
        }
    }

    // The net: the eight cubes that bound a hypercube, laid out next to each other in space

    /** The next cube folds away from {@code parent} across its side on {@code axis}. */
    private record Hinge(int parent, int axis, int sign) {
    }

    /** A bounding cube: its middle, its three axes and the direction it faces, all in four dimensions. */
    private record Side(double[] middle, double[][] axes, double[] facing) {
    }

    /** One of the many ways to unfold a hypercube, drawn at random. Laid flat, its cubes never overlap. */
    static final class Net {
        /** Half the edge of a cube when it lies flat. */
        private static final int HALF = 2;

        private final List<Hinge> hinges = new ArrayList<>();
        /** The middles of the cubes that lie on the ground when it is flat, as seen from the joint; each covers 4 by 4 blocks. */
        final List<double[]> footprint = new ArrayList<>();
        /** The cube with the joint; it lies on the ground. */
        private final int core;

        Net(Random random) {
            while (hinges.size() < 7) {
                Hinge hinge = new Hinge(random.nextInt(hinges.size() + 1), random.nextInt(3), random.nextInt(2) * 2 - 1);
                hinges.add(hinge);
                List<Side> closed = sides(Math.PI / 2);
                double[] facing = closed.get(closed.size() - 1).facing();
                // Each of the eight comes once.
                if (closed.subList(0, closed.size() - 1).stream().anyMatch(side -> same(side.facing(), facing))) hinges.remove(hinges.size() - 1);
            }
            List<Side> flat = sides(0);
            double lowest = flat.stream().mapToDouble(side -> side.middle()[1]).min().orElseThrow();
            List<Integer> ground = IntStream.range(0, 8).filter(i -> flat.get(i).middle()[1] < lowest + 0.5).boxed().toList();
            this.core = ground.get(random.nextInt(ground.size()));
            double[] middle = flat.get(core).middle();
            for (int side : ground) {
                double[] at = flat.get(side).middle();
                footprint.add(new double[] {Math.round((at[0] - middle[0]) * HALF), Math.round((at[2] - middle[2]) * HALF)});
            }
        }

        private static boolean same(double[] a, double[] b) {
            for (int i = 0; i < 4; i++) {
                if (Math.abs(a[i] - b[i]) > 0.5) return false;
            }
            return true;
        }

        /** The cubes when every hinge is bent by {@code fold}: 0 is flat, a right angle closes the hypercube. */
        private List<Side> sides(double fold) {
            List<Side> sides = new ArrayList<>();
            sides.add(new Side(new double[] {0, 0, 0, 1}, new double[][] {{1, 0, 0, 0}, {0, 1, 0, 0}, {0, 0, 1, 0}}, new double[] {0, 0, 0, 1}));
            double cos = Math.cos(fold);
            double sin = Math.sin(fold);
            for (Hinge hinge : hinges) {
                Side parent = sides.get(hinge.parent());
                double[] middle = new double[4];
                double[] facing = new double[4];
                double[][] axes = parent.axes().clone();
                axes[hinge.axis()] = new double[4];
                for (int i = 0; i < 4; i++) {
                    double out = parent.axes()[hinge.axis()][i] * hinge.sign();
                    double turned = out * cos - parent.facing()[i] * sin;
                    facing[i] = parent.facing()[i] * cos + out * sin;
                    axes[hinge.axis()][i] = turned * hinge.sign();
                    middle[i] = parent.middle()[i] + out + turned;
                }
                sides.add(new Side(middle, axes, facing));
            }
            return sides;
        }

        /** The net standing on the ground, about the cube with the joint. */
        List<Block> at(double fold) {
            double size = HALF + 0.6 * ease(fold, 0, Math.PI / 2);
            List<Block> blocks = new ArrayList<>();
            List<Side> sides = sides(fold);
            for (int side = 0; side < sides.size(); side++) {
                // While it is folded its cubes share their sides, so no two kinds of blocks are quite as large.
                double corners = 0.5 * (1 - 0.0197 * side * Math.sin(fold));
                double edges = 0.5 * (1 - (0.0197 * side - 0.0194) * Math.sin(fold));
                for (int corner = 0; corner < 8; corner++) {
                    double[] at = {corner(corner)[0] * 0.75, corner(corner)[1] * 0.75, corner(corner)[2] * 0.75};
                    blocks.add(block(sides.get(side), at, size, corners, Look.VOID));
                    for (int axis = 0; axis < 3; axis++) {
                        if ((corner >> axis & 1) == 1) continue;
                        for (double along : new double[] {-0.25, 0.25}) {
                            double[] piece = at.clone();
                            piece[axis] = along;
                            blocks.add(block(sides.get(side), piece, size, edges, SIDE_LOOKS[side]));
                        }
                    }
                }
            }
            Block joint = block(sides.get(core), new double[3], size, 0, Look.JOINT);
            blocks.add(Block.cube(joint.x(), joint.y(), joint.z(), Turn.NONE, 1.15, Look.JOINT));
            double lift = 1.4 * Math.sin(fold * 2) - blocks.stream().mapToDouble(block -> block.y() - block.sizeY() / 2).min().orElseThrow();
            blocks.replaceAll(block -> block.moved(block.x() - joint.x(), block.y() + lift, block.z() - joint.z(), 1));
            return blocks;
        }

        private static Block block(Side side, double[] at, double size, double part, Look look) {
            double[] point = new double[4];
            for (int i = 0; i < 4; i++) point[i] = side.middle()[i] + at[0] * side.axes()[0][i] + at[1] * side.axes()[1][i] + at[2] * side.axes()[2][i];
            double scale = size * 2 / (3 - point[3]);
            return Block.cube(point[0] * scale, point[1] * scale, point[2] * scale, Turn.NONE, scale * part, look);
        }
    }
}
