package com.tonywww.dustandash.content.equipment;

import com.tonywww.dustandash.platform.OutsideWord;
import com.tonywww.dustandash.platform.PlatformIdentifier;
import com.tonywww.dustandash.platform.entity.PlatformEntities;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** The damage types of the curios, defined in {@code data/dustandash/damage_type}. */
public final class EquipmentDamageTypes {
    /** A light staff hits. */
    public static final ResourceKey<DamageType> LIGHT = PlatformIdentifier.key(Registries.DAMAGE_TYPE, "light");
    /** Judgement gives damage back. */
    public static final ResourceKey<DamageType> JUDGEMENT_REFLECTION = PlatformIdentifier.key(Registries.DAMAGE_TYPE, "judgement_reflection");

    /** A Rift to the Outside strikes everyone in it. */
    public static final ResourceKey<DamageType> OUTSIDE = PlatformIdentifier.key(Registries.DAMAGE_TYPE, "outside");

    private EquipmentDamageTypes() {
    }

    public static DamageSource light(ServerLevel level, Entity staff, LivingEntity owner) {
        return PlatformEntities.damage(level, LIGHT, staff, owner);
    }

    public static DamageSource outside(ServerLevel level, Entity outside, @Nullable LivingEntity owner) {
        return PlatformEntities.damage(level, OUTSIDE, outside, owner, null, victim -> owner == null
            ? Component.translatable("dustandash.outside.death", victim.getDisplayName(), OutsideWord.get())
            : Component.translatable("dustandash.outside.death.player", victim.getDisplayName(), owner.getDisplayName(), OutsideWord.get()));
    }

    public static DamageSource judgementReflection(ServerLevel level, LivingEntity wearer) {
        return PlatformEntities.damage(level, JUDGEMENT_REFLECTION, wearer, wearer);
    }
}
