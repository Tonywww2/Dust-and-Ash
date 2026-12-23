package com.tonywww.dustandash.core.gui;

import com.tonywww.dustandash.platform.gui.PlatformMenus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.Objects;

/** The menu of a machine: the player's 36 slots first, then the machine's, with shift-clicking between the two. */
public abstract class AbstractMachineMenu<T extends BlockEntity> extends AbstractContainerMenu {
    protected static final int PLAYER_SLOT_COUNT = 36;

    protected final T tileEntity;

    private final ContainerLevelAccess access;
    private final Block validBlock;
    private final int machineSlotCount;

    protected AbstractMachineMenu(MenuType<?> menuType, int id, Inventory playerInventory, T tileEntity,
                                  Block validBlock, int machineSlotCount, int playerInventoryX, int playerInventoryY) {
        super(menuType, id);
        this.tileEntity = Objects.requireNonNull(tileEntity, "tileEntity");
        this.validBlock = Objects.requireNonNull(validBlock, "validBlock");
        this.machineSlotCount = machineSlotCount;

        Level level = Objects.requireNonNull(tileEntity.getLevel(), "tileEntity level");
        this.access = ContainerLevelAccess.create(level, tileEntity.getBlockPos());
        PlatformMenus.addPlayerSlots(playerInventory, playerInventoryX, playerInventoryY, this::addSlot);
    }

    /** The client finds the machine at the position the server sent. */
    public static <T extends BlockEntity> T readBlockEntity(Inventory playerInventory, FriendlyByteBuf data, Class<T> expectedType) {
        Objects.requireNonNull(playerInventory, "playerInventory");
        Objects.requireNonNull(data, "data");

        BlockEntity blockEntity = playerInventory.player.level().getBlockEntity(data.readBlockPos());
        if (!expectedType.isInstance(blockEntity)) {
            throw new IllegalStateException("Expected " + expectedType.getSimpleName() + ", found " + blockEntity);
        }
        return expectedType.cast(blockEntity);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(this.access, player, this.validBlock);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= this.slots.size()) {
            return ItemStack.EMPTY;
        }

        Slot sourceSlot = this.slots.get(index);
        if (!sourceSlot.hasItem()) {
            return ItemStack.EMPTY;
        }

        ItemStack sourceStack = sourceSlot.getItem();
        ItemStack originalStack = sourceStack.copy();
        int machineEnd = PLAYER_SLOT_COUNT + this.machineSlotCount;

        if (index < PLAYER_SLOT_COUNT) {
            if (!moveItemStackTo(sourceStack, PLAYER_SLOT_COUNT, machineEnd, false)) {
                return ItemStack.EMPTY;
            }
        } else if (index < machineEnd) {
            if (!moveItemStackTo(sourceStack, 0, PLAYER_SLOT_COUNT, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
        }

        if (sourceStack.isEmpty()) {
            sourceSlot.set(ItemStack.EMPTY);
        } else {
            sourceSlot.setChanged();
        }
        sourceSlot.onTake(player, sourceStack);
        return originalStack;
    }
}
