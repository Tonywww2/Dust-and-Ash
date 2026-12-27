package com.tonywww.dustandash.content.reactor.simulator;

import com.tonywww.dustandash.content.reactor.ReactorItems;
import com.tonywww.dustandash.content.reactor.item.FissionReactorCoolingUnit;
import com.tonywww.dustandash.content.reactor.item.FissionReactorFuelUnit;
import com.tonywww.dustandash.content.reactor.rules.CoreForm;
import com.tonywww.dustandash.content.reactor.rules.ReactorBalance;
import com.tonywww.dustandash.content.reactor.rules.ReactorCore;
import com.tonywww.dustandash.content.reactor.rules.ReactorRates;
import com.tonywww.dustandash.platform.data.PlatformNbt;
import com.tonywww.dustandash.platform.item.PlatformItemData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * A reactor on paper, as the simulator remembers it.
 *
 * @param fuel    a place in {@link ReactorItems#FUELS}
 * @param coolant a place in {@link ReactorItems#COOLANTS}, or -1 without any
 * @param rods    how deep the control rods are, from 0 to 15
 */
public record ReactorDesign(ReactorCore core, int fuel, int coolant, int rods) {
    public static final int NO_COOLANT = -1;
    private static final String TAG = "reactor_design";
    private static final int LARGEST = ReactorCore.MAX_WIDTH * ReactorCore.MAX_WIDTH * ReactorCore.MAX_HEIGHT;

    /** Whoever sends or stores a design may have written anything into it. */
    private static ReactorDesign checked(int width, int height, String cells, int fuel, int coolant, int rods) {
        boolean possible = ReactorCore.isSize(width, height);
        return new ReactorDesign(ReactorCore.of(possible ? width : 3, possible ? height : 3, possible ? cells : ""),
            Math.max(0, Math.min(ReactorItems.FUELS.size() - 1, fuel)),
            Math.max(NO_COOLANT, Math.min(ReactorItems.COOLANTS.size() - 1, coolant)),
            Math.max(0, Math.min(ReactorBalance.MAX_RODS, rods)));
    }

    /** What the simulator in {@code stack} remembers; an empty core of three blocks at first. */
    public static ReactorDesign read(ItemStack stack) {
        CompoundTag tag = PlatformNbt.getCompound(PlatformItemData.getOrCreate(stack), TAG);
        return checked(PlatformNbt.getInt(tag, "width"), PlatformNbt.getInt(tag, "height"), PlatformNbt.getString(tag, "cells"),
            PlatformNbt.getInt(tag, "fuel"), PlatformNbt.getInt(tag, "coolant") - 1, PlatformNbt.getInt(tag, "rods"));
    }

    public void write(ItemStack stack) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("width", core.width());
        tag.putInt("height", core.height());
        tag.putString("cells", core.letters());
        tag.putInt("fuel", fuel);
        tag.putInt("coolant", coolant + 1);
        tag.putInt("rods", rods);
        CompoundTag data = PlatformItemData.getOrCreate(stack);
        data.put(TAG, tag);
        PlatformItemData.write(stack, data);
    }

    static ReactorDesign read(FriendlyByteBuf buffer) {
        return checked(buffer.readVarInt(), buffer.readVarInt(), buffer.readUtf(LARGEST), buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt());
    }

    void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(core.width());
        buffer.writeVarInt(core.height());
        buffer.writeUtf(core.letters(), LARGEST);
        buffer.writeVarInt(fuel);
        buffer.writeVarInt(coolant);
        buffer.writeVarInt(rods);
    }

    public Item fuelItem() {
        return ReactorItems.FUELS.get(fuel).get();
    }

    /** The coolant, or {@code null} without any. */
    public Item coolantItem() {
        return coolant == NO_COOLANT ? null : ReactorItems.COOLANTS.get(coolant).get();
    }

    public ReactorBalance balance(ReactorRates rates) {
        return new ReactorBalance(CoreForm.of(core), ((FissionReactorFuelUnit) fuelItem()).getTraits(),
            coolantItem() instanceof FissionReactorCoolingUnit unit ? unit.getStrength() : 0, ReactorBalance.reaction(rods), rates);
    }
}
