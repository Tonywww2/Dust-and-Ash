package com.tonywww.dustandash.content.equipment.client;

import com.tonywww.dustandash.content.equipment.weapon.LightningArcEntity;
import com.tonywww.dustandash.platform.client.WorldShape;
import net.minecraft.world.phys.Vec3;

import java.util.Random;

/**
 * A flash of lightning from (0, 0, 0) to {@code reach}: a jagged beam with a bright core, a weak shine around it and short
 * twigs. Every tick it takes another way; towards the end it gets thin and dark.
 */
record LightningArcShape(Vec3 reach, boolean powerful, long seed, float strength) implements WorldShape {
    private static final int SIDES = 4;
    private static final double PIECE = 0.7D;
    private static final int MAXIMUM_PIECES = 32;
    /** The beam from the inside out, as one hides what is drawn behind it later: how wide in percent, and the colour. */
    private static final int[][] LAYERS = {{22, 235, 250, 255, 235}, {55, 90, 190, 255, 120}, {100, 40, 110, 255, 60}};

    static LightningArcShape of(LightningArcEntity arc, float partialTick) {
        float age = Math.min((arc.tickCount + partialTick) / arc.life(), 1F);
        return new LightningArcShape(arc.reach(), arc.isPowerful(), arc.getId() * 31L + arc.tickCount, 1F - age * age);
    }

    @Override
    public Mode mode() {
        return Mode.GLOWING_QUADS;
    }

    @Override
    public void draw(Vertices vertices) {
        Random random = new Random(seed);
        double length = reach.length();
        if (length == 0) {
            return; // the client does not know yet where it ends
        }
        int pieces = Math.max(3, Math.min(MAXIMUM_PIECES, (int) Math.ceil(length / PIECE)));
        Vec3 direction = reach.scale(1 / length);
        Vec3 side = direction.cross(Math.abs(direction.y()) < 0.9D ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0)).normalize();
        Vec3 up = side.cross(direction);
        double sway = Math.min(length * 0.09D, powerful ? 0.42D : 0.28D);
        double width = (powerful ? 0.11D : 0.06D) * (0.35D + 0.65D * strength);

        Vec3[] points = new Vec3[pieces + 1];
        points[0] = Vec3.ZERO;
        for (int index = 1; index < pieces; index++) {
            double steady = Math.min(1, 4D * Math.min(index, pieces - index) / pieces);
            points[index] = reach.scale((index + (random.nextDouble() - 0.5D) * 0.5D) / pieces)
                .add(side.scale((random.nextDouble() * 2 - 1) * sway * steady)).add(up.scale((random.nextDouble() * 2 - 1) * sway * steady));
        }
        points[pieces] = reach;
        for (int index = 0; index < pieces; index++) {
            piece(vertices, points[index], points[index + 1], side, up, width, width);
            if (index > 0 && random.nextInt(powerful ? 3 : 5) == 0) {
                Vec3 twig = direction.scale(0.35D + random.nextDouble() * 0.45D)
                    .add(side.scale((random.nextDouble() * 2 - 1) * sway * 2.2D)).add(up.scale((random.nextDouble() * 2 - 1) * sway * 2.2D));
                piece(vertices, points[index], points[index].add(twig), side, up, width * 0.6D, 0);
            }
        }
    }

    /** A four-sided beam that gets from one width to the other; {@code side}, {@code up} and the way it runs are at right angles. */
    private void piece(Vertices vertices, Vec3 from, Vec3 to, Vec3 side, Vec3 up, double fromWidth, double toWidth) {
        for (int[] layer : LAYERS) {
            int alpha = (int) (layer[4] * strength);
            for (int corner = 0; corner < SIDES; corner++) {
                Vec3 first = corner(side, up, corner, layer[0] / 100D);
                Vec3 second = corner(side, up, corner + 1, layer[0] / 100D);
                vertex(vertices, from.add(first.scale(fromWidth)), layer, alpha);
                vertex(vertices, to.add(first.scale(toWidth)), layer, alpha);
                vertex(vertices, to.add(second.scale(toWidth)), layer, alpha);
                vertex(vertices, from.add(second.scale(fromWidth)), layer, alpha);
            }
        }
    }

    /** The corners run around the beam in the direction in which its outside, not its inside, can be seen. */
    private static Vec3 corner(Vec3 side, Vec3 up, int corner, double radius) {
        double angle = RingGeometry.angle(corner, SIDES);
        return side.scale(Math.cos(angle) * radius).add(up.scale(Math.sin(angle) * radius));
    }

    private static void vertex(Vertices vertices, Vec3 at, int[] layer, int alpha) {
        vertices.quad((float) at.x(), (float) at.y(), (float) at.z(), layer[1], layer[2], layer[3], alpha);
    }
}
