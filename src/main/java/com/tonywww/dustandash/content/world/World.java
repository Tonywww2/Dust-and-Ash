package com.tonywww.dustandash.content.world;

import com.tonywww.dustandash.content.world.client.WorldClient;
import com.tonywww.dustandash.platform.Platform;

/** Dust in the world and the tools that act on the world. */
public final class World {
    private World() {
    }

    public static void bootstrap() {
        WorldBlocks.bootstrap();
        WorldItems.bootstrap();
        WorldSounds.bootstrap();
        WorldConfig.bootstrap();
        if (Platform.isPhysicalClient()) {
            WorldClient.bootstrap();
        }
    }
}
