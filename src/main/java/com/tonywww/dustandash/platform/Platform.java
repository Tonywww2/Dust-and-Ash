package com.tonywww.dustandash.platform;

//? if forge {
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLLoader;
//?} else {
/*import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLLoader;
*///?}

/** Loader and environment queries with the same signature on every node. */
public final class Platform {
    private Platform() {
    }

    /** {@code true} on the physical client, which also runs the integrated server. */
    public static boolean isPhysicalClient() {
        //? if >=26.1 {
        /*return FMLEnvironment.getDist().isClient();
        *///?} else {
        return FMLEnvironment.dist.isClient();
        //?}
    }

    /**
     * {@code true} when the mod runs from its source tree. Then there are the packages {@code dev} and {@code …data}, which the
     * jar leaves out, so it is {@code false} for the jar in the development environment of another mod.
     */
    public static boolean isDevelopment() {
        //? if >=26.1 {
        /*boolean production = FMLEnvironment.isProduction();
        *///?} else {
        boolean production = FMLLoader.isProduction();
        //?}
        return !production && Platform.class.getResource("/com/tonywww/dustandash/dev/Dev.class") != null;
    }

    /** Ask before touching an optional integration. */
    public static boolean isModLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }
}
