package com.tonywww.dustandash.content.machine.ionizer;

import com.tonywww.dustandash.content.machine.MachineBlockEntities;
import com.tonywww.dustandash.core.machine.MachineBlock;
import net.minecraft.world.level.block.Block;

/** Splits the block below it with electricity. */
public class Ionizer extends MachineBlock<IonizerEntity> {
    public Ionizer(Properties properties) {
        super(properties, Ionizer::new, IonizerEntity.class, MachineBlockEntities.IONIZER_ENTITY, IonizerEntity::tick, Block.box(0, 0, 0, 16, 14, 16));
    }
}
