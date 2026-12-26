package com.tonywww.dustandash.content.boss.client;

import com.tonywww.dustandash.content.boss.BossConfig;
import com.tonywww.dustandash.content.boss.client.BossClient.Frame;
import com.tonywww.dustandash.content.boss.rules.BossForms;
import com.tonywww.dustandash.content.boss.rules.BossForms.Block;
import com.tonywww.dustandash.content.boss.rules.BossMoves;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Beat;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Move;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Plan;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Spot;
import com.tonywww.dustandash.platform.client.BlockTextures;
import com.tonywww.dustandash.platform.client.PlatformView;
import com.tonywww.dustandash.platform.client.WorldShape;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/**
 * What the boss does to the world around its arena. With every phase the sky and the fog lose more of their colour, blocks from
 * outside of the arena rise, and what it is an avatar of comes up at the horizon, making each move a moment earlier. In the last
 * phase the colours come back first, and in the end the rest does.
 */
final class BossSky {
    /** Red, green and blue before the fight and in each of its phases. */
    private static final int[] COLORS = {0x9DBDD8, 0xB7B5B0, 0xDEDCD7, 0x0B0A10, 0x93B4D2};
    private static final int NOTHING = 0x08070C;
    /** Up to this far from the middle all of it is seen, and {@link #FADES} blocks farther none of it. */
    private static final double SIGHT = 40;
    private static final double FADES = 40;
    private static final double DOME = 125;
    /** Around, and from the bottom to the top. */
    private static final int DOME_SIDES = 24;
    private static final int DOME_RINGS = 12;
    private static final double HORIZON = 170;
    /** What is this far away and farther is drawn closer, so that the ground does not hide it: all of it by the same rule, so it looks the same. */
    private static final double DRAWN_FROM = 66;
    private static final double DRAWN_PART = 0.15;
    private static final double LEAD_BEATS = 0.3;
    private static final int PIECES = 260;
    /** The ground outside may be so much higher or lower than the arena. */
    private static final double SLOPE = 24;
    private static final double DEGREES = 4;

    /** A block from outside of the arena. {@code late} tells when it rises, {@code up} how far. */
    private record Piece(double x, double y, double z, double size, double up, double late, double yaw, BlockTextures.Area texture) {
    }

    private record Drawing(Mode mode, Consumer<Vertices> drawing) implements WorldShape {
        @Override
        public void draw(Vertices vertices) {
            drawing.accept(vertices);
        }
    }

    /** Follows the phase slowly. */
    private double level = -1;
    private double levelBefore;
    /** 1 on each beat, then less. */
    private double pulse;
    private double pulseBefore;
    /** In which direction it stands at the horizon. */
    private double yaw;
    private double yawBefore;
    private double shake;
    @Nullable
    private List<Piece> pieces;

    void tick(Frame frame, boolean beatStarts) {
        Plan plan = frame.plan();
        double toTheBoss = Math.atan2(plan.foot(frame.beat()).x() - frame.eye().x(), plan.foot(frame.beat()).z() - frame.eye().z());
        if (level < 0) {
            level = frame.boss().phase();
            yaw = toTheBoss;
        }
        levelBefore = level;
        pulseBefore = pulse;
        yawBefore = yaw;
        level += (frame.boss().phase() - level) * 0.04;
        pulse = beatStarts ? 1 : Math.max(0, pulse - 0.16);
        yaw += Math.atan2(Math.sin(toTheBoss - yaw), Math.cos(toTheBoss - yaw)) * 0.035;
        shake = Math.max(0, shake - 0.045);
        if (beatStarts && plan.move() != Move.NULLIFY && plan.move().beat((int) frame.beat()) == Beat.STRIKE) {
            double power = BossEffects.power(plan.move());
            shake = (0.05 + 0.3 * power * power) * (1 - Boxes.eased(frame.distance() - 30, 30));
        }
        if (pieces == null && strength(frame) > 0) {
            pieces = pieces(frame);
        }
    }

