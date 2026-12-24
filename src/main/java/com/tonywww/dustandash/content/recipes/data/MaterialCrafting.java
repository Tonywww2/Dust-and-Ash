package com.tonywww.dustandash.content.recipes.data;

import com.tonywww.dustandash.content.equipment.EquipmentItems;
import com.tonywww.dustandash.content.material.ElementItems;
import com.tonywww.dustandash.content.material.MaterialBlocks;
import com.tonywww.dustandash.content.material.MaterialItems;
import com.tonywww.dustandash.content.material.ModTags;
import com.tonywww.dustandash.platform.datagen.PlatformDatagen;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;

import static com.tonywww.dustandash.core.datagen.CraftingRecipes.shaped;
import static com.tonywww.dustandash.core.datagen.CraftingRecipes.shapeless;
import static com.tonywww.dustandash.platform.datagen.DataFormat.commonTag;
import static com.tonywww.dustandash.platform.datagen.DataFormat.exactData;
import static com.tonywww.dustandash.platform.datagen.DataFormat.partialData;

/** Crafting recipes for materials. */
final class MaterialCrafting {
    private MaterialCrafting() {
    }

    static void write(PlatformDatagen.Output out) {
        shapeless(MaterialItems.ASH_STEEL_INGOT, 9)
            .input(MaterialBlocks.BLOCK_OF_ASH_STEEL)
            .save(out, "crafting/ash_steel_from_block");

        shaped(MaterialItems.ASH_STEEL_HEAVY_PLATE)
            .pattern("#A#", "A#A", "#A#")
            .define('#', ElementItems.CRYSTALLIZE_DUST)
            .define('A', MaterialItems.ASH_STEEL_INGOT)
            .save(out, "crafting/ash_steel_heavy_plate");

        shapeless(MaterialBlocks.BLOCK_OF_ASH_STEEL)
            .input(MaterialItems.ASH_STEEL_INGOT, 9)
            .save(out, "crafting/block_of_ash_steel");

        shaped(MaterialItems.BLOODY_FLINT_STICK, 3)
            .pattern("#", "#")
            .define('#', MaterialItems.BLOODY_FLINT)
            .save(out, "crafting/bloody_flint_stick");

        shapeless(MaterialItems.BOWL_WITH_DUST)
            .input(Items.BOWL)
            .input(ModTags.Items.ELEMENT_DUST)
            .input(ModTags.Items.ELEMENT_DUST)
            .input(ModTags.Items.ELEMENT_DUST)
            .input(ModTags.Items.ELEMENT_DUST)
            .input(ModTags.Items.ELEMENT_DUST)
            .input(ModTags.Items.ELEMENT_DUST)
            .input(ModTags.Items.ELEMENT_DUST)
            .save(out, "crafting/bowl_with_dust");

        shapeless(MaterialBlocks.COBBLESTONE_WITH_MOSS, 3)
            .input(commonTag("cobblestone"))
            .input(commonTag("cobblestone"))
            .input(Items.MOSS_BLOCK)
            .save(out, "crafting/cobblestone_with_moss");

        shapeless(MaterialBlocks.COOLED_MAGMA_BLOCK)
            .input(Items.NETHERRACK)
            .input(Items.SLIME_BALL)
            .input(ElementItems.FIRE_DUST)
            .input(Items.COBBLESTONE)
            .save(out, "crafting/cooled_magma_block");

        shapeless(MaterialItems.CRUSHED_SEEDS)
            .input(commonTag("seeds"))
            .input(commonTag("seeds"))
            .input(commonTag("seeds"))
            .input(EquipmentItems.SHARPEN_FLINT)
            .save(out, "crafting/crushed_seeds");

        shapeless(ElementItems.EARTH_GEM)
            .input(commonTag("gems"))
            .input(MaterialItems.BOWL_WITH_DUST)
            .input(ElementItems.EARTH_DUST, 7)
            .save(out, "crafting/earth_gem");

        shaped(MaterialBlocks.ENERGIZED_COBBLESTONE)
            .pattern("ABA", "BCB", "ABA")
            .define('A', MaterialItems.DUST_WITH_ENERGY)
            .define('B', commonTag("cobblestone"))
            .define('C', ElementItems.METAL_DUST)
            .save(out, "crafting/energized_cobblestone");

        shapeless(ElementItems.FIRE_GEM)
            .input(commonTag("gems"))
            .input(MaterialItems.BOWL_WITH_DUST)
            .input(ElementItems.FIRE_DUST, 7)
            .save(out, "crafting/fire_gem");

        shapeless(MaterialItems.GRIND_SOLVENTS, 2)
            .input(MaterialItems.CHLORINE)
            .input(MaterialItems.WOOD_ASH)
            .input(EquipmentItems.SHARPEN_FLINT)
            .input(exactData(Items.POTION, "{Potion:\"minecraft:strength\"}"))
            .save(out, "crafting/grind_solvents");

        shapeless(ElementItems.LIFE_GEM)
            .input(commonTag("gems"))
            .input(MaterialItems.BOWL_WITH_DUST)
            .input(ElementItems.LIFE_DUST, 7)
            .save(out, "crafting/life_gem");

        shaped(MaterialBlocks.LOG_PILE, 2)
            .pattern("ABA", "BAB", "ABA")
            .define('A', commonTag("rods/wooden"))
            .define('B', ItemTags.LOGS_THAT_BURN)
            .save(out, "crafting/log_pile");

        shaped(MaterialItems.MAGNET)
            .pattern("AEA", "BEB", " A ")
            .define('A', commonTag("ingots/nickel"))
            .define('B', Items.IRON_INGOT)
            .define('E', MaterialItems.DUST_WITH_ENERGY)
            .save(out, "crafting/magnet");

        shaped(MaterialItems.MANTLE_MIXTURE, 2)
            .pattern("ADC", "BEB", "CFA")
            .define('A', Items.DIORITE)
            .define('B', Items.ANDESITE)
            .define('C', Items.GRANITE)
            .define('D', ElementItems.CRYSTALLIZE_DUST)
            .define('E', MaterialItems.BOWL_WITH_DUST)
            .define('F', Items.LAVA_BUCKET)
            .save(out, "crafting/mantle_mixture");

        shapeless(ElementItems.METAL_GEM)
            .input(commonTag("gems"))
            .input(MaterialItems.BOWL_WITH_DUST)
            .input(ElementItems.METAL_DUST, 7)
            .save(out, "crafting/metal_gem");

        shapeless(MaterialBlocks.NETHERITE_MUD, 2)
            .input(Items.DIAMOND)
            .input(Items.BROWN_DYE)
            .input(ElementItems.LACERATE_DUST)
            .input(ElementItems.CRYSTALLIZE_DUST)
            .input(MaterialItems.TITANIUM_SCRAP)
            .input(ElementItems.METAMORPHOSE_DUST)
            .input(Items.OBSIDIAN)
            .input(Items.FERMENTED_SPIDER_EYE)
            .input(Items.PHANTOM_MEMBRANE)
            .save(out, "crafting/netherite_mud");

        shapeless(MaterialItems.ELECTRON, 42)
            .input(partialData(MaterialItems.URANIUM_INGOT.get(), "{neutron:1280}"))
            .input(MaterialItems.ELECTRON)
            .save(out, "crafting/neutron_electron");

        shapeless(ElementItems.ETERNAL_LIGHT_CRYSTAL)
            .input(partialData(ElementItems.APOTHEOSIS_CRYSTAL.get(), "{neutron:1280}"))
            .input(MaterialItems.SOUL_OF_LIGHT, 6)
            .input(MaterialItems.ELECTRON, 2)
            .save(out, "crafting/neutron_eternal_light_crystal");

        shapeless(ElementItems.FOREVER_DARK_CRYSTAL)
            .input(partialData(ElementItems.DEPRAVITY_CRYSTAL.get(), "{neutron:1280}"))
            .input(MaterialItems.PURE_DARKNESS, 6)
            .input(MaterialItems.ELECTRON, 2)
            .save(out, "crafting/neutron_forever_dark_crystal");

        shapeless(MaterialItems.TITANIUM_INGOT, 6)
            .input(partialData(Items.IRON_INGOT, "{neutron:1280}"))
            .input(partialData(Items.IRON_INGOT, "{neutron:1280}"))
            .input(partialData(Items.IRON_INGOT, "{neutron:1280}"))
            .input(partialData(Items.IRON_INGOT, "{neutron:1280}"))
            .input(partialData(Items.IRON_INGOT, "{neutron:1280}"))
            .input(MaterialItems.ELECTRON, 3)
            .save(out, "crafting/neutron_titanium");

        shapeless(MaterialItems.TUNGSTEN_INGOT, 4)
            .input(partialData(Items.IRON_INGOT, "{neutron:1280}"))
            .input(partialData(Items.NETHERITE_INGOT, "{neutron:1280}"))
            .input(MaterialItems.ELECTRON, 2)
            .save(out, "crafting/neutron_tungsten");

        shapeless(ElementItems.VOID_CRYSTAL)
            .input(partialData(ElementItems.ETERNAL_LIGHT_CRYSTAL.get(), "{neutron:1280}"))
            .input(partialData(ElementItems.FOREVER_DARK_CRYSTAL.get(), "{neutron:1280}"))
            .input(MaterialItems.PURE_ENERGY)
            .input(MaterialItems.ELECTRON, 4)
            .save(out, "crafting/neutron_void_crystal");

        shapeless(ElementItems.ORDER_GEM)
            .input(commonTag("gems"))
            .input(MaterialItems.BOWL_WITH_DUST)
            .input(ElementItems.ORDER_DUST, 7)
            .save(out, "crafting/order_gem");

        shapeless(MaterialItems.RAW_CARBON_FIBER, 2)
            .input(Items.STRING)
            .input(MaterialItems.CARBON_DUST, 2)
            .input(Items.STRING)
            .save(out, "crafting/raw_carbon_fiber");

        shapeless(MaterialItems.RAW_ASH_STEEL)
            .input(MaterialItems.ASH_STEEL_SCRAP, 9)
            .save(out, "crafting/recycle_ash_steel_scrap");

        shapeless(MaterialItems.TITANIUM_INGOT)
            .input(MaterialItems.TITANIUM_PLATE_SCRAP, 8)
            .input(ElementItems.CRYSTALLIZE_DUST)
            .save(out, "crafting/recycle_titanium_plate_scrap");

        shaped(MaterialItems.REDSTONE_VACUUM_TUBE)
            .pattern("C", "B", "A")
            .define('A', MaterialItems.ASH_STEEL_INGOT)
            .define('B', Items.REDSTONE_TORCH)
            .define('C', MaterialItems.GLASS_CONTAINER)
            .save(out, "crafting/redstone_vacuum_tube");

        shapeless(MaterialItems.REDUCTANT, 2)
            .input(MaterialItems.WOOD_ASH)
            .input(MaterialItems.SODIUM_DUST, 2)
            .input(Items.FERMENTED_SPIDER_EYE)
            .save(out, "crafting/reductant");

        shaped(MaterialBlocks.SMOOTH_COBBLESTONE, 4)
            .pattern("AB", "BA")
            .define('A', Items.STONE)
            .define('B', Items.COBBLESTONE)
            .save(out, "crafting/smooth_cobblestone");

        shaped(MaterialBlocks.STRENGTHENED_CEMENT)
            .pattern("ABA", "BCB", "ABA")
            .define('A', commonTag("ingots/lead"))
            .define('B', Items.GRAY_CONCRETE_POWDER)
            .define('C', MaterialItems.ASH_STEEL_HEAVY_PLATE)
            .save(out, "crafting/strengthened_cement");

        shapeless(MaterialItems.TITANIUM_CHUNK)
            .input(MaterialItems.TITANIUM_SCRAP, 3)
            .save(out, "crafting/titanium_chunk");

        shaped(MaterialItems.TITANIUM_HEAVY_PLATE)
            .pattern("#A#", "A#A", "#A#")
            .define('#', ElementItems.CRYSTALLIZE_DUST)
            .define('A', commonTag("ingots/titanium"))
            .save(out, "crafting/titanium_heavy_plate");

        shapeless(MaterialItems.WATER_MISCIBLE_SOLVENTS, 2)
            .input(MaterialItems.GLASS_CONTAINER)
            .input(MaterialItems.WOOD_ASH)
            .input(Items.GUNPOWDER)
            .input(exactData(Items.POTION, "{Potion:\"minecraft:weakness\"}"))
            .save(out, "crafting/water_miscible_solvents");

        shaped(MaterialItems.WOODEN_TOOL_HANDLE, 2)
            .pattern("#/D", "/H/", "F/#")
            .define('#', Items.STRING)
            .define('/', commonTag("rods/wooden"))
            .define('D', ElementItems.ABSORB_DUST)
            .define('H', MaterialItems.ASH_STEEL_INGOT)
            .define('F', MaterialItems.PURE_ENERGY)
            .save(out, "crafting/wooden_tool_handle");
    }
}
