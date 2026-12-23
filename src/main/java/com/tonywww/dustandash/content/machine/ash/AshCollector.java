package com.tonywww.dustandash.content.machine.ash;

import com.tonywww.dustandash.content.machine.MachineBlockEntities;
import com.tonywww.dustandash.core.machine.MachineBlock;

/** Collects ash from the burning furnace above it. */
public class AshCollector extends MachineBlock<AshCollectorEntity> {
    public AshCollector(Properties properties) {
        super(properties, AshCollector::new, AshCollectorEntity.class, MachineBlockEntities.ASH_COLLECTOR_ENTITY, AshCollectorEntity::tick);
    }
}
