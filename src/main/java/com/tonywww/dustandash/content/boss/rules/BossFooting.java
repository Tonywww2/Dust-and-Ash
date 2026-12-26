package com.tonywww.dustandash.content.boss.rules;

import com.tonywww.dustandash.content.boss.rules.BossForms.Block;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Plan;

import java.util.Comparator;
import java.util.List;

/**
 * The body of the boss as something to stand on, for one player. Its blocks are as firm as those of the world, and take along
 * whoever stands on them, as long as they do not move too fast. They never push: what comes at a player from the side or from
 * above goes through them, and is not firm until they are out of it. So nobody can be caught in the body.
 */
public final class BossFooting {
    /** Whoever stands on something that moves farther than this in a tick loses their footing. */
    private static final double FASTEST = 3;
    /** What is at most this far above their feet lifts them. It is as high as they can step. */
    private static final double STEP = 0.6;
    /** Smaller blocks hold nobody. */
    private static final double SMALLEST = 0.35;
    /** Only what is this close is told. It is farther than a player gets in a tick. */
    private static final double NEAR = 4;
    /** Feet are on a block if they are no farther from its top. */
    private static final double TOUCHES = 0.02;

    /** A box in the arena. */
    public record Box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        private static Box of(Block block) {
            double[] reach = block.reach();
            return new Box(block.x() - reach[0], block.y() - reach[1], block.z() - reach[2], block.x() + reach[0], block.y() + reach[1], block.z() + reach[2]);
        }

        private boolean isOver(Box other) {
            return minX < other.maxX && maxX > other.minX && minZ < other.maxZ && maxZ > other.minZ;
        }

        /** Whether they are in each other; touching is not enough. */
        public boolean meets(Box other) {
            return isOver(other) && minY < other.maxY - 1e-5 && maxY > other.minY + 1e-5;
        }

        private double away(Box other) {
            return Math.abs(minX + maxX - other.minX - other.maxX) + Math.abs(minY + maxY - other.minY - other.maxY) + Math.abs(minZ + maxZ - other.minZ - other.maxZ);
        }

        private Box inflated(double by) {
            return new Box(minX - by, minY - by, minZ - by, maxX + by, maxY + by, maxZ + by);
        }
    }

    /** The body a moment ago. */
    private Plan plan;
    private List<Block> blocks = List.of();

    /**
     * How far the body takes someone along who stands on it, now that its blocks are at {@code blocks}: x, y and z, or null if
     * nothing does. {@code player} is where they are.
     */
    public double[] follow(Plan plan, List<Block> blocks, Box player, boolean onGround) {
        List<Block> before = plan == this.plan && blocks.size() == this.blocks.size() ? this.blocks : List.of();
        this.plan = plan;
        this.blocks = blocks;
        if (!onGround) return null;
        double x = (player.minX + player.maxX) / 2;
        double z = (player.minZ + player.maxZ) / 2;
        int under = -1;
        double closest = Double.POSITIVE_INFINITY;
        for (int i = 0; i < before.size(); i++) {
            Block block = before.get(i);
            double away = Math.hypot(block.x() - x, block.z() - z);
            if (away >= closest || !holds(block)) continue;
            Box box = Box.of(block);
            if (Math.abs(box.maxY - player.minY) > TOUCHES || !box.isOver(player)) continue;
            closest = away;
            under = i;
        }
        if (under < 0) return null;
        Block now = blocks.get(under);
        double[] to = before.get(under).carry(now, x, player.minY, z);
        double[] way = {to[0] - x, Box.of(now).maxY - player.minY, to[2] - z};
        return Math.sqrt(way[0] * way[0] + way[1] * way[1] + way[2] * way[2]) > FASTEST || !holds(now) ? null : way;
    }

    /** How far someone has to be lifted who stood on the ground or on the body, so that they are on top of what is in their feet now. */
    public double lift(Box player) {
        double top = player.minY;
        for (Block block : blocks) {
            if (!holds(block) || Math.abs(block.x() - player.minX) > NEAR || Math.abs(block.z() - player.minZ) > NEAR) continue;
            Box box = Box.of(block);
            if (box.maxY > top && box.maxY <= player.minY + STEP && box.meets(player)) top = box.maxY;
        }
        return top - player.minY;
    }

    /** What is firm for them now: everything that is close but not in them, and of that {@code most} boxes, the closest. */
    public List<Box> firm(Box player, int most) {
        Box near = player.inflated(NEAR);
        return boxes(blocks).stream().filter(box -> box.meets(near) && !box.meets(player))
            .sorted(Comparator.comparingDouble(player::away)).limit(most).toList();
    }

    /** All that would be firm for someone who is not in it. */
    public static List<Box> boxes(List<Block> blocks) {
        return blocks.stream().filter(BossFooting::holds).map(Box::of).toList();
    }

    /** What is in the ground does not count, but what comes out of it does. */
    private static boolean holds(Block block) {
        return block.y() > 0 && Math.min(block.sizeX(), Math.min(block.sizeY(), block.sizeZ())) >= SMALLEST;
    }
}
