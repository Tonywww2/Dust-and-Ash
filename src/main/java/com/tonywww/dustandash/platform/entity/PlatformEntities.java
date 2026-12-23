package com.tonywww.dustandash.platform.entity;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
//? if forge {
import net.minecraftforge.entity.PartEntity;
//?} else {
/*import net.neoforged.neoforge.entity.PartEntity;
*///?}
//? if >=26.4 {
/*import net.minecraft.world.entity.LivingEntity;
*///?}

/** Entity operations that differ between the nodes. */
public final class PlatformEntities {
    private PlatformEntities() {
    }

    /** The whole entity when {@code entity} is a part of one (the dragon's head), otherwise {@code entity} itself. */
    public static Entity parent(Entity entity) {
        return entity instanceof PartEntity<?> part ? part.getParent() : entity;
    }

    /** Whether {@code entity} was hit within the last second. */
    public static boolean recentlyHurt(Entity entity) {
        //? if >=26.4 {
        /*return entity instanceof LivingEntity living && living.damageCooldownTime > 0;
        *///?} else {
        return entity.invulnerableTime > 0;
        //?}
    }

    /** Lets the next hit count although {@code entity} was hit a moment ago. */
    public static void allowNextHit(Entity entity) {
        //? if >=26.4 {
        /*if (entity instanceof LivingEntity living) {
            living.damageCooldownTime = 0;
        }
        *///?} else {
        entity.invulnerableTime = 0;
        //?}
    }

    public static void ignite(Entity entity, int seconds) {
        //? if forge {
        entity.setSecondsOnFire(seconds);
        //?} else {
        /*entity.igniteForSeconds(seconds);
        *///?}
    }

    public static SoundEvent explosionSound() {
        //? if forge {
        return SoundEvents.GENERIC_EXPLODE;
        //?} else {
        /*return SoundEvents.GENERIC_EXPLODE.value();
        *///?}
    }

    /** Damage of a data-driven type; {@code direct} touches the target, {@code owner} is responsible for it. */
    public static DamageSource damage(Level level, ResourceKey<DamageType> type, @Nullable Entity direct, @Nullable Entity owner) {
        //? if >=26.1 {
        /*return new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(type), direct, owner);
        *///?} else {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type), direct, owner);
        //?}
    }
}
