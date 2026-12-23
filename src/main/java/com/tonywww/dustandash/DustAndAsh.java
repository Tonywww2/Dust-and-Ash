package com.tonywww.dustandash;

import com.tonywww.dustandash.compat.Compat;
import com.tonywww.dustandash.content.Content;
import com.tonywww.dustandash.content.machine.MachineBlocks;
import com.tonywww.dustandash.core.Core;
import com.tonywww.dustandash.core.ModInfo;
import com.tonywww.dustandash.dev.Dev;
import com.tonywww.dustandash.platform.Platform;
import com.tonywww.dustandash.platform.PlatformEvents;

/**
 * Starts the mod: framework, content, integrations and, in the development environment, the game tests. The loader calls
 * {@link com.tonywww.dustandash.platform.ModEntrypoint}, which calls {@link #init()}. Nothing outside the package
 * {@code platform} contains loader imports, Stonecutter conditions or version-specific Minecraft APIs (docs/ARCHITECTURE.md).
 */
public final class DustAndAsh {
    private DustAndAsh() {
    }

    /** Called once while the mod is constructed. */
    public static void init() {
        Core.bootstrap();
        Content.bootstrap();
        Compat.bootstrap();
        if (Platform.isDevelopment()) {
            Dev.bootstrap();
        }
        PlatformEvents.onCommonSetup(() -> ModInfo.LOGGER.info("Dust and Ash >> {}", MachineBlocks.INTEGRATED_BLOCK.get()));
    }
}
