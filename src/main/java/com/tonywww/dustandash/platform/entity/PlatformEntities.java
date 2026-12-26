package com.tonywww.dustandash.platform.entity;

import com.tonywww.dustandash.platform.PlatformIdentifier;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;
//? if forge {
import net.minecraftforge.entity.PartEntity;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
//?} else {
/*import net.neoforged.neoforge.entity.PartEntity;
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

    /** Damage of a data-driven type; {@code direct} touches the target, {@code owner} is responsible for it. */
    public static DamageSource damage(Level level, ResourceKey<DamageType> type, @Nullable Entity direct, @Nullable Entity owner) {
        return new DamageSource(type(level, type), direct, owner);
    }

    /**
     * The same, but it comes from the place {@code from}, which is where a shield has to be held. Whoever dies of it is named in the text
     * {@code message} instead of that of the type.
     */
    public static DamageSource damage(Level level, ResourceKey<DamageType> type, Entity owner, Vec3 from, String message) {
        return damage(level, type, owner, owner, from, victim -> Component.translatable(message, victim.getDisplayName()));
    }

    /** The same, but {@code message} makes the text about whoever dies of it. Without {@code from} it comes from where {@code direct} is. */
    public static DamageSource damage(Level level, ResourceKey<DamageType> type, @Nullable Entity direct, @Nullable Entity owner, @Nullable Vec3 from,
                                      Function<LivingEntity, Component> message) {
        return new DamageSource(type(level, type), direct, owner, from) {
            @Override
            public Component getLocalizedDeathMessage(LivingEntity victim) {
                return message.apply(victim);
            }
        };
    }

    private static Holder<DamageType> type(Level level, ResourceKey<DamageType> type) {
        //? if >=26.1 {
        /*return level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(type);
        *///?} else {
        return level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type);
        //?}
    }

    /** Whether {@code target} takes the damage; it does not if a shield keeps off all of it. Only on the server. */
    public static boolean hurt(Entity target, DamageSource source, float amount) {
        //? if >=26.1 {
        /*return target.hurtOrSimulate(source, amount);
        *///?} else {
        return target.hurt(source, amount);
        //?}
    }

    /** Pushes {@code target} away from a place, and lets everyone know who sees it. Not everything can be pushed. */
    public static void push(LivingEntity target, double power, Vec3 from, DamageSource source, float amount) {
        double x = from.x() - target.getX();
        double z = from.z() - target.getZ();
        //? if >=26.4 {
        /*target.knockback(power, x, z, source, amount);
        *///?} else {
        target.knockback(power, x, z);
        //?}
        tellSpeed(target);
    }

    /** Everyone who sees an entity learns how fast it is now, also the player who is it. */
    public static void tellSpeed(Entity entity) {
        //? if >=26.4 {
        /*entity.syncVelocity = true;
        *///?} else {
        entity.hurtMarked = true;
        //?}
    }

    /**
     * Lets {@code entity} walk and fly at {@code part} of its speed for the reason {@code name}, until this is called again; 1 is as
     * fast as it is. It is not saved.
     */
    public static void slow(LivingEntity entity, String name, double part) {
        slow(entity.getAttribute(Attributes.MOVEMENT_SPEED), name, part);
        slow(entity.getAttribute(Attributes.FLYING_SPEED), name, part);
    }

    private static void slow(@Nullable AttributeInstance speed, String name, double part) {
        if (speed == null) {
            return;
        }
        //? if forge {
        UUID id = UUID.nameUUIDFromBytes(PlatformIdentifier.id(name).toString().getBytes(StandardCharsets.UTF_8));
        AttributeModifier now = speed.getModifier(id);
        if (now == null ? part == 1 : now.getAmount() == part - 1) {
            return;
        }
        speed.removeModifier(id);
        if (part != 1) {
            speed.addTransientModifier(new AttributeModifier(id, name, part - 1, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
        //?} else {
        /*AttributeModifier now = speed.getModifier(PlatformIdentifier.id(name));
        if (now == null ? part == 1 : now.amount() == part - 1) {
            return;
        }
        speed.removeModifier(PlatformIdentifier.id(name));
        if (part != 1) {
            speed.addTransientModifier(new AttributeModifier(PlatformIdentifier.id(name), part - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        *///?}
    }
}
