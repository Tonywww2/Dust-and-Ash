package com.tonywww.dustandash.content.reactor.ray;

import com.tonywww.dustandash.content.reactor.ReactorBlockEntities;
import com.tonywww.dustandash.platform.machine.PlatformMachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The end of a beam of neutrons. They come in at the back, and as long as there is a redstone signal they leave at the front as a ray
 * that goes through everything but water.
 */
public class DeathRay extends PlatformMachineBlock {
    public static final Property<Direction> FACING = BlockStateProperties.FACING;
    public static final Property<Boolean> LIT = BlockStateProperties.LIT;
    public static final double RANGE = 64;
    private static final int LIGHT = 12;
    /** From the middle of the block to its front. */
    private static final double MUZZLE = 0.51;

    public DeathRay(Properties properties) {
        super(properties, DeathRay::new);
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    public static int light(BlockState state) {
        return state.getValue(LIT) ? LIGHT : 0;
    }

    static List<Vec3> way(Level level, BlockPos pos, Direction facing) {
        Vec3 direction = NeutronRayEntity.direction(facing);
        return NeutronRay.straight(level, Vec3.atCenterOf(pos).add(direction.scale(MUZZLE)), direction, RANGE);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return ReactorBlockEntities.DEATH_RAY_ENTITY.get().create(pos, state);
    }

    @Nullable
    @Override
    public <E extends BlockEntity> BlockEntityTicker<E> getTicker(Level level, BlockState state, BlockEntityType<E> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ReactorBlockEntities.DEATH_RAY_ENTITY.get(), DeathRayEntity::tick);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /** It has no menu. */
    @Override
    protected InteractionResult onMachineUse(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return InteractionResult.PASS;
    }

    /** It holds nothing. */
    @Override
    protected void onMachineRemoved(Level level, BlockPos pos) {
    }
}
