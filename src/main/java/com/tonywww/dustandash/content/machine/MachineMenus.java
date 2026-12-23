package com.tonywww.dustandash.content.machine;

import com.tonywww.dustandash.content.machine.ash.AshCollectorContainerMenu;
import com.tonywww.dustandash.content.machine.centrifuge.CentrifugeContainerMenu;
import com.tonywww.dustandash.content.machine.integrated.IntegratedBlockContainerMenu;
import com.tonywww.dustandash.content.machine.ionizer.IonizerContainerMenu;
import com.tonywww.dustandash.content.machine.milling.AutomaticMillingRecyclerMenu;
import com.tonywww.dustandash.content.machine.milling.MillingMachineContainerMenu;
import com.tonywww.dustandash.content.machine.sender.ItemSenderContainerMenu;
import com.tonywww.dustandash.platform.gui.PlatformMenus;
import net.minecraft.world.inventory.MenuType;

import java.util.function.Supplier;

/** The menus of the machines. */
public final class MachineMenus {
    public static final Supplier<MenuType<IntegratedBlockContainerMenu>> INTEGRATED_BLOCK_CONTAINER = PlatformMenus.register("integrated_block_container", IntegratedBlockContainerMenu::new);
    public static final Supplier<MenuType<AshCollectorContainerMenu>> ASH_COLLECTOR_CONTAINER = PlatformMenus.register("ash_collector_container", AshCollectorContainerMenu::new);
    public static final Supplier<MenuType<MillingMachineContainerMenu>> MILLING_MACHINE_CONTAINER = PlatformMenus.register("milling_machine_container", MillingMachineContainerMenu::new);
    public static final Supplier<MenuType<AutomaticMillingRecyclerMenu>> AUTOMATIC_MILLING_RECYCLER_CONTAINER = PlatformMenus.register("automatic_milling_recycler_container", AutomaticMillingRecyclerMenu::new);
    public static final Supplier<MenuType<CentrifugeContainerMenu>> CENTRIFUGE_CONTAINER = PlatformMenus.register("centrifuge_container", CentrifugeContainerMenu::new);
    public static final Supplier<MenuType<IonizerContainerMenu>> IONIZER_CONTAINER = PlatformMenus.register("ionizer_container", IonizerContainerMenu::new);
    public static final Supplier<MenuType<ItemSenderContainerMenu>> ITEM_SENDER_CONTAINER = PlatformMenus.register("item_sender_container", ItemSenderContainerMenu::new);

    private MachineMenus() {
    }

    static void bootstrap() {
    }
}
