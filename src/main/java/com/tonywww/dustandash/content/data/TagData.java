package com.tonywww.dustandash.content.data;

import com.tonywww.dustandash.content.equipment.EquipmentItems;
import com.tonywww.dustandash.content.machine.MachineBlocks;
import com.tonywww.dustandash.content.material.ElementItems;
import com.tonywww.dustandash.content.material.MaterialBlocks;
import com.tonywww.dustandash.content.material.MaterialItems;
import com.tonywww.dustandash.content.material.ModTags;
import com.tonywww.dustandash.content.reactor.ReactorBlocks;
import com.tonywww.dustandash.content.reactor.ReactorItems;
import com.tonywww.dustandash.content.world.WorldBlocks;
import com.tonywww.dustandash.platform.PlatformIdentifier;
import com.tonywww.dustandash.platform.datagen.PlatformDatagen;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import static com.tonywww.dustandash.core.datagen.TagFile.blocks;
import static com.tonywww.dustandash.core.datagen.TagFile.items;
import static com.tonywww.dustandash.platform.datagen.DataFormat.commonBlockTag;
import static com.tonywww.dustandash.platform.datagen.DataFormat.commonTag;

/** Writes the block and item tags. */
public final class TagData {
    private static final TagKey<Item> ELEMENT_CRYSTALS = ownTag("element_crystals");
    private static final TagKey<Item> LEVEL_1_DUST = ownTag("lv1_dust");
    private static final TagKey<Item> LEVEL_2_DUST = ownTag("lv2_dust");
    private static final TagKey<Item> LEVEL_3_DUST = ownTag("lv3_dust");

    private TagData() {
    }

    private static TagKey<Item> ownTag(String name) {
        return TagKey.create(Registries.ITEM, PlatformIdentifier.id(name));
    }

    /** A tag of vanilla that Forge 1.20.1 does not know. */
    private static TagKey<Item> vanillaTag(String name) {
        return TagKey.create(Registries.ITEM, PlatformIdentifier.id("minecraft", name));
    }

    public static void write(PlatformDatagen.Output out) {
        blockTags(out);
        itemTags(out);
        commonItemTags(out);
        equipmentTags(out);
    }

