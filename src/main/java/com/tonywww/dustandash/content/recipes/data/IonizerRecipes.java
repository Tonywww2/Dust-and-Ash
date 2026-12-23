package com.tonywww.dustandash.content.recipes.data;

import com.tonywww.dustandash.content.equipment.EquipmentItems;
import com.tonywww.dustandash.content.machine.MachineBlocks;
import com.tonywww.dustandash.content.material.ElementItems;
import com.tonywww.dustandash.content.material.MaterialBlocks;
import com.tonywww.dustandash.content.material.MaterialItems;
import com.tonywww.dustandash.content.material.ModTags;
import com.tonywww.dustandash.content.reactor.ReactorItems;
import com.tonywww.dustandash.content.world.WorldItems;
import com.tonywww.dustandash.platform.datagen.PlatformDatagen;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import static com.tonywww.dustandash.content.machine.data.IonizerFile.ionize;
import static com.tonywww.dustandash.platform.datagen.DataFormat.commonTag;

/** Recipes of the ionizer. */
final class IonizerRecipes {
    private IonizerRecipes() {
    }

    static void write(PlatformDatagen.Output out) {
        ionize(Blocks.WATER, Blocks.AIR)
            .input(MaterialItems.MANTLE_MIXTURE)
            .input(MaterialItems.OXYGEN)
            .input(ElementItems.EARTH_DUST)
            .input(commonTag("ingots/aluminum"))
            .input(MaterialItems.GRAPHITE_ELECTRODE)
            .output(MaterialItems.ALUMINUM_INGOT, 2)
            .empty(1)
            .output(ModTags.Items.ASH)
            .electrons(1)
            .ticks(100)
            .save(out, "ionizer/aluminum_ingot");

        ionize(Blocks.LAVA, Blocks.AIR)
            .input(ElementItems.REPRODUCE_DUST)
            .input(MaterialItems.WATER_MISCIBLE_SOLVENTS)
            .input(ElementItems.CRYSTALLIZE_DUST)
            .input(Items.PURPLE_DYE)
            .input(MachineBlocks.INTEGRATED_FRAME_1)
            .output(Items.BUDDING_AMETHYST)
            .output(ModTags.Items.ASH)
            .output(Items.QUARTZ)
            .output(Items.EMERALD)
            .electrons(3)
            .ticks(1200)
            .costElectrodes()
            .save(out, "ionizer/budding_amethyst");

        ionize(Blocks.WATER, Blocks.AIR)
            .input(MaterialItems.MANTLE_MIXTURE)
            .input(MaterialItems.OXYGEN)
            .input(ElementItems.EARTH_DUST)
            .input(commonTag("ingots/copper"))
            .input(MaterialItems.GRAPHITE_ELECTRODE)
            .output(MaterialItems.COPPER_INGOT, 3)
            .output(MaterialItems.ASH)
            .electrons(1)
            .ticks(100)
            .save(out, "ionizer/copper_ingot");

        ionize(Blocks.CRYING_OBSIDIAN, Blocks.OBSIDIAN)
            .input(ElementItems.FOREVER_DARK_CRYSTAL)
            .input(Items.NETHERITE_BLOCK)
            .input(Items.WITHER_SKELETON_SKULL)
            .input(Items.NETHER_STAR)
            .input(MaterialItems.GRAPHITE_ELECTRODE)
            .output(EquipmentItems.DARK_FORGED_HALO)
            .output(MaterialItems.ASH)
            .empty(2)
            .electrons(64)
            .ticks(6400)
            .costElectrodes()
            .save(out, "ionizer/dark_forged_halo");

        ionize(Blocks.LAVA, Blocks.WATER)
            .input(Items.ENDER_EYE)
            .input(commonTag("obsidian"))
            .input(MaterialBlocks.NETHERITE_MUD)
            .input(MaterialItems.TITANIUM_TUNGSTEN_ALLOY)
            .input(MachineBlocks.INTEGRATED_FRAME_2)
            .output(Items.END_PORTAL_FRAME)
            .output(MaterialItems.ASH, 2)
            .empty(1)
            .electrons(16)
            .ticks(2000)
            .costElectrodes()
            .save(out, "ionizer/end_portal_frame");

        ionize(Blocks.CRYING_OBSIDIAN, Blocks.OBSIDIAN)
            .input(EquipmentItems.TITANIUM_ALLOY_SWORD)
            .input(MaterialItems.GRIND_SOLVENTS)
            .input(Items.SCUTE)
            .input(ElementItems.WIND_CRYSTAL)
            .input(MaterialItems.GRAPHITE_ELECTRODE)
            .output(EquipmentItems.GALE_OTAIJUTSU)
            .output(MaterialItems.ASH)
            .empty(2)
            .electrons(16)
            .ticks(1600)
            .costElectrodes()
            .save(out, "ionizer/gale_otaijutsu");

        ionize(Blocks.WATER, Blocks.AIR)
            .input(MaterialItems.MANTLE_MIXTURE)
            .input(MaterialItems.OXYGEN)
            .input(ElementItems.EARTH_DUST)
            .input(Items.GOLD_INGOT)
            .input(MaterialItems.GRAPHITE_ELECTRODE)
            .output(Items.GOLD_INGOT, 3)
            .output(MaterialItems.ASH)
            .electrons(1)
            .ticks(100)
            .save(out, "ionizer/gold_ingot");

        ionize(Blocks.WATER, Blocks.AIR)
            .input(MaterialItems.MANTLE_MIXTURE)
            .input(MaterialItems.OXYGEN)
            .input(ElementItems.EARTH_DUST)
            .input(Items.IRON_INGOT)
            .input(MaterialItems.GRAPHITE_ELECTRODE)
            .output(Items.IRON_INGOT, 3)
            .output(MaterialItems.ASH)
            .electrons(1)
            .ticks(100)
            .save(out, "ionizer/iron_ingot");

        ionize(Blocks.CRYING_OBSIDIAN, Blocks.OBSIDIAN)
            .input(ElementItems.ETERNAL_LIGHT_CRYSTAL)
            .input(Items.BEACON)
            .input(Items.ENCHANTED_GOLDEN_APPLE)
            .input(Items.NETHER_STAR)
            .input(MaterialItems.GRAPHITE_ELECTRODE)
            .output(EquipmentItems.LIGHT_FORGED_HALO)
            .output(MaterialItems.ASH)
            .empty(2)
            .electrons(64)
            .ticks(6400)
            .costElectrodes()
            .save(out, "ionizer/light_forged_halo");

        ionize(Blocks.CRYING_OBSIDIAN, Blocks.OBSIDIAN)
            .input(EquipmentItems.TITANIUM_ALLOY_GREAT_SWORD)
            .input(MaterialItems.BLOODY_FLINT)
            .input(MaterialItems.REDUCTANT)
            .input(ElementItems.APOTHEOSIS_CRYSTAL)
            .input(MaterialItems.GRAPHITE_ELECTRODE)
            .output(EquipmentItems.JUDGEMENT)
            .output(MaterialItems.ASH)
            .empty(2)
            .electrons(16)
            .ticks(1600)
            .costElectrodes()
            .save(out, "ionizer/judgement");

        ionize(Blocks.WATER, Blocks.AIR)
            .input(MaterialItems.MANTLE_MIXTURE)
            .input(MaterialItems.OXYGEN)
            .input(ElementItems.EARTH_DUST)
            .input(commonTag("ingots/lead"))
            .input(MaterialItems.GRAPHITE_ELECTRODE)
            .output(MaterialItems.LEAD_INGOT, 2)
            .empty(1)
            .output(MaterialItems.ASH)
            .electrons(1)
            .ticks(200)
            .save(out, "ionizer/lead_ingot");

        ionize(Blocks.CRYING_OBSIDIAN, Blocks.OBSIDIAN)
            .input(EquipmentItems.TITANIUM_ALLOY_GREAT_SWORD)
            .input(WorldItems.ECHO_ACTIVATOR)
            .input(Items.GLISTERING_MELON_SLICE)
            .input(ElementItems.PARASITISM_CRYSTAL)
            .input(MaterialItems.GRAPHITE_ELECTRODE)
            .output(EquipmentItems.LORD_OF_BLOOD)
            .output(MaterialItems.ASH)
            .empty(2)
            .electrons(16)
            .ticks(1600)
            .costElectrodes()
            .save(out, "ionizer/lord_of_blood");

        ionize(Blocks.WATER, Blocks.AIR)
            .input(MaterialItems.MANTLE_MIXTURE)
            .input(MaterialItems.OXYGEN)
            .input(ElementItems.EARTH_DUST)
            .input(commonTag("ingots/nickel"))
            .input(MaterialItems.GRAPHITE_ELECTRODE)
            .output(MaterialItems.NICKEL_INGOT, 3)
            .output(MaterialItems.ASH)
            .electrons(1)
            .ticks(100)
            .save(out, "ionizer/nickel_ingot");

        ionize(Blocks.WATER, Blocks.AIR)
            .input(MaterialItems.MANTLE_MIXTURE)
            .input(MaterialItems.OXYGEN)
            .input(ElementItems.EARTH_DUST)
            .input(commonTag("ingots/osmium"))
            .input(MaterialItems.GRAPHITE_ELECTRODE)
            .output(MaterialItems.OSMIUM_INGOT, 2)
            .empty(1)
            .output(MaterialItems.ASH)
            .electrons(1)
            .ticks(200)
            .save(out, "ionizer/osmium_ingot");

        ionize(Blocks.CRYING_OBSIDIAN, Blocks.OBSIDIAN)
            .input(EquipmentItems.TITANIUM_ALLOY_SWORD)
            .input(ReactorItems.REFINED_URANIUM)
            .input(Items.ROTTEN_FLESH)
            .input(ElementItems.DEPRAVITY_CRYSTAL)
            .input(MaterialItems.GRAPHITE_ELECTRODE)
            .output(EquipmentItems.ROTTEN_BLADE)
            .output(MaterialItems.ASH)
            .empty(2)
            .electrons(16)
            .ticks(1600)
            .costElectrodes()
            .save(out, "ionizer/rotten_blade");

        ionize(Blocks.WATER, Blocks.AIR)
            .input(Items.KELP)
            .input(MaterialItems.GLASS_CONTAINER, 2)
            .input(commonTag("ingots/lead"))
            .input(MaterialItems.GRAPHITE_ELECTRODE)
            .output(MaterialItems.HYDROGEN)
            .output(MaterialItems.OXYGEN)
            .output(MaterialItems.SODIUM_DUST)
            .output(MaterialItems.CHLORINE)
            .electrons(1)
            .ticks(200)
            .save(out, "ionizer/sea_water");

        ionize(Blocks.CRYING_OBSIDIAN, Blocks.OBSIDIAN)
            .input(EquipmentItems.TITANIUM_ALLOY_GREAT_SWORD)
            .input(MaterialItems.GRIND_SOLVENTS)
            .input(Items.SCUTE)
            .input(ElementItems.FIRE_CRYSTAL)
            .input(MaterialItems.GRAPHITE_ELECTRODE)
            .output(EquipmentItems.SUNBURN_MEGA_SWORD)
            .output(MaterialItems.ASH)
            .empty(2)
            .electrons(16)
            .ticks(1600)
            .costElectrodes()
            .save(out, "ionizer/sunburn_mega_sword");

        ionize(Blocks.WATER, Blocks.AIR)
            .input(MaterialItems.MANTLE_MIXTURE)
            .input(MaterialItems.OXYGEN)
            .input(ElementItems.EARTH_DUST)
            .input(commonTag("ingots/tin"))
            .input(MaterialItems.GRAPHITE_ELECTRODE)
            .output(MaterialItems.TIN_INGOT, 3)
            .output(MaterialItems.ASH)
            .electrons(1)
            .ticks(100)
            .save(out, "ionizer/tin_ingot");

        ionize(Blocks.LAVA, Blocks.AIR)
            .input(ElementItems.SMELT_DUST)
            .input(MaterialItems.HYDROGEN)
            .input(ElementItems.METAMORPHOSE_DUST)
            .input(commonTag("ingots/aluminum"))
            .input(commonTag("ingots/titanium"))
            .output(MaterialItems.TITANIUM_ALUMINUM_ALLOY)
            .output(MaterialItems.ASH)
            .output(Items.OBSIDIAN)
            .empty(1)
            .electrons(3)
            .ticks(400)
            .costElectrodes()
            .save(out, "ionizer/titanium_aluminum_alloy");

        ionize(Blocks.LAVA, Blocks.AIR)
            .input(ElementItems.SMELT_DUST)
            .input(MaterialItems.HYDROGEN)
            .input(ElementItems.METAMORPHOSE_DUST)
            .input(commonTag("ingots/tungsten"))
            .input(commonTag("ingots/titanium"))
            .output(MaterialItems.TITANIUM_TUNGSTEN_ALLOY)
            .output(MaterialItems.ASH)
            .output(Items.OBSIDIAN)
            .output(MaterialItems.ASH)
            .electrons(4)
            .ticks(800)
            .costElectrodes()
            .save(out, "ionizer/titanium_tungsten_alloy");

        ionize(Blocks.WATER, Blocks.AIR)
            .input(MaterialItems.MANTLE_MIXTURE)
            .input(MaterialItems.OXYGEN)
            .input(ElementItems.EARTH_DUST)
            .input(commonTag("ingots/uranium"))
            .input(MaterialItems.GRAPHITE_ELECTRODE)
            .output(MaterialItems.URANIUM_INGOT, 2)
            .empty(1)
            .output(MaterialItems.ASH)
            .electrons(1)
            .ticks(200)
            .save(out, "ionizer/uranium_ingot");

        ionize(Blocks.WATER, Blocks.AIR)
            .input(ModTags.Items.ASH)
            .input(MaterialItems.GLASS_CONTAINER, 2)
            .input(commonTag("ingots/lead"))
            .input(MaterialItems.GRAPHITE_ELECTRODE)
            .output(MaterialItems.HYDROGEN, 2)
            .output(MaterialItems.OXYGEN)
            .output(MaterialItems.ASH)
            .electrons(1)
            .ticks(100)
            .save(out, "ionizer/water");

        ionize(Blocks.CRYING_OBSIDIAN, Blocks.OBSIDIAN)
            .input(ElementItems.VOID_CRYSTAL)
            .input(Items.TOTEM_OF_UNDYING)
            .input(Items.END_CRYSTAL)
            .input(Items.NETHER_STAR)
            .input(MaterialItems.GRAPHITE_ELECTRODE)
            .output(EquipmentItems.VOID_RING)
            .output(MaterialItems.ASH)
            .empty(2)
            .electrons(64)
            .ticks(12800)
            .costElectrodes()
            .save(out, "ionizer/void_ring");

        ionize(Blocks.CRYING_OBSIDIAN, Blocks.OBSIDIAN)
            .input(EquipmentItems.TITANIUM_ALLOY_SWORD)
            .input(MaterialItems.MAGNET)
            .input(Items.NETHER_STAR)
            .input(ElementItems.SILVER_CRYSTAL)
            .input(MaterialItems.GRAPHITE_ELECTRODE)
            .output(EquipmentItems.WHITE_LIGHTNING)
            .output(MaterialItems.ASH)
            .empty(2)
            .electrons(16)
            .ticks(1600)
            .costElectrodes()
            .save(out, "ionizer/white_lightning");
    }
}
