package com.tonywww.dustandash.content.machine.centrifuge;

import com.tonywww.dustandash.content.machine.MachineBlockEntities;
import com.tonywww.dustandash.content.machine.MachineConfig;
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
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** Slot 0 takes the material, slot 1 the catalyst, and slots 2 to 9 hold the results. */
public class CentrifugeEntity extends BasicMachineEntity implements MenuProvider, DroppableInventory {
    private static final int INPUT_SLOTS = 2;
    private static final int SLOTS = INPUT_SLOTS + CentrifugeRecipe.OUTPUT_SLOTS;
    private static final int IDLE = -1;

    public final ItemStackHandler invItemStackHandler = new ItemStackHandler(SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            inventoryChanged();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot < INPUT_SLOTS && stack.is(ModTags.Items.CENTRIFUGE_CATALYST) == (slot == 1);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }
    };
    private final ManagedCapability<ItemStackHandler> handler = managedCapability(() -> invItemStackHandler);
    private final ManagedCapability<RestrictedItemHandler> inputHandler = managedCapability(
        () -> new RestrictedItemHandler(invItemStackHandler, slot -> slot < INPUT_SLOTS, slot -> false));
    private final ManagedCapability<RestrictedItemHandler> outputHandler = managedCapability(
        () -> new RestrictedItemHandler(invItemStackHandler, slot -> false, slot -> slot >= INPUT_SLOTS));
    private final Container recipeInput = new ItemHandlerContainerView(invItemStackHandler);
    private final PlatformRecipes.Finder<CentrifugeRecipe> recipes = CentrifugeRecipe.KIND.finder();

    private int currentProgression = IDLE;
    private int targetProgression;
    /** The material and the catalyst that the running recipe has taken. */
    private final ItemStackHandler runningInput = new ItemStackHandler(INPUT_SLOTS);
    private final ItemStackHandler nextOutput = new ItemStackHandler(CentrifugeRecipe.OUTPUT_SLOTS);

    protected final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> currentProgression;
                case 1 -> targetProgression;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            if (index == 0) {
                currentProgression = value;
            } else if (index == 1) {
                targetProgression = value;
            }
        }

        @Override
        public int getCount() {
            return 2;
        }
    };

    public CentrifugeEntity(BlockPos pos, BlockState state) {
        super(MachineBlockEntities.CENTRIFUGE_ENTITY.get(), pos, state);
    }

    @Override
    protected void loadData(CompoundTag tag) {
        invItemStackHandler.deserializeNBT(PlatformNbt.getCompound(tag, "inv"));
        int progress = PlatformNbt.getInt(tag, "progress");
        currentProgression = progress > 0 ? progress : IDLE;
        targetProgression = PlatformNbt.getInt(tag, "targetProgress");
        runningInput.deserializeNBT(PlatformNbt.getCompound(tag, "runningInput"));
        nextOutput.deserializeNBT(PlatformNbt.getCompound(tag, "nextOutput"));
    }

    @Override
    protected void saveData(CompoundTag tag) {
        tag.put("inv", invItemStackHandler.serializeNBT());
        if (isRunning()) {
            tag.putInt("progress", currentProgression);
            tag.putInt("targetProgress", targetProgression);
            tag.put("runningInput", runningInput.serializeNBT());
            tag.put("nextOutput", nextOutput.serializeNBT());
        }
    }

    /** Neighbours fill it from above and empty it from below. */
    @Override
    public <T> PlatformOptional<T> getCapability(PlatformCapability<T> capability, Direction side) {
        if (!isRemoved() && capability == PlatformCapabilities.ITEM_HANDLER) {
            if (side == null) {
                return handler.get().cast();
            }
            if (side == Direction.UP) {
                return inputHandler.get().cast();
            }
            if (side == Direction.DOWN) {
                return outputHandler.get().cast();
            }
        }
        return super.getCapability(capability, side);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("screen.dustandash.centrifuge");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new CentrifugeContainerMenu(id, playerInventory, this, dataAccess);
    }

    @Override
    public ItemStackHandler getInventory() {
        return invItemStackHandler;
    }

    /** A centrifuge that is removed while it works gives back what the recipe has taken. */
    @Override
    public NonNullList<ItemStack> getDroppableInventory() {
        NonNullList<ItemStack> drops = DroppableInventory.super.getDroppableInventory();
        for (int slot = 0; slot < runningInput.getSlots(); slot++) {
            drops.add(runningInput.getStackInSlot(slot));
        }
        return drops;
    }

    static void tick(Level level, BlockPos pos, BlockState state, CentrifugeEntity centrifuge) {
        int progress = MachineConfig.MACHINES.centrifugeProgressPerTick.get();
        if (centrifuge.advanceWorkCycle(progress)) {
            if (centrifuge.isReadyForNext()) {
                centrifuge.craft(level);
            }
            centrifuge.resetWorkCycle();
        }
        centrifuge.advance(level, pos, progress);
    }

    private void advance(Level level, BlockPos pos, int progress) {
        if (isRunning()) {
            currentProgression += progress;
            // The world has to save the progress, too.
            inventoryChanged();
        }
        if (currentProgression > targetProgression) {
            currentProgression = IDLE;
            targetProgression = 0;
            setOutput(level, pos);
        }
    }

    private boolean isRunning() {
        return currentProgression > 0;
    }

    /** Nothing is running and all results have been taken out. */
    private boolean isReadyForNext() {
        if (isRunning()) {
            return false;
        }
        for (int slot = INPUT_SLOTS; slot < SLOTS; slot++) {
            if (!invItemStackHandler.getStackInSlot(slot).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private void craft(Level level) {
        recipes.find(recipeInput, level).ifPresent(loaded -> {
            CentrifugeRecipe recipe = loaded.recipe();
            for (int slot = 0; slot < INPUT_SLOTS; slot++) {
                runningInput.setStackInSlot(slot, invItemStackHandler.extractItem(slot, 1, false));
            }
            List<ItemStack> results = recipe.results();
            for (int index = 0; index < results.size(); index++) {
                nextOutput.setStackInSlot(index, results.get(index).copy());
            }
            currentProgression = 1;
            targetProgression = getAcceleratedDuration(recipe.tick());
            inventoryChanged();
        });
    }

    private void setOutput(Level level, BlockPos pos) {
        for (int index = 0; index < nextOutput.getSlots(); index++) {
            ItemStack result = nextOutput.getStackInSlot(index);
            if (!result.isEmpty()) {
                invItemStackHandler.setStackInSlot(INPUT_SLOTS + index, result);
                nextOutput.setStackInSlot(index, ItemStack.EMPTY);
            }
        }
        for (int slot = 0; slot < runningInput.getSlots(); slot++) {
            runningInput.setStackInSlot(slot, ItemStack.EMPTY);
        }
        level.playSound(null, pos, MachineSounds.CENTRIFUGE_FINISH.get(), SoundSource.BLOCKS, 0.5F, 1F);
        inventoryChanged();
    }

    /** How long a recipe takes with the best accelerator on the six loaded neighbours. Accelerators never stack. */
    public int getAcceleratedDuration(int recipeTicks) {
        int durationPercent = 100;
        if (level != null) {
            for (Direction direction : Direction.values()) {
                BlockPos neighbour = worldPosition.relative(direction);
                if (level.hasChunkAt(neighbour)
                        && level.getBlockState(neighbour).getBlock() instanceof CentrifugeAccelerator accelerator) {
                    durationPercent = Math.min(durationPercent, accelerator.getDurationPercent());
                }
            }
        }
        return shortened(recipeTicks, durationPercent);
    }

    private static int shortened(int recipeTicks, int durationPercent) {
        // Integer ceiling avoids floating-point boundary errors and guarantees at least one tick.
        return (int) Math.max(1L, ((long) recipeTicks * durationPercent + 99L) / 100L);
    }

    /**
     * How many ticks of the game a centrifuge works on a recipe when an accelerator leaves {@code durationPercent} of its
     * duration, 100 without one. {@link Integer#MAX_VALUE} if the configuration has stopped the centrifuges.
     */
    public static int workTicks(int recipeTicks, int durationPercent) {
        int progress = MachineConfig.MACHINES.centrifugeProgressPerTick.get();
        return progress == 0 ? Integer.MAX_VALUE : (int) (((long) shortened(recipeTicks, durationPercent) + progress - 1L) / progress);
    }
}
