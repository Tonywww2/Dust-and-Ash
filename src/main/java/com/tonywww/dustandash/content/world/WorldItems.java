package com.tonywww.dustandash.content.world;

import com.tonywww.dustandash.platform.PlatformRegistry;
import net.minecraft.world.item.Item;

import java.util.function.Supplier;

/** Tools that act on the world: vacuums, weather crystals and the echo activator. */
public final class WorldItems {
    public static final Supplier<Item> HAND_VACUUM = PlatformRegistry.item("hand_vacuum", HandVacuum::new, properties -> properties.stacksTo(1).durability(38));
    public static final Supplier<Item> IRON_VACUUM = PlatformRegistry.item("iron_vacuum", IronVacuum::new, properties -> properties.stacksTo(1).durability(540));
    public static final Supplier<Item> RAIN_CRYSTAL = PlatformRegistry.item("rain_crystal", RainCrystal::new, properties -> properties.stacksTo(1));
    public static final Supplier<Item> SUN_CRYSTAL = PlatformRegistry.item("sun_crystal", SunCrystal::new, properties -> properties.stacksTo(1));
    public static final Supplier<Item> ECHO_ACTIVATOR = PlatformRegistry.item("echo_activator", EchoActivator::new, properties -> properties.stacksTo(1).durability(2));

    private WorldItems() {
    }

    static void bootstrap() {
    }
}
