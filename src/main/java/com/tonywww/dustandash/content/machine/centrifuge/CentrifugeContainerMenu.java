package com.tonywww.dustandash.content.machine.centrifuge;

import com.tonywww.dustandash.content.machine.MachineBlocks;
import com.tonywww.dustandash.content.machine.MachineMenus;
import com.tonywww.dustandash.core.gui.AbstractMachineMenu;
import com.tonywww.dustandash.platform.gui.SlotItemHandler;
import com.tonywww.dustandash.platform.machine.PlatformCapabilities;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;

public class CentrifugeContainerMenu extends AbstractMachineMenu<CentrifugeEntity> {
    /** Where each slot is on the screen: material, catalyst and the eight results. */
    private static final int[][] SLOTS = {
        {80, 6}, {80, 27}, {22, 12}, {42, 30}, {22, 48}, {42, 66}, {138, 12}, {118, 30}, {138, 48}, {118, 66}
    };

    private final ContainerData data;

    public CentrifugeContainerMenu(int id, Inventory playerInventory, CentrifugeEntity centrifuge, ContainerData data) {
        super(MachineMenus.CENTRIFUGE_CONTAINER.get(), id, playerInventory, centrifuge, MachineBlocks.CENTRIFUGE.get(), SLOTS.length, 8, 92);
        this.data = data;
        centrifuge.getCapability(PlatformCapabilities.ITEM_HANDLER).ifPresent(handler -> {
            for (int slot = 0; slot < SLOTS.length; slot++) {
                addSlot(new SlotItemHandler(handler, slot, SLOTS[slot][0], SLOTS[slot][1]));
            }
        });
        addDataSlots(data);
    }

    public CentrifugeContainerMenu(int id, Inventory playerInventory, FriendlyByteBuf data) {
        this(id, playerInventory, readBlockEntity(playerInventory, data, CentrifugeEntity.class), new SimpleContainerData(2));
    }

    /** From 0 to 1. */
    public float getProgressionRatio() {
        return data.get(0) > 0 ? data.get(0) / (float) data.get(1) : 0;
    }
}
