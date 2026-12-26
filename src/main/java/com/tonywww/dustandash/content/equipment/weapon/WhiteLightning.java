package com.tonywww.dustandash.content.equipment.weapon;

import com.tonywww.dustandash.content.equipment.EquipmentConfig;
import com.tonywww.dustandash.content.equipment.EquipmentSounds;
import com.tonywww.dustandash.content.equipment.ImbaRules;
import com.tonywww.dustandash.platform.data.PlatformNbt;
import com.tonywww.dustandash.platform.entity.PlatformEntities;
import com.tonywww.dustandash.platform.entity.PlatformGeometry;
import com.tonywww.dustandash.platform.entity.StatusEffect;
import com.tonywww.dustandash.platform.equipment.PlatformGeoSword;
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
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.function.Supplier;

/**
 * Hits load charges, which the sword shoots as lightning. Used while sneaking, it turns charges into advanced ones; as long
 * as it has those it is released: hits and shots cost one each and take a share of the target's health.
 *
 * <p>The model tells the state: with charges its inlay shines, released it crackles and the drum turns.
 */
public class WhiteLightning extends PlatformGeoSword {
    static final DustParticleOptions PARTICLE_BLUE = PlatformLevels.dust(0F, 1F, 1F, 2.0F);

    private static final String ATTACK_COUNTS = "attack_counts";
    private static final String CHARGES_TAG = "charges";
    private static final String ADVANCED_CHARGES_TAG = "advanced_charges";
    private static final float LIGHTNING_DAMAGE = 5F;

    private static final String SHOOT = "shoot";
    private static final String SHOOT_POWERFUL = "shoot_powerful";
    private static final String EMPTY = "empty";
    private static final String CHARGE = "charge";
    private static final String RELEASE = "release";
    /** Flashes that jump over from around the wielder when the sword is released, and how far away they start. */
    private static final int RELEASE_ARCS = 6;
    private static final double RELEASE_RADIUS = 2.2D;
    /** The flash from above comes from this height, or from the ceiling. */
    private static final double RELEASE_HEIGHT = 9D;

    public WhiteLightning(ToolTier tier, int damage, float speed, Properties properties) {
        super(tier, damage, speed, properties, "white_lightning", SHOOT, SHOOT_POWERFUL, EMPTY, CHARGE, RELEASE);
    }

    @Override
    public String loop(ItemStack stack) {
        return getAdvCharges(stack) > 0 ? "released" : getCharges(stack) > 0 ? "loaded" : IDLE;
    }

