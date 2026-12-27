package com.tonywww.dustandash.platform.item;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
//? if forge {
import net.minecraft.world.InteractionHand;
//?}

/** A block without a block entity that does something when a player uses it. */
public abstract class PlatformUsableBlock extends Block {
    protected PlatformUsableBlock(Properties properties) {
        super(properties);
    }

    /** A player uses the block; runs on both sides. {@link InteractionResult#PASS} leaves it to the item in the hand. */
    protected abstract InteractionResult onUse(BlockState state, Level level, BlockPos pos, Player player);

    //? if forge {
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return hand == InteractionHand.MAIN_HAND ? onUse(state, level, pos, player) : InteractionResult.PASS;
    }
    //?} else {
    /*@Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return onUse(state, level, pos, player);
    }
    *///?}
}
