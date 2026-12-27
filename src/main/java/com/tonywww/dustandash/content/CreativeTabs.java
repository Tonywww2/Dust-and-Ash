package com.tonywww.dustandash.content;

import com.tonywww.dustandash.content.boss.Chapter;
import com.tonywww.dustandash.content.equipment.EquipmentItems;
import com.tonywww.dustandash.content.illumiarm.IllumiarmBlocks;
import com.tonywww.dustandash.content.illumiarm.IllumiarmItems;
import com.tonywww.dustandash.content.machine.MachineBlocks;
import com.tonywww.dustandash.content.machine.MachineItems;
import com.tonywww.dustandash.content.material.ElementItems;
import com.tonywww.dustandash.content.material.MaterialBlocks;
import com.tonywww.dustandash.content.material.MaterialItems;
import com.tonywww.dustandash.content.reactor.ReactorBlocks;
import com.tonywww.dustandash.content.reactor.ReactorItems;
import com.tonywww.dustandash.content.world.WorldBlocks;
import com.tonywww.dustandash.content.world.WorldItems;
import com.tonywww.dustandash.platform.PlatformRegistry;
import net.minecraft.world.level.ItemLike;

import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;

/** The mod's creative tabs and what they show, in display order. */
final class CreativeTabs {
    private static final List<Supplier<? extends ItemLike>> DUST = List.of(
        ElementItems.METAL_DUST, ElementItems.LIFE_DUST, ElementItems.ORDER_DUST, ElementItems.FIRE_DUST, ElementItems.EARTH_DUST,
        ElementItems.REPRODUCE_DUST, ElementItems.INHERIT_DUST, ElementItems.METAMORPHOSE_DUST, ElementItems.CRYSTALLIZE_DUST,
        ElementItems.SEEP_DUST, ElementItems.EXTINGUISH_DUST, ElementItems.ABSORB_DUST, ElementItems.SMELT_DUST,
        ElementItems.BLOCKING_DUST, ElementItems.LACERATE_DUST, MaterialItems.DUST_WITH_ENERGY, MaterialItems.BOWL_WITH_DUST,
        MaterialItems.ENERGIZED_COBBLESTONE_BUCKET, WorldItems.HAND_VACUUM, WorldItems.IRON_VACUUM, EquipmentItems.SHARPEN_FLINT,
        EquipmentItems.FLINT_PICKAXE, EquipmentItems.ASH_STEEL_BOOTS, EquipmentItems.ASH_STEEL_CHESTPLATE,
        EquipmentItems.ASH_STEEL_LEGGING, EquipmentItems.ASH_STEEL_HELMET, EquipmentItems.ASH_STEEL_SWORD, EquipmentItems.ASH_STEEL_SHOVEL,
        EquipmentItems.ASH_STEEL_PICKAXE, EquipmentItems.ASH_STEEL_AXE, EquipmentItems.ASH_STEEL_HOE, EquipmentItems.TITANIUM_ALLOY_SWORD,
        EquipmentItems.TITANIUM_ALLOY_GREAT_SWORD, EquipmentItems.TITANIUM_ALLOY_PICKAXE, MaterialItems.BLOODY_FLINT,
        MaterialItems.BLOODY_FLINT_STICK, ElementItems.METAL_GEM, ElementItems.LIFE_GEM, ElementItems.ORDER_GEM, ElementItems.FIRE_GEM,
        ElementItems.EARTH_GEM, ElementItems.WIND_CRYSTAL, ElementItems.FIRE_CRYSTAL, ElementItems.SILVER_CRYSTAL,
        ElementItems.PARASITISM_CRYSTAL, ElementItems.DEPRAVITY_CRYSTAL, ElementItems.APOTHEOSIS_CRYSTAL,
        ElementItems.ETERNAL_LIGHT_CRYSTAL, ElementItems.FOREVER_DARK_CRYSTAL, ElementItems.VOID_CRYSTAL, EquipmentItems.GALE_OTAIJUTSU,
        EquipmentItems.SUNBURN_MEGA_SWORD, EquipmentItems.WHITE_LIGHTNING, EquipmentItems.LORD_OF_BLOOD, EquipmentItems.ROTTEN_BLADE,
        EquipmentItems.JUDGEMENT, EquipmentItems.LIGHT_FORGED_HALO, EquipmentItems.DARK_FORGED_HALO, EquipmentItems.VOID_RING);

