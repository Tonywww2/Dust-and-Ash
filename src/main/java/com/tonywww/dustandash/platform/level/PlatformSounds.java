package com.tonywww.dustandash.platform.level;

import com.tonywww.dustandash.platform.PlatformIdentifier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

/** Vanilla sounds that {@code SoundEvents} names differently on some versions. */
public final class PlatformSounds {
    public static final SoundEvent CHICKEN_HURT = vanilla("entity.chicken.hurt");
    public static final SoundEvent SHIELD_BLOCK = vanilla("item.shield.block");

    private PlatformSounds() {
    }

    private static SoundEvent vanilla(String path) {
        return BuiltInRegistries.SOUND_EVENT.getOptional(PlatformIdentifier.id("minecraft", path)).orElseThrow();
    }
}
