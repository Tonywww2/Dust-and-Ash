package com.tonywww.dustandash.platform;

import com.tonywww.dustandash.DustAndAsh;
import com.tonywww.dustandash.core.ModInfo;
import com.tonywww.dustandash.platform.client.PlatformClient;
import com.tonywww.dustandash.platform.client.PlatformKeys;
import com.tonywww.dustandash.platform.dev.PlatformGameTests;
import com.tonywww.dustandash.platform.entity.PlatformEntityEvents;
import com.tonywww.dustandash.platform.level.PlatformLevelEvents;
import com.tonywww.dustandash.platform.machine.PlatformCapabilities;
import com.tonywww.dustandash.platform.player.PlatformPlayerEvents;
import com.tonywww.dustandash.platform.recipe.PlatformRecipes;
//? if forge {
import com.tonywww.dustandash.dev.DataRun;
import com.tonywww.dustandash.platform.datagen.PlatformDatagen;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
//?} else {
/*import com.tonywww.dustandash.platform.client.AimPose;
import com.tonywww.dustandash.platform.network.PlatformNetwork;
import com.tonywww.dustandash.platform.recipe.CustomDataIngredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
*///?}
//? if neoforge && <26.1 {
/*import com.tonywww.dustandash.platform.equipment.client.GeoSwordRendering;
import com.tonywww.dustandash.platform.illumiarm.client.IllumiarmRendering;
*///?}

/**
 * Loader entrypoint. It owns the {@code @Mod} annotation and the mod event bus, binds the platform half of every layer and
 * starts the mod in {@link DustAndAsh#init()}, which never sees a loader type. With {@link DustAndAsh} it is the entry
 * module of {@code src/test/resources/architecture/layers.txt}: it may use every layer, and nothing below the outer layer may use it.
 */
@Mod(ModInfo.MOD_ID)
public final class ModEntrypoint {
    //? if forge {
    public ModEntrypoint() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
    //?} else {
    /*public ModEntrypoint(IEventBus modBus, ModContainer container) {
    *///?}
        PlatformEvents.bind(modBus);
        PlatformPlayerEvents.bind();
        PlatformLevelEvents.bind();
        PlatformEntityEvents.bind();
        PlatformCapabilities.bind(modBus);
        PlatformRecipes.bindSync();
        //? if neoforge {
        /*PlatformNetwork.bind(modBus);
        CustomDataIngredient.bind(modBus);
        *///?}
        if (Platform.isPhysicalClient()) {
            PlatformClient.bind(modBus);
            PlatformKeys.bind(modBus);
            //? if neoforge && <26.1 {
            /*GeoSwordRendering.bind(modBus);
            IllumiarmRendering.bind(modBus);
            *///?}
            //? if neoforge {
            /*AimPose.bind(modBus);
            *///?}
        }
        if (Platform.isDevelopment()) {
            PlatformGameTests.bind(modBus);
            //? if forge {
            DataRun.register();
            PlatformDatagen.bind(modBus);
            //?}
        }
        DustAndAsh.init();
        //? if forge {
        PlatformConfig.register(modBus);
        //?} else {
        /*PlatformConfig.register(modBus, container);
        *///?}
        PlatformRegistry.bind(modBus);
    }
}
