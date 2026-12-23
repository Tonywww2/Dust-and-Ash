package com.tonywww.dustandash.platform;

import com.tonywww.dustandash.platform.network.PlatformNetwork;

import java.util.ArrayList;
import java.util.List;
//? if forge {
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
//?} else {
/*import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
*///?}

/** Loader lifecycle without loader types. Register tasks while the mod is constructed. */
public final class PlatformEvents {
    private static final List<Runnable> COMMON_SETUP = new ArrayList<>();

    private PlatformEvents() {
    }

    /** Runs once after registration, on both physical sides. */
    public static void onCommonSetup(Runnable task) {
        COMMON_SETUP.add(task);
    }

    /** Called once by {@link ModEntrypoint}. */
    static void bind(IEventBus modBus) {
        modBus.addListener(PlatformEvents::setup);
    }

    private static void setup(FMLCommonSetupEvent event) {
        //? if forge {
        event.enqueueWork(PlatformNetwork::register);
        //?}
        COMMON_SETUP.forEach(Runnable::run);
    }
}
