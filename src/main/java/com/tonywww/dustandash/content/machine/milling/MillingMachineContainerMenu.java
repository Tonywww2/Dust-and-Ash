package com.tonywww.dustandash.content.machine.milling;

import com.tonywww.dustandash.content.machine.MachineBlocks;
import com.tonywww.dustandash.content.machine.MachineMenus;
import com.tonywww.dustandash.core.gui.AbstractMachineMenu;
import com.tonywww.dustandash.platform.gui.SlotItemHandler;
import com.tonywww.dustandash.platform.machine.PlatformCapabilities;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;

public class MillingMachineContainerMenu extends AbstractMachineMenu<MillingMachineEntity> {
    public MillingMachineContainerMenu(int id, Inventory playerInventory, MillingMachineEntity machine) {
        super(MachineMenus.MILLING_MACHINE_CONTAINER.get(), id, playerInventory, machine, MachineBlocks.MILLING_MACHINE.get(),
            MillingMachineEntity.SLOTS, 8, 93);
        machine.getCapability(PlatformCapabilities.ITEM_HANDLER).ifPresent(handler -> {
            addSlot(new SlotItemHandler(handler, MillingMachineEntity.WORKPIECE_SLOT, 28, 10));
            addSlot(new SlotItemHandler(handler, MillingMachineEntity.CATALYST_SLOT, 28, 38));
            addSlot(new SlotItemHandler(handler, MillingMachineEntity.RESULT_SLOT, 28, 66));
            for (int cell = 0; cell < MillingMachineEntity.GRID_SIZE; cell++) {
                addSlot(new SlotItemHandler(handler, MillingMachineEntity.GRID_START + cell, 84 + 17 * (cell % 5), 2 + 17 * (cell / 5)));
            }
        });
    }

    public MillingMachineContainerMenu(int id, Inventory playerInventory, FriendlyByteBuf data) {
        this(id, playerInventory, readBlockEntity(playerInventory, data, MillingMachineEntity.class));
    }

    /** Whether nothing lies in the grid. */
    public boolean isWorkSpaceEmpty() {
        return tileEntity.isWorkPlaceEmpty();
    }
}
