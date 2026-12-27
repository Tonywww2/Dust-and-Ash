package com.tonywww.dustandash.content.reactor.rules;

import java.util.Arrays;

/**
 * What stands inside the shell of a reactor, as a grid without a world: x and z from 0 to {@link #width()}, y from 0 at the
 * bottom to {@link #height()}. The controller reads it from the world, the simulator from the player.
 * <p>
 * Every fuel cell looks once into each of the six directions, and what the neutrons meet there first decides everything
 * else, see {@link Sight}.
 */
public final class ReactorCore {
    /** The inside is 1, 3 or 5 blocks wide, at least as high as it is wide and at most 5 blocks high. */
    public static final int MAX_WIDTH = 5;
    public static final int MAX_HEIGHT = 5;

    /** One place inside. Its letter is what is saved. */
    public enum Cell {
        AIR('.'),
        FUEL('F'),
        COOLING('C'),
        /** Any other block. It swallows neutrons. */
        OTHER('X');

        private final char letter;

        Cell(char letter) {
            this.letter = letter;
        }

        private static Cell of(char letter) {
            for (Cell cell : values()) {
                if (cell.letter == letter) {
                    return cell;
                }
            }
            return AIR;
        }
    }

    /** What the neutrons of a fuel cell meet in one direction. */
    public enum Sight {
        /** The wall: they leave the core. */
        WALL,
        /** Another fuel cell behind exactly one cooling cell, which slowed them down: both cells become more active. */
        LINK,
        /** Another fuel cell with nothing in between: they are too fast to split anything and only heat. */
        FAST,
        /** Anything else: they are lost. */
        LOST
    }

    /** The six directions as steps along x, y and z: north, east, south, west, up, down. */
    private static final int[][] DIRECTIONS = {{0, 0, -1}, {1, 0, 0}, {0, 0, 1}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}};
    public static final int DIRECTION_COUNT = DIRECTIONS.length;

    private final int width;
    private final int height;
    private final Cell[] cells;

    public ReactorCore(int width, int height) {
        if (!isSize(width, height)) {
            throw new IllegalArgumentException("No reactor is " + width + " wide and " + height + " high inside");
        }
        this.width = width;
        this.height = height;
        this.cells = new Cell[width * width * height];
        Arrays.fill(cells, Cell.AIR);
    }

    public static boolean isSize(int width, int height) {
        return width % 2 == 1 && width >= 1 && width <= MAX_WIDTH && height >= width && height <= MAX_HEIGHT;
    }

    /** The core that {@link #letters()} describes; missing letters are air. */
    public static ReactorCore of(int width, int height, String letters) {
        ReactorCore core = new ReactorCore(width, height);
        for (int index = 0; index < Math.min(letters.length(), core.cells.length); index++) {
            core.cells[index] = Cell.of(letters.charAt(index));
        }
        return core;
    }

    /** Every place as one letter: layer by layer from the bottom, each row by row from the north. */
    public String letters() {
        StringBuilder letters = new StringBuilder(cells.length);
        for (Cell cell : cells) {
            letters.append(cell.letter);
        }
        return letters.toString();
    }

    /** The same core in another size. The middle stays in the middle and the bottom at the bottom. */
    public ReactorCore resized(int newWidth, int newHeight) {
        ReactorCore core = new ReactorCore(newWidth, newHeight);
        int shift = (newWidth - width) / 2;
        for (int y = 0; y < Math.min(height, newHeight); y++) {
            for (int z = 0; z < width; z++) {
                for (int x = 0; x < width; x++) {
                    if (core.contains(x + shift, y, z + shift)) {
                        core.set(x + shift, y, z + shift, at(x, y, z));
                    }
                }
            }
        }
        return core;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public Cell at(int x, int y, int z) {
        return cells[index(x, y, z)];
    }

    public void set(int x, int y, int z, Cell cell) {
        cells[index(x, y, z)] = cell;
    }

    public boolean contains(int x, int y, int z) {
        return x >= 0 && x < width && y >= 0 && y < height && z >= 0 && z < width;
    }

    private int index(int x, int y, int z) {
        if (!contains(x, y, z)) {
            throw new IndexOutOfBoundsException(x + ", " + y + ", " + z);
        }
        return (y * width + z) * width + x;
    }

    public int count(Cell cell) {
        return (int) Arrays.stream(cells).filter(other -> other == cell).count();
    }

    /** What the fuel cell at (x, y, z) sees in one of the {@value #DIRECTION_COUNT} directions: north, east, south, west, up, down. */
    public Sight look(int x, int y, int z, int direction) {
        int[] step = DIRECTIONS[direction];
        boolean slowed = false;
        for (int distance = 1; ; distance++) {
            int nextX = x + step[0] * distance;
            int nextY = y + step[1] * distance;
            int nextZ = z + step[2] * distance;
            if (!contains(nextX, nextY, nextZ)) {
                return slowed ? Sight.LOST : Sight.WALL;
            }
            switch (at(nextX, nextY, nextZ)) {
                case FUEL -> {
                    return slowed ? Sight.LINK : Sight.FAST;
                }
                case COOLING -> {
                    if (slowed) {
                        return Sight.LOST;
                    }
                    slowed = true;
                }
                case OTHER -> {
                    return Sight.LOST;
                }
                default -> {
                }
            }
        }
    }

    /** Whether the same cells stand in the same places. */
    @Override
    public boolean equals(Object other) {
        return other instanceof ReactorCore core && core.width == width && core.height == height && Arrays.equals(core.cells, cells);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(cells);
    }

    /** In how many directions the fuel cell at (x, y, z) sees {@code sight}. */
    public int count(int x, int y, int z, Sight sight) {
        int count = 0;
        for (int direction = 0; direction < DIRECTION_COUNT; direction++) {
            if (look(x, y, z, direction) == sight) {
                count++;
            }
        }
        return count;
    }

    /** How strongly the fuel cell at (x, y, z) reacts: once by itself and once more for every link. */
    public int activity(int x, int y, int z) {
        return 1 + count(x, y, z, Sight.LINK);
    }

    /** Only a cooling cell that touches a fuel cell carries heat away. */
    public boolean isCooling(int x, int y, int z) {
        if (at(x, y, z) != Cell.COOLING) {
            return false;
        }
        for (int[] step : DIRECTIONS) {
            if (contains(x + step[0], y + step[1], z + step[2]) && at(x + step[0], y + step[1], z + step[2]) == Cell.FUEL) {
                return true;
            }
        }
        return false;
    }
}
