package com.tonywww.dustandash.content.material;

import com.tonywww.dustandash.platform.PlatformRegistry;
import com.tonywww.dustandash.platform.item.PlatformBlocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;

import java.util.function.Supplier;

/** Blocks that are only material or decoration. */
public final class MaterialBlocks {
    public static final Supplier<Block> ENERGIZED_COBBLESTONE = PlatformRegistry.block("energized_cobblestone", Block::new,
        () -> PlatformBlocks.copy(Blocks.STONE).requiresCorrectToolForDrops().strength(2f, 5f).lightLevel(state -> 4));

    public static final Supplier<Block> LOG_PILE = PlatformRegistry.block("log_pile", RotatedPillarBlock::new,
        () -> PlatformBlocks.sound(PlatformBlocks.copy(Blocks.STONE).strength(2f), PlatformBlocks.Sound.WOOD));

    public static final Supplier<Block> SMOOTH_COBBLESTONE = PlatformRegistry.block("smooth_cobblestone", Block::new,
        () -> PlatformBlocks.copy(Blocks.STONE).requiresCorrectToolForDrops().strength(1.5F, 6.0F));

    public static final Supplier<Block> BLOCK_OF_ASH_STEEL = PlatformRegistry.block("block_of_ash_steel", Block::new,
        () -> PlatformBlocks.sound(PlatformBlocks.copy(Blocks.STONE).strength(2f), PlatformBlocks.Sound.WOOD));

    public static final Supplier<Block> TITANIUM_SAND_BLOCK = PlatformRegistry.block("titanium_sand_block", Block::new,
        () -> PlatformBlocks.sound(PlatformBlocks.copy(Blocks.STONE).strength(1f, 6f), PlatformBlocks.Sound.STONE));

    public static final Supplier<Block> COOLED_MAGMA_BLOCK = PlatformRegistry.block("cooled_magma_block", Block::new,
        () -> PlatformBlocks.sound(PlatformBlocks.copy(Blocks.STONE).requiresCorrectToolForDrops(), PlatformBlocks.Sound.STONE));

    public static final Supplier<Block> NETHERITE_MUD = PlatformRegistry.block("netherite_mud", Block::new,
        () -> PlatformBlocks.copy(Blocks.STONE).requiresCorrectToolForDrops().strength(50f, 1200f));

    public static final Supplier<Block> COBBLESTONE_WITH_MOSS = PlatformRegistry.block("cobblestone_with_moss", Block::new,
        () -> PlatformBlocks.copy(Blocks.STONE).requiresCorrectToolForDrops().strength(1f, 2f));

    public static final Supplier<Block> STRENGTHENED_CEMENT = PlatformRegistry.block("strengthened_cement", Block::new,
        () -> PlatformBlocks.copy(Blocks.STONE).strength(2f, 4f).noOcclusion());

    public static final Supplier<Block> BRACKET = PlatformRegistry.block("bracket", Bracket::new,
        () -> PlatformBlocks.copy(Blocks.IRON_BLOCK).strength(2f, 4f).noOcclusion());

    private MaterialBlocks() {
    }

    static void bootstrap() {
    }
}
