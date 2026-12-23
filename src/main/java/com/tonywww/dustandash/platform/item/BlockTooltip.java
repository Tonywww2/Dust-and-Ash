package com.tonywww.dustandash.platform.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** A block that adds lines to the tooltip of its item. */
public interface BlockTooltip {
    void appendTooltip(ItemStack stack, List<Component> tooltip);
}
