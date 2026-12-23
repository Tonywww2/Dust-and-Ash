package com.tonywww.dustandash.platform;

import com.tonywww.dustandash.core.ModInfo;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import org.jetbrains.annotations.Nullable;
//? if >=26.1 {
/*import net.minecraft.resources.Identifier;
*///?} else {
import net.minecraft.resources.ResourceLocation;
//?}

/**
 * Identifier construction. The type is {@code ResourceLocation} before 26.1 and {@code Identifier} from 26.1 on, so
 * business code never names it: keep results in {@code var} locals, pass them on, or use {@link #key} and strings.
 */
public final class PlatformIdentifier {
    private PlatformIdentifier() {
    }

    /** {@code dustandash:<path>} as a key of the given registry. */
    public static <T> ResourceKey<T> key(ResourceKey<? extends Registry<T>> registry, String path) {
        return ResourceKey.create(registry, id(path));
    }

    /** {@code <namespace>:<path>} as a key of the given registry. */
    public static <T> ResourceKey<T> key(ResourceKey<? extends Registry<T>> registry, String namespace, String path) {
        return ResourceKey.create(registry, id(namespace, path));
    }

    //? if >=26.1 {
    /*public static Identifier id(String path) {
        return id(ModInfo.MOD_ID, path);
    }

    public static Identifier id(String namespace, String path) {
        return Identifier.fromNamespaceAndPath(namespace, path);
    }

    public static Identifier parse(String value) {
        return Identifier.parse(value);
    }

    @Nullable
    public static Identifier tryParse(String value) {
        return Identifier.tryParse(value);
    }
    *///?} else {
    public static ResourceLocation id(String path) {
        return id(ModInfo.MOD_ID, path);
    }

    public static ResourceLocation id(String namespace, String path) {
        //? if forge {
        return new ResourceLocation(namespace, path);
        //?} else {
        /*return ResourceLocation.fromNamespaceAndPath(namespace, path);
        *///?}
    }

    public static ResourceLocation parse(String value) {
        //? if forge {
        return new ResourceLocation(value);
        //?} else {
        /*return ResourceLocation.parse(value);
        *///?}
    }

    @Nullable
    public static ResourceLocation tryParse(String value) {
        return ResourceLocation.tryParse(value);
    }
    //?}

    /** The namespace shared between mods: {@code forge} on Forge, {@code c} on NeoForge. */
    public static String commonNamespace() {
        //? if forge {
        return "forge";
        //?} else {
        /*return "c";
        *///?}
    }
}
