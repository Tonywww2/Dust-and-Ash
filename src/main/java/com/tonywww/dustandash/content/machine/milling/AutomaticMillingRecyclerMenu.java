package com.tonywww.dustandash.content.machine.milling;

import com.tonywww.dustandash.content.machine.MachineBlocks;
import com.tonywww.dustandash.content.machine.MachineMenus;
import com.tonywww.dustandash.core.gui.AbstractMachineMenu;
import com.tonywww.dustandash.platform.gui.SlotItemHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;

public class AutomaticMillingRecyclerMenu extends AbstractMachineMenu<AutomaticMillingRecyclerEntity> {
    private final ContainerData gridData;

    public AutomaticMillingRecyclerMenu(int id, Inventory playerInventory, AutomaticMillingRecyclerEntity recycler, ContainerData data) {
        super(MachineMenus.AUTOMATIC_MILLING_RECYCLER_CONTAINER.get(), id, playerInventory, recycler,
            MachineBlocks.AUTOMATIC_MILLING_RECYCLER.get(), AutomaticMillingRecyclerEntity.INVENTORY_SIZE, 8, 145);
        checkContainerDataCount(data, AutomaticMillingRecyclerEntity.GRID_SIZE);
        this.gridData = data;
        for (int slot = 0; slot < AutomaticMillingRecyclerEntity.INVENTORY_SIZE; slot++) {
            addSlot(new SlotItemHandler(recycler.getInventory(), slot, 8 + slot % 9 * 18, 95 + slot / 9 * 18));
        }
        // Each cell is a separate short-safe value; a single 25-bit DataSlot would truncate.
        addDataSlots(data);
    }

    public AutomaticMillingRecyclerMenu(int id, Inventory playerInventory, FriendlyByteBuf data) {
        this(id, playerInventory, readBlockEntity(playerInventory, data, AutomaticMillingRecyclerEntity.class),
            new SimpleContainerData(AutomaticMillingRecyclerEntity.GRID_SIZE));
    }

    public boolean isSlotEnabled(int cell) {
        return cell >= 0 && cell < AutomaticMillingRecyclerEntity.GRID_SIZE && gridData.get(cell) != 0;
    }

    @Override
    public boolean stillValid(Player player) {
        return super.stillValid(player) && !tileEntity.isRemoved()
            && player.level().getBlockEntity(tileEntity.getBlockPos()) == tileEntity
            && tileEntity.getConnectedMill() != null;
    }

    /** Uses vanilla's container-button packet, including its current container ID check. */
    @Override
    public boolean clickMenuButton(Player player, int cell) {
        if (player.level().isClientSide() || player.isSpectator() || !stillValid(player)
                || cell < 0 || cell >= AutomaticMillingRecyclerEntity.GRID_SIZE) {
            return false;
        }
        tileEntity.setSlotEnabled(cell, !tileEntity.isSlotEnabled(cell));
        broadcastChanges();
        return true;
    }
}
