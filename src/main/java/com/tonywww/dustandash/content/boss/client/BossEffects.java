package com.tonywww.dustandash.content.boss.client;

import com.tonywww.dustandash.content.boss.BossConfig;
import com.tonywww.dustandash.content.boss.BossEntity;
import com.tonywww.dustandash.content.boss.client.BossClient.Frame;
import com.tonywww.dustandash.content.boss.rules.BossFight.DeepGround;
import com.tonywww.dustandash.content.boss.rules.BossForms;
import com.tonywww.dustandash.content.boss.rules.BossForms.Block;
import com.tonywww.dustandash.content.boss.rules.BossForms.Turn;
import com.tonywww.dustandash.content.boss.rules.BossMoves;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Move;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Plan;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Spot;
import com.tonywww.dustandash.platform.client.BlockTextures;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Pieces, cracks, shadows and white outlines around one boss. Each of them says one thing: what it is, what it does, or how strong
 * that was. They only follow what really happens in the fight, change with every tick and are drawn by {@link BossEffectsShape}.
 */
final class BossEffects {
    static final double TICK = 0.05;
    private static final int MOST_PIECES = 900;
    private static final int MOST_SHADOWS = 900;
    private static final int MOST_CRACKED = 250;
    /** The cracks in a block of the ground are drawn in so many squares each way. */
    static final int CRACK_GRAIN = 8;
    static final double SHADOW_LASTS = 0.34;
    static final double HOP_LASTS = 0.42;
    private static final double OUTLINE_LASTS = 0.13;
    /** What there is of each kind with the particles turned down, as the game does it. */
    private static final double[] PARTICLES = {1, 0.5, 0.2};

    /** Where a piece goes. */
    private enum Way {
        FALLS, TO_THE_BOSS, STRAIGHT
    }

    /** A small cube, a part of a block. Places are in blocks, speeds in blocks per second. */
    static final class Piece {
        final BlockTextures.Area texture;
        final double size;
        final double angle;
        private final double lasts;
        private final Way way;
        double left;
        Vec3 before;
        Vec3 at;
        private Vec3 speed;

        private Piece(Vec3 at, Vec3 speed, BlockTextures.Area texture, double size, double lasts, Way way) {
            this.before = at;
            this.at = at;
            this.speed = speed;
            this.texture = texture;
            this.size = size;
            this.lasts = lasts;
            this.left = lasts;
            this.way = way;
            this.angle = Math.random() * 6;
        }

        private boolean isOver(Vec3 boss) {
            left -= TICK;
            if (way == Way.FALLS) {
                speed = speed.add(0, -20 * TICK, 0);
            } else if (way == Way.TO_THE_BOSS) {
                speed = speed.add(boss.subtract(at).normalize().scale(26 * (1 - left / lasts) * TICK));
            }
            before = at;
            Vec3 next = at.add(speed.scale(TICK));
            at = new Vec3(next.x(), Math.max(size / 2, next.y()), next.z());
            return left <= 0;
        }
    }

    /** A block of the ground that jumps up where it was struck. {@code age} is in seconds, below 0 it waits. */
    static final class Hop {
        final int x;
        final int z;
        final double height;
        final BlockTextures.Area texture;
        double age = -Math.random() * 0.06;

        private Hop(int x, int z, double height, BlockTextures.Area texture) {
            this.x = x;
            this.z = z;
            this.height = height;
            this.texture = texture;
        }
    }

    /** Where a block of the body has just been, the world is not yet back. */
    static final class Shadow {
        final Block block;
        double left = SHADOW_LASTS;

        private Shadow(Block block) {
            this.block = block;
        }
    }

    /** Something it tried to be, for a moment: cubes that are {@code size} wide. */
    static final class Outline {
        final List<Vec3> cubes;
        final Turn turn;
        final double size;
        private double left;

        private Outline(List<Vec3> cubes, Turn turn, double size, double left) {
            this.cubes = cubes;
            this.turn = turn;
            this.size = size;
            this.left = left;
        }
    }

