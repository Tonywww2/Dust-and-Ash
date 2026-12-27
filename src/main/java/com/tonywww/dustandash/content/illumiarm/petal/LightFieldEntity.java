package com.tonywww.dustandash.content.illumiarm.petal;

import com.tonywww.dustandash.api.IllumiarmApi.Wielder;
import com.tonywww.dustandash.content.illumiarm.IllumiarmEntities;
import com.tonywww.dustandash.platform.entity.PlatformEntity;
import com.tonywww.dustandash.platform.entity.PlatformEntityData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.function.IntConsumer;

/** Light in a place: a circle that widens, a whirl, light that falls, or a ground that heals or burns. */
public final class LightFieldEntity extends PlatformEntity {
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(LightFieldEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(LightFieldEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(LightFieldEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(LightFieldEntity.class, EntityDataSerializers.FLOAT);

    /** What it looks like. */
    public enum Kind {
        RING,
        BURST,
        WHIRL,
        FALLING,
        HEALING,
        SCORCH
    }

    private IntConsumer work = age -> { };

    public LightFieldEntity(EntityType<? extends LightFieldEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** Shows light for so many ticks. {@code work} is done in each of them, with its number from 0 on. */
    static void start(Wielder wielder, Kind kind, Vec3 place, double radius, int ticks, int color, IntConsumer work) {
        LightFieldEntity field = new LightFieldEntity(IllumiarmEntities.LIGHT_FIELD.get(), wielder.level());
        field.setPos(place);
        field.entityData.set(KIND, kind.ordinal());
        field.entityData.set(COLOR, color);
        field.entityData.set(LIFE, ticks);
        field.entityData.set(RADIUS, (float) radius);
        field.work = work;
        wielder.level().addFreshEntity(field);
    }

    @Override
    protected void defineData(PlatformEntityData data) {
        data.define(KIND, 0);
        data.define(COLOR, 0xFFFFFF);
        data.define(LIFE, 1);
        data.define(RADIUS, 1F);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) {
            if (tickCount > life()) {
                discard();
            } else {
                work.accept(tickCount - 1);
            }
        }
    }

    public Kind kind() {
        return Kind.values()[Math.floorMod(entityData.get(KIND), Kind.values().length)];
    }

    /** As 0xRRGGBB. */
    public int color() {
        return entityData.get(COLOR);
    }

    public int life() {
        return entityData.get(LIFE);
    }

    public float radius() {
        return entityData.get(RADIUS);
    }

    @Override
    protected void loadData(CompoundTag tag) {
    }

    @Override
    protected void saveData(CompoundTag tag) {
    }
}
