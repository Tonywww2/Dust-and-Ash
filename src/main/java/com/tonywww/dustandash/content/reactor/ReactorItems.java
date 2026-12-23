package com.tonywww.dustandash.content.reactor;

import com.tonywww.dustandash.content.reactor.item.FissionReactorCoolingUnit;
import com.tonywww.dustandash.content.reactor.item.FissionReactorFuelUnit;
import com.tonywww.dustandash.platform.PlatformRegistry;
import net.minecraft.world.item.Item;

import java.util.function.Supplier;

/** Fuel and cooling units of the fission reactor. */
public final class ReactorItems {
    public static final Supplier<Item> REFINED_URANIUM = PlatformRegistry.item("refined_uranium", 16);
    public static final Supplier<Item> EMPTY_FUEL_CONTAINER = PlatformRegistry.item("empty_fuel_container", 16);

    public static final Supplier<Item> U235_FUEL = fuel("u235_fuel", 6400, 112, 6, 640);
    /** More neutrons for less durability. */
    public static final Supplier<Item> U235_FUEL_METAL = fuel("u235_fuel_metal", 4800, 112, 9, 640);
    /** More durability. */
    public static final Supplier<Item> U235_FUEL_LIFE = fuel("u235_fuel_life", 9600, 112, 6, 640);
    /** Less heat. */
    public static final Supplier<Item> U235_FUEL_ORDER = fuel("u235_fuel_order", 6400, 84, 6, 640);
    /** More heat, which it also needs, and more neutrons. */
    public static final Supplier<Item> U235_FUEL_FIRE = fuel("u235_fuel_fire", 6400, 168, 7.5, 960);
    /** A bit more of everything. */
    public static final Supplier<Item> U235_FUEL_EARTH = fuel("u235_fuel_earth", 8000, 112, 7, 704);

    public static final Supplier<Item> BASIC_COOLING = cooling("basic_cooling", 6400, 40);
    public static final Supplier<Item> COOLING_TIER_1 = cooling("cooling_tier_1", 12800, 60);
    public static final Supplier<Item> COOLING_TIER_2 = cooling("cooling_tier_2", 19200, 80);
    public static final Supplier<Item> COOLING_TIER_3 = cooling("cooling_tier_3", 25600, 100);

    private ReactorItems() {
    }

    private static Supplier<Item> fuel(String name, int durability, double heatRate, double neutronRate, double idealHeat) {
        return PlatformRegistry.item(name, properties -> new FissionReactorFuelUnit(properties, heatRate, neutronRate, idealHeat),
            properties -> properties.stacksTo(1).durability(durability));
    }

    private static Supplier<Item> cooling(String name, int durability, double coolingRate) {
        return PlatformRegistry.item(name, properties -> new FissionReactorCoolingUnit(properties, coolingRate),
            properties -> properties.stacksTo(1).durability(durability));
    }

    static void bootstrap() {
    }
}
