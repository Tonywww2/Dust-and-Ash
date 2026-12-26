package com.tonywww.dustandash.content.boss.client;

import com.tonywww.dustandash.content.boss.RiteRules;
import com.tonywww.dustandash.platform.client.gui.Canvas;
import com.tonywww.dustandash.platform.client.gui.PlatformPicture;

/** The steps of the ritual, drawn in white lines above what the {@link ChapterPages} say about them. They repeat every ten beats. */
final class ChapterFigures {
    private static final String TEXTURE = "chapter_figure";
    private static final int WIDTH = 118;
    private static final int HEIGHT = 66;
    /** Pixels of the picture for each of the interface. */
    private static final int FINE = 2;
    private static final int LOOP = 10;

    private static final int WHITE = 0xFFFFFFFF;
    private static final int DIM = 0xFF8D93BD;
    private static final int DARK = 0xFF565A78;
    private static final int BLACK = 0xFF000000;
    private static final int BLOOD = 0xFFC2261D;
    /** Wood, metal, water, earth and fire. */
    private static final int[] GEMS = {0xFF78C85A, 0xFFC9CCD6, 0xFF5AA0E0, 0xFFB98A52, 0xFFE0693A};
    /** What somebody built: the middle of each block, to the side and up. */
    private static final int[][] WORK = {{-1, 0}, {1, 0}, {-1, 1}, {1, 1}, {-1, 2}, {0, 2}, {1, 2}, {0, 3}};

    private static ChapterFigures figures;

    private final PlatformPicture picture = new PlatformPicture(TEXTURE, WIDTH * FINE, HEIGHT * FINE);
    /** Where the middle of the ground is in the picture, and how many of its pixels a block is wide. */
    private double middleX;
    private double middleY;
    private double block;

    private record Point(double x, double y) {
    }

    private ChapterFigures() {
    }

