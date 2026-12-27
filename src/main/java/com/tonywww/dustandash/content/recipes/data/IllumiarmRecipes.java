package com.tonywww.dustandash.content.recipes.data;

import com.tonywww.dustandash.content.illumiarm.IllumiarmBlocks;
import com.tonywww.dustandash.content.illumiarm.IllumiarmItems;
import com.tonywww.dustandash.content.material.ElementItems;
import com.tonywww.dustandash.content.material.MaterialItems;
import com.tonywww.dustandash.platform.PlatformRegistry;
import com.tonywww.dustandash.platform.datagen.PlatformDatagen;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.function.Supplier;

import static com.tonywww.dustandash.content.machine.data.IntegrateFile.integrate;
import static com.tonywww.dustandash.content.machine.data.MillingFile.milling;
import static com.tonywww.dustandash.core.datagen.CraftingRecipes.shapeless;

/** Recipes of the Illumiarms, of their parts and of the seed from which petals grow. */
final class IllumiarmRecipes {
    private IllumiarmRecipes() {
    }

    static void write(PlatformDatagen.Output out) {
        bodies(out);
        heads(out);
        mirrors(out);
        core(out, IllumiarmItems.METAL_CORE, ElementItems.METAL_GEM, 1);
        core(out, IllumiarmItems.LIFE_CORE, ElementItems.LIFE_GEM, 1);
        core(out, IllumiarmItems.ORDER_CORE, ElementItems.ORDER_GEM, 1);
        core(out, IllumiarmItems.FIRE_CORE, ElementItems.FIRE_GEM, 1);
        core(out, IllumiarmItems.EARTH_CORE, ElementItems.EARTH_GEM, 1);
        core(out, IllumiarmItems.REPRODUCE_CORE, ElementItems.REPRODUCE_DUST, 2);
        core(out, IllumiarmItems.INHERIT_CORE, ElementItems.INHERIT_DUST, 2);
        core(out, IllumiarmItems.METAMORPHOSE_CORE, ElementItems.METAMORPHOSE_DUST, 2);
        core(out, IllumiarmItems.CRYSTALLIZE_CORE, ElementItems.CRYSTALLIZE_DUST, 2);
        core(out, IllumiarmItems.SEEP_CORE, ElementItems.SEEP_DUST, 2);
        core(out, IllumiarmItems.EXTINGUISH_CORE, ElementItems.EXTINGUISH_DUST, 2);
        core(out, IllumiarmItems.ABSORB_CORE, ElementItems.ABSORB_DUST, 2);
        core(out, IllumiarmItems.SMELT_CORE, ElementItems.SMELT_DUST, 2);
        core(out, IllumiarmItems.BLOCKING_CORE, ElementItems.BLOCKING_DUST, 2);
        core(out, IllumiarmItems.LACERATE_CORE, ElementItems.LACERATE_DUST, 2);
        shapeless(IllumiarmBlocks.LAMP_FLOWER)
            .input(MaterialItems.CRUSHED_SEEDS)
            .input(MaterialItems.DUST_WITH_ENERGY)
            .save(out, "crafting/lamp_flower");
    }

