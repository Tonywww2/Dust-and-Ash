package com.tonywww.dustandash.content.machine.milling;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.tonywww.dustandash.core.recipe.MachineRecipe;
import com.tonywww.dustandash.core.recipe.RecipeIo;
import com.tonywww.dustandash.platform.recipe.PlatformIngredient;
import com.tonywww.dustandash.platform.recipe.PlatformOutput;
import com.tonywww.dustandash.platform.recipe.PlatformRecipes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * One of the two steps of milling. Step 1 cuts the workpiece, {@code ingredients[0]}, and fills the grid with the output.
 * Step 2 needs the catalyst, {@code ingredients[0]}, and the grid as in the other 25 ingredients, row by row; it gives the
 * output.
 */
public record MillingMachineRecipe(PlatformOutput output, List<PlatformIngredient> ingredients, boolean isStep1) implements MachineRecipe {
    public static final int MAX_SLOTS = 26;
    public static final int MAX_HEIGHT = 5;
    public static final int MAX_WIDTH = 5;
    /** The key of a step 2 recipe that names the catalyst; the other keys are single characters of the pattern. */
    public static final String CATALYST = "catalyst";
    public static final PlatformRecipes.Kind<MillingMachineRecipe> KIND = PlatformRecipes.register(
        "milling", MillingMachineRecipe::fromJson, MillingMachineRecipe::fromNetwork);

    public static void bootstrap() {
    }

    @Override
    public boolean matches(Container slots) {
        if (isStep1 && isGridEmpty(slots)) {
            return ingredients.get(0).test(slots.getItem(MillingMachineEntity.WORKPIECE_SLOT));
        }
        if (!RecipeIo.accepts(ingredients.get(0), slots.getItem(MillingMachineEntity.CATALYST_SLOT))) {
            return false;
        }
        for (int cell = 0; cell < MillingMachineEntity.GRID_SIZE; cell++) {
            if (!RecipeIo.accepts(ingredients.get(cell + 1), slots.getItem(MillingMachineEntity.GRID_START + cell))) {
                return false;
            }
        }
        return true;
    }

    private static boolean isGridEmpty(Container slots) {
        for (int slot = MillingMachineEntity.GRID_START; slot < MillingMachineEntity.SLOTS; slot++) {
            if (!slots.getItem(slot).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack result() {
        return output.stack();
    }

    private static MillingMachineRecipe fromJson(JsonObject json) {
        PlatformOutput output = PlatformOutput.readStack(GsonHelper.getAsJsonObject(json, "output"));
        boolean step1 = GsonHelper.getAsBoolean(json, "step1");
        return new MillingMachineRecipe(output, step1 ? workpiece(json) : pattern(json), step1);
    }

    private static List<PlatformIngredient> workpiece(JsonObject json) {
        JsonArray ingredients = GsonHelper.getAsJsonArray(json, "ingredients");
        if (ingredients.size() != 1) {
            throw new JsonSyntaxException("Step 1 requires exactly one ingredient");
        }
        return onlyFirst(PlatformIngredient.read(ingredients.get(0)));
    }

    private static List<PlatformIngredient> onlyFirst(PlatformIngredient first) {
        List<PlatformIngredient> ingredients = new ArrayList<>(Collections.nCopies(MAX_SLOTS, PlatformIngredient.EMPTY));
        ingredients.set(0, first);
        return List.copyOf(ingredients);
    }

    private static List<PlatformIngredient> pattern(JsonObject json) {
        Map<String, PlatformIngredient> key = new HashMap<>();
        for (Map.Entry<String, JsonElement> entry : GsonHelper.getAsJsonObject(json, "key").entrySet()) {
            key.put(entry.getKey(), PlatformIngredient.read(entry.getValue()));
        }
        key.put(" ", PlatformIngredient.EMPTY);
        JsonArray rows = GsonHelper.getAsJsonArray(json, "pattern");
        if (rows.size() != MAX_HEIGHT) {
            throw new JsonSyntaxException("Exactly " + MAX_HEIGHT + " pattern rows required, found " + rows.size());
        }

        List<PlatformIngredient> ingredients = new ArrayList<>(MAX_SLOTS);
        ingredients.add(find(key, CATALYST));
        for (int row = 0; row < MAX_HEIGHT; row++) {
            String symbols = GsonHelper.convertToString(rows.get(row), "pattern[" + row + "]");
            if (symbols.length() != MAX_WIDTH) {
                throw new JsonSyntaxException("Pattern row " + row + " must contain exactly " + MAX_WIDTH + " symbols");
            }
            for (int column = 0; column < MAX_WIDTH; column++) {
                ingredients.add(find(key, symbols.substring(column, column + 1)));
            }
        }
        return List.copyOf(ingredients);
    }

    private static PlatformIngredient find(Map<String, PlatformIngredient> key, String symbol) {
        PlatformIngredient ingredient = key.get(symbol);
        if (ingredient == null) {
            throw new JsonSyntaxException("'" + symbol + "' is not defined in the key");
        }
        return ingredient;
    }

    private static MillingMachineRecipe fromNetwork(FriendlyByteBuf buffer) {
        boolean step1 = buffer.readBoolean();
        List<PlatformIngredient> ingredients = step1
            ? onlyFirst(PlatformIngredient.read(buffer)) : RecipeIo.readIngredients(buffer, "ingredients", MAX_SLOTS);
        return new MillingMachineRecipe(PlatformOutput.read(buffer), ingredients, step1);
    }

    @Override
    public void write(FriendlyByteBuf buffer) {
        buffer.writeBoolean(isStep1);
        if (isStep1) {
            ingredients.get(0).write(buffer);
        } else {
            RecipeIo.writeIngredients(buffer, ingredients);
        }
        output.write(buffer);
    }
}