    private static final List<Supplier<? extends ItemLike>> ASH = List.of(
        MaterialItems.ASH, MaterialItems.WOOD_ASH, WorldItems.RAIN_CRYSTAL, WorldItems.SUN_CRYSTAL, WorldItems.ECHO_ACTIVATOR,
        MaterialItems.ASH_STEEL_INGOT, MaterialItems.TITANIUM_INGOT, MaterialItems.COPPER_INGOT, MaterialItems.TIN_INGOT,
        MaterialItems.SILVER_INGOT, MaterialItems.LEAD_INGOT, MaterialItems.NICKEL_INGOT, MaterialItems.ALUMINUM_INGOT,
        MaterialItems.OSMIUM_INGOT, MaterialItems.URANIUM_INGOT, MaterialItems.TUNGSTEN_INGOT, MaterialItems.TITANIUM_TUNGSTEN_ALLOY,
        MaterialItems.TITANIUM_ALUMINUM_ALLOY, MaterialItems.PURE_ENERGY, MaterialItems.BASIC_MACHINE_FRAME, MaterialItems.SOUL_OF_LIGHT,
        MaterialItems.PURE_DARKNESS, MaterialItems.ELECTRON, MaterialItems.CRUSHED_SEEDS, MaterialItems.RAW_ASH_STEEL,
        MaterialItems.RAW_TITANIUM_SAND, MaterialItems.TITANIUM_SAND, MaterialItems.TITANIUM_SCRAP, MaterialItems.TITANIUM_CHUNK,
        MaterialItems.WOODEN_TOOL_HANDLE, MaterialItems.CARBON_DUST, MaterialItems.RAW_CARBON_FIBER, MaterialItems.CARBON_FIBER,
        MaterialItems.CARBON_FIBER_PLATE, MaterialItems.MAGNET, MaterialItems.MANTLE_MIXTURE, MaterialItems.ASH_STEEL_HEAVY_PLATE,
        MaterialItems.TITANIUM_HEAVY_PLATE, MachineItems.PLACEHOLDER, MachineItems.POSITION_SELECTOR, MaterialItems.GLASS_CONTAINER,
        MaterialItems.WATER_MISCIBLE_SOLVENTS, MaterialItems.GRIND_SOLVENTS, MaterialItems.BASE_OIL, MaterialItems.CHLORINE,
        MaterialItems.HYDROGEN, MaterialItems.OXYGEN, MaterialItems.REDUCTANT, MaterialItems.TUNGSTEN_DUST, MaterialItems.SODIUM_DUST,
        MaterialItems.GRAPHITE_ELECTRODE, MaterialItems.DARK_ENERGY_COLLAPSER, MaterialItems.IRON_GEAR, MaterialItems.REDSTONE_GEAR,
        MaterialItems.ASH_STEEL_GEAR, MaterialItems.IRON_STRUCTURAL_COMPONENTS, MaterialItems.ASH_STEEL_STRUCTURAL_COMPONENTS,
        MaterialItems.ASH_STEEL_CYLINDER, MaterialItems.ASH_STEEL_LEVER, MaterialItems.REACTION_CHAMBER, MaterialItems.POWER_CONVERTER,
        MaterialItems.REDSTONE_VACUUM_TUBE, MaterialItems.IRON_SCRAP, MaterialItems.REDSTONE_SCRAP, MaterialItems.ASH_STEEL_SCRAP,
        MaterialItems.CARBON_FIBER_SCRAP, MaterialItems.TITANIUM_PLATE_SCRAP, EquipmentItems.ROCK_SOLID, EquipmentItems.INDESTRUCTIBLE,
        EquipmentItems.NANO_MACHINE, ReactorItems.REFINED_URANIUM, ReactorItems.EMPTY_FUEL_CONTAINER, ReactorItems.U235_FUEL,
        ReactorItems.U235_FUEL_METAL, ReactorItems.U235_FUEL_LIFE, ReactorItems.U235_FUEL_ORDER, ReactorItems.U235_FUEL_FIRE,
        ReactorItems.U235_FUEL_EARTH, ReactorItems.BASIC_COOLING, ReactorItems.COOLING_TIER_1, ReactorItems.COOLING_TIER_2,
        ReactorItems.COOLING_TIER_3, ReactorItems.REACTOR_SIMULATOR, Chapter.BOOK, ReactorItems.NEUTRON_RAY_GUN,
        ReactorItems.LIGHT_CELL, ReactorItems.VOID_CELL, ReactorItems.ACTIVATION_AMPLIFIER, ReactorItems.ACTIVATION_FILTER,
        ReactorItems.STEERING_CRYSTAL, ReactorItems.BEAM_COLLIMATOR);

