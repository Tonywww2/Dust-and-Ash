package com.tonywww.dustandash.platform.machine;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
//? if forge {
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.eventbus.api.IEventBus;
//?} else {
/*import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
*///?}
//? if >=26.1 {
/*import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
*///?}

/**
 * Item and energy access between machines and their neighbours. Machines answer {@link PlatformBlockEntity#getCapability}
 * with the interfaces of this package; Forge asks the block entity itself, NeoForge gets a provider per block entity type,
 * and from 26.1 on the interfaces are adapted to the transactional transfer API.
 */
public final class PlatformCapabilities {
    public static final PlatformCapability<IItemHandler> ITEM_HANDLER = new PlatformCapability<>();
    public static final PlatformCapability<IEnergyStorage> ENERGY = new PlatformCapability<>();
    private static final List<Supplier<? extends BlockEntityType<? extends PlatformBlockEntity>>> ITEM_TYPES = new ArrayList<>();
    private static final List<Supplier<? extends BlockEntityType<? extends PlatformBlockEntity>>> ENERGY_TYPES = new ArrayList<>();

    private PlatformCapabilities() {
    }

    /** Offers the item slots of {@code type} to neighbours. Call while the mod is constructed. */
    public static void exposeItems(Supplier<? extends BlockEntityType<? extends PlatformBlockEntity>> type) {
        ITEM_TYPES.add(type);
    }

    /** Offers the energy of {@code type} to neighbours. Call while the mod is constructed. */
    public static void exposeEnergy(Supplier<? extends BlockEntityType<? extends PlatformBlockEntity>> type) {
        ENERGY_TYPES.add(type);
    }

    //? if forge {
    /** Forge asks {@link PlatformBlockEntity}; nothing to register. Called by the loader entrypoint. */
    public static void bind(IEventBus modBus) {
    }

    /** The item slots a block entity offers on {@code side}. */
    public static PlatformOptional<IItemHandler> items(BlockEntity entity, Direction side) {
        return PlatformOptional.of(() -> entity.getCapability(ForgeCapabilities.ITEM_HANDLER, side).resolve().map(IItemHandler::wrap).orElse(null));
    }
    //?} else {
    /*public static void bind(IEventBus modBus) {
        modBus.addListener(PlatformCapabilities::register);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void register(RegisterCapabilitiesEvent event) {
        ITEM_TYPES.forEach(type -> registerItems(event, (BlockEntityType) type.get()));
        ENERGY_TYPES.forEach(type -> registerEnergy(event, (BlockEntityType) type.get()));
    }
    *///?}

    //? if neoforge && <26.1 {
    /*private static <T extends PlatformBlockEntity> void registerItems(RegisterCapabilitiesEvent event, BlockEntityType<T> type) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, type, (entity, side) -> entity.getCapability(ITEM_HANDLER, side).orElse(null));
    }

    private static <T extends PlatformBlockEntity> void registerEnergy(RegisterCapabilitiesEvent event, BlockEntityType<T> type) {
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, type, (entity, side) -> entity.getCapability(ENERGY, side).orElse(null));
    }

    public static PlatformOptional<IItemHandler> items(BlockEntity entity, Direction side) {
        return PlatformOptional.of(() -> {
            if (entity.getLevel() == null) {
                return null;
            }
            var handler = entity.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, entity.getBlockPos(), side);
            return handler == null ? null : IItemHandler.wrap(handler);
        });
    }
    *///?}

