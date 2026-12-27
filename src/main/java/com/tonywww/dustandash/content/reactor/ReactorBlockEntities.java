package com.tonywww.dustandash.content.reactor;

import com.tonywww.dustandash.content.reactor.beam.NeutronContainerEntity;
import com.tonywww.dustandash.content.reactor.chamber.BombardmentChamberEntity;
import com.tonywww.dustandash.content.reactor.ray.DeathRayEntity;
import com.tonywww.dustandash.platform.PlatformRegistry;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.function.Supplier;

/** What the reactor keeps and does. */
public final class ReactorBlockEntities {
    public static final Supplier<BlockEntityType<FissionReactorControllerEntity>> FISSION_REACTOR_CONTROLLER_ENTITY = PlatformRegistry.blockEntity("fission_reactor_controller", FissionReactorControllerEntity::new, ReactorBlocks.FISSION_REACTOR_CONTROLLER);
    public static final Supplier<BlockEntityType<FissionReactorInterfaceEntity>> FISSION_REACTOR_INTERFACE_ENTITY = PlatformRegistry.blockEntity("fission_reactor_interface", FissionReactorInterfaceEntity::new, ReactorBlocks.FISSION_REACTOR_INTERFACE);

    public static final Supplier<BlockEntityType<NeutronContainerEntity>> NEUTRON_CONTAINER_ENTITY = PlatformRegistry.blockEntity("neutron_container", NeutronContainerEntity::new,
        ReactorBlocks.NEUTRON_CONTAINER, ReactorBlocks.LIGHT_NEUTRON_CONTAINER, ReactorBlocks.VOID_NEUTRON_CONTAINER);
    public static final Supplier<BlockEntityType<BombardmentChamberEntity>> BOMBARDMENT_CHAMBER_ENTITY = PlatformRegistry.blockEntity("bombardment_chamber", BombardmentChamberEntity::new, ReactorBlocks.BOMBARDMENT_CHAMBER);

    public static final Supplier<BlockEntityType<DeathRayEntity>> DEATH_RAY_ENTITY = PlatformRegistry.blockEntity("death_ray", DeathRayEntity::new, ReactorBlocks.DEATH_RAY);

    private ReactorBlockEntities() {
    }

    static void bootstrap() {
    }
}
