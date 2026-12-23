package com.tonywww.dustandash.content.recipes.data;

import com.tonywww.dustandash.content.machine.MachineBlocks;
import com.tonywww.dustandash.content.machine.MachineItems;
import com.tonywww.dustandash.content.material.ElementItems;
import com.tonywww.dustandash.content.material.MaterialBlocks;
import com.tonywww.dustandash.content.material.MaterialItems;
import com.tonywww.dustandash.content.reactor.ReactorBlocks;
import com.tonywww.dustandash.content.reactor.ReactorItems;
import com.tonywww.dustandash.platform.datagen.PlatformDatagen;
import net.minecraft.world.item.Items;

import static com.tonywww.dustandash.core.datagen.CraftingRecipes.shaped;
import static com.tonywww.dustandash.core.datagen.CraftingRecipes.shapeless;
import static com.tonywww.dustandash.platform.datagen.DataFormat.commonTag;

/** Crafting recipes for the machines and the reactor. */
final class MachineCrafting {
    private MachineCrafting() {
    }

    static void write(PlatformDatagen.Output out) {
        shaped(MachineBlocks.ASH_COLLECTOR)
            .pattern("###", "SHS", "S_S")
            .define('#', Items.IRON_BARS)
            .define('S', Items.STONE_BRICKS)
            .define('H', Items.HOPPER)
            .define('_', Items.SMOOTH_STONE_SLAB)
            .save(out, "crafting/ash_collector");

        shapeless(ReactorItems.BASIC_COOLING)
            .input(ReactorItems.EMPTY_FUEL_CONTAINER)
            .input(Items.ICE)
            .input(Items.WATER_BUCKET)
            .save(out, "crafting/basic_cooling");

        shaped(MachineBlocks.CENTRIFUGE)
            .pattern("CBC", "GEG", "CTC")
            .define('B', Items.PISTON)
            .define('G', Items.GLASS)
            .define('C', MaterialItems.ASH_STEEL_CYLINDER)
            .define('T', MaterialItems.IRON_STRUCTURAL_COMPONENTS)
            .define('E', MaterialItems.REACTION_CHAMBER)
            .save(out, "crafting/centrifuge");

        shapeless(ReactorItems.COOLING_TIER_1)
            .input(ReactorItems.BASIC_COOLING)
            .input(Items.ICE, 2)
            .save(out, "crafting/cooling_tier_1");

        shaped(ReactorItems.COOLING_TIER_2)
            .pattern("C C", "BAB", "C C")
            .define('A', ReactorItems.COOLING_TIER_1)
            .define('B', Items.PACKED_ICE)
            .define('C', ElementItems.ABSORB_DUST)
            .save(out, "crafting/cooling_tier_2");

        shaped(ReactorItems.COOLING_TIER_3)
            .pattern("CDC", "BAB", "C C")
            .define('A', ReactorItems.COOLING_TIER_2)
            .define('B', MaterialItems.BOWL_WITH_DUST)
            .define('C', Items.BLUE_ICE)
            .define('D', MaterialItems.ELECTRON)
            .save(out, "crafting/cooling_tier_3");

        shaped(ReactorItems.EMPTY_FUEL_CONTAINER)
            .pattern("ACA", "BBB", "ABA")
            .define('A', MaterialItems.ASH_STEEL_CYLINDER)
            .define('B', Items.IRON_BARS)
            .define('C', commonTag("glass"))
            .save(out, "crafting/empty_fuel_container");

        shaped(ReactorBlocks.FISSION_REACTOR_CASING, 2)
            .pattern("ABA", "BCB", "ABA")
            .define('A', MaterialItems.ASH_STEEL_INGOT)
            .define('B', MaterialBlocks.STRENGTHENED_CEMENT)
            .define('C', MaterialItems.DUST_WITH_ENERGY)
            .save(out, "crafting/fission_reactor_casing");

        shaped(ReactorBlocks.FISSION_REACTOR_COOLING_CELL, 2)
            .pattern("ADA", "BCB", "ADA")
            .define('A', MaterialItems.ASH_STEEL_INGOT)
            .define('B', MaterialItems.CARBON_FIBER_PLATE)
            .define('C', MaterialItems.REACTION_CHAMBER)
            .define('D', ReactorBlocks.FISSION_REACTOR_CASING)
            .save(out, "crafting/fission_reactor_cooling_cell");

        shaped(ReactorBlocks.FISSION_REACTOR_FUEL_CELL, 2)
            .pattern("ADA", "BCB", "ADA")
            .define('A', MaterialItems.ASH_STEEL_INGOT)
            .define('B', MaterialItems.CARBON_FIBER_PLATE)
            .define('C', ReactorItems.EMPTY_FUEL_CONTAINER)
            .define('D', ReactorBlocks.FISSION_REACTOR_CASING)
            .save(out, "crafting/fission_reactor_fuel_cell");

        shaped(ReactorBlocks.FISSION_REACTOR_INTERFACE)
            .pattern("AAB", "CDE", "AAB")
            .define('A', MaterialItems.GLASS_CONTAINER)
            .define('B', MaterialItems.ASH_STEEL_LEVER)
            .define('C', Items.HOPPER)
            .define('D', MachineItems.PLACEHOLDER)
            .define('E', ReactorBlocks.FISSION_REACTOR_CASING)
            .save(out, "crafting/fission_reactor_interface");

        shaped(MachineBlocks.INTEGRATED_BLOCK)
            .pattern("ABA", "CDC", "CEC")
            .define('A', commonTag("ingots/iron"))
            .define('B', MaterialItems.BOWL_WITH_DUST)
            .define('C', Items.STONE_BRICKS)
            .define('D', Items.LAVA_BUCKET)
            .define('E', commonTag("glass"))
            .save(out, "crafting/integrated_block");

        shaped(MachineBlocks.INTEGRATED_FRAME_1)
            .pattern("#B#", "#C#", "A#A")
            .define('#', Items.IRON_BARS)
            .define('A', Items.BRICKS)
            .define('B', Items.WATER_BUCKET)
            .define('C', Items.LAVA_BUCKET)
            .save(out, "crafting/integrated_frame_1");

        shaped(MachineBlocks.INTEGRATED_FRAME_2)
            .pattern("EBE", "#C#", "ADA")
            .define('#', MachineBlocks.INTEGRATED_FRAME_1)
            .define('A', Items.MAGMA_BLOCK)
            .define('B', Items.BOOK)
            .define('C', MaterialItems.BASIC_MACHINE_FRAME)
            .define('D', Items.SOUL_SAND)
            .define('E', ElementItems.INHERIT_DUST)
            .save(out, "crafting/integrated_frame_2");

        shaped(MachineBlocks.INTEGRATED_FRAME_3, 2)
            .pattern("#B#", "ACA", "#B#")
            .define('#', MaterialItems.CARBON_FIBER)
            .define('A', MachineBlocks.INTEGRATED_FRAME_2)
            .define('B', Items.NETHERITE_INGOT)
            .define('C', MaterialItems.DARK_ENERGY_COLLAPSER)
            .save(out, "crafting/integrated_frame_3");

        shaped(MachineBlocks.IONIZER)
            .pattern(" CA", "ADA", "BEB")
            .define('A', MaterialItems.ASH_STEEL_CYLINDER)
            .define('B', Items.CHAIN)
            .define('C', MaterialItems.REDSTONE_VACUUM_TUBE)
            .define('D', MaterialItems.DARK_ENERGY_COLLAPSER)
            .define('E', Items.SMOOTH_STONE_SLAB)
            .save(out, "crafting/ionizer");

        shaped(MachineBlocks.ITEM_SENDER, 2)
            .pattern(" D ", "BCB", "AEA")
            .define('A', MaterialItems.ASH_STEEL_CYLINDER)
            .define('B', MaterialItems.GLASS_CONTAINER)
            .define('C', Items.ENDER_PEARL)
            .define('D', Items.LIGHTNING_ROD)
            .define('E', MaterialItems.ASH_STEEL_GEAR)
            .save(out, "crafting/item_sender");

        shaped(MachineBlocks.MILLING_MACHINE)
            .pattern(" #S", "BAP", "iCi")
            .define('#', Items.CHAIN)
            .define('S', Items.STONECUTTER)
            .define('B', Items.BLAST_FURNACE)
            .define('A', Items.ANVIL)
            .define('P', Items.SMITHING_TABLE)
            .define('i', Items.IRON_INGOT)
            .define('C', Items.CRAFTING_TABLE)
            .save(out, "crafting/milling_machine");

        shapeless(MachineItems.PLACEHOLDER, 2)
            .input(Items.IRON_NUGGET)
            .input(MaterialItems.ASH_STEEL_INGOT)
            .input(Items.IRON_NUGGET)
            .input(MaterialItems.ASH_STEEL_INGOT)
            .save(out, "crafting/placeholder");

        shapeless(MachineItems.POSITION_SELECTOR)
            .input(MachineItems.PLACEHOLDER)
            .input(MaterialItems.REDSTONE_VACUUM_TUBE)
            .save(out, "crafting/position_selector");

        shaped(ReactorItems.U235_FUEL)
            .pattern("ABA", "ADA", "CBC")
            .define('A', ReactorItems.REFINED_URANIUM)
            .define('B', ElementItems.METAMORPHOSE_DUST)
            .define('C', MaterialItems.ELECTRON)
            .define('D', ReactorItems.EMPTY_FUEL_CONTAINER)
            .save(out, "crafting/u235_fuel");

        shaped(MachineBlocks.CENTRIFUGE_ACCELERATOR_1)
            .pattern("SRS", "GFG", "SRS")
            .define('S', MaterialItems.ASH_STEEL_INGOT)
            .define('R', Items.REDSTONE)
            .define('G', MaterialItems.IRON_GEAR)
            .define('F', MaterialItems.BASIC_MACHINE_FRAME)
            .save(out, "crafting/centrifuge_accelerator_1");

        shaped(MachineBlocks.CENTRIFUGE_ACCELERATOR_2)
            .pattern(" S ", "GAG", "R R")
            .define('S', MaterialItems.ASH_STEEL_STRUCTURAL_COMPONENTS)
            .define('R', MaterialItems.REDSTONE_GEAR)
            .define('G', MaterialItems.ASH_STEEL_GEAR)
            .define('A', MachineBlocks.CENTRIFUGE_ACCELERATOR_1)
            .save(out, "crafting/centrifuge_accelerator_2");

        shaped(MachineBlocks.CENTRIFUGE_ACCELERATOR_3)
            .pattern("TUT", "GAG", "TUT")
            .define('T', MaterialItems.TUNGSTEN_INGOT)
            .define('U', MaterialItems.URANIUM_INGOT)
            .define('G', MaterialItems.ASH_STEEL_GEAR)
            .define('A', MachineBlocks.CENTRIFUGE_ACCELERATOR_2)
            .save(out, "crafting/centrifuge_accelerator_3");

        shaped(MachineBlocks.CENTRIFUGE_ACCELERATOR_4)
            .pattern("TCT", "GAG", "TCT")
            .define('T', MaterialItems.TITANIUM_INGOT)
            .define('C', MaterialItems.CARBON_FIBER)
            .define('G', MaterialItems.REDSTONE_GEAR)
            .define('A', MachineBlocks.CENTRIFUGE_ACCELERATOR_3)
            .save(out, "crafting/centrifuge_accelerator_4");

        shaped(MachineBlocks.AUTOMATIC_MILLING_RECYCLER)
            .pattern("SRS", "HFH", "SCS")
            .define('S', MaterialItems.ASH_STEEL_INGOT)
            .define('R', Items.COMPARATOR)
            .define('H', Items.HOPPER)
            .define('F', MaterialItems.BASIC_MACHINE_FRAME)
            .define('C', Items.CHEST)
            .save(out, "crafting/automatic_milling_recycler");
    }
}
