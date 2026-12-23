package com.tonywww.dustandash.content.machine.ionizer;

import com.tonywww.dustandash.content.machine.MachineBlocks;
import com.tonywww.dustandash.content.machine.MachineMenus;
import com.tonywww.dustandash.core.gui.AbstractMachineMenu;
import com.tonywww.dustandash.platform.gui.SlotItemHandler;
import com.tonywww.dustandash.platform.machine.PlatformCapabilities;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;

public class IonizerContainerMenu extends AbstractMachineMenu<IonizerEntity> {
    /** Where each slot is on the screen: electrons, material, container, dust and the electrodes. */
    private static final int[][] SLOTS = {{16, 30}, {16, 50}, {6, 70}, {26, 70}, {62, 5}, {98, 5}};

    private final ContainerData data;

    public IonizerContainerMenu(int id, Inventory playerInventory, IonizerEntity ionizer, ContainerData data) {
        super(MachineMenus.IONIZER_CONTAINER.get(), id, playerInventory, ionizer, MachineBlocks.IONIZER.get(), SLOTS.length, 8, 92);
        this.data = data;
        ionizer.getCapability(PlatformCapabilities.ITEM_HANDLER).ifPresent(handler -> {
            for (int slot = 0; slot < SLOTS.length; slot++) {
                addSlot(new SlotItemHandler(handler, slot, SLOTS[slot][0], SLOTS[slot][1]));
            }
        });
        addDataSlots(data);
    }

    public IonizerContainerMenu(int id, Inventory playerInventory, FriendlyByteBuf data) {
        this(id, playerInventory, readBlockEntity(playerInventory, data, IonizerEntity.class), new SimpleContainerData(3));
    }

    /** From 0 to 1. */
    public float getProgressionRatio() {
        return data.get(0) > 0 ? data.get(0) / (float) data.get(1) : 0;
    }

    public boolean hasFirstElectrode() {
        return !tileEntity.invItemStackHandler.getStackInSlot(IonizerEntity.FIRST_ELECTRODE).isEmpty();
    }

    public boolean hasSecondElectrode() {
        return !tileEntity.invItemStackHandler.getStackInSlot(IonizerEntity.SECOND_ELECTRODE).isEmpty();
    }

    /** Whether there is a block below the ionizer. */
    public boolean getBelowAvailable() {
        return data.get(2) > 0;
    }
}
