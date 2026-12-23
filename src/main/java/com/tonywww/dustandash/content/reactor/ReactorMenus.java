package com.tonywww.dustandash.content.reactor;

import com.tonywww.dustandash.platform.gui.PlatformMenus;
import net.minecraft.world.inventory.MenuType;

import java.util.function.Supplier;

/** The menus of the reactor. */
public final class ReactorMenus {
    public static final Supplier<MenuType<FissionReactorControllerContainerMenu>> FISSION_REACTOR_CONTROLLER_CONTAINER = PlatformMenus.register("fission_reactor_controller_container", FissionReactorControllerContainerMenu::new);
    public static final Supplier<MenuType<FissionReactorInterfaceContainerMenu>> FISSION_REACTOR_INTERFACE_CONTAINER = PlatformMenus.register("fission_reactor_interface_container", FissionReactorInterfaceContainerMenu::new);

    private ReactorMenus() {
    }

    static void bootstrap() {
    }
}
