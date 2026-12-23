package com.tonywww.dustandash.content.machine.client;

import com.tonywww.dustandash.content.machine.MachineBlocks;
import com.tonywww.dustandash.content.machine.MachineItems;
import com.tonywww.dustandash.content.machine.MachineMenus;
import com.tonywww.dustandash.content.machine.ash.client.AshCollectorScreen;
import com.tonywww.dustandash.content.machine.centrifuge.CentrifugeAccelerator;
import com.tonywww.dustandash.content.machine.centrifuge.client.CentrifugeScreen;
import com.tonywww.dustandash.content.machine.integrated.client.IntegratedBlockScreen;
import com.tonywww.dustandash.content.machine.ionizer.client.IonizerScreen;
import com.tonywww.dustandash.content.machine.milling.client.AutomaticMillingRecyclerScreen;
import com.tonywww.dustandash.content.machine.milling.client.MillingMachineScreen;
import com.tonywww.dustandash.content.machine.sender.client.ItemSenderScreen;
import com.tonywww.dustandash.core.text.client.TooltipApi;
import com.tonywww.dustandash.platform.client.PlatformClient;
import net.minecraft.world.level.block.Block;

import java.util.List;
import java.util.function.Supplier;

import static com.tonywww.dustandash.core.text.ExactValues.percent;
import static com.tonywww.dustandash.core.text.ExactValues.seconds;

/** The client half of the module: screens and explanations. */
public final class MachineClient {
    private MachineClient() {
    }

    public static void bootstrap() {
        PlatformClient.screen(MachineMenus.INTEGRATED_BLOCK_CONTAINER, IntegratedBlockScreen::new);
        PlatformClient.screen(MachineMenus.ASH_COLLECTOR_CONTAINER, AshCollectorScreen::new);
        PlatformClient.screen(MachineMenus.MILLING_MACHINE_CONTAINER, MillingMachineScreen::new);
        PlatformClient.screen(MachineMenus.AUTOMATIC_MILLING_RECYCLER_CONTAINER, AutomaticMillingRecyclerScreen::new);
        PlatformClient.screen(MachineMenus.CENTRIFUGE_CONTAINER, CentrifugeScreen::new);
        PlatformClient.screen(MachineMenus.IONIZER_CONTAINER, IonizerScreen::new);
        PlatformClient.screen(MachineMenus.ITEM_SENDER_CONTAINER, ItemSenderScreen::new);
        PlatformClient.onSetup(MachineClient::registerTooltips);
    }

    private static void registerTooltips() {
        for (Supplier<Block> block : List.of(MachineBlocks.CENTRIFUGE_ACCELERATOR_1, MachineBlocks.CENTRIFUGE_ACCELERATOR_2,
                MachineBlocks.CENTRIFUGE_ACCELERATOR_3, MachineBlocks.CENTRIFUGE_ACCELERATOR_4)) {
            CentrifugeAccelerator accelerator = (CentrifugeAccelerator) block.get();
            TooltipApi.exact(accelerator.asItem(), "centrifuge_accelerator", 3, new int[]{1},
                stack -> new Object[]{percent(accelerator.getDurationPercent() / 100D)});
        }
        TooltipApi.plain(MachineBlocks.AUTOMATIC_MILLING_RECYCLER.get().asItem(), "automatic_milling_recycler", 4);
        TooltipApi.exact(MachineItems.POSITION_SELECTOR.get(), "position_selector", 2, new int[]{1}, stack -> new Object[]{seconds(10)});
    }
}
