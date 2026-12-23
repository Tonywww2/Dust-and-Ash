package com.tonywww.dustandash.content.machine.integrated;

import com.tonywww.dustandash.content.machine.MachineBlocks;
import com.tonywww.dustandash.content.machine.MachineMenus;
import com.tonywww.dustandash.core.gui.AbstractMachineMenu;
import com.tonywww.dustandash.core.gui.ISlotItemHandler;
import com.tonywww.dustandash.platform.gui.PlatformMenus;
import com.tonywww.dustandash.platform.machine.PlatformCapabilities;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Unlike the other machines, the block's own slots come before those of the player. */
public class IntegratedBlockContainerMenu extends AbstractContainerMenu {
    /** Where each slot is on the screen. */
    private static final int[][] SLOTS = {{36, 42}, {124, 42}, {58, 31}, {80, 31}, {102, 31}, {58, 53}, {80, 53}, {102, 53}};
    private static final int PLAYER_START = SLOTS.length;
    private static final int PLAYER_END = PLAYER_START + 36;

    private final ContainerLevelAccess access;
    private final ContainerData data;

    public IntegratedBlockContainerMenu(int id, Inventory playerInventory, IntegratedBlockEntity block, ContainerData data) {
        super(MachineMenus.INTEGRATED_BLOCK_CONTAINER.get(), id);
        this.access = ContainerLevelAccess.create(block.getLevel(), block.getBlockPos());
        this.data = data;
        block.getCapability(PlatformCapabilities.ITEM_HANDLER).ifPresent(handler -> {
            for (int slot = 0; slot < SLOTS.length; slot++) {
                addSlot(new ISlotItemHandler(handler, slot, SLOTS[slot][0], SLOTS[slot][1]));
            }
            addDataSlots(data);
        });
        for (int slot = 0; slot < 27; slot++) {
            addSlot(PlatformMenus.playerSlot(playerInventory, slot + 9, 8 + slot % 9 * 18, 86 + slot / 9 * 18));
        }
        for (int slot = 0; slot < 9; slot++) {
            addSlot(PlatformMenus.playerSlot(playerInventory, slot, 8 + slot * 18, 144));
        }
    }

    public IntegratedBlockContainerMenu(int id, Inventory playerInventory, FriendlyByteBuf data) {
        this(id, playerInventory, AbstractMachineMenu.readBlockEntity(playerInventory, data, IntegratedBlockEntity.class), new SimpleContainerData(2));
    }

    public int getStructureLevel() {
        return data.get(0);
    }

    public boolean isBeaconOn() {
        return data.get(1) == 1;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, MachineBlocks.INTEGRATED_BLOCK.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean fromPlayer = index >= PLAYER_START && index < PLAYER_END;
        boolean moved = fromPlayer ? moveItemStackTo(stack, 0, PLAYER_START, false) : moveItemStackTo(stack, PLAYER_START, PLAYER_END, index == 0);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (index == 0) {
            slot.onQuickCraft(stack, original);
        }
        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return original;
    }
}