    private final Random random = new Random();
    private final Deque<Piece> pieces = new ArrayDeque<>();
    private final Deque<Shadow> shadows = new ArrayDeque<>();
    private final List<Hop> hops = new ArrayList<>();
    private final List<Outline> outlines = new ArrayList<>();
    /** For each cracked block of the ground, a bit for each of its squares. */
    private final Map<Spot, Long> cracks = new LinkedHashMap<>();
    private Plan plan;
    private int tick;
    @Nullable
    private DeepGround deepGround;
    private int phase;
    private int hurtTime;
    /** How many outlines still follow. */
    private int more;
    /** The blocks of the ground that this move has struck already, and where its own were a tick ago. */
    private final Set<Spot> struck = new HashSet<>();
    private List<Block> body = List.of();

    Collection<Piece> pieces() {
        return pieces;
    }

    Collection<Shadow> shadows() {
        return shadows;
    }

    Collection<Hop> hops() {
        return hops;
    }

    Collection<Outline> outlines() {
        return outlines;
    }

    Map<Spot, Long> cracks() {
        return cracks;
    }

    @Nullable
    Spot deepGround() {
        return deepGround == null ? null : deepGround.middle();
    }

    double deepness(float partialTick) {
        return deepGround == null ? 0 : deepGround.strength(tick + partialTick);
    }

    /** The same number between 0 and 1 for the same two. */
    static double scatter(int one, int two) {
        double value = Math.sin(one * 12.9898 + two * 78.233) * 43758.5453;
        return value - Math.floor(value);
    }

    /** How heavy a move is, from 0 to 1: that many pieces there are, that high the ground jumps, and that much the view shakes. */
    static double power(Move move) {
        return switch (move) {
            case ROLL, SWEEP, ECHO -> 0.3;
            case PRESS, EVERT, SPIKE, CUT, FLIP, ARC, SINK -> 0.6;
            case LOOP, SLAM, PASS, UNFOLD, WRAP -> 1;
            default -> 0;
        };
    }

    void tick(Frame frame, boolean beatStarts) {
        tick++;
        Vec3 heart = heart(frame);
        pieces.removeIf(piece -> piece.isOver(heart));
        shadows.removeIf(shadow -> (shadow.left -= TICK) <= 0);
        hops.removeIf(hop -> (hop.age += TICK) >= HOP_LASTS);
        outlines.removeIf(outline -> (outline.left -= TICK) <= 0);
        if (plan != frame.plan()) {
            plan = frame.plan();
            deepGround = DeepGround.after(deepGround, plan, tick);
            struck.clear();
            body = List.of();
            // While it takes another shape, others flash up that it did not get right.
            more = plan.move() == Move.STEP ? 2 : plan.move() == Move.RESHAPE || plan.move() == Move.SHIFT ? 6 : 0;
        }
        if (plan.move() == Move.SCATTER && frame.beat() > 7) {
            heal();
        }
        double amount = BossConfig.SHOW.effects.get() / 100.0 * PARTICLES[Minecraft.getInstance().options.particles().get().ordinal()];
        if (amount == 0) {
            return;
        }
        BossEntity boss = frame.boss();
        BlockTextures.Area dust = BlockTextures.of(boss.ground());
        if (boss.phase() > phase && phase > 0) {
            for (int i = count(160 * amount); i > 0; i--) {
                Spot at = around(3 + random.nextDouble() * 12);
                add(new Vec3(at.x(), 0.2, at.z()), new Vec3(0, 1, 0), dust, 0.12 + random.nextDouble() * 0.2, 1.6, Way.TO_THE_BOSS);
            }
        }
        phase = boss.phase();
        if (boss.hurtTime > hurtTime) {
            wounded(frame, amount);
        }
        hurtTime = boss.hurtTime;
        if (more > 0 && tick % 2 == 0) {
            more--;
            outlines.add(mistake(frame));
        }
        double power = power(plan.move());
        if (power > 0) {
            attack(frame, power, amount, dust);
        }
    }

