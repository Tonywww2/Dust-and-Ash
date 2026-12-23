package com.tonywww.dustandash.content.world.client;

import com.tonywww.dustandash.content.world.WorldConfig;
import com.tonywww.dustandash.content.world.WorldItems;
import com.tonywww.dustandash.core.text.client.TooltipApi;
import com.tonywww.dustandash.platform.client.PlatformClient;

import static com.tonywww.dustandash.core.text.ExactValues.number;
import static com.tonywww.dustandash.core.text.ExactValues.percent;
import static com.tonywww.dustandash.core.text.ExactValues.seconds;

/** The client half of the module: the explanations of its items. */
public final class WorldClient {
    private WorldClient() {
    }

    public static void bootstrap() {
        PlatformClient.onSetup(WorldClient::registerTooltips);
    }

    private static void registerTooltips() {
        TooltipApi.exact(WorldItems.HAND_VACUUM.get(), "hand_vacuum", 2, new int[]{1, 2}, stack -> new Object[]{
            percent(WorldConfig.VACUUMS.handVacuumSuccessRate.get()), seconds(15), seconds(10)});
        TooltipApi.exact(WorldItems.IRON_VACUUM.get(), "iron_vacuum", 2, new int[]{1, 2}, stack -> new Object[]{
            percent(WorldConfig.VACUUMS.ironVacuumConsumeRate.get()), seconds(5)});
        TooltipApi.exact(WorldItems.RAIN_CRYSTAL.get(), "rain_crystal", 2, new int[]{2}, stack -> new Object[]{number(1), seconds(200)});
        TooltipApi.exact(WorldItems.SUN_CRYSTAL.get(), "sun_crystal", 2, new int[]{2}, stack -> new Object[]{number(1), seconds(200)});
        TooltipApi.plain(WorldItems.ECHO_ACTIVATOR.get(), "echo_activator", 2);
    }
}
