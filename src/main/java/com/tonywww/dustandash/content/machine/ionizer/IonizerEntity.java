package com.tonywww.dustandash.content.machine.ionizer;

import com.tonywww.dustandash.content.machine.MachineBlockEntities;
import com.tonywww.dustandash.content.machine.MachineConfig;
import com.tonywww.dustandash.content.machine.MachineSounds;
import com.tonywww.dustandash.content.material.MaterialItems;
import com.tonywww.dustandash.core.machine.DroppableInventory;
import com.tonywww.dustandash.core.machine.ItemHandlerContainerView;
import com.tonywww.dustandash.core.machine.RestrictedItemHandler;
import com.tonywww.dustandash.core.machine.SyncedBlockEntity;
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
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;

/** Slot 0 takes electrons, 1 the material, 2 a container, 3 dust, and slots 4 and 5 the electrodes. */
public class IonizerEntity extends SyncedBlockEntity implements MenuProvider, DroppableInventory {
    static final int FIRST_ELECTRODE = 4;
    static final int SECOND_ELECTRODE = 5;
    private static final int POWER_SLOT = 0;
    private static final int SLOTS = 6;
    private static final int IDLE = -1;

    public final ItemStackHandler invItemStackHandler = new ItemStackHandler(SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            inventoryChanged();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.is(MaterialItems.ELECTRON.get()) == (slot == POWER_SLOT);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot >= FIRST_ELECTRODE ? 3 : 64;
        }
    };
    private final ManagedCapability<ItemStackHandler> handler = managedCapability(() -> invItemStackHandler);
    private final ManagedCapability<RestrictedItemHandler> electrodeHandler = managedCapability(
        () -> new RestrictedItemHandler(invItemStackHandler, slot -> slot >= FIRST_ELECTRODE, slot -> false));
    private final ManagedCapability<RestrictedItemHandler> inputHandler = managedCapability(
        () -> new RestrictedItemHandler(invItemStackHandler, slot -> slot < FIRST_ELECTRODE, slot -> false));
    private final Container recipeInput = new ItemHandlerContainerView(invItemStackHandler);
    private final PlatformRecipes.Finder<IonizerRecipe> recipes = IonizerRecipe.KIND.finder();

    private float currentProgression = IDLE;
    private int targetProgression;
    private boolean isBelowAvailable = true;
    /** What runs at the moment, or {@code null}. */
    private PlatformRecipes.Loaded<IonizerRecipe> running;

    protected final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> (int) currentProgression;
                case 1 -> targetProgression;
                case 2 -> isBelowAvailable ? 1 : 0;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> currentProgression = value;
                case 1 -> targetProgression = value;
                case 2 -> isBelowAvailable = value > 0;
                default -> {
                }
            }
        }

        @Override
        public int getCount() {
            return 3;
        }
    };

    public IonizerEntity(BlockPos pos, BlockState state) {
        super(MachineBlockEntities.IONIZER_ENTITY.get(), pos, state);
    }

    @Override
    protected void loadData(CompoundTag tag) {
        invItemStackHandler.deserializeNBT(PlatformNbt.getCompound(tag, "inv"));
    }

    @Override
    protected void saveData(CompoundTag tag) {
        tag.put("inv", invItemStackHandler.serializeNBT());
    }

    /** Neighbours put electrodes in from above and everything else from the sides; they take nothing out. */
    @Override
    public <T> PlatformOptional<T> getCapability(PlatformCapability<T> capability, Direction side) {
        if (!isRemoved() && capability == PlatformCapabilities.ITEM_HANDLER) {
            if (side == null) {
                return handler.get().cast();
            }
            if (side == Direction.UP) {
                return electrodeHandler.get().cast();
            }
            if (side != Direction.DOWN) {
                return inputHandler.get().cast();
            }
        }
        return super.getCapability(capability, side);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("screen.dustandash.ionizer");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new IonizerContainerMenu(id, playerInventory, this, dataAccess);
    }

    @Override
    public ItemStackHandler getInventory() {
        return invItemStackHandler;
    }

    static void tick(Level level, BlockPos pos, BlockState state, IonizerEntity ionizer) {
        BlockState below = level.getBlockState(pos.below());
        ionizer.isBelowAvailable = !below.is(Blocks.AIR);
        ionizer.craft(level, pos, below);
    }

    private void craft(Level level, BlockPos pos, BlockState below) {
        Optional<PlatformRecipes.Loaded<IonizerRecipe>> found = recipes.find(recipeInput, level);
        // Of a liquid only the full block counts.
        boolean fullBlock = !(below.getBlock() instanceof LiquidBlock) || below.getValue(LiquidBlock.LEVEL) == 0;
        if (found.isEmpty() || !fullBlock || !below.is(found.get().recipe().inputBlock())) {
            currentProgression = IDLE;
            targetProgression = 0;
            running = null;
            return;
        }
        if (running == null || !running.id().equals(found.get().id())) {
            running = found.get();
            currentProgression = 1;
            targetProgression = running.recipe().tick();
        } else if (currentProgression >= targetProgression) {
            finish(level, pos, running.recipe());
            currentProgression = IDLE;
            running = null;
            level.playSound(null, pos, MachineSounds.IONIZER_FINISH.get(), SoundSource.BLOCKS, 0.5F, 1F);
        } else {
            currentProgression += MachineConfig.MACHINES.ionizerProgressPerTick.get();
        }
        inventoryChanged();
    }

    private void finish(Level level, BlockPos pos, IonizerRecipe recipe) {
        invItemStackHandler.extractItem(POWER_SLOT, recipe.powerCost(), false);
        for (int slot = 1; slot < FIRST_ELECTRODE; slot++) {
            invItemStackHandler.extractItem(slot, 1, false);
        }
        if (recipe.costElectrodes()) {
            invItemStackHandler.extractItem(FIRST_ELECTRODE, 1, false);
            invItemStackHandler.extractItem(SECOND_ELECTRODE, 1, false);
        }
        level.setBlock(pos.below(), recipe.outputBlock().defaultBlockState(), 2);
        level.updateNeighborsAt(pos.below(), recipe.outputBlock());
        for (ItemStack result : recipe.results()) {
            if (!result.isEmpty()) {
                level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5F, pos.getY() - 0.5F, pos.getZ() + 0.5F, result.copy()));
            }
        }
    }
}
