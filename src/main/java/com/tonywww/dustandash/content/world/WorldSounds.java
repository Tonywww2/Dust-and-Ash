package com.tonywww.dustandash.content.world;

import com.tonywww.dustandash.core.sound.ModSounds;
import net.minecraft.sounds.SoundEvent;

import java.util.function.Supplier;

/** What the vacuums sound like. */
public final class WorldSounds {
    public static final Supplier<SoundEvent> HAND_VACUUM_SUCK = ModSounds.register("item.hand_vacuum.suck");
    public static final Supplier<SoundEvent> HAND_VACUUM_FAIL = ModSounds.register("item.hand_vacuum.fail");
    public static final Supplier<SoundEvent> IRON_VACUUM_SUCK = ModSounds.register("item.iron_vacuum.suck");
    public static final Supplier<SoundEvent> IRON_VACUUM_FAIL = ModSounds.register("item.iron_vacuum.fail");

    private WorldSounds() {
    }

    static void bootstrap() {
    }
}
