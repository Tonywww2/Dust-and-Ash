package com.tonywww.dustandash.content.boss.client;

/** The four parts of its name: the line, the plane, the body, and the one of which nobody can say what it is. They are no letters. */
final class Signs {
    static final int COUNT = 4;
    /** Of how many pixels each side of a sign consists. */
    static final int SIDE = 11;
    private static final String[][] SHAPES = {
        {"##.........", "..###......", ".....###...", "........##.", "......##...", "...###.....", ".##........", "#......##..", ".#...##..#.",
            "..###.....#", "..........#"},
        {"...........", "...########", "...#######.", "..########.", "..###..###.", ".####..###.", ".########..", ".#######...", "########...",
            "#######....", "..........."},
        {".....#.....", "...##.##...", ".##.....##.", "#.##...##.#", "#...#.#...#", "#....#....#", "#....#....#", "#....#....#", ".##..#..##.",
            "...##.##...", ".....#....."},
        {".....#.....", "....###....", "...#.#.#...", "..#..#..#..", ".#..###..#.", "####...####", ".#..###..#.", "..#..#..#..", "...#.#.#...",
            "....###....", ".....#....."}};

    private Signs() {
    }

    /** Takes pixels that are next to each other. */
    interface Pixels {
        /** From one column up to another, which does not belong to it. Rows count from the top. */
        void row(int from, int to, int row);
    }

    static void draw(int sign, Pixels pixels) {
        for (int row = 0; row < SIDE; row++) {
            String line = SHAPES[sign][row];
            for (int from = line.indexOf('#'), to; from >= 0; from = line.indexOf('#', to)) {
                to = line.indexOf('.', from);
                to = to < 0 ? SIDE : to;
                pixels.row(from, to, row);
            }
        }
    }
}