    /** The sword comes up for a shot from wherever it is. */
    @Override
    protected int blendTicks(String action) {
        return action.equals(SHOOT) || action.equals(SHOOT_POWERFUL) ? 1 : 0;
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
                play(player, stack, level, CHARGE);
                LightningArcEntity.show(level, center(target), muzzle(level, player, InteractionHand.MAIN_HAND), false);
                sparks(level, center(target), 12, 0.4D);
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
        playSound(level, player, EquipmentSounds.LIGHTNING_HIT);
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
        playSound(level, target, EquipmentSounds.LIGHTNING_STRIKE);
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
            shoot(serverLevel, player, hand, stack, true, 25.0F);
            setAdvCharges(stack, getAdvCharges(stack) - 1);
            playSound(serverLevel, player, EquipmentSounds.LIGHTNING_SHOOT_POWERFUL);
            if (getAdvCharges(stack) <= 0) {
                playSound(serverLevel, player, EquipmentSounds.LIGHTNING_EXPIRE);
            }
        } else if (player.isShiftKeyDown()) {
            release(serverLevel, player, hand, stack);
        } else if (getCharges(stack) >= 1) {
            shoot(serverLevel, player, hand, stack, false, 5.0F);
            playSound(serverLevel, player, EquipmentSounds.LIGHTNING_SHOOT);
            setCharges(stack, getCharges(stack) - 1);
        } else {
            refuse(serverLevel, player, stack);
        }
        PlatformPlayers.startCooldown(player, this, 1);
    }

    private void release(ServerLevel level, Player player, InteractionHand hand, ItemStack stack) {
        int cost = ImbaRules.whiteLightningConversionCost();
        if (getCharges(stack) >= cost) {
            setCharges(stack, getCharges(stack) - cost);
            setAdvCharges(stack, getAdvCharges(stack) + ImbaRules.whiteLightningConversionGain());
            player.addEffect(StatusEffect.SPEED.of(400, 3));
            play(player, stack, level, RELEASE);
            playSound(level, player, EquipmentSounds.LIGHTNING_RELEASE);
            showRelease(level, player, muzzle(level, player, hand));
        } else {
            refuse(level, player, stack);
        }
    }

    private void shoot(ServerLevel level, Player player, InteractionHand hand, ItemStack stack, boolean powerful, float speed) {
        Vec3 muzzle = muzzle(level, player, hand);
        LightningProjectileEntity projectile = new LightningProjectileEntity(level, player, stack, powerful, muzzle);
        projectile.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, speed, 0.0F);
        level.addFreshEntity(projectile);
        play(player, stack, level, powerful ? SHOOT_POWERFUL : SHOOT);
    }

    /** Not enough charges. */
    private void refuse(ServerLevel level, Player player, ItemStack stack) {
        playSound(level, player, EquipmentSounds.LIGHTNING_EMPTY);
        play(player, stack, level, EMPTY);
    }

    /** Lightning strikes the sword from above and from all around. */
    private static void showRelease(ServerLevel level, Player player, Vec3 sword) {
        LightningArcEntity.show(level, reach(level, player, sword, sword.add(0, RELEASE_HEIGHT, 0)), sword, true);
        for (int index = 0; index < RELEASE_ARCS; index++) {
            double angle = 2 * Math.PI * (index + level.getRandom().nextDouble() * 0.6D) / RELEASE_ARCS;
            Vec3 from = player.position().add(Math.cos(angle) * RELEASE_RADIUS, 0.1D + level.getRandom().nextDouble() * 2.2D, Math.sin(angle) * RELEASE_RADIUS);
            LightningArcEntity.show(level, from, sword, false);
            sparks(level, from, 4, 0.1D);
        }
    }

    /** Roughly where the player holds the end of the barrel: ahead, below the eyes and on the side of the hand, but not inside a wall. */
    private static Vec3 muzzle(ServerLevel level, Player player, InteractionHand hand) {
        double side = (player.getMainArm() == HumanoidArm.RIGHT) == (hand == InteractionHand.MAIN_HAND) ? 0.38D : -0.38D;
        double yaw = Math.toRadians(player.getYRot());
        Vec3 eyes = player.getEyePosition();
        return reach(level, player, eyes, eyes.add(player.getLookAngle().scale(1.7D)).add(-Math.cos(yaw) * side, -0.38D, -Math.sin(yaw) * side));
    }

    /** {@code to}, or where a block is in the way. */
    private static Vec3 reach(ServerLevel level, Player player, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
    }

    static Vec3 center(Entity entity) {
        return entity.position().add(0, entity.getBbHeight() * 0.6D, 0);
    }

    static void sparks(ServerLevel level, Vec3 at, int count, double spread) {
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x(), at.y(), at.z(), count, spread, spread, spread, 0.15D);
    }

    private static void showParticles(ServerLevel level, Entity target, int count) {
        level.sendParticles(PARTICLE_BLUE, target.getX(), target.getY() + 0.5D, target.getZ(), count, 0.5D, 0.5D, 0.5D, 0);
    }

    private static void playSound(ServerLevel level, Entity at, Supplier<SoundEvent> sound) {
        level.playSound(null, at.blockPosition(), sound.get(), SoundSource.PLAYERS, 1F, 1F);
    }
}
