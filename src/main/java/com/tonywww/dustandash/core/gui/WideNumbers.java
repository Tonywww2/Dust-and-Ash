package com.tonywww.dustandash.core.gui;

import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;

import java.util.function.IntSupplier;

/** Large numbers for the screen of a machine. A data slot of a menu carries only 16 bits, so each number takes two, the low half first. */
public final class WideNumbers {
    private WideNumbers() {
    }

    /** The data slots of a machine. They are only sent, so nothing can be written to them. */
    public static ContainerData send(IntSupplier... numbers) {
        return new ContainerData() {
            @Override
            public int get(int slot) {
                int number = numbers[slot / 2].getAsInt();
                return slot % 2 == 0 ? number & 0xFFFF : number >>> 16;
            }

            @Override
            public void set(int slot, int value) {
            }

            @Override
            public int getCount() {
                return numbers.length * 2;
            }
        };
    }

    /** What takes in {@code count} numbers on the client. */
    public static ContainerData receive(int count) {
        return new SimpleContainerData(count * 2);
    }

    public static int read(ContainerData data, int number) {
        return data.get(number * 2) & 0xFFFF | data.get(number * 2 + 1) << 16;
    }
}
