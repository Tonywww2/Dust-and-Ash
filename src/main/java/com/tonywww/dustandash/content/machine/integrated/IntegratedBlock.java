package com.tonywww.dustandash.content.machine.integrated;

import com.tonywww.dustandash.content.machine.MachineBlockEntities;
import com.tonywww.dustandash.core.machine.MachineBlock;

/** Crafts with up to eight items; the frames around it decide which recipes it can do. */
public class IntegratedBlock extends MachineBlock<IntegratedBlockEntity> {
    public IntegratedBlock(Properties properties) {
        super(properties, IntegratedBlock::new, IntegratedBlockEntity.class, MachineBlockEntities.INTEGRATED_BLOCK_ENTITY, IntegratedBlockEntity::tick);
    }
}
