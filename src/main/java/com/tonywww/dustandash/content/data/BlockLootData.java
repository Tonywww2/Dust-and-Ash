package com.tonywww.dustandash.content.data;

import com.tonywww.dustandash.content.illumiarm.IllumiarmBlocks;
import com.tonywww.dustandash.content.machine.MachineBlocks;
import com.tonywww.dustandash.content.material.MaterialBlocks;
import com.tonywww.dustandash.content.reactor.ReactorBlocks;
import com.tonywww.dustandash.content.world.WorldBlocks;
import com.tonywww.dustandash.core.datagen.LootFile;
import com.tonywww.dustandash.platform.PlatformRegistry;
import com.tonywww.dustandash.platform.datagen.PlatformDatagen;
import net.minecraft.world.level.block.Block;

import java.util.List;
import java.util.function.Supplier;

/** Writes what the blocks drop: themselves, except for dust. */
public final class BlockLootData {
    private static final List<Supplier<Block>> DROP_THEMSELVES = List.of(
        MachineBlocks.ASH_COLLECTOR,
        MaterialBlocks.BLOCK_OF_ASH_STEEL,
        MachineBlocks.CENTRIFUGE,
        MachineBlocks.CENTRIFUGE_ACCELERATOR_1,
        MachineBlocks.CENTRIFUGE_ACCELERATOR_2,
        MachineBlocks.CENTRIFUGE_ACCELERATOR_3,
        MachineBlocks.CENTRIFUGE_ACCELERATOR_4,
        MachineBlocks.AUTOMATIC_MILLING_RECYCLER,
        MaterialBlocks.COBBLESTONE_WITH_MOSS,
        MaterialBlocks.COOLED_MAGMA_BLOCK,
        WorldBlocks.DUST_SOURCE,
        MaterialBlocks.ENERGIZED_COBBLESTONE,
        ReactorBlocks.FISSION_REACTOR_CASING,
        ReactorBlocks.FISSION_REACTOR_CONTROLLER,
        ReactorBlocks.FISSION_REACTOR_COOLING_CELL,
        ReactorBlocks.FISSION_REACTOR_FUEL_CELL,
        ReactorBlocks.FISSION_REACTOR_INTERFACE,
        ReactorBlocks.NEUTRON_PORT,
        ReactorBlocks.NEUTRON_GUIDE,
        ReactorBlocks.CRYSTAL_BEND,
        ReactorBlocks.NEUTRON_CONTAINER,
        ReactorBlocks.LIGHT_NEUTRON_CONTAINER,
        ReactorBlocks.VOID_NEUTRON_CONTAINER,
        ReactorBlocks.BOMBARDMENT_CHAMBER,
        ReactorBlocks.DEATH_RAY,
        MachineBlocks.INTEGRATED_BLOCK,
        MachineBlocks.INTEGRATED_FRAME_1,
        MachineBlocks.INTEGRATED_FRAME_2,
        MachineBlocks.INTEGRATED_FRAME_3,
        MachineBlocks.IONIZER,
        MachineBlocks.ITEM_SENDER,
        MaterialBlocks.LOG_PILE,
        MachineBlocks.MILLING_MACHINE,
        MaterialBlocks.NETHERITE_MUD,
        MaterialBlocks.SMOOTH_COBBLESTONE,
        MaterialBlocks.STRENGTHENED_CEMENT,
        MaterialBlocks.TITANIUM_SAND_BLOCK
    );

    private BlockLootData() {
    }

    public static void write(PlatformDatagen.Output out) {
        for (Supplier<Block> block : DROP_THEMSELVES) {
            new LootFile("minecraft:block", 1).item(block, 1).save(out, path(block));
        }
        new LootFile("minecraft:block", 1).save(out, path(WorldBlocks.DUST));
        // What it drops depends on what it has grown, so that the block itself says it.
        new LootFile("minecraft:block", 1).save(out, path(IllumiarmBlocks.LAMP_FLOWER));
    }

    private static String path(Supplier<Block> block) {
        return "blocks/" + PlatformRegistry.name(block);
    }
}
