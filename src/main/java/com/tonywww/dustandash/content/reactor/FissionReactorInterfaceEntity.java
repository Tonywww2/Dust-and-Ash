package com.tonywww.dustandash.content.reactor;

import com.tonywww.dustandash.content.reactor.item.FissionReactorCoolingUnit;
import com.tonywww.dustandash.content.reactor.item.FissionReactorFuelUnit;
import com.tonywww.dustandash.core.machine.DroppableInventory;
import com.tonywww.dustandash.core.machine.SyncedBlockEntity;
import com.tonywww.dustandash.platform.data.PlatformNbt;
import com.tonywww.dustandash.platform.machine.ItemStackHandler;
import com.tonywww.dustandash.platform.machine.PlatformCapabilities;
import com.tonywww.dustandash.platform.machine.PlatformCapability;
import com.tonywww.dustandash.platform.machine.PlatformOptional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Fuel and coolant go in; the output slots collect the empty containers. */
public class FissionReactorInterfaceEntity extends SyncedBlockEntity implements MenuProvider, DroppableInventory {
    public static final int FUEL_INPUT_SLOT = 0;
    public static final int COOLING_INPUT_SLOT = 1;
    public static final int FUEL_OUTPUT_SLOT = 2;
    public static final int COOLING_OUTPUT_SLOT = 3;
    public static final int SLOT_COUNT = 4;

    public final ItemStackHandler itemStackHandler = new ItemStackHandler(SLOT_COUNT) {
        @Override
        protected void onContentsChanged(int slot) {
            inventoryChanged();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == FUEL_INPUT_SLOT && stack.getItem() instanceof FissionReactorFuelUnit
                || slot == COOLING_INPUT_SLOT && stack.getItem() instanceof FissionReactorCoolingUnit;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }
    };
    private final ManagedCapability<ItemStackHandler> handler = managedCapability(() -> itemStackHandler);

    public FissionReactorInterfaceEntity(BlockPos pos, BlockState state) {
        super(ReactorBlockEntities.FISSION_REACTOR_INTERFACE_ENTITY.get(), pos, state);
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
        return Component.translatable("screen.dustandash.fission_reactor_interface");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new FissionReactorInterfaceContainerMenu(id, playerInventory, this);
    }

    @Override
    public ItemStackHandler getInventory() {
        return itemStackHandler;
    }
}
