package com.tonywww.dustandash.content.boss.rules;

import java.util.Arrays;
import java.util.Comparator;
import java.util.stream.IntStream;

import static com.tonywww.dustandash.content.boss.rules.BossForms.clamp;
import static com.tonywww.dustandash.content.boss.rules.BossForms.scatter;

/**
 * How the outside eats its way through the body. Each block consists of small cubes, and those on its surface open one after another,
 * from a few places outwards. It only ever gets more: what counts is the damage since the beginning of the fight.
 */
public final class BossDecay {
    /** So many small cubes there are along each edge of a block. */
    public static final int PARTS = 4;
    private static final double FIRST = 0.05;
    private static final double LAST = 0.6;
    private static final double MOST_HOLES = 0.3;
    /** So many blocks open each in its own way, then the ways are repeated. */
    private static final int WAYS = 64;
    private static final double[][] RANKS = IntStream.range(0, WAYS).mapToObj(BossDecay::ranks).toArray(double[][]::new);

    private BossDecay() {
    }

    /**
     * The part of the surface of a block through which the outside is seen. It is never quite still.
     *
     * @param lost from 0 to 1, how much of its health the boss has lost
     */
    public static double open(int block, double lost, double time) {
        double own = scatter(block, 3, 1);
        double open = FIRST + (LAST - FIRST) * clamp(lost, 0, 1);
        return open * (0.5 + own) * (1 + 0.2 * Math.sin(time * (0.03 + 0.05 * own) + block));
    }

    /** Whether nothing at all is left of a block but a hole. */
    public static boolean isGone(int block, double lost) {
        return scatter(block, 7, 1) < MOST_HOLES * lost;
    }

    /** When a small cube on the surface of a block opens: as soon as {@link #open} is more than this. */
    public static double rank(int block, int x, int y, int z) {
        return RANKS[block % WAYS][(x * PARTS + y) * PARTS + z];
    }

    /**
     * Where the small cube {@code at} along a side begins, from -1 to 1. What covers a side lies a little in front of it, and at the edges
     * it reaches as far beyond it: there it meets what covers the next side, and nothing of the block is seen between the two.
     *
     * @param before how far it lies in front, in halves of the block
     */
    public static double edge(int at, double before) {
        return at == 0 ? -1 - before : at == PARTS ? 1 + before : at * 2.0 / PARTS - 1;
    }

    private static double[] ranks(int way) {
        double[] from = {scatter(way, 1, 5) * PARTS, scatter(way, 2, 5) * PARTS, scatter(way, 3, 5) * PARTS};
        double[] distances = new double[PARTS * PARTS * PARTS];
        for (int i = 0; i < distances.length; i++) {
            int[] at = {i / PARTS / PARTS, i / PARTS % PARTS, i % PARTS};
            double away = Math.hypot(Math.hypot(at[0] + 0.5 - from[0], at[1] + 0.5 - from[1]), at[2] + 0.5 - from[2]);
            boolean inside = Arrays.stream(at).allMatch(place -> place > 0 && place < PARTS - 1);
            distances[i] = inside ? Double.POSITIVE_INFINITY : away / PARTS + 1.2 * scatter(way, i, 6);
        }
        int[] order = IntStream.range(0, distances.length).boxed().sorted(Comparator.comparingDouble(i -> distances[i])).mapToInt(Integer::intValue).toArray();
        long surface = Arrays.stream(distances).filter(Double::isFinite).count();
        double[] ranks = new double[distances.length];
        for (int i = 0; i < order.length; i++) {
            ranks[order[i]] = (double) i / surface;
        }
        return ranks;
    }
}
