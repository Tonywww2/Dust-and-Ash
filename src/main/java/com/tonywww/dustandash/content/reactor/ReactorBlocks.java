package com.tonywww.dustandash.content.reactor;

import com.tonywww.dustandash.content.reactor.beam.ContainerGrade;
import com.tonywww.dustandash.content.reactor.beam.CrystalBend;
import com.tonywww.dustandash.content.reactor.beam.NeutronContainer;
import com.tonywww.dustandash.content.reactor.beam.NeutronGuide;
import com.tonywww.dustandash.content.reactor.beam.NeutronPort;
import com.tonywww.dustandash.content.reactor.chamber.BombardmentChamber;
import com.tonywww.dustandash.content.reactor.ray.DeathRay;
import com.tonywww.dustandash.platform.PlatformRegistry;
import com.tonywww.dustandash.platform.item.PlatformBlocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.function.Supplier;

/** The parts of the fission reactor. */
public final class ReactorBlocks {
    public static final Supplier<Block> FISSION_REACTOR_CONTROLLER = PlatformRegistry.block("fission_reactor_controller", FissionReactorController::new,
        () -> PlatformBlocks.copy(Blocks.STONE).strength(2f, 8f).noOcclusion());

    public static final Supplier<Block> FISSION_REACTOR_CASING = PlatformRegistry.block("fission_reactor_casing", Block::new,
        () -> PlatformBlocks.copy(Blocks.STONE).strength(2f, 4f));

    public static final Supplier<Block> FISSION_REACTOR_COOLING_CELL = PlatformRegistry.block("fission_reactor_cooling_cell", CoolingCell::new,
        () -> PlatformBlocks.copy(Blocks.STONE).strength(2f, 4f).noOcclusion().lightLevel(CoolingCell::light));

    public static final Supplier<Block> FISSION_REACTOR_FUEL_CELL = PlatformRegistry.block("fission_reactor_fuel_cell", Block::new,
        () -> PlatformBlocks.copy(Blocks.STONE).strength(2f, 4f).noOcclusion());

    public static final Supplier<Block> FISSION_REACTOR_INTERFACE = PlatformRegistry.block("fission_reactor_interface", FissionReactorInterface::new,
        () -> PlatformBlocks.copy(Blocks.STONE).strength(2f, 4f).noOcclusion());

    public static final Supplier<Block> NEUTRON_PORT = PlatformRegistry.block("neutron_port", NeutronPort::new,
        () -> PlatformBlocks.copy(Blocks.STONE).strength(2f, 4f));

    public static final Supplier<Block> NEUTRON_GUIDE = PlatformRegistry.block("neutron_guide", NeutronGuide::new,
        () -> PlatformBlocks.copy(Blocks.STONE).strength(1f, 4f).noOcclusion());

    public static final Supplier<Block> CRYSTAL_BEND = PlatformRegistry.block("crystal_bend", CrystalBend::new,
        () -> PlatformBlocks.copy(Blocks.STONE).strength(1f, 4f).noOcclusion());

    public static final Supplier<Block> NEUTRON_CONTAINER = container("neutron_container", ContainerGrade.PLAIN);
    public static final Supplier<Block> LIGHT_NEUTRON_CONTAINER = container("light_neutron_container", ContainerGrade.LIGHT);
    public static final Supplier<Block> VOID_NEUTRON_CONTAINER = container("void_neutron_container", ContainerGrade.VOID);

    public static final Supplier<Block> BOMBARDMENT_CHAMBER = PlatformRegistry.block("bombardment_chamber", BombardmentChamber::new,
        () -> PlatformBlocks.copy(Blocks.STONE).strength(2f, 8f).lightLevel(BombardmentChamber::light));

    public static final Supplier<Block> DEATH_RAY = PlatformRegistry.block("death_ray", DeathRay::new,
        () -> PlatformBlocks.copy(Blocks.STONE).strength(2f, 8f).noOcclusion().lightLevel(DeathRay::light));

    private ReactorBlocks() {
    }

    private static Supplier<Block> container(String name, ContainerGrade grade) {
        return PlatformRegistry.block(name, properties -> new NeutronContainer(properties, grade),
            () -> PlatformBlocks.copy(Blocks.STONE).strength(2f, 8f).noOcclusion().lightLevel(NeutronContainer::light));
    }

    static void bootstrap() {
    }
}
