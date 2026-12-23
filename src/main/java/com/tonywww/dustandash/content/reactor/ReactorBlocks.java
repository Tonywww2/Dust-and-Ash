package com.tonywww.dustandash.content.reactor;

import com.tonywww.dustandash.platform.PlatformRegistry;
import com.tonywww.dustandash.platform.item.PlatformBlocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.function.Supplier;

/** The parts of the fission reactor. */
public final class ReactorBlocks {
    public static final Supplier<Block> FISSION_REACTOR_CONTROLLER = PlatformRegistry.block("fission_reactor_controller", FissionReactorController::new,
        () -> PlatformBlocks.copy(Blocks.STONE).strength(2f, 8f).noOcclusion());

    public static final Supplier<Block> FISSION_REACTOR_CASING = PlatformRegistry.block("fission_reactor_casing", Block::new,
        () -> PlatformBlocks.copy(Blocks.STONE).strength(2f, 4f));

    public static final Supplier<Block> FISSION_REACTOR_COOLING_CELL = PlatformRegistry.block("fission_reactor_cooling_cell", Block::new,
        () -> PlatformBlocks.copy(Blocks.STONE).strength(2f, 4f).noOcclusion());

    public static final Supplier<Block> FISSION_REACTOR_FUEL_CELL = PlatformRegistry.block("fission_reactor_fuel_cell", Block::new,
        () -> PlatformBlocks.copy(Blocks.STONE).strength(2f, 4f).noOcclusion());

    public static final Supplier<Block> FISSION_REACTOR_INTERFACE = PlatformRegistry.block("fission_reactor_interface", FissionReactorInterface::new,
        () -> PlatformBlocks.copy(Blocks.STONE).strength(2f, 4f).noOcclusion());

    private ReactorBlocks() {
    }

    static void bootstrap() {
    }
}
