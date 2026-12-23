package com.tonywww.dustandash.core.machine;

import com.tonywww.dustandash.platform.machine.IItemHandler;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;

public interface DroppableInventory {
    IItemHandler getInventory();

    default NonNullList<ItemStack> getDroppableInventory() {
        IItemHandler inventory = getInventory();
        NonNullList<ItemStack> drops = NonNullList.create();
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            drops.add(inventory.getStackInSlot(slot));
        }
        return drops;
    }
}
