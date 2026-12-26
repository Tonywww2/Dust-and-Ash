package com.tonywww.dustandash.content.equipment.client;

import com.tonywww.dustandash.platform.client.WorldShape;

/** The Rift to the Outside beside the shoulder of its wearer: a tear in the air, of pixels that come and go. */
record OutsideRiftShape() implements WorldShape {
    private static final float PIXEL = 1F / 16;
    /** How many pixels wide it is in each row, from the top. */
    private static final int[] ROWS = {1, 1, 2, 3, 3, 4, 4, 3, 4, 3, 2, 2, 1, 1};
    /** Over the shoulder, not over the spine. */
    private static final int ASIDE = 7;
    private static final int[] FIRST = {1, 1, 0, 0, -1, -1, -2, -2, -2, -2, -2, -1, -1, -2};

    @Override
    public Mode mode() {
        return Mode.HOLES;
    }

    @Override
    public void draw(Vertices vertices) {
        double time = System.currentTimeMillis() % 1_000_000 / 50D;
        for (int row = 0; row < ROWS.length; row++) {
            float shift = (float) Math.round(0.7 * Math.sin(time * 0.06 + row * 0.9));
            float more = Math.sin(time * 0.043 + row * 2.4) > 0.55 ? 1 : 0;
            float top = row * PIXEL;
            float left = (ASIDE + FIRST[row] + shift - more) * PIXEL;
            float right = (ASIDE + FIRST[row] + ROWS[row] + shift) * PIXEL;
            face(vertices, left, right, top, top + PIXEL);
        }
    }

    private static void face(Vertices vertices, float left, float right, float top, float bottom) {
        vertices.quad(left, top, 0, 0, 0, 0, 255);
        vertices.quad(left, bottom, 0, 0, 0, 0, 255);
        vertices.quad(right, bottom, 0, 0, 0, 0, 255);
        vertices.quad(right, top, 0, 0, 0, 0, 255);
    }
}
