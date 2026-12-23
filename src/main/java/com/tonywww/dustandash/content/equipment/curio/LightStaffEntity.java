package com.tonywww.dustandash.content.equipment.curio;

import com.tonywww.dustandash.content.equipment.EquipmentConfig;
import com.tonywww.dustandash.content.equipment.EquipmentDamageTypes;
import com.tonywww.dustandash.content.equipment.EquipmentEntities;
import com.tonywww.dustandash.platform.data.PlatformNbt;
import com.tonywww.dustandash.platform.entity.PlatformEntities;
import com.tonywww.dustandash.platform.entity.PlatformEntity;
import com.tonywww.dustandash.platform.entity.PlatformEntityData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.UUID;

/**
 * The staff that falls from above on the target of a Light Forged Halo's wearer. It hurts the target and everyone around
 * the place of impact except the wearer's allies, and stays there for a moment.
 */
public final class LightStaffEntity extends PlatformEntity {
    private static final EntityDataAccessor<Float> START_Y = SynchedEntityData.defineId(LightStaffEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> IMPACT_Y = SynchedEntityData.defineId(LightStaffEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> FALL_TICKS = SynchedEntityData.defineId(LightStaffEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> IMPACTED = SynchedEntityData.defineId(LightStaffEntity.class, EntityDataSerializers.BOOLEAN);

    private UUID ownerUuid;
    private UUID primaryTargetUuid;
    private float attackDamage;
    private int impactTicks;

    public LightStaffEntity(EntityType<? extends LightStaffEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public LightStaffEntity(ServerLevel level, Player owner, LivingEntity primaryTarget) {
        this(EquipmentEntities.LIGHT_STAFF.get(), level);
        this.ownerUuid = owner.getUUID();
        this.primaryTargetUuid = primaryTarget.getUUID();
        this.attackDamage = (float) owner.getAttributeValue(Attributes.ATTACK_DAMAGE);

        float impactY = (float) primaryTarget.getY();
        float startY = impactY + EquipmentConfig.CURIOS.lightStaffFallHeight.get().floatValue();
        this.entityData.set(START_Y, startY);
        this.entityData.set(IMPACT_Y, impactY);
        this.entityData.set(FALL_TICKS, EquipmentConfig.CURIOS.lightStaffFallTicks.get());
        setPos(primaryTarget.getX(), startY, primaryTarget.getZ());
    }

    @Override
    protected void defineData(PlatformEntityData data) {
        data.define(START_Y, 0F);
        data.define(IMPACT_Y, 0F);
        data.define(FALL_TICKS, 1);
        data.define(IMPACTED, false);
    }

    @Override
    public void tick() {
        super.tick();
        int fallTicks = Math.max(1, this.entityData.get(FALL_TICKS));
        boolean impacted = this.entityData.get(IMPACTED);
        float progress = impacted ? 1F : Math.min((float) this.tickCount / fallTicks, 1F);
        setPos(getX(), Mth.lerp(progress, this.entityData.get(START_Y), this.entityData.get(IMPACT_Y)), getZ());

        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        int lingerTicks = EquipmentConfig.CURIOS.lightStaffImpactLingerTicks.get();
        if (!impacted && this.tickCount >= fallTicks) {
            this.entityData.set(IMPACTED, true);
            impact(level);
            if (lingerTicks == 0) {
                discard();
            }
        } else if (impacted && ++this.impactTicks >= lingerTicks) {
            discard();
        }
    }

    private void impact(ServerLevel level) {
        Player owner = this.ownerUuid == null ? null : level.getPlayerByUUID(this.ownerUuid);
        if (owner == null) {
            return;
        }
        DamageSource source = EquipmentDamageTypes.light(level, this, owner);
        float damage = this.attackDamage > 0F ? this.attackDamage : (float) owner.getAttributeValue(Attributes.ATTACK_DAMAGE);
        Entity primaryTarget = this.primaryTargetUuid == null ? null : level.getEntity(this.primaryTargetUuid);
        if (primaryTarget instanceof LivingEntity target && canDamage(owner, target)) {
            hurtIgnoringInvulnerability(target, source, damage * EquipmentConfig.CURIOS.lightStaffDirectDamageMultiplier.get().floatValue());
        }

        double radius = EquipmentConfig.CURIOS.lightStaffRadius.get();
        AABB area = new AABB(getX() - radius, getY() - radius, getZ() - radius, getX() + radius, getY() + radius, getZ() + radius);
        float areaDamage = damage * EquipmentConfig.CURIOS.lightStaffAreaDamageMultiplier.get().floatValue();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                target -> canDamage(owner, target) && target.distanceToSqr(getX(), getY(), getZ()) <= radius * radius)) {
            hurtIgnoringInvulnerability(target, source, areaDamage);
        }
    }

    private static boolean canDamage(Player owner, LivingEntity target) {
        return target != owner && target.isAlive() && !owner.isAlliedTo(target) && !target.isAlliedTo(owner);
    }

    private static void hurtIgnoringInvulnerability(LivingEntity target, DamageSource source, float amount) {
        PlatformEntities.allowNextHit(target);
        target.hurt(source, amount);
        PlatformEntities.allowNextHit(target);
    }

    @Override
    protected void loadData(CompoundTag tag) {
        this.ownerUuid = PlatformNbt.getUuid(tag, "Owner");
        this.primaryTargetUuid = PlatformNbt.getUuid(tag, "PrimaryTarget");
        this.entityData.set(START_Y, PlatformNbt.getFloat(tag, "StartY"));
        this.entityData.set(IMPACT_Y, PlatformNbt.getFloat(tag, "ImpactY"));
        this.entityData.set(FALL_TICKS, Math.max(1, PlatformNbt.getInt(tag, "FallTicks")));
        this.entityData.set(IMPACTED, PlatformNbt.getBoolean(tag, "Impacted"));
        this.attackDamage = PlatformNbt.getFloat(tag, "AttackDamage");
        this.impactTicks = Math.max(0, PlatformNbt.getInt(tag, "ImpactTicks"));
    }

    @Override
    protected void saveData(CompoundTag tag) {
        if (this.ownerUuid != null) {
            PlatformNbt.putUuid(tag, "Owner", this.ownerUuid);
        }
        if (this.primaryTargetUuid != null) {
            PlatformNbt.putUuid(tag, "PrimaryTarget", this.primaryTargetUuid);
        }
        tag.putFloat("StartY", this.entityData.get(START_Y));
        tag.putFloat("ImpactY", this.entityData.get(IMPACT_Y));
        tag.putInt("FallTicks", this.entityData.get(FALL_TICKS));
        tag.putBoolean("Impacted", this.entityData.get(IMPACTED));
        tag.putFloat("AttackDamage", this.attackDamage);
        tag.putInt("ImpactTicks", this.impactTicks);
    }
}