    /** What comes along with a move that strikes. */
    private void attack(Frame frame, double power, double amount, BlockTextures.Area dust) {
        double beat = frame.beat();
        Move move = plan.move();
        double low = plan.floor(beat);
        if (beat < move.warningBeats()) {
            // It draws strength from the ground it is going to strike.
            for (int i = 0, found = 0; i < 40 && found < power * 9 * amount; i++) {
                double x = (random.nextDouble() - 0.5) * 30;
                double z = (random.nextDouble() - 0.5) * 30;
                if (BossGroundShape.isBlack(frame, x, z)) {
                    found++;
                    add(new Vec3(x, BossGroundShape.height(frame) + 0.05, z), new Vec3(0, 1.5 + random.nextDouble() * 2, 0), dust,
                        0.06 + random.nextDouble() * 0.12, 1.1, Way.TO_THE_BOSS);
                }
            }
        } else if (beat < move.warningBeats() + move.strikeBeats() + 0.25) {
            strike(frame, power, amount, low);
        }
        if (low > 1) {
            // The dust under it goes up with it.
            Spot foot = plan.foot(beat);
            for (int i = count(4 * amount); i > 0; i--) {
                Spot at = around(random.nextDouble() * 4);
                add(new Vec3(foot.x() + at.x(), random.nextDouble() * low * 0.8, foot.z() + at.z()), new Vec3(0, 5 + random.nextDouble() * 6, 0), dust,
                    0.08 + random.nextDouble() * 0.14, 0.9, Way.TO_THE_BOSS);
            }
        }
        if (move == Move.WRAP && beat > 1 && beat < 6) {
            // Pieces go out through one opening and come in through the other.
            Spot open = BossMoves.opening(plan);
            for (int i = count(6 * amount); i > 0; i--) {
                double side = (random.nextDouble() - 0.5) * 5;
                double along = random.nextBoolean() ? 6 + random.nextDouble() * 9 : -BossMoves.ARENA;
                add(new Vec3(open.x() * along + open.z() * side, random.nextDouble() * 9, open.z() * along - open.x() * side),
                    new Vec3(open.x() * 14, 0, open.z() * 14), dust, 0.1 + random.nextDouble() * 0.2, 0.6, Way.STRAIGHT);
            }
        }
    }

    private void strike(Frame frame, double power, double amount, double low) {
        List<Block> now = BossMoves.blocks(plan, frame.beat(), true);
        // These two move all the time and would leave too many.
        double share = (plan.move() == Move.EVERT || plan.move() == Move.ROLL ? 0.2 : 0.55) * amount;
        int thrown = 0;
        for (int i = 0; i < now.size(); i++) {
            Block block = now.get(i);
            if (i < body.size() && scatter(i, (int) (plan.seed() & 1023)) < share) {
                Block old = body.get(i);
                double way = Math.sqrt(Mth.square(block.x() - old.x()) + Mth.square(block.y() - old.y()) + Mth.square(block.z() - old.z()));
                if (way > 0.3 && way < 6) {
                    shadows.add(new Shadow(old));
                }
            }
            Spot place = new Spot(Math.round(block.x()), Math.round(block.z()));
            if (block.y() - low - block.sizeY() / 2 < 0.8 && Math.hypot(place.x(), place.z()) < BossMoves.ARENA && struck.add(place)) {
                BlockState ground = frame.boss().ground(place.x(), place.z());
                if (low > 1) {
                    outlines.add(new Outline(List.of(new Vec3(place.x(), low - 0.45, place.z())), Turn.NONE, 1, 0.22 + random.nextDouble() * 0.2));
                } else if (!ground.isAir()) {
                    hops.add(new Hop((int) place.x(), (int) place.z(), power * (0.35 + random.nextDouble() * 0.6), BlockTextures.of(ground)));
                    crack(place, power);
                }
                if (thrown++ < 40) {
                    BlockTextures.Area ofGround = BlockTextures.of(ground.isAir() ? frame.boss().ground() : ground);
                    BlockTextures.Area ofBody = BossBodyShape.texture(block, frame.boss());
                    for (int j = count((1 + power * 4) * amount); j > 0; j--) {
                        add(new Vec3(place.x() + random.nextDouble() - 0.5, low + 0.3, place.z() + random.nextDouble() - 0.5),
                            new Vec3((random.nextDouble() - 0.5) * 5, 2 + random.nextDouble() * 7 * power, (random.nextDouble() - 0.5) * 5),
                            random.nextDouble() < 0.3 ? ofBody : ofGround, 0.1 + random.nextDouble() * 0.24, 0.6 + random.nextDouble() * 0.7, Way.FALLS);
                    }
                }
            }
        }
        while (shadows.size() > MOST_SHADOWS) {
            shadows.remove();
        }
        body = now;
    }

