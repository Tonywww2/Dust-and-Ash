package com.tonywww.dustandash.content.equipment.client;

import com.tonywww.dustandash.platform.client.WorldShape;

/** The staff of light: a beam with a bright core and, on top, four crossing rings. */
final class LightStaffShape implements WorldShape {
    private static final int BEAM_SIDES = 8;
    private static final float BEAM_TOP = 3.9F;
    private static final int RINGS = 4;
    private static final float RING_CENTER = 4.45F;
    private static final float RING_HALF_DEPTH = 0.02F;
    /** The octagon at the end of a beam as three quads, seen from below. */
    private static final int[][] CAP = {{0, 1, 2, 3}, {0, 3, 4, 7}, {4, 5, 6, 7}};

    @Override
    public Mode mode() {
        return Mode.GLOWING_QUADS;
    }

    @Override
    public void draw(Vertices vertices) {
        beam((x, y, z) -> vertices.quad(x, y, z, 255, 225, 112, 210), 0.11F);
        beam((x, y, z) -> vertices.quad(x, y, z, 255, 255, 235, 245), 0.045F);
        for (int index = 0; index < RINGS; index++) {
            double plane = index * Math.PI / RINGS;
            ring((x, y, z) -> vertices.quad(x, y, z, 255, 226, 120, 220), plane, 0.92F, 0.72F);
            ring((x, y, z) -> vertices.quad(x, y, z, 255, 255, 230, 240), plane, 0.70F, 0.65F);
        }
    }

    /** A corner in one colour. */
    @FunctionalInterface
    private interface Point {
        void emit(float x, float y, float z);
    }

    private static void beam(Point point, float radius) {
        for (int side = 0; side < BEAM_SIDES; side++) {
            beamCorner(point, radius, side, 0F);
            beamCorner(point, radius, side, BEAM_TOP);
            beamCorner(point, radius, side + 1, BEAM_TOP);
            beamCorner(point, radius, side + 1, 0F);
        }
        for (int[] quad : CAP) {
            for (int corner : quad) {
                beamCorner(point, radius, corner, 0F);
            }
        }
        for (int[] quad : CAP) {
            for (int index = quad.length - 1; index >= 0; index--) {
                beamCorner(point, radius, quad[index], BEAM_TOP);
            }
        }
    }

    private static void beamCorner(Point point, float radius, int corner, float y) {
        double angle = RingGeometry.angle(corner, BEAM_SIDES);
        point.emit((float) Math.cos(angle) * radius, y, (float) Math.sin(angle) * radius);
    }

    /** An upright ring in a plane turned by {@code plane} around the staff. */
    private static void ring(Point point, double plane, float outerRadius, float innerRadius) {
        float directionX = (float) Math.cos(plane);
        float directionZ = (float) Math.sin(plane);
        RingGeometry.ring(outerRadius, innerRadius, RING_HALF_DEPTH, -RING_HALF_DEPTH, (angle, radius, depth) -> {
            float horizontal = (float) Math.cos(angle) * radius;
            point.emit(directionX * horizontal - directionZ * depth, RING_CENTER + (float) Math.sin(angle) * radius,
                directionZ * horizontal + directionX * depth);
        });
    }
}
