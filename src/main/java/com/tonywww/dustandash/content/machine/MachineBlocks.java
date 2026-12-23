package com.tonywww.dustandash.content.machine;

import com.tonywww.dustandash.content.machine.ash.AshCollector;
import com.tonywww.dustandash.content.machine.centrifuge.Centrifuge;
import com.tonywww.dustandash.content.machine.centrifuge.CentrifugeAccelerator;
import com.tonywww.dustandash.content.machine.integrated.IntegratedBlock;
import com.tonywww.dustandash.content.machine.ionizer.Ionizer;
import com.tonywww.dustandash.content.machine.milling.AutomaticMillingRecycler;
import com.tonywww.dustandash.content.machine.milling.MillingMachine;
import com.tonywww.dustandash.content.machine.sender.ItemSender;
import com.tonywww.dustandash.platform.PlatformRegistry;
import com.tonywww.dustandash.platform.item.PlatformBlocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.function.Supplier;

/** Machines, their upgrades and the frames of the integrated block. */
public final class MachineBlocks {
    public static final Supplier<Block> INTEGRATED_BLOCK = PlatformRegistry.block("integrated_block", IntegratedBlock::new,
        () -> PlatformBlocks.copy(Blocks.GLASS).strength(3f, 8f).noOcclusion());

    public static final Supplier<Block> ASH_COLLECTOR = PlatformRegistry.block("ash_collector", AshCollector::new,
        () -> PlatformBlocks.copy(Blocks.STONE).strength(2f, 8f).noOcclusion());

    public static final Supplier<Block> MILLING_MACHINE = PlatformRegistry.block("milling_machine", MillingMachine::new,
        () -> PlatformBlocks.copy(Blocks.STONE).strength(2f, 8f).noOcclusion());

    public static final Supplier<Block> CENTRIFUGE = PlatformRegistry.block("centrifuge", Centrifuge::new,
        () -> PlatformBlocks.copy(Blocks.STONE).strength(2f, 8f).noOcclusion());

    public static final Supplier<Block> CENTRIFUGE_ACCELERATOR_1 = PlatformRegistry.block("centrifuge_accelerator_1", properties -> new CentrifugeAccelerator(properties, 1, 65),
        () -> PlatformBlocks.copy(Blocks.IRON_BLOCK).strength(2f, 8f).noOcclusion());

    public static final Supplier<Block> CENTRIFUGE_ACCELERATOR_2 = PlatformRegistry.block("centrifuge_accelerator_2", properties -> new CentrifugeAccelerator(properties, 2, 35),
        () -> PlatformBlocks.copy(Blocks.IRON_BLOCK).strength(2f, 8f).noOcclusion());

    public static final Supplier<Block> CENTRIFUGE_ACCELERATOR_3 = PlatformRegistry.block("centrifuge_accelerator_3", properties -> new CentrifugeAccelerator(properties, 3, 15),
        () -> PlatformBlocks.copy(Blocks.IRON_BLOCK).strength(2f, 8f).noOcclusion());

    public static final Supplier<Block> CENTRIFUGE_ACCELERATOR_4 = PlatformRegistry.block("centrifuge_accelerator_4", properties -> new CentrifugeAccelerator(properties, 4, 10),
        () -> PlatformBlocks.copy(Blocks.IRON_BLOCK).strength(2f, 8f).noOcclusion());

    public static final Supplier<Block> AUTOMATIC_MILLING_RECYCLER = PlatformRegistry.block("automatic_milling_recycler", AutomaticMillingRecycler::new,
        () -> PlatformBlocks.copy(Blocks.STONE).strength(2f, 8f).noOcclusion());

    public static final Supplier<Block> IONIZER = PlatformRegistry.block("ionizer", Ionizer::new,
        () -> PlatformBlocks.copy(Blocks.STONE).strength(2f, 8f).noOcclusion());

    public static final Supplier<Block> ITEM_SENDER = PlatformRegistry.block("item_sender", ItemSender::new,
        () -> PlatformBlocks.copy(Blocks.STONE).strength(2f, 8f).noOcclusion());

    public static final Supplier<Block> INTEGRATED_FRAME_1 = PlatformRegistry.block("integrated_frame_1", Block::new,
        () -> PlatformBlocks.sound(PlatformBlocks.copy(Blocks.IRON_BLOCK).strength(15f, 1200f), PlatformBlocks.Sound.STONE));

    public static final Supplier<Block> INTEGRATED_FRAME_2 = PlatformRegistry.block("integrated_frame_2", Block::new,
        () -> PlatformBlocks.sound(PlatformBlocks.copy(Blocks.IRON_BLOCK).strength(30f, 1200f), PlatformBlocks.Sound.STONE));

    public static final Supplier<Block> INTEGRATED_FRAME_3 = PlatformRegistry.block("integrated_frame_3", Block::new,
        () -> PlatformBlocks.sound(PlatformBlocks.copy(Blocks.IRON_BLOCK).strength(45f, 1200f), PlatformBlocks.Sound.STONE));

    private MachineBlocks() {
    }

    static void bootstrap() {
    }
}
