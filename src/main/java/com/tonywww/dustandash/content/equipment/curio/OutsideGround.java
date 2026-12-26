package com.tonywww.dustandash.content.equipment.curio;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;

/** The ground on which the outside lies, block by block. When there is too much of it, what has lain there longest goes first. */
public final class OutsideGround {
    /** A block whose top it covers. */
    public record Cell(int x, int y, int z) {
    }

    /** What is new, and what is gone. */
    public record Change(List<Cell> added, List<Cell> dropped) {
    }

    /** Finds the block that carries whoever is at the height {@code feet}, or would if they were not in the air. */
    @FunctionalInterface
    public interface Surface {
        OptionalInt under(int x, int feet, int z);
    }

    private final Set<Cell> cells = new LinkedHashSet<>();
    private final Map<Long, List<Cell>> columns = new HashMap<>();
    private final int high;

    /** @param high over so many blocks above it someone is still in the outside */
    public OutsideGround(int high) {
        this.high = high;
    }

    /** By the time since when it is there, the oldest first. */
    public Collection<Cell> cells() {
        return Collections.unmodifiableSet(cells);
    }

    /** Whether someone is in the outside whose feet are in this block. */
    public boolean covers(int x, int feet, int z) {
        for (Cell cell : columns.getOrDefault(column(x, z), List.of())) {
            if (feet >= cell.y && feet <= cell.y + 1 + high) return true;
        }
        return false;
    }

    /**
     * Covers everything within {@code range} of a place that is not covered yet.
     *
     * @param most of so many blocks it consists at most, as far as they are out of range
     */
    public Change spread(double x, int feet, double z, double range, int most, Surface surface) {
        List<Cell> added = new ArrayList<>();
        for (int column = (int) Math.floor(x - range); column <= x + range; column++) {
            for (int row = (int) Math.floor(z - range); row <= z + range; row++) {
                if (isOut(column, row, x, z, range) || covers(column, feet, row)) continue;
                OptionalInt under = surface.under(column, feet, row);
                if (under.isEmpty()) continue;
                Cell cell = new Cell(column, under.getAsInt(), row);
                if (add(cell)) added.add(cell);
            }
        }
        List<Cell> dropped = new ArrayList<>();
        for (int turns = cells.size(); turns > 0 && cells.size() > most; turns--) {
            Cell oldest = cells.iterator().next();
            drop(oldest);
            if (isOut(oldest.x, oldest.z, x, z, range)) {
                dropped.add(oldest);
            } else {
                add(oldest);
            }
        }
        return new Change(added, dropped);
    }

    private static boolean isOut(int column, int row, double x, double z, double range) {
        return Math.hypot(column + 0.5 - x, row + 0.5 - z) > range;
    }

    /** Whether it was not there yet. */
    public boolean add(Cell cell) {
        if (!cells.add(cell)) return false;
        columns.computeIfAbsent(column(cell.x, cell.z), key -> new ArrayList<>(1)).add(cell);
        return true;
    }

    public void drop(Cell cell) {
        if (cells.remove(cell)) {
            columns.computeIfPresent(column(cell.x, cell.z), (key, there) -> there.remove(cell) && there.isEmpty() ? null : there);
        }
    }

    private static long column(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }
}
