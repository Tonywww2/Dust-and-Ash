package com.tonywww.dustandash.content.machine.sender;

import com.tonywww.dustandash.content.machine.MachineBlockEntities;
import com.tonywww.dustandash.core.machine.MachineBlock;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** Puts items into chosen slots of the container a {@link PositionSelector} points at, wherever it is loaded. */
public class ItemSender extends MachineBlock<ItemSenderEntity> {
    public ItemSender(Properties properties) {
        super(properties, ItemSender::new, ItemSenderEntity.class, MachineBlockEntities.ITEM_SENDER_ENTITY, ItemSenderEntity::tick,
            Block.box(1, 0, 1, 15, 13, 15));
    }

    @Override
    public void appendTooltip(ItemStack stack, List<Component> tooltip) {
        tooltip.add(Component.translatable("tooltip.dustandash.item_sender"));
    }
}
