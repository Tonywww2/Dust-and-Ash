package com.tonywww.dustandash.content.reactor.simulation;

import com.tonywww.dustandash.platform.item.PlatformItems;
import com.tonywww.dustandash.platform.machine.ItemStackHandler;

import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class ReactorConsumableService {
    private ReactorConsumableService() {
    }

    public static void damageAndRecycle(ItemStack consumable, int damage, RandomSource random,
                                        ItemStackHandler inventory, int outputSlot, Item emptyContainer) {
        if (consumable.isEmpty() || !PlatformItems.damageConsumable(consumable, damage, random)) {
            return;
        }

        consumable.shrink(1);
        ItemStack output = inventory.getStackInSlot(outputSlot);
        if (output.is(emptyContainer)) {
            output.grow(1);
        } else {
            inventory.setStackInSlot(outputSlot, new ItemStack(emptyContainer));
        }
    }
}