    /** Pieces break off where the player is closest to it. */
    private void wounded(Frame frame, double amount) {
        BossMoves.blocks(plan, frame.beat(), true).stream()
            .min(Comparator.comparingDouble(block -> frame.eye().distanceToSqr(block.x(), block.y(), block.z())))
            .ifPresent(block -> {
                BlockTextures.Area texture = BossBodyShape.texture(block, frame.boss());
                for (int i = count(12 * amount); i > 0; i--) {
                    Spot away = around((1 + random.nextDouble() * 4) * 1.1);
                    add(new Vec3(block.x(), block.y(), block.z()), new Vec3(away.x(), 2 + random.nextDouble() * 3, away.z()), texture,
                        0.1 + random.nextDouble() * 0.2, 0.7 + random.nextDouble() * 0.6, Way.FALLS);
                }
            });
    }

    /** The ground stays cracked where it was struck, until the boss is gone. */
    private void crack(Spot place, double power) {
        long squares = cracks.getOrDefault(place, 0L);
        if (Long.bitCount(squares) > 24) {
            return;
        }
        int x = CRACK_GRAIN / 2;
        int z = CRACK_GRAIN / 2;
        for (int i = 0; i < 7 + power * 14; i++) {
            squares |= 1L << z * CRACK_GRAIN + x;
            int step = random.nextInt(4);
            x += step == 0 ? 1 : step == 1 ? -1 : 0;
            z += step == 2 ? 1 : step == 3 ? -1 : 0;
            if (x < 0 || x >= CRACK_GRAIN || z < 0 || z >= CRACK_GRAIN) {
                x = CRACK_GRAIN / 2;
                z = CRACK_GRAIN / 2;
            }
        }
        cracks.put(place, squares);
        if (cracks.size() > MOST_CRACKED) {
            cracks.remove(cracks.keySet().iterator().next());
        }
    }

    private void heal() {
        for (int i = 0; i < 3 && !cracks.isEmpty(); i++) {
            cracks.remove(cracks.keySet().iterator().next());
        }
    }

    /** It knows these things, but puts them together the wrong way: the lower part is of one of them and the upper part of another. */
    private Outline mistake(Frame frame) {
        List<int[]> below = Known.any(random);
        List<int[]> above = Known.any(random);
        int cut = Math.max(1, (int) Math.round(Known.height(below) * (0.35 + random.nextDouble() * 0.4)));
        int from = (int) (Known.height(above) * (0.2 + random.nextDouble() * 0.4));
        int aside = random.nextInt(3) - 1;
        int ahead = random.nextInt(3) - 1;
        boolean turned = random.nextBoolean();
        double yaw = plan.from().yaw() + (random.nextDouble() - 0.5) * 1.2;
        List<Vec3> cubes = new ArrayList<>();
        below.stream().filter(cube -> cube[1] < cut).forEach(cube -> cubes.add(new Vec3(cube[0], cube[1] + 0.5, cube[2])));
        above.stream().filter(cube -> cube[1] >= from).forEach(cube ->
            cubes.add(new Vec3((turned ? cube[2] : cube[0]) + aside, cube[1] - from + cut + 0.5, (turned ? -cube[0] : cube[2]) + ahead)));
        double top = cubes.stream().mapToDouble(Vec3::y).max().orElse(1);
        double tall = BossMoves.blocks(plan, frame.beat(), false).stream().mapToDouble(Block::y).max().orElse(0) - plan.floor(frame.beat());
        Spot foot = plan.foot(frame.beat());
        Vec3 at = new Vec3(foot.x(), plan.floor(frame.beat()), foot.z());
        double size = BossForms.clamp(tall / top, 1, 2.4);
        return new Outline(cubes.stream().map(cube -> cube.yRot((float) yaw).scale(size).add(at)).toList(), Boxes.turned(yaw, 0), size, OUTLINE_LASTS);
    }

    /** Where what it draws to itself goes. */
    private static Vec3 heart(Frame frame) {
        Spot foot = frame.plan().foot(frame.beat());
        return new Vec3(foot.x(), frame.plan().floor(frame.beat()) + 4, foot.z());
    }

