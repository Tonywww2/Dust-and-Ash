package com.tonywww.dustandash.content.reactor;

import com.tonywww.dustandash.content.reactor.item.FissionReactorCoolingUnit;
import com.tonywww.dustandash.content.reactor.item.FissionReactorFuelUnit;
import com.tonywww.dustandash.content.reactor.ray.GunPlugin;
import com.tonywww.dustandash.content.reactor.ray.NeutronRayGun;
import com.tonywww.dustandash.content.reactor.rules.FuelTraits;
import com.tonywww.dustandash.content.reactor.simulator.ReactorSimulator;
import com.tonywww.dustandash.platform.PlatformRegistry;
import net.minecraft.world.item.Item;

import java.util.List;
import java.util.function.Supplier;

/** Fuel and cooling units of the fission reactor, the simulator for planning one, and the gun with its plugins. */
public final class ReactorItems {
    public static final Supplier<Item> REFINED_URANIUM = PlatformRegistry.item("refined_uranium", 16);
    public static final Supplier<Item> EMPTY_FUEL_CONTAINER = PlatformRegistry.item("empty_fuel_container", 16);

    public static final Supplier<Item> U235_FUEL = fuel("u235_fuel", 6400, FuelTraits.PLAIN);
    /** More neutrons for less durability. */
    public static final Supplier<Item> U235_FUEL_METAL = fuel("u235_fuel_metal", 4800, new FuelTraits(1, 1.5, 1));
    /** More durability. */
    public static final Supplier<Item> U235_FUEL_LIFE = fuel("u235_fuel_life", 9600, FuelTraits.PLAIN);
    /** Less heat. */
    public static final Supplier<Item> U235_FUEL_ORDER = fuel("u235_fuel_order", 6400, new FuelTraits(0.75, 1, 1));
    /** More heat, which it also needs, and more neutrons. */
    public static final Supplier<Item> U235_FUEL_FIRE = fuel("u235_fuel_fire", 6400, new FuelTraits(1.5, 1.25, 1.5));
    /** A bit more of everything. */
    public static final Supplier<Item> U235_FUEL_EARTH = fuel("u235_fuel_earth", 8000, new FuelTraits(1, 7 / 6D, 1.1));

    public static final Supplier<Item> BASIC_COOLING = cooling("basic_cooling", 6400, 1);
    public static final Supplier<Item> COOLING_TIER_1 = cooling("cooling_tier_1", 12800, 1.5);
    public static final Supplier<Item> COOLING_TIER_2 = cooling("cooling_tier_2", 19200, 2);
    public static final Supplier<Item> COOLING_TIER_3 = cooling("cooling_tier_3", 25600, 2.5);

    public static final Supplier<Item> REACTOR_SIMULATOR = PlatformRegistry.item("reactor_simulator", ReactorSimulator::new, properties -> properties.stacksTo(1));

    public static final Supplier<Item> NEUTRON_RAY_GUN = PlatformRegistry.item("neutron_ray_gun", NeutronRayGun::new, properties -> properties.stacksTo(1).fireResistant());
    public static final Supplier<Item> LIGHT_CELL = plugin("light_neutron_cell", GunPlugin.Kind.LIGHT_CELL);
    public static final Supplier<Item> VOID_CELL = plugin("void_neutron_cell", GunPlugin.Kind.VOID_CELL);
    public static final Supplier<Item> ACTIVATION_AMPLIFIER = plugin("activation_amplifier", GunPlugin.Kind.AMPLIFIER);
    public static final Supplier<Item> ACTIVATION_FILTER = plugin("activation_filter", GunPlugin.Kind.FILTER);
    public static final Supplier<Item> STEERING_CRYSTAL = plugin("steering_crystal", GunPlugin.Kind.STEERING_CRYSTAL);
    public static final Supplier<Item> BEAM_COLLIMATOR = plugin("beam_collimator", GunPlugin.Kind.COLLIMATOR);

    /** What the simulator offers, in this order. */
    public static final List<Supplier<Item>> FUELS = List.of(U235_FUEL, U235_FUEL_METAL, U235_FUEL_LIFE, U235_FUEL_ORDER, U235_FUEL_FIRE, U235_FUEL_EARTH);
    public static final List<Supplier<Item>> COOLANTS = List.of(BASIC_COOLING, COOLING_TIER_1, COOLING_TIER_2, COOLING_TIER_3);

    private ReactorItems() {
    }

    private static Supplier<Item> fuel(String name, int durability, FuelTraits traits) {
        return PlatformRegistry.item(name, properties -> new FissionReactorFuelUnit(properties, traits),
            properties -> properties.stacksTo(1).durability(durability));
    }

    private static Supplier<Item> cooling(String name, int durability, double strength) {
        return PlatformRegistry.item(name, properties -> new FissionReactorCoolingUnit(properties, strength),
            properties -> properties.stacksTo(1).durability(durability));
    }

    private static Supplier<Item> plugin(String name, GunPlugin.Kind kind) {
        return PlatformRegistry.item(name, properties -> new GunPlugin(properties, kind), properties -> properties.stacksTo(1));
    }

    /** The plugin of a kind. */
    public static Item plugin(GunPlugin.Kind kind) {
        return switch (kind) {
            case LIGHT_CELL -> LIGHT_CELL.get();
            case VOID_CELL -> VOID_CELL.get();
            case AMPLIFIER -> ACTIVATION_AMPLIFIER.get();
            case FILTER -> ACTIVATION_FILTER.get();
            case STEERING_CRYSTAL -> STEERING_CRYSTAL.get();
            case COLLIMATOR -> BEAM_COLLIMATOR.get();
        };
    }

    static void bootstrap() {
    }
}
