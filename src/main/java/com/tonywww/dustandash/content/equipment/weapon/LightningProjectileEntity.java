package com.tonywww.dustandash.content.equipment.weapon;

import com.tonywww.dustandash.content.equipment.EquipmentConfig;
import com.tonywww.dustandash.content.equipment.EquipmentEntities;
import com.tonywww.dustandash.content.equipment.EquipmentItems;
import com.tonywww.dustandash.core.registry.CoreItems;
import com.tonywww.dustandash.platform.entity.PlatformEntities;
import com.tonywww.dustandash.platform.entity.PlatformThrownItem;
import com.tonywww.dustandash.platform.entity.StatusEffect;
import com.tonywww.dustandash.platform.equipment.PlatformSword;
import com.tonywww.dustandash.platform.level.PlatformLevels;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A shot of {@link WhiteLightning}. The powerful one, fired while the sword is released, also slows and explodes. */
public class LightningProjectileEntity extends PlatformThrownItem {
    private static final float EXPLOSION_POWER = 1.5F;

    private ItemStack source;
    private boolean isPowerful;

    public LightningProjectileEntity(EntityType<? extends LightningProjectileEntity> type, Level level) {
        super(type, level);
    }

    public LightningProjectileEntity(Level level, LivingEntity shooter, ItemStack source, boolean isPowerful) {
        super(EquipmentEntities.LIGHTNING_BULLET.get(), shooter, level, CoreItems.EMPTY.get());
        this.source = source;
        this.isPowerful = isPowerful;
        setNoGravity(true);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (level() instanceof ServerLevel level) {
            level.broadcastEntityEvent(this, (byte) 3);
            Entity entity = result.getEntity();
            if (!(entity instanceof LivingEntity)) {
                entity = PlatformEntities.parent(entity);
            }
            hurt(level, entity);
        }
        super.onHitEntity(result);
    }

    private void hurt(ServerLevel level, Entity entity) {
        Entity owner = getOwner();
        if (source == null || source.isEmpty()) {
            source = EquipmentItems.WHITE_LIGHTNING.get().getDefaultInstance();
        }
        PlatformEntities.allowNextHit(entity);
        if (isPowerful) {
            float healthBasis = 0;
            if (entity instanceof LivingEntity living) {
                healthBasis = WhiteLightning.healthBasis(living);
                living.addEffect(StatusEffect.SLOWNESS.of(100, 4));
            }
            level.sendParticles(WhiteLightning.PARTICLE_BLUE, entity.getX(), entity.getY() + 0.5D, entity.getZ(), 5, 0.5D, 0.5D, 0.5D, 0);
            entity.hurt(owner.damageSources().indirectMagic(entity, owner),
                (float) (healthBasis * EquipmentConfig.WEAPONS.whiteLightningExtraPercentage.get()));
            PlatformEntities.allowNextHit(entity);
        }
        if (owner instanceof Player player) {
            entity.hurt(owner.damageSources().playerAttack(player),
                (float) (EquipmentConfig.WEAPONS.whiteLightningExtraDamage.get() + ((PlatformSword) source.getItem()).getDamage()));
            PlatformEntities.allowNextHit(entity);
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (isPowerful && level() instanceof ServerLevel level) {
            // For an entity the versions disagree about the location: where it stands or where the bullet touched it.
            Vec3 at = result instanceof EntityHitResult hit ? hit.getEntity().position() : result.getLocation();
            level.sendParticles(ParticleTypes.EXPLOSION, at.x(), at.y() + 0.25D, at.z(), 2, 0, 0, 0, 1);
            PlatformLevels.blast(level, getOwner(), at.x(), at.y() + 1.0D, at.z(), EXPLOSION_POWER);
        }
        discard();
    }

    @Override
    protected Item getDefaultItem() {
        return CoreItems.EMPTY.get();
    }
}
