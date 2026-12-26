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

    private static boolean isWhole(boolean[] squares, int wide, int west, int east, int row) {
        for (int column = west; column < east; column++) {
            if (!squares[row * wide + column]) {
                return false;
            }
        }
        return true;
    }
}
