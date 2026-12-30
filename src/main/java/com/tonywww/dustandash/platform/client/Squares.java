package com.tonywww.dustandash.platform.client;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;

/** What is made of squares, such as a picture or the ground. */
public final class Squares {
    /** All ends are where the next square would begin. */
    public record Rectangle(int west, int north, int east, int south) {
    }

    private Squares() {
    }

    /**
     * Joins squares that lie side by side into rectangles: in one colour they look the same, however few pieces there are.
     *
     * @param squares for each square of a grid of {@code wide} x {@code wide} whether it is there, row after row
     */
    public static List<Rectangle> joined(boolean[] squares, int wide) {
        boolean[] left = squares.clone();
        List<Rectangle> joined = new ArrayList<>();
        for (int i = 0; i < left.length; i++) {
            if (!left[i]) {
                continue;
            }
            int west = i % wide;
            int north = i / wide;
            int east = west + 1;
            while (east < wide && left[north * wide + east]) {
                east++;
            }
            int south = north + 1;
            while (south < wide && isWhole(left, wide, west, east, south)) {
                south++;
            }
            for (int row = north; row < south; row++) {
                Arrays.fill(left, row * wide + west, row * wide + east, false);
            }
            joined.add(new Rectangle(west, north, east, south));
        }
        return joined;
    }

    /** The squares that are not there, but closed in by others on all sides. */
    public static boolean[] enclosed(boolean[] squares, int wide) {
        boolean[] reached = squares.clone();
        Deque<Integer> next = new ArrayDeque<>();
        for (int i = 0; i < wide; i++) {
            next.addAll(List.of(i, i * wide, i * wide + wide - 1, squares.length - 1 - i));
        }
        while (!next.isEmpty()) {
            int at = next.pop();
            if (!reached[at]) {
                reached[at] = true;
                int column = at % wide;
                if (column > 0) next.push(at - 1);
                if (column < wide - 1) next.push(at + 1);
                if (at >= wide) next.push(at - wide);
                if (at + wide < reached.length) next.push(at + wide);
            }
        }
        for (int i = 0; i < reached.length; i++) {
            reached[i] = !reached[i];
        }
        return reached;
    }

    /**
     * Everything that is not more than {@code by} squares away from a square that is there, made of squares that are {@code size} times as
     * large. The first of them begins {@code by} squares before the first one here.
     */
    public static boolean[] enlarged(boolean[] squares, int wide, int by, int size) {
        int across = (wide + 2 * by) / size;
        boolean[] enlarged = new boolean[across * across];
        for (int i = 0; i < squares.length; i++) {
            if (squares[i]) {
                for (int row = i / wide / size; row <= (i / wide + 2 * by) / size; row++) {
                    Arrays.fill(enlarged, row * across + i % wide / size, row * across + (i % wide + 2 * by) / size + 1, true);
                }
            }
        }
        return enlarged;
    }

    /** The squares that are there, but have none beside them in one direction. */
    public static boolean[] edge(boolean[] squares, int wide, int right, int down) {
        boolean[] edge = squares.clone();
        for (int i = 0; i < edge.length; i++) {
            int column = i % wide + right;
            int row = i / wide + down;
            edge[i] &= column < 0 || column >= wide || row < 0 || row >= wide || !squares[row * wide + column];
        }
        return edge;
    }

    private static boolean isWhole(boolean[] squares, int wide, int west, int east, int row) {
        for (int column = west; column < east; column++) {
            if (!squares[row * wide + column]) {
                return false;
            }
        }
        return true;
    }
}
