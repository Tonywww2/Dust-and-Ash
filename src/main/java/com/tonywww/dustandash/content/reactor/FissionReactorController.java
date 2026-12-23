package com.tonywww.dustandash.content.reactor;

import com.tonywww.dustandash.core.machine.MachineBlock;

/** Sits on top of the reactor and runs it. */
public class FissionReactorController extends MachineBlock<FissionReactorControllerEntity> {
    public FissionReactorController(Properties properties) {
        super(properties, FissionReactorController::new, FissionReactorControllerEntity.class,
            ReactorBlockEntities.FISSION_REACTOR_CONTROLLER_ENTITY, FissionReactorControllerEntity::tick);
    }
}
