package com.tonywww.dustandash.core.sound.client;

import com.tonywww.dustandash.core.sound.ModSounds;
import com.tonywww.dustandash.platform.client.PlatformSounds;

/** Plays the vanilla sounds in place of the mod's while the player wants them. */
public final class LegacySounds {
    private LegacySounds() {
    }

    public static void bootstrap() {
        PlatformSounds.redirect(name -> ModSounds.USES_LEGACY.get() ? ModSounds.LEGACY + name : name);
    }
}
