package com.tonywww.dustandash.content.equipment.client;

import com.tonywww.dustandash.platform.client.Squares;
import com.tonywww.dustandash.platform.client.Squares.Rectangle;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/** What lies over covered blocks: flat pieces above them, and upright ones down to lower blocks beside them. Nothing is to be seen between the two. */
public final class OutsideCover {
    public static final int WIDE = 16;
    /** Which block is beside another, along x and z. */
    public static final int[][] SIDES = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
    /** So far it is from the blocks: closer to them it would flicker. */
    private static final double ABOVE = 0.02;

    private final int west;
    private final int north;
    private final Map<Double, boolean[][]> layers = new HashMap<>();
    /** The places of all steps with the same side, line, upper and lower end. */
    private final Map<List<Double>, TreeSet<Integer>> steps = new HashMap<>();

    /** For a square that is {@link #WIDE} blocks wide. */
    public OutsideCover(int west, int north) {
        this.west = west;
        this.north = north;
    }

    /** @param edge whether it is at the edge of what is covered */
    public void add(int x, int z, double top, boolean edge) {
        layers.computeIfAbsent(top, key -> new boolean[2][WIDE * WIDE])[edge ? 1 : 0][(z - north) * WIDE + x - west] = true;
    }

    /** @param lower the top of the block beside it on one of the {@link #SIDES} */
    public void addStep(int x, int z, double top, int side, double lower) {
        double line = side < 2 ? x + 0.5 + SIDES[side][0] * (0.5 + ABOVE) : z + 0.5 + SIDES[side][1] * (0.5 + ABOVE);
        steps.computeIfAbsent(List.of((double) side, line, top, lower), key -> new TreeSet<>()).add(side < 2 ? z : x);
    }

    /** A flat piece as x, z, x, z and y. It reaches as far beyond the blocks as the upright ones are away from them, or the ground would be seen in between. */
    public static double[] flat(double west, double north, double east, double south, double top) {
        return new double[] {west - ABOVE, north - ABOVE, east + ABOVE, south + ABOVE, top + ABOVE};
    }

    /** The flat pieces of all blocks at the edge, or of all others. */
    public double[][] flat(boolean edge) {
        List<double[]> pieces = new ArrayList<>();
        layers.forEach((top, squares) -> {
            for (Rectangle piece : Squares.joined(squares[edge ? 1 : 0], WIDE)) {
                pieces.add(flat(west + piece.west(), north + piece.north(), west + piece.east(), north + piece.south(), top));
            }
        });
        return pieces.toArray(double[][]::new);
    }

    /** The upright pieces as x, z, x, z, y and y. */
    public double[][] upright() {
        return steps.entrySet().stream().flatMap(entry -> runs(entry.getKey(), entry.getValue()).stream()).toArray(double[][]::new);
    }

    /** Steps side by side are one. */
    private static List<double[]> runs(List<Double> step, TreeSet<Integer> places) {
        List<double[]> runs = new ArrayList<>();
        while (!places.isEmpty()) {
            int from = places.pollFirst();
            int to = from + 1;
            while (places.remove(to)) {
                to++;
            }
            double line = step.get(1);
            boolean alongZ = step.get(0) < 2;
            runs.add(alongZ ? new double[] {line, from - ABOVE, line, to + ABOVE, step.get(3), step.get(2) + ABOVE}
                : new double[] {from - ABOVE, line, to + ABOVE, line, step.get(3), step.get(2) + ABOVE});
        }
        return runs;
    }
}
