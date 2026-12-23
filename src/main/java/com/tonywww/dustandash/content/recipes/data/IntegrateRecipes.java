package com.tonywww.dustandash.content.recipes.data;

import com.tonywww.dustandash.content.material.ElementItems;
import com.tonywww.dustandash.content.material.MaterialBlocks;
import com.tonywww.dustandash.content.material.MaterialItems;
import com.tonywww.dustandash.content.material.ModTags;
import com.tonywww.dustandash.content.world.WorldBlocks;
import com.tonywww.dustandash.core.registry.CoreItems;
import com.tonywww.dustandash.platform.datagen.PlatformDatagen;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import static com.tonywww.dustandash.content.machine.data.IntegrateFile.integrate;

/** Recipes of the integrated block. */
final class IntegrateRecipes {
    private IntegrateRecipes() {
    }

    static void write(PlatformDatagen.Output out) {
        integrate(ElementItems.ABSORB_DUST)
            .level(1)
            .input(Items.BOWL)
            .input(ElementItems.LIFE_DUST, 2)
            .input(ElementItems.EARTH_DUST)
            .save(out, "integrate/absorb_dust");

        integrate(MaterialItems.ALUMINUM_INGOT)
            .level(3)
            .input(ElementItems.ORDER_DUST, 2)
            .input(ElementItems.METAL_DUST, 3)
            .input(ElementItems.CRYSTALLIZE_DUST)
            .input(ElementItems.LACERATE_DUST)
            .input(ElementItems.INHERIT_DUST)
            .save(out, "integrate/aluminum_ingot");

        integrate(Items.BLAZE_ROD)
            .level(2)
            .input(Items.BLAZE_POWDER, 4)
            .save(out, "integrate/blaze_rod");

        integrate(ElementItems.BLOCKING_DUST)
            .level(1)
            .input(Items.BOWL)
            .input(ElementItems.EARTH_DUST, 2)
            .input(ElementItems.ORDER_DUST)
            .save(out, "integrate/blocking_dust");

        integrate(MaterialItems.CARBON_FIBER_PLATE)
            .level(2)
            .input(Items.PAPER)
            .input(Items.SLIME_BALL)
            .input(MaterialItems.CARBON_FIBER, 6)
            .save(out, "integrate/carbon_fiber_plate");

        integrate(Blocks.CLAY)
            .input(ElementItems.EARTH_DUST, 2)
            .input(ElementItems.ORDER_DUST, 2)
            .save(out, "integrate/clay");

        integrate(Items.COAL, 2)
            .level(1)
            .input(ElementItems.CRYSTALLIZE_DUST)
            .input(ElementItems.EARTH_DUST)
            .input(Items.CHARCOAL, 3)
            .save(out, "integrate/coal");

        integrate(MaterialItems.COPPER_INGOT)
            .level(1)
            .input(ElementItems.ORDER_DUST, 2)
            .input(ElementItems.METAL_DUST, 2)
            .input(ElementItems.EARTH_DUST)
            .save(out, "integrate/copper_ingot");

        integrate(ElementItems.CRYSTALLIZE_DUST)
            .level(1)
            .input(Items.BOWL)
            .input(ElementItems.EARTH_DUST, 2)
            .input(ElementItems.METAL_DUST)
            .save(out, "integrate/crystallize_dust");

        integrate(Items.DIAMOND)
            .level(2)
            .input(MaterialItems.CARBON_DUST, 3)
            .input(ElementItems.ORDER_DUST)
            .input(MaterialItems.CARBON_DUST)
            .input(ElementItems.ORDER_DUST)
            .input(MaterialItems.CARBON_DUST)
            .input(ElementItems.ORDER_DUST)
            .save(out, "integrate/diamond");

        integrate(Blocks.DIRT)
            .input(ElementItems.EARTH_DUST, 3)
            .input(ElementItems.ORDER_DUST)
            .save(out, "integrate/dirt");

        integrate(WorldBlocks.DUST, 5)
            .level(2)
            .input(MaterialItems.BOWL_WITH_DUST)
            .input(MaterialItems.DUST_WITH_ENERGY)
            .input(ModTags.Items.ASH)
            .input(ModTags.Items.ASH)
            .input(ModTags.Items.ASH)
            .input(ModTags.Items.ASH)
            .input(ModTags.Items.ASH)
            .input(ModTags.Items.ASH)
            .save(out, "integrate/dust_block");

        integrate(MaterialItems.DUST_WITH_ENERGY, 12)
            .level(3)
            .input(CoreItems.EMPTY, 2)
            .input(ElementItems.METAL_DUST, 3)
            .input(ElementItems.FIRE_DUST, 3)
            .save(out, "integrate/dust_with_energy");

        integrate(ElementItems.EXTINGUISH_DUST)
            .level(1)
            .input(Items.BOWL)
            .input(ElementItems.ORDER_DUST, 2)
            .input(ElementItems.FIRE_DUST)
            .save(out, "integrate/extinguish_dust");

        integrate(Items.GLOWSTONE_DUST)
            .level(2)
            .input(Items.REDSTONE, 2)
            .input(ElementItems.METAMORPHOSE_DUST)
            .save(out, "integrate/glowstone_dust");

        integrate(Items.GOLD_NUGGET, 8)
            .input(ElementItems.ORDER_DUST, 3)
            .input(ElementItems.METAL_DUST, 2)
            .save(out, "integrate/gold");

        integrate(ElementItems.INHERIT_DUST)
            .level(1)
            .input(Items.BOWL)
            .input(ElementItems.LIFE_DUST, 2)
            .input(ElementItems.FIRE_DUST)
            .save(out, "integrate/inherit_dust");

        integrate(Items.IRON_INGOT)
            .input(ElementItems.ORDER_DUST, 2)
            .input(ElementItems.METAL_DUST, 3)
            .save(out, "integrate/iron");

        integrate(ElementItems.LACERATE_DUST)
            .level(1)
            .input(Items.BOWL)
            .input(ElementItems.METAL_DUST, 2)
            .input(ElementItems.LIFE_DUST)
            .save(out, "integrate/lacerate_dust");

        integrate(MaterialItems.LEAD_INGOT)
            .level(2)
            .input(ElementItems.ORDER_DUST, 3)
            .input(ElementItems.METAL_DUST, 4)
            .save(out, "integrate/lead_ingot");

        integrate(ElementItems.METAMORPHOSE_DUST)
            .level(1)
            .input(Items.BOWL)
            .input(ElementItems.FIRE_DUST, 2)
            .input(ElementItems.EARTH_DUST)
            .save(out, "integrate/metamorphose_dust");

        integrate(MaterialItems.NICKEL_INGOT)
            .level(1)
            .input(ElementItems.ORDER_DUST, 2)
            .input(ElementItems.METAL_DUST, 2)
            .save(out, "integrate/nickel_ingot");

        integrate(MaterialItems.OSMIUM_INGOT)
            .level(3)
            .input(ElementItems.ORDER_DUST, 2)
            .input(ElementItems.METAL_DUST, 3)
            .input(ElementItems.CRYSTALLIZE_DUST)
            .input(ElementItems.EXTINGUISH_DUST)
            .input(ElementItems.BLOCKING_DUST)
            .save(out, "integrate/osmium_ingot");

        integrate(MaterialItems.PURE_ENERGY)
            .level(3)
            .input(MaterialItems.DUST_WITH_ENERGY)
            .input(MaterialItems.CARBON_DUST)
            .input(MaterialItems.ELECTRON, 2)
            .save(out, "integrate/pure_energy_lv3");

        integrate(MaterialItems.PURE_ENERGY)
            .level(1)
            .input(MaterialItems.DUST_WITH_ENERGY)
            .input(MaterialItems.ELECTRON, 7)
            .save(out, "integrate/pure_energy");

        integrate(MaterialItems.RAW_ASH_STEEL, 3)
            .level(1)
            .input(Items.IRON_INGOT, 3)
            .input(Items.CHARCOAL)
            .input(Items.IRON_INGOT)
            .input(ModTags.Items.ASH)
            .input(Items.IRON_INGOT)
            .input(ModTags.Items.ASH)
            .save(out, "integrate/raw_ash_steel");

        integrate(Items.REDSTONE, 3)
            .level(1)
            .input(ElementItems.FIRE_DUST)
            .input(ElementItems.ORDER_DUST)
            .input(ModTags.Items.ASH)
            .input(MaterialItems.DUST_WITH_ENERGY)
            .input(ModTags.Items.ASH)
            .save(out, "integrate/redstone");

        integrate(ElementItems.REPRODUCE_DUST)
            .level(1)
            .input(Items.BOWL)
            .input(ElementItems.ORDER_DUST, 2)
            .input(ElementItems.LIFE_DUST)
            .save(out, "integrate/reproduce_dust");

        integrate(ElementItems.SEEP_DUST)
            .level(1)
            .input(Items.BOWL)
            .input(ElementItems.METAL_DUST, 2)
            .input(ElementItems.ORDER_DUST)
            .save(out, "integrate/seep_dust");

        integrate(Items.SLIME_BALL, 2)
            .level(1)
            .input(Items.HONEY_BOTTLE)
            .input(ModTags.Items.ASH)
            .input(ModTags.Items.ASH)
            .input(Items.LIME_DYE)
            .input(ElementItems.ABSORB_DUST)
            .save(out, "integrate/slime_ball");

        integrate(MaterialItems.SILVER_INGOT)
            .level(2)
            .input(ElementItems.ORDER_DUST, 2)
            .input(ElementItems.METAL_DUST, 2)
            .input(ElementItems.FIRE_DUST)
            .save(out, "integrate/sliver_ingot");

        integrate(ElementItems.SMELT_DUST)
            .level(1)
            .input(Items.BOWL)
            .input(ElementItems.FIRE_DUST, 2)
            .input(ElementItems.METAL_DUST)
            .save(out, "integrate/smelt_dust");

        integrate(MaterialItems.TIN_INGOT)
            .level(1)
            .input(ElementItems.ORDER_DUST, 3)
            .input(ElementItems.METAL_DUST, 3)
            .save(out, "integrate/tin_ingot");

        integrate(MaterialBlocks.TITANIUM_SAND_BLOCK)
            .level(2)
            .input(MaterialItems.MANTLE_MIXTURE)
            .input(Items.SAND)
            .input(Items.GUNPOWDER)
            .input(Items.QUARTZ)
            .save(out, "integrate/titanium_sand_block");

        integrate(MaterialItems.TITANIUM_SAND, 2)
            .level(1)
            .input(MaterialItems.REDUCTANT, 2)
            .input(MaterialItems.RAW_TITANIUM_SAND)
            .input(ElementItems.CRYSTALLIZE_DUST)
            .input(MaterialItems.RAW_TITANIUM_SAND)
            .save(out, "integrate/titanium_sand");

        integrate(MaterialItems.URANIUM_INGOT)
            .level(3)
            .input(ElementItems.ORDER_DUST, 2)
            .input(ElementItems.METAL_DUST, 3)
            .input(ElementItems.METAMORPHOSE_DUST)
            .input(ElementItems.EXTINGUISH_DUST)
            .input(ElementItems.SMELT_DUST)
            .save(out, "integrate/uranium_ingot");

        integrate(Items.WITHER_SKELETON_SKULL)
            .level(3)
            .input(ElementItems.SMELT_DUST)
            .input(ElementItems.EXTINGUISH_DUST)
            .input(Items.SKELETON_SKULL)
            .input(Items.NETHERITE_SCRAP)
            .input(ItemTags.COALS)
            .save(out, "integrate/wither_skeleton_skull");
    }
}
