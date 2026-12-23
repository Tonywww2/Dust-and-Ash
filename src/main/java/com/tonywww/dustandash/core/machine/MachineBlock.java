package com.tonywww.dustandash.core.machine;

import com.tonywww.dustandash.core.ModInfo;
import com.tonywww.dustandash.platform.machine.PlatformMachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;
import java.util.function.Supplier;

/** A machine: it faces the player who placed it, opens its menu on use and drops its items when it is removed. */
public abstract class MachineBlock<T extends BlockEntity & MenuProvider & DroppableInventory> extends PlatformMachineBlock {
    public static final Property<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

    private final Class<T> blockEntityClass;
    private final Supplier<BlockEntityType<T>> blockEntityType;
    @Nullable
    private final BlockEntityTicker<T> serverTicker;
    private final VoxelShape shape;

    /** A machine as large as a block. */
    protected MachineBlock(Properties properties, Function<Properties, ? extends PlatformMachineBlock> factory, Class<T> blockEntityClass,
                           Supplier<BlockEntityType<T>> blockEntityType, @Nullable BlockEntityTicker<T> serverTicker) {
        this(properties, factory, blockEntityClass, blockEntityType, serverTicker, Shapes.block());
    }

    /** {@code serverTicker} runs once per tick on the server; without one the machine only reacts. */
    protected MachineBlock(Properties properties, Function<Properties, ? extends PlatformMachineBlock> factory, Class<T> blockEntityClass,
                           Supplier<BlockEntityType<T>> blockEntityType, @Nullable BlockEntityTicker<T> serverTicker, VoxelShape shape) {
        super(properties, factory);
        this.blockEntityClass = blockEntityClass;
        this.blockEntityType = blockEntityType;
        this.serverTicker = serverTicker;
        this.shape = shape;
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return blockEntityType.get().create(pos, state);
    }

    @Nullable
    @Override
    public <E extends BlockEntity> BlockEntityTicker<E> getTicker(Level level, BlockState state, BlockEntityType<E> type) {
        return level.isClientSide() || serverTicker == null ? null : createTickerHelper(type, blockEntityType.get(), serverTicker);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected InteractionResult onMachineUse(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntityClass.isInstance(blockEntity) && player instanceof ServerPlayer serverPlayer) {
            openMenu(serverPlayer, blockEntityClass.cast(blockEntity), pos);
            return InteractionResult.CONSUME;
        }
        ModInfo.LOGGER.warn("Missing {} at machine position {}", blockEntityClass.getSimpleName(), pos);
        return InteractionResult.PASS;
    }

    @Override
    protected void onMachineRemoved(Level level, BlockPos pos) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntityClass.isInstance(blockEntity)) {
            Containers.dropContents(level, pos, blockEntityClass.cast(blockEntity).getDroppableInventory());
            level.updateNeighbourForOutputSignal(pos, this);
        }
    }
}
