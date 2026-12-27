package com.tonywww.dustandash.content.illumiarm.combat;

import com.tonywww.dustandash.api.IllumiarmApi.Wielder;
import com.tonywww.dustandash.content.illumiarm.IllumiarmEntities;
import com.tonywww.dustandash.platform.entity.PlatformEntity;
import com.tonywww.dustandash.platform.entity.PlatformEntityData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** The way of a blade of light, as it is seen for a few ticks. It goes where its owner looked when it began. */
public final class SlashEntity extends PlatformEntity {
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(SlashEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(SlashEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> REACH = SynchedEntityData.defineId(SlashEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> SIDES = SynchedEntityData.defineId(SlashEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(SlashEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> YAW = SynchedEntityData.defineId(SlashEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> PITCH = SynchedEntityData.defineId(SlashEntity.class, EntityDataSerializers.FLOAT);
    private static final int NOBODY = -1;

    /** What the blade does. */
    public enum Kind {
        RIGHT,
        LEFT,
        /** The last swing of a series, from above. */
        LAST,
        THRUST,
        CIRCLE
    }

    public SlashEntity(EntityType<? extends SlashEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    static void show(Wielder wielder, Kind kind, double reach, int sides, int ticks) {
        Player owner = wielder.player();
        SlashEntity slash = new SlashEntity(IllumiarmEntities.SLASH.get(), wielder.level());
        slash.setPos(owner.position());
        slash.entityData.set(OWNER, owner.getId());
        slash.entityData.set(KIND, kind.ordinal());
        slash.entityData.set(REACH, (float) reach);
        slash.entityData.set(SIDES, sides);
        slash.entityData.set(LIFE, Math.max(1, ticks));
        slash.entityData.set(YAW, owner.getYRot());
        slash.entityData.set(PITCH, owner.getXRot());
        wielder.level().addFreshEntity(slash);
    }

    @Override
    protected void defineData(PlatformEntityData data) {
        data.define(OWNER, NOBODY);
        data.define(KIND, 0);
        data.define(REACH, 0F);
        data.define(SIDES, 0);
        data.define(LIFE, 1);
        data.define(YAW, 0F);
        data.define(PITCH, 0F);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && tickCount >= life()) {
            discard();
        }
    }

    @Nullable
    public Player owner() {
        Entity owner = level().getEntity(entityData.get(OWNER));
        return owner instanceof Player player ? player : null;
    }

    public ItemStack illumiarm() {
        Player owner = owner();
        return owner == null ? ItemStack.EMPTY : owner.getMainHandItem();
    }

    public Kind kind() {
        return Kind.values()[Math.floorMod(entityData.get(KIND), Kind.values().length)];
    }

    public float reach() {
        return entityData.get(REACH);
    }

    /** How many more blades there are on each side. */
    public int sides() {
        return entityData.get(SIDES);
    }

    public int life() {
        return entityData.get(LIFE);
    }

    public float yaw() {
        return entityData.get(YAW);
    }

    public float pitch() {
        return entityData.get(PITCH);
    }

    @Override
    protected void loadData(CompoundTag tag) {
    }

    @Override
    protected void saveData(CompoundTag tag) {
    }
}
