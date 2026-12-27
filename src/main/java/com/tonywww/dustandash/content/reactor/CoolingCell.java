package com.tonywww.dustandash.content.reactor;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;

/** Carries heat out of the core. While it does, its water glows blue; the controller switches that. */
public class CoolingCell extends Block {
    public static final Property<Boolean> LIT = BlockStateProperties.LIT;
    private static final int LIGHT = 11;

    public CoolingCell(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(LIT, false));
    }

    static int light(BlockState state) {
        return state.getValue(LIT) ? LIGHT : 0;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }
}
