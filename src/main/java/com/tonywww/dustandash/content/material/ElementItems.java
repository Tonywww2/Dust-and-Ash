package com.tonywww.dustandash.content.material;

import com.tonywww.dustandash.platform.PlatformRegistry;
import net.minecraft.world.item.Item;

import java.util.function.Supplier;

/** The five elements and their products as dust, gem and crystal. */
public final class ElementItems {
    public static final Supplier<Item> METAL_DUST = PlatformRegistry.item("metal_dust", 48);
    public static final Supplier<Item> LIFE_DUST = PlatformRegistry.item("life_dust", 48);
    public static final Supplier<Item> ORDER_DUST = PlatformRegistry.item("order_dust", 48);
    public static final Supplier<Item> FIRE_DUST = PlatformRegistry.item("fire_dust", 48);
    public static final Supplier<Item> EARTH_DUST = PlatformRegistry.item("earth_dust", 48);
    public static final Supplier<Item> REPRODUCE_DUST = PlatformRegistry.item("reproduce_dust", 24);
    public static final Supplier<Item> INHERIT_DUST = PlatformRegistry.item("inherit_dust", 24);
    public static final Supplier<Item> METAMORPHOSE_DUST = PlatformRegistry.item("metamorphose_dust", 24);
    public static final Supplier<Item> CRYSTALLIZE_DUST = PlatformRegistry.item("crystallize_dust", 24);
    public static final Supplier<Item> SEEP_DUST = PlatformRegistry.item("seep_dust", 24);
    public static final Supplier<Item> EXTINGUISH_DUST = PlatformRegistry.item("extinguish_dust", 24);
    public static final Supplier<Item> ABSORB_DUST = PlatformRegistry.item("absorb_dust", 24);
    public static final Supplier<Item> SMELT_DUST = PlatformRegistry.item("smelt_dust", 24);
    public static final Supplier<Item> BLOCKING_DUST = PlatformRegistry.item("blocking_dust", 24);
    public static final Supplier<Item> LACERATE_DUST = PlatformRegistry.item("lacerate_dust", 24);
    public static final Supplier<Item> METAL_GEM = PlatformRegistry.item("metal_gem", 16);
    public static final Supplier<Item> LIFE_GEM = PlatformRegistry.item("life_gem", 16);
    public static final Supplier<Item> ORDER_GEM = PlatformRegistry.item("order_gem", 16);
    public static final Supplier<Item> FIRE_GEM = PlatformRegistry.item("fire_gem", 16);
    public static final Supplier<Item> EARTH_GEM = PlatformRegistry.item("earth_gem", 16);
    public static final Supplier<Item> WIND_CRYSTAL = PlatformRegistry.item("wind_crystal", 4);
    public static final Supplier<Item> FIRE_CRYSTAL = PlatformRegistry.item("fire_crystal", 4);
    public static final Supplier<Item> SILVER_CRYSTAL = PlatformRegistry.item("silver_crystal", 4);
    public static final Supplier<Item> PARASITISM_CRYSTAL = PlatformRegistry.item("parasitism_crystal", 4);
    public static final Supplier<Item> DEPRAVITY_CRYSTAL = PlatformRegistry.item("depravity_crystal", 4);
    public static final Supplier<Item> APOTHEOSIS_CRYSTAL = PlatformRegistry.item("apotheosis_crystal", 4);
    public static final Supplier<Item> ETERNAL_LIGHT_CRYSTAL = PlatformRegistry.item("eternal_light_crystal", 4);
    public static final Supplier<Item> FOREVER_DARK_CRYSTAL = PlatformRegistry.item("forever_dark_crystal", 4);
    public static final Supplier<Item> VOID_CRYSTAL = PlatformRegistry.item("void_crystal", 4);

    private ElementItems() {
    }

    static void bootstrap() {
    }
}
