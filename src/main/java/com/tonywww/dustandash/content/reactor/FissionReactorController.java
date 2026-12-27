package com.tonywww.dustandash.content.reactor;

import com.tonywww.dustandash.core.machine.MachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** Sits on top of the reactor and runs it. A redstone signal lowers the control rods, and a comparator reads the temperature. */
public class FissionReactorController extends MachineBlock<FissionReactorControllerEntity> {
    public FissionReactorController(Properties properties) {
        super(properties, FissionReactorController::new, FissionReactorControllerEntity.class,
            ReactorBlockEntities.FISSION_REACTOR_CONTROLLER_ENTITY, FissionReactorControllerEntity::tick);
    }

    @Override
    protected boolean hasComparatorSignal() {
        return true;
    }

    @Override
    protected int comparatorSignal(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof FissionReactorControllerEntity controller ? controller.getComparatorSignal() : 0;
    }

    @Override
    protected void onMachineRemoved(Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof FissionReactorControllerEntity controller) {
            controller.extinguish();
        }
        super.onMachineRemoved(level, pos);
    }
}
