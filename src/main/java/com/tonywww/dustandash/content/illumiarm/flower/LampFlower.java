package com.tonywww.dustandash.content.illumiarm.flower;

import com.tonywww.dustandash.content.illumiarm.IllumiarmBlocks;
import com.tonywww.dustandash.platform.level.PlatformPlantBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** A plant that eats dust and grows a petal; which one depends on the dust and on how bright it is, see {@link LampFlowerEntity}. */
public final class LampFlower extends PlatformPlantBlock {
    /** What it has grown to; at {@link #RIPE} there is a petal. */
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 4);
    public static final int RIPE = 4;

    private static final VoxelShape[] SHAPES = {
        Block.box(5, 0, 5, 11, 4, 11), Block.box(4, 0, 4, 12, 8, 12), Block.box(4, 0, 4, 12, 12, 12), Block.box(3, 0, 3, 13, 14, 13), Block.box(3, 0, 3, 13, 16, 13)};

    public LampFlower(Properties properties) {
        super(properties, LampFlower::new);
        registerDefaultState(stateDefinition.any().setValue(STAGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STAGE);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(STAGE)];
    }

    @Override
    protected boolean growsOn(BlockState ground) {
        return ground.is(BlockTags.DIRT) || ground.is(Blocks.FARMLAND);
    }

    @Override
    protected boolean onUse(BlockState state, Level level, BlockPos pos, Player player, ItemStack held) {
        if (state.getValue(STAGE) == RIPE) {
            if (!level.isClientSide()) {
                level.destroyBlock(pos, true, player);
            }
            return true;
        }
        return level.getBlockEntity(pos) instanceof LampFlowerEntity flower && flower.use(player, held);
    }

    @Override
    protected List<ItemStack> drops(BlockState state, @Nullable BlockEntity blockEntity, RandomSource random) {
        ItemStack seed = new ItemStack(this);
        return state.getValue(STAGE) == RIPE && blockEntity instanceof LampFlowerEntity flower ? flower.harvest(seed, random) : List.of(seed);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LampFlowerEntity(pos, state);
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
            : createTickerHelper(type, IllumiarmBlocks.LAMP_FLOWER_ENTITY.get(), (ticked, pos, now, flower) -> flower.tick());
    }
}
