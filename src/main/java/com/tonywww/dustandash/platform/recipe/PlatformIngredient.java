package com.tonywww.dustandash.platform.recipe;

import com.google.gson.JsonElement;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
//? if neoforge {
/*import com.google.gson.JsonSyntaxException;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import com.tonywww.dustandash.platform.data.PlatformRegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;

import java.util.function.Supplier;
*///?}
//? if >=26.1 {
/*import com.google.gson.JsonArray;
import com.google.gson.JsonPrimitive;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;

import java.util.Optional;
*///?}

/**
 * What a recipe slot accepts: a vanilla ingredient, or {@link #EMPTY}, which only an empty slot fulfils (vanilla has no
 * empty ingredient any more from 1.21.2 on). JSON may name an item or a tag as {@code {"item": …}} or {@code {"tag": …}} on
 * every node, and as {@code "…"} or {@code "#…"} from 26.1 on.
 */
public final class PlatformIngredient {
    /** Accepts an empty stack only. */
    public static final PlatformIngredient EMPTY = new PlatformIngredient(null);

    @Nullable
    private final Ingredient ingredient;

    private PlatformIngredient(@Nullable Ingredient ingredient) {
        this.ingredient = ingredient;
    }

    public boolean isEmpty() {
        return ingredient == null;
    }

    public boolean test(ItemStack stack) {
        return ingredient == null ? stack.isEmpty() : ingredient.test(stack);
    }

    /** The stacks a player can choose from; empty for {@link #EMPTY}. */
    public List<ItemStack> stacks() {
        if (ingredient == null) {
            return List.of();
        }
        //? if >=26.1 {
        /*if (ingredient.getCustomIngredient() instanceof CustomDataIngredient custom) {
            return custom.stacks();
        }
        if (ingredient.getCustomIngredient() instanceof DataComponentIngredient custom) {
            return custom.itemSet().stream().map(item -> new ItemStack(item, 1, custom.components())).toList();
        }
        return ingredient.items().map(ItemStack::new).toList();
        *///?} else {
        return Arrays.asList(ingredient.getItems());
        //?}
    }

    /** The item id when {@code json} names a single item, otherwise {@code null}. */
    @Nullable
    public static String itemId(JsonElement json) {
        if (json.isJsonObject() && json.getAsJsonObject().size() == 1 && json.getAsJsonObject().has("item")) {
            return json.getAsJsonObject().get("item").getAsString();
        }
        return json.isJsonPrimitive() && !json.getAsString().startsWith("#") ? json.getAsString() : null;
    }

    //? if forge {
    public static PlatformIngredient read(JsonElement json) {
        return of(Ingredient.fromJson(json));
    }

    public static PlatformIngredient read(FriendlyByteBuf buffer) {
        return of(Ingredient.fromNetwork(buffer));
    }

    public void write(FriendlyByteBuf buffer) {
        nativeIngredient().toNetwork(buffer);
    }
    //?} else {
    /*private static final ThreadLocal<DynamicOps<JsonElement>> OPS = new ThreadLocal<>();

    /^* Runs {@code reader} with the registries of the data pack that is loading. ^/
    static <T> T withOps(DynamicOps<JsonElement> ops, Supplier<T> reader) {
        DynamicOps<JsonElement> previous = OPS.get();
        OPS.set(ops);
        try {
            return reader.get();
        } finally {
            if (previous == null) {
                OPS.remove();
            } else {
                OPS.set(previous);
            }
        }
    }

    private static DynamicOps<JsonElement> ops() {
        DynamicOps<JsonElement> ops = OPS.get();
        return ops != null ? ops : PlatformRegistryAccess.current().createSerializationContext(JsonOps.INSTANCE);
    }
    *///?}

    //? if neoforge && <26.1 {
    /*public static PlatformIngredient read(JsonElement json) {
        return of(Ingredient.CODEC.parse(ops(), json).getOrThrow(JsonSyntaxException::new));
    }

    public static PlatformIngredient read(FriendlyByteBuf buffer) {
        return of(Ingredient.CONTENTS_STREAM_CODEC.decode((RegistryFriendlyByteBuf) buffer));
    }

    public void write(FriendlyByteBuf buffer) {
        Ingredient.CONTENTS_STREAM_CODEC.encode((RegistryFriendlyByteBuf) buffer, nativeIngredient());
    }
    *///?}

    //? if <26.1 {
    private static PlatformIngredient of(Ingredient ingredient) {
        return ingredient.isEmpty() ? EMPTY : new PlatformIngredient(ingredient);
    }

    /** The vanilla ingredient, for recipe viewers. */
    Ingredient nativeIngredient() {
        return ingredient == null ? Ingredient.EMPTY : ingredient;
    }
    //?} else {
    /*public static PlatformIngredient read(JsonElement json) {
        return new PlatformIngredient(Ingredient.CODEC.parse(ops(), shortForm(json)).getOrThrow(JsonSyntaxException::new));
    }

    /^* {@code {"item": …}} and {@code {"tag": …}} in the notation vanilla reads since 1.21.2. ^/
    static JsonElement shortForm(JsonElement json) {
        if (json instanceof JsonArray array) {
            JsonArray converted = new JsonArray();
            array.forEach(element -> converted.add(shortForm(element)));
            return converted;
        }
        String item = itemId(json);
        if (item != null) {
            return new JsonPrimitive(item);
        }
        if (json.isJsonObject() && json.getAsJsonObject().size() == 1 && json.getAsJsonObject().has("tag")) {
            return new JsonPrimitive("#" + json.getAsJsonObject().get("tag").getAsString());
        }
        return json;
    }

    public static PlatformIngredient read(FriendlyByteBuf buffer) {
        return Ingredient.OPTIONAL_CONTENTS_STREAM_CODEC.decode((RegistryFriendlyByteBuf) buffer).map(PlatformIngredient::new).orElse(EMPTY);
    }

    public void write(FriendlyByteBuf buffer) {
        Ingredient.OPTIONAL_CONTENTS_STREAM_CODEC.encode((RegistryFriendlyByteBuf) buffer, Optional.ofNullable(ingredient));
    }
    *///?}
}
