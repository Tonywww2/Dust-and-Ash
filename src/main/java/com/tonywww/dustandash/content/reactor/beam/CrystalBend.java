package com.tonywww.dustandash.content.reactor.beam;

import com.tonywww.dustandash.platform.item.PlatformBlocks;
import com.tonywww.dustandash.platform.item.PlatformUsableBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;

/**
 * A corner of the tube with a crystal that sends the neutrons around it. One opening is at {@link #FACING}, the other one of
 * the four at a right angle to it. An empty hand turns the other opening.
 */
public class CrystalBend extends PlatformUsableBlock implements NeutronMirror {
    public static final Property<Direction> FACING = BlockStateProperties.FACING;
    public static final IntegerProperty TURN = IntegerProperty.create("turn", 0, 3);
    private static final VoxelShape SHAPE = Block.box(2, 2, 2, 14, 14, 14);

    public CrystalBend(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(TURN, 0));
    }

    /** The four directions at a right angle to {@code facing}, in the order of {@link #TURN}. */
    private static List<Direction> sides(Direction facing) {
        return Arrays.stream(Direction.values()).filter(side -> side.getAxis() != facing.getAxis()).toList();
    }

    /** The bend with these two openings, which are at a right angle to each other. */
    public BlockState between(Direction first, Direction second) {
        return defaultBlockState().setValue(FACING, first).setValue(TURN, sides(first).indexOf(second));
    }

    /** The opening beside {@link #FACING}. */
    public static Direction second(BlockState state) {
        return sides(state.getValue(FACING)).get(state.getValue(TURN));
    }

    @Nullable
    @Override
    public Direction lead(BlockState state, Direction direction) {
        Direction entrance = direction.getOpposite();
        if (entrance == state.getValue(FACING)) {
            return second(state);
        }
        return entrance == second(state) ? state.getValue(FACING) : null;
    }

    /** One opening is on the side that was clicked, the other where a neighbour fits, or else where the player comes from. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction first = context.getClickedFace().getOpposite();
        List<Direction> sides = sides(first);
        Direction second = sides.stream().filter(side -> fits(context.getLevel(), context.getClickedPos().relative(side), side)).findFirst()
            .orElseGet(() -> Arrays.stream(context.getNearestLookingDirections()).map(Direction::getOpposite).filter(sides::contains).findFirst().orElse(sides.get(0)));
        return between(first, second);
    }

    /** Whether neutrons that leave the bend in {@code direction} get into the block at {@code pos}. */
    private static boolean fits(Level level, BlockPos pos, Direction direction) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof NeutronMirror mirror && mirror.lead(state, direction) != null
            || level.getBlockEntity(pos) instanceof NeutronReceiver receiver && receiver.isOpenTo(direction);
    }

    @Override
    protected InteractionResult onUse(BlockState state, Level level, BlockPos pos, Player player) {
        if (!player.getMainHandItem().isEmpty() || !player.getAbilities().mayBuild) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            level.setBlockAndUpdate(pos, state.cycle(TURN));
            PlatformBlocks.playPlaceSound(level, pos, 0.6F, 1.6F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return between(rotation.rotate(state.getValue(FACING)), rotation.rotate(second(state)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return between(mirror.mirror(state.getValue(FACING)), mirror.mirror(second(state)));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, TURN);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
