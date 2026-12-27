package com.tonywww.dustandash.content.illumiarm;

import com.tonywww.dustandash.platform.PlatformIdentifier;
import com.tonywww.dustandash.platform.entity.PlatformEntities;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** The damage of Illumiarms, defined in {@code data/dustandash/damage_type}. */
public final class IllumiarmDamage {
    public static final ResourceKey<DamageType> LIGHT = PlatformIdentifier.key(Registries.DAMAGE_TYPE, "illumiarm");
    /** Armor does not help against it. */
    public static final ResourceKey<DamageType> SMELTING = PlatformIdentifier.key(Registries.DAMAGE_TYPE, "illumiarm_smelting");

    private IllumiarmDamage() {
    }

    /** {@code owner} may be gone by now. */
    public static DamageSource of(Level level, @Nullable LivingEntity owner, boolean ignoresArmor) {
        return PlatformEntities.damage(level, ignoresArmor ? SMELTING : LIGHT, owner, owner);
    }

    public static boolean is(DamageSource source) {
        return source.is(LIGHT) || source.is(SMELTING);
    }
}
