package com.tonywww.dustandash.content.illumiarm;

import com.tonywww.dustandash.platform.PlatformRegistry;
import net.minecraft.world.item.Item;

import java.util.List;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/** The bodies of Illumiarms and what is put on them. What each of them does is in the data pack. */
public final class IllumiarmItems {
    private static final String BALANCED = "illumiarm";
    private static final String MELEE = "illumiarm_melee";

    public static final Supplier<Item> ASH_STEEL_ILLUMIARM = body("ash_steel_illumiarm", BALANCED, UnaryOperator.identity());
    public static final Supplier<Item> ASH_STEEL_MELEE_ILLUMIARM = body("ash_steel_melee_illumiarm", MELEE, UnaryOperator.identity());
    public static final Supplier<Item> TITANIUM_ILLUMIARM = body("titanium_illumiarm", BALANCED, Item.Properties::fireResistant);
    public static final Supplier<Item> TITANIUM_MELEE_ILLUMIARM = body("titanium_melee_illumiarm", MELEE, Item.Properties::fireResistant);

    public static final Supplier<Item> PIERCE_HEAD = part("pierce_head");
    public static final Supplier<Item> BLADE_HEAD = part("blade_head");

    public static final Supplier<Item> STRAIGHT_MIRROR = part("straight_mirror");
    public static final Supplier<Item> PRISM_MIRROR = part("prism_mirror");
    public static final Supplier<Item> FOCUS_MIRROR = part("focus_mirror");

    public static final Supplier<Item> METAL_CORE = part("metal_core");
    public static final Supplier<Item> LIFE_CORE = part("life_core");
    public static final Supplier<Item> ORDER_CORE = part("order_core");
    public static final Supplier<Item> FIRE_CORE = part("fire_core");
    public static final Supplier<Item> EARTH_CORE = part("earth_core");

    public static final Supplier<Item> REPRODUCE_CORE = part("reproduce_core");
    public static final Supplier<Item> INHERIT_CORE = part("inherit_core");
    public static final Supplier<Item> METAMORPHOSE_CORE = part("metamorphose_core");
    public static final Supplier<Item> CRYSTALLIZE_CORE = part("crystallize_core");
    public static final Supplier<Item> SEEP_CORE = part("seep_core");
    public static final Supplier<Item> EXTINGUISH_CORE = part("extinguish_core");
    public static final Supplier<Item> ABSORB_CORE = part("absorb_core");
    public static final Supplier<Item> SMELT_CORE = part("smelt_core");
    public static final Supplier<Item> BLOCKING_CORE = part("blocking_core");
    public static final Supplier<Item> LACERATE_CORE = part("lacerate_core");

    public static final Supplier<Item> RING_PETAL = part("ring_petal");
    public static final Supplier<Item> DIVINATION_PETAL = part("divination_petal");
    public static final Supplier<Item> MOMENTUM_PETAL = part("momentum_petal");
    public static final Supplier<Item> GLEAM_PETAL = part("gleam_petal");
    public static final Supplier<Item> OVEREXPOSURE_PETAL = part("overexposure_petal");
    public static final Supplier<Item> SOLITUDE_PETAL = part("solitude_petal");

    public static final List<Supplier<Item>> BODIES = List.of(ASH_STEEL_ILLUMIARM, ASH_STEEL_MELEE_ILLUMIARM, TITANIUM_ILLUMIARM, TITANIUM_MELEE_ILLUMIARM);
    /** Everything that is put on them, in the order of the recipes. */
    public static final List<Supplier<Item>> PARTS = List.of(PIERCE_HEAD, BLADE_HEAD, STRAIGHT_MIRROR, PRISM_MIRROR, FOCUS_MIRROR,
        METAL_CORE, LIFE_CORE, ORDER_CORE, FIRE_CORE, EARTH_CORE, REPRODUCE_CORE, INHERIT_CORE, METAMORPHOSE_CORE, CRYSTALLIZE_CORE, SEEP_CORE,
        EXTINGUISH_CORE, ABSORB_CORE, SMELT_CORE, BLOCKING_CORE, LACERATE_CORE,
        RING_PETAL, DIVINATION_PETAL, MOMENTUM_PETAL, GLEAM_PETAL, OVEREXPOSURE_PETAL, SOLITUDE_PETAL);

    private IllumiarmItems() {
    }

    private static Supplier<Item> body(String name, String model, UnaryOperator<Item.Properties> more) {
        return PlatformRegistry.item(name, properties -> new IllumiarmItem(properties, model, name), properties -> more.apply(properties.stacksTo(1)));
    }

    private static Supplier<Item> part(String name) {
        return PlatformRegistry.item(name, 16);
    }

    static void bootstrap() {
    }
}
