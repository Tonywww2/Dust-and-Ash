package com.tonywww.dustandash.content.reactor.chamber;

import net.minecraft.world.item.ItemStack;

/** An item that a bombardment chamber fills with neutrons instead of changing it. */
public interface NeutronStore {
    /** How many neutrons are in the stack at the time {@code now} of the world. */
    int neutrons(ItemStack stack, long now);

    int neutronCapacity(ItemStack stack);

    void setNeutrons(ItemStack stack, int neutrons, long now);
}
