package com.tonywww.dustandash.content.equipment.weapon;

import com.tonywww.dustandash.content.equipment.EquipmentEntities;
import com.tonywww.dustandash.platform.entity.PlatformEntity;
import com.tonywww.dustandash.platform.entity.PlatformEntityData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A flash of {@link WhiteLightning} from one point to another. It is only there to be seen, for a few ticks. */
public final class LightningArcEntity extends PlatformEntity {
    private static final EntityDataAccessor<Float> TO_X = SynchedEntityData.defineId(LightningArcEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TO_Y = SynchedEntityData.defineId(LightningArcEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TO_Z = SynchedEntityData.defineId(LightningArcEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> POWERFUL = SynchedEntityData.defineId(LightningArcEntity.class, EntityDataSerializers.BOOLEAN);

    private static final int LIFE = 5;
    private static final int POWERFUL_LIFE = 9;
    /** Shorter ones would only be a dot. */
    private static final double MINIMUM_LENGTH = 0.3D;

    public LightningArcEntity(EntityType<? extends LightningArcEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** Shows a flash to everyone near by. */
    static void show(ServerLevel level, Vec3 from, Vec3 to, boolean powerful) {
        if (from.distanceTo(to) < MINIMUM_LENGTH) {
            return;
        }
        LightningArcEntity arc = new LightningArcEntity(EquipmentEntities.LIGHTNING_ARC.get(), level);
        arc.setPos(from.x(), from.y(), from.z());
        arc.entityData.set(TO_X, (float) (to.x() - from.x()));
        arc.entityData.set(TO_Y, (float) (to.y() - from.y()));
        arc.entityData.set(TO_Z, (float) (to.z() - from.z()));
        arc.entityData.set(POWERFUL, powerful);
        level.addFreshEntity(arc);
    }

    @Override
    protected void defineData(PlatformEntityData data) {
        data.define(TO_X, 0F);
        data.define(TO_Y, 0F);
        data.define(TO_Z, 0F);
        data.define(POWERFUL, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && tickCount >= life()) {
            discard();
        }
    }

    /** The far end, seen from the near one. */
    public Vec3 reach() {
        return new Vec3(entityData.get(TO_X), entityData.get(TO_Y), entityData.get(TO_Z));
    }

    public boolean isPowerful() {
        return entityData.get(POWERFUL);
    }

    /** How long it can be seen, in ticks. */
    public int life() {
        return isPowerful() ? POWERFUL_LIFE : LIFE;
    }

    /** Nothing is saved: the flash is over before anyone comes back. */
    @Override
    protected void loadData(CompoundTag tag) {
    }

    @Override
    protected void saveData(CompoundTag tag) {
    }
}
