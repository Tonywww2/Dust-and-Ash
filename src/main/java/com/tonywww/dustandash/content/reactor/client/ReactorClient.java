package com.tonywww.dustandash.content.reactor.client;

import com.tonywww.dustandash.content.reactor.ReactorConfig;
import com.tonywww.dustandash.content.reactor.ReactorEntities;
import com.tonywww.dustandash.content.reactor.ReactorItems;
import com.tonywww.dustandash.content.reactor.ReactorMenus;
import com.tonywww.dustandash.content.reactor.ray.GunPlugin;
import com.tonywww.dustandash.content.reactor.ray.NeutronRayGun;
import com.tonywww.dustandash.content.reactor.ray.RayStrike;
import com.tonywww.dustandash.content.reactor.simulator.OpenSimulatorPacket;
import com.tonywww.dustandash.core.text.client.TooltipApi;
import com.tonywww.dustandash.platform.client.PlatformClient;

import java.util.Locale;

import static com.tonywww.dustandash.core.text.ExactValues.number;
import static com.tonywww.dustandash.core.text.ExactValues.percent;
import static com.tonywww.dustandash.core.text.ExactValues.seconds;

/** The client half of the module: screens, the simulator, rays, the neutron bar in tooltips and the mark on full items. */
public final class ReactorClient {
    private ReactorClient() {
    }

    public static void bootstrap() {
        PlatformClient.screen(ReactorMenus.FISSION_REACTOR_CONTROLLER_CONTAINER, FissionReactorControllerScreen::new);
        PlatformClient.screen(ReactorMenus.FISSION_REACTOR_INTERFACE_CONTAINER, FissionReactorInterfaceScreen::new);
        PlatformClient.screen(ReactorMenus.NEUTRON_CONTAINER, NeutronContainerScreen::new);
        PlatformClient.screen(ReactorMenus.BOMBARDMENT_CHAMBER, BombardmentChamberScreen::new);
        OpenSimulatorPacket.MESSAGE.handleOnClient(ReactorSimulatorScreen::open);
        PlatformClient.shape(ReactorEntities.NEUTRON_RAY, NeutronRayShape::of);
        PlatformClient.onItemTooltip(NeutronTooltip::removeLegacyLore);
        PlatformClient.onTooltipPart(NeutronTooltip::of);
        PlatformClient.itemMark(NeutronMark::draw);
        PlatformClient.onSetup(ReactorClient::describeItems);
    }

    private static void describeItems() {
        TooltipApi.plain(ReactorItems.REACTOR_SIMULATOR.get(), "reactor_simulator", 2);
        TooltipApi.exact(ReactorItems.NEUTRON_RAY_GUN.get(), "neutron_ray_gun", 4, new int[]{1, 2, 3}, stack -> new Object[]{
            seconds(NeutronRayGun.INTERVAL), number(ReactorConfig.RAYS.gunDamage()), percent(ReactorConfig.RAYS.gunHealth()), number(NeutronRayGun.cost(stack)),
            number(NeutronRayGun.RANGE), percent(1 - RayStrike.SHARE_BEHIND_TARGET), number(ReactorConfig.RAYS.gunCapacity()), percent(RayStrike.DRY_SHARE)});
        for (GunPlugin.Kind kind : GunPlugin.Kind.values()) {
            TooltipApi.plain(ReactorItems.plugin(kind), "gun_plugin." + kind.name().toLowerCase(Locale.ROOT), 1);
        }
    }
}
