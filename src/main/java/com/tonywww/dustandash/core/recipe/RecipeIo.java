package com.tonywww.dustandash.core.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.tonywww.dustandash.core.registry.CoreItems;
import com.tonywww.dustandash.platform.recipe.PlatformIngredient;
import com.tonywww.dustandash.platform.recipe.PlatformOutput;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Reading and writing of the slot lists that the machine recipes share. A slot that has to stay empty is written as the
 * item {@code dustandash:empty}, so every list keeps its positions.
 */
public final class RecipeIo {
    private RecipeIo() {
    }

    /** Whether {@code json} names the item that stands for an empty slot. */
    private static boolean isEmptySlot(JsonElement json) {
        return CoreItems.EMPTY_ID.equals(PlatformIngredient.itemId(json));
    }

    /** Up to {@code capacity} ingredients; the rest stays empty. */
    public static List<PlatformIngredient> readIngredients(JsonObject json, String field, int capacity, boolean exactSize) {
        JsonArray array = GsonHelper.getAsJsonArray(json, field);
        checkSize(field, array.size(), capacity, exactSize);
        List<PlatformIngredient> ingredients = new ArrayList<>(capacity);
        for (JsonElement element : array) {
            ingredients.add(isEmptySlot(element) ? PlatformIngredient.EMPTY : PlatformIngredient.read(element));
        }
        while (ingredients.size() < capacity) {
            ingredients.add(PlatformIngredient.EMPTY);
        }
        return List.copyOf(ingredients);
    }

    /** Up to {@code capacity} outputs; the rest stays empty. */
    public static List<PlatformOutput> readOutputs(JsonObject json, String field, int capacity, boolean exactSize) {
        JsonArray array = GsonHelper.getAsJsonArray(json, field);
        checkSize(field, array.size(), capacity, exactSize);
        List<PlatformOutput> outputs = new ArrayList<>(capacity);
        for (JsonElement element : array) {
            outputs.add(isEmptySlot(element) ? PlatformOutput.EMPTY : PlatformOutput.read(element));
        }
        while (outputs.size() < capacity) {
            outputs.add(PlatformOutput.EMPTY);
        }
        return List.copyOf(outputs);
    }

    public static List<PlatformIngredient> readIngredients(FriendlyByteBuf buffer, String field, int size) {
        checkNetworkSize(field, buffer.readVarInt(), size);
        List<PlatformIngredient> ingredients = new ArrayList<>(size);
        for (int index = 0; index < size; index++) {
            ingredients.add(PlatformIngredient.read(buffer));
        }
        return List.copyOf(ingredients);
    }

    public static List<PlatformOutput> readOutputs(FriendlyByteBuf buffer, String field, int size) {
        checkNetworkSize(field, buffer.readVarInt(), size);
        List<PlatformOutput> outputs = new ArrayList<>(size);
        for (int index = 0; index < size; index++) {
            outputs.add(PlatformOutput.read(buffer));
        }
        return List.copyOf(outputs);
    }

    public static void writeIngredients(FriendlyByteBuf buffer, List<PlatformIngredient> ingredients) {
        buffer.writeVarInt(ingredients.size());
        ingredients.forEach(ingredient -> ingredient.write(buffer));
    }

    public static void writeOutputs(FriendlyByteBuf buffer, List<PlatformOutput> outputs) {
        buffer.writeVarInt(outputs.size());
        outputs.forEach(output -> output.write(buffer));
    }

    /**
     * Whether a slot holds what {@code ingredient} asks for. An ingredient that lists {@code dustandash:empty} beside real
     * items never accepts an empty slot.
     */
    public static boolean accepts(PlatformIngredient ingredient, ItemStack stack) {
        return !(stack.isEmpty() && ingredient.test(CoreItems.EMPTY.get().getDefaultInstance())) && ingredient.test(stack);
    }

    private static void checkSize(String field, int actual, int capacity, boolean exactSize) {
        if (exactSize ? actual != capacity : actual > capacity) {
            throw new JsonSyntaxException((exactSize ? "Exactly " : "At most ") + capacity + " " + field + " required, found " + actual);
        }
    }

    private static void checkNetworkSize(String field, int actual, int expected) {
        if (actual != expected) {
            throw new IllegalArgumentException("Exactly " + expected + " " + field + " required in the packet, found " + actual);
        }
    }
}
