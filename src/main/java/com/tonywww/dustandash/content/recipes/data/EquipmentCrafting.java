package com.tonywww.dustandash.content.recipes.data;

import com.tonywww.dustandash.content.equipment.EquipmentItems;
import com.tonywww.dustandash.content.material.ElementItems;
import com.tonywww.dustandash.content.material.MaterialItems;
import com.tonywww.dustandash.content.world.WorldBlocks;
import com.tonywww.dustandash.content.world.WorldItems;
import com.tonywww.dustandash.platform.datagen.PlatformDatagen;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;

import static com.tonywww.dustandash.core.datagen.CraftingRecipes.shaped;
import static com.tonywww.dustandash.core.datagen.CraftingRecipes.shapeless;
import static com.tonywww.dustandash.platform.datagen.DataFormat.commonTag;
import static com.tonywww.dustandash.platform.datagen.DataFormat.partialData;

/** Crafting recipes for what players carry and for what gathers dust. */
final class EquipmentCrafting {
    private EquipmentCrafting() {
    }

    static void write(PlatformDatagen.Output out) {
        shaped(WorldBlocks.DUST_SOURCE)
            .pattern("###", "#A#", "###")
            .define('#', Items.GRAVEL)
            .define('A', MaterialItems.BLOODY_FLINT)
            .save(out, "crafting/dust_source");

        shaped(WorldItems.ECHO_ACTIVATOR)
            .pattern("AB ", "CDE", " FG")
            .define('A', MaterialItems.BLOODY_FLINT)
            .define('B', ElementItems.ABSORB_DUST)
            .define('C', ElementItems.METAMORPHOSE_DUST)
            .define('D', Items.BLUE_CANDLE)
            .define('E', ElementItems.SEEP_DUST)
            .define('F', ElementItems.EXTINGUISH_DUST)
            .define('G', MaterialItems.BLOODY_FLINT_STICK)
            .save(out, "crafting/echo_activator");

        shaped(EquipmentItems.FLINT_PICKAXE)
            .pattern("##", " /")
            .define('#', MaterialItems.BLOODY_FLINT)
            .define('/', commonTag("rods/wooden"))
            .save(out, "crafting/flint_pickaxe");

        shaped(WorldItems.HAND_VACUUM)
            .pattern("AA ", "FCD", " FE")
            .define('A', ItemTags.WOODEN_SLABS)
            .define('C', commonTag("fences/wooden"))
            .define('D', Items.BOWL)
            .define('E', Items.STICK)
            .define('F', MaterialItems.BLOODY_FLINT)
            .save(out, "crafting/hand_vacuum");

        shaped(WorldItems.IRON_VACUUM)
            .pattern("ABE", "ACD", "F G")
            .define('A', Items.CHAIN)
            .define('B', commonTag("rods"))
            .define('C', Items.IRON_BLOCK)
            .define('D', Items.GOLD_INGOT)
            .define('E', MaterialItems.DUST_WITH_ENERGY)
            .define('F', Items.IRON_TRAPDOOR)
            .define('G', Items.GLASS_BOTTLE)
            .save(out, "crafting/iron_vacuum");

        shapeless(EquipmentItems.INDESTRUCTIBLE)
            .input(partialData(EquipmentItems.ROCK_SOLID.get(), "{neutron:1280}"))
            .input(MaterialItems.ELECTRON)
            .save(out, "crafting/neutron_indestructible");

        shaped(WorldItems.RAIN_CRYSTAL)
            .pattern(" A ", "ABA", " A ")
            .define('A', ElementItems.ORDER_DUST)
            .define('B', Items.SNOWBALL)
            .save(out, "crafting/rain_crystal");

        shaped(EquipmentItems.ROCK_SOLID)
            .pattern(" AE", "ADA", "BAC")
            .define('A', Items.CUT_COPPER)
            .define('B', ElementItems.EARTH_GEM)
            .define('C', ElementItems.METAL_GEM)
            .define('D', Items.GOLDEN_APPLE)
            .define('E', Items.STRING)
            .save(out, "crafting/rock_solid");

        shapeless(EquipmentItems.SHARPEN_FLINT, 2)
            .input(Items.GRAVEL)
            .input(Items.FLINT)
            .save(out, "crafting/sharpen_flint");

        shaped(WorldItems.SUN_CRYSTAL)
            .pattern(" A ", "ABA", " A ")
            .define('A', ElementItems.ORDER_DUST)
            .define('B', Items.COAL)
            .save(out, "crafting/sun_crystal");

        shaped(EquipmentItems.TITANIUM_ALLOY_PICKAXE)
            .pattern("ABC", " D ", " E ")
            .define('A', MaterialItems.TITANIUM_TUNGSTEN_ALLOY)
            .define('B', MaterialItems.TITANIUM_ALUMINUM_ALLOY)
            .define('C', commonTag("ingots/titanium"))
            .define('D', MaterialItems.CARBON_FIBER)
            .define('E', MaterialItems.GRAPHITE_ELECTRODE)
            .save(out, "crafting/titanium_alloy_pickaxe");
    }
}