    /** From 0, where nothing of it is seen, to 1. */
    private static double strength(Frame frame) {
        return BossConfig.SHOW.changesSky.get() ? (1 - Boxes.eased(frame.eye().length() - SIGHT, FADES)) * (1 - healed(frame)) : 0;
    }

    /** How much of the world is back, in the end. */
    private static double healed(Frame frame) {
        return frame.plan().move() == Move.SCATTER ? Boxes.eased(frame.beat() - 7, 5) : 0;
    }

    /** How little light is left while everything is gone. */
    private static double darkness(Frame frame) {
        double beat = frame.beat();
        if (frame.plan().move() != Move.NULLIFY) {
            return 0;
        }
        return beat < 8 ? Boxes.eased(beat, 8) * 0.55 : beat < 9 ? 1 : 1 - Boxes.eased(beat - 9, 2.6);
    }

    /** How close it is to the phase in which only black is left. */
    private double blackness() {
        return Math.max(0, 1 - Math.abs(level - 3));
    }

    private int color(Frame frame) {
        double at = BossForms.clamp(level, 0, COLORS.length - 1.001);
        return Boxes.mixed(Boxes.mixed(COLORS[(int) at], COLORS[(int) at + 1], at - (int) at), NOTHING, darkness(frame));
    }

    @Nullable
    PlatformView.Fog fog(Frame frame) {
        double strength = strength(frame);
        if (level < 0 || strength < 0.01) {
            return null;
        }
        double darkness = darkness(frame);
        return new PlatformView.Fog((float) strength, color(frame), (float) Mth.lerp(darkness, 24 - 8 * blackness(), 8),
            (float) Mth.lerp(darkness, 64 - 26 * blackness(), 30));
    }

    /** Swings instead of jumping about, so that it can be looked at. */
    @Nullable
    PlatformView.Tilt tilt() {
        double most = shake * DEGREES * BossConfig.SHOW.cameraShake.get() / 100;
        if (most < 0.01 || Minecraft.getInstance().isPaused()) {
            return null;
        }
        double time = System.nanoTime() / 1e9;
        return new PlatformView.Tilt((float) (most * Math.sin(time * 37)), (float) (most * Math.sin(time * 31 + 1)), (float) (most * 0.6 * Math.sin(time * 23)));
    }

