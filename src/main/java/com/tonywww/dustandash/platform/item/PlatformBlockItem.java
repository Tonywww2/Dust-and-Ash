package com.tonywww.dustandash.platform.item;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
//? if >=26.1 {
/*import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
*///?}

/**
 * The item of a block of the mod. Blocks have no tooltip method of their own from 26.1 on, so the lines of a
 * {@link BlockTooltip} block are added here; before that the block adds them itself.
 */
public class PlatformBlockItem extends BlockItem {
    public PlatformBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    //? if >=26.1 {
    /*@Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, lines, flag);
        if (getBlock() instanceof BlockTooltip block) {
            List<Component> added = new ArrayList<>();
            block.appendTooltip(stack, added);
            added.forEach(lines);
        }
    }
    *///?}
}
