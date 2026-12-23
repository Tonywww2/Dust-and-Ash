package com.tonywww.dustandash.content.reactor;

import com.tonywww.dustandash.content.reactor.client.ReactorClient;
import com.tonywww.dustandash.platform.Platform;
import com.tonywww.dustandash.platform.machine.PlatformCapabilities;

/** The fission reactor: its blocks, its fuel and its simulation. */
public final class Reactor {
    private Reactor() {
    }

    public static void bootstrap() {
        ReactorBlocks.bootstrap();
        ReactorItems.bootstrap();
        ReactorConfig.bootstrap();
        ReactorBlockEntities.bootstrap();
        ReactorMenus.bootstrap();
        PlatformCapabilities.exposeItems(ReactorBlockEntities.FISSION_REACTOR_INTERFACE_ENTITY);
        PlatformCapabilities.exposeItems(ReactorBlockEntities.FISSION_REACTOR_CONTROLLER_ENTITY);
        PlatformCapabilities.exposeEnergy(ReactorBlockEntities.FISSION_REACTOR_CONTROLLER_ENTITY);
        if (Platform.isPhysicalClient()) {
            ReactorClient.bootstrap();
        }
    }
}
