package com.tonywww.dustandash.content.equipment.client;

import com.tonywww.dustandash.platform.client.WorldShape;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Black pieces at places in the world, of which only the sides are drawn that can be seen. */
final class OutsidePieces {
    /** By this part of the way to the eye a leaf is before the plant that it covers, but never by more than so many blocks. */
    private static final double BEFORE = 0.004;
    private static final double FARTHEST = 0.04;

    private final WorldShape.Vertices vertices;
    private final Vec3 at;
    private final Vec3 eye;

    /** @param at where the entity is that draws them */
    OutsidePieces(WorldShape.Vertices vertices, Vec3 at, Vec3 eye) {
        this.vertices = vertices;
        this.at = at;
        this.eye = eye;
    }

    private void corner(double x, double y, double z) {
        vertices.quad((float) (x - at.x()), (float) (y - at.y()), (float) (z - at.z()), 0, 0, 0, 255);
    }

    void plane(double west, double north, double east, double south, double y) {
        corner(west, y, north);
        corner(west, y, south);
        corner(east, y, south);
        corner(east, y, north);
    }

    /** One of {@link OutsideCover}. */
    void plane(double[] piece) {
        plane(piece[0], piece[1], piece[2], piece[3], piece[4]);
    }

    /** From one place to another, upright. */
    void wall(double fromX, double fromZ, double toX, double toZ, double bottom, double top) {
        corner(fromX, bottom, fromZ);
        corner(toX, bottom, toZ);
        corner(toX, top, toZ);
        corner(fromX, top, fromZ);
    }

    void box(double west, double bottom, double north, double east, double top, double south) {
        if (eye.y() > top || eye.y() < bottom) {
            plane(west, north, east, south, eye.y() > top ? top : bottom);
        }
        if (eye.x() < west || eye.x() > east) {
            double x = eye.x() < west ? west : east;
            wall(x, north, x, south, bottom, top);
        }
        if (eye.z() < north || eye.z() > south) {
            double z = eye.z() < north ? north : south;
            wall(west, z, east, z, bottom, top);
        }
    }

    /**
     * Pieces of a plant that stands at a place: x, y and z of the corners of each, and then the direction from which it is seen. They come nearer to
     * the eye, and so they cover just what is behind them, from wherever one looks.
     */
    void plant(List<float[]> plant, double x, double y, double z) {
        double nearer = Math.min(BEFORE, FARTHEST / eye.distanceTo(new Vec3(x, y, z)));
        for (float[] piece : plant) {
            if ((eye.x() - x - piece[0]) * piece[12] + (eye.y() - y - piece[1]) * piece[13] + (eye.z() - z - piece[2]) * piece[14] <= 0) {
                continue;
            }
            for (int corner = 0; corner < 12; corner += 3) {
                corner(Mth.lerp(nearer, x + piece[corner], eye.x()), Mth.lerp(nearer, y + piece[corner + 1], eye.y()),
                    Mth.lerp(nearer, z + piece[corner + 2], eye.z()));
            }
        }
    }
}