    static void draw(Canvas canvas, int leaf, int x, int y, double beats) {
        if (figures == null) {
            figures = new ChapterFigures();
        }
        figures.picture.clear();
        double loop = Math.max(0, beats - 1) % LOOP;
        switch (leaf) {
            case 1 -> figures.altar(beats);
            case 2 -> figures.clearing(beats, loop);
            case 3 -> figures.shape(loop);
            case 4 -> figures.elements(beats, loop);
            case 5 -> figures.lightAndDarkness(loop);
            default -> figures.blood(beats);
        }
        figures.picture.upload();
        canvas.blit(TEXTURE, x, y, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
    }

    // ---- the steps ---------------------------------------------------------------------------------------------------

    private void altar(double beats) {
        view(118, 86, 8.5);
        ring(0, 0, 5.4, beats / 2, WHITE);
        obsidian();
        for (double side : new double[] {-1.5, 1.5}) {
            edge(side, 0, 0, side, 4, 0, WHITE);
        }
        edge(-1.5, 4, 0, 1.5, 4, 0, WHITE);
        cube(0, 4, 0, 0xFF2A2A30, WHITE);
        for (int grain = 0; grain < 14 && beats > 2; grain++) {
            double way = (Verse.chance(grain, 2) + beats * 0.22) % 1;
            Point at = at((Verse.chance(grain, 0) - 0.5) * 2.4, 4 - 4 * way, (Verse.chance(grain, 1) - 0.5) * 2.4);
            fill(at.x(), at.y(), 1, 1, 0xFFCFCFD6);
        }
    }

    /** Someone goes along the line, and what stands where they have been goes up. */
    private void clearing(double beats, double loop) {
        view(118, 78, 5);
        double way = 2 * Math.PI * Math.min(1, loop / 6);
        ring(0, 0, 12, 1, DARK);
        ring(0, 0, 12, loop / 6, WHITE);
        obsidian();
        for (int index = 0; index < 16; index++) {
            double angle = 2 * Math.PI * Verse.chance(index, 4);
            double far = 5 + 5 * Verse.chance(index, 7);
            double up = Math.max(0, Math.min(1, (way - angle) * 1.4));
            double height = up * (3 + 5 * Verse.chance(index, 8)) + (up > 0 ? 0.15 * Math.sin(beats + index) : 0);
            if (up > 0) {
                Point below = at(Math.sin(angle) * far, 0, Math.cos(angle) * far);
                fill(below.x() - 3, below.y() - 1, 7, 4, BLACK);
            }
            cube(Math.sin(angle) * far, height, Math.cos(angle) * far, 0xFF23232C, up > 0 ? WHITE : DIM);
        }
        person(Math.sin(way) * 12, Math.cos(way) * 12, 3, 8);
    }

    private void shape(double loop) {
        view(150, 78, 9);
        frame(-2.5, 0, -2.5, 5, WHITE, true);
        for (int index = 0; index < Math.min(WORK.length, loop * 1.4); index++) {
            cube(WORK[index][0], WORK[index][1], 0, 0xFF3A3A46, WHITE);
        }
        view(46, 104, 9);
        obsidian();
    }

    private void elements(double beats, double loop) {
        view(118, 78, 9.5);
        obsidian();
        RiteRules rules = ChapterClient.rules();
        int circles = rules == null || rules.gems().isEmpty() ? GEMS.length : rules.gems().size();
        for (int index = 0; index < circles; index++) {
            double angle = 2 * Math.PI * index / GEMS.length + 0.3;
            ring(Math.sin(angle) * 5, Math.cos(angle) * 5, 1, 1, WHITE);
            if (loop > index * 1.1 + 0.5) {
                gem(Math.sin(angle) * 5, 1.4 + 0.15 * Math.sin(beats * 2 + index), Math.cos(angle) * 5, 0.75, GEMS[index]);
            }
        }
    }

    private void lightAndDarkness(double loop) {
        view(118, 84, 11);
        double part = 1 - Math.max(0, Math.min(1, (loop - 2) / 2.5));
        double apart = part * part * (3 - 2 * part) * 4;
        obsidian();
        ring(-4, 0, 0.9, 1, DIM);
        ring(4, 0, 0.9, 1, DIM);
        if (apart > 0.05) {
            gem(-apart, 1.6, 0, 0.7, 0xFFF1E08A);
            gem(apart, 1.6, 0, 0.7, 0xFF0A0A10);
        } else {
            cube(0, 1.4, 0, BLACK, WHITE);
        }
    }

    private void blood(double beats) {
        view(118, 88, 8);
        ring(0, 0, 6, 1, WHITE);
        obsidian();
        person(4, -2, 5, 12);
        for (int drop = 0; drop < 9; drop++) {
            double way = (beats * 0.16 + drop / 9.0) % 1;
            Point at = at(4 - 4 * way, 1.2 + 2.2 * Math.sin(way * Math.PI), 2 * way - 2);
            fill(at.x(), at.y(), 2, 2, BLOOD);
        }
    }

    // ---- what they are made of ---------------------------------------------------------------------------------------

    private void view(double middleX, double middleY, double block) {
        this.middleX = middleX;
        this.middleY = middleY;
        this.block = block;
    }

    private Point at(double x, double y, double z) {
        return new Point(middleX + (x - z) * 0.87 * block, middleY + (x + z) * 0.5 * block - y * block);
    }

    private void obsidian() {
        cube(0, 0, 0, 0xFF0B0B12, WHITE);
    }

    private void fill(double x, double y, int width, int height, int color) {
        for (int row = 0; row < height; row++) {
            for (int column = 0; column < width; column++) {
                picture.set((int) Math.round(x) + column, (int) Math.round(y) + row, color);
            }
        }
    }

    private void line(Point from, Point to, int color) {
        double steps = Math.max(1, Math.ceil(Math.max(Math.abs(to.x() - from.x()), Math.abs(to.y() - from.y()))));
        for (int step = 0; step <= steps; step++) {
            fill(from.x() + (to.x() - from.x()) * step / steps, from.y() + (to.y() - from.y()) * step / steps, 1, 1, color);
        }
    }

    private void edge(double x1, double y1, double z1, double x2, double y2, double z2, int color) {
        line(at(x1, y1, z1), at(x2, y2, z2), color);
    }

    /** The edges of a cube from its lowest corner on, those behind it only if it is hollow. */
    private void frame(double x, double y, double z, double side, int color, boolean hollow) {
        for (int first = 0; first < 8; first++) {
            for (int axis = 1; axis < 8; axis <<= 1) {
                int second = first | axis;
                // The corner that nobody sees is the first one.
                if (second != first && (hollow || first != 0)) {
                    edge(x + (first & 1) * side, y + (first >> 1 & 1) * side, z + (first >> 2) * side,
                        x + (second & 1) * side, y + (second >> 1 & 1) * side, z + (second >> 2) * side, color);
                }
            }
        }
    }

    /** A block whose middle is above (x, z). */
    private void cube(double x, double y, double z, int face, int color) {
        convex(face, at(x - 0.5, y + 1, z - 0.5), at(x + 0.5, y + 1, z - 0.5), at(x + 0.5, y, z - 0.5), at(x + 0.5, y, z + 0.5), at(x - 0.5, y, z + 0.5),
            at(x - 0.5, y + 1, z + 0.5));
        frame(x - 0.5, y, z - 0.5, 1, color, false);
    }

    private void gem(double x, double y, double z, double size, int color) {
        Point at = at(x, y, z);
        double wide = size * block * 1.1;
        double high = size * block * 1.5;
        Point[] corners = {new Point(at.x(), at.y() - high), new Point(at.x() + wide, at.y()), new Point(at.x(), at.y() + high), new Point(at.x() - wide, at.y())};
        convex(color, corners);
        for (int corner = 0; corner < corners.length; corner++) {
            line(corners[corner], corners[(corner + 1) % corners.length], WHITE);
        }
    }

    /** A broken line on the ground around (x, z). */
    private void ring(double x, double z, double radius, double part, int color) {
        int steps = (int) Math.ceil(radius * 18);
        for (int step = 0; step < steps * Math.min(1, part); step++) {
            if (step % 3 != 2) {
                double from = 2 * Math.PI * step / steps;
                double to = 2 * Math.PI * (step + 1) / steps;
                edge(x + Math.sin(from) * radius, 0, z + Math.cos(from) * radius, x + Math.sin(to) * radius, 0, z + Math.cos(to) * radius, color);
            }
        }
    }

    private void person(double x, double z, int width, int height) {
        Point foot = at(x, 0, z);
        fill(foot.x() - width / 2, foot.y() - height, width, height, WHITE);
        fill(foot.x() - width / 2, foot.y() - height - width - 1, width, width, WHITE);
    }

    private void convex(int color, Point... corners) {
        double top = Double.MAX_VALUE;
        double bottom = -Double.MAX_VALUE;
        for (Point corner : corners) {
            top = Math.min(top, corner.y());
            bottom = Math.max(bottom, corner.y());
        }
        for (int row = (int) Math.ceil(top); row <= bottom; row++) {
            double left = Double.MAX_VALUE;
            double right = -Double.MAX_VALUE;
            for (int index = 0; index < corners.length; index++) {
                Point from = corners[index];
                Point to = corners[(index + 1) % corners.length];
                if (from.y() != to.y() && (row - from.y()) * (row - to.y()) <= 0) {
                    double at = from.x() + (to.x() - from.x()) * (row - from.y()) / (to.y() - from.y());
                    left = Math.min(left, at);
                    right = Math.max(right, at);
                }
            }
            for (int column = (int) Math.ceil(left); column <= right; column++) {
                picture.set(column, row, color);
            }
        }
    }
}
