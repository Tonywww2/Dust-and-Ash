package com.tonywww.dustandash.content.reactor;

import com.tonywww.dustandash.platform.PlatformRegistry;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.function.Supplier;

/** What the reactor keeps and does. */
public final class ReactorBlockEntities {
    public static final Supplier<BlockEntityType<FissionReactorControllerEntity>> FISSION_REACTOR_CONTROLLER_ENTITY = PlatformRegistry.blockEntity("fission_reactor_controller", FissionReactorControllerEntity::new, ReactorBlocks.FISSION_REACTOR_CONTROLLER);
    public static final Supplier<BlockEntityType<FissionReactorInterfaceEntity>> FISSION_REACTOR_INTERFACE_ENTITY = PlatformRegistry.blockEntity("fission_reactor_interface", FissionReactorInterfaceEntity::new, ReactorBlocks.FISSION_REACTOR_INTERFACE);

    private ReactorBlockEntities() {
    }

    static void bootstrap() {
    }
}