    private static List<Piece> pieces(Frame frame) {
        Level level = frame.boss().level();
        Vec3 middle = frame.boss().middle();
        List<Piece> pieces = new ArrayList<>();
        for (int i = 0; i < PIECES; i++) {
            double angle = BossEffects.scatter(i, 1) * Math.PI * 2;
            double away = BossMoves.ARENA + 4 + Math.pow(BossEffects.scatter(i, 2), 1.4) * 34;
            double x = Math.cos(angle) * away;
            double z = Math.sin(angle) * away;
            BlockPos column = BlockPos.containing(middle.add(x, 0, z));
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, column.getX(), column.getZ());
            BlockState block = level.getBlockState(column.atY(top - 1));
            if (Math.abs(top - middle.y()) < SLOPE && !block.isAir() && block.getFluidState().isEmpty()) {
                pieces.add(new Piece(x, top - middle.y(), z, away > 32 ? 1 + (int) (BossEffects.scatter(i, 3) * 4) : 1, BossEffects.scatter(i, 4),
                    BossEffects.scatter(i, 6), BossEffects.scatter(i, 5) * Math.PI * 2, BlockTextures.of(block)));
            }
        }
        return pieces;
    }

    /** The blocks that rise outside of the arena, a little higher with each beat. */
    WorldShape pieces(Frame frame, float partialTick) {
        return new Drawing(WorldShape.Mode.BLOCKS, vertices -> {
            if (pieces == null || strength(frame) < 0.01) {
                return;
            }
            Boxes boxes = frame.boxes(vertices);
            double level = Mth.lerp(partialTick, levelBefore, this.level);
            double pulse = Mth.lerp(partialTick, pulseBefore, this.pulse);
            for (Piece piece : pieces) {
                double rise = BossForms.clamp(level - 0.75 - piece.late * 1.6, 0, 3) * (1 - healed(frame));
                if (rise > 0) {
                    boxes.cube(piece.x, piece.y + rise * (2 + piece.up * 9 + pulse * 0.35) - piece.size * 0.5 * (1 - Math.min(1, rise * 4)), piece.z,
                        Boxes.turned(piece.yaw, rise * 0.5 * Math.sin(piece.yaw)), piece.size).textured(piece.texture, WorldShape.Light.FULL);
                }
            }
        });
    }

    /** The sky, and before it what comes up at the horizon. */
    WorldShape horizon(Frame frame, float partialTick) {
        return new Drawing(WorldShape.Mode.FLAT, vertices -> {
            double strength = strength(frame);
            if (strength > 0.01) {
                Boxes boxes = frame.boxes(vertices);
                int alpha = (int) (255 * strength);
                int color = color(frame);
                drawDome(boxes, frame.eye(), color, alpha);
                drawGiant(boxes, frame, partialTick, color, alpha);
            }
        });
    }

    /** Hides the sun, the moon and the stars. */
    private static void drawDome(Boxes boxes, Vec3 eye, int color, int alpha) {
        for (int ring = 0; ring < DOME_RINGS; ring++) {
            for (int side = 0; side < DOME_SIDES; side++) {
                for (int[] corner : new int[][] {{0, 0}, {1, 0}, {1, 1}, {0, 1}}) {
                    double yaw = Math.PI * 2 * (side + corner[0]) / DOME_SIDES;
                    double pitch = Math.PI * ((double) (ring + corner[1]) / DOME_RINGS - 0.5);
                    boxes.corner(eye.x() + Math.sin(yaw) * Math.cos(pitch) * DOME, eye.y() + Math.sin(pitch) * DOME,
                        eye.z() + Math.cos(yaw) * Math.cos(pitch) * DOME, color, alpha);
                }
            }
        }
    }

    /** What stands before the player is only the shadow of this one. */
    private void drawGiant(Boxes boxes, Frame frame, float partialTick, int sky, int alpha) {
        double up = BossForms.clamp(Mth.lerp(partialTick, levelBefore, level) - 1, 0, 3);
        if (up < 0.02) {
            return;
        }
        Plan plan = frame.plan();
        double scale = 9 + up * 2;
        double direction = Mth.lerp(partialTick, yawBefore, yaw) + 0.5 - up * 0.1;
        Spot foot = plan.foot(frame.beat());
        double floor = plan.floor(frame.beat());
        double bottom = up * 48 - 150 + Mth.lerp(partialTick, pulseBefore, pulse) * 1.2;
        int color = Boxes.mixed(sky, 0, BossForms.clamp(0.12 + (up - 1) * 0.42, 0.05, 0.96));
        int edges = (int) (alpha * blackness() * 0.8);
        Vec3 eye = frame.eye();
        List<Far> far = new ArrayList<>();
        for (Block block : BossMoves.blocks(plan, Math.min(frame.beat() + LEAD_BEATS, plan.move().beats() - 0.01), true)) {
            far.add(new Far(block, new Vec3(foot.x() + Math.sin(direction) * HORIZON + (block.x() - foot.x()) * scale,
                bottom + (block.y() - floor) * scale, foot.z() + Math.cos(direction) * HORIZON + (block.z() - foot.z()) * scale).subtract(eye)));
        }
        far.sort(Comparator.comparingDouble(it -> -it.fromEye.length()));
        for (Far it : far) {
            Block block = it.block;
            double closer = DRAWN_FROM / it.fromEye.length() + DRAWN_PART;
            Vec3 place = eye.add(it.fromEye.scale(closer));
            double size = scale * closer;
            boxes.box(place.x(), place.y(), place.z(), block.turn(), block.sizeX() * size, block.sizeY() * size, block.sizeZ() * size).plain(color, alpha);
            if (edges > 4) {
                boxes.outline(Boxes.WHITE, edges);
            }
        }
    }

    /** A block of what is at the horizon. Those are drawn from the farthest to the nearest, as they do not hide each other. */
    private record Far(Block block, Vec3 fromEye) {
    }
}
