package com.tonywww.dustandash.content.machine.milling;

import com.tonywww.dustandash.content.machine.MachineBlockEntities;
import com.tonywww.dustandash.core.machine.MachineBlock;
import net.minecraft.world.level.block.Block;

/** Cuts a workpiece into a grid of scraps and mills what is left of it into a part. */
public class MillingMachine extends MachineBlock<MillingMachineEntity> {
    public MillingMachine(Properties properties) {
        super(properties, MillingMachine::new, MillingMachineEntity.class, MachineBlockEntities.MILLING_MACHINE_ENTITY, MillingMachineEntity::tick,
            Block.box(1, 0, 1, 15, 27, 15));
    }
}
