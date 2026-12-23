package com.tonywww.dustandash.content.machine.integrated;

import com.tonywww.dustandash.content.machine.MachineBlockEntities;
import com.tonywww.dustandash.content.machine.MachineBlocks;
import com.tonywww.dustandash.content.material.ModTags;
import com.tonywww.dustandash.core.machine.BasicMachineEntity;
import com.tonywww.dustandash.core.machine.DroppableInventory;
import com.tonywww.dustandash.core.machine.ItemHandlerContainerView;
import com.tonywww.dustandash.platform.data.PlatformNbt;
import com.tonywww.dustandash.platform.entity.PlatformGeometry;
import com.tonywww.dustandash.platform.level.PlatformSounds;
import com.tonywww.dustandash.platform.machine.ItemStackHandler;
import com.tonywww.dustandash.platform.machine.PlatformCapabilities;
import com.tonywww.dustandash.platform.machine.PlatformCapability;
import com.tonywww.dustandash.platform.machine.PlatformOptional;
import com.tonywww.dustandash.platform.recipe.PlatformRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.stream.Stream;

/** Eight slots for one item each. It also picks up crafting material that lies around, unless it has a redstone signal. */
public class IntegratedBlockEntity extends BasicMachineEntity implements MenuProvider, DroppableInventory {
    private static final int SEARCH_RADIUS = 1;

    public final ItemStackHandler itemStackHandler = new ItemStackHandler(IntegratedBlockRecipe.MAX_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            inventoryChanged();
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }
    };
    private final ManagedCapability<ItemStackHandler> handler = managedCapability(() -> itemStackHandler);
    private final Container recipeInput = new ItemHandlerContainerView(itemStackHandler);
    private final PlatformRecipes.Finder<IntegratedBlockRecipe> recipes = IntegratedBlockRecipe.KIND.finder();

    private int currentLevel;
    private boolean isBeaconOn;

    protected final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> currentLevel;
                case 1 -> isBeaconOn ? 1 : 0;
                default -> -1;
            };
        }

        @Override
        public void set(int index, int value) {
            if (index == 0) {
                currentLevel = value;
            } else if (index == 1) {
                isBeaconOn = value == 1;
            }
        }

        @Override
        public int getCount() {
            return 2;
        }
    };

    public IntegratedBlockEntity(BlockPos pos, BlockState state) {
        super(MachineBlockEntities.INTEGRATED_BLOCK_ENTITY.get(), pos, state);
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
    public <T> PlatformOptional<T> getCapability(PlatformCapability<T> capability, Direction side) {
        if (!isRemoved() && capability == PlatformCapabilities.ITEM_HANDLER && (side == null || side == Direction.DOWN)) {
            return handler.get().cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public ItemStackHandler getInventory() {
        return itemStackHandler;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("screen.dustandash.integrated_block");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new IntegratedBlockContainerMenu(id, playerInventory, this, dataAccess);
    }

    /** The highest complete frame: 1 on the four sides, 2 on the corners as well, 3 two blocks away from the sides as well. */
    public static int getStructureLevel(Level level, BlockPos pos) {
        if (!isFrame(level, MachineBlocks.INTEGRATED_FRAME_1.get(), pos.north(), pos.east(), pos.south(), pos.west())) {
            return 0;
        }
        if (!isFrame(level, MachineBlocks.INTEGRATED_FRAME_2.get(),
                pos.north().east(), pos.north().west(), pos.south().east(), pos.south().west())) {
            return 1;
        }
        return isFrame(level, MachineBlocks.INTEGRATED_FRAME_3.get(), pos.north(2), pos.east(2), pos.south(2), pos.west(2)) ? 3 : 2;
    }

    private static boolean isFrame(Level level, Block frame, BlockPos... positions) {
        return Stream.of(positions).allMatch(pos -> level.getBlockState(pos).is(frame));
    }

    static void tick(Level level, BlockPos pos, BlockState state, IntegratedBlockEntity block) {
        if (!block.advanceWorkCycle(1)) {
            return;
        }
        block.currentLevel = getStructureLevel(level, pos);
        block.isBeaconOn = level.getBlockEntity(pos.below(2)) instanceof BeaconBlockEntity;
        block.craft(level, pos);
        if (!level.hasNeighborSignal(pos)) {
            block.collect(level, pos);
        }
        block.resetWorkCycle();
    }

    /** Puts one item of each stack around the block into each empty slot, as far as they last. */
    private void collect(Level level, BlockPos pos) {
        AABB area = PlatformGeometry.box(pos.offset(-SEARCH_RADIUS, -1, -SEARCH_RADIUS),
            pos.offset(1 + SEARCH_RADIUS, 1 + SEARCH_RADIUS, 1 + SEARCH_RADIUS));
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, area,
                item -> item.isAlive() && item.getItem().is(ModTags.Items.CRAFT_MATERIAL))) {
            for (int slot = 0; slot < itemStackHandler.getSlots() && !item.getItem().isEmpty(); slot++) {
                if (itemStackHandler.getStackInSlot(slot).isEmpty()) {
                    itemStackHandler.insertItem(slot, item.getItem().copy(), false);
                    item.getItem().shrink(1);
                    level.playSound(null, pos, PlatformSounds.CHICKEN_HURT, SoundSource.BLOCKS, 0.25F, 1F);
                }
            }
        }
    }

    /** Drops the result on top, twice with a beacon two blocks below. */
    private void craft(Level level, BlockPos pos) {
        recipes.find(recipeInput, level).ifPresent(loaded -> {
            IntegratedBlockRecipe recipe = loaded.recipe();
            if (currentLevel >= recipe.level()) {
                for (int slot = 0; slot < itemStackHandler.getSlots(); slot++) {
                    itemStackHandler.extractItem(slot, 1, false);
                }
                playSound(level);
                ItemStack result = recipe.result();
                level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5D, pos.getY() + 1D, pos.getZ() + 0.5D, result.copy()));
                if (isBeaconOn) {
                    level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5D, pos.getY() + 1D, pos.getZ() + 0.5D, result.copy(), 0D, 0D, 0D));
                }
            }
            inventoryChanged();
        });
    }

    private void playSound(Level level) {
        SoundEvent sound = switch (currentLevel) {
            case 1 -> SoundEvents.ANVIL_USE;
            case 2 -> SoundEvents.ANVIL_LAND;
            case 3 -> SoundEvents.IRON_DOOR_OPEN;
            default -> SoundEvents.CHICKEN_EGG;
        };
        level.playSound(null, getBlockPos(), sound, SoundSource.BLOCKS, 0.5F, 0.5F);
    }
}
