package com.tonywww.dustandash.platform.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
//? if forge {
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraftforge.network.NetworkHooks;
//?} else {
/*import net.minecraft.network.syncher.SynchedEntityData;
*///?}
//? if >=26.1 {
/*import com.mojang.serialization.MapCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
*///?}

/** Base of the mod's own entities: synched data and saving behind the same signatures on every node. */
public abstract class PlatformEntity extends Entity {
    protected PlatformEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    /** Declares every synched value with its initial one. */
    protected abstract void defineData(PlatformEntityData data);

    /** Reads what {@link #saveData} wrote. */
    protected abstract void loadData(CompoundTag tag);

    protected abstract void saveData(CompoundTag tag);

    //? if forge {
    @Override
    protected void defineSynchedData() {
        defineData(new PlatformEntityData(entityData));
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
    //?} else {
    /*@Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        defineData(new PlatformEntityData(builder));
    }
    *///?}

    //? if >=26.1 {
    /*private static final MapCodec<CompoundTag> WHOLE_TAG = MapCodec.assumeMapUnsafe(CompoundTag.CODEC);

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        loadData(input.read(WHOLE_TAG).orElseGet(CompoundTag::new));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        CompoundTag tag = new CompoundTag();
        saveData(tag);
        output.store(WHOLE_TAG, tag);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (!isInvulnerableToBase(source)) {
            markHurt();
        }
        return false;
    }
    *///?} else {
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        loadData(tag);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        saveData(tag);
    }
    //?}
}
