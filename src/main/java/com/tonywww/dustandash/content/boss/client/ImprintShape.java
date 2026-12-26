package com.tonywww.dustandash.content.boss.client;

import com.tonywww.dustandash.content.boss.BossEntities;
import com.tonywww.dustandash.content.boss.Imprint.Piece;
import com.tonywww.dustandash.content.boss.ImprintEntity;
import com.tonywww.dustandash.content.boss.ImprintPacket;
import com.tonywww.dustandash.platform.client.BlockTextures;
import com.tonywww.dustandash.platform.client.PlatformClient;
import com.tonywww.dustandash.platform.client.PlatformView;
import com.tonywww.dustandash.platform.client.WorldShape;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** An imprint that stands somewhere: the small blocks over a hole in the ground. One after the other loses its place for a moment. */
public record ImprintShape(List<Piece> pieces, double yaw, double time, Vec3 eye, Mode mode) implements WorldShape {
    /** All of it together is so large. */
    private static final double LARGE = 0.72;
    private static final double LOWEST = 0.1;
    /** So many ticks go by until each block had its turn. */
    private static final double ROUND = 400;
    private static final double AWAY = 26;
    private static final int PIXELS = 6;

    public static void bootstrap() {
        ImprintPacket.MESSAGE.handleOnClient(message -> {
            Level level = Minecraft.getInstance().level;
            if (level != null && level.getEntity(message.imprint()) instanceof ImprintEntity imprint) {
                imprint.follow(message);
            }
        });
        PlatformClient.shapes(BossEntities.IMPRINT, ImprintShape::of);
    }

    private static List<WorldShape> of(ImprintEntity imprint, float partialTick) {
        ImprintShape shape = new ImprintShape(imprint.pieces(), Math.toRadians(-imprint.getYRot()), imprint.tickCount + partialTick,
            PlatformView.eye().subtract(imprint.position()), Mode.MODELS);
        return List.of(shape, new ImprintShape(shape.pieces, shape.yaw, shape.time, shape.eye, Mode.HOLES));
    }

    @Override
    public void draw(Vertices vertices) {
        Boxes boxes = new Boxes(vertices, Vec3.ZERO, eye);
        if (mode == Mode.HOLES) {
            drawHole(boxes);
        } else if (!pieces.isEmpty()) {
            drawPieces(boxes);
        }
    }

    private void drawPieces(Boxes boxes) {
        int[] least = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE};
        int[] most = {Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
        for (Piece piece : pieces) {
            int[] at = {piece.x(), piece.y(), piece.z()};
            for (int i = 0; i < 3; i++) {
                least[i] = Math.min(least[i], at[i]);
                most[i] = Math.max(most[i], at[i]);
            }
        }
        double size = LARGE / (1 + Math.max(most[0] - least[0], Math.max(most[1] - least[1], most[2] - least[2])));
        size = Math.min(size, LARGE / 3);
        double hangs = LOWEST + 0.02 * Math.sin(time * 0.05);
        for (int i = 0; i < pieces.size(); i++) {
            Piece piece = pieces.get(i);
            double x = (piece.x() - (least[0] + most[0]) / 2D) * size;
            double y = (piece.y() - least[1] + 0.5) * size + hangs;
            double z = (piece.z() - (least[2] + most[2]) / 2D) * size;
            double clock = time / ROUND + BossEffects.scatter(i, 5);
            int turn = (int) Math.floor(clock);
            double part = (clock - turn) * ROUND / AWAY;
            double out = part < 1 ? Math.sin(part * Math.PI) : 0;
            x += out * 0.16 * (BossEffects.scatter(i, turn) - 0.5);
            y += out * 0.12 * BossEffects.scatter(turn, i);
            z += out * 0.16 * (BossEffects.scatter(i + 7, turn) - 0.5);
            boxes.cube(x * Math.cos(yaw) + z * Math.sin(yaw), y, z * Math.cos(yaw) - x * Math.sin(yaw), Boxes.turned(yaw + out * 1.5, out * 0.9), size * (1 - 0.35 * out))
                .model(BlockTextures.model(piece.block()), Boxes.WHITE, Light.AROUND);
        }
    }

    /** Its edge never keeps still. */
    private void drawHole(Boxes boxes) {
        double pixel = 1D / 16;
        for (int x = -PIXELS; x < PIXELS; x++) {
            for (int z = -PIXELS; z < PIXELS; z++) {
                double chance = BossEffects.scatter(x, z);
                if (Math.hypot(x + 0.5, z + 0.5) + 2.2 * chance * (0.6 + 0.4 * Math.sin(time * 0.06 + chance * 50)) < PIXELS) {
                    boxes.corner(x * pixel, 0.012, (z + 1) * pixel, 0, 255);
                    boxes.corner((x + 1) * pixel, 0.012, (z + 1) * pixel, 0, 255);
                    boxes.corner((x + 1) * pixel, 0.012, z * pixel, 0, 255);
                    boxes.corner(x * pixel, 0.012, z * pixel, 0, 255);
                }
            }
        }
    }
}
