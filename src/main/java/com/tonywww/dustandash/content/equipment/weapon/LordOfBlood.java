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
import com.tonywww.dustandash.platform.item.UseStyle;
import com.tonywww.dustandash.platform.level.PlatformLevels;
import com.tonywww.dustandash.platform.player.PlatformPlayers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.function.Supplier;

/**
 * Swung in a circle by holding the use key, it hurts everyone around and gains a charge, up to three; each charge makes the
 * next circle stronger. The hit after the third charge spends them all and heals the wielder.
 */
public class LordOfBlood extends PlatformGeoSword {
    private static final String CHARGES_TAG = "charges";
    private static final String USE = "use";
    private static final String STRIKE = "strike";
    private static final String CANCEL = "cancel";
    private static final String SPEND = "spend";
    private static final int FULL_CHARGES = 3;
    private static final int COOLDOWN = 15;
    private static final DustParticleOptions PARTICLE_RED = PlatformLevels.dust(1F, 0.1921568F, 0.2039215F, 2.0F);
    private static final DustParticleOptions PARTICLE_GREY = PlatformLevels.dust(0.7529411F, 0.7529411F, 0.7529411F, 2.0F);

    public LordOfBlood(ToolTier tier, int damage, float speed, Properties properties) {
        super(tier, damage, speed, properties, "lord_of_blood", USE, STRIKE, CANCEL, SPEND);
    }

    /** Every charge lights one of the three points. */
    @Override
    public String loop(ItemStack stack) {
        int charges = Math.min(getCharges(stack), FULL_CHARGES);
        return charges <= 0 ? IDLE : "charge_" + charges;
    }

    /** The circle may be cut off at any moment, so the staff sinks from wherever it is. */
    @Override
    protected int blendTicks(String action) {
        return switch (action) {
            case CANCEL -> 4;
            case STRIKE -> 1;
            default -> 0;
        };
    }

    public static int getCharges(ItemStack stack) {
        return PlatformNbt.getInt(PlatformItemData.getOrCreate(stack), CHARGES_TAG);
    }

    public static void setCharges(ItemStack stack, int charges) {
        CompoundTag data = PlatformItemData.getOrCreate(stack);
        data.putInt(CHARGES_TAG, charges);
        PlatformItemData.write(stack, data);
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        boolean result = super.onLeftClickEntity(stack, player, entity);
        if (player.level() instanceof ServerLevel level) {
            if (!EquipmentConfig.WEAPONS.lordOfBloodCooldownCheck.get() || player.getAttackStrengthScale(0.1F) >= 1) {
                player.heal(2.0F);
            }
            if (getCharges(stack) >= FULL_CHARGES) {
                level.playSound(null, entity.blockPosition(), EquipmentSounds.BLOOD_SPEND.get(), SoundSource.PLAYERS, 1F, 1F);
                player.addEffect(StatusEffect.SATURATION.of(20, 0));
                player.addEffect(StatusEffect.RESISTANCE.of(40, 1));
                player.addEffect(StatusEffect.REGENERATION.of(60, 1));
                setCharges(stack, 0);
                play(player, stack, level, SPEND);
                level.sendParticles(PARTICLE_RED, entity.getX(), entity.getY() + 0.5D, entity.getZ(), 64, 0.5D, 0.5D, 0.5D, 0);
            }
        }
        return result;
    }