    /** What makes the difference is the lever that balances one, and the plate for the sheath of the other. */
    private static void bodies(PlatformDatagen.Output out) {
        integrate(IllumiarmItems.ASH_STEEL_ILLUMIARM)
            .level(1)
            .input(MaterialItems.ASH_STEEL_INGOT, 3)
            .input(MaterialItems.GLASS_CONTAINER)
            .input(MaterialItems.REDSTONE_VACUUM_TUBE)
            .input(MaterialItems.ASH_STEEL_LEVER)
            .save(out, "integrate/ash_steel_illumiarm");
        integrate(IllumiarmItems.ASH_STEEL_MELEE_ILLUMIARM)
            .level(1)
            .input(MaterialItems.ASH_STEEL_INGOT, 3)
            .input(MaterialItems.GLASS_CONTAINER)
            .input(MaterialItems.REDSTONE_VACUUM_TUBE)
            .input(MaterialItems.ASH_STEEL_HEAVY_PLATE)
            .save(out, "integrate/ash_steel_melee_illumiarm");
        integrate(IllumiarmItems.TITANIUM_ILLUMIARM)
            .level(2)
            .input(MaterialItems.TITANIUM_TUNGSTEN_ALLOY, 3)
            .input(MaterialItems.TITANIUM_HEAVY_PLATE)
            .input(MaterialItems.MAGNET)
            .input(MaterialItems.GLASS_CONTAINER)
            .input(MaterialItems.REDSTONE_VACUUM_TUBE)
            .input(MaterialItems.ASH_STEEL_LEVER)
            .save(out, "integrate/titanium_illumiarm");
        integrate(IllumiarmItems.TITANIUM_MELEE_ILLUMIARM)
            .level(2)
            .input(MaterialItems.TITANIUM_TUNGSTEN_ALLOY, 3)
            .input(MaterialItems.TITANIUM_HEAVY_PLATE, 2)
            .input(MaterialItems.MAGNET)
            .input(MaterialItems.GLASS_CONTAINER)
            .input(MaterialItems.REDSTONE_VACUUM_TUBE)
            .save(out, "integrate/titanium_melee_illumiarm");
    }

    private static void heads(PlatformDatagen.Output out) {
        milling(IllumiarmItems.PIERCE_HEAD)
            .pattern("   #G", "  #G#", " #G# ", "#A#  ", "##   ")
            .define('#', MaterialItems.ASH_STEEL_SCRAP)
            .define('G', Items.GLOWSTONE_DUST)
            .define('A', ElementItems.SMELT_DUST)
            .catalyst(MaterialItems.GLASS_CONTAINER)
            .save(out, "milling/pierce_head");
        milling(IllumiarmItems.BLADE_HEAD)
            .pattern("  #GG", " #GG#", "#GG# ", "#A#  ", "##   ")
            .define('#', MaterialItems.ASH_STEEL_SCRAP)
            .define('G', Items.GLOWSTONE_DUST)
            .define('A', ElementItems.LACERATE_DUST)
            .catalyst(MaterialItems.GLASS_CONTAINER)
            .save(out, "milling/blade_head");
    }

    /** Glass, and on it what throws back the light. */
    private static void mirrors(PlatformDatagen.Output out) {
        integrate(IllumiarmItems.STRAIGHT_MIRROR)
            .level(1)
            .input(MaterialItems.GLASS_CONTAINER, 2)
            .input(MaterialItems.NICKEL_INGOT)
            .input(ElementItems.METAL_DUST)
            .save(out, "integrate/straight_mirror");
        milling(IllumiarmItems.PRISM_MIRROR)
            .pattern("  Q  ", " QAQ ", " QAQ ", "QQAQQ", "#####")
            .define('#', MaterialItems.IRON_SCRAP)
            .define('Q', Items.QUARTZ)
            .define('A', ElementItems.ORDER_DUST)
            .catalyst(MaterialItems.GLASS_CONTAINER)
            .save(out, "milling/prism_mirror");
        integrate(IllumiarmItems.FOCUS_MIRROR)
            .level(1)
            .input(MaterialItems.GLASS_CONTAINER, 2)
            .input(MaterialItems.COPPER_INGOT)
            .input(ElementItems.FIRE_DUST)
            .save(out, "integrate/focus_mirror");
    }

    /** A wick in a container. */
    private static void core(PlatformDatagen.Output out, Supplier<Item> core, Supplier<Item> element, int count) {
        integrate(core)
            .level(1)
            .input(element, count)
            .input(MaterialItems.GLASS_CONTAINER)
            .input(Items.STRING)
            .input(MaterialItems.DUST_WITH_ENERGY)
            .save(out, "integrate/" + PlatformRegistry.name(core));
    }
}