    private static void blockTags(PlatformDatagen.Output out) {
        blocks(ModTags.Blocks.DUST_ABLE)
            .addTags(BlockTags.LOGS, BlockTags.PLANKS, BlockTags.SLABS, BlockTags.WOOL, BlockTags.STONE_BRICKS,
                commonBlockTag("cobblestone"), commonBlockTag("gravel"))
            .add(Blocks.STONE)
            .add(MaterialBlocks.SMOOTH_COBBLESTONE)
            .save(out);
        blocks(ModTags.Blocks.NOT_DUST_ABLE).addTags(commonBlockTag("storage_blocks")).save(out);
        blocks(ModTags.Blocks.FISSION_REACTOR_WALL)
            .addTags(commonBlockTag("storage_blocks"))
            .add(Blocks.GRAY_STAINED_GLASS, Blocks.GRAY_CONCRETE)
            .add(ReactorBlocks.NEUTRON_PORT)
            .save(out);
        blocks(ModTags.Blocks.STOPS_NEUTRONS).addTags(BlockTags.ICE).save(out);
        blocks(BlockTags.MOSS_REPLACEABLE).add(MaterialBlocks.COBBLESTONE_WITH_MOSS).save(out);
        blocks(BlockTags.MINEABLE_WITH_AXE).add(MaterialBlocks.LOG_PILE).save(out);
        // Nothing yet; the file has always been there.
        blocks(BlockTags.MINEABLE_WITH_HOE).save(out);
        blocks(BlockTags.MINEABLE_WITH_PICKAXE)
            .add(MachineBlocks.INTEGRATED_BLOCK, MaterialBlocks.ENERGIZED_COBBLESTONE, MachineBlocks.ASH_COLLECTOR,
                MachineBlocks.MILLING_MACHINE, MachineBlocks.CENTRIFUGE, MachineBlocks.CENTRIFUGE_ACCELERATOR_1,
                MachineBlocks.CENTRIFUGE_ACCELERATOR_2, MachineBlocks.CENTRIFUGE_ACCELERATOR_3, MachineBlocks.CENTRIFUGE_ACCELERATOR_4,
                MachineBlocks.AUTOMATIC_MILLING_RECYCLER, MachineBlocks.IONIZER, MaterialBlocks.BLOCK_OF_ASH_STEEL,
                MachineBlocks.INTEGRATED_FRAME_1, MachineBlocks.INTEGRATED_FRAME_2, MachineBlocks.INTEGRATED_FRAME_3,
                MaterialBlocks.COOLED_MAGMA_BLOCK, MaterialBlocks.COBBLESTONE_WITH_MOSS, MachineBlocks.ITEM_SENDER,
                MaterialBlocks.STRENGTHENED_CEMENT, ReactorBlocks.FISSION_REACTOR_CONTROLLER, ReactorBlocks.FISSION_REACTOR_CASING,
                ReactorBlocks.FISSION_REACTOR_COOLING_CELL, ReactorBlocks.FISSION_REACTOR_FUEL_CELL,
                ReactorBlocks.FISSION_REACTOR_INTERFACE, ReactorBlocks.NEUTRON_PORT, ReactorBlocks.NEUTRON_GUIDE,
                ReactorBlocks.CRYSTAL_BEND, ReactorBlocks.NEUTRON_CONTAINER, ReactorBlocks.LIGHT_NEUTRON_CONTAINER,
                ReactorBlocks.VOID_NEUTRON_CONTAINER, ReactorBlocks.BOMBARDMENT_CHAMBER, ReactorBlocks.DEATH_RAY,
                MaterialBlocks.SMOOTH_COBBLESTONE)
            .save(out);
        blocks(BlockTags.MINEABLE_WITH_SHOVEL)
            .add(WorldBlocks.DUST_SOURCE, MaterialBlocks.TITANIUM_SAND_BLOCK, MaterialBlocks.NETHERITE_MUD)
            .save(out);
    }

