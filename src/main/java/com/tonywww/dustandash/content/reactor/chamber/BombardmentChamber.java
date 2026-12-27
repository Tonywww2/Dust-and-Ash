package com.tonywww.dustandash.content.reactor.chamber;

import com.tonywww.dustandash.content.reactor.ReactorBlockEntities;
import com.tonywww.dustandash.core.machine.MachineBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;

/** Holds material in a beam of neutrons. They come in at the back, and those that are left over leave at the front. */
public class BombardmentChamber extends MachineBlock<BombardmentChamberEntity> {
    public static final Property<Boolean> LIT = BlockStateProperties.LIT;
    private static final int LIGHT = 9;

    public BombardmentChamber(Properties properties) {
        super(properties, BombardmentChamber::new, BombardmentChamberEntity.class,
            ReactorBlockEntities.BOMBARDMENT_CHAMBER_ENTITY, BombardmentChamberEntity::tick);
        registerDefaultState(defaultBlockState().setValue(LIT, false));
    }

    public static int light(BlockState state) {
        return state.getValue(LIT) ? LIGHT : 0;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LIT);
    }
}
