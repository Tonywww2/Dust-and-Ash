package com.tonywww.dustandash.content.machine.sender;

import com.tonywww.dustandash.content.machine.MachineBlocks;
import com.tonywww.dustandash.content.machine.MachineMenus;
import com.tonywww.dustandash.core.gui.AbstractMachineMenu;
import com.tonywww.dustandash.platform.gui.SlotItemHandler;
import com.tonywww.dustandash.platform.machine.PlatformCapabilities;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;

import java.util.OptionalInt;

public class ItemSenderContainerMenu extends AbstractMachineMenu<ItemSenderEntity> {
    /** Where each slot is on the screen: the position selector and the four items. */
    private static final int[][] SLOTS = {{151, 8}, {10, 17}, {80, 17}, {10, 46}, {80, 46}};

    private final ContainerData data;

    public ItemSenderContainerMenu(int id, Inventory playerInventory, ItemSenderEntity sender, ContainerData data) {
        super(MachineMenus.ITEM_SENDER_CONTAINER.get(), id, playerInventory, sender, MachineBlocks.ITEM_SENDER.get(), SLOTS.length, 8, 92);
        this.data = data;
        sender.getCapability(PlatformCapabilities.ITEM_HANDLER).ifPresent(handler -> {
            for (int slot = 0; slot < SLOTS.length; slot++) {
                addSlot(new SlotItemHandler(handler, slot, SLOTS[slot][0], SLOTS[slot][1]));
            }
        });
        addDataSlots(data);
    }

    public ItemSenderContainerMenu(int id, Inventory playerInventory, FriendlyByteBuf data) {
        this(id, playerInventory, readBlockEntity(playerInventory, data, ItemSenderEntity.class), new SimpleContainerData(3));
    }

    public ItemSenderEntity getTileEntity() {
        return tileEntity;
    }

    /** The target's x, y or z for 0, 1 and 2; empty without a target. */
    public OptionalInt getTarget(int axis) {
        int value = data.get(axis);
        return value == ItemSenderEntity.NO_TARGET ? OptionalInt.empty() : OptionalInt.of(value);
    }
}
