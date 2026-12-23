package com.tonywww.dustandash.content.machine;

import com.tonywww.dustandash.content.machine.ash.AshCollectorEntity;
import com.tonywww.dustandash.content.machine.centrifuge.CentrifugeEntity;
import com.tonywww.dustandash.content.machine.integrated.IntegratedBlockEntity;
import com.tonywww.dustandash.content.machine.ionizer.IonizerEntity;
import com.tonywww.dustandash.content.machine.milling.AutomaticMillingRecyclerEntity;
import com.tonywww.dustandash.content.machine.milling.MillingMachineEntity;
import com.tonywww.dustandash.content.machine.sender.ItemSenderEntity;
import com.tonywww.dustandash.platform.PlatformRegistry;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.function.Supplier;

/** What the machines keep and do. */
public final class MachineBlockEntities {
    public static final Supplier<BlockEntityType<IntegratedBlockEntity>> INTEGRATED_BLOCK_ENTITY = PlatformRegistry.blockEntity("integrated_block", IntegratedBlockEntity::new, MachineBlocks.INTEGRATED_BLOCK);
    public static final Supplier<BlockEntityType<AshCollectorEntity>> ASH_COLLECTOR_ENTITY = PlatformRegistry.blockEntity("ash_collector", AshCollectorEntity::new, MachineBlocks.ASH_COLLECTOR);
    public static final Supplier<BlockEntityType<MillingMachineEntity>> MILLING_MACHINE_ENTITY = PlatformRegistry.blockEntity("milling_machine", MillingMachineEntity::new, MachineBlocks.MILLING_MACHINE);
    public static final Supplier<BlockEntityType<AutomaticMillingRecyclerEntity>> AUTOMATIC_MILLING_RECYCLER_ENTITY = PlatformRegistry.blockEntity("automatic_milling_recycler", AutomaticMillingRecyclerEntity::new, MachineBlocks.AUTOMATIC_MILLING_RECYCLER);
    public static final Supplier<BlockEntityType<CentrifugeEntity>> CENTRIFUGE_ENTITY = PlatformRegistry.blockEntity("centrifuge", CentrifugeEntity::new, MachineBlocks.CENTRIFUGE);
    public static final Supplier<BlockEntityType<IonizerEntity>> IONIZER_ENTITY = PlatformRegistry.blockEntity("ionizer", IonizerEntity::new, MachineBlocks.IONIZER);
    public static final Supplier<BlockEntityType<ItemSenderEntity>> ITEM_SENDER_ENTITY = PlatformRegistry.blockEntity("item_sender", ItemSenderEntity::new, MachineBlocks.ITEM_SENDER);

    private MachineBlockEntities() {
    }

    static void bootstrap() {
    }
}
