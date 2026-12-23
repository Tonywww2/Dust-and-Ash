package com.tonywww.dustandash.content.machine;

import com.tonywww.dustandash.content.machine.sender.PositionSelector;
import com.tonywww.dustandash.platform.PlatformRegistry;
import net.minecraft.world.item.Item;

import java.util.function.Supplier;

/** What players use with machines. */
public final class MachineItems {
    public static final Supplier<Item> PLACEHOLDER = PlatformRegistry.item("placeholder", 1);
    public static final Supplier<Item> POSITION_SELECTOR = PlatformRegistry.item("position_selector", PositionSelector::new, properties -> properties.stacksTo(1));

    private MachineItems() {
    }

    static void bootstrap() {
    }
}
