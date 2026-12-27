package com.tonywww.dustandash.content.reactor;

import com.tonywww.dustandash.content.reactor.chamber.BombardmentRecipe;
import com.tonywww.dustandash.content.reactor.client.ReactorClient;
import com.tonywww.dustandash.content.reactor.radiation.Radioactivity;
import com.tonywww.dustandash.content.reactor.simulator.OpenSimulatorPacket;
import com.tonywww.dustandash.content.reactor.simulator.SaveDesignPacket;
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
        ReactorEntities.bootstrap();
        ReactorSounds.bootstrap();
        Radioactivity.bootstrap();
        ReactorMenus.bootstrap();
        BombardmentRecipe.bootstrap();
        OpenSimulatorPacket.bootstrap();
        SaveDesignPacket.bootstrap();
        PlatformCapabilities.exposeItems(ReactorBlockEntities.FISSION_REACTOR_INTERFACE_ENTITY);
        PlatformCapabilities.exposeItems(ReactorBlockEntities.NEUTRON_CONTAINER_ENTITY);
        PlatformCapabilities.exposeItems(ReactorBlockEntities.BOMBARDMENT_CHAMBER_ENTITY);
        PlatformCapabilities.exposeEnergy(ReactorBlockEntities.FISSION_REACTOR_CONTROLLER_ENTITY);
        if (Platform.isPhysicalClient()) {
            ReactorClient.bootstrap();
        }
    }
}
