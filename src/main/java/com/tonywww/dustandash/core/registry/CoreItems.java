package com.tonywww.dustandash.core.registry;

import com.tonywww.dustandash.core.ModInfo;
import com.tonywww.dustandash.platform.PlatformRegistry;
import net.minecraft.world.item.Item;

import java.util.function.Supplier;

/** Items the machine framework itself needs. */
public final class CoreItems {
    private static final String EMPTY_NAME = "empty";

    /** Stands for an empty slot in recipe files and is what an entity without an item of its own looks like. */
    public static final Supplier<Item> EMPTY = PlatformRegistry.item(EMPTY_NAME, 64);
    /** The id of {@link #EMPTY} in recipe files. */
    public static final String EMPTY_ID = ModInfo.MOD_ID + ":" + EMPTY_NAME;

    private CoreItems() {
    }

    public static void bootstrap() {
    }
}
