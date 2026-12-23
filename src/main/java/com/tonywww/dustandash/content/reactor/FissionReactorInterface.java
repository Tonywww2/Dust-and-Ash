package com.tonywww.dustandash.content.reactor;

import com.tonywww.dustandash.core.machine.MachineBlock;

/** Outside in the middle of a side, it holds the fuel and cooling units of the reactor. */
public class FissionReactorInterface extends MachineBlock<FissionReactorInterfaceEntity> {
    public FissionReactorInterface(Properties properties) {
        super(properties, FissionReactorInterface::new, FissionReactorInterfaceEntity.class,
            ReactorBlockEntities.FISSION_REACTOR_INTERFACE_ENTITY, null);
    }
}
