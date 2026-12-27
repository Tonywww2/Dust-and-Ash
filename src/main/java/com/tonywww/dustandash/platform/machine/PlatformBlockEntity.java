package com.tonywww.dustandash.platform.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
//? if forge {
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
//?} else {
/*import com.tonywww.dustandash.platform.data.PlatformRegistryAccess;
*///?}
//? if neoforge && <26.4 {
/*import net.minecraft.core.HolderLookup.Provider;
*///?}
//? if >=26.4 {
/*import net.minecraft.core.HolderGetter.Provider;
*///?}
//? if >=26.1 {
/*import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
*///?}

/**
 * Base of the mod's block entities: saving, client sync and capabilities behind signatures that are the same on every
 * node. Subclasses override {@link #loadData} and {@link #saveData}; the keys they use are what worlds hold.
 */
public class PlatformBlockEntity extends BlockEntity {
    private final List<ManagedCapability<?>> managedCapabilities = new ArrayList<>();

    public PlatformBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    protected final <T> ManagedCapability<T> managedCapability(Supplier<T> supplier) {
        ManagedCapability<T> capability = new ManagedCapability<>(supplier);
        this.managedCapabilities.add(capability);
        return capability;
    }

    /** What the machine itself can reach: the capability without a side. */
    public <T> PlatformOptional<T> getCapability(PlatformCapability<T> capability) {
        return getCapability(capability, null);
    }

    /** What the machine offers on {@code side}, or without restriction when {@code side} is {@code null}. */
    public <T> PlatformOptional<T> getCapability(PlatformCapability<T> capability, Direction side) {
        return PlatformOptional.empty();
    }

    /** Reads what {@link #saveData} wrote; also receives the sync packets on the client. */
    protected void loadData(CompoundTag tag) {
    }

    /** Writes everything a world needs to keep; clients that see the block receive the same data. */
    protected void saveData(CompoundTag tag) {
    }

    //? if forge {
    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
        if (capability == ForgeCapabilities.ITEM_HANDLER) {
            return getCapability(PlatformCapabilities.ITEM_HANDLER, side).nativeOptional().cast();
        }
        if (capability == ForgeCapabilities.ENERGY) {
            return getCapability(PlatformCapabilities.ENERGY, side).nativeOptional().cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        managedCapabilities.forEach(ManagedCapability::invalidate);
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        managedCapabilities.forEach(ManagedCapability::revive);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        loadData(tag);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        saveData(tag);
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet) {
        // A packet with nothing in it arrives without a tag.
        CompoundTag tag = packet.getTag();
        load(tag == null ? new CompoundTag() : tag);
    }
    //?}

    //? if neoforge && <26.1 {
    /*@Override
    public void loadAdditional(CompoundTag tag, Provider registries) {
        super.loadAdditional(tag, registries);
        PlatformRegistryAccess.with(registries, () -> loadData(tag));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, Provider registries) {
        super.saveAdditional(tag, registries);
        PlatformRegistryAccess.with(registries, () -> saveData(tag));
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet, Provider registries) {
        PlatformRegistryAccess.with(registries, () -> loadData(packet.getTag()));
    }
    *///?}

    //? if >=26.1 {
    /*private static final MapCodec<CompoundTag> WHOLE_TAG = MapCodec.assumeMapUnsafe(CompoundTag.CODEC);

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        CompoundTag tag = input.read(WHOLE_TAG).orElseGet(CompoundTag::new);
        PlatformRegistryAccess.with(input.lookup(), () -> loadData(tag));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        CompoundTag tag = new CompoundTag();
        if (level == null) {
            saveData(tag);
        } else {
            PlatformRegistryAccess.with(level.registryAccess(), () -> saveData(tag));
        }
        output.store(WHOLE_TAG, tag);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null && state.getBlock() instanceof PlatformMachineBlock block) {
            block.onMachineRemoved(level, pos);
        }
    }
    *///?}

    //? if neoforge {
    /*@Override
    public CompoundTag getUpdateTag(Provider registries) {
        return saveWithoutMetadata(registries);
    }
    *///?}

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public void inventoryChanged() {
        setChanged();
    }

    /** Marks the machine for saving and sends its data to the players who see it. */
    public void syncToClient() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    protected static final class ManagedCapability<T> {
        private final Supplier<T> supplier;
        private PlatformOptional<T> optional;

        private ManagedCapability(Supplier<T> supplier) {
            this.supplier = supplier;
            this.optional = createOptional();
        }

        public PlatformOptional<T> get() {
            return this.optional;
        }

        private PlatformOptional<T> createOptional() {
            return PlatformOptional.of(this.supplier);
        }

        private void invalidate() {
            this.optional.invalidate();
        }

        private void revive() {
            this.optional = createOptional();
        }
    }
}
