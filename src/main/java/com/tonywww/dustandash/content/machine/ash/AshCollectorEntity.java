package com.tonywww.dustandash.content.machine.ash;

import com.tonywww.dustandash.content.machine.MachineBlockEntities;
import com.tonywww.dustandash.content.machine.MachineConfig;
import com.tonywww.dustandash.content.machine.MachineSounds;
import com.tonywww.dustandash.content.material.MaterialItems;
import com.tonywww.dustandash.core.machine.BasicMachineEntity;
import com.tonywww.dustandash.core.machine.DroppableInventory;
import com.tonywww.dustandash.platform.data.PlatformNbt;
import com.tonywww.dustandash.platform.machine.ItemStackHandler;
import com.tonywww.dustandash.platform.machine.PlatformCapabilities;
import com.tonywww.dustandash.platform.machine.PlatformCapability;
import com.tonywww.dustandash.platform.machine.PlatformOptional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public class AshCollectorEntity extends BasicMachineEntity implements MenuProvider, DroppableInventory {
    private static final int ASH_SLOT = 0;
    private static final int FURNACE_SLOT = 1;
    /** The slot of a furnace that holds what it has made. */
    private static final int FURNACE_RESULT = 2;

    public final ItemStackHandler itemStackHandler = new ItemStackHandler(2) {
        @Override
        protected void onContentsChanged(int slot) {
            inventoryChanged();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == FURNACE_SLOT || slot == ASH_SLOT && stack.is(MaterialItems.ASH.get());
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }
    };
    private final ManagedCapability<ItemStackHandler> handler = managedCapability(() -> itemStackHandler);

    public AshCollectorEntity(BlockPos pos, BlockState state) {
        super(MachineBlockEntities.ASH_COLLECTOR_ENTITY.get(), pos, state);
    }

    @Override
    public <T> PlatformOptional<T> getCapability(PlatformCapability<T> capability, Direction side) {
        return capability == PlatformCapabilities.ITEM_HANDLER ? handler.get().cast() : super.getCapability(capability, side);
    }

    @Override
    protected void loadData(CompoundTag tag) {
        itemStackHandler.deserializeNBT(PlatformNbt.getCompound(tag, "inv"));
    }

    @Override
    protected void saveData(CompoundTag tag) {
        tag.put("inv", itemStackHandler.serializeNBT());
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("screen.dustandash.ash_collector");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new AshCollectorContainerMenu(id, playerInventory, this);
    }

    @Override
    public ItemStackHandler getInventory() {
        return itemStackHandler;
    }

    static void tick(Level level, BlockPos pos, BlockState state, AshCollectorEntity collector) {
        if (!collector.advanceWorkCycle(1)) {
            return;
        }
        collector.takeFromFurnace(level, pos);
        if (level.getRandom().nextDouble() < MachineConfig.MACHINES.ashCollectorChancePerWorkingTick.get() && shouldWork(level, pos)) {
            collector.itemStackHandler.insertItem(ASH_SLOT, new ItemStack(MaterialItems.ASH.get()), false);
            level.playSound(null, pos, MachineSounds.ASH_COLLECTOR_COLLECT.get(), SoundSource.BLOCKS, 0.5F, 1F);
            collector.inventoryChanged();
        }
        collector.resetWorkCycle();
    }

    /** Whether a furnace burns above {@code pos}. */
    static boolean shouldWork(Level level, BlockPos pos) {
        BlockState above = level.getBlockState(pos.above());
        return above.getBlock() instanceof AbstractFurnaceBlock && above.getValue(BlockStateProperties.LIT);
    }

    /** Moves one item of what the furnace has made into the second slot. */
    private void takeFromFurnace(Level level, BlockPos pos) {
        ItemStack stored = itemStackHandler.getStackInSlot(FURNACE_SLOT);
        if (stored.getCount() < itemStackHandler.getSlotLimit(FURNACE_SLOT)
                && level.getBlockEntity(pos.above()) instanceof AbstractFurnaceBlockEntity furnace
                && (stored.isEmpty() || furnace.getItem(FURNACE_RESULT).is(stored.getItem()))) {
            itemStackHandler.insertItem(FURNACE_SLOT, furnace.removeItem(FURNACE_RESULT, 1), false);
        }
    }
}
