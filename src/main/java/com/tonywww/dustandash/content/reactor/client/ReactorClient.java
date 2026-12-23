package com.tonywww.dustandash.content.reactor.client;

import com.tonywww.dustandash.content.reactor.ReactorMenus;
import com.tonywww.dustandash.platform.client.PlatformClient;

/** The client half of the module: screens and the neutron bar in tooltips. */
public final class ReactorClient {
    private ReactorClient() {
    }

    public static void bootstrap() {
        PlatformClient.screen(ReactorMenus.FISSION_REACTOR_CONTROLLER_CONTAINER, FissionReactorControllerScreen::new);
        PlatformClient.screen(ReactorMenus.FISSION_REACTOR_INTERFACE_CONTAINER, FissionReactorInterfaceScreen::new);
        PlatformClient.onItemTooltip(NeutronTooltip::removeLegacyLore);
        PlatformClient.onTooltipPart(NeutronTooltip::of);
    }
}