    //? if <26.1 {
    /** The energy a block entity offers on {@code side}. */
    public static PlatformOptional<IEnergyStorage> energy(BlockEntity entity, Direction side) {
        //? if forge {
        var storage = entity.getCapability(ForgeCapabilities.ENERGY, side).orElse(null);
        //?} else {
        /*var storage = entity.getLevel() == null ? null : entity.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, entity.getBlockPos(), side);
        *///?}
        if (storage == null) {
            return PlatformOptional.empty();
        }
        return PlatformOptional.of(() -> new IEnergyStorage() {
            @Override public int receiveEnergy(int amount, boolean simulate) { return storage.receiveEnergy(amount, simulate); }
            @Override public int extractEnergy(int amount, boolean simulate) { return storage.extractEnergy(amount, simulate); }
            @Override public int getEnergyStored() { return storage.getEnergyStored(); }
            @Override public int getMaxEnergyStored() { return storage.getMaxEnergyStored(); }
            @Override public boolean canExtract() { return storage.canExtract(); }
            @Override public boolean canReceive() { return storage.canReceive(); }
        });
    }
    //?} else {
    /*private static <T extends PlatformBlockEntity> void registerItems(RegisterCapabilitiesEvent event, BlockEntityType<T> type) {
        event.registerBlockEntity(Capabilities.Item.BLOCK, type, (entity, side) -> {
            IItemHandler handler = entity.getCapability(ITEM_HANDLER, side).orElse(null);
            return handler == null ? null : new ItemResources(handler);
        });
    }

    private static <T extends PlatformBlockEntity> void registerEnergy(RegisterCapabilitiesEvent event, BlockEntityType<T> type) {
        event.registerBlockEntity(Capabilities.Energy.BLOCK, type, (entity, side) -> {
            IEnergyStorage storage = entity.getCapability(ENERGY, side).orElse(null);
            return storage == null ? null : new EnergyResource(storage);
        });
    }

    public static PlatformOptional<IItemHandler> items(BlockEntity entity, Direction side) {
        return PlatformOptional.of(() -> {
            if (entity.getLevel() == null) {
                return null;
            }
            var handler = entity.getLevel().getCapability(Capabilities.Item.BLOCK, entity.getBlockPos(), side);
            return handler == null ? null : IItemHandler.wrap(handler);
        });
    }

    public static PlatformOptional<IEnergyStorage> energy(BlockEntity entity, Direction side) {
        var handler = entity.getLevel() == null ? null : entity.getLevel().getCapability(Capabilities.Energy.BLOCK, entity.getBlockPos(), side);
        if (handler == null) {
            return PlatformOptional.empty();
        }
        return PlatformOptional.of(() -> new IEnergyStorage() {
            @Override public int receiveEnergy(int amount, boolean simulate) {
                try (Transaction transaction = Transaction.openRoot()) {
                    int moved = handler.insert(amount, transaction);
                    if (!simulate) {
                        transaction.commit();
                    }
                    return moved;
                }
            }
            @Override public int extractEnergy(int amount, boolean simulate) {
                try (Transaction transaction = Transaction.openRoot()) {
                    int moved = handler.extract(amount, transaction);
                    if (!simulate) {
                        transaction.commit();
                    }
                    return moved;
                }
            }
            @Override public int getEnergyStored() { return handler.getAmountAsInt(); }
            @Override public int getMaxEnergyStored() { return handler.getCapacityAsInt(); }
            @Override public boolean canExtract() { return true; }
            @Override public boolean canReceive() { return true; }
        });
    }

    /^* A machine's slots for the transfer API. Each changed slot is journaled and put back when a transaction is aborted. ^/
    private static final class ItemResources implements ResourceHandler<ItemResource> {
        private final IItemHandler handler;
        private final SlotJournal[] journals;

        private ItemResources(IItemHandler handler) {
            this.handler = handler;
            this.journals = new SlotJournal[handler.getSlots()];
        }

        private void snapshot(int slot, TransactionContext transaction) {
            if (journals[slot] == null) {
                journals[slot] = new SlotJournal(handler, slot);
            }
            journals[slot].updateSnapshots(transaction);
        }

        @Override public int size() { return handler.getSlots(); }
        @Override public ItemResource getResource(int slot) { return ItemResource.of(handler.getStackInSlot(slot)); }
        @Override public long getAmountAsLong(int slot) { return handler.getStackInSlot(slot).getCount(); }

        @Override
        public long getCapacityAsLong(int slot, ItemResource resource) {
            int limit = handler.getSlotLimit(slot);
            return resource.isEmpty() ? limit : Math.min(limit, resource.getMaxStackSize());
        }

        @Override
        public boolean isValid(int slot, ItemResource resource) {
            return !resource.isEmpty() && handler.isItemValid(slot, resource.toStack());
        }

        @Override
        public int insert(int slot, ItemResource resource, int amount, TransactionContext transaction) {
            TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
            ItemStack offered = resource.toStack(amount);
            int accepted = amount - handler.insertItem(slot, offered, true).getCount();
            if (accepted > 0) {
                snapshot(slot, transaction);
                handler.insertItem(slot, offered, false);
            }
            return Math.max(0, accepted);
        }

        @Override
        public int extract(int slot, ItemResource resource, int amount, TransactionContext transaction) {
            TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
            if (!resource.matches(handler.getStackInSlot(slot))) {
                return 0;
            }
            int available = handler.extractItem(slot, amount, true).getCount();
            if (available > 0) {
                snapshot(slot, transaction);
                handler.extractItem(slot, available, false);
            }
            return available;
        }
    }

    private static final class SlotJournal extends SnapshotJournal<ItemStack> {
        private final IItemHandler handler;
        private final int slot;

        private SlotJournal(IItemHandler handler, int slot) {
            this.handler = handler;
            this.slot = slot;
        }

        @Override protected ItemStack createSnapshot() { return handler.getStackInSlot(slot).copy(); }
        @Override protected void revertToSnapshot(ItemStack snapshot) { handler.restoreStack(slot, snapshot); }
    }

    /^* A machine's energy for the transfer API. ^/
    private static final class EnergyResource extends SnapshotJournal<Integer> implements EnergyHandler {
        private final IEnergyStorage storage;

        private EnergyResource(IEnergyStorage storage) {
            this.storage = storage;
        }

        @Override protected Integer createSnapshot() { return storage.getEnergyStored(); }
        @Override protected void revertToSnapshot(Integer snapshot) { storage.restoreEnergy(snapshot); }
        @Override public long getAmountAsLong() { return storage.getEnergyStored(); }
        @Override public long getCapacityAsLong() { return storage.getMaxEnergyStored(); }

        @Override
        public int insert(int amount, TransactionContext transaction) {
            TransferPreconditions.checkNonNegative(amount);
            int accepted = storage.canReceive() ? storage.receiveEnergy(amount, true) : 0;
            if (accepted > 0) {
                updateSnapshots(transaction);
                storage.receiveEnergy(accepted, false);
            }
            return accepted;
        }

        @Override
        public int extract(int amount, TransactionContext transaction) {
            TransferPreconditions.checkNonNegative(amount);
            int available = storage.canExtract() ? storage.extractEnergy(amount, true) : 0;
            if (available > 0) {
                updateSnapshots(transaction);
                storage.extractEnergy(available, false);
            }
            return available;
        }
    }
    *///?}
}
