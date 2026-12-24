package com.tonywww.dustandash.content.machine.sender;

import com.tonywww.dustandash.content.machine.MachineBlockEntities;
import com.tonywww.dustandash.content.machine.MachineItems;
import com.tonywww.dustandash.core.machine.BasicMachineEntity;
import com.tonywww.dustandash.core.machine.DroppableInventory;
import com.tonywww.dustandash.core.machine.RestrictedItemHandler;
import com.tonywww.dustandash.platform.data.PlatformNbt;
import com.tonywww.dustandash.platform.item.PlatformItems;
import com.tonywww.dustandash.platform.machine.IItemHandler;
import com.tonywww.dustandash.platform.machine.ItemStackHandler;
import com.tonywww.dustandash.platform.machine.PlatformCapabilities;
import com.tonywww.dustandash.platform.machine.PlatformCapability;
import com.tonywww.dustandash.platform.machine.PlatformOptional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.WorldlyContainerHolder;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

/** Slot 0 takes the position selector; what lies in slots 1 to 4 goes to the slot chosen for each of them. */
public class ItemSenderEntity extends BasicMachineEntity implements MenuProvider, DroppableInventory {
    public static final int TARGET_SLOT_COUNT = 4;
    /** What the menu shows as a coordinate without a target. */
    static final int NO_TARGET = Integer.MIN_VALUE;
    private static final int SELECTOR_SLOT = 0;
    private static final int FIRST_ITEM_SLOT = 1;

    public final ItemStackHandler invItemStackHandler = new ItemStackHandler(FIRST_ITEM_SLOT + TARGET_SLOT_COUNT) {
        @Override
        protected void onContentsChanged(int slot) {
            inventoryChanged();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot != SELECTOR_SLOT || stack.is(MachineItems.POSITION_SELECTOR.get());
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == SELECTOR_SLOT ? 1 : 64;
        }
    };
    private final ManagedCapability<ItemStackHandler> handler = managedCapability(() -> invItemStackHandler);
    private final ManagedCapability<RestrictedItemHandler> normalHandler = managedCapability(
        () -> new RestrictedItemHandler(invItemStackHandler, slot -> slot != SELECTOR_SLOT, slot -> slot != SELECTOR_SLOT));
    /** The slot in the target container for each item slot; negative for none. */
    private int[] targetSlots = new int[TARGET_SLOT_COUNT];
    @Nullable
    private BlockPos targetPos;

