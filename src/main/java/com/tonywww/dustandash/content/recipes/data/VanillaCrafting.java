package com.tonywww.dustandash.content.recipes.data;

import com.tonywww.dustandash.content.equipment.EquipmentItems;
import com.tonywww.dustandash.content.material.ElementItems;
import com.tonywww.dustandash.content.material.MaterialItems;
import com.tonywww.dustandash.content.world.WorldItems;
import com.tonywww.dustandash.platform.datagen.PlatformDatagen;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;

import static com.tonywww.dustandash.core.datagen.CraftingRecipes.shaped;
import static com.tonywww.dustandash.core.datagen.CraftingRecipes.shapeless;
import static com.tonywww.dustandash.platform.datagen.DataFormat.commonTag;
import static com.tonywww.dustandash.platform.datagen.DataFormat.partialData;

/** Crafting recipes for vanilla items. */
final class VanillaCrafting {
    private VanillaCrafting() {
    }

    static void write(PlatformDatagen.Output out) {
        shaped(Items.BEETROOT_SEEDS)
            .pattern("#R#", "SWS", " D ")
            .define('#', ElementItems.REPRODUCE_DUST)
            .define('R', Items.RED_DYE)
            .define('S', Items.SUGAR)
            .define('W', Items.WHEAT_SEEDS)
            .define('D', ElementItems.ABSORB_DUST)
            .save(out, "crafting/beetroot_seeds");

        shaped(Items.BRAIN_CORAL_BLOCK)
            .pattern("#D#", "YPQ", "#TC")
            .define('#', ElementItems.ORDER_DUST)
            .define('D', ElementItems.ABSORB_DUST)
            .define('Y', ElementItems.INHERIT_DUST)
            .define('P', Items.PINK_DYE)
            .define('Q', ElementItems.METAMORPHOSE_DUST)
            .define('T', ElementItems.REPRODUCE_DUST)
            .define('C', ElementItems.LIFE_DUST)
            .save(out, "crafting/brain_coral_block");

        shaped(Items.BROWN_MUSHROOM)
            .pattern("#L#", "DGD", "YTY")
            .define('#', ElementItems.METAMORPHOSE_DUST)
            .define('L', Items.LIGHT_GRAY_DYE)
            .define('D', ElementItems.REPRODUCE_DUST)
            .define('G', Items.GRASS)
            .define('Y', ElementItems.EARTH_DUST)
            .define('T', ElementItems.ABSORB_DUST)
            .save(out, "crafting/brown_mushroom");

        shaped(Items.BUBBLE_CORAL_BLOCK)
            .pattern("#D#", "OPA", "#IW")
            .define('#', ElementItems.ORDER_DUST)
            .define('D', ElementItems.ABSORB_DUST)
            .define('O', ElementItems.INHERIT_DUST)
            .define('P', Items.PURPLE_DYE)
            .define('A', ElementItems.METAMORPHOSE_DUST)
            .define('I', ElementItems.REPRODUCE_DUST)
            .define('W', ElementItems.LIFE_DUST)
            .save(out, "crafting/bubble_coral_block");

        shapeless(Items.CARROT)
            .input(Items.BEETROOT)
            .input(ElementItems.METAMORPHOSE_DUST)
            .input(Items.ORANGE_DYE)
            .input(ElementItems.REPRODUCE_DUST)
            .save(out, "crafting/carrot");

        shaped(Items.COCOA_BEANS)
            .pattern("#SD", "JEB", "#SD")
            .define('#', ElementItems.ABSORB_DUST)
            .define('S', Items.SUGAR)
            .define('D', ElementItems.REPRODUCE_DUST)
            .define('J', Items.JUNGLE_LEAVES)
            .define('E', ElementItems.METAMORPHOSE_DUST)
            .define('B', Items.BLACK_DYE)
            .save(out, "crafting/cocoa_beans");

        shapeless(Items.COPPER_BLOCK)
            .input(commonTag("ingots/copper"))
            .input(commonTag("ingots/copper"))
            .input(commonTag("ingots/copper"))
            .input(commonTag("ingots/copper"))
            .input(commonTag("ingots/copper"))
            .input(commonTag("ingots/copper"))
            .input(commonTag("ingots/copper"))
            .input(commonTag("ingots/copper"))
            .input(commonTag("ingots/copper"))
            .save(out, "crafting/copper_block");

        shaped(Items.FIRE_CORAL_BLOCK)
            .pattern("#D#", "URG", "#XE")
            .define('#', ElementItems.ORDER_DUST)
            .define('D', ElementItems.ABSORB_DUST)
            .define('U', ElementItems.INHERIT_DUST)
            .define('R', Items.RED_DYE)
            .define('G', ElementItems.METAMORPHOSE_DUST)
            .define('X', ElementItems.REPRODUCE_DUST)
            .define('E', ElementItems.LIFE_DUST)
            .save(out, "crafting/fire_coral_block");

        shapeless(Items.GRAVEL, 3)
            .input(commonTag("cobblestone"))
            .input(commonTag("cobblestone"))
            .input(commonTag("cobblestone"))
            .input(Items.MOSS_CARPET)
            .save(out, "crafting/gravel");

        shaped(Items.HORN_CORAL_BLOCK)
            .pattern("#D#", "OYC", "#NQ")
            .define('#', ElementItems.ORDER_DUST)
            .define('D', ElementItems.ABSORB_DUST)
            .define('O', ElementItems.INHERIT_DUST)
            .define('Y', Items.YELLOW_DYE)
            .define('C', ElementItems.METAMORPHOSE_DUST)
            .define('N', ElementItems.REPRODUCE_DUST)
            .define('Q', ElementItems.LIFE_DUST)
            .save(out, "crafting/horn_coral_block");

        shapeless(Items.IRON_NUGGET, 7)
            .input(Items.BOWL)
            .input(ItemTags.COALS)
            .input(Items.FLINT)
            .input(ElementItems.METAL_DUST, 6)
            .save(out, "crafting/iron_nugget");

        shapeless(Items.KELP)
            .input(Items.SEAGRASS)
            .input(ElementItems.METAMORPHOSE_DUST)
            .input(ElementItems.REPRODUCE_DUST)
            .save(out, "crafting/kelp");

        shapeless(Items.LAPIS_LAZULI, 2)
            .input(Items.BLUE_DYE)
            .input(ElementItems.CRYSTALLIZE_DUST)
            .input(ElementItems.EARTH_DUST)
            .save(out, "crafting/lapis_lazuli");

        shaped(Items.MELON)
            .pattern("#DW", "FGT", "#E#")
            .define('#', Items.SUGAR)
            .define('D', ElementItems.LIFE_DUST)
            .define('W', Items.WATER_BUCKET)
            .define('F', ElementItems.REPRODUCE_DUST)
            .define('G', Items.GREEN_WOOL)
            .define('T', ElementItems.METAMORPHOSE_DUST)
            .define('E', ElementItems.ABSORB_DUST)
            .save(out, "crafting/melon");

        shapeless(Items.MOSS_BLOCK, 2)
            .input(commonTag("cobblestone"))
            .input(EquipmentItems.SHARPEN_FLINT)
            .input(Items.BONE_MEAL)
            .input(MaterialItems.BLOODY_FLINT)
            .save(out, "crafting/moss_block");

        shapeless(Items.MYCELIUM)
            .input(Items.GRASS_BLOCK)
            .input(commonTag("mushrooms"))
            .input(ElementItems.METAMORPHOSE_DUST)
            .save(out, "crafting/mycelium");

        shapeless(Items.NETHERRACK, 2)
            .input(commonTag("stone"))
            .input(ElementItems.METAMORPHOSE_DUST)
            .input(ElementItems.SMELT_DUST)
            .input(commonTag("stone"))
            .save(out, "crafting/netherrack");

        shaped(Items.NETHER_WART)
            .pattern("#D#", "XRX", "ISI")
            .define('#', ElementItems.REPRODUCE_DUST)
            .define('D', ElementItems.SMELT_DUST)
            .define('X', ElementItems.ABSORB_DUST)
            .define('R', Items.RED_MUSHROOM)
            .define('I', ElementItems.METAMORPHOSE_DUST)
            .define('S', Items.SOUL_SAND)
            .save(out, "crafting/nether_wart");

        shapeless(Items.DIAMOND_BLOCK)
            .input(partialData(Items.COAL_BLOCK, "{neutron:1280}"))
            .input(MaterialItems.ELECTRON)
            .save(out, "crafting/neutron_diamond_block");

        shapeless(Items.GOLD_BLOCK)
            .input(partialData(Items.STONE, "{neutron:1280}"))
            .input(MaterialItems.ELECTRON)
            .save(out, "crafting/neutron_gold_block");

        shaped(Items.OAK_SAPLING)
            .pattern("#D#", "#/#", "JBJ")
            .define('#', ElementItems.LIFE_DUST)
            .define('D', ElementItems.REPRODUCE_DUST)
            .define('/', commonTag("rods/wooden"))
            .define('J', ElementItems.ABSORB_DUST)
            .define('B', Items.BAMBOO)
            .save(out, "crafting/oak_sapling");

        shapeless(Items.POTATO)
            .input(Items.BEETROOT)
            .input(ElementItems.METAMORPHOSE_DUST)
            .input(Items.BROWN_DYE)
            .input(ElementItems.REPRODUCE_DUST, 2)
            .input(Items.YELLOW_DYE)
            .save(out, "crafting/potato");

        shapeless(Items.PRISMARINE_CRYSTALS)
            .input(Items.PRISMARINE_SHARD)
            .input(ElementItems.ABSORB_DUST)
            .input(Items.GLOWSTONE_DUST)
            .save(out, "crafting/prismarine_crystals");

        shaped(Items.PUMPKIN)
            .pattern(" # ", "DGO", "SKX")
            .define('#', ElementItems.LIFE_DUST)
            .define('D', ElementItems.REPRODUCE_DUST)
            .define('G', Items.ORANGE_WOOL)
            .define('O', ElementItems.METAMORPHOSE_DUST)
            .define('S', Items.SUGAR)
            .define('K', ElementItems.ABSORB_DUST)
            .define('X', ElementItems.EARTH_DUST)
            .save(out, "crafting/pumpkin");

        shapeless(Items.COAL)
            .input(MaterialItems.CARBON_FIBER_SCRAP, 4)
            .save(out, "crafting/recycle_carbon_fiber_scrap");

        shapeless(Items.RAW_IRON)
            .input(MaterialItems.IRON_SCRAP, 8)
            .save(out, "crafting/recycle_iron_scrap");

        shapeless(Items.REDSTONE)
            .input(MaterialItems.REDSTONE_SCRAP, 8)
            .save(out, "crafting/recycle_redstone_scrap");

        shaped(Items.RED_MUSHROOM)
            .pattern("#R#", "DGD", "IPI")
            .define('#', ElementItems.METAMORPHOSE_DUST)
            .define('R', Items.RED_DYE)
            .define('D', ElementItems.REPRODUCE_DUST)
            .define('G', Items.GRASS)
            .define('I', ElementItems.EARTH_DUST)
            .define('P', ElementItems.ABSORB_DUST)
            .save(out, "crafting/red_mushroom");

        shaped(Items.SEA_PICKLE)
            .pattern("#T#", "DSA", "KMK")
            .define('#', ElementItems.LIFE_DUST)
            .define('T', Items.TORCH)
            .define('D', ElementItems.REPRODUCE_DUST)
            .define('S', Items.SUGAR_CANE)
            .define('A', ElementItems.ABSORB_DUST)
            .define('K', Items.KELP)
            .define('M', ElementItems.INHERIT_DUST)
            .save(out, "crafting/sea_pickle");

        shapeless(Items.SOUL_SAND, 3)
            .input(commonTag("sand"))
            .input(ElementItems.METAMORPHOSE_DUST)
            .input(ElementItems.SMELT_DUST)
            .input(commonTag("sand"))
            .save(out, "crafting/soul_sand");

        shaped(Items.SPRUCE_SAPLING)
            .pattern(" # ", "#O#", " # ")
            .define('#', ElementItems.METAMORPHOSE_DUST)
            .define('O', Items.OAK_SAPLING)
            .save(out, "crafting/sp1");

        shaped(Items.BIRCH_SAPLING)
            .pattern(" # ", "#S#", " # ")
            .define('#', ElementItems.METAMORPHOSE_DUST)
            .define('S', Items.SPRUCE_SAPLING)
            .save(out, "crafting/sp2");

        shaped(Items.JUNGLE_SAPLING)
            .pattern(" # ", "#B#", " # ")
            .define('#', ElementItems.METAMORPHOSE_DUST)
            .define('B', Items.BIRCH_SAPLING)
            .save(out, "crafting/sp3");

        shaped(Items.ACACIA_SAPLING)
            .pattern(" # ", "#J#", " # ")
            .define('#', ElementItems.METAMORPHOSE_DUST)
            .define('J', Items.JUNGLE_SAPLING)
            .save(out, "crafting/sp4");

        shaped(Items.DARK_OAK_SAPLING)
            .pattern(" # ", "#A#", " # ")
            .define('#', ElementItems.METAMORPHOSE_DUST)
            .define('A', Items.ACACIA_SAPLING)
            .save(out, "crafting/sp5");

        shaped(Items.OAK_SAPLING)
            .pattern(" # ", "#D#", " # ")
            .define('#', ElementItems.METAMORPHOSE_DUST)
            .define('D', Items.DARK_OAK_SAPLING)
            .save(out, "crafting/sp6");

        shaped(Items.SWEET_BERRIES)
            .pattern("#R#", "SDS", "UWU")
            .define('#', ElementItems.REPRODUCE_DUST)
            .define('R', Items.RED_DYE)
            .define('S', Items.SUGAR)
            .define('D', ElementItems.METAMORPHOSE_DUST)
            .define('U', ElementItems.ABSORB_DUST)
            .define('W', Items.SPRUCE_LEAVES)
            .save(out, "crafting/sweet_berries");

        shaped(Items.TUBE_CORAL_BLOCK)
            .pattern("#D#", "UBG", "#JH")
            .define('#', ElementItems.ORDER_DUST)
            .define('D', ElementItems.ABSORB_DUST)
            .define('U', ElementItems.INHERIT_DUST)
            .define('B', Items.BLUE_DYE)
            .define('G', ElementItems.METAMORPHOSE_DUST)
            .define('J', ElementItems.REPRODUCE_DUST)
            .define('H', ElementItems.LIFE_DUST)
            .save(out, "crafting/tube_coral_block");

        shaped(Items.TWISTING_VINES)
            .pattern("#D#", "JVJ", " C ")
            .define('#', ElementItems.REPRODUCE_DUST)
            .define('D', ElementItems.SEEP_DUST)
            .define('J', ElementItems.METAMORPHOSE_DUST)
            .define('V', Items.VINE)
            .define('C', ElementItems.ABSORB_DUST)
            .save(out, "crafting/twistping_vine");

        shapeless(Items.WATER_BUCKET)
            .input(Items.BUCKET)
            .input(WorldItems.RAIN_CRYSTAL)
            .save(out, "crafting/water_bucket");

        shaped(Items.WEEPING_VINES)
            .pattern(" # ", "DVD", "OIO")
            .define('#', ElementItems.ABSORB_DUST)
            .define('D', ElementItems.METAMORPHOSE_DUST)
            .define('V', Items.VINE)
            .define('O', ElementItems.REPRODUCE_DUST)
            .define('I', ElementItems.SEEP_DUST)
            .save(out, "crafting/weeping_vine");

        shaped(Items.BAMBOO)
            .pattern("#DG", "X/X", "XDX")
            .define('#', ElementItems.REPRODUCE_DUST)
            .define('D', ElementItems.LIFE_DUST)
            .define('G', ElementItems.ABSORB_DUST)
            .define('X', ElementItems.ORDER_DUST)
            .define('/', Items.STICK)
            .save(out, "stonecutting/bamboo");

        shaped(Items.CACTUS)
            .pattern("#D#", "CSC", "JAU")
            .define('#', ElementItems.LIFE_DUST)
            .define('D', ElementItems.FIRE_DUST)
            .define('C', ElementItems.LACERATE_DUST)
            .define('S', Items.SUGAR_CANE)
            .define('J', ElementItems.REPRODUCE_DUST)
            .define('A', ElementItems.ABSORB_DUST)
            .define('U', ElementItems.SEEP_DUST)
            .save(out, "stonecutting/cactus");

        shaped(Items.DEAD_BUSH)
            .pattern(" # ", "DOD", " H ")
            .define('#', ElementItems.EXTINGUISH_DUST)
            .define('D', ElementItems.FIRE_DUST)
            .define('O', ItemTags.SAPLINGS)
            .define('H', ElementItems.EARTH_DUST)
            .save(out, "stonecutting/dead_bush");

        shaped(Items.GRASS_BLOCK)
            .pattern("###", "DLN", " M ")
            .define('#', ElementItems.LIFE_DUST)
            .define('D', ElementItems.REPRODUCE_DUST)
            .define('L', Items.DIRT)
            .define('N', ElementItems.SEEP_DUST)
            .define('M', ElementItems.BLOCKING_DUST)
            .save(out, "stonecutting/grass_block");

        shaped(Items.LILY_PAD)
            .pattern("#D#", "WGN", "#K#")
            .define('#', ElementItems.LIFE_DUST)
            .define('D', ElementItems.BLOCKING_DUST)
            .define('W', ElementItems.INHERIT_DUST)
            .define('G', Items.GREEN_CARPET)
            .define('N', ElementItems.REPRODUCE_DUST)
            .define('K', ElementItems.ABSORB_DUST)
            .save(out, "stonecutting/lily_pad");

        shaped(Items.SUGAR_CANE)
            .pattern("#DM", "D/D", "VDV")
            .define('#', ElementItems.REPRODUCE_DUST)
            .define('D', ElementItems.LIFE_DUST)
            .define('M', ElementItems.ABSORB_DUST)
            .define('/', Items.STICK)
            .define('V', ElementItems.ORDER_DUST)
            .save(out, "stonecutting/suga_cane");
    }
}
