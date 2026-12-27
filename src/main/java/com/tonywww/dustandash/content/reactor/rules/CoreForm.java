package com.tonywww.dustandash.content.reactor.rules;

import com.tonywww.dustandash.content.reactor.rules.ReactorCore.Cell;

/**
 * What the arrangement of a core comes to, whatever fuel and coolant are in it.
 *
 * @param fuelCells        how many fuel cells there are
 * @param coolingCells     how many cooling cells there are
 * @param workingCells     how many of the cooling cells touch a fuel cell and therefore cool
 * @param activity         the activity of all fuel cells together
 * @param heat             the same, but every fast neighbour adds half of a cell's activity
 * @param openActivity     the activity of all fuel cells, counted once for every face that sees the wall
 */
public record CoreForm(int fuelCells, int coolingCells, int workingCells, int activity, double heat, int openActivity) {
    public static final CoreForm EMPTY = new CoreForm(0, 0, 0, 0, 0, 0);
    private static final double FAST_HEAT = 0.5;

    public static CoreForm of(ReactorCore core) {
        int workingCells = 0;
        int activity = 0;
        double heat = 0;
        int openActivity = 0;
        for (int y = 0; y < core.height(); y++) {
            for (int z = 0; z < core.width(); z++) {
                for (int x = 0; x < core.width(); x++) {
                    if (core.isCooling(x, y, z)) {
                        workingCells++;
                    }
                    if (core.at(x, y, z) == Cell.FUEL) {
                        int links = 0;
                        int fast = 0;
                        int walls = 0;
                        for (int direction = 0; direction < ReactorCore.DIRECTION_COUNT; direction++) {
                            switch (core.look(x, y, z, direction)) {
                                case LINK -> links++;
                                case FAST -> fast++;
                                case WALL -> walls++;
                                case LOST -> {
                                }
                            }
                        }
                        int own = 1 + links;
                        activity += own;
                        heat += own * (1 + FAST_HEAT * fast);
                        openActivity += own * walls;
                    }
                }
            }
        }
        return new CoreForm(core.count(Cell.FUEL), core.count(Cell.COOLING), workingCells, activity, heat, openActivity);
    }
}
