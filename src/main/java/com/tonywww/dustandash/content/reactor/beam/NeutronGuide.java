package com.tonywww.dustandash.content.reactor.beam;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** A straight tube with mirrors inside. */
public class NeutronGuide extends RotatedPillarBlock implements NeutronMirror {
    private static final VoxelShape ALONG_X = Block.box(0, 3, 3, 16, 13, 13);
    private static final VoxelShape ALONG_Y = Block.box(3, 0, 3, 13, 16, 13);
    private static final VoxelShape ALONG_Z = Block.box(3, 3, 0, 13, 13, 16);

    public NeutronGuide(Properties properties) {
        super(properties);
    }

    @Nullable
    @Override
    public Direction lead(BlockState state, Direction direction) {
        return state.getValue(AXIS) == direction.getAxis() ? direction : null;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(AXIS)) {
            case X -> ALONG_X;
            case Y -> ALONG_Y;
            case Z -> ALONG_Z;
        };
    }
}