    private static void itemTags(PlatformDatagen.Output out) {
        items(ModTags.Items.CRAFT_MATERIAL)
            .addTags(ModTags.Items.ELEMENT_DUST)
            .add(Items.BOWL, Items.HONEY_BOTTLE, Items.CHARCOAL, Items.REDSTONE, Items.SLIME_BALL, Items.PAPER, Items.SAND,
                Items.GUNPOWDER, Items.QUARTZ)
            .add(MaterialItems.BOWL_WITH_DUST, MaterialItems.DUST_WITH_ENERGY, MaterialItems.ASH, MaterialItems.CARBON_DUST,
                MaterialItems.CARBON_FIBER, MaterialItems.MANTLE_MIXTURE)
            .save(out);
        items(ModTags.Items.SCRAPS)
            .add(MaterialItems.IRON_SCRAP, MaterialItems.REDSTONE_SCRAP, MaterialItems.ASH_STEEL_SCRAP,
                MaterialItems.CARBON_FIBER_SCRAP, MaterialItems.TITANIUM_PLATE_SCRAP)
            .save(out);
        items(ModTags.Items.MILLING_BLACKLIST)
            .add(MaterialItems.IRON_SCRAP, MaterialItems.REDSTONE_SCRAP, MaterialItems.ASH_STEEL_SCRAP,
                MaterialItems.CARBON_FIBER_SCRAP, MaterialItems.TITANIUM_PLATE_SCRAP)
            .save(out);
        items(ModTags.Items.CENTRIFUGE_CATALYST)
            .add(MaterialItems.WATER_MISCIBLE_SOLVENTS, MaterialItems.GRIND_SOLVENTS, MaterialItems.BASE_OIL,
                MaterialItems.GLASS_CONTAINER, ElementItems.METAL_GEM, ElementItems.LIFE_GEM, ElementItems.ORDER_GEM,
                ElementItems.FIRE_GEM, ElementItems.EARTH_GEM)
            .add(Items.POTION)
            .save(out);
        // What a reactor uses up must not become unbreakable.
        items(ModTags.Items.NANO_BLACKLIST)
            .add(EquipmentItems.NANO_MACHINE, ReactorItems.U235_FUEL, ReactorItems.U235_FUEL_METAL, ReactorItems.U235_FUEL_LIFE,
                ReactorItems.U235_FUEL_ORDER, ReactorItems.U235_FUEL_FIRE, ReactorItems.U235_FUEL_EARTH, ReactorItems.BASIC_COOLING,
                ReactorItems.COOLING_TIER_1, ReactorItems.COOLING_TIER_2, ReactorItems.COOLING_TIER_3)
            .save(out);
        items(ELEMENT_CRYSTALS)
            .add(ElementItems.WIND_CRYSTAL, ElementItems.FIRE_CRYSTAL, ElementItems.SILVER_CRYSTAL, ElementItems.PARASITISM_CRYSTAL,
                ElementItems.DEPRAVITY_CRYSTAL, ElementItems.APOTHEOSIS_CRYSTAL, ElementItems.ETERNAL_LIGHT_CRYSTAL,
                ElementItems.FOREVER_DARK_CRYSTAL, ElementItems.VOID_CRYSTAL)
            .save(out);
        items(ModTags.Items.ELEMENT_DUST).addTags(LEVEL_1_DUST, LEVEL_2_DUST, LEVEL_3_DUST).save(out);
        items(LEVEL_1_DUST).add(ElementItems.METAL_DUST, ElementItems.ORDER_DUST, ElementItems.EARTH_DUST).save(out);
        items(LEVEL_2_DUST).add(ElementItems.LIFE_DUST, ElementItems.FIRE_DUST).save(out);
        items(LEVEL_3_DUST)
            .add(ElementItems.REPRODUCE_DUST, ElementItems.INHERIT_DUST, ElementItems.METAMORPHOSE_DUST, ElementItems.CRYSTALLIZE_DUST,
                ElementItems.SEEP_DUST, ElementItems.EXTINGUISH_DUST, ElementItems.ABSORB_DUST, ElementItems.SMELT_DUST,
                ElementItems.BLOCKING_DUST, ElementItems.LACERATE_DUST)
            .save(out);
        // The materials that a reactor could fill with neutrons before there were bombardment chambers, and those that neutrons make heavier.
        items(ModTags.Items.NEUTRON_CONTAINER)
            .add(Items.COAL_BLOCK, Items.STONE, Items.IRON_INGOT, Items.NETHERITE_INGOT)
            .add(MaterialItems.URANIUM_INGOT, EquipmentItems.ROCK_SOLID)
            .add(ElementItems.APOTHEOSIS_CRYSTAL, ElementItems.DEPRAVITY_CRYSTAL, ElementItems.ETERNAL_LIGHT_CRYSTAL,
                ElementItems.FOREVER_DARK_CRYSTAL)
            .addTags(commonTag("ingots/aluminum"), commonTag("ingots/titanium"), commonTag("ingots/nickel"), commonTag("ingots/copper"),
                commonTag("ingots/silver"), commonTag("ingots/tin"), commonTag("ingots/tungsten"), commonTag("ingots/osmium"),
                commonTag("ingots/gold"), commonTag("ingots/lead"))
            .save(out);
    }