    @Override
    public void onUse(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel serverLevel) {
            ItemStack stack = player.getItemInHand(hand);
            if (getCharges(stack) < FULL_CHARGES) {
                play(player, stack, serverLevel, USE);
                player.startUsingItem(hand);
            } else {
                level.playSound(null, player.blockPosition(), EquipmentSounds.BLOOD_FULL.get(), SoundSource.PLAYERS, 1F, 1F);
            }
        }
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int ticksLeft) {
        if (level instanceof ServerLevel serverLevel && ticksLeft % 4 == 0) {
            int charges = getCharges(stack) + 1;
            double spread = 0.5D * (charges / 2D);
            serverLevel.sendParticles(PARTICLE_RED, entity.getX(), entity.getY() + 3.5D, entity.getZ(), charges * 4, spread, spread, spread, 0);
        }
        super.onUseTick(level, entity, stack, ticksLeft);
    }

    @Override
    public void onReleaseUsing(ItemStack stack, Level level, LivingEntity user, int ticksLeft) {
        if (level instanceof ServerLevel serverLevel) {
            play(user, stack, serverLevel, CANCEL);
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (level instanceof ServerLevel serverLevel) {
            swing(serverLevel, entity, stack);
            play(entity, stack, serverLevel, STRIKE);
            if (entity instanceof Player player) {
                PlatformPlayers.startCooldown(player, this, COOLDOWN);
            }
        }
        return super.finishUsingItem(stack, level, entity);
    }

    /** One full circle: gains a charge and hurts everyone in range as the new charge says. */
    private static void swing(ServerLevel level, LivingEntity user, ItemStack stack) {
        int radius = EquipmentConfig.WEAPONS.lordOfBloodRadius.get();
        BlockPos center = user.blockPosition();
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class,
            PlatformGeometry.box(center.offset(-radius, -2, -radius), center.offset(1 + radius, 1 + radius, 1 + radius)), LivingEntity::isAlive);
        DamageSource source = level.damageSources().thorns(user);

        int charges = ImbaRules.lordOfBloodUsesThirdStage() ? FULL_CHARGES : getCharges(stack) + 1;
        setCharges(stack, charges);
        switch (charges) {
            case 1 -> {
                roar(level, user, EquipmentSounds.BLOOD_SWING_1);
                halfCircle(level, user, PARTICLE_RED, radius, 2);
                halfCircle(level, user, PARTICLE_GREY, -radius, 1);
                line(level, user, PARTICLE_GREY, radius - 3F, 1);
                hurtAll(targets, source, 3);
                affectAll(targets, user, StatusEffect.SLOWNESS.of(60, 0));
                user.heal(2.0F);
            }
            case 2 -> {
                roar(level, user, EquipmentSounds.BLOOD_SWING_2);
                halfCircle(level, user, PARTICLE_RED, radius, 2);
                halfCircle(level, user, PARTICLE_RED, -radius, 2);
                line(level, user, PARTICLE_GREY, radius - 3F, 1);
                hurtAll(targets, source, 4);
                affectAll(targets, user, StatusEffect.SLOWNESS.of(80, 1));
                affectAll(targets, user, StatusEffect.WEAKNESS.of(60, 0));
                user.heal(3.0F);
            }
            case 3 -> {
                roar(level, user, EquipmentSounds.BLOOD_SWING_3);
                halfCircle(level, user, PARTICLE_RED, radius, 2);
                halfCircle(level, user, PARTICLE_RED, -radius, 2);
                line(level, user, PARTICLE_RED, radius - 3F, 3);
                hurtAll(targets, source, 5);
                affectAll(targets, user, StatusEffect.WEAKNESS.of(60, 1));
                user.heal(4.0F);
            }
            default -> setCharges(stack, 0);
        }
    }

    private static void roar(ServerLevel level, LivingEntity user, Supplier<SoundEvent> sound) {
        level.playSound(null, user.blockPosition(), sound.get(), SoundSource.PLAYERS, 1F, 1F);
    }

    private static void hurtAll(List<LivingEntity> targets, DamageSource source, float damage) {
        for (LivingEntity target : targets) {
            if (!target.equals(source.getEntity())) {
                target.hurt(source, damage);
                PlatformEntities.allowNextHit(target);
            }
        }
    }

    /** All targets get the same effect object, so the time it has left runs down once per target and tick. */
    private static void affectAll(List<LivingEntity> targets, LivingEntity user, MobEffectInstance effect) {
        for (LivingEntity target : targets) {
            if (!target.equals(user)) {
                target.addEffect(effect);
            }
        }
    }

    /** Particles on a half circle on the ground, open by 0.2 radians at both ends; a negative radius draws the other half. */
    private static void halfCircle(ServerLevel level, LivingEntity user, DustParticleOptions particle, float radius, int thickness) {
        int accuracy = 64;
        float first = 0.2F;
        float step = ((float) Math.PI - 0.2F - first) / accuracy;
        for (int index = 1; index < accuracy; index++) {
            show(level, user, particle, thickness,
                (float) Math.cos(first + step * index) * radius, (float) Math.sin(first + step * index) * radius);
        }
    }

    /** Particles on the straight line that ends the half circles. */
    private static void line(ServerLevel level, LivingEntity user, DustParticleOptions particle, float radius, int thickness) {
        int accuracy = 32;
        float step = 2 * radius / accuracy;
        for (int index = 1; index < accuracy; index++) {
            show(level, user, particle, thickness, index * step - radius, 0F);
        }
    }

    private static void show(ServerLevel level, LivingEntity user, DustParticleOptions particle, int count, float x, float z) {
        level.sendParticles(particle, user.getX() + x, user.getY() + 0.125D, user.getZ() + z, count, 0.015625, 0.015625, 0.015625, 0);
    }

    @Override
    public UseStyle useStyle() {
        return UseStyle.BOW;
    }

    @Override
    public int useTicks(ItemStack stack) {
        return ImbaRules.lordOfBloodUseDurationTicks();
    }
}
