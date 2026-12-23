package com.tonywww.dustandash.platform.item;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
//? if neoforge {
/*import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
*///?}
//? if neoforge && <26.1 {
/*import net.minecraft.world.item.component.Unbreakable;
*///?}
//? if >=26.1 {
/*import net.minecraft.util.Unit;
*///?}

/**
 * The data an item stack carries: its tag on 1.20.1, the {@code custom_data} component from 1.21 on. {@link #read} may
 * return a copy, so changes only count after {@link #write}.
 */
public final class PlatformItemData {
    private PlatformItemData() {
    }

    /** The stack's data, or {@code null} when it has none. */
    @Nullable
    public static CompoundTag read(ItemStack stack) {
        //? if forge {
        return stack.getTag();
        //?} else {
        /*CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? null : data.copyTag();
        *///?}
    }

    /** The stack's data, or a new empty compound that is not attached to the stack. */
    public static CompoundTag getOrCreate(ItemStack stack) {
        CompoundTag tag = read(stack);
        return tag == null ? new CompoundTag() : tag;
    }

    public static void write(ItemStack stack, CompoundTag tag) {
        //? if forge {
        stack.setTag(tag);
        //?} else {
        /*stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        *///?}
    }

    /** The stack no longer loses durability. */
    public static void makeUnbreakable(ItemStack stack) {
        //? if forge {
        CompoundTag tag = getOrCreate(stack);
        tag.putBoolean("Unbreakable", true);
        write(stack, tag);
        //?}
        //? if neoforge && <26.1 {
        /*stack.set(DataComponents.UNBREAKABLE, new Unbreakable(true));
        *///?}
        //? if >=26.1 {
        /*stack.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        *///?}
    }
}
