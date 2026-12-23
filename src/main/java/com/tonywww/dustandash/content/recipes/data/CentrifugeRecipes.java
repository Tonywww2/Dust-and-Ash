package com.tonywww.dustandash.content.recipes.data;

import com.tonywww.dustandash.content.material.ElementItems;
import com.tonywww.dustandash.content.material.MaterialBlocks;
import com.tonywww.dustandash.content.material.MaterialItems;
import com.tonywww.dustandash.content.material.ModTags;
import com.tonywww.dustandash.content.reactor.ReactorItems;
import com.tonywww.dustandash.content.world.WorldBlocks;
import com.tonywww.dustandash.core.registry.CoreItems;
import com.tonywww.dustandash.platform.datagen.PlatformDatagen;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;

import static com.tonywww.dustandash.content.machine.data.CentrifugeFile.centrifuge;
import static com.tonywww.dustandash.platform.datagen.DataFormat.commonTag;
import static com.tonywww.dustandash.platform.datagen.DataFormat.exactData;

/** Recipes of the centrifuge. */
final class CentrifugeRecipes {
    private CentrifugeRecipes() {
    }

    static void write(PlatformDatagen.Output out) {
        centrifuge(200)
            .input(MaterialItems.CRUSHED_SEEDS)
            .input(MaterialItems.GLASS_CONTAINER)
            .empty(4)
            .output(MaterialItems.BASE_OIL)
            .empty(3)
            .save(out, "centrifuge/base_oil");

        centrifuge(200)
            .input(Items.MAGMA_CREAM)
            .input(CoreItems.EMPTY)
            .empty(1)
            .output(Items.BLAZE_POWDER)
            .empty(2)
            .output(ElementItems.FIRE_DUST)
            .empty(3)
            .save(out, "centrifuge/blaze_powder");

        centrifuge(400)
            .input(commonTag("storage_blocks/coal"))
            .input(CoreItems.EMPTY)
            .output(ElementItems.EARTH_DUST)
            .empty(1)
            .output(MaterialItems.CARBON_DUST, 4)
            .empty(1)
            .output(MaterialItems.CARBON_DUST)
            .save(out, "centrifuge/carbon_dust");

        centrifuge(200)
            .input(WorldBlocks.DUST)
            .input(MaterialItems.WATER_MISCIBLE_SOLVENTS)
            .output(ElementItems.LIFE_DUST, 2)
            .output(ElementItems.METAL_DUST, 2)
            .empty(1)
            .output(ElementItems.ORDER_DUST)
            .output(ElementItems.EARTH_DUST)
            .output(ElementItems.FIRE_DUST)
            .save(out, "centrifuge/dust");

        centrifuge(400)
            .input(MaterialItems.MAGNET)
            .input(CoreItems.EMPTY)
            .output(MaterialItems.ELECTRON)
            .empty(1)
            .output(MaterialItems.ELECTRON)
            .output(Items.IRON_NUGGET, 2)
            .output(MaterialItems.ELECTRON)
            .output(Items.IRON_NUGGET)
            .output(MaterialItems.ELECTRON)
            .save(out, "centrifuge/electron");

        centrifuge(200)
            .input(ItemTags.FLOWERS)
            .input(CoreItems.EMPTY)
            .empty(1)
            .output(ElementItems.LIFE_DUST)
            .empty(2)
            .output(ElementItems.LIFE_DUST)
            .output(ElementItems.ORDER_DUST)
            .empty(2)
            .save(out, "centrifuge/flowers");

        centrifuge(200)
            .input(Items.GRAVEL)
            .input(CoreItems.EMPTY)
            .empty(3)
            .output(ElementItems.METAL_DUST)
            .empty(2)
            .output(ElementItems.EARTH_DUST, 2)
            .save(out, "centrifuge/gravel");

        centrifuge(600)
            .input(Items.BEACON)
            .input(MaterialItems.GRIND_SOLVENTS)
            .empty(1)
            .output(Items.SAND)
            .output(Items.HEART_OF_THE_SEA)
            .output(Items.OBSIDIAN)
            .empty(1)
            .output(MaterialItems.DUST_WITH_ENERGY)
            .empty(1)
            .output(Items.SAND)
            .save(out, "centrifuge/heart_of_the_sea");

        centrifuge(200)
            .input(Items.HONEY_BOTTLE)
            .input(MaterialItems.WATER_MISCIBLE_SOLVENTS)
            .output(Items.HONEY_BOTTLE)
            .empty(2)
            .output(Items.HONEY_BOTTLE)
            .output(MaterialItems.BASE_OIL)
            .output(Items.HONEY_BOTTLE)
            .empty(2)
            .save(out, "centrifuge/honey_copy");

        centrifuge(6000)
            .input(MaterialItems.PURE_ENERGY)
            .input(exactData(Items.POTION, "{Potion:\"minecraft:water\"}"))
            .output(MaterialItems.SOUL_OF_LIGHT)
            .empty(6)
            .output(MaterialItems.PURE_DARKNESS)
            .save(out, "centrifuge/light_and_darkness");

        centrifuge(200)
            .input(Items.MAGMA_BLOCK)
            .input(CoreItems.EMPTY)
            .empty(2)
            .output(Items.MAGMA_CREAM)
            .empty(1)
            .output(ElementItems.FIRE_DUST)
            .output(Items.MAGMA_CREAM)
            .empty(2)
            .save(out, "centrifuge/magma_cream");

        centrifuge(400)
            .input(Items.BRAIN_CORAL_BLOCK)
            .input(MaterialItems.BASE_OIL)
            .empty(1)
            .output(Items.BONE_MEAL)
            .empty(1)
            .output(Items.NAUTILUS_SHELL)
            .output(Items.BONE_MEAL, 2)
            .output(Items.PRISMARINE_SHARD)
            .empty(1)
            .save(out, "centrifuge/nautilus_shell");

        centrifuge(1200)
            .input(MaterialBlocks.NETHERITE_MUD)
            .input(MaterialItems.WATER_MISCIBLE_SOLVENTS)
            .empty(1)
            .output(Items.GOLD_NUGGET)
            .empty(1)
            .output(Items.NETHERITE_SCRAP)
            .output(Items.BONE_MEAL)
            .empty(1)
            .output(Items.COAL)
            .empty(1)
            .save(out, "centrifuge/netherite_scrap");

        centrifuge(200)
            .input(Items.TUBE_CORAL_BLOCK)
            .input(MaterialItems.BASE_OIL)
            .output(Items.STICK)
            .empty(2)
            .output(Items.PRISMARINE_SHARD)
            .empty(1)
            .output(ElementItems.ORDER_DUST)
            .output(Items.PRISMARINE_SHARD)
            .empty(1)
            .save(out, "centrifuge/prismarine_shard");

        centrifuge(200)
            .input(Items.SOUL_SAND)
            .input(MaterialItems.BASE_OIL)
            .output(ElementItems.EARTH_DUST)
            .empty(2)
            .output(Items.SAND)
            .empty(1)
            .output(ElementItems.FIRE_DUST)
            .empty(1)
            .output(Items.QUARTZ)
            .save(out, "centrifuge/quartz");

        centrifuge(600)
            .input(MaterialBlocks.TITANIUM_SAND_BLOCK)
            .input(MaterialItems.GRIND_SOLVENTS)
            .output(ElementItems.EARTH_DUST)
            .empty(1)
            .output(MaterialItems.RAW_TITANIUM_SAND)
            .empty(1)
            .output(Items.SAND)
            .empty(2)
            .output(MaterialItems.RAW_TITANIUM_SAND)
            .save(out, "centrifuge/raw_titanium_sand");

        centrifuge(160)
            .input(Items.TORCH)
            .input(CoreItems.EMPTY)
            .output(ElementItems.FIRE_DUST)
            .empty(7)
            .save(out, "centrifuge/torch");

        centrifuge(6000)
            .input(Items.NETHERITE_INGOT)
            .input(MaterialItems.GRIND_SOLVENTS)
            .output(ElementItems.FIRE_DUST)
            .output(Items.GOLD_NUGGET)
            .output(ElementItems.METAL_DUST)
            .output(MaterialItems.TUNGSTEN_DUST)
            .output(Items.GOLD_NUGGET)
            .output(ElementItems.FIRE_DUST)
            .output(ElementItems.EARTH_DUST)
            .output(ElementItems.METAL_DUST)
            .save(out, "centrifuge/tungsten_dust");

        centrifuge(400)
            .input(exactData(ReactorItems.U235_FUEL.get(), "{Damage:0}"))
            .input(ElementItems.EARTH_GEM)
            .output(ReactorItems.U235_FUEL_EARTH)
            .output(ElementItems.EARTH_DUST)
            .empty(6)
            .save(out, "centrifuge/u235_earth");

        centrifuge(400)
            .input(exactData(ReactorItems.U235_FUEL.get(), "{Damage:0}"))
            .input(ElementItems.FIRE_GEM)
            .output(ReactorItems.U235_FUEL_FIRE)
            .output(ElementItems.FIRE_DUST)
            .empty(6)
            .save(out, "centrifuge/u235_fire");

        centrifuge(400)
            .input(exactData(ReactorItems.U235_FUEL.get(), "{Damage:0}"))
            .input(ElementItems.LIFE_GEM)
            .output(ReactorItems.U235_FUEL_LIFE)
            .output(ElementItems.LIFE_DUST)
            .empty(6)
            .save(out, "centrifuge/u235_life");

        centrifuge(400)
            .input(exactData(ReactorItems.U235_FUEL.get(), "{Damage:0}"))
            .input(ElementItems.METAL_GEM)
            .output(ReactorItems.U235_FUEL_METAL)
            .output(ElementItems.METAL_DUST)
            .empty(6)
            .save(out, "centrifuge/u235_metal");

        centrifuge(400)
            .input(exactData(ReactorItems.U235_FUEL.get(), "{Damage:0}"))
            .input(ElementItems.ORDER_GEM)
            .output(ReactorItems.U235_FUEL_ORDER)
            .output(ElementItems.ORDER_DUST)
            .empty(6)
            .save(out, "centrifuge/u235_order");

        centrifuge(160)
            .input(commonTag("ingots/uranium"))
            .input(MaterialItems.GLASS_CONTAINER)
            .output(ElementItems.METAL_DUST)
            .output(ReactorItems.REFINED_URANIUM)
            .empty(3)
            .output(ElementItems.METAL_DUST)
            .empty(2)
            .save(out, "centrifuge/uranium");

        centrifuge(100)
            .input(ModTags.Items.ASH)
            .input(MaterialItems.GLASS_CONTAINER)
            .empty(2)
            .output(Items.LIGHT_GRAY_DYE)
            .output(MaterialItems.WOOD_ASH)
            .empty(4)
            .save(out, "centrifuge/wood_ash");
    }
}