    protected final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            if (targetPos == null) {
                return NO_TARGET;
            }
            return switch (index) {
                case 0 -> targetPos.getX();
                case 1 -> targetPos.getY();
                case 2 -> targetPos.getZ();
                default -> NO_TARGET;
            };
        }

        @Override
        public void set(int index, int value) {
            if (targetPos == null) {
                return;
            }
            switch (index) {
                case 0 -> targetPos = new BlockPos(value, targetPos.getY(), targetPos.getZ());
                case 1 -> targetPos = new BlockPos(targetPos.getX(), value, targetPos.getZ());
                case 2 -> targetPos = new BlockPos(targetPos.getX(), targetPos.getY(), value);
                default -> {
                }
            }
        }

        @Override
        public int getCount() {
            return 3;
        }
    };

    public ItemSenderEntity(BlockPos pos, BlockState state) {
        super(MachineBlockEntities.ITEM_SENDER_ENTITY.get(), pos, state);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("screen.dustandash.item_sender");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new ItemSenderContainerMenu(id, playerInventory, this, dataAccess);
    }

    @Override
    protected void loadData(CompoundTag tag) {
        invItemStackHandler.deserializeNBT(PlatformNbt.getCompound(tag, "inv"));
        int[] saved = PlatformNbt.getIntArray(tag, "target_slots");
        targetSlots = saved.length == TARGET_SLOT_COUNT ? saved.clone() : new int[TARGET_SLOT_COUNT];
    }

    @Override
    protected void saveData(CompoundTag tag) {
        tag.put("inv", invItemStackHandler.serializeNBT());
        tag.putIntArray("target_slots", targetSlots);
    }

    @Override
    public <T> PlatformOptional<T> getCapability(PlatformCapability<T> capability, Direction side) {
        if (!isRemoved() && capability == PlatformCapabilities.ITEM_HANDLER) {
            return side == null ? handler.get().cast() : normalHandler.get().cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public ItemStackHandler getInventory() {
        return invItemStackHandler;
    }

    public void setTargetSlots(byte[] slots) {
        if (slots.length != TARGET_SLOT_COUNT) {
            throw new IllegalArgumentException("Item sender requires exactly " + TARGET_SLOT_COUNT + " target slots");
        }
        for (int index = 0; index < TARGET_SLOT_COUNT; index++) {
            targetSlots[index] = slots[index];
        }
        setChanged();
    }

    public int[] getTargetSlots() {
        return Arrays.copyOf(targetSlots, targetSlots.length);
    }

    static void tick(Level level, BlockPos pos, BlockState state, ItemSenderEntity sender) {
        if (!sender.advanceWorkCycle(1)) {
            return;
        }
        ItemStack selector = sender.invItemStackHandler.getStackInSlot(SELECTOR_SLOT);
        sender.targetPos = selector.isEmpty() ? null : PositionSelector.getPosition(selector);
        if (sender.targetPos != null) {
            Container container = getContainerAt(level, sender.targetPos);
            BlockEntity target = level.getBlockEntity(sender.targetPos);
            if (container != null) {
                sender.sendToContainer(container);
            } else if (target != null) {
                PlatformCapabilities.items(target, null).ifPresent(sender::sendToSlots);
            }
        }
        sender.resetWorkCycle();
    }

    /** What lies in an item slot, or nothing if a placeholder only keeps the slot occupied. */
    private ItemStack getStackToSend(int index) {
        ItemStack stack = invItemStackHandler.getStackInSlot(FIRST_ITEM_SLOT + index);
        return stack.is(MachineItems.PLACEHOLDER.get()) ? ItemStack.EMPTY : stack;
    }

    /** One item of each stack into a vanilla container. */
    private void sendToContainer(Container container) {
        for (int index = 0; index < TARGET_SLOT_COUNT; index++) {
            int slot = targetSlots[index];
            ItemStack stack = getStackToSend(index);
            if (slot < 0 || slot >= container.getContainerSize() || !mayPlace(container, slot, stack)) {
                continue;
            }
            ItemStack target = container.getItem(slot);
            if (canMoveOneItem(container, target, stack)) {
                if (target.isEmpty()) {
                    container.setItem(slot, stack.copyWithCount(1));
                } else {
                    target.grow(1);
                }
                stack.shrink(1);
                container.setChanged();
                inventoryChanged();
            }
        }
    }

    private static boolean mayPlace(Container container, int slot, ItemStack stack) {
        return container.canPlaceItem(slot, stack)
            || container instanceof WorldlyContainer sided && sided.canPlaceItemThroughFace(slot, stack, null);
    }

    private static boolean canMoveOneItem(Container container, ItemStack target, ItemStack source) {
        if (source.isEmpty()) {
            return false;
        }
        if (target.isEmpty()) {
            return Math.min(container.getMaxStackSize(), source.getMaxStackSize()) > 0;
        }
        return PlatformItems.sameStack(target, source) && target.getCount() < Math.min(container.getMaxStackSize(), target.getMaxStackSize());
    }

    /** One item of each stack into another mod's item slots. */
    private void sendToSlots(IItemHandler slots) {
        for (int index = 0; index < TARGET_SLOT_COUNT; index++) {
            int slot = targetSlots[index];
            ItemStack stack = getStackToSend(index);
            if (slot >= 0 && slot < slots.getSlots() && !stack.isEmpty() && slots.insertItem(slot, stack.copyWithCount(1), false).isEmpty()) {
                stack.shrink(1);
                inventoryChanged();
            }
        }
    }

    /** The vanilla container at {@code pos}, a double chest as a whole, or {@code null}. */
    @Nullable
    private static Container getContainerAt(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof WorldlyContainerHolder holder) {
            return holder.getContainer(state, level, pos);
        }
        if (!(level.getBlockEntity(pos) instanceof Container container)) {
            return null;
        }
        return container instanceof ChestBlockEntity && state.getBlock() instanceof ChestBlock chest
            ? ChestBlock.getContainer(chest, state, level, pos, true) : container;
    }
}
