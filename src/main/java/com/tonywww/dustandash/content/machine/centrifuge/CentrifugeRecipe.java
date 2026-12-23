package com.tonywww.dustandash.content.machine.centrifuge;

import com.google.gson.JsonObject;
import com.tonywww.dustandash.core.recipe.MachineRecipe;
import com.tonywww.dustandash.core.recipe.RecipeIo;
import com.tonywww.dustandash.platform.recipe.PlatformIngredient;
import com.tonywww.dustandash.platform.recipe.PlatformOutput;
import com.tonywww.dustandash.platform.recipe.PlatformRecipes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Material and catalyst give up to eight results after {@code tick} steps of progress. */
public record CentrifugeRecipe(List<PlatformIngredient> ingredients, List<PlatformOutput> outputs, int tick) implements MachineRecipe {
    public static final int MAX_SLOTS = 2;
    public static final int OUTPUT_SLOTS = 8;
    public static final PlatformRecipes.Kind<CentrifugeRecipe> KIND = PlatformRecipes.register(
        "centrifuge", CentrifugeRecipe::fromJson, CentrifugeRecipe::fromNetwork);

    public static void bootstrap() {
    }

    @Override
    public boolean matches(Container slots) {
        for (int slot = 0; slot < MAX_SLOTS; slot++) {
            if (!ingredients.get(slot).test(slots.getItem(slot))) {
                return false;
            }
        }
        return true;
    }

    /** The stacks for the eight result slots; empty ones stay empty. */
    public List<ItemStack> results() {
        return outputs.stream().map(PlatformOutput::stack).toList();
    }

    private static CentrifugeRecipe fromJson(JsonObject json) {
        int tick = GsonHelper.getAsInt(json, "tick");
        return new CentrifugeRecipe(RecipeIo.readIngredients(json, "ingredients", MAX_SLOTS, true),
            RecipeIo.readOutputs(json, "outputs", OUTPUT_SLOTS, true), tick);
    }

    private static CentrifugeRecipe fromNetwork(FriendlyByteBuf buffer) {
        int tick = buffer.readInt();
        List<PlatformIngredient> ingredients = RecipeIo.readIngredients(buffer, "ingredients", MAX_SLOTS);
        return new CentrifugeRecipe(ingredients, RecipeIo.readOutputs(buffer, "outputs", OUTPUT_SLOTS), tick);
    }

    @Override
    public void write(FriendlyByteBuf buffer) {
        buffer.writeInt(tick);
        RecipeIo.writeIngredients(buffer, ingredients);
        RecipeIo.writeOutputs(buffer, outputs);
    }
}
