package com.tonywww.dustandash.core;

import com.tonywww.dustandash.core.registry.CoreItems;
import com.tonywww.dustandash.core.sound.ModSounds;
import com.tonywww.dustandash.core.sound.client.LegacySounds;
import com.tonywww.dustandash.core.text.client.TooltipApi;
import com.tonywww.dustandash.platform.Platform;

/** The framework's catalogue: what starts before any content. */
public final class Core {
    private Core() {
    }

    /** Called once by {@code DustAndAsh.init()}. */
    public static void bootstrap() {
        CoreItems.bootstrap();
        ModSounds.bootstrap();
        if (Platform.isPhysicalClient()) {
            TooltipApi.bootstrap();
            LegacySounds.bootstrap();
        }
    }
}
