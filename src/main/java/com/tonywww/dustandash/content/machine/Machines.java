package com.tonywww.dustandash.content.machine;

import com.tonywww.dustandash.content.machine.centrifuge.CentrifugeRecipe;
import com.tonywww.dustandash.content.machine.client.MachineClient;
import com.tonywww.dustandash.content.machine.integrated.IntegratedBlockRecipe;
import com.tonywww.dustandash.content.machine.ionizer.IonizerRecipe;
import com.tonywww.dustandash.content.machine.milling.MillingMachineRecipe;
import com.tonywww.dustandash.content.machine.sender.ItemSenderSavePacket;
import com.tonywww.dustandash.platform.Platform;
import com.tonywww.dustandash.platform.machine.PlatformCapabilities;

import java.util.List;

/** The machines with their recipes, menus and network messages. */
public final class Machines {
    private Machines() {
    }

    public static void bootstrap() {
        MachineBlocks.bootstrap();
        MachineItems.bootstrap();
        MachineConfig.bootstrap();
        MachineBlockEntities.bootstrap();
        MachineMenus.bootstrap();
        MachineSounds.bootstrap();
        IntegratedBlockRecipe.bootstrap();
        MillingMachineRecipe.bootstrap();
        CentrifugeRecipe.bootstrap();
        IonizerRecipe.bootstrap();
        ItemSenderSavePacket.bootstrap();
        List.of(MachineBlockEntities.INTEGRATED_BLOCK_ENTITY, MachineBlockEntities.ASH_COLLECTOR_ENTITY,
            MachineBlockEntities.MILLING_MACHINE_ENTITY, MachineBlockEntities.AUTOMATIC_MILLING_RECYCLER_ENTITY,
            MachineBlockEntities.CENTRIFUGE_ENTITY, MachineBlockEntities.IONIZER_ENTITY,
            MachineBlockEntities.ITEM_SENDER_ENTITY).forEach(PlatformCapabilities::exposeItems);
        if (Platform.isPhysicalClient()) {
            MachineClient.bootstrap();
        }
    }
}
