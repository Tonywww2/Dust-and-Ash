package com.tonywww.dustandash.content.reactor.simulation;

import com.tonywww.dustandash.platform.item.PlatformItems;
import com.tonywww.dustandash.platform.machine.ItemStackHandler;

import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class ReactorConsumableService {
    private ReactorConsumableService() {
    }

    /** Wears a unit down. Returns the empty container it leaves if there is no room for it in the output, or else an empty stack. */
    public static ItemStack damageAndRecycle(ItemStack consumable, int damage, RandomSource random,
                                             ItemStackHandler inventory, int outputSlot, Item emptyContainer) {
        if (damage <= 0 || consumable.isEmpty() || !PlatformItems.damageConsumable(consumable, damage, random)) {
            return ItemStack.EMPTY;
        }

        consumable.shrink(1);
        ItemStack output = inventory.getStackInSlot(outputSlot);
        if (output.isEmpty()) {
            inventory.setStackInSlot(outputSlot, new ItemStack(emptyContainer));
        } else if (output.is(emptyContainer) && output.getCount() < output.getMaxStackSize()) {
            output.grow(1);
        } else {
            return new ItemStack(emptyContainer);
        }
        return ItemStack.EMPTY;
    }
}
