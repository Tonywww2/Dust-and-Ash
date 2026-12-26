package com.tonywww.dustandash.content.boss.client;

import com.tonywww.dustandash.content.boss.RitePacket.Part;
import com.tonywww.dustandash.content.boss.RitePacket.Shown;
import com.tonywww.dustandash.content.boss.rules.BossForms.Turn;
import com.tonywww.dustandash.content.boss.rules.RiteState;
import com.tonywww.dustandash.content.boss.rules.RiteState.Stage;
import com.tonywww.dustandash.platform.client.BlockTextures;
import com.tonywww.dustandash.platform.client.WorldShape.Light;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;

import java.util.List;
import java.util.stream.IntStream;

/**
 * Draws the altar. The dust source breaks and falls into the crying obsidian; from then on they are one block that cannot decide which
 * of the two it is: its pieces change places all the time, and through the gaps one sees what is beyond the world. Where a sign is
 * carved it holds still.
 */
final class RiteAltar {
    /** So many pieces along each edge. */
    private static final int EDGE = 4;
    private static final double SIZE = 1.0 / EDGE;
    /** The pieces that can be seen, each by its place. */
    private static final List<int[]> PIECES = IntStream.range(0, EDGE * EDGE * EDGE).mapToObj(i -> new int[] {i % EDGE, i / EDGE % EDGE, i / EDGE / EDGE})
        .filter(at -> IntStream.of(at).anyMatch(i -> i == 0 || i == EDGE - 1)).toList();
    /** Everything between the two blocks. */
    private static final double CORE = 0.88;
    private static final int FALLS = 15;
    private static final int TEARS = 16;
    private static final int TEAR = 0x8A1CE8;
    private static final int GRAINS = 12;

    private RiteAltar() {
    }

    /** With {@code black} only what is seen through the gaps. {@code sunk} says how far it is in the ground, from 0 to 1. */
    static void draw(Boxes boxes, RiteState state, List<Shown> blocks, double time, double sunk, boolean black) {
        Shown[] parts = new Shown[RiteState.SOURCE_REACH + 1];
        blocks.stream().filter(block -> block.part() == Part.ALTAR).forEach(block -> parts[block.y()] = block);
        Shown source = parts[state.source()];
        if (parts[0] == null) {
            return;
        }
        double base = -0.996 * sunk;
        if (black) {
            boxes.cube(0, base + 0.5, 0, Turn.NONE, CORE).hole();
            return;
        }
        double since = time - RiteState.JOINS;
        BlockTextures.Area stone = BlockTextures.of(Block.stateById(parts[0].kind()));
        // In the end the dust is used up.
        BlockTextures.Area dust = source == null ? stone : BlockTextures.of(Block.stateById(source.kind()));
        for (int i = 0; i < PIECES.size(); i++) {
            drawPiece(boxes, state, i, time, since, base, stone, dust);
        }
        if (sunk == 0 && state.stage() != Stage.RETURNING) {
            drawRising(boxes, time, since, dust);
        }
        double flash = (since - RiteState.JOINED + RiteState.JOINS) / 12;
        if (flash > 0 && flash < 1) {
            boxes.cube(0, 0.5, 0, Turn.NONE, 1 + 1.6 * Boxes.eased(flash, 1)).beams(0.12 * (1 - flash), 0);
        }
    }

