package com.tonywww.dustandash.content;

import com.tonywww.dustandash.platform.PlatformRegistry;
import net.minecraft.core.registries.Registries;

import java.util.List;
import java.util.stream.Stream;

/**
 * The order in which blocks and items are registered. It decides their numeric ids and their place in listings, so it stays
 * as it is when code moves between modules; new entries go to the end of their list. The other registries follow the order
 * in which {@link Content} starts the modules.
 */
final class RegistrationOrder {
    private static final List<String> BLOCKS = List.of(
        "dust_source", "dust", "integrated_block", "energized_cobblestone", "ash_collector", "milling_machine", "centrifuge",
        "centrifuge_accelerator_1", "centrifuge_accelerator_2", "centrifuge_accelerator_3", "centrifuge_accelerator_4",
        "automatic_milling_recycler", "ionizer", "item_sender", "log_pile", "smooth_cobblestone", "block_of_ash_steel",
        "titanium_sand_block", "integrated_frame_1", "integrated_frame_2", "integrated_frame_3", "cooled_magma_block", "netherite_mud",
        "cobblestone_with_moss", "strengthened_cement", "bracket", "fission_reactor_controller", "fission_reactor_casing",
        "fission_reactor_cooling_cell", "fission_reactor_fuel_cell", "fission_reactor_interface", "neutron_port", "neutron_guide",
        "crystal_bend", "neutron_container", "light_neutron_container", "void_neutron_container", "bombardment_chamber",
        "lamp_flower", "death_ray");

    /** The items without the block items, which follow in the order of the blocks. */
    private static final List<String> ITEMS = List.of(
        "hand_vacuum", "iron_vacuum", "sharpen_flint", "flint_pickaxe", "ash_steel_boots", "ash_steel_chestplate", "ash_steel_leggings",
        "ash_steel_helmet", "ash_steel_sword", "ash_steel_shovel", "ash_steel_pickaxe", "ash_steel_axe", "ash_steel_hoe",
        "titanium_alloy_sword", "titanium_alloy_great_sword", "titanium_alloy_pickaxe", "gale_otaijutsu", "sunburn_mega_sword",
        "white_lightning", "lord_of_blood", "rotten_blade", "judgement", "light_forged_halo", "dark_forged_halo", "void_ring",
        "metal_dust", "life_dust", "order_dust", "fire_dust", "earth_dust", "reproduce_dust", "inherit_dust", "metamorphose_dust",
        "crystallize_dust", "seep_dust", "extinguish_dust", "absorb_dust", "smelt_dust", "blocking_dust", "lacerate_dust", "metal_gem",
        "life_gem", "order_gem", "fire_gem", "earth_gem", "wind_crystal", "fire_crystal", "silver_crystal", "parasitism_crystal",
        "depravity_crystal", "apotheosis_crystal", "eternal_light_crystal", "forever_dark_crystal", "void_crystal", "rain_crystal",
        "sun_crystal", "echo_activator", "nano_machine", "dust_with_energy", "bowl_with_dust", "energized_cobblestone_bucket",
        "pure_energy", "basic_machine_frame", "soul_of_light", "pure_darkness", "placeholder", "position_selector", "rock_solid",
        "indestructible", "ash_steel_ingot", "titanium_ingot", "copper_ingot", "tin_ingot", "silver_ingot", "lead_ingot", "nickel_ingot",
        "aluminum_ingot", "osmium_ingot", "uranium_ingot", "tungsten_ingot", "titanium_tungsten_alloy", "titanium_aluminum_alloy",
        "bloody_flint", "electron", "crushed_seeds", "ash", "wood_ash", "raw_ash_steel", "bloody_flint_stick", "raw_titanium_sand",
        "titanium_sand", "titanium_scrap", "titanium_chunk", "wooden_tool_handle", "carbon_dust", "raw_carbon_fiber", "carbon_fiber",
        "carbon_fiber_plate", "tungsten_dust", "sodium_dust", "magnet", "mantle_mixture", "ash_steel_heavy_plate", "titanium_heavy_plate",
        "glass_container", "water_miscible_solvents", "grind_solvents", "base_oil", "chlorine", "hydrogen", "oxygen", "reductant",
        "graphite_electrode", "dark_energy_collapser", "iron_gear", "redstone_gear", "ash_steel_gear", "iron_structural_components",
        "ash_steel_structural_components", "ash_steel_cylinder", "ash_steel_lever", "reaction_chamber", "power_converter",
        "redstone_vacuum_tube", "iron_scrap", "redstone_scrap", "ash_steel_scrap", "carbon_fiber_scrap", "titanium_plate_scrap",
        "refined_uranium", "empty_fuel_container", "u235_fuel", "u235_fuel_metal", "u235_fuel_life", "u235_fuel_order", "u235_fuel_fire",
        "u235_fuel_earth", "basic_cooling", "cooling_tier_1", "cooling_tier_2", "cooling_tier_3", "unwritten_book", "outside_rift", "shape_imprint",
        "reactor_simulator",
        "ash_steel_illumiarm", "ash_steel_melee_illumiarm", "titanium_illumiarm", "titanium_melee_illumiarm", "pierce_head", "blade_head",
        "straight_mirror", "prism_mirror", "focus_mirror", "metal_core", "life_core", "order_core", "fire_core", "earth_core",
        "reproduce_core", "inherit_core", "metamorphose_core", "crystallize_core", "seep_core", "extinguish_core", "absorb_core",
        "smelt_core", "blocking_core", "lacerate_core", "ring_petal", "divination_petal", "momentum_petal", "gleam_petal",
        "overexposure_petal", "solitude_petal",
        "neutron_ray_gun", "light_neutron_cell", "void_neutron_cell", "activation_amplifier", "activation_filter", "steering_crystal",
        "beam_collimator");

    private RegistrationOrder() {
    }

    /** Fixes the order. Called before the first module starts. */
    static void apply() {
        PlatformRegistry.reserve(Registries.BLOCK, BLOCKS);
        PlatformRegistry.reserve(Registries.ITEM, Stream.concat(ITEMS.stream(), BLOCKS.stream()).toList());
    }
}
