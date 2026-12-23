package com.tonywww.dustandash.content.equipment.weapon;

import com.tonywww.dustandash.content.equipment.EquipmentConfig;
import com.tonywww.dustandash.content.equipment.ImbaRules;
import com.tonywww.dustandash.platform.data.PlatformNbt;
import com.tonywww.dustandash.platform.entity.PlatformEntities;
import com.tonywww.dustandash.platform.entity.PlatformGeometry;
import com.tonywww.dustandash.platform.entity.StatusEffect;
import com.tonywww.dustandash.platform.equipment.PlatformSword;
import com.tonywww.dustandash.platform.equipment.ToolTier;
import com.tonywww.dustandash.platform.item.PlatformItemData;
import com.tonywww.dustandash.platform.level.PlatformLevels;
import com.tonywww.dustandash.platform.player.PlatformPlayers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Hits load charges, which the sword shoots as lightning. Used while sneaking, it turns charges into advanced ones; as long
 * as it has those it is released: hits and shots cost one each and take a share of the target's health.
 */
public class WhiteLightning extends PlatformSword {
    static final DustParticleOptions PARTICLE_BLUE = PlatformLevels.dust(0F, 1F, 1F, 2.0F);

    private static final String ATTACK_COUNTS = "attack_counts";
    private static final String CHARGES_TAG = "charges";
    private static final String ADVANCED_CHARGES_TAG = "advanced_charges";
    private static final float LIGHTNING_DAMAGE = 5F;

    public WhiteLightning(ToolTier tier, int damage, float speed, Properties properties) {
        super(tier, damage, speed, properties);
    }

    public static int getCharges(ItemStack stack) {
        return get(stack, CHARGES_TAG);
    }

    public static void setCharges(ItemStack stack, int charges) {
        set(stack, CHARGES_TAG, Math.min(charges, ImbaRules.whiteLightningMaxCharge()));
    }

    public static int getAdvCharges(ItemStack stack) {
        return get(stack, ADVANCED_CHARGES_TAG);
    }

    public static void setAdvCharges(ItemStack stack, int charges) {
        set(stack, ADVANCED_CHARGES_TAG, Math.min(charges, ImbaRules.whiteLightningMaxAdvancedCharge()));
    }

    /** Hits since the last gain of charges. */
    public static int getAttackCounts(ItemStack stack) {
        return get(stack, ATTACK_COUNTS);
    }

    public static void setAttackCounts(ItemStack stack, int count) {
        set(stack, ATTACK_COUNTS, count);
    }

    private static int get(ItemStack stack, String key) {
        CompoundTag data = PlatformItemData.read(stack);
        return data == null ? 0 : PlatformNbt.getInt(data, key);
    }

    private static void set(ItemStack stack, String key, int value) {
        CompoundTag data = PlatformItemData.getOrCreate(stack);
        data.putInt(key, value);
        PlatformItemData.write(stack, data);
    }

    /** The health the released sword takes its share of. */
    static float healthBasis(LivingEntity entity) {
        return ImbaRules.whiteLightningUsesMaximumHealth() ? entity.getMaxHealth() : entity.getHealth();
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        if (player.level() instanceof ServerLevel level
                && (!EquipmentConfig.WEAPONS.whiteLightningCooldownCheck.get() || player.getAttackStrengthScale(0.2F) >= 1)) {
            boolean charged = countHit(level, stack, player, entity);
            Entity target = entity;
            if (getAdvCharges(stack) > 0) {
                target = entity instanceof LivingEntity ? entity : PlatformEntities.parent(entity);
                hitReleased(level, stack, player, target);
            }
            if (charged) {
                strikeLightning(level, player, target);
            }
        }
        return super.onLeftClickEntity(stack, player, entity);
    }

    /** Counts a full hit; {@code true} if it was the last one needed for new charges. */
    private static boolean countHit(ServerLevel level, ItemStack stack, Player player, Entity entity) {
        int count = getAttackCounts(stack) + 1;
        int needed = ImbaRules.whiteLightningHitsPerChargeGain();
        if (count < needed) {
            setAttackCounts(stack, count);
            showParticles(level, entity, 4);
            return false;
        }
        setAttackCounts(stack, count - needed);
        setCharges(stack, getCharges(stack) + ImbaRules.whiteLightningChargeGain());
        player.addEffect(StatusEffect.STRENGTH.of(100, 0));
        player.addEffect(StatusEffect.SPEED.of(160, 0));
        return true;
    }

