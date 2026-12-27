package com.tonywww.dustandash.platform.level;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Function;
//? if <26.1 {
import net.minecraft.world.level.LevelAccessor;
//?} else {
/*import net.minecraft.world.level.ScheduledTickAccess;
*///?}
//? if neoforge && <26.4 {
/*import com.mojang.serialization.MapCodec;
*///?}
//? if neoforge && <26.1 {
/*import net.minecraft.world.ItemInteractionResult;
*///?}

/**
 * Base of plants with a block entity. They stand on the block below and break without it, and what they drop depends on what the
 * block entity knows instead of on a loot table.
 */
public abstract class PlatformPlantBlock extends BaseEntityBlock {
    //? if neoforge && <26.4 {
    /*private final MapCodec<? extends BaseEntityBlock> codec;
    *///?}

    protected PlatformPlantBlock(Properties properties, Function<Properties, ? extends PlatformPlantBlock> factory) {
        super(properties);
        //? if neoforge && <26.4 {
        /*this.codec = simpleCodec(factory);
        *///?}
    }

    /** Whether it can stand on {@code ground}. */
    protected abstract boolean growsOn(BlockState ground);

    /** A player clicks on it with {@code held}, which may be empty; runs on both sides. False lets the item do what it does. */
    protected abstract boolean onUse(BlockState state, Level level, BlockPos pos, Player player, ItemStack held);

    /** What is left of it. */
    protected abstract List<ItemStack> drops(BlockState state, @Nullable BlockEntity blockEntity, RandomSource random);

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return growsOn(level.getBlockState(pos.below()));
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return drops(state, params.getOptionalParameter(LootContextParams.BLOCK_ENTITY), params.getLevel().getRandom());
    }

    //? if <26.1 {
    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        return state.canSurvive(level, pos) ? super.updateShape(state, side, neighbour, level, pos, neighbourPos) : Blocks.AIR.defaultBlockState();
    }
    //?} else {
    /*@Override
    public BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos neighbourPos,
                                  BlockState neighbour, RandomSource random) {
        return state.canSurvive(level, pos) ? super.updateShape(state, level, ticks, pos, side, neighbourPos, neighbour, random) : Blocks.AIR.defaultBlockState();
    }
    *///?}

    //? if forge {
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return onUse(state, level, pos, player, player.getItemInHand(hand)) ? InteractionResult.sidedSuccess(level.isClientSide()) : InteractionResult.PASS;
    }
    //?}

    //? if neoforge && <26.1 {
    /*@Override
    protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return onUse(state, level, pos, player, held) ? ItemInteractionResult.sidedSuccess(level.isClientSide()) : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
    *///?}

    //? if >=26.1 {
    /*@Override
    protected InteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return onUse(state, level, pos, player, held) ? InteractionResult.SUCCESS : InteractionResult.TRY_WITH_EMPTY_HAND;
    }
    *///?}

    //? if neoforge && <26.4 {
    /*@Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return codec;
    }
    *///?}
}
