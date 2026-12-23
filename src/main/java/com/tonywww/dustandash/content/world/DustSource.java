package com.tonywww.dustandash.content.world;

import com.tonywww.dustandash.content.material.ModTags;
import com.tonywww.dustandash.platform.level.PlatformLevels;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Lets dust settle on the blocks below it, a little with each random tick. */
public class DustSource extends Block {
    private static final float SMOKE_CHANCE = 0.3F;

    public DustSource(Properties properties) {
        super(properties);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextDouble() < SMOKE_CHANCE) {
            level.addParticle(ParticleTypes.SMOKE,
                pos.getX() + random.nextDouble(), pos.getY() + 1.1D, pos.getZ() + random.nextDouble(),
                (random.nextDouble() - 0.05D) * 0.2, -0.075D, (random.nextDouble() - 0.50D) * 0.2);
        }
        super.animateTick(state, level, pos, random);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextDouble() < WorldConfig.DUST.dustSourceChancePerTick.get()) {
            settle(level, pos, random);
        }
        super.randomTick(state, level, pos, random);
    }

    private static void settle(ServerLevel level, BlockPos source, RandomSource random) {
        double chance = WorldConfig.DUST.dustSourceChancePerBlock.get();
        int height = WorldConfig.DUST.dustSourceHeight.get();
        int radius = WorldConfig.DUST.dustSourceRadius.get();
        for (int y = Math.max(PlatformLevels.minY(level), source.getY() - height); y < source.getY(); y++) {
            for (int x = source.getX() - radius; x <= source.getX() + radius; x++) {
                for (int z = source.getZ() - radius; z <= source.getZ() + radius; z++) {
                    BlockPos ground = new BlockPos(x, y, z);
                    BlockPos above = ground.above();
                    if (level.getBlockState(above).is(Blocks.AIR) && collectsDust(level.getBlockState(ground)) && random.nextDouble() < chance) {
                        level.setBlock(above, WorldBlocks.DUST.get().defaultBlockState(), 2);
                        level.updateNeighborsAt(above, WorldBlocks.DUST.get());
                    }
                }
            }
        }
    }

    private static boolean collectsDust(BlockState ground) {
        return ground.is(ModTags.Blocks.DUST_ABLE) && !ground.is(ModTags.Blocks.NOT_DUST_ABLE);
    }
}