    private static void hitReleased(ServerLevel level, ItemStack stack, Player player, Entity target) {
        float healthBasis = target instanceof LivingEntity living ? healthBasis(living) : 0;
        showParticles(level, target, 7);
        double damage = healthBasis * EquipmentConfig.WEAPONS.whiteLightningExtraPercentage.get()
            + EquipmentConfig.WEAPONS.whiteLightningExtraDamage.get() * 2;
        target.hurt(player.damageSources().indirectMagic(target, player), (float) damage);
        setAdvCharges(stack, getAdvCharges(stack) - 1);
        playSound(level, player, SoundEvents.ENDER_DRAGON_FLAP);
        PlatformEntities.allowNextHit(target);
    }

    /** Hurts everyone next to the target. */
    private static void strikeLightning(ServerLevel level, Player player, Entity target) {
        BlockPos center = target.blockPosition();
        DamageSource source = player.damageSources().indirectMagic(target, player);
        for (LivingEntity hit : level.getEntitiesOfClass(LivingEntity.class,
                PlatformGeometry.box(center.offset(-1, -2, -1), center.offset(2, 2, 2)), LivingEntity::isAlive)) {
            if (hit != player) {
                hit.hurt(source, LIGHTNING_DAMAGE);
                PlatformEntities.allowNextHit(hit);
            }
        }
        playSound(level, target, SoundEvents.LIGHTNING_BOLT_IMPACT);
        level.sendParticles(ParticleTypes.SONIC_BOOM, target.getX(), target.getY() + 1.25D, target.getZ(), 8, 0.75, 0.75, 0.75, 10);
        PlatformEntities.allowNextHit(target);
    }

    @Override
    public void onUse(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (getAdvCharges(stack) > 0) {
            shoot(serverLevel, player, stack, true, 25.0F);
            setAdvCharges(stack, getAdvCharges(stack) - 1);
            playSound(serverLevel, player, SoundEvents.ENDER_DRAGON_SHOOT);
            if (getAdvCharges(stack) <= 0) {
                playSound(serverLevel, player, SoundEvents.BEACON_DEACTIVATE);
            }
        } else if (player.isShiftKeyDown()) {
            release(serverLevel, player, stack);
        } else if (getCharges(stack) >= 1) {
            shoot(serverLevel, player, stack, false, 5.0F);
            playSound(serverLevel, player, SoundEvents.EGG_THROW);
            setCharges(stack, getCharges(stack) - 1);
        } else {
            playSound(serverLevel, player, SoundEvents.VILLAGER_NO);
        }
        PlatformPlayers.startCooldown(player, this, 1);
    }

    private static void release(ServerLevel level, Player player, ItemStack stack) {
        int cost = ImbaRules.whiteLightningConversionCost();
        if (getCharges(stack) >= cost) {
            setCharges(stack, getCharges(stack) - cost);
            setAdvCharges(stack, getAdvCharges(stack) + ImbaRules.whiteLightningConversionGain());
            player.addEffect(StatusEffect.SPEED.of(400, 3));
        } else {
            playSound(level, player, SoundEvents.VILLAGER_NO);
        }
    }

    private static void shoot(ServerLevel level, Player player, ItemStack stack, boolean powerful, float speed) {
        LightningProjectileEntity projectile = new LightningProjectileEntity(level, player, stack, powerful);
        projectile.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, speed, 0.0F);
        level.addFreshEntity(projectile);
    }

    private static void showParticles(ServerLevel level, Entity target, int count) {
        level.sendParticles(PARTICLE_BLUE, target.getX(), target.getY() + 0.5D, target.getZ(), count, 0.5D, 0.5D, 0.5D, 0);
    }

    private static void playSound(ServerLevel level, Entity at, SoundEvent sound) {
        level.playSound(null, at.blockPosition(), sound, SoundSource.PLAYERS, 1F, 1F);
    }
}
