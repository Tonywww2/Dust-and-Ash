package com.tonywww.dustandash.content.equipment.client;

/** The surface of a ring with a rectangular cross-section, as quads: front, back, outside and inside. */
final class RingGeometry {
    private static final int SEGMENTS = 48;

    private RingGeometry() {
    }

    /** Emits the corner at an angle around the ring, a distance from its axis and a depth along the axis. */
    @FunctionalInterface
    interface Corner {
        void emit(double angle, float radius, float depth);
    }

    static void ring(float outerRadius, float innerRadius, float front, float back, Corner corner) {
        for (int index = 0; index < SEGMENTS; index++) {
            double first = angle(index, SEGMENTS);
            double second = angle(index + 1, SEGMENTS);
            strip(first, second, outerRadius, front, innerRadius, front, corner);
            strip(first, second, innerRadius, back, outerRadius, back, corner);
            strip(first, second, outerRadius, back, outerRadius, front, corner);
            strip(first, second, innerRadius, front, innerRadius, back, corner);
        }
    }

    private static void strip(double first, double second, float startRadius, float startDepth, float endRadius, float endDepth, Corner corner) {
        corner.emit(first, startRadius, startDepth);
        corner.emit(second, startRadius, startDepth);
        corner.emit(second, endRadius, endDepth);
        corner.emit(first, endRadius, endDepth);
    }

    /** The angle of one of {@code count} points spread evenly around a circle. */
    static double angle(int index, int count) {
        return Math.PI * 2D * index / count;
    }
}