    private static void drawPiece(Boxes boxes, RiteState state, int number, double time, double since, double base, BlockTextures.Area stone, BlockTextures.Area dust) {
        int[] at = PIECES.get(number);
        // It holds still from the moment when the first of its sides is carved.
        double still = Double.MAX_VALUE;
        boolean[] seen = {at[2] == EDGE - 1, at[0] == EDGE - 1, at[2] == 0, at[0] == 0, at[1] == EDGE - 1};
        for (int side = 0; side < seen.length; side++) {
            if (seen[side]) {
                still = Math.min(still, stillFrom(state, side));
            }
        }
        double x = place(at[0]);
        double y = place(at[1]) + 0.5;
        double z = place(at[2]);
        double lands = 3 + 16 * BossEffects.scatter(number, 5) + 2.5 * at[1] + FALLS;
        if (since < lands) {
            // Here is still the obsidian, and there is a piece of the dust source on its way.
            boxes.cube(x, y, z, Turn.NONE, SIZE).textured(piece(stone, at), Light.AROUND);
            double way = Boxes.eased(since - lands + FALLS, FALLS);
            double aside = 0.55 * Math.sin(way * Math.PI);
            double angle = Math.atan2(x, z) + way * 2.5;
            double shake = 0.03 * Math.min(1, since / 6);
            boxes.cube(x + Math.sin(angle) * aside + shake * Math.sin(time * 2.9 + number), y + state.source() * (1 - way * way) + shake * Math.sin(time * 3.7 + number * 2),
                z + Math.cos(angle) * aside, Boxes.turned(way * 3, way * 2), SIZE * (1 - 0.3 * Math.sin(way * Math.PI))).textured(piece(dust, at), Light.AROUND);
            return;
        }
        double lasts = 46 + 70 * BossEffects.scatter(number, 2);
        double clock = Math.min(time, still) / lasts + BossEffects.scatter(number, 3);
        int turn = (int) Math.floor(clock);
        double age = (clock - turn) * lasts;
        // It goes in and comes out as something else.
        double size = time > still ? 1 : 0.35 + 0.65 * Boxes.eased(Math.min(age, lasts - age), 5);
        double calm = Boxes.eased(time - still, 12);
        size = Math.max(size, calm);
        double out = (BossEffects.scatter(number, turn + 11) * 0.17 - 0.04) * Boxes.eased(age - 4, 6) * (1 - Boxes.eased(age - lasts + 9, 5)) * (1 - calm);
        double tilt = out * 2.2 * (BossEffects.scatter(turn, number) - 0.5);
        boolean isDust = BossEffects.scatter(number * 7 + turn, 31) < 0.45;
        double far = Math.max(Math.abs(x), Math.max(Math.abs(y - 0.5), Math.abs(z)));
        boxes.cube(x + side(x, far) * out, base + y + side(y - 0.5, far) * out, z + side(z, far) * out, tilt == 0 ? Turn.NONE : Boxes.turned(tilt, tilt), SIZE * size)
            .textured(piece(isDust ? dust : stone, at), Light.AROUND);
    }

    /** From when on a side is still; the last one is the top, which waits until its whole name is written. */
    private static double stillFrom(RiteState state, int side) {
        if (side < RiteState.SIGNS) {
            return state.sign(side) == 0 ? Double.MAX_VALUE : state.signAt(side);
        }
        return state.signs() < RiteState.SIGNS ? Double.MAX_VALUE : IntStream.range(0, RiteState.SIGNS).map(state::signAt).max().orElseThrow();
    }

    private static double place(int step) {
        return (step + 0.5) * SIZE - 0.5;
    }

    /** Which way is outside: 0 if this is not the outermost direction. */
    private static double side(double place, double far) {
        return Math.abs(place) >= far - 1.0E-6 ? Math.signum(place) : 0;
    }

    /** A part of a texture. */
    private static BlockTextures.Area piece(BlockTextures.Area of, int[] at) {
        double u = (at[0] + at[2]) % EDGE;
        double v = EDGE - 1 - at[1];
        return new BlockTextures.Area((float) Mth.lerp(u / EDGE, of.left(), of.right()), (float) Mth.lerp(v / EDGE, of.top(), of.bottom()),
            (float) Mth.lerp((u + 1) / EDGE, of.left(), of.right()), (float) Mth.lerp((v + 1) / EDGE, of.top(), of.bottom()));
    }

    /** Its tears run upwards, and the dust does not stay where it is. */
    private static void drawRising(Boxes boxes, double time, double since, BlockTextures.Area dust) {
        for (int i = 0; i < TEARS + GRAINS; i++) {
            boolean isTear = i < TEARS;
            double lasts = 34 + 40 * BossEffects.scatter(i, 41);
            double clock = time / lasts + BossEffects.scatter(i, 42);
            int turn = (int) Math.floor(clock);
            double way = clock - turn;
            if (since < (isTear ? 0 : 20) + way * lasts) {
                continue;
            }
            double angle = BossEffects.scatter(i, turn + 43) * Math.PI * 2;
            double size = (isTear ? 0.055 : 0.1) * Math.min(1, 5 * way) * (1 - way * way);
            if (isTear) {
                // Along a side, then straight on.
                double wide = 0.55 / Math.max(Math.abs(Math.sin(angle)), Math.abs(Math.cos(angle)));
                boxes.box(Math.sin(angle) * wide, 0.15 + way * way * 2.4, Math.cos(angle) * wide, Turn.NONE, size, size * (1 + 4 * way), size).shining(TEAR);
            } else {
                double wide = 0.42 * (1 - 0.7 * way);
                boxes.cube(Math.sin(angle + way * 5) * wide, 1 + way * 1.5, Math.cos(angle + way * 5) * wide, Boxes.turned(way * 6 + i, way * 4), size).textured(piece(dust, new int[] {i % EDGE, 0, 0}), Light.AROUND);
            }
        }
    }
}
