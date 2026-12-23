package com.tonywww.dustandash.content.machine.ash;

import com.tonywww.dustandash.content.machine.MachineBlocks;
import com.tonywww.dustandash.content.machine.MachineMenus;
import com.tonywww.dustandash.core.gui.AbstractMachineMenu;
import com.tonywww.dustandash.platform.gui.SlotItemHandler;
import com.tonywww.dustandash.platform.machine.PlatformCapabilities;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;

public class AshCollectorContainerMenu extends AbstractMachineMenu<AshCollectorEntity> {
    public AshCollectorContainerMenu(int id, Inventory playerInventory, AshCollectorEntity collector) {
        super(MachineMenus.ASH_COLLECTOR_CONTAINER.get(), id, playerInventory, collector, MachineBlocks.ASH_COLLECTOR.get(), 2, 8, 86);
        collector.getCapability(PlatformCapabilities.ITEM_HANDLER).ifPresent(handler -> {
            addSlot(new SlotItemHandler(handler, 0, 66, 29));
            addSlot(new SlotItemHandler(handler, 1, 94, 29));
        });
    }

    public AshCollectorContainerMenu(int id, Inventory playerInventory, FriendlyByteBuf data) {
        this(id, playerInventory, readBlockEntity(playerInventory, data, AshCollectorEntity.class));
    }

    /** Whether the furnace above burns, for the flame on the screen. */
    public boolean shouldWork() {
        return AshCollectorEntity.shouldWork(tileEntity.getLevel(), tileEntity.getBlockPos());
    }
}
