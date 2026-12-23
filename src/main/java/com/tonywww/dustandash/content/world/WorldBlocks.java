package com.tonywww.dustandash.content.world;

import com.tonywww.dustandash.platform.PlatformRegistry;
import com.tonywww.dustandash.platform.item.PlatformBlocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.function.Supplier;

/** The dust that settles in the world and its source. */
public final class WorldBlocks {
    public static final Supplier<Block> DUST_SOURCE = PlatformRegistry.block("dust_source", DustSource::new,
        () -> PlatformBlocks.copy(Blocks.DIRT).requiresCorrectToolForDrops().strength(2f, 2f).randomTicks().noOcclusion());

    public static final Supplier<Block> DUST = PlatformRegistry.block("dust", Dust::new,
        () -> PlatformBlocks.noCollision(PlatformBlocks.copy(Blocks.SNOW).strength(1f, 1f).noOcclusion()));

    private WorldBlocks() {
    }

    static void bootstrap() {
    }
}
