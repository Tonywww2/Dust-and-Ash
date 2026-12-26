package com.tonywww.dustandash.content.boss.client;

import com.tonywww.dustandash.content.boss.rules.BossDecay;
import com.tonywww.dustandash.content.boss.rules.BossForms;
import com.tonywww.dustandash.content.boss.rules.BossForms.Block;
import com.tonywww.dustandash.content.boss.rules.BossForms.Turn;
import com.tonywww.dustandash.platform.client.BlockTextures;
import com.tonywww.dustandash.platform.client.WorldShape;
import com.tonywww.dustandash.platform.client.WorldShape.Light;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;

import java.util.List;

/** Draws boxes and flat pieces in the arena: every place counts from its middle, on its ground. Boxes only have the sides that can be seen. */
final class Boxes {
    static final int WHITE = 0xFFFFFF;
    /** So far something is in front of a side that lies on it: closer to it the two would flicker. */
    private static final double BEFORE = 0.012;
    /** For each side: along which axis it looks, then which axes go to the right and up for whoever looks at it, and which way. */
    private static final int[][] SIDES = {
        {0, 1, 2, -1, 1, 1}, {0, -1, 2, 1, 1, 1}, {1, 1, 0, 1, 2, -1}, {1, -1, 0, 1, 2, 1}, {2, 1, 0, 1, 1, 1}, {2, -1, 0, -1, 1, 1}};
    private static final int[][] CORNERS = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};

    /** What a side is drawn with. */
    private enum Paint {
        TEXTURE, SHINING, PLAIN, EDGES
    }

    private final WorldShape.Vertices vertices;
    private final Vec3 middle;
    private final Vec3 eye;
    private final BlockTextures.Area flat = whitest();
    /** Of the box at hand: its middle, its axes, each one block long, and half its length along each. */
    private final double[] at = new double[3];
    private final double[][] axes = new double[3][3];
    private final double[] half = new double[3];

    /**
     * @param middle where the middle of the arena is
     * @param eye    where it is seen from, in the arena
     */
    Boxes(WorldShape.Vertices vertices, Vec3 middle, Vec3 eye) {
        this.vertices = vertices;
        this.middle = middle;
        this.eye = eye;
    }

    /** The same white everywhere, from the whitest block there is: lines cross each other, and a pattern would flicker there. */
    private static BlockTextures.Area whitest() {
        BlockTextures.Area snow = BlockTextures.of(Blocks.SNOW_BLOCK.defaultBlockState());
        float u = (snow.left() + snow.right()) / 2;
        float v = (snow.top() + snow.bottom()) / 2;
        return new BlockTextures.Area(u, v, u, v);
    }

    /** First around x, then around y: for whoever looks along {@code yaw} and leans by {@code pitch}. */
    static Turn turned(double yaw, double pitch) {
        Quaterniond turned = new Quaterniond().rotationYXZ(yaw, pitch, 0);
        return new Turn(turned.x, turned.y, turned.z, turned.w);
    }

    /** From 0 to 1 within {@code length}, slowly at both ends. */
    static double eased(double time, double length) {
        double part = BossForms.clamp(time / length, 0, 1);
        return part * part * (3 - 2 * part);
    }

    /** One colour between two others. */
    static int mixed(int from, int to, double part) {
        int color = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            color |= (int) Mth.lerp(part, from >> shift & 255, to >> shift & 255) << shift;
        }
        return color;
    }

    Boxes box(Block block) {
        return box(block.x(), block.y(), block.z(), block.turn(), block.sizeX(), block.sizeY(), block.sizeZ());
    }

    Boxes cube(double x, double y, double z, Turn turn, double size) {
        return box(x, y, z, turn, size, size, size);
    }

    /** Takes a box at hand, to be drawn with one of the following. */
    Boxes box(double x, double y, double z, Turn turn, double sizeX, double sizeY, double sizeZ) {
        at[0] = x;
        at[1] = y;
        at[2] = z;
        half[0] = sizeX / 2;
        half[1] = sizeY / 2;
        half[2] = sizeZ / 2;
        double qx = turn.x();
        double qy = turn.y();
        double qz = turn.z();
        double qw = turn.w();
        set(axes[0], 1 - 2 * (qy * qy + qz * qz), 2 * (qx * qy + qw * qz), 2 * (qx * qz - qw * qy));
        set(axes[1], 2 * (qx * qy - qw * qz), 1 - 2 * (qx * qx + qz * qz), 2 * (qy * qz + qw * qx));
        set(axes[2], 2 * (qx * qz + qw * qy), 2 * (qy * qz - qw * qx), 1 - 2 * (qx * qx + qy * qy));
        return this;
    }

    /** Takes a thin box at hand that runs from one place to another. */
    Boxes stroke(double fromX, double fromY, double fromZ, double toX, double toY, double toZ, double wide) {
        double flat = Math.hypot(toX - fromX, toZ - fromZ);
        // A little longer, so that nothing is missing where two of them meet.
        return box((fromX + toX) / 2, (fromY + toY) / 2, (fromZ + toZ) / 2, turned(Math.atan2(toX - fromX, toZ - fromZ), -Math.atan2(toY - fromY, flat)),
            wide, wide, Math.hypot(flat, toY - fromY) + wide * 0.6);
    }

    private static void set(double[] axis, double x, double y, double z) {
        axis[0] = x;
        axis[1] = y;
        axis[2] = z;
    }

    /** Every side shows the whole texture, as a block does. */
    void textured(BlockTextures.Area texture, Light light) {
        sides(Paint.TEXTURE, texture, light, WHITE, 255);
    }

    /** The box as a real block, with everything that sticks out of it or is missing. {@code color} dims or tints it. */
    void model(List<BlockTextures.Face> faces, int color, Light light) {
        for (BlockTextures.Face face : faces) {
            double[] normal = direction(face.nx(), face.ny(), face.nz());
            int tint = product(face.color(), color);
            for (int corner = 0; corner < 4; corner++) {
                double x = (face.places()[corner * 3] * 2 - 1) * half[0];
                double y = (face.places()[corner * 3 + 1] * 2 - 1) * half[1];
                double z = (face.places()[corner * 3 + 2] * 2 - 1) * half[2];
                double[] place = direction(x, y, z);
                vertices.block((float) (middle.x() + at[0] + place[0]), (float) (middle.y() + at[1] + place[1]), (float) (middle.z() + at[2] + place[2]),
                    face.texture()[corner * 2], face.texture()[corner * 2 + 1], (float) normal[0], (float) normal[1], (float) normal[2], tint, light);
            }
        }
    }

    private double[] direction(double x, double y, double z) {
        double[] turned = new double[3];
        for (int i = 0; i < 3; i++) {
            turned[i] = axes[0][i] * x + axes[1][i] * y + axes[2][i] * z;
        }
        return turned;
    }

    private static int product(int one, int other) {
        if (one == WHITE || other == WHITE) {
            return one & other;
        }
        int color = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            color |= (one >> shift & 255) * (other >> shift & 255) / 255 << shift;
        }
        return color;
    }

    /** White that looks the same from all sides and in every light. */
    void shining() {
        shining(WHITE);
    }

    /** The same in a colour. */
    void shining(int color) {
        sides(Paint.SHINING, flat, Light.FULL, color, 255);
    }

    /** Black, for {@link WorldShape.Mode#HOLES}. */
    void hole() {
        plain(0, 255);
    }

    /** For {@link WorldShape.Mode#FLAT}. */
    void plain(int color, int alpha) {
        sides(Paint.PLAIN, flat, Light.FULL, color, alpha);
    }

    /** For {@link WorldShape.Mode#FLAT}: only the edges, a sixteenth of the box wide. */
    void outline(int color, int alpha) {
        sides(Paint.EDGES, flat, Light.FULL, color, alpha);
    }

    /**
     * For {@link WorldShape.Mode#HOLES}: black pieces a little in front of the sides, where the outside has eaten its way through them.
     *
     * @param block which way it goes, see {@link BossDecay}
     */
    void eaten(int block, double open) {
        int parts = BossDecay.PARTS;
        int[] part = new int[3];
        for (int[] side : SIDES) {
            if (isHidden(side)) {
                continue;
            }
            half[side[0]] += BEFORE;
            double overRight = BEFORE / half[side[2]];
            double overUp = BEFORE / half[side[4]];
            part[side[0]] = side[1] > 0 ? parts - 1 : 0;
            for (int up = 0; up < parts; up++) {
                part[side[4]] = side[5] > 0 ? up : parts - 1 - up;
                int from = -1;
                for (int right = 0; right <= parts; right++) {
                    part[side[2]] = side[3] > 0 ? right : parts - 1 - right;
                    boolean isOpen = right < parts && open > BossDecay.rank(block, part[0], part[1], part[2]);
                    if (isOpen && from < 0) {
                        from = right;
                    } else if (!isOpen && from >= 0) {
                        side(side, BossDecay.edge(from, overRight), BossDecay.edge(right, overRight), BossDecay.edge(up, overUp), BossDecay.edge(up + 1, overUp),
                            0, 255);
                        from = -1;
                    }
                }
            }
            half[side[0]] -= BEFORE;
        }
    }

    private boolean isHidden(int[] side) {
        double[] front = axes[side[0]];
        return ((eye.x() - at[0]) * front[0] + (eye.y() - at[1]) * front[1] + (eye.z() - at[2]) * front[2]) * side[1] <= half[side[0]];
    }

    /** Lines along all twelve edges, as thick as {@code wide}, whose middle is {@code out} outside of the box. */
    void beams(double wide, double out) {
        double[] middle = at.clone();
        double[] size = half.clone();
        for (int axis = 0; axis < 3; axis++) {
            int one = (axis + 1) % 3;
            int other = (axis + 2) % 3;
            half[axis] = size[axis] + out + wide / 2;
            half[one] = half[other] = wide / 2;
            for (int[] corner : CORNERS) {
                for (int i = 0; i < 3; i++) {
                    at[i] = middle[i] + axes[one][i] * corner[0] * (size[one] + out) + axes[other][i] * corner[1] * (size[other] + out);
                }
                shining();
            }
        }
    }

    private void sides(Paint paint, BlockTextures.Area texture, Light light, int color, int alpha) {
        for (int[] side : SIDES) {
            if (isHidden(side)) {
                continue;
            }
            double[] front = axes[side[0]];
            if (paint == Paint.EDGES) {
                double inner = 0.875;
                side(side, -1, 1, inner, 1, color, alpha);
                side(side, -1, 1, -1, -inner, color, alpha);
                side(side, -1, -inner, -inner, inner, color, alpha);
                side(side, inner, 1, -inner, inner, color, alpha);
            } else if (paint == Paint.PLAIN) {
                side(side, -1, 1, -1, 1, color, alpha);
            } else {
                boolean even = paint == Paint.SHINING;
                for (int[] corner : CORNERS) {
                    vertices.block(x(side, corner[0], corner[1], 0), x(side, corner[0], corner[1], 1), x(side, corner[0], corner[1], 2),
                        corner[0] < 0 ? texture.left() : texture.right(), corner[1] < 0 ? texture.bottom() : texture.top(),
                        even ? 0 : (float) (front[0] * side[1]), even ? 1 : (float) (front[1] * side[1]), even ? 0 : (float) (front[2] * side[1]),
                        color, light);
                }
            }
        }
    }

    /** A part of a side; both ways go from -1 to 1. */
    private void side(int[] side, double left, double right, double bottom, double top, int color, int alpha) {
        for (int[] corner : CORNERS) {
            double u = corner[0] < 0 ? left : right;
            double v = corner[1] < 0 ? bottom : top;
            vertices.quad(x(side, u, v, 0), x(side, u, v, 1), x(side, u, v, 2), color >> 16 & 255, color >> 8 & 255, color & 255, alpha);
        }
    }

    /** One coordinate of a place on a side of the box at hand. */
    private float x(int[] side, double u, double v, int i) {
        double place = at[i] + axes[side[0]][i] * side[1] * half[side[0]] + axes[side[2]][i] * side[3] * u * half[side[2]]
            + axes[side[4]][i] * side[5] * v * half[side[4]];
        return (float) (place + (i == 0 ? middle.x() : i == 1 ? middle.y() : middle.z()));
    }

    /** A corner of a flat piece in one colour; four of them run against the clock for whoever sees it. */
    void plate(double x, double y, double z, int color) {
        vertices.block((float) (middle.x() + x), (float) (middle.y() + y), (float) (middle.z() + z), flat.left(), flat.top(), 0, 1, 0, color, Light.FULL);
    }

    /** A corner of a flat piece, for {@link WorldShape.Mode#FLAT} and {@link WorldShape.Mode#HOLES}. */
    void corner(double x, double y, double z, int color, int alpha) {
        vertices.quad((float) (middle.x() + x), (float) (middle.y() + y), (float) (middle.z() + z), color >> 16 & 255, color >> 8 & 255, color & 255, alpha);
    }
}
