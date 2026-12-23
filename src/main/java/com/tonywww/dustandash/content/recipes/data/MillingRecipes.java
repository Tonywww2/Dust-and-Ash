package com.tonywww.dustandash.content.recipes.data;

import com.tonywww.dustandash.content.equipment.EquipmentItems;
import com.tonywww.dustandash.content.material.ElementItems;
import com.tonywww.dustandash.content.material.MaterialItems;
import com.tonywww.dustandash.content.reactor.ReactorBlocks;
import com.tonywww.dustandash.core.datagen.RecipeFile;
import com.tonywww.dustandash.platform.datagen.PlatformDatagen;
import net.minecraft.world.item.Items;

import static com.tonywww.dustandash.content.machine.data.MillingFile.cutting;
import static com.tonywww.dustandash.content.machine.data.MillingFile.milling;
import static com.tonywww.dustandash.core.datagen.RecipeJson.item;
import static com.tonywww.dustandash.platform.datagen.DataFormat.commonTag;

/** Recipes of the milling machine: first the plates that are cut into scraps, then what the scraps make. */
final class MillingRecipes {
    private MillingRecipes() {
    }

    static void write(PlatformDatagen.Output out) {
        RecipeFile.save(out, "milling/base_ash_steel", cutting(item(MaterialItems.ASH_STEEL_HEAVY_PLATE), MaterialItems.ASH_STEEL_SCRAP));
        RecipeFile.save(out, "milling/base_carbon_fiber", cutting(item(MaterialItems.CARBON_FIBER_PLATE), MaterialItems.CARBON_FIBER_SCRAP));
        RecipeFile.save(out, "milling/base_iron", cutting(item(Items.IRON_BLOCK), MaterialItems.IRON_SCRAP));
        RecipeFile.save(out, "milling/base_redstone", cutting(item(Items.REDSTONE_BLOCK), MaterialItems.REDSTONE_SCRAP));
        RecipeFile.save(out, "milling/base_titanium", cutting(item(MaterialItems.TITANIUM_HEAVY_PLATE), MaterialItems.TITANIUM_PLATE_SCRAP));

        milling(ElementItems.APOTHEOSIS_CRYSTAL)
            .pattern("ACBDA", "EKHIF", "BHJHB", "FIHGE", "ADBCA")
            .define('A', Items.PRISMARINE_SHARD)
            .define('B', Items.EXPERIENCE_BOTTLE)
            .define('C', ElementItems.EXTINGUISH_DUST)
            .define('D', ElementItems.ABSORB_DUST)
            .define('E', ElementItems.LACERATE_DUST)
            .define('F', ElementItems.BLOCKING_DUST)
            .define('G', MaterialItems.SOUL_OF_LIGHT)
            .define('H', MaterialItems.TITANIUM_PLATE_SCRAP)
            .define('I', MaterialItems.GRAPHITE_ELECTRODE)
            .define('J', Items.NETHER_STAR)
            .define('K', MaterialItems.PURE_DARKNESS)
            .catalyst(ElementItems.SEEP_DUST)
            .save(out, "milling/apotheosis_crystal");

        milling(EquipmentItems.ASH_STEEL_AXE)
            .pattern("AA##B", "A###B", "#####", "####B", "CD#CC")
            .define('#', MaterialItems.ASH_STEEL_SCRAP)
            .define('A', ElementItems.LACERATE_DUST)
            .define('B', ElementItems.CRYSTALLIZE_DUST)
            .define('C', ElementItems.SMELT_DUST)
            .define('D', ElementItems.ABSORB_DUST)
            .catalyst(MaterialItems.WOODEN_TOOL_HANDLE)
            .save(out, "milling/ash_steel_axe");

        milling(EquipmentItems.ASH_STEEL_BOOTS)
            .pattern("AC BA", "## ##", "## ##", "## ##", "## ##")
            .define('#', MaterialItems.ASH_STEEL_SCRAP)
            .define('A', Items.STRING)
            .define('B', ElementItems.CRYSTALLIZE_DUST)
            .define('C', ElementItems.BLOCKING_DUST)
            .catalyst(ElementItems.LACERATE_DUST)
            .save(out, "milling/ash_steel_boots");

        milling(EquipmentItems.ASH_STEEL_CHESTPLATE)
            .pattern("## ##", "#####", "#####", "#####", "C###B")
            .define('#', MaterialItems.ASH_STEEL_SCRAP)
            .define('A', Items.STRING)
            .define('B', ElementItems.CRYSTALLIZE_DUST)
            .define('C', ElementItems.BLOCKING_DUST)
            .catalyst(ElementItems.LACERATE_DUST)
            .save(out, "milling/ash_steel_chestplate");

        milling(MaterialItems.ASH_STEEL_CYLINDER, 3)
            .pattern("##A##", "# # #", "#   #", "# # #", "#####")
            .define('#', MaterialItems.ASH_STEEL_SCRAP)
            .define('A', Items.TRIPWIRE_HOOK)
            .catalyst(ElementItems.BLOCKING_DUST)
            .save(out, "milling/ash_steel_cylinder");

        milling(MaterialItems.ASH_STEEL_GEAR)
            .pattern("# # #", " ### ", "## ##", " ### ", "# # #")
            .define('#', MaterialItems.ASH_STEEL_SCRAP)
            .catalyst(ElementItems.LACERATE_DUST)
            .save(out, "milling/ash_steel_gear");

        milling(EquipmentItems.ASH_STEEL_HELMET)
            .pattern("#####", "#####", "##B##", "##A##", "CCACC")
            .define('#', MaterialItems.ASH_STEEL_SCRAP)
            .define('A', Items.STRING)
            .define('B', ElementItems.CRYSTALLIZE_DUST)
            .define('C', ElementItems.BLOCKING_DUST)
            .catalyst(ElementItems.LACERATE_DUST)
            .save(out, "milling/ash_steel_helmet");

        milling(EquipmentItems.ASH_STEEL_HOE)
            .pattern("###CC", "####C", "AE###", " ED##", "  BBB")
            .define('#', MaterialItems.ASH_STEEL_SCRAP)
            .define('A', ElementItems.LACERATE_DUST)
            .define('B', ElementItems.CRYSTALLIZE_DUST)
            .define('C', ElementItems.SMELT_DUST)
            .define('D', ElementItems.ABSORB_DUST)
            .define('E', ElementItems.ORDER_DUST)
            .catalyst(MaterialItems.WOODEN_TOOL_HANDLE)
            .save(out, "milling/ash_steel_hoe");

        milling(EquipmentItems.ASH_STEEL_LEGGING)
            .pattern("#####", "#####", "##A##", "##C##", "##B##")
            .define('#', MaterialItems.ASH_STEEL_SCRAP)
            .define('A', Items.STRING)
            .define('B', ElementItems.CRYSTALLIZE_DUST)
            .define('C', ElementItems.BLOCKING_DUST)
            .catalyst(ElementItems.LACERATE_DUST)
            .save(out, "milling/ash_steel_leggings");

        milling(MaterialItems.ASH_STEEL_LEVER, 4)
            .pattern("     ", "#####", "A   A", "#####", "     ")
            .define('#', MaterialItems.ASH_STEEL_SCRAP)
            .define('A', ElementItems.ABSORB_DUST)
            .catalyst(ElementItems.INHERIT_DUST)
            .save(out, "milling/ash_steel_lever");

        milling(EquipmentItems.ASH_STEEL_PICKAXE)
            .pattern("###CC", "####C", "AB###", " DB##", "B A##")
            .define('#', MaterialItems.ASH_STEEL_SCRAP)
            .define('A', ElementItems.LACERATE_DUST)
            .define('B', ElementItems.CRYSTALLIZE_DUST)
            .define('C', ElementItems.SMELT_DUST)
            .define('D', ElementItems.ABSORB_DUST)
            .catalyst(MaterialItems.WOODEN_TOOL_HANDLE)
            .save(out, "milling/ash_steel_pickaxe");

        milling(EquipmentItems.ASH_STEEL_SHOVEL)
            .pattern("CC#EA", "C###E", "#####", "####B", "D##BB")
            .define('#', MaterialItems.ASH_STEEL_SCRAP)
            .define('A', ElementItems.LACERATE_DUST)
            .define('B', ElementItems.CRYSTALLIZE_DUST)
            .define('C', ElementItems.SMELT_DUST)
            .define('D', ElementItems.ABSORB_DUST)
            .define('E', ElementItems.ORDER_DUST)
            .catalyst(MaterialItems.WOODEN_TOOL_HANDLE)
            .save(out, "milling/ash_steel_shovel");

        milling(MaterialItems.ASH_STEEL_STRUCTURAL_COMPONENTS)
            .pattern("#####", "#BCB#", "ACDCA", "#BCB#", "##A##")
            .define('#', MaterialItems.ASH_STEEL_SCRAP)
            .define('A', Items.IRON_BARS)
            .define('B', Items.CHAIN)
            .define('C', MaterialItems.DUST_WITH_ENERGY)
            .define('D', MaterialItems.ASH_STEEL_GEAR)
            .catalyst(ElementItems.INHERIT_DUST)
            .save(out, "milling/ash_steel_structural_components");

        milling(EquipmentItems.ASH_STEEL_SWORD)
            .pattern("CEC##", "EA###", "C###B", "###AE", "D#BEB")
            .define('#', MaterialItems.ASH_STEEL_SCRAP)
            .define('A', ElementItems.LACERATE_DUST)
            .define('B', ElementItems.CRYSTALLIZE_DUST)
            .define('C', ElementItems.SMELT_DUST)
            .define('D', ElementItems.ABSORB_DUST)
            .define('E', ElementItems.ORDER_DUST)
            .catalyst(MaterialItems.WOODEN_TOOL_HANDLE)
            .save(out, "milling/ash_steel_sword");

        milling(MaterialItems.BASIC_MACHINE_FRAME)
            .pattern("#####", "DAAAE", "DB CE", "DAAAE", "#####")
            .define('#', MaterialItems.IRON_SCRAP)
            .define('A', MaterialItems.ASH_STEEL_INGOT)
            .define('B', MaterialItems.ASH_STEEL_LEVER)
            .define('C', MaterialItems.REDSTONE_VACUUM_TUBE)
            .define('D', Items.IRON_BARS)
            .define('E', Items.GLASS_PANE)
            .catalyst(MaterialItems.IRON_STRUCTURAL_COMPONENTS)
            .save(out, "milling/basic_machine_frame");

        milling(MaterialItems.DARK_ENERGY_COLLAPSER)
            .pattern("##B##", "#ADA#", "BEFCC", "#JGH#", "##I##")
            .define('#', MaterialItems.ASH_STEEL_SCRAP)
            .define('A', MaterialItems.REDSTONE_VACUUM_TUBE)
            .define('B', Items.IRON_BARS)
            .define('C', MaterialItems.ASH_STEEL_LEVER)
            .define('D', Items.LIGHTNING_ROD)
            .define('E', Items.OBSERVER)
            .define('F', MaterialItems.POWER_CONVERTER)
            .define('G', MaterialItems.ELECTRON)
            .define('H', MaterialItems.REDSTONE_GEAR)
            .define('I', Items.ENDER_PEARL)
            .define('J', MaterialItems.ASH_STEEL_GEAR)
            .catalyst(MaterialItems.BASIC_MACHINE_FRAME)
            .save(out, "milling/dark_energy_collapser");

        milling(ElementItems.DEPRAVITY_CRYSTAL)
            .pattern("ACBDA", "EGHIF", "BHJHB", "FIHKE", "ADBCA")
            .define('A', Items.FERMENTED_SPIDER_EYE)
            .define('B', Items.BROWN_MUSHROOM_BLOCK)
            .define('C', ElementItems.EXTINGUISH_DUST)
            .define('D', ElementItems.INHERIT_DUST)
            .define('E', Items.RED_MUSHROOM_BLOCK)
            .define('F', ElementItems.SEEP_DUST)
            .define('G', MaterialItems.SOUL_OF_LIGHT)
            .define('H', MaterialItems.CARBON_FIBER)
            .define('I', MaterialItems.GRAPHITE_ELECTRODE)
            .define('J', MaterialItems.TITANIUM_PLATE_SCRAP)
            .define('K', MaterialItems.PURE_DARKNESS)
            .catalyst(ElementItems.METAMORPHOSE_DUST)
            .save(out, "milling/depravity_crystal");

        milling(ElementItems.FIRE_CRYSTAL)
            .pattern("ACBDA", "EGHIF", "BHJHB", "FIHGE", "ADBCA")
            .define('A', Items.NETHERITE_SCRAP)
            .define('B', Items.BLAZE_ROD)
            .define('C', ElementItems.LACERATE_DUST)
            .define('D', ElementItems.EARTH_DUST)
            .define('E', ElementItems.FIRE_DUST)
            .define('F', ElementItems.EXTINGUISH_DUST)
            .define('G', MaterialItems.PURE_DARKNESS)
            .define('H', MaterialItems.CARBON_FIBER)
            .define('I', MaterialItems.GRAPHITE_ELECTRODE)
            .define('J', MaterialItems.TITANIUM_PLATE_SCRAP)
            .catalyst(ElementItems.CRYSTALLIZE_DUST)
            .save(out, "milling/fire_crystal");

        milling(ReactorBlocks.FISSION_REACTOR_CONTROLLER)
            .pattern("#GAG#", "CWKWC", "BYJHL", "CQTQC", "#ESE#")
            .define('#', MaterialItems.ASH_STEEL_SCRAP)
            .define('G', Items.GLASS_PANE)
            .define('A', MaterialItems.PURE_DARKNESS)
            .define('C', MaterialItems.CARBON_FIBER_PLATE)
            .define('W', Items.PEARLESCENT_FROGLIGHT)
            .define('K', ReactorBlocks.FISSION_REACTOR_CASING)
            .define('B', Items.COMPARATOR)
            .define('Y', ElementItems.SILVER_CRYSTAL)
            .define('J', MaterialItems.DARK_ENERGY_COLLAPSER)
            .define('L', Items.LEVER)
            .define('H', ElementItems.APOTHEOSIS_CRYSTAL)
            .define('Q', commonTag("ingots/lead"))
            .define('T', MaterialItems.TITANIUM_HEAVY_PLATE)
            .define('E', MaterialItems.ASH_STEEL_LEVER)
            .define('S', MaterialItems.SOUL_OF_LIGHT)
            .catalyst(EquipmentItems.NANO_MACHINE)
            .save(out, "milling/fission_reactor_controller");

        milling(MaterialItems.GLASS_CONTAINER, 16)
            .pattern("## ##", " # # ", " # # ", " # # ", " ### ")
            .define('#', Items.GLASS_PANE)
            .catalyst(ElementItems.SMELT_DUST)
            .save(out, "milling/glass_container");

        milling(MaterialItems.GRAPHITE_ELECTRODE)
            .pattern("A# #A", "A# #A", "A# #A", "A# #A", "A# #A")
            .define('#', MaterialItems.CARBON_DUST)
            .define('A', MaterialItems.CARBON_FIBER_SCRAP)
            .catalyst(ElementItems.CRYSTALLIZE_DUST)
            .save(out, "milling/graphite_electrode");

        milling(MaterialItems.IRON_GEAR)
            .pattern("# # #", " ### ", "## ##", " ### ", "# # #")
            .define('#', MaterialItems.IRON_SCRAP)
            .catalyst(ElementItems.LACERATE_DUST)
            .save(out, "milling/iron_gear");

        milling(MaterialItems.IRON_STRUCTURAL_COMPONENTS)
            .pattern("#####", "#BCB#", "ACDCA", "#BCB#", "##A##")
            .define('#', MaterialItems.IRON_SCRAP)
            .define('A', Items.IRON_BARS)
            .define('B', Items.CHAIN)
            .define('C', Items.GLASS_PANE)
            .define('D', MaterialItems.IRON_GEAR)
            .catalyst(ElementItems.INHERIT_DUST)
            .save(out, "milling/iron_structural_components");

        milling(EquipmentItems.NANO_MACHINE, 3)
            .pattern(" A#A ", " #E# ", "C###D", "#G#F#", "A#B#A")
            .define('#', MaterialItems.TITANIUM_PLATE_SCRAP)
            .define('A', MaterialItems.CARBON_FIBER)
            .define('B', ElementItems.CRYSTALLIZE_DUST)
            .define('C', ElementItems.REPRODUCE_DUST)
            .define('D', ElementItems.METAMORPHOSE_DUST)
            .define('E', MaterialItems.DARK_ENERGY_COLLAPSER)
            .define('F', MaterialItems.PURE_ENERGY)
            .define('G', Items.NETHER_STAR)
            .catalyst(ElementItems.LIFE_DUST)
            .save(out, "milling/nano_machine");

        milling(ElementItems.PARASITISM_CRYSTAL)
            .pattern("ACBDA", "EGHIF", "BHJHB", "FIHGE", "ADBCA")
            .define('A', Items.ECHO_SHARD)
            .define('B', Items.GHAST_TEAR)
            .define('C', ElementItems.LACERATE_DUST)
            .define('D', ElementItems.ABSORB_DUST)
            .define('E', ElementItems.REPRODUCE_DUST)
            .define('F', ElementItems.EXTINGUISH_DUST)
            .define('G', MaterialItems.SOUL_OF_LIGHT)
            .define('H', MaterialItems.TITANIUM_PLATE_SCRAP)
            .define('I', MaterialItems.GRAPHITE_ELECTRODE)
            .define('J', ElementItems.WIND_CRYSTAL)
            .catalyst(ElementItems.METAMORPHOSE_DUST)
            .save(out, "milling/parasitism_crystal");

        milling(MaterialItems.POWER_CONVERTER)
            .pattern(" ####", "##AAA", "#BCD#", "#E#F#", "## ##")
            .define('#', MaterialItems.ASH_STEEL_SCRAP)
            .define('A', MaterialItems.ASH_STEEL_LEVER)
            .define('B', MaterialItems.REDSTONE_VACUUM_TUBE)
            .define('C', MaterialItems.REACTION_CHAMBER)
            .define('D', MaterialItems.REDSTONE_GEAR)
            .define('E', Items.COMPARATOR)
            .define('F', Items.PISTON)
            .catalyst(MaterialItems.PURE_ENERGY)
            .save(out, "milling/power_converter");

        milling(MaterialItems.REACTION_CHAMBER)
            .pattern("#D#D#", "##E##", "#C#C#", "#BCB#", "A###A")
            .define('#', MaterialItems.ASH_STEEL_SCRAP)
            .define('A', ElementItems.BLOCKING_DUST)
            .define('B', Items.IRON_BARS)
            .define('C', MaterialItems.ASH_STEEL_CYLINDER)
            .define('D', ElementItems.SEEP_DUST)
            .define('E', ElementItems.METAMORPHOSE_DUST)
            .catalyst(MaterialItems.ASH_STEEL_STRUCTURAL_COMPONENTS)
            .save(out, "milling/reaction_chamber");

        milling(MaterialItems.REDSTONE_GEAR)
            .pattern("# # #", " ### ", "## ##", " ### ", "# # #")
            .define('#', MaterialItems.REDSTONE_SCRAP)
            .catalyst(ElementItems.LACERATE_DUST)
            .save(out, "milling/redstone_gear");

        milling(ElementItems.SILVER_CRYSTAL)
            .pattern("ACBDA", "EGHIF", "BHJHB", "FIHKE", "ADBCA")
            .define('A', Items.END_ROD)
            .define('B', Items.LIGHTNING_ROD)
            .define('C', ElementItems.LACERATE_DUST)
            .define('D', ElementItems.INHERIT_DUST)
            .define('E', commonTag("ingots/silver"))
            .define('F', ElementItems.EXTINGUISH_DUST)
            .define('G', MaterialItems.SOUL_OF_LIGHT)
            .define('H', MaterialItems.CARBON_FIBER)
            .define('I', MaterialItems.GRAPHITE_ELECTRODE)
            .define('J', MaterialItems.TITANIUM_PLATE_SCRAP)
            .define('K', MaterialItems.PURE_DARKNESS)
            .catalyst(ElementItems.REPRODUCE_DUST)
            .save(out, "milling/silver_crystal");

        milling(EquipmentItems.TITANIUM_ALLOY_GREAT_SWORD)
            .pattern(" C###", "C#BA#", "##A# ", "BA#  ", "D#   ")
            .define('#', MaterialItems.TITANIUM_PLATE_SCRAP)
            .define('A', ElementItems.LACERATE_DUST)
            .define('B', MaterialItems.TITANIUM_ALUMINUM_ALLOY)
            .define('C', MaterialItems.TITANIUM_TUNGSTEN_ALLOY)
            .define('D', MaterialItems.CARBON_FIBER)
            .catalyst(MaterialItems.GRAPHITE_ELECTRODE)
            .save(out, "milling/titanium_alloy_great_sword");

        milling(EquipmentItems.TITANIUM_ALLOY_SWORD)
            .pattern("  AC#", " ACB ", "A##  ", "#B   ", "D#   ")
            .define('#', MaterialItems.TITANIUM_PLATE_SCRAP)
            .define('A', ElementItems.LACERATE_DUST)
            .define('B', MaterialItems.TITANIUM_ALUMINUM_ALLOY)
            .define('C', MaterialItems.TITANIUM_TUNGSTEN_ALLOY)
            .define('D', MaterialItems.CARBON_FIBER)
            .catalyst(MaterialItems.GRAPHITE_ELECTRODE)
            .save(out, "milling/titanium_alloy_sword");

        milling(ElementItems.WIND_CRYSTAL)
            .pattern("ACBDA", "EGHIF", "BHJHB", "FIHGE", "ADBCA")
            .define('A', Items.WHITE_CARPET)
            .define('B', Items.FEATHER)
            .define('C', ElementItems.LACERATE_DUST)
            .define('D', ElementItems.ORDER_DUST)
            .define('E', ElementItems.FIRE_DUST)
            .define('F', ElementItems.INHERIT_DUST)
            .define('G', MaterialItems.SOUL_OF_LIGHT)
            .define('H', MaterialItems.CARBON_FIBER)
            .define('I', MaterialItems.GRAPHITE_ELECTRODE)
            .define('J', MaterialItems.TITANIUM_PLATE_SCRAP)
            .catalyst(ElementItems.CRYSTALLIZE_DUST)
            .save(out, "milling/wind_crystal");
    }
}
