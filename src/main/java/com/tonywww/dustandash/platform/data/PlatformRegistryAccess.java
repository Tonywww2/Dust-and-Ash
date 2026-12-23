package com.tonywww.dustandash.platform.data;

import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
//? if >=26.4 {
/*import net.minecraft.core.HolderGetter.Provider;
*///?} else {
import net.minecraft.core.HolderLookup.Provider;
//?}
//? if forge {
import net.minecraftforge.server.ServerLifecycleHooks;
//?} else {
/*import net.neoforged.neoforge.server.ServerLifecycleHooks;
*///?}

/**
 * The registries that reading and writing item stacks needs from 1.21 on. While a block entity loads or saves they are the
 * ones the game handed over ({@link #with}); elsewhere those of the running server.
 */
public final class PlatformRegistryAccess {
    private static final ThreadLocal<Provider> CURRENT = new ThreadLocal<>();

    private PlatformRegistryAccess() {
    }

    public static Provider current() {
        Provider current = CURRENT.get();
        if (current != null) {
            return current;
        }
        var server = ServerLifecycleHooks.getCurrentServer();
        return server == null ? RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY) : server.registryAccess();
    }

    /** Runs {@code work} with {@code registries} as the current ones. */
    public static void with(Provider registries, Runnable work) {
        Provider previous = CURRENT.get();
        CURRENT.set(registries);
        try {
            work.run();
        } finally {
            if (previous == null) {
                CURRENT.remove();
            } else {
                CURRENT.set(previous);
            }
        }
    }
}