    private void add(Vec3 at, Vec3 speed, BlockTextures.Area texture, double size, double lasts, Way way) {
        // A quarter of the texture is enough for a piece, as the game does it.
        float u = random.nextFloat() * 0.75F;
        float v = random.nextFloat() * 0.75F;
        float width = texture.right() - texture.left();
        float height = texture.bottom() - texture.top();
        BlockTextures.Area part = new BlockTextures.Area(texture.left() + u * width, texture.top() + v * height,
            texture.left() + (u + 0.25F) * width, texture.top() + (v + 0.25F) * height);
        pieces.add(new Piece(at, speed, part, size, lasts, way));
        if (pieces.size() > MOST_PIECES) {
            pieces.remove();
        }
    }

    private Spot around(double distance) {
        double angle = random.nextDouble() * Math.PI * 2;
        return new Spot(Math.cos(angle) * distance, Math.sin(angle) * distance);
    }

    /** A whole number that is {@code wanted} on average. */
    private int count(double wanted) {
        return (int) (wanted + random.nextDouble());
    }

    /** Things of the world it has seen, each as the cubes it is made of. */
    private static final class Known {
        private static final List<List<int[]>> ALL = List.of(
            // A tree
            join(box(0, 0, 0, 3, 0, 0, (x, y, z) -> true), box(-2, 2, 3, 5, -2, 2, (x, y, z) -> Math.abs(x) + Math.abs(z) + y - 3 < 4 && (x != 0 || z != 0 || y > 3))),
            // A well
            join(box(-1, 1, 0, 1, -1, 1, (x, y, z) -> x != 0 || z != 0), box(-1, 1, 2, 3, 0, 0, (x, y, z) -> x != 0), box(-1, 1, 4, 4, -1, 1, (x, y, z) -> true)),
            // A door that stands open
            box(-2, 2, 0, 5, 0, 0, (x, y, z) -> Math.abs(x) == 2 || y == 5 || x == 1),
            // A boat
            join(box(-3, 3, 0, 1, -1, 1, (x, y, z) -> y == 0 ? Math.abs(x) < 3 : Math.abs(x) > 1 || z != 0), box(0, 0, 1, 5, 0, 0, (x, y, z) -> true),
                box(0, 0, 3, 4, -2, 2, (x, y, z) -> true)),
            // A house
            join(box(-2, 2, 0, 2, -2, 2, (x, y, z) -> (Math.abs(x) == 2 || Math.abs(z) == 2) && !(z == 2 && x == 0 && y < 2)),
                box(-2, 2, 3, 5, -2, 2, (x, y, z) -> Math.abs(x) <= 5 - y)),
            // An animal
            join(box(-1, 1, 0, 0, -1, 2, (x, y, z) -> x != 0 && (z == -1 || z == 2)), box(-1, 1, 1, 2, -1, 2, (x, y, z) -> true),
                box(0, 0, 3, 3, 2, 3, (x, y, z) -> true), box(-1, 1, 3, 4, 3, 3, (x, y, z) -> true)),
            // Stairs
            box(-1, 2, 0, 4, -2, 2, (x, y, z) -> y == z + 2));

        private interface Where {
            boolean isPartOfIt(int x, int y, int z);
        }

        private static List<int[]> box(int west, int east, int bottom, int top, int north, int south, Where where) {
            List<int[]> cubes = new ArrayList<>();
            for (int x = west; x <= east; x++) {
                for (int y = bottom; y <= top; y++) {
                    for (int z = north; z <= south; z++) {
                        if (where.isPartOfIt(x, y, z)) {
                            cubes.add(new int[] {x, y, z});
                        }
                    }
                }
            }
            return cubes;
        }

        @SafeVarargs
        private static List<int[]> join(List<int[]>... parts) {
            List<int[]> all = new ArrayList<>();
            for (List<int[]> part : parts) {
                all.addAll(part);
            }
            return all;
        }

        private static List<int[]> any(Random random) {
            return ALL.get(random.nextInt(ALL.size()));
        }

        private static int height(List<int[]> cubes) {
            return cubes.stream().mapToInt(cube -> cube[1]).max().orElse(0) + 1;
        }
    }
}
