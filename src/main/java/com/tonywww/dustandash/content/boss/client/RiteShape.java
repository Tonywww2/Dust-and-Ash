package com.tonywww.dustandash.content.boss.client;

import com.tonywww.dustandash.content.boss.BossEntity;
import com.tonywww.dustandash.content.boss.RiteEntity;
import com.tonywww.dustandash.content.boss.RitePacket.Part;
import com.tonywww.dustandash.content.boss.RitePacket.Shown;
import com.tonywww.dustandash.content.boss.client.RiteClient.Seen;
import com.tonywww.dustandash.content.boss.rules.BossForms;
import com.tonywww.dustandash.content.boss.rules.BossForms.Turn;
import com.tonywww.dustandash.content.boss.rules.BossMoves;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Spot;
import com.tonywww.dustandash.content.boss.rules.RiteState;
import com.tonywww.dustandash.content.boss.rules.RiteState.Stage;
import com.tonywww.dustandash.platform.client.BlockTextures;
import com.tonywww.dustandash.platform.client.PlatformView;
import com.tonywww.dustandash.platform.client.WorldShape;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Draws a ritual: with {@link Mode#BLOCKS} everything white and coloured, with {@link Mode#MODELS} the blocks that are in the air, with
 * {@link Mode#HOLES} what is black, and with {@link Mode#FLAT} what surrounds containers. All places count from the middle of the altar,
 * on the ground.
 *
 * @param time how long the ritual has lasted
 * @param beat how many beats ago the name was written; below 0 if it was not
 * @param eye  where the camera is
 * @param lit  the element towards which the boss grows; 0 if there is none
 */
record RiteShape(RiteState state, Seen seen, List<Shown> blocks, BlockState ground, double time, double beat, Vec3 eye, int lit, Mode mode) implements WorldShape {
    private static final double CIRCLE = Math.PI * 2;
    private static final int BLOOD = 0x86120E;
    private static final int FRESH = 0xFF291A;
    private static final int PALE = 0xFFDBC7;
    /** Wood, metal, water, earth and fire. */
    private static final int[] GEMS = {0x58B04A, 0xE0B23C, 0x5B8FE0, 0x9A6A3C, 0xD9523A};
    private static final int LIGHT_GEM = 0xFFFBE6;
    /** How bright each of the eight sides of a gem is. */
    private static final double[] FACETS = {1, 0.82, 0.68, 0.9, 0.62, 0.5, 0.42, 0.56};
    private static final double GEM_SIZE = 0.48;
    /** In the end the gems are so far outside of the line. */
    private static final double OUTSIDE = 1.3;
    private static final int RISES = 46;
    private static final int DROPS = 26;
    /** The pixels of a white circle, each a sixteenth of a block: its row, the first column and the one after the last. */
    private static final List<int[]> PIXELS = circle();
    /** The signs in the sky: how far away, how high, how wide each is and how far from one to the next. They are close enough to cover what is in the air. */
    private static final double SIGN_AWAY = 6;
    private static final double SIGN_PITCH = Math.toRadians(27);
    private static final double SIGN_SIZE = 1.7;
    private static final double SIGN_STEP = 2.2;

    /**
     * Where the blocks stand around the arena before they close in: the {@code cells} hold x, z and how many there are, and each block
     * has a cell and a place in it, by its number.
     */
    record Ring(List<int[]> cells, int[] cell, int[] layer) {
        private static final List<int[]> ALL = IntStream.rangeClosed(-18, 18).boxed()
            .flatMap(x -> IntStream.rangeClosed(-18, 18).mapToObj(z -> new int[] {x, z}))
            .filter(at -> Math.hypot(at[0], at[1]) >= BossMoves.ARENA + 0.6 && Math.hypot(at[0], at[1]) < BossMoves.ARENA + 1.7)
            .sorted(Comparator.comparingDouble(at -> Math.atan2(at[0], at[1]))).toList();

        static Ring of(List<Shown> blocks) {
            List<Integer> order = IntStream.range(0, blocks.size()).filter(i -> RiteClient.isInTheAir(blocks.get(i))).boxed()
                .sorted(Comparator.comparingDouble(i -> Math.atan2(blocks.get(i).x(), blocks.get(i).z()))).toList();
            int[] cell = new int[blocks.size()];
            int[] layer = new int[blocks.size()];
            List<int[]> cells = ALL.stream().map(at -> new int[] {at[0], at[1], 0}).toList();
            for (int i = 0; i < order.size(); i++) {
                int here = (int) ((long) i * cells.size() / order.size());
                cell[order.get(i)] = here;
                layer[order.get(i)] = cells.get(here)[2]++;
            }
            return new Ring(cells, cell, layer);
        }
    }

    static RiteShape of(RiteEntity rite, Seen seen, float partialTick) {
        RiteState state = rite.state();
        BossEntity boss = state.stage() == Stage.FIGHTING ? BossClient.nearest() : null;
        // The ritual looks as it does in the end until the boss is seen.
        double beat = state.stage() == Stage.NAMED ? Math.max(0, state.stageAge() + partialTick) / RiteState.BEAT
            : state.stage() == Stage.FIGHTING && boss == null ? RiteState.COMES : -1;
        int lit = boss == null || boss.plan() == null ? 0 : boss.plan().setting().drift().ordinal();
        return new RiteShape(state, seen, rite.shown(), rite.level().getBlockState(rite.blockPosition().below()), state.age() + partialTick, beat,
            PlatformView.eye().subtract(rite.position()), lit, Mode.BLOCKS);
    }

    RiteShape as(Mode mode) {
        return new RiteShape(state, seen, blocks, ground, time, beat, eye, lit, mode);
    }

    private boolean isPreparing() {
        return state.stage() == Stage.PREPARING;
    }

    @Override
    public void draw(Vertices vertices) {
        Boxes boxes = new Boxes(vertices, Vec3.ZERO, eye);
        switch (mode) {
            case BLOCKS -> {
                drawLine(boxes);
                drawAltar(boxes);
                drawFrame(boxes);
                drawCircles(boxes);
                drawBlood(boxes);
                drawCarvings(boxes);
                drawWave(boxes);
                drawGems(boxes);
                drawPair(boxes);
                drawSigns(boxes);
            }
            case MODELS -> drawBlocks(boxes);
            case HOLES -> {
                drawLine(boxes);
                drawAltar(boxes);
                drawGaps(boxes);
                drawPair(boxes);
            }
            case FLAT -> drawMachines(boxes);
            default -> {
            }
        }
    }

    // On the ground

    private void drawLine(Boxes boxes) {
        if (isPreparing() || beat >= 0) {
            RiteLine.draw(boxes, state, seen.ground, time, eye, mode == Mode.HOLES);
        }
    }

    /** Where someone has to build something. It sinks once the name is written. */
    private void drawFrame(Boxes boxes) {
        if (!state.hasFrame() || !state.isCleared() || !isPreparing() && (beat < 0 || beat >= RiteState.RING_FORMS)) {
            return;
        }
        double side = 2 * RiteState.FRAME_REACH + 1;
        double height = RiteState.FRAME_HEIGHT * (1 - Boxes.eased(beat - RiteState.TAKEN_BEATS, 4));
        boxes.box(BossMoves.REFUGE.x(), height / 2 + 0.065, BossMoves.REFUGE.z(), Turn.NONE, side, height, side).beams(0.06, 0.03);
    }

    private void drawCircles(Boxes boxes) {
        if (!isPreparing() || !state.isCleared()) {
            return;
        }
        for (int circle = 0; circle < state.circles().size(); circle++) {
            if (state.gem(circle) == 0) {
                drawCircle(boxes, state.circles().get(circle));
            }
        }
        for (int side = 0; side < state.sides().size(); side++) {
            if (state.crystal(side) == 0) {
                drawCircle(boxes, state.sides().get(side));
            }
        }
    }

    private static List<int[]> circle() {
        return IntStream.range(-12, 12).boxed().flatMap(row -> IntStream.range(-12, 12).filter(column -> isInCircle(row, column) && !isInCircle(row, column - 1))
            .mapToObj(first -> new int[] {row, first, IntStream.range(first, 13).filter(column -> !isInCircle(row, column)).findFirst().orElseThrow()})).toList();
    }

    private static boolean isInCircle(int row, int column) {
        double away = Math.hypot(row + 0.5, column + 0.5);
        return away >= 9.5 && away < 11.5;
    }

    private void drawCircle(Boxes boxes, Spot at) {
        double pixel = (1 + 0.05 * Math.sin(time * 0.25)) / 16;
        for (int[] run : PIXELS) {
            plate(boxes, at.x() + run[1] * pixel, at.x() + run[2] * pixel, 0.02, at.z() + run[0] * pixel, at.z() + (run[0] + 1) * pixel, Boxes.WHITE);
        }
    }

    private static void plate(Boxes boxes, double west, double east, double y, double north, double south, int color) {
        boxes.plate(west, y, south, color);
        boxes.plate(east, y, south, color);
        boxes.plate(east, y, north, color);
        boxes.plate(west, y, north, color);
    }

    /** What has gone up leaves black behind, which the dust fills. */
    private void drawGaps(Boxes boxes) {
        if (!isPreparing()) {
            return;
        }
        for (int i = 0; i < blocks.size(); i++) {
            Shown block = blocks.get(i);
            double age = time - leaves(i);
            double size = 0.98 * (1 - Boxes.eased(age - RISES, 30));
            if (block.part() == Part.GROUND && block.y() == 0 && age > 0 && size > 0.02) {
                boxes.box(block.x(), 0.012, block.z(), Turn.NONE, size, 0.024, size).hole();
            }
        }
    }

    // Blocks

    /** When a block goes up. */
    private double leaves(int number) {
        Shown block = blocks.get(number);
        if (block.part() == Part.GROUND) {
            return state.clearedAt(RiteState.sector(block.x(), block.z())) + 16 * BossEffects.scatter(number, 6);
        }
        double named = time - beat * RiteState.BEAT;
        return named + 7 * (RiteState.FRAME_HEIGHT - block.y()) + 8 * BossEffects.scatter(number, 6);
    }

    private void drawBlocks(Boxes boxes) {
        for (int i = 0; i < blocks.size(); i++) {
            Shown block = blocks.get(i);
            if (state.stage() == Stage.RETURNING) {
                drawReturning(boxes, i, block);
            } else if (block.part() != Part.ALTAR && (isPreparing() || beat >= 0 && beat < RiteState.RING_CLOSES)) {
                drawHovering(boxes, i, block);
            }
        }
    }

    private static void draw(Boxes boxes, Shown block, Vec3 at, Turn turn, double size) {
        boxes.cube(at.x(), at.y(), at.z(), turn, size).model(BlockTextures.model(Block.stateById(block.kind())), Boxes.WHITE, Light.AROUND);
    }

    private static Vec3 home(Shown block) {
        return new Vec3(block.x(), block.y() + 0.5, block.z());
    }

    /** Where a block is in the air. */
    private Vec3 hovering(int number, Shown block) {
        double away = BossForms.clamp(Math.hypot(block.x(), block.z()) + (BossEffects.scatter(number, 1) - 0.5) * 6, 7, 17.5);
        double angle = Math.atan2(block.x(), block.z()) + time * (0.0022 + 0.002 * BossEffects.scatter(number, 3));
        double height = 5.5 + BossEffects.scatter(number, 2) * 9 + 0.35 * Math.sin(time * 0.03 + number);
        return new Vec3(Math.sin(angle) * away, height, Math.cos(angle) * away);
    }

    private void drawHovering(Boxes boxes, int number, Shown block) {
        double age = time - leaves(number);
        Vec3 at = home(block);
        double tilt = 0;
        double size = 1;
        if (age > 0) {
            double up = Boxes.eased(age, RISES);
            at = at.lerp(hovering(number, block), up);
            tilt = up * 0.5 * Math.sin(time * 0.02 + number);
            // After a lost fight those that had gone up before are there again.
            double again = isPreparing() && state.stageAge() < state.age() && age > state.stageAge() ? Boxes.eased(state.stageAge(), 20) : 1;
            size = again;
        }
        if (beat > RiteState.RING_FORMS) {
            double near = Boxes.eased(beat - RiteState.RING_FORMS - BossEffects.scatter(number, 9) * 1.2, 2.2);
            int[] cell = seen.ring.cells().get(seen.ring.cell()[number]);
            double sunk = (cell[2] - 1) * Boxes.eased(beat - RiteState.RING_CLOSES + 1, 1);
            at = at.lerp(new Vec3(cell[0], seen.ring.layer()[number] + 0.5 - sunk, cell[1]), near);
            tilt *= 1 - near;
        }
        if (size > 0.02 && at.y() > -0.5) {
            draw(boxes, block, at, tilt == 0 ? Turn.NONE : Boxes.turned(tilt, tilt * 1.3), size);
        }
    }

    /** In the end it sinks until only its top is seen. */
    private void drawAltar(Boxes boxes) {
        double since = state.stageAge() + time - state.age();
        double sunk = switch (state.stage()) {
            // It has come up again if someone else tries it after a lost fight.
            case PREPARING -> state.stageAge() < state.age() ? 1 - Boxes.eased(since, 20) : 0;
            case NAMED -> Boxes.eased(beat - 9, 3);
            case FIGHTING -> 1;
            case RETURNING -> since >= RiteState.back(0, 0, 0) + 1 ? -1 : state.isWon() ? 1 : 0;
        };
        if (sunk >= 0) {
            RiteAltar.draw(boxes, state, blocks, time, sunk, mode == Mode.HOLES);
        }
    }

    private void drawReturning(Boxes boxes, int number, Shown block) {
        double since = time - state.age() + state.stageAge();
        int back = RiteState.back(block.x(), block.y(), block.z());
        // The block in the world is seen a tick after it is there.
        if (since >= back + 1) {
            return;
        }
        double part = Boxes.eased(since - back + RiteState.FLIES, RiteState.FLIES);
        Vec3 from;
        if (block.part() == Part.ALTAR) {
            // What it consists of comes out of it again.
            if (block.y() == 0 || part <= 0) {
                return;
            }
            from = new Vec3(0, 0.5, 0);
        } else if (state.isWon()) {
            if (part <= 0) {
                return;
            }
            double angle = BossEffects.scatter(number, 1) * CIRCLE;
            double away = 9 + BossEffects.scatter(number, 2) * 14;
            from = new Vec3(Math.sin(angle) * away, 26 + BossEffects.scatter(number, 5) * 12, Math.cos(angle) * away);
        } else {
            from = hovering(number, block);
        }
        double left = 1 - part;
        draw(boxes, block, from.lerp(home(block), part), block.part() == Part.ALTAR ? Turn.NONE
            : Boxes.turned(left * 0.5 * Math.sin(time * 0.02 + number), left * 0.6), 1);
    }

    /** What closes over the ground and has to be jumped over. */
    private void drawWave(Boxes boxes) {
        double radius = RiteState.ring(beat);
        if (beat < RiteState.RING_CLOSES || radius <= 0) {
            return;
        }
        List<BlockState> air = blocks.stream().filter(RiteClient::isInTheAir).map(block -> Block.stateById(block.kind())).filter(BlockState::canOcclude).toList();
        int reach = (int) BossMoves.ARENA + 2;
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                double away = Math.abs(Math.hypot(x, z) - radius);
                if (away < 1) {
                    double height = 0.66 * Math.cos(away * Math.PI / 2) + 0.02;
                    BlockState block = air.isEmpty() ? ground : air.get((int) (BossEffects.scatter(x, z) * air.size()));
                    boxes.box(x, height / 2, z, Turn.NONE, 0.98, height, 0.98).textured(BlockTextures.of(block), Light.AROUND);
                }
            }
        }
    }

    // Gems, light and dark

    /** They lie in their circles until all of them are there. Then they go to the edge, and in the fight one of them shines. */
    private void drawGems(Boxes boxes) {
        // They are used up.
        double left = state.stage() != Stage.RETURNING ? 1 : state.isWon() ? 1 - Boxes.eased(state.stageAge() + time - state.age(), 30) : 0;
        if (left <= 0) {
            return;
        }
        double out = state.gemsLaidAt() == 0 ? 0 : Boxes.eased(time - state.gemsLaidAt(), 60);
        for (int circle = 0; circle < RiteState.CIRCLES.size(); circle++) {
            int element = state.gem(circle);
            if (element == 0) {
                continue;
            }
            Spot spot = RiteState.CIRCLES.get(circle);
            double away = Mth.lerp(out, 1, (BossMoves.ARENA + OUTSIDE) / Math.hypot(spot.x(), spot.z()));
            double height = 1 + 0.5 * out + 10.4 * out * (1 - out) + 0.12 * Math.sin(time * 0.08 + element);
            boolean isLit = element == lit;
            double part = state.stage() != Stage.FIGHTING || isLit ? 1 : 0.55;
            gem(boxes, spot.x() * away, height, spot.z() * away, time * (isLit ? 0.09 : 0.03) + element, GEM_SIZE * left * (isLit ? 1.8 : 1), GEMS[element - 1], part);
        }
    }

    /** The two crystals, and what they become. */
    private void drawPair(Boxes boxes) {
        if (!isPreparing() && beat < 0) {
            return;
        }
        double merged = state.mergesFrom() == 0 ? 0 : (time - state.mergesFrom()) / RiteState.MERGES;
        if (merged < 1) {
            double near = Math.max(0, merged) * Math.max(0, merged);
            for (int side = 0; side < RiteState.SIDES.size(); side++) {
                int crystal = state.crystal(side);
                if (crystal == (mode == Mode.HOLES ? RiteState.DARK : RiteState.LIGHT)) {
                    gem(boxes, RiteState.SIDES.get(side).x() * (1 - near), Mth.lerp(near, 1.1, BossMoves.NOTHING_HEIGHT) + 0.08 * Math.sin(time * 0.1 + side), 0,
                        time * (0.04 + near * 0.4), GEM_SIZE, mode == Mode.HOLES ? 0 : LIGHT_GEM, 1.8);
                }
            }
            return;
        }
        double size = BossMoves.NOTHING_SIZE * Boxes.eased(merged - 1, 0.3);
        double yaw = time * 0.03 % (Math.PI / 2) * (1 - Boxes.eased(beat - 11, 1.9));
        boxes.cube(0, BossMoves.NOTHING_HEIGHT, 0, Boxes.turned(yaw, 0), size);
        if (mode == Mode.HOLES) {
            boxes.hole();
        } else {
            boxes.beams(0.07 * size, 0.03 * size);
        }
    }

    /** Eight sides, each as bright as the light would make it. */
    private void gem(Boxes boxes, double x, double y, double z, double yaw, double size, int color, double bright) {
        for (int side = 0; side < 8; side++) {
            boolean upper = side < 4;
            double left = yaw + side * Math.PI / 2;
            double right = left + Math.PI / 2;
            double wide = size * 0.72;
            double[][] corners = {{Math.sin(left) * wide, 0, Math.cos(left) * wide}, {Math.sin(right) * wide, 0, Math.cos(right) * wide}, {0, upper ? size : -size, 0}};
            int shade = Boxes.mixed(0, color, Math.min(1, FACETS[side] * bright));
            for (int i = 0; i < 4; i++) {
                // Against the clock for whoever sees it; the last corner counts twice.
                double[] corner = corners[upper ? Math.min(i, 2) : Math.max(0, 2 - i)];
                if (mode == Mode.HOLES) {
                    boxes.corner(x + corner[0], y + corner[1], z + corner[2], 0, 255);
                } else {
                    boxes.plate(x + corner[0], y + corner[1], z + corner[2], shade);
                }
            }
        }
    }

    // Blood and the name

    /** It does not fall to the ground. */
    private void drawBlood(Boxes boxes) {
        if (state.bled() == 0 || time - state.bledAt() > 34 + DROPS) {
            return;
        }
        for (int i = 0; i < DROPS; i++) {
            double way = (time - state.bledAt() - i * 0.9) / 34;
            if (way > 0 && way < 1) {
                double part = Boxes.eased(way, 1);
                double aside = 0.5 * Math.sin(way * Math.PI);
                boxes.cube(state.bledFrom(0) * (1 - part) + Math.sin(i * 2.4) * aside,
                    Mth.lerp(part, state.bledFrom(1), 1) + Math.sin(way * Math.PI) * (0.8 + 0.5 * Math.cos(i)),
                    state.bledFrom(2) * (1 - part) + Math.cos(i * 2.4) * aside, Boxes.turned(time * 0.1 + i, i), 0.05 + 0.05 * BossEffects.scatter(i, 0)).shining(BLOOD);
            }
        }
    }

    /** The signs on the four sides of the altar. */
    private void drawCarvings(Boxes boxes) {
        if (!isPreparing() && beat < 0) {
            return;
        }
        double pixel = 0.76 / Signs.SIDE;
        double sunk = 0.996 * Boxes.eased(beat - 9, 3);
        for (int side = 0; side < RiteState.SIGNS; side++) {
            if (state.sign(side) == 0) {
                continue;
            }
            int color = Boxes.mixed(FRESH, PALE, Boxes.eased(time - state.signAt(side), 24));
            double angle = side * Math.PI / 2;
            Signs.draw(state.sign(side) - 1, (from, to, row) -> {
                double left = (from - Signs.SIDE / 2.0) * pixel;
                double right = (to - Signs.SIDE / 2.0) * pixel;
                double top = 0.5 - sunk + (Signs.SIDE / 2.0 - row) * pixel;
                for (double[] corner : new double[][] {{left, top - pixel}, {right, top - pixel}, {right, top}, {left, top}}) {
                    boxes.plate(Math.sin(angle) * 0.504 + Math.cos(angle) * corner[0], corner[1], Math.cos(angle) * 0.504 - Math.sin(angle) * corner[0], color);
                }
            });
        }
    }

    /** Its name in the sky, one sign on each beat. In the end it falls apart. */
    private void drawSigns(Boxes boxes) {
        double lost = Boxes.eased(beat - 9, 2);
        for (int sign = 0; sign < Signs.COUNT; sign++) {
            double since = beat - RiteState.TAKEN_BEATS - sign;
            if (since <= 0 || lost >= 1) {
                continue;
            }
            int number = sign;
            double pixel = SIGN_SIZE / Signs.SIDE * (1 + 0.9 * Math.exp(-since * 7));
            double aside = (sign - 1.5) * SIGN_STEP;
            Signs.draw(sign, (from, to, row) -> {
                if (BossEffects.scatter(from + number * Signs.SIDE, row) >= lost) {
                    // Black around it, a little farther away.
                    inTheSky(boxes, 1.01, aside, (from - 0.4) * pixel, (to + 0.4) * pixel, (row - 0.4) * pixel, (row + 1.4) * pixel, pixel, 0);
                    inTheSky(boxes, 1, aside, from * pixel, to * pixel, row * pixel, (row + 1) * pixel, pixel, Boxes.WHITE);
                }
            });
        }
    }

    private void inTheSky(Boxes boxes, double away, double aside, double left, double right, double top, double bottom, double pixel, int color) {
        double half = Signs.SIDE / 2.0 * pixel;
        for (double[] corner : new double[][] {{left, bottom}, {right, bottom}, {right, top}, {left, top}}) {
            double x = aside + corner[0] - half;
            double y = half - corner[1];
            double ahead = SIGN_AWAY * Math.cos(SIGN_PITCH) - y * Math.sin(SIGN_PITCH);
            boxes.plate(eye.x() + away * (Math.sin(seen.yaw) * ahead - Math.cos(seen.yaw) * x), eye.y() + away * (SIGN_AWAY * Math.sin(SIGN_PITCH) + y * Math.cos(SIGN_PITCH)),
                eye.z() + away * (Math.cos(seen.yaw) * ahead + Math.sin(seen.yaw) * x), color);
        }
    }

    /** Containers and machines are not taken: they have to be carried away before the fight, or stand in the way. */
    private void drawMachines(Boxes boxes) {
        if (isPreparing()) {
            int alpha = (int) (150 + 80 * Math.sin(time * 0.15));
            seen.machines.forEach(at -> boxes.cube(at.x(), at.y(), at.z(), Turn.NONE, 1.03).outline(Boxes.WHITE, alpha));
        }
    }
}