    /** Tags that all mods share. */
    private static void commonItemTags(PlatformDatagen.Output out) {
        items(ModTags.Items.ASH)
            .add(MaterialItems.ASH)
            .addOptional("embers:ash", "forestry:ash")
            .save(out);
        items(commonTag("gears/iron")).add(MaterialItems.IRON_GEAR).save(out);
        items(commonTag("gears/redstone")).add(MaterialItems.REDSTONE_GEAR).save(out);
        items(commonTag("gears/steel")).add(MaterialItems.ASH_STEEL_GEAR).save(out);
        items(commonTag("gears")).addTags(commonTag("gears/iron"), commonTag("gears/redstone"), commonTag("gears/steel")).save(out);
        items(commonTag("ingots/aluminum")).add(MaterialItems.ALUMINUM_INGOT).save(out);
        items(commonTag("ingots/ash_steel")).add(MaterialItems.ASH_STEEL_INGOT).save(out);
        items(commonTag("ingots/copper")).add(MaterialItems.COPPER_INGOT).save(out);
        items(commonTag("ingots/lead")).add(MaterialItems.LEAD_INGOT).save(out);
        items(commonTag("ingots/nickel")).add(MaterialItems.NICKEL_INGOT).save(out);
        items(commonTag("ingots/osmium")).add(MaterialItems.OSMIUM_INGOT).save(out);
        items(commonTag("ingots/silver")).add(MaterialItems.SILVER_INGOT).save(out);
        items(commonTag("ingots/tin")).add(MaterialItems.TIN_INGOT).save(out);
        items(commonTag("ingots/titanium")).add(MaterialItems.TITANIUM_INGOT).save(out);
        items(commonTag("ingots/tungsten")).add(MaterialItems.TUNGSTEN_INGOT).save(out);
        items(commonTag("ingots/uranium")).add(MaterialItems.URANIUM_INGOT).save(out);
        items(commonTag("ingots"))
            .addTags(commonTag("ingots/copper"), commonTag("ingots/lead"), commonTag("ingots/nickel"), commonTag("ingots/silver"),
                commonTag("ingots/aluminum"), commonTag("ingots/osmium"), commonTag("ingots/uranium"), commonTag("ingots/tungsten"),
                commonTag("ingots/titanium"))
            .save(out);
        items(commonTag("rods/wooden")).add(MaterialItems.BLOODY_FLINT_STICK).save(out);
    }

    /** Vanilla's kinds of tools and armor. From 1.21 on they decide which enchantments an item takes. */
    private static void equipmentTags(PlatformDatagen.Output out) {
        items(ItemTags.SWORDS)
            .add(EquipmentItems.ASH_STEEL_SWORD, EquipmentItems.TITANIUM_ALLOY_SWORD, EquipmentItems.TITANIUM_ALLOY_GREAT_SWORD,
                EquipmentItems.GALE_OTAIJUTSU, EquipmentItems.SUNBURN_MEGA_SWORD, EquipmentItems.WHITE_LIGHTNING,
                EquipmentItems.LORD_OF_BLOOD, EquipmentItems.ROTTEN_BLADE)
            .save(out);
        items(ItemTags.PICKAXES)
            .add(EquipmentItems.FLINT_PICKAXE, EquipmentItems.ASH_STEEL_PICKAXE, EquipmentItems.TITANIUM_ALLOY_PICKAXE)
            .save(out);
        items(ItemTags.AXES).add(EquipmentItems.ASH_STEEL_AXE).save(out);
        items(ItemTags.SHOVELS).add(EquipmentItems.ASH_STEEL_SHOVEL).save(out);
        items(ItemTags.HOES).add(EquipmentItems.ASH_STEEL_HOE).save(out);
        items(vanillaTag("head_armor")).add(EquipmentItems.ASH_STEEL_HELMET).save(out);
        items(vanillaTag("chest_armor")).add(EquipmentItems.ASH_STEEL_CHESTPLATE).save(out);
        items(vanillaTag("leg_armor")).add(EquipmentItems.ASH_STEEL_LEGGING).save(out);
        items(vanillaTag("foot_armor")).add(EquipmentItems.ASH_STEEL_BOOTS).save(out);
    }
}