    private static final List<Supplier<? extends ItemLike>> BLOCKS = List.of(
        WorldBlocks.DUST_SOURCE, WorldBlocks.DUST, MachineBlocks.INTEGRATED_BLOCK, MaterialBlocks.ENERGIZED_COBBLESTONE,
        MachineBlocks.ASH_COLLECTOR, MachineBlocks.MILLING_MACHINE, MachineBlocks.CENTRIFUGE, MachineBlocks.CENTRIFUGE_ACCELERATOR_1,
        MachineBlocks.CENTRIFUGE_ACCELERATOR_2, MachineBlocks.CENTRIFUGE_ACCELERATOR_3, MachineBlocks.CENTRIFUGE_ACCELERATOR_4,
        MachineBlocks.AUTOMATIC_MILLING_RECYCLER, MachineBlocks.IONIZER, MachineBlocks.ITEM_SENDER, MaterialBlocks.LOG_PILE,
        MaterialBlocks.SMOOTH_COBBLESTONE, MaterialBlocks.BLOCK_OF_ASH_STEEL, MaterialBlocks.TITANIUM_SAND_BLOCK,
        MachineBlocks.INTEGRATED_FRAME_1, MachineBlocks.INTEGRATED_FRAME_2, MachineBlocks.INTEGRATED_FRAME_3,
        MaterialBlocks.COOLED_MAGMA_BLOCK, MaterialBlocks.NETHERITE_MUD, MaterialBlocks.COBBLESTONE_WITH_MOSS,
        MaterialBlocks.STRENGTHENED_CEMENT, MaterialBlocks.BRACKET, ReactorBlocks.FISSION_REACTOR_CONTROLLER,
        ReactorBlocks.FISSION_REACTOR_CASING, ReactorBlocks.FISSION_REACTOR_COOLING_CELL, ReactorBlocks.FISSION_REACTOR_FUEL_CELL,
        ReactorBlocks.FISSION_REACTOR_INTERFACE, ReactorBlocks.NEUTRON_PORT, ReactorBlocks.NEUTRON_GUIDE, ReactorBlocks.CRYSTAL_BEND,
        ReactorBlocks.NEUTRON_CONTAINER, ReactorBlocks.LIGHT_NEUTRON_CONTAINER, ReactorBlocks.VOID_NEUTRON_CONTAINER,
        ReactorBlocks.BOMBARDMENT_CHAMBER, ReactorBlocks.DEATH_RAY);

    private static final List<Supplier<? extends ItemLike>> ILLUMIARM = Stream.of(IllumiarmItems.BODIES, IllumiarmItems.PARTS, List.of(IllumiarmBlocks.LAMP_FLOWER))
        .<Supplier<? extends ItemLike>>flatMap(List::stream).toList();

    private CreativeTabs() {
    }

    static void bootstrap() {
        PlatformRegistry.creativeTab("dust_tab", "creativetab.dust_tab", WorldItems.HAND_VACUUM, DUST);
        PlatformRegistry.creativeTab("ash_tab", "creativetab.ash_tab", MaterialItems.ASH, ASH);
        PlatformRegistry.creativeTab("blocks_tab", "creativetab.blocks_tab", MachineBlocks.INTEGRATED_BLOCK, BLOCKS);
        PlatformRegistry.creativeTab("illumiarm_tab", "creativetab.illumiarm_tab", IllumiarmItems.ASH_STEEL_ILLUMIARM, ILLUMIARM);
    }
}
