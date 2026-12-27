package com.tonywww.dustandash.content.reactor.ray;

import com.tonywww.dustandash.content.reactor.ReactorEntities;
import com.tonywww.dustandash.platform.entity.PlatformEntity;
import com.tonywww.dustandash.platform.entity.PlatformEntityData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * What can be seen of a ray. It is there as long as somebody shoots or a death ray is on, and only knows where the ray comes from: every
 * client works out by itself, in every frame, where it goes.
 */
public final class NeutronRayEntity extends PlatformEntity {
    private static final int NOBODY = -1;
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(NeutronRayEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SEEKING = SynchedEntityData.defineId(NeutronRayEntity.class, EntityDataSerializers.BOOLEAN);

    public NeutronRayEntity(EntityType<? extends NeutronRayEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** Shows the ray of somebody's gun until they stop. */
    static void show(ServerLevel level, LivingEntity owner, boolean seeking) {
        NeutronRayEntity ray = new NeutronRayEntity(ReactorEntities.NEUTRON_RAY.get(), level);
        ray.setPos(owner.getX(), owner.getEyeY(), owner.getZ());
        ray.entityData.set(OWNER, owner.getId());
        ray.entityData.set(SEEKING, seeking);
        level.addFreshEntity(ray);
    }

    /** Shows the ray of a death ray until it goes out. */
    static NeutronRayEntity show(ServerLevel level, BlockPos pos) {
        NeutronRayEntity ray = new NeutronRayEntity(ReactorEntities.NEUTRON_RAY.get(), level);
        ray.setPos(Vec3.atCenterOf(pos));
        level.addFreshEntity(ray);
        return ray;
    }

    @Override
    protected void defineData(PlatformEntityData data) {
        data.define(OWNER, NOBODY);
        data.define(SEEKING, false);
    }

    @Override
    public void tick() {
        super.tick();
        LivingEntity owner = owner();
        if (owner != null) {
            setPos(owner.getX(), owner.getEyeY(), owner.getZ());
        }
        if (!level().isClientSide() && !isOn(owner)) {
            discard();
        }
    }

    private boolean isOn(@Nullable LivingEntity owner) {
        return isOfGun() ? owner != null && NeutronRayGun.isShooting(owner) : emitter() != null;
    }

    /** Whether it comes from a gun and not from a death ray. */
    public boolean isOfGun() {
        return entityData.get(OWNER) != NOBODY;
    }

    /** Who holds the gun, if they are in sight. */
    @Nullable
    public LivingEntity owner() {
        return isOfGun() && level().getEntity(entityData.get(OWNER)) instanceof LivingEntity owner ? owner : null;
    }

    /** The death ray, as long as it is on. */
    @Nullable
    private BlockState emitter() {
        BlockState state = level().getBlockState(blockPosition());
        return state.getBlock() instanceof DeathRay && state.getValue(DeathRay.LIT) ? state : null;
    }

    /** Where the ray runs, {@code partialTick} after the last tick. Empty if it is not there any more. */
    public List<Vec3> way(float partialTick) {
        if (isOfGun()) {
            Entity owner = owner();
            return owner == null ? List.of()
                : NeutronRayGun.way(owner, owner.getEyePosition(partialTick), owner.getViewVector(partialTick), entityData.get(SEEKING));
        }
        BlockState state = emitter();
        return state == null ? List.of() : DeathRay.way(level(), blockPosition(), state.getValue(DeathRay.FACING));
    }

    /** Nothing is saved: whoever shoots makes a new one. */
    @Override
    protected void loadData(CompoundTag tag) {
    }

    @Override
    protected void saveData(CompoundTag tag) {
    }

    static Vec3 direction(Direction direction) {
        return new Vec3(direction.getStepX(), direction.getStepY(), direction.getStepZ());
    }
}
