package com.tonywww.dustandash;

import com.tonywww.dustandash.content.equipment.client.OutsideCover;
import org.junit.jupiter.api.Test;

import java.util.Random;
import java.util.stream.DoubleStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Covered ground is not to be seen from anywhere, however uneven it is. */
class OutsideCoverTest {
    private static final int WIDE = OutsideCover.WIDE;
    private static final double[] TOPS = {0, 0.5, 0.9375, 1, 1.5};
    private static final double LOWEST = -3;

    private final Random random = new Random(7);

    @Test
    void nothingOfTheGroundIsSeen() {
        for (int ground = 0; ground < 20; ground++) {
            double[] tops = random.ints(WIDE * WIDE, 0, TOPS.length).mapToDouble(i -> TOPS[i]).toArray();
            double[][] cover = cover(tops);
            for (int look = 0; look < 1500; look++) {
                look(tops, cover);
            }
        }
    }

    private static double[][] cover(double[] tops) {
        OutsideCover cover = new OutsideCover(0, 0);
        for (int i = 0; i < tops.length; i++) {
            int x = i % WIDE;
            int z = i / WIDE;
            cover.add(x, z, tops[i], (x + z) % 5 == 0);
            for (int side = 0; side < 4; side++) {
                int besideX = x + OutsideCover.SIDES[side][0];
                int besideZ = z + OutsideCover.SIDES[side][1];
                if (Math.min(besideX, besideZ) >= 0 && Math.max(besideX, besideZ) < WIDE && tops[besideZ * WIDE + besideX] < tops[i]) {
                    cover.addStep(x, z, tops[i], side, tops[besideZ * WIDE + besideX]);
                }
            }
        }
        return Stream.of(cover.flat(false), cover.flat(true), cover.upright()).flatMap(Stream::of).toArray(double[][]::new);
    }

    /** From somewhere above the ground to somewhere close to the edge of a block. */
    private void look(double[] tops, double[][] cover) {
        double[] eye = {between(3, 13), between(1.8, 4), between(3, 13)};
        double[] to = {random.nextInt(3, 13) + between(-0.05, 0.05), between(0, 1.6), between(3, 13)};
        if (random.nextBoolean()) {
            to = new double[] {to[2], to[1], to[0]};
        }
        double[] way = {to[0] - eye[0], to[1] - eye[1], to[2] - eye[2]};
        double ground = Double.POSITIVE_INFINITY;
        for (int i = 0; i < tops.length; i++) {
            ground = Math.min(ground, hit(eye, way, i % WIDE, LOWEST, i / WIDE, i % WIDE + 1, tops[i], i / WIDE + 1));
        }
        double x = eye[0] + way[0] * ground;
        double z = eye[2] + way[2] * ground;
        if (Math.min(x, z) < 1 || Math.max(x, z) > WIDE - 1) {
            return;
        }
        double nearest = ground;
        for (double[] piece : cover) {
            nearest = Math.min(nearest, hit(eye, way, piece[0], piece[4], piece[1], piece[2], piece[piece.length - 1], piece[3]));
        }
        assertTrue(nearest < ground, "The ground is seen at " + x + " " + (eye[1] + way[1] * ground) + " " + z + " from " + DoubleStream.of(eye).boxed().toList());
    }

    private double between(double from, double to) {
        return from + random.nextDouble() * (to - from);
    }

    /** After which part of the way it comes to a box, which may be flat. */
    private static double hit(double[] eye, double[] way, double... box) {
        double in = 0;
        double out = Double.POSITIVE_INFINITY;
        for (int axis = 0; axis < 3; axis++) {
            double one = (box[axis] - eye[axis]) / way[axis];
            double other = (box[axis + 3] - eye[axis]) / way[axis];
            in = Math.max(in, Math.min(one, other));
            out = Math.min(out, Math.max(one, other));
        }
        return in <= out ? in : Double.POSITIVE_INFINITY;
    }
}
