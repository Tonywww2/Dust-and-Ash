package com.tonywww.dustandash.core.sound;

import com.tonywww.dustandash.platform.PlatformConfig;
import com.tonywww.dustandash.platform.PlatformConfig.BooleanValue;
import com.tonywww.dustandash.platform.PlatformIdentifier;
import com.tonywww.dustandash.platform.PlatformRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;

import java.util.function.Supplier;

/**
 * Declares the mod's sounds. What is heard is in {@code sounds.json}: the sound {@code boss.drum} has its own recordings there,
 * and {@code legacy.boss.drum} is the vanilla sound the mod used before it had any. If there was none, that entry has no sounds.
 */
public final class ModSounds {
    /** Goes before the name of a sound for the vanilla one it has replaced. */
    public static final String LEGACY = "legacy.";
    /** Only the client reads it, so everyone hears what they have chosen, whatever the server is set to. */
    public static final BooleanValue USES_LEGACY = PlatformConfig.client()
        .comment("Play the vanilla sounds that the mod used before it had sounds of its own. Changes only what you hear yourself. Default: false")
        .define("useLegacySounds", false);

    private ModSounds() {
    }

    public static void bootstrap() {
    }

    /** Declares the sound {@code path}, which needs two entries in {@code sounds.json}. Call while the mod is constructed. */
    public static Supplier<SoundEvent> register(String path) {
        return PlatformRegistry.register(Registries.SOUND_EVENT, path, () -> SoundEvent.createVariableRangeEvent(PlatformIdentifier.id(path)));
    }
}
