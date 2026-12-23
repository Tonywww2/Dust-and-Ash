package com.tonywww.dustandash.content.equipment.client;

import com.tonywww.dustandash.platform.client.WorldShape;

/** The halo behind the wearer: rings and spokes of light, or drawn in thin dark lines. */
record ForgedHaloShape(boolean light) implements WorldShape {
    private static final int LINE_SEGMENTS = 48;
    private static final int SPOKES = 12;
    private static final float HALF_DEPTH = 0.015F;

    @Override
    public Mode mode() {
        return light ? Mode.GLOWING_QUADS : Mode.LINES;
    }

    @Override
    public void draw(Vertices vertices) {
        if (light) {
            drawLight(vertices);
        } else {
            drawDark(vertices, -HALF_DEPTH);
            drawDark(vertices, HALF_DEPTH);
        }
    }

    private static void drawLight(Vertices vertices) {
        Point gold = (x, y, z) -> vertices.quad(x, y, z, 255, 230, 120, 210);
        Point white = (x, y, z) -> vertices.quad(x, y, z, 255, 255, 225, 235);
        ring(gold, 0.59F, 0.52F, 0F);
        ring(gold, 0.45F, 0.425F, 0.002F);
        for (int index = 0; index < SPOKES; index++) {
            spoke(gold, RingGeometry.angle(index, SPOKES), 0.31F, 0.52F, 0.014F, 0.001F);
        }
        ring(white, 0.31F, 0.275F, 0.004F);
    }

    /** A corner in one colour. */
    @FunctionalInterface
    private interface Point {
        void emit(float x, float y, float z);
    }

    private static void ring(Point point, float outerRadius, float innerRadius, float centerZ) {
        RingGeometry.ring(outerRadius, innerRadius, centerZ + HALF_DEPTH, centerZ - HALF_DEPTH,
            (angle, radius, z) -> point.emit((float) Math.cos(angle) * radius, (float) Math.sin(angle) * radius, z));
    }

    /** A bar from the inner to the outer radius. */
    private static void spoke(Point point, double angle, float innerRadius, float outerRadius, float halfWidth, float centerZ) {
        float directionX = (float) Math.cos(angle);
        float directionY = (float) Math.sin(angle);
        float sideX = -directionY * halfWidth;
        float sideY = directionX * halfWidth;
        float[] innerLeft = {directionX * innerRadius + sideX, directionY * innerRadius + sideY};
        float[] outerLeft = {directionX * outerRadius + sideX, directionY * outerRadius + sideY};
        float[] outerRight = {directionX * outerRadius - sideX, directionY * outerRadius - sideY};
        float[] innerRight = {directionX * innerRadius - sideX, directionY * innerRadius - sideY};
        float front = centerZ + HALF_DEPTH;
        float back = centerZ - HALF_DEPTH;

        face(point, front, innerRight, outerRight, outerLeft, innerLeft);
        face(point, back, innerLeft, outerLeft, outerRight, innerRight);
        side(point, front, back, innerLeft, outerLeft);
        side(point, front, back, outerRight, innerRight);
        side(point, front, back, outerLeft, outerRight);
        side(point, front, back, innerRight, innerLeft);
    }

    private static void face(Point point, float z, float[]... corners) {
        for (float[] corner : corners) {
            point.emit(corner[0], corner[1], z);
        }
    }

    private static void side(Point point, float front, float back, float[] first, float[] second) {
        point.emit(first[0], first[1], front);
        point.emit(second[0], second[1], front);
        point.emit(second[0], second[1], back);
        point.emit(first[0], first[1], back);
    }

    private static void drawDark(Vertices vertices, float z) {
        lineRing(vertices, 0.59F, z, 24, 20, 28);
        lineRing(vertices, 0.56F, z, 48, 38, 52);
        lineRing(vertices, 0.45F, z, 32, 26, 36);
        lineRing(vertices, 0.31F, z, 72, 54, 76);
        for (int index = 0; index < SPOKES; index++) {
            double angle = RingGeometry.angle(index, SPOKES);
            float directionX = (float) Math.cos(angle);
            float directionY = (float) Math.sin(angle);
            line(vertices, directionX * 0.31F, directionY * 0.31F, directionX * 0.56F, directionY * 0.56F, z, 42, 32, 46);
        }
    }

    private static void lineRing(Vertices vertices, float radius, float z, int red, int green, int blue) {
        for (int index = 0; index < LINE_SEGMENTS; index++) {
            double first = RingGeometry.angle(index, LINE_SEGMENTS);
            double second = RingGeometry.angle(index + 1, LINE_SEGMENTS);
            line(vertices, (float) Math.cos(first) * radius, (float) Math.sin(first) * radius,
                (float) Math.cos(second) * radius, (float) Math.sin(second) * radius, z, red, green, blue);
        }
    }

    private static void line(Vertices vertices, float startX, float startY, float endX, float endY, float z, int red, int green, int blue) {
        float directionX = endX - startX;
        float directionY = endY - startY;
        float length = (float) Math.sqrt(directionX * directionX + directionY * directionY);
        if (length > 0F) {
            directionX /= length;
            directionY /= length;
        }
        vertices.line(startX, startY, z, directionX, directionY, 0F, red, green, blue);
        vertices.line(endX, endY, z, directionX, directionY, 0F, red, green, blue);
    }
}
