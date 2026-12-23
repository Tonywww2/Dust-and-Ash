package com.tonywww.dustandash.content.machine.centrifuge;

import com.tonywww.dustandash.content.machine.MachineBlockEntities;
import com.tonywww.dustandash.core.machine.MachineBlock;

/** Splits an item into up to eight others. A {@link CentrifugeAccelerator} next to it makes it faster. */
public class Centrifuge extends MachineBlock<CentrifugeEntity> {
    public Centrifuge(Properties properties) {
        super(properties, Centrifuge::new, CentrifugeEntity.class, MachineBlockEntities.CENTRIFUGE_ENTITY, CentrifugeEntity::tick);
    }
}
