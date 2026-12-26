package com.tonywww.dustandash.content.boss.client;

import com.tonywww.dustandash.content.boss.client.BossClient.Frame;
import com.tonywww.dustandash.content.boss.client.BossEffects.Hop;
import com.tonywww.dustandash.content.boss.client.BossEffects.Outline;
import com.tonywww.dustandash.content.boss.client.BossEffects.Piece;
import com.tonywww.dustandash.content.boss.client.BossEffects.Shadow;
import com.tonywww.dustandash.content.boss.rules.BossForms;
import com.tonywww.dustandash.content.boss.rules.BossForms.Block;
import com.tonywww.dustandash.content.boss.rules.BossForms.Turn;
import com.tonywww.dustandash.platform.client.WorldShape;
import net.minecraft.world.phys.Vec3;

/**
 * Draws {@link BossEffects} between two ticks: with {@link Mode#FLAT} the white outlines, with {@link Mode#HOLES} the shadows, with
 * {@link Mode#BLOCKS} all the rest.
 */
record BossEffectsShape(Frame frame, BossEffects effects, float partialTick, Mode mode) implements WorldShape {
    /** Below everything else that lies on the ground. */
    private static final double CRACK_HEIGHT = 0.008;
    private static final int CRACK_SHADE = 0x424242;

    @Override
    public void draw(Vertices vertices) {
        Boxes boxes = frame.boxes(vertices);
        double later = partialTick * BossEffects.TICK;
        if (mode == Mode.FLAT) {
            for (Outline outline : effects.outlines()) {
                for (Vec3 cube : outline.cubes) {
                    boxes.cube(cube.x(), cube.y(), cube.z(), outline.turn, 0.98 * outline.size).outline(Boxes.WHITE, 255);
                }
            }
            return;
        }
        if (mode == Mode.HOLES) {
            for (Shadow shadow : effects.shadows()) {
                Block block = shadow.block;
                double size = 0.92 * BossForms.clamp((shadow.left - later) * 4, 0, 1);
                boxes.box(block.x(), block.y(), block.z(), block.turn(), block.sizeX() * size, block.sizeY() * size, block.sizeZ() * size).hole();
            }
            return;
        }
        effects.cracks().forEach((place, squares) -> drawCracks(boxes, place.x() - 0.5, place.z() - 0.5, squares));
        for (Hop hop : effects.hops()) {
            double part = (hop.age + later) / BossEffects.HOP_LASTS;
            double height = 4 * part * (1 - part) * hop.height;
            if (part > 0 && height > 0.01) {
                boxes.box(hop.x, height - 0.5, hop.z, Turn.NONE, 0.97, 1, 0.97).textured(hop.texture, Light.AROUND);
            }
        }
        for (Piece piece : effects.pieces()) {
            Vec3 at = piece.before.lerp(piece.at, partialTick);
            double left = Math.max(0, piece.left - later);
            boxes.cube(at.x(), at.y(), at.z(), Boxes.turned(piece.angle * 2 + left * 4, piece.angle + left * 5), piece.size * Math.min(1, left * 4))
                .textured(piece.texture, Light.AROUND);
        }
    }

    /** Squares next to each other in a row are drawn as one. */
    private static void drawCracks(Boxes boxes, double x, double z, long squares) {
        int side = BossEffects.CRACK_GRAIN;
        for (int row = 0; row < side; row++) {
            for (int first = 0, end; first < side; first = end + 1) {
                end = first;
                while (end < side && (squares >> row * side + end & 1) == 1) {
                    end++;
                }
                if (end > first) {
                    double west = x + (double) first / side;
                    double east = x + (double) end / side;
                    double north = z + (double) row / side;
                    double south = north + 1.0 / side;
                    boxes.plate(west, CRACK_HEIGHT, south, CRACK_SHADE);
                    boxes.plate(east, CRACK_HEIGHT, south, CRACK_SHADE);
                    boxes.plate(east, CRACK_HEIGHT, north, CRACK_SHADE);
                    boxes.plate(west, CRACK_HEIGHT, north, CRACK_SHADE);
                }
            }
        }
    }
}
