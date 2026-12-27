package com.tonywww.dustandash.content.reactor;

import net.minecraft.world.inventory.ContainerData;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

/**
 * A number the controller sends to its screen. A data slot of a menu carries only 16 bits, so a large number takes two of
 * them, the low half first.
 */
enum ReactorReading {
    TEMPERATURE(false),
    IDEAL_TEMPERATURE(false),
    EFFICIENCY(false),
    RADIUS(false),
    HEIGHT(false),
    NEUTRON_RATE(true),
    FUEL_CELL_COUNT(false),
    COOLING_CELL_COUNT(false),
    WORKING_CELL_COUNT(false),
    SET_RODS(false),
    SIGNAL_RODS(false),
    ENERGY(true),
    ENERGY_RATE(true),
    OPERATING_STATE(false),
    STRUCTURE_ISSUE(false),
    PROBLEM_X(true),
    PROBLEM_Y(true),
    PROBLEM_Z(true),
    PORTS(false),
    NEUTRONS_TAKEN(true);

    /** What each data slot belongs to. */
    private static final List<ReactorReading> SLOTS = new ArrayList<>();

    static {
        for (ReactorReading reading : values()) {
            reading.firstSlot = SLOTS.size();
            SLOTS.add(reading);
            if (reading.large) {
                SLOTS.add(reading);
            }
        }
    }

    private final boolean large;
    private int firstSlot;

    ReactorReading(boolean large) {
        this.large = large;
    }

    static int slotCount() {
        return SLOTS.size();
    }

    /** The number from what the menu received. */
    int read(ContainerData data) {
        int first = data.get(firstSlot);
        return large ? (first & 0xFFFF) | (data.get(firstSlot + 1) << 16) : first;
    }

    /** The data slots of a controller. They are only sent, so nothing can be written to them. */
    static ContainerData send(ToIntFunction<ReactorReading> values) {
        return new ContainerData() {
            @Override
            public int get(int slot) {
                ReactorReading reading = SLOTS.get(slot);
                int value = values.applyAsInt(reading);
                if (!reading.large) {
                    return value;
                }
                return slot == reading.firstSlot ? value & 0xFFFF : value >>> 16;
            }

            @Override
            public void set(int slot, int value) {
            }

            @Override
            public int getCount() {
                return slotCount();
            }
        };
    }
}
