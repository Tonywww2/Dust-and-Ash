package com.tonywww.dustandash.content.machine.milling;

import com.tonywww.dustandash.content.machine.MachineBlockEntities;
import com.tonywww.dustandash.content.machine.MachineSounds;
import com.tonywww.dustandash.content.material.ModTags;
import com.tonywww.dustandash.core.machine.BasicMachineEntity;
import com.tonywww.dustandash.core.machine.DroppableInventory;
import com.tonywww.dustandash.core.machine.ItemHandlerContainerView;
import com.tonywww.dustandash.core.machine.RestrictedItemHandler;
import com.tonywww.dustandash.platform.data.PlatformNbt;
import com.tonywww.dustandash.platform.machine.ItemStackHandler;
import com.tonywww.dustandash.platform.machine.PlatformCapabilities;
import com.tonywww.dustandash.platform.machine.PlatformCapability;
import com.tonywww.dustandash.platform.machine.PlatformOptional;
import com.tonywww.dustandash.platform.recipe.PlatformRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Slot 0 takes the workpiece, slot 1 the catalyst, slot 2 holds the result; the 25 slots from 3 on are the grid. */
public class MillingMachineEntity extends BasicMachineEntity implements MenuProvider, DroppableInventory {
    static final int WORKPIECE_SLOT = 0;
    static final int CATALYST_SLOT = 1;
    static final int RESULT_SLOT = 2;
    static final int GRID_START = 3;
    static final int GRID_SIZE = 25;
    static final int SLOTS = GRID_START + GRID_SIZE;

    public final ItemStackHandler invItemStackHandler = new ItemStackHandler(SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            inventoryChanged();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot < RESULT_SLOT || slot >= GRID_START && !stack.is(ModTags.Items.MILLING_BLACKLIST);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot >= GRID_START ? 1 : 64;
        }
    };
    private final ManagedCapability<ItemStackHandler> handler = managedCapability(() -> invItemStackHandler);
    private final ManagedCapability<RestrictedItemHandler> inputHandler = managedCapability(
        () -> new RestrictedItemHandler(invItemStackHandler, slot -> slot < RESULT_SLOT, slot -> false));
    private final ManagedCapability<RestrictedItemHandler> outputHandler = managedCapability(
        () -> new RestrictedItemHandler(invItemStackHandler, slot -> false, slot -> slot == RESULT_SLOT));
    private final ManagedCapability<RestrictedItemHandler> workspaceHandler = managedCapability(
        () -> new RestrictedItemHandler(invItemStackHandler, slot -> slot >= GRID_START, slot -> slot >= GRID_START));
    private final Container recipeInput = new ItemHandlerContainerView(invItemStackHandler);
    private final PlatformRecipes.Finder<MillingMachineRecipe> recipes = MillingMachineRecipe.KIND.finder();

    public MillingMachineEntity(BlockPos pos, BlockState state) {
        super(MachineBlockEntities.MILLING_MACHINE_ENTITY.get(), pos, state);
    }

    @Override
    protected void loadData(CompoundTag tag) {
        invItemStackHandler.deserializeNBT(PlatformNbt.getCompound(tag, "inv"));
    }

    @Override
    protected void saveData(CompoundTag tag) {
        tag.put("inv", invItemStackHandler.serializeNBT());
    }

    /** Neighbours fill it from above, take the result from below and reach the grid from the sides. */
    @Override
    public <T> PlatformOptional<T> getCapability(PlatformCapability<T> capability, Direction side) {
        if (!isRemoved() && capability == PlatformCapabilities.ITEM_HANDLER) {
            if (side == null) {
                return handler.get().cast();
            }
            if (side == Direction.UP) {
                return inputHandler.get().cast();
            }
            return side == Direction.DOWN ? outputHandler.get().cast() : workspaceHandler.get().cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("screen.dustandash.milling_machine");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new MillingMachineContainerMenu(id, playerInventory, this);
    }

    @Override
    public ItemStackHandler getInventory() {
        return invItemStackHandler;
    }

    static void tick(Level level, BlockPos pos, BlockState state, MillingMachineEntity machine) {
        if (machine.advanceWorkCycle(1)) {
            machine.craft(level, pos);
            machine.resetWorkCycle();
        }
    }

    private void craft(Level level, BlockPos pos) {
        recipes.find(recipeInput, level).ifPresent(loaded -> {
            ItemStack result = loaded.recipe().result();
            if (loaded.recipe().isStep1()) {
                invItemStackHandler.extractItem(WORKPIECE_SLOT, 1, false);
                for (int slot = GRID_START; slot < SLOTS; slot++) {
                    invItemStackHandler.setStackInSlot(slot, new ItemStack(result.getItem()));
                }
            } else if (invItemStackHandler.getStackInSlot(RESULT_SLOT).isEmpty()) {
                invItemStackHandler.extractItem(CATALYST_SLOT, 1, false);
                for (int slot = GRID_START; slot < SLOTS; slot++) {
                    invItemStackHandler.extractItem(slot, 1, false);
                }
                invItemStackHandler.setStackInSlot(RESULT_SLOT, result.copy());
                level.playSound(null, pos, MachineSounds.MILLING_MACHINE_FINISH.get(), SoundSource.BLOCKS, 0.5F, 1F);
            }
            inventoryChanged();
        });
    }

    boolean isWorkPlaceEmpty() {
        for (int slot = GRID_START; slot < SLOTS; slot++) {
            if (!invItemStackHandler.getStackInSlot(slot).isEmpty()) {
                return false;
            }
        }
        return true;
    }
}
